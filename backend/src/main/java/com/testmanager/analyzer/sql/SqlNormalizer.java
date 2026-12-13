package com.testmanager.analyzer.sql;

/**
 * Phase-1 text normalization: comments removed (optimizer hints kept), MyBatis #{..} → ?,
 * whitespace collapsed, upper case outside string literals. Parser-based re-printing (JSqlParser)
 * is added in phase 2 (design 5.3).
 */
public final class SqlNormalizer {

    private SqlNormalizer() {
    }

    public static String normalize(String sql) {
        if (sql == null) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        int i = 0;
        int n = sql.length();
        boolean space = false;
        while (i < n) {
            char c = sql.charAt(i);
            if (c == '\'') { // literal: copy as is
                if (space && out.length() > 0) {
                    out.append(' ');
                }
                int j = i + 1;
                while (j < n) {
                    if (sql.charAt(j) == '\'' && (j + 1 >= n || sql.charAt(j + 1) != '\'')) {
                        break;
                    }
                    j += sql.charAt(j) == '\'' ? 2 : 1;
                }
                out.append(sql, i, Math.min(j + 1, n));
                i = j + 1;
                space = false;
            } else if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                while (i < n && sql.charAt(i) != '\n') {
                    i++;
                }
                space = true;
            } else if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                if (i + 2 < n && sql.charAt(i + 2) == '+') {
                    if (out.length() > 0) {
                        out.append(' ');
                    }
                    out.append(sql, i, end); // hint
                }
                i = end;
                space = true;
            } else if (c == '#' && i + 1 < n && sql.charAt(i + 1) == '{') {
                int end = sql.indexOf('}', i);
                end = end < 0 ? n : end + 1;
                if (space && out.length() > 0) {
                    out.append(' ');
                }
                out.append('?');
                i = end;
                space = false;
            } else if (Character.isWhitespace(c)) {
                space = true;
                i++;
            } else {
                if (space && out.length() > 0) {
                    out.append(' ');
                }
                out.append(Character.toUpperCase(c));
                space = false;
                i++;
            }
        }
        return out.toString().strip();
    }
}
