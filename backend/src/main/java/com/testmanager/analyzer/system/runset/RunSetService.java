package com.testmanager.analyzer.system.runset;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.AnalysisRunService;
import com.testmanager.analyzer.run.RunFinishedEvent;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.system.TargetSystemService;

/**
 * Analysis sets (system_info_manager 6.3, TB_SYS_RUN_SET): the profile's steps run one after another on the RUN
 * queue. When a RUN finishes the set creates the next one (a screen RUN linked to the backend RUN of its step); a
 * failed RUN stops the set. With "promote" the finished set becomes the system's baseline, unless the screen mapping
 * or the backend flows dropped by more than {@value #DROP_LIMIT_PERCENT}% against the current baseline: then the set
 * is HELD and waits for a person to confirm.
 */
@Service
public class RunSetService {

    private static final Logger log = LoggerFactory.getLogger(RunSetService.class);
    static final int DROP_LIMIT_PERCENT = 10;

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalysisRunService runs;
    private final TargetSystemService systems;

    public RunSetService(DataSource dataSource, AnalysisRunService runs, TargetSystemService systems) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.runs = runs;
        this.systems = systems;
    }

    // ------------------------------------------------------------ plan / start

    /** Steps the set would run: every active analyzable source unit, or the chosen ones (sourceIds). */
    public Map<String, Object> plan(String code, List<Long> sourceIds) {
        Map<String, Object> sys = system(code);
        AnalysisProfile profile = AnalysisProfile.of((String) sys.get("SYSTEM_TYPE"));
        List<AnalysisProfile.Unit> units = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT SOURCE_ID, SOURCE_NAME, SOURCE_ROLE, LINK_SOURCE_ID FROM TB_SYS_SOURCE "
                + "WHERE SYSTEM_CODE = :c AND USE_YN = 'Y' ORDER BY SORT_NO, SOURCE_ID", new MapSqlParameterSource("c", code))) {
            long id = ((Number) r.get("SOURCE_ID")).longValue();
            if (sourceIds == null || sourceIds.isEmpty() || sourceIds.contains(id)) {
                Object link = r.get("LINK_SOURCE_ID");
                units.add(new AnalysisProfile.Unit(id, (String) r.get("SOURCE_NAME"), (String) r.get("SOURCE_ROLE"),
                        link == null ? null : ((Number) link).longValue()));
            }
        }
        List<AnalysisProfile.Step> steps = profile.plan(units);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("systemType", profile.systemType());
        out.put("needs", profile.needs());
        out.put("unitKinds", profile.unitKinds());
        out.put("steps", steps.stream().map(RunSetService::stepView).toList());
        if (steps.isEmpty()) {
            out.put("message", "실행할 소스 단위가 없습니다 (BACKEND·FRONTEND·FULL 역할, 사용 중)");
        }
        return out;
    }

    public synchronized Map<String, Object> start(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        List<Long> ids = ids(body.get("sourceIds"));
        boolean promote = Boolean.TRUE.equals(body.get("promote")) || "Y".equals(body.get("promote"));
        String ai = body.get("ai") == null ? null : String.valueOf(body.get("ai"));
        if (ai != null && !ai.matches("AUTO|ON|OFF")) {
            throw SysValues.bad("ai는 AUTO / ON / OFF 중 하나입니다");
        }
        Integer busy = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_RUN_SET WHERE SYSTEM_CODE = :c AND STATUS IN ('QUEUED', 'RUNNING')",
                new MapSqlParameterSource("c", code), Integer.class);
        if (busy != null && busy > 0) {
            throw SysValues.bad("이 시스템의 분석 세트가 이미 실행 중입니다");
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> steps = new ArrayList<>((List<Map<String, Object>>) plan(code, ids).get("steps"));
        if (steps.isEmpty()) {
            throw SysValues.bad("실행할 소스 단위가 없습니다 (BACKEND·FRONTEND·FULL 역할, 사용 중)");
        }
        for (Map<String, Object> s : steps) {
            s.put("status", "WAITING");
            if (ai != null) {
                s.put("ai", ai);
            }
        }
        MapSqlParameterSource p = new MapSqlParameterSource("c", code).addValue("p", JsonUtil.toJson(steps)).addValue("y", promote ? "Y" : "N")
                .addValue("u", u);
        jdbc.update("INSERT INTO TB_SYS_RUN_SET (SYSTEM_CODE, STATUS, PLAN_JSON, CURRENT_STEP, PROMOTE_YN, REQUESTED_BY) "
                + "VALUES (:c, 'QUEUED', JSON(:p), 0, :y, :u)", p);
        long setId = jdbc.queryForObject("SELECT MAX(SET_ID) FROM TB_SYS_RUN_SET WHERE SYSTEM_CODE = :c AND REQUESTED_BY = :u", p, Long.class);
        launch(setId, code, steps, 0, u);
        return get(setId);
    }

    /** Creates the RUN of a step; a refusal (queue full, unit disabled) fails the set. */
    private void launch(long setId, String code, List<Map<String, Object>> steps, int index, String user) {
        Map<String, Object> s = steps.get(index);
        Long linked = null;
        if (s.get("linkTo") instanceof Number n) {
            Object r = steps.get(n.intValue()).get("runId");
            linked = r instanceof Number rn ? rn.longValue() : null;
        }
        try {
            RunRecord run = runs.create(new RunCreateRequest(code, null, null, null, null, null, null, "API", (String) s.get("kind"), linked,
                    (String) s.get("ai"), ((Number) s.get("sourceId")).longValue()), user);
            s.put("runId", run.getRunId());
            s.put("status", "RUNNING");
            save(setId, "RUNNING", steps, index, null, false);
        } catch (RuntimeException e) {
            s.put("status", "FAILED");
            save(setId, "FAILED", steps, index, "단계 " + (index + 1) + " (" + s.get("sourceName") + ") RUN을 만들지 못했습니다: "
                    + Texts.cut(e.getMessage(), 500), true);
        }
    }

    // ------------------------------------------------------------ progress

    /** Next step when the step's RUN completed; the set stops when it failed. */
    @EventListener
    @Order(200)
    public synchronized void onRunFinished(RunFinishedEvent e) {
        for (Map<String, Object> set : jdbc.queryForList("SELECT SET_ID, SYSTEM_CODE, CURRENT_STEP, PROMOTE_YN, REQUESTED_BY, "
                + "JSON_SERIALIZE(PLAN_JSON RETURNING CLOB) AS PLAN_TEXT FROM TB_SYS_RUN_SET WHERE STATUS = 'RUNNING'", new MapSqlParameterSource())) {
            List<Map<String, Object>> steps = steps(set);
            int cur = ((Number) set.get("CURRENT_STEP")).intValue();
            if (cur >= steps.size() || !(steps.get(cur).get("runId") instanceof Number r) || r.longValue() != e.runId()) {
                continue;
            }
            long setId = ((Number) set.get("SET_ID")).longValue();
            String code = (String) set.get("SYSTEM_CODE");
            Map<String, Object> run = jdbc.queryForMap("SELECT STATUS, ERROR_MESSAGE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r",
                    new MapSqlParameterSource("r", e.runId()));
            String status = (String) run.get("STATUS");
            steps.get(cur).put("status", status);
            if (!"COMPLETED".equals(status)) {
                save(setId, "FAILED", steps, cur, "단계 " + (cur + 1) + " RUN #" + e.runId() + " " + status
                        + (run.get("ERROR_MESSAGE") == null ? "" : ": " + Texts.cut(String.valueOf(run.get("ERROR_MESSAGE")), 500)), true);
                return;
            }
            if (cur + 1 < steps.size()) {
                launch(setId, code, steps, cur + 1, (String) set.get("REQUESTED_BY"));
                return;
            }
            finish(setId, code, steps, "Y".equals(set.get("PROMOTE_YN")), (String) set.get("REQUESTED_BY"), false);
            return;
        }
    }

    /** All steps done: set the baseline (promote) unless the metrics dropped; force skips the check. */
    private void finish(long setId, String code, List<Map<String, Object>> steps, boolean promote, String user, boolean force) {
        int last = steps.size() - 1;
        if (!promote) {
            save(setId, "COMPLETED", steps, last, "완료 (기준 RUN은 바꾸지 않음)", true);
            return;
        }
        Long be = baseRun(steps, "baseBe");
        Long fe = baseRun(steps, "baseFe");
        if (!force) {
            String drop = drop(code, be, fe);
            if (drop != null) {
                save(setId, "HELD", steps, last, "기준 RUN 지정 보류: " + drop + " - 확인 후 [기준으로 지정]을 누르세요", true);
                return;
            }
        }
        Map<String, Object> sys = system(code);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("beRunId", be != null ? be : sys.get("BASE_BE_RUN_ID"));
        body.put("feRunId", fe != null ? fe : sys.get("BASE_FE_RUN_ID"));
        try {
            systems.baseline(code, body, user);
            save(setId, "COMPLETED", steps, last, "완료 - 기준 RUN 지정: BE " + label(body.get("beRunId")) + " · FE " + label(body.get("feRunId")), true);
        } catch (RuntimeException ex) {
            save(setId, "HELD", steps, last, "기준 RUN 지정 실패: " + Texts.cut(ex.getMessage(), 500), true);
        }
    }

    /** A HELD set: the person confirms the baseline. */
    public synchronized Map<String, Object> promote(long setId, String user) {
        SysValues.requireUser(user);
        Map<String, Object> set = row(setId);
        if (!"HELD".equals(set.get("STATUS"))) {
            throw SysValues.bad("보류(HELD) 상태의 세트만 기준으로 지정할 수 있습니다");
        }
        finish(setId, (String) set.get("SYSTEM_CODE"), steps(set), true, SysValues.requireUser(user), true);
        return get(setId);
    }

    /** Stops the set (the running RUN finishes, no further step starts). */
    public synchronized Map<String, Object> cancel(long setId, String user) {
        SysValues.requireUser(user);
        Map<String, Object> set = row(setId);
        if (!List.of("QUEUED", "RUNNING").contains(set.get("STATUS"))) {
            throw SysValues.bad("실행 중인 세트가 아닙니다");
        }
        jdbc.update("UPDATE TB_SYS_RUN_SET SET STATUS = 'CANCELLED', MESSAGE = :m, FINISHED_AT = SYSTIMESTAMP WHERE SET_ID = :id",
                new MapSqlParameterSource("id", setId).addValue("m", "중지 (" + user + "): 진행 중인 RUN은 끝까지 실행되고 다음 단계는 시작하지 않습니다"));
        return get(setId);
    }

    /** Sets left running by a previous server process cannot continue (their RUNs were marked FAILED). */
    @EventListener(ApplicationReadyEvent.class)
    @Order(300)
    public void failInterrupted() {
        try {
            int n = jdbc.update("UPDATE TB_SYS_RUN_SET SET STATUS = 'FAILED', MESSAGE = '서버 재시작으로 중단되었습니다', FINISHED_AT = SYSTIMESTAMP "
                    + "WHERE STATUS IN ('QUEUED', 'RUNNING')", new MapSqlParameterSource());
            if (n > 0) {
                log.warn("{} interrupted analysis set(s) marked FAILED", n);
            }
        } catch (RuntimeException e) {
            log.warn("analysis sets not checked: {}", e.toString());
        }
    }

    // ------------------------------------------------------------ read

    public Map<String, Object> get(long setId) {
        return view(row(setId));
    }

    public List<Map<String, Object>> list(String code, int size) {
        system(code);
        return jdbc.queryForList("SELECT S.*, JSON_SERIALIZE(S.PLAN_JSON RETURNING CLOB) AS PLAN_TEXT FROM TB_SYS_RUN_SET S "
                + "WHERE S.SYSTEM_CODE = :c ORDER BY S.SET_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("c", code).addValue("n", Math.max(1, Math.min(size, 100)))).stream().map(this::view).toList();
    }

    private Map<String, Object> view(Map<String, Object> r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("setId", ((Number) r.get("SET_ID")).longValue());
        m.put("systemCode", r.get("SYSTEM_CODE"));
        m.put("status", r.get("STATUS"));
        m.put("currentStep", r.get("CURRENT_STEP") == null ? null : ((Number) r.get("CURRENT_STEP")).intValue());
        m.put("promote", "Y".equals(r.get("PROMOTE_YN")));
        m.put("message", r.get("MESSAGE"));
        m.put("requestedBy", r.get("REQUESTED_BY"));
        m.put("createdAt", r.get("CREATED_AT") == null ? null : r.get("CREATED_AT").toString());
        m.put("finishedAt", r.get("FINISHED_AT") == null ? null : r.get("FINISHED_AT").toString());
        List<Map<String, Object>> steps = steps(r);
        for (Map<String, Object> s : steps) {
            if (s.get("runId") instanceof Number n) {
                jdbc.query("SELECT STATUS, CURRENT_STAGE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", new MapSqlParameterSource("r", n.longValue()),
                        rs -> {
                            s.put("runStatus", rs.getString(1));
                            s.put("runStage", rs.getString(2));
                        });
            }
        }
        m.put("steps", steps);
        return m;
    }

    private Map<String, Object> row(long setId) {
        List<Map<String, Object>> l = jdbc.queryForList("SELECT S.*, JSON_SERIALIZE(S.PLAN_JSON RETURNING CLOB) AS PLAN_TEXT FROM TB_SYS_RUN_SET S "
                + "WHERE S.SET_ID = :id", new MapSqlParameterSource("id", setId));
        if (l.isEmpty()) {
            throw SysValues.notFound("분석 세트가 없습니다: " + setId);
        }
        return l.get(0);
    }

    // ------------------------------------------------------------ helpers

    private void save(long setId, String status, List<Map<String, Object>> steps, int current, String message, boolean finished) {
        jdbc.update("UPDATE TB_SYS_RUN_SET SET STATUS = :s, PLAN_JSON = JSON(:p), CURRENT_STEP = :c, MESSAGE = NVL(:m, MESSAGE)"
                + (finished ? ", FINISHED_AT = SYSTIMESTAMP" : "") + " WHERE SET_ID = :id",
                new MapSqlParameterSource("id", setId).addValue("s", status).addValue("p", JsonUtil.toJson(steps)).addValue("c", current)
                        .addValue("m", message == null ? null : Texts.cut(message, 2000)));
        if (finished) {
            log.info("analysis set {} {}: {}", setId, status, message);
        }
    }

    /** "흐름 4684 → 3000 (-36%)" when the new baseline candidate has clearly fewer results than the current baseline. */
    private String drop(String code, Long be, Long fe) {
        Map<String, Object> sys = system(code);
        List<String> out = new ArrayList<>();
        if (be != null && sys.get("BASE_BE_RUN_ID") instanceof Number old) {
            compare(out, "백엔드 흐름", stat(old.longValue(), "flows"), stat(be, "flows"));
        }
        if (fe != null && sys.get("BASE_FE_RUN_ID") instanceof Number old) {
            compare(out, "메뉴-화면 매핑", stat(old.longValue(), "feMenuScreens"), stat(fe, "feMenuScreens"));
        }
        return out.isEmpty() ? null : String.join(", ", out);
    }

    static void compare(List<String> out, String label, Long before, Long after) {
        if (before == null || after == null || before <= 0) {
            return;
        }
        long pct = Math.round((after - before) * 100.0 / before);
        if (pct < -DROP_LIMIT_PERCENT) {
            out.add(label + " " + before + " → " + after + " (" + pct + "%)");
        }
    }

    private Long stat(long runId, String key) {
        List<String> l = jdbc.queryForList("SELECT JSON_VALUE(STATS_JSON, '$." + key + "') FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r",
                new MapSqlParameterSource("r", runId), String.class);
        try {
            return l.isEmpty() || l.get(0) == null ? null : Long.parseLong(l.get(0));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long baseRun(List<Map<String, Object>> steps, String flag) {
        for (Map<String, Object> s : steps) {
            if (Boolean.TRUE.equals(s.get(flag)) && s.get("runId") instanceof Number n) {
                return n.longValue();
            }
        }
        return null;
    }

    private static String label(Object runId) {
        return runId == null ? "없음" : "#" + runId;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> steps(Map<String, Object> set) {
        Object text = set.get("PLAN_TEXT");
        String json = text instanceof java.sql.Clob c ? clob(c) : String.valueOf(text);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : JsonUtil.toList(json)) {
            out.add(new LinkedHashMap<>((Map<String, Object>) o));
        }
        return out;
    }

    private static String clob(java.sql.Clob c) {
        try {
            return c.getSubString(1, (int) c.length());
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<String, Object> stepView(AnalysisProfile.Step s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("index", s.index());
        m.put("sourceId", s.sourceId());
        m.put("sourceName", s.sourceName());
        m.put("kind", s.kind());
        m.put("linkTo", s.linkTo());
        m.put("baseBe", s.baseBe());
        m.put("baseFe", s.baseFe());
        return m;
    }

    private Map<String, Object> system(String code) {
        SysValues.requireCode(code);
        List<Map<String, Object>> l = jdbc.queryForList("SELECT SYSTEM_CODE, SYSTEM_TYPE, BASE_BE_RUN_ID, BASE_FE_RUN_ID FROM TB_SYS_SYSTEM "
                + "WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code));
        if (l.isEmpty()) {
            throw SysValues.notFound("시스템이 없습니다: " + code);
        }
        return l.get(0);
    }

    private static List<Long> ids(Object o) {
        List<Long> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            for (Object x : l) {
                try {
                    out.add(Long.parseLong(String.valueOf(x)));
                } catch (NumberFormatException e) {
                    throw SysValues.bad("sourceIds는 숫자 목록입니다");
                }
            }
        }
        return out;
    }
}
