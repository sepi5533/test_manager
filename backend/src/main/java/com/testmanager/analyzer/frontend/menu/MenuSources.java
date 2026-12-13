package com.testmanager.analyzer.frontend.menu;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Picks the menu source of a RUN (design 4). NONE (system menu source "메뉴 없음", system_info_manager 5.2) gives no
 * menus; otherwise the menus stored for the system ({workspace}/menus/{code}.csv: uploaded, or loaded from the system's
 * menu source) win over the server-wide setting.
 */
public final class MenuSources {

    private MenuSources() {
    }

    /**
     * @param sourceRoot  checked-out source tree
     * @param uploaded    {workspace}/menus/{projectCode}.csv (may not exist)
     */
    public static MenuSource of(AnalyzerProperties.Menu menu, Path sourceRoot, Path uploaded, Charset fallback) {
        String src = menu.getSource() == null ? "FILE" : menu.getSource().toUpperCase(Locale.ROOT);
        if ("NONE".equals(src)) {
            return NONE;
        }
        if (uploaded != null && Files.isRegularFile(uploaded)) {
            return new FileMenuSource(uploaded, fallback);
        }
        return switch (src) {
            case "DB" -> new DbMenuSource(menu.getJdbcUrl(), menu.getUsername(), menu.getPassword(), menu.getQuery());
            case "STATIC" -> new StaticMenuSource(resolve(sourceRoot, menu.getStaticFile()));
            default -> new FileMenuSource(resolve(sourceRoot, menu.getFile()), fallback);
        };
    }

    /** A system without menus (API, batch): no menu rows, no warning. */
    static final MenuSource NONE = new MenuSource() {
        @Override
        public String kind() {
            return "NONE";
        }

        @Override
        public java.util.List<MenuFact> load(IssueCollector issues) {
            return new java.util.ArrayList<>();
        }
    };

    private static Path resolve(Path root, String file) {
        if (file == null || file.isBlank()) {
            return null;
        }
        Path p = Path.of(file);
        return p.isAbsolute() ? p : root.resolve(file).normalize();
    }
}
