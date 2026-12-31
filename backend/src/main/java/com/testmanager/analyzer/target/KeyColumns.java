package com.testmanager.analyzer.target;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Table and columns request values are compared with ({@code A.BATCH_ID = #{id}}), read from the SELECT text of the source. */
final class KeyColumns {

    /** columns: request value → column, all of one table */
    record Hit(String table, Map<String, String> columns) {

        /** Reads one existing row's values. */
        Map<String, Object> pick() {
            List<String> cols = columns.values().stream().distinct().toList();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("mode", "PICK_EXISTING");
            m.put("table", table);
            m.put("sql", "SELECT " + String.join(", ", cols) + " FROM " + table + " WHERE "
                    + String.join(" AND ", cols.stream().map(c -> c + " IS NOT NULL").toList()) + " ORDER BY 1 FETCH FIRST 1 ROWS ONLY");
            m.put("map", new LinkedHashMap<>(columns));
            return m;
        }

        String text() {
            return table + "의 " + String.join(", ", columns.entrySet().stream().map(e -> e.getValue() + " → " + e.getKey()).toList());
        }
    }

    private static final Pattern EQ = Pattern.compile("(?:\\b(\\w+)\\.)?\\b([A-Za-z]\\w*)\\s*=\\s*(?:(?:UPPER|LOWER|TRIM)\\s*\\(\\s*)?#\\{\\s*(?:\\w+\\.)*(\\w+)\\s*[,}]");
    private static final Pattern TABLE = Pattern.compile("(?i)\\b(?:FROM|JOIN)\\s+(?:\\w+\\.)?([A-Za-z]\\w*)(?:\\s+(?:AS\\s+)?([A-Za-z]\\w*))?");
    private static final Set<String> WORDS = Set.of("WHERE", "ON", "LEFT", "RIGHT", "INNER", "OUTER", "FULL", "CROSS", "JOIN", "ORDER", "GROUP", "UNION",
            "START", "CONNECT", "HAVING", "FETCH", "OFFSET", "USING");

    private KeyColumns() {
    }

    /** All of {@code names} compared with columns of one table in this SELECT; null when they are not. */
    static Hit find(String sql, List<String> names) {
        if (sql == null || names.isEmpty()) {
            return null;
        }
        Map<String, String> alias = new HashMap<>();
        Set<String> tables = new java.util.LinkedHashSet<>();
        Matcher t = TABLE.matcher(sql);
        while (t.find()) {
            String table = t.group(1).toUpperCase(Locale.ROOT);
            tables.add(table);
            alias.put(table, table);
            if (t.group(2) != null && !WORDS.contains(t.group(2).toUpperCase(Locale.ROOT))) {
                alias.putIfAbsent(t.group(2).toUpperCase(Locale.ROOT), table);
            }
        }
        for (String table : tables) {
            Map<String, String> cols = new LinkedHashMap<>();
            for (String n : names) {
                String exact = null;
                String ends = null;
                Matcher e = EQ.matcher(sql);
                while (e.find()) {
                    String owner = e.group(1) == null ? tables.size() == 1 ? table : null : alias.get(e.group(1).toUpperCase(Locale.ROOT));
                    if (!table.equals(owner)) {
                        continue;
                    }
                    String bind = e.group(3).toLowerCase(Locale.ROOT);
                    if (exact == null && bind.equals(n.toLowerCase(Locale.ROOT))) {
                        exact = e.group(2).toUpperCase(Locale.ROOT);
                    } else if (ends == null && names.size() == 1 && n.length() > 1 && !bind.endsWith("userid")
                            && bind.endsWith(n.toLowerCase(Locale.ROOT))) {
                        ends = e.group(2).toUpperCase(Locale.ROOT); // id → #{groupId}; #{userId} is mostly the logged-in user
                    }
                }
                String c = exact != null ? exact : ends;
                if (c != null && !cols.containsValue(c)) {
                    cols.put(n, c);
                }
            }
            if (cols.size() == names.size()) {
                return new Hit(table, cols);
            }
        }
        return null;
    }
}
