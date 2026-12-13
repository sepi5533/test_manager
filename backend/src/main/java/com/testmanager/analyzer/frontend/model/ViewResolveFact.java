package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_VIEW_RESOLVE row: one return candidate of a controller method (design 5.2). */
@Getter
@Setter
public class ViewResolveFact {
    private long methodId;
    private int viewSeq;
    private String resultType;     // VIEW / REDIRECT / FORWARD / BODY
    private String viewExpr;
    private String viewName;
    private Long targetScreenId;
    private String targetUrl;
    private String resolveStatus;  // RESOLVED / PARTIAL / UNRESOLVED
    private Integer lineNo;
}
