package com.testmanager.analyzer.exec.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.ai.llm.GpuLease;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.engine.EnvRuntime;
import com.testmanager.analyzer.exec.engine.ExecAi;
import com.testmanager.analyzer.exec.engine.ExpectedJudge;
import com.testmanager.analyzer.exec.engine.TcRunner;
import com.testmanager.analyzer.exec.env.TestEnvService;
import com.testmanager.analyzer.testgen.service.TestSpecService;

import jakarta.annotation.PreDestroy;

/**
 * Execution jobs (step5 5-B): creates a run from scenarios / TCs, freezes each TC's spec into an immutable
 * result row, prechecks the environment and runs the TCs on a small worker pool (one run at a time per
 * environment). A TC that waits for a person is left WAITING and continued by {@link #resume} once the
 * person has judged the step.
 */
@Service
public class ExecRunService {

    private static final Logger log = LoggerFactory.getLogger(ExecRunService.class);

    private final ExecStore store;
    private final TestEnvService envs;
    private final TestSpecService specs;
    private final AnalyzerProperties props;
    private final GpuLease lease;
    private final UiTargetResolver uiTargets;
    private final ExecutorService pool;
    private final Map<Long, ReentrantLock> envLocks = new ConcurrentHashMap<>();
    private final Set<Long> active = ConcurrentHashMap.newKeySet();
    private ExecOrderService order;
    private com.testmanager.analyzer.system.rule.EffectiveSettingsResolver settings;
    private com.testmanager.analyzer.exec.mail.MockMailServer mail;

    private com.testmanager.analyzer.exec.unit.UnitProject units;

    @org.springframework.beans.factory.annotation.Autowired
    void setUnits(com.testmanager.analyzer.exec.unit.UnitProject units) {
        this.units = units;
    }

    /** What batches need: the system's rules and the mock mail server. */
    @org.springframework.beans.factory.annotation.Autowired
    void setBatch(com.testmanager.analyzer.system.rule.EffectiveSettingsResolver settings, com.testmanager.analyzer.exec.mail.MockMailServer mail) {
        this.settings = settings;
        this.mail = mail;
    }

    /** Run order of a screen's functions (등록 → 수정 → 삭제 …); without it TCs run in the order given. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setOrder(ExecOrderService order) {
        this.order = order;
    }

    public ExecRunService(ExecStore store, TestEnvService envs, TestSpecService specs, AnalyzerProperties props, GpuLease lease,
                          UiTargetResolver uiTargets) {
        this.store = store;
        this.uiTargets = uiTargets;
        this.envs = envs;
        this.specs = specs;
        this.props = props;
        this.lease = lease;
        AtomicInteger n = new AtomicInteger();
        this.pool = Executors.newFixedThreadPool(Math.max(1, props.getExec().getWorkers()), r -> {
            Thread t = new Thread(r, "exec-" + n.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
    }

    @PreDestroy
    void shutdown() {
        pool.shutdownNow();
    }

    private AnalyzerProperties.Exec cfg() {
        return props.getExec();
    }

    private java.nio.file.Path evidenceRoot() {
        String d = cfg().getEvidenceDir();
        return d == null || d.isBlank() ? java.nio.file.Paths.get(props.getWorkspaceDir(), "evidence") : java.nio.file.Paths.get(d);
    }

    // ================================================================== create

    /**
     * body: envId, mode (AUTO/ASSIST/MANUAL), kind (OFFICIAL/TRIAL), tcIds[], scenarioIds[], options {ai: ON/OFF/AUTO,
     * aiRequest, aiAnalyze, aiAutoConfirm, baseline, methodOverride {tcId: METHOD}}, sourceRunId, retestDefectId.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> create(String project, Map<String, Object> body, String user) {
        if (!cfg().isEnabled()) {
            throw new AnalyzerException(ErrorCode.EXEC_002, "테스트 실행 기능이 꺼져 있습니다 (analyzer.exec.enabled)");
        }
        String mode = upper(body.get("mode"), "AUTO");
        String kind = upper(body.get("kind"), "OFFICIAL");
        if (!Set.of("AUTO", "ASSIST", "MANUAL").contains(mode) || !Set.of("OFFICIAL", "TRIAL").contains(kind)) {
            throw new AnalyzerException(ErrorCode.API_001, "mode=AUTO|ASSIST|MANUAL, kind=OFFICIAL|TRIAL");
        }
        Long envId = body.get("envId") == null || String.valueOf(body.get("envId")).isBlank() ? null
                : Long.valueOf(String.valueOf(body.get("envId")));
        if (envId != null && envs.activeEnv(envId, project) == null) {
            throw new AnalyzerException(ErrorCode.EXEC_002, "사용할 수 없는 테스트 환경: " + envId);
        }
        List<String> tcIds = targets(project, (List<Object>) body.getOrDefault("tcIds", List.of()),
                (List<Object>) body.getOrDefault("scenarioIds", List.of()));
        if (tcIds.isEmpty()) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "실행할 TC를 선택하세요");
        }
        if (order != null && !Boolean.TRUE.equals(body.get("keepOrder"))) {
            tcIds = new ArrayList<>(order.sort(project, tcIds)); // screen by screen: 조회 → 등록 → 수정 → 엑셀 → 삭제 (or as saved)
        }
        if (tcIds.size() > cfg().getMaxTcsPerRun()) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "한 번에 최대 " + cfg().getMaxTcsPerRun() + "건까지 실행할 수 있습니다");
        }
        if (envId == null && !"MANUAL".equals(mode) && !unitOnly("c.TC_ID IN (:ids)", new MapSqlParameterSource("ids", tcIds))) {
            throw new AnalyzerException(ErrorCode.EXEC_002, "자동·보조 실행에는 테스트 환경이 필요합니다");
        }
        // spec freeze + eligibility (6.1)
        List<Map<String, Object>> frozen = new ArrayList<>();
        List<Map<String, Object>> skipped = new ArrayList<>();
        for (String tc : tcIds) {
            Map<String, Object> row = tcRow(tc);
            String status = String.valueOf(row.get("TC_STATUS"));
            String reason = null;
            if ("RETIRED".equals(status)) {
                reason = "폐기된 TC";
            } else if ("OFFICIAL".equals(kind) && !"READY".equals(status)) {
                reason = "정식 실행은 확정(READY) TC만 가능 — 현재 " + status;
            } else if ("TRIAL".equals(kind) && "DRAFT".equals(status) && !cfg().isAllowTrialOnDraft()) {
                reason = "초안 TC 시험 실행이 허용되지 않음";
            }
            if (reason != null) {
                skipped.add(Map.of("tcId", tc, "reason", reason));
                continue;
            }
            Map<String, Object> spec = specs.export(tc);
            spec.put("stale", "Y".equals(row.get("STALE_YN")));
            frozen.add(spec);
        }
        if (frozen.isEmpty()) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "실행 가능한 TC가 없습니다: " + skipped);
        }
        Map<String, Object> options = body.get("options") instanceof Map<?, ?> o ? new LinkedHashMap<>((Map<String, Object>) o)
                : new LinkedHashMap<>();
        options.putIfAbsent("ai", "AUTO");
        if (body.get("retestDefectId") != null) {
            options.put("retestDefectId", body.get("retestDefectId"));
        }
        Map<String, Object> scope = new LinkedHashMap<>();
        scope.put("tcIds", frozen.stream().map(s -> s.get("tcId")).toList());
        scope.put("scenarioIds", body.getOrDefault("scenarioIds", List.of()));
        scope.put("skipped", skipped);
        Long source = body.get("sourceRunId") == null ? null : Long.valueOf(String.valueOf(body.get("sourceRunId")));
        // analysis RUN of the run: the one the screen chose, else the RUN of the first scenario's flow
        Long analysisRun = ExecStore.runParam(body.get("analysisRunId"));
        if (analysisRun == null) {
            analysisRun = store.analysisRunOfScenario(String.valueOf(frozen.get(0).get("scenarioId")));
        }
        long runId = store.insertRun(project, envId, kind, mode, scope, options, frozen.size(), source, analysisRun, user);
        int seq = 0;
        try {
            for (Map<String, Object> spec : frozen) {
                String resultId = store.nextResultId();
                // a UI TC in AUTO runs its action steps as API calls (waitForResponse); screen-only checks wait for a person
                String tcMode = mode;
                Map<String, Object> v = new LinkedHashMap<>();
                v.put("id", resultId);
                v.put("tc", spec.get("tcId"));
                v.put("st", "QUEUED");
                v.put("ex", user);
                v.put("run", runId);
                v.put("p", project);
                v.put("sc", spec.get("scenarioId"));
                v.put("ver", spec.get("specVersion") == null ? 0 : spec.get("specVersion"));
                v.put("spec", JsonUtil.toJson(spec));
                v.put("stale", Boolean.TRUE.equals(spec.get("stale")) ? "Y" : "N");
                v.put("env", envId);
                v.put("mode", tcMode);
                v.put("kind", kind);
                v.put("seq", ++seq);
                v.put("jv", ExpectedJudge.VERSION);
                v.put("sum", null);
                v.put("detail", null);
                v.put("end", null);
                v.put("ms", null);
                v.put("ev", null);
                v.put("execDate", null);
                store.insertResult(v);
                if (options.get("retestDefectId") != null) {
                    store.jdbc().update("INSERT INTO TB_TEST_DEFECT_RESULT (DEFECT_ID, RESULT_ID, RELATION, REG_ID) VALUES (:d, :r, 'RETEST', :u)",
                            new MapSqlParameterSource("d", options.get("retestDefectId")).addValue("r", resultId).addValue("u", user));
                }
            }
        } catch (RuntimeException e) {
            store.runStatus(runId, "FAILED", "실행 준비 실패: " + e.getMessage());
            throw e;
        }
        submit(runId);
        Map<String, Object> out = new LinkedHashMap<>(get(runId));
        out.put("skipped", skipped);
        return out;
    }

    private List<String> targets(String project, List<Object> tcIds, List<Object> scenarioIds) {
        Set<String> out = new LinkedHashSet<>();
        for (Object s : scenarioIds) {
            out.addAll(store.jdbc().queryForList("SELECT c.TC_ID FROM TEST_CASE_SPEC c JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID "
                    + "WHERE c.SCENARIO_ID = :s AND s.PROJECT_CODE = :p AND c.STATUS <> 'RETIRED' ORDER BY c.TC_NO",
                    new MapSqlParameterSource("s", String.valueOf(s)).addValue("p", project), String.class));
        }
        for (Object t : tcIds) {
            out.add(String.valueOf(t));
        }
        return new ArrayList<>(out);
    }

    private Map<String, Object> tcRow(String tcId) {
        List<Map<String, Object>> r = store.jdbc().queryForList("SELECT c.STATUS AS TC_STATUS, s.STALE_YN, s.PROJECT_CODE FROM TEST_CASE_SPEC c "
                + "JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID WHERE c.TC_ID = :t", Map.of("t", tcId));
        if (r.isEmpty()) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "TC 없음: " + tcId);
        }
        return r.get(0);
    }

    // ================================================================== read

    public Map<String, Object> get(long runId) {
        Map<String, Object> r = store.findRun(runId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "실행 작업 없음: " + runId);
        }
        r.put("scope", JsonUtil.toMap(String.valueOf(r.getOrDefault("scopeJson", "{}"))));
        r.put("options", r.get("optionsJson") == null ? Map.of() : JsonUtil.toMap(String.valueOf(r.get("optionsJson"))));
        r.put("precheck", r.get("precheckJson") == null ? null : JsonUtil.toMap(String.valueOf(r.get("precheckJson"))));
        r.remove("scopeJson");
        r.remove("optionsJson");
        r.remove("precheckJson");
        r.put("active", active.contains(runId));
        return r;
    }

    public Map<String, Object> list(String project, int limit) {
        return list(project, limit, null);
    }

    public Map<String, Object> list(String project, int limit, Long analysisRunId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runs", store.listRuns(project, Math.max(1, Math.min(limit, 200)), analysisRunId).stream().map(r -> {
            r.remove("scopeJson");
            r.remove("precheckJson");
            r.put("active", active.contains(ExecStore.n(r.get("execRunId"))));
            return r;
        }).toList());
        out.put("ai", ExecAi.create(props, lease, "AUTO").info());
        return out;
    }

    public Map<String, Object> results(long runId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("run", get(runId));
        out.put("results", store.resultsOfRun(runId));
        return out;
    }

    // ================================================================== control

    public Map<String, Object> cancel(long runId, String user) {
        Map<String, Object> r = get(runId);
        String st = String.valueOf(r.get("status"));
        if (Set.of("DONE", "CANCELLED", "FAILED").contains(st)) {
            throw new AnalyzerException(ErrorCode.EXEC_003, "이미 끝난 실행 작업입니다 (" + st + ")");
        }
        store.requestCancel(runId);
        if (!active.contains(runId)) {
            // nothing running: close the queued / waiting results now
            for (Map<String, Object> res : store.resultsOfRun(runId)) {
                String s = String.valueOf(res.get("execStatus"));
                if (Set.of("QUEUED", "RUNNING", "WAITING").contains(s)) {
                    store.finishResult(String.valueOf(res.get("resultId")), "BLOCK", "실행 작업 취소 (" + user + ")", null, null,
                            Map.of("cancelledBy", user), null);
                }
            }
            store.recount(runId);
            store.runStatus(runId, "CANCELLED", "취소: " + user);
        }
        return get(runId);
    }

    /** New run with the FAIL / BLOCK TCs of a finished run (same env, mode and options). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> rerun(long runId, Map<String, Object> body, String user) {
        Map<String, Object> r = get(runId);
        boolean all = body != null && Boolean.TRUE.equals(body.get("all"));
        List<Object> tcIds = new ArrayList<>();
        for (Map<String, Object> res : store.resultsOfRun(runId)) {
            String s = String.valueOf(res.get("execStatus"));
            if (all || "FAIL".equals(s) || "BLOCK".equals(s)) {
                tcIds.add(res.get("tcId"));
            }
        }
        if (tcIds.isEmpty()) {
            throw new AnalyzerException(ErrorCode.EXEC_001, "다시 실행할 FAIL/BLOCK TC가 없습니다");
        }
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("envId", body != null && body.get("envId") != null ? body.get("envId") : r.get("envId"));
        b.put("mode", body != null && body.get("mode") != null ? body.get("mode") : r.get("execMode"));
        b.put("kind", body != null && body.get("kind") != null ? body.get("kind") : r.get("runKind"));
        b.put("options", body != null && body.get("options") != null ? body.get("options") : r.get("options"));
        b.put("tcIds", tcIds);
        b.put("sourceRunId", runId);
        b.put("analysisRunId", r.get("analysisRunId"));
        return create(String.valueOf(r.get("projectCode")), b, user);
    }

    // ================================================================== processing

    private void submit(long runId) {
        pool.submit(() -> {
            try {
                process(runId);
            } catch (RuntimeException e) {
                log.error("exec run {} failed", runId, e);
                store.runStatus(runId, "FAILED", "실행 오류: " + e.getMessage());
            }
        });
    }

    private ReentrantLock lockOf(Long envId) {
        return envLocks.computeIfAbsent(envId == null ? -1L : envId, k -> new ReentrantLock());
    }

    @SuppressWarnings("unchecked")
    private void process(long runId) {
        Map<String, Object> run = store.findRun(runId);
        if (run == null) {
            return;
        }
        Long envId = run.get("envId") == null ? null : ExecStore.n(run.get("envId"));
        ReentrantLock lock = lockOf(envId);
        lock.lock();
        active.add(runId);
        try {
            String mode = String.valueOf(run.get("execMode"));
            Map<String, Object> options = run.get("optionsJson") == null ? Map.of() : JsonUtil.toMap(String.valueOf(run.get("optionsJson")));
            EnvRuntime env = null;
            if (envId != null && !unitOnly("c.TC_ID IN (SELECT r.TC_ID FROM TEST_EXEC_RESULT r WHERE r.EXEC_RUN_ID = :r)", new MapSqlParameterSource("r", runId))) {
                store.runStatus(runId, "PRECHECK", null);
                Map<String, Object> check;
                try {
                    check = envs.check(envId);
                } catch (RuntimeException e) {
                    check = Map.of("ok", false, "steps", List.of(Map.of("key", "SERVER", "result", "FAIL", "message", String.valueOf(e.getMessage()))));
                }
                store.runPrecheck(runId, check);
                String fail = precheckFail(check);
                if (fail != null && !"MANUAL".equals(mode)) {
                    for (Map<String, Object> res : store.resultsOfRun(runId)) {
                        if ("QUEUED".equals(res.get("execStatus"))) {
                            store.finishResult(String.valueOf(res.get("resultId")), "BLOCK", "환경 사전 점검 실패: " + fail, null, null,
                                    Map.of("precheck", check), null);
                        }
                    }
                    store.recount(runId);
                    store.runStatus(runId, "FAILED", "환경 사전 점검 실패: " + fail);
                    return;
                }
                env = EnvRuntime.of(envs.get(envId), envs.secretValues(envId), props);
            }
            store.runStatus(runId, "RUNNING", null);
            ExecAi ai = ExecAi.create(props, lease, String.valueOf(options.getOrDefault("ai", "AUTO")));
            for (Map<String, Object> res : store.resultsOfRun(runId)) {
                if (!"QUEUED".equals(res.get("execStatus"))) {
                    continue;
                }
                String resultId = String.valueOf(res.get("resultId"));
                if (store.cancelRequested(runId)) {
                    store.finishResult(resultId, "BLOCK", "실행 작업 취소", null, null, Map.of(), null);
                    continue;
                }
                runTc(resultId, null, env, ai, options, runId);
                store.recount(runId);
            }
            finalizeRun(runId);
        } finally {
            active.remove(runId);
            lock.unlock();
        }
    }

    /** JUnit tests need no running target system, so its state does not matter. */
    private boolean unitOnly(String where, MapSqlParameterSource p) {
        Long other = store.jdbc().queryForObject("SELECT COUNT(*) FROM TEST_CASE_SPEC c WHERE c.EXEC_CHANNEL <> 'UNIT' AND " + where, p, Long.class);
        return other != null && other == 0;
    }

    private static String precheckFail(Map<String, Object> check) {
        if (check.get("steps") instanceof List<?> steps) {
            for (Object o : steps) {
                if (o instanceof Map<?, ?> s && "FAIL".equals(s.get("result")) && ("SERVER".equals(s.get("key")) || "LOGIN".equals(s.get("key")))) {
                    return s.get("label") != null ? s.get("label") + " - " + s.get("message") : String.valueOf(s.get("message"));
                }
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private TcRunner.Outcome runTc(String resultId, Map<String, Object> state, EnvRuntime env, ExecAi ai, Map<String, Object> options, long runId) {
        Map<String, Object> res = store.findResult(resultId);
        Map<String, Object> spec = JsonUtil.toMap(String.valueOf(res.get("specJson")));
        String mode = String.valueOf(res.get("execMode"));
        store.resultStatus(resultId, "RUNNING");
        long t0 = System.currentTimeMillis();
        long before = res.get("elapsedMs") == null ? 0 : ExecStore.n(res.get("elapsedMs"));
        TcRunner.Sink sink = new TcRunner.Sink() {
            @Override
            public void step(Map<String, Object> step) {
                store.insertStep(resultId, step);
            }

            @Override
            public void query(int stepSeq, Map<String, Object> query) {
                store.insertQuery(resultId, stepSeq, query);
            }

            @Override
            public void waiting(String stateJson) {
                store.saveState(resultId, stateJson);
                store.jdbc().update("UPDATE TEST_EXEC_RESULT SET ELAPSED_MS = :ms WHERE RESULT_ID = :id",
                        new MapSqlParameterSource("ms", before + System.currentTimeMillis() - t0).addValue("id", resultId));
            }

            @Override
            public void finish(String status, String summary, Integer failStep, Map<String, Object> context, Map<String, Object> detail,
                               Map<String, Object> aiAnalysis) {
                if ("BATCH".equals(spec.get("channel")) || "UNIT".equals(spec.get("channel")) || TcRunner.expectsApi(spec)) {
                    pageEvidence(this, resultId, status, summary); // before the result is finished: whoever sees it finished sees its evidence
                }
                store.finishResult(resultId, status, summary, failStep, context, detail, before + System.currentTimeMillis() - t0);
                if (aiAnalysis != null) {
                    store.saveAiAnalysis(resultId, aiAnalysis);
                }
                afterFinish(resultId, status);
            }

            @Override
            public List<Map<String, Object>> recordedSteps() {
                return store.steps(resultId);
            }

            @Override
            public List<Map<String, Object>> recordedQueries() {
                return store.queries(resultId);
            }

            @Override
            public void diff(int stepSeq, com.testmanager.analyzer.exec.engine.DbSnapshot.Diff d) {
                store.insertDiff(resultId, stepSeq, d);
            }

            @Override
            public java.nio.file.Path evidenceDir() {
                return evidenceRoot().resolve("result").resolve(resultId.replaceAll("[^A-Za-z0-9_-]", "_")).resolve("run-" + System.currentTimeMillis());
            }

            @Override
            public void evidence(int stepSeq, String kind, String filePath) {
                try {
                    java.nio.file.Path f = java.nio.file.Paths.get(filePath);
                    if (!java.nio.file.Files.isRegularFile(f)) {
                        return;
                    }
                    byte[] bytes = java.nio.file.Files.readAllBytes(f);
                    String sha = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
                    String name = f.getFileName().toString();
                    store.insertEvidence("RESULT", resultId, stepSeq, kind, f.toAbsolutePath().toString(), name,
                            name.endsWith(".png") ? "image/png" : name.endsWith(".json") ? "application/json"
                                    : name.endsWith(".xml") ? "application/xml" : name.endsWith(".java") ? "text/plain" : "text/html", bytes.length, sha, "RUNNER");
                } catch (java.io.IOException | java.security.NoSuchAlgorithmException e) {
                    log.warn("evidence {} of {} not stored: {}", filePath, resultId, e.toString());
                }
            }
        };
        int seq = ExecStore.n(res.get("seqInRun")) > 0 ? (int) ExecStore.n(res.get("seqInRun")) : 1;
        try {
            spec.putIfAbsent("tcKey", res.get("tcKey"));
            TcRunner runner = new TcRunner(spec, mode, env, ai, cfg(), options, sink, () -> store.cancelRequested(runId));
            if ("AUTO".equals(mode) && "UI".equals(spec.get("channel")) && env != null) {
                com.testmanager.analyzer.exec.engine.UiDriver.Factory f = com.testmanager.analyzer.exec.engine.PlaywrightBridge.factory(cfg().getPlaywright());
                if (f != null) {
                    runner.withUi(f, uiTargets.resolve(String.valueOf(res.get("projectCode")), spec));
                }
            }
            if ("BATCH".equals(spec.get("channel")) && env != null) {
                AnalyzerProperties.Target rules = settings.resolve(String.valueOf(res.get("projectCode")), null, null).settings().getTarget();
                if (com.testmanager.analyzer.exec.engine.BatchRules.brokenCheck(rules)) {
                    throw new IllegalStateException("규칙 target.environment-check의 형식이 잘못됨 (GET 주소 => 문구)");
                }
                runner.withBatch(com.testmanager.analyzer.exec.engine.BatchRules.of(rules), mail);
            }
            if ("UNIT".equals(spec.get("channel"))) {
                runner.withUnit((c, dir) -> units.run(String.valueOf(res.get("projectCode")), List.of(c), dir, true));
            }
            if (TcRunner.expectsApi(spec)) {
                runner.withApi(com.testmanager.analyzer.exec.engine.ApiExpect.Rules.of(
                        settings.resolve(String.valueOf(res.get("projectCode")), null, null).settings().getTarget()));
            }
            return runner.run(state, seq);
        } catch (RuntimeException e) {
            log.warn("TC {} ({}) failed in the runner", res.get("tcId"), resultId, e);
            store.finishResult(resultId, "BLOCK", "실행기 오류: " + e.getMessage(), null, null, Map.of("error", String.valueOf(e)),
                    before + System.currentTimeMillis() - t0);
            return new TcRunner.Outcome("BLOCK", e.getMessage());
        }
    }

    /** Page, capture and original of a finished batch or API TC. A failure here never changes the verdict. */
    private void pageEvidence(TcRunner.Sink sink, String resultId, String status, String summary) {
        try {
            java.nio.file.Path dir = sink.evidenceDir();
            Map<String, Object> result = new LinkedHashMap<>(store.findResult(resultId));
            result.put("execStatus", status);
            result.put("resultSummary", summary);
            result.put("endDate", java.time.LocalDateTime.now().toString());
            String name = PageEvidence.write(dir, result, store.steps(resultId), store.diffs(resultId));
            String failed = com.testmanager.analyzer.exec.engine.PlaywrightBridge.capture(cfg().getPlaywright(), dir.resolve(name + ".html"),
                    dir.resolve(name + ".png"));
            if (failed == null) {
                sink.evidence(1, "SCREENSHOT", dir.resolve(name + ".png").toString());
            } else {
                log.warn("evidence page of {}: {}", resultId, failed);
            }
            sink.evidence(1, "FILE", dir.resolve(name + ".html").toString());
            sink.evidence(1, "FILE", dir.resolve(name + ".json").toString());
        } catch (java.io.IOException | RuntimeException e) {
            log.warn("evidence page of {} not stored: {}", resultId, e.toString());
        }
    }

    /** Retest of a defect: a PASS fills RETEST_RESULT_ID (the verifier then closes it). */
    private void afterFinish(String resultId, String status) {
        if ("PASS".equals(status)) {
            store.jdbc().update("UPDATE TEST_DEFECT_MGMT d SET RETEST_RESULT_ID = :r WHERE DEFECT_ID IN (SELECT DEFECT_ID FROM TB_TEST_DEFECT_RESULT "
                    + "WHERE RESULT_ID = :r AND RELATION = 'RETEST')", Map.of("r", resultId));
        }
    }

    private void finalizeRun(long runId) {
        Map<String, Object> c = store.recount(runId);
        if (store.cancelRequested(runId)) {
            for (Map<String, Object> res : store.resultsOfRun(runId)) {
                if ("WAITING".equals(res.get("execStatus"))) {
                    store.finishResult(String.valueOf(res.get("resultId")), "BLOCK", "실행 작업 취소", null, null, Map.of(), null);
                }
            }
            store.recount(runId);
            store.runStatus(runId, "CANCELLED", null);
        } else if (ExecStore.n(c.get("wait")) > 0) {
            store.runStatus(runId, "WAITING_USER", null);
        } else if (ExecStore.n(c.get("pending")) == 0) {
            store.runStatus(runId, "DONE", null);
        }
    }

    /**
     * Continues a WAITING TC after its waiting step was judged (state already advanced by the caller).
     * Runs on the worker pool; the run's status follows.
     */
    @SuppressWarnings("unchecked")
    public void resume(String resultId) {
        Map<String, Object> res = store.findResult(resultId);
        long runId = ExecStore.n(res.get("execRunId"));
        pool.submit(() -> {
            Map<String, Object> run = store.findRun(runId);
            Long envId = run.get("envId") == null ? null : ExecStore.n(run.get("envId"));
            ReentrantLock lock = lockOf(envId);
            lock.lock();
            try {
                Map<String, Object> cur = store.findResult(resultId);
                if (!"WAITING".equals(cur.get("execStatus")) || cur.get("stateJson") == null) {
                    return;
                }
                Map<String, Object> options = run.get("optionsJson") == null ? Map.of() : JsonUtil.toMap(String.valueOf(run.get("optionsJson")));
                EnvRuntime env = envId == null ? null : EnvRuntime.of(envs.get(envId), envs.secretValues(envId), props);
                ExecAi ai = ExecAi.create(props, lease, String.valueOf(options.getOrDefault("ai", "AUTO")));
                runTc(resultId, JsonUtil.toMap(String.valueOf(cur.get("stateJson"))), env, ai, options, runId);
                if (!active.contains(runId)) {
                    finalizeRun(runId);
                }
            } catch (RuntimeException e) {
                log.error("resume {} failed", resultId, e);
                store.finishResult(resultId, "BLOCK", "재개 오류: " + e.getMessage(), null, null, Map.of(), null);
                store.recount(runId);
            } finally {
                lock.unlock();
            }
        });
    }

    // ================================================================== restart / timeout (6.5)

    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        try {
            int n = store.jdbc().update("UPDATE TEST_EXEC_RESULT SET EXEC_STATUS = 'BLOCK', END_DATE = SYSTIMESTAMP, STATE_JSON = NULL, "
                    + "RESULT_SUMMARY = '서버 재시작으로 실행 중단' WHERE EXEC_STATUS = 'RUNNING'", Map.of());
            List<Long> runs = store.jdbc().queryForList("SELECT EXEC_RUN_ID FROM TB_TEST_EXEC_RUN WHERE STATUS IN ('QUEUED', 'PRECHECK', 'RUNNING') "
                    + "ORDER BY EXEC_RUN_ID", Map.of(), Long.class);
            for (Long id : runs) {
                store.recount(id);
                submit(id);
            }
            if (n > 0 || !runs.isEmpty()) {
                log.info("exec recovery: {} running results blocked, {} runs resubmitted", n, runs.size());
            }
        } catch (RuntimeException e) {
            log.warn("exec recovery skipped: {}", e.getMessage());
        }
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 120_000)
    public void expireWaiting() {
        try {
            List<Map<String, Object>> rows = store.jdbc().queryForList("SELECT x.RESULT_ID, x.EXEC_RUN_ID FROM TEST_EXEC_RESULT x WHERE x.EXEC_STATUS = 'WAITING' "
                    + "AND NOT EXISTS (SELECT 1 FROM TB_TEST_EXEC_STEP s WHERE s.RESULT_ID = x.RESULT_ID "
                    + "AND s.STARTED_AT > SYSTIMESTAMP - NUMTODSINTERVAL(:m, 'MINUTE'))",
                    Map.of("m", Math.max(5, cfg().getUserWaitMinutes())));
            Set<Long> runs = new LinkedHashSet<>();
            for (Map<String, Object> r : rows) {
                String id = String.valueOf(r.get("RESULT_ID"));
                store.jdbc().update("UPDATE TB_TEST_EXEC_STEP SET STATUS = 'BLOCK', USER_NOTE = '대기 시간 초과' WHERE RESULT_ID = :id "
                        + "AND STATUS = 'WAITING_USER'", Map.of("id", id));
                store.finishResult(id, "BLOCK", "사람 확인 대기 시간 초과 (" + cfg().getUserWaitMinutes() + "분)", null, null, Map.of(), null);
                if (r.get("EXEC_RUN_ID") != null) {
                    runs.add(ExecStore.n(r.get("EXEC_RUN_ID")));
                }
            }
            for (Long id : runs) {
                if (!active.contains(id)) {
                    finalizeRun(id);
                }
            }
        } catch (RuntimeException e) {
            log.debug("wait expiry skipped: {}", e.getMessage());
        }
    }

    // ================================================================== helpers

    private static String upper(Object o, String d) {
        return o == null || String.valueOf(o).isBlank() ? d : String.valueOf(o).strip().toUpperCase();
    }
}
