package com.testmanager.analyzer.ai.llm;

/**
 * Engine answer. {@code truncated} is true when generation stopped at the token limit
 * (Ollama {@code done_reason=length}, OpenAI {@code finish_reason=length}); it is treated as AI-002.
 */
public record LlmResponse(String content, Integer promptTokens, Integer completionTokens, boolean truncated,
                          long latencyMs) {
}
