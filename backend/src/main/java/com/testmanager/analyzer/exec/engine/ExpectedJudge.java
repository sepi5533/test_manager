package com.testmanager.analyzer.exec.engine;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Deterministic judgement of a verify query (step5 8.1): rowCount {op, value} and per-column
 * eq / ne / notNull / isNull / in / like / gte / lte, plus captureAs. Every judged row must satisfy
 * a column rule ("match":"any" → at least one). The LLM never takes part here.
 */
public final class ExpectedJudge {

    public static final String VERSION = "J1";

    /** Rows of a query: upper-case column names and string values (null = SQL NULL). */
    public record Rows(List<String> columns, List<List<String>> rows) {
        public List<Map<String, String>> maps() {
            List<Map<String, String>> out = new ArrayList<>();
            for (List<String> r : rows) {
                Map<String, String> m = new LinkedHashMap<>();
                for (int i = 0; i < columns.size(); i++) {
                    m.put(columns.get(i), i < r.size() ? r.get(i) : null);
                }
                out.add(m);
            }
            return out;
        }
    }

    public record Verdict(boolean pass, List<Map<String, Object>> items, Map<String, Object> captures, String blockReason) {
    }

    private ExpectedJudge() {
    }

    /** Rows after the action minus the baseline rows (multiset difference on whole-row values). */
    public static List<List<String>> delta(List<List<String>> after, List<List<String>> before) {
        Map<List<String>, Integer> left = new HashMap<>();
        for (List<String> r : before) {
            left.merge(r, 1, Integer::sum);
        }
        List<List<String>> out = new ArrayList<>();
        for (List<String> r : after) {
            Integer n = left.get(r);
            if (n != null && n > 0) {
                left.put(r, n - 1);
            } else {
                out.add(r);
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    public static Verdict judge(Map<String, Object> expected, Rows judged, ExecContext ctx) {
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> captures = new LinkedHashMap<>();
        boolean pass = true;
        Map<String, Object> exp = expected == null ? Map.of() : expected;
        if (exp.isEmpty()) {
            return new Verdict(false, items, captures, "기대 결과(EXPECTED_JSON) 없음");
        }
        int n = judged.rows().size();
        if (exp.get("rowCount") instanceof Map<?, ?> rc) {
            String op = rc.get("op") == null ? "=" : String.valueOf(rc.get("op"));
            long v = num(rc.get("value"), 1);
            boolean ok = switch (op) {
                case ">=" -> n >= v;
                case "<=" -> n <= v;
                case ">" -> n > v;
                case "<" -> n < v;
                case "!=", "<>" -> n != v;
                default -> n == v;
            };
            items.add(item("rowCount", op, v, n, ok));
            pass &= ok;
        }
        boolean any = "any".equalsIgnoreCase(String.valueOf(exp.get("match")));
        List<Map<String, String>> rows = judged.maps();
        if (exp.get("columns") instanceof Map<?, ?> cols && !cols.isEmpty()) {
            for (Map.Entry<?, ?> e : cols.entrySet()) {
                String col = String.valueOf(e.getKey()).toUpperCase(Locale.ROOT);
                if (!(e.getValue() instanceof Map<?, ?> rule)) {
                    continue;
                }
                Map<String, Object> r = (Map<String, Object>) rule;
                if (r.get("captureAs") != null && !rows.isEmpty()) {
                    String v = rows.get(0).get(col);
                    captures.put(String.valueOf(r.get("captureAs")), v);
                }
                for (Map.Entry<String, Object> op : r.entrySet()) {
                    String o = op.getKey();
                    if ("captureAs".equals(o) || "match".equals(o)) {
                        continue;
                    }
                    Object want;
                    try {
                        want = switch (o) {
                            case "notNull", "isNull" -> null;
                            case "in" -> inList(op.getValue(), ctx);
                            default -> ExpressionResolver.source(op.getValue(), ctx);
                        };
                    } catch (ExpressionResolver.Unresolved u) {
                        items.add(item(col, o, String.valueOf(op.getValue()), null, false));
                        return new Verdict(false, items, captures, "기대값 해석 실패: " + u.getMessage());
                    }
                    if (rows.isEmpty()) {
                        items.add(item(col, o, show(want), "(행 없음)", false));
                        pass = false;
                        continue;
                    }
                    int hits = 0;
                    String firstBad = null;
                    for (Map<String, String> row : rows) {
                        String actual = row.get(col);
                        if (!row.containsKey(col)) {
                            items.add(item(col, o, show(want), "(결과에 컬럼 없음)", false));
                            return new Verdict(false, items, captures, null);
                        }
                        if (test(o, actual, want)) {
                            hits++;
                        } else if (firstBad == null) {
                            firstBad = actual;
                        }
                    }
                    boolean ok = any ? hits > 0 : hits == rows.size();
                    items.add(item(col, o, show(want), ok ? rows.get(0).get(col) : firstBad, ok));
                    pass &= ok;
                }
            }
        }
        return new Verdict(pass, items, captures, null);
    }

    private static List<Object> inList(Object v, ExecContext ctx) {
        List<Object> out = new ArrayList<>();
        if (v instanceof List<?> l) {
            for (Object o : l) {
                out.add(ExpressionResolver.source(o, ctx));
            }
        } else {
            out.add(ExpressionResolver.source(v, ctx));
        }
        return out;
    }

    static boolean test(String op, String actual, Object want) {
        String a = actual == null || actual.isEmpty() ? null : actual.strip();
        return switch (op) {
            case "notNull" -> a != null;
            case "isNull" -> a == null;
            case "eq" -> eq(a, want);
            case "ne" -> !eq(a, want);
            case "in" -> want instanceof List<?> l && l.stream().anyMatch(w -> eq(a, w));
            case "like" -> a != null && want != null && like(a, String.valueOf(want));
            case "gte" -> cmp(a, want) != null && cmp(a, want) >= 0;
            case "lte" -> cmp(a, want) != null && cmp(a, want) <= 0;
            case "gt" -> cmp(a, want) != null && cmp(a, want) > 0;
            case "lt" -> cmp(a, want) != null && cmp(a, want) < 0;
            default -> false;
        };
    }

    static boolean eq(String a, Object want) {
        String w = want == null ? null : String.valueOf(want).strip();
        if (w != null && w.isEmpty()) {
            w = null; // Oracle: '' is NULL
        }
        if (a == null || w == null) {
            return a == null && w == null;
        }
        if (a.equals(w)) {
            return true;
        }
        BigDecimal x = decimal(a);
        BigDecimal y = decimal(w);
        if (x != null && y != null) {
            return x.compareTo(y) == 0;
        }
        String da = date(a);
        String dw = date(w);
        return da != null && da.equals(dw);
    }

    static Integer cmp(String a, Object want) {
        if (a == null || want == null) {
            return null;
        }
        String w = String.valueOf(want).strip();
        BigDecimal x = decimal(a);
        BigDecimal y = decimal(w);
        if (x != null && y != null) {
            return x.compareTo(y);
        }
        String da = date(a);
        String dw = date(w);
        if (da != null && dw != null) {
            return da.compareTo(dw);
        }
        return a.compareTo(w);
    }

    private static BigDecimal decimal(String s) {
        try {
            return s.matches("[-+]?\\d+(\\.\\d+)?") ? new BigDecimal(s) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static final Pattern DATE = Pattern.compile("(\\d{4})[-./]?(\\d{2})[-./]?(\\d{2})(?:[ T](\\d{2}):?(\\d{2}):?(\\d{2})?.*)?");

    /** yyyyMMdd[HHmmss] of a date-like value, else null. */
    static String date(String s) {
        var m = DATE.matcher(s.strip());
        if (!m.matches()) {
            return null;
        }
        String d = m.group(1) + m.group(2) + m.group(3);
        if (m.group(4) != null) {
            d += m.group(4) + m.group(5) + (m.group(6) == null ? "00" : m.group(6));
        }
        return d.length() == 14 && d.endsWith("000000") ? d.substring(0, 8) : d;
    }

    static boolean like(String a, String pattern) {
        StringBuilder re = new StringBuilder();
        for (char c : pattern.toCharArray()) {
            switch (c) {
                case '%' -> re.append(".*");
                case '_' -> re.append('.');
                default -> re.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(re.toString(), Pattern.DOTALL).matcher(a).matches();
    }

    private static long num(Object o, long dflt) {
        if (o instanceof Number n) {
            return n.longValue();
        }
        try {
            return o == null ? dflt : Long.parseLong(String.valueOf(o).strip());
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    private static String show(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static Map<String, Object> item(String target, String op, Object expected, Object actual, boolean pass) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("target", target);
        m.put("op", op);
        m.put("expected", expected);
        m.put("actual", actual);
        m.put("pass", pass);
        return m;
    }
}
