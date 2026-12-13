package com.testmanager.analyzer.persist;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** RUN state and read queries (autocommit, Spring-managed session). */
@Mapper
public interface AnalysisRunMapper {

    long nextRunId();

    long nextIdBlock();

    void insertRun(RunRecord run);

    RunRecord findRun(@Param("runId") long runId);

    Long findActiveDuplicate(RunRecord run);

    /** Number of registered systems (system master), and whether {@code code} is one of them. */
    long countSystems();

    long countSystem(@org.apache.ibatis.annotations.Param("code") String code);

    List<RunRecord> listRuns(@Param("projectCode") String projectCode, @Param("status") String status,
                             @Param("offset") int offset, @Param("limit") int limit);

    long countRuns(@Param("projectCode") String projectCode, @Param("status") String status);

    void markStarted(@Param("runId") long runId);

    void updateProgress(@Param("runId") long runId, @Param("currentStage") String currentStage,
                        @Param("statsJson") String statsJson);

    void updateCommit(@Param("runId") long runId, @Param("commitId") String commitId);

    void markCompleted(@Param("runId") long runId, @Param("statsJson") String statsJson);

    void markFailed(@Param("runId") long runId, @Param("failedStage") String failedStage,
                    @Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage,
                    @Param("statsJson") String statsJson);

    int failInterrupted(@Param("errorCode") String errorCode, @Param("errorMessage") String errorMessage);

    List<Map<String, Object>> issueSummary(@Param("runId") long runId);

    List<Map<String, Object>> unresolvedByReason(@Param("runId") long runId, @Param("limit") int limit);

    List<Map<String, Object>> flowSummary(@Param("runId") long runId, @Param("limit") int limit);

    /**
     * Counts of one column of a TB_FE_* table for the RUN. table / col / dim are inlined into the SQL:
     * callers pass compile-time constants only (RunReportService.FE_COUNTS), never request values.
     */
    List<Map<String, Object>> feCount(@Param("runId") long runId, @Param("table") String table, @Param("col") String col,
                                      @Param("dim") String dim);

    Map<String, Object> feMenuCoverage(@Param("runId") long runId);

    List<Map<String, Object>> feUnmatchedCalls(@Param("runId") long runId, @Param("limit") int limit);

    List<Map<String, Object>> feMenusWithoutScreen(@Param("runId") long runId, @Param("limit") int limit);
}
