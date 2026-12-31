package com.testmanager.analyzer.ontology;

import java.sql.Types;
import java.util.ArrayList;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.data.ParamSchemaBuilder;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.HeaderBuilder;
import com.testmanager.analyzer.testgen.gen.QueryPlanner;
import com.testmanager.analyzer.testgen.gen.VerifyScope;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;

/**
 * Risk of every flow of a RUN (TB_FLOW_RISK, docs/ontology 07 INF-RSK-01–03): how bad a failure would be, how likely one is, and both
 * together. The first is only a proposal, a person may confirm another one (ACT-12); what was found is kept apart from what follows from it,
 * so a decision of a person is applied without analyzing again ({@link #assess}).
 */
final class FlowRisk {

    private static final Pattern NO_CODE = Pattern.compile("(?s)/\\*.*?\\*/|//[^\\n]*|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'");
    private static final Pattern BRANCH = Pattern.compile("\\b(?:if|case|catch|while|for)\\b|&&|\\|\\||\\?(?!\\s*(?:>|,|extends\\b|super\\b))");

    private FlowRisk() {
    }

    record Impact(String level, String reason) {
    }

    /** What is counted in a flow; methods and SQL of more flows than the policy says are common code and left out. */
    record Size(int branches, int methods, int sqlComplexity, int sqls, int writeTables, int gaps) {
        List<Integer> values() {
            return List.of(branches, methods, sqlComplexity, sqls, writeTables, gaps);
        }
    }

    /** One thing that is counted: 1, 2 or 3 points from these numbers on, and what the points weigh. */
    record Item(String key, String label, List<Integer> from, int weight) {
        int points(int n) {
            return (int) from.stream().filter(f -> n >= f).count();
        }
    }

    /**
     * The policies in force: POL-RSK-02 (the items in the order of {@link Size}, the scores that are high and medium, methods and SQL of more
     * than sharedFlows flows are common code), POL-RSK-03 (H → "HHM").
     */
    record Policy(List<Item> items, int sharedFlows, int high, int medium, Map<String, String> table, Map<String, String> versions) {

        static Policy defaults() {
            return new Policy(List.of(new Item("branches", "분기", List.of(10, 20, 40), 25), new Item("methods", "메서드", List.of(10, 16, 25), 15), new Item("sqlComplexity", "SQL 복잡도", List.of(10, 16, 25), 15),
                    new Item("sqls", "SQL", List.of(2, 5, 10), 15), new Item("writeTables", "변경하는 테이블", List.of(1, 2, 4), 20), new Item("gaps", "판단 불가 호출", List.of(1, 2, 3), 10)),
                    20, 60, 30, Map.of("H", "HHM", "M", "HML", "L", "MLL"), Map.of());
        }

        /** The policies of the system: those of its workbook when it has other ones (TB_RISK_POLICY), else the common ones. */
        static Policy read(NamedParameterJdbcTemplate jdbc, String system) {
            Policy common = common(jdbc);
            List<Policy> own = jdbc.query("SELECT POLICY_NO, DEFINITION_JSON FROM TB_RISK_POLICY WHERE SYSTEM_CODE = :s AND STATUS = 'ACTIVE'", Map.of("s", system), (rs, i) -> {
                Map<String, Object> d = JsonUtil.toMap(rs.getString(2));
                Map<String, String> table = new HashMap<>(common.table());
                ((Map<?, ?>) d.get("table")).forEach((k, v) -> table.put(String.valueOf(k), String.valueOf(v)));
                Map<String, String> versions = new java.util.TreeMap<>(common.versions());
                versions.put("RISK-SHEET", system + " #" + rs.getInt(1));
                Policy p = of(d, table, versions);
                return new Policy(p.items(), common.sharedFlows(), p.high(), p.medium(), table, versions);
            });
            return own.isEmpty() ? common : own.get(0);
        }

        private static Policy common(NamedParameterJdbcTemplate jdbc) {
            Policy d = defaults();
            Map<String, Map<String, Object>> def = new HashMap<>();
            Map<String, String> versions = new java.util.TreeMap<>();
            jdbc.query("SELECT RULE_ID, VERSION, JSON_SERIALIZE(DEFINITION_JSON RETURNING CLOB) FROM ONT_RULE_VERSION WHERE STATUS = 'ACTIVE' AND RULE_ID LIKE 'POL-RSK-%'", Map.of(), rs -> {
                versions.put(rs.getString(1), rs.getString(2));
                def.put(rs.getString(1), JsonUtil.toMap(rs.getString(3)));
            });
            Map<String, Object> l = def.getOrDefault("POL-RSK-02", Map.of());
            Map<String, String> table = new HashMap<>(d.table());
            if (def.getOrDefault("POL-RSK-03", Map.of()).get("table") instanceof Map<?, ?> t) {
                t.forEach((k, v) -> table.put(String.valueOf(k), String.valueOf(v)));
            }
            return of(l, table, versions);
        }

        /** @param l definition of POL-RSK-02; one without items is of version 1, which counted signs: its numbers mean something else */
        static Policy of(Map<String, Object> l, Map<String, String> table, Map<String, String> versions) {
            Policy d = defaults();
            if (!(l.get("items") instanceof Map<?, ?> given)) {
                return new Policy(d.items(), d.sharedFlows(), d.high(), d.medium(), table, versions);
            }
            List<Item> items = d.items().stream().map(i -> given.get(i.key()) instanceof Map<?, ?> m && m.get("from") instanceof List<?> f && m.get("weight") instanceof Number w
                    ? new Item(i.key(), i.label(), f.stream().map(n -> ((Number) n).intValue()).toList(), w.intValue()) : i).toList();
            return new Policy(items, number(l, "sharedFlows", d.sharedFlows()), number(l, "high", d.high()), number(l, "medium", d.medium()), table, versions);
        }

        private static int number(Map<String, Object> m, String key, int otherwise) {
            return m.get(key) instanceof Number n ? n.intValue() : otherwise;
        }

        /** Complexity of a flow, 0 to 100 with one decimal. */
        double score(Size size) {
            int sum = 0;
            int weights = 0;
            for (int i = 0; i < items.size(); i++) {
                sum += items.get(i).points(size.values().get(i)) * items.get(i).weight();
                weights += items.get(i).weight();
            }
            return weights == 0 ? 0 : Math.round(sum * 1000d / 3 / weights) / 10d;
        }

        /** INF-RSK-02: a defect that is open or a last run that failed is enough; otherwise the complexity. */
        String likelihood(int defects, double score) {
            return defects > 0 || score >= high ? "H" : score >= medium ? "M" : "L";
        }

        /** INF-RSK-03. */
        String risk(String impact, String likelihood) {
            return String.valueOf(table.get(impact).charAt("HML".indexOf(likelihood)));
        }
    }

    static int branches(String snippet) {
        return snippet == null ? 0 : (int) BRANCH.matcher(NO_CODE.matcher(snippet).replaceAll(" ")).results().count();
    }

    // ------------------------------------------------------------------ INF-RSK-01

    /**
     * How bad a failure of each flow would be, by the rule the risk of a scenario is given with (POL-SCN-01–03).
     * ceiling: the default patterns of common tables; the ones of the settings (side-table-patterns, none now) are not read here.
     */
    static Map<Long, Impact> impacts(NamedParameterJdbcTemplate jdbc, String system, long be) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be).addValue("sys", system);
        Map<Long, List<String>> tables = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, UPPER(TABLE_NAME) FROM TB_SQL_TABLE_USE WHERE RUN_ID = :be GROUP BY SQL_STMT_ID, UPPER(TABLE_NAME) ORDER BY 1, MIN(CASE ACCESS_TYPE WHEN 'READ' THEN 1 ELSE 0 END), 2", p, rs -> {
            tables.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(rs.getString(2));
        });
        Map<Long, TestGenFacts.Sql> sqls = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, SQL_KEY, STMT_TYPE, STATIC_SQL, DYNAMIC_YN, HAS_DOLLAR_YN FROM TB_SQL_STMT WHERE RUN_ID = :be AND STMT_TYPE IN ('INSERT', 'UPDATE', 'DELETE', 'MERGE')", p, rs -> {
            sqls.put(rs.getLong(1), new TestGenFacts.Sql(rs.getString(2), rs.getString(3), rs.getString(4), "Y".equals(rs.getString(5)), "Y".equals(rs.getString(6)), null));
        });
        Map<Long, TestGenFacts> flows = new LinkedHashMap<>();
        jdbc.query("SELECT f.FLOW_ID, f.URL_PATH, m.CLASS_FQN FROM TB_ANALYSIS_FLOW f LEFT JOIN TB_SRC_METHOD m ON m.METHOD_ID = f.ENTRY_METHOD_ID WHERE f.RUN_ID = :be ORDER BY f.FLOW_ID", p, rs -> {
            TestGenFacts f = new TestGenFacts();
            f.setUrlPath(rs.getString(2));
            f.setEntryClassFqn(rs.getString(3));
            flows.put(rs.getLong(1), f);
        });
        // the steps the rule looks at: SQL, external calls, and the names of the first methods (permission checks)
        jdbc.query("SELECT x.FLOW_ID, x.STEP_SEQ, x.CALL_DEPTH, x.METHOD_ID, m.CLASS_FQN, m.METHOD_NAME, x.STEP_TYPE, x.CALL_KIND, x.SQL_STMT_ID, x.STEP_NAME FROM RAW_METHOD_MATRIX x"
                + " LEFT JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID WHERE x.RUN_ID = :be AND (x.SQL_STMT_ID IS NOT NULL OR x.CALL_DEPTH <= 3 OR x.CALL_KIND IN ('HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF')"
                + " OR x.STEP_TYPE IN ('HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF')) ORDER BY x.FLOW_ID, x.STEP_SEQ", p, rs -> {
            TestGenFacts.Sql s = rs.getObject(9) == null ? null : sqls.get(rs.getLong(9));
            TestGenFacts f = flows.get(rs.getLong(1));
            f.getSteps().add(new TestGenFacts.Step(rs.getInt(2), rs.getInt(2), null, null, rs.getInt(3), rs.getObject(4) == null ? null : rs.getLong(4), rs.getString(5), rs.getString(6), rs.getString(7),
                    rs.getString(8), s == null ? null : s.sqlKey(), s == null ? null : s.stmtType(), s == null ? List.of() : tables.getOrDefault(rs.getLong(9), List.of()), null, null, false, null, null,
                    rs.getString(10)));
            if (s != null) {
                f.getSqls().put(s.sqlKey(), s);
            }
        });
        Map<String, List<TestGenFacts.ColumnMeta>> meta = new HashMap<>();
        jdbc.query("SELECT TABLE_NAME, COLUMN_NAME, COMMENTS FROM TB_DB_COLUMN_META WHERE PROJECT_CODE = :sys", p, rs -> {
            meta.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(new TestGenFacts.ColumnMeta(rs.getString(1), rs.getString(2), null, null, true, null, rs.getString(3)));
        });
        DmlStructureParser parser = DmlStructureParser.standard();
        Map<Long, Impact> out = new ConcurrentHashMap<>();
        flows.entrySet().parallelStream().forEach(e -> {
            TestGenFacts f = e.getValue();
            f.getColumnMeta().putAll(meta);
            QueryPlanner.Plan plan = QueryPlanner.plan(f, ParamSchemaBuilder.build(f, Set.of()), List.of(), 1, parser);
            HeaderBuilder.Profile x = HeaderBuilder.profile(f, plan, VerifyScope.classify(f, plan, List.of()));
            out.put(e.getKey(), new Impact(x.risk(), String.join(", ", x.riskReasons())));
        });
        return out;
    }

    // ------------------------------------------------------------------ storing

    /** Finds the risk of every flow of the backend RUN again. The changes of the RUN (ChangeMeaning) are there already. */
    static Map<String, Object> store(NamedParameterJdbcTemplate jdbc, String system, long be) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be).addValue("sys", system);
        Policy policy = Policy.read(jdbc, system);
        Map<Long, Impact> impacts = impacts(jdbc, system, be);
        Map<Long, Size> sizes = sizes(jdbc, be, policy);
        List<MapSqlParameterSource> rows = new ArrayList<>();
        impacts.forEach((flow, i) -> rows.add(params(flow, sizes.get(flow)).addValue("be", be).addValue("i", i.level()).addValue("why", i.reason())));
        jdbc.update("DELETE FROM TB_FLOW_RISK WHERE RUN_ID = :be", p);
        // likelihood and risk are put in by assess
        BusinessRules.batch(jdbc, "INSERT INTO TB_FLOW_RISK (FLOW_ID, RUN_ID, IMPACT_PROPOSED, IMPACT_REASON, IMPACT_LEVEL, IMPACT_BY, BRANCH_CNT, METHOD_CNT, SQL_COMPLEXITY, SQL_CNT, WRITE_TABLE_CNT, GAP_CNT,"
                + " DEFECT_CNT, CHANGE_CNT, LIKELIHOOD, FINAL_RISK, POLICY_VERSIONS) VALUES (:f, :be, :i, :why, :i, 'PROPOSED', :b, :m, :x, :q, :w, :g, 0, 0, 'L', 'L', '{}')", rows);
        defects(jdbc, p);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("flows", rows.size());
        out.put("risk", assess(jdbc, system, be, policy));
        return out;
    }

    private static MapSqlParameterSource params(long flow, Size s) {
        return new MapSqlParameterSource("f", flow).addValue("b", s.branches()).addValue("m", s.methods()).addValue("x", s.sqlComplexity()).addValue("q", s.sqls()).addValue("w", s.writeTables()).addValue("g", s.gaps());
    }

    /** Counts of every flow of the RUN. */
    static Map<Long, Size> sizes(NamedParameterJdbcTemplate jdbc, long be, Policy policy) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be).addValue("shared", policy.sharedFlows());
        Map<Long, Set<Long>> sqls = new HashMap<>(); // flow → its SQL
        jdbc.query("SELECT FLOW_ID, SQL_STMT_ID FROM (SELECT FLOW_ID, SQL_STMT_ID, COUNT(*) OVER (PARTITION BY SQL_STMT_ID) AS N FROM (SELECT DISTINCT FLOW_ID, SQL_STMT_ID FROM RAW_METHOD_MATRIX"
                + " WHERE RUN_ID = :be AND SQL_STMT_ID IS NOT NULL)) WHERE N <= :shared", p, rs -> {
            sqls.computeIfAbsent(rs.getLong(1), k -> new HashSet<>()).add(rs.getLong(2));
        });
        Map<Long, Integer> complexity = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, STATIC_SQL FROM TB_SQL_STMT WHERE RUN_ID = :be", p, rs -> {
            complexity.put(rs.getLong(1), SqlComplexity.of(rs.getString(2)));
        });
        Map<Long, Set<String>> written = new HashMap<>();
        jdbc.query("SELECT DISTINCT SQL_STMT_ID, TABLE_NAME FROM TB_SQL_TABLE_USE WHERE RUN_ID = :be AND ACCESS_TYPE <> 'READ'", p, rs -> {
            written.computeIfAbsent(rs.getLong(1), k -> new HashSet<>()).add(rs.getString(2));
        });
        Map<Long, Set<Long>> methods = new HashMap<>(); // flow → its methods
        Map<Long, Integer> used = new HashMap<>(); // method → number of flows
        jdbc.query("SELECT DISTINCT FLOW_ID, METHOD_ID FROM RAW_METHOD_MATRIX WHERE RUN_ID = :be AND METHOD_ID IS NOT NULL", p, rs -> {
            if (methods.computeIfAbsent(rs.getLong(1), k -> new HashSet<>()).add(rs.getLong(2))) {
                used.merge(rs.getLong(2), 1, Integer::sum);
            }
        });
        Map<Long, Integer> branches = new HashMap<>();
        jdbc.query("SELECT METHOD_ID, CODE_SNIPPET FROM TB_SRC_METHOD WHERE RUN_ID = :be", p, rs -> {
            branches.put(rs.getLong(1), branches(rs.getString(2)));
        });
        Map<Long, Integer> gaps = new HashMap<>(); // calls whose target may be a method of this system
        jdbc.query("SELECT c.CALLER_METHOD_ID, COUNT(DISTINCT c.CALLEE_NAME || '/' || c.ARG_COUNT) FROM TB_METHOD_CALL c WHERE c.RUN_ID = :be AND c.RESOLVE_STATUS = 'UNRESOLVED'"
                + " AND (c.CALLEE_NAME, c.ARG_COUNT) IN (SELECT x.METHOD_NAME, x.PARAM_COUNT FROM TB_SRC_METHOD x WHERE x.RUN_ID = :be) GROUP BY c.CALLER_METHOD_ID", p, rs -> {
            gaps.put(rs.getLong(1), rs.getInt(2));
        });
        Set<Long> truncated = new HashSet<>(jdbc.queryForList("SELECT FLOW_ID FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be AND TRUNCATED_YN = 'Y'", p, Long.class));
        Map<Long, Size> out = new HashMap<>();
        jdbc.queryForList("SELECT FLOW_ID FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be", p, Long.class).forEach(flow -> {
            List<Long> own = methods.getOrDefault(flow, Set.of()).stream().filter(m -> used.get(m) <= policy.sharedFlows()).toList();
            Set<Long> run = sqls.getOrDefault(flow, Set.of());
            out.put(flow, new Size(own.stream().mapToInt(m -> branches.getOrDefault(m, 0)).sum(), own.size(), run.stream().mapToInt(s -> complexity.getOrDefault(s, 0)).max().orElse(0), run.size(),
                    (int) run.stream().flatMap(s -> written.getOrDefault(s, Set.of()).stream()).distinct().count(),
                    own.stream().mapToInt(m -> gaps.getOrDefault(m, 0)).sum() + (truncated.contains(flow) ? 1 : 0)));
        });
        return out;
    }

    private static void defects(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        jdbc.update("MERGE INTO TB_FLOW_RISK t USING (SELECT f.FLOW_ID, COUNT(DISTINCT q.ID) AS N FROM TB_ANALYSIS_FLOW f JOIN TEST_SCENARIO_MASTER s ON s.PROJECT_CODE = :sys AND s.FLOW_KEY_HASH = f.FLOW_KEY_HASH"
                + " JOIN TEST_CASE_SPEC c ON c.SCENARIO_ID = s.SCENARIO_ID JOIN (SELECT TC_ID, 'TC ' || TC_ID AS ID FROM (SELECT TC_ID, EXEC_STATUS, ROW_NUMBER() OVER (PARTITION BY TC_ID ORDER BY EXEC_DATE DESC, RESULT_ID DESC) AS NO"
                + " FROM TEST_EXEC_RESULT WHERE PROJECT_CODE = :sys AND RESULT_KIND = 'OFFICIAL' AND VALID_YN = 'Y') WHERE NO = 1 AND EXEC_STATUS = 'FAIL'"
                + " UNION ALL SELECT r.TC_ID, d.DEFECT_ID FROM TEST_DEFECT_MGMT d JOIN TB_TEST_DEFECT_RESULT x ON x.DEFECT_ID = d.DEFECT_ID JOIN TEST_EXEC_RESULT r ON r.RESULT_ID = x.RESULT_ID"
                + " WHERE d.PROJECT_CODE = :sys AND d.STATUS NOT IN ('CLOSED', 'REJECTED')) q ON q.TC_ID = c.TC_ID WHERE f.RUN_ID = :be GROUP BY f.FLOW_ID) n ON (t.FLOW_ID = n.FLOW_ID)"
                + " WHEN MATCHED THEN UPDATE SET t.DEFECT_CNT = n.N", p);
    }

    /** Puts what people decided and the likelihood into the risks of the RUN; returns how many flows have each level. */
    static Map<String, Integer> assess(NamedParameterJdbcTemplate jdbc, String system, long be, Policy policy) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be).addValue("sys", system);
        jdbc.update("MERGE INTO TB_FLOW_RISK t USING (SELECT r.FLOW_ID, COUNT(c.CHG_ID) AS N, MAX(d.DECIDED_VALUE) AS V FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = r.FLOW_ID"
                + " LEFT JOIN ONT_VALUE_DECISION d ON d.KIND = 'FLOW_IMPACT' AND d.STATUS = 'EFFECTIVE' AND d.TARGET_HASH = STANDARD_HASH(" + OntologyMapping.FLOW + ", 'SHA256')"
                + " LEFT JOIN (SELECT x.FLOW_ID, x.CHG_ID FROM TB_FLOW_CHANGE x JOIN TB_CHG_ITEM c ON c.CHG_ID = x.CHG_ID WHERE x.RUN_ID = :be AND NOT EXISTS (SELECT 1 FROM ONT_VALUE_DECISION n WHERE n.KIND = 'CHANGE_MEANING'"
                + " AND n.STATUS = 'EFFECTIVE' AND n.DECIDED_VALUE = 'NONE' AND n.TARGET_HASH = STANDARD_HASH(" + OntologyMapping.CHANGE + ", 'SHA256'))) c ON c.FLOW_ID = r.FLOW_ID"
                + " WHERE r.RUN_ID = :be GROUP BY r.FLOW_ID) n ON (t.FLOW_ID = n.FLOW_ID) WHEN MATCHED THEN UPDATE SET t.CHANGE_CNT = n.N, t.IMPACT_LEVEL = NVL(n.V, t.IMPACT_PROPOSED),"
                + " t.IMPACT_BY = NVL2(n.V, 'CONFIRMED', 'PROPOSED')", p);
        // a RUN that was assessed before the complexity was counted
        if (jdbc.queryForObject("SELECT COUNT(*) FROM TB_FLOW_RISK WHERE RUN_ID = :be AND METHOD_CNT IS NULL", p, Long.class) > 0) {
            BusinessRules.batch(jdbc, "UPDATE TB_FLOW_RISK SET BRANCH_CNT = :b, METHOD_CNT = :m, SQL_COMPLEXITY = :x, SQL_CNT = :q, WRITE_TABLE_CNT = :w, GAP_CNT = :g WHERE FLOW_ID = :f",
                    sizes(jdbc, be, policy).entrySet().stream().map(e -> params(e.getKey(), e.getValue())).toList());
        }
        Map<String, Integer> counts = new java.util.TreeMap<>();
        String versions = JsonUtil.toJson(policy.versions());
        List<MapSqlParameterSource> rows = new ArrayList<>();
        jdbc.query("SELECT FLOW_ID, IMPACT_LEVEL, DEFECT_CNT, BRANCH_CNT, METHOD_CNT, SQL_COMPLEXITY, SQL_CNT, WRITE_TABLE_CNT, GAP_CNT FROM TB_FLOW_RISK WHERE RUN_ID = :be", p, rs -> {
            double score = policy.score(new Size(rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getInt(8), rs.getInt(9)));
            String l = policy.likelihood(rs.getInt(3), score);
            String risk = policy.risk(rs.getString(2), l);
            counts.merge(risk, 1, Integer::sum);
            rows.add(new MapSqlParameterSource("f", rs.getLong(1)).addValue("l", l).addValue("r", risk).addValue("v", versions).addValue("s", score));
        });
        BusinessRules.batch(jdbc, "UPDATE TB_FLOW_RISK SET LIKELIHOOD = :l, FINAL_RISK = :r, COMPLEXITY_SCORE = :s, POLICY_VERSIONS = :v, ASSESSED_AT = SYSTIMESTAMP WHERE FLOW_ID = :f", rows);
        return counts;
    }

    /** Everything stage 8 finds in a RUN, in the order each part needs the one before. Business rules of the RUN are there already. */
    static Map<String, Object> analyze(NamedParameterJdbcTemplate jdbc, String system, long be, Long fe) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("changeMeanings", ChangeMeaning.store(jdbc, system, be, fe));
        out.put("techniques", TestTechniques.store(jdbc, be));
        out.put("flowRisk", store(jdbc, system, be));
        return out;
    }

    /** Flow key → final risk in a RUN; empty when it was not assessed. */
    static Map<String, String> levels(NamedParameterJdbcTemplate jdbc, long be) {
        Map<String, String> m = new HashMap<>();
        jdbc.query("SELECT f.FLOW_KEY, r.FINAL_RISK FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = r.FLOW_ID WHERE r.RUN_ID = :be", Map.of("be", be), rs -> {
            m.put(rs.getString(1), rs.getString(2));
        });
        return m;
    }

    /** The screen RUN analyzed against a backend RUN, null when there is none. */
    static Long screensOf(NamedParameterJdbcTemplate jdbc, long be) {
        return jdbc.queryForObject("SELECT MAX(RUN_ID) FROM TB_ANALYSIS_RUN WHERE LINKED_RUN_ID = :be AND SOURCE_KIND = 'FRONTEND' AND STATUS = 'COMPLETED'", Map.of("be", be), Long.class);
    }

    static MapSqlParameterSource runs(long be, Long fe) {
        return new MapSqlParameterSource("be", be).addValue("fe", fe, Types.NUMERIC);
    }

}
