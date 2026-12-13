package com.testmanager.analyzer.userflow.model;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/** TB_USER_FLOW row (step3 10.3). */
@Getter
@Setter
public class UfHeader {
    private Long uflowId;
    private String projectCode;
    private String flowKeyHash;
    private String flowKey;
    private Integer versionNo;
    private String status;
    private String originKind;
    private Long parentUflowId;
    private long baseRunId;
    private long baseFlowId;
    private String rawStructFp;
    private String rawAiFp;
    private String aiModel;
    private String aiPromptVer;
    private String entryType;
    private String httpMethod;
    private String urlPath;
    private String uiContextJson;
    private String flowTitle;
    private String flowSummary;
    private String mermaidText;
    private String statsJson;
    private String rebaseReportJson;
    private String confirmMemo;
    private long lockVersion;
    private String createdBy;
    private LocalDateTime createdAt;
    private String modId;
    private LocalDateTime modDt;
    private String confirmedBy;
    private LocalDateTime confirmedAt;
}
