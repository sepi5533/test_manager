package com.testmanager.analyzer.exec.engine;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.sql.SqlGuard;
import com.testmanager.analyzer.workbench.TargetSqlService;

/**
 * Read-only execution of verify SQL against the environment's verification DB (step5 7.3):
 * SqlGuard re-check, setReadOnly + SET TRANSACTION READ ONLY, CURRENT_SCHEMA, query timeout,
 * row cap, rollback. One connection per TC run, opened lazily.
 */
public class DbVerifier implements AutoCloseable, DbSnapshot.Source {

    /** SQL failure classified as environment (BLOCK) or specification (FAIL). */
    public static final class DbFailure extends Exception {
        public final boolean block;
        public final String code;

        DbFailure(boolean block, String code, String message) {
            super(message);
            this.block = block;
            this.code = code;
        }
    }

    private static final Pattern SCHEMA = Pattern.compile("^[A-Za-z][A-Za-z0-9_$#]{0,127}$");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final EnvRuntime env;
    private Connection con;

    public DbVerifier(EnvRuntime env) {
        this.env = env;
    }

    public ExpectedJudge.Rows query(String sql, Map<String, Object> binds, int cap) throws DbFailure {
        SqlGuard.Result g = SqlGuard.check(sql, List.of(), binds.keySet(), cap);
        if (!g.ok()) {
            throw new DbFailure(false, "GUARD", "SQL 안전 검사 위반: " + g.violations().stream().map(SqlGuard.Violation::message)
                    .reduce((a, b) -> a + "; " + b).orElse(""));
        }
        return run(g.sql(), binds, cap);
    }

    private static final Pattern PROBE_FORBIDDEN = Pattern.compile(
            "\\b(INSERT|UPDATE|DELETE|MERGE|CREATE|ALTER|DROP|TRUNCATE|GRANT|REVOKE|CALL|EXECUTE|EXEC|BEGIN|DECLARE|COMMIT|ROLLBACK|LOCK)\\b"
                    + "|\\bFOR\\s+UPDATE\\b|@");

    /**
     * A query the system's own mapper defines (data fitting, FIT_QUERY): the function allow-list of verify SQL does
     * not fit application SQL, so only "one SELECT, no writing keyword" is checked here; the connection is read only
     * (READ ONLY transaction, rolled back) as for every query of this class.
     */
    public ExpectedJudge.Rows probe(String sql, Map<String, Object> binds, int cap) throws DbFailure {
        String bare = com.testmanager.analyzer.testgen.sql.SqlGuard.stripLiteralsAndCommentsPublic(sql).toUpperCase(Locale.ROOT);
        if (PROBE_FORBIDDEN.matcher(bare).find() || bare.contains(";")) {
            throw new DbFailure(false, "GUARD", "조회 SQL이 아님 (쓰기·잠금 구문)");
        }
        try {
            com.testmanager.analyzer.testgen.sql.SqlRelaxer.parse(sql);
        } catch (Exception e) {
            throw new DbFailure(false, "PARSE", "SQL 해석 실패: " + firstLine(String.valueOf(e.getMessage())));
        }
        return run(sql, binds, cap);
    }

    private ExpectedJudge.Rows run(String sql, Map<String, Object> binds, int cap) throws DbFailure {
        TargetSqlService.Positional p = TargetSqlService.positional(sql);
        try {
            Connection c = connection();
            try (PreparedStatement ps = c.prepareStatement(p.sql())) {
                ps.setQueryTimeout(env.dbQueryTimeoutSec());
                ps.setMaxRows(cap + 1);
                ps.setFetchSize(Math.min(500, cap + 1));
                for (int i = 0; i < p.names().size(); i++) {
                    ps.setObject(i + 1, binds.get(p.names().get(i)));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData md = rs.getMetaData();
                    List<String> cols = new ArrayList<>();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        cols.add(md.getColumnLabel(i).toUpperCase(Locale.ROOT));
                    }
                    List<List<String>> rows = new ArrayList<>();
                    while (rs.next() && rows.size() < cap) {
                        List<String> r = new ArrayList<>(cols.size());
                        for (int i = 1; i <= cols.size(); i++) {
                            int type = md.getColumnType(i);
                            boolean ts = type == java.sql.Types.TIMESTAMP || type == java.sql.Types.DATE || type == -101 || type == -102;
                            r.add(ts ? text(rs.getTimestamp(i)) : text(rs.getObject(i)));
                        }
                        rows.add(r);
                    }
                    return new ExpectedJudge.Rows(cols, rows);
                }
            } finally {
                c.rollback();
            }
        } catch (SQLException e) {
            int code = e.getErrorCode();
            String msg = firstLine(e.getMessage());
            // ORA-00942 table missing, ORA-01031 privileges, network / timeout → environment problem
            boolean block = code == 942 || code == 1031 || code == 1013 || code == 17002 || code == 17008
                    || (e.getSQLState() != null && e.getSQLState().startsWith("08"));
            throw new DbFailure(block, code == 0 ? e.getSQLState() : "ORA-" + String.format("%05d", code), msg);
        }
    }

    // ------------------------------------------------------------------ table snapshots (names checked by DbSnapshot)

    @Override
    public long count(String table) throws DbFailure {
        return Long.parseLong(run("SELECT COUNT(*) FROM " + table, Map.of(), 1).rows().get(0).get(0));
    }

    @Override
    public List<String> keys(String table) throws DbFailure {
        String owner = env.defaultSchema() == null || env.defaultSchema().isBlank() ? env.dbUser() : env.defaultSchema();
        return run("SELECT c.COLUMN_NAME FROM ALL_CONSTRAINTS k JOIN ALL_CONS_COLUMNS c ON c.OWNER = k.OWNER AND c.CONSTRAINT_NAME = k.CONSTRAINT_NAME "
                + "WHERE k.OWNER = :o AND k.TABLE_NAME = :t AND k.CONSTRAINT_TYPE = 'P' ORDER BY c.POSITION",
                Map.of("o", String.valueOf(owner).strip().toUpperCase(Locale.ROOT), "t", table.toUpperCase(Locale.ROOT)), 32)
                .rows().stream().map(r -> r.get(0)).toList();
    }

    @Override
    public ExpectedJudge.Rows rows(String table, int cap) throws DbFailure {
        return run("SELECT t.*, ROWIDTOCHAR(t.ROWID) AS TM_ROWID FROM " + table + " t", Map.of(), cap);
    }

    private Connection connection() throws SQLException {
        if (con != null && !con.isClosed()) {
            return con;
        }
        Properties info = new Properties();
        if (env.dbUser() != null) {
            info.setProperty("user", env.dbUser());
        }
        if (env.dbPassword() != null) {
            info.setProperty("password", env.dbPassword());
        }
        info.setProperty("oracle.net.CONNECT_TIMEOUT", "10000");
        DriverManager.setLoginTimeout(10);
        Connection c = DriverManager.getConnection(env.dbUrl(), info);
        c.setReadOnly(true);
        c.setAutoCommit(false);
        boolean oracle = c.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("oracle");
        if (oracle) {
            String schema = env.defaultSchema();
            if (schema != null && !schema.isBlank() && SCHEMA.matcher(schema.strip()).matches()) {
                try (Statement st = c.createStatement()) {
                    st.execute("ALTER SESSION SET CURRENT_SCHEMA = " + schema.strip());
                }
            }
            try (Statement st = c.createStatement()) {
                st.execute("SET TRANSACTION READ ONLY");
            }
        }
        con = c;
        return c;
    }

    private static String text(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Timestamp t) {
            return t.toLocalDateTime().format(TS);
        }
        if (o instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        if (o instanceof java.sql.Clob c) {
            try {
                return c.getSubString(1, (int) Math.min(c.length(), 4000));
            } catch (SQLException e) {
                return "(CLOB)";
            }
        }
        if (o instanceof byte[]) {
            return "(BLOB)";
        }
        return String.valueOf(o);
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int i = s.indexOf('\n');
        return (i < 0 ? s : s.substring(0, i)).strip();
    }

    @Override
    public void close() {
        if (con != null) {
            try {
                con.rollback();
                con.close();
            } catch (SQLException e) {
                // ignore
            }
            con = null;
        }
    }
}
