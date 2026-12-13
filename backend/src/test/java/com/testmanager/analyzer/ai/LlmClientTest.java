package com.testmanager.analyzer.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.ai.llm.OllamaClient;
import com.testmanager.analyzer.ai.llm.OpenAiCompatClient;
import com.testmanager.analyzer.ai.prompt.PromptSet;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;

/** Engine clients and transport resilience against an HTTP stub (design 11.1–11.3, 16장, 19.2). */
class LlmClientTest {

    static final String GROUNDING = "{\"method\":{\"id\":\"M1\",\"name\":\"selectList\"},\"sqls\":[],\"calls\":[],"
            + "\"ruleVerify\":{\"id\":\"R1\"}}";

    StubLlmServer stub;

    @BeforeEach
    void start() throws Exception {
        stub = new StubLlmServer();
    }

    @AfterEach
    void stop() {
        stub.close();
    }

    static LlmRequest request(Duration timeout) {
        PromptSet p = AiUnitTest.PROMPTS;
        return new LlmRequest("qwen2.5-coder:7b-instruct", p.messages(PromptSet.Pass.METHOD, GROUNDING),
                p.schema(PromptSet.Pass.METHOD), "method_annotation", 0.1, 42, 16384, 512, timeout);
    }

    @Test
    @SuppressWarnings("unchecked")
    void ollamaRequestFormat() {
        LlmClient c = new OllamaClient(stub.baseUrl(), Duration.ofSeconds(2));
        LlmResponse r = c.chat(request(Duration.ofSeconds(5)));
        assertThat(r.content()).contains("\"verify_point\":\"N\"");
        assertThat(r.promptTokens()).isEqualTo(321);
        assertThat(r.completionTokens()).isEqualTo(45);
        assertThat(r.truncated()).isFalse();
        Map<String, Object> body = stub.bodies.get(0);
        assertThat(body).containsEntry("model", "qwen2.5-coder:7b-instruct").containsEntry("stream", false)
                .containsKey("format");
        Map<String, Object> opt = (Map<String, Object>) body.get("options");
        assertThat(((Number) opt.get("num_ctx")).intValue()).isEqualTo(16384);
        assertThat(((Number) opt.get("num_predict")).intValue()).isEqualTo(512);
        assertThat(((Number) opt.get("seed")).intValue()).isEqualTo(42);
    }

    @Test
    @SuppressWarnings("unchecked")
    void openAiRequestFormat() {
        LlmClient c = new OpenAiCompatClient(stub.baseUrl(), Duration.ofSeconds(2));
        LlmResponse r = c.chat(request(Duration.ofSeconds(5)));
        assertThat(r.content()).contains("\"confidence\":\"HIGH\"");
        Map<String, Object> body = stub.bodies.get(0);
        Map<String, Object> rf = (Map<String, Object>) body.get("response_format");
        assertThat(rf).containsEntry("type", "json_schema");
        Map<String, Object> js = (Map<String, Object>) rf.get("json_schema");
        assertThat(js).containsEntry("name", "method_annotation").containsEntry("strict", true);
        assertThat(((Number) body.get("max_tokens")).intValue()).isEqualTo(512);
    }

    @Test
    void healthListsModels() {
        stub.models = List.of("qwen2.5-coder:7b-instruct");
        assertThat(new OllamaClient(stub.baseUrl(), Duration.ofSeconds(2)).health().models())
                .containsExactly("qwen2.5-coder:7b-instruct");
        assertThat(new OpenAiCompatClient(stub.baseUrl(), Duration.ofSeconds(2)).health().models())
                .containsExactly("qwen2.5-coder:7b-instruct");
        LlmClient.Health down = new OllamaClient("http://127.0.0.1:1", Duration.ofSeconds(1)).health();
        assertThat(down.up()).isFalse();
    }

    @Test
    void truncatedAnswerIsFlagged() {
        stub.script = n -> new StubLlmServer.Reply(200,
                "{\"message\":{\"role\":\"assistant\",\"content\":\"{\\\"ai_desc\\\":\"},\"done\":true,\"done_reason\":\"length\"}", 0);
        assertThat(new OllamaClient(stub.baseUrl(), Duration.ofSeconds(2)).chat(request(Duration.ofSeconds(5))).truncated())
                .isTrue();
    }

    @Test
    void retriesServerErrorsThenSucceeds() {
        stub.script = n -> n <= 2 ? new StubLlmServer.Reply(503, null, 0) : null;
        List<String> attempts = new ArrayList<>();
        LlmCaller caller = new LlmCaller(new OllamaClient(stub.baseUrl(), Duration.ofSeconds(2)), 3, 10, 5, null);
        LlmResponse r = caller.call(request(Duration.ofSeconds(5)),
                (a, res, err, ms) -> attempts.add(a + ":" + (err == null ? "OK" : err.code())));
        assertThat(r.content()).isNotBlank();
        assertThat(attempts).containsExactly("1:AI_001", "2:AI_001", "3:OK");
        assertThat(stub.requests.get()).isEqualTo(3);
    }

    @Test
    void clientErrorIsNotRetried() {
        stub.script = n -> new StubLlmServer.Reply(400, "{\"error\":\"model not found\"}", 0);
        LlmCaller caller = new LlmCaller(new OllamaClient(stub.baseUrl(), Duration.ofSeconds(2)), 3, 10, 5, null);
        assertThatThrownBy(() -> caller.call(request(Duration.ofSeconds(5)), (a, res, err, ms) -> { }))
                .isInstanceOfSatisfying(LlmException.class, e -> {
                    assertThat(e.code()).isEqualTo(ErrorCode.AI_006);
                    assertThat(e.getMessage()).contains("400").contains("model not found");
                });
        assertThat(stub.requests.get()).isEqualTo(1);
        assertThat(caller.isOpen()).isFalse();
    }

    @Test
    void timeoutIsRetryableTransportError() {
        stub.script = n -> new StubLlmServer.Reply(200, null, 1500);
        LlmClient c = new OllamaClient(stub.baseUrl(), Duration.ofSeconds(2));
        assertThatThrownBy(() -> c.chat(request(Duration.ofMillis(300))))
                .isInstanceOfSatisfying(LlmException.class, e -> {
                    assertThat(e.code()).isEqualTo(ErrorCode.AI_001);
                    assertThat(e.retryable()).isTrue();
                    assertThat(e.getMessage()).contains("시간 초과");
                });
    }

    @Test
    void circuitOpensAfterConsecutiveFailures() {
        LlmCaller caller = new LlmCaller(new OllamaClient("http://127.0.0.1:1", Duration.ofMillis(500)), 1, 0, 2, null);
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> caller.call(request(Duration.ofSeconds(1)), (a, res, err, ms) -> { }))
                    .isInstanceOfSatisfying(LlmException.class, e -> assertThat(e.circuitOpen()).isFalse());
        }
        assertThat(caller.isOpen()).isTrue();
        assertThatThrownBy(() -> caller.call(request(Duration.ofSeconds(1)), (a, res, err, ms) -> { }))
                .isInstanceOfSatisfying(LlmException.class, e -> assertThat(e.circuitOpen()).isTrue());
    }

    @Test
    void hostAllowList() {
        AnalyzerProperties.Ai ai = new AnalyzerProperties.Ai();
        ai.setBaseUrl("http://10.0.0.5:11434");
        assertThatThrownBy(() -> LlmClients.create(ai)).isInstanceOfSatisfying(LlmException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_006));
        ai.setAllowedHosts(List.of("10.0.0.5"));
        assertThat(LlmClients.create(ai).engine()).isEqualTo("ollama");
        ai.setEngine("openai");
        assertThat(LlmClients.create(ai)).isInstanceOf(OpenAiCompatClient.class);
        ai.setEngine("bogus");
        assertThatThrownBy(() -> LlmClients.create(ai)).isInstanceOf(LlmException.class);
    }
}
