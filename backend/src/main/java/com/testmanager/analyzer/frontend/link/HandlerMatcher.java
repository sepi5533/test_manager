package com.testmanager.analyzer.frontend.link;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.testmanager.analyzer.model.MethodFact;

/**
 * Screen URL → controller method (design 9.2): EXACT, PATH_VAR (Spring {var}, *, **), SUFFIX (.do
 * added or removed), WILDCARD (screen URL with {*}). Several candidates → AMBIGUOUS, none →
 * NO_HANDLER. The HTTP method is compared only when known; a mismatch lowers the confidence. A URL that fits more than
 * {@value #MAX_CANDIDATES} handlers ("/api/v1{*}") says nothing about which one is meant → UNRESOLVED.
 */
public class HandlerMatcher {

    /** Match outcome. {@code candidates} are method IDs (AMBIGUOUS). */
    public record Match(String status, String rule, Long methodId, List<Long> candidates, String confidence) {

        public static Match unresolved() {
            return new Match("UNRESOLVED", null, null, List.of(), "LOW");
        }
    }

    private record Handler(MethodFact method, String path, Pattern pattern, boolean literal) {
    }

    static final int MAX_CANDIDATES = 50;

    private final List<Handler> handlers = new ArrayList<>();
    private final String suffix;

    public HandlerMatcher(List<MethodFact> methods, String urlSuffix) {
        this.suffix = urlSuffix == null || urlSuffix.isBlank() ? null : urlSuffix;
        for (MethodFact m : methods) {
            for (String u : m.getUrlPath().split(",")) {
                String p = u.trim();
                if (p.isEmpty()) {
                    continue;
                }
                p = p.startsWith("/") ? p : "/" + p;
                if (p.length() > 1 && p.endsWith("/")) {
                    p = p.substring(0, p.length() - 1);
                }
                boolean literal = !p.contains("{") && !p.contains("*");
                handlers.add(new Handler(m, p, literal ? null : antPattern(p), literal));
            }
        }
    }

    public Match match(String urlNorm, String httpMethod) {
        if (urlNorm == null) {
            return Match.unresolved();
        }
        String http = httpMethod == null ? null : httpMethod.toUpperCase(Locale.ROOT);
        if (urlNorm.contains(UrlNormalizer.ANY)) {
            // ".../create{*}": a query string or separator glued on (path + sep + params), so the path without it first
            String head = urlNorm.substring(0, urlNorm.length() - UrlNormalizer.ANY.length());
            if (urlNorm.endsWith(UrlNormalizer.ANY) && !head.isEmpty() && !head.endsWith("/")) {
                Match m = match(head, httpMethod);
                if ("MATCHED".equals(m.status())) {
                    return new Match(m.status(), "WILDCARD", m.methodId(), m.candidates(), "MEDIUM");
                }
            }
            Match m = pick(wildcard(urlNorm), http, "WILDCARD", "LOW");
            return m.candidates().size() > MAX_CANDIDATES ? Match.unresolved() : m;
        }
        Match m = pick(exact(urlNorm), http, "EXACT", "HIGH");
        if (!"NO_HANDLER".equals(m.status())) {
            return m;
        }
        m = pick(pathVar(urlNorm), http, "PATH_VAR", "HIGH");
        if (!"NO_HANDLER".equals(m.status())) {
            return m;
        }
        if (suffix != null) {
            String alt = urlNorm.endsWith(suffix) ? urlNorm.substring(0, urlNorm.length() - suffix.length()) : urlNorm + suffix;
            List<Handler> c = exact(alt);
            if (c.isEmpty()) {
                c = pathVar(alt);
            }
            m = pick(c, http, "SUFFIX", "MEDIUM");
        }
        return m;
    }

    private List<Handler> exact(String url) {
        return handlers.stream().filter(h -> h.literal && h.path.equals(url)).toList();
    }

    private List<Handler> pathVar(String url) {
        return handlers.stream().filter(h -> !h.literal && h.pattern.matcher(url).matches()).toList();
    }

    /**
     * Screen URL with {*}. A {*} that is a whole segment (/external/{*} from root + '/' + encodeURIComponent(id)) is
     * first read as one segment, preferring handlers with a path variable there (/external/{id} over /external/export);
     * only when nothing matches that way does a {*} span several segments.
     */
    private List<Handler> wildcard(String url) {
        String[] segs = url.split("/", -1);
        boolean wholeSegment = false;
        for (String s : segs) {
            wholeSegment |= s.equals(UrlNormalizer.ANY);
        }
        if (wholeSegment) {
            List<Handler> one = new ArrayList<>();
            int best = -1;
            for (Handler h : handlers) {
                String[] hs = h.path.split("/", -1);
                if (hs.length != segs.length || !segmentsMatch(segs, hs)) {
                    continue;
                }
                int score = 0;
                for (int i = 0; i < segs.length; i++) {
                    if (segs[i].equals(UrlNormalizer.ANY) && hs[i].startsWith("{")) {
                        score++;
                    }
                }
                if (score > best) {
                    one.clear();
                    best = score;
                }
                if (score == best) {
                    one.add(h);
                }
            }
            if (!one.isEmpty()) {
                return one;
            }
        }
        Pattern p = screenPattern(url);
        return handlers.stream().filter(h -> p.matcher(h.literal ? h.path : h.path.replaceAll("\\{[^}]*}", "x")).matches()
                || (suffix != null && h.literal && !h.path.endsWith(suffix) && p.matcher(h.path + suffix).matches())).toList();
    }

    /** Same segment count: {*} matches any one segment, a handler {var} or * any screen segment, the rest exactly. */
    private static boolean segmentsMatch(String[] url, String[] handler) {
        for (int i = 0; i < url.length; i++) {
            String u = url[i];
            String h = handler[i];
            if (h.contains("**")) {
                return false; // several segments: left to the spanning pattern
            }
            boolean ok;
            if (u.equals(UrlNormalizer.ANY)) {
                ok = !h.isEmpty();
            } else if (u.contains(UrlNormalizer.ANY)) {
                ok = screenPattern(u).matcher(h.replaceAll("\\{[^}]*}", "x")).matches(); // "list{*}" in one segment
            } else {
                ok = antPattern(h).matcher(u).matches(); // literal, {var} or * segment
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private static Match pick(List<Handler> found, String http, String rule, String best) {
        Map<Long, Handler> byMethod = new LinkedHashMap<>();
        found.forEach(h -> byMethod.putIfAbsent(h.method.getMethodId(), h));
        if (byMethod.isEmpty()) {
            return new Match("NO_HANDLER", null, null, List.of(), "LOW");
        }
        List<Handler> c = new ArrayList<>(byMethod.values());
        boolean downgrade = false;
        if (http != null && c.size() >= 1) {
            List<Handler> same = c.stream().filter(h -> accepts(h.method, http)).toList();
            if (!same.isEmpty()) {
                c = same;
            } else {
                downgrade = true;
            }
        }
        if (c.size() > 1 && http == null) {
            List<Handler> get = c.stream().filter(h -> accepts(h.method, "GET")).toList();
            if (get.size() == 1) {
                c = get; // menu entry, link or default form: GET
            }
        }
        if (c.size() > 1) {
            return new Match("AMBIGUOUS", rule, null, c.stream().map(h -> h.method.getMethodId()).toList(), "LOW");
        }
        String conf = best;
        if (downgrade || ("PATH_VAR".equals(rule) && found.size() > 1)) {
            conf = "HIGH".equals(best) ? "MEDIUM" : "LOW";
        }
        return new Match("MATCHED", rule, c.get(0).method.getMethodId(), List.of(), conf);
    }

    private static boolean accepts(MethodFact m, String http) {
        String h = m.getHttpMethod();
        return h == null || h.equals("ANY") || h.equalsIgnoreCase(http);
    }

    /** Spring AntPath / PathPattern: {var} and * = one segment, ** = any segments. */
    static Pattern antPattern(String path) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '{') {
                int e = path.indexOf('}', i);
                String inner = e < 0 ? "" : path.substring(i + 1, e);
                sb.append(inner.startsWith("*") ? ".*" : "[^/]+");
                i = e < 0 ? path.length() : e;
            } else if (c == '*' && i + 1 < path.length() && path.charAt(i + 1) == '*') {
                sb.append(".*");
                i++;
            } else if (c == '*') {
                sb.append("[^/]*");
            } else {
                sb.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(sb.toString());
    }

    /** Screen URL with {*} → regex over handler paths. A {*} spans one or more segments. */
    static Pattern screenPattern(String url) {
        StringBuilder sb = new StringBuilder();
        for (String part : url.split(Pattern.quote(UrlNormalizer.ANY), -1)) {
            if (!sb.isEmpty()) {
                sb.append(".+");
            }
            sb.append(Pattern.quote(part));
        }
        return Pattern.compile(sb.toString());
    }
}
