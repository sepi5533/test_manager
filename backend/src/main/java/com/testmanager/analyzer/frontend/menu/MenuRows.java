package com.testmanager.analyzer.frontend.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.frontend.model.MenuFact;

/**
 * Turns raw menu rows of any menu source (CSV, DB query, SQL script tables) into menus (system_info_manager 5.2):
 * explicit column map (standard column ← source column) first, then the column name aliases; menu type code → name
 * from MENU_TYPE_LABELS; the original order as SOURCE_ROW_NO. Also writes the canonical CSV the pipeline reads
 * ({workspace}/menus/{code}.csv) and checks the tree.
 */
public final class MenuRows {

    /** Columns of the canonical CSV (read back by FileMenuSource through the aliases). */
    static final List<String> CSV_COLUMNS = List.of("MENU_ID", "PARENT_MENU_ID", "MENU_LEVEL", "MENU_NAME", "ENTRY_URL", "SORT_ORDER",
            "USE_YN", "MENU_TYPE", "SOURCE_ROW_NO", "SYSTEM_NAME", "MENU_GROUP_NAME", "MID_MENU_NAME", "COMMON_FEATURES");

    /** How FILE_SQL finds the entry URL in other tables (cpms: TB_COSY_MENU_RSC MAIN_AT=Y → TB_COSY_RSC.RSC_PTTRN). */
    public record UrlJoin(String linkTable, String linkMenuColumn, String linkKeyColumn, Map<String, String> linkFilter,
                          String targetTable, String targetKeyColumn, String urlColumn, Map<String, String> targetFilter) {

        public static UrlJoin of(Object spec) {
            if (!(spec instanceof Map<?, ?> m) || m.get("linkTable") == null || m.get("targetTable") == null || m.get("urlColumn") == null) {
                return null;
            }
            String key = str(m.get("linkKeyColumn"));
            return new UrlJoin(up(m.get("linkTable")), up(m.get("linkMenuColumn") == null ? "MENU_ID" : m.get("linkMenuColumn")), up(key),
                    filter(m.get("linkFilter")), up(m.get("targetTable")), up(m.get("targetKeyColumn") == null ? key : m.get("targetKeyColumn")),
                    up(m.get("urlColumn")), filter(m.get("targetFilter")));
        }

        private static Map<String, String> filter(Object o) {
            Map<String, String> out = new LinkedHashMap<>();
            if (o instanceof Map<?, ?> f) {
                f.forEach((k, v) -> out.put(up(k), v == null ? null : String.valueOf(v)));
            }
            return out;
        }
    }

    private MenuRows() {
    }

    /**
     * @param rows       raw rows (column → value), in source order
     * @param columnMap  standard column → source column (keys starting with "_" are options), may be empty
     * @param typeLabels menu type code → name, may be empty
     */
    public static List<MenuFact> toMenus(List<Map<String, String>> rows, Map<String, Object> columnMap, Map<String, String> typeLabels,
                                         String kind, String ref) {
        List<MenuFact> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int no = 0;
        for (Map<String, String> raw : rows) {
            no++;
            Map<String, String> upper = new LinkedHashMap<>();
            raw.forEach((k, v) -> upper.put(k == null ? "" : k.toUpperCase(Locale.ROOT), v));
            Map<String, String> std = new LinkedHashMap<>();
            if (columnMap != null) {
                columnMap.forEach((standard, source) -> {
                    if (!standard.startsWith("_") && source instanceof String s && !s.isBlank()) {
                        std.put(standard.toUpperCase(Locale.ROOT), upper.get(s.strip().toUpperCase(Locale.ROOT)));
                    }
                });
            }
            for (Map.Entry<String, String> e : raw.entrySet()) {
                String col = MenuColumns.column(e.getKey());
                if (col != null) {
                    std.putIfAbsent(col, e.getValue());
                }
            }
            String type = MenuColumns.blank(std.get("MENU_TYPE"));
            if (type != null && typeLabels != null && typeLabels.containsKey(type)) {
                std.put("MENU_TYPE", typeLabels.get(type));
            }
            std.putIfAbsent("SOURCE_ROW_NO", String.valueOf(no));
            if (std.get("SOURCE_ROW_NO") == null) {
                std.put("SOURCE_ROW_NO", String.valueOf(no));
            }
            MenuFact f = MenuColumns.toMenu(std, kind, ref == null ? raw.get("__REF") : ref);
            if (f != null && seen.add(f.getMenuId())) {
                out.add(f);
            }
        }
        return MenuTree.complete(out);
    }

    /** Header → value maps of a CSV text (FileMenuSource dialect). */
    public static List<Map<String, String>> csvRows(String text) {
        List<List<String>> rows = FileMenuSource.csv(text.replace("﻿", ""));
        List<Map<String, String>> out = new ArrayList<>();
        if (rows.isEmpty()) {
            return out;
        }
        List<String> header = rows.get(0);
        for (int i = 1; i < rows.size(); i++) {
            Map<String, String> m = new LinkedHashMap<>();
            for (int c = 0; c < header.size() && c < rows.get(i).size(); c++) {
                m.putIfAbsent(header.get(c), rows.get(i).get(c));
            }
            out.add(m);
        }
        return out;
    }

    /** Rows of the menu table with the entry URL found through the join (the largest URL, like MAX() in SQL). */
    public static List<Map<String, String>> joinUrls(List<Map<String, String>> menuRows, Map<String, SqlInsertReader.Table> tables, UrlJoin j) {
        if (j == null) {
            return menuRows;
        }
        SqlInsertReader.Table link = tables.get(j.linkTable());
        SqlInsertReader.Table target = tables.get(j.targetTable());
        if (link == null || target == null) {
            return menuRows;
        }
        Map<String, List<String>> urlsByKey = new HashMap<>();
        for (Map<String, String> t : target.rows()) {
            if (matches(t, j.targetFilter()) && t.get(j.targetKeyColumn()) != null && t.get(j.urlColumn()) != null) {
                urlsByKey.computeIfAbsent(t.get(j.targetKeyColumn()), k -> new ArrayList<>()).add(t.get(j.urlColumn()));
            }
        }
        Map<String, String> urlByMenu = new HashMap<>();
        for (Map<String, String> l : link.rows()) {
            if (!matches(l, j.linkFilter())) {
                continue;
            }
            String menu = l.get(j.linkMenuColumn());
            for (String url : urlsByKey.getOrDefault(l.get(j.linkKeyColumn()), List.of())) {
                urlByMenu.merge(menu, url, (a, b) -> a.compareTo(b) >= 0 ? a : b);
            }
        }
        List<Map<String, String>> out = new ArrayList<>();
        for (Map<String, String> r : menuRows) {
            Map<String, String> m = new LinkedHashMap<>(r);
            String id = m.get(j.linkMenuColumn()) != null ? m.get(j.linkMenuColumn()) : m.get("MENU_ID");
            if (urlByMenu.containsKey(id)) {
                m.put("ENTRY_URL", urlByMenu.get(id));
            }
            out.add(m);
        }
        return out;
    }

    /** The table that looks most like a menu table: MENU_ID and MENU_NAME columns (aliases), most rows. */
    public static String guessMenuTable(Map<String, SqlInsertReader.Table> tables) {
        String best = null;
        int bestRows = -1;
        for (SqlInsertReader.Table t : tables.values()) {
            if (t.rows().isEmpty()) {
                continue;
            }
            Set<String> cols = new HashSet<>();
            t.rows().get(0).keySet().forEach(c -> {
                String s = MenuColumns.column(c);
                if (s != null) {
                    cols.add(s);
                }
            });
            if (cols.contains("MENU_ID") && cols.contains("MENU_NAME") && t.rows().size() > bestRows) {
                best = t.name();
                bestRows = t.rows().size();
            }
        }
        return best;
    }

    /** Canonical CSV of menus (UTF-8 text, header = TB_FE_MENU column names). */
    public static String csv(List<MenuFact> menus) {
        StringBuilder b = new StringBuilder(String.join(",", CSV_COLUMNS)).append("\r\n");
        for (MenuFact m : menus) {
            List<String> cells = List.of(nz(m.getMenuId()), nz(m.getParentMenuId()), m.getMenuLevel() <= 0 ? "" : String.valueOf(m.getMenuLevel()),
                    nz(m.getMenuName()), nz(m.getEntryUrl()), m.getSortOrder() == null ? "" : String.valueOf(m.getSortOrder()),
                    m.isUse() ? "Y" : "N", nz(m.getMenuType()), m.getSourceRowNo() == null ? "" : String.valueOf(m.getSourceRowNo()),
                    nz(m.getSystemName()), nz(m.getMenuGroupName()), nz(m.getMidMenuName()), nz(m.getCommonFeatures()));
            b.append(String.join(",", cells.stream().map(MenuRows::cell).toList())).append("\r\n");
        }
        return b.toString();
    }

    /** Column of {@link #exportCsv} that marks the menus to fill in; no alias of a menu column, so reading back ignores it. */
    static final String TODO_COLUMN = "URL_확인";

    /** The canonical CSV for a person to fill in with Excel (BOM), leaf menus without an entry URL marked in a last column. */
    public static String exportCsv(List<MenuFact> menus) {
        Set<String> todo = new HashSet<>();
        leaves(menus).stream().filter(m -> m.getEntryUrl() == null).forEach(m -> todo.add(m.getMenuId()));
        String[] lines = csv(menus).split("\r\n");
        StringBuilder b = new StringBuilder("\uFEFF").append(lines[0]).append(',').append(TODO_COLUMN).append("\r\n");
        for (int i = 0; i < menus.size(); i++) {
            b.append(lines[i + 1]).append(',').append(todo.contains(menus.get(i).getMenuId()) ? "ENTRY_URL 입력 필요" : "").append("\r\n");
        }
        return b.toString();
    }

    /** Used menus without sub menus: these open a screen. */
    private static List<MenuFact> leaves(List<MenuFact> menus) {
        Set<String> parents = new HashSet<>();
        menus.stream().map(MenuFact::getParentMenuId).filter(java.util.Objects::nonNull).forEach(parents::add);
        return menus.stream().filter(m -> m.isUse() && !parents.contains(m.getMenuId())).toList();
    }

    /**
     * Tree check of a menu list: counts, parents not found, menus in a cycle, menu types, and the leaf menus without an
     * entry URL. A menu with sub menus may have no screen of its own, so only the leaves count as missing one.
     */
    public static Map<String, Object> check(List<MenuFact> menus) {
        Map<String, MenuFact> byId = new LinkedHashMap<>();
        menus.forEach(m -> byId.putIfAbsent(m.getMenuId(), m));
        List<String> orphans = new ArrayList<>();
        List<String> cycles = new ArrayList<>();
        Map<String, int[]> types = new LinkedHashMap<>();
        for (MenuFact m : menus) {
            if (m.getParentMenuId() != null && !byId.containsKey(m.getParentMenuId())) {
                orphans.add(m.getMenuId());
            }
            Set<String> seen = new HashSet<>();
            for (MenuFact p = m; p != null && p.getParentMenuId() != null; p = byId.get(p.getParentMenuId())) {
                if (!seen.add(p.getMenuId())) {
                    cycles.add(m.getMenuId());
                    break;
                }
            }
            int[] c = types.computeIfAbsent(m.getMenuType() == null ? "(없음)" : m.getMenuType(), k -> new int[2]);
            c[0]++;
            if (m.getEntryUrl() != null) {
                c[1]++;
            }
        }
        List<MenuFact> leaves = leaves(menus);
        List<MenuFact> noUrl = leaves.stream().filter(m -> m.getEntryUrl() == null).toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", menus.size());
        out.put("leaves", leaves.size());
        out.put("leavesWithoutUrl", noUrl.size());
        out.put("leavesWithoutUrlExamples", noUrl.stream().limit(10).map(m -> m.getMenuName() + " (" + m.getMenuId() + ")").toList());
        out.put("withEntryUrl", menus.stream().filter(m -> m.getEntryUrl() != null).count());
        out.put("unused", menus.stream().filter(m -> !m.isUse()).count());
        out.put("roots", menus.stream().filter(m -> m.getParentMenuId() == null).count());
        out.put("orphans", orphans.size() > 50 ? orphans.subList(0, 50) : orphans);
        out.put("orphanCount", orphans.size());
        out.put("cycles", cycles.size() > 50 ? cycles.subList(0, 50) : cycles);
        List<Map<String, Object>> byType = new ArrayList<>();
        types.forEach((t, c) -> byType.add(Map.of("type", t, "count", c[0], "withEntryUrl", c[1])));
        out.put("byType", byType);
        return out;
    }

    private static boolean matches(Map<String, String> row, Map<String, String> filter) {
        for (Map.Entry<String, String> f : filter.entrySet()) {
            if (!java.util.Objects.equals(row.get(f.getKey()), f.getValue())) {
                return false;
            }
        }
        return true;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String cell(String s) {
        String v = s.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ');
        return v.contains(",") || v.contains("\"") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o).strip();
    }

    private static String up(Object o) {
        return o == null ? null : String.valueOf(o).strip().toUpperCase(Locale.ROOT);
    }
}
