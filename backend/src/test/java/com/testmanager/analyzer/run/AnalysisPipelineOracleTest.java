package com.testmanager.analyzer.run;

import static org.assertj.core.api.Assertions.assertThat;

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
import com.testmanager.analyzer.persist.RunRecord;

/**
 * Full pipeline against the real Oracle (Flyway, JSON columns, BATCH inserts).
 * Opt-in: ./mvnw test -Dit.oracle=true  (uses the DB configured in ../.env)
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "it.oracle", matches = "true")
class AnalysisPipelineOracleTest {

    @Autowired
    AnalysisRunService service;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void analyzesFixtureIntoOracle() throws Exception {
        String fixture = Path.of(getClass().getResource("/fixtures/vacct").toURI()).toString();
        OracleIt.register(jdbc, "IT-VACCT");
        RunRecord run = service.create(new RunCreateRequest("IT-VACCT", "LOCAL", null, fixture, null, null, null, "API"), "it");
        RunRecord done = run;
        for (int i = 0; i < 120 && !done.getStatus().matches("COMPLETED|FAILED"); i++) {
            Thread.sleep(500);
            done = service.get(run.getRunId());
        }
        assertThat(done.getStatus()).as(done.getErrorMessage()).isEqualTo("COMPLETED");
        Map<String, Object> stats = JsonUtil.toMap(done.getStatsJson());
        assertThat(stats).containsEntry("flows", 6).containsEntry("sqlStatements", 5);

        long id = run.getRunId();
        assertThat(count("TB_SRC_METHOD", id)).isEqualTo(((Number) stats.get("methods")).longValue());
        assertThat(count("TB_METHOD_CALL", id)).isEqualTo(((Number) stats.get("calls")).longValue());
        assertThat(count("TB_ANALYSIS_FLOW", id)).isEqualTo(6); // CUSTOM entry needs analyzer.entry.custom-annotations
        assertThat(count("RAW_METHOD_MATRIX", id)).isEqualTo(((Number) stats.get("flowSteps")).longValue());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM RAW_METHOD_MATRIX WHERE RUN_ID = ? AND IS_VERIFY_POINT = 'Y'",
                Long.class, id)).isEqualTo(((Number) stats.get("flowVerifyPoints")).longValue());
        // JSON column round trip with Korean text
        assertThat(jdbc.queryForObject("SELECT JSON_VALUE(DYNAMIC_TAGS_JSON, '$[0].tag') FROM TB_SQL_STMT "
                + "WHERE RUN_ID = ? AND STMT_ID = 'selectByCourt'", String.class, id)).isEqualTo("where");
        assertThat(jdbc.queryForObject("SELECT JAVADOC FROM TB_SRC_METHOD WHERE RUN_ID = ? AND METHOD_NAME = 'issue' "
                + "AND CLASS_FQN LIKE '%Controller'", String.class, id)).isEqualTo("가상계좌 발급");
    }

    private long count(String table, long runId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE RUN_ID = ?", Long.class, runId);
    }
}
