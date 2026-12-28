package com.testmanager.analyzer.ontology;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * Scenarios written for an earlier version of their flow (docs/ontology 01 ACT-02). They are marked when the flow is confirmed; one the marking
 * did not reach is found by its version, so the list to try again needs no record of its own.
 */
@Service
public class ScenarioReviewService {

    private static final String NEWER = " JOIN TB_USER_FLOW u ON u.PROJECT_CODE = s.PROJECT_CODE AND u.FLOW_KEY_HASH = s.FLOW_KEY_HASH AND u.STATUS = 'CONFIRMED' AND u.UFLOW_ID <> s.FLOW_ID";

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyActions actions;

    public ScenarioReviewService(DataSource dataSource, OntologyActions actions) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
    }

    /** Scenarios to review again; missed: not marked although a newer version of the flow is confirmed. */
    public List<Map<String, Object>> scenarios(String system) {
        return jdbc.query("SELECT s.SCENARIO_ID, s.SCENARIO_NAME, s.STATUS, s.STALE_YN, s.FLOW_VERSION_NO, u.VERSION_NO, u.CONFIRMED_BY, TO_CHAR(u.CONFIRMED_AT, 'YYYY-MM-DD HH24:MI:SS'),"
                + " (SELECT COUNT(*) FROM TEST_CASE_SPEC c WHERE c.SCENARIO_ID = s.SCENARIO_ID AND c.STATUS <> 'RETIRED') FROM TEST_SCENARIO_MASTER s LEFT" + NEWER
                + " WHERE s.PROJECT_CODE = :s AND s.STATUS <> 'RETIRED' AND (s.STALE_YN = 'Y' OR u.UFLOW_ID IS NOT NULL) ORDER BY s.STALE_YN, s.SCENARIO_ID", Map.of("s", system),
                (rs, i) -> row("scenarioId", rs.getString(1), "name", rs.getString(2), "status", rs.getString(3), "missed", !"Y".equals(rs.getString(4)), "flowVersion", rs.getObject(5),
                        "confirmedVersion", rs.getObject(6), "confirmedBy", rs.getString(7), "confirmedAt", rs.getString(8), "testCases", rs.getInt(9)));
    }

    /** Marks the scenarios an earlier marking did not reach. */
    public Map<String, Object> retry(String system, String reason, String requestId, String user) {
        return actions.run(new OntologyActions.Request("ACT-02", "RETRY_STALE", system, user, requestId, List.of("system:" + system), Map.of(), reason), () -> {
            List<String> missed = scenarios(system).stream().filter(x -> Boolean.TRUE.equals(x.get("missed"))).map(x -> (String) x.get("scenarioId")).toList();
            if (missed.isEmpty()) {
                throw new AnalyzerException(ErrorCode.ONT_002, "표시가 빠진 시나리오가 없습니다");
            }
            jdbc.update("UPDATE TEST_SCENARIO_MASTER s SET s.STALE_YN = 'Y' WHERE s.PROJECT_CODE = :s AND s.STATUS <> 'RETIRED' AND s.STALE_YN <> 'Y' AND EXISTS (SELECT 1 FROM TB_USER_FLOW u"
                    + " WHERE u.PROJECT_CODE = s.PROJECT_CODE AND u.FLOW_KEY_HASH = s.FLOW_KEY_HASH AND u.STATUS = 'CONFIRMED' AND u.UFLOW_ID <> s.FLOW_ID)", Map.of("s", system));
            return row("scenarios", missed, "message", missed.size() + "건을 재검토 대상으로 표시했습니다");
        });
    }

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
