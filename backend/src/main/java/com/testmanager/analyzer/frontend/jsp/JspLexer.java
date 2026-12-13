package com.testmanager.analyzer.frontend.jsp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the JSP constructs of a page and the client-side context each one sits in (design 5.4).
 * The context decides how {@link JspMasker} replaces it: inside a JavaScript string, in JavaScript
 * code, inside an HTML tag (attribute values) or in HTML text.
 */
public final class JspLexer {

    public enum Kind { COMMENT, DECLARATION, SCRIPTLET, EXPRESSION, DIRECTIVE, EL, TAG_OPEN, TAG_CLOSE }

    public enum Context { HTML_TEXT, HTML_TAG, SCRIPT_CODE, SCRIPT_STRING }

    /**
     * One construct. For tags, {@code name} is "prefix:name" and {@code attrs} holds the attributes;
     * {@code selfClosing} marks &lt;x:y/&gt;.
     */
    public record Token(Kind kind, int start, int end, String text, Context context, String name,
                        Map<String, String> attrs, boolean selfClosing) {
    }

    private static final Pattern TAG_NAME = Pattern.compile("</?([A-Za-z][\\w\\-]*):([A-Za-z][\\w\\-]*)");
    private static final Pattern ATTR = Pattern.compile("([\\w\\-:]+)\\s*=\\s*(\"([^\"]*)\"|'([^']*)')");

    private JspLexer() {
    }

    public static List<Token> tokenize(String s) {
        List<Token> out = new ArrayList<>();
        int n = s.length();
        // client-side state
        boolean inTag = false;
        boolean scriptTag = false;
        boolean inScript = false;
        boolean htmlComment = false;
        char tagQuote = 0;
        char jsQuote = 0;          // ' " ` while inside a JS string
        boolean lineComment = false;
        boolean blockComment = false;
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            // ---- JSP constructs (processed in every client context)
            if (c == '<' && s.startsWith("<%", i)) {
                Kind k;
                int end;
                if (s.startsWith("<%--", i)) {
                    k = Kind.COMMENT;
                    end = find(s, "--%>", i + 4, 4);
                } else {
                    k = s.startsWith("<%@", i) ? Kind.DIRECTIVE : s.startsWith("<%!", i) ? Kind.DECLARATION
                            : s.startsWith("<%=", i) ? Kind.EXPRESSION : Kind.SCRIPTLET;
                    end = find(s, "%>", i + 2, 2);
                }
                out.add(new Token(k, i, end, s.substring(i, end),
                        ctx(inScript, jsQuote, inTag), null, Map.of(), false));
                i = end;
                continue;
            }
            if ((c == '$' || c == '#') && i + 1 < n && s.charAt(i + 1) == '{' && (i == 0 || s.charAt(i - 1) != '\\')
                    && !(c == '#' && inScript && jsQuote == 0)) {
                int end = elEnd(s, i + 2);
                if (end > 0) {
                    out.add(new Token(Kind.EL, i, end, s.substring(i, end), ctx(inScript, jsQuote, inTag), null,
                            Map.of(), false));
                    i = end;
                    continue;
                }
            }
            if (c == '<' && i + 2 < n) {
                Matcher m = TAG_NAME.matcher(s).region(i, Math.min(n, i + 80));
                if (m.lookingAt()) {
                    int end = tagEnd(s, i + 1);
                    String text = s.substring(i, end);
                    boolean close = text.startsWith("</");
                    boolean self = text.endsWith("/>");
                    String name = (m.group(1) + ":" + m.group(2)).toLowerCase(Locale.ROOT);
                    out.add(new Token(close ? Kind.TAG_CLOSE : Kind.TAG_OPEN, i, end, text,
                            ctx(inScript, jsQuote, inTag), name, close ? Map.of() : attrs(text), self));
                    i = end;
                    continue;
                }
            }
            // ---- client-side state machine
            if (inScript) {
                if (lineComment) {
                    if (c == '\n') {
                        lineComment = false;
                    }
                } else if (blockComment) {
                    if (c == '*' && i + 1 < n && s.charAt(i + 1) == '/') {
                        blockComment = false;
                        i++;
                    }
                } else if (jsQuote != 0) {
                    if (c == '\\') {
                        i++;
                    } else if (c == jsQuote || (c == '\n' && jsQuote != '`')) {
                        jsQuote = 0;
                    }
                } else if (c == '\'' || c == '"' || c == '`') {
                    jsQuote = c;
                } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                    lineComment = true;
                    i++;
                } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                    blockComment = true;
                    i++;
                } else if (c == '<' && s.regionMatches(true, i, "</script", 0, 8)) {
                    inScript = false;
                    inTag = true;
                    scriptTag = false;
                    tagQuote = 0;
                }
            } else if (htmlComment) {
                if (s.startsWith("-->", i)) {
                    htmlComment = false;
                    i += 2;
                }
            } else if (inTag) {
                if (tagQuote != 0) {
                    if (c == tagQuote) {
                        tagQuote = 0;
                    }
                } else if (c == '"' || c == '\'') {
                    tagQuote = c;
                } else if (c == '>') {
                    inTag = false;
                    if (scriptTag && !(i > 0 && s.charAt(i - 1) == '/')) {
                        inScript = true;
                        jsQuote = 0;
                        lineComment = false;
                        blockComment = false;
                    }
                    scriptTag = false;
                }
            } else if (c == '<') {
                if (s.startsWith("<!--", i)) {
                    htmlComment = true;
                    i += 3;
                } else if (i + 1 < n && (Character.isLetter(s.charAt(i + 1)) || s.charAt(i + 1) == '/')) {
                    inTag = true;
                    tagQuote = 0;
                    scriptTag = s.regionMatches(true, i, "<script", 0, 7)
                            && (i + 7 >= n || !Character.isLetterOrDigit(s.charAt(i + 7)));
                }
            }
            i++;
        }
        return out;
    }

    private static Context ctx(boolean inScript, char jsQuote, boolean inTag) {
        if (inScript) {
            return jsQuote != 0 ? Context.SCRIPT_STRING : Context.SCRIPT_CODE;
        }
        return inTag ? Context.HTML_TAG : Context.HTML_TEXT;
    }

    private static int find(String s, String end, int from, int len) {
        int k = s.indexOf(end, from);
        return k < 0 ? s.length() : k + len;
    }

    /** End (exclusive) of an EL expression starting after "${", honoring quotes and nested braces. */
    private static int elEnd(String s, int from) {
        int depth = 1;
        char q = 0;
        for (int i = from; i < s.length() && i < from + 2000; i++) {
            char c = s.charAt(i);
            if (q != 0) {
                if (c == q) {
                    q = 0;
                }
            } else if (c == '\'' || c == '"') {
                q = c;
            } else if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return i + 1;
            } else if (c == '\n' && depth == 1 && i - from > 300) {
                return -1;
            }
        }
        return -1;
    }

    /** End (exclusive) of a tag, honoring quoted attribute values (which may hold '&gt;'). */
    private static int tagEnd(String s, int from) {
        char q = 0;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (q != 0) {
                if (c == q) {
                    q = 0;
                }
            } else if (c == '"' || c == '\'') {
                q = c;
            } else if (c == '>') {
                return i + 1;
            }
        }
        return s.length();
    }

    static Map<String, String> attrs(String tag) {
        Map<String, String> m = new LinkedHashMap<>();
        Matcher a = ATTR.matcher(tag);
        while (a.find()) {
            m.put(a.group(1).toLowerCase(Locale.ROOT), a.group(3) != null ? a.group(3) : a.group(4));
        }
        return m;
    }
}
