package com.testmanager.analyzer.system.rule;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.testmanager.analyzer.config.AnalyzerProperties;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * AnalyzerProperties as a JSON tree whose property names are the analyzer.* keys of application.yml (kebab case), so a
 * rule key such as {@code frontend.jsp.view-conventions} is a path in the tree. Used to copy the global settings, to
 * merge system rules into the copy and to read and write snapshot values (system_info_manager 5.4, 5.5).
 */
public final class SettingsTree {

    static final JsonMapper KEBAB = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();
    private static final JsonMapper PLAIN = JsonMapper.builder().build();
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    private SettingsTree() {
    }

    public static ObjectNode toTree(AnalyzerProperties p) {
        return (ObjectNode) KEBAB.valueToTree(p);
    }

    public static AnalyzerProperties fromTree(JsonNode tree) {
        return KEBAB.treeToValue(tree, AnalyzerProperties.class);
    }

    /** Deep copy of the global settings (the RUN's own instance). */
    public static AnalyzerProperties copy(AnalyzerProperties p) {
        return fromTree(toTree(p));
    }

    /** Value at a dotted key, or null. */
    public static JsonNode get(JsonNode root, String key) {
        JsonNode cur = root;
        for (String part : key.split("\\.")) {
            if (cur == null || !cur.isObject()) {
                return null;
            }
            cur = cur.get(part);
        }
        return cur;
    }

    /** Sets the value at a dotted key, creating the parent objects. */
    public static void set(ObjectNode root, String key, JsonNode value) {
        String[] parts = key.split("\\.");
        ObjectNode cur = root;
        for (int i = 0; i < parts.length - 1; i++) {
            JsonNode next = cur.get(parts[i]);
            cur = next instanceof ObjectNode o ? o : cur.putObject(parts[i]);
        }
        cur.set(parts[parts.length - 1], value == null ? NODES.nullNode() : value.deepCopy());
    }

    /**
     * Merges a value into the key: APPEND adds list items that are not there yet (lists) or entries (objects, the new
     * value wins per entry); REPLACE, and every other type, replaces.
     */
    public static void merge(ObjectNode root, String key, JsonNode value, String mergeMode) {
        JsonNode cur = get(root, key);
        if ("APPEND".equals(mergeMode) && cur instanceof ArrayNode a && value instanceof ArrayNode add) {
            ArrayNode out = a.deepCopy();
            List<JsonNode> have = new ArrayList<>();
            a.forEach(have::add);
            for (JsonNode n : add) {
                if (!have.contains(n)) {
                    out.add(n.deepCopy());
                    have.add(n);
                }
            }
            set(root, key, out);
        } else if ("APPEND".equals(mergeMode) && cur instanceof ObjectNode o && value instanceof ObjectNode add) {
            ObjectNode out = o.deepCopy();
            for (Map.Entry<String, JsonNode> e : add.properties()) {
                out.set(e.getKey(), e.getValue().deepCopy());
            }
            set(root, key, out);
        } else {
            set(root, key, value);
        }
    }

    /** Adds strings to a list key (source-unit exclude folders, JAR folders). */
    public static void appendStrings(ObjectNode root, String key, List<String> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        ArrayNode add = NODES.arrayNode();
        new LinkedHashSet<>(items).forEach(add::add);
        merge(root, key, add, "APPEND");
    }

    public static JsonNode node(Object value) {
        return value instanceof JsonNode n ? n : PLAIN.valueToTree(value);
    }

    public static JsonNode parse(String json) {
        return json == null || json.isBlank() ? null : PLAIN.readTree(json);
    }

    public static String json(JsonNode node) {
        return node == null ? null : PLAIN.writeValueAsString(node);
    }

    public static Object plain(JsonNode node) {
        return node == null || node.isNull() ? null : PLAIN.treeToValue(node, Object.class);
    }

    /** SHA-256 of the canonical JSON (object keys sorted at every level). */
    public static String hash(JsonNode node) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(PLAIN.writeValueAsString(canonical(node)).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object canonical(JsonNode n) {
        if (n == null || n.isNull()) {
            return null;
        }
        if (n.isObject()) {
            TreeMap<String, Object> m = new TreeMap<>();
            for (Map.Entry<String, JsonNode> e : n.properties()) {
                m.put(e.getKey(), canonical(e.getValue()));
            }
            return m;
        }
        if (n.isArray()) {
            List<Object> l = new ArrayList<>();
            n.forEach(c -> l.add(canonical(c)));
            return l;
        }
        return PLAIN.treeToValue(n, Object.class);
    }
}
