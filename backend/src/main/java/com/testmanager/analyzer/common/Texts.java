package com.testmanager.analyzer.common;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** String helpers sized for Oracle columns (MAX_STRING_SIZE=STANDARD, AL32UTF8). */
public final class Texts {

    private Texts() {
    }

    public static String cut(String s, int maxChars) {
        if (s == null || s.length() <= maxChars) {
            return s;
        }
        return s.substring(0, maxChars);
    }

    /** Cut so the UTF-8 encoding fits in maxBytes without splitting a character. */
    public static String cutBytes(String s, int maxBytes) {
        if (s == null) {
            return null;
        }
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        if (b.length <= maxBytes) {
            return s;
        }
        int bytes = 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            int len = new String(Character.toChars(cp)).getBytes(StandardCharsets.UTF_8).length;
            if (bytes + len > maxBytes) {
                break;
            }
            sb.appendCodePoint(cp);
            bytes += len;
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    public static String yn(boolean b) {
        return b ? "Y" : "N";
    }

    public static String decapitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        if (s.length() > 1 && Character.isUpperCase(s.charAt(0)) && Character.isUpperCase(s.charAt(1))) {
            return s; // java.beans.Introspector rule: "URLService" stays
        }
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    public static String simpleName(String qualified) {
        if (qualified == null) {
            return null;
        }
        int i = qualified.lastIndexOf('.');
        return i < 0 ? qualified : qualified.substring(i + 1);
    }

    /** Glob with '*' and '?' to an anchored regex. */
    public static Pattern globToRegex(String glob) {
        StringBuilder sb = new StringBuilder();
        for (char c : glob.toCharArray()) {
            switch (c) {
                case '*' -> sb.append(".*");
                case '?' -> sb.append('.');
                default -> sb.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(sb.toString());
    }
}
