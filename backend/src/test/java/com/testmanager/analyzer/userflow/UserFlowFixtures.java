package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * A small "휴일 등록" flow in the shape of {@code AiMapper.selectStepsView} rows (step3 부록 B.1):
 *
 * <pre>
 * 1 C#insert            CONTROLLER          phase 1
 * 2  S#insert           SERVICE             phase 1
 * 3   V#check           (util)              phase 1
 * 4   L#log             (log, RULE desc)    phase 1
 * 5   M#insert          MAPPER INSERT  rule Y, suggest Y      phase 2
 * 6   M#select          MAPPER SELECT  suggest REVIEW         phase 2
 * 7   H#send            HTTP           rule Y, suggest N, conflict Y  phase 2
 * 8    H#build          INTERNAL                               phase 2
 * </pre>
 */
final class UserFlowFixtures {

    private UserFlowFixtures() {
    }

    static Map<String, Object> view(int seq, Integer parent, int depth, String name, String stepType, String callKind,
                                    String sqlKey, String sqlType, List<String> tables, String rule, String suggest,
                                    String conflict, String term, String desc, String source, Integer phase) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("stepSeq", seq);
        m.put("parentStepSeq", parent);
        m.put("callDepth", depth);
        m.put("methodId", (long) (100 + seq));
        m.put("stepKey", "k:" + name);
        m.put("stepName", name);
        m.put("stepType", stepType);
        m.put("callKind", callKind);
        m.put("sqlKey", sqlKey);
        m.put("sqlType", sqlType);
        m.put("sqlTables", tables);
        m.put("isVerifyPoint", rule);
        m.put("verifyReason", "Y".equals(rule) ? ("HTTP".equals(callKind) ? "EXT_IF" : "DML_INSERT") : null);
        m.put("verifySuggest", suggest);
        m.put("verifyConflictYn", conflict);
        m.put("aiConfidence", "HIGH");
        m.put("aiSource", source);
        m.put("aiBizTerm", term);
        m.put("aiDesc", desc);
        m.put("phaseNo", phase);
        return m;
    }

    static List<Map<String, Object>> views() {
        List<Map<String, Object>> v = new ArrayList<>();
        v.add(view(1, null, 0, "RestdeController#insert", "CONTROLLER", "DIRECT", null, null, List.of(), "N", "N", "N",
                "휴일 등록 요청", "휴일 등록 화면 요청을 받는다", "LLM", 1));
        v.add(view(2, 1, 1, "RestdeService#insert", "SERVICE", "INTERNAL", null, null, List.of(), "N", "N", "N",
                "휴일 등록", "휴일을 등록한다", "LLM", 1));
        v.add(view(3, 2, 2, "Validator#check", "COMPONENT", "INTERNAL", null, null, List.of(), "N", "N", "N",
                null, "입력값을 검증한다", "LLM", 1));
        v.add(view(4, 2, 2, "LogUtil#log", "UTIL", "INTERNAL", null, null, List.of(), "N", "N", "N",
                null, "로그를 남긴다", "RULE", 1));
        v.add(view(5, 2, 2, "RestdeMapper#insert", "MAPPER", "MAPPER", "restde.insert", "INSERT", List.of("TB_RESTDE"), "Y", "Y",
                "N", "휴일 저장", "INSERT TB_RESTDE", "LLM", 2));
        v.add(view(6, 2, 2, "RestdeMapper#select", "MAPPER", "MAPPER", "restde.select", "SELECT", List.of("TB_RESTDE"), "N",
                "REVIEW", "N", "휴일 조회", "SELECT TB_RESTDE", "LLM", 2));
        v.add(view(7, 2, 2, "CourtClient#send", "EXT_IF", "HTTP", null, null, List.of(), "Y", "N", "Y",
                "법원 통보", "법원에 휴일을 통보한다", "LLM", 2));
        v.add(view(8, 7, 3, "CourtClient#build", "COMPONENT", "INTERNAL", null, null, List.of(), "N", "N", "N",
                null, null, null, 2));
        return v;
    }

    static List<FlowPhase> aiPhases() {
        return List.of(new FlowPhase(1L, 1, "요청 접수", 1, 4, null, "LLM"), new FlowPhase(1L, 2, "휴일 등록", 5, 8, null, "LLM"));
    }

    record Raw(List<UfRow> rows, List<UfPhase> phases, Map<Integer, Integer> rawPhaseNo) {
    }

    static Raw raw(List<Map<String, Object>> views, List<FlowPhase> phases) {
        List<UfRow> rows = new ArrayList<>();
        Map<Integer, Integer> rawPhase = new HashMap<>();
        for (Map<String, Object> v : views) {
            UfRow r = DraftAssembler.rawRow(v);
            rows.add(r);
            rawPhase.put(r.getOriginSeq(), (Integer) v.get("phaseNo"));
        }
        StepPath.assign(rows);
        List<UfPhase> ph = DraftAssembler.initialPhases(rows, rawPhase, phases);
        DraftAssembler.resetOrigins(rows, null);
        return new Raw(rows, ph, rawPhase);
    }

    static Raw raw() {
        return raw(views(), aiPhases());
    }

    static UfRow row(List<UfRow> rows, int originSeq) {
        return rows.stream().filter(r -> r.getOriginSeq() == originSeq).findFirst().orElseThrow();
    }
}
