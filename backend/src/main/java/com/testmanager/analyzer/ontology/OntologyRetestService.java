package com.testmanager.analyzer.ontology;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.service.ExecRunService;

/**
 * What is run again after a change (docs/ontology 01): a person confirms the proposed list (ACT-01) or the switch to a full regression
 * (ACT-08) and starts the test run from it (ACT-07). A list that leaves out a test case needs a second person; a list is good until a later
 * snapshot brings new source changes.
 */
@Service
public class OntologyRetestService {

    static final String SELECTED = "SELECTED";
    static final String FULL = "FULL";

    /** A test case a person leaves out, with the reason. */
    public record Exclusion(String tcId, String reason) {
    }

    /** version: that of the proposal the person saw. acknowledgeGaps: they know that the analysis could not decide everything. */
    public record Confirm(Long snapshotId, String scope, String version, List<Exclusion> exclude, List<String> add, Boolean acknowledgeGaps, String reason, String requestId) {
    }

    /** dataConfirmed: the person knows which data of the environment will change. options: as for any test run. */
    public record Start(Long envId, String mode, String kind, Map<String, Object> options, Boolean dataConfirmed, String reason, String requestId) {
    }

    private record Plan(long id, long snapshotId, String scope, String status, String version, String requestedBy) {
    }

    private record Item(String tcId, String name, String source, boolean included, String level, String risk, String confidence, String why) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyActions actions;
    private final OntologyQueryService queries;
    private final ExecRunService runs;
    private final AnalyzerProperties props;

    public OntologyRetestService(DataSource dataSource, OntologyActions actions, OntologyQueryService queries, ExecRunService runs, AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
        this.queries = queries;
        this.runs = runs;
        this.props = props;
    }

    // ------------------------------------------------------------------ what is proposed

    /** The proposed list of a snapshot with all a person needs to confirm it, and the lists confirmed so far. */
    public Map<String, Object> proposal(String system, Long snapshotId) {
        Map<String, Object> out = queries.retest(system, snapshotId);
        long snapshot = ((Number) out.get("snapshotId")).longValue();
        List<Map<String, Object>> tcs = testCases(out);
        Map<String, Map<String, Object>> now = present(system, snapshot);
        tcs.forEach(t -> {
            Map<String, Object> c = now.get((String) t.get("key"));
            t.put("status", c == null ? null : c.get("status")); // that of today, not of the snapshot
            t.put("mustExplain", mustExplain(t.get("level"), t.get("risk")));
        });
        out.put("version", version(tcs, String.valueOf(out.get("ruleVersion"))));
        out.put("regression", queries.regression(system, snapshot));
        out.put("allTestCases", now.values().stream().filter(c -> !"RETIRED".equals(c.get("status"))).count());
        out.put("expiredBy", expiredBy(system, snapshot));
        out.put("decisionsEnabled", actions.decisionsEnabled());
        out.put("plans", plans(system, snapshot, null, 20));
        return out;
    }

    /** Taking out a test case of risk H on a flow that changed itself or is next to the change needs a reason (07, 6.2). */
    static boolean mustExplain(Object level, Object risk) {
        return "H".equals(risk) && ("A".equals(level) || "B".equals(level));
    }

    /** Changes when a person would decide on something else: other test cases, another level or risk, a test case retired since, another rule. */
    static String version(List<Map<String, Object>> tcs, String ruleVersion) {
        StringBuilder s = new StringBuilder(ruleVersion);
        tcs.stream().map(t -> t.get("key") + "|" + t.get("level") + "|" + t.get("risk") + "|" + available(t.get("status"))).sorted().forEach(x -> s.append('\n').append(x));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean available(Object status) {
        return status != null && !"RETIRED".equals(status);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> testCases(Map<String, Object> retest) {
        return (List<Map<String, Object>>) retest.get("testCases");
    }

    /** Test cases of the system as they are today, those with the highest risk first: the one of the flow in the snapshot, else of the scenario. */
    private Map<String, Map<String, Object>> present(String system, long snapshot) {
        Map<String, Map<String, Object>> m = new LinkedHashMap<>();
        jdbc.query("SELECT TC_ID, TC_NAME, STATUS, RISK FROM (SELECT c.TC_ID, c.TC_NAME, c.STATUS, c.SCENARIO_ID, c.TC_NO, NVL(r.FINAL_RISK, JSON_VALUE(s.HEADER_JSON, '$.riskLevel')) AS RISK"
                + " FROM TEST_CASE_SPEC c JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID LEFT JOIN ONT_SNAPSHOT n ON n.SNAPSHOT_ID = :snap"
                + " LEFT JOIN TB_ANALYSIS_FLOW f ON f.RUN_ID = n.BE_RUN_ID AND f.FLOW_KEY_HASH = s.FLOW_KEY_HASH LEFT JOIN TB_FLOW_RISK r ON r.FLOW_ID = f.FLOW_ID WHERE s.PROJECT_CODE = :s)"
                + " ORDER BY DECODE(RISK, 'H', 0, 'M', 1, 2), SCENARIO_ID, TC_NO, TC_ID", Map.of("s", system, "snap", snapshot), rs -> {
            m.put(rs.getString(1), row("name", rs.getString(2), "status", rs.getString(3), "risk", rs.getString(4)));
        });
        return m;
    }

    /** The first later snapshot with source changes, null when there is none: an analysis of the same source does not make a list old. */
    private Long expiredBy(String system, long snapshot) {
        return jdbc.queryForObject("SELECT MIN(s.SNAPSHOT_ID) FROM ONT_SNAPSHOT s JOIN ONT_ENTITY cs ON cs.SYSTEM_CODE = s.SYSTEM_CODE AND cs.CLASS_NAME = 'ChangeSet'"
                + " AND JSON_VALUE(cs.PROPS_JSON, '$.runId' RETURNING NUMBER) IN (s.BE_RUN_ID, s.FE_RUN_ID) WHERE s.SYSTEM_CODE = :sys AND s.STATUS = 'LOADED' AND s.SNAPSHOT_ID > :snap"
                + " AND EXISTS (SELECT 1 FROM ONT_RELATION r WHERE r.SOURCE_ID = cs.ENTITY_ID AND r.REL_NAME = 'containsChange')", new MapSqlParameterSource("sys", system).addValue("snap", snapshot), Long.class);
    }

    // ------------------------------------------------------------------ ACT-01, ACT-08

    /** Confirms the list of a snapshot, or a full regression instead of it. */
    public Map<String, Object> confirm(String system, Confirm c, String user) {
        boolean full = FULL.equals(c.scope());
        List<Exclusion> exclude = c.exclude() == null ? List.of() : c.exclude();
        List<String> add = c.add() == null ? List.of() : c.add();
        return actions.run(new OntologyActions.Request(full ? "ACT-08" : "ACT-01", full ? "FULL_REGRESSION" : "CONFIRM_LIST", system, user, c.requestId(), List.of("snapshot:" + c.snapshotId()),
                row("snapshotId", c.snapshotId(), "scope", c.scope(), "version", c.version(), "exclude", exclude.stream().map(x -> row("tcId", x.tcId(), "reason", x.reason())).toList(), "add", add,
                        "acknowledgeGaps", c.acknowledgeGaps()), c.reason()), () -> {
            actions.requireDecisions();
            if (c.snapshotId() == null || !full && !SELECTED.equals(c.scope())) {
                throw new AnalyzerException(ErrorCode.API_001, "snapshotId와 scope(SELECTED 또는 FULL)가 필요합니다");
            }
            long snapshot = c.snapshotId();
            Map<String, Object> retest = queries.retest(system, snapshot);
            Map<String, Object> regression = queries.regression(system, snapshot);
            List<Map<String, Object>> tcs = testCases(retest);
            Map<String, Map<String, Object>> now = present(system, snapshot);
            tcs.forEach(t -> t.put("status", now.containsKey(t.get("key")) ? now.get(t.get("key")).get("status") : null));
            String version = version(tcs, String.valueOf(retest.get("ruleVersion")));
            requireCurrent(system, snapshot);
            if (!version.equals(c.version())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "조회한 뒤에 재실행 대상이 바뀌었거나 version이 없습니다. 다시 조회해 확인하세요");
            }
            if (!plans(system, snapshot, "REQUESTED", 1).isEmpty()) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리는 목록이 있습니다. 먼저 승인하거나 철회하세요");
            }
            int gaps = (Integer) regression.get("gaps");
            if (gaps > 0 && !Boolean.TRUE.equals(c.acknowledgeGaps())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "영향 범위 안에 분석하지 못한 부분이 " + gaps + "건 있습니다. 확인했음을 표시해야 합니다");
            }
            if (full && !(exclude.isEmpty() && add.isEmpty())) {
                throw new AnalyzerException(ErrorCode.API_001, "전체 회귀는 TC를 빼거나 더할 수 없습니다");
            }
            List<Item> items = full ? everything(tcs, now) : selected(tcs, exclude, add, now);
            if (items.stream().noneMatch(Item::included)) {
                throw new AnalyzerException(ErrorCode.ONT_002, "실행할 TC가 없습니다");
            }
            boolean approval = !exclude.isEmpty();
            String status = approval ? "REQUESTED" : "CONFIRMED";
            if (!approval) {
                supersede(system, snapshot);
            }
            long id = jdbc.queryForObject("SELECT SEQ_ONT_RETEST_PLAN.NEXTVAL FROM DUAL", Map.of(), Long.class);
            jdbc.update("INSERT INTO ONT_RETEST_PLAN (PLAN_ID, SYSTEM_CODE, SNAPSHOT_ID, PLAN_SCOPE, STATUS, PROPOSAL_VERSION, RULE_ID, RULE_VERSION, GAP_CNT, REASON, REQUESTED_BY)"
                    + " VALUES (:id, :s, :snap, :scope, :st, :ver, :rule, :rv, :gaps, :why, :u)",
                    new MapSqlParameterSource("id", id).addValue("s", system).addValue("snap", snapshot).addValue("scope", c.scope()).addValue("st", status).addValue("ver", version)
                            .addValue("rule", full ? regression.get("ruleId") : retest.get("ruleId")).addValue("rv", full ? regression.get("ruleVersion") : retest.get("ruleVersion"), Types.VARCHAR)
                            .addValue("gaps", gaps).addValue("why", c.reason()).addValue("u", user.strip()));
            MapSqlParameterSource[] rows = new MapSqlParameterSource[items.size()];
            for (int i = 0; i < rows.length; i++) {
                Item x = items.get(i);
                rows[i] = new MapSqlParameterSource("p", id).addValue("n", i + 1).addValue("tc", x.tcId()).addValue("name", Texts.cut(x.name(), 1000), Types.VARCHAR).addValue("src", x.source())
                        .addValue("inc", x.included() ? "Y" : "N").addValue("l", x.level(), Types.VARCHAR).addValue("r", x.risk(), Types.VARCHAR).addValue("c", x.confidence(), Types.VARCHAR)
                        .addValue("why", x.why(), Types.VARCHAR);
            }
            jdbc.batchUpdate("INSERT INTO ONT_RETEST_ITEM (PLAN_ID, ITEM_NO, TC_ID, TC_NAME, SOURCE_KIND, INCLUDED_YN, IMPACT_LEVEL, RISK_LEVEL, CONFIDENCE, EXCLUDE_REASON)"
                    + " VALUES (:p, :n, :tc, :name, :src, :inc, :l, :r, :c, :why)", rows);
            long included = items.stream().filter(Item::included).count();
            return row("planId", id, "snapshotId", snapshot, "planStatus", status, "included", included, "excluded", items.size() - included, "recommended", full ? regression.get("recommended") : null,
                    "message", approval ? "뺀 TC가 있어 다른 사람의 승인이 필요합니다. 승인되면 실행할 수 있습니다" : null);
        });
    }

    /** The proposed test cases in their order, then those a person added. Test cases that are gone since cannot run and are no exclusion of a person. */
    static List<Item> selected(List<Map<String, Object>> tcs, List<Exclusion> exclude, List<String> add, Map<String, Map<String, Object>> now) {
        Map<String, String> out = new HashMap<>();
        for (Exclusion x : exclude) {
            String why = x.reason() == null || x.reason().isBlank() ? null : x.reason().strip();
            if (why != null && why.length() > 500) {
                throw new AnalyzerException(ErrorCode.API_001, "제외 사유는 500자까지입니다: " + x.tcId());
            }
            if (x.tcId() == null || out.containsKey(x.tcId())) {
                throw new AnalyzerException(ErrorCode.API_001, "제외할 TC가 없거나 두 번 들어 있습니다: " + x.tcId());
            }
            out.put(x.tcId(), why);
        }
        List<Item> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> t : tcs) {
            String id = (String) t.get("key");
            if (!seen.add(id)) {
                continue; // a scenario may verify two flows; the first place is the more urgent one
            }
            boolean gone = !available(t.get("status"));
            boolean left = out.containsKey(id);
            if (left && out.get(id) == null && mustExplain(t.get("level"), t.get("risk"))) {
                throw new AnalyzerException(ErrorCode.ONT_002, "리스크 H이고 영향 등급이 " + t.get("level") + "인 TC를 빼려면 사유가 필요합니다: " + id);
            }
            items.add(new Item(id, (String) t.get("name"), "IMPACT", !gone && !left, (String) t.get("level"), (String) t.get("risk"), (String) t.get("confidence"),
                    left ? out.get(id) : gone ? "폐기되었거나 없는 TC" : null));
        }
        for (String id : out.keySet()) {
            if (!seen.contains(id)) {
                throw new AnalyzerException(ErrorCode.API_001, "재실행 대상에 없는 TC는 뺄 수 없습니다: " + id);
            }
        }
        for (String id : add) {
            Map<String, Object> c = now.get(id);
            if (c == null || !available(c.get("status"))) {
                throw new AnalyzerException(ErrorCode.API_001, "이 시스템에 없거나 폐기된 TC입니다: " + id);
            }
            if (seen.add(id)) {
                items.add(new Item(id, (String) c.get("name"), "ADDED", true, null, (String) c.get("risk"), null, null));
            }
        }
        return items;
    }

    /** Every test case in use, the affected ones first and in their order. */
    static List<Item> everything(List<Map<String, Object>> tcs, Map<String, Map<String, Object>> now) {
        List<Item> items = new ArrayList<>(selected(tcs, List.of(), List.of(), now).stream().filter(Item::included).toList());
        Set<String> seen = new HashSet<>(items.stream().map(Item::tcId).toList());
        now.forEach((id, c) -> {
            if (available(c.get("status")) && seen.add(id)) {
                items.add(new Item(id, (String) c.get("name"), "FULL", true, null, (String) c.get("risk"), null, null));
            }
        });
        return items;
    }

    /** Approves or denies a list with exclusions; by its requester it can only be withdrawn. */
    public Map<String, Object> approve(String system, long planId, boolean approve, String reason, String requestId, String user) {
        return actions.run(new OntologyActions.Request("ACT-01", approve ? "APPROVE_LIST" : "DENY_LIST", system, user, requestId, List.of("plan:" + planId),
                row("planId", planId, "approve", approve, "reason", reason), reason), () -> {
            actions.requireDecisions();
            Plan p = plan(system, planId);
            if (!"REQUESTED".equals(p.status())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리는 목록이 아닙니다 (현재 " + p.status() + ")");
            }
            boolean own = OntologyActions.same(user, p.requestedBy());
            if (approve && own) {
                throw new AnalyzerException(ErrorCode.ONT_003, "자기가 요청한 목록은 스스로 승인할 수 없습니다");
            }
            String to = !approve ? own ? "WITHDRAWN" : "DENIED" : changed(system, p) ? "EXPIRED" : "CONFIRMED";
            if ("CONFIRMED".equals(to)) {
                supersede(system, p.snapshotId());
            }
            jdbc.update("UPDATE ONT_RETEST_PLAN SET STATUS = :to, APPROVED_BY = :u, APPROVED_AT = SYSTIMESTAMP, APPROVAL_REASON = :why WHERE PLAN_ID = :p",
                    new MapSqlParameterSource("to", to).addValue("u", user.strip()).addValue("why", reason).addValue("p", planId));
            return row("planId", planId, "snapshotId", p.snapshotId(), "planStatus", to, "approvedBy", "CONFIRMED".equals(to) ? user : null, "message",
                    "EXPIRED".equals(to) ? "요청한 뒤에 재실행 대상이 바뀌거나 새 변경이 분석되어 확정하지 않았습니다. 다시 확인해 요청하세요" : null);
        });
    }

    private boolean changed(String system, Plan p) {
        if (expiredBy(system, p.snapshotId()) != null) {
            return true;
        }
        Map<String, Object> retest = queries.retest(system, p.snapshotId());
        Map<String, Map<String, Object>> now = present(system, p.snapshotId());
        List<Map<String, Object>> tcs = testCases(retest);
        tcs.forEach(t -> t.put("status", now.containsKey(t.get("key")) ? now.get(t.get("key")).get("status") : null));
        return !version(tcs, String.valueOf(retest.get("ruleVersion"))).equals(p.version());
    }

    private void requireCurrent(String system, long snapshot) {
        Long later = expiredBy(system, snapshot);
        if (later != null) {
            throw new AnalyzerException(ErrorCode.ONT_002, "뒤에 적재한 스냅샷 #" + later + "에 새 소스 변경이 있어 이 스냅샷의 목록은 만료되었습니다. 최신 변경으로 다시 확인하세요");
        }
    }

    private void supersede(String system, long snapshot) {
        jdbc.update("UPDATE ONT_RETEST_PLAN SET STATUS = 'SUPERSEDED' WHERE SYSTEM_CODE = :s AND SNAPSHOT_ID = :snap AND STATUS = 'CONFIRMED'", new MapSqlParameterSource("s", system).addValue("snap", snapshot));
    }

    private Plan plan(String system, long id) {
        List<Plan> l = jdbc.query("SELECT PLAN_ID, SNAPSHOT_ID, PLAN_SCOPE, STATUS, PROPOSAL_VERSION, REQUESTED_BY FROM ONT_RETEST_PLAN WHERE PLAN_ID = :p AND SYSTEM_CODE = :s",
                new MapSqlParameterSource("p", id).addValue("s", system), (rs, i) -> new Plan(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6)));
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "재실행 목록 없음: " + id);
        }
        return l.get(0);
    }

    // ------------------------------------------------------------------ ACT-07

    /** Starts the test run of a confirmed list in its order. What the run changes in the target system is not rolled back (01, 5.1). */
    public Map<String, Object> start(String system, long planId, Start b, String user) {
        Map<String, Object> input = row("planId", planId, "envId", b.envId(), "mode", b.mode(), "kind", b.kind(), "options", b.options(), "dataConfirmed", b.dataConfirmed());
        // outside a transaction: the run starts at once in another thread, which must see it
        return actions.runOutside(new OntologyActions.Request("ACT-07", "START_RUN", system, user, b.requestId(), List.of("plan:" + planId), input, b.reason()), () -> {
            Plan p = plan(system, planId);
            if (!"CONFIRMED".equals(p.status())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "확정된 목록만 실행할 수 있습니다 (현재 " + p.status() + ")");
            }
            requireCurrent(system, p.snapshotId());
            if (!Boolean.TRUE.equals(b.dataConfirmed())) {
                throw new AnalyzerException(ErrorCode.ONT_002, "대상 환경과 바뀔 데이터를 확인했음을 표시해야 합니다");
            }
            List<Long> busy = jdbc.queryForList("SELECT r.EXEC_RUN_ID FROM ONT_RETEST_RUN r JOIN TB_TEST_EXEC_RUN x ON x.EXEC_RUN_ID = r.EXEC_RUN_ID WHERE r.PLAN_ID = :p AND x.STATUS IN ('QUEUED', 'PRECHECK', 'RUNNING')",
                    Map.of("p", planId), Long.class);
            if (!busy.isEmpty()) {
                throw new AnalyzerException(ErrorCode.ONT_002, "이 목록의 실행 #" + busy.get(0) + "이(가) 아직 진행 중입니다");
            }
            List<String> tcs = jdbc.queryForList("SELECT TC_ID FROM ONT_RETEST_ITEM WHERE PLAN_ID = :p AND INCLUDED_YN = 'Y' ORDER BY ITEM_NO", Map.of("p", planId), String.class);
            Long beRun = jdbc.queryForObject("SELECT MAX(BE_RUN_ID) FROM ONT_SNAPSHOT WHERE SNAPSHOT_ID = :s", Map.of("s", p.snapshotId()), Long.class);
            int max = props.getExec().getMaxTcsPerRun();
            List<Object> started = new ArrayList<>();
            List<Object> skipped = new ArrayList<>();
            AnalyzerException failed = null;
            for (int i = 0; i < tcs.size(); i += max) {
                List<String> part = tcs.subList(i, Math.min(tcs.size(), i + max));
                Map<String, Object> body = row("envId", b.envId(), "mode", b.mode(), "kind", b.kind(), "tcIds", new ArrayList<>(part), "keepOrder", true, "analysisRunId", beRun);
                if (b.options() != null) {
                    body.put("options", b.options());
                }
                try {
                    Map<String, Object> run = runs.create(system, body, user);
                    List<?> out = run.get("skipped") instanceof List<?> l ? l : List.of();
                    jdbc.update("INSERT INTO ONT_RETEST_RUN (PLAN_ID, EXEC_RUN_ID, TC_CNT, SKIPPED_CNT, STARTED_BY) VALUES (:p, :r, :n, :k, :u)",
                            new MapSqlParameterSource("p", planId).addValue("r", run.get("execRunId")).addValue("n", part.size() - out.size()).addValue("k", out.size()).addValue("u", user.strip()));
                    started.add(run.get("execRunId"));
                    skipped.addAll(out);
                } catch (AnalyzerException e) {
                    failed = e; // a part may have nothing that can run; the others still do
                }
            }
            if (started.isEmpty() && failed != null) {
                throw failed;
            }
            return row("planId", planId, "snapshotId", p.snapshotId(), "execRunIds", started, "skipped", skipped, "message", failed == null ? null : "일부만 시작했습니다: " + failed.getMessage());
        });
    }

    // ------------------------------------------------------------------ lists

    /** Lists of the system, the latest first; expired: confirmed, but newer source changes have been analyzed. */
    public List<Map<String, Object>> plans(String system, Long snapshotId, String status, int limit) {
        List<Map<String, Object>> l = jdbc.query("SELECT p.PLAN_ID, p.SNAPSHOT_ID, p.PLAN_SCOPE, p.STATUS, p.REASON, p.REQUESTED_BY, TO_CHAR(p.REQUESTED_AT, 'YYYY-MM-DD HH24:MI:SS'), p.APPROVED_BY,"
                + " TO_CHAR(p.APPROVED_AT, 'YYYY-MM-DD HH24:MI:SS'), p.APPROVAL_REASON, p.GAP_CNT, (SELECT COUNT(*) FROM ONT_RETEST_ITEM i WHERE i.PLAN_ID = p.PLAN_ID AND i.INCLUDED_YN = 'Y'),"
                + " (SELECT COUNT(*) FROM ONT_RETEST_ITEM i WHERE i.PLAN_ID = p.PLAN_ID AND i.INCLUDED_YN = 'N') FROM ONT_RETEST_PLAN p WHERE p.SYSTEM_CODE = :s AND (:snap IS NULL OR p.SNAPSHOT_ID = :snap)"
                + " AND (:st IS NULL OR p.STATUS = :st) ORDER BY p.PLAN_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("s", system).addValue("snap", snapshotId, Types.NUMERIC).addValue("st", status, Types.VARCHAR).addValue("n", Math.max(1, Math.min(200, limit))),
                (rs, i) -> row("planId", rs.getLong(1), "snapshotId", rs.getLong(2), "scope", rs.getString(3), "status", rs.getString(4), "reason", rs.getString(5), "requestedBy", rs.getString(6),
                        "requestedAt", rs.getString(7), "approvedBy", rs.getString(8), "approvedAt", rs.getString(9), "approvalReason", rs.getString(10), "gaps", rs.getInt(11), "included", rs.getInt(12),
                        "excluded", rs.getInt(13)));
        Map<Long, Long> expiry = new HashMap<>();
        for (Map<String, Object> p : l) {
            long snap = (Long) p.get("snapshotId");
            if (!expiry.containsKey(snap)) {
                expiry.put(snap, expiredBy(system, snap));
            }
            p.put("expiredBy", expiry.get(snap));
            p.put("runs", jdbc.query("SELECT r.EXEC_RUN_ID, r.TC_CNT, r.SKIPPED_CNT, r.STARTED_BY, TO_CHAR(r.STARTED_AT, 'YYYY-MM-DD HH24:MI:SS'), x.STATUS, x.RUN_KIND, x.DONE_CNT, x.PASS_CNT, x.FAIL_CNT, x.BLOCK_CNT, x.WAIT_CNT"
                    + " FROM ONT_RETEST_RUN r LEFT JOIN TB_TEST_EXEC_RUN x ON x.EXEC_RUN_ID = r.EXEC_RUN_ID WHERE r.PLAN_ID = :p ORDER BY r.EXEC_RUN_ID", Map.of("p", p.get("planId")),
                    (rs, i) -> row("execRunId", rs.getLong(1), "testCases", rs.getInt(2), "skipped", rs.getInt(3), "startedBy", rs.getString(4), "startedAt", rs.getString(5), "status", rs.getString(6),
                            "kind", rs.getString(7), "done", rs.getInt(8), "pass", rs.getInt(9), "fail", rs.getInt(10), "block", rs.getInt(11), "wait", rs.getInt(12))));
        }
        return l;
    }

    /** The test cases of a list in their order, the ones left out with their reason. */
    public Map<String, Object> items(String system, long planId) {
        Plan p = plan(system, planId);
        return row("planId", p.id(), "snapshotId", p.snapshotId(), "scope", p.scope(), "status", p.status(), "items",
                jdbc.query("SELECT i.ITEM_NO, i.TC_ID, i.TC_NAME, i.SOURCE_KIND, i.INCLUDED_YN, i.IMPACT_LEVEL, i.RISK_LEVEL, i.CONFIDENCE, i.EXCLUDE_REASON, c.STATUS FROM ONT_RETEST_ITEM i"
                        + " LEFT JOIN TEST_CASE_SPEC c ON c.TC_ID = i.TC_ID WHERE i.PLAN_ID = :p ORDER BY i.ITEM_NO", Map.of("p", planId),
                        (rs, i) -> row("order", rs.getInt(1), "tcId", rs.getString(2), "name", rs.getString(3), "source", rs.getString(4), "included", "Y".equals(rs.getString(5)), "level", rs.getString(6),
                                "risk", rs.getString(7), "confidence", rs.getString(8), "excludeReason", rs.getString(9), "status", rs.getString(10))));
    }

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
