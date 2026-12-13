package com.testmanager.analyzer.run;

import java.util.List;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.system.SystemSourceService;
import com.testmanager.analyzer.system.SystemSourceService.SourceUnit;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class AnalysisRunService {

    private final AnalysisRunMapper runs;
    private final RunPipeline pipeline;
    private final JobQueue queue;
    private final String toolVersion;

    private final SystemSourceService sources;
    private final EffectiveSettingsResolver settings;

    public AnalysisRunService(AnalysisRunMapper runs, RunPipeline pipeline, JobQueue queue, AnalyzerProperties props,
                              SystemSourceService sources, EffectiveSettingsResolver settings) {
        this.settings = settings;
        this.runs = runs;
        this.pipeline = pipeline;
        this.queue = queue;
        this.toolVersion = com.testmanager.analyzer.common.Texts.cut(props.getToolVersion(), 200);
        this.sources = sources;
    }

    /** Registers the RUN (ACCEPTED) and queues it; the caller gets 202 + RUN_ID (design 6.2). */
    public RunRecord create(RunCreateRequest req, String requestedBy) {
        SourceUnit unit = null;
        if (req.sourceId() != null) {
            unit = sources.resolve(req.sourceId());
            req = fromSource(req, unit);
        }
        validate(req);
        requireRegisteredSystem(req.projectCode().strip());
        RunRecord r = new RunRecord();
        r.setProjectCode(req.projectCode());
        r.setVcsType(req.vcsType());
        r.setRepoUrl(blankToNull(req.repoUrl()));
        r.setSourcePath(blankToNull(req.sourcePath()));
        r.setBranch(blankToNull(req.branch()));
        r.setRequestedRevision(blankToNull(req.revision()));
        r.setBaseRunId(req.baseRunId());
        r.setTriggerType(req.triggerType() == null ? "MANUAL" : req.triggerType());
        r.setSourceKind(req.sourceKind() == null ? "BACKEND" : req.sourceKind());
        r.setLinkedRunId(req.linkedRunId());
        r.setRequestedBy(requestedBy);
        r.setStatus("ACCEPTED");
        r.setToolVersion(toolVersion);
        java.util.Map<String, Object> options = new java.util.LinkedHashMap<>();
        options.put("phase", 2);
        options.put("ai", req.ai() == null ? "AUTO" : req.ai());
        if (unit != null) {
            r.setSourceId(unit.sourceId());
            putSourceOptions(options, unit);
        }
        r.setOptionsJson(JsonUtil.toJson(options));
        // effective settings snapshot (system_info_manager 5.4, 5.5): the pipeline runs with these, also on a re-run
        EffectiveSettingsResolver.Effective eff = settings.resolve(req.projectCode().strip(), r.getSourceId(), req.settings());
        r.setSettingsJson(eff.snapshotJson());
        r.setSettingsHash(eff.hash());

        Long dup = runs.findActiveDuplicate(r);
        if (dup != null) {
            throw new AnalyzerException(ErrorCode.API_002, "RUN " + dup + " for the same target is already "
                    + "queued or running");
        }
        r.setRunId(runs.nextRunId());
        runs.insertRun(r);
        long runId = r.getRunId();
        try {
            queue.submit(() -> pipeline.execute(runId));
        } catch (AnalyzerException e) {
            runs.markFailed(runId, "ACCEPTED", e.getErrorCode().code(), e.getMessage(), null);
            throw e;
        }
        return runs.findRun(runId);
    }

    public RunRecord get(long runId) {
        RunRecord r = runs.findRun(runId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.API_004, "run " + runId + " not found");
        }
        return r;
    }

    public List<RunRecord> list(String projectCode, String status, int page, int size) {
        return runs.listRuns(projectCode, status, page * size, size);
    }

    public long count(String projectCode, String status) {
        return runs.countRuns(projectCode, status);
    }

    /** RUNs left ACCEPTED/RUNNING by a previous process cannot continue: mark them FAILED (RUN-001). */
    @EventListener(ApplicationReadyEvent.class)
    public void failInterruptedRuns() {
        int n = runs.failInterrupted(ErrorCode.RUN_001.code(), "서버 재시작으로 중단됨");
        if (n > 0) {
            log.warn("{} interrupted run(s) marked FAILED", n);
        }
    }

    /**
     * The request with the target taken from a source unit (system_info_manager 4.6): system code, VCS, path or
     * repository, branch (a branch in the request wins) and RUN kind from the role (a kind in the request wins).
     * A FRONTEND RUN without linkedRunId links to the system's baseline backend RUN.
     */
    static RunCreateRequest fromSource(RunCreateRequest req, SourceUnit unit) {
        if (!unit.active() || !unit.systemActive()) {
            throw new AnalyzerException(ErrorCode.API_001, "사용 중지된 " + (unit.active() ? "시스템" : "소스 단위") + "입니다: "
                    + unit.sourceName());
        }
        if (unit.runKind() == null) {
            throw new AnalyzerException(ErrorCode.API_001, "역할이 " + unit.role() + "인 소스 단위는 분석 RUN을 실행할 수 없습니다");
        }
        if (req.projectCode() != null && !req.projectCode().isBlank() && !req.projectCode().strip().equals(unit.systemCode())) {
            throw new AnalyzerException(ErrorCode.API_001, "소스 단위 #" + unit.sourceId() + "은(는) 시스템 " + unit.systemCode()
                    + "의 것입니다 (요청 " + req.projectCode() + ")");
        }
        boolean local = "LOCAL".equals(unit.vcsType());
        String branch = blankToNull(req.branch()) != null ? req.branch() : local ? null : unit.branch();
        String kind = req.sourceKind() != null ? req.sourceKind() : unit.runKind();
        RunCreateRequest out = req.withSource(unit.systemCode(), unit.vcsType(), local ? null : unit.repoUrl(),
                local ? unit.localPath() : null, branch, kind);
        if ("FRONTEND".equals(kind) && out.linkedRunId() == null && unit.baseBeRunId() != null) {
            out = new RunCreateRequest(out.projectCode(), out.vcsType(), out.repoUrl(), out.sourcePath(), out.branch(), out.revision(),
                    out.baseRunId(), out.triggerType(), out.sourceKind(), unit.baseBeRunId(), out.ai(), out.sourceId(), out.settings());
        }
        return out;
    }

    /** Source-unit values the pipeline reads from OPTIONS_JSON (RunOptions). Absent values keep the global ones. */
    static void putSourceOptions(java.util.Map<String, Object> options, SourceUnit unit) {
        options.put("sourceId", unit.sourceId());
        if (!unit.excludeDirs().isEmpty()) {
            options.put(RunOptions.EXCLUDE_DIRS, unit.excludeDirs());
        }
        if (!unit.libDirs().isEmpty()) {
            options.put(RunOptions.LIB_DIRS, unit.libDirs());
        }
        if (unit.includeTest()) {
            options.put(RunOptions.INCLUDE_TEST, true);
        }
        if (unit.charset() != null) {
            options.put(RunOptions.CHARSET, unit.charset());
        }
        if (unit.languageLevel() != null) {
            options.put(RunOptions.LANGUAGE_LEVEL, unit.languageLevel());
        }
    }

    private static void validate(RunCreateRequest req) {
        if (blankToNull(req.projectCode()) == null) {
            throw new AnalyzerException(ErrorCode.API_001, "projectCode (or sourceId) is required");
        }
        if (blankToNull(req.vcsType()) == null) {
            throw new AnalyzerException(ErrorCode.API_001, "vcsType (or sourceId) is required");
        }
        if ("LOCAL".equals(req.vcsType()) && blankToNull(req.sourcePath()) == null) {
            throw new AnalyzerException(ErrorCode.API_001, "sourcePath is required for LOCAL");
        }
        if (!"LOCAL".equals(req.vcsType()) && blankToNull(req.repoUrl()) == null) {
            throw new AnalyzerException(ErrorCode.API_001, "repoUrl is required for " + req.vcsType());
        }
        if ("FRONTEND".equals(req.sourceKind()) && req.linkedRunId() == null) {
            throw new AnalyzerException(ErrorCode.API_001, "linkedRunId (backend RUN) is required for sourceKind FRONTEND");
        }
    }

    /**
     * Once systems are registered, a RUN must belong to one of them: a code left in a browser after its system was
     * deleted (or mistyped) would otherwise create RUNs no system settings apply to. Without any system (first use,
     * tests) every code is accepted.
     */
    void requireRegisteredSystem(String code) {
        if (runs.countSystems() > 0 && runs.countSystem(code) == 0) {
            throw new AnalyzerException(ErrorCode.API_001, "시스템 관리에 등록되지 않은 시스템 코드입니다: " + code
                    + " — 시스템 관리에서 등록하거나 등록된 시스템을 고르세요");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
