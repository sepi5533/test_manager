package com.testmanager.analyzer.workbench;

import java.net.URI;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.ai.llm.ClaudeClient;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Settings of the Test Manager home screen: the AI of test generation (internal LLM — LM Studio, Ollama,
 * vLLM — or Claude) and the target DB of the read-only SQL runner. Saved values live in TB_APP_SETTING,
 * override application.yml / .env from the next start and are applied to the running server at once.
 * Secrets (API key, DB password) are never returned to the screen, only whether one is set.
 */
@Service
public class AppSettingsService {

    private static final Logger log = LoggerFactory.getLogger(AppSettingsService.class);

    static final String PROVIDER = "analyzer.testgen.ai-provider";
    static final String ENGINE = "analyzer.ai.engine";
    static final String BASE_URL = "analyzer.ai.base-url";
    static final String ALLOWED_HOSTS = "analyzer.ai.allowed-hosts";
    static final String FAST_MODEL = "analyzer.ai.profiles.fast.model";
    static final String QUALITY_MODEL = "analyzer.ai.profiles.quality.model";
    static final String CLAUDE_KEY = "analyzer.ai.claude.api-key";
    static final String CLAUDE_MODEL = "analyzer.ai.claude.model";
    static final String CLAUDE_EFFORT = "analyzer.ai.claude.effort";
    static final String TDB_ENABLED = "analyzer.testgen.target-db.enabled";
    static final String TDB_URL = "analyzer.testgen.target-db.url";
    static final String TDB_USER = "analyzer.testgen.target-db.username";
    static final String TDB_PASSWORD = "analyzer.testgen.target-db.password";
    static final String TDB_TIMEOUT = "analyzer.testgen.target-db.query-timeout-seconds";
    static final String TDB_MAX_ROWS = "analyzer.testgen.target-db.max-rows";

    private final DataSource dataSource;
    private final AnalyzerProperties props;
    private final TargetSqlService targetSql;

    public AppSettingsService(DataSource dataSource, AnalyzerProperties props, TargetSqlService targetSql) {
        this.dataSource = dataSource;
        this.props = props;
        this.targetSql = targetSql;
    }

    /** Stored settings override the configuration of this start. */
    @EventListener(ApplicationReadyEvent.class)
    public void applyStored() {
        try {
            Map<String, String> s = load();
            s.forEach(this::apply);
            if (!s.isEmpty()) {
                log.info("applied {} stored setting(s) from TB_APP_SETTING", s.size());
            }
        } catch (RuntimeException e) {
            log.warn("stored settings not applied: {}", e.toString());
        }
    }

    // ------------------------------------------------------------ read

    public Map<String, Object> get() {
        Map<String, String> stored = load();
        AnalyzerProperties.Ai ai = props.getAi();
        AnalyzerProperties.Claude c = ai.getClaude();
        Map<String, Object> local = new LinkedHashMap<>();
        local.put("engine", ai.getEngine());
        local.put("baseUrl", ai.getBaseUrl());
        local.put("allowedHosts", String.join(",", ai.getAllowedHosts()));
        local.put("fastModel", model(ai, "fast"));
        local.put("qualityModel", model(ai, "quality"));
        Map<String, Object> claude = new LinkedHashMap<>();
        claude.put("model", c.getModel());
        claude.put("effort", c.getEffort());
        claude.put("apiKeySet", notBlank(c.getApiKey()));
        claude.put("apiKeySource", stored.containsKey(CLAUDE_KEY) ? "SETTING" : notBlank(c.getApiKey()) ? "CONFIG"
                : notBlank(System.getenv("ANTHROPIC_API_KEY")) ? "ENV" : "NONE");
        Map<String, Object> aiOut = new LinkedHashMap<>();
        aiOut.put("provider", props.getTestgen().usesClaude() ? "CLAUDE" : "LOCAL");
        aiOut.put("aiEnabledDefault", ai.isEnabled());
        aiOut.put("local", local);
        aiOut.put("claude", claude);

        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        Map<String, Object> tdb = new LinkedHashMap<>();
        tdb.put("enabled", t.isEnabled());
        tdb.put("url", t.getUrl());
        tdb.put("username", t.getUsername());
        tdb.put("passwordSet", notBlank(t.getPassword()));
        tdb.put("queryTimeoutSeconds", t.getQueryTimeoutSeconds());
        tdb.put("maxRows", t.getMaxRows());
        tdb.put("ready", targetSql.status().get("enabled"));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ai", aiOut);
        out.put("targetDb", tdb);
        out.put("storedKeys", new ArrayList<>(stored.keySet()));
        return out;
    }

    // ------------------------------------------------------------ save

    public Map<String, Object> saveAi(Map<String, Object> body, String user) {
        Map<String, String> v = aiValues(body);
        String provider = v.get(PROVIDER);
        if ("CLAUDE".equals(provider) && !Boolean.TRUE.equals(body.get("externalConsent"))) {
            throw new AnalyzerException(ErrorCode.API_001,
                    "외부 AI(Claude)를 쓰려면 흐름·SQL·소스 일부가 외부로 전송된다는 데 동의해야 합니다 (externalConsent)");
        }
        store(v, user);
        secret(body, "apiKey", "clearApiKey", CLAUDE_KEY, user);
        v.forEach(this::apply);
        return get();
    }

    public Map<String, Object> saveTargetDb(Map<String, Object> body, String user) {
        Map<String, String> v = targetDbValues(body);
        store(v, user);
        secret(body, "password", "clearPassword", TDB_PASSWORD, user);
        v.forEach(this::apply);
        targetSql.reset();
        return get();
    }

    /** Removes every stored setting of the section; the yml / .env values apply again after a restart. */
    public Map<String, Object> reset(String section, String user) {
        List<String> keys = switch (section) {
            case "ai" -> List.of(PROVIDER, ENGINE, BASE_URL, ALLOWED_HOSTS, FAST_MODEL, QUALITY_MODEL, CLAUDE_KEY, CLAUDE_MODEL, CLAUDE_EFFORT);
            case "target-db" -> List.of(TDB_ENABLED, TDB_URL, TDB_USER, TDB_PASSWORD, TDB_TIMEOUT, TDB_MAX_ROWS);
            default -> throw new AnalyzerException(ErrorCode.API_001, "설정 구분 오류: " + section);
        };
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM TB_APP_SETTING WHERE SETTING_KEY = ?")) {
            for (String k : keys) {
                ps.setString(1, k);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.DB_001, "설정 삭제 실패: " + e.getMessage(), e);
        }
        log.info("settings section {} reset by {}", section, user);
        return get();
    }

    // ------------------------------------------------------------ connection tests (unsaved values)

    public Map<String, Object> testAi(Map<String, Object> body) {
        Map<String, String> v = aiValues(body);
        Map<String, Object> out = new LinkedHashMap<>();
        boolean claude = "CLAUDE".equals(v.get(PROVIDER));
        out.put("provider", claude ? "CLAUDE" : "LOCAL");
        LlmClient client;
        List<String> wanted;
        try {
            if (claude) {
                AnalyzerProperties.Claude c = new AnalyzerProperties.Claude();
                c.setModel(v.get(CLAUDE_MODEL));
                c.setEffort(v.get(CLAUDE_EFFORT));
                c.setBaseUrl(props.getAi().getClaude().getBaseUrl());
                String key = body.get("apiKey") instanceof String k && !k.isBlank() ? k : props.getAi().getClaude().getApiKey();
                c.setApiKey(key);
                client = new ClaudeClient(c);
                wanted = List.of(c.getModel());
            } else {
                AnalyzerProperties.Ai a = new AnalyzerProperties.Ai();
                a.setEngine(v.get(ENGINE));
                a.setBaseUrl(v.get(BASE_URL));
                a.setAllowedHosts(hosts(v.get(ALLOWED_HOSTS)));
                a.getTimeout().setConnectSeconds(props.getAi().getTimeout().getConnectSeconds());
                client = LlmClients.create(a);
                wanted = List.of(v.get(FAST_MODEL), v.get(QUALITY_MODEL));
            }
        } catch (LlmException e) {
            out.put("up", false);
            out.put("error", e.code().code() + " " + e.getMessage());
            return out;
        }
        LlmClient.Health h = client.health();
        out.put("up", h.up());
        out.put("models", h.models());
        out.put("error", h.error());
        if (h.up()) {
            List<String> missing = new ArrayList<>();
            for (String m : wanted) {
                if (m != null && !m.isBlank() && h.models().stream().noneMatch(x -> x.equalsIgnoreCase(m) || x.startsWith(m + ":"))
                        && !missing.contains(m)) {
                    missing.add(m);
                }
            }
            out.put("missingModels", missing);
        }
        return out;
    }

    public Map<String, Object> testTargetDb(Map<String, Object> body) {
        Map<String, String> v = targetDbValues(body);
        String url = v.get(TDB_URL);
        if (url == null || url.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "JDBC URL 필요");
        }
        String password = body.get("password") instanceof String p && !p.isEmpty() ? p : props.getTestgen().getTargetDb().getPassword();
        Properties info = new Properties();
        if (v.get(TDB_USER) != null) {
            info.setProperty("user", v.get(TDB_USER));
        }
        if (password != null) {
            info.setProperty("password", password);
        }
        info.setProperty("oracle.net.CONNECT_TIMEOUT", "10000");
        Map<String, Object> out = new LinkedHashMap<>();
        long t0 = System.currentTimeMillis();
        DriverManager.setLoginTimeout(10);
        try (Connection con = DriverManager.getConnection(url, info)) {
            con.setReadOnly(true);
            DatabaseMetaData md = con.getMetaData();
            out.put("ok", con.isValid(5));
            out.put("product", md.getDatabaseProductName() + " " + md.getDatabaseProductVersion().lines().findFirst().orElse(""));
            out.put("user", md.getUserName());
        } catch (SQLException e) {
            out.put("ok", false);
            out.put("error", (e.getSQLState() == null ? "" : "[" + e.getSQLState() + "] ") + firstLine(e.getMessage()));
        }
        out.put("elapsedMs", System.currentTimeMillis() - t0);
        return out;
    }

    // ------------------------------------------------------------ helpers

    /** Validated non-secret AI values of a request; a missing field keeps the current value. */
    Map<String, String> aiValues(Map<String, Object> b) {
        AnalyzerProperties.Ai ai = props.getAi();
        Map<String, String> v = new LinkedHashMap<>();
        String provider = str(b, "provider", props.getTestgen().usesClaude() ? "CLAUDE" : "LOCAL").toUpperCase(Locale.ROOT);
        if (!List.of("LOCAL", "CLAUDE").contains(provider)) {
            throw new AnalyzerException(ErrorCode.API_001, "provider는 LOCAL 또는 CLAUDE");
        }
        v.put(PROVIDER, provider);
        String engine = str(b, "engine", ai.getEngine()).toLowerCase(Locale.ROOT);
        if (!List.of("ollama", "openai", "vllm").contains(engine)) {
            throw new AnalyzerException(ErrorCode.API_001, "engine은 openai(LM Studio·vLLM) 또는 ollama");
        }
        v.put(ENGINE, engine);
        String url = str(b, "baseUrl", ai.getBaseUrl());
        URI u;
        try {
            u = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new AnalyzerException(ErrorCode.API_001, "내부 LLM 주소 형식 오류: " + url);
        }
        if (u.getHost() == null || !List.of("http", "https").contains(String.valueOf(u.getScheme()).toLowerCase(Locale.ROOT))) {
            throw new AnalyzerException(ErrorCode.API_001, "내부 LLM 주소는 http(s)://호스트:포트 형식");
        }
        v.put(BASE_URL, url);
        String hosts = str(b, "allowedHosts", String.join(",", ai.getAllowedHosts()));
        List<String> hl = hosts(hosts);
        if (!hl.isEmpty() && hl.stream().noneMatch(h -> h.equalsIgnoreCase(u.getHost()))) {
            throw new AnalyzerException(ErrorCode.API_001, "내부 LLM 호스트 " + u.getHost() + " 가 허용 호스트 목록에 없습니다");
        }
        v.put(ALLOWED_HOSTS, String.join(",", hl));
        v.put(FAST_MODEL, required(str(b, "fastModel", model(ai, "fast")), "빠른 모델"));
        v.put(QUALITY_MODEL, required(str(b, "qualityModel", model(ai, "quality")), "품질 모델"));
        v.put(CLAUDE_MODEL, required(str(b, "claudeModel", ai.getClaude().getModel()), "Claude 모델"));
        String effort = str(b, "claudeEffort", ai.getClaude().getEffort()).toLowerCase(Locale.ROOT);
        if (!List.of("low", "medium", "high").contains(effort)) {
            throw new AnalyzerException(ErrorCode.API_001, "effort는 low · medium · high");
        }
        v.put(CLAUDE_EFFORT, effort);
        return v;
    }

    Map<String, String> targetDbValues(Map<String, Object> b) {
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        Map<String, String> v = new LinkedHashMap<>();
        boolean enabled = b.get("enabled") instanceof Boolean x ? x : t.isEnabled();
        String url = str(b, "url", t.getUrl() == null ? "" : t.getUrl());
        if (enabled && url.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "대상 DB를 사용하려면 JDBC URL이 필요합니다");
        }
        if (!url.isBlank() && !url.startsWith("jdbc:")) {
            throw new AnalyzerException(ErrorCode.API_001, "JDBC URL은 jdbc: 로 시작해야 합니다");
        }
        v.put(TDB_ENABLED, String.valueOf(enabled));
        v.put(TDB_URL, url);
        v.put(TDB_USER, str(b, "username", t.getUsername() == null ? "" : t.getUsername()));
        v.put(TDB_TIMEOUT, String.valueOf(range(b.get("queryTimeoutSeconds"), t.getQueryTimeoutSeconds(), 1, 600, "조회 시간 제한(초)")));
        v.put(TDB_MAX_ROWS, String.valueOf(range(b.get("maxRows"), t.getMaxRows(), 1, 10000, "최대 행 수")));
        return v;
    }

    /** Sets one analyzer property on the running configuration. */
    void apply(String key, String value) {
        AnalyzerProperties.Ai ai = props.getAi();
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        switch (key) {
            case PROVIDER -> props.getTestgen().setAiProvider(value);
            case ENGINE -> ai.setEngine(value);
            case BASE_URL -> ai.setBaseUrl(value);
            case ALLOWED_HOSTS -> ai.setAllowedHosts(hosts(value));
            case FAST_MODEL -> profile(ai, "fast").setModel(value);
            case QUALITY_MODEL -> profile(ai, "quality").setModel(value);
            case CLAUDE_KEY -> ai.getClaude().setApiKey(value);
            case CLAUDE_MODEL -> ai.getClaude().setModel(value);
            case CLAUDE_EFFORT -> ai.getClaude().setEffort(value);
            case TDB_ENABLED -> t.setEnabled(Boolean.parseBoolean(value));
            case TDB_URL -> t.setUrl(value);
            case TDB_USER -> t.setUsername(value);
            case TDB_PASSWORD -> t.setPassword(value);
            case TDB_TIMEOUT -> t.setQueryTimeoutSeconds(Integer.parseInt(value));
            case TDB_MAX_ROWS -> t.setMaxRows(Integer.parseInt(value));
            default -> log.warn("unknown stored setting {} ignored", key);
        }
    }

    private void secret(Map<String, Object> b, String field, String clearField, String key, String user) {
        if (Boolean.TRUE.equals(b.get(clearField))) {
            delete(key);
            apply(key, null);
        } else if (b.get(field) instanceof String s && !s.isBlank()) {
            store(Map.of(key, s.strip()), user, true);
            apply(key, s.strip());
        }
    }

    private Map<String, String> load() {
        Map<String, String> out = new LinkedHashMap<>();
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT SETTING_KEY, SETTING_VALUE FROM TB_APP_SETTING ORDER BY SETTING_KEY");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.put(rs.getString(1), rs.getString(2) == null ? "" : rs.getString(2));
            }
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.DB_001, "설정 조회 실패: " + e.getMessage(), e);
        }
        return out;
    }

    private void store(Map<String, String> values, String user) {
        store(values, user, false);
    }

    private void store(Map<String, String> values, String user, boolean secret) {
        String sql = "MERGE INTO TB_APP_SETTING s USING (SELECT ? K, ? V FROM DUAL) n ON (s.SETTING_KEY = n.K) "
                + "WHEN MATCHED THEN UPDATE SET s.SETTING_VALUE = n.V, s.SECRET_YN = ?, s.UPDATED_BY = ?, s.UPDATED_AT = SYSTIMESTAMP "
                + "WHEN NOT MATCHED THEN INSERT (SETTING_KEY, SETTING_VALUE, SECRET_YN, UPDATED_BY) VALUES (n.K, n.V, ?, ?)";
        try (Connection con = dataSource.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (Map.Entry<String, String> e : values.entrySet()) {
                ps.setString(1, e.getKey());
                ps.setString(2, e.getValue());
                ps.setString(3, secret ? "Y" : "N");
                ps.setString(4, user);
                ps.setString(5, secret ? "Y" : "N");
                ps.setString(6, user);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.DB_001, "설정 저장 실패: " + e.getMessage(), e);
        }
        log.info("settings {} saved by {}", values.keySet(), user);
    }

    private void delete(String key) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM TB_APP_SETTING WHERE SETTING_KEY = ?")) {
            ps.setString(1, key);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.DB_001, "설정 삭제 실패: " + e.getMessage(), e);
        }
    }

    private static AnalyzerProperties.Profile profile(AnalyzerProperties.Ai ai, String name) {
        return ai.getProfiles().computeIfAbsent(name, k -> new AnalyzerProperties.Profile());
    }

    private static String model(AnalyzerProperties.Ai ai, String name) {
        AnalyzerProperties.Profile p = ai.getProfiles().get(name);
        return p == null ? null : p.getModel();
    }

    static List<String> hosts(String s) {
        if (s == null || s.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.stream(s.split(",")).map(String::strip).filter(x -> !x.isEmpty()).distinct().toList());
    }

    private static String str(Map<String, Object> b, String k, String dflt) {
        Object o = b == null ? null : b.get(k);
        return o == null ? (dflt == null ? "" : dflt) : String.valueOf(o).strip();
    }

    private static String required(String v, String label) {
        if (v == null || v.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, label + " 이름이 필요합니다");
        }
        return v;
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

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int i = s.indexOf('\n');
        return i < 0 ? s : s.substring(0, i);
    }
}
