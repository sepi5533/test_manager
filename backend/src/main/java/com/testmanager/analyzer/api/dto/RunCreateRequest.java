package com.testmanager.analyzer.api.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * POST /api/v1/runs body. LOCAL needs sourcePath; GIT/SVN need repoUrl. sourceKind (frontend design
 * 3.2): BACKEND (default) analyzes Java only, FULL adds the frontend stages on the same source, FRONTEND
 * analyzes a separate frontend repository and links to the backend RUN given as linkedRunId. ai (step2 design
 * 12.3): AUTO follows analyzer.ai.enabled, ON forces the AI_DONE stage, OFF runs it in AI-disabled mode.
 * sourceId (system_info_manager 4.4): a registered source unit; the server fills the project, VCS, path, branch,
 * exclude folders, charset and Java level from it. Without it projectCode and vcsType are required as before.
 * settings (system_info_manager 3.2): analysis rule key → value for this RUN only (highest layer of the effective
 * settings, catalog keys only).
 */
public record RunCreateRequest(
        @Pattern(regexp = "[A-Za-z0-9_.-]{1,50}") String projectCode,
        @Pattern(regexp = "LOCAL|GIT|SVN") String vcsType,
        @Size(max = 1000) String repoUrl,
        @Size(max = 1000) String sourcePath,
        @Size(max = 200) String branch,
        @Size(max = 100) String revision,
        Long baseRunId,
        @Pattern(regexp = "MANUAL|API|WEBHOOK|SCHEDULE") String triggerType,
        @Pattern(regexp = "BACKEND|FRONTEND|FULL") String sourceKind,
        Long linkedRunId,
        @Pattern(regexp = "AUTO|ON|OFF") String ai,
        Long sourceId,
        java.util.Map<String, Object> settings) {

    public RunCreateRequest(String projectCode, String vcsType, String repoUrl, String sourcePath, String branch,
                            String revision, Long baseRunId, String triggerType, String sourceKind, Long linkedRunId, String ai,
                            Long sourceId) {
        this(projectCode, vcsType, repoUrl, sourcePath, branch, revision, baseRunId, triggerType, sourceKind, linkedRunId, ai, sourceId, null);
    }

    public RunCreateRequest(String projectCode, String vcsType, String repoUrl, String sourcePath, String branch,
                            String revision, Long baseRunId, String triggerType) {
        this(projectCode, vcsType, repoUrl, sourcePath, branch, revision, baseRunId, triggerType, null, null, null, null, null);
    }

    public RunCreateRequest(String projectCode, String vcsType, String repoUrl, String sourcePath, String branch,
                            String revision, Long baseRunId, String triggerType, String sourceKind, Long linkedRunId) {
        this(projectCode, vcsType, repoUrl, sourcePath, branch, revision, baseRunId, triggerType, sourceKind, linkedRunId, null, null, null);
    }

    public RunCreateRequest(String projectCode, String vcsType, String repoUrl, String sourcePath, String branch,
                            String revision, Long baseRunId, String triggerType, String sourceKind, Long linkedRunId, String ai) {
        this(projectCode, vcsType, repoUrl, sourcePath, branch, revision, baseRunId, triggerType, sourceKind, linkedRunId, ai, null, null);
    }

    /** Copy with the target filled from a source unit (values the request already has are kept). */
    public RunCreateRequest withSource(String projectCode, String vcsType, String repoUrl, String sourcePath,
                                       String branch, String sourceKind) {
        return new RunCreateRequest(projectCode, vcsType, repoUrl, sourcePath, branch, revision, baseRunId, triggerType,
                sourceKind, linkedRunId, ai, sourceId, settings);
    }
}
