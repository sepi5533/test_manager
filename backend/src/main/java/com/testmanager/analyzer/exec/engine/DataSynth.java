package com.testmanager.analyzer.exec.engine;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.workbench.TargetSqlService;

/**
 * Phase 2 of data fitting: writes to the system's DB. Its only write is {@link #cloneRow}, a copy of one existing row
 * with one column changed (and the primary key moved on when that column is not part of it); nothing is committed
 * unless {@link DataFitter} saw the copy make the screen's query find rows. Own connection, apart from the read-only
 * verification one.
 */
public class DataSynth implements DataFitter.Writer, AutoCloseable {

    private static final Pattern IDENT = Pattern.compile("^[A-Z][A-Z0-9_$#]{0,127}$");
    private static final Pattern SCHEMA = Pattern.compile("^[A-Za-z][A-Za-z0-9_$#]{0,127}$");
    private static final DateTimeFormatter ID = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private final EnvRuntime env;
    private Connection con;

    public DataSynth(EnvRuntime env) {
        this.env = env;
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
        c.setAutoCommit(false);
        String schema = env.defaultSchema();
        if (schema != null && !schema.isBlank() && SCHEMA.matcher(schema.strip()).matches()
                && c.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("oracle")) {
            try (Statement st = c.createStatement()) {
                st.execute("ALTER SESSION SET CURRENT_SCHEMA = " + schema.strip());
            }
        }
        con = c;
        return c;
    }

    @Override
    public ExpectedJudge.Rows query(String sql, Map<String, Object> binds, int cap) throws SQLException {
        TargetSqlService.Positional p = TargetSqlService.positional(sql);
        try (PreparedStatement ps = connection().prepareStatement(p.sql())) {
            ps.setQueryTimeout(env.dbQueryTimeoutSec());
            ps.setMaxRows(cap + 1);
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
                    List<String> r = new ArrayList<>();
                    for (int i = 1; i <= cols.size(); i++) {
                        Object o = rs.getObject(i);
                        r.add(o == null ? null : String.valueOf(o));
                    }
                    rows.add(r);
                }
                return new ExpectedJudge.Rows(cols, rows);
            }
        }
    }

    @Override
    public Map<String, Object> cloneRow(String table, String rowid, String column, Object value) throws SQLException {
        String owner = null;
        String name = table.toUpperCase(Locale.ROOT);
        if (name.contains(".")) {
            owner = name.substring(0, name.indexOf('.'));
            name = name.substring(name.indexOf('.') + 1);
        }
        String col = column.toUpperCase(Locale.ROOT);
        if (!IDENT.matcher(name).matches() || !IDENT.matcher(col).matches() || (owner != null && !IDENT.matcher(owner).matches())) {
            throw new SQLException("잘못된 이름: " + table + "." + column);
        }
        Connection c = connection();
        String ownerExpr = owner == null ? "SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA')" : "?";
        // writable columns and the primary key
        Map<String, String[]> cols = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH FROM ALL_TAB_COLS WHERE OWNER = " + ownerExpr
                + " AND TABLE_NAME = ? AND HIDDEN_COLUMN = 'NO' AND VIRTUAL_COLUMN = 'NO' AND NVL(IDENTITY_COLUMN, 'NO') = 'NO' ORDER BY COLUMN_ID")) {
            int i = 1;
            if (owner != null) {
                ps.setString(i++, owner);
            }
            ps.setString(i, name);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cols.put(rs.getString(1), new String[] {rs.getString(2), rs.getString(3)});
                }
            }
        }
        if (!cols.containsKey(col)) {
            throw new SQLException(table + "에 " + column + " 컬럼 없음 (테이블이 아니거나 권한 없음)");
        }
        Set<String> pk = new LinkedHashSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT cc.COLUMN_NAME FROM ALL_CONSTRAINTS k JOIN ALL_CONS_COLUMNS cc"
                + " ON cc.OWNER = k.OWNER AND cc.CONSTRAINT_NAME = k.CONSTRAINT_NAME WHERE k.OWNER = " + ownerExpr
                + " AND k.TABLE_NAME = ? AND k.CONSTRAINT_TYPE = 'P' ORDER BY cc.POSITION")) {
            int i = 1;
            if (owner != null) {
                ps.setString(i++, owner);
            }
            ps.setString(i, name);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pk.add(rs.getString(1));
                }
            }
        }
        String qt = (owner == null ? "" : owner + ".") + name;
        Map<String, Object> row = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT " + String.join(", ", cols.keySet()) + " FROM " + qt + " WHERE ROWID = CHARTOROWID(?)")) {
            ps.setString(1, rowid);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("복사할 행 없음");
                }
                int i = 1;
                for (String k : cols.keySet()) {
                    row.put(k, rs.getObject(i++));
                }
            }
        }
        row.put(col, value);
        if (!pk.contains(col)) {
            // the key would repeat: move it on with as little change as possible. Number key columns (SORT_SN, SEQ)
            // take the next number among the rows sharing the other key values, so text keys pointing at the parent
            // (SANCTN_ID) stay; only a key without number columns gets a new text value in its last column.
            List<String> nums = pk.stream().filter(k -> isNumber(cols.get(k)[0])).toList();
            if (!nums.isEmpty()) {
                for (String k : nums) {
                    List<String> others = pk.stream().filter(x -> !x.equals(k)).toList();
                    String w = others.isEmpty() ? "" : " WHERE " + String.join(" AND ", others.stream().map(x -> x + " = ?").toList());
                    try (PreparedStatement ps = c.prepareStatement("SELECT NVL(MAX(" + k + "), 0) + 1 FROM " + qt + w)) {
                        int i = 1;
                        for (String x : others) {
                            ps.setObject(i++, row.get(x));
                        }
                        try (ResultSet rs = ps.executeQuery()) {
                            rs.next();
                            row.put(k, rs.getBigDecimal(1));
                        }
                    }
                }
            } else if (!pk.isEmpty()) {
                String k = new ArrayList<>(pk).get(pk.size() - 1);
                String type = cols.get(k)[0];
                int len = Integer.parseInt(cols.get(k)[1]);
                if (type.contains("CHAR")) {
                    String id = "U" + LocalDateTime.now().format(ID);
                    row.put(k, id.length() <= len ? id : id.substring(id.length() - len));
                } else if (type.startsWith("DATE") || type.startsWith("TIMESTAMP")) {
                    row.put(k, java.sql.Timestamp.valueOf(LocalDateTime.now()));
                }
            }
        }
        List<String> names = new ArrayList<>(row.keySet());
        String sql = "INSERT INTO " + qt + " (" + String.join(", ", names) + ") VALUES (" + String.join(", ", names.stream().map(x -> "?").toList()) + ")";
        String newRowid = null;
        try (PreparedStatement ps = pk.isEmpty() ? c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS) : c.prepareStatement(sql)) {
            ps.setQueryTimeout(env.dbQueryTimeoutSec());
            for (int i = 0; i < names.size(); i++) {
                Object v = row.get(names.get(i));
                if (v == null) {
                    ps.setNull(i + 1, java.sql.Types.VARCHAR);
                } else {
                    ps.setObject(i + 1, v);
                }
            }
            ps.executeUpdate();
            if (pk.isEmpty()) {
                try (ResultSet g = ps.getGeneratedKeys()) {
                    if (g != null && g.next()) {
                        newRowid = g.getString(1);
                    }
                } catch (SQLException e) {
                    // no generated ROWID: reported below
                }
            }
        }
        Map<String, Object> key = new LinkedHashMap<>();
        Map<String, Object> out = new LinkedHashMap<>();
        List<String> where = new ArrayList<>();
        for (String k : pk) {
            Object v = row.get(k);
            key.put(k, v == null ? null : String.valueOf(v));
            where.add(k + (v == null ? " IS NULL" : " = '" + String.valueOf(v).replace("'", "''") + "'"));
        }
        out.put("table", qt);
        out.put("key", key);
        if (newRowid != null) {
            out.put("rowid", newRowid);
        }
        if (pk.isEmpty() && newRowid == null) {
            throw new SQLException(qt + "에 기본키가 없어 넣은 행을 다시 찾을 수 없음");
        }
        out.put("delete", "DELETE FROM " + qt + " WHERE " + (pk.isEmpty() ? "ROWID = CHARTOROWID('" + newRowid + "')" : String.join(" AND ", where)));
        return out;
    }

    private static boolean isNumber(String type) {
        return "NUMBER".equals(type) || "FLOAT".equals(type) || type.startsWith("BINARY") || "INTEGER".equals(type);
    }

    @Override
    public void commit() throws SQLException {
        if (con != null) {
            con.commit();
        }
    }

    @Override
    public void rollback() {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException e) {
                // ignore
            }
        }
    }

    @Override
    public void close() {
        if (con != null) {
            rollback();
            try {
                con.close();
            } catch (SQLException e) {
                // ignore
            }
            con = null;
        }
    }
}
