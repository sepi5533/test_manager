package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Loads a pair of analysis RUNs into the ontology store as one snapshot (docs/ontology 08, 6장): stage, check, merge, in one transaction.
 * What the pair no longer has is closed, never deleted. The decisions of people are applied again after every load.
 */
@Service
public class OntologyLoadService {

    private static final Logger log = LoggerFactory.getLogger(OntologyLoadService.class);
    private static final String EVENT_CLASSES = quoted(OntologySchema.EVENT_CLASSES);
    private static final String EVENT_RELATIONS = quoted(OntologySchema.EVENT_RELATIONS);
    /** The target of these relations belongs to exactly one source (IC-13). */
    static final List<String> ONE_SOURCE = List.of("hasModule", "hasSubMenu", "hasElement", "hasColumn", "hasTestCase", "containsChange");

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    /** Loading and deciding take turns. */
    static final ReentrantLock LOCK = new ReentrantLock();

    public OntologyLoadService(DataSource dataSource, PlatformTransactionManager tm) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(tm);
    }

    private static final class CheckFailed extends RuntimeException {
        CheckFailed(String message) {
            super(message);
        }
    }

    /** A check of docs/ontology 08, 5장. */
    record Check(String id, String name, long count, boolean warning, String detail) {
        boolean failed() {
            return count > 0 && !warning;
        }
    }

    public List<Map<String, Object>> snapshots(String system) {
        List<Map<String, Object>> out = new ArrayList<>();
        jdbc.query("""
                SELECT SNAPSHOT_ID, BE_RUN_ID, FE_RUN_ID, SCHEMA_VERSION, STATUS, LOADED_BY, TO_CHAR(LOADED_AT, 'YYYY-MM-DD HH24:MI:SS'),
                       JSON_SERIALIZE(RESULT_JSON RETURNING CLOB)
                  FROM ONT_SNAPSHOT WHERE SYSTEM_CODE = :s ORDER BY SNAPSHOT_ID""", Map.of("s", system), rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("snapshotId", rs.getLong(1));
            m.put("beRunId", rs.getLong(2));
            long fe = rs.getLong(3);
            m.put("feRunId", rs.wasNull() ? null : fe);
            m.put("schemaVersion", rs.getString(4));
            m.put("status", rs.getString(5));
            m.put("loadedBy", rs.getString(6));
            m.put("loadedAt", rs.getString(7));
            java.sql.Clob c = rs.getClob(8);
            m.put("result", c == null ? null : JsonUtil.toMap(c.getSubString(1, (int) c.length())));
            out.add(m);
        });
        return out;
    }

    public Map<String, Object> load(String system, long beRunId, Long feRunId, String user) {
        if (!LOCK.tryLock()) {
            throw new AnalyzerException(ErrorCode.API_002, "온톨로지를 적재하는 중입니다. 끝난 뒤 다시 실행하세요");
        }
        try {
            return doLoad(system, beRunId, feRunId, user);
        } finally {
            LOCK.unlock();
        }
    }

    private Map<String, Object> doLoad(String system, long be, Long fe, String user) {
        checkRuns(system, be, fe);
        String db = dbCode(system);
        long snapshot = snapshot(system, be, fe, user);
        Map<String, Object> result = new LinkedHashMap<>();
        long began = System.nanoTime();
        List<Check> checks = new ArrayList<>();
        String failure = null;
        try {
            tx.executeWithoutResult(t -> {
                loadIn(system, db, snapshot, be, fe, result, checks);
                jdbc.update("UPDATE ONT_SNAPSHOT SET STATUS = 'LOADED', SCHEMA_VERSION = :v, BE_TOOL_VERSION = (SELECT TOOL_VERSION FROM TB_ANALYSIS_RUN WHERE RUN_ID = BE_RUN_ID),"
                                + " FE_TOOL_VERSION = (SELECT TOOL_VERSION FROM TB_ANALYSIS_RUN WHERE RUN_ID = FE_RUN_ID), LOADED_BY = :u, LOADED_AT = SYSTIMESTAMP WHERE SNAPSHOT_ID = :s",
                        new MapSqlParameterSource("s", snapshot).addValue("u", user).addValue("v", OntologySchema.VERSION));
            });
        } catch (CheckFailed e) {
            failure = e.getMessage();
        }
        if (failure == null) {
            long t = System.nanoTime();
            for (String table : List.of("ONT_ENTITY", "ONT_RELATION", "ONT_EVIDENCE")) {
                jdbc.getJdbcOperations().execute("BEGIN DBMS_STATS.GATHER_TABLE_STATS(USER, '" + table + "', cascade => TRUE); END;");
            }
            result.put("statsMs", ms(t));
        }
        result.put("elapsedMs", ms(began));
        result.put("failure", failure);
        result.put("checks", checks.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.id());
            m.put("name", c.name());
            m.put("count", c.count());
            m.put("result", c.count() == 0 ? "통과" : c.warning() ? "경고" : "실패");
            m.put("detail", c.detail());
            return m;
        }).toList());
        jdbc.update("UPDATE ONT_SNAPSHOT SET RESULT_JSON = :j WHERE SNAPSHOT_ID = :s", new MapSqlParameterSource().addValue("j", JsonUtil.toJson(result), java.sql.Types.CLOB).addValue("s", snapshot));
        log.info("ontology snapshot {} ({} RUN {}/{}): {} in {} ms", snapshot, system, be, fe, failure == null ? "loaded" : "failed: " + failure,
                result.get("elapsedMs"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("snapshotId", snapshot);
        out.put("systemCode", system);
        out.put("beRunId", be);
        out.put("feRunId", fe);
        out.put("status", failure == null ? "LOADED" : "FAILED");
        out.putAll(result);
        return out;
    }

    /** Both RUNs are complete, of one system, and the screen RUN was matched against this backend RUN. */
    private void checkRuns(String system, long be, Long fe) {
        Map<String, Object> b = run(be);
        if (!system.equals(b.get("PROJECT_CODE"))) {
            throw new AnalyzerException(ErrorCode.API_001, "RUN " + be + "은(는) 시스템 " + system + "의 분석이 아닙니다");
        }
        if (!"BACKEND".equals(b.get("SOURCE_KIND")) || !"COMPLETED".equals(b.get("STATUS"))) {
            throw new AnalyzerException(ErrorCode.API_001, "완료된 백엔드 RUN이 아닙니다: " + be);
        }
        if (fe != null) {
            Map<String, Object> f = run(fe);
            if (!"FRONTEND".equals(f.get("SOURCE_KIND")) || !"COMPLETED".equals(f.get("STATUS"))) {
                throw new AnalyzerException(ErrorCode.API_001, "완료된 화면 RUN이 아닙니다: " + fe);
            }
            if (!(f.get("LINKED_RUN_ID") instanceof Number n) || n.longValue() != be || !b.get("PROJECT_CODE").equals(f.get("PROJECT_CODE"))) {
                throw new AnalyzerException(ErrorCode.API_001, "화면 RUN " + fe + "은(는) 백엔드 RUN " + be + "에 연결해 분석한 것이 아닙니다");
            }
        }
    }

    /**
     * The scope of table and column keys (docs/ontology 03, D3-2). Tables are kept per system in the store: a second system of the same DB would
     * take them over, and another code would leave every table there twice.
     */
    private String dbCode(String system) {
        List<String> l = jdbc.queryForList("SELECT NVL(DB_CODE, SYSTEM_CODE) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :s", Map.of("s", system), String.class);
        String db = l.isEmpty() ? system : l.get(0);
        MapSqlParameterSource p = new MapSqlParameterSource("s", system).addValue("k", "table:" + db + ":");
        List<String> other = jdbc.queryForList("SELECT DISTINCT SYSTEM_CODE FROM ONT_ENTITY WHERE CLASS_NAME = 'DbTable' AND SYSTEM_CODE <> :s AND SUBSTR(ENTITY_KEY, 1, LENGTH(:k)) = :k", p, String.class);
        if (!other.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "DB " + db + "의 테이블은 시스템 " + other.get(0) + "(으)로 이미 적재되어 있습니다. 같은 DB를 쓰는 두 시스템의 적재는 지원하지 않습니다");
        }
        List<String> before = jdbc.queryForList("SELECT ENTITY_KEY FROM ONT_ENTITY WHERE CLASS_NAME = 'DbTable' AND SYSTEM_CODE = :s AND SUBSTR(ENTITY_KEY, 1, LENGTH(:k)) <> :k FETCH FIRST 1 ROW ONLY", p, String.class);
        if (!before.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "시스템 " + system + "의 DB 구분값이 적재한 뒤에 " + db + "(으)로 바뀌었습니다 (적재된 키 " + before.get(0) + "). 구분값은 바꾸지 않습니다");
        }
        return db;
    }

    private Map<String, Object> run(long id) {
        List<Map<String, Object>> l = jdbc.queryForList("SELECT PROJECT_CODE, SOURCE_KIND, STATUS, LINKED_RUN_ID FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", Map.of("r", id));
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "RUN 없음: " + id);
        }
        return l.get(0);
    }

    /** Snapshots are loaded in the order of time: only a newer pair, or the latest one again. */
    private long snapshot(String system, long be, Long fe, String user) {
        MapSqlParameterSource p = new MapSqlParameterSource("s", system).addValue("b", be).addValue("f", fe, java.sql.Types.NUMERIC).addValue("u", user)
                .addValue("v", OntologySchema.VERSION);
        List<Long> same = jdbc.queryForList("SELECT SNAPSHOT_ID FROM ONT_SNAPSHOT WHERE SYSTEM_CODE = :s AND BE_RUN_ID = :b AND NVL(FE_RUN_ID, -1) = NVL(:f, -1)", p, Long.class);
        Long last = jdbc.queryForObject("SELECT MAX(SNAPSHOT_ID) FROM ONT_SNAPSHOT WHERE SYSTEM_CODE = :s AND STATUS = 'LOADED'", p, Long.class);
        if (last != null && !same.contains(last)) {
            Map<String, Object> l = jdbc.queryForMap("SELECT BE_RUN_ID, NVL(FE_RUN_ID, -1) AS FE FROM ONT_SNAPSHOT WHERE SNAPSHOT_ID = :l", Map.of("l", last));
            long lastBe = ((Number) l.get("BE_RUN_ID")).longValue();
            if (!same.isEmpty() && same.get(0) < last || be < lastBe || be == lastBe && (fe == null ? -1 : fe) < ((Number) l.get("FE")).longValue()) {
                throw new AnalyzerException(ErrorCode.API_001, "더 최근 분석(RUN " + lastBe + ")이 이미 적재되어 있어 RUN " + be + "은(는) 적재할 수 없습니다. 오래된 것부터 적재하세요");
            }
        }
        if (!same.isEmpty()) {
            return same.get(0);
        }
        long id = jdbc.queryForObject("SELECT SEQ_ONT_SNAPSHOT.NEXTVAL FROM DUAL", Map.of(), Long.class);
        jdbc.update("INSERT INTO ONT_SNAPSHOT (SNAPSHOT_ID, SYSTEM_CODE, BE_RUN_ID, FE_RUN_ID, SCHEMA_VERSION, STATUS, LOADED_BY) VALUES (:id, :s, :b, :f, :v, 'FAILED', :u)",
                p.addValue("id", id));
        return id;
    }

    private void loadIn(String system, String db, long snapshot, long be, Long fe, Map<String, Object> result, List<Check> checks) {
        MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("db", db).addValue("be", be).addValue("fe", fe, java.sql.Types.NUMERIC).addValue("snap", snapshot)
                .addValue("owner", jdbc.queryForObject("SELECT NVL(MAX(OWNER_NAME) KEEP (DENSE_RANK LAST ORDER BY N, OWNER_NAME), '?') FROM (SELECT OWNER_NAME, "
                        + "COUNT(DISTINCT TABLE_NAME) AS N FROM TB_DB_COLUMN_META WHERE PROJECT_CODE = :s GROUP BY OWNER_NAME)", Map.of("s", system), String.class));
        sourceChecks(p, checks);
        stop(checks);

        long r = System.nanoTime();
        result.put("businessRules", BusinessRules.store(jdbc, system, be, fe));
        result.put("businessRuleMs", ms(r));
        r = System.nanoTime();
        result.putAll(FlowRisk.analyze(jdbc, system, be, fe));
        result.put("riskMs", ms(r));

        // stage
        jdbc.update("DELETE FROM ONT_STG_ENTITY", Map.of());
        jdbc.update("DELETE FROM ONT_STG_RELATION", Map.of());
        jdbc.update("DELETE FROM ONT_STG_LINK", Map.of());
        long t = System.nanoTime();
        Map<String, Object> entities = new LinkedHashMap<>();
        List<String> lost = new ArrayList<>();
        for (OntologyMapping.EntityMap m : OntologyMapping.entities()) {
            int n = jdbc.update("INSERT INTO ONT_STG_ENTITY (CLASS_NAME, ENTITY_KEY, KEY_HASH, NAME, PROPS_JSON) SELECT '" + m.cls()
                    + "', K, STANDARD_HASH(K, 'SHA256'), N, P FROM (SELECT K, SUBSTR(MIN(N), 1, 500) AS N, MIN(P) AS P FROM (" + m.sql() + ") GROUP BY K)", p);
            entities.put(m.cls(), n);
            if (m.count() != null) {
                long rows = jdbc.queryForObject(m.count(), p, Long.class);
                if (rows != n) {
                    lost.add(m.cls() + " " + rows + "→" + n);
                }
            }
        }
        result.put("entities", entities);
        result.put("stageEntityMs", ms(t));
        result.put("renamed", OntologyAliases.follow(jdbc, p));
        t = System.nanoTime();
        for (OntologyMapping.RelationMap m : OntologyMapping.relations()) {
            jdbc.update("INSERT INTO ONT_STG_RELATION (REL_NAME, SOURCE_HASH, TARGET_HASH, QUALIFIER, CONFIDENCE, ASSERTION_STATUS, SOURCE_TYPE, EVIDENCE, PROPS_JSON) SELECT '"
                    + m.name() + "', STANDARD_HASH(SK, 'SHA256'), STANDARD_HASH(TK, 'SHA256'), Q, DECODE(MIN(DECODE(C, 'HIGH', 1, 'MEDIUM', 2, 3)), 1, 'HIGH', 2, 'MEDIUM', 'LOW'), MIN(ST), '"
                    + m.sourceType() + "', '" + m.evidence() + "', MIN(P) FROM (" + m.sql() + ") WHERE SK IS NOT NULL AND TK IS NOT NULL GROUP BY SK, TK, Q", p);
        }
        result.put("stageRelationMs", ms(t));

        // entities
        t = System.nanoTime();
        jdbc.update("INSERT INTO ONT_VALIDITY (OWNER_KIND, OWNER_ID, FROM_SNAPSHOT, TO_SNAPSHOT) SELECT 'ENTITY', e.ENTITY_ID, e.FROM_SNAPSHOT, e.TO_SNAPSHOT FROM ONT_ENTITY e"
                + " JOIN ONT_STG_ENTITY s ON s.KEY_HASH = e.KEY_HASH WHERE e.TO_SNAPSHOT < :snap AND e.FROM_SNAPSHOT < e.TO_SNAPSHOT", p);
        jdbc.update("""
                MERGE INTO ONT_ENTITY t USING ONT_STG_ENTITY s ON (t.KEY_HASH = s.KEY_HASH)
                WHEN MATCHED THEN UPDATE SET t.NAME = s.NAME, t.PROPS_JSON = s.PROPS_JSON,
                     t.FROM_SNAPSHOT = CASE WHEN t.TO_SNAPSHOT < :snap THEN :snap ELSE t.FROM_SNAPSHOT END, t.TO_SNAPSHOT = NULL
                  WHERE t.TO_SNAPSHOT IS NOT NULL OR DECODE(t.NAME, s.NAME, 0, 1) = 1 OR DECODE(t.PROPS_JSON, s.PROPS_JSON, 0, 1) = 1
                WHEN NOT MATCHED THEN INSERT (ENTITY_ID, SYSTEM_CODE, CLASS_NAME, ENTITY_KEY, KEY_HASH, NAME, PROPS_JSON, FROM_SNAPSHOT)
                     VALUES (SEQ_ONT_ENTITY.NEXTVAL, :sys, s.CLASS_NAME, s.ENTITY_KEY, s.KEY_HASH, s.NAME, s.PROPS_JSON, :snap)""", p);
        result.put("closedEntities", jdbc.update("UPDATE ONT_ENTITY e SET e.TO_SNAPSHOT = :snap WHERE e.SYSTEM_CODE = :sys AND e.TO_SNAPSHOT IS NULL AND e.CLASS_NAME NOT IN ("
                + EVENT_CLASSES + ") AND NOT EXISTS (SELECT 1 FROM ONT_STG_ENTITY s WHERE s.KEY_HASH = e.KEY_HASH)", p));
        result.put("mergeEntityMs", ms(t));

        // relations: ends by ID; an event may point to something that is gone
        t = System.nanoTime();
        jdbc.update("INSERT INTO ONT_STG_LINK (REL_NAME, SOURCE_ID, TARGET_ID, QUALIFIER, CONFIDENCE, ASSERTION_STATUS, SOURCE_TYPE, EVIDENCE, PROPS_JSON)"
                + " SELECT r.REL_NAME, a.ENTITY_ID, b.ENTITY_ID, r.QUALIFIER, DECODE(MIN(DECODE(r.CONFIDENCE, 'HIGH', 1, 'MEDIUM', 2, 3)), 1, 'HIGH', 2, 'MEDIUM', 'LOW'),"
                + " MIN(r.ASSERTION_STATUS), MIN(r.SOURCE_TYPE), MIN(r.EVIDENCE), MIN(r.PROPS_JSON) FROM ONT_STG_RELATION r JOIN ONT_ENTITY a ON a.KEY_HASH = r.SOURCE_HASH"
                + " JOIN ONT_ENTITY b ON b.KEY_HASH = r.TARGET_HASH WHERE r.REL_NAME IN (" + EVENT_RELATIONS + ") OR a.TO_SNAPSHOT IS NULL AND b.TO_SNAPSHOT IS NULL"
                + " GROUP BY r.REL_NAME, a.ENTITY_ID, b.ENTITY_ID, r.QUALIFIER", p);
        loadChecks(p, checks, lost, result);
        stop(checks);
        jdbc.update("INSERT INTO ONT_VALIDITY (OWNER_KIND, OWNER_ID, FROM_SNAPSHOT, TO_SNAPSHOT) SELECT 'RELATION', e.RELATION_ID, e.FROM_SNAPSHOT, e.TO_SNAPSHOT FROM ONT_RELATION e"
                + " JOIN ONT_STG_LINK s ON s.SOURCE_ID = e.SOURCE_ID AND s.REL_NAME = e.REL_NAME AND s.TARGET_ID = e.TARGET_ID AND s.QUALIFIER = e.QUALIFIER"
                + " WHERE e.TO_SNAPSHOT < :snap AND e.FROM_SNAPSHOT < e.TO_SNAPSHOT", p);
        jdbc.update("""
                MERGE INTO ONT_RELATION t USING ONT_STG_LINK s
                   ON (t.SOURCE_ID = s.SOURCE_ID AND t.REL_NAME = s.REL_NAME AND t.TARGET_ID = s.TARGET_ID AND t.QUALIFIER = s.QUALIFIER)
                WHEN MATCHED THEN UPDATE SET t.CONFIDENCE = s.CONFIDENCE, t.SOURCE_TYPE = s.SOURCE_TYPE, t.EVIDENCE = s.EVIDENCE, t.PROPS_JSON = s.PROPS_JSON,
                     t.ASSERTION_STATUS = s.ASSERTION_STATUS, t.ANALYZED_STATUS = s.ASSERTION_STATUS,
                     t.FROM_SNAPSHOT = CASE WHEN t.TO_SNAPSHOT < :snap THEN :snap ELSE t.FROM_SNAPSHOT END, t.TO_SNAPSHOT = NULL
                  WHERE t.TO_SNAPSHOT IS NOT NULL OR t.CONFIDENCE <> s.CONFIDENCE OR DECODE(t.ANALYZED_STATUS, s.ASSERTION_STATUS, 0, 1) = 1 OR t.SOURCE_TYPE <> s.SOURCE_TYPE
                     OR t.EVIDENCE <> s.EVIDENCE OR DECODE(t.PROPS_JSON, s.PROPS_JSON, 0, 1) = 1
                WHEN NOT MATCHED THEN INSERT (RELATION_ID, SYSTEM_CODE, REL_NAME, SOURCE_ID, TARGET_ID, QUALIFIER, CONFIDENCE, ASSERTION_STATUS, ANALYZED_STATUS, SOURCE_TYPE, EVIDENCE, PROPS_JSON, FROM_SNAPSHOT)
                     VALUES (SEQ_ONT_RELATION.NEXTVAL, :sys, s.REL_NAME, s.SOURCE_ID, s.TARGET_ID, s.QUALIFIER, s.CONFIDENCE, s.ASSERTION_STATUS, s.ASSERTION_STATUS, s.SOURCE_TYPE, s.EVIDENCE, s.PROPS_JSON, :snap)""", p);
        // what a person confirmed or added stays as long as both ends do, found again or not
        String gone = " WHERE e.SYSTEM_CODE = :sys AND e.TO_SNAPSHOT IS NULL AND e.REL_NAME NOT IN (" + EVENT_RELATIONS + ") AND NOT EXISTS (SELECT 1 FROM ONT_STG_LINK s"
                + " WHERE s.SOURCE_ID = e.SOURCE_ID AND s.REL_NAME = e.REL_NAME AND s.TARGET_ID = e.TARGET_ID AND s.QUALIFIER = e.QUALIFIER)";
        String kept = "((e.SOURCE_TYPE = 'HUMAN' OR e.ASSERTION_STATUS IN ('CONFIRMED', 'REVIEW_REQUIRED')) AND NOT EXISTS (SELECT 1 FROM ONT_ENTITY x WHERE x.ENTITY_ID IN (e.SOURCE_ID, e.TARGET_ID) AND x.TO_SNAPSHOT IS NOT NULL))";
        result.put("closedRelations", jdbc.update("UPDATE ONT_RELATION e SET e.TO_SNAPSHOT = :snap" + gone + " AND NOT " + kept, p));
        jdbc.update("UPDATE ONT_RELATION e SET e.ANALYZED_STATUS = NULL" + gone + " AND e.ANALYZED_STATUS IS NOT NULL", p);
        result.put("decisions", OntologyDecisionService.apply(jdbc, p));
        count(checks, p, "IC-18", "사람의 결정 없이 확정·기각된 관계", false, OntologyDecisionService.UNDECIDED);
        stop(checks);
        result.put("mergeRelationMs", ms(t));
        t = System.nanoTime();
        result.put("evidence", OntologyEvidence.record(jdbc, p));
        count(checks, p, "IC-19", "근거 기록이 없는 관계", false, OntologyEvidence.MISSING);
        stop(checks);
        result.put("evidenceMs", ms(t));
    }

    private void sourceChecks(MapSqlParameterSource p, List<Check> checks) {
        count(checks, p, "IC-01", "호출 대상 메서드가 같은 RUN에 있음", false, "SELECT COUNT(*) FROM TB_METHOD_CALL c WHERE c.RUN_ID = :be AND c.CALLEE_METHOD_ID IS NOT NULL"
                + " AND NOT EXISTS (SELECT 1 FROM TB_SRC_METHOD m WHERE m.METHOD_ID = c.CALLEE_METHOD_ID AND m.RUN_ID = c.RUN_ID)");
        count(checks, p, "IC-02", "화면 호출의 대상이 짝이 되는 백엔드 RUN에 있음", false, "SELECT COUNT(*) FROM TB_FE_API_CALL a WHERE a.RUN_ID = :fe AND a.TARGET_METHOD_ID IS NOT NULL"
                + " AND NOT EXISTS (SELECT 1 FROM TB_SRC_METHOD m WHERE m.METHOD_ID = a.TARGET_METHOD_ID AND m.RUN_ID = :be)");
        // a scenario of a removed feature must not stop the load: its case is what the ontology is asked about
        count(checks, p, "IC-03", "시나리오의 흐름이 현재 분석에 있음", true, "SELECT COUNT(*) FROM TEST_SCENARIO_MASTER s WHERE s.PROJECT_CODE = :sys AND s.STATUS <> 'RETIRED'"
                + " AND NOT EXISTS (SELECT 1 FROM TB_ANALYSIS_FLOW f WHERE f.RUN_ID = :be AND f.FLOW_KEY_HASH = s.FLOW_KEY_HASH)");
        count(checks, p, "IC-04", "하나의 URL을 여러 메서드가 처리", true, "SELECT COUNT(*) FROM (SELECT HTTP_METHOD, URL_PATH FROM TB_SRC_METHOD WHERE RUN_ID = :be AND ENTRY_TYPE = 'REST'"
                + " GROUP BY HTTP_METHOD, URL_PATH HAVING COUNT(*) > 1)");
        count(checks, p, "IC-06", "시나리오에 적힌 요구사항 ID가 등록되어 있음", true, "SELECT COUNT(*) FROM TEST_SCENARIO_MASTER s CROSS APPLY (SELECT TRIM(REGEXP_SUBSTR(JSON_VALUE(s.HEADER_JSON, '$.reqId' RETURNING VARCHAR2(4000)),"
                + " '[^,]+', 1, LEVEL)) AS ID FROM DUAL CONNECT BY LEVEL <= NVL(REGEXP_COUNT(JSON_VALUE(s.HEADER_JSON, '$.reqId' RETURNING VARCHAR2(4000)), ','), 0) + 1) q"
                + " WHERE s.PROJECT_CODE = :sys AND s.STATUS <> 'RETIRED' AND q.ID IS NOT NULL AND NOT EXISTS (SELECT 1 FROM TB_TEST_REQUIREMENT r WHERE r.PROJECT_CODE = :sys AND REPLACE(r.REQ_ID, ' ') = REPLACE(q.ID, ' '))");
        count(checks, p, "IC-05", "대상 DB 딕셔너리에 없는 테이블", true, "SELECT COUNT(DISTINCT u.TABLE_NAME) FROM TB_SQL_TABLE_USE u WHERE u.RUN_ID = :be AND NOT EXISTS (SELECT 1 FROM TB_DB_COLUMN_META d"
                + " WHERE d.PROJECT_CODE = :sys AND d.TABLE_NAME = REGEXP_SUBSTR(u.TABLE_NAME, '[^.]+$'))");
    }

    private void loadChecks(MapSqlParameterSource p, List<Check> checks, List<String> lost, Map<String, Object> result) {
        Map<String, Long> missing = new LinkedHashMap<>();
        jdbc.query("SELECT r.REL_NAME, COUNT(*) FROM ONT_STG_RELATION r LEFT JOIN ONT_ENTITY a ON a.KEY_HASH = r.SOURCE_HASH LEFT JOIN ONT_ENTITY b ON b.KEY_HASH = r.TARGET_HASH"
                + " WHERE a.ENTITY_ID IS NULL OR b.ENTITY_ID IS NULL OR (a.TO_SNAPSHOT IS NOT NULL OR b.TO_SNAPSHOT IS NOT NULL) AND r.REL_NAME NOT IN (" + EVENT_RELATIONS
                + ") GROUP BY r.REL_NAME", p, rs -> {
            missing.put(rs.getString(1), rs.getLong(2));
        });
        long event = missing.entrySet().stream().filter(e -> OntologySchema.EVENT_RELATIONS.contains(e.getKey())).mapToLong(Map.Entry::getValue).sum();
        long other = missing.values().stream().mapToLong(Long::longValue).sum() - event;
        checks.add(new Check("IC-11", "모든 관계의 양 끝 개체가 있음", other, false, other == 0 ? null : missing.toString()));
        Map<String, Long> loose = new LinkedHashMap<>();
        jdbc.query("SELECT s.CLASS_NAME, JSON_VALUE(s.PROPS_JSON, '$.objType'), COUNT(*) FROM ONT_STG_ENTITY s JOIN ONT_ENTITY e ON e.KEY_HASH = s.KEY_HASH WHERE s.CLASS_NAME IN ('ChangeItem', 'ImpactFinding')"
                + " AND NOT EXISTS (SELECT 1 FROM ONT_STG_LINK l WHERE l.SOURCE_ID = e.ENTITY_ID AND l.REL_NAME IN ('changesEntity', 'affectsEntity')) GROUP BY s.CLASS_NAME, JSON_VALUE(s.PROPS_JSON, '$.objType')"
                + " ORDER BY 1, 2", p, rs -> {
            loose.put(rs.getString(1) + "." + rs.getString(2), rs.getLong(3));
        });
        checks.add(new Check("IC-11E", "대상 개체를 잇지 못한 변경·영향 (적재 전에 사라졌거나 개체로 두지 않는 대상)", loose.values().stream().mapToLong(Long::longValue).sum(), true,
                loose.isEmpty() ? null : loose.toString()));

        Map<String, Object> relations = new LinkedHashMap<>();
        List<String> wrong = new ArrayList<>();
        jdbc.query("SELECT r.REL_NAME, a.CLASS_NAME, b.CLASS_NAME, COUNT(*) FROM ONT_STG_LINK r JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID"
                + " GROUP BY r.REL_NAME, a.CLASS_NAME, b.CLASS_NAME ORDER BY 1, 2, 3", p, rs -> {
            OntologySchema.Rel rel = OntologySchema.RELATIONS.get(rs.getString(1));
            if (rel == null || !rel.from().contains(rs.getString(2)) || !rel.to().contains(rs.getString(3))) {
                wrong.add(rs.getString(1) + ": " + rs.getString(2) + " → " + rs.getString(3));
            }
            relations.merge(rs.getString(1), rs.getLong(4), (x, y) -> (Long) x + (Long) y);
        });
        result.put("relations", relations);
        checks.add(new Check("IC-12", "관계의 시작·끝 클래스가 정의와 일치", wrong.size(), false, wrong.isEmpty() ? null : wrong.toString()));
        count(checks, p, "IC-13", "부모가 하나인 관계에 부모가 둘 이상", false, "SELECT COUNT(*) FROM (SELECT REL_NAME, TARGET_ID FROM ONT_STG_LINK WHERE REL_NAME IN (" + quoted(ONE_SOURCE)
                + ") GROUP BY REL_NAME, TARGET_ID HAVING COUNT(DISTINCT SOURCE_ID) > 1)");
        count(checks, p, "IC-14", "근거가 없는 관계", false, "SELECT COUNT(*) FROM ONT_STG_LINK WHERE EVIDENCE IS NULL OR SOURCE_TYPE IS NULL");
        count(checks, p, "IC-15", "키가 겹치는 개체 (다른 클래스가 같은 키)", false, "SELECT COUNT(*) FROM (SELECT KEY_HASH FROM ONT_STG_ENTITY GROUP BY KEY_HASH HAVING COUNT(*) > 1)");
        checks.add(new Check("IC-16", "원천 건수와 적재 건수가 다른 클래스", lost.size(), false, lost.isEmpty() ? null : lost.toString()));
    }

    private void count(List<Check> checks, MapSqlParameterSource p, String id, String name, boolean warning, String sql) {
        checks.add(new Check(id, name, jdbc.queryForObject(sql, p, Long.class), warning, null));
    }

    private static void stop(List<Check> checks) {
        List<String> failed = checks.stream().filter(Check::failed).map(c -> c.id() + " " + c.name() + " " + c.count() + "건" + (c.detail() == null ? "" : " " + c.detail())).toList();
        if (!failed.isEmpty()) {
            throw new CheckFailed("무결성 검사 실패: " + String.join("; ", failed));
        }
    }

    private static long ms(long since) {
        return (System.nanoTime() - since) / 1_000_000;
    }

    private static String quoted(java.util.Collection<String> names) {
        return names.stream().sorted().map(n -> "'" + n + "'").collect(java.util.stream.Collectors.joining(", "));
    }
}
