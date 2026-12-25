package com.testmanager.analyzer.exec.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Where the browser runner goes for a TC (step5 12.1 OPEN_MENU): the menu's entry URL from the screen analysis
 * (TB_FE_MENU.ENTRY_URL), the URL of the screen the steps act on, and the element locators of that screen.
 * <ul>
 * <li>screen URL: the handler whose view is the screen (TB_FE_VIEW_RESOLVE), else the handler of the menu's module whose
 * last path segment ends the view name ({@code .../CpclSatAplcntModify} → {@code /cpcl/sataplcnt/modify.do});</li>
 * <li>elements: name / id → locators of TB_FE_ELEMENT for that screen.</li>
 * </ul>
 * Read only; everything is optional – a missing value leaves the step to report what it could not find.
 */
@Slf4j
@Component
public class UiTargetResolver {

    private final ExecStore store;

    public UiTargetResolver(ExecStore store) {
        this.store = store;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> resolve(String project, Map<String, Object> spec) {
        Map<String, Object> out = new LinkedHashMap<>();
        try {
            List<Map<String, Object>> steps = spec.get("steps") instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
            String menuId = str(spec.get("menuId"));
            String screenKey = null;
            for (Map<String, Object> s : steps) {
                Map<String, Object> t = s.get("target") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
                if ("OPEN_MENU".equals(s.get("action")) && t.get("menuId") != null) {
                    menuId = str(t.get("menuId"));
                }
                if (screenKey == null && ("UI_ACTION".equals(s.get("action")) || "UI_INPUT".equals(s.get("action"))) && s.get("screenKey") != null) {
                    screenKey = str(s.get("screenKey"));
                }
            }
            if (screenKey == null) {
                screenKey = str(spec.get("startScreenKey"));
            }
            NamedParameterJdbcTemplate j = store.jdbc();
            String entry = null;
            if (menuId != null) {
                // React: the route the app maps the legacy menu URL to (OPEN_ROUTE); opening the .do URL itself shows "page not found"
                entry = first(j.queryForList("SELECT NVL(m.OPEN_ROUTE, m.ENTRY_URL) FROM TB_FE_MENU m JOIN TB_ANALYSIS_RUN r ON r.RUN_ID = m.RUN_ID "
                        + "WHERE r.PROJECT_CODE = :p AND m.MENU_ID = :id AND m.ENTRY_URL IS NOT NULL ORDER BY m.RUN_ID DESC FETCH FIRST 1 ROWS ONLY",
                        Map.of("p", project, "id", menuId), String.class));
            }
            out.put("menuId", menuId);
            out.put("entryUrl", entry);
            out.put("screenKey", screenKey);
            if (screenKey == null) {
                return out;
            }
            List<Map<String, Object>> sc = j.queryForList("SELECT s.SCREEN_ID AS \"screenId\", s.VIEW_NAME AS \"viewName\" FROM TB_FE_SCREEN s "
                    + "JOIN TB_ANALYSIS_RUN r ON r.RUN_ID = s.RUN_ID WHERE r.PROJECT_CODE = :p AND s.SCREEN_KEY = :k ORDER BY s.RUN_ID DESC "
                    + "FETCH FIRST 1 ROWS ONLY", Map.of("p", project, "k", screenKey));
            String view = sc.isEmpty() ? null : str(sc.get(0).get("viewName"));
            if (view == null && screenKey.startsWith("JSP:")) {
                view = screenKey.substring(4);
            }
            String screenUrl = view == null ? null : screenUrl(j, project, view, entry);
            if (screenUrl != null && (entry == null || !same(screenUrl, entry))) {
                out.put("screenUrl", screenUrl);
            }
            if (!sc.isEmpty()) {
                Map<String, Object> elements = new LinkedHashMap<>();
                for (Map<String, Object> e : j.queryForList("SELECT NAME_ATTR AS \"name\", HTML_ID AS \"id\", LOCATOR AS \"locator\" FROM TB_FE_ELEMENT "
                        + "WHERE SCREEN_ID = :s", Map.of("s", sc.get(0).get("screenId")))) {
                    String name = str(e.get("name"));
                    String id = str(e.get("id"));
                    Set<String> locs = new LinkedHashSet<>();
                    if (e.get("locator") != null) {
                        locs.add(str(e.get("locator")));
                    }
                    if (id != null) {
                        locs.add("#" + id);
                    }
                    if (name != null) {
                        locs.add("[name='" + name + "']");
                    }
                    for (String k : new String[] {name, id}) {
                        if (k != null && !locs.isEmpty()) {
                            ((List<String>) elements.computeIfAbsent(k, x -> new ArrayList<String>())).addAll(locs);
                        }
                    }
                }
                out.put("elements", elements);
            }
        } catch (RuntimeException e) {
            log.warn("ui targets of {} not resolved: {}", spec.get("tcId"), e.toString());
            out.put("error", e.getMessage());
        }
        return out;
    }

    private static String screenUrl(NamedParameterJdbcTemplate j, String project, String view, String entry) {
        String byView = first(j.queryForList("SELECT m.URL_PATH FROM TB_FE_VIEW_RESOLVE v JOIN TB_SRC_METHOD m ON m.METHOD_ID = v.METHOD_ID "
                + "JOIN TB_ANALYSIS_RUN r ON r.RUN_ID = m.RUN_ID WHERE r.PROJECT_CODE = :p AND v.VIEW_NAME = :v AND v.RESULT_TYPE = 'VIEW' "
                + "AND m.URL_PATH IS NOT NULL AND (m.HTTP_METHOD IS NULL OR m.HTTP_METHOD LIKE '%GET%' OR m.HTTP_METHOD = 'ANY') "
                + "ORDER BY m.RUN_ID DESC FETCH FIRST 1 ROWS ONLY", Map.of("p", project, "v", view), String.class));
        if (byView != null) {
            return byView.split(",")[0].strip();
        }
        if (entry == null || !entry.contains("/")) {
            return null;
        }
        String dir = entry.substring(0, entry.lastIndexOf('/') + 1);
        String name = (view.contains("/") ? view.substring(view.lastIndexOf('/') + 1) : view).toLowerCase(Locale.ROOT);
        String best = null;
        int bestLen = 0;
        for (String u : j.queryForList("SELECT DISTINCT m.URL_PATH FROM TB_SRC_METHOD m JOIN TB_ANALYSIS_RUN r ON r.RUN_ID = m.RUN_ID "
                + "WHERE r.PROJECT_CODE = :p AND m.URL_PATH LIKE :d", Map.of("p", project, "d", dir + "%"), String.class)) {
            for (String one : u.split(",")) {
                String url = one.strip();
                if (!url.startsWith(dir) || url.substring(dir.length()).contains("/")) {
                    continue;
                }
                String seg = url.substring(dir.length()).replaceAll("\\.[A-Za-z]+$", "").toLowerCase(Locale.ROOT);
                if (seg.length() >= 3 && name.endsWith(seg) && seg.length() > bestLen) {
                    best = url;
                    bestLen = seg.length();
                }
            }
        }
        return best;
    }

    private static boolean same(String a, String b) {
        return a.split("\\?")[0].equalsIgnoreCase(b.split("\\?")[0]);
    }

    private static String first(List<String> l) {
        return l.isEmpty() ? null : l.get(0);
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
