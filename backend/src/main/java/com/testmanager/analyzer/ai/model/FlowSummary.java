package com.testmanager.analyzer.ai.model;

import lombok.Getter;
import lombok.Setter;

/** TB_AI_FLOW_SUMMARY row: flow title, summary, menu/screen context and the Mermaid diagram. */
@Getter
@Setter
public class FlowSummary {
    private long flowId;
    private String title;
    private String summary;
    private String uiContextJson;
    private String mermaid;
    private String aiModel;
    private String aiPromptVer;
    /** LLM / RULE */
    private String aiSource;
    /** AI_STATUS of the flow when the summary was written */
    private String status;
}
