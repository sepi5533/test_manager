package com.testmanager.analyzer.testgen.gen;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.testgen.data.DefaultValueGenerator;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.naming.TcKeys;

/**
 * TC candidates (step4 7.2): deterministic, priority NORMAL &gt; ALTERNATE &gt; EXCEPTION-input &gt;
 * EXCEPTION-process &gt; BOUNDARY, capped by max-cases-per-scenario. With AI off the candidates are the
 * cases.
 */
public final class CaseCandidateDeriver {

    public static final String NORMAL = "NORMAL";
    public static final String ALTERNATE = "ALTERNATE";
    public static final String EXCEPTION = "EXCEPTION";
    public static final String BOUNDARY = "BOUNDARY";
    public static final String REFLECTED = "REFLECTED";
    public static final String NOT_REFLECTED = "NOT_REFLECTED";
    public static final String ERROR_LOGGED = "ERROR_LOGGED";

    static final int MAX_ALTERNATES = 4;
    static final int MAX_REQUIRED = 3;
    static final int MAX_EXTERNAL = 2;
    static final int MAX_BOUNDARY = 2;
    /** Cases of a parameter compared with one value only, and of values the code refuses: each at most this many. */
    static final int MAX_SINGLE = 2;
    static final int MAX_REFUSED = 2;

    /**
     * One candidate.
     *
     * @param branch    {param, op, value} of an ALTERNATE (schema path)
     * @param overrides schema path → value replacing the normal value (exception / boundary / branch)
     * @param omit      schema paths left out of the input (required-missing exception)
     * @param failStep  process-error step (external / validator) – the error is simulated there
     */
    public record Candidate(String id, String type, String tcKey, String name, String purpose, Map<String, Object> branch,
                            List<Integer> targetSteps, String expected, List<String> evidence, Map<String, Object> overrides,
                            Set<String> omit, Integer failStep) {
    }

    private CaseCandidateDeriver() {
    }

    public static List<Candidate> derive(TestGenFacts f, ParamSchema schema, List<BranchHint> hints, String scenarioName,
                                         List<Integer> verifySteps, int maxCases) {
        List<Candidate> out = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        List<String> verifyEv = verifySteps.stream().map(s -> "S" + s).toList();

        // NORMAL: branch variables take their first observed value
        Map<String, List<BranchHint>> byPath = branchValues(hints);
        Set<String> guarded = new LinkedHashSet<>(); // parameters with a list of allowed values
        hints.stream().filter(h -> "ALLOWED".equals(h.kind())).forEach(h -> guarded.add(h.path()));
        Map<String, Object> normalOverrides = new LinkedHashMap<>();
        byPath.forEach((p, l) -> {
            if (l.size() >= 2 || guarded.contains(p)) {
                normalOverrides.put(p, typed(schema.byPath(p), l.get(0).value()));
            }
        });
        List<String> nev = new ArrayList<>(verifyEv);
        add(out, keys, maxCases, NORMAL, TcKeys.normal(), cut(scenarioName + " 정상 처리"),
                "필수 입력값을 모두 정상으로 입력해 처리하면 결과가 정상 반영되는지 확인", null, verifySteps, REFLECTED, nev,
                normalOverrides, Set.of(), null);

        // ALTERNATE: every further value of a branch variable with ≥ 2 values
        int alt = 0;
        for (Map.Entry<String, List<BranchHint>> e : byPath.entrySet()) {
            List<BranchHint> l = e.getValue();
            if (l.size() < 2) {
                continue;
            }
            ParamSchema.Node n = schema.byPath(e.getKey());
            for (BranchHint h : l.subList(1, l.size())) {
                if (alt >= MAX_ALTERNATES) {
                    break;
                }
                Map<String, Object> branch = new LinkedHashMap<>();
                branch.put("param", e.getKey());
                branch.put("op", "=");
                branch.put("value", h.value());
                Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
                ov.put(e.getKey(), typed(n, h.value()));
                List<String> ev = new ArrayList<>(List.of(h.id(), pid(n)));
                ev.addAll(verifyEv);
                if (add(out, keys, maxCases, ALTERNATE, TcKeys.alternate(e.getKey(), "=", h.value()),
                        cut(label(n) + " " + h.value() + " 처리"), label(n) + " 값이 " + h.value() + "일 때의 업무 분기 처리 결과 확인", branch,
                        verifySteps, REFLECTED, ev, ov, Set.of(), null)) {
                    alt++;
                }
            }
        }

        // EXCEPTION – input: required (top 3), threshold (RANGE), one pattern
        List<ParamSchema.Node> required = new ArrayList<>(schema.nodes().stream().filter(ParamSchema.Node::required)
                .filter(n -> "SERVER".equals(n.source())).toList());
        schema.nodes().stream().filter(ParamSchema.Node::required).filter(n -> !"SERVER".equals(n.source())).forEach(required::add);
        if ("UI".equals(StepPlanner.channel(f))) {
            required.removeIf(n -> "PATH".equals(n.in())); // part of the address: a screen cannot send the request without it
        }
        int req = 0;
        for (ParamSchema.Node n : required) {
            if (req >= MAX_REQUIRED) {
                break;
            }
            if (add(out, keys, maxCases, EXCEPTION, TcKeys.inputError(n.path(), "REQUIRED"), cut(label(n) + " 누락 시 오류"),
                    label(n) + " 없이 처리하면 오류가 발생하고 데이터가 반영되지 않는지 확인", null, verifySteps, NOT_REFLECTED,
                    withVerify(List.of(n.id()), verifyEv), normalOverrides, Set.of(n.path()), null)) {
                req++;
            }
        }
        for (BranchHint h : hints) {
            if (!"THRESHOLD".equals(h.kind()) || h.path() == null) {
                continue;
            }
            ParamSchema.Node n = schema.byPath(h.path());
            Object bad = violating(h, n);
            if (bad == null) {
                continue;
            }
            Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
            ov.put(h.path(), bad);
            add(out, keys, maxCases, EXCEPTION, TcKeys.inputError(h.path(), "RANGE"), cut(label(n) + " 허용 범위 초과 시 오류"),
                    label(n) + " 값이 허용 범위(" + h.var() + " " + h.op() + " " + h.value() + " 이면 오류)를 벗어나면 처리되지 않는지 확인", null,
                    verifySteps, NOT_REFLECTED, withVerify(List.of(h.id(), pid(n)), verifyEv), ov, Set.of(), h.stepSeq());
        }
        for (ParamSchema.Node n : schema.nodes()) {
            if (n.pattern() == null) {
                continue;
            }
            Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
            ov.put(n.path(), "!@#$");
            add(out, keys, maxCases, EXCEPTION, TcKeys.inputError(n.path(), "PATTERN"), cut(label(n) + " 형식 오류 시 처리"),
                    label(n) + " 값이 형식(" + n.pattern() + ")에 맞지 않으면 오류가 발생하는지 확인", null, verifySteps, NOT_REFLECTED,
                    withVerify(List.of(n.id()), verifyEv), ov, Set.of(), null);
            break;
        }

        // EXCEPTION – input: a value the code refuses (one outside the allowed list, one that throws)
        int refused = 0;
        for (BranchHint h : hints) {
            boolean allowed = "ALLOWED".equals(h.kind());
            if (!allowed && !"REJECTED".equals(h.kind()) || refused >= MAX_REFUSED) {
                continue;
            }
            ParamSchema.Node n = schema.byPath(h.path());
            Object bad = allowed ? notAllowed(n) : typed(n, h.value());
            if (bad == null) {
                continue;
            }
            Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
            ov.put(h.path(), bad);
            String values = allowed ? String.join(", ", byPath.getOrDefault(h.path(), List.of(h)).stream().map(BranchHint::value).toList()) : null;
            if (add(out, keys, maxCases, EXCEPTION,
                    TcKeys.inputError(h.path(), allowed ? "NOT_ALLOWED" : "REFUSED_" + h.value().replace(':', '_')),
                    cut(label(n) + (allowed ? " 허용되지 않는 값 입력 시 오류" : " " + h.value() + " 입력 시 오류")),
                    allowed ? label(n) + " 값이 허용값(" + values + ")이 아니면 오류가 발생하고 데이터가 반영되지 않는지 확인"
                            : label(n) + " 값이 " + h.value() + "이면 오류가 발생하고 데이터가 반영되지 않는지 확인",
                    null, verifySteps, NOT_REFLECTED, withVerify(List.of(h.id(), pid(n)), verifyEv), ov, Set.of(), h.stepSeq())) {
                refused++;
            }
        }

        // ALTERNATE: a parameter compared with one value only, unless the normal value is already that one. After the input
        // exceptions, so that a cap cuts these first.
        int single = 0;
        for (Map.Entry<String, List<BranchHint>> e : byPath.entrySet()) {
            if (e.getValue().size() != 1 || guarded.contains(e.getKey()) || single >= MAX_SINGLE) {
                continue;
            }
            BranchHint h = e.getValue().get(0);
            ParamSchema.Node n = schema.byPath(e.getKey());
            if (h.value().isBlank() || n != null && h.value().equals(String.valueOf(DefaultValueGenerator.value(n)))) {
                continue;
            }
            Map<String, Object> branch = new LinkedHashMap<>();
            branch.put("param", e.getKey());
            branch.put("op", "=");
            branch.put("value", h.value());
            Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
            ov.put(e.getKey(), typed(n, h.value()));
            if (add(out, keys, maxCases, ALTERNATE, TcKeys.alternate(e.getKey(), "=", h.value()), cut(label(n) + " " + h.value() + " 처리"),
                    label(n) + " 값이 " + h.value() + "일 때의 업무 분기 처리 결과 확인", branch, verifySteps, REFLECTED,
                    withVerify(List.of(h.id(), pid(n)), verifyEv), ov, Set.of(), null)) {
                single++;
            }
        }

        // EXCEPTION – process: external steps (≤ 2), one validator step
        boolean errorLog = f.getSteps().stream().anyMatch(s -> s.tables() != null && s.tables().stream()
                .anyMatch(t -> t.toUpperCase(Locale.ROOT).matches(".*(_ERR|_ERROR|ERR_LOG|_FAIL).*")));
        int ext = 0;
        boolean validator = false;
        for (BranchHint h : hints) {
            TestGenFacts.Step s = h.stepSeq() == null ? null : f.step(h.stepSeq());
            if (s == null) {
                continue;
            }
            if ("EXTERNAL".equals(h.kind()) && ext < MAX_EXTERNAL) {
                if (add(out, keys, maxCases, EXCEPTION, TcKeys.processError(s.stepPathHash(), "EXT_FAIL"), cut(s.label() + " 응답 오류 시 처리"),
                        s.label() + " 대외 연계가 실패(오류 응답·시간 초과)하면 처리가 취소되고 데이터가 반영되지 않는지 확인", null, verifySteps,
                        errorLog ? ERROR_LOGGED : NOT_REFLECTED, withVerify(List.of(h.id(), "S" + s.stepSeq()), verifyEv),
                        normalOverrides, Set.of(), s.stepSeq())) {
                    ext++;
                }
            } else if ("VALIDATOR".equals(h.kind()) && !validator) {
                validator = add(out, keys, maxCases, EXCEPTION, TcKeys.processError(s.stepPathHash(), "VALIDATION"),
                        cut(s.label() + " 검증 실패 시 오류"), s.label() + " 단계의 업무 검증에 실패하면 오류가 발생하고 데이터가 반영되지 않는지 확인",
                        null, verifySteps, NOT_REFLECTED, withVerify(List.of(h.id(), "S" + s.stepSeq()), verifyEv), normalOverrides,
                        Set.of(), s.stepSeq());
            }
        }

        // BOUNDARY: threshold edge first, then max length / maximum (≤ 2)
        int bnd = 0;
        for (BranchHint h : hints) {
            if (!"THRESHOLD".equals(h.kind()) || h.path() == null || bnd >= MAX_BOUNDARY) {
                continue;
            }
            ParamSchema.Node n = schema.byPath(h.path());
            Object edge = allowedEdge(h, n);
            if (edge == null) {
                continue;
            }
            Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
            ov.put(h.path(), edge);
            String edgeName = h.op().startsWith(">") ? "MAX" : "MIN";
            if (add(out, keys, maxCases, BOUNDARY, TcKeys.boundary(h.path(), edgeName), cut(label(n) + " 경계값(" + edge + ") 입력"),
                    label(n) + " 값이 허용 범위의 경계(" + edge + ")일 때 정상 처리되는지 확인", null, verifySteps, REFLECTED,
                    withVerify(List.of(h.id(), pid(n)), verifyEv), ov, Set.of(), null)) {
                bnd++;
            }
        }
        for (ParamSchema.Node n : schema.nodes()) {
            if (bnd >= MAX_BOUNDARY) {
                break;
            }
            Object edge = null;
            if ("string".equals(n.type()) && n.maxLength() != null && n.maxLength() > 1 && n.pattern() == null
                    && !normalOverrides.containsKey(n.path())) {
                edge = DefaultValueGenerator.atLength(n);
            } else if (("integer".equals(n.type()) || "number".equals(n.type())) && n.maximum() != null) {
                edge = n.maximum();
            }
            if (edge == null) {
                continue;
            }
            Map<String, Object> ov = new LinkedHashMap<>(normalOverrides);
            ov.put(n.path(), edge);
            boolean len = edge instanceof String;
            if (add(out, keys, maxCases, BOUNDARY, TcKeys.boundary(n.path(), "MAX"),
                    cut(label(n) + (len ? " 최대 길이(" + n.maxLength() + "자) 입력" : " 최대값 입력")),
                    label(n) + (len ? "에 최대 길이 값을 입력하면 정상 저장되는지 확인" : "에 최대값을 입력하면 정상 처리되는지 확인"), null,
                    verifySteps, REFLECTED, withVerify(List.of(n.id()), verifyEv), ov, Set.of(), null)) {
                bnd++;
            }
        }
        return out;
    }

    /**
     * Financial / data-integrity cases of the guide (chapter 5) inserted after the normal and branch cases:
     * NOT_FOUND (an UPDATE / DELETE key that does not exist), ALREADY_DONE (a row already soft-deleted / processed),
     * DUPLICATE (the same INSERT request sent twice must be reflected once) and AUTH (a user without the permission).
     * The candidates are numbered after {@code base}; the executor reads the kind from the TC key.
     */
    public static List<Candidate> withIntegrityCases(List<Candidate> base, ParamSchema schema, DataPrepBuilder.Prep prep,
                                                     HeaderBuilder.Profile pr, String scenarioName, List<Integer> verifySteps,
                                                     String insertStepHash) {
        List<Candidate> extra = new ArrayList<>();
        List<String> verifyEv = verifySteps.stream().map(s -> "S" + s).toList();
        Set<String> keys = new LinkedHashSet<>();
        base.forEach(c -> keys.add(c.tcKey()));
        int n = base.size();
        if (prep != null) {
            String what = "DELETE".equals(prep.dmlType()) || prep.softDelete() ? "삭제" : "변경";
            Map<String, Object> ov = new LinkedHashMap<>();
            prep.keys().keySet().forEach(path -> ov.put(path, notFound(schema.byPath(path))));
            String k = TcKeys.processError(prep.stepPathHash(), "NOT_FOUND");
            if (keys.add(k)) {
                extra.add(new Candidate("C" + (++n), EXCEPTION, k, cut("존재하지 않는 대상 " + what + " 시 처리"),
                        "존재하지 않는 키(" + String.join(", ", prep.keys().values()) + ")로 " + what + "하면 오류 또는 0건 처리되고 다른 데이터에 영향이 없는지 확인",
                        null, List.copyOf(verifySteps), NOT_REFLECTED, withVerify(List.of("S" + prep.stepSeq()), verifyEv), ov, Set.of(), null));
            }
            if (prep.flagColumn() != null) {
                String k2 = TcKeys.processError(prep.stepPathHash(), "ALREADY_DONE");
                String done = prep.softDelete() ? "이미 삭제된" : "이미 처리된";
                if (keys.add(k2)) {
                    extra.add(new Candidate("C" + (++n), EXCEPTION, k2, cut(done + " 대상 재" + what + " 시 처리"),
                            done + "(" + prep.flagColumn() + " = '" + prep.flagValue() + "') 대상을 다시 " + what + "하면 오류 또는 무변경으로 처리되는지 확인",
                            null, List.copyOf(verifySteps), NOT_REFLECTED, withVerify(List.of("S" + prep.stepSeq()), verifyEv), Map.of(), Set.of(),
                            null));
                }
            }
        }
        if (insertStepHash != null && pr.dmlTypes().contains("INSERT")) {
            String k = TcKeys.processError(insertStepHash, "DUPLICATE");
            if (keys.add(k)) {
                extra.add(new Candidate("C" + (++n), EXCEPTION, k, cut(scenarioName + " 중복 요청 시 1건만 반영"),
                        "같은 요청을 연속 두 번 보내도 데이터가 1건만 반영되는지(중복 저장·이중 처리 방지) 확인", null, List.copyOf(verifySteps),
                        REFLECTED, new ArrayList<>(verifyEv), Map.of(), Set.of(), null));
            }
        }
        if (pr.authCheck()) {
            String k = TcKeys.processError(insertStepHash != null ? insertStepHash : prep != null ? prep.stepPathHash() : "auth", "AUTH");
            if (keys.add(k)) {
                extra.add(new Candidate("C" + (++n), EXCEPTION, k, cut("권한 없는 사용자 " + scenarioName + " 차단"),
                        "해당 기능 권한이 없는 계정으로 처리하면 차단(오류·접근 거부)되고 데이터가 반영되지 않는지 확인", null, List.copyOf(verifySteps),
                        NOT_REFLECTED, new ArrayList<>(verifyEv), Map.of(), Set.of(), null));
            }
        }
        if (extra.isEmpty()) {
            return base;
        }
        // after NORMAL / ALTERNATE, before the input exceptions
        List<Candidate> out = new ArrayList<>();
        int i = 0;
        while (i < base.size() && (NORMAL.equals(base.get(i).type()) || ALTERNATE.equals(base.get(i).type()))) {
            out.add(base.get(i++));
        }
        out.addAll(extra);
        out.addAll(base.subList(i, base.size()));
        return out;
    }

    /**
     * Values per parameter that select a branch, first seen first. A list of allowed values wins over other comparisons
     * of the same parameter (they would be refused), and a value that throws is no branch.
     */
    static Map<String, List<BranchHint>> branchValues(List<BranchHint> hints) {
        Map<String, List<BranchHint>> out = new LinkedHashMap<>();
        for (BranchHint h : hints) {
            if (!h.branchValue() || hints.stream().anyMatch(r -> "REJECTED".equals(r.kind()) && h.path().equals(r.path())
                    && h.value().equals(r.value()))) {
                continue;
            }
            if (!"ALLOWED".equals(h.kind()) && hints.stream().anyMatch(a -> "ALLOWED".equals(a.kind()) && h.path().equals(a.path()))) {
                continue;
            }
            List<BranchHint> l = out.computeIfAbsent(h.path(), k -> new ArrayList<>());
            if (l.stream().noneMatch(x -> x.value().equals(h.value()))) {
                l.add(h);
            }
        }
        return out;
    }

    /** A value outside every code list; null when the type has none. */
    private static Object notAllowed(ParamSchema.Node n) {
        if (n == null || !"string".equals(n.type())) {
            return null;
        }
        String v = "#INVALID";
        return n.maxLength() != null && n.maxLength() < v.length() ? v.substring(0, Math.max(1, n.maxLength())) : v;
    }

    /** A key value that should not exist in the target table. */
    static Object notFound(ParamSchema.Node n) {
        if (n != null && ("integer".equals(n.type()) || "number".equals(n.type()))) {
            return 987654321L;
        }
        String v = "TM_NOTFOUND_9";
        if (n != null && n.maxLength() != null && n.maxLength() < v.length()) {
            return v.substring(0, Math.max(1, n.maxLength()));
        }
        return v;
    }

    private static boolean add(List<Candidate> out, Set<String> keys, int max, String type, String tcKey, String name,
                               String purpose, Map<String, Object> branch, List<Integer> targetSteps, String expected,
                               List<String> evidence, Map<String, Object> overrides, Set<String> omit, Integer failStep) {
        if (out.size() >= max || !keys.add(tcKey)) {
            return false;
        }
        String id = "C" + (out.size() + 1);
        List<String> ev = new ArrayList<>();
        ev.add(id);
        evidence.stream().filter(e -> e != null && !ev.contains(e)).forEach(ev::add);
        out.add(new Candidate(id, type, tcKey, name, purpose, branch, List.copyOf(targetSteps), expected, ev,
                new LinkedHashMap<>(overrides), Set.copyOf(omit), failStep));
        return true;
    }

    private static List<String> withVerify(List<String> head, List<String> verifyEv) {
        List<String> l = new ArrayList<>(head);
        l.addAll(verifyEv);
        return l;
    }

    /** First value that violates {@code var op value} (the throw condition holds). */
    static Object violating(BranchHint h, ParamSchema.Node n) {
        BigDecimal v = num(h.value());
        if (v == null) {
            return null;
        }
        BigDecimal r = switch (h.op()) {
            case ">" -> v.add(BigDecimal.ONE);
            case ">=", "<=", "==" -> v;
            case "<" -> v.subtract(BigDecimal.ONE);
            default -> null;
        };
        return r == null ? null : asType(n, r);
    }

    /** Last value that still passes the check (the throw condition does not hold). */
    static Object allowedEdge(BranchHint h, ParamSchema.Node n) {
        BigDecimal v = num(h.value());
        if (v == null) {
            return null;
        }
        BigDecimal r = switch (h.op()) {
            case ">", "<" -> v;
            case ">=" -> v.subtract(BigDecimal.ONE);
            case "<=" -> v.add(BigDecimal.ONE);
            default -> null;
        };
        return r == null ? null : asType(n, r);
    }

    private static Object asType(ParamSchema.Node n, BigDecimal r) {
        if (n != null && "string".equals(n.type())) {
            return r.toPlainString();
        }
        return r.scale() <= 0 ? (Object) r.longValueExact() : (Object) r.doubleValue();
    }

    private static BigDecimal num(String s) {
        try {
            return new BigDecimal(s.replace("_", ""));
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static Object typed(ParamSchema.Node n, String value) {
        if (n == null || value == null) {
            return value;
        }
        if ("integer".equals(n.type())) {
            try {
                return Long.valueOf(value);
            } catch (NumberFormatException e) {
                return value;
            }
        }
        if ("boolean".equals(n.type())) {
            return Boolean.valueOf(value);
        }
        return value;
    }

    static String label(ParamSchema.Node n) {
        if (n == null) {
            return "입력값";
        }
        return n.label() != null ? n.label() : n.lastName();
    }

    private static String pid(ParamSchema.Node n) {
        return n == null ? null : n.id();
    }

    static String cut(String s) {
        return s.length() > 60 ? s.substring(0, 60) : s;
    }
}
