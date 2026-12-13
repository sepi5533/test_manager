package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_SCREEN row: one JSP file or one React page/modal component (design 8.2). */
@Getter
@Setter
public class ScreenFact {
    private long screenId;
    private String screenKey;
    private String screenKeyHash;
    private String techType;       // JSP / REACT
    private String screenName;
    private String screenType = "X";  // L R V P I X
    private String typeRule;
    private String folderPath;
    private String fileName;
    private String filePath;
    private String viewName;
    private String routePath;
    private String componentName;
    private boolean common;
    private boolean layout;
    private String parseStatus = "OK";
    private int elementCount;
    private int apiCallCount;
    private String contentHash;
    /** Not persisted: path from the webapp root (JSP, e.g. /WEB-INF/jsp/cosy/restde/RestdeList.jsp) or the source root (React). */
    private transient String webPath;
    /** Not persisted: absolute file. */
    private transient java.nio.file.Path file;
}
