package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.data.SqlConstraints;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;

/**
 * Why a scenario got the TCs it got: each candidate rule of {@link CaseCandidateDeriver} with what it found in the
 * facts, how many TCs it could give and how many were made (the max per scenario cuts the rest). Stored in the
 * scenario origin (caseRules) and shown as the "TC 생성 근거" panel.
 */
public final class CaseRuleReport {

    private CaseRuleReport() {
    }

    /**
     * @param requiredBefore required parameters before the SQL constraints (annotations, screen marks)
     * @param possible       candidates without the max (every rule's full output)
     * @param made           candidates the scenario's TCs were made from
     */
    public static Map<String, Object> build(ParamSchema schema, List<BranchHint> hints, int requiredBefore, SqlConstraints.Result sql,
                                            List<Candidate> possible, List<Candidate> made, int maxCases) {
        Map<String, Integer> possibleByRule = new HashMap<>();
        for (Candidate c : possible) {
            possibleByRule.merge(rule(c), 1, Integer::sum);
        }
        Map<String, Integer> madeByType = new HashMap<>();
        made.forEach(c -> madeByType.merge(rule(c), 1, Integer::sum));
        List<Map<String, Object>> rows = new ArrayList<>();

        rows.add(row("NORMAL", "정상", possibleByRule.getOrDefault("NORMAL", 0), madeByType.getOrDefault("NORMAL", 0),
                "항상 1건 (필수 입력값을 모두 정상으로 입력)"));

        Map<String, Set<String>> values = new LinkedHashMap<>();
        int valueHints = 0;
        for (BranchHint h : hints) {
            if (h.branchValue()) {
                values.computeIfAbsent(h.path(), k -> new HashSet<>()).add(h.value());
                valueHints++;
            }
        }
        long multi = values.values().stream().filter(v -> v.size() >= 2).count();
        long refused = hints.stream().filter(h -> "REJECTED".equals(h.kind())).count()
                + hints.stream().filter(h -> "ALLOWED".equals(h.kind())).map(BranchHint::path).distinct().count();
        rows.add(row("ALTERNATE", "대체 흐름", possibleByRule.getOrDefault("ALTERNATE", 0), madeByType.getOrDefault("ALTERNATE", 0),
                "분기 " + hints.size() + "개 중 값 비교(=) " + valueHints + "개, 같은 파라미터를 2개 이상 값으로 비교 " + multi + "개, 1개 값으로 비교 "
                        + (values.size() - multi) + "개" + (values.isEmpty() ? " — 대부분 != null 같은 조건이라 해당 없음" : "")));

        long required = schema.nodes().stream().filter(ParamSchema.Node::required).count();
        StringBuilder rq = new StringBuilder("파라미터 " + schema.nodes().size() + "개 중 필수 " + required + "개");
        rq.append(" (검증 어노테이션·화면 필수 표시 ").append(requiredBefore);
        if (sql != null) {
            rq.append(", 변경 SQL 조건 키 +").append(sql.requiredByKey()).append(", NOT NULL 컬럼 +").append(sql.requiredByNotNull());
        }
        rq.append(')');
        if (required == 0) {
            rq.append(" — 필수 근거 없음");
        }
        rows.add(row("REQUIRED", "예외: 필수값 누락", possibleByRule.getOrDefault("REQUIRED", 0), madeByType.getOrDefault("REQUIRED", 0),
                rq.toString()));

        long thresholds = hints.stream().filter(h -> "THRESHOLD".equals(h.kind())).count();
        long patterns = schema.nodes().stream().filter(n -> n.pattern() != null).count();
        rows.add(row("INPUT_RULE", "예외: 범위·형식", possibleByRule.getOrDefault("INPUT_RULE", 0), madeByType.getOrDefault("INPUT_RULE", 0),
                "범위 비교 후 예외 " + thresholds + "개, 허용값·금지값 검사 " + refused + "개, 형식(pattern) 파라미터 " + patterns + "개"));

        long ext = hints.stream().filter(h -> "EXTERNAL".equals(h.kind())).count();
        long val = hints.stream().filter(h -> "VALIDATOR".equals(h.kind())).count();
        rows.add(row("PROCESS", "예외: 검증·연계 실패", possibleByRule.getOrDefault("PROCESS", 0), madeByType.getOrDefault("PROCESS", 0),
                "대외 연계 단계 " + ext + "개, 업무 검증 단계 " + val + "개"));

        int integrityPossible = possibleByRule.getOrDefault("INTEGRITY", 0);
        if (integrityPossible > 0) {
            rows.add(row("INTEGRITY", "예외: 대상 없음·이미 처리·중복·권한", integrityPossible, madeByType.getOrDefault("INTEGRITY", 0),
                    "수정·삭제 키 조건, 처리 상태 컬럼, 등록 단계, 권한 확인 단계에서 도출"));
        }

        long lengths = schema.nodes().stream().filter(n -> n.maxLength() != null && n.maxLength() > 1 && n.pattern() == null).count();
        long maxima = schema.nodes().stream().filter(n -> n.maximum() != null).count();
        StringBuilder bd = new StringBuilder("최대 길이 있는 파라미터 " + lengths + "개, 최대값 " + maxima + "개, 경계 비교 " + thresholds + "개");
        if (sql != null && !sql.tablesWithoutMeta().isEmpty()) {
            bd.append(" — 컬럼 메타 없는 테이블: ").append(String.join(", ", sql.tablesWithoutMeta()));
        }
        rows.add(row("BOUNDARY", "경계값", possibleByRule.getOrDefault("BOUNDARY", 0), madeByType.getOrDefault("BOUNDARY", 0),
                bd.toString()));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("maxCases", maxCases);
        out.put("possible", possible.size());
        out.put("made", made.size());
        out.put("cutByMax", Math.max(0, possible.size() - made.size()));
        out.put("rows", rows);
        if (sql != null) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("dmlStatements", sql.dmlStatements());
            s.put("mappedBinds", sql.mappedBinds());
            s.put("tablesWithMeta", List.copyOf(sql.tablesWithMeta()));
            s.put("tablesWithoutMeta", List.copyOf(sql.tablesWithoutMeta()));
            s.put("reasons", sql.reasons());
            out.put("sqlConstraints", s);
        }
        return out;
    }

    /** Rule of a candidate, from its type and TC key. */
    static String rule(Candidate c) {
        return switch (c.type()) {
            case CaseCandidateDeriver.NORMAL -> "NORMAL";
            case CaseCandidateDeriver.ALTERNATE -> "ALTERNATE";
            case CaseCandidateDeriver.BOUNDARY -> "BOUNDARY";
            default -> c.tcKey() != null && c.tcKey().matches("X:.*:(NOT_FOUND|ALREADY_DONE|DUPLICATE|AUTH)") ? "INTEGRITY"
                    : c.tcKey() == null || c.tcKey().startsWith("X:") ? "PROCESS"
                    : c.tcKey().endsWith(":REQUIRED") ? "REQUIRED" : "INPUT_RULE";
        };
    }

    private static Map<String, Object> row(String rule, String label, int possible, int made, String detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rule", rule);
        m.put("label", label);
        m.put("possible", possible);
        m.put("made", made);
        m.put("detail", detail);
        return m;
    }
}
