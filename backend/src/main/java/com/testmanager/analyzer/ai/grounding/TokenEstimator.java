package com.testmanager.analyzer.ai.grounding;

/**
 * Approximate token count (design 6.4): non-Korean characters ÷ 3.0 plus Hangul ÷ 1.5. Real usage
 * from the engine (prompt_eval_count / usage.prompt_tokens) is logged for calibration.
 */
public final class TokenEstimator {

    private TokenEstimator() {
    }

    public static int estimate(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int hangul = 0;
        int other = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= '가' && c <= '힣') || (c >= 'ㄱ' && c <= 'ㆎ')) {
                hangul++;
            } else {
                other++;
            }
        }
        return (int) Math.ceil(other / 3.0 + hangul / 1.5);
    }

    public static int ofChars(int chars) {
        return (int) Math.ceil(chars / 3.0);
    }
}
