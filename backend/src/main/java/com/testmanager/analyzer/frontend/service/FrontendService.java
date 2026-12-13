package com.testmanager.analyzer.frontend.service;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.FrontendFacts;
import com.testmanager.analyzer.frontend.link.HandlerMatcher;
import com.testmanager.analyzer.frontend.menu.FileMenuSource;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.CaptureEventFact;
import com.testmanager.analyzer.frontend.model.CaptureFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.frontend.report.GoldSetComparator;
import com.testmanager.analyzer.frontend.report.MenuProgramReport;
import com.testmanager.analyzer.frontend.report.MenuScreenReport;
import com.testmanager.analyzer.frontend.runtime.ActionRequestCorrelator;
import com.testmanager.analyzer.frontend.runtime.CaptureIngestService;
import com.testmanager.analyzer.frontend.runtime.CaptureMasker;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.BatchWriter;
import com.testmanager.analyzer.persist.FrontendFactMapper;
import com.testmanager.analyzer.persist.FrontendQueryMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.persist.SequenceIdGenerator;
import com.testmanager.analyzer.run.FrontendStages;

/**
 * Reads and actions behind the frontend API (design 11.1): menu/screen/program views, 표1·표2
 * reports, gold-set comparison, menu CSV import, USER_FE_MAPPING decisions and runtime captures.
 */
@Service
public class FrontendService {

    private static final Set<String> KINDS = Set.of("MENU_SCREEN", "API_CALL", "MENU_PROGRAM", "ELEMENT_LOCATOR", "SCREEN_TYPE", "MENU");
    private static final Set<String> ACTIONS = Set.of("CONFIRM", "ADD", "EXCLUDE", "OVERRIDE");

    private final AnalyzerProperties props;
    private final AnalysisRunMapper runs;
    private final FrontendFactMapper facts;
    private final FrontendQueryMapper query;
    private final BatchWriter writer;
    /** RUN settings (snapshot) and the system's effective settings (charset), system_info_manager 5.4. Null in unit tests. */
    private final com.testmanager.analyzer.run.RunSettings runSettings;
    private final com.testmanager.analyzer.system.rule.EffectiveSettingsResolver systemSettings;

    public FrontendService(AnalyzerProperties props, AnalysisRunMapper runs, FrontendFactMapper facts, FrontendQueryMapper query,
                           BatchWriter writer) {
        this(props, runs, facts, query, writer, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public FrontendService(AnalyzerProperties props, AnalysisRunMapper runs, FrontendFactMapper facts, FrontendQueryMapper query,
                           BatchWriter writer, com.testmanager.analyzer.run.RunSettings runSettings,
                           com.testmanager.analyzer.system.rule.EffectiveSettingsResolver systemSettings) {
        this.runSettings = runSettings;
        this.systemSettings = systemSettings;
        this.props = props;
        this.runs = runs;
        this.facts = facts;
        this.query = query;
        this.writer = writer;
    }

    private RunRecord run(long runId) {
        RunRecord r = runs.findRun(runId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.API_004, "run " + runId + " not found");
        }
        return r;
    }

    public FrontendFacts load(long runId) {
        run(runId);
        return FrontendStages.load(facts, runId);
    }

    // ------------------------------------------------------------ views

    public List<Map<String, Object>> menus(long runId, String group, String q, String status) {
        FrontendFacts f = load(runId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (MenuFact m : f.menus) {
            String g = (m.getSystemName() == null ? "" : m.getSystemName() + " / ") + (m.getMenuGroupName() == null ? "" : m.getMenuGroupName());
            if (group != null && !g.contains(group)) {
                continue;
            }
            if (q != null && !(m.getMenuId() + " " + m.getMenuName() + " " + m.getEntryUrl()).toLowerCase().contains(q.toLowerCase())) {
                continue;
            }
            List<MenuProgramFact> progs = f.menuPrograms.stream().filter(p -> p.getMenuId().equals(m.getMenuId())).toList();
            String mapStatus = progs.stream().filter(p -> "ENTRY".equals(p.getRoleType()) || "NONE".equals(p.getRoleType()))
                    .map(MenuProgramFact::getMapStatus).findFirst().orElse(m.getEntryUrl() == null ? null : "UNIMPLEMENTED");
            if (status != null && !status.equals(mapStatus)) {
                continue;
            }
            Map<String, Object> row = JsonUtil.toMap(JsonUtil.toJson(m));
            row.put("group", g);
            row.put("screenCount", f.menuScreens.stream().filter(s -> s.getMenuId().equals(m.getMenuId())).count());
            row.put("programCount", progs.size());
            row.put("mapStatus", mapStatus);
            out.add(row);
        }
        out.sort(Comparator.comparing(r -> r.get("sortOrder") == null ? Integer.MAX_VALUE : ((Number) r.get("sortOrder")).intValue()));
        return out;
    }

    public List<Map<String, Object>> menuScreens(long runId, String menuId) {
        FrontendFacts f = load(runId);
        List<Map<String, Object>> out = new ArrayList<>();
        f.menuScreens.stream().filter(r -> r.getMenuId().equals(menuId)).sorted(Comparator.comparingInt(MenuScreenFact::getDisplayOrder))
                .forEach(r -> {
                    Map<String, Object> row = JsonUtil.toMap(JsonUtil.toJson(r));
                    ScreenFact s = f.screen(r.getScreenId());
                    row.put("screen", s);
                    List<Object> path = new ArrayList<>();
                    for (Object id : JsonUtil.toList(r.getPathJson())) {
                        ScreenFact p = f.screen(((Number) id).longValue());
                        path.add(p == null ? id : p.getFolderPath() + p.getFileName());
                    }
                    row.put("path", path);
                    out.add(row);
                });
        return out;
    }

    public List<MenuProgramFact> menuPrograms(long runId, String menuId) {
        return load(runId).menuPrograms.stream().filter(r -> r.getMenuId().equals(menuId))
                .sorted(Comparator.comparingInt(MenuProgramFact::getRowSeq)).toList();
    }

    public Map<String, Object> screen(long runId, long screenId) {
        FrontendFacts f = load(runId);
        ScreenFact s = f.screen(screenId);
        if (s == null) {
            throw new AnalyzerException(ErrorCode.API_004, "screen " + screenId + " not found");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("screen", s);
        out.put("elements", f.elements.stream().filter(e -> e.getScreenId() == screenId).toList());
        out.put("events", f.events.stream().filter(e -> e.getScreenId() == screenId).toList());
        List<Map<String, Object>> calls = new ArrayList<>();
        for (ApiCallFact c : f.calls) {
            if (c.getScreenId() == screenId) {
                Map<String, Object> row = JsonUtil.toMap(JsonUtil.toJson(c));
                row.put("params", c.getParams());
                calls.add(row);
            }
        }
        out.put("calls", calls);
        out.put("relsFrom", f.rels.stream().filter(r -> r.getFromScreenId() == screenId).toList());
        out.put("relsTo", f.rels.stream().filter(r -> Objects.equals(r.getToScreenId(), screenId)).toList());
        out.put("menus", f.menuScreens.stream().filter(r -> r.getScreenId() == screenId).map(MenuScreenFact::getMenuId).distinct().toList());
        return out;
    }

    public List<ApiCallFact> calls(long runId, String matchStatus) {
        return load(runId).calls.stream()
                .filter(c -> matchStatus == null ? !"MATCHED".equals(c.getMatchStatus()) : matchStatus.equals(c.getMatchStatus())).toList();
    }

    // ------------------------------------------------------------ reports

    public String menuScreenReport(long runId, String format) {
        FrontendFacts f = load(runId);
        boolean leaf = settings(runId).getFrontend().getMenu().isLeafOnly();
        return "csv".equals(format) ? MenuScreenReport.csv(f.menus, f.screens, f.menuScreens, leaf)
                : MenuScreenReport.markdown(f.menus, f.screens, f.menuScreens, leaf);
    }

    public String menuProgramReport(long runId, String format) {
        FrontendFacts f = load(runId);
        boolean leaf = settings(runId).getFrontend().getMenu().isLeafOnly();
        return "csv".equals(format) ? MenuProgramReport.csv(f.menus, f.menuPrograms, leaf) : MenuProgramReport.markdown(f.menus, f.menuPrograms, leaf);
    }

    public String goldDiff(long runId) {
        RunRecord r = run(runId);
        Path gold = goldFile(r.getProjectCode());
        if (!Files.isRegularFile(gold)) {
            throw new AnalyzerException(ErrorCode.API_004, "정답 기준 표가 등록되지 않음: POST /api/v1/projects/" + r.getProjectCode() + "/fe/gold");
        }
        FrontendFacts f = FrontendStages.load(facts, runId);
        try {
            GoldSetComparator.Gold g = GoldSetComparator.readGold(Files.readString(gold, StandardCharsets.UTF_8));
            return GoldSetComparator.markdown(GoldSetComparator.compare(g, f.screens, f.menuScreens, f.menuPrograms));
        } catch (IOException e) {
            throw new AnalyzerException(ErrorCode.API_001, "정답 기준 표를 읽지 못함: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------ project files

    /** Stores the menu CSV used by the next RUN of the project (MENU_SOURCE=FILE, uploaded file wins). */
    public Map<String, Object> importMenus(String projectCode, byte[] bytes, String fileName) {
        checkProject(projectCode);
        if (fileName != null && fileName.toLowerCase().matches(".*\\.xlsx?$")) {
            throw new AnalyzerException(ErrorCode.API_001, "엑셀은 CSV(UTF-8)로 저장해 올려 주세요");
        }
        String text = decode(bytes, projectCode);
        List<MenuFact> menus = FileMenuSource.parse(text, fileName == null ? "upload.csv" : fileName);
        if (menus.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "메뉴 행을 찾지 못함 (메뉴ID·메뉴명 열 필요)");
        }
        write(menuFile(projectCode), text);
        return Map.of("projectCode", projectCode, "menus", menus.size(),
                "withEntryUrl", menus.stream().filter(m -> m.getEntryUrl() != null).count());
    }

    /**
     * Stores the result of a menu SELECT run on the target DB as the project's menu CSV, and keeps the
     * query text ({project}.sql) so the work-order screen can show it again.
     */
    public Map<String, Object> importMenuRows(String projectCode, List<String> columns, List<List<Object>> rows, String queryText) {
        checkProject(projectCode);
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(",", columns.stream().map(FrontendService::csvCell).toList())).append("\r\n");
        for (List<Object> r : rows) {
            List<String> cells = new ArrayList<>(r.size());
            for (Object v : r) {
                cells.add(csvCell(v == null ? "" : String.valueOf(v)));
            }
            csv.append(String.join(",", cells)).append("\r\n");
        }
        Map<String, Object> out = new LinkedHashMap<>(importMenus(projectCode, csv.toString().getBytes(StandardCharsets.UTF_8), "query.csv"));
        if (queryText != null && !queryText.isBlank()) {
            write(menuQueryFile(projectCode), queryText);
        }
        out.put("rows", rows.size());
        return out;
    }

    /** What the next RUN of the project will use as its menu source, with a preview of the stored CSV. */
    public Map<String, Object> menuSource(String projectCode) {
        checkProject(projectCode);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("projectCode", projectCode);
        AnalyzerProperties.Menu cfg = props.getFrontend().getMenu();
        out.put("serverSource", cfg.getSource() == null ? "FILE" : cfg.getSource());
        out.put("serverFile", cfg.getFile());
        Path f = menuFile(projectCode);
        out.put("uploaded", Files.isRegularFile(f));
        Path q = menuQueryFile(projectCode);
        try {
            if (Files.isRegularFile(q)) {
                out.put("query", Files.readString(q, StandardCharsets.UTF_8));
            }
            if (Files.isRegularFile(f)) {
                out.put("updatedAt", Files.getLastModifiedTime(f).toInstant().toString());
                out.put("bytes", Files.size(f));
                List<MenuFact> menus = FileMenuSource.parse(decode(Files.readAllBytes(f), projectCode), f.getFileName().toString());
                out.put("menus", menus.size());
                out.put("withEntryUrl", menus.stream().filter(m -> m.getEntryUrl() != null).count());
                List<Map<String, Object>> preview = new ArrayList<>();
                for (MenuFact m : menus) {
                    if (preview.size() >= 300) {
                        break;
                    }
                    Map<String, Object> p = new LinkedHashMap<>();
                    p.put("menuId", m.getMenuId());
                    p.put("parentMenuId", m.getParentMenuId());
                    p.put("menuLevel", m.getMenuLevel());
                    p.put("menuName", m.getMenuName());
                    p.put("entryUrl", m.getEntryUrl());
                    p.put("sortOrder", m.getSortOrder());
                    preview.add(p);
                }
                out.put("preview", preview);
            }
        } catch (IOException e) {
            throw new AnalyzerException(ErrorCode.API_001, "메뉴 파일 읽기 실패: " + e.getMessage(), e);
        }
        return out;
    }

    /** Removes the project's stored menu CSV (the server-wide menu setting applies again). */
    public void deleteMenus(String projectCode) {
        checkProject(projectCode);
        try {
            Files.deleteIfExists(menuFile(projectCode));
        } catch (IOException e) {
            throw new AnalyzerException(ErrorCode.API_001, "메뉴 파일 삭제 실패: " + e.getMessage(), e);
        }
    }

    private Path menuFile(String projectCode) {
        return Path.of(props.getWorkspaceDir(), "menus", projectCode + ".csv");
    }

    private Path menuQueryFile(String projectCode) {
        return Path.of(props.getWorkspaceDir(), "menus", projectCode + ".sql");
    }

    private static String csvCell(String s) {
        String v = s.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ');
        return v.contains(",") || v.contains("\"") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    /** Stores the 표1·표2 written by the business owners (gold set, design 13.3). */
    public Map<String, Object> importGold(String projectCode, byte[] bytes) {
        checkProject(projectCode);
        String text = decode(bytes, projectCode);
        GoldSetComparator.Gold g = GoldSetComparator.readGold(text);
        write(goldFile(projectCode), text);
        return Map.of("projectCode", projectCode, "screenMenus", g.screens().size(), "programMenus", g.controllers().size());
    }

    private Path goldFile(String projectCode) {
        return Path.of(props.getWorkspaceDir(), "gold", projectCode + ".csv");
    }

    // ------------------------------------------------------------ decisions

    public List<UserDecision> decisions(String projectCode, boolean activeOnly) {
        checkProject(projectCode);
        return query.selectDecisions(projectCode, activeOnly);
    }

    public UserDecision addDecision(String projectCode, UserDecision d, String user) {
        checkProject(projectCode);
        if (d.getTargetKind() == null || !KINDS.contains(d.getTargetKind())) {
            throw new AnalyzerException(ErrorCode.API_001, "targetKind must be one of " + KINDS);
        }
        if (d.getAction() == null || !ACTIONS.contains(d.getAction())) {
            throw new AnalyzerException(ErrorCode.API_001, "action must be one of " + ACTIONS);
        }
        if (d.getTargetKey() == null || d.getTargetKey().isBlank() || d.getTargetKey().length() > 2000) {
            throw new AnalyzerException(ErrorCode.API_001, "targetKey is required (max 2000)");
        }
        if (d.getValueJson() != null && !d.getValueJson().isBlank()) {
            try {
                JsonUtil.toMap(d.getValueJson());
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, "valueJson must be a JSON object");
            }
        } else {
            d.setValueJson(null);
        }
        d.setProjectCode(projectCode);
        d.setMemo(Texts.cut(d.getMemo(), 1000));
        d.setDecidedBy(Texts.cut(user == null ? "anonymous" : user, 100));
        query.insertDecision(d);
        return d.getDecisionId() == null ? d : query.findDecision(d.getDecisionId());
    }

    public void deactivateDecision(String projectCode, long decisionId, String user) {
        UserDecision d = query.findDecision(decisionId);
        if (d == null || !projectCode.equals(d.getProjectCode())) {
            throw new AnalyzerException(ErrorCode.API_004, "decision " + decisionId + " not found");
        }
        query.deactivateDecision(decisionId, Texts.cut(user == null ? "anonymous" : user, 100));
    }

    // ------------------------------------------------------------ captures

    /** Stores, masks and loads a runtime capture (design 7): events, new RUNTIME calls, stats. */
    public CaptureFact ingestCapture(long runId, byte[] bytes, String baseUrl, String menuId, String tool, String user) {
        RunRecord r = run(runId);
        if (!"COMPLETED".equals(r.getStatus())) {
            throw new AnalyzerException(ErrorCode.API_001, "완료된 RUN에만 수집 결과를 올릴 수 있음");
        }
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "baseUrl is required");
        }
        SequenceIdGenerator ids = new SequenceIdGenerator(runs);
        CaptureFact cap = new CaptureFact();
        cap.setCaptureId(ids.getAsLong());
        cap.setMenuId(menuId == null || menuId.isBlank() ? null : Texts.cut(menuId, 50));
        cap.setBaseUrl(Texts.cut(baseUrl, 1000));
        cap.setCaptureTool(tool == null ? "PW_RECORDER" : tool);
        cap.setMaskRuleVer(CaptureMasker.RULE_VERSION);
        cap.setCapturedBy(Texts.cut(user == null ? "anonymous" : user, 100));
        cap.setStatus("UPLOADED");
        FrontendFacts f = FrontendStages.load(facts, runId);
        AnalyzerProperties.RuntimeCapture rc = props.getFrontend().getRuntime();
        CaptureMasker masker = new CaptureMasker(rc.getMaskHeaders());
        // keep only the masked lines: raw values never reach the disk of the analyzer
        StringBuilder masked = new StringBuilder();
        for (String line : decode(bytes, r.getProjectCode()).split("\\r?\\n")) {
            if (!line.isBlank()) {
                try {
                    masked.append(JsonUtil.toJson(masker.mask(JsonUtil.toMap(line)))).append('\n');
                } catch (RuntimeException e) {
                    // unreadable line: skipped and counted by the ingest
                    masked.append("{}\n");
                }
            }
        }
        Path file = Path.of(props.getWorkspaceDir(), "captures", String.valueOf(runId), cap.getCaptureId() + ".jsonl");
        write(file, masked.toString());
        cap.setFilePath(Texts.cut(file.toString(), 1000));

        long backendRun = "FRONTEND".equals(r.getSourceKind()) && r.getLinkedRunId() != null ? r.getLinkedRunId() : runId;
        List<MethodFact> handlers = query.selectMethods(backendRun).stream()
                .filter(m -> m.getEntryType() == com.testmanager.analyzer.model.EntryType.REST && m.getUrlPath() != null && !m.getUrlPath().isBlank())
                .toList();
        AnalyzerProperties runSet = settings(runId);
        String suffix = runSet.getFrontend().getJsp().getUrlSuffix();
        Set<String> ctxPaths = new LinkedHashSet<>(runSet.getFrontend().getContextPaths());
        String basePath = baseUrl.replaceFirst("^[a-zA-Z]+://[^/]+", "").replaceAll("/+$", "");
        if (!basePath.isEmpty()) {
            ctxPaths.add(basePath);
        }
        CaptureIngestService ingest = new CaptureIngestService(masker, new ActionRequestCorrelator(rc.getSettleMs()));
        CaptureIngestService.Result res = ingest.ingest(cap.getCaptureId(), masked.toString(),
                new CaptureIngestService.Input(f.screens, f.elements, f.events, f.calls, f.viewResolves,
                        new HandlerMatcher(handlers, suffix), ctxPaths, List.of()), ids);
        Map<String, Object> stats = new LinkedHashMap<>(res.stats());
        stats.put("notExecutedCallIds", res.notExecutedCallIds().size() > 200 ? res.notExecutedCallIds().subList(0, 200) : res.notExecutedCallIds());
        cap.setStatus("INGESTED");
        cap.setStatsJson(JsonUtil.toJson(stats));
        writer.inTransaction(b -> {
            b.fe(m -> m.insertCapture(runId, cap));
            for (CaptureEventFact e : res.events()) {
                b.fe(m -> m.insertCaptureEvent(runId, e));
            }
            for (ApiCallFact c : res.newCalls()) {
                b.fe(m -> m.insertCall(runId, c));
            }
        });
        return cap;
    }

    // ------------------------------------------------------------ helpers

    private static void checkProject(String projectCode) {
        if (projectCode == null || !projectCode.matches("[A-Za-z0-9_.-]{1,50}")) {
            throw new AnalyzerException(ErrorCode.API_001, "invalid project code");
        }
    }

    /** Settings the RUN ran with (snapshot), or the global ones in unit tests. */
    private AnalyzerProperties settings(long runId) {
        return runSettings == null ? props : runSettings.of(runId);
    }

    /** UTF-8, else the system's charset (system / global charset, system_info_manager 5.4). */
    private String decode(byte[] bytes, String projectCode) {
        String s = new String(bytes, StandardCharsets.UTF_8);
        if (s.contains("�")) {
            String cs = systemSettings == null || projectCode == null ? props.getCharsetFallback()
                    : systemSettings.resolve(projectCode, null, null).settings().getCharsetFallback();
            s = new String(bytes, Charset.forName(cs));
        }
        return s.startsWith("﻿") ? s.substring(1) : s;
    }

    private static void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AnalyzerException(ErrorCode.API_001, "파일 저장 실패: " + e.getMessage(), e);
        }
    }
}
