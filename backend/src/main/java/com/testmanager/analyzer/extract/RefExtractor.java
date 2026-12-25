package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.testmanager.analyzer.model.MemberRefFact;
import com.testmanager.analyzer.model.MethodFact;

/**
 * Uses of project type members inside a method body that are not method calls (impact analysis, member level): constructor
 * calls, field / constant / enum constant accesses and method references. Lets a change of one record component, field or
 * constructor reach only the methods that use it instead of every method of the file.
 *
 * <p>Pure name matching on the parsed tree (no SymbolSolver): a bare name is a field when no parameter or local variable of
 * the method has that name; a qualified name is a field when its scope is a project type, or a variable or field whose type is
 * a project type, and that type (or a project supertype or an enclosing type) declares it.
 */
public final class RefExtractor {

    public static final String NEW = "NEW";
    public static final String FIELD = "FIELD";
    public static final String MREF = "MREF";

    private final TypeIndex types;
    private final TypeNameResolver names;
    private final LongSupplier ids;
    private final Map<TypeInfo, Set<String>> enumConstants = new HashMap<>();

    public RefExtractor(TypeIndex types, TypeNameResolver names, LongSupplier ids) {
        this.types = types;
        this.names = names;
        this.ids = ids;
    }

    public List<MemberRefFact> extract(MethodFact m, MethodDeclaration md, TypeInfo encl) {
        if (md.getBody().isEmpty()) {
            return List.of();
        }
        CompilationUnit cu = md.findCompilationUnit().orElse(encl.getCompilationUnit());
        // the type the code was written in (an inherited copy is analyzed in a subtype, its names are the supertype's)
        TypeInfo home = encl;
        if (md.getParentNode().orElse(null) instanceof com.github.javaparser.ast.body.TypeDeclaration<?> td) {
            TypeInfo t = td.getFullyQualifiedName().map(f -> types.get(f)).orElse(null);
            if (t != null) {
                home = t;
            }
        }
        Map<String, String> locals = locals(md);
        Map<String, MemberRefFact> out = new LinkedHashMap<>();

        for (ObjectCreationExpr oc : md.findAll(ObjectCreationExpr.class)) {
            String t = names.qualify(oc.getType().getNameWithScope(), cu, home.getFqn());
            if (t != null && types.contains(t)) {
                add(out, m, NEW, t, "<init>", oc.getArguments().size(), oc);
            }
        }
        for (MethodReferenceExpr mr : md.findAll(MethodReferenceExpr.class)) {
            if (mr.getScope() instanceof TypeExpr te) {
                String t = names.qualify(te.getType().asString(), cu, home.getFqn());
                if (t != null && types.contains(t)) {
                    if ("new".equals(mr.getIdentifier())) {
                        add(out, m, NEW, t, "<init>", null, mr);
                    } else {
                        add(out, m, MREF, t, mr.getIdentifier(), null, mr);
                    }
                }
            }
        }
        for (FieldAccessExpr fa : md.findAll(FieldAccessExpr.class)) {
            String scopeType = typeOf(fa.getScope(), locals, home, cu);
            TypeInfo st = scopeType == null ? null : types.get(scopeType);
            TypeInfo owner = st == null ? null : declaring(st, fa.getNameAsString());
            if (owner != null) {
                add(out, m, FIELD, owner.getFqn(), fa.getNameAsString(), null, fa);
            }
        }
        for (NameExpr ne : md.findAll(NameExpr.class)) {
            String name = ne.getNameAsString();
            // a name in front of a call or access counts too (repo.save(): the method uses the field repo); a type name
            // there (Foo.bar()) is no field and is skipped by the lookup
            if (locals.containsKey(name) || inSwitchLabel(ne)) {
                continue;
            }
            TypeInfo owner = fieldOwner(home, name);
            if (owner == null) {
                owner = staticImportOwner(cu, name);
            }
            if (owner != null) {
                add(out, m, FIELD, owner.getFqn(), name, null, ne);
            }
        }
        return new ArrayList<>(out.values());
    }

    private void add(Map<String, MemberRefFact> out, MethodFact m, String kind, String type, String member, Integer argc, Node at) {
        String k = kind + "|" + type + "|" + member + "|" + argc;
        if (out.containsKey(k)) {
            return;
        }
        MemberRefFact r = new MemberRefFact();
        r.setRefId(ids.getAsLong());
        r.setMethodId(m.getMethodId());
        r.setRefKind(kind);
        r.setTargetType(type);
        r.setMemberName(member);
        r.setArgCount(argc);
        r.setLineNo(at.getBegin().map(p -> p.line).orElse(0));
        out.put(k, r);
    }

    /** Parameters and local variables of the method (lambda, catch and pattern variables included): name → declared type. */
    private static Map<String, String> locals(MethodDeclaration md) {
        Map<String, String> out = new HashMap<>();
        for (Parameter p : md.findAll(Parameter.class)) {
            out.putIfAbsent(p.getNameAsString(), p.getType().asString());
        }
        for (VariableDeclarator v : md.findAll(VariableDeclarator.class)) {
            out.putIfAbsent(v.getNameAsString(), v.getType().asString());
        }
        for (TypePatternExpr t : md.findAll(TypePatternExpr.class)) {
            out.putIfAbsent(t.getNameAsString(), t.getType().asString());
        }
        // lambda parameters without a type: name only ("var" never qualifies to a project type)
        for (com.github.javaparser.ast.expr.LambdaExpr l : md.findAll(com.github.javaparser.ast.expr.LambdaExpr.class)) {
            l.getParameters().forEach(p -> out.putIfAbsent(p.getNameAsString(), "var"));
        }
        return out;
    }

    /** The project type an expression stands for or evaluates to, when it can be told without the SymbolSolver. */
    private String typeOf(Expression e, Map<String, String> locals, TypeInfo home, CompilationUnit cu) {
        if (e instanceof ThisExpr t) {
            if (t.getTypeName().isPresent()) {
                return names.qualify(t.getTypeName().get().asString(), cu, home.getFqn());
            }
            return home.getFqn();
        }
        if (e instanceof NameExpr n) {
            String name = n.getNameAsString();
            String local = locals.get(name);
            if (local != null) {
                return qualifyProject(local, cu, home);
            }
            TypeInfo owner = fieldOwner(home, name);
            if (owner != null) {
                FieldInfo f = owner.getFields().get(name);
                return f == null ? null : projectOrNull(f.qualifiedType());
            }
            return Character.isUpperCase(name.charAt(0)) ? qualifyProject(name, cu, home) : null;
        }
        if (e instanceof FieldAccessExpr fa) {
            // Outer.Inner (a type) or obj.field (a field whose type is a project type)
            String text = fa.toString();
            if (Character.isUpperCase(fa.getNameAsString().charAt(0))) {
                String q = qualifyProject(text, cu, home);
                if (q != null) {
                    return q;
                }
            }
            String scope = typeOf(fa.getScope(), locals, home, cu);
            TypeInfo st = scope == null ? null : types.get(scope);
            TypeInfo owner = st == null ? null : declaring(st, fa.getNameAsString());
            FieldInfo f = owner == null ? null : owner.getFields().get(fa.getNameAsString());
            return f == null ? null : projectOrNull(f.qualifiedType());
        }
        return null;
    }

    private String qualifyProject(String typeText, CompilationUnit cu, TypeInfo home) {
        String q = names.qualify(typeText, cu, home.getFqn());
        return projectOrNull(q);
    }

    private String projectOrNull(String fqn) {
        if (fqn == null) {
            return null;
        }
        String raw = TypeNameResolver.rawName(fqn);
        return raw != null && types.contains(raw) ? raw : null;
    }

    /** The type in t's project supertypes that declares the field or enum constant, else null. */
    private TypeInfo declaring(TypeInfo t, String name) {
        for (TypeInfo a : types.selfAndProjectAncestors(t)) {
            if (a.getFields().containsKey(name) && !"log".equals(name) || enumConstants(a).contains(name)) {
                return a;
            }
        }
        return null;
    }

    /** A bare name: a field of the type, of its project supertypes or of an enclosing type. */
    private TypeInfo fieldOwner(TypeInfo home, String name) {
        for (TypeInfo c = home; c != null; c = outer(c)) {
            TypeInfo d = declaring(c, name);
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    private TypeInfo outer(TypeInfo t) {
        String f = t.getFqn();
        int i = f.lastIndexOf('.');
        return i < 0 ? null : types.get(f.substring(0, i));
    }

    private TypeInfo staticImportOwner(CompilationUnit cu, String name) {
        if (cu == null) {
            return null;
        }
        for (ImportDeclaration imp : cu.getImports()) {
            if (!imp.isStatic()) {
                continue;
            }
            String typeName = imp.isAsterisk() ? imp.getNameAsString()
                    : imp.getName().getIdentifier().equals(name) ? imp.getName().getQualifier().map(Object::toString).orElse(null) : null;
            TypeInfo t = typeName == null ? null : types.get(typeName);
            TypeInfo d = t == null ? null : declaring(t, name);
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    private Set<String> enumConstants(TypeInfo t) {
        return enumConstants.computeIfAbsent(t, k -> {
            Set<String> s = new HashSet<>();
            if (k.getDeclaration() instanceof EnumDeclaration e) {
                e.getEntries().forEach(c -> s.add(c.getNameAsString()));
            }
            return s;
        });
    }

    /** case APPROVED: an enum constant of the switch selector's type, which is not known here. */
    private static boolean inSwitchLabel(NameExpr ne) {
        return ne.getParentNode().orElse(null) instanceof SwitchEntry se && se.getLabels().contains(ne);
    }
}
