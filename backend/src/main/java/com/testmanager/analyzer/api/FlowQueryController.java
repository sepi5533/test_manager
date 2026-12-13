package com.testmanager.analyzer.api;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.frontend.service.ScreenLinkService;
import com.testmanager.analyzer.userflow.UserFlowService;

/**
 * Flow list of a RUN, step-4 input list, few-shot candidates and method source
 * (step3_human_loop_design_plan 11장 1, 16, 17, 18).
 */
@RestController
public class FlowQueryController {

    private final UserFlowService service;
    private final ScreenLinkService screenLinks;

    public FlowQueryController(UserFlowService service, ScreenLinkService screenLinks) {
        this.service = service;
        this.screenLinks = screenLinks;
    }

    // 1
    @GetMapping("/api/v1/runs/{runId}/flows")
    public Map<String, Object> flows(@PathVariable long runId, @RequestParam(required = false) String q,
                                     @RequestParam(required = false) String entryType,
                                     @RequestParam(required = false) String aiStatus,
                                     @RequestParam(required = false) String confirm,
                                     @RequestParam(defaultValue = "false") boolean menuOnly,
                                     @RequestParam(defaultValue = "false") boolean verifyOnly,
                                     @RequestParam(required = false) List<String> module,
                                     @RequestParam(required = false) String view,
                                     @RequestParam(required = false) String screenUse,
                                     @RequestParam(required = false) String sort,
                                     @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return service.listFlows(runId, q, entryType, aiStatus, confirm, menuOnly, verifyOnly, module, view != null ? view : screenUse,
                sort, page, size);
    }

    /** Screen link counts of the endpoints of a backend RUN (latest judging frontend RUN). */
    @GetMapping("/api/v1/runs/{runId}/screen-links")
    public Map<String, Object> screenLinks(@PathVariable long runId) {
        return screenLinks.summary(runId);
    }

    /** Screen link of one entry method: status, trigger and evidence. */
    @GetMapping("/api/v1/runs/{runId}/screen-links/methods/{methodId}")
    public Map<String, Object> screenLink(@PathVariable long runId, @PathVariable long methodId) {
        Map<String, Object> m = screenLinks.linkOf(runId, methodId);
        return m == null ? Map.of("status", "UNKNOWN") : m;
    }

    /** Judges the screen link again from the sources of a finished FRONTEND / FULL RUN. */
    @PostMapping("/api/v1/runs/{feRunId}/screen-links/rebuild")
    public Map<String, Object> rebuildScreenLinks(@PathVariable long feRunId) {
        return screenLinks.rebuild(feRunId);
    }

    // 16
    @GetMapping("/api/v1/projects/{code}/user-flows")
    public Map<String, Object> confirmedFlows(@PathVariable String code, @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String updatedSince,
                                              @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return service.confirmedForProject(code, status, updatedSince, page, size);
    }

    // 17
    @GetMapping("/api/v1/projects/{code}/hitl/feedback")
    public List<Map<String, Object>> feedback(@PathVariable String code, @RequestParam(required = false) String field,
                                              @RequestParam(required = false) String since,
                                              @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return service.feedback(code, field, since, page, size);
    }

    // 18
    @GetMapping("/api/v1/methods/{methodId}/source")
    public Map<String, Object> source(@PathVariable long methodId) {
        return service.methodSource(methodId);
    }
}
