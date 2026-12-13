package com.testmanager.analyzer.persist;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/** TB_ANALYSIS_RUN row. JSON columns are carried as text. */
@Getter
@Setter
public class RunRecord {
    private Long runId;
    private String projectCode;
    private String branch;
    private String vcsType;
    private String repoUrl;
    private String sourcePath;
    private String requestedRevision;
    private String commitId;
    private Long baseRunId;
    private String sourceKind = "BACKEND"; // BACKEND / FRONTEND / FULL
    private Long linkedRunId;
    private Long sourceId; // TB_SYS_SOURCE the RUN was started from (null = path typed directly)
    private String triggerType;
    private String status;
    private String currentStage;
    private String failedStage;
    private String errorCode;
    private String errorMessage;
    private String optionsJson;
    private String settingsJson; // effective settings snapshot (system_info_manager 5.5), null for older RUNs
    private String settingsHash;
    private String statsJson;
    private String toolVersion;
    private String requestedBy;
    private LocalDateTime createdAt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
