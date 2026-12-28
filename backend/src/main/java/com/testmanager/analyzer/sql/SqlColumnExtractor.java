package com.testmanager.analyzer.sql;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Columns a SQL statement reads and writes (ontology design 08, 3.5). Works on tokens with its own scopes (sub-queries, inline
 * views, WITH, aliases), because statements with all dynamic branches expanded often cannot be parsed. The dictionary (table →
 * columns) settles unqualified names and {@code *}; a name whose table cannot be told is AMBIGUOUS, never guessed.
 */
public final class SqlColumnExtractor {

    public static final String UNKNOWN_TABLE = "?";

    /**
     * @param access    READ / WRITE
     * @param useKind   SELECT, JOIN, WHERE, GROUP, ORDER, SET, INSERT, VALUES
     * @param valueKind of a WRITE: BIND, LITERAL, EXPR; else null
     * @param resolve   QUALIFIED (alias), SINGLE_TABLE, META (dictionary), AMBIGUOUS
     */
    public record Use(String table, String column, String access, String useKind, String valueKind, String resolve) {
    }

    /**
     * @param notInDictionary TABLE.COLUMN written with an alias although the dictionary of the table has no such column
     * @param unmatched       unqualified names none of the tables in reach has: aliases, variables of a block, words of the syntax
     */
    public record Result(List<Use> uses, Set<String> notInDictionary, Set<String> unmatched) {
    }

    /** table null: a view (inline view, WITH name, table function); columns null: not known. */
    private record Source(String table, String alias, Set<String> columns) {
        boolean named(String q) {
            return q.equals(alias) || alias == null && table != null && q.equals(bare(table));
        }
    }

    private record Scope(List<Source> sources, Scope outer) {
    }

    private record Range(int from, int to) {
    }

    private static final Set<String> SET_OPS = Set.of("UNION", "INTERSECT", "MINUS", "EXCEPT");
    private static final Set<String> DML = Set.of("SELECT", "WITH", "INSERT", "UPDATE", "DELETE", "MERGE");
    private static final Set<String> JOIN_WORDS = Set.of("LEFT", "RIGHT", "INNER", "OUTER", "FULL", "CROSS", "NATURAL", "JOIN", "APPLY", "ON",
            "USING", "PARTITION", "SAMPLE", "PIVOT", "UNPIVOT", "AS", "WHEN", "SET", "VALUES", "SELECT", "WHERE", "LATERAL", "RETURNING");
    private static final Set<String> KEYWORDS = Set.of("SELECT", "DISTINCT", "UNIQUE", "ALL", "FROM", "WHERE", "AND", "OR", "NOT", "IN", "IS",
            "NULL", "LIKE", "ESCAPE", "BETWEEN", "EXISTS", "CASE", "WHEN", "THEN", "ELSE", "END", "AS", "ON", "ANY", "SOME", "UNION", "INTERSECT",
            "MINUS", "EXCEPT", "GROUP", "BY", "ORDER", "HAVING", "ASC", "DESC", "NULLS", "FIRST", "LAST", "CONNECT", "START", "WITH", "PRIOR",
            "NOCYCLE", "SIBLINGS", "OVER", "PARTITION", "WITHIN", "KEEP", "DENSE_RANK", "ROWS", "RANGE", "UNBOUNDED", "PRECEDING", "FOLLOWING",
            "CURRENT", "ROW", "FETCH", "NEXT", "ONLY", "OFFSET", "FOR", "UPDATE", "OF", "NOWAIT", "WAIT", "SKIP", "LOCKED", "INTO", "VALUES",
            "SET", "INSERT", "DELETE", "MERGE", "USING", "MATCHED", "DATE", "TIMESTAMP", "INTERVAL", "SYSDATE", "SYSTIMESTAMP", "CURRENT_DATE",
            "CURRENT_TIMESTAMP", "ROWNUM", "ROWID", "LEVEL", "CONNECT_BY_ISLEAF", "CONNECT_BY_ISCYCLE", "NEXTVAL", "CURRVAL", "DEFAULT", "TRUE",
            "FALSE", "AT", "ZONE", "GROUPING", "SETS", "RETURNING", "BEGIN", "LOOP", "IF", "ELSIF", "EXIT", "BULK", "COLLECT", "LIMIT",
            "SEPARATOR", "OVERFLOW", "ERROR", "TRUNCATE");
    /** Words that are columns only when a dictionary says so. */
    private static final Set<String> SOFT = Set.of("YEAR", "MONTH", "DAY", "HOUR", "MINUTE", "SECOND", "USER", "TIME", "BOTH", "LEADING",
            "TRAILING", "RETURN", "FORMAT", "ABSENT", "JSON", "KEY", "VALUE", "PATH", "CHAR", "VARCHAR2", "NUMBER", "COUNT", "UID");
    private static final Set<String> PSEUDO = Set.of("ROWID", "ROWNUM", "LEVEL", "NEXTVAL", "CURRVAL", "ORA_ROWSCN", "COLUMN_VALUE");
    private static final Set<String> OPERAND_WORDS = Set.of("END", "NULL", "SYSDATE", "SYSTIMESTAMP", "ROWNUM", "LEVEL", "ROWID", "NEXTVAL",
            "CONNECT_BY_ISLEAF");

    private final List<String> t;
    private final Map<String, Set<String>> dict;
    private final Map<String, Use> uses = new LinkedHashMap<>();
    private final Set<String> notInDictionary = new LinkedHashSet<>();
    private final Set<String> unmatched = new LinkedHashSet<>();

    private SqlColumnExtractor(List<String> t, Map<String, Set<String>> dict) {
        this.t = t;
        this.dict = dict;
    }

    /** @param sql normalized statement ({@link SqlNormalizer}); dictionary: table name without owner → columns in order */
    public static Result of(String sql, Map<String, Set<String>> dictionary) {
        if (sql == null || sql.isBlank()) {
            return new Result(List.of(), Set.of(), Set.of());
        }
        // a name with ${…} in it is one name that is not known: ${KIND.COLUMN}_ID
        List<String> tokens = SqlStandardChecker.tokens(sql.replaceAll("[\\w$#]*(?:\\$\\{[^}]*}[\\w#]*)+", "\\${DYN}"));
        SqlColumnExtractor x = new SqlColumnExtractor(tokens, dictionary);
        x.script(0, tokens.size());
        return new Result(new ArrayList<>(x.uses.values()), x.notInDictionary, x.unmatched);
    }

    // ------------------------------------------------------------------ statements

    /** One statement, or the statements of a PL/SQL block. */
    private void script(int from, int to) {
        Scope none = new Scope(List.of(), null);
        for (int i = from; i < to;) {
            int end = i;
            while (end < to && !";".equals(t.get(end))) {
                end++;
            }
            int s = i;
            while (s < end && !(DML.contains(t.get(s)) && (s == i || Set.of("BEGIN", "THEN", "ELSE", "LOOP", "IS", "AS").contains(t.get(s - 1))))) {
                s = "(".equals(t.get(s)) ? close(s, end) + 1 : s + 1;
            }
            s = Math.min(s, end);
            subqueries(i, s, none);
            if (s < end) {
                statement(s, end, none);
            }
            i = end + 1;
        }
    }

    private void statement(int i, int to, Scope outer) {
        switch (t.get(i)) {
            case "INSERT" -> insert(i + 1, to, outer);
            case "UPDATE" -> update(i + 1, to, outer);
            case "DELETE" -> delete(i + 1, to, outer);
            case "MERGE" -> merge(i + 1, to, outer);
            default -> query(i, to, outer, Map.of(), false);
        }
    }

    private void insert(int i, int to, Scope outer) {
        while (i < to && !"INTO".equals(t.get(i))) {
            i++;
        }
        while (i < to && "INTO".equals(t.get(i))) { // INSERT ALL has several
            int[] at = {i + 1};
            Source target = table(at, to);
            i = insertInto(target, at[0], to, outer, outer);
        }
        while (i < to && !DML.contains(t.get(i))) {
            i++;
        }
        if (i < to) {
            query(i, to, outer, Map.of(), false);
        }
    }

    /** [(columns)] VALUES (…) or [(columns)] followed by a query; returns the position after it. */
    private int insertInto(Source target, int i, int to, Scope outer, Scope valueScope) {
        List<String> cols = null;
        if ("(".equals(at(i)) && !isQuery(i + 1)) {
            int c = close(i, to);
            cols = names(i + 1, c);
            i = c + 1;
        }
        List<String> kinds = new ArrayList<>();
        if ("VALUES".equals(at(i)) && "(".equals(at(i + 1))) {
            int c = close(i + 1, to);
            for (Range r : split(i + 2, c)) {
                kinds.add(valueKind(r.from(), r.to()));
                expr(r.from(), r.to(), valueScope, "VALUES", Set.of());
            }
            i = c + 1;
        } else if (isQuery(i)) {
            int from = topLevel(i + 1, to, "FROM");
            for (Range r : split(i + 1, from)) {
                kinds.add(valueKind(r.from(), r.to()));
            }
        }
        if (cols == null) {
            star(target, "WRITE", "INSERT");
        } else {
            for (int k = 0; k < cols.size(); k++) {
                write(target, cols.get(k), "INSERT", kinds.size() == cols.size() ? kinds.get(k) : "EXPR");
            }
        }
        return i;
    }

    private void update(int i, int to, Scope outer) {
        int[] at = {i};
        List<Source> target = new ArrayList<>();
        List<Range> joins = new ArrayList<>();
        int set = topLevel(i, to, "SET");
        sources(at[0], set, outer, Map.of(), target, joins);
        Scope scope = new Scope(target, outer);
        joins.forEach(r -> expr(r.from(), r.to(), scope, "JOIN", Set.of()));
        assignments(set + 1, to, target.isEmpty() ? null : target.get(0), scope);
    }

    /** a = expr, (b, c) = (SELECT …) [WHERE …]; returns nothing, reads to the end of the range. */
    private void assignments(int from, int to, Source target, Scope scope) {
        int where = Math.min(topLevel(from, to, "WHERE"), topLevel(from, to, "RETURNING"));
        for (Range r : split(from, Math.min(where, to))) {
            int eq = topLevel(r.from(), r.to(), "=");
            String kind = valueKind(eq + 1, r.to());
            for (String c : names(r.from(), Math.min(eq, r.to()))) {
                write(target, c, "SET", kind);
            }
            // branches of a dynamic SQL without a comma: A = ? B = ?
            int next = topLevel(eq + 1, r.to(), "=");
            if (next < r.to() && next - 1 > eq + 1 && isName(t.get(next - 1)) && !KEYWORDS.contains(t.get(next - 1)) && topLevel(eq + 1, r.to(), "CASE") >= next) {
                write(target, t.get(next - 1), "SET", valueKind(next + 1, r.to()));
                expr(eq + 1, ".".equals(t.get(next - 2)) ? next - 3 : next - 1, scope, "SET", Set.of());
                expr(next + 1, r.to(), scope, "SET", Set.of());
            } else {
                expr(eq + 1, r.to(), scope, "SET", Set.of());
            }
        }
        if (where < to) {
            expr(where + 1, to, scope, "WHERE", Set.of());
        }
    }

    private void delete(int i, int to, Scope outer) {
        List<Source> target = new ArrayList<>();
        List<Range> joins = new ArrayList<>();
        int where = topLevel(i, to, "WHERE");
        sources("FROM".equals(at(i)) ? i + 1 : i, where, outer, Map.of(), target, joins);
        if (where < to) {
            expr(where + 1, to, new Scope(target, outer), "WHERE", Set.of());
        }
    }

    private void merge(int i, int to, Scope outer) {
        int using = topLevel(i, to, "USING");
        int on = topLevel(using, to, "ON");
        int when = topLevel(on, to, "WHEN");
        List<Source> all = new ArrayList<>();
        List<Range> joins = new ArrayList<>();
        sources("INTO".equals(at(i)) ? i + 1 : i, using, outer, Map.of(), all, joins);
        Source target = all.isEmpty() ? null : all.get(0);
        sources(using + 1, on, outer, Map.of(), all, joins);
        Scope scope = new Scope(all, outer);
        expr(on + 1, when, scope, "JOIN", Set.of());
        while (when < to) {
            int next = topLevel(when + 1, to, "WHEN");
            int then = topLevel(when, next, "THEN");
            expr(when + 1, then, scope, "WHERE", Set.of());
            if ("UPDATE".equals(at(then + 1))) {
                int del = topLevel(then + 2, next, "DELETE");
                assignments(then + 3, del, target, scope);
                if (del < next) {
                    expr(del + 1, next, scope, "WHERE", Set.of());
                }
            } else if ("INSERT".equals(at(then + 1))) {
                int end = insertInto(target, then + 2, next, outer, scope);
                expr(end, next, scope, "WHERE", Set.of());
            }
            when = next;
        }
    }

    // ------------------------------------------------------------------ queries

    /** Reads a query; returns the names of its columns, null when they are not known. */
    private Set<String> query(int i, int to, Scope outer, Map<String, Set<String>> with, boolean exists) {
        Map<String, Set<String>> views = new LinkedHashMap<>(with);
        if ("WITH".equals(at(i))) {
            i++;
            while (i < to && !"SELECT".equals(t.get(i))) {
                String name = t.get(i++);
                Set<String> cols = null;
                if ("(".equals(at(i))) {
                    int c = close(i, to);
                    cols = new LinkedHashSet<>(names(i + 1, c));
                    i = c + 1;
                }
                if (!"AS".equals(at(i)) || !"(".equals(at(i + 1))) {
                    break;
                }
                int c = close(i + 1, to);
                views.put(name, cols); // a recursive WITH reads itself
                Set<String> read = query(i + 2, c, outer, views, false);
                views.put(name, cols != null ? cols : read);
                i = ",".equals(at(c + 1)) ? c + 2 : c + 1;
            }
        }
        if ("(".equals(at(i))) { // (SELECT …) UNION (SELECT …)
            int c = close(i, to);
            Set<String> first = query(i + 1, c, outer, views, exists);
            rest(c + 1, to, outer, views, exists);
            return first;
        }
        int end = to;
        for (String op : SET_OPS) {
            end = Math.min(end, topLevel(i, to, op));
        }
        end = topLevel(i + 1, end, "SELECT"); // the branches of a <choose> stand one after the other: SELECT … SELECT …
        Set<String> cols = block(i, end, outer, views, exists);
        if (end < to && "SELECT".equals(t.get(end))) {
            Set<String> other = query(end, to, outer, views, exists);
            if (cols != null && other != null) {
                cols.addAll(other);
            }
            return other == null ? null : cols;
        }
        rest(end, to, outer, views, exists);
        return cols;
    }

    private void rest(int i, int to, Scope outer, Map<String, Set<String>> views, boolean exists) {
        if (i < to && SET_OPS.contains(t.get(i))) {
            i = "ALL".equals(at(i + 1)) ? i + 2 : i + 1;
            if (i < to) {
                query(i, to, outer, views, exists);
            }
        }
    }

    /** One SELECT … FROM … WHERE … without set operators. */
    private Set<String> block(int i, int to, Scope outer, Map<String, Set<String>> views, boolean exists) {
        int list = i + 1;
        while (list < to && Set.of("DISTINCT", "UNIQUE", "ALL").contains(t.get(list))) {
            list++;
        }
        int from = topLevel(list, to, "FROM");
        int listEnd = Math.min(topLevel(list, to, "INTO"), from); // SELECT … INTO variable FROM …
        listEnd = Math.min(listEnd, topLevel(list, to, "BULK"));
        // clauses in the order they are written
        List<Integer> cuts = new ArrayList<>();
        for (int k = from + 1; k < to; k++) {
            String s = t.get(k);
            if ("(".equals(s)) {
                k = close(k, to);
            } else if (clause(k) != null) {
                cuts.add(k);
            }
        }
        cuts.add(to);
        List<Source> sources = new ArrayList<>();
        List<Range> joins = new ArrayList<>();
        Scope scope = new Scope(sources, outer);
        if (from < to) {
            sources(from + 1, cuts.get(0), outer, views, sources, joins);
        }
        Set<String> out = new LinkedHashSet<>();
        Set<String> aliases = new HashSet<>();
        for (Range r : split(list, listEnd)) {
            out = item(r, scope, out, aliases, exists, views);
        }
        for (Range r : joins) {
            if ("USING".equals(at(r.from() - 2)) && "(".equals(at(r.from() - 1))) {
                for (String c : names(r.from(), r.to())) {
                    sources.stream().filter(s -> s.table() != null && s.columns() != null && s.columns().contains(c))
                            .forEach(s -> add(s.table(), c, "READ", "JOIN", null, "META"));
                }
            } else {
                expr(r.from(), r.to(), scope, "JOIN", Set.of(), views);
            }
        }
        for (int k = 0; k + 1 < cuts.size(); k++) {
            String kind = clause(cuts.get(k));
            if (!"SKIP".equals(kind)) {
                expr(cuts.get(k) + 1, cuts.get(k + 1), scope, kind, "ORDER".equals(kind) ? aliases : Set.of(), views);
            }
        }
        return out;
    }

    /** The use kind of the clause that starts at the token; null when no clause starts there. */
    private String clause(int k) {
        String next = at(k + 1);
        return switch (t.get(k)) {
            case "WHERE" -> "WHERE";
            case "START" -> "WITH".equals(next) ? "WHERE" : null;
            case "CONNECT" -> "BY".equals(next) ? "WHERE" : null;
            case "GROUP" -> "BY".equals(next) ? "GROUP" : null;
            case "HAVING" -> "GROUP";
            case "ORDER" -> "BY".equals(next) || "SIBLINGS".equals(next) ? "ORDER" : null;
            case "FOR" -> "UPDATE".equals(next) ? "SKIP" : null;
            case "FETCH", "OFFSET", "LIMIT" -> "SKIP";
            default -> null;
        };
    }

    /** One item of a select list: its columns are read; its name goes to the output columns. */
    private Set<String> item(Range r, Scope scope, Set<String> out, Set<String> aliases, boolean exists, Map<String, Set<String>> views) {
        if (r.from() >= r.to()) {
            return out;
        }
        int last = r.to() - 1;
        if ("*".equals(t.get(last)) && (r.from() == last || ".".equals(t.get(last - 1)))) {
            String q = r.from() == last ? null : t.get(last - 2);
            Set<String> all = out;
            for (Source s : scope.sources()) {
                if (q != null && !s.named(q)) {
                    continue;
                }
                if (!exists && s.table() != null) {
                    star(s, "READ", "SELECT");
                }
                if (s.columns() == null) {
                    all = null;
                } else if (all != null) {
                    all.addAll(s.columns());
                }
            }
            return all;
        }
        int end = r.to();
        String name = isName(t.get(last)) ? t.get(last) : null;
        if (name != null && last > r.from()) {
            String prev = t.get(last - 1);
            if ("AS".equals(prev)) {
                end = last - 1;
                aliases.add(name);
            } else if (!".".equals(prev) && operandEnd(last - 1) && !KEYWORDS.contains(name)) {
                end = last;
                aliases.add(name);
            }
        }
        expr(r.from(), end, scope, "SELECT", Set.of(), views);
        if (name != null && out != null) {
            out.add(name);
        }
        return out;
    }

    private boolean operandEnd(int i) {
        String s = t.get(i);
        return ")".equals(s) || "''".equals(s) || "?".equals(s) || Character.isDigit(s.charAt(0)) || s.startsWith("${") || OPERAND_WORDS.contains(s)
                || isName(s) && !KEYWORDS.contains(s);
    }

    // ------------------------------------------------------------------ FROM

    private Source table(int[] at, int to) {
        int i = at[0];
        StringBuilder name = new StringBuilder(i < to ? t.get(i++) : "");
        while (".".equals(at(i)) && i + 1 < to) {
            name.append('.').append(t.get(i + 1));
            i += 2;
        }
        String alias = null;
        if (i < to && isName(t.get(i)) && !JOIN_WORDS.contains(t.get(i))) {
            alias = t.get(i++);
        }
        at[0] = i;
        return source(name.toString(), alias);
    }

    private Source source(String name, String alias) {
        if (name.contains("${")) {
            return new Source(UNKNOWN_TABLE, alias, null);
        }
        if (alias != null && (dict.containsKey(alias) || branch(bare(name), alias))) {
            return new Source(UNKNOWN_TABLE, alias, null); // the tables of the branches of a <choose>: UPDATE TB_A TB_B SET
        }
        if ("DUAL".equals(bare(name))) {
            return new Source(null, alias, Set.of("DUMMY"));
        }
        return new Source(name, alias, dict.get(bare(name)));
    }

    /** The alias looks like a table (same prefix, TB_) and qualifies no column. */
    private boolean branch(String table, String alias) {
        int p = table.indexOf('_');
        if (p < 1 || !alias.startsWith(table.substring(0, p + 1))) {
            return false;
        }
        for (int i = 0; i + 1 < t.size(); i++) {
            if (alias.equals(t.get(i)) && ".".equals(t.get(i + 1))) {
                return false;
            }
        }
        return true;
    }

    /** Tables and views of a FROM clause; join conditions are returned to be read when every source is known. */
    private void sources(int i, int to, Scope outer, Map<String, Set<String>> views, List<Source> out, List<Range> joins) {
        while (i < to) {
            String s = t.get(i);
            if ("ON".equals(s)) {
                int end = i + 1;
                while (end < to && !",".equals(t.get(end)) && !Set.of("JOIN", "LEFT", "RIGHT", "INNER", "FULL", "CROSS", "NATURAL", "OUTER").contains(joinWord(end))) {
                    end = "(".equals(t.get(end)) ? close(end, to) + 1 : end + 1;
                }
                end = Math.min(end, to);
                joins.add(new Range(i + 1, end));
                i = end;
                continue;
            }
            if ("USING".equals(s) && "(".equals(at(i + 1))) {
                int c = close(i + 1, to);
                joins.add(new Range(i + 2, c));
                i = c + 1;
                continue;
            }
            if (",".equals(s) || JOIN_WORDS.contains(s)) {
                if (("PIVOT".equals(s) || "UNPIVOT".equals(s)) && !out.isEmpty()) {
                    out.add(new Source(null, null, null)); // its columns are made by the PIVOT
                }
                i = !",".equals(s) && Set.of("PIVOT", "UNPIVOT", "PARTITION", "SAMPLE").contains(s) && "(".equals(at(i + 1)) ? close(i + 1, to) + 1 : i + 1;
                continue;
            }
            String table = null;
            Set<String> columns = null;
            if ("(".equals(s)) {
                int c = close(i, to);
                if (isQuery(i + 1) || "(".equals(at(i + 1)) && isQuery(i + 2)) {
                    columns = query(i + 1, c, new Scope(out, outer), views, false);
                } else {
                    sources(i + 1, c, outer, views, out, joins); // (A JOIN B ON …)
                    i = c + 1;
                    continue;
                }
                i = c + 1;
            } else if (isName(s) || s.startsWith("${")) {
                StringBuilder name = new StringBuilder(s);
                i++;
                while (".".equals(at(i)) && i + 1 < to) {
                    name.append('.').append(t.get(i + 1));
                    i += 2;
                }
                if ("(".equals(at(i)) && i < to) { // TABLE(…), JSON_TABLE(…)
                    i = close(i, to) + 1;
                } else if (name.indexOf(".") < 0 && views.containsKey(name.toString())) {
                    columns = views.get(name.toString());
                    out.add(view(i, to, columns, name.toString()));
                    i = afterAlias(i, to);
                    continue;
                } else {
                    table = name.toString();
                }
            } else {
                i++;
                continue;
            }
            String alias = alias(i, to);
            i = afterAlias(i, to);
            if (table != null && !table.contains("${") && alias != null && (dict.containsKey(alias) || branch(bare(table), alias)) && alias(i, to) != null) {
                List<String> branches = new ArrayList<>(List.of(table)); // FROM TB_A TB_B X: the branches of a <choose> with one alias
                while (alias(i, to) != null) {
                    branches.add(alias);
                    alias = alias(i, to);
                    i = afterAlias(i, to);
                }
                for (String b : branches) {
                    out.add(new Source(b, alias, dict.get(bare(b))));
                }
                continue;
            }
            out.add(table == null ? new Source(null, alias, columns) : source(table, alias));
        }
    }

    private Source view(int i, int to, Set<String> columns, String name) {
        String alias = alias(i, to);
        return new Source(null, alias == null ? name : alias, columns);
    }

    private String joinWord(int i) {
        // LEFT( and RIGHT( are not joins
        return "(".equals(at(i + 1)) ? "" : t.get(i);
    }

    private String alias(int i, int to) {
        int a = "AS".equals(at(i)) ? i + 1 : i;
        return a < to && isName(t.get(a)) && !JOIN_WORDS.contains(t.get(a)) ? t.get(a) : null;
    }

    private int afterAlias(int i, int to) {
        return alias(i, to) == null ? i : "AS".equals(t.get(i)) ? i + 2 : i + 1;
    }

    // ------------------------------------------------------------------ expressions

    private void expr(int from, int to, Scope scope, String kind, Set<String> aliases) {
        expr(from, to, scope, kind, aliases, Map.of());
    }

    private void subqueries(int from, int to, Scope scope) {
        for (int i = from; i < to; i++) {
            if ("(".equals(t.get(i)) && isQuery(i + 1)) {
                int c = close(i, to);
                query(i + 1, c, scope, Map.of(), false);
                i = c;
            }
        }
    }

    private void expr(int from, int to, Scope scope, String kind, Set<String> aliases, Map<String, Set<String>> with) {
        for (int i = from; i < to; i++) {
            String s = t.get(i);
            if ("(".equals(s) && isQuery(i + 1)) {
                int c = close(i, to);
                query(i + 1, c, scope, with, "EXISTS".equals(at(i - 1)));
                i = c;
                continue;
            }
            if (s.startsWith("${") && ".".equals(at(i + 1))) {
                i += 2;
                continue;
            }
            if (!isName(s)) {
                continue;
            }
            if (".".equals(at(i + 1)) && i + 2 < to) {
                int c = i + 2;
                while (".".equals(at(c + 1)) && c + 2 < to) {
                    c += 2;
                }
                if (!"(".equals(at(c + 1)) || "+".equals(at(c + 2))) { // PACKAGE.FUNCTION(…) is no column, A.X (+) is
                    qualified(t.get(c - 2), t.get(c), scope, kind);
                }
                i = c;
                continue;
            }
            if ("(".equals(at(i + 1)) && !"+".equals(at(i + 2)) || KEYWORDS.contains(s) || "AS".equals(at(i - 1)) || aliases.contains(s)
                    || "FROM".equals(at(i + 1)) && SOFT.contains(s)) {
                continue;
            }
            unqualified(s, scope, kind);
        }
    }

    private void qualified(String q, String column, Scope scope, String kind) {
        if (!isName(column) || PSEUDO.contains(column)) {
            return;
        }
        for (Scope s = scope; s != null; s = s.outer()) {
            List<Source> named = s.sources().stream().filter(x -> x.named(q)).toList();
            boolean branches = named.size() > 1 && named.stream().anyMatch(x -> x.columns() == null || x.columns().contains(column));
            for (Source src : named) {
                if (branches && src.columns() != null && !src.columns().contains(column)) {
                    continue; // a column only the other branch has
                }
                if (src.table() != null) {
                    if (src.columns() != null && !src.columns().contains(column)) {
                        notInDictionary.add(bare(src.table()) + "." + column);
                    }
                    add(src.table(), column, "READ", kind, null, UNKNOWN_TABLE.equals(src.table()) ? "AMBIGUOUS" : "QUALIFIED");
                }
            }
            if (!named.isEmpty()) {
                return;
            }
        }
        add(UNKNOWN_TABLE, column, "READ", kind, null, "AMBIGUOUS");
    }

    private void unqualified(String column, Scope scope, String kind) {
        for (Scope s = scope; s != null; s = s.outer()) {
            List<Source> has = s.sources().stream().filter(x -> x.columns() != null && x.columns().contains(column)).toList();
            if (has.size() == 1) {
                Source src = has.get(0);
                if (src.table() != null) {
                    add(src.table(), column, "READ", kind, null, s.sources().size() == 1 ? "SINGLE_TABLE" : "META");
                }
                return;
            }
            if (has.size() > 1) {
                if (has.stream().anyMatch(x -> x.table() != null)) {
                    add(UNKNOWN_TABLE, column, "READ", kind, null, "AMBIGUOUS");
                }
                return;
            }
            if (s.sources().stream().anyMatch(x -> x.columns() == null)) {
                if (SOFT.contains(column)) {
                    return;
                }
                Source only = s.sources().size() == 1 ? s.sources().get(0) : null;
                boolean single = only != null && only.table() != null && !UNKNOWN_TABLE.equals(only.table());
                add(single ? only.table() : UNKNOWN_TABLE, column, "READ", kind, null, single ? "SINGLE_TABLE" : "AMBIGUOUS");
                return;
            }
        }
        unmatched.add(column); // every table in reach is known and none has it
    }

    private void write(Source target, String column, String kind, String value) {
        if (target == null) {
            return;
        }
        String table = target.table() == null ? UNKNOWN_TABLE : target.table();
        if (target.columns() != null && !target.columns().contains(column)) {
            notInDictionary.add(bare(table) + "." + column);
        }
        add(table, column, "WRITE", kind, value, UNKNOWN_TABLE.equals(table) ? "AMBIGUOUS" : "SINGLE_TABLE");
    }

    /** Every column of the table; the single column "*" when the dictionary does not have the table. */
    private void star(Source s, String access, String kind) {
        if (s.table() == null) {
            return;
        }
        String value = "WRITE".equals(access) ? "EXPR" : null;
        if (s.columns() == null) {
            add(s.table(), "*", access, kind, value, "AMBIGUOUS");
        } else {
            s.columns().forEach(c -> add(s.table(), c, access, kind, value, "META"));
        }
    }

    private void add(String table, String column, String access, String kind, String value, String resolve) {
        uses.putIfAbsent(String.join("|", table, column, access, kind), new Use(table, column, access, kind, value, resolve));
    }

    private String valueKind(int from, int to) {
        if (to - from != 1) {
            return to - from == 2 && "-".equals(at(from)) && Character.isDigit(t.get(from + 1).charAt(0)) ? "LITERAL" : "EXPR";
        }
        String s = t.get(from);
        return "?".equals(s) ? "BIND" : "''".equals(s) || "NULL".equals(s) || Character.isDigit(s.charAt(0)) ? "LITERAL" : "EXPR";
    }

    // ------------------------------------------------------------------ tokens

    /** Column names of a list or of the left side of an assignment: the last part of A.B, no words of the syntax. */
    private List<String> names(int from, int to) {
        List<String> out = new ArrayList<>();
        for (int i = from; i < to; i++) {
            if (isName(t.get(i)) && !".".equals(at(i + 1)) && !(KEYWORDS.contains(t.get(i)) && !".".equals(at(i - 1)))) {
                out.add(t.get(i));
            }
        }
        return out;
    }

    /** Parts between the commas that are not in parentheses. */
    private List<Range> split(int from, int to) {
        List<Range> out = new ArrayList<>();
        int start = from;
        for (int i = from; i < to; i++) {
            if ("(".equals(t.get(i))) {
                i = close(i, to);
            } else if (",".equals(t.get(i))) {
                out.add(new Range(start, i));
                start = i + 1;
            }
        }
        if (start < to) {
            out.add(new Range(start, to));
        }
        return out;
    }

    private int topLevel(int from, int to, String word) {
        for (int i = Math.max(from, 0); i < to; i++) {
            if ("(".equals(t.get(i))) {
                i = close(i, to);
            } else if (word.equals(t.get(i)) && !".".equals(at(i - 1))) {
                return i;
            }
        }
        return to;
    }

    /** Position of the closing parenthesis, at most {@code to - 1}… {@code to} when it is missing. */
    private int close(int open, int to) {
        int depth = 0;
        for (int i = open; i < to; i++) {
            if ("(".equals(t.get(i))) {
                depth++;
            } else if (")".equals(t.get(i)) && --depth == 0) {
                return i;
            }
        }
        return to;
    }

    private boolean isQuery(int i) {
        return "SELECT".equals(at(i)) || "WITH".equals(at(i));
    }

    private String at(int i) {
        return i >= 0 && i < t.size() ? t.get(i) : null;
    }

    private static boolean isName(String s) {
        return !s.isEmpty() && (Character.isLetter(s.charAt(0)) || s.charAt(0) == '_');
    }

    static String bare(String table) {
        return table.substring(table.lastIndexOf('.') + 1);
    }

    /** Dictionary rows (table, column) in column order → the map {@link #of} takes. */
    public static Map<String, Set<String>> dictionary(Collection<String[]> rows) {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        rows.forEach(r -> out.computeIfAbsent(r[0].toUpperCase(Locale.ROOT), k -> new LinkedHashSet<>()).add(r[1].toUpperCase(Locale.ROOT)));
        return out;
    }
}
