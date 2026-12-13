package com.testmanager.analyzer.ai.validate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Lightweight JSON Schema validator for the keywords the output schemas use (design 8.3 ②, 20장):
 * type, enum, required, properties, additionalProperties=false, minLength/maxLength (code points),
 * minItems/maxItems, items, pattern, minimum/maximum. Errors carry a JSON Pointer for the re-request.
 * A full validator library was not added because none was verified against Jackson 3 in the closed
 * network; the schemas are kept to this keyword set.
 */
public final class SchemaValidator {

    public record Error(String pointer, String message) {
        @Override
        public String toString() {
            return (pointer.isEmpty() ? "/" : pointer) + " " + message;
        }
    }

    private SchemaValidator() {
    }

    public static List<Error> validate(Object value, Map<String, Object> schema) {
        List<Error> errors = new ArrayList<>();
        check(value, schema, "", errors);
        return errors;
    }

    @SuppressWarnings("unchecked")
    private static void check(Object v, Map<String, Object> s, String path, List<Error> errors) {
        Object type = s.get("type");
        if (type != null && !typeMatches(v, String.valueOf(type))) {
            errors.add(new Error(path, "타입이 " + type + " 이어야 함"));
            return;
        }
        Object en = s.get("enum");
        if (en instanceof List<?> l && !l.contains(v)) {
            errors.add(new Error(path, "값은 " + l + " 중 하나여야 함"));
        }
        if (v instanceof String str) {
            int len = str.codePointCount(0, str.length());
            if (s.get("minLength") instanceof Number n && len < n.intValue()) {
                errors.add(new Error(path, "길이가 " + n + " 이상이어야 함"));
            }
            if (s.get("maxLength") instanceof Number n && len > n.intValue()) {
                errors.add(new Error(path, "길이가 " + n + " 이하여야 함 (현재 " + len + ")"));
            }
            if (s.get("pattern") instanceof String p && !Pattern.compile(p).matcher(str).find()) {
                errors.add(new Error(path, "패턴 " + p + " 불일치"));
            }
        }
        if (v instanceof Number num) {
            if (s.get("minimum") instanceof Number n && num.doubleValue() < n.doubleValue()) {
                errors.add(new Error(path, n + " 이상이어야 함"));
            }
            if (s.get("maximum") instanceof Number n && num.doubleValue() > n.doubleValue()) {
                errors.add(new Error(path, n + " 이하여야 함"));
            }
        }
        if (v instanceof List<?> list) {
            if (s.get("minItems") instanceof Number n && list.size() < n.intValue()) {
                errors.add(new Error(path, "항목이 " + n + "개 이상이어야 함"));
            }
            if (s.get("maxItems") instanceof Number n && list.size() > n.intValue()) {
                errors.add(new Error(path, "항목이 " + n + "개 이하여야 함"));
            }
            if (s.get("items") instanceof Map<?, ?> items) {
                for (int i = 0; i < list.size(); i++) {
                    check(list.get(i), (Map<String, Object>) items, path + "/" + i, errors);
                }
            }
        }
        if (v instanceof Map<?, ?> obj) {
            Map<String, Object> props = s.get("properties") instanceof Map<?, ?> p ? (Map<String, Object>) p : Map.of();
            if (s.get("required") instanceof List<?> req) {
                for (Object r : req) {
                    if (!obj.containsKey(r)) {
                        errors.add(new Error(path + "/" + r, "필수 필드 누락"));
                    }
                }
            }
            for (Map.Entry<?, ?> e : obj.entrySet()) {
                String key = String.valueOf(e.getKey());
                Object ps = props.get(key);
                if (ps instanceof Map<?, ?> pm) {
                    check(e.getValue(), (Map<String, Object>) pm, path + "/" + key, errors);
                } else if (Boolean.FALSE.equals(s.get("additionalProperties"))) {
                    errors.add(new Error(path + "/" + key, "정의되지 않은 필드"));
                }
            }
        }
    }

    private static boolean typeMatches(Object v, String type) {
        return switch (type) {
            case "object" -> v instanceof Map;
            case "array" -> v instanceof List;
            case "string" -> v instanceof String;
            case "integer" -> v instanceof Integer || v instanceof Long || v instanceof java.math.BigInteger
                    || (v instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue()) && !(v instanceof Float));
            case "number" -> v instanceof Number;
            case "boolean" -> v instanceof Boolean;
            case "null" -> v == null;
            default -> true;
        };
    }
}
