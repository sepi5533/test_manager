package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_MENU_SCREEN row (표1): one screen reached from a menu (design 9.3). */
@Getter
@Setter
public class MenuScreenFact {
    private String menuId;
    private long screenId;
    private String reachType;      // ENTRY INCLUDE POPUP NAVIGATE MODAL LINK_MENU
    private int depth;
    private String pathJson;
    private int displayOrder;
    private String confidence;
    private String mapSource = "STATIC";
    /** Not persisted: menu whose entry screen this LINK_MENU row points to. */
    private transient String linkedMenuId;
}
