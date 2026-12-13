package com.testmanager.analyzer.frontend.report;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;

/** Shared formatting of the 표1/표2 reports. */
final class ReportRows {

    private ReportRows() {
    }

    static List<MenuFact> rowMenus(List<MenuFact> menus, boolean leafOnly) {
        return menus.stream().filter(m -> m.isUse() && (!leafOnly || m.getEntryUrl() != null))
                .sorted(Comparator.comparing((MenuFact m) -> m.getSortOrder() == null ? Integer.MAX_VALUE : m.getSortOrder())
                        .thenComparing(MenuFact::getMenuId))
                .toList();
    }

    static String group(MenuFact m) {
        String s = m.getSystemName() == null ? "" : m.getSystemName();
        String g = m.getMenuGroupName() == null ? "" : m.getMenuGroupName();
        return (s + (s.isEmpty() || g.isEmpty() ? "" : " / ") + g).trim();
    }

    static String menuLabel(MenuFact m) {
        return m.getMidMenuName() == null ? m.getMenuName() : m.getMidMenuName() + " > " + m.getMenuName();
    }

    static String typeLabel(String t) {
        return "I".equals(t) ? "-" : t == null ? "X" : t;
    }

    /** "cosy/restde/ RestdeList[L], RestdeRegist[R]" lines; "(  /  )" when empty. */
    static List<String> screenLines(List<MenuScreenFact> rows, Map<Long, ScreenFact> screens) {
        java.util.LinkedHashMap<String, StringBuilder> byFolder = new java.util.LinkedHashMap<>();
        rows.stream().sorted(Comparator.comparingInt(MenuScreenFact::getDisplayOrder)).forEach(r -> {
            ScreenFact s = screens.get(r.getScreenId());
            if (s == null) {
                return;
            }
            StringBuilder sb = byFolder.computeIfAbsent(s.getFolderPath() == null ? "" : s.getFolderPath(), k -> new StringBuilder());
            if (!sb.isEmpty()) {
                sb.append(", ");
            }
            sb.append(s.getFileName()).append('[').append(typeLabel(s.getScreenType())).append(']');
            if ("LINK_MENU".equals(r.getReachType()) && r.getLinkedMenuId() != null) {
                sb.append("→").append(r.getLinkedMenuId());
            } else if ("LINK_MENU".equals(r.getReachType())) {
                sb.append("→");
            }
        });
        if (byFolder.isEmpty()) {
            return List.of("(  /  )");
        }
        return byFolder.entrySet().stream().map(e -> (e.getKey().isEmpty() ? "" : e.getKey() + " ") + e.getValue()).toList();
    }

    static String md(String s) {
        return s == null ? "" : s.replace("|", "\\|").replace("\n", "<br>");
    }

    static String csv(String s) {
        if (s == null) {
            return "";
        }
        return s.contains(",") || s.contains("\"") || s.contains("\n") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
