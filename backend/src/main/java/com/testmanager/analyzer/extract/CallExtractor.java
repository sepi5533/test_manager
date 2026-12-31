package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

import com.github.javaparser.Position;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.CallKind;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ResolveStatus;

/**
 * CallExtractor of design 4.3: resolves each MethodCallExpr with the SymbolSolver and falls back
 * to type/name matching when a symbol cannot be resolved (PARSE-002). Interface calls are narrowed
 * to an implementation by {@link ImplResolver} (PARSE-003 when still ambiguous). A method reference (mapper::find) to a
 * project method is a call too: whoever gets it runs it for this method.
 */
public class CallExtractor {

    private static final Set<String> OBJECT_METHODS = Set.of("equals", "hashCode", "toString", "getClass",
            "notify", "notifyAll", "wait", "clone", "finalize");
    private static final Set<String> ENUM_METHODS = Set.of("values", "valueOf", "name", "ordinal", "compareTo",
            "getDeclaringClass", "describeConstable");
    private static final Pattern ACCESSOR = Pattern.compile("^(get|set|is)[A-Z].*");

    private final TypeIndex types;
    private final Map<String, MethodFact> byKey;
    /** Control flow only: skips the SymbolSolver for calls of inherited copies (no stack trace). */
    private static final RuntimeException SUBTYPE_CONTEXT = new RuntimeException("subtype context", null, false, false) {
    };
    private final ScopeResolver scopes;
    private final ImplResolver impls;
    private final CallKindClassifier kinds;
    private final LongSupplier ids;
    private final IssueCollector issues;

    public CallExtractor(TypeIndex types, TypeNameResolver names, Map<String, MethodFact> byKey, Map<String, String> externalCalls,
                         LongSupplier ids, IssueCollector issues) {
        this.types = types;
        this.byKey = byKey;
        this.scopes = new ScopeResolver(types, names);
        this.impls = new ImplResolver(types);
        this.kinds = new CallKindClassifier(types, externalCalls);
        this.ids = ids;
        this.issues = issues;
    }

    public List<CallFact> extract(MethodFact caller, MethodDeclaration md, TypeInfo encl) {
        List<Expression> calls = new ArrayList<>(md.findAll(MethodCallExpr.class));
        calls.addAll(md.findAll(MethodReferenceExpr.class));
        calls.sort(Comparator.comparing(CallExtractor::position));
        List<CallFact> out = new ArrayList<>(calls.size());
        for (Expression e : calls) {
            CallFact c = e instanceof MethodCallExpr call ? one(caller, md, encl, call, out.size() + 1)
                    : reference(caller, md, encl, (MethodReferenceExpr) e, out.size() + 1);
            if (c != null) {
                out.add(c);
            }
        }
        return out;
    }

    /** Where the name of the called method is. */
    private static Position position(Expression e) {
        return (e instanceof MethodCallExpr c ? c.getName().getBegin() : e.getEnd()).orElse(Position.HOME);
    }

    /** A method reference to a method of the project, null for any other (String::trim, Row::new, a record component). */
    private CallFact reference(MethodFact caller, MethodDeclaration md, TypeInfo encl, MethodReferenceExpr ref, int seq) {
        String name = ref.getIdentifier();
        if ("new".equals(name)) {
            return null;
        }
        ScopeResolver.Scope scope = scopes.resolve(ref.getScope(), md, encl, md.findCompilationUnit().orElse(encl.getCompilationUnit()));
        TypeInfo type = scope.projectType();
        MethodFact callee = null;
        ResolveStatus status = ResolveStatus.INFERRED;
        if (type == null) {
            try { // a receiver only the SymbolSolver knows (var, a lambda parameter)
                ResolvedMethodDeclaration r = ref.resolve();
                type = types.get(r.declaringType().getQualifiedName());
                callee = byKey.get(MethodKeys.keyOf(r));
                status = callee == null ? status : ResolveStatus.RESOLVED;
            } catch (Exception | StackOverflowError e) {
                return null;
            }
        }
        List<MethodFact> candidates = type == null || callee != null ? List.of() : named(type, name, -1);
        if (callee == null && candidates.isEmpty()) {
            return null;
        }
        String reason = "method reference";
        if (callee == null && candidates.size() == 1) {
            callee = candidates.get(0);
        } else if (callee == null) {
            status = ResolveStatus.AMBIGUOUS;
            reason = "method reference, overloaded: " + candidates.size() + " candidates";
        }
        CallFact c = new CallFact();
        c.setCallId(ids.getAsLong());
        c.setCallerMethodId(caller.getMethodId());
        c.setCallSeq(seq);
        c.setCalleeName(name);
        c.setArgCount(callee == null ? 0 : callee.getParamCount());
        c.setScopeText(Texts.cut(ref.getScope().toString(), 500));
        c.setLineNo(ref.getEnd().map(p -> p.line).orElse(0));
        flags(c, ref, md);
        finish(c, caller, scope, type.getFqn(), callee, null, status, reason, candidates, null);
        return c;
    }

    private CallFact one(MethodFact caller, MethodDeclaration md, TypeInfo encl, MethodCallExpr call, int seq) {
        CompilationUnit cu = md.findCompilationUnit().orElse(encl.getCompilationUnit());
        String name = call.getNameAsString();
        int argc = call.getArguments().size();

        CallFact c = new CallFact();
        c.setCallId(ids.getAsLong());
        c.setCallerMethodId(caller.getMethodId());
        c.setCallSeq(seq);
        c.setCalleeName(name);
        c.setArgCount(argc);
        c.setScopeText(call.getScope().map(s -> Texts.cut(s.toString(), 500)).orElse(null));
        c.setLineNo(call.getBegin().map(p -> p.line).orElse(0));
        flags(c, call, md);

        ScopeResolver.Scope scope = scopes.resolve(call, md, encl, cu);
        MethodFact callee = null;
        String resolvedKey = null;
        String typeName = scope.typeName();
        CallKind forced = null;
        ResolveStatus status;
        String reason = null;
        List<MethodFact> candidates = List.of();

        // an inherited copy (method declared in a supertype, analyzed in the subtype encl): resolve the
        // receiver from the subtype context (overrides, bound type variables) instead of the SymbolSolver,
        // which only knows the supertype declaration
        boolean inheritedCopy = md.findAncestor(TypeDeclaration.class).map(d -> d != encl.getDeclaration()).orElse(false);
        // also any receiver declared with a type variable that encl binds (field "S service" -> FooService)
        boolean boundReceiver = scope.field() != null && ScopeResolver.bound(encl, scope.field().typeText()) != null;
        boolean viaScope = (inheritedCopy || boundReceiver) && scope.projectType() != null
                && call.getScope().map(s -> !s.isSuperExpr()).orElse(true);
        try {
            if (viaScope) {
                throw SUBTYPE_CONTEXT;
            }
            ResolvedMethodDeclaration r = call.resolve();
            typeName = r.declaringType().getQualifiedName();
            status = ResolveStatus.RESOLVED;
            try {
                resolvedKey = MethodKeys.keyOf(r);
                callee = byKey.get(resolvedKey);
            } catch (Exception | StackOverflowError e) {
                resolvedKey = null;
            }
            if (callee == null && types.contains(typeName)) {
                candidates = named(types.get(typeName), name, argc);
                if (candidates.size() == 1) {
                    callee = candidates.get(0);
                }
            }
        } catch (Exception | StackOverflowError e) {
            if (scope.projectType() != null) {
                candidates = named(scope.projectType(), name, argc);
                if (candidates.size() == 1) {
                    callee = candidates.get(0);
                    status = ResolveStatus.INFERRED;
                } else if (candidates.size() > 1) {
                    status = ResolveStatus.AMBIGUOUS;
                    reason = "overloaded: " + candidates.size() + " candidates";
                } else if ((forced = implicitMember(scope.projectType(), name, argc)) != null) {
                    status = ResolveStatus.INFERRED;
                } else if (call.getScope().isEmpty() && staticImport(cu, name) != null) {
                    typeName = staticImport(cu, name);
                    status = ResolveStatus.INFERRED;
                    reason = "static import";
                } else if (hasExternalAncestor(scope.projectType())) {
                    status = ResolveStatus.INFERRED; // inherited from a library supertype
                    forced = scope.projectType().isSpringDataRepository() ? CallKind.JPA_REPO : CallKind.EXTERNAL;
                    reason = "inherited from external supertype";
                } else {
                    status = ResolveStatus.UNRESOLVED;
                    reason = "method not found in " + scope.projectType().getFqn();
                }
            } else if (scope.typeName() != null) {
                status = ResolveStatus.INFERRED;
                reason = "receiver type from declaration";
            } else {
                status = ResolveStatus.UNRESOLVED;
                reason = "receiver type unknown: " + rootCause(e);
            }
        }

        finish(c, caller, scope, typeName, callee, resolvedKey, status, reason, candidates, forced);
        if (c.getCallKind() == CallKind.MAPPER && c.getCallee() == null && argc > 0 && call.getArgument(0) instanceof StringLiteralExpr s) {
            c.setSqlKeyHint(s.asString()); // sqlSession.selectOne("ns.id", ...)
        }
        return c;
    }

    /** Narrows an interface method to its implementation and fills in what the call reaches. */
    private void finish(CallFact c, MethodFact caller, ScopeResolver.Scope scope, String typeName, MethodFact callee, String resolvedKey,
                        ResolveStatus status, String reason, List<MethodFact> candidates, CallKind forced) {
        String name = c.getCalleeName();
        if (callee != null && callee.isAbstractMethod()) {
            TypeInfo owner = types.get(callee.getClassFqn());
            if (owner != null && !owner.isMapper() && !owner.isSpringDataRepository() && !owner.isFeignClient()) {
                ImplResolver.Result ir = impls.resolve(callee, scope.field());
                if (ir.chosen() != null) {
                    callee = ir.chosen();
                    c.setImplResolve(ir.rule());
                } else if (ir.candidates().size() > 1) {
                    status = ResolveStatus.AMBIGUOUS;
                    candidates = ir.candidates();
                    reason = "multiple implementations: " + candidates.size();
                }
            }
        }

        CallKind kind = forced != null ? forced : kinds.classify(callee, scope.projectType(), typeName, name);
        c.setCallKind(kind);
        c.setResolveStatus(status);
        c.setScopeType(Texts.cut(typeName, 500));
        c.setCallee(callee);
        c.setCalleeMethodId(callee == null ? null : callee.getMethodId());
        String key = callee != null ? callee.getMethodKey()
                : resolvedKey != null ? resolvedKey
                : (typeName == null ? "?" : typeName) + "#" + name + "(" + c.getArgCount() + ")";
        c.setCalleeKey(Texts.cutBytes(key, 4000));
        if (candidates.size() > 1) {
            c.setCandidatesJson(JsonUtil.toJson(candidates.stream().map(MethodFact::getMethodKey).toList()));
        }
        c.setUnresolvedReason(Texts.cut(reason, 500));

        if (status == ResolveStatus.UNRESOLVED) {
            issues.warn(ErrorCode.PARSE_002, Texts.cut(name + "(): " + reason, 1000), caller.getFilePath(),
                    c.getLineNo(), caller.getMethodKey());
        } else if (status == ResolveStatus.AMBIGUOUS) {
            issues.warn(ErrorCode.PARSE_003, Texts.cut(name + "(): " + reason, 1000), caller.getFilePath(),
                    c.getLineNo(), caller.getMethodKey());
        }
    }

    /** Methods of the name, the nearest declaration first; argc -1: any number of arguments. */
    private List<MethodFact> named(TypeInfo t, String name, int argc) {
        List<MethodFact> list = new ArrayList<>();
        for (TypeInfo ti : types.selfAndProjectAncestors(t)) {
            for (MethodFact m : ti.getMethods()) {
                if (m.getMethodName().equals(name) && (argc < 0 || m.getParamCount() == argc)) {
                    list.add(m);
                }
            }
            if (!list.isEmpty()) {
                return list; // nearest declaration wins (override)
            }
        }
        return list;
    }

    /** Members the compiler or Lombok generates: Object/Enum methods, record and Lombok accessors. */
    private CallKind implicitMember(TypeInfo t, String name, int argc) {
        if (OBJECT_METHODS.contains(name)) {
            return CallKind.EXTERNAL;
        }
        if ("ENUM".equals(t.getKind()) && ENUM_METHODS.contains(name)) {
            return CallKind.EXTERNAL;
        }
        if ("RECORD".equals(t.getKind()) && argc == 0 && t.getRecordComponents().contains(name)) {
            return CallKind.ACCESSOR;
        }
        if (ACCESSOR.matcher(name).matches() && argc <= 1
                && types.selfAndProjectAncestors(t).stream().anyMatch(TypeInfo::isLombokAccessors)) {
            return CallKind.ACCESSOR;
        }
        if ("builder".equals(name) || "build".equals(name) || "toBuilder".equals(name)) {
            return CallKind.ACCESSOR; // Lombok @Builder
        }
        return null;
    }

    private boolean hasExternalAncestor(TypeInfo t) {
        return types.ancestors(t.getFqn()).stream().anyMatch(a -> !types.contains(a));
    }

    private static String staticImport(CompilationUnit cu, String name) {
        if (cu == null) {
            return null;
        }
        for (ImportDeclaration imp : cu.getImports()) {
            if (!imp.isStatic()) {
                continue;
            }
            if (imp.isAsterisk()) {
                return imp.getNameAsString();
            }
            if (imp.getName().getIdentifier().equals(name)) {
                return imp.getName().getQualifier().map(Object::toString).orElse(null);
            }
        }
        return null;
    }

    private static void flags(CallFact c, Expression call, MethodDeclaration md) {
        Node n = call.getParentNode().orElse(null);
        while (n != null && n != md) {
            if (n instanceof ForStmt || n instanceof ForEachStmt || n instanceof WhileStmt || n instanceof DoStmt) {
                c.setInLoop(true);
            } else if (n instanceof CatchClause) {
                c.setInCatch(true);
            } else if (n instanceof IfStmt || n instanceof SwitchEntry || n instanceof ConditionalExpr) {
                c.setInBranch(true);
            }
            n = n.getParentNode().orElse(null);
        }
    }

    private static String rootCause(Throwable e) {
        String s = e.getClass().getSimpleName();
        return e.getMessage() == null ? s : s + " " + e.getMessage().lines().findFirst().orElse("");
    }
}
