package com.testmanager.analyzer.run;

/** Pipeline stages of design 6 (stage = state reached after it completes). */
public enum RunStage {
    ACCEPTED, SOURCE_READY, PARSED, SQL_ANALYZED, META_LOADED, FLOW_BUILT,
    /** Frontend screen analysis ([1-1단계], frontend_screen_analyzer_design 3.2). */
    FE_SCANNED, FE_PARSED, FE_LINKED,
    DIFFED, AI_DONE, COMPLETED
}
