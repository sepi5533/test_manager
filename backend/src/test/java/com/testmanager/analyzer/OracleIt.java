package com.testmanager.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.AnalysisRunService;

/** What the opt-in tests against Oracle (-Dit.oracle=true) share. They are meant for the throwaway DB of scripts/check.sh. */
public final class OracleIt {

    private OracleIt() {
    }

    /** Registers a system of the tests, whose code starts with IT-. Stops in a DB that holds real systems. */
    public static void register(JdbcTemplate jdbc, String system) {
        List<String> real = jdbc.queryForList("SELECT SYSTEM_CODE FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE NOT LIKE 'IT-%'", String.class);
        assertThat(real).as("시험용 DB가 아닙니다. 등록된 시스템").isEmpty();
        assertThat(system).startsWith("IT-");
        jdbc.update("INSERT INTO TB_SYS_SYSTEM (SYSTEM_CODE, SYSTEM_NAME, REG_ID) SELECT ?, ?, 'it' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = ?)",
                system, system, system);
    }

    /** Runs an analysis and waits for its end. */
    public static RunRecord analyze(AnalysisRunService service, RunCreateRequest request) throws InterruptedException {
        RunRecord run = service.create(request, "it");
        for (int i = 0; i < 480 && !run.getStatus().matches("COMPLETED|FAILED"); i++) {
            Thread.sleep(250);
            run = service.get(run.getRunId());
        }
        assertThat(run.getStatus()).as(run.getFailedStage() + " " + run.getErrorMessage()).isEqualTo("COMPLETED");
        return run;
    }
}
