package com.testmanager.analyzer.system;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/** Value helpers shared by the system services: request body reading, row reading and validation (API-001). */
public final class SysValues {

    /** Same rule as PROJECT_CODE (RunCreateRequest). */
    static final Pattern SYSTEM_CODE = Pattern.compile("^[A-Za-z0-9_.-]{1,50}$");

    private SysValues() {
    }

    public static AnalyzerException bad(String message) {
        return new AnalyzerException(ErrorCode.API_001, message);
    }

    public static AnalyzerException notFound(String message) {
        return new AnalyzerException(ErrorCode.API_004, message);
    }

    public static String requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw bad("X-User 헤더 필요");
        }
        return user.strip();
    }

    public static String requireCode(String code) {
        if (code == null || !SYSTEM_CODE.matcher(code.strip()).matches()) {
            throw bad("시스템 코드는 영문·숫자·_ . - 50자 이내입니다: " + code);
        }
        return code.strip();
    }

    /** Trimmed text or null; longer than max is refused. */
    public static String text(Map<String, Object> body, String key, int max, String label) {
        Object v = body.get(key);
        if (v == null) {
            return null;
        }
        String s = v.toString().strip();
        if (s.isEmpty()) {
            return null;
        }
        if (s.length() > max) {
            throw bad(label + "은(는) " + max + "자 이내입니다");
        }
        return s;
    }

    public static String required(Map<String, Object> body, String key, int max, String label) {
        String s = text(body, key, max, label);
        if (s == null) {
            throw bad(label + "을(를) 입력하세요");
        }
        return s;
    }

    /** Upper-cased value that must be one of the allowed codes; null when absent. */
    public static String oneOf(Map<String, Object> body, String key, List<String> allowed, String label) {
        String s = text(body, key, 50, label);
        if (s == null) {
            return null;
        }
        String u = s.toUpperCase(Locale.ROOT);
        if (!allowed.contains(u)) {
            throw bad(label + " 값은 " + String.join(" / ", allowed) + " 중 하나입니다: " + s);
        }
        return u;
    }

    public static Long id(Map<String, Object> body, String key) {
        Object v = body.get(key);
        if (v == null || v.toString().isBlank()) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(v.toString().strip());
        } catch (NumberFormatException e) {
            throw bad(key + " 값이 숫자가 아닙니다: " + v);
        }
    }

    /** Y/N from a boolean, "Y"/"N", "true"/"false"; def when absent. */
    public static String yn(Map<String, Object> body, String key, String def) {
        Object v = body.get(key);
        if (v == null || v.toString().isBlank()) {
            return def;
        }
        if (v instanceof Boolean b) {
            return b ? "Y" : "N";
        }
        String s = v.toString().strip().toUpperCase(Locale.ROOT);
        return switch (s) {
            case "Y", "TRUE" -> "Y";
            case "N", "FALSE" -> "N";
            default -> throw bad(key + " 값은 Y/N 입니다: " + v);
        };
    }

    /** Comma / newline separated list (or a JSON array) without blanks and duplicates. */
    public static List<String> list(Object v) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (v instanceof Collection<?> c) {
            for (Object o : c) {
                if (o != null) {
                    out.addAll(list(o.toString()));
                }
            }
        } else if (v != null) {
            for (String part : v.toString().split("[,\\r\\n]+")) {
                if (!part.isBlank()) {
                    out.add(part.strip());
                }
            }
        }
        return new ArrayList<>(out);
    }

    public static String joinOrNull(List<String> items) {
        return items == null || items.isEmpty() ? null : String.join(",", items);
    }

    // ------------------------------------------------------------ rows (Oracle returns upper-case keys)

    public static String str(Map<String, Object> row, String col) {
        Object v = row.get(col);
        return v == null ? null : v.toString();
    }

    /** Column text, reading a CLOB (JSON_SERIALIZE ... RETURNING CLOB) when the driver gives one. */
    public static String text(Object v) {
        if (v instanceof java.sql.Clob c) {
            try {
                return c.getSubString(1, (int) c.length());
            } catch (java.sql.SQLException e) {
                throw new IllegalStateException(e);
            }
        }
        return v == null ? null : v.toString();
    }

    public static Long num(Object v) {
        // if 문으로 둔다: 삼항식으로 쓰면 n.longValue()(long) 때문에 결과가 long으로 언박싱되어 null에서 NPE가 난다
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.valueOf(v.toString());
    }

    public static Long num(Map<String, Object> row, String col) {
        return num(row.get(col));
    }
}
