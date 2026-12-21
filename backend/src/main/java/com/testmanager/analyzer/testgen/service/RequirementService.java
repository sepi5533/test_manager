package com.testmanager.analyzer.testgen.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.ScenarioRunSql;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * Requirement list (TB_TEST_REQUIREMENT, CSV upload) and the requirement traceability matrix of the guide (chapter 9):
 * requirement → scenarios (HEADER_JSON.reqId) → TCs → latest execution result → open defects. Scenarios whose
 * requirement ID is empty are listed as "요구사항 미연결" so that the gap is visible.
 */
@Service
public class RequirementService {

    static final long MAX_CSV_BYTES = 5L * 1024 * 1024;

    private final NamedParameterJdbcTemplate jdbc;

    public RequirementService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> list(String projectCode) {
        return jdbc.queryForList("SELECT REQ_ID AS \"reqId\", REQ_NAME AS \"reqName\", BIZ_AREA AS \"bizArea\", REQ_DESC AS \"reqDesc\", "
                + "PRIORITY AS \"priority\", MATCH_PATTERN AS \"matchPattern\", SOURCE_REF AS \"sourceRef\", "
                + "NVL(REQ_SCOPE, 'CSV') AS \"reqScope\", DETAIL_CNT AS \"detailCount\" FROM TB_TEST_REQUIREMENT "
                + "WHERE PROJECT_CODE = :p ORDER BY REQ_ID", Map.of("p", projectCode));
    }

    /**
     * Replaces the requirement list. CSV columns (header row, Korean or English names): 요구사항ID|REQ_ID, 요구사항명|REQ_NAME,
     * 업무영역|BIZ_AREA, 설명|REQ_DESC, 우선순위|PRIORITY, 연결규칙|MATCH_PATTERN, 출처|SOURCE_REF.
     */
    @Transactional
    public Map<String, Object> replace(String projectCode, InputStream csv, long size, String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 필요");
        }
        if (size > MAX_CSV_BYTES) {
            throw new AnalyzerException(ErrorCode.API_001, "CSV는 5MB 이하");
        }
        List<Map<String, String>> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(csv, StandardCharsets.UTF_8))) {
            String head = r.readLine();
            if (head == null) {
                throw new AnalyzerException(ErrorCode.API_001, "빈 CSV");
            }
            List<String> h = TestSpecService.csvLine(head.replace("﻿", ""));
            Map<String, Integer> idx = new LinkedHashMap<>();
            for (int i = 0; i < h.size(); i++) {
                String k = column(h.get(i));
                if (k != null) {
                    idx.putIfAbsent(k, i);
                }
            }
            if (!idx.containsKey("REQ_ID") || !idx.containsKey("REQ_NAME")) {
                throw new AnalyzerException(ErrorCode.API_001, "CSV 열 요구사항ID(REQ_ID)·요구사항명(REQ_NAME) 필요 "
                        + "(선택: 업무영역, 설명, 우선순위, 연결규칙, 출처)");
            }
            String line;
            Set<String> seen = new LinkedHashSet<>();
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> v = TestSpecService.csvLine(line);
                Map<String, String> m = new LinkedHashMap<>();
                idx.forEach((k, i) -> m.put(k, i < v.size() ? cut(v.get(i).strip(), k) : null));
                if (m.get("REQ_ID") == null || m.get("REQ_ID").isBlank() || m.get("REQ_NAME") == null || m.get("REQ_NAME").isBlank()) {
                    continue;
                }
                if (seen.add(m.get("REQ_ID"))) {
                    rows.add(m);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // only the CSV rows are replaced; requirements loaded from the definition folders (REQ_SCOPE) stay
        jdbc.update("DELETE FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :p AND REQ_SCOPE IS NULL", Map.of("p", projectCode));
        Set<String> fromDocs = new LinkedHashSet<>(jdbc.queryForList("SELECT REQ_ID FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :p",
                Map.of("p", projectCode), String.class));
        List<String> skipped = new ArrayList<>();
        rows.removeIf(m -> fromDocs.contains(m.get("REQ_ID")) && skipped.add(m.get("REQ_ID")));
        for (Map<String, String> m : rows) {
            jdbc.update("INSERT INTO TB_TEST_REQUIREMENT (PROJECT_CODE, REQ_ID, REQ_NAME, BIZ_AREA, REQ_DESC, PRIORITY, MATCH_PATTERN, "
                    + "SOURCE_REF, REG_ID) VALUES (:p, :id, :nm, :area, :ds, :pr, :mp, :src, :u)",
                    new MapSqlParameterSource("p", projectCode).addValue("id", m.get("REQ_ID")).addValue("nm", m.get("REQ_NAME"))
                            .addValue("area", m.get("BIZ_AREA")).addValue("ds", m.get("REQ_DESC")).addValue("pr", m.get("PRIORITY"))
                            .addValue("mp", m.get("MATCH_PATTERN")).addValue("src", m.get("SOURCE_REF")).addValue("u", user));
        }
        return Map.of("loaded", rows.size(), "skipped", skipped, "note", "다음 TC 생성(재생성)부터 연결 규칙으로 시나리오 요구사항 ID가 자동 연결됩니다"
                + (skipped.isEmpty() ? "" : " (정의서에서 적재된 ID와 겹쳐 건너뜀 " + skipped.size() + "건)"));
    }

    /**
     * Links the existing scenarios to the current requirement list without regenerating them (guide chapter 3,
     * 요구사항 ID): the requirement IDs whose patterns match the scenario's entry class (flow key), entry URL, menu
     * IDs of its TCs, menu path, screen path and name. A requirement ID a person typed (it differs from the generated
     * value kept in ORIGIN_JSON) is left as it is. TCs whose requirement ID is empty or still the scenario's previous
     * one follow the scenario. analysisRunId limits it to the scenarios of that RUN's flows.
     */
    @Transactional
    public Map<String, Object> relink(String projectCode, Long analysisRunId, String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 필요");
        }
        List<Map<String, Object>> reqs = list(projectCode);
        MapSqlParameterSource p = new MapSqlParameterSource("p", projectCode).addValue("run", analysisRunId);
        List<Map<String, Object>> scen = jdbc.queryForList("SELECT s.SCENARIO_ID AS \"id\", s.SCENARIO_NAME AS \"name\", s.FLOW_KEY AS \"flowKey\", "
                + "u.URL_PATH AS \"url\", JSON_VALUE(s.HEADER_JSON, '$.reqId' RETURNING VARCHAR2(1000)) AS \"reqId\", "
                + "CASE WHEN JSON_EXISTS(s.ORIGIN_JSON, '$.header.reqId') THEN 1 ELSE 0 END AS \"hasOrigin\", "
                + "JSON_VALUE(s.ORIGIN_JSON, '$.header.reqId' RETURNING VARCHAR2(1000)) AS \"originReqId\", "
                + "JSON_VALUE(s.HEADER_JSON, '$.menuPath' RETURNING VARCHAR2(1000)) AS \"menuPath\", "
                + "JSON_VALUE(s.HEADER_JSON, '$.screenPath' RETURNING VARCHAR2(1000)) AS \"screenPath\", "
                + "(SELECT LISTAGG(DISTINCT c.MENU_ID, ' ') FROM TEST_CASE_SPEC c WHERE c.SCENARIO_ID = s.SCENARIO_ID) AS \"menus\" "
                + "FROM TEST_SCENARIO_MASTER s LEFT JOIN TB_USER_FLOW u ON u.UFLOW_ID = s.FLOW_ID "
                + "WHERE s.PROJECT_CODE = :p AND s.STATUS <> 'RETIRED' "
                + (analysisRunId == null ? "" : "AND " + ScenarioRunSql.inRun("run") + " ") + "ORDER BY s.SCENARIO_ID", p);
        int changed = 0;
        int kept = 0;
        int cases = 0;
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> s : scen) {
            String id = String.valueOf(s.get("id"));
            String cur = blankToNull(s.get("reqId"));
            boolean hasOrigin = s.get("hasOrigin") instanceof Number n && n.intValue() == 1;
            String origin = blankToNull(s.get("originReqId"));
            boolean manual = hasOrigin ? !java.util.Objects.equals(cur, origin) : cur != null;
            String flowKey = s.get("flowKey") == null ? "" : String.valueOf(s.get("flowKey"));
            String fqn = flowKey.contains("#") ? flowKey.substring(0, flowKey.indexOf('#')) : flowKey;
            String hay = String.join("\n", str(s.get("url")), str(s.get("menus")), str(s.get("name")), fqn, str(s.get("menuPath")),
                    str(s.get("screenPath")));
            List<String> ids = com.testmanager.analyzer.testgen.gen.HeaderBuilder.matchRequirements(hay, reqs);
            String next = ids.isEmpty() ? null : String.join(", ", ids);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("scenarioId", id);
            row.put("before", cur);
            if (manual) {
                kept++;
                row.put("after", cur);
                row.put("result", "MANUAL_KEPT");
                rows.add(row);
                continue;
            }
            row.put("after", next);
            if (java.util.Objects.equals(cur, next)) {
                row.put("result", "SAME");
                rows.add(row);
                continue;
            }
            MapSqlParameterSource u = new MapSqlParameterSource("id", id).addValue("v", next).addValue("u", user);
            jdbc.update("UPDATE TEST_SCENARIO_MASTER SET HEADER_JSON = JSON_TRANSFORM(HEADER_JSON, SET '$.reqId' = :v), MOD_ID = :u, "
                    + "MOD_DT = SYSTIMESTAMP WHERE SCENARIO_ID = :id", u);
            jdbc.update("UPDATE TEST_SCENARIO_MASTER SET ORIGIN_JSON = JSON_TRANSFORM(ORIGIN_JSON, SET '$.header.reqId' = :v) "
                    + "WHERE SCENARIO_ID = :id AND JSON_EXISTS(ORIGIN_JSON, '$.header')", u);
            cases += followScenario(id, cur, next, true);
            changed++;
            row.put("result", "CHANGED");
            rows.add(row);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarios", scen.size());
        out.put("changed", changed);
        out.put("manualKept", kept);
        out.put("linked", rows.stream().filter(r -> r.get("after") != null).count());
        out.put("testCases", cases);
        out.put("rows", rows);
        return out;
    }

    /**
     * TCs of the scenario whose requirement ID is empty or equal to the scenario's previous value take the new one
     * (a TC-level override is kept). generated = the value comes from matching (also written to ORIGIN_JSON), not from a
     * person. Returns the TCs changed.
     */
    public int followScenario(String scenarioId, String before, String after, boolean generated) {
        MapSqlParameterSource p = new MapSqlParameterSource("id", scenarioId).addValue("v", after).addValue("b", before == null ? NONE : before);
        int n = jdbc.update("UPDATE TEST_CASE_SPEC SET HEADER_JSON = JSON_TRANSFORM(HEADER_JSON, SET '$.reqId' = :v) WHERE SCENARIO_ID = :id "
                + "AND STATUS <> 'RETIRED' AND HEADER_JSON IS NOT NULL AND NVL(JSON_VALUE(HEADER_JSON, '$.reqId' RETURNING VARCHAR2(1000)), :b) = :b", p);
        if (!generated) {
            return n; // a person set it: the TCs keep the generated value in ORIGIN_JSON, so regeneration keeps the person's value
        }
        jdbc.update("UPDATE TEST_CASE_SPEC SET ORIGIN_JSON = JSON_TRANSFORM(ORIGIN_JSON, SET '$.header.reqId' = :v) WHERE SCENARIO_ID = :id "
                + "AND JSON_EXISTS(ORIGIN_JSON, '$.header') "
                + "AND NVL(JSON_VALUE(ORIGIN_JSON, '$.header.reqId' RETURNING VARCHAR2(1000)), :b) = :b", p);
        return n;
    }

    /** Stands for "no requirement ID" in NVL comparisons (Oracle reads '' as NULL). */
    private static final String NONE = "~NONE~";

    private static String blankToNull(Object o) {
        return o == null || String.valueOf(o).isBlank() ? null : String.valueOf(o).strip();
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String column(String h) {
        String k = h.strip().toUpperCase(Locale.ROOT).replace(" ", "").replace("_", "");
        return switch (k) {
            case "요구사항ID", "REQID", "ID" -> "REQ_ID";
            case "요구사항명", "REQNAME", "NAME", "요구사항" -> "REQ_NAME";
            case "업무영역", "BIZAREA", "업무" -> "BIZ_AREA";
            case "설명", "REQDESC", "DESC", "DESCRIPTION", "내용" -> "REQ_DESC";
            case "우선순위", "PRIORITY" -> "PRIORITY";
            case "연결규칙", "MATCHPATTERN", "MATCH", "패턴" -> "MATCH_PATTERN";
            case "출처", "SOURCEREF", "SOURCE" -> "SOURCE_REF";
            default -> null;
        };
    }

    private static String cut(String v, String k) {
        int max = switch (k) {
            case "REQ_ID" -> 100;
            case "REQ_NAME", "SOURCE_REF" -> 500;
            case "BIZ_AREA" -> 200;
            case "PRIORITY" -> 10;
            case "MATCH_PATTERN" -> 1000;
            default -> 4000;
        };
        return v == null ? null : v.length() > max ? v.substring(0, max) : v;
    }

    /**
     * Traceability rows: one per requirement × scenario (a requirement without scenarios and scenarios without a requirement
     * are rows too). Columns: reqId, reqName, bizArea, scenarioId, scenarioName, status, tcCount, executed, pass, fail,
     * block, notRun, openDefects, defectIds, coverage (NONE / NOT_RUN / PARTIAL / PASS / FAIL).
     */
    public List<Map<String, Object>> matrix(String projectCode, Long analysisRunId) {
        List<Map<String, Object>> reqs = list(projectCode);
        List<Map<String, Object>> scen = jdbc.queryForList("SELECT s.SCENARIO_ID AS \"scenarioId\", s.SCENARIO_NAME AS \"scenarioName\", "
                + "s.STATUS AS \"status\", JSON_VALUE(s.HEADER_JSON, '$.reqId' RETURNING VARCHAR2(1000)) AS \"reqId\" "
                + "FROM TEST_SCENARIO_MASTER s WHERE s.PROJECT_CODE = :p AND s.STATUS <> 'RETIRED' "
                + (analysisRunId == null ? "" : "AND " + ScenarioRunSql.inRun("run") + " ")
                + "ORDER BY s.SCENARIO_ID", new MapSqlParameterSource("p", projectCode).addValue("run", analysisRunId));
        Map<String, Map<String, Object>> tcStats = new LinkedHashMap<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT c.SCENARIO_ID AS \"sid\", COUNT(*) AS \"tc\", "
                + "SUM(CASE WHEN x.EXEC_STATUS IS NOT NULL THEN 1 ELSE 0 END) AS \"ex\", "
                + "SUM(CASE WHEN x.EXEC_STATUS = 'PASS' THEN 1 ELSE 0 END) AS \"pass\", "
                + "SUM(CASE WHEN x.EXEC_STATUS = 'FAIL' THEN 1 ELSE 0 END) AS \"fail\", "
                + "SUM(CASE WHEN x.EXEC_STATUS = 'BLOCK' THEN 1 ELSE 0 END) AS \"block\" "
                + "FROM TEST_CASE_SPEC c JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID "
                + "LEFT JOIN (SELECT TC_ID, EXEC_STATUS, ROW_NUMBER() OVER (PARTITION BY TC_ID ORDER BY EXEC_DATE DESC) RN "
                + "           FROM TEST_EXEC_RESULT WHERE EXEC_STATUS IN ('PASS', 'FAIL', 'BLOCK')) x ON x.TC_ID = c.TC_ID AND x.RN = 1 "
                + "WHERE s.PROJECT_CODE = :p AND c.STATUS <> 'RETIRED' GROUP BY c.SCENARIO_ID", Map.of("p", projectCode))) {
            tcStats.put(String.valueOf(r.get("sid")), r);
        }
        Map<String, List<String>> defects = new LinkedHashMap<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT SCENARIO_ID AS \"sid\", DEFECT_ID AS \"id\", SEVERITY AS \"sev\" FROM TEST_DEFECT_MGMT "
                + "WHERE PROJECT_CODE = :p AND STATUS IN ('OPEN', 'IN_PROGRESS') ORDER BY DEFECT_ID", Map.of("p", projectCode))) {
            defects.computeIfAbsent(String.valueOf(r.get("sid")), k -> new ArrayList<>()).add(r.get("id") + "(" + r.get("sev") + ")");
        }
        Map<String, List<Map<String, Object>>> byReq = new LinkedHashMap<>();
        List<Map<String, Object>> unlinked = new ArrayList<>();
        for (Map<String, Object> s : scen) {
            String ids = s.get("reqId") == null ? "" : String.valueOf(s.get("reqId"));
            boolean any = false;
            for (String id : ids.split("[,;\\s]+")) {
                if (!id.isBlank()) {
                    byReq.computeIfAbsent(id.strip(), k -> new ArrayList<>()).add(s);
                    any = true;
                }
            }
            if (!any) {
                unlinked.add(s);
            }
        }
        List<Map<String, Object>> out = new ArrayList<>();
        Set<String> known = new LinkedHashSet<>();
        for (Map<String, Object> q : reqs) {
            String id = String.valueOf(q.get("reqId"));
            known.add(id);
            List<Map<String, Object>> ss = byReq.getOrDefault(id, List.of());
            if (ss.isEmpty()) {
                out.add(row(q, null, tcStats, defects));
            }
            ss.forEach(s -> out.add(row(q, s, tcStats, defects)));
        }
        byReq.forEach((id, ss) -> {
            if (!known.contains(id)) { // a scenario names a requirement that is not in the list
                Map<String, Object> q = new LinkedHashMap<>();
                q.put("reqId", id);
                q.put("reqName", "(요구사항 목록에 없음)");
                ss.forEach(s -> out.add(row(q, s, tcStats, defects)));
            }
        });
        Map<String, Object> none = new LinkedHashMap<>();
        none.put("reqId", "");
        none.put("reqName", "요구사항 미연결");
        unlinked.forEach(s -> out.add(row(none, s, tcStats, defects)));
        return out;
    }

    private static Map<String, Object> row(Map<String, Object> q, Map<String, Object> s, Map<String, Map<String, Object>> tcStats,
                                           Map<String, List<String>> defects) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reqId", q.get("reqId"));
        m.put("reqName", q.get("reqName"));
        m.put("bizArea", q.get("bizArea"));
        m.put("priority", q.get("priority"));
        if (s == null) {
            m.put("coverage", "NONE");
            return m;
        }
        String sid = String.valueOf(s.get("scenarioId"));
        m.put("scenarioId", sid);
        m.put("scenarioName", s.get("scenarioName"));
        m.put("status", s.get("status"));
        Map<String, Object> t = tcStats.getOrDefault(sid, Map.of());
        int tc = n(t.get("tc"));
        int ex = n(t.get("ex"));
        int pass = n(t.get("pass"));
        int fail = n(t.get("fail"));
        int block = n(t.get("block"));
        m.put("tcCount", tc);
        m.put("executed", ex);
        m.put("pass", pass);
        m.put("fail", fail);
        m.put("block", block);
        m.put("notRun", tc - ex);
        List<String> d = defects.getOrDefault(sid, List.of());
        m.put("openDefects", d.size());
        m.put("defectIds", String.join(", ", d));
        m.put("coverage", tc == 0 ? "NONE" : ex == 0 ? "NOT_RUN" : fail + block > 0 ? "FAIL" : ex < tc ? "PARTIAL" : "PASS");
        return m;
    }

    private static int n(Object o) {
        return o instanceof Number x ? x.intValue() : 0;
    }
}
