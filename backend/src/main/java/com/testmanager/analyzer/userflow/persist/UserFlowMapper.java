package com.testmanager.analyzer.userflow.persist;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.testmanager.analyzer.userflow.model.FlowHead;
import com.testmanager.analyzer.userflow.model.UfHeader;

/**
 * USER_* tables of the step-3 editor (step3 10장). RAW_METHOD_MATRIX and TB_AI_* are only read here; the
 * only RUN-side write is the lazily computed fingerprint of TB_ANALYSIS_FLOW (9.1). A CONFIRMED snapshot
 * is never updated except {@link #supersede} (CONFIRMED → SUPERSEDED), and child-row deletes are guarded
 * by {@code STATUS = 'DRAFT'} (10.1).
 */
@Mapper
public interface UserFlowMapper {

    // ------------------------------------------------------------------ RUN side (read + fingerprint)

    FlowHead findFlowHead(@Param("flowId") long flowId);

    void updateFingerprints(@Param("flowId") long flowId, @Param("structFp") String structFp, @Param("aiFp") String aiFp);

    List<Long> selectFlowsNeedingFingerprint(@Param("runId") long runId);

    List<Map<String, Object>> selectFlows(@Param("runId") long runId, @Param("projectCode") String projectCode,
                                          @Param("menuRunId") Long menuRunId, @Param("linkRunId") Long linkRunId,
                                          @Param("view") String view, @Param("q") String q, @Param("entryType") String entryType,
                                          @Param("aiStatus") String aiStatus, @Param("confirm") String confirm,
                                          @Param("menuOnly") boolean menuOnly, @Param("verifyOnly") boolean verifyOnly,
                                          @Param("flowIdChunks") List<List<Long>> flowIdChunks,
                                          @Param("excludeChunks") List<List<Long>> excludeChunks, @Param("sort") String sort,
                                          @Param("offset") int offset, @Param("size") int size);

    /** flowId, urlPath, inheritedEntry (Y: entry method declared in a supertype file), menuPath of every listed flow. */
    String findSystemType(@Param("projectCode") String projectCode);

    long countFlows(@Param("runId") long runId, @Param("projectCode") String projectCode,
                    @Param("menuRunId") Long menuRunId, @Param("linkRunId") Long linkRunId,
                    @Param("view") String view, @Param("q") String q,
                    @Param("entryType") String entryType, @Param("aiStatus") String aiStatus,
                    @Param("confirm") String confirm, @Param("menuOnly") boolean menuOnly,
                    @Param("verifyOnly") boolean verifyOnly, @Param("flowIdChunks") List<List<Long>> flowIdChunks,
                    @Param("excludeChunks") List<List<Long>> excludeChunks);

    /** FRONTEND RUN whose menu tree names the flows of a backend RUN: the one linked to it, else the latest one with menus. */
    Long findMenuRunId(@Param("runId") long runId, @Param("projectCode") String projectCode);

    List<Map<String, Object>> selectMenuTree(@Param("menuRunId") long menuRunId);

    /** Menu whose entry URL shares the module path of {@code urlPath} (exact URL first, then the longest prefix). */
    Map<String, Object> findMenuByUrl(@Param("menuRunId") long menuRunId, @Param("urlPath") String urlPath,
                                      @Param("methodId") Long methodId);

    Map<String, Object> findMethodSource(@Param("methodId") long methodId);

    // ------------------------------------------------------------------ header

    UfHeader findHeader(@Param("uflowId") long uflowId);

    UfHeader findByStatus(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash,
                          @Param("status") String status);

    /** Row lock on the current CONFIRMED snapshot of a flow key (serializes confirms, 8.3 step 4). */
    UfHeader lockConfirmed(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash);

    Integer maxVersion(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash);

    List<UfHeader> selectVersions(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash);

    void insertHeader(@Param("h") UfHeader h);

    /** Draft save: optimistic lock on LOCK_VERSION. Returns 0 when the version moved (HITL-003). */
    int updateDraftHeader(@Param("h") UfHeader h, @Param("expectedLockVersion") long expectedLockVersion);

    int confirmDraft(@Param("h") UfHeader h);

    int supersede(@Param("uflowId") long uflowId);

    int deleteDraft(@Param("uflowId") long uflowId);

    List<UfHeader> selectConfirmedForProject(@Param("projectCode") String projectCode,
                                             @Param("updatedSince") java.time.LocalDateTime updatedSince,
                                             @Param("offset") int offset, @Param("size") int size);

    long countConfirmedForProject(@Param("projectCode") String projectCode,
                                  @Param("updatedSince") java.time.LocalDateTime updatedSince);

    // ------------------------------------------------------------------ children

    void insertStep(@Param("uflowId") long uflowId, @Param("s") Map<String, Object> s);

    void insertExcluded(@Param("uflowId") long uflowId, @Param("x") Map<String, Object> x);

    void insertPhase(@Param("uflowId") long uflowId, @Param("p") Map<String, Object> p);

    void insertEditLog(@Param("uflowId") long uflowId, @Param("l") Map<String, Object> l);

    int deleteDraftSteps(@Param("uflowId") long uflowId);

    int deleteDraftExcluded(@Param("uflowId") long uflowId);

    int deleteDraftPhases(@Param("uflowId") long uflowId);

    List<Map<String, Object>> selectSteps(@Param("uflowId") long uflowId);

    List<Map<String, Object>> selectExcluded(@Param("uflowId") long uflowId);

    List<Map<String, Object>> selectPhases(@Param("uflowId") long uflowId);

    List<Map<String, Object>> selectEditLog(@Param("uflowId") long uflowId);

    List<Map<String, Object>> selectFeedback(@Param("projectCode") String projectCode, @Param("field") String field,
                                             @Param("since") java.time.LocalDateTime since,
                                             @Param("offset") int offset, @Param("size") int size);

    // ------------------------------------------------------------------ lock (8.5)

    Map<String, Object> findLock(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash);

    int insertLock(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash,
                   @Param("user") String user, @Param("clientId") String clientId, @Param("ttlMinutes") int ttlMinutes);

    /** Takes over an expired lock or extends the caller's own lock. */
    int refreshLock(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash,
                    @Param("user") String user, @Param("clientId") String clientId, @Param("ttlMinutes") int ttlMinutes);

    int deleteLock(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash,
                   @Param("user") String user);

    int purgeExpiredLocks();

    /** DB wall clock, the same clock TIMESTAMP columns are written with (avoids JVM/DB time-zone skew). */
    java.time.LocalDateTime dbNow();
}
