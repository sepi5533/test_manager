package com.testmanager.analyzer.testgen.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.ontology.OntologyActions;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.userflow.FlowConfirmedEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Step-3 confirm → scenarios of the same flow key become STALE (step4 12.4, docs/ontology 01 ACT-02). Runs after the confirm
 * committed and in its own transaction: a failure here never undoes the confirm. Both outcomes are kept in the action log, and
 * ScenarioReviewService finds and marks again what was missed by comparing FLOW_ID with the latest confirmed UFLOW_ID.
 */
@Slf4j
@Component
public class StaleMarker {

    private final TestSpecMapper mapper;
    private final OntologyActions actions;
    private final TransactionTemplate own;

    public StaleMarker(TestSpecMapper mapper, OntologyActions actions, PlatformTransactionManager tm) {
        this.mapper = mapper;
        this.actions = actions;
        this.own = new TransactionTemplate(tm);
        this.own.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onConfirmed(FlowConfirmedEvent e) {
        try {
            Integer n = own.execute(t -> mapper.markStale(e.projectCode(), e.flowKeyHash(), e.uflowId()));
            if (n != null && n > 0) {
                log.info("{} scenario(s) marked STALE by user-flow {} v{}", n, e.uflowId(), e.versionNo());
                record(e, "SUCCESS", Map.of("marked", n));
            }
        } catch (RuntimeException ex) {
            log.warn("STALE marking failed for user-flow {}: {}", e.uflowId(), ex.toString());
            record(e, "FAILED", Map.of("message", String.valueOf(ex.getMessage())));
        }
    }

    private void record(FlowConfirmedEvent e, String status, Map<String, Object> result) {
        try {
            actions.record("ACT-02", "MARK_STALE", e.projectCode(), e.confirmedBy(), List.of("user-flow:" + e.uflowId()), Map.of("uflowId", e.uflowId(), "versionNo", e.versionNo()),
                    "흐름 v" + e.versionNo() + " 확정", status, result);
        } catch (RuntimeException ex) {
            log.warn("Action log failed for user-flow {}: {}", e.uflowId(), ex.toString());
        }
    }
}
