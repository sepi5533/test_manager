package com.testmanager.analyzer.testgen.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Input parameter set of a case (step4 8.2–8.4): rule values, case overrides / omissions, optional
 * LLM values (accepted per field only when they satisfy the schema, G-E4), PII guard; then nested
 * into the JSON stored in INPUT_PARAM_JSON.
 */
public final class InputAssembler {

    /** Flat (path → value) and nested forms plus what happened. */
    public record Result(Map<String, Object> flat, Map<String, Object> nested, List<String> aiRejected, List<String> piiReplaced) {
    }

    private InputAssembler() {
    }

    /**
     * @param overrides case values that must win (branch / exception / boundary)
     * @param omit      paths left out (required-missing exception)
     * @param ai        LLM values by path (may be null)
     */
    public static Result assemble(ParamSchema schema, Map<String, Object> overrides, Set<String> omit, Map<String, Object> ai,
                                  PiiGuard pii) {
        Map<String, Object> flat = DefaultValueGenerator.normal(schema);
        List<String> rejected = new ArrayList<>();
        if (ai != null) {
            for (Map.Entry<String, Object> e : ai.entrySet()) {
                ParamSchema.Node n = schema.byPath(e.getKey());
                if (n == null) {
                    rejected.add(e.getKey() + ":스키마에 없는 키");
                    continue;
                }
                if (overrides.containsKey(e.getKey()) || omit.contains(e.getKey())) {
                    continue;
                }
                String err = check(n, e.getValue());
                if (err != null) {
                    rejected.add(e.getKey() + ":" + err);
                    continue;
                }
                flat.put(e.getKey(), e.getValue());
            }
        }
        flat.putAll(overrides);
        omit.forEach(flat::remove);
        List<String> replaced = pii.sanitize(flat);
        return new Result(flat, nest(flat), rejected, replaced);
    }

    /** Errors of a flat value set against the schema; {@code allowed} paths may violate (exception target). */
    public static List<String> validate(ParamSchema schema, Map<String, Object> flat, Set<String> allowed) {
        List<String> errors = new ArrayList<>();
        for (ParamSchema.Node n : schema.nodes()) {
            if (allowed.contains(n.path())) {
                continue;
            }
            Object v = flat.get(n.path());
            if (v == null || v instanceof String s && s.isEmpty()) {
                if (n.required()) {
                    errors.add(n.path() + ": 필수값 누락");
                }
                continue;
            }
            String err = check(n, v);
            if (err != null) {
                errors.add(n.path() + ": " + err);
            }
        }
        return errors;
    }

    /** One value against its node; null when valid. Expressions (${…}) pass. */
    public static String check(ParamSchema.Node n, Object v) {
        if (v == null) {
            return n.required() ? "필수값 누락" : null;
        }
        if (v instanceof String s && s.startsWith("${") && s.endsWith("}")) {
            return null;
        }
        switch (n.type()) {
            case "integer" -> {
                Long l = v instanceof Number num && !(v instanceof Double) ? Long.valueOf(num.longValue()) : parseLong(v);
                if (l == null) {
                    return "정수 아님";
                }
                if (n.minimum() != null && l < n.minimum().doubleValue() || n.maximum() != null && l > n.maximum().doubleValue()) {
                    return "범위 초과";
                }
                return null;
            }
            case "number" -> {
                Double d = v instanceof Number num ? Double.valueOf(num.doubleValue()) : parseDouble(v);
                if (d == null) {
                    return "숫자 아님";
                }
                if (n.minimum() != null && d < n.minimum().doubleValue() || n.maximum() != null && d > n.maximum().doubleValue()) {
                    return "범위 초과";
                }
                return null;
            }
            case "boolean" -> {
                return v instanceof Boolean || "true".equals(String.valueOf(v)) || "false".equals(String.valueOf(v)) ? null : "불리언 아님";
            }
            case "array" -> {
                return v instanceof List<?> ? null : "배열 아님";
            }
            default -> {
                if (v instanceof Map<?, ?> || v instanceof List<?>) {
                    return "문자열 아님";
                }
                String s = String.valueOf(v);
                if (n.maxLength() != null && s.length() > n.maxLength()) {
                    return "최대 길이(" + n.maxLength() + ") 초과";
                }
                if (n.minLength() != null && s.length() < n.minLength()) {
                    return "최소 길이(" + n.minLength() + ") 미달";
                }
                if (n.pattern() != null) {
                    try {
                        if (!Pattern.compile(n.pattern()).matcher(s).matches()) {
                            return "형식(" + n.pattern() + ") 불일치";
                        }
                    } catch (RuntimeException ignore) {
                        // pattern not compilable in Java: not checked
                    }
                }
                return null;
            }
        }
    }

    /** "a.b" / "items[0].name" paths → nested maps / lists. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> nest(Map<String, Object> flat) {
        Map<String, Object> root = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : flat.entrySet()) {
            String[] parts = e.getKey().split("\\.");
            Map<String, Object> cur = root;
            for (int i = 0; i < parts.length; i++) {
                String p = parts[i];
                boolean last = i == parts.length - 1;
                boolean arr = p.endsWith("[0]");
                String key = arr ? p.substring(0, p.length() - 3) : p;
                if (arr) {
                    List<Object> list = (List<Object>) cur.computeIfAbsent(key, k -> new ArrayList<>());
                    if (list.isEmpty()) {
                        list.add(new LinkedHashMap<String, Object>());
                    }
                    if (last) {
                        list.set(0, e.getValue());
                    } else if (list.get(0) instanceof Map<?, ?> m) {
                        cur = (Map<String, Object>) m;
                    } else {
                        break;
                    }
                } else if (last) {
                    cur.put(key, e.getValue());
                } else {
                    Object next = cur.get(key);
                    if (!(next instanceof Map<?, ?>)) {
                        next = new LinkedHashMap<String, Object>();
                        cur.put(key, next);
                    }
                    cur = (Map<String, Object>) next;
                }
            }
        }
        return root;
    }

    /** Inverse of {@link #nest} for leaf values. */
    public static Map<String, Object> flatten(Map<String, Object> nested) {
        Map<String, Object> out = new LinkedHashMap<>();
        flatten("", nested, out);
        return out;
    }

    private static void flatten(String prefix, Object v, Map<String, Object> out) {
        if (v instanceof Map<?, ?> m) {
            if (m.isEmpty() && !prefix.isEmpty()) {
                out.put(prefix, v);
            }
            for (Map.Entry<?, ?> e : m.entrySet()) {
                flatten(prefix.isEmpty() ? String.valueOf(e.getKey()) : prefix + "." + e.getKey(), e.getValue(), out);
            }
        } else if (v instanceof List<?> l && l.size() == 1 && l.get(0) instanceof Map<?, ?>) {
            flatten(prefix + "[0]", l.get(0), out);
        } else {
            out.put(prefix, v);
        }
    }

    private static Long parseLong(Object v) {
        try {
            return Long.valueOf(String.valueOf(v).strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double parseDouble(Object v) {
        try {
            return Double.valueOf(String.valueOf(v).strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
