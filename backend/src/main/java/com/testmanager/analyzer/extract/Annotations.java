package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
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
            out.add(f.getNameAsString()); // RequestMethod.POST -> POST
        } else if (e instanceof NameExpr n) {
            out.add(n.getNameAsString());
        } else if (e instanceof BinaryExpr b && b.getOperator() == BinaryExpr.Operator.PLUS) {
            List<String> l = values(b.getLeft());
            List<String> r = values(b.getRight());
            out.add(String.join("", l) + String.join("", r));
        } else {
            out.add(e.toString());
        }
        return out;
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
