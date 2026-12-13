package com.testmanager.analyzer.persist;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;

/**
 * Reads for the frontend analyzer: backend facts of the linked RUN (FRONTEND RUN, design 3.2),
 * USER_FE_MAPPING decisions (design 9.5) and capture status updates.
 */
@Mapper
public interface FrontendQueryMapper {

    List<MethodFact> selectMethods(@Param("runId") long runId);

    List<ParamFact> selectParams(@Param("runId") long runId);

    List<CallFact> selectCalls(@Param("runId") long runId);

    List<FlowFact> selectFlows(@Param("runId") long runId);

    List<com.testmanager.analyzer.frontend.model.ViewResolveFact> selectViewResolves(@Param("runId") long runId);

    List<FlowStep> selectSteps(@Param("runId") long runId);

    List<UserDecision> selectDecisions(@Param("projectCode") String projectCode, @Param("activeOnly") boolean activeOnly);

    UserDecision findDecision(@Param("decisionId") long decisionId);

    void insertDecision(@Param("d") UserDecision d);

    int deactivateDecision(@Param("decisionId") long decisionId, @Param("decidedBy") String decidedBy);

    int updateCaptureStatus(@Param("captureId") long captureId, @Param("status") String status, @Param("statsJson") String statsJson);

    int countFrontendFacts(@Param("runId") long runId);
}
