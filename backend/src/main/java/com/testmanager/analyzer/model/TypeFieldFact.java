package com.testmanager.analyzer.model;

import lombok.Getter;
import lombok.Setter;

/** TB_TYPE_FIELD row: an instance field of a DTO/VO (step4 5.2.1). */
@Getter
@Setter
public class TypeFieldFact {
    private String typeFqn;
    private int fieldSeq;
    private String fieldName;
    private String jsonName;
    private String fieldType;
    private String fieldTypeFqn;
    private boolean collection;
    private String elementTypeFqn;
    private String annotationsJson;
    private String commentText;
    private String superFqn;
    private String filePath;
    private Integer lineNo;
}
