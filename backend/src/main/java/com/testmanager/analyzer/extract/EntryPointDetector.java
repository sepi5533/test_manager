package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.EntryType;
import com.testmanager.analyzer.model.MethodFact;

/**
 * Entry point rules of design 4.2 (REST, MQ, BATCH, QUARTZ, CUSTOM), and the system rules entry.interfaces (a method that
 * implements an interface) and entry.annotation-types (an annotated method) with the type they name.
 */
public class EntryPointDetector {

    private static final Set<String> CONTROLLERS = Set.of("RestController", "Controller");
    private static final Map<String, String> MAPPINGS = new LinkedHashMap<>();

    static {
        MAPPINGS.put("GetMapping", "GET");
        MAPPINGS.put("PostMapping", "POST");
        MAPPINGS.put("PutMapping", "PUT");
        MAPPINGS.put("DeleteMapping", "DELETE");
        MAPPINGS.put("PatchMapping", "PATCH");
        MAPPINGS.put("RequestMapping", null);
    }

    private final List<String> customAnnotations;
    private final Map<String, String> interfaces;
    private final Map<String, String> annotationTypes;
    private final TypeIndex types;

    /**
     * @param interfaces      Interface#method (simple name or FQN) → entry type
     * @param annotationTypes annotation (simple name or FQN) → entry type
     */
    public EntryPointDetector(List<String> customAnnotations, Map<String, String> interfaces, Map<String, String> annotationTypes, TypeIndex types) {
        this.interfaces = interfaces;
        this.annotationTypes = annotationTypes;
        this.customAnnotations = customAnnotations;
        this.types = types;
    }

    public void detect(TypeInfo type, MethodDeclaration md, MethodFact m) {
        if (detectRest(type, md, m)) {
            return;
        }
        Optional<AnnotationExpr> a;
        if ((a = Annotations.find(md, "KafkaListener")).isPresent()) {
            set(m, EntryType.MQ, "topics=" + String.join(",", Annotations.attr(a.get(), "topics", "value", "topicPattern")));
        } else if ((a = Annotations.find(md, "RabbitListener")).isPresent()) {
            set(m, EntryType.MQ, "queues=" + String.join(",", Annotations.attr(a.get(), "queues", "value")));
        } else if ((a = Annotations.find(md, "JmsListener")).isPresent()) {
            set(m, EntryType.MQ, "destination=" + String.join(",", Annotations.attr(a.get(), "destination")));
        } else if ((a = Annotations.find(md, "Scheduled")).isPresent()) {
            set(m, EntryType.BATCH, scheduleDetail(a.get()));
        } else if (isQuartz(type, md)) {
            set(m, EntryType.QUARTZ, type.getSimpleName());
        } else if (!customAnnotations.isEmpty()
                && (a = Annotations.find(md, customAnnotations)).isPresent()) {
            set(m, EntryType.CUSTOM, a.get().getNameAsString());
        } else if (!byAnnotationType(md, m)) {
            byInterface(type, md, m);
        }
    }

    private boolean byAnnotationType(MethodDeclaration md, MethodFact m) {
        for (Map.Entry<String, String> e : annotationTypes.entrySet()) {
            if (Annotations.find(md, e.getKey()).isPresent()) {
                String event = md.getParameters().isEmpty() ? "" : " " + md.getParameter(0).getType().asString();
                set(m, EntryType.valueOf(e.getValue()), Texts.simpleName(e.getKey()) + event);
                return true;
            }
        }
        return false;
    }

    /** A public method with a body that implements Interface#method; overloads of a project interface are told apart by the parameter count. */
    private void byInterface(TypeInfo type, MethodDeclaration md, MethodFact m) {
        if (interfaces.isEmpty() || md.getBody().isEmpty() || type.isInterface() || md.isStatic() || md.isPrivate()) {
            return;
        }
        for (Map.Entry<String, String> e : interfaces.entrySet()) {
            int hash = e.getKey().indexOf('#');
            if (hash <= 0 || !e.getKey().substring(hash + 1).equals(md.getNameAsString())) {
                continue;
            }
            String name = e.getKey().substring(0, hash);
            for (String s : types.ancestors(type.getFqn())) {
                if (!s.equals(name) && !(!name.contains(".") && Texts.simpleName(s).equals(name))) {
                    continue;
                }
                TypeInfo t = types.get(s);
                if (t == null || t.getDeclaration().getMethodsByName(md.getNameAsString()).stream()
                        .anyMatch(d -> d.getParameters().size() == md.getParameters().size())) {
                    set(m, EntryType.valueOf(e.getValue()), Texts.simpleName(s));
                    return;
                }
            }
        }
    }

    private boolean detectRest(TypeInfo type, MethodDeclaration md, MethodFact m) {
        if (type.getAnnotationNames().stream().noneMatch(CONTROLLERS::contains)) {
            return false;
        }
        AnnotationExpr mapping = null;
        String http = null;
        // the method's own mapping, else the mapping of the project supertype method it overrides
        // (Spring merges @RequestMapping from overridden methods, e.g. a GenericController base class)
        for (MethodDeclaration decl : withOverridden(type, md)) {
            for (Map.Entry<String, String> e : MAPPINGS.entrySet()) {
                Optional<AnnotationExpr> a = Annotations.find(decl, e.getKey());
                if (a.isPresent()) {
                    mapping = a.get();
                    http = e.getValue();
                    break;
                }
            }
            if (mapping != null) {
                break;
            }
        }
        if (mapping == null) {
            return false;
        }
        if (http == null) {
            List<String> methods = Annotations.attr(mapping, "method");
            http = methods.isEmpty() ? "ANY" : String.join(",", methods);
        }
        List<String> classPaths = classPaths(type);
        List<String> methodPaths = Annotations.attr(mapping, "value", "path");
        List<String> urls = new ArrayList<>();
        for (String cp : classPaths.isEmpty() ? List.of("") : classPaths) {
            for (String mp : methodPaths.isEmpty() ? List.of("") : methodPaths) {
                urls.add(joinPath(cp, mp));
            }
        }
        m.setEntryType(EntryType.REST);
        m.setHttpMethod(http);
        m.setUrlPath(Texts.cut(String.join(",", urls), 1000));
        return true;
    }

    /** Class-level @RequestMapping paths of the type, else of the nearest project supertype that has one. */
    private List<String> classPaths(TypeInfo type) {
        List<TypeInfo> chain = types == null ? List.of(type) : types.selfAndProjectAncestors(type);
        for (TypeInfo t : chain) {
            if (t.getDeclaration() == null) {
                continue;
            }
            Optional<AnnotationExpr> a = Annotations.find(t.getDeclaration(), "RequestMapping");
            if (a.isPresent()) {
                return Annotations.attr(a.get(), "value", "path");
            }
        }
        return List.of();
    }

    /** md itself, then same-name, same-arity methods declared in the project supertypes (nearest first). */
    private List<MethodDeclaration> withOverridden(TypeInfo type, MethodDeclaration md) {
        List<MethodDeclaration> out = new ArrayList<>();
        out.add(md);
        if (types == null || md.isStatic() || md.isPrivate()) {
            return out;
        }
        TypeDeclaration<?> own = md.findAncestor(TypeDeclaration.class).orElse(null);
        for (TypeInfo t : types.selfAndProjectAncestors(type)) {
            if (t.getDeclaration() == null || t.getDeclaration() == own) {
                continue;
            }
            for (MethodDeclaration d : t.getDeclaration().getMethodsByName(md.getNameAsString())) {
                if (d != md && d.getParameters().size() == md.getParameters().size()) {
                    out.add(d);
                }
            }
        }
        return out;
    }

    /**
     * Joins a class-level and a method-level path as Spring does: a trailing "/*" of the class path is
     * replaced by the method path ("/a/*" + "/list.do" = "/a/list.do").
     */
    static String joinPath(String a, String b) {
        if (a != null && b != null && !b.isBlank() && a.endsWith("/*")) {
            a = a.substring(0, a.length() - 2);
        }
        String s = ("/" + a + "/" + b).replaceAll("/+", "/");
        return s.length() > 1 && s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private static String scheduleDetail(AnnotationExpr a) {
        List<String> parts = new ArrayList<>();
        Annotations.attributes(a).forEach((k, v) -> parts.add(k + "=" + String.join(",", v)));
        return String.join(";", parts);
    }

    private boolean isQuartz(TypeInfo type, MethodDeclaration md) {
        boolean bean = false;
        boolean job = false;
        for (String s : types.ancestors(type.getFqn())) {
            String simple = Texts.simpleName(s);
            bean |= "QuartzJobBean".equals(simple);
            job |= "org.quartz.Job".equals(s) || ("Job".equals(simple) && !s.contains(".") );
        }
        String name = md.getNameAsString();
        return (bean && "executeInternal".equals(name)) || (job && "execute".equals(name) && md.getParameters().size() == 1);
    }

    private static void set(MethodFact m, EntryType type, String detail) {
        m.setEntryType(type);
        m.setEntryDetail(Texts.cut(detail, 1000));
    }
}
