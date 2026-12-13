package com.testmanager.analyzer.ai.grounding;

import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;

/**
 * A grounding ready for the prompt. {@code contentHash} ignores the snippet trimming state so the
 * cache key (13.3) does not depend on the token budget; {@code tokens} is the estimate incl. overhead.
 */
public record Grounding(Map<String, Object> json, EvidenceIds ids, boolean trimmed, int maskedCount, int tokens,
                        String contentHash, String bodyHash, Integer fromSeq, Integer toSeq) {

    public String text() {
        return JsonUtil.toJson(json);
    }
}
