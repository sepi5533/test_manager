package com.testmanager.analyzer.userflow;

import java.util.LinkedHashMap;
import java.util.Map;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/** HITL-xxx failure with extra ProblemDetail properties (errors, warnings, lockedBy …) (step3 11장·12.1). */
public class HitlException extends AnalyzerException {

    private final Map<String, Object> properties = new LinkedHashMap<>();

    public HitlException(ErrorCode code, String message) {
        super(code, message);
    }

    public HitlException with(String key, Object value) {
        properties.put(key, value);
        return this;
    }

    public Map<String, Object> properties() {
        return properties;
    }
}
