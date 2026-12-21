package com.testmanager.analyzer.frontend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.frontend.link.EndpointUsage;
import com.testmanager.analyzer.frontend.link.ScreenLinkAnalyzer;
import com.testmanager.analyzer.frontend.link.ServerCallScanner;

/**
 * Screen link of the endpoints of a backend RUN, judged by a frontend RUN (TB_FE_ENDPOINT_LINK). Written at the end
 * of FE_LINKED and on request for a finished frontend RUN; the backend RUN itself is not changed.
 */
@Service
public class ScreenLinkService {

    private final NamedParameterJdbcTemplate jdbc;

    public ScreenLinkService(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    /** Judges again from the sources of a finished FRONTEND / FULL RUN (SOURCE_PATH must still be readable). */
    @Transactional
    public Map<String, Object> rebuild(long feRunId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT SOURCE_KIND, SOURCE_PATH, LINKED_RUN_ID FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", new MapSqlParameterSource("r", feRunId));
        if (rows.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "RUN " + feRunId + " 없음");
        }
        Map<String, Object> run = rows.get(0);
        String kind = (String) run.get("SOURCE_KIND");
        Long be = "FULL".equals(kind) ? Long.valueOf(feRunId) : run.get("LINKED_RUN_ID") == null ? null : ((Number) run.get("LINKED_RUN_ID")).longValue();
        if (!"FULL".equals(kind) && !"FRONTEND".equals(kind)) {
            throw new AnalyzerException(ErrorCode.API_001, "화면 분석 RUN(FRONTEND 또는 FULL)이 아님: " + kind);
        }
        if (be == null) {
            throw new AnalyzerException(ErrorCode.API_001, "RUN " + feRunId + "에 연결된 백엔드 RUN이 없음");
        }
        String path = (String) run.get("SOURCE_PATH");
        if (path == null || !Files.isDirectory(Path.of(path))) {
            throw new AnalyzerException(ErrorCode.API_001, "화면 소스 경로를 읽을 수 없음: " + path);
        }
        return build(feRunId, be, Path.of(path));
    }

    /** Judges every endpoint (method with a URL) of beRunId against the screens under root and stores the result. */
    @Transactional
    public Map<String, Object> build(long feRunId, long beRunId, Path root) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", beRunId).addValue("fe", feRunId);
        List<ScreenLinkAnalyzer.Endpoint> endpoints = new ArrayList<>();
        jdbc.query("SELECT METHOD_ID, URL_PATH FROM TB_SRC_METHOD WHERE RUN_ID = :be AND URL_PATH IS NOT NULL", p,
                rs -> {
                    endpoints.add(new ScreenLinkAnalyzer.Endpoint(rs.getLong(1), rs.getString(2)));
                });
        Map<String, String> menus = new LinkedHashMap<>();
        jdbc.query("""
                SELECT ENTRY_URL_NORM, MENU_GROUP_NAME, MID_MENU_NAME, MENU_NAME FROM TB_FE_MENU
                 WHERE RUN_ID = :fe AND ENTRY_URL_NORM IS NOT NULL AND NVL(USE_YN, 'Y') = 'Y'
                 ORDER BY SORT_ORDER, MENU_ID""", p, rs -> {
            StringBuilder path = new StringBuilder();
            for (int i = 2; i <= 4; i++) {
                String s = rs.getString(i);
                if (s != null && !s.isBlank()) {
                    path.append(path.isEmpty() ? "" : " > ").append(s.strip());
                }
            }
            menus.putIfAbsent(rs.getString(1), path.toString());
        });
        List<ScreenLinkAnalyzer.Link> links;
        try {
            links = ScreenLinkAnalyzer.analyze(root, endpoints, menus);
        } catch (IOException e) {
            throw new AnalyzerException(ErrorCode.API_001, "화면 소스 읽기 실패: " + e.getMessage());
        }
        links = ScreenLinkAnalyzer.withScreenCalls(links, screenCalls(p));
        links = ScreenLinkAnalyzer.withServerCalls(links, endpoints, serverRefs(p, root));
        Map<Long, String> words;
        try {
            words = ScreenLinkAnalyzer.unusedHints(root, links);
        } catch (IOException e) {
            words = Map.of(); // the guess is extra: the link itself is already judged
        }
        Map<Long, EndpointUsage.Verdict> usage = EndpointUsage.judge(links, callRefs(p), urlRefs(p), words);
        long unusedCount = usage.values().stream().filter(v -> v.unusedHint() != null).count();
        jdbc.update("DELETE FROM TB_FE_ENDPOINT_LINK WHERE FE_RUN_ID = :fe", p);
        List<MapSqlParameterSource> batch = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put(ScreenLinkAnalyzer.LINKED, 0);
        counts.put(ScreenLinkAnalyzer.DEFINED_ONLY, 0);
        counts.put(ScreenLinkAnalyzer.SERVER_ONLY, 0);
        counts.put(ScreenLinkAnalyzer.UNLINKED, 0);
        counts.put("UNUSED_GUESS", (int) unusedCount);
        for (ScreenLinkAnalyzer.Link l : links) {
            counts.merge(l.status(), 1, Integer::sum);
            batch.add(new MapSqlParameterSource("fe", feRunId).addValue("be", beRunId).addValue("m", l.methodId())
                    .addValue("url", cut(l.urlPath(), 1000)).addValue("st", l.status()).addValue("lr", l.linkedRefs())
                    .addValue("dr", l.definedRefs()).addValue("tr", cut(l.trigger(), 500)).addValue("sf", cut(l.screenFile(), 1000))
                    .addValue("ev", new SqlParameterValue(Types.CLOB, l.evidence().isEmpty() ? null : JsonUtil.toJson(l.evidence())))
                    .addValue("uh", cut(usage.containsKey(l.methodId()) ? usage.get(l.methodId()).unusedHint() : null, 500))
                    .addValue("un", cut(usage.containsKey(l.methodId()) ? usage.get(l.methodId()).usageNote() : null, 500)));
        }
        if (!batch.isEmpty()) {
            jdbc.batchUpdate("""
                    INSERT INTO TB_FE_ENDPOINT_LINK (FE_RUN_ID, BE_RUN_ID, METHOD_ID, URL_PATH, LINK_STATUS, LINKED_REFS, DEFINED_REFS,
                                                     TRIGGER_TEXT, SCREEN_FILE, EVIDENCE_JSON, UNUSED_HINT, USAGE_NOTE)
                    VALUES (:fe, :be, :m, :url, :st, :lr, :dr, :tr, :sf, :ev, :uh, :un)""", batch.toArray(MapSqlParameterSource[]::new));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("feRunId", feRunId);
        out.put("beRunId", beRunId);
        out.put("endpoints", links.size());
        out.put("counts", counts);
        return out;
    }

    /** Screen calls of the frontend RUN: URL, match status and ambiguous candidates (the unused guess). */
    private List<EndpointUsage.CallRef> callRefs(MapSqlParameterSource p) {
        List<EndpointUsage.CallRef> out = new ArrayList<>();
        jdbc.query("SELECT URL_NORM, MATCH_STATUS, JSON_SERIALIZE(CANDIDATES_JSON RETURNING CLOB) FROM TB_FE_API_CALL WHERE RUN_ID = :fe",
                p, rs -> {
                    java.sql.Clob c = rs.getClob(3);
                    out.add(new EndpointUsage.CallRef(rs.getString(1), rs.getString(2), c == null ? null : clob(c)));
                });
        return out;
    }

    /** URL strings of the frontend RUN's sources (TB_FE_URL_REF). */
    private List<EndpointUsage.UrlRef> urlRefs(MapSqlParameterSource p) {
        List<EndpointUsage.UrlRef> out = new ArrayList<>();
        jdbc.query("SELECT URL_NORM, FILE_PATH, LINE_NO FROM TB_FE_URL_REF WHERE RUN_ID = :fe", p, rs -> {
            out.add(new EndpointUsage.UrlRef(rs.getString(1), rs.getString(2), rs.getObject(3) == null ? null : rs.getInt(3)));
        });
        return out;
    }

    /** Replaces the URL strings of a frontend RUN: {url (normalized), file, line}. */
    @Transactional
    public void saveUrlRefs(long feRunId, List<EndpointUsage.UrlRef> refs) {
        MapSqlParameterSource p = new MapSqlParameterSource("fe", feRunId);
        jdbc.update("DELETE FROM TB_FE_URL_REF WHERE RUN_ID = :fe", p);
        List<MapSqlParameterSource> batch = new ArrayList<>();
        for (EndpointUsage.UrlRef r : refs) {
            batch.add(new MapSqlParameterSource("fe", feRunId).addValue("u", cut(r.url(), 1000)).addValue("f", cut(r.file(), 1000))
                    .addValue("l", r.line()));
        }
        if (!batch.isEmpty()) {
            jdbc.batchUpdate("INSERT INTO TB_FE_URL_REF (RUN_ID, URL_NORM, FILE_PATH, LINE_NO) VALUES (:fe, :u, :f, :l)",
                    batch.toArray(MapSqlParameterSource[]::new));
        }
    }

    /**
     * Server-side calls of endpoints: URLs in the XML configuration under the screen root and the backend RUN's source
     * root, and redirects or forwards in the backend RUN's methods.
     */
    private List<ServerCallScanner.ServerRef> serverRefs(MapSqlParameterSource p, Path feRoot) {
        List<Path> roots = new ArrayList<>();
        if (feRoot != null) {
            roots.add(feRoot);
        }
        List<String> be = jdbc.queryForList("SELECT SOURCE_PATH FROM TB_ANALYSIS_RUN WHERE RUN_ID = :be", p, String.class);
        if (!be.isEmpty() && be.get(0) != null && !be.get(0).isBlank()) {
            Path b = Path.of(be.get(0).strip()).toAbsolutePath().normalize();
            if (feRoot == null || !b.equals(feRoot.toAbsolutePath().normalize())) {
                roots.add(b);
            }
        }
        List<ServerCallScanner.ServerRef> out = new ArrayList<>(ServerCallScanner.configRefs(roots));
        List<ServerCallScanner.Method> methods = new ArrayList<>();
        jdbc.query("SELECT METHOD_ID, CLASS_FQN, METHOD_NAME, CODE_SNIPPET FROM TB_SRC_METHOD WHERE RUN_ID = :be "
                + "AND (DBMS_LOB.INSTR(CODE_SNIPPET, 'edirect') > 0 OR DBMS_LOB.INSTR(CODE_SNIPPET, 'forward:') > 0 "
                + "OR DBMS_LOB.INSTR(CODE_SNIPPET, 'getRequestDispatcher') > 0)", p, rs -> {
                    java.sql.Clob c = rs.getClob(4);
                    methods.add(new ServerCallScanner.Method(rs.getLong(1), rs.getString(2), rs.getString(3), c == null ? null : clob(c)));
                });
        out.addAll(ServerCallScanner.javaRefs(methods, ServerCallScanner.urlConstants(roots)));
        return out;
    }

    /**
     * Matched calls of the parsed React screens of the frontend RUN (the text scan reads JSP/JS only). The trigger
     * names the screen and the button or event that fires the call; a call without an event runs on screen load.
     */
    private List<ScreenLinkAnalyzer.ScreenCall> screenCalls(MapSqlParameterSource p) {
        List<ScreenLinkAnalyzer.ScreenCall> out = new ArrayList<>();
        jdbc.query("""
                SELECT c.TARGET_METHOD_ID, s.FILE_PATH, c.FILE_PATH, c.LINE_NO, NVL(s.ROUTE_PATH, s.COMPONENT_NAME),
                       s.COMPONENT_NAME, e.EVENT_TYPE, e.HANDLER_NAME, NVL(el.DISPLAY_TEXT, el.LABEL_TEXT)
                  FROM TB_FE_API_CALL c
                  JOIN TB_FE_SCREEN s ON s.SCREEN_ID = c.SCREEN_ID
                  LEFT JOIN TB_FE_EVENT e ON e.EVENT_ID = c.EVENT_ID
                  LEFT JOIN TB_FE_ELEMENT el ON el.ELEMENT_ID = e.ELEMENT_ID
                 WHERE c.RUN_ID = :fe AND c.MATCH_STATUS = 'MATCHED' AND c.TARGET_METHOD_ID IS NOT NULL
                   AND s.TECH_TYPE = 'REACT'
                 ORDER BY c.TARGET_METHOD_ID, CASE WHEN c.EVENT_ID IS NULL THEN 1 ELSE 0 END, c.CALL_ID""", p, rs -> {
            String screen = "화면 " + rs.getString(5) + (rs.getString(6) == null ? "" : " (" + rs.getString(6) + ")");
            String label = rs.getString(9);
            String how;
            if (label != null && !label.isBlank()) {
                how = "'" + label.strip() + "' " + (rs.getString(7) == null ? "이벤트" : rs.getString(7));
            } else if (rs.getString(8) != null) {
                how = rs.getString(8) + "()" + (rs.getString(7) == null ? "" : " " + rs.getString(7));
            } else {
                how = "화면 진입 시 호출";
            }
            out.add(new ScreenLinkAnalyzer.ScreenCall(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4),
                    screen + " · " + how));
        });
        return out;
    }

    /** Latest frontend RUN that judged the endpoints of a backend RUN, or null. */
    public Long linkRunFor(long beRunId) {
        List<Long> r = jdbc.queryForList("SELECT MAX(FE_RUN_ID) FROM TB_FE_ENDPOINT_LINK WHERE BE_RUN_ID = :be",
                new MapSqlParameterSource("be", beRunId), Long.class);
        return r.isEmpty() ? null : r.get(0);
    }

    /** Counts per status of a backend RUN (latest judging frontend RUN). */
    public Map<String, Object> summary(long beRunId) {
        Long fe = linkRunFor(beRunId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("beRunId", beRunId);
        out.put("feRunId", fe);
        Map<String, Object> counts = new LinkedHashMap<>();
        if (fe != null) {
            jdbc.query("SELECT LINK_STATUS, COUNT(*) FROM TB_FE_ENDPOINT_LINK WHERE FE_RUN_ID = :fe AND BE_RUN_ID = :be GROUP BY LINK_STATUS",
                    new MapSqlParameterSource("fe", fe).addValue("be", beRunId), rs -> {
                        counts.put(rs.getString(1), rs.getLong(2));
                    });
        }
        out.put("counts", counts);
        return out;
    }

    /** Link of one entry method (status, trigger, evidence), or null when not judged. */
    public Map<String, Object> linkOf(long beRunId, long methodId) {
        Long fe = linkRunFor(beRunId);
        if (fe == null) {
            return null;
        }
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT LINK_STATUS AS "status", TRIGGER_TEXT AS "trigger", SCREEN_FILE AS "screenFile",
                       LINKED_REFS AS "linkedRefs", DEFINED_REFS AS "definedRefs",
                       JSON_SERIALIZE(EVIDENCE_JSON RETURNING CLOB) AS "evidence"
                  FROM TB_FE_ENDPOINT_LINK WHERE FE_RUN_ID = :fe AND METHOD_ID = :m""",
                new MapSqlParameterSource("fe", fe).addValue("m", methodId));
        if (rows.isEmpty()) {
            Map<String, Object> none = new LinkedHashMap<>();
            none.put("status", ScreenLinkAnalyzer.UNLINKED);
            none.put("feRunId", fe);
            return none;
        }
        Map<String, Object> m = new LinkedHashMap<>(rows.get(0));
        Object ev = m.get("evidence");
        String text = ev instanceof java.sql.Clob c ? clob(c) : (String) ev;
        m.put("evidence", text == null ? List.of() : JsonUtil.toList(text));
        m.put("feRunId", fe);
        return m;
    }

    private static String clob(java.sql.Clob c) {
        try {
            return c.getSubString(1, (int) c.length());
        } catch (java.sql.SQLException e) {
            return null;
        }
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
