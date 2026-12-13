package com.testmanager.analyzer.model;

import com.testmanager.analyzer.common.ErrorCode;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class IssueFact {
    private long runId;
    private String stage;
    private String severity;      // ERROR / WARN / INFO
    private String issueCode;
    private String message;
    private String filePath;
    private Integer lineNo;
    private String targetKey;

    public static IssueFact of(String stage, String severity, ErrorCode code, String message,
                               String filePath, Integer lineNo, String targetKey) {
        IssueFact f = new IssueFact();
        f.stage = stage;
        f.severity = severity;
        f.issueCode = code.code();
        f.message = message;
        f.filePath = filePath;
        f.lineNo = lineNo;
        f.targetKey = targetKey;
        return f;
    }
}
