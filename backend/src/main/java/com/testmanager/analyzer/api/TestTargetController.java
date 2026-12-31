package com.testmanager.analyzer.api;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.target.ApiTestService;
import com.testmanager.analyzer.target.BatchTestService;
import com.testmanager.analyzer.target.TestTargetService;
import com.testmanager.analyzer.target.UnitTestService;

/** Test targets without a screen: batch, external interfaces, APIs no screen calls and common functions. */
@RestController
@RequestMapping("/api/v1/systems/{code}/test-targets")
public class TestTargetController {

    private final TestTargetService targets;
    private final BatchTestService batches;
    private final ApiTestService apis;
    private final UnitTestService units;

    public TestTargetController(TestTargetService targets, BatchTestService batches, ApiTestService apis, UnitTestService units) {
        this.targets = targets;
        this.batches = batches;
        this.apis = apis;
        this.units = units;
    }

    @GetMapping
    public Map<String, Object> list(@PathVariable String code, @RequestParam(required = false) Long runId, @RequestParam(required = false) String type,
                                    @RequestParam(required = false) String state, @RequestParam(required = false) String cause,
                                    @RequestParam(required = false) String module,
                                    @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "50") int size) {
        return targets.list(code, runId, type, state, cause, module, q, page, size);
    }

    @GetMapping("/{targetId}")
    public Map<String, Object> detail(@PathVariable String code, @PathVariable long targetId) {
        return targets.detail(code, targetId);
    }

    @PutMapping("/{targetId}/decision")
    public Map<String, Object> decide(@PathVariable String code, @PathVariable long targetId, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return targets.decide(code, targetId, body, user);
    }

    /** Draft scenario and test cases of a batch: body {jobDate?, emptyDate?}. */
    @PostMapping("/{targetId}/batch-cases")
    public Map<String, Object> batchCases(@PathVariable String code, @PathVariable long targetId, @RequestBody(required = false) Map<String, Object> body,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        return batches.create(code, targetId, body, user);
    }

    /** Draft scenarios and test cases of reading APIs: body {targetIds: [..]}. */
    @PostMapping("/api-cases")
    public Map<String, Object> apiCases(@PathVariable String code, @RequestBody Map<String, Object> body,
                                        @RequestHeader(value = "X-User", required = false) String user) {
        return apis.create(code, body, user);
    }

    /** Draft JUnit test cases of common functions: body {targetIds: [..]}. */
    @PostMapping("/unit-cases")
    public Map<String, Object> unitCases(@PathVariable String code, @RequestBody Map<String, Object> body,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        return units.create(code, body, user);
    }

    @GetMapping("/{targetId}/unit-cases")
    public Map<String, Object> unitView(@PathVariable String code, @PathVariable long targetId) {
        return units.view(code, targetId);
    }

    /** Input, expected result and its confirmation of one JUnit test case. */
    @PutMapping("/{targetId}/unit-cases/{tcId}")
    public Map<String, Object> unitUpdate(@PathVariable String code, @PathVariable long targetId, @PathVariable String tcId,
                                          @RequestBody Map<String, Object> body, @RequestHeader(value = "X-User", required = false) String user) {
        return units.update(code, targetId, tcId, body, user);
    }

    /** Builds the list again with the rules as they are now; the analysis itself is not repeated. */
    @PostMapping("/rebuild")
    public Map<String, Object> rebuild(@PathVariable String code, @RequestParam(required = false) Long runId,
                                       @RequestHeader(value = "X-User", required = false) String user) {
        return targets.rebuild(code, runId, user);
    }

    /** What a rule value would match, before it is saved. */
    @PostMapping("/rule-preview")
    public Map<String, Object> preview(@PathVariable String code, @RequestParam(required = false) Long runId, @RequestBody Map<String, Object> body) {
        return targets.previewRule(code, runId, body);
    }
}
