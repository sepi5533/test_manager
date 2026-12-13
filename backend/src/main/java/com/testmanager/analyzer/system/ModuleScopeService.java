package com.testmanager.analyzer.system;

import static com.testmanager.analyzer.system.SysValues.bad;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Business module of an entry point (TB_SYS_MODULE), so the AI steps can run one module at a time while the static
 * analysis covers the whole system: AI re-annotation of a RUN's flows, test generation of confirmed flows and the
 * module filter of the result screens. A flow belongs to the module of its entry method: the longest matching
 * package prefix first, else the longest matching URL prefix.
 */
@Service
public class ModuleScopeService {

    /** Key of the flows no module matches. */
    public static final String NONE = "_NONE";

    public record Module(String code, String name, String urlPrefix, String packagePrefix, boolean inScope, int sort) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public ModuleScopeService(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    public List<Module> modules(String code) {
        return jdbc.query("SELECT MODULE_CODE, MODULE_NAME, URL_PREFIX, PACKAGE_PREFIX, IN_SCOPE_YN, SORT_NO FROM TB_SYS_MODULE "
                        + "WHERE SYSTEM_CODE = :c ORDER BY SORT_NO, MODULE_CODE", new MapSqlParameterSource("c", code),
                (rs, i) -> new Module(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), !"N".equals(rs.getString(5)),
                        rs.getInt(6)));
    }

    /** Module code of an entry (class FQN, comma separated URLs), or {@link #NONE}. */
    public static String moduleOf(List<Module> modules, String classFqn, String urls) {
        Module best = null;
        int len = -1;
        if (classFqn != null) {
            for (Module m : modules) {
                String p = trim(m.packagePrefix());
                if (p != null && (classFqn.equals(p) || classFqn.startsWith(p + ".")) && p.length() > len) {
                    best = m;
                    len = p.length();
                }
            }
        }
        if (best == null && urls != null) {
            for (String u : urls.split(",")) {
                String url = u.strip();
                String lower = url.toLowerCase(Locale.ROOT);
                for (Module m : modules) {
                    String p = trim(m.urlPrefix());
                    if (p == null) {
                        continue;
                    }
                    String pl = p.toLowerCase(Locale.ROOT);
                    String bare = pl.endsWith("/") ? pl.substring(0, pl.length() - 1) : pl;
                    if ((lower.startsWith(pl) || lower.equals(bare)) && p.length() > len) {
                        best = m;
                        len = p.length();
                    }
                }
            }
        }
        return best == null ? NONE : best.code();
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    /** Requested module codes checked against the system's modules ({@link #NONE} allowed). */
    public Set<String> requireCodes(String code, Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            throw bad("업무 모듈을 하나 이상 고르세요");
        }
        Set<String> known = new HashSet<>();
        modules(code).forEach(m -> known.add(m.code()));
        Set<String> out = new HashSet<>();
        for (String c : codes) {
            if (c == null || c.isBlank()) {
                continue;
            }
            if (!NONE.equals(c) && !known.contains(c.strip())) {
                throw bad("등록되지 않은 업무 모듈입니다: " + c);
            }
            out.add(c.strip());
        }
        if (out.isEmpty()) {
            throw bad("업무 모듈을 하나 이상 고르세요");
        }
        return out;
    }

    // ------------------------------------------------------------ analysis flows of a RUN (AI re-annotation)

    /** Flow id → module code of the RUN's flows. */
    public Map<Long, String> runFlowModules(String code, long runId) {
        List<Module> modules = modules(code);
        Map<Long, String> out = new LinkedHashMap<>();
        jdbc.query("SELECT F.FLOW_ID, M.CLASS_FQN, NVL(F.URL_PATH, M.URL_PATH) FROM TB_ANALYSIS_FLOW F "
                        + "LEFT JOIN TB_SRC_METHOD M ON M.METHOD_ID = F.ENTRY_METHOD_ID WHERE F.RUN_ID = :r ORDER BY F.FLOW_ID",
                new MapSqlParameterSource("r", runId), rs -> {
                    out.put(rs.getLong(1), moduleOf(modules, rs.getString(2), rs.getString(3)));
                });
        return out;
    }

    /** Flow ids of the RUN in the given modules. */
    public List<Long> runFlows(String code, long runId, Collection<String> codes) {
        Set<String> want = requireCodes(code, codes);
        List<Long> out = new ArrayList<>();
        runFlowModules(code, runId).forEach((id, m) -> {
            if (want.contains(m)) {
                out.add(id);
            }
        });
        return out;
    }

    /** Per module: flows of the RUN and their AI status counts. */
    public List<Map<String, Object>> runSummary(String code, long runId) {
        Map<Long, String> mod = runFlowModules(code, runId);
        Map<Long, String> status = new LinkedHashMap<>();
        jdbc.query("SELECT FLOW_ID, AI_STATUS FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId),
                rs -> {
                    status.put(rs.getLong(1), rs.getString(2));
                });
        Map<String, Map<String, Object>> rows = rows(code);
        mod.forEach((id, m) -> {
            Map<String, Object> r = rows.get(m);
            r.merge("flows", 1, (a, b) -> (Integer) a + (Integer) b);
            if ("DONE".equals(status.get(id))) {
                r.merge("aiDone", 1, (a, b) -> (Integer) a + (Integer) b);
            }
        });
        return trimmed(rows);
    }

    // ------------------------------------------------------------ confirmed user flows (test generation)

    /** User flow id → module code of the project's confirmed flows. */
    public Map<Long, String> confirmedFlowModules(String code) {
        List<Module> modules = modules(code);
        Map<Long, String> out = new LinkedHashMap<>();
        jdbc.query("SELECT U.UFLOW_ID, M.CLASS_FQN, NVL(U.URL_PATH, M.URL_PATH) FROM TB_USER_FLOW U "
                        + "LEFT JOIN TB_ANALYSIS_FLOW F ON F.FLOW_ID = U.BASE_FLOW_ID LEFT JOIN TB_SRC_METHOD M ON M.METHOD_ID = F.ENTRY_METHOD_ID "
                        + "WHERE U.PROJECT_CODE = :c AND U.STATUS = 'CONFIRMED' ORDER BY U.UFLOW_ID",
                new MapSqlParameterSource("c", code), rs -> {
                    out.put(rs.getLong(1), moduleOf(modules, rs.getString(2), rs.getString(3)));
                });
        return out;
    }

    /** Per module: confirmed flows and how many of them already have a scenario. */
    public List<Map<String, Object>> confirmedSummary(String code) {
        Map<Long, String> mod = confirmedFlowModules(code);
        Set<Long> withScenario = new HashSet<>(jdbc.queryForList("SELECT DISTINCT U.UFLOW_ID FROM TB_USER_FLOW U JOIN TEST_SCENARIO_MASTER S "
                + "ON S.PROJECT_CODE = U.PROJECT_CODE AND S.FLOW_KEY_HASH = U.FLOW_KEY_HASH WHERE U.PROJECT_CODE = :c AND U.STATUS = 'CONFIRMED' "
                + "AND S.STATUS <> 'RETIRED'", new MapSqlParameterSource("c", code), Long.class));
        Map<String, Map<String, Object>> rows = rows(code);
        mod.forEach((id, m) -> {
            Map<String, Object> r = rows.get(m);
            r.merge("flows", 1, (a, b) -> (Integer) a + (Integer) b);
            if (withScenario.contains(id)) {
                r.merge("withScenario", 1, (a, b) -> (Integer) a + (Integer) b);
            }
        });
        return trimmed(rows);
    }

    // ------------------------------------------------------------ list filters (result screens)

    /** Flow key hashes of the project's user flows in the given modules (scenario list filter). */
    public List<String> flowKeyHashes(String code, Collection<String> codes) {
        Set<String> want = requireCodes(code, codes);
        List<Module> modules = modules(code);
        Set<String> out = new java.util.LinkedHashSet<>();
        jdbc.query("SELECT U.FLOW_KEY_HASH, M.CLASS_FQN, NVL(U.URL_PATH, M.URL_PATH) FROM TB_USER_FLOW U "
                        + "LEFT JOIN TB_ANALYSIS_FLOW F ON F.FLOW_ID = U.BASE_FLOW_ID LEFT JOIN TB_SRC_METHOD M ON M.METHOD_ID = F.ENTRY_METHOD_ID "
                        + "WHERE U.PROJECT_CODE = :c", new MapSqlParameterSource("c", code), rs -> {
                    if (want.contains(moduleOf(modules, rs.getString(2), rs.getString(3)))) {
                        out.add(rs.getString(1));
                    }
                });
        return new ArrayList<>(out);
    }

    /**
     * Values split into IN lists of at most 900 (Oracle allows 1000 per list); an empty input gives one list holding
     * the sentinel, so the filter matches nothing.
     */
    public static <T> List<List<T>> chunks(Collection<T> values, T sentinel) {
        List<List<T>> out = new ArrayList<>();
        List<T> cur = new ArrayList<>();
        for (T v : values) {
            cur.add(v);
            if (cur.size() == 900) {
                out.add(cur);
                cur = new ArrayList<>();
            }
        }
        if (!cur.isEmpty()) {
            out.add(cur);
        }
        if (out.isEmpty()) {
            out.add(List.of(sentinel));
        }
        return out;
    }

    private Map<String, Map<String, Object>> rows(String code) {
        Map<String, Map<String, Object>> rows = new LinkedHashMap<>();
        List<Module> modules = new ArrayList<>(modules(code));
        modules.sort(Comparator.comparingInt(Module::sort));
        for (Module m : modules) {
            rows.put(m.code(), row(m.code(), m.name(), m.inScope()));
        }
        rows.put(NONE, row(NONE, "(모듈 없음)", true));
        return rows;
    }

    private static Map<String, Object> row(String code, String name, boolean inScope) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("moduleCode", code);
        r.put("moduleName", name);
        r.put("inScope", inScope);
        r.put("flows", 0);
        r.put("aiDone", 0);
        r.put("withScenario", 0);
        return r;
    }

    /** All modules, the "no module" row only when it has flows. */
    private static List<Map<String, Object>> trimmed(Map<String, Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        rows.forEach((k, r) -> {
            if (!NONE.equals(k) || (Integer) r.get("flows") > 0) {
                out.add(r);
            }
        });
        return out;
    }
}
