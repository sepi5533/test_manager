package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_CAPTURE row: one runtime capture session (design 7, 8.11). */
@Getter
@Setter
public class CaptureFact {
    private long captureId;
    private String menuId;
    private String baseUrl;
    private String captureTool;    // PW_RECORDER HAR PW_TRACE
    private String filePath;
    private String maskRuleVer;
    private String status;         // UPLOADED INGESTED FAILED
    private String statsJson;
    private String capturedBy;
}
