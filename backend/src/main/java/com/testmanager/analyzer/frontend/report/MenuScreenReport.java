package com.testmanager.analyzer.frontend.report;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;

/**
 * 표1 메뉴-화면 매핑 (design 2.1) in Markdown or CSV: one row per menu, screens grouped by folder
 * with type marks [L] [R] [V] [P] [-]; screens of another menu reached by navigation are marked
 * "→메뉴ID" (LINK_MENU).
 */
public final class MenuScreenReport {

    private MenuScreenReport() {
    }

    public static String markdown(List<MenuFact> menus, List<ScreenFact> screens, List<MenuScreenFact> rows, boolean leafOnly) {
        StringBuilder sb = new StringBuilder("# 표1 메뉴-화면 매핑\n\n");
        Map<Long, ScreenFact> byId = index(screens);
        String group = null;
        int no = 0;
        for (MenuFact m : ReportRows.rowMenus(menus, leafOnly)) {
            String g = ReportRows.group(m);
            if (!g.equals(group)) {
                group = g;
                sb.append(no == 0 ? "" : "\n").append("## ").append(g.isEmpty() ? "(업무 구분 없음)" : g).append("\n\n");
                sb.append("| No | 메뉴ID | 중메뉴 > 화면메뉴 | 진입 URL | 화면(JSP) |\n|---:|---|---|---|---|\n");
            }
            List<String> lines = ReportRows.screenLines(of(rows, m.getMenuId()), byId);
            sb.append("| ").append(++no).append(" | ").append(m.getMenuId()).append(" | ").append(ReportRows.md(ReportRows.menuLabel(m)))
                    .append(" | ").append(ReportRows.md(m.getEntryUrl())).append(" | ").append(ReportRows.md(String.join("\n", lines)))
                    .append(" |\n");
        }
        sb.append("\n화면 유형: [L] 목록, [R] 등록·수정, [V] 상세, [P] 팝업, [-] include 조각, [X] 미분류. →메뉴ID: 다른 메뉴의 진입 화면으로 이동(LINK_MENU).\n");
        return sb.toString();
    }

    public static String csv(List<MenuFact> menus, List<ScreenFact> screens, List<MenuScreenFact> rows, boolean leafOnly) {
        StringBuilder sb = new StringBuilder("\uFEFFNo,업무 구분,메뉴ID,중메뉴 > 화면메뉴,진입 URL,화면(JSP)\r\n");
        Map<Long, ScreenFact> byId = index(screens);
        int no = 0;
        for (MenuFact m : ReportRows.rowMenus(menus, leafOnly)) {
            List<String> lines = ReportRows.screenLines(of(rows, m.getMenuId()), byId);
            sb.append(++no).append(',').append(ReportRows.csv(ReportRows.group(m))).append(',').append(ReportRows.csv(m.getMenuId()))
                    .append(',').append(ReportRows.csv(ReportRows.menuLabel(m))).append(',').append(ReportRows.csv(m.getEntryUrl()))
                    .append(',').append(ReportRows.csv(String.join("\n", lines))).append("\r\n");
        }
        return sb.toString();
    }

    static List<MenuScreenFact> of(List<MenuScreenFact> rows, String menuId) {
        List<MenuScreenFact> out = new ArrayList<>();
        rows.stream().filter(r -> r.getMenuId().equals(menuId)).forEach(out::add);
        return out;
    }

    static Map<Long, ScreenFact> index(List<ScreenFact> screens) {
        Map<Long, ScreenFact> m = new HashMap<>();
        screens.forEach(s -> m.put(s.getScreenId(), s));
        return m;
    }
}
