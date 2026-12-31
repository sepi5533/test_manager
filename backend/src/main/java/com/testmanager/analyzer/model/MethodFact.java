package com.testmanager.analyzer.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MethodFact {
    private long methodId;
    private String methodKey;
    private String methodKeyHash;
    private String classFqn;
    private String methodName;
    private int paramCount;
    private String signature;
    private String returnType;
    private String classKind;       // CLASS/INTERFACE/ENUM/RECORD
    private String stereotype;      // CONTROLLER/SERVICE/REPOSITORY/MAPPER/COMPONENT/CLIENT or null
    private String modifiers;
    private boolean abstractMethod;
    private String filePath;
    private int beginLine;
    private int endLine;
    private EntryType entryType;
    private String httpMethod;
    private String urlPath;
    private String entryDetail;
    private String annotationsJson;
    /** Conditions under which the bean or method exists (@Profile, @ConditionalOn…), null when always. */
    private String runCondition;
    private String javadoc;
    private String bodyHash;
    private String codeSnippet;
    private List<ParamFact> params = new ArrayList<>();

    /** Not persisted: simple get/set/is with at most one statement on a non-bean type. */
    private transient boolean trivialAccessor;

    public String shortName() {
        int i = classFqn.lastIndexOf('.');
        return (i < 0 ? classFqn : classFqn.substring(i + 1)) + "#" + methodName;
    }
}
