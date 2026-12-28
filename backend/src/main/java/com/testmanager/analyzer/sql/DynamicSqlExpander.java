package com.testmanager.analyzer.sql;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * ALL_BRANCHES expansion of MyBatis dynamic SQL (design 5.2): every &lt;if&gt;/&lt;when&gt;/&lt;otherwise&gt;
 * body is kept, &lt;where&gt;/&lt;set&gt;/&lt;trim&gt; rules are applied, &lt;foreach&gt; is written once and
 * &lt;include&gt; is replaced (depth limit, cycle and missing-reference detection).
 */
public class DynamicSqlExpander {

    public record Expansion(String sql, List<Map<String, Object>> tags, boolean dynamic, List<String> includeErrors) {
    }

    private static final Set<String> DYNAMIC = Set.of("if", "choose", "when", "otherwise", "where", "set", "trim",
            "foreach", "bind");
    private static final Pattern LEADING_AND_OR = Pattern.compile("(?i)^(AND|OR)\\b");

    private final Map<String, XNode> fragments;
    private final int maxDepth;

    public DynamicSqlExpander(Map<String, XNode> fragments, int maxDepth) {
        this.fragments = fragments;
        this.maxDepth = maxDepth;
    }

    public Expansion expand(XNode stmt, String namespace) {
        Ctx ctx = new Ctx();
        StringBuilder sb = new StringBuilder();
        renderChildren(stmt, sb, namespace, ctx);
        return new Expansion(tidy(sb.toString()), ctx.tags, ctx.dynamic, ctx.errors);
    }

    /**
     * The statement as a MyBatis template: &lt;include&gt; replaced by its fragment (same depth / cycle rules), every
     * other element kept, serialized as XML with the statement element as root. Null when an include is unresolved.
     */
    public String template(XNode stmt, String namespace) {
        StringBuilder sb = new StringBuilder();
        Deque<String> stack = new ArrayDeque<>();
        return xml(stmt, namespace, sb, stack) ? sb.toString() : null;
    }

    private boolean xml(XNode n, String ns, StringBuilder sb, Deque<String> stack) {
        sb.append('<').append(n.name);
        n.attrs.forEach((k, v) -> sb.append(' ').append(k).append("=\"").append(esc(v, true)).append('"'));
        sb.append('>');
        if (!children(n, ns, sb, stack)) {
            return false;
        }
        sb.append("</").append(n.name).append('>');
        return true;
    }

    private boolean children(XNode n, String ns, StringBuilder sb, Deque<String> stack) {
        for (Object c : n.children) {
            if (c instanceof String s) {
                sb.append(esc(s, false));
                continue;
            }
            XNode x = (XNode) c;
            if (!"include".equals(x.name)) {
                if (!xml(x, ns, sb, stack)) {
                    return false;
                }
                continue;
            }
            String refid = x.attr("refid");
            String key = refid == null ? null : refid.contains(".") ? refid : ns + "." + refid;
            XNode frag = key == null ? null : fragments.get(key);
            if (frag == null || stack.contains(key) || stack.size() >= maxDepth) {
                return false;
            }
            stack.addLast(key);
            boolean ok = children(frag, key.substring(0, key.lastIndexOf('.')), sb, stack);
            stack.removeLast();
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private static String esc(String s, boolean attr) {
        String r = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return attr ? r.replace("\"", "&quot;") : r;
    }

    private static final class Ctx {
        final List<Map<String, Object>> tags = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        final Deque<String> includes = new ArrayDeque<>();
        boolean dynamic;
    }

    /**
     * MyBatis joins the parts of a statement with a space. Here it is added only where two names would become one
     * (DESC</when><otherwise>ASC, TB_A</when><when>TB_B), so other statements keep their text and hash. Text next to text is one
     * text the parser delivered in pieces.
     */
    private void renderChildren(XNode n, StringBuilder sb, String ns, Ctx ctx) {
        boolean afterNode = false;
        for (Object c : n.children) {
            StringBuilder part = new StringBuilder();
            if (c instanceof String s) {
                part.append(s);
            } else {
                render((XNode) c, part, ns, ctx);
            }
            if (part.isEmpty()) {
                continue;
            }
            boolean node = c instanceof XNode;
            if ((node || afterNode) && !sb.isEmpty() && nameChar(sb.charAt(sb.length() - 1), '}') && nameChar(part.charAt(0), '#')) {
                sb.append(' ');
            }
            sb.append(part);
            afterNode = node;
        }
    }

    private static boolean nameChar(char c, char bind) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$' || c == bind;
    }

    private void render(XNode n, StringBuilder sb, String ns, Ctx ctx) {
        String tag = n.name;
        if (DYNAMIC.contains(tag)) {
            ctx.dynamic = true;
        }
        switch (tag) {
            case "include" -> include(n, sb, ns, ctx);
            case "if", "when" -> {
                record(ctx, n, "test", n.attr("test"));
                renderChildren(n, sb, ns, ctx);
            }
            case "otherwise", "choose" -> {
                record(ctx, n, null, null);
                renderChildren(n, sb, ns, ctx);
            }
            case "where" -> {
                record(ctx, n, null, null);
                String inner = LEADING_AND_OR.matcher(inner(n, ns, ctx).strip()).replaceFirst("").strip();
                if (!inner.isEmpty()) {
                    sb.append(" WHERE ").append(inner).append(' ');
                }
            }
            case "set" -> {
                record(ctx, n, null, null);
                String inner = inner(n, ns, ctx).strip();
                if (inner.endsWith(",")) {
                    inner = inner.substring(0, inner.length() - 1).strip();
                }
                if (!inner.isEmpty()) {
                    sb.append(" SET ").append(inner).append(' ');
                }
            }
            case "trim" -> {
                record(ctx, n, "prefix", n.attr("prefix"));
                String inner = inner(n, ns, ctx).strip();
                inner = stripOverrides(inner, n.attr("prefixOverrides"), true);
                inner = stripOverrides(inner, n.attr("suffixOverrides"), false);
                if (!inner.isEmpty()) {
                    sb.append(' ').append(nz(n.attr("prefix"))).append(' ').append(inner).append(' ')
                            .append(nz(n.attr("suffix"))).append(' ');
                }
            }
            case "foreach" -> {
                Map<String, Object> t = record(ctx, n, "collection", n.attr("collection"));
                t.put("item", n.attr("item"));
                sb.append(' ').append(nz(n.attr("open"))).append(inner(n, ns, ctx).strip())
                        .append(nz(n.attr("close"))).append(' ');
            }
            case "bind" -> {
                Map<String, Object> t = record(ctx, n, "name", n.attr("name"));
                t.put("value", n.attr("value"));
            }
            case "selectKey" -> record(ctx, n, "keyProperty", n.attr("keyProperty"));
            default -> renderChildren(n, sb, ns, ctx);
        }
    }

    private void include(XNode n, StringBuilder sb, String ns, Ctx ctx) {
        String refid = n.attr("refid");
        if (refid == null) {
            ctx.errors.add("include without refid (line " + n.beginLine + ")");
            return;
        }
        String key = refid.contains(".") ? refid : ns + "." + refid;
        XNode frag = fragments.get(key);
        if (frag == null) {
            ctx.errors.add("include not found: " + key + " (line " + n.beginLine + ")");
            return;
        }
        if (ctx.includes.contains(key)) {
            ctx.errors.add("include cycle: " + String.join(" -> ", ctx.includes) + " -> " + key);
            return;
        }
        if (ctx.includes.size() >= maxDepth) {
            ctx.errors.add("include depth > " + maxDepth + " at " + key);
            return;
        }
        ctx.includes.addLast(key);
        renderChildren(frag, sb, key.substring(0, key.lastIndexOf('.')), ctx);
        ctx.includes.removeLast();
    }

    private String inner(XNode n, String ns, Ctx ctx) {
        StringBuilder sb = new StringBuilder();
        renderChildren(n, sb, ns, ctx);
        return tidy(sb.toString());
    }

    private static Map<String, Object> record(Ctx ctx, XNode n, String attrName, String attrValue) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("tag", n.name);
        if (attrName != null && attrValue != null) {
            t.put(attrName, attrValue);
        }
        t.put("line", n.beginLine);
        ctx.tags.add(t);
        return t;
    }

    static String stripOverrides(String s, String overrides, boolean prefix) {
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
            if (!prefix && s.length() >= tok.length()
                    && s.regionMatches(true, s.length() - tok.length(), tok, 0, tok.length())) {
                return s.substring(0, s.length() - tok.length()).strip();
            }
        }
        return s;
    }

    /** Trim every line and drop blank lines. */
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
}
