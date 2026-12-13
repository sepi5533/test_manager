package com.testmanager.analyzer.ai.persist;

import java.util.List;

import com.testmanager.analyzer.ai.AiAnnotator;
import com.testmanager.analyzer.ai.model.CallLog;
import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.ai.model.FlowResult;
import com.testmanager.analyzer.ai.model.StepAi;
import com.testmanager.analyzer.persist.BatchWriter;

/**
 * Writes one flow per transaction (design 5.1 NOTE): AI columns of its steps, summary and phases
 * (deleted and re-inserted), its call logs and AI_STATUS. USER_PROCESS_FLOW is never touched.
 */
public class AiResultWriter implements AiAnnotator.Sink {

    private final BatchWriter writer;
    private final long runId;

    public AiResultWriter(BatchWriter writer, long runId) {
        this.writer = writer;
        this.runId = runId;
    }

    @Override
    public void flowDone(FlowResult r) {
        writer.inTransaction(b -> {
            for (StepAi s : r.getSteps()) {
                b.ai(m -> m.updateStepAi(s));
            }
            b.ai(m -> m.deletePhasesOfFlow(r.getFlowId()));
            b.ai(m -> m.deleteSummary(r.getFlowId()));
            if (r.getSummary() != null) {
                b.ai(m -> m.insertSummary(runId, r.getSummary()));
            }
            for (FlowPhase p : r.getPhases()) {
                b.ai(m -> m.insertPhase(runId, p));
            }
            for (CallLog l : r.getCalls()) {
                b.ai(m -> m.insertCallLog(runId, l));
            }
            b.ai(m -> m.updateFlowStatus(r.getFlowId(), r.getStatus()));
        });
    }

    @Override
    public void pass1Calls(List<CallLog> logs) {
        if (logs.isEmpty()) {
            return;
        }
        writer.inTransaction(b -> {
            for (CallLog l : logs) {
                b.ai(m -> m.insertCallLog(runId, l));
            }
        });
    }
}
