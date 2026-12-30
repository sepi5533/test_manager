package com.testmanager.analyzer.frontend.menu;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.frontend.model.MenuFact;

/**
 * Column name aliases shared by the CSV, DB and JSON menu sources (English column names of
 * TB_FE_MENU, common legacy names such as UPPER_MENU_ID / MENU_NM / SORT_ORDR / USE_AT, and the
 * Korean headers of 표1).
 */
final class MenuColumns {

    private static final Map<String, String> ALIASES = new HashMap<>();

    static {
        alias("MENU_ID", "menu_id", "menuid", "메뉴id", "메뉴아이디");
        alias("PARENT_MENU_ID", "parent_menu_id", "parentmenuid", "upper_menu_id", "uppermenuid", "parent_id", "상위메뉴id", "상위메뉴");
        alias("MENU_LEVEL", "menu_level", "menulevel", "level", "menu_lvl", "레벨", "메뉴레벨");
        alias("SYSTEM_NAME", "system_name", "systemname", "시스템", "시스템명", "대메뉴");
        alias("MENU_GROUP_NAME", "menu_group_name", "menugroupname", "group_name", "업무구분", "업무");
        alias("MID_MENU_NAME", "mid_menu_name", "midmenuname", "중메뉴");
        alias("MENU_NAME", "menu_name", "menuname", "menu_nm", "menunm", "메뉴명", "화면메뉴", "메뉴");
        alias("MID_AND_MENU", "중메뉴>화면메뉴");
        alias("ENTRY_URL", "entry_url", "entryurl", "menu_url", "menuurl", "url", "rsc_pttrn", "url_pttrn", "url_pattern", "진입url", "메뉴url");
        alias("SORT_ORDER", "sort_order", "sortorder", "sort_ordr", "sortordr", "sort_sn", "sortsn", "ordr", "no", "순서", "정렬순서");
        alias("USE_YN", "use_yn", "useyn", "use_at", "useat", "사용여부");
        alias("COMMON_FEATURES", "common_features", "commonfeatures", "공통", "공통기능");
        alias("MENU_TYPE", "menu_type", "menutype", "menu_ty", "menuty", "menu_ty_cd_id", "메뉴유형", "메뉴구분");
        alias("SOURCE_ROW_NO", "source_row_no", "sourcerowno", "row_no", "원본순서");
    }

    private MenuColumns() {
    }

    private static void alias(String col, String... names) {
        ALIASES.put(norm(col), col);
        for (String n : names) {
            ALIASES.put(norm(n), col);
        }
    }

    static String norm(String header) {
        return header == null ? "" : header.replace("﻿", "").replaceAll("[\\s_]", "").toLowerCase(Locale.ROOT);
    }

    /** TB_FE_MENU column for a header, or null. */
    static String column(String header) {
        return ALIASES.get(norm(header));
    }

    /** Builds a menu from column → value pairs (values already trimmed). */
    static MenuFact toMenu(Map<String, String> row, String source, String ref) {
        String id = blank(row.get("MENU_ID"));
        if (id == null) {
            return null;
        }
        MenuFact m = new MenuFact();
        m.setMenuId(Texts.cut(id, 50));
        m.setParentMenuId(Texts.cut(blank(row.get("PARENT_MENU_ID")), 50));
        String lvl = blank(row.get("MENU_LEVEL"));
        m.setMenuLevel(lvl != null && lvl.matches("\\d+(\\.0)?") ? Integer.parseInt(lvl.replace(".0", "")) : 0);
        m.setSystemName(Texts.cut(blank(row.get("SYSTEM_NAME")), 200));
        m.setMenuGroupName(Texts.cut(blank(row.get("MENU_GROUP_NAME")), 200));
        m.setMidMenuName(Texts.cut(blank(row.get("MID_MENU_NAME")), 200));
        m.setMenuName(Texts.cut(blank(row.get("MENU_NAME")), 200));
        String both = blank(row.get("MID_AND_MENU"));
        if (both != null && both.contains(">")) {
            String[] p = both.split(">", 2);
            m.setMidMenuName(m.getMidMenuName() != null ? m.getMidMenuName() : Texts.cut(p[0].trim(), 200));
            m.setMenuName(m.getMenuName() != null ? m.getMenuName() : Texts.cut(p[1].trim(), 200));
        } else if (both != null && m.getMenuName() == null) {
            m.setMenuName(Texts.cut(both, 200));
        }
        if (m.getMenuName() == null) {
            m.setMenuName(m.getMenuId());
        }
        m.setEntryUrl(Texts.cut(blank(row.get("ENTRY_URL")), 1000));
        String sort = blank(row.get("SORT_ORDER"));
        m.setSortOrder(sort != null && sort.matches("\\d{1,6}(\\.0)?") ? Integer.valueOf(sort.replace(".0", "")) : null);
        String use = blank(row.get("USE_YN"));
        m.setUse(use == null || use.equalsIgnoreCase("Y") || use.equalsIgnoreCase("1") || use.equalsIgnoreCase("true"));
        m.setCommonFeatures(Texts.cut(blank(row.get("COMMON_FEATURES")), 500));
        m.setMenuType(Texts.cut(blank(row.get("MENU_TYPE")), 100));
        String rowNo = blank(row.get("SOURCE_ROW_NO"));
        m.setSourceRowNo(rowNo != null && rowNo.matches("\\d{1,6}(\\.0)?") ? Integer.valueOf(rowNo.replace(".0", "")) : null);
        m.setMenuSource(source);
        m.setSourceRef(Texts.cut(ref, 1000));
        return m;
    }

    static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
