package com.testmanager.analyzer.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.ai.cache.InMemoryAnnotationCache;
import com.testmanager.analyzer.ai.grounding.AiFacts;
import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.model.CallLog;
import com.testmanager.analyzer.ai.model.FlowResult;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.extract.ViewReturnExtractor;
import com.testmanager.analyzer.frontend.FrontendAnalyzer;
import com.testmanager.analyzer.frontend.FrontendFacts;
import com.testmanager.analyzer.frontend.adapter.AdapterRegistry;
import com.testmanager.analyzer.frontend.adapter.FrontendInventory;
import com.testmanager.analyzer.frontend.link.BackendModel;
import com.testmanager.analyzer.frontend.menu.MenuSources;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.IssueFact;

/**
 * The two-pass agent on the "cosy" fixture, analyzed in memory, with the deterministic {@link FakeLlm}
 * (design 19.1–19.3): normal run, cache, schema re-request, persistent schema failure, AI-disabled
 * mode, dead engine (circuit breaker), hallucinated identifiers and chunked Pass 2.
 */
class AiAnnotatorFixtureTest {

    static final Path ROOT = Path.of("src/test/resources/fixtures/cosy");
    static FixtureAnalysis.Result be;
    static FrontendFacts fe;

    @BeforeAll
    static void analyze() throws Exception {
        be = FixtureAnalysis.analyze(ROOT, List.of());
        AnalyzerProperties.Frontend settings = new AnalyzerProperties().getFrontend();
        IssueCollector issues = new IssueCollector("FE", 1000);
        AtomicLong ids = new AtomicLong(1_000_000);
        FrontendInventory inv = FrontendAnalyzer.inventory(ROOT, new AnalyzerProperties().getSource().getExcludeDirs(),
                Charset.forName("MS949"));
        FrontendAnalyzer fa = new FrontendAnalyzer(settings, AdapterRegistry.create(settings));
        fe = new FrontendFacts();
        fa.scan(fe, inv, MenuSources.of(settings.getMenu(), ROOT, null, StandardCharsets.UTF_8), List.of(), ids::incrementAndGet, issues);
        List<ViewResolveFact> views = new ViewReturnExtractor().extract(be.java().types(), issues);
        fa.parse(fe, inv, views, ids::incrementAndGet, issues);
        fa.link(fe, new BackendModel(be.java().methods(), be.java().calls(), be.flows(), fe.viewResolves, be.java().types()), issues);
    }

    static AiFacts facts() {
        return AiFacts.of(1L, be.java().methods(), be.java().calls(), be.sql().statements(), be.sql().links(), be.flows())
                .withFrontend(fe.menus, fe.menuPrograms, fe.calls, fe.events);
    }

    static AnalyzerProperties.Ai settings() {
        AnalyzerProperties.Ai ai = new AnalyzerProperties.Ai();
        ai.setEnabled(true);
        ai.getProfiles().values().forEach(p -> p.setConcurrency(1));
        return ai;
    }

    static final class Collect implements AiAnnotator.Sink {
        final List<FlowResult> flows = new ArrayList<>();
        final List<CallLog> pass1 = new ArrayList<>();

        @Override
        public void flowDone(FlowResult r) {
            flows.add(r);
        }

        @Override
        public void pass1Calls(List<CallLog> logs) {
            pass1.addAll(logs);
        }

        FlowResult byUrl(String url) {
            Long id = be.flows().stream().filter(f -> url.equals(f.getUrlPath())).map(FlowFact::getFlowId).findFirst().orElseThrow();
            return flows.stream().filter(r -> r.getFlowId() == id).findFirst().orElseThrow();
        }
    }

    record Run(AiAnnotator.Outcome outcome, Collect sink, IssueCollector issues) {
        List<String> codes() {
            return issues.issues().stream().map(IssueFact::getIssueCode).toList();
        }
    }

    static Run run(AnalyzerProperties.Ai ai, FakeLlm llm, InMemoryAnnotationCache cache, boolean enabled) {
        LlmCaller caller = llm == null ? null : new LlmCaller(llm, 1, 0, ai.getCircuitOpenAfter(), null);
        AiAnnotator a = new AiAnnotator(ai, AiUnitTest.PROMPTS, caller, cache, new AiProgress());
        Collect sink = new Collect();
        IssueCollector issues = new IssueCollector("AI_DONE", 1000);
        AiAnnotator.Outcome o = a.run(facts(), null, new AiAnnotator.Options(enabled, "fast", "fast", cache != null,
                enabled ? null : "analyzer.ai.enabled=false"), sink, issues);
        return new Run(o, sink, issues);
    }

    @Test
    void normalRunAnnotatesEveryFlow() {
        FakeLlm llm = new FakeLlm();
        Run r = run(settings(), llm, new InMemoryAnnotationCache(), true);
        Map<String, Object> stats = r.outcome().stats();
        assertThat(stats).containsEntry("mode", "ON").containsEntry("engine", "fake").containsEntry("circuitOpen", false);
        assertThat(r.outcome().flowStatus().values()).isNotEmpty().allMatch("DONE"::equals);
        assertThat(r.sink().flows).hasSize(be.flows().stream().filter(f -> !f.getSteps().isEmpty()).toList().size());
        // one Pass 1 call per unique method with a body, one Pass 2 call per flow
        assertThat(llm.methodCalls.get()).isEqualTo((Integer) stats.get("methods"));
        assertThat(llm.flowCalls.get()).isEqualTo(r.sink().flows.size());
        assertThat(r.sink().pass1).hasSize(llm.methodCalls.get()).allMatch(l -> "OK".equals(l.getResult()));

        FlowResult save = r.sink().byUrl("/cosy/restde/save.do");
        assertThat(save.getSummary().getAiSource()).isEqualTo("LLM");
        assertThat(save.getSummary().getTitle()).isEqualTo("흐름 /cosy/restde/save.do");
        assertThat(save.getSummary().getUiContextJson()).contains("COM_010301");
        assertThat(save.getPhases()).isNotEmpty().allMatch(p -> "LLM".equals(p.getSource()));
        assertThat(save.getSteps()).allMatch(s -> s.getPhaseNo() != null && s.getAiDesc() != null);
        assertThat(MermaidLint.check(save.getSummary().getMermaid())).isEmpty();
        assertThat(save.getSummary().getMermaid()).contains("actor U as 화면:");
        // the mapper call keeps its rule verify point (no body → rule-only step); LLM steps carry resolved evidence
        assertThat(save.getSteps()).anyMatch(s -> "Y".equals(s.getVerifySuggest()) && "RULE".equals(s.getAiSource()));
        assertThat(save.getSteps()).filteredOn(s -> "LLM".equals(s.getAiSource()))
                .isNotEmpty().allMatch(s -> s.getAiEvidenceJson().contains("\"type\":\"METHOD\""));
        for (FlowResult f : r.sink().flows) {
            assertThat(MermaidLint.check(f.getSummary().getMermaid())).as("flow " + f.getFlowId()).isEmpty();
            assertThat(f.getCalls()).isNotEmpty().allMatch(l -> l.getFlowId() == f.getFlowId() && l.getPassNo() == 2);
        }
        assertThat(r.codes()).doesNotContain("AI-002", "AI-001");
    }

    @Test
    void secondRunHitsTheCache() {
        InMemoryAnnotationCache cache = new InMemoryAnnotationCache();
        FakeLlm first = new FakeLlm();
        run(settings(), first, cache, true);
        FakeLlm second = new FakeLlm();
        Run r = run(settings(), second, cache, true);
        assertThat(second.methodCalls.get()).isZero();
        assertThat(r.outcome().stats().get("cacheHits")).isEqualTo(first.methodCalls.get());
        assertThat(r.sink().flows.get(0).getSteps()).anyMatch(s -> "CACHE".equals(s.getAiSource()));
        // a different model invalidates the cache key
        AnalyzerProperties.Ai other = settings();
        other.getProfiles().get("fast").setModel("other-model");
        FakeLlm third = new FakeLlm();
        run(other, third, cache, true);
        assertThat(third.methodCalls.get()).isEqualTo(first.methodCalls.get());
    }

    @Test
    void schemaErrorIsReRequestedOnce() {
        FakeLlm llm = new FakeLlm();
        llm.override = (pass, n) -> "method".equals(pass) && n == 1 ? "{\"ai_desc\":\"x\"}" : null;
        Run r = run(settings(), llm, null, true);
        assertThat(r.outcome().flowStatus().values()).allMatch("DONE"::equals);
        CallLog retry = r.sink().pass1.get(0);
        assertThat(retry.getResult()).isEqualTo("RETRY");
        assertThat(retry.getErrorCode()).isEqualTo("AI-002");
        assertThat(retry.getErrorDetail()).contains("/verify_point");
        assertThat(r.sink().pass1.get(1).getAttempt()).isEqualTo(2);
        // the re-request carries the previous answer and the error locations
        assertThat(llm.userMessages.get(1)).contains("이전 응답의 오류");
    }

    @Test
    void persistentSchemaFailureFallsBackToRules() {
        FakeLlm llm = new FakeLlm();
        llm.override = (pass, n) -> "{\"bad\":true}";
        Run r = run(settings(), llm, null, true);
        // Pass 1 aborted on the failure rate: no flow is DONE, the rest are handled in rule mode
        assertThat(r.outcome().flowStatus().values()).allMatch(v -> v.equals("FAILED") || v.equals("SKIPPED"));
        assertThat(r.codes()).contains("AI-002");
        // failure-rate guard: Pass 1 stops after 5 attempts (3 tries each = 15 calls)
        assertThat(llm.methodCalls.get()).isEqualTo(15);
        FlowResult save = r.sink().byUrl("/cosy/restde/save.do");
        assertThat(save.getSteps()).allMatch(s -> "RULE".equals(s.getAiSource()) && s.getAiDesc() != null);
        assertThat(save.getSummary().getAiSource()).isEqualTo("RULE");
        assertThat(save.getPhases()).isNotEmpty().allMatch(p -> "RULE".equals(p.getSource()));
        assertThat(MermaidLint.check(save.getSummary().getMermaid())).isEmpty();
        // rule verify points survive
        assertThat(save.getSteps()).anyMatch(s -> "Y".equals(s.getVerifySuggest()));
    }

    @Test
    void disabledModeProducesRuleResults() {
        Run r = run(settings(), null, null, false);
        assertThat(r.outcome().stats()).containsEntry("mode", "DISABLED").containsEntry("reason", "analyzer.ai.enabled=false");
        assertThat(r.outcome().flowStatus().values()).isNotEmpty().allMatch("SKIPPED"::equals);
        for (FlowResult f : r.sink().flows) {
            assertThat(f.getCalls()).isEmpty();
            assertThat(f.getSteps()).allMatch(s -> "RULE".equals(s.getAiSource()) && s.getAiPromptVer() == null);
            assertThat(MermaidLint.check(f.getSummary().getMermaid())).isEmpty();
        }
    }

    @Test
    void deadEngineOpensTheCircuit() {
        FakeLlm llm = new FakeLlm();
        llm.failure = FakeLlm.down();
        AnalyzerProperties.Ai ai = settings();
        ai.setCircuitOpenAfter(3);
        Run r = run(ai, llm, null, true);
        assertThat(r.outcome().stats()).containsEntry("circuitOpen", true);
        assertThat(r.outcome().stats().get("calls")).isEqualTo(3);
        assertThat(r.codes()).contains("AI-001");
        assertThat(r.outcome().flowStatus().values()).allMatch(s -> s.equals("FAILED") || s.equals("SKIPPED"));
        assertThat(r.sink().flows).allMatch(f -> f.getSummary().getMermaid() != null);
    }

    @Test
    void hallucinatedIdentifierIsWarned() {
        FakeLlm llm = new FakeLlm();
        llm.override = (pass, n) -> {
            if (!"method".equals(pass) || n != 1) {
                return null;
            }
            return "{\"ai_desc\":\"TB_NOT_THERE 테이블을 갱신한다.\",\"biz_term\":\"갱신\",\"verify_point\":\"N\","
                    + "\"verify_reason\":\"READ_ONLY\",\"verify_note\":\"\",\"evidence\":[\"M1\"],\"confidence\":\"HIGH\"}";
        };
        Run r = run(settings(), llm, null, true);
        assertThat(r.issues().issues()).anyMatch(i -> "AI-005".equals(i.getIssueCode()) && i.getMessage().contains("TB_NOT_THERE"));
    }

    @Test
    void longFlowsAreChunked() {
        AnalyzerProperties.Ai ai = settings();
        ai.setPass2ChunkSteps(2);
        FakeLlm llm = new FakeLlm();
        Run r = run(ai, llm, null, true);
        assertThat(r.outcome().flowStatus().values()).allMatch("DONE"::equals);
        FlowResult save = r.sink().byUrl("/cosy/restde/save.do");
        int steps = save.getSteps().size();
        assertThat(save.getCalls()).hasSize((steps + 1) / 2);
        // phases are renumbered across chunks and cover every step
        for (int i = 0; i < save.getPhases().size(); i++) {
            assertThat(save.getPhases().get(i).getPhaseNo()).isEqualTo(i + 1);
        }
        assertThat(save.getSteps()).allMatch(s -> s.getPhaseNo() != null);
        assertThat(llm.userMessages).anyMatch(m -> m.contains("\"prevPhases\""));
    }

    /** Acceptance 19.4-7: no source text reaches the application log, even on failures. */
    @Test
    void sourceCodeNeverReachesTheLog() {
        ch.qos.logback.classic.Logger root = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory
                .getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> app = new ch.qos.logback.core.read.ListAppender<>();
        app.start();
        ch.qos.logback.classic.Level level = root.getLevel();
        root.setLevel(ch.qos.logback.classic.Level.DEBUG);
        root.addAppender(app);
        FakeLlm llm = new FakeLlm();
        try {
            llm.override = (pass, n) -> n % 2 == 0 ? "{\"bad\":true}" : null;
            Run r = run(settings(), llm, null, true);
            assertThat(r.outcome().flowStatus()).isNotEmpty();
        } finally {
            root.detachAppender(app);
            root.setLevel(level);
        }
        List<String> snippetLines = new ArrayList<>();
        for (String user : llm.userMessages) {
            if (!user.contains("<facts>")) {
                continue;
            }
            Object snippet = FakeLlm.grounding(user).get("snippet");
            if (snippet != null) {
                for (String ln : String.valueOf(snippet).split("\n")) {
                    if (ln.strip().length() >= 20) {
                        snippetLines.add(ln.strip());
                    }
                }
            }
        }
        assertThat(snippetLines).isNotEmpty();
        List<String> logged = new ArrayList<>();
        for (ch.qos.logback.classic.spi.ILoggingEvent e : app.list) {
            logged.add(e.getFormattedMessage() + (e.getThrowableProxy() == null ? "" : " " + e.getThrowableProxy().getMessage()));
        }
        for (String line : snippetLines) {
            assertThat(logged).as(line).noneMatch(m -> m.contains(line));
        }
        // issues carry the target key and the error, never the grounding
        assertThat(run(settings(), llm, null, true).issues().issues())
                .allMatch(i -> snippetLines.stream().noneMatch(l -> i.getMessage().contains(l)));
    }

    @Test
    void flowCapSkipsTheRest() {
        AnalyzerProperties.Ai ai = settings();
        ai.setMaxFlowsPerRun(1);
        Run r = run(ai, new FakeLlm(), null, true);
        assertThat(r.outcome().stats()).containsEntry("targetFlows", 1);
        assertThat(r.outcome().flowStatus().values().stream().filter("DONE"::equals)).hasSize(1);
        assertThat(r.codes()).contains("AI-003");
    }
}
