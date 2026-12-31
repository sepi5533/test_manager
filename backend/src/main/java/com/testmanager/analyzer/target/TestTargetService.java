package com.testmanager.analyzer.target;

import java.sql.Types;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.link.EndpointUsage;
import com.testmanager.analyzer.run.RunFinishedEvent;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;
import com.testmanager.analyzer.system.rule.RuleCatalog;
import com.testmanager.analyzer.system.rule.SettingsTree;
import com.testmanager.analyzer.workbench.TargetSqlService;

/**
 * Test targets without a screen of a system (TB_TEST_TARGET, 테스트기능고도화설계서 4장): built when a backend RUN completes, and
 * again when a frontend RUN has judged its endpoints or a person asks. What a person decided about a target
 * (TB_TEST_TARGET_DECISION) is kept by the target key, so it holds for the next RUN.
 */
@Service
public class TestTargetService {

    private static final Logger log = LoggerFactory.getLogger(TestTargetService.class);
    private static final Set<String> NO_SCREEN_SYSTEMS = Set.of("API", "BATCH", "EAI", "FEP", "INTERFACE");
    private static final int REGISTRY_MAX_ROWS = 2000;

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final EffectiveSettingsResolver resolver;
    private final TargetSqlService targetSql;

    public TestTargetService(DataSource dataSource, org.springframework.transaction.PlatformTransactionManager txManager,
                             EffectiveSettingsResolver resolver, TargetSqlService targetSql) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(txManager);
        this.resolver = resolver;
        this.targetSql = targetSql;
    }

    // ------------------------------------------------------------ build

    @EventListener
    @Order(110)
    public void onRunFinished(RunFinishedEvent e) {
        jdbc.queryForList("SELECT STATUS, SOURCE_KIND, LINKED_RUN_ID FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", p("r", e.runId())).stream()
                .filter(r -> "COMPLETED".equals(r.get("STATUS"))).findFirst().ifPresent(r -> {
                    Long be = "FRONTEND".equals(r.get("SOURCE_KIND")) ? SysValues.num(r, "LINKED_RUN_ID") : Long.valueOf(e.runId());
                    if (be == null) {
                        return;
                    }
                    try {
                        build(be, "system");
                    } catch (RuntimeException ex) {
                        log.warn("test targets of run {} not built: {}", be, ex.toString());
                    }
                });
    }

    /** Builds the target list of a completed backend RUN again with the rules as they are now. */
    public Map<String, Object> rebuild(String code, Long runId, String user) {
        String u = SysValues.requireUser(user);
        long run = run(code, runId);
        build(run, u);
        return buildView(run);
    }

    private void build(long runId, String user) {
        Map<String, Object> run = jdbc.queryForList("SELECT r.PROJECT_CODE, r.SOURCE_ID, r.SOURCE_KIND, s.SYSTEM_TYPE FROM TB_ANALYSIS_RUN r "
                + "JOIN TB_SYS_SYSTEM s ON s.SYSTEM_CODE = r.PROJECT_CODE WHERE r.RUN_ID = :r", p("r", runId)).stream().findFirst().orElse(null);
        if (run == null || "FRONTEND".equals(run.get("SOURCE_KIND"))) {
            return;
        }
        String code = (String) run.get("PROJECT_CODE");
        AnalyzerProperties.Target rules = resolver.resolve(code, SysValues.num(run, "SOURCE_ID"), null).settings().getTarget();
        List<String> notes = new ArrayList<>();

        List<TargetClassifier.Method> methods = methods(runId);
        List<TargetClassifier.Call> calls = jdbc.query("SELECT CALLER_METHOD_ID, CALLEE_METHOD_ID, CALL_KIND FROM TB_METHOD_CALL WHERE RUN_ID = :r "
                + "AND (CALLEE_METHOD_ID IS NOT NULL OR CALL_KIND IN ('HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF'))", p("r", runId),
                (rs, i) -> new TargetClassifier.Call(rs.getLong(1), rs.getObject(2) == null ? null : rs.getLong(2), rs.getString(3)));
        boolean noScreens = NO_SCREEN_SYSTEMS.contains(String.valueOf(run.get("SYSTEM_TYPE")));
        Long fe = jdbc.queryForObject("SELECT MAX(FE_RUN_ID) FROM TB_FE_ENDPOINT_LINK WHERE BE_RUN_ID = :r", p("r", runId), Long.class);
        Map<Long, TargetClassifier.Link> links = fe == null ? null : links(fe, runId);
        if (fe == null && !noScreens) {
            notes.add("이 백엔드 분석에 연결된 화면 분석이 없어 화면 미연결 API를 판정하지 못했습니다. 화면 분석을 실행하면 자동으로 채워집니다.");
        }
        Map<String, String> execNames = execNames(runId, rules.getBatchNameMethod());
        List<TargetClassifier.Registered> registry = registry(code, rules.getBatchRegistrySql(), notes);

        List<TargetClassifier.Target> targets = TargetClassifier.classify(new TargetClassifier.Input(methods, calls, links, noScreens,
                Math.max(1, rules.getCommonMinCallers()), execNames, registry, rules.getExternalApiPaths()));

        Map<Long, List<Long>> callees = new HashMap<>();
        calls.stream().filter(c -> c.calleeId() != null).forEach(c -> callees.computeIfAbsent(c.callerId(), k -> new ArrayList<>()).add(c.calleeId()));
        Map<Long, Set<String>> reads = tables(runId, "READ");
        Map<Long, Set<String>> writes = tables(runId, "WRITE");
        Map<Long, Long> flows = new HashMap<>();
        jdbc.query("SELECT ENTRY_METHOD_ID, FLOW_ID FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :r", p("r", runId), rs -> {
            flows.put(rs.getLong(1), rs.getLong(2));
        });
        List<Map<String, Object>> modules = jdbc.queryForList("SELECT MODULE_CODE, URL_PREFIX, PACKAGE_PREFIX FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c "
                + "ORDER BY SORT_NO, MODULE_CODE", p("c", code));

        List<MapSqlParameterSource> rows = new ArrayList<>();
        for (TargetClassifier.Target t : targets) {
            TargetClassifier.Method m = t.method();
            rows.add(p("r", runId).addValue("c", code).addValue("key", Texts.cutBytes(t.key(), 4000)).addValue("hash", HashUtil.sha256Hex(t.key()))
                    .addValue("m", m == null ? null : m.id(), Types.NUMERIC).addValue("f", m == null ? null : flows.get(m.id()), Types.NUMERIC)
                    .addValue("type", t.type()).addValue("sub", t.subKind()).addValue("traits", t.traits().isEmpty() ? null : String.join(",", t.traits()))
                    .addValue("name", Texts.cut(t.name(), 500)).addValue("mod", m == null ? null : module(m, modules))
                    .addValue("cond", m == null ? null : m.runCondition()).addValue("n", t.callers())
                    .addValue("rd", json(m, callees, reads)).addValue("wr", json(m, callees, writes))
                    .addValue("ls", t.link() == null ? null : t.link().status()).addValue("uh", t.link() == null ? null : t.link().unusedHint())
                    .addValue("cause", unlinked(t) ? EndpointUsage.cause(t.link().usageNote(), t.link().unusedHint()) : null, Types.VARCHAR)
                    .addValue("cnote", unlinked(t) ? t.link().usageNote() : null, Types.VARCHAR)
                    .addValue("ex", Texts.cut(t.execName(), 300)).addValue("rid", t.registered() == null ? null : Texts.cut(t.registered().id(), 100))
                    .addValue("rn", t.registered() == null ? null : Texts.cut(t.registered().name(), 500))
                    .addValue("ry", t.registered() == null ? null : t.registered().useYn()).addValue("rs", t.registryState()));
        }
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM TB_TEST_TARGET_BUILD WHERE RUN_ID = :r", p("r", runId)); // targets cascade
            jdbc.update("INSERT INTO TB_TEST_TARGET_BUILD (RUN_ID, SYSTEM_CODE, FE_RUN_ID, MIN_CALLERS, NOTES_JSON, BUILT_BY) VALUES (:r, :c, :fe, :n, :notes, :u)",
                    p("r", runId).addValue("c", code).addValue("fe", fe, Types.NUMERIC).addValue("n", Math.max(1, rules.getCommonMinCallers()))
                            .addValue("notes", JsonUtil.toJson(notes)).addValue("u", Texts.cut(user, 100)));
            if (!rows.isEmpty()) {
                jdbc.batchUpdate("""
                        INSERT INTO TB_TEST_TARGET (RUN_ID, SYSTEM_CODE, TARGET_KEY, TARGET_KEY_HASH, METHOD_ID, FLOW_ID, TARGET_TYPE, SUB_KIND, TRAITS,
                               TARGET_NAME, MODULE_CODE, RUN_CONDITION, CALLER_COUNT, READ_TABLES, WRITE_TABLES, LINK_STATUS, UNUSED_HINT, LINK_CAUSE, LINK_NOTE, EXEC_NAME,
                               REGISTRY_ID, REGISTRY_NAME, REGISTRY_USE_YN, REGISTRY_STATE)
                        VALUES (:r, :c, :key, :hash, :m, :f, :type, :sub, :traits, :name, :mod, :cond, :n, :rd, :wr, :ls, :uh, :cause, :cnote, :ex, :rid, :rn, :ry, :rs)""",
                        rows.toArray(MapSqlParameterSource[]::new));
            }
        });
        log.info("run {} test targets: {}", runId, rows.size());
    }

    private List<TargetClassifier.Method> methods(long runId) {
        return jdbc.query("SELECT METHOD_ID, METHOD_KEY, CLASS_FQN, METHOD_NAME, CLASS_KIND, ABSTRACT_YN, ENTRY_TYPE, HTTP_METHOD, URL_PATH, RUN_CONDITION "
                + "FROM TB_SRC_METHOD WHERE RUN_ID = :r ORDER BY CLASS_FQN, METHOD_NAME, METHOD_ID", p("r", runId),
                (rs, i) -> new TargetClassifier.Method(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                        "Y".equals(rs.getString(6)), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10)));
    }

    private Map<Long, TargetClassifier.Link> links(long fe, long be) {
        Map<Long, TargetClassifier.Link> out = new HashMap<>();
        jdbc.query("SELECT METHOD_ID, LINK_STATUS, UNUSED_HINT, USAGE_NOTE FROM TB_FE_ENDPOINT_LINK WHERE FE_RUN_ID = :fe AND BE_RUN_ID = :be",
                p("fe", fe).addValue("be", be), rs -> {
                    out.put(rs.getLong(1), new TargetClassifier.Link(rs.getString(2), rs.getString(3), rs.getString(4)));
                });
        return out;
    }

    /** Job class → name its batchNameMethod returns. */
    private Map<String, String> execNames(long runId, String method) {
        Map<String, String> out = new HashMap<>();
        if (method == null || method.isBlank()) {
            return out;
        }
        jdbc.query("SELECT CLASS_FQN, CODE_SNIPPET FROM TB_SRC_METHOD WHERE RUN_ID = :r AND METHOD_NAME = :m AND PARAM_COUNT = 0 AND ABSTRACT_YN = 'N'",
                p("r", runId).addValue("m", method.strip()), rs -> {
                    String v = TargetClassifier.returnedText(rs.getString(2));
                    if (v != null) {
                        out.put(rs.getString(1), v);
                    }
                });
        return out;
    }

    /** Registered jobs from the business DB (read only); null, with a note, when they cannot be read. */
    @SuppressWarnings("unchecked")
    private List<TargetClassifier.Registered> registry(String code, String sql, List<String> notes) {
        if (sql == null || sql.isBlank()) {
            return null;
        }
        try {
            Map<String, Object> r = targetSql.executeCapped(sql, Map.of(), REGISTRY_MAX_ROWS, "test-target", targetSql.target(code, null));
            List<TargetClassifier.Registered> out = new ArrayList<>();
            for (List<Object> row : (List<List<Object>>) r.get("rows")) {
                if (row.size() < 3) {
                    throw new IllegalArgumentException("열이 3개(ID, 이름, 실행 이름) 이상이어야 합니다");
                }
                if (row.get(0) != null) {
                    String use = row.size() > 3 && row.get(3) != null ? String.valueOf(row.get(3)).strip().toUpperCase(Locale.ROOT) : null;
                    out.add(new TargetClassifier.Registered(String.valueOf(row.get(0)), text(row.get(1)), text(row.get(2)),
                            "Y".equals(use) || "N".equals(use) ? use : null));
                }
            }
            return out;
        } catch (RuntimeException e) {
            notes.add("배치 등록 목록을 읽지 못해 소스와 대조하지 않았습니다: " + Texts.cut(e.getMessage(), 300));
            return null;
        }
    }

    private Map<Long, Set<String>> tables(long runId, String access) {
        Map<Long, Set<String>> out = new HashMap<>();
        jdbc.query("SELECT DISTINCT x.METHOD_ID, u.TABLE_NAME FROM TB_METHOD_SQL_MAP x JOIN TB_SQL_TABLE_USE u ON u.RUN_ID = x.RUN_ID "
                + "AND u.SQL_STMT_ID = x.SQL_STMT_ID WHERE x.RUN_ID = :r AND u.ACCESS_TYPE = :a", p("r", runId).addValue("a", access), rs -> {
                    out.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getString(2));
                });
        return out;
    }


    // ------------------------------------------------------------ reading

    /** LAST_RESULT / LAST_TRIAL: the worst of the latest result of each test case. */
    private static final String ROWS = """
            SELECT t.TARGET_ID, t.RUN_ID, t.TARGET_KEY, t.METHOD_ID, t.FLOW_ID, t.TARGET_TYPE, t.SUB_KIND, t.TRAITS, t.TARGET_NAME, t.MODULE_CODE,
                   md.MODULE_NAME, t.RUN_CONDITION, t.CALLER_COUNT, t.READ_TABLES, t.WRITE_TABLES, t.LINK_STATUS, t.UNUSED_HINT, t.LINK_CAUSE, t.LINK_NOTE, t.EXEC_NAME,
                   t.REGISTRY_ID, t.REGISTRY_NAME, t.REGISTRY_USE_YN, t.REGISTRY_STATE,
                   d.TARGET_TYPE AS DEC_TYPE, d.EXCLUDED_YN, d.REASON, d.DECIDED_BY, d.DECIDED_AT,
                   m.CLASS_FQN, m.METHOD_NAME, m.FILE_PATH, m.BEGIN_LINE, m.ENTRY_DETAIL, m.HTTP_METHOD, m.URL_PATH, r.FINAL_RISK,
                   (SELECT COUNT(*) FROM TEST_SCENARIO_MASTER s JOIN TEST_CASE_SPEC c ON c.SCENARIO_ID = s.SCENARIO_ID AND c.STATUS <> 'RETIRED'
                     WHERE s.PROJECT_CODE = t.SYSTEM_CODE AND s.FLOW_KEY_HASH = t.TARGET_KEY_HASH) AS TC_COUNT,
                   w.LAST_RESULT,
                   w.LAST_TRIAL
              FROM TB_TEST_TARGET t
              LEFT JOIN TB_TEST_TARGET_DECISION d ON d.SYSTEM_CODE = t.SYSTEM_CODE AND d.TARGET_KEY_HASH = t.TARGET_KEY_HASH
              LEFT JOIN TB_SYS_MODULE md ON md.SYSTEM_CODE = t.SYSTEM_CODE AND md.MODULE_CODE = t.MODULE_CODE
              LEFT JOIN TB_SRC_METHOD m ON m.METHOD_ID = t.METHOD_ID
              LEFT JOIN TB_FLOW_RISK r ON r.FLOW_ID = t.FLOW_ID
              LEFT JOIN (SELECT PROJECT_CODE, FLOW_KEY_HASH,
                                MIN(CASE WHEN RESULT_KIND = 'OFFICIAL' THEN EXEC_STATUS END) KEEP (DENSE_RANK FIRST ORDER BY CASE WHEN RESULT_KIND = 'OFFICIAL' THEN 0 ELSE 1 END, RNK) AS LAST_RESULT,
                                MIN(CASE WHEN RESULT_KIND = 'TRIAL' THEN EXEC_STATUS END) KEEP (DENSE_RANK FIRST ORDER BY CASE WHEN RESULT_KIND = 'TRIAL' THEN 0 ELSE 1 END, RNK) AS LAST_TRIAL
                           FROM (SELECT s.PROJECT_CODE, s.FLOW_KEY_HASH, x.RESULT_KIND, x.EXEC_STATUS,
                                        CASE x.EXEC_STATUS WHEN 'FAIL' THEN 1 WHEN 'BLOCK' THEN 2 WHEN 'WAITING' THEN 3 WHEN 'PASS' THEN 5 ELSE 4 END AS RNK,
                                        ROW_NUMBER() OVER (PARTITION BY x.TC_ID, x.RESULT_KIND ORDER BY x.EXEC_DATE DESC, x.RESULT_ID DESC) AS RN
                                   FROM TEST_SCENARIO_MASTER s JOIN TEST_CASE_SPEC c ON c.SCENARIO_ID = s.SCENARIO_ID AND c.STATUS <> 'RETIRED'
                                   JOIN TEST_EXEC_RESULT x ON x.TC_ID = c.TC_ID AND x.PROJECT_CODE = s.PROJECT_CODE AND x.VALID_YN = 'Y')
                          WHERE RN = 1 GROUP BY PROJECT_CODE, FLOW_KEY_HASH) w ON w.PROJECT_CODE = t.SYSTEM_CODE AND w.FLOW_KEY_HASH = t.TARGET_KEY_HASH
            """;

    /** Values of the state filter. */
    static final List<String> STATES = List.of("ACTIVE", "EXCLUDED", "NOT_RUNNABLE", "CONDITIONAL", "SOURCE_ONLY", "REGISTRY_ONLY", "UNUSED_GUESS", "WRITES",
            "NO_TC", "FAILED", "READ_ONLY");

    /** Why an API is not linked to a screen; CUSTOMER (its run condition does not hold here) comes before what the sources say. */
    static final List<String> CAUSES = List.of("CUSTOMER", "URL_TEXT", "AMBIGUOUS", "PARTIAL", "UNUSED", "UNKNOWN");

    /**
     * Targets of a backend RUN (the latest completed one by default) with counts per type. The counts cover every target of
     * the RUN; the rows are those the filters leave.
     */
    public Map<String, Object> list(String code, Long runId, String type, String state, String cause, String module, String q, int page, int size) {
        SysValues.requireCode(code);
        if (type != null && !type.isBlank() && !TargetClassifier.TYPES.contains(type)) {
            throw SysValues.bad("type은 다음 중 하나여야 합니다: " + String.join(", ", TargetClassifier.TYPES));
        }
        if (state != null && !state.isBlank() && !STATES.contains(state)) {
            throw SysValues.bad("state는 다음 중 하나여야 합니다: " + String.join(", ", STATES));
        }
        if (cause != null && !cause.isBlank() && !CAUSES.contains(cause)) {
            throw SysValues.bad("cause는 다음 중 하나여야 합니다: " + String.join(", ", CAUSES));
        }
        long run = run(code, runId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", run);
        out.put("runs", jdbc.queryForList("SELECT RUN_ID FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c AND STATUS = 'COMPLETED' AND SOURCE_KIND <> 'FRONTEND' "
                + "ORDER BY RUN_ID DESC", p("c", code), Long.class));
        Map<String, Object> build = buildView(run);
        out.put("build", build);
        if (build == null) {
            out.put("summary", List.of());
            out.put("total", 0);
            out.put("items", List.of());
            return out;
        }
        List<String> profiles = resolver.resolve(code, null, null).settings().getTarget().getActiveProfiles();
        out.put("activeProfiles", profiles);
        List<Map<String, Object>> all = jdbc.queryForList(ROWS + " WHERE t.RUN_ID = :r", p("r", run)).stream().map(r -> view(r, profiles)).toList();
        out.put("summary", summary(all));
        out.put("causes", causes(all));
        String needle = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = all.stream()
                .filter(t -> type == null || type.isBlank() || type.equals(t.get("type")))
                .filter(t -> state == null || state.isBlank() || inState(t, state))
                .filter(t -> cause == null || cause.isBlank() || cause.equals(t.get("cause")))
                .filter(t -> module == null || module.isBlank() || module.equals(t.get("moduleCode")))
                .filter(t -> needle.isEmpty() || contains(t, needle))
                .sorted(java.util.Comparator.<Map<String, Object>>comparingInt(t -> TargetClassifier.TYPES.indexOf(t.get("type")))
                        .thenComparing(t -> -((Number) t.get("callerCount")).intValue()).thenComparing(t -> String.valueOf(t.get("name"))))
                .toList();
        out.put("total", rows.size());
        int s = Math.max(1, Math.min(size, 200));
        int from = Math.min(Math.max(0, page) * s, rows.size());
        out.put("items", rows.subList(from, Math.min(from + s, rows.size())));
        out.put("modules", jdbc.queryForList("SELECT DISTINCT t.MODULE_CODE AS \"code\", md.MODULE_NAME AS \"name\" FROM TB_TEST_TARGET t JOIN TB_SYS_MODULE md "
                + "ON md.SYSTEM_CODE = t.SYSTEM_CODE AND md.MODULE_CODE = t.MODULE_CODE WHERE t.RUN_ID = :r ORDER BY 2", p("r", run)));
        return out;
    }

    /** One target with what calls it, where it leaves the system and its source. */
    public Map<String, Object> detail(String code, long targetId) {
        Map<String, Object> row = row(code, targetId);
        Map<String, Object> out = new LinkedHashMap<>(view(row, resolver.resolve(code, null, null).settings().getTarget().getActiveProfiles()));
        Long method = SysValues.num(row, "METHOD_ID");
        if (method != null) {
            MapSqlParameterSource m = p("m", method);
            out.put("callers", jdbc.queryForList("SELECT a.CLASS_FQN AS \"classFqn\", a.METHOD_NAME AS \"method\", a.FILE_PATH AS \"filePath\", MIN(c.LINE_NO) AS \"line\" "
                    + "FROM TB_METHOD_CALL c JOIN TB_SRC_METHOD a ON a.METHOD_ID = c.CALLER_METHOD_ID WHERE c.CALLEE_METHOD_ID = :m "
                    + "GROUP BY a.CLASS_FQN, a.METHOD_NAME, a.FILE_PATH ORDER BY 1, 2 FETCH FIRST 200 ROWS ONLY", m));
            out.put("externalCalls", jdbc.queryForList("SELECT CALL_KIND AS \"kind\", SCOPE_TYPE AS \"type\", CALLEE_NAME AS \"method\", LINE_NO AS \"line\" FROM TB_METHOD_CALL "
                    + "WHERE CALLER_METHOD_ID = :m AND CALL_KIND IN ('HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF') ORDER BY CALL_SEQ", m));
            Map<String, Object> src = jdbc.query("SELECT SIGNATURE, CODE_SNIPPET, JAVADOC FROM TB_SRC_METHOD WHERE METHOD_ID = :m", m, rs -> {
                Map<String, Object> x = new LinkedHashMap<>();
                if (rs.next()) {
                    x.put("signature", rs.getString(1));
                    x.put("code", rs.getString(2));
                    x.put("doc", rs.getString(3));
                }
                return x;
            });
            out.put("source", src);
        }
        return out;
    }

    // ------------------------------------------------------------ decisions

    /** What a person decides: body {type?, excluded?, reason?}. A type equal to the rule's one is not kept as a change. */
    @Transactional
    public Map<String, Object> decide(String code, long targetId, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> row = row(code, targetId);
        String type = SysValues.text(body, "type", 10, "유형");
        if (type != null && !TargetClassifier.TYPES.contains(type)) {
            throw SysValues.bad("유형은 다음 중 하나여야 합니다: " + String.join(", ", TargetClassifier.TYPES));
        }
        if (Objects.equals(type, row.get("TARGET_TYPE"))) {
            type = null;
        }
        boolean excluded = Boolean.TRUE.equals(body.get("excluded"));
        String reason = SysValues.text(body, "reason", 1000, "사유");
        if (excluded && reason == null) {
            throw SysValues.bad("테스트에서 제외하려면 사유가 필요합니다");
        }
        String key = (String) row.get("TARGET_KEY");
        MapSqlParameterSource p = p("c", code).addValue("h", HashUtil.sha256Hex(key)).addValue("k", key).addValue("t", type)
                .addValue("x", excluded ? "Y" : "N").addValue("rs", reason).addValue("u", Texts.cut(u, 100));
        if (type == null && !excluded) {
            jdbc.update("DELETE FROM TB_TEST_TARGET_DECISION WHERE SYSTEM_CODE = :c AND TARGET_KEY_HASH = :h", p);
        } else if (jdbc.update("UPDATE TB_TEST_TARGET_DECISION SET TARGET_TYPE = :t, EXCLUDED_YN = :x, REASON = :rs, DECIDED_BY = :u, DECIDED_AT = SYSTIMESTAMP "
                + "WHERE SYSTEM_CODE = :c AND TARGET_KEY_HASH = :h", p) == 0) {
            jdbc.update("INSERT INTO TB_TEST_TARGET_DECISION (SYSTEM_CODE, TARGET_KEY_HASH, TARGET_KEY, TARGET_TYPE, EXCLUDED_YN, REASON, DECIDED_BY) "
                    + "VALUES (:c, :h, :k, :t, :x, :rs, :u)", p);
        }
        return detail(code, targetId);
    }

    // ------------------------------------------------------------ rule preview

    /** How much a rule value would match in the facts of the RUN, before it is saved: {key, value} → counts and examples. Nothing is stored. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> previewRule(String code, Long runId, Map<String, Object> body) {
        long run = run(code, runId);
        String key = String.valueOf(body.get("key"));
        RuleCatalog.Rule rule = RuleCatalog.editable(key);
        String problem = RuleCatalog.check(rule, SettingsTree.node(body.get("value")));
        if (problem != null) {
            throw SysValues.bad(rule.label() + ": " + problem);
        }
        Object value = body.get("value");
        List<Map<String, Object>> rows = new ArrayList<>();
        switch (key) {
            case "entry.interfaces" -> ((Map<String, String>) value).forEach((k, v) -> {
                String type = k.substring(0, k.indexOf('#'));
                rows.add(matched(k + " → " + v, jdbc.queryForList("SELECT DISTINCT m.CLASS_FQN || '.' || m.METHOD_NAME FROM TB_TYPE_REL r JOIN TB_SRC_METHOD m "
                        + "ON m.RUN_ID = r.RUN_ID AND m.CLASS_FQN = r.TYPE_FQN AND m.METHOD_NAME = :m AND m.ABSTRACT_YN = 'N' "
                        + "WHERE r.RUN_ID = :r AND (r.SUPER_FQN = :t OR r.SUPER_FQN LIKE '%.' || :t) ORDER BY 1",
                        p("r", run).addValue("t", type).addValue("m", k.substring(k.indexOf('#') + 1)), String.class)));
            });
            case "external.calls" -> ((Map<String, String>) value).forEach((k, v) -> {
                int hash = k.indexOf('#');
                rows.add(matched(k + " → " + v, jdbc.queryForList("SELECT m.CLASS_FQN || '.' || m.METHOD_NAME || ' (' || c.LINE_NO || '행)' FROM TB_METHOD_CALL c "
                        + "JOIN TB_SRC_METHOD m ON m.METHOD_ID = c.CALLER_METHOD_ID WHERE c.RUN_ID = :r AND (c.SCOPE_TYPE = :t OR c.SCOPE_TYPE LIKE '%.' || :t) "
                        + "AND (:m IS NULL OR c.CALLEE_NAME = :m) ORDER BY 1",
                        p("r", run).addValue("t", hash < 0 ? k : k.substring(0, hash)).addValue("m", hash < 0 ? null : k.substring(hash + 1), Types.VARCHAR), String.class)));
            });
            case "entry.annotation-types" -> ((Map<String, String>) value).forEach((k, v) -> rows.add(matched("@" + k + " → " + v,
                    jdbc.queryForList("SELECT CLASS_FQN || '.' || METHOD_NAME FROM TB_SRC_METHOD WHERE RUN_ID = :r AND ANNOTATIONS_JSON IS NOT NULL "
                            + "AND JSON_SERIALIZE(ANNOTATIONS_JSON RETURNING CLOB) LIKE '%\"name\":\"' || :n || '\"%' ORDER BY 1",
                            p("r", run).addValue("n", Texts.simpleName(k)), String.class))));
            case "target.common-min-callers" -> rows.add(matched(value + "개 이상 클래스가 호출", TargetClassifier.classify(new TargetClassifier.Input(
                    methods(run), jdbc.query("SELECT CALLER_METHOD_ID, CALLEE_METHOD_ID, CALL_KIND FROM TB_METHOD_CALL WHERE RUN_ID = :r AND CALLEE_METHOD_ID IS NOT NULL",
                            p("r", run), (rs, i) -> new TargetClassifier.Call(rs.getLong(1), rs.getLong(2), rs.getString(3))),
                    null, false, Math.max(1, ((Number) value).intValue()), Map.of(), null)).stream().filter(t -> "METHOD".equals(t.subKind()))
                    .sorted((a, b) -> b.callers() - a.callers()).map(t -> t.name() + " (" + t.callers() + ")").toList()));
            default -> throw SysValues.bad("미리 볼 수 없는 규칙입니다: " + key);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", run);
        out.put("key", key);
        out.put("matches", rows);
        return out;
    }

    private static Map<String, Object> matched(String label, List<String> found) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("count", found.size());
        m.put("examples", found.subList(0, Math.min(10, found.size())));
        return m;
    }

    // ------------------------------------------------------------ helpers

    private long run(String code, Long runId) {
        SysValues.requireCode(code);
        return jdbc.queryForList("SELECT RUN_ID FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c AND STATUS = 'COMPLETED' AND SOURCE_KIND <> 'FRONTEND' "
                + "AND (:r IS NULL OR RUN_ID = :r) ORDER BY RUN_ID DESC FETCH FIRST 1 ROWS ONLY", p("c", code).addValue("r", runId, Types.NUMERIC), Long.class)
                .stream().findFirst().orElseThrow(() -> SysValues.notFound(runId == null ? "완료된 백엔드 분석이 없습니다: " + code
                        : "시스템 " + code + "의 완료된 백엔드 RUN이 아닙니다: " + runId));
    }

    private Map<String, Object> row(String code, long targetId) {
        SysValues.requireCode(code);
        return jdbc.queryForList(ROWS + " WHERE t.TARGET_ID = :id AND t.SYSTEM_CODE = :c", p("id", targetId).addValue("c", code)).stream().findFirst()
                .orElseThrow(() -> SysValues.notFound("테스트 대상이 없습니다: " + targetId));
    }

    private Map<String, Object> buildView(long run) {
        return jdbc.queryForList("SELECT FE_RUN_ID, MIN_CALLERS, NOTES_JSON, BUILT_BY, BUILT_AT FROM TB_TEST_TARGET_BUILD WHERE RUN_ID = :r", p("r", run)).stream()
                .findFirst().map(b -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("runId", run);
                    m.put("feRunId", b.get("FE_RUN_ID"));
                    m.put("minCallers", b.get("MIN_CALLERS"));
                    m.put("notes", b.get("NOTES_JSON") == null ? List.of() : JsonUtil.toList((String) b.get("NOTES_JSON")));
                    m.put("builtBy", b.get("BUILT_BY"));
                    m.put("builtAt", String.valueOf(b.get("BUILT_AT")));
                    return m;
                }).orElse(null);
    }

    private static Map<String, Object> view(Map<String, Object> r, Collection<String> profiles) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("targetId", r.get("TARGET_ID"));
        m.put("key", r.get("TARGET_KEY"));
        m.put("type", r.get("DEC_TYPE") != null ? r.get("DEC_TYPE") : r.get("TARGET_TYPE"));
        m.put("ruleType", r.get("TARGET_TYPE"));
        m.put("subKind", r.get("SUB_KIND"));
        m.put("traits", r.get("TRAITS") == null ? List.of() : List.of(((String) r.get("TRAITS")).split(",")));
        m.put("name", r.get("TARGET_NAME"));
        m.put("moduleCode", r.get("MODULE_CODE"));
        m.put("moduleName", r.get("MODULE_NAME"));
        m.put("classFqn", r.get("CLASS_FQN"));
        m.put("methodName", r.get("METHOD_NAME"));
        m.put("filePath", r.get("FILE_PATH"));
        m.put("line", r.get("BEGIN_LINE"));
        m.put("entryDetail", r.get("ENTRY_DETAIL"));
        m.put("flowId", r.get("FLOW_ID"));
        m.put("runCondition", r.get("RUN_CONDITION"));
        m.put("runnable", "REGISTRY_ONLY".equals(r.get("REGISTRY_STATE")) ? Boolean.FALSE
                : TargetClassifier.runnable((String) r.get("RUN_CONDITION"), profiles));
        m.put("cause", !"API".equals(m.get("type")) || !"REST".equals(r.get("SUB_KIND")) ? null
                : Boolean.FALSE.equals(m.get("runnable")) ? "CUSTOMER" : r.get("LINK_CAUSE"));
        m.put("causeNote", r.get("LINK_NOTE"));
        m.put("httpMethod", r.get("HTTP_METHOD"));
        m.put("urlPath", r.get("URL_PATH"));
        m.put("methodId", r.get("METHOD_ID"));
        m.put("runId", r.get("RUN_ID"));
        m.put("callerCount", r.get("CALLER_COUNT"));
        m.put("readTables", names(r.get("READ_TABLES")));
        m.put("writeTables", names(r.get("WRITE_TABLES")));
        m.put("readOnly", "GET".equals(r.get("HTTP_METHOD")) && ((List<?>) m.get("writeTables")).isEmpty());
        m.put("linkStatus", r.get("LINK_STATUS"));
        m.put("unusedHint", r.get("UNUSED_HINT"));
        m.put("execName", r.get("EXEC_NAME"));
        m.put("registryId", r.get("REGISTRY_ID"));
        m.put("registryName", r.get("REGISTRY_NAME"));
        m.put("registryUseYn", r.get("REGISTRY_USE_YN"));
        m.put("registryState", r.get("REGISTRY_STATE"));
        m.put("risk", r.get("FINAL_RISK"));
        m.put("tcCount", r.get("TC_COUNT"));
        m.put("lastResult", r.get("LAST_RESULT"));
        m.put("lastTrial", r.get("LAST_TRIAL"));
        m.put("excluded", "Y".equals(r.get("EXCLUDED_YN")));
        m.put("reason", r.get("REASON"));
        m.put("decidedBy", r.get("DECIDED_BY"));
        m.put("decidedAt", r.get("DECIDED_AT") == null ? null : String.valueOf(r.get("DECIDED_AT")));
        return m;
    }

    private static List<?> names(Object json) {
        try {
            String s = json instanceof java.sql.Clob c ? c.getSubString(1, (int) c.length()) : (String) json;
            return s == null ? List.of() : JsonUtil.toList(s);
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Map<String, Object>> summary(List<Map<String, Object>> all) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (String type : TargetClassifier.TYPES) {
            List<Map<String, Object>> of = all.stream().filter(t -> type.equals(t.get("type"))).toList();
            List<Map<String, Object>> in = of.stream().filter(t -> inState(t, "ACTIVE")).toList();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", type);
            m.put("total", of.size());
            m.put("excluded", of.size() - in.size());
            m.put("withTc", in.stream().filter(t -> !inState(t, "NO_TC")).count());
            m.put("executed", in.stream().filter(t -> t.get("lastResult") != null || t.get("lastTrial") != null).count());
            m.put("failed", in.stream().filter(t -> inState(t, "FAILED")).count());
            out.add(m);
        }
        return out;
    }

    /** Unlinked APIs per cause: {cause, total, readOnly, withTc, excluded}. */
    private static List<Map<String, Object>> causes(List<Map<String, Object>> all) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (String cause : CAUSES) {
            List<Map<String, Object>> of = all.stream().filter(t -> cause.equals(t.get("cause"))).toList();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cause", cause);
            m.put("total", of.size());
            m.put("readOnly", of.stream().filter(t -> inState(t, "READ_ONLY")).count());
            m.put("withTc", of.stream().filter(t -> !inState(t, "NO_TC")).count());
            m.put("excluded", of.stream().filter(t -> inState(t, "EXCLUDED")).count());
            out.add(m);
        }
        return out;
    }

    private static boolean unlinked(TargetClassifier.Target t) {
        return TargetClassifier.API.equals(t.type()) && t.link() != null;
    }

    private static boolean inState(Map<String, Object> t, String state) {
        return switch (state) {
            case "ACTIVE" -> !Boolean.TRUE.equals(t.get("excluded"));
            case "EXCLUDED" -> Boolean.TRUE.equals(t.get("excluded"));
            case "NOT_RUNNABLE" -> Boolean.FALSE.equals(t.get("runnable"));
            case "CONDITIONAL" -> t.get("runCondition") != null;
            case "SOURCE_ONLY", "REGISTRY_ONLY" -> state.equals(t.get("registryState"));
            case "UNUSED_GUESS" -> t.get("unusedHint") != null;
            case "WRITES" -> !((List<?>) t.get("writeTables")).isEmpty();
            case "NO_TC" -> t.get("tcCount") == null || ((Number) t.get("tcCount")).intValue() == 0;
            case "READ_ONLY" -> Boolean.TRUE.equals(t.get("readOnly"));
            case "FAILED" -> "FAIL".equals(t.get("lastResult") != null ? t.get("lastResult") : t.get("lastTrial")); // a trial counts until there is an official one
            default -> true;
        };
    }

    private static boolean contains(Map<String, Object> t, String needle) {
        for (String k : List.of("name", "classFqn", "execName", "registryName", "registryId", "moduleName", "readTables", "writeTables")) {
            Object v = t.get(k);
            if (v != null && String.valueOf(v).toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static SqlParameterValue json(TargetClassifier.Method m, Map<Long, List<Long>> callees, Map<Long, Set<String>> tables) {
        return new SqlParameterValue(Types.CLOB, m == null ? "[]" : JsonUtil.toJson(List.copyOf(new TreeSet<>(TargetClassifier.reached(m.id(), callees, tables)))));
    }

    private static String module(TargetClassifier.Method m, List<Map<String, Object>> modules) {
        for (Map<String, Object> x : modules) {
            String pkg = (String) x.get("PACKAGE_PREFIX");
            String url = (String) x.get("URL_PREFIX");
            if (pkg != null && !pkg.isBlank() && m.classFqn().startsWith(pkg.strip()) || url != null && !url.isBlank() && m.url() != null && m.url().startsWith(url.strip())) {
                return (String) x.get("MODULE_CODE");
            }
        }
        return null;
    }

    private static String text(Object o) {
        return o == null ? null : String.valueOf(o).strip();
    }

    private static MapSqlParameterSource p(String k, Object v) {
        return new MapSqlParameterSource(k, v);
    }
}
