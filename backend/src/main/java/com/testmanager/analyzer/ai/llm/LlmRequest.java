package com.testmanager.analyzer.ai.llm;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * One structured-output chat request (design 11.1). {@code schema} is passed to the engine as the
 * JSON Schema of the answer (Ollama {@code format}, OpenAI-compatible {@code response_format}).
 */
public record LlmRequest(String model, List<Message> messages, Map<String, Object> schema, String schemaName,
                         double temperature, long seed, int numCtx, int maxTokens, Duration timeout) {

    public record Message(String role, String content) {
        public static Message system(String c) {
            return new Message("system", c);
        }

        public static Message user(String c) {
            return new Message("user", c);
        }

        public static Message assistant(String c) {
            return new Message("assistant", c);
        }
    }

    public LlmRequest withMessages(List<Message> m, double temp) {
        return new LlmRequest(model, m, schema, schemaName, temp, seed, numCtx, maxTokens, timeout);
    }
}
