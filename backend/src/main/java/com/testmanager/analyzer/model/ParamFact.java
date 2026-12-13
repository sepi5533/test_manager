package com.testmanager.analyzer.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ParamFact {
    private long methodId;
    private int paramSeq;
    private String paramName;
    private String paramType;       // as written
    private String paramTypeFqn;    // resolved or import-qualified
    private String inputSource;     // BODY/PATH/QUERY/HEADER/MODEL/MYBATIS_PARAM/NONE
    private String sourceName;
    private boolean required;
    private String annotationsJson;
}
