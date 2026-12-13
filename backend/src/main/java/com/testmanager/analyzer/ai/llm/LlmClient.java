package com.testmanager.analyzer.ai.llm;

import java.util.List;

/** One engine (design 11.1). Implementations absorb the API differences; they do not retry. */
public interface LlmClient {

    String engine();

    LlmResponse chat(LlmRequest request);

    Health health();

    record Health(boolean up, List<String> models, String error) {
    }
}
