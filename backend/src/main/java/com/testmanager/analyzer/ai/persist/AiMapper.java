package com.testmanager.analyzer.ai.persist;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.testmanager.analyzer.ai.cache.AnnotationCache;
import com.testmanager.analyzer.ai.model.CallLog;
import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.ai.model.FlowSummary;
import com.testmanager.analyzer.ai.model.StepAi;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * AI tables and the AI columns of RAW_METHOD_MATRIX (design 13장). Writes go through
 * {@link com.testmanager.analyzer.persist.BatchWriter} so one flow is one transaction; only AI
 * columns, VERIFY_SUGGEST, VERIFY_CONFLICT_YN, PHASE_NO and TB_ANALYSIS_FLOW.AI_STATUS are updated (13.1).
 */
@Mapper
public interface AiMapper {

    // ------------------------------------------------------------------ writes

    void updateStepAi(@Param("f") StepAi f);

    void clearStepAi(@Param("runId") long runId);

    void updateFlowStatus(@Param("flowId") long flowId, @Param("status") String status);

    void updateFlowStatusForRun(@Param("runId") long runId, @Param("status") String status);

    void deleteSummaries(@Param("runId") long runId);

    void deleteSummary(@Param("flowId") long flowId);

    void deletePhases(@Param("runId") long runId);

    void deletePhasesOfFlow(@Param("flowId") long flowId);

    void insertSummary(@Param("runId") long runId, @Param("f") FlowSummary f);

    void insertPhase(@Param("runId") long runId, @Param("f") FlowPhase f);

    void insertCallLog(@Param("runId") long runId, @Param("f") CallLog f);

    // ------------------------------------------------------------------ cache (13.3)

    String findCache(@Param("cacheKey") String cacheKey);

    int touchCache(@Param("cacheKey") String cacheKey);

    void mergeCache(@Param("cacheKey") String cacheKey, @Param("methodKeyHash") String methodKeyHash,
                    @Param("bodyHash") String bodyHash, @Param("groundingHash") String groundingHash,
                    @Param("model") String model, @Param("promptVersion") String promptVersion,
                    @Param("resultJson") String resultJson);

    default void mergeCache(AnnotationCache.Entry e) {
        mergeCache(e.cacheKey(), e.methodKeyHash(), e.bodyHash(), e.groundingHash(), e.model(), e.promptVersion(),
                e.resultJson());
    }

    int purgeCache(@Param("days") int days);

    // ------------------------------------------------------------------ facts of a stored RUN

    List<MethodFact> selectMethods(@Param("runId") long runId);

    List<ParamFact> selectParams(@Param("runId") long runId);

    List<CallFact> selectCalls(@Param("runId") long runId);

    List<SqlStmtFact> selectSqls(@Param("runId") long runId);

    List<Map<String, Object>> selectSqlMaps(@Param("runId") long runId);

    List<FlowFact> selectFlows(@Param("runId") long runId);

    List<FlowStep> selectSteps(@Param("runId") long runId);

    List<Map<String, Object>> selectStoredDesc(@Param("runId") long runId);

    Long findLinkedFrontendRun(@Param("runId") long runId);

    // ------------------------------------------------------------------ API reads (14장)

    Map<String, Object> findFlow(@Param("flowId") long flowId);

    List<Map<String, Object>> selectStepsView(@Param("flowId") long flowId);

    Map<String, Object> selectSummary(@Param("flowId") long flowId);

    List<FlowPhase> selectPhases(@Param("flowId") long flowId);

    List<Map<String, Object>> countFlowStatus(@Param("runId") long runId);

    List<Long> selectFlowIdsNotIn(@Param("runId") long runId, @Param("status") String status);

    List<Map<String, Object>> selectCallLogs(@Param("runId") Long runId, @Param("result") String result,
                                             @Param("offset") int offset, @Param("size") int size);

    long countCallLogs(@Param("runId") Long runId, @Param("result") String result);
}
