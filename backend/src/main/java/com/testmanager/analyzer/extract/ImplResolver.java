package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.model.MethodFact;

/**
 * Interface/abstract call → implementation (design 4.3 ImplResolver): a single implementation is
 * taken as is; several are narrowed by @Qualifier, @Primary and the injected field name.
 * Otherwise the call stays AMBIGUOUS with the candidates.
 */
public class ImplResolver {

    public record Result(MethodFact chosen, List<MethodFact> candidates, String rule) {
    }

    private final TypeIndex types;

    public ImplResolver(TypeIndex types) {
        this.types = types;
    }

    public Result resolve(MethodFact abstractMethod, FieldInfo injectedField) {
        String sig = abstractMethod.getMethodKey().substring(abstractMethod.getMethodKey().indexOf('#'));
        Map<TypeInfo, MethodFact> found = new LinkedHashMap<>();
        for (TypeInfo impl : types.implementations(abstractMethod.getClassFqn())) {
            MethodFact m = findIn(impl, sig, abstractMethod.getMethodName(), abstractMethod.getParamCount());
            if (m != null && !m.isAbstractMethod()) {
                found.put(impl, m);
            }
        }
        if (found.isEmpty()) {
            return new Result(null, List.of(), "NONE");
        }
        if (found.size() == 1) {
            return new Result(found.values().iterator().next(), List.copyOf(found.values()), "SINGLE");
        }
        if (injectedField != null && injectedField.qualifier() != null) {
            MethodFact m = only(found, t -> injectedField.qualifier().equals(t.getBeanName()));
            if (m != null) {
                return new Result(m, List.copyOf(found.values()), "QUALIFIER");
            }
        }
        MethodFact primary = only(found, TypeInfo::isPrimary);
        if (primary != null) {
            return new Result(primary, List.copyOf(found.values()), "PRIMARY");
        }
        if (injectedField != null) {
            MethodFact m = only(found, t -> injectedField.name().equals(t.getBeanName()));
            if (m != null) {
                return new Result(m, List.copyOf(found.values()), "FIELD_NAME");
            }
        }
        return new Result(null, List.copyOf(found.values()), "AMBIGUOUS");
    }

    private static MethodFact only(Map<TypeInfo, MethodFact> found, java.util.function.Predicate<TypeInfo> p) {
        List<MethodFact> hits = new ArrayList<>();
        found.forEach((t, m) -> {
            if (p.test(t)) {
                hits.add(m);
            }
        });
        return hits.size() == 1 ? hits.get(0) : null;
    }

    /**
     * Nearest declaration wins: per type from the implementation up its project superclasses, the same signature,
     * else a unique method with the same name + arity (an override whose parameter is the bound type argument,
     * delete(FooVO, ...) for delete(T, ...)). A superclass's exact signature must not hide the subclass override.
     */
    private MethodFact findIn(TypeInfo impl, String sig, String name, int paramCount) {
        for (TypeInfo t : types.selfAndProjectAncestors(impl)) {
            List<MethodFact> byArity = new ArrayList<>();
            for (MethodFact m : t.getMethods()) {
                if (m.isAbstractMethod()) {
                    continue;
                }
                if (m.getMethodKey().endsWith(sig)) {
                    return m;
                }
                if (m.getMethodName().equals(name) && m.getParamCount() == paramCount) {
                    byArity.add(m);
                }
            }
            if (byArity.size() == 1) {
                return byArity.get(0);
            }
            if (byArity.size() > 1) {
                return null; // overloads of the same arity in one type: leave it ambiguous
            }
        }
        return null;
    }
}
