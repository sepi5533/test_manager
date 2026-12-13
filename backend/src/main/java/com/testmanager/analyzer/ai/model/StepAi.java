package com.testmanager.analyzer.ai.model;

import lombok.Getter;
import lombok.Setter;

/** AI columns of one RAW_METHOD_MATRIX row (design 13.2). Rule and structure columns are never written. */
@Getter
@Setter
public class StepAi {
    private long flowId;
    private int stepSeq;
    private String aiDesc;
    private String aiVerifyYn;
    private String aiModel;
    private String aiPromptVer;
    private String aiBizTerm;
    private String aiVerifyReason;
    private String aiVerifyNote;
    private String aiEvidenceJson;
    private String aiConfidence;
    /** LLM / CACHE / RULE */
    private String aiSource;
    /** Y / N / REVIEW */
    private String verifySuggest;
    private boolean verifyConflict;
    private Integer phaseNo;
}
