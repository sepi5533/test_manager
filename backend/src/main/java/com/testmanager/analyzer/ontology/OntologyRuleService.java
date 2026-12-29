package com.testmanager.analyzer.ontology;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.impact.ImpactService;

/**
 * Versions of the rules (docs/ontology 07, 6.5; ACT-10): draft → preview → review (business rules) → approval by somebody else → in force;
 * back to the version before when it goes wrong. Only the values the code reads from here can change (managed); the other rows register the
 * rules that live in the code.
 */
@Service
public class OntologyRuleService {

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyActions actions;
    private final RulePolicy policy;
    private final ImpactService impact;

    public OntologyRuleService(DataSource dataSource, OntologyActions actions, RulePolicy policy, ImpactService impact) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
        this.policy = policy;
        this.impact = impact;
    }

    private static final String COLUMNS = "SELECT RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, BASE_VERSION, CHANGE_REASON, JSON_SERIALIZE(PREVIEW_JSON RETURNING CLOB) AS PREVIEW, PROPOSED_BY,"
            + " TO_CHAR(PROPOSED_AT, 'YYYY-MM-DD HH24:MI:SS') AS PROPOSED_AT, REVIEWED_BY, REVIEW_NOTE, APPROVED_BY, TO_CHAR(APPROVED_AT, 'YYYY-MM-DD HH24:MI:SS') AS APPROVED_AT, APPROVAL_NOTE,"
            + " TO_CHAR(ACTIVATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS ACTIVATED_AT FROM ONT_RULE_VERSION ";

    /** Without a rule: what is in force and the drafts. With one: all its versions. */
    public List<Map<String, Object>> rules(String ruleId) {
        List<Map<String, Object>> l = jdbc.query(COLUMNS + (ruleId == null ? "WHERE STATUS IN ('ACTIVE', 'DRAFT') " : "WHERE RULE_ID = :r ")
                + "ORDER BY RULE_ID, TO_NUMBER(REGEXP_SUBSTR(VERSION, '[0-9]+', 1, 1)), TO_NUMBER(REGEXP_SUBSTR(VERSION, '[0-9]+', 1, 2)), TO_NUMBER(REGEXP_SUBSTR(VERSION, '[0-9]+', 1, 3))",
                new MapSqlParameterSource().addValue("r", ruleId, Types.VARCHAR), (rs, i) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ruleId", rs.getString("RULE_ID"));
            m.put("version", rs.getString("VERSION"));
            m.put("layer", rs.getString("LAYER"));
            m.put("status", rs.getString("STATUS"));
            m.put("definition", JsonUtil.toMap(rs.getString("DEFINITION_JSON")));
            m.put("baseVersion", rs.getString("BASE_VERSION"));
            m.put("changeReason", rs.getString("CHANGE_REASON"));
            m.put("proposedBy", rs.getString("PROPOSED_BY"));
            m.put("proposedAt", rs.getString("PROPOSED_AT"));
            m.put("reviewedBy", rs.getString("REVIEWED_BY"));
            m.put("reviewNote", rs.getString("REVIEW_NOTE"));
            m.put("approvedBy", rs.getString("APPROVED_BY"));
            m.put("approvedAt", rs.getString("APPROVED_AT"));
            m.put("approvalNote", rs.getString("APPROVAL_NOTE"));
            m.put("activatedAt", rs.getString("ACTIVATED_AT"));
            String p = rs.getString("PREVIEW");
            m.put("preview", p == null ? null : JsonUtil.toMap(p));
            return m;
        });
        if (ruleId != null && l.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_004, "등록되지 않은 규칙: " + ruleId);
        }
        return l;
    }

    public List<Map<String, Object>> history(int limit) {
        return actions.history(null, limit);
    }

    /** A draft with a new value of a managed policy. */
    public Map<String, Object> propose(String ruleId, BigDecimal value, String reason, String requestId, String user) {
        return run("PROPOSE", ruleId, null, user, requestId, reason, row("value", value), () -> {
            List<Map<String, Object>> all = rules(ruleId);
            Map<String, Object> cur = one(all, "ACTIVE");
            Map<String, Object> def = definition(cur);
            String no = invalid(def, value);
            if (no != null) {
                throw new AnalyzerException(ErrorCode.API_001, ruleId + ": " + no);
            }
            if (one(all, "DRAFT") != null) {
                throw new AnalyzerException(ErrorCode.ONT_002, "이미 초안이 있습니다: " + ruleId + " " + one(all, "DRAFT").get("version"));
            }
            String version = next(all.stream().map(m -> (String) m.get("version")).toList());
            def.put("value", value);
            jdbc.update("INSERT INTO ONT_RULE_VERSION (RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, BASE_VERSION, CHANGE_REASON, PROPOSED_BY) VALUES (:r, :v, :l, :d, 'DRAFT', :b, :why, :u)",
                    new MapSqlParameterSource("r", ruleId).addValue("v", version).addValue("l", cur.get("layer")).addValue("d", JsonUtil.toJson(def)).addValue("b", cur.get("version")).addValue("why", reason)
                            .addValue("u", user.strip()));
            return row("ruleId", ruleId, "version", version, "status", "DRAFT", "baseVersion", cur.get("version"));
        });
    }

    /** What the draft would change in the impact of an analyzed RUN (the latest one with changes when omitted). Reads only; the result is kept with the draft. */
    public Map<String, Object> preview(String ruleId, String version, Long runId) {
        Map<String, Object> d = draft(rules(ruleId), version);
        RulePolicy.Active now = policy.active();
        Long run = runId != null ? runId : jdbc.queryForObject("SELECT MAX(RUN_ID) FROM TB_CHG_RUN WHERE STATUS = 'DONE' AND IMPACT_STATUS = 'DONE'", Map.of(), Long.class);
        if (run == null) {
            throw new AnalyzerException(ErrorCode.API_004, "변경이 있는 분석 RUN이 없어 미리보기를 만들 수 없습니다");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", run);
        out.put("policies", now.policies());
        out.putAll(impact.compare(run, now.settings(), now.with(ruleId, ((Number) definition(d).get("value")).doubleValue())));
        int n = jdbc.update("UPDATE ONT_RULE_VERSION SET PREVIEW_JSON = :p WHERE RULE_ID = :r AND VERSION = :v AND STATUS = 'DRAFT'",
                new MapSqlParameterSource("r", ruleId).addValue("v", version).addValue("p", JsonUtil.toJson(out), Types.CLOB));
        if (n == 0) {
            throw new AnalyzerException(ErrorCode.ONT_002, "그 사이에 초안이 처리되었습니다. 다시 조회하세요");
        }
        return out;
    }

    /** The review of the business; required before approval when the rule is one of theirs. */
    public Map<String, Object> review(String ruleId, String version, String note, String requestId, String user) {
        return run("REVIEW", ruleId, version, user, requestId, note, Map.of(), () -> {
            actions.requireDecisions();
            Map<String, Object> d = draft(rules(ruleId), version);
            if (same(user, d.get("proposedBy"))) {
                throw new AnalyzerException(ErrorCode.ONT_003, "자기가 제안한 버전은 스스로 검토할 수 없습니다");
            }
            jdbc.update("UPDATE ONT_RULE_VERSION SET REVIEWED_BY = :u, REVIEWED_AT = SYSTIMESTAMP, REVIEW_NOTE = :n WHERE RULE_ID = :r AND VERSION = :v", at(ruleId, version, user).addValue("n", note));
            return row("ruleId", ruleId, "version", version, "status", "DRAFT", "reviewedBy", user);
        });
    }

    /** Puts the draft in force, or denies it. */
    public Map<String, Object> approve(String ruleId, String version, boolean approve, String note, String requestId, String user) {
        return run(approve ? "APPROVE" : "DENY", ruleId, version, user, requestId, note, row("approve", approve), () -> {
            actions.requireDecisions();
            List<Map<String, Object>> all = rules(ruleId);
            Map<String, Object> d = draft(all, version);
            if (approve) {
                if (same(user, d.get("proposedBy"))) {
                    throw new AnalyzerException(ErrorCode.ONT_003, "자기가 제안한 버전은 스스로 승인할 수 없습니다");
                }
                Object seen = d.get("preview") instanceof Map<?, ?> p ? p.get("policies") : null;
                String no = notReady(Boolean.TRUE.equals(definition(d).get("business")), d.get("reviewedBy") != null, seen, policy.active().policies());
                if (no != null) {
                    throw new AnalyzerException(ErrorCode.ONT_002, no);
                }
                jdbc.update("UPDATE ONT_RULE_VERSION SET STATUS = 'RETIRED' WHERE RULE_ID = :r AND STATUS = 'ACTIVE'", at(ruleId, version, user));
            }
            jdbc.update("UPDATE ONT_RULE_VERSION SET STATUS = :st, APPROVED_BY = :u, APPROVED_AT = SYSTIMESTAMP, APPROVAL_NOTE = :n" + (approve ? ", ACTIVATED_AT = SYSTIMESTAMP" : "")
                    + " WHERE RULE_ID = :r AND VERSION = :v", at(ruleId, version, user).addValue("st", approve ? "ACTIVE" : "DENIED").addValue("n", note));
            return row("ruleId", ruleId, "version", version, "status", approve ? "ACTIVE" : "DENIED", "approvedBy", approve ? user : null, "message",
                    approve ? "다음 영향 계산부터 적용됩니다. 저장된 지난 판정은 바뀌지 않습니다" : null);
        });
    }

    /** Back to the version the one in force was made from; it was approved before, so this takes one person. */
    public Map<String, Object> revert(String ruleId, String reason, String requestId, String user) {
        return run("REVERT", ruleId, null, user, requestId, reason, Map.of(), () -> {
            actions.requireDecisions();
            Map<String, Object> cur = one(rules(ruleId), "ACTIVE");
            String to = (String) cur.get("baseVersion");
            if (definition(cur).get("document") != null) {
                throw new AnalyzerException(ErrorCode.ONT_002, "리스크 기준표 문서에서 온 값입니다. 문서를 고쳐 저장하면 자동으로 반영됩니다: " + definition(cur).get("document"));
            }
            if (to == null) {
                throw new AnalyzerException(ErrorCode.ONT_002, "처음 버전이라 되돌릴 버전이 없습니다: " + ruleId);
            }
            jdbc.update("UPDATE ONT_RULE_VERSION SET STATUS = 'RETIRED' WHERE RULE_ID = :r AND STATUS = 'ACTIVE'", at(ruleId, to, user));
            jdbc.update("UPDATE ONT_RULE_VERSION SET STATUS = 'ACTIVE', ACTIVATED_AT = SYSTIMESTAMP WHERE RULE_ID = :r AND VERSION = :v", at(ruleId, to, user));
            return row("ruleId", ruleId, "version", to, "status", "ACTIVE", "retired", cur.get("version"));
        });
    }

    // ------------------------------------------------------------------ rules of the rules

    /** Why the value cannot be proposed, null when it can. */
    static String invalid(Map<String, Object> def, BigDecimal value) {
        if (!Boolean.TRUE.equals(def.get("managed"))) {
            return "코드에 있는 규칙이라 여기서 바꿀 수 없습니다 (" + def.get("implementedBy") + ")";
        }
        BigDecimal min = new BigDecimal(String.valueOf(def.get("min")));
        BigDecimal max = new BigDecimal(String.valueOf(def.get("max")));
        BigDecimal now = new BigDecimal(String.valueOf(def.get("value")));
        if (value == null || value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            return "값은 " + min.toPlainString() + "부터 " + max.toPlainString() + "까지입니다";
        }
        if (max.compareTo(BigDecimal.ONE) > 0 && value.stripTrailingZeros().scale() > 0) {
            return "정수여야 합니다";
        }
        return value.compareTo(now) == 0 ? "현재 값과 같습니다" : null;
    }

    /** Why a draft cannot be approved yet, null when it can. seen: the policies in force at its preview. */
    static String notReady(boolean business, boolean reviewed, Object seen, Map<String, Object> now) {
        if (seen == null) {
            return "미리보기로 적용 전후의 차이를 먼저 확인하세요";
        }
        if (!Objects.equals(JsonUtil.parse(JsonUtil.toJson(seen)), JsonUtil.parse(JsonUtil.toJson(now)))) {
            return "미리보기 뒤에 다른 정책이 바뀌었습니다. 미리보기를 다시 만드세요";
        }
        return business && !reviewed ? "업무 기준은 업무 담당의 검토가 먼저 필요합니다" : null;
    }

    /** The next minor version after the highest one. */
    static String next(List<String> versions) {
        int major = 1;
        int minor = 0;
        for (String v : versions) {
            String[] n = v.split("\\.");
            int a = Integer.parseInt(n[0]);
            int b = Integer.parseInt(n[1]);
            if (a > major || a == major && b > minor) {
                major = a;
                minor = b;
            }
        }
        return major + "." + (minor + 1) + ".0";
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Object> run(String operation, String ruleId, String version, String user, String requestId, String reason, Map<String, Object> more,
                                    java.util.function.Supplier<Map<String, Object>> body) {
        Map<String, Object> input = row("ruleId", ruleId, "version", version, "reason", reason);
        input.putAll(more);
        return actions.run(new OntologyActions.Request("ACT-10", operation, null, user, requestId, List.of("rule:" + ruleId + (version == null ? "" : "@" + version)), input, reason), body);
    }

    private static MapSqlParameterSource at(String ruleId, String version, String user) {
        return new MapSqlParameterSource("r", ruleId).addValue("v", version).addValue("u", user.strip());
    }

    private static boolean same(String user, Object other) {
        return user.strip().equalsIgnoreCase(String.valueOf(other).strip());
    }

    private static Map<String, Object> one(List<Map<String, Object>> all, String status) {
        return all.stream().filter(m -> status.equals(m.get("status"))).findFirst().orElse(null);
    }

    private static Map<String, Object> draft(List<Map<String, Object>> all, String version) {
        Map<String, Object> d = one(all, "DRAFT");
        if (d == null || !d.get("version").equals(version)) {
            throw new AnalyzerException(ErrorCode.ONT_002, "초안 상태의 버전이 아닙니다: " + version);
        }
        return d;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> definition(Map<String, Object> rule) {
        return (Map<String, Object>) rule.get("definition");
    }

    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
