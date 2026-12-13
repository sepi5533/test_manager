package com.testmanager.analyzer.extract;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** All project types by FQN and simple name, with transitive supertype lookups. */
public class TypeIndex {

    private final Map<String, TypeInfo> byFqn = new LinkedHashMap<>();
    private final Map<String, List<TypeInfo>> bySimple = new HashMap<>();
    private final Map<String, Set<String>> ancestorsCache = new HashMap<>();

    public void add(TypeInfo t) {
        byFqn.put(t.getFqn(), t);
        bySimple.computeIfAbsent(t.getSimpleName(), k -> new ArrayList<>()).add(t);
    }

    public boolean contains(String fqn) {
        return fqn != null && byFqn.containsKey(fqn);
    }

    public TypeInfo get(String fqn) {
        return fqn == null ? null : byFqn.get(fqn);
    }

    public List<TypeInfo> bySimpleName(String simple) {
        return bySimple.getOrDefault(simple, List.of());
    }

    public Collection<TypeInfo> all() {
        return byFqn.values();
    }

    /** All supertypes (project and external names), transitively. */
    public Set<String> ancestors(String fqn) {
        Set<String> cached = ancestorsCache.get(fqn);
        if (cached != null) {
            return cached;
        }
        Set<String> out = new LinkedHashSet<>();
        Deque<String> todo = new ArrayDeque<>();
        TypeInfo start = byFqn.get(fqn);
        if (start != null) {
            todo.addAll(start.getSuperTypes());
        }
        while (!todo.isEmpty()) {
            String s = todo.poll();
            if (out.add(s)) {
                TypeInfo t = byFqn.get(s);
                if (t != null) {
                    todo.addAll(t.getSuperTypes());
                }
            }
        }
        ancestorsCache.put(fqn, out);
        return out;
    }

    /** Project type itself followed by its project supertypes (for member lookup). */
    public List<TypeInfo> selfAndProjectAncestors(TypeInfo t) {
        List<TypeInfo> list = new ArrayList<>();
        list.add(t);
        for (String a : ancestors(t.getFqn())) {
            TypeInfo ti = byFqn.get(a);
            if (ti != null) {
                list.add(ti);
            }
        }
        return list;
    }

    /** Concrete project classes that implement/extend the given type. */
    public List<TypeInfo> implementations(String fqn) {
        List<TypeInfo> list = new ArrayList<>();
        for (TypeInfo t : byFqn.values()) {
            if (!t.isInterface() && !t.isAbstractType() && !"ANNOTATION".equals(t.getKind())
                    && ancestors(t.getFqn()).contains(fqn)) {
                list.add(t);
            }
        }
        return list;
    }

    public FieldInfo findField(TypeInfo t, String name) {
        for (TypeInfo ti : selfAndProjectAncestors(t)) {
            FieldInfo f = ti.getFields().get(name);
            if (f != null) {
                return f;
            }
        }
        return null;
    }
}
