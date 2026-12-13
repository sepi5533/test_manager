package com.testmanager.analyzer.frontend.model;

import lombok.Getter;
import lombok.Setter;

/** TB_FE_ELEMENT row: something Playwright can act on (design 8.5). */
@Getter
@Setter
public class ElementFact {
    private long elementId;
    private long screenId;
    private String elementKey;
    private String elementType;    // FORM INPUT SELECT TEXTAREA CHECK RADIO FILE BUTTON LINK GRID
    private String tagName;
    private String htmlId;
    private String nameAttr;
    private String testId;
    private String inputType;
    private String labelText;
    private String displayText;
    private boolean required;
    private Integer maxLength;
    private Long formElementId;
    private String componentPath;
    private boolean conditional;
    private String locator;
    private String locatorCandidatesJson;
    private String filePath;
    private Integer lineNo;
    /** Not persisted: CSS classes (grid detection, selector matching). */
    private transient String cssClass;
    /** Not persisted: form method attribute (FORM elements). */
    private transient String formMethod;
    /** Not persisted: form action attribute (FORM elements). */
    private transient String formAction;
}
