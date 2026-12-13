package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * Re-applies the engineer's decisions of a base state (latest confirmed snapshot or the draft) to a new
 * RAW (step3 9.4, 부록 C.2). The result is always a draft: NEW and MODIFIED steps need a decision (E5).
 */
public final class FlowRebaser {

    private FlowRebaser() {
    }

    public record Result(List<UfRow> rows, List<UfPhase> phases, Map<String, Object> report) {
    }

    /**
     * @param base     base rows in user order (excluded rows at their positions) with their RAW facts
     * @param basePh   base phases
     * @param next     new RAW rows (INITIAL values) in STEP_SEQ order
     */
    public static Result rebase(List<UfRow> base, List<UfPhase> basePh, List<UfRow> next) {
        FlowDiffer.Diff diff = FlowDiffer.match(base, next);
        Map<Integer, UfRow> nextBySeq = new HashMap<>();
        for (UfRow n : next) {
            nextBySeq.put(n.getOriginSeq(), n);
        }
        List<UfRow> rows = new ArrayList<>();
        List<Map<String, Object>> removed = new ArrayList<>();
        List<Map<String, Object>> modified = new ArrayList<>();
        List<Map<String, Object>> aiApplied = new ArrayList<>();
        List<Map<String, Object>> aiKept = new ArrayList<>();
        int verifyLost = 0;
        for (UfRow c : base) {
            Integer ns = diff.pairOf(c.getOriginSeq());
            if (ns == null) {
                boolean lost = !c.isExcluded() && "Y".equals(c.getVerify());
                if (lost) {
                    verifyLost++;
                }
                Map<String, Object> m = item(c);
                m.put("verifyLost", lost);
                removed.add(m);
                continue;
            }
            UfRow n = nextBySeq.get(ns);
            UfRow row = n.copy();
            UfRow cInit = c.copy();
            DraftAssembler.applyInitial(cInit); // what the base row started as from its own RAW
            List<String> applied = new ArrayList<>();
            List<String> kept = new ArrayList<>();

            row.setBizTerm(pick("bizTerm", c.getBizTerm(), cInit.getBizTerm(), n.getBizTerm(),
                    !Uf.same(c.getAiBizTerm(), n.getAiBizTerm()), applied, kept));
            row.setDesc(pick("desc", c.getDesc(), cInit.getDesc(), n.getDesc(),
                    !Uf.same(c.getAiDesc(), n.getAiDesc()), applied, kept));
            row.setVerify(pick("verify", c.getVerify(), cInit.getVerify(), n.getVerify(),
                    !Objects.equals(c.getSuggest(), n.getSuggest()) || !Objects.equals(c.getRuleVerify(), n.getRuleVerify()),
                    applied, kept));
            row.setVerifyNote(c.getVerifyNote());
            row.setReviewed(c.getReviewed());
            row.setPhaseNo(c.getPhaseNo());
            row.setExcluded(c.isExcluded());
            row.setExcludeReason(c.getExcludeReason());
            row.setExcludeText(c.getExcludeText());
            List<String> flags = new ArrayList<>();
            if (!applied.isEmpty()) {
                flags.add("AI");
                Map<String, Object> m = item(row);
                m.put("fields", applied);
                aiApplied.add(m);
            }
            if (!kept.isEmpty()) {
                flags.add("AI_CHANGED");
                Map<String, Object> m = item(row);
                m.put("fields", kept);
                aiKept.add(m);
            }
            if (diff.modified().contains(c.getOriginSeq())) {
                row.setReviewed("N");
                flags.add("MOD");
                Map<String, Object> m = item(row);
                m.put("baseOriginSeq", c.getOriginSeq());
                m.put("changes", FlowDiffer.changes(c, n));
                modified.add(m);
            }
            row.setFlags(flags);
            rows.add(row);
        }

        // ADDED: after the user position of the nearest earlier step of the new RAW that is already placed
        List<Map<String, Object>> added = new ArrayList<>();
        for (int idx : diff.added()) {
            UfRow row = nextBySeq.get(idx).copy();
            row.setFlags(new ArrayList<>(List.of("NEW")));
            row.setReviewed("N");
            int at = 0;
            Integer phase = null;
            for (int s = idx - 1; s >= 1; s--) {
                int pos = indexOf(rows, s);
                if (pos >= 0) {
                    at = pos + 1;
                    phase = rows.get(pos).getPhaseNo();
                    break;
                }
            }
            if (phase == null) {
                phase = rows.stream().filter(r -> !r.isExcluded() && r.getPhaseNo() != null).map(UfRow::getPhaseNo).findFirst()
                        .orElse(null);
            }
            row.setPhaseNo(phase);
            rows.add(at, row);
            Map<String, Object> m = item(row);
            m.put("verify", row.getVerify());
            added.add(m);
        }

        List<UfPhase> phases = new ArrayList<>();
        for (UfPhase p : basePh) {
            phases.add(new UfPhase(p.getNo(), p.getName(), p.getDesc(), p.getSource()));
        }
        int phasesBefore = phases.size();
        phases = DraftAssembler.normalizePhases(rows, phases);
        DraftAssembler.resetOrigins(rows, "PREV_CONFIRMED");

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("added", added);
        report.put("removed", removed);
        report.put("modified", modified);
        report.put("aiApplied", aiApplied);
        report.put("aiChanged", aiKept);
        report.put("verifyLost", verifyLost);
        report.put("phasesRemoved", Math.max(0, phasesBefore - phases.size()));
        report.put("unchanged", diff.isEmpty() && aiApplied.isEmpty() && aiKept.isEmpty());
        return new Result(rows, phases, report);
    }

    /**
     * Base value kept when the user changed it or the AI value did not change; otherwise the new INITIAL
     * value (AI applied). A user value kept over a changed AI value is reported as "AI changed".
     */
    private static String pick(String field, String baseValue, String baseInitial, String newInitial, boolean aiChanged,
                               List<String> applied, List<String> kept) {
        boolean userChanged = !Uf.same(baseValue, baseInitial);
        if (!aiChanged) {
            return baseValue;
        }
        if (userChanged) {
            kept.add(field);
            return baseValue;
        }
        if (!Uf.same(baseValue, newInitial)) {
            applied.add(field);
        }
        return newInitial;
    }

    private static int indexOf(List<UfRow> rows, int originSeq) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getOriginSeq() == originSeq) {
                return i;
            }
        }
        return -1;
    }

    private static Map<String, Object> item(UfRow r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("originSeq", r.getOriginSeq());
        m.put("stepName", r.getStepName());
        m.put("stepType", r.getStepType());
        m.put("ruleVerify", r.getRuleVerify());
        return m;
    }
}
