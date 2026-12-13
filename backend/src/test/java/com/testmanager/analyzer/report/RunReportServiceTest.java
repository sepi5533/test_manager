package com.testmanager.analyzer.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.AnalysisRunService;

/** The report's sections follow the RUN kind: FRONTEND runs get screen · menu · call metrics instead of Java nulls. */
class RunReportServiceTest {

    private final AnalysisRunService runs = mock(AnalysisRunService.class);
    private final AnalysisRunMapper mapper = mock(AnalysisRunMapper.class);
    private final RunReportService service = new RunReportService(runs, mapper, new AnalyzerProperties());

    private void run(long id, String kind, String stats) {
        RunRecord r = new RunRecord();
        r.setRunId(id);
        r.setProjectCode("cpms_webcontent");
        r.setVcsType("LOCAL");
        r.setSourcePath("F:/cpms/WebContent");
        r.setStatus("COMPLETED");
        r.setSourceKind(kind);
        r.setLinkedRunId("FRONTEND".equals(kind) ? 46L : null);
        r.setStatsJson(stats);
        when(runs.get(id)).thenReturn(r);
        when(mapper.issueSummary(id)).thenReturn(List.of());
        when(mapper.unresolvedByReason(eq(id), anyInt())).thenReturn(List.of());
        when(mapper.flowSummary(eq(id), anyInt())).thenReturn(List.of());
    }

    @Test
    void frontendRunShowsScreenMenuAndCallSections() {
        run(47, "FRONTEND", "{\"feElements\":9860,\"feCalls\":100,\"feCallMatchRate\":45.0,\"feMenuScreens\":0,"
                + "\"feViewConfigJSP\":\"XML+TILES\",\"issues\":{\"FE_LINKED\":{\"FE-011\":48}}}");
        when(mapper.feCount(anyLong(), anyString(), anyString(), anyString())).thenReturn(List.of());
        when(mapper.feCount(47, "TB_FE_API_CALL", "MATCH_STATUS", "callMatch"))
                .thenReturn(List.of(Map.of("K", "NO_HANDLER", "CNT", 48), Map.of("K", "MATCHED", "CNT", 45)));
        when(mapper.feMenuCoverage(47)).thenReturn(Map.of("MENUS", 266, "WITH_URL", 181, "WITH_SCREEN", 0, "WITH_CONTROLLER", 0));
        when(mapper.feUnmatchedCalls(eq(47L), anyInt())).thenReturn(List.of(
                Map.of("MATCH_STATUS", "NO_HANDLER", "HTTP_METHOD", "GET", "URL", "/cpjs/lglresult/list.do", "CNT", 10, "SCREENS", 1)));
        when(mapper.feMenusWithoutScreen(eq(47L), anyInt())).thenReturn(List.of(
                Map.of("MENU_ID", "COM_930402", "MENU_NAME", "FAQ 관리", "ENTRY_URL", "/cobz/faqmng/list.do")));

        String md = service.markdown(47);

        assertThat(md).startsWith("# 화면 분석 보고서 — RUN 47")
                .contains("FRONTEND (연결한 백엔드 RUN 46)")
                .contains("## 1. 화면 소스·파싱").contains("| 화면 요소 (유형별) | 9860 - |")
                .contains("| 뷰 설정 (JSP) | XML+TILES |")
                .contains("## 2. 메뉴 연결").contains("| 메뉴 (전체 / URL 있는 메뉴) | 266 / 181 |")
                .contains("| **화면이 연결된 메뉴** (URL 있는 메뉴 중, %) | 0 (0.0) |")
                .contains("## 3. 화면 호출 → 백엔드 연결").contains("| 매칭 상태 | {NO_HANDLER=48, MATCHED=45} |")
                .contains("| **백엔드 진입점 매칭률(%)** | 45.0 |")
                .contains("`/cpjs/lglresult/list.do`").contains("| COM_930402 | FAQ 관리 | `/cobz/faqmng/list.do` |")
                .contains("## 6. 이슈").contains("{FE-011=48}")
                .doesNotContain("Java 파일").doesNotContain("심볼 해석").doesNotContain("흐름 목록").doesNotContain("null / null");
        verify(mapper, never()).feCount(anyLong(), eq("TB_SRC_METHOD"), anyString(), anyString());
    }

    @Test
    void backendRunKeepsJavaSectionsAndSkipsFrontendQueries() {
        run(46, "BACKEND", "{\"javaFiles\":1200,\"javaFilesParsed\":1200,\"javaParseFailed\":0}");

        String md = service.markdown(46);

        assertThat(md).startsWith("# 파싱·해석률 보고서 — RUN 46").contains("## 1. 소스·파싱").contains("| Java 파일 | 1200 |")
                .contains("## 4. 흐름").contains("## 5. 이슈").contains("## 7. 흐름 목록")
                .doesNotContain("화면 소스").doesNotContain("메뉴 연결");
        verify(mapper, never()).feCount(anyLong(), anyString(), anyString(), anyString());
        verify(mapper, never()).feMenuCoverage(anyLong());
    }

    @Test
    void countedColumnsExistInTheSchema() throws Exception {
        String ddl = Files.readString(Path.of("src/main/resources/db/migration/V4__frontend_analyzer.sql"));
        for (String[] c : RunReportService.FE_COUNTS) {
            int t = ddl.indexOf("CREATE TABLE " + c[1] + " (");
            assertThat(t).as(c[1]).isPositive();
            String body = ddl.substring(t, ddl.indexOf(");", t));
            assertThat(body).as(c[1] + "." + c[2]).containsPattern("\\n\\s+" + c[2] + "\\s");
            assertThat(c[0]).matches("[a-zA-Z]+");
        }
        assertThat(RunReportService.rate(0, 181)).isEqualTo("0.0");
        assertThat(RunReportService.rate(1, 0)).isEqualTo("-");
    }
}
