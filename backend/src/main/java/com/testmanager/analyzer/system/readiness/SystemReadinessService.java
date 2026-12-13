package com.testmanager.analyzer.system.readiness;

import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.system.TargetSystemService;
import com.testmanager.analyzer.system.doc.SystemDocService;
import com.testmanager.analyzer.system.probe.SystemProbeService;
import com.testmanager.analyzer.system.runset.AnalysisProfile;
import com.testmanager.analyzer.system.runset.RunSetService;

/**
 * Readiness check and dashboard of a system (system_info_manager 6.7, 6.11.1): what is missing before an analysis
 * (roles, paths, menu source), whether the baseline RUNs fit together (an unlinked screen RUN such as #58), the
 * quality of the screen baseline, unprocessed probe suggestions, the test environment and the gold list.
 * Read-only: every item names the tab where it is fixed.
 */
@Service
public class SystemReadinessService {

    public static final String ERROR = "ERROR";
    public static final String WARN = "WARN";
    public static final String INFO = "INFO";
    public static final String OK = "OK";
    static final double MIN_MATCH_RATE = 70.0;
    static final double MAX_UNIMPLEMENTED_PERCENT = 10.0;

    private final NamedParameterJdbcTemplate jdbc;
    private final TargetSystemService systems;
    private final SystemProbeService probes;
    private final SystemDocService docs;
    private final RunSetService runSets;

    public SystemReadinessService(DataSource dataSource, TargetSystemService systems, SystemProbeService probes, SystemDocService docs,
                                  RunSetService runSets) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.systems = systems;
        this.probes = probes;
        this.docs = docs;
        this.runSets = runSets;
    }

    public Map<String, Object> readiness(String code) {
        Map<String, Object> sys = row(code);
        List<Map<String, Object>> items = new ArrayList<>();
        String type = str(sys, "SYSTEM_TYPE");
        boolean web = AnalysisProfile.of(type).unitKinds().contains("MENU");
        MapSqlParameterSource c = new MapSqlParameterSource("c", code);

        // 1. source roles and paths
        List<Map<String, Object>> units = jdbc.queryForList("SELECT SOURCE_ID, SOURCE_NAME, SOURCE_ROLE, VCS_TYPE, LOCAL_PATH FROM TB_SYS_SOURCE "
                + "WHERE SYSTEM_CODE = :c AND USE_YN = 'Y'", c);
        Set<String> roles = new HashSet<>();
        units.forEach(u -> roles.add(str(u, "SOURCE_ROLE")));
        String missing = missingRoles(type, roles);
        if (missing != null) {
            items.add(item(ERROR, "SOURCE_ROLES", "필수 소스 단위 없음", missing + " (" + AnalysisProfile.of(type).needs() + ")", "sources"));
        }
        for (Map<String, Object> u : units) {
            String p = str(u, "LOCAL_PATH");
            if ("LOCAL".equals(str(u, "VCS_TYPE")) && (p == null || !Files.isDirectory(Path.of(p)))) {
                items.add(item(ERROR, "SOURCE_PATH", "소스 경로 접근 불가", str(u, "SOURCE_NAME") + ": " + p, "sources"));
            }
        }
        // 2. menu source
        if (web) {
            Map<String, Object> ms = first(jdbc.queryForList("SELECT SOURCE_TYPE, LAST_LOADED_AT, LAST_LOADED_ROWS FROM TB_SYS_MENU_SOURCE "
                    + "WHERE SYSTEM_CODE = :c", c));
            if (ms == null) {
                items.add(item(ERROR, "MENU_SOURCE", "메뉴 출처 없음", "화면 시스템(" + type + ")인데 메뉴 출처가 설정되지 않았습니다", "menu"));
            } else if (ms.get("LAST_LOADED_AT") == null && !"NONE".equals(str(ms, "SOURCE_TYPE"))) {
                items.add(item(WARN, "MENU_LOADED", "메뉴를 아직 불러오지 않음", "메뉴 출처 " + str(ms, "SOURCE_TYPE") + " 설정 후 [불러오기]가 필요합니다", "menu"));
            }
        }
        // 3. baseline RUNs
        Long be = num(sys, "BASE_BE_RUN_ID");
        Long fe = num(sys, "BASE_FE_RUN_ID");
        if (be == null) {
            items.add(item(WARN, "BASELINE_BE", "기준 백엔드 RUN 없음", "분석 세트를 실행해 기준 RUN을 지정하세요", "dashboard"));
        }
        if (web && fe == null) {
            items.add(item(WARN, "BASELINE_FE", "기준 화면 RUN 없음", "분석 세트를 실행해 기준 RUN을 지정하세요", "dashboard"));
        }
        Object bw = systems.get(code).get("baselineWarning");
        if (bw != null) {
            items.add(item(WARN, "BASELINE_LINK", "기준 화면 RUN 연결 불일치", bw + " — 분석 세트 실행을 권장합니다", "dashboard"));
        }
        if (be != null) {
            List<String> unlinked = new ArrayList<>();
            // screen RUNs whose backend is not the baseline: FRONTEND linked elsewhere (or not at all), FULL with its own backend
            for (Map<String, Object> r : jdbc.queryForList("SELECT RUN_ID, SOURCE_KIND, LINKED_RUN_ID FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c "
                    + "AND SOURCE_KIND IN ('FRONTEND', 'FULL') AND STATUS = 'COMPLETED' ORDER BY RUN_ID DESC FETCH FIRST 10 ROWS ONLY", c)) {
                Long id = num(r, "RUN_ID");
                Long linked = num(r, "LINKED_RUN_ID");
                if ("FULL".equals(str(r, "SOURCE_KIND"))) {
                    if (!be.equals(id)) {
                        unlinked.add("#" + id + " (FULL - 자체 백엔드)");
                    }
                } else if (!be.equals(linked)) {
                    unlinked.add("#" + id + (linked == null ? " (연결 없음)" : " (#" + linked + "에 연결)"));
                }
            }
            if (!unlinked.isEmpty()) {
                items.add(item(WARN, "FE_UNLINKED", "기준 백엔드 RUN과 연결되지 않은 화면 RUN",
                        String.join(", ", unlinked) + " — 기준 백엔드 RUN #" + be + "과 맞지 않아 기준으로 쓰면 메뉴-프로그램 매핑이 비거나 어긋납니다", "dashboard"));
            }
        }
        // 4. quality of the screen baseline
        if (fe != null) {
            Double rate = stat(fe, "feCallMatchRate");
            if (rate != null && rate < MIN_MATCH_RATE) {
                items.add(item(WARN, "FE_MATCH", "메뉴 URL 컨트롤러 매칭률 낮음", "RUN #" + fe + " 매칭률 " + rate + "% (< " + MIN_MATCH_RATE
                        + "%) — 백엔드 소스 범위·URL 확장자 규칙을 확인하세요", "rules"));
            }
            Double unimpl = stat(fe, "feMenusUnimplemented");
            Double menus = stat(fe, "feMenus");
            if (unimpl != null && menus != null && menus > 0 && unimpl * 100 / menus > MAX_UNIMPLEMENTED_PERCENT) {
                items.add(item(WARN, "FE_UNIMPLEMENTED", "화면 없는 메뉴 비율 높음", "RUN #" + fe + " 미구현 메뉴 후보 " + unimpl.longValue() + " / 메뉴 "
                        + menus.longValue() + " (" + Math.round(unimpl * 1000 / menus) / 10.0 + "%)", "menu"));
            }
        }
        // 5. probe
        int pending = probes.pending(code);
        if (pending < 0) {
            items.add(item(INFO, "PROBE_NONE", "설정 자동 탐지 미실행", "소스를 점검해 제외 폴더·규칙 제안을 받아 보세요", "probe"));
        } else if (pending > 0) {
            items.add(item(WARN, "PROBE_PENDING", "자동 탐지 제안 미처리", "처리하지 않은 제안 " + pending + "건", "probe"));
        }
        // 6. test environment
        Long envId = num(sys, "DEFAULT_ENV_ID");
        Map<String, Object> env = envId == null ? null : first(jdbc.queryForList("SELECT ENV_NAME, DB_URL, LAST_CHECK_OK, LAST_CHECK_AT FROM TB_TEST_ENV "
                + "WHERE ENV_ID = :e", new MapSqlParameterSource("e", envId)));
        if (env == null) {
            items.add(item(WARN, "ENV_DEFAULT", "기본 실행 환경 없음", "실행 환경 탭에서 기본 환경을 지정하세요", "envs"));
        } else {
            if ("N".equals(str(env, "LAST_CHECK_OK"))) {
                items.add(item(WARN, "ENV_CHECK", "실행 환경 연결 확인 실패", str(env, "ENV_NAME") + " 마지막 확인 실패", "envs"));
            } else if (env.get("LAST_CHECK_AT") == null) {
                items.add(item(INFO, "ENV_UNCHECKED", "실행 환경 연결 미확인", str(env, "ENV_NAME") + " [연결 확인]을 실행하세요", "envs"));
            }
            if (str(env, "DB_URL") == null) {
                items.add(item(WARN, "ENV_DB", "대상 DB 미설정", str(env, "ENV_NAME") + "에 대상 DB 접속 정보가 없습니다", "envs"));
            }
        }
        // 7. gold list
        try {
            String gold = docs.compareSummary(code);
            if (gold != null) {
                items.add(item(INFO, "GOLD", "정답 목록 대비", gold, "docs"));
            }
        } catch (RuntimeException e) {
            items.add(item(INFO, "GOLD", "정답 목록 대조 불가", e.getMessage(), "docs"));
        }
        // 8. analysis sets
        List<Map<String, Object>> sets = runSets.list(code, 1);
        if (!sets.isEmpty()) {
            Map<String, Object> s = sets.get(0);
            String st = String.valueOf(s.get("status"));
            if ("HELD".equals(st)) {
                items.add(item(WARN, "RUN_SET_HELD", "분석 세트 보류", "세트 #" + s.get("setId") + ": " + s.get("message"), "dashboard"));
            } else if ("FAILED".equals(st)) {
                items.add(item(WARN, "RUN_SET_FAILED", "분석 세트 실패", "세트 #" + s.get("setId") + ": " + s.get("message"), "dashboard"));
            }
        }
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String l : List.of(ERROR, WARN, INFO)) {
            counts.put(l, items.stream().filter(i -> l.equals(i.get("level"))).count());
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("level", counts.get(ERROR) > 0 ? ERROR : counts.get(WARN) > 0 ? WARN : OK);
        out.put("counts", counts);
        out.put("items", items);
        return out;
    }

    /** Dashboard (screen 6-1): system, baseline RUNs, counts, function units, latest set / probe and readiness. */
    public Map<String, Object> dashboard(String code) {
        Map<String, Object> sys = systems.get(code);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("system", sys);
        out.put("profile", profile(str(sys, "systemType")));
        MapSqlParameterSource c = new MapSqlParameterSource("c", code);
        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("sources", jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SOURCE WHERE SYSTEM_CODE = :c AND USE_YN = 'Y'", c, Long.class));
        counts.put("modules", jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c", c, Long.class));
        counts.put("runs", jdbc.queryForObject("SELECT COUNT(*) FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c", c, Long.class));
        counts.put("docs", jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_DOC WHERE SYSTEM_CODE = :c", c, Long.class));
        counts.put("confirmedFlows", jdbc.queryForObject("SELECT COUNT(*) FROM TB_USER_FLOW WHERE PROJECT_CODE = :c AND STATUS = 'CONFIRMED'", c,
                Long.class));
        out.put("counts", counts);
        Map<String, Object> units = new LinkedHashMap<>();
        for (Object id : new Object[] {sys.get("baseBeRunId"), sys.get("baseFeRunId")}) {
            Long runId = num(id);
            if (runId != null && !units.containsKey("#" + runId)) {
                Map<String, Long> byKind = new LinkedHashMap<>();
                jdbc.queryForList("SELECT UNIT_KIND, COUNT(*) AS N FROM TB_FUNC_UNIT WHERE RUN_ID = :r GROUP BY UNIT_KIND ORDER BY UNIT_KIND",
                        new MapSqlParameterSource("r", runId)).forEach(r -> byKind.put(str(r, "UNIT_KIND"), num(r, "N")));
                units.put("#" + runId, byKind);
            }
        }
        out.put("functionUnits", units);
        List<Map<String, Object>> sets = runSets.list(code, 3);
        out.put("runSets", sets);
        List<Map<String, Object>> p = probes.list(code, 1);
        out.put("latestProbe", p.isEmpty() ? null : p.get(0));
        out.put("recentRuns", systems.runs(code, 5));
        out.put("readiness", readiness(code));
        return out;
    }

    // ------------------------------------------------------------ helpers

    /** Missing roles for the type, or null: WEB_SSR FULL or BACKEND+FRONTEND, WEB_SPA BACKEND+FRONTEND, others BACKEND (or FULL). */
    static String missingRoles(String type, Set<String> roles) {
        boolean backend = roles.contains("BACKEND") || roles.contains("FULL");
        boolean screen = roles.contains("FRONTEND") || roles.contains("FULL");
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "WEB_SSR" -> backend && screen ? null : !backend && !screen ? "BACKEND·FRONTEND(또는 FULL) 없음" : !backend ? "BACKEND 없음" : "FRONTEND 없음";
            case "WEB_SPA" -> roles.contains("BACKEND") && roles.contains("FRONTEND") ? null
                    : !roles.contains("BACKEND") ? "BACKEND 없음" : "FRONTEND 없음";
            default -> backend ? null : "BACKEND 없음";
        };
    }

    private static Map<String, Object> profile(String type) {
        AnalysisProfile p = AnalysisProfile.of(type);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("systemType", type);
        m.put("needs", p.needs());
        m.put("unitKinds", p.unitKinds());
        m.put("testDefault", p.testDefault());
        return m;
    }

    static Map<String, Object> item(String level, String code, String title, String message, String tab) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("level", level);
        m.put("code", code);
        m.put("title", title);
        m.put("message", message);
        m.put("tab", tab);
        return m;
    }

    private Double stat(long runId, String key) {
        List<String> l = jdbc.queryForList("SELECT JSON_VALUE(STATS_JSON, '$." + key + "') FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r",
                new MapSqlParameterSource("r", runId), String.class);
        try {
            return l.isEmpty() || l.get(0) == null ? null : Double.valueOf(l.get(0));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Map<String, Object> row(String code) {
        Map<String, Object> r = first(jdbc.queryForList("SELECT * FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code)));
        if (r == null) {
            throw notFound("시스템 " + code + "을(를) 찾을 수 없습니다");
        }
        return r;
    }

    private static Map<String, Object> first(List<Map<String, Object>> l) {
        return l.isEmpty() ? null : l.get(0);
    }
}
