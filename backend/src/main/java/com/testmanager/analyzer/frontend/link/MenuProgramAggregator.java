package com.testmanager.analyzer.frontend.link;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;

/**
 * 표2 rows of one menu (design 9.4): controllers the menu reaches, grouped by 구분, split by the
 * service interfaces each controller calls directly; implementations come from the resolved call
 * (IMPL_RESOLVE) and mappers from the service subtree of the flow (RAW_METHOD_MATRIX), in call order.
 */
public class MenuProgramAggregator {

    public static final String NOTE_UNIMPLEMENTED = "해당 URL 처리 Controller 없음 (미구현)";
    private static final List<String> ROLE_ORDER = List.of("ENTRY", "SCREEN", "CALL");

    private final BackendModel be;
    private final boolean controllerAll;
    private final boolean splitNested;

    public MenuProgramAggregator(BackendModel be, String scope, String nestedService) {
        this.be = be;
        this.controllerAll = "CONTROLLER_ALL".equalsIgnoreCase(scope);
        this.splitNested = "SPLIT".equalsIgnoreCase(nestedService);
    }

    private static final class Row {
        String serviceFqn;
        String implFqn;
        final Set<String> mappers = new LinkedHashSet<>();
        final Set<String> urls = new LinkedHashSet<>();
        final Set<Long> methodIds = new LinkedHashSet<>();
        boolean partial;
    }

    public List<MenuProgramFact> aggregate(ScreenClosureBuilder.Closure closure, boolean react) {
        String menuId = closure.menu().getMenuId();
        List<MenuProgramFact> out = new ArrayList<>();
        HandlerMatcher.Match entry = closure.entry();
        if (!react && !"MATCHED".equals(entry.status())) {
            out.add(none(menuId, closure.menu().getEntryUrl() == null ? null : entry));
            return out;
        }
        // controllers in first-reach order
        Map<String, List<ScreenClosureBuilder.ReachedMethod>> byController = new LinkedHashMap<>();
        List<String> entryControllers = new ArrayList<>();
        Set<Long> entryScreens = new LinkedHashSet<>();
        closure.screens().stream().filter(s -> "ENTRY".equals(s.getReachType())).forEach(s -> entryScreens.add(s.getScreenId()));
        for (ScreenClosureBuilder.ReachedMethod r : closure.methods()) {
            MethodFact m = be.method(r.methodId());
            if (m == null || r.linkMenu()) {
                continue;
            }
            byController.computeIfAbsent(m.getClassFqn(), k -> new ArrayList<>()).add(r);
            boolean entryCtl = "ENTRY".equals(r.kind()) || (react && "LOAD".equals(r.kind()) && entryScreens.contains(r.fromScreenId()));
            if (entryCtl && !entryControllers.contains(m.getClassFqn())) {
                entryControllers.add(m.getClassFqn());
            }
        }
        if (react && entryControllers.isEmpty() && !byController.isEmpty()) {
            // no load call recognised: the first controller the entry page calls stands for the entry
            closure.methods().stream().filter(r -> entryScreens.contains(r.fromScreenId())).findFirst()
                    .map(r -> be.method(r.methodId())).ifPresent(m -> entryControllers.add(m.getClassFqn()));
        }
        Map<String, String> roles = new LinkedHashMap<>();
        byController.forEach((fqn, reached) -> roles.put(fqn, RoleClassifier.classify(fqn, entryControllers, reached, be, react)));
        int seq = 0;
        for (String role : ROLE_ORDER) {
            for (Map.Entry<String, List<ScreenClosureBuilder.ReachedMethod>> e : byController.entrySet()) {
                if (!role.equals(roles.get(e.getKey()))) {
                    continue;
                }
                List<Long> methods = new ArrayList<>();
                e.getValue().forEach(r -> {
                    if (!methods.contains(r.methodId())) {
                        methods.add(r.methodId());
                    }
                });
                if (controllerAll) {
                    be.handlersOf(e.getKey()).forEach(m -> {
                        if (!methods.contains(m.getMethodId())) {
                            methods.add(m.getMethodId());
                        }
                    });
                }
                for (Row row : rows(methods)) {
                    out.add(fact(menuId, ++seq, role, e.getKey(), row));
                }
            }
        }
        if (out.isEmpty()) {
            out.add(none(menuId, entry));
        }
        return out;
    }

    /** Rows of one controller: one per directly called service (null service: controller only). */
    private List<Row> rows(List<Long> methodIds) {
        Map<String, Row> rows = new LinkedHashMap<>();
        for (Long id : methodIds) {
            MethodFact m = be.method(id);
            if (m == null) {
                continue;
            }
            String url = (m.getHttpMethod() == null ? "" : m.getHttpMethod() + " ") + m.getUrlPath();
            FlowFact flow = be.flowOf(id);
            List<Row> touched = new ArrayList<>();
            if (flow != null && !flow.getSteps().isEmpty()) {
                Map<Integer, List<FlowStep>> children = new HashMap<>();
                for (FlowStep s : flow.getSteps()) {
                    if (s.getParentStepSeq() != null) {
                        children.computeIfAbsent(s.getParentStepSeq(), k -> new ArrayList<>()).add(s);
                    }
                }
                FlowStep root = flow.getSteps().get(0);
                for (FlowStep s : children.getOrDefault(root.getStepSeq(), List.of())) {
                    if ("MAPPER".equals(s.getCallKind())) {
                        Row r = rows.computeIfAbsent("", k -> new Row());
                        r.mappers.add(mapperName(s));
                        touched.add(r);
                        continue;
                    }
                    if (!isService(s, children)) {
                        continue;
                    }
                    String[] svc = service(s);
                    Row r = rows.computeIfAbsent(svc[0], k -> new Row());
                    r.serviceFqn = svc[0];
                    r.implFqn = r.implFqn != null ? r.implFqn : svc[1];
                    collectMappers(s, children, r, rows);
                    touched.add(r);
                }
                boolean partial = flow.getUnresolvedCount() > 0 || flow.isTruncated();
                touched.forEach(r -> r.partial |= partial);
            }
            if (touched.isEmpty()) {
                touched.add(rows.computeIfAbsent("", k -> new Row()));
            }
            for (Row r : touched) {
                r.urls.add(url);
                r.methodIds.add(id);
            }
        }
        List<Row> list = new ArrayList<>(rows.values());
        // the controller-only row goes last when the controller also has service rows
        if (list.size() > 1) {
            Row bare = rows.get("");
            if (bare != null && bare.mappers.isEmpty()) {
                list.remove(bare);
            }
        }
        return list;
    }

    private void collectMappers(FlowStep s, Map<Integer, List<FlowStep>> children, Row row, Map<String, Row> rows) {
        for (FlowStep c : children.getOrDefault(s.getStepSeq(), List.of())) {
            if ("MAPPER".equals(c.getCallKind())) {
                row.mappers.add(mapperName(c));
            } else if (splitNested && isService(c, children) && be.method(c.getMethodId()) != null
                    && "SERVICE".equals(be.method(c.getMethodId()).getStereotype())) {
                String[] svc = service(c);
                Row nested = rows.computeIfAbsent(svc[0], k -> new Row());
                nested.serviceFqn = svc[0];
                nested.implFqn = nested.implFqn != null ? nested.implFqn : svc[1];
                collectMappers(c, children, nested, rows);
            } else {
                collectMappers(c, children, row, rows);
            }
        }
    }

    /** A direct callee counts as a service when its class is a @Service or its subtree reaches a mapper. */
    private boolean isService(FlowStep s, Map<Integer, List<FlowStep>> children) {
        MethodFact m = be.method(s.getMethodId());
        if (m == null) {
            return false;
        }
        if ("SERVICE".equals(m.getStereotype())) {
            return true;
        }
        return reachesMapper(s, children, 0);
    }

    private boolean reachesMapper(FlowStep s, Map<Integer, List<FlowStep>> children, int depth) {
        if (depth > 20) {
            return false;
        }
        for (FlowStep c : children.getOrDefault(s.getStepSeq(), List.of())) {
            if ("MAPPER".equals(c.getCallKind()) || reachesMapper(c, children, depth + 1)) {
                return true;
            }
        }
        return false;
    }

    /** [service interface FQN, implementation FQN or null]. */
    private String[] service(FlowStep s) {
        MethodFact m = be.method(s.getMethodId());
        String impl = m.getClassFqn();
        CallFact c = be.call(s.getCallId());
        String declared = c == null ? null : c.getScopeType();
        if (declared != null && declared.contains(".") && !declared.equals(impl)) {
            return new String[] {declared, impl};
        }
        if (declared != null && !declared.contains(".") && !declared.equals(Texts.simpleName(impl))) {
            String pkg = impl.contains(".") ? impl.substring(0, impl.lastIndexOf('.')) : "";
            return new String[] {pkg.isEmpty() ? declared : pkg + "." + declared, impl};
        }
        return new String[] {impl, null};
    }

    private String mapperName(FlowStep s) {
        MethodFact m = be.method(s.getMethodId());
        if (m != null) {
            return Texts.simpleName(m.getClassFqn());
        }
        if (s.getSqlKey() != null && s.getSqlKey().contains(".")) {
            String ns = s.getSqlKey().substring(0, s.getSqlKey().lastIndexOf('.'));
            return Texts.simpleName(ns);
        }
        String n = s.getStepName() == null ? "?" : s.getStepName();
        return n.contains("#") ? n.substring(0, n.indexOf('#')) : n;
    }

    private MenuProgramFact fact(String menuId, int seq, String role, String controllerFqn, Row r) {
        MenuProgramFact f = new MenuProgramFact();
        f.setMenuId(menuId);
        f.setRowSeq(seq);
        f.setRoleType(role);
        f.setControllerFqn(Texts.cut(controllerFqn, 500));
        f.setControllerName(Texts.cut(Texts.simpleName(controllerFqn), 200));
        if (r.serviceFqn != null) {
            f.setServiceFqn(Texts.cut(r.serviceFqn, 500));
            f.setServiceName(Texts.cut(Texts.simpleName(r.serviceFqn), 200));
        }
        if (r.implFqn != null) {
            f.setServiceImplFqn(Texts.cut(r.implFqn, 500));
            f.setServiceImplName(Texts.cut(Texts.simpleName(r.implFqn), 200));
        }
        List<String> mappers = new ArrayList<>(r.mappers);
        f.setMapperListJson(mappers.isEmpty() ? null : JsonUtil.toJson(mappers));
        f.setMapperText(mappers.isEmpty() ? null : Texts.cut(String.join("\n", mappers), 2000));
        f.setUrlListJson(JsonUtil.toJson(new ArrayList<>(r.urls)));
        f.setMethodIdsJson(JsonUtil.toJson(new ArrayList<>(r.methodIds)));
        f.setMapStatus(r.partial ? "PARTIAL" : "MAPPED");
        return f;
    }

    private static MenuProgramFact none(String menuId, HandlerMatcher.Match entry) {
        MenuProgramFact f = new MenuProgramFact();
        f.setMenuId(menuId);
        f.setRowSeq(1);
        f.setRoleType("NONE");
        if (entry == null) {
            f.setMapStatus("UNIMPLEMENTED");
            f.setNote("진입 URL 없음");
        } else if ("AMBIGUOUS".equals(entry.status())) {
            f.setMapStatus("AMBIGUOUS");
            f.setMethodIdsJson(JsonUtil.toJson(entry.candidates()));
            f.setNote("진입 URL 처리 Controller 후보 다수 (" + entry.candidates().size() + "건)");
        } else if ("MATCHED".equals(entry.status()) || "ROUTE".equals(entry.status())) {
            f.setMapStatus("PARTIAL");
            f.setNote("ROUTE".equals(entry.status()) ? "화면이 호출하는 Controller 없음" : "도달한 Controller 없음");
        } else {
            f.setMapStatus("UNIMPLEMENTED");
            f.setNote(NOTE_UNIMPLEMENTED);
        }
        return f;
    }
}
