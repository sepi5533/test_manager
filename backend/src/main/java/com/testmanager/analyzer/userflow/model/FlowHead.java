package com.testmanager.analyzer.userflow.model;

import lombok.Getter;
import lombok.Setter;

/** TB_ANALYSIS_FLOW head with the RUN's project and status (step3 8.1). */
@Getter
@Setter
public class FlowHead {
    private long flowId;
    private long runId;
    private String projectCode;
    private String runStatus;
    private String flowKey;
    private String flowKeyHash;
    private Long entryMethodId;
    private String entryType;
    private String httpMethod;
    private String urlPath;
    private int stepCount;
    private int verifyPointCount;
    private String aiStatus;
    private String rawStructFp;
    private String rawAiFp;
}
