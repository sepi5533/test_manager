package com.testmanager.analyzer.ai.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/** Everything the agent writes for one flow, committed in one transaction (design 5.1). */
@Getter
@Setter
public class FlowResult {
    private long flowId;
    /** AI_STATUS: DONE / PARTIAL / FAILED / SKIPPED */
    private String status;
    private FlowSummary summary;
    private List<FlowPhase> phases = new ArrayList<>();
    private List<StepAi> steps = new ArrayList<>();
    private List<CallLog> calls = new ArrayList<>();
}
