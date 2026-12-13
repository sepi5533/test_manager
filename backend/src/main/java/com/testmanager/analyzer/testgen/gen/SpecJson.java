package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Plain map form of the spec tree: API responses, confirm snapshots (SNAPSHOT_JSON) and diffs. */
public final class SpecJson {

    private SpecJson() {
    }

    public static Map<String, Object> scenario(Spec.Scenario s, boolean withCases, boolean includeRetired) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("scenarioId", s.getScenarioId());
        m.put("projectCode", s.getProjectCode());
        m.put("bizCode", s.getBizCode());
        m.put("scenarioNo", s.getScenarioNo());
        m.put("scenarioName", s.getScenarioName());
        m.put("testKind", s.getTestKind());
        m.put("flowKey", s.getFlowKey());
        m.put("flowKeyHash", s.getFlowKeyHash());
        m.put("flowId", s.getFlowId());
        m.put("flowVersionNo", s.getFlowVersionNo());
        m.put("bizDesc", s.getBizDesc());
        m.put("procProcedure", s.getProcProcedure());
        m.put("callFlowText", s.getCallFlowText());
        m.put("ownerId", s.getOwnerId());
        m.put("status", s.getStatus());
        m.put("staleYn", s.getStaleYn());
        m.put("specVersion", s.getSpecVersion());
        m.put("genRunId", s.getGenRunId());
        m.put("promptVer", s.getPromptVer());
        m.put("aiModel", s.getAiModel());
        m.put("source", s.getSource());
        m.put("lockVersion", s.getLockVersion());
        m.put("regId", s.getRegId());
        m.put("regDt", s.getRegDt());
        m.put("modId", s.getModId());
        m.put("modDt", s.getModDt());
        m.put("confirmedBy", s.getConfirmedBy());
        m.put("confirmedAt", s.getConfirmedAt());
        m.put("header", s.getHeader());
        m.put("reviewStatus", s.getReviewStatus());
        m.put("reviewReqBy", s.getReviewReqBy());
        m.put("reviewReqAt", s.getReviewReqAt());
        m.put("reviewerId", s.getReviewerId());
        m.put("reviewedAt", s.getReviewedAt());
        m.put("reviewComment", s.getReviewComment());
        if (withCases) {
            List<Map<String, Object>> cases = new ArrayList<>();
            for (Spec.Case c : s.getCases()) {
                if (includeRetired || !"RETIRED".equals(c.getStatus())) {
                    cases.add(caseMap(c, true));
                }
            }
            m.put("cases", cases);
        }
        return m;
    }

    public static Map<String, Object> caseMap(Spec.Case c, boolean withSteps) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tcId", c.getTcId());
        m.put("scenarioId", c.getScenarioId());
        m.put("tcNo", c.getTcNo());
        m.put("tcKey", c.getTcKey());
        m.put("tcName", c.getTcName());
        m.put("tcType", c.getTcType());
        m.put("purpose", c.getPurpose());
        m.put("precondition", c.getPrecondition());
        m.put("branch", c.getBranch());
        m.put("expectedKind", c.getExpectedKind());
        m.put("verifyMethod", c.getVerifyMethod());
        m.put("devId", c.getDevId());
        m.put("testerId", c.getTesterId());
        m.put("reviewerId", c.getReviewerId());
        m.put("execChannel", c.getExecChannel());
        m.put("menuId", c.getMenuId());
        m.put("startScreenKey", c.getStartScreenKey());
        m.put("priority", c.getPriority());
        m.put("status", c.getStatus());
        m.put("source", c.getSource());
        m.put("newYn", c.getNewYn());
        m.put("everReadyYn", c.getEverReadyYn());
        m.put("edited", edited(c));
        m.put("evidence", c.getEvidence());
        m.put("header", c.getHeader());
        m.put("dataPrep", c.getDataPrep());
        int q = 0;
        for (Spec.Step st : c.getSteps()) {
            q += st.getQueries().size();
        }
        m.put("stepCount", c.getSteps().size());
        m.put("queryCount", q);
        m.put("modId", c.getModId());
        m.put("modDt", c.getModDt());
        if (withSteps) {
            List<Map<String, Object>> steps = new ArrayList<>();
            c.getSteps().forEach(st -> steps.add(step(st)));
            m.put("steps", steps);
        }
        return m;
    }

    public static Map<String, Object> step(Spec.Step s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("stepSeq", s.getStepSeq());
        m.put("actionKind", s.getActionKind());
        m.put("actionDesc", s.getActionDesc());
        m.put("uflowStepSeq", s.getUflowStepSeq());
        m.put("originSeq", s.getOriginSeq());
        m.put("stepPathHash", s.getStepPathHash());
        m.put("screenKey", s.getScreenKey());
        m.put("target", s.getTarget());
        m.put("input", s.getInput());
        m.put("paramSchema", s.getParamSchema());
        m.put("uiBinding", s.getUiBinding());
        m.put("capture", s.getCapture());
        m.put("expectedDesc", s.getExpectedDesc());
        m.put("source", s.getSource());
        if (s.getOrigin().get("input") != null) {
            m.put("originInput", s.getOrigin().get("input"));
        }
        List<Map<String, Object>> qs = new ArrayList<>();
        s.getQueries().forEach(q -> qs.add(query(q)));
        m.put("queries", qs);
        return m;
    }

    public static Map<String, Object> query(Spec.Query q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("querySeq", q.getQuerySeq());
        m.put("verifyKind", q.getVerifyKind());
        m.put("targetTable", q.getTargetTable());
        m.put("verifySql", q.getVerifySql());
        m.put("bind", q.getBind());
        m.put("expectedResult", q.getExpectedResult());
        m.put("expected", q.getExpected());
        m.put("sqlKey", q.getSqlKey());
        m.put("dmlType", q.getDmlType());
        m.put("sqlSource", q.getSqlSource());
        m.put("confidence", q.getConfidence());
        m.put("guardStatus", q.getGuardStatus());
        m.put("guard", q.getGuard());
        m.put("checkStatus", q.getCheckStatus());
        m.put("checkMsg", q.getCheckMsg());
        if (q.getOrigin().get("review") != null) {
            m.put("review", q.getOrigin().get("review"));
        }
        if (q.getOrigin().get("warning") != null) {
            m.put("warning", q.getOrigin().get("warning"));
        }
        m.put("role", role(q));
        return m;
    }

    /** CORE (the subject of the scenario) or SIDE (common attachment, approval, log ...): ORIGIN_JSON.role. */
    public static String role(Spec.Query q) {
        Object r = q.getOrigin() == null ? null : q.getOrigin().get("role");
        return r == null ? "CORE" : String.valueOf(r);
    }

    /** True when a generated field differs from its ORIGIN_JSON value (UI 'edited' mark). */
    static boolean edited(Spec.Case c) {
        if (c.getTcKey() != null && c.getTcKey().startsWith("U:")) {
            return true;
        }
        for (SpecMerger.Field f : SpecMerger.CASE_FIELDS) {
            if (c.getOrigin().containsKey(f.name())) {
                Object o = c.getOrigin().get(f.name());
                Object v = f.get().apply(c);
                if (!java.util.Objects.equals(o == null ? null : String.valueOf(o), v == null ? null : String.valueOf(v))) {
                    return true;
                }
            }
        }
        return false;
    }
}
