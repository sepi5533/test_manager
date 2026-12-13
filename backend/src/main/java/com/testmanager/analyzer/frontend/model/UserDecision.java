package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** USER_FE_MAPPING row: a human decision keyed by stable keys (design 8.13, 9.5). */
@Getter
@Setter
public class UserDecision {
    private Long decisionId;
    private String projectCode;
    private String targetKind;     // MENU_SCREEN API_CALL MENU_PROGRAM ELEMENT_LOCATOR SCREEN_TYPE MENU
    private String targetKey;
    private String action;         // CONFIRM ADD EXCLUDE OVERRIDE
    private String valueJson;
    private Long baseRunId;
    private String memo;
    private boolean active = true;
    private String decidedBy;
    private java.time.LocalDateTime decidedAt;
}
