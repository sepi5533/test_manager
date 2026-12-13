package com.testmanager.analyzer.testgen.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.testgen.ai.TestGenPrompts.Pass;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;
import com.testmanager.analyzer.testgen.gen.QueryPlanner;
import com.testmanager.analyzer.testgen.naming.TcKeys;

/**
 * T1 (step4 7.3): the LLM refines the rule candidates. Every case must cite existing IDs (G-E2),
 * NORMAL must exist, keys must be unique and the cap holds (G-E3). Rejected cases are reported; a
 * failed call returns the candidates unchanged.
 */
public final class CaseRefiner {

    /** One refined case: the candidate it builds on (rule values) and the texts. */
    public record Refined(Candidate base, String name, String purpose, String precondition, String verifyMethod,
                          String source) {
    }

    public record Result(List<Refined> cases, String scenarioDesc, Map<String, Object> raw, List<String> warnings, String source) {
    }

    private CaseRefiner() {
    }

    public static Result refine(TestGenAi ai, TestGenFacts f, ParamSchema schema, List<BranchHint> hints, QueryPlanner.Plan plan,
                                List<Candidate> candidates, String scenarioName, String scenarioDesc, String channel, int maxCases) {
        List<String> warnings = new ArrayList<>();
        Map<String, Object> facts = facts(f, schema, hints, plan, candidates, scenarioName, scenarioDesc, channel, maxCases);
        Set<String> ids = ids(facts);
        TestGenAi.Outcome o = ai.call(Pass.T1, facts, null, a -> check(a, ids));
        if (!o.ok()) {
            if (o.error() != null && !"AI_OFF".equals(o.error())) {
                warnings.add("T1 규칙 후보로 대체: " + o.error());
            }
            return new Result(rule(candidates), null, null, warnings, "RULE");
        }
        Map<String, Candidate> byId = new LinkedHashMap<>();
        candidates.forEach(c -> byId.put(c.id(), c));
        List<Refined> out = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        for (Object item : (List<?>) o.answer().get("cases")) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            List<String> ev = strings(m.get("evidence"));
            if (ev.isEmpty() || !ids.containsAll(ev)) {
                warnings.add("T1 근거 ID 오류로 TC 폐기: " + m.get("name"));
                continue;
            }
            List<Integer> targets = new ArrayList<>();
            boolean badTarget = false;
            for (String s : strings(m.get("targetSteps"))) {
                if (!ids.contains(s) || !s.startsWith("S")) {
                    badTarget = true;
                    break;
                }
                targets.add(Integer.parseInt(s.substring(1)));
            }
            if (badTarget) {
                warnings.add("T1 targetSteps 오류로 TC 폐기: " + m.get("name"));
                continue;
            }
            String type = String.valueOf(m.get("type"));
            String expected = String.valueOf(m.get("expected"));
            Candidate base = m.get("candidate") == null ? null : byId.get(String.valueOf(m.get("candidate")));
            if (base == null) {
                base = newCandidate(m, type, expected, targets, ev, f, schema, candidates, warnings);
                if (base == null) {
                    continue;
                }
            } else if (!base.type().equals(type)) {
                warnings.add("T1이 후보 " + base.id() + " 유형을 " + type + "로 바꾸려 해 규칙 유형 유지");
            }
            if (!keys.add(base.tcKey())) {
                continue; // G-E3 duplicate key: first wins
            }
            out.add(new Refined(base, cut(str(m.get("name")), 255), cut(str(m.get("purpose")), 1000), cut(str(m.get("precondition")), 1000),
                    cut(str(m.get("verifyMethod")), 1000), "AI"));
        }
        if (out.stream().noneMatch(r -> CaseCandidateDeriver.NORMAL.equals(r.base().type()))) {
            Candidate n = candidates.stream().filter(c -> CaseCandidateDeriver.NORMAL.equals(c.type())).findFirst().orElseThrow();
            out.add(0, new Refined(n, n.name(), n.purpose(), null, null, "RULE"));
            warnings.add("T1 응답에 NORMAL이 없어 규칙 NORMAL 추가");
        }
        out.sort((a, b) -> Integer.compare(rank(a.base().type()), rank(b.base().type())));
        if (out.size() > maxCases) {
            out = new ArrayList<>(out.subList(0, maxCases));
        }
        String desc = o.answer().get("scenarioDesc") == null ? null : cut(String.valueOf(o.answer().get("scenarioDesc")), 4000);
        return new Result(out, desc, o.answer(), warnings, o.source());
    }

    static List<Refined> rule(List<Candidate> candidates) {
        return candidates.stream().map(c -> new Refined(c, c.name(), c.purpose(), null, null, "RULE")).toList();
    }

    /** A case the LLM added: needs a branch (ALTERNATE) or gets a name-derived stable key. */
    private static Candidate newCandidate(Map<?, ?> m, String type, String expected, List<Integer> targets, List<String> ev,
                                          TestGenFacts f, ParamSchema schema, List<Candidate> candidates, List<String> warnings) {
        Map<String, Object> branch = null;
        Map<String, Object> overrides = new LinkedHashMap<>();
        String key;
        if (m.get("branch") instanceof Map<?, ?> b && b.get("param") != null) {
            ParamSchema.Node n = schema.byId(String.valueOf(b.get("param")));
            if (n == null) {
                warnings.add("T1 branch.param이 P ID가 아니어서 TC 폐기: " + m.get("name"));
                return null;
            }
            String op = b.get("op") == null ? "=" : String.valueOf(b.get("op"));
            Object value = b.get("value");
            branch = new LinkedHashMap<>();
            branch.put("param", n.path());
            branch.put("op", op);
            branch.put("value", value);
            if ("=".equals(op)) {
                overrides.put(n.path(), value);
            }
            key = switch (type) {
                case CaseCandidateDeriver.EXCEPTION -> TcKeys.inputError(n.path(), "AI" + op + value);
                case CaseCandidateDeriver.BOUNDARY -> TcKeys.boundary(n.path(), "AI" + op + value);
                case CaseCandidateDeriver.NORMAL -> TcKeys.normal();
                default -> TcKeys.alternate(n.path(), op, value);
            };
        } else if (CaseCandidateDeriver.NORMAL.equals(type)) {
            key = TcKeys.normal();
        } else {
            // no branch: the case must name what it varies, otherwise it would run the normal input under another name
            return grounded(m, type, expected, targets, ev, f, schema, candidates, warnings);
        }
        List<String> evidence = new ArrayList<>(ev);
        return new Candidate("AI", type, key, str(m.get("name")), str(m.get("purpose")), branch, targets, expected, evidence,
                overrides, Set.of(), null);
    }

    private static final java.util.regex.Pattern MISSING = java.util.regex.Pattern.compile("누락|없이|미입력|빈\\s*값|공백|미기재|null|empty",
            java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern OVER = java.util.regex.Pattern.compile("초과|최대|자리수|길이|넘|over|max",
            java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern UNDER = java.util.regex.Pattern.compile("미만|최소|음수|under|min", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern FORMAT = java.util.regex.Pattern.compile("형식|포맷|패턴|유효하지\\s*않은|잘못된|문자|특수|format|invalid",
            java.util.regex.Pattern.CASE_INSENSITIVE);

    /**
     * An AI case without a branch (EXCEPTION / BOUNDARY / ALTERNATE) becomes a real input variation, or a process error
     * at a validator / external step, or it is dropped. The parameter comes from its P evidence or from a parameter label
     * / name in its text; the kind of variation from the text (누락 → omitted, 초과 → over length / above max, 미만 → below
     * min, 형식 → wrong pattern / type). A rule candidate with the same key is reused as it is.
     */
    static Candidate grounded(Map<?, ?> m, String type, String expected, List<Integer> targets, List<String> ev, TestGenFacts f,
                              ParamSchema schema, List<Candidate> candidates, List<String> warnings) {
        String name = str(m.get("name"));
        String text = (name == null ? "" : name) + " " + (m.get("purpose") == null ? "" : String.valueOf(m.get("purpose")));
        ParamSchema.Node n = targetParam(text, ev, schema);
        if (n != null) {
            boolean boundary = CaseCandidateDeriver.BOUNDARY.equals(type);
            String rule = null;
            Object value = null;
            Set<String> omit = Set.of();
            boolean str = "string".equals(n.type());
            boolean num = "integer".equals(n.type()) || "number".equals(n.type());
            if (!boundary && MISSING.matcher(text).find()) {
                rule = "REQUIRED";
                omit = Set.of(n.path());
            } else if (OVER.matcher(text).find() && str && n.maxLength() != null) {
                rule = boundary ? "MAX" : "OVER_LENGTH";
                value = boundary ? com.testmanager.analyzer.testgen.data.DefaultValueGenerator.atLength(n)
                        : com.testmanager.analyzer.testgen.data.DefaultValueGenerator.overLength(n);
            } else if (OVER.matcher(text).find() && num && n.maximum() != null) {
                rule = boundary ? "MAX" : "RANGE_MAX";
                value = boundary ? n.maximum() : com.testmanager.analyzer.testgen.data.DefaultValueGenerator.aboveMax(n);
            } else if (UNDER.matcher(text).find() && num && n.minimum() != null) {
                rule = boundary ? "MIN" : "RANGE_MIN";
                value = boundary ? n.minimum() : com.testmanager.analyzer.testgen.data.DefaultValueGenerator.belowMin(n);
            } else if (!boundary && FORMAT.matcher(text).find()) {
                rule = "PATTERN";
                String wrong = com.testmanager.analyzer.testgen.data.DefaultValueGenerator.wrongType(n);
                value = wrong != null ? wrong : "!@#$";
            }
            if (rule != null && CaseCandidateDeriver.EXCEPTION.equals(type) || rule != null && boundary) {
                String key = boundary ? TcKeys.boundary(n.path(), rule) : TcKeys.inputError(n.path(), rule);
                for (Candidate c : candidates) {
                    if (key.equals(c.tcKey())) {
                        return c; // the rule already makes this case: keep its values, take the AI texts
                    }
                }
                Map<String, Object> ov = new LinkedHashMap<>();
                candidates.stream().filter(c -> CaseCandidateDeriver.NORMAL.equals(c.type())).findFirst()
                        .ifPresent(c -> ov.putAll(c.overrides()));
                if (value != null) {
                    ov.put(n.path(), value);
                }
                List<String> evidence = new ArrayList<>(ev);
                if (!evidence.contains(n.id())) {
                    evidence.add(n.id());
                }
                return new Candidate("AI", type, key, name, str(m.get("purpose")), null, targets,
                        boundary ? CaseCandidateDeriver.REFLECTED : expected, evidence, ov, omit, null);
            }
        }
        if (CaseCandidateDeriver.EXCEPTION.equals(type)) {
            // a process error needs a validator / external step among its evidence: the error is simulated there
            for (String e : ev) {
                if (!e.startsWith("S")) {
                    continue;
                }
                TestGenFacts.Step s = f.step(Integer.parseInt(e.substring(1)));
                if (s != null && (s.validator() || s.external())) {
                    String key = TcKeys.processError(s.stepPathHash(), s.external() ? "EXT_FAIL" : "VALIDATION");
                    for (Candidate c : candidates) {
                        if (key.equals(c.tcKey())) {
                            return c;
                        }
                    }
                    Map<String, Object> ov = new LinkedHashMap<>();
                    candidates.stream().filter(c -> CaseCandidateDeriver.NORMAL.equals(c.type())).findFirst()
                            .ifPresent(c -> ov.putAll(c.overrides()));
                    return new Candidate("AI", type, key, name, str(m.get("purpose")), null, targets, expected, new ArrayList<>(ev), ov,
                            Set.of(), s.stepSeq());
                }
            }
        }
        warnings.add("T1 추가 TC의 입력 변형(대상 파라미터·변형 방식)을 특정할 수 없어 폐기: " + name);
        return null;
    }

    /** The parameter an AI case is about: its P evidence (the one named in the text first), else the longest label / name in the text. */
    static ParamSchema.Node targetParam(String text, List<String> ev, ParamSchema schema) {
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        List<ParamSchema.Node> cited = new ArrayList<>();
        for (String e : ev) {
            if (e.startsWith("P") && schema.byId(e) != null) {
                cited.add(schema.byId(e));
            }
        }
        for (ParamSchema.Node c : cited) {
            if (mentions(lower, c)) {
                return c;
            }
        }
        if (cited.size() == 1) {
            return cited.get(0);
        }
        ParamSchema.Node best = null;
        int bestLen = 0;
        for (ParamSchema.Node c : schema.nodes()) {
            int len = mentionLength(lower, c);
            if (len > bestLen) {
                best = c;
                bestLen = len;
            }
        }
        return best;
    }

    private static boolean mentions(String lower, ParamSchema.Node n) {
        return mentionLength(lower, n) > 0;
    }

    private static int mentionLength(String lower, ParamSchema.Node n) {
        int len = 0;
        if (n.label() != null && n.label().strip().length() >= 2 && lower.contains(n.label().strip().toLowerCase(java.util.Locale.ROOT))) {
            len = n.label().strip().length();
        }
        String last = n.lastName();
        if (last != null && last.length() >= 3 && lower.contains(last.toLowerCase(java.util.Locale.ROOT))) {
            len = Math.max(len, last.length());
        }
        return len;
    }

    static List<String> check(Map<String, Object> a, Set<String> ids) {
        List<String> p = new ArrayList<>();
        if (!(a.get("cases") instanceof List<?> l) || l.isEmpty()) {
            p.add("cases 없음");
            return p;
        }
        int valid = 0;
        for (Object o : l) {
            if (o instanceof Map<?, ?> m && !strings(m.get("evidence")).isEmpty() && ids.containsAll(strings(m.get("evidence")))) {
                valid++;
            }
        }
        if (valid == 0) {
            p.add("근거 ID가 유효한 TC가 없음");
        }
        return p;
    }

    static Map<String, Object> facts(TestGenFacts f, ParamSchema schema, List<BranchHint> hints, QueryPlanner.Plan plan,
                                     List<Candidate> candidates, String name, String desc, String channel, int maxCases) {
        Map<String, Object> m = new LinkedHashMap<>();
        Map<String, Object> sc = new LinkedHashMap<>();
        sc.put("name", name);
        sc.put("desc", desc);
        sc.put("channel", channel);
        sc.put("maxCases", maxCases);
        m.put("scenario", sc);
        List<Map<String, Object>> phases = new ArrayList<>();
        f.getPhases().forEach(p -> phases.add(Map.of("id", "H" + p.phaseNo(), "name", p.name() == null ? "" : p.name())));
        m.put("phases", phases);
        Set<Integer> verify = new LinkedHashSet<>(plan.stepSeqs());
        List<Map<String, Object>> steps = new ArrayList<>();
        for (TestGenFacts.Step s : f.getSteps()) {
            boolean keep = verify.contains(s.stepSeq()) || s.bizTerm() != null || s.validator() || s.external() || s.sqlKey() != null
                    || s.callDepth() <= 1;
            if (!keep || steps.size() >= 150) {
                continue;
            }
            Map<String, Object> st = new LinkedHashMap<>();
            st.put("id", "S" + s.stepSeq());
            st.put("label", s.label());
            st.put("type", s.stepType());
            if (s.sqlType() != null) {
                st.put("sql", s.sqlType());
            }
            if (s.tables() != null && !s.tables().isEmpty()) {
                st.put("tables", s.tables());
            }
            if (verify.contains(s.stepSeq())) {
                st.put("verify", true);
            }
            if (s.phaseNo() != null) {
                st.put("phase", "H" + s.phaseNo());
            }
            steps.add(st);
        }
        m.put("steps", steps);
        m.put("params", schema.summaries());
        m.put("branches", hints.stream().map(BranchHint::summary).toList());
        List<Map<String, Object>> cands = new ArrayList<>();
        for (Candidate c : candidates) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", c.id());
            cm.put("type", c.type());
            cm.put("name", c.name());
            cm.put("purpose", c.purpose());
            cm.put("expected", c.expected());
            if (c.branch() != null) {
                ParamSchema.Node n = schema.byPath(String.valueOf(c.branch().get("param")));
                cm.put("branch", Map.of("param", n == null ? c.branch().get("param") : n.id(), "op", c.branch().get("op"),
                        "value", String.valueOf(c.branch().get("value"))));
            }
            cm.put("targetSteps", c.targetSteps().stream().map(s -> "S" + s).toList());
            cm.put("evidence", c.evidence());
            cands.add(cm);
        }
        m.put("candidates", cands);
        return m;
    }

    @SuppressWarnings("unchecked")
    static Set<String> ids(Map<String, Object> facts) {
        Set<String> ids = new LinkedHashSet<>();
        for (String k : List.of("phases", "steps", "params", "branches", "candidates")) {
            for (Map<String, Object> m : (List<Map<String, Object>>) facts.get(k)) {
                ids.add(String.valueOf(m.get("id")));
            }
        }
        // targetSteps / evidence of candidates may name steps filtered out of the list
        for (Map<String, Object> c : (List<Map<String, Object>>) facts.get("candidates")) {
            ((List<Object>) c.get("evidence")).forEach(e -> ids.add(String.valueOf(e)));
            ((List<Object>) c.get("targetSteps")).forEach(e -> ids.add(String.valueOf(e)));
        }
        return ids;
    }

    private static int rank(String type) {
        return switch (type) {
            case CaseCandidateDeriver.NORMAL -> 0;
            case CaseCandidateDeriver.ALTERNATE -> 1;
            case CaseCandidateDeriver.EXCEPTION -> 2;
            default -> 3;
        };
    }

    static List<String> strings(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List<?> l) {
            l.forEach(x -> {
                if (x != null) {
                    out.add(String.valueOf(x));
                }
            });
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static String cut(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n);
    }
}
