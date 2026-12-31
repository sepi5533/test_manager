package com.testmanager.analyzer.extract;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.resolution.types.ResolvedType;

/** Finds the static type of a call's receiver from source text first, then the SymbolSolver. */
public class ScopeResolver {

    /** typeName: qualified when known; projectType: set when it is a project type; field: the injected field. */
    public record Scope(String typeName, TypeInfo projectType, FieldInfo field) {
        static final Scope UNKNOWN = new Scope(null, null, null);
    }

    private final TypeIndex types;
    private final TypeNameResolver names;

    public ScopeResolver(TypeIndex types, TypeNameResolver names) {
        this.types = types;
        this.names = names;
    }

    public Scope resolve(MethodCallExpr call, MethodDeclaration md, TypeInfo encl, CompilationUnit cu) {
        if (call.getScope().isEmpty() || call.getScope().get().isThisExpr()) {
            return new Scope(encl.getFqn(), encl, null);
        }
        return resolve(call.getScope().get(), md, encl, cu);
    }

    /** The type an expression in front of "." or "::" stands for or evaluates to. */
    Scope resolve(Expression e, MethodDeclaration md, TypeInfo encl, CompilationUnit cu) {
        if (e.isThisExpr()) {
            return new Scope(encl.getFqn(), encl, null);
        }
        if (e.isTypeExpr()) { // the parser reads mapper::find like Type::find
            String text = e.asTypeExpr().getType().asString();
            return text.matches("\\w+") ? resolve(new NameExpr(text), md, encl, cu) : of(names.qualify(text, cu, encl.getFqn()), null);
        }
        if (e.isSuperExpr()) {
            return encl.getSuperTypes().isEmpty() ? Scope.UNKNOWN : of(encl.getSuperTypes().get(0), null);
        }
        if (e.isNameExpr()) {
            String n = e.asNameExpr().getNameAsString();
            String local = localType(md, n);
            if (local != null) {
                String bound = bound(encl, local);
                return of(bound != null ? bound : names.qualify(local, cu, encl.getFqn()), null);
            }
            FieldInfo f = types.findField(encl, n);
            if (f != null) {
                return of(fieldType(encl, f), f);
            }
            String provided = provided(varInitializer(md, n), encl, cu);
            if (provided != null) {
                return of(provided, null);
            }
            if (Character.isUpperCase(n.charAt(0))) { // static call: Type.method()
                return of(names.qualify(n, cu, encl.getFqn()), null);
            }
        }
        if (e.isFieldAccessExpr()) {
            FieldAccessExpr fa = e.asFieldAccessExpr();
            if (fa.getScope().isThisExpr()) {
                FieldInfo f = types.findField(encl, fa.getNameAsString());
                if (f != null) {
                    return of(fieldType(encl, f), f);
                }
            } else if (Character.isUpperCase(fa.getNameAsString().charAt(0))) { // pkg.Type.method()
                return of(names.qualify(fa.toString(), cu, encl.getFqn()), null);
            }
        }
        if (e.isMethodCallExpr()) {
            String provided = provided(e, encl, cu);
            if (provided != null) {
                return of(provided, null);
            }
            Scope accessor = accessorReturn(e.asMethodCallExpr(), md, encl, cu);
            if (accessor != null) {
                return accessor;
            }
        }
        try {
            ResolvedType rt = e.calculateResolvedType();
            if (rt.isReferenceType()) {
                return of(rt.asReferenceType().getQualifiedName(), null);
            }
        } catch (Exception | StackOverflowError ignore) {
            // unknown receiver type
        }
        return Scope.UNKNOWN;
    }

    /**
     * "x.getFoo().bar()": when getFoo() is a Lombok getter or a record accessor that the SymbolSolver
     * cannot see, the receiver type is the declared type of field "foo".
     */
    private Scope accessorReturn(MethodCallExpr inner, MethodDeclaration md, TypeInfo encl, CompilationUnit cu) {
        if (!inner.getArguments().isEmpty()) {
            return null;
        }
        Scope owner = resolve(inner, md, encl, cu);
        if (owner.projectType() == null) {
            return null;
        }
        String name = inner.getNameAsString();
        String field = name;
        if (name.length() > 3 && name.startsWith("get") && Character.isUpperCase(name.charAt(3))) {
            field = Character.toLowerCase(name.charAt(3)) + name.substring(4);
        } else if (name.length() > 2 && name.startsWith("is") && Character.isUpperCase(name.charAt(2))) {
            field = Character.toLowerCase(name.charAt(2)) + name.substring(3);
        } else if (!"RECORD".equals(owner.projectType().getKind())) {
            return null;
        }
        for (TypeInfo t : types.selfAndProjectAncestors(owner.projectType())) {
            if (t.getMethods().stream().anyMatch(m -> m.getMethodName().equals(name) && m.getParamCount() == 0)) {
                return null; // a real getter: leave it to the SymbolSolver
            }
        }
        FieldInfo f = types.findField(owner.projectType(), field);
        return f == null ? null : of(f.qualifiedType(), null);
    }

    /**
     * The bean type T behind {@code provider.getObject()} of a field {@code ObjectProvider<T>} (ObjectFactory, Provider): the
     * library is often not on the class path of the analysis, so the SymbolSolver cannot tell.
     */
    private String provided(Expression e, TypeInfo encl, CompilationUnit cu) {
        if (e == null || !e.isMethodCallExpr() || !PROVIDER_GETTERS.contains(e.asMethodCallExpr().getNameAsString())) {
            return null;
        }
        Expression scope = e.asMethodCallExpr().getScope().orElse(null);
        String field = scope == null ? null : scope.isNameExpr() ? scope.asNameExpr().getNameAsString()
                : scope.isFieldAccessExpr() && scope.asFieldAccessExpr().getScope().isThisExpr() ? scope.asFieldAccessExpr().getNameAsString() : null;
        FieldInfo f = field == null ? null : types.findField(encl, field);
        java.util.regex.Matcher m = f == null || f.typeText() == null ? null : PROVIDER.matcher(f.typeText());
        return m != null && m.matches() ? names.qualify(m.group(1), cu, encl.getFqn()) : null;
    }

    private static final java.util.Set<String> PROVIDER_GETTERS = java.util.Set.of("getObject", "getIfAvailable", "getIfUnique", "get");
    private static final java.util.regex.Pattern PROVIDER = java.util.regex.Pattern.compile("(?:[\\w.]*\\.)?(?:ObjectProvider|ObjectFactory|Provider)<\\s*([\\w.]+)\\s*>");

    /** Initializer of a local variable declared with {@code var}. */
    private static Expression varInitializer(MethodDeclaration md, String name) {
        for (VariableDeclarator v : md.findAll(VariableDeclarator.class)) {
            if (v.getNameAsString().equals(name) && v.getType().isVarType()) {
                return v.getInitializer().orElse(null);
            }
        }
        return null;
    }

    /** Declared type of a field, a type variable of a generic supertype replaced by the binding of encl. */
    private static String fieldType(TypeInfo encl, FieldInfo f) {
        String bound = bound(encl, f.typeText());
        return bound != null ? bound : f.qualifiedType();
    }

    /** Binding in encl of a type variable such as "S" (null when the text is not a bound variable). */
    static String bound(TypeInfo encl, String typeText) {
        if (typeText == null || encl.getTypeBindings().isEmpty()) {
            return null;
        }
        String base = JavaFactExtractor.baseName(typeText);
        return base == null ? null : encl.getTypeBindings().get(base);
    }

    private Scope of(String typeName, FieldInfo field) {
        return new Scope(typeName, types.get(typeName), field);
    }

    private static String localType(MethodDeclaration md, String name) {
        for (Parameter p : md.findAll(Parameter.class)) {
            if (p.getNameAsString().equals(name) && !p.getType().isUnknownType() && !p.getType().isVarType()) {
                return p.getType().asString();
            }
        }
        for (VariableDeclarator v : md.findAll(VariableDeclarator.class)) {
            if (v.getNameAsString().equals(name) && !v.getType().isVarType()) {
                return v.getType().asString();
            }
        }
        return null;
    }
}
