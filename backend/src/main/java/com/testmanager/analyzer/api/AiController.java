package com.testmanager.analyzer.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.ai.AiRunService;

import jakarta.servlet.http.HttpServletRequest;

/** Code analysis agent API (step2_code_analysis_agent_design_plan 14장). */
@RestController
public class AiController {

    private final AiRunService service;

    public AiController(AiRunService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/flows/{flowId}/grounding")
    public Map<String, Object> grounding(@PathVariable long flowId, @RequestParam(defaultValue = "1") int pass,
                                         @RequestParam(required = false) Long methodId) {
        return service.grounding(flowId, pass, methodId);
    }

    @PostMapping("/api/v1/runs/{runId}/ai/annotate")
    public ResponseEntity<Map<String, Object>> annotateRun(@PathVariable long runId,
                                                           @RequestBody(required = false) AiRunService.AnnotateRequest req,
                                                           HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(service.annotateRun(runId, req, requester(http)));
    }

    @PostMapping("/api/v1/flows/{flowId}/ai/annotate")
    public ResponseEntity<Map<String, Object>> annotateFlow(@PathVariable long flowId,
                                                            @RequestBody(required = false) AiRunService.AnnotateRequest req,
                                                            HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(service.annotateFlow(flowId, req, requester(http)));
    }

    @GetMapping("/api/v1/runs/{runId}/ai/status")
    public Map<String, Object> status(@PathVariable long runId) {
        return service.status(runId);
    }

    @GetMapping("/api/v1/flows/{flowId}/ai-summary")
    public Map<String, Object> summary(@PathVariable long flowId) {
        return service.summary(flowId);
    }

    @GetMapping("/api/v1/flows/{flowId}/steps")
    public List<Map<String, Object>> steps(@PathVariable long flowId) {
        return service.steps(flowId);
    }

    @GetMapping(value = "/api/v1/flows/{flowId}/mermaid", produces = "text/plain;charset=UTF-8")
    public String mermaid(@PathVariable long flowId, @RequestParam(required = false) Integer maxDepth,
                          @RequestParam(required = false) Integer phase) {
        return service.mermaid(flowId, maxDepth, phase);
    }

    @GetMapping(value = "/api/v1/ai/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> health() {
        return service.health();
    }

    @GetMapping("/api/v1/ai/calls")
    public Map<String, Object> calls(@RequestParam(required = false) Long runId, @RequestParam(required = false) String result,
                                     @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return service.calls(runId, result, page, size);
    }

    private static String requester(HttpServletRequest http) {
        String user = http.getHeader("X-User");
        return user == null || user.isBlank() ? "api" : user;
    }
}
