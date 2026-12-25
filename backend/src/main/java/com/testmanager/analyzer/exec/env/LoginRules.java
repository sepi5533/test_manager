package com.testmanager.analyzer.exec.env;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * FORM login rules shared by the connection check and the test runner: the password transform some
 * systems apply in the browser before posting, and the judgement of a login response.
 */
public final class LoginRules {

    /** pwTransform values. SHA256_B64 = Base64(lower-hex SHA-256(id + password)), as CryptoJS + Base64.encode do. */
    public static final List<String> TRANSFORMS = List.of("NONE", "SHA256_HEX", "SHA256_B64", "SHA256_ID_HEX", "SHA256_ID_B64");

    private static final Pattern PASSWORD_INPUT = Pattern.compile("<input[^>]+type\\s*=\\s*[\"']?password", Pattern.CASE_INSENSITIVE);

    private LoginRules() {
    }

    /**
     * Password as posted. SHA256_HEX / SHA256_B64 hash the password alone, the _ID_ variants hash
     * id + password (cpms Login.jsp: sha256.update(id); sha256.update(pw)).
     */
    public static String password(String transform, String id, String pw) {
        if (pw == null || transform == null || transform.isBlank() || "NONE".equals(transform)) {
            return pw;
        }
        boolean withId = transform.contains("_ID_");
        String hex = sha256Hex((withId && id != null ? id : "") + pw);
        return transform.endsWith("B64") ? Base64.getEncoder().encodeToString(hex.getBytes(StandardCharsets.UTF_8)) : hex;
    }

    static String sha256Hex(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Why a login response is a failure, or null. Besides HTTP 5xx and the configured fail text (body,
     * redirect target or final URL), a redirect to a "fail"/"error" page and a response that shows a
     * password field again (the login form came back) count as failures.
     */
    public static String failure(int status, String location, String finalUrl, String body, String failText) {
        String loc = location == null ? "" : location;
        String url = finalUrl == null ? "" : finalUrl;
        String b = body == null ? "" : body;
        if (status >= 500) {
            return "HTTP " + status;
        }
        if (failText != null && !failText.isBlank() && (b.contains(failText) || loc.contains(failText) || url.contains(failText))) {
            return "실패 문구 '" + failText + "' 발견";
        }
        String target = (loc + " " + path(url)).toLowerCase(Locale.ROOT);
        if (target.contains("fail") || target.contains("error") || target.contains("denied")) {
            return "실패 화면으로 이동 (" + (loc.isEmpty() ? path(url) : loc) + ")";
        }
        if (PASSWORD_INPUT.matcher(b).find()) {
            return "로그인 화면이 다시 표시됨 (계정·비밀번호·비밀번호 변환 확인)";
        }
        return null;
    }

    /**
     * Why a JSON login API response is a failure, or null: HTTP 4xx/5xx (with the error message the body
     * gives), {"success": false}, an MFA challenge instead of a session ({"mfaRequired": true}), or the
     * configured fail text.
     */
    public static String jsonFailure(int status, String body, String failText) {
        String b = body == null ? "" : body;
        Map<String, Object> m = parse(b);
        if (status >= 400) {
            String msg = m == null ? null : str(dig(m, "error", "message"), str(m.get("message"), null));
            return "HTTP " + status + (msg == null ? "" : " · " + cut(msg));
        }
        if (failText != null && !failText.isBlank() && b.contains(failText)) {
            return "실패 문구 '" + failText + "' 발견";
        }
        if (m != null && Boolean.FALSE.equals(m.get("success"))) {
            String msg = str(dig(m, "error", "message"), null);
            return "응답 success=false" + (msg == null ? "" : " · " + cut(msg));
        }
        if (m != null && (Boolean.TRUE.equals(m.get("mfaRequired")) || Boolean.TRUE.equals(dig(m, "data", "mfaRequired")))) {
            return "MFA(추가 인증)가 필요한 계정입니다 (MFA를 쓰지 않는 테스트 계정 필요)";
        }
        return null;
    }

    /**
     * CSRF header and token from the response of the token URL: JSON {headerName, token} at the root or under
     * data (Spring Security CsrfToken), else the XSRF-TOKEN cookie (Angular / axios convention, header
     * X-XSRF-TOKEN). Null when neither is there.
     */
    public static String[] csrf(String body, Map<String, String> cookies) {
        Map<String, Object> m = parse(body == null ? "" : body);
        if (m != null) {
            for (Map<String, Object> o : List.of(m, m.get("data") instanceof Map<?, ?> d ? cast(d) : Map.<String, Object>of())) {
                String token = str(o.get("token"), str(o.get("csrfToken"), null));
                if (token != null) {
                    return new String[] {str(o.get("headerName"), str(o.get("header"), "X-CSRF-TOKEN")), token};
                }
            }
        }
        if (cookies != null) {
            for (Map.Entry<String, String> c : cookies.entrySet()) {
                if (c.getKey().equalsIgnoreCase("XSRF-TOKEN") && c.getValue() != null && !c.getValue().isBlank()) {
                    return new String[] {"X-XSRF-TOKEN", java.net.URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8)};
                }
            }
        }
        return null;
    }

    /** Methods that change state and so carry the CSRF header. */
    public static boolean csrfMethod(String method) {
        return method != null && !List.of("GET", "HEAD", "OPTIONS", "TRACE").contains(method.toUpperCase(Locale.ROOT));
    }

    private static Map<String, Object> parse(String body) {
        String t = body.strip();
        if (!t.startsWith("{")) {
            return null;
        }
        try {
            return com.testmanager.analyzer.common.JsonUtil.toMap(t);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Map<?, ?> m) {
        return (Map<String, Object>) m;
    }

    private static Object dig(Map<String, Object> m, String a, String b) {
        return m.get(a) instanceof Map<?, ?> x ? x.get(b) : null;
    }

    private static String str(Object o, String dflt) {
        return o == null || String.valueOf(o).isBlank() ? dflt : String.valueOf(o);
    }

    private static String cut(String s) {
        return s.length() > 200 ? s.substring(0, 200) + "…" : s;
    }

    private static String path(String url) {
        int i = url.indexOf("://");
        int j = i < 0 ? 0 : url.indexOf('/', i + 3);
        return j < 0 ? "" : url.substring(j);
    }
}
