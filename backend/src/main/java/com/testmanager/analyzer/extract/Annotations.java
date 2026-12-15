package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;

/** Annotation matching by simple name and FQN (design 4.2) and attribute reading. */
public final class Annotations {

    private Annotations() {
    }

    public static String simpleName(AnnotationExpr a) {
        return a.getName().getIdentifier();
    }

    /** True when the annotation, written as simple name or FQN, matches one of the names (simple or FQN). */
    public static boolean matches(AnnotationExpr a, Collection<String> names) {
        String written = a.getNameAsString();
        String simple = simpleName(a);
        for (String n : names) {
            if (n.equals(written) || n.equals(simple)) {
                return true;
            }
            if (n.contains(".") && !written.contains(".") && n.endsWith("." + simple)) {
                return true;
            }
        }
        return false;
    }

    public static Optional<AnnotationExpr> find(NodeWithAnnotations<?> node, Collection<String> names) {
        return node.getAnnotations().stream().filter(a -> matches(a, names)).findFirst();
    }

    public static Optional<AnnotationExpr> find(NodeWithAnnotations<?> node, String... names) {
        return find(node, List.of(names));
    }

    public static boolean has(NodeWithAnnotations<?> node, String... names) {
        return find(node, names).isPresent();
    }

    /** Attribute name → values. A single-member annotation's value is stored under "value". */
    public static Map<String, List<String>> attributes(AnnotationExpr a) {
        Map<String, List<String>> map = new LinkedHashMap<>();
        if (a instanceof SingleMemberAnnotationExpr s) {
            map.put("value", values(s.getMemberValue()));
        } else if (a instanceof NormalAnnotationExpr n) {
            for (MemberValuePair p : n.getPairs()) {
                map.put(p.getNameAsString(), values(p.getValue()));
            }
        }
        return map;
    }

    /** First non-empty value among the given attribute names (e.g. "value", "path"). */
    public static List<String> attr(AnnotationExpr a, String... keys) {
        Map<String, List<String>> attrs = attributes(a);
        for (String k : keys) {
            List<String> v = attrs.get(k);
            if (v != null && !v.isEmpty()) {
                return v;
            }
        }
        return List.of();
    }

    static List<String> values(Expression e) {
        List<String> out = new ArrayList<>();
        if (e instanceof ArrayInitializerExpr arr) {
            arr.getValues().forEach(v -> out.addAll(values(v)));
        } else if (e instanceof StringLiteralExpr s) {
            out.add(s.asString());
        } else if (e instanceof TextBlockLiteralExpr t) {
            out.add(t.asString());
        } else if (e instanceof FieldAccessExpr f) {
            String c = constant(f, 0);
            out.add(c != null ? c : f.getNameAsString()); // Routes.BASE -> its value; RequestMethod.POST -> POST
        } else if (e instanceof NameExpr n) {
            String c = constant(n, 0);
            out.add(c != null ? c : n.getNameAsString()); // API -> "/api/v1/..." when a String constant
        } else if (e instanceof BinaryExpr b && b.getOperator() == BinaryExpr.Operator.PLUS) {
            List<String> l = values(b.getLeft());
            List<String> r = values(b.getRight());
            out.add(String.join("", l) + String.join("", r));
        } else {
            out.add(e.toString());
        }
        return out;
    }

    // ------------------------------------------------------------ compile-time String constants

    private static final int MAX_CONSTANT_DEPTH = 8;

    /**
     * Value of a String constant reference ({@code API}, {@code Routes.BASE}) when it can be computed from literals,
     * other constants and {@code +}; null otherwise (the caller keeps the name, e.g. {@code RequestMethod.POST}).
     * Fields of the enclosing types and of types in the same file are found directly, others through the symbol solver.
     */
    static String constant(Expression ref, int depth) {
        if (depth > MAX_CONSTANT_DEPTH) {
            return null;
        }
        VariableDeclarator v = constantField(ref);
        if (v == null || v.getInitializer().isEmpty()) {
            return null;
        }
        return constString(v.getInitializer().get(), depth + 1);
    }

    private static String constString(Expression e, int depth) {
        if (e instanceof StringLiteralExpr s) {
            return s.asString();
        }
        if (e instanceof TextBlockLiteralExpr t) {
            return t.asString();
        }
        if (e instanceof CharLiteralExpr c) {
            return String.valueOf(c.asChar());
        }
        if (e instanceof IntegerLiteralExpr i) {
            return i.getValue();
        }
        if (e instanceof EnclosedExpr p) {
            return constString(p.getInner(), depth);
        }
        if (e instanceof BinaryExpr b && b.getOperator() == BinaryExpr.Operator.PLUS) {
            String l = constString(b.getLeft(), depth);
            String r = l == null ? null : constString(b.getRight(), depth);
            return r == null ? null : l + r;
        }
        if (e instanceof NameExpr || e instanceof FieldAccessExpr) {
            return constant(e, depth);
        }
        return null;
    }

    /** The final (or interface) field a name refers to, or null. */
    private static VariableDeclarator constantField(Expression ref) {
        String name = ref instanceof NameExpr n ? n.getNameAsString()
                : ref instanceof FieldAccessExpr f ? f.getNameAsString() : null;
        if (name == null) {
            return null;
        }
        if (ref instanceof NameExpr) {
            for (Node p = ref.getParentNode().orElse(null); p != null; p = p.getParentNode().orElse(null)) {
                if (p instanceof TypeDeclaration<?> t) {
                    VariableDeclarator v = finalField(t, name);
                    if (v != null) {
                        return v;
                    }
                }
            }
        } else if (ref instanceof FieldAccessExpr f) {
            String scope = f.getScope().toString();
            String typeName = scope.substring(scope.lastIndexOf('.') + 1);
            VariableDeclarator v = ref.findCompilationUnit().flatMap(cu -> cu.findAll(TypeDeclaration.class).stream()
                    .filter(t -> t.getNameAsString().equals(typeName)).map(t -> finalField(t, name))
                    .filter(java.util.Objects::nonNull).findFirst()).orElse(null);
            if (v != null) {
                return v;
            }
        }
        try { // another file: symbol solver (no solver or not resolvable: null)
            var d = ref instanceof NameExpr n ? n.resolve() : ((FieldAccessExpr) ref).resolve();
            if (d.isField() && d.toAst().orElse(null) instanceof FieldDeclaration fd) {
                return fd.getVariables().stream().filter(x -> x.getNameAsString().equals(name)).findFirst()
                        .filter(x -> isConstant(fd)).orElse(null);
            }
        } catch (Exception | StackOverflowError e) {
            // unresolved: keep the name
        }
        return null;
    }

    private static VariableDeclarator finalField(TypeDeclaration<?> t, String name) {
        return t.getFieldByName(name).filter(Annotations::isConstant)
                .flatMap(fd -> fd.getVariables().stream().filter(x -> x.getNameAsString().equals(name)).findFirst())
                .orElse(null);
    }

    private static boolean isConstant(FieldDeclaration fd) {
        boolean inInterface = fd.getParentNode().orElse(null) instanceof com.github.javaparser.ast.body.ClassOrInterfaceDeclaration c
                && c.isInterface();
        return fd.isFinal() || inInterface;
    }

    /** [{"name":"PostMapping","attrs":{"value":["/issue"]}}, ...] as a list for JSON. */
    public static List<Map<String, Object>> describe(NodeWithAnnotations<?> node) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (AnnotationExpr a : node.getAnnotations()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", a.getNameAsString());
            Map<String, List<String>> attrs = attributes(a);
            if (!attrs.isEmpty()) {
                m.put("attrs", attrs);
            }
            list.add(m);
        }
        return list;
    }
}
