package com.testmanager.analyzer.testgen.fact;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves a type variable of an inherited entry method from the source declarations: the method
 * {@code delete(@ModelAttribute T entity)} of {@code GenericController<T, S extends ...>} called through
 * {@code CpclSatAplcntController extends GenericController<CpclSatAplcntVO, CpclSatAplcntService>} takes a
 * {@code com.tyli....CpclSatAplcntVO}. One inheritance level; anything else gives null.
 */
public final class GenericTypes {

    private static final Pattern TYPE_VAR = Pattern.compile("[A-Z][A-Z0-9]?");

    private GenericTypes() {
    }

    /** True for a bare type variable name (T, E, ID is not: two letters max, upper case). */
    public static boolean isTypeVariable(String type) {
        return type != null && TYPE_VAR.matcher(type.strip()).matches();
    }

    /**
     * @param subSource  source of the concrete class (the entry method's CLASS_FQN)
     * @param baseSource source of the class that declares the method and the type variable
     * @param typeVar    the variable (T)
     * @return fully qualified type argument, or null when the declarations do not say
     */
    public static String resolve(String subSource, String baseSource, String typeVar) {
        if (subSource == null || baseSource == null || !isTypeVariable(typeVar)) {
            return null;
        }
        String code = stripComments(baseSource);
        Matcher bm = Pattern.compile("\\b(?:class|interface)\\s+(\\w+)\\s*<").matcher(code);
        if (!bm.find()) {
            return null;
        }
        String baseName = bm.group(1);
        List<String> params = args(code, bm.end() - 1);
        int idx = -1;
        for (int i = 0; i < params.size(); i++) {
            String name = params.get(i).strip().split("\\s+")[0];
            if (name.equals(typeVar.strip())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return null;
        }
        String sub = stripComments(subSource);
        Matcher sm = Pattern.compile("\\bextends\\s+(?:[\\w.]+\\.)?" + Pattern.quote(baseName) + "\\s*<").matcher(sub);
        if (!sm.find()) {
            return null;
        }
        List<String> actual = args(sub, sm.end() - 1);
        if (idx >= actual.size()) {
            return null;
        }
        String arg = actual.get(idx).strip();
        int lt = arg.indexOf('<');
        if (lt > 0) {
            arg = arg.substring(0, lt).strip();
        }
        if (arg.isEmpty() || isTypeVariable(arg) || arg.startsWith("?")) {
            return null;
        }
        return qualify(sub, arg);
    }

    /** Simple name to FQN: an explicit import, else the package of the source. */
    static String qualify(String source, String simple) {
        if (simple.contains(".")) {
            return simple;
        }
        Matcher im = Pattern.compile("(?m)^\\s*import\\s+([\\w.]+\\." + Pattern.quote(simple) + ")\\s*;").matcher(source);
        if (im.find()) {
            return im.group(1);
        }
        Matcher pm = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;").matcher(source);
        return pm.find() ? pm.group(1) + "." + simple : simple;
    }

    /** Top-level comma separated arguments of the generic list starting at {@code open} ('&lt;'). */
    static List<String> args(String s, int open) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        StringBuilder cur = new StringBuilder();
        for (int i = open; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '<') {
                if (depth++ == 0) {
                    continue;
                }
            } else if (c == '>') {
                if (--depth == 0) {
                    out.add(cur.toString());
                    return out;
                }
            } else if (c == ',' && depth == 1) {
                out.add(cur.toString());
                cur.setLength(0);
                continue;
            }
            cur.append(c);
        }
        return List.of();
    }

    /** Blanks comments; string and char literals are kept as written ({@code "/cpcl/sataplcnt/*"} is no comment). */
    static String stripComments(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            char next = i + 1 < n ? s.charAt(i + 1) : 0;
            if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && s.charAt(j) != c && s.charAt(j) != '\n') {
                    j += s.charAt(j) == '\\' ? 2 : 1;
                }
                j = Math.min(n, j + 1);
                out.append(s, i, j);
                i = j;
            } else if (c == '/' && next == '/') {
                while (i < n && s.charAt(i) != '\n') {
                    i++;
                }
                out.append(' ');
            } else if (c == '/' && next == '*') {
                int end = s.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
