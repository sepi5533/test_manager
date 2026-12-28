package com.testmanager.analyzer.impact;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.testmanager.analyzer.ontology.ImpactReviewService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Impact analysis of a RUN (phases 1-4). The change list and the verification list are read through the result tables
 * API (TB_CHG_ITEM, TB_IMPACT_ITEM).
 */
@RestController
@RequestMapping("/api/v1/runs/{runId}/impact")
public class ImpactController {

    private final ImpactService impact;

    private final ImpactReviewService reviews;

    public ImpactController(ImpactService impact, ImpactReviewService reviews) {
        this.impact = impact;
        this.reviews = reviews;
    }

    /** Base RUN, status and counts of the last change detection and propagation (empty when it never ran). */
    @GetMapping("/summary")
    public Map<String, Object> summary(@PathVariable long runId) {
        return impact.summary(runId);
    }

    /**
     * Compares again from the stored results, against baseRunId or the automatically chosen base RUN, and propagates.
     * File level changes need file hashes in both RUNs (RUNs analyzed after this feature).
     */
    @PostMapping("/changes")
    public Map<String, Object> analyze(@PathVariable long runId, @RequestParam(required = false) Long baseRunId) {
        return impact.analyze(runId, baseRunId);
    }

    /** Propagates the detected changes again (keeps the change list and the reviews of the objects found again). */
    @PostMapping("/propagate")
    public Map<String, Object> propagate(@PathVariable long runId) {
        return impact.propagate(runId);
    }

    /** One change (the cause of a verification item). */
    @GetMapping("/changes/{chgId}")
    public Map<String, Object> change(@PathVariable long runId, @PathVariable long chgId) {
        return impact.change(runId, chgId);
    }

    /**
     * Review of verification items or link risks: body {kind: ITEM | RISK, ids: [...], status: CHECKED | NA | null, note}.
     * A note left out keeps the one there.
     */
    @PutMapping("/review")
    public Map<String, Object> review(@PathVariable long runId, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        Object status = body.get("status");
        return reviewed(runId, reviews.review(runId, String.valueOf(body.get("kind")), ids(body), status == null || String.valueOf(status).isBlank() ? null
                : String.valueOf(status), body.containsKey("note") ? (body.get("note") == null ? "" : String.valueOf(body.get("note"))) : null,
                text(body, "requestId"), user));
    }

    /** Approves or denies "해당 없음" of other people (docs/ontology 01 ACT-05). */
    @PutMapping("/review/approval")
    public Map<String, Object> approveReview(@PathVariable long runId, @RequestBody Map<String, Object> body,
                                             @RequestHeader(value = "X-User", required = false) String user) {
        return reviewed(runId, reviews.approve(runId, String.valueOf(body.get("kind")), ids(body), Boolean.TRUE.equals(body.get("approve")),
                text(body, "reason"), text(body, "requestId"), user));
    }

    private Map<String, Object> reviewed(long runId, Map<String, Object> result) {
        result.put("review", impact.summary(runId).get("review"));
        return result;
    }

    private static List<Long> ids(Map<String, Object> body) {
        return body.get("ids") instanceof List<?> l ? l.stream().map(x -> Long.valueOf(String.valueOf(x))).toList() : List.of();
    }

    private static String text(Map<String, Object> body, String key) {
        return body.get(key) == null ? null : String.valueOf(body.get(key));
    }

    /** Printable report (HTML; the browser prints it to PDF). */
    @GetMapping(value = "/report", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String report(@PathVariable long runId) {
        return impact.report(runId);
    }
}
