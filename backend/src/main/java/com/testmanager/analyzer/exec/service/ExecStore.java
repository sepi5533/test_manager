package com.testmanager.analyzer.exec.service;

import java.sql.Clob;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.ScenarioRunSql;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * JDBC access to the V11 execution tables. Result, step, query and evidence rows are inserted once;
 * the only updates are the progress columns of a running / waiting result, the confirmation of a
 * step that waited for a person (WAITING_USER → judged) and the invalidation columns (step5 10.1).
 */
@Component
public class ExecStore {

    private final NamedParameterJdbcTemplate jdbc;

    public ExecStore(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    public NamedParameterJdbcTemplate jdbc() {
        return jdbc;
    }

    // ------------------------------------------------------------------ runs

    public long insertRun(String project, Long envId, String kind, String mode, Map<String, Object> scope, Map<String, Object> options,
                          int total, Long sourceRunId, String user) {
        return insertRun(project, envId, kind, mode, scope, options, total, sourceRunId, null, user);
    }

    public long insertRun(String project, Long envId, String kind, String mode, Map<String, Object> scope, Map<String, Object> options,
                          int total, Long sourceRunId, Long analysisRunId, String user) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update("INSERT INTO TB_TEST_EXEC_RUN (PROJECT_CODE, ENV_ID, RUN_KIND, EXEC_MODE, SCOPE_JSON, OPTIONS_JSON, STATUS, TOTAL_CNT, "
                + "SOURCE_RUN_ID, REQUESTED_BY, ANALYSIS_RUN_ID) VALUES (:p, :env, :kind, :mode, :scope, :opt, 'QUEUED', :total, :src, :u, :ar)",
                new MapSqlParameterSource("p", project).addValue("env", envId).addValue("kind", kind).addValue("mode", mode)
                        .addValue("scope", JsonUtil.toJson(scope)).addValue("opt", JsonUtil.toJson(options)).addValue("total", total)
                        .addValue("src", sourceRunId).addValue("u", user).addValue("ar", analysisRunId), kh, new String[] {"EXEC_RUN_ID"});
        return kh.getKey().longValue();
    }

    public Map<String, Object> findRun(long id) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_TEST_EXEC_RUN WHERE EXEC_RUN_ID = :id", Map.of("id", id));
        return r.isEmpty() ? null : normalize(r.get(0));
    }

    public List<Map<String, Object>> listRuns(String project, int limit) {
        return listRuns(project, limit, null);
    }

    /** Execution runs of a project, of one analysis RUN when analysisRunId is given. */
    public List<Map<String, Object>> listRuns(String project, int limit, Long analysisRunId) {
        return jdbc.queryForList("SELECT r.*, e.ENV_NAME FROM TB_TEST_EXEC_RUN r LEFT JOIN TB_TEST_ENV e ON e.ENV_ID = r.ENV_ID "
                + "WHERE r.PROJECT_CODE = :p" + (analysisRunId == null ? "" : " AND r.ANALYSIS_RUN_ID = :ar")
                + " ORDER BY r.EXEC_RUN_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("p", project).addValue("n", limit).addValue("ar", analysisRunId)).stream().map(ExecStore::normalize).toList();
    }

    /** Analysis RUN of a scenario: the latest RUN that has its flow (else the RUN the flow was confirmed on). */
    public Long analysisRunOfScenario(String scenarioId) {
        List<Long> r = jdbc.queryForList("SELECT " + ScenarioRunSql.LATEST_RUN + " FROM TEST_SCENARIO_MASTER s "
                + "WHERE s.SCENARIO_ID = :s", Map.of("s", scenarioId), Long.class);
        return r.isEmpty() ? null : r.get(0);
    }

    /** analysisRunId request value: a positive number or null. */
    public static Long runParam(Object v) {
        if (v == null || String.valueOf(v).isBlank()) {
            return null;
        }
        try {
            long n = Long.parseLong(String.valueOf(v).strip());
            return n > 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void runStatus(long id, String status, String error) {
        jdbc.update("UPDATE TB_TEST_EXEC_RUN SET STATUS = :s, ERROR_MSG = NVL(:e, ERROR_MSG), "
                + "STARTED_AT = CASE WHEN :s IN ('PRECHECK', 'RUNNING') AND STARTED_AT IS NULL THEN SYSTIMESTAMP ELSE STARTED_AT END, "
                + "FINISHED_AT = CASE WHEN :s IN ('DONE', 'CANCELLED', 'FAILED') THEN SYSTIMESTAMP "
                + "WHEN :s = 'WAITING_USER' THEN NULL ELSE FINISHED_AT END WHERE EXEC_RUN_ID = :id",
                new MapSqlParameterSource("s", status).addValue("e", cut(error, 2000)).addValue("id", id));
    }

    public void runPrecheck(long id, Map<String, Object> precheck) {
        jdbc.update("UPDATE TB_TEST_EXEC_RUN SET PRECHECK_JSON = :j WHERE EXEC_RUN_ID = :id",
                new MapSqlParameterSource("j", JsonUtil.toJson(precheck)).addValue("id", id));
    }

    /** Recounts the run from its results. */
    public Map<String, Object> recount(long id) {
        Map<String, Object> c = jdbc.queryForMap("SELECT COUNT(*) AS TOTAL, "
                + "SUM(CASE WHEN EXEC_STATUS IN ('PASS', 'FAIL', 'BLOCK') THEN 1 ELSE 0 END) AS DONE, "
                + "SUM(CASE WHEN EXEC_STATUS = 'PASS' THEN 1 ELSE 0 END) AS PASS, "
                + "SUM(CASE WHEN EXEC_STATUS = 'FAIL' THEN 1 ELSE 0 END) AS FAIL, "
                + "SUM(CASE WHEN EXEC_STATUS = 'BLOCK' THEN 1 ELSE 0 END) AS BLOCK, "
                + "SUM(CASE WHEN EXEC_STATUS = 'WAITING' THEN 1 ELSE 0 END) AS WAIT, "
                + "SUM(CASE WHEN EXEC_STATUS IN ('QUEUED', 'RUNNING') THEN 1 ELSE 0 END) AS PENDING "
                + "FROM TEST_EXEC_RESULT WHERE EXEC_RUN_ID = :id", Map.of("id", id));
        jdbc.update("UPDATE TB_TEST_EXEC_RUN SET TOTAL_CNT = :t, DONE_CNT = :d, PASS_CNT = :p, FAIL_CNT = :f, BLOCK_CNT = :b, "
                + "WAIT_CNT = :w WHERE EXEC_RUN_ID = :id", new MapSqlParameterSource("t", n(c.get("TOTAL"))).addValue("d", n(c.get("DONE")))
                        .addValue("p", n(c.get("PASS"))).addValue("f", n(c.get("FAIL"))).addValue("b", n(c.get("BLOCK")))
                        .addValue("w", n(c.get("WAIT"))).addValue("id", id));
        Map<String, Object> out = new LinkedHashMap<>();
        c.forEach((k, v) -> out.put(k.toLowerCase(), n(v)));
        return out;
    }

    public boolean cancelRequested(long id) {
        return "Y".equals(jdbc.queryForObject("SELECT CANCEL_REQUESTED_YN FROM TB_TEST_EXEC_RUN WHERE EXEC_RUN_ID = :id", Map.of("id", id),
                String.class));
    }

    public void requestCancel(long id) {
        jdbc.update("UPDATE TB_TEST_EXEC_RUN SET CANCEL_REQUESTED_YN = 'Y' WHERE EXEC_RUN_ID = :id", Map.of("id", id));
    }

    // ------------------------------------------------------------------ results

    public String nextResultId() {
        long seq = jdbc.queryForObject("SELECT SQ_TEST_RESULT.NEXTVAL FROM DUAL", Map.of(), Long.class);
        return "R" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + String.format("%06d", seq);
    }

    public void insertResult(Map<String, Object> v) {
        jdbc.update("INSERT INTO TEST_EXEC_RESULT (RESULT_ID, TC_ID, EXEC_STATUS, EXECUTOR_ID, EXEC_RUN_ID, PROJECT_CODE, SCENARIO_ID, "
                + "SPEC_VERSION, SPEC_JSON, STALE_YN, ENV_ID, EXEC_MODE, RESULT_KIND, SEQ_IN_RUN, JUDGE_VER, RESULT_SUMMARY, RESULT_DETAIL, "
                + "END_DATE, ELAPSED_MS, EVIDENCE_PATH, EXEC_DATE, ANALYSIS_RUN_ID) VALUES (:id, :tc, :st, :ex, :run, :p, :sc, :ver, :spec, :stale, :env, "
                + ":mode, :kind, :seq, :jv, :sum, :detail, :end, :ms, :ev, :execDate, "
                + "NVL((SELECT r.ANALYSIS_RUN_ID FROM TB_TEST_EXEC_RUN r WHERE r.EXEC_RUN_ID = :run), "
                + "(SELECT " + ScenarioRunSql.LATEST_RUN + " FROM TEST_SCENARIO_MASTER s WHERE s.SCENARIO_ID = :sc)))", new MapSqlParameterSource(v)
                .addValue("execDate", v.get("execDate") != null ? v.get("execDate") : new java.sql.Timestamp(System.currentTimeMillis())));
    }

    public Map<String, Object> findResult(String id) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT x.*, c.TC_NAME, c.TC_KEY, c.TC_TYPE, c.EXPECTED_KIND, c.EXEC_CHANNEL, c.MENU_ID, "
                + "s.SCENARIO_NAME, s.OWNER_ID, c.DEV_ID, e.ENV_NAME FROM TEST_EXEC_RESULT x JOIN TEST_CASE_SPEC c ON c.TC_ID = x.TC_ID "
                + "JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = x.SCENARIO_ID LEFT JOIN TB_TEST_ENV e ON e.ENV_ID = x.ENV_ID "
                + "WHERE x.RESULT_ID = :id", Map.of("id", id));
        return r.isEmpty() ? null : normalize(r.get(0));
    }

    public List<Map<String, Object>> resultsOfRun(long runId) {
        return jdbc.queryForList("SELECT x.RESULT_ID, x.TC_ID, x.EXEC_STATUS, x.SEQ_IN_RUN, x.RESULT_SUMMARY, x.FAIL_STEP_SEQ, x.ELAPSED_MS, "
                + "x.EXEC_DATE, x.END_DATE, x.VALID_YN, x.EXEC_MODE, c.TC_NAME, c.EXEC_CHANNEL, c.EXPECTED_KIND, x.SCENARIO_ID "
                + "FROM TEST_EXEC_RESULT x JOIN TEST_CASE_SPEC c ON c.TC_ID = x.TC_ID WHERE x.EXEC_RUN_ID = :id ORDER BY x.SEQ_IN_RUN",
                Map.of("id", runId)).stream().map(ExecStore::normalize).toList();
    }

    public void resultStatus(String id, String status) {
        jdbc.update("UPDATE TEST_EXEC_RESULT SET EXEC_STATUS = :s, EXEC_DATE = CASE WHEN :s = 'RUNNING' AND EXEC_STATUS = 'QUEUED' "
                + "THEN SYSTIMESTAMP ELSE EXEC_DATE END WHERE RESULT_ID = :id AND EXEC_STATUS IN ('QUEUED', 'RUNNING', 'WAITING')",
                new MapSqlParameterSource("s", status).addValue("id", id));
    }

    public void saveState(String id, String stateJson) {
        jdbc.update("UPDATE TEST_EXEC_RESULT SET STATE_JSON = :j, EXEC_STATUS = 'WAITING' WHERE RESULT_ID = :id",
                new MapSqlParameterSource("j", stateJson).addValue("id", id));
    }

    public void finishResult(String id, String status, String summary, Integer failStep, Map<String, Object> context,
                             Map<String, Object> detail, Long elapsed) {
        jdbc.update("UPDATE TEST_EXEC_RESULT SET EXEC_STATUS = :s, RESULT_SUMMARY = :sum, FAIL_STEP_SEQ = :fs, CONTEXT_JSON = :ctx, "
                + "RESULT_DETAIL = :d, ELAPSED_MS = :ms, END_DATE = SYSTIMESTAMP, STATE_JSON = NULL "
                + "WHERE RESULT_ID = :id AND EXEC_STATUS IN ('QUEUED', 'RUNNING', 'WAITING')",
                new MapSqlParameterSource("s", status).addValue("sum", cut(summary, 1000)).addValue("fs", failStep)
                        .addValue("ctx", JsonUtil.toJson(context)).addValue("d", JsonUtil.toJson(detail)).addValue("ms", elapsed).addValue("id", id));
    }

    public void saveAiAnalysis(String id, Map<String, Object> analysis) {
        jdbc.update("UPDATE TEST_EXEC_RESULT SET AI_ANALYSIS_JSON = :j WHERE RESULT_ID = :id",
                new MapSqlParameterSource("j", JsonUtil.toJson(analysis)).addValue("id", id));
    }

    public void invalidate(String id, String reason, String user) {
        jdbc.update("UPDATE TEST_EXEC_RESULT SET VALID_YN = 'N', INVALID_REASON = :r, INVALID_BY = :u, INVALID_AT = SYSTIMESTAMP "
                + "WHERE RESULT_ID = :id", new MapSqlParameterSource("r", cut(reason, 1000)).addValue("u", user).addValue("id", id));
    }

    // ------------------------------------------------------------------ steps / queries

    public void insertStep(String resultId, Map<String, Object> s) {
        MapSqlParameterSource p = new MapSqlParameterSource("rid", resultId).addValue("seq", s.get("seq")).addValue("action", s.get("action"))
                .addValue("st", s.get("status")).addValue("by", s.getOrDefault("executedBy", "AUTO")).addValue("ms", s.get("elapsedMs"))
                .addValue("req", json(s.get("request"))).addValue("res", json(s.get("response"))).addValue("msg", cut(str(s.get("message")), 2000))
                .addValue("dec", json(s.get("decision"))).addValue("ai", json(s.get("aiSuggest")));
        jdbc.update("DELETE FROM TB_TEST_EXEC_STEP WHERE RESULT_ID = :rid AND STEP_SEQ = :seq AND STATUS = 'WAITING_USER'", p);
        jdbc.update("INSERT INTO TB_TEST_EXEC_STEP (RESULT_ID, STEP_SEQ, ACTION_KIND, STATUS, EXECUTED_BY, ELAPSED_MS, REQUEST_JSON, "
                + "RESPONSE_JSON, MESSAGE, DECISION_JSON, AI_SUGGEST_JSON) VALUES (:rid, :seq, :action, :st, :by, :ms, :req, :res, :msg, :dec, :ai)", p);
    }

    /** WAITING_USER → judged by a person (the one allowed change of a step row). */
    public int completeStep(String resultId, int seq, String status, String by, String user, String note) {
        return jdbc.update("UPDATE TB_TEST_EXEC_STEP SET STATUS = :s, EXECUTED_BY = :by, USER_ID = :u, USER_NOTE = :n, "
                + "ELAPSED_MS = ROUND((CAST(SYSTIMESTAMP AS DATE) - CAST(STARTED_AT AS DATE)) * 86400000) "
                + "WHERE RESULT_ID = :rid AND STEP_SEQ = :seq AND STATUS = 'WAITING_USER'",
                new MapSqlParameterSource("s", status).addValue("by", by).addValue("u", user).addValue("n", cut(note, 2000))
                        .addValue("rid", resultId).addValue("seq", seq));
    }

    public List<Map<String, Object>> steps(String resultId) {
        return jdbc.queryForList("SELECT * FROM TB_TEST_EXEC_STEP WHERE RESULT_ID = :id ORDER BY STEP_SEQ", Map.of("id", resultId))
                .stream().map(ExecStore::normalize).toList();
    }

    public void insertQuery(String resultId, int stepSeq, Map<String, Object> q) {
        jdbc.update("INSERT INTO TB_TEST_EXEC_QUERY (RESULT_ID, STEP_SEQ, QUERY_SEQ, TARGET_TABLE, SQL_TEXT, BIND_VALUES_JSON, BASELINE_MODE, "
                + "BASELINE_ROWS, ROW_COUNT, JUDGED_ROWS, ROWS_JSON, JUDGE_JSON, STATUS, ATTEMPTS, ELAPSED_MS, ERROR_CODE, ERROR_MSG) VALUES "
                + "(:rid, :step, :q, :tbl, :sql, :binds, :bm, :br, :rc, :jr, :rows, :judge, :st, :att, :ms, :ec, :em)",
                new MapSqlParameterSource("rid", resultId).addValue("step", stepSeq).addValue("q", q.get("querySeq"))
                        .addValue("tbl", cut(str(q.get("table")), 128)).addValue("sql", str(q.get("sql")))
                        .addValue("binds", json(q.get("binds"))).addValue("bm", q.getOrDefault("baselineMode", "NONE"))
                        .addValue("br", q.get("baselineRows")).addValue("rc", q.get("rowCount")).addValue("jr", q.get("judgedRows"))
                        .addValue("rows", json(q.get("rows"))).addValue("judge", json(q.get("judge"))).addValue("st", q.get("status"))
                        .addValue("att", q.getOrDefault("attempts", 1)).addValue("ms", q.get("elapsedMs"))
                        .addValue("ec", cut(str(q.get("errorCode")), 30)).addValue("em", cut(str(q.get("error")), 2000)));
    }

    public List<Map<String, Object>> queries(String resultId) {
        return jdbc.queryForList("SELECT * FROM TB_TEST_EXEC_QUERY WHERE RESULT_ID = :id ORDER BY STEP_SEQ, QUERY_SEQ", Map.of("id", resultId))
                .stream().map(ExecStore::normalize).toList();
    }

    public void insertDiff(String resultId, int stepSeq, com.testmanager.analyzer.exec.engine.DbSnapshot.Diff d) {
        jdbc.update("INSERT INTO TB_TEST_DB_DIFF (RESULT_ID, STEP_SEQ, RUN_NO, TABLE_NAME, TABLE_ROLE, COMPARE_KIND, KEY_COLUMNS, BEFORE_CNT, AFTER_CNT, "
                + "INS_CNT, UPD_CNT, DEL_CNT, ROWS_JSON, CLEANUP_SQL, NOTE) VALUES (:rid, :step, :run, :t, :role, :kind, :keys, :b, :a, :i, :u, :d, :rows, :sql, :note)",
                new MapSqlParameterSource("rid", resultId).addValue("step", stepSeq).addValue("run", d.runNo()).addValue("t", cut(d.table(), 128))
                        .addValue("role", d.role()).addValue("kind", d.kind()).addValue("keys", d.keys().isEmpty() ? null : String.join(", ", d.keys()))
                        .addValue("b", d.before()).addValue("a", d.after()).addValue("i", d.inserted()).addValue("u", d.updated()).addValue("d", d.deleted())
                        .addValue("rows", json(d.rows()), java.sql.Types.CLOB).addValue("sql", d.cleanupSql(), java.sql.Types.CLOB)
                        .addValue("note", cut(d.note(), 1000)));
    }

    public List<Map<String, Object>> diffs(String resultId) {
        return jdbc.queryForList("SELECT * FROM TB_TEST_DB_DIFF WHERE RESULT_ID = :id ORDER BY DIFF_ID", Map.of("id", resultId))
                .stream().map(ExecStore::normalize).toList();
    }

    // ------------------------------------------------------------------ evidence

    public long insertEvidence(String ownerKind, String ownerId, Integer step, String kind, String path, String name, String mime,
                               long size, String sha, String user) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update("INSERT INTO TB_TEST_EVIDENCE (OWNER_KIND, OWNER_ID, STEP_SEQ, KIND, FILE_PATH, FILE_NAME, MIME_TYPE, FILE_SIZE, SHA256, "
                + "REG_ID) VALUES (:ok, :oid, :step, :kind, :path, :name, :mime, :size, :sha, :u)",
                new MapSqlParameterSource("ok", ownerKind).addValue("oid", ownerId).addValue("step", step).addValue("kind", kind)
                        .addValue("path", path).addValue("name", cut(name, 300)).addValue("mime", cut(mime, 100)).addValue("size", size)
                        .addValue("sha", sha).addValue("u", user), kh, new String[] {"EVIDENCE_ID"});
        return kh.getKey().longValue();
    }

    public List<Map<String, Object>> evidence(String ownerKind, String ownerId) {
        return jdbc.queryForList("SELECT * FROM TB_TEST_EVIDENCE WHERE OWNER_KIND = :k AND OWNER_ID = :id ORDER BY EVIDENCE_ID",
                Map.of("k", ownerKind, "id", ownerId)).stream().map(ExecStore::normalize).toList();
    }

    public Map<String, Object> findEvidence(long id) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_TEST_EVIDENCE WHERE EVIDENCE_ID = :id", Map.of("id", id));
        return r.isEmpty() ? null : normalize(r.get(0));
    }

    // ------------------------------------------------------------------ helpers

    /** Column names as camelCase keys, CLOBs as strings, numbers as long. */
    public static Map<String, Object> normalize(Map<String, Object> row) {
        Map<String, Object> m = new LinkedHashMap<>();
        row.forEach((k, v) -> m.put(camel(k), value(v)));
        return m;
    }

    static Object value(Object v) {
        if (v instanceof Clob c) {
            try {
                return c.getSubString(1, (int) c.length());
            } catch (SQLException e) {
                return null;
            }
        }
        if (v instanceof java.math.BigDecimal b) {
            return b.scale() <= 0 ? (Object) b.longValue() : b.doubleValue();
        }
        if (v instanceof java.sql.Timestamp t) {
            return t.toLocalDateTime().toString();
        }
        if (v instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        return v;
    }

    static String camel(String col) {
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

    static String json(Object o) {
        return o == null ? null : o instanceof String s ? s : JsonUtil.toJson(o);
    }

    static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    static String cut(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }

    static long n(Object o) {
        return o instanceof Number x ? x.longValue() : 0;
    }
}
