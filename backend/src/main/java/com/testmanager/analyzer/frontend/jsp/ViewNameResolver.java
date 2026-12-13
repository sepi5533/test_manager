package com.testmanager.analyzer.frontend.jsp;

import java.util.Map;

import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.model.ScreenFact;

/**
 * Logical view name → JSP screen (design 5.1): Tiles definition body first, then
 * prefix + view name + suffix, then a screen whose VIEW_NAME equals the name.
 */
public final class ViewNameResolver {

    private ViewNameResolver() {
    }

    public static ScreenFact resolve(String viewName, FrontendConfig config, Map<String, ScreenFact> byWebPath,
                                     Map<String, ScreenFact> byViewName) {
        if (viewName == null || viewName.isBlank() || config == null) {
            return null;
        }
        String v = viewName.trim();
        String body = TilesReader.resolve(config.getTilesDefinitions(), v);
        if (body != null) {
            ScreenFact s = byWebPath.get(norm(body));
            if (s != null) {
                return s;
            }
        }
        if (v.endsWith(".jsp") || v.startsWith("/WEB-INF")) {
            ScreenFact s = byWebPath.get(norm(v.startsWith("/") ? v : "/" + v));
            if (s != null) {
                return s;
            }
        }
        String prefix = config.getViewPrefix() == null ? "" : config.getViewPrefix();
        String suffix = config.getViewSuffix() == null ? "" : config.getViewSuffix();
        ScreenFact s = byWebPath.get(norm("/" + prefix + "/" + (v.startsWith("/") ? v.substring(1) : v) + suffix));
        if (s != null) {
            return s;
        }
        return byViewName.get(v.startsWith("/") ? v.substring(1) : v);
    }

    static String norm(String p) {
        return com.testmanager.analyzer.frontend.FrontendGlobs.cleanPath(p);
    }
}
