package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.sql.DmlStructure;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;
import com.testmanager.analyzer.testgen.sql.SqlGuard;
import com.testmanager.analyzer.testgen.sql.SqlPrep;
import com.testmanager.analyzer.testgen.sql.VerifySqlSynthesizer;

/**
 * Verify points and their queries (step4 9.1–9.8). For every verify point step the plan holds the
 * query of a reflected case and of a not-reflected case; steps whose DML could not be read are listed
 * for T3. Built once per flow and copied into every case.
 */
public final class QueryPlanner {

    /** Plan of one verify point step. */
    public static final class Point {
        public final TestGenFacts.Step step;
        /** SQL / EXT_IF / SELECT / NONE */
        public final String kind;
        public DmlStructure structure;
        public Spec.Query reflected;
        public Spec.Query notReflected;
        public String warning;

        Point(TestGenFacts.Step step, String kind) {
            this.step = step;
            this.kind = kind;
        }

        /** DML that the rules could not turn into a query: candidate for T3. */
        public boolean needsAssist() {
            return "SQL".equals(kind) && reflected == null;
        }
    }

    /** All verify points of a flow. */
    public record Plan(List<Point> points, List<String> warnings) {
        public List<Integer> stepSeqs() {
            return points.stream().map(p -> p.step.stepSeq()).toList();
        }

        public Point point(int stepSeq) {
            return points.stream().filter(p -> p.step.stepSeq() == stepSeq).findFirst().orElse(null);
        }
    }

    private QueryPlanner() {
    }

    public static Plan plan(TestGenFacts f, ParamSchema schema, List<Pattern> auditColumns, int maxRows, DmlStructureParser parser) {
        List<String> warnings = new ArrayList<>();
        List<TestGenFacts.Step> verify = f.getSteps().stream().filter(TestGenFacts.Step::verifyPoint).toList();
        if (verify.isEmpty()) {
            verify = f.getSteps().stream().filter(s -> s.dml() || s.external() && s.callDepth() <= 3).toList();
            if (!verify.isEmpty()) {
                warnings.add("W2:확정 흐름에 검증 포인트가 지정되지 않아 DML·대외 연계 단계를 검증 대상으로 사용");
            }
        }
        Set<String> responseFields = responseFields(f);
        List<Point> points = new ArrayList<>();
        for (TestGenFacts.Step s : verify) {
            if (s.external()) {
                Point p = new Point(s, "EXT_IF");
                p.reflected = extQuery(s, true);
                p.notReflected = extQuery(s, false);
                points.add(p);
                continue;
            }
            TestGenFacts.Sql sql = s.sqlKey() == null ? null : f.getSqls().get(s.sqlKey());
            if (sql == null || sql.staticSql() == null) {
                Point p = new Point(s, "NONE");
                p.warning = "W2:검증 포인트 S" + s.stepSeq() + "(" + s.label() + ")에 SQL이 없어 검증 쿼리를 만들 수 없음";
                warnings.add(p.warning);
                points.add(p);
                continue;
            }
            String type = sql.stmtType() == null ? "" : sql.stmtType().toUpperCase(Locale.ROOT);
            if ("SELECT".equals(type)) {
                Point p = new Point(s, "SELECT");
                p.reflected = selectQuery(s, sql, schema, maxRows);
                p.notReflected = p.reflected;
                if (p.reflected.getGuardStatus().equals("REJECTED")) {
                    p.warning = "W4:S" + s.stepSeq() + " 조회 확인 쿼리가 안전 검사를 통과하지 못함 — 수동 보완";
                    warnings.add(p.warning);
                }
                points.add(p);
                continue;
            }
            Point p = new Point(s, "SQL");
            p.structure = parser.parse(sql.staticSql());
            if (sql.hasDollar()) {
                warnings.add("W4:S" + s.stepSeq() + " SQL에 ${} 치환식이 있어 해당 컬럼은 검증에서 제외");
            }
            String table = p.structure.table() != null ? p.structure.table() : s.tables() == null || s.tables().isEmpty() ? null : s.tables().get(0);
            Set<String> pk = pkColumns(f, table);
            for (boolean reflected : new boolean[] {true, false}) {
                VerifySqlSynthesizer.Options o = new VerifySqlSynthesizer.Options(reflected, pk, auditColumns, responseFields,
                        schema::resolve, maxRows);
                VerifySqlSynthesizer.Query q = VerifySqlSynthesizer.synthesize(p.structure, o);
                if (!q.built()) {
                    if (reflected) {
                        p.warning = "W4:S" + s.stepSeq() + " " + q.warning();
                        warnings.add(p.warning);
                    }
                    continue;
                }
                Spec.Query sq = toQuery(q, s, sql, p.structure);
                if (reflected) {
                    p.reflected = sq;
                } else {
                    p.notReflected = sq;
                }
                if (reflected && q.warning() != null) {
                    warnings.add("W4:S" + s.stepSeq() + " " + q.warning());
                }
            }
            if (sql.dynamic()) {
                List<Object> unresolved = new ArrayList<>();
                if (p.reflected != null && p.reflected.getBind() != null) {
                    p.reflected.getBind().values().stream()
                            .filter(v -> v instanceof Map<?, ?> m && Boolean.TRUE.equals(m.get("unresolved"))).forEach(unresolved::add);
                }
                if (!unresolved.isEmpty()) {
                    warnings.add("W4:S" + s.stepSeq() + " 동적 SQL 바인드 일부가 입력 파라미터와 연결되지 않음");
                }
            }
            points.add(p);
        }
        return new Plan(points, warnings);
    }

    static Spec.Query toQuery(VerifySqlSynthesizer.Query q, TestGenFacts.Step s, TestGenFacts.Sql sql, DmlStructure d) {
        Spec.Query r = new Spec.Query();
        r.setVerifyKind("SQL");
        r.setTargetTable(q.table());
        r.setVerifySql(q.sql());
        r.setBind(new LinkedHashMap<>(q.binds()));
        r.setExpectedResult(q.expectedResult());
        r.setExpected(new LinkedHashMap<>(q.expected()));
        r.setSqlKey(sql.sqlKey());
        r.setDmlType(d.dmlType());
        r.setSqlSource("RULE");
        r.setConfidence(q.confidence());
        r.setGuardStatus(q.guard() == null ? "REJECTED" : q.guard().status());
        r.setGuard(violations(q.guard()));
        Map<String, Object> origin = new LinkedHashMap<>();
        origin.put("verifySql", q.sql());
        origin.put("parser", d.parser());
        origin.put("parseStatus", d.status());
        origin.put("stepPathHash", s.stepPathHash());
        if (q.warning() != null) {
            origin.put("warning", q.warning());
        }
        if (q.capture() != null && !q.capture().isEmpty()) {
            origin.put("capture", q.capture());
        }
        r.setOrigin(origin);
        return r;
    }

    static List<Map<String, Object>> violations(SqlGuard.Result g) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (g == null) {
            out.add(Map.of("code", "NONE", "message", "안전 검사 결과 없음"));
            return out;
        }
        for (SqlGuard.Violation v : g.violations()) {
            out.add(Map.of("code", v.code(), "message", v.message()));
        }
        return out;
    }

    /** 9.8: EXT_IF row of an external step. */
    static Spec.Query extQuery(TestGenFacts.Step s, boolean reflected) {
        Spec.Query q = new Spec.Query();
        q.setVerifyKind("EXT_IF");
        String target = s.className() == null ? "대외 시스템" : s.className().replaceAll("^.*\\.", "");
        String call = target + "." + s.methodName();
        q.setExpectedResult(reflected ? target + "로 " + s.label() + " 요청 전송, 응답 코드 정상 (" + call + ")"
                : target + " 연계 오류 시 처리 취소 확인 (" + call + ")");
        Map<String, Object> exp = new LinkedHashMap<>();
        Map<String, Object> req = new LinkedHashMap<>();
        req.put("kind", s.callKind() != null ? s.callKind() : s.stepType());
        req.put("call", call);
        exp.put("request", req);
        exp.put("response", reflected ? Map.of("status", 200) : Map.of("simulate", "ERROR"));
        q.setExpected(exp);
        q.setSqlSource("RULE");
        q.setConfidence("MEDIUM");
        q.setGuardStatus("OK");
        q.setGuard(new ArrayList<>());
        q.setOrigin(new LinkedHashMap<>(Map.of("stepPathHash", s.stepPathHash() == null ? "" : s.stepPathHash())));
        return q;
    }

    /** 9.1: a SELECT verify point – the original query with input binds, expected: rows exist. */
    static Spec.Query selectQuery(TestGenFacts.Step s, TestGenFacts.Sql sql, ParamSchema schema, int maxRows) {
        SqlPrep prep = SqlPrep.of(sql.staticSql());
        Map<String, Object> bind = new LinkedHashMap<>();
        prep.binds().forEach((name, path) -> {
            String p = schema.resolve(path);
            Map<String, Object> src = new LinkedHashMap<>();
            src.put("param", p != null ? p : path);
            if (p == null) {
                src.put("unresolved", true);
            }
            bind.put(name, src);
        });
        Set<String> allowed = new LinkedHashSet<>();
        if (s.tables() != null) {
            s.tables().forEach(t -> allowed.add(t.toUpperCase(Locale.ROOT)));
        }
        SqlGuard.Result g = SqlGuard.check(prep.sql(), allowed, bind.keySet(), maxRows);
        Spec.Query q = new Spec.Query();
        q.setVerifyKind("SQL");
        q.setTargetTable(s.tables() == null || s.tables().isEmpty() ? null : s.tables().get(0));
        q.setVerifySql(g.sql());
        q.setBind(bind);
        q.setExpectedResult("조회 결과가 1건 이상 존재한다.");
        q.setExpected(new LinkedHashMap<>(Map.of("rowCount", Map.of("op", ">=", "value", 1))));
        q.setSqlKey(sql.sqlKey());
        q.setDmlType("SELECT");
        q.setSqlSource("RULE");
        q.setConfidence("MEDIUM");
        q.setGuardStatus(g.status());
        q.setGuard(violations(g));
        q.setOrigin(new LinkedHashMap<>(Map.of("verifySql", g.sql() == null ? "" : g.sql(),
                "stepPathHash", s.stepPathHash() == null ? "" : s.stepPathHash())));
        return q;
    }

    static Set<String> pkColumns(TestGenFacts f, String table) {
        Set<String> pk = new LinkedHashSet<>();
        if (table == null) {
            return pk;
        }
        String t = table.toUpperCase(Locale.ROOT);
        t = t.contains(".") ? t.substring(t.lastIndexOf('.') + 1) : t;
        for (TestGenFacts.ColumnMeta c : f.getColumnMeta().getOrDefault(t, List.of())) {
            if (c.pkPosition() != null) {
                pk.add(c.column().toUpperCase(Locale.ROOT));
            }
        }
        return pk;
    }

    /** Field names of the entry return type (for capture of generated keys from the response). */
    static Set<String> responseFields(TestGenFacts f) {
        Set<String> out = new LinkedHashSet<>();
        String rt = f.getReturnType();
        if (rt == null) {
            return out;
        }
        for (Map.Entry<String, List<TestGenFacts.Field>> e : f.getTypeFields().entrySet()) {
            String simple = e.getKey().contains(".") ? e.getKey().substring(e.getKey().lastIndexOf('.') + 1) : e.getKey();
            if (rt.equals(e.getKey()) || rt.replaceAll("<.*$", "").endsWith(simple) || rt.contains("<" + simple + ">")) {
                e.getValue().forEach(fl -> out.add(fl.key()));
            }
        }
        return out;
    }
}
