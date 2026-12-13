package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_CAPTURE_EVENT row: navigation, user action or request. Values are never kept (design 7.3). */
@Getter
@Setter
public class CaptureEventFact {
    private long captureId;
    private int eventSeq;
    private String eventKind;      // NAVIGATE ACTION REQUEST
    private String pageUrl;
    private String actionType;
    private String targetAttrsJson;
    private String reqMethod;
    private String reqUrlNorm;
    private String reqParamKeysJson;
    private Integer respStatus;
    private Long matchedScreenId;
    private Long matchedElementId;
    private Long matchedCallId;
    private java.time.LocalDateTime occurredAt;
}
