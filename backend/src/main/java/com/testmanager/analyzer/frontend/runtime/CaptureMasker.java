package com.testmanager.analyzer.frontend.runtime;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;

/**
 * Masks one raw capture record (design 7.3) before anything is stored: request and response values
 * are dropped and only parameter keys survive; headers (Cookie, Authorization and the configured
 * ones) are removed; password inputs lose their text. The recorder masks too; this is the server-side
 * guarantee for HAR or foreign files.
 */
public class CaptureMasker {

    public static final String RULE_VERSION = "M1";

    private final Set<String> maskHeaders;

    public CaptureMasker(List<String> maskHeaders) {
        this.maskHeaders = new LinkedHashSet<>();
        (maskHeaders == null ? List.<String>of() : maskHeaders).forEach(h -> this.maskHeaders.add(h.toLowerCase(Locale.ROOT)));
    }

    /** Masked record: kind, ts, pageUrl, action, target, method, url (no query), paramKeys, status. */
    public Map<String, Object> mask(Map<String, Object> raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        String kind = upper(raw.get("kind"));
        out.put("kind", kind);
        out.put("ts", raw.get("ts"));
        out.put("pageUrl", stripQuery(str(raw.get("pageUrl"))));
        if ("ACTION".equals(kind)) {
            out.put("action", upper(raw.get("action")));
            out.put("target", target(raw.get("target")));
        } else if ("REQUEST".equals(kind)) {
            String url = str(raw.get("url"));
            out.put("method", upper(raw.get("method")) == null ? "GET" : upper(raw.get("method")));
            out.put("url", stripQuery(url));
            Set<String> keys = new LinkedHashSet<>(queryKeys(url));
            keys.addAll(bodyKeys(raw.get("postData")));
            if (raw.get("paramKeys") instanceof List<?> l) {
                l.forEach(k -> keys.add(String.valueOf(k)));
            }
            keys.removeIf(k -> k.isBlank() || maskHeaders.contains(k.toLowerCase(Locale.ROOT)));
            out.put("paramKeys", new ArrayList<>(keys));
            out.put("status", raw.get("status"));
            out.put("resourceType", raw.get("resourceType"));
        }
        return out;
    }

    private static Map<String, Object> target(Object o) {
        Map<String, Object> t = new LinkedHashMap<>();
        if (!(o instanceof Map<?, ?> m)) {
            return t;
        }
        boolean secret = "password".equalsIgnoreCase(str(m.get("type")));
        for (String k : List.of("id", "name", "testid", "tag", "type", "role", "label", "text")) {
            Object v = m.get(k);
            if (v == null || ("text".equals(k) && secret)) {
                continue;
            }
            t.put(k, Texts.cut(String.valueOf(v).trim(), 200));
        }
        return t;
    }

    static String stripQuery(String url) {
        if (url == null) {
            return null;
        }
        int q = url.indexOf('?');
        int h = url.indexOf('#');
        int cut = q < 0 ? h : h < 0 ? q : Math.min(q, h);
        return cut < 0 ? url : url.substring(0, cut);
    }

    /** Path part of a URL ("http://host:8080/ctx/a.do?x=1" → "/ctx/a.do"). */
    static String path(String url) {
        String u = stripQuery(url);
        if (u == null) {
            return null;
        }
        try {
            URI uri = URI.create(u.replace(" ", "%20"));
            return uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        } catch (IllegalArgumentException e) {
            return u.replaceFirst("^[a-zA-Z]+://[^/]+", "");
        }
    }

    static List<String> queryKeys(String url) {
        List<String> keys = new ArrayList<>();
        if (url == null || url.indexOf('?') < 0) {
            return keys;
        }
        String q = url.substring(url.indexOf('?') + 1).replaceAll("#.*$", "");
        for (String p : q.split("&")) {
            String k = p.contains("=") ? p.substring(0, p.indexOf('=')) : p;
            if (!k.isBlank()) {
                keys.add(java.net.URLDecoder.decode(k, java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        return keys;
    }

    /** Keys of a form-encoded, JSON or multipart body; values are never kept. */
    static List<String> bodyKeys(Object body) {
        List<String> keys = new ArrayList<>();
        if (body == null) {
            return keys;
        }
        if (body instanceof Map<?, ?> m) {
            m.keySet().forEach(k -> keys.add(String.valueOf(k)));
            return keys;
        }
        String s = String.valueOf(body).trim();
        if (s.startsWith("{")) {
            try {
                keys.addAll(JsonUtil.toMap(s).keySet());
            } catch (RuntimeException e) {
                // not JSON
            }
            return keys;
        }
        if (s.contains("Content-Disposition")) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("name=\"([^\"]+)\"").matcher(s);
            while (m.find()) {
                keys.add(m.group(1));
            }
            return keys;
        }
        return queryKeys("?" + s);
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static String upper(Object o) {
        return o == null ? null : String.valueOf(o).toUpperCase(Locale.ROOT);
    }
}
