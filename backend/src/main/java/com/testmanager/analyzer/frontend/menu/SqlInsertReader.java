package com.testmanager.analyzer.frontend.menu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads the rows of INSERT statements in SQL scripts (system_info_manager 5.2 FILE_SQL, e.g. cpms
 * DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql). Only {@code INSERT INTO [schema.]table (col, ...) VALUES (v, ...)}
 * (also several value tuples) is read; INSERT ... SELECT, statements without a column list and everything else are
 * skipped. String literals ('' escapes) become text, NULL and '' become null, numbers and other expressions (SYSDATE,
 * function calls) are kept as written. Comments (-- and slash-star) are ignored.
 */
public final class SqlInsertReader {

    /** Rows of one table, in script order; each row has upper-case column names. */
    public record Table(String name, List<Map<String, String>> rows) {
    }

    private SqlInsertReader() {
    }

    /** Adds the INSERT rows of one script to tables (table name upper case, schema removed). Returns the rows read. */
    public static int read(String sql, String ref, Map<String, Table> tables) {
        int count = 0;
        for (String stmt : statements(sql)) {
            String s = stmt.strip();
            if (!s.regionMatches(true, 0, "INSERT", 0, 6)) {
                continue;
            }
            Parser p = new Parser(s);
            p.word(); // INSERT
            if (!"INTO".equalsIgnoreCase(p.word())) {
                continue;
            }
            String table = p.identifier();
            if (table == null) {
                continue;
            }
            if (table.contains(".")) {
                table = table.substring(table.lastIndexOf('.') + 1);
            }
            table = unquote(table).toUpperCase(Locale.ROOT);
            p.skipSpace();
            if (!p.consume('(')) {
                continue; // no column list
            }
            List<String> cols = new ArrayList<>();
            while (true) {
                String c = p.identifier();
                if (c == null) {
                    break;
                }
                cols.add(unquote(c).toUpperCase(Locale.ROOT));
                p.skipSpace();
                if (p.consume(',')) {
                    continue;
                }
                break;
            }
            p.skipSpace();
            if (!p.consume(')') || !"VALUES".equalsIgnoreCase(p.word())) {
                continue; // INSERT ... SELECT or something unreadable
            }
            Table t = tables.computeIfAbsent(table, k -> new Table(k, new ArrayList<>()));
            while (true) {
                p.skipSpace();
                if (!p.consume('(')) {
                    break;
                }
                List<String> vals = p.values();
                if (vals == null || vals.size() != cols.size()) {
                    break;
                }
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < cols.size(); i++) {
                    row.put(cols.get(i), vals.get(i));
                }
                row.put("__REF", ref);
                t.rows().add(row);
                count++;
                p.skipSpace();
                if (!p.consume(',')) {
                    break;
                }
            }
        }
        return count;
    }

    /** Splits a script into statements at ';' outside string literals and comments; comments are removed. */
    static List<String> statements(String sql) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int n = sql.length();
        for (int i = 0; i < n; i++) {
            char c = sql.charAt(i);
            if (c == '\'') {
                int j = i + 1;
                while (j < n) {
                    if (sql.charAt(j) == '\'') {
                        if (j + 1 < n && sql.charAt(j + 1) == '\'') {
                            j += 2;
                            continue;
                        }
                        break;
                    }
                    j++;
                }
                cur.append(sql, i, Math.min(n, j + 1));
                i = j;
            } else if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                while (i < n && sql.charAt(i) != '\n') {
                    i++;
                }
                cur.append('\n');
            } else if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 1;
                cur.append(' ');
            } else if (c == ';') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (!cur.toString().isBlank()) {
            out.add(cur.toString());
        }
        return out;
    }

    private static String unquote(String id) {
        return id.length() >= 2 && (id.startsWith("\"") && id.endsWith("\"") || id.startsWith("`") && id.endsWith("`"))
                ? id.substring(1, id.length() - 1) : id;
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        void skipSpace() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        boolean consume(char c) {
            if (i < s.length() && s.charAt(i) == c) {
                i++;
                return true;
            }
            return false;
        }

        String word() {
            skipSpace();
            int st = i;
            while (i < s.length() && Character.isLetter(s.charAt(i))) {
                i++;
            }
            return s.substring(st, i);
        }

        /** Identifier, possibly qualified (schema.table) and quoted. */
        String identifier() {
            skipSpace();
            int st = i;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == '"' || c == '`') {
                    int end = s.indexOf(c, i + 1);
                    if (end < 0) {
                        return null;
                    }
                    i = end + 1;
                } else if (Character.isLetterOrDigit(c) || c == '_' || c == '$' || c == '#' || c == '.') {
                    i++;
                } else {
                    break;
                }
            }
            return i == st ? null : s.substring(st, i);
        }

        /** Values up to the closing ')' of a tuple (the '(' is consumed). */
        List<String> values() {
            List<String> out = new ArrayList<>();
            while (true) {
                skipSpace();
                if (i >= s.length()) {
                    return null;
                }
                char c = s.charAt(i);
                if (c == '\'') {
                    StringBuilder b = new StringBuilder();
                    i++;
                    while (i < s.length()) {
                        char d = s.charAt(i);
                        if (d == '\'') {
                            if (i + 1 < s.length() && s.charAt(i + 1) == '\'') {
                                b.append('\'');
                                i += 2;
                                continue;
                            }
                            i++;
                            break;
                        }
                        b.append(d);
                        i++;
                    }
                    out.add(b.length() == 0 ? null : b.toString());
                } else {
                    int st = i;
                    int depth = 0;
                    while (i < s.length()) {
                        char d = s.charAt(i);
                        if (d == '\'') { // literal inside an expression, e.g. TO_DATE('2024', 'YYYY')
                            i++;
                            while (i < s.length() && s.charAt(i) != '\'') {
                                i++;
                            }
                        } else if (d == '(') {
                            depth++;
                        } else if (d == ')') {
                            if (depth == 0) {
                                break;
                            }
                            depth--;
                        } else if (d == ',' && depth == 0) {
                            break;
                        }
                        i++;
                    }
                    String v = s.substring(st, Math.min(i, s.length())).strip();
                    out.add(v.isEmpty() || v.equalsIgnoreCase("NULL") ? null : v);
                }
                skipSpace();
                if (consume(',')) {
                    continue;
                }
                if (consume(')')) {
                    return out;
                }
                return null;
            }
        }
    }
}
