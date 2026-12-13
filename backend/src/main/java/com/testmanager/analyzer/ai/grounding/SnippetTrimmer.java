package com.testmanager.analyzer.ai.grounding;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Shrinks a method body to fit the token budget (design 6.4): comments and blank lines, logging
 * statements, then head 60 + tail 20 lines with an omission marker.
 */
public final class SnippetTrimmer {

    private static final Pattern LOGGING = Pattern.compile(
            "^\\s*((log|logger|LOG|LOGGER|log4j|slf4j)\\s*\\.\\s*(trace|debug|info|warn|error|fatal)|System\\s*\\.\\s*(out|err)\\s*\\.\\s*print).*");

    private SnippetTrimmer() {
    }

    /** Removes // and block comments outside string and char literals, then blank lines. */
    public static String stripComments(String code) {
        StringBuilder out = new StringBuilder(code.length());
        int n = code.length();
        int i = 0;
        while (i < n) {
            char c = code.charAt(i);
            char next = i + 1 < n ? code.charAt(i + 1) : 0;
            if (c == '"' && code.startsWith("\"\"\"", i)) { // text block
                int end = code.indexOf("\"\"\"", i + 3);
                end = end < 0 ? n : end + 3;
                out.append(code, i, end);
                i = end;
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && code.charAt(j) != c && code.charAt(j) != '\n') {
                    j += code.charAt(j) == '\\' ? 2 : 1;
                }
                j = Math.min(n, j + 1);
                out.append(code, i, j);
                i = j;
            } else if (c == '/' && next == '/') {
                while (i < n && code.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && next == '*') {
                int end = code.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
            } else {
                out.append(c);
                i++;
            }
        }
        List<String> lines = new ArrayList<>();
        for (String ln : out.toString().split("\\R")) {
            if (!ln.isBlank()) {
                lines.add(stripRight(ln));
            }
        }
        return String.join("\n", lines);
    }

    public static String dropLogging(String code) {
        List<String> lines = new ArrayList<>();
        for (String ln : code.split("\\R")) {
            if (!LOGGING.matcher(ln).matches()) {
                lines.add(ln);
            }
        }
        return String.join("\n", lines);
    }

    public static String headTail(String code, int head, int tail) {
        String[] lines = code.split("\\R");
        if (lines.length <= head + tail) {
            return code;
        }
        List<String> out = new ArrayList<>(List.of(lines).subList(0, head));
        out.add("    // ... (" + (lines.length - head - tail) + "줄 생략)");
        out.addAll(List.of(lines).subList(lines.length - tail, lines.length));
        return String.join("\n", out);
    }

    private static String stripRight(String s) {
        int e = s.length();
        while (e > 0 && Character.isWhitespace(s.charAt(e - 1))) {
            e--;
        }
        return s.substring(0, e);
    }
}
