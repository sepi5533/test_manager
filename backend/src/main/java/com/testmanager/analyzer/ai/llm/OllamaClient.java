package com.testmanager.analyzer.ai.llm;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ollama {@code POST /api/chat} with {@code format} = JSON Schema (grammar-based sampling),
 * {@code stream=false}, explicit {@code num_ctx} (the default 2K–4K would cut snippets) and
 * {@code keep_alive} so the model stays loaded during a RUN (design 7.3, 11.1).
 */
public class OllamaClient extends HttpLlmClient {

    public OllamaClient(String baseUrl, Duration connectTimeout) {
        super(baseUrl, connectTimeout);
    }

    @Override
    public String engine() {
        return "ollama";
    }

    @Override
    public LlmResponse chat(LlmRequest r) {
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("temperature", r.temperature());
        options.put("seed", r.seed());
        options.put("num_ctx", r.numCtx());
        options.put("num_predict", r.maxTokens());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", r.model());
        body.put("stream", false);
        body.put("keep_alive", "30m");
        body.put("format", r.schema());
        body.put("options", options);
        body.put("messages", messages(r));
        long t0 = System.currentTimeMillis();
        Map<String, Object> res = post("/api/chat", body, r.timeout());
        Object content = mapOf(res.get("message")).get("content");
        if (content == null) {
            throw LlmException.transport("Ollama 응답에 message.content 없음", null);
        }
        return new LlmResponse(String.valueOf(content), intOf(res.get("prompt_eval_count")), intOf(res.get("eval_count")),
                "length".equals(res.get("done_reason")), System.currentTimeMillis() - t0);
    }

    @Override
    public Health health() {
        try {
            Object models = get("/api/tags", Duration.ofSeconds(10)).get("models");
            List<String> names = new ArrayList<>();
            if (models instanceof List<?> l) {
                for (Object o : l) {
                    Object n = mapOf(o).get("name");
                    if (n != null) {
                        names.add(String.valueOf(n));
                    }
                }
            }
            return new Health(true, names, null);
        } catch (LlmException e) {
            return new Health(false, List.of(), e.getMessage());
        }
    }

    static List<Map<String, Object>> messages(LlmRequest r) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (LlmRequest.Message m : r.messages()) {
            out.add(Map.of("role", m.role(), "content", m.content()));
        }
        return out;
    }
}
