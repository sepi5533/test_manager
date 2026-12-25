package com.testmanager.analyzer.exec.env;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Test environments = the servers a test runs against (step5_autotest_design_plan 5.1). Production is never
 * registered: ENV_KIND PROD is refused, the registrant confirms it is not production, and the Test Manager's own
 * addresses (backend / frontend) are refused so a test can never run against Test Manager itself.
 * Secrets (login password, cookie / header value, DB password) are write-only.
 */
@Service
public class TestEnvService {

    private static final Logger log = LoggerFactory.getLogger(TestEnvService.class);

    static final List<String> KINDS = List.of("DEV", "TEST", "STAGE");
    static final List<String> AUTH_KINDS = List.of("NONE", "FORM", "COOKIE", "HEADER");
    static final List<String> DB_MODES = List.of("GLOBAL", "OWN", "NONE");
    static final List<String> CLEANUP = List.of("L1", "L2", "L3");
    static final List<String> SECRET_KINDS = List.of("LOGIN_PASSWORD", "AUTH_VALUE", "DB_PASSWORD");
    static final List<String> AUTH_FIELDS = List.of("loginUrl", "idField", "pwField", "loginId", "successText", "failText", "pwTransform",
            "headerName", "cookieName", "bodyType", "csrfUrl");
    static final List<String> BODY_TYPES = List.of("FORM", "JSON");
    private static final Pattern SCHEMA = Pattern.compile("^[A-Za-z][A-Za-z0-9_$#]{0,127}$");
    private static final Set<String> LOOPBACK = Set.of("localhost", "127.0.0.1", "::1", "[::1]", "0.0.0.0");

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;
    private final int serverPort;
    private final String corsOrigins;
    /** Secrets are stored AES-GCM encrypted (system_info_manager 5.6, Q3). */
    private final com.testmanager.analyzer.system.SecretCipher cipher;

    public TestEnvService(DataSource dataSource, AnalyzerProperties props, int serverPort, String corsOrigins) {
        this(dataSource, props, serverPort, corsOrigins, new com.testmanager.analyzer.system.SecretCipher(props));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public TestEnvService(DataSource dataSource, AnalyzerProperties props, @Value("${server.port:8080}") int serverPort,
                          @Value("${app.cors.allowed-origins:}") String corsOrigins, com.testmanager.analyzer.system.SecretCipher cipher) {
        this.cipher = cipher;
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
        this.serverPort = serverPort;
        this.corsOrigins = corsOrigins;
    }

    // ------------------------------------------------------------ read

    public Map<String, Object> list(String projectCode, boolean includeDeleted) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM TB_TEST_ENV WHERE PROJECT_CODE = :p" + (includeDeleted ? "" : " AND USE_YN = 'Y'") + " ORDER BY ENV_NAME",
                new MapSqlParameterSource("p", projectCode));
        Map<Long, Set<String>> secrets = secretKinds(rows.stream().map(r -> num(r.get("ENV_ID"))).toList());
        List<Map<String, Object>> envs = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            envs.add(view(r, secrets.getOrDefault(num(r.get("ENV_ID")), Set.of())));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("projectCode", projectCode);
        out.put("envs", envs);
        out.put("blockedAddresses", selfAddresses());
        return out;
    }

    public Map<String, Object> get(long envId) {
        Map<String, Object> r = row(envId);
        return view(r, secretKinds(List.of(envId)).getOrDefault(envId, Set.of()));
    }

    /** Active environment of a project (for the scenario screen); null when not found or deleted. */
    public Map<String, Object> activeEnv(long envId, String projectCode) {
        List<Map<String, Object>> r = jdbc.queryForList(
                "SELECT ENV_ID, ENV_NAME, ENV_KIND, BASE_URL FROM TB_TEST_ENV WHERE ENV_ID = :id AND PROJECT_CODE = :p AND USE_YN = 'Y'",
                new MapSqlParameterSource("id", envId).addValue("p", projectCode));
        return r.isEmpty() ? null : r.get(0);
    }

    public List<Map<String, Object>> activeEnvs(String projectCode) {
        return jdbc.queryForList("SELECT ENV_ID, ENV_NAME, ENV_KIND, BASE_URL, LAST_CHECK_OK FROM TB_TEST_ENV "
                + "WHERE PROJECT_CODE = :p AND USE_YN = 'Y' ORDER BY ENV_NAME", new MapSqlParameterSource("p", projectCode))
                .stream().map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("envId", num(r.get("ENV_ID")));
                    m.put("envName", r.get("ENV_NAME"));
                    m.put("envKind", r.get("ENV_KIND"));
                    m.put("baseUrl", r.get("BASE_URL"));
                    m.put("lastCheckOk", r.get("LAST_CHECK_OK"));
                    return m;
                }).toList();
    }

    // ------------------------------------------------------------ save

    @Transactional
    public Map<String, Object> create(String projectCode, Map<String, Object> body, String user) {
        if (projectCode == null || projectCode.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "프로젝트 코드 필요");
        }
        if (!Boolean.TRUE.equals(body.get("notProdConfirmed"))) {
            throw new AnalyzerException(ErrorCode.API_001, "운영(PROD) 환경이 아님을 확인해야 등록할 수 있습니다 (notProdConfirmed)");
        }
        Map<String, Object> v = values(body, null);
        uniqueName(projectCode, (String) v.get("envName"), null);
        MapSqlParameterSource p = params(v).addValue("p", projectCode.strip()).addValue("u", user);
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update("INSERT INTO TB_TEST_ENV (PROJECT_CODE, ENV_NAME, ENV_KIND, BASE_URL, HEALTH_PATH, ALLOWED_HOSTS, AUTH_KIND, AUTH_JSON, "
                + "DB_MODE, DB_URL, DB_USERNAME, DEFAULT_SCHEMA, ERROR_PATTERNS, VARS_JSON, MAX_PARALLEL, REQUEST_TIMEOUT_SEC, CLEANUP_LEVEL, "
                + "DESCRIPTION, NOT_PROD_CONFIRMED_BY, NOT_PROD_CONFIRMED_AT, REG_ID) VALUES (:p, :envName, :envKind, :baseUrl, :healthPath, "
                + ":allowedHosts, :authKind, :authJson, :dbMode, :dbUrl, :dbUsername, :defaultSchema, :errorPatterns, :varsJson, :maxParallel, "
                + ":requestTimeoutSec, :cleanupLevel, :description, :u, SYSTIMESTAMP, :u)", p, key, new String[] {"ENV_ID"});
        long envId = key.getKey().longValue();
        secrets(envId, body, user);
        log.info("test env {} '{}' ({}) registered for {} by {}", envId, v.get("envName"), v.get("baseUrl"), projectCode, user);
        return get(envId);
    }

    @Transactional
    public Map<String, Object> update(long envId, Map<String, Object> body, String user) {
        Map<String, Object> cur = row(envId);
        if (!"Y".equals(cur.get("USE_YN"))) {
            throw new AnalyzerException(ErrorCode.TGEN_007, "삭제된 환경은 수정할 수 없습니다");
        }
        Map<String, Object> v = values(body, cur);
        boolean urlChanged = !String.valueOf(cur.get("BASE_URL")).equals(v.get("baseUrl"));
        boolean confirmed = Boolean.TRUE.equals(body.get("notProdConfirmed"));
        if (urlChanged && !confirmed) {
            throw new AnalyzerException(ErrorCode.API_001, "기준 주소를 바꾸면 운영(PROD) 환경이 아님을 다시 확인해야 합니다 (notProdConfirmed)");
        }
        uniqueName((String) cur.get("PROJECT_CODE"), (String) v.get("envName"), envId);
        MapSqlParameterSource p = params(v).addValue("id", envId).addValue("u", user).addValue("conf", confirmed ? "Y" : "N");
        jdbc.update("UPDATE TB_TEST_ENV SET ENV_NAME = :envName, ENV_KIND = :envKind, BASE_URL = :baseUrl, HEALTH_PATH = :healthPath, "
                + "ALLOWED_HOSTS = :allowedHosts, AUTH_KIND = :authKind, AUTH_JSON = :authJson, DB_MODE = :dbMode, DB_URL = :dbUrl, "
                + "DB_USERNAME = :dbUsername, DEFAULT_SCHEMA = :defaultSchema, ERROR_PATTERNS = :errorPatterns, VARS_JSON = :varsJson, "
                + "MAX_PARALLEL = :maxParallel, REQUEST_TIMEOUT_SEC = :requestTimeoutSec, CLEANUP_LEVEL = :cleanupLevel, "
                + "DESCRIPTION = :description, NOT_PROD_CONFIRMED_BY = CASE WHEN :conf = 'Y' THEN :u ELSE NOT_PROD_CONFIRMED_BY END, "
                + "NOT_PROD_CONFIRMED_AT = CASE WHEN :conf = 'Y' THEN SYSTIMESTAMP ELSE NOT_PROD_CONFIRMED_AT END, "
                + "LAST_CHECK_OK = NULL, LAST_CHECK_AT = NULL, LAST_CHECK_MSG = NULL, MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE ENV_ID = :id", p);
        secrets(envId, body, user);
        log.info("test env {} updated by {}", envId, user);
        return get(envId);
    }

    /** Soft delete: results and execution choices that refer to it keep the reference. */
    @Transactional
    public Map<String, Object> delete(long envId, String user) {
        row(envId);
        jdbc.update("UPDATE TB_TEST_ENV SET USE_YN = 'N', MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE ENV_ID = :id",
                new MapSqlParameterSource("id", envId).addValue("u", user));
        int prefs = jdbc.update("UPDATE TB_TEST_EXEC_PREF SET ENV_ID = NULL, MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE ENV_ID = :id",
                new MapSqlParameterSource("id", envId).addValue("u", user));
        jdbc.update("DELETE FROM TB_TEST_ENV_SECRET WHERE ENV_ID = :id", new MapSqlParameterSource("id", envId));
        log.info("test env {} deleted by {} ({} execution choice(s) released)", envId, user, prefs);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("envId", envId);
        out.put("deleted", true);
        out.put("releasedPrefs", prefs);
        return out;
    }

    // ------------------------------------------------------------ connection check (E3)

    public Map<String, Object> check(long envId) {
        Map<String, Object> r = row(envId);
        Map<String, Object> v = view(r, Set.of());
        Map<String, String> sec = secretValues(envId);
        List<Map<String, Object>> steps = new ArrayList<>();
        int timeout = ((Number) r.get("REQUEST_TIMEOUT_SEC")).intValue();
        List<String> allowed = allowedHosts((String) r.get("ALLOWED_HOSTS"), (String) r.get("BASE_URL"));

        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        // HTTP/1.1: the default h2c upgrade request hangs on dev servers (Vite answers Upgrade only for its HMR socket)
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(Math.min(timeout, 10)))
                .followRedirects(HttpClient.Redirect.NEVER).cookieHandler(cookies).build();

        // 1. server reachable
        String base = stripSlash((String) r.get("BASE_URL"));
        String health = (String) r.get("HEALTH_PATH");
        steps.add(httpStep("SERVER", "서버 응답", http, base + path(health), "GET", null, null, timeout, allowed, null, null));

        // 2. login
        String authKind = (String) r.get("AUTH_KIND");
        @SuppressWarnings("unchecked")
        Map<String, Object> auth = (Map<String, Object>) v.get("auth");
        if ("FORM".equals(authKind)) {
            String pw = LoginRules.password(s(auth.get("pwTransform")), s(auth.get("loginId")), sec.get("LOGIN_PASSWORD"));
            String loginUrl = s(auth.get("loginUrl"));
            if (loginUrl.isBlank() || s(auth.get("loginId")).isBlank() || pw == null) {
                steps.add(step("LOGIN", "로그인", "FAIL", "로그인 주소·계정·비밀번호가 모두 필요합니다", 0));
            } else {
                // CSRF-protected login API: the session's token first, then the login with it, then the token of the new session
                String csrfUrl = s(auth.get("csrfUrl"));
                String[] csrf = csrfUrl.isBlank() ? null : csrfStep(steps, "CSRF 토큰", http, cookies, absolute(base, csrfUrl), timeout, allowed);
                if (csrfUrl.isBlank() || csrf != null) {
                    String idField = s(auth.get("idField"), "userId");
                    String pwField = s(auth.get("pwField"), "password");
                    String body = "JSON".equalsIgnoreCase(s(auth.get("bodyType")))
                            ? com.testmanager.analyzer.common.JsonUtil.toJson(new LinkedHashMap<>(Map.of(idField, s(auth.get("loginId")), pwField, pw)))
                            : enc(idField) + "=" + enc(s(auth.get("loginId"))) + "&" + enc(pwField) + "=" + enc(pw);
                    Map<String, Object> login = httpStep("LOGIN", "로그인", http, absolute(base, loginUrl), "POST", body, csrf, timeout, allowed,
                            s(auth.get("successText")), s(auth.get("failText")));
                    steps.add(login);
                    if (csrf != null && !"FAIL".equals(login.get("result"))) {
                        csrfStep(steps, "로그인 후 CSRF 토큰", http, cookies, absolute(base, csrfUrl), timeout, allowed);
                    }
                }
            }
        } else if ("COOKIE".equals(authKind) || "HEADER".equals(authKind)) {
            String value = sec.get("AUTH_VALUE");
            String name = "COOKIE".equals(authKind) ? "Cookie" : s(auth.get("headerName"), "Authorization");
            if (value == null) {
                steps.add(step("LOGIN", "인증 값", "FAIL", (name.equals("Cookie") ? "쿠키" : "헤더") + " 값이 저장되지 않았습니다", 0));
            } else {
                String hv = "COOKIE".equals(authKind) && !s(auth.get("cookieName")).isBlank() && !value.contains("=")
                        ? s(auth.get("cookieName")) + "=" + value : value;
                steps.add(httpStep("LOGIN", "인증 값으로 요청", http, base + path(health), "GET", null, new String[] {name, hv}, timeout,
                        allowed, s(auth.get("successText")), s(auth.get("failText"))));
            }
        } else {
            steps.add(step("LOGIN", "로그인", "SKIP", "로그인 없음 (AUTH_KIND=NONE)", 0));
        }

        // 3. verification DB
        steps.add(dbStep(r, sec.get("DB_PASSWORD")));

        steps.forEach(x -> x.remove("_body"));
        boolean ok = steps.stream().noneMatch(x -> "FAIL".equals(x.get("result")));
        boolean warn = steps.stream().anyMatch(x -> "WARN".equals(x.get("result")));
        String msg = steps.stream().map(x -> x.get("label") + " " + x.get("result")).reduce((a, b) -> a + " · " + b).orElse("");
        jdbc.update("UPDATE TB_TEST_ENV SET LAST_CHECK_AT = SYSTIMESTAMP, LAST_CHECK_OK = :ok, LAST_CHECK_MSG = :m WHERE ENV_ID = :id",
                new MapSqlParameterSource("ok", ok ? "Y" : "N").addValue("m", cut(msg, 2000)).addValue("id", envId));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("envId", envId);
        out.put("ok", ok);
        out.put("warning", warn);
        out.put("steps", steps);
        return out;
    }

    private Map<String, Object> httpStep(String key, String label, HttpClient http, String url, String method, String form,
                                         String[] header, int timeout, List<String> allowed, String successText, String failText) {
        long t0 = System.currentTimeMillis();
        URI u;
        try {
            u = URI.create(url);
        } catch (IllegalArgumentException e) {
            return step(key, label, "FAIL", "주소 형식 오류: " + url, 0);
        }
        if (u.getHost() == null || allowed.stream().noneMatch(h -> h.equalsIgnoreCase(u.getHost()))) {
            return step(key, label, "FAIL", "허용 호스트 밖의 주소: " + url, 0);
        }
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(timeout)).header("User-Agent", "TestManager-EnvCheck");
            if (header != null) {
                b.header(header[0], header[1]);
            }
            boolean json = form != null && form.startsWith("{");
            if ("POST".equals(method)) {
                b.header("Content-Type", json ? "application/json; charset=UTF-8" : "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form == null ? "" : form));
            } else {
                b.GET();
            }
            HttpResponse<String> res = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long ms = System.currentTimeMillis() - t0;
            int sc = res.statusCode();
            String loc = res.headers().firstValue("Location").orElse("");
            String body = res.body() == null ? "" : res.body();
            Map<String, Object> st;
            if (sc >= 500) {
                st = step(key, label, "FAIL", "HTTP " + sc, ms);
            } else if ("POST".equals(method) && json && LoginRules.jsonFailure(sc, body, failText) != null) {
                st = step(key, label, "FAIL", LoginRules.jsonFailure(sc, body, failText), ms);
            } else if ("POST".equals(method) && LoginRules.failure(sc, loc, url, body, failText) != null) {
                st = step(key, label, "FAIL", "HTTP " + sc + " · " + LoginRules.failure(sc, loc, url, body, failText), ms);
            } else if (failText != null && !failText.isBlank() && body.contains(failText)) {
                st = step(key, label, "FAIL", "HTTP " + sc + " · 실패 문구 '" + failText + "' 발견", ms);
            } else if (successText != null && !successText.isBlank()) {
                boolean hit = body.contains(successText) || loc.contains(successText);
                st = step(key, label, hit ? "OK" : "WARN", "HTTP " + sc + (loc.isEmpty() ? "" : " → " + loc)
                        + (hit ? " · 성공 문구 확인" : " · 성공 문구 '" + successText + "' 없음"), ms);
            } else if (sc >= 400) {
                st = step(key, label, "WARN", "HTTP " + sc + " (서버는 응답함)", ms);
            } else {
                st = step(key, label, "OK", "HTTP " + sc + (loc.isEmpty() ? "" : " → " + loc), ms);
            }
            st.put("url", url);
            st.put("status", sc);
            st.put("_body", body); // for the CSRF step; removed before the result leaves check()
            return st;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return step(key, label, "FAIL", "중단됨", System.currentTimeMillis() - t0);
        } catch (Exception e) {
            String m = e.getMessage() != null ? e.getMessage()
                    : e instanceof java.net.ConnectException ? "연결 거부"
                    : e instanceof java.net.http.HttpTimeoutException ? "응답 시간 초과" : e.getClass().getSimpleName();
            Map<String, Object> st = step(key, label, "FAIL", "연결 실패: " + cut(firstLine(m), 300)
                    + (e instanceof java.net.ConnectException ? " (서버가 실행 중인지 확인)" : ""), System.currentTimeMillis() - t0);
            st.put("url", url);
            return st;
        }
    }

    /** GET of the CSRF token URL: the token (JSON or XSRF-TOKEN cookie), or null with a FAIL step. */
    private String[] csrfStep(List<Map<String, Object>> steps, String label, HttpClient http, CookieManager cookies, String url,
                              int timeout, List<String> allowed) {
        Map<String, Object> st = httpStep("CSRF", label, http, url, "GET", null, null, timeout, allowed, null, null);
        String[] t = null;
        if (!"FAIL".equals(st.get("result"))) {
            Map<String, String> jar = new LinkedHashMap<>();
            cookies.getCookieStore().getCookies().forEach(c -> jar.put(c.getName(), c.getValue()));
            t = ((Number) st.get("status")).intValue() < 400 ? LoginRules.csrf((String) st.get("_body"), jar) : null;
            if (t == null) {
                st.put("result", "FAIL");
                st.put("message", st.get("message") + " · 토큰을 찾지 못함 (JSON token·headerName 또는 XSRF-TOKEN 쿠키)");
            } else {
                st.put("message", st.get("message") + " · 헤더 " + t[0]);
            }
        }
        steps.add(st);
        return t;
    }

    private Map<String, Object> dbStep(Map<String, Object> r, String ownPassword) {
        String mode = (String) r.get("DB_MODE");
        if ("NONE".equals(mode)) {
            return step("DB", "검증 DB", "SKIP", "검증 DB 사용 안 함 (DB 검증 단계는 수동 확인)", 0);
        }
        String url;
        String user;
        String pw;
        if ("OWN".equals(mode)) {
            url = (String) r.get("DB_URL");
            user = (String) r.get("DB_USERNAME");
            pw = ownPassword;
        } else {
            AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
            if (!t.isEnabled() || t.getUrl() == null || t.getUrl().isBlank()) {
                return step("DB", "검증 DB", "FAIL", "홈 화면의 '대상 DB' 설정이 꺼져 있거나 비어 있습니다", 0);
            }
            url = t.getUrl();
            user = t.getUsername();
            pw = t.getPassword();
        }
        if (url == null || url.isBlank()) {
            return step("DB", "검증 DB", "FAIL", "JDBC URL이 없습니다", 0);
        }
        String schema = (String) r.get("DEFAULT_SCHEMA");
        Properties info = new Properties();
        if (user != null) {
            info.setProperty("user", user);
        }
        if (pw != null) {
            info.setProperty("password", pw);
        }
        info.setProperty("oracle.net.CONNECT_TIMEOUT", "10000");
        long t0 = System.currentTimeMillis();
        DriverManager.setLoginTimeout(10);
        try (Connection con = DriverManager.getConnection(url, info)) {
            con.setReadOnly(true);
            String dbUser = con.getMetaData().getUserName();
            StringBuilder msg = new StringBuilder((mode.equals("OWN") ? "전용 DB " : "홈 대상 DB ") + dbUser + " 접속");
            String result = "OK";
            if (schema != null && !schema.isBlank()) {
                try (Statement st = con.createStatement()) {
                    st.execute("ALTER SESSION SET CURRENT_SCHEMA = " + schema);
                }
                int tables = count(con, "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ?", schema.toUpperCase(Locale.ROOT));
                msg.append(" · 기본 스키마 ").append(schema.toUpperCase(Locale.ROOT)).append(" 테이블 ").append(tables).append("개 조회 가능");
                if (tables == 0) {
                    result = "WARN";
                    msg.append(" (읽기 권한 또는 스키마 이름 확인)");
                }
            } else {
                msg.append(" · 기본 스키마 미지정 (접속 계정 스키마 기준)");
            }
            List<String> privs = strings(con, "SELECT PRIVILEGE FROM SESSION_PRIVS WHERE PRIVILEGE IN "
                    + "('INSERT ANY TABLE','UPDATE ANY TABLE','DELETE ANY TABLE','DROP ANY TABLE')");
            if (!privs.isEmpty()) {
                result = "WARN";
                msg.append(" · 쓰기 권한 보유(").append(String.join(", ", privs)).append(") — 검증용은 읽기 전용 계정 권장");
            }
            return step("DB", "검증 DB", result, msg.toString(), System.currentTimeMillis() - t0);
        } catch (SQLException e) {
            return step("DB", "검증 DB", "FAIL", (e.getSQLState() == null ? "" : "[" + e.getSQLState() + "] ") + firstLine(e.getMessage()),
                    System.currentTimeMillis() - t0);
        }
    }

    // ------------------------------------------------------------ validation

    /** Validated column values of a request; a missing field keeps the current value (cur may be null). */
    Map<String, Object> values(Map<String, Object> b, Map<String, Object> cur) {
        Map<String, Object> v = new LinkedHashMap<>();
        String name = str(b, "envName", cur, "ENV_NAME");
        if (name.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "환경 이름이 필요합니다");
        }
        v.put("envName", cut(name, 100));
        String kind = str(b, "envKind", cur, "ENV_KIND").toUpperCase(Locale.ROOT);
        if (kind.isBlank()) {
            kind = "TEST";
        }
        if (List.of("PROD", "PRD", "OPER", "LIVE").contains(kind)) {
            throw new AnalyzerException(ErrorCode.API_001, "운영(PROD) 환경은 테스트 실행 환경으로 등록할 수 없습니다");
        }
        if (!KINDS.contains(kind)) {
            throw new AnalyzerException(ErrorCode.API_001, "환경 구분은 DEV · TEST · STAGE");
        }
        v.put("envKind", kind);

        String baseUrl = stripSlash(str(b, "baseUrl", cur, "BASE_URL"));
        URI u = httpUri(baseUrl, "기준 주소");
        if (u.getRawQuery() != null || u.getRawFragment() != null) {
            throw new AnalyzerException(ErrorCode.API_001, "기준 주소에는 ?·# 를 넣지 않습니다 (예: http://localhost:8090)");
        }
        refuseSelf(u);
        v.put("baseUrl", baseUrl);
        String health = str(b, "healthPath", cur, "HEALTH_PATH");
        if (!health.isBlank() && !health.startsWith("/")) {
            throw new AnalyzerException(ErrorCode.API_001, "점검 경로는 / 로 시작합니다 (예: /login.do)");
        }
        v.put("healthPath", blankNull(health));
        List<String> hosts = hostsList(str(b, "allowedHosts", cur, "ALLOWED_HOSTS"));
        if (!hosts.isEmpty() && hosts.stream().noneMatch(h -> h.equalsIgnoreCase(u.getHost()))) {
            hosts.add(0, u.getHost());
        }
        v.put("allowedHosts", hosts.isEmpty() ? null : String.join(",", hosts));

        String authKind = str(b, "authKind", cur, "AUTH_KIND").toUpperCase(Locale.ROOT);
        if (authKind.isBlank()) {
            authKind = "NONE";
        }
        if (!AUTH_KINDS.contains(authKind)) {
            throw new AnalyzerException(ErrorCode.API_001, "로그인 방식은 NONE · FORM · COOKIE · HEADER");
        }
        v.put("authKind", authKind);
        Map<String, Object> auth = new LinkedHashMap<>();
        Map<String, Object> curAuth = cur == null ? Map.of() : JsonUtil.toMap((String) cur.get("AUTH_JSON"));
        Object reqAuth = b.get("auth");
        for (String f : AUTH_FIELDS) {
            Object x = reqAuth instanceof Map<?, ?> m ? (m.containsKey(f) ? m.get(f) : curAuth.get(f)) : curAuth.get(f);
            if (x != null && !String.valueOf(x).isBlank()) {
                auth.put(f, String.valueOf(x).strip());
            }
        }
        if (auth.containsKey("pwTransform") && !LoginRules.TRANSFORMS.contains(s(auth.get("pwTransform")))) {
            throw new AnalyzerException(ErrorCode.API_001, "비밀번호 변환 값 오류: " + LoginRules.TRANSFORMS);
        }
        if (auth.containsKey("bodyType") && !BODY_TYPES.contains(s(auth.get("bodyType")).toUpperCase(java.util.Locale.ROOT))) {
            throw new AnalyzerException(ErrorCode.API_001, "로그인 본문 형식 값 오류: " + BODY_TYPES);
        }
        if (auth.containsKey("csrfUrl") && !s(auth.get("csrfUrl")).startsWith("/")) {
            refuseSelf(httpUri(s(auth.get("csrfUrl")), "CSRF 토큰 주소"));
        }
        if ("FORM".equals(authKind)) {
            if (s(auth.get("loginUrl")).isBlank() || s(auth.get("loginId")).isBlank()) {
                throw new AnalyzerException(ErrorCode.API_001, "FORM 로그인은 로그인 주소와 계정 ID가 필요합니다");
            }
            String lu = s(auth.get("loginUrl"));
            if (!lu.startsWith("/")) {
                URI l = httpUri(lu, "로그인 주소");
                refuseSelf(l);
            }
        }
        v.put("authJson", auth.isEmpty() ? null : JsonUtil.toJson(auth));

        String dbMode = str(b, "dbMode", cur, "DB_MODE").toUpperCase(Locale.ROOT);
        if (dbMode.isBlank()) {
            dbMode = "GLOBAL";
        }
        if (!DB_MODES.contains(dbMode)) {
            throw new AnalyzerException(ErrorCode.API_001, "검증 DB는 GLOBAL · OWN · NONE");
        }
        v.put("dbMode", dbMode);
        String dbUrl = str(b, "dbUrl", cur, "DB_URL");
        if ("OWN".equals(dbMode) && dbUrl.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "전용 검증 DB는 JDBC URL이 필요합니다");
        }
        if (!dbUrl.isBlank() && !dbUrl.startsWith("jdbc:")) {
            throw new AnalyzerException(ErrorCode.API_001, "JDBC URL은 jdbc: 로 시작해야 합니다");
        }
        v.put("dbUrl", blankNull(dbUrl));
        v.put("dbUsername", blankNull(str(b, "dbUsername", cur, "DB_USERNAME")));
        String schema = str(b, "defaultSchema", cur, "DEFAULT_SCHEMA");
        if (!schema.isBlank() && !SCHEMA.matcher(schema).matches()) {
            throw new AnalyzerException(ErrorCode.API_001, "기본 스키마는 영문·숫자·_ 로 된 Oracle 스키마 이름");
        }
        v.put("defaultSchema", schema.isBlank() ? null : schema.toUpperCase(Locale.ROOT));
        v.put("errorPatterns", blankNull(cut(str(b, "errorPatterns", cur, "ERROR_PATTERNS"), 2000)));
        Object vars = b.containsKey("vars") ? b.get("vars") : (cur == null ? null : cur.get("VARS_JSON"));
        String varsJson = null;
        if (vars instanceof Map<?, ?> m) {
            varsJson = m.isEmpty() ? null : JsonUtil.toJson(m);
        } else if (vars != null && !String.valueOf(vars).isBlank()) {
            try {
                Map<String, Object> parsed = JsonUtil.toMap(String.valueOf(vars));
                varsJson = parsed.isEmpty() ? null : JsonUtil.toJson(parsed);
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, "환경 변수는 JSON 객체 형식 (예: {\"compCd\":\"1000\"})");
            }
        }
        if (varsJson != null && varsJson.length() > 4000) {
            throw new AnalyzerException(ErrorCode.API_001, "환경 변수 JSON은 4000자 이하");
        }
        v.put("varsJson", varsJson);
        v.put("maxParallel", range(b.get("maxParallel"), cur == null ? 1 : ((Number) cur.get("MAX_PARALLEL")).intValue(), 1, 8, "동시 실행 수"));
        v.put("requestTimeoutSec", range(b.get("requestTimeoutSec"),
                cur == null ? 30 : ((Number) cur.get("REQUEST_TIMEOUT_SEC")).intValue(), 1, 600, "요청 시간 제한(초)"));
        String cleanup = str(b, "cleanupLevel", cur, "CLEANUP_LEVEL").toUpperCase(Locale.ROOT);
        if (cleanup.isBlank()) {
            cleanup = "L1";
        }
        if (!CLEANUP.contains(cleanup)) {
            throw new AnalyzerException(ErrorCode.API_001, "데이터 정리 수준은 L1 · L2 · L3");
        }
        v.put("cleanupLevel", cleanup);
        v.put("description", blankNull(cut(str(b, "description", cur, "DESCRIPTION"), 1000)));
        return v;
    }

    /** Test Manager itself (this backend and its frontend origins) is never a test target. */
    void refuseSelf(URI u) {
        String host = u.getHost().toLowerCase(Locale.ROOT);
        int port = u.getPort() >= 0 ? u.getPort() : ("https".equalsIgnoreCase(u.getScheme()) ? 443 : 80);
        for (Map<String, Object> a : selfAddresses()) {
            if (port == (int) a.get("port") && (local(host) || host.equalsIgnoreCase((String) a.get("host")))) {
                throw new AnalyzerException(ErrorCode.API_001,
                        "Test Manager 자신의 주소(" + a.get("label") + ")는 테스트 대상 서버로 등록할 수 없습니다: " + u);
            }
        }
    }

    List<Map<String, Object>> selfAddresses() {
        List<Map<String, Object>> out = new ArrayList<>();
        out.add(addr("localhost", serverPort, "Test Manager 백엔드 http://localhost:" + serverPort));
        Set<Integer> seen = new LinkedHashSet<>(List.of(serverPort));
        for (String o : hostsList(corsOrigins)) {
            try {
                URI u = URI.create(o);
                int port = u.getPort() >= 0 ? u.getPort() : 80;
                if (u.getHost() != null && seen.add(port)) {
                    out.add(addr(u.getHost(), port, "Test Manager 화면 " + o));
                }
            } catch (IllegalArgumentException e) {
                // ignore a malformed origin
            }
        }
        return out;
    }

    private static Map<String, Object> addr(String host, int port, String label) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("host", host);
        m.put("port", port);
        m.put("label", label);
        return m;
    }

    private static boolean local(String host) {
        if (LOOPBACK.contains(host)) {
            return true;
        }
        try {
            InetAddress me = InetAddress.getLocalHost();
            return host.equalsIgnoreCase(me.getHostName()) || host.equals(me.getHostAddress());
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------ rows

    Map<String, Object> row(long envId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_TEST_ENV WHERE ENV_ID = :id", new MapSqlParameterSource("id", envId));
        if (r.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "테스트 환경 없음: " + envId);
        }
        return r.get(0);
    }

    private Map<String, Object> view(Map<String, Object> r, Set<String> secretKinds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("envId", num(r.get("ENV_ID")));
        m.put("projectCode", r.get("PROJECT_CODE"));
        m.put("envName", r.get("ENV_NAME"));
        m.put("envKind", r.get("ENV_KIND"));
        m.put("baseUrl", r.get("BASE_URL"));
        m.put("healthPath", r.get("HEALTH_PATH"));
        m.put("allowedHosts", r.get("ALLOWED_HOSTS"));
        m.put("authKind", r.get("AUTH_KIND"));
        m.put("auth", JsonUtil.toMap((String) r.get("AUTH_JSON")));
        m.put("dbMode", r.get("DB_MODE"));
        m.put("dbUrl", r.get("DB_URL"));
        m.put("dbUsername", r.get("DB_USERNAME"));
        m.put("defaultSchema", r.get("DEFAULT_SCHEMA"));
        m.put("errorPatterns", r.get("ERROR_PATTERNS"));
        m.put("vars", JsonUtil.toMap((String) r.get("VARS_JSON")));
        m.put("maxParallel", num(r.get("MAX_PARALLEL")));
        m.put("requestTimeoutSec", num(r.get("REQUEST_TIMEOUT_SEC")));
        m.put("cleanupLevel", r.get("CLEANUP_LEVEL"));
        m.put("description", r.get("DESCRIPTION"));
        m.put("loginPasswordSet", secretKinds.contains("LOGIN_PASSWORD"));
        m.put("authValueSet", secretKinds.contains("AUTH_VALUE"));
        m.put("dbPasswordSet", secretKinds.contains("DB_PASSWORD"));
        m.put("notProdConfirmedBy", r.get("NOT_PROD_CONFIRMED_BY"));
        m.put("notProdConfirmedAt", r.get("NOT_PROD_CONFIRMED_AT"));
        m.put("lastCheckAt", r.get("LAST_CHECK_AT"));
        m.put("lastCheckOk", r.get("LAST_CHECK_OK"));
        m.put("lastCheckMsg", r.get("LAST_CHECK_MSG"));
        m.put("useYn", r.get("USE_YN"));
        m.put("regId", r.get("REG_ID"));
        m.put("regDt", r.get("REG_DT"));
        m.put("modId", r.get("MOD_ID"));
        m.put("modDt", r.get("MOD_DT"));
        return m;
    }

    private void uniqueName(String projectCode, String name, Long self) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_TEST_ENV WHERE PROJECT_CODE = :p AND UPPER(ENV_NAME) = UPPER(:n) "
                + "AND USE_YN = 'Y' AND ENV_ID <> NVL(:self, -1)",
                new MapSqlParameterSource("p", projectCode).addValue("n", name).addValue("self", self), Integer.class);
        if (n != null && n > 0) {
            throw new AnalyzerException(ErrorCode.API_001, "같은 이름의 환경이 이미 있습니다: " + name);
        }
    }

    private static MapSqlParameterSource params(Map<String, Object> v) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        v.forEach(p::addValue);
        return p;
    }

    private void secrets(long envId, Map<String, Object> b, String user) {
        secret(envId, b, "loginPassword", "clearLoginPassword", "LOGIN_PASSWORD", user);
        secret(envId, b, "authValue", "clearAuthValue", "AUTH_VALUE", user);
        secret(envId, b, "dbPassword", "clearDbPassword", "DB_PASSWORD", user);
    }

    private void secret(long envId, Map<String, Object> b, String field, String clearField, String kind, String user) {
        MapSqlParameterSource p = new MapSqlParameterSource("id", envId).addValue("k", kind).addValue("u", user);
        if (Boolean.TRUE.equals(b.get(clearField))) {
            jdbc.update("DELETE FROM TB_TEST_ENV_SECRET WHERE ENV_ID = :id AND SECRET_KIND = :k", p);
        } else if (b.get(field) instanceof String s && !s.isEmpty()) {
            if (s.length() > 2000) {
                throw new AnalyzerException(ErrorCode.API_001, "비밀값은 2000자 이하");
            }
            jdbc.update("MERGE INTO TB_TEST_ENV_SECRET s USING (SELECT :id ID, :k K FROM DUAL) n ON (s.ENV_ID = n.ID AND s.SECRET_KIND = n.K) "
                    + "WHEN MATCHED THEN UPDATE SET s.SECRET_VALUE = :v, s.UPDATED_BY = :u, s.UPDATED_AT = SYSTIMESTAMP "
                    + "WHEN NOT MATCHED THEN INSERT (ENV_ID, SECRET_KIND, SECRET_VALUE, UPDATED_BY) VALUES (n.ID, n.K, :v, :u)",
                    p.addValue("v", cipher.encrypt(s)));
        }
    }

    private Map<Long, Set<String>> secretKinds(List<Long> ids) {
        Map<Long, Set<String>> out = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        jdbc.query("SELECT ENV_ID, SECRET_KIND FROM TB_TEST_ENV_SECRET WHERE ENV_ID IN (:ids)", new MapSqlParameterSource("ids", ids),
                rs -> {
                    out.computeIfAbsent(rs.getLong(1), k -> new LinkedHashSet<>()).add(rs.getString(2));
                });
        return out;
    }

    /** Secret values for the execution engine and the connection check (never sent to the screen). */
    public Map<String, String> secretValues(long envId) {
        Map<String, String> out = new LinkedHashMap<>();
        jdbc.query("SELECT SECRET_KIND, SECRET_VALUE FROM TB_TEST_ENV_SECRET WHERE ENV_ID = :id", new MapSqlParameterSource("id", envId),
                rs -> {
                    out.put(rs.getString(1), cipher.decrypt(rs.getString(2)));
                });
        return out;
    }

    // ------------------------------------------------------------ helpers

    public static List<String> allowedHosts(String allowed, String baseUrl) {
        List<String> h = hostsList(allowed);
        try {
            String host = URI.create(baseUrl).getHost();
            if (host != null && h.stream().noneMatch(x -> x.equalsIgnoreCase(host))) {
                h.add(0, host);
            }
        } catch (IllegalArgumentException e) {
            // validated on save
        }
        return h;
    }

    static List<String> hostsList(String s) {
        if (s == null || s.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.stream(s.split("[,\\s]+")).map(String::strip).filter(x -> !x.isEmpty()).distinct().toList());
    }

    private static URI httpUri(String url, String label) {
        URI u;
        try {
            u = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new AnalyzerException(ErrorCode.API_001, label + " 형식 오류: " + url);
        }
        if (u.getHost() == null || !List.of("http", "https").contains(String.valueOf(u.getScheme()).toLowerCase(Locale.ROOT))) {
            throw new AnalyzerException(ErrorCode.API_001, label + "는 http(s)://호스트:포트 형식 (예: http://localhost:8090)");
        }
        return u;
    }

    private static String absolute(String base, String url) {
        return url.startsWith("/") ? base + url : url;
    }

    private static String path(String p) {
        return p == null || p.isBlank() ? "/" : p;
    }

    private static String stripSlash(String s) {
        String x = s == null ? "" : s.strip();
        while (x.endsWith("/")) {
            x = x.substring(0, x.length() - 1);
        }
        return x;
    }

    private static Map<String, Object> step(String key, String label, String result, String message, long ms) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("result", result);
        m.put("message", message);
        m.put("elapsedMs", ms);
        return m;
    }

    private static int count(Connection con, String sql, String arg) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, arg);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static List<String> strings(Connection con, String sql) throws SQLException {
        List<String> out = new ArrayList<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }

    private static String str(Map<String, Object> b, String k, Map<String, Object> cur, String col) {
        if (b != null && b.containsKey(k)) {
            Object o = b.get(k);
            return o == null ? "" : String.valueOf(o).strip();
        }
        Object c = cur == null ? null : cur.get(col);
        return c == null ? "" : String.valueOf(c).strip();
    }

    private static int range(Object o, int dflt, int min, int max, String label) {
        int v;
        if (o == null || String.valueOf(o).isBlank()) {
            v = dflt;
        } else {
            try {
                v = o instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(o).strip());
            } catch (NumberFormatException e) {
                throw new AnalyzerException(ErrorCode.API_001, label + "는 숫자");
            }
        }
        if (v < min || v > max) {
            throw new AnalyzerException(ErrorCode.API_001, label + "는 " + min + "~" + max);
        }
        return v;
    }

    static Long num(Object o) {
        return o == null ? null : ((Number) o).longValue();
    }

    private static String s(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String s(Object o, String dflt) {
        String x = s(o);
        return x.isBlank() ? dflt : x;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String blankNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String cut(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n);
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int i = s.indexOf('\n');
        return i < 0 ? s : s.substring(0, i);
    }
}
