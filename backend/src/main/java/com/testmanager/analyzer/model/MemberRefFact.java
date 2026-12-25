package com.testmanager.analyzer.model;

import lombok.Getter;
import lombok.Setter;

/**
 * TB_MEMBER_REF row: a method body using a member of a project type other than by a method call. NEW a constructor call
 * (new T(..), T::new), FIELD a field / constant / enum constant read or written, MREF a method reference T::name. Method
 * calls, record and Lombok accessor calls included, stay in TB_METHOD_CALL.
 */
@Getter
@Setter
public class MemberRefFact {
    private long refId;
    private long methodId;
    private String refKind;
    private String targetType;
    private String memberName;
    private Integer argCount;
    private int lineNo;
}
