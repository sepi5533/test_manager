package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import com.github.javaparser.ast.stmt.ExplicitConstructorInvocationStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.model.EntryType;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;

/**
 * Controller return analysis for JSP screens (frontend_screen_analyzer_design 5.2): what each
 * request handler returns — a view name, redirect:/forward: URL or a response body. This is the only
 * link from an entry URL to a JSP. Branches give several rows (VIEW_SEQ). Pure logic over the AST
 * kept in {@link TypeIndex}; screen IDs are filled while linking.
 */
public class ViewReturnExtractor {

    private static final String ANY = "{*}";
    private static final int MAX_CANDIDATES = 10;
    private static final Set<String> BODY_TYPES = Set.of("ResponseEntity", "HttpEntity", "ResponseBodyEmitter",
            "SseEmitter", "StreamingResponseBody", "DeferredResult", "Callable", "CompletableFuture", "Mono", "Flux",
            "byte[]", "Resource");
    private static final Set<String> MODEL_TYPES = Set.of("Map", "Model", "ModelMap", "HashMap", "LinkedHashMap");

    private final List<AnalyzerProperties.ViewConvention> conventions;

    public ViewReturnExtractor() {
        this(List.of());
    }

    public ViewReturnExtractor(List<AnalyzerProperties.ViewConvention> conventions) {
        this.conventions = conventions == null ? List.of() : conventions;
    }

    public List<ViewResolveFact> extract(TypeIndex types, IssueCollector issues) {
        List<ViewResolveFact> out = new ArrayList<>();
        for (TypeInfo t : types.all()) {
            if (!"CONTROLLER".equals(t.getStereotype())) {
                continue;
            }
            boolean classBody = t.getAnnotationNames().contains("RestController") || t.getAnnotationNames().contains("ResponseBody");
            for (MethodFact m : t.getMethods()) {
                if (m.getEntryType() != EntryType.REST) {
                    continue;
                }
                MethodDeclaration md = declaration(t, m, types);
                if (md == null) {
                    continue;
                }
                List<ViewResolveFact> rows = analyze(t, m, md, classBody, types);
                for (ViewResolveFact f : rows) {
                    if ("UNRESOLVED".equals(f.getResolveStatus())) {
                        issues.warn(ErrorCode.FE_030, "Controller 반환 뷰 미해석: " + Texts.cut(f.getViewExpr(), 300),
                                m.getFilePath(), f.getLineNo(), m.getMethodKey());
                    }
                }
                out.addAll(rows);
            }
        }
        return out;
    }

    private List<ViewResolveFact> analyze(TypeInfo t, MethodFact m, MethodDeclaration md, boolean classBody, TypeIndex types) {
        List<ViewResolveFact> rows = new ArrayList<>();
        String rt = md.getType().asString();
        String rtSimple = rt.replaceAll("<.*>", "").replaceAll(".*\\.", "");
        int line = md.getBegin().map(p -> p.line).orElse(m.getBeginLine());

        if (classBody || Annotations.has(md, "ResponseBody") || BODY_TYPES.contains(rtSimple)) {
            rows.add(row(m, 1, "BODY", "@ResponseBody " + rt, null, null, "RESOLVED", line));
            return rows;
        }
        if (md.getType().isVoidType()) {
            boolean writes = md.getParameters().stream().map(Parameter::getTypeAsString).anyMatch(s -> s.endsWith("HttpServletResponse"))
                    && md.getBody().map(b -> b.toString().matches("(?s).*(getWriter|getOutputStream)\\(.*")).orElse(false);
            if (writes) {
                rows.add(row(m, 1, "BODY", "response.getWriter()", null, null, "RESOLVED", line));
            } else {
                rows.add(defaultView(m, line));
            }
            return rows;
        }
        Set<String> candidates = new LinkedHashSet<>();
        List<Integer> lines = new ArrayList<>();
        List<String> exprs = new ArrayList<>();
        if (rtSimple.equals("String")) {
            for (ReturnStmt r : md.findAll(ReturnStmt.class)) {
                if (!ownedBy(r, md) || r.getExpression().isEmpty()) {
                    continue;
                }
                Expression e = r.getExpression().get();
                for (String v : eval(e, md, t, types, 0)) {
                    if (candidates.add(v)) {
                        lines.add(r.getBegin().map(p -> p.line).orElse(line));
                        exprs.add(e.toString());
                    }
                }
            }
        } else if (rtSimple.equals("ModelAndView") || rtSimple.endsWith("View")) {
            for (ObjectCreationExpr oc : md.findAll(ObjectCreationExpr.class)) {
                String type = oc.getType().getNameAsString();
                if (!ownedBy(oc, md) || oc.getArguments().isEmpty()
                        || !(type.equals("ModelAndView") || type.equals("RedirectView") || type.equals("InternalResourceView"))) {
                    continue;
                }
                Expression a0 = oc.getArgument(0);
                for (String v : eval(a0, md, t, types, 0)) {
                    String value = type.equals("RedirectView") ? "redirect:" + v : v;
                    if (candidates.add(value)) {
                        lines.add(oc.getBegin().map(p -> p.line).orElse(line));
                        exprs.add(oc.toString());
                    }
                }
            }
            for (MethodCallExpr mc : md.findAll(MethodCallExpr.class)) {
                if (ownedBy(mc, md) && mc.getNameAsString().equals("setViewName") && mc.getArguments().size() == 1) {
                    for (String v : eval(mc.getArgument(0), md, t, types, 0)) {
                        if (candidates.add(v)) {
                            lines.add(mc.getBegin().map(p -> p.line).orElse(line));
                            exprs.add(mc.toString());
                        }
                    }
                }
            }
            if (candidates.isEmpty()) {
                rows.add(defaultView(m, line));
                return rows;
            }
        } else if (MODEL_TYPES.contains(rtSimple)) {
            rows.add(defaultView(m, line));
            return rows;
        } else {
            rows.add(row(m, 1, "BODY", rt, null, null, "PARTIAL", line)); // object without @ResponseBody: message converter assumed
            return rows;
        }
        int seq = 0;
        int i = 0;
        for (String v : candidates) {
            int ln = lines.get(i);
            String expr = exprs.get(i++);
            String status = v.equals(ANY) || v.replace(ANY, "").replace("redirect:", "").replace("forward:", "").isBlank()
                    ? "UNRESOLVED" : v.contains(ANY) ? "PARTIAL" : "RESOLVED";
            if (v.startsWith("redirect:")) {
                rows.add(row(m, ++seq, "REDIRECT", expr, null, v.substring(9), status, ln));
            } else if (v.startsWith("forward:")) {
                rows.add(row(m, ++seq, "FORWARD", expr, null, v.substring(8), status, ln));
            } else {
                rows.add(row(m, ++seq, "VIEW", expr, v.startsWith("/") ? v.substring(1) : v, null, status, ln));
            }
            if (seq >= MAX_CANDIDATES) {
                break;
            }
        }
        if (rows.isEmpty()) {
            rows.add(row(m, 1, "VIEW", rt, null, null, "UNRESOLVED", line));
        }
        return rows;
    }

    /** RequestToViewNameTranslator: "/cosy/restde/list.do" → "cosy/restde/list". */
    private static ViewResolveFact defaultView(MethodFact m, int line) {
        String url = m.getUrlPath() == null ? null : m.getUrlPath().split(",")[0].trim();
        if (url == null || url.isEmpty()) {
            return row(m, 1, "VIEW", "(default view)", null, null, "UNRESOLVED", line);
        }
        String v = url.replaceAll("^/+", "").replaceAll("\\.[A-Za-z0-9]+$", "").replaceAll("/+$", "");
        return row(m, 1, "VIEW", "(default view from " + url + ")", v, null, "PARTIAL", line);
    }

    private static ViewResolveFact row(MethodFact m, int seq, String type, String expr, String view, String target,
                                       String status, int line) {
        ViewResolveFact f = new ViewResolveFact();
        f.setMethodId(m.getMethodId());
        f.setViewSeq(seq);
        f.setResultType(type);
        f.setViewExpr(Texts.cut(expr, 1000));
        f.setViewName(Texts.cut(view, 500));
        f.setTargetUrl(Texts.cut(target, 1000));
        f.setResolveStatus(status);
        f.setLineNo(line);
        return f;
    }

    // ------------------------------------------------------------------ string expression evaluation

    private List<String> eval(Expression e, MethodDeclaration md, TypeInfo t, TypeIndex types, int depth) {
        List<String> out = new ArrayList<>();
        if (depth > 8) {
            out.add(ANY);
            return out;
        }
        if (e instanceof StringLiteralExpr s) {
            out.add(s.asString());
        } else if (e instanceof TextBlockLiteralExpr tb) {
            out.add(tb.asString().trim());
        } else if (e instanceof EnclosedExpr en) {
            out.addAll(eval(en.getInner(), md, t, types, depth + 1));
        } else if (e instanceof BinaryExpr b && b.getOperator() == BinaryExpr.Operator.PLUS) {
            for (String l : eval(b.getLeft(), md, t, types, depth + 1)) {
                for (String r : eval(b.getRight(), md, t, types, depth + 1)) {
                    if (out.size() < MAX_CANDIDATES) {
                        out.add(l + r);
                    }
                }
            }
        } else if (e instanceof ConditionalExpr c) {
            out.addAll(eval(c.getThenExpr(), md, t, types, depth + 1));
            out.addAll(eval(c.getElseExpr(), md, t, types, depth + 1));
        } else if (e instanceof NameExpr n) {
            String name = n.getNameAsString();
            List<Expression> values = localValues(md, name);
            if (!values.isEmpty()) {
                for (Expression v : values) {
                    out.addAll(eval(v, md, t, types, depth + 1));
                }
            } else {
                Expression init = fieldInit(t.getDeclaration(), name);
                out.addAll(init == null ? List.of(ANY) : eval(init, md, t, types, depth + 1));
            }
        } else if (e instanceof FieldAccessExpr fa) {
            String scope = fa.getScope().toString().replaceAll(".*\\.", "");
            Expression init = null;
            for (TypeInfo owner : types.bySimpleName(scope)) {
                init = fieldInit(owner.getDeclaration(), fa.getNameAsString());
                if (init != null) {
                    break;
                }
            }
            out.addAll(init == null ? List.of(ANY) : eval(init, md, t, types, depth + 1));
        } else if (e instanceof MethodCallExpr mc && (mc.getScope().isEmpty() || mc.getScope().get().isThisExpr())) {
            String v = convention(mc, md, t, types);
            out.add(v == null ? ANY : v);
        } else {
            out.add(ANY);
        }
        if (out.isEmpty()) {
            out.add(ANY);
        }
        return out.size() > MAX_CANDIDATES ? out.subList(0, MAX_CANDIDATES) : out;
    }

    // ------------------------------------------------------------------ base-controller view conventions

    /** View name of "viewMapper(GenericCode.LIST)" in a subclass of the convention's base class, or null. */
    String convention(MethodCallExpr mc, MethodDeclaration md, TypeInfo t, TypeIndex types) {
        for (AnalyzerProperties.ViewConvention c : conventions) {
            if (c.getMethod() == null || !c.getMethod().equals(mc.getNameAsString()) || mc.getArguments().size() != 1) {
                continue;
            }
            TypeInfo base = types.selfAndProjectAncestors(t).stream()
                    .filter(a -> a.getSimpleName().equals(c.getBaseClass())).findFirst().orElse(null);
            if (base == null) {
                continue;
            }
            Expression a0 = mc.getArgument(0);
            String key = null;
            String arg = null;
            if (a0 instanceof FieldAccessExpr fa) {
                key = fa.getNameAsString();
            } else if (a0 instanceof StringLiteralExpr sl) {
                key = "*";
                arg = sl.asString();
            } else if (a0 instanceof NameExpr n) {
                List<Expression> vals = localValues(md, n.getNameAsString());
                if (vals.size() == 1 && vals.get(0) instanceof StringLiteralExpr sl) {
                    key = "*";
                    arg = sl.asString();
                } else if (vals.size() == 1 && vals.get(0) instanceof FieldAccessExpr fa) {
                    key = fa.getNameAsString();
                } else if (vals.isEmpty() && Character.isUpperCase(n.getNameAsString().charAt(0))) {
                    key = n.getNameAsString(); // statically imported constant
                }
            }
            String template = key == null ? null : lookup(c.getViews(), key);
            if (template == null) {
                return null;
            }
            Map<String, String> vars = conventionVars(c, t, base, types);
            if (arg != null) {
                vars.put("arg", arg);
            }
            return fill(template, vars);
        }
        return null;
    }

    /** {classPath}, {voName} and the convention vars, with constructor super(...) literals applied. */
    static Map<String, String> conventionVars(AnalyzerProperties.ViewConvention c, TypeInfo t, TypeInfo base, TypeIndex types) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("classPath", classPath(t, types));
        String vo = "";
        if (base.getDeclaration() instanceof ClassOrInterfaceDeclaration bd && !bd.getTypeParameters().isEmpty()) {
            String fqn = t.getTypeBindings().get(bd.getTypeParameters().get(0).getNameAsString());
            if (fqn != null) {
                vo = Texts.simpleName(fqn);
                if (vo.length() > 2 && vo.toUpperCase(Locale.ROOT).endsWith("VO")) {
                    vo = vo.substring(0, vo.length() - 2);
                }
            }
        }
        v.put("voName", vo);
        List<Expression> superArgs = superArgs(t);
        c.getVars().forEach((k, tmpl) -> {
            Integer idx = c.getCtorArgs().get(k);
            String lit = idx != null && idx < superArgs.size() && superArgs.get(idx) instanceof StringLiteralExpr sl
                    && !sl.asString().isBlank() ? sl.asString() : null;
            v.put(k, lit != null ? lit : fill(tmpl, v));
        });
        return v;
    }

    /** Class-level @RequestMapping of the type (or nearest project supertype), without a trailing "/*" or "/". */
    private static String classPath(TypeInfo t, TypeIndex types) {
        for (TypeInfo a : types.selfAndProjectAncestors(t)) {
            if (a.getDeclaration() == null) {
                continue;
            }
            Optional<com.github.javaparser.ast.expr.AnnotationExpr> rm = Annotations.find(a.getDeclaration(), "RequestMapping");
            if (rm.isPresent()) {
                List<String> paths = Annotations.attr(rm.get(), "value", "path");
                if (!paths.isEmpty()) {
                    return paths.get(0).replaceAll("/\\*+$", "").replaceAll("/+$", "");
                }
            }
        }
        return "";
    }

    /** Arguments of the super(...) call of the first constructor that has one. */
    private static List<Expression> superArgs(TypeInfo t) {
        if (t.getDeclaration() == null) {
            return List.of();
        }
        for (ConstructorDeclaration cd : t.getDeclaration().getConstructors()) {
            for (ExplicitConstructorInvocationStmt st : cd.findAll(ExplicitConstructorInvocationStmt.class)) {
                if (!st.isThis()) {
                    return st.getArguments();
                }
            }
        }
        return List.of();
    }

    private static String lookup(Map<String, String> views, String key) {
        for (Map.Entry<String, String> e : views.entrySet()) {
            String k = e.getKey().replace("[", "").replace("]", "");
            if (k.equalsIgnoreCase(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    /** Replaces {name} placeholders and collapses repeated slashes. */
    static String fill(String template, Map<String, String> vars) {
        String out = template == null ? "" : template;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return out.replaceAll("(?<!:)/{2,}", "/");
    }

    /** Initializer and assignments of a local variable of the method. */
    private static List<Expression> localValues(MethodDeclaration md, String name) {
        List<Expression> out = new ArrayList<>();
        for (VariableDeclarator v : md.findAll(VariableDeclarator.class)) {
            if (v.getNameAsString().equals(name) && ownedBy(v, md)) {
                v.getInitializer().ifPresent(out::add);
            }
        }
        for (AssignExpr a : md.findAll(AssignExpr.class)) {
            if (a.getTarget() instanceof NameExpr n && n.getNameAsString().equals(name) && ownedBy(a, md)) {
                if (a.getOperator() == AssignExpr.Operator.ASSIGN) {
                    out.add(a.getValue());
                }
            }
        }
        return out;
    }

    private static Expression fieldInit(TypeDeclaration<?> td, String name) {
        if (td == null) {
            return null;
        }
        Optional<FieldDeclaration> f = td.getFieldByName(name);
        if (f.isEmpty()) {
            return null;
        }
        for (VariableDeclarator v : f.get().getVariables()) {
            if (v.getNameAsString().equals(name) && v.getInitializer().isPresent()) {
                return v.getInitializer().get();
            }
        }
        return null;
    }

    /** True when the node belongs to the method itself, not to a lambda or anonymous class in it. */
    private static boolean ownedBy(Node n, MethodDeclaration md) {
        for (Node p = n.getParentNode().orElse(null); p != null; p = p.getParentNode().orElse(null)) {
            if (p == md) {
                return true;
            }
            if (p instanceof LambdaExpr || p instanceof ObjectCreationExpr oc && oc.getAnonymousClassBody().isPresent()
                    || p instanceof MethodDeclaration) {
                return false;
            }
        }
        return false;
    }

    /** The handler declaration: in the type itself, else in the project supertype it was inherited from. */
    private static MethodDeclaration declaration(TypeInfo t, MethodFact m, TypeIndex types) {
        MethodDeclaration own = declaration(t.getDeclaration(), m);
        if (own != null && own.getBegin().map(p -> p.line).orElse(-1) == m.getBeginLine()) {
            return own;
        }
        for (TypeInfo a : types.selfAndProjectAncestors(t)) {
            if (a == t || a.getDeclaration() == null || m.getFilePath() == null || !m.getFilePath().equals(a.getFilePath())) {
                continue;
            }
            for (MethodDeclaration md : a.getDeclaration().getMethodsByName(m.getMethodName())) {
                if (md.getBegin().map(p -> p.line).orElse(-1) == m.getBeginLine()) {
                    return md;
                }
            }
        }
        return own;
    }

    private static MethodDeclaration declaration(TypeDeclaration<?> td, MethodFact m) {
        for (MethodDeclaration md : td.getMethods()) {
            if (md.getNameAsString().equals(m.getMethodName())
                    && md.getBegin().map(p -> p.line).orElse(-1) == m.getBeginLine()) {
                return md;
            }
        }
        return td.getMethodsByName(m.getMethodName()).stream()
                .filter(md -> md.getParameters().size() == m.getParamCount()).findFirst().orElse(null);
    }

}
