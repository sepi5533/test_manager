package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.impact.ImpactPropagator;
import com.testmanager.analyzer.impact.SqlTableExtractor;

/**
 * The graph of a snapshot read back from the ontology store, in the form the impact rules take. IDs are entity IDs. Which entities and
 * relations are there is that of the snapshot; their properties are the latest ones.
 */
final class OntologyGraph {

    record Entity(long id, String cls, String key, String name, Map<String, Object> props) {
        /** The key without class and scope. */
        String natural() {
            return key.substring(key.indexOf(':', key.indexOf(':') + 1) + 1);
        }

        String text(String prop) {
            Object v = props.get(prop);
            return v == null ? null : String.valueOf(v);
        }

        Integer number(String prop) {
            return props.get(prop) instanceof Number n ? n.intValue() : null;
        }

        boolean flag(String prop) {
            return Boolean.TRUE.equals(props.get(prop));
        }
    }

    /** How sure a relation is: what a person confirmed is a fact, whatever the analyzer thought of it; a review that is due makes it weaker again. */
    static String strength(String conf, String status) {
        return "CONFIRMED".equals(status) ? "HIGH" : "REVIEW_REQUIRED".equals(status) && "LOW".equals(conf) ? "MEDIUM" : conf;
    }

    /** A relation seen from one end. */
    record Link(long other, String qualifier, String conf, String status) {
        boolean candidate() {
            return "CANDIDATE".equals(status);
        }

        boolean reviewRequired() {
            return "REVIEW_REQUIRED".equals(status);
        }
    }

    /** Rows valid at snapshot :snap: the current interval, or a past one of something that came back. */
    static String validAt(String alias, String kind, String id) {
        return "(" + alias + ".FROM_SNAPSHOT <= :snap AND (" + alias + ".TO_SNAPSHOT IS NULL OR " + alias + ".TO_SNAPSHOT > :snap) OR EXISTS (SELECT 1 FROM ONT_VALIDITY v"
                + " WHERE v.OWNER_KIND = '" + kind + "' AND v.OWNER_ID = " + alias + "." + id + " AND v.FROM_SNAPSHOT <= :snap AND v.TO_SNAPSHOT > :snap))";
    }

    /** Entities whose key at snapshot :snap was another one than now (docs/ontology 03, 5장). */
    static Map<Long, String> pastKeys(NamedParameterJdbcTemplate jdbc, String system, long snapshot) {
        Map<Long, String> m = new HashMap<>();
        jdbc.query("SELECT a.ENTITY_ID, MIN(a.ALIAS_KEY) KEEP (DENSE_RANK FIRST ORDER BY a.UNTIL_SNAPSHOT) FROM ONT_ENTITY_ALIAS a JOIN ONT_ENTITY e ON e.ENTITY_ID = a.ENTITY_ID"
                + " WHERE e.SYSTEM_CODE = :sys AND a.UNTIL_SNAPSHOT > :snap GROUP BY a.ENTITY_ID", new MapSqlParameterSource("sys", system).addValue("snap", snapshot), rs -> {
            m.put(rs.getLong(1), rs.getString(2));
        });
        return m;
    }

    final long snapshotId;
    final Map<Long, Entity> entities = new HashMap<>();
    final Map<String, Entity> byKey = new HashMap<>();
    private final Map<String, Long> aliases = new HashMap<>();
    private final Map<String, Map<Long, List<Link>>> out = new HashMap<>();
    private final Map<String, Map<Long, List<Link>>> in = new HashMap<>();
    final ImpactPropagator.Graph impact;

    /** Classes and relations of the code, screens and tests; columns, changes and findings are asked for directly. */
    private static final List<String> CLASSES = List.of("Method", "SqlStatement", "DbTable", "EntryPoint", "TransactionFlow", "Screen", "Menu", "TestScenario",
            "TestCase", "JavaType", "KnowledgeGap", "Defect", "TestResult", "Requirement", "BusinessRule", "CodeValue", "TestTechnique");
    private static final List<String> RELATIONS = List.of("callsMethod", "implementsMethod", "executesSql", "readsTable", "writesTable", "startsAt", "invokesHandler", "includesMethod",
            "includesSql", "verifiesFlow", "hasTestCase", "callsApi", "reachesScreen", "includesScreen", "usesType", "limitsAnalysisOf", "executesCase", "revealsDefect",
            "checksTable", "coversRequirement", "governsFlow", "comparesCode", "exercisesRule", "requiresTechnique", "appliesTechnique");

    /** analyzed: as the analyzer found it, without the decisions of people. */
    OntologyGraph(NamedParameterJdbcTemplate jdbc, String system, long snapshotId, boolean analyzed, List<Entity> changes, Map<String, List<String>> baseCallers,
                  Map<String, List<String>> baseSqlMethods) {
        this.snapshotId = snapshotId;
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("snap", snapshotId).addValue("c", CLASSES).addValue("r", RELATIONS);
        jdbc.getJdbcTemplate().setFetchSize(2000);
        Map<Long, String> past = pastKeys(jdbc, system, snapshotId);
        jdbc.query("SELECT e.ENTITY_ID, e.CLASS_NAME, e.ENTITY_KEY, e.NAME, e.PROPS_JSON FROM ONT_ENTITY e WHERE e.SYSTEM_CODE = :sys AND e.CLASS_NAME IN (:c) AND "
                + validAt("e", "ENTITY", "ENTITY_ID"), p, rs -> {
            add(entity(rs.getLong(1), rs.getString(2), past.getOrDefault(rs.getLong(1), rs.getString(3)), rs.getString(4), rs.getString(5)));
        });
        jdbc.query("SELECT a.ALIAS_KEY, a.ENTITY_ID, e.ENTITY_KEY FROM ONT_ENTITY_ALIAS a JOIN ONT_ENTITY e ON e.ENTITY_ID = a.ENTITY_ID WHERE e.SYSTEM_CODE = :sys ORDER BY a.UNTIL_SNAPSHOT", p, rs -> {
            aliases.put(rs.getString(1), rs.getLong(2));
            aliases.put(rs.getString(3), rs.getLong(2)); // the present key, asked of an earlier snapshot
        });
        String status = analyzed ? "r.ANALYZED_STATUS" : "r.ASSERTION_STATUS";
        jdbc.query("SELECT r.REL_NAME, r.SOURCE_ID, r.TARGET_ID, r.QUALIFIER, r.CONFIDENCE, " + status + " FROM ONT_RELATION r WHERE r.SYSTEM_CODE = :sys AND r.REL_NAME IN (:r)"
                + " AND " + status + " <> 'REJECTED' AND NOT (" + status + " = 'CANDIDATE' AND r.REL_NAME IN ('executesSql', 'readsTable', 'writesTable')) AND " + validAt("r", "RELATION", "RELATION_ID"), p, rs -> {
            String rel = rs.getString(1);
            long s = rs.getLong(2);
            long t = rs.getLong(3);
            String q = rs.getString(4);
            String st = rs.getString(6);
            if (analyzed && "verifiesFlow".equals(rel) && OntologyMapping.ALIAS.equals(q)) {
                return;
            }
            link(rel, s, t, q, strength(rs.getString(5), st), st);
        });
        this.impact = impactGraph(changes, baseCallers, baseSqlMethods);
    }

    /** A graph put together by hand, for tests of the questions. */
    OntologyGraph(Collection<Entity> entities, List<Object[]> links) {
        this.snapshotId = 0;
        entities.forEach(this::add);
        links.forEach(l -> link((String) l[0], (Long) l[1], (Long) l[2], (String) l[3], (String) l[4], (String) l[5]));
        this.impact = null;
    }

    private void add(Entity e) {
        entities.put(e.id(), e);
        byKey.put(e.key(), e);
    }

    private void link(String rel, long s, long t, String qualifier, String conf, String status) {
        out.computeIfAbsent(rel, k -> new HashMap<>()).computeIfAbsent(s, k -> new ArrayList<>(4)).add(new Link(t, qualifier, conf, status));
        in.computeIfAbsent(rel, k -> new HashMap<>()).computeIfAbsent(t, k -> new ArrayList<>(4)).add(new Link(s, qualifier, conf, status));
    }

    static Entity entity(long id, String cls, String key, String name, String props) {
        return new Entity(id, cls, key, name, props == null ? Map.of() : JsonUtil.toMap(props));
    }

    /** The entity with this key, or the one that had it before or got it later. */
    Entity find(String key) {
        Entity e = byKey.get(key);
        return e != null || !aliases.containsKey(key) ? e : entities.get(aliases.get(key));
    }

    List<Link> out(String rel, long id) {
        return out.getOrDefault(rel, Map.of()).getOrDefault(id, List.of());
    }

    List<Link> in(String rel, long id) {
        return in.getOrDefault(rel, Map.of()).getOrDefault(id, List.of());
    }

    List<Entity> of(String cls) {
        return entities.values().stream().filter(e -> e.cls().equals(cls)).toList();
    }

    private ImpactPropagator.Graph impactGraph(List<Entity> changes, Map<String, List<String>> baseCallers, Map<String, List<String>> baseSqlMethods) {
        Map<Long, ImpactPropagator.Method> methods = new HashMap<>();
        Map<Long, ImpactPropagator.Sql> sqls = new HashMap<>();
        Map<Long, List<SqlTableExtractor.Use>> tables = new HashMap<>();
        Map<Long, ImpactPropagator.Flow> flows = new HashMap<>();
        Map<String, Long> methodByKey = new HashMap<>();
        for (Entity e : entities.values()) {
            if ("Method".equals(e.cls())) {
                methodByKey.put(e.natural(), e.id());
                methods.put(e.id(), new ImpactPropagator.Method(e.id(), e.natural(), e.name(), e.text("filePath"), e.number("line"), e.text("entry"), e.flag("abstract")));
            } else if ("SqlStatement".equals(e.cls())) {
                sqls.put(e.id(), new ImpactPropagator.Sql(e.id(), e.natural(), e.text("stmtType"), e.text("filePath"), e.number("line")));
                List<SqlTableExtractor.Use> uses = new ArrayList<>();
                out("writesTable", e.id()).forEach(l -> uses.add(new SqlTableExtractor.Use(entities.get(l.other()).text("rawName"), "WRITE", l.conf())));
                out("readsTable", e.id()).forEach(l -> uses.add(new SqlTableExtractor.Use(entities.get(l.other()).text("rawName"), "READ", l.conf())));
                tables.put(e.id(), uses);
            }
        }
        List<ImpactPropagator.Scenario> scenarios = new ArrayList<>();
        for (Entity e : entities.values()) {
            if ("TransactionFlow".equals(e.cls())) { // its natural key is the key of the entry method: two methods may share one URL
                Long m = methodByKey.get(e.natural());
                flows.put(e.id(), new ImpactPropagator.Flow(e.id(), m == null ? -1 : m, e.text("flowKeyHash")));
                for (Link l : in("verifiesFlow", e.id())) {
                    Entity s = entities.get(l.other());
                    List<Entity> tcs = out("hasTestCase", s.id()).stream().map(x -> entities.get(x.other())).sorted(java.util.Comparator.comparing(Entity::key)).toList();
                    scenarios.add(new ImpactPropagator.Scenario(s.natural(), e.text("flowKeyHash"), s.name(), tcs.stream().map(Entity::natural).toList(),
                            tcs.stream().map(Entity::name).toList()));
                }
            }
        }
        List<ImpactPropagator.Call> calls = new ArrayList<>();
        out.getOrDefault("callsMethod", Map.of()).forEach((s, l) -> l.forEach(x -> calls.add(new ImpactPropagator.Call(s, x.other(), x.conf()))));
        // uses of the types whose members changed
        Map<String, List<ImpactPropagator.Ref>> refs = new HashMap<>();
        Map<String, List<Long>> params = new HashMap<>();
        for (Entity c : changes) {
            if (!"MEMBER".equals(c.text("objType"))) {
                continue;
            }
            String type = c.text("objKey").split("\\|", -1)[1];
            Entity t = refs.containsKey(type) ? null : entities.values().stream().filter(e -> "JavaType".equals(e.cls()) && e.natural().equals(type)).findFirst().orElse(null);
            if (t == null) {
                continue;
            }
            refs.put(type, new ArrayList<>());
            for (Link l : in("usesType", t.id())) {
                String[] q = l.qualifier().split("\\|", -1);
                if ("PARAM".equals(q[0])) {
                    params.computeIfAbsent(type, k -> new ArrayList<>()).add(l.other());
                } else {
                    refs.get(type).add(new ImpactPropagator.Ref(l.other(), q[0], q[1].isEmpty() ? null : q[1], q[2].isEmpty() ? null : Integer.valueOf(q[2])));
                }
            }
        }
        return new ImpactPropagator.Graph(methods, calls, sqls, ids(in, "executesSql"), tables, flows, ids(in, "includesMethod"), ids(in, "includesSql"), scenarios,
                List.of(), baseCallers, baseSqlMethods, new ImpactPropagator.Members(refs, params), overrides());
    }

    /** Method → methods it overrides as declared in the source; null when the snapshot has only the pairs guessed from signatures. */
    private Map<Long, List<Long>> overrides() {
        Map<Long, List<Long>> m = new HashMap<>();
        out.getOrDefault("implementsMethod", Map.of()).forEach((id, links) -> links.stream().filter(l -> OntologyMapping.OVERRIDE.equals(l.qualifier()))
                .forEach(l -> m.computeIfAbsent(id, k -> new ArrayList<>()).add(l.other())));
        return m.isEmpty() ? null : m;
    }

    private static Map<Long, List<Long>> ids(Map<String, Map<Long, List<Link>>> side, String rel) {
        Map<Long, List<Long>> m = new HashMap<>();
        side.getOrDefault(rel, Collections.emptyMap()).forEach((k, v) -> m.put(k, v.stream().map(Link::other).toList()));
        return m;
    }
}
