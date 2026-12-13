package com.testmanager.analyzer.exec.env;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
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

    private static String path(String url) {
        int i = url.indexOf("://");
        int j = i < 0 ? 0 : url.indexOf('/', i + 3);
        return j < 0 ? "" : url.substring(j);
    }
}
