package com.testmanager.analyzer.testgen.sql;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MyBatis → parser input (step4 5.2.2): {@code #{prop,jdbcType=…}} becomes the named bind
 * {@code :prop} (the original path kept in {@link #binds}), {@code ${expr}} becomes the identifier
 * {@code DOLLAR_expr} (UNSAFE), a trailing ';' is dropped.
 */
public record SqlPrep(String sql, Map<String, String> binds) {

    static final String DOLLAR = "DOLLAR_";
    private static final Pattern HASH = Pattern.compile("#\\{\\s*([A-Za-z0-9_.\\[\\]]+)[^}]*}");
    private static final Pattern DOLLAR_REF = Pattern.compile("\\$\\{\\s*([A-Za-z0-9_.]+)[^}]*}");
    private static final Pattern INDEX = Pattern.compile("\\[\\d*]");

    public static SqlPrep of(String mybatisSql) {
        Map<String, String> binds = new LinkedHashMap<>();
        Map<String, String> byPath = new LinkedHashMap<>();
        Matcher m = HASH.matcher(mybatisSql == null ? "" : mybatisSql);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String path = INDEX.matcher(m.group(1)).replaceAll("");
            String name = byPath.get(path);
            if (name == null) {
                name = uniqueName(bindName(path), binds);
                binds.put(name, path);
                byPath.put(path, name);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(":" + name));
        }
        m.appendTail(sb);
        String s = DOLLAR_REF.matcher(sb).replaceAll(r -> DOLLAR + r.group(1).replace('.', '_'));
        s = s.strip();
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).strip();
        }
        return new SqlPrep(s, binds);
    }

    /** Last path segment, a valid identifier ("restdeVO.restdeDe" → "restdeDe"). */
    public static String bindName(String path) {
        String last = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
        last = last.replaceAll("[^A-Za-z0-9_]", "_");
        if (last.isEmpty() || !Character.isLetter(last.charAt(0))) {
            last = "p_" + last;
        }
        return last;
    }

    public static String uniqueName(String base, Map<String, ?> taken) {
        String name = base;
        int i = 2;
        while (taken.containsKey(name) || isReserved(name)) {
            name = base + "_" + i++;
        }
        return name;
    }

    private static boolean isReserved(String n) {
        return switch (n.toUpperCase(Locale.ROOT)) {
            case "SELECT", "FROM", "WHERE", "TABLE", "DATE", "LEVEL", "SIZE", "USER", "UID", "ROWNUM", "ROWID", "ORDER",
                 "GROUP", "INDEX", "COMMENT", "MODE", "NUMBER", "FILE", "ACCESS" -> true;
            default -> false;
        };
    }
}
