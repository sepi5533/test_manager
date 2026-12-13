package com.testmanager.analyzer.workbench;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * Browser and cell editor of the analysis result tables of one RUN (work-order screen). Only the tables
 * of {@link #CATALOG} can be read or edited, always filtered by RUN_ID; column names used in filters,
 * sorting and updates must be real columns of the table (read from the dictionary), so no request text
 * reaches the SQL other than as a bind value. A row is addressed by its ROWID, sent with each page.
 */
@Service
public class ResultTableService {

    public record TableInfo(String name, String group, String label) {
    }

    /** Analysis result tables that carry RUN_ID, in screen order. */
    public static final List<TableInfo> CATALOG = List.of(
            new TableInfo("TB_ANALYSIS_RUN", "RUN", "분석 RUN"),
            new TableInfo("TB_ANALYSIS_ISSUE", "RUN", "분석 이슈"),
            new TableInfo("TB_SRC_METHOD", "BACKEND", "소스 메서드"),
            new TableInfo("TB_METHOD_PARAM", "BACKEND", "메서드 파라미터"),
            new TableInfo("TB_METHOD_CALL", "BACKEND", "메서드 호출"),
            new TableInfo("TB_TYPE_FIELD", "BACKEND", "타입 필드"),
            new TableInfo("TB_SQL_STMT", "BACKEND", "SQL 문장"),
            new TableInfo("TB_METHOD_SQL_MAP", "BACKEND", "메서드-SQL 연결"),
            new TableInfo("TB_ANALYSIS_FLOW", "BACKEND", "흐름(진입점)"),
            new TableInfo("RAW_METHOD_MATRIX", "BACKEND", "흐름 단계"),
            new TableInfo("TB_FUNC_UNIT", "RUN", "기능 단위 (SCR·COM·API·JOB)"),
            new TableInfo("TB_FUNC_UNIT_METHOD", "RUN", "기능 단위-메서드"),
            new TableInfo("TB_FE_SCREEN_GROUP", "FRONTEND", "화면 구분 (SCR·COM)"),
            new TableInfo("TB_FE_SCREEN_GROUP_MEMBER", "FRONTEND", "화면 구분-화면"),
            new TableInfo("TB_FE_MENU", "FRONTEND", "메뉴"),
            new TableInfo("TB_FE_SCREEN", "FRONTEND", "화면"),
            new TableInfo("TB_FE_MENU_SCREEN", "FRONTEND", "메뉴-화면 매핑"),
            new TableInfo("TB_FE_MENU_PROGRAM", "FRONTEND", "메뉴-프로그램 매핑"),
            new TableInfo("TB_FE_ELEMENT", "FRONTEND", "화면 요소"),
            new TableInfo("TB_FE_EVENT", "FRONTEND", "이벤트·핸들러"),
            new TableInfo("TB_FE_API_CALL", "FRONTEND", "화면 호출"),
            new TableInfo("TB_FE_PARAM_BINDING", "FRONTEND", "요청 파라미터 바인딩"),
            new TableInfo("TB_FE_SCREEN_REL", "FRONTEND", "화면 간 관계"),
            new TableInfo("TB_FE_VIEW_RESOLVE", "FRONTEND", "컨트롤러 뷰 해석"),
            new TableInfo("TB_FE_ENDPOINT_LINK", "FRONTEND", "화면 연결 판정 (진입점)"),
            new TableInfo("TB_FE_CAPTURE", "FRONTEND", "런타임 수집 세션"),
            new TableInfo("TB_FE_CAPTURE_EVENT", "FRONTEND", "런타임 수집 이벤트"),
            new TableInfo("TB_AI_FLOW_SUMMARY", "AI", "흐름 요약"),
            new TableInfo("TB_AI_FLOW_PHASE", "AI", "흐름 업무 구간"),
            new TableInfo("TB_AI_CALL_LOG", "AI", "sLLM 호출 이력"));

    public static final int MAX_PAGE_SIZE = 500;
    public static final int MAX_EXPORT_ROWS = 100_000;

    private static final Logger log = LoggerFactory.getLogger(ResultTableService.class);

    private final DataSource dataSource;

    public ResultTableService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Tables whose count is also shown per value of one column: column, then value and label pairs. */
    static final Map<String, List<String[]>> BREAKDOWN = Map.of("TB_FE_ENDPOINT_LINK", List.of(
            new String[] {"LINK_STATUS"},
            new String[] {"LINKED", "화면 연결"},
            new String[] {"DEFINED_ONLY", "미호출 함수"},
            new String[] {"UNLINKED", "화면 없음"}));

    /** Counts per value (sub-items of the statistics; col and q select the rows: q "=VALUE" is an exact match). */
    private static List<Map<String, Object>> breakdown(Connection con, String table, long runId) throws SQLException {
        List<String[]> spec = BREAKDOWN.get(table);
        String col = spec.get(0)[0];
        Map<String, Long> counts = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + col + ", COUNT(*) FROM " + table + " WHERE RUN_ID = ? GROUP BY " + col)) {
            ps.setLong(1, runId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString(1), rs.getLong(2));
                }
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (String[] v : spec.subList(1, spec.size())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("value", v[0]);
            m.put("label", v[1]);
            m.put("col", col);
            m.put("q", "=" + v[0]);
            m.put("rows", counts.getOrDefault(v[0], 0L));
            out.add(m);
        }
        return out;
    }

    /**
     * Row counts of every catalog table for the RUN (0 for a table missing in this schema). With a screen group
     * (SCR_nnn / COM_nnn) the counts are of the group's rows; tables the group does not apply to get filtered=false.
     */
    public List<Map<String, Object>> tables(long runId, String screenGroup) {
        String gid = groupId(screenGroup);
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection con = dataSource.getConnection()) {
            boolean screenUnit = gid == null || screenUnit(con, runId, gid);
            for (TableInfo t : CATALOG) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", t.name());
                m.put("group", t.group());
                m.put("label", t.label());
                String gf = gid == null ? null : filter(t.name(), screenUnit);
                m.put("filtered", gid == null || gf != null);
                try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM " + t.name() + " x WHERE RUN_ID = ?" + (gf == null ? "" : gf))) {
                    ps.setLong(1, runId);
                    if (gf != null) {
                        List<String> binds = withGroup(gf, gid, new Query("", List.of())).binds();
                        for (int i = 0; i < binds.size(); i++) {
                            ps.setString(i + 2, binds.get(i));
                        }
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        m.put("rows", rs.getLong(1));
                    }
                    if (BREAKDOWN.containsKey(t.name())) {
                        m.put("breakdown", breakdown(con, t.name(), runId));
                    }
                } catch (SQLException e) {
                    m.put("rows", null);
                    m.put("error", e.getErrorCode() == 942 ? "테이블 없음" : firstLine(e.getMessage()));
                }
                out.add(m);
            }
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.API_001, "분석 결과 조회 실패: " + firstLine(e.getMessage()), e);
        }
        return out;
    }

    /**
     * One page of a table's rows for the RUN.
     *
     * @param col  column to search (null: every text column)
     * @param q    contains (case-insensitive)
     * @param sort column to sort by (null: the primary key, else ROWID)
     */
    public Map<String, Object> rows(long runId, String table, String col, String q, String sort, boolean desc, int page, int size,
                                    String screenGroup) {
        TableInfo t = info(table);
        int sz = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int pg = Math.max(0, page);
        try (Connection con = dataSource.getConnection()) {
            List<Map<String, Object>> columns = columns(con, t.name());
            String gid = groupId(screenGroup);
            String gf = gid == null ? null : filter(t.name(), screenUnit(con, runId, gid));
            Query w = withGroup(gf, gid, where(columns, col, q));
            String order = orderBy(con, t.name(), columns, sort, desc);
            long total;
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM " + t.name() + " x WHERE RUN_ID = ?" + w.sql())) {
                bind(ps, runId, w);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            String sql = "SELECT ROWIDTOCHAR(x.ROWID) AS RID__, x.* FROM " + t.name() + " x WHERE RUN_ID = ?" + w.sql() + order
                    + " OFFSET " + ((long) pg * sz) + " ROWS FETCH NEXT " + sz + " ROWS ONLY";
            List<List<Object>> rows = new ArrayList<>();
            List<String> rids = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                bind(ps, runId, w);
                ps.setQueryTimeout(60);
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData md = rs.getMetaData();
                    int n = md.getColumnCount();
                    while (rs.next()) {
                        rids.add(rs.getString(1));
                        List<Object> r = new ArrayList<>(n - 1);
                        for (int c = 2; c <= n; c++) {
                            r.add(TargetSqlService.value(cell(rs, md, c)));
                        }
                        rows.add(r);
                    }
                }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("table", t.name());
            out.put("label", t.label());
            out.put("group", t.group());
            out.put("columns", columns);
            out.put("rows", rows);
            out.put("rids", rids);
            out.put("screenGroup", gid);
            out.put("groupApplied", gid != null && gf != null);
            out.put("total", total);
            out.put("page", pg);
            out.put("size", sz);
            return out;
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.API_001, "분석 결과 조회 실패: " + firstLine(e.getMessage()), e);
        }
    }

    /** CSV (UTF-8 with BOM, for Excel) of the filtered rows, at most {@link #MAX_EXPORT_ROWS}. */
    public String csv(long runId, String table, String col, String q, String sort, boolean desc, String screenGroup) {
        TableInfo t = info(table);
        try (Connection con = dataSource.getConnection()) {
            List<Map<String, Object>> columns = columns(con, t.name());
            String gid = groupId(screenGroup);
            Query w = withGroup(gid == null ? null : filter(t.name(), screenUnit(con, runId, gid)), gid, where(columns, col, q));
            String sql = "SELECT x.* FROM " + t.name() + " x WHERE RUN_ID = ?" + w.sql() + orderBy(con, t.name(), columns, sort, desc)
                    + " FETCH FIRST " + MAX_EXPORT_ROWS + " ROWS ONLY";
            StringBuilder sb = new StringBuilder("﻿");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                bind(ps, runId, w);
                ps.setQueryTimeout(300);
                ps.setFetchSize(1000);
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData md = rs.getMetaData();
                    int n = md.getColumnCount();
                    List<String> head = new ArrayList<>();
                    for (int c = 1; c <= n; c++) {
                        head.add(csvCell(md.getColumnLabel(c)));
                    }
                    sb.append(String.join(",", head)).append("\r\n");
                    while (rs.next()) {
                        List<String> r = new ArrayList<>(n);
                        for (int c = 1; c <= n; c++) {
                            Object v = TargetSqlService.value(cell(rs, md, c));
                            r.add(csvCell(v == null ? "" : String.valueOf(v)));
                        }
                        sb.append(String.join(",", r)).append("\r\n");
                    }
                }
            }
            return sb.toString();
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.API_001, "CSV 내보내기 실패: " + firstLine(e.getMessage()), e);
        }
    }

    /**
     * Updates cells of one row of the RUN. values: column name → new text (null or empty = NULL).
     * RUN_ID and columns that are not text, number, date or CLOB (JSON, BLOB, RAW …) cannot be changed.
     *
     * @return the row after the update, in column order
     */
    public Map<String, Object> update(long runId, String table, String rid, Map<String, Object> values, String user) {
        TableInfo t = info(table);
        if (rid == null || !rid.matches("[A-Za-z0-9+/]{10,40}")) {
            throw new AnalyzerException(ErrorCode.API_001, "행 식별자(ROWID)가 올바르지 않음");
        }
        if (values == null || values.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "바꿀 값이 없음");
        }
        try (Connection con = dataSource.getConnection()) {
            List<Map<String, Object>> columns = columns(con, t.name());
            List<String> sets = new ArrayList<>();
            List<String[]> binds = new ArrayList<>();
            for (Map.Entry<String, Object> e : values.entrySet()) {
                String c = e.getKey() == null ? "" : e.getKey().toUpperCase(Locale.ROOT);
                Map<String, Object> m = columns.stream().filter(x -> c.equals(x.get("name"))).findFirst()
                        .orElseThrow(() -> new AnalyzerException(ErrorCode.API_001, "없는 열: " + e.getKey()));
                if (!Boolean.TRUE.equals(m.get("editable"))) {
                    throw new AnalyzerException(ErrorCode.API_001, "수정할 수 없는 열: " + c);
                }
                sets.add(c + " = ?");
                binds.add(new String[] {c, String.valueOf(m.get("type")), e.getValue() == null ? null : String.valueOf(e.getValue())});
            }
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement("UPDATE " + t.name() + " SET " + String.join(", ", sets)
                    + " WHERE ROWID = CHARTOROWID(?) AND RUN_ID = ?")) {
                int i = 1;
                for (String[] b : binds) {
                    bindValue(ps, i++, b[0], b[1], b[2]);
                }
                ps.setString(i++, rid);
                ps.setLong(i, runId);
                if (ps.executeUpdate() != 1) {
                    throw new AnalyzerException(ErrorCode.API_001, "수정할 행을 찾지 못함 - 다시 조회하세요");
                }
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(auto);
            }
            log.info("result table edit: user={} run={} table={} rowid={} columns={}", user, runId, t.name(), rid, values.keySet());
            List<Object> row = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement("SELECT * FROM " + t.name() + " WHERE ROWID = CHARTOROWID(?)")) {
                ps.setString(1, rid);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        ResultSetMetaData md = rs.getMetaData();
                        for (int c = 1; c <= md.getColumnCount(); c++) {
                            row.add(TargetSqlService.value(cell(rs, md, c)));
                        }
                    }
                }
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("rid", rid);
            out.put("row", row);
            return out;
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.API_001, "수정 실패: " + firstLine(e.getMessage()), e);
        }
    }

    /**
     * URLs that may open the screen in the target system (paths only; the screen adds the base URL), best first:
     * menus mapped to the screen, controller methods that return its view, a JSP outside WEB-INF as is,
     * the SPA route, then menus whose entry URL lies in the screen's folder (a naming-convention guess).
     */
    public Map<String, Object> screenUrls(long runId, long screenId) {
        try (Connection con = dataSource.getConnection()) {
            Map<String, Object> screen = loadScreen(con, runId, screenId);
            if (screen == null) {
                throw new AnalyzerException(ErrorCode.API_001, "RUN #" + runId + "에 화면 " + screenId + " 없음");
            }
            Map<String, Map<String, Object>> urls = collectUrls(con, runId, screen);
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("screen", screen);
            out.put("urls", new ArrayList<>(urls.values()));
            out.put("parents", parents(con, runId, screenId, urls.keySet()));
            return out;
        } catch (SQLException e) {
            throw new AnalyzerException(ErrorCode.API_001, "화면 URL 조회 실패: " + firstLine(e.getMessage()), e);
        }
    }

    private static Map<String, Object> loadScreen(Connection con, long runId, long screenId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT SCREEN_KEY, SCREEN_NAME, SCREEN_TYPE, FOLDER_PATH, FILE_PATH, ROUTE_PATH, VIEW_NAME "
                + "FROM TB_FE_SCREEN WHERE RUN_ID = ? AND SCREEN_ID = ?")) {
            ps.setLong(1, runId);
            ps.setLong(2, screenId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Map<String, Object> screen = new LinkedHashMap<>();
                screen.put("screenId", screenId);
                screen.put("screenKey", rs.getString(1));
                screen.put("screenName", rs.getString(2));
                screen.put("screenType", rs.getString(3));
                screen.put("folderPath", rs.getString(4));
                screen.put("filePath", rs.getString(5));
                screen.put("routePath", rs.getString(6));
                screen.put("viewName", rs.getString(7));
                return screen;
            }
        }
    }

    /**
     * Screens that include this one (a component JSP such as a file-upload box): by the resolved include target,
     * or by an include/import URL that is one of this screen's URLs (&lt;c:import url="/file/fileUpload.do"&gt;),
     * each with the first page URL that opens it.
     */
    private static List<Map<String, Object>> parents(Connection con, long runId, long screenId, java.util.Set<String> ownUrls)
            throws SQLException {
        Map<Long, String> rel = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT FROM_SCREEN_ID, REL_TYPE, TO_SCREEN_ID, TO_URL FROM TB_FE_SCREEN_REL "
                + "WHERE RUN_ID = ? AND FROM_SCREEN_ID IS NOT NULL AND FROM_SCREEN_ID <> ? AND (TO_SCREEN_ID = ? OR TO_URL IS NOT NULL) "
                + "AND REL_TYPE IN ('INCLUDE', 'IMPORT', 'IFRAME', 'TILES') ORDER BY FROM_SCREEN_ID")) {
            ps.setLong(1, runId);
            ps.setLong(2, screenId);
            ps.setLong(3, screenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long to = rs.getLong(3);
                    boolean byId = !rs.wasNull() && to == screenId;
                    String u = rs.getString(4);
                    boolean byUrl = u != null && ownUrls.contains(pathOnly(u));
                    if (byId || byUrl) {
                        rel.putIfAbsent(rs.getLong(1), rs.getString(2));
                    }
                }
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Long, String> e : rel.entrySet()) {
            if (out.size() >= 30) {
                break;
            }
            Map<String, Object> p = loadScreen(con, runId, e.getKey());
            if (p == null) {
                continue;
            }
            Map<String, Object> first = collectUrls(con, runId, p).values().stream()
                    .filter(m -> !String.valueOf(m.get("note")).contains("직접 열기에는 맞지 않음")).findFirst().orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("screenId", e.getKey());
            m.put("filePath", p.get("filePath"));
            m.put("relType", e.getValue());
            m.put("url", first == null ? null : first.get("url"));
            m.put("note", first == null ? null : first.get("note"));
            out.add(m);
        }
        out.sort(java.util.Comparator.comparing(m -> m.get("url") == null));
        return out;
    }

    static String pathOnly(String url) {
        String p = url.strip();
        int q = p.indexOf('?');
        p = q >= 0 ? p.substring(0, q) : p;
        return p.startsWith("/") || p.matches("(?i)https?://.*") ? p : "/" + p;
    }

    /** Candidate URLs of one screen, best first (see {@link #screenUrls}). */
    private static Map<String, Map<String, Object>> collectUrls(Connection con, long runId, Map<String, Object> screen) throws SQLException {
        long screenId = (Long) screen.get("screenId");
        Map<String, Map<String, Object>> urls = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT m.ENTRY_URL, m.MENU_NAME, m.MENU_ID FROM TB_FE_MENU_SCREEN s "
                + "JOIN TB_FE_MENU m ON m.RUN_ID = s.RUN_ID AND m.MENU_ID = s.MENU_ID "
                + "WHERE s.RUN_ID = ? AND s.SCREEN_ID = ? AND m.ENTRY_URL IS NOT NULL ORDER BY s.DEPTH, s.DISPLAY_ORDER")) {
            ps.setLong(1, runId);
            ps.setLong(2, screenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    addUrl(urls, rs.getString(1), "MENU", "메뉴 " + rs.getString(2) + " (" + rs.getString(3) + ")");
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT m.URL_PATH, m.CLASS_FQN, m.METHOD_NAME FROM TB_FE_VIEW_RESOLVE v "
                + "JOIN TB_SRC_METHOD m ON m.METHOD_ID = v.METHOD_ID "
                + "WHERE v.RUN_ID = ? AND v.TARGET_SCREEN_ID = ? AND m.URL_PATH IS NOT NULL")) {
            ps.setLong(1, runId);
            ps.setLong(2, screenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cls = rs.getString(2);
                    addUrl(urls, rs.getString(1), "CONTROLLER", "컨트롤러 " + cls.substring(cls.lastIndexOf('.') + 1) + "." + rs.getString(3));
                }
            }
        }
        controllerUrlsByViewName(con, runId, (String) screen.get("viewName"), urls);
        String file = (String) screen.get("filePath");
        if (file != null && !file.toUpperCase(Locale.ROOT).startsWith("WEB-INF/") && !file.toUpperCase(Locale.ROOT).contains("/WEB-INF/")) {
            addUrl(urls, file, "DIRECT", "파일 직접 접근");
        }
        addUrl(urls, (String) screen.get("routePath"), "ROUTE", "화면 라우트");
        String folder = (String) screen.get("folderPath");
        if (folder != null && !folder.isBlank()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT ENTRY_URL, MENU_NAME, MENU_ID FROM TB_FE_MENU "
                    + "WHERE RUN_ID = ? AND ENTRY_URL IS NOT NULL ORDER BY MENU_ID")) {
                ps.setLong(1, runId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        if (sameFolder(rs.getString(1), folder)) {
                            addUrl(urls, rs.getString(1), "FOLDER_GUESS", "추정: 같은 폴더의 메뉴 " + rs.getString(2) + " (" + rs.getString(3) + ")");
                        }
                    }
                }
            }
        }
        return urls;
    }

    /**
     * Controller methods of the project's completed BACKEND/FULL RUNs (the linked RUN first) whose resolved view
     * is the screen's view name, also behind a Tiles-style prefix ("tilessub/cobz/faq/FaqMngView" for
     * "cobz/faq/FaqMngView"). Page URLs come before save/insert/delete/ajax requests that only fall back to the view.
     */
    private static void controllerUrlsByViewName(Connection con, long runId, String viewName, Map<String, Map<String, Object>> urls)
            throws SQLException {
        if (viewName == null || viewName.isBlank()) {
            return;
        }
        String v = viewName.strip().replaceAll("^/+", "");
        String like = "%/" + escapeLike(v);
        // partly resolved views keep "{*}" for what the analyzer could not evaluate (this.pathBase + "/FileUpload")
        String tail = "%" + escapeLike(v.substring(v.lastIndexOf('/') + 1));
        String sql = "SELECT m.URL_PATH, m.CLASS_FQN, m.METHOD_NAME, v.RUN_ID, v.VIEW_NAME FROM TB_FE_VIEW_RESOLVE v "
                + "JOIN TB_SRC_METHOD m ON m.METHOD_ID = v.METHOD_ID "
                + "JOIN TB_ANALYSIS_RUN b ON b.RUN_ID = v.RUN_ID "
                + "JOIN TB_ANALYSIS_RUN r ON r.RUN_ID = ? "
                + "WHERE b.PROJECT_CODE = r.PROJECT_CODE AND b.STATUS = 'COMPLETED' AND b.SOURCE_KIND IN ('BACKEND', 'FULL') "
                + "AND m.URL_PATH IS NOT NULL AND (v.VIEW_NAME = ? OR v.VIEW_NAME LIKE ? ESCAPE '\\' "
                + "OR (INSTR(v.VIEW_NAME, '{*}') > 0 AND v.VIEW_NAME LIKE ? ESCAPE '\\')) "
                + "ORDER BY CASE WHEN v.RUN_ID = r.LINKED_RUN_ID THEN 0 WHEN v.RUN_ID = r.RUN_ID THEN 1 ELSE 2 END, v.RUN_ID DESC";
        List<String[]> page = new ArrayList<>();
        List<String[]> partial = new ArrayList<>();
        List<String[]> request = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, runId);
            ps.setString(2, v);
            ps.setString(3, like);
            ps.setString(4, tail);
            ps.setMaxRows(200);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String view = rs.getString(5);
                    boolean wild = view.contains("{*}");
                    if (wild && !wildcardViewMatches(view, v)) {
                        continue;
                    }
                    String cls = rs.getString(2);
                    String note = "컨트롤러 " + cls.substring(cls.lastIndexOf('.') + 1) + "." + rs.getString(3) + " (RUN #" + rs.getLong(4) + ")"
                            + (wild ? " · 뷰 이름 일부만 해석돼 추정" : "");
                    for (String u : rs.getString(1).split(",")) {
                        (isRequestOnly(u) ? request : wild ? partial : page).add(new String[] {u, note});
                    }
                }
            }
        }
        // shortest last segment first within the best RUN: list.do before listAll.do / search.do
        java.util.Comparator<String[]> shortFirst = java.util.Comparator.comparingInt(p -> p[0].strip().length() - p[0].strip().lastIndexOf('/'));
        page.sort(shortFirst);
        partial.sort(shortFirst);
        page.forEach(p -> addUrl(urls, p[0], "CONTROLLER", p[1]));
        partial.forEach(p -> addUrl(urls, p[0], "CONTROLLER", p[1]));
        request.forEach(p -> addUrl(urls, p[0], "CONTROLLER", p[1] + " · 저장·처리 요청이라 직접 열기에는 맞지 않음"));
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /**
     * "{*}/FileUpload" matches "cocm/file/FileUpload"; a literal prefix before the first {*} (a Tiles definition
     * such as "tilespopup") may be absent from the JSP view name.
     */
    static boolean wildcardViewMatches(String pattern, String viewName) {
        String v = viewName.replaceAll("^/+", "");
        if (toRegex(pattern).matcher(v).matches()) {
            return true;
        }
        int star = pattern.indexOf("{*}");
        return star > 0 && !pattern.substring(0, star).contains("/") && toRegex(pattern.substring(star)).matcher(v).matches();
    }

    private static java.util.regex.Pattern toRegex(String pattern) {
        StringBuilder re = new StringBuilder("(?:.*/)?");
        String[] parts = pattern.split("\\{\\*\\}", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                re.append(".*");
            }
            re.append(java.util.regex.Pattern.quote(parts[i].replaceAll("^/+", i == 0 ? "" : "/")));
        }
        return java.util.regex.Pattern.compile(re.toString());
    }

    /** URLs that perform an action (and show the view only on error) rather than open a page. */
    static boolean isRequestOnly(String url) {
        String p = url.strip();
        String last = p.substring(p.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return last.matches("(ajax|save|insert|update|delete|remove|excel|down|upload|duplchk).*");
    }

    private static void addUrl(Map<String, Map<String, Object>> urls, String url, String source, String note) {
        if (url == null || url.isBlank()) {
            return;
        }
        String u = url.strip();
        if (!u.startsWith("/") && !u.matches("(?i)https?://.*")) {
            u = "/" + u;
        }
        if (!urls.containsKey(u)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("url", u);
            m.put("source", source);
            m.put("note", note);
            urls.put(u, m);
        }
    }

    /** "/cosy/auth/list.do?x=1" lies in folder "cosy/auth/" (the URL's directory equals the JSP folder). */
    static boolean sameFolder(String url, String folder) {
        String p = url.strip();
        int q = p.indexOf('?');
        if (q >= 0) {
            p = p.substring(0, q);
        }
        int slash = p.lastIndexOf('/');
        if (slash < 0) {
            return false;
        }
        String dir = p.substring(0, slash).replaceAll("^/+", "").toLowerCase(Locale.ROOT);
        String f = folder.strip().replace('\\', '/').replaceAll("^/+|/+$", "").toLowerCase(Locale.ROOT);
        return !dir.isEmpty() && dir.equals(f);
    }

    // ------------------------------------------------------------ helpers

    /** RUN_ID stays fixed; text, number, date and CLOB columns can be edited. */
    static boolean editable(String name, String type) {
        if ("RUN_ID".equals(name) || type == null) {
            return false;
        }
        return type.startsWith("VARCHAR") || type.startsWith("NVARCHAR") || type.startsWith("CHAR") || type.startsWith("NCHAR")
                || type.equals("CLOB") || type.equals("NCLOB") || type.equals("NUMBER") || type.equals("FLOAT")
                || type.equals("DATE") || type.startsWith("TIMESTAMP");
    }

    /** Binds the text as the column's type; empty text is NULL. */
    static void bindValue(PreparedStatement ps, int i, String col, String type, String text) throws SQLException {
        boolean num = type.equals("NUMBER") || type.equals("FLOAT");
        boolean date = type.equals("DATE") || type.startsWith("TIMESTAMP");
        if (text == null || text.isEmpty()) {
            ps.setNull(i, num ? Types.NUMERIC : date ? Types.TIMESTAMP : Types.VARCHAR);
        } else if (num) {
            ps.setBigDecimal(i, parseNumber(text, col));
        } else if (date) {
            ps.setTimestamp(i, Timestamp.valueOf(parseDateTime(text, col)));
        } else {
            ps.setString(i, text);
        }
    }

    static BigDecimal parseNumber(String s, String col) {
        try {
            return new BigDecimal(s.strip());
        } catch (NumberFormatException e) {
            throw new AnalyzerException(ErrorCode.API_001, col + ": 숫자가 아님 - " + s);
        }
    }

    /** yyyy-MM-dd, yyyy-MM-dd HH:mm[:ss[.fff]] or the ISO form with T. */
    static LocalDateTime parseDateTime(String s, String col) {
        String v = s.strip();
        try {
            return v.length() == 10 ? LocalDate.parse(v).atStartOfDay() : LocalDateTime.parse(v.replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            throw new AnalyzerException(ErrorCode.API_001, col + ": 날짜 형식은 yyyy-MM-dd 또는 yyyy-MM-dd HH:mm:ss - " + s);
        }
    }

    /** Cell value; native JSON columns are read as text (getObject needs a driver default type). */
    private static Object cell(ResultSet rs, ResultSetMetaData md, int c) throws SQLException {
        return "JSON".equalsIgnoreCase(md.getColumnTypeName(c)) ? rs.getString(c) : rs.getObject(c);
    }

    static TableInfo info(String table) {
        String n = table == null ? "" : table.toUpperCase(Locale.ROOT);
        return CATALOG.stream().filter(t -> t.name().equals(n)).findFirst()
                .orElseThrow(() -> new AnalyzerException(ErrorCode.API_001, "조회할 수 없는 테이블: " + table));
    }

    /** Column name, type and comment from the dictionary (current schema), in column order. */
    private static List<Map<String, Object>> columns(Connection con, String table) throws SQLException {
        List<Map<String, Object>> out = new ArrayList<>();
        String sql = "SELECT c.COLUMN_NAME, c.DATA_TYPE, m.COMMENTS FROM USER_TAB_COLUMNS c "
                + "LEFT JOIN USER_COL_COMMENTS m ON m.TABLE_NAME = c.TABLE_NAME AND m.COLUMN_NAME = c.COLUMN_NAME "
                + "WHERE c.TABLE_NAME = ? ORDER BY c.COLUMN_ID";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", rs.getString(1));
                    m.put("type", rs.getString(2));
                    m.put("comment", rs.getString(3));
                    m.put("editable", editable(rs.getString(1), rs.getString(2)));
                    out.add(m);
                }
            }
        }
        if (out.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "테이블 없음: " + table);
        }
        return out;
    }

    record Query(String sql, List<String> binds) {
    }

    /** Function unit / screen group ID (SCR_001, COM_001, API_001, JOB_001, or a configured prefix), or null for none. */
    static String groupId(String screenGroup) {
        if (screenGroup == null || screenGroup.isBlank()) {
            return null;
        }
        String g = screenGroup.strip().toUpperCase(Locale.ROOT);
        if (!g.matches("[A-Z0-9]{1,10}_\\d{1,6}")) {
            throw new AnalyzerException(ErrorCode.API_001, "기능 단위 ID 형식이 아님 (SCR_001, COM_001, API_001, JOB_001): " + screenGroup);
        }
        return g;
    }

    /** A screen unit (MENU / COMMON, or a screen group of a RUN without function units) filters the screen tables. */
    private static boolean screenUnit(Connection con, long runId, String gid) {
        try (PreparedStatement ps = con.prepareStatement("SELECT UNIT_KIND FROM TB_FUNC_UNIT WHERE RUN_ID = ? AND UNIT_ID = ?")) {
            ps.setLong(1, runId);
            ps.setString(2, gid);
            try (ResultSet rs = ps.executeQuery()) {
                return !rs.next() || "MENU".equals(rs.getString(1)) || "COMMON".equals(rs.getString(1));
            }
        } catch (SQLException e) {
            return true; // schema without function units
        }
    }

    /** Clause for one table: screen units keep the screen-group filter and use their methods for backend tables. */
    static String filter(String table, boolean screenUnit) {
        if (screenUnit) {
            String g = groupFilter(table);
            return g != null ? g : unitFilter(table);
        }
        return unitFilter(table);
    }

    private static String unitMethods(String col, boolean entryOnly) {
        return " AND " + col + " IN (SELECT u.METHOD_ID FROM TB_FUNC_UNIT_METHOD u WHERE u.RUN_ID = x.RUN_ID AND u.UNIT_ID = ?"
                + (entryOnly ? " AND u.ROLE = 'ENTRY'" : "") + ")";
    }

    /**
     * Clause (one bind: the unit ID) keeping the backend rows of a function unit: its methods (entry and called), their
     * calls, parameters and SQL, and the flows of its entry methods; null where the unit does not apply.
     */
    static String unitFilter(String table) {
        String flows = " AND x.FLOW_ID IN (SELECT f.FLOW_ID FROM TB_ANALYSIS_FLOW f WHERE f.RUN_ID = x.RUN_ID"
                + " AND f.ENTRY_METHOD_ID IN (SELECT u.METHOD_ID FROM TB_FUNC_UNIT_METHOD u WHERE u.RUN_ID = x.RUN_ID AND u.UNIT_ID = ? AND u.ROLE = 'ENTRY'))";
        return switch (table) {
            case "TB_FUNC_UNIT", "TB_FUNC_UNIT_METHOD" -> " AND x.UNIT_ID = ?";
            case "TB_SRC_METHOD", "TB_METHOD_PARAM", "TB_METHOD_SQL_MAP" -> unitMethods("x.METHOD_ID", false);
            case "TB_METHOD_CALL" -> unitMethods("x.CALLER_METHOD_ID", false);
            case "TB_SQL_STMT" -> " AND x.SQL_STMT_ID IN (SELECT s.SQL_STMT_ID FROM TB_METHOD_SQL_MAP s WHERE s.RUN_ID = x.RUN_ID"
                    + " AND s.METHOD_ID IN (SELECT u.METHOD_ID FROM TB_FUNC_UNIT_METHOD u WHERE u.RUN_ID = x.RUN_ID AND u.UNIT_ID = ?))";
            case "TB_ANALYSIS_FLOW" -> unitMethods("x.ENTRY_METHOD_ID", true);
            case "RAW_METHOD_MATRIX", "TB_AI_FLOW_SUMMARY", "TB_AI_FLOW_PHASE" -> flows;
            default -> null;
        };
    }

    private static String members(String col) {
        return " AND " + col + " IN (SELECT g.SCREEN_ID FROM TB_FE_SCREEN_GROUP_MEMBER g WHERE g.RUN_ID = x.RUN_ID AND g.GROUP_ID = ?)";
    }

    /**
     * Clause (one bind: the group ID, the table aliased x) keeping the rows of one screen group: its JSPs (own and
     * shared), what is attached to them, or its menu; null for tables the grouping does not apply to (backend, AI).
     */
    static String groupFilter(String table) {
        return switch (table) {
            case "TB_FE_SCREEN_GROUP", "TB_FE_SCREEN_GROUP_MEMBER" -> " AND x.GROUP_ID = ?";
            case "TB_FE_MENU", "TB_FE_MENU_PROGRAM", "TB_FE_CAPTURE" ->
                    " AND x.MENU_ID = (SELECT g.MENU_ID FROM TB_FE_SCREEN_GROUP g WHERE g.RUN_ID = x.RUN_ID AND g.GROUP_ID = ?)";
            case "TB_FE_SCREEN", "TB_FE_ELEMENT", "TB_FE_EVENT", "TB_FE_API_CALL" -> members("x.SCREEN_ID");
            // a menu screen keeps its own menu's rows; a common screen every menu that reaches it
            case "TB_FE_MENU_SCREEN" -> members("x.SCREEN_ID")
                    + " AND (x.MENU_ID = (SELECT g.MENU_ID FROM TB_FE_SCREEN_GROUP g WHERE g.RUN_ID = x.RUN_ID AND g.GROUP_ID = ?)"
                    + " OR NOT EXISTS (SELECT 1 FROM TB_FE_SCREEN_GROUP g WHERE g.RUN_ID = x.RUN_ID AND g.GROUP_ID = ? AND g.MENU_ID IS NOT NULL))";
            case "TB_FE_SCREEN_REL" -> members("x.FROM_SCREEN_ID");
            case "TB_FE_VIEW_RESOLVE" -> members("x.TARGET_SCREEN_ID");
            case "TB_FE_CAPTURE_EVENT" -> members("x.MATCHED_SCREEN_ID");
            case "TB_FE_PARAM_BINDING" -> " AND x.CALL_ID IN (SELECT c.CALL_ID FROM TB_FE_API_CALL c WHERE c.RUN_ID = x.RUN_ID"
                    + " AND c.SCREEN_ID IN (SELECT g.SCREEN_ID FROM TB_FE_SCREEN_GROUP_MEMBER g WHERE g.RUN_ID = x.RUN_ID AND g.GROUP_ID = ?))";
            default -> null;
        };
    }

    static Query withGroup(String groupFilter, String gid, Query search) {
        if (groupFilter == null) {
            return search;
        }
        List<String> binds = new ArrayList<>();
        for (int i = 0; i < groupFilter.length() - groupFilter.replace("?", "").length(); i++) {
            binds.add(gid);
        }
        binds.addAll(search.binds());
        return new Query(groupFilter + search.sql(), binds);
    }

    /** AND clause for the search: column names come from the dictionary only, the text is a bind value. */
    static Query where(List<Map<String, Object>> columns, String col, String q) {
        if (q == null || q.isBlank()) {
            return new Query("", List.of());
        }
        // "=VALUE": the whole value (e.g. LINK_STATUS =LINKED, not UNLINKED); else contains
        boolean exact = q.strip().startsWith("=") && q.strip().length() > 1;
        String like = exact ? q.strip().substring(1).strip().toUpperCase(Locale.ROOT) : "%" + q.strip().toUpperCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        List<String> targets = new ArrayList<>();
        if (col != null && !col.isBlank()) {
            String c = col.toUpperCase(Locale.ROOT);
            Map<String, Object> m = columns.stream().filter(x -> c.equals(x.get("name"))).findFirst()
                    .orElseThrow(() -> new AnalyzerException(ErrorCode.API_001, "없는 열: " + col));
            targets.add(expr(m));
        } else {
            for (Map<String, Object> m : columns) {
                String type = String.valueOf(m.get("type"));
                if (type.startsWith("VARCHAR") || type.startsWith("NVARCHAR") || type.startsWith("CHAR")) {
                    targets.add(expr(m));
                }
            }
        }
        if (targets.isEmpty()) {
            return new Query(" AND 1 = 0", List.of());
        }
        List<String> parts = new ArrayList<>();
        List<String> binds = new ArrayList<>();
        for (String e : targets) {
            parts.add(exact ? "UPPER(" + e + ") = ?" : "UPPER(" + e + ") LIKE ? ESCAPE '\\'");
            binds.add(like);
        }
        return new Query(" AND (" + String.join(" OR ", parts) + ")", binds);
    }

    private static String expr(Map<String, Object> m) {
        String name = String.valueOf(m.get("name"));
        String type = String.valueOf(m.get("type"));
        if (type.equals("CLOB") || type.equals("NCLOB")) {
            return "DBMS_LOB.SUBSTR(" + name + ", 4000, 1)";
        }
        if (type.equals("JSON")) {
            return "JSON_SERIALIZE(" + name + " RETURNING VARCHAR2(4000) TRUNCATE)";
        }
        if (type.startsWith("VARCHAR") || type.startsWith("NVARCHAR") || type.startsWith("CHAR")) {
            return name;
        }
        return "TO_CHAR(" + name + ")";
    }

    private static String orderBy(Connection con, String table, List<Map<String, Object>> columns, String sort, boolean desc)
            throws SQLException {
        String dir = desc ? " DESC" : "";
        if (sort != null && !sort.isBlank()) {
            String c = sort.toUpperCase(Locale.ROOT);
            Map<String, Object> m = columns.stream().filter(x -> c.equals(x.get("name"))).findFirst()
                    .orElseThrow(() -> new AnalyzerException(ErrorCode.API_001, "없는 열: " + sort));
            String type = String.valueOf(m.get("type"));
            if (type.contains("LOB") || type.equals("JSON")) {
                throw new AnalyzerException(ErrorCode.API_001, "LOB·JSON 열로는 정렬할 수 없음: " + sort);
            }
            return " ORDER BY " + m.get("name") + dir + " NULLS LAST";
        }
        List<String> pk = new ArrayList<>();
        String sql = "SELECT cc.COLUMN_NAME FROM USER_CONSTRAINTS c JOIN USER_CONS_COLUMNS cc ON cc.CONSTRAINT_NAME = c.CONSTRAINT_NAME "
                + "WHERE c.TABLE_NAME = ? AND c.CONSTRAINT_TYPE = 'P' ORDER BY cc.POSITION";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pk.add(rs.getString(1) + dir);
                }
            }
        }
        return pk.isEmpty() ? " ORDER BY ROWID" : " ORDER BY " + String.join(", ", pk);
    }

    private static void bind(PreparedStatement ps, long runId, Query w) throws SQLException {
        ps.setLong(1, runId);
        for (int i = 0; i < w.binds().size(); i++) {
            ps.setString(i + 2, w.binds().get(i));
        }
    }

    private static String csvCell(String s) {
        String v = s.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ');
        return v.contains(",") || v.contains("\"") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int i = s.indexOf('\n');
        return i < 0 ? s : s.substring(0, i);
    }
}
