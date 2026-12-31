package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MemberRefFact;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ResolveStatus;
import com.testmanager.analyzer.parse.ParsedUnit;

/**
 * Java AST fact extraction (design 4.3): type index → methods/params/entry points → calls.
 * Pure logic: no Spring and no database.
 */
public class JavaFactExtractor {

    private static final Set<String> SPRING_DATA = Set.of("Repository", "CrudRepository", "ListCrudRepository",
            "PagingAndSortingRepository", "ListPagingAndSortingRepository", "JpaRepository", "MongoRepository",
            "ReactiveCrudRepository", "JpaSpecificationExecutor");
    private static final Map<String, String> STEREOTYPES = new LinkedHashMap<>();
    private static final Map<String, String> LOMBOK_LOGGERS = Map.of(
            "Slf4j", "org.slf4j.Logger", "XSlf4j", "org.slf4j.ext.XLogger",
            "Log4j2", "org.apache.logging.log4j.Logger", "Log4j", "org.apache.log4j.Logger",
            "Log", "java.util.logging.Logger", "CommonsLog", "org.apache.commons.logging.Log",
            "JBossLog", "org.jboss.logging.Logger", "Flogger", "com.google.common.flogger.FluentLogger");

    static {
        STEREOTYPES.put("RestController", "CONTROLLER");
        STEREOTYPES.put("Controller", "CONTROLLER");
        STEREOTYPES.put("Service", "SERVICE");
        STEREOTYPES.put("Repository", "REPOSITORY");
        STEREOTYPES.put("Mapper", "MAPPER");
        STEREOTYPES.put("FeignClient", "CLIENT");
        STEREOTYPES.put("Component", "COMPONENT");
        STEREOTYPES.put("Configuration", "COMPONENT");
    }

    /**
     * @param entryInterfaces      rule entry.interfaces: Interface#method → entry type
     * @param entryAnnotationTypes rule entry.annotation-types: annotation → entry type
     * @param externalCalls        rule external.calls: type or type#method → call kind
     */
    public record Settings(List<String> customEntryAnnotations, Map<String, String> entryInterfaces, Map<String, String> entryAnnotationTypes,
                           Map<String, String> externalCalls, int snippetMaxChars) {

        public Settings(List<String> customEntryAnnotations, int snippetMaxChars) {
            this(customEntryAnnotations, Map.of(), Map.of(), Map.of(), snippetMaxChars);
        }
    }

    public record Result(TypeIndex types, List<MethodFact> methods, List<CallFact> calls, List<MemberRefFact> refs,
                         com.testmanager.analyzer.model.InheritanceFacts inheritance, Map<String, Object> stats) {
    }

    private final Settings settings;

    public JavaFactExtractor(Settings settings) {
        this.settings = settings;
    }

    public Result extract(List<ParsedUnit> units, Set<String> mapperNamespaces, LongSupplier ids, IssueCollector issues) {
        TypeIndex types = new TypeIndex();
        TypeNameResolver names = new TypeNameResolver(types);
        Map<TypeInfo, ParsedUnit> unitOf = new IdentityHashMap<>();

        // pass 1: declare every type so name qualification can see the whole project
        for (ParsedUnit u : units) {
            for (TypeDeclaration<?> td : u.cu().findAll(TypeDeclaration.class)) {
                if (td instanceof ClassOrInterfaceDeclaration c && c.isLocalClassDeclaration()) {
                    continue;
                }
                td.getFullyQualifiedName().ifPresent(fqn -> {
                    TypeInfo t = declare(td, fqn, u, mapperNamespaces);
                    types.add(t);
                    unitOf.put(t, u);
                });
            }
        }
        // pass 2: supertypes and fields
        for (TypeInfo t : types.all()) {
            t.setSuperTypes(superTypes(t, names));
            for (FieldDeclaration fd : t.getDeclaration().getFields()) {
                String qualifier = Annotations.find(fd, "Qualifier").map(a -> first(Annotations.attr(a, "value")))
                        .or(() -> Annotations.find(fd, "Resource").map(a -> first(Annotations.attr(a, "name"))))
                        .orElse(null);
                for (VariableDeclarator v : fd.getVariables()) {
                    String text = v.getType().asString();
                    t.getFields().put(v.getNameAsString(), new FieldInfo(v.getNameAsString(), text,
                            names.qualify(text, t.getCompilationUnit(), t.getFqn()), qualifier));
                }
            }
            if (t.getDeclaration() instanceof RecordDeclaration rd) { // record components act as fields
                rd.getParameters().forEach(p -> t.getFields().put(p.getNameAsString(), new FieldInfo(
                        p.getNameAsString(), p.getType().asString(),
                        names.qualify(p.getType().asString(), t.getCompilationUnit(), t.getFqn()), null)));
            }
            for (Map.Entry<String, String> e : LOMBOK_LOGGERS.entrySet()) { // @Slf4j etc. generate "log"
                if (t.getAnnotationNames().contains(e.getKey())) {
                    t.getFields().putIfAbsent("log", new FieldInfo("log", Texts.simpleName(e.getValue()), e.getValue(), null));
                }
            }
        }
        // pass 3: flags that need the supertype graph
        Map<String, Map<String, String>> bindingMemo = new HashMap<>();
        for (TypeInfo t : types.all()) {
            Map<String, String> b = new LinkedHashMap<>();
            bindings(t, types, names, bindingMemo, new HashSet<>()).forEach((k, v) -> {
                if (!v.startsWith("?")) {
                    b.put(k, v);
                }
            });
            t.setTypeBindings(b);
        }
        for (TypeInfo t : types.all()) {
            t.setSpringDataRepository(t.isInterface() && types.ancestors(t.getFqn()).stream()
                    .anyMatch(a -> !types.contains(a) && SPRING_DATA.contains(Texts.simpleName(a))));
        }

        // methods
        EntryPointDetector entries = new EntryPointDetector(settings.customEntryAnnotations(), settings.entryInterfaces(),
                settings.entryAnnotationTypes(), types);
        MethodExtractor methodExtractor = new MethodExtractor(names, entries, ids, settings.snippetMaxChars());
        Map<String, MethodFact> byKey = new HashMap<>();
        List<MethodFact> methods = new ArrayList<>();
        Map<MethodFact, MethodDeclaration> declOf = new IdentityHashMap<>();
        Map<MethodFact, TypeInfo> typeOf = new IdentityHashMap<>();
        for (TypeInfo t : types.all()) {
            for (MethodDeclaration md : t.getDeclaration().getMethods()) {
                MethodFact m = methodExtractor.extract(t, md, unitOf.get(t).file());
                if (byKey.putIfAbsent(m.getMethodKey(), m) != null) {
                    issues.warn(ErrorCode.PARSE_004, "중복 METHOD_KEY, 두 번째 선언 제외", m.getFilePath(),
                            m.getBeginLine(), m.getMethodKey());
                    continue;
                }
                t.getMethods().add(m);
                methods.add(m);
                declOf.put(m, md);
                typeOf.put(m, t);
            }
        }

        // inherited methods run in the subclass context: copies for generic supertypes (type variables
        // bound by the subclass, e.g. GenericController<Vo, FooService>) and for controller supertypes
        // (request mappings combined with the subclass's class-level path)
        int copies = 0;
        for (TypeInfo t : types.all()) {
            int own = 0;
            for (Inherited h : inheritedMethods(t, types)) {
                MethodFact m = methodExtractor.extract(t, h.decl(), unitOf.get(h.owner()).file());
                if (byKey.putIfAbsent(m.getMethodKey(), m) != null) {
                    continue;
                }
                t.getMethods().add(m);
                methods.add(m);
                declOf.put(m, h.decl());
                typeOf.put(m, t);
                copies++;
                own++;
            }
            t.setInheritedCopies(own);
        }

        resolveInheritDoc(methods, typeOf, types);

        // calls
        CallExtractor callExtractor = new CallExtractor(types, names, byKey, settings.externalCalls(), ids, issues);
        List<CallFact> calls = new ArrayList<>();
        RefExtractor refExtractor = new RefExtractor(types, names, ids);
        List<MemberRefFact> refs = new ArrayList<>();
        for (MethodFact m : methods) {
            MethodDeclaration md = declOf.get(m);
            if (md.getBody().isPresent()) {
                calls.addAll(callExtractor.extract(m, md, typeOf.get(m)));
                refs.addAll(refExtractor.extract(m, md, typeOf.get(m)));
            }
        }
        Map<String, Object> st = stats(types, methods, calls);
        st.put("inheritedMethodCopies", copies);
        var inheritance = InheritanceExtractor.extract(types, declOf);
        st.put("memberRefs", refs.size());
        st.put("typeRels", inheritance.types().size());
        st.put("methodOverrides", inheritance.overrides().size());
        return new Result(types, methods, calls, refs, inheritance, st);
    }

    record Inherited(TypeInfo owner, MethodDeclaration decl) {
    }

    static final String INHERIT_DOC = "{@inheritDoc}";

    /**
     * Javadoc {@code {@inheritDoc}} (an implementation documenting itself with its interface's text,
     * as eGov ServiceImpl classes do): replaced with the Javadoc of the same method (name and
     * parameter count) on the nearest project supertype that has one; dropped when none has.
     */
    static void resolveInheritDoc(List<MethodFact> methods, Map<MethodFact, TypeInfo> typeOf, TypeIndex types) {
        for (MethodFact m : methods) {
            String doc = m.getJavadoc();
            if (doc == null || !doc.contains(INHERIT_DOC)) {
                continue;
            }
            String parent = inheritedDoc(m, typeOf.get(m), types, new HashSet<>());
            String out = doc.replace(INHERIT_DOC, parent == null ? "" : parent).strip();
            m.setJavadoc(out.isEmpty() ? null : out);
        }
    }

    private static String inheritedDoc(MethodFact m, TypeInfo t, TypeIndex types, Set<String> seen) {
        if (t == null) {
            return null;
        }
        for (String a : types.ancestors(t.getFqn())) {
            TypeInfo at = types.get(a);
            if (at == null || !seen.add(a)) {
                continue;
            }
            for (MethodFact pm : at.getMethods()) {
                if (pm != m && pm.getMethodName().equals(m.getMethodName()) && pm.getParamCount() == m.getParamCount()
                        && pm.getJavadoc() != null && !pm.getJavadoc().isBlank()) {
                    String d = pm.getJavadoc();
                    return d.contains(INHERIT_DOC) ? inheritedDoc(pm, at, types, seen) : d;
                }
            }
        }
        return null;
    }

    /**
     * Methods a type inherits that must be analyzed in its own context: every non-static method of a
     * project supertype that declares type parameters, and the request-mapped methods of any project
     * supertype of a controller. Methods the type (or a nearer supertype) declares with the same name
     * and arity are overridden and skipped; abstract methods are copied into interfaces only.
     */
    static List<Inherited> inheritedMethods(TypeInfo t, TypeIndex types) {
        List<Inherited> out = new ArrayList<>();
        if (t.getDeclaration() == null || "ANNOTATION".equals(t.getKind()) || "ENUM".equals(t.getKind())) {
            return out;
        }
        boolean controller = t.getAnnotationNames().contains("Controller") || t.getAnnotationNames().contains("RestController");
        Set<String> seen = new HashSet<>();
        for (MethodDeclaration md : t.getDeclaration().getMethods()) {
            seen.add(md.getNameAsString() + "/" + md.getParameters().size());
        }
        Set<TypeDeclaration<?>> done = new HashSet<>();
        for (TypeInfo a : types.selfAndProjectAncestors(t)) {
            if (a == t || a.getDeclaration() == null || !done.add(a.getDeclaration())) {
                continue;
            }
            boolean generic = a.getDeclaration() instanceof ClassOrInterfaceDeclaration c && !c.getTypeParameters().isEmpty();
            for (MethodDeclaration md : a.getDeclaration().getMethods()) {
                String sig = md.getNameAsString() + "/" + md.getParameters().size();
                if (md.isStatic()) {
                    continue;
                }
                boolean mapped = controller && Annotations.find(md, List.of("RequestMapping", "GetMapping", "PostMapping",
                        "PutMapping", "DeleteMapping", "PatchMapping")).isPresent();
                boolean abstractOnly = md.getBody().isEmpty() && !t.isInterface();
                if (!seen.contains(sig) && (generic || mapped) && !abstractOnly) {
                    out.add(new Inherited(a, md));
                }
                if (!md.getBody().isEmpty() || t.isInterface()) {
                    seen.add(sig);
                }
            }
        }
        return out;
    }

    /**
     * Type-variable bindings seen from t: "S" -> qualified type argument of t's extends/implements
     * clause, propagated up the project supertypes. "?X" marks a variable still bound to t's own X.
     */
    static Map<String, String> bindings(TypeInfo t, TypeIndex types, TypeNameResolver names,
                                        Map<String, Map<String, String>> memo, Set<String> visiting) {
        Map<String, String> cached = memo.get(t.getFqn());
        if (cached != null) {
            return cached;
        }
        Map<String, String> out = new LinkedHashMap<>();
        if (!visiting.add(t.getFqn()) || !(t.getDeclaration() instanceof ClassOrInterfaceDeclaration c)) {
            return out;
        }
        Set<String> own = new HashSet<>();
        c.getTypeParameters().forEach(p -> own.add(p.getNameAsString()));
        List<ClassOrInterfaceType> declared = new ArrayList<>(c.getExtendedTypes());
        declared.addAll(c.getImplementedTypes());
        for (int i = 0; i < declared.size() && i < t.getSuperTypes().size(); i++) {
            ClassOrInterfaceType ct = declared.get(i);
            TypeInfo p = types.get(t.getSuperTypes().get(i));
            if (p == null || !(p.getDeclaration() instanceof ClassOrInterfaceDeclaration pc)) {
                continue;
            }
            Map<String, String> step = new LinkedHashMap<>();
            if (ct.getTypeArguments().isPresent()) {
                List<com.github.javaparser.ast.type.Type> args = ct.getTypeArguments().get();
                for (int k = 0; k < args.size() && k < pc.getTypeParameters().size(); k++) {
                    String base = baseName(args.get(k).asString());
                    if (base == null) {
                        continue;
                    }
                    String v = own.contains(base) ? "?" + base : names.qualify(base, t.getCompilationUnit(), t.getFqn());
                    step.put(pc.getTypeParameters().get(k).getNameAsString(), v);
                }
            }
            step.forEach(out::putIfAbsent);
            for (Map.Entry<String, String> e : bindings(p, types, names, memo, visiting).entrySet()) {
                String v = e.getValue();
                if (v.startsWith("?")) {
                    v = step.get(v.substring(1));
                }
                if (v != null) {
                    out.putIfAbsent(e.getKey(), v);
                }
            }
        }
        visiting.remove(t.getFqn());
        memo.put(t.getFqn(), out);
        return out;
    }

    /** "Foo<Bar>" -> "Foo", "Foo[]" -> null, "? extends X" -> null. */
    static String baseName(String typeText) {
        String s = typeText.trim();
        if (s.startsWith("?") || s.endsWith("]")) {
            return null;
        }
        int lt = s.indexOf('<');
        return lt < 0 ? s : s.substring(0, lt).trim();
    }

    private static TypeInfo declare(TypeDeclaration<?> td, String fqn, ParsedUnit u, Set<String> mapperNamespaces) {
        TypeInfo t = new TypeInfo();
        CompilationUnit cu = u.cu();
        t.setFqn(fqn);
        t.setSimpleName(td.getNameAsString());
        t.setPackageName(cu.getPackageDeclaration().map(p -> p.getNameAsString()).orElse(""));
        t.setFilePath(u.file().relPath());
        t.setDeclaration(td);
        t.setCompilationUnit(cu);
        if (td instanceof ClassOrInterfaceDeclaration c) {
            t.setKind(c.isInterface() ? "INTERFACE" : "CLASS");
            t.setAbstractType(c.isAbstract());
        } else if (td instanceof EnumDeclaration) {
            t.setKind("ENUM");
        } else if (td instanceof RecordDeclaration r) {
            t.setKind("RECORD");
            t.setRecordComponents(r.getParameters().stream().map(p -> p.getNameAsString()).collect(Collectors.toSet()));
        } else {
            t.setKind("ANNOTATION");
        }
        Set<String> ann = td.getAnnotations().stream().map(Annotations::simpleName).collect(Collectors.toSet());
        t.setAnnotationNames(ann);
        for (Map.Entry<String, String> e : STEREOTYPES.entrySet()) {
            if (ann.contains(e.getKey())) {
                t.setStereotype(e.getValue());
                AnnotationExpr a = Annotations.find(td, e.getKey()).orElseThrow();
                String explicit = first(Annotations.attr(a, "value"));
                t.setBeanName(explicit != null && !explicit.isBlank() && !"MAPPER".equals(e.getValue())
                        && !"CLIENT".equals(e.getValue()) ? explicit : Texts.decapitalize(t.getSimpleName()));
                break;
            }
        }
        if (t.getBeanName() == null) {
            t.setBeanName(Texts.decapitalize(t.getSimpleName()));
        }
        t.setPrimary(ann.contains("Primary"));
        t.setLombokAccessors(ann.contains("Data") || ann.contains("Getter") || ann.contains("Setter")
                || ann.contains("Value"));
        t.setFeignClient(ann.contains("FeignClient"));
        t.setMapper(ann.contains("Mapper") || mapperNamespaces.contains(fqn));
        if (t.isMapper() && t.getStereotype() == null) {
            t.setStereotype("MAPPER");
        }
        return t;
    }

    private static List<String> superTypes(TypeInfo t, TypeNameResolver names) {
        List<ClassOrInterfaceType> declared = new ArrayList<>();
        BodyDeclaration<?> td = t.getDeclaration();
        if (td instanceof ClassOrInterfaceDeclaration c) {
            declared.addAll(c.getExtendedTypes());
            declared.addAll(c.getImplementedTypes());
        } else if (td instanceof EnumDeclaration e) {
            declared.addAll(e.getImplementedTypes());
        } else if (td instanceof RecordDeclaration r) {
            declared.addAll(r.getImplementedTypes());
        }
        List<String> out = new ArrayList<>();
        for (ClassOrInterfaceType ct : declared) {
            String q = null;
            try {
                q = ct.resolve().asReferenceType().getQualifiedName();
            } catch (Exception | StackOverflowError e) {
                q = names.qualify(ct.getNameWithScope(), t.getCompilationUnit(), t.getFqn());
            }
            out.add(q);
        }
        return out;
    }

    private static String first(List<String> v) {
        return v.isEmpty() ? null : v.get(0);
    }

    private static Map<String, Object> stats(TypeIndex types, List<MethodFact> methods, List<CallFact> calls) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("types", types.all().size());
        s.put("methods", methods.size());
        Map<String, Long> entry = methods.stream().filter(m -> m.getEntryType() != null)
                .collect(Collectors.groupingBy(m -> m.getEntryType().name(), TreeMap::new, Collectors.counting()));
        s.put("entryPoints", entry.values().stream().mapToLong(Long::longValue).sum());
        s.put("entryPointsByType", entry);
        s.put("calls", calls.size());
        Map<String, Long> byStatus = calls.stream()
                .collect(Collectors.groupingBy(c -> c.getResolveStatus().name(), TreeMap::new, Collectors.counting()));
        s.put("callsByStatus", byStatus);
        s.put("callsByKind", calls.stream()
                .collect(Collectors.groupingBy(c -> c.getCallKind().name(), TreeMap::new, Collectors.counting())));
        long resolved = byStatus.getOrDefault(ResolveStatus.RESOLVED.name(), 0L);
        long inferred = byStatus.getOrDefault(ResolveStatus.INFERRED.name(), 0L);
        s.put("symbolResolutionRate", rate(resolved, calls.size()));
        s.put("effectiveResolutionRate", rate(resolved + inferred, calls.size()));
        return s;
    }

    static double rate(long part, long total) {
        return total == 0 ? 100.0 : Math.round(part * 1000.0 / total) / 10.0;
    }
}
