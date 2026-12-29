package com.testmanager.analyzer.run;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.testmanager.analyzer.OracleIt;
import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.frontend.model.CaptureFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.frontend.service.FrontendService;
import com.testmanager.analyzer.persist.RunRecord;

/**
 * FULL RUN of the JSP fixture against the real Oracle: V4 tables, FE stages of the pipeline, the API
 * service (표1·표2, decisions, capture). Opt-in: ./mvnw test -Dit.oracle=true
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "it.oracle", matches = "true")
class FrontendPipelineOracleTest {

    @Autowired
    AnalysisRunService service;
    @Autowired
    FrontendService fe;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void fullRunWritesFrontendFacts() throws Exception {
        String fixture = Path.of(getClass().getResource("/fixtures/cosy").toURI()).toString();
        RunRecord done = run(fixture);
        long id = done.getRunId();
        Map<String, Object> stats = JsonUtil.toMap(done.getStatsJson());
        assertThat(done.getSourceKind()).isEqualTo("FULL");
        assertThat(stats).containsKey("feScreens");
        assertThat(count("TB_FE_MENU", id)).isEqualTo(7);
        assertThat(count("TB_FE_SCREEN", id)).isEqualTo(12);
        assertThat(count("TB_FE_VIEW_RESOLVE", id)).isPositive();
        assertThat(count("TB_FE_ELEMENT", id)).isPositive();
        assertThat(count("TB_FE_API_CALL", id)).isPositive();
        assertThat(count("TB_FE_PARAM_BINDING", id)).isPositive();
        assertThat(count("TB_FE_MENU_SCREEN", id)).isEqualTo(11);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TB_FE_MENU_PROGRAM WHERE RUN_ID = ? AND ROLE_TYPE = 'CALL' "
                + "AND CONTROLLER_NAME = 'AuthMenuRscController'", Long.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT JSON_VALUE(MAPPER_LIST_JSON, '$[0]') FROM TB_FE_MENU_PROGRAM WHERE RUN_ID = ? "
                + "AND MENU_ID = 'COM_010301' AND ROW_SEQ = 1", String.class, id)).isEqualTo("RestdeMapper");

        String table1 = fe.menuScreenReport(id, "md");
        assertThat(table1).contains("cosy/restde/ RestdeList[L], RestdeRegist[R], RestdeView[V]").contains("(  /  )");
        String table2 = fe.menuProgramReport(id, "csv");
        assertThat(table2).contains("AuthMenuRscController").contains("해당 URL 처리 Controller 없음 (미구현)");
        assertThat(fe.calls(id, null)).allMatch(c -> !"MATCHED".equals(c.getMatchStatus()));

        // decision: exclude the popup screen from COM_020201 on the next RUN
        UserDecision d = new UserDecision();
        d.setTargetKind("MENU_SCREEN");
        d.setTargetKey("COM_020201|JSP:cocm/find/FindUserPopup");
        d.setAction("EXCLUDE");
        d.setMemo("IT");
        UserDecision saved = fe.addDecision("IT-COSY", d, "it");
        assertThat(saved.getDecisionId()).isNotNull();
        RunRecord second = run(fixture);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TB_FE_MENU_SCREEN ms JOIN TB_FE_SCREEN s ON s.SCREEN_ID = ms.SCREEN_ID "
                + "WHERE ms.RUN_ID = ? AND ms.MENU_ID = 'COM_020201' AND s.FILE_NAME = 'FindUserPopup'", Long.class, second.getRunId())).isZero();
        fe.deactivateDecision("IT-COSY", saved.getDecisionId(), "it");

        // runtime capture
        String jsonl = "{\"kind\":\"NAVIGATE\",\"ts\":1767225600000,\"pageUrl\":\"http://t/cosy-app/cosy/restde/regist.do\"}\n"
                + "{\"kind\":\"REQUEST\",\"ts\":1767225600500,\"pageUrl\":\"http://t/cosy-app/cosy/restde/regist.do\",\"method\":\"POST\","
                + "\"url\":\"http://t/cosy-app/cosy/restde/extra.do?k=v\",\"status\":404,\"resourceType\":\"xhr\"}\n";
        CaptureFact cap = fe.ingestCapture(id, jsonl.getBytes(StandardCharsets.UTF_8), "http://t/cosy-app/", null, "PW_RECORDER", "it");
        assertThat(cap.getStatus()).isEqualTo("INGESTED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TB_FE_CAPTURE_EVENT WHERE CAPTURE_ID = ?", Long.class, cap.getCaptureId())).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TB_FE_API_CALL WHERE RUN_ID = ? AND CALL_SOURCE = 'RUNTIME'", Long.class, id)).isEqualTo(1);
    }

    private RunRecord run(String fixture) throws InterruptedException {
        OracleIt.register(jdbc, "IT-COSY");
        RunRecord run = service.create(new RunCreateRequest("IT-COSY", "LOCAL", null, fixture, null, null, null, "API", "FULL", null), "it");
        RunRecord done = run;
        for (int i = 0; i < 240 && !done.getStatus().matches("COMPLETED|FAILED"); i++) {
            Thread.sleep(500);
            done = service.get(run.getRunId());
        }
        assertThat(done.getStatus()).as(done.getFailedStage() + " " + done.getErrorMessage()).isEqualTo("COMPLETED");
        return done;
    }

    private long count(String table, long runId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE RUN_ID = ?", Long.class, runId);
    }
}
