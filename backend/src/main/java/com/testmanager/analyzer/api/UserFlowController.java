package com.testmanager.analyzer.api;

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

import com.testmanager.analyzer.userflow.UserFlowService;
import com.testmanager.analyzer.userflow.model.ConfirmRequest;
import com.testmanager.analyzer.userflow.model.DraftPayload;
import com.testmanager.analyzer.userflow.model.ValidationResult;

/**
 * Step-3 editor API (step3_human_loop_design_plan 11장 2~15). Write calls need the X-User header
 * (API-001 without it); errors are ProblemDetail with code HITL-xxx and errors[] / warnings[].
 */
@RestController
public class UserFlowController {

    private final UserFlowService service;

    public UserFlowController(UserFlowService service) {
        this.service = service;
    }

    public record LockRequest(String clientId) {
    }

    // 2
    @GetMapping("/api/v1/flows/{flowId}/user-flow")
    public Map<String, Object> editorModel(@PathVariable long flowId, @RequestHeader(value = "X-User", required = false) String user) {
        return service.editorModel(flowId, user);
    }

    // 3
    @PutMapping("/api/v1/flows/{flowId}/user-flow/draft")
    public Map<String, Object> saveDraft(@PathVariable long flowId, @RequestBody DraftPayload body,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        return service.saveDraft(flowId, user, body);
    }

    // 4
    @DeleteMapping("/api/v1/flows/{flowId}/user-flow/draft")
    public ResponseEntity<Void> discardDraft(@PathVariable long flowId,
                                             @RequestHeader(value = "X-User", required = false) String user) {
        service.discardDraft(flowId, user);
        return ResponseEntity.noContent().build();
    }

    // 5
    @PostMapping("/api/v1/flows/{flowId}/user-flow/validate")
    public ValidationResult validate(@PathVariable long flowId, @RequestBody(required = false) DraftPayload body,
                                     @RequestHeader(value = "X-User", required = false) String user) {
        return service.validate(flowId, user, body);
    }

    // 6
    @PostMapping("/api/v1/flows/{flowId}/user-flow/confirm")
    public ResponseEntity<Map<String, Object>> confirm(@PathVariable long flowId, @RequestBody(required = false) ConfirmRequest body,
                                                       @RequestHeader(value = "X-User", required = false) String user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.confirm(flowId, user, body));
    }

    // 7
    @PutMapping("/api/v1/flows/{flowId}/user-flow")
    public ResponseEntity<Map<String, Object>> saveAndConfirm(@PathVariable long flowId, @RequestBody DraftPayload body,
                                                              @RequestHeader(value = "X-User", required = false) String user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.saveAndConfirm(flowId, user, body));
    }

    // 8
    @PostMapping("/api/v1/flows/{flowId}/user-flow/edit")
    public ResponseEntity<Map<String, Object>> edit(@PathVariable long flowId, @RequestBody(required = false) LockRequest body,
                                                    @RequestHeader(value = "X-User", required = false) String user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.edit(flowId, user, body == null ? null : body.clientId()));
    }

    // 9
    @PostMapping("/api/v1/flows/{flowId}/user-flow/rebase")
    public ResponseEntity<Map<String, Object>> rebase(@PathVariable long flowId, @RequestParam(defaultValue = "false") boolean replaceDraft,
                                                      @RequestBody(required = false) LockRequest body,
                                                      @RequestHeader(value = "X-User", required = false) String user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.rebase(flowId, user, body == null ? null : body.clientId(), replaceDraft));
    }

    // 10
    @GetMapping("/api/v1/flows/{flowId}/user-flow/raw-diff")
    public Map<String, Object> rawDiff(@PathVariable long flowId) {
        return service.rawDiff(flowId);
    }

    // 11
    @GetMapping("/api/v1/flows/{flowId}/user-flow/versions")
    public List<Map<String, Object>> versions(@PathVariable long flowId) {
        return service.versions(flowId);
    }

    // 12
    @GetMapping("/api/v1/user-flows/{uflowId}")
    public Map<String, Object> snapshot(@PathVariable long uflowId) {
        return service.snapshot(uflowId);
    }

    // 13
    @GetMapping(value = "/api/v1/user-flows/{uflowId}/mermaid", produces = "text/plain;charset=UTF-8")
    public String mermaid(@PathVariable long uflowId) {
        return service.snapshotMermaid(uflowId);
    }

    // 14
    @GetMapping("/api/v1/user-flows/{uflowId}/diff")
    public Map<String, Object> diff(@PathVariable long uflowId, @RequestParam long against) {
        return service.versionDiff(uflowId, against);
    }

    // 15
    @PostMapping("/api/v1/flows/{flowId}/user-flow/lock")
    public Map<String, Object> acquireLock(@PathVariable long flowId, @RequestBody(required = false) LockRequest body,
                                           @RequestHeader(value = "X-User", required = false) String user) {
        return service.acquireLock(flowId, user, body == null ? null : body.clientId());
    }

    @PutMapping("/api/v1/flows/{flowId}/user-flow/lock")
    public Map<String, Object> refreshLock(@PathVariable long flowId, @RequestBody(required = false) LockRequest body,
                                           @RequestHeader(value = "X-User", required = false) String user) {
        return service.refreshLock(flowId, user, body == null ? null : body.clientId());
    }

    @DeleteMapping("/api/v1/flows/{flowId}/user-flow/lock")
    public ResponseEntity<Void> releaseLock(@PathVariable long flowId, @RequestHeader(value = "X-User", required = false) String user) {
        service.releaseLock(flowId, user);
        return ResponseEntity.noContent().build();
    }
}
