package com.testmanager.analyzer.frontend.link;

import java.util.Collection;
import java.util.List;

import com.testmanager.analyzer.frontend.adapter.FrontendConfig.UrlRewrite;

/**
 * URL normalization of design 9.1: scheme/host/port, context path, query string, fragment and
 * ;jsessionid are removed, duplicate and trailing slashes cleaned, unresolved parts become {*}.
 */
public final class UrlNormalizer {

    public static final String ANY = "{*}";

    /**
     * @param norm           normalized URL, or null when nothing usable is left
     * @param resolve        EXACT / PATTERN / UNRESOLVED
     * @param relative       the URL had no leading slash (resolved against the page URL later)
     * @param contextGuessed a leading unresolved segment was dropped as the context path
     */
    public record Result(String norm, String resolve, boolean relative, boolean contextGuessed) {
    }

    private UrlNormalizer() {
    }

    public static Result normalize(String raw, Collection<String> contextPaths) {
        return normalize(raw, contextPaths, List.of());
    }

    public static Result normalize(String raw, Collection<String> contextPaths, List<UrlRewrite> rewrites) {
        if (raw == null) {
            return new Result(null, "UNRESOLVED", false, false);
        }
        String u = raw.replaceAll("\\s+", "").replaceAll("_E_+", ANY);
        u = u.replaceFirst("^(?i)(https?:)?//[^/]+", "");
        int cut = indexOfAny(u, '?', '#');
        if (cut >= 0) {
            u = u.substring(0, cut);
        }
        u = u.replaceAll("(?i);jsessionid=[^/]*", "");
        u = u.replaceAll("/{2,}", "/");
        boolean contextGuessed = false;
        if (u.startsWith(ANY + "/")) {
            u = u.substring(ANY.length()); // ctx + '/x.do' with an unknown ctx
            contextGuessed = true;
        }
        for (String cp : contextPaths) {
            String c = cp == null ? "" : cp.trim();
            if (c.isEmpty() || c.equals("/")) {
                continue;
            }
            c = c.startsWith("/") ? c : "/" + c;
            if (u.equals(c) || u.startsWith(c + "/")) {
                u = u.substring(c.length());
                break;
            }
        }
        for (UrlRewrite r : rewrites) {
            if (r.prefix() != null && !r.prefix().isEmpty() && u.startsWith(r.prefix())) {
                u = (r.replacement() == null ? "" : r.replacement()) + u.substring(r.prefix().length());
                u = u.replaceAll("/{2,}", "/");
                break;
            }
        }
        while (u.contains(ANY + ANY)) {
            u = u.replace(ANY + ANY, ANY);
        }
        if (u.length() > 1 && u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        if (u.isEmpty() || u.equals(ANY) || u.equals("/") || u.replace(ANY, "").replace("/", "").isEmpty()) {
            return new Result(null, "UNRESOLVED", false, contextGuessed);
        }
        boolean relative = !u.startsWith("/") && !u.startsWith(ANY);
        return new Result(u, u.contains(ANY) ? "PATTERN" : "EXACT", relative, contextGuessed);
    }

    /** "/cosy/restde/" folder of an absolute URL (for relative URLs on that page). */
    public static String folder(String url) {
        if (url == null || !url.startsWith("/")) {
            return null;
        }
        return url.substring(0, url.lastIndexOf('/') + 1);
    }

    private static int indexOfAny(String s, char a, char b) {
        int i = s.indexOf(a);
        int j = s.indexOf(b);
        return i < 0 ? j : j < 0 ? i : Math.min(i, j);
    }
}
