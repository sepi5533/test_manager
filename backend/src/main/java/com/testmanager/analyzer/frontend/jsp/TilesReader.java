package com.testmanager.analyzer.frontend.jsp;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Apache Tiles definitions (design 5.1): definition name (may contain * / {1}) → body JSP, and the
 * template / header / footer JSPs, which are layout fragments (LAYOUT_YN=Y).
 */
public final class TilesReader {

    /** Tiles definitions of one project. */
    public record Tiles(Map<String, String> bodies, Set<String> layouts) {
    }

    private static final Pattern DEFINITION = Pattern.compile(
            "<definition\\b([^>]*?)(/>|>(.*?)</definition>)", Pattern.DOTALL);
    private static final Pattern PUT = Pattern.compile("<put-attribute\\b([^>]*?)/?>", Pattern.DOTALL);
    private static final Set<String> BODY_NAMES = Set.of("body", "content", "contents", "main");

    private TilesReader() {
    }

    public static boolean isTiles(String xml) {
        return xml.contains("<tiles-definitions");
    }

    public static Tiles read(Iterable<String> xmls) {
        Map<String, String> template = new LinkedHashMap<>();
        Map<String, String> parent = new LinkedHashMap<>();
        Map<String, String> body = new LinkedHashMap<>();
        Set<String> layouts = new LinkedHashSet<>();
        for (String xml : xmls) {
            Matcher d = DEFINITION.matcher(xml);
            while (d.find()) {
                Map<String, String> a = JspLexer.attrs("<x " + d.group(1) + ">");
                String name = a.get("name");
                if (name == null) {
                    continue;
                }
                if (a.containsKey("template")) {
                    template.put(name, a.get("template"));
                    layouts.add(a.get("template"));
                }
                if (a.containsKey("extends")) {
                    parent.put(name, a.get("extends"));
                }
                if (d.group(3) != null) {
                    Matcher p = PUT.matcher(d.group(3));
                    while (p.find()) {
                        Map<String, String> pa = JspLexer.attrs("<x " + p.group(1) + ">");
                        String an = pa.getOrDefault("name", "").toLowerCase();
                        String v = pa.get("value");
                        if (v == null || !v.endsWith(".jsp")) {
                            continue;
                        }
                        if (BODY_NAMES.contains(an)) {
                            body.put(name, v);
                        } else if (!v.contains("{")) {
                            layouts.add(v);
                        }
                    }
                }
            }
        }
        // a definition without its own body inherits nothing useful; keep only body definitions
        Map<String, String> bodies = new LinkedHashMap<>();
        body.forEach(bodies::put);
        return new Tiles(bodies, layouts);
    }

    /** Body JSP for a view name, or null. "cosy/*" + "/WEB-INF/jsp/cosy/{1}.jsp" style wildcards. */
    public static String resolve(Map<String, String> bodies, String viewName) {
        String exact = bodies.get(viewName);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, String> e : bodies.entrySet()) {
            String def = e.getKey();
            if (!def.contains("*")) {
                continue;
            }
            // Tiles wildcards: "**" spans path segments, "*" stays inside one segment
            StringBuilder re = new StringBuilder();
            int i = 0;
            int lit = 0;
            while (i < def.length()) {
                if (def.charAt(i) == '*') {
                    re.append(Pattern.quote(def.substring(lit, i)));
                    boolean deep = i + 1 < def.length() && def.charAt(i + 1) == '*';
                    re.append(deep ? "(.+)" : "([^/]+)");
                    i += deep ? 2 : 1;
                    lit = i;
                } else {
                    i++;
                }
            }
            re.append(Pattern.quote(def.substring(lit)));
            Matcher m = Pattern.compile(re.toString()).matcher(viewName);
            if (m.matches()) {
                String v = e.getValue();
                for (int g = 1; g <= m.groupCount(); g++) {
                    v = v.replace("{" + g + "}", m.group(g));
                }
                return v;
            }
        }
        return null;
    }
}
