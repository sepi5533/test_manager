package com.testmanager.analyzer.exec.engine;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Expressions inside string values of the input JSON and binds (step5 6.2): ${today}, ${today:fmt},
 * ${today+30d|m|y}, ${now}, ${now:fmt}, ${uuid8}, ${seq}, ${capture.name}, ${env.name}. Values of a
 * TC are fixed on first use. An unresolvable expression throws {@link Unresolved} (step BLOCK).
 */
public final class ExpressionResolver {

    public static final class Unresolved extends RuntimeException {
        public Unresolved(String m) {
            super(m);
        }
    }

    private static final Pattern EXPR = Pattern.compile("\\$\\{([^}]+)}");
    private static final Pattern TODAY = Pattern.compile("today(?:([+-])(\\d+)([dmy]))?(?::(.+))?");
    private static final Pattern NOW = Pattern.compile("now(?::(.+))?");

    private ExpressionResolver() {
    }

    /** Deep copy of a JSON value with every string resolved. */
    @SuppressWarnings("unchecked")
    public static Object resolve(Object v, ExecContext ctx) {
        if (v instanceof String s) {
            return resolveString(s, ctx);
        }
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            ((Map<String, Object>) m).forEach((k, x) -> out.put(k, resolve(x, ctx)));
            return out;
        }
        if (v instanceof List<?> l) {
            List<Object> out = new ArrayList<>();
            for (Object o : l) {
                out.add(resolve(o, ctx));
            }
            return out;
        }
        return v;
    }

    /** A whole-string expression keeps the type of a capture; mixed text becomes a string. */
    public static Object resolveString(String s, ExecContext ctx) {
        if (s == null || !s.contains("${")) {
            return s;
        }
        Matcher whole = EXPR.matcher(s.strip());
        if (whole.matches()) {
            return one(whole.group(1).strip(), ctx);
        }
        Matcher m = EXPR.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object r = one(m.group(1).strip(), ctx);
            m.appendReplacement(sb, Matcher.quoteReplacement(r == null ? "" : String.valueOf(r)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static Object one(String e, ExecContext ctx) {
        if (e.startsWith("capture.")) {
            String name = e.substring(8);
            if (!ctx.capture.containsKey(name)) {
                throw new Unresolved("캡처 값 없음: " + name);
            }
            return ctx.capture.get(name);
        }
        if (e.startsWith("env.")) {
            String name = e.substring(4);
            if (!ctx.env.containsKey(name)) {
                throw new Unresolved("환경 변수 없음: " + name);
            }
            return ctx.env.get(name);
        }
        if ("seq".equals(e)) {
            return ctx.vars.computeIfAbsent("${seq}", k -> String.valueOf(ctx.seq));
        }
        if ("uuid8".equals(e)) {
            return ctx.vars.computeIfAbsent("${uuid8}", k -> UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        }
        Matcher t = TODAY.matcher(e);
        if (t.matches()) {
            return ctx.vars.computeIfAbsent("${" + e + "}", k -> {
                LocalDate d = ctx.clock.toLocalDate();
                if (t.group(1) != null) {
                    long n = Long.parseLong(t.group(2)) * ("-".equals(t.group(1)) ? -1 : 1);
                    d = switch (t.group(3)) {
                        case "m" -> d.plusMonths(n);
                        case "y" -> d.plusYears(n);
                        default -> d.plusDays(n);
                    };
                }
                return d.format(format(t.group(4), "yyyyMMdd"));
            });
        }
        Matcher n = NOW.matcher(e);
        if (n.matches()) {
            return ctx.vars.computeIfAbsent("${" + e + "}", k -> ctx.clock.format(format(n.group(1), "yyyyMMddHHmmss")));
        }
        throw new Unresolved("알 수 없는 표현식: ${" + e + "}");
    }

    private static DateTimeFormatter format(String f, String dflt) {
        try {
            return DateTimeFormatter.ofPattern(f == null || f.isBlank() ? dflt : f.strip());
        } catch (IllegalArgumentException ex) {
            throw new Unresolved("날짜 형식 오류: " + f);
        }
    }

    /**
     * Value of a bind / expected source (step4 9.7): {"param": path}, {"capture": name},
     * {"literal": v}, {"today": fmt?}, {"expr": "${...}"} or a plain value.
     */
    public static Object source(Object src, ExecContext ctx) {
        if (!(src instanceof Map<?, ?> m)) {
            return src instanceof String s ? resolveString(s, ctx) : src;
        }
        if (m.containsKey("literal")) {
            Object l = m.get("literal");
            return l instanceof String s ? resolveString(s, ctx) : l;
        }
        if (m.containsKey("capture")) {
            String name = String.valueOf(m.get("capture"));
            if (!ctx.capture.containsKey(name)) {
                throw new Unresolved("캡처 값 없음: " + name);
            }
            return ctx.capture.get(name);
        }
        if (m.containsKey("param")) {
            String path = String.valueOf(m.get("param"));
            Object v = lookup(ctx.input, path);
            if (v == NONE) {
                throw new Unresolved("입력값 없음: " + path);
            }
            return v;
        }
        if (m.containsKey("today")) {
            Object f = m.get("today");
            return resolveString("${today" + (f instanceof String s && !s.isBlank() && !"true".equals(s) ? ":" + s : "") + "}", ctx);
        }
        if (m.containsKey("expr")) {
            return resolveString(String.valueOf(m.get("expr")), ctx);
        }
        throw new Unresolved("값 원천을 알 수 없음: " + m.keySet());
    }

    public static final Object NONE = new Object();

    /** Flat input lookup: exact path, then the last segment (VO prefix dropped by MODEL binding). */
    public static Object lookup(Map<String, Object> flat, String path) {
        if (flat.containsKey(path)) {
            return flat.get(path);
        }
        String last = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
        if (flat.containsKey(last)) {
            return flat.get(last);
        }
        for (Map.Entry<String, Object> e : flat.entrySet()) {
            if (e.getKey().endsWith("." + last)) {
                return e.getValue();
            }
        }
        return NONE;
    }
}
