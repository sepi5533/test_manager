package com.testmanager.analyzer.testgen.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.QueryPlanner;
import com.testmanager.analyzer.testgen.sql.DmlStructure;

/**
 * Input constraints the flow's own SQL gives (step4 8.1 supplement), for systems without validation annotations:
 * <ul>
 * <li><b>SQL_KEY</b>: a parameter bound in the WHERE clause of a DELETE / UPDATE is required (without it nothing is
 * changed);</li>
 * <li><b>NOT_NULL</b>: a parameter bound to a NOT NULL column of an INSERT / UPDATE is required (column meta);</li>
 * <li><b>LENGTH</b>: a string parameter bound to a character column gets the column length as maxLength.</li>
 * </ul>
 * Audit columns (registrant, dates: filled by the server) are skipped. The schema's nodes and JSON schema are updated
 * in place; the reasons per parameter path go to the TC generation report.
 */
public final class SqlConstraints {

    /** What was applied: path → reasons, and counts for the report. */
    public record Result(Map<String, List<String>> reasons, int requiredByKey, int requiredByNotNull, int lengths,
                         int dmlStatements, int mappedBinds, Set<String> tablesWithMeta, Set<String> tablesWithoutMeta, int labels) {
    }

    private SqlConstraints() {
    }

    public static Result apply(TestGenFacts f, ParamSchema schema, QueryPlanner.Plan plan, List<Pattern> auditColumns) {
        Map<String, List<String>> reasons = new LinkedHashMap<>();
        Set<String> withMeta = new LinkedHashSet<>();
        Set<String> withoutMeta = new LinkedHashSet<>();
        int byKey = 0;
        int byNotNull = 0;
        int lengths = 0;
        int dml = 0;
        int mapped = 0;
        int labels = 0;
        for (QueryPlanner.Point p : plan.points()) {
            DmlStructure d = p.structure;
            if (d == null || d.table() == null || DmlStructure.FAILED.equals(d.status())) {
                continue;
            }
            dml++;
            String table = d.table().toUpperCase(Locale.ROOT).replace("\"", "");
            table = table.substring(table.lastIndexOf('.') + 1);
            Map<String, TestGenFacts.ColumnMeta> meta = new LinkedHashMap<>();
            for (TestGenFacts.ColumnMeta c : f.getColumnMeta().getOrDefault(table, List.of())) {
                meta.put(c.column().toUpperCase(Locale.ROOT), c);
            }
            (meta.isEmpty() ? withoutMeta : withMeta).add(table);
            String type = d.dmlType() == null ? "" : d.dmlType().toUpperCase(Locale.ROOT);
            // WHERE keys of DELETE / UPDATE
            if ("DELETE".equals(type) || "UPDATE".equals(type)) {
                for (DmlStructure.ColumnValue w : d.where() == null ? List.<DmlStructure.ColumnValue>of() : d.where()) {
                    String path = bound(schema, w, auditColumns);
                    if (path == null) {
                        continue;
                    }
                    mapped++;
                    if (require(schema, path)) {
                        byKey++;
                    }
                    reason(reasons, path, "SQL_KEY " + table + "." + w.column() + " (" + type + " 조건)");
                    lengths += length(schema, path, meta.get(w.column().toUpperCase(Locale.ROOT)), table, reasons);
                    labels += label(schema, path, meta.get(w.column().toUpperCase(Locale.ROOT)), table, reasons);
                }
            }
            // values of INSERT / UPDATE
            if (type.startsWith("INSERT") || "UPDATE".equals(type) || "MERGE".equals(type)) {
                for (DmlStructure.ColumnValue c : d.columns() == null ? List.<DmlStructure.ColumnValue>of() : d.columns()) {
                    String path = bound(schema, c, auditColumns);
                    if (path == null) {
                        continue;
                    }
                    mapped++;
                    TestGenFacts.ColumnMeta m = meta.get(c.column().toUpperCase(Locale.ROOT));
                    if (m != null && !m.nullable()) {
                        if (require(schema, path)) {
                            byNotNull++;
                        }
                        reason(reasons, path, "NOT_NULL " + table + "." + c.column());
                    }
                    lengths += length(schema, path, m, table, reasons);
                    labels += label(schema, path, m, table, reasons);
                }
            }
        }
        rebuildJson(schema);
        return new Result(reasons, byKey, byNotNull, lengths, dml, mapped, withMeta, withoutMeta, labels);
    }

    /** Schema path of a bound column value, or null (not a bind, unresolved, or an audit column). */
    private static String bound(ParamSchema schema, DmlStructure.ColumnValue v, List<Pattern> audit) {
        if (v == null || v.kind() != DmlStructure.Kind.BIND || v.path() == null || v.column() == null) {
            return null;
        }
        for (Pattern a : audit == null ? List.<Pattern>of() : audit) {
            if (a.matcher(v.column().toUpperCase(Locale.ROOT)).matches()) {
                return null;
            }
        }
        return schema.resolve(v.path());
    }

    private static void reason(Map<String, List<String>> reasons, String path, String r) {
        List<String> l = reasons.computeIfAbsent(path, k -> new ArrayList<>());
        if (!l.contains(r)) {
            l.add(r);
        }
    }

    /** Marks the node required; true when it was not required before. */
    private static boolean require(ParamSchema schema, String path) {
        int i = index(schema, path);
        if (i < 0) {
            return false;
        }
        ParamSchema.Node n = schema.nodes().get(i);
        if (n.required()) {
            return false;
        }
        schema.nodes().set(i, new ParamSchema.Node(n.id(), n.path(), n.type(), n.in(), true, n.maxLength(), n.minLength(), n.minimum(),
                n.maximum(), n.pattern(), n.format(), n.label(), n.source(), n.inputType()));
        return true;
    }

    /** Column length as maxLength of a string node (the smaller one wins); 1 when applied. */
    private static int length(ParamSchema schema, String path, TestGenFacts.ColumnMeta m, String table, Map<String, List<String>> reasons) {
        if (m == null || m.dataLength() == null || m.dataLength() <= 0 || m.dataType() == null
                || !m.dataType().toUpperCase(Locale.ROOT).contains("CHAR")) {
            return 0;
        }
        int i = index(schema, path);
        if (i < 0) {
            return 0;
        }
        ParamSchema.Node n = schema.nodes().get(i);
        if (!"string".equals(n.type()) || n.maxLength() != null && n.maxLength() <= m.dataLength()) {
            return 0;
        }
        schema.nodes().set(i, new ParamSchema.Node(n.id(), n.path(), n.type(), n.in(), n.required(), m.dataLength(), n.minLength(),
                n.minimum(), n.maximum(), n.pattern(), n.format(), n.label(), n.source(), n.inputType()));
        reason(reasons, path, "LENGTH " + table + "." + m.column() + " " + m.dataType() + "(" + m.dataLength() + ")");
        return 1;
    }

    /**
     * Column comment as the label of a node without one ("신고자명" for #{aplcntNm} → APLCNT_NM): the screen input of
     * the parameter is named after it. 1 when applied.
     */
    private static int label(ParamSchema schema, String path, TestGenFacts.ColumnMeta m, String table, Map<String, List<String>> reasons) {
        if (m == null || m.comments() == null || m.comments().isBlank()) {
            return 0;
        }
        int i = index(schema, path);
        if (i < 0 || schema.nodes().get(i).label() != null && !schema.nodes().get(i).label().isBlank()) {
            return 0;
        }
        ParamSchema.Node n = schema.nodes().get(i);
        String text = m.comments().strip();
        text = text.length() > 60 ? text.substring(0, 60) : text;
        schema.nodes().set(i, new ParamSchema.Node(n.id(), n.path(), n.type(), n.in(), n.required(), n.maxLength(), n.minLength(),
                n.minimum(), n.maximum(), n.pattern(), n.format(), text, n.source(), n.inputType()));
        reason(reasons, path, "LABEL " + table + "." + m.column() + " 주석 '" + text + "'");
        return 1;
    }

    private static int index(ParamSchema schema, String path) {
        for (int i = 0; i < schema.nodes().size(); i++) {
            if (schema.nodes().get(i).path().equals(path)) {
                return i;
            }
        }
        return -1;
    }

    /** Keeps the JSON schema (required list, maxLength) in step with the nodes. */
    @SuppressWarnings("unchecked")
    private static void rebuildJson(ParamSchema schema) {
        Map<String, Object> json = schema.jsonSchema();
        if (json == null || !(json.get("properties") instanceof Map<?, ?> props)) {
            return;
        }
        List<String> required = new ArrayList<>();
        for (ParamSchema.Node n : schema.nodes()) {
            Object p = props.get(n.path());
            if (p instanceof Map<?, ?> pm && n.maxLength() != null) {
                ((Map<String, Object>) pm).put("maxLength", n.maxLength());
            }
            if (p instanceof Map<?, ?> pm && n.label() != null && pm.get("title") == null) {
                ((Map<String, Object>) pm).put("title", n.label());
            }
            if (n.required()) {
                required.add(n.path());
            }
        }
        if (!required.isEmpty()) {
            json.put("required", required);
        }
    }
}
