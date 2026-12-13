package com.testmanager.analyzer.system;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.JsonUtil;

/**
 * One-time move of the existing data into the system master (system_info_manager 4.7). Runs at start-up only while
 * TB_SYS_SYSTEM is empty: one system per PROJECT_CODE found in the existing tables, one source unit per distinct RUN
 * target (kind + VCS + path / repository + branch), each RUN's SOURCE_ID, the baseline RUNs and the default
 * environment. Business rules live here, not in SQL.
 */
@Component
public class SystemBootstrap {

    private static final Logger log = LoggerFactory.getLogger(SystemBootstrap.class);
    static final String USER = "SYSTEM_BOOTSTRAP";

    /** Tables that carry PROJECT_CODE (design 2.2). Missing tables are skipped. */
    private static final List<String> PROJECT_TABLES = List.of("TB_ANALYSIS_RUN", "TB_TEST_ENV", "TEST_SCENARIO_MASTER", "TB_USER_FLOW",
            "TB_TESTGEN_RUN", "TB_TEST_BIZ_CODE", "TB_TEST_EXEC_RUN", "TEST_DEFECT_MGMT", "USER_FE_MAPPING");

    private static final Map<String, String> ROLE_LABEL = Map.of("BACKEND", "백엔드", "FRONTEND", "화면", "FULL", "백엔드+화면");

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public SystemBootstrap(DataSource dataSource, PlatformTransactionManager txManager) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(txManager);
    }

    /** RUN fields the plan needs. */
    record RunInfo(long runId, String projectCode, String kind, String vcsType, String sourcePath, String repoUrl, String branch,
                   String status, Long linkedRunId, long flows, long menuScreens) {
    }

    /** A source unit to create and the RUNs that belong to it. */
    record SourcePlan(String systemCode, String name, String role, String vcsType, String localPath, String repoUrl, String branch,
                      List<Long> runIds, int sortNo) {
    }

    record SystemPlan(String code, List<SourcePlan> sources, Long baseBeRunId, Long baseFeRunId) {
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(100)
    public void bootstrap() {
        try {
            Integer n = jdbc.getJdbcTemplate().queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM", Integer.class);
            if (n != null && n > 0) {
                return;
            }
            Map<String, Object> result = tx.execute(s -> run());
            if (result != null && !result.isEmpty()) {
                log.info("system master bootstrap: {}", result);
            }
        } catch (Exception e) {
            // never stop the application: the systems can still be registered on the screen
            log.warn("system master bootstrap skipped: {}", e.getMessage());
        }
    }

    /** Creates the systems, source units, RUN links and baselines. Returns counts. */
    Map<String, Object> run() {
        Set<String> codes = new TreeSet<>();
        for (String table : PROJECT_TABLES) {
            try {
                codes.addAll(jdbc.getJdbcTemplate().queryForList("SELECT DISTINCT PROJECT_CODE FROM " + table
                        + " WHERE PROJECT_CODE IS NOT NULL", String.class));
            } catch (Exception e) {
                log.debug("bootstrap: {} not readable ({})", table, e.getMessage());
            }
        }
        codes.removeIf(c -> !SysValues.SYSTEM_CODE.matcher(c).matches());
        if (codes.isEmpty()) {
            return Map.of();
        }
        List<RunInfo> runs = jdbc.query("SELECT RUN_ID, PROJECT_CODE, SOURCE_KIND, VCS_TYPE, SOURCE_PATH, REPO_URL, BRANCH, STATUS, "
                + "LINKED_RUN_ID, JSON_VALUE(STATS_JSON, '$.flows' RETURNING NUMBER) AS FLOWS, "
                + "JSON_VALUE(STATS_JSON, '$.feMenuScreens' RETURNING NUMBER) AS MENU_SCREENS FROM TB_ANALYSIS_RUN ORDER BY RUN_ID",
                new MapSqlParameterSource(), (rs, i) -> new RunInfo(rs.getLong("RUN_ID"), rs.getString("PROJECT_CODE"),
                        rs.getString("SOURCE_KIND") == null ? "BACKEND" : rs.getString("SOURCE_KIND"), rs.getString("VCS_TYPE"),
                        rs.getString("SOURCE_PATH"), rs.getString("REPO_URL"), rs.getString("BRANCH"), rs.getString("STATUS"),
                        rs.getObject("LINKED_RUN_ID") == null ? null : rs.getLong("LINKED_RUN_ID"),
                        rs.getLong("FLOWS"), rs.getLong("MENU_SCREENS")));
        int sources = 0;
        int linkedRuns = 0;
        for (String code : codes) {
            SystemPlan plan = plan(code, runs);
            jdbc.update("INSERT INTO TB_SYS_SYSTEM (SYSTEM_CODE, SYSTEM_NAME, SYSTEM_TYPE, STATUS, BASE_BE_RUN_ID, BASE_FE_RUN_ID, USE_YN, REG_ID) "
                    + "VALUES (:c, :c, 'WEB_SSR', 'ACTIVE', :be, :fe, 'Y', :u)", new MapSqlParameterSource("c", code)
                    .addValue("be", plan.baseBeRunId(), java.sql.Types.NUMERIC).addValue("fe", plan.baseFeRunId(), java.sql.Types.NUMERIC)
                    .addValue("u", USER));
            Map<Long, Long> sourceOfRun = new HashMap<>();
            for (SourcePlan sp : plan.sources()) {
                var keys = new org.springframework.jdbc.support.GeneratedKeyHolder();
                jdbc.update("INSERT INTO TB_SYS_SOURCE (SYSTEM_CODE, SOURCE_NAME, SOURCE_ROLE, VCS_TYPE, REPO_URL, BRANCH, LOCAL_PATH, SORT_NO, REG_ID) "
                        + "VALUES (:c, :n, :r, :v, :repo, :b, :p, :s, :u)", new MapSqlParameterSource("c", code).addValue("n", sp.name())
                        .addValue("r", sp.role()).addValue("v", sp.vcsType()).addValue("repo", sp.repoUrl(), java.sql.Types.VARCHAR)
                        .addValue("b", sp.branch(), java.sql.Types.VARCHAR).addValue("p", sp.localPath(), java.sql.Types.VARCHAR)
                        .addValue("s", sp.sortNo()).addValue("u", USER), keys, new String[] {"SOURCE_ID"});
                long sid = keys.getKey().longValue();
                sources++;
                for (Long runId : sp.runIds()) {
                    sourceOfRun.put(runId, sid);
                    linkedRuns += jdbc.update("UPDATE TB_ANALYSIS_RUN SET SOURCE_ID = :s WHERE RUN_ID = :r",
                            new MapSqlParameterSource("s", sid).addValue("r", runId));
                }
            }
            for (SourcePlan sp : plan.sources()) {
                Long linkRun = linkedBackendRun(sp, runs, plan.baseBeRunId());
                Long link = linkRun == null ? null : sourceOfRun.get(linkRun);
                if (link != null) {
                    jdbc.update("UPDATE TB_SYS_SOURCE SET LINK_SOURCE_ID = :l WHERE SOURCE_ID = :s",
                            new MapSqlParameterSource("l", link).addValue("s", sourceOfRun.get(sp.runIds().get(0))));
                }
            }
            List<Long> envs = jdbc.queryForList("SELECT ENV_ID FROM TB_TEST_ENV WHERE PROJECT_CODE = :c AND USE_YN = 'Y'",
                    new MapSqlParameterSource("c", code), Long.class);
            if (envs.size() == 1) {
                jdbc.update("UPDATE TB_SYS_SYSTEM SET DEFAULT_ENV_ID = :e WHERE SYSTEM_CODE = :c",
                        new MapSqlParameterSource("e", envs.get(0)).addValue("c", code));
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systems", codes.size());
        out.put("sources", sources);
        out.put("runsLinked", linkedRuns);
        return out;
    }

    // ------------------------------------------------------------ pure planning (unit tested)

    /**
     * Backend RUN whose source unit a FRONTEND source unit links to: the baseline backend RUN when one of the unit's
     * RUNs was linked to it, else the backend RUN its latest linked RUN used; null for other roles or no links.
     */
    static Long linkedBackendRun(SourcePlan sp, List<RunInfo> runs, Long baseBeRunId) {
        if (!"FRONTEND".equals(sp.role())) {
            return null;
        }
        List<RunInfo> linked = runs.stream().filter(r -> sp.runIds().contains(r.runId()) && r.linkedRunId() != null).toList();
        if (baseBeRunId != null && linked.stream().anyMatch(r -> baseBeRunId.equals(r.linkedRunId()))) {
            return baseBeRunId;
        }
        return linked.stream().max(Comparator.comparingLong(RunInfo::runId)).map(RunInfo::linkedRunId).orElse(null);
    }

    /**
     * Source units and baselines of one system from its RUNs. Completed RUNs are grouped by kind + VCS + target
     * (path compared without case and slash differences, or repository + branch); the unit takes the latest RUN's
     * spelling of the path. Baselines: backend = the completed BACKEND / FULL RUN with the most flows (latest wins a
     * tie), so a RUN of a sub-folder does not replace the full analysis; frontend = among completed FRONTEND RUNs
     * linked to it (or itself when FULL) the one with the most menu-screen mappings, else the latest frontend RUN.
     */
    static SystemPlan plan(String code, List<RunInfo> allRuns) {
        List<RunInfo> runs = allRuns.stream().filter(r -> code.equals(r.projectCode()) && "COMPLETED".equals(r.status())).toList();
        Map<String, List<RunInfo>> groups = new LinkedHashMap<>();
        for (RunInfo r : runs) {
            groups.computeIfAbsent(groupKey(r), k -> new ArrayList<>()).add(r);
        }
        List<SourcePlan> sources = new ArrayList<>();
        Set<String> names = new HashSet<>();
        List<String> order = List.of("BACKEND", "FULL", "FRONTEND");
        List<List<RunInfo>> sorted = new ArrayList<>(groups.values());
        sorted.sort(Comparator.comparingInt((List<RunInfo> g) -> order.indexOf(g.get(0).kind()))
                .thenComparingLong(g -> g.get(0).runId()));
        int sort = 1;
        for (List<RunInfo> g : sorted) {
            RunInfo latest = g.get(g.size() - 1);
            String name = uniqueName(names, ROLE_LABEL.getOrDefault(latest.kind(), latest.kind()) + " " + lastSegment(latest));
            boolean local = "LOCAL".equals(latest.vcsType());
            sources.add(new SourcePlan(code, name, latest.kind(), latest.vcsType(), local ? latest.sourcePath() : null,
                    local ? null : latest.repoUrl(), local ? null : latest.branch(), g.stream().map(RunInfo::runId).toList(), sort++));
        }
        RunInfo be = runs.stream().filter(r -> !"FRONTEND".equals(r.kind()))
                .max(Comparator.comparingLong(RunInfo::flows).thenComparingLong(RunInfo::runId)).orElse(null);
        RunInfo fe = null;
        if (be != null) {
            long beId = be.runId();
            fe = runs.stream().filter(r -> ("FRONTEND".equals(r.kind()) && Long.valueOf(beId).equals(r.linkedRunId()))
                            || ("FULL".equals(r.kind()) && r.runId() == beId))
                    .max(Comparator.comparingLong(RunInfo::menuScreens).thenComparingLong(RunInfo::runId)).orElse(null);
        }
        if (fe == null) {
            fe = runs.stream().filter(r -> !"BACKEND".equals(r.kind())).max(Comparator.comparingLong(RunInfo::runId)).orElse(null);
        }
        return new SystemPlan(code, sources, be == null ? null : be.runId(), fe == null ? null : fe.runId());
    }

    static String groupKey(RunInfo r) {
        String target = "LOCAL".equals(r.vcsType()) ? normalizePath(r.sourcePath())
                : String.valueOf(r.repoUrl()).strip().toLowerCase(Locale.ROOT) + "@" + (r.branch() == null ? "" : r.branch().strip());
        return r.kind() + "|" + r.vcsType() + "|" + target;
    }

    static String normalizePath(String p) {
        if (p == null) {
            return "";
        }
        String s = p.strip().replace('\\', '/').replaceAll("/+", "/");
        while (s.endsWith("/") && s.length() > 1) {
            s = s.substring(0, s.length() - 1);
        }
        return s.toLowerCase(Locale.ROOT);
    }

    private static String lastSegment(RunInfo r) {
        String s = "LOCAL".equals(r.vcsType()) ? r.sourcePath() : r.repoUrl();
        if (s == null) {
            return "#" + r.runId();
        }
        String[] parts = s.strip().replace('\\', '/').replaceAll("/+$", "").split("/");
        String last = parts.length == 0 ? s : parts[parts.length - 1];
        last = last.endsWith(".git") ? last.substring(0, last.length() - 4) : last;
        if (!"LOCAL".equals(r.vcsType()) && r.branch() != null && !r.branch().isBlank()) {
            last += " (" + r.branch().strip() + ")";
        }
        return last.length() > 80 ? last.substring(0, 80) : last;
    }

    private static String uniqueName(Set<String> used, String base) {
        String name = base;
        for (int i = 2; !used.add(name); i++) {
            name = base + " (" + i + ")";
        }
        return name;
    }

    /** Summary for a log line or a test. */
    static String describe(SystemPlan p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", p.code());
        m.put("sources", p.sources().stream().map(s -> s.name() + "=" + s.runIds()).toList());
        m.put("baseBe", p.baseBeRunId());
        m.put("baseFe", p.baseFeRunId());
        return JsonUtil.toJson(m);
    }

}
