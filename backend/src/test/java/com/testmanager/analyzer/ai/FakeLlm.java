package com.testmanager.analyzer.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Deterministic stand-in for the sLLM: reads the grounding from the last user message and answers
 * with schema-valid JSON derived from the facts (verify Y when a non-SELECT SQL or an external call is
 * present). {@link #override} can replace an answer to inject schema errors, hallucinations or failures.
 */
public class FakeLlm implements LlmClient {

    public final AtomicInteger methodCalls = new AtomicInteger();
    public final AtomicInteger flowCalls = new AtomicInteger();
    public final List<String> userMessages = java.util.Collections.synchronizedList(new ArrayList<>());
    /** (pass "method"/"flow", call number of that pass) → content to return, or null for the normal answer. */
    public volatile BiFunction<String, Integer, String> override = (p, n) -> null;
    public volatile RuntimeException failure;

    @Override
    public String engine() {
        return "fake";
    }

    @Override
    public LlmResponse chat(LlmRequest r) {
        if (failure != null) {
            throw failure;
        }
        String user = r.messages().get(r.messages().size() - 1).content();
        userMessages.add(user);
        boolean flow = "flow_structure".equals(r.schemaName());
        int n = flow ? flowCalls.incrementAndGet() : methodCalls.incrementAndGet();
        String content = override.apply(flow ? "flow" : "method", n);
        if (content == null) {
            Map<String, Object> g = grounding(lastFacts(r));
            content = JsonUtil.toJson(flow ? flowAnswer(g) : methodAnswer(g));
        }
        return new LlmResponse(content, 100, 20, false, 1);
    }

    @Override
    public Health health() {
        return new Health(true, List.of(), null);
    }

    /** The grounding of the latest real request (re-requests add messages after it). */
    static String lastFacts(LlmRequest r) {
        for (int i = r.messages().size() - 1; i >= 0; i--) {
            String c = r.messages().get(i).content();
            if (c.contains("<facts>")) {
                return c;
            }
        }
        throw new IllegalStateException("no facts");
    }

    static Map<String, Object> grounding(String user) {
        int a = user.indexOf("<facts>");
        int b = user.lastIndexOf("</facts>");
        return JsonUtil.toMap(user.substring(a + "<facts>".length(), b).strip());
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> methodAnswer(Map<String, Object> g) {
        Map<String, Object> method = (Map<String, Object>) g.get("method");
        String write = null;
        for (Object o : (List<Object>) g.get("sqls")) {
            Map<String, Object> s = (Map<String, Object>) o;
            if (!"SELECT".equals(s.get("stmtType"))) {
                write = (String) s.get("id");
                break;
            }
        }
        boolean ext = false;
        for (Object o : (List<Object>) g.get("calls")) {
            Object kind = ((Map<String, Object>) o).get("kind");
            ext |= "HTTP".equals(kind) || "MQ_SEND".equals(kind);
        }
        boolean y = write != null || ext;
        List<String> evidence = new ArrayList<>();
        if (write != null) {
            evidence.add(write);
        }
        evidence.add((String) ((Map<String, Object>) g.get("ruleVerify")).get("id"));
        if (!y) {
            evidence.set(0, (String) method.get("id"));
        }
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("ai_desc", method.get("name") + " 업무를 처리한다.");
        a.put("biz_term", method.get("name") + " 처리");
        a.put("verify_point", y ? "Y" : "N");
        a.put("verify_reason", write != null ? "DB_WRITE" : ext ? "EXT_IF" : "READ_ONLY");
        a.put("verify_note", y ? "원장 변경 또는 대외 연계가 있다." : "조회만 한다.");
        a.put("evidence", evidence);
        a.put("confidence", "HIGH");
        return a;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> flowAnswer(Map<String, Object> g) {
        Map<String, Object> chunk = (Map<String, Object>) g.get("chunk");
        int from = ((Number) chunk.get("fromSeq")).intValue();
        int to = ((Number) chunk.get("toSeq")).intValue();
        List<Integer> starts = new ArrayList<>();
        starts.add(from);
        for (Object o : (List<Object>) g.get("steps")) {
            Map<String, Object> s = (Map<String, Object>) o;
            int seq = ((Number) s.get("seq")).intValue();
            if (((Number) s.get("depth")).intValue() == 1 && seq != from) {
                starts.add(seq);
            }
        }
        List<Map<String, Object>> phases = new ArrayList<>();
        for (int i = 0; i < starts.size() && i < 12; i++) {
            int f = starts.get(i);
            int t = i + 1 < starts.size() && i + 1 < 12 ? starts.get(i + 1) - 1 : to;
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("phase_no", i + 1);
            p.put("name", "구간 " + (i + 1));
            p.put("from_seq", f);
            p.put("to_seq", t);
            p.put("desc", "업무 구간 " + (i + 1));
            phases.add(p);
        }
        Map<String, Object> flow = (Map<String, Object>) g.get("flow");
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("flow_title", "흐름 " + flow.get("url"));
        a.put("flow_summary", "요청을 받아 업무를 처리하는 흐름이다.");
        a.put("phases", phases);
        a.put("step_notes", List.of());
        List<String> ev = new ArrayList<>();
        for (Object o : (List<Object>) g.get("ui")) {
            ev.add((String) ((Map<String, Object>) o).get("id"));
        }
        a.put("evidence", ev);
        return a;
    }

    public static LlmException down() {
        return LlmException.transport("connection refused", null);
    }
}
