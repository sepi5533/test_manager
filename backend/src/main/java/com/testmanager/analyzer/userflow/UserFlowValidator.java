package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.userflow.model.Issue;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.model.ValidationResult;

/**
 * Server validation (step3 8.4). Errors E1~E6 block confirm, warnings W1~W4 need acknowledgement. E7
 * (base RAW changed) and E8 (lock / LOCK_VERSION) are checked by the service and returned as HITL-004 and
 * HITL-002/003. The same rule table is implemented in frontend/js/flow-model.js ({@code validate}).
 *
 * <p>Draft save ({@link Mode#DRAFT}) blocks only on format errors (E2, E3 lengths and control
 * characters); everything else, including a missing description, comes back as a warning so an
 * unfinished state can be saved (8.2).
 */
public final class UserFlowValidator {

    public enum Mode { DRAFT, CONFIRM }

    public static final Set<String> REASON_CODES = Set.of("LOG", "UTIL", "DUP", "TECH", "OTHER");

    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}&&[^\\t\\n\\r]]");

    public record Options(boolean conflictMustResolve, boolean requireReasonOnRuleOverride, int maxPhases) {
        public static Options defaults() {
            return new Options(true, true, 30);
        }
    }

    /**
     * A step worth a verification point: a data change (INSERT / UPDATE / DELETE / MERGE SQL), an external call (HTTP, MQ),
     * or one the rules marked. Same rule as flow-model.js verifiable().
     */
    static boolean verifiable(UfRow r) {
        String sql = r.getSqlType() == null ? "" : r.getSqlType().toUpperCase(java.util.Locale.ROOT);
        return r.getSqlKey() != null && sql.matches("INSERT|UPDATE|DELETE|MERGE")
                || com.testmanager.analyzer.model.CallKind.isExternalInterface(r.getCallKind())
                || com.testmanager.analyzer.model.CallKind.isExternalInterface(r.getStepType())
                || "Y".equals(r.getRuleVerify());
    }

    private UserFlowValidator() {
    }

    /**
     * @param rows       editor rows in user order, excluded rows included
     * @param baseOrigin ORIGIN_SEQ set of the base RAW (E2 exact partition)
     */
    public static ValidationResult validate(List<UfRow> rows, List<UfPhase> phases, String title, Set<Integer> baseOrigin,
                                            Options opt, Mode mode) {
        List<Issue> errors = new ArrayList<>();
        List<Issue> warnings = new ArrayList<>();
        List<Issue> business = new ArrayList<>();

        // ---------------------------------------------------------------- E2 partition
        Set<Integer> seen = new HashSet<>();
        for (UfRow r : rows) {
            if (!seen.add(r.getOriginSeq())) {
                errors.add(Issue.of("E2", r.getOriginSeq(), null, "원본 순서가 중복됨"));
            } else if (baseOrigin != null && !baseOrigin.contains(r.getOriginSeq())) {
                errors.add(Issue.of("E2", r.getOriginSeq(), null, "기준 RAW에 없는 단계"));
            }
        }
        if (baseOrigin != null) {
            for (Integer o : baseOrigin) {
                if (!seen.contains(o)) {
                    errors.add(Issue.of("E2", o, null, "기준 RAW 단계가 편집 상태에 없음 (새로고침 후 재시도)"));
                }
            }
        }

        // ---------------------------------------------------------------- E3 format
        List<UfRow> included = new ArrayList<>();
        for (UfRow r : rows) {
            if (!r.isExcluded()) {
                included.add(r);
            }
            length(errors, r, "bizTerm", r.getBizTerm(), 100);
            length(errors, r, "desc", r.getDesc(), 1000);
            length(errors, r, "verifyNote", r.getVerifyNote(), 400);
            length(errors, r, "excludeText", r.getExcludeText(), 400);
            if (!r.isExcluded() && Uf.norm(r.getDesc()) == null) {
                (mode == Mode.DRAFT ? business : errors).add(Issue.of("E3", r.getOriginSeq(), "desc", "설명은 필수"));
            }
            if (r.isExcluded() && (r.getExcludeReason() == null || !REASON_CODES.contains(r.getExcludeReason()))) {
                errors.add(Issue.of("E3", r.getOriginSeq(), "excludeReason", "제외 사유 코드가 필요함 (LOG·UTIL·DUP·TECH·OTHER)"));
            }
            if (!"Y".equals(r.getVerify()) && !"N".equals(r.getVerify())) {
                errors.add(Issue.of("E3", r.getOriginSeq(), "verify", "검증 값은 Y 또는 N"));
            }
        }
        if (title != null) {
            String t = title.strip();
            if (t.length() > 200) {
                errors.add(Issue.of("E3", null, "title", "흐름 제목은 200자 이하"));
            }
            if (CONTROL.matcher(t).find()) {
                errors.add(Issue.of("E3", null, "title", "흐름 제목에 제어 문자가 있음"));
            }
        }
        for (UfPhase p : phases) {
            String n = Uf.norm(p.getName());
            if (n == null || n.length() > 60 || CONTROL.matcher(n).find()) {
                errors.add(Issue.of("E3", null, "phase", "구간 " + p.getNo() + " 이름은 필수·60자 이하"));
            }
            if (p.getDesc() != null && (p.getDesc().length() > 400 || CONTROL.matcher(p.getDesc()).find())) {
                errors.add(Issue.of("E3", null, "phase", "구간 " + p.getNo() + " 설명은 400자 이하"));
            }
        }

        // ---------------------------------------------------------------- E1 included steps, entry
        if (included.isEmpty()) {
            business.add(Issue.of("E1", null, null, "포함 단계가 하나 이상 필요함"));
        }
        int entry = baseOrigin == null || baseOrigin.isEmpty() ? 1 : baseOrigin.stream().mapToInt(Integer::intValue).min().getAsInt();
        for (UfRow r : rows) {
            if (r.getOriginSeq() == entry && r.isExcluded()) {
                business.add(Issue.of("E1", r.getOriginSeq(), "excluded", "진입 단계는 제외할 수 없음"));
            }
        }

        // ---------------------------------------------------------------- E4 phases
        phases(business, included, phases, opt.maxPhases());

        // ---------------------------------------------------------------- E5 review, E6 rule override
        for (UfRow r : rows) {
            if (opt.conflictMustResolve() && !r.isExcluded() && r.needsReview() && !"Y".equals(r.getReviewed())) {
                business.add(Issue.of("E5", r.getOriginSeq(), "reviewed", "검토 필요 단계의 판단이 없음" + reviewWhy(r)));
            }
            if (opt.requireReasonOnRuleOverride() && "Y".equals(r.getRuleVerify())) {
                String why = r.getVerifyReason() == null ? "" : "(" + r.getVerifyReason() + ")";
                if (!r.isExcluded() && "N".equals(r.getVerify()) && Uf.norm(r.getVerifyNote()) == null) {
                    business.add(Issue.of("E6", r.getOriginSeq(), "verifyNote", "규칙 검증 대상" + why + "을 해제하려면 사유가 필요함"));
                }
                if (r.isExcluded() && (r.getExcludeReason() == null || Uf.norm(r.getExcludeText()) == null)) {
                    business.add(Issue.of("E6", r.getOriginSeq(), "excludeText", "규칙 검증 대상" + why + "을 제외하려면 사유 문구가 필요함"));
                }
            }
        }

        // ---------------------------------------------------------------- warnings
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < included.size(); i++) {
            pos.put(included.get(i).getOriginSeq(), i);
        }
        Map<Integer, UfRow> byOrigin = new HashMap<>();
        for (UfRow r : rows) {
            byOrigin.put(r.getOriginSeq(), r);
        }
        for (int i = 0; i < included.size(); i++) {
            Integer p = included.get(i).getOriginParentSeq();
            while (p != null && !pos.containsKey(p)) {
                UfRow up = byOrigin.get(p);
                p = up == null ? null : up.getOriginParentSeq();
            }
            if (p != null && pos.get(p) > i) {
                warnings.add(Issue.of("W1", included.get(i).getOriginSeq(), null, "하위 단계가 상위 단계보다 앞에 있음"));
            }
        }
        // W2 only when there is something to verify: a flow that only reads or opens a screen has no DB change to check
        List<UfRow> candidates = included.stream().filter(UserFlowValidator::verifiable).toList();
        if (!candidates.isEmpty() && included.stream().noneMatch(r -> "Y".equals(r.getVerify()))) {
            List<String> seqs = candidates.stream().limit(5).map(r -> String.valueOf(r.getOriginSeq())).toList();
            warnings.add(Issue.of("W2", null, null, "DB 변경·대외 연계 단계 " + candidates.size() + "개(원 " + String.join(", ", seqs)
                    + (candidates.size() > 5 ? " 외" : "") + ")에 검증 포인트가 없음 — 4단계는 이 단계들을 검증 대상으로 자동 사용"));
        }
        for (UfRow r : included) {
            if ("LOW".equalsIgnoreCase(r.getConfidence()) && Uf.same(r.getDesc(), r.getAiDesc())) {
                warnings.add(Issue.of("W3", r.getOriginSeq(), "desc", "AI 신뢰도 낮은 단계의 설명을 검토하지 않음"));
            }
        }
        int excluded = rows.size() - included.size();
        if (!rows.isEmpty() && excluded * 2 > rows.size()) {
            warnings.add(Issue.of("W4", null, null, "제외 비율이 50%를 넘음 (" + excluded + "/" + rows.size() + ")"));
        }
        for (UfRow r : rows) {
            if (r.isExcluded() && r.isDbOrExt()) {
                warnings.add(Issue.of("W4", r.getOriginSeq(), "excluded", "DB·외부 연계 단계를 제외함"));
            }
        }

        if (mode == Mode.DRAFT) {
            List<Issue> w = new ArrayList<>(business);
            w.addAll(warnings);
            return new ValidationResult(errors, w);
        }
        errors.addAll(business);
        return new ValidationResult(errors, warnings);
    }

    private static String reviewWhy(UfRow r) {
        if (r.getFlags().contains("NEW")) {
            return " (재기준화 신규 단계)";
        }
        if (r.getFlags().contains("MOD")) {
            return " (재기준화 변경 단계)";
        }
        if ("Y".equals(r.getConflict())) {
            return " (규칙 " + r.getRuleVerify() + " · AI 충돌)";
        }
        return " (AI 제안 REVIEW)";
    }

    private static void length(List<Issue> errors, UfRow r, String field, String value, int max) {
        if (value == null) {
            return;
        }
        if (value.length() > max) {
            errors.add(Issue.of("E3", r.getOriginSeq(), field, field + " 은(는) " + max + "자 이하"));
        }
        if (CONTROL.matcher(value).find()) {
            errors.add(Issue.of("E3", r.getOriginSeq(), field, field + " 에 제어 문자가 있음"));
        }
    }

    private static void phases(List<Issue> out, List<UfRow> included, List<UfPhase> phases, int maxPhases) {
        long with = included.stream().filter(r -> r.getPhaseNo() != null).count();
        if (with != 0 && with != included.size()) {
            for (UfRow r : included) {
                if (r.getPhaseNo() == null) {
                    out.add(Issue.of("E4", r.getOriginSeq(), "phaseNo", "구간이 지정되지 않은 단계"));
                }
            }
            return;
        }
        if (with == 0) {
            return;
        }
        Set<Integer> known = new HashSet<>();
        for (UfPhase p : phases) {
            known.add(p.getNo());
        }
        List<Integer> order = new ArrayList<>();
        Set<Integer> closed = new HashSet<>();
        Integer prev = null;
        for (UfRow r : included) {
            Integer no = r.getPhaseNo();
            if (!known.contains(no)) {
                out.add(Issue.of("E4", r.getOriginSeq(), "phaseNo", "없는 구간 번호 " + no));
                return;
            }
            if (!no.equals(prev)) {
                if (closed.contains(no)) {
                    out.add(Issue.of("E4", r.getOriginSeq(), "phaseNo", "구간 " + no + " 이(가) 연속 범위가 아님"));
                    return;
                }
                if (prev != null) {
                    closed.add(prev);
                }
                order.add(no);
                prev = no;
            }
        }
        if (order.size() > maxPhases) {
            out.add(Issue.of("E4", null, "phase", "구간 수는 " + maxPhases + "개 이하"));
        }
        for (int i = 0; i < order.size(); i++) {
            if (order.get(i) != i + 1) {
                out.add(Issue.of("E4", null, "phase", "구간 번호는 순서대로 1.." + order.size() + " 이어야 함"));
                return;
            }
        }
    }
}
