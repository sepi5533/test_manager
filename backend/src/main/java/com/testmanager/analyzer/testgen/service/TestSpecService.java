package com.testmanager.analyzer.testgen.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecJson;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.persist.SpecRepository;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.testgen.sql.SqlGuard;
import com.testmanager.analyzer.userflow.HitlException;
import com.testmanager.analyzer.userflow.model.UfHeader;
import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

/**
 * Review / edit / confirm of test specs (step4 13장, API 5–24). Every write compares the scenario's
 * LOCK_VERSION when the client sends it, bumps it, and logs changed fields in TB_TEST_SPEC_EDIT_LOG.
 * Only DRAFT specs are edited; a READY spec goes back to DRAFT through API 8.
 */
@Service
public class TestSpecService {

    static final Set<String> TYPES = Set.of("NORMAL", "ALTERNATE", "EXCEPTION", "BOUNDARY");
    static final Set<String> CHANNELS = Set.of("UI", "API", "MQ", "BATCH", "UNIT");
    static final Set<String> PRIORITIES = Set.of("H", "M", "L");
    static final Set<String> EXPECTS = Set.of("REFLECTED", "NOT_REFLECTED", "ERROR_LOGGED");
    static final Set<String> ACTIONS = Set.of("OPEN_MENU", "UI_INPUT", "UI_ACTION", "API_CALL", "MQ_SEND", "BATCH_RUN", "UNIT_CALL", "VERIFY_DB",
            "VERIFY_EXT", "VERIFY_UI", "VERIFY_DIFF");
    static final Set<String> MATCH_TYPES = Set.of("URL_PREFIX", "PACKAGE_PREFIX", "MENU_PATH_PREFIX", "FLOW_KEY");
    static final long MAX_CSV_BYTES = 10L * 1024 * 1024;

    private final AnalyzerProperties props;
    private final SpecRepository repo;
    private final TestSpecMapper mapper;
    private final IdAllocator ids;
    private final TestGenRunService runs;
    private final UserFlowMapper userFlows;
    private final com.testmanager.analyzer.system.ModuleScopeService moduleScope;

    private final RequirementService requirements;

    public TestSpecService(AnalyzerProperties props, SpecRepository repo, IdAllocator ids, TestGenRunService runs, UserFlowMapper userFlows,
                           com.testmanager.analyzer.system.ModuleScopeService moduleScope, RequirementService requirements) {
        this.moduleScope = moduleScope;
        this.requirements = requirements;
        this.props = props;
        this.userFlows = userFlows;
        this.repo = repo;
        this.mapper = repo.mapper();
        this.ids = ids;
        this.runs = runs;
    }

    // ================================================================== 5, 6

    public Map<String, Object> list(String projectCode, String q, String bizCode, String status, Boolean stale, int page, int size) {
        return list(projectCode, q, bizCode, status, stale, null, null, false, page, size);
    }

    public Map<String, Object> list(String projectCode, String q, String bizCode, String status, Boolean stale, List<String> modules,
                                    int page, int size) {
        return list(projectCode, q, bizCode, status, stale, modules, null, false, page, size);
    }

    /**
     * Scenario list; modules (business module codes) narrows it to the scenarios of flows in those modules, analysisRunId to
     * the scenarios generated from that analysis RUN's confirmed flows (otherRuns: those of every other RUN, not regenerated yet).
     */
    public Map<String, Object> list(String projectCode, String q, String bizCode, String status, Boolean stale, List<String> modules,
                                    Long analysisRunId, boolean otherRuns, int page, int size) {
        List<List<String>> chunks = null;
        if (modules != null && !modules.isEmpty()) {
            try {
                chunks = com.testmanager.analyzer.system.ModuleScopeService.chunks(moduleScope.flowKeyHashes(projectCode, modules), "-");
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, e.getMessage());
            }
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> r : mapper.selectScenarios(projectCode, q, bizCode, status, stale, chunks, analysisRunId, otherRuns, page * size, size)) {
            Map<String, Object> m = new LinkedHashMap<>(r);
            Object latest = r.get("latestUflowId");
            boolean isStale = "Y".equals(r.get("staleYn")) || latest != null && ((Number) latest).longValue() != ((Number) r.get("flowId")).longValue();
            m.put("stale", isStale);
            items.add(m);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", items);
        out.put("total", mapper.countScenarios(projectCode, q, bizCode, status, stale, chunks, analysisRunId, otherRuns));
        if (analysisRunId != null) {
            Map<String, Object> rc = new LinkedHashMap<>();
            rc.put("analysisRunId", analysisRunId);
            rc.put("thisRun", mapper.countScenarios(projectCode, null, null, null, null, null, analysisRunId, false));
            rc.put("otherRuns", mapper.countScenarios(projectCode, null, null, null, null, null, analysisRunId, true));
            out.put("runCounts", rc);
        }
        out.put("page", page);
        out.put("size", size);
        return out;
    }

    public Map<String, Object> detail(String scenarioId) {
        Spec.Scenario s = require(scenarioId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenario", SpecJson.scenario(s, false, false));
        List<Map<String, Object>> cases = new ArrayList<>();
        s.getCases().forEach(c -> cases.add(SpecJson.caseMap(c, true)));
        out.put("cases", cases);
        out.put("validation", SpecValidator.validate(s).toMap());
        Map<String, Object> origin = new LinkedHashMap<>();
        origin.put("bizCodeSource", String.valueOf(s.getOrigin().get("bizCodeSource")));
        origin.put("genWarnings", s.getOrigin().getOrDefault("genWarnings", List.of()));
        origin.put("caseRules", s.getOrigin().get("caseRules"));
        out.put("origin", origin);
        out.put("latestFlow", latestFlow(s));
        return out;
    }

    private Map<String, Object> latestFlow(Spec.Scenario s) {
        for (Map<String, Object> f : mapper.selectConfirmedFlows(s.getProjectCode(), null, null)) {
            if (s.getFlowKeyHash().equals(f.get("flowKeyHash"))) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("uflowId", f.get("uflowId"));
                m.put("versionNo", f.get("versionNo"));
                m.put("baseFlowId", f.get("baseFlowId"));
                return m;
            }
        }
        return null;
    }

    // ================================================================== 7, 8, 9

    @Transactional
    public Map<String, Object> updateScenario(String scenarioId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Scenario s = editable(scenarioId, lockOf(body));
        String before = s.getScenarioName();
        Object reqBefore = s.head("reqId");
        if (body.containsKey("scenarioName")) {
            String name = text(body.get("scenarioName"), 255, "scenarioName");
            if (name == null || name.isBlank()) {
                throw invalid("시나리오명은 필수");
            }
            repo.editLog(scenarioId, null, null, null, "SCENARIO_NAME", before, name, s.getSource(), user);
            s.setScenarioName(name);
        }
        if (body.containsKey("bizDesc")) {
            String v = text(body.get("bizDesc"), 4000, "bizDesc");
            repo.editLog(scenarioId, null, null, null, "BIZ_DESC", s.getBizDesc(), v, s.getSource(), user);
            s.setBizDesc(v);
        }
        if (body.containsKey("procProcedure")) {
            String v = text(body.get("procProcedure"), 4000, "procProcedure");
            repo.editLog(scenarioId, null, null, null, "PROC_PROCEDURE", s.getProcProcedure(), v, s.getSource(), user);
            s.setProcProcedure(v);
        }
        if (body.containsKey("ownerId")) {
            String v = text(body.get("ownerId"), 100, "ownerId");
            repo.editLog(scenarioId, null, null, null, "OWNER_ID", s.getOwnerId(), v, "USER", user);
            s.setOwnerId(v);
        }
        if (body.get("header") instanceof Map<?, ?> h) {
            for (Map.Entry<?, ?> e : h.entrySet()) {
                String k = String.valueOf(e.getKey());
                Integer max = SCENARIO_HEADER.get(k);
                if (max == null) {
                    throw invalid("편집할 수 없는 머리 항목: " + k);
                }
                String v = text(e.getValue(), max, k);
                if (v != null && v.isBlank()) {
                    v = null;
                }
                if ("testType".equals(k) && v != null && !Set.of("FUNC", "INTEGRATION", "BATCH", "SECURITY", "API", "UNIT").contains(v)) {
                    throw invalid("testType 값 오류: " + v);
                }
                if ("riskLevel".equals(k) && v != null && !PRIORITIES.contains(v)) {
                    throw invalid("riskLevel 값 오류: " + v);
                }
                if (!Objects.equals(s.head(k), v)) {
                    repo.editLog(scenarioId, null, null, null, "HEADER." + k, s.head(k), v, "USER", user);
                    s.getHeader().put(k, v);
                }
            }
        }
        s.setReviewStatus("NONE");
        s.setModId(user);
        s.setValidation(SpecValidator.validate(s).toMap());
        if (mapper.updateScenario(s, s.getLockVersion()) != 1) {
            throw conflict(scenarioId);
        }
        Object reqAfter = s.head("reqId");
        if (!Objects.equals(reqBefore, reqAfter)) { // TCs without their own requirement ID follow the scenario
            requirements.followScenario(scenarioId, reqBefore == null ? null : String.valueOf(reqBefore), reqAfter == null ? null : String.valueOf(reqAfter), false);
        }
        return Map.of("lockVersion", s.getLockVersion() + 1);
    }

    @Transactional
    public Map<String, Object> startEdit(String scenarioId, Long lockVersion, String user) {
        requireUser(user);
        Spec.Scenario s = lockAndCheck(scenarioId, lockVersion);
        if (!"READY".equals(s.getStatus())) {
            throw state("READY 상태만 수정을 시작할 수 있음 (현재 " + s.getStatus() + ")");
        }
        mapper.setCaseStatus(scenarioId, "READY", "DRAFT");
        if (mapper.updateScenarioStatus(scenarioId, "DRAFT", user, s.getLockVersion()) != 1) {
            throw conflict(scenarioId);
        }
        mapper.reviewScenario(scenarioId, "NONE", user, null, null); // the next version is reviewed again
        return Map.of("lockVersion", s.getLockVersion() + 2, "status", "DRAFT");
    }

    // ================================================================== review (작성 → 검토 → 승인)

    /** The author asks for a review of the DRAFT; errors of the validation must be fixed first. */
    @Transactional
    public Map<String, Object> requestReview(String scenarioId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Scenario s = editable(scenarioId, lockOf(body));
        SpecValidator.Report v = SpecValidator.validate(s);
        if (!v.ok()) {
            throw new HitlException(ErrorCode.TGEN_001, "명세 검증 오류를 먼저 해결해야 검토를 요청할 수 있음").with("errors", findings(v.errors()));
        }
        String comment = body == null ? null : text(body.get("comment"), 2000, "comment");
        if (mapper.reviewScenario(scenarioId, "REQUESTED", user, comment, s.getLockVersion()) != 1) {
            throw conflict(scenarioId);
        }
        repo.editLog(scenarioId, null, null, null, "REVIEW", s.getReviewStatus(), "REQUESTED", "USER", user);
        return Map.of("lockVersion", s.getLockVersion() + 1, "reviewStatus", "REQUESTED");
    }

    /** The reviewer approves or rejects (comment required); the requester cannot review their own request. */
    @Transactional
    public Map<String, Object> review(String scenarioId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Scenario s = editable(scenarioId, lockOf(body));
        String decision = body == null || body.get("decision") == null ? null : String.valueOf(body.get("decision"));
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw invalid("decision은 APPROVED 또는 REJECTED");
        }
        if (!"REQUESTED".equals(s.getReviewStatus())) {
            throw state("검토 요청된 명세만 승인·반려할 수 있음 (현재 " + s.getReviewStatus() + ")");
        }
        if (user.equals(s.getReviewReqBy())) {
            throw state("검토를 요청한 사람은 직접 승인·반려할 수 없음 (작성자와 검토자 분리)");
        }
        String comment = text(body.get("comment"), 2000, "comment");
        if ("REJECTED".equals(decision) && (comment == null || comment.isBlank())) {
            throw invalid("반려 사유(comment)는 필수");
        }
        if (mapper.reviewScenario(scenarioId, decision, user, comment, s.getLockVersion()) != 1) {
            throw conflict(scenarioId);
        }
        repo.editLog(scenarioId, null, null, null, "REVIEW", "REQUESTED", decision + (comment == null ? "" : ": " + comment), "USER", user);
        return Map.of("lockVersion", s.getLockVersion() + 1, "reviewStatus", decision);
    }

    public Map<String, Object> validate(String scenarioId) {
        Map<String, Object> v = SpecValidator.validate(require(scenarioId)).toMap();
        mapper.storeValidation(scenarioId, JsonUtil.toJson(v)); // the list's 오류/경고 columns show the latest check
        return v;
    }

    // ================================================================== 10 confirm (13.3)

    @Transactional
    public Map<String, Object> confirm(String scenarioId, Map<String, Object> body, String user) {
        requireUser(user);
        Long lv = lockOf(body);
        String memo = body == null ? null : text(body.get("memo"), 1000, "memo");
        boolean ack = body != null && Boolean.TRUE.equals(body.get("acknowledgeWarnings"));
        Spec.Scenario s = lockAndCheck(scenarioId, lv);
        if (!"DRAFT".equals(s.getStatus())) {
            throw state("DRAFT 상태만 확정할 수 있음 (현재 " + s.getStatus() + ")");
        }
        SpecValidator.Report v = SpecValidator.validate(s);
        if (!v.ok()) {
            throw new HitlException(ErrorCode.TGEN_001, "명세 검증 실패").with("errors", findings(v.errors())).with("warnings",
                    findings(v.warnings()));
        }
        if (!v.warnings().isEmpty() && !ack) {
            throw new HitlException(ErrorCode.TGEN_005, "경고 확인 필요").with("warnings", findings(v.warnings()));
        }
        if (props.getTestgen().isRequireReview() && !"APPROVED".equals(s.getReviewStatus())) {
            throw state("검토 승인 후 확정할 수 있음 (현재 검토 상태 " + s.getReviewStatus() + ") — [검토 요청] 후 다른 담당자가 승인");
        }
        int version = s.getSpecVersion() + 1;
        s.setSpecVersion(version);
        s.setStatus("READY");
        for (Spec.Case c : s.getCases()) {
            if (!"RETIRED".equals(c.getStatus())) {
                c.setStatus("READY");
                c.setNewYn("N");
                c.setEverReadyYn("Y");
            }
        }
        Map<String, Object> snap = SpecJson.scenario(s, true, false);
        snap.put("confirmedBy", user);
        Map<String, Object> stats = specStats(s);
        mapper.insertSnapshot(scenarioId, version, s.getFlowId(), s.getFlowVersionNo(), JsonUtil.toJson(snap), JsonUtil.toJson(stats), memo,
                user);
        mapper.confirmCases(scenarioId);
        if (mapper.confirmScenario(scenarioId, version, user, s.getLockVersion()) != 1) {
            throw conflict(scenarioId);
        }
        mapper.touchScenario(scenarioId, user, JsonUtil.toJson(v.toMap()));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarioId", scenarioId);
        out.put("specVersion", version);
        out.put("caseCount", stats.get("caseCount"));
        out.put("queryCount", stats.get("queryCount"));
        out.put("lockVersion", s.getLockVersion() + 2);
        return out;
    }

    static Map<String, Object> specStats(Spec.Scenario s) {
        int cases = 0;
        int queries = 0;
        Map<String, Integer> mix = new LinkedHashMap<>();
        int edited = 0;
        for (Spec.Case c : s.getCases()) {
            if ("RETIRED".equals(c.getStatus())) {
                continue;
            }
            cases++;
            mix.merge(c.getTcType(), 1, Integer::sum);
            if (Boolean.TRUE.equals(SpecJson.caseMap(c, false).get("edited"))) {
                edited++;
            }
            for (Spec.Step st : c.getSteps()) {
                queries += st.getQueries().size();
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("caseCount", cases);
        m.put("queryCount", queries);
        m.put("typeMix", mix);
        m.put("acceptRate", cases == 0 ? 1.0 : Math.round(1000.0 * (cases - edited) / cases) / 1000.0);
        return m;
    }

    // ================================================================== 11, 12

    public Map<String, Object> regenerate(String scenarioId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Scenario s = require(scenarioId);
        boolean revive = body != null && Boolean.TRUE.equals(body.get("reviveRetired"));
        if ("RETIRED".equals(s.getStatus()) && !revive) {
            throw state("폐기된 시나리오는 복원(reviveRetired) 옵션으로만 재생성할 수 있음");
        }
        Map<String, Object> latest = latestFlow(s);
        if (latest == null) {
            throw new HitlException(ErrorCode.TGEN_002, "같은 흐름 키의 확정 흐름 없음");
        }
        String aiMode = body == null || body.get("aiMode") == null ? null : String.valueOf(body.get("aiMode"));
        Integer maxCases = body == null || !(body.get("maxCases") instanceof Number n) ? null : n.intValue();
        Long lv = lockOf(body);
        return runs.create(s.getProjectCode(), new TestGenRunService.RunRequest("FLOWS",
                List.of(((Number) latest.get("uflowId")).longValue()), null, "REGENERATE", aiMode, maxCases,
                lv != null ? lv : s.getLockVersion(), null, null, null, revive), user);
    }

    /** @return true when deleted, false when retired */
    @Transactional
    public boolean delete(String scenarioId, String user) {
        requireUser(user);
        Spec.Scenario s = lockAndCheck(scenarioId, null);
        if (s.getSpecVersion() == 0 && s.getCases().stream().allMatch(c -> mapper.countResults(c.getTcId()) == 0)) {
            for (Spec.Case c : s.getCases()) {
                mapper.deleteCase(c.getTcId());
            }
            if (mapper.deleteScenario(scenarioId) != 1) {
                throw state("삭제 실패");
            }
            return true;
        }
        mapper.setCaseStatus(scenarioId, "DRAFT", "RETIRED");
        mapper.setCaseStatus(scenarioId, "READY", "RETIRED");
        mapper.updateScenarioStatus(scenarioId, "RETIRED", user, null);
        return false;
    }

    // ================================================================== 13, 14

    public List<Map<String, Object>> versions(String scenarioId) {
        require(scenarioId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : mapper.selectSnapshots(scenarioId)) {
            Map<String, Object> m = new LinkedHashMap<>(r);
            m.put("stats", JsonUtil.toMap((String) m.remove("statsJson")));
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> version(String scenarioId, int specVersion) {
        String json = mapper.findSnapshotJson(scenarioId, specVersion);
        if (json == null) {
            throw new HitlException(ErrorCode.TGEN_002, "명세 버전 없음: " + scenarioId + " v" + specVersion);
        }
        return JsonUtil.toMap(json);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> diff(String scenarioId, int v, int against) {
        Map<String, Object> a = version(scenarioId, against);
        Map<String, Object> b = version(scenarioId, v);
        Map<String, Map<String, Object>> ac = byTc((List<Map<String, Object>>) a.get("cases"));
        Map<String, Map<String, Object>> bc = byTc((List<Map<String, Object>>) b.get("cases"));
        List<Map<String, Object>> cases = new ArrayList<>();
        Set<String> all = new LinkedHashSet<>(ac.keySet());
        all.addAll(bc.keySet());
        for (String id : all) {
            Map<String, Object> o = ac.get(id);
            Map<String, Object> n = bc.get(id);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tcId", id);
            if (o == null) {
                row.put("status", "ADDED");
                row.put("tcName", n.get("tcName"));
            } else if (n == null) {
                row.put("status", "REMOVED");
                row.put("tcName", o.get("tcName"));
            } else {
                List<Map<String, Object>> changes = new ArrayList<>();
                for (String f : List.of("tcName", "tcType", "purpose", "precondition", "verifyMethod", "expectedKind", "execChannel", "menuId",
                        "priority", "testerId", "reviewerId")) {
                    if (!Objects.equals(o.get(f), n.get(f))) {
                        changes.add(change(f, o.get(f), n.get(f)));
                    }
                }
                List<Map<String, Object>> os = (List<Map<String, Object>>) o.getOrDefault("steps", List.of());
                List<Map<String, Object>> ns = (List<Map<String, Object>>) n.getOrDefault("steps", List.of());
                if (os.size() != ns.size()) {
                    changes.add(change("steps", os.size() + "단계", ns.size() + "단계"));
                }
                for (int i = 0; i < Math.min(os.size(), ns.size()); i++) {
                    Map<String, Object> x = os.get(i);
                    Map<String, Object> y = ns.get(i);
                    for (String f : List.of("actionKind", "actionDesc", "input", "expectedDesc")) {
                        if (!Objects.equals(JsonUtil.toJson(x.get(f)), JsonUtil.toJson(y.get(f)))) {
                            changes.add(change("steps[" + (i + 1) + "]." + f, x.get(f), y.get(f)));
                        }
                    }
                    List<Map<String, Object>> xq = (List<Map<String, Object>>) x.getOrDefault("queries", List.of());
                    List<Map<String, Object>> yq = (List<Map<String, Object>>) y.getOrDefault("queries", List.of());
                    for (int k = 0; k < Math.max(xq.size(), yq.size()); k++) {
                        Object xs = k < xq.size() ? xq.get(k).get("verifySql") : null;
                        Object ys = k < yq.size() ? yq.get(k).get("verifySql") : null;
                        if (!Objects.equals(xs, ys)) {
                            changes.add(change("steps[" + (i + 1) + "].queries[" + (k + 1) + "].verifySql", xs, ys));
                        }
                    }
                }
                row.put("status", changes.isEmpty() ? "SAME" : "CHANGED");
                row.put("tcName", n.get("tcName"));
                row.put("changes", changes);
            }
            cases.add(row);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarioId", scenarioId);
        out.put("from", against);
        out.put("to", v);
        out.put("cases", cases);
        return out;
    }

    private static Map<String, Object> change(String field, Object before, Object after) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("field", field);
        m.put("before", before);
        m.put("after", after);
        return m;
    }

    private static Map<String, Map<String, Object>> byTc(List<Map<String, Object>> cases) {
        Map<String, Map<String, Object>> m = new LinkedHashMap<>();
        if (cases != null) {
            cases.forEach(c -> m.put(String.valueOf(c.get("tcId")), c));
        }
        return m;
    }

    // ================================================================== 15, 16

    @Transactional
    public Map<String, Object> addCase(String scenarioId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Scenario s = editable(scenarioId, lockOf(body));
        int floor = s.getCases().stream().mapToInt(Spec.Case::getTcNo).max().orElse(0);
        int no = ids.nextCaseNo(s.getProjectCode(), scenarioId, floor);
        Spec.Case c = new Spec.Case();
        c.setTcId(IdAllocator.tcId(s.getBizCode(), scenarioId, no));
        c.setScenarioId(scenarioId);
        c.setTcNo(no);
        c.setTcKey("U:" + UUID.randomUUID());
        c.setSource("USER");
        c.setNewYn("N");
        c.setExpectedKind("REFLECTED");
        c.setExecChannel(s.getCases().stream().filter(x -> !"RETIRED".equals(x.getStatus())).map(Spec.Case::getExecChannel).findFirst()
                .orElse("API"));
        c.setMenuId(s.getCases().stream().map(Spec.Case::getMenuId).filter(Objects::nonNull).findFirst().orElse(null));
        c.setTcType("NORMAL");
        c.setPriority("M");
        applyCase(c, body, scenarioId, user, false);
        if (c.getTcName() == null || c.getTcName().isBlank()) {
            throw invalid("tcName은 필수");
        }
        c.setOrigin(new LinkedHashMap<>());
        if (body.get("copyStepsFrom") != null) {
            Spec.Case src = s.getCases().stream().filter(x -> x.getTcId().equals(body.get("copyStepsFrom"))).findFirst()
                    .orElseThrow(() -> new HitlException(ErrorCode.TGEN_002, "복사할 TC 없음: " + body.get("copyStepsFrom")));
            for (Spec.Step st : src.getSteps()) {
                st.setSource("USER");
                st.getQueries().forEach(q -> q.setSqlSource("USER"));
                c.getSteps().add(st);
            }
        }
        repo.insertCase(c, user);
        repo.editLog(scenarioId, c.getTcId(), null, null, "TC_ADD", null, c.getTcName(), "USER", user);
        long lv = touch(s, user);
        return Map.of("tcId", c.getTcId(), "lockVersion", lv);
    }

    public Map<String, Object> getCase(String tcId) {
        Spec.Case c = requireCase(tcId);
        Map<String, Object> m = SpecJson.caseMap(c, true);
        Map<String, Object> sc = mapper.findScenario(c.getScenarioId());
        m.put("scenarioStatus", sc.get("status"));
        m.put("lockVersion", sc.get("lockVersion"));
        m.put("scenarioName", sc.get("scenarioName"));
        return m;
    }

    @Transactional
    public Map<String, Object> updateCase(String tcId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Case c = requireCase(tcId);
        Spec.Scenario s = editable(c.getScenarioId(), lockOf(body));
        if ("RETIRED".equals(c.getStatus())) {
            throw state("폐기된 TC는 편집할 수 없음");
        }
        applyCase(c, body, s.getScenarioId(), user, true);
        if (body.get("header") instanceof Map<?, ?> h) {
            for (Map.Entry<?, ?> e : h.entrySet()) {
                String k = String.valueOf(e.getKey());
                if (!Set.of("reqId", "testCategory", "extSystems").contains(k)) {
                    throw invalid("편집할 수 없는 TC 머리 항목: " + k);
                }
                String v = text(e.getValue(), 500, k);
                if (!Objects.equals(c.head(k), v)) {
                    repo.editLog(s.getScenarioId(), tcId, null, null, "HEADER." + k, c.head(k), v, "USER", user);
                    c.getHeader().put(k, v == null || v.isBlank() ? null : v);
                }
            }
        }
        if (body.containsKey("dataPrep")) {
            Map<String, Object> prep = dataPrep(body.get("dataPrep"));
            repo.editLog(s.getScenarioId(), tcId, null, null, "DATA_PREP", c.getDataPrepJson(), prep == null ? null : JsonUtil.toJson(prep),
                    "USER", user);
            c.setDataPrep(prep);
        }
        c.setModId(user);
        mapper.updateCase(c);
        long lv = touch(s, user);
        return Map.of("lockVersion", lv);
    }

    /** @return true when deleted, false when retired (confirmed before) */
    @Transactional
    public boolean deleteCase(String tcId, Long lockVersion, String user) {
        requireUser(user);
        Spec.Case c = requireCase(tcId);
        Spec.Scenario s = editable(c.getScenarioId(), lockVersion);
        boolean deleted;
        if ("Y".equals(c.getEverReadyYn()) || mapper.countResults(tcId) > 0) {
            c.setStatus("RETIRED");
            c.setModId(user);
            mapper.updateCase(c);
            deleted = false;
        } else {
            mapper.deleteCase(tcId);
            deleted = true;
        }
        repo.editLog(s.getScenarioId(), tcId, null, null, deleted ? "TC_DELETE" : "TC_RETIRE", c.getTcName(), null, "USER", user);
        touch(s, user);
        return deleted;
    }

    /** Editable scenario header items and their maximum lengths. */
    static final Map<String, Integer> SCENARIO_HEADER = Map.ofEntries(Map.entry("reqId", 1000), Map.entry("bizAreaName", 200),
            Map.entry("menuPath", 500), Map.entry("screenPath", 500), Map.entry("testType", 20), Map.entry("riskLevel", 1),
            Map.entry("riskReasons", 500), Map.entry("extSystems", 500), Map.entry("precondition", 2000), Map.entry("remark", 2000),
            Map.entry("coreTables", 1000), Map.entry("sideTables", 1000), Map.entry("businessSteps", 4000));

    /** Data preparation edited by a person: mode, SELECT checked by the SQL guard, map of input path → column. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> dataPrep(Object raw) {
        if (raw == null) {
            return null;
        }
        if (!(raw instanceof Map<?, ?> m)) {
            throw invalid("dataPrep은 객체 또는 null");
        }
        Map<String, Object> p = new LinkedHashMap<>((Map<String, Object>) m);
        String mode = p.get("mode") == null ? "PICK_EXISTING" : String.valueOf(p.get("mode"));
        if (!Set.of("PICK_EXISTING", "PICK_PROCESSED", "FIT_QUERY", "NONE").contains(mode)) {
            throw invalid("dataPrep.mode 값 오류: " + mode);
        }
        p.put("mode", mode);
        if ("NONE".equals(mode)) {
            return p;
        }
        if ("FIT_QUERY".equals(mode)) {
            // the screen's own SELECT (MyBatis template) and where its parameters come from: input / const / login
            String tpl = p.get("template") == null ? null : String.valueOf(p.get("template"));
            try {
                com.testmanager.analyzer.sql.SecureXmlReader.parse(tpl == null ? "" : tpl);
            } catch (Exception e) {
                throw invalid("dataPrep.template 필요 (MyBatis SELECT 템플릿 XML): " + e.getMessage());
            }
            if (!(p.get("binds") instanceof Map<?, ?> binds)) {
                throw invalid("dataPrep.binds 필요 ({파라미터: {input|const|login}})");
            }
            for (Map.Entry<?, ?> e : binds.entrySet()) {
                if (!(e.getValue() instanceof Map<?, ?> b) || !(b.containsKey("input") || b.containsKey("const") || b.containsKey("login"))) {
                    throw invalid("dataPrep.binds." + e.getKey() + " 은 {input: 경로} / {const: 값} / {login: true} 중 하나");
                }
            }
            return p;
        }
        String sql = p.get("sql") == null ? null : String.valueOf(p.get("sql"));
        if (sql == null || sql.isBlank()) {
            throw invalid("dataPrep.sql 필요 (대상 행을 고르는 SELECT)");
        }
        SqlGuard.Result g = SqlGuard.check(sql, List.of(), Set.of(), 1);
        if (!g.ok()) {
            throw new AnalyzerException(ErrorCode.TGEN_004, "데이터 준비 SQL 안전 검사 위반: "
                    + g.violations().stream().map(SqlGuard.Violation::message).reduce((a, b) -> a + "; " + b).orElse(""));
        }
        if (!(p.get("map") instanceof Map<?, ?> map) || map.isEmpty()) {
            throw invalid("dataPrep.map 필요 ({입력 경로: 조회 컬럼})");
        }
        return p;
    }

    private void applyCase(Spec.Case c, Map<String, Object> b, String scenarioId, String user, boolean log) {
        String src = c.getSource();
        setStr(c, b, "tcName", 255, Spec.Case::getTcName, Spec.Case::setTcName, "TC_NAME", null, scenarioId, user, log, src);
        setStr(c, b, "tcType", 12, Spec.Case::getTcType, Spec.Case::setTcType, "TC_TYPE", TYPES, scenarioId, user, log, src);
        setStr(c, b, "purpose", 1000, Spec.Case::getPurpose, Spec.Case::setPurpose, "PURPOSE", null, scenarioId, user, log, src);
        setStr(c, b, "precondition", 1000, Spec.Case::getPrecondition, Spec.Case::setPrecondition, "PRECONDITION", null, scenarioId, user, log,
                src);
        setStr(c, b, "verifyMethod", 1000, Spec.Case::getVerifyMethod, Spec.Case::setVerifyMethod, "VERIFY_METHOD", null, scenarioId, user,
                log, src);
        setStr(c, b, "expectedKind", 14, Spec.Case::getExpectedKind, Spec.Case::setExpectedKind, "EXPECTED_KIND", EXPECTS, scenarioId, user,
                log, src);
        setStr(c, b, "execChannel", 10, Spec.Case::getExecChannel, Spec.Case::setExecChannel, "EXEC_CHANNEL", CHANNELS, scenarioId, user,
                log, src);
        setStr(c, b, "menuId", 100, Spec.Case::getMenuId, Spec.Case::setMenuId, "MENU_ID", null, scenarioId, user, log, src);
        setStr(c, b, "startScreenKey", 500, Spec.Case::getStartScreenKey, Spec.Case::setStartScreenKey, "START_SCREEN_KEY", null, scenarioId,
                user, log, src);
        setStr(c, b, "priority", 1, Spec.Case::getPriority, Spec.Case::setPriority, "PRIORITY", PRIORITIES, scenarioId, user, log, src);
        setStr(c, b, "devId", 100, Spec.Case::getDevId, Spec.Case::setDevId, "DEV_ID", null, scenarioId, user, log, "USER");
        setStr(c, b, "testerId", 100, Spec.Case::getTesterId, Spec.Case::setTesterId, "TESTER_ID", null, scenarioId, user, log, "USER");
        setStr(c, b, "reviewerId", 100, Spec.Case::getReviewerId, Spec.Case::setReviewerId, "REVIEWER_ID", null, scenarioId, user, log,
                "USER");
        if (log && b.keySet().stream().anyMatch(k -> List.of("tcName", "purpose", "verifyMethod", "precondition").contains(k))) {
            Set<String> flags = new LinkedHashSet<>();
            if (c.getEditFlags() != null) {
                flags.addAll(List.of(c.getEditFlags().split(",")));
            }
            b.keySet().stream().filter(k -> List.of("tcName", "purpose", "verifyMethod", "precondition").contains(k)).forEach(flags::add);
            c.setEditFlags(String.join(",", flags));
        }
    }

    private void setStr(Spec.Case c, Map<String, Object> b, String key, int max, java.util.function.Function<Spec.Case, String> get,
                        java.util.function.BiConsumer<Spec.Case, String> set, String field, Set<String> allowed, String scenarioId,
                        String user, boolean log, String src) {
        if (!b.containsKey(key)) {
            return;
        }
        String v = text(b.get(key), max, key);
        if (v != null && v.isBlank()) {
            v = null;
        }
        if (allowed != null && (v == null || !allowed.contains(v))) {
            throw invalid(key + " 값 오류: " + v);
        }
        if (log) {
            repo.editLog(scenarioId, c.getTcId(), null, null, field, get.apply(c), v, src, user);
        }
        set.accept(c, v);
    }

    // ================================================================== 17 steps

    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> saveSteps(String tcId, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Case c = requireCase(tcId);
        Spec.Scenario s = editable(c.getScenarioId(), lockOf(body));
        if (!(body.get("steps") instanceof List<?> list)) {
            throw invalid("steps 배열 필요");
        }
        Map<Integer, Spec.Step> old = new LinkedHashMap<>();
        c.getSteps().forEach(st -> old.put(st.getStepSeq(), st));
        List<Spec.Step> steps = new ArrayList<>();
        int seq = 1;
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> m0)) {
                throw invalid("steps 항목 형식 오류");
            }
            Map<String, Object> m = (Map<String, Object>) m0;
            Integer orig = m.get("origStepSeq") instanceof Number n ? n.intValue() : null;
            Spec.Step prev = orig == null ? null : old.get(orig);
            Spec.Step st = new Spec.Step();
            String kind = String.valueOf(m.get("actionKind"));
            if (!ACTIONS.contains(kind)) {
                throw invalid("actionKind 값 오류: " + kind);
            }
            st.setStepSeq(seq);
            st.setActionKind(kind);
            st.setActionDesc(text(m.get("actionDesc"), 1000, "actionDesc"));
            if (st.getActionDesc() == null || st.getActionDesc().isBlank()) {
                st.setActionDesc(kind);
            }
            st.setScreenKey(text(m.get("screenKey"), 500, "screenKey"));
            st.setTarget(map(m.get("target")));
            st.setInput(m.containsKey("input") ? map(m.get("input")) : prev == null ? null : prev.getInput());
            st.setParamSchema(prev != null ? prev.getParamSchema() : map(m.get("paramSchema")));
            st.setUiBinding(m.containsKey("uiBinding") ? map(m.get("uiBinding")) : prev == null ? null : prev.getUiBinding());
            st.setCapture(m.containsKey("capture") ? map(m.get("capture")) : prev == null ? null : prev.getCapture());
            st.setExpectedDesc(text(m.get("expectedDesc"), 1000, "expectedDesc"));
            if (prev != null) {
                st.setUflowStepSeq(prev.getUflowStepSeq());
                st.setOriginSeq(prev.getOriginSeq());
                st.setStepPathHash(prev.getStepPathHash());
                st.setSource(prev.getSource());
                st.setOrigin(prev.getOrigin());
                st.setQueries(prev.getQueries());
                if (m.containsKey("capture") && !Objects.equals(JsonUtil.toJson(prev.getCapture()), JsonUtil.toJson(st.getCapture()))) {
                    st.getOrigin().put("captureSource", "USER");
                }
                logStep(s.getScenarioId(), tcId, seq, prev, st, user);
            } else {
                st.setSource("USER");
                st.setOrigin(new LinkedHashMap<>());
                repo.editLog(s.getScenarioId(), tcId, seq, null, "STEP_ADD", null, kind + " " + st.getActionDesc(), "USER", user);
            }
            steps.add(st);
            seq++;
        }
        for (Spec.Step st : c.getSteps()) {
            boolean kept = list.stream().anyMatch(o -> o instanceof Map<?, ?> m && m.get("origStepSeq") instanceof Number n
                    && n.intValue() == st.getStepSeq());
            if (!kept) {
                repo.editLog(s.getScenarioId(), tcId, st.getStepSeq(), null, "STEP_DELETE", st.getActionKind() + " " + st.getActionDesc(),
                        null, st.getSource(), user);
            }
        }
        c.setSteps(steps);
        repo.replaceSteps(c, user);
        long lv = touch(s, user);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("lockVersion", lv);
        Spec.Scenario fresh = require(s.getScenarioId());
        out.put("validation", caseFindings(SpecValidator.validate(fresh), tcId));
        return out;
    }

    private void logStep(String scenarioId, String tcId, int seq, Spec.Step a, Spec.Step b, String user) {
        String src = a.getSource();
        repo.editLog(scenarioId, tcId, seq, null, "ACTION_DESC", a.getActionDesc(), b.getActionDesc(), src, user);
        repo.editLog(scenarioId, tcId, seq, null, "EXPECTED_DESC", a.getExpectedDesc(), b.getExpectedDesc(), src, user);
        repo.editLog(scenarioId, tcId, seq, null, "INPUT_PARAM_JSON", a.getInput(), b.getInput(), src, user);
        repo.editLog(scenarioId, tcId, seq, null, "UI_BINDING_JSON", a.getUiBinding(), b.getUiBinding(), src, user);
        repo.editLog(scenarioId, tcId, seq, null, "CAPTURE_JSON", a.getCapture(), b.getCapture(), src, user);
        if (a.getStepSeq() != seq) {
            repo.editLog(scenarioId, tcId, seq, null, "STEP_SEQ", a.getStepSeq(), seq, src, user);
        }
    }

    // ================================================================== 18, 19 queries

    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> saveQueries(String tcId, int stepSeq, Map<String, Object> body, String user) {
        requireUser(user);
        Spec.Case c = requireCase(tcId);
        Spec.Scenario s = editable(c.getScenarioId(), lockOf(body));
        Spec.Step st = c.getSteps().stream().filter(x -> x.getStepSeq() == stepSeq).findFirst()
                .orElseThrow(() -> new HitlException(ErrorCode.TGEN_002, "절차 단계 없음: " + tcId + " #" + stepSeq));
        if (!(body.get("queries") instanceof List<?> list)) {
            throw invalid("queries 배열 필요");
        }
        Map<Integer, Spec.Query> old = new LinkedHashMap<>();
        st.getQueries().forEach(q -> old.put(q.getQuerySeq(), q));
        Set<String> allowedTables = allowedTables(st);
        List<Spec.Query> out = new ArrayList<>();
        List<Map<String, Object>> results = new ArrayList<>();
        int seq = 1;
        for (Object o : list) {
            Map<String, Object> m = (Map<String, Object>) o;
            Integer orig = m.get("origQuerySeq") instanceof Number n ? n.intValue() : m.get("querySeq") instanceof Number n2 ? n2.intValue() : null;
            Spec.Query prev = orig == null ? null : old.get(orig);
            Spec.Query q = new Spec.Query();
            String kind = m.get("verifyKind") == null ? "SQL" : String.valueOf(m.get("verifyKind"));
            if (!Set.of("SQL", "EXT_IF", "MANUAL").contains(kind)) {
                throw invalid("verifyKind 값 오류: " + kind);
            }
            q.setVerifyKind(kind);
            q.setTargetTable(m.get("targetTable") == null ? null : String.valueOf(m.get("targetTable")).strip().toUpperCase(Locale.ROOT));
            q.setVerifySql(text(m.get("verifySql"), 4000, "verifySql"));
            q.setBind(map(m.get("bind")));
            q.setExpectedResult(text(m.get("expectedResult"), 4000, "expectedResult"));
            q.setExpected(map(m.get("expected")));
            q.setSqlKey(prev != null ? prev.getSqlKey() : null);
            q.setDmlType(prev != null ? prev.getDmlType() : null);
            q.setOrigin(prev != null ? prev.getOrigin() : new LinkedHashMap<>());
            q.setConfidence(prev != null ? prev.getConfidence() : "MEDIUM");
            q.setCheckStatus("UNCHECKED");
            boolean sqlChanged = prev == null || !Objects.equals(prev.getVerifySql(), q.getVerifySql())
                    || !Objects.equals(JsonUtil.toJson(prev.getBind()), JsonUtil.toJson(q.getBind()));
            q.setSqlSource(prev == null ? "USER" : sqlChanged ? "USER" : prev.getSqlSource());
            if ("SQL".equals(kind)) {
                if (q.getTargetTable() == null || q.getVerifySql() == null) {
                    throw invalid("SQL 검증에는 targetTable·verifySql이 필요");
                }
                Set<String> tables = new LinkedHashSet<>(allowedTables);
                tables.add(q.getTargetTable());
                Set<String> binds = q.getBind() == null ? Set.of() : q.getBind().keySet();
                SqlGuard.Result g = SqlGuard.check(q.getVerifySql(), tables, binds, props.getTestgen().getVerifySql().getMaxRows());
                q.setVerifySql(g.sql() == null ? q.getVerifySql() : g.sql());
                q.setGuardStatus(g.status());
                List<Map<String, Object>> v = new ArrayList<>();
                g.violations().forEach(x -> v.add(Map.of("code", x.code(), "message", x.message())));
                q.setGuard(v);
                if (sqlChanged) {
                    q.getOrigin().remove("review");
                }
            } else {
                q.setGuardStatus("OK");
                q.setGuard(new ArrayList<>());
            }
            q.setQuerySeq(seq);
            String src = prev == null ? "USER" : prev.getSqlSource();
            repo.editLog(s.getScenarioId(), tcId, stepSeq, seq, "VERIFY_SQL", prev == null ? null : prev.getVerifySql(), q.getVerifySql(), src, user);
            repo.editLog(s.getScenarioId(), tcId, stepSeq, seq, "BIND_JSON", prev == null ? null : prev.getBind(), q.getBind(), src, user);
            repo.editLog(s.getScenarioId(), tcId, stepSeq, seq, "EXPECTED_RESULT", prev == null ? null : prev.getExpectedResult(),
                    q.getExpectedResult(), src, user);
            repo.editLog(s.getScenarioId(), tcId, stepSeq, seq, "EXPECTED_JSON", prev == null ? null : prev.getExpected(), q.getExpected(), src,
                    user);
            out.add(q);
            results.add(Map.of("querySeq", seq, "guardStatus", q.getGuardStatus(), "guard", q.getGuard()));
            seq++;
        }
        mapper.deleteQueries(tcId, stepSeq);
        for (Spec.Query q : out) {
            q.setTcId(tcId);
            q.setStepSeq(stepSeq);
            q.setModId(user);
            mapper.insertQuery(q);
        }
        long lv = touch(s, user);
        return Map.of("lockVersion", lv, "queries", results);
    }

    private static Set<String> allowedTables(Spec.Step st) {
        Set<String> t = new LinkedHashSet<>();
        for (Spec.Query q : st.getQueries()) {
            if (q.getTargetTable() != null) {
                t.add(q.getTargetTable().toUpperCase(Locale.ROOT));
            }
        }
        return t;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> checkQuery(Map<String, Object> body) {
        String sql = body == null ? null : (String) body.get("sql");
        List<String> tables = new ArrayList<>();
        if (body != null && body.get("tables") instanceof List<?> l) {
            l.forEach(x -> tables.add(String.valueOf(x).toUpperCase(Locale.ROOT)));
        }
        Set<String> binds = body != null && body.get("binds") instanceof Map<?, ?> b ? ((Map<String, Object>) b).keySet() : null;
        SqlGuard.Result g = SqlGuard.check(sql, tables, binds, props.getTestgen().getVerifySql().getMaxRows());
        Map<String, Object> guard = new LinkedHashMap<>();
        guard.put("status", g.status());
        guard.put("sql", g.sql());
        guard.put("violations", g.violations().stream().map(v -> Map.of("code", v.code(), "message", v.message())).toList());
        guard.put("tables", g.tables());
        guard.put("binds", g.binds());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("guard", guard);
        out.put("explain", Map.of("status", props.getTestgen().getTargetDb().isEnabled() ? "NOT_IMPLEMENTED" : "DISABLED",
                "message", "대상 DB 문법 확인(9.9)은 보안 승인 후 활성화"));
        return out;
    }

    // ================================================================== 20, 21

    public Map<String, Object> export(String tcId) {
        Spec.Case c = requireCase(tcId);
        Map<String, Object> sc = mapper.findScenario(c.getScenarioId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tcId", c.getTcId());
        m.put("specVersion", sc.get("specVersion"));
        m.put("scenarioId", c.getScenarioId());
        m.put("status", c.getStatus());
        m.put("name", c.getTcName());
        m.put("type", c.getTcType());
        m.put("tcKey", c.getTcKey()); // step5 browser runner: E:path:REQUIRED clears the field on the screen
        m.put("expectedKind", c.getExpectedKind());
        m.put("channel", c.getExecChannel());
        m.put("menuId", c.getMenuId());
        m.put("startScreenKey", c.getStartScreenKey());
        m.put("priority", c.getPriority());
        m.put("header", c.getHeader()); // testCategory: AUTH waits for a person, DUPLICATE sends twice
        if (c.getDataPrep() != null && !c.getDataPrep().isEmpty()) {
            m.put("dataPrep", c.getDataPrep()); // step5 executor: target row chosen before the steps
        }
        List<Map<String, Object>> steps = new ArrayList<>();
        for (Spec.Step st : c.getSteps()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("seq", st.getStepSeq());
            s.put("action", st.getActionKind());
            s.put("desc", st.getActionDesc());
            if (st.getScreenKey() != null) {
                s.put("screenKey", st.getScreenKey());
            }
            if (st.getTarget() != null) {
                s.put("target", st.getTarget());
            }
            if (st.getInput() != null) {
                s.put("input", st.getInput());
            }
            if (st.getParamSchema() != null && !st.getParamSchema().isEmpty()) {
                s.put("paramSchema", st.getParamSchema()); // step5 executor: x-in decides the request encoding
            }
            if (st.getUiBinding() != null && !st.getUiBinding().isEmpty()) {
                s.put("binding", st.getUiBinding());
            }
            if (st.getCapture() != null && !st.getCapture().isEmpty()) {
                s.put("capture", st.getCapture());
            }
            if (st.getExpectedDesc() != null) {
                s.put("expected", st.getExpectedDesc());
            }
            if (st.getUflowStepSeq() != null) {
                s.put("flowStep", st.getUflowStepSeq());
            }
            if (!st.getQueries().isEmpty()) {
                List<Map<String, Object>> qs = new ArrayList<>();
                for (Spec.Query q : st.getQueries()) {
                    Map<String, Object> qm = new LinkedHashMap<>();
                    qm.put("querySeq", q.getQuerySeq());
                    qm.put("kind", q.getVerifyKind());
                    qm.put("table", q.getTargetTable());
                    qm.put("sql", q.getVerifySql());
                    qm.put("binds", q.getBind());
                    qm.put("expected", q.getExpected());
                    qm.put("expectedText", q.getExpectedResult());
                    qm.put("guardStatus", q.getGuardStatus());
                    qm.put("dmlType", q.getDmlType()); // step5 executor: INSERT → baseline delta
                    qm.put("role", SpecJson.role(q)); // SIDE: mismatch is WARN, never FAIL
                    qs.add(qm);
                }
                s.put("queries", qs);
            }
            steps.add(s);
        }
        m.put("steps", steps);
        m.put("expressions", List.of("${today}", "${today±Nd}", "${now}", "${uuid8}", "${seq}", "${capture.name}"));
        return m;
    }

    public List<Map<String, Object>> readyCases(String projectCode, String updatedSince, String channel, String menuId, int page, int size) {
        LocalDateTime since = null;
        if (updatedSince != null && !updatedSince.isBlank()) {
            try {
                since = LocalDateTime.parse(updatedSince);
            } catch (RuntimeException e) {
                throw invalid("updatedSince 형식 오류 (yyyy-MM-ddTHH:mm:ss)");
            }
        }
        return mapper.selectReadyCases(projectCode, since, channel, menuId, page * size, size);
    }

    // ================================================================== 22 biz codes

    public List<Map<String, Object>> bizCodes(String projectCode) {
        return mapper.selectBizCodes(projectCode);
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> replaceBizCodes(String projectCode, Object body, String user) {
        requireUser(user);
        List<Object> list = body instanceof List<?> l ? (List<Object>) l
                : body instanceof Map<?, ?> m && m.get("rules") instanceof List<?> l2 ? (List<Object>) l2 : null;
        if (list == null) {
            throw new HitlException(ErrorCode.TGEN_008, "규칙 배열 필요");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        List<Map<String, Object>> errors = new ArrayList<>();
        int i = 0;
        for (Object o : list) {
            i++;
            if (!(o instanceof Map<?, ?> m0)) {
                errors.add(Map.of("row", i, "message", "형식 오류"));
                continue;
            }
            Map<String, Object> m = (Map<String, Object>) m0;
            String code = m.get("bizCode") == null ? "" : String.valueOf(m.get("bizCode")).strip();
            String type = m.get("matchType") == null ? "" : String.valueOf(m.get("matchType")).strip();
            String value = m.get("matchValue") == null ? "" : String.valueOf(m.get("matchValue")).strip();
            if (!BizCodeResolver.CODE.matcher(code).matches()) {
                errors.add(Map.of("row", i, "message", "업무 코드는 영문 대문자로 시작하는 대문자·숫자 2~10자: " + code));
            }
            if (!MATCH_TYPES.contains(type)) {
                errors.add(Map.of("row", i, "message", "매칭 종류 오류: " + type));
            }
            if (value.isEmpty() || value.length() > 500) {
                errors.add(Map.of("row", i, "message", "매칭 값은 1~500자"));
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("ruleId", i);
            r.put("bizCode", code);
            r.put("bizName", m.get("bizName") == null ? null : text(m.get("bizName"), 200, "bizName"));
            r.put("matchType", type);
            r.put("matchValue", value);
            r.put("priority", m.get("priority") instanceof Number n ? n.intValue() : i * 10);
            r.put("ownerId", m.get("ownerId") == null ? null : text(m.get("ownerId"), 100, "ownerId"));
            r.put("useYn", Boolean.FALSE.equals(m.get("use")) || "N".equals(m.get("useYn")) ? "N" : "Y");
            rows.add(r);
        }
        if (!errors.isEmpty()) {
            throw new HitlException(ErrorCode.TGEN_008, "업무명 코드 규칙 형식 오류").with("errors", errors);
        }
        mapper.deleteBizCodes(projectCode);
        for (Map<String, Object> r : rows) {
            mapper.insertBizCode(projectCode, r, user);
        }
        return mapper.selectBizCodes(projectCode);
    }

    /** Preview: the code each confirmed flow would get with the given (or stored) rules. */
    public List<Map<String, Object>> previewBizCodes(String projectCode) {
        List<BizCodeResolver.Rule> rules = new ArrayList<>();
        for (Map<String, Object> r : mapper.selectBizCodes(projectCode)) {
            rules.add(new BizCodeResolver.Rule(((Number) r.get("ruleId")).intValue(), (String) r.get("bizCode"), (String) r.get("bizName"),
                    (String) r.get("matchType"), (String) r.get("matchValue"), ((Number) r.get("priority")).intValue(),
                    (String) r.get("ownerId"), "Y".equals(r.get("useYn"))));
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> f : mapper.selectConfirmedFlows(projectCode, null, null)) {
            long uflowId = ((Number) f.get("uflowId")).longValue();
            Map<String, Object> h = mapper.findScenarioByFlowKey(projectCode, (String) f.get("flowKeyHash"));
            var header = flowHeader(uflowId);
            if (header == null) {
                continue;
            }
            BizCodeResolver.Decision d = BizCodeResolver.resolve(new BizCodeResolver.Target(header.getFlowKey(), header.getUrlPath(), null,
                    null, h == null ? null : (String) h.get("bizCode")), rules);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("uflowId", uflowId);
            m.put("flowTitle", header.getFlowTitle());
            m.put("urlPath", header.getUrlPath());
            m.put("bizCode", d.bizCode());
            m.put("source", d.source());
            m.put("scenarioId", h == null ? null : h.get("scenarioId"));
            out.add(m);
        }
        return out;
    }

    private UfHeader flowHeader(long uflowId) {
        return userFlows.findHeader(uflowId);
    }

    // ================================================================== 23 column meta

    @Transactional
    public Map<String, Object> loadColumnMeta(String projectCode, InputStream csv, long size, String user) {
        requireUser(user);
        if (size > MAX_CSV_BYTES) {
            throw invalid("CSV는 10MB 이하");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(csv, StandardCharsets.UTF_8))) {
            String headerLine = r.readLine();
            if (headerLine == null) {
                throw invalid("빈 CSV");
            }
            List<String> header = csvLine(headerLine.replace("﻿", ""));
            Map<String, Integer> idx = new LinkedHashMap<>();
            for (int i = 0; i < header.size(); i++) {
                idx.put(header.get(i).strip().toUpperCase(Locale.ROOT), i);
            }
            for (String need : List.of("TABLE_NAME", "COLUMN_NAME")) {
                if (!idx.containsKey(need)) {
                    throw invalid("CSV 열 " + need + " 없음 (OWNER, TABLE_NAME, COLUMN_NAME, COLUMN_ID, DATA_TYPE, DATA_LENGTH, NULLABLE, "
                            + "PK_POSITION, COMMENTS)");
                }
            }
            String line;
            int n = 0;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (++n > 200_000) {
                    throw invalid("CSV 행 수 상한(200,000) 초과");
                }
                List<String> v = csvLine(line);
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("ownerName", up(col(v, idx, "OWNER"), "-"));
                c.put("tableName", up(col(v, idx, "TABLE_NAME"), null));
                c.put("columnName", up(col(v, idx, "COLUMN_NAME"), null));
                c.put("columnId", num(col(v, idx, "COLUMN_ID")));
                c.put("dataType", col(v, idx, "DATA_TYPE"));
                c.put("dataLength", num(col(v, idx, "DATA_LENGTH")));
                String nullable = col(v, idx, "NULLABLE");
                c.put("nullable", nullable == null ? null : nullable.startsWith("N") ? "N" : "Y");
                c.put("pkPosition", num(col(v, idx, "PK_POSITION")));
                String cm = col(v, idx, "COMMENTS");
                c.put("comments", cm == null ? null : cm.length() > 1000 ? cm.substring(0, 1000) : cm);
                if (c.get("tableName") == null || c.get("columnName") == null) {
                    throw invalid("CSV " + (n + 1) + "행: TABLE_NAME·COLUMN_NAME 필수");
                }
                rows.add(c);
            }
        } catch (IOException e) {
            throw invalid("CSV 읽기 실패: " + e.getMessage());
        }
        Set<String> tables = new LinkedHashSet<>();
        rows.forEach(c -> tables.add((String) c.get("tableName")));
        for (String t : tables) {
            mapper.deleteColumnMeta(projectCode, t);
        }
        for (Map<String, Object> c : rows) {
            mapper.insertColumnMeta(projectCode, c, user);
        }
        return Map.of("loaded", rows.size(), "tables", tables.size());
    }

    static List<String> csvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (q) {
                if (ch == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else if (ch == '"') {
                    q = false;
                } else {
                    sb.append(ch);
                }
            } else if (ch == '"') {
                q = true;
            } else if (ch == ',') {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }
        out.add(sb.toString());
        return out;
    }

    private static String col(List<String> v, Map<String, Integer> idx, String name) {
        Integer i = idx.get(name);
        if (i == null || i >= v.size()) {
            return null;
        }
        String s = v.get(i).strip();
        return s.isEmpty() ? null : s;
    }

    private static String up(String s, String dflt) {
        return s == null ? dflt : s.toUpperCase(Locale.ROOT);
    }

    private static Long num(String s) {
        try {
            return s == null ? null : Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ================================================================== 24 feedback

    public List<Map<String, Object>> feedback(String projectCode, String field, String since, int page, int size) {
        LocalDateTime t = null;
        if (since != null && !since.isBlank()) {
            try {
                t = LocalDateTime.parse(since);
            } catch (RuntimeException e) {
                throw invalid("since 형식 오류 (yyyy-MM-ddTHH:mm:ss)");
            }
        }
        return mapper.selectFeedback(projectCode, field, t, page * size, size);
    }

    public List<Map<String, Object>> editLog(String scenarioId) {
        require(scenarioId);
        return mapper.selectEditLog(scenarioId);
    }

    // ================================================================== helpers

    private Spec.Scenario require(String scenarioId) {
        Spec.Scenario s = repo.load(scenarioId);
        if (s == null) {
            throw new HitlException(ErrorCode.TGEN_002, "시나리오 없음: " + scenarioId);
        }
        return s;
    }

    private Spec.Case requireCase(String tcId) {
        Spec.Case c = repo.loadCase(tcId);
        if (c == null) {
            throw new HitlException(ErrorCode.TGEN_002, "TC 없음: " + tcId);
        }
        return c;
    }

    private Spec.Scenario lockAndCheck(String scenarioId, Long lockVersion) {
        Spec.Scenario s = repo.loadLocked(scenarioId);
        if (s == null) {
            throw new HitlException(ErrorCode.TGEN_002, "시나리오 없음: " + scenarioId);
        }
        if (lockVersion != null && lockVersion != s.getLockVersion()) {
            throw new HitlException(ErrorCode.TGEN_003, "다른 사용자의 변경이 있음").with("lockVersion", s.getLockVersion());
        }
        return s;
    }

    private Spec.Scenario editable(String scenarioId, Long lockVersion) {
        Spec.Scenario s = lockAndCheck(scenarioId, lockVersion);
        if (!"DRAFT".equals(s.getStatus())) {
            throw state("READY·RETIRED 명세는 직접 편집할 수 없음 — '수정'으로 DRAFT 전환 후 편집 (현재 " + s.getStatus() + ")");
        }
        return s;
    }

    /** Bumps LOCK_VERSION, stores the fresh validation; returns the new lock version. */
    private long touch(Spec.Scenario s, String user) {
        Spec.Scenario fresh = repo.load(s.getScenarioId());
        mapper.touchEditedScenario(s.getScenarioId(), user, JsonUtil.toJson(SpecValidator.validate(fresh).toMap()));
        return s.getLockVersion() + 1;
    }

    private static List<Map<String, Object>> findings(List<SpecValidator.Finding> l) {
        return l.stream().map(SpecValidator.Finding::toMap).toList();
    }

    private static Map<String, Object> caseFindings(SpecValidator.Report r, String tcId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("errors", r.errors().stream().filter(f -> tcId.equals(f.tcId())).map(SpecValidator.Finding::toMap).toList());
        m.put("warnings", r.warnings().stream().filter(f -> tcId.equals(f.tcId())).map(SpecValidator.Finding::toMap).toList());
        return m;
    }

    private static Long lockOf(Map<String, Object> body) {
        return body != null && body.get("lockVersion") instanceof Number n ? n.longValue() : null;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Map<?, ?> m) {
            return new LinkedHashMap<>((Map<String, Object>) m);
        }
        if (o instanceof String s && !s.isBlank()) {
            try {
                return JsonUtil.toMap(s);
            } catch (RuntimeException e) {
                throw invalid("JSON 형식 오류");
            }
        }
        return null;
    }

    private static String text(Object o, int max, String field) {
        if (o == null) {
            return null;
        }
        String s = String.valueOf(o).replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", "");
        if (s.length() > max) {
            throw invalid(field + "는 " + max + "자 이하");
        }
        return s;
    }

    static void requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new HitlException(ErrorCode.API_001, "쓰기 요청에는 X-User 헤더가 필요함");
        }
    }

    private static HitlException invalid(String msg) {
        return new HitlException(ErrorCode.API_001, msg);
    }

    private static HitlException state(String msg) {
        return new HitlException(ErrorCode.TGEN_007, msg);
    }

    private static HitlException conflict(String scenarioId) {
        return new HitlException(ErrorCode.TGEN_003, "다른 사용자의 변경이 있음: " + scenarioId);
    }

    static String typeOf(Spec.Case c) {
        return c.getTcType() == null ? CaseCandidateDeriver.NORMAL : c.getTcType();
    }
}
