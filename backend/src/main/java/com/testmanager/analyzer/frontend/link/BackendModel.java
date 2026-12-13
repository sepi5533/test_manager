package com.testmanager.analyzer.frontend.link;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.extract.FieldInfo;
import com.testmanager.analyzer.extract.TypeIndex;
import com.testmanager.analyzer.extract.TypeInfo;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.EntryType;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;

/**
 * Backend facts the frontend linker needs (design 3.1): request handlers, their view returns, call
 * flows and parameters. Built from the in-memory facts of a FULL RUN or loaded from the linked
 * backend RUN of a FRONTEND RUN (TypeIndex is then absent and VO fields are not known).
 */
public class BackendModel {

    private final List<MethodFact> handlers = new ArrayList<>();
    private final Map<Long, MethodFact> methods = new HashMap<>();
    private final Map<Long, CallFact> calls = new HashMap<>();
    private final Map<Long, FlowFact> flowByEntry = new HashMap<>();
    private final Map<Long, List<ViewResolveFact>> views = new HashMap<>();
    private final Map<String, String> stereotypes = new HashMap<>();
    private final TypeIndex types;

    public BackendModel(List<MethodFact> methods, List<CallFact> calls, List<FlowFact> flows,
                        List<ViewResolveFact> viewResolves, TypeIndex types) {
        this.types = types;
        for (MethodFact m : methods) {
            this.methods.put(m.getMethodId(), m);
            if (m.getStereotype() != null) {
                stereotypes.putIfAbsent(m.getClassFqn(), m.getStereotype());
            }
            if (m.getEntryType() == EntryType.REST && m.getUrlPath() != null && !m.getUrlPath().isBlank()) {
                handlers.add(m);
            }
        }
        calls.forEach(c -> this.calls.put(c.getCallId(), c));
        flows.forEach(f -> flowByEntry.put(f.getEntryMethodId(), f));
        viewResolves.forEach(v -> views.computeIfAbsent(v.getMethodId(), k -> new ArrayList<>()).add(v));
    }

    public List<MethodFact> handlers() {
        return handlers;
    }

    public MethodFact method(Long id) {
        return id == null ? null : methods.get(id);
    }

    public CallFact call(Long id) {
        return id == null ? null : calls.get(id);
    }

    public FlowFact flowOf(long entryMethodId) {
        return flowByEntry.get(entryMethodId);
    }

    public List<ViewResolveFact> viewsOf(long methodId) {
        return views.getOrDefault(methodId, List.of());
    }

    public String stereotypeOf(String classFqn) {
        return stereotypes.get(classFqn);
    }

    /** Controller methods of a class (scope=CONTROLLER_ALL). */
    public List<MethodFact> handlersOf(String classFqn) {
        return handlers.stream().filter(m -> m.getClassFqn().equals(classFqn)).toList();
    }

    /**
     * Request parameter paths a handler accepts: @RequestParam / @PathVariable names, and the fields of
     * @ModelAttribute or unannotated VO parameters when the type index is available.
     */
    public Map<String, String> paramPaths(long methodId) {
        Map<String, String> out = new java.util.LinkedHashMap<>();
        MethodFact m = methods.get(methodId);
        if (m == null) {
            return out;
        }
        for (ParamFact p : m.getParams()) {
            String src = p.getInputSource();
            String type = p.getParamTypeFqn() == null ? "" : p.getParamTypeFqn();
            if ("QUERY".equals(src) || "PATH".equals(src)) {
                String n = p.getSourceName() != null ? p.getSourceName() : p.getParamName();
                out.put(n, ("PATH".equals(src) ? "@PathVariable " : "@RequestParam ") + n);
            } else if ("MODEL".equals(src) || "BODY".equals(src) || ("NONE".equals(src) && isVo(type))) {
                for (String f : fieldNames(type)) {
                    out.putIfAbsent(f, p.getParamName() + "." + f);
                }
            } else if ("NONE".equals(src) && isSimple(type)) {
                out.putIfAbsent(p.getParamName(), "@RequestParam " + p.getParamName()); // implicit request param
            }
        }
        return out;
    }

    /** Required @RequestParam names (BE_ONLY candidates). */
    public Set<String> requiredQueryParams(long methodId) {
        Set<String> out = new LinkedHashSet<>();
        MethodFact m = methods.get(methodId);
        if (m != null) {
            for (ParamFact p : m.getParams()) {
                if ("QUERY".equals(p.getInputSource()) && p.isRequired()) {
                    out.add(p.getSourceName() != null ? p.getSourceName() : p.getParamName());
                }
            }
        }
        return out;
    }

    private List<String> fieldNames(String typeFqn) {
        List<String> out = new ArrayList<>();
        if (types == null || typeFqn == null || !types.contains(typeFqn)) {
            return out;
        }
        for (TypeInfo t : types.selfAndProjectAncestors(types.get(typeFqn))) {
            for (FieldInfo f : t.getFields().values()) {
                if (!f.name().equals("serialVersionUID") && !f.name().equals("log")) {
                    out.add(f.name());
                }
            }
        }
        return out;
    }

    private boolean isVo(String type) {
        return types != null && types.contains(type);
    }

    private static boolean isSimple(String type) {
        String t = type.replaceAll(".*\\.", "");
        return Set.of("String", "Integer", "int", "Long", "long", "Boolean", "boolean", "Double", "double", "BigDecimal",
                "LocalDate", "LocalDateTime", "Date").contains(t);
    }
}
