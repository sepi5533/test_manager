package com.testmanager.analyzer.testgen.persist;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Read-only access to analysis facts for step 4 (step4 5.1). This mapper has no INSERT/UPDATE/DELETE:
 * step 4 never writes USER_*, RAW or fact tables (TestGenImmutabilityTest).
 */
@Mapper
public interface TestGenFactMapper {

    Map<String, Object> findAnalysisFlow(@Param("flowId") long flowId);

    Map<String, Object> findLatestAnalysisFlow(@Param("projectCode") String projectCode, @Param("flowKeyHash") String flowKeyHash);

    /** Methods of the steps of an analysis flow: stepKey (method signature), methodId. */
    List<Map<String, Object>> selectStepMethods(@Param("flowId") long flowId);

    Map<String, Object> findMethod(@Param("methodId") long methodId);

    List<Map<String, Object>> selectParams(@Param("methodId") long methodId);

    List<Map<String, Object>> selectMethodSnippets(@Param("methodIds") Collection<Long> methodIds);

    List<Map<String, Object>> selectTypeFields(@Param("runId") long runId, @Param("typeFqns") Collection<String> typeFqns);

    List<Map<String, Object>> selectSqls(@Param("runId") long runId, @Param("sqlKeys") Collection<String> sqlKeys);

    Long findLinkedFrontendRun(@Param("runId") long runId);

    /**
     * Screen link of an entry method by the latest judging frontend RUN: status (UNLINKED when judged without a row, null
     * when the method is not in the judged RUN), feRunId, beRunId, beMethodId, trigger, screenFile, evidenceJson; no row
     * when nothing was judged.
     */
    Map<String, Object> findScreenLink(@Param("runId") long runId, @Param("methodId") long methodId, @Param("projectCode") String projectCode);

    String findRunSourcePath(@Param("runId") long runId);

    String findClassFile(@Param("runId") long runId, @Param("classFqn") String classFqn, @Param("simpleName") String simpleName);

    Map<String, Object> findScreenByFile(@Param("feRunId") long feRunId, @Param("filePath") String filePath);

    /** Screen links of the URLs under a folder (urlPath, evidenceJson) of a frontend RUN: how one screen opens another. */
    List<Map<String, Object>> selectEndpointLinksUnder(@Param("feRunId") long feRunId, @Param("dir") String dir);

    String findSystemType(@Param("projectCode") String projectCode);

    List<Map<String, Object>> selectMenuPrograms(@Param("runIds") Collection<Long> runIds, @Param("methodId") long methodId);

    List<Map<String, Object>> selectMenuEntryScreens(@Param("runIds") Collection<Long> runIds, @Param("menuIds") Collection<String> menuIds);

    List<Map<String, Object>> selectApiCalls(@Param("runIds") Collection<Long> runIds, @Param("methodId") long methodId);

    List<Map<String, Object>> selectCallBindings(@Param("callIds") Collection<Long> callIds);

    List<Map<String, Object>> selectScreenInputs(@Param("screenIds") Collection<Long> screenIds);

    List<Map<String, Object>> selectColumnMeta(@Param("projectCode") String projectCode, @Param("tables") Collection<String> tables);

    List<String> selectActiveMappings(@Param("projectCode") String projectCode, @Param("kind") String kind);
}
