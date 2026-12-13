package com.testmanager.analyzer.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.AnalysisRunService;

/**
 * FULL RUN of the cosy fixture with the AI_DONE stage against the real Oracle and an Ollama stub
 * (design 19.2/19.3): RAW_METHOD_MATRIX AI columns, TB_AI_* tables, AI_STATUS, DB cache, the 14장 API
 * service and the re-annotation job. Opt-in: ./mvnw test -Dit.oracle=true
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "it.oracle", matches = "true")
class AiPipelineOracleTest {

    static final StubLlmServer STUB;

    static {
        try {
            STUB = new StubLlmServer();
            STUB.models = List.of("qwen2.5-coder:7b-instruct", "qwen2.5-coder:32b-instruct");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void ai(DynamicPropertyRegistry r) {
        r.add("analyzer.ai.enabled", () -> "true");
        r.add("analyzer.ai.engine", () -> "ollama");
        r.add("analyzer.ai.base-url", STUB::baseUrl);
        r.add("analyzer.ai.retry.initial-backoff-millis", () -> "10");
    }

    @AfterAll
    static void stop() {
        STUB.close();
    }

    @Autowired
    AnalysisRunService runs;
    @Autowired
    AiRunService ai;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void fullRunWithAiStage() throws Exception {
        String fixture = Path.of(getClass().getResource("/fixtures/cosy").toURI()).toString();
        RunRecord done = run(fixture, "ON");
        long id = done.getRunId();
        @SuppressWarnings("unchecked")
        Map<String, Object> stats = (Map<String, Object>) JsonUtil.toMap(done.getStatsJson()).get("ai");
        assertThat(stats).containsEntry("mode", "ON").containsEntry("engine", "ollama");

        long flows = count("SELECT COUNT(*) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = ? AND STEP_COUNT > 0", id);
        assertThat(flows).isPositive();
        assertThat(count("SELECT COUNT(*) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = ? AND AI_STATUS = 'DONE'", id)).isEqualTo(flows);
        assertThat(count("SELECT COUNT(*) FROM TB_AI_FLOW_SUMMARY WHERE RUN_ID = ?", id)).isEqualTo(flows);
        assertThat(count("SELECT COUNT(*) FROM TB_AI_FLOW_PHASE WHERE RUN_ID = ?", id)).isGreaterThanOrEqualTo(flows);
        assertThat(count("SELECT COUNT(*) FROM RAW_METHOD_MATRIX WHERE RUN_ID = ? AND (AI_DESC IS NULL OR AI_SOURCE IS NULL "
                + "OR VERIFY_SUGGEST IS NULL OR PHASE_NO IS NULL)", id)).isZero();
        assertThat(count("SELECT COUNT(*) FROM RAW_METHOD_MATRIX WHERE RUN_ID = ? AND AI_SOURCE IN ('LLM','CACHE') "
                + "AND JSON_VALUE(AI_EVIDENCE_JSON, '$[0].id') IS NOT NULL", id)).isPositive();
        assertThat(count("SELECT COUNT(*) FROM TB_AI_CALL_LOG WHERE RUN_ID = ? AND PASS_NO = 2 AND RESULT = 'OK'", id))
                .isEqualTo(flows);
        assertThat(count("SELECT COUNT(*) FROM TB_AI_ANNOT_CACHE WHERE AI_PROMPT_VER = 'p2-20261208-1'", null)).isPositive();

        // API reads
        long flowId = jdbc.queryForObject("SELECT FLOW_ID FROM TB_ANALYSIS_FLOW WHERE RUN_ID = ? AND URL_PATH = '/cosy/restde/save.do'",
                Long.class, id);
        Map<String, Object> summary = ai.summary(flowId);
        assertThat(JsonUtil.toJson(summary.get("summary"))).contains("/cosy/restde/save.do");
        assertThat((List<?>) summary.get("phases")).isNotEmpty();
        List<Map<String, Object>> steps = ai.steps(flowId);
        assertThat(steps).isNotEmpty().allMatch(s -> s.get("verifySuggest") != null);
        String mermaid = ai.mermaid(flowId, null, null);
        assertThat(MermaidLint.check(mermaid)).isEmpty();
        assertThat(MermaidLint.check(ai.mermaid(flowId, 2, 1))).isEmpty();
        Map<String, Object> g = ai.grounding(flowId, 2, null);
        assertThat(JsonUtil.toJson(g)).contains("RestdeController");
        assertThat(ai.status(id).get("flowStatus")).isEqualTo(Map.of("DONE", (int) flows));
        assertThat(ai.health()).containsEntry("up", true);
        assertThat(((Number) ai.calls(id, null, 0, 10).get("total")).longValue()).isPositive();

        // re-annotation job: pass 1 comes from the cache now
        int before = STUB.llm.methodCalls.get();
        ai.annotateFlow(flowId, null, "it");
        for (int i = 0; i < 120 && !"DONE".equals(job(id)); i++) {
            Thread.sleep(250);
        }
        assertThat(job(id)).isEqualTo("DONE");
        assertThat(STUB.llm.methodCalls.get()).isEqualTo(before);
        assertThatThrownBy(() -> ai.annotateRun(id, new AiRunService.AnnotateRequest(null, null, "nope", null, null), "it"))
                .isInstanceOf(AnalyzerException.class);

        // ai=OFF on the RUN request: rule mode, flows SKIPPED (the engine is not called)
        STUB.script = n -> new StubLlmServer.Reply(503, null, 0);
        RunRecord off = run(fixture, "OFF");
        assertThat(count("SELECT COUNT(*) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = ? AND AI_STATUS = 'SKIPPED'", off.getRunId()))
                .isPositive();
        STUB.script = n -> null;
    }

    @SuppressWarnings("unchecked")
    private String job(long runId) {
        Map<String, Object> j = (Map<String, Object>) ai.status(runId).get("job");
        return j == null ? null : String.valueOf(j.get("state"));
    }

    private RunRecord run(String fixture, String aiMode) throws InterruptedException {
        RunRecord run = runs.create(new RunCreateRequest("IT-COSY-AI", "LOCAL", null, fixture, null, null, null, "API", "FULL",
                null, aiMode), "it");
        RunRecord done = run;
        for (int i = 0; i < 480 && !done.getStatus().matches("COMPLETED|FAILED"); i++) {
            Thread.sleep(500);
            done = runs.get(run.getRunId());
        }
        assertThat(done.getStatus()).as(done.getFailedStage() + " " + done.getErrorMessage()).isEqualTo("COMPLETED");
        return done;
    }

    private long count(String sql, Long runId) {
        return runId == null ? jdbc.queryForObject(sql, Long.class) : jdbc.queryForObject(sql, Long.class, runId);
    }
}
