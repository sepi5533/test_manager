package com.testmanager.analyzer.frontend.link;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;

/**
 * Menu → screen set (표1, design 9.3): entry URL → handler → view (or route) gives the entry screen;
 * relations are followed breadth first. INCLUDE/POPUP/MODAL always expand; NAVIGATE/REDIRECT go
 * URL → handler → view. Reaching another menu's entry screen records LINK_MENU and stops there
 * unless {@code expandLinkMenu}; layout screens are skipped; depth is capped.
 */
public class ScreenClosureBuilder {

    /** A controller method the menu reaches. kind: ENTRY / SCREEN / DATA / LOAD. */
    public record ReachedMethod(long methodId, String kind, long fromScreenId, boolean linkMenu) {
    }

    /** Closure of one menu. */
    public record Closure(MenuFact menu, HandlerMatcher.Match entry, List<MenuScreenFact> screens,
                          List<ReachedMethod> methods) {
    }

    private static final List<String> TYPE_ORDER = List.of("L", "R", "V", "P", "I", "X");
    private static final Map<String, Integer> CONF = Map.of("HIGH", 3, "MEDIUM", 2, "LOW", 1);

    private final BackendModel be;
    private final HandlerMatcher matcher;
    private final Map<Long, ScreenFact> screens = new LinkedHashMap<>();
    private final Map<Long, List<ScreenRelFact>> relsFrom = new HashMap<>();
    private final Map<Long, List<ApiCallFact>> callsOf = new HashMap<>();
    private final int maxDepth;
    private final boolean expandLinkMenu;
    private final Map<Long, String> entryScreenMenu = new HashMap<>();

    public ScreenClosureBuilder(BackendModel be, HandlerMatcher matcher, List<ScreenFact> screens,
                                List<ScreenRelFact> rels, List<ApiCallFact> calls, int maxDepth, boolean expandLinkMenu) {
        this.be = be;
        this.matcher = matcher;
        this.maxDepth = maxDepth;
        this.expandLinkMenu = expandLinkMenu;
        screens.forEach(s -> this.screens.put(s.getScreenId(), s));
        rels.forEach(r -> relsFrom.computeIfAbsent(r.getFromScreenId(), k -> new ArrayList<>()).add(r));
        calls.forEach(c -> callsOf.computeIfAbsent(c.getScreenId(), k -> new ArrayList<>()).add(c));
    }

    /** Legacy menu URL (normalized) -> route path, from the app's legacyPaths tables (React migrations). */
    private final Map<String, String> routeAliases = new HashMap<>();

    public void setRouteAliases(Map<String, String> aliases) {
        routeAliases.clear();
        routeAliases.putAll(aliases);
    }

    /** URL a menu is compared with against routes: its legacyPaths target when the app maps the menu URL. */
    private String routeUrl(MenuFact m) {
        String norm = m.getEntryUrlNorm();
        return norm == null ? null : routeAliases.getOrDefault(norm, norm);
    }

    /** Pass 1: entry screens of every menu, so the boundary rule can recognise them. */
    public Map<String, List<Long>> entryScreens(List<MenuFact> menus) {
        Map<String, List<Long>> out = new LinkedHashMap<>();
        for (MenuFact m : menus) {
            List<Long> ids = entryOf(m, entryMatch(m));
            out.put(m.getMenuId(), ids);
            ids.forEach(id -> entryScreenMenu.putIfAbsent(id, m.getMenuId()));
        }
        return out;
    }

    public HandlerMatcher.Match entryMatch(MenuFact m) {
        if (m.getEntryUrlNorm() == null) {
            return HandlerMatcher.Match.unresolved();
        }
        if (isRouteMenu(m)) {
            return new HandlerMatcher.Match("ROUTE", null, null, List.of(), "HIGH");
        }
        return matcher.match(m.getEntryUrlNorm(), "GET");
    }

    /** Pass 2: the closure of one menu. */
    public Closure build(MenuFact menu) {
        HandlerMatcher.Match entry = entryMatch(menu);
        List<ReachedMethod> methods = new ArrayList<>();
        Map<Long, MenuScreenFact> rows = new LinkedHashMap<>();
        if ("MATCHED".equals(entry.status())) {
            methods.add(new ReachedMethod(entry.methodId(), "ENTRY", 0, false));
        }
        List<Long> entryIds = entryOf(menu, entry);
        record Node(long screenId, int depth, List<Long> path, String conf) {
        }
        Deque<Node> queue = new ArrayDeque<>();
        for (Long id : entryIds) {
            ScreenFact s = screens.get(id);
            if (s == null || s.isLayout()) {
                continue;
            }
            rows.put(id, row(menu, id, "ENTRY", 0, List.of(), entry.confidence() == null ? "HIGH" : entry.confidence()));
            queue.add(new Node(id, 0, List.of(), rows.get(id).getConfidence()));
        }
        while (!queue.isEmpty()) {
            Node n = queue.poll();
            for (ApiCallFact c : callsOf.getOrDefault(n.screenId, List.of())) {
                if (!"SCREEN".equals(c.getPurpose()) && "MATCHED".equals(c.getMatchStatus())) {
                    methods.add(new ReachedMethod(c.getTargetMethodId(), c.isOnLoad() ? "LOAD" : "DATA", n.screenId, false));
                }
            }
            for (ScreenRelFact r : relsFrom.getOrDefault(n.screenId, List.of())) {
                List<Long> targets = new ArrayList<>();
                boolean viaMethod = r.getCall() != null;
                if (viaMethod) {
                    if (r.getViaMethodId() == null) {
                        continue;
                    }
                    targets.addAll(screensOfMethod(r.getViaMethodId(), 0));
                } else if (r.getToScreenId() != null) {
                    targets.add(r.getToScreenId());
                }
                boolean linkMenuOnly = true;
                for (Long t : targets) {
                    ScreenFact ts = screens.get(t);
                    if (ts == null || ts.isLayout()) {
                        continue;
                    }
                    List<Long> path = new ArrayList<>(n.path);
                    path.add(r.getRelId());
                    String conf = min(n.conf, r.getConfidence());
                    String other = entryScreenMenu.get(t);
                    boolean linkMenu = other != null && !other.equals(menu.getMenuId()) && !entryIds.contains(t);
                    if (linkMenu && !expandLinkMenu) {
                        if (!rows.containsKey(t)) {
                            MenuScreenFact row = row(menu, t, "LINK_MENU", n.depth + 1, path, conf);
                            row.setLinkedMenuId(other);
                            rows.put(t, row);
                        }
                        continue;
                    }
                    linkMenuOnly = false;
                    if (rows.containsKey(t) || n.depth + 1 > maxDepth) {
                        continue;
                    }
                    rows.put(t, row(menu, t, reachType(r.getRelType()), n.depth + 1, path, conf));
                    queue.add(new Node(t, n.depth + 1, path, conf));
                }
                if (viaMethod) {
                    methods.add(new ReachedMethod(r.getViaMethodId(), "SCREEN", n.screenId, linkMenuOnly && !targets.isEmpty()));
                }
            }
        }
        List<MenuScreenFact> list = new ArrayList<>(rows.values());
        order(list, entryIds);
        return new Closure(menu, entry, list, methods);
    }

    // ------------------------------------------------------------------ helpers

    private List<Long> entryOf(MenuFact m, HandlerMatcher.Match entry) {
        if ("ROUTE".equals(entry.status())) {
            return bestRouteScreens(screens.values(), routeUrl(m)).stream().map(ScreenFact::getScreenId).toList();
        }
        if (!"MATCHED".equals(entry.status())) {
            return List.of();
        }
        return screensOfMethod(entry.methodId(), 0);
    }

    /** View screens a handler returns; redirect/forward URLs are followed (3 hops). */
    List<Long> screensOfMethod(long methodId, int hop) {
        Set<Long> out = new LinkedHashSet<>();
        for (ViewResolveFact v : be.viewsOf(methodId)) {
            if (("VIEW".equals(v.getResultType()) || "FORWARD".equals(v.getResultType())) && v.getTargetScreenId() != null) {
                out.add(v.getTargetScreenId());
            } else if (("REDIRECT".equals(v.getResultType()) || "FORWARD".equals(v.getResultType()))
                    && v.getTargetUrl() != null && hop < 3) {
                UrlNormalizer.Result u = UrlNormalizer.normalize(v.getTargetUrl(), List.of());
                HandlerMatcher.Match next = matcher.match(u.norm(), "GET");
                if ("MATCHED".equals(next.status()) && next.methodId() != methodId) {
                    out.addAll(screensOfMethod(next.methodId(), hop + 1));
                }
            }
        }
        return new ArrayList<>(out);
    }

    /** Whether the handler reached by a screen relation renders a screen (VIEW/FORWARD/REDIRECT). */
    public boolean rendersScreen(long methodId) {
        return be.viewsOf(methodId).stream().anyMatch(v -> !"BODY".equals(v.getResultType()));
    }

    private boolean isRouteMenu(MenuFact m) {
        String url = routeUrl(m);
        return screens.values().stream().anyMatch(s -> routeScore(s, url) >= 0);
    }

    /** react-router path ("/cosy/restde/:id", "/approvals/:id?", "/files/*") against a URL. */
    public static boolean routeMatches(String route, String url) {
        return routeScore(route, url) >= 0;
    }

    /**
     * How specifically a react-router path matches a URL: -1 no match, else 2 per literal segment and 1 per parameter, so
     * "/approvals/history" (4) beats "/approvals/:id?" (3) for /approvals/history. An optional parameter ":id?" may be
     * absent (/approvals matches "/approvals/:id?"); "*" matches the rest, nothing included.
     */
    public static int routeScore(String route, String url) {
        if (route == null || url == null) {
            return -1;
        }
        StringBuilder re = new StringBuilder();
        int score = 0;
        for (String seg : route.split("/")) {
            if (seg.isEmpty()) {
                continue;
            }
            if (seg.startsWith(":")) {
                re.append(seg.endsWith("?") ? "(?:/[^/]+)?" : "/[^/]+");
                score += 1;
            } else if (seg.equals("*")) {
                re.append("(?:/.*)?");
            } else {
                re.append('/').append(java.util.regex.Pattern.quote(seg));
                score += 2;
            }
        }
        String r = re.isEmpty() ? "/" : re.toString();
        String u = url.length() > 1 && url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        return u.matches(r) || (re.isEmpty() && u.isEmpty()) ? score : -1;
    }

    /** The best score of any of the screen's routes, -1 when none matches. */
    public static int routeScore(ScreenFact s, String url) {
        int best = -1;
        for (String r : s.routes()) {
            best = Math.max(best, routeScore(r, url));
        }
        return best;
    }

    /** The screens whose routes match the URL most specifically (several only on a tie). */
    public static List<ScreenFact> bestRouteScreens(java.util.Collection<ScreenFact> screens, String url) {
        int best = -1;
        List<ScreenFact> out = new ArrayList<>();
        for (ScreenFact s : screens) {
            int sc = routeScore(s, url);
            if (sc < 0 || sc < best) {
                continue;
            }
            if (sc > best) {
                best = sc;
                out.clear();
            }
            out.add(s);
        }
        return out;
    }

    private static MenuScreenFact row(MenuFact menu, long screenId, String reach, int depth, List<Long> path, String conf) {
        MenuScreenFact f = new MenuScreenFact();
        f.setMenuId(menu.getMenuId());
        f.setScreenId(screenId);
        f.setReachType(reach);
        f.setDepth(depth);
        f.setPathJson(path.isEmpty() ? null : JsonUtil.toJson(path));
        f.setConfidence(conf == null ? "LOW" : conf);
        f.setMapSource("STATIC");
        return f;
    }

    private static String reachType(String relType) {
        return switch (relType) {
            case "INCLUDE" -> "INCLUDE";
            case "POPUP" -> "POPUP";
            case "MODAL" -> "MODAL";
            default -> "NAVIGATE";
        };
    }

    private static String min(String a, String b) {
        int x = CONF.getOrDefault(a == null ? "LOW" : a, 1);
        int y = CONF.getOrDefault(b == null ? "LOW" : b, 1);
        return x <= y ? (a == null ? "LOW" : a) : b;
    }

    /** Entry folder first, then folders by first appearance; inside a folder L,R,V,P,I,X then file name. */
    private void order(List<MenuScreenFact> rows, List<Long> entryIds) {
        Map<String, Integer> folderRank = new LinkedHashMap<>();
        for (Long id : entryIds) {
            ScreenFact s = screens.get(id);
            if (s != null) {
                folderRank.putIfAbsent(folder(s), folderRank.size());
            }
        }
        for (MenuScreenFact r : rows) {
            folderRank.putIfAbsent(folder(screens.get(r.getScreenId())), folderRank.size());
        }
        rows.sort(Comparator.<MenuScreenFact>comparingInt(r -> folderRank.get(folder(screens.get(r.getScreenId()))))
                .thenComparingInt(r -> TYPE_ORDER.indexOf(type(screens.get(r.getScreenId()))))
                .thenComparing(r -> screens.get(r.getScreenId()).getFileName()));
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setDisplayOrder(i + 1);
        }
    }

    private static String folder(ScreenFact s) {
        return s == null || s.getFolderPath() == null ? "" : s.getFolderPath();
    }

    private static String type(ScreenFact s) {
        return s == null || !TYPE_ORDER.contains(s.getScreenType()) ? "X" : s.getScreenType();
    }
}
