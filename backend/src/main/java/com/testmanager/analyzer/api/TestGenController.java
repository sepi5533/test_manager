package com.testmanager.analyzer.api;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.testmanager.analyzer.testgen.service.RequirementService;
import com.testmanager.analyzer.testgen.service.ScenarioBulkService;
import com.testmanager.analyzer.testgen.service.SpecExportService;
import com.testmanager.analyzer.testgen.service.TestGenRunService;
import com.testmanager.analyzer.testgen.service.TestSpecService;

/**
 * Step-4 API (step4_gen_agent_design_plan 14장 1~24). Write calls need X-User; errors are
 * ProblemDetail with code TGEN-xxx (errors[] / warnings[] where relevant).
 */
@RestController
public class TestGenController {

    private static final String U = "X-User";
    private final TestGenRunService runs;
    private final TestSpecService specs;
    private ScenarioBulkService bulk;

    @org.springframework.beans.factory.annotation.Autowired
    void setBulk(ScenarioBulkService bulk) {
        this.bulk = bulk;
    }
    private final RequirementService requirements;
    private final SpecExportService exports;

    public TestGenController(TestGenRunService runs, TestSpecService specs, RequirementService requirements, SpecExportService exports) {
        this.runs = runs;
        this.specs = specs;
        this.requirements = requirements;
        this.exports = exports;
    }

    // review: 작성 → 검토 요청 → 승인·반려
    @PostMapping("/api/v1/scenarios/{scenarioId}/review-request")
    public Map<String, Object> requestReview(@PathVariable String scenarioId, @RequestBody(required = false) Map<String, Object> body,
                                             @RequestHeader(value = U, required = false) String user) {
        return specs.requestReview(scenarioId, body, user);
    }

    @PostMapping("/api/v1/scenarios/{scenarioId}/review")
    public Map<String, Object> review(@PathVariable String scenarioId, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = U, required = false) String user) {
        return specs.review(scenarioId, body, user);
    }

    // requirements and traceability (guide 9장)
    @GetMapping("/api/v1/projects/{code}/requirements")
    public List<Map<String, Object>> requirements(@PathVariable String code) {
        return requirements.list(code);
    }

    @PostMapping("/api/v1/projects/{code}/requirements")
    public Map<String, Object> uploadRequirements(@PathVariable String code, @RequestParam("file") MultipartFile file,
                                                  @RequestHeader(value = U, required = false) String user) throws IOException {
        return requirements.replace(code, file.getInputStream(), file.getSize(), user);
    }

    /** Re-links existing scenarios to the requirement list without regeneration (person-set IDs are kept). */
    @PostMapping("/api/v1/projects/{code}/requirements/relink")
    public Map<String, Object> relinkRequirements(@PathVariable String code, @RequestParam(required = false) Long analysisRunId,
                                                  @RequestHeader(value = U, required = false) String user) {
        return requirements.relink(code, analysisRunId, user);
    }

    @GetMapping("/api/v1/projects/{code}/rtm")
    public List<Map<String, Object>> rtm(@PathVariable String code, @RequestParam(required = false) Long analysisRunId) {
        return requirements.matrix(code, analysisRunId);
    }

    @GetMapping("/api/v1/projects/{code}/rtm.xlsx")
    public ResponseEntity<byte[]> rtmXlsx(@PathVariable String code, @RequestParam(required = false) Long analysisRunId) {
        return xlsx(code + "_요구사항추적성.xlsx", exports.rtmWorkbook(code, analysisRunId));
    }

    /** Standard-form workbook: scenario sheet, TC sheet, traceability sheet (one scenario or the project / RUN). */
    @GetMapping("/api/v1/projects/{code}/spec-export.xlsx")
    public ResponseEntity<byte[]> specXlsx(@PathVariable String code, @RequestParam(required = false) Long analysisRunId,
                                           @RequestParam(required = false) String scenarioId) {
        String name = (scenarioId == null || scenarioId.isBlank() ? code : scenarioId) + "_테스트시나리오_케이스.xlsx";
        return xlsx(name, exports.workbook(code, analysisRunId, scenarioId));
    }

    private static ResponseEntity<byte[]> xlsx(String fileName, byte[] body) {
        String enc = java.net.URLEncoder.encode(fileName, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header("Content-Disposition", "attachment; filename=\"export.xlsx\"; filename*=UTF-8''" + enc)
                .body(body);
    }

    // 1
    @PostMapping("/api/v1/projects/{code}/test-gen-runs")
    public ResponseEntity<Map<String, Object>> createRun(@PathVariable String code, @RequestBody TestGenRunService.RunRequest body,
                                                         @RequestHeader(value = U, required = false) String user) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(runs.create(code, body, user));
    }

    // 2
    @GetMapping("/api/v1/test-gen-runs/{genRunId}")
    public Map<String, Object> run(@PathVariable long genRunId) {
        return runs.get(genRunId);
    }

    // 3
    @PostMapping("/api/v1/test-gen-runs/{genRunId}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable long genRunId, @RequestHeader(value = U, required = false) String user) {
        runs.cancel(genRunId, user);
        return ResponseEntity.accepted().build();
    }

    // 4
    @GetMapping("/api/v1/projects/{code}/test-gen-runs")
    public List<Map<String, Object>> runs(@PathVariable String code, @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return runs.list(code, page, clamp(size));
    }

    // 5
    @GetMapping("/api/v1/projects/{code}/scenarios")
    public Map<String, Object> scenarios(@PathVariable String code, @RequestParam(required = false) String q,
                                         @RequestParam(required = false) String bizCode, @RequestParam(required = false) String status,
                                         @RequestParam(required = false) Boolean stale, @RequestParam(required = false) List<String> module,
                                         @RequestParam(required = false) Long analysisRunId,
                                         @RequestParam(defaultValue = "false") boolean otherRuns,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "50") int size) {
        return specs.list(code, q, bizCode, status, stale, module, analysisRunId, otherRuns, page, clamp(size));
    }

    // 6
    @GetMapping("/api/v1/scenarios/{scenarioId}")
    public Map<String, Object> scenario(@PathVariable String scenarioId) {
        return specs.detail(scenarioId);
    }

    // 7
    @PutMapping("/api/v1/scenarios/{scenarioId}")
    public Map<String, Object> updateScenario(@PathVariable String scenarioId, @RequestBody Map<String, Object> body,
                                              @RequestHeader(value = U, required = false) String user) {
        return specs.updateScenario(scenarioId, body, user);
    }

    // 8
    @PostMapping("/api/v1/scenarios/{scenarioId}/edit")
    public Map<String, Object> startEdit(@PathVariable String scenarioId, @RequestBody(required = false) Map<String, Object> body,
                                         @RequestHeader(value = U, required = false) String user) {
        Long lv = body != null && body.get("lockVersion") instanceof Number n ? n.longValue() : null;
        return specs.startEdit(scenarioId, lv, user);
    }

    // 9
    @PostMapping("/api/v1/scenarios/{scenarioId}/validate")
    public Map<String, Object> validate(@PathVariable String scenarioId) {
        return specs.validate(scenarioId);
    }

    @PostMapping("/api/v1/scenarios/bulk-validate")
    public Map<String, Object> bulkValidate(@RequestBody Map<String, Object> body) {
        return bulk.validate(body);
    }

    @PostMapping("/api/v1/scenarios/bulk-confirm")
    public Map<String, Object> bulkConfirm(@RequestBody Map<String, Object> body,
                                           @RequestHeader(value = U, required = false) String user) {
        return bulk.confirm(body, user);
    }

    // 10
    @PostMapping("/api/v1/scenarios/{scenarioId}/confirm")
    public Map<String, Object> confirm(@PathVariable String scenarioId, @RequestBody(required = false) Map<String, Object> body,
                                       @RequestHeader(value = U, required = false) String user) {
        return specs.confirm(scenarioId, body, user);
    }

    // 11
    @PostMapping("/api/v1/scenarios/{scenarioId}/regenerate")
    public ResponseEntity<Map<String, Object>> regenerate(@PathVariable String scenarioId,
                                                          @RequestBody(required = false) Map<String, Object> body,
                                                          @RequestHeader(value = U, required = false) String user) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(specs.regenerate(scenarioId, body, user));
    }

    // 12
    @DeleteMapping("/api/v1/scenarios/{scenarioId}")
    public ResponseEntity<Map<String, Object>> deleteScenario(@PathVariable String scenarioId,
                                                              @RequestHeader(value = U, required = false) String user) {
        return specs.delete(scenarioId, user) ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(Map.of("scenarioId", scenarioId, "status", "RETIRED"));
    }

    // 13
    @GetMapping("/api/v1/scenarios/{scenarioId}/versions")
    public List<Map<String, Object>> versions(@PathVariable String scenarioId) {
        return specs.versions(scenarioId);
    }

    @GetMapping("/api/v1/scenarios/{scenarioId}/versions/{specVersion}")
    public Map<String, Object> version(@PathVariable String scenarioId, @PathVariable int specVersion) {
        return specs.version(scenarioId, specVersion);
    }

    // 14
    @GetMapping("/api/v1/scenarios/{scenarioId}/versions/{v}/diff")
    public Map<String, Object> diff(@PathVariable String scenarioId, @PathVariable int v, @RequestParam int against) {
        return specs.diff(scenarioId, v, against);
    }

    @GetMapping("/api/v1/scenarios/{scenarioId}/edit-log")
    public List<Map<String, Object>> editLog(@PathVariable String scenarioId) {
        return specs.editLog(scenarioId);
    }

    // 15
    @PostMapping("/api/v1/scenarios/{scenarioId}/test-cases")
    public ResponseEntity<Map<String, Object>> addCase(@PathVariable String scenarioId, @RequestBody Map<String, Object> body,
                                                       @RequestHeader(value = U, required = false) String user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(specs.addCase(scenarioId, body, user));
    }

    // 16
    @GetMapping("/api/v1/test-cases/{tcId}")
    public Map<String, Object> testCase(@PathVariable String tcId) {
        return specs.getCase(tcId);
    }

    @PutMapping("/api/v1/test-cases/{tcId}")
    public Map<String, Object> updateCase(@PathVariable String tcId, @RequestBody Map<String, Object> body,
                                          @RequestHeader(value = U, required = false) String user) {
        return specs.updateCase(tcId, body, user);
    }

    @DeleteMapping("/api/v1/test-cases/{tcId}")
    public ResponseEntity<Map<String, Object>> deleteCase(@PathVariable String tcId, @RequestParam(required = false) Long lockVersion,
                                                          @RequestHeader(value = U, required = false) String user) {
        return specs.deleteCase(tcId, lockVersion, user) ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(Map.of("tcId", tcId, "status", "RETIRED"));
    }

    // 17
    @PutMapping("/api/v1/test-cases/{tcId}/steps")
    public Map<String, Object> saveSteps(@PathVariable String tcId, @RequestBody Map<String, Object> body,
                                         @RequestHeader(value = U, required = false) String user) {
        return specs.saveSteps(tcId, body, user);
    }

    // 18
    @PutMapping("/api/v1/test-cases/{tcId}/steps/{stepSeq}/queries")
    public Map<String, Object> saveQueries(@PathVariable String tcId, @PathVariable int stepSeq, @RequestBody Map<String, Object> body,
                                           @RequestHeader(value = U, required = false) String user) {
        return specs.saveQueries(tcId, stepSeq, body, user);
    }

    // 19
    @PostMapping("/api/v1/verify-queries/check")
    public Map<String, Object> checkQuery(@RequestBody Map<String, Object> body) {
        return specs.checkQuery(body);
    }

    // 20
    @GetMapping("/api/v1/test-cases/{tcId}/export")
    public Map<String, Object> export(@PathVariable String tcId, @RequestParam(defaultValue = "json") String format) {
        if (!"json".equalsIgnoreCase(format)) {
            throw new AnalyzerException(ErrorCode.API_001, "format=json만 지원");
        }
        return specs.export(tcId);
    }

    // 21
    @GetMapping("/api/v1/projects/{code}/test-cases")
    public List<Map<String, Object>> readyCases(@PathVariable String code, @RequestParam(defaultValue = "READY") String status,
                                                @RequestParam(required = false) String updatedSince,
                                                @RequestParam(required = false) String channel, @RequestParam(required = false) String menuId,
                                                @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "200") int size) {
        if (!"READY".equals(status)) {
            throw new AnalyzerException(ErrorCode.API_001, "status=READY만 지원 (실행 대상 TC)");
        }
        return specs.readyCases(code, updatedSince, channel, menuId, page, Math.min(Math.max(size, 1), 1000));
    }

    // 22
    @GetMapping("/api/v1/projects/{code}/biz-codes")
    public List<Map<String, Object>> bizCodes(@PathVariable String code) {
        return specs.bizCodes(code);
    }

    @PutMapping("/api/v1/projects/{code}/biz-codes")
    public List<Map<String, Object>> replaceBizCodes(@PathVariable String code, @RequestBody Object body,
                                                     @RequestHeader(value = U, required = false) String user) {
        return specs.replaceBizCodes(code, body, user);
    }

    @GetMapping("/api/v1/projects/{code}/biz-codes/preview")
    public List<Map<String, Object>> previewBizCodes(@PathVariable String code) {
        return specs.previewBizCodes(code);
    }

    // 23
    @PostMapping("/api/v1/projects/{code}/db-column-meta")
    public Map<String, Object> columnMeta(@PathVariable String code, @RequestParam("file") MultipartFile file,
                                          @RequestHeader(value = U, required = false) String user) throws IOException {
        return specs.loadColumnMeta(code, file.getInputStream(), file.getSize(), user);
    }

    // 24
    @GetMapping("/api/v1/projects/{code}/testgen/feedback")
    public List<Map<String, Object>> feedback(@PathVariable String code, @RequestParam(required = false) String field,
                                              @RequestParam(required = false) String since, @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "100") int size) {
        return specs.feedback(code, field, since, page, clamp(size));
    }

    private static int clamp(int size) {
        return Math.min(Math.max(size, 1), 500);
    }
}
