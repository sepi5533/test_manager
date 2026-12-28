package com.testmanager.analyzer.impact;

import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.sql.DataSource;

import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.ontology.RulePolicy;
import com.testmanager.analyzer.impact.ImpactPropagator.Call;
import com.testmanager.analyzer.impact.ImpactPropagator.Change;
import com.testmanager.analyzer.impact.ImpactPropagator.Flow;
import com.testmanager.analyzer.impact.ImpactPropagator.Graph;
import com.testmanager.analyzer.impact.ImpactPropagator.Item;
import com.testmanager.analyzer.impact.ImpactPropagator.Method;
import com.testmanager.analyzer.impact.ImpactPropagator.Scenario;
import com.testmanager.analyzer.impact.ImpactPropagator.Sql;
import com.testmanager.analyzer.impact.ImpactPropagator.UserFlow;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.SequenceIdGenerator;

import lombok.extern.slf4j.Slf4j;

/**
 * Impact analysis of a RUN (phase 1 + 2): change detection against the base RUN, then propagation of the changes to the
 * verification list (TB_IMPACT_ITEM). Also stores the tables of every SQL (TB_SQL_TABLE_USE).
 */
@Slf4j
@Service
public class ImpactService {

    private final ChangeDetectionService changes;
    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final AnalysisRunMapper runs;
    private final ScreenImpactService screens;
    private final RulePolicy policy;

    public ImpactService(ChangeDetectionService changes, DataSource dataSource, PlatformTransactionManager tm, AnalysisRunMapper runs,
                         ScreenImpactService screens, RulePolicy policy) {
        this.policy = policy;
        this.screens = screens;
        this.changes = changes;
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(tm);
        this.runs = runs;
    }

    /** Change detection, then propagation. Returns the summary (TB_CHG_RUN with the impact counts). */
    public Map<String, Object> analyze(long runId, Long baseRunId) {
        changes.detect(runId, baseRunId);
        return propagate(runId);
    }

    /** Propagates the RUN's detected changes again (after a re-detection or a change of the rules). */
    public Map<String, Object> propagate(long runId) {
        long started = System.currentTimeMillis();
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        Map<String, Object> head = changes.summary(runId);
        try {
            storeSqlTables(runId);
            if (!"DONE".equals(head.get("status"))) {
                saveImpact(runId, null, "SKIPPED", "변경 감지가 완료되지 않음", List.of(), Map.of(), null, null, List.of(), null);
                return summary(runId);
            }
            Long base = (Long) head.get("baseRunId");
            List<Change> cs = loadChanges(runId);
            List<ScreenImpactPropagator.CallChange> callChanges = screens.callChanges(runId);
            if (cs.isEmpty() && callChanges.isEmpty()) {
                saveImpact(runId, base, "SKIPPED", "소스 변경 없음", List.of(), Map.of(), Map.of("total", 0), null, List.of(), null);
                return summary(runId);
            }
            RulePolicy.Active rules = policy.active();
            Computed c = compute(runId, base, cs, callChanges, rules.settings());
            Map<String, Object> sum = summary(c.items());
            sum.put("risks", c.risks().stream().collect(java.util.stream.Collectors.groupingBy(ScreenImpactPropagator.Risk::type,
                    TreeMap::new, java.util.stream.Collectors.counting())));
            if (c.feRun() != null) {
                sum.put("screenRunId", c.feRun());
            }
            sum.put("policies", rules.policies());
            sum.put("elapsedMillis", System.currentTimeMillis() - started);
            saveImpact(runId, base, "DONE", c.notes().isEmpty() ? null : String.join(" · ", c.notes()), c.items(), c.causes(), sum, c.feRun(), c.risks(), rules);
            log.info("run {} impact: {} changes → {} items, {} risks in {} ms", runId, cs.size(), c.items().size(), c.risks().size(),
                    System.currentTimeMillis() - started);
        } catch (RuntimeException | StackOverflowError e) {
            log.warn("run {} impact propagation failed: {}", runId, e.toString());
            try {
                jdbc.update("UPDATE TB_CHG_RUN SET IMPACT_STATUS = 'FAILED', IMPACT_MESSAGE = :m WHERE RUN_ID = :r",
                        p.addValue("m", Texts.cut(String.valueOf(e.getMessage()), 1000)));
            } catch (RuntimeException ignored) {
                // the RUN result does not depend on it
            }
        }
        return summary(runId);
    }

    /** causes: domain|type|key of an item → all changes that reach it. */
    private record Computed(List<Item> items, Map<String, Set<Long>> causes, List<String> notes, List<ScreenImpactPropagator.Risk> risks, Long feRun) {
    }

    /** The impact of the changes with the given policy values; reads only. */
    private Computed compute(long runId, Long base, List<Change> cs, List<ScreenImpactPropagator.CallChange> callChanges, RulePolicy.Settings set) {
        List<Item> items = new ArrayList<>();
        Map<String, Set<Long>> causes = new HashMap<>();
        List<String> notes = new ArrayList<>();
        if (cs.stream().anyMatch(c -> "BACKEND".equals(c.domain()))) {
            ImpactPropagator.Result r = ImpactPropagator.propagate(graph(runId, base, cs), cs, set.options());
            items.addAll(r.items());
            r.causes().forEach((k, v) -> causes.put("BACKEND|" + k, v));
            notes.addAll(r.notes());
        }
        // phase 3: the screens, buttons and menus of the changes and of the APIs reached; the link risks
        Long feRun = screens.screenRun(runId);
        List<ScreenImpactPropagator.Risk> risks = List.of();
        if (feRun != null) {
            ScreenImpactPropagator.Result sr = ScreenImpactPropagator.propagate(screens.graph(feRun, feRun == runId ? base : null),
                    feRun == runId ? cs : List.of(), feRun == runId ? callChanges : List.of(),
                    cs.stream().filter(c -> "BACKEND".equals(c.domain())).toList(), apis(items, causes), set.sharedScreens());
            items.addAll(sr.items());
            sr.causes().forEach((k, v) -> causes.put("FRONTEND|" + k, v));
            notes.addAll(sr.notes());
            risks = sr.risks();
            if (feRun != runId && !sr.items().isEmpty()) {
                notes.add("화면 영향은 화면 분석 회차 #" + feRun + " 기준");
            }
        }
        return new Computed(items, causes, notes, risks, feRun);
    }

    /** What other policy values would change in the impact of a RUN (docs/ontology 07, 6.5); nothing is stored. */
    public Map<String, Object> compare(long runId, RulePolicy.Settings now, RulePolicy.Settings then) {
        Map<String, Object> head = changes.summary(runId);
        if (!"DONE".equals(head.get("status"))) {
            throw new AnalyzerException(ErrorCode.API_001, "변경 감지가 끝난 RUN이 아닙니다: " + runId);
        }
        Long base = (Long) head.get("baseRunId");
        List<Change> cs = loadChanges(runId);
        List<ScreenImpactPropagator.CallChange> calls = screens.callChanges(runId);
        Computed a = compute(runId, base, cs, calls, now);
        Computed b = compute(runId, base, cs, calls, then);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("changes", cs.size() + calls.size());
        out.put("before", summary(a.items()));
        out.put("after", summary(b.items()));
        out.putAll(difference(a.items(), b.items()));
        out.put("notesBefore", a.notes());
        out.put("notesAfter", b.notes());
        return out;
    }

    /** Items only one side has and those with another level or confidence; the lists hold the first 50. */
    static Map<String, Object> difference(List<Item> before, List<Item> after) {
        Map<String, Item> a = new java.util.LinkedHashMap<>();
        before.forEach(i -> a.put(i.domain() + "|" + i.objType() + "|" + i.key(), i));
        List<String> added = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        for (Item i : after) {
            Item old = a.remove(i.domain() + "|" + i.objType() + "|" + i.key());
            String to = i.level() + "/" + i.conf();
            if (old == null) {
                added.add(i.objType() + " " + i.name() + " " + to);
            } else if (!to.equals(old.level() + "/" + old.conf())) {
                changed.add(i.objType() + " " + i.name() + " " + old.level() + "/" + old.conf() + " → " + to);
            }
        }
        List<String> removed = a.values().stream().map(i -> i.objType() + " " + i.name() + " " + i.level() + "/" + i.conf()).toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("addedCount", added.size());
        out.put("removedCount", removed.size());
        out.put("changedCount", changed.size());
        out.put("added", added.stream().limit(50).toList());
        out.put("removed", removed.stream().limit(50).toList());
        out.put("changed", changed.stream().limit(50).toList());
        return out;
    }

    /** TB_CHG_RUN summary with the impact columns. */
    public Map<String, Object> summary(long runId) {
        Map<String, Object> out = new LinkedHashMap<>(changes.summary(runId));
        if (out.isEmpty()) {
            return out;
        }
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT IMPACT_STATUS, IMPACT_MESSAGE, IMPACT_SUMMARY_JSON FROM TB_CHG_RUN WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId));
        if (!rows.isEmpty()) {
            Map<String, Object> r = rows.get(0);
            out.put("impactStatus", r.get("IMPACT_STATUS"));
            out.put("impactMessage", r.get("IMPACT_MESSAGE"));
            String j = text(r.get("IMPACT_SUMMARY_JSON"));
            out.put("impact", j == null ? null : JsonUtil.toMap(j));
        }
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("items", reviewCounts("TB_IMPACT_ITEM", runId));
        review.put("risks", reviewCounts("TB_IMPACT_RISK", runId));
        out.put("review", review);
        return out;
    }

    private Map<String, Object> reviewCounts(String table, long runId) {
        Map<String, Object> out = new LinkedHashMap<>();
        // table is one of two constants, never input
        jdbc.query("SELECT DOMAIN_, NVL(REVIEW_STATUS, 'OPEN'), COUNT(*) FROM (SELECT " + ("TB_IMPACT_ITEM".equals(table) ? "DOMAIN" : "'FRONTEND'")
                + " AS DOMAIN_, REVIEW_STATUS FROM " + table + " WHERE RUN_ID = :r) GROUP BY DOMAIN_, NVL(REVIEW_STATUS, 'OPEN')",
                new MapSqlParameterSource("r", runId), rs -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> d = (Map<String, Object>) out.computeIfAbsent(rs.getString(1), k -> new LinkedHashMap<>());
                    d.put(rs.getString(2), rs.getLong(3));
                });
        return out;
    }

    /** Review status of verification items (kind ITEM) or link risks (kind RISK): CHECKED, NA or null (open again). */
    public Map<String, Object> review(long runId, String kind, List<Long> ids, String status, String note, String user) {
        String table = switch (String.valueOf(kind)) {
            case "ITEM" -> "TB_IMPACT_ITEM";
            case "RISK" -> "TB_IMPACT_RISK";
            default -> throw new AnalyzerException(ErrorCode.API_001, "kind는 ITEM 또는 RISK");
        };
        String id = "TB_IMPACT_ITEM".equals(table) ? "IMPACT_ID" : "RISK_ID";
        if (status != null && !List.of("CHECKED", "NA").contains(status)) {
            throw new AnalyzerException(ErrorCode.API_001, "검토 상태는 CHECKED, NA 또는 비움");
        }
        if (ids == null || ids.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "검토할 대상이 없음");
        }
        int[] n = {0};
        tx.executeWithoutResult(s -> {
            for (int i = 0; i < ids.size(); i += 1000) {
                MapSqlParameterSource p = new MapSqlParameterSource("r", runId).addValue("ids", ids.subList(i, Math.min(ids.size(), i + 1000)))
                        .addValue("s", status, Types.VARCHAR).addValue("u", status == null ? null : Texts.cut(user, 100), Types.VARCHAR)
                        .addValue("n", note == null ? null : Texts.cut(note, 1000), Types.VARCHAR).addValue("keep", note == null ? "Y" : "N");
                n[0] += jdbc.update("UPDATE " + table + " SET REVIEW_STATUS = :s, REVIEWED_BY = :u,"
                        + " REVIEWED_AT = CASE WHEN :s IS NULL THEN NULL ELSE SYSTIMESTAMP END,"
                        + " REVIEW_NOTE = CASE WHEN :keep = 'Y' THEN REVIEW_NOTE ELSE :n END"
                        + " WHERE RUN_ID = :r AND " + id + " IN (:ids)", p);
            }
        });
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("updated", n[0]);
        out.put("review", summary(runId).get("review"));
        return out;
    }

    /** One change of the RUN (TB_CHG_ITEM row), for the links of the verification list. */
    public Map<String, Object> change(long runId, long chgId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT CHG_ID, DOMAIN, OBJ_TYPE, CHANGE_TYPE, CHANGE_ORIGIN, OBJ_NAME, OBJ_KEY, FILE_PATH, LINE_FROM, DETAIL
                  FROM TB_CHG_ITEM WHERE RUN_ID = :r AND CHG_ID = :c""", new MapSqlParameterSource("r", runId).addValue("c", chgId));
        if (rows.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "변경 없음: #" + chgId);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        rows.get(0).forEach((k, v) -> out.put(k, v instanceof Number n ? n.longValue() : v));
        return out;
    }

    /** Printable HTML report of the RUN's change impact (browser print → PDF). */
    public String report(long runId) {
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        Map<String, Object> run = jdbc.queryForMap("SELECT RUN_ID, PROJECT_CODE, SOURCE_KIND, STATUS, TOOL_VERSION FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", p);
        List<Map<String, Object>> chg = jdbc.queryForList("""
                SELECT DOMAIN, OBJ_TYPE, CHANGE_TYPE, CHANGE_ORIGIN, OBJ_NAME, FILE_PATH, DETAIL FROM TB_CHG_ITEM
                 WHERE RUN_ID = :r ORDER BY DECODE(CHANGE_ORIGIN, 'SOURCE', 0, 1), DOMAIN, OBJ_TYPE, OBJ_NAME""", p);
        List<Map<String, Object>> items = jdbc.queryForList("""
                SELECT DOMAIN, OBJ_TYPE, IMPACT_LEVEL, CONFIDENCE, OBJ_NAME, RULE_CODE, REASON, PATH_TEXT, CAUSE_NAME, CAUSE_COUNT,
                       REVIEW_STATUS, REVIEW_NOTE, REVIEWED_BY FROM TB_IMPACT_ITEM
                 WHERE RUN_ID = :r ORDER BY DOMAIN, IMPACT_LEVEL, DECODE(CONFIDENCE, 'HIGH', 0, 'MEDIUM', 1, 2), DISTANCE, OBJ_TYPE, OBJ_NAME""", p);
        List<Map<String, Object>> risks = jdbc.queryForList("""
                SELECT RISK_TYPE, SEVERITY, SCREEN_NAME, MENU_NAME, HTTP_METHOD, URL_TEXT, API_NAME, FILE_PATH, LINE_NO, MESSAGE,
                       REVIEW_STATUS, REVIEW_NOTE FROM TB_IMPACT_RISK
                 WHERE RUN_ID = :r ORDER BY DECODE(SEVERITY, 'HIGH', 0, 'MEDIUM', 1, 2), SCREEN_NAME""", p);
        return ImpactReport.html(run, summary(runId), chg, items, risks);
    }


    /** The entry points the backend impact reached, for the screens calling them (R9). */
    static List<ScreenImpactPropagator.ApiImpact> apis(List<Item> items, Map<String, Set<Long>> causes) {
        List<ScreenImpactPropagator.ApiImpact> out = new ArrayList<>();
        for (Item i : items) {
            if ("BACKEND".equals(i.domain()) && "ENTRY".equals(i.objType())) {
                out.add(new ScreenImpactPropagator.ApiImpact(i.key(), i.name(), i.level(), i.conf(), i.path(), i.causeChgId(), i.causeName(),
                        causes.getOrDefault(i.domain() + "|" + ImpactPropagator.ref(i), Set.of(i.causeChgId()))));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ loading

    List<Change> loadChanges(long runId) {
        List<Change> out = new ArrayList<>();
        jdbc.query("""
                SELECT CHG_ID, DOMAIN, OBJ_TYPE, CHANGE_TYPE, OBJ_NAME, OBJ_KEY, OBJ_ID, FILE_PATH, DETAIL, DETAIL_JSON
                  FROM TB_CHG_ITEM WHERE RUN_ID = :r AND CHANGE_ORIGIN = 'SOURCE' ORDER BY CHG_ID""",
                new MapSqlParameterSource("r", runId), rs -> {
                    java.sql.Clob c = rs.getClob(10);
                    String j = c == null ? null : c.getSubString(1, (int) c.length());
                    Object before = j == null ? null : JsonUtil.toMap(j).get("beforeKey");
                    long oid = rs.getLong(7);
                    out.add(new Change(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6),
                            rs.wasNull() ? null : oid, rs.getString(8), rs.getString(9), before == null ? null : String.valueOf(before)));
                });
        return out;
    }

    Graph graph(long runId, Long base, List<Change> cs) {
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        Map<Long, Method> methods = new HashMap<>();
        jdbc.query("""
                SELECT METHOD_ID, METHOD_KEY, FILE_PATH, BEGIN_LINE, ENTRY_TYPE, HTTP_METHOD, URL_PATH, ABSTRACT_YN
                  FROM TB_SRC_METHOD WHERE RUN_ID = :r""", p, rs -> {
            String entry = rs.getString(5) == null ? null
                    : (rs.getString(6) == null ? rs.getString(5) : rs.getString(6)) + " " + (rs.getString(7) == null ? "" : rs.getString(7));
            int line = rs.getInt(4);
            methods.put(rs.getLong(1), new Method(rs.getLong(1), rs.getString(2), ChangeDetector.display(rs.getString(2)), rs.getString(3),
                    rs.wasNull() ? null : line, entry == null ? null : entry.strip(), "Y".equals(rs.getString(8))));
        });
        Map<String, Long> idByKey = new HashMap<>();
        methods.values().forEach(m -> idByKey.put(m.key(), m.id()));

        Map<Long, List<Long>> overrides = overrides(runId);
        List<Call> calls = new ArrayList<>();
        jdbc.query("""
                SELECT CALLER_METHOD_ID, CALLEE_METHOD_ID, RESOLVE_STATUS, JSON_SERIALIZE(CANDIDATES_JSON RETURNING CLOB)
                  FROM TB_METHOD_CALL WHERE RUN_ID = :r AND (CALLEE_METHOD_ID IS NOT NULL OR CANDIDATES_JSON IS NOT NULL)""", p, rs -> {
            long caller = rs.getLong(1);
            long callee = rs.getLong(2);
            boolean hasCallee = !rs.wasNull();
            String status = rs.getString(3);
            if (hasCallee && !"AMBIGUOUS".equals(status)) {
                calls.add(new Call(caller, callee, "RESOLVED".equals(status) ? "HIGH" : "MEDIUM"));
                return;
            }
            if (hasCallee && overrides != null) {
                calls.add(new Call(caller, callee, "MEDIUM")); // an interface method with several implementations: they are reached by R3
            }
            java.sql.Clob c = rs.getClob(4);
            String j = c == null ? null : c.getSubString(1, (int) c.length());
            for (Object k : j == null ? List.of() : JsonUtil.toList(j)) {
                Long id = idByKey.get(String.valueOf(k));
                if (id != null && (overrides == null || !hasCallee || !overrides.getOrDefault(id, List.of()).contains(callee))) {
                    calls.add(new Call(caller, id, "LOW"));
                }
            }
            if (hasCallee && overrides == null && (j == null || j.isBlank())) {
                calls.add(new Call(caller, callee, "LOW"));
            }
        });

        Map<Long, Sql> sqls = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, SQL_KEY, STMT_TYPE, FILE_PATH, BEGIN_LINE FROM TB_SQL_STMT WHERE RUN_ID = :r", p, rs -> {
            int line = rs.getInt(5);
            sqls.put(rs.getLong(1), new Sql(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.wasNull() ? null : line));
        });
        Map<Long, List<Long>> methodsOfSql = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, METHOD_ID FROM TB_METHOD_SQL_MAP WHERE RUN_ID = :r", p,
                rs -> {
                    methodsOfSql.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(rs.getLong(2));
                });
        Map<Long, List<SqlTableExtractor.Use>> tablesOfSql = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, TABLE_NAME, ACCESS_TYPE, EXTRACT_RULE FROM TB_SQL_TABLE_USE WHERE RUN_ID = :r", p, rs -> {
            tablesOfSql.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(new SqlTableExtractor.Use(rs.getString(2), rs.getString(3), rs.getString(4)));
        });

        Map<Long, Flow> flows = new HashMap<>();
        jdbc.query("SELECT FLOW_ID, ENTRY_METHOD_ID, TRIM(FLOW_KEY_HASH) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :r", p, rs -> {
            flows.put(rs.getLong(1), new Flow(rs.getLong(1), rs.getLong(2), rs.getString(3)));
        });
        Map<Long, List<Long>> flowsOfMethod = new HashMap<>();
        Map<Long, List<Long>> flowsOfSql = new HashMap<>();
        jdbc.query("""
                SELECT DISTINCT FLOW_ID, METHOD_ID, SQL_STMT_ID FROM RAW_METHOD_MATRIX
                 WHERE RUN_ID = :r AND (METHOD_ID IS NOT NULL OR SQL_STMT_ID IS NOT NULL)""", p, rs -> {
            long f = rs.getLong(1);
            long m = rs.getLong(2);
            if (!rs.wasNull()) {
                flowsOfMethod.computeIfAbsent(m, k -> new ArrayList<>()).add(f);
            }
            long s = rs.getLong(3);
            if (!rs.wasNull()) {
                flowsOfSql.computeIfAbsent(s, k -> new ArrayList<>()).add(f);
            }
        });
        dedupe(flowsOfMethod);
        dedupe(flowsOfSql);

        String project = jdbc.queryForObject("SELECT PROJECT_CODE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", p, String.class);
        MapSqlParameterSource pp = new MapSqlParameterSource("p", project);
        Map<String, Scenario> scen = new LinkedHashMap<>();
        jdbc.query("SELECT SCENARIO_ID, TRIM(FLOW_KEY_HASH), SCENARIO_NAME FROM TEST_SCENARIO_MASTER WHERE PROJECT_CODE = :p", pp, rs -> {
            scen.put(rs.getString(1), new Scenario(rs.getString(1), rs.getString(2), rs.getString(3), new ArrayList<>(), new ArrayList<>()));
        });
        jdbc.query("""
                SELECT c.SCENARIO_ID, c.TC_ID, c.TC_NAME FROM TEST_CASE_SPEC c
                  JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID WHERE s.PROJECT_CODE = :p ORDER BY c.SCENARIO_ID, c.TC_NO""", pp, rs -> {
            Scenario s = scen.get(rs.getString(1));
            if (s != null) {
                s.tcIds().add(rs.getString(2));
                s.tcNames().add(rs.getString(3));
            }
        });
        List<UserFlow> ufs = new ArrayList<>();
        jdbc.query("""
                SELECT UFLOW_ID, TRIM(FLOW_KEY_HASH), VERSION_NO, NVL(FLOW_TITLE, URL_PATH) FROM TB_USER_FLOW
                 WHERE PROJECT_CODE = :p AND STATUS = 'CONFIRMED'""", pp, rs -> {
            ufs.add(new UserFlow(rs.getLong(1), rs.getString(2), rs.getInt(3), rs.getString(4)));
        });

        // the base RUN's callers of removed / re-signed methods and the base mappers of removed SQL
        Map<String, List<String>> baseCallers = new HashMap<>();
        Map<String, List<String>> baseSqlMethods = new HashMap<>();
        if (base != null) {
            List<String> oldKeys = new ArrayList<>();
            List<String> oldSql = new ArrayList<>();
            for (Change c : cs) {
                if ("METHOD".equals(c.objType()) && List.of("REMOVED", "SIGNATURE_CHANGED", "MOVED").contains(c.changeType())) {
                    oldKeys.add(c.baseKey() != null ? c.baseKey() : c.objKey());
                } else if ("SQL".equals(c.objType()) && "REMOVED".equals(c.changeType())) {
                    oldSql.add(c.objKey());
                }
            }
            for (List<String> chunk : chunks(oldKeys)) {
                jdbc.query("""
                        SELECT e.METHOD_KEY, r.METHOD_KEY FROM TB_METHOD_CALL c
                          JOIN TB_SRC_METHOD e ON e.METHOD_ID = c.CALLEE_METHOD_ID
                          JOIN TB_SRC_METHOD r ON r.METHOD_ID = c.CALLER_METHOD_ID
                         WHERE c.RUN_ID = :b AND e.METHOD_KEY IN (:k)""", new MapSqlParameterSource("b", base).addValue("k", chunk), rs -> {
                    baseCallers.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getString(2));
                });
            }
            for (List<String> chunk : chunks(oldSql)) {
                jdbc.query("""
                        SELECT s.SQL_KEY, m.METHOD_KEY FROM TB_METHOD_SQL_MAP x
                          JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID
                          JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID
                         WHERE x.RUN_ID = :b AND s.SQL_KEY IN (:k)""", new MapSqlParameterSource("b", base).addValue("k", chunk), rs -> {
                    baseSqlMethods.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getString(2));
                });
            }
        }
        return new Graph(methods, calls, sqls, methodsOfSql, tablesOfSql, flows, flowsOfMethod, flowsOfSql,
                new ArrayList<>(scen.values()), ufs, baseCallers, baseSqlMethods, members(runId, cs), overrides);
    }

    /** Method → supertype methods it overrides; null for a RUN analyzed before inheritance was stored. */
    private Map<Long, List<Long>> overrides(long runId) {
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        if (jdbc.queryForList("SELECT 1 FROM TB_TYPE_REL WHERE RUN_ID = :r FETCH FIRST 1 ROW ONLY", p, Integer.class).isEmpty()) {
            return null;
        }
        Map<Long, List<Long>> out = new HashMap<>();
        jdbc.query("SELECT METHOD_ID, SUPER_METHOD_ID FROM TB_METHOD_OVERRIDE WHERE RUN_ID = :r", p, rs -> {
            out.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(rs.getLong(2));
        });
        return out;
    }

    /**
     * Uses of the types with a MEMBER change in this RUN: constructor calls, field and constant accesses, method references
     * (TB_MEMBER_REF), calls with no project method behind them on that type (record component and Lombok accessors), and the
     * methods taking the type as a parameter.
     */
    ImpactPropagator.Members members(long runId, List<Change> cs) {
        List<String> types = cs.stream().filter(c -> "MEMBER".equals(c.objType())).map(c -> ChangeDetector.part(c.objKey(), 1))
                .filter(t -> !t.isEmpty() && !t.contains("/")).distinct().toList();
        if (types.isEmpty()) {
            return ImpactPropagator.Members.EMPTY;
        }
        Map<String, List<ImpactPropagator.Ref>> refs = new HashMap<>();
        Map<String, List<Long>> params = new HashMap<>();
        for (List<String> chunk : chunks(types)) {
            MapSqlParameterSource p = new MapSqlParameterSource("r", runId).addValue("t", chunk);
            jdbc.query("SELECT TARGET_TYPE, METHOD_ID, REF_KIND, MEMBER_NAME, ARG_COUNT FROM TB_MEMBER_REF WHERE RUN_ID = :r AND TARGET_TYPE IN (:t)",
                    p, rs -> {
                        int argc = rs.getInt(5);
                        refs.computeIfAbsent(rs.getString(1), k -> new ArrayList<>())
                                .add(new ImpactPropagator.Ref(rs.getLong(2), rs.getString(3), rs.getString(4), rs.wasNull() ? null : argc));
                    });
            jdbc.query("""
                    SELECT SCOPE_TYPE, CALLER_METHOD_ID, CALLEE_NAME, ARG_COUNT FROM TB_METHOD_CALL
                     WHERE RUN_ID = :r AND CALLEE_METHOD_ID IS NULL AND SCOPE_TYPE IN (:t)""", p, rs -> {
                int argc = rs.getInt(4);
                refs.computeIfAbsent(rs.getString(1), k -> new ArrayList<>())
                        .add(new ImpactPropagator.Ref(rs.getLong(2), "CALL", rs.getString(3), rs.wasNull() ? null : argc));
            });
            jdbc.query("SELECT DISTINCT PARAM_TYPE_FQN, METHOD_ID FROM TB_METHOD_PARAM WHERE RUN_ID = :r AND PARAM_TYPE_FQN IN (:t)", p, rs -> {
                params.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getLong(2));
            });
        }
        return new ImpactPropagator.Members(refs, params);
    }

    /** Parses the tables of every SQL of the RUN (TB_SQL_TABLE_USE); replaced each time, so a better extractor corrects older RUNs. */
    void storeSqlTables(long runId) {
        List<MapSqlParameterSource> batch = new ArrayList<>();
        jdbc.query("SELECT SQL_STMT_ID, STMT_TYPE, NORMALIZED_SQL, STATIC_SQL FROM TB_SQL_STMT WHERE RUN_ID = :r",
                new MapSqlParameterSource("r", runId), rs -> {
                    String sql = clobText(rs, 3);
                    if (sql == null || sql.isBlank()) {
                        sql = clobText(rs, 4);
                    }
                    for (SqlTableExtractor.Use u : SqlTableExtractor.of(sql, rs.getString(2))) {
                        batch.add(new MapSqlParameterSource("r", runId).addValue("s", rs.getLong(1)).addValue("t", Texts.cut(u.table(), 200))
                                .addValue("a", u.access()).addValue("x", u.rule()));
                    }
                });
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM TB_SQL_TABLE_USE WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId));
            for (int i = 0; i < batch.size(); i += 1000) {
                jdbc.batchUpdate("""
                        INSERT INTO TB_SQL_TABLE_USE (RUN_ID, SQL_STMT_ID, TABLE_NAME, ACCESS_TYPE, EXTRACT_RULE)
                        VALUES (:r, :s, :t, :a, :x)""", batch.subList(i, Math.min(batch.size(), i + 1000)).toArray(MapSqlParameterSource[]::new));
            }
        });
    }

    // ------------------------------------------------------------------ saving

    private void saveImpact(long runId, Long base, String status, String message, List<Item> items, Map<String, Set<Long>> causes, Map<String, Object> sum,
                            Long feRun, List<ScreenImpactPropagator.Risk> risks, RulePolicy.Active rules) {
        SequenceIdGenerator ids = new SequenceIdGenerator(runs);
        tx.executeWithoutResult(s -> {
            MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
            screens.saveRisks(runId, base, feRun, risks);
            // the review of an object found again keeps (same domain, type and key)
            Map<String, Object[]> reviewed = new HashMap<>();
            jdbc.query("""
                    SELECT DOMAIN || '|' || OBJ_TYPE || '|' || OBJ_KEY, REVIEW_STATUS, REVIEW_NOTE, REVIEWED_BY, REVIEWED_AT FROM TB_IMPACT_ITEM
                     WHERE RUN_ID = :r AND (REVIEW_STATUS IS NOT NULL OR REVIEW_NOTE IS NOT NULL)""", p, rs -> {
                reviewed.put(rs.getString(1), new Object[] {rs.getString(2), rs.getString(3), rs.getString(4), rs.getTimestamp(5)});
            });
            jdbc.update("DELETE FROM TB_IMPACT_ITEM WHERE RUN_ID = :r", p);
            jdbc.update("UPDATE TB_CHG_RUN SET IMPACT_STATUS = :s, IMPACT_MESSAGE = :m, IMPACT_SUMMARY_JSON = :j WHERE RUN_ID = :r",
                    new MapSqlParameterSource("r", runId).addValue("s", status).addValue("m", Texts.cut(message, 1000), Types.VARCHAR)
                            .addValue("j", new SqlParameterValue(Types.CLOB, sum == null ? null : JsonUtil.toJson(sum))));
            List<MapSqlParameterSource> batch = new ArrayList<>();
            List<Object[]> links = new ArrayList<>();
            for (Item i : items) {
                long id = ids.getAsLong();
                causes.getOrDefault(i.domain() + "|" + ImpactPropagator.ref(i), Set.of(i.causeChgId())).forEach(c -> links.add(new Object[] {id, c}));
                Object[] rv = reviewed.getOrDefault(i.domain() + "|" + i.objType() + "|" + Texts.cut(i.key(), 2000), new Object[4]);
                batch.add(new MapSqlParameterSource("id", id).addValue("r", runId).addValue("b", base, Types.NUMERIC)
                        .addValue("rs", rv[0], Types.VARCHAR).addValue("rn", rv[1], Types.VARCHAR).addValue("rb", rv[2], Types.VARCHAR)
                        .addValue("ra", rv[3], Types.TIMESTAMP)
                        .addValue("d", i.domain()).addValue("t", i.objType()).addValue("l", i.level()).addValue("c", i.conf())
                        .addValue("n", Texts.cut(i.name(), 500), Types.VARCHAR).addValue("k", Texts.cut(i.key(), 2000))
                        .addValue("oid", i.objId(), Types.NUMERIC).addValue("dist", i.distance()).addValue("rule", i.rule())
                        .addValue("rid", rules.rule(i.rule()), Types.VARCHAR).addValue("rv", rules.version(i.rule()), Types.VARCHAR)
                        .addValue("why", Texts.cut(i.reason(), 1000), Types.VARCHAR).addValue("path", Texts.cut(i.path(), 2000), Types.VARCHAR)
                        .addValue("cid", i.causeChgId()).addValue("cn", Texts.cut(i.causeName(), 500), Types.VARCHAR)
                        .addValue("cc", i.causeCount()).addValue("f", Texts.cut(i.file(), 1000), Types.VARCHAR)
                        .addValue("ln", i.line(), Types.NUMERIC)
                        .addValue("j", new SqlParameterValue(Types.CLOB, i.detail() == null ? null : JsonUtil.toJson(i.detail()))));
                if (batch.size() == 1000) {
                    flush(batch);
                }
            }
            flush(batch);
            for (int n = 0; n < links.size(); n += 5000) {
                jdbc.getJdbcOperations().batchUpdate("INSERT INTO TB_IMPACT_CAUSE (IMPACT_ID, CHG_ID) VALUES (?, ?)", links.subList(n, Math.min(links.size(), n + 5000)));
            }
        });
    }

    private void flush(List<MapSqlParameterSource> batch) {
        if (!batch.isEmpty()) {
            jdbc.batchUpdate("""
                    INSERT INTO TB_IMPACT_ITEM (IMPACT_ID, RUN_ID, BASE_RUN_ID, DOMAIN, OBJ_TYPE, IMPACT_LEVEL, CONFIDENCE, OBJ_NAME, OBJ_KEY,
                                                OBJ_ID, DISTANCE, RULE_CODE, REASON, PATH_TEXT, CAUSE_CHG_ID, CAUSE_NAME, CAUSE_COUNT,
                                                FILE_PATH, LINE_NO, DETAIL_JSON, REVIEW_STATUS, REVIEW_NOTE, REVIEWED_BY, REVIEWED_AT,
                                                RULE_ID, RULE_VERSION)
                    VALUES (:id, :r, :b, :d, :t, :l, :c, :n, :k, :oid, :dist, :rule, :why, :path, :cid, :cn, :cc, :f, :ln, :j,
                            :rs, :rn, :rb, :ra, :rid, :rv)""",
                    batch.toArray(MapSqlParameterSource[]::new));
            batch.clear();
        }
    }

    static Map<String, Object> summary(List<Item> items) {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Integer> byLevel = new TreeMap<>();
        Map<String, Map<String, Integer>> byType = new TreeMap<>();
        for (Item i : items) {
            byLevel.merge(i.level(), 1, Integer::sum);
            byType.computeIfAbsent(i.objType(), k -> new TreeMap<>()).merge(i.level(), 1, Integer::sum);
        }
        out.put("total", items.size());
        out.put("byLevel", byLevel);
        out.put("byType", byType);
        return out;
    }

    // ------------------------------------------------------------------ helpers

    private static void dedupe(Map<Long, List<Long>> m) {
        m.replaceAll((k, v) -> v.stream().distinct().toList());
    }

    private static List<List<String>> chunks(List<String> keys) {
        List<List<String>> out = new ArrayList<>();
        for (int i = 0; i < keys.size(); i += 500) {
            out.add(keys.subList(i, Math.min(keys.size(), i + 500)));
        }
        return out;
    }

    static String clobText(java.sql.ResultSet rs, int col) throws java.sql.SQLException {
        Object v = rs.getObject(col);
        if (v instanceof java.sql.Clob c) {
            return c.getSubString(1, (int) c.length());
        }
        return v == null ? null : String.valueOf(v);
    }

    private static String text(Object v) {
        if (v instanceof java.sql.Clob c) {
            try {
                return c.getSubString(1, (int) c.length());
            } catch (java.sql.SQLException e) {
                return null;
            }
        }
        return v == null ? null : String.valueOf(v);
    }
}
