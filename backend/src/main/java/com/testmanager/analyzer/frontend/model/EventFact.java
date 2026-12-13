package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_EVENT row: element ↔ handler, or a LOAD handler (design 8.6). */
@Getter
@Setter
public class EventFact {
    private long eventId;
    private long screenId;
    private Long elementId;
    private String eventType;      // CLICK SUBMIT CHANGE ENTER LOAD CUSTOM
    private String bindType;       // ATTRIBUTE JQUERY LISTENER JSX_PROP EFFECT
    private String handlerName;
    private String handlerFile;
    private Integer handlerLine;
    private String callChainJson;
}
