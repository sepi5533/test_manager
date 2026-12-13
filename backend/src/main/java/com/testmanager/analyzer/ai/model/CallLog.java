package com.testmanager.analyzer.ai.model;

import lombok.Getter;
import lombok.Setter;

/** TB_AI_CALL_LOG row: one engine attempt. Request and response bodies are not kept (design 16장). */
@Getter
@Setter
public class CallLog {
    private Long flowId;
    private Long methodId;
    private int passNo;
    private int attempt;
    private String engine;
    private String aiModel;
    private String aiPromptVer;
    private Integer promptTokens;
    private Integer completionTokens;
    private Long latencyMs;
    /** OK / RETRY / FAIL */
    private String result;
    private String errorCode;
    private String errorDetail;
    /** masked request + response, only when analyzer.ai.store-masked-body=true */
    private String maskedBody;
}
