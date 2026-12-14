package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.sql.DmlStructure;

/**
 * Target data of an UPDATE / DELETE scenario (guide: precondition "the target data exists"). The executor runs the
 * SELECT before the steps and puts the found key values into the TC input, so the test changes a real row instead
 * of a made-up key. Built from the core DML: WHERE equality binds give the key columns and their input paths; WHERE
 * literals are kept; a column the DML sets to a literal (DEL_AT = 'Y') excludes rows already processed — or, for the
 * "already processed" case, selects exactly those.
 */
public final class DataPrepBuilder {

    static final Pattern FLAG = Pattern.compile("(?i).*(DEL|DELETE|USE|STAT|STATUS|STTUS|_YN|_AT|_FLAG|_CD)$");

    /**
     * @param keys      input path → key column
     * @param flagColumn column the DML sets to {@code flagValue} (soft delete / status), or null
     */
    public record Prep(String table, String dmlType, Map<String, String> keys, List<String> literals, String flagColumn,
                       String flagValue, String stepPathHash, int stepSeq) {

        public boolean softDelete() {
            return flagColumn != null && flagColumn.toUpperCase(Locale.ROOT).contains("DEL");
        }

        public Map<String, Object> spec(boolean processed) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("mode", processed ? "PICK_PROCESSED" : "PICK_EXISTING");
            m.put("table", table);
            m.put("sql", sql(processed));
            m.put("map", new LinkedHashMap<>(keys));
            m.put("note", processed ? "이미 처리된(" + flagColumn + " = '" + flagValue + "') 행을 골라 키 값을 입력에 넣음"
                    : "처리 대상이 될 기존 행을 골라 키 값(" + String.join(", ", keys.values()) + ")을 입력에 넣음");
            return m;
        }

        String sql(boolean processed) {
            List<String> cond = new ArrayList<>(literals);
            if (flagColumn != null) {
                String v = flagValue.replace("'", "''");
                cond.add(processed ? flagColumn + " = '" + v + "'" : "(" + flagColumn + " IS NULL OR " + flagColumn + " <> '" + v + "')");
            }
            for (String c : keys.values()) {
                cond.add(c + " IS NOT NULL");
            }
            return "SELECT " + String.join(", ", new java.util.LinkedHashSet<>(keys.values())) + "\n  FROM " + table
                    + (cond.isEmpty() ? "" : "\n WHERE " + String.join("\n   AND ", cond)) + "\n FETCH FIRST 1 ROWS ONLY";
        }
    }

    private DataPrepBuilder() {
    }

    /** The first CORE UPDATE / DELETE verify point with bound key columns, or null. */
    public static Prep build(QueryPlanner.Plan plan, VerifyScope.Result scope, ParamSchema schema) {
        for (QueryPlanner.Point p : plan.points()) {
            DmlStructure d = p.structure;
            if (d == null || !d.usable() || !("UPDATE".equals(d.dmlType()) || "DELETE".equals(d.dmlType()))
                    || "SIDE".equals(scope.role(d.table()))) {
                continue;
            }
            Map<String, String> keys = new LinkedHashMap<>();
            List<String> lits = new ArrayList<>();
            for (DmlStructure.ColumnValue w : d.where()) {
                if (w.kind() == DmlStructure.Kind.BIND && w.path() != null) {
                    String path = schema.resolve(w.path());
                    if (path == null) {
                        path = byColumnName(schema, w.column()); // #{vo.key} not in the schema: APLCNT_USER_ID -> aplcntUserId
                    }
                    if (path != null && !path.contains("[")) {
                        keys.putIfAbsent(path, w.column());
                    }
                } else if (w.kind() == DmlStructure.Kind.LITERAL && w.literal() != null && safe(w.literal())) {
                    lits.add(w.column() + " = '" + w.literal() + "'");
                }
            }
            if (keys.isEmpty()) {
                continue;
            }
            String flagCol = null;
            String flagVal = null;
            if ("UPDATE".equals(d.dmlType())) {
                for (DmlStructure.ColumnValue c : d.columns()) {
                    if (c.kind() == DmlStructure.Kind.LITERAL && c.literal() != null && safe(c.literal()) && c.literal().length() <= 20
                            && FLAG.matcher(c.column()).matches()) {
                        flagCol = c.column();
                        flagVal = c.literal();
                        break;
                    }
                }
            }
            return new Prep(VerifyScope.norm(d.table()), d.dmlType(), keys, lits, flagCol, flagVal, p.step.stepPathHash(),
                    p.step.stepSeq());
        }
        return null;
    }

    /**
     * Why no data preparation was built although the scenario changes a core table (UPDATE / DELETE), or null when
     * none is needed or one was built. Shown as validation warning W8: the TC would run on example key values.
     */
    public static String missingReason(QueryPlanner.Plan plan, VerifyScope.Result scope, ParamSchema schema) {
        if (build(plan, scope, schema) != null) {
            return null;
        }
        for (QueryPlanner.Point p : plan.points()) {
            DmlStructure d = p.structure;
            if (d == null || !d.usable() || "SIDE".equals(scope.role(d.table()))
                    || !("UPDATE".equals(d.dmlType()) || "DELETE".equals(d.dmlType()))) {
                continue;
            }
            List<String> cols = new ArrayList<>();
            for (DmlStructure.ColumnValue w : d.where()) {
                if (w.kind() == DmlStructure.Kind.BIND) {
                    cols.add(w.column() + (w.path() == null ? "" : "=#{" + w.path() + "}"));
                }
            }
            return VerifyScope.norm(d.table()) + " " + d.dmlType() + " 대상 행을 자동 선택하지 못함 ("
                    + (cols.isEmpty() ? "WHERE 키 바인딩 없음" : "키 " + String.join(", ", cols) + "가 입력값과 연결되지 않음")
                    + ") — TC의 [테스트 데이터 준비]에 대상 행 SELECT를 지정하지 않으면 예시 키 값으로 실행됨";
        }
        return null;
    }

    /** Schema input whose last name is the camel case of the column (APLCNT_USER_ID -> aplcntUserId), when unique. */
    static String byColumnName(ParamSchema schema, String column) {
        if (column == null || schema == null) {
            return null;
        }
        String camel = camel(column);
        String hit = null;
        for (ParamSchema.Node n : schema.nodes()) {
            if (n.lastName().equalsIgnoreCase(camel) && !n.path().contains("[")) {
                if (hit != null) {
                    return null;
                }
                hit = n.path();
            }
        }
        return hit;
    }

    static String camel(String column) {
        String c = column.contains(".") ? column.substring(column.lastIndexOf('.') + 1) : column;
        StringBuilder sb = new StringBuilder();
        boolean up = false;
        for (char ch : c.toLowerCase(Locale.ROOT).toCharArray()) {
            if (ch == '_') {
                up = sb.length() > 0;
            } else {
                sb.append(up ? Character.toUpperCase(ch) : ch);
                up = false;
            }
        }
        return sb.toString();
    }

    private static boolean safe(String literal) {
        return literal.matches("[\\p{L}\\p{N} _.\\-]{0,50}");
    }
}
