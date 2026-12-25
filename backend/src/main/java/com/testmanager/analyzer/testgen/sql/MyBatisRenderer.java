package com.testmanager.analyzer.testgen.sql;

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.sql.SecureXmlReader;
import com.testmanager.analyzer.sql.XNode;

/**
 * Renders a MyBatis statement template (TB_SQL_STMT.TEMPLATE_SQL: includes inlined, dynamic tags kept) with
 * parameter values, the way MyBatis would: &lt;if&gt;/&lt;choose&gt; by their test (a small OGNL subset),
 * &lt;where&gt;/&lt;set&gt;/&lt;trim&gt; overrides, &lt;foreach&gt; per item, &lt;bind&gt;. {@code #{x}} becomes a named bind
 * {@code :b1}. A parameter without value (unknown or null) gives an <i>unresolved</i> bind: the caller removes the
 * predicates that use it ({@link SqlRelaxer}), so the query is relaxed instead of comparing with NULL.
 */
public final class MyBatisRenderer {

    /**
     * @param binds      bind name → value (unresolved binds map to null)
     * @param origin     bind name → parameter it came from (root name, as written in #{})
     * @param unresolved bind names without value
     */
    public record Rendered(String sql, Map<String, Object> binds, Map<String, String> origin, Set<String> unresolved) {
        /** Bind names that came from {@code param}. */
        public Set<String> bindsOf(String param) {
            Set<String> s = new LinkedHashSet<>();
            origin.forEach((b, p) -> {
                if (p.equals(param)) {
                    s.add(b);
                }
            });
            return s;
        }
    }

    private static final Pattern HASH = Pattern.compile("#\\{([^}]*)}");
    private static final Pattern DOLLAR = Pattern.compile("\\$\\{([^}]*)}");
    private static final Pattern LEADING_AND_OR = Pattern.compile("(?i)^(AND|OR)\\b");
    private static final Pattern SAFE_INLINE = Pattern.compile("[A-Za-z0-9_. ]{1,64}");

    private final Map<String, Object> params;
    private final Deque<Map<String, Object>> scopes = new ArrayDeque<>();
    private final Map<String, Object> binds = new LinkedHashMap<>();
    private final Map<String, String> origin = new LinkedHashMap<>();
    private final Set<String> unresolved = new LinkedHashSet<>();
    private int seq;

    private MyBatisRenderer(Map<String, Object> params) {
        this.params = params == null ? Map.of() : params;
    }

    /** Renders the template; throws when the template is not well-formed XML. */
    public static Rendered render(String templateXml, Map<String, Object> params) throws Exception {
        XNode root = SecureXmlReader.parse(templateXml);
        MyBatisRenderer r = new MyBatisRenderer(params);
        StringBuilder sb = new StringBuilder();
        r.children(root, sb);
        return new Rendered(tidy(sb.toString()), r.binds, r.origin, r.unresolved);
    }

    /** Parameter names a template refers to: #{} / ${} roots, test variables and foreach collections. */
    public static Set<String> parameters(String templateXml) {
        Set<String> out = new LinkedHashSet<>();
        try {
            names(SecureXmlReader.parse(templateXml), out, new java.util.HashSet<>());
        } catch (Exception e) {
            // not readable: no parameters
        }
        return out;
    }

    private static void names(XNode n, Set<String> out, Set<String> local) {
        Set<String> inner = local;
        if ("foreach".equals(n.name())) {
            inner = new java.util.HashSet<>(local);
            addRoot(out, n.attr("collection"), local);
            if (n.attr("item") != null) {
                inner.add(n.attr("item"));
            }
            if (n.attr("index") != null) {
                inner.add(n.attr("index"));
            }
        }
        if ("bind".equals(n.name()) && n.attr("name") != null) {
            local.add(n.attr("name"));
        }
        if (n.attr("test") != null) {
            for (String v : Ognl.variables(n.attr("test"))) {
                addRoot(out, v, inner);
            }
        }
        for (Object c : n.children()) {
            if (c instanceof String s) {
                for (Pattern p : List.of(HASH, DOLLAR)) {
                    Matcher m = p.matcher(s);
                    while (m.find()) {
                        addRoot(out, expr(m.group(1)), inner);
                    }
                }
            } else {
                names((XNode) c, out, inner);
            }
        }
    }

    private static void addRoot(Set<String> out, String expr, Set<String> local) {
        if (expr == null || expr.isBlank()) {
            return;
        }
        String root = expr.strip().split("[.\\[]", 2)[0];
        if (!local.contains(root) && root.matches("[A-Za-z_$][\\w$]*") && !Set.of("_parameter", "_databaseId").contains(root)) {
            out.add(expr.strip());
        }
    }

    // ------------------------------------------------------------------ rendering

    private void children(XNode n, StringBuilder sb) {
        for (Object c : n.children()) {
            if (c instanceof String s) {
                sb.append(text(s));
            } else {
                element((XNode) c, sb);
            }
        }
    }

    private void element(XNode n, StringBuilder sb) {
        switch (n.name()) {
            case "if" -> {
                if (Ognl.truth(Ognl.eval(n.attr("test"), this::value))) {
                    children(n, sb);
                }
            }
            case "choose" -> {
                for (XNode w : n.elements()) {
                    if ("when".equals(w.name()) && Ognl.truth(Ognl.eval(w.attr("test"), this::value))) {
                        children(w, sb);
                        return;
                    }
                }
                for (XNode w : n.elements()) {
                    if ("otherwise".equals(w.name())) {
                        children(w, sb);
                        return;
                    }
                }
            }
            case "where" -> {
                String inner = LEADING_AND_OR.matcher(inner(n).strip()).replaceFirst("").strip();
                if (!inner.isEmpty()) {
                    sb.append(" WHERE ").append(inner).append(' ');
                }
            }
            case "set" -> {
                String inner = inner(n).strip();
                if (inner.endsWith(",")) {
                    inner = inner.substring(0, inner.length() - 1).strip();
                }
                if (!inner.isEmpty()) {
                    sb.append(" SET ").append(inner).append(' ');
                }
            }
            case "trim" -> {
                String inner = inner(n).strip();
                inner = strip(inner, n.attr("prefixOverrides"), true);
                inner = strip(inner, n.attr("suffixOverrides"), false);
                if (!inner.isEmpty()) {
                    sb.append(' ').append(nz(n.attr("prefix"))).append(' ').append(inner).append(' ').append(nz(n.attr("suffix"))).append(' ');
                }
            }
            case "foreach" -> foreach(n, sb);
            case "bind" -> {
                if (n.attr("name") != null) {
                    Object v = Ognl.eval(n.attr("value"), this::value);
                    scope().put(n.attr("name"), v);
                    Set<String> src = Ognl.variables(n.attr("value"));
                    if (!src.isEmpty()) {
                        bindSources.put(n.attr("name"), src.iterator().next());
                    }
                    if (v != null && src.stream().anyMatch(x -> value(x) == null)) {
                        scope().put(n.attr("name"), null); // '%' + null + '%' is no value
                    }
                }
            }
            case "selectKey" -> {
                // not part of the statement
            }
            default -> children(n, sb);
        }
    }

    private Map<String, Object> scope() {
        if (scopes.isEmpty()) {
            scopes.push(new HashMap<>());
        }
        return scopes.peek();
    }

    private void foreach(XNode n, StringBuilder sb) {
        String coll = n.attr("collection");
        Object c = value(coll);
        List<Object> items = list(c);
        if (items == null || items.isEmpty()) {
            // unknown or empty collection: one unresolved bind keeps the SQL readable; its predicate is removed later
            sb.append(' ').append(nz(n.attr("open"))).append(':').append(newBind(coll == null ? "?" : coll, null))
                    .append(nz(n.attr("close"))).append(' ');
            return;
        }
        List<String> parts = new ArrayList<>();
        int i = 0;
        for (Object item : items) {
            Map<String, Object> s = new HashMap<>();
            if (n.attr("item") != null) {
                s.put(n.attr("item"), item);
            }
            if (n.attr("index") != null) {
                s.put(n.attr("index"), i);
            }
            scopes.push(s);
            String outer = itemOrigin;
            Set<String> outerNames = itemNames;
            try {
                StringBuilder one = new StringBuilder();
                itemOrigin = coll;
                itemNames = s.keySet();
                children(n, one);
                parts.add(one.toString().strip());
            } finally {
                itemOrigin = outer;
                itemNames = outerNames;
                scopes.pop();
            }
            i++;
        }
        sb.append(' ').append(nz(n.attr("open"))).append(String.join(nz(n.attr("separator")), parts)).append(nz(n.attr("close"))).append(' ');
    }

    private String itemOrigin;
    private Set<String> itemNames = Set.of();
    private final Map<String, String> bindSources = new HashMap<>();

    private String inner(XNode n) {
        StringBuilder sb = new StringBuilder();
        children(n, sb);
        return tidy(sb.toString());
    }

    private String text(String s) {
        StringBuilder out = new StringBuilder();
        Matcher m = HASH.matcher(s);
        int last = 0;
        while (m.find()) {
            out.append(dollar(s.substring(last, m.start())));
            String e = expr(m.group(1));
            Object v = value(e);
            String root = e.split("[.\\[]", 2)[0];
            String org = itemOrigin != null && itemNames.contains(root) ? itemOrigin : bindSources.getOrDefault(root, e);
            out.append(':').append(newBind(org, v));
            last = m.end();
        }
        out.append(dollar(s.substring(last)));
        return out.toString();
    }

    private String dollar(String s) {
        Matcher m = DOLLAR.matcher(s);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (m.find()) {
            out.append(s, last, m.start());
            String e = expr(m.group(1));
            Object v = value(e);
            if (v != null && SAFE_INLINE.matcher(String.valueOf(v)).matches()) {
                out.append(v);
            } else {
                out.append(':').append(newBind(e, null));
            }
            last = m.end();
        }
        out.append(s.substring(last));
        return out.toString();
    }

    private String newBind(String org, Object v) {
        String name = "b" + (++seq);
        Object val = v instanceof Collection<?> || (v != null && v.getClass().isArray()) ? null : v;
        if (val instanceof String str && str.isEmpty()) {
            val = null;
        }
        binds.put(name, val);
        origin.put(name, org);
        if (val == null) {
            unresolved.add(name);
        }
        return name;
    }

    /** #{prop,jdbcType=VARCHAR} → prop */
    static String expr(String inside) {
        return inside.split(",", 2)[0].strip();
    }

    /** Value of a (dotted) expression: local scopes (foreach / bind), then the parameters, then without the root object. */
    Object value(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String p = path.strip();
        for (Map<String, Object> s : scopes) {
            Object v = walk(s, p);
            if (v != Missing.M) {
                return v;
            }
        }
        Object v = walk(params, p);
        if (v != Missing.M) {
            return v;
        }
        if (p.contains(".")) {
            v = walk(params, p.substring(p.indexOf('.') + 1));
            if (v != Missing.M) {
                return v;
            }
            v = walk(params, p.substring(p.lastIndexOf('.') + 1));
            if (v != Missing.M) {
                return v;
            }
        }
        return null;
    }

    private enum Missing { M }

    @SuppressWarnings("unchecked")
    private static Object walk(Map<String, Object> root, String path) {
        if (root.containsKey(path)) {
            return root.get(path);
        }
        Object cur = root;
        for (String part : path.split("\\.")) {
            if (!(cur instanceof Map<?, ?> m) || !m.containsKey(part)) {
                return Missing.M;
            }
            cur = ((Map<String, Object>) m).get(part);
        }
        return cur;
    }

    private static List<Object> list(Object c) {
        if (c instanceof Collection<?> col) {
            return new ArrayList<>(col);
        }
        if (c != null && c.getClass().isArray()) {
            List<Object> l = new ArrayList<>();
            for (int i = 0; i < Array.getLength(c); i++) {
                l.add(Array.get(c, i));
            }
            return l;
        }
        if (c instanceof Map<?, ?> m) {
            return new ArrayList<>(m.values());
        }
        return null;
    }

    private static String strip(String s, String overrides, boolean prefix) {
        if (overrides == null || overrides.isEmpty()) {
            return s;
        }
        for (String o : overrides.split("\\|")) {
            String tok = o.strip();
            if (tok.isEmpty()) {
                continue;
            }
            if (prefix && s.regionMatches(true, 0, tok, 0, tok.length())) {
                return s.substring(tok.length()).strip();
            }
            if (!prefix && s.length() >= tok.length() && s.regionMatches(true, s.length() - tok.length(), tok, 0, tok.length())) {
                return s.substring(0, s.length() - tok.length()).strip();
            }
        }
        return s;
    }

    static String tidy(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\r?\n")) {
            String t = line.strip().replaceAll("[ \\t]{2,}", " ");
            if (!t.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(t);
            }
        }
        return sb.toString();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // ------------------------------------------------------------------ OGNL subset

    /**
     * The part of OGNL MyBatis tests use: {@code a != null and a != ''}, {@code ==, !=, eq, neq, <, >, lt, gt ...},
     * {@code and / or / && / || / ! / not}, parentheses, string / number / boolean / null literals, {@code +},
     * {@code a.size() / length() / isEmpty() / equals(x) / trim()}, {@code @Class@isEmpty(a)}-style static helpers.
     * An expression it cannot read is false (the block is left out: the query only gets less strict).
     */
    static final class Ognl {
        private final String s;
        private final java.util.function.Function<String, Object> vars;
        private int i;

        private Ognl(String s, java.util.function.Function<String, Object> vars) {
            this.s = s;
            this.vars = vars;
        }

        static Object eval(String expr, java.util.function.Function<String, Object> vars) {
            if (expr == null || expr.isBlank()) {
                return null;
            }
            try {
                Ognl o = new Ognl(expr, vars);
                Object v = o.or();
                o.ws();
                return o.i < o.s.length() ? Boolean.FALSE : v;
            } catch (RuntimeException e) {
                return Boolean.FALSE;
            }
        }

        /** Variable roots of an expression (for {@link #parameters}). */
        static Set<String> variables(String expr) {
            Set<String> out = new LinkedHashSet<>();
            eval(expr, v -> {
                out.add(v);
                return null;
            });
            return out;
        }

        static boolean truth(Object v) {
            if (v == null) {
                return false;
            }
            if (v instanceof Boolean b) {
                return b;
            }
            if (v instanceof Number n) {
                return n.doubleValue() != 0;
            }
            if (v instanceof String str) {
                return !str.isEmpty();
            }
            return true;
        }

        private Object or() {
            Object l = and();
            while (word("or") || sym("||")) {
                Object r = and();
                l = truth(l) || truth(r);
            }
            return l;
        }

        private Object and() {
            Object l = not();
            while (word("and") || sym("&&")) {
                Object r = not();
                l = truth(l) && truth(r);
            }
            return l;
        }

        private Object not() {
            ws();
            if (peek("!") && !peek("!=")) {
                i++;
                return !truth(not());
            }
            if (word("not")) {
                return !truth(not());
            }
            return cmp();
        }

        private Object cmp() {
            Object l = add();
            String[][] ops = {{"==", "eq"}, {"!=", "neq"}, {"<=", "lte"}, {">=", "gte"}, {"<", "lt"}, {">", "gt"}};
            for (String[] op : ops) {
                if (sym(op[0]) || word(op[1])) {
                    Object r = add();
                    return switch (op[1]) {
                        case "eq" -> same(l, r);
                        case "neq" -> !same(l, r);
                        default -> order(l, r, op[1]);
                    };
                }
            }
            return l;
        }

        private Object add() {
            Object l = postfix();
            while (true) {
                ws();
                if (i < s.length() && s.charAt(i) == '+') {
                    i++;
                    Object r = postfix();
                    BigDecimal a = num(l);
                    BigDecimal b = num(r);
                    l = a != null && b != null && !(l instanceof String) && !(r instanceof String) ? a.add(b) : nz(l) + nz(r);
                } else if (i < s.length() && s.charAt(i) == '-' && !peek("->")) {
                    i++;
                    Object r = postfix();
                    BigDecimal a = num(l);
                    BigDecimal b = num(r);
                    l = a != null && b != null ? a.subtract(b) : null;
                } else {
                    return l;
                }
            }
        }

        private static String nz(Object o) {
            return o == null ? "null" : String.valueOf(o);
        }

        private Object postfix() {
            Object v = primary();
            while (true) {
                ws();
                if (i < s.length() && s.charAt(i) == '.') {
                    i++;
                    String name = ident();
                    if (sym("(")) {
                        List<Object> args = args();
                        v = call(v, name, args);
                    } else {
                        v = v instanceof Map<?, ?> m ? m.get(name) : null;
                    }
                } else {
                    return v;
                }
            }
        }

        private List<Object> args() {
            List<Object> a = new ArrayList<>();
            if (sym(")")) {
                return a;
            }
            do {
                a.add(or());
            } while (sym(","));
            expect(")");
            return a;
        }

        private Object primary() {
            ws();
            if (i >= s.length()) {
                throw new IllegalStateException("end");
            }
            char c = s.charAt(i);
            if (c == '(') {
                i++;
                Object v = or();
                expect(")");
                return v;
            }
            if (c == '\'' || c == '"') {
                int end = s.indexOf(c, i + 1);
                if (end < 0) {
                    throw new IllegalStateException("string");
                }
                String lit = s.substring(i + 1, end);
                i = end + 1;
                return lit;
            }
            if (Character.isDigit(c)) {
                int st = i;
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                    i++;
                }
                if (i < s.length() && "LlDdFf".indexOf(s.charAt(i)) >= 0) {
                    i++;
                    return new BigDecimal(s.substring(st, i - 1));
                }
                return new BigDecimal(s.substring(st, i));
            }
            if (c == '@') {
                int at = s.indexOf('@', i + 1);
                if (at < 0) {
                    throw new IllegalStateException("static");
                }
                i = at + 1;
                String m = ident();
                List<Object> a = sym("(") ? args() : List.of();
                return statik(m, a);
            }
            String id = ident();
            return switch (id) {
                case "null" -> null;
                case "true" -> Boolean.TRUE;
                case "false" -> Boolean.FALSE;
                default -> vars.apply(id);
            };
        }

        private static Object call(Object v, String name, List<Object> a) {
            Object x = a.isEmpty() ? null : a.get(0);
            return switch (name) {
                case "size", "length" -> v instanceof Collection<?> c ? (Object) BigDecimal.valueOf(c.size())
                        : v instanceof Map<?, ?> m ? BigDecimal.valueOf(m.size())
                        : v != null && v.getClass().isArray() ? BigDecimal.valueOf(Array.getLength(v))
                        : v != null ? BigDecimal.valueOf(String.valueOf(v).length()) : null;
                case "isEmpty" -> v == null ? null : v instanceof Collection<?> c ? c.isEmpty() : v instanceof Map<?, ?> m ? m.isEmpty()
                        : String.valueOf(v).isEmpty();
                case "isBlank" -> v == null ? null : String.valueOf(v).isBlank();
                case "equals" -> v != null && same(v, x);
                case "equalsIgnoreCase" -> v != null && x != null && String.valueOf(v).equalsIgnoreCase(String.valueOf(x));
                case "trim", "strip" -> v == null ? null : String.valueOf(v).strip();
                case "toString" -> v == null ? null : String.valueOf(v);
                case "toUpperCase" -> v == null ? null : String.valueOf(v).toUpperCase(Locale.ROOT);
                case "toLowerCase" -> v == null ? null : String.valueOf(v).toLowerCase(Locale.ROOT);
                case "contains" -> v instanceof Collection<?> c ? c.contains(x) : v != null && x != null && String.valueOf(v).contains(String.valueOf(x));
                case "startsWith" -> v != null && x != null && String.valueOf(v).startsWith(String.valueOf(x));
                case "endsWith" -> v != null && x != null && String.valueOf(v).endsWith(String.valueOf(x));
                case "indexOf" -> v == null || x == null ? null : BigDecimal.valueOf(String.valueOf(v).indexOf(String.valueOf(x)));
                default -> null;
            };
        }

        private static Object statik(String m, List<Object> a) {
            Object x = a.isEmpty() ? null : a.get(0);
            String n = m.toLowerCase(Locale.ROOT);
            boolean empty = x == null || (x instanceof Collection<?> c && c.isEmpty()) || (x instanceof Map<?, ?> mm && mm.isEmpty())
                    || String.valueOf(x).isEmpty();
            boolean blank = empty || String.valueOf(x).isBlank();
            return switch (n) {
                case "isempty", "isnull", "isnullorempty" -> empty;
                case "isnotempty", "notempty", "isnotnull", "hastext", "haslength" -> !empty;
                case "isblank" -> blank;
                case "isnotblank" -> !blank;
                case "equals" -> a.size() == 2 && same(a.get(0), a.get(1));
                default -> null;
            };
        }

        static boolean same(Object a, Object b) {
            if (a == null || b == null) {
                return a == b;
            }
            if ((a instanceof Number || b instanceof Number)) {
                BigDecimal x = num(a);
                BigDecimal y = num(b);
                if (x != null && y != null) {
                    return x.compareTo(y) == 0;
                }
            }
            if (a instanceof Boolean || b instanceof Boolean) {
                return String.valueOf(a).equalsIgnoreCase(String.valueOf(b));
            }
            return String.valueOf(a).equals(String.valueOf(b));
        }

        private static Object order(Object a, Object b, String op) {
            BigDecimal x = num(a);
            BigDecimal y = num(b);
            int c;
            if (x != null && y != null) {
                c = x.compareTo(y);
            } else if (a != null && b != null) {
                c = String.valueOf(a).compareTo(String.valueOf(b));
            } else {
                return false;
            }
            return switch (op) {
                case "lt" -> c < 0;
                case "gt" -> c > 0;
                case "lte" -> c <= 0;
                default -> c >= 0;
            };
        }

        static BigDecimal num(Object o) {
            if (o instanceof BigDecimal b) {
                return b;
            }
            if (o instanceof Number n) {
                return new BigDecimal(n.toString());
            }
            if (o instanceof String str && str.strip().matches("-?\\d+(\\.\\d+)?")) {
                return new BigDecimal(str.strip());
            }
            return null;
        }

        private String ident() {
            ws();
            int st = i;
            while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_' || s.charAt(i) == '$')) {
                i++;
            }
            if (st == i) {
                throw new IllegalStateException("identifier at " + i);
            }
            return s.substring(st, i);
        }

        private void ws() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        private boolean peek(String t) {
            return s.startsWith(t, i);
        }

        private boolean sym(String t) {
            ws();
            if (s.startsWith(t, i)) {
                // '<' must not eat '<=' etc.: callers try the longer operators first
                i += t.length();
                return true;
            }
            return false;
        }

        private boolean word(String w) {
            ws();
            if (s.regionMatches(true, i, w, 0, w.length())) {
                int e = i + w.length();
                if (e >= s.length() || !(Character.isLetterOrDigit(s.charAt(e)) || s.charAt(e) == '_')) {
                    i = e;
                    return true;
                }
            }
            return false;
        }

        private void expect(String t) {
            if (!sym(t)) {
                throw new IllegalStateException("expected " + t);
            }
        }
    }
}
