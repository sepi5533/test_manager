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

import com.testmanager.analyzer.ontology.ImpactReviewService;
import com.testmanager.analyzer.ontology.OntologyAskService;
import com.testmanager.analyzer.ontology.OntologyDecisionService;
import com.testmanager.analyzer.ontology.OntologyLoadService;
import com.testmanager.analyzer.ontology.OntologyQueryService;
import com.testmanager.analyzer.ontology.OntologyRetestService;
import com.testmanager.analyzer.ontology.OntologyRiskService;
import com.testmanager.analyzer.ontology.RiskSheetService;
import com.testmanager.analyzer.ontology.OntologyTraceService;
import com.testmanager.analyzer.ontology.ScenarioReviewService;

/** Ontology (docs/ontology): loading a RUN pair, the competency questions and the decisions of people. snapshotId omitted: the latest one. */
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

    public record Reason(String reason, String requestId) {
    }

    private final OntologyRetestService retests;
    private final ImpactReviewService reviews;
    private final ScenarioReviewService scenarios;
    private final OntologyTraceService traces;
    private final OntologyRiskService risks;
    private final OntologyAskService asks;
    private final RiskSheetService sheet;

    public OntologyController(OntologyLoadService loader, OntologyQueryService queries, OntologyDecisionService decisions, OntologyRetestService retests, ImpactReviewService reviews,
                              ScenarioReviewService scenarios, OntologyTraceService traces, OntologyRiskService risks, OntologyAskService asks, RiskSheetService sheet) {
        this.sheet = sheet;
        this.asks = asks;
        this.traces = traces;
        this.risks = risks;
        this.retests = retests;
        this.reviews = reviews;
        this.scenarios = scenarios;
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

    /** All gaps of one type (CALL_UNRESOLVED, DB_META_MISSING ...). */
    @GetMapping("/gaps/{type}")
    public Map<String, Object> gapList(@PathVariable String systemCode, @PathVariable String type, @RequestParam(required = false) Long snapshotId) {
        return queries.gapList(systemCode, snapshotId, type);
    }

    @GetMapping("/retest")
    public Map<String, Object> retest(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.retest(systemCode, snapshotId);
    }

    @GetMapping("/untested-flows")
    public Map<String, Object> untested(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return queries.untested(systemCode, snapshotId);
    }

    /** table: OWNER.NAME or NAME; sql: only this writing SQL changes. */
    @GetMapping("/table-readers")
    public Map<String, Object> tableReaders(@PathVariable String systemCode, @RequestParam String table, @RequestParam(required = false) String sql, @RequestParam(required = false) Long snapshotId) {
        return traces.tableReaders(systemCode, snapshotId, table, sql);
    }

    /** entry: the key of an API, e.g. POST /api/v1/approvals/{id}. */
    @GetMapping("/api-callers")
    public Map<String, Object> callers(@PathVariable String systemCode, @RequestParam String entry, @RequestParam(required = false) Long snapshotId) {
        return traces.callers(systemCode, snapshotId, entry);
    }

    @GetMapping("/broken-calls")
    public Map<String, Object> brokenCalls(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return traces.brokenCalls(systemCode, snapshotId);
    }

    /** scope: ALL, TESTED (flows with a test case), AFFECTED; options: with the inputs that only sort or page a list. */
    @GetMapping("/untested-rules")
    public Map<String, Object> untestedRules(@PathVariable String systemCode, @RequestParam(required = false) String scope, @RequestParam(defaultValue = "false") boolean options,
                                             @RequestParam(required = false) Long snapshotId) {
        return traces.untestedRules(systemCode, snapshotId, scope, options);
    }

    @GetMapping("/requirement-coverage")
    public Map<String, Object> requirements(@PathVariable String systemCode, @RequestParam(required = false) String requirement, @RequestParam(required = false) Long snapshotId) {
        return traces.requirements(systemCode, snapshotId, requirement);
    }

    @GetMapping("/test-data")
    public Map<String, Object> testData(@PathVariable String systemCode, @RequestParam String testCase, @RequestParam(required = false) Long snapshotId) {
        return traces.testData(systemCode, snapshotId, testCase);
    }

    /** type: FLOW or TABLE with its key; none: every defect. */
    @GetMapping("/defect-history")
    public Map<String, Object> defects(@PathVariable String systemCode, @RequestParam(required = false) String type, @RequestParam(required = false) String key, @RequestParam(required = false) Long snapshotId) {
        return traces.defects(systemCode, snapshotId, type, key);
    }

    /** scope: AFFECTED (flows the changes reached), ALL; level: only this final risk (H, M, L). */
    @GetMapping("/risk-flows")
    public Map<String, Object> riskFlows(@PathVariable String systemCode, @RequestParam(required = false) String scope, @RequestParam(required = false) String level, @RequestParam(required = false) Long snapshotId) {
        return risks.riskFlows(systemCode, snapshotId, scope, level);
    }

    @GetMapping("/risk-flows/detail")
    public Map<String, Object> riskFlow(@PathVariable String systemCode, @RequestParam String flow, @RequestParam(required = false) Long snapshotId) {
        return risks.flow(systemCode, snapshotId, flow);
    }

    /** scope: ALL, TESTED (flows with a test case), AFFECTED; options: with the inputs that only sort or page a list. */
    @GetMapping("/missing-techniques")
    public Map<String, Object> missingTechniques(@PathVariable String systemCode, @RequestParam(required = false) String scope, @RequestParam(defaultValue = "false") boolean options,
                                                 @RequestParam(required = false) Long snapshotId) {
        return risks.missingTechniques(systemCode, snapshotId, scope, options);
    }

    /** meaning: only changes of this meaning (UNKNOWN: none found); objType: METHOD, SQL, MEMBER, ELEMENT, …. */
    @GetMapping("/changes")
    public Map<String, Object> changes(@PathVariable String systemCode, @RequestParam(required = false) String meaning, @RequestParam(required = false) String objType, @RequestParam(defaultValue = "200") int limit,
                                       @RequestParam(required = false) Long snapshotId) {
        return risks.changes(systemCode, snapshotId, meaning, objType, limit);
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

    // ------------------------------------------------------------------ questions in words

    @GetMapping("/ask/questions")
    public Map<String, Object> questions(@PathVariable String systemCode) {
        return asks.questions();
    }

    /** The AI chooses one of the fixed questions; nothing is changed or run. */
    @PostMapping("/ask")
    public Map<String, Object> ask(@PathVariable String systemCode, @RequestBody OntologyAskService.Ask b, @RequestHeader(value = "X-User", required = false) String user) {
        return asks.ask(systemCode, b, user);
    }

    @PostMapping("/explain")
    public Map<String, Object> explain(@PathVariable String systemCode, @RequestBody OntologyAskService.Explain b, @RequestHeader(value = "X-User", required = false) String user) {
        return asks.explain(systemCode, b, user);
    }

    @GetMapping("/ai-answers")
    public List<Map<String, Object>> aiAnswers(@PathVariable String systemCode, @RequestParam(defaultValue = "50") int limit) {
        return asks.history(systemCode, limit);
    }

    @PostMapping("/ai-answers/{answerId}/feedback")
    public Map<String, Object> aiFeedback(@PathVariable String systemCode, @PathVariable long answerId, @RequestBody OntologyAskService.Feedback b,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        return asks.feedback(systemCode, answerId, b, user);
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

    // ------------------------------------------------------------------ ACT-01, 07, 08: what is run again

    /** The proposed list with its version, the advice on a full regression and the lists confirmed so far. */
    @GetMapping("/retest-plan")
    public Map<String, Object> retestProposal(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId) {
        return retests.proposal(systemCode, snapshotId);
    }

    @GetMapping("/retest-plans")
    public List<Map<String, Object>> retestPlans(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId, @RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "50") int limit) {
        return retests.plans(systemCode, snapshotId, status, limit);
    }

    @GetMapping("/retest-plans/{planId}")
    public Map<String, Object> retestItems(@PathVariable String systemCode, @PathVariable long planId) {
        return retests.items(systemCode, planId);
    }

    @PostMapping("/retest-plans")
    public Map<String, Object> confirmRetest(@PathVariable String systemCode, @RequestBody OntologyRetestService.Confirm b, @RequestHeader(value = "X-User", required = false) String user) {
        return retests.confirm(systemCode, b, user);
    }

    @PostMapping("/retest-plans/{planId}/approval")
    public Map<String, Object> approveRetest(@PathVariable String systemCode, @PathVariable long planId, @RequestBody Approval b, @RequestHeader(value = "X-User", required = false) String user) {
        return retests.approve(systemCode, planId, Boolean.TRUE.equals(b.approve()), b.reason(), b.requestId(), user);
    }

    @PostMapping("/retest-plans/{planId}/runs")
    public Map<String, Object> startRetest(@PathVariable String systemCode, @PathVariable long planId, @RequestBody OntologyRetestService.Start b,
                                           @RequestHeader(value = "X-User", required = false) String user) {
        return retests.start(systemCode, planId, b, user);
    }

    // ------------------------------------------------------------------ ACT-12, ACT-13: values only a person can settle

    /** What the risks follow: the workbook, when it was read and what is wrong with it. */
    @GetMapping("/risk-sheet")
    public Map<String, Object> riskSheet(@PathVariable String systemCode) {
        return sheet.status(systemCode);
    }

    @PostMapping("/risk-assessment")
    public Map<String, Object> assess(@PathVariable String systemCode, @RequestParam(required = false) Long snapshotId, @RequestBody Reason b, @RequestHeader(value = "X-User", required = false) String user) {
        return risks.assess(systemCode, snapshotId, b.reason(), b.requestId(), user);
    }

    @PostMapping("/flow-impacts")
    public Map<String, Object> decideImpact(@PathVariable String systemCode, @RequestBody OntologyRiskService.ImpactDecision b, @RequestHeader(value = "X-User", required = false) String user) {
        return risks.decideImpact(systemCode, b, user);
    }

    @PostMapping("/change-meanings")
    public Map<String, Object> decideMeaning(@PathVariable String systemCode, @RequestBody OntologyRiskService.MeaningDecision b, @RequestHeader(value = "X-User", required = false) String user) {
        return risks.decideMeaning(systemCode, b, user);
    }

    @GetMapping("/value-decisions")
    public List<Map<String, Object>> valueDecisions(@PathVariable String systemCode, @RequestParam(required = false) String status, @RequestParam(defaultValue = "50") int limit) {
        return risks.decisions(systemCode, status, limit);
    }

    @PostMapping("/value-decisions/approval")
    public Map<String, Object> approveValues(@PathVariable String systemCode, @RequestBody OntologyRiskService.ValueApproval b, @RequestHeader(value = "X-User", required = false) String user) {
        return risks.approve(systemCode, b, user);
    }

    // ------------------------------------------------------------------ ACT-05, ACT-02

    /** Affected items somebody wants to be 해당 없음; approved with PUT /runs/{runId}/impact/review/approval. */
    @GetMapping("/impact-reviews")
    public List<Map<String, Object>> impactReviews(@PathVariable String systemCode) {
        return reviews.waiting(systemCode);
    }

    @GetMapping("/stale-scenarios")
    public List<Map<String, Object>> staleScenarios(@PathVariable String systemCode) {
        return scenarios.scenarios(systemCode);
    }

    @PostMapping("/stale-scenarios/retry")
    public Map<String, Object> retryStale(@PathVariable String systemCode, @RequestBody Reason b, @RequestHeader(value = "X-User", required = false) String user) {
        return scenarios.retry(systemCode, b.reason(), b.requestId(), user);
    }

    @GetMapping("/actions")
    public List<Map<String, Object>> actions(@PathVariable String systemCode, @RequestParam(defaultValue = "50") int limit) {
        return decisions.history(systemCode, limit);
    }
}
