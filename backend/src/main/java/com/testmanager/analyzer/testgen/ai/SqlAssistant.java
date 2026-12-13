package com.testmanager.analyzer.testgen.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.ai.grounding.SecretMasker;
import com.testmanager.analyzer.testgen.ai.TestGenPrompts.Pass;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.data.PiiGuard;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.QueryPlanner;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.sql.SqlGuard;

/**
 * T3 (step4 9.5): a verify SELECT for a verify point whose DML the rules could not read. The answer
 * must pass SqlGuard, read only the step's tables and take its binds from schema paths or literals
 * (G-E6); otherwise no query is made (W4). Accepted queries are SQL_SOURCE=AI, MEDIUM.
 */
public final class SqlAssistant {

    private SqlAssistant() {
    }

    /** Fills {@code p.reflected / p.notReflected} when the LLM answer is valid; returns a warning otherwise. */
    public static String assist(TestGenAi ai, TestGenFacts f, ParamSchema schema, QueryPlanner.Point p, int maxRows,
                                Map<String, Object> rawOut) {
        TestGenFacts.Step s = p.step;
        TestGenFacts.Sql sql = f.getSqls().get(s.sqlKey());
        Set<String> tables = new LinkedHashSet<>();
        if (s.tables() != null) {
            s.tables().forEach(t -> tables.add(t.toUpperCase(Locale.ROOT)));
        }
        if (p.structure != null && p.structure.table() != null) {
            tables.add(p.structure.table().toUpperCase(Locale.ROOT));
        }
        if (tables.isEmpty()) {
            return "W4:S" + s.stepSeq() + " 대상 테이블을 알 수 없어 AI 보조 불가";
        }
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("step", Map.of("id", "S" + s.stepSeq(), "label", s.label(), "note", s.verifyNote() == null ? "" : s.verifyNote()));
        String text = PiiGuard.mask(SecretMasker.mask(sql.staticSql()).text());
        facts.put("sql", Map.of("id", "Q1", "type", sql.stmtType() == null ? "" : sql.stmtType(),
                "text", text.length() > 4000 ? text.substring(0, 4000) : text));
        facts.put("tables", new ArrayList<>(tables));
        List<Map<String, Object>> params = new ArrayList<>();
        schema.nodes().forEach(n -> params.add(Map.of("id", n.id(), "path", n.path())));
        facts.put("params", params);
        List<Map<String, Object>> cols = new ArrayList<>();
        for (String t : tables) {
            for (TestGenFacts.ColumnMeta c : f.getColumnMeta().getOrDefault(t, List.of())) {
                if (cols.size() < 80) {
                    cols.add(Map.of("table", t, "column", c.column(), "pk", c.pkPosition() != null));
                }
            }
        }
        if (!cols.isEmpty()) {
            facts.put("columns", cols);
        }
        Set<String> ids = new LinkedHashSet<>(List.of("S" + s.stepSeq(), "Q1"));
        schema.nodes().forEach(n -> ids.add(n.id()));
        TestGenAi.Outcome o = ai.call(Pass.T3, facts, null, a -> check(a, ids, tables, schema, maxRows));
        if (!o.ok()) {
            return "AI_OFF".equals(o.error()) ? null : "W4:S" + s.stepSeq() + " AI 보조 SQL 실패(" + o.error() + ") — 검증 쿼리 수동 작성 필요";
        }
        if (rawOut != null) {
            rawOut.put("S" + s.stepSeq(), o.answer());
        }
        Map<String, Object> a = o.answer();
        Map<String, Object> binds = binds(a, schema);
        SqlGuard.Result g = SqlGuard.check(String.valueOf(a.get("sql")), tables, binds.keySet(), maxRows);
        Spec.Query q = new Spec.Query();
        q.setVerifyKind("SQL");
        q.setTargetTable(String.valueOf(a.get("table")).toUpperCase(Locale.ROOT));
        q.setVerifySql(g.sql());
        q.setBind(binds);
        q.setExpectedResult(a.get("expectedText") == null ? q.getTargetTable() + " 처리 결과 확인" : String.valueOf(a.get("expectedText")));
        @SuppressWarnings("unchecked")
        Map<String, Object> exp = a.get("expected") instanceof Map<?, ?> m ? new LinkedHashMap<>((Map<String, Object>) m) : new LinkedHashMap<>();
        q.setExpected(exp);
        q.setSqlKey(s.sqlKey());
        q.setDmlType(p.structure == null ? sql.stmtType() : p.structure.dmlType());
        q.setSqlSource("AI");
        q.setConfidence("MEDIUM");
        q.setGuardStatus(g.status());
        List<Map<String, Object>> v = new ArrayList<>();
        g.violations().forEach(x -> v.add(Map.of("code", x.code(), "message", x.message())));
        q.setGuard(v);
        Map<String, Object> origin = new LinkedHashMap<>();
        origin.put("verifySql", g.sql());
        origin.put("parseStatus", p.structure == null ? null : p.structure.status());
        origin.put("stepPathHash", s.stepPathHash());
        origin.put("review", "AI 보조 SQL — 검토 필요");
        q.setOrigin(origin);
        p.reflected = q;
        Spec.Query nr = new Spec.Query();
        nr.setVerifyKind("SQL");
        nr.setTargetTable(q.getTargetTable());
        nr.setVerifySql(q.getVerifySql());
        nr.setBind(new LinkedHashMap<>(binds));
        nr.setExpectedResult(q.getTargetTable() + "에 데이터가 반영되지 않는다(조건 일치 0건).");
        nr.setExpected(new LinkedHashMap<>(Map.of("rowCount", Map.of("op", "=", "value", 0))));
        nr.setSqlKey(q.getSqlKey());
        nr.setDmlType(q.getDmlType());
        nr.setSqlSource("AI");
        nr.setConfidence("MEDIUM");
        nr.setGuardStatus(q.getGuardStatus());
        nr.setGuard(new ArrayList<>(v));
        nr.setOrigin(new LinkedHashMap<>(origin));
        p.notReflected = nr;
        p.warning = null;
        return null;
    }

    static List<String> check(Map<String, Object> a, Set<String> ids, Set<String> tables, ParamSchema schema, int maxRows) {
        List<String> p = new ArrayList<>();
        List<String> ev = CaseRefiner.strings(a.get("evidence"));
        if (ev.isEmpty() || !ids.containsAll(ev)) {
            p.add("evidence ID 오류");
        }
        String table = String.valueOf(a.get("table")).toUpperCase(Locale.ROOT);
        if (!tables.contains(table)) {
            p.add("table이 단계 테이블 목록에 없음: " + table);
        }
        if (!(a.get("binds") instanceof Map<?, ?> b)) {
            p.add("binds가 객체가 아님");
            return p;
        }
        for (Map.Entry<?, ?> e : b.entrySet()) {
            if (!(e.getValue() instanceof Map<?, ?> src)) {
                p.add("바인드 " + e.getKey() + " 원천 형식 오류");
            } else if (src.get("param") != null) {
                if (resolve(schema, String.valueOf(src.get("param"))) == null) {
                    p.add("바인드 " + e.getKey() + " 원천이 파라미터 경로가 아님: " + src.get("param"));
                }
            } else if (!src.containsKey("literal")) {
                p.add("바인드 " + e.getKey() + " 원천 없음");
            }
        }
        if (p.isEmpty()) {
            SqlGuard.Result g = SqlGuard.check(String.valueOf(a.get("sql")), tables, binds(a, schema).keySet(), maxRows);
            if (!g.ok()) {
                g.violations().forEach(v -> p.add("SqlGuard " + v.code() + ": " + v.message()));
            }
            if (!String.valueOf(a.get("sql")).toUpperCase(Locale.ROOT).contains("WHERE")) {
                p.add("키 조건(WHERE) 없음");
            }
        }
        return p;
    }

    private static Map<String, Object> binds(Map<String, Object> a, ParamSchema schema) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (a.get("binds") instanceof Map<?, ?> b) {
            for (Map.Entry<?, ?> e : b.entrySet()) {
                if (e.getValue() instanceof Map<?, ?> src) {
                    Map<String, Object> v = new LinkedHashMap<>();
                    if (src.get("param") != null) {
                        String path = resolve(schema, String.valueOf(src.get("param")));
                        v.put("param", path != null ? path : String.valueOf(src.get("param")));
                    } else {
                        v.put("literal", src.get("literal"));
                    }
                    out.put(String.valueOf(e.getKey()), v);
                }
            }
        }
        return out;
    }

    private static String resolve(ParamSchema schema, String ref) {
        ParamSchema.Node byId = schema.byId(ref);
        return byId != null ? byId.path() : schema.resolve(ref);
    }
}
