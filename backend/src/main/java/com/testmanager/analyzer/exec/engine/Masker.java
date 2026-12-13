package com.testmanager.analyzer.exec.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Evidence masking before anything is stored (step5 9.3): cookie / authorization headers, values of
 * password-like keys, and resident-number / card / phone shapes in text.
 */
public final class Masker {

    private static final Pattern SECRET_KEY = Pattern.compile("(?i).*(passw|pwd|passwd|secret|token|authorization|cookie|credential|apikey|api_key).*");
    private static final Pattern RRN = Pattern.compile("\\b\\d{6}-?[1-4]\\d{6}\\b");
    private static final Pattern CARD = Pattern.compile("\\b\\d{4}-\\d{4}-\\d{4}-\\d{4}\\b");
    private static final Pattern PHONE = Pattern.compile("\\b01[016789]-?\\d{3,4}-?\\d{4}\\b");
    private static final Pattern FORM_SECRET = Pattern.compile("(?i)((?:[A-Za-z0-9_.\\[\\]]*)(?:passw|pwd|secret|token)[A-Za-z0-9_.\\[\\]]*=)[^&\\s]*");
    private static final Pattern JSON_SECRET = Pattern.compile("(?i)(\"[A-Za-z0-9_]*(?:passw|pwd|secret|token)[A-Za-z0-9_]*\"\\s*:\\s*\")[^\"]*(\")");
    public static final String MASK = "****";

    private Masker() {
    }

    public static boolean secretKey(String key) {
        return key != null && SECRET_KEY.matcher(key).matches();
    }

    public static String text(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        String r = RRN.matcher(s).replaceAll("******-*******");
        r = CARD.matcher(r).replaceAll("****-****-****-****");
        r = PHONE.matcher(r).replaceAll("010-****-****");
        r = FORM_SECRET.matcher(r).replaceAll("$1" + MASK);
        r = JSON_SECRET.matcher(r).replaceAll("$1" + MASK + "$2");
        return r;
    }

    @SuppressWarnings("unchecked")
    public static Object value(String key, Object v) {
        if (secretKey(key) && v != null) {
            return MASK;
        }
        if (v instanceof Map<?, ?> m) {
            return maskMap((Map<String, Object>) m);
        }
        if (v instanceof List<?> l) {
            List<Object> out = new ArrayList<>();
            for (Object o : l) {
                out.add(value(null, o));
            }
            return out;
        }
        if (v instanceof String s) {
            return text(s);
        }
        return v;
    }

    public static Map<String, Object> maskMap(Map<String, Object> m) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (m == null) {
            return out;
        }
        m.forEach((k, v) -> out.put(k, value(k, v)));
        return out;
    }

    /** Header map with cookie / auth values hidden. */
    public static Map<String, Object> headers(Map<String, ?> h) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (h == null) {
            return out;
        }
        h.forEach((k, v) -> {
            String lk = k.toLowerCase(Locale.ROOT);
            out.put(k, lk.contains("cookie") || lk.contains("authorization") || lk.contains("token") ? MASK : v);
        });
        return out;
    }
}
