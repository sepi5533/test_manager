package com.testmanager.analyzer.exec.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * Run order of the functions of one screen (menu): the scenarios of a menu run 조회 → 상세 → 등록 → 수정 → 엑셀 → 삭제
 * by default, or in the order a person saved (TEST_SCENARIO_MASTER.EXEC_ORDER). A run sorts the TCs it is given by
 * screen (in the order the screens first appear), then by this order, then scenario / TC number.
 */
@Service
public class ExecOrderService {

    /** Default order of a function kind; a lower one runs first. */
    public record Kind(int rank, String label) {
    }

    private static final String NO_MENU = "(메뉴 없음)";

    private final ExecStore store;

    public ExecOrderService(ExecStore store) {
        this.store = store;
    }

    /**
     * Function kind of a scenario from its entry method ({@code CpclSatAplcntController#delete(..)} → delete) and name.
     * The method name decides first: it is what the screen calls.
     */
    public static Kind kind(String flowKey, String name) {
        String m = "";
        if (flowKey != null && flowKey.contains("#")) {
            m = flowKey.substring(flowKey.indexOf('#') + 1);
            m = m.contains("(") ? m.substring(0, m.indexOf('(')) : m;
        }
        Kind byMethod = byMethod(m.toLowerCase(Locale.ROOT));
        return byMethod != null ? byMethod : byName(name == null ? "" : name);
    }

    private static Kind byMethod(String m) {
        if (m.isEmpty()) {
            return null;
        }
        if (m.contains("excel") || m.contains("download")) {
            return new Kind(70, "엑셀·다운로드");
        }
        if (m.contains("delete") || m.contains("remove")) {
            return new Kind(90, "삭제");
        }
        if (m.contains("sttus") || m.contains("status")) {
            return new Kind(65, "상태 변경");
        }
        if (m.equals("regist") || m.endsWith("registform") || m.equals("form")) {
            return new Kind(30, "등록 화면");
        }
        if (m.contains("insert") || m.contains("save") || m.contains("regist") || m.contains("create")) {
            return new Kind(40, "등록·저장");
        }
        if (m.equals("modify") || m.endsWith("modifyform") || m.equals("edit")) {
            return new Kind(50, "수정 화면");
        }
        if (m.contains("update") || m.contains("modify")) {
            return new Kind(60, "수정");
        }
        if (m.contains("view") || m.contains("detail")) {
            return new Kind(20, "상세 조회");
        }
        if (m.contains("list") || m.contains("search") || m.contains("select")) {
            return new Kind(10, "목록 조회");
        }
        return null;
    }

    private static Kind byName(String n) {
        if (n.contains("엑셀") || n.contains("다운로드")) {
            return new Kind(70, "엑셀·다운로드");
        }
        if (n.contains("삭제") || n.contains("사용중지") || n.contains("폐기")) {
            return new Kind(90, "삭제");
        }
        if (n.contains("등록 화면") || n.contains("등록화면")) {
            return new Kind(30, "등록 화면");
        }
        if (n.contains("수정 화면") || n.contains("수정화면")) {
            return new Kind(50, "수정 화면");
        }
        if (n.contains("저장") || n.contains("등록")) {
            return new Kind(40, "등록·저장");
        }
        if (n.contains("수정")) {
            return new Kind(60, "수정");
        }
        if (n.contains("상세")) {
            return new Kind(20, "상세 조회");
        }
        if (n.contains("목록") || n.contains("조회")) {
            return new Kind(10, "목록 조회");
        }
        return new Kind(80, "기타");
    }

    /** Scenarios of the project (not retired) with menu, kind and saved order; analysisRunId keeps that RUN's flows. */
    public List<Map<String, Object>> scenarios(String project, Long analysisRunId) {
        List<Map<String, Object>> rows = store.jdbc().queryForList("SELECT s.SCENARIO_ID AS \"scenarioId\", s.SCENARIO_NAME AS \"scenarioName\", "
                + "s.SCENARIO_NO AS \"scenarioNo\", s.BIZ_CODE AS \"bizCode\", s.STATUS AS \"status\", s.FLOW_KEY AS \"flowKey\", "
                + "s.EXEC_ORDER AS \"execOrder\", JSON_VALUE(s.HEADER_JSON, '$.menuPath' RETURNING VARCHAR2(1000)) AS \"menuPath\", "
                + "(SELECT MIN(c.MENU_ID) FROM TEST_CASE_SPEC c WHERE c.SCENARIO_ID = s.SCENARIO_ID AND c.STATUS <> 'RETIRED') AS \"menuId\" "
                + "FROM TEST_SCENARIO_MASTER s WHERE s.PROJECT_CODE = :p AND s.STATUS <> 'RETIRED'"
                + (analysisRunId == null ? "" : " AND EXISTS (SELECT 1 FROM TB_USER_FLOW u WHERE u.UFLOW_ID = s.FLOW_ID AND u.BASE_RUN_ID = :ar)"),
                new MapSqlParameterSource("p", project).addValue("ar", analysisRunId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>(r);
            Kind k = kind((String) r.get("flowKey"), (String) r.get("scenarioName"));
            m.put("kindRank", k.rank());
            m.put("kind", k.label());
            m.put("menuPath", menu(r));
            // a screen is its menu ID: the menu path text differs by where it was read (menu tree / URL module)
            m.put("menuKey", r.get("menuId") != null ? String.valueOf(r.get("menuId")) : menu(r));
            m.remove("flowKey");
            out.add(m);
        }
        Map<String, String> longest = new LinkedHashMap<>();
        for (Map<String, Object> m : out) {
            String k = String.valueOf(m.get("menuKey"));
            String p = String.valueOf(m.get("menuPath"));
            if (!p.startsWith(NO_MENU) && (longest.get(k) == null || p.length() > longest.get(k).length())) {
                longest.put(k, p);
            }
        }
        out.forEach(m -> m.put("menuPath", longest.getOrDefault(String.valueOf(m.get("menuKey")), String.valueOf(m.get("menuPath")))));
        out.sort(ORDER);
        return out;
    }

    /** Screens (menus) with their scenarios in run order. */
    public Map<String, Object> groups(String project, Long analysisRunId) {
        Map<String, List<Map<String, Object>>> by = new LinkedHashMap<>();
        for (Map<String, Object> s : scenarios(project, analysisRunId)) {
            by.computeIfAbsent(String.valueOf(s.get("menuKey")), k -> new ArrayList<>()).add(s);
        }
        List<Map<String, Object>> groups = new ArrayList<>();
        by.forEach((menu, list) -> {
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("menuKey", menu);
            g.put("menuPath", list.get(0).get("menuPath"));
            g.put("custom", list.stream().anyMatch(s -> s.get("execOrder") != null));
            g.put("scenarios", list);
            groups.add(g);
        });
        return Map.of("groups", groups);
    }

    /** Saves the order of one screen's scenarios (1, 2, …); an empty list clears it back to the default order. */
    public Map<String, Object> save(String project, String menuKey, List<Object> scenarioIds, boolean reset, String user) {
        if (menuKey == null || menuKey.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "menuKey가 필요합니다");
        }
        List<Map<String, Object>> inMenu = scenarios(project, null).stream().filter(s -> menuKey.equals(s.get("menuKey"))).toList();
        List<String> ids = inMenu.stream().map(s -> String.valueOf(s.get("scenarioId"))).toList();
        int n = 0;
        for (String id : ids) {
            int pos = reset ? -1 : scenarioIds.stream().map(String::valueOf).toList().indexOf(id);
            store.jdbc().update("UPDATE TEST_SCENARIO_MASTER SET EXEC_ORDER = :o WHERE SCENARIO_ID = :s AND PROJECT_CODE = :p",
                    new MapSqlParameterSource("o", pos < 0 ? null : pos + 1).addValue("s", id).addValue("p", project));
            n++;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("menuKey", menuKey);
        out.put("updated", n);
        out.put("scenarios", scenarios(project, null).stream().filter(s -> menuKey.equals(s.get("menuKey"))).toList());
        return out;
    }

    /**
     * The TCs in run order: screens in the order their first TC was given, inside a screen by saved order (else the
     * function kind), then scenario and TC number.
     */
    public List<String> sort(String project, List<String> tcIds) {
        if (tcIds.size() < 2) {
            return tcIds;
        }
        Map<String, Map<String, Object>> sc = new LinkedHashMap<>();
        for (Map<String, Object> s : scenarios(project, null)) {
            sc.put(String.valueOf(s.get("scenarioId")), s);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Integer> menuFirst = new LinkedHashMap<>();
        for (int i = 0; i < tcIds.size(); i++) {
            String tc = tcIds.get(i);
            List<Map<String, Object>> r = store.jdbc().queryForList("SELECT SCENARIO_ID AS \"scenarioId\", TC_NO AS \"tcNo\" FROM TEST_CASE_SPEC WHERE TC_ID = :t",
                    Map.of("t", tc));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tcId", tc);
            row.put("pos", i);
            Map<String, Object> s = r.isEmpty() ? null : sc.get(String.valueOf(r.get(0).get("scenarioId")));
            String menu = s == null ? NO_MENU + " " + tc : String.valueOf(s.get("menuKey"));
            menuFirst.putIfAbsent(menu, i);
            row.put("menu", menu);
            row.put("order", s == null ? Integer.MAX_VALUE : orderKey(s));
            row.put("scenarioNo", s == null ? 0L : ExecStore.n(s.get("scenarioNo")));
            row.put("tcNo", r.isEmpty() ? 0L : ExecStore.n(r.get(0).get("tcNo")));
            rows.add(row);
        }
        rows.sort(Comparator.<Map<String, Object>>comparingInt(r -> menuFirst.get(String.valueOf(r.get("menu"))))
                .thenComparingInt(r -> (int) r.get("order"))
                .thenComparingLong(r -> (long) r.get("scenarioNo"))
                .thenComparingLong(r -> (long) r.get("tcNo"))
                .thenComparingInt(r -> (int) r.get("pos")));
        return rows.stream().map(r -> String.valueOf(r.get("tcId"))).toList();
    }

    /** Saved order first (1, 2, …), then the unordered ones by function kind. */
    static int orderKey(Map<String, Object> s) {
        Object o = s.get("execOrder");
        int kind = s.get("kindRank") instanceof Number k ? k.intValue() : 80;
        return o instanceof Number n ? n.intValue() : 10_000 + kind;
    }

    private static final Comparator<Map<String, Object>> ORDER = Comparator
            .<Map<String, Object>, String>comparing(s -> String.valueOf(s.get("menuPath")))
            .thenComparing(s -> String.valueOf(s.get("menuKey")))
            .thenComparingInt(ExecOrderService::orderKey)
            .thenComparingLong(s -> ExecStore.n(s.get("scenarioNo")));

    private static String menu(Map<String, Object> r) {
        Object m = r.get("menuPath");
        return m == null || String.valueOf(m).isBlank() ? NO_MENU + " · " + r.get("bizCode") : String.valueOf(m).strip();
    }
}
