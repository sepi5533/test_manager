package com.testmanager.analyzer.workbench;

import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.sql.SqlGuard;
import com.testmanager.analyzer.userflow.HitlException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.annotation.PreDestroy;

/**
 * Read-only SQL runner of the work-order screen (data before / after a test run) against the target
 * system DB (analyzer.testgen.target-db). Only one SELECT passes (SqlGuard); the connection is read
 * only, Oracle runs SET TRANSACTION READ ONLY and the transaction is rolled back; rows, statement time
 * and value sizes are capped. Never uses the TESTMGR datasource. SQL text is not logged.
 */
@Service
public class TargetSqlService {

    private static final Logger log = LoggerFactory.getLogger(TargetSqlService.class);
    private static final Pattern REL_DAY = Pattern.compile("\\$\\{today([+-]\\d{1,4})d}");
    static final int MAX_CELL = 4000;

    private final AnalyzerProperties props;
    private volatile HikariDataSource ds;
    /** Pools of test environments with their own DB (DB_MODE=OWN), by ENV_ID (system_info_manager 5.6). */
    private final Map<Long, HikariDataSource> envPools = new java.util.concurrent.ConcurrentHashMap<>();
    private final com.testmanager.analyzer.exec.env.TestEnvService envs;
    private final org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate jdbc;

    public TargetSqlService(AnalyzerProperties props) {
        this(props, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public TargetSqlService(AnalyzerProperties props, com.testmanager.analyzer.exec.env.TestEnvService envs, DataSource tmDataSource) {
        this.props = props;
        this.envs = envs;
        this.jdbc = tmDataSource == null ? null : new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(tmDataSource);
    }

    /**
     * Which DB a system's SQL goes to (system_info_manager 5.6): the given environment, else the system's default
     * environment, when it has its own DB (DB_MODE=OWN); otherwise the global target DB. envId null = global.
     */
    /** Own account of a caller (menu source DB_QUERY): connected per call, never pooled. */
    public record Direct(String url, String username, String password) {
        @Override
        public String toString() {
            return "Direct[" + url + ", " + username + "]";
        }
    }

    public record Target(Long envId, String label, Direct direct) {

        public Target(Long envId, String label) {
            this(envId, label, null);
        }

        public static Target direct(String url, String username, String password) {
            return new Target(null, "직접 접속 " + url + " (" + username + ")", new Direct(url, username, password));
        }
    }

    private Connection connect(Target t) throws SQLException {
        if (t != null && t.direct() != null) {
            java.util.Properties p = new java.util.Properties();
            if (t.direct().username() != null) {
                p.setProperty("user", t.direct().username());
            }
            if (t.direct().password() != null) {
                p.setProperty("password", t.direct().password());
            }
            p.setProperty("oracle.net.CONNECT_TIMEOUT", "10000");
            java.sql.DriverManager.setLoginTimeout(10);
            return java.sql.DriverManager.getConnection(t.direct().url(), p);
        }
        return dataSource(t).getConnection();
    }

    /** Connects with the target and reports who it is; failures come back as ok=false (message without secrets). */
    public Map<String, Object> testConnection(Target t) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("target", t == null ? "전역 대상 DB" : t.label());
        long t0 = System.currentTimeMillis();
        try (Connection con = connect(t)) {
            java.sql.DatabaseMetaData md = con.getMetaData();
            out.put("ok", true);
            out.put("user", md.getUserName());
            out.put("product", md.getDatabaseProductName() + " " + md.getDatabaseMajorVersion() + "." + md.getDatabaseMinorVersion());
            out.put("message", "접속 성공 (" + md.getUserName() + ")");
        } catch (SQLException | RuntimeException e) {
            out.put("ok", false);
            out.put("message", "접속 실패: " + (e instanceof SQLException s && s.getSQLState() != null ? "[" + s.getSQLState() + "] " : "")
                    + firstLine(e.getMessage()));
        }
        out.put("elapsedMs", System.currentTimeMillis() - t0);
        return out;
    }

    public Target target(String systemCode, Long envId) {
        if (jdbc == null || envs == null) {
            return new Target(null, "전역 대상 DB");
        }
        Long id = envId;
        if (id == null && systemCode != null && !systemCode.isBlank()) {
            List<Long> ids = jdbc.queryForList("SELECT DEFAULT_ENV_ID FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c AND DEFAULT_ENV_ID IS NOT NULL",
                    new org.springframework.jdbc.core.namedparam.MapSqlParameterSource("c", systemCode.strip()), Long.class);
            id = ids.isEmpty() ? null : ids.get(0);
        }
        if (id != null) {
            Map<String, Object> env = envs.get(id);
            if ("OWN".equals(env.get("dbMode")) && env.get("dbUrl") != null && !String.valueOf(env.get("dbUrl")).isBlank()) {
                return new Target(id, "실행 환경 '" + env.get("envName") + "' 전용 DB (" + env.get("dbUsername") + ")");
            }
        }
        return new Target(null, "전역 대상 DB");
    }

    private DataSource dataSource(Target t) {
        if (t == null || t.envId() == null) {
            return dataSource();
        }
        return envPools.computeIfAbsent(t.envId(), id -> {
            Map<String, Object> env = envs.get(id);
            HikariConfig c = new HikariConfig();
            c.setJdbcUrl(String.valueOf(env.get("dbUrl")));
            c.setUsername(env.get("dbUsername") == null ? null : String.valueOf(env.get("dbUsername")));
            c.setPassword(envs.secretValues(id).get("DB_PASSWORD"));
            c.setReadOnly(true);
            c.setAutoCommit(false);
            c.setMaximumPoolSize(2);
            c.setMinimumIdle(0);
            c.setConnectionTimeout(10_000);
            c.setPoolName("tm-env-db-" + id);
            c.setInitializationFailTimeout(-1);
            return new HikariDataSource(c);
        });
    }

    public Map<String, Object> status() {
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        Map<String, Object> m = new LinkedHashMap<>();
        boolean ok = t.isEnabled() && t.getUrl() != null && !t.getUrl().isBlank();
        m.put("enabled", ok);
        m.put("url", ok ? t.getUrl().replaceAll("(?i)(password|pwd)=[^;&]*", "$1=***") : null);
        m.put("username", ok ? t.getUsername() : null);
        m.put("maxRows", t.getMaxRows());
        m.put("queryTimeoutSeconds", t.getQueryTimeoutSeconds());
        return m;
    }

    private DataSource dataSource() {
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        if (!t.isEnabled() || t.getUrl() == null || t.getUrl().isBlank()) {
            throw new AnalyzerException(ErrorCode.WORK_001,
                    "대상 DB가 설정되지 않음 (analyzer.testgen.target-db.enabled/url/username/password · TARGET_DB_*)");
        }
        HikariDataSource d = ds;
        if (d == null) {
            synchronized (this) {
                d = ds;
                if (d == null) {
                    HikariConfig c = new HikariConfig();
                    c.setJdbcUrl(t.getUrl());
                    c.setUsername(t.getUsername());
                    c.setPassword(t.getPassword());
                    c.setReadOnly(true);
                    c.setAutoCommit(false);
                    c.setMaximumPoolSize(2);
                    c.setMinimumIdle(0);
                    c.setConnectionTimeout(10_000);
                    c.setPoolName("tm-target-db");
                    c.setInitializationFailTimeout(-1);
                    ds = d = new HikariDataSource(c);
                }
            }
        }
        return d;
    }

    @PreDestroy
    void close() {
        if (ds != null) {
            ds.close();
        }
        envPools.values().forEach(HikariDataSource::close);
    }

    /** Closes the pool after a settings change; the next call connects with the new values. */
    public synchronized void reset() {
        HikariDataSource d = ds;
        ds = null;
        if (d != null) {
            d.close();
        }
        List<HikariDataSource> pools = new ArrayList<>(envPools.values());
        envPools.clear();
        pools.forEach(HikariDataSource::close);
    }

    private static final String COLUMN_META_SQL = """
            SELECT c.OWNER, c.TABLE_NAME, c.COLUMN_NAME, c.COLUMN_ID, c.DATA_TYPE,
                   CASE WHEN c.DATA_TYPE IN ('VARCHAR2', 'NVARCHAR2', 'CHAR', 'NCHAR', 'VARCHAR') THEN c.CHAR_LENGTH
                        WHEN c.DATA_TYPE = 'NUMBER' THEN c.DATA_PRECISION ELSE c.DATA_LENGTH END AS DATA_LEN,
                   c.NULLABLE,
                   (SELECT MIN(cc.POSITION) FROM ALL_CONSTRAINTS k
                      JOIN ALL_CONS_COLUMNS cc ON cc.OWNER = k.OWNER AND cc.CONSTRAINT_NAME = k.CONSTRAINT_NAME
                     WHERE k.OWNER = c.OWNER AND k.TABLE_NAME = c.TABLE_NAME AND k.CONSTRAINT_TYPE = 'P'
                       AND cc.COLUMN_NAME = c.COLUMN_NAME) AS PK_POSITION,
                   m.COMMENTS
              FROM ALL_TAB_COLUMNS c
              LEFT JOIN ALL_COL_COMMENTS m ON m.OWNER = c.OWNER AND m.TABLE_NAME = c.TABLE_NAME AND m.COLUMN_NAME = c.COLUMN_NAME
             WHERE c.TABLE_NAME IN (%s)
             ORDER BY CASE WHEN c.OWNER = ? THEN 0 WHEN c.OWNER = SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') THEN 1 ELSE 2 END, c.OWNER, c.TABLE_NAME, c.COLUMN_ID
            """;

    /**
     * Column dictionary of tables in a system's target DB (Oracle ALL_TAB_COLUMNS, read only): one owner per table,
     * the default schema of the system's environment first, then the connected one. Rows carry the TB_DB_COLUMN_META keys (ownerName, tableName, columnName, columnId,
     * dataType, dataLength [char length / precision], nullable Y/N, pkPosition, comments). Throws when the DB is not set.
     */
    public List<Map<String, Object>> columnMeta(String systemCode, java.util.Collection<String> tables) {
        List<String> names = tables.stream().filter(t -> t != null && !t.isBlank()).map(t -> t.strip().toUpperCase(java.util.Locale.ROOT))
                .distinct().toList();
        List<Map<String, Object>> out = new ArrayList<>();
        if (names.isEmpty()) {
            return out;
        }
        Map<String, String> ownerOf = new java.util.HashMap<>();
        String schema = defaultSchema(systemCode);
        try (Connection con = connect(target(systemCode, null))) {
            for (int from = 0; from < names.size(); from += 900) {
                List<String> chunk = names.subList(from, Math.min(names.size(), from + 900));
                String sql = COLUMN_META_SQL.formatted(String.join(",", java.util.Collections.nCopies(chunk.size(), "?")));
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setQueryTimeout(Math.max(5, props.getTestgen().getTargetDb().getQueryTimeoutSeconds()));
                    for (int i = 0; i < chunk.size(); i++) {
                        ps.setString(i + 1, chunk.get(i));
                    }
                    ps.setString(chunk.size() + 1, schema);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String owner = rs.getString(1);
                            String table = rs.getString(2);
                            if (!owner.equals(ownerOf.computeIfAbsent(table, k -> owner))) {
                                continue;
                            }
                            Map<String, Object> c = new LinkedHashMap<>();
                            c.put("ownerName", owner);
                            c.put("tableName", table);
                            c.put("columnName", rs.getString(3));
                            c.put("columnId", rs.getObject(4) == null ? null : rs.getLong(4));
                            c.put("dataType", rs.getString(5));
                            c.put("dataLength", rs.getObject(6) == null ? null : rs.getLong(6));
                            c.put("nullable", "N".equals(rs.getString(7)) ? "N" : "Y");
                            c.put("pkPosition", rs.getObject(8) == null ? null : rs.getLong(8));
                            String cm = rs.getString(9);
                            c.put("comments", cm == null ? null : cm.length() > 1000 ? cm.substring(0, 1000) : cm);
                            out.add(c);
                        }
                    }
                }
            }
            con.rollback();
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.WORK_001, "대상 DB 컬럼 메타 조회 실패: "
                    + (e.getSQLState() != null ? "[" + e.getSQLState() + "] " : "") + firstLine(e.getMessage()));
        }
        return out;
    }

    /**
     * DEFAULT_SCHEMA of the system's default environment, also when that uses the global target DB; without a default environment
     * the one schema its environments in use agree on. Null when there is none.
     */
    private String defaultSchema(String systemCode) {
        if (jdbc == null || systemCode == null || systemCode.isBlank()) {
            return null;
        }
        String sql = "SELECT DISTINCT UPPER(TRIM(e.DEFAULT_SCHEMA)) FROM TB_TEST_ENV e JOIN TB_SYS_SYSTEM s ON s.SYSTEM_CODE = e.PROJECT_CODE"
                + " WHERE s.SYSTEM_CODE = :c AND TRIM(e.DEFAULT_SCHEMA) IS NOT NULL AND (e.ENV_ID = s.DEFAULT_ENV_ID OR s.DEFAULT_ENV_ID IS NULL AND e.USE_YN = 'Y')";
        List<String> found = jdbc.queryForList(sql, Map.of("c", systemCode.strip()), String.class);
        return found.size() == 1 ? found.get(0) : null;
    }

    /** Named binds (:name) → JDBC ?, outside string literals, quoted identifiers and comments. */
    public record Positional(String sql, List<String> names) {
    }

    public static Positional positional(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        List<String> names = new ArrayList<>();
        int i = 0;
        int n = sql.length();
        while (i < n) {
            char c = sql.charAt(i);
            if (c == '\'' || c == '"') {
                int j = i + 1;
                while (j < n) {
                    if (sql.charAt(j) == c) {
                        if (j + 1 < n && sql.charAt(j + 1) == c) {
                            j += 2;
                            continue;
                        }
                        break;
                    }
                    j++;
                }
                out.append(sql, i, Math.min(n, j + 1));
                i = j + 1;
            } else if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                int j = sql.indexOf('\n', i);
                j = j < 0 ? n : j;
                out.append(sql, i, j);
                i = j;
            } else if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int j = sql.indexOf("*/", i + 2);
                j = j < 0 ? n : j + 2;
                out.append(sql, i, j);
                i = j;
            } else if (c == ':' && i + 1 < n && Character.isLetter(sql.charAt(i + 1))
                    && (i == 0 || !(Character.isLetterOrDigit(sql.charAt(i - 1)) || sql.charAt(i - 1) == '_' || sql.charAt(i - 1) == ':'))) {
                int j = i + 1;
                while (j < n && (Character.isLetterOrDigit(sql.charAt(j)) || sql.charAt(j) == '_')) {
                    j++;
                }
                names.add(sql.substring(i + 1, j));
                out.append('?');
                i = j;
            } else {
                out.append(c);
                i++;
            }
        }
        return new Positional(out.toString(), names);
    }

    /** ${today}, ${today±Nd} (yyyyMMdd), ${now} (yyyyMMddHHmmss); other values as given. */
    static Object resolve(Object v, LocalDateTime now) {
        if (!(v instanceof String s)) {
            return v;
        }
        String t = s.strip();
        if ("${today}".equals(t)) {
            return now.toLocalDate().format(DateTimeFormatter.BASIC_ISO_DATE);
        }
        if ("${now}".equals(t)) {
            return now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        }
        Matcher m = REL_DAY.matcher(t);
        if (m.matches()) {
            return now.toLocalDate().plusDays(Long.parseLong(m.group(1))).format(DateTimeFormatter.BASIC_ISO_DATE);
        }
        if (t.startsWith("${") && t.endsWith("}")) {
            throw new AnalyzerException(ErrorCode.API_001, "SQL 실행기에서 풀 수 없는 표현식: " + t + " (값을 직접 입력)");
        }
        return v;
    }

    /** Rows a menu SELECT may return (menu import reads the whole menu table, not a screen of rows). */
    public static final int MENU_MAX_ROWS = 10000;

    public Map<String, Object> execute(String sql, Map<String, Object> binds, Integer maxRows, String user) {
        return execute(sql, binds, maxRows, user, null);
    }

    /** On the system's DB (default environment with its own DB), else the global target DB. */
    public Map<String, Object> execute(String sql, Map<String, Object> binds, Integer maxRows, String user, String systemCode) {
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        return executeCapped(sql, binds, Math.max(1, Math.min(maxRows == null ? t.getMaxRows() : maxRows, t.getMaxRows())), user,
                target(systemCode, null));
    }

    /** As {@link #execute}, with the row cap given by the caller (server-side uses such as menu import). */
    public Map<String, Object> executeCapped(String sql, Map<String, Object> binds, int cap, String user) {
        return executeCapped(sql, binds, cap, user, null);
    }

    public Map<String, Object> executeCapped(String sql, Map<String, Object> binds, int cap, String user, Target target) {
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        Map<String, Object> b = binds == null ? Map.of() : binds;
        SqlGuard.Result g = SqlGuard.check(sql, List.of(), b.keySet(), cap);
        if (!g.ok()) {
            List<Map<String, Object>> v = new ArrayList<>();
            g.violations().forEach(x -> v.add(Map.of("code", x.code(), "message", x.message())));
            throw new HitlException(ErrorCode.TGEN_004, "조회(SELECT) 1문장만 실행할 수 있음").with("violations", v);
        }
        Positional p = positional(g.sql());
        LocalDateTime now = LocalDateTime.now();
        long t0 = System.currentTimeMillis();
        try (Connection con = connect(target)) {
            con.setReadOnly(true);
            con.setAutoCommit(false);
            try {
                if (con.getMetaData().getDatabaseProductName().toLowerCase().contains("oracle")) {
                    try (Statement st = con.createStatement()) {
                        st.execute("SET TRANSACTION READ ONLY");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(p.sql())) {
                    ps.setQueryTimeout(Math.max(1, t.getQueryTimeoutSeconds()));
                    ps.setMaxRows(cap + 1);
                    for (int i = 0; i < p.names().size(); i++) {
                        ps.setObject(i + 1, resolve(b.get(p.names().get(i)), now));
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        Map<String, Object> out = read(rs, cap);
                        out.put("elapsedMs", System.currentTimeMillis() - t0);
                        out.put("executedSql", p.sql());
                        out.put("bindOrder", p.names());
                        out.put("target", target == null ? "전역 대상 DB" : target.label());
                        log.info("target sql by {}: {} chars, {} rows, {} ms", user, sql.length(), out.get("rowCount"), out.get("elapsedMs"));
                        return out;
                    }
                }
            } finally {
                con.rollback();
            }
        } catch (SQLException e) {
            log.info("target sql by {} failed: {} {}", user, e.getSQLState(), e.getErrorCode());
            throw new AnalyzerException(ErrorCode.WORK_003, (e.getSQLState() == null ? "" : "[" + e.getSQLState() + "] ") + firstLine(e.getMessage()));
        }
    }

    private static Map<String, Object> read(ResultSet rs, int cap) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount();
        List<Map<String, Object>> columns = new ArrayList<>();
        for (int c = 1; c <= cols; c++) {
            columns.add(Map.of("name", md.getColumnLabel(c), "type", String.valueOf(md.getColumnTypeName(c))));
        }
        List<List<Object>> rows = new ArrayList<>();
        boolean truncated = false;
        while (rs.next()) {
            if (rows.size() >= cap) {
                truncated = true;
                break;
            }
            List<Object> row = new ArrayList<>(cols);
            for (int c = 1; c <= cols; c++) {
                row.add(value(rs.getObject(c)));
            }
            rows.add(row);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("columns", columns);
        out.put("rows", rows);
        out.put("rowCount", rows.size());
        out.put("truncated", truncated);
        return out;
    }

    static Object value(Object v) throws SQLException {
        if (v == null || v instanceof String s && s.length() <= MAX_CELL || v instanceof Boolean) {
            return v;
        }
        if (v instanceof BigDecimal d) {
            return d.toPlainString().length() > 15 ? d.toPlainString() : d;
        }
        if (v instanceof Number) {
            return v;
        }
        if (v instanceof Timestamp ts) {
            return ts.toLocalDateTime().toString();
        }
        if (v instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        if (v instanceof LocalDate || v instanceof LocalDateTime) {
            return v.toString();
        }
        if (v instanceof Clob c) {
            long len = c.length();
            String s = c.getSubString(1, (int) Math.min(len, MAX_CELL));
            return len > MAX_CELL ? s + "… (" + len + "자)" : s;
        }
        if (v instanceof Blob bl) {
            return "[BLOB " + bl.length() + " bytes]";
        }
        if (v instanceof byte[] bytes) {
            return "[RAW " + bytes.length + " bytes]";
        }
        String s = v.toString();
        if (v.getClass().getName().startsWith("oracle.sql.") || v.getClass().getName().startsWith("oracle.jdbc.")) {
            try {
                Object ts = v.getClass().getMethod("timestampValue").invoke(v);
                if (ts instanceof Timestamp t) {
                    return t.toLocalDateTime().toString();
                }
            } catch (ReflectiveOperationException e) {
                // keep toString
            }
        }
        return s.length() > MAX_CELL ? s.substring(0, MAX_CELL) + "…" : s;
    }

    private static String firstLine(String m) {
        if (m == null) {
            return "SQL 오류";
        }
        int nl = m.indexOf('\n');
        return nl < 0 ? m : m.substring(0, nl);
    }
}
