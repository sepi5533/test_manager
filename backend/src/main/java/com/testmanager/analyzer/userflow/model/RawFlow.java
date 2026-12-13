package com.testmanager.analyzer.userflow.model;

import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.ai.structure.FlowStructure;

/**
 * Current RAW of one flow as the editor needs it (step3 8.1): head, INITIAL rows in STEP_SEQ order, the
 * initial phases, the AI summary and both fingerprints computed from the rows (9.1).
 *
 * @param details per ORIGIN_SEQ read-only facts for the detail panel (sqlText, aiEvidence …)
 */
public record RawFlow(FlowHead head, List<UfRow> rows, List<UfPhase> phases, String title, String summary,
                      String uiContextJson, List<FlowStructure.Ui> ui, String aiModel, String aiPromptVer,
                      String structFp, String aiFp, Map<Integer, Map<String, Object>> details) {

    public UfRow row(int originSeq) {
        for (UfRow r : rows) {
            if (r.getOriginSeq() == originSeq) {
                return r;
            }
        }
        return null;
    }
}
