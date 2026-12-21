package com.testmanager.analyzer.run;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.extract.ViewReturnExtractor;
import com.testmanager.analyzer.frontend.FrontendAnalyzer;
import com.testmanager.analyzer.frontend.FrontendFacts;
import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.link.EndpointUsage;
import com.testmanager.analyzer.frontend.link.UrlNormalizer;
import com.testmanager.analyzer.frontend.react.ReactAdapter;
import com.testmanager.analyzer.frontend.adapter.AdapterRegistry;
import com.testmanager.analyzer.frontend.adapter.FrontendInventory;
import com.testmanager.analyzer.frontend.link.BackendModel;
import com.testmanager.analyzer.frontend.menu.MenuSource;
import com.testmanager.analyzer.frontend.menu.MenuSources;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ParamBindingFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.persist.BatchWriter;
import com.testmanager.analyzer.persist.FrontendFactMapper;
import com.testmanager.analyzer.persist.FrontendQueryMapper;
import com.testmanager.analyzer.frontend.service.ScreenLinkService;
import com.testmanager.analyzer.impact.ScreenImpactService;
import com.testmanager.analyzer.workbench.ScreenGroupService;

/**
 * The frontend stages of a RUN (frontend design 3.2, 10): FE_SCANNED (adapters, screens, menus),
 * FE_PARSED (view returns, elements, events, calls, relations) and FE_LINKED (handler matching,
 * closure, 표1·표2). A FULL RUN links with the in-memory backend facts of the same RUN; a FRONTEND
 * RUN loads the backend facts of LINKED_RUN_ID. Each stage deletes and rewrites what it owns.
 */
@Component
public class FrontendStages {

    private final AnalyzerProperties props;
    private final BatchWriter writer;
    private final FrontendQueryMapper query;
    private final ScreenGroupService screenGroups;
    private final ScreenLinkService screenLinks;
    private final ScreenImpactService screenImpact;

    public FrontendStages(AnalyzerProperties props, BatchWriter writer, FrontendQueryMapper query, ScreenGroupService screenGroups,
                          ScreenLinkService screenLinks, ScreenImpactService screenImpact) {
        this.screenImpact = screenImpact;
        this.props = props;
        this.writer = writer;
        this.query = query;
        this.screenGroups = screenGroups;
        this.screenLinks = screenLinks;
    }

    /** Whether the RUN has frontend stages. */
    public boolean applies(RunContext ctx) {
        String kind = ctx.getRun().getSourceKind();
        return props.getFrontend().isEnabled() && ("FULL".equals(kind) || "FRONTEND".equals(kind));
    }

    public void scan(RunContext ctx, IssueCollector issues) throws IOException {
        AnalyzerProperties set = ctx.settings();
        AnalyzerProperties.Frontend fe = set.getFrontend();
        Charset cs = Charset.forName(set.getCharsetFallback());
        Path root = ctx.getSource().root();
        FrontendInventory inv = FrontendAnalyzer.inventory(root, set.getSource().getExcludeDirs(), cs);
        FrontendAnalyzer analyzer = new FrontendAnalyzer(fe, AdapterRegistry.create(fe));
        FrontendFacts facts = new FrontendFacts();
        Path uploaded = Path.of(props.getWorkspaceDir(), "menus", ctx.getRun().getProjectCode() + ".csv");
        MenuSource menus = MenuSources.of(fe.getMenu(), root, Files.isRegularFile(uploaded) ? uploaded : null, cs);
        List<UserDecision> decisions = query.selectDecisions(ctx.getRun().getProjectCode(), true);
        analyzer.scan(facts, inv, menus, decisions, ctx.getIds(), issues);
        if (facts.configs.isEmpty()) {
            issues.warn(ErrorCode.FE_001, "지원하는 화면 기술(JSP, React)을 찾지 못함", null, null, root.toString());
        }
        ctx.setFrontend(facts);
        ctx.setFrontendAnalyzer(analyzer);
        ctx.setFrontendInventory(inv);
        long id = ctx.runId();
        writer.inTransaction(b -> {
            b.fe(m -> m.deleteMenus(id));
            b.fe(m -> m.deleteScreens(id));
            facts.menus.forEach(f -> b.fe(m -> m.insertMenu(id, f)));
            facts.screens.forEach(f -> b.fe(m -> m.insertScreen(id, f)));
        });
        ctx.getStats().putAll(facts.stats);
    }

    /**
     * BACKEND RUN: stores the Controller return analysis (view names) of its own AST, so that a FRONTEND
     * RUN linked to it later can map entry URLs to JSP screens without the Java sources in memory.
     */
    public void storeBackendViews(RunContext ctx, IssueCollector issues) {
        if (!props.getFrontend().isEnabled() || ctx.getJava() == null) {
            return;
        }
        List<ViewResolveFact> views = viewExtractor(ctx).extract(ctx.getJava().types(), issues);
        long id = ctx.runId();
        writer.inTransaction(b -> {
            b.fe(m -> m.deleteViewResolves(id));
            views.forEach(f -> b.fe(m -> m.insertViewResolve(id, f)));
        });
        ctx.getStats().put("viewResolves", views.size());
    }

    private static ViewReturnExtractor viewExtractor(RunContext ctx) {
        return new ViewReturnExtractor(ctx.settings().getFrontend().getJsp().getViewConventions());
    }

    public void parse(RunContext ctx, IssueCollector issues) {
        FrontendFacts facts = ctx.getFrontend();
        List<ViewResolveFact> views;
        if (ctx.getJava() != null) {
            views = viewExtractor(ctx).extract(ctx.getJava().types(), issues);
        } else if (ctx.getRun().getLinkedRunId() != null) {
            // FRONTEND RUN: the linked BACKEND RUN stored them (screen IDs are filled again while linking)
            views = query.selectViewResolves(ctx.getRun().getLinkedRunId());
            if (views.isEmpty()) {
                issues.warn(ErrorCode.FE_030, "연결된 백엔드 RUN " + ctx.getRun().getLinkedRunId()
                        + "에 Controller 뷰 해석 결과가 없음 - 백엔드 RUN을 다시 실행하면 메뉴·화면 연결이 채워짐", null, null, null);
            }
        } else {
            views = List.of();
        }
        ctx.getFrontendAnalyzer().parse(facts, ctx.getFrontendInventory(), views, ctx.getIds(), issues);
        long id = ctx.runId();
        writer.inTransaction(b -> {
            deleteParsed(b, id);
            writeParsed(b, id, facts);
        });
        ctx.getStats().putAll(facts.stats);
    }

    public void link(RunContext ctx, IssueCollector issues) {
        FrontendFacts facts = ctx.getFrontend();
        BackendModel be = backend(ctx, facts);
        ctx.getFrontendAnalyzer().link(facts, be, issues);
        long id = ctx.runId();
        writer.inTransaction(b -> {
            b.fe(m -> m.deleteMenus(id));
            b.fe(m -> m.deleteScreens(id));
            b.fe(m -> m.deleteMenuScreens(id));
            b.fe(m -> m.deleteMenuPrograms(id));
            deleteParsed(b, id);
            facts.menus.forEach(f -> b.fe(m -> m.insertMenu(id, f)));
            facts.screens.forEach(f -> b.fe(m -> m.insertScreen(id, f)));
            writeParsed(b, id, facts);
            facts.menuScreens.forEach(f -> b.fe(m -> m.insertMenuScreen(id, f)));
            facts.menuPrograms.forEach(f -> b.fe(m -> m.insertMenuProgram(id, f)));
        });
        ctx.getStats().putAll(facts.stats);
        // business screen grouping (SCR_nnn menu screens / COM_nnn others); a failure does not fail the RUN
        try {
            ctx.getStats().put("feScreenGroups", screenGroups.rebuild(id, ctx.settings()));
        } catch (RuntimeException e) {
            issues.warn(ErrorCode.FE_001, "화면 구분(SCR/COM) 생성 실패: " + e.getMessage(), null, null, null);
        }
        // the files each screen uses (change impact: a changed file -> the screens to check again)
        try {
            ctx.getStats().put("feScreenFiles", screenImpact.storeScreenFiles(id, screenFiles(facts)));
        } catch (RuntimeException e) {
            issues.warn(ErrorCode.FE_001, "화면-파일 사용 저장 실패: " + e.getMessage(), null, null, null);
        }
        // screen link of the backend endpoints (screen flows vs backend-only flows); a failure does not fail the RUN
        Long beRun = ctx.getJava() != null ? Long.valueOf(id) : ctx.getRun().getLinkedRunId();
        if (beRun != null) {
            try {
                saveUrlRefs(id, facts);
                ctx.getStats().put("feScreenLinks", screenLinks.build(id, beRun, ctx.getSource().root()).get("counts"));
            } catch (RuntimeException e) {
                issues.warn(ErrorCode.FE_001, "화면 연결 판정 실패: " + e.getMessage(), null, null, null);
            }
        }
    }

    /**
     * URL strings the React extractor found (FrontendConfig extra urlRefs), normalized like the screen calls (context
     * path, proxy rewrites) and stored for the unused guess. A RUN resumed without them keeps the stored ones.
     */
    @SuppressWarnings("unchecked")
    private void saveUrlRefs(long id, FrontendFacts facts) {
        List<EndpointUsage.UrlRef> refs = new ArrayList<>();
        boolean any = false;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (FrontendConfig cfg : facts.configs.values()) {
            if (!(cfg.getExtra().get(ReactAdapter.URL_REFS) instanceof List<?> l)) {
                continue;
            }
            any = true;
            for (Object o : l) {
                if (!(o instanceof Map<?, ?> r) || r.get("url") == null) {
                    continue;
                }
                String norm = UrlNormalizer.normalize(String.valueOf(r.get("url")), cfg.getContextPaths(), cfg.getRewrites()).norm();
                if (norm != null && seen.add(norm)) {
                    Object line = r.get("line");
                    refs.add(new EndpointUsage.UrlRef(norm, r.get("file") == null ? null : String.valueOf(r.get("file")),
                            line instanceof Number n ? n.intValue() : null));
                }
            }
        }
        if (any) {
            screenLinks.saveUrlRefs(id, refs);
        }
    }

    /**
     * The files of each screen: React from the extractor (entry, rendered components, their imports), JSP the screen
     * file and the files it includes (directly or through other includes).
     */
    static List<ScreenImpactService.ScreenFile> screenFiles(FrontendFacts facts) {
        List<ScreenImpactService.ScreenFile> out = new ArrayList<>();
        Map<String, Long> idOfFile = new HashMap<>();
        Map<Long, ScreenFact> byId = new HashMap<>();
        for (ScreenFact s : facts.screens) {
            idOfFile.putIfAbsent(s.getFilePath(), s.getScreenId());
            byId.put(s.getScreenId(), s);
        }
        java.util.Set<Long> react = new java.util.HashSet<>();
        for (FrontendConfig cfg : facts.configs.values()) {
            if (cfg.getExtra().get(ReactAdapter.SCREEN_FILES) instanceof List<?> l) {
                for (Object o : l) {
                    if (o instanceof Map<?, ?> r && r.get("screen") != null && r.get("file") != null) {
                        Long sid = idOfFile.get(String.valueOf(r.get("screen")));
                        if (sid != null) {
                            react.add(sid);
                            out.add(new ScreenImpactService.ScreenFile(sid, String.valueOf(r.get("file")), String.valueOf(r.get("role")),
                                    r.get("depth") instanceof Number n ? n.intValue() : 0));
                        }
                    }
                }
            }
        }
        Map<Long, List<Long>> includes = new HashMap<>();
        for (ScreenRelFact r : facts.rels) {
            if ("INCLUDE".equals(r.getRelType()) && r.getToScreenId() != null) {
                includes.computeIfAbsent(r.getFromScreenId(), k -> new ArrayList<>()).add(r.getToScreenId());
            }
        }
        for (ScreenFact s : facts.screens) {
            if (react.contains(s.getScreenId()) || s.getFilePath() == null) {
                continue;
            }
            Map<String, Integer> files = new java.util.LinkedHashMap<>();
            files.put(s.getFilePath(), 0);
            java.util.ArrayDeque<long[]> q = new java.util.ArrayDeque<>();
            q.add(new long[] {s.getScreenId(), 0});
            java.util.Set<Long> seen = new java.util.HashSet<>(List.of(s.getScreenId()));
            while (!q.isEmpty()) {
                long[] cur = q.poll();
                for (Long to : includes.getOrDefault(cur[0], List.of())) {
                    ScreenFact t = byId.get(to);
                    if (t != null && seen.add(to) && t.getFilePath() != null && cur[1] < 10) {
                        files.putIfAbsent(t.getFilePath(), (int) cur[1] + 1);
                        q.add(new long[] {to, cur[1] + 1});
                    }
                }
            }
            files.forEach((f, d) -> out.add(new ScreenImpactService.ScreenFile(s.getScreenId(), f, d == 0 ? "ENTRY" : "INCLUDE", d)));
        }
        return out;
    }

    private static void deleteParsed(BatchWriter.Batch b, long id) {
        b.fe(m -> m.deleteParams(id));
        b.fe(m -> m.deleteCalls(id));
        b.fe(m -> m.deleteEvents(id));
        b.fe(m -> m.deleteElements(id));
        b.fe(m -> m.deleteRels(id));
        b.fe(m -> m.deleteViewResolves(id));
    }

    private static void writeParsed(BatchWriter.Batch b, long id, FrontendFacts facts) {
        Consumer<Consumer<FrontendFactMapper>> add = b::fe;
        for (ViewResolveFact f : facts.viewResolves) {
            add.accept(m -> m.insertViewResolve(id, f));
        }
        for (ScreenRelFact f : facts.rels) {
            add.accept(m -> m.insertRel(id, f));
        }
        for (ElementFact f : facts.elements) {
            add.accept(m -> m.insertElement(id, f));
        }
        for (EventFact f : facts.events) {
            add.accept(m -> m.insertEvent(id, f));
        }
        for (ApiCallFact f : facts.calls) {
            add.accept(m -> m.insertCall(id, f));
            for (ParamBindingFact p : f.getParams()) {
                add.accept(m -> m.insertParam(id, p));
            }
        }
    }

    /** In-memory facts of a FULL RUN, or the linked backend RUN of a FRONTEND RUN. */
    private BackendModel backend(RunContext ctx, FrontendFacts facts) {
        if (ctx.getJava() != null) {
            return new BackendModel(ctx.getJava().methods(), ctx.getJava().calls(),
                    ctx.getFlows() == null ? List.of() : ctx.getFlows(), facts.viewResolves, ctx.getJava().types());
        }
        Long linked = ctx.getRun().getLinkedRunId();
        if (linked == null) {
            throw new AnalyzerException(ErrorCode.FE_001, "FRONTEND RUN에 연결된 백엔드 RUN(LINKED_RUN_ID)이 없음");
        }
        List<MethodFact> methods = query.selectMethods(linked);
        if (methods.isEmpty()) {
            throw new AnalyzerException(ErrorCode.FE_001, "연결된 백엔드 RUN " + linked + "의 분석 결과가 없음");
        }
        Map<Long, MethodFact> byId = new HashMap<>();
        methods.forEach(m -> byId.put(m.getMethodId(), m));
        for (ParamFact p : query.selectParams(linked)) {
            MethodFact m = byId.get(p.getMethodId());
            if (m != null) {
                m.getParams().add(p);
            }
        }
        List<CallFact> calls = query.selectCalls(linked);
        List<FlowFact> flows = query.selectFlows(linked);
        Map<Long, FlowFact> flowById = new HashMap<>();
        flows.forEach(f -> flowById.put(f.getFlowId(), f));
        for (FlowStep s : query.selectSteps(linked)) {
            FlowFact f = flowById.get(s.getFlowId());
            if (f != null) {
                f.getSteps().add(s);
            }
        }
        return new BackendModel(methods, calls, new ArrayList<>(flows), facts.viewResolves, null);
    }

    /** Facts of a finished RUN, read back for the API, reports and runtime capture. */
    public static FrontendFacts load(FrontendFactMapper m, long runId) {
        FrontendFacts f = new FrontendFacts();
        f.menus.addAll(m.selectMenus(runId));
        f.screens.addAll(m.selectScreens(runId));
        f.viewResolves.addAll(m.selectViewResolves(runId));
        f.rels.addAll(m.selectRels(runId));
        f.elements.addAll(m.selectElements(runId));
        f.events.addAll(m.selectEvents(runId));
        Map<Long, ApiCallFact> calls = new HashMap<>();
        for (ApiCallFact c : m.selectCalls(runId)) {
            calls.put(c.getCallId(), c);
            f.calls.add(c);
        }
        for (ParamBindingFact p : m.selectParams(runId)) {
            ApiCallFact c = calls.get(p.getCallId());
            if (c != null) {
                c.getParams().add(p);
            }
        }
        f.menuScreens.addAll(m.selectMenuScreens(runId));
        f.menuPrograms.addAll(m.selectMenuPrograms(runId));
        return f;
    }
}
