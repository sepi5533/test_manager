package com.testmanager.analyzer.frontend.menu;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Menus from the target system's menu table (design 4, MENU_SOURCE=DB) over a read-only JDBC
 * connection. Only a single SELECT/WITH statement is accepted; the connection is set read-only and
 * every change is rolled back (same policy as the integrated design's ReadOnlySqlVerifier).
 */
public class DbMenuSource implements MenuSource {

    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final String query;

    public DbMenuSource(String jdbcUrl, String username, String password, String query) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.query = query;
    }

    @Override
    public String kind() {
        return "DB";
    }

    public static boolean isSingleSelect(String sql) {
        if (sql == null) {
            return false;
        }
        String s = sql.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("--[^\\n]*", " ").trim();
        if (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        String u = s.toUpperCase(Locale.ROOT);
        return (u.startsWith("SELECT") || u.startsWith("WITH")) && !s.contains(";")
                && !u.matches("(?s).*\\b(INSERT|UPDATE|DELETE|MERGE|DROP|ALTER|CREATE|TRUNCATE|GRANT|REVOKE|CALL|EXECUTE)\\b.*");
    }

    @Override
    public List<MenuFact> load(IssueCollector issues) {
        List<MenuFact> out = new ArrayList<>();
        if (jdbcUrl == null || jdbcUrl.isBlank() || !isSingleSelect(query)) {
            issues.error(ErrorCode.API_001, "메뉴 DB 원천 설정 오류: jdbc-url과 단일 SELECT query가 필요", null, null, null);
            return out;
        }
        String sql = query.trim().replaceAll(";\\s*$", "");
        try (Connection c = DriverManager.getConnection(jdbcUrl, username, password)) {
            c.setReadOnly(true);
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setQueryTimeout(60);
                ps.setMaxRows(100_000);
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData md = rs.getMetaData();
                    while (rs.next()) {
                        Map<String, String> row = new LinkedHashMap<>();
                        for (int i = 1; i <= md.getColumnCount(); i++) {
                            String col = MenuColumns.column(md.getColumnLabel(i));
                            if (col != null) {
                                row.putIfAbsent(col, rs.getString(i));
                            }
                        }
                        MenuFact f = MenuColumns.toMenu(row, "DB", "query");
                        if (f != null) {
                            out.add(f);
                        }
                    }
                }
            } finally {
                c.rollback();
            }
        } catch (SQLException e) {
            issues.error(ErrorCode.DB_001, "메뉴 DB 조회 실패: " + e.getMessage(), null, null, null);
        }
        return MenuTree.complete(out);
    }
}
