package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.testmanager.analyzer.model.InheritanceFacts;
import com.testmanager.analyzer.model.MethodFact;

/**
 * Declared supertypes of the project's types and the methods that override (implement) a method of a project supertype: abstract,
 * default and ordinary ones. Anonymous and local classes are no types of the analysis and are not covered.
 */
final class InheritanceExtractor {

    private InheritanceExtractor() {
    }

    static InheritanceFacts extract(TypeIndex types, Map<MethodFact, MethodDeclaration> declOf) {
        List<InheritanceFacts.TypeRel> rels = new ArrayList<>();
        List<InheritanceFacts.Override> overrides = new ArrayList<>();
        for (TypeInfo t : types.all()) {
            int extended = t.getDeclaration() instanceof ClassOrInterfaceDeclaration c ? c.getExtendedTypes().size() : 0;
            List<String> supers = t.getSuperTypes();
            for (int i = 0; i < supers.size(); i++) {
                if (supers.indexOf(supers.get(i)) == i) {
                    rels.add(new InheritanceFacts.TypeRel(t.getFqn(), supers.get(i), i < extended ? "EXTENDS" : "IMPLEMENTS", types.contains(supers.get(i))));
                }
            }
            List<TypeInfo> ancestors = types.selfAndProjectAncestors(t);
            for (TypeInfo a : ancestors.subList(1, ancestors.size())) {
                if (a == t) {
                    continue; // a cycle in broken source
                }
                for (MethodFact s : a.getMethods()) {
                    MethodDeclaration sd = declOf.get(s);
                    if (sd == null || sd.isStatic() || sd.isPrivate()) {
                        continue;
                    }
                    MethodFact m = overriding(t, s, generic(a));
                    // an inherited copy is the supertype's own method, not an override of it
                    if (m != null && declOf.get(m) != sd && !declOf.get(m).isStatic() && !declOf.get(m).isPrivate()) {
                        overrides.add(new InheritanceFacts.Override(m.getMethodId(), s.getMethodId(), signature(m).equals(signature(s)) ? "SIGNATURE" : "ARITY"));
                    }
                }
            }
        }
        return new InheritanceFacts(rels, overrides);
    }

    /** The method of t with the same signature; for a generic supertype else the only one of the name and number of arguments. */
    private static MethodFact overriding(TypeInfo t, MethodFact s, boolean generic) {
        List<MethodFact> byArity = new ArrayList<>();
        for (MethodFact m : t.getMethods()) {
            if (signature(m).equals(signature(s))) {
                return m;
            }
            if (m.getMethodName().equals(s.getMethodName()) && m.getParamCount() == s.getParamCount()) {
                byArity.add(m);
            }
        }
        return generic && byArity.size() == 1 ? byArity.get(0) : null;
    }

    private static boolean generic(TypeInfo t) {
        return t.getDeclaration() instanceof ClassOrInterfaceDeclaration c && !c.getTypeParameters().isEmpty();
    }

    private static String signature(MethodFact m) {
        return m.getMethodKey().substring(m.getMethodKey().indexOf('#') + 1);
    }
}
