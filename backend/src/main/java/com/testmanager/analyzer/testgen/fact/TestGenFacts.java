package com.testmanager.analyzer.testgen.fact;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.userflow.model.UfHeader;

import lombok.Getter;
import lombok.Setter;

/**
 * Everything step 4 reads for one confirmed flow (step4 5.1). Built once per flow by {@link FactCollector};
 * the generation stages are pure functions of this object, which keeps them unit-testable.
 */
@Getter
@Setter
public class TestGenFacts {

    /** CONFIRMED (or SUPERSEDED) snapshot header. */
    private UfHeader header;
    /** USER_PROCESS_FLOW rows in STEP_SEQ order (selectSteps view, tables parsed). */
    private List<Step> steps = new ArrayList<>();
    private List<Phase> phases = new ArrayList<>();
    /** The confirmed flow as its diagram is drawn from (Node.seq = STEP_SEQ), and the limits it is drawn with. */
    private com.testmanager.analyzer.ai.structure.FlowStructure structure;
    private int mermaidMaxDepth = 4;
    private int mermaidMaxSteps = 150;
    /** METHOD_ID of step methods that only read a value out of a row ({@link ValueReaders}). */
    private java.util.Set<Long> valueReaders = new java.util.HashSet<>();

    /** Analysis RUN / flow the facts were read from: the confirmed flow's own, else the latest one with its flow key. */
    private Long factRunId;
    private Long factFlowId;

    private Long entryMethodId;
    private String entryClassFqn;
    private String entryMethodName;
    private String entryType;
    private String httpMethod;
    private String urlPath;
    private String returnType;
    /** Entry method parameters (TB_METHOD_PARAM). */
    private List<Param> params = new ArrayList<>();
    /** DTO fields by type FQN (TB_TYPE_FIELD of BASE_RUN_ID); filled lazily by the collector. */
    private Map<String, List<Field>> typeFields = new LinkedHashMap<>();
    /** True when the base RUN has TB_TYPE_FIELD rows at all (pre-V7 RUNs do not, W6). */
    private boolean typeFieldFacts;
    /** SQL statements of the steps by SQL_KEY. */
    private Map<String, Sql> sqls = new LinkedHashMap<>();
    /** Method snippets (entry + step methods) by METHOD_ID, for branch hints. */
    private Map<Long, String> snippets = new LinkedHashMap<>();

    /**
     * Screen link of the entry endpoint (TB_FE_ENDPOINT_LINK): LINKED, DEFINED_ONLY, SERVER_ONLY, UNLINKED; NO_SCREEN for a system
     * type without screens; null when no frontend analysis judged it.
     */
    private String screenLink;
    /**
     * Where a screen calls the entry (TB_FE_ENDPOINT_LINK evidence) when LINKED; the UI steps use it when the screen
     * analysis found no API call record (form submit, location.href) or no menu mapping for the entry.
     */
    private ScreenEvidence screenEvidence;
    /** Menus linked to the entry method, best first. */
    private List<Menu> menus = new ArrayList<>();
    /** Screen API calls that invoke the entry method, event-bound first. */
    private List<UiCall> uiCalls = new ArrayList<>();
    /** Table → column meta (TB_DB_COLUMN_META). */
    private Map<String, List<ColumnMeta>> columnMeta = new LinkedHashMap<>();
    private List<String> warnings = new ArrayList<>();

    public record Step(int stepSeq, int originSeq, String stepPathHash, Integer parentStepSeq, int callDepth, Long methodId,
                       String className, String methodName, String stepType, String callKind, String sqlKey, String sqlType,
                       List<String> tables, String bizTerm, String desc, boolean verifyPoint, String verifyNote,
                       Integer phaseNo, String stepName) {
        public Step withMethodId(Long id) {
            return new Step(stepSeq, originSeq, stepPathHash, parentStepSeq, callDepth, id, className, methodName, stepType, callKind,
                    sqlKey, sqlType, tables, bizTerm, desc, verifyPoint, verifyNote, phaseNo, stepName);
        }

        public String label() {
            if (bizTerm != null && !bizTerm.isBlank()) {
                return bizTerm;
            }
            if (desc != null && !desc.isBlank()) {
                String d = desc.strip();
                int dot = d.indexOf('.');
                return dot > 0 && dot < 80 ? d.substring(0, dot) : (d.length() > 80 ? d.substring(0, 80) : d);
            }
            return stepName != null ? stepName : methodName;
        }

        public boolean external() {
            return com.testmanager.analyzer.model.CallKind.isExternalInterface(callKind)
                    || com.testmanager.analyzer.model.CallKind.isExternalInterface(stepType);
        }

        public boolean validator() {
            return "VALIDATOR".equals(stepType) || className != null && (className.endsWith("Validator") || className.endsWith("Checker"));
        }

        public boolean dml() {
            return sqlKey != null && sqlType != null && sqlType.matches("INSERT|UPDATE|DELETE|MERGE");
        }
    }

    public record Phase(int phaseNo, String name, String desc, int fromSeq, int toSeq) {
    }

    public record Param(int seq, String name, String type, String typeFqn, String inputSource, String sourceName,
                        boolean required, List<Map<String, Object>> annotations) {
    }

    public record Field(String typeFqn, int seq, String name, String jsonName, String type, String typeFqn2,
                        boolean collection, String elementTypeFqn, List<Map<String, Object>> annotations, String comment) {
        public String key() {
            return jsonName != null && !jsonName.isBlank() ? jsonName : name;
        }
    }

    /** @param templateSql MyBatis template (includes inlined, dynamic tags kept); null before V34 RUNs */
    public record Sql(String sqlKey, String stmtType, String staticSql, boolean dynamic, boolean hasDollar,
                      String dynamicTagsJson, String templateSql) {
        public Sql(String sqlKey, String stmtType, String staticSql, boolean dynamic, boolean hasDollar, String dynamicTagsJson) {
            this(sqlKey, stmtType, staticSql, dynamic, hasDollar, dynamicTagsJson, null);
        }
    }

    public record Menu(String menuId, String menuPath, String roleType, String entryScreenKey, boolean confirmed) {
    }

    /**
     * One screen call of the entry method.
     *
     * @param bindings  form key → binding (element locator, label, required, max length)
     * @param eventType LOAD (the screen sends it by itself) / CUSTOM / click …, null when not recorded
     * @param routes    routes of the screen (/approvals/:id?), empty for server-rendered screens
     */
    public record UiCall(long callId, long screenId, String screenKey, String screenName, String httpMethod, String urlNorm,
                         String triggerLocator, List<String> triggerCandidates, String triggerText, String triggerKey,
                         Map<String, Binding> bindings, String eventType, List<String> routes) {
        public UiCall(long callId, long screenId, String screenKey, String screenName, String httpMethod, String urlNorm,
                      String triggerLocator, List<String> triggerCandidates, String triggerText, String triggerKey,
                      Map<String, Binding> bindings) {
            this(callId, screenId, screenKey, screenName, httpMethod, urlNorm, triggerLocator, triggerCandidates, triggerText, triggerKey,
                    bindings, null, List.of());
        }
    }

    public record Binding(String paramName, String valueSource, String constValue, String backendParamPath, Long elementId,
                          String elementKey, String elementType, String inputType, String label, boolean required,
                          Integer maxLength, String locator, List<String> candidates, String screenKey) {
    }

    /**
     * Screen-link evidence of the entry.
     *
     * @param trigger     representative trigger text of the judgment ("X.jsp [common.btn.save] 버튼 → fn_save()")
     * @param screenFile  screen file of the trigger (relative to the frontend source root), null for a menu trigger
     * @param screenKey   TB_FE_SCREEN key of that file, null when not found
     * @param buttonLabel button text, message codes resolved ("저장"), null when the trigger is not a labelled element
     * @param buttonCode  message code of the button ("common.btn.save"), null when the label was literal text
     * @param element     markup tag of the trigger when it has no label ("tr"), else null
     * @param chain       JS functions from the trigger to the call ("X.jsp [저장] 버튼 → fn_save()"), null when direct
     * @param menuId      menu of the URL module in the menu tree (MenuTitles), null when none matches
     * @param menuPath    menu path: menu trigger of the evidence, else the menu of the URL module
     * @param menuTrigger true when opening the menu itself calls the entry (list.do as the menu URL)
     */
    public record ScreenEvidence(Long feRunId, String trigger, String screenFile, Integer line, String screenKey, String screenName,
                                 String buttonLabel, String buttonCode, String element, String chain, String menuId,
                                 String menuPath, boolean menuTrigger) {
        /** File name without folder and extension: CpclSatAplcntModify. */
        public String screenTitle() {
            if (screenName != null && !screenName.isBlank()) {
                return screenName;
            }
            if (screenFile == null) {
                return null;
            }
            String n = screenFile.substring(screenFile.lastIndexOf('/') + 1);
            int dot = n.lastIndexOf('.');
            return dot > 0 ? n.substring(0, dot) : n;
        }
    }

    /** @param comments column comment (ALL_COL_COMMENTS / CSV), the label of a screen input bound to the column */
    public record ColumnMeta(String table, String column, String dataType, Integer dataLength, boolean nullable, Integer pkPosition,
                             String comments) {
        public ColumnMeta(String table, String column, String dataType, Integer dataLength, boolean nullable, Integer pkPosition) {
            this(table, column, dataType, dataLength, nullable, pkPosition, null);
        }
    }

    public Step step(int stepSeq) {
        for (Step s : steps) {
            if (s.stepSeq() == stepSeq) {
                return s;
            }
        }
        return null;
    }

    public String menuPath() {
        return menus.isEmpty() ? null : menus.get(0).menuPath();
    }
}
