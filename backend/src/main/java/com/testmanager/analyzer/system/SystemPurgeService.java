package com.testmanager.analyzer.system;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Permanent delete of a wrongly registered system (the usual delete only sets USE_YN=N). Removes the system with
 * its settings (sources, modules, rules, menu source, secrets, probes, analysis sets, documents and gold lists) and,
 * when asked, its analysis RUNs with every result (TB_ANALYSIS_RUN children cascade). Refused while a RUN or an
 * analysis set is running, and while test data (process flows, scenarios, executions, defects, test environments)
 * still uses the code: those are people's work and are not deleted from here.
 */
@Service
public class SystemPurgeService {

    private static final Logger log = LoggerFactory.getLogger(SystemPurgeService.class);

    /** Test data under the code that blocks a permanent delete: table → label. */
    static final Map<String, String> BLOCKING = blocking();
    /** Settings-like rows under the code removed with the system. */
    static final List<String> CODE_TABLES = List.of("USER_FE_MAPPING", "TB_TEST_BIZ_CODE", "TB_DB_COLUMN_META", "TB_TEST_ID_SEQ");

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;
    private final org.springframework.transaction.support.TransactionTemplate tx;

    public SystemPurgeService(DataSource dataSource, AnalyzerProperties props,
                              org.springframework.transaction.PlatformTransactionManager txm) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
        this.tx = new org.springframework.transaction.support.TransactionTemplate(txm);
    }

    private static Map<String, String> blocking() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("TB_USER_FLOW", "프로세스 흐름");
        m.put("TEST_SCENARIO_MASTER", "테스트 시나리오");
        m.put("TB_TESTGEN_RUN", "테스트 생성 작업");
        m.put("TB_TEST_EXEC_RUN", "테스트 실행");
        m.put("TEST_EXEC_RESULT", "테스트 결과");
        m.put("TEST_DEFECT_MGMT", "결함");
        m.put("TB_TEST_ENV", "실행 환경");
        return m;
    }

    /** What a permanent delete would remove or what blocks it (shown before the person confirms). */
    public Map<String, Object> check(String code) {
        Map<String, Object> sys = system(code);
        MapSqlParameterSource c = new MapSqlParameterSource("c", code);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("systemName", sys.get("SYSTEM_NAME"));
        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("runs", count("SELECT COUNT(*) FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c", c));
        counts.put("sources", count("SELECT COUNT(*) FROM TB_SYS_SOURCE WHERE SYSTEM_CODE = :c", c));
        counts.put("modules", count("SELECT COUNT(*) FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c", c));
        counts.put("rules", count("SELECT COUNT(*) FROM TB_SYS_ANALYZE_RULE WHERE SYSTEM_CODE = :c", c));
        counts.put("docs", count("SELECT COUNT(*) FROM TB_SYS_DOC WHERE SYSTEM_CODE = :c", c));
        out.put("counts", counts);
        List<String> blockers = new ArrayList<>();
        long running = count("SELECT COUNT(*) FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c AND STATUS IN ('ACCEPTED', 'RUNNING')", c);
        if (running > 0) {
            blockers.add("실행 중인 분석 RUN " + running + "건");
        }
        long sets = count("SELECT COUNT(*) FROM TB_SYS_RUN_SET WHERE SYSTEM_CODE = :c AND STATUS IN ('QUEUED', 'RUNNING')", c);
        if (sets > 0) {
            blockers.add("실행 중인 분석 세트 " + sets + "건");
        }
        BLOCKING.forEach((table, label) -> {
            long n = count("SELECT COUNT(*) FROM " + table + " WHERE PROJECT_CODE = :c", c);
            if (n > 0) {
                blockers.add(label + " " + n + "건");
            }
        });
        out.put("blockers", blockers);
        out.put("deletable", blockers.isEmpty());
        return out;
    }

    /**
     * body {confirmCode, deleteRuns}: confirmCode must repeat the system code. deleteRuns=false keeps the RUNs (and
     * their results) without a system; true deletes them too.
     */
    public Map<String, Object> purge(String code, Map<String, Object> body, String user) {
        // RUN results cascade here too: one delete at a time with RunDeleteService (ORA-00060 otherwise)
        com.testmanager.analyzer.run.RunDeleteService.LOCK.lock();
        try {
            return tx.execute(st -> purgeLocked(code, body, user));
        } finally {
            com.testmanager.analyzer.run.RunDeleteService.LOCK.unlock();
        }
    }

    private Map<String, Object> purgeLocked(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> chk = check(code);
        if (!code.equals(String.valueOf(body.get("confirmCode")).strip())) {
            throw bad("확인을 위해 시스템 코드(" + code + ")를 정확히 입력하세요");
        }
        @SuppressWarnings("unchecked")
        List<String> blockers = (List<String>) chk.get("blockers");
        if (!blockers.isEmpty()) {
            throw bad("영구 삭제할 수 없습니다: " + String.join(", ", blockers) + " — 먼저 정리하거나 [사용 중지]를 쓰세요");
        }
        boolean deleteRuns = Boolean.TRUE.equals(body.get("deleteRuns")) || "Y".equals(body.get("deleteRuns"));
        MapSqlParameterSource c = new MapSqlParameterSource("c", code);
        List<Long> runIds = jdbc.queryForList("SELECT RUN_ID FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c", c, Long.class);
        jdbc.update("DELETE FROM TB_SYS_PROBE WHERE SYSTEM_CODE = :c", c);
        jdbc.update("DELETE FROM TB_SYS_RUN_SET WHERE SYSTEM_CODE = :c", c);
        jdbc.update("DELETE FROM TB_SYS_DOC WHERE SYSTEM_CODE = :c", c); // gold items cascade
        for (String t : CODE_TABLES) {
            jdbc.update("DELETE FROM " + t + " WHERE PROJECT_CODE = :c", c);
        }
        // sources, modules, rules (+ history), menu source and secrets cascade; RUN.SOURCE_ID is set to null
        jdbc.update("DELETE FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", c);
        int runs = 0;
        if (deleteRuns) {
            runs = jdbc.update("DELETE FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c", c); // results cascade
        }
        List<Path> files = new ArrayList<>();
        files.add(Path.of(props.getWorkspaceDir(), "docs", code));
        files.add(Path.of(props.getWorkspaceDir(), "menus", code + ".csv"));
        if (deleteRuns) {
            runIds.forEach(id -> files.add(Path.of(props.getWorkspaceDir(), "runs", String.valueOf(id))));
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                files.forEach(SystemPurgeService::deleteQuietly);
            }
        });
        log.info("system {} purged by {} (runs {}: {})", code, u, deleteRuns ? "deleted" : "kept", runIds);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("result", "PURGED");
        out.put("deletedRuns", runs);
        out.put("keptRuns", deleteRuns ? 0 : runIds.size());
        out.put("message", "시스템 " + code + "을(를) 영구 삭제했습니다" + (runIds.isEmpty() ? "" : deleteRuns
                ? " (분석 RUN " + runs + "건과 결과 포함)" : " (분석 RUN " + runIds.size() + "건은 시스템 없이 남겨 두었습니다)"));
        return out;
    }

    private long count(String sql, MapSqlParameterSource p) {
        Long n = jdbc.queryForObject(sql, p, Long.class);
        return n == null ? 0 : n;
    }

    private Map<String, Object> system(String code) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code));
        if (r.isEmpty()) {
            throw notFound("시스템 " + code + "을(를) 찾을 수 없습니다");
        }
        return r.get(0);
    }

    private static void deleteQuietly(Path p) {
        if (!Files.exists(p)) {
            return;
        }
        try (Stream<Path> s = Files.walk(p)) {
            s.sorted(Comparator.reverseOrder()).forEach(x -> {
                try {
                    Files.deleteIfExists(x);
                } catch (IOException e) {
                    log.warn("purge: could not delete {}: {}", x, e.toString());
                }
            });
        } catch (IOException e) {
            log.warn("purge: could not delete {}: {}", p, e.toString());
        }
    }
}
