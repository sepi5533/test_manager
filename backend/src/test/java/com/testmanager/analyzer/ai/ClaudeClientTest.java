package com.testmanager.analyzer.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.testmanager.analyzer.ai.llm.ClaudeClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;

/** Claude engine (Anthropic Java SDK) against a local /v1/messages stub. */
class ClaudeClientTest {

    record Reply(int status, String body) {
    }

    HttpServer server;
    final List<Map<String, Object>> bodies = Collections.synchronizedList(new ArrayList<>());
    final List<String> betas = Collections.synchronizedList(new ArrayList<>());
    volatile IntFunction<Reply> script;

    static String message(String text, String stop) {
        return JsonUtil.toJson(Map.of("id", "msg_1", "type", "message", "role", "assistant", "model", "claude-opus-5-5",
                "content", List.of(Map.of("type", "text", "text", text)), "stop_reason", stop,
                "usage", Map.of("input_tokens", 120, "output_tokens", 30)));
    }

    @BeforeEach
    void start() throws Exception {
        script = n -> new Reply(200, message("{\"ok\":true}", "end_turn"));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", this::handle);
        server.createContext("/v1/models", ex -> send(ex, 200, JsonUtil.toJson(Map.of("data",
                List.of(Map.of("id", "claude-opus-5-5", "type", "model", "display_name", "Claude Opus 5.5",
                        "created_at", "2026-11-01T00:00:00Z")), "has_more", false, "first_id", "claude-opus-5-5",
                "last_id", "claude-opus-5-5"))));
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void handle(HttpExchange ex) throws java.io.IOException {
        bodies.add(JsonUtil.toMap(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
        betas.add(String.valueOf(ex.getRequestHeaders().getFirst("anthropic-beta")));
        Reply r = script.apply(bodies.size());
        send(ex, r.status(), r.body());
    }

    private static void send(HttpExchange ex, int status, String body) throws java.io.IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    ClaudeClient client() {
        AnalyzerProperties.Claude c = new AnalyzerProperties.Claude();
        c.setApiKey("test-key");
        c.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        return new ClaudeClient(c);
    }

    static LlmRequest request() {
        Map<String, Object> schema = Map.of("type", "object", "properties", Map.of("ok", Map.of("type", "boolean")),
                "required", List.of("ok"), "additionalProperties", false);
        return new LlmRequest("claude-opus-5-5", List.of(LlmRequest.Message.system("규칙"), LlmRequest.Message.user("입력")),
                schema, "testgen_t1", 0.2, 42, 16384, 2048, Duration.ofSeconds(30));
    }

    @Test
    @SuppressWarnings("unchecked")
    void requestShapeAndAnswer() {
        LlmResponse r = client().chat(request());
        assertThat(r.content()).isEqualTo("{\"ok\":true}");
        assertThat(r.promptTokens()).isEqualTo(120);
        assertThat(r.completionTokens()).isEqualTo(30);
        assertThat(r.truncated()).isFalse();
        Map<String, Object> body = bodies.get(0);
        assertThat(body).containsEntry("model", "claude-opus-5-5").containsEntry("system", "규칙")
                .doesNotContainKeys("temperature", "seed");
        assertThat(((Number) body.get("max_tokens")).intValue()).isEqualTo(16000);
        Map<String, Object> oc = (Map<String, Object>) body.get("output_config");
        assertThat(oc).containsEntry("effort", "medium");
        Map<String, Object> format = (Map<String, Object>) oc.get("format");
        assertThat(format).containsEntry("type", "json_schema");
        assertThat((Map<String, Object>) format.get("schema")).containsEntry("type", "object");
        assertThat(body).containsEntry("fallbacks", "default");
        assertThat(betas.get(0)).contains("server-side-fallback-2026-07-01");
    }

    @Test
    void unsupportedSchemaFallsBackToPromptOnly() {
        script = n -> n == 1 ? new Reply(400, "{\"type\":\"error\",\"error\":{\"type\":\"invalid_request_error\","
                + "\"message\":\"output_config.format.schema: unsupported keyword\"}}") : new Reply(200, message("{\"ok\":true}", "end_turn"));
        ClaudeClient c = client();
        assertThat(c.chat(request()).content()).isEqualTo("{\"ok\":true}");
        assertThat(((Map<?, ?>) bodies.get(1).get("output_config")).containsKey("format")).isFalse();
        c.chat(request());
        assertThat(((Map<?, ?>) bodies.get(2).get("output_config")).containsKey("format")).isFalse();
    }

    @Test
    void refusalAndTruncation() {
        script = n -> new Reply(200, message("", "refusal"));
        assertThatThrownBy(() -> client().chat(request())).isInstanceOfSatisfying(LlmException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_006));
        script = n -> new Reply(200, message("{\"ok\":", "max_tokens"));
        assertThat(client().chat(request()).truncated()).isTrue();
    }

    @Test
    void authErrorIsNotRetryable() {
        script = n -> new Reply(401, "{\"type\":\"error\",\"error\":{\"type\":\"authentication_error\",\"message\":\"invalid x-api-key\"}}");
        assertThatThrownBy(() -> client().chat(request())).isInstanceOfSatisfying(LlmException.class, e -> {
            assertThat(e.code()).isEqualTo(ErrorCode.AI_006);
            assertThat(e.retryable()).isFalse();
            assertThat(e.getMessage()).contains("401").contains("ant auth login");
        });
    }

    @Test
    void healthAndFactory() {
        assertThat(client().health().models()).containsExactly("claude-opus-5-5");
        AnalyzerProperties.Ai ai = new AnalyzerProperties.Ai();
        ai.getClaude().setApiKey("k");
        AnalyzerProperties.Ai c = ai.forClaude();
        assertThat(c.getEngine()).isEqualTo("claude");
        assertThat(c.profile("fast").getModel()).isEqualTo("claude-opus-5-5");
        assertThat(c.profile("quality").getModel()).isEqualTo("claude-opus-5-5");
        assertThat(LlmClients.create(c)).isInstanceOf(ClaudeClient.class);
        assertThat(ai.getEngine()).isEqualTo("ollama");
    }
}
