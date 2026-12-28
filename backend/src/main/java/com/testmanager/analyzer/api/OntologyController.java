package com.testmanager.analyzer.api;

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

import com.testmanager.analyzer.ontology.OntologyDecisionService;
import com.testmanager.analyzer.ontology.OntologyLoadService;
import com.testmanager.analyzer.ontology.OntologyQueryService;

/** Ontology (docs/ontology): loading a RUN pair, the first competency questions and the decisions of people. snapshotId omitted: the latest one. */
@RestController
@RequestMapping("/api/v1/ontology/{systemCode}")
public class OntologyController {

    /** version: as given by the review list. requestId: optional, the same one is done only once. */
    public record Decision(String action, String reason, String version, String requestId) {
    }

    public record Approval(Boolean approve, String reason, String requestId) {
    }

    /** source and target are entity keys, e.g. method:{system}:{class#signature}, sql:{system}:{SQL key}. */
    public record Candidate(String relation, String source, String target, String reason, String requestId) {
    }

    private final OntologyLoadService loader;
    private final OntologyDecisionService decisions;
    private final OntologyQueryService queries;

    public OntologyController(OntologyLoadService loader, OntologyQueryService queries, OntologyDecisionService decisions) {
        this.decisions = decisions;
        this.loader = loader;
        this.queries = queries;
    }

    @GetMapping("/snapshots")
    public List<Map<String, Object>> snapshots(@PathVariable String systemCode) {
        return loader.snapshots(systemCode);
    }

    @PostMapping("/snapshots")
    public Map<String, Object> load(@PathVariable String systemCode, @RequestParam long beRunId, @RequestParam(required = false) Long feRunId,
                                    @RequestHeader(value = "X-User", required = false) String user) {
        return loader.load(systemCode, beRunId, feRunId, user);
    }

    @GetMapping("/impact")
    public Map<String, Object> impact(@PathVariable String systemCode, @RequestParam String type, @RequestParam String key, @RequestParam(required = false) Long snapshotId) {
        return queries.impactOf(systemCode, snapshotId, type, key);
    }

    @GetMapping("/column-impact")
    public Map<String, Object> columnImpact(@PathVariable String systemCode, @RequestParam String table, @RequestParam String column,
                                            @RequestParam(required = false) Long snapshotId) {
        return queries.impactOfColumn(systemCode, snapshotId, table, column);
    }

    @GetMapping("/why")
    public Map<String, Object> why(@PathVariable String systemCode, @RequestParam String type, @RequestParam String key, @RequestParam(required = false) Long snapshotId) {
        return queries.why(systemCode, snapshotId, type, key);
    }

    @GetMapping("/gaps")
    public Map<String, Object> gaps(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.gaps(systemCode, snapshotId);
    }

    @GetMapping("/retest")
    public Map<String, Object> retest(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.retest(systemCode, snapshotId);
    }

    @GetMapping("/untested-flows")
    public Map<String, Object> untested(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.untested(systemCode, snapshotId);
    }

    @GetMapping("/equivalence")
    public Map<String, Object> equivalence(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.equivalence(systemCode, snapshotId);
    }

    /** type: a class of the ontology (Method, SqlStatement, DbTable, Screen, …); q: part of the name or the key. */
    @GetMapping("/entities")
    public Map<String, Object> entities(@PathVariable String systemCode, @RequestParam String type, @RequestParam String q, @RequestParam(defaultValue = "30") int limit) {
        return queries.search(systemCode, type, q, limit);
    }

    @GetMapping("/entities/{entityId}")
    public Map<String, Object> entity(@PathVariable String systemCode, @PathVariable long entityId) {
        return queries.entity(systemCode, entityId);
    }

    // ------------------------------------------------------------------ ACT-04

    @GetMapping("/relations/review")
    public Map<String, Object> review(@PathVariable String systemCode, @RequestParam(required = false) String relation, @RequestParam(defaultValue = "50") int limit) {
        return decisions.review(systemCode, relation, limit);
    }

    @GetMapping("/relations/{relationId}/evidence")
    public Map<String, Object> evidence(@PathVariable String systemCode, @PathVariable long relationId) {
        Map<String, Object> m = queries.evidence(systemCode, relationId);
        m.put("options", decisions.options(systemCode, relationId));
        return m;
    }

    @PostMapping("/relations")
    public Map<String, Object> propose(@PathVariable String systemCode, @RequestBody Candidate b, @RequestHeader(value = "X-User", required = false) String user) {
        return decisions.propose(systemCode, b.relation(), b.source(), b.target(), b.reason(), b.requestId(), user);
    }

    @PostMapping("/relations/{relationId}/decision")
    public Map<String, Object> decide(@PathVariable String systemCode, @PathVariable long relationId, @RequestBody Decision b,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return decisions.decide(systemCode, relationId, b.action(), b.reason(), b.version(), b.requestId(), user);
    }

    @GetMapping("/decisions")
    public List<Map<String, Object>> decisions(@PathVariable String systemCode, @RequestParam(required = false) String status, @RequestParam(defaultValue = "50") int limit) {
        return decisions.decisions(systemCode, status, limit);
    }

    @PostMapping("/decisions/{decisionId}/approval")
    public Map<String, Object> approve(@PathVariable String systemCode, @PathVariable long decisionId, @RequestBody Approval b,
                                       @RequestHeader(value = "X-User", required = false) String user) {
        return decisions.approve(systemCode, decisionId, Boolean.TRUE.equals(b.approve()), b.reason(), b.requestId(), user);
    }

    @GetMapping("/actions")
    public List<Map<String, Object>> actions(@PathVariable String systemCode, @RequestParam(defaultValue = "50") int limit) {
        return decisions.history(systemCode, limit);
    }
}
