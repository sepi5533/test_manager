package com.testmanager.analyzer.impact;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.util.TablesNamesFinder;

/**
 * Tables a SQL statement reads or writes (impact analysis R5). The table an INSERT / UPDATE / DELETE / MERGE changes is
 * WRITE, every other table READ. JSqlParser first; a statement it cannot parse falls back to FROM / JOIN / INTO patterns.
 */
public final class SqlTableExtractor {

    public record Use(String table, String access, String rule) {
    }

    private static final Pattern TARGET = Pattern.compile(
            "(?:^|;|\\bBEGIN\\b)\\s*(?:INSERT\\s+(?:ALL\\s+)?INTO|UPDATE|DELETE(?:\\s+FROM)?|MERGE\\s+INTO)\\s+([A-Za-z_][\\w$#]*(?:\\.[A-Za-z_][\\w$#]*)?)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern NAMED = Pattern.compile(
            "\\b(?:FROM|JOIN|INTO|UPDATE|USING)\\s+([A-Za-z_][\\w$#]*(?:\\.[A-Za-z_][\\w$#]*)?)", Pattern.CASE_INSENSITIVE);
    /** FROM inside a function, and a function where a table can stand: EXTRACT(YEAR FROM X), JSON_TABLE(…). */
    private static final Pattern NOT_FROM = Pattern.compile(
            "\\b(?:YEAR|MONTH|DAY|HOUR|MINUTE|SECOND|BOTH|LEADING|TRAILING)\\s+FROM\\b|\\b(?:FROM|JOIN|USING)\\s+[A-Za-z_][\\w$#.]*\\s*\\(", Pattern.CASE_INSENSITIVE);
    /** Tables of the branches of a <choose>, one after the other: UPDATE TB_A TB_B SET. Same prefix as the first one. */
    private static final Pattern BRANCHES = Pattern.compile(
            "\\b(?:FROM|JOIN|INTO|UPDATE|USING)\\s+((?:[A-Za-z_][\\w$#]*\\.)?([A-Za-z]+_)[\\w$#]+)((?:\\s+\\2[\\w$#]+)+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CTE = Pattern.compile("(?:\\bWITH|,)\\s*([A-Za-z_][\\w$#]*)\\s+AS\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Set<String> NOT_TABLES = Set.of("DUAL", "SELECT", "WHERE", "SET", "VALUES", "TABLE", "LATERAL", "UNNEST", "OF", "SYSDATE",
            "SYSTIMESTAMP");
    private static final Set<String> WRITES = Set.of("INSERT", "UPDATE", "DELETE", "MERGE");

    private SqlTableExtractor() {
    }

    /** sql: the normalized statement (binds as ?); stmtType: INSERT, SELECT, …; null when nothing could be read. */
    public static List<Use> of(String sql, String stmtType) {
        if (sql == null || sql.isBlank()) {
            return List.of();
        }
        String s = sql.replaceAll("\\$\\{[^}]*}", "DYN_X").strip();
        Set<String> ctes = new LinkedHashSet<>();
        Matcher cm = CTE.matcher(s);
        while (cm.find()) {
            ctes.add(cm.group(1).toUpperCase(Locale.ROOT));
        }
        Set<String> all = new LinkedHashSet<>();
        String rule = "JSQLPARSER";
        try {
            Statement st = CCJSqlParserUtil.parse(s, p -> p.withTimeOut(3000));
            for (String t : new TablesNamesFinder<Void>().getTables(st)) {
                all.add(norm(t));
            }
        } catch (Exception | Error e) {
            rule = "PATTERN";
            Matcher m = NAMED.matcher(NOT_FROM.matcher(s).replaceAll(" ("));
            while (m.find()) {
                all.add(norm(m.group(1)));
            }
        }
        // the tables the statement changes: the target of a DML, every DML of a BEGIN … END block
        Set<String> targets = new LinkedHashSet<>();
        String type = stmtType == null ? "" : stmtType.toUpperCase(Locale.ROOT);
        if (WRITES.contains(type) || s.regionMatches(true, 0, "BEGIN", 0, 5)) {
            Matcher m = TARGET.matcher(s);
            while (m.find()) {
                targets.add(norm(m.group(1)));
            }
            all.addAll(targets);
        }
        Matcher bm = BRANCHES.matcher(s);
        while (bm.find()) {
            for (String t : bm.group(3).strip().split("\\s+")) {
                if (!s.toUpperCase(Locale.ROOT).contains(norm(t) + ".")) { // TB_ORDER TB_O … TB_O.ID is an alias
                    all.add(norm(t));
                    if (targets.contains(norm(bm.group(1)))) {
                        targets.add(norm(t));
                    }
                }
            }
        }
        Map<String, Use> out = new LinkedHashMap<>();
        for (String t : all) {
            String bare = t.substring(t.lastIndexOf('.') + 1);
            if (t.isEmpty() || NOT_TABLES.contains(bare) || ctes.contains(bare) || bare.contains("DYN_X")) {
                continue;
            }
            String access = targets.contains(t) ? "WRITE" : "READ";
            out.putIfAbsent(t + "|" + access, new Use(t, access, rule));
        }
        return new ArrayList<>(out.values());
    }

    private static String norm(String t) {
        return t.replace("\"", "").replace("`", "").strip().toUpperCase(Locale.ROOT);
    }
}
