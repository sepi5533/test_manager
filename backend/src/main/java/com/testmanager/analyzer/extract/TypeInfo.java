package com.testmanager.analyzer.extract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.testmanager.analyzer.model.MethodFact;

import lombok.Getter;
import lombok.Setter;

/** A type declared in the analyzed project. */
@Getter
@Setter
public class TypeInfo {
    private String fqn;
    private String simpleName;
    private String packageName;
    private String kind;                 // CLASS/INTERFACE/ENUM/RECORD/ANNOTATION
    private boolean abstractType;
    private String filePath;
    private Set<String> annotationNames = Set.of();
    private List<String> superTypes = new ArrayList<>(); // qualified when resolvable
    private String stereotype;           // CONTROLLER/SERVICE/REPOSITORY/MAPPER/COMPONENT/CLIENT
    private String beanName;
    private boolean primary;
    private boolean lombokAccessors;
    private Set<String> recordComponents = Set.of();
    private boolean mapper;
    private boolean springDataRepository;
    private boolean feignClient;
    private Map<String, FieldInfo> fields = new LinkedHashMap<>();
    private List<MethodFact> methods = new ArrayList<>();
    /** Type variables of project supertypes bound by this type's extends/implements clauses (S -> com.x.FooService). */
    private Map<String, String> typeBindings = new LinkedHashMap<>();
    /** Methods copied from generic or controller supertypes into this type's context (see JavaFactExtractor). */
    private int inheritedCopies;
    private transient TypeDeclaration<?> declaration;
    private transient CompilationUnit compilationUnit;

    public boolean isInterface() {
        return "INTERFACE".equals(kind);
    }

    public boolean isBean() {
        return stereotype != null;
    }
}
