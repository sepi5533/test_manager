package com.testmanager.analyzer.api;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.exec.service.DefectService;
import com.testmanager.analyzer.exec.service.ExecRunService;
import com.testmanager.analyzer.exec.service.ResultService;

/** Test execution (step5 5-A, 5-B, 5-C): runs, results, waiting steps, evidence and defects. */
@RestController
public class ExecController {

    private final ExecRunService runs;
    private final ResultService results;
    private final DefectService defects;

    private final com.testmanager.analyzer.config.AnalyzerProperties props;

    public ExecController(ExecRunService runs, ResultService results, DefectService defects,
                          com.testmanager.analyzer.config.AnalyzerProperties props) {
        this.runs = runs;
        this.results = results;
        this.defects = defects;
        this.props = props;
    }

    // ------------------------------------------------------------ runs

    /** [Playwright 점검] (step5 12.5): runner folder, node, Chromium self test. */
    @GetMapping("/api/v1/exec/playwright-check")
    public Map<String, Object> playwrightCheck() {
        Map<String, Object> m = new java.util.LinkedHashMap<>(com.testmanager.analyzer.exec.engine.PlaywrightBridge.check(props.getExec().getPlaywright()));
        m.put("headless", props.getExec().getPlaywright().isHeadless());
        m.put("uiRuleAutoConfirm", props.getExec().isUiRuleAutoConfirm());
        return m;
    }

    @GetMapping("/api/v1/projects/{projectCode}/exec-targets")
    public Map<String, Object> targets(@PathVariable String projectCode, @RequestParam(required = false) Long analysisRunId) {
        return results.targets(projectCode, analysisRunId);
    }

    @GetMapping("/api/v1/projects/{projectCode}/exec-runs")
    public Map<String, Object> listRuns(@PathVariable String projectCode, @RequestParam(defaultValue = "50") int limit,
                                        @RequestParam(required = false) Long analysisRunId) {
        return runs.list(projectCode, limit, analysisRunId);
    }

    @PostMapping("/api/v1/projects/{projectCode}/exec-runs")
    public Map<String, Object> createRun(@PathVariable String projectCode, @RequestBody Map<String, Object> body,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        return runs.create(projectCode, body == null ? Map.of() : body, requireUser(user));
    }

    @GetMapping("/api/v1/exec-runs/{runId}")
    public Map<String, Object> getRun(@PathVariable long runId) {
        return runs.results(runId);
    }

    @PostMapping("/api/v1/exec-runs/{runId}/cancel")
    public Map<String, Object> cancel(@PathVariable long runId, @RequestHeader(value = "X-User", required = false) String user) {
        return runs.cancel(runId, requireUser(user));
    }

    @PostMapping("/api/v1/exec-runs/{runId}/rerun")
    public Map<String, Object> rerun(@PathVariable long runId, @RequestBody(required = false) Map<String, Object> body,
                                     @RequestHeader(value = "X-User", required = false) String user) {
        return runs.rerun(runId, body, requireUser(user));
    }

    // ------------------------------------------------------------ results

    @GetMapping("/api/v1/projects/{projectCode}/test-results")
    public Map<String, Object> search(@PathVariable String projectCode, @RequestParam Map<String, String> filter) {
        return results.search(projectCode, filter);
    }

    @GetMapping("/api/v1/projects/{projectCode}/test-stats")
    public Map<String, Object> stats(@PathVariable String projectCode, @RequestParam(required = false) String kind,
                                     @RequestParam(required = false) Long analysisRunId) {
        return results.stats(projectCode, kind, analysisRunId);
    }

    @PostMapping("/api/v1/projects/{projectCode}/test-results")
    public Map<String, Object> manual(@PathVariable String projectCode, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return results.manual(projectCode, body == null ? Map.of() : body, requireUser(user));
    }

    @GetMapping("/api/v1/test-results/{resultId}")
    public Map<String, Object> detail(@PathVariable String resultId) {
        return results.detail(resultId);
    }

    @PostMapping("/api/v1/test-results/{resultId}/steps/{seq}/complete")
    public Map<String, Object> completeStep(@PathVariable String resultId, @PathVariable int seq, @RequestBody Map<String, Object> body,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return results.completeStep(resultId, seq, body == null ? Map.of() : body, requireUser(user));
    }

    @PostMapping("/api/v1/test-results/{resultId}/invalidate")
    public Map<String, Object> invalidate(@PathVariable String resultId, @RequestBody Map<String, Object> body,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        return results.invalidate(resultId, body, requireUser(user));
    }

    @PostMapping("/api/v1/test-results/{resultId}/evidence")
    public Map<String, Object> uploadResultEvidence(@PathVariable String resultId, @RequestParam("file") MultipartFile file,
                                                    @RequestParam(required = false) Integer step,
                                                    @RequestHeader(value = "X-User", required = false) String user) {
        results.detail(resultId);
        return results.upload("RESULT", resultId, step, file, requireUser(user));
    }

    @GetMapping("/api/v1/evidence/{evidenceId}")
    public ResponseEntity<Resource> evidence(@PathVariable long evidenceId) {
        Map<String, Object> e = results.evidenceFile(evidenceId);
        String mime = e.get("mimeType") == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : String.valueOf(e.get("mimeType"));
        boolean inline = mime.startsWith("image/") || mime.startsWith("text/");
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime))
                .header(HttpHeaders.CONTENT_DISPOSITION, (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                        .filename(String.valueOf(e.get("fileName")), StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource((Path) e.get("path")));
    }

    // ------------------------------------------------------------ defects

    @GetMapping("/api/v1/projects/{projectCode}/defects")
    public Map<String, Object> defects(@PathVariable String projectCode, @RequestParam Map<String, String> filter) {
        return defects.list(projectCode, filter);
    }

    @GetMapping("/api/v1/test-results/{resultId}/defect-draft")
    public Map<String, Object> defectDraft(@PathVariable String resultId) {
        return defects.draft(resultId);
    }

    @PostMapping("/api/v1/defects")
    public Map<String, Object> createDefect(@RequestBody Map<String, Object> body, @RequestHeader(value = "X-User", required = false) String user) {
        return defects.create(body == null ? Map.of() : body, requireUser(user));
    }

    @GetMapping("/api/v1/defects/{defectId}")
    public Map<String, Object> defect(@PathVariable String defectId) {
        return defects.get(defectId);
    }

    @PutMapping("/api/v1/defects/{defectId}")
    public Map<String, Object> updateDefect(@PathVariable String defectId, @RequestBody Map<String, Object> body,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return defects.update(defectId, body == null ? Map.of() : body, requireUser(user));
    }

    @PostMapping("/api/v1/defects/{defectId}/transition")
    public Map<String, Object> transition(@PathVariable String defectId, @RequestBody Map<String, Object> body,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        return defects.transition(defectId, body == null ? Map.of() : body, requireUser(user));
    }

    @PostMapping("/api/v1/defects/{defectId}/comments")
    public Map<String, Object> comment(@PathVariable String defectId, @RequestBody Map<String, Object> body,
                                       @RequestHeader(value = "X-User", required = false) String user) {
        return defects.comment(defectId, body == null ? Map.of() : body, requireUser(user));
    }

    @PostMapping("/api/v1/defects/{defectId}/results")
    public Map<String, Object> linkResult(@PathVariable String defectId, @RequestBody Map<String, Object> body,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        Object rid = body == null ? null : body.get("resultId");
        if (rid == null) {
            throw new AnalyzerException(ErrorCode.API_001, "resultId 필요");
        }
        return defects.link(defectId, String.valueOf(rid), String.valueOf(body.getOrDefault("relation", "REPEAT")), requireUser(user));
    }

    @PostMapping("/api/v1/defects/{defectId}/retest")
    public Map<String, Object> retest(@PathVariable String defectId, @RequestBody(required = false) Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return defects.retest(defectId, body, requireUser(user));
    }

    @PostMapping("/api/v1/defects/{defectId}/evidence")
    public Map<String, Object> uploadDefectEvidence(@PathVariable String defectId, @RequestParam("file") MultipartFile file,
                                                    @RequestHeader(value = "X-User", required = false) String user) {
        defects.get(defectId);
        return results.upload("DEFECT", defectId, null, file, requireUser(user));
    }

    private static String requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요");
        }
        return user.strip();
    }
}
