package com.testmanager.analyzer.ontology;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How much a statement does: joins, subqueries, conditions (CASE WHEN) and function calls (docs/ontology 07, POL-RSK-02). Counted in the text
 * without comments and strings, so that a statement the parser does not understand has a number too.
 */
final class SqlComplexity {

    private static final int U = Pattern.UNICODE_CHARACTER_CLASS;
    private static final Pattern COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern TEXT = Pattern.compile("'[^']*'");
    private static final Pattern PARAM = Pattern.compile("[#$]\\{[^}]*\\}");
    private static final Pattern JOIN = Pattern.compile("\\bJOIN\\b", U);
    private static final Pattern FROM = Pattern.compile("\\bFROM\\b", U);
    private static final Pattern IN_FROM = Pattern.compile("[(),;]|\\b(?:WHERE|GROUP|ORDER|HAVING|UNION|MINUS|CONNECT|START|SET|USING|FETCH|FOR)\\b", U);
    private static final Pattern SUBQUERY = Pattern.compile("\\(\\s*(?:SELECT|WITH)\\b", U);
    private static final Pattern WHEN = Pattern.compile("\\bWHEN\\b(?!\\s+(?:NOT\\s+)?MATCHED\\b)", U);
    private static final Pattern INTO = Pattern.compile("\\bINTO\\s+([\\w.$]+)\\s*\\(", U);
    private static final Pattern WITH_NAME = Pattern.compile("([\\w$]+)\\s*(?:\\([^()]*\\)\\s*)?AS\\s*\\(", U);
    private static final Pattern CALL = Pattern.compile("([A-Z][\\w$.]*)\\s*\\(", U);
    private static final Set<String> KEYWORDS = Set.of("SELECT", "FROM", "WHERE", "AND", "OR", "NOT", "IN", "EXISTS", "ON", "AS", "JOIN", "INNER", "LEFT", "RIGHT", "FULL", "OUTER", "CROSS", "UNION", "ALL", "MINUS",
            "INTERSECT", "VALUES", "INTO", "SET", "WHEN", "THEN", "ELSE", "CASE", "END", "BETWEEN", "LIKE", "OVER", "BY", "USING", "WITH", "DISTINCT", "HAVING", "RETURNING", "ANY", "SOME", "IS", "NULL", "MATCHED",
            "INSERT", "UPDATE", "DELETE", "MERGE", "KEEP", "WITHIN", "GROUP", "PARTITION", "ORDER", "BEGIN", "IF", "VARCHAR2", "NUMBER", "CHAR", "DATE");

    private SqlComplexity() {
    }

    static int of(String sql) {
        if (sql == null) {
            return 0;
        }
        String s = COMMENT.matcher(sql).replaceAll(" ");
        s = TEXT.matcher(s).replaceAll("''");
        s = PARAM.matcher(s).replaceAll(":P").toUpperCase(Locale.ROOT);
        return count(JOIN, s) + commaJoins(s) + count(SUBQUERY, s) + count(WHEN, s) + functions(s);
    }

    private static int count(Pattern p, String s) {
        return (int) p.matcher(s).results().count();
    }

    /** FROM A, B: commas of the same depth up to the next clause. */
    private static int commaJoins(String s) {
        int n = 0;
        Matcher from = FROM.matcher(s);
        Matcher m = IN_FROM.matcher(s);
        while (from.find()) {
            int depth = 0;
            for (int at = from.end(); depth >= 0 && m.find(at); at = m.end()) {
                switch (m.group()) {
                    case "(" -> depth++;
                    case ")" -> depth--;
                    case "," -> n += depth == 0 ? 1 : 0;
                    default -> depth = depth == 0 ? -1 : depth;
                }
            }
        }
        return n;
    }

    /** Names before a parenthesis that are no keyword, no table of an INSERT and no WITH name. */
    private static int functions(String s) {
        Set<String> names = new HashSet<>(KEYWORDS);
        INTO.matcher(s).results().forEach(r -> names.add(r.group(1)));
        WITH_NAME.matcher(s).results().forEach(r -> names.add(r.group(1)));
        return (int) CALL.matcher(s).results().filter(r -> !names.contains(r.group(1))).count();
    }
}
