package com.testmanager.analyzer.testgen.persist;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.testmanager.analyzer.testgen.gen.Spec;

/**
 * Step-4 tables (step4 11장). Writes go only to TEST_* and TB_TEST*_/TB_TESTGEN_* tables.
 * TB_TESTGEN_ITEM, TB_TEST_SPEC_SNAPSHOT and TB_TEST_SPEC_EDIT_LOG are INSERT only.
 */
@Mapper
public interface TestSpecMapper {

    // ------------------------------------------------------------------ scenario
    Map<String, Object> findScenario(@Param("scenarioId") String scenarioId);

    Map<String, Object> findScenarioByFlowKey(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash);

    Map<String, Object> lockScenario(@Param("scenarioId") String scenarioId);

    List<Map<String, Object>> selectScenarios(@Param("projectCode") String projectCode, @Param("q") String q,
                                              @Param("bizCode") String bizCode, @Param("status") String status,
                                              @Param("stale") Boolean stale, @Param("hashChunks") List<List<String>> hashChunks,
                                              @Param("analysisRunId") Long analysisRunId, @Param("otherRuns") boolean otherRuns,
                                              @Param("offset") int offset, @Param("size") int size);

    long countScenarios(@Param("projectCode") String projectCode, @Param("q") String q, @Param("bizCode") String bizCode,
                        @Param("status") String status, @Param("stale") Boolean stale,
                        @Param("hashChunks") List<List<String>> hashChunks, @Param("analysisRunId") Long analysisRunId,
                        @Param("otherRuns") boolean otherRuns);

    void insertScenario(@Param("s") Spec.Scenario s);

    /** Header update with optimistic lock. Returns 0 when LOCK_VERSION moved (TGEN-003). */
    int updateScenario(@Param("s") Spec.Scenario s, @Param("expectedLockVersion") long expectedLockVersion);

    int updateScenarioStatus(@Param("scenarioId") String scenarioId, @Param("status") String status,
                             @Param("user") String user, @Param("expectedLockVersion") Long expectedLockVersion);

    int confirmScenario(@Param("scenarioId") String scenarioId, @Param("specVersion") int specVersion,
                        @Param("user") String user, @Param("expectedLockVersion") long expectedLockVersion);

    /** Review workflow: REQUESTED (by the author) / APPROVED · REJECTED (by the reviewer) / NONE (reset on edit). */
    int reviewScenario(@Param("scenarioId") String scenarioId, @Param("status") String status, @Param("user") String user,
                       @Param("comment") String comment, @Param("expectedLockVersion") Long expectedLockVersion);

    /** A spec edit: bumps the lock, stores the validation and resets the review (an approval covers the reviewed content only). */
    int touchEditedScenario(@Param("scenarioId") String scenarioId, @Param("user") String user,
                            @Param("validationJson") String validationJson);

    int touchScenario(@Param("scenarioId") String scenarioId, @Param("user") String user,
                      @Param("validationJson") String validationJson);

    /** Stores a validation result without taking the edit lock (a check, not an edit). */
    int storeValidation(@Param("scenarioId") String scenarioId, @Param("validationJson") String validationJson);

    int markStale(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash, @Param("uflowId") long uflowId);

    int deleteScenario(@Param("scenarioId") String scenarioId);

    // ------------------------------------------------------------------ cases / steps / queries
    List<Map<String, Object>> selectCases(@Param("scenarioId") String scenarioId);

    Map<String, Object> findCase(@Param("tcId") String tcId);

    List<Map<String, Object>> selectSteps(@Param("scenarioId") String scenarioId, @Param("tcId") String tcId);

    List<Map<String, Object>> selectQueries(@Param("scenarioId") String scenarioId, @Param("tcId") String tcId);

    void insertCase(@Param("c") Spec.Case c);

    int updateCase(@Param("c") Spec.Case c);

    int setCaseStatus(@Param("scenarioId") String scenarioId, @Param("from") String from, @Param("to") String to);

    int confirmCases(@Param("scenarioId") String scenarioId);

    int deleteCase(@Param("tcId") String tcId);

    /** Execution results of a TC: a TC that has some is retired, never deleted. */
    int countResults(@Param("tcId") String tcId);

    int retireCase(@Param("tcId") String tcId);

    void insertStep(@Param("s") Spec.Step s);

    int deleteSteps(@Param("tcId") String tcId);

    void insertQuery(@Param("q") Spec.Query q);

    int deleteQueries(@Param("tcId") String tcId, @Param("stepSeq") int stepSeq);

    List<Map<String, Object>> selectReadyCases(@Param("projectCode") String projectCode,
                                               @Param("updatedSince") LocalDateTime updatedSince,
                                               @Param("channel") String channel, @Param("menuId") String menuId,
                                               @Param("offset") int offset, @Param("size") int size);

    // ------------------------------------------------------------------ snapshot / edit log
    void insertSnapshot(@Param("scenarioId") String scenarioId, @Param("specVersion") int specVersion,
                        @Param("flowId") long flowId, @Param("flowVersionNo") int flowVersionNo,
                        @Param("snapshotJson") String snapshotJson, @Param("statsJson") String statsJson,
                        @Param("memo") String memo, @Param("user") String user);

    List<Map<String, Object>> selectSnapshots(@Param("scenarioId") String scenarioId);

    String findSnapshotJson(@Param("scenarioId") String scenarioId, @Param("specVersion") int specVersion);

    void insertEditLog(@Param("l") Map<String, Object> l);

    List<Map<String, Object>> selectEditLog(@Param("scenarioId") String scenarioId);

    List<Map<String, Object>> selectFeedback(@Param("projectCode") String projectCode, @Param("field") String field,
                                             @Param("since") LocalDateTime since, @Param("offset") int offset,
                                             @Param("size") int size);

    // ------------------------------------------------------------------ naming (6장)
    List<Map<String, Object>> selectBizCodes(@Param("projectCode") String projectCode);

    int deleteBizCodes(@Param("projectCode") String projectCode);

    void insertBizCode(@Param("projectCode") String projectCode, @Param("r") Map<String, Object> r, @Param("user") String user);

    Integer lockSeq(@Param("projectCode") String projectCode, @Param("scope") String scope);

    int insertSeq(@Param("projectCode") String projectCode, @Param("scope") String scope, @Param("nextNo") int nextNo);

    int updateSeq(@Param("projectCode") String projectCode, @Param("scope") String scope, @Param("nextNo") int nextNo);

    Integer maxScenarioNo(@Param("projectCode") String projectCode, @Param("bizCode") String bizCode);

    // ------------------------------------------------------------------ generation run (12장)
    void insertRun(@Param("r") Map<String, Object> r);

    Map<String, Object> findRun(@Param("genRunId") long genRunId);

    List<Map<String, Object>> selectRuns(@Param("projectCode") String projectCode, @Param("offset") int offset, @Param("size") int size);

    int countActiveRuns();

    int startRun(@Param("genRunId") long genRunId, @Param("total") int total);

    int progressRun(@Param("genRunId") long genRunId, @Param("done") int done, @Param("failed") int failed,
                    @Param("current") Long current);

    int finishRun(@Param("genRunId") long genRunId, @Param("status") String status, @Param("statsJson") String statsJson,
                  @Param("error") String error);

    int cancelRun(@Param("genRunId") long genRunId);

    String findRunCancel(@Param("genRunId") long genRunId);

    int failOrphanRuns();

    void insertItem(@Param("i") Map<String, Object> i);

    List<Map<String, Object>> selectItems(@Param("genRunId") long genRunId);

    // ------------------------------------------------------------------ targets
    List<Map<String, Object>> selectConfirmedFlows(@Param("projectCode") String projectCode,
                                                   @Param("uflowIds") List<Long> uflowIds,
                                                   @Param("since") LocalDateTime since);

    // ------------------------------------------------------------------ cache / column meta
    String findCache(@Param("cacheKey") String cacheKey, @Param("ttlDays") int ttlDays);

    int hitCache(@Param("cacheKey") String cacheKey);

    int insertCache(@Param("cacheKey") String cacheKey, @Param("pass") String pass, @Param("promptVer") String promptVer,
                    @Param("model") String model, @Param("json") String json);

    int deleteColumnMeta(@Param("projectCode") String projectCode, @Param("tableName") String tableName);

    void insertColumnMeta(@Param("projectCode") String projectCode, @Param("c") Map<String, Object> c, @Param("user") String user);

    void insertAiCallLog(@Param("l") Map<String, Object> l);

    LocalDateTime dbNow();
}
