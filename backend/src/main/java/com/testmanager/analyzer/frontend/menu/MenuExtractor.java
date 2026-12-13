package com.testmanager.analyzer.frontend.menu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import com.testmanager.analyzer.common.JsonUtil;

/**
 * Menu tree taken from screen sources (system_info_manager 6.5, SCREEN_EXTRACT), as rows for {@link MenuRows}:
 * <ul>
 * <li>JSP_LINKS: a left-menu JSP / HTML page. Every {@code <li>} is a menu (name = its first label, URL = its own link:
 * href, {@code <c:url value>}, or onclick location.href), the parent is the enclosing {@code <li>} (UL_NESTING);
 * a page without {@code <li>} gives a flat list of links. Links drawn by {@code <c:forEach>} from data cannot be
 * read from the source: the result says so and the DB query is the way to go.</li>
 * <li>MENU_JSON: a menu configuration file (array of {title|name|label, path|url|to|href, children}).</li>
 * <li>Routes: React router paths (from the React adapter), nested by path prefix.</li>
 * </ul>
 * IDs are made up (M001 …) in source order; a person corrects the result before it is stored.
 */
public final class MenuExtractor {

    private static final Pattern LOCATION = Pattern.compile("location(?:\\.href)?\\s*=\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern CURL = Pattern.compile("<c:url[^>]*value\\s*=\\s*['\"]([^'\"]+)['\"]", Pattern.CASE_INSENSITIVE);
    private static final Pattern EL = Pattern.compile("\\$\\{[^}]*}");
    private static final Pattern MENU_LOOP = Pattern.compile("<c:forEach[^>]*items\\s*=\\s*['\"]\\$\\{[^}]*menu[^}]*}", Pattern.CASE_INSENSITIVE);

    private MenuExtractor() {
    }

    /** Rows plus what could not be read (dynamic links, files without links). */
    public record Result(List<Map<String, String>> rows, List<String> problems, boolean dynamic) {
    }

    // ------------------------------------------------------------ JSP / HTML links

    public static Result jspLinks(String text, String ref, String urlAttr, String idPrefix) {
        List<String> problems = new ArrayList<>();
        // JSP tags in attribute values (<c:url .../>) confuse the HTML parser: turn them into their value first
        String html = CURL.matcher(text).replaceAll(r -> Matcher.quoteReplacement(r.group(1)) + "\" data-x=\"");
        html = html.replaceAll("<%--[\\s\\S]*?--%>", "").replaceAll("<%[\\s\\S]*?%>", "");
        Document doc = Jsoup.parse(html);
        // a menu loop over data, also when it writes the links from a <script> block (jQuery append)
        boolean dynamic = MENU_LOOP.matcher(text).find();
        for (Element loop : doc.getElementsByTag("c:forEach")) {
            for (Element a : loop.getElementsByTag("a")) {
                if (EL.matcher(a.attr(urlAttr) + a.attr("onclick") + a.text()).find()) {
                    dynamic = true;
                }
            }
        }
        if (dynamic) {
            problems.add(ref + ": 메뉴를 <c:forEach>로 데이터에서 그립니다 - 소스에서 메뉴를 읽을 수 없으니 DB 조회(DB_QUERY)를 쓰세요");
        }
        List<Map<String, String>> rows = new ArrayList<>();
        Map<Element, String> ids = new LinkedHashMap<>();
        List<Element> items = doc.getElementsByTag("li");
        if (items.isEmpty()) {
            for (Element a : doc.getElementsByTag("a")) {
                String url = url(a, urlAttr);
                String name = a.text().strip();
                if (url != null && !name.isEmpty() && !EL.matcher(url + name).find()) {
                    rows.add(row(idPrefix, rows.size() + 1, null, name, url, 1, ref));
                }
            }
        } else {
            for (Element li : items) {
                String name = label(li);
                if (name.isEmpty() || EL.matcher(name).find()) {
                    continue;
                }
                Element a = ownLink(li);
                String url = a == null ? null : url(a, urlAttr);
                if (url != null && EL.matcher(url).find()) {
                    continue;
                }
                String parent = null;
                int level = 1;
                for (Element p = li.parent(); p != null; p = p.parent()) {
                    if ("li".equals(p.tagName()) && ids.containsKey(p)) {
                        if (parent == null) {
                            parent = ids.get(p);
                        }
                        level++;
                    }
                }
                Map<String, String> r = row(idPrefix, rows.size() + 1, parent, name, url, level, ref);
                ids.put(li, r.get("MENU_ID"));
                rows.add(r);
            }
        }
        if (rows.isEmpty() && !dynamic) {
            problems.add(ref + ": 메뉴 링크(<li>, <a href>)를 찾지 못했습니다");
        }
        return new Result(rows, problems, dynamic);
    }

    /** Label of a menu item: its link text, else the first label-like child, else its own text. */
    static String label(Element li) {
        Element a = ownLink(li);
        if (a != null && !a.text().isBlank()) {
            return a.text().strip();
        }
        for (Element c : li.children()) {
            if (List.of("span", "strong", "b", "p", "div", "button", "em", "label", "h3", "h4").contains(c.tagName())
                    && !c.text().isBlank() && c.getElementsByTag("li").isEmpty()) {
                return c.text().strip();
            }
        }
        return li.ownText().strip();
    }

    /** The link of the item itself (not of a nested sub-menu). */
    static Element ownLink(Element li) {
        for (Element a : li.getElementsByTag("a")) {
            Element p = a.parent();
            while (p != null && p != li && !"li".equals(p.tagName())) {
                p = p.parent();
            }
            if (p == li) {
                return a;
            }
        }
        return null;
    }

    static String url(Element a, String urlAttr) {
        String href = a.attr(urlAttr == null || urlAttr.isBlank() ? "href" : urlAttr).strip();
        if (href.isEmpty() || href.startsWith("#") || href.toLowerCase().startsWith("javascript:")) {
            Matcher m = LOCATION.matcher(a.attr("onclick") + " " + href);
            href = m.find() ? m.group(1) : "";
        }
        if (href.isEmpty()) {
            return null;
        }
        // ${pageContext.request.contextPath}/x.do, ${ctx}/x.do → /x.do
        href = href.replaceFirst("^\\$\\{[^}]*}", "");
        return href.isEmpty() ? null : href;
    }

    // ------------------------------------------------------------ menu configuration JSON

    public static Result menuJson(String json, String ref, String idPrefix) {
        List<Map<String, String>> rows = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        Object root;
        try {
            String t = json.strip();
            root = t.startsWith("[") ? JsonUtil.toList(t) : JsonUtil.toMap(t);
        } catch (RuntimeException e) {
            return new Result(rows, List.of(ref + ": JSON이 아닙니다 (" + e.getMessage() + ")"), false);
        }
        if (root instanceof Map<?, ?> m) {
            Object items = m.get("menus") != null ? m.get("menus") : m.get("items") != null ? m.get("items") : m.get("children");
            root = items;
        }
        if (!(root instanceof List<?> list)) {
            return new Result(rows, List.of(ref + ": 메뉴 배열(또는 menus/items 배열)이 없습니다"), false);
        }
        walk(list, null, 1, rows, idPrefix, ref);
        if (rows.isEmpty()) {
            problems.add(ref + ": 메뉴 항목(title/name/label)이 없습니다");
        }
        return new Result(rows, problems, false);
    }

    private static void walk(List<?> list, String parent, int level, List<Map<String, String>> rows, String idPrefix, String ref) {
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> m)) {
                continue;
            }
            String name = first(m, "title", "name", "label", "text", "menuName");
            if (name == null) {
                continue;
            }
            String url = first(m, "path", "url", "to", "href", "link");
            String id = first(m, "id", "key", "menuId");
            Map<String, String> r = row(idPrefix, rows.size() + 1, parent, name, url, level, ref);
            if (id != null) {
                r.put("MENU_ID", id);
            }
            rows.add(r);
            Object children = m.get("children") != null ? m.get("children") : m.get("items") != null ? m.get("items") : m.get("subMenus");
            if (children instanceof List<?> c) {
                walk(c, r.get("MENU_ID"), level + 1, rows, idPrefix, ref);
            }
        }
    }

    private static String first(Map<?, ?> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v != null && !String.valueOf(v).isBlank() && !(v instanceof Map) && !(v instanceof List)) {
                return String.valueOf(v).strip();
            }
        }
        return null;
    }

    // ------------------------------------------------------------ router paths

    /** routes: [path, name] pairs; nesting by the longest route that is a path prefix. */
    public static Result routes(List<String[]> routes, String ref, String idPrefix) {
        List<String[]> sorted = routes.stream().filter(r -> r[0] != null && !r[0].isBlank() && !r[0].contains("*"))
                .sorted((a, b) -> a[0].compareTo(b[0])).toList();
        List<Map<String, String>> rows = new ArrayList<>();
        Map<String, String> idByPath = new LinkedHashMap<>();
        for (String[] r : sorted) {
            String path = r[0].strip();
            if (idByPath.containsKey(path)) {
                continue;
            }
            String parent = null;
            int level = 1;
            for (Map.Entry<String, String> e : idByPath.entrySet()) {
                String p = e.getKey().endsWith("/") ? e.getKey() : e.getKey() + "/";
                if (!e.getKey().equals("/") && path.startsWith(p)) {
                    parent = e.getValue();
                    level = (int) p.chars().filter(c -> c == '/').count();
                }
            }
            String name = r.length > 1 && r[1] != null && !r[1].isBlank() ? r[1] : path;
            Map<String, String> row = row(idPrefix, rows.size() + 1, parent, name, path, Math.max(1, level), ref);
            idByPath.put(path, row.get("MENU_ID"));
            rows.add(row);
        }
        return new Result(rows, rows.isEmpty() ? List.of(ref + ": 라우트를 찾지 못했습니다") : List.of(), false);
    }

    private static Map<String, String> row(String idPrefix, int no, String parent, String name, String url, int level, String ref) {
        Map<String, String> r = new LinkedHashMap<>();
        r.put("MENU_ID", String.format("%s%03d", idPrefix == null ? "M" : idPrefix, no));
        r.put("PARENT_MENU_ID", parent);
        r.put("MENU_NAME", name.length() > 200 ? name.substring(0, 200) : name);
        r.put("ENTRY_URL", url);
        r.put("SORT_ORDER", String.valueOf(no));
        r.put("MENU_LEVEL", String.valueOf(level));
        r.put("USE_YN", "Y");
        r.put("__REF", ref);
        return r;
    }
}
