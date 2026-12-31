package com.testmanager.analyzer.frontend.link;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Why an UNLINKED endpoint is or is not taken as used. No screen call matched it, yet a source may still reach it: a
 * screen call whose handler is ambiguous lists it as a candidate, a call with an unknown part ({*}) fits it, or a URL
 * string of the sources builds it (a download link, window.open, a helper returning a URL). Only an endpoint none of
 * these reach is guessed unused. Without URL strings (a JSP RUN, or one analysed before they were collected) the guess
 * falls back to the word rule of {@link ScreenLinkAnalyzer#unusedHints}.
 */
public final class EndpointUsage {

    /** A screen call of the frontend RUN (TB_FE_API_CALL). */
    public record CallRef(String urlNorm, String status, String candidatesJson) {
    }

    /** A URL string of the sources (TB_FE_URL_REF). */
    public record UrlRef(String url, String file, Integer line) {
    }

    /** usageNote: why it is taken as used; unusedHint: why it is guessed unused. One of them is set. */
    public record Verdict(String usageNote, String unusedHint) {
    }

    private static final String ANY = UrlNormalizer.ANY;
    private static final String AMBIGUOUS_NOTE = "모호한 화면 호출의 후보: ";
    private static final String PARTIAL_NOTE = "주소 일부를 알 수 없는 화면 호출과 맞음: ";
    private static final String TEXT_NOTE = "화면 소스에 주소 문자열 있음: ";
    private static final Pattern METHOD_ID = Pattern.compile("\"methodId\"\\s*:\\s*(\\d+)");
    /** A call URL needs this many fixed characters (slashes not counted) to vouch for an endpoint. */
    private static final int MIN_FIXED = 6;

    private EndpointUsage() {
    }

    /** Why an endpoint is unlinked, from its stored notes: URL_TEXT, AMBIGUOUS, PARTIAL, UNUSED or UNKNOWN. */
    public static String cause(String usageNote, String unusedHint) {
        String n = usageNote == null ? "" : usageNote;
        return unusedHint != null ? "UNUSED" : n.startsWith(TEXT_NOTE) ? "URL_TEXT" : n.startsWith(AMBIGUOUS_NOTE) ? "AMBIGUOUS"
                : n.startsWith(PARTIAL_NOTE) ? "PARTIAL" : "UNKNOWN";
    }

    public static Map<Long, Verdict> judge(List<ScreenLinkAnalyzer.Link> links, List<CallRef> calls, List<UrlRef> refs,
                                           Map<Long, String> wordHints) {
        Map<Long, String> ambiguous = new HashMap<>();
        List<Object[]> callPatterns = new ArrayList<>(); // {Pattern, url}
        for (CallRef c : calls) {
            if ("AMBIGUOUS".equals(c.status()) && c.candidatesJson() != null) {
                Matcher m = METHOD_ID.matcher(c.candidatesJson());
                while (m.find()) {
                    ambiguous.putIfAbsent(Long.valueOf(m.group(1)), c.urlNorm());
                }
            }
            String u = c.urlNorm();
            if (u != null && u.contains(ANY) && fixedLength(u) >= MIN_FIXED) {
                callPatterns.add(new Object[] {Pattern.compile(String.join(".*", Arrays.stream(u.split(Pattern.quote(ANY), -1))
                        .map(Pattern::quote).toList())), u});
            }
        }
        List<Object[]> refPatterns = new ArrayList<>(); // {Pattern or null, UrlRef}
        for (UrlRef r : refs) {
            if (r.url() == null) {
                continue;
            }
            if (!r.url().contains(ANY)) {
                refPatterns.add(new Object[] {null, r});
            } else {
                Pattern p = refPattern(r.url());
                if (p != null) {
                    refPatterns.add(new Object[] {p, r});
                }
            }
        }
        Map<Long, Verdict> out = new LinkedHashMap<>();
        for (ScreenLinkAnalyzer.Link l : links) {
            if (!ScreenLinkAnalyzer.UNLINKED.equals(l.status()) || l.urlPath() == null) {
                continue;
            }
            String note = null;
            if (ambiguous.containsKey(l.methodId())) {
                note = AMBIGUOUS_NOTE + ambiguous.get(l.methodId()) + " (후보가 여러 개라 하나로 연결하지 못함)";
            }
            for (String u : l.urlPath().split(",")) {
                if (note != null) {
                    break;
                }
                String url = u.strip();
                List<String> samples = samples(url);
                for (Object[] cp : callPatterns) {
                    if (samples.stream().anyMatch(x -> ((Pattern) cp[0]).matcher(x).matches())) {
                        note = PARTIAL_NOTE + cp[1];
                        break;
                    }
                }
                if (note != null) {
                    break;
                }
                Pattern ant = HandlerMatcher.antPattern(url);
                for (Object[] rp : refPatterns) {
                    UrlRef r = (UrlRef) rp[1];
                    boolean hit = rp[0] == null ? r.url().equals(url) || ant.matcher(r.url()).matches()
                            : samples.stream().anyMatch(x -> ((Pattern) rp[0]).matcher(x).matches());
                    if (hit) {
                        note = TEXT_NOTE + r.url() + " (" + r.file() + (r.line() == null ? "" : ":" + r.line())
                                + ") · 링크·내려받기 등 화면 이벤트와 연결되지 않은 사용";
                        break;
                    }
                }
            }
            if (note != null) {
                out.put(l.methodId(), new Verdict(note, null));
            } else if (!refs.isEmpty()) {
                String word = wordHints.get(l.methodId());
                out.put(l.methodId(), new Verdict(null, "화면 호출과 소스의 주소 문자열 어디에도 이 API와 맞는 것이 없음"
                        + (word == null ? "" : " · " + word)));
            } else if (wordHints.containsKey(l.methodId())) {
                out.put(l.methodId(), new Verdict(null, wordHints.get(l.methodId())));
            }
        }
        return out;
    }

    /**
     * Regex of a URL string with unknown parts, over an endpoint URL whose variables are "x". A {*} between slashes is
     * one segment; one glued to a word ("records{*}") may go on for several, but only after three fixed segments, so
     * "/api/v1{*}" never vouches for every endpoint; a leading {*} needs two fixed segments after it.
     */
    static Pattern refPattern(String r) {
        boolean lead = r.startsWith(ANY + "/");
        String rest = lead ? r.substring(ANY.length()) : r;
        if (lead && Arrays.stream(rest.split("/")).filter(x -> !x.isEmpty() && !x.equals(ANY)).count() < 2) {
            return null;
        }
        String[] parts = rest.split(Pattern.quote(ANY), -1);
        StringBuilder re = new StringBuilder(lead ? ".*" : "");
        StringBuilder fixed = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            re.append(Pattern.quote(parts[i]));
            fixed.append(parts[i]);
            if (i < parts.length - 1) {
                boolean segment = parts[i].endsWith("/") && (parts[i + 1].isEmpty() || parts[i + 1].startsWith("/"));
                boolean deep = Arrays.stream(fixed.toString().split("/")).filter(s -> !s.isEmpty()).count() >= 3;
                re.append(segment ? "[^/]+" : deep ? ".*" : "[^/]*");
            }
        }
        return Pattern.compile(re.toString());
    }

    private static final Pattern VAR = Pattern.compile("\\{([^}:]*)(?::([^}]*))?}");
    private static final Pattern CHOICES = Pattern.compile("[\\w.-]+(\\|[\\w.-]+)+");

    /**
     * Concrete samples of an endpoint URL for the wildcard patterns: a variable becomes "x", one with a fixed set of
     * values ({scope:records|status}) each of them (at most 16 samples).
     */
    static List<String> samples(String url) {
        List<String> out = new ArrayList<>(List.of(""));
        Matcher m = VAR.matcher(url);
        int at = 0;
        while (m.find()) {
            String lit = url.substring(at, m.start());
            List<String> vals = m.group(2) != null && CHOICES.matcher(m.group(2)).matches() ? List.of(m.group(2).split("\\|")) : List.of("x");
            List<String> next = new ArrayList<>();
            for (String o : out) {
                for (String v : vals) {
                    if (next.size() < 16) {
                        next.add(o + lit + v);
                    }
                }
            }
            out = next;
            at = m.end();
        }
        String tail = url.substring(at);
        return out.stream().map(o -> o + tail).toList();
    }

    private static int fixedLength(String u) {
        return u.replace(ANY, "").replace("/", "").length();
    }
}
