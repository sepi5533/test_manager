package com.testmanager.analyzer.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FlowStep {
    private long flowId;
    private int stepSeq;
    private Integer parentStepSeq;
    private int callDepth;
    private Long methodId;
    private Long callId;
    private String stepKey;
    private String stepName;
    private String stepType;
    private String callKind;        // ENTRY for the root
    private String resolveStatus;
    private String cutReason;       // CYCLE_CUT / MAX_DEPTH / MAX_STEPS
    private Long sqlStmtId;
    private String sqlKey;
    private boolean dbAccess;
    private boolean extIf;
    private boolean verifyPoint;
    private String verifyReason;
}
