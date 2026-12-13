package com.testmanager.analyzer.ai.llm;

import com.testmanager.analyzer.common.ErrorCode;

/**
 * Engine call failure. AI-001 (connection, timeout, 5xx) is retryable; AI-006 (4xx, unknown model,
 * configuration) is not (design 11.3, 12.1). {@code circuitOpen} marks a call refused by the breaker.
 */
public class LlmException extends RuntimeException {

    private final ErrorCode code;
    private final boolean retryable;
    private final boolean circuitOpen;

    public LlmException(ErrorCode code, String message, boolean retryable, boolean circuitOpen, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.retryable = retryable;
        this.circuitOpen = circuitOpen;
    }

    public static LlmException transport(String message, Throwable cause) {
        return new LlmException(ErrorCode.AI_001, message, true, false, cause);
    }

    public static LlmException request(String message) {
        return new LlmException(ErrorCode.AI_006, message, false, false, null);
    }

    public static LlmException circuit(String message) {
        return new LlmException(ErrorCode.AI_001, message, false, true, null);
    }

    public ErrorCode code() {
        return code;
    }

    public boolean retryable() {
        return retryable;
    }

    public boolean circuitOpen() {
        return circuitOpen;
    }
}
