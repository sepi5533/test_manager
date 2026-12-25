package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;

/**
 * Safety check of a verify SQL (step4 9.6). Every generated or user-edited verify SQL passes here;
 * REJECTED is stored but blocks confirmation (E4). The returned SQL has the row limit appended when
 * the statement is not an aggregate.
 */
public final class SqlGuard {

    public static final int MAX_LENGTH = 4000;
    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(INSERT|UPDATE|DELETE|MERGE|CREATE|ALTER|DROP|TRUNCATE|GRANT|REVOKE|CALL|EXECUTE|EXEC|BEGIN|DECLARE|COMMIT|ROLLBACK|LOCK)\\b");
    private static final Pattern SYS_PACKAGE = Pattern.compile("\\b((?:(?:DBMS|UTL|OWA)_[A-Z0-9_]*|HTP|HTF|SYS)\\.[A-Z_][A-Z0-9_]*)");
    private static final Pattern FOR_UPDATE =Pattern.compile("\\bFOR\\s+UPDATE\\b");
    private static final Pattern FUNC = Pattern.compile("([A-Z_][A-Z0-9_$#]*(?:\\.[A-Z_][A-Z0-9_$#]*)*)\\s*\\(");
    private static final Pattern BIND = Pattern.compile("(?<![:\\w]):([A-Za-z][A-Za-z0-9_]*)");
    private static final Pattern LIMIT = Pattern.compile("\\bFETCH\\s+(FIRST|NEXT)\\b|\\bROWNUM\\b");
    private static final Pattern AGG_ONLY = Pattern.compile("^\\s*SELECT\\s+COUNT\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Set<String> KEYWORDS = Set.of("IN", "EXISTS", "FROM", "JOIN", "ON", "AND", "OR", "NOT", "AS", "WHERE",
            "SELECT", "VALUES", "OVER", "ANY", "ALL", "SOME", "WITH", "THEN", "ELSE", "WHEN", "CASE", "BY", "USING", "IS", "LIKE",
            "BETWEEN", "DISTINCT", "UNION", "INTERSECT", "MINUS", "EXCEPT", "HAVING");
    private static final Set<String> ALLOWED_FUNCS = Set.of("NVL", "NVL2", "COALESCE", "DECODE", "TO_CHAR", "TO_DATE",
            "TO_NUMBER", "TO_TIMESTAMP", "TRIM", "LTRIM", "RTRIM", "COUNT", "MAX", "MIN", "SUM", "AVG", "SUBSTR", "UPPER",
            "LOWER", "LENGTH", "TRUNC", "ROUND", "CAST", "ABS", "REPLACE", "LPAD", "RPAD", "CONCAT", "INSTR", "ADD_MONTHS");

    private SqlGuard() {
    }

    /** One rule violation (code + message). */
    public record Violation(String code, String message) {
    }

    /** status OK / REJECTED, the possibly row-limited SQL, violations and the tables read. */
    public record Result(String status, String sql, List<Violation> violations, Set<String> tables, Set<String> binds) {
        public boolean ok() {
            return "OK".equals(status);
        }
    }

    /**
     * @param allowedTables upper-case table names the query may read (empty: not checked)
     * @param definedBinds  bind names defined in BIND_JSON (null: not checked)
     */
    public static Result check(String sql, Collection<String> allowedTables, Collection<String> definedBinds, int maxRows) {
        List<Violation> v = new ArrayList<>();
        Set<String> tables = new LinkedHashSet<>();
        Set<String> binds = new LinkedHashSet<>();
        if (sql == null || sql.isBlank()) {
            v.add(new Violation("EMPTY", "SQL 없음"));
            return new Result("REJECTED", sql, v, tables, binds);
        }
        String s = sql.strip().replaceAll(";\\s*$", "");
        if (s.contains("${") || s.contains("#{")) {
            v.add(new Violation("UNSAFE_BIND", "${}·#{} 치환식 금지 (이름 바인드만)"));
        }
        String bare = stripLiteralsAndComments(s);
        String up = bare.toUpperCase(Locale.ROOT);
        if (bare.contains(";")) {
            v.add(new Violation("MULTI", "문장 1개만 허용"));
        }
        if (bare.contains("?")) {
            v.add(new Violation("POSITIONAL_BIND", "위치 바인드(?) 금지"));
        }
        String first = up.strip().split("\\s+", 2)[0];
        if (!"SELECT".equals(first) && !"WITH".equals(first)) {
            v.add(new Violation("NOT_SELECT", "SELECT 또는 WITH … SELECT만 허용"));
        }
        Matcher fm = FORBIDDEN.matcher(up);
        if (fm.find()) {
            v.add(new Violation("FORBIDDEN", "금지 키워드 " + fm.group(1)));
        }
        if (FOR_UPDATE.matcher(up).find()) {
            v.add(new Violation("FOR_UPDATE", "FOR UPDATE 금지"));
        }
        if (up.contains("@")) {
            v.add(new Violation("DBLINK", "DB 링크(@) 금지"));
        }
        Matcher fn = FUNC.matcher(up);
        Set<String> badFuncs = new LinkedHashSet<>();
        while (fn.find()) {
            String name = fn.group(1);
            if (KEYWORDS.contains(name)) {
                continue;
            }
            if (name.contains(".") || name.startsWith("DBMS_") || name.startsWith("UTL_") || !ALLOWED_FUNCS.contains(name)) {
                badFuncs.add(name);
            }
        }
        Matcher pkg = SYS_PACKAGE.matcher(up);   // no-argument package functions need no parentheses
        while (pkg.find()) {
            badFuncs.add(pkg.group(1));
        }
        if (!badFuncs.isEmpty()) {
            v.add(new Violation("FUNCTION", "허용되지 않은 함수 " + String.join(", ", badFuncs)));
        }
        Matcher bm = BIND.matcher(bare);
        while (bm.find()) {
            binds.add(bm.group(1));
        }
        if (definedBinds != null) {
            Set<String> missing = new LinkedHashSet<>(binds);
            missing.removeAll(definedBinds);
            if (!missing.isEmpty()) {
                v.add(new Violation("UNBOUND", "BIND_JSON에 없는 바인드 " + String.join(", ", missing)));
            }
        }
        try {
            Statement st = CCJSqlParserUtil.parse(s, p -> p.withTimeOut(JSqlDmlParser.TIMEOUT_MILLIS));
            if (!(st instanceof Select)) {
                v.add(new Violation("NOT_SELECT", "SELECT 문이 아님"));
            } else {
                for (String t : TablesNamesFinder.findTables(s)) {
                    tables.add(t.replace("\"", "").toUpperCase(Locale.ROOT));
                }
            }
        } catch (Exception | Error e) {
            v.add(new Violation("PARSE", "SQL 해석 실패: " + String.valueOf(e.getMessage()).split("\n")[0]));
        }
        Set<String> allowed = new LinkedHashSet<>();
        if (allowedTables != null) {
            allowedTables.forEach(t -> allowed.add(t.toUpperCase(Locale.ROOT)));
        }
        for (String t : tables) {
            String simple = t.contains(".") ? t.substring(t.lastIndexOf('.') + 1) : t;
            if (simple.matches("^(ALL_|DBA_|USER_|V\\$|GV\\$|CDB_).*") || t.startsWith("SYS.")) {
                v.add(new Violation("DICTIONARY", "딕셔너리 뷰 금지 " + t));
            } else if (!allowed.isEmpty() && !allowed.contains(t) && !allowed.contains(simple) && !"DUAL".equals(simple)) {
                v.add(new Violation("TABLE", "허용 목록 밖 테이블 " + t));
            }
        }
        String out = s;
        if (!LIMIT.matcher(up).find() && !AGG_ONLY.matcher(s).find()) {
            out = s + "\n FETCH FIRST " + Math.max(1, maxRows) + " ROWS ONLY";
        }
        if (out.length() > MAX_LENGTH) {
            v.add(new Violation("TOO_LONG", "VERIFY_SQL 4000자 초과"));
        }
        return new Result(v.isEmpty() ? "OK" : "REJECTED", out, v, tables, binds);
    }

    /** {@link #stripLiteralsAndComments} for other packages. */
    public static String stripLiteralsAndCommentsPublic(String s) {
        return stripLiteralsAndComments(s);
    }

    /** Removes comments and replaces string literals with '' so tokens inside them are ignored. */
    static String stripLiteralsAndComments(String s) {
        String x = s.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("--[^\n]*", " ");
        return x.replaceAll("'(?:[^']|'')*'", "''");
    }
}
