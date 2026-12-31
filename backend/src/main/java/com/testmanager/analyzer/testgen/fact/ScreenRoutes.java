package com.testmanager.analyzer.testgen.fact;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compares request addresses with the routes of a single-page app: which menu a shared API belongs to
 * ({@code /api/v1/approvals/{id}} → menu {@code /approvals}) and which address opens the detail screen that sends the
 * request ({@code /approvals/:id?} → {@code /approvals/{id}}).
 */
public final class ScreenRoutes {

    private static final Pattern VAR = Pattern.compile("^\\{([A-Za-z_][A-Za-z0-9_]*)(?::.*)?}$");

    private ScreenRoutes() {
    }

    /**
     * How well a menu route fits a request address: the leading path words they share, fewer extra words first.
     * 0 when nothing is shared or the menu has no route.
     */
    public static int score(String apiUrl, String route) {
        if (apiUrl == null || route == null) {
            return 0;
        }
        List<String> api = segments(apiUrl);
        List<String> menu = segments(route);
        int common = 0;
        while (common < api.size() && common < menu.size() && !variable(menu.get(common)) && api.get(common).equalsIgnoreCase(menu.get(common))) {
            common++;
        }
        return common == 0 ? 0 : Math.max(1, common * 100 - (menu.size() - common));
    }

    /** True when the address carries a path variable, i.e. the request is about one record. */
    public static boolean hasPathVariable(String apiUrl) {
        return apiUrl != null && segments(apiUrl).stream().anyMatch(ScreenRoutes::variable);
    }

    /**
     * The address of the detail screen with the API's own variable names, null when no route can be filled from the
     * request: the route must start with the same words and take its variables from the request address.
     */
    public static String detailRoute(String apiUrl, List<String> routes) {
        if (apiUrl == null || routes == null) {
            return null;
        }
        List<String> api = segments(apiUrl);
        List<String> vars = new ArrayList<>();
        int apiHead = -1;
        for (int i = 0; i < api.size(); i++) {
            Matcher m = VAR.matcher(api.get(i));
            if (m.matches()) {
                vars.add(m.group(1));
                apiHead = apiHead < 0 ? i : apiHead;
            }
        }
        if (vars.isEmpty()) {
            return null;
        }
        for (String route : routes) {
            String r = fill(segments(route), api.subList(0, apiHead), vars);
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    private static String fill(List<String> route, List<String> head, List<String> vars) {
        if (route.size() <= head.size()) {
            return null;
        }
        for (int i = 0; i < head.size(); i++) {
            if (!head.get(i).equalsIgnoreCase(route.get(i))) {
                return null;
            }
        }
        List<String> params = route.subList(head.size(), route.size());
        if (params.stream().anyMatch(p -> !p.startsWith(":"))) {
            return null; // …/:id/edit, …/new: another screen
        }
        StringBuilder sb = new StringBuilder();
        route.subList(0, head.size()).forEach(s -> sb.append('/').append(s));
        for (String p : params) {
            String name = p.substring(1).replaceAll("[?*+]$", "");
            String var = params.size() == 1 && vars.size() == 1 ? vars.get(0) : vars.contains(name) ? name : null;
            if (var == null) {
                return null;
            }
            sb.append("/{").append(var).append('}');
        }
        return sb.toString();
    }

    private static boolean variable(String segment) {
        return segment.startsWith(":") || segment.startsWith("{");
    }

    /** Path words without the API prefix (/api, /v1); the first of comma-separated addresses. */
    private static List<String> segments(String url) {
        List<String> out = new ArrayList<>();
        for (String s : url.split(",")[0].strip().split("/")) {
            String w = s.startsWith(":") || s.startsWith("{") ? s : s.split("\\?")[0];
            if (w.isEmpty() || out.isEmpty() && (w.toLowerCase(Locale.ROOT).equals("api") || w.matches("[vV]\\d+"))) {
                continue;
            }
            out.add(w);
        }
        return out;
    }
}
