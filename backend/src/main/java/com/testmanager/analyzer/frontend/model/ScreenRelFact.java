package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_SCREEN_REL row: include, popup, navigation, redirect, modal or child route (design 8.4). */
@Getter
@Setter
public class ScreenRelFact {
    private long relId;
    private long fromScreenId;
    private Long toScreenId;
    private String toUrl;
    private Long viaMethodId;
    private String relType;        // INCLUDE / POPUP / NAVIGATE / REDIRECT / MODAL / CHILD_ROUTE
    private Long triggerElementId;
    private String resolveStatus = "UNRESOLVED";
    private String confidence = "LOW";
    private String filePath;
    private Integer lineNo;
    /** Not persisted: include target path or React target file/route before resolution. */
    private transient String targetRef;
    /** Not persisted: API call that produced this relation (URL based relations). */
    private transient ApiCallFact call;
}
