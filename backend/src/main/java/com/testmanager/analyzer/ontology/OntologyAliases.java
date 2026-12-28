package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * An entity whose key changed stays the same entity (docs/ontology 03, 5장): it takes the new key and keeps the old one as an alias. Only for
 * methods the analyzer itself followed (moved, signature changed) and the flows that start at them; anything less sure is left as two entities.
 */
final class OntologyAliases {

    /** from, to: keys without class and scope. */
    record Rename(String from, String to, String reason) {
    }

    private OntologyAliases() {
    }

    /** Runs when the entities are staged and before the relations are: these look up the keys. Binds :sys, :be, :snap. */
    static Map<String, Object> follow(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        List<Rename> found = jdbc.query("SELECT DISTINCT JSON_VALUE(DETAIL_JSON, '$.beforeKey' RETURNING VARCHAR2(4000)), OBJ_KEY, CHANGE_TYPE FROM TB_CHG_ITEM WHERE RUN_ID = :be AND OBJ_TYPE = 'METHOD'"
                + " AND CHANGE_TYPE IN ('MOVED', 'SIGNATURE_CHANGED')", p, (rs, i) -> new Rename(rs.getString(1), rs.getString(2), "MOVED".equals(rs.getString(3)) ? "이동" : "시그니처 변경"));
        List<Rename> todo = oneToOne(found);
        int methods = 0;
        int flows = 0;
        // a → b, b → c: the key b is free only after the second one
        for (boolean moved = true; moved && !todo.isEmpty();) {
            moved = false;
            for (Rename r : new ArrayList<>(todo)) {
                boolean flow = sameEntry(jdbc, p, r);
                if (rename(jdbc, p, "method", r)) {
                    todo.remove(r);
                    moved = true;
                    methods++;
                    flows += flow && rename(jdbc, p, "flow", r) ? 1 : 0;
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("methods", methods);
        out.put("flows", flows);
        // a pair loaded again was followed the first time
        out.put("notFollowed", found.stream().filter(r -> r.from() == null || jdbc.queryForObject("SELECT COUNT(*) FROM ONT_ENTITY_ALIAS WHERE KEY_HASH = STANDARD_HASH(CAST(:old AS VARCHAR2(4000)), 'SHA256')",
                keys(p, "method", r), Long.class) == 0).count());
        return out;
    }

    /** Without the renames that share an old or a new key: which one is the entity is not known. */
    static List<Rename> oneToOne(List<Rename> l) {
        Map<String, Integer> from = new HashMap<>();
        Map<String, Integer> to = new HashMap<>();
        l.forEach(r -> {
            from.merge(String.valueOf(r.from()), 1, Integer::sum);
            to.merge(r.to(), 1, Integer::sum);
        });
        Set<Rename> out = new java.util.LinkedHashSet<>();
        for (Rename r : l) {
            if (r.from() != null && !r.from().equals(r.to()) && from.get(r.from()) == 1 && to.get(r.to()) == 1) {
                out.add(r);
            }
        }
        return new ArrayList<>(out);
    }

    /** The flow is the same when both methods handle the same request and each is the only one that does. */
    private static boolean sameEntry(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p, Rename r) {
        MapSqlParameterSource q = keys(p, "method", r);
        List<String> before = jdbc.queryForList("SELECT JSON_VALUE(x.PROPS_JSON, '$.entry') FROM ONT_ENTITY e JOIN ONT_ENTITY x ON x.SYSTEM_CODE = e.SYSTEM_CODE AND x.CLASS_NAME = 'Method' AND x.TO_SNAPSHOT IS NULL"
                + " AND JSON_VALUE(x.PROPS_JSON, '$.entry') = JSON_VALUE(e.PROPS_JSON, '$.entry') WHERE e.KEY_HASH = STANDARD_HASH(CAST(:old AS VARCHAR2(4000)), 'SHA256')", q, String.class);
        List<String> after = jdbc.queryForList("SELECT JSON_VALUE(x.PROPS_JSON, '$.entry') FROM ONT_STG_ENTITY e JOIN ONT_STG_ENTITY x ON x.CLASS_NAME = 'Method'"
                + " AND JSON_VALUE(x.PROPS_JSON, '$.entry') = JSON_VALUE(e.PROPS_JSON, '$.entry') WHERE e.KEY_HASH = STANDARD_HASH(CAST(:new AS VARCHAR2(4000)), 'SHA256')", q, String.class);
        return before.size() == 1 && before.equals(after) && new HashSet<>(before).size() == 1;
    }

    /** False when the old key is not a present entity, the new one is taken, or the pair does not have the new one. */
    private static boolean rename(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p, String prefix, Rename r) {
        MapSqlParameterSource q = keys(p, prefix, r);
        List<Long> id = jdbc.queryForList("SELECT e.ENTITY_ID FROM ONT_ENTITY e WHERE e.KEY_HASH = STANDARD_HASH(CAST(:old AS VARCHAR2(4000)), 'SHA256') AND e.TO_SNAPSHOT IS NULL AND e.FROM_SNAPSHOT < :snap"
                + " AND NOT EXISTS (SELECT 1 FROM ONT_ENTITY x WHERE x.KEY_HASH = STANDARD_HASH(CAST(:new AS VARCHAR2(4000)), 'SHA256'))"
                + " AND EXISTS (SELECT 1 FROM ONT_STG_ENTITY s WHERE s.KEY_HASH = STANDARD_HASH(CAST(:new AS VARCHAR2(4000)), 'SHA256'))", q, Long.class);
        if (id.isEmpty()) {
            return false;
        }
        q.addValue("id", id.get(0)).addValue("why", r.reason() + " (RUN " + p.getValue("be") + ")");
        jdbc.update("INSERT INTO ONT_ENTITY_ALIAS (ENTITY_ID, UNTIL_SNAPSHOT, ALIAS_KEY, KEY_HASH, REASON) SELECT ENTITY_ID, :snap, ENTITY_KEY, KEY_HASH, :why FROM ONT_ENTITY WHERE ENTITY_ID = :id", q);
        jdbc.update("UPDATE ONT_ENTITY SET ENTITY_KEY = :new, KEY_HASH = STANDARD_HASH(CAST(:new AS VARCHAR2(4000)), 'SHA256') WHERE ENTITY_ID = :id", q);
        // what people decided goes with the entity; TARGET_KEY keeps the words of the time
        for (String end : List.of("SOURCE_KEY_HASH", "TARGET_KEY_HASH")) {
            jdbc.update("UPDATE ONT_DECISION SET " + end + " = STANDARD_HASH(CAST(:new AS VARCHAR2(4000)), 'SHA256') WHERE " + end + " = STANDARD_HASH(CAST(:old AS VARCHAR2(4000)), 'SHA256')", q);
        }
        jdbc.update("UPDATE ONT_DECISION SET RELATION_HASH = STANDARD_HASH(RAWTOHEX(SOURCE_KEY_HASH) || '|' || REL_NAME || '|' || RAWTOHEX(TARGET_KEY_HASH) || '|' || QUALIFIER, 'SHA256')"
                + " WHERE STANDARD_HASH(CAST(:new AS VARCHAR2(4000)), 'SHA256') IN (SOURCE_KEY_HASH, TARGET_KEY_HASH)", q);
        return true;
    }

    private static MapSqlParameterSource keys(MapSqlParameterSource p, String prefix, Rename r) {
        String scope = prefix + ":" + p.getValue("sys") + ":";
        return new MapSqlParameterSource("sys", p.getValue("sys")).addValue("snap", p.getValue("snap")).addValue("old", scope + r.from()).addValue("new", scope + r.to());
    }
}
