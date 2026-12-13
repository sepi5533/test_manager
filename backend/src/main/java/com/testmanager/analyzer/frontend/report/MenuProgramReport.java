package com.testmanager.analyzer.frontend.report;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.testmanager.analyzer.frontend.link.RoleClassifier;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;

/**
 * 표2 메뉴-프로그램 매핑 (design 2.2) in Markdown or CSV. Menu columns are shown on the first row of a
 * menu, 구분 and Controller when they change; the entry controller is bold; NONE rows show the note
 * ("해당 URL 처리 Controller 없음 (미구현)").
 */
public final class MenuProgramReport {

    private MenuProgramReport() {
    }

    public static String markdown(List<MenuFact> menus, List<MenuProgramFact> rows, boolean leafOnly) {
        StringBuilder sb = new StringBuilder("# 표2 메뉴-프로그램 매핑\n\n");
        String group = null;
        int no = 0;
        for (MenuFact m : ReportRows.rowMenus(menus, leafOnly)) {
            String g = ReportRows.group(m);
            if (!g.equals(group)) {
                group = g;
                sb.append(no == 0 ? "" : "\n").append("## ").append(g.isEmpty() ? "(업무 구분 없음)" : g).append("\n\n");
                sb.append("| No | 메뉴ID | 중메뉴 > 화면메뉴 | 진입 URL | 구분 | Controller | Service<br>└ ServiceImpl | Mapper (DAO) |\n");
                sb.append("|---:|---|---|---|:---:|---|---|---|\n");
            }
            no++;
            List<MenuProgramFact> mine = of(rows, m.getMenuId());
            if (mine.isEmpty()) {
                sb.append("| ").append(no).append(" | ").append(m.getMenuId()).append(" | ").append(ReportRows.md(label(m)))
                        .append(" | ").append(ReportRows.md(m.getEntryUrl())).append(" | - | (분석 결과 없음) | | |\n");
                continue;
            }
            String prevRole = null;
            String prevCtl = null;
            boolean first = true;
            for (MenuProgramFact r : mine) {
                String role = Objects.equals(r.getRoleType(), prevRole) && Objects.equals(r.getControllerFqn(), prevCtl) ? ""
                        : RoleClassifier.label(r.getRoleType());
                String ctl = Objects.equals(r.getControllerFqn(), prevCtl) && r.getControllerFqn() != null ? ""
                        : "NONE".equals(r.getRoleType()) ? r.getNote()
                        : "ENTRY".equals(r.getRoleType()) ? "**" + r.getControllerName() + "**" : r.getControllerName();
                sb.append("| ").append(first ? String.valueOf(no) : "").append(" | ").append(first ? m.getMenuId() : "")
                        .append(" | ").append(first ? ReportRows.md(label(m)) : "").append(" | ")
                        .append(first ? ReportRows.md(m.getEntryUrl()) : "").append(" | ").append(role).append(" | ")
                        .append(ReportRows.md(ctl)).append(" | ").append(ReportRows.md(service(r))).append(" | ")
                        .append(ReportRows.md(r.getMapperText())).append(" |\n");
                prevRole = r.getRoleType();
                prevCtl = r.getControllerFqn();
                first = false;
            }
        }
        sb.append("\n구분: 진입(메뉴 진입 URL 처리), 화면(팝업·이동으로 열리는 화면 Controller), 호출(데이터 요청만), -(미구현).\n");
        return sb.toString();
    }

    public static String csv(List<MenuFact> menus, List<MenuProgramFact> rows, boolean leafOnly) {
        StringBuilder sb = new StringBuilder("\uFEFFNo,업무 구분,메뉴ID,중메뉴 > 화면메뉴,진입 URL,구분,Controller,Service,ServiceImpl,Mapper (DAO),상태,비고\r\n");
        int no = 0;
        for (MenuFact m : ReportRows.rowMenus(menus, leafOnly)) {
            no++;
            for (MenuProgramFact r : of(rows, m.getMenuId())) {
                sb.append(no).append(',').append(ReportRows.csv(ReportRows.group(m))).append(',').append(m.getMenuId()).append(',')
                        .append(ReportRows.csv(label(m))).append(',').append(ReportRows.csv(m.getEntryUrl())).append(',')
                        .append(RoleClassifier.label(r.getRoleType())).append(',').append(ReportRows.csv(r.getControllerName())).append(',')
                        .append(ReportRows.csv(r.getServiceName())).append(',').append(ReportRows.csv(r.getServiceImplName())).append(',')
                        .append(ReportRows.csv(r.getMapperText())).append(',').append(ReportRows.csv(r.getMapStatus())).append(',')
                        .append(ReportRows.csv(r.getNote())).append("\r\n");
            }
        }
        return sb.toString();
    }

    private static String label(MenuFact m) {
        return ReportRows.menuLabel(m) + (m.getCommonFeatures() == null ? "" : "\n공통: " + m.getCommonFeatures());
    }

    private static String service(MenuProgramFact r) {
        if (r.getServiceName() == null) {
            return "";
        }
        return r.getServiceName() + (r.getServiceImplName() == null ? "" : "\n└ " + r.getServiceImplName());
    }

    static List<MenuProgramFact> of(List<MenuProgramFact> rows, String menuId) {
        return rows.stream().filter(r -> r.getMenuId().equals(menuId)).sorted(Comparator.comparingInt(MenuProgramFact::getRowSeq)).toList();
    }
}
