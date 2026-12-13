package com.testmanager.analyzer.ai.grounding;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * Turns stored facts into grounding JSON with evidence ids (design 6.2, 6.3). Lists are sorted so the
 * same facts give the same JSON; snippets are masked (6.5) and shrunk to the token budget (6.4).
 */
public class GroundingBuilder {

    public static final int MAX_CALLS = 40;
    public static final int REDUCED_CALLS = 15;
    public static final int JAVADOC_CHARS = 800;
    public static final int REDUCED_JAVADOC = 200;
    public static final int FLOW_DESC_CHARS = 120;

    /** Thrown when even the minimal grounding exceeds the budget (AI-003). */
    public static class BudgetExceeded extends RuntimeException {
        public BudgetExceeded(String msg) {
            super(msg);
        }
    }

    private final AiFacts facts;

    public GroundingBuilder(AiFacts facts) {
        this.facts = facts;
    }

    public AiFacts facts() {
        return facts;
    }

    // ------------------------------------------------------------------ Pass 1

    /**
     * @param tokenBudget input tokens allowed for the grounding itself (prompt overhead excluded);
     *                    {@code <= 0} disables trimming
     */
    public Grounding method(long methodId, int tokenBudget) {
        MethodFact m = facts.method(methodId);
        if (m == null) {
            throw new IllegalArgumentException("method " + methodId + " not in RUN " + facts.runId);
        }
        EvidenceIds ids = new EvidenceIds();
        Map<String, Object> g = new LinkedHashMap<>();
        Map<String, Object> method = new LinkedHashMap<>();
        method.put("id", ids.add('M', "METHOD", m.getMethodId()));
        method.put("key", m.getMethodKey());
        method.put("class", Texts.simpleName(m.getClassFqn()));
        method.put("name", m.getMethodName());
        method.put("signature", m.getSignature());
        method.put("returnType", m.getReturnType());
        method.put("stereotype", m.getStereotype());
        if (m.getEntryType() != null) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("type", m.getEntryType().name());
            entry.put("httpMethod", m.getHttpMethod());
            entry.put("url", m.getUrlPath());
            method.put("entry", entry);
        } else {
            method.put("entry", null);
        }
        g.put("method", method);
        g.put("annotations", JsonUtil.parse(m.getAnnotationsJson()) == null ? List.of() : JsonUtil.parse(m.getAnnotationsJson()));
        g.put("javadoc", Texts.cut(m.getJavadoc(), JAVADOC_CHARS));

        List<Map<String, Object>> params = new ArrayList<>();
        for (ParamFact p : facts.params.getOrDefault(methodId, List.of())) {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("id", ids.add('P', "PARAM", methodId + ":" + p.getParamSeq()));
            pm.put("name", p.getParamName());
            pm.put("type", p.getParamType());
            pm.put("source", p.getInputSource());
            pm.put("required", p.isRequired());
            Object ann = JsonUtil.parse(p.getAnnotationsJson());
            if (ann != null) {
                pm.put("annotations", ann);
            }
            params.add(pm);
        }
        g.put("params", params);

        List<CallFact> calls = facts.callsByCaller.getOrDefault(methodId, List.of());
        List<Map<String, Object>> callList = new ArrayList<>();
        Map<Long, String> callIdOf = new LinkedHashMap<>();
        for (CallFact c : calls) {
            Map<String, Object> cm = new LinkedHashMap<>();
            String cid = ids.add('C', "CALL", c.getCallId());
            callIdOf.put(c.getCallId(), cid);
            cm.put("id", cid);
            cm.put("callee", calleeLabel(c));
            cm.put("kind", c.getCallKind() == null ? null : c.getCallKind().name());
            cm.put("resolve", c.getResolveStatus() == null ? null : c.getResolveStatus().name());
            cm.put("line", c.getLineNo());
            callList.add(cm);
        }
        g.put("calls", callList);

        // SQL of the method itself and of its direct callees (mapper methods)
        List<Map<String, Object>> sqls = new ArrayList<>();
        List<Map<String, Object>> tables = new ArrayList<>();
        Map<String, String> tableIds = new LinkedHashMap<>();
        addSqls(methodId, null, ids, sqls, tables, tableIds);
        for (CallFact c : calls) {
            if (c.getCalleeMethodId() != null) {
                addSqls(c.getCalleeMethodId(), callIdOf.get(c.getCallId()), ids, sqls, tables, tableIds);
            }
        }
        g.put("sqls", sqls);
        g.put("tables", tables);

        Set<String> reasons = facts.ruleReasons(methodId);
        Map<String, Object> rule = new LinkedHashMap<>();
        rule.put("id", ids.add('R', "RULE", methodId));
        rule.put("isVerifyPoint", !reasons.isEmpty());
        rule.put("reasons", new ArrayList<>(reasons));
        g.put("ruleVerify", rule);

        SecretMasker.Result masked = SecretMasker.mask(m.getCodeSnippet() == null ? "" : m.getCodeSnippet());
        // javadoc and annotation values can carry literals too
        String javadoc = (String) g.get("javadoc");
        SecretMasker.Result maskedDoc = SecretMasker.mask(javadoc);
        g.put("javadoc", maskedDoc.text());
        int maskedCount = masked.count() + maskedDoc.count();
        String contentHash = HashUtil.sha256Hex(JsonUtil.toJson(g));

        g.put("snippet", masked.text());
        g.put("snippetTrimmed", false);
        boolean trimmed = false;
        if (tokenBudget > 0 && tokens(g) > tokenBudget) {
            trimmed = true;
            g.put("snippetTrimmed", true);
            String s = SnippetTrimmer.stripComments(masked.text());
            g.put("snippet", s);
            if (tokens(g) > tokenBudget) {
                s = SnippetTrimmer.dropLogging(s);
                g.put("snippet", s);
            }
            if (tokens(g) > tokenBudget) {
                g.put("snippet", SnippetTrimmer.headTail(s, 60, 20));
            }
            if (tokens(g) > tokenBudget && callList.size() > REDUCED_CALLS) {
                g.put("calls", callList.subList(0, REDUCED_CALLS));
                g.put("truncatedCalls", callList.size() - REDUCED_CALLS);
            }
            if (tokens(g) > tokenBudget) {
                g.put("javadoc", Texts.cut(maskedDoc.text(), REDUCED_JAVADOC));
            }
            if (tokens(g) > tokenBudget) {
                throw new BudgetExceeded("그라운딩 " + tokens(g) + " 토큰이 예산 " + tokenBudget + " 를 초과");
            }
        } else if (callList.size() > MAX_CALLS) {
            g.put("calls", callList.subList(0, MAX_CALLS));
            g.put("truncatedCalls", callList.size() - MAX_CALLS);
        }
        return new Grounding(g, ids, trimmed, maskedCount, tokens(g), contentHash, m.getBodyHash(), null, null);
    }

    private void addSqls(long methodId, String via, EvidenceIds ids, List<Map<String, Object>> sqls,
                         List<Map<String, Object>> tables, Map<String, String> tableIds) {
        for (Long sid : facts.sqlIdsByMethod.getOrDefault(methodId, List.of())) {
            SqlStmtFact s = facts.sqls.get(sid);
            if (s == null || ids.all().values().stream().anyMatch(e -> "SQL".equals(e.type()) && sid.equals(e.key()))) {
                continue;
            }
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", ids.add('S', "SQL", sid));
            sm.put("sqlKey", s.getSqlKey());
            sm.put("stmtType", s.getStmtType());
            List<String> tIds = new ArrayList<>();
            for (String t : SqlTables.extract(sqlText(s))) {
                String tid = tableIds.computeIfAbsent(t, k -> {
                    String id = ids.add('T', "TABLE", k);
                    tables.add(new LinkedHashMap<>(Map.of("id", id, "name", k)));
                    return id;
                });
                tIds.add(tid);
            }
            sm.put("tables", tIds);
            sm.put("via", via);
            sqls.add(sm);
        }
    }

    // ------------------------------------------------------------------ Pass 2

    /** What the annotator knows about a step when Pass 2 runs. */
    public record StepView(String desc, String verify) {
    }

    /** Flow grounding, split into chunks of {@code chunkSteps} steps (design 6.3). */
    public List<Grounding> flow(FlowFact flow, Function<FlowStep, StepView> view, int chunkSteps,
                                List<String> prevPhaseNames) {
        List<FlowStep> steps = flow.getSteps();
        int size = Math.max(1, chunkSteps);
        int total = Math.max(1, (steps.size() + size - 1) / size);
        List<Grounding> out = new ArrayList<>();
        List<AiFacts.UiRef> ui = facts.uiFor(flow);
        for (int ci = 0; ci < total; ci++) {
            List<FlowStep> part = steps.subList(Math.min(steps.size(), ci * size), Math.min(steps.size(), (ci + 1) * size));
            out.add(flowChunk(flow, part, ui, view, ci + 1, total, prevPhaseNames));
        }
        return out;
    }

    public Grounding flowChunk(FlowFact flow, List<FlowStep> part, List<AiFacts.UiRef> ui,
                               Function<FlowStep, StepView> view, int index, int total, List<String> prevPhaseNames) {
        EvidenceIds ids = new EvidenceIds();
        Map<String, Object> g = new LinkedHashMap<>();
        Map<String, Object> fm = new LinkedHashMap<>();
        fm.put("id", "F" + index);
        fm.put("key", flow.getFlowKey());
        fm.put("entryType", flow.getEntryType());
        fm.put("httpMethod", flow.getHttpMethod());
        fm.put("url", flow.getUrlPath());
        fm.put("stepCount", flow.getSteps().size());
        fm.put("truncated", flow.isTruncated());
        g.put("flow", fm);
        List<Map<String, Object>> uiList = new ArrayList<>();
        for (AiFacts.UiRef u : ui) {
            Map<String, Object> um = new LinkedHashMap<>();
            um.put("id", ids.add('U', "MENU", u.menuId()));
            um.put("menuId", u.menuId());
            um.put("menuPath", u.menuPath());
            um.put("role", u.role());
            if (u.event() != null) {
                um.put("event", u.event());
            }
            uiList.add(um);
        }
        g.put("ui", uiList);
        List<Map<String, Object>> stepList = new ArrayList<>();
        List<Map<String, Object>> sqls = new ArrayList<>();
        for (FlowStep s : part) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("seq", s.getStepSeq());
            sm.put("parent", s.getParentStepSeq());
            sm.put("depth", s.getCallDepth());
            sm.put("type", s.getStepType());
            sm.put("name", s.getStepName());
            if (s.getMethodId() != null) {
                ids.add('M', "STEP", flow.getFlowId() + ":" + s.getStepSeq());
            }
            StepView v = view.apply(s);
            sm.put("desc", Texts.cut(v == null ? s.getStepName() : v.desc(), FLOW_DESC_CHARS));
            if (s.getSqlStmtId() != null) {
                String sid = ids.add('S', "SQL", s.getSqlStmtId());
                SqlStmtFact sql = facts.sqls.get(s.getSqlStmtId());
                if (sqls.stream().noneMatch(x -> sid.equals(x.get("id")))) {
                    Map<String, Object> q = new LinkedHashMap<>();
                    q.put("id", sid);
                    q.put("sqlKey", s.getSqlKey());
                    q.put("stmtType", sql == null ? null : sql.getStmtType());
                    q.put("tables", sql == null ? List.of() : new ArrayList<>(SqlTables.extract(sqlText(sql))));
                    sqls.add(q);
                }
                sm.put("sql", sid);
            }
            sm.put("verify", v == null || v.verify() == null ? (s.isVerifyPoint() ? "Y" : "N") : v.verify());
            if (s.isVerifyPoint()) {
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("id", ids.add('R', "RULE", flow.getFlowId() + ":" + s.getStepSeq()));
                r.put("reason", s.getVerifyReason());
                sm.put("rule", r);
            }
            stepList.add(sm);
        }
        g.put("steps", stepList);
        g.put("sqls", sqls);
        Map<String, Object> chunk = new LinkedHashMap<>();
        chunk.put("index", index);
        chunk.put("total", total);
        chunk.put("fromSeq", part.isEmpty() ? 1 : part.get(0).getStepSeq());
        chunk.put("toSeq", part.isEmpty() ? 1 : part.get(part.size() - 1).getStepSeq());
        chunk.put("prevPhases", prevPhaseNames == null ? List.of() : prevPhaseNames);
        g.put("chunk", chunk);
        String hash = HashUtil.sha256Hex(JsonUtil.toJson(g));
        return new Grounding(g, ids, false, 0, tokens(g), hash, null, (Integer) chunk.get("fromSeq"), (Integer) chunk.get("toSeq"));
    }

    // ------------------------------------------------------------------ helpers

    String calleeLabel(CallFact c) {
        MethodFact callee = facts.method(c.getCalleeMethodId());
        if (callee != null) {
            return callee.shortName();
        }
        String scope = c.getScopeType() != null ? Texts.simpleName(c.getScopeType()) : c.getScopeText();
        return (scope == null || scope.isBlank() ? "" : scope + "#") + c.getCalleeName();
    }

    static String sqlText(SqlStmtFact s) {
        if (s.getNormalizedSql() != null) {
            return s.getNormalizedSql();
        }
        return s.getStaticSql() != null ? s.getStaticSql() : s.getRawSql();
    }

    private static int tokens(Map<String, Object> g) {
        return TokenEstimator.estimate(JsonUtil.toJson(g));
    }
}
