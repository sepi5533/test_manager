package com.testmanager.analyzer.testgen.data;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Rule-based test values (step4 8.2): one valid value per schema node, plus the variants used by
 * exception / boundary cases. Date values are tokens (${today}) resolved at execution time, so a
 * stored spec does not age. Every value is synthetic; {@link PiiGuard} checks the result.
 */
public final class DefaultValueGenerator {

    public static final String TODAY = "${today}";
    public static final String NOW = "${now}";
    private static final Pattern CODE_NAME = Pattern.compile("(?i).*(cd|code|se|type|tp|gb|div|stat|status|kind|cls)$");
    private static final Pattern YN_NAME = Pattern.compile("(?i).*(yn|flag|useat|at)$");
    private static final Pattern DATE_NAME = Pattern.compile("(?i).*(de|dt|date|ymd|day)$");
    private static final Pattern AMOUNT_NAME = Pattern.compile("(?i).*(amt|amount|price|money|fee|cost|sum)$");
    private static final Pattern COUNT_NAME = Pattern.compile("(?i).*(cnt|count|qty|quantity|num)$");
    private static final Pattern ID_NAME = Pattern.compile("(?i).*(id|no|seq|key|sn)$");
    private static final Pattern EMAIL_NAME = Pattern.compile("(?i).*(email|mail)$");
    private static final Pattern TEL_NAME = Pattern.compile("(?i).*(tel|phone|mobile|hp|telno)$");

    private DefaultValueGenerator() {
    }

    /** Valid value set for the normal case, keyed by schema path. */
    public static Map<String, Object> normal(ParamSchema schema) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (ParamSchema.Node n : schema.nodes()) {
            out.put(n.path(), value(n));
        }
        return out;
    }

    /** One valid value. */
    public static Object value(ParamSchema.Node n) {
        String name = n.lastName();
        String lower = name.toLowerCase(Locale.ROOT);
        Integer max = n.maxLength();
        switch (n.type()) {
            case "integer", "number" -> {
                long v = AMOUNT_NAME.matcher(name).matches() ? 10000 : COUNT_NAME.matcher(name).matches() ? 1 : 1;
                if (n.minimum() != null && v < n.minimum().longValue()) {
                    v = n.minimum().longValue();
                }
                if (n.maximum() != null && v > n.maximum().longValue()) {
                    v = n.maximum().longValue();
                }
                return v;
            }
            case "boolean" -> {
                return Boolean.TRUE;
            }
            case "date" -> {
                return TODAY;
            }
            case "datetime" -> {
                return NOW;
            }
            case "array" -> {
                return java.util.List.of();
            }
            default -> {
                // string
            }
        }
        String v;
        if ("date".equalsIgnoreCase(n.inputType()) || DATE_NAME.matcher(name).matches() && (max == null || max >= 8)
                && !lower.endsWith("code") && !lower.endsWith("cd")) {
            v = max != null && max == 10 ? "${today:yyyy-MM-dd}" : TODAY;
            return v;
        }
        if (EMAIL_NAME.matcher(name).matches() || "email".equals(n.format())) {
            v = "test@example.com";
        } else if (TEL_NAME.matcher(name).matches()) {
            v = "010-0000-0000";
        } else if (YN_NAME.matcher(name).matches() && (max == null || max <= 1 || lower.endsWith("yn"))) {
            v = "Y";
        } else if (CODE_NAME.matcher(name).matches() && !lower.endsWith("nm") && !lower.endsWith("name")) {
            v = "01";
        } else if (ID_NAME.matcher(name).matches() && !lower.endsWith("nm")) {
            v = "T" + String.format("%09d", Math.abs(name.hashCode()) % 1_000_000_000);
        } else if (AMOUNT_NAME.matcher(name).matches()) {
            v = "10000";
        } else {
            v = name + "_TEST";
        }
        if (n.pattern() != null && !matchesSafely(n.pattern(), v)) {
            String p = patternSample(n.pattern());
            if (p != null) {
                v = p;
            }
        }
        return fit(v, n.minLength(), max);
    }

    /** Over-length string for an input-length exception (maxLength + 1). */
    public static String overLength(ParamSchema.Node n) {
        return repeat("X", n.maxLength() + 1);
    }

    /** Exactly maxLength characters (boundary). */
    public static String atLength(ParamSchema.Node n) {
        return repeat("X", n.maxLength());
    }

    /** Value just above maximum (exception) or equal to maximum (boundary). */
    public static Number aboveMax(ParamSchema.Node n) {
        Number m = n.maximum();
        return m instanceof Double d ? d + 1 : m.longValue() + 1;
    }

    public static Number belowMin(ParamSchema.Node n) {
        Number m = n.minimum();
        return m instanceof Double d ? d - 1 : m.longValue() - 1;
    }

    /** Value that violates the declared type (string into a number field). */
    public static String wrongType(ParamSchema.Node n) {
        return "integer".equals(n.type()) || "number".equals(n.type()) ? "ABC" : "date".equals(n.type()) ? "2026-13-45" : null;
    }

    static String fit(String v, Integer min, Integer max) {
        String s = v;
        if (max != null && max > 0 && s.length() > max) {
            s = s.substring(0, max);
        }
        if (min != null && s.length() < min) {
            s = s + repeat("0", min - s.length());
        }
        return s;
    }

    static String repeat(String s, int n) {
        return n <= 0 ? "" : s.repeat(n);
    }

    private static boolean matchesSafely(String regex, String v) {
        try {
            return Pattern.compile(regex).matcher(v).matches();
        } catch (RuntimeException e) {
            return true;
        }
    }

    /** Small sampler for simple patterns: ^[0-9]{n}$ / \d{n} / [A-Z]{n}. Returns null when unsure. */
    static String patternSample(String regex) {
        String r = regex.replaceAll("^\\^|\\$$", "");
        java.util.regex.Matcher m = Pattern.compile("^(\\[0-9]|\\\\d|\\[A-Z]|\\[a-z]|\\[A-Za-z]|\\[A-Za-z0-9])\\{(\\d+)(?:,(\\d+))?}$").matcher(r);
        if (!m.matches()) {
            return null;
        }
        int n = Integer.parseInt(m.group(2));
        String cls = m.group(1);
        String ch = cls.contains("0-9") || cls.contains("\\d") ? "1" : cls.contains("a-z") && !cls.contains("A-Z") ? "a" : "A";
        return ch.repeat(n);
    }
}
