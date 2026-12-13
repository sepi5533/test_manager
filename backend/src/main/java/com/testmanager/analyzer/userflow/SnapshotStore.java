package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.userflow.model.UfHeader;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

/**
 * Editor state ↔ USER_PROCESS_FLOW / TB_USER_FLOW_EXCLUDED / TB_USER_FLOW_PHASE rows. Included rows are
 * stored in user order (STEP_SEQ 1..n) with the parent and depth of the structure mapping (7.2); the full
 * row (RAW facts, origin, flags) goes to ORIGIN_JSON so a snapshot is self-contained. Excluded rows keep
 * their position in ROW_JSON {@code {"row", "pos", "after"}} for restoring the editor.
 *
 * <p>Implementation note: USER_DESC is NOT NULL; a draft may be saved without a description, which is
 * stored as one blank and read back as null. Confirm requires a description (E3).
 */
@Component
public class SnapshotStore {

    static final String NO_NAME = "-";

    private final UserFlowMapper uf;

    public SnapshotStore(UserFlowMapper uf) {
        this.uf = uf;
    }

    public record State(List<UfRow> rows, List<UfPhase> phases) {
    }

    // ================================================================== write

    public void writeChildren(long uflowId, long baseFlowId, List<UfRow> rows, List<UfPhase> phases, String user) {
        FlowStructure st = UserFlowStructureMapper.toStructure(new UserFlowStructureMapper.Meta(null, null, null, List.of()),
                rows, phases);
        Set<Integer> moved = EditLogBuilder.moved(rows);
        int included = 0;
        Integer prevOrigin = null;
        for (int i = 0; i < rows.size(); i++) {
            UfRow r = rows.get(i);
            if (r.isExcluded()) {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("originSeq", r.getOriginSeq());
                x.put("stepPathHash", r.getStepPathHash());
                x.put("stepKey", Uf.cut(r.getStepKey(), 4000));
                x.put("stepName", Uf.cut(r.getStepName(), 500));
                x.put("stepType", r.getStepType());
                x.put("ruleVerifyYn", Uf.yn(r.getRuleVerify()));
                x.put("reasonCode", r.getExcludeReason() != null && UserFlowValidator.REASON_CODES.contains(r.getExcludeReason()) ? r.getExcludeReason() : "OTHER");
                x.put("reasonText", Uf.cut(Uf.norm(r.getExcludeText()), 400));
                Map<String, Object> json = new LinkedHashMap<>();
                json.put("row", r);
                json.put("pos", i);
                json.put("after", prevOrigin);
                x.put("rowJson", JsonUtil.toJson(json));
                uf.insertExcluded(uflowId, x);
            } else {
                FlowStructure.Node node = st.steps().get(included++);
                Map<String, Object> s = new LinkedHashMap<>();
                s.put("stepSeq", node.seq());
                s.put("flowId", baseFlowId);
                s.put("originSeq", r.getOriginSeq());
                s.put("stepPathHash", r.getStepPathHash());
                s.put("stepKey", Uf.cut(r.getStepKey(), 4000));
                s.put("parentStepSeq", node.parent());
                s.put("callDepth", node.depth());
                s.put("methodId", r.getMethodId());
                s.put("className", Uf.cut(r.getClassName() == null ? NO_NAME : r.getClassName(), 500));
                s.put("methodName", Uf.cut(r.getMethodName() == null || r.getMethodName().isEmpty() ? NO_NAME : r.getMethodName(), 500));
                s.put("stepType", r.getStepType());
                s.put("callKind", r.getCallKind());
                s.put("sqlKey", Uf.cut(r.getSqlKey(), 1000));
                s.put("sqlType", r.getSqlType());
                s.put("tablesJson", JsonUtil.toJson(r.getTables() == null ? List.of() : r.getTables()));
                s.put("userBizTerm", Uf.norm(r.getBizTerm()));
                String desc = Uf.norm(r.getDesc());
                s.put("userDesc", desc == null ? " " : desc);
                s.put("isVerifyPoint", Uf.yn(r.getVerify()));
                s.put("verifyNote", Uf.norm(r.getVerifyNote()));
                s.put("reviewedYn", Uf.yn(r.getReviewed()));
                s.put("phaseNo", r.getPhaseNo());
                s.put("originJson", JsonUtil.toJson(r));
                s.put("editFlags", EditLogBuilder.flags(r, moved.contains(r.getOriginSeq())));
                s.put("modId", user);
                uf.insertStep(uflowId, s);
            }
            prevOrigin = r.getOriginSeq();
        }
        for (FlowStructure.Phase p : st.phases()) {
            UfPhase src = phases.stream().filter(x -> x.getNo() == p.no()).findFirst().orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("phaseNo", p.no());
            m.put("phaseName", Uf.cut(p.name() == null ? "구간 " + p.no() : p.name(), 60));
            m.put("phaseDesc", src == null ? null : Uf.cut(Uf.norm(src.getDesc()), 400));
            m.put("fromSeq", p.fromSeq());
            m.put("toSeq", p.toSeq());
            m.put("source", src == null || src.getSource() == null ? "USER" : src.getSource());
            uf.insertPhase(uflowId, m);
        }
    }

    /** Draft only (the DELETE statements are guarded by STATUS='DRAFT'). */
    public void clearDraftChildren(long uflowId) {
        uf.deleteDraftSteps(uflowId);
        uf.deleteDraftExcluded(uflowId);
        uf.deleteDraftPhases(uflowId);
    }

    // ================================================================== read

    public State read(UfHeader h) {
        return read(h.getUflowId());
    }

    public State read(long uflowId) {
        List<UfRow> rows = new ArrayList<>();
        for (Map<String, Object> s : uf.selectSteps(uflowId)) {
            UfRow r = JsonUtil.fromJson((String) s.get("originJson"), UfRow.class);
            if (r == null) {
                r = new UfRow();
            }
            r.setOriginSeq(Uf.num(s.get("originSeq")));
            r.setStepPathHash(trim((String) s.get("stepPathHash")));
            r.setBizTerm((String) s.get("userBizTerm"));
            r.setDesc(Uf.norm((String) s.get("userDesc")));
            r.setVerify(Uf.yn((String) s.get("isVerifyPoint")));
            r.setVerifyNote((String) s.get("verifyNote"));
            r.setReviewed(Uf.yn((String) s.get("reviewedYn")));
            r.setPhaseNo(Uf.numOrNull(s.get("phaseNo")));
            r.setExcluded(false);
            r.setExcludeReason(null);
            r.setExcludeText(null);
            rows.add(r);
        }
        List<Map<String, Object>> excl = new ArrayList<>();
        for (Map<String, Object> x : uf.selectExcluded(uflowId)) {
            Map<String, Object> json = JsonUtil.toMap((String) x.get("rowJson"));
            UfRow r = JsonUtil.fromJson(JsonUtil.toJson(json.get("row")), UfRow.class);
            if (r == null) {
                r = new UfRow();
                r.setStepName((String) x.get("stepName"));
                r.setStepType((String) x.get("stepType"));
            }
            r.setOriginSeq(Uf.num(x.get("originSeq")));
            r.setExcluded(true);
            r.setExcludeReason((String) x.get("reasonCode"));
            r.setExcludeText((String) x.get("reasonText"));
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("row", r);
            e.put("pos", json.get("pos") == null ? Integer.MAX_VALUE : Uf.num(json.get("pos")));
            excl.add(e);
        }
        excl.sort(Comparator.comparingInt(e -> (Integer) e.get("pos")));
        for (Map<String, Object> e : excl) {
            int pos = Math.min((Integer) e.get("pos"), rows.size());
            rows.add(pos, (UfRow) e.get("row"));
        }
        List<UfPhase> phases = new ArrayList<>();
        for (Map<String, Object> p : uf.selectPhases(uflowId)) {
            phases.add(new UfPhase(Uf.num(p.get("phaseNo")), (String) p.get("phaseName"), (String) p.get("phaseDesc"),
                    (String) p.get("source")));
        }
        return new State(rows, phases);
    }

    private static String trim(String s) {
        return s == null ? null : s.strip();
    }
}
