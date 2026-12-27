package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.sql.DmlStructure.ColumnValue;
import com.testmanager.analyzer.testgen.sql.DmlStructure.Kind;

/**
 * Minimal reader for statements JSqlParser rejects (step4 5.2.2): target table, the INSERT column
 * list (values paired only when both lists split cleanly), SET columns and AND-ed {@code col = :bind}
 * predicates. Result status is PARTIAL; anything else is FAILED.
 */
public class FallbackDmlTokenizer implements DmlStructureParser {

    private static final Pattern INSERT = Pattern.compile(
            "^INSERT\\s+(?:ALL\\s+)?INTO\\s+([\\w.$#\"]+)(?:\\s+\\w+)?\\s*\\(([^()]*)\\)\\s*VALUES\\s*\\((.*?)\\)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern INSERT_COLS = Pattern.compile(
            "^INSERT\\s+(?:ALL\\s+)?INTO\\s+([\\w.$#\"]+)(?:\\s+\\w+)?\\s*\\(([^()]*)\\)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern UPDATE = Pattern.compile(
            "^UPDATE\\s+([\\w.$#\"]+)(?:\\s+\\w+)?\\s+SET\\s+(.*?)(?:\\s+WHERE\\s+(.*?))?(?:\\s+RETURNING\\s+.*)?$", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern DELETE = Pattern.compile(
            "^DELETE\\s+(?:FROM\\s+)?([\\w.$#\"]+)(?:\\s+\\w+)?(?:\\s+WHERE\\s+(.*?))?(?:\\s+RETURNING\\s+.*)?$", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    /** Branches of a dynamic SQL written one after another: three or more names where one table is expected. */
    private static final Pattern TABLE_CHOICE = Pattern.compile(
            "^(INSERT\\s+INTO|UPDATE|DELETE\\s+FROM)\\s+([\\w.$#\"]+(?:\\s+(?!(?:SET|WHERE|VALUES|SELECT)\\b)[\\w.$#\"]+){2,})\\s*(?=\\(|SET\\b|WHERE\\b|$)(.*)$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern EQ = Pattern.compile("(?:\\w+\\.)?(\\w+)\\s*=\\s*(:\\w+|'[^']*'|-?\\d+(?:\\.\\d+)?)");

    @Override
    public DmlStructure parse(String mybatisSql) {
        SqlPrep prep = SqlPrep.of(mybatisSql);
        String s = prep.sql().replaceAll("--[^\n]*", " ").replaceAll("/\\*.*?\\*/", " ").strip();
        Matcher m;
        if ((m = TABLE_CHOICE.matcher(s)).find()) {
            return choice(m, prep);
        }
        if ((m = INSERT.matcher(s)).find()) {
            List<String> cols = split(m.group(2));
            List<String> vals = split(m.group(3));
            List<ColumnValue> out = new ArrayList<>();
            for (int i = 0; i < cols.size(); i++) {
                out.add(i < vals.size() && cols.size() == vals.size() ? value(cols.get(i), vals.get(i), prep)
                        : new ColumnValue(col(cols.get(i)), Kind.EXPR, null, null, null));
            }
            return partial("INSERT", m.group(1), out, new ArrayList<>(), prep);
        }
        if ((m = INSERT_COLS.matcher(s)).find()) {
            List<ColumnValue> out = new ArrayList<>();
            for (String c : split(m.group(2))) {
                out.add(new ColumnValue(col(c), Kind.EXPR, null, null, null));
            }
            return partial("INSERT_SELECT", m.group(1), out, new ArrayList<>(), prep);
        }
        if ((m = UPDATE.matcher(s)).find()) {
            List<ColumnValue> set = new ArrayList<>();
            for (String a : split(m.group(2))) {
                int eq = a.indexOf('=');
                if (eq > 0) {
                    set.add(value(a.substring(0, eq), a.substring(eq + 1), prep));
                }
            }
            return partial("UPDATE", m.group(1), set, where(m.group(3), prep), prep);
        }
        if ((m = DELETE.matcher(s)).find()) {
            return partial("DELETE", m.group(1), new ArrayList<>(), where(m.group(2), prep), prep);
        }
        return DmlStructure.failed(null, "FALLBACK", "보조 토크나이저 해석 불가");
    }

    /**
     * One part per table. The branches of the columns cannot be told apart, so every table gets all column names,
     * without values.
     */
    private static DmlStructure choice(Matcher m, SqlPrep prep) {
        String type = m.group(1).split("\\s+")[0].toUpperCase(Locale.ROOT);
        String rest = m.group(3).strip();
        List<ColumnValue> cols = new ArrayList<>();
        if ("INSERT".equals(type) && rest.startsWith("(") && rest.indexOf(')') > 0) {
            for (String c : rest.substring(1, rest.indexOf(')')).split("[\\s,]+")) {
                if (!c.isBlank()) {
                    cols.add(new ColumnValue(col(c), Kind.EXPR, null, null, null));
                }
            }
        } else if ("UPDATE".equals(type)) {
            String set = rest.split("(?i)\\bWHERE\\b", 2)[0];
            Matcher c = Pattern.compile("([\\w.\"]+)\\s*=").matcher(set);
            while (c.find()) {
                cols.add(new ColumnValue(col(c.group(1)), Kind.EXPR, null, null, null));
            }
        }
        List<DmlStructure> parts = new ArrayList<>();
        for (String t : m.group(2).strip().split("\\s+")) {
            parts.add(partial(type, t, cols, new ArrayList<>(), prep));
        }
        return DmlStructure.compound("FALLBACK", "실행 조건에 따라 대상 테이블이 달라지는 동적 SQL(" + type + " " + parts.size() + "개 테이블)", parts);
    }

    private static List<ColumnValue> where(String w, SqlPrep prep) {
        List<ColumnValue> out = new ArrayList<>();
        if (w == null || w.toUpperCase(Locale.ROOT).matches("(?s).*\\bOR\\b.*")) {
            return out;
        }
        Matcher m = EQ.matcher(w);
        while (m.find()) {
            out.add(value(m.group(1), m.group(2), prep));
        }
        return out;
    }

    private static ColumnValue value(String column, String raw, SqlPrep prep) {
        String c = col(column);
        String v = raw.strip();
        if (v.matches(":\\w+")) {
            String n = v.substring(1);
            return new ColumnValue(c, Kind.BIND, prep.binds().getOrDefault(n, n), null, null);
        }
        if (v.matches("'[^']*'")) {
            return new ColumnValue(c, Kind.LITERAL, null, v.substring(1, v.length() - 1), null);
        }
        if (v.matches("-?\\d+(\\.\\d+)?")) {
            return new ColumnValue(c, Kind.LITERAL, null, v, null);
        }
        String u = v.toUpperCase(Locale.ROOT);
        if (u.matches("SYSDATE|SYSTIMESTAMP|CURRENT_TIMESTAMP|CURRENT_DATE|NOW\\(\\)") || u.endsWith(".NEXTVAL")) {
            return new ColumnValue(c, Kind.GENERATED, null, null, v);
        }
        if (v.contains(SqlPrep.DOLLAR)) {
            return new ColumnValue(c, Kind.UNSAFE, null, null, v);
        }
        Matcher b = Pattern.compile(":(\\w+)").matcher(v);
        String path = null;
        if (b.find()) {
            String first = b.group(1);
            path = b.find() ? null : prep.binds().getOrDefault(first, first);
        }
        return new ColumnValue(c, Kind.EXPR, path, null, v);
    }

    private static String col(String c) {
        String s = c.strip().replace("\"", "");
        return (s.contains(".") ? s.substring(s.lastIndexOf('.') + 1) : s).toUpperCase(Locale.ROOT);
    }

    /** Top-level comma split (ignores commas inside parentheses and quotes). */
    static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        boolean q = false;
        StringBuilder cur = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch == '\'') {
                q = !q;
            } else if (!q && ch == '(') {
                depth++;
            } else if (!q && ch == ')') {
                depth--;
            } else if (!q && depth == 0 && ch == ',') {
                out.add(cur.toString().strip());
                cur.setLength(0);
                continue;
            }
            cur.append(ch);
        }
        if (!cur.toString().isBlank()) {
            out.add(cur.toString().strip());
        }
        return out;
    }

    private static DmlStructure partial(String type, String table, List<ColumnValue> cols, List<ColumnValue> where, SqlPrep prep) {
        return new DmlStructure(DmlStructure.PARTIAL, type, table.replace("\"", "").toUpperCase(Locale.ROOT), cols, where,
                false, "FALLBACK", "JSqlParser 해석 실패 → 보조 토크나이저", prep.binds());
    }
}
