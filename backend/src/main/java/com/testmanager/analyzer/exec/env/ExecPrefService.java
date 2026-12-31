package com.testmanager.analyzer.exec.env;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * The test execution method chosen on the scenario screen (step5_autotest_design_plan 3.2, 6.1): a scenario default
 * plus optional per-TC overrides, each with a test environment. The choice is not part of the spec, so it can be
 * changed in any spec status, and the step4 tables are only read.
 * <ul>
 * <li>AUTO — Test Manager runs the steps and judges PASS/FAIL (API channel now; UI needs the browser runner)</li>
 * <li>ASSIST — Test Manager runs what it can and a tester confirms each step on screen</li>
 * <li>MANUAL — the tester runs it and records the result</li>
 * </ul>
 */
@Service
public class ExecPrefService {

    public static final List<String> MODES = List.of("AUTO", "ASSIST", "MANUAL");

    private final NamedParameterJdbcTemplate jdbc;
    private final TestEnvService envs;
    private final com.testmanager.analyzer.config.AnalyzerProperties props;

    public ExecPrefService(DataSource dataSource, TestEnvService envs, com.testmanager.analyzer.config.AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.envs = envs;
        this.props = props;
    }

    /** Default mode of a channel when nothing is chosen (UI: ASSIST without the browser runner). */
    static String defaultMode(String channel) {
        return defaultMode(channel, false);
    }

    /** With the browser runner (runner/ installed, Playwright on) UI is AUTO by default as well. */
    static String defaultMode(String channel, boolean browser) {
        return switch (channel == null ? "" : channel) {
            case "API" -> "AUTO";
            case "UI" -> browser ? "AUTO" : "ASSIST";
            default -> "MANUAL";
        };
    }

    /** True when the Playwright runner can drive UI steps (setting on and runner/ installed). */
    public boolean browserReady() {
        try {
            return props.getExec().getPlaywright().isEnabled()
                    && com.testmanager.analyzer.exec.engine.PlaywrightBridge.runnerDir(props.getExec().getPlaywright()) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** AUTO is possible only where a runner exists; returns null when allowed, else the reason. */
    static String autoBlocked(String channel) {
        return switch (channel == null ? "" : channel) {
            case "MQ", "BATCH", "UNIT" -> channel + " 채널은 자동 실행기가 없어 자동 실행할 수 없습니다";
            default -> null;
        };
    }

    public Map<String, Object> get(String scenarioId) {
        Map<String, Object> sc = scenario(scenarioId);
        String project = (String) sc.get("PROJECT_CODE");
        Map<String, Map<String, Object>> prefs = new LinkedHashMap<>();
        jdbc.queryForList("SELECT p.TARGET_TYPE, p.TARGET_ID, p.EXEC_MODE, p.ENV_ID, p.MOD_ID, p.MOD_DT FROM TB_TEST_EXEC_PREF p "
                + "WHERE (p.TARGET_TYPE = 'SCENARIO' AND p.TARGET_ID = :s) OR (p.TARGET_TYPE = 'TC' AND p.TARGET_ID IN "
                + "(SELECT TC_ID FROM TEST_CASE_SPEC WHERE SCENARIO_ID = :s))", new MapSqlParameterSource("s", scenarioId))
                .forEach(r -> prefs.put(r.get("TARGET_TYPE") + ":" + r.get("TARGET_ID"), r));
        List<Map<String, Object>> envList = envs.activeEnvs(project);
        Map<String, Object> sp = prefs.get("SCENARIO:" + scenarioId);
        String scMode = sp == null ? null : (String) sp.get("EXEC_MODE");
        Long scEnv = sp == null ? null : TestEnvService.num(sp.get("ENV_ID"));
        Long onlyEnv = envList.size() == 1 ? (Long) envList.get(0).get("envId") : null;
        boolean browser = browserReady();

        List<Map<String, Object>> cases = new ArrayList<>();
        int ready = 0;
        for (Map<String, Object> tc : jdbc.queryForList("SELECT TC_ID, TC_NO, TC_NAME, EXEC_CHANNEL, STATUS FROM TEST_CASE_SPEC "
                + "WHERE SCENARIO_ID = :s AND STATUS <> 'RETIRED' ORDER BY TC_NO", new MapSqlParameterSource("s", scenarioId))) {
            String tcId = (String) tc.get("TC_ID");
            String channel = (String) tc.get("EXEC_CHANNEL");
            Map<String, Object> tp = prefs.get("TC:" + tcId);
            String tcMode = tp == null ? null : (String) tp.get("EXEC_MODE");
            Long tcEnv = tp == null ? null : TestEnvService.num(tp.get("ENV_ID"));
            String mode = tcMode != null ? tcMode : scMode != null ? scMode : defaultMode(channel, browser);
            String source = tcMode != null ? "TC" : scMode != null ? "SCENARIO" : "DEFAULT";
            List<String> warnings = new ArrayList<>();
            if ("AUTO".equals(mode) && autoBlocked(channel) != null) {
                warnings.add(autoBlocked(channel) + " → 수동으로 진행");
                mode = "MANUAL";
            }
            if ("AUTO".equals(mode) && "UI".equals(channel) && !browser) {
                warnings.add("UI 자동 실행기(브라우저)가 설치되지 않음: 화면 단계는 HTTP 요청으로 대체 실행됩니다");
            }
            Long env = tcEnv != null ? tcEnv : scEnv != null ? scEnv : onlyEnv;
            if (!"MANUAL".equals(mode) && env == null) {
                warnings.add("테스트 환경이 선택되지 않았습니다");
            }
            if (!"MANUAL".equals(mode) && env != null && "API".equals(channel) && "N".equals(lastCheck(envList, env))) {
                warnings.add("선택한 환경의 마지막 연결 점검이 실패했습니다");
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tcId", tcId);
            m.put("tcNo", tc.get("TC_NO"));
            m.put("tcName", tc.get("TC_NAME"));
            m.put("execChannel", channel);
            m.put("status", tc.get("STATUS"));
            m.put("execMode", tcMode);
            m.put("envId", tcEnv);
            m.put("effectiveMode", mode);
            m.put("modeSource", source);
            m.put("effectiveEnvId", env);
            m.put("autoAllowed", autoBlocked(channel) == null);
            m.put("warnings", warnings);
            if (warnings.isEmpty() && env != null || "MANUAL".equals(mode)) {
                ready++;
            }
            cases.add(m);
        }
        Map<String, Object> scOut = new LinkedHashMap<>();
        scOut.put("scenarioId", scenarioId);
        scOut.put("projectCode", project);
        scOut.put("execMode", scMode);
        scOut.put("envId", scEnv);
        scOut.put("effectiveEnvId", scEnv != null ? scEnv : onlyEnv);
        scOut.put("modId", sp == null ? null : sp.get("MOD_ID"));
        scOut.put("modDt", sp == null ? null : sp.get("MOD_DT"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenario", scOut);
        out.put("cases", cases);
        out.put("envs", envList);
        out.put("readyCount", ready);
        out.put("browserReady", browser);
        out.put("defaultLabel", browser ? "채널별 기본 (API·UI 자동 · MQ/배치 수동)" : "채널별 기본 (API 자동 · UI 보조 · MQ/배치 수동)");
        out.put("modes", List.of(
                mode("AUTO", "자동", "Test Manager가 단계를 실행하고 PASS/FAIL을 판정"),
                mode("ASSIST", "보조", "실행 가능한 부분은 자동, 각 단계 결과는 담당자가 화면에서 확인"),
                mode("MANUAL", "수동", "담당자가 직접 수행하고 결과를 기록")));
        return out;
    }

    /** Scenario default; applyToCases drops the TC overrides so every TC follows it. */
    @Transactional
    public Map<String, Object> saveScenario(String scenarioId, Map<String, Object> body, String user) {
        Map<String, Object> sc = scenario(scenarioId);
        String project = (String) sc.get("PROJECT_CODE");
        String mode = mode(body);
        Long env = env(body, project);
        upsert("SCENARIO", scenarioId, project, mode, env, user);
        if (Boolean.TRUE.equals(body.get("applyToCases"))) {
            jdbc.update("DELETE FROM TB_TEST_EXEC_PREF WHERE TARGET_TYPE = 'TC' AND TARGET_ID IN "
                    + "(SELECT TC_ID FROM TEST_CASE_SPEC WHERE SCENARIO_ID = :s)", new MapSqlParameterSource("s", scenarioId));
        }
        return get(scenarioId);
    }

    /** One TC; execMode and envId null = follow the scenario. */
    @Transactional
    public Map<String, Object> saveCase(String tcId, Map<String, Object> body, String user) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT t.SCENARIO_ID, t.EXEC_CHANNEL, s.PROJECT_CODE FROM TEST_CASE_SPEC t "
                + "JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = t.SCENARIO_ID WHERE t.TC_ID = :t", new MapSqlParameterSource("t", tcId));
        if (r.isEmpty()) {
            throw new AnalyzerException(ErrorCode.TGEN_002, "TC 없음: " + tcId);
        }
        String project = (String) r.get(0).get("PROJECT_CODE");
        String channel = (String) r.get(0).get("EXEC_CHANNEL");
        String mode = mode(body);
        if ("AUTO".equals(mode) && autoBlocked(channel) != null) {
            throw new AnalyzerException(ErrorCode.API_001, autoBlocked(channel));
        }
        Long env = env(body, project);
        if (mode == null && env == null) {
            jdbc.update("DELETE FROM TB_TEST_EXEC_PREF WHERE TARGET_TYPE = 'TC' AND TARGET_ID = :t", new MapSqlParameterSource("t", tcId));
        } else {
            upsert("TC", tcId, project, mode, env, user);
        }
        return get((String) r.get(0).get("SCENARIO_ID"));
    }

    private void upsert(String type, String id, String project, String mode, Long env, String user) {
        jdbc.update("MERGE INTO TB_TEST_EXEC_PREF p USING (SELECT :type T, :id I FROM DUAL) n ON (p.TARGET_TYPE = n.T AND p.TARGET_ID = n.I) "
                + "WHEN MATCHED THEN UPDATE SET p.EXEC_MODE = :mode, p.ENV_ID = :env, p.PROJECT_CODE = :p, p.MOD_ID = :u, p.MOD_DT = SYSTIMESTAMP "
                + "WHEN NOT MATCHED THEN INSERT (TARGET_TYPE, TARGET_ID, PROJECT_CODE, EXEC_MODE, ENV_ID, MOD_ID) VALUES (n.T, n.I, :p, :mode, :env, :u)",
                new MapSqlParameterSource("type", type).addValue("id", id).addValue("p", project).addValue("mode", mode)
                        .addValue("env", env).addValue("u", user));
    }

    private Map<String, Object> scenario(String scenarioId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT SCENARIO_ID, PROJECT_CODE, STATUS FROM TEST_SCENARIO_MASTER WHERE SCENARIO_ID = :s",
                new MapSqlParameterSource("s", scenarioId));
        if (r.isEmpty()) {
            throw new AnalyzerException(ErrorCode.TGEN_002, "시나리오 없음: " + scenarioId);
        }
        return r.get(0);
    }

    private static String mode(Map<String, Object> b) {
        Object o = b.get("execMode");
        if (o == null || String.valueOf(o).isBlank()) {
            return null;
        }
        String m = String.valueOf(o).strip().toUpperCase(Locale.ROOT);
        if (!MODES.contains(m)) {
            throw new AnalyzerException(ErrorCode.API_001, "실행 방법은 AUTO · ASSIST · MANUAL");
        }
        return m;
    }

    private Long env(Map<String, Object> b, String project) {
        Object o = b.get("envId");
        if (o == null || String.valueOf(o).isBlank()) {
            return null;
        }
        long id;
        try {
            id = o instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(o).strip());
        } catch (NumberFormatException e) {
            throw new AnalyzerException(ErrorCode.API_001, "envId는 숫자");
        }
        if (envs.activeEnv(id, project) == null) {
            throw new AnalyzerException(ErrorCode.API_001, "이 프로젝트(" + project + ")의 사용 중인 테스트 환경이 아닙니다: " + id);
        }
        return id;
    }

    private static String lastCheck(List<Map<String, Object>> envList, Long env) {
        return envList.stream().filter(e -> env.equals(e.get("envId"))).map(e -> (String) e.get("lastCheckOk")).findFirst().orElse(null);
    }

    private static Map<String, Object> mode(String code, String label, String desc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", code);
        m.put("label", label);
        m.put("description", desc);
        return m;
    }
}
