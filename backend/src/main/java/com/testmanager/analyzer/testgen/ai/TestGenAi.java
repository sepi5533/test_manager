package com.testmanager.analyzer.testgen.ai;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.ai.validate.SchemaValidator;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.ai.TestGenPrompts.Pass;

/**
 * LLM access of one generation job (step4 10.2): cache (SHA-256 of prompt version + hash + model +
 * input), structured output with schema retry, TB_AI_CALL_LOG per attempt, and a failure-rate cut-off
 * after which the rest of the job runs in rule mode. Never throws: a failed call returns an outcome
 * without answer and the caller falls back to the rule result.
 */
public class TestGenAi {

    /** Persistence of cache / call log (TestSpecMapper in production, a map in tests). */
    public interface Store {
        String findCache(String key);

        void putCache(String key, Pass pass, String promptVer, String model, String json);

        void log(Map<String, Object> row);
    }

    /** Result of one pass call; {@code answer == null} means use the rule result ({@code error} says why). */
    public record Outcome(Map<String, Object> answer, String source, String error, String model) {
        public boolean ok() {
            return answer != null;
        }
    }

    private static final int MIN_CALLS_FOR_RATE = 5;
    private final AnalyzerProperties.Ai ai;
    private final AnalyzerProperties.Testgen tg;
    private final TestGenPrompts prompts;
    private final LlmCaller caller;
    private final Store store;
    private long logRunId;
    private Long logFlowId;
    private int calls;
    private int failures;
    private final Map<Pass, int[]> stats = new LinkedHashMap<>();

    /** @param caller null when AI is off */
    public TestGenAi(AnalyzerProperties props, TestGenPrompts prompts, LlmCaller caller, Store store) {
        this(props.getAi(), props.getTestgen(), prompts, caller, store);
    }

    /** @param ai engine configuration of this job (analyzer.ai, or {@link AnalyzerProperties.Ai#forClaude()}) */
    public TestGenAi(AnalyzerProperties.Ai ai, AnalyzerProperties.Testgen tg, TestGenPrompts prompts, LlmCaller caller, Store store) {
        this.ai = ai;
        this.tg = tg;
        this.prompts = prompts;
        this.caller = caller;
        this.store = store;
        for (Pass p : Pass.values()) {
            stats.put(p, new int[4]); // calls, llm ok, cache hit, fallback
        }
    }

    /** TB_AI_CALL_LOG.RUN_ID has an FK to the analysis RUN: rows are logged under the flow's base RUN. */
    public void context(long baseRunId, Long baseFlowId) {
        this.logRunId = baseRunId;
        this.logFlowId = baseFlowId;
    }

    public boolean enabled() {
        return caller != null && !caller.isOpen() && !degraded();
    }

    /** Failure rate above analyzer.ai.max-failure-rate: the rest of the job runs in rule mode. */
    public boolean degraded() {
        return calls >= MIN_CALLS_FOR_RATE && (double) failures / calls > ai.getMaxFailureRate();
    }

    public String promptVersion() {
        return prompts.version();
    }

    /** Output schema of the pass in this job's prompt set. */
    public Map<String, Object> schema(Pass pass) {
        return prompts.schemas().get(pass);
    }

    public String model(Pass pass) {
        return ai.profile(profile(pass)).getModel();
    }

    private String profile(Pass pass) {
        return switch (pass) {
            case T1 -> tg.getCaseProfile();
            case T2 -> tg.getDataProfile();
            case T3 -> tg.getSqlProfile();
        };
    }

    private int maxTokens(Pass pass) {
        return switch (pass) {
            case T1 -> tg.getCaseMaxTokens();
            case T2 -> tg.getDataMaxTokens();
            case T3 -> tg.getSqlMaxTokens();
        };
    }

    /**
     * @param schema  output schema (null: the prompt set's schema of the pass)
     * @param check   semantic check of a schema-valid answer; returns problems (empty = accept)
     */
    public Outcome call(Pass pass, Map<String, Object> facts, Map<String, Object> schema,
                        Function<Map<String, Object>, List<String>> check) {
        int[] st = stats.get(pass);
        st[0]++;
        if (!enabled()) {
            st[3]++;
            return new Outcome(null, null, caller == null ? "AI_OFF" : "AI_DEGRADED", null);
        }
        Map<String, Object> sc = schema != null ? schema : prompts.schemas().get(pass);
        AnalyzerProperties.Profile p = ai.profile(profile(pass));
        String factsJson = JsonUtil.toJson(facts);
        String key = HashUtil.sha256Hex(prompts.version() + "|" + prompts.hash() + "|" + p.getModel() + "|" + pass + "|"
                + JsonUtil.toJson(sc) + "|" + factsJson);
        if (ai.getCache().isEnabled()) {
            String hit = store.findCache(key);
            if (hit != null) {
                Map<String, Object> a = parse(hit);
                if (a != null && SchemaValidator.validate(a, sc).isEmpty() && check.apply(a).isEmpty()) {
                    st[2]++;
                    return new Outcome(a, "CACHE", null, p.getModel());
                }
            }
        }
        calls++;
        List<LlmRequest.Message> messages = new ArrayList<>(prompts.messages(pass, factsJson));
        LlmRequest req = new LlmRequest(p.getModel(), messages, sc, "testgen_" + pass.file, prompts.temperature(), ai.getSeed(),
                p.getNumCtx(), maxTokens(pass), Duration.ofSeconds(tg.getTimeoutSeconds()));
        String lastError = null;
        int rounds = 1 + Math.max(0, ai.getSchemaRetry());
        for (int round = 0; round < rounds; round++) {
            LlmResponse res;
            final int r = round;
            try {
                res = caller.call(req, (attempt, response, error, latency) -> log(pass, r * 10 + attempt, p.getModel(), response, error,
                        latency));
            } catch (LlmException e) {
                lastError = e.code().code() + ": " + e.getMessage();
                break;
            }
            if (res.truncated()) {
                lastError = "AI-002: 출력 토큰 한도에서 잘림";
            } else {
                Map<String, Object> a = parse(res.content());
                List<String> problems = new ArrayList<>();
                if (a == null) {
                    problems.add("JSON 파싱 실패");
                } else {
                    SchemaValidator.validate(a, sc).forEach(err -> problems.add(err.toString()));
                    if (problems.isEmpty()) {
                        problems.addAll(check.apply(a));
                    }
                }
                if (problems.isEmpty()) {
                    if (ai.getCache().isEnabled()) {
                        store.putCache(key, pass, prompts.version(), p.getModel(), JsonUtil.toJson(a));
                    }
                    st[1]++;
                    return new Outcome(a, "LLM", null, p.getModel());
                }
                lastError = "AI-002: " + String.join("; ", problems.subList(0, Math.min(5, problems.size())));
                messages.add(LlmRequest.Message.assistant(res.content() == null ? "" : cut(res.content(), 4000)));
                messages.add(LlmRequest.Message.user("응답이 규칙을 어겼다: " + String.join("; ", problems.subList(0, Math.min(5, problems.size())))
                        + ". 같은 입력으로 규칙을 지킨 JSON만 다시 출력하라."));
            }
            req = req.withMessages(List.copyOf(messages), prompts.retryTemperature());
        }
        failures++;
        st[3]++;
        return new Outcome(null, null, lastError, p.getModel());
    }

    private void log(Pass pass, int attempt, String model, LlmResponse res, LlmException err, long latency) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("runId", logRunId);
        row.put("flowId", logFlowId);
        row.put("passNo", pass.passNo);
        row.put("attempt", attempt);
        row.put("engine", caller.engine());
        row.put("model", model);
        row.put("promptVer", prompts.version());
        row.put("promptTokens", res == null ? null : res.promptTokens());
        row.put("completionTokens", res == null ? null : res.completionTokens());
        row.put("latencyMs", latency);
        row.put("result", err == null ? "OK" : err.retryable() ? "RETRY" : "FAIL");
        row.put("errorCode", err == null ? null : err.code().code());
        row.put("errorDetail", err == null ? null : cut(err.getMessage(), 1000));
        try {
            store.log(row);
        } catch (RuntimeException ignore) {
            // the call log never fails generation
        }
    }

    /** Per pass: calls, llm, cache, fallback (STATS_JSON ruleFallbackRate). */
    public Map<String, Object> stats() {
        Map<String, Object> out = new LinkedHashMap<>();
        stats.forEach((p, s) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("calls", s[0]);
            m.put("llm", s[1]);
            m.put("cache", s[2]);
            m.put("fallback", s[3]);
            m.put("ruleFallbackRate", s[0] == 0 ? 0.0 : Math.round(1000.0 * s[3] / s[0]) / 1000.0);
            out.put(p.name(), m);
        });
        out.put("degraded", degraded());
        return out;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> parse(String content) {
        if (content == null) {
            return null;
        }
        String s = content.strip();
        if (s.startsWith("```")) {
            s = s.replaceAll("^```(?:json)?\\s*", "").replaceAll("```\\s*$", "");
        }
        try {
            Object o = JsonUtil.parse(s);
            return o instanceof Map<?, ?> m ? (Map<String, Object>) m : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    static String cut(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n);
    }
}
