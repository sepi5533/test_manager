package com.testmanager.analyzer.ontology;

import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * People confirming and rejecting relations (docs/ontology 01 ACT-04, 06 5장). A decision belongs to the two ends and the relation, not to a
 * RUN: every load applies it again ({@link #apply}). The analysis has no author of a change, so rejecting any relation a change reaches needs
 * the approval of a second person.
 */
@Service
public class OntologyDecisionService {

    /** Relations a person may decide on: how the code, the screens and the SQL hang together. Records, structure and gaps are not opinions. */
    static final Set<String> DECIDABLE = Set.of("reachesScreen", "includesScreen", "navigatesTo", "callsApi", "triggersApi", "invokesHandler", "callsMethod", "implementsMethod",
            "usesType", "executesSql", "readsTable", "writesTable", "readsColumn", "writesColumn", "coversRequirement", "allowsCode", "appliesTechnique");
    /** Relations a person may add as a candidate: what the analyzer is known to miss. */
    static final Set<String> PROPOSABLE = Set.of("callsMethod", "executesSql", "callsApi", "readsTable", "writesTable", "appliesTechnique");

    /** Hash of the source text a relation was read from: that of its source end; a button has that of its screen. '-' when there is none. */
    static String evidence(String rel, String e) {
        return "CASE WHEN " + rel + " = 'implementsMethod' THEN '-' WHEN " + e + ".CLASS_NAME = 'UiElement' THEN NVL((SELECT JSON_VALUE(sc.PROPS_JSON, '$.contentHash') FROM ONT_ENTITY sc"
                + " WHERE sc.KEY_HASH = STANDARD_HASH('screen' || SUBSTR(" + e + ".ENTITY_KEY, 8, INSTR(" + e + ".ENTITY_KEY, '|') - 8), 'SHA256')), '-') ELSE COALESCE(JSON_VALUE(" + e
                + ".PROPS_JSON, '$.bodyHash'), JSON_VALUE(" + e + ".PROPS_JSON, '$.normHash'), JSON_VALUE(" + e + ".PROPS_JSON, '$.contentHash'), '-') END";
    }

    private static final String RELATION_HASH = "STANDARD_HASH(RAWTOHEX(a.KEY_HASH) || '|' || r.REL_NAME || '|' || RAWTOHEX(b.KEY_HASH) || '|' || r.QUALIFIER, 'SHA256')";
    /** Changes and findings that point to one of the ends. */
    private static final String REACHED = "EXISTS (SELECT 1 FROM ONT_RELATION x WHERE x.TARGET_ID IN (r.SOURCE_ID, r.TARGET_ID) AND x.REL_NAME IN ('changesEntity', 'affectsEntity'))";

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyActions actions;

    public OntologyDecisionService(DataSource dataSource, OntologyActions actions) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
    }

    /** A relation as a decision sees it. version changes when its status or evidence does. */
    record Rel(long id, String name, String qualifier, String status, String analyzed, String confidence, String sourceType, String sourceKey, String targetKey, String evidence, boolean reached) {
        String version() {
            return status + "|" + (analyzed == null ? "-" : analyzed) + "|" + evidence;
        }

        String key() {
            return OntologyDecisionService.key(sourceKey, name, qualifier, targetKey);
        }
    }

    static String key(String source, String rel, String qualifier, String target) {
        return source + " -" + rel + ("-".equals(qualifier) ? "" : "[" + qualifier + "]") + "-> " + target;
    }

    /** Why the action is not allowed in this state, null when it is (01, 5.2). */
    static String refusal(String action, String status, boolean decided) {
        return switch (action) {
            case "CONFIRM" -> Set.of("CANDIDATE", "REVIEW_REQUIRED").contains(status) ? null : "확정은 후보나 재검토 상태에서만 할 수 있습니다 (현재 " + status + ")";
            case "REJECT" -> Set.of("CANDIDATE", "REVIEW_REQUIRED", "ASSERTED").contains(status) ? null
                    : "기각은 후보, 재검토, 분석 사실에서만 할 수 있습니다 (현재 " + status + ("CONFIRMED".equals(status) ? ", 먼저 확정을 취소하세요)" : ")");
            case "CANCEL" -> decided ? null : "취소할 결정이 없습니다";
            default -> "action은 CONFIRM, REJECT, CANCEL 중 하나여야 합니다";
        };
    }

    // ------------------------------------------------------------------ what waits for a person

    /**
     * Relations to review, in the order of 06, 8장: on the path of a change, in a flow whose scenario has risk H, in many flows. conflict: a
     * person rejected what the analyzer takes for a fact.
     */
    public Map<String, Object> review(String system, String relation, int limit) {
        Long snapshot = snapshot(system);
        MapSqlParameterSource p = new MapSqlParameterSource("s", system).addValue("rel", relation, Types.VARCHAR).addValue("n", Math.max(1, Math.min(500, limit)));
        String open = "r.SYSTEM_CODE = :s AND r.TO_SNAPSHOT IS NULL AND (r.ASSERTION_STATUS IN ('CANDIDATE', 'REVIEW_REQUIRED') OR r.ASSERTION_STATUS = 'REJECTED' AND r.ANALYZED_STATUS IN ('ASSERTED', 'DERIVED'))";
        List<Map<String, Object>> counts = new ArrayList<>();
        jdbc.query("SELECT r.REL_NAME, r.ASSERTION_STATUS, COUNT(*) FROM ONT_RELATION r WHERE " + open + " GROUP BY r.REL_NAME, r.ASSERTION_STATUS ORDER BY 1, 2", p, rs -> {
            counts.add(row("relation", rs.getString(1), "status", rs.getString(2), "count", rs.getLong(3)));
        });
        List<Map<String, Object>> rows = new ArrayList<>();
        jdbc.query("WITH c AS (SELECT r.*, CASE WHEN " + REACHED + " THEN 1 ELSE 0 END AS HIT FROM ONT_RELATION r WHERE " + open + " AND (:rel IS NULL OR r.REL_NAME = :rel)),"
                + " f AS (SELECT c.RELATION_ID, i.SOURCE_ID AS FLOW_ID FROM c JOIN ONT_RELATION i ON i.TARGET_ID = c.SOURCE_ID AND i.REL_NAME IN ('includesMethod', 'includesSql') AND i.TO_SNAPSHOT IS NULL"
                + " UNION SELECT c.RELATION_ID, i.SOURCE_ID FROM c JOIN ONT_RELATION i ON i.TARGET_ID = c.TARGET_ID AND i.REL_NAME = 'startsAt' AND i.TO_SNAPSHOT IS NULL),"
                + " h AS (SELECT DISTINCT v.TARGET_ID AS FLOW_ID FROM ONT_RELATION v JOIN ONT_ENTITY e ON e.ENTITY_ID = v.SOURCE_ID JOIN TEST_SCENARIO_MASTER m ON e.ENTITY_KEY = 'scenario:*:' || m.SCENARIO_ID"
                + " WHERE v.SYSTEM_CODE = :s AND v.REL_NAME = 'verifiesFlow' AND v.TO_SNAPSHOT IS NULL AND JSON_VALUE(m.HEADER_JSON, '$.riskLevel') = 'H'),"
                + " n AS (SELECT f.RELATION_ID, COUNT(*) AS FLOWS, COUNT(h.FLOW_ID) AS RISKY FROM f LEFT JOIN h ON h.FLOW_ID = f.FLOW_ID GROUP BY f.RELATION_ID)"
                + " SELECT r.RELATION_ID, r.REL_NAME, r.QUALIFIER, r.ASSERTION_STATUS, r.ANALYZED_STATUS, r.CONFIDENCE, r.SOURCE_TYPE, a.ENTITY_KEY, b.ENTITY_KEY, " + evidence("r.REL_NAME", "a")
                + " AS EV, r.HIT, a.NAME, b.NAME, NVL(n.FLOWS, 0), NVL(n.RISKY, 0), a.PROPS_JSON, r.PROPS_JSON, d.DECISION_ID, d.ACTION, d.DECIDED_BY"
                + " FROM c r JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID LEFT JOIN n ON n.RELATION_ID = r.RELATION_ID"
                + " LEFT JOIN ONT_DECISION d ON d.STATUS = 'REQUESTED' AND d.RELATION_HASH = " + RELATION_HASH
                + " ORDER BY r.HIT DESC, SIGN(NVL(n.RISKY, 0)) DESC, NVL(n.FLOWS, 0) DESC, r.RELATION_ID FETCH FIRST :n ROWS ONLY", p, rs -> {
            Rel r = rel(rs);
            OntologyGraph.Entity from = OntologyGraph.entity(0, "", r.sourceKey(), rs.getString(12), rs.getString(16));
            OntologyGraph.Entity how = OntologyGraph.entity(0, "", "", null, rs.getString(17));
            long request = rs.getLong(18);
            Map<String, Object> waiting = rs.wasNull() ? null : row("decisionId", request, "action", rs.getString(19), "requestedBy", rs.getString(20));
            rows.add(row("relationId", r.id(), "relation", r.name(), "qualifier", r.qualifier(), "status", r.status(), "analyzedStatus", r.analyzed(), "confidence", r.confidence(),
                    "sourceType", r.sourceType(), "source", r.sourceKey(), "sourceName", from.name(), "target", r.targetKey(), "targetName", rs.getString(13), "file", how.text("filePath") == null ? from.text("filePath") : how.text("filePath"),
                    "line", how.number("line"), "onChangePath", r.reached(), "flows", rs.getInt(14), "highRiskFlows", rs.getInt(15), "conflict", "REJECTED".equals(r.status()),
                    "waiting", waiting, "version", r.version()));
        });
        return row("systemCode", system, "snapshotId", snapshot, "decisionsEnabled", actions.decisionsEnabled(), "counts", counts, "relations", rows);
    }

    /** What a person may do with a relation now: the actions its state allows, and the version to send with them; null when the latest snapshot does not have it. */
    public Map<String, Object> options(String system, long relationId) {
        List<Rel> l = read(system, relationId);
        if (l.isEmpty()) {
            return null;
        }
        Rel r = l.get(0);
        List<Map<String, Object>> waiting = jdbc.query("SELECT DECISION_ID, ACTION, REASON, DECIDED_BY FROM ONT_DECISION WHERE STATUS = 'REQUESTED' AND RELATION_HASH = (" + HASH_OF + ")", Map.of("r", relationId),
                (rs, i) -> row("decisionId", rs.getLong(1), "action", rs.getString(2), "reason", rs.getString(3), "requestedBy", rs.getString(4)));
        boolean decided = !effective(r).isEmpty();
        List<String> allowed = !DECIDABLE.contains(r.name()) || !waiting.isEmpty() ? List.of()
                : java.util.stream.Stream.of("CONFIRM", "REJECT", "CANCEL").filter(a -> refusal(a, r.status(), decided) == null).toList();
        return row("enabled", actions.decisionsEnabled(), "decidable", DECIDABLE.contains(r.name()), "actions", allowed, "rejectNeedsApproval", r.reached(), "waiting", waiting.isEmpty() ? null : waiting.get(0),
                "version", r.version());
    }

    public List<Map<String, Object>> decisions(String system, String status, int limit) {
        return jdbc.query("SELECT DECISION_ID, TARGET_KEY, ACTION, STATUS, REASON, SNAPSHOT_ID, DECIDED_BY, TO_CHAR(DECIDED_AT, 'YYYY-MM-DD HH24:MI:SS'), APPROVED_BY, TO_CHAR(APPROVED_AT, 'YYYY-MM-DD HH24:MI:SS'),"
                + " APPROVAL_REASON FROM ONT_DECISION WHERE SYSTEM_CODE = :s AND (:st IS NULL OR STATUS = :st) ORDER BY DECISION_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("s", system).addValue("st", status, Types.VARCHAR).addValue("n", Math.max(1, Math.min(500, limit))),
                (rs, i) -> row("decisionId", rs.getLong(1), "relation", rs.getString(2), "action", rs.getString(3), "status", rs.getString(4), "reason", rs.getString(5), "snapshotId", rs.getLong(6),
                        "decidedBy", rs.getString(7), "decidedAt", rs.getString(8), "approvedBy", rs.getString(9), "approvedAt", rs.getString(10), "approvalReason", rs.getString(11)));
    }

    public List<Map<String, Object>> history(String system, int limit) {
        return actions.history(system, limit);
    }

    // ------------------------------------------------------------------ deciding

    /** Confirms, rejects or cancels. version: what the review list gave, so nobody decides on a relation that has changed since. */
    public Map<String, Object> decide(String system, long relationId, String action, String reason, String version, String requestId, String user) {
        String act = action == null ? "" : action.toUpperCase(java.util.Locale.ROOT);
        return actions.run(new OntologyActions.Request("ACT-04", act.isEmpty() ? "DECIDE" : act.substring(0, Math.min(30, act.length())), system, user, requestId, List.of("relation:" + relationId),
                row("relationId", relationId, "action", act, "reason", reason, "version", version), reason), () -> {
            actions.requireDecisions();
            Rel r = relation(system, relationId);
            boolean decided = !effective(r).isEmpty();
            String no = !DECIDABLE.contains(r.name()) ? "사람이 확정·기각하는 관계가 아닙니다: " + r.name() : refusal(act, r.status(), decided);
            if (no != null) {
                throw new AnalyzerException(ErrorCode.ONT_002, no);
            }
            if (!r.version().equals(version)) {
                throw new AnalyzerException(ErrorCode.ONT_002, "조회한 뒤에 관계가 바뀌었거나 version이 없습니다. 다시 조회해 확인하세요");
            }
            if (exists("SELECT COUNT(*) FROM ONT_DECISION d WHERE d.STATUS = 'REQUESTED' AND d.RELATION_HASH = (" + HASH_OF + ")", r)) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리는 요청이 있습니다. 먼저 승인하거나 철회하세요");
            }
            boolean approval = "REJECT".equals(act) && r.reached();
            long id = insert(system, r, act, approval ? "REQUESTED" : "EFFECTIVE", reason, user);
            String status = r.status();
            if (!approval) {
                status = put(r, act, id);
            }
            return row("decisionId", id, "snapshotId", snapshot(system), "decisionStatus", approval ? "REQUESTED" : "EFFECTIVE", "relation", r.key(), "status", status, "message",
                    approval ? "변경이 닿는 관계의 기각이라 다른 사람의 승인이 필요합니다. 승인 전까지 관계는 그대로입니다" : null);
        });
    }

    /** Approves or denies a waiting rejection; by its requester it can only be withdrawn. */
    public Map<String, Object> approve(String system, long decisionId, boolean approve, String reason, String requestId, String user) {
        return actions.run(new OntologyActions.Request("ACT-04", approve ? "APPROVE" : "DENY", system, user, requestId, List.of("decision:" + decisionId),
                row("decisionId", decisionId, "approve", approve, "reason", reason), reason), () -> {
            actions.requireDecisions();
            MapSqlParameterSource p = new MapSqlParameterSource("d", decisionId).addValue("s", system).addValue("u", user).addValue("why", reason);
            List<Map<String, Object>> l = jdbc.queryForList("SELECT d.ACTION, d.STATUS, d.DECIDED_BY, d.RELATION_VERSION, d.TARGET_KEY, r.RELATION_ID FROM ONT_DECISION d LEFT JOIN ONT_ENTITY a ON a.KEY_HASH = d.SOURCE_KEY_HASH"
                    + " LEFT JOIN ONT_ENTITY b ON b.KEY_HASH = d.TARGET_KEY_HASH LEFT JOIN ONT_RELATION r ON r.SOURCE_ID = a.ENTITY_ID AND r.TARGET_ID = b.ENTITY_ID AND r.REL_NAME = d.REL_NAME AND r.QUALIFIER = d.QUALIFIER"
                    + " AND r.TO_SNAPSHOT IS NULL WHERE d.DECISION_ID = :d AND d.SYSTEM_CODE = :s", p);
            if (l.isEmpty()) {
                throw new AnalyzerException(ErrorCode.API_004, "결정 없음: " + decisionId);
            }
            Map<String, Object> d = l.get(0);
            if (!"REQUESTED".equals(d.get("STATUS"))) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리는 결정이 아닙니다 (현재 " + d.get("STATUS") + ")");
            }
            boolean own = user.strip().equalsIgnoreCase(String.valueOf(d.get("DECIDED_BY")).strip());
            if (approve && own) {
                throw new AnalyzerException(ErrorCode.ONT_003, "자기가 요청한 기각은 스스로 승인할 수 없습니다");
            }
            Rel r = d.get("RELATION_ID") == null ? null : relation(system, ((Number) d.get("RELATION_ID")).longValue());
            boolean stale = r == null || !r.version().equals(d.get("RELATION_VERSION"));
            String to = !approve ? own ? "WITHDRAWN" : "DENIED" : stale ? "EXPIRED" : "EFFECTIVE";
            if ("EFFECTIVE".equals(to)) {
                supersede(r);
            }
            jdbc.update("UPDATE ONT_DECISION SET STATUS = :to, APPROVED_BY = :u, APPROVED_AT = SYSTIMESTAMP, APPROVAL_REASON = :why WHERE DECISION_ID = :d", p.addValue("to", to));
            String status = "EFFECTIVE".equals(to) ? put(r, String.valueOf(d.get("ACTION")), decisionId) : r == null ? null : r.status();
            return row("decisionId", decisionId, "snapshotId", snapshot(system), "decisionStatus", to, "relation", d.get("TARGET_KEY"), "status", status, "approvedBy", "EFFECTIVE".equals(to) ? user : null, "message",
                    "EXPIRED".equals(to) ? "요청한 뒤에 관계나 근거가 바뀌어 적용하지 않았습니다. 다시 확인해 요청하세요" : null);
        });
    }

    /** Adds a relation the analyzer did not find, as a candidate; source and target are entity keys (method:…, sql:…, screen:…). */
    public Map<String, Object> propose(String system, String relation, String source, String target, String reason, String requestId, String user) {
        return actions.run(new OntologyActions.Request("ACT-04", "PROPOSE", system, user, requestId, List.of(String.valueOf(source), String.valueOf(target)),
                row("relation", relation, "source", source, "target", target, "reason", reason), reason), () -> {
            if (relation == null || !PROPOSABLE.contains(relation)) {
                throw new AnalyzerException(ErrorCode.API_001, "후보로 등록할 수 있는 관계는 " + PROPOSABLE.stream().sorted().toList() + "입니다");
            }
            OntologySchema.Rel def = OntologySchema.RELATIONS.get(relation);
            long s = end(system, source, def.from());
            long t = end(system, target, def.to());
            Long snap = snapshot(system);
            MapSqlParameterSource p = new MapSqlParameterSource("sys", system).addValue("rel", relation).addValue("a", s).addValue("b", t).addValue("snap", snap)
                    .addValue("why", cut(user + ": " + reason, 500));
            List<Map<String, Object>> have = jdbc.queryForList("SELECT RELATION_ID, TO_SNAPSHOT FROM ONT_RELATION WHERE SOURCE_ID = :a AND TARGET_ID = :b AND REL_NAME = :rel AND QUALIFIER = '-'", p);
            if (!have.isEmpty() && have.get(0).get("TO_SNAPSHOT") == null) {
                throw new AnalyzerException(ErrorCode.ONT_002, "이미 있는 관계입니다 (relationId " + have.get(0).get("RELATION_ID") + ")");
            }
            long id;
            if (have.isEmpty()) {
                id = jdbc.queryForObject("SELECT SEQ_ONT_RELATION.NEXTVAL FROM DUAL", Map.of(), Long.class);
                jdbc.update("INSERT INTO ONT_RELATION (RELATION_ID, SYSTEM_CODE, REL_NAME, SOURCE_ID, TARGET_ID, CONFIDENCE, ASSERTION_STATUS, SOURCE_TYPE, EVIDENCE, FROM_SNAPSHOT)"
                        + " VALUES (:id, :sys, :rel, :a, :b, 'LOW', 'CANDIDATE', 'HUMAN', :why, :snap)", p.addValue("id", id));
            } else {
                id = ((Number) have.get(0).get("RELATION_ID")).longValue();
                p.addValue("id", id);
                jdbc.update("INSERT INTO ONT_VALIDITY (OWNER_KIND, OWNER_ID, FROM_SNAPSHOT, TO_SNAPSHOT) SELECT 'RELATION', RELATION_ID, FROM_SNAPSHOT, TO_SNAPSHOT FROM ONT_RELATION WHERE RELATION_ID = :id AND TO_SNAPSHOT <= :snap AND FROM_SNAPSHOT < TO_SNAPSHOT", p);
                jdbc.update("UPDATE ONT_RELATION SET CONFIDENCE = 'LOW', ASSERTION_STATUS = 'CANDIDATE', ANALYZED_STATUS = NULL, SOURCE_TYPE = 'HUMAN', EVIDENCE = :why, PROPS_JSON = NULL, FROM_SNAPSHOT = :snap, TO_SNAPSHOT = NULL"
                        + " WHERE RELATION_ID = :id", p);
            }
            return row("relationId", id, "snapshotId", snap, "relation", key(source, relation, "-", target), "status", "CANDIDATE", "version", relation(system, id).version());
        });
    }

    private long end(String system, String key, Set<String> classes) {
        List<Map<String, Object>> l = key == null ? List.of() : jdbc.queryForList("SELECT ENTITY_ID, CLASS_NAME FROM ONT_ENTITY WHERE KEY_HASH = STANDARD_HASH(CAST(:k AS VARCHAR2(4000)), 'SHA256') AND SYSTEM_CODE = :s AND TO_SNAPSHOT IS NULL",
                new MapSqlParameterSource("k", key).addValue("s", system));
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "최신 스냅샷에 없는 개체: " + key);
        }
        if (!classes.contains(l.get(0).get("CLASS_NAME"))) {
            throw new AnalyzerException(ErrorCode.API_001, key + "은(는) " + classes + "이(가) 아닙니다");
        }
        return ((Number) l.get(0).get("ENTITY_ID")).longValue();
    }

    private static final String HASH_OF = "SELECT " + RELATION_HASH + " FROM ONT_RELATION r JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID WHERE r.RELATION_ID = :r";

    private boolean exists(String count, Rel r) {
        return jdbc.queryForObject(count, Map.of("r", r.id()), Long.class) > 0;
    }

    private Rel relation(String system, long id) {
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("s", system);
        jdbc.queryForList("SELECT RELATION_ID FROM ONT_RELATION WHERE RELATION_ID = :id AND SYSTEM_CODE = :s FOR UPDATE", p);
        List<Rel> l = read(system, id);
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "최신 스냅샷에 없는 관계: " + id);
        }
        return l.get(0);
    }

    private List<Rel> read(String system, long id) {
        return jdbc.query("SELECT r.RELATION_ID, r.REL_NAME, r.QUALIFIER, r.ASSERTION_STATUS, r.ANALYZED_STATUS, r.CONFIDENCE, r.SOURCE_TYPE, a.ENTITY_KEY, b.ENTITY_KEY, " + evidence("r.REL_NAME", "a")
                + ", CASE WHEN " + REACHED + " THEN 1 ELSE 0 END FROM ONT_RELATION r JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID"
                + " WHERE r.RELATION_ID = :id AND r.SYSTEM_CODE = :s AND r.TO_SNAPSHOT IS NULL", new MapSqlParameterSource("id", id).addValue("s", system), (rs, i) -> rel(rs));
    }

    private static Rel rel(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Rel(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10),
                rs.getInt(11) == 1);
    }

    private List<Long> effective(Rel r) {
        return jdbc.queryForList("SELECT DECISION_ID FROM ONT_DECISION WHERE STATUS = 'EFFECTIVE' AND RELATION_HASH = (" + HASH_OF + ")", Map.of("r", r.id()), Long.class);
    }

    /** Decisions made on a relation, the latest first. */
    static List<Map<String, Object>> of(NamedParameterJdbcTemplate jdbc, long relationId) {
        return jdbc.query("SELECT DECISION_ID, ACTION, STATUS, REASON, DECIDED_BY, TO_CHAR(DECIDED_AT, 'YYYY-MM-DD HH24:MI:SS'), APPROVED_BY FROM ONT_DECISION WHERE RELATION_HASH = (" + HASH_OF + ") ORDER BY DECISION_ID DESC",
                Map.of("r", relationId), (rs, i) -> row("decisionId", rs.getLong(1), "action", rs.getString(2), "status", rs.getString(3), "reason", rs.getString(4), "decidedBy", rs.getString(5),
                        "decidedAt", rs.getString(6), "approvedBy", rs.getString(7)));
    }

    private void supersede(Rel r) {
        jdbc.update("UPDATE ONT_DECISION SET STATUS = 'SUPERSEDED' WHERE STATUS = 'EFFECTIVE' AND RELATION_HASH = (" + HASH_OF + ")", Map.of("r", r.id()));
    }

    private long insert(String system, Rel r, String action, String status, String reason, String user) {
        if ("EFFECTIVE".equals(status)) {
            supersede(r);
        }
        long id = jdbc.queryForObject("SELECT SEQ_ONT_DECISION.NEXTVAL FROM DUAL", Map.of(), Long.class);
        jdbc.update("INSERT INTO ONT_DECISION (DECISION_ID, SYSTEM_CODE, TARGET_KEY, RELATION_HASH, SOURCE_KEY_HASH, REL_NAME, TARGET_KEY_HASH, QUALIFIER, ACTION, STATUS, REASON, EVIDENCE_HASH, RELATION_VERSION, SNAPSHOT_ID, DECIDED_BY)"
                + " SELECT :id, :sys, :key, " + RELATION_HASH + ", a.KEY_HASH, r.REL_NAME, b.KEY_HASH, r.QUALIFIER, :act, :st, :why, :ev, :ver, :snap, :u FROM ONT_RELATION r"
                + " JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID WHERE r.RELATION_ID = :r",
                new MapSqlParameterSource("id", id).addValue("sys", system).addValue("key", cut(r.key(), 1300)).addValue("act", action).addValue("st", status).addValue("why", reason)
                        .addValue("ev", r.evidence()).addValue("ver", r.version()).addValue("snap", snapshot(system)).addValue("u", user.strip()).addValue("r", r.id()));
        return id;
    }

    /** The status of the relation after the decision; a cancelled decision leaves nothing in force. */
    private String put(Rel r, String action, long decisionId) {
        if ("CANCEL".equals(action)) {
            jdbc.update("UPDATE ONT_DECISION SET STATUS = 'SUPERSEDED' WHERE DECISION_ID = :d", Map.of("d", decisionId));
        }
        String to = after(action, r.analyzed());
        jdbc.update("UPDATE ONT_RELATION SET ASSERTION_STATUS = :to WHERE RELATION_ID = :r", Map.of("to", to, "r", r.id()));
        return to;
    }

    static String after(String action, String analyzed) {
        return switch (action) {
            case "CONFIRM" -> "CONFIRMED";
            case "REJECT" -> "REJECTED";
            default -> analyzed == null ? "CANDIDATE" : analyzed;
        };
    }

    private Long snapshot(String system) {
        Long id = jdbc.queryForObject("SELECT MAX(SNAPSHOT_ID) FROM ONT_SNAPSHOT WHERE SYSTEM_CODE = :s AND STATUS = 'LOADED'", Map.of("s", system), Long.class);
        if (id == null) {
            throw new AnalyzerException(ErrorCode.API_004, "적재된 온톨로지 스냅샷이 없습니다: " + system);
        }
        return id;
    }

    // ------------------------------------------------------------------ after a load

    /**
     * The decisions in force on the relations just loaded (:sys, :snap): a confirmed relation is there as long as its ends are; confirmed on
     * evidence that has changed → REVIEW_REQUIRED, rejected on evidence that has changed → a candidate again.
     */
    static Map<String, Object> apply(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        String live = " FROM ONT_DECISION d JOIN ONT_ENTITY a ON a.KEY_HASH = d.SOURCE_KEY_HASH AND a.TO_SNAPSHOT IS NULL JOIN ONT_ENTITY b ON b.KEY_HASH = d.TARGET_KEY_HASH AND b.TO_SNAPSHOT IS NULL";
        String inForce = " WHERE d.SYSTEM_CODE = :sys AND d.STATUS = 'EFFECTIVE'";
        String same = "r.SOURCE_ID = a.ENTITY_ID AND r.REL_NAME = d.REL_NAME AND r.TARGET_ID = b.ENTITY_ID AND r.QUALIFIER = d.QUALIFIER";
        jdbc.update("INSERT INTO ONT_VALIDITY (OWNER_KIND, OWNER_ID, FROM_SNAPSHOT, TO_SNAPSHOT) SELECT 'RELATION', r.RELATION_ID, r.FROM_SNAPSHOT, r.TO_SNAPSHOT" + live + " JOIN ONT_RELATION r ON " + same + inForce
                + " AND d.ACTION = 'CONFIRM' AND r.TO_SNAPSHOT < :snap AND r.FROM_SNAPSHOT < r.TO_SNAPSHOT", p);
        int back = jdbc.update("MERGE INTO ONT_RELATION r USING (SELECT a.ENTITY_ID AS A, d.REL_NAME, b.ENTITY_ID AS B, d.QUALIFIER, d.DECISION_ID" + live + inForce + " AND d.ACTION = 'CONFIRM') s"
                + " ON (r.SOURCE_ID = s.A AND r.REL_NAME = s.REL_NAME AND r.TARGET_ID = s.B AND r.QUALIFIER = s.QUALIFIER)"
                + " WHEN MATCHED THEN UPDATE SET r.FROM_SNAPSHOT = CASE WHEN r.TO_SNAPSHOT < :snap THEN :snap ELSE r.FROM_SNAPSHOT END, r.TO_SNAPSHOT = NULL, r.ANALYZED_STATUS = NULL WHERE r.TO_SNAPSHOT IS NOT NULL"
                + " WHEN NOT MATCHED THEN INSERT (RELATION_ID, SYSTEM_CODE, REL_NAME, SOURCE_ID, TARGET_ID, QUALIFIER, CONFIDENCE, ASSERTION_STATUS, SOURCE_TYPE, EVIDENCE, FROM_SNAPSHOT)"
                + " VALUES (SEQ_ONT_RELATION.NEXTVAL, :sys, s.REL_NAME, s.A, s.B, s.QUALIFIER, 'LOW', 'CONFIRMED', 'HUMAN', 'ONT_DECISION ' || s.DECISION_ID, :snap)", p);
        jdbc.update("MERGE INTO ONT_RELATION r USING (SELECT a.ENTITY_ID AS A, d.REL_NAME, b.ENTITY_ID AS B, d.QUALIFIER, CASE WHEN d.EVIDENCE_HASH = " + evidence("d.REL_NAME", "a")
                + " THEN DECODE(d.ACTION, 'CONFIRM', 'CONFIRMED', 'REJECTED') ELSE DECODE(d.ACTION, 'CONFIRM', 'REVIEW_REQUIRED', 'CANDIDATE') END AS ST" + live + inForce + ") s"
                + " ON (r.SOURCE_ID = s.A AND r.REL_NAME = s.REL_NAME AND r.TARGET_ID = s.B AND r.QUALIFIER = s.QUALIFIER)"
                + " WHEN MATCHED THEN UPDATE SET r.ASSERTION_STATUS = s.ST WHERE r.ASSERTION_STATUS <> s.ST AND r.TO_SNAPSHOT IS NULL", p);
        Map<String, Object> out = new LinkedHashMap<>();
        jdbc.query("SELECT NVL(r.ASSERTION_STATUS, 'NOT_IN_SNAPSHOT'), COUNT(*) FROM ONT_DECISION d LEFT JOIN ONT_ENTITY a ON a.KEY_HASH = d.SOURCE_KEY_HASH LEFT JOIN ONT_ENTITY b ON b.KEY_HASH = d.TARGET_KEY_HASH"
                + " LEFT JOIN ONT_RELATION r ON " + same + " AND r.TO_SNAPSHOT IS NULL" + inForce + " GROUP BY NVL(r.ASSERTION_STATUS, 'NOT_IN_SNAPSHOT') ORDER BY 1", p, rs -> {
            out.put(rs.getString(1), rs.getLong(2));
        });
        out.put("restored", back);
        return out;
    }

    /** Relations open as decided by a person without a decision in force (DEF-03, IC-18). */
    static final String UNDECIDED = "SELECT COUNT(*) FROM ONT_RELATION r JOIN ONT_ENTITY a ON a.ENTITY_ID = r.SOURCE_ID JOIN ONT_ENTITY b ON b.ENTITY_ID = r.TARGET_ID WHERE r.SYSTEM_CODE = :sys AND r.TO_SNAPSHOT IS NULL"
            + " AND r.ASSERTION_STATUS IN ('CONFIRMED', 'REJECTED', 'REVIEW_REQUIRED') AND NOT EXISTS (SELECT 1 FROM ONT_DECISION d WHERE d.STATUS = 'EFFECTIVE' AND d.RELATION_HASH = " + RELATION_HASH + ")";

    private static String cut(String s, int n) {
        return com.testmanager.analyzer.common.Texts.cut(s, n);
    }

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
