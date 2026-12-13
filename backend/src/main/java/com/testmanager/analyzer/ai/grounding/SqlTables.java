package com.testmanager.analyzer.ai.grounding;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Table names of one SQL statement for the grounding (design 6.2 sqls[].tables). TB_SQL_TABLE_USAGE
 * (integrated design, phase 2) is not built yet, so names come from the FROM / JOIN / INTO / UPDATE /
 * MERGE INTO / USING clauses of the normalized SQL, including comma-separated FROM lists.
 */
public final class SqlTables {

    private static final String IDENT = "[A-Za-z_][\\w$#]*(?:\\.[A-Za-z_][\\w$#]*)?";
    private static final Pattern CLAUSE = Pattern.compile(
            "(?i)\\b(FROM|JOIN|INTO|UPDATE|USING)\\s+(" + IDENT + ")((?:\\s+(?!WHERE|ON|SET|JOIN|LEFT|RIGHT|INNER|OUTER|FULL|CROSS|GROUP|ORDER|UNION|VALUES|SELECT)[A-Za-z_]\\w*)?(?:\\s*,\\s*" + IDENT + "(?:\\s+(?!WHERE|ON|SET|GROUP|ORDER)[A-Za-z_]\\w*)?)*)");
    private static final Pattern LIST_ITEM = Pattern.compile(",\\s*(" + IDENT + ")");
    private static final Set<String> NOT_TABLES = Set.of("DUAL", "SELECT", "TABLE", "LATERAL", "THE", "UNNEST", "SET", "WHERE", "VALUES");

    private SqlTables() {
    }

    public static Set<String> extract(String sql) {
        Set<String> out = new LinkedHashSet<>();
        if (sql == null || sql.isBlank()) {
            return out;
        }
        Matcher m = CLAUSE.matcher(sql);
        while (m.find()) {
            add(out, m.group(2));
            if ("FROM".equalsIgnoreCase(m.group(1)) && m.group(3) != null) {
                Matcher li = LIST_ITEM.matcher(m.group(3));
                while (li.find()) {
                    add(out, li.group(1));
                }
            }
        }
        return out;
    }

    private static void add(Set<String> out, String name) {
        String n = name.toUpperCase(Locale.ROOT);
        if (!NOT_TABLES.contains(n)) {
            out.add(n);
        }
    }
}
