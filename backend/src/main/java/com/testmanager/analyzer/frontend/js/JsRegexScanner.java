package com.testmanager.analyzer.frontend.js;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fallback for blocks Rhino cannot parse (design 5.5): pulls URL-looking string literals so the
 * screen is still linked, with PARSE_STATUS=PARTIAL.
 */
public final class JsRegexScanner {

    private static final Pattern URL_LITERAL = Pattern.compile(
            "['\"](/[\\w\\-./{}]*?\\.(?:do|action|json|jsp)|/[\\w\\-]+(?:/[\\w\\-{}]+){1,})(?:\\?[^'\"]*)?['\"]");

    private JsRegexScanner() {
    }

    public static List<String> urls(String code) {
        Set<String> out = new LinkedHashSet<>();
        Matcher m = URL_LITERAL.matcher(code);
        while (m.find()) {
            out.add(m.group(1));
        }
        return new ArrayList<>(out);
    }
}
