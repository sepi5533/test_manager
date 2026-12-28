package com.testmanager.analyzer.ontology;

import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

/**
 * People reviewing what a change affects (docs/ontology 01 ACT-05). The analysis has no author of a change, so every "해당 없음" waits for the
 * approval of a second person; until then the item counts as not reviewed.
 */
@Service
public class ImpactReviewService {

    private static final int MAX = 5000;

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyActions actions;

    public ImpactReviewService(DataSource dataSource, OntologyActions actions) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
    }

    /** Verification items (kind ITEM) or link risks (kind RISK). */
    private enum Kind {
        ITEM("TB_IMPACT_ITEM", "IMPACT_ID", "OBJ_TYPE || '|' || OBJ_KEY"), RISK("TB_IMPACT_RISK", "RISK_ID", "RISK_TYPE || '|' || NVL(URL_TEXT, FILE_PATH)");

        private final String table;
        private final String id;
        private final String key;

        Kind(String table, String id, String key) {
            this.table = table;
            this.id = id;
            this.key = key;
        }

        static Kind of(String s) {
            for (Kind k : values()) {
                if (k.name().equals(s)) {
                    return k;
                }
            }
            throw new AnalyzerException(ErrorCode.API_001, "kind는 ITEM 또는 RISK");
        }
    }

    private record Target(long id, String status, String by, String key) {
    }

    /** Which items the new status can be given to (null: open again). What is 해당 없음 already keeps its approval. */
    static boolean allowed(String from, String to) {
        return !"NA".equals(to) || !"NA".equals(from) && !"NA_WAIT".equals(from);
    }

    /** status: CHECKED, NA (asks for approval) or null (open again); note: null keeps the former one. */
    public Map<String, Object> review(long runId, String kind, List<Long> ids, String status, String note, String requestId, String user) {
        Kind k = Kind.of(kind);
        if (status != null && !List.of("CHECKED", "NA").contains(status)) {
            throw new AnalyzerException(ErrorCode.API_001, "검토 상태는 CHECKED, NA 또는 비움");
        }
        requireIds(ids);
        String text = note == null || note.isBlank() ? null : note.strip();
        boolean na = "NA".equals(status);
        if (na && text == null) {
            throw new AnalyzerException(ErrorCode.API_001, "해당 없음으로 처리하려면 사유를 입력하세요");
        }
        if (text != null && text.length() > (k == Kind.ITEM ? 500 : 1000)) {
            throw new AnalyzerException(ErrorCode.API_001, "검토 메모는 " + (k == Kind.ITEM ? 500 : 1000) + "자까지입니다");
        }
        String system = system(runId);
        return actions.run(new OntologyActions.Request("ACT-05", na ? "REQUEST_NA" : status == null ? "REOPEN" : "CHECK", system, user, requestId, targets(k, runId, ids),
                row("runId", runId, "kind", kind, "ids", ids, "status", status, "note", note), text == null ? "(메모 없음)" : text), () -> {
            List<Target> found = lock(k, runId, ids);
            List<Long> on = found.stream().filter(t -> allowed(t.status(), status)).map(Target::id).toList();
            if (on.isEmpty()) {
                throw new AnalyzerException(ErrorCode.ONT_002, "이미 해당 없음이거나 승인을 기다리는 항목입니다");
            }
            update(k, on, "REVIEW_STATUS = :s, REVIEWED_BY = :u, REVIEWED_AT = CASE WHEN :s IS NULL THEN NULL ELSE SYSTIMESTAMP END, REVIEW_APPROVED_BY = NULL, REVIEW_APPROVED_AT = NULL"
                    + (note == null ? "" : ", REVIEW_NOTE = :n"),
                    new MapSqlParameterSource().addValue("s", na ? "NA_WAIT" : status, Types.VARCHAR).addValue("u", status == null ? null : user.strip(), Types.VARCHAR).addValue("n", text, Types.VARCHAR));
            return row("updated", on.size(), "snapshotId", snapshot(runId), "reviewStatus", na ? "NA_WAIT" : status, "message",
                    na ? "다른 사람이 승인하면 해당 없음으로 처리됩니다. [관계 확정] 화면의 승인 대기에서 승인할 수 있습니다" : null);
        });
    }

    /** Approves "해당 없음" or gives the items back to be reviewed; by who asked for it, it can only be withdrawn. */
    public Map<String, Object> approve(long runId, String kind, List<Long> ids, boolean approve, String reason, String requestId, String user) {
        Kind k = Kind.of(kind);
        requireIds(ids);
        return actions.run(new OntologyActions.Request("ACT-05", approve ? "APPROVE_NA" : "DENY_NA", system(runId), user, requestId, targets(k, runId, ids),
                row("runId", runId, "kind", kind, "ids", ids, "approve", approve, "reason", reason), reason), () -> {
            actions.requireDecisions();
            List<Target> found = lock(k, runId, ids);
            if (found.stream().anyMatch(t -> !"NA_WAIT".equals(t.status()))) {
                throw new AnalyzerException(ErrorCode.ONT_002, "승인을 기다리지 않는 항목이 있습니다. 다시 조회해 확인하세요");
            }
            if (approve && found.stream().anyMatch(t -> OntologyActions.same(user, t.by()))) {
                throw new AnalyzerException(ErrorCode.ONT_003, "자기가 요청한 해당 없음은 스스로 승인할 수 없습니다");
            }
            List<Long> on = found.stream().map(Target::id).toList();
            update(k, on, approve ? "REVIEW_STATUS = 'NA', REVIEW_APPROVED_BY = :u, REVIEW_APPROVED_AT = SYSTIMESTAMP" : "REVIEW_STATUS = NULL, REVIEWED_BY = NULL, REVIEWED_AT = NULL",
                    new MapSqlParameterSource("u", user.strip()));
            return row("updated", on.size(), "snapshotId", snapshot(runId), "reviewStatus", approve ? "NA" : null, "approvedBy", approve ? user : null);
        });
    }

    /** Items and risks waiting for the approval, those one person asked for together with the same reason as one group. */
    public List<Map<String, Object>> waiting(String system) {
        Map<String, Map<String, Object>> groups = new LinkedHashMap<>();
        for (Kind k : Kind.values()) {
            boolean item = k == Kind.ITEM;
            jdbc.query("SELECT x.RUN_ID, x." + k.id + ", " + (item ? "x.OBJ_TYPE, x.OBJ_NAME, x.IMPACT_LEVEL, x.REASON" : "x.RISK_TYPE, NVL(x.SCREEN_NAME, x.URL_TEXT), x.SEVERITY, x.MESSAGE")
                    + ", x.REVIEW_NOTE, x.REVIEWED_BY, TO_CHAR(x.REVIEWED_AT, 'YYYY-MM-DD HH24:MI:SS') FROM " + k.table + " x JOIN TB_ANALYSIS_RUN r ON r.RUN_ID = x.RUN_ID"
                    + " WHERE r.PROJECT_CODE = :s AND x.REVIEW_STATUS = 'NA_WAIT' ORDER BY x.RUN_ID DESC, x.REVIEWED_AT, x." + k.id, Map.of("s", system), rs -> {
                long run = rs.getLong(1);
                Map<String, Object> g = groups.computeIfAbsent(run + "|" + k + "|" + rs.getString(7) + "|" + rs.getString(8) + "|" + rs.getString(9),
                        x -> row("runId", run, "kind", k.name(), "reason", null, "requestedBy", null, "requestedAt", null, "items", new ArrayList<Object>()));
                g.put("reason", rs.getString(7));
                g.put("requestedBy", rs.getString(8));
                g.put("requestedAt", rs.getString(9));
                @SuppressWarnings("unchecked")
                List<Object> l = (List<Object>) g.get("items");
                l.add(row("id", rs.getLong(2), "type", rs.getString(3), "name", rs.getString(4), "level", rs.getString(5), "why", rs.getString(6)));
            });
        }
        return new ArrayList<>(groups.values());
    }

    private static void requireIds(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > MAX) {
            throw new AnalyzerException(ErrorCode.API_001, "검토할 대상은 1건 이상 " + MAX + "건 이하여야 합니다");
        }
    }

    private String system(long runId) {
        List<String> l = jdbc.queryForList("SELECT PROJECT_CODE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", Map.of("r", runId), String.class);
        if (l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "분석 회차 없음: " + runId);
        }
        return l.get(0);
    }

    private Long snapshot(long runId) {
        return jdbc.queryForObject("SELECT MAX(SNAPSHOT_ID) FROM ONT_SNAPSHOT WHERE STATUS = 'LOADED' AND (BE_RUN_ID = :r OR FE_RUN_ID = :r)", Map.of("r", runId), Long.class);
    }

    /** What the log calls them: the first ones by key, since the numbers change when the impact is calculated again. */
    private List<String> targets(Kind k, long runId, List<Long> ids) {
        List<String> l = new ArrayList<>(read(k, runId, ids.subList(0, Math.min(ids.size(), 50)), "").stream().map(Target::key).toList());
        if (ids.size() > 50) {
            l.add("외 " + (ids.size() - 50) + "건");
        }
        return l;
    }

    private List<Target> lock(Kind k, long runId, List<Long> ids) {
        List<Target> l = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += 1000) {
            l.addAll(read(k, runId, ids.subList(i, Math.min(ids.size(), i + 1000)), " FOR UPDATE"));
        }
        if (l.size() != ids.stream().distinct().count()) {
            throw new AnalyzerException(ErrorCode.API_004, "이 분석 회차에 없는 항목이 있습니다. 다시 조회해 확인하세요");
        }
        return l;
    }

    private List<Target> read(Kind k, long runId, List<Long> ids, String more) {
        return jdbc.query("SELECT " + k.id + ", REVIEW_STATUS, REVIEWED_BY, " + k.key + " FROM " + k.table + " WHERE RUN_ID = :r AND " + k.id + " IN (:ids)" + more,
                new MapSqlParameterSource("r", runId).addValue("ids", ids), (rs, i) -> new Target(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)));
    }

    private void update(Kind k, List<Long> ids, String set, MapSqlParameterSource p) {
        for (int i = 0; i < ids.size(); i += 1000) {
            jdbc.update("UPDATE " + k.table + " SET " + set + " WHERE " + k.id + " IN (:ids)", p.addValue("ids", ids.subList(i, Math.min(ids.size(), i + 1000))));
        }
    }

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
