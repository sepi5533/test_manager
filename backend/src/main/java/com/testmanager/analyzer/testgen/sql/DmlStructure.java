package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Structure of one mapper DML (step4 5.2.2): target table, column ↔ value expression and AND-ed
 * equality predicates. Computed on read, never stored.
 *
 * @param status   OK (JSqlParser), PARTIAL (fallback tokenizer), FAILED
 * @param dmlType  INSERT / INSERT_SELECT / UPDATE / DELETE / MERGE / SELECT / OTHER
 * @param binds    verify-SQL bind name → original #{} property path
 */
public record DmlStructure(String status, String dmlType, String table, List<ColumnValue> columns,
                           List<ColumnValue> where, boolean multiRow, String parser, String message,
                           Map<String, String> binds) {

    public static final String OK = "OK";
    public static final String PARTIAL = "PARTIAL";
    public static final String FAILED = "FAILED";

    /** Value classes of 5.2.2. */
    public enum Kind {
        BIND, UNSAFE, GENERATED, LITERAL, EXPR
    }

    /**
     * @param column  upper-case column name without qualifier
     * @param path    #{} property path when the value is (or contains exactly one) bind
     * @param literal literal text (quotes removed) for LITERAL
     */
    public record ColumnValue(String column, Kind kind, String path, String literal, String text) {
    }

    public static DmlStructure failed(String dmlType, String parser, String message) {
        return new DmlStructure(FAILED, dmlType, null, new ArrayList<>(), new ArrayList<>(), false, parser, message, Map.of());
    }

    public boolean usable() {
        return !FAILED.equals(status) && table != null;
    }
}
