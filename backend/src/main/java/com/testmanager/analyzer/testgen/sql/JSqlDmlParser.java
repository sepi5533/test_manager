package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.testgen.sql.DmlStructure.ColumnValue;
import com.testmanager.analyzer.testgen.sql.DmlStructure.Kind;

import net.sf.jsqlparser.expression.DateValue;
import net.sf.jsqlparser.expression.DoubleValue;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitorAdapter;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.JdbcNamedParameter;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.NextValExpression;
import net.sf.jsqlparser.expression.NullValue;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.expression.SignedExpression;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.TimeKeyExpression;
import net.sf.jsqlparser.expression.TimestampValue;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.merge.Merge;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.Values;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.update.UpdateSet;

/** JSqlParser 5.3 implementation of {@link DmlStructureParser} (step4 5.2.2, v0.2 default). */
public class JSqlDmlParser implements DmlStructureParser {

    static final long TIMEOUT_MILLIS = 5000;
    private static final Set<String> NOW_WORDS = Set.of("SYSDATE", "SYSTIMESTAMP", "CURRENT_DATE", "CURRENT_TIMESTAMP",
            "LOCALTIMESTAMP", "NOW", "GETDATE", "CURDATE", "CURTIME", "UTC_TIMESTAMP");

    @Override
    public DmlStructure parse(String mybatisSql) {
        SqlPrep prep = SqlPrep.of(mybatisSql);
        Statement st;
        try {
            st = CCJSqlParserUtil.parse(prep.sql(), p -> p.withTimeOut(TIMEOUT_MILLIS));
        } catch (Exception | Error e) {
            String msg = String.valueOf(e.getMessage()).split("\n")[0];
            return DmlStructure.failed(null, "JSQLPARSER", msg.length() > 300 ? msg.substring(0, 300) : msg);
        }
        Ctx c = new Ctx(prep.binds());
        if (st instanceof Insert ins) {
            return insert(ins, c);
        }
        if (st instanceof Update u) {
            List<ColumnValue> cols = new ArrayList<>();
            for (UpdateSet us : u.getUpdateSets()) {
                setColumns(us, c, cols);
            }
            return ok("UPDATE", u.getTable(), cols, c.where(u.getWhere()), false, c);
        }
        if (st instanceof Delete d) {
            return ok("DELETE", d.getTable(), new ArrayList<>(), c.where(d.getWhere()), false, c);
        }
        if (st instanceof Merge m) {
            List<ColumnValue> cols = new ArrayList<>();
            if (m.getMergeInsert() != null && m.getMergeInsert().getColumns() != null) {
                pair(m.getMergeInsert().getColumns(), m.getMergeInsert().getValues(), c, cols);
            }
            if (m.getMergeUpdate() != null) {
                for (UpdateSet us : m.getMergeUpdate().getUpdateSets()) {
                    setColumns(us, c, cols);
                }
            }
            return ok("MERGE", m.getTable(), dedupe(cols), c.where(m.getOnCondition()), false, c);
        }
        if (st instanceof Select) {
            return ok("SELECT", null, new ArrayList<>(), new ArrayList<>(), false, c);
        }
        return DmlStructure.failed("OTHER", "JSQLPARSER", "지원하지 않는 문장 " + st.getClass().getSimpleName());
    }

    private DmlStructure insert(Insert ins, Ctx c) {
        List<ColumnValue> cols = new ArrayList<>();
        // Insert.getValues() / getPlainSelect() cast without a check: INSERT … SELECT (UNION) would throw
        Select source = ins.getSelect();
        boolean multi = false;
        if (source instanceof Values values) {
            ExpressionList<?> ex = values.getExpressions();
            if (ex.size() > 0 && ex.get(0) instanceof ParenthesedExpressionList<?> first && ins.getColumns() != null
                    && (ex.size() > 1 || first.size() == ins.getColumns().size() && ins.getColumns().size() != 1)) {
                multi = ex.size() > 1;
                pair(ins.getColumns(), first, c, cols);
            } else if (ins.getColumns() != null) {
                pair(ins.getColumns(), ex, c, cols);
            }
            return ok("INSERT", ins.getTable(), cols, new ArrayList<>(), multi, c);
        }
        if (source instanceof PlainSelect ps && ins.getColumns() != null && ps.getSelectItems() != null
                && ps.getSelectItems().size() == ins.getColumns().size()) {
            for (int i = 0; i < ins.getColumns().size(); i++) {
                SelectItem<?> it = ps.getSelectItems().get(i);
                cols.add(c.value(name(ins.getColumns().get(i)), it.getExpression()));
            }
        } else if (ins.getColumns() != null) {
            for (Column col : ins.getColumns()) {
                cols.add(new ColumnValue(name(col), Kind.EXPR, null, null, "SELECT"));
            }
        }
        return ok("INSERT_SELECT", ins.getTable(), cols, new ArrayList<>(), true, c);
    }

    private static void setColumns(UpdateSet us, Ctx c, List<ColumnValue> out) {
        if (us.getColumns().size() == us.getValues().size()) {
            pair(us.getColumns(), us.getValues(), c, out);
        } else {
            for (Column col : us.getColumns()) {
                out.add(new ColumnValue(name(col), Kind.EXPR, null, null, us.getValues().toString()));
            }
        }
    }

    private static void pair(ExpressionList<Column> columns, ExpressionList<?> values, Ctx c, List<ColumnValue> out) {
        for (int i = 0; i < columns.size(); i++) {
            Expression v = i < values.size() ? values.get(i) : null;
            out.add(v == null ? new ColumnValue(name(columns.get(i)), Kind.EXPR, null, null, null)
                    : c.value(name(columns.get(i)), v));
        }
    }

    private static List<ColumnValue> dedupe(List<ColumnValue> cols) {
        Map<String, ColumnValue> m = new LinkedHashMap<>();
        for (ColumnValue cv : cols) {
            m.putIfAbsent(cv.column(), cv);
        }
        return new ArrayList<>(m.values());
    }

    private static DmlStructure ok(String type, Table t, List<ColumnValue> cols, List<ColumnValue> where, boolean multi, Ctx c) {
        return new DmlStructure(DmlStructure.OK, type, t == null ? null : tableName(t), cols, where, multi, "JSQLPARSER",
                null, c.binds);
    }

    static String tableName(Table t) {
        String n = t.getFullyQualifiedName().replace("\"", "").replace("`", "");
        return n.toUpperCase(Locale.ROOT);
    }

    static String name(Column col) {
        return col.getColumnName().replace("\"", "").replace("`", "").toUpperCase(Locale.ROOT);
    }

    /** Expression classification and WHERE walking for one statement. */
    static final class Ctx {
        final Map<String, String> binds;

        Ctx(Map<String, String> binds) {
            this.binds = binds;
        }

        ColumnValue value(String column, Expression e) {
            Expression x = unwrap(e);
            if (x instanceof JdbcNamedParameter p) {
                return new ColumnValue(column, Kind.BIND, binds.getOrDefault(p.getName(), p.getName()), null, null);
            }
            if (x instanceof StringValue s) {
                return new ColumnValue(column, Kind.LITERAL, null, s.getValue(), null);
            }
            if (x instanceof LongValue || x instanceof DoubleValue || x instanceof DateValue || x instanceof TimestampValue) {
                return new ColumnValue(column, Kind.LITERAL, null, x.toString(), null);
            }
            if (x instanceof SignedExpression se && unwrap(se.getExpression()) instanceof LongValue) {
                return new ColumnValue(column, Kind.LITERAL, null, se.toString(), null);
            }
            if (x instanceof NullValue) {
                return new ColumnValue(column, Kind.LITERAL, null, null, "NULL");
            }
            if (generated(x)) {
                return new ColumnValue(column, Kind.GENERATED, null, null, x.toString());
            }
            if (x instanceof Column col && col.getColumnName().startsWith(SqlPrep.DOLLAR)) {
                return new ColumnValue(column, Kind.UNSAFE, null, null, col.getColumnName());
            }
            List<String> inner = namedParams(x);
            boolean unsafe = x.toString().contains(SqlPrep.DOLLAR);
            return new ColumnValue(column, unsafe ? Kind.UNSAFE : Kind.EXPR,
                    !unsafe && inner.size() == 1 ? binds.getOrDefault(inner.get(0), inner.get(0)) : null, null, x.toString());
        }

        List<ColumnValue> where(Expression w) {
            List<ColumnValue> out = new ArrayList<>();
            collect(w, out);
            return out;
        }

        private void collect(Expression w, List<ColumnValue> out) {
            Expression x = unwrap(w);
            if (x instanceof AndExpression a) {
                collect(a.getLeftExpression(), out);
                collect(a.getRightExpression(), out);
            } else if (x instanceof EqualsTo eq) {
                Expression l = unwrap(eq.getLeftExpression());
                Expression r = unwrap(eq.getRightExpression());
                if (l instanceof Column lc && !(r instanceof Column)) {
                    out.add(value(name(lc), r));
                } else if (r instanceof Column rc && !(l instanceof Column)) {
                    out.add(value(name(rc), l));
                } else if (l instanceof Column lc && r instanceof Column rc) {
                    // MERGE ON (T.K = S.K): the source side carries the value
                    out.add(new ColumnValue(name(lc), Kind.EXPR, null, null, rc.getFullyQualifiedName()));
                }
            }
        }

        static boolean generated(Expression x) {
            if (x instanceof NextValExpression || x instanceof TimeKeyExpression) {
                return true;
            }
            if (x instanceof Column col) {
                String n = col.getColumnName().toUpperCase(Locale.ROOT);
                return NOW_WORDS.contains(n) || "NEXTVAL".equals(n) || col.getFullyQualifiedName().toUpperCase(Locale.ROOT).endsWith(".NEXTVAL");
            }
            if (x instanceof Function f) {
                String n = f.getName() == null ? "" : f.getName().toUpperCase(Locale.ROOT);
                return NOW_WORDS.contains(n) || n.endsWith("NEXTVAL") || "SYS_GUID".equals(n) || "UUID".equals(n);
            }
            return false;
        }

        static List<String> namedParams(Expression x) {
            List<String> names = new ArrayList<>();
            x.accept(new ExpressionVisitorAdapter<Void>() {
                @Override
                public <S> Void visit(JdbcNamedParameter p, S context) {
                    if (!names.contains(p.getName())) {
                        names.add(p.getName());
                    }
                    return null;
                }
            }, null);
            return names;
        }

        static Expression unwrap(Expression e) {
            Expression x = e;
            while (true) {
                if (x instanceof Parenthesis p) {
                    x = p.getExpression();
                } else if (x instanceof ParenthesedExpressionList<?> pl && pl.size() == 1) {
                    x = pl.get(0);
                } else {
                    return x;
                }
            }
        }
    }
}
