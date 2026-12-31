package com.testmanager.analyzer.exec.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.testmanager.analyzer.common.ScenarioRunSql;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.engine.ExpectedJudge;
import com.testmanager.analyzer.exec.engine.TcRunner;
import com.testmanager.analyzer.testgen.service.TestSpecService;

/** Test results (step5 5-A R1–R8): search, detail, judging waiting steps, manual results, invalidation, evidence, stats. */
@Service
public class ResultService {

    private static final Set<String> FINAL = Set.of("PASS", "FAIL", "BLOCK");

    private final ExecStore store;
    private final ExecRunService runs;
    private final TestSpecService specs;
    private final AnalyzerProperties props;

    private ExecOrderService order;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setOrder(ExecOrderService order) {
        this.order = order;
    }

    public ResultService(ExecStore store, ExecRunService runs, TestSpecService specs, AnalyzerProperties props) {
        this.store = store;
        this.runs = runs;
        this.specs = specs;
        this.props = props;
    }

    // ================================================================== search / detail

    public Map<String, Object> search(String project, Map<String, String> f) {
        StringBuilder sql = new StringBuilder("SELECT x.RESULT_ID, x.TC_ID, x.EXEC_STATUS, x.EXEC_DATE, x.END_DATE, x.EXECUTOR_ID, x.EXEC_RUN_ID, "
                + "x.SCENARIO_ID, x.SPEC_VERSION, x.STALE_YN, x.EXEC_MODE, x.RESULT_KIND, x.FAIL_STEP_SEQ, x.RESULT_SUMMARY, x.ELAPSED_MS, "
                + "x.VALID_YN, x.ANALYSIS_RUN_ID, c.TC_NAME, c.TC_TYPE, c.EXEC_CHANNEL, s.SCENARIO_NAME, e.ENV_NAME, "
                + "(SELECT COUNT(*) FROM TB_TEST_DEFECT_RESULT d WHERE d.RESULT_ID = x.RESULT_ID) AS DEFECT_CNT "
                + "FROM TEST_EXEC_RESULT x JOIN TEST_CASE_SPEC c ON c.TC_ID = x.TC_ID JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = x.SCENARIO_ID "
                + "LEFT JOIN TB_TEST_ENV e ON e.ENV_ID = x.ENV_ID WHERE x.PROJECT_CODE = :p");
        MapSqlParameterSource p = new MapSqlParameterSource("p", project);
        filter(sql, p, f, "status", "x.EXEC_STATUS = :status");
        filter(sql, p, f, "kind", "x.RESULT_KIND = :kind");
        filter(sql, p, f, "valid", "x.VALID_YN = :valid");
        filter(sql, p, f, "mode", "x.EXEC_MODE = :mode");
        filter(sql, p, f, "tcId", "x.TC_ID = :tcId");
        filter(sql, p, f, "scenarioId", "x.SCENARIO_ID = :scenarioId");
        filter(sql, p, f, "runId", "x.EXEC_RUN_ID = :runId");
        Long ar = ExecStore.runParam(f.get("analysisRunId"));
        if (ar != null) {
            sql.append(" AND x.ANALYSIS_RUN_ID = :ar");
            p.addValue("ar", ar);
        }
        filter(sql, p, f, "from", "x.EXEC_DATE >= TO_DATE(:from, 'YYYY-MM-DD')");
        filter(sql, p, f, "to", "x.EXEC_DATE < TO_DATE(:to, 'YYYY-MM-DD') + 1");
        if (f.get("q") != null && !f.get("q").isBlank()) {
            sql.append(" AND (UPPER(c.TC_NAME) LIKE :q OR UPPER(x.TC_ID) LIKE :q OR UPPER(s.SCENARIO_NAME) LIKE :q OR x.RESULT_ID LIKE :q)");
            p.addValue("q", "%" + f.get("q").strip().toUpperCase() + "%");
        }
        int limit = 300;
        try {
            limit = Math.max(1, Math.min(2000, Integer.parseInt(f.getOrDefault("limit", "300"))));
        } catch (NumberFormatException e) {
            // default
        }
        sql.append(" ORDER BY x.EXEC_DATE DESC, x.RESULT_ID DESC FETCH FIRST ").append(limit).append(" ROWS ONLY");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("results", store.jdbc().queryForList(sql.toString(), p).stream().map(ExecStore::normalize).toList());
        return out;
    }

    private static void filter(StringBuilder sql, MapSqlParameterSource p, Map<String, String> f, String key, String cond) {
        String v = f.get(key);
        if (v != null && !v.isBlank()) {
            sql.append(" AND ").append(cond);
            p.addValue(key, v.strip());
        }
    }

    public Map<String, Object> detail(String resultId) {
        Map<String, Object> r = require(resultId);
        r.put("spec", parse(r.remove("specJson")));
        r.put("context", parse(r.remove("contextJson")));
        r.put("detail", parse(r.remove("resultDetail")));
        r.put("aiAnalysis", parse(r.remove("aiAnalysisJson")));
        Object state = parse(r.remove("stateJson"));
        if (state instanceof Map<?, ?> s) {
            r.put("waitingSeq", s.get("nextSeq"));
        }
        List<Map<String, Object>> steps = new ArrayList<>();
        for (Map<String, Object> s : store.steps(resultId)) {
            for (String k : List.of("requestJson", "responseJson", "decisionJson", "aiSuggestJson")) {
                s.put(k.replace("Json", ""), parse(s.remove(k)));
            }
            steps.add(s);
        }
        List<Map<String, Object>> qs = new ArrayList<>();
        for (Map<String, Object> q : store.queries(resultId)) {
            for (String k : List.of("bindValuesJson", "rowsJson", "judgeJson")) {
                q.put(k.replace("Json", ""), parse(q.remove(k)));
            }
            qs.add(q);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("result", r);
        out.put("steps", steps);
        out.put("queries", qs);
        out.put("evidence", store.evidence("RESULT", resultId));
        out.put("diffs", store.diffs(resultId).stream().map(x -> {
            Map<String, Object> m = new LinkedHashMap<>(x);
            m.put("rows", parse(m.remove("rowsJson")));
            return m;
        }).toList());
        out.put("defects", store.jdbc().queryForList("SELECT d.DEFECT_ID, d.DEFECT_TITLE, d.STATUS, d.SEVERITY, r.RELATION FROM TB_TEST_DEFECT_RESULT r "
                + "JOIN TEST_DEFECT_MGMT d ON d.DEFECT_ID = r.DEFECT_ID WHERE r.RESULT_ID = :id ORDER BY d.DEFECT_ID", Map.of("id", resultId))
                .stream().map(ExecStore::normalize).toList());
        out.put("history", store.jdbc().queryForList("SELECT RESULT_ID, EXEC_STATUS, EXEC_DATE, RESULT_KIND, EXEC_MODE, VALID_YN, EXEC_RUN_ID "
                + "FROM TEST_EXEC_RESULT WHERE TC_ID = :tc ORDER BY EXEC_DATE DESC FETCH FIRST 20 ROWS ONLY", Map.of("tc", r.get("tcId")))
                .stream().map(ExecStore::normalize).toList());
        return out;
    }

    private Map<String, Object> require(String resultId) {
        Map<String, Object> r = store.findResult(resultId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "테스트 결과 없음: " + resultId);
        }
        return r;
    }

    private static Object parse(Object json) {
        if (json == null) {
            return null;
        }
        String s = String.valueOf(json).strip();
        try {
            return s.startsWith("[") ? JsonUtil.toList(s) : s.startsWith("{") ? JsonUtil.toMap(s) : s;
        } catch (RuntimeException e) {
            return s;
        }
    }

    // ================================================================== R5 waiting step

    /** body: status PASS/FAIL/BLOCK/SKIP, note, acceptAi (the person took the AI suggestion). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> completeStep(String resultId, int seq, Map<String, Object> body, String user) {
        Map<String, Object> r = require(resultId);
        if (!"WAITING".equals(r.get("execStatus")) || r.get("stateJson") == null) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "사람 확인 대기 중인 결과가 아닙니다 (" + r.get("execStatus") + ")");
        }
        Map<String, Object> state = JsonUtil.toMap(String.valueOf(r.get("stateJson")));
        int next = state.get("nextSeq") instanceof Number n ? n.intValue() : -1;
        if (next != seq) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "대기 중인 단계는 " + next + "번입니다");
        }
        String status = String.valueOf(body.getOrDefault("status", "")).toUpperCase();
        if (!Set.of("PASS", "FAIL", "BLOCK", "SKIP").contains(status)) {
            throw new AnalyzerException(ErrorCode.API_001, "status=PASS|FAIL|BLOCK|SKIP");
        }
        String note = body.get("note") == null ? null : String.valueOf(body.get("note"));
        if (("FAIL".equals(status) || "BLOCK".equals(status)) && (note == null || note.isBlank())) {
            throw new AnalyzerException(ErrorCode.API_001, "FAIL·BLOCK 판정에는 사유(메모)가 필요합니다");
        }
        if (Boolean.TRUE.equals(body.get("acceptAi"))) {
            note = "[AI 제안 수락] " + (note == null ? "" : note);
        }
        if (store.completeStep(resultId, seq, status, "USER", user, note) == 0) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "단계 " + seq + "는 이미 판정되었습니다");
        }
        Map<String, Object> spec = JsonUtil.toMap(String.valueOf(r.get("specJson")));
        Map<String, Object> step = ((List<Map<String, Object>>) spec.getOrDefault("steps", List.of())).stream()
                .filter(s -> s.get("seq") instanceof Number n && n.intValue() == seq).findFirst().orElse(Map.of("seq", seq));
        Map<String, Object> nextState = TcRunner.afterUserStep(state, step, status);
        store.saveState(resultId, JsonUtil.toJson(nextState));
        runs.resume(resultId);
        return Map.of("resultId", resultId, "step", seq, "status", status, "resumed", true);
    }

    // ================================================================== R3 manual result

    /** body: tcId, status PASS/FAIL/BLOCK, summary, kind, envId, execDate (yyyy-MM-dd). */
    public Map<String, Object> manual(String project, Map<String, Object> body, String user) {
        String tcId = String.valueOf(body.getOrDefault("tcId", ""));
        String status = String.valueOf(body.getOrDefault("status", "")).toUpperCase();
        String summary = body.get("summary") == null ? "" : String.valueOf(body.get("summary")).strip();
        String kind = String.valueOf(body.getOrDefault("kind", "OFFICIAL")).toUpperCase();
        if (!FINAL.contains(status) || summary.isBlank() || !Set.of("OFFICIAL", "TRIAL").contains(kind)) {
            throw new AnalyzerException(ErrorCode.API_001, "tcId, status(PASS/FAIL/BLOCK), summary 필수");
        }
        List<Map<String, Object>> tc = store.jdbc().queryForList("SELECT c.STATUS, s.PROJECT_CODE, s.STALE_YN FROM TEST_CASE_SPEC c "
                + "JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID WHERE c.TC_ID = :t", Map.of("t", tcId));
        if (tc.isEmpty() || !project.equals(tc.get(0).get("PROJECT_CODE"))) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "TC 없음: " + tcId);
        }
        if ("OFFICIAL".equals(kind) && !"READY".equals(tc.get(0).get("STATUS"))) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "정식 결과는 확정(READY) TC만 등록할 수 있습니다");
        }
        Map<String, Object> spec = specs.export(tcId);
        String id = store.nextResultId();
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("id", id);
        v.put("tc", tcId);
        v.put("st", status);
        v.put("ex", user);
        v.put("run", null);
        v.put("p", project);
        v.put("sc", spec.get("scenarioId"));
        v.put("ver", spec.get("specVersion") == null ? 0 : spec.get("specVersion"));
        v.put("spec", JsonUtil.toJson(spec));
        v.put("stale", "Y".equals(tc.get(0).get("STALE_YN")) ? "Y" : "N");
        v.put("env", body.get("envId") == null || String.valueOf(body.get("envId")).isBlank() ? null : Long.valueOf(String.valueOf(body.get("envId"))));
        v.put("mode", "MANUAL");
        v.put("kind", kind);
        v.put("seq", 0);
        v.put("jv", "MANUAL");
        v.put("sum", ExecStore.cut(summary, 1000));
        v.put("detail", JsonUtil.toJson(Map.of("registeredManually", true, "note", String.valueOf(body.getOrDefault("note", "")))));
        v.put("end", new java.sql.Timestamp(System.currentTimeMillis()));
        v.put("ms", null);
        v.put("ev", null);
        Object execDate = body.get("execDate");
        v.put("execDate", execDate == null || String.valueOf(execDate).isBlank() ? null
                : java.sql.Timestamp.valueOf(LocalDate.parse(String.valueOf(execDate)).atStartOfDay()));
        store.insertResult(v);
        return detail(id);
    }

    // ================================================================== R6 invalidate

    public Map<String, Object> invalidate(String resultId, Map<String, Object> body, String user) {
        Map<String, Object> r = require(resultId);
        String reason = body == null || body.get("reason") == null ? "" : String.valueOf(body.get("reason")).strip();
        if (reason.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "무효 사유를 입력하세요");
        }
        if (!FINAL.contains(String.valueOf(r.get("execStatus")))) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "끝난 결과만 무효 처리할 수 있습니다");
        }
        if ("N".equals(r.get("validYn"))) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "이미 무효 처리된 결과입니다");
        }
        Long open = store.jdbc().queryForObject("SELECT COUNT(*) FROM TB_TEST_DEFECT_RESULT l JOIN TEST_DEFECT_MGMT d ON d.DEFECT_ID = l.DEFECT_ID "
                + "WHERE l.RESULT_ID = :id AND d.STATUS NOT IN ('CLOSED', 'REJECTED')", Map.of("id", resultId), Long.class);
        if (open != null && open > 0) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "진행 중인 결함이 연결된 결과는 무효 처리할 수 없습니다 (결함을 먼저 처리)");
        }
        store.invalidate(resultId, reason, user);
        return detail(resultId);
    }

    // ================================================================== evidence (R7)

    public Map<String, Object> upload(String ownerKind, String ownerId, Integer step, MultipartFile file, String user) {
        if (file == null || file.isEmpty()) {
            throw new AnalyzerException(ErrorCode.EXEC_004, "빈 파일");
        }
        if (file.getSize() > props.getExec().getMaxUploadMb() * 1024L * 1024L) {
            throw new AnalyzerException(ErrorCode.EXEC_004, "파일 크기 제한 " + props.getExec().getMaxUploadMb() + "MB 초과");
        }
        String name = Paths.get(String.valueOf(file.getOriginalFilename())).getFileName().toString().replaceAll("[\\\\/:*?\"<>|]", "_");
        Path dir = evidenceRoot().resolve(ownerKind.toLowerCase()).resolve(ownerId.replaceAll("[^A-Za-z0-9_-]", "_"));
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(System.currentTimeMillis() + "_" + name);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new DigestInputStream(file.getInputStream(), md)) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            String sha = HexFormat.of().formatHex(md.digest());
            String mime = file.getContentType();
            String kind = mime != null && mime.startsWith("image/") ? "SCREENSHOT" : name.endsWith(".log") || name.endsWith(".txt") ? "LOG" : "FILE";
            long id = store.insertEvidence(ownerKind, ownerId, step, kind, target.toString(), name, mime, file.getSize(), sha, user);
            return store.findEvidence(id);
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new AnalyzerException(ErrorCode.EXEC_004, "증빙 저장 실패: " + e.getMessage());
        }
    }

    public Map<String, Object> evidenceFile(long id) {
        Map<String, Object> e = store.findEvidence(id);
        if (e == null) {
            throw new AnalyzerException(ErrorCode.EXEC_004, "증빙 없음: " + id);
        }
        Path p = Paths.get(String.valueOf(e.get("filePath"))).toAbsolutePath().normalize();
        if (!p.startsWith(evidenceRoot().toAbsolutePath().normalize()) || !Files.isRegularFile(p)) {
            throw new AnalyzerException(ErrorCode.EXEC_004, "증빙 파일을 찾을 수 없습니다");
        }
        e.put("path", p);
        return e;
    }

    private Path evidenceRoot() {
        String d = props.getExec().getEvidenceDir();
        return d == null || d.isBlank() ? Paths.get(props.getWorkspaceDir(), "evidence") : Paths.get(d);
    }

    // ================================================================== stats / targets

    public Map<String, Object> stats(String project, String kind) {
        return stats(project, kind, null);
    }

    /** Dashboard figures; analysisRunId narrows TCs (by their scenario's RUN), results and defects to one analysis RUN. */
    public Map<String, Object> stats(String project, String kind, Long analysisRunId) {
        String k = kind == null || kind.isBlank() ? "OFFICIAL" : kind.toUpperCase();
        MapSqlParameterSource p = new MapSqlParameterSource("p", project).addValue("k", k).addValue("ar", analysisRunId);
        String xr = analysisRunId == null ? "" : " AND x.ANALYSIS_RUN_ID = :ar";
        String sr = analysisRunId == null ? "" : " AND " + ScenarioRunSql.inRun("ar");
        String dr = analysisRunId == null ? "" : " AND ANALYSIS_RUN_ID = :ar";
        // latest valid result per TC
        List<Map<String, Object>> latest = store.jdbc().queryForList("SELECT EXEC_STATUS, COUNT(*) AS CNT FROM (SELECT x.EXEC_STATUS, ROW_NUMBER() OVER "
                + "(PARTITION BY x.TC_ID ORDER BY x.EXEC_DATE DESC) RN FROM TEST_EXEC_RESULT x WHERE x.PROJECT_CODE = :p AND x.RESULT_KIND = :k "
                + "AND x.VALID_YN = 'Y' AND x.EXEC_STATUS IN ('PASS', 'FAIL', 'BLOCK')" + xr + ") WHERE RN = 1 GROUP BY EXEC_STATUS", p);
        Map<String, Object> byStatus = new LinkedHashMap<>();
        latest.forEach(r -> byStatus.put(String.valueOf(r.get("EXEC_STATUS")), ExecStore.n(r.get("CNT"))));
        Long tcTotal = store.jdbc().queryForObject("SELECT COUNT(*) FROM TEST_CASE_SPEC c JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID "
                + "WHERE s.PROJECT_CODE = :p AND c.STATUS <> 'RETIRED'" + sr, p, Long.class);
        Long ready = store.jdbc().queryForObject("SELECT COUNT(*) FROM TEST_CASE_SPEC c JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID "
                + "WHERE s.PROJECT_CODE = :p AND c.STATUS = 'READY'" + sr, p, Long.class);
        Long waiting = store.jdbc().queryForObject("SELECT COUNT(*) FROM TEST_EXEC_RESULT x WHERE x.PROJECT_CODE = :p AND x.EXEC_STATUS = 'WAITING'" + xr,
                p, Long.class);
        Long openDefects = store.jdbc().queryForObject("SELECT COUNT(*) FROM TEST_DEFECT_MGMT WHERE PROJECT_CODE = :p AND STATUS IN ('OPEN', 'IN_PROGRESS')"
                + dr, p, Long.class);
        Long resolved = store.jdbc().queryForObject("SELECT COUNT(*) FROM TEST_DEFECT_MGMT WHERE PROJECT_CODE = :p AND STATUS = 'RESOLVED'" + dr,
                p, Long.class);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kind", k);
        out.put("analysisRunId", analysisRunId);
        out.put("tcTotal", tcTotal);
        out.put("tcReady", ready);
        out.put("latest", byStatus);
        long executed = byStatus.values().stream().mapToLong(v -> (Long) v).sum();
        out.put("executed", executed);
        out.put("passRate", executed == 0 ? null : Math.round(1000.0 * ((Long) byStatus.getOrDefault("PASS", 0L)) / executed) / 10.0);
        out.put("waiting", waiting);
        out.put("openDefects", openDefects);
        out.put("resolvedDefects", resolved);
        out.put("judgeVersion", ExpectedJudge.VERSION);
        return out;
    }

    /** Scenario → TC tree for the run screen with each TC's latest result. */
    public Map<String, Object> targets(String project) {
        return targets(project, null);
    }

    /** Scenario → TC tree; analysisRunId keeps the scenarios generated from that analysis RUN's flows. */
    public Map<String, Object> targets(String project, Long analysisRunId) {
        List<Map<String, Object>> rows = store.jdbc().queryForList("SELECT s.SCENARIO_ID, s.SCENARIO_NAME, s.BIZ_CODE, s.STATUS AS SC_STATUS, s.STALE_YN, "
                + "c.TC_ID, c.TC_NO, c.TC_NAME, c.TC_TYPE, c.EXEC_CHANNEL, c.EXPECTED_KIND, c.STATUS AS TC_STATUS, "
                + "(SELECT COUNT(*) FROM TEST_CASE_STEP st WHERE st.TC_ID = c.TC_ID) AS STEP_CNT, "
                + "l.EXEC_STATUS AS LAST_STATUS, l.EXEC_DATE AS LAST_DATE, l.RESULT_ID AS LAST_RESULT_ID "
                + "FROM TEST_SCENARIO_MASTER s JOIN TEST_CASE_SPEC c ON c.SCENARIO_ID = s.SCENARIO_ID "
                + "LEFT JOIN (SELECT TC_ID, EXEC_STATUS, EXEC_DATE, RESULT_ID, ROW_NUMBER() OVER (PARTITION BY TC_ID ORDER BY EXEC_DATE DESC) RN "
                + "FROM TEST_EXEC_RESULT WHERE VALID_YN = 'Y') l ON l.TC_ID = c.TC_ID AND l.RN = 1 "
                + "WHERE s.PROJECT_CODE = :p AND s.STATUS <> 'RETIRED' AND c.STATUS <> 'RETIRED'"
                + (analysisRunId == null ? "" : " AND " + ScenarioRunSql.inRun("ar"))
                + " ORDER BY s.BIZ_CODE, s.SCENARIO_NO, c.TC_NO",
                new MapSqlParameterSource("p", project).addValue("ar", analysisRunId));
        Map<String, Map<String, Object>> scenarios = new LinkedHashMap<>();
        for (Map<String, Object> raw : rows) {
            Map<String, Object> r = ExecStore.normalize(raw);
            Map<String, Object> sc = scenarios.computeIfAbsent(String.valueOf(r.get("scenarioId")), k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("scenarioId", r.get("scenarioId"));
                m.put("scenarioName", r.get("scenarioName"));
                m.put("bizCode", r.get("bizCode"));
                m.put("status", r.get("scStatus"));
                m.put("stale", "Y".equals(r.get("staleYn")));
                m.put("cases", new ArrayList<Map<String, Object>>());
                return m;
            });
            Map<String, Object> c = new LinkedHashMap<>();
            for (String k : List.of("tcId", "tcNo", "tcName", "tcType", "execChannel", "expectedKind", "tcStatus", "stepCnt", "lastStatus",
                    "lastDate", "lastResultId")) {
                c.put(k, r.get(k));
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> cases = (List<Map<String, Object>>) sc.get("cases");
            cases.add(c);
        }
        List<Map<String, Object>> list = new ArrayList<>(scenarios.values());
        if (order != null) {
            // the tree in run order: screen by screen, 조회 → 등록 → 수정 → 엑셀 → 삭제 (or as saved)
            Map<String, Integer> pos = new LinkedHashMap<>();
            for (Map<String, Object> s : order.scenarios(project, analysisRunId)) {
                pos.put(String.valueOf(s.get("scenarioId")), pos.size());
                Map<String, Object> sc = scenarios.get(String.valueOf(s.get("scenarioId")));
                if (sc != null) {
                    sc.put("menuPath", s.get("menuPath"));
                    sc.put("menuKey", s.get("menuKey"));
                    sc.put("kind", s.get("kind"));
                    sc.put("execOrder", s.get("execOrder"));
                }
            }
            list.sort(java.util.Comparator.comparingInt(s -> pos.getOrDefault(String.valueOf(s.get("scenarioId")), Integer.MAX_VALUE)));
        }
        return Map.of("scenarios", list);
    }
}
