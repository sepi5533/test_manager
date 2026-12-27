package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.testgen.sql.DmlStructure.ColumnValue;
import com.testmanager.analyzer.testgen.sql.DmlStructure.Kind;

/**
 * Verify SELECT + expected result from a DML structure (step4 9.2–9.4, 9.7). Deterministic; the
 * result always passes through {@link SqlGuard}. When no key predicate can be built no query is made
 * (W4) – a query reading the whole table is never produced.
 */
public final class VerifySqlSynthesizer {

    static final int MAX_COLUMNS = 20;
    static final int MAX_FALLBACK_KEYS = 5;
    private static final Pattern KEY_NAME = Pattern.compile("^(ID|NO|SEQ|KEY)$|_(ID|NO|SEQ|SN|KEY)$");
    private static final Pattern CODE_NAME = Pattern.compile("_(CD|CODE|YN|AT|SE|TYPE|STAT|STATUS|FLAG)$|^(USE_AT|DEL_YN|STATUS)$");

    /** Options of one synthesis. */
    public record Options(boolean expectReflected, Set<String> pkColumns, List<Pattern> auditColumns,
                          Set<String> responseFields, Function<String, String> paramResolver, int maxRows) {
    }

    /** A synthesized query; {@code sql == null} means none could be built ({@code warning} says why). */
    public record Query(String table, String sql, Map<String, Object> binds, String expectedResult,
                        Map<String, Object> expected, String confidence, SqlGuard.Result guard,
                        Map<String, Object> capture, String warning) {
        public boolean built() {
            return sql != null;
        }
    }

    private VerifySqlSynthesizer() {
    }

    public static List<Pattern> auditPatterns(Collection<String> globs) {
        List<Pattern> out = new ArrayList<>();
        for (String g : globs) {
            out.add(Texts.globToRegex(g.strip().toUpperCase(Locale.ROOT)));
        }
        return out;
    }

    public static Query synthesize(DmlStructure d, Options o) {
        if (d != null && !d.parts().isEmpty()) {
            return none(null, d.message() + " — 검증 쿼리 수동 작성 필요");
        }
        if (d == null || !d.usable()) {
            return none(d == null ? null : d.table(), "DML 구조 해석 실패 — 검증 쿼리 수동 작성 필요");
        }
        String table = d.table();
        Binder b = new Binder(o.paramResolver());
        return switch (d.dmlType()) {
            case "INSERT", "INSERT_SELECT" -> insert(d, o, b);
            case "UPDATE" -> update(d, o, b);
            case "DELETE" -> delete(d, o, b);
            case "MERGE" -> merge(d, o, b);
            default -> none(table, d.dmlType() + " 문은 규칙 합성 대상 아님");
        };
    }

    // ------------------------------------------------------------------ per DML type (9.2)

    private static Query insert(DmlStructure d, Options o, Binder b) {
        List<ColumnValue> keys = keyColumns(d.columns(), o);
        if (keys.isEmpty()) {
            return none(d.table(), "키 술어를 만들 수 없음 (값이 정해진 키 컬럼 없음) — 검증 쿼리 수동 작성 필요");
        }
        String where = predicates(keys, b);
        String conf = confidence(keys, o, d);
        String warn = "INSERT_SELECT".equals(d.dmlType()) ? "INSERT … SELECT: 기대 행 수는 사람이 보완" : null;
        if (!o.expectReflected()) {
            return count(d.table(), where, b, "=", 0, d.table() + "에 데이터가 반영되지 않는다(조건 일치 0건).", conf, o, warn);
        }
        if ("INSERT_SELECT".equals(d.dmlType()) || d.multiRow()) {
            return count(d.table(), where, b, ">=", 1, d.table() + "에 조건에 맞는 데이터가 1건 이상 반영된다.", conf, o, warn);
        }
        Map<String, Object> cols = new LinkedHashMap<>();
        Map<String, Object> capture = new LinkedHashMap<>();
        List<String> select = new ArrayList<>();
        for (ColumnValue cv : d.columns()) {
            if (select.size() >= MAX_COLUMNS) {
                break;
            }
            Map<String, Object> rule = columnRule(cv, o, b);
            if (rule == null) {
                continue;
            }
            select.add(cv.column());
            cols.put(cv.column(), rule);
            if (cv.kind() == Kind.GENERATED && !audit(cv.column(), o)) {
                String var = Texts.decapitalize(camel(cv.column()));
                rule.put("captureAs", var);
                capture.put(var, Map.of("from", "sql", "column", cv.column()));
            }
        }
        Map<String, Object> exp = new LinkedHashMap<>();
        exp.put("rowCount", Map.of("op", "=", "value", 1));
        exp.put("columns", cols);
        String sql = "SELECT " + String.join(", ", select) + "\n  FROM " + d.table() + "\n WHERE " + where;
        return finish(d.table(), sql, b, describeInsert(d.table(), d.columns(), o), exp, conf, o, capture, warn);
    }

    private static Query update(DmlStructure d, Options o, Binder b) {
        List<ColumnValue> keys = whereKeys(d.where());
        if (keys.isEmpty()) {
            return none(d.table(), "UPDATE WHERE에 값이 정해진 등식 조건 없음 — 검증 쿼리 수동 작성 필요");
        }
        String where = predicates(keys, b);
        String conf = confidence(keys, o, d);
        Map<String, Object> cols = new LinkedHashMap<>();
        Set<String> select = new LinkedHashSet<>();
        for (ColumnValue cv : d.columns()) {
            Map<String, Object> rule = columnRule(cv, o, b);
            if (rule != null && select.size() < MAX_COLUMNS) {
                select.add(cv.column());
                cols.put(cv.column(), o.expectReflected() ? rule : Map.of("note", "변경 전 값 유지 (사전값 캡처 필요)"));
            }
        }
        keys.forEach(k -> select.add(k.column()));
        if (select.isEmpty()) {
            return none(d.table(), "UPDATE SET 컬럼을 해석할 수 없음");
        }
        boolean pk = !o.pkColumns().isEmpty() && keys.stream().map(ColumnValue::column).toList().containsAll(o.pkColumns());
        Map<String, Object> exp = new LinkedHashMap<>();
        exp.put("rowCount", pk ? Map.of("op", "=", "value", 1) : Map.of("op", ">=", "value", 1));
        exp.put("columns", cols);
        String text = o.expectReflected()
                ? d.table() + "의 대상 행(" + names(keys) + ")에서 " + names(d.columns()) + " 값이 입력값으로 변경된다."
                : d.table() + "의 대상 행(" + names(keys) + ") 값이 변경되지 않는다.";
        String warn = o.expectReflected() ? null : "UPDATE 미반영 확인은 변경 전 값 캡처가 필요 — 기대 결과 보완";
        String sql = "SELECT " + String.join(", ", select) + "\n  FROM " + d.table() + "\n WHERE " + where;
        return finish(d.table(), sql, b, text, exp, conf, o, Map.of(), warn);
    }

    private static Query delete(DmlStructure d, Options o, Binder b) {
        List<ColumnValue> keys = whereKeys(d.where());
        if (keys.isEmpty()) {
            return none(d.table(), "DELETE WHERE에 값이 정해진 등식 조건 없음 — 검증 쿼리 수동 작성 필요");
        }
        String where = predicates(keys, b);
        String conf = confidence(keys, o, d);
        return o.expectReflected()
                ? count(d.table(), where, b, "=", 0, d.table() + "에서 대상 행(" + names(keys) + ")이 삭제된다(0건).", conf, o, null)
                : count(d.table(), where, b, ">=", 1, d.table() + "의 대상 행(" + names(keys) + ")이 삭제되지 않고 남아 있다.", conf, o,
                        "삭제 미반영 확인은 사전 데이터가 필요");
    }

    private static Query merge(DmlStructure d, Options o, Binder b) {
        List<ColumnValue> keys = new ArrayList<>();
        for (ColumnValue on : d.where()) {
            if (fixed(on) || dateExpr(on)) {
                keys.add(on);
            } else {
                d.columns().stream().filter(c -> c.column().equals(on.column()) && fixed(c)).findFirst().ifPresent(keys::add);
            }
        }
        if (keys.isEmpty()) {
            return none(d.table(), "MERGE ON 조건의 값을 입력값과 연결할 수 없음 — 검증 쿼리 수동 작성 필요");
        }
        String where = predicates(keys, b);
        String conf = confidence(keys, o, d);
        if (!o.expectReflected()) {
            return count(d.table(), where, b, "=", 0, d.table() + "에 데이터가 반영되지 않는다.", conf, o, null);
        }
        Map<String, Object> cols = new LinkedHashMap<>();
        List<String> select = new ArrayList<>();
        // a date written by the statement (history closing: HIST_ENDDE = TO_CHAR(SYSDATE-1, ..)) is checked in the WHERE:
        // the rows of the key that now carry it; other rows of the key (older history) are not the ones changed
        List<ColumnValue> written = new ArrayList<>();
        Set<String> keyCols = new LinkedHashSet<>(keys.stream().map(ColumnValue::column).toList());
        for (ColumnValue cv : d.columns()) {
            Map<String, Object> rule = columnRule(cv, o, b);
            if (rule != null && select.size() < MAX_COLUMNS) {
                select.add(cv.column());
                cols.put(cv.column(), rule);
            } else if (rule == null && dateExpr(cv) && !keyCols.contains(cv.column()) && written.stream().noneMatch(w -> w.column().equals(cv.column()))) {
                written.add(cv);
            }
        }
        boolean closes = cols.isEmpty() && !written.isEmpty();
        if (closes) {
            written.forEach(w -> select.add(w.column()));
            where = where + "\n   AND " + predicates(written, b);
        }
        if (select.isEmpty()) {
            keys.forEach(k -> select.add(k.column()));
        }
        keys.stream().map(ColumnValue::column).filter(k -> !select.contains(k)).forEach(select::add);
        Map<String, Object> exp = new LinkedHashMap<>();
        exp.put("rowCount", closes ? Map.of("op", ">=", "value", 1) : Map.of("op", "=", "value", 1));
        exp.put("columns", cols);
        String sql = "SELECT " + String.join(", ", select) + "\n  FROM " + d.table() + "\n WHERE " + where;
        String text = closes
                ? d.table() + "의 대상 행(" + names(keys) + ")에서 " + names(written) + " 값이 처리 시점 기준 값(" 
                        + String.join(", ", written.stream().map(ColumnValue::text).toList()) + ")으로 바뀐 행이 1건 이상 있다."
                : d.table() + "에 대상 행(" + names(keys) + ")이 1건 존재하고 값이 입력값과 같다.";
        return finish(d.table(), sql, b, text, exp, conf, o, Map.of(), null);
    }

    // ------------------------------------------------------------------ key selection (9.3)

    static List<ColumnValue> keyColumns(List<ColumnValue> cols, Options o) {
        List<ColumnValue> fixedCols = cols.stream().filter(VerifySqlSynthesizer::fixed).toList();
        if (!o.pkColumns().isEmpty()) {
            List<ColumnValue> pk = fixedCols.stream().filter(c -> o.pkColumns().contains(c.column())).toList();
            if (!pk.isEmpty()) {
                return pk;
            }
        }
        List<ColumnValue> named = fixedCols.stream()
                .filter(c -> c.kind() == Kind.BIND && KEY_NAME.matcher(c.column()).find()).toList();
        if (!named.isEmpty()) {
            return named;
        }
        List<ColumnValue> out = new ArrayList<>();
        for (ColumnValue c : fixedCols) {
            if (c.kind() == Kind.BIND && !CODE_NAME.matcher(c.column()).find() && !audit(c.column(), o)) {
                out.add(c);
                if (out.size() >= MAX_FALLBACK_KEYS) {
                    break;
                }
            }
        }
        return out;
    }

    private static List<ColumnValue> whereKeys(List<ColumnValue> where) {
        return where.stream().filter(VerifySqlSynthesizer::fixed).toList();
    }

    private static final java.util.regex.Pattern WORD = java.util.regex.Pattern.compile("[A-Za-z_][A-Za-z0-9_$]*");
    private static final Set<String> DATE_WORDS = Set.of("TO_CHAR", "TO_DATE", "TRUNC", "ADD_MONTHS", "SYSDATE", "SYSTIMESTAMP",
            "CURRENT_DATE", "CURRENT_TIMESTAMP", "TO_NUMBER");

    /**
     * A value computed from the clock only, as a day/month key ({@code TO_CHAR(SYSDATE, 'YYYYMMDD')}, {@code TRUNC(SYSDATE)}):
     * the verify query can repeat it (same day). A bare SYSDATE (a time stamp) is not – it never compares equal later.
     */
    public static boolean dateExpr(ColumnValue c) {
        if (c.path() != null || c.text() == null || (c.kind() != Kind.EXPR && c.kind() != Kind.GENERATED)) {
            return false;
        }
        String t = c.text().strip();
        String u = t.toUpperCase(Locale.ROOT);
        if (!(u.startsWith("TO_CHAR(") || u.startsWith("TRUNC(")) || t.length() > 120 || t.matches(".*[:#$;?].*") || t.contains("--")) {
            return false;
        }
        String noStrings = t.replaceAll("'[^']*'", "''");
        java.util.regex.Matcher m = WORD.matcher(noStrings);
        boolean clock = false;
        while (m.find()) {
            String w = m.group().toUpperCase(Locale.ROOT);
            if (!DATE_WORDS.contains(w)) {
                return false;
            }
            clock |= !w.startsWith("TO_") && !"TRUNC".equals(w) && !"ADD_MONTHS".equals(w);
        }
        return clock;
    }

    private static boolean fixed(ColumnValue c) {
        return c.kind() == Kind.BIND || c.kind() == Kind.LITERAL && c.literal() != null;
    }

    private static String confidence(List<ColumnValue> keys, Options o, DmlStructure d) {
        boolean pk = !o.pkColumns().isEmpty() && keys.stream().allMatch(k -> o.pkColumns().contains(k.column()));
        boolean resolved = keys.stream().allMatch(k -> k.kind() != Kind.BIND || o.paramResolver().apply(k.path()) != null);
        if (pk && resolved && DmlStructure.OK.equals(d.status())) {
            return "HIGH";
        }
        return DmlStructure.OK.equals(d.status()) && resolved ? "MEDIUM" : "LOW";
    }

    // ------------------------------------------------------------------ expected (9.7)

    private static Map<String, Object> columnRule(ColumnValue cv, Options o, Binder b) {
        Map<String, Object> r = new LinkedHashMap<>();
        if (audit(cv.column(), o) && cv.kind() != Kind.LITERAL) {
            r.put("notNull", true);
            return r;
        }
        switch (cv.kind()) {
            case BIND -> r.put("eq", b.source(cv.path()));
            case LITERAL -> {
                if (cv.literal() == null) {
                    r.put("isNull", true);
                } else {
                    r.put("eq", Map.of("literal", cv.literal()));
                }
            }
            case GENERATED -> r.put("notNull", true);
            case EXPR -> {
                if (cv.path() == null) {
                    return null;
                }
                r.put("notNull", true);
            }
            default -> {
                return null;
            }
        }
        return r;
    }

    private static boolean audit(String column, Options o) {
        return o.auditColumns().stream().anyMatch(p -> p.matcher(column).matches());
    }

    private static String describeInsert(String table, List<ColumnValue> cols, Options o) {
        List<String> eq = new ArrayList<>();
        List<String> nn = new ArrayList<>();
        List<String> lit = new ArrayList<>();
        for (ColumnValue c : cols) {
            if (audit(c.column(), o) || c.kind() == Kind.GENERATED) {
                nn.add(c.column());
            } else if (c.kind() == Kind.BIND) {
                eq.add(c.column());
            } else if (c.kind() == Kind.LITERAL && c.literal() != null) {
                lit.add(c.column() + "='" + c.literal() + "'");
            }
        }
        StringBuilder sb = new StringBuilder(table + "에 1건 생성.");
        if (!eq.isEmpty()) {
            sb.append(' ').append(String.join(", ", eq)).append("는 입력값과 같다.");
        }
        if (!lit.isEmpty()) {
            sb.append(' ').append(String.join(", ", lit)).append('.');
        }
        if (!nn.isEmpty()) {
            sb.append(' ').append(String.join(", ", nn)).append("는 값이 있다.");
        }
        return Texts.cut(sb.toString(), 4000);
    }

    // ------------------------------------------------------------------ assembly

    private static Query count(String table, String where, Binder b, String op, int value, String text, String conf,
                               Options o, String warn) {
        Map<String, Object> exp = new LinkedHashMap<>();
        exp.put("rowCount", Map.of("op", "=", "value", 1));
        String key = switch (op) {
            case ">=" -> "gte";
            case "<=" -> "lte";
            default -> "eq";
        };
        exp.put("columns", Map.of("CNT", Map.of(key, Map.of("literal", value))));
        String sql = "SELECT COUNT(*) AS CNT\n  FROM " + table + "\n WHERE " + where;
        return finish(table, sql, b, text, exp, conf, o, Map.of(), warn);
    }

    private static Query finish(String table, String sql, Binder b, String text, Map<String, Object> exp, String conf,
                                Options o, Map<String, Object> capture, String warn) {
        Set<String> allowed = new LinkedHashSet<>();
        allowed.add(table);
        SqlGuard.Result g = SqlGuard.check(sql, allowed, b.binds.keySet(), o.maxRows());
        return new Query(table, g.sql(), new LinkedHashMap<>(b.binds), text, exp, conf, g, capture, warn);
    }

    private static Query none(String table, String warning) {
        return new Query(table, null, Map.of(), null, Map.of(), "LOW", null, Map.of(), warning);
    }

    private static String predicates(List<ColumnValue> keys, Binder b) {
        List<String> p = new ArrayList<>();
        for (ColumnValue k : keys) {
            p.add(dateExpr(k) ? k.column() + " = " + k.text() : k.column() + " = :" + b.bind(k));
        }
        return String.join("\n   AND ", p);
    }

    private static String names(List<ColumnValue> cols) {
        return String.join(", ", cols.stream().map(ColumnValue::column).toList());
    }

    public static String camel(String column) {
        StringBuilder sb = new StringBuilder();
        boolean up = true;
        for (char ch : column.toLowerCase(Locale.ROOT).toCharArray()) {
            if (ch == '_') {
                up = true;
            } else {
                sb.append(up ? Character.toUpperCase(ch) : ch);
                up = false;
            }
        }
        return sb.toString();
    }

    /** Bind name allocation and value sources (9.4). */
    static final class Binder {
        final Map<String, Object> binds = new LinkedHashMap<>();
        final Map<String, String> byKey = new LinkedHashMap<>();
        final Function<String, String> resolver;

        Binder(Function<String, String> resolver) {
            this.resolver = resolver;
        }

        String bind(ColumnValue k) {
            String key = k.kind() == Kind.BIND ? "P:" + k.path() : "L:" + k.literal();
            String name = byKey.get(key);
            if (name != null) {
                return name;
            }
            String base = k.kind() == Kind.BIND ? SqlPrep.bindName(k.path()) : Texts.decapitalize(camel(k.column()));
            name = SqlPrep.uniqueName(base, binds);
            binds.put(name, k.kind() == Kind.BIND ? source(k.path()) : Map.of("literal", k.literal()));
            byKey.put(key, name);
            return name;
        }

        Map<String, Object> source(String mybatisPath) {
            String p = resolver.apply(mybatisPath);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("param", p != null ? p : mybatisPath);
            if (p == null) {
                m.put("unresolved", true);
            }
            return m;
        }
    }
}
