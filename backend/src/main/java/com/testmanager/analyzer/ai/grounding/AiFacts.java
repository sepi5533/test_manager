package com.testmanager.analyzer.ai.grounding;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.MethodSqlLink;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * The analysis facts of one RUN that the agent may use as grounding (design 6장). Built from the
 * in-memory RunContext in the pipeline, or loaded from Oracle for re-annotation and the grounding API;
 * both carry the same values because the pipeline stored exactly these facts.
 */
public final class AiFacts {

    public record UiRef(String id, String menuId, String menuPath, String role, String event) {
    }

    public final long runId;
    public final Map<Long, MethodFact> methods = new HashMap<>();
    public final Map<Long, List<ParamFact>> params = new HashMap<>();
    public final Map<Long, List<CallFact>> callsByCaller = new HashMap<>();
    public final Map<Long, SqlStmtFact> sqls = new HashMap<>();
    public final Map<Long, List<Long>> sqlIdsByMethod = new HashMap<>();
    public final List<FlowFact> flows = new ArrayList<>();
    public final Map<Long, FlowFact> flowById = new LinkedHashMap<>();
    public final Map<String, MenuFact> menus = new LinkedHashMap<>();
    public final List<MenuProgramFact> menuPrograms = new ArrayList<>();
    public final List<ApiCallFact> feCalls = new ArrayList<>();
    public final Map<Long, EventFact> feEvents = new HashMap<>();
    /** "flowId:seq" → AI_DESC already stored (DB-loaded facts only), used by the Pass 2 grounding API. */
    public final Map<String, String> storedDesc = new HashMap<>();
    private Map<Long, Set<String>> ruleReasons;

    public AiFacts(long runId) {
        this.runId = runId;
    }

    public static AiFacts of(long runId, Collection<MethodFact> methods, Collection<CallFact> calls,
                             Collection<SqlStmtFact> sqls, Collection<MethodSqlLink> links, Collection<FlowFact> flows) {
        AiFacts f = new AiFacts(runId);
        for (MethodFact m : methods) {
            f.methods.put(m.getMethodId(), m);
            if (m.getParams() != null && !m.getParams().isEmpty()) {
                f.params.put(m.getMethodId(), new ArrayList<>(m.getParams()));
            }
        }
        for (CallFact c : calls) {
            f.callsByCaller.computeIfAbsent(c.getCallerMethodId(), k -> new ArrayList<>()).add(c);
        }
        f.callsByCaller.values().forEach(l -> l.sort((a, b) -> a.getCallSeq() != b.getCallSeq()
                ? Integer.compare(a.getCallSeq(), b.getCallSeq()) : Integer.compare(a.getLineNo(), b.getLineNo())));
        for (SqlStmtFact s : sqls) {
            f.sqls.put(s.getSqlStmtId(), s);
        }
        for (MethodSqlLink l : links) {
            f.sqlIdsByMethod.computeIfAbsent(l.methodId(), k -> new ArrayList<>()).add(l.sqlStmtId());
        }
        for (FlowFact fl : flows) {
            f.flows.add(fl);
            f.flowById.put(fl.getFlowId(), fl);
        }
        return f;
    }

    public AiFacts withFrontend(Collection<MenuFact> menus, Collection<MenuProgramFact> programs,
                                Collection<ApiCallFact> calls, Collection<EventFact> events) {
        if (menus != null) {
            menus.forEach(m -> this.menus.put(m.getMenuId(), m));
        }
        if (programs != null) {
            menuPrograms.addAll(programs);
        }
        if (calls != null) {
            feCalls.addAll(calls);
        }
        if (events != null) {
            events.forEach(e -> feEvents.put(e.getEventId(), e));
        }
        return this;
    }

    public MethodFact method(Long id) {
        return id == null ? null : methods.get(id);
    }

    /** A method the agent can read: concrete, with a stored body. */
    public boolean hasBody(Long methodId) {
        MethodFact m = method(methodId);
        return m != null && !m.isAbstractMethod() && m.getCodeSnippet() != null && !m.getCodeSnippet().isBlank();
    }

    /**
     * Rule verify reasons of a method: its own steps' reasons and those of its direct child steps
     * (the boundary MAPPER / HTTP step under a service method carries the rule flag).
     */
    public synchronized Set<String> ruleReasons(long methodId) {
        if (ruleReasons == null) {
            ruleReasons = new HashMap<>();
            for (FlowFact fl : flows) {
                Map<Integer, FlowStep> bySeq = new HashMap<>();
                fl.getSteps().forEach(s -> bySeq.put(s.getStepSeq(), s));
                for (FlowStep s : fl.getSteps()) {
                    if (!s.isVerifyPoint() || s.getVerifyReason() == null) {
                        continue;
                    }
                    if (s.getMethodId() != null) {
                        ruleReasons.computeIfAbsent(s.getMethodId(), k -> new LinkedHashSet<>()).add(s.getVerifyReason());
                    }
                    FlowStep parent = s.getParentStepSeq() == null ? null : bySeq.get(s.getParentStepSeq());
                    if (parent != null && parent.getMethodId() != null) {
                        ruleReasons.computeIfAbsent(parent.getMethodId(), k -> new LinkedHashSet<>()).add(s.getVerifyReason());
                    }
                }
            }
        }
        return ruleReasons.getOrDefault(methodId, Set.of());
    }

    /** Menus and screens whose handler list contains the flow's entry method (design 10.4). */
    public List<UiRef> uiFor(FlowFact flow) {
        Map<String, UiRef> out = new LinkedHashMap<>();
        String event = eventFor(flow.getEntryMethodId());
        for (MenuProgramFact p : menuPrograms) {
            if (p.getMethodIdsJson() == null || !"ENTRY,CALL,SCREEN".contains(p.getRoleType())) {
                continue;
            }
            boolean hit = false;
            for (Object o : JsonUtil.toList(p.getMethodIdsJson())) {
                if (o instanceof Number n && n.longValue() == flow.getEntryMethodId()) {
                    hit = true;
                    break;
                }
            }
            if (!hit || out.containsKey(p.getMenuId())) {
                continue;
            }
            MenuFact m = menus.get(p.getMenuId());
            out.put(p.getMenuId(), new UiRef("U" + (out.size() + 1), p.getMenuId(), menuPath(m, p.getMenuId()),
                    p.getRoleType(), "CALL".equals(p.getRoleType()) ? event : null));
        }
        return new ArrayList<>(out.values());
    }

    private String eventFor(long entryMethodId) {
        for (ApiCallFact c : feCalls) {
            if (c.getTargetMethodId() != null && c.getTargetMethodId() == entryMethodId && c.getEventId() != null) {
                EventFact e = feEvents.get(c.getEventId());
                if (e != null) {
                    String h = e.getHandlerName();
                    return (h == null || h.isBlank() ? "" : h + " ") + (e.getEventType() == null ? "" : e.getEventType());
                }
            }
        }
        return null;
    }

    static String menuPath(MenuFact m, String menuId) {
        if (m == null) {
            return menuId;
        }
        List<String> parts = new ArrayList<>();
        for (String s : new String[] {m.getMenuGroupName(), m.getMidMenuName(), m.getMenuName()}) {
            if (s != null && !s.isBlank() && (parts.isEmpty() || !parts.get(parts.size() - 1).equals(s))) {
                parts.add(s.strip());
            }
        }
        return parts.isEmpty() ? menuId : String.join(" > ", parts);
    }
}
