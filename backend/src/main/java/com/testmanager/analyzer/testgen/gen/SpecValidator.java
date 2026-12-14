package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.data.InputAssembler;
import com.testmanager.analyzer.testgen.data.ParamSchema;

/**
 * Spec validation before save / confirm (step4 10.4). Generation stores DRAFT even with errors; confirm
 * requires no error. The UI only displays; the server decides.
 */
public final class SpecValidator {

    private static final Pattern BIND = Pattern.compile("(?<![:\\w]):([A-Za-z][A-Za-z0-9_]*)");

    /** One finding; {@code ref} locates it (tcId / stepSeq / querySeq). */
    public record Finding(String code, String message, String tcId, Integer stepSeq, Integer querySeq) {
        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", code);
            m.put("message", message);
            if (tcId != null) {
                m.put("tcId", tcId);
            }
            if (stepSeq != null) {
                m.put("stepSeq", stepSeq);
            }
            if (querySeq != null) {
                m.put("querySeq", querySeq);
            }
            return m;
        }
    }

    public record Report(List<Finding> errors, List<Finding> warnings) {
        public boolean ok() {
            return errors.isEmpty();
        }

        public Map<String, Object> toMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("errors", errors.stream().map(Finding::toMap).toList());
            m.put("warnings", warnings.stream().map(Finding::toMap).toList());
            m.put("errorCount", errors.size());
            m.put("warningCount", warnings.size());
            return m;
        }
    }

    private SpecValidator() {
    }

    public static Report validate(Spec.Scenario s) {
        List<Finding> e = new ArrayList<>();
        List<Finding> w = new ArrayList<>();
        List<Spec.Case> live = s.getCases().stream().filter(c -> !"RETIRED".equals(c.getStatus())).toList();
        // E1
        if (live.isEmpty()) {
            e.add(new Finding("E1", "TC가 없음", null, null, null));
        } else if (live.stream().noneMatch(c -> CaseCandidateDeriver.NORMAL.equals(c.getTcType()))) {
            e.add(new Finding("E1", "정상(NORMAL) TC가 없음", null, null, null));
        }
        // E2
        Set<String> ids = new HashSet<>();
        Pattern tcId = Pattern.compile("^" + Pattern.quote(s.getBizCode() + "_" + s.getScenarioId()) + "_CASE_\\d{2,}$");
        for (Spec.Case c : live) {
            if (c.getTcId() == null || !tcId.matcher(c.getTcId()).matches()) {
                e.add(new Finding("E2", "TC ID 형식 오류: " + c.getTcId(), c.getTcId(), null, null));
            }
            if (!ids.add(String.valueOf(c.getTcId()))) {
                e.add(new Finding("E2", "TC ID 중복: " + c.getTcId(), c.getTcId(), null, null));
            }
            for (int i = 0; i < c.getSteps().size(); i++) {
                if (c.getSteps().get(i).getStepSeq() != i + 1) {
                    e.add(new Finding("E2", "절차 단계 순번이 1..n 연속이 아님", c.getTcId(), c.getSteps().get(i).getStepSeq(), null));
                    break;
                }
            }
        }
        Set<String> testers = new LinkedHashSet<>();
        for (Spec.Case c : live) {
            Set<String> allowed = allowedViolations(c);
            boolean userException = CaseCandidateDeriver.EXCEPTION.equals(c.getTcType()) && c.getTcKey() != null
                    && c.getTcKey().startsWith("U:");
            for (Spec.Step st : c.getSteps()) {
                // E3
                if (st.getInput() != null && st.getParamSchema() != null && !userException) {
                    ParamSchema ps = ParamSchema.fromJson(st.getParamSchema());
                    Map<String, Object> flat = InputAssembler.flatten(st.getInput());
                    for (String err : InputAssembler.validate(ps, flat, allowed)) {
                        e.add(new Finding("E3", "입력 파라미터 오류 — " + err, c.getTcId(), st.getStepSeq(), null));
                    }
                    // W3: input keys without screen binding (UI)
                    if ("UI_INPUT".equals(st.getActionKind()) && st.getUiBinding() != null && !st.getUiBinding().isEmpty()) {
                        List<String> unbound = flat.keySet().stream().filter(k -> !st.getUiBinding().containsKey(k)).toList();
                        if (!unbound.isEmpty() && CaseCandidateDeriver.NORMAL.equals(c.getTcType())) {
                            w.add(new Finding("W3", "화면 바인딩 없는 입력 키: " + String.join(", ", unbound), c.getTcId(), st.getStepSeq(), null));
                        }
                    }
                }
                // E4 / W2 / W4
                if (("VERIFY_DB".equals(st.getActionKind()) || "VERIFY_EXT".equals(st.getActionKind())) && st.getQueries().isEmpty()) {
                    w.add(new Finding("W2", "검증 포인트에 검증 쿼리·방안이 없음 (" + st.getActionDesc() + ")", c.getTcId(), st.getStepSeq(), null));
                }
                for (Spec.Query q : st.getQueries()) {
                    if (!"SQL".equals(q.getVerifyKind())) {
                        continue;
                    }
                    if (!"OK".equals(q.getGuardStatus())) {
                        e.add(new Finding("E4", "검증 쿼리 안전 검사 위반: " + guardText(q), c.getTcId(), st.getStepSeq(), q.getQuerySeq()));
                    }
                    Set<String> missing = undefinedBinds(q);
                    if (!missing.isEmpty()) {
                        e.add(new Finding("E4", "정의되지 않은 바인드: " + String.join(", ", missing), c.getTcId(), st.getStepSeq(), q.getQuerySeq()));
                    }
                    if ("LOW".equals(q.getConfidence()) || "AI".equals(q.getSqlSource()) || q.getOrigin().get("warning") != null
                            || q.getOrigin().get("review") != null) {
                        String why = q.getOrigin().get("review") != null ? String.valueOf(q.getOrigin().get("review"))
                                : q.getOrigin().get("warning") != null ? String.valueOf(q.getOrigin().get("warning"))
                                : "AI".equals(q.getSqlSource()) ? "AI 보조 SQL" : "키 신뢰도 낮음";
                        w.add(new Finding("W4", "검증 쿼리 보완 필요: " + why, c.getTcId(), st.getStepSeq(), q.getQuerySeq()));
                    }
                }
            }
            // E5
            if ("UI".equals(c.getExecChannel()) && (c.getMenuId() == null || c.getMenuId().isBlank())) {
                e.add(new Finding("E5", "UI 실행 TC에 메뉴 없음", c.getTcId(), null, null));
            }
            if (c.getTesterId() == null || c.getReviewerId() == null) {
                testers.add(c.getTcId());
            }
        }
        // W1
        Object biz = s.getOrigin().get("bizCodeSource");
        if ("INFERRED".equals(biz) || "FALLBACK".equals(biz)) {
            w.add(new Finding("W1", "업무명 코드 " + s.getBizCode() + "는 " + ("FALLBACK".equals(biz) ? "대체값" : "기본 추론값") + " — 규칙 등록 권장",
                    null, null, null));
        }
        // W2 / W3 / W6 / W8 (no target data preparation) from generation
        if (s.getOrigin().get("genWarnings") instanceof List<?> gl) {
            for (Object o : gl) {
                String t = String.valueOf(o);
                int colon = t.indexOf(':');
                String code = colon > 0 ? t.substring(0, colon) : "W4";
                // W2 of a single verify point is checked per step above; the flow-level W2 (scope, planner) is shown as is
                boolean flowW2 = "W2".equals(code) && !t.startsWith("W2:검증 포인트 S");
                if (code.matches("W[368]") || flowW2) {
                    w.add(new Finding(code, colon > 0 ? t.substring(colon + 1) : t, null, null, null));
                }
            }
        }
        // W5
        if (!testers.isEmpty()) {
            w.add(new Finding("W5", "테스터·검수자 미지정 TC " + testers.size() + "건", null, null, null));
        }
        // W7
        if ("Y".equals(s.getStaleYn())) {
            w.add(new Finding("W7", "이전 흐름 버전(v" + s.getFlowVersionNo() + ") 기준 명세 — 확정 흐름이 갱신됨", null, null, null));
        }
        return new Report(e, w);
    }

    /** Paths an EXCEPTION / BOUNDARY case may violate: the E:/B: key's path. */
    static Set<String> allowedViolations(Spec.Case c) {
        Set<String> out = new HashSet<>();
        String k = c.getTcKey();
        if (k != null && (k.startsWith("E:") || k.startsWith("B:"))) {
            String body = k.substring(2);
            int colon = body.lastIndexOf(':');
            out.add(colon > 0 ? body.substring(0, colon) : body);
        }
        return out;
    }

    static Set<String> undefinedBinds(Spec.Query q) {
        Set<String> out = new LinkedHashSet<>();
        if (q.getVerifySql() == null) {
            return out;
        }
        String bare = q.getVerifySql().replaceAll("'(?:[^']|'')*'", "''");
        Matcher m = BIND.matcher(bare);
        while (m.find()) {
            if (q.getBind() == null || !q.getBind().containsKey(m.group(1))) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    private static String guardText(Spec.Query q) {
        if (q.getGuard() == null || q.getGuard().isEmpty()) {
            return String.valueOf(q.getGuardStatus());
        }
        List<String> l = new ArrayList<>();
        for (Map<String, Object> v : q.getGuard()) {
            l.add(String.valueOf(v.get("code")));
        }
        return String.join(", ", l);
    }
}
