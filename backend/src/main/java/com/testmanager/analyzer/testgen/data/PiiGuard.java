package com.testmanager.analyzer.testgen.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Personal data guard (step4 8.5): generated values must not carry real-looking resident numbers,
 * card numbers, account numbers, phone numbers or e-mail addresses. Detected values are replaced by
 * reserved test values and reported (W5 / stats piiReplaced); LLM prompts are masked before they
 * leave the server.
 */
public final class PiiGuard {

    public static final String RESERVED_RRN = "900101-1000001";
    public static final String RESERVED_CARD = "9999000000000000";
    public static final String RESERVED_ACCOUNT = "99900000000000";
    public static final String RESERVED_PHONE = "010-0000-0000";
    public static final String RESERVED_EMAIL = "test@example.invalid";

    private static final Pattern RRN = Pattern.compile("(?<!\\d)\\d{6}-?[1-8]\\d{6}(?!\\d)");
    private static final Pattern CARD = Pattern.compile("(?<!\\d)\\d(?:[- ]?\\d){12,18}(?!\\d)");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)01[016789]-?\\d{3,4}-?\\d{4}(?!\\d)");
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SECRET_NAME = Pattern.compile("(?i).*(passwd|password|pwd|secret|token|apikey).*");

    private final List<Pattern> accountPatterns;

    public PiiGuard(List<String> accountPatterns) {
        List<Pattern> ps = new ArrayList<>();
        for (String p : accountPatterns == null ? List.<String>of() : accountPatterns) {
            if (p != null && !p.isBlank()) {
                ps.add(Pattern.compile(p.strip()));
            }
        }
        this.accountPatterns = ps;
    }

    public static PiiGuard standard() {
        return new PiiGuard(List.of());
    }

    /** Safe replacement of a value, or the same instance when it is safe. */
    public Object sanitize(String name, Object value) {
        if (!(value instanceof String s) || s.isEmpty() || s.startsWith("${")) {
            return value;
        }
        if (name != null && SECRET_NAME.matcher(name).matches()) {
            return "${secret:" + name + "}";
        }
        String t = s;
        t = replace(RRN, t, m -> m.equals(RESERVED_RRN) || m.replace("-", "").equals(RESERVED_RRN.replace("-", "")) ? m : RESERVED_RRN);
        t = replace(CARD, t, m -> {
            String digits = m.replaceAll("[- ]", "");
            return luhn(digits) && !digits.startsWith("9999") ? "9999" + "0".repeat(digits.length() - 4) : m;
        });
        for (Pattern p : accountPatterns) {
            t = replace(p, t, m -> m.startsWith("999") ? m : RESERVED_ACCOUNT);
        }
        t = replace(PHONE, t, m -> m.replace("-", "").equals("01000000000") ? m : RESERVED_PHONE);
        t = replace(EMAIL, t, m -> m.toLowerCase(Locale.ROOT).endsWith("@example.invalid")
                || m.toLowerCase(Locale.ROOT).endsWith("@example.com") ? m : RESERVED_EMAIL);
        return t.equals(s) ? value : t;
    }

    /** Sanitizes a value map in place; returns the replaced keys. */
    public List<String> sanitize(Map<String, Object> values) {
        List<String> replaced = new ArrayList<>();
        for (Map.Entry<String, Object> e : values.entrySet()) {
            Object s = sanitize(e.getKey(), e.getValue());
            if (s != e.getValue()) {
                e.setValue(s);
                replaced.add(e.getKey());
            }
        }
        return replaced;
    }

    /** Masks personal data patterns in text sent to the LLM. */
    public static String mask(String text) {
        if (text == null) {
            return null;
        }
        String t = RRN.matcher(text).replaceAll("[RRN]");
        t = replace(CARD, t, m -> luhn(m.replaceAll("[- ]", "")) ? "[CARD]" : m);
        t = PHONE.matcher(t).replaceAll("[PHONE]");
        return replace(EMAIL, t, m -> m.endsWith("@example.invalid") || m.endsWith("@example.com") ? m : "[EMAIL]");
    }

    static boolean luhn(String digits) {
        if (digits.length() < 13 || digits.length() > 19) {
            return false;
        }
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (d < 0 || d > 9) {
                return false;
            }
            if (dbl) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    private static String replace(Pattern p, String s, java.util.function.UnaryOperator<String> f) {
        Matcher m = p.matcher(s);
        StringBuilder sb = new StringBuilder();
        boolean any = false;
        while (m.find()) {
            any = true;
            m.appendReplacement(sb, Matcher.quoteReplacement(f.apply(m.group())));
        }
        if (!any) {
            return s;
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
