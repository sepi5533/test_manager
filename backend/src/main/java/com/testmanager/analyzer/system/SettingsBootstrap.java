package com.testmanager.analyzer.system;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.menu.FileMenuSource;
import com.testmanager.analyzer.source.CharsetDetector;
import com.testmanager.analyzer.system.rule.RuleCatalog;

/**
 * Phase-2 data moves at start-up (system_info_manager 5.2, 5.6, 5.9), after SystemBootstrap. Each one-time step is
 * recorded in TB_SYS_SETUP_STEP:
 * <ul>
 * <li>legacy rules: the cpms-only values application.yml held for every system (system/legacy-analyze-rules.json) become
 * rules of the systems that already had screen-analysis RUNs, and their charset becomes MS949 (the former global
 * default), so their results stay the same now that the global defaults are generic;</li>
 * <li>menu source: a system with a stored menu query (menus/{code}.sql) gets a DB_QUERY menu source, one with only a
 * stored CSV (menus/{code}.csv) a FILE_CSV one. Order rule TREE keeps the current SCR numbering.</li>
 * </ul>
 * Every start: plain-text test environment secrets are encrypted (Q3).
 */
@Component
public class SettingsBootstrap {

    private static final Logger log = LoggerFactory.getLogger(SettingsBootstrap.class);
    static final String USER = "SYSTEM_BOOTSTRAP";
    static final String STEP_RULES = "v14.legacy-rules";
    static final String STEP_MENU = "v14.menu-source";

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final AnalyzerProperties props;
    private final SecretCipher cipher;

    public SettingsBootstrap(DataSource dataSource, PlatformTransactionManager txManager, AnalyzerProperties props, SecretCipher cipher) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(txManager);
        this.props = props;
        this.cipher = cipher;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(200)
    public void bootstrap() {
        try {
            if (!done(STEP_RULES)) {
                tx.executeWithoutResult(s -> legacyRules());
            }
            if (!done(STEP_MENU)) {
                tx.executeWithoutResult(s -> menuSources());
            }
            tx.executeWithoutResult(s -> encryptEnvSecrets());
        } catch (RuntimeException e) {
            log.error("system settings bootstrap failed (the server keeps running; fix and restart): {}", e.getMessage(), e);
        }
    }

    /** Systems analyzed with the former global cpms values get them as their own rules. */
    @SuppressWarnings("unchecked")
    void legacyRules() {
        Map<String, Object> legacy;
        try (InputStream in = getClass().getResourceAsStream("/system/legacy-analyze-rules.json")) {
            legacy = JsonUtil.toMap(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("system/legacy-analyze-rules.json not readable", e);
        }
        List<String> systems = jdbc.queryForList("SELECT S.SYSTEM_CODE FROM TB_SYS_SYSTEM S WHERE S.BASE_FE_RUN_ID IS NOT NULL OR EXISTS ("
                + "SELECT 1 FROM TB_ANALYSIS_RUN R WHERE R.PROJECT_CODE = S.SYSTEM_CODE AND R.SOURCE_KIND IN ('FRONTEND', 'FULL') "
                + "AND R.STATUS = 'COMPLETED') ORDER BY S.SYSTEM_CODE", new MapSqlParameterSource(), String.class);
        String charset = (String) legacy.get("charset");
        for (String code : systems) {
            for (Map<String, Object> r : (List<Map<String, Object>>) legacy.get("rules")) {
                String key = (String) r.get("key");
                RuleCatalog.Rule rule = RuleCatalog.editable(key);
                MapSqlParameterSource p = new MapSqlParameterSource("c", code).addValue("k", key).addValue("g", rule.group())
                        .addValue("v", JsonUtil.toJson(r.get("value"))).addValue("m", r.get("mergeMode")).addValue("memo", r.get("memo"))
                        .addValue("u", USER);
                Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_ANALYZE_RULE WHERE SYSTEM_CODE = :c AND RULE_KEY = :k", p, Integer.class);
                if (n != null && n > 0) {
                    continue;
                }
                jdbc.update("INSERT INTO TB_SYS_ANALYZE_RULE (SYSTEM_CODE, RULE_KEY, RULE_GROUP, VALUE_JSON, MERGE_MODE, MEMO, USE_YN, REG_ID) "
                        + "VALUES (:c, :k, :g, JSON(:v), :m, :memo, 'Y', :u)", p);
                jdbc.update("INSERT INTO TB_SYS_ANALYZE_RULE_HIST (SYSTEM_CODE, RULE_KEY, OLD_VALUE_JSON, NEW_VALUE_JSON, CHANGE_NOTE, CHANGED_BY) "
                        + "VALUES (:c, :k, NULL, JSON(:h), :memo, :u)", p.addValue("h",
                        JsonUtil.toJson(Map.of("value", r.get("value"), "mergeMode", r.get("mergeMode"), "useYn", "Y"))));
            }
            int cs = jdbc.update("UPDATE TB_SYS_SYSTEM SET SOURCE_CHARSET = :cs, MOD_ID = :u, MOD_DT = SYSTIMESTAMP "
                    + "WHERE SYSTEM_CODE = :c AND SOURCE_CHARSET IS NULL", new MapSqlParameterSource("c", code).addValue("cs", charset).addValue("u", USER));
            log.info("system {}: former global analysis values moved to system rules{}", code, cs > 0 ? ", charset " + charset : "");
        }
        step(STEP_RULES, "systems: " + String.join(", ", systems));
    }

    /** Menu source rows from the files of the work-order screen's menu import. */
    void menuSources() {
        List<String> systems = jdbc.queryForList("SELECT SYSTEM_CODE FROM TB_SYS_SYSTEM S WHERE NOT EXISTS (SELECT 1 FROM TB_SYS_MENU_SOURCE M "
                + "WHERE M.SYSTEM_CODE = S.SYSTEM_CODE) ORDER BY SYSTEM_CODE", new MapSqlParameterSource(), String.class);
        StringBuilder note = new StringBuilder();
        for (String code : systems) {
            Path csv = Path.of(props.getWorkspaceDir(), "menus", code + ".csv");
            Path sql = Path.of(props.getWorkspaceDir(), "menus", code + ".sql");
            if (!Files.isRegularFile(csv) && !Files.isRegularFile(sql)) {
                continue;
            }
            try {
                String query = Files.isRegularFile(sql) ? Files.readString(sql, StandardCharsets.UTF_8).strip() : null;
                Integer rows = null;
                if (Files.isRegularFile(csv)) {
                    rows = FileMenuSource.parse(CharsetDetector.decode(Files.readAllBytes(csv), StandardCharsets.UTF_8).text(), csv.getFileName().toString()).size();
                }
                String type = query != null && !query.isEmpty() ? "DB_QUERY" : "FILE_CSV";
                jdbc.update("INSERT INTO TB_SYS_MENU_SOURCE (SYSTEM_CODE, SOURCE_TYPE, QUERY_TEXT, FILE_NAME, STORE_PATH, ORDER_RULE, LEAF_ONLY_YN, "
                        + "LAST_LOADED_AT, LAST_LOADED_ROWS, LAST_LOADED_BY, REG_ID) VALUES (:c, :t, :q, :fn, :sp, 'TREE', :leaf, "
                        + "CASE WHEN :n IS NULL THEN NULL ELSE SYSTIMESTAMP END, :n, :u, :u)",
                        new MapSqlParameterSource("c", code).addValue("t", type).addValue("q", "DB_QUERY".equals(type) ? query : null)
                                .addValue("fn", Files.isRegularFile(csv) ? csv.getFileName().toString() : null).addValue("sp", "menus/" + code + ".csv")
                                .addValue("leaf", props.getFrontend().getMenu().isLeafOnly() ? "Y" : "N").addValue("n", rows).addValue("u", USER));
                note.append(code).append('=').append(type).append(' ');
                log.info("system {}: menu source {} registered from the stored menu files", code, type);
            } catch (IOException e) {
                log.warn("system {}: stored menu files not readable, menu source not registered: {}", code, e.getMessage());
            }
        }
        step(STEP_MENU, note.toString().strip());
    }

    /** Encrypts test environment secrets written before encryption (idempotent). */
    void encryptEnvSecrets() {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT ENV_ID, SECRET_KIND, SECRET_VALUE FROM TB_TEST_ENV_SECRET "
                + "WHERE SECRET_VALUE NOT LIKE 'ENC1:%'", new MapSqlParameterSource());
        for (Map<String, Object> r : rows) {
            jdbc.update("UPDATE TB_TEST_ENV_SECRET SET SECRET_VALUE = :v WHERE ENV_ID = :e AND SECRET_KIND = :k",
                    new MapSqlParameterSource("v", cipher.encrypt(String.valueOf(r.get("SECRET_VALUE")))).addValue("e", r.get("ENV_ID"))
                            .addValue("k", r.get("SECRET_KIND")));
        }
        if (!rows.isEmpty()) {
            log.info("{} test environment secret(s) encrypted", rows.size());
        }
    }

    private boolean done(String key) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SETUP_STEP WHERE STEP_KEY = :k", new MapSqlParameterSource("k", key), Integer.class);
        return n != null && n > 0;
    }

    private void step(String key, String note) {
        jdbc.update("INSERT INTO TB_SYS_SETUP_STEP (STEP_KEY, NOTE) VALUES (:k, :n)", new MapSqlParameterSource("k", key)
                .addValue("n", note == null || note.isEmpty() ? null : note.length() > 2000 ? note.substring(0, 2000) : note));
    }
}
