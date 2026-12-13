package com.testmanager.analyzer.ai;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.OpenAiCompatClient;
import com.testmanager.analyzer.ai.model.CallLog;
import com.testmanager.analyzer.ai.model.FlowResult;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Smoke run of the agent on the cosy fixture against a real local OpenAI-compatible engine
 * (e.g. LM Studio). Prints statistics only; asserts nothing about answer quality.
 * Opt-in: ./mvnw test -Dit.llm=true -Dit.llm.url=http://localhost:1234 -Dit.llm.model=...
 */
@EnabledIfSystemProperty(named = "it.llm", matches = "true")
class AiLocalModelSmokeTest {

    @Test
    void smoke() throws Exception {
        AiAnnotatorFixtureTest.analyze();
        String url = System.getProperty("it.llm.url", "http://localhost:1234");
        String model = System.getProperty("it.llm.model", "llama-2-7b-chat-hf");
        int ctx = Integer.getInteger("it.llm.ctx", 4096);
        AnalyzerProperties.Ai ai = new AnalyzerProperties.Ai();
        ai.setEnabled(true);
        ai.setEngine("openai");
        ai.setMaxFlowsPerRun(Integer.getInteger("it.llm.flows", 2));
        ai.getProfiles().values().forEach(p -> {
            p.setModel(model);
            p.setNumCtx(ctx);
            p.setConcurrency(1);
        });
        LlmCaller caller = new LlmCaller(new OpenAiCompatClient(url, Duration.ofSeconds(5)), 1, 0, 3, null);
        AiAnnotator a = new AiAnnotator(ai, AiUnitTest.PROMPTS, caller, null, new AiProgress());
        AiAnnotatorFixtureTest.Collect sink = new AiAnnotatorFixtureTest.Collect();
        IssueCollector issues = new IssueCollector("AI_DONE", 1000);
        AiAnnotator.Outcome o = a.run(AiAnnotatorFixtureTest.facts(), null,
                new AiAnnotator.Options(true, "fast", "fast", false, null), sink, issues);
        System.out.println("SMOKE stats " + o.stats());
        for (CallLog l : sink.pass1) {
            System.out.println("SMOKE pass1 " + l.getResult() + " " + l.getErrorCode() + " " + l.getLatencyMs() + "ms "
                    + l.getErrorDetail());
        }
        for (FlowResult f : sink.flows) {
            if (!"SKIPPED".equals(f.getStatus())) {
                System.out.println("SMOKE flow " + f.getFlowId() + " " + f.getStatus() + " title=" + f.getSummary().getTitle());
                f.getCalls().forEach(l -> System.out.println("SMOKE pass2 " + l.getResult() + " " + l.getErrorCode() + " "
                        + l.getLatencyMs() + "ms " + l.getErrorDetail()));
                f.getSteps().forEach(s -> System.out.println("SMOKE   step " + s.getStepSeq() + " [" + s.getAiSource() + "] "
                        + s.getAiDesc() + " verify=" + s.getVerifySuggest()));
            }
        }
        issues.issues().forEach(i -> System.out.println("SMOKE issue " + i.getIssueCode() + " " + i.getMessage()));
    }
}
