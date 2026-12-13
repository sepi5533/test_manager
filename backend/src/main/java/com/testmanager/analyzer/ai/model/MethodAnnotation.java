package com.testmanager.analyzer.ai.model;

import java.util.List;
import java.util.Map;

/**
 * Pass 1 result for one method (design 8.1). {@code evidence} holds real keys
 * ([{id, type, key}]); {@code status} is OK, FAILED or SKIPPED (budget, circuit open).
 */
public record MethodAnnotation(long methodId, String status, String source, String desc, String bizTerm,
                               String verify, String verifyReason, String verifyNote,
                               List<Map<String, Object>> evidence, String confidence, String model, String errorCode) {

    public boolean ok() {
        return "OK".equals(status);
    }

    public static MethodAnnotation failed(long methodId, String status, String errorCode, String model) {
        return new MethodAnnotation(methodId, status, null, null, null, null, null, null, List.of(), null, model, errorCode);
    }
}
