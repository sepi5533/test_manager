package com.testmanager.analyzer.frontend.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_API_CALL row: one request a screen sends, with its backend match (design 8.7). */
@Getter
@Setter
public class ApiCallFact {
    private long callId;
    private long screenId;
    private Long eventId;
    private String callType;       // AJAX FETCH AXIOS FORM LOCATION WINDOW_OPEN WRAPPER
    private String purpose;        // DATA / SCREEN / FILE
    private String httpMethod;
    private String urlExpr;
    private String urlNorm;
    private String urlResolve = "UNRESOLVED";  // EXACT / PATTERN / UNRESOLVED
    private Long targetMethodId;
    private String matchRule;
    private String matchStatus = "UNRESOLVED";  // MATCHED / AMBIGUOUS / NO_HANDLER / UNRESOLVED
    private String candidatesJson;
    private String confidence = "LOW";
    private String callSource = "STATIC";
    private String wrapperName;
    private String filePath;
    private Integer lineNo;
    /** Not persisted: relation this call opens (POPUP / NAVIGATE / MODAL) for SCREEN purpose calls. */
    private transient String relType;
    /** Not persisted: the URL was relative (resolved against the page URL while linking). */
    private transient boolean relative;
    /** Not persisted: a leading unresolved prefix was taken as the context path. */
    private transient boolean contextGuessed;
    /** Not persisted: the call runs when the screen loads (React useQuery/useEffect, JSP ready handler). */
    private transient boolean onLoad;
    /** Not persisted: evaluated URL before normalization ({*} for unresolved parts). */
    private transient String rawUrl;
    /** Not persisted: request parameters seen on the screen side. */
    private transient List<ParamBindingFact> params = new ArrayList<>();
}
