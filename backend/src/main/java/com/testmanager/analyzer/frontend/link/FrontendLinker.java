package com.testmanager.analyzer.frontend.link;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.FrontendFacts;
import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.jsp.ViewNameResolver;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.frontend.react.ReactAdapter;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;

/**
 * FE_LINKED (design 9): URL normalization and handler matching, parameter matching, screen relation
 * resolution, OPEN_CALL screen types, menu screen closure (표1), role and program aggregation (표2),
 * common features and human decisions. Pure logic over {@link FrontendFacts} and {@link BackendModel}.
 */
public class FrontendLinker {

    private final AnalyzerProperties.Frontend settings;

    public FrontendLinker(AnalyzerProperties.Frontend settings) {
        this.settings = settings;
    }

    /** FE_PARSED: view names of controller returns → JSP screens (TB_FE_VIEW_RESOLVE.TARGET_SCREEN_ID). */
    public static void resolveViewTargets(FrontendFacts facts) {
        FrontendConfig jsp = facts.configs.get("JSP");
        if (jsp == null) {
            return;
        }
        Map<String, ScreenFact> byWeb = new HashMap<>();
        Map<String, ScreenFact> byView = new HashMap<>();
        for (ScreenFact s : facts.screens) {
            if ("JSP".equals(s.getTechType())) {
                if (s.getWebPath() != null) {
                    byWeb.put(s.getWebPath(), s);
                }
                if (s.getViewName() != null) {
                    byView.putIfAbsent(s.getViewName(), s);
                }
            }
        }
        for (ViewResolveFact v : facts.viewResolves) {
            if (("VIEW".equals(v.getResultType()) || "FORWARD".equals(v.getResultType())) && v.getViewName() != null) {
                ScreenFact s = ViewNameResolver.resolve(v.getViewName(), jsp, byWeb, byView);
                v.setTargetScreenId(s == null ? null : s.getScreenId());
            }
        }
    }

    public void link(FrontendFacts facts, BackendModel be, List<UserDecision> decisions, IssueCollector issues) {
        Map<Long, ScreenFact> screens = new LinkedHashMap<>();
        facts.screens.forEach(s -> screens.put(s.getScreenId(), s));
        DecisionApplier decide = facts.decisions != null ? facts.decisions : new DecisionApplier(decisions);
        if (facts.decisions == null) {
            decide.applyScreenTypes(facts.screens);
            decide.applyMenus(facts.menus);
        }

        String urlSuffix = facts.configs.containsKey("JSP") ? facts.configs.get("JSP").getUrlSuffix() : settings.getJsp().getUrlSuffix();
        HandlerMatcher matcher = new HandlerMatcher(be.handlers(), urlSuffix);

        // ---- page URLs of each screen (relative URLs are resolved against them)
        Map<Long, Set<String>> pageUrls = new HashMap<>();
        for (MethodFact m : be.handlers()) {
            for (ViewResolveFact v : be.viewsOf(m.getMethodId())) {
                if (v.getTargetScreenId() != null) {
                    for (String u : m.getUrlPath().split(",")) {
                        pageUrls.computeIfAbsent(v.getTargetScreenId(), k -> new LinkedHashSet<>()).add(u.trim());
                    }
                }
            }
        }

        // ---- calls: normalize + match
        Map<Long, EventFact> events = new HashMap<>();
        facts.events.forEach(e -> events.put(e.getEventId(), e));
        Map<String, Integer> statusCount = new LinkedHashMap<>();
        for (ApiCallFact c : facts.calls) {
            ScreenFact s = screens.get(c.getScreenId());
            FrontendConfig cfg = s == null ? null : facts.configs.get(s.getTechType());
            Set<String> ctx = new LinkedHashSet<>(settings.getContextPaths());
            if (cfg != null) {
                ctx.addAll(cfg.getContextPaths());
            }
            UrlNormalizer.Result r = UrlNormalizer.normalize(c.getRawUrl(), ctx, cfg == null ? List.of() : cfg.getRewrites());
            String norm = r.norm();
            if (r.relative()) {
                String folder = pageUrls.getOrDefault(c.getScreenId(), Set.of()).stream().map(UrlNormalizer::folder)
                        .filter(x -> x != null).findFirst().orElse(null);
                norm = folder != null ? UrlNormalizer.normalize(folder + norm, ctx).norm() : UrlNormalizer.ANY + "/" + norm;
                c.setRelative(true);
            }
            c.setContextGuessed(r.contextGuessed());
            c.setUrlNorm(Texts.cut(norm, 1000));
            c.setUrlResolve(norm == null ? "UNRESOLVED" : norm.contains(UrlNormalizer.ANY) ? "PATTERN" : "EXACT");
            EventFact ev = c.getEventId() == null ? null : events.get(c.getEventId());
            if (ev != null && "LOAD".equals(ev.getEventType())) {
                c.setOnLoad(true);
            }
            HandlerMatcher.Match m = matcher.match(norm, c.getHttpMethod());
            c.setMatchStatus(m.status());
            c.setMatchRule(m.rule());
            c.setTargetMethodId(m.methodId());
            String conf = m.confidence();
            if ((c.isContextGuessed() || c.isRelative()) && "HIGH".equals(conf)) {
                conf = "MEDIUM";
            }
            c.setConfidence(conf);
            c.setCandidatesJson(m.candidates().isEmpty() ? null : JsonUtil.toJson(m.candidates().stream()
                    .map(id -> Map.of("methodId", id, "methodKey", be.method(id).getMethodKey())).toList()));
        }
        decide.applyCalls(facts.calls, screens, be);
        for (ApiCallFact c : facts.calls) {
            ScreenFact s = screens.get(c.getScreenId());
            String key = (s == null ? "?" : s.getScreenKey()) + " " + c.getUrlNorm();
            switch (c.getMatchStatus()) {
                case "UNRESOLVED" -> issues.warn(ErrorCode.FE_010, "호출 URL 미해석: " + Texts.cut(c.getUrlExpr(), 300),
                        c.getFilePath(), c.getLineNo(), Texts.cut(key, 1000));
                case "NO_HANDLER" -> issues.warn(ErrorCode.FE_011, "처리 Controller 없음: " + c.getUrlNorm(),
                        c.getFilePath(), c.getLineNo(), Texts.cut(key, 1000));
                case "AMBIGUOUS" -> issues.warn(ErrorCode.FE_012, "처리 Controller 후보 다수: " + c.getUrlNorm(),
                        c.getFilePath(), c.getLineNo(), Texts.cut(key, 1000));
                default -> {
                }
            }
            statusCount.merge(c.getMatchStatus(), 1, Integer::sum);
            ParamMatcher.match(c, be);
        }

        // ---- screen relations through URLs
        ScreenClosureBuilder closure = new ScreenClosureBuilder(be, matcher, facts.screens, facts.rels, facts.calls,
                settings.getClosure().getMaxDepth(), settings.getClosure().isExpandLinkMenu());
        Set<Long> callIds = facts.calls.stream().map(ApiCallFact::getCallId).collect(Collectors.toSet());
        facts.rels.removeIf(r -> r.getCall() != null && !callIds.contains(r.getCall().getCallId())); // excluded calls
        for (ScreenRelFact r : facts.rels) {
            ApiCallFact c = r.getCall();
            if (c == null) {
                if (r.getToScreenId() == null && r.getToUrl() != null && r.getTargetRef() == null) {
                    // React navigate('/route'): route → screen
                    ScreenClosureBuilder.bestRouteScreens(facts.screens, r.getToUrl()).stream()
                            .findFirst().ifPresent(s -> {
                                r.setToScreenId(s.getScreenId());
                                r.setResolveStatus("RESOLVED");
                                r.setConfidence("HIGH");
                            });
                }
                continue;
            }
            r.setToUrl(c.getUrlNorm());
            r.setConfidence(c.getConfidence());
            if ("MATCHED".equals(c.getMatchStatus())) {
                r.setViaMethodId(c.getTargetMethodId());
                List<Long> targets = closure.screensOfMethod(c.getTargetMethodId(), 0);
                r.setToScreenId(targets.isEmpty() ? null : targets.get(0));
                r.setResolveStatus(targets.isEmpty() ? "PARTIAL" : "RESOLVED");
            } else {
                r.setResolveStatus("UNRESOLVED");
            }
        }

        // ---- menus
        for (MenuFact m : facts.menus) {
            if (m.getEntryUrlNorm() == null && m.getEntryUrl() != null) {
                m.setEntryUrlNorm(Texts.cut(UrlNormalizer.normalize(m.getEntryUrl(), allContextPaths(facts)).norm(), 1000));
            }
        }
        Map<String, String> aliases = routeAliases(facts);
        closure.setRouteAliases(aliases);
        for (MenuFact m : facts.menus) {
            String to = m.getEntryUrlNorm() == null ? null : aliases.get(m.getEntryUrlNorm());
            m.setOpenRoute(to == null ? null : Texts.cut(to, 1000));
        }
        List<MenuFact> rowMenus = facts.menus.stream().filter(m -> m.isUse()
                && (!settings.getMenu().isLeafOnly() || m.getEntryUrl() != null)).toList();
        Map<String, List<Long>> entries = closure.entryScreens(rowMenus);

        // ---- OPEN_CALL screen types (design 5.3 order 2)
        Map<Long, Set<String>> incoming = new HashMap<>();
        entries.values().forEach(ids -> ids.forEach(id -> incoming.computeIfAbsent(id, k -> new LinkedHashSet<>()).add("ENTRY")));
        for (ScreenRelFact r : facts.rels) {
            List<Long> targets = r.getViaMethodId() != null ? closure.screensOfMethod(r.getViaMethodId(), 0)
                    : r.getToScreenId() == null ? List.of() : List.of(r.getToScreenId());
            for (Long t : targets) {
                incoming.computeIfAbsent(t, k -> new LinkedHashSet<>()).add(r.getRelType());
            }
        }
        for (ScreenFact s : facts.screens) {
            if ("MANUAL".equals(s.getTypeRule())) {
                continue;
            }
            Set<String> in = incoming.getOrDefault(s.getScreenId(), Set.of());
            if (!in.isEmpty() && Set.of("POPUP", "MODAL").containsAll(in)) {
                s.setScreenType("P");
                s.setTypeRule("OPEN_CALL");
            } else if (!in.isEmpty() && Set.of("INCLUDE").containsAll(in)) {
                s.setScreenType("I");
                s.setTypeRule("OPEN_CALL");
            }
            if ("X".equals(s.getScreenType()) && !s.isLayout()) {
                issues.info(ErrorCode.FE_003, "화면 유형 판정 불가", s.getFilePath(), null, s.getScreenKey());
            }
        }

        // ---- closure (표1)
        List<ScreenClosureBuilder.Closure> closures = new ArrayList<>();
        for (MenuFact m : rowMenus) {
            ScreenClosureBuilder.Closure c = closure.build(m);
            closures.add(c);
            facts.menuScreens.addAll(c.screens());
        }
        Map<Long, Set<String>> menusOfScreen = new HashMap<>();
        facts.menuScreens.stream().filter(r -> !"LINK_MENU".equals(r.getReachType()))
                .forEach(r -> menusOfScreen.computeIfAbsent(r.getScreenId(), k -> new LinkedHashSet<>()).add(r.getMenuId()));
        for (ScreenFact s : facts.screens) {
            if (menusOfScreen.getOrDefault(s.getScreenId(), Set.of()).size() >= settings.getCommonScreenMinMenus()) {
                s.setCommon(true);
            }
        }
        decide.applyMenuScreens(facts.menuScreens, facts.screens);

        // ---- programs (표2) and common features
        MenuProgramAggregator agg = new MenuProgramAggregator(be, settings.getProgram().getScope(),
                settings.getProgram().getNestedService());
        Map<String, List<Long>> keptScreens = new HashMap<>();
        facts.menuScreens.forEach(r -> keptScreens.computeIfAbsent(r.getMenuId(), k -> new ArrayList<>()).add(r.getScreenId()));
        for (ScreenClosureBuilder.Closure c : closures) {
            List<Long> kept = keptScreens.getOrDefault(c.menu().getMenuId(), List.of());
            List<ScreenClosureBuilder.ReachedMethod> methods = c.methods().stream()
                    .filter(r -> "ENTRY".equals(r.kind()) || kept.contains(r.fromScreenId())).toList();
            boolean react = c.screens().stream().filter(r -> "ENTRY".equals(r.getReachType()))
                    .map(r -> screens.get(r.getScreenId())).anyMatch(s -> s != null && "REACT".equals(s.getTechType()));
            ScreenClosureBuilder.Closure filtered = new ScreenClosureBuilder.Closure(c.menu(), c.entry(),
                    c.screens().stream().filter(r -> kept.contains(r.getScreenId())).toList(), methods);
            List<MenuProgramFact> rows = agg.aggregate(filtered, react);
            facts.menuPrograms.addAll(rows);
            if (c.menu().getCommonFeatures() == null) {
                Set<String> features = new LinkedHashSet<>();
                for (MenuProgramFact r : rows) {
                    String f = r.getControllerName() == null ? null : settings.getCommonControllers().get(r.getControllerName());
                    if (f != null) {
                        features.add(f);
                    }
                }
                c.menu().setCommonFeatures(features.isEmpty() ? null : Texts.cut(String.join(", ", features), 500));
            }
        }
        decide.applyMenuPrograms(facts.menuPrograms);
        decide.applyLocators(facts.elements, screens);
        List<UserDecision> missing = decide.report(issues);

        // ---- stats
        Map<String, Object> st = facts.stats;
        st.put("feMenus", facts.menus.size());
        st.put("feMenuRows", rowMenus.size());
        st.put("feCalls", facts.calls.size());
        st.put("feCallStatus", statusCount);
        st.put("feCallMatchRate", facts.calls.isEmpty() ? 100.0
                : Math.round(statusCount.getOrDefault("MATCHED", 0) * 1000.0 / facts.calls.size()) / 10.0);
        st.put("feMenuScreens", facts.menuScreens.size());
        st.put("feMenuPrograms", facts.menuPrograms.size());
        st.put("feMenusUnimplemented", facts.menuPrograms.stream().filter(r -> "UNIMPLEMENTED".equals(r.getMapStatus())).count());
        st.put("feDecisionsMissing", missing.size());
    }

    /** legacyPaths tables of the React configs, keyed like a menu's ENTRY_URL_NORM. */
    @SuppressWarnings("unchecked")
    private Map<String, String> routeAliases(FrontendFacts facts) {
        Set<String> contexts = allContextPaths(facts);
        Map<String, String> out = new HashMap<>();
        for (var c : facts.configs.values()) {
            if (c.getExtra().get(ReactAdapter.ROUTE_ALIASES) instanceof Map<?, ?> m) {
                ((Map<String, String>) m).forEach((from, to) -> out.putIfAbsent(UrlNormalizer.normalize(from, contexts).norm(), to));
            }
        }
        facts.stats.put("feRouteAliases", out.size());
        return out;
    }

    private Set<String> allContextPaths(FrontendFacts facts) {
        Set<String> out = new LinkedHashSet<>(settings.getContextPaths());
        facts.configs.values().forEach(c -> out.addAll(c.getContextPaths()));
        return out;
    }

    /** Menu screens of one menu in display order (report helper). */
    public static List<MenuScreenFact> screensOf(List<MenuScreenFact> rows, String menuId) {
        return rows.stream().filter(r -> r.getMenuId().equals(menuId))
                .sorted((a, b) -> Integer.compare(a.getDisplayOrder(), b.getDisplayOrder())).toList();
    }
}
