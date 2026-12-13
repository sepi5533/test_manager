package com.testmanager.analyzer.exec.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Defects (step5 5-A D1–D7). OPEN → IN_PROGRESS → RESOLVED → CLOSED, REJECTED from OPEN / IN_PROGRESS,
 * RESOLVED → IN_PROGRESS reopens. CLOSED needs a valid PASS retest result linked to the defect, judged by
 * someone other than the person who fixed it (analyzer.exec.verifier-must-differ).
 */
@Service
public class DefectService {

    private static final Map<String, Set<String>> NEXT = Map.of(
            "OPEN", Set.of("IN_PROGRESS", "REJECTED"),
            "IN_PROGRESS", Set.of("RESOLVED", "REJECTED"),
            "RESOLVED", Set.of("CLOSED", "IN_PROGRESS"),
            "CLOSED", Set.of(),
            "REJECTED", Set.of("OPEN"));
    private static final Set<String> SEVERITIES = Set.of("CRITICAL", "MAJOR", "MINOR", "TRIVIAL");
    private static final Set<String> CATEGORIES = Set.of("APP", "SPEC", "ENV", "DATA");

    private final ExecStore store;
    private final ExecRunService runs;
    private final AnalyzerProperties props;

    public DefectService(ExecStore store, ExecRunService runs, AnalyzerProperties props) {
        this.store = store;
        this.runs = runs;
        this.props = props;
    }

    // ================================================================== read

    public Map<String, Object> list(String project, Map<String, String> f) {
        StringBuilder sql = new StringBuilder("SELECT d.DEFECT_ID, d.DEFECT_TITLE, d.STATUS, d.SEVERITY, d.PRIORITY, d.DEFECT_CATEGORY, d.TC_ID, "
                + "d.RESULT_ID, d.SCENARIO_ID, d.ASSIGNEE_ID, d.DEFECT_MANAGER_ID, d.FIX_VERIFIER_ID, d.RETEST_RESULT_ID, d.REG_DT, d.MOD_DT, "
                + "d.LOCK_VERSION, d.ANALYSIS_RUN_ID, c.TC_NAME, s.SCENARIO_NAME FROM TEST_DEFECT_MGMT d JOIN TEST_CASE_SPEC c ON c.TC_ID = d.TC_ID "
                + "JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = d.SCENARIO_ID WHERE d.PROJECT_CODE = :p");
        MapSqlParameterSource p = new MapSqlParameterSource("p", project);
        if (f.get("status") != null && !f.get("status").isBlank()) {
            List<String> st = List.of(f.get("status").split(","));
            sql.append(" AND d.STATUS IN (:status)");
            p.addValue("status", st);
        }
        for (String[] kv : new String[][] {{"severity", "d.SEVERITY"}, {"assignee", "d.ASSIGNEE_ID"}, {"tcId", "d.TC_ID"},
                {"category", "d.DEFECT_CATEGORY"}}) {
            if (f.get(kv[0]) != null && !f.get(kv[0]).isBlank()) {
                sql.append(" AND ").append(kv[1]).append(" = :").append(kv[0]);
                p.addValue(kv[0], f.get(kv[0]).strip());
            }
        }
        Long ar = ExecStore.runParam(f.get("analysisRunId"));
        if (ar != null) {
            sql.append(" AND d.ANALYSIS_RUN_ID = :ar");
            p.addValue("ar", ar);
        }
        if (f.get("q") != null && !f.get("q").isBlank()) {
            sql.append(" AND (UPPER(d.DEFECT_TITLE) LIKE :q OR d.DEFECT_ID LIKE :q OR UPPER(c.TC_NAME) LIKE :q)");
            p.addValue("q", "%" + f.get("q").strip().toUpperCase() + "%");
        }
        sql.append(" ORDER BY d.MOD_DT DESC FETCH FIRST 500 ROWS ONLY");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("defects", store.jdbc().queryForList(sql.toString(), p).stream().map(ExecStore::normalize).toList());
        out.put("transitions", NEXT);
        return out;
    }

    public Map<String, Object> get(String id) {
        Map<String, Object> d = require(id);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("defect", d);
        out.put("next", NEXT.getOrDefault(String.valueOf(d.get("status")), Set.of()));
        out.put("history", store.jdbc().queryForList("SELECT * FROM TB_TEST_DEFECT_HIST WHERE DEFECT_ID = :id ORDER BY ACTED_AT, HIST_ID",
                Map.of("id", id)).stream().map(ExecStore::normalize).toList());
        out.put("results", store.jdbc().queryForList("SELECT l.RELATION, x.RESULT_ID, x.EXEC_STATUS, x.EXEC_DATE, x.EXECUTOR_ID, x.VALID_YN, "
                + "x.RESULT_KIND, x.RESULT_SUMMARY FROM TB_TEST_DEFECT_RESULT l JOIN TEST_EXEC_RESULT x ON x.RESULT_ID = l.RESULT_ID "
                + "WHERE l.DEFECT_ID = :id ORDER BY x.EXEC_DATE", Map.of("id", id)).stream().map(ExecStore::normalize).toList());
        out.put("evidence", store.evidence("DEFECT", id));
        return out;
    }

    private Map<String, Object> require(String id) {
        List<Map<String, Object>> r = store.jdbc().queryForList("SELECT d.*, c.TC_NAME, s.SCENARIO_NAME FROM TEST_DEFECT_MGMT d "
                + "JOIN TEST_CASE_SPEC c ON c.TC_ID = d.TC_ID JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = d.SCENARIO_ID WHERE d.DEFECT_ID = :id",
                Map.of("id", id));
        if (r.isEmpty()) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "결함 없음: " + id);
        }
        return ExecStore.normalize(r.get(0));
    }

    // ================================================================== D1 draft / create

    /** Pre-filled form from a FAIL / BLOCK result: AI analysis when present, otherwise the failed step; open defects of the same TC. */
    public Map<String, Object> draft(String resultId) {
        Map<String, Object> r = store.findResult(resultId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "테스트 결과 없음: " + resultId);
        }
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("resultId", resultId);
        d.put("tcId", r.get("tcId"));
        d.put("tcName", r.get("tcName"));
        Map<String, Object> ai = r.get("aiAnalysisJson") == null ? null : JsonUtil.toMap(String.valueOf(r.get("aiAnalysisJson")));
        String summary = r.get("resultSummary") == null ? "" : String.valueOf(r.get("resultSummary"));
        if (ai != null && ai.get("defectTitle") != null) {
            d.put("title", ai.get("defectTitle"));
            d.put("desc", ai.getOrDefault("defectDesc", summary));
            d.put("cause", ai.get("cause"));
            d.put("category", CATEGORIES.contains(String.valueOf(ai.get("category"))) ? ai.get("category") : null);
            d.put("severity", SEVERITIES.contains(String.valueOf(ai.get("severity"))) ? ai.get("severity") : "MAJOR");
            d.put("source", "AI");
            d.put("aiModel", ai.get("_model"));
        } else {
            d.put("title", "[" + r.get("tcName") + "] " + ExecStore.cut(summary, 200));
            d.put("desc", "TC: " + r.get("tcId") + " " + r.get("tcName") + "\n결과: " + r.get("execStatus") + " (" + resultId + ")\n" + summary);
            d.put("severity", "MAJOR");
            d.put("category", "BLOCK".equals(r.get("execStatus")) ? "ENV" : "APP");
            d.put("source", "RULE");
        }
        d.put("assignee", r.get("devId"));
        d.put("duplicates", store.jdbc().queryForList("SELECT DEFECT_ID, DEFECT_TITLE, STATUS, REG_DT FROM TEST_DEFECT_MGMT WHERE TC_ID = :tc "
                + "AND STATUS NOT IN ('CLOSED', 'REJECTED') ORDER BY REG_DT DESC", Map.of("tc", r.get("tcId"))).stream().map(ExecStore::normalize).toList());
        return d;
    }

    /** body: resultId, title, desc, severity, priority, category, assignee, cause; or linkTo (existing defect → REPEAT link). */
    @Transactional
    public Map<String, Object> create(Map<String, Object> body, String user) {
        String resultId = str(body.get("resultId"));
        Map<String, Object> r = resultId == null ? null : store.findResult(resultId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.DEF_002, "결함은 테스트 결과에서 등록합니다 (resultId)");
        }
        if (!Set.of("FAIL", "BLOCK").contains(String.valueOf(r.get("execStatus")))) {
            throw new AnalyzerException(ErrorCode.DEF_002, "FAIL·BLOCK 결과에서만 결함을 등록할 수 있습니다");
        }
        if (body.get("linkTo") != null) {
            return link(String.valueOf(body.get("linkTo")), resultId, "REPEAT", user);
        }
        String title = str(body.get("title"));
        String desc = str(body.get("desc"));
        if (title == null || desc == null) {
            throw new AnalyzerException(ErrorCode.DEF_002, "제목과 내용은 필수입니다");
        }
        String severity = upper(body.get("severity"), "MAJOR");
        String priority = upper(body.get("priority"), "M");
        String category = upper(body.get("category"), null);
        if (!SEVERITIES.contains(severity) || !Set.of("H", "M", "L").contains(priority) || category != null && !CATEGORIES.contains(category)) {
            throw new AnalyzerException(ErrorCode.DEF_002, "심각도·우선순위·분류 값 오류");
        }
        long seq = store.jdbc().queryForObject("SELECT SQ_TEST_DEFECT.NEXTVAL FROM DUAL", Map.of(), Long.class);
        String id = "D" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + String.format("%04d", seq);
        store.jdbc().update("INSERT INTO TEST_DEFECT_MGMT (DEFECT_ID, RESULT_ID, TC_ID, EXEC_DATE, DEFECT_DESC, DEFECT_MANAGER_ID, STATUS, "
                + "PROJECT_CODE, SCENARIO_ID, SPEC_VERSION, DEFECT_TITLE, SEVERITY, PRIORITY, DEFECT_CATEGORY, ASSIGNEE_ID, CAUSE_DESC, REG_ID, MOD_ID, "
                + "ANALYSIS_RUN_ID) VALUES (:id, :rid, :tc, (SELECT CAST(EXEC_DATE AS DATE) FROM TEST_EXEC_RESULT WHERE RESULT_ID = :rid), :desc, :mgr, "
                + "'OPEN', :p, :sc, :ver, :title, :sev, :pri, :cat, :asg, :cause, :u, :u, "
                + "(SELECT ANALYSIS_RUN_ID FROM TEST_EXEC_RESULT WHERE RESULT_ID = :rid))",
                new MapSqlParameterSource("id", id).addValue("rid", resultId).addValue("tc", r.get("tcId"))
                        .addValue("desc", desc).addValue("mgr", nz(str(body.get("manager")), user)).addValue("p", r.get("projectCode"))
                        .addValue("sc", r.get("scenarioId")).addValue("ver", r.get("specVersion")).addValue("title", ExecStore.cut(title, 300))
                        .addValue("sev", severity).addValue("pri", priority).addValue("cat", category).addValue("asg", str(body.get("assignee")))
                        .addValue("cause", str(body.get("cause"))).addValue("u", user));
        store.jdbc().update("INSERT INTO TB_TEST_DEFECT_RESULT (DEFECT_ID, RESULT_ID, RELATION, REG_ID) VALUES (:d, :r, 'ORIGIN', :u)",
                Map.of("d", id, "r", resultId, "u", user));
        hist(id, "CREATE", null, "OPEN", str(body.get("source")) != null ? "등록 (초안: " + body.get("source") + ")" : "등록", null, user);
        return get(id);
    }

    @Transactional
    public Map<String, Object> link(String defectId, String resultId, String relation, String user) {
        require(defectId);
        if (store.findResult(resultId) == null) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "테스트 결과 없음: " + resultId);
        }
        Long exists = store.jdbc().queryForObject("SELECT COUNT(*) FROM TB_TEST_DEFECT_RESULT WHERE DEFECT_ID = :d AND RESULT_ID = :r",
                Map.of("d", defectId, "r", resultId), Long.class);
        if (exists == null || exists == 0) {
            store.jdbc().update("INSERT INTO TB_TEST_DEFECT_RESULT (DEFECT_ID, RESULT_ID, RELATION, REG_ID) VALUES (:d, :r, :rel, :u)",
                    Map.of("d", defectId, "r", resultId, "rel", relation, "u", user));
            hist(defectId, "COMMENT", null, null, "결과 연결 " + resultId + " (" + relation + ")", null, user);
        }
        return get(defectId);
    }

    // ================================================================== D3 edit

    @Transactional
    public Map<String, Object> update(String id, Map<String, Object> body, String user) {
        Map<String, Object> d = require(id);
        long lock = num(body.get("lockVersion"), -1);
        if (lock != ExecStore.n(d.get("lockVersion"))) {
            throw new AnalyzerException(ErrorCode.DEF_005, "다른 사용자가 먼저 수정했습니다. 새로 고침 후 다시 시도하세요");
        }
        Map<String, String> cols = new LinkedHashMap<>();
        cols.put("title", "DEFECT_TITLE");
        cols.put("desc", "DEFECT_DESC");
        cols.put("severity", "SEVERITY");
        cols.put("priority", "PRIORITY");
        cols.put("category", "DEFECT_CATEGORY");
        cols.put("assignee", "ASSIGNEE_ID");
        cols.put("cause", "CAUSE_DESC");
        cols.put("fix", "FIX_DESC");
        Map<String, Object> changed = new LinkedHashMap<>();
        StringBuilder set = new StringBuilder();
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("u", user).addValue("lv", lock);
        for (Map.Entry<String, String> e : cols.entrySet()) {
            if (!body.containsKey(e.getKey())) {
                continue;
            }
            String v = str(body.get(e.getKey()));
            if (Set.of("severity", "priority", "category").contains(e.getKey()) && v != null) {
                v = v.toUpperCase();
            }
            if ("severity".equals(e.getKey()) && !SEVERITIES.contains(v) || "priority".equals(e.getKey()) && !Set.of("H", "M", "L").contains(v)
                    || "category".equals(e.getKey()) && v != null && !CATEGORIES.contains(v)) {
                throw new AnalyzerException(ErrorCode.DEF_002, e.getKey() + " 값 오류");
            }
            if (("title".equals(e.getKey()) || "desc".equals(e.getKey())) && v == null) {
                throw new AnalyzerException(ErrorCode.DEF_002, "제목과 내용은 비울 수 없습니다");
            }
            Object old = d.get(camel(e.getValue()));
            if (!String.valueOf(old).equals(String.valueOf(v))) {
                changed.put(e.getKey(), Map.of("from", String.valueOf(old), "to", String.valueOf(v)));
                set.append(", ").append(e.getValue()).append(" = :").append(e.getKey());
                p.addValue(e.getKey(), "title".equals(e.getKey()) ? ExecStore.cut(v, 300) : v);
            }
        }
        if (changed.isEmpty()) {
            return get(id);
        }
        int n = store.jdbc().update("UPDATE TEST_DEFECT_MGMT SET MOD_ID = :u, MOD_DT = SYSTIMESTAMP, LOCK_VERSION = LOCK_VERSION + 1" + set
                + " WHERE DEFECT_ID = :id AND LOCK_VERSION = :lv", p);
        if (n == 0) {
            throw new AnalyzerException(ErrorCode.DEF_005, "다른 사용자가 먼저 수정했습니다");
        }
        hist(id, "EDIT", null, null, str(body.get("comment")), changed, user);
        return get(id);
    }

    @Transactional
    public Map<String, Object> comment(String id, Map<String, Object> body, String user) {
        require(id);
        String text = str(body.get("comment"));
        if (text == null) {
            throw new AnalyzerException(ErrorCode.DEF_002, "의견을 입력하세요");
        }
        hist(id, "COMMENT", null, null, text, null, user);
        return get(id);
    }

    // ================================================================== D4 transitions

    /** body: to, comment, lockVersion, fix (RESOLVED), retestResultId (CLOSED). */
    @Transactional
    public Map<String, Object> transition(String id, Map<String, Object> body, String user) {
        Map<String, Object> d = require(id);
        String from = String.valueOf(d.get("status"));
        String to = upper(body.get("to"), "");
        long lock = num(body.get("lockVersion"), -1);
        if (lock != ExecStore.n(d.get("lockVersion"))) {
            throw new AnalyzerException(ErrorCode.DEF_005, "다른 사용자가 먼저 수정했습니다. 새로 고침 후 다시 시도하세요");
        }
        if (!NEXT.getOrDefault(from, Set.of()).contains(to)) {
            throw new AnalyzerException(ErrorCode.DEF_001, from + " → " + to + " 전이는 허용되지 않습니다");
        }
        String comment = str(body.get("comment"));
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("to", to).addValue("u", user).addValue("lv", lock);
        StringBuilder extra = new StringBuilder();
        switch (to) {
            case "IN_PROGRESS" -> {
                if ("RESOLVED".equals(from) && comment == null) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "재조치 사유를 입력하세요");
                }
                if (d.get("assigneeId") == null && str(body.get("assignee")) == null) {
                    p.addValue("asg", user);
                } else {
                    p.addValue("asg", nz(str(body.get("assignee")), String.valueOf(d.get("assigneeId"))));
                }
                extra.append(", ASSIGNEE_ID = :asg, RESOLVED_AT = NULL, FIX_COMPLETE_DATE = NULL");
            }
            case "RESOLVED" -> {
                String fix = nz(str(body.get("fix")), str(d.get("fixDesc")));
                if (fix == null) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "조치 내용을 입력하세요");
                }
                p.addValue("fix", fix);
                extra.append(", FIX_DESC = :fix, RESOLVED_AT = SYSTIMESTAMP, FIX_COMPLETE_DATE = SYSDATE");
            }
            case "REJECTED" -> {
                if (comment == null) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "결함 아님 사유를 입력하세요");
                }
                if (body.get("duplicateOf") != null) {
                    p.addValue("dup", str(body.get("duplicateOf")));
                    extra.append(", DUPLICATE_OF = :dup");
                }
            }
            case "CLOSED" -> {
                String retest = nz(str(body.get("retestResultId")), str(d.get("retestResultId")));
                if (retest == null) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "재테스트 PASS 결과가 있어야 확인완료 처리할 수 있습니다");
                }
                Map<String, Object> rr = store.findResult(retest);
                if (rr == null || !"PASS".equals(rr.get("execStatus")) || !"Y".equals(rr.get("validYn"))) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "재테스트 결과가 유효한 PASS가 아닙니다: " + retest);
                }
                if (!String.valueOf(rr.get("tcId")).equals(String.valueOf(d.get("tcId")))) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "다른 TC의 결과입니다");
                }
                if (props.getExec().isVerifierMustDiffer() && user.equals(d.get("assigneeId"))) {
                    throw new AnalyzerException(ErrorCode.DEF_002, "조치 담당자가 아닌 사람이 확인해야 합니다");
                }
                p.addValue("rt", retest);
                extra.append(", RETEST_RESULT_ID = :rt, FIX_VERIFIER_ID = :u, CLOSED_AT = SYSTIMESTAMP");
                Long linked = store.jdbc().queryForObject("SELECT COUNT(*) FROM TB_TEST_DEFECT_RESULT WHERE DEFECT_ID = :d AND RESULT_ID = :r",
                        Map.of("d", id, "r", retest), Long.class);
                if (linked == null || linked == 0) {
                    store.jdbc().update("INSERT INTO TB_TEST_DEFECT_RESULT (DEFECT_ID, RESULT_ID, RELATION, REG_ID) VALUES (:d, :r, 'RETEST', :u)",
                            Map.of("d", id, "r", retest, "u", user));
                }
            }
            case "OPEN" -> {
                extra.append(", DUPLICATE_OF = NULL");
            }
            default -> {
            }
        }
        int n = store.jdbc().update("UPDATE TEST_DEFECT_MGMT SET STATUS = :to, MOD_ID = :u, MOD_DT = SYSTIMESTAMP, LOCK_VERSION = LOCK_VERSION + 1"
                + extra + " WHERE DEFECT_ID = :id AND LOCK_VERSION = :lv", p);
        if (n == 0) {
            throw new AnalyzerException(ErrorCode.DEF_005, "다른 사용자가 먼저 수정했습니다");
        }
        hist(id, "TRANSITION", from, to, comment, null, user);
        return get(id);
    }

    // ================================================================== D5 retest

    /** Creates a run of the defect's TC (body: envId, mode, kind) linked as RETEST. */
    public Map<String, Object> retest(String id, Map<String, Object> body, String user) {
        Map<String, Object> d = require(id);
        if (!Set.of("RESOLVED", "IN_PROGRESS").contains(String.valueOf(d.get("status")))) {
            throw new AnalyzerException(ErrorCode.DEF_001, "조치중·조치완료 결함만 재테스트할 수 있습니다");
        }
        Map<String, Object> b = new LinkedHashMap<>(body == null ? Map.of() : body);
        if (b.get("envId") == null) {
            Map<String, Object> origin = store.findResult(String.valueOf(d.get("resultId")));
            b.put("envId", origin == null ? null : origin.get("envId"));
            b.putIfAbsent("mode", origin == null ? "MANUAL" : origin.get("execMode"));
        }
        b.put("tcIds", List.of(d.get("tcId")));
        b.put("retestDefectId", id);
        b.putIfAbsent("kind", "OFFICIAL");
        Map<String, Object> run = runs.create(String.valueOf(d.get("projectCode")), b, user);
        hist(id, "COMMENT", null, null, "재테스트 실행 #" + run.get("execRunId"), null, user);
        return run;
    }

    // ================================================================== helpers

    private void hist(String id, String action, String from, String to, String comment, Map<String, Object> changed, String user) {
        store.jdbc().update("INSERT INTO TB_TEST_DEFECT_HIST (DEFECT_ID, ACTION, FROM_STATUS, TO_STATUS, COMMENT_TEXT, CHANGED_FIELDS_JSON, ACTOR_ID) "
                + "VALUES (:id, :a, :f, :t, :c, :ch, :u)", new MapSqlParameterSource("id", id).addValue("a", action).addValue("f", from)
                        .addValue("t", to).addValue("c", ExecStore.cut(comment, 4000)).addValue("ch", changed == null ? null : JsonUtil.toJson(changed))
                        .addValue("u", user));
    }

    private static String camel(String col) {
        StringBuilder sb = new StringBuilder();
        boolean up = false;
        for (char c : col.toLowerCase().toCharArray()) {
            if (c == '_') {
                up = true;
            } else {
                sb.append(up ? Character.toUpperCase(c) : c);
                up = false;
            }
        }
        return sb.toString();
    }

    private static String str(Object o) {
        return o == null || String.valueOf(o).isBlank() ? null : String.valueOf(o).strip();
    }

    private static String nz(String a, String b) {
        return a != null ? a : b == null || "null".equals(b) ? null : b;
    }

    private static String upper(Object o, String d) {
        String s = str(o);
        return s == null ? d : s.toUpperCase();
    }

    private static long num(Object o, long d) {
        try {
            return o == null ? d : Long.parseLong(String.valueOf(o).replaceAll("\\.0$", ""));
        } catch (NumberFormatException e) {
            return d;
        }
    }

}
