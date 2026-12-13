package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_MENU_PROGRAM row (표2): menu × role × controller × service (design 9.4). */
@Getter
@Setter
public class MenuProgramFact {
    private String menuId;
    private int rowSeq;
    private String roleType;       // ENTRY SCREEN CALL NONE
    private String controllerFqn;
    private String controllerName;
    private String serviceFqn;
    private String serviceName;
    private String serviceImplFqn;
    private String serviceImplName;
    private String mapperListJson;
    private String mapperText;
    private String urlListJson;
    private String methodIdsJson;
    private String mapStatus;      // MAPPED PARTIAL AMBIGUOUS UNIMPLEMENTED
    private String note;
}
