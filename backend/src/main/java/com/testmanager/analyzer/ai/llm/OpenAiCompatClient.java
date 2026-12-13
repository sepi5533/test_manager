package com.testmanager.analyzer.ai.llm;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI-compatible {@code POST /v1/chat/completions} (vLLM, also LM Studio and similar) with
 * {@code response_format = {type: json_schema, json_schema: {name, strict: true, schema}}} (design 11.1).
 */
public class OpenAiCompatClient extends HttpLlmClient {

    public OpenAiCompatClient(String baseUrl, Duration connectTimeout) {
        super(baseUrl, connectTimeout);
    }

    @Override
    public String engine() {
        return "openai";
    }

    @Override
    public LlmResponse chat(LlmRequest r) {
        Map<String, Object> jsonSchema = new LinkedHashMap<>();
        jsonSchema.put("name", r.schemaName());
        jsonSchema.put("strict", true);
        jsonSchema.put("schema", r.schema());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", r.model());
        body.put("temperature", r.temperature());
        body.put("seed", r.seed());
        body.put("max_tokens", r.maxTokens());
        body.put("stream", false);
        body.put("response_format", Map.of("type", "json_schema", "json_schema", jsonSchema));
        body.put("messages", OllamaClient.messages(r));
        long t0 = System.currentTimeMillis();
        Map<String, Object> res = post("/v1/chat/completions", body, r.timeout());
        Object choices = res.get("choices");
        if (!(choices instanceof List<?> l) || l.isEmpty()) {
            throw LlmException.transport("OpenAI 호환 응답에 choices 없음", null);
        }
        Map<String, Object> choice = mapOf(l.get(0));
        Object content = mapOf(choice.get("message")).get("content");
        if (content == null) {
            throw LlmException.transport("OpenAI 호환 응답에 message.content 없음", null);
        }
        Map<String, Object> usage = mapOf(res.get("usage"));
        return new LlmResponse(String.valueOf(content), intOf(usage.get("prompt_tokens")),
                intOf(usage.get("completion_tokens")), "length".equals(choice.get("finish_reason")),
                System.currentTimeMillis() - t0);
    }

    @Override
    public Health health() {
        try {
            Object data = get("/v1/models", Duration.ofSeconds(10)).get("data");
            List<String> ids = new ArrayList<>();
            if (data instanceof List<?> l) {
                for (Object o : l) {
                    Object id = mapOf(o).get("id");
                    if (id != null) {
                        ids.add(String.valueOf(id));
                    }
                }
            }
            return new Health(true, ids, null);
        } catch (LlmException e) {
            return new Health(false, List.of(), e.getMessage());
        }
    }
}
