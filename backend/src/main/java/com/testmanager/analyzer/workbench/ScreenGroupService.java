package com.testmanager.analyzer.workbench;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * Business screen grouping of a frontend RUN (TB_FE_SCREEN_GROUP / _MEMBER, TB_FE_SCREEN.SCREEN_GROUP_ID).
 *
 * <p>Every menu with an entry URL is one screen SCR_nnn, numbered in menu-tree order. Its JSPs: the screens the
 * menu reaches (TB_FE_MENU_SCREEN: entry, includes …), the views of the controller its entry URL maps to (list,
 * regist, view of the same GenericController subclass) and what those include or open as popup. A JSP belongs to
 * one group: the menu it is the entry of, else the only menu (or the first menu reaching it through its controller)
 * that reaches it; a JSP reached only through includes/popups of several menus, or by no menu, is a common screen
 * COM_nnn of its own (category COMMON, LAYOUT, ERROR, POPUP, INCLUDE, DEV, ETC). Menus that use a JSP owned
 * elsewhere list it as SHARED.
 */
@Service
public class ScreenGroupService {

    private static final Logger log = LoggerFactory.getLogger(ScreenGroupService.class);

    /** Relations that make the target part of the screen the source belongs to. */
    private static final Set<String> PART_RELS = Set.of("INCLUDE", "POPUP", "MODAL", "IFRAME", "TILES");
    private static final int MAX_DEPTH = 3;
    private static final List<String> CATEGORY_ORDER = List.of("COMMON", "LAYOUT", "ERROR", "INCLUDE", "POPUP", "ETC", "DEV");
    private static final Set<String> DEV_DIRS = Set.of("dev", "sample", "samples", "prototype", "guide", "test", "tests", "example", "examples");

    private final DataSource dataSource;
    private final com.testmanager.analyzer.run.RunSettings runSettings;

    public ScreenGroupService(DataSource dataSource, com.testmanager.analyzer.run.RunSettings runSettings) {
        this.dataSource = dataSource;
        this.runSettings = runSettings;
    }

    /**
     * Settings of the grouping (system_info_manager 부록 A SCREEN_GROUP, 5.2 ORDER_RULE): development folders, ID prefixes,
     * SCR numbering order and the menu type order of TYPE_TREE.
     */
    record Opts(Set<String> devDirs, String menuPrefix, String commonPrefix, String orderRule, List<String> typeOrder) {

        static final Opts DEFAULT = new Opts(DEV_DIRS, "SCR", "COM", "TREE", List.of());

        static Opts of(com.testmanager.analyzer.config.AnalyzerProperties p) {
            if (p == null) {
                return DEFAULT;
            }
            Set<String> dev = new HashSet<>();
            p.getScreenGroup().getDevPaths().forEach(d -> dev.add(d.toLowerCase(Locale.ROOT)));
            Map<String, String> pre = p.getScreenGroup().getPrefixes();
            List<String> types = new ArrayList<>();
            p.getFrontend().getMenu().getMenuTypeLabels().forEach(l -> types.add(l.getName() != null ? l.getName() : l.getCode()));
            String order = p.getFrontend().getMenu().getOrderRule();
            return new Opts(dev, prefix(pre, "MENU", "SCR"), prefix(pre, "COMMON", "COM"), order == null ? "TREE" : order, types);
        }

        private static String prefix(Map<String, String> m, String kind, String def) {
            String v = m == null ? null : m.get(kind);
            return v == null || !v.matches("[A-Za-z0-9]{1,10}") ? def : v;
        }
    }

    record Screen(long id, String filePath, String viewName, String type, boolean common, boolean layout) {
    }

    record Menu(String id, String parentId, String name, String url, int sort, String path) {
    }

    /** Rebuilds the grouping of the RUN with its own settings (snapshot); returns counts. */
    public Map<String, Object> rebuild(long runId) {
        return rebuild(runId, runSettings.of(runId));
    }

    /** Rebuilds the grouping of the RUN with the given (RUN) settings; returns counts. */
    public Map<String, Object> rebuild(long runId, com.testmanager.analyzer.config.AnalyzerProperties settings) {
        Opts opts = Opts.of(settings);
        try (Connection con = dataSource.getConnection()) {
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                Map<String, Object> out = rebuild(con, runId, opts);
                con.commit();
                return out;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.API_001, "화면 구분 생성 실패: " + firstLine(e.getMessage()), e);
        }
    }

    /** Groups of the RUN with counts, in display order (empty when never built). */
    public List<Map<String, Object>> groups(long runId) {
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT GROUP_ID, GROUP_KIND, CATEGORY, GROUP_NAME, MENU_ID, ENTRY_URL, MAIN_SCREEN_ID, "
                     + "OWN_COUNT, SHARED_COUNT FROM TB_FE_SCREEN_GROUP WHERE RUN_ID = ? ORDER BY SORT_NO")) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("groupId", rs.getString(1));
                    m.put("kind", rs.getString(2));
                    m.put("category", rs.getString(3));
                    m.put("name", rs.getString(4));
                    m.put("menuId", rs.getString(5));
                    m.put("entryUrl", rs.getString(6));
                    long main = rs.getLong(7);
                    m.put("mainScreenId", rs.wasNull() ? null : main);
                    m.put("own", rs.getInt(8));
                    m.put("shared", rs.getInt(9));
                    out.add(m);
                }
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 942) {
                return out;
            }
            throw new AnalyzerException(ErrorCode.API_001, "화면 구분 조회 실패: " + firstLine(e.getMessage()), e);
        }
        return out;
    }

    // ------------------------------------------------------------------ build

    Map<String, Object> rebuild(Connection con, long runId, Opts opts) throws SQLException {
        Map<Long, Screen> screens = loadScreens(con, runId);
        List<Menu> menus = loadMenus(con, runId, opts);
        Map<Long, List<long[]>> relsFrom = new HashMap<>(); // from → [to]
        Map<Long, List<String>> relTypes = new HashMap<>();
        loadRels(con, runId, relsFrom, relTypes);

        // reach of each menu: screenId → reach type (first one wins, in rank order)
        Map<String, Map<Long, String>> reach = new LinkedHashMap<>();
        for (Menu m : menus) {
            reach.put(m.id(), new LinkedHashMap<>());
        }
        Map<String, List<Long>> menuScreens = loadMenuScreens(con, runId, reach.keySet());
        menuScreens.forEach((menu, list) -> list.forEach(s -> {
            if (s < 0) {
                reach.get(menu).putIfAbsent(-s, "ENTRY");
            }
        }));
        menuScreens.forEach((menu, list) -> list.forEach(s -> {
            if (s > 0) {
                reach.get(menu).putIfAbsent(s, "INCLUDE");
            }
        }));
        Map<String, Set<Long>> byController = controllerViews(con, runId, screens);
        Map<String, List<String>> menuControllers = loadMenuControllers(con, runId);
        for (Menu m : menus) {
            for (String fqn : menuControllers.getOrDefault(m.id(), List.of())) {
                for (Long s : byController.getOrDefault(fqn, Set.of())) {
                    reach.get(m.id()).putIfAbsent(s, "CONTROLLER");
                }
            }
        }
        // parts (includes, popups) of what each menu reaches
        for (Menu m : menus) {
            Map<Long, String> r = reach.get(m.id());
            List<Long> frontier = new ArrayList<>(r.keySet());
            for (int d = 0; d < MAX_DEPTH && !frontier.isEmpty(); d++) {
                List<Long> next = new ArrayList<>();
                for (Long s : frontier) {
                    List<long[]> tos = relsFrom.getOrDefault(s, List.of());
                    List<String> types = relTypes.getOrDefault(s, List.of());
                    for (int i = 0; i < tos.size(); i++) {
                        long to = tos.get(i)[0];
                        if (!r.containsKey(to) && screens.containsKey(to)) {
                            r.put(to, types.get(i));
                            next.add(to);
                        }
                    }
                }
                frontier = next;
            }
            r.keySet().removeIf(s -> !screens.containsKey(s) || screens.get(s).layout());
        }

        // owner of each screen
        Map<Long, String> ownerMenu = new HashMap<>();
        Map<Long, List<String>> reachedBy = new HashMap<>();
        for (Menu m : menus) {
            reach.get(m.id()).forEach((s, how) -> reachedBy.computeIfAbsent(s, k -> new ArrayList<>()).add(m.id()));
        }
        reachedBy.forEach((s, ms) -> {
            String owner = owner(s, ms, reach);
            if (owner != null) {
                ownerMenu.put(s, owner);
            }
        });

        // ids
        Map<String, String> menuGroup = new LinkedHashMap<>();
        int n = 0;
        for (Menu m : menus) {
            menuGroup.put(m.id(), String.format("%s_%03d", opts.menuPrefix(), ++n));
        }
        List<Screen> common = screens.values().stream().filter(s -> !ownerMenu.containsKey(s.id()))
                .sorted(Comparator.comparingInt((Screen s) -> CATEGORY_ORDER.indexOf(category(s, opts.devDirs())))
                        .thenComparing(s -> String.valueOf(s.filePath())))
                .toList();
        Map<Long, String> screenGroup = new HashMap<>();
        ownerMenu.forEach((s, m) -> screenGroup.put(s, menuGroup.get(m)));
        int c = 0;
        for (Screen s : common) {
            screenGroup.put(s.id(), String.format("%s_%03d", opts.commonPrefix(), ++c));
        }

        // write
        for (String t : List.of("TB_FE_SCREEN_GROUP_MEMBER", "TB_FE_SCREEN_GROUP")) {
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + t + " WHERE RUN_ID = ?")) {
                ps.setLong(1, runId);
                ps.executeUpdate();
            }
        }
        int sort = 0;
        int members = 0;
        try (PreparedStatement g = con.prepareStatement("INSERT INTO TB_FE_SCREEN_GROUP (RUN_ID, GROUP_ID, GROUP_KIND, CATEGORY, GROUP_NAME, MENU_ID, "
                + "ENTRY_URL, MAIN_SCREEN_ID, OWN_COUNT, SHARED_COUNT, SORT_NO) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
             PreparedStatement mb = con.prepareStatement("INSERT INTO TB_FE_SCREEN_GROUP_MEMBER (RUN_ID, GROUP_ID, SCREEN_ID, MEMBER_ROLE, "
                     + "REACH_TYPE, OWNER_GROUP_ID, DISPLAY_ORDER) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            for (Menu m : menus) {
                String gid = menuGroup.get(m.id());
                Map<Long, String> r = reach.get(m.id());
                List<Long> order = new ArrayList<>(r.keySet());
                order.sort(Comparator.comparingInt((Long s) -> rank(r.get(s))).thenComparing(s -> typeRank(screens.get(s).type()))
                        .thenComparing(s -> String.valueOf(screens.get(s).filePath())));
                int own = 0;
                int shared = 0;
                Long main = null;
                int i = 0;
                for (Long s : order) {
                    String ownerGroup = screenGroup.get(s);
                    boolean mine = gid.equals(ownerGroup);
                    if (mine) {
                        own++;
                    } else {
                        shared++;
                    }
                    if (main == null && "ENTRY".equals(r.get(s))) {
                        main = s;
                    }
                    member(mb, runId, gid, s, mine ? "OWN" : "SHARED", r.get(s), ownerGroup, ++i);
                    members++;
                }
                group(g, runId, gid, "MENU", "MENU", m.path(), m.id(), m.url(), main, own, shared, ++sort);
            }
            for (Screen s : common) {
                String gid = screenGroup.get(s.id());
                member(mb, runId, gid, s.id(), "OWN", null, gid, 1);
                members++;
                group(g, runId, gid, "COMMON", category(s, opts.devDirs()), s.filePath(), null, null, s.id(), 1, 0, ++sort);
            }
            g.executeBatch();
            mb.executeBatch();
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE TB_FE_SCREEN SET SCREEN_GROUP_ID = ? WHERE RUN_ID = ? AND SCREEN_ID = ?")) {
            for (Map.Entry<Long, String> e : screenGroup.entrySet()) {
                ps.setString(1, e.getValue());
                ps.setLong(2, runId);
                ps.setLong(3, e.getKey());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("menuGroups", menus.size());
        out.put("menuGroupsWithScreens", menus.stream().filter(m -> !reach.get(m.id()).isEmpty()).count());
        out.put("commonGroups", common.size());
        out.put("screensInMenus", ownerMenu.size());
        out.put("members", members);
        log.info("screen groups: run={} {}", runId, out);
        return out;
    }

    /** ENTRY of a menu, else the only menu, else the first menu reaching it through its controller; null = common. */
    static String owner(long screen, List<String> menus, Map<String, Map<Long, String>> reach) {
        for (String how : List.of("ENTRY", "CONTROLLER")) {
            for (String m : menus) {
                if (how.equals(reach.get(m).get(screen))) {
                    return m;
                }
            }
        }
        return menus.size() == 1 ? menus.get(0) : null;
    }

    static String category(Screen s) {
        return category(s, DEV_DIRS);
    }

    static String category(Screen s, Set<String> devDirs) {
        String p = s.filePath() == null ? "" : s.filePath().replace('\\', '/');
        String low = p.toLowerCase(Locale.ROOT);
        for (String seg : low.split("/")) {
            if (devDirs.contains(seg)) {
                return "DEV";
            }
        }
        String file = low.substring(low.lastIndexOf('/') + 1);
        if (s.layout() || low.contains("/layout/")) {
            return "LAYOUT";
        }
        if (low.contains("/error/") || file.startsWith("error") || file.contains("exception") || file.contains("accessdenied")) {
            return "ERROR";
        }
        if ("P".equals(s.type()) || file.contains("popup")) {
            return "POPUP";
        }
        if ("I".equals(s.type()) || file.startsWith("inc")) {
            return "INCLUDE";
        }
        if (s.common()) {
            return "COMMON";
        }
        return "ETC";
    }

    private static int rank(String reach) {
        return switch (reach == null ? "" : reach) {
            case "ENTRY" -> 0;
            case "CONTROLLER" -> 1;
            case "INCLUDE" -> 2;
            case "POPUP", "MODAL" -> 3;
            default -> 4;
        };
    }

    private static int typeRank(String type) {
        int i = List.of("L", "R", "V", "P", "I", "X").indexOf(type);
        return i < 0 ? 9 : i;
    }

    private static void group(PreparedStatement g, long runId, String gid, String kind, String category, String name, String menuId,
                              String url, Long main, int own, int shared, int sort) throws SQLException {
        g.setLong(1, runId);
        g.setString(2, gid);
        g.setString(3, kind);
        g.setString(4, category);
        g.setString(5, name == null ? null : name.length() > 1000 ? name.substring(0, 1000) : name);
        g.setString(6, menuId);
        g.setString(7, url == null ? null : url.length() > 2000 ? url.substring(0, 2000) : url);
        if (main == null) {
            g.setNull(8, java.sql.Types.NUMERIC);
        } else {
            g.setLong(8, main);
        }
        g.setInt(9, own);
        g.setInt(10, shared);
        g.setInt(11, sort);
        g.addBatch();
    }

    private static void member(PreparedStatement mb, long runId, String gid, long screen, String role, String reach, String owner, int order)
            throws SQLException {
        mb.setLong(1, runId);
        mb.setString(2, gid);
        mb.setLong(3, screen);
        mb.setString(4, role);
        mb.setString(5, reach == null ? null : reach.length() > 12 ? reach.substring(0, 12) : reach);
        mb.setString(6, owner);
        mb.setInt(7, order);
        mb.addBatch();
    }

    // ------------------------------------------------------------------ load

    private static Map<Long, Screen> loadScreens(Connection con, long runId) throws SQLException {
        Map<Long, Screen> out = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT SCREEN_ID, FILE_PATH, VIEW_NAME, SCREEN_TYPE, COMMON_YN, LAYOUT_YN "
                + "FROM TB_FE_SCREEN WHERE RUN_ID = ? ORDER BY SCREEN_ID")) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getLong(1), new Screen(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            "Y".equals(rs.getString(5)), "Y".equals(rs.getString(6))));
                }
            }
        }
        return out;
    }

    /** Menu row of TB_FE_MENU used for numbering. */
    record MenuRow(String id, String parentId, String name, String url, String sort, String type, Integer rowNo) {
    }

    /** Menus with an entry URL, in the order of the menu source ORDER_RULE (default: tree order). */
    private static List<Menu> loadMenus(Connection con, long runId, Opts opts) throws SQLException {
        Map<String, MenuRow> all = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT MENU_ID, PARENT_MENU_ID, MENU_NAME, ENTRY_URL, SORT_ORDER, MENU_TYPE, SOURCE_ROW_NO "
                + "FROM TB_FE_MENU WHERE RUN_ID = ? AND (USE_YN IS NULL OR USE_YN <> 'N')")) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rowNo = rs.getInt(7);
                    all.put(rs.getString(1), new MenuRow(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                            rs.getString(6), rs.wasNull() ? null : rowNo));
                }
            }
        }
        return order(all, opts);
    }

    /**
     * Orders the menus with an entry URL (system_info_manager 5.2): SOURCE original row order, TREE sort order level by
     * level, TYPE_TREE the menu type of the top menu (in MENU_TYPE_LABELS order) then the tree, MENU_ID by id.
     */
    static List<Menu> order(Map<String, MenuRow> all, Opts opts) {
        Map<String, String> key = new HashMap<>();
        Map<String, String> path = new HashMap<>();
        String rule = opts.orderRule() == null ? "TREE" : opts.orderRule();
        for (String id : all.keySet()) {
            List<String> chain = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (String cur = id; cur != null && all.containsKey(cur) && seen.add(cur); cur = all.get(cur).parentId()) {
                chain.add(0, cur);
            }
            StringBuilder k = new StringBuilder();
            List<String> names = new ArrayList<>();
            for (String c : chain) {
                MenuRow v = all.get(c);
                int so = 999_999;
                try {
                    so = v.sort() == null ? so : (int) Double.parseDouble(v.sort());
                } catch (NumberFormatException ignored) {
                    // not a number
                }
                k.append(String.format("%07d|%-50s|", so, c));
                names.add(v.name());
            }
            MenuRow me = all.get(id);
            String type = all.get(chain.get(0)).type() != null ? all.get(chain.get(0)).type() : me.type();
            String tree = k.toString();
            key.put(id, switch (rule) {
                case "SOURCE" -> String.format("%07d|%s", me.rowNo() == null ? 9_999_999 : me.rowNo(), tree);
                case "MENU_ID" -> id;
                case "TYPE_TREE" -> String.format("%04d|%s", typeIndex(type, opts.typeOrder()), tree);
                default -> tree;
            });
            path.put(id, ("TYPE_TREE".equals(rule) && type != null ? type + " > " : "") + String.join(" > ", names));
        }
        List<Menu> out = new ArrayList<>();
        all.values().stream().filter(m -> m.url() != null && !m.url().isBlank())
                .sorted(Comparator.comparing(m -> key.get(m.id())))
                .forEach(m -> out.add(new Menu(m.id(), m.parentId(), m.name(), m.url().strip(), 0, path.get(m.id()))));
        return out;
    }

    private static int typeIndex(String type, List<String> order) {
        if (type == null) {
            return order.size() + 1;
        }
        int i = order.indexOf(type);
        return i >= 0 ? i : order.size();
    }

    /** Menu → screens of TB_FE_MENU_SCREEN (entry screens negated), without LINK_MENU. */
    private static Map<String, List<Long>> loadMenuScreens(Connection con, long runId, Set<String> menus) throws SQLException {
        Map<String, List<Long>> out = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT MENU_ID, SCREEN_ID, REACH_TYPE FROM TB_FE_MENU_SCREEN "
                + "WHERE RUN_ID = ? AND REACH_TYPE <> 'LINK_MENU' ORDER BY MENU_ID, DEPTH, DISPLAY_ORDER")) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (menus.contains(rs.getString(1))) {
                        long s = rs.getLong(2);
                        out.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add("ENTRY".equals(rs.getString(3)) ? -s : s);
                    }
                }
            }
        }
        return out;
    }

    private static void loadRels(Connection con, long runId, Map<Long, List<long[]>> relsFrom, Map<Long, List<String>> relTypes)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT FROM_SCREEN_ID, TO_SCREEN_ID, REL_TYPE FROM TB_FE_SCREEN_REL "
                + "WHERE RUN_ID = ? AND FROM_SCREEN_ID IS NOT NULL AND TO_SCREEN_ID IS NOT NULL")) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString(3);
                    if (PART_RELS.contains(type)) {
                        relsFrom.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(new long[] {rs.getLong(2)});
                        relTypes.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(type);
                    }
                }
            }
        }
    }

    /** Menu → controller FQNs its entry URL maps to (TB_FE_MENU_PROGRAM). */
    private static Map<String, List<String>> loadMenuControllers(Connection con, long runId) throws SQLException {
        Map<String, List<String>> out = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT MENU_ID, CONTROLLER_FQN FROM TB_FE_MENU_PROGRAM "
                + "WHERE RUN_ID = ? AND CONTROLLER_FQN IS NOT NULL ORDER BY MENU_ID, ROW_SEQ")) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    List<String> l = out.computeIfAbsent(rs.getString(1), k -> new ArrayList<>());
                    if (!l.contains(rs.getString(2))) {
                        l.add(rs.getString(2));
                    }
                }
            }
        }
        return out;
    }

    /**
     * Controller FQN → screens its methods show: TARGET_SCREEN_ID when the linker set it, else the screen whose
     * view name the resolved view ends with ("tilessub/cosy/auth/AuthView" → "cosy/auth/AuthView") or matches
     * as a pattern ("{*}/FileUpload").
     */
    private static Map<String, Set<Long>> controllerViews(Connection con, long runId, Map<Long, Screen> screens) throws SQLException {
        Map<String, Long> byView = new HashMap<>();
        for (Screen s : screens.values()) {
            if (s.viewName() != null && !s.viewName().isBlank()) {
                byView.putIfAbsent(s.viewName().strip().replaceAll("^/+", ""), s.id());
            }
        }
        Map<String, Set<Long>> out = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT m.CLASS_FQN, v.TARGET_SCREEN_ID, v.VIEW_NAME FROM TB_FE_VIEW_RESOLVE v "
                + "JOIN TB_SRC_METHOD m ON m.METHOD_ID = v.METHOD_ID WHERE v.RUN_ID = ? AND v.RESULT_TYPE = 'VIEW'")) {
            ps.setLong(1, runId);
            ps.setFetchSize(1000);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long target = rs.getLong(2);
                    Long s = rs.wasNull() ? viewScreen(rs.getString(3), byView) : Long.valueOf(target);
                    if (s != null && screens.containsKey(s)) {
                        out.computeIfAbsent(rs.getString(1), k -> new LinkedHashSet<>()).add(s);
                    }
                }
            }
        }
        return out;
    }

    static Long viewScreen(String view, Map<String, Long> byView) {
        if (view == null || view.isBlank()) {
            return null;
        }
        String v = view.strip();
        if (v.contains("{*}")) {
            for (Map.Entry<String, Long> e : byView.entrySet()) {
                if (ResultTableService.wildcardViewMatches(v, e.getKey())) {
                    return e.getValue();
                }
            }
            return null;
        }
        v = v.replaceAll("^/+", "");
        Long exact = byView.get(v);
        if (exact != null) {
            return exact;
        }
        // drop leading segments (Tiles definition prefixes) while a folder is left
        for (int slash = v.indexOf('/'); slash >= 0; slash = v.indexOf('/')) {
            v = v.substring(slash + 1);
            if (v.indexOf('/') < 0) {
                return null;
            }
            Long s = byView.get(v);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int i = s.indexOf('\n');
        return i < 0 ? s : s.substring(0, i);
    }
}
