package com.testmanager.analyzer.testgen.persist;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;

/**
 * Spec tree ↔ TEST_* rows. Reads the whole scenario (cases → steps → queries); writes the cases of a
 * scenario by replacing each case's steps (queries cascade). Callers own the transaction.
 */
@Component
public class SpecRepository {

    private final TestSpecMapper mapper;

    public SpecRepository(TestSpecMapper mapper) {
        this.mapper = mapper;
    }

    public TestSpecMapper mapper() {
        return mapper;
    }

    /** Business code rules of a project. */
    public List<BizCodeResolver.Rule> bizRules(String project) {
        List<BizCodeResolver.Rule> out = new ArrayList<>();
        for (Map<String, Object> r : mapper.selectBizCodes(project)) {
            out.add(new BizCodeResolver.Rule(((Number) r.get("ruleId")).intValue(), (String) r.get("bizCode"), (String) r.get("bizName"),
                    (String) r.get("matchType"), (String) r.get("matchValue"), ((Number) r.get("priority")).intValue(),
                    (String) r.get("ownerId"), "Y".equals(r.get("useYn"))));
        }
        return out;
    }

    public Spec.Scenario load(String scenarioId) {
        Map<String, Object> row = mapper.findScenario(scenarioId);
        return row == null ? null : loadTree(row);
    }

    public Spec.Scenario loadByFlowKey(String projectCode, String flowKeyHash) {
        Map<String, Object> row = mapper.findScenarioByFlowKey(projectCode, flowKeyHash);
        return row == null ? null : loadTree(row);
    }

    public Spec.Scenario loadLocked(String scenarioId) {
        Map<String, Object> row = mapper.lockScenario(scenarioId);
        return row == null ? null : loadTree(row);
    }

    Spec.Scenario loadTree(Map<String, Object> row) {
        Spec.Scenario s = scenario(row);
        Map<String, Spec.Case> byId = new LinkedHashMap<>();
        for (Map<String, Object> c : mapper.selectCases(s.getScenarioId())) {
            Spec.Case cs = toCase(c);
            byId.put(cs.getTcId(), cs);
            s.getCases().add(cs);
        }
        Map<String, Spec.Step> steps = new LinkedHashMap<>();
        for (Map<String, Object> r : mapper.selectSteps(s.getScenarioId(), null)) {
            Spec.Step st = toStep(r);
            Spec.Case c = byId.get(st.getTcId());
            if (c != null) {
                c.getSteps().add(st);
                steps.put(st.getTcId() + "#" + st.getStepSeq(), st);
            }
        }
        for (Map<String, Object> r : mapper.selectQueries(s.getScenarioId(), null)) {
            Spec.Query q = toQuery(r);
            Spec.Step st = steps.get(q.getTcId() + "#" + q.getStepSeq());
            if (st != null) {
                st.getQueries().add(q);
            }
        }
        return s;
    }

    /** Case with steps and queries. */
    public Spec.Case loadCase(String tcId) {
        Map<String, Object> row = mapper.findCase(tcId);
        if (row == null) {
            return null;
        }
        Spec.Case c = toCase(row);
        Map<Integer, Spec.Step> steps = new LinkedHashMap<>();
        for (Map<String, Object> r : mapper.selectSteps(null, tcId)) {
            Spec.Step st = toStep(r);
            c.getSteps().add(st);
            steps.put(st.getStepSeq(), st);
        }
        for (Map<String, Object> r : mapper.selectQueries(null, tcId)) {
            Spec.Query q = toQuery(r);
            Spec.Step st = steps.get(q.getStepSeq());
            if (st != null) {
                st.getQueries().add(q);
            }
        }
        return c;
    }

    /** Inserts a case and its steps / queries. */
    public void insertCase(Spec.Case c, String user) {
        c.setModId(user);
        if (c.getRegId() == null) {
            c.setRegId(user);
        }
        mapper.insertCase(c);
        insertSteps(c, user);
    }

    /** Replaces the steps (and queries) of a case. */
    public void replaceSteps(Spec.Case c, String user) {
        mapper.deleteSteps(c.getTcId());
        insertSteps(c, user);
    }

    private void insertSteps(Spec.Case c, String user) {
        int seq = 1;
        for (Spec.Step st : c.getSteps()) {
            st.setTcId(c.getTcId());
            st.setStepSeq(seq++);
            st.setModId(user);
            mapper.insertStep(st);
            int qs = 1;
            for (Spec.Query q : st.getQueries()) {
                q.setTcId(c.getTcId());
                q.setStepSeq(st.getStepSeq());
                q.setQuerySeq(qs++);
                q.setModId(user);
                mapper.insertQuery(q);
            }
        }
    }

    public void editLog(String scenarioId, String tcId, Integer stepSeq, Integer querySeq, String field, Object before, Object after,
                        String sourceKind, String user) {
        String b = text(before);
        String a = text(after);
        if (Objects.equals(b, a)) {
            return;
        }
        Map<String, Object> l = new LinkedHashMap<>();
        l.put("scenarioId", scenarioId);
        l.put("tcId", tcId);
        l.put("stepSeq", stepSeq);
        l.put("querySeq", querySeq);
        l.put("field", field.length() > 30 ? field.substring(0, 30) : field);
        l.put("before", cut(b));
        l.put("after", cut(a));
        l.put("sourceKind", sourceKind == null ? "RULE" : sourceKind);
        l.put("user", user);
        mapper.insertEditLog(l);
    }

    private static String text(Object o) {
        return o == null ? null : o instanceof String s ? s : JsonUtil.toJson(o);
    }

    private static String cut(String s) {
        return s == null || s.length() <= 1000 ? s : s.substring(0, 1000);
    }

    // ------------------------------------------------------------------ row mapping

    public static Spec.Scenario scenario(Map<String, Object> r) {
        Spec.Scenario s = new Spec.Scenario();
        s.setScenarioId(str(r.get("scenarioId")));
        s.setProjectCode(str(r.get("projectCode")));
        s.setBizCode(str(r.get("bizCode")));
        s.setScenarioNo(i(r.get("scenarioNo")));
        s.setScenarioName(str(r.get("scenarioName")));
        s.setTestKind(str(r.get("testKind")));
        s.setFlowKeyHash(str(r.get("flowKeyHash")));
        s.setFlowKey(str(r.get("flowKey")));
        s.setFlowId(l(r.get("flowId")));
        s.setFlowVersionNo(i(r.get("flowVersionNo")));
        s.setBizDesc(str(r.get("bizDesc")));
        s.setProcProcedure(str(r.get("procProcedure")));
        s.setCallFlowText(str(r.get("callFlowText")));
        s.setOwnerId(str(r.get("ownerId")));
        s.setStatus(str(r.get("status")));
        s.setStaleYn(str(r.get("staleYn")));
        s.setSpecVersion(i(r.get("specVersion")));
        s.setGenRunId(r.get("genRunId") == null ? null : l(r.get("genRunId")));
        s.setPromptVer(str(r.get("promptVer")));
        s.setAiModel(str(r.get("aiModel")));
        s.setSource(str(r.get("source")));
        s.setOrigin(JsonUtil.toMap(str(r.get("originJson"))));
        s.setValidation(JsonUtil.toMap(str(r.get("validationJson"))));
        s.setLockVersion(l(r.get("lockVersion")));
        s.setRegId(str(r.get("regId")));
        s.setRegDt(str(r.get("regDt")));
        s.setModId(str(r.get("modId")));
        s.setModDt(str(r.get("modDt")));
        s.setConfirmedBy(str(r.get("confirmedBy")));
        s.setConfirmedAt(str(r.get("confirmedAt")));
        s.setHeader(JsonUtil.toMap(str(r.get("headerJson"))));
        s.setReviewStatus(r.get("reviewStatus") == null ? "NONE" : str(r.get("reviewStatus")));
        s.setReviewReqBy(str(r.get("reviewReqBy")));
        s.setReviewReqAt(str(r.get("reviewReqAt")));
        s.setReviewerId(str(r.get("reviewerId")));
        s.setReviewedAt(str(r.get("reviewedAt")));
        s.setReviewComment(str(r.get("reviewComment")));
        return s;
    }

    @SuppressWarnings("unchecked")
    public static Spec.Case toCase(Map<String, Object> r) {
        Spec.Case c = new Spec.Case();
        c.setTcId(str(r.get("tcId")));
        c.setScenarioId(str(r.get("scenarioId")));
        c.setTcNo(i(r.get("tcNo")));
        c.setTcKey(str(r.get("tcKey")));
        c.setTcName(str(r.get("tcName")));
        c.setTcType(str(r.get("tcType")));
        c.setPurpose(str(r.get("purpose")));
        c.setPrecondition(str(r.get("precondition")));
        String b = str(r.get("branchJson"));
        c.setBranch(b == null ? null : JsonUtil.toMap(b));
        c.setExpectedKind(str(r.get("expectedKind")));
        c.setVerifyMethod(str(r.get("verifyMethod")));
        c.setDevId(str(r.get("devId")));
        c.setTesterId(str(r.get("testerId")));
        c.setReviewerId(str(r.get("reviewerId")));
        c.setExecChannel(str(r.get("execChannel")));
        c.setMenuId(str(r.get("menuId")));
        c.setStartScreenKey(str(r.get("startScreenKey")));
        c.setPriority(str(r.get("priority")));
        c.setStatus(str(r.get("status")));
        c.setSource(str(r.get("source")));
        c.setOrigin(JsonUtil.toMap(str(r.get("originJson"))));
        c.setEditFlags(str(r.get("editFlags")));
        c.setNewYn(str(r.get("newYn")));
        c.setEverReadyYn(str(r.get("everReadyYn")));
        c.setRegId(str(r.get("regId")));
        c.setModId(str(r.get("modId")));
        c.setModDt(str(r.get("modDt")));
        c.setHeader(JsonUtil.toMap(str(r.get("headerJson"))));
        String prep = str(r.get("dataPrepJson"));
        c.setDataPrep(prep == null ? null : JsonUtil.toMap(prep));
        if (c.getOrigin().get("evidence") instanceof List<?> ev) {
            c.setEvidence(new ArrayList<>((List<String>) ev));
        }
        return c;
    }

    public static Spec.Step toStep(Map<String, Object> r) {
        Spec.Step s = new Spec.Step();
        s.setTcId(str(r.get("tcId")));
        s.setStepSeq(i(r.get("stepSeq")));
        s.setActionKind(str(r.get("actionKind")));
        s.setActionDesc(str(r.get("actionDesc")));
        s.setUflowStepSeq(r.get("uflowStepSeq") == null ? null : i(r.get("uflowStepSeq")));
        s.setOriginSeq(r.get("originSeq") == null ? null : i(r.get("originSeq")));
        s.setStepPathHash(str(r.get("stepPathHash")));
        s.setScreenKey(str(r.get("screenKey")));
        s.setTarget(map(r.get("targetJson")));
        s.setInput(map(r.get("inputJson")));
        s.setParamSchema(map(r.get("paramSchemaJson")));
        s.setUiBinding(map(r.get("uiBindingJson")));
        s.setCapture(map(r.get("captureJson")));
        s.setExpectedDesc(str(r.get("expectedDesc")));
        s.setSource(str(r.get("source")));
        s.setOrigin(JsonUtil.toMap(str(r.get("originJson"))));
        s.setModId(str(r.get("modId")));
        return s;
    }

    @SuppressWarnings("unchecked")
    public static Spec.Query toQuery(Map<String, Object> r) {
        Spec.Query q = new Spec.Query();
        q.setTcId(str(r.get("tcId")));
        q.setStepSeq(i(r.get("stepSeq")));
        q.setQuerySeq(i(r.get("querySeq")));
        q.setVerifyKind(str(r.get("verifyKind")));
        q.setTargetTable(str(r.get("targetTable")));
        q.setVerifySql(str(r.get("verifySql")));
        q.setBind(map(r.get("bindJson")));
        q.setExpectedResult(str(r.get("expectedResult")));
        q.setExpected(map(r.get("expectedJson")));
        q.setSqlKey(str(r.get("sqlKey")));
        q.setDmlType(str(r.get("dmlType")));
        q.setSqlSource(str(r.get("sqlSource")));
        q.setConfidence(str(r.get("confidence")));
        q.setGuardStatus(str(r.get("guardStatus")));
        String g = str(r.get("guardJson"));
        List<Map<String, Object>> guard = new ArrayList<>();
        if (g != null) {
            for (Object o : JsonUtil.toList(g)) {
                if (o instanceof Map<?, ?> m) {
                    guard.add((Map<String, Object>) m);
                }
            }
        }
        q.setGuard(guard);
        q.setCheckStatus(str(r.get("checkStatus")));
        q.setCheckMsg(str(r.get("checkMsg")));
        q.setOrigin(JsonUtil.toMap(str(r.get("originJson"))));
        q.setModId(str(r.get("modId")));
        return q;
    }

    private static Map<String, Object> map(Object json) {
        String s = str(json);
        return s == null ? null : JsonUtil.toMap(s);
    }

    static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    static int i(Object o) {
        return o == null ? 0 : ((Number) o).intValue();
    }

    static long l(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }
}
