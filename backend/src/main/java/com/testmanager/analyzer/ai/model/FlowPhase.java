package com.testmanager.analyzer.ai.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** TB_AI_FLOW_PHASE row: one business phase of a flow (design 10.2). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FlowPhase {
    private long flowId;
    private int phaseNo;
    private String name;
    private int fromSeq;
    private int toSeq;
    private String desc;
    /** LLM / RULE */
    private String source;
}
