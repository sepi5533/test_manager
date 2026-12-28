package com.testmanager.analyzer.sql;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * SQL that breaks the data standard (ontology design 07, INF-STD-01): {@code *} or {@code alias.*} in a select list.
 * Reads tokens instead of a parse tree, because SQL with all dynamic branches expanded often cannot be parsed.
 */
public final class SqlStandardChecker {

    /** Stage of the issues: kept apart from SQL_ANALYZED, whose issues mean "could not be analysed". */
    public static final String STAGE = "SQL_STANDARD";

    /** What the star reads. All forms are violations for now; exceptions are an open decision (D7-6). */
    public enum Form {
        TABLE("테이블 직접 조회"), INLINE_VIEW("인라인 뷰·WITH 조회"), EXISTS("EXISTS 안의 조회"), UNKNOWN("조회 대상 확인 필요");

        private final String label;

        Form(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /** @param text the star as written: {@code *} or {@code A.*} */
    public record Star(String text, Form form) {
    }

    private record Source(String name, String alias, boolean view) {
    }

    private static final Set<String> SELECT_WORDS = Set.of("SELECT", "DISTINCT", "UNIQUE", "ALL");
    private static final Set<String> FROM_END = Set.of("WHERE", "GROUP", "ORDER", "HAVING", "CONNECT", "START", "UNION", "INTERSECT",
            "MINUS", "EXCEPT", "FETCH", "OFFSET", "LIMIT", "FOR", "MODEL", "SELECT", ";");
    private static final Set<String> NOT_ALIAS = Set.of("LEFT", "RIGHT", "INNER", "OUTER", "FULL", "CROSS", "NATURAL", "JOIN", "ON",
            "USING", "PARTITION", "SAMPLE", "PIVOT", "UNPIVOT");

    private SqlStandardChecker() {
    }

    /** One ERROR issue per statement that uses SELECT *; returns the number of such statements. */
    public static int check(List<SqlStmtFact> statements, IssueCollector issues) {
        int n = 0;
        for (SqlStmtFact s : statements) {
            List<Star> stars = selectStars(s.getNormalizedSql());
            if (stars.isEmpty()) {
                continue;
            }
            n++;
            String forms = stars.stream().map(Star::form).distinct().sorted().map(Form::label).collect(Collectors.joining(", "));
            String texts = stars.stream().map(Star::text).distinct().collect(Collectors.joining(", "));
            issues.error(ErrorCode.STD_SQL_001, Texts.cut("SELECT * 사용 " + stars.size() + "곳 [" + forms + "]: " + texts, 1000),
                    s.getFilePath(), s.getBeginLine(), s.getSqlKey());
        }
        return n;
    }

    /** Stars in the select lists of a normalized statement ({@link SqlNormalizer}); COUNT(*) and products are not stars. */
    public static List<Star> selectStars(String sql) {
        List<Star> out = new ArrayList<>();
        if (sql == null || sql.indexOf('*') < 0) {
            return out;
        }
        List<String> t = tokens(sql);
        Set<String> withNames = withNames(t);
        for (int i = 1; i < t.size(); i++) {
            if (!"*".equals(t.get(i))) {
                continue;
            }
            String prev = t.get(i - 1);
            String next = at(t, i + 1);
            if (".".equals(prev) && i >= 2) {
                int start = i - 2;
                while (start >= 2 && ".".equals(t.get(start - 1))) {
                    start -= 2;
                }
                if (!"(".equals(at(t, start - 1))) {
                    out.add(new Star(String.join("", t.subList(start, i + 1)), form(t, i, t.get(i - 2), withNames)));
                }
            } else if (!"(".equals(prev) && (SELECT_WORDS.contains(prev) || ",".equals(prev) || "FROM".equals(next) || ",".equals(next))) {
                out.add(new Star("*", form(t, i, null, withNames)));
            }
        }
        return out;
    }

    private static Form form(List<String> t, int star, String qualifier, Set<String> withNames) {
        int select = star;
        for (int depth = 0; select >= 0; select--) {
            String s = t.get(select);
            if (")".equals(s)) {
                depth++;
            } else if ("(".equals(s) && --depth < 0) {
                return Form.UNKNOWN;
            } else if (depth == 0 && "SELECT".equals(s)) {
                break;
            }
        }
        if ("(".equals(at(t, select - 1)) && "EXISTS".equals(at(t, select - 2))) {
            return Form.EXISTS;
        }
        List<Source> sources = sources(t, star, withNames);
        if (qualifier != null) {
            sources = sources.stream().filter(s -> qualifier.equals(s.alias()) || s.alias() == null && qualifier.equals(s.name())).toList();
        }
        if (sources.isEmpty()) {
            return Form.UNKNOWN;
        }
        return sources.stream().allMatch(Source::view) ? Form.INLINE_VIEW : Form.TABLE;
    }

    /** Tables and views of the FROM clause that belongs to the select list at {@code from}. */
    private static List<Source> sources(List<String> t, int from, Set<String> withNames) {
        List<Source> out = new ArrayList<>();
        int i = from;
        while (i < t.size() && !"FROM".equals(t.get(i))) {
            if (")".equals(t.get(i))) {
                return out;
            }
            i = "(".equals(t.get(i)) ? close(t, i) + 1 : i + 1;
        }
        boolean item = true;
        i++;
        while (i < t.size() && !")".equals(t.get(i)) && !FROM_END.contains(t.get(i))) {
            String s = t.get(i);
            if (!item) {
                item = ",".equals(s) || "JOIN".equals(s) || "APPLY".equals(s);
                i = "(".equals(s) ? close(t, i) + 1 : i + 1;
                continue;
            }
            item = false;
            String name = null;
            boolean view = false;
            if ("(".equals(s)) {
                view = "SELECT".equals(at(t, i + 1)) || "WITH".equals(at(t, i + 1)) || "(".equals(at(t, i + 1));
                i = close(t, i) + 1;
            } else {
                boolean owner = false;
                name = s;
                i++;
                while (".".equals(at(t, i)) && i + 1 < t.size()) {
                    owner = true;
                    name = t.get(i + 1);
                    i += 2;
                }
                view = !owner && withNames.contains(name);
                if ("(".equals(at(t, i))) { // TABLE(…)
                    i = close(t, i) + 1;
                }
            }
            if ("AS".equals(at(t, i))) {
                i++;
            }
            String alias = at(t, i);
            boolean named = alias != null && isName(alias) && !NOT_ALIAS.contains(alias) && !FROM_END.contains(alias);
            out.add(new Source(name, named ? alias : null, view));
            if (named) {
                i++;
            }
        }
        return out;
    }

    /** Names defined by WITH: {@code NAME [(columns)] AS ( SELECT}. */
    private static Set<String> withNames(List<String> t) {
        Set<String> out = new HashSet<>();
        if (!t.contains("WITH")) {
            return out;
        }
        for (int i = 1; i + 2 < t.size(); i++) {
            if (!"AS".equals(t.get(i)) || !"(".equals(t.get(i + 1)) || !Set.of("SELECT", "WITH", "(").contains(t.get(i + 2))) {
                continue;
            }
            int n = i - 1;
            if (")".equals(t.get(n))) {
                while (n > 0 && !"(".equals(t.get(n))) {
                    n--;
                }
                n--;
            }
            if (n > 0 && Set.of("WITH", ",", "RECURSIVE").contains(t.get(n - 1))) {
                out.add(t.get(n));
            }
        }
        return out;
    }

    private static int close(List<String> t, int open) {
        int depth = 0;
        for (int i = open; i < t.size(); i++) {
            if ("(".equals(t.get(i))) {
                depth++;
            } else if (")".equals(t.get(i)) && --depth == 0) {
                return i;
            }
        }
        return t.size();
    }

    private static String at(List<String> t, int i) {
        return i >= 0 && i < t.size() ? t.get(i) : null;
    }

    private static boolean isName(String s) {
        char c = s.charAt(0);
        return Character.isLetter(c) || c == '_' || c == '$';
    }

    /** Names (quotes removed), numbers, 'literals', ${…} and single characters; comments and hints are left out. */
    private static List<String> tokens(String s) {
        List<String> out = new ArrayList<>();
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            int j = i + 1;
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (s.startsWith("/*", i)) {
                int end = s.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                continue;
            }
            if (c == '\'') {
                while (j < n && (s.charAt(j) != '\'' || j + 1 < n && s.charAt(j + 1) == '\'')) {
                    j += s.charAt(j) == '\'' ? 2 : 1;
                }
                out.add("''");
                i = j + 1;
                continue;
            }
            if (c == '"') {
                int end = s.indexOf('"', j);
                end = end < 0 ? n : end;
                out.add(s.substring(j, end).toUpperCase(Locale.ROOT));
                i = end + 1;
                continue;
            }
            if (s.startsWith("${", i)) {
                int end = s.indexOf('}', i);
                j = end < 0 ? n : end + 1;
            } else if (Character.isDigit(c)) {
                while (j < n && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) {
                    j++;
                }
            } else if (Character.isLetter(c) || c == '_') {
                while (j < n && (Character.isLetterOrDigit(s.charAt(j)) || "_$#".indexOf(s.charAt(j)) >= 0 && !s.startsWith("${", j))) {
                    j++;
                }
            }
            out.add(s.substring(i, j).toUpperCase(Locale.ROOT));
            i = j;
        }
        return out;
    }
}
