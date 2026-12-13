package com.testmanager.analyzer.frontend;

import java.util.List;
import java.util.regex.Pattern;

/** Ant-style globs on '/'-separated paths: ** = any directories, * = within one segment. */
public final class FrontendGlobs {

    private FrontendGlobs() {
    }

    public static List<Pattern> compile(List<String> globs) {
        return globs == null ? List.of() : globs.stream().map(FrontendGlobs::compile).toList();
    }

    public static Pattern compile(String glob) {
        StringBuilder sb = new StringBuilder();
        String g = glob.startsWith("/") ? glob.substring(1) : glob;
        for (int i = 0; i < g.length(); i++) {
            char c = g.charAt(i);
            if (c == '*' && i + 1 < g.length() && g.charAt(i + 1) == '*') {
                boolean slash = i + 2 < g.length() && g.charAt(i + 2) == '/';
                sb.append(slash ? "(?:.*/)?" : ".*");
                i += slash ? 2 : 1;
            } else if (c == '*') {
                sb.append("[^/]*");
            } else if (c == '?') {
                sb.append("[^/]");
            } else {
                sb.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(sb.toString(), Pattern.CASE_INSENSITIVE);
    }

    public static boolean any(List<Pattern> patterns, String path) {
        if (path == null) {
            return false;
        }
        String p = path.startsWith("/") ? path.substring(1) : path;
        return patterns.stream().anyMatch(x -> x.matcher(p).matches());
    }

    /** "/a//b/./c/../d" → "/a/b/d" without touching the file system (no UNC surprises on Windows). */
    public static String cleanPath(String p) {
        if (p == null) {
            return null;
        }
        java.util.Deque<String> out = new java.util.ArrayDeque<>();
        for (String seg : p.replace('\\', '/').split("/")) {
            if (seg.isEmpty() || seg.equals(".")) {
                continue;
            }
            if (seg.equals("..")) {
                if (!out.isEmpty()) {
                    out.removeLast();
                }
            } else {
                out.addLast(seg);
            }
        }
        return "/" + String.join("/", out);
    }
}
