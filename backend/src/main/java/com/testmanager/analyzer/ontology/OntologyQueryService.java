package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.impact.ImpactPropagator;
import com.testmanager.analyzer.impact.ImpactPropagator.Change;
import com.testmanager.analyzer.impact.ImpactPropagator.Item;
import com.testmanager.analyzer.ontology.OntologyGraph.Entity;
import com.testmanager.analyzer.ontology.OntologyGraph.Link;

/**
 * The first competency questions (docs/ontology 01, 4장: CQ-01, 02, 05, 06, 07, 08; the others: {@link OntologyTraceService}) answered from the ontology store only, with the same
 * impact rules as the analysis. Every answer names its snapshot and is one of 영향 있음, 영향 없음 확인, 판단 불가.
 */
@Service
public class OntologyQueryService {

    static final String YES = "영향 있음";
    static final String NO = "영향 없음 확인";
    static final String UNKNOWN = "판단 불가";

    private final NamedParameterJdbcTemplate jdbc;
    private final RulePolicy policy;
    /** The last graph read; a reload changes LOADED_AT, a decision the last action, and with them the key. */
    private volatile Cached cached;

    private record Cached(String key, OntologyGraph graph) {
    }

    record Snapshot(long id, String system, long be, Long fe, String loadedAt) {
    }

    public OntologyQueryService(DataSource dataSource, RulePolicy policy) {
        this.policy = policy;
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    // ------------------------------------------------------------------ CQ-01, CQ-02: what if this changes

    /** CQ-01: APIs and flows affected when a method or an SQL changes. */
    public Map<String, Object> impactOf(String system, Long snapshotId, String type, String key) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        String t = type == null ? "" : type.toUpperCase(java.util.Locale.ROOT);
        Entity start = switch (t) {
            case "METHOD" -> g.find("method:" + system + ":" + key);
            case "SQL" -> g.byKey.get("sql:" + system + ":" + key);
            default -> throw new AnalyzerException(ErrorCode.API_001, "type은 METHOD 또는 SQL이어야 합니다");
        };
        if (start == null) {
            throw new AnalyzerException(ErrorCode.API_004, "스냅샷 " + s.id() + "에 없는 대상: " + key);
        }
        Map<String, Object> out = answer(s, "CQ-01");
        out.put("target", row("type", t, "key", start.natural(), "name", start.name(), "askedKey", start.natural().equals(key) ? null : key));
        out.putAll(whatIf(g, List.of(start), Map.of(), Set.of()));
        return out;
    }

    /** CQ-02: what is affected when a column changes (assumed: the analysis does not detect changes of the DB). */
    public Map<String, Object> impactOfColumn(String system, Long snapshotId, String table, String column) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        String t = table.toUpperCase(java.util.Locale.ROOT);
        String c = column.toUpperCase(java.util.Locale.ROOT);
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("snap", s.id()).addValue("n", t.substring(t.lastIndexOf('.') + 1) + "." + c);
        List<Entity> cols = new ArrayList<>();
        jdbc.query("SELECT e.ENTITY_ID, e.CLASS_NAME, e.ENTITY_KEY, e.NAME, e.PROPS_JSON FROM ONT_ENTITY e WHERE e.SYSTEM_CODE = :sys AND e.CLASS_NAME = 'DbColumn' AND e.NAME = :n AND "
                + OntologyGraph.validAt("e", "ENTITY", "ENTITY_ID"), p, rs -> {
            Entity e = OntologyGraph.entity(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
            if (t.indexOf('.') < 0 || e.natural().equals(t + "." + c)) {
                cols.add(e);
            }
        });
        if (cols.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "스냅샷 " + s.id() + "에 없는 컬럼: " + table + "." + column);
        }
        Map<Long, Set<String>> uses = new TreeMap<>();
        jdbc.query("SELECT r.SOURCE_ID, r.REL_NAME, r.QUALIFIER FROM ONT_RELATION r WHERE r.TARGET_ID IN (:c) AND r.REL_NAME IN ('readsColumn', 'writesColumn')"
                + " AND r.ASSERTION_STATUS <> 'REJECTED' AND " + OntologyGraph.validAt("r", "RELATION", "RELATION_ID"),
                p.addValue("c", cols.stream().map(Entity::id).toList()), rs -> {
            uses.computeIfAbsent(rs.getLong(1), k -> new java.util.TreeSet<>()).add(("readsColumn".equals(rs.getString(2)) ? "읽기 " : "쓰기 ") + rs.getString(3));
        });
        List<Entity> sqls = uses.keySet().stream().map(g.entities::get).toList();
        // SQL that may use the column without the analysis knowing: an undetermined name, or tables made at run time
        Map<Long, String> maybe = new LinkedHashMap<>();
        Set<Long> common = new HashSet<>(); // possible for any column, not for this one in particular
        String tableKey = cols.get(0).key().replaceFirst("^column:", "table:");
        Entity tab = g.byKey.get(tableKey.substring(0, tableKey.lastIndexOf('.')));
        for (Entity gap : g.of("KnowledgeGap")) {
            String gt = gap.text("gapType");
            if (!"SQL_PARSE".equals(gt) && !"SQL_DYNAMIC".equals(gt)) {
                continue;
            }
            for (Link l : g.out("limitsAnalysisOf", gap.id())) {
                if (uses.containsKey(l.other())) {
                    continue;
                }
                String names = gap.text("columns");
                boolean noTable = g.out("readsTable", l.other()).isEmpty() && g.out("writesTable", l.other()).isEmpty();
                boolean usesTable = tab != null && (linked(g.out("readsTable", l.other()), tab.id()) || linked(g.out("writesTable", l.other()), tab.id()));
                boolean named = names != null && List.of(names.split(" ")).contains(c);
                if (named && usesTable) {
                    maybe.put(l.other(), "이 테이블을 쓰지만 컬럼 " + c + "이(가) 어느 테이블 것인지 알 수 없음");
                } else if (noTable) {
                    maybe.put(l.other(), named ? "${}로 정한 테이블에서 이름이 같은 컬럼 " + c + "을(를) 씀" : "${}로 테이블을 정해 어떤 테이블을 쓰는지 알 수 없음");
                    if (!named) {
                        common.add(l.other());
                    }
                }
            }
        }
        Map<String, Object> out = answer(s, "CQ-02");
        out.put("assumed", true);
        out.put("target", Map.of("type", "COLUMN", "key", cols.get(0).natural(), "name", cols.get(0).name(), "inDictionary", cols.get(0).flag("inDictionary")));
        List<Map<String, Object>> used = new ArrayList<>();
        for (Entity q : sqls) {
            used.add(row("key", q.natural(), "name", q.name(), "uses", new ArrayList<>(uses.get(q.id())), "file", q.text("filePath"), "line", q.number("line")));
        }
        out.put("sqls", used);
        out.putAll(whatIf(g, sqls, maybe, common));
        return out;
    }

    /** Affected APIs, flows, screens and menus when the starts change; maybe: SQL that is possibly affected → why; common: those of maybe any column has. */
    private Map<String, Object> whatIf(OntologyGraph g, List<Entity> starts, Map<Long, String> maybe, Set<Long> common) {
        List<Change> changes = new ArrayList<>();
        long n = 0;
        for (Entity e : starts) {
            boolean sql = "SqlStatement".equals(e.cls());
            changes.add(new Change(++n, "BACKEND", sql ? "SQL" : "METHOD", "MODIFIED", e.name(), e.natural(), e.id(), e.text("filePath"), "가정 변경", null));
        }
        RulePolicy.Active rules = policy.active();
        List<Item> items = ImpactPropagator.propagate(g.impact, changes, rules.settings().options()).items();
        ImpactRoutes routes = new ImpactRoutes(g, starts);
        List<Map<String, Object>> apis = new ArrayList<>();
        List<Map<String, Object>> screens = new ArrayList<>();
        Map<Long, Map<String, Object>> menus = new LinkedHashMap<>();
        Set<Long> seen = new HashSet<>();
        Set<String> zone = new HashSet<>();
        List<Map<String, Object>> tests = new ArrayList<>();
        boolean sure = false;
        boolean hub = false;
        for (Item i : items) {
            switch (i.objType()) {
                case "METHOD" -> {
                    zone.add(signature(i.key()));
                    hub |= "HUB".equals(i.rule()) || i.reason().contains("더 따라가지 않음");
                }
                case "ENTRY" -> {
                    zone.add(signature(i.key()));
                    boolean candidate = "LOW".equals(i.conf());
                    sure |= !candidate;
                    Entity flow = g.byKey.get("flow:" + scope(g, i.objId()) + ":" + i.key());
                    ImpactRoutes.Route route = routes.to(i.objId());
                    apis.add(row("name", i.name(), "level", i.level(), "confidence", i.conf(), "candidate", candidate, "rule", i.rule(), "ruleId", rules.rule(i.rule()), "ruleVersion", rules.version(i.rule()), "distance", i.distance(), "path", route == null ? i.path() : route.path(),
                            "pathComplete", route != null, "pathCandidate", route != null && route.candidate(), "calls", route == null ? null : route.calls(),
                            "via", route == null ? null : route.via().name(), "viaKey", route == null ? null : route.via().natural(), "viaDirect", route != null && route.direct(),
                            "reason", i.reason(), "file", i.file(), "line", i.line(), "flow", flow == null ? null : flow.name(),
                            "flowTruncated", flow != null && flow.flag("truncated")));
                    for (Entity e : entries(g, i.objId())) {
                        for (Link l : g.in("callsApi", e.id())) {
                            Entity sc = g.entities.get(l.other());
                            if (seen.add(sc.id())) {
                                screens.add(row("name", sc.name(), "key", sc.natural(), "level", i.level(), "confidence", weaker(i.conf(), l.conf()), "candidate", candidate || l.candidate(),
                                        "reviewRequired", l.reviewRequired(), "api", e.name()));
                                for (Link m : g.in("reachesScreen", sc.id())) {
                                    Entity menu = g.entities.get(m.other());
                                    menus.putIfAbsent(menu.id(), row("name", menu.name(), "path", menu.text("path"), "level", i.level(), "screen", sc.name()));
                                }
                            }
                        }
                    }
                }
                case "SCENARIO", "TC" -> tests.add(row("type", i.objType(), "key", i.key().substring(i.key().indexOf(':') + 1), "name", i.name(), "level", i.level()));
                default -> {
                    // SQL and tables: listed by the analysis, no API of their own
                }
            }
        }
        List<Map<String, Object>> gaps = new ArrayList<>();
        maybe.forEach((id, why) -> gaps.add(row("type", "SQL", "on", g.entities.get(id).natural(), "reason", why, "common", common.contains(id))));
        Set<Long> unresolved = new HashSet<>();
        for (Entity gap : g.of("KnowledgeGap")) {
            // an unresolved call of the same name and number of arguments may be a caller nobody knows of
            if ("CALL_UNRESOLVED".equals(gap.text("gapType")) && zone.contains(gap.name()) && unresolved.add(gap.id())) {
                Link l = g.out("limitsAnalysisOf", gap.id()).get(0);
                gaps.add(row("type", "CALL_UNRESOLVED", "on", g.entities.get(l.other()).name(), "reason", "대상을 알 수 없는 호출 " + gap.name() + " (" + gap.text("reason") + ")", "line", gap.number("line")));
            }
        }
        for (Entity e : starts) {
            if ("SqlStatement".equals(e.cls()) && g.in("executesSql", e.id()).isEmpty()) {
                gaps.add(row("type", "SQL_UNMAPPED", "on", e.natural(), "reason", "이 SQL을 실행하는 메서드를 찾지 못함 (SQL ID를 문자열로 부를 수 있음)"));
            }
        }
        for (Item i : items) {
            String why = "METHOD".equals(i.objType()) ? noCaller(g, g.entities.get(i.objId())) : null;
            if (why != null) {
                gaps.add(row("type", "NO_CALLER", "on", i.name(), "reason", why, "file", i.file(), "line", i.line()));
            }
        }
        if (hub) {
            gaps.add(row("type", "HUB_STOPPED", "reason", "호출하는 곳이 많은 공통 메서드에서 더 따라가지 않음"));
        }
        if (apis.isEmpty() && gaps.isEmpty() && starts.stream().anyMatch(e -> e.text("filePath") == null || !e.text("filePath").contains("src/test/"))) {
            // code nothing runs, or a path the analysis does not see (an overridden default method): it cannot tell which
            gaps.add(row("type", "NO_ENTRY", "reason", "API까지 이어지는 경로를 찾지 못함 (쓰지 않는 코드이거나 분석이 잇지 못한 호출)"));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("answer", conclusion(sure, !apis.isEmpty(), !gaps.isEmpty()));
        out.put("incomplete", !gaps.isEmpty());
        out.put("onlyCommonGaps", !gaps.isEmpty() && gaps.stream().allMatch(x -> Boolean.TRUE.equals(x.get("common"))));
        out.put("apis", apis);
        out.put("screens", screens);
        out.put("menus", new ArrayList<>(menus.values()));
        out.put("tests", tests);
        out.put("gaps", gaps);
        out.put("reviewRequired", reviewRequired(g, items));
        out.put("policies", rules.policies());
        return out;
    }

    /** Relations between what was reached that a person confirmed on evidence that has changed since. */
    private static List<String> reviewRequired(OntologyGraph g, List<Item> items) {
        Set<Long> reached = new HashSet<>();
        items.stream().filter(i -> i.objId() != null && List.of("METHOD", "ENTRY", "SQL").contains(i.objType())).forEach(i -> reached.add(i.objId()));
        Set<String> l = new java.util.TreeSet<>();
        for (Long id : reached) {
            for (String rel : List.of("callsMethod", "implementsMethod", "executesSql")) {
                g.out(rel, id).stream().filter(x -> x.reviewRequired() && reached.contains(x.other())).forEach(x -> l.add(OntologyDecisionService.key(g.entities.get(id).key(), rel, x.qualifier(), g.entities.get(x.other()).key())));
            }
        }
        return new ArrayList<>(l);
    }

    /**
     * Why the path to an API may be broken at this method, null when it goes on: nobody calls it as far as the analysis knows, which is no proof
     * that nobody does (method references, the framework, reflection). Test code is where a path may end.
     */
    private static String noCaller(OntologyGraph g, Entity m) {
        String key = m.natural();
        int h = key.indexOf('#');
        String file = m.text("filePath");
        boolean called = !g.in("callsMethod", m.id()).isEmpty() || g.out("implementsMethod", m.id()).stream().anyMatch(l -> !g.in("callsMethod", l.other()).isEmpty());
        if (called || file != null && file.contains("src/test/")) {
            return null;
        }
        Entity type = h < 0 ? null : g.byKey.get("type:" + scope(g, m.id()) + ":" + key.substring(0, h));
        String name = m.text("method");
        if (type != null && g.in("usesType", type.id()).stream().anyMatch(l -> l.qualifier().startsWith("MREF|" + name + "|"))) {
            return "메서드 참조(::" + name + ")로 넘겨져 부르는 곳을 알 수 없음";
        }
        return "부르는 곳을 찾지 못함 (프레임워크·메서드 참조·리플렉션으로 부를 수 있음)";
    }

    /** docs/ontology 06, 7장: a sure path; only candidate paths or nothing found with a gap on the way; nothing found and no gap. */
    static String conclusion(boolean surePath, boolean candidatePath, boolean gap) {
        return surePath ? YES : candidatePath || gap ? UNKNOWN : NO;
    }

    // ------------------------------------------------------------------ CQ-05 to CQ-08: the changes of a snapshot

    /** CQ-05: why something was found affected, with the changes that caused it. */
    public Map<String, Object> why(String system, Long snapshotId, String type, String key) {
        Snapshot s = snapshot(system, snapshotId);
        Map<String, Object> out = answer(s, "CQ-05");
        List<Entity> all = findings(s, type.toUpperCase(java.util.Locale.ROOT));
        List<Map<String, Object>> found = why(all, key);
        if (found.isEmpty() && List.of("METHOD", "ENTRY").contains(type.toUpperCase(java.util.Locale.ROOT))) {
            Entity m = graph(s).find("method:" + system + ":" + key); // asked by a key it had before
            if (m != null && !m.natural().equals(key)) {
                found = why(all, m.natural());
                out.put("askedKey", key);
            }
        }
        out.put("answer", found.isEmpty() ? "이 스냅샷의 영향 목록에 없음" : YES);
        out.put("findings", found);
        return out;
    }

    private List<Map<String, Object>> why(List<Entity> findings, String key) {
        List<Map<String, Object>> found = new ArrayList<>();
        for (Entity f : findings) {
            if (!f.key().endsWith("|" + f.text("objType") + "|" + key)) {
                continue;
            }
            List<Map<String, Object>> causes = new ArrayList<>();
            jdbc.query("SELECT c.NAME, c.PROPS_JSON, r.PROPS_JSON FROM ONT_RELATION r JOIN ONT_ENTITY c ON c.ENTITY_ID = r.SOURCE_ID WHERE r.TARGET_ID = :f AND r.REL_NAME = 'causesImpact'"
                    + " ORDER BY JSON_VALUE(r.PROPS_JSON, '$.main') DESC, c.NAME, c.ENTITY_ID", Map.of("f", f.id()), rs -> {
                Entity c = OntologyGraph.entity(0, "ChangeItem", "", rs.getString(1), rs.getString(2));
                causes.add(row("name", c.name(), "changeType", c.text("changeType"), "objType", c.text("objType"), "key", c.text("objKey"), "file", c.text("filePath"), "line", c.number("line"),
                        "detail", c.text("detail"), "main", OntologyGraph.entity(0, "", "", null, rs.getString(3)).flag("main")));
            });
            Integer n = f.number("causeCount");
            found.add(row("name", f.name(), "level", f.text("level"), "confidence", f.text("confidence"), "rule", f.text("rule"), "ruleId", f.text("ruleId"), "ruleVersion", f.text("ruleVersion"), "reason", f.text("reason"),
                    "path", f.text("path"), "causes", causes, "causeCount", n, "causesComplete", n == null || n <= causes.size()));
        }
        return found;
    }

    /** CQ-06: what could not be analyzed, all of it and on the objects this snapshot's changes reached. */
    public Map<String, Object> gaps(String system, Long snapshotId) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        Set<Long> affected = affected(s);
        Map<String, int[]> byType = new TreeMap<>();
        List<Map<String, Object>> onImpact = new ArrayList<>();
        Set<String> zone = zone(g, affected);
        for (Entity gap : g.of("KnowledgeGap")) {
            List<Link> on = g.out("limitsAnalysisOf", gap.id());
            boolean hit = onImpact(gap, on, affected, zone);
            int[] n = byType.computeIfAbsent(gap.text("gapType"), k -> new int[2]);
            n[0]++;
            if (hit) {
                n[1]++;
                Entity e = on.isEmpty() ? null : g.entities.get(on.get(0).other());
                onImpact.add(row("type", gap.text("gapType"), "name", gap.name(), "reason", gap.text("reason"), "on", e == null ? null : e.name(), "file", gapFile(gap, e), "line", gapLine(gap)));
            }
        }
        Map<String, Object> out = answer(s, "CQ-06");
        List<Map<String, Object>> types = new ArrayList<>();
        byType.forEach((k, n) -> types.add(row("type", k, "total", n[0], "onImpact", n[1])));
        out.put("byType", types);
        out.put("gaps", onImpact);
        return out;
    }

    /** Every gap of one type, those within reach of the change first. */
    public Map<String, Object> gapList(String system, Long snapshotId, String type) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        Set<Long> affected = affected(s);
        Set<String> zone = zone(g, affected);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Entity gap : g.of("KnowledgeGap")) {
            if (!type.equals(gap.text("gapType"))) {
                continue;
            }
            List<Link> on = g.out("limitsAnalysisOf", gap.id());
            Entity e = on.isEmpty() ? null : g.entities.get(on.get(0).other());
            rows.add(row("name", gap.name(), "reason", gap.text("reason"), "columns", gap.text("columns"), "count", gap.number("count"), "onImpact", onImpact(gap, on, affected, zone),
                    "on", e == null ? null : e.name(), "onKey", e == null ? null : e.natural(), "onType", e == null ? null : e.cls(), "onId", e == null ? null : e.id(),
                    "file", gapFile(gap, e), "line", gapLine(gap), "places", gap.text("places")));
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> !(Boolean) r.get("onImpact")).thenComparing(r -> String.valueOf(r.get("onKey"))).thenComparing(r -> String.valueOf(r.get("name"))));
        Map<String, Object> out = answer(s, "CQ-06");
        out.put("type", type);
        out.put("total", rows.size());
        out.put("gaps", rows);
        return out;
    }

    /** The gap's own place, or the file of what it limits. */
    static String gapFile(Entity gap, Entity on) {
        String own = gap.text("filePath");
        return own != null ? own : on == null ? null : on.text("filePath");
    }

    /** Screen calls loaded before they had a file of their own carry the line of a shared wrapper, which is not in the screen's file. */
    static Number gapLine(Entity gap) {
        return "API_UNMATCHED".equals(gap.text("gapType")) && gap.text("filePath") == null ? null : gap.number("line");
    }

    /** Names of the affected methods as an unresolved call shows them. */
    private static Set<String> zone(OntologyGraph g, Set<Long> affected) {
        Set<String> zone = new HashSet<>();
        for (Long id : affected) {
            Entity e = g.entities.get(id);
            if (e != null && "Method".equals(e.cls())) {
                zone.add(signature(e.natural()));
            }
        }
        return zone;
    }

    /** A gap matters when it limits something affected; an unresolved call when it may call an affected method. */
    private static boolean onImpact(Entity gap, List<Link> on, Set<Long> affected, Set<String> zone) {
        return "CALL_UNRESOLVED".equals(gap.text("gapType")) ? zone.contains(gap.name()) : on.stream().anyMatch(l -> affected.contains(l.other()));
    }

    /** POL-REG-02 (docs/ontology 07, 6.3): whether to advise a full regression, condition by condition. gaps: how many the affected range has. */
    Map<String, Object> regression(String system, long snapshotId) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        RulePolicy.Active rules = policy.active();
        ImpactPropagator.Options o = rules.settings().options();
        Set<Long> affected = affected(s);
        Set<String> zone = zone(g, affected);
        // methods changed in the source, and those of them that still exist
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("be", s.be());
        String changes = " FROM ONT_RELATION h JOIN ONT_ENTITY cs ON cs.ENTITY_ID = h.SOURCE_ID JOIN ONT_ENTITY e ON e.ENTITY_ID = h.TARGET_ID";
        String mine = " WHERE h.REL_NAME = 'containsChange' AND cs.SYSTEM_CODE = :sys AND JSON_VALUE(cs.PROPS_JSON, '$.runId' RETURNING NUMBER) = :be AND JSON_VALUE(e.PROPS_JSON, '$.objType') = 'METHOD'";
        long changed = jdbc.queryForObject("SELECT COUNT(*)" + changes + mine, p, Long.class);
        Set<Long> targets = new HashSet<>(jdbc.queryForList("SELECT r.TARGET_ID" + changes + " JOIN ONT_RELATION r ON r.SOURCE_ID = e.ENTITY_ID AND r.REL_NAME = 'changesEntity'" + mine, p, Long.class));
        long methods = g.of("Method").size();
        List<String> hubs = targets.stream().filter(id -> g.entities.containsKey(id) && g.in("callsMethod", id).stream().map(Link::other).distinct().count() > o.hubCallers())
                .map(id -> g.entities.get(id).name()).sorted().toList();
        // flows of risk H the analysis cannot tell about: reached over candidates only, or not reached but with a call that may lead to the change
        Map<Long, Entity> flows = affectedFlows(s, g);
        Set<Long> hidden = new HashSet<>();
        int gaps = 0;
        for (Entity gap : g.of("KnowledgeGap")) {
            List<Link> on = g.out("limitsAnalysisOf", gap.id());
            if (onImpact(gap, on, affected, zone)) {
                gaps++;
                if ("CALL_UNRESOLVED".equals(gap.text("gapType"))) {
                    on.forEach(l -> hidden.add(l.other()));
                }
            }
        }
        Set<String> unsure = new java.util.TreeSet<>();
        Map<String, String> finalRisk = FlowRisk.levels(jdbc, s.be());
        for (Entity sc : g.of("TestScenario")) {
            for (Link v : g.out("verifiesFlow", sc.id())) {
                if (!"H".equals(finalRisk.getOrDefault(g.entities.get(v.other()).natural(), sc.text("riskLevel")))) {
                    continue;
                }
                Entity found = flows.get(v.other());
                boolean unknown = found != null ? "LOW".equals(found.text("confidence")) : g.out("includesMethod", v.other()).stream().anyMatch(l -> hidden.contains(l.other()));
                if (unknown) {
                    unsure.add(g.entities.get(v.other()).name());
                }
            }
        }
        boolean mass = changed > methods * o.massChangeRatio();
        List<Map<String, Object>> conditions = List.of(
                row("name", "대량 변경", "met", mass, "detail", "바뀐 메서드 " + changed + "개 / 전체 " + methods + "개, 기준 " + Math.round(o.massChangeRatio() * 100) + "% 초과"),
                row("name", "호출하는 곳이 많은 메서드 변경", "met", !hubs.isEmpty(), "detail", hubs.isEmpty() ? "없음 (기준: 호출하는 곳 " + o.hubCallers() + "곳 초과)" : some(hubs)),
                row("name", "리스크 H 흐름의 판단 불가", "met", !unsure.isEmpty(), "detail", unsure.isEmpty() ? "없음" : some(new ArrayList<>(unsure))));
        return row("ruleId", "POL-REG-02", "ruleVersion", rules.versions().get("POL-REG-02"), "recommended", conditions.stream().anyMatch(c -> Boolean.TRUE.equals(c.get("met"))), "conditions", conditions, "gaps", gaps);
    }

    private static String some(List<String> names) {
        return String.join(", ", names.subList(0, Math.min(5, names.size()))) + (names.size() > 5 ? " 외 " + (names.size() - 5) + "개" : "");
    }

    /** CQ-07: test cases to run again, in the order of POL-REG-01. */
    public Map<String, Object> retest(String system, Long snapshotId) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        String since = java.time.LocalDate.now().minusDays(90).toString();
        List<Map<String, Object>> tcs = new ArrayList<>();
        Map<String, String> finalRisk = FlowRisk.levels(jdbc, s.be()); // D7-5; of the scenario when the RUN was not assessed
        affectedFlows(s, g).forEach((flow, found) -> {
            for (Link v : g.in("verifiesFlow", flow)) {
                Entity sc = g.entities.get(v.other());
                for (Link t : g.out("hasTestCase", sc.id())) {
                    Entity tc = g.entities.get(t.other());
                    Map<String, Object> m = row("key", tc.natural(), "name", tc.name(), "scenario", sc.name(), "flow", g.entities.get(flow).name(), "flowKey", g.entities.get(flow).natural(), "level", found.text("level"),
                            "risk", finalRisk.getOrDefault(g.entities.get(flow).natural(), sc.text("riskLevel")), "scenarioRisk", sc.text("riskLevel"));
                    m.putAll(record(g, tc, since));
                    m.putAll(row("confidence", found.text("confidence"), "candidate", "LOW".equals(found.text("confidence")), "priority", tc.text("priority"), "status", tc.text("status"), "path", found.text("path")));
                    tcs.add(m);
                }
            }
        });
        tcs.sort(RETEST_ORDER);
        for (int i = 0; i < tcs.size(); i++) {
            tcs.get(i).put("order", i + 1);
        }
        Map<String, Object> out = answer(s, "CQ-07");
        out.put("ruleId", "POL-REG-01");
        out.put("ruleVersion", policy.active().versions().get("POL-REG-01"));
        out.put("orderBy", "영향 등급 → 최종 리스크 → 미종료 결함 또는 최근 공식 결과 FAIL → 신뢰도 → TC 우선순위 → 최근 90일 실패 수 → TC ID");
        out.put("testCases", tcs);
        return out;
    }

    /** What a test case has shown so far: defects still open, whether its last official result failed, failures since that day. Trials and voided results do not count. */
    private static Map<String, Object> record(OntologyGraph g, Entity tc, String since) {
        Set<Long> open = new HashSet<>();
        Entity last = null;
        int failures = 0;
        for (Link r : g.in("executesCase", tc.id())) {
            Entity e = g.entities.get(r.other());
            g.out("revealsDefect", e.id()).stream().filter(d -> !List.of("CLOSED", "REJECTED").contains(String.valueOf(g.entities.get(d.other()).text("status")))).forEach(d -> open.add(d.other()));
            String at = e.text("executedAt");
            if (at == null || !"OFFICIAL".equals(e.text("kind")) || !e.flag("valid")) {
                continue;
            }
            last = last == null || last.text("executedAt").compareTo(at) < 0 ? e : last;
            failures += "FAIL".equals(e.text("status")) && at.compareTo(since) >= 0 ? 1 : 0;
        }
        return row("openDefects", open.size(), "lastResult", last == null ? null : last.text("status"), "failures90d", failures);
    }

    /** POL-REG-01 (docs/ontology 07, 6.2): one criterion after the other, no weights. */
    static final Comparator<Map<String, Object>> RETEST_ORDER = Comparator.comparingInt((Map<String, Object> m) -> rank("ABCD", m.get("level"))).thenComparingInt(m -> rank("HML", m.get("risk")))
            .thenComparingInt(m -> (Integer) m.get("openDefects") > 0 || "FAIL".equals(m.get("lastResult")) ? 0 : 1).thenComparingInt(m -> rank("HML", m.get("confidence")))
            .thenComparingInt(m -> rank("HML", m.get("priority"))).thenComparing(m -> -(Integer) m.get("failures90d")).thenComparing(m -> (String) m.get("key"));

    /** Place of the first letter in the order; what is not known comes last. */
    private static int rank(String order, Object value) {
        int i = value == null || value.toString().isEmpty() ? -1 : order.indexOf(value.toString().charAt(0));
        return i < 0 ? order.length() : i;
    }

    /** CQ-08: affected flows without a test case, with the screens calling them. */
    public Map<String, Object> untested(String system, Long snapshotId) {
        Snapshot s = snapshot(system, snapshotId);
        OntologyGraph g = graph(s);
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<Long, Entity> flows = affectedFlows(s, g);
        flows.forEach((flow, found) -> {
            boolean tested = g.in("verifiesFlow", flow).stream().anyMatch(v -> g.out("hasTestCase", v.other()).stream().anyMatch(t -> !"RETIRED".equals(g.entities.get(t.other()).text("status"))));
            if (!tested) {
                Entity f = g.entities.get(flow);
                Set<String> screens = new java.util.TreeSet<>();
                for (Link e : g.out("startsAt", flow)) {
                    g.in("callsApi", e.other()).forEach(l -> screens.add(String.valueOf(g.entities.get(l.other()).name())));
                }
                rows.add(row("flow", f.name(), "key", f.natural(), "level", found.text("level"), "confidence", found.text("confidence"), "candidate", "LOW".equals(found.text("confidence")), "screens", new ArrayList<>(screens), "truncated", f.flag("truncated")));
            }
        });
        rows.sort(Comparator.comparing((Map<String, Object> m) -> (String) m.get("level")).thenComparing(m -> (String) m.get("key")));
        Map<String, Object> out = answer(s, "CQ-08");
        out.put("affectedFlows", flows.size());
        out.put("untested", rows);
        return out;
    }

    // ------------------------------------------------------------------ looking around in the latest snapshot

    /** Classes a person looks for by name; changes and findings are asked for as questions. */
    static final List<String> SEARCHABLE = List.of("Method", "SqlStatement", "DbTable", "DbColumn", "EntryPoint", "TransactionFlow", "Screen", "Menu", "JavaType", "TestScenario", "TestCase", "Defect", "Requirement", "BusinessRule", "TestTechnique");
    private static final int PER_RELATION = 50;

    /** Entities of a class whose name or key contains the words; a name that is or starts with them comes first. */
    public Map<String, Object> search(String system, String cls, String words, int limit) {
        if (cls == null || !SEARCHABLE.contains(cls)) {
            throw new AnalyzerException(ErrorCode.API_001, "type은 " + SEARCHABLE + " 중 하나여야 합니다");
        }
        String w = words == null ? "" : words.strip().toUpperCase(java.util.Locale.ROOT);
        if (w.length() < 2) {
            throw new AnalyzerException(ErrorCode.API_001, "검색어는 두 글자 이상 입력하세요");
        }
        Snapshot s = snapshot(system, null);
        int n = Math.max(1, Math.min(100, limit));
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("c", cls).addValue("w", w).addValue("n", n + 1);
        // INSTR takes % and _ as they are; the scope of the key is not part of what is searched
        List<Map<String, Object>> rows = jdbc.query("SELECT ENTITY_ID, ENTITY_KEY, NAME, JSON_VALUE(PROPS_JSON, '$.filePath' RETURNING VARCHAR2(1000)), JSON_VALUE(PROPS_JSON, '$.path' RETURNING VARCHAR2(1000)) FROM ONT_ENTITY"
                + " WHERE SYSTEM_CODE = :sys AND CLASS_NAME = :c AND TO_SNAPSHOT IS NULL AND (INSTR(UPPER(NAME), :w) > 0 OR INSTR(UPPER(SUBSTR(ENTITY_KEY, INSTR(ENTITY_KEY, ':', 1, 2) + 1)), :w) > 0)"
                + " ORDER BY CASE WHEN UPPER(NAME) = :w THEN 0 WHEN INSTR(UPPER(NAME), :w) = 1 THEN 1 WHEN INSTR(UPPER(NAME), :w) > 0 THEN 2 ELSE 3 END, LENGTH(NAME), ENTITY_KEY FETCH FIRST :n ROWS ONLY", p,
                (rs, i) -> row("entityId", rs.getLong(1), "entityKey", rs.getString(2), "key", natural(rs.getString(2)), "name", rs.getString(3), "file", rs.getString(4), "path", rs.getString(5)));
        return row("snapshotId", s.id(), "type", cls, "more", rows.size() > n, "entities", rows.size() > n ? rows.subList(0, n) : rows);
    }

    /** An entity with its properties and the relations at both ends, the first ones of each kind. */
    public Map<String, Object> entity(String system, long entityId) {
        Snapshot s = snapshot(system, null);
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("e", entityId).addValue("n", PER_RELATION);
        List<Entity> l = jdbc.query("SELECT ENTITY_ID, CLASS_NAME, ENTITY_KEY, NAME, PROPS_JSON FROM ONT_ENTITY WHERE ENTITY_ID = :e AND SYSTEM_CODE = :sys", p,
                (rs, i) -> OntologyGraph.entity(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)));
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "개체 없음: " + entityId);
        }
        Entity e = l.get(0);
        Map<String, Map<String, Object>> groups = new LinkedHashMap<>();
        jdbc.query("SELECT * FROM (SELECT x.DIR, x.REL_NAME, x.RELATION_ID, x.QUALIFIER, x.CONFIDENCE, x.ASSERTION_STATUS, o.ENTITY_ID, o.CLASS_NAME, o.ENTITY_KEY, o.NAME,"
                + " COUNT(*) OVER (PARTITION BY x.DIR, x.REL_NAME) AS CNT, ROW_NUMBER() OVER (PARTITION BY x.DIR, x.REL_NAME ORDER BY o.NAME, x.RELATION_ID) AS NO FROM ("
                + "SELECT 'OUT' AS DIR, r.REL_NAME, r.RELATION_ID, r.QUALIFIER, r.CONFIDENCE, r.ASSERTION_STATUS, r.TARGET_ID AS OTHER FROM ONT_RELATION r WHERE r.SOURCE_ID = :e AND r.TO_SNAPSHOT IS NULL"
                + " UNION ALL SELECT 'IN', r.REL_NAME, r.RELATION_ID, r.QUALIFIER, r.CONFIDENCE, r.ASSERTION_STATUS, r.SOURCE_ID FROM ONT_RELATION r WHERE r.TARGET_ID = :e AND r.TO_SNAPSHOT IS NULL) x"
                + " JOIN ONT_ENTITY o ON o.ENTITY_ID = x.OTHER) WHERE NO <= :n ORDER BY DIR DESC, REL_NAME, NO", p, rs -> {
            Map<String, Object> g = groups.get(rs.getString(1) + rs.getString(2));
            if (g == null) {
                g = row("direction", rs.getString(1), "relation", rs.getString(2), "count", rs.getLong(11), "items", new ArrayList<Map<String, Object>>());
                groups.put(rs.getString(1) + rs.getString(2), g);
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) g.get("items");
            items.add(row("relationId", rs.getLong(3), "qualifier", rs.getString(4), "confidence", rs.getString(5), "status", rs.getString(6), "entityId", rs.getLong(7), "type", rs.getString(8),
                    "key", natural(rs.getString(9)), "name", rs.getString(10)));
        });
        Object closed = jdbc.queryForMap("SELECT TO_SNAPSHOT FROM ONT_ENTITY WHERE ENTITY_ID = :e", p).get("TO_SNAPSHOT");
        return row("snapshotId", s.id(), "entityId", e.id(), "type", e.cls(), "entityKey", e.key(), "key", e.natural(), "name", e.name(), "closedAt", closed, "props", e.props(),
                "relations", new ArrayList<>(groups.values()));
    }

    // ------------------------------------------------------------------ evidence

    /** Where a relation comes from: every evidence observed for it, the latest one first, and what people decided on it. */
    public Map<String, Object> evidence(String system, long relationId) {
        MapSqlParameterSource p = new MapSqlParameterSource("s", system).addValue("r", relationId);
        List<Map<String, Object>> l = jdbc.query("SELECT r.REL_NAME, r.QUALIFIER, a.ENTITY_KEY, b.ENTITY_KEY, r.ASSERTION_STATUS, r.CONFIDENCE, r.SOURCE_TYPE, r.EVIDENCE, r.FROM_SNAPSHOT, r.TO_SNAPSHOT FROM ONT_RELATION r"
                + " JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID WHERE r.RELATION_ID = :r AND r.SYSTEM_CODE = :s", p, (rs, i) -> row("relationId", relationId,
                "relation", rs.getString(1), "qualifier", rs.getString(2), "source", rs.getString(3), "target", rs.getString(4), "status", rs.getString(5), "confidence", rs.getString(6), "sourceType", rs.getString(7),
                "sourceName", rs.getString(8), "fromSnapshot", rs.getLong(9), "toSnapshot", rs.getObject(10)));
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "관계 없음: " + relationId);
        }
        Map<String, Object> out = l.get(0);
        out.put("evidence", jdbc.query("SELECT e.SNAPSHOT_ID, e.RUN_ID, e.SOURCE_TYPE, e.SOURCE_NAME, e.FILE_PATH, e.LINE_NO, e.CONTENT_HASH, e.RULE_ID, e.RULE_VERSION,"
                + " CASE e.RUN_ID WHEN s.BE_RUN_ID THEN s.BE_TOOL_VERSION WHEN s.FE_RUN_ID THEN s.FE_TOOL_VERSION END FROM ONT_EVIDENCE e JOIN ONT_SNAPSHOT s ON s.SNAPSHOT_ID = e.SNAPSHOT_ID"
                + " WHERE e.RELATION_ID = :r ORDER BY e.SNAPSHOT_ID DESC", p, (rs, i) -> row("snapshotId", rs.getLong(1), "runId", rs.getObject(2), "sourceType", rs.getString(3), "sourceName", rs.getString(4),
                "file", rs.getString(5), "line", rs.getObject(6), "contentHash", rs.getString(7), "ruleId", rs.getString(8), "ruleVersion", rs.getString(9), "extractorVersion", rs.getString(10))));
        out.put("decisions", OntologyDecisionService.of(jdbc, relationId));
        return out;
    }

    // ------------------------------------------------------------------ equivalence (docs/ontology 08, 7장)

    /** The impact rules over the graph of the ontology against the backend items the analysis stored for the same RUN. */
    public Map<String, Object> equivalence(String system, Long snapshotId) {
        Snapshot s = snapshot(system, snapshotId);
        List<Entity> changes = new ArrayList<>();
        Map<Long, List<Long>> targets = new HashMap<>();
        jdbc.query("SELECT e.ENTITY_ID, e.CLASS_NAME, e.ENTITY_KEY, e.NAME, e.PROPS_JSON, r.TARGET_ID FROM ONT_RELATION h JOIN ONT_ENTITY cs ON cs.ENTITY_ID = h.SOURCE_ID JOIN ONT_ENTITY e ON e.ENTITY_ID = h.TARGET_ID"
                + " LEFT JOIN ONT_RELATION r ON r.SOURCE_ID = e.ENTITY_ID AND r.REL_NAME = 'changesEntity' WHERE h.REL_NAME = 'containsChange' AND cs.SYSTEM_CODE = :sys"
                + " AND JSON_VALUE(cs.PROPS_JSON, '$.runId' RETURNING NUMBER) = :be", new MapSqlParameterSource("sys", system).addValue("be", s.be()), rs -> {
            Entity e = OntologyGraph.entity(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
            long t = rs.getLong(6);
            boolean linked = !rs.wasNull();
            if (!targets.containsKey(e.id())) {
                changes.add(e);
                targets.put(e.id(), new ArrayList<>());
            }
            if (linked) {
                targets.get(e.id()).add(t);
            }
        });
        if (changes.isEmpty()) {
            return row("snapshotId", s.id(), "beRunId", s.be(), "comparable", false, "message", "이 스냅샷의 백엔드 RUN에는 소스 변경이 없습니다");
        }
        changes.sort(Comparator.comparing(c -> Long.valueOf(c.text("chgId"))));
        Long base = jdbc.queryForObject("SELECT MAX(o.SNAPSHOT_ID) FROM ONT_SNAPSHOT o WHERE o.SYSTEM_CODE = :sys AND o.STATUS = 'LOADED' AND o.SNAPSHOT_ID < :snap",
                new MapSqlParameterSource("sys", system).addValue("snap", s.id()), Long.class);
        Set<String> gone = new HashSet<>();
        for (Entity c : changes) {
            boolean method = "METHOD".equals(c.text("objType")) && List.of("REMOVED", "SIGNATURE_CHANGED", "MOVED").contains(c.text("changeType"));
            if (method) {
                gone.add("method:" + system + ":" + (c.text("beforeKey") != null ? c.text("beforeKey") : c.text("objKey")));
            } else if ("SQL".equals(c.text("objType")) && "REMOVED".equals(c.text("changeType"))) {
                gone.add("sql:" + system + ":" + c.text("objKey"));
            }
        }
        OntologyGraph g = new OntologyGraph(jdbc, system, s.id(), true, changes, base == null ? Map.of() : callersAt(system, base, gone, "callsMethod"),
                base == null ? Map.of() : callersAt(system, base, gone, "executesSql"));
        List<Change> cs = new ArrayList<>();
        for (Entity c : changes) {
            String cls = switch (c.text("objType")) {
                case "METHOD", "ENTRY" -> "method";
                case "SQL" -> "sql";
                default -> null;
            };
            Entity t = cls == null || "REMOVED".equals(c.text("changeType")) ? null : g.byKey.get(cls + ":" + system + ":" + c.text("objKey"));
            cs.add(new Change(Long.parseLong(c.text("chgId")), c.text("domain"), c.text("objType"), c.text("changeType"), c.name(), c.text("objKey"), t == null ? null : t.id(),
                    c.text("filePath"), c.text("detail"), c.text("beforeKey")));
        }
        Map<String, String> mine = new TreeMap<>();
        for (Item i : ImpactPropagator.propagate(g.impact, cs, settingsOf(s.be()).options()).items()) {
            mine.put(i.objType() + "|" + i.key(), i.level() + " " + i.conf() + " " + i.distance());
        }
        Map<String, String> theirs = new TreeMap<>();
        jdbc.query("SELECT OBJ_TYPE, OBJ_KEY, IMPACT_LEVEL, CONFIDENCE, DISTANCE FROM TB_IMPACT_ITEM WHERE RUN_ID = :r AND DOMAIN = 'BACKEND'", Map.of("r", s.be()), rs -> {
            theirs.put(rs.getString(1) + "|" + rs.getString(2), rs.getString(3) + " " + rs.getString(4) + " " + rs.getInt(5));
        });
        List<String> onlyOntology = mine.keySet().stream().filter(k -> !theirs.containsKey(k)).toList();
        List<String> onlyAnalysis = theirs.keySet().stream().filter(k -> !mine.containsKey(k)).toList();
        List<String> different = mine.entrySet().stream().filter(e -> theirs.containsKey(e.getKey()) && !theirs.get(e.getKey()).equals(e.getValue()))
                .map(e -> e.getKey() + ": 분석 " + theirs.get(e.getKey()) + " / 온톨로지 " + e.getValue()).toList();
        return row("snapshotId", s.id(), "beRunId", s.be(), "comparable", true, "changes", cs.size(), "analysis", theirs.size(), "ontology", mine.size(),
                "same", mine.size() - onlyOntology.size() - different.size(), "onlyOntology", onlyOntology, "onlyAnalysis", onlyAnalysis, "different", different);
    }

    /** The policies the stored calculation of a RUN ran with. */
    private RulePolicy.Settings settingsOf(long run) {
        List<String> l = jdbc.queryForList("SELECT JSON_SERIALIZE(IMPACT_SUMMARY_JSON RETURNING VARCHAR2(32767)) FROM TB_CHG_RUN WHERE RUN_ID = :r AND IMPACT_SUMMARY_JSON IS NOT NULL", Map.of("r", run), String.class);
        return RulePolicy.settingsOf(l.isEmpty() ? null : com.testmanager.analyzer.common.JsonUtil.toMap(l.get(0)));
    }

    /** Callers of methods (or methods executing SQL) in an earlier snapshot, by natural key. */
    private Map<String, List<String>> callersAt(String system, long snapshot, Collection<String> keys, String rel) {
        Map<String, List<String>> m = new HashMap<>();
        Map<Long, String> past = OntologyGraph.pastKeys(jdbc, system, snapshot);
        jdbc.query("SELECT t.ENTITY_KEY, c.ENTITY_KEY, t.ENTITY_ID, c.ENTITY_ID FROM ONT_RELATION r JOIN ONT_ENTITY t ON t.ENTITY_ID = r.TARGET_ID JOIN ONT_ENTITY c ON c.ENTITY_ID = r.SOURCE_ID"
                + " WHERE r.SYSTEM_CODE = :sys AND r.REL_NAME = :rel AND r.ANALYZED_STATUS <> 'CANDIDATE' AND " + OntologyGraph.validAt("r", "RELATION", "RELATION_ID"),
                new MapSqlParameterSource("sys", system).addValue("rel", rel).addValue("snap", snapshot), rs -> {
            String key = past.getOrDefault(rs.getLong(3), rs.getString(1));
            if (keys.contains(key)) {
                m.computeIfAbsent(natural(key), k -> new ArrayList<>()).add(natural(past.getOrDefault(rs.getLong(4), rs.getString(2))));
            }
        });
        return m;
    }

    // ------------------------------------------------------------------ helpers

    Snapshot snapshot(String system, Long id) {
        List<Snapshot> l = jdbc.query("SELECT SNAPSHOT_ID, BE_RUN_ID, FE_RUN_ID, TO_CHAR(LOADED_AT, 'YYYY-MM-DD HH24:MI:SS.FF3') FROM ONT_SNAPSHOT WHERE SYSTEM_CODE = :s AND STATUS = 'LOADED'"
                + " AND (:id IS NULL OR SNAPSHOT_ID = :id) ORDER BY SNAPSHOT_ID DESC FETCH FIRST 1 ROW ONLY", new MapSqlParameterSource("s", system).addValue("id", id, java.sql.Types.NUMERIC), (rs, n) -> {
            long fe = rs.getLong(3);
            return new Snapshot(rs.getLong(1), system, rs.getLong(2), rs.wasNull() ? null : fe, rs.getString(4));
        });
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "적재된 온톨로지 스냅샷이 없습니다: " + system + (id == null ? "" : " #" + id));
        }
        return l.get(0);
    }

    OntologyGraph graph(Snapshot s) {
        String key = s.id() + "|" + s.loadedAt() + "|" + jdbc.queryForObject("SELECT NVL(MAX(ACTION_LOG_ID), 0) FROM ONT_ACTION_LOG WHERE SYSTEM_CODE = :s", Map.of("s", s.system()), Long.class);
        Cached c = cached;
        if (c != null && c.key().equals(key)) {
            return c.graph();
        }
        synchronized (this) {
            if (cached == null || !cached.key().equals(key)) {
                cached = new Cached(key, new OntologyGraph(jdbc, s.system(), s.id(), false, List.of(), Map.of(), Map.of()));
            }
            return cached.graph();
        }
    }

    /** Findings of the snapshot's RUNs. */
    private List<Entity> findings(Snapshot s, String objType) {
        List<Entity> l = new ArrayList<>();
        jdbc.query("SELECT ENTITY_ID, ENTITY_KEY, NAME, PROPS_JSON FROM ONT_ENTITY WHERE SYSTEM_CODE = :sys AND CLASS_NAME = 'ImpactFinding' AND (:t IS NULL OR JSON_VALUE(PROPS_JSON, '$.objType') = :t)"
                + " AND REGEXP_SUBSTR(ENTITY_KEY, '^finding:[^|]*-([0-9]+)\\|', 1, 1, NULL, 1) IN (TO_CHAR(:be), TO_CHAR(:fe))", scope(s).addValue("t", objType), rs -> {
            l.add(OntologyGraph.entity(rs.getLong(1), "ImpactFinding", rs.getString(2), rs.getString(3), rs.getString(4)));
        });
        return l;
    }

    private static MapSqlParameterSource scope(Snapshot s) {
        return new MapSqlParameterSource("sys", s.system()).addValue("be", s.be()).addValue("fe", s.fe(), java.sql.Types.NUMERIC);
    }

    private Set<Long> affected(Snapshot s) {
        return new HashSet<>(jdbc.queryForList("SELECT DISTINCT r.TARGET_ID FROM ONT_ENTITY f JOIN ONT_RELATION r ON r.SOURCE_ID = f.ENTITY_ID AND r.REL_NAME = 'affectsEntity'"
                + " WHERE f.SYSTEM_CODE = :sys AND f.CLASS_NAME = 'ImpactFinding' AND REGEXP_SUBSTR(f.ENTITY_KEY, '^finding:[^|]*-([0-9]+)\\|', 1, 1, NULL, 1) IN (TO_CHAR(:be), TO_CHAR(:fe))",
                scope(s), Long.class));
    }

    /** Flow → its finding: level and confidence (LOW: reached over candidates only). */
    Map<Long, Entity> affectedFlows(Snapshot s, OntologyGraph g) {
        Map<Long, Entity> m = new LinkedHashMap<>();
        for (Entity f : findings(s, "ENTRY")) {
            Entity flow = g.byKey.get("flow:" + s.system() + ":" + f.key().substring(f.key().indexOf("|ENTRY|") + 7));
            if (flow != null) {
                m.merge(flow.id(), f, (a, b) -> a.text("level").compareTo(b.text("level")) <= 0 ? a : b);
            }
        }
        return m;
    }

    private static List<Entity> entries(OntologyGraph g, long methodId) {
        return g.in("invokesHandler", methodId).stream().map(l -> g.entities.get(l.other())).toList();
    }

    private static boolean linked(List<Link> l, long id) {
        return l.stream().anyMatch(x -> x.other() == id);
    }

    /** "a.b.C#save(String,int)" → "save/2", the name of a CALL_UNRESOLVED gap. */
    static String signature(String methodKey) {
        String sig = methodKey.substring(methodKey.indexOf('#') + 1);
        int open = sig.indexOf('(');
        if (open < 0) {
            return sig;
        }
        String args = sig.substring(open + 1, Math.max(open + 1, sig.lastIndexOf(')')));
        int n = args.isBlank() ? 0 : 1;
        int depth = 0;
        for (char c : args.toCharArray()) {
            depth += c == '<' ? 1 : c == '>' ? -1 : 0;
            n += c == ',' && depth == 0 ? 1 : 0;
        }
        return sig.substring(0, open) + "/" + n;
    }

    private static String scope(OntologyGraph g, long id) {
        String k = g.entities.get(id).key();
        return k.substring(k.indexOf(':') + 1, k.indexOf(':', k.indexOf(':') + 1));
    }

    private static String natural(String key) {
        return key.substring(key.indexOf(':', key.indexOf(':') + 1) + 1);
    }

    private static String weaker(String a, String b) {
        List<String> order = List.of("HIGH", "MEDIUM", "LOW");
        return order.indexOf(a) >= order.indexOf(b) ? a : b;
    }

    static Map<String, Object> answer(Snapshot s, String question) {
        return row("question", question, "snapshotId", s.id(), "beRunId", s.be(), "feRunId", s.fe());
    }

    static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
