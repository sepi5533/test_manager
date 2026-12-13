package com.testmanager.analyzer.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/** TB_ANALYSIS_FLOW header + its RAW_METHOD_MATRIX steps. */
@Getter
@Setter
public class FlowFact {
    private long flowId;
    private String flowKey;
    private String flowKeyHash;
    private long entryMethodId;
    private String entryType;
    private String httpMethod;
    private String urlPath;
    private String entryDetail;
    private int maxDepth;
    private int dbStepCount;
    private int extIfCount;
    private int verifyPointCount;
    private int cycleCutCount;
    private int unresolvedCount;
    private boolean truncated;
    private List<FlowStep> steps = new ArrayList<>();

    public int getStepCount() {
        return steps.size();
    }
}
