package com.testmanager.analyzer.testgen.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Input parameter schema of a flow entry (step4 8.1): a JSON Schema (draft 2020-12 subset) for
 * storage / T2 output and the flat list of leaf nodes with grounding IDs P{n}.
 */
public record ParamSchema(Map<String, Object> jsonSchema, List<Node> nodes, List<String> warnings) {

    /**
     * One leaf (or array) parameter.
     *
     * @param path      dot path in the input parameter set ("restdeDe", "items.name")
     * @param type      string / integer / number / boolean / date / datetime / array / object
     * @param in        BODY / QUERY / PATH / HEADER / MODEL / FORM
     * @param source    SERVER (method param / DTO) / SCREEN (binding only) / SQL_BIND (mapper bind only)
     */
    public record Node(String id, String path, String type, String in, boolean required, Integer maxLength,
                       Integer minLength, Number minimum, Number maximum, String pattern, String format, String label,
                       String source, String inputType) {

        public String lastName() {
            return path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
        }

        public Map<String, Object> summary() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("path", path);
            m.put("type", type);
            if (required) {
                m.put("required", true);
            }
            if (maxLength != null) {
                m.put("maxLength", maxLength);
            }
            if (minimum != null) {
                m.put("minimum", minimum);
            }
            if (maximum != null) {
                m.put("maximum", maximum);
            }
            if (pattern != null) {
                m.put("pattern", pattern);
            }
            if (label != null) {
                m.put("label", label);
            }
            return m;
        }
    }

    public Node byPath(String path) {
        for (Node n : nodes) {
            if (n.path().equals(path)) {
                return n;
            }
        }
        return null;
    }

    public Node byId(String id) {
        for (Node n : nodes) {
            if (n.id().equals(id)) {
                return n;
            }
        }
        return null;
    }

    /**
     * Maps a MyBatis property path (#{req.courtCode}, #{acctNo}) to a schema path: exact, then the
     * path without its first segment, then a unique last-segment match.
     */
    public String resolve(String mybatisPath) {
        if (mybatisPath == null) {
            return null;
        }
        if (byPath(mybatisPath) != null) {
            return mybatisPath;
        }
        if (mybatisPath.contains(".")) {
            String rest = mybatisPath.substring(mybatisPath.indexOf('.') + 1);
            if (byPath(rest) != null) {
                return rest;
            }
        }
        String last = mybatisPath.contains(".") ? mybatisPath.substring(mybatisPath.lastIndexOf('.') + 1) : mybatisPath;
        List<Node> hits = new ArrayList<>();
        for (Node n : nodes) {
            if (n.lastName().equalsIgnoreCase(last)) {
                hits.add(n);
            }
        }
        return hits.size() == 1 ? hits.get(0).path() : null;
    }

    /** Rebuilds the nodes from a stored PARAM_SCHEMA_JSON (properties carry x-id / x-in / x-source). */
    public static ParamSchema fromJson(Map<String, Object> json) {
        List<Node> nodes = new ArrayList<>();
        if (json == null) {
            return new ParamSchema(Map.of(), nodes, new ArrayList<>());
        }
        Object props = json.get("properties");
        java.util.Set<String> required = new java.util.HashSet<>();
        if (json.get("required") instanceof List<?> l) {
            l.forEach(o -> required.add(String.valueOf(o)));
        }
        if (props instanceof Map<?, ?> pm) {
            int i = 0;
            for (Map.Entry<?, ?> e : pm.entrySet()) {
                i++;
                if (!(e.getValue() instanceof Map<?, ?> p)) {
                    continue;
                }
                String path = String.valueOf(e.getKey());
                String type = str(p.get("type"));
                String format = str(p.get("format"));
                if ("string".equals(type) && "date".equals(format)) {
                    type = "date";
                } else if ("string".equals(type) && "date-time".equals(format)) {
                    type = "datetime";
                }
                nodes.add(new Node(p.get("x-id") == null ? "P" + i : str(p.get("x-id")), path, type == null ? "string" : type,
                        str(p.get("x-in")), required.contains(path), integer(p.get("maxLength")), integer(p.get("minLength")),
                        number(p.get("minimum")), number(p.get("maximum")), str(p.get("pattern")),
                        "date".equals(format) || "date-time".equals(format) ? null : format, str(p.get("title")),
                        str(p.get("x-source")), str(p.get("x-input-type"))));
            }
        }
        return new ParamSchema(json, nodes, new ArrayList<>());
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static Integer integer(Object o) {
        return o instanceof Number n ? Integer.valueOf(n.intValue()) : null;
    }

    private static Number number(Object o) {
        return o instanceof Number n ? n : null;
    }

    public List<Map<String, Object>> summaries() {
        List<Map<String, Object>> out = new ArrayList<>();
        nodes.forEach(n -> out.add(n.summary()));
        return out;
    }
}
