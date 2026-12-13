package com.testmanager.analyzer.system;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Systems under analysis (system_info_manager 4.2 TB_SYS_SYSTEM, 4.4 API). SYSTEM_CODE is the PROJECT_CODE the
 * other tables already carry, so nothing else changes when a system is registered. Deleting only sets USE_YN=N:
 * analysis results are never removed from here.
 */
@Service
public class TargetSystemService {

    static final List<String> TYPES = List.of("WEB_SSR", "WEB_SPA", "API", "BATCH", "MIXED", "EAI", "FEP", "INTERFACE");
    static final List<String> STATUSES = List.of("ACTIVE", "HOLD", "CLOSED");
    static final List<String> FRAMEWORKS = List.of("SPRING_MVC", "EGOV", "SPRING_BOOT", "OTHER");
    static final List<String> UI_TECHS = List.of("JSP_TILES", "JSP", "REACT", "VUE", "OTHER", "NONE");
    static final List<String> PERSISTENCES = List.of("MYBATIS", "JPA", "JDBC", "OTHER");
    static final List<String> DB_KINDS = List.of("ORACLE", "MYSQL", "POSTGRESQL", "MSSQL", "OTHER");
    static final List<String> LANGUAGE_LEVELS = List.of("JAVA_8", "JAVA_11", "JAVA_17", "JAVA_21");

    /** Source roles each system type needs (guidance only in phase 1, design 4.5.2 ②). */
    static final Map<String, String> ROLE_GUIDE = Map.of(
            "EAI", "BACKEND만 있으면 됩니다 (화면 없음 — 화면 미적용 흐름만 작성)",
            "FEP", "BACKEND만 있으면 됩니다 (화면 없음 — 화면 미적용 흐름만 작성)",
            "INTERFACE", "BACKEND만 있으면 됩니다 (화면 없음 — 화면 미적용 흐름만 작성)",
            "WEB_SSR", "BACKEND와 FRONTEND(또는 FULL)가 필요합니다",
            "WEB_SPA", "BACKEND와 FRONTEND가 필요합니다",
            "API", "BACKEND만 있으면 됩니다 (FRONTEND 불필요)",
            "BATCH", "BACKEND만 있으면 됩니다 (FRONTEND 불필요)",
            "MIXED", "BACKEND가 필요하고, 화면이 있으면 FRONTEND(또는 FULL)를 추가합니다");

    private static final String RUN_COLS = "R.RUN_ID, R.PROJECT_CODE, R.SOURCE_KIND, R.STATUS, R.VCS_TYPE, R.SOURCE_PATH, "
            + "R.REPO_URL, R.BRANCH, R.LINKED_RUN_ID, R.SOURCE_ID, R.CREATED_AT, R.FINISHED_AT, S.SOURCE_NAME, R.SETTINGS_HASH";

    private final NamedParameterJdbcTemplate jdbc;

    public TargetSystemService(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    // ------------------------------------------------------------ read

    public Map<String, Object> list(boolean includeUnused, String status) {
        StringBuilder sql = new StringBuilder("SELECT S.*, JSON_SERIALIZE(S.SCOPE_JSON RETURNING VARCHAR2(4000)) AS SCOPE_TEXT, "
                + "(SELECT COUNT(*) FROM TB_SYS_SOURCE X WHERE X.SYSTEM_CODE = S.SYSTEM_CODE AND X.USE_YN = 'Y') AS SOURCE_COUNT, "
                + "(SELECT COUNT(*) FROM TB_SYS_MODULE M WHERE M.SYSTEM_CODE = S.SYSTEM_CODE) AS MODULE_COUNT, "
                + "(SELECT COUNT(*) FROM TB_TEST_ENV E WHERE E.PROJECT_CODE = S.SYSTEM_CODE AND E.USE_YN = 'Y') AS ENV_COUNT, "
                + "(SELECT COUNT(*) FROM TB_ANALYSIS_RUN R WHERE R.PROJECT_CODE = S.SYSTEM_CODE) AS RUN_COUNT "
                + "FROM TB_SYS_SYSTEM S WHERE 1 = 1");
        MapSqlParameterSource p = new MapSqlParameterSource();
        if (!includeUnused) {
            sql.append(" AND S.USE_YN = 'Y'");
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND S.STATUS = :status");
            p.addValue("status", status.strip().toUpperCase(java.util.Locale.ROOT));
        }
        sql.append(" ORDER BY S.USE_YN DESC, S.SYSTEM_NAME, S.SYSTEM_CODE");
        List<Map<String, Object>> systems = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList(sql.toString(), p)) {
            Map<String, Object> v = view(r);
            v.put("sourceCount", num(r, "SOURCE_COUNT"));
            v.put("moduleCount", num(r, "MODULE_COUNT"));
            v.put("envCount", num(r, "ENV_COUNT"));
            v.put("runCount", num(r, "RUN_COUNT"));
            systems.add(v);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systems", systems);
        out.put("codes", codes());
        return out;
    }

    /** One system with its baseline RUNs and the test environments of the same code. */
    public Map<String, Object> get(String code) {
        Map<String, Object> v = view(row(code));
        v.put("baseBeRun", runSummary(num(v.get("baseBeRunId"))));
        v.put("baseFeRun", runSummary(num(v.get("baseFeRunId"))));
        v.put("envs", envs(code, num(v.get("defaultEnvId"))));
        v.put("roleGuide", ROLE_GUIDE.get(str(v, "systemType")));
        v.put("hasScreens", com.testmanager.analyzer.system.runset.AnalysisProfile.hasScreens(str(v, "systemType")));
        v.put("baselineWarning", baselineWarning(v));
        return v;
    }

    /** RUNs of the system with the source unit name (same rows as GET /runs?projectCode=). */
    public List<Map<String, Object>> runs(String code, int limit) {
        row(code);
        return jdbc.queryForList("SELECT " + RUN_COLS + " FROM TB_ANALYSIS_RUN R LEFT JOIN TB_SYS_SOURCE S ON S.SOURCE_ID = R.SOURCE_ID "
                        + "WHERE R.PROJECT_CODE = :c ORDER BY R.RUN_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("c", code).addValue("n", Math.max(1, Math.min(limit, 500))))
                .stream().map(TargetSystemService::runView).toList();
    }

    /** Code lists for the screen (select options). */
    public static Map<String, Object> codes() {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("systemTypes", TYPES);
        c.put("statuses", STATUSES);
        c.put("frameworks", FRAMEWORKS);
        c.put("uiTechs", UI_TECHS);
        c.put("persistences", PERSISTENCES);
        c.put("dbKinds", DB_KINDS);
        c.put("languageLevels", LANGUAGE_LEVELS);
        c.put("sourceRoles", SystemSourceService.ROLES);
        c.put("vcsTypes", SystemSourceService.VCS_TYPES);
        c.put("roleGuide", ROLE_GUIDE);
        return c;
    }

    // ------------------------------------------------------------ write

    @Transactional
    public Map<String, Object> create(Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        String code = SysValues.requireCode(SysValues.required(body, "systemCode", 50, "시스템 코드"));
        if (exists(code)) {
            throw new AnalyzerException(ErrorCode.API_002, "이미 등록된 시스템 코드입니다: " + code);
        }
        Map<String, Object> v = values(body, null);
        MapSqlParameterSource p = params(v).addValue("code", code).addValue("user", u);
        jdbc.update("INSERT INTO TB_SYS_SYSTEM (SYSTEM_CODE, SYSTEM_NAME, DESCRIPTION, SYSTEM_TYPE, STATUS, OWNER_ID, BIZ_OWNER, "
                + "FRAMEWORK, UI_TECH, PERSISTENCE, DB_KIND, LANGUAGE_LEVEL, SOURCE_CHARSET, USE_YN, REG_ID) VALUES (:code, :systemName, "
                + ":description, :systemType, :status, :ownerId, :bizOwner, :framework, :uiTech, :persistence, :dbKind, :languageLevel, "
                + ":sourceCharset, 'Y', :user)", p);
        return get(code);
    }

    @Transactional
    public Map<String, Object> update(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> cur = view(row(code));
        Object newCode = body.get("systemCode");
        if (newCode != null && !newCode.toString().isBlank() && !code.equals(newCode.toString().strip())) {
            throw bad("시스템 코드는 등록 후 바꿀 수 없습니다");
        }
        Map<String, Object> v = values(body, cur);
        Long envId = SysValues.id(body, "defaultEnvId");
        if (body.containsKey("defaultEnvId") && envId != null) {
            checkEnv(code, envId);
        }
        MapSqlParameterSource p = params(v).addValue("code", code).addValue("user", u)
                .addValue("useYn", SysValues.yn(body, "useYn", str(cur, "useYn")))
                .addValue("envId", body.containsKey("defaultEnvId") ? envId : num(cur.get("defaultEnvId")));
        jdbc.update("UPDATE TB_SYS_SYSTEM SET SYSTEM_NAME = :systemName, DESCRIPTION = :description, SYSTEM_TYPE = :systemType, "
                + "STATUS = :status, OWNER_ID = :ownerId, BIZ_OWNER = :bizOwner, FRAMEWORK = :framework, UI_TECH = :uiTech, "
                + "PERSISTENCE = :persistence, DB_KIND = :dbKind, LANGUAGE_LEVEL = :languageLevel, SOURCE_CHARSET = :sourceCharset, "
                + "USE_YN = :useYn, DEFAULT_ENV_ID = :envId, MOD_ID = :user, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :code", p);
        return get(code);
    }

    /** Logical delete (USE_YN=N). Analysis results and test data stay. */
    @Transactional
    public Map<String, Object> delete(String code, String user) {
        String u = SysValues.requireUser(user);
        row(code);
        jdbc.update("UPDATE TB_SYS_SYSTEM SET USE_YN = 'N', MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c",
                new MapSqlParameterSource("c", code).addValue("u", u));
        return Map.of("systemCode", code, "useYn", "N");
    }

    /**
     * Sets the baseline backend / frontend RUN {"beRunId":56,"feRunId":60}. Only completed RUNs of the same system
     * with a fitting kind are accepted; a frontend RUN not linked to the backend baseline is saved with a warning.
     */
    @Transactional
    public Map<String, Object> baseline(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        row(code);
        Long be = SysValues.id(body, "beRunId");
        Long fe = SysValues.id(body, "feRunId");
        if (be != null) {
            String err = baselineError(code, "BE", runRow(be));
            if (err != null) {
                throw bad(err);
            }
        }
        if (fe != null) {
            String err = baselineError(code, "FE", runRow(fe));
            if (err != null) {
                throw bad(err);
            }
        }
        jdbc.update("UPDATE TB_SYS_SYSTEM SET BASE_BE_RUN_ID = :be, BASE_FE_RUN_ID = :fe, MOD_ID = :u, MOD_DT = SYSTIMESTAMP "
                + "WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code).addValue("u", u).addValue("be", be).addValue("fe", fe));
        return get(code);
    }

    // ------------------------------------------------------------ validation (no DB, unit tested)

    /** Validated column values of a create / update body; cur (update) supplies the values the body leaves out. */
    static Map<String, Object> values(Map<String, Object> body, Map<String, Object> cur) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("systemName", pick(body, cur, "systemName", () -> SysValues.required(body, "systemName", 200, "시스템명")));
        v.put("description", pick(body, cur, "description", () -> SysValues.text(body, "description", 2000, "시스템 설명")));
        v.put("systemType", orDefault(pick(body, cur, "systemType", () -> SysValues.oneOf(body, "systemType", TYPES, "시스템 유형")), "WEB_SSR"));
        v.put("status", orDefault(pick(body, cur, "status", () -> SysValues.oneOf(body, "status", STATUSES, "상태")), "ACTIVE"));
        v.put("ownerId", pick(body, cur, "ownerId", () -> SysValues.text(body, "ownerId", 100, "관리 담당자")));
        v.put("bizOwner", pick(body, cur, "bizOwner", () -> SysValues.text(body, "bizOwner", 200, "업무 담당")));
        v.put("framework", pick(body, cur, "framework", () -> SysValues.oneOf(body, "framework", FRAMEWORKS, "프레임워크")));
        v.put("uiTech", pick(body, cur, "uiTech", () -> SysValues.oneOf(body, "uiTech", UI_TECHS, "화면 기술")));
        v.put("persistence", pick(body, cur, "persistence", () -> SysValues.oneOf(body, "persistence", PERSISTENCES, "영속성")));
        v.put("dbKind", pick(body, cur, "dbKind", () -> SysValues.oneOf(body, "dbKind", DB_KINDS, "DB")));
        v.put("languageLevel", pick(body, cur, "languageLevel", () -> SysValues.oneOf(body, "languageLevel", LANGUAGE_LEVELS, "Java 버전")));
        v.put("sourceCharset", pick(body, cur, "sourceCharset", () -> SystemSourceService.charset(SysValues.text(body, "sourceCharset", 30, "문자셋"))));
        return v;
    }

    /**
     * Why a RUN cannot be the baseline of the given side (BE / FE) of the system; null when it can. A FULL RUN may be
     * either side since it holds Java and screens.
     */
    static String baselineError(String code, String side, Map<String, Object> run) {
        if (run == null) {
            return "RUN을 찾을 수 없습니다";
        }
        String id = "RUN #" + num(run, "RUN_ID");
        if (!code.equals(str(run, "PROJECT_CODE"))) {
            return id + "은(는) 다른 시스템(" + str(run, "PROJECT_CODE") + ")의 RUN입니다";
        }
        if (!"COMPLETED".equals(str(run, "STATUS"))) {
            return id + "이(가) 완료되지 않았습니다 (" + str(run, "STATUS") + ")";
        }
        String kind = str(run, "SOURCE_KIND") == null ? "BACKEND" : str(run, "SOURCE_KIND");
        boolean ok = "BE".equals(side) ? !"FRONTEND".equals(kind) : !"BACKEND".equals(kind);
        if (!ok) {
            return id + "(" + kind + ")은(는) " + ("BE".equals(side) ? "백엔드" : "화면") + " 기준 RUN이 될 수 없습니다";
        }
        return null;
    }

    /** Warning when the frontend baseline is not linked to the backend baseline (design 4.5.4). */
    static String baselineWarning(Map<String, Object> sys) {
        @SuppressWarnings("unchecked")
        Map<String, Object> be = (Map<String, Object>) sys.get("baseBeRun");
        @SuppressWarnings("unchecked")
        Map<String, Object> fe = (Map<String, Object>) sys.get("baseFeRun");
        if (fe == null) {
            return null;
        }
        if ("FULL".equals(fe.get("sourceKind"))) {
            return be != null && !fe.get("runId").equals(be.get("runId"))
                    ? "화면 기준 RUN(FULL #" + fe.get("runId") + ")이 백엔드 기준 RUN과 다릅니다" : null;
        }
        Object linked = fe.get("linkedRunId");
        if (linked == null) {
            return "화면 기준 RUN #" + fe.get("runId") + "은(는) 백엔드 RUN과 연결되지 않아 메뉴-화면 매핑이 없습니다";
        }
        if (be != null && !linked.equals(be.get("runId"))) {
            return "화면 기준 RUN #" + fe.get("runId") + "은(는) 백엔드 RUN #" + linked + "과 연결되어 있습니다 (기준 백엔드 RUN #"
                    + be.get("runId") + "과 다름)";
        }
        return null;
    }

    // ------------------------------------------------------------ helpers

    boolean exists(String code) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c",
                new MapSqlParameterSource("c", code), Integer.class);
        return n != null && n > 0;
    }

    Map<String, Object> row(String code) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT S.*, JSON_SERIALIZE(S.SCOPE_JSON RETURNING VARCHAR2(4000)) AS SCOPE_TEXT "
                + "FROM TB_SYS_SYSTEM S WHERE S.SYSTEM_CODE = :c", new MapSqlParameterSource("c", code));
        if (r.isEmpty()) {
            throw notFound("시스템을 찾을 수 없습니다: " + code);
        }
        return r.get(0);
    }

    private Map<String, Object> runRow(long runId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT " + RUN_COLS + " FROM TB_ANALYSIS_RUN R LEFT JOIN TB_SYS_SOURCE S "
                + "ON S.SOURCE_ID = R.SOURCE_ID WHERE R.RUN_ID = :id", new MapSqlParameterSource("id", runId));
        return r.isEmpty() ? null : r.get(0);
    }

    private Map<String, Object> runSummary(Long runId) {
        if (runId == null) {
            return null;
        }
        Map<String, Object> r = runRow(runId);
        return r == null ? null : runView(r);
    }

    private List<Map<String, Object>> envs(String code, Long defaultEnvId) {
        return jdbc.queryForList("SELECT ENV_ID, ENV_NAME, ENV_KIND, BASE_URL, AUTH_KIND, LAST_CHECK_OK, LAST_CHECK_AT "
                        + "FROM TB_TEST_ENV WHERE PROJECT_CODE = :c AND USE_YN = 'Y' ORDER BY ENV_NAME", new MapSqlParameterSource("c", code))
                .stream().map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("envId", num(r, "ENV_ID"));
                    m.put("envName", r.get("ENV_NAME"));
                    m.put("envKind", r.get("ENV_KIND"));
                    m.put("baseUrl", r.get("BASE_URL"));
                    m.put("authKind", r.get("AUTH_KIND"));
                    m.put("lastCheckOk", r.get("LAST_CHECK_OK"));
                    m.put("lastCheckAt", r.get("LAST_CHECK_AT"));
                    m.put("isDefault", num(r, "ENV_ID").equals(defaultEnvId));
                    return m;
                }).toList();
    }

    private void checkEnv(String code, long envId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_TEST_ENV WHERE ENV_ID = :id AND PROJECT_CODE = :c AND USE_YN = 'Y'",
                new MapSqlParameterSource("id", envId).addValue("c", code), Integer.class);
        if (n == null || n == 0) {
            throw bad("실행 환경 #" + envId + "은(는) 이 시스템의 사용 중인 환경이 아닙니다");
        }
    }

    private static MapSqlParameterSource params(Map<String, Object> v) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        v.forEach(p::addValue);
        return p;
    }

    private static Object pick(Map<String, Object> body, Map<String, Object> cur, String key, java.util.function.Supplier<Object> read) {
        return cur != null && !body.containsKey(key) ? cur.get(key) : read.get();
    }

    private static Object orDefault(Object v, String def) {
        return v == null ? def : v;
    }

    static Map<String, Object> view(Map<String, Object> r) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("systemCode", r.get("SYSTEM_CODE"));
        v.put("systemName", r.get("SYSTEM_NAME"));
        v.put("description", r.get("DESCRIPTION"));
        v.put("systemType", r.get("SYSTEM_TYPE"));
        v.put("status", r.get("STATUS"));
        v.put("ownerId", r.get("OWNER_ID"));
        v.put("bizOwner", r.get("BIZ_OWNER"));
        v.put("framework", r.get("FRAMEWORK"));
        v.put("uiTech", r.get("UI_TECH"));
        v.put("persistence", r.get("PERSISTENCE"));
        v.put("dbKind", r.get("DB_KIND"));
        v.put("languageLevel", r.get("LANGUAGE_LEVEL"));
        v.put("sourceCharset", r.get("SOURCE_CHARSET"));
        v.put("baseBeRunId", num(r, "BASE_BE_RUN_ID"));
        v.put("baseFeRunId", num(r, "BASE_FE_RUN_ID"));
        v.put("defaultEnvId", num(r, "DEFAULT_ENV_ID"));
        String scope = str(r, "SCOPE_TEXT");
        v.put("scope", scope == null ? null : JsonUtil.toMap(scope));
        v.put("useYn", r.get("USE_YN"));
        v.put("regId", r.get("REG_ID"));
        v.put("regDt", r.get("REG_DT"));
        v.put("modId", r.get("MOD_ID"));
        v.put("modDt", r.get("MOD_DT"));
        return v;
    }

    static Map<String, Object> runView(Map<String, Object> r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("runId", num(r, "RUN_ID"));
        m.put("projectCode", r.get("PROJECT_CODE"));
        m.put("sourceKind", r.get("SOURCE_KIND") == null ? "BACKEND" : r.get("SOURCE_KIND"));
        m.put("status", r.get("STATUS"));
        m.put("vcsType", r.get("VCS_TYPE"));
        m.put("sourcePath", r.get("SOURCE_PATH"));
        m.put("repoUrl", r.get("REPO_URL"));
        m.put("branch", r.get("BRANCH"));
        m.put("linkedRunId", num(r, "LINKED_RUN_ID"));
        m.put("sourceId", num(r, "SOURCE_ID"));
        m.put("sourceName", r.get("SOURCE_NAME"));
        m.put("createdAt", r.get("CREATED_AT"));
        m.put("finishedAt", r.get("FINISHED_AT"));
        m.put("settingsHash", r.get("SETTINGS_HASH") == null ? null : String.valueOf(r.get("SETTINGS_HASH")).strip());
        return m;
    }
}
