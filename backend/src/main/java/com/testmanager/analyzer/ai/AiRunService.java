package com.testmanager.analyzer.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.testmanager.analyzer.ai.grounding.AiFacts;
import com.testmanager.analyzer.ai.grounding.Grounding;
import com.testmanager.analyzer.ai.grounding.GroundingBuilder;
import com.testmanager.analyzer.ai.grounding.SqlTables;
import com.testmanager.analyzer.ai.grounding.TokenEstimator;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.ai.persist.AiFactLoader;
import com.testmanager.analyzer.ai.persist.AiMapper;
import com.testmanager.analyzer.ai.prompt.PromptRegistry;
import com.testmanager.analyzer.ai.prompt.PromptSet;
import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.ai.structure.StructureBuilder;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.IssueFact;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.BatchWriter;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.JobQueue;

import lombok.extern.slf4j.Slf4j;

/**
 * Manual re-annotation jobs and the read side of the agent (design 14장). Jobs go through the same
 * single-worker {@link JobQueue} as RUNs, so AI work never overlaps another analysis (12.4).
 */
@Slf4j
@Service
public class AiRunService {

    public record AnnotateRequest(List<Long> flowIds, Boolean onlyUnfinished, String profile, String promptVersion,
                                  Boolean useCache, List<String> moduleCodes) {

        public AnnotateRequest(List<Long> flowIds, Boolean onlyUnfinished, String profile, String promptVersion, Boolean useCache) {
            this(flowIds, onlyUnfinished, profile, promptVersion, useCache, null);
        }
    }

    private final AnalyzerProperties props;
    private final AnalysisRunMapper runs;
    private final AiMapper ai;
    private final AiFactLoader loader;
    private final AiAnnotationStage stage;
    private final BatchWriter writer;
    private final JobQueue queue;
    private final com.testmanager.analyzer.system.ModuleScopeService moduleScope;
    private final Map<Long, AiProgress> jobs = new ConcurrentHashMap<>();
    private final Map<Long, Set<Long>> running = new ConcurrentHashMap<>();

    public AiRunService(AnalyzerProperties props, AnalysisRunMapper runs, AiMapper ai, AiFactLoader loader,
                        AiAnnotationStage stage, BatchWriter writer, JobQueue queue,
                        com.testmanager.analyzer.system.ModuleScopeService moduleScope) {
        this.moduleScope = moduleScope;
        this.props = props;
        this.runs = runs;
        this.ai = ai;
        this.loader = loader;
        this.stage = stage;
        this.writer = writer;
        this.queue = queue;
    }

    // ================================================================== jobs

    public Map<String, Object> annotateRun(long runId, AnnotateRequest req, String requestedBy) {
        RunRecord run = runs.findRun(runId);
        if (run == null) {
            throw new AnalyzerException(ErrorCode.API_004, "RUN " + runId + " 없음");
        }
        if (!"COMPLETED".equals(run.getStatus())) {
            throw new AnalyzerException(ErrorCode.API_001, "완료된 RUN만 재주석할 수 있음 (현재 " + run.getStatus() + ")");
        }
        AnnotateRequest r0 = req == null ? new AnnotateRequest(null, null, null, null, null) : req;
        validateOverrides(r0);
        if (r0.moduleCodes() != null && !r0.moduleCodes().isEmpty()) {
            // AI per business module (static analysis covers the whole system): the module's flows become the flow filter
            List<Long> inModules;
            try {
                inModules = moduleScope.runFlows(run.getProjectCode(), runId, r0.moduleCodes());
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, e.getMessage());
            }
            if (r0.flowIds() != null && !r0.flowIds().isEmpty()) {
                inModules = inModules.stream().filter(new HashSet<>(r0.flowIds())::contains).toList();
            }
            if (inModules.isEmpty()) {
                throw new AnalyzerException(ErrorCode.API_001, "업무 모듈 " + r0.moduleCodes() + "에 속한 흐름이 없음");
            }
            r0 = new AnnotateRequest(inModules, r0.onlyUnfinished(), r0.profile(), r0.promptVersion(), r0.useCache(), r0.moduleCodes());
        }
        final AnnotateRequest r = r0;
        Set<Long> targets = new LinkedHashSet<>();
        if (Boolean.TRUE.equals(r.onlyUnfinished())) {
            targets.addAll(ai.selectFlowIdsNotIn(runId, "DONE"));
            if (r.flowIds() != null && !r.flowIds().isEmpty()) {
                targets.retainAll(new HashSet<>(r.flowIds()));
            }
        } else if (r.flowIds() != null && !r.flowIds().isEmpty()) {
            targets.addAll(r.flowIds());
        }
        boolean all = targets.isEmpty() && !Boolean.TRUE.equals(r.onlyUnfinished())
                && (r.flowIds() == null || r.flowIds().isEmpty());
        if (targets.isEmpty() && !all) {
            throw new AnalyzerException(ErrorCode.API_001, "재주석할 흐름이 없음");
        }
        synchronized (running) {
            Set<Long> busy = running.get(runId);
            if (busy != null && (all || busy.isEmpty() || busy.stream().anyMatch(targets::contains))) {
                throw new AnalyzerException(ErrorCode.API_002, "같은 흐름의 AI 작업이 진행 중");
            }
            running.put(runId, all ? Set.of() : Set.copyOf(targets));
        }
        AiProgress progress = new AiProgress();
        jobs.put(runId, progress);
        List<Long> flowIds = all ? null : new ArrayList<>(targets);
        try {
            queue.submit(() -> runJob(runId, flowIds, r, progress, requestedBy));
        } catch (AnalyzerException e) {
            running.remove(runId);
            throw e;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("flowIds", flowIds == null ? "ALL" : flowIds);
        out.put("state", progress.state);
        return out;
    }

    public Map<String, Object> annotateFlow(long flowId, AnnotateRequest req, String requestedBy) {
        long runId = runOf(flowId);
        AnnotateRequest r = req == null ? new AnnotateRequest(null, null, null, null, null) : req;
        return annotateRun(runId, new AnnotateRequest(List.of(flowId), false, r.profile(), r.promptVersion(), r.useCache()),
                requestedBy);
    }

    private void runJob(long runId, List<Long> flowIds, AnnotateRequest r, AiProgress progress, String requestedBy) {
        IssueCollector issues = new IssueCollector("AI_DONE", props.getIssue().getMaxPerCode());
        try {
            AiFacts facts = loader.load(runId);
            log.info("AI re-annotation of run {} ({} flows) requested by {}", runId, flowIds == null ? "all" : flowIds.size(),
                    requestedBy);
            stage.execute(runId, facts, flowIds, AiAnnotationStage.Mode.ON,
                    new AiAnnotationStage.Overrides(r.profile(), r.promptVersion(), r.useCache()), issues, progress);
        } catch (RuntimeException e) {
            log.error("AI re-annotation of run {} failed", runId, e);
            progress.state = "FAILED";
            progress.message = e.getClass().getSimpleName() + ": " + e.getMessage();
            progress.finishedAt = System.currentTimeMillis();
        } finally {
            running.remove(runId);
            try {
                writer.inTransaction(b -> {
                    for (IssueFact f : issues.issues()) {
                        b.add(m -> m.insertIssue(runId, f));
                    }
                });
            } catch (RuntimeException e) {
                log.warn("could not store AI issues of run {}: {}", runId, e.getMessage());
            }
        }
    }

    private void validateOverrides(AnnotateRequest r) {
        try {
            if (r.profile() != null) {
                props.getAi().profile(r.profile());
            }
            if (r.promptVersion() != null) {
                PromptRegistry.load(r.promptVersion());
            }
        } catch (IllegalArgumentException e) {
            throw new AnalyzerException(ErrorCode.API_001, e.getMessage());
        }
    }

    public Map<String, Object> status(long runId) {
        if (runs.findRun(runId) == null) {
            throw new AnalyzerException(ErrorCode.API_004, "RUN " + runId + " 없음");
        }
        Map<String, Object> flows = new LinkedHashMap<>();
        for (Map<String, Object> r : ai.countFlowStatus(runId)) {
            flows.put(String.valueOf(r.get("status")), ((Number) r.get("count")).intValue());
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("flowStatus", flows);
        Object stats = JsonUtil.toMap(runs.findRun(runId).getStatsJson()).get("ai");
        out.put("stageStats", stats);
        AiProgress p = jobs.get(runId);
        out.put("job", p == null ? null : p.toMap());
        return out;
    }

    // ================================================================== reads

    public Map<String, Object> grounding(long flowId, int pass, Long methodId) {
        long runId = runOf(flowId);
        AiFacts facts = loader.load(runId);
        FlowFact flow = facts.flowById.get(flowId);
        GroundingBuilder gb = new GroundingBuilder(facts);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("flowId", flowId);
        out.put("pass", pass);
        Grounding g;
        if (pass == 1) {
            long mid = methodId != null ? methodId : flow.getEntryMethodId();
            if (flow.getSteps().stream().noneMatch(s -> Long.valueOf(mid).equals(s.getMethodId()))) {
                throw new AnalyzerException(ErrorCode.API_001, "메서드 " + mid + " 는 흐름 " + flowId + " 에 없음");
            }
            if (!facts.hasBody(mid)) {
                throw new AnalyzerException(ErrorCode.API_001, "메서드 " + mid + " 는 본문이 없어 Pass 1 대상이 아님");
            }
            out.put("methodId", mid);
            g = gb.method(mid, 0);
        } else if (pass == 2) {
            List<Grounding> chunks = gb.flow(flow, s -> view(facts, s), props.getAi().getPass2ChunkSteps(), List.of());
            g = chunks.get(0);
            out.put("chunks", chunks.size());
        } else {
            throw new AnalyzerException(ErrorCode.API_001, "pass는 1 또는 2");
        }
        out.put("tokens", g.tokens());
        out.put("trimmed", g.trimmed());
        out.put("maskedCount", g.maskedCount());
        out.put("grounding", g.json());
        Map<String, Object> ev = new LinkedHashMap<>();
        g.ids().all().forEach((id, e) -> ev.put(id, Map.of("type", e.type(), "key", String.valueOf(e.key()))));
        out.put("evidence", ev);
        return out;
    }

    private static GroundingBuilder.StepView view(AiFacts facts, FlowStep s) {
        String d = facts.storedDesc.get(s.getFlowId() + ":" + s.getStepSeq());
        return new GroundingBuilder.StepView(d == null ? s.getStepName() : d, s.isVerifyPoint() ? "Y" : "N");
    }

    public Map<String, Object> summary(long flowId) {
        Map<String, Object> flow = flow(flowId);
        Map<String, Object> s = ai.selectSummary(flowId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("flow", flow);
        if (s != null) {
            s.put("uiContext", JsonUtil.parse((String) s.remove("uiContextJson")));
            s.remove("mermaid");
        }
        out.put("summary", s);
        out.put("phases", ai.selectPhases(flowId));
        return out;
    }

    public List<Map<String, Object>> steps(long flowId) {
        flow(flowId);
        List<Map<String, Object>> rows = ai.selectStepsView(flowId);
        for (Map<String, Object> r : rows) {
            r.put("aiEvidence", JsonUtil.parse((String) r.remove("aiEvidenceJson")));
            String sql = (String) r.remove("sqlText");
            r.put("sqlTables", sql == null ? List.of() : new ArrayList<>(SqlTables.extract(sql)));
        }
        return rows;
    }

    /** Re-rendered from the stored rows so maxDepth / phase can change (design 10.3, 14장). */
    public String mermaid(long flowId, Integer maxDepth, Integer phase) {
        Map<String, Object> flow = flow(flowId);
        List<Map<String, Object>> rows = steps(flowId);
        List<FlowStructure.Node> nodes = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            String name = (String) r.get("stepName");
            String suggest = (String) r.get("verifySuggest");
            if (suggest == null) {
                suggest = "Y".equals(r.get("isVerifyPoint")) ? "Y" : "N";
            }
            @SuppressWarnings("unchecked")
            List<String> tables = (List<String>) r.get("sqlTables");
            nodes.add(new FlowStructure.Node(num(r.get("stepSeq")), r.get("parentStepSeq") == null ? null : num(r.get("parentStepSeq")),
                    num(r.get("callDepth")), StructureBuilder.className(name), name, (String) r.get("callKind"),
                    (String) r.get("sqlType"), tables,
                    StructureBuilder.label((String) r.get("aiBizTerm"), (String) r.get("aiDesc"), name), suggest));
        }
        List<FlowPhase> phases = ai.selectPhases(flowId);
        List<FlowStructure.Ui> ui = new ArrayList<>();
        Map<String, Object> s = ai.selectSummary(flowId);
        if (s != null && s.get("uiContextJson") != null) {
            for (Object o : JsonUtil.toList((String) s.get("uiContextJson"))) {
                Map<?, ?> m = (Map<?, ?>) o;
                ui.add(new FlowStructure.Ui((String) m.get("menuPath"), (String) m.get("role"), (String) m.get("event")));
            }
        }
        FlowStructure st = new FlowStructure((String) flow.get("entryType"), (String) flow.get("httpMethod"),
                (String) flow.get("urlPath"), ui, nodes, StructureBuilder.phases(phases));
        AnalyzerProperties.Ai cfg = props.getAi();
        return MermaidRenderer.render(st, maxDepth == null ? cfg.getMermaidMaxDepth() : maxDepth, cfg.getMermaidMaxSteps(), phase);
    }

    public Map<String, Object> health() {
        AnalyzerProperties.Ai cfg = props.getAi();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("enabled", cfg.isEnabled());
        out.put("engine", cfg.getEngine());
        out.put("baseUrl", cfg.getBaseUrl());
        out.put("pass1Profile", cfg.getPass1Profile());
        out.put("pass2Profile", cfg.getPass2Profile());
        Map<String, Object> profiles = new LinkedHashMap<>();
        cfg.getProfiles().forEach((k, p) -> profiles.put(k, Map.of("model", String.valueOf(p.getModel()), "numCtx", p.getNumCtx(),
                "concurrency", p.getConcurrency())));
        out.put("profiles", profiles);
        PromptSet ps = PromptRegistry.load(cfg.getPromptVersion());
        out.put("promptVersion", ps.version());
        out.put("promptHash", ps.hash());
        out.put("cache", Map.of("enabled", cfg.getCache().isEnabled(), "ttlDays", cfg.getCache().getTtlDays()));
        try {
            LlmClient c = LlmClients.create(cfg);
            LlmClient.Health h = c.health();
            out.put("up", h.up());
            out.put("models", h.models());
            out.put("error", h.error());
            out.put("missingModel", h.up() ? AiAnnotationStage.missingModel(h, cfg.profile(cfg.getPass1Profile()).getModel(),
                    cfg.profile(cfg.getPass2Profile()).getModel()) : null);
        } catch (LlmException e) {
            out.put("up", false);
            out.put("error", e.code().code() + " " + e.getMessage());
        }
        return out;
    }

    public Map<String, Object> calls(Long runId, String result, int page, int size) {
        int s = Math.max(1, Math.min(500, size));
        int p = Math.max(0, page);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("page", p);
        out.put("size", s);
        out.put("total", ai.countCallLogs(runId, result));
        out.put("items", ai.selectCallLogs(runId, result, p * s, s));
        return out;
    }

    // ================================================================== helpers

    private Map<String, Object> flow(long flowId) {
        Map<String, Object> f = ai.findFlow(flowId);
        if (f == null) {
            throw new AnalyzerException(ErrorCode.API_004, "흐름 " + flowId + " 없음");
        }
        return f;
    }

    private long runOf(long flowId) {
        return ((Number) flow(flowId).get("runId")).longValue();
    }

    private static int num(Object o) {
        return ((Number) o).intValue();
    }

    /** Token estimate helper for callers that only have text. */
    public static int tokens(String text) {
        return TokenEstimator.estimate(text);
    }
}
