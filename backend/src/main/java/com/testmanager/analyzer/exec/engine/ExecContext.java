package com.testmanager.analyzer.exec.engine;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;

/**
 * Values kept while one TC runs (step5 6.1): fixed expression values, the resolved input of each
 * step, captures, the session cookies and the clock. Never shared between TCs. Serialized into
 * TEST_EXEC_RESULT.STATE_JSON so that a TC waiting for a person can be resumed later.
 */
public class ExecContext {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    /** ${today}, ${uuid8} ... resolved once per TC. */
    public final Map<String, String> vars = new LinkedHashMap<>();
    /** Resolved (flat) input of the last input-bearing step: path → value (VERIFY_DB "param" source). */
    public final Map<String, Object> input = new LinkedHashMap<>();
    /** Input of a UI_INPUT step waiting for the UI_ACTION that submits it (AUTO mode, API substitution). */
    public final Map<String, Object> pendingInput = new LinkedHashMap<>();
    public final Map<String, Object> capture = new LinkedHashMap<>();
    /** Cookie name → value of the target application session. */
    public final Map<String, String> cookies = new LinkedHashMap<>();
    /** Environment variables (${env.name}). */
    public final Map<String, Object> env = new LinkedHashMap<>();
    /** "step:query" → baseline rows (each row a list of string values). */
    public final Map<String, List<List<String>>> baselines = new LinkedHashMap<>();
    /** Last HTTP response of an action step (status, body head) for VERIFY_UI / VERIFY_EXT suggestions. */
    public final Map<String, Object> lastResponse = new LinkedHashMap<>();
    public ZonedDateTime clock = ZonedDateTime.now(ZONE);
    public int seq = 1;
    public boolean baselineTaken;
    public boolean loggedIn;
    /** CSRF header name and token of the session (env csrfUrl): sent on every state-changing request. */
    public String csrfHeader;
    public String csrfToken;
    /** An action step failed or was blocked: later action steps are skipped (7.1). */
    public String actionOutcome = null;
    /** Input keys the browser could not put in the request (no element, disabled field): DB checks do not compare them. */
    public final java.util.Set<String> notSent = new java.util.LinkedHashSet<>();

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("vars", vars);
        m.put("input", input);
        m.put("pendingInput", pendingInput);
        m.put("capture", capture);
        m.put("cookies", cookies);
        m.put("env", env);
        m.put("baselines", baselines);
        m.put("lastResponse", lastResponse);
        m.put("clock", clock.toString());
        m.put("seq", seq);
        m.put("baselineTaken", baselineTaken);
        m.put("loggedIn", loggedIn);
        m.put("csrfHeader", csrfHeader);
        m.put("csrfToken", csrfToken);
        m.put("actionOutcome", actionOutcome);
        m.put("notSent", new java.util.ArrayList<>(notSent));
        return m;
    }

    @SuppressWarnings("unchecked")
    public static ExecContext fromMap(Map<String, Object> m) {
        ExecContext c = new ExecContext();
        if (m == null) {
            return c;
        }
        put(c.vars, m.get("vars"));
        putObj(c.input, m.get("input"));
        putObj(c.pendingInput, m.get("pendingInput"));
        putObj(c.capture, m.get("capture"));
        put(c.cookies, m.get("cookies"));
        putObj(c.env, m.get("env"));
        putObj(c.lastResponse, m.get("lastResponse"));
        if (m.get("baselines") instanceof Map<?, ?> b) {
            b.forEach((k, v) -> {
                if (v instanceof List<?> rows) {
                    c.baselines.put(String.valueOf(k), (List<List<String>>) (List<?>) rows);
                }
            });
        }
        if (m.get("clock") != null) {
            try {
                c.clock = ZonedDateTime.parse(String.valueOf(m.get("clock")));
            } catch (RuntimeException e) {
                // keep now
            }
        }
        if (m.get("seq") instanceof Number n) {
            c.seq = n.intValue();
        }
        c.baselineTaken = Boolean.TRUE.equals(m.get("baselineTaken"));
        c.loggedIn = Boolean.TRUE.equals(m.get("loggedIn"));
        c.csrfHeader = m.get("csrfHeader") == null ? null : String.valueOf(m.get("csrfHeader"));
        c.csrfToken = m.get("csrfToken") == null ? null : String.valueOf(m.get("csrfToken"));
        c.actionOutcome = m.get("actionOutcome") == null ? null : String.valueOf(m.get("actionOutcome"));
        if (m.get("notSent") instanceof List<?> ns) {
            ns.forEach(k -> c.notSent.add(String.valueOf(k)));
        }
        return c;
    }

    /** Context saved on the result (CONTEXT_JSON): no cookies, secrets masked. */
    public Map<String, Object> publicView() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("vars", vars);
        m.put("capture", Masker.maskMap(capture));
        m.put("input", Masker.maskMap(input));
        m.put("clock", clock.toString());
        return m;
    }

    public String json() {
        return JsonUtil.toJson(toMap());
    }

    private static void put(Map<String, String> into, Object o) {
        if (o instanceof Map<?, ?> m) {
            m.forEach((k, v) -> into.put(String.valueOf(k), v == null ? null : String.valueOf(v)));
        }
    }

    private static void putObj(Map<String, Object> into, Object o) {
        if (o instanceof Map<?, ?> m) {
            m.forEach((k, v) -> into.put(String.valueOf(k), v));
        }
    }
}
