package com.testmanager.analyzer.ai;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.testmanager.analyzer.ai.cache.AnnotationCache;
import com.testmanager.analyzer.ai.grounding.AiFacts;
import com.testmanager.analyzer.ai.grounding.EvidenceIds;
import com.testmanager.analyzer.ai.grounding.Grounding;
import com.testmanager.analyzer.ai.grounding.GroundingBuilder;
import com.testmanager.analyzer.ai.grounding.SqlTables;
import com.testmanager.analyzer.ai.grounding.TokenEstimator;
import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.ai.model.CallLog;
import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.ai.model.FlowResult;
import com.testmanager.analyzer.ai.model.FlowSummary;
import com.testmanager.analyzer.ai.model.MethodAnnotation;
import com.testmanager.analyzer.ai.model.StepAi;
import com.testmanager.analyzer.ai.prompt.PromptSet;
import com.testmanager.analyzer.ai.structure.DefaultPhases;
import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.ai.structure.StructureBuilder;
import com.testmanager.analyzer.ai.validate.ResponseValidator;
import com.testmanager.analyzer.ai.verify.VerifyPointMerger;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * The code analysis agent (design 4.3, 5장), without Spring or a database: target selection,
 * Pass 1 method annotation (unique methods, cache), Pass 2 flow structuring (phases, summary,
 * per-step notes), verify-point merge, structure diagram. Each finished flow goes to the {@link Sink}
 * so the caller commits flow by flow. With AI off, the same path produces rule-based results.
 */
public class AiAnnotator {

    /**
     * @param aiEnabled      false: AI-disabled mode, rule results only (flows SKIPPED)
     * @param disabledReason stats / log text when disabled
     */
    public record Options(boolean aiEnabled, String pass1Profile, String pass2Profile, boolean useCache,
                          String disabledReason) {
    }

    public interface Sink {
        /** One flow, committed in one transaction (step AI columns, summary, phases, its call logs). */
        void flowDone(FlowResult result);

        /** Pass 1 call logs (not tied to a flow). */
        void pass1Calls(List<CallLog> logs);
    }

    public record Outcome(Map<String, Object> stats, Map<Long, String> flowStatus) {
    }

    private final AnalyzerProperties.Ai ai;
    private final PromptSet prompts;
    private final LlmCaller caller;
    private final AnnotationCache cache;
    private final AiProgress progress;

    public AiAnnotator(AnalyzerProperties.Ai ai, PromptSet prompts, LlmCaller caller, AnnotationCache cache,
                       AiProgress progress) {
        this.ai = ai;
        this.prompts = prompts;
        this.caller = caller;
        this.cache = cache == null ? AnnotationCache.NONE : cache;
        this.progress = progress == null ? new AiProgress() : progress;
    }

    // ================================================================== run

    public Outcome run(AiFacts facts, Collection<Long> flowIds, Options opt, Sink sink, IssueCollector issues) {
        long t0 = System.currentTimeMillis();
        progress.startedAt = t0;
        boolean aiOn = opt.aiEnabled() && caller != null;
        GroundingBuilder gb = new GroundingBuilder(facts);
        Run run = new Run(facts, gb, opt, issues);

        List<FlowFact> all = new ArrayList<>();
        for (FlowFact f : facts.flows) {
            if ((flowIds == null || flowIds.contains(f.getFlowId())) && !f.getSteps().isEmpty()) {
                all.add(f);
            }
        }
        all.sort(priority(facts));
        int cap = Math.max(0, ai.getMaxFlowsPerRun());
        List<FlowFact> selected = all.subList(0, Math.min(cap, all.size()));
        List<FlowFact> overCap = all.subList(Math.min(cap, all.size()), all.size());
        progress.totalFlows.set(all.size());

        // ---- Pass 1
        if (aiOn) {
            progress.state = "PASS1";
            Set<Long> methods = new LinkedHashSet<>();
            for (FlowFact f : selected) {
                for (FlowStep s : f.getSteps()) {
                    if (s.getMethodId() != null && facts.hasBody(s.getMethodId())) {
                        methods.add(s.getMethodId());
                    }
                }
            }
            progress.totalMethods.set(methods.size());
            run.pass1(new ArrayList<>(methods));
            sink.pass1Calls(new ArrayList<>(run.pass1Logs));
        }

        // ---- Pass 2 + merge + structure, one flow at a time
        progress.state = aiOn ? "PASS2" : "RULE";
        Map<Long, String> status = new LinkedHashMap<>();
        int processed = 0;
        int failed = 0;
        for (FlowFact f : selected) {
            boolean flowAi = aiOn && !run.aborted.get() && !caller.isOpen();
            FlowResult r = run.flow(f, flowAi);
            processed += flowAi ? 1 : 0;
            failed += "FAILED".equals(r.getStatus()) ? 1 : 0;
            if (flowAi && processed >= 5 && (double) failed / processed > ai.getMaxFailureRate() && !run.aborted.get()) {
                run.aborted.set(true);
                issues.warn(ErrorCode.AI_002, "실패 흐름 비율 " + failed + "/" + processed + " 이 analyzer.ai.max-failure-rate("
                        + ai.getMaxFailureRate() + ")를 넘어 남은 흐름을 처리하지 않음", null, null, null);
            }
            sink.flowDone(r);
            status.put(f.getFlowId(), r.getStatus());
            run.count(r.getStatus());
            progress.doneFlows.incrementAndGet();
            if ("FAILED".equals(r.getStatus())) {
                progress.failedFlows.incrementAndGet();
            }
        }
        for (FlowFact f : overCap) {
            FlowResult r = run.flow(f, false);
            sink.flowDone(r);
            status.put(f.getFlowId(), r.getStatus());
            run.count(r.getStatus());
            progress.doneFlows.incrementAndGet();
        }
        if (!overCap.isEmpty()) {
            issues.warn(ErrorCode.AI_003, "대상 흐름 " + all.size() + "개 중 상한 analyzer.ai.max-flows-per-run(" + cap
                    + ")을 넘은 " + overCap.size() + "개는 SKIPPED", null, null, null);
        }
        progress.state = "DONE";
        progress.finishedAt = System.currentTimeMillis();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("mode", aiOn ? "ON" : "DISABLED");
        if (!aiOn && opt.disabledReason() != null) {
            stats.put("reason", opt.disabledReason());
        }
        stats.put("engine", aiOn ? caller.engine() : null);
        stats.put("promptVersion", prompts.version());
        stats.put("pass1Model", aiOn ? ai.profile(opt.pass1Profile()).getModel() : null);
        stats.put("pass2Model", aiOn ? ai.profile(opt.pass2Profile()).getModel() : null);
        stats.put("targetFlows", selected.size());
        stats.put("overCapFlows", overCap.size());
        stats.put("methods", progress.totalMethods.get());
        stats.put("cacheHits", progress.cacheHits.get());
        stats.put("failedMethods", progress.failedMethods.get());
        stats.put("flowStatus", run.statusCount);
        stats.put("calls", progress.calls.get());
        stats.put("retries", progress.retries.get());
        stats.put("promptTokens", progress.promptTokens.get());
        stats.put("completionTokens", progress.completionTokens.get());
        stats.put("verifySuggest", run.suggestCount);
        stats.put("verifyConflicts", run.conflicts.get());
        stats.put("circuitOpen", aiOn && caller.isOpen());
        stats.put("elapsedMs", System.currentTimeMillis() - t0);
        return new Outcome(stats, status);
    }

    /** ① menu-linked flows ② flows with rule verify points ③ fewer steps, then flow id (design 5.2). */
    private static Comparator<FlowFact> priority(AiFacts facts) {
        Map<Long, Boolean> linked = new HashMap<>();
        return Comparator.<FlowFact>comparingInt(f -> linked.computeIfAbsent(f.getFlowId(), k -> !facts.uiFor(f).isEmpty()) ? 0 : 1)
                .thenComparingInt(f -> f.getVerifyPointCount() > 0 ? 0 : 1)
                .thenComparingInt(f -> f.getSteps().size())
                .thenComparingLong(FlowFact::getFlowId);
    }

    // ================================================================== one run's state

    private final class Run {
        final AiFacts facts;
        final GroundingBuilder gb;
        final Options opt;
        final IssueCollector issues;
        final Map<Long, MethodAnnotation> methods = new ConcurrentHashMap<>();
        final List<CallLog> pass1Logs = java.util.Collections.synchronizedList(new ArrayList<>());
        final AtomicBoolean aborted = new AtomicBoolean();
        final Map<String, Integer> statusCount = new LinkedHashMap<>();
        final Map<String, Integer> suggestCount = new LinkedHashMap<>();
        final AtomicInteger conflicts = new AtomicInteger();

        Run(AiFacts facts, GroundingBuilder gb, Options opt, IssueCollector issues) {
            this.facts = facts;
            this.gb = gb;
            this.opt = opt;
            this.issues = issues;
        }

        void count(String status) {
            statusCount.merge(status, 1, Integer::sum);
        }

        // -------------------------------------------------------------- Pass 1

        void pass1(List<Long> ids) {
            AnalyzerProperties.Profile p = ai.profile(opt.pass1Profile());
            int threads = Math.max(1, p.getConcurrency());
            AtomicInteger attempted = new AtomicInteger();
            AtomicInteger failures = new AtomicInteger();
            if (threads == 1) {
                for (Long id : ids) {
                    methods.put(id, guarded(id, p, attempted, failures));
                }
                return;
            }
            ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
                Thread t = new Thread(r, "ai-pass1");
                t.setDaemon(true);
                return t;
            });
            try {
                List<Future<?>> futures = new ArrayList<>();
                for (Long id : ids) {
                    futures.add(pool.submit(() -> methods.put(id, guarded(id, p, attempted, failures))));
                }
                for (Future<?> f : futures) {
                    f.get();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("AI Pass 1 중단", e);
            } catch (java.util.concurrent.ExecutionException e) {
                throw new IllegalStateException("AI Pass 1 오류", e.getCause());
            } finally {
                pool.shutdownNow();
            }
        }

        private MethodAnnotation guarded(long id, AnalyzerProperties.Profile p, AtomicInteger attempted, AtomicInteger failures) {
            if (aborted.get() || caller.isOpen()) {
                progress.doneMethods.incrementAndGet();
                return MethodAnnotation.failed(id, "SKIPPED", caller.isOpen() ? "AI-001" : null, p.getModel());
            }
            MethodAnnotation a = annotate(id, p);
            int n = attempted.incrementAndGet();
            if ("FAILED".equals(a.status())) {
                int fails = failures.incrementAndGet();
                progress.failedMethods.incrementAndGet();
                if (n >= 5 && (double) fails / n > ai.getMaxFailureRate() && aborted.compareAndSet(false, true)) {
                    issues.warn(ErrorCode.AI_002, "메서드 주석 실패 비율 " + fails + "/" + n
                            + " 이 analyzer.ai.max-failure-rate를 넘어 남은 대상을 처리하지 않음", null, null, null);
                }
            }
            progress.doneMethods.incrementAndGet();
            return a;
        }

        MethodAnnotation annotate(long methodId, AnalyzerProperties.Profile p) {
            MethodFact m = facts.method(methodId);
            int budget = (int) (p.getNumCtx() * 0.7) - TokenEstimator.ofChars(prompts.overheadChars(PromptSet.Pass.METHOD));
            Grounding g;
            try {
                g = gb.method(methodId, Math.max(512, budget));
            } catch (GroundingBuilder.BudgetExceeded e) {
                issues.warn(ErrorCode.AI_003, e.getMessage(), m.getFilePath(), m.getBeginLine(), m.getMethodKey());
                return MethodAnnotation.failed(methodId, "SKIPPED", "AI-003", p.getModel());
            }
            String key = HashUtil.sha256Hex(String.join("|", m.getMethodKeyHash(), String.valueOf(g.bodyHash()),
                    g.contentHash(), p.getModel(), prompts.version(), prompts.hash()));
            if (opt.useCache()) {
                String hit = cache.get(key);
                if (hit != null) {
                    ResponseValidator.Checked c = ResponseValidator.checkMethod(
                            ResponseValidator.parse(hit, prompts.schema(PromptSet.Pass.METHOD)), g);
                    if (c.ok()) {
                        progress.cacheHits.incrementAndGet();
                        return toAnnotation(methodId, c.answer(), g, "CACHE", p.getModel());
                    }
                }
            }
            LlmRequest req = new LlmRequest(p.getModel(), prompts.messages(PromptSet.Pass.METHOD, g.text()),
                    prompts.schema(PromptSet.Pass.METHOD), "method_annotation", prompts.temperature(), ai.getSeed(),
                    p.getNumCtx(), ai.getPass1MaxTokens(), Duration.ofSeconds(ai.getTimeout().getPass1Seconds()));
            Exchange ex = exchange(req, g, PromptSet.Pass.METHOD, null, methodId, pass1Logs, p.getModel(), m.getMethodKey());
            if (ex.error != null) {
                return MethodAnnotation.failed(methodId, ex.error.circuitOpen() ? "SKIPPED" : "FAILED", ex.error.code().code(),
                        p.getModel());
            }
            if (ex.checked == null || !ex.checked.ok()) {
                return MethodAnnotation.failed(methodId, "FAILED", "AI-002", p.getModel());
            }
            warn(ex.checked, m.getMethodKey());
            cache.put(new AnnotationCache.Entry(key, m.getMethodKeyHash(), g.bodyHash(), g.contentHash(), p.getModel(),
                    prompts.version(), JsonUtil.toJson(ex.checked.answer())));
            return toAnnotation(methodId, ex.checked.answer(), g, "LLM", p.getModel());
        }

        private MethodAnnotation toAnnotation(long methodId, Map<String, Object> a, Grounding g, String source, String model) {
            return new MethodAnnotation(methodId, "OK", source, str(a.get("ai_desc")), str(a.get("biz_term")),
                    str(a.get("verify_point")), str(a.get("verify_reason")), str(a.get("verify_note")),
                    evidence(a.get("evidence"), g.ids()), str(a.get("confidence")), model, null);
        }

        // -------------------------------------------------------------- Pass 2

        FlowResult flow(FlowFact f, boolean aiOn) {
            FlowResult r = new FlowResult();
            r.setFlowId(f.getFlowId());
            Map<Integer, FlowStep> bySeq = new HashMap<>();
            f.getSteps().forEach(s -> bySeq.put(s.getStepSeq(), s));
            Map<Integer, String> ruleDesc = new HashMap<>();
            for (FlowStep s : f.getSteps()) {
                ruleDesc.put(s.getStepSeq(), StepDescriber.describe(s, facts.method(s.getMethodId()), sql(s), tables(s)));
            }
            java.util.function.Function<FlowStep, GroundingBuilder.StepView> view = s -> {
                MethodAnnotation a = ann(s);
                return a != null ? new GroundingBuilder.StepView(a.desc(), a.verify())
                        : new GroundingBuilder.StepView(ruleDesc.get(s.getStepSeq()), s.isVerifyPoint() ? "Y" : "N");
            };

            String title = null;
            String summary = null;
            List<FlowPhase> phases = null;
            Map<Integer, Map<String, Object>> notes = new HashMap<>();
            String pass2Model = null;
            boolean pass2Ok = false;
            List<AiFacts.UiRef> ui = facts.uiFor(f);
            if (aiOn) {
                AnalyzerProperties.Profile p = ai.profile(opt.pass2Profile());
                pass2Model = p.getModel();
                List<FlowPhase> acc = new ArrayList<>();
                List<String> prev = new ArrayList<>();
                int size = Math.max(1, ai.getPass2ChunkSteps());
                List<FlowStep> steps = f.getSteps();
                int total = (steps.size() + size - 1) / size;
                pass2Ok = true;
                for (int ci = 0; ci < total && pass2Ok; ci++) {
                    List<FlowStep> part = steps.subList(ci * size, Math.min(steps.size(), (ci + 1) * size));
                    Grounding g = gb.flowChunk(f, part, ui, view, ci + 1, total, prev);
                    LlmRequest req = new LlmRequest(p.getModel(), prompts.messages(PromptSet.Pass.FLOW, g.text()),
                            prompts.schema(PromptSet.Pass.FLOW), "flow_structure", prompts.temperature(), ai.getSeed(),
                            p.getNumCtx(), ai.getPass2MaxTokens(), Duration.ofSeconds(ai.getTimeout().getPass2Seconds()));
                    Set<Integer> seqs = new HashSet<>();
                    part.forEach(s -> seqs.add(s.getStepSeq()));
                    Exchange ex = exchange(req, g, PromptSet.Pass.FLOW, seqs, null, r.getCalls(), p.getModel(), f.getFlowKey());
                    for (CallLog l : r.getCalls()) {
                        l.setFlowId(f.getFlowId());
                    }
                    if (ex.error != null || ex.checked == null || !ex.checked.ok()) {
                        pass2Ok = false;
                        break;
                    }
                    warn(ex.checked, f.getFlowKey());
                    Map<String, Object> a = ex.checked.answer();
                    if (ci == 0) {
                        title = str(a.get("flow_title"));
                        summary = str(a.get("flow_summary"));
                    }
                    for (Object o : (List<?>) a.get("phases")) {
                        Map<?, ?> ph = (Map<?, ?>) o;
                        FlowPhase fp = new FlowPhase(f.getFlowId(), acc.size() + 1, Texts.cut(str(ph.get("name")), 60),
                                ((Number) ph.get("from_seq")).intValue(), ((Number) ph.get("to_seq")).intValue(),
                                Texts.cut(str(ph.get("desc")), 400), "LLM");
                        acc.add(fp);
                        prev.add(fp.getName());
                    }
                    for (Object o : (List<?>) a.get("step_notes")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> n = new LinkedHashMap<>((Map<String, Object>) o);
                        n.put("evidence", evidence(n.get("evidence"), g.ids()));
                        notes.put(((Number) n.get("seq")).intValue(), n);
                    }
                }
                if (pass2Ok) {
                    phases = acc;
                } else {
                    notes.clear();
                }
            }
            if (phases == null) {
                phases = DefaultPhases.build(f.getFlowId(), f.getSteps(), seq -> {
                    FlowStep s = bySeq.get(seq);
                    MethodAnnotation a = ann(s);
                    return StructureBuilder.label(a == null ? null : a.bizTerm(), a == null ? ruleDesc.get(seq) : a.desc(),
                            s.getStepName());
                });
            }

            // status (design 12.2)
            if (!aiOn) {
                r.setStatus("SKIPPED");
            } else {
                int withBody = 0;
                int ok = 0;
                for (Long id : flowMethods(f)) {
                    withBody++;
                    MethodAnnotation a = methods.get(id);
                    ok += a != null && a.ok() ? 1 : 0;
                }
                if (pass2Ok && ok == withBody) {
                    r.setStatus("DONE");
                } else if (!pass2Ok && ok == 0) {
                    r.setStatus("FAILED");
                } else {
                    r.setStatus("PARTIAL");
                }
            }

            // steps: merge verify points (design 9.2)
            Map<Integer, List<FlowStep>> children = new HashMap<>();
            for (FlowStep s : f.getSteps()) {
                if (s.getParentStepSeq() != null) {
                    children.computeIfAbsent(s.getParentStepSeq(), k -> new ArrayList<>()).add(s);
                }
            }
            List<FlowStructure.Node> nodes = new ArrayList<>();
            for (FlowStep s : f.getSteps()) {
                MethodAnnotation a = ann(s);
                Map<String, Object> note = notes.get(s.getStepSeq());
                StepAi st = new StepAi();
                st.setFlowId(f.getFlowId());
                st.setStepSeq(s.getStepSeq());
                List<Map<String, Object>> ev = new ArrayList<>();
                if (a != null) {
                    st.setAiDesc(a.desc());
                    st.setAiBizTerm(Texts.cut(a.bizTerm(), 100));
                    st.setAiVerifyReason(a.verifyReason());
                    st.setAiVerifyNote(Texts.cut(a.verifyNote(), 400));
                    st.setAiConfidence(a.confidence());
                    st.setAiSource(a.source());
                    st.setAiModel(a.model());
                    ev.addAll(a.evidence());
                } else {
                    st.setAiDesc(ruleDesc.get(s.getStepSeq()));
                    st.setAiSource("RULE");
                    st.setAiModel("RULE");
                }
                st.setAiPromptVer(a != null || note != null ? prompts.version() : null);
                String aiVerify = a == null ? null : a.verify();
                String conf = a == null ? null : a.confidence();
                if (note != null) {
                    aiVerify = str(note.get("verify_point"));
                    st.setAiVerifyNote(Texts.cut(str(note.get("reason")), 400));
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> nev = (List<Map<String, Object>>) note.get("evidence");
                    ev.addAll(nev);
                    conf = nev.isEmpty() ? "LOW" : (conf == null ? "MEDIUM" : conf);
                    if (a == null) {
                        st.setAiModel(pass2Model);
                        st.setAiSource("LLM");
                        st.setAiConfidence(conf);
                    }
                }
                st.setAiVerifyYn(aiVerify);
                st.setAiEvidenceJson(ev.isEmpty() ? null : JsonUtil.toJson(ev));
                boolean covered = children.getOrDefault(s.getStepSeq(), List.of()).stream()
                        .anyMatch(c -> c.isVerifyPoint() && VerifyPointMerger.strong(c.getVerifyReason()));
                VerifyPointMerger.Merged mg = VerifyPointMerger.merge(s.isVerifyPoint(), s.getVerifyReason(), aiVerify,
                        !ev.isEmpty(), conf, covered);
                st.setVerifySuggest(mg.suggest().name());
                st.setVerifyConflict(mg.conflict());
                synchronized (suggestCount) {
                    suggestCount.merge(mg.suggest().name(), 1, Integer::sum);
                }
                if (mg.conflict()) {
                    conflicts.incrementAndGet();
                }
                for (FlowPhase ph : phases) {
                    if (s.getStepSeq() >= ph.getFromSeq() && s.getStepSeq() <= ph.getToSeq()) {
                        st.setPhaseNo(ph.getPhaseNo());
                        break;
                    }
                }
                r.getSteps().add(st);
                SqlStmtFact q = sql(s);
                nodes.add(new FlowStructure.Node(s.getStepSeq(), s.getParentStepSeq(), s.getCallDepth(),
                        StructureBuilder.className(s.getStepName()), s.getStepName(), s.getCallKind(),
                        q == null ? null : q.getStmtType(), tables(s),
                        StructureBuilder.label(st.getAiBizTerm(), st.getAiDesc(), s.getStepName()), st.getVerifySuggest()));
            }
            r.setPhases(phases);

            List<FlowStructure.Ui> uiNodes = new ArrayList<>();
            List<Map<String, Object>> uiJson = new ArrayList<>();
            for (AiFacts.UiRef u : ui) {
                uiNodes.add(new FlowStructure.Ui(u.menuPath(), u.role(), u.event()));
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("menuId", u.menuId());
                m.put("menuPath", u.menuPath());
                m.put("role", u.role());
                m.put("event", u.event());
                uiJson.add(m);
            }
            FlowStructure structure = new FlowStructure(f.getEntryType(), f.getHttpMethod(), f.getUrlPath(), uiNodes, nodes,
                    StructureBuilder.phases(phases));
            FlowSummary sm = new FlowSummary();
            sm.setFlowId(f.getFlowId());
            if (title == null) {
                FlowStep root = f.getSteps().get(0);
                MethodAnnotation ra = ann(root);
                title = ra != null && ra.bizTerm() != null && !ra.bizTerm().isBlank() ? ra.bizTerm() : root.getStepName();
            }
            sm.setTitle(Texts.cut(title, 200));
            sm.setSummary(summary);
            sm.setUiContextJson(JsonUtil.toJson(uiJson));
            sm.setMermaid(MermaidRenderer.render(structure, ai.getMermaidMaxDepth(), ai.getMermaidMaxSteps(), null));
            sm.setAiModel(pass2Ok ? pass2Model : "RULE");
            sm.setAiPromptVer(pass2Ok ? prompts.version() : null);
            sm.setAiSource(pass2Ok ? "LLM" : "RULE");
            sm.setStatus(r.getStatus());
            r.setSummary(sm);
            return r;
        }

        private Set<Long> flowMethods(FlowFact f) {
            Set<Long> out = new LinkedHashSet<>();
            for (FlowStep s : f.getSteps()) {
                if (s.getMethodId() != null && facts.hasBody(s.getMethodId())) {
                    out.add(s.getMethodId());
                }
            }
            return out;
        }

        private MethodAnnotation ann(FlowStep s) {
            if (s == null || s.getMethodId() == null) {
                return null;
            }
            MethodAnnotation a = methods.get(s.getMethodId());
            return a != null && a.ok() ? a : null;
        }

        private SqlStmtFact sql(FlowStep s) {
            return s.getSqlStmtId() == null ? null : facts.sqls.get(s.getSqlStmtId());
        }

        private List<String> tables(FlowStep s) {
            SqlStmtFact q = sql(s);
            if (q == null) {
                return List.of();
            }
            String text = q.getNormalizedSql() != null ? q.getNormalizedSql() : q.getStaticSql() != null ? q.getStaticSql() : q.getRawSql();
            return new ArrayList<>(SqlTables.extract(text));
        }

        // -------------------------------------------------------------- one validated exchange

        private final class Exchange {
            ResponseValidator.Checked checked;
            LlmException error;
        }

        /**
         * Calls the engine, validates, and re-requests with the error locations up to
         * {@code analyzer.ai.schema-retry} times (design 8.4). Each engine attempt becomes a call log.
         */
        private Exchange exchange(LlmRequest req0, Grounding g, PromptSet.Pass pass, Set<Integer> seqs, Long methodId,
                                  List<CallLog> logs, String model, String target) {
            Exchange ex = new Exchange();
            LlmRequest req = req0;
            List<LlmRequest.Message> messages = new ArrayList<>(req0.messages());
            int maxTries = 1 + Math.max(0, ai.getSchemaRetry());
            int[] attemptNo = {0};
            for (int t = 1; t <= maxTries; t++) {
                List<CallLog> attemptLogs = new ArrayList<>();
                LlmResponse res;
                try {
                    res = caller.call(req, (attempt, ok, err, latency) -> {
                        CallLog l = log(pass, methodId, model, ++attemptNo[0], ok, err, latency);
                        attemptLogs.add(l);
                        progress.calls.incrementAndGet();
                        if (err != null) {
                            progress.retries.incrementAndGet();
                        }
                    });
                } catch (LlmException e) {
                    logs.addAll(attemptLogs);
                    if (!attemptLogs.isEmpty()) {
                        attemptLogs.get(attemptLogs.size() - 1).setResult("FAIL");
                    }
                    issues.warn(e.code(), Texts.cut(e.getMessage(), 500), null, null, target);
                    ex.error = e;
                    return ex;
                }
                List<String> errors = new ArrayList<>();
                ResponseValidator.Checked c = ResponseValidator.parse(res.content(), prompts.schema(pass));
                if (res.truncated()) {
                    errors.add("/ 출력이 최대 토큰에서 잘림");
                }
                c = pass == PromptSet.Pass.METHOD ? ResponseValidator.checkMethod(c, g) : ResponseValidator.checkFlow(c, g, seqs);
                errors.addAll(c.errors());
                CallLog last = attemptLogs.get(attemptLogs.size() - 1);
                if (ai.isStoreMaskedBody()) {
                    last.setMaskedBody(Texts.cut(JsonUtil.toJson(Map.of("grounding", g.text(), "response", res.content())), 200_000));
                }
                logs.addAll(attemptLogs);
                if (errors.isEmpty()) {
                    ex.checked = c;
                    return ex;
                }
                last.setResult(t == maxTries ? "FAIL" : "RETRY");
                last.setErrorCode(ErrorCode.AI_002.code());
                last.setErrorDetail(Texts.cut(String.join("; ", errors), 1000));
                progress.retries.incrementAndGet();
                if (t == maxTries) {
                    issues.warn(ErrorCode.AI_002, "응답 검증 실패: " + Texts.cut(String.join("; ", errors), 400), null, null, target);
                    ex.checked = new ResponseValidator.Checked(null, errors, List.of());
                    return ex;
                }
                messages.add(LlmRequest.Message.assistant(Texts.cut(res.content(), 4000)));
                messages.add(LlmRequest.Message.user("이전 응답의 오류: " + String.join("; ", errors)
                        + "\n오류를 고쳐 지정된 JSON 형식으로만 다시 답하라."));
                req = req0.withMessages(List.copyOf(messages), prompts.retryTemperature());
            }
            return ex;
        }

        private CallLog log(PromptSet.Pass pass, Long methodId, String model, int attempt, LlmResponse ok, LlmException err,
                            long latency) {
            CallLog l = new CallLog();
            l.setMethodId(methodId);
            l.setPassNo(pass == PromptSet.Pass.METHOD ? 1 : 2);
            l.setAttempt(Math.min(99, attempt));
            l.setEngine(caller.engine());
            l.setAiModel(model);
            l.setAiPromptVer(prompts.version());
            l.setLatencyMs(latency);
            if (ok != null) {
                l.setPromptTokens(ok.promptTokens());
                l.setCompletionTokens(ok.completionTokens());
                if (ok.promptTokens() != null) {
                    progress.promptTokens.addAndGet(ok.promptTokens());
                }
                if (ok.completionTokens() != null) {
                    progress.completionTokens.addAndGet(ok.completionTokens());
                }
                l.setResult("OK");
            } else {
                l.setResult(err.retryable() ? "RETRY" : "FAIL");
                l.setErrorCode(err.code().code());
                l.setErrorDetail(Texts.cut(err.getMessage(), 1000));
            }
            return l;
        }

        private void warn(ResponseValidator.Checked c, String target) {
            for (ResponseValidator.Warning w : c.warnings()) {
                issues.warn(w.code(), Texts.cut(w.message(), 500), null, null, target);
            }
        }
    }

    // ================================================================== helpers

    private static List<Map<String, Object>> evidence(Object ids, EvidenceIds table) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (ids instanceof List<?> l) {
            for (Object o : l) {
                String id = String.valueOf(o);
                EvidenceIds.Evidence e = table.get(id);
                if (e != null) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", id);
                    m.put("type", e.type());
                    m.put("key", e.key());
                    out.add(m);
                }
            }
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
