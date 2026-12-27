package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.sql.DmlStructure.ColumnValue;

/**
 * PL/SQL block of a mapper ({@code BEGIN … END;}, {@code DECLARE … BEGIN … END;}): the DML statements in it,
 * also inside IF / LOOP. SQL in a string (EXECUTE IMMEDIATE) and called procedures are not read.
 */
final class SqlBlock {

    private static final Pattern BLOCK = Pattern.compile("^(BEGIN|DECLARE)\\b(?!\\s*;)", Pattern.CASE_INSENSITIVE);
    /** A DML verb where a statement can start. "WHEN MATCHED THEN UPDATE" is inside a MERGE, which matches earlier. */
    private static final Pattern START = Pattern.compile(
            "(?:^|\\b(?:BEGIN|THEN|ELSE|LOOP)\\s+)(INSERT|UPDATE|DELETE|MERGE)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TARGET = Pattern.compile(
            "^(INSERT|UPDATE|DELETE|MERGE)\\s+(?:ALL\\s+)?(?:INTO\\s+|FROM\\s+)?([\\w.$#\"]+)", Pattern.CASE_INSENSITIVE);

    private SqlBlock() {
    }

    static boolean is(String sql) {
        return sql != null && BLOCK.matcher(withoutComments(sql).strip()).find();
    }

    static DmlStructure parse(String sql, DmlStructureParser single) {
        String text = withoutComments(sql).strip();
        List<DmlStructure> parts = new ArrayList<>();
        boolean plain = true;
        for (String piece : split(text)) {
            Matcher m = START.matcher(masked(piece));
            if (!m.find()) {
                plain &= piece.isBlank() || piece.strip().equalsIgnoreCase("END");
                continue;
            }
            plain &= piece.substring(0, m.start(1)).strip().matches("(?i)(BEGIN)?");
            String dml = piece.substring(m.start(1)).strip();
            DmlStructure d = single.parse(dml);
            if (!d.parts().isEmpty()) {
                parts.addAll(d.parts());
            } else {
                parts.add(d.usable() ? d : target(dml, d));
            }
        }
        parts.removeIf(d -> d.table() == null);
        if (parts.isEmpty()) {
            return DmlStructure.failed(null, "BLOCK", "SQL 블록에서 데이터 변경 문장을 찾지 못함");
        }
        if (plain && parts.size() == 1) {
            return parts.get(0);
        }
        Map<String, Integer> count = new LinkedHashMap<>();
        parts.forEach(d -> count.merge(d.dmlType().startsWith("INSERT") ? "INSERT" : d.dmlType(), 1, Integer::sum));
        List<String> kinds = new ArrayList<>();
        count.forEach((k, n) -> kinds.add(k + " " + n + "건"));
        return DmlStructure.compound("BLOCK", "여러 SQL을 묶은 블록(" + String.join(", ", kinds) + ")", parts);
    }

    /** A statement neither parser could read: at least what it does and to which table. */
    private static DmlStructure target(String dml, DmlStructure failed) {
        Matcher m = TARGET.matcher(dml);
        if (!m.find()) {
            return failed;
        }
        return new DmlStructure(DmlStructure.PARTIAL, m.group(1).toUpperCase(Locale.ROOT),
                m.group(2).replace("\"", "").toUpperCase(Locale.ROOT), new ArrayList<ColumnValue>(), new ArrayList<ColumnValue>(),
                false, "BLOCK", failed.message(), Map.of());
    }

    /** Text between the semicolons that are not in a string. */
    private static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        boolean quoted = false;
        int from = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'') {
                quoted = !quoted;
            } else if (c == ';' && !quoted) {
                out.add(s.substring(from, i).strip());
                from = i + 1;
            }
        }
        out.add(s.substring(from).strip());
        return out;
    }

    /** Same length, with strings and everything in parentheses replaced, so that only statement starts are found. */
    private static String masked(String s) {
        StringBuilder sb = new StringBuilder(s);
        boolean quoted = false;
        int depth = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'') {
                quoted = !quoted;
                sb.setCharAt(i, '_');
            } else if (quoted) {
                sb.setCharAt(i, '_');
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (depth > 0) {
                sb.setCharAt(i, '_');
            }
        }
        return sb.toString();
    }

    /** Comments become a blank; comment marks in a string stay. */
    private static String withoutComments(String s) {
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'') {
                quoted = !quoted;
            } else if (!quoted && (s.startsWith("/*", i) || s.startsWith("--", i))) {
                boolean line = c == '-';
                int end = s.indexOf(line ? "\n" : "*/", i + 2);
                if (end < 0) {
                    break;
                }
                sb.append(line ? "\n" : " ");
                i = line ? end : end + 1;
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
