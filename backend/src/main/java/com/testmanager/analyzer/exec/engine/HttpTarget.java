package com.testmanager.analyzer.exec.engine;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

/**
 * HTTP access to the application under test for one TC (step5 5.2, 5.3, 7.2): cookie session kept in
 * the {@link ExecContext}, FORM (form or JSON body) / COOKIE / HEADER authentication, CSRF token of the session, allowed-host check before every
 * request (redirects included), login-page redirect = session expired.
 */
public class HttpTarget {

    public record Response(int status, String url, String location, Map<String, List<String>> headers, String body,
                           long elapsedMs) {
    }

    /** Connection failure / host violation: the step is BLOCK, not FAIL. */
    public static final class Blocked extends Exception {
        public Blocked(String m) {
            super(m);
        }
    }

    private static final int MAX_REDIRECTS = 5;
    private final EnvRuntime env;
    private final ExecContext ctx;
    private final HttpClient http;
    private boolean noAuth;

    public HttpTarget(EnvRuntime env, ExecContext ctx) {
        this.env = env;
        this.ctx = ctx;
        // HTTP/1.1: the default h2c upgrade request hangs on dev servers (Vite answers Upgrade only for its HMR socket)
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(Math.min(10, env.timeoutSec())))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    /** Requests with no session and no authentication header, as a visitor who has not logged in sends them. */
    HttpTarget anonymous() {
        HttpTarget t = new HttpTarget(env, new ExecContext());
        t.noAuth = true;
        return t;
    }

    public String absolute(String url) {
        if (url == null || url.isBlank()) {
            return env.baseUrl();
        }
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return env.baseUrl() + (url.startsWith("/") ? "" : "/") + url;
    }

    /** Logs in when the environment needs it and the TC has no session yet. */
    public Map<String, Object> ensureLogin() throws Blocked {
        if (ctx.loggedIn) {
            return null;
        }
        Map<String, Object> rec = new LinkedHashMap<>();
        switch (env.authKind()) {
            case "FORM" -> {
                String loginUrl = env.str("loginUrl", null);
                String id = env.str("loginId", null);
                if (loginUrl == null || id == null || env.loginPassword() == null) {
                    throw new Blocked("로그인 설정(주소·계정·비밀번호)이 테스트 환경에 없습니다");
                }
                // CSRF-protected login API (Spring Security): the session's token before the login request
                refreshCsrf(rec);
                boolean json = "JSON".equalsIgnoreCase(env.str("bodyType", "FORM"));
                Map<String, Object> form = new LinkedHashMap<>();
                form.put(env.str("idField", "userId"), id);
                form.put(env.str("pwField", "password"), com.testmanager.analyzer.exec.env.LoginRules.password(env.str("pwTransform", null), id,
                        env.loginPassword()));
                Response first = send("POST", absolute(loginUrl), json ? "json" : "form", form, false);
                String fail = env.str("failText", null);
                String ok = env.str("successText", null);
                String why = json ? com.testmanager.analyzer.exec.env.LoginRules.jsonFailure(first.status(), first.body(), fail)
                        : com.testmanager.analyzer.exec.env.LoginRules.failure(first.status(), first.location(), first.url(), first.body(), fail);
                Response r = why == null && first.status() >= 300 && first.status() < 400 && first.location() != null
                        ? send("GET", URI.create(first.url()).resolve(first.location()).toString(), "form", Map.of(), true) : first;
                if (why == null && r != first) {
                    why = com.testmanager.analyzer.exec.env.LoginRules.failure(r.status(), null, r.url(), r.body(), fail);
                }
                rec.put("status", first.status());
                rec.put("location", first.location());
                if (why != null) {
                    throw new Blocked("로그인 실패 (HTTP " + first.status() + ", " + why + ")");
                }
                if (ok != null && !r.body().contains(ok) && (r.location() == null || !r.location().contains(ok))) {
                    rec.put("warning", "성공 문구 '" + ok + "' 확인 안 됨");
                }
            }
            case "COOKIE" -> {
                if (env.authValue() == null) {
                    throw new Blocked("인증 쿠키 값이 테스트 환경에 없습니다");
                }
                String v = env.authValue();
                String name = env.str("cookieName", null);
                if (!v.contains("=") && name != null) {
                    v = name + "=" + v;
                }
                for (String part : v.split(";")) {
                    int eq = part.indexOf('=');
                    if (eq > 0) {
                        ctx.cookies.put(part.substring(0, eq).strip(), part.substring(eq + 1).strip());
                    }
                }
            }
            default -> {
                // NONE / HEADER: nothing to do before the first request
            }
        }
        // the login changes the session and with it the token (Spring rotates it on authentication)
        refreshCsrf(rec);
        ctx.loggedIn = true;
        rec.put("authKind", env.authKind());
        return rec;
    }

    /** Reads the session's CSRF token from the environment's csrfUrl (none configured: nothing to do). */
    private void refreshCsrf(Map<String, Object> rec) throws Blocked {
        String url = env.str("csrfUrl", null);
        if (url == null || url.isBlank()) {
            return;
        }
        Response r = send("GET", absolute(url), "query", Map.of(), false);
        String[] t = r.status() < 400 ? com.testmanager.analyzer.exec.env.LoginRules.csrf(r.body(), ctx.cookies) : null;
        if (t == null) {
            throw new Blocked("CSRF 토큰을 받지 못했습니다 (HTTP " + r.status() + ", " + url + ")");
        }
        ctx.csrfHeader = t[0];
        ctx.csrfToken = t[1];
        rec.put("csrfHeader", t[0]);
    }

    /**
     * @param encoding form | json | query
     * @param follow   follow redirects inside the allowed hosts
     */
    public Response send(String method, String url, String encoding, Map<String, Object> params, boolean follow) throws Blocked {
        String m = method.toUpperCase(Locale.ROOT);
        String target = url;
        String body = null;
        String contentType = null;
        Map<String, Object> p = params == null ? Map.of() : params;
        if ("GET".equals(m) || "DELETE".equals(m) || "query".equals(encoding)) {
            String q = form(p);
            if (!q.isEmpty()) {
                target += (target.contains("?") ? "&" : "?") + q;
            }
        } else if ("json".equals(encoding)) {
            body = com.testmanager.analyzer.common.JsonUtil.toJson(com.testmanager.analyzer.testgen.data.InputAssembler.nest(p));
            contentType = "application/json; charset=UTF-8";
        } else {
            body = form(p);
            contentType = "application/x-www-form-urlencoded; charset=UTF-8";
        }
        long t0 = System.currentTimeMillis();
        Response r = exchange(m, target, contentType, body);
        int hops = 0;
        while (follow && r.status() >= 300 && r.status() < 400 && r.location() != null && hops++ < MAX_REDIRECTS) {
            String next = URI.create(r.url()).resolve(r.location()).toString();
            r = exchange("GET", next, null, null);
        }
        return new Response(r.status(), r.url(), r.location(), r.headers(), r.body(), System.currentTimeMillis() - t0);
    }

    private Response exchange(String method, String url, String contentType, String body) throws Blocked {
        URI u;
        try {
            u = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new Blocked("주소 형식 오류: " + url);
        }
        if (!env.hostAllowed(u)) {
            throw new Blocked("허용 호스트 밖의 주소: " + u.getHost());
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(env.timeoutSec()))
                .header("User-Agent", "TestManager-Exec").header("Accept", "text/html,application/json,*/*");
        if (!ctx.cookies.isEmpty()) {
            StringJoiner j = new StringJoiner("; ");
            ctx.cookies.forEach((k, v) -> j.add(k + "=" + v));
            b.header("Cookie", j.toString());
        }
        if (!noAuth && "HEADER".equals(env.authKind()) && env.authValue() != null) {
            b.header(env.str("headerName", "Authorization"), env.authValue());
        }
        if (contentType != null) {
            b.header("Content-Type", contentType);
        }
        if (ctx.csrfToken != null && com.testmanager.analyzer.exec.env.LoginRules.csrfMethod(method)) {
            b.header(ctx.csrfHeader, ctx.csrfToken);
        }
        HttpRequest.BodyPublisher pub = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        b.method(method, pub);
        long t0 = System.currentTimeMillis();
        try {
            HttpResponse<byte[]> res = http.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
            for (String sc : res.headers().allValues("Set-Cookie")) {
                String nv = sc.split(";", 2)[0];
                int eq = nv.indexOf('=');
                if (eq > 0) {
                    ctx.cookies.put(nv.substring(0, eq).strip(), nv.substring(eq + 1).strip());
                }
            }
            String text = decode(res.body(), res.headers().firstValue("Content-Type").orElse(""));
            return new Response(res.statusCode(), url, res.headers().firstValue("Location").orElse(null), res.headers().map(), text,
                    System.currentTimeMillis() - t0);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Blocked("중단됨");
        } catch (java.net.http.HttpTimeoutException e) {
            throw new Blocked("응답 시간 초과 (" + env.timeoutSec() + "초)");
        } catch (java.io.IOException e) {
            throw new Blocked("연결 실패: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage())
                    + " (대상 서버 " + env.baseUrl() + "가 실행 중인지 확인)");
        }
    }

    /** True when the response is the login page (session expired / not logged in). */
    public boolean loginPage(Response r) {
        String loginUrl = env.str("loginPage", env.str("loginUrl", null));
        if (loginUrl == null) {
            return false;
        }
        String path = loginUrl.replaceAll("^https?://[^/]+", "");
        String key = path.contains("?") ? path.substring(0, path.indexOf('?')) : path;
        return (r.location() != null && r.location().contains(key) && !r.url().contains(key))
                || (r.url() != null && r.url().contains(key) && !key.isBlank() && r.status() == 200 && looksLikeLogin(r.body()))
                || (r.status() == 200 && looksLikeLogin(r.body()) && loginMarkers(r.body())); // server-side forward to the login view
    }

    /** A password field alone is not enough (password-change screens): also the login form's field names or a login title. */
    private boolean loginMarkers(String body) {
        String b = body == null ? "" : body;
        String low = b.toLowerCase(Locale.ROOT);
        String pw = env.str("pwField", null);
        String id = env.str("idField", null);
        return (pw != null && b.contains("name=\"" + pw + "\"")) || (id != null && b.contains("name=\"" + id + "\""))
                || low.contains("j_password") || java.util.regex.Pattern.compile("<title>[^<]*(login|로그인)[^<]*</title>").matcher(low).find();
    }

    private static boolean looksLikeLogin(String body) {
        String b = body == null ? "" : body.toLowerCase(Locale.ROOT);
        return b.contains("type=\"password\"") || b.contains("type='password'");
    }

    private static String decode(byte[] bytes, String contentType) {
        String ct = contentType.toLowerCase(Locale.ROOT);
        java.nio.charset.Charset cs = StandardCharsets.UTF_8;
        int i = ct.indexOf("charset=");
        if (i >= 0) {
            try {
                cs = java.nio.charset.Charset.forName(ct.substring(i + 8).replaceAll("[;\\s\"].*$", ""));
            } catch (RuntimeException e) {
                // keep UTF-8
            }
        } else if (bytes != null && !validUtf8(bytes)) {
            cs = java.nio.charset.Charset.forName("MS949");
        }
        return bytes == null ? "" : new String(bytes, cs);
    }

    private static boolean validUtf8(byte[] b) {
        try {
            StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(b));
            return true;
        } catch (java.nio.charset.CharacterCodingException e) {
            return false;
        }
    }

    public static String form(Map<String, Object> flat) {
        StringJoiner j = new StringJoiner("&");
        flat.forEach((k, v) -> {
            if (v instanceof List<?> l) {
                for (Object o : l) {
                    j.add(enc(k) + "=" + enc(o == null ? "" : String.valueOf(o)));
                }
            } else {
                j.add(enc(k) + "=" + enc(v == null ? "" : String.valueOf(v)));
            }
        });
        return j.toString();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
