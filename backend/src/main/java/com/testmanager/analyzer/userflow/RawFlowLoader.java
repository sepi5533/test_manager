package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.ai.grounding.SqlTables;
import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.ai.persist.AiMapper;
import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.userflow.model.FlowHead;
import com.testmanager.analyzer.userflow.model.RawFlow;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

/**
 * Reads the current RAW of a flow (RAW_METHOD_MATRIX through {@code AiMapper.selectStepsView}, the AI
 * summary and phases) and turns it into INITIAL rows with path hashes and fingerprints. Read only, except
 * that missing or outdated fingerprints of TB_ANALYSIS_FLOW are filled in (9.1 lazy backfill).
 */
@Component
public class RawFlowLoader {

    private final AiMapper ai;
    private final UserFlowMapper uf;

    public RawFlowLoader(AiMapper ai, UserFlowMapper uf) {
        this.ai = ai;
        this.uf = uf;
    }

    public FlowHead head(long flowId) {
        FlowHead h = uf.findFlowHead(flowId);
        if (h == null) {
            throw new HitlException(ErrorCode.HITL_008, "흐름 " + flowId + " 없음");
        }
        if (!"COMPLETED".equals(h.getRunStatus())) {
            throw new HitlException(ErrorCode.HITL_008, "흐름 " + flowId + " 의 RUN이 완료되지 않음 (" + h.getRunStatus() + ")");
        }
        return h;
    }

    public RawFlow load(long flowId) {
        return load(head(flowId));
    }

    public RawFlow load(FlowHead head) {
        long flowId = head.getFlowId();
        List<Map<String, Object>> views = ai.selectStepsView(flowId);
        List<UfRow> rows = new ArrayList<>();
        Map<Integer, Integer> rawPhaseNo = new HashMap<>();
        Map<Integer, Map<String, Object>> details = new LinkedHashMap<>();
        for (Map<String, Object> v : views) {
            String sql = (String) v.get("sqlText");
            v.put("sqlTables", sql == null ? List.of() : new ArrayList<>(SqlTables.extract(sql)));
            UfRow r = DraftAssembler.rawRow(v);
            rows.add(r);
            rawPhaseNo.put(r.getOriginSeq(), Uf.numOrNull(v.get("phaseNo")));
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("sqlText", sql);
            d.put("aiEvidence", JsonUtil.parse((String) v.get("aiEvidenceJson")));
            d.put("aiVerifyYn", v.get("aiVerifyYn"));
            d.put("aiVerifyReason", v.get("aiVerifyReason"));
            d.put("aiVerifyNote", v.get("aiVerifyNote"));
            d.put("resolveStatus", v.get("resolveStatus"));
            d.put("cutReason", v.get("cutReason"));
            d.put("aiModel", v.get("aiModel"));
            details.put(r.getOriginSeq(), d);
        }
        StepPath.assign(rows);
        List<FlowPhase> aiPhases = ai.selectPhases(flowId);
        List<UfPhase> aiPhaseList = new ArrayList<>();
        for (FlowPhase p : aiPhases) {
            aiPhaseList.add(new UfPhase(p.getPhaseNo(), p.getName(), p.getDesc(), p.getSource()));
        }
        String structFp = FlowFingerprint.structure(rows);
        String aiFp = FlowFingerprint.ai(rows, rawPhaseNo, aiPhaseList);
        List<UfPhase> phases = DraftAssembler.initialPhases(rows, rawPhaseNo, aiPhases);
        DraftAssembler.resetOrigins(rows, null);

        Map<String, Object> s = ai.selectSummary(flowId);
        String title = null;
        String summary = null;
        String uiJson = null;
        String aiModel = null;
        String promptVer = null;
        List<FlowStructure.Ui> ui = new ArrayList<>();
        if (s != null) {
            title = Uf.norm((String) s.get("flowTitle"));
            summary = (String) s.get("flowSummary");
            uiJson = (String) s.get("uiContextJson");
            aiModel = (String) s.get("aiModel");
            promptVer = (String) s.get("aiPromptVer");
            ui = ui(uiJson);
        }
        if (title == null && !rows.isEmpty()) {
            title = rows.get(0).getMethodName();
        }
        if (!structFp.equals(head.getRawStructFp()) || !aiFp.equals(head.getRawAiFp())) {
            uf.updateFingerprints(flowId, structFp, aiFp);
            head.setRawStructFp(structFp);
            head.setRawAiFp(aiFp);
        }
        return new RawFlow(head, rows, phases, title, summary, uiJson, ui, aiModel, promptVer, structFp, aiFp, details);
    }

    static List<FlowStructure.Ui> ui(String uiJson) {
        List<FlowStructure.Ui> ui = new ArrayList<>();
        if (uiJson == null || uiJson.isBlank()) {
            return ui;
        }
        for (Object o : JsonUtil.toList(uiJson)) {
            if (o instanceof Map<?, ?> m) {
                ui.add(new FlowStructure.Ui((String) m.get("menuPath"), (String) m.get("role"), (String) m.get("event")));
            }
        }
        return ui;
    }
}
