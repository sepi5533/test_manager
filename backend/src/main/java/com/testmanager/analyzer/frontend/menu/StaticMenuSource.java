package com.testmanager.analyzer.frontend.menu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Menus defined in the source tree (design 4, MENU_SOURCE=STATIC): a JSON array of menu objects
 * (same keys as the CSV, e.g. menuId / menuName / url) where "children" nests sub menus.
 * React projects that keep menus in TypeScript constants export them to JSON for this source.
 */
public class StaticMenuSource implements MenuSource {

    private final Path file;

    public StaticMenuSource(Path file) {
        this.file = file;
    }

    @Override
    public String kind() {
        return "STATIC";
    }

    @Override
    public List<MenuFact> load(IssueCollector issues) {
        List<MenuFact> out = new ArrayList<>();
        if (file == null || !Files.isRegularFile(file)) {
            issues.warn(ErrorCode.SRC_001, "메뉴 정의 파일 없음: " + file, null, null, null);
            return out;
        }
        try {
            Object root = JsonUtil.parse(Files.readString(file));
            walk(root, null, out);
        } catch (IOException | RuntimeException e) {
            issues.error(ErrorCode.SRC_001, "메뉴 정의 파일 해석 실패: " + e.getMessage(), null, null, null);
        }
        return MenuTree.complete(out);
    }

    private void walk(Object node, String parent, List<MenuFact> out) {
        if (node instanceof List<?> list) {
            for (Object o : list) {
                walk(o, parent, out);
            }
        } else if (node instanceof Map<?, ?> map) {
            Map<String, String> row = new LinkedHashMap<>();
            Object children = null;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                String key = String.valueOf(e.getKey());
                if (key.equalsIgnoreCase("children") || key.equalsIgnoreCase("items")) {
                    children = e.getValue();
                    continue;
                }
                String col = MenuColumns.column(key.replaceAll("([a-z])([A-Z])", "$1_$2"));
                if (col == null) {
                    col = MenuColumns.column(key);
                }
                if (col != null && e.getValue() != null && !(e.getValue() instanceof Map) && !(e.getValue() instanceof List)) {
                    row.putIfAbsent(col, String.valueOf(e.getValue()));
                }
            }
            if (parent != null) {
                row.putIfAbsent("PARENT_MENU_ID", parent);
            }
            MenuFact f = MenuColumns.toMenu(row, "STATIC", file.getFileName().toString());
            if (f != null) {
                out.add(f);
            }
            if (children != null) {
                walk(children, f == null ? parent : f.getMenuId(), out);
            }
        }
    }
}
