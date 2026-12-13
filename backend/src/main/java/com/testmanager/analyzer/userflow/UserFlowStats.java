package com.testmanager.analyzer.userflow;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.userflow.model.UfRow;

/** Confirm metrics stored in TB_USER_FLOW.STATS_JSON (step3 15.1). */
public final class UserFlowStats {

    private UserFlowStats() {
    }

    public static Map<String, Object> compute(List<UfRow> rows, LocalDateTime draftCreatedAt, LocalDateTime confirmedAt) {
        int included = 0;
        int termEdited = 0;
        int descEdited = 0;
        int aiTermSteps = 0;
        int aiDescSteps = 0;
        int verifyAgree = 0;
        int ruleOverride = 0;
        int reviewTotal = 0;
        int reviewY = 0;
        int reviewN = 0;
        int reviewExcluded = 0;
        int verifyPoints = 0;
        for (UfRow r : rows) {
            UfRow.Origin o = r.getOrigin();
            boolean ai = "AI".equals(o.getSource());
            String finalVerify = r.isExcluded() ? "N" : r.getVerify();
            if (finalVerify.equals(o.getVerify())) {
                verifyAgree++;
            }
            if ("Y".equals(r.getRuleVerify()) && (r.isExcluded() || "N".equals(r.getVerify()))) {
                ruleOverride++;
            }
            if (r.needsReview()) {
                reviewTotal++;
                if (r.isExcluded()) {
                    reviewExcluded++;
                } else if ("Y".equals(r.getVerify())) {
                    reviewY++;
                } else {
                    reviewN++;
                }
            }
            if (r.isExcluded()) {
                continue;
            }
            included++;
            if ("Y".equals(r.getVerify())) {
                verifyPoints++;
            }
            if (ai && o.getBizTerm() != null) {
                aiTermSteps++;
                if (!Uf.same(r.getBizTerm(), o.getBizTerm())) {
                    termEdited++;
                }
            }
            if (ai) {
                aiDescSteps++;
                if (!Uf.same(r.getDesc(), o.getDesc())) {
                    descEdited++;
                }
            }
        }
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("steps", rows.size());
        s.put("included", included);
        s.put("excluded", rows.size() - included);
        s.put("moved", EditLogBuilder.moved(rows).size());
        s.put("termEdited", termEdited);
        s.put("descEdited", descEdited);
        s.put("aiTermSteps", aiTermSteps);
        s.put("aiDescSteps", aiDescSteps);
        s.put("aiDescAcceptance", aiDescSteps == 0 ? null : round(1.0 - (double) descEdited / aiDescSteps));
        s.put("verifyPoints", verifyPoints);
        s.put("verifyAgree", rows.isEmpty() ? null : round((double) verifyAgree / rows.size()));
        s.put("ruleOverride", ruleOverride);
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("total", reviewTotal);
        review.put("verifyY", reviewY);
        review.put("verifyN", reviewN);
        review.put("excluded", reviewExcluded);
        s.put("reviewResolved", review);
        s.put("editSeconds", draftCreatedAt == null || confirmedAt == null ? null
                : Math.max(0, Duration.between(draftCreatedAt, confirmedAt).toSeconds()));
        return s;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
