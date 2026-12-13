package com.testmanager.analyzer.ai;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.ai.cache.AnnotationCache;
import com.testmanager.analyzer.ai.cache.DbAnnotationCache;
import com.testmanager.analyzer.ai.grounding.AiFacts;
import com.testmanager.analyzer.ai.llm.GpuLease;
import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.persist.AiResultWriter;
import com.testmanager.analyzer.ai.prompt.PromptRegistry;
import com.testmanager.analyzer.ai.prompt.PromptSet;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.persist.BatchWriter;
import com.testmanager.analyzer.run.RunContext;

import lombok.extern.slf4j.Slf4j;

/**
 * AI_DONE stage (design 5.1) and the execution core of manual re-annotation. Decides whether the AI
 * runs (options.ai, analyzer.ai.enabled, engine health and model), then runs {@link AiAnnotator} and
 * writes flow by flow. AI problems never fail the RUN; only database errors propagate.
 */
@Slf4j
@Component
public class AiAnnotationStage {

    public enum Mode {
        AUTO, ON, OFF;

        public static Mode of(String s) {
            return s == null || s.isBlank() ? AUTO : Mode.valueOf(s.toUpperCase(Locale.ROOT));
        }
    }

    /** Overrides of a manual request (14장 POST …/ai/annotate). Null fields keep the settings. */
    public record Overrides(String profile, String promptVersion, Boolean useCache) {
        public static final Overrides NONE = new Overrides(null, null, null);
    }

    private final AnalyzerProperties props;
    private final BatchWriter writer;
    private final DbAnnotationCache dbCache;
    private final GpuLease lease;
    private final com.testmanager.analyzer.system.doc.SystemDocService docs;

    public AiAnnotationStage(AnalyzerProperties props, BatchWriter writer, DbAnnotationCache dbCache, GpuLease lease,
                             com.testmanager.analyzer.system.doc.SystemDocService docs) {
        this.docs = docs;
        this.props = props;
        this.writer = writer;
        this.dbCache = dbCache;
        this.lease = lease;
    }

    /** Business context of the RUN's system (system_info_manager 6.8); a lookup failure leaves the prompt as it was. */
    private String systemContext(long runId) {
        try {
            return docs.aiContextForRun(runId);
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** Pipeline entry: all flows of the RUN from the in-memory facts. */
    public Map<String, Object> runStage(RunContext ctx, IssueCollector issues) {
        long runId = ctx.runId();
        AiFacts facts = AiFacts.of(runId, ctx.getJava().methods(), ctx.getJava().calls(), ctx.getSql().statements(),
                ctx.getSql().links(), ctx.getFlows());
        if (ctx.getFrontend() != null) {
            var fe = ctx.getFrontend();
            facts.withFrontend(fe.menus, fe.menuPrograms, fe.calls, fe.events);
        }
        writer.inTransaction(b -> {
            b.ai(m -> m.deleteSummaries(runId));
            b.ai(m -> m.deletePhases(runId));
        });
        Mode mode = Mode.AUTO;
        Object opt = JsonUtil.toMap(ctx.getRun().getOptionsJson()).get("ai");
        if (opt != null) {
            mode = Mode.of(String.valueOf(opt));
        }
        return execute(runId, facts, null, mode, Overrides.NONE, issues, new AiProgress());
    }

    public Map<String, Object> execute(long runId, AiFacts facts, Collection<Long> flowIds, Mode mode, Overrides o,
                                       IssueCollector issues, AiProgress progress) {
        AnalyzerProperties.Ai ai = props.getAi();
        String version = o.promptVersion() != null ? o.promptVersion() : ai.getPromptVersion();
        PromptSet prompts = PromptRegistry.load(version).withSystemContext(systemContext(runId));
        String p1 = o.profile() != null ? o.profile() : ai.getPass1Profile();
        String p2 = o.profile() != null ? o.profile() : ai.getPass2Profile();
        ai.profile(p1);
        ai.profile(p2);
        boolean useCache = (o.useCache() == null || o.useCache()) && ai.getCache().isEnabled();

        String disabled = null;
        LlmCaller caller = null;
        if (mode == Mode.OFF) {
            disabled = "options.ai=OFF";
        } else if (mode == Mode.AUTO && !ai.isEnabled()) {
            disabled = "analyzer.ai.enabled=false";
        } else {
            try {
                LlmClient client = LlmClients.create(ai);
                LlmClient.Health h = client.health();
                if (!h.up()) {
                    issues.warn(ErrorCode.AI_001, "sLLM 엔진 응답 없음: " + h.error(), null, null, ai.getBaseUrl());
                    disabled = "AI-001 엔진 응답 없음";
                } else {
                    String missing = missingModel(h, ai.profile(p1).getModel(), ai.profile(p2).getModel());
                    if (missing != null) {
                        issues.warn(ErrorCode.AI_006, "엔진에 모델이 없음: " + missing, null, null, ai.getBaseUrl());
                        disabled = "AI-006 모델 없음 " + missing;
                    } else {
                        caller = new LlmCaller(client, ai.getRetry().getMaxAttempts(), ai.getRetry().getInitialBackoffMillis(),
                                ai.getCircuitOpenAfter(), lease);
                    }
                }
            } catch (LlmException e) {
                issues.warn(e.code(), e.getMessage(), null, null, ai.getBaseUrl());
                disabled = e.code().code() + " " + e.getMessage();
            }
        }
        if (caller != null && useCache) {
            try {
                int purged = dbCache.purge(ai.getCache().getTtlDays());
                if (purged > 0) {
                    log.info("AI cache: {} expired entries removed", purged);
                }
            } catch (RuntimeException e) {
                log.warn("AI cache purge failed: {}", e.getMessage());
            }
        }
        AnnotationCache cache = useCache ? dbCache : AnnotationCache.NONE;
        AiAnnotator annotator = new AiAnnotator(ai, prompts, caller, cache, progress);
        AiAnnotator.Options opt = new AiAnnotator.Options(caller != null, p1, p2, useCache, disabled);
        AiAnnotator.Outcome out = annotator.run(facts, flowIds, opt, new AiResultWriter(writer, runId), issues);
        Map<String, Object> stats = new LinkedHashMap<>(out.stats());
        log.info("run {} AI stage: mode={} flows={} elapsed={}ms", runId, stats.get("mode"), stats.get("flowStatus"),
                stats.get("elapsedMs"));
        return stats;
    }

    /** The first configured model the engine does not list (an empty list is not checked). */
    static String missingModel(LlmClient.Health h, String... models) {
        if (h.models() == null || h.models().isEmpty()) {
            return null;
        }
        for (String m : models) {
            boolean found = h.models().stream().anyMatch(x -> x.equals(m) || x.equals(m + ":latest")
                    || (!m.contains(":") && x.startsWith(m + ":")));
            if (!found) {
                return m;
            }
        }
        return null;
    }
}
