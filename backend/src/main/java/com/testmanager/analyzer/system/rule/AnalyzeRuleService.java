package com.testmanager.analyzer.system.rule;

import static com.testmanager.analyzer.system.SysValues.str;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.system.SysValues;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Analysis rules of a system (system_info_manager 5.3, TB_SYS_ANALYZE_RULE): catalog keys only, values checked against
 * the catalog type and by applying them to a copy of the settings, every change kept in TB_SYS_ANALYZE_RULE_HIST.
 * Rules apply from the next RUN (a RUN keeps its snapshot).
 */
@Service
public class AnalyzeRuleService {


    private final NamedParameterJdbcTemplate jdbc;
    private final EffectiveSettingsResolver resolver;

    public AnalyzeRuleService(DataSource dataSource, EffectiveSettingsResolver resolver) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.resolver = resolver;
    }

    /** The catalog with the current global default of every key. */
    public List<Map<String, Object>> catalog() {
        ObjectNode global = SettingsTree.toTree(resolver.global());
        List<Map<String, Object>> out = new ArrayList<>();
        for (RuleCatalog.Rule r : RuleCatalog.all()) {
            Map<String, Object> m = new LinkedHashMap<>(r.view());
            m.put("defaultValue", SettingsTree.plain(SettingsTree.get(global, r.key())));
            out.add(m);
        }
        return out;
    }

    /** Every catalog key with its default, the system rule (if any) and the value the next RUN would use. */
    public Map<String, Object> list(String code) {
        requireSystem(code);
        ObjectNode global = SettingsTree.toTree(resolver.global());
        Map<String, Map<String, Object>> stored = new LinkedHashMap<>();
        for (Map<String, Object> row : jdbc.queryForList("SELECT RULE_KEY, RULE_GROUP, MERGE_MODE, MEMO, USE_YN, REG_ID, REG_DT, MOD_ID, MOD_DT, "
                + "JSON_SERIALIZE(VALUE_JSON RETURNING CLOB) AS VALUE_TEXT FROM TB_SYS_ANALYZE_RULE WHERE SYSTEM_CODE = :c ORDER BY RULE_KEY",
                new MapSqlParameterSource("c", code))) {
            stored.put(str(row, "RULE_KEY"), row);
        }
        EffectiveSettingsResolver.Effective eff = resolver.resolve(code, null, null);
        List<Map<String, Object>> rules = new ArrayList<>();
        for (RuleCatalog.Rule r : RuleCatalog.all()) {
            Map<String, Object> m = new LinkedHashMap<>(r.view());
            m.put("defaultValue", SettingsTree.plain(SettingsTree.get(global, r.key())));
            Map<String, Object> row = stored.remove(r.key());
            if (row != null) {
                m.put("rule", ruleView(row));
            }
            m.put("effectiveValue", SettingsTree.plain(eff.values().get(r.key())));
            m.put("origin", eff.origins().get(r.key()));
            m.put("notes", eff.notes().getOrDefault(r.key(), List.of()));
            rules.add(m);
        }
        // stored keys that are no longer in the catalog: shown so they can be removed, never applied
        List<Map<String, Object>> unknown = new ArrayList<>();
        stored.forEach((k, row) -> unknown.add(ruleView(row)));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("rules", rules);
        out.put("unknown", unknown);
        out.put("settingsHash", eff.hash());
        return out;
    }

    /** Stores a rule: body {value, mergeMode?, memo?, useYn?}. */
    @Transactional
    public Map<String, Object> put(String code, String key, Map<String, Object> body, String user) {
        requireSystem(code);
        String u = SysValues.requireUser(user);
        RuleCatalog.Rule r = RuleCatalog.editable(key);
        if (!body.containsKey("value")) {
            throw SysValues.bad("value가 필요합니다");
        }
        JsonNode value = SettingsTree.node(body.get("value"));
        String problem = RuleCatalog.check(r, value);
        if (problem != null) {
            throw SysValues.bad(r.label() + " (" + r.key() + "): " + problem);
        }
        String mode = r.merge();
        if (r.listLike() && body.get("mergeMode") != null) {
            mode = String.valueOf(body.get("mergeMode")).toUpperCase(java.util.Locale.ROOT);
            if (!RuleCatalog.APPEND.equals(mode) && !RuleCatalog.REPLACE.equals(mode)) {
                throw SysValues.bad("mergeMode는 APPEND 또는 REPLACE입니다");
            }
        }
        String useYn = SysValues.yn(body, "useYn", "Y");
        String memo = SysValues.text(body, "memo", 1000, "메모");
        // the value must also bind to the settings (e.g. view-conventions ctor-args are numbers)
        ObjectNode probe = SettingsTree.toTree(resolver.global());
        SettingsTree.merge(probe, r.key(), value, mode);
        try {
            SettingsTree.fromTree(probe);
        } catch (RuntimeException e) {
            throw SysValues.bad(r.label() + " (" + r.key() + ") 값의 구조가 설정과 맞지 않습니다: " + Texts.cut(e.getMessage(), 300));
        }
        Map<String, Object> before = current(code, key);
        MapSqlParameterSource p = new MapSqlParameterSource("c", code).addValue("k", key).addValue("g", r.group())
                .addValue("v", SettingsTree.json(value)).addValue("m", mode).addValue("memo", memo).addValue("y", useYn).addValue("u", u);
        if (before == null) {
            jdbc.update("INSERT INTO TB_SYS_ANALYZE_RULE (SYSTEM_CODE, RULE_KEY, RULE_GROUP, VALUE_JSON, MERGE_MODE, MEMO, USE_YN, REG_ID) "
                    + "VALUES (:c, :k, :g, JSON(:v), :m, :memo, :y, :u)", p);
        } else {
            jdbc.update("UPDATE TB_SYS_ANALYZE_RULE SET RULE_GROUP = :g, VALUE_JSON = JSON(:v), MERGE_MODE = :m, MEMO = :memo, USE_YN = :y, "
                    + "MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c AND RULE_KEY = :k", p);
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("value", SettingsTree.plain(value));
        after.put("mergeMode", mode);
        after.put("useYn", useYn);
        history(code, key, before, after, memo, u);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("key", key);
        out.put("saved", after);
        out.put("affects", r.affects());
        out.put("message", "NONE".equals(r.affects()) ? "저장했습니다 (분석과 무관 — 바로 적용)" : "다음 RUN부터 적용됩니다 (" + affects(r.affects()) + ")");
        return out;
    }

    /** Removes the rule: the default value applies again. */
    @Transactional
    public Map<String, Object> reset(String code, String key, String user) {
        requireSystem(code);
        String u = SysValues.requireUser(user);
        Map<String, Object> before = current(code, key);
        if (before == null) {
            throw SysValues.notFound("저장된 규칙이 없습니다: " + key);
        }
        jdbc.update("DELETE FROM TB_SYS_ANALYZE_RULE WHERE SYSTEM_CODE = :c AND RULE_KEY = :k", new MapSqlParameterSource("c", code).addValue("k", key));
        history(code, key, before, null, "기본값으로 되돌림", u);
        return Map.of("systemCode", code, "key", key, "reset", true);
    }

    public List<Map<String, Object>> history(String code, int limit) {
        requireSystem(code);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT HIST_ID, RULE_KEY, CHANGE_NOTE, CHANGED_BY, CHANGED_AT, "
                + "JSON_SERIALIZE(OLD_VALUE_JSON RETURNING CLOB) AS OLD_TEXT, JSON_SERIALIZE(NEW_VALUE_JSON RETURNING CLOB) AS NEW_TEXT "
                + "FROM TB_SYS_ANALYZE_RULE_HIST WHERE SYSTEM_CODE = :c ORDER BY HIST_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("c", code).addValue("n", Math.max(1, Math.min(limit, 500))))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("histId", SysValues.num(r, "HIST_ID"));
            m.put("key", str(r, "RULE_KEY"));
            RuleCatalog.Rule rule = RuleCatalog.get(str(r, "RULE_KEY"));
            m.put("label", rule == null ? null : rule.label());
            m.put("old", SettingsTree.plain(SettingsTree.parse(str(r, "OLD_TEXT"))));
            m.put("new", SettingsTree.plain(SettingsTree.parse(str(r, "NEW_TEXT"))));
            m.put("note", str(r, "CHANGE_NOTE"));
            m.put("changedBy", str(r, "CHANGED_BY"));
            m.put("changedAt", r.get("CHANGED_AT") == null ? null : r.get("CHANGED_AT").toString());
            out.add(m);
        }
        return out;
    }

    /** The settings a RUN of the source unit (or of the system) would use now, with the origin of each value. */
    public Map<String, Object> effective(String code, Long sourceId) {
        requireSystem(code);
        if (sourceId != null) {
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SOURCE WHERE SOURCE_ID = :id AND SYSTEM_CODE = :c",
                    new MapSqlParameterSource("id", sourceId).addValue("c", code), Integer.class);
            if (n == null || n == 0) {
                throw SysValues.notFound("소스 단위 #" + sourceId + "이(가) 시스템 " + code + "에 없습니다");
            }
        }
        EffectiveSettingsResolver.Effective eff = resolver.resolve(code, sourceId, null);
        return snapshotView(SettingsTree.parse(eff.snapshotJson()), eff.hash());
    }

    /** Snapshot as rows: key, label, group, value, origin, notes. */
    public static Map<String, Object> snapshotView(JsonNode snap, String hash) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (snap == null) {
            out.put("available", false);
            return out;
        }
        out.put("available", true);
        out.put("systemCode", snap.has("systemCode") ? snap.get("systemCode").asString() : null);
        out.put("sourceId", snap.has("sourceId") ? snap.get("sourceId").asLong() : null);
        out.put("resolvedAt", snap.has("resolvedAt") ? snap.get("resolvedAt").asString() : null);
        out.put("hash", hash);
        List<Map<String, Object>> rows = new ArrayList<>();
        JsonNode values = snap.get("values");
        JsonNode origins = snap.get("origins");
        JsonNode notes = snap.get("notes");
        if (values != null) {
            for (Map.Entry<String, JsonNode> e : values.properties()) {
                RuleCatalog.Rule r = RuleCatalog.get(e.getKey());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("key", e.getKey());
                m.put("label", r == null ? null : r.label());
                m.put("group", r == null ? null : r.group());
                m.put("value", SettingsTree.plain(e.getValue()));
                m.put("origin", origins != null && origins.has(e.getKey()) ? origins.get(e.getKey()).asString() : null);
                m.put("notes", notes != null && notes.has(e.getKey()) ? SettingsTree.plain(notes.get(e.getKey())) : List.of());
                rows.add(m);
            }
        }
        out.put("values", rows);
        return out;
    }

    // ------------------------------------------------------------ helpers

    private Map<String, Object> current(String code, String key) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT MERGE_MODE, USE_YN, JSON_SERIALIZE(VALUE_JSON RETURNING CLOB) AS VALUE_TEXT "
                + "FROM TB_SYS_ANALYZE_RULE WHERE SYSTEM_CODE = :c AND RULE_KEY = :k", new MapSqlParameterSource("c", code).addValue("k", key));
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("value", SettingsTree.plain(SettingsTree.parse(str(rows.get(0), "VALUE_TEXT"))));
        m.put("mergeMode", str(rows.get(0), "MERGE_MODE"));
        m.put("useYn", str(rows.get(0), "USE_YN"));
        return m;
    }

    void history(String code, String key, Map<String, Object> before, Map<String, Object> after, String note, String user) {
        jdbc.update("INSERT INTO TB_SYS_ANALYZE_RULE_HIST (SYSTEM_CODE, RULE_KEY, OLD_VALUE_JSON, NEW_VALUE_JSON, CHANGE_NOTE, CHANGED_BY) "
                        + "VALUES (:c, :k, JSON(:o), JSON(:n), :note, :u)",
                new MapSqlParameterSource("c", code).addValue("k", key)
                        .addValue("o", before == null ? null : SettingsTree.json(SettingsTree.node(before)))
                        .addValue("n", after == null ? null : SettingsTree.json(SettingsTree.node(after)))
                        .addValue("note", Texts.cut(note, 1000)).addValue("u", Texts.cut(user, 100)));
    }

    private static Map<String, Object> ruleView(Map<String, Object> row) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", str(row, "RULE_KEY"));
        m.put("value", SettingsTree.plain(SettingsTree.parse(str(row, "VALUE_TEXT"))));
        m.put("mergeMode", str(row, "MERGE_MODE"));
        m.put("memo", str(row, "MEMO"));
        m.put("useYn", str(row, "USE_YN"));
        m.put("updatedBy", str(row, "MOD_ID") != null ? str(row, "MOD_ID") : str(row, "REG_ID"));
        Object at = row.get("MOD_DT") != null ? row.get("MOD_DT") : row.get("REG_DT");
        m.put("updatedAt", at == null ? null : at.toString());
        return m;
    }

    private void requireSystem(String code) {
        SysValues.requireCode(code);
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code),
                Integer.class);
        if (n == null || n == 0) {
            throw SysValues.notFound("시스템이 없습니다: " + code);
        }
    }

    static String affects(String a) {
        return switch (a) {
            case "BACKEND" -> "백엔드·FULL RUN";
            case "FRONTEND" -> "화면 분석 RUN (FRONTEND·FULL)";
            case "NONE" -> "분석과 무관";
            default -> "백엔드·화면 분석 RUN";
        };
    }
}
