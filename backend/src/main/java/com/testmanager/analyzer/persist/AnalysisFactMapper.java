package com.testmanager.analyzer.persist;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.IssueFact;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.MethodSqlLink;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/** Fact inserts, used through {@link BatchWriter} (ExecutorType.BATCH). */
@Mapper
public interface AnalysisFactMapper {

    void insertIssue(@Param("runId") long runId, @Param("f") IssueFact f);

    void insertMethod(@Param("runId") long runId, @Param("f") MethodFact f);

    void insertParam(@Param("runId") long runId, @Param("f") ParamFact f);

    void insertTypeField(@Param("runId") long runId, @Param("f") com.testmanager.analyzer.model.TypeFieldFact f);

    void deleteTypeFields(@Param("runId") long runId);

    void insertCall(@Param("runId") long runId, @Param("f") CallFact f);

    void insertMemberRef(@Param("runId") long runId, @Param("f") com.testmanager.analyzer.model.MemberRefFact f);

    void deleteMemberRefs(@Param("runId") long runId);

    void insertTypeRel(@Param("runId") long runId, @Param("f") com.testmanager.analyzer.model.InheritanceFacts.TypeRel f);

    void deleteTypeRels(@Param("runId") long runId);

    void insertMethodOverride(@Param("runId") long runId, @Param("f") com.testmanager.analyzer.model.InheritanceFacts.Override f);

    void deleteMethodOverrides(@Param("runId") long runId);

    void insertSql(@Param("runId") long runId, @Param("f") SqlStmtFact f);

    void insertSqlMap(@Param("runId") long runId, @Param("f") MethodSqlLink f);

    void insertFlow(@Param("runId") long runId, @Param("f") FlowFact f);

    void insertStep(@Param("runId") long runId, @Param("f") FlowStep f);

    /** Removes what a stage wrote, so a stage can run again for the same RUN_ID. */
    void deleteIssues(@Param("runId") long runId, @Param("stage") String stage);

    void deleteMethods(@Param("runId") long runId);

    void deleteParams(@Param("runId") long runId);

    void deleteCalls(@Param("runId") long runId);

    void deleteSqls(@Param("runId") long runId);

    void deleteSqlMaps(@Param("runId") long runId);

    void deleteFlows(@Param("runId") long runId);

    void deleteSteps(@Param("runId") long runId);
}
