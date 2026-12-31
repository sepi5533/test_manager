package com.testmanager.analyzer.system.unit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.run.RunFinishedEvent;
import com.testmanager.analyzer.run.RunSettings;
import com.testmanager.analyzer.system.runset.AnalysisProfile;

/**
 * Function units of a RUN (system_info_manager 6.4, TB_FUNC_UNIT): a screen RUN wraps its screen groups (SCR = menu
 * screen, COM = common screen; same IDs), a backend RUN groups its entry points into API bundles (business module ×
 * controller, or the first two URL segments without modules) and batch jobs (one per BATCH / QUARTZ entry). Members
 * are the entry methods and the methods their flows call. Which kinds are built follows the system type
 * (AnalysisProfile); units are rebuilt whenever the RUN completes.
 */
@Service
public class FunctionUnitService {

    private static final Logger log = LoggerFactory.getLogger(FunctionUnitService.class);
    static final int MAX_NAME = 500;
    /** Entries that run without a caller: scheduled or triggered jobs and work done once at start-up. */
    private static final Set<String> JOB_ENTRIES = Set.of("BATCH", "QUARTZ", "STARTUP");

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final RunSettings runSettings;

    public FunctionUnitService(DataSource dataSource, org.springframework.transaction.PlatformTransactionManager txManager, RunSettings runSettings) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(txManager);
        this.runSettings = runSettings;
    }

    /** Entry method of a backend RUN (TB_SRC_METHOD with ENTRY_TYPE). */
    public record Entry(long methodId, String classFqn, String methodName, String entryType, String httpMethod, String url, String detail) {

        String simpleClass() {
            int i = classFqn.lastIndexOf('.');
            return i < 0 ? classFqn : classFqn.substring(i + 1);
        }
    }

    /** Business module (TB_SYS_MODULE) as the grouping needs it. */
    public record Module(String code, String name, String urlPrefix, String packagePrefix, int sort) {

        boolean matches(Entry e) {
            return packagePrefix != null && !packagePrefix.isBlank() && e.classFqn().startsWith(packagePrefix.strip())
                    || urlPrefix != null && !urlPrefix.isBlank() && e.url() != null && e.url().startsWith(urlPrefix.strip());
        }
    }

    /** A unit before numbering. */
    public record Draft(String kind, String key, String name, String moduleCode, String screenGroupId, String entryKey, List<Long> entries,
                        int sort) {
    }

    @EventListener
    @Order(100)
    public void onRunFinished(RunFinishedEvent e) {
        String status = jdbc.queryForList("SELECT STATUS FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", new MapSqlParameterSource("r", e.runId()),
                String.class).stream().findFirst().orElse(null);
        if (!"COMPLETED".equals(status)) {
            return;
        }
        try {
            rebuild(e.runId());
        } catch (RuntimeException ex) {
            log.warn("function units of run {} not built: {}", e.runId(), ex.toString());
        }
    }

    /** Rebuilds the RUN's units; returns counts by kind. */
    public Map<String, Object> rebuild(long runId) {
        Map<String, Object> run = jdbc.queryForList("SELECT R.RUN_ID, R.PROJECT_CODE, R.SOURCE_KIND, R.STATUS, S.SYSTEM_TYPE FROM TB_ANALYSIS_RUN R "
                + "LEFT JOIN TB_SYS_SYSTEM S ON S.SYSTEM_CODE = R.PROJECT_CODE WHERE R.RUN_ID = :r", new MapSqlParameterSource("r", runId))
                .stream().findFirst().orElseThrow(() -> com.testmanager.analyzer.system.SysValues.notFound("RUN이 없습니다: " + runId));
        String code = (String) run.get("PROJECT_CODE");
        Set<String> kinds = AnalysisProfile.of((String) run.get("SYSTEM_TYPE")).unitKinds();
        AnalyzerProperties settings = runSettings.of(runId);
        Map<String, String> prefixes = settings.getScreenGroup().getPrefixes();
        MapSqlParameterSource r = new MapSqlParameterSource("r", runId);

        List<Draft> drafts = new ArrayList<>();
        // screen groups (SCR / COM) of a screen RUN keep their IDs
        List<Map<String, Object>> groups = jdbc.queryForList("SELECT GROUP_ID, GROUP_KIND, GROUP_NAME, MENU_ID, ENTRY_URL, SORT_NO "
                + "FROM TB_FE_SCREEN_GROUP WHERE RUN_ID = :r ORDER BY SORT_NO, GROUP_ID", r);
        Map<String, List<Long>> menuMethods = menuEntryMethods(runId);
        for (Map<String, Object> g : groups) {
            String kind = "MENU".equals(g.get("GROUP_KIND")) ? "MENU" : "COMMON";
            if (!kinds.contains(kind)) {
                continue;
            }
            String menu = (String) g.get("MENU_ID");
            drafts.add(new Draft(kind, (String) g.get("GROUP_ID"), (String) g.get("GROUP_NAME"), null, (String) g.get("GROUP_ID"),
                    (String) g.get("ENTRY_URL"), menu == null ? List.of() : menuMethods.getOrDefault(menu, List.of()), num(g.get("SORT_NO"))));
        }
        List<Entry> entries = entries(runId);
        List<Module> modules = code == null ? List.of() : modules(code);
        if (kinds.contains("API")) {
            drafts.addAll(apiUnits(entries, modules));
        }
        if (kinds.contains("JOB")) {
            drafts.addAll(jobUnits(entries, modules));
        }
        Map<Long, List<Long>> callees = drafts.stream().anyMatch(d -> "API".equals(d.kind()) || "JOB".equals(d.kind()))
                ? callees(runId) : Map.of();

        Map<String, Integer> counts = new TreeMap<>();
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM TB_FUNC_UNIT WHERE RUN_ID = :r", r);
            Map<String, Integer> seq = new HashMap<>();
            List<MapSqlParameterSource> units = new ArrayList<>();
            List<MapSqlParameterSource> members = new ArrayList<>();
            int sort = 0;
            for (Draft d : drafts) {
                String id = d.screenGroupId() != null ? d.screenGroupId()
                        : prefix(prefixes, d.kind()) + "_" + String.format("%03d", seq.merge(d.kind(), 1, Integer::sum));
                Set<Long> seen = new LinkedHashSet<>();
                int order = 0;
                for (Long m : d.entries()) {
                    if (seen.add(m)) {
                        members.add(member(runId, id, m, "ENTRY", ++order));
                    }
                }
                for (Long m : d.entries()) {
                    for (Long c : callees.getOrDefault(m, List.of())) {
                        if (seen.add(c)) {
                            members.add(member(runId, id, c, "CALLEE", ++order));
                        }
                    }
                }
                units.add(new MapSqlParameterSource("r", runId).addValue("id", id).addValue("k", d.kind())
                        .addValue("n", cut(d.name() == null ? id : d.name(), MAX_NAME)).addValue("m", d.moduleCode())
                        .addValue("g", d.screenGroupId()).addValue("e", cut(d.entryKey(), 2000)).addValue("c", seen.size())
                        .addValue("s", ++sort));
                counts.merge(d.kind(), 1, Integer::sum);
            }
            if (!units.isEmpty()) {
                jdbc.batchUpdate("INSERT INTO TB_FUNC_UNIT (RUN_ID, UNIT_ID, UNIT_KIND, UNIT_NAME, MODULE_CODE, SCREEN_GROUP_ID, ENTRY_KEY, "
                        + "METHOD_COUNT, SORT_NO) VALUES (:r, :id, :k, :n, :m, :g, :e, :c, :s)", units.toArray(MapSqlParameterSource[]::new));
            }
            if (!members.isEmpty()) {
                jdbc.batchUpdate("INSERT INTO TB_FUNC_UNIT_METHOD (RUN_ID, UNIT_ID, METHOD_ID, ROLE, DISPLAY_ORDER) VALUES (:r, :u, :m, :role, :o)",
                        members.toArray(MapSqlParameterSource[]::new));
            }
        });
        log.info("run {} function units: {}", runId, counts);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("kinds", kinds);
        out.put("counts", counts);
        return out;
    }

    /**
     * Flow keys of a unit's entry methods (scenario generation scope UNIT): the flows of the RUN and of its linked
     * backend RUN that start at one of the unit's ENTRY methods. Empty when the unit does not exist.
     */
    public List<String> entryFlowHashes(long runId, String unitId) {
        return jdbc.queryForList("SELECT DISTINCT F.FLOW_KEY_HASH FROM TB_FUNC_UNIT_METHOD U JOIN TB_ANALYSIS_FLOW F ON F.ENTRY_METHOD_ID = U.METHOD_ID "
                + "WHERE U.RUN_ID = :r AND U.UNIT_ID = :u AND U.ROLE = 'ENTRY' AND F.FLOW_KEY_HASH IS NOT NULL",
                new MapSqlParameterSource("r", runId).addValue("u", unitId), String.class);
    }

    /** Units of a RUN in display order (the screen's "기능 단위" select). */
    public List<Map<String, Object>> list(long runId) {
        return jdbc.queryForList("SELECT UNIT_ID, UNIT_KIND, UNIT_NAME, MODULE_CODE, SCREEN_GROUP_ID, ENTRY_KEY, METHOD_COUNT, SORT_NO "
                + "FROM TB_FUNC_UNIT WHERE RUN_ID = :r ORDER BY SORT_NO", new MapSqlParameterSource("r", runId)).stream().map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("unitId", u.get("UNIT_ID"));
                    m.put("kind", u.get("UNIT_KIND"));
                    m.put("name", u.get("UNIT_NAME"));
                    m.put("moduleCode", u.get("MODULE_CODE"));
                    m.put("screenGroupId", u.get("SCREEN_GROUP_ID"));
                    m.put("entryKey", u.get("ENTRY_KEY"));
                    m.put("methodCount", num(u.get("METHOD_COUNT")));
                    return m;
                }).toList();
    }

    // ------------------------------------------------------------ grouping (static: unit-tested)

    /** API bundles: module × controller, or the first two URL segments when the system has no modules. */
    static List<Draft> apiUnits(List<Entry> entries, List<Module> modules) {
        Map<String, List<Entry>> byKey = new TreeMap<>();
        Map<String, Module> moduleOf = new HashMap<>();
        for (Entry e : entries) {
            if (!"REST".equals(e.entryType()) && !"CUSTOM".equals(e.entryType())) {
                continue;
            }
            String key;
            if (modules.isEmpty()) {
                key = urlHead(e.url(), e.simpleClass());
            } else {
                Module m = modules.stream().filter(x -> x.matches(e)).findFirst().orElse(null);
                key = String.format("%05d|%s|%s", m == null ? 99_999 : m.sort(), m == null ? "" : m.code(), e.classFqn());
                moduleOf.put(key, m);
            }
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
        }
        List<Draft> out = new ArrayList<>();
        for (Map.Entry<String, List<Entry>> g : byKey.entrySet()) {
            List<Entry> list = g.getValue();
            Module m = moduleOf.get(g.getKey());
            Entry first = list.get(0);
            String name;
            String entryKey;
            if (modules.isEmpty()) {
                name = g.getKey() + " (" + controllers(list) + ")";
                entryKey = g.getKey();
            } else {
                name = (m == null ? "(모듈 없음)" : m.name()) + " > " + first.simpleClass();
                entryKey = commonUrlPrefix(list);
            }
            out.add(new Draft("API", g.getKey(), name, m == null ? null : m.code(), null, entryKey,
                    list.stream().map(Entry::methodId).toList(), out.size()));
        }
        return out;
    }

    /** One job per batch entry (BATCH / QUARTZ / STARTUP): @Scheduled, Quartz Job, job interfaces, start-up runners. */
    static List<Draft> jobUnits(List<Entry> entries, List<Module> modules) {
        List<Draft> out = new ArrayList<>();
        entries.stream().filter(e -> JOB_ENTRIES.contains(e.entryType()))
                .sorted((a, b) -> (a.classFqn() + "#" + a.methodName()).compareTo(b.classFqn() + "#" + b.methodName()))
                .forEach(e -> {
                    Module m = modules.stream().filter(x -> x.matches(e)).findFirst().orElse(null);
                    String detail = e.detail() == null || e.detail().isBlank() ? "" : " [" + e.detail() + "]";
                    out.add(new Draft("JOB", e.classFqn() + "#" + e.methodName(), e.simpleClass() + "." + e.methodName() + detail,
                            m == null ? null : m.code(), null, e.simpleClass() + "#" + e.methodName(), List.of(e.methodId()), out.size()));
                });
        return out;
    }

    static String urlHead(String url, String fallback) {
        if (url == null || url.isBlank()) {
            return "(URL 없음) " + fallback;
        }
        String u = url.strip().split("[?#]")[0];
        List<String> parts = new ArrayList<>();
        for (String p : u.split("/")) {
            if (!p.isBlank()) {
                parts.add(p);
            }
        }
        if (parts.isEmpty()) {
            return "/";
        }
        // the last segment is usually the action (list.do): keep up to two segments before it
        int n = Math.min(2, Math.max(1, parts.size() - 1));
        return "/" + String.join("/", parts.subList(0, n));
    }

    private static String controllers(List<Entry> list) {
        Set<String> names = new LinkedHashSet<>();
        list.forEach(e -> names.add(e.simpleClass()));
        String s = String.join(", ", names);
        return s.length() > 200 ? s.substring(0, 200) + "…" : s;
    }

    static String commonUrlPrefix(List<Entry> list) {
        String p = null;
        for (Entry e : list) {
            if (e.url() == null) {
                continue;
            }
            if (p == null) {
                p = e.url();
            } else {
                int i = 0;
                while (i < p.length() && i < e.url().length() && p.charAt(i) == e.url().charAt(i)) {
                    i++;
                }
                p = p.substring(0, i);
            }
        }
        if (p == null) {
            return null;
        }
        int slash = p.lastIndexOf('/');
        return slash > 0 ? p.substring(0, slash) : p;
    }

    private static String prefix(Map<String, String> prefixes, String kind) {
        String v = prefixes == null ? null : prefixes.get(kind);
        return v != null && v.matches("[A-Za-z0-9]{1,10}") ? v.toUpperCase(Locale.ROOT) : kind;
    }

    // ------------------------------------------------------------ reads

    private List<Entry> entries(long runId) {
        return jdbc.query("SELECT METHOD_ID, CLASS_FQN, METHOD_NAME, ENTRY_TYPE, HTTP_METHOD, URL_PATH, ENTRY_DETAIL FROM TB_SRC_METHOD "
                + "WHERE RUN_ID = :r AND ENTRY_TYPE IS NOT NULL ORDER BY CLASS_FQN, METHOD_NAME, METHOD_ID", new MapSqlParameterSource("r", runId),
                (rs, i) -> new Entry(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6),
                        rs.getString(7)));
    }

    private List<Module> modules(String code) {
        return jdbc.query("SELECT MODULE_CODE, MODULE_NAME, URL_PREFIX, PACKAGE_PREFIX, SORT_NO FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c "
                + "AND IN_SCOPE_YN = 'Y' ORDER BY SORT_NO, MODULE_CODE", new MapSqlParameterSource("c", code),
                (rs, i) -> new Module(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5)));
    }

    /** Entry method → distinct methods its flow calls (flow steps), in step order. */
    private Map<Long, List<Long>> callees(long runId) {
        Map<Long, LinkedHashSet<Long>> acc = new HashMap<>();
        jdbc.query("SELECT f.ENTRY_METHOD_ID, m.METHOD_ID FROM TB_ANALYSIS_FLOW f JOIN RAW_METHOD_MATRIX m ON m.FLOW_ID = f.FLOW_ID "
                + "WHERE f.RUN_ID = :r AND m.METHOD_ID IS NOT NULL AND m.METHOD_ID <> f.ENTRY_METHOD_ID ORDER BY f.ENTRY_METHOD_ID, m.STEP_SEQ",
                new MapSqlParameterSource("r", runId), rs -> {
                    acc.computeIfAbsent(rs.getLong(1), k -> new LinkedHashSet<>()).add(rs.getLong(2));
                });
        Map<Long, List<Long>> out = new HashMap<>();
        acc.forEach((k, v) -> out.put(k, List.copyOf(v)));
        return out;
    }

    /** Menu → entry methods of TB_FE_MENU_PROGRAM (ENTRY rows). */
    private Map<String, List<Long>> menuEntryMethods(long runId) {
        Map<String, List<Long>> out = new HashMap<>();
        jdbc.query("SELECT MENU_ID, JSON_SERIALIZE(METHOD_IDS_JSON RETURNING VARCHAR2(4000)) FROM TB_FE_MENU_PROGRAM "
                + "WHERE RUN_ID = :r AND ROLE_TYPE = 'ENTRY' AND METHOD_IDS_JSON IS NOT NULL ORDER BY MENU_ID, ROW_SEQ",
                new MapSqlParameterSource("r", runId), rs -> {
                    String json = rs.getString(2);
                    if (json != null) {
                        for (String s : json.replaceAll("[\\[\\]\\s]", "").split(",")) {
                            if (s.matches("\\d{1,18}")) {
                                out.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(Long.parseLong(s));
                            }
                        }
                    }
                });
        return out;
    }

    private static MapSqlParameterSource member(long runId, String unit, long method, String role, int order) {
        return new MapSqlParameterSource("r", runId).addValue("u", unit).addValue("m", method).addValue("role", role).addValue("o", order);
    }

    private static int num(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
