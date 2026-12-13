package com.testmanager.analyzer.frontend.jsp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.frontend.jsp.JspLexer.Context;
import com.testmanager.analyzer.frontend.jsp.JspLexer.Kind;
import com.testmanager.analyzer.frontend.jsp.JspLexer.Token;

/**
 * Removes server code from a JSP while keeping every character position, so jsoup and Rhino report
 * the lines and columns of the original file (design 5.4):
 * <ul>
 * <li>comments, declarations and scriptlets → spaces (newlines kept);</li>
 * <li>context path expressions (${pageContext.request.contextPath}, ${ctx}, c:set aliases) → spaces,
 * or an empty string literal in JavaScript code;</li>
 * <li>other EL / &lt;%= %&gt; → same-length identifier {@code _E__} (read as {*} in URLs);</li>
 * <li>&lt;c:url value&gt;, &lt;spring:url&gt; → their URL; include directives and actions → recorded and
 * blanked; JSTL/security tags kept in HTML text (conditional elements) and blanked elsewhere.</li>
 * </ul>
 */
public final class JspMasker {

    /** Include found in the page. {@code dynamic}: jsp:include / c:import. */
    public record Include(String path, int line, boolean dynamic) {
    }

    /** Masked page. {@code text} has the same length and line breaks as the original. */
    public record Masked(String original, String text, List<Include> includes, Set<String> contextVars,
                         boolean scriptletOutput) {
    }

    private static final Pattern EL_BODY = Pattern.compile("^[$#]\\{\\s*(.*?)\\s*}$", Pattern.DOTALL);
    private static final Pattern INCLUDE_FILE = Pattern.compile("file\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Set<String> URL_TAGS = Set.of("c:url", "spring:url");
    private static final Set<String> INCLUDE_TAGS = Set.of("jsp:include", "c:import");
    private static final Set<String> KEEP_IN_TEXT_PREFIXES = Set.of("c", "sec", "form", "tiles", "spring", "fmt", "fn",
            "ui", "jsp");

    private JspMasker() {
    }

    public static Masked mask(String src, Set<String> contextPathExprs) {
        List<Token> tokens = JspLexer.tokenize(src);
        char[] out = src.toCharArray();
        Set<String> ctxExprs = new LinkedHashSet<>();
        for (String e : contextPathExprs) {
            ctxExprs.add(elKey(e));
        }
        ctxExprs.add("pageContext.request.contextPath");
        ctxExprs.add("pageContext.servletContext.contextPath");
        Map<String, String> vars = new LinkedHashMap<>();
        List<Include> includes = new ArrayList<>();
        boolean scriptletOut = false;
        int[] lines = lineStarts(src);

        for (Token t : tokens) {
            switch (t.kind()) {
                case COMMENT, DECLARATION -> blank(out, t.start(), t.end());
                case SCRIPTLET -> {
                    if (t.text().contains("out.print") || t.text().contains("out.write")) {
                        scriptletOut = true;
                    }
                    blank(out, t.start(), t.end());
                }
                case DIRECTIVE -> {
                    if (t.text().matches("(?s)<%@\\s*include\\b.*")) {
                        Matcher m = INCLUDE_FILE.matcher(t.text());
                        if (m.find()) {
                            includes.add(new Include(m.group(1), line(lines, t.start()), false));
                        }
                    }
                    blank(out, t.start(), t.end());
                }
                case EXPRESSION, EL -> {
                    String key = t.kind() == Kind.EL ? elKey(t.text()) : t.text().substring(3, t.text().length() - 2).trim();
                    if (ctxExprs.contains(key) || key.toLowerCase(java.util.Locale.ROOT).contains("contextpath")) {
                        contextPath(out, t);
                    } else if (vars.containsKey(key) && vars.get(key).length() <= t.end() - t.start()) {
                        put(out, t.start(), t.end(), vars.get(key)); // ${listUrl} from <c:url var>
                    } else {
                        identifier(out, t.start(), t.end());
                    }
                }
                case TAG_OPEN -> tagOpen(t, out, ctxExprs, vars, includes, lines);
                case TAG_CLOSE -> {
                    if (t.context() != Context.HTML_TEXT || !keepInText(t.name())) {
                        blank(out, t.start(), t.end());
                    }
                }
                default -> {
                }
            }
        }
        Set<String> ctxVars = new LinkedHashSet<>();
        for (String k : ctxExprs) {
            if (k.matches("\\w+")) {
                ctxVars.add(k);
            }
        }
        return new Masked(src, new String(out), includes, ctxVars, scriptletOut);
    }

    private static void tagOpen(Token t, char[] out, Set<String> ctxExprs, Map<String, String> vars,
                                List<Include> includes, int[] lines) {
        String name = t.name();
        Map<String, String> a = t.attrs();
        if (INCLUDE_TAGS.contains(name)) {
            String p = a.getOrDefault("page", a.get("url"));
            if (p != null) {
                includes.add(new Include(stripCtx(p, ctxExprs), line(lines, t.start()), true));
            }
            blank(out, t.start(), t.end());
        } else if (URL_TAGS.contains(name)) {
            String v = stripCtx(a.getOrDefault("value", ""), ctxExprs);
            if (a.containsKey("var")) {
                vars.put(a.get("var"), v);
                blank(out, t.start(), t.end());
            } else if (v.length() <= t.end() - t.start()) {
                put(out, t.start(), t.end(), v);
            } else {
                identifier(out, t.start(), t.end());
            }
        } else if (name.equals("c:set")) {
            String var = a.get("var");
            String value = a.get("value");
            if (var != null && value != null) {
                String key = elKey(value);
                if (ctxExprs.contains(key) || key.endsWith("contextPath")) {
                    ctxExprs.add(var);
                } else if (!value.contains("${")) {
                    vars.put(var, value);
                }
            }
            blank(out, t.start(), t.end());
        } else if (name.startsWith("form:") && t.context() == Context.HTML_TEXT) {
            // kept: jsoup reads <form:input path="..."/> as an element (name = id = path)
        } else if (t.context() == Context.HTML_TEXT && keepInText(name) && !t.selfClosing()) {
            // c:if / c:forEach / sec:authorize ... stay so inner elements can be marked conditional
        } else if (t.context() == Context.HTML_TEXT && t.selfClosing()
                && (name.endsWith(":message") || name.endsWith(":out"))) {
            String text = a.getOrDefault("text", a.getOrDefault("code", a.get("value")));
            if (text != null && !text.contains("${") && text.length() <= t.end() - t.start()) {
                put(out, t.start(), t.end(), text);
            } else {
                blank(out, t.start(), t.end());
            }
        } else if (t.context() == Context.HTML_TEXT && !keepInText(name)) {
            // company tag library: keep as an element (<ui:button id=...>) for element extraction
        } else {
            if (t.context() == Context.HTML_TEXT) {
                blank(out, t.start(), t.end());
            } else {
                identifier(out, t.start(), t.end());
            }
        }
    }

    private static boolean keepInText(String name) {
        int c = name.indexOf(':');
        return c > 0 && KEEP_IN_TEXT_PREFIXES.contains(name.substring(0, c));
    }

    private static void contextPath(char[] out, Token t) {
        if (t.context() == Context.SCRIPT_CODE && t.end() - t.start() >= 2) {
            blank(out, t.start(), t.end());
            out[t.start()] = '"';
            out[t.start() + 1] = '"';
        } else {
            blank(out, t.start(), t.end());
        }
    }

    /** "${ ctx }" → "ctx". */
    static String elKey(String el) {
        Matcher m = EL_BODY.matcher(el.trim());
        return m.find() ? m.group(1).replaceAll("\\s+", "") : el.trim();
    }

    private static String stripCtx(String v, Set<String> ctxExprs) {
        String r = v;
        for (String k : ctxExprs) {
            r = r.replace("${" + k + "}", "");
        }
        return r.replaceAll("\\$\\{[^}]*contextPath}", "").trim();
    }

    private static void blank(char[] out, int s, int e) {
        for (int i = s; i < e && i < out.length; i++) {
            if (out[i] != '\n' && out[i] != '\r') {
                out[i] = ' ';
            }
        }
    }

    private static void identifier(char[] out, int s, int e) {
        blank(out, s, e);
        int k = 0;
        for (int i = s; i < e && i < out.length; i++) {
            if (out[i] == '\n' || out[i] == '\r') {
                break;
            }
            out[i] = k == 1 ? 'E' : '_';
            k++;
        }
    }

    private static void put(char[] out, int s, int e, String v) {
        blank(out, s, e);
        for (int i = 0; i < v.length() && s + i < e; i++) {
            if (out[s + i] == '\n' || out[s + i] == '\r') {
                return;
            }
            out[s + i] = v.charAt(i);
        }
    }

    private static int[] lineStarts(String s) {
        List<Integer> l = new ArrayList<>();
        l.add(0);
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\n') {
                l.add(i + 1);
            }
        }
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    static int line(int[] starts, int pos) {
        int lo = 0;
        int hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= pos) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo + 1;
    }
}
