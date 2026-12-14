package com.testmanager.analyzer.testgen.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.ai.llm.GpuLease;
import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.ai.TestGenAi;
import com.testmanager.analyzer.testgen.ai.TestGenPrompts;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.userflow.HitlException;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

/**
 * Generation jobs (step4 12.1, API 1–4): one job at a time on a single worker, flows processed in
 * order with progress and cancel at flow boundaries, AI failures isolated per flow.
 */
@Slf4j
@Service
public class TestGenRunService {

    /** API 1 body. */
    public record RunRequest(String scope, List<Long> uflowIds, String changedSince, String mode, String aiMode, Integer maxCases,
                             Long expectedLockVersion, Long unitRunId, String unitId, List<String> moduleCodes, Boolean reviveRetired) {

        public RunRequest(String scope, List<Long> uflowIds, String changedSince, String mode, String aiMode, Integer maxCases,
                          Long expectedLockVersion, Long unitRunId, String unitId, List<String> moduleCodes) {
            this(scope, uflowIds, changedSince, mode, aiMode, maxCases, expectedLockVersion, unitRunId, unitId, moduleCodes, null);
        }

        public RunRequest(String scope, List<Long> uflowIds, String changedSince, String mode, String aiMode, Integer maxCases,
                          Long expectedLockVersion, Long unitRunId, String unitId) {
            this(scope, uflowIds, changedSince, mode, aiMode, maxCases, expectedLockVersion, unitRunId, unitId, null);
        }

        public RunRequest(String scope, List<Long> uflowIds, String changedSince, String mode, String aiMode, Integer maxCases,
                          Long expectedLockVersion) {
            this(scope, uflowIds, changedSince, mode, aiMode, maxCases, expectedLockVersion, null, null, null);
        }
    }

    /** Test seam: builds the LLM client of a job (null when AI is off). */
    public interface LlmFactory {
        LlmClient create(AnalyzerProperties.Ai ai);
    }

    private final AnalyzerProperties props;
    private final TestSpecMapper mapper;
    private final FlowGenerator generator;
    private final GpuLease lease;
    private final com.testmanager.analyzer.system.doc.SystemDocService docs;
    private final com.testmanager.analyzer.system.unit.FunctionUnitService units;
    private final com.testmanager.analyzer.system.ModuleScopeService moduleScope;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "testgen-worker");
        t.setDaemon(true);
        return t;
    });
    private volatile LlmFactory llmFactory = LlmClients::create;

    public TestGenRunService(AnalyzerProperties props, TestSpecMapper mapper, FlowGenerator generator, GpuLease lease,
                             com.testmanager.analyzer.system.doc.SystemDocService docs,
                             com.testmanager.analyzer.system.unit.FunctionUnitService units,
                             com.testmanager.analyzer.system.ModuleScopeService moduleScope) {
        this.moduleScope = moduleScope;
        this.docs = docs;
        this.units = units;
        this.props = props;
        this.mapper = mapper;
        this.generator = generator;
        this.lease = lease;
    }

    public void setLlmFactory(LlmFactory f) {
        this.llmFactory = f;
    }

    @PreDestroy
    void stop() {
        worker.shutdownNow();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void failOrphans() {
        try {
            int n = mapper.failOrphanRuns();
            if (n > 0) {
                log.warn("{} interrupted test generation run(s) marked FAILED", n);
            }
        } catch (RuntimeException e) {
            log.warn("testgen orphan cleanup skipped: {}", e.toString());
        }
    }

    // 1
    public synchronized Map<String, Object> create(String projectCode, RunRequest req, String user) {
        requireUser(user);
        AnalyzerProperties.Testgen tg = props.getTestgen();
        if (!tg.isEnabled()) {
            throw new AnalyzerException(ErrorCode.TGEN_007, "4단계 테스트 생성 기능이 꺼져 있음 (analyzer.testgen.enabled)");
        }
        String scope = req.scope() == null ? (req.uflowIds() != null && !req.uflowIds().isEmpty() ? "FLOWS" : "PROJECT") : req.scope();
        String mode = req.mode() == null ? "NEW" : req.mode();
        if (!List.of("FLOWS", "PROJECT", "CHANGED_SINCE", "UNIT", "MODULE").contains(scope) || !List.of("NEW", "REGENERATE").contains(mode)) {
            throw new AnalyzerException(ErrorCode.API_001, "scope 또는 mode 값 오류");
        }
        if ("FLOWS".equals(scope) && (req.uflowIds() == null || req.uflowIds().isEmpty())) {
            throw new AnalyzerException(ErrorCode.API_001, "scope=FLOWS에는 uflowIds가 필요함");
        }
        java.util.Set<String> unitFlows = null;
        if ("UNIT".equals(scope)) {
            if (req.unitRunId() == null || req.unitId() == null || req.unitId().isBlank()) {
                throw new AnalyzerException(ErrorCode.API_001, "scope=UNIT에는 unitRunId와 unitId가 필요함");
            }
            unitFlows = new java.util.HashSet<>(units.entryFlowHashes(req.unitRunId(), req.unitId().strip()));
            if (unitFlows.isEmpty()) {
                throw new AnalyzerException(ErrorCode.TGEN_002, "기능 단위 " + req.unitId() + "(RUN #" + req.unitRunId() + ")에서 시작하는 흐름 없음");
            }
        }
        java.util.Set<Long> moduleFlows = null;
        if ("MODULE".equals(scope)) {
            java.util.Set<String> want;
            try {
                want = moduleScope.requireCodes(projectCode, req.moduleCodes());
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, "scope=MODULE: " + e.getMessage());
            }
            moduleFlows = new java.util.HashSet<>();
            for (var en : moduleScope.confirmedFlowModules(projectCode).entrySet()) {
                if (want.contains(en.getValue())) {
                    moduleFlows.add(en.getKey());
                }
            }
            if (moduleFlows.isEmpty()) {
                throw new AnalyzerException(ErrorCode.TGEN_002, "업무 모듈 " + want + "에 속한 확정 흐름 없음");
            }
        }
        if (req.maxCases() != null && (req.maxCases() < 1 || req.maxCases() > 20)) {
            throw new AnalyzerException(ErrorCode.API_001, "maxCases는 1~20");
        }
        LocalDateTime since = null;
        if ("CHANGED_SINCE".equals(scope)) {
            try {
                since = LocalDateTime.parse(req.changedSince());
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, "changedSince 형식 오류 (yyyy-MM-ddTHH:mm:ss)");
            }
        }
        if (mapper.countActiveRuns() >= Math.max(1, tg.getMaxConcurrentRuns())) {
            throw new AnalyzerException(ErrorCode.TGEN_006, "다른 생성 작업이 실행 중");
        }
        List<Long> targets = new ArrayList<>();
        for (Map<String, Object> f : mapper.selectConfirmedFlows(projectCode, "FLOWS".equals(scope) ? req.uflowIds() : null, since)) {
            long uid = ((Number) f.get("uflowId")).longValue();
            if ((unitFlows == null || unitFlows.contains(String.valueOf(f.get("flowKeyHash")))) && (moduleFlows == null || moduleFlows.contains(uid))) {
                targets.add(((Number) f.get("uflowId")).longValue());
            }
        }
        if (targets.isEmpty()) {
            throw new AnalyzerException(ErrorCode.TGEN_002, "대상 확정 흐름 없음");
        }
        if (targets.size() > tg.getMaxFlowsPerRun()) {
            throw new AnalyzerException(ErrorCode.API_001, "대상 흐름 " + targets.size() + "건이 작업당 상한 " + tg.getMaxFlowsPerRun() + "건 초과");
        }
        boolean aiOn = req.aiMode() == null ? props.getAi().isEnabled() : "ON".equalsIgnoreCase(req.aiMode());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("projectCode", projectCode);
        r.put("scope", scope);
        r.put("mode", mode);
        r.put("requestJson", JsonUtil.toJson(req));
        r.put("aiMode", aiOn ? "ON" : "OFF");
        r.put("promptVer", tg.getPromptVersion());
        r.put("requestedBy", user);
        mapper.insertRun(r);
        long genRunId = ((Number) r.get("genRunId")).longValue();
        worker.submit(() -> execute(genRunId, projectCode, mode, user, aiOn, req, targets));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("genRunId", genRunId);
        out.put("targets", targets);
        return out;
    }

    void execute(long genRunId, String projectCode, String mode, String user, boolean aiOn, RunRequest req, List<Long> targets) {
        Map<String, Object> stats = new LinkedHashMap<>();
        int done = 0;
        int failed = 0;
        int skipped = 0;
        String status = "COMPLETED";
        String error = null;
        try {
            mapper.startRun(genRunId, targets.size());
            TestGenAi ai = ai(aiOn, stats, projectCode);
            FlowGenerator.Job job = new FlowGenerator.Job(genRunId, projectCode, mode, user, ai, req.maxCases(), req.expectedLockVersion(),
                    Boolean.TRUE.equals(req.reviveRetired()));
            Map<String, Integer> totals = new LinkedHashMap<>();
            for (Long uflowId : targets) {
                if ("Y".equals(mapper.findRunCancel(genRunId))) {
                    status = "CANCELLED";
                    break;
                }
                mapper.progressRun(genRunId, done, failed, uflowId);
                FlowGenerator.Outcome o = generator.process(job, uflowId);
                switch (o.status()) {
                    case "FAILED" -> failed++;
                    case "SKIPPED" -> {
                        skipped++;
                        done++;
                    }
                    default -> {
                        done++;
                        totals.merge(o.stats() != null && o.stats().containsKey("merge") ? "regenerated" : "created", 1, Integer::sum);
                    }
                }
                if (o.stats() != null) {
                    for (String k : List.of("cases", "sqlRule", "sqlAi", "sqlMissing", "piiReplaced", "bizCodeFallback")) {
                        if (o.stats().get(k) instanceof Number n) {
                            totals.merge(k, n.intValue(), Integer::sum);
                        }
                    }
                }
                mapper.progressRun(genRunId, done, failed, null);
            }
            stats.putAll(totals);
            stats.put("skipped", skipped);
            stats.put("ai", ai.stats());
            if (!"CANCELLED".equals(status)) {
                status = failed == 0 ? "COMPLETED" : done - skipped > 0 || skipped > 0 ? "PARTIAL" : "FAILED";
            }
        } catch (RuntimeException e) {
            log.warn("testgen run {} failed", genRunId, e);
            status = "FAILED";
            error = e instanceof AnalyzerException ae ? ae.getErrorCode().code() + ": " + e.getMessage() : e.toString();
        }
        try {
            mapper.finishRun(genRunId, status, JsonUtil.toJson(stats), error == null ? null : error.length() > 1000 ? error.substring(0, 1000) : error);
        } catch (RuntimeException e) {
            log.warn("testgen run {} finish update failed: {}", genRunId, e.toString());
        }
    }

    private TestGenAi ai(boolean aiOn, Map<String, Object> stats, String projectCode) {
        String context;
        try {
            context = docs.aiContext(projectCode);
        } catch (RuntimeException e) {
            context = "";
        }
        TestGenPrompts prompts = TestGenPrompts.load(props.getTestgen().getPromptVersion()).withSystemContext(context);
        if (!context.isEmpty()) {
            stats.put("systemContextChars", context.length());
        }
        TestGenAi.Store store = new TestGenAi.Store() {
            @Override
            public String findCache(String key) {
                String v = mapper.findCache(key, props.getAi().getCache().getTtlDays());
                if (v != null) {
                    mapper.hitCache(key);
                }
                return v;
            }

            @Override
            public void putCache(String key, TestGenPrompts.Pass pass, String promptVer, String model, String json) {
                mapper.insertCache(key, pass.name(), promptVer, model, json);
            }

            @Override
            public void log(Map<String, Object> row) {
                mapper.insertAiCallLog(row);
            }
        };
        AnalyzerProperties.Ai a = props.getTestgen().usesClaude() ? props.getAi().forClaude() : props.getAi();
        if (aiOn) {
            stats.put("aiProvider", props.getTestgen().usesClaude() ? "CLAUDE" : "LOCAL");
            stats.put("aiEngine", a.getEngine());
        }
        LlmCaller caller = null;
        if (aiOn) {
            try {
                LlmClient client = llmFactory.create(a);
                caller = new LlmCaller(client, a.getRetry().getMaxAttempts(), a.getRetry().getInitialBackoffMillis(),
                        a.getCircuitOpenAfter(), lease);
            } catch (RuntimeException e) {
                if (!props.getTestgen().isRuleFallback()) {
                    throw new AnalyzerException(ErrorCode.TGEN_009, "LLM 사용 불가: " + e.getMessage());
                }
                stats.put("aiUnavailable", e.getMessage());
            }
        }
        return new TestGenAi(a, props.getTestgen(), prompts, caller, store);
    }

    // 2
    public Map<String, Object> get(long genRunId) {
        Map<String, Object> r = mapper.findRun(genRunId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.TGEN_002, "생성 작업 없음: " + genRunId);
        }
        Map<String, Object> out = new LinkedHashMap<>(r);
        out.put("stats", JsonUtil.toMap((String) out.remove("statsJson")));
        out.put("current", out.remove("currentUflowId"));
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> i : mapper.selectItems(genRunId)) {
            Map<String, Object> m = new LinkedHashMap<>(i);
            m.put("summary", JsonUtil.toMap((String) m.remove("resultSummaryJson")));
            m.put("warnings", JsonUtil.toList((String) m.remove("warningsJson")));
            items.add(m);
        }
        out.put("items", items);
        return out;
    }

    // 3
    public void cancel(long genRunId, String user) {
        requireUser(user);
        get(genRunId);
        if (mapper.cancelRun(genRunId) != 1) {
            throw new AnalyzerException(ErrorCode.TGEN_007, "이미 끝난 작업은 취소할 수 없음");
        }
    }

    // 4
    public List<Map<String, Object>> list(String projectCode, int page, int size) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : mapper.selectRuns(projectCode, page * size, size)) {
            Map<String, Object> m = new LinkedHashMap<>(r);
            m.put("stats", JsonUtil.toMap((String) m.remove("statsJson")));
            out.add(m);
        }
        return out;
    }

    static void requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new HitlException(ErrorCode.API_001, "쓰기 요청에는 X-User 헤더가 필요함");
        }
    }
}
