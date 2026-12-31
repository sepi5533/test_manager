package com.testmanager.analyzer.exec.engine;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Judges the response of an API step that says what it expects ({@code target.expect.outcome}, 테스트기능고도화설계서 5.2).
 * A server error is never "refused as expected", and an empty answer is never a pass by itself: a person says whether the
 * data is really empty. No HTTP access here.
 */
public final class ApiExpect {

    /** The answer is a normal one and holds data. */
    public static final String OK = "OK";
    /** The input is wrong: the server has to say so. */
    public static final String REFUSED = "REFUSED";
    /** The request carries no login. */
    public static final String NO_LOGIN = "NO_LOGIN";
    /** The key does not exist: refused or empty. */
    public static final String NOT_FOUND = "NOT_FOUND";
    /** Whatever the answer, the server handles it. */
    public static final String NO_ERROR = "NO_ERROR";

    /** successPath / successValue: where a JSON answer says it worked (null: the HTTP status decides). */
    public record Rules(String successPath, String successValue, Predicate<String> masked) {

        public static Rules of(AnalyzerProperties.Target t) {
            String[] ok = (t.getApiSuccess() == null ? "" : t.getApiSuccess()).split("=", 2);
            return new Rules(ok.length == 2 ? ok[0].strip() : null, ok.length == 2 ? ok[1].strip() : null, DbSnapshot.globs(t.getMaskColumns()));
        }
    }

    record Verdict(String status, String message) {
    }

    private static final Pattern VAR = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_.]*)(?::((?:[^{}]|\\{[^{}]*})*))?}");
    private static final Pattern TOTAL = Pattern.compile("(?i)total(count|elements|cnt|rows)?|count|totcnt");

    private ApiExpect() {
    }

    // ------------------------------------------------------------------ request

    /** Variables of a mapping URL with the pattern after the colon ({scope:a|b} → scope, "a|b"); null pattern when there is none. */
    public static Map<String, String> variables(String url) {
        Map<String, String> out = new LinkedHashMap<>();
        Matcher m = VAR.matcher(url);
        while (m.find()) {
            out.put(m.group(1), m.group(2));
        }
        return out;
    }

    /** First URL of a mapping list: "/a/{n:\\d{1,3}},/b" is cut at the comma outside the braces only. */
    public static String firstUrl(String urls) {
        int depth = 0;
        for (int i = 0; i < urls.length(); i++) {
            char c = urls.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
            } else if (c == ',' && depth == 0) {
                return urls.substring(0, i).strip();
            }
        }
        return urls.strip();
    }

    /** Puts the values into the URL and takes them out of {@code params}. */
    static String fill(String url, Map<String, Object> params) {
        Matcher m = VAR.matcher(url);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object v = params.remove(m.group(1));
            if (v == null) {
                throw new IllegalArgumentException("경로 변수 값 없음: {" + m.group(1) + "}");
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(URLEncoder.encode(String.valueOf(v), StandardCharsets.UTF_8).replace("+", "%20")));
        }
        return m.appendTail(sb).toString();
    }

    // ------------------------------------------------------------------ judgement

    static Verdict judge(String outcome, HttpTarget.Response r, boolean loginPage, Rules rules, List<String> errorPatterns) {
        int st = r.status();
        String http = "HTTP " + st;
        if (st >= 500) {
            return new Verdict("FAIL", "서버 오류 " + http + (REFUSED.equals(outcome) || NOT_FOUND.equals(outcome) ? " (거부가 아니라 처리하지 못한 오류)" : "")
                    + reason(r));
        }
        boolean unknownUser = st == 401 || loginPage;
        if (NO_LOGIN.equals(outcome)) {
            if (unknownUser || st == 403) {
                return new Verdict("PASS", "로그인하지 않은 요청이 거부됨: " + (loginPage ? "로그인 화면으로 이동" : http));
            }
            if (st >= 300) {
                return new Verdict("WAIT", "로그인하지 않은 요청에 " + http + (r.location() == null ? "" : " → " + r.location()) + " 응답. 차단인지 확인하세요");
            }
            return refusedInBody(r, rules) ? new Verdict("PASS", "로그인하지 않은 요청이 거부됨: " + http + reason(r))
                    : new Verdict("FAIL", "로그인하지 않아도 정상 응답함: " + http);
        }
        if (unknownUser) {
            return new Verdict("BLOCK", "로그인이 인정되지 않아 확인하지 못함: " + (loginPage ? "로그인 화면으로 이동" : http));
        }
        if (st == 403) {
            return new Verdict("BLOCK", "테스트 계정에 이 기능의 권한이 없어 확인하지 못함: " + http + reason(r));
        }
        String hit = errorPatterns.stream().filter(p -> r.body() != null && r.body().contains(p)).findFirst().orElse(null);
        boolean refused = st >= 400 || refusedInBody(r, rules) || hit != null;
        Integer rows = refused ? null : rows(r);
        String got = rows == null ? "" : rows < 0 ? " · 파일 또는 본문 응답" : " · 조회 결과 " + rows + "건";
        return switch (outcome) {
            case REFUSED -> refused ? new Verdict("PASS", "잘못된 입력이 거부됨: " + http + reason(r))
                    : new Verdict("FAIL", "잘못된 입력인데 정상 응답함: " + http + got);
            case NOT_FOUND -> refused ? new Verdict("PASS", "없는 대상으로 응답함: " + http + reason(r))
                    : rows == 0 ? new Verdict("PASS", "없는 대상으로 응답함: " + http + got)
                    : new Verdict("WAIT", "없는 값으로 요청했는데 내용이 있는 응답을 받음: " + http + got + ". 맞는 동작인지 확인하세요");
            case NO_ERROR -> new Verdict("PASS", "오류 없이 처리함: " + http + (refused ? " 거부" + reason(r) : got));
            default -> st >= 300 || refused ? new Verdict("FAIL", "정상 응답이 아님: " + http + (hit == null ? "" : " · 오류 문구 '" + hit + "'") + reason(r))
                    : rows == 0 ? new Verdict("WAIT", http + " 정상 응답이지만 조회 결과가 0건. 데이터가 없는 것이 맞는지 확인하세요")
                    : new Verdict("PASS", http + " 정상 응답" + got);
        };
    }

    private static boolean refusedInBody(HttpTarget.Response r, Rules rules) {
        if (rules.successPath() == null || !(json(r) instanceof Map<?, ?>)) {
            return false;
        }
        Object v = TcRunner.jsonPath(r.body(), rules.successPath());
        return v != null && !String.valueOf(v).equalsIgnoreCase(rules.successValue());
    }

    /** Message of a refused JSON answer, wherever the usual names hold it. */
    private static String reason(HttpTarget.Response r) {
        if (json(r) instanceof Map<?, ?>) {
            for (String p : List.of("error.message", "message", "detail", "error.code", "error")) {
                Object v = TcRunner.jsonPath(r.body(), p);
                if (v != null && !String.valueOf(v).isBlank()) {
                    return " · " + Masker.text(ExecAi.cut(String.valueOf(v), 200));
                }
            }
        }
        return "";
    }

    /**
     * Rows of a normal answer: the length of the list, the total of a page, 1 for one object, 0 for nothing; -1 when the body is
     * not JSON (a file, a page).
     */
    static int rows(HttpTarget.Response r) {
        if (r.body() == null || r.body().isBlank()) {
            return 0;
        }
        Object j = json(r);
        if (j == null) {
            return -1;
        }
        if (j instanceof Map<?, ?> m && m.containsKey("success")) {
            j = m.get("data"); // the usual envelope {success, data}
        }
        return count(j);
    }

    private static int count(Object j) {
        if (j == null || "".equals(j)) {
            return 0;
        }
        if (j instanceof List<?> l) {
            return l.size();
        }
        if (j instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (e.getValue() instanceof Number n && TOTAL.matcher(String.valueOf(e.getKey())).matches()) {
                    return n.intValue();
                }
            }
            List<List<?>> lists = new ArrayList<>();
            m.values().forEach(v -> {
                if (v instanceof List<?> l) {
                    lists.add(l);
                }
            });
            boolean page = lists.size() == 1 && m.values().stream().noneMatch(v -> v instanceof Map<?, ?>)
                    && m.keySet().stream().map(String::valueOf).anyMatch(k -> k.toLowerCase(Locale.ROOT).matches("page|size|page(no|size|number)|hasnext|offset"));
            return page ? lists.get(0).size() : m.isEmpty() ? 0 : 1;
        }
        return 1;
    }

    private static Object json(HttpTarget.Response r) {
        String t = r.body() == null ? "" : r.body().strip();
        try {
            return t.startsWith("{") ? JsonUtil.toMap(t) : t.startsWith("[") ? JsonUtil.toList(t) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ what is kept

    /** Body as it may be stored: hidden fields masked, a file only named. */
    static String body(HttpTarget.Response r, Rules rules, int max) {
        Object j = json(r);
        if (j != null) {
            String s = JsonUtil.toJson(mask(null, j, rules.masked()));
            return Masker.text(s.length() > max ? s.substring(0, max) : s);
        }
        String type = String.join(",", r.headers().getOrDefault("content-type", List.of())).toLowerCase(Locale.ROOT);
        String b = r.body() == null ? "" : r.body();
        if (!b.isEmpty() && !type.contains("text") && !type.contains("json") && !type.contains("xml;") && !type.endsWith("/xml")) {
            return "(파일 응답: " + (type.isBlank() ? "형식 모름" : type) + ")";
        }
        return Masker.text(b.length() > max ? b.substring(0, max) : b);
    }

    /** A field is hidden when its name, or its name written as a column (userNm → USER_NM), fits a mask pattern. */
    private static Object mask(String key, Object v, Predicate<String> masked) {
        if (key != null && v != null && !(v instanceof Map<?, ?>) && !(v instanceof List<?>)
                && (Masker.secretKey(key) || masked.test(key) || masked.test(key.replaceAll("([a-z0-9])([A-Z])", "$1_$2")))) {
            return Masker.MASK;
        }
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, x) -> out.put(String.valueOf(k), mask(String.valueOf(k), x, masked)));
            return out;
        }
        if (v instanceof List<?> l) {
            List<Object> out = new ArrayList<>();
            l.forEach(x -> out.add(mask(key, x, masked)));
            return out;
        }
        return v;
    }
}
