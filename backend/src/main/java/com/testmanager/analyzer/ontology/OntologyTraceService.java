package com.testmanager.analyzer.ontology;

import static com.testmanager.analyzer.ontology.OntologyQueryService.UNKNOWN;
import static com.testmanager.analyzer.ontology.OntologyQueryService.answer;
import static com.testmanager.analyzer.ontology.OntologyQueryService.conclusion;
import static com.testmanager.analyzer.ontology.OntologyQueryService.row;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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
 * The second competency questions (docs/ontology 01, 4장: CQ-03, 04, 09, 10, 11, 12). Which things hang together is asked of the ontology; the
 * text of a rule, the data a test case picks and the review of a broken call are read from the tables they are kept in (05, 6장).
 */
@Service
public class OntologyTraceService {

    static final String FOUND = "있음";
    static final String NONE = "없음 확인";
    /** Rows of a list; the counts are always of all of them. */
    private static final int MAX_ROWS = 300;

    private final OntologyQueryService queries;
    private final NamedParameterJdbcTemplate jdbc;

    public OntologyTraceService(DataSource dataSource, OntologyQueryService queries) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.queries = queries;
    }

    /** As {@link OntologyQueryService#conclusion}: something found for sure, only possibly or with something unknown, nothing. */
    static String found(boolean sure, boolean unknown) {
        return sure ? FOUND : unknown ? UNKNOWN : NONE;
    }

    // ------------------------------------------------------------------ CQ-03: who reads what is written here

    /** Columns of one table by statement. */
    record Columns(Map<Long, Set<String>> written, Map<Long, Set<String>> read) {
    }

    /** CQ-03: the functions whose result may differ when what is written to the table changes; sql: only this statement changes. */
    public Map<String, Object> tableReaders(String system, Long snapshotId, String table, String sql) {
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        String name = table.toUpperCase(Locale.ROOT);
        List<Entity> tables = g.of("DbTable").stream().filter(t -> t.natural().equals(name) || t.name().equals(name)).toList();
        if (tables.size() != 1) {
            throw new AnalyzerException(tables.isEmpty() ? ErrorCode.API_004 : ErrorCode.API_001,
                    tables.isEmpty() ? "스냅샷 " + s.id() + "에 없는 테이블: " + table : "이름이 같은 테이블이 여럿입니다. 소유자까지 적으세요: " + tables.stream().map(Entity::natural).toList());
        }
        Entity t = tables.get(0);
        Entity only = sql == null || sql.isBlank() ? null : g.byKey.get("sql:" + system + ":" + sql);
        if (sql != null && !sql.isBlank() && (only == null || g.out("writesTable", only.id()).stream().noneMatch(l -> l.other() == t.id()))) {
            throw new AnalyzerException(ErrorCode.API_004, "이 테이블에 쓰는 SQL이 아닙니다: " + sql);
        }
        Columns c = new Columns(new HashMap<>(), new HashMap<>());
        jdbc.query("SELECT r.SOURCE_ID, r.REL_NAME, e.ENTITY_KEY FROM ONT_RELATION r JOIN ONT_ENTITY e ON e.ENTITY_ID = r.TARGET_ID JOIN ONT_RELATION h ON h.TARGET_ID = e.ENTITY_ID AND h.REL_NAME = 'hasColumn'"
                + " WHERE h.SOURCE_ID = :t AND r.REL_NAME IN ('readsColumn', 'writesColumn') AND r.ASSERTION_STATUS NOT IN ('REJECTED', 'CANDIDATE') AND " + OntologyGraph.validAt("r", "RELATION", "RELATION_ID"),
                new MapSqlParameterSource("t", t.id()).addValue("snap", s.id()), rs -> {
            String key = rs.getString(3);
            ("writesColumn".equals(rs.getString(2)) ? c.written() : c.read()).computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(key.substring(key.lastIndexOf('.') + 1));
        });
        Map<String, Object> out = answer(s, "CQ-03");
        out.put("assumed", true);
        out.put("target", row("type", "TABLE", "key", t.natural(), "name", t.name(), "sql", only == null ? null : only.natural()));
        out.putAll(tableReaders(g, t, only, c));
        return out;
    }

    static Map<String, Object> tableReaders(OntologyGraph g, Entity table, Entity only, Columns c) {
        List<Map<String, Object>> writers = new ArrayList<>();
        Set<String> written = new TreeSet<>();
        boolean rows = false; // rows come or go: whatever is read may differ
        boolean unknownColumns = false;
        for (Link w : g.in("writesTable", table.id())) {
            Entity q = g.entities.get(w.other());
            Set<String> cols = c.written().getOrDefault(q.id(), Set.of());
            writers.add(row("key", q.natural(), "name", q.name(), "stmtType", q.text("stmtType"), "columns", new ArrayList<>(cols), "flows", g.in("includesSql", q.id()).size(), "file", q.text("filePath"),
                    "line", q.number("line")));
            if (only != null && only.id() != q.id()) {
                continue;
            }
            written.addAll(cols);
            rows |= !"UPDATE".equals(q.text("stmtType"));
            unknownColumns |= "UPDATE".equals(q.text("stmtType")) && cols.isEmpty();
        }
        writers.sort(Comparator.comparing(m -> (String) m.get("key")));
        Map<Long, Map<String, Object>> flows = new LinkedHashMap<>();
        List<Map<String, Object>> others = new ArrayList<>();
        List<Map<String, Object>> gaps = new ArrayList<>();
        for (Link r : writers.isEmpty() ? List.<Link>of() : g.in("readsTable", table.id())) {
            Entity q = g.entities.get(r.other());
            Set<String> read = c.read().getOrDefault(q.id(), Set.of());
            Set<String> shared = new TreeSet<>(read);
            shared.retainAll(written);
            boolean sure = rows || !shared.isEmpty();
            boolean maybe = !sure && (unknownColumns || read.isEmpty());
            if (!sure && !maybe) {
                others.add(row("key", q.natural(), "name", q.name(), "columns", new ArrayList<>(read)));
                continue;
            }
            String why = !shared.isEmpty() ? "바뀌는 컬럼을 읽음" : rows ? "행이 늘거나 줄면 결과가 달라짐" : "읽거나 쓰는 컬럼을 알 수 없음";
            List<Link> in = g.in("includesSql", q.id());
            if (in.isEmpty()) {
                gaps.add(row("type", "SQL_UNMAPPED", "on", q.natural(), "reason", "이 테이블을 읽지만 실행하는 흐름을 찾지 못함", "common", false));
            }
            for (Link f : in) {
                boolean candidate = maybe || r.candidate() || "LOW".equals(r.conf()) || "LOW".equals(f.conf());
                Map<String, Object> m = flows.computeIfAbsent(f.other(), k -> flow(g, k));
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> sqls = (List<Map<String, Object>>) m.get("sqls");
                sqls.add(row("key", q.natural(), "name", q.name(), "reason", why, "columns", new ArrayList<>(shared), "candidate", candidate, "file", q.text("filePath"), "line", q.number("line")));
                m.put("candidate", Boolean.TRUE.equals(m.getOrDefault("candidate", true)) && candidate);
            }
        }
        for (Entity gap : g.of("KnowledgeGap")) {
            if ("SQL_DYNAMIC".equals(gap.text("gapType"))) {
                for (Link l : g.out("limitsAnalysisOf", gap.id())) {
                    if (g.out("readsTable", l.other()).isEmpty() && g.out("writesTable", l.other()).isEmpty()) {
                        gaps.add(row("type", "SQL_DYNAMIC", "on", g.entities.get(l.other()).natural(), "reason", "${}로 테이블을 정해 어떤 테이블을 쓰는지 알 수 없음", "common", true));
                    }
                }
            }
        }
        List<Map<String, Object>> list = new ArrayList<>(flows.values());
        list.sort(Comparator.comparing((Map<String, Object> m) -> Boolean.TRUE.equals(m.get("candidate"))).thenComparing(m -> !Boolean.TRUE.equals(m.get("query"))).thenComparing(m -> (String) m.get("key")));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", conclusion(list.stream().anyMatch(m -> !Boolean.TRUE.equals(m.get("candidate"))), !list.isEmpty(), !gaps.isEmpty()));
        out.put("incomplete", !gaps.isEmpty());
        out.put("onlyCommonGaps", !gaps.isEmpty() && gaps.stream().allMatch(x -> Boolean.TRUE.equals(x.get("common"))));
        out.put("writers", writers);
        out.put("flows", list);
        out.put("otherReaders", others);
        out.put("gaps", gaps);
        return out;
    }

    /** A flow with the screens calling it and its test cases. query: it writes nothing itself. */
    private static Map<String, Object> flow(OntologyGraph g, long id) {
        Entity f = g.entities.get(id);
        boolean writes = g.out("includesSql", id).stream().anyMatch(l -> !g.out("writesTable", l.other()).isEmpty());
        return row("name", f.name(), "key", f.natural(), "query", !writes, "truncated", f.flag("truncated"), "screens", screens(g, id), "testCases", testCases(g, id).size(), "sqls", new ArrayList<Map<String, Object>>());
    }

    private static List<String> screens(OntologyGraph g, long flow) {
        Set<String> names = new TreeSet<>();
        for (Link e : g.out("startsAt", flow)) {
            g.in("callsApi", e.other()).forEach(l -> names.add(String.valueOf(g.entities.get(l.other()).name())));
        }
        return new ArrayList<>(names);
    }

    /** Test cases of a flow that are still in use. */
    static List<Entity> testCases(OntologyGraph g, long flow) {
        List<Entity> l = new ArrayList<>();
        for (Link v : g.in("verifiesFlow", flow)) {
            g.out("hasTestCase", v.other()).stream().map(t -> g.entities.get(t.other())).filter(OntologyTraceService::used).forEach(l::add);
        }
        return l;
    }

    private static boolean used(Entity tc) {
        return !"RETIRED".equals(tc.text("status"));
    }

    // ------------------------------------------------------------------ CQ-04: screen calls that break

    /** CQ-04, assumed: the screens and buttons that call this API. */
    public Map<String, Object> callers(String system, Long snapshotId, String entry) {
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        Entity e = g.byKey.get("entry:" + system + ":" + entry);
        if (e == null) {
            throw new AnalyzerException(ErrorCode.API_004, "스냅샷 " + s.id() + "에 없는 API: " + entry);
        }
        Map<Long, List<Map<String, Object>>> buttons = new HashMap<>(); // screen → its elements
        jdbc.query("SELECT h.SOURCE_ID, u.NAME, u.ENTITY_KEY, JSON_VALUE(u.PROPS_JSON, '$.type'), r.CONFIDENCE, r.ASSERTION_STATUS, JSON_VALUE(r.PROPS_JSON, '$.line'), JSON_VALUE(r.PROPS_JSON, '$.filePath') FROM ONT_RELATION r JOIN ONT_ENTITY u ON u.ENTITY_ID = r.SOURCE_ID"
                + " JOIN ONT_RELATION h ON h.TARGET_ID = u.ENTITY_ID AND h.REL_NAME = 'hasElement' WHERE r.TARGET_ID = :e AND r.REL_NAME = 'triggersApi' AND r.ASSERTION_STATUS <> 'REJECTED' AND "
                + OntologyGraph.validAt("r", "RELATION", "RELATION_ID") + " ORDER BY u.ENTITY_KEY", new MapSqlParameterSource("e", e.id()).addValue("snap", s.id()), rs -> {
            String key = rs.getString(3);
            buttons.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(row("name", rs.getString(2) == null ? key.substring(key.indexOf('|') + 1) : rs.getString(2), "type", rs.getString(4),
                    "confidence", OntologyGraph.strength(rs.getString(5), rs.getString(6)), "candidate", "CANDIDATE".equals(rs.getString(6)), "file", rs.getString(8), "line", rs.getObject(7)));
        });
        Map<String, Object> out = answer(s, "CQ-04");
        out.put("assumed", true);
        out.put("target", row("type", "ENTRY", "key", e.natural(), "name", e.name()));
        out.putAll(callers(g, e, buttons, s.fe() != null));
        return out;
    }

    static Map<String, Object> callers(OntologyGraph g, Entity entry, Map<Long, List<Map<String, Object>>> buttons, boolean screensAnalyzed) {
        List<Map<String, Object>> screens = new ArrayList<>();
        for (Link l : g.in("callsApi", entry.id())) {
            Entity sc = g.entities.get(l.other());
            Set<String> menus = new TreeSet<>();
            g.in("reachesScreen", sc.id()).forEach(m -> menus.add(menu(g.entities.get(m.other()))));
            screens.add(row("name", sc.name(), "key", sc.natural(), "confidence", l.conf(), "candidate", l.candidate(), "buttons", buttons.getOrDefault(sc.id(), List.of()), "menus", new ArrayList<>(menus), "file", sc.text("filePath")));
        }
        screens.sort(Comparator.comparing((Map<String, Object> m) -> (Boolean) m.get("candidate")).thenComparing(m -> (String) m.get("key")));
        List<Map<String, Object>> gaps = new ArrayList<>();
        if (!screensAnalyzed) {
            gaps.add(row("type", "NO_SCREEN_RUN", "reason", "화면 분석이 없는 스냅샷"));
        }
        for (Entity gap : g.of("KnowledgeGap")) {
            if ("API_UNMATCHED".equals(gap.text("gapType")) && mayCall(gap.name(), entry)) {
                g.out("limitsAnalysisOf", gap.id()).forEach(l -> gaps.add(row("type", "API_UNMATCHED", "on", g.entities.get(l.other()).name(), "reason", "이 API를 부를 수 있지만 확인하지 못한 화면 호출 " + gap.name(),
                        "file", gap.text("filePath"), "line", OntologyQueryService.gapLine(gap))));
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", conclusion(screens.stream().anyMatch(m -> !(Boolean) m.get("candidate")), !screens.isEmpty(), !gaps.isEmpty()));
        out.put("incomplete", !gaps.isEmpty());
        out.put("screens", screens);
        out.put("gaps", gaps);
        return out;
    }

    /** Whether a call the analysis could not match ("GET /a/{*}", the method may be ANY or unknown) fits the URL of the API, segment by segment. */
    static boolean mayCall(String call, Entity entry) {
        String url = entry.text("url");
        int sp = call.indexOf(' ');
        if (url == null || sp < 0) {
            return false;
        }
        String method = call.substring(0, sp);
        String m = entry.text("httpMethod");
        if (method.matches("[A-Z]+") && !"ANY".equals(method) && m != null && !"ANY".equals(m) && !method.equals(m)) {
            return false;
        }
        String[] a = call.substring(sp + 1).strip().split("/", -1);
        String[] b = url.split("/", -1);
        if (a.length != b.length) {
            return false;
        }
        boolean fixed = false; // a call made of variables only fits everything and says nothing
        for (int i = 0; i < a.length; i++) {
            boolean variable = a[i].contains("{") || b[i].contains("{");
            if (!variable && !a[i].equals(b[i])) {
                return false;
            }
            fixed |= !variable && !a[i].isEmpty() && !"api".equals(a[i]) && !a[i].matches("v\\d+");
        }
        return fixed;
    }

    private static String menu(Entity m) {
        return m.text("path") == null || m.text("path").isBlank() ? m.name() : m.text("path") + " > " + m.name();
    }

    /** CQ-04: the calls the changes of the snapshot broke, as the analysis judged them (TB_IMPACT_RISK, INF-LNK-01~04), with their review. */
    public Map<String, Object> brokenCalls(String system, Long snapshotId) {
        Snapshot s = queries.snapshot(system, snapshotId);
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("be", s.be()).addValue("fe", s.fe(), java.sql.Types.NUMERIC);
        Map<String, String> buttons = new HashMap<>(); // change → element
        jdbc.query("SELECT JSON_VALUE(c.PROPS_JSON, '$.chgId'), NVL(u.NAME, SUBSTR(u.ENTITY_KEY, INSTR(u.ENTITY_KEY, '|') + 1)) FROM ONT_ENTITY cs JOIN ONT_RELATION h ON h.SOURCE_ID = cs.ENTITY_ID AND h.REL_NAME = 'containsChange'"
                + " JOIN ONT_ENTITY c ON c.ENTITY_ID = h.TARGET_ID JOIN ONT_RELATION r ON r.SOURCE_ID = c.ENTITY_ID AND r.REL_NAME = 'changesEntity' JOIN ONT_ENTITY u ON u.ENTITY_ID = r.TARGET_ID AND u.CLASS_NAME = 'UiElement'"
                + " WHERE cs.SYSTEM_CODE = :sys AND cs.CLASS_NAME = 'ChangeSet' AND JSON_VALUE(cs.PROPS_JSON, '$.runId' RETURNING NUMBER) = :fe", p, rs -> {
            buttons.put(rs.getString(1), rs.getString(2));
        });
        List<Map<String, Object>> rows = jdbc.query("SELECT RISK_TYPE, SEVERITY, SCREEN_NAME, MENU_NAME, HTTP_METHOD, URL_TEXT, API_NAME, FILE_PATH, LINE_NO, MESSAGE, CAUSE_CHG_ID, REVIEW_STATUS FROM TB_IMPACT_RISK"
                + " WHERE RUN_ID IN (:be, :fe) ORDER BY DECODE(SEVERITY, 'HIGH', 1, 'MEDIUM', 2, 3), RISK_TYPE, URL_TEXT, SCREEN_NAME, RISK_ID", p, (rs, i) -> row("type", rs.getString(1), "severity", rs.getString(2),
                "screen", rs.getString(3), "menu", rs.getString(4), "button", buttons.get(rs.getString(11)), "call", (rs.getString(5) == null || rs.getString(5).contains("{") ? "" : rs.getString(5) + " ") + rs.getString(6), "api", rs.getString(7),
                "file", rs.getString(8), "line", rs.getObject(9), "message", rs.getString(10), "review", rs.getString(12)));
        boolean compared = s.fe() != null && jdbc.queryForObject("SELECT COUNT(*) FROM ONT_ENTITY WHERE SYSTEM_CODE = :sys AND CLASS_NAME = 'ChangeSet' AND JSON_VALUE(PROPS_JSON, '$.runId' RETURNING NUMBER) = :fe", p, Long.class) > 0;
        Map<String, Object> out = answer(s, "CQ-04");
        out.put("answer", broken(rows, compared));
        out.put("compared", compared);
        out.put("calls", rows);
        return out;
    }

    /** A removed or moved API breaks its callers for sure; a new call without an API may be one the analysis could not match. */
    static String broken(List<Map<String, Object>> risks, boolean compared) {
        return found(risks.stream().anyMatch(r -> "HIGH".equals(r.get("severity"))), !risks.isEmpty() || !compared);
    }

    // ------------------------------------------------------------------ CQ-09: rules without a test case

    /**
     * CQ-09 (INF-TC-13): rules whose condition the input of no test case satisfies, and code values no such rule has.
     *
     * @param scope   TESTED: only flows that have a test case, AFFECTED: only flows the changes reached, ALL
     * @param options with the inputs that only sort or page a list
     */
    public Map<String, Object> untestedRules(String system, Long snapshotId, String scope, boolean options) {
        String sc = scope == null || scope.isBlank() ? "ALL" : scope.toUpperCase(Locale.ROOT);
        if (!List.of("ALL", "TESTED", "AFFECTED").contains(sc)) {
            throw new AnalyzerException(ErrorCode.API_001, "scope는 ALL, TESTED, AFFECTED 중 하나여야 합니다");
        }
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        Map<Long, Entity> affected = queries.affectedFlows(s, g);
        Map<String, Object> out = answer(s, "CQ-09");
        out.put("ruleId", "INF-TC-13");
        out.put("scope", sc);
        out.putAll(untestedRules(g, affected, sc, options));
        Map<String, String> text = new HashMap<>();
        jdbc.query("SELECT f.FLOW_KEY || '|' || b.PARAM_PATH || '|' || b.OP || '|' || b.RULE_VALUE, b.RULE_TEXT FROM TB_BUSINESS_RULE b JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = b.FLOW_ID WHERE b.RUN_ID = :r",
                Map.of("r", s.be()), rs -> {
            text.put(rs.getString(1), rs.getString(2));
        });
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) out.get("rules");
        rows.forEach(r -> r.put("text", text.get(r.get("key"))));
        return out;
    }

    static Map<String, Object> untestedRules(OntologyGraph g, Map<Long, Entity> affected, String scope, boolean options) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Map<String, Boolean>> codes = new TreeMap<>(); // group → value → tested
        Set<Long> limited = new HashSet<>();
        g.of("KnowledgeGap").stream().filter(x -> "RULE_LIMIT".equals(x.text("gapType"))).forEach(x -> g.out("limitsAnalysisOf", x.id()).forEach(l -> limited.add(l.other())));
        int all = 0;
        int leftOut = 0;
        int noCase = 0;
        Set<Long> cut = new HashSet<>();
        List<Entity> rules = g.of("BusinessRule");
        Map<Long, Boolean> hasCase = new HashMap<>();
        for (Entity r : rules) {
            List<Link> on = g.out("governsFlow", r.id());
            if (on.isEmpty()) {
                continue;
            }
            Entity flow = g.entities.get(on.get(0).other());
            boolean cased = hasCase.computeIfAbsent(flow.id(), k -> !testCases(g, k).isEmpty());
            if ("TESTED".equals(scope) && !cased || "AFFECTED".equals(scope) && !affected.containsKey(flow.id())) {
                continue;
            }
            if (!options && r.flag("listOption")) {
                leftOut++;
                continue;
            }
            all++;
            if (limited.contains(flow.id())) {
                cut.add(flow.id());
            }
            boolean tested = g.in("exercisesRule", r.id()).stream().anyMatch(l -> "SATISFIED".equals(l.qualifier()) && used(g.entities.get(l.other())));
            for (Link c : g.out("comparesCode", r.id())) {
                Entity code = g.entities.get(c.other());
                codes.computeIfAbsent(code.text("group"), k -> new TreeMap<>()).merge(code.text("value"), tested, Boolean::logicalOr);
            }
            if (tested) {
                continue;
            }
            noCase += cased ? 0 : 1;
            Entity found = affected.get(flow.id());
            rows.add(row("key", r.natural(), "name", r.name(), "kind", r.text("kind"), "path", r.text("path"), "op", r.text("op"), "value", r.text("value"), "flow", flow.name(), "flowKey", flow.natural(),
                    "flowHasTestCase", cased, "level", found == null ? null : found.text("level"), "file", r.text("filePath"), "line", r.number("line")));
        }
        // where a scenario exists the gap is one case, elsewhere it is the whole flow (CQ-08); then what a change reached
        rows.sort(Comparator.comparing((Map<String, Object> m) -> !(Boolean) m.get("flowHasTestCase")).thenComparing(m -> m.get("level") == null ? "Z" : (String) m.get("level")).thenComparing(m -> (String) m.get("key")));
        List<Map<String, Object>> groups = new ArrayList<>();
        int values = 0;
        int untestedValues = 0;
        for (Map.Entry<String, Map<String, Boolean>> e : codes.entrySet()) {
            List<String> no = e.getValue().entrySet().stream().filter(v -> !v.getValue()).map(Map.Entry::getKey).toList();
            values += e.getValue().size();
            untestedValues += no.size();
            if (!no.isEmpty()) {
                groups.add(row("group", e.getKey(), "untested", no, "tested", e.getValue().entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey).toList()));
            }
        }
        boolean loaded = !rules.isEmpty();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", found(!rows.isEmpty(), !loaded || !cut.isEmpty()));
        out.put("loaded", loaded);
        out.put("incomplete", !loaded || !cut.isEmpty());
        out.put("counts", row("rules", all, "untested", rows.size(), "untestedInTestedFlows", rows.size() - noCase, "untestedWithoutCase", noCase, "codeValues", values, "untestedCodeValues", untestedValues, "listOptions", leftOut,
                "limitedFlows", cut.size()));
        out.put("rules", cut(rows));
        out.put("codes", cut(groups));
        return out;
    }

    private static List<Map<String, Object>> cut(List<Map<String, Object>> l) {
        return new ArrayList<>(l.subList(0, Math.min(MAX_ROWS, l.size())));
    }

    // ------------------------------------------------------------------ CQ-10: how a requirement was verified

    /** CQ-10: the requirement (all of them when none is given) with its scenarios, test cases and their latest official results. */
    public Map<String, Object> requirements(String system, Long snapshotId, String requirement) {
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        List<Entity> asked = g.of("Requirement");
        if (requirement != null && !requirement.isBlank()) {
            Entity e = g.byKey.get("requirement:" + system + ":" + requirement);
            if (e == null) {
                throw new AnalyzerException(ErrorCode.API_004, "스냅샷 " + s.id() + "에 없는 요구사항: " + requirement);
            }
            asked = List.of(e);
        }
        Map<String, Object> out = answer(s, "CQ-10");
        List<Map<String, Object>> rows = new ArrayList<>(asked.stream().map(r -> requirement(g, r)).toList());
        rows.sort(Comparator.comparing(m -> (String) m.get("key")));
        Map<String, Integer> counts = new LinkedHashMap<>();
        List.of("PASSED", "FAILED", "NOT_RUN", "NO_CASE", "UNSURE").forEach(k -> counts.put(k, 0));
        rows.forEach(m -> counts.merge((String) m.get("state"), 1, Integer::sum));
        out.put("registered", g.of("Requirement").size());
        out.put("answer", rows.isEmpty() ? UNKNOWN : null);
        out.put("counts", counts);
        out.put("requirements", cut(rows));
        return out;
    }

    /** state: PASSED all of its cases, FAILED one, NOT_RUN not every case has a result, NO_CASE, UNSURE: only linked by a pattern nobody confirmed. */
    static Map<String, Object> requirement(OntologyGraph g, Entity r) {
        List<Map<String, Object>> cases = new ArrayList<>();
        boolean sure = false;
        boolean linked = false;
        int failed = 0;
        int run = 0;
        for (Link c : g.in("coversRequirement", r.id())) {
            Entity sc = g.entities.get(c.other());
            if ("RETIRED".equals(sc.text("status"))) {
                continue;
            }
            linked = true;
            sure |= !c.candidate();
            for (Link t : g.out("hasTestCase", sc.id())) {
                Entity tc = g.entities.get(t.other());
                if (!used(tc)) {
                    continue;
                }
                Entity last = lastOfficial(g, tc);
                run += judged(last) ? 1 : 0;
                failed += last != null && "FAIL".equals(last.text("status")) ? 1 : 0;
                cases.add(row("key", tc.natural(), "name", tc.name(), "status", tc.text("status"), "scenario", sc.name(), "candidate", c.candidate(), "lastResult", last == null ? null : last.text("status"),
                        "executedAt", last == null ? null : last.text("executedAt")));
            }
        }
        cases.sort(Comparator.comparing(m -> (String) m.get("key")));
        String state = linked && !sure ? "UNSURE" : cases.isEmpty() ? "NO_CASE" : failed > 0 ? "FAILED" : run < cases.size() ? "NOT_RUN" : "PASSED";
        return row("key", r.natural(), "name", r.name(), "bizArea", r.text("bizArea"), "priority", r.text("priority"), "state", state, "executed", run, "testCases", cases);
    }

    /** Whether the test really judged something: a blocked one stopped before that. */
    private static boolean judged(Entity result) {
        return result != null && ("PASS".equals(result.text("status")) || "FAIL".equals(result.text("status")));
    }

    /** The latest official result that was not voided. */
    static Entity lastOfficial(OntologyGraph g, Entity tc) {
        return g.in("executesCase", tc.id()).stream().map(l -> g.entities.get(l.other())).filter(e -> "OFFICIAL".equals(e.text("kind")) && e.flag("valid") && e.text("executedAt") != null)
                .max(Comparator.comparing(e -> e.text("executedAt"))).orElse(null);
    }

    // ------------------------------------------------------------------ CQ-11: the data a test case needs

    /** What a test case says about its data: how a row is picked, what is expected, and the binds of its checks nobody could trace. */
    record DataSpec(Map<String, Object> prep, String expected, int unresolvedBinds) {
    }

    /** A column with its constraints: pk position or null, nullable, allowed values with whether a person confirmed them. */
    record Column(String name, String type, Integer length, Integer pk, boolean nullable, Map<String, Boolean> codes) {
    }

    /** CQ-11: the tables, keys, conditions and constraints of the data the test case needs. */
    public Map<String, Object> testData(String system, Long snapshotId, String testCase) {
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        Entity tc = g.byKey.get("testcase:*:" + testCase);
        if (tc == null) {
            throw new AnalyzerException(ErrorCode.API_004, "스냅샷 " + s.id() + "에 없는 TC: " + testCase);
        }
        MapSqlParameterSource p = new MapSqlParameterSource("tc", testCase).addValue("sys", system).addValue("snap", s.id());
        List<DataSpec> spec = jdbc.query("SELECT JSON_SERIALIZE(c.DATA_PREP_JSON RETURNING CLOB), c.EXPECTED_KIND, (SELECT COUNT(*) FROM TEST_DATA_AND_QUERY q WHERE q.TC_ID = c.TC_ID AND JSON_EXISTS(q.BIND_JSON, '$.*?(@.unresolved == true)'))"
                + " FROM TEST_CASE_SPEC c WHERE c.TC_ID = :tc", p, (rs, i) -> new DataSpec(rs.getString(1) == null ? Map.of() : JsonUtil.toMap(rs.getString(1)), rs.getString(2), rs.getInt(3)));
        if (spec.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "TC가 삭제되었습니다: " + testCase);
        }
        Object key = spec.get(0).prep().get("sqlKey");
        Entity fit = key == null ? null : g.byKey.get("sql:" + system + ":" + key);
        Set<Long> tables = new LinkedHashSet<>();
        g.out("checksTable", tc.id()).forEach(l -> tables.add(l.other()));
        if (fit != null) {
            g.out("readsTable", fit.id()).forEach(l -> tables.add(l.other()));
        }
        Entity picked = tableNamed(g, spec.get(0).prep().get("table"));
        if (picked != null) {
            tables.add(picked.id());
        }
        Map<Long, List<Column>> columns = new HashMap<>();
        Map<Long, Set<String>> where = new HashMap<>();
        if (!tables.isEmpty()) {
            p.addValue("t", tables);
            Map<Long, Map<String, Boolean>> codes = new HashMap<>();
            jdbc.query("SELECT r.SOURCE_ID, JSON_VALUE(v.PROPS_JSON, '$.value'), r.ASSERTION_STATUS FROM ONT_RELATION r JOIN ONT_ENTITY v ON v.ENTITY_ID = r.TARGET_ID JOIN ONT_RELATION h ON h.TARGET_ID = r.SOURCE_ID AND h.REL_NAME = 'hasColumn'"
                    + " WHERE h.SOURCE_ID IN (:t) AND r.REL_NAME = 'allowsCode' AND r.ASSERTION_STATUS <> 'REJECTED' AND " + OntologyGraph.validAt("r", "RELATION", "RELATION_ID"), p, rs -> {
                codes.computeIfAbsent(rs.getLong(1), k -> new TreeMap<>()).merge(rs.getString(2), "CONFIRMED".equals(rs.getString(3)), Boolean::logicalOr);
            });
            jdbc.query("SELECT h.SOURCE_ID, c.ENTITY_ID, c.ENTITY_KEY, c.PROPS_JSON FROM ONT_RELATION h JOIN ONT_ENTITY c ON c.ENTITY_ID = h.TARGET_ID WHERE h.SOURCE_ID IN (:t) AND h.REL_NAME = 'hasColumn' AND "
                    + OntologyGraph.validAt("h", "RELATION", "RELATION_ID") + " ORDER BY h.SOURCE_ID, JSON_VALUE(c.PROPS_JSON, '$.pkPosition' RETURNING NUMBER) NULLS LAST, c.NAME", p, rs -> {
                Entity c = OntologyGraph.entity(rs.getLong(2), "DbColumn", rs.getString(3), null, rs.getString(4));
                if (c.flag("inDictionary")) {
                    columns.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(new Column(c.key().substring(c.key().lastIndexOf('.') + 1), c.text("dataType"), c.number("length"), c.number("pkPosition"),
                            !Boolean.FALSE.equals(c.props().get("nullable")), codes.getOrDefault(c.id(), Map.of())));
                }
            });
            if (fit != null) {
                jdbc.query("SELECT h.SOURCE_ID, c.ENTITY_KEY FROM ONT_RELATION r JOIN ONT_ENTITY c ON c.ENTITY_ID = r.TARGET_ID JOIN ONT_RELATION h ON h.TARGET_ID = c.ENTITY_ID AND h.REL_NAME = 'hasColumn'"
                        + " WHERE r.SOURCE_ID = :q AND r.REL_NAME = 'readsColumn' AND r.QUALIFIER = 'WHERE' AND " + OntologyGraph.validAt("r", "RELATION", "RELATION_ID"), p.addValue("q", fit.id()), rs -> {
                    where.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getString(2).substring(rs.getString(2).lastIndexOf('.') + 1));
                });
            }
        }
        Map<String, Object> out = answer(s, "CQ-11");
        out.put("target", row("type", "TC", "key", tc.natural(), "name", tc.name(), "status", tc.text("status")));
        out.putAll(testData(g, tc, spec.get(0), fit, columns, where));
        return out;
    }

    private static Entity tableNamed(OntologyGraph g, Object name) {
        if (name == null) {
            return null;
        }
        String n = String.valueOf(name).toUpperCase(Locale.ROOT);
        return g.of("DbTable").stream().filter(t -> t.name().equals(n) || t.natural().equals(n)).findFirst().orElse(null);
    }

    static Map<String, Object> testData(OntologyGraph g, Entity tc, DataSpec spec, Entity fit, Map<Long, List<Column>> columns, Map<Long, Set<String>> where) {
        Map<String, Object> prep = spec.prep();
        List<Map<String, Object>> gaps = new ArrayList<>();
        Set<Long> checked = new LinkedHashSet<>();
        g.out("checksTable", tc.id()).forEach(l -> checked.add(l.other()));
        Set<Long> needed = new LinkedHashSet<>(); // rows that must be there before the test
        if (fit != null) {
            g.out("readsTable", fit.id()).forEach(l -> needed.add(l.other()));
            g.of("KnowledgeGap").stream().filter(x -> List.of("SQL_PARSE", "SQL_DYNAMIC").contains(String.valueOf(x.text("gapType"))) && g.out("limitsAnalysisOf", x.id()).stream().anyMatch(l -> l.other() == fit.id()))
                    .forEach(x -> gaps.add(row("type", x.text("gapType"), "on", fit.natural(), "reason", x.text("reason"))));
        } else if (prep.get("sqlKey") != null) {
            gaps.add(row("type", "SQL_MISSING", "on", prep.get("sqlKey"), "reason", "데이터를 찾는 SQL이 이 스냅샷에 없음"));
        }
        Entity picked = tableNamed(g, prep.get("table"));
        if (picked != null) {
            needed.add(picked.id());
        }
        // changing rows that exist needs one; a case that expects nothing to be changed does not
        boolean changes = g.in("hasTestCase", tc.id()).stream().flatMap(l -> g.out("verifiesFlow", l.other()).stream()).flatMap(l -> g.out("includesSql", l.other()).stream()).map(l -> g.entities.get(l.other()))
                .anyMatch(q -> List.of("UPDATE", "DELETE").contains(String.valueOf(q.text("stmtType"))) && g.out("writesTable", q.id()).stream().anyMatch(t -> checked.contains(t.other())));
        if (prep.isEmpty() && changes && "REFLECTED".equals(spec.expected())) {
            gaps.add(row("type", "NO_DATA_PREP", "reason", "기존 행을 수정·삭제하지만 대상 행을 고르는 조건을 만들지 못함"));
        }
        if (spec.unresolvedBinds() > 0) {
            gaps.add(row("type", "UNRESOLVED_BIND", "reason", "검증 SQL " + spec.unresolvedBinds() + "건에 값을 알 수 없는 조건이 있음"));
        }
        List<Map<String, Object>> tables = new ArrayList<>();
        Set<Long> all = new LinkedHashSet<>(needed);
        all.addAll(checked);
        for (Long id : all) {
            Entity t = g.entities.get(id);
            List<Column> cols = columns.getOrDefault(id, List.of());
            if (cols.isEmpty()) {
                gaps.add(row("type", "DB_META_MISSING", "on", t.name(), "reason", "DB 딕셔너리에 없어 키와 제약을 알 수 없음"));
            }
            tables.add(row("name", t.name(), "key", t.natural(), "needed", needed.contains(id), "checked", checked.contains(id), "keys", cols.stream().filter(c -> c.pk() != null).map(Column::name).toList(),
                    "conditions", new ArrayList<>(where.getOrDefault(id, Set.of())), "required", cols.stream().filter(c -> !c.nullable() && c.pk() == null).map(c -> c.name() + " " + type(c)).toList(),
                    "codes", cols.stream().filter(c -> !c.codes().isEmpty()).map(c -> row("column", c.name(), "values", new ArrayList<>(c.codes().keySet()), "confirmed", c.codes().values().stream().allMatch(x -> x))).toList()));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", found(!needed.isEmpty(), !gaps.isEmpty()));
        out.put("incomplete", !gaps.isEmpty());
        out.put("prep", prep.isEmpty() ? null : prep(prep));
        out.put("tables", tables);
        out.put("gaps", gaps);
        return out;
    }

    private static String type(Column c) {
        return c.type() == null ? "" : c.type() + (c.length() != null && c.type().contains("CHAR") ? "(" + c.length() + ")" : "");
    }

    /** How the row is found: the query, and where the value of each condition comes from. */
    private static Map<String, Object> prep(Map<String, Object> prep) {
        List<Map<String, Object>> values = new ArrayList<>();
        if (prep.get("binds") instanceof Map<?, ?> m) {
            m.forEach((k, v) -> {
                Map<?, ?> b = v instanceof Map<?, ?> x ? x : Map.of();
                values.add(row("name", k, "source", b.containsKey("login") ? "LOGIN" : b.containsKey("input") ? "INPUT" : b.containsKey("const") ? "CONST" : "UNKNOWN", "value", b.containsKey("input") ? b.get("input") : b.get("const")));
            });
        }
        if (prep.get("map") instanceof Map<?, ?> m) {
            m.forEach((k, v) -> values.add(row("name", v, "source", "PICKED", "value", k)));
        }
        return row("mode", prep.get("mode"), "sqlKey", prep.get("sqlKey"), "table", prep.get("table"), "sql", prep.get("sql"), "note", prep.get("note"), "values", values);
    }

    // ------------------------------------------------------------------ CQ-12: defects that came back

    /** CQ-12: defects found on a flow or a table (or anywhere), the ones seen most often first. type: FLOW, TABLE, or none. */
    public Map<String, Object> defects(String system, Long snapshotId, String type, String key) {
        Snapshot s = queries.snapshot(system, snapshotId);
        OntologyGraph g = queries.graph(s);
        String t = type == null ? "" : type.toUpperCase(Locale.ROOT);
        Entity on = switch (t) {
            case "" -> null;
            case "FLOW" -> g.find("flow:" + system + ":" + key);
            case "TABLE" -> tableNamed(g, key);
            default -> throw new AnalyzerException(ErrorCode.API_001, "type은 FLOW 또는 TABLE이어야 합니다");
        };
        if (on == null && !t.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "스냅샷 " + s.id() + "에 없는 대상: " + key);
        }
        Map<String, Object> out = answer(s, "CQ-12");
        out.put("target", on == null ? null : row("type", t, "key", on.natural(), "name", on.name()));
        out.putAll(defects(g, on));
        return out;
    }

    static Map<String, Object> defects(OntologyGraph g, Entity on) {
        Collection<Entity> cases = on == null ? g.of("TestCase") : "DbTable".equals(on.cls()) ? g.in("checksTable", on.id()).stream().map(l -> g.entities.get(l.other())).toList()
                : g.in("verifiesFlow", on.id()).stream().flatMap(v -> g.out("hasTestCase", v.other()).stream()).map(l -> g.entities.get(l.other())).toList();
        int runs = 0;
        int blocked = 0;
        int open = 0; // failed, but nobody registered a defect: the defects listed are not all there are
        Map<Long, Map<String, Object>> found = new LinkedHashMap<>();
        Map<Long, Set<Long>> results = new HashMap<>();
        for (Entity tc : cases) {
            for (Link x : g.in("executesCase", tc.id())) {
                Entity r = g.entities.get(x.other());
                if ("OFFICIAL".equals(r.text("kind")) && r.flag("valid")) {
                    runs += judged(r) ? 1 : 0;
                    blocked += judged(r) ? 0 : 1;
                    open += "FAIL".equals(r.text("status")) && g.out("revealsDefect", r.id()).isEmpty() ? 1 : 0;
                }
                for (Link d : g.out("revealsDefect", r.id())) {
                    Entity e = g.entities.get(d.other());
                    Map<String, Object> m = found.computeIfAbsent(e.id(), k -> row("key", e.natural(), "name", e.name(), "severity", e.text("severity"), "status", e.text("status"), "category", e.text("category"),
                            "firstAt", null, "lastAt", null, "testCases", new TreeSet<String>(), "flows", new TreeSet<String>(), "tables", new TreeSet<String>()));
                    if (!results.computeIfAbsent(e.id(), k -> new HashSet<>()).add(r.id())) {
                        continue;
                    }
                    String at = r.text("executedAt");
                    if (at != null) {
                        m.compute("firstAt", (k, v) -> v == null || at.compareTo((String) v) < 0 ? at : v);
                        m.compute("lastAt", (k, v) -> v == null || at.compareTo((String) v) > 0 ? at : v);
                    }
                    set(m, "testCases").add(tc.natural());
                    g.in("hasTestCase", tc.id()).forEach(h -> g.out("verifiesFlow", h.other()).forEach(v -> set(m, "flows").add(g.entities.get(v.other()).name())));
                    g.out("checksTable", tc.id()).forEach(c -> set(m, "tables").add(g.entities.get(c.other()).name()));
                }
            }
        }
        found.forEach((id, m) -> m.put("occurrences", results.get(id).size()));
        List<Map<String, Object>> rows = new ArrayList<>(found.values());
        rows.sort(Comparator.comparing((Map<String, Object> m) -> -(Integer) m.get("occurrences")).thenComparing(m -> List.of("CRITICAL", "MAJOR", "MINOR", "TRIVIAL").indexOf(String.valueOf(m.get("severity"))))
                .thenComparing(m -> (String) m.get("key")));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", found(!rows.isEmpty(), runs == 0 || open > 0));
        out.put("testCases", cases.size());
        out.put("officialRuns", runs);
        out.put("blockedRuns", blocked);
        out.put("failuresWithoutDefect", open);
        out.put("repeated", rows.stream().filter(m -> (Integer) m.get("occurrences") > 1).count());
        out.put("defects", rows);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Set<String> set(Map<String, Object> m, String key) {
        return (Set<String>) m.get(key);
    }
}
