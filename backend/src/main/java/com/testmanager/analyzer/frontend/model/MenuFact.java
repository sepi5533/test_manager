package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_MENU row: one menu of the target system (design 4, 8.1). */
@Getter
@Setter
public class MenuFact {
    private String menuId;
    private String parentMenuId;
    private int menuLevel;
    private String systemName;
    private String menuGroupName;
    private String midMenuName;
    private String menuName;
    private String entryUrl;
    private String entryUrlNorm;
    /** React: the route the app opens for the legacy entry URL (legacyPaths); null without such a table. */
    private String openRoute;
    private Integer sortOrder;
    private boolean use = true;
    private String commonFeatures;
    private String menuSource;     // DB / FILE / STATIC / MANUAL
    private String sourceRef;
    private String menuType;       // menu type name (system menu source, e.g. 시스템관리 / 관리부서 / 현업부서)
    private Integer sourceRowNo;   // original order in the menu source
}
