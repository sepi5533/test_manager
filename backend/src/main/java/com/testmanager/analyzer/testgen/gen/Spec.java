package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;

import lombok.Getter;
import lombok.Setter;

/**
 * In-memory test specification (step4 11.3–11.6): scenario → cases → steps → queries. The same
 * objects are produced by generation, read back from the DB, merged and written; JSON columns are
 * kept as maps and serialized through the {@code …Json} getters used by the mapper.
 */
public final class Spec {

    private Spec() {
    }

    @Getter
    @Setter
    public static class Scenario {
        private String scenarioId;
        private String projectCode;
        private String bizCode;
        private int scenarioNo;
        private String scenarioName;
        /** SCREEN or BACKEND (TEST_KIND) */
        private String testKind;
        private String flowKeyHash;
        private String flowKey;
        private long flowId;
        private int flowVersionNo;
        private String bizDesc;
        private String procProcedure;
        private String callFlowText;
        private String ownerId;
        private String status = "DRAFT";
        private String staleYn = "N";
        private int specVersion;
        private Long genRunId;
        private String promptVer;
        private String aiModel;
        private String source = "RULE";
        private Map<String, Object> origin = new LinkedHashMap<>();
        private Map<String, Object> validation = new LinkedHashMap<>();
        private long lockVersion;
        private String regId;
        private String modId;
        private String confirmedBy;
        private String regDt;
        private String modDt;
        private String confirmedAt;
        /** Standard header items (guide chapter 3): reqId, bizAreaName, menuPath, testType, riskLevel, extSystems ... */
        private Map<String, Object> header = new LinkedHashMap<>();
        /** NONE / REQUESTED / APPROVED / REJECTED */
        private String reviewStatus = "NONE";
        private String reviewReqBy;
        private String reviewReqAt;
        private String reviewerId;
        private String reviewedAt;
        private String reviewComment;
        private List<Case> cases = new ArrayList<>();

        public String getOriginJson() {
            return JsonUtil.toJson(origin);
        }

        public String getValidationJson() {
            return JsonUtil.toJson(validation);
        }

        public String getHeaderJson() {
            return empty(header) ? null : JsonUtil.toJson(header);
        }

        public String head(String key) {
            Object v = header == null ? null : header.get(key);
            return v == null ? null : String.valueOf(v);
        }
    }

    @Getter
    @Setter
    public static class Case {
        private String tcId;
        private String scenarioId;
        private int tcNo;
        private String tcKey;
        private String tcName;
        private String tcType;
        private String purpose;
        private String precondition;
        private Map<String, Object> branch;
        private String expectedKind;
        private String verifyMethod;
        private String devId;
        private String testerId;
        private String reviewerId;
        private String execChannel = "UI";
        private String menuId;
        private String startScreenKey;
        private String priority = "M";
        private String status = "DRAFT";
        private String source = "RULE";
        private Map<String, Object> origin = new LinkedHashMap<>();
        private String editFlags;
        private String newYn = "N";
        private String everReadyYn = "N";
        private String regId;
        private String modId;
        private String modDt;
        /** Evidence IDs (S/P/B/C…) of the case, kept in ORIGIN_JSON. */
        private List<String> evidence = new ArrayList<>();
        /** Verify point STEP_SEQs of the confirmed flow the case checks (empty: all); generation only. */
        private List<Integer> targetSteps = new ArrayList<>();
        /** TC header items: reqId, testCategory, extSystems. */
        private Map<String, Object> header = new LinkedHashMap<>();
        /** Data preparation of the executor: {mode, table, sql, map:{inputPath: column}, note}. */
        private Map<String, Object> dataPrep;
        private List<Step> steps = new ArrayList<>();

        public String getHeaderJson() {
            return empty(header) ? null : JsonUtil.toJson(header);
        }

        public String getDataPrepJson() {
            return empty(dataPrep) ? null : JsonUtil.toJson(dataPrep);
        }

        public String head(String key) {
            Object v = header == null ? null : header.get(key);
            return v == null ? null : String.valueOf(v);
        }

        public String getBranchJson() {
            return branch == null || branch.isEmpty() ? null : JsonUtil.toJson(branch);
        }

        public String getOriginJson() {
            return JsonUtil.toJson(origin);
        }
    }

    @Getter
    @Setter
    public static class Step {
        private String tcId;
        private int stepSeq;
        private String actionKind;
        private String actionDesc;
        private Integer uflowStepSeq;
        private Integer originSeq;
        private String stepPathHash;
        private String screenKey;
        private Map<String, Object> target;
        private Map<String, Object> input;
        private Map<String, Object> paramSchema;
        private Map<String, Object> uiBinding;
        private Map<String, Object> capture;
        private String expectedDesc;
        private String source = "RULE";
        private Map<String, Object> origin = new LinkedHashMap<>();
        private String modId;
        private List<Query> queries = new ArrayList<>();

        public String getTargetJson() {
            return empty(target) ? null : JsonUtil.toJson(target);
        }

        public String getInputJson() {
            return input == null ? null : JsonUtil.toJson(input);
        }

        public String getParamSchemaJson() {
            return empty(paramSchema) ? null : JsonUtil.toJson(paramSchema);
        }

        public String getUiBindingJson() {
            return empty(uiBinding) ? null : JsonUtil.toJson(uiBinding);
        }

        public String getCaptureJson() {
            return empty(capture) ? null : JsonUtil.toJson(capture);
        }

        public String getOriginJson() {
            return JsonUtil.toJson(origin);
        }
    }

    @Getter
    @Setter
    public static class Query {
        private String tcId;
        private int stepSeq;
        private int querySeq;
        private String verifyKind = "SQL";
        private String targetTable;
        private String verifySql;
        private Map<String, Object> bind;
        private String expectedResult;
        private Map<String, Object> expected;
        private String sqlKey;
        private String dmlType;
        private String sqlSource = "RULE";
        private String confidence = "MEDIUM";
        private String guardStatus = "OK";
        private List<Map<String, Object>> guard = new ArrayList<>();
        private String checkStatus = "UNCHECKED";
        private String checkMsg;
        private Map<String, Object> origin = new LinkedHashMap<>();
        private String modId;

        public String getBindJson() {
            return empty(bind) ? null : JsonUtil.toJson(bind);
        }

        public String getExpectedJson() {
            return empty(expected) ? null : JsonUtil.toJson(expected);
        }

        public String getGuardJson() {
            return guard == null || guard.isEmpty() ? null : JsonUtil.toJson(guard);
        }

        public String getOriginJson() {
            return JsonUtil.toJson(origin);
        }
    }

    static boolean empty(Map<?, ?> m) {
        return m == null || m.isEmpty();
    }
}
