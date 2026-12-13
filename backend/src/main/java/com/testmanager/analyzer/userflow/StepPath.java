package com.testmanager.analyzer.userflow;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * Step path hash (step3 9.3): {@code path = parentPath + "/" + STEP_KEY + "#" + k}, where k counts the
 * earlier siblings under the same parent with the same key. The parent's hash stands in for the parent
 * path so deep flows do not build long strings. The hash is the first 32 hex chars of SHA-256. STEP_SEQ
 * is not part of the path, so a step inserted earlier in the flow does not shift the others.
 *
 * <p>Implementation difference from the design: the hash is computed when a flow is read and is not
 * stored in RAW_METHOD_MATRIX (RAW stays untouched by step 3).
 */
public final class StepPath {

    private StepPath() {
    }

    /** Fills {@link UfRow#setStepPathHash} for rows in STEP_SEQ order (parents before children). */
    public static void assign(List<UfRow> rows) {
        Map<Integer, String> hashBySeq = new HashMap<>();
        Map<String, Integer> occurrence = new HashMap<>();
        for (UfRow r : rows) {
            String parentHash = r.getOriginParentSeq() == null ? "" : hashBySeq.getOrDefault(r.getOriginParentSeq(), "?");
            String key = key(r);
            int k = occurrence.merge(parentHash + "\u0000" + key, 1, Integer::sum) - 1;
            String hash = hash(parentHash, key, k);
            r.setStepPathHash(hash);
            hashBySeq.put(r.getOriginSeq(), hash);
        }
    }

    static String key(UfRow r) {
        if (r.getStepKey() != null && !r.getStepKey().isBlank()) {
            return r.getStepKey();
        }
        return r.getStepName() == null ? "?" : r.getStepName();
    }

    static String hash(String parentHash, String key, int k) {
        return HashUtil.sha256Hex(parentHash + "/" + key + "#" + k).substring(0, 32);
    }
}
