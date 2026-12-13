package com.testmanager.analyzer.frontend.adapter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.Getter;
import lombok.Setter;

/**
 * Settings an adapter read from the project (design 5.1, 6.3), falling back to analyzer.frontend.*:
 * ViewResolver prefix/suffix, Tiles definitions, context path expressions, URL rewrites.
 */
@Getter
@Setter
public class FrontendConfig {

    /** One prefix rewrite applied to screen URLs before matching (vite proxy rewrite, axios baseURL). */
    public record UrlRewrite(String prefix, String replacement) {
    }

    private String techType;
    private Path webRoot;
    private String viewPrefix;
    private String viewSuffix;
    private String urlSuffix;
    /** Where prefix/suffix came from: XML / JAVA / BOOT / TILES / DEFAULT. */
    private String viewConfigSource = "DEFAULT";
    private Set<String> contextPathExprs = new LinkedHashSet<>();
    private Set<String> contextPaths = new LinkedHashSet<>();
    /** Tiles definition name (may contain *) → body JSP path from the web root. */
    private Map<String, String> tilesDefinitions = new LinkedHashMap<>();
    /** Web paths of Tiles templates and non-body attributes: layout fragments. */
    private Set<String> layoutWebPaths = new LinkedHashSet<>();
    private List<UrlRewrite> rewrites = new ArrayList<>();
    private Map<String, Object> extra = new LinkedHashMap<>();
}
