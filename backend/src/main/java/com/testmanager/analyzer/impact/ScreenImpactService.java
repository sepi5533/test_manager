package com.testmanager.analyzer.impact;

import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.impact.ChangeDetector.Change;
import com.testmanager.analyzer.impact.ScreenChangeDetector.CallRow;
import com.testmanager.analyzer.impact.ScreenChangeDetector.ElementRow;
import com.testmanager.analyzer.impact.ScreenChangeDetector.FeSnapshot;
import com.testmanager.analyzer.impact.ScreenChangeDetector.MenuRow;
import com.testmanager.analyzer.impact.ScreenChangeDetector.ScreenRow;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.CallChange;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.FeCall;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.Graph;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.MenuLink;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.Risk;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.Screen;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.SequenceIdGenerator;

/**
 * Screen side of the impact analysis (phase 3): the files each screen uses (TB_FE_SCREEN_FILE), the screen changes
 * between two RUNs, the screen graph for the propagation and the link risks (TB_IMPACT_RISK).
 */
@Service
public class ScreenImpactService {

    /** A file a screen uses. role: ENTRY / COMPONENT / IMPORT / INCLUDE; depth: steps from the screen file. */
    public record ScreenFile(long screenId, String file, String role, int depth) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final AnalysisRunMapper runs;

    public ScreenImpactService(DataSource dataSource, PlatformTransactionManager tm, AnalysisRunMapper runs) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(tm);
        this.runs = runs;
    }

    /** Replaces the RUN's screen files. Returns the number of rows. */
    public int storeScreenFiles(long runId, List<ScreenFile> files) {
        Set<String> seen = new HashSet<>();
        List<MapSqlParameterSource> rows = new ArrayList<>();
        for (ScreenFile f : files) {
            String path = Texts.cut(f.file(), 1000);
            if (path != null && seen.add(f.screenId() + "|" + path)) {
                rows.add(new MapSqlParameterSource("r", runId).addValue("s", f.screenId()).addValue("f", path).addValue("o", f.role())
                        .addValue("d", Math.min(999, Math.max(0, f.depth()))));
            }
        }
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM TB_FE_SCREEN_FILE WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId));
            for (int i = 0; i < rows.size(); i += 1000) {
                jdbc.batchUpdate("INSERT INTO TB_FE_SCREEN_FILE (RUN_ID, SCREEN_ID, FILE_PATH, FILE_ROLE, DEPTH) VALUES (:r, :s, :f, :o, :d)",
                        rows.subList(i, Math.min(rows.size(), i + 1000)).toArray(MapSqlParameterSource[]::new));
            }
        });
        return rows.size();
    }

    // ------------------------------------------------------------------ change detection

    /** Screen changes of the RUN against the base RUN; empty when either has no screens. */
    public List<Change> detect(long baseRunId, long runId, Set<String> changedFiles) {
        if (!hasScreens(baseRunId) || !hasScreens(runId)) {
            return List.of();
        }
        return ScreenChangeDetector.detect(snapshot(baseRunId), snapshot(runId), changedFiles);
    }

    boolean hasScreens(long runId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_FE_SCREEN WHERE RUN_ID = :r AND ROWNUM = 1",
                new MapSqlParameterSource("r", runId), Integer.class);
        return n != null && n > 0;
    }

    FeSnapshot snapshot(long runId) {
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        List<ScreenRow> screens = new ArrayList<>();
        jdbc.query("""
                SELECT SCREEN_ID, TRIM(SCREEN_KEY_HASH), SCREEN_KEY, SCREEN_NAME, FILE_PATH, ROUTE_PATH, TRIM(CONTENT_HASH)
                  FROM TB_FE_SCREEN WHERE RUN_ID = :r""", p, rs -> {
            screens.add(new ScreenRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6),
                    rs.getString(7)));
        });
        return new FeSnapshot(screens, elements(runId), calls(runId), menus(runId), filesOfScreen(runId));
    }

    private List<ElementRow> elements(long runId) {
        List<ElementRow> out = new ArrayList<>();
        jdbc.query("""
                SELECT ELEMENT_ID, SCREEN_ID, ELEMENT_TYPE, TAG_NAME, HTML_ID, NAME_ATTR, TEST_ID, INPUT_TYPE, LABEL_TEXT, DISPLAY_TEXT,
                       REQUIRED_YN, MAX_LENGTH, FILE_PATH, LINE_NO
                  FROM TB_FE_ELEMENT WHERE RUN_ID = :r""", new MapSqlParameterSource("r", runId), rs -> {
            out.add(new ElementRow(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6),
                    rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10), "Y".equals(rs.getString(11)), intOrNull(rs, 12),
                    rs.getString(13), intOrNull(rs, 14)));
        });
        return out;
    }

    private List<CallRow> calls(long runId) {
        List<CallRow> out = new ArrayList<>();
        callRows(runId, (c, elementId) -> out.add(c));
        return out;
    }

    /** The screen calls with their event and linked backend method. */
    private void callRows(long runId, java.util.function.BiConsumer<CallRow, Long> sink) {
        jdbc.query("""
                SELECT c.CALL_ID, c.SCREEN_ID, e.EVENT_TYPE, e.HANDLER_NAME, c.HTTP_METHOD, NVL(c.URL_NORM, c.URL_EXPR), c.MATCH_STATUS,
                       m.METHOD_KEY, m.HTTP_METHOD, m.URL_PATH, c.FILE_PATH, c.LINE_NO, e.ELEMENT_ID
                  FROM TB_FE_API_CALL c
                  LEFT JOIN TB_FE_EVENT e ON e.EVENT_ID = c.EVENT_ID
                  LEFT JOIN TB_SRC_METHOD m ON m.METHOD_ID = c.TARGET_METHOD_ID
                 WHERE c.RUN_ID = :r""", new MapSqlParameterSource("r", runId), rs -> {
            String event = rs.getString(3) == null ? null : rs.getString(3) + ":" + (rs.getString(4) == null ? "" : rs.getString(4));
            String key = rs.getString(8);
            String name = key == null ? null : apiName(rs.getString(9), rs.getString(10), key);
            long el = rs.getLong(13);
            Long elementId = rs.wasNull() ? null : el;
            sink.accept(new CallRow(rs.getLong(1), rs.getLong(2), event, rs.getString(5), Texts.cut(rs.getString(6), 1000), rs.getString(7),
                    key, name, rs.getString(11), intOrNull(rs, 12)), elementId);
        });
    }

    private List<MenuRow> menus(long runId) {
        List<MenuRow> out = new ArrayList<>();
        jdbc.query("SELECT MENU_ID, MENU_NAME, ENTRY_URL_NORM, USE_YN FROM TB_FE_MENU WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId),
                rs -> {
                    out.add(new MenuRow(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                });
        return out;
    }

    private Map<Long, Set<String>> filesOfScreen(long runId) {
        Map<Long, Set<String>> out = new HashMap<>();
        jdbc.query("SELECT SCREEN_ID, FILE_PATH FROM TB_FE_SCREEN_FILE WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId), rs -> {
            out.computeIfAbsent(rs.getLong(1), k -> new HashSet<>()).add(rs.getString(2));
        });
        return out;
    }

    // ------------------------------------------------------------------ propagation

    /**
     * The screen RUN whose screens the impact of the RUN is traced to: the RUN itself when it has screens (FRONTEND, FULL),
     * else the latest completed screen RUN of the project (a BACKEND RUN); null when there is none.
     */
    public Long screenRun(long runId) {
        if (hasScreens(runId)) {
            return runId;
        }
        Number n = jdbc.queryForObject("""
                SELECT MAX(r.RUN_ID) FROM TB_ANALYSIS_RUN r
                 WHERE r.PROJECT_CODE = (SELECT PROJECT_CODE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r)
                   AND r.SOURCE_KIND IN ('FRONTEND', 'FULL') AND r.STATUS = 'COMPLETED'
                   AND EXISTS (SELECT 1 FROM TB_FE_SCREEN s WHERE s.RUN_ID = r.RUN_ID)""", new MapSqlParameterSource("r", runId), Number.class);
        return n == null ? null : n.longValue();
    }

    /** Screen graph of a screen RUN; baseRunId (nullable): the base RUN of its changes, for the screens of removed files. */
    Graph graph(long feRunId, Long baseRunId) {
        MapSqlParameterSource p = new MapSqlParameterSource("r", feRunId);
        Map<Long, Screen> screens = new LinkedHashMap<>();
        jdbc.query("SELECT SCREEN_ID, SCREEN_KEY, SCREEN_NAME, FILE_PATH, ROUTE_PATH FROM TB_FE_SCREEN WHERE RUN_ID = :r", p, rs -> {
            screens.put(rs.getLong(1), new Screen(rs.getLong(1), rs.getString(2),
                    rs.getString(3) == null ? rs.getString(4) : rs.getString(3), rs.getString(4), rs.getString(5)));
        });
        List<ScreenFile> files = new ArrayList<>();
        jdbc.query("SELECT SCREEN_ID, FILE_PATH, FILE_ROLE, DEPTH FROM TB_FE_SCREEN_FILE WHERE RUN_ID = :r", p, rs -> {
            files.add(new ScreenFile(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
        });
        Map<String, List<String>> baseScreensOfFile = new HashMap<>();
        if (baseRunId != null) {
            jdbc.query("""
                    SELECT f.FILE_PATH, s.SCREEN_KEY FROM TB_FE_SCREEN_FILE f
                      JOIN TB_FE_SCREEN s ON s.SCREEN_ID = f.SCREEN_ID WHERE f.RUN_ID = :b""", new MapSqlParameterSource("b", baseRunId), rs -> {
                baseScreensOfFile.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getString(2));
            });
        }
        List<MenuLink> menus = new ArrayList<>();
        jdbc.query("""
                SELECT ms.SCREEN_ID, m.MENU_ID,
                       NVL2(m.MID_MENU_NAME, m.MID_MENU_NAME || ' > ', NVL2(m.MENU_GROUP_NAME, m.MENU_GROUP_NAME || ' > ', '')) || m.MENU_NAME,
                       ms.CONFIDENCE
                  FROM TB_FE_MENU_SCREEN ms JOIN TB_FE_MENU m ON m.RUN_ID = ms.RUN_ID AND m.MENU_ID = ms.MENU_ID
                 WHERE ms.RUN_ID = :r""", p, rs -> {
            menus.add(new MenuLink(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)));
        });
        // the elements whose events make the calls: their stable key and name
        List<ElementRow> els = elements(feRunId);
        Map<Long, String> keys = ScreenChangeDetector.stableKeys(els);
        Map<Long, ElementRow> elById = new HashMap<>();
        els.forEach(e -> elById.put(e.id(), e));
        List<FeCall> calls = new ArrayList<>();
        callRows(feRunId, (c, elementId) -> {
            ElementRow e = elementId == null ? null : elById.get(elementId);
            calls.add(new FeCall(c.id(), c.screenId(), c.httpMethod(), c.url(), c.targetKey(), c.targetName(), c.matchStatus(), c.file(),
                    c.line(), e == null ? null : e.id(), e == null ? null : keys.get(e.id()),
                    e == null ? null : ScreenChangeDetector.elementName(e)));
        });
        return new Graph(feRunId, screens, files, baseScreensOfFile, menus, calls);
    }

    /**
     * Screen call changes of the RUN for the link risks. A call only the analyzer reads differently is not a new one; a lost link counts
     * whatever changed (the backend may have).
     */
    List<CallChange> callChanges(long runId) {
        List<CallChange> out = new ArrayList<>();
        jdbc.query("""
                SELECT CHG_ID, CHANGE_TYPE, OBJ_NAME, FILE_PATH, DETAIL_JSON FROM TB_CHG_ITEM
                 WHERE RUN_ID = :r AND OBJ_TYPE = 'FE_CALL' AND (CHANGE_ORIGIN = 'SOURCE' OR CHANGE_TYPE <> 'ADDED') ORDER BY CHG_ID""", new MapSqlParameterSource("r", runId), rs -> {
            java.sql.Clob c = rs.getClob(5);
            String j = c == null ? null : c.getSubString(1, (int) c.length());
            out.add(new CallChange(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), j == null ? null : JsonUtil.toMap(j)));
        });
        return out;
    }

    /** Replaces the RUN's link risks (inside the caller's transaction). */
    void saveRisks(long runId, Long base, Long feRunId, List<Risk> risks) {
        SequenceIdGenerator ids = new SequenceIdGenerator(runs);
        // the review of a risk found again keeps
        Map<String, Object[]> reviewed = new HashMap<>();
        jdbc.query("""
                SELECT RISK_TYPE, SCREEN_ID, HTTP_METHOD, URL_TEXT, FILE_PATH, LINE_NO, REVIEW_STATUS, REVIEW_NOTE, REVIEWED_BY, REVIEWED_AT,
                       REVIEW_APPROVED_BY, REVIEW_APPROVED_AT
                  FROM TB_IMPACT_RISK WHERE RUN_ID = :r AND (REVIEW_STATUS IS NOT NULL OR REVIEW_NOTE IS NOT NULL)""",
                new MapSqlParameterSource("r", runId), rs -> {
                    long sid = rs.getLong(2);
                    Long screen = rs.wasNull() ? null : sid;
                    int ln = rs.getInt(6);
                    Integer line = rs.wasNull() ? null : ln;
                    reviewed.put(riskKey(rs.getString(1), screen, rs.getString(3), rs.getString(4), rs.getString(5), line),
                            new Object[] {rs.getString(7), rs.getString(8), rs.getString(9), rs.getTimestamp(10), rs.getString(11), rs.getTimestamp(12)});
                });
        jdbc.update("DELETE FROM TB_IMPACT_RISK WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId));
        List<MapSqlParameterSource> batch = new ArrayList<>();
        for (Risk r : risks) {
            Object[] rv = reviewed.getOrDefault(riskKey(r.type(), r.screenId(), Texts.cut(r.httpMethod(), 10), Texts.cut(r.url(), 1000),
                    Texts.cut(r.file(), 1000), r.line()), new Object[6]);
            batch.add(new MapSqlParameterSource("id", ids.getAsLong()).addValue("r", runId).addValue("b", base, Types.NUMERIC)
                    .addValue("rs", rv[0], Types.VARCHAR).addValue("rn", rv[1], Types.VARCHAR).addValue("rb", rv[2], Types.VARCHAR)
                    .addValue("ra", rv[3], Types.TIMESTAMP).addValue("pb", rv[4], Types.VARCHAR).addValue("pa", rv[5], Types.TIMESTAMP)
                    .addValue("t", r.type()).addValue("sev", r.severity()).addValue("fe", feRunId, Types.NUMERIC)
                    .addValue("sid", r.screenId(), Types.NUMERIC).addValue("sn", Texts.cut(r.screenName(), 300), Types.VARCHAR)
                    .addValue("mn", Texts.cut(r.menuName(), 500), Types.VARCHAR).addValue("hm", Texts.cut(r.httpMethod(), 10), Types.VARCHAR)
                    .addValue("u", Texts.cut(r.url(), 1000), Types.VARCHAR).addValue("api", Texts.cut(r.apiName(), 500), Types.VARCHAR)
                    .addValue("f", Texts.cut(r.file(), 1000), Types.VARCHAR).addValue("ln", r.line(), Types.NUMERIC)
                    .addValue("m", Texts.cut(r.message(), 2000), Types.VARCHAR).addValue("cid", r.causeChgId(), Types.NUMERIC));
        }
        for (int i = 0; i < batch.size(); i += 1000) {
            jdbc.batchUpdate("""
                    INSERT INTO TB_IMPACT_RISK (RISK_ID, RUN_ID, BASE_RUN_ID, RISK_TYPE, SEVERITY, FE_RUN_ID, SCREEN_ID, SCREEN_NAME, MENU_NAME,
                                                HTTP_METHOD, URL_TEXT, API_NAME, FILE_PATH, LINE_NO, MESSAGE, CAUSE_CHG_ID,
                                                REVIEW_STATUS, REVIEW_NOTE, REVIEWED_BY, REVIEWED_AT, REVIEW_APPROVED_BY, REVIEW_APPROVED_AT)
                    VALUES (:id, :r, :b, :t, :sev, :fe, :sid, :sn, :mn, :hm, :u, :api, :f, :ln, :m, :cid, :rs, :rn, :rb, :ra, :pb, :pa)""",
                    batch.subList(i, Math.min(batch.size(), i + 1000)).toArray(MapSqlParameterSource[]::new));
        }
    }

    private static String riskKey(String type, Long screen, String http, String url, String file, Integer line) {
        return type + "|" + screen + "|" + http + "|" + url + "|" + file + "|" + line;
    }

    /** "GET /api/x  Foo.bar()" for an entry point, else the method's short name. */
    static String apiName(String httpMethod, String url, String methodKey) {
        String m = ChangeDetector.display(methodKey);
        if (url == null && httpMethod == null) {
            return m;
        }
        return ((httpMethod == null ? "" : httpMethod + " ") + (url == null ? "" : url)).strip() + "  " + m;
    }

    private static Integer intOrNull(java.sql.ResultSet rs, int c) throws java.sql.SQLException {
        int v = rs.getInt(c);
        return rs.wasNull() ? null : v;
    }
}
