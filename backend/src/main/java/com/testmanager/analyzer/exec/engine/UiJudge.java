package com.testmanager.analyzer.exec.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Rule verdict of a VERIFY_UI step (step5 12.1 "자동 확인 규칙") from what was observed after the action: dialogs,
 * visible messages, HTTP status, whether a request left at all. A message is an error message when it matches the
 * environment's error patterns or common error words, a success message when it matches success words. HIGH verdicts
 * may be confirmed automatically; MEDIUM / UNKNOWN go to a person as a suggestion.
 */
public final class UiJudge {

    private static final Pattern ERROR_WORDS = Pattern.compile(
            "오류|에러|실패|필수|입력하(세요|십시오|여\\s*주)|선택하(세요|십시오|여\\s*주)|확인하(세요|십시오|여\\s*주)|(입력|선택|확인)해\\s*주(세요|십시오)|없습니다|않습니다|불가|잘못|초과|"
                    + "부족|중복|권한|허용되지|유효하지|error|fail|invalid|required|denied|exception", Pattern.CASE_INSENSITIVE);
    private static final Pattern SUCCESS_WORDS = Pattern.compile(
            "완료|되었습니다|됐습니다|성공|저장(했|하였)|처리(했|하였)|정상\\s*처리|success|saved|completed", Pattern.CASE_INSENSITIVE);

    /**
     * @param observed {status (Integer, null when no response), requestSent (Boolean), dialogs [{type,message}],
     *                 messages [text], loginPage (Boolean)}
     * @param expectedKind REFLECTED / NOT_REFLECTED / ERROR_LOGGED
     * @param errorPatterns environment error patterns (plain text or re:regex)
     * @return {verdict PASS|FAIL|UNKNOWN, confidence HIGH|MEDIUM|LOW, reason, errors [], successes []}
     */
    public static Map<String, Object> judge(Map<String, Object> observed, String expectedKind, List<String> errorPatterns) {
        boolean exception = "NOT_REFLECTED".equals(expectedKind) || "ERROR_LOGGED".equals(expectedKind);
        List<String> errors = new ArrayList<>();
        List<String> successes = new ArrayList<>();
        List<String> neutral = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        if (observed.get("dialogs") instanceof List<?> ds) {
            for (Object o : ds) {
                if (o instanceof Map<?, ?> d) {
                    if ("confirm".equals(d.get("type")) || "beforeunload".equals(d.get("type"))) {
                        continue; // "…하시겠습니까?" is a question, not an outcome
                    }
                    texts.add(String.valueOf(d.get("message")));
                } else if (o != null) {
                    texts.add(String.valueOf(o));
                }
            }
        }
        if (observed.get("messages") instanceof List<?> ms) {
            ms.forEach(m -> texts.add(String.valueOf(m)));
        }
        for (String t : texts) {
            if (t == null || t.isBlank()) {
                continue;
            }
            if (patternHit(t, errorPatterns) || ERROR_WORDS.matcher(t).find() && !SUCCESS_WORDS.matcher(t).find()) {
                errors.add(t);
            } else if (SUCCESS_WORDS.matcher(t).find()) {
                successes.add(t);
            } else {
                neutral.add(t);
            }
        }
        Integer status = observed.get("status") instanceof Number n ? n.intValue() : null;
        boolean sent = !Boolean.FALSE.equals(observed.get("requestSent"));
        String verdict;
        String conf;
        String reason;
        if (Boolean.TRUE.equals(observed.get("loginPage"))) {
            verdict = "UNKNOWN";
            conf = "LOW";
            reason = "로그인 화면으로 이동 — 세션·권한 확인 필요";
        } else if (exception) {
            if (!errors.isEmpty()) {
                verdict = "PASS";
                conf = "HIGH";
                reason = "오류 메시지 표시: " + quote(errors);
            } else if (!successes.isEmpty()) {
                verdict = "FAIL";
                conf = "HIGH";
                reason = "예외 기대인데 처리 완료 메시지: " + quote(successes);
            } else if (status != null && status >= 400) {
                verdict = "PASS";
                conf = "MEDIUM";
                reason = "HTTP " + status + " 오류 응답 — 화면에 오류가 안내되는지 확인";
            } else if (!sent) {
                verdict = neutral.isEmpty() ? "UNKNOWN" : "PASS";
                conf = "MEDIUM";
                reason = "요청이 전송되지 않음(화면 검증에서 막힘)" + (neutral.isEmpty() ? " — 안내 메시지 없음" : ": " + quote(neutral));
            } else if (!neutral.isEmpty()) {
                verdict = "UNKNOWN";
                conf = "LOW";
                reason = "메시지 확인 필요: " + quote(neutral);
            } else {
                verdict = "FAIL";
                conf = "HIGH";
                reason = "예외 기대인데 정상 응답" + (status == null ? "" : "(HTTP " + status + ")") + ", 오류 메시지 없음";
            }
        } else {
            if (!errors.isEmpty()) {
                verdict = "FAIL";
                conf = "HIGH";
                reason = "오류 메시지 표시: " + quote(errors);
            } else if (status != null && status >= 400) {
                verdict = "FAIL";
                conf = "HIGH";
                reason = "HTTP " + status + " 오류 응답";
            } else if (!successes.isEmpty()) {
                verdict = "PASS";
                conf = "HIGH";
                reason = "처리 완료 메시지: " + quote(successes);
            } else if (!sent) {
                verdict = "FAIL";
                conf = neutral.isEmpty() ? "MEDIUM" : "HIGH"; // the screen answered why it did not send
                reason = "요청이 전송되지 않음" + (neutral.isEmpty() ? "" : ": " + quote(neutral));
            } else {
                verdict = "PASS";
                conf = "MEDIUM";
                reason = "정상 응답" + (status == null ? "" : "(HTTP " + status + ")") + ", 오류 메시지 없음" + (neutral.isEmpty() ? "" : " · 메시지: " + quote(neutral))
                        + " — 처리 결과 안내는 화면에서 확인";
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("verdict", verdict);
        m.put("confidence", conf);
        m.put("reason", reason);
        m.put("errors", errors);
        m.put("successes", successes);
        m.put("neutral", neutral);
        m.put("source", "RULE");
        return m;
    }

    static boolean patternHit(String text, List<String> patterns) {
        if (patterns == null) {
            return false;
        }
        for (String p : patterns) {
            if (p == null || p.isBlank()) {
                continue;
            }
            if (p.startsWith("re:")) {
                try {
                    if (Pattern.compile(p.substring(3)).matcher(text).find()) {
                        return true;
                    }
                } catch (RuntimeException e) {
                    // bad pattern: ignored
                }
            } else if (text.contains(p)) {
                return true;
            }
        }
        return false;
    }

    private static String quote(List<String> l) {
        List<String> q = new ArrayList<>();
        for (String s : l.subList(0, Math.min(3, l.size()))) {
            q.add("'" + (s.length() > 80 ? s.substring(0, 80) + "…" : s) + "'");
        }
        return String.join(", ", q);
    }

    private UiJudge() {
    }
}
