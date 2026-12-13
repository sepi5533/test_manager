package com.testmanager.analyzer.persist;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.CaptureEventFact;
import com.testmanager.analyzer.frontend.model.CaptureFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ParamBindingFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;

/**
 * Frontend facts (design 8, V4): inserts and per-RUN deletes, used through {@link BatchWriter}
 * (ExecutorType.BATCH), and reads by RUN for the API, reports and runtime capture.
 * Generated from the V4 DDL; see FrontendFactMapper.xml.
 */
@Mapper
public interface FrontendFactMapper {

    void insertMenu(@Param("runId") long runId, @Param("f") MenuFact f);

    List<MenuFact> selectMenus(@Param("runId") long runId);

    void deleteMenus(@Param("runId") long runId);

    void insertScreen(@Param("runId") long runId, @Param("f") ScreenFact f);

    List<ScreenFact> selectScreens(@Param("runId") long runId);

    void deleteScreens(@Param("runId") long runId);

    void insertViewResolve(@Param("runId") long runId, @Param("f") ViewResolveFact f);

    List<ViewResolveFact> selectViewResolves(@Param("runId") long runId);

    void deleteViewResolves(@Param("runId") long runId);

    void insertRel(@Param("runId") long runId, @Param("f") ScreenRelFact f);

    List<ScreenRelFact> selectRels(@Param("runId") long runId);

    void deleteRels(@Param("runId") long runId);

    void insertElement(@Param("runId") long runId, @Param("f") ElementFact f);

    List<ElementFact> selectElements(@Param("runId") long runId);

    void deleteElements(@Param("runId") long runId);

    void insertEvent(@Param("runId") long runId, @Param("f") EventFact f);

    List<EventFact> selectEvents(@Param("runId") long runId);

    void deleteEvents(@Param("runId") long runId);

    void insertCall(@Param("runId") long runId, @Param("f") ApiCallFact f);

    List<ApiCallFact> selectCalls(@Param("runId") long runId);

    void deleteCalls(@Param("runId") long runId);

    void insertParam(@Param("runId") long runId, @Param("f") ParamBindingFact f);

    List<ParamBindingFact> selectParams(@Param("runId") long runId);

    void deleteParams(@Param("runId") long runId);

    void insertMenuScreen(@Param("runId") long runId, @Param("f") MenuScreenFact f);

    List<MenuScreenFact> selectMenuScreens(@Param("runId") long runId);

    void deleteMenuScreens(@Param("runId") long runId);

    void insertMenuProgram(@Param("runId") long runId, @Param("f") MenuProgramFact f);

    List<MenuProgramFact> selectMenuPrograms(@Param("runId") long runId);

    void deleteMenuPrograms(@Param("runId") long runId);

    void insertCapture(@Param("runId") long runId, @Param("f") CaptureFact f);

    List<CaptureFact> selectCaptures(@Param("runId") long runId);

    void deleteCaptures(@Param("runId") long runId);

    void insertCaptureEvent(@Param("runId") long runId, @Param("f") CaptureEventFact f);

    List<CaptureEventFact> selectCaptureEvents(@Param("runId") long runId);

    void deleteCaptureEvents(@Param("runId") long runId);
}
