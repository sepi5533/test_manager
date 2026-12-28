package com.testmanager.analyzer.ontology;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Runs an action on the ontology (docs/ontology 01, 5.1): one at a time and not while a snapshot is loaded, once per request number, all or
 * nothing, and every attempt recorded in ONT_ACTION_LOG whether it succeeded, failed or was refused.
 */
@Component
public class OntologyActions {

    /** What an action is about. system null: a rule of all systems. */
    record Request(String actionId, String operation, String system, String user, String requestId, List<String> targets, Map<String, Object> input, String reason) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final TransactionTemplate own;
    private final AnalyzerProperties props;

    public OntologyActions(DataSource dataSource, PlatformTransactionManager tm, AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(tm);
        this.own = new TransactionTemplate(tm);
        this.own.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.props = props;
    }

    /**
     * Confirming and approving stay closed until they are switched on: without a login nobody can tell who really asks (docs/ontology 09, 8.1).
     */
    boolean decisionsEnabled() {
        return props.getOntology().isDecisionsEnabled();
    }

    void requireDecisions() {
        if (!decisionsEnabled()) {
            throw new AnalyzerException(ErrorCode.ONT_001, "확정·승인 기능이 꺼져 있습니다. 로그인 기능이 없어 X-User 값을 확인할 수 없으므로, 허용된 환경에서만 "
                    + "ONTOLOGY_DECISIONS_ENABLED=true로 켜세요");
        }
    }

    /** Whether two names are one person: X-User is typed by hand. */
    static boolean same(String a, String b) {
        return a != null && b != null && a.strip().equalsIgnoreCase(b.strip());
    }

    Map<String, Object> run(Request q, Supplier<Map<String, Object>> body) {
        return run(q, true, body);
    }

    /** For an action whose effect other threads must see at once and that cannot be undone, such as starting a test run. */
    Map<String, Object> runOutside(Request q, Supplier<Map<String, Object>> body) {
        return run(q, false, body);
    }

    /** Records something the system did by itself, in a transaction of its own. */
    public void record(String actionId, String operation, String system, String user, List<String> targets, Map<String, Object> input, String reason, String status, Map<String, Object> result) {
        Request q = new Request(actionId, operation, system, Texts.cut(user == null || user.isBlank() ? "system" : user, 50), null, targets, input, reason);
        own.executeWithoutResult(t -> log(q, LocalDateTime.now(), status, result));
    }

    private Map<String, Object> run(Request q, boolean atomic, Supplier<Map<String, Object>> body) {
        if (q.user() == null || q.user().isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요");
        }
        if (q.user().length() > 50 || q.requestId() != null && q.requestId().length() > 100) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User는 50자, requestId는 100자까지입니다");
        }
        if (q.reason() == null || q.reason().isBlank() || q.reason().length() > 1000) {
            throw new AnalyzerException(ErrorCode.API_001, "사유는 필수이고 1,000자까지입니다");
        }
        LocalDateTime at = LocalDateTime.now();
        boolean locked = false;
        try {
            locked = OntologyLoadService.LOCK.tryLock(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!locked) {
            throw new AnalyzerException(ErrorCode.API_002, "온톨로지를 적재하거나 다른 결정을 처리하는 중입니다. 잠시 뒤 다시 실행하세요");
        }
        try {
            Map<String, Object> done = repeated(q);
            if (done != null) {
                return done;
            }
            Supplier<Map<String, Object>> all = () -> {
                Map<String, Object> r = body.get();
                log(q, at, "SUCCESS", r);
                return r;
            };
            return atomic ? tx.execute(t -> all.get()) : all.get();
        } catch (AnalyzerException e) {
            log(q, at, "DENIED", Map.of("code", e.getErrorCode().code(), "message", String.valueOf(e.getMessage())));
            throw e;
        } catch (RuntimeException e) {
            log(q, at, "FAILED", Map.of("message", Texts.cut(String.valueOf(e.getMessage()), 500)));
            throw e;
        } finally {
            OntologyLoadService.LOCK.unlock();
        }
    }

    /** The result of the same request when it was done before. */
    private Map<String, Object> repeated(Request q) {
        if (q.requestId() == null) {
            return null;
        }
        List<Map<String, Object>> found = new ArrayList<>();
        jdbc.query("SELECT ACTION_ID, OPERATION, REQUESTED_BY, JSON_SERIALIZE(INPUT_JSON RETURNING CLOB), JSON_SERIALIZE(RESULT_JSON RETURNING CLOB) FROM ONT_ACTION_LOG WHERE STATUS = 'SUCCESS' AND REQUEST_ID = :r",
                Map.of("r", q.requestId()), rs -> {
            boolean same = q.actionId().equals(rs.getString(1)) && q.operation().equals(rs.getString(2)) && q.user().equals(rs.getString(3))
                    && JsonUtil.parse(rs.getString(4)).equals(JsonUtil.parse(JsonUtil.toJson(q.input())));
            if (!same) {
                throw new AnalyzerException(ErrorCode.API_001, "requestId " + q.requestId() + "은(는) 다른 요청에 이미 쓰였습니다");
            }
            Map<String, Object> m = JsonUtil.toMap(rs.getString(5));
            m.put("repeated", true);
            found.add(m);
        });
        return found.isEmpty() ? null : found.get(0);
    }

    private void log(Request q, LocalDateTime at, String status, Map<String, Object> result) {
        jdbc.update("INSERT INTO ONT_ACTION_LOG (ACTION_LOG_ID, ACTION_ID, OPERATION, SYSTEM_CODE, TARGET_KEYS_JSON, SNAPSHOT_ID, INPUT_JSON, STATUS, REQUEST_ID, REQUESTED_BY, APPROVED_BY, REASON,"
                + " RESULT_JSON, REQUESTED_AT) VALUES (SEQ_ONT_ACTION_LOG.NEXTVAL, :a, :o, :s, :t, :snap, :i, :st, :r, :u, :ap, :why, :res, :at)",
                new MapSqlParameterSource("a", q.actionId()).addValue("o", q.operation()).addValue("s", q.system()).addValue("t", JsonUtil.toJson(q.targets()), Types.CLOB)
                        .addValue("snap", result.get("snapshotId"), Types.NUMERIC).addValue("i", JsonUtil.toJson(q.input()), Types.CLOB).addValue("st", status)
                        .addValue("r", q.requestId(), Types.VARCHAR).addValue("u", q.user()).addValue("ap", result.get("approvedBy"), Types.VARCHAR).addValue("why", q.reason())
                        .addValue("res", JsonUtil.toJson(result), Types.CLOB).addValue("at", Timestamp.valueOf(at)));
    }

    /** The latest actions first; those on the rules belong to every system. */
    List<Map<String, Object>> history(String system, int limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        jdbc.query("SELECT ACTION_LOG_ID, ACTION_ID, OPERATION, SYSTEM_CODE, STATUS, REQUESTED_BY, APPROVED_BY, REASON, TO_CHAR(REQUESTED_AT, 'YYYY-MM-DD HH24:MI:SS'),"
                + " JSON_SERIALIZE(TARGET_KEYS_JSON RETURNING CLOB), JSON_SERIALIZE(INPUT_JSON RETURNING CLOB), JSON_SERIALIZE(RESULT_JSON RETURNING CLOB) FROM ONT_ACTION_LOG"
                + " WHERE SYSTEM_CODE = :s OR :s IS NULL AND SYSTEM_CODE IS NULL ORDER BY ACTION_LOG_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource().addValue("s", system, Types.VARCHAR).addValue("n", Math.max(1, Math.min(500, limit))), rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("actionLogId", rs.getLong(1));
            m.put("actionId", rs.getString(2));
            m.put("operation", rs.getString(3));
            m.put("systemCode", rs.getString(4));
            m.put("status", rs.getString(5));
            m.put("requestedBy", rs.getString(6));
            m.put("approvedBy", rs.getString(7));
            m.put("reason", rs.getString(8));
            m.put("requestedAt", rs.getString(9));
            m.put("targets", JsonUtil.parse(rs.getString(10)));
            m.put("input", JsonUtil.parse(rs.getString(11)));
            m.put("result", JsonUtil.parse(rs.getString(12)));
            out.add(m);
        });
        return out;
    }
}
