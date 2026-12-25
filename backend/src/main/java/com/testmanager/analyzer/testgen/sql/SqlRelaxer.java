package com.testmanager.analyzer.testgen.sql;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.JdbcNamedParameter;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.ParenthesedSelect;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.WithItem;

/**
 * Query surgery for fitting test data to a screen's SQL (JSqlParser). Works on a statement rendered by
 * {@link MyBatisRenderer}:
 * <ul>
 * <li>{@link #relax}: drops every AND-term (WHERE and JOIN ON, at every level: FROM / JOIN subqueries, UNION parts,
 * WITH) that uses an unresolved bind, and the paging / ordering of the outer query;</li>
 * <li>{@link #countSql}: the row count of a relaxed query;</li>
 * <li>{@link #valuesSql}: for {@code expr = :bind} of the outer query, the values of {@code expr} the data has, most
 * rows first (what the input could be set to);</li>
 * <li>{@link #anchors}: {@code table.column = :bind} terms anywhere in the query (which row carries the user).</li>
 * </ul>
 */
public final class SqlRelaxer {

    /** A column compared with a bind: {@code TABLE.COLUMN = :bind}. */
    public record Anchor(String table, String column, String bind) {
    }

    private SqlRelaxer() {
    }

    public static Select parse(String sql) throws Exception {
        Statement st = CCJSqlParserUtil.parse(sql, p -> p.withTimeOut(JSqlDmlParser.TIMEOUT_MILLIS));
        if (!(st instanceof Select s)) {
            throw new IllegalArgumentException("SELECT 문이 아님");
        }
        return s;
    }

    /** The query without the terms that use {@code drop} binds and without outer ORDER BY / OFFSET / FETCH / LIMIT. */
    public static String relax(String sql, Collection<String> drop) throws Exception {
        Select s = parse(sql);
        Pattern p = binds(drop);
        walk(s, p);
        unpage(s);
        return s.toString();
    }

    public static String countSql(String relaxed) {
        return "SELECT COUNT(*) AS CNT FROM (" + relaxed + ") FIT_Q";
    }

    /**
     * Values the term {@code expr = :bind} (outer query) could match, most rows first; the other conditions stay.
     * Null when the bind is not compared that way in the outer query.
     */
    public static String valuesSql(String sql, Collection<String> drop, Set<String> bind, int max) throws Exception {
        Select s = parse(sql);
        walk(s, binds(drop));
        PlainSelect ps = s instanceof PlainSelect x ? x : s instanceof ParenthesedSelect q ? q.getPlainSelect() : null;
        if (ps == null || ps.getWhere() == null) {
            return null;
        }
        List<Expression> terms = conjuncts(ps.getWhere());
        Expression lhs = null;
        for (Expression t : terms) {
            Expression e = t instanceof Parenthesis par ? par.getExpression() : t;
            if (e instanceof EqualsTo eq) {
                if (isBind(eq.getRightExpression(), bind)) {
                    lhs = eq.getLeftExpression();
                } else if (isBind(eq.getLeftExpression(), bind)) {
                    lhs = eq.getRightExpression();
                }
                if (lhs != null) {
                    terms.remove(t);
                    break;
                }
            }
        }
        if (lhs == null || binds(bind).matcher(lhs.toString()).find()) {
            return null;
        }
        ps.setWhere(and(terms));
        ps.setDistinct(null);
        List<SelectItem<?>> items = new ArrayList<>();
        items.add(SelectItem.from(lhs, new Alias("FIT_V")));
        ps.setSelectItems(items);
        unpage(ps);
        return "SELECT FIT_V, COUNT(*) AS CNT FROM (" + ps + ") FIT_Q WHERE FIT_V IS NOT NULL GROUP BY FIT_V ORDER BY CNT DESC, FIT_V DESC"
                + " FETCH FIRST " + Math.max(1, max) + " ROWS ONLY";
    }

    /** {@code column = :bind} terms of {@code bind} anywhere in the query, with the table the column belongs to. */
    public static List<Anchor> anchors(String sql, Set<String> bind) throws Exception {
        List<Anchor> out = new ArrayList<>();
        collect(parse(sql), bind, out);
        return out;
    }

    // ------------------------------------------------------------------ walking

    private static void walk(Select s, Pattern drop) {
        if (s == null) {
            return;
        }
        if (s.getWithItemsList() != null) {
            for (WithItem<?> w : s.getWithItemsList()) {
                if (w.getSelect() != null) {
                    walk(w.getSelect(), drop);
                }
            }
        }
        if (s instanceof ParenthesedSelect p) {
            walk(p.getSelect(), drop);
        } else if (s instanceof SetOperationList so) {
            for (Select x : so.getSelects()) {
                walk(x, drop);
            }
        } else if (s instanceof PlainSelect ps) {
            from(ps.getFromItem(), drop);
            if (ps.getJoins() != null) {
                for (Join j : ps.getJoins()) {
                    from(j.getRightItem(), drop);
                    Collection<Expression> on = j.getOnExpressions();
                    if (on != null && !on.isEmpty()) {
                        List<Expression> keep = new ArrayList<>();
                        for (Expression e : on) {
                            Expression r = prune(e, drop);
                            if (r != null) {
                                keep.add(r);
                            }
                        }
                        if (keep.isEmpty()) {
                            keep.add(new EqualsTo(new net.sf.jsqlparser.expression.LongValue(1), new net.sf.jsqlparser.expression.LongValue(1)));
                        }
                        j.setOnExpressions(keep);
                    }
                }
            }
            if (ps.getWhere() != null) {
                ps.setWhere(prune(ps.getWhere(), drop));
            }
        }
    }

    private static void from(FromItem f, Pattern drop) {
        if (f instanceof Select sub) {
            walk(sub, drop);
        }
    }

    /** The AND-terms of {@code e} that do not use a dropped bind; null when none is left. */
    private static Expression prune(Expression e, Pattern drop) {
        List<Expression> keep = new ArrayList<>();
        for (Expression t : conjuncts(e)) {
            if (!drop.matcher(t.toString()).find()) {
                keep.add(t);
            }
        }
        return and(keep);
    }

    static List<Expression> conjuncts(Expression e) {
        return split(fix(e));
    }

    /**
     * JSqlParser 5.3 reads {@code a IN ('1') AND b = 2} as {@code a IN (('1') AND b = 2)}: the IN list swallows the
     * rest of the condition. Puts the list back as the right side of the IN and the rest after it.
     */
    static Expression fix(Expression e) {
        if (e instanceof net.sf.jsqlparser.expression.BinaryExpression b
                && (e instanceof AndExpression || e instanceof net.sf.jsqlparser.expression.operators.conditional.OrExpression)) {
            b.setLeftExpression(fix(b.getLeftExpression()));
            b.setRightExpression(fix(b.getRightExpression()));
            return b;
        }
        if (e instanceof Parenthesis p) {
            p.setExpression(fix(p.getExpression()));
            return p;
        }
        if (e instanceof net.sf.jsqlparser.expression.operators.relational.InExpression in
                && (in.getRightExpression() instanceof AndExpression || in.getRightExpression() instanceof net.sf.jsqlparser.expression.operators.conditional.OrExpression)) {
            net.sf.jsqlparser.expression.BinaryExpression chain = (net.sf.jsqlparser.expression.BinaryExpression) in.getRightExpression();
            net.sf.jsqlparser.expression.BinaryExpression at = chain;
            while ((at.getLeftExpression() instanceof AndExpression || at.getLeftExpression() instanceof net.sf.jsqlparser.expression.operators.conditional.OrExpression)
                    && !(at.getLeftExpression() instanceof Parenthesis)) {
                at = (net.sf.jsqlparser.expression.BinaryExpression) at.getLeftExpression();
            }
            net.sf.jsqlparser.expression.operators.relational.InExpression fixed =
                    new net.sf.jsqlparser.expression.operators.relational.InExpression(in.getLeftExpression(), at.getLeftExpression());
            fixed.setNot(in.isNot());
            at.setLeftExpression(fixed);
            return fix(chain);
        }
        return e;
    }

    private static List<Expression> split(Expression e) {
        List<Expression> out = new ArrayList<>();
        if (e instanceof AndExpression a) {
            out.addAll(split(a.getLeftExpression()));
            out.addAll(split(a.getRightExpression()));
        } else if (e instanceof Parenthesis p && p.getExpression() instanceof AndExpression) {
            out.addAll(split(p.getExpression()));
        } else if (e != null) {
            out.add(e);
        }
        return out;
    }

    private static Expression and(List<Expression> terms) {
        Expression r = null;
        for (Expression t : terms) {
            r = r == null ? t : new AndExpression(r, t);
        }
        return r;
    }

    private static void unpage(Select s) {
        s.setOrderByElements(null);
        s.setOffset(null);
        s.setFetch(null);
        s.setLimit(null);
        if (s instanceof ParenthesedSelect p && p.getSelect() != null) {
            unpage(p.getSelect());
        }
    }

    private static Pattern binds(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return Pattern.compile("(?!x)x");
        }
        return Pattern.compile(":(" + String.join("|", names.stream().map(Pattern::quote).toList()) + ")(?![A-Za-z0-9_])");
    }

    private static boolean isBind(Expression e, Set<String> names) {
        return e instanceof JdbcNamedParameter p && names.contains(p.getName());
    }

    private static void collect(Select s, Set<String> bind, List<Anchor> out) {
        if (s == null) {
            return;
        }
        if (s.getWithItemsList() != null) {
            for (WithItem<?> w : s.getWithItemsList()) {
                collect(w.getSelect(), bind, out);
            }
        }
        if (s instanceof ParenthesedSelect p) {
            collect(p.getSelect(), bind, out);
            return;
        }
        if (s instanceof SetOperationList so) {
            for (Select x : so.getSelects()) {
                collect(x, bind, out);
            }
            return;
        }
        if (!(s instanceof PlainSelect ps)) {
            return;
        }
        Map<String, String> alias = new LinkedHashMap<>();
        List<Expression> terms = new ArrayList<>(conjuncts(ps.getWhere()));
        aliases(ps.getFromItem(), alias, bind, out);
        if (ps.getJoins() != null) {
            for (Join j : ps.getJoins()) {
                aliases(j.getRightItem(), alias, bind, out);
                if (j.getOnExpressions() != null) {
                    j.getOnExpressions().forEach(e -> terms.addAll(conjuncts(e)));
                }
            }
        }
        for (Expression t : terms) {
            Expression e = t instanceof Parenthesis par ? par.getExpression() : t;
            if (!(e instanceof EqualsTo eq)) {
                continue;
            }
            Expression col = isBind(eq.getRightExpression(), bind) ? eq.getLeftExpression()
                    : isBind(eq.getLeftExpression(), bind) ? eq.getRightExpression() : null;
            if (!(col instanceof Column c)) {
                continue;
            }
            String b = ((JdbcNamedParameter) (col == eq.getLeftExpression() ? eq.getRightExpression() : eq.getLeftExpression())).getName();
            String table;
            if (c.getTable() != null && c.getTable().getName() != null) {
                table = alias.get(c.getTable().getName().toUpperCase(Locale.ROOT));
            } else {
                table = alias.size() == 1 ? alias.values().iterator().next() : null;
            }
            if (table != null) {
                out.add(new Anchor(table, c.getColumnName().replace("\"", "").toUpperCase(Locale.ROOT), b));
            }
        }
    }

    private static void aliases(FromItem f, Map<String, String> alias, Set<String> bind, List<Anchor> out) {
        if (f instanceof Table t) {
            String name = t.getName().replace("\"", "").toUpperCase(Locale.ROOT);
            if (t.getSchemaName() != null) {
                name = t.getSchemaName().replace("\"", "").toUpperCase(Locale.ROOT) + "." + name;
            }
            alias.put(t.getAlias() != null ? t.getAlias().getName().toUpperCase(Locale.ROOT)
                    : t.getName().replace("\"", "").toUpperCase(Locale.ROOT), name);
        } else if (f instanceof Select sub) {
            collect(sub, bind, out);
        }
    }
}
