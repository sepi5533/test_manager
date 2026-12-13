package com.testmanager.analyzer.ai.verify;

import java.util.Set;

/**
 * Rule verdict × AI verdict → initial HITL suggestion (design 9.2). The rule columns are never
 * changed; the result goes to VERIFY_SUGGEST and VERIFY_CONFLICT_YN.
 *
 * <p>Refinement found while implementing: an AI "Y" on a step whose own rule flag is "N" is not raised
 * to REVIEW when a direct child step already carries a fact-based rule flag (the SQL write or the
 * external call is the child step itself). Without this, every service method above a flagged mapper
 * step would be marked for review.
 */
public final class VerifyPointMerger {

    public enum Suggest {
        Y, N, REVIEW
    }

    public record Merged(Suggest suggest, boolean conflict) {
    }

    /** Rule reasons backed by facts (SQL statement type, external call); the rest are name guesses. */
    private static final Set<String> WEAK = Set.of("DML_JDBC", "DML_NAME");

    private VerifyPointMerger() {
    }

    public static boolean strong(String reason) {
        return reason != null && !WEAK.contains(reason);
    }

    /**
     * @param ruleVerify     IS_VERIFY_POINT of the step
     * @param ruleReason     VERIFY_REASON of the step
     * @param aiVerify       "Y", "N" or null (no AI result)
     * @param aiGrounded     the AI answer kept at least one valid evidence id
     * @param aiConfidence   HIGH / MEDIUM / LOW
     * @param coveredByChild a direct child step has a fact-based rule flag
     */
    public static Merged merge(boolean ruleVerify, String ruleReason, String aiVerify, boolean aiGrounded,
                               String aiConfidence, boolean coveredByChild) {
        if (aiVerify == null) {
            return new Merged(ruleVerify ? Suggest.Y : Suggest.N, false);
        }
        boolean ai = "Y".equals(aiVerify);
        if (ruleVerify) {
            if (strong(ruleReason)) {
                return new Merged(Suggest.Y, !ai);
            }
            return ai ? new Merged(Suggest.Y, false) : new Merged(Suggest.REVIEW, true);
        }
        if (!ai) {
            return new Merged(Suggest.N, false);
        }
        boolean credible = aiGrounded && ("HIGH".equals(aiConfidence) || "MEDIUM".equals(aiConfidence));
        if (!credible || coveredByChild) {
            return new Merged(Suggest.N, false);
        }
        return new Merged(Suggest.REVIEW, true);
    }
}
