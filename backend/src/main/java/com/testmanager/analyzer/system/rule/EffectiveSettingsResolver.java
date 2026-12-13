package com.testmanager.analyzer.system.rule;

import static com.testmanager.analyzer.system.SysValues.str;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.system.SysValues;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Effective settings of a RUN (system_info_manager 3.2, 5.4): a deep copy of the global AnalyzerProperties, then the
 * system values (charset, Java level, analysis rules, menu source), the source-unit values (exclude folders, JAR
 * folders, test sources, charset) and the RUN request values, each merged by the catalog merge mode. The catalog
 * keys of the result, with the layer each came from (DEFAULT / SYSTEM / SOURCE / RUN), are the RUN snapshot (5.5).
 * A system without settings gives exactly the global settings.
 */
@Service
public class EffectiveSettingsResolver {

    public static final String DEFAULT = "DEFAULT";
    public static final String SYSTEM = "SYSTEM";
    public static final String SOURCE = "SOURCE";
    public static final String RUN = "RUN";

    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    private final AnalyzerProperties global;
    private final NamedParameterJdbcTemplate jdbc;

    public EffectiveSettingsResolver(AnalyzerProperties global, DataSource dataSource) {
        this.global = global;
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /** Settings and snapshot of one resolution. note[key] lists what changed the default value, in order. */
    public record Effective(AnalyzerProperties settings, ObjectNode values, Map<String, String> origins,
                            Map<String, List<String>> notes, String snapshotJson, String hash) {
    }

    /**
     * @param systemCode   system (= PROJECT_CODE); an unregistered code gives the global settings
     * @param sourceId     source unit of the RUN, or null
     * @param runOverrides catalog key → value from the RUN request (REPLACE), or null
     */
    public Effective resolve(String systemCode, Long sourceId, Map<String, Object> runOverrides) {
        ObjectNode tree = SettingsTree.toTree(global);
        Map<String, String> origins = new LinkedHashMap<>();
        Map<String, List<String>> notes = new LinkedHashMap<>();
        for (RuleCatalog.Rule r : RuleCatalog.all()) {
            origins.put(r.key(), DEFAULT);
        }
        Map<String, Object> sys = systemCode == null ? null : first(jdbc.queryForList(
                "SELECT SOURCE_CHARSET, LANGUAGE_LEVEL FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", systemCode)));
        if (sys != null) {
            put(tree, origins, notes, "charset-fallback", text(str(sys, "SOURCE_CHARSET")), SYSTEM, "시스템 기본 정보 문자셋");
            put(tree, origins, notes, "language-level", text(str(sys, "LANGUAGE_LEVEL")), SYSTEM, "시스템 기본 정보 Java 버전");
            for (Map<String, Object> rule : jdbc.queryForList("SELECT RULE_KEY, MERGE_MODE, "
                    + "JSON_SERIALIZE(VALUE_JSON RETURNING CLOB) AS VALUE_TEXT FROM TB_SYS_ANALYZE_RULE "
                    + "WHERE SYSTEM_CODE = :c AND USE_YN = 'Y' ORDER BY RULE_KEY", new MapSqlParameterSource("c", systemCode))) {
                RuleCatalog.Rule r = RuleCatalog.get(str(rule, "RULE_KEY"));
                if (r == null || !r.editable()) {
                    continue; // key removed from the catalog: ignored, still listed on the rules tab
                }
                String mode = r.listLike() ? str(rule, "MERGE_MODE") : RuleCatalog.REPLACE;
                SettingsTree.merge(tree, r.key(), SettingsTree.parse(str(rule, "VALUE_TEXT")), mode);
                mark(origins, notes, r.key(), SYSTEM, "시스템 규칙 (" + (RuleCatalog.APPEND.equals(mode) ? "추가" : "대체") + ")");
            }
            Map<String, Object> menu = first(jdbc.queryForList("SELECT SOURCE_TYPE, ORDER_RULE, LEAF_ONLY_YN, "
                    + "JSON_SERIALIZE(MENU_TYPE_LABELS RETURNING CLOB) AS LABELS FROM TB_SYS_MENU_SOURCE WHERE SYSTEM_CODE = :c",
                    new MapSqlParameterSource("c", systemCode)));
            if (menu != null) {
                String type = str(menu, "SOURCE_TYPE");
                put(tree, origins, notes, "frontend.menu.source", NODES.stringNode("NONE".equals(type) ? "NONE" : "FILE"), SYSTEM,
                        "메뉴 출처 " + type);
                put(tree, origins, notes, "frontend.menu.order-rule", text(str(menu, "ORDER_RULE")), SYSTEM, "메뉴 출처 정렬 규칙");
                put(tree, origins, notes, "frontend.menu.leaf-only", NODES.booleanNode(!"N".equals(str(menu, "LEAF_ONLY_YN"))), SYSTEM,
                        "메뉴 출처 말단 메뉴만");
                JsonNode labels = SettingsTree.parse(str(menu, "LABELS"));
                if (labels != null && labels.isArray()) {
                    put(tree, origins, notes, "frontend.menu.menu-type-labels", labels, SYSTEM, "메뉴 출처 메뉴 유형");
                }
            }
        }
        if (sourceId != null) {
            Map<String, Object> src = first(jdbc.queryForList("SELECT SYSTEM_CODE, EXCLUDE_DIRS, LIB_DIRS, INCLUDE_TEST_YN, CHARSET "
                    + "FROM TB_SYS_SOURCE WHERE SOURCE_ID = :id", new MapSqlParameterSource("id", sourceId)));
            if (src == null) {
                throw new AnalyzerException(ErrorCode.API_004, "소스 단위 #" + sourceId + "이(가) 없습니다");
            }
            List<String> ex = SysValues.list(str(src, "EXCLUDE_DIRS"));
            if (!ex.isEmpty()) {
                SettingsTree.appendStrings(tree, "source.exclude-dirs", ex);
                mark(origins, notes, "source.exclude-dirs", SOURCE, "소스 단위 제외 폴더 + " + String.join(", ", ex));
            }
            List<String> libs = SysValues.list(str(src, "LIB_DIRS"));
            if (!libs.isEmpty()) {
                SettingsTree.appendStrings(tree, "source.lib-dirs", libs);
                mark(origins, notes, "source.lib-dirs", SOURCE, "소스 단위 JAR 폴더");
            }
            if ("Y".equals(str(src, "INCLUDE_TEST_YN"))) {
                put(tree, origins, notes, "source.include-test-sources", NODES.booleanNode(true), SOURCE, "소스 단위 테스트 포함");
            }
            put(tree, origins, notes, "charset-fallback", text(str(src, "CHARSET")), SOURCE, "소스 단위 문자셋");
        }
        if (runOverrides != null) {
            for (Map.Entry<String, Object> e : runOverrides.entrySet()) {
                RuleCatalog.Rule r = RuleCatalog.editable(e.getKey());
                JsonNode v = SettingsTree.node(e.getValue());
                String problem = RuleCatalog.check(r, v);
                if (problem != null) {
                    throw new AnalyzerException(ErrorCode.API_001, "실행 설정 " + r.key() + ": " + problem);
                }
                put(tree, origins, notes, r.key(), v, RUN, "실행 요청");
            }
        }
        AnalyzerProperties settings;
        try {
            settings = SettingsTree.fromTree(tree);
        } catch (RuntimeException e) {
            throw new AnalyzerException(ErrorCode.API_001, "분석 설정을 적용할 수 없습니다 (규칙 값 확인): " + e.getMessage(), e);
        }
        ObjectNode values = NODES.objectNode();
        for (RuleCatalog.Rule r : RuleCatalog.all()) {
            JsonNode v = SettingsTree.get(tree, r.key());
            values.set(r.key(), v == null ? NODES.nullNode() : v.deepCopy());
        }
        String hash = SettingsTree.hash(values);
        ObjectNode snap = NODES.objectNode();
        snap.put("version", 1);
        snap.put("systemCode", systemCode);
        if (sourceId != null) {
            snap.put("sourceId", sourceId);
        }
        snap.put("resolvedAt", LocalDateTime.now().withNano(0).toString());
        snap.set("values", values);
        ObjectNode o = snap.putObject("origins");
        origins.forEach(o::put);
        ObjectNode n = snap.putObject("notes");
        notes.forEach((k, list) -> {
            var arr = n.putArray(k);
            list.forEach(arr::add);
        });
        return new Effective(settings, values, origins, notes, SettingsTree.json(snap), hash);
    }

    /**
     * The settings a RUN runs with: the global settings with every catalog value of the snapshot put back (server-wide
     * values such as the workspace or AI always come from the current server).
     */
    public AnalyzerProperties fromSnapshot(String snapshotJson) {
        JsonNode snap = SettingsTree.parse(snapshotJson);
        ObjectNode tree = SettingsTree.toTree(global);
        JsonNode values = snap == null ? null : snap.get("values");
        if (values != null && values.isObject()) {
            for (Map.Entry<String, JsonNode> e : values.properties()) {
                if (RuleCatalog.get(e.getKey()) != null && !e.getValue().isNull()) {
                    SettingsTree.set(tree, e.getKey(), e.getValue());
                }
            }
        }
        return SettingsTree.fromTree(tree);
    }

    public AnalyzerProperties global() {
        return global;
    }

    // ------------------------------------------------------------ helpers

    private static void put(ObjectNode tree, Map<String, String> origins, Map<String, List<String>> notes, String key, JsonNode v,
                            String layer, String note) {
        if (v == null || v.isNull()) {
            return;
        }
        SettingsTree.set(tree, key, v);
        mark(origins, notes, key, layer, note);
    }

    private static void mark(Map<String, String> origins, Map<String, List<String>> notes, String key, String layer, String note) {
        origins.put(key, layer);
        notes.computeIfAbsent(key, k -> new ArrayList<>()).add(note);
    }

    private static JsonNode text(String s) {
        return s == null || s.isBlank() ? null : NODES.stringNode(s.strip());
    }

    private static Map<String, Object> first(List<Map<String, Object>> rows) {
        return rows.isEmpty() ? null : rows.get(0);
    }
}
