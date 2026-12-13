package com.testmanager.analyzer.api;

import java.net.URI;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.api.dto.PageResponse;
import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.api.dto.RunResponse;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.report.RunReportService;
import com.testmanager.analyzer.run.AnalysisRunService;
import com.testmanager.analyzer.run.RunDeleteService;
import com.testmanager.analyzer.run.RunSettingsView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Phase-1 RUN API (design 9): request, status, list and the parsing/resolution report. */
@Validated
@RestController
@RequestMapping("/api/v1/runs")
public class AnalysisRunController {

    private final AnalysisRunService runs;
    private final RunReportService reports;
    private final RunSettingsView settings;
    private final RunDeleteService deletes;

    public AnalysisRunController(AnalysisRunService runs, RunReportService reports, RunSettingsView settings, RunDeleteService deletes) {
        this.runs = runs;
        this.reports = reports;
        this.settings = settings;
        this.deletes = deletes;
    }

    /** What deleting the RUN removes, keeps and what blocks it (shown before the person confirms). */
    @GetMapping("/{runId}/delete-check")
    public Map<String, Object> deleteCheck(@PathVariable long runId) {
        return deletes.check(runId);
    }

    /** Deletes the RUN and its results; withLinked=true also deletes the frontend RUNs linked to it. */
    @DeleteMapping("/{runId}")
    public Map<String, Object> delete(@PathVariable long runId, @RequestParam(defaultValue = "false") boolean withLinked,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return deletes.delete(runId, withLinked, user);
    }

    /** Settings the RUN ran with (snapshot, system_info_manager 5.5). */
    @GetMapping("/{runId}/settings")
    public Map<String, Object> settings(@PathVariable long runId) {
        return settings.settings(runId);
    }

    /** Key-by-key settings difference of two RUNs (화면 5-3). */
    @GetMapping("/settings-diff")
    public Map<String, Object> settingsDiff(@RequestParam long a, @RequestParam long b) {
        return settings.diff(a, b);
    }

    @PostMapping
    public ResponseEntity<RunResponse> create(@Valid @RequestBody RunCreateRequest req, HttpServletRequest http) {
        RunRecord r = runs.create(req, http.getRemoteUser());
        return ResponseEntity.accepted().location(URI.create("/api/v1/runs/" + r.getRunId())).body(RunResponse.of(r));
    }

    @GetMapping
    public PageResponse<RunResponse> list(@RequestParam(required = false) String projectCode,
                                          @RequestParam(required = false) String status,
                                          @RequestParam(defaultValue = "0") @Min(0) int page,
                                          @RequestParam(defaultValue = "50") @Min(1) @Max(500) int size) {
        return new PageResponse<>(runs.list(projectCode, status, page, size).stream().map(RunResponse::of).toList(),
                page, size, runs.count(projectCode, status));
    }

    @GetMapping("/{runId}")
    public RunResponse get(@PathVariable long runId) {
        return RunResponse.of(runs.get(runId));
    }

    @GetMapping(value = "/{runId}/report", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> report(@PathVariable long runId) {
        return reports.report(runId);
    }

    @GetMapping(value = "/{runId}/report.md", produces = "text/markdown;charset=UTF-8")
    public String reportMarkdown(@PathVariable long runId) {
        return reports.markdown(runId);
    }
}
