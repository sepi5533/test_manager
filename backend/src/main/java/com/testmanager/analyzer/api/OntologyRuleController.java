package com.testmanager.analyzer.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.ontology.OntologyRuleService;

/** Rule and policy versions, the same for every system (docs/ontology 07, ACT-10). */
@RestController
@RequestMapping("/api/v1/ontology-rules")
public class OntologyRuleController {

    public record Proposal(BigDecimal value, String reason, String requestId) {
    }

    public record Opinion(Boolean approve, String reason, String requestId) {
    }

    private final OntologyRuleService rules;

    public OntologyRuleController(OntologyRuleService rules) {
        this.rules = rules;
    }

    @GetMapping
    public List<Map<String, Object>> current() {
        return rules.rules(null);
    }

    @GetMapping("/actions")
    public List<Map<String, Object>> actions(@RequestParam(defaultValue = "50") int limit) {
        return rules.history(limit);
    }

    @GetMapping("/{ruleId}")
    public List<Map<String, Object>> versions(@PathVariable String ruleId) {
        return rules.rules(ruleId);
    }

    @PostMapping("/{ruleId}/versions")
    public Map<String, Object> propose(@PathVariable String ruleId, @RequestBody Proposal b, @RequestHeader(value = "X-User", required = false) String user) {
        return rules.propose(ruleId, b.value(), b.reason(), b.requestId(), user);
    }

    @PostMapping("/{ruleId}/versions/{version}/preview")
    public Map<String, Object> preview(@PathVariable String ruleId, @PathVariable String version, @RequestParam(required = false) Long runId) {
        return rules.preview(ruleId, version, runId);
    }

    @PostMapping("/{ruleId}/versions/{version}/review")
    public Map<String, Object> review(@PathVariable String ruleId, @PathVariable String version, @RequestBody Opinion b, @RequestHeader(value = "X-User", required = false) String user) {
        return rules.review(ruleId, version, b.reason(), b.requestId(), user);
    }

    @PostMapping("/{ruleId}/versions/{version}/approval")
    public Map<String, Object> approve(@PathVariable String ruleId, @PathVariable String version, @RequestBody Opinion b, @RequestHeader(value = "X-User", required = false) String user) {
        return rules.approve(ruleId, version, Boolean.TRUE.equals(b.approve()), b.reason(), b.requestId(), user);
    }

    @PostMapping("/{ruleId}/revert")
    public Map<String, Object> revert(@PathVariable String ruleId, @RequestBody Opinion b, @RequestHeader(value = "X-User", required = false) String user) {
        return rules.revert(ruleId, b.reason(), b.requestId(), user);
    }
}
