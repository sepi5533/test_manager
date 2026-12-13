package com.testmanager.analyzer.api.dto;

import java.time.LocalDateTime;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.persist.RunRecord;

public record RunResponse(
        long runId, String projectCode, String branch, String vcsType, String repoUrl, String sourcePath,
        String requestedRevision, String commitId, Long baseRunId, String triggerType, String status,
        String currentStage, String failedStage, String errorCode, String errorMessage, Map<String, Object> stats,
        String toolVersion, LocalDateTime createdAt, LocalDateTime startedAt, LocalDateTime finishedAt,
        String sourceKind, Long linkedRunId, Long sourceId, String settingsHash) {

    public static RunResponse of(RunRecord r) {
        return new RunResponse(r.getRunId(), r.getProjectCode(), r.getBranch(), r.getVcsType(), r.getRepoUrl(),
                r.getSourcePath(), r.getRequestedRevision(), r.getCommitId(), r.getBaseRunId(), r.getTriggerType(),
                r.getStatus(), r.getCurrentStage(), r.getFailedStage(), r.getErrorCode(), r.getErrorMessage(),
                JsonUtil.toMap(r.getStatsJson()), r.getToolVersion(), r.getCreatedAt(), r.getStartedAt(),
                r.getFinishedAt(), r.getSourceKind(), r.getLinkedRunId(), r.getSourceId(), r.getSettingsHash());
    }
}
