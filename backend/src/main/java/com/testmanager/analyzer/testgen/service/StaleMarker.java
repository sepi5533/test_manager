package com.testmanager.analyzer.testgen.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.userflow.FlowConfirmedEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Step-3 confirm → scenarios of the same flow key become STALE (step4 12.4). Runs after the confirm
 * committed and in its own transaction: a failure here never undoes the confirm, and the scenario
 * list corrects itself by comparing FLOW_ID with the latest confirmed UFLOW_ID.
 */
@Slf4j
@Component
public class StaleMarker {

    private final TestSpecMapper mapper;

    public StaleMarker(TestSpecMapper mapper) {
        this.mapper = mapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onConfirmed(FlowConfirmedEvent e) {
        try {
            int n = mapper.markStale(e.projectCode(), e.flowKeyHash(), e.uflowId());
            if (n > 0) {
                log.info("{} scenario(s) marked STALE by user-flow {} v{}", n, e.uflowId(), e.versionNo());
            }
        } catch (RuntimeException ex) {
            log.warn("STALE marking failed for user-flow {}: {}", e.uflowId(), ex.toString());
        }
    }
}
