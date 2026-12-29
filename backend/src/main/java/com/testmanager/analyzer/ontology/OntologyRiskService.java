package com.testmanager.analyzer.ontology;

import java.sql.Types;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.ontology.OntologyGraph.Entity;
import com.testmanager.analyzer.ontology.OntologyGraph.Link;
import com.testmanager.analyzer.ontology.OntologyQueryService.Snapshot;

/**
 * Risk of the flows a change reached (CQ-17), design techniques a rule's test cases do not apply (CQ-16), and people deciding the two values
 * the analysis can only propose: how bad a failure of a flow is (ACT-12) and what a change means (D1-5).
 */
@Service
public class OntologyRiskService {

    private static final int MAX_ROWS = 1000;
    private static final int MAX_CHANGES = 500;
    static final String UNKNOWN = "UNKNOWN";
    static final String NONE = "NONE";
    /** What a person may say a change means (docs/ontology 리스크등급및변경유형관리방안 5.1); the rules find only the first four. */
    static final List<String> MEANINGS = List.of("THRESHOLD", "INPUT", "STATE", "EXTERNAL", "CONDITION", "DATA", NONE);

    /** level null: back to the proposal. version: as given with the flow. */
    public record ImpactDecision(String flow, String level, String reason, String version, Long snapshotId, String requestId) {
    }

    /** changes: keys as given by the list; meanings empty: back to what the rules found. */
    public record MeaningDecision(List<String> changes, List<String> meanings, String reason, Long snapshotId, String requestId) {
    }

    public record ValueApproval(List<Long> decisionIds, Boolean approve, String reason, String requestId) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyQueryService queries;
    private final OntologyActions actions;

    public OntologyRiskService(DataSource dataSource, OntologyQueryService queries, OntologyActions actions) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.queries = queries;
        this.actions = actions;
    }

    // ------------------------------------------------------------------ CQ-17

    /** The stored risk of a flow. score: complexity, null when the RUN was assessed before it was counted. */
    record Risk(String key, String name, String proposed, String reason, String impact, boolean confirmed, FlowRisk.Size size, Double score, int defects, int changes, String likelihood, String risk, String policies,
                String decidedOn, Long waiting, String decidedBy) {

        /** CONFIRMED by a person, DOCUMENT by the risk table workbook. */
        String impactBy() {
            return !confirmed ? "PROPOSED" : RiskSheetService.DOCUMENT.equals(decidedBy) ? "DOCUMENT" : "CONFIRMED";
        }

        /** A person confirmed the value when the analysis proposed another one than now. */
        boolean reviewRequired() {
            return confirmed && decidedOn != null && !decidedOn.equals(proposed);
        }

        String version() {
            return proposed + "|" + impact + "|" + (confirmed ? "CONFIRMED" : "PROPOSED");
        }
    }

    Map<String, Risk> risks(long be, String system, String flow) {
        Map<String, Risk> m = new LinkedHashMap<>();
        jdbc.query("SELECT f.FLOW_KEY, TRIM(NVL(f.HTTP_METHOD, f.ENTRY_TYPE) || ' ' || f.URL_PATH), r.IMPACT_PROPOSED, r.IMPACT_REASON, r.IMPACT_LEVEL, r.IMPACT_BY, r.BRANCH_CNT, r.GAP_CNT, r.DEFECT_CNT, r.CHANGE_CNT,"
                + " r.LIKELIHOOD, r.FINAL_RISK, r.POLICY_VERSIONS, d.PROPOSED_VALUE, w.DECISION_ID, r.METHOD_CNT, r.SQL_COMPLEXITY, r.SQL_CNT, r.WRITE_TABLE_CNT, r.COMPLEXITY_SCORE, d.DECIDED_BY FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = r.FLOW_ID"
                + " LEFT JOIN ONT_VALUE_DECISION d ON d.KIND = 'FLOW_IMPACT' AND d.STATUS = 'EFFECTIVE' AND d.TARGET_HASH = STANDARD_HASH(" + OntologyMapping.FLOW + ", 'SHA256')"
                + " LEFT JOIN ONT_VALUE_DECISION w ON w.KIND = 'FLOW_IMPACT' AND w.STATUS = 'REQUESTED' AND w.TARGET_HASH = STANDARD_HASH(" + OntologyMapping.FLOW + ", 'SHA256')"
                + " WHERE r.RUN_ID = :be AND (:f IS NULL OR f.FLOW_KEY = :f)", new MapSqlParameterSource("be", be).addValue("sys", system).addValue("f", flow, Types.VARCHAR), rs -> {
            double score = rs.getDouble(20);
            Double given = rs.wasNull() ? null : score;
            FlowRisk.Size size = new FlowRisk.Size(rs.getInt(7), rs.getInt(16), rs.getInt(17), rs.getInt(18), rs.getInt(19), rs.getInt(8));
            long w = rs.getLong(15);
            m.put(rs.getString(1), new Risk(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), "CONFIRMED".equals(rs.getString(6)), size, given, rs.getInt(9),
                    rs.getInt(10), rs.getString(11), rs.getString(12), rs.getString(13), rs.getString(14), w == 0 ? null : w, rs.getString(21)));
        });
        return m;
    }

    /** Why the likelihood is what it is: a defect, and the complexity with what gives it points. */
    static List<String> signs(Risk r, FlowRisk.Policy policy) {
        List<String> l = new ArrayList<>();
        if (r.defects() > 0) {
            l.add("종료되지 않은 결함 또는 최근 공식 결과 FAIL " + r.defects() + "건");
        }
        if (r.score() == null) {
            l.add("이전 기준으로 산정함 (분기 " + r.size().branches() + ", 판단 불가 호출 " + r.size().gaps() + "). 다시 산정하면 기능 복잡도로 바뀜");
            return l;
        }
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < policy.items().size(); i++) {
            FlowRisk.Item item = policy.items().get(i);
            int n = r.size().values().get(i);
            if (item.points(n) > 0) {
                parts.add(item.label() + " " + n);
            }
        }
        l.add("기능 복잡도 " + r.score() + "점" + (parts.isEmpty() ? "" : " (" + String.join(", ", parts) + ")"));
        return l;
    }

    /**
     * CQ-17: flows with their risk, the highest first.
     *
     * @param scope AFFECTED: the flows the changes of the snapshot reached (the question), ALL
     * @param level only this final risk
     */
    public Map<String, Object> riskFlows(String system, Long snapshotId, String scope, String level) {
        String sc = scope == null || scope.isBlank() ? "AFFECTED" : scope.toUpperCase(Locale.ROOT);
        if (!List.of("AFFECTED", "ALL").contains(sc) || level != null && !level.isBlank() && !List.of("H", "M", "L").contains(level)) {
            throw new AnalyzerException(ErrorCode.API_001, "scope는 AFFECTED 또는 ALL, level은 H, M, L 중 하나여야 합니다");
        }
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        Map<Long, Entity> affected = queries.affectedFlows(s, g);
        Map<String, Risk> risks = risks(s.be(), system, null);
        FlowRisk.Policy policy = FlowRisk.Policy.read(jdbc, system);
        Map<String, Map<String, Integer>> meanings = meaningsByFlow(s);
        Map<String, Integer> counts = new TreeMap<>(Map.of("H", 0, "M", 0, "L", 0));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Risk r : risks.values()) {
            Entity flow = g.byKey.get("flow:" + system + ":" + r.key());
            Entity found = flow == null ? null : affected.get(flow.id());
            if ("AFFECTED".equals(sc) && found == null) {
                continue;
            }
            counts.merge(r.risk(), 1, Integer::sum);
            if (level != null && !level.isBlank() && !level.equals(r.risk())) {
                continue;
            }
            Map<String, Object> m = flowRow(r, policy);
            m.put("name", flow == null ? r.name() : flow.name());
            m.put("level", found == null ? null : found.text("level"));
            m.put("confidence", found == null ? null : found.text("confidence"));
            m.put("candidate", found != null && "LOW".equals(found.text("confidence")));
            m.put("meanings", meanings.getOrDefault(r.key(), Map.of()));
            m.put("testCases", flow == null ? 0 : OntologyTraceService.testCases(g, flow.id()).size());
            rows.add(m);
        }
        rows.sort(Comparator.comparing((Map<String, Object> m) -> "HML".indexOf((String) m.get("risk"))).thenComparing(m -> m.get("level") == null ? "Z" : (String) m.get("level"))
                .thenComparing(m -> "HML".indexOf((String) m.get("impact"))).thenComparing(m -> (String) m.get("key")));
        Map<String, Object> out = OntologyQueryService.answer(s, "CQ-17");
        out.put("answer", OntologyTraceService.found(counts.get("H") > 0, risks.isEmpty()));
        out.put("ruleId", "INF-RSK-03");
        out.put("assessed", !risks.isEmpty());
        out.put("policies", risks.isEmpty() ? null : JsonUtil.parse(risks.values().iterator().next().policies()));
        out.put("scope", sc);
        out.put("affected", affected.size());
        out.put("counts", counts);
        out.put("reviewRequired", rows.stream().filter(m -> Boolean.TRUE.equals(m.get("reviewRequired"))).count());
        out.put("total", rows.size());
        out.put("flows", new ArrayList<>(rows.subList(0, Math.min(MAX_ROWS, rows.size()))));
        return out;
    }

    private static Map<String, Object> flowRow(Risk r, FlowRisk.Policy policy) {
        return row("key", r.key(), "name", r.name(), "risk", r.risk(), "impact", r.impact(), "impactBy", r.impactBy(), "impactProposed", r.proposed(), "impactReason", r.reason(),
                "likelihood", r.likelihood(), "complexity", r.score(), "changeCount", r.changes(), "likelihoodReasons", signs(r, policy), "reviewRequired", r.reviewRequired(), "waiting", r.waiting() != null, "version", r.version());
    }

    /** One flow: its risk, the changes inside and what was decided on it. */
    public Map<String, Object> flow(String system, Long snapshotId, String key) {
        Snapshot s = queries.snapshot(system, snapshotId);
        Risk r = risks(s.be(), system, key).get(key);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.API_004, "리스크를 산정한 흐름이 아닙니다: " + key);
        }
        Map<String, Object> out = OntologyQueryService.answer(s, "CQ-17");
        out.putAll(flowRow(r, FlowRisk.Policy.read(jdbc, system)));
        out.put("changes", changeRows(s, "c.CHG_ID IN (SELECT x.CHG_ID FROM TB_FLOW_CHANGE x JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = x.FLOW_ID WHERE x.RUN_ID = :be AND f.FLOW_KEY = :f)", Map.of("f", key), MAX_ROWS));
        out.put("decisions", decisions("d.TARGET_HASH = STANDARD_HASH('flow:' || :s || ':' || :f, 'SHA256') AND d.KIND = 'FLOW_IMPACT'", new MapSqlParameterSource("s", system).addValue("f", key), 50));
        out.put("decisionsEnabled", actions.decisionsEnabled());
        return out;
    }

    // ------------------------------------------------------------------ what the changes mean

    private static final String PROPOSED = "NVL((SELECT LISTAGG(m.MEANING, ',') WITHIN GROUP (ORDER BY m.MEANING) FROM TB_CHANGE_MEANING m WHERE m.CHG_ID = c.CHG_ID), '" + UNKNOWN + "')";
    private static final String DECIDED = " LEFT JOIN ONT_VALUE_DECISION d ON d.KIND = 'CHANGE_MEANING' AND d.STATUS = 'EFFECTIVE' AND d.TARGET_HASH = STANDARD_HASH(" + OntologyMapping.CHANGE + ", 'SHA256')";

    /** Flow key → meaning → number of changes inside the flow. */
    private Map<String, Map<String, Integer>> meaningsByFlow(Snapshot s) {
        Map<String, Map<String, Integer>> m = new HashMap<>();
        jdbc.query("SELECT f.FLOW_KEY, NVL(d.DECIDED_VALUE, " + PROPOSED + ") FROM TB_FLOW_CHANGE x JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = x.FLOW_ID JOIN TB_CHG_ITEM c ON c.CHG_ID = x.CHG_ID" + DECIDED
                + " WHERE x.RUN_ID = :be", new MapSqlParameterSource("be", s.be()).addValue("sys", s.system()), rs -> {
            for (String v : rs.getString(2).split(",")) {
                m.computeIfAbsent(rs.getString(1), k -> new TreeMap<>()).merge(v, 1, Integer::sum);
            }
        });
        return m;
    }

    private List<Map<String, Object>> changeRows(Snapshot s, String where, Map<String, Object> params, int limit) {
        MapSqlParameterSource p = FlowRisk.runs(s.be(), s.fe()).addValue("sys", s.system()).addValues(params).addValue("n", limit);
        return jdbc.query("SELECT " + OntologyMapping.CHANGE + ", c.OBJ_NAME, c.DOMAIN, c.OBJ_TYPE, c.CHANGE_TYPE, c.FILE_PATH, c.LINE_FROM, SUBSTR(c.DETAIL, 1, 300), " + PROPOSED
                + ", (SELECT LISTAGG(m.RULE_ID || ' ' || SUBSTR(m.REASON, 1, 250), CHR(10)) WITHIN GROUP (ORDER BY m.MEANING) FROM TB_CHANGE_MEANING m WHERE m.CHG_ID = c.CHG_ID), d.DECIDED_VALUE, d.PROPOSED_VALUE, d.DECIDED_BY,"
                + " (SELECT COUNT(*) FROM ONT_VALUE_DECISION w WHERE w.KIND = 'CHANGE_MEANING' AND w.STATUS = 'REQUESTED' AND w.TARGET_HASH = STANDARD_HASH(" + OntologyMapping.CHANGE + ", 'SHA256')),"
                + " (SELECT COUNT(*) FROM TB_FLOW_CHANGE x WHERE x.CHG_ID = c.CHG_ID) FROM TB_CHG_ITEM c" + DECIDED + " WHERE c.CHANGE_ORIGIN = 'SOURCE' AND c.RUN_ID IN (:be, :fe) AND " + where
                + " ORDER BY 15 DESC, c.CHG_ID FETCH FIRST :n ROWS ONLY", p, (rs, i) -> {
            String decided = rs.getString(11);
            return row("key", rs.getString(1), "name", rs.getString(2), "domain", rs.getString(3), "objType", rs.getString(4), "changeType", rs.getString(5), "file", rs.getString(6),
                    "line", rs.getObject(7) == null ? null : rs.getInt(7), "detail", rs.getString(8), "meanings", List.of((decided == null ? rs.getString(9) : decided).split(",")),
                    "proposed", List.of(rs.getString(9).split(",")), "why", rs.getString(10), "decidedBy", decided == null ? null : rs.getString(13),
                    "reviewRequired", decided != null && !rs.getString(9).equals(rs.getString(12)), "waiting", rs.getInt(14) > 0, "flows", rs.getInt(15));
        });
    }

    /** The changes of the snapshot with what they mean, those in the most flows first. meaning: only this one (UNKNOWN: 분류 불가). objType: METHOD, SQL, …. */
    public Map<String, Object> changes(String system, Long snapshotId, String meaning, String objType, int limit) {
        Snapshot s = queries.snapshot(system, snapshotId);
        if (meaning != null && !meaning.isBlank() && !MEANINGS.contains(meaning) && !UNKNOWN.equals(meaning)) {
            throw new AnalyzerException(ErrorCode.API_001, "meaning은 " + MEANINGS + " 또는 " + UNKNOWN);
        }
        String value = "NVL(d.DECIDED_VALUE, " + PROPOSED + ")";
        MapSqlParameterSource p = FlowRisk.runs(s.be(), s.fe()).addValue("sys", system);
        Map<String, Integer> counts = new TreeMap<>();
        Map<String, Integer> types = new TreeMap<>();
        // a changed file or class says again what its methods say
        String shown = "c.OBJ_TYPE NOT IN ('FILE', 'CLASS')";
        jdbc.query("SELECT V, T, COUNT(*) FROM (SELECT " + value + " AS V, c.OBJ_TYPE AS T FROM TB_CHG_ITEM c" + DECIDED + " WHERE c.CHANGE_ORIGIN = 'SOURCE' AND c.RUN_ID IN (:be, :fe) AND " + shown + ") GROUP BY V, T", p, rs -> {
            for (String v : rs.getString(1).split(",")) {
                counts.merge(v, rs.getInt(3), Integer::sum);
            }
            types.merge(rs.getString(2), rs.getInt(3), Integer::sum);
        });
        Map<String, Object> q = new HashMap<>();
        String where = shown;
        if (meaning != null && !meaning.isBlank()) {
            where += " AND ',' || " + value + " || ',' LIKE '%,' || :m || ',%'";
            q.put("m", meaning);
        }
        if (objType != null && !objType.isBlank()) {
            where += " AND c.OBJ_TYPE = :t";
            q.put("t", objType);
        }
        Map<String, Object> out = OntologyQueryService.answer(s, "CHANGE_MEANING");
        out.put("assessed", assessed(s.be()));
        out.put("decisionsEnabled", actions.decisionsEnabled());
        out.put("counts", counts);
        out.put("types", types);
        out.put("total", types.values().stream().mapToInt(Integer::intValue).sum());
        out.put("changes", changeRows(s, where, q, Math.max(1, Math.min(MAX_CHANGES, limit))));
        return out;
    }

    private boolean assessed(long be) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM TB_FLOW_RISK WHERE RUN_ID = :be", Map.of("be", be), Long.class) > 0;
    }

    /** Finds rules, meanings, techniques and risks of the RUNs of an earlier snapshot, loaded before they were kept. What people decided stays. */
    public Map<String, Object> assess(String system, Long snapshotId, String reason, String requestId, String user) {
        Snapshot s = queries.snapshot(system, snapshotId);
        return actions.run(new OntologyActions.Request("ACT-12", "ASSESS", system, user, requestId, List.of("RUN " + s.be()), row("snapshotId", s.id(), "reason", reason), reason), () -> {
            Map<String, Object> out = row("snapshotId", s.id(), "beRunId", s.be());
            if (jdbc.queryForObject("SELECT COUNT(*) FROM TB_BUSINESS_RULE WHERE RUN_ID = :be", Map.of("be", s.be()), Long.class) == 0) {
                out.put("businessRules", BusinessRules.store(jdbc, system, s.be(), s.fe()));
            }
            out.putAll(FlowRisk.analyze(jdbc, system, s.be(), s.fe()));
            return out;
        });
    }

    // ------------------------------------------------------------------ CQ-16

    /**
     * CQ-16 (INF-TEC-05): rules whose test cases do not apply a technique the rule needs.
     *
     * @param scope   TESTED: only flows that have a test case, AFFECTED: only flows the changes reached, ALL
     * @param options with the inputs that only sort or page a list
     */
    public Map<String, Object> missingTechniques(String system, Long snapshotId, String scope, boolean options) {
        String sc = scope == null || scope.isBlank() ? "TESTED" : scope.toUpperCase(Locale.ROOT);
        if (!List.of("ALL", "TESTED", "AFFECTED").contains(sc)) {
            throw new AnalyzerException(ErrorCode.API_001, "scope는 ALL, TESTED, AFFECTED 중 하나여야 합니다");
        }
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        Map<String, Set<Integer>> edges = new HashMap<>();
        jdbc.query("SELECT f.FLOW_KEY || '|' || b.PARAM_PATH || '|' || b.OP || '|' || b.RULE_VALUE, x.EDGE FROM TB_BUSINESS_RULE_TC x JOIN TB_BUSINESS_RULE b ON b.RUN_ID = x.RUN_ID AND b.RULE_SEQ = x.RULE_SEQ"
                + " JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = b.FLOW_ID JOIN TEST_CASE_SPEC t ON t.TC_ID = x.TC_ID AND t.STATUS <> 'RETIRED' WHERE x.RUN_ID = :be AND x.EDGE IS NOT NULL", Map.of("be", s.be()), rs -> {
            edges.computeIfAbsent(rs.getString(1), k -> new TreeSet<>()).add(rs.getInt(2));
        });
        Map<String, String> risk = FlowRisk.levels(jdbc, s.be());
        Map<String, Integer> strength = new HashMap<>(Map.of("H", 3, "M", 2, "L", 2));
        List<String> version = new ArrayList<>();
        jdbc.query("SELECT VERSION, JSON_SERIALIZE(DEFINITION_JSON RETURNING CLOB) FROM ONT_RULE_VERSION WHERE RULE_ID = 'POL-TEC-01' AND STATUS = 'ACTIVE'", Map.of(), rs -> {
            version.add(rs.getString(1));
            if (JsonUtil.toMap(rs.getString(2)).get("strength") instanceof Map<?, ?> m) {
                m.forEach((k, v) -> strength.put(String.valueOf(k), ((Number) v).intValue()));
            }
        });
        Map<String, Object> out = OntologyQueryService.answer(s, "CQ-16");
        out.put("ruleId", "INF-TEC-05");
        out.put("strengthPolicy", row("ruleId", "POL-TEC-01", "version", version.isEmpty() ? null : version.get(0), "strength", new TreeMap<>(strength)));
        out.put("scope", sc);
        out.putAll(missingTechniques(g, queries.affectedFlows(s, g), sc, options, edges, risk, strength));
        Map<String, String[]> why = new HashMap<>();
        jdbc.query("SELECT f.FLOW_KEY || '|' || b.PARAM_PATH || '|' || b.OP || '|' || b.RULE_VALUE || '|' || t.TECHNIQUE, t.RULE_ID, t.REASON, b.RULE_TEXT FROM TB_RULE_TECHNIQUE t"
                + " JOIN TB_BUSINESS_RULE b ON b.RUN_ID = t.RUN_ID AND b.RULE_SEQ = t.RULE_SEQ JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = b.FLOW_ID WHERE t.RUN_ID = :be", Map.of("be", s.be()), rs -> {
            why.put(rs.getString(1), new String[] {rs.getString(2), rs.getString(3), rs.getString(4)});
        });
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) out.get("rules");
        rows.forEach(r -> {
            String[] w = why.get(r.get("key") + "|" + r.get("technique"));
            r.put("needRuleId", w == null ? null : w[0]);
            r.put("reason", w == null ? null : w[1]);
            r.put("text", w == null ? null : w[2]);
        });
        return out;
    }

    /**
     * status: NO_TEST (no test case gives the input a value), MISSING, WEAK (fewer values at the limit than the risk of the flow asks for),
     * UNKNOWN (written by a person: the technique is known only when somebody says so).
     *
     * @param edges rule → places at its limit the test cases have (-1, 0, 1)
     */
    static Map<String, Object> missingTechniques(OntologyGraph g, Map<Long, Entity> affected, String scope, boolean options, Map<String, Set<Integer>> edges, Map<String, String> risk, Map<String, Integer> strength) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Map<String, Integer>> byTechnique = new LinkedHashMap<>();
        TestTechniques.NAMES.keySet().forEach(t -> byTechnique.put(t, new TreeMap<>()));
        int leftOut = 0;
        boolean loaded = false;
        for (Entity r : g.of("BusinessRule")) {
            List<Link> on = g.out("governsFlow", r.id());
            List<Link> needs = g.out("requiresTechnique", r.id());
            if (on.isEmpty() || needs.isEmpty()) {
                continue;
            }
            loaded = true;
            Entity flow = g.entities.get(on.get(0).other());
            if ("TESTED".equals(scope) && OntologyTraceService.testCases(g, flow.id()).isEmpty() || "AFFECTED".equals(scope) && !affected.containsKey(flow.id())) {
                continue;
            }
            if (!options && r.flag("listOption")) {
                leftOut++;
                continue;
            }
            List<Entity> tcs = g.in("exercisesRule", r.id()).stream().map(l -> g.entities.get(l.other())).filter(t -> !"RETIRED".equals(t.text("status"))).distinct().toList();
            String level = risk.get(flow.natural());
            int need = strength.getOrDefault(level == null ? "L" : level, 2);
            for (Link n : needs) {
                String technique = g.entities.get(n.other()).natural();
                List<String> by = new ArrayList<>();
                boolean sure = false;
                boolean told = true;
                for (Entity t : tcs) {
                    List<Link> applies = g.out("appliesTechnique", t.id());
                    told &= !applies.isEmpty() || !"USER".equals(t.text("source"));
                    for (Link a : applies) {
                        if (a.other() == n.other() && ("-".equals(a.qualifier()) || a.qualifier().equals(r.text("path")))) {
                            by.add(t.natural());
                            sure |= "CONFIRMED".equals(a.status());
                        }
                    }
                }
                int have = "BVA".equals(technique) ? edges.getOrDefault(r.natural(), Set.of()).size() : 0;
                String status = tcs.isEmpty() ? "NO_TEST" : sure ? "APPLIED"
                        : "BVA".equals(technique) && have > 0 ? have >= need ? "APPLIED" : "WEAK"
                        : !by.isEmpty() ? "BVA".equals(technique) ? "WEAK" : "APPLIED" : told ? "MISSING" : UNKNOWN;
                byTechnique.computeIfAbsent(technique, k -> new TreeMap<>()).merge(status, 1, Integer::sum);
                if ("APPLIED".equals(status)) {
                    continue;
                }
                Entity found = affected.get(flow.id());
                rows.add(row("key", r.natural(), "name", r.name(), "technique", technique, "techniqueName", TestTechniques.NAMES.get(technique), "status", status, "strength", "BVA".equals(technique) ? have : null,
                        "needed", "BVA".equals(technique) ? need : null, "flow", flow.name(), "flowKey", flow.natural(), "risk", level, "level", found == null ? null : found.text("level"),
                        "testCases", tcs.stream().map(Entity::natural).limit(20).toList(), "file", r.text("filePath"), "line", r.number("line")));
            }
        }
        // a flow with test cases first: there one more case closes the gap
        rows.sort(Comparator.comparing((Map<String, Object> m) -> "NO_TEST".equals(m.get("status"))).thenComparing(m -> m.get("risk") == null ? 3 : "HML".indexOf((String) m.get("risk")))
                .thenComparing(m -> (String) m.get("key")).thenComparing(m -> (String) m.get("technique")));
        boolean unknown = !loaded || rows.stream().anyMatch(m -> UNKNOWN.equals(m.get("status")));
        return row("answer", OntologyTraceService.found(rows.stream().anyMatch(m -> !UNKNOWN.equals(m.get("status"))), unknown), "loaded", loaded, "techniques", byTechnique, "listOptions", leftOut, "total", rows.size(),
                "rules", new ArrayList<>(rows.subList(0, Math.min(MAX_ROWS, rows.size()))));
    }

    // ------------------------------------------------------------------ ACT-12: how bad a failure is

    /** Whether a value below another one was chosen. */
    static boolean lower(String to, String from) {
        return "HML".indexOf(to) > "HML".indexOf(from);
    }

    /** Confirms or changes how bad a failure of the flow is. Below the proposal or the value confirmed before it waits for a second person. */
    public Map<String, Object> decideImpact(String system, ImpactDecision b, String user) {
        return actions.run(new OntologyActions.Request("ACT-12", "SET_IMPACT", system, user, b.requestId(), List.of("flow:" + system + ":" + b.flow()),
                row("flow", b.flow(), "level", b.level(), "reason", b.reason(), "version", b.version(), "snapshotId", b.snapshotId()), b.reason()), () -> {
            actions.requireDecisions();
            Snapshot s = queries.snapshot(system, b.snapshotId());
            Risk r = b.flow() == null ? null : risks(s.be(), system, b.flow()).get(b.flow());
            if (r == null) {
                throw new AnalyzerException(ErrorCode.API_004, "리스크를 산정한 흐름이 아닙니다: " + b.flow());
            }
            if (b.level() != null && !List.of("H", "M", "L").contains(b.level())) {
                throw new AnalyzerException(ErrorCode.API_001, "영향도는 H, M, L 중 하나이거나, 제안값으로 되돌리려면 비웁니다");
            }
            if (!r.version().equals(b.version())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "조회한 뒤에 영향도가 바뀌었거나 version이 없습니다. 다시 조회해 확인하세요");
            }
            if ("DOCUMENT".equals(r.impactBy())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "이 흐름의 영향도는 리스크 기준표 문서에서 정합니다. 시스템 관리의 리스크 기준표에서 문서를 고쳐 적용하세요");
            }
            if (r.waiting() != null) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리는 요청이 있습니다. 먼저 승인하거나 철회하세요");
            }
            if (b.level() == null && !r.confirmed()) {
                throw new AnalyzerException(ErrorCode.ONT_002, "확정한 영향도가 없어 되돌릴 것이 없습니다");
            }
            String to = b.level() == null ? r.proposed() : b.level();
            boolean approval = lower(to, r.proposed()) || lower(to, r.impact());
            long id = insert(system, "FLOW_IMPACT", "flow:" + system + ":" + b.flow(), b.level(), r.proposed(), approval, b.reason(), s.id(), user);
            if (!approval) {
                assessFrom(system, s.be());
            }
            Risk now = risks(s.be(), system, b.flow()).get(b.flow());
            return row("decisionId", id, "snapshotId", s.id(), "decisionStatus", approval ? "REQUESTED" : "EFFECTIVE", "impact", now.impact(), "risk", now.risk(), "message",
                    approval ? "영향도를 낮추는 결정이라 다른 사람의 승인이 필요합니다. 승인 전까지 지금 값을 그대로 씁니다" : null);
        });
    }

    // ------------------------------------------------------------------ D1-5: what a change means

    /** Says what changes mean. That the behaviour stays the same waits for a second person: the change no longer counts as one inside its flows. */
    public Map<String, Object> decideMeaning(String system, MeaningDecision b, String user) {
        List<String> keys = b.changes() == null ? List.of() : b.changes().stream().distinct().toList();
        List<String> shown = new ArrayList<>(keys.subList(0, Math.min(20, keys.size())));
        return actions.run(new OntologyActions.Request("ACT-13", "SET_MEANING", system, user, b.requestId(), shown,
                row("changes", keys, "meanings", b.meanings(), "reason", b.reason(), "snapshotId", b.snapshotId()), b.reason()), () -> {
            actions.requireDecisions();
            if (keys.isEmpty() || keys.size() > MAX_CHANGES) {
                throw new AnalyzerException(ErrorCode.API_001, "변경은 1건 이상 " + MAX_CHANGES + "건 이하여야 합니다");
            }
            String value = value(b.meanings());
            Snapshot s = queries.snapshot(system, b.snapshotId());
            Map<String, String> proposed = proposed(s, keys);
            if (proposed.size() != keys.size()) {
                throw new AnalyzerException(ErrorCode.API_004, "이 스냅샷에 없는 변경이 있습니다. 다시 조회해 확인하세요");
            }
            boolean approval = NONE.equals(value);
            List<Long> ids = new ArrayList<>();
            for (String k : keys) {
                if (jdbc.queryForObject("SELECT COUNT(*) FROM ONT_VALUE_DECISION WHERE KIND = 'CHANGE_MEANING' AND STATUS = 'REQUESTED' AND TARGET_HASH = STANDARD_HASH(CAST(:k AS VARCHAR2(4000)), 'SHA256')", Map.of("k", k),
                        Long.class) > 0) {
                    throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리는 변경이 있습니다. 먼저 승인하거나 철회하세요: " + k);
                }
                ids.add(insert(system, "CHANGE_MEANING", k, value, proposed.get(k), approval, b.reason(), s.id(), user));
            }
            if (!approval) {
                assessFrom(system, s.be());
            }
            return row("decisionIds", ids, "snapshotId", s.id(), "decisionStatus", approval ? "REQUESTED" : "EFFECTIVE", "message",
                    approval ? "동작 변화 없음은 다른 사람의 승인이 필요합니다. 승인 전까지 지금 유형을 그대로 씁니다" : null);
        });
    }

    /** The meanings as one stored value: null for none given; nothing goes together with NONE. */
    static String value(Collection<String> meanings) {
        Set<String> m = meanings == null ? Set.of() : new TreeSet<>(meanings);
        if (!MEANINGS.containsAll(m)) {
            throw new AnalyzerException(ErrorCode.API_001, "의미 유형은 " + MEANINGS + " 중에서 고릅니다");
        }
        if (m.contains(NONE) && m.size() > 1) {
            throw new AnalyzerException(ErrorCode.API_001, "동작 변화 없음은 다른 유형과 함께 고를 수 없습니다");
        }
        return m.isEmpty() ? null : String.join(",", m);
    }

    private Map<String, String> proposed(Snapshot s, List<String> keys) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < keys.size(); i += 500) {
            jdbc.query("SELECT K, V FROM (SELECT " + OntologyMapping.CHANGE + " AS K, " + PROPOSED + " AS V FROM TB_CHG_ITEM c WHERE c.CHANGE_ORIGIN = 'SOURCE' AND c.RUN_ID IN (:be, :fe)) WHERE K IN (:k)",
                    FlowRisk.runs(s.be(), s.fe()).addValue("sys", s.system()).addValue("k", keys.subList(i, Math.min(keys.size(), i + 500))), rs -> {
                m.put(rs.getString(1), rs.getString(2));
            });
        }
        return m;
    }

    // ------------------------------------------------------------------ both kinds

    long insert(String system, String kind, String key, String value, String proposed, boolean approval, String reason, long snapshot, String user) {
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("kind", kind).addValue("key", key).addValue("v", value, Types.VARCHAR).addValue("prop", proposed)
                .addValue("st", approval ? "REQUESTED" : "EFFECTIVE").addValue("why", reason).addValue("snap", snapshot).addValue("u", user.strip());
        if (!approval) {
            supersede(kind, key);
        }
        long id = jdbc.queryForObject("SELECT SEQ_ONT_VALUE_DECISION.NEXTVAL FROM DUAL", Map.of(), Long.class);
        jdbc.update("INSERT INTO ONT_VALUE_DECISION (DECISION_ID, SYSTEM_CODE, KIND, TARGET_KEY, TARGET_HASH, DECIDED_VALUE, PROPOSED_VALUE, STATUS, REASON, SNAPSHOT_ID, DECIDED_BY)"
                + " VALUES (:id, :sys, :kind, :key, STANDARD_HASH(CAST(:key AS VARCHAR2(4000)), 'SHA256'), :v, :prop, :st, :why, :snap, :u)", p.addValue("id", id));
        return id;
    }

    void supersede(String kind, String key) {
        jdbc.update("UPDATE ONT_VALUE_DECISION SET STATUS = 'SUPERSEDED' WHERE KIND = :kind AND STATUS = 'EFFECTIVE' AND TARGET_HASH = STANDARD_HASH(CAST(:key AS VARCHAR2(4000)), 'SHA256')",
                Map.of("kind", kind, "key", key));
    }

    /** The risks of this RUN and the later ones follow the decision; earlier ones keep what was known then. */
    private void assessFrom(String system, long be) {
        FlowRisk.Policy policy = FlowRisk.Policy.read(jdbc, system);
        jdbc.queryForList("SELECT DISTINCT r.RUN_ID FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_RUN a ON a.RUN_ID = r.RUN_ID WHERE a.PROJECT_CODE = :s AND r.RUN_ID >= :be ORDER BY 1",
                new MapSqlParameterSource("s", system).addValue("be", be), Long.class).forEach(run -> FlowRisk.assess(jdbc, system, run, policy));
    }

    /** Approves or denies waiting decisions; by who asked, they can only be withdrawn. All of the list or none. */
    public Map<String, Object> approve(String system, ValueApproval b, String user) {
        boolean approve = Boolean.TRUE.equals(b.approve());
        List<Long> ids = b.decisionIds() == null ? List.of() : b.decisionIds().stream().distinct().toList();
        if (ids.isEmpty() || ids.size() > MAX_CHANGES) {
            throw new AnalyzerException(ErrorCode.API_001, "결정은 1건 이상 " + MAX_CHANGES + "건 이하여야 합니다");
        }
        List<Map<String, Object>> found = decisions("d.SYSTEM_CODE = :s AND d.DECISION_ID IN (:ids)", new MapSqlParameterSource("s", system).addValue("ids", ids), MAX_CHANGES);
        String act = !found.isEmpty() && found.stream().allMatch(d -> "CHANGE_MEANING".equals(d.get("kind"))) ? "ACT-13" : "ACT-12";
        return actions.run(new OntologyActions.Request(act, approve ? "APPROVE_VALUE" : "DENY_VALUE", system, user, b.requestId(), ids.stream().map(i -> "valueDecision:" + i).toList(),
                row("decisionIds", ids, "approve", approve, "reason", b.reason()), b.reason()), () -> {
            actions.requireDecisions();
            List<Map<String, Object>> now = decisions("d.SYSTEM_CODE = :s AND d.DECISION_ID IN (:ids)", new MapSqlParameterSource("s", system).addValue("ids", ids), MAX_CHANGES);
            if (now.size() != ids.size()) {
                throw new AnalyzerException(ErrorCode.API_004, "없는 결정이 있습니다. 다시 조회해 확인하세요");
            }
            if (now.stream().anyMatch(d -> !"REQUESTED".equals(d.get("status")))) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리지 않는 결정이 있습니다. 다시 조회해 확인하세요");
            }
            if (approve && now.stream().anyMatch(d -> OntologyActions.same(user, (String) d.get("decidedBy")))) {
                throw new AnalyzerException(ErrorCode.ONT_003, "자기가 요청한 결정은 스스로 승인할 수 없습니다");
            }
            int expired = 0;
            Set<Long> snapshots = new LinkedHashSet<>();
            Map<Object, List<String>> asked = new LinkedHashMap<>(); // snapshot → changes, looked up together
            now.stream().filter(d -> "CHANGE_MEANING".equals(d.get("kind"))).forEach(d -> asked.computeIfAbsent(d.get("snapshotId"), k -> new ArrayList<>()).add((String) d.get("target")));
            Map<Object, Map<String, String>> meanings = new HashMap<>();
            asked.forEach((id, keys) -> meanings.put(id, approve ? proposed(queries.snapshot(system, (Long) id), keys) : Map.of()));
            for (Map<String, Object> d : now) {
                String kind = (String) d.get("kind");
                String key = (String) d.get("target");
                Snapshot s = queries.snapshot(system, (Long) d.get("snapshotId"));
                String to = !approve ? OntologyActions.same(user, (String) d.get("decidedBy")) ? "WITHDRAWN" : "DENIED"
                        : java.util.Objects.equals("CHANGE_MEANING".equals(kind) ? meanings.get(d.get("snapshotId")).get(key) : impactProposal(s, key), d.get("proposed")) ? "EFFECTIVE" : "EXPIRED";
                if ("EFFECTIVE".equals(to)) {
                    supersede(kind, key);
                    snapshots.add(s.be());
                }
                expired += "EXPIRED".equals(to) ? 1 : 0;
                jdbc.update("UPDATE ONT_VALUE_DECISION SET STATUS = :to, APPROVED_BY = :u, APPROVED_AT = SYSTIMESTAMP, APPROVAL_REASON = :why WHERE DECISION_ID = :d",
                        new MapSqlParameterSource("to", to).addValue("u", user.strip()).addValue("why", b.reason()).addValue("d", d.get("decisionId")));
            }
            snapshots.stream().min(Long::compare).ifPresent(be -> assessFrom(system, be));
            return row("decisionIds", ids, "approved", approve ? ids.size() - expired : 0, "expired", expired, "approvedBy", approve && expired < ids.size() ? user : null, "message",
                    expired > 0 ? "요청한 뒤에 분석이 제안한 값이 바뀐 " + expired + "건은 적용하지 않았습니다. 다시 확인해 요청하세요" : null);
        });
    }

    /** What the analysis proposes now, null when it no longer has the flow. */
    private String impactProposal(Snapshot s, String key) {
        String flow = key.substring(("flow:" + s.system() + ":").length());
        Risk r = risks(s.be(), s.system(), flow).get(flow);
        return r == null ? null : r.proposed();
    }

    /** Decisions on values, the latest first. */
    public List<Map<String, Object>> decisions(String system, String status, int limit) {
        return decisions("d.SYSTEM_CODE = :s AND (:st IS NULL OR d.STATUS = :st)", new MapSqlParameterSource("s", system).addValue("st", status, Types.VARCHAR), Math.max(1, Math.min(MAX_CHANGES, limit)));
    }

    private List<Map<String, Object>> decisions(String where, MapSqlParameterSource p, int limit) {
        return jdbc.query("SELECT d.DECISION_ID, d.KIND, d.TARGET_KEY, d.DECIDED_VALUE, d.PROPOSED_VALUE, d.STATUS, d.REASON, d.SNAPSHOT_ID, d.DECIDED_BY, TO_CHAR(d.DECIDED_AT, 'YYYY-MM-DD HH24:MI:SS'), d.APPROVED_BY,"
                + " TO_CHAR(d.APPROVED_AT, 'YYYY-MM-DD HH24:MI:SS'), d.APPROVAL_REASON FROM ONT_VALUE_DECISION d WHERE " + where + " ORDER BY d.DECISION_ID DESC FETCH FIRST :n ROWS ONLY", p.addValue("n", limit),
                (rs, i) -> row("decisionId", rs.getLong(1), "kind", rs.getString(2), "target", rs.getString(3), "value", rs.getString(4), "proposed", rs.getString(5), "status", rs.getString(6), "reason", rs.getString(7),
                        "snapshotId", rs.getLong(8), "decidedBy", rs.getString(9), "decidedAt", rs.getString(10), "approvedBy", rs.getString(11), "approvedAt", rs.getString(12), "approvalReason", rs.getString(13)));
    }

    private static Map<String, Object> row(Object... kv) {
        return OntologyQueryService.row(kv);
    }
}
