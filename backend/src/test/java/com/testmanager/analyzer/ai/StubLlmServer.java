package com.testmanager.analyzer.ai;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Ollama / OpenAI-compatible HTTP stub on the JDK HttpServer (design 19.2). Answers come from a
 * {@link FakeLlm}; {@link #script} can force status codes or delays per request number.
 */
public class StubLlmServer implements AutoCloseable {

    public record Reply(int status, String body, long delayMillis) {
    }

    private final HttpServer server;
    public final FakeLlm llm = new FakeLlm();
    public final AtomicInteger requests = new AtomicInteger();
    public final List<Map<String, Object>> bodies = java.util.Collections.synchronizedList(new ArrayList<>());
    /** request number (1-based) → forced reply, or null for the FakeLlm answer */
    public volatile Function<Integer, Reply> script = n -> null;
    public volatile List<String> models = List.of();

    public StubLlmServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", ex -> handle(ex, true));
        server.createContext("/v1/chat/completions", ex -> handle(ex, false));
        server.createContext("/api/tags", ex -> send(ex, 200, JsonUtil.toJson(Map.of("models",
                models.stream().map(m -> Map.of("name", m)).toList()))));
        server.createContext("/v1/models", ex -> send(ex, 200, JsonUtil.toJson(Map.of("data",
                models.stream().map(m -> Map.of("id", m)).toList()))));
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @SuppressWarnings("unchecked")
    private void handle(HttpExchange ex, boolean ollama) throws IOException {
        int n = requests.incrementAndGet();
        Map<String, Object> body = JsonUtil.toMap(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        bodies.add(body);
        Reply forced = script.apply(n);
        if (forced != null) {
            if (forced.delayMillis() > 0) {
                try {
                    Thread.sleep(forced.delayMillis());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (forced.body() != null || forced.status() != 200) {
                send(ex, forced.status(), forced.body() == null ? "{\"error\":\"forced\"}" : forced.body());
                return;
            }
        }
        List<LlmRequest.Message> messages = new ArrayList<>();
        for (Object o : (List<Object>) body.get("messages")) {
            Map<String, Object> m = (Map<String, Object>) o;
            messages.add(new LlmRequest.Message((String) m.get("role"), (String) m.get("content")));
        }
        Map<String, Object> schema = ollama ? (Map<String, Object>) body.get("format")
                : (Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>) body.get("response_format"))
                        .get("json_schema")).get("schema");
        boolean flow = ((Map<String, Object>) schema.get("properties")).containsKey("flow_title");
        LlmRequest req = new LlmRequest(String.valueOf(body.get("model")), messages, schema,
                flow ? "flow_structure" : "method_annotation", 0, 0, 0, 0, Duration.ofSeconds(1));
        String content = llm.chat(req).content();
        String out = ollama
                ? JsonUtil.toJson(Map.of("message", Map.of("role", "assistant", "content", content), "done", true,
                        "done_reason", "stop", "prompt_eval_count", 321, "eval_count", 45))
                : JsonUtil.toJson(Map.of("choices", List.of(Map.of("index", 0, "finish_reason", "stop",
                        "message", Map.of("role", "assistant", "content", content))),
                        "usage", Map.of("prompt_tokens", 321, "completion_tokens", 45)));
        send(ex, 200, out);
    }

    private static void send(HttpExchange ex, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
