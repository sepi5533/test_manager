package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_PARAM_BINDING row: request key ↔ input element ↔ backend parameter (design 8.8). */
@Getter
@Setter
public class ParamBindingFact {
    private long callId;
    private int paramSeq;
    private String paramName;
    private String valueSource;    // ELEMENT FORM CONST STATE ROUTE UNKNOWN
    private Long elementId;
    private String constValue;
    private String tsType;
    private Long backendMethodId;
    private String backendParamPath;
    private String matchStatus = "FE_ONLY";   // MATCHED / FE_ONLY / BE_ONLY
    /** Not persisted: selector or form reference used to find the element. */
    private transient String elementRef;
}
