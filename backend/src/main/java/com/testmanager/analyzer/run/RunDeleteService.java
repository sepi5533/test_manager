package com.testmanager.analyzer.run;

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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.system.SysValues;

/**
 * Deletes an analysis RUN with its results (every fact table cascades from TB_ANALYSIS_RUN; a system baseline pointing
 * at it is set to null) and its work folder. Frontend RUNs linked to a backend RUN are deleted with it only on request.
 * Confirmed flows, scenarios, TCs and execution history keep their RUN id without a foreign key and are not touched.
 */
@Service
public class RunDeleteService {

    private static final Logger log = LoggerFactory.getLogger(RunDeleteService.class);

    /**
     * One RUN delete at a time (also the system purge): a delete cascades over dozens of result tables, and two at
     * once locked them in different orders (ORA-00060). Held until the transaction has committed.
     */
    public static final java.util.concurrent.locks.ReentrantLock LOCK = new java.util.concurrent.locks.ReentrantLock(true);

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;
    private final TransactionTemplate tx;

    public RunDeleteService(DataSource dataSource, AnalyzerProperties props, PlatformTransactionManager txm) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
        this.tx = new TransactionTemplate(txm);
    }

    /** What deleting {@code runId} removes, what stays, and what blocks it. */
    public Map<String, Object> check(long runId) {
        Map<String, Object> run = run(runId);
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("projectCode", run.get("PROJECT_CODE"));
        out.put("sourceKind", run.get("SOURCE_KIND"));
        out.put("status", run.get("STATUS"));
        out.put("sourcePath", run.get("SOURCE_PATH"));
        List<Map<String, Object>> linked = jdbc.queryForList("""
                SELECT RUN_ID AS "runId", SOURCE_KIND AS "sourceKind", STATUS AS "status" FROM TB_ANALYSIS_RUN
                 WHERE LINKED_RUN_ID = :r ORDER BY RUN_ID""", p);
        out.put("linkedRuns", linked);
        Map<String, Object> removes = new LinkedHashMap<>();
        removes.put("flows", count("SELECT COUNT(*) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :r", p));
        removes.put("methods", count("SELECT COUNT(*) FROM TB_SRC_METHOD WHERE RUN_ID = :r", p));
        removes.put("screens", count("SELECT COUNT(*) FROM TB_FE_SCREEN WHERE RUN_ID = :r", p));
        out.put("removes", removes);
        Map<String, Object> keeps = new LinkedHashMap<>();
        keeps.put("confirmedFlows", count("SELECT COUNT(*) FROM TB_USER_FLOW WHERE BASE_RUN_ID = :r", p));
        keeps.put("scenarios", count("""
                SELECT COUNT(*) FROM TEST_SCENARIO_MASTER s JOIN TB_USER_FLOW u ON u.UFLOW_ID = s.FLOW_ID WHERE u.BASE_RUN_ID = :r""", p));
        keeps.put("execResults", count("SELECT COUNT(*) FROM TEST_EXEC_RESULT WHERE ANALYSIS_RUN_ID = :r", p));
        out.put("keeps", keeps);
        out.put("baselineOf", jdbc.queryForList("""
                SELECT SYSTEM_CODE FROM TB_SYS_SYSTEM WHERE BASE_BE_RUN_ID = :r OR BASE_FE_RUN_ID = :r""", p, String.class));
        List<String> blockers = new ArrayList<>();
        if (running(run.get("STATUS"))) {
            blockers.add("실행 중인 RUN입니다 (" + run.get("STATUS") + ")");
        }
        for (Map<String, Object> l : linked) {
            if (running(l.get("status"))) {
                blockers.add("연결된 화면 RUN #" + l.get("runId") + "이(가) 실행 중입니다");
            }
        }
        out.put("blockers", blockers);
        out.put("deletable", blockers.isEmpty());
        return out;
    }

    /**
     * @param withLinked also delete the frontend RUNs linked to this one; without it a RUN that has linked RUNs is
     *                   refused, so that a screen analysis is never left pointing at nothing by accident
     */
    public Map<String, Object> delete(long runId, boolean withLinked, String user) {
        String u = SysValues.requireUser(user);
        boolean locked;
        try {
            locked = LOCK.tryLock(10, java.util.concurrent.TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AnalyzerException(ErrorCode.API_001, "RUN 삭제 대기 중 중단됨");
        }
        if (!locked) {
            throw new AnalyzerException(ErrorCode.API_001, "다른 RUN 삭제가 오래 걸리고 있습니다 — 잠시 후 다시 시도하세요");
        }
        try {
            return tx.execute(st -> deleteLocked(runId, withLinked, u));
        } finally {
            LOCK.unlock();
        }
    }

    private Map<String, Object> deleteLocked(long runId, boolean withLinked, String u) {
        Map<String, Object> chk = check(runId);
        @SuppressWarnings("unchecked")
        List<String> blockers = (List<String>) chk.get("blockers");
        if (!blockers.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "삭제할 수 없습니다: " + String.join(", ", blockers));
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> linked = (List<Map<String, Object>>) chk.get("linkedRuns");
        if (!linked.isEmpty() && !withLinked) {
            throw new AnalyzerException(ErrorCode.API_001, "연결된 화면 RUN " + linked.stream().map(l -> "#" + l.get("runId")).toList()
                    + "이(가) 있습니다 — 함께 삭제를 선택하세요");
        }
        List<Long> ids = new ArrayList<>();
        linked.forEach(l -> ids.add(((Number) l.get("runId")).longValue()));
        ids.add(runId);
        for (Long id : ids) {
            jdbc.update("DELETE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", new MapSqlParameterSource("r", id)); // results cascade
        }
        List<Path> dirs = ids.stream().map(id -> Path.of(props.getWorkspaceDir(), "runs", String.valueOf(id))).toList();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dirs.forEach(RunDeleteService::deleteQuietly);
                }
            });
        }
        log.info("runs {} deleted by {}", ids, u);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("deletedRuns", ids);
        out.put("message", "RUN " + ids.stream().map(id -> "#" + id).toList() + "과(와) 분석 결과를 삭제했습니다");
        return out;
    }

    private static boolean running(Object status) {
        return "ACCEPTED".equals(status) || "RUNNING".equals(status);
    }

    private Map<String, Object> run(long runId) {
        List<Map<String, Object>> r = jdbc.queryForList(
                "SELECT RUN_ID, PROJECT_CODE, SOURCE_KIND, STATUS, SOURCE_PATH FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r",
                new MapSqlParameterSource("r", runId));
        if (r.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "RUN " + runId + " 없음");
        }
        return r.get(0);
    }

    private long count(String sql, MapSqlParameterSource p) {
        Long n = jdbc.queryForObject(sql, p, Long.class);
        return n == null ? 0 : n;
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
                    log.warn("run delete: could not delete {}: {}", x, e.toString());
                }
            });
        } catch (IOException e) {
            log.warn("run delete: could not delete {}: {}", p, e.toString());
        }
    }
}
