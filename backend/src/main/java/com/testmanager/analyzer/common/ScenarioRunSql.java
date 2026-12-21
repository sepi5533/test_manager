package com.testmanager.analyzer.common;

/**
 * Which analysis RUN a scenario belongs to, as SQL.
 *
 * <p>A confirmed flow is kept per project by its flow key (TB_USER_FLOW), not per RUN: a re-analysis that finds the same
 * entry point keeps it confirmed (or marks it RAW/AI 갱신). So a scenario belongs to every RUN whose analysis has its flow
 * key, the same rule the flow list uses; TB_USER_FLOW.BASE_RUN_ID is only the RUN the flow was first confirmed on.
 * Callers alias TEST_SCENARIO_MASTER as {@code s}.
 */
public final class ScenarioRunSql {

    private ScenarioRunSql() {
    }

    /** Condition: scenario {@code s}'s flow is in the analysis RUN bound to {@code :param}. */
    public static String inRun(String param) {
        return "EXISTS (SELECT 1 FROM TB_ANALYSIS_FLOW rf WHERE rf.RUN_ID = :" + param + " AND rf.FLOW_KEY_HASH = s.FLOW_KEY_HASH)";
    }

    /**
     * Expression: the latest analysis RUN of the project that has scenario {@code s}'s flow, else the RUN it was confirmed on.
     */
    public static final String LATEST_RUN = "NVL((SELECT MAX(rf.RUN_ID) FROM TB_ANALYSIS_FLOW rf JOIN TB_ANALYSIS_RUN rr ON rr.RUN_ID = rf.RUN_ID "
            + "WHERE rf.FLOW_KEY_HASH = s.FLOW_KEY_HASH AND rr.PROJECT_CODE = s.PROJECT_CODE), "
            + "(SELECT u.BASE_RUN_ID FROM TB_USER_FLOW u WHERE u.UFLOW_ID = s.FLOW_ID))";
}
