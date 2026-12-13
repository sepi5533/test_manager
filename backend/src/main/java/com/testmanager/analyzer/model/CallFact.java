package com.testmanager.analyzer.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CallFact {
    private long callId;
    private long callerMethodId;
    private int callSeq;
    private Long calleeMethodId;
    private String calleeKey;
    private String calleeName;
    private int argCount;
    private String scopeText;
    private String scopeType;
    private CallKind callKind;
    private ResolveStatus resolveStatus;
    private String implResolve;     // SINGLE/QUALIFIER/PRIMARY/FIELD_NAME when an interface call was narrowed to an impl
    private String candidatesJson;
    private String unresolvedReason;
    private int lineNo;
    private boolean inLoop;
    private boolean inCatch;
    private boolean inBranch;
    /** First string-literal argument of SqlSession calls ("namespace.id"). Not persisted. */
    private transient String sqlKeyHint;
    private transient MethodFact callee;
}
