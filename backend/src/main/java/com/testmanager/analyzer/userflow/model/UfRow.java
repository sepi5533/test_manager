package com.testmanager.analyzer.userflow.model;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Getter;
import lombok.Setter;

/**
 * One step of the editor state (step3 7.1, 부록 B.1). RAW fields are read-only facts copied from
 * RAW_METHOD_MATRIX; user fields are what the engineer changes; {@link Origin} keeps the draft start
 * values (for edit flags, the edit log and rebase). The order of rows in a list is the user order.
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class UfRow {

    // ---------------------------------------------------------------- RAW (read only)
    private int originSeq;
    private Integer originParentSeq;
    private int originDepth;
    private String stepPathHash;
    private Long methodId;
    private String stepKey;
    private String className;
    private String methodName;
    private String stepName;
    private String stepType;
    private String callKind;
    private String sqlKey;
    private String sqlType;
    private List<String> tables = new ArrayList<>();
    private String ruleVerify = "N";
    private String verifyReason;
    private String suggest;
    private String conflict = "N";
    private String confidence;
    private String aiSource;
    private String aiBizTerm;
    private String aiDesc;

    // ---------------------------------------------------------------- draft start values
    private Origin origin = new Origin();

    // ---------------------------------------------------------------- user fields
    private String bizTerm;
    private String desc;
    private String verify = "N";
    private String verifyNote;
    private String reviewed = "N";
    private Integer phaseNo;
    private boolean excluded;
    private String excludeReason;
    private String excludeText;

    /** NEW (rebase added), MOD (facts changed on rebase), AI (new AI value applied), AI_CHANGED (AI differs, user value kept). */
    private List<String> flags = new ArrayList<>();

    @Getter
    @Setter
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Origin {
        private String bizTerm;
        private String desc;
        private String verify = "N";
        private Integer phaseNo;
        /** AI / RULE / PREV_CONFIRMED */
        private String source;
        /** AI values of the base RAW when the draft started (AI change detection). */
        private String aiBizTerm;
        private String aiDescHash;
        /** position in the full row list when the draft started (ORDER edit log, moved count) */
        private Integer pos;
    }

    /** Needs a human decision before confirm (E5). */
    @JsonIgnore
    public boolean needsReview() {
        return "REVIEW".equals(suggest) || "Y".equals(conflict) || flags.contains("NEW") || flags.contains("MOD");
    }

    @JsonIgnore
    public boolean isDbOrExt() {
        return "MAPPER".equals(callKind) || "JPA_REPO".equals(callKind) || "JDBC".equals(callKind)
                || com.testmanager.analyzer.model.CallKind.isExternalInterface(callKind);
    }

    public UfRow copy() {
        UfRow r = new UfRow();
        r.originSeq = originSeq;
        r.originParentSeq = originParentSeq;
        r.originDepth = originDepth;
        r.stepPathHash = stepPathHash;
        r.methodId = methodId;
        r.stepKey = stepKey;
        r.className = className;
        r.methodName = methodName;
        r.stepName = stepName;
        r.stepType = stepType;
        r.callKind = callKind;
        r.sqlKey = sqlKey;
        r.sqlType = sqlType;
        r.tables = new ArrayList<>(tables == null ? List.of() : tables);
        r.ruleVerify = ruleVerify;
        r.verifyReason = verifyReason;
        r.suggest = suggest;
        r.conflict = conflict;
        r.confidence = confidence;
        r.aiSource = aiSource;
        r.aiBizTerm = aiBizTerm;
        r.aiDesc = aiDesc;
        Origin o = new Origin();
        o.bizTerm = origin.bizTerm;
        o.desc = origin.desc;
        o.verify = origin.verify;
        o.phaseNo = origin.phaseNo;
        o.source = origin.source;
        o.aiBizTerm = origin.aiBizTerm;
        o.aiDescHash = origin.aiDescHash;
        o.pos = origin.pos;
        r.origin = o;
        r.bizTerm = bizTerm;
        r.desc = desc;
        r.verify = verify;
        r.verifyNote = verifyNote;
        r.reviewed = reviewed;
        r.phaseNo = phaseNo;
        r.excluded = excluded;
        r.excludeReason = excludeReason;
        r.excludeText = excludeText;
        r.flags = new ArrayList<>(flags == null ? List.of() : flags);
        return r;
    }
}
