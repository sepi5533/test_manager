package com.testmanager.analyzer.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.system.SystemSourceService.SourceUnit;

/** A RUN started from a source unit (system_info_manager 4.6) and the OPTIONS_JSON values the pipeline reads. */
class RunSourceUnitTest {

    private static SourceUnit unit(String role, String vcs, boolean active) {
        return new SourceUnit(7, "cpms_webcontent", "화면 WebContent", role, vcs, "https://git/cpms.git", "develop",
                "F:\\cpms\\WebContent", List.of("localenv", "DATABASE"), List.of(), false, "MS949", "JAVA_8", 56L, active, true);
    }

    private static RunCreateRequest req(String project, String kind, Long linked, String branch) {
        return new RunCreateRequest(project, null, null, null, branch, null, null, "MANUAL", kind, linked, null, 7L);
    }

    @Test
    void localFrontendUnitFillsTheTargetAndLinksTheBaselineBackend() {
        RunCreateRequest r = AnalysisRunService.fromSource(req(null, null, null, null), unit("FRONTEND", "LOCAL", true));
        assertEquals("cpms_webcontent", r.projectCode());
        assertEquals("LOCAL", r.vcsType());
        assertEquals("F:\\cpms\\WebContent", r.sourcePath());
        assertNull(r.repoUrl());
        assertNull(r.branch());
        assertEquals("FRONTEND", r.sourceKind());
        assertEquals(56L, r.linkedRunId());
        assertEquals(7L, r.sourceId());
    }

    @Test
    void requestValuesWinOverTheUnit() {
        RunCreateRequest r = AnalysisRunService.fromSource(req("cpms_webcontent", "FULL", 60L, "feature/x"), unit("FRONTEND", "GIT", true));
        assertEquals("https://git/cpms.git", r.repoUrl());
        assertNull(r.sourcePath());
        assertEquals("feature/x", r.branch());
        assertEquals("FULL", r.sourceKind());
        assertEquals(60L, r.linkedRunId());
        assertEquals("develop", AnalysisRunService.fromSource(req(null, "BACKEND", null, " "), unit("BACKEND", "GIT", true)).branch());
    }

    @Test
    void refusedUnits() {
        assertThrows(AnalyzerException.class, () -> AnalysisRunService.fromSource(req(null, null, null, null), unit("SQL", "LOCAL", true)));
        assertThrows(AnalyzerException.class, () -> AnalysisRunService.fromSource(req(null, null, null, null), unit("BACKEND", "LOCAL", false)));
        assertThrows(AnalyzerException.class, () -> AnalysisRunService.fromSource(req("hrapi", null, null, null), unit("BACKEND", "LOCAL", true)));
    }

    @Test
    void optionsCarryTheUnitValuesAndFallBackToGlobal() {
        Map<String, Object> o = new LinkedHashMap<>();
        AnalysisRunService.putSourceOptions(o, unit("FULL", "LOCAL", true));
        assertEquals(7L, o.get("sourceId"));
        assertFalse(o.containsKey(RunOptions.LIB_DIRS));
        assertFalse(o.containsKey(RunOptions.INCLUDE_TEST));

        AnalyzerProperties props = new AnalyzerProperties();
        RunOptions opts = RunOptions.of(JsonUtil.toJson(o));
        List<String> ex = opts.excludeDirs(props);
        assertTrue(ex.containsAll(props.getSource().getExcludeDirs()), "global list kept");
        assertTrue(ex.contains("localenv") && ex.contains("DATABASE"));
        assertEquals("JAVA_8", opts.languageLevel(props));
        assertEquals("x-windows-949", opts.charset(props).name());

        RunOptions none = RunOptions.of("{\"phase\":2,\"ai\":\"AUTO\"}");
        assertEquals(props.getSource().getExcludeDirs(), none.excludeDirs(props));
        assertEquals(props.getLanguageLevel(), none.languageLevel(props));
        assertEquals(props.getCharsetFallback(), none.charset(props).name().equals("x-windows-949") ? "MS949" : none.charset(props).name());
        assertEquals(props.getSource().isIncludeTestSources(), none.includeTestSources(props));
        assertNull(RunOptions.of((String) null).charset());
    }
}
