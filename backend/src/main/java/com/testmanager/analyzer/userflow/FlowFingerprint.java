package com.testmanager.analyzer.userflow;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * RAW fingerprints (step3 9.1). The structure fingerprint covers what a human decision depends on (path,
 * step type, call kind, SQL key, rule verify flag, parent relation); the AI fingerprint covers the AI
 * columns and the phase names. Both are SHA-256 over one line per step in STEP_SEQ order. STEP_SEQ itself
 * is not hashed.
 */
public final class FlowFingerprint {

    private FlowFingerprint() {
    }

    /** @param rows RAW rows in STEP_SEQ order with {@link UfRow#getStepPathHash()} assigned */
    public static String structure(List<UfRow> rows) {
        Map<Integer, String> pathBySeq = new HashMap<>();
        for (UfRow r : rows) {
            pathBySeq.put(r.getOriginSeq(), r.getStepPathHash());
        }
        StringBuilder sb = new StringBuilder();
        for (UfRow r : rows) {
            String parent = r.getOriginParentSeq() == null ? "" : pathBySeq.getOrDefault(r.getOriginParentSeq(), "?");
            sb.append(r.getStepPathHash()).append('|').append(n(r.getStepType())).append('|').append(n(r.getCallKind()))
                    .append('|').append(n(r.getSqlKey())).append('|').append(n(r.getRuleVerify())).append('|').append(parent)
                    .append('\n');
        }
        return HashUtil.sha256Hex(sb.toString());
    }

    /** @param rawPhaseNo RAW PHASE_NO by ORIGIN_SEQ (the AI value, not the user's) */
    public static String ai(List<UfRow> rows, Map<Integer, Integer> rawPhaseNo, List<UfPhase> aiPhases) {
        StringBuilder sb = new StringBuilder();
        for (UfRow r : rows) {
            sb.append(n(r.getAiBizTerm())).append('|').append(r.getAiDesc() == null ? "" : HashUtil.sha256Hex(r.getAiDesc()))
                    .append('|').append(n(r.getSuggest())).append('|').append(n(r.getConflict())).append('|')
                    .append(rawPhaseNo.get(r.getOriginSeq()) == null ? "" : rawPhaseNo.get(r.getOriginSeq())).append('\n');
        }
        sb.append("--phases\n");
        for (UfPhase p : aiPhases) {
            sb.append(p.getNo()).append('|').append(n(p.getName())).append('\n');
        }
        return HashUtil.sha256Hex(sb.toString());
    }

    private static String n(String s) {
        return s == null ? "" : s;
    }
}
