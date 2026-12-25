package com.testmanager.analyzer.testgen.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.ai.TestGenPrompts.Pass;
import com.testmanager.analyzer.testgen.data.DefaultValueGenerator;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;
import com.testmanager.analyzer.testgen.gen.QueryPlanner;
import com.testmanager.analyzer.testgen.naming.TcKeys;

/**
 * T1 (step4 7.3): the LLM refines the texts of the rule candidates and may add cases. Every rule candidate is kept: one
 * the answer leaves out (or gets wrong) stays with its rule texts, and added cases only take the room the candidates
 * leave under the cap. Keys are unique (G-E3). Rejected additions are reported; a failed call returns the candidates
 * unchanged.
 * <p>
 * Two answer formats, told apart by the prompt set's schema: {@code refined} + {@code added} (p4-20261225-1 on; an
 * addition names technique + parameter and the program makes the input) and {@code cases} (p4-20261208-1).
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
        int room = Math.max(0, maxCases - candidates.size());
        boolean split = splitFormat(ai.schema(Pass.T1));
        TestGenAi.Outcome o = split
                ? ai.call(Pass.T1, facts, splitSchema(ai.schema(Pass.T1), candidates, schema, room), a -> List.of())
                : ai.call(Pass.T1, facts, null, a -> check(a, ids));
        if (!o.ok()) {
            if (o.error() != null && !"AI_OFF".equals(o.error())) {
                warnings.add("T1 규칙 후보로 대체: " + o.error());
            }
            return new Result(rule(candidates), null, null, warnings, "RULE");
        }
        Map<String, Refined> texts = new LinkedHashMap<>(); // rule candidate id → its AI texts (first wins)
        List<Refined> added = new ArrayList<>();
        if (split) {
            readSplit(o.answer(), schema, hints, plan, candidates, texts, added, warnings);
        } else {
            readCases(o.answer(), ids, f, schema, candidates, texts, added, warnings);
        }

        List<Refined> out = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        List<String> untouched = new ArrayList<>();
        for (Candidate c : candidates) {
            Refined r = texts.get(c.id());
            if (r == null) {
                untouched.add(c.id());
                r = new Refined(c, c.name(), c.purpose(), null, null, "RULE");
            }
            keys.add(c.tcKey());
            out.add(r);
        }
        if (!untouched.isEmpty()) {
            warnings.add("T1 응답에 없는 규칙 후보 " + untouched.size() + "건은 규칙 문구로 유지: " + String.join(", ", untouched));
        }
        for (Refined r : added) {
            if (!keys.add(r.base().tcKey())) {
                continue; // G-E3 duplicate key: first wins
            }
            if (room <= 0) {
                warnings.add("T1 추가 TC는 최대 건수(" + maxCases + "건)를 넘어 제외: " + r.name());
                continue;
            }
            room--;
            out.add(r);
        }
        out.sort((a, b) -> Integer.compare(rank(a.base().type()), rank(b.base().type())));
        String desc = o.answer().get("scenarioDesc") == null ? null : cut(String.valueOf(o.answer().get("scenarioDesc")), 4000);
        return new Result(out, desc, o.answer(), warnings, o.source());
    }

    private static boolean splitFormat(Map<String, Object> schema) {
        return schema != null && schema.get("properties") instanceof Map<?, ?> p && p.containsKey("refined");
    }

    /**
     * The {@code refined} / {@code added} schema of this scenario: one refined item per candidate, IDs limited to the
     * existing ones, additions limited to the room left (no room or no parameter: no {@code added} at all).
     */
    @SuppressWarnings("unchecked")
    static Map<String, Object> splitSchema(Map<String, Object> base, List<Candidate> candidates, ParamSchema params, int room) {
        Map<String, Object> sc = JsonUtil.toMap(JsonUtil.toJson(base));
        Map<String, Object> props = (Map<String, Object>) sc.get("properties");
        Map<String, Object> refined = (Map<String, Object>) props.get("refined");
        refined.put("minItems", candidates.size());
        refined.put("maxItems", candidates.size());
        itemProperty(refined, "candidate").put("enum", candidates.stream().map(Candidate::id).toList());
        if (room == 0 || params.nodes().isEmpty()) {
            props.remove("added");
            sc.put("required", ((List<Object>) sc.get("required")).stream().filter(r -> !"added".equals(r)).toList());
            return sc;
        }
        Map<String, Object> added = (Map<String, Object>) props.get("added");
        added.put("maxItems", Math.min(room, ((Number) added.get("maxItems")).intValue()));
        itemProperty(added, "param").put("enum", params.nodes().stream().map(ParamSchema.Node::id).toList());
        return sc;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> itemProperty(Map<String, Object> array, String name) {
        return (Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>) array.get("items")).get("properties")).get(name);
    }

    private static void readSplit(Map<String, Object> answer, ParamSchema schema, List<BranchHint> hints,
                                  QueryPlanner.Plan plan, List<Candidate> candidates, Map<String, Refined> texts,
                                  List<Refined> added, List<String> warnings) {
        Map<String, Candidate> byId = new LinkedHashMap<>();
        candidates.forEach(c -> byId.put(c.id(), c));
        for (Object item : (List<?>) answer.get("refined")) {
            Candidate c = item instanceof Map<?, ?> m ? byId.get(str(m.get("candidate"))) : null;
            if (c != null) {
                texts.putIfAbsent(c.id(), refined(c, (Map<?, ?>) item));
            }
        }
        if (!(answer.get("added") instanceof List<?> l)) {
            return;
        }
        for (Object item : l) {
            if (item instanceof Map<?, ?> m) {
                Candidate c = addition(m, schema, hints, plan.stepSeqs(), candidates, warnings);
                if (c != null) {
                    added.add(new Refined(c, c.name(), c.purpose(), null, null, "AI"));
                }
            }
        }
    }

    /**
     * An {@code added} item: the parameter must have the property its technique tests, and the program makes the input
     * from it. Null (with a warning, or silently when a candidate already covers the condition) when it does not hold.
     */
    static Candidate addition(Map<?, ?> m, ParamSchema schema, List<BranchHint> hints, List<Integer> verifySteps,
                              List<Candidate> candidates, List<String> warnings) {
        String name = str(m.get("name"));
        String technique = str(m.get("technique"));
        ParamSchema.Node n = schema.byId(str(m.get("param")));
        if (n == null || technique == null) {
            warnings.add("T1 추가 TC의 대상 파라미터가 없어 폐기: " + name);
            return null;
        }
        boolean num = "integer".equals(n.type()) || "number".equals(n.type());
        String type = CaseCandidateDeriver.EXCEPTION;
        String expected = CaseCandidateDeriver.NOT_REFLECTED;
        String key = null;
        Object value = null;
        Set<String> omit = Set.of();
        Map<String, Object> branch = null;
        List<String> evidence = new ArrayList<>();
        switch (technique) {
            case "BRANCH_VALUE" -> {
                String v = str(m.get("value"));
                BranchHint hint = hints.stream().filter(h -> h.branchValue() && n.path().equals(h.path())
                        && h.value().equals(v)).findFirst().orElse(null);
                if (hint != null) {
                    type = CaseCandidateDeriver.ALTERNATE;
                    expected = CaseCandidateDeriver.REFLECTED;
                    key = TcKeys.alternate(n.path(), "=", v);
                    value = CaseCandidateDeriver.typed(n, v);
                    branch = new LinkedHashMap<>();
                    branch.put("param", n.path());
                    branch.put("op", "=");
                    branch.put("value", v);
                    evidence.add(hint.id());
                }
            }
            case "REQUIRED" -> {
                if (n.required()) {
                    key = TcKeys.inputError(n.path(), "REQUIRED");
                    omit = Set.of(n.path());
                }
            }
            case "OVER_LENGTH" -> {
                if ("string".equals(n.type()) && n.maxLength() != null) {
                    key = TcKeys.inputError(n.path(), "OVER_LENGTH");
                    value = DefaultValueGenerator.overLength(n);
                }
            }
            case "ABOVE_MAX" -> {
                if (num && n.maximum() != null) {
                    key = TcKeys.inputError(n.path(), "RANGE_MAX");
                    value = DefaultValueGenerator.aboveMax(n);
                }
            }
            case "BELOW_MIN" -> {
                if (num && n.minimum() != null) {
                    key = TcKeys.inputError(n.path(), "RANGE_MIN");
                    value = DefaultValueGenerator.belowMin(n);
                }
            }
            case "MIN_EDGE" -> {
                if (num && n.minimum() != null) {
                    type = CaseCandidateDeriver.BOUNDARY;
                    expected = CaseCandidateDeriver.REFLECTED;
                    key = TcKeys.boundary(n.path(), "MIN");
                    value = n.minimum();
                }
            }
            case "FORMAT" -> {
                if (n.pattern() != null) {
                    key = TcKeys.inputError(n.path(), "PATTERN");
                    value = "!@#$";
                }
            }
            default -> {
                // unknown technique: rejected below
            }
        }
        if (key == null) {
            warnings.add("T1 추가 TC의 조건(" + technique + " " + n.path() + ")이 소스 사실에 없어 폐기: " + name);
            return null;
        }
        Map<String, Object> overrides = normalOverrides(candidates);
        if (value != null) {
            if (value.equals(overrides.get(n.path()))) {
                return null; // the normal case already runs this value
            }
            overrides.put(n.path(), value);
        }
        for (Candidate c : candidates) {
            if (key.equals(c.tcKey()) || value != null && String.valueOf(value).equals(String.valueOf(c.overrides().get(n.path())))
                    && c.type().equals(type)) {
                return null; // a rule candidate already tests it
            }
        }
        evidence.add(n.id());
        verifySteps.forEach(s -> evidence.add("S" + s));
        String label = n.label() != null ? n.label() : n.lastName();
        String title = name == null || name.isBlank() ? label + " " + technique : cut(name, 255);
        String purpose = str(m.get("purpose"));
        return new Candidate("AI", type, key, title, purpose == null || purpose.isBlank() ? title + " 확인" : cut(purpose, 1000), branch,
                List.copyOf(verifySteps), expected, evidence, overrides, omit, null);
    }

    private static Map<String, Object> normalOverrides(List<Candidate> candidates) {
        Map<String, Object> ov = new LinkedHashMap<>();
        candidates.stream().filter(c -> CaseCandidateDeriver.NORMAL.equals(c.type())).findFirst()
                .ifPresent(c -> ov.putAll(c.overrides()));
        return ov;
    }

    /**
     * AI texts on a case; blank texts keep the rule's. The refined / added format does not ask for a verify method: the
     * 7B model invented HTTP codes and copied the few-shot text there, so the rule text (from the real queries) stands.
     */
    private static Refined refined(Candidate c, Map<?, ?> m) {
        String name = text(m.get("name"));
        String purpose = text(m.get("purpose"));
        return new Refined(c, name == null ? c.name() : cut(name, 255), purpose == null ? c.purpose() : cut(purpose, 1000),
                cut(text(m.get("precondition")), 1000), cut(text(m.get("verifyMethod")), 1000), "AI");
    }

    private static String text(Object o) {
        return o == null || String.valueOf(o).isBlank() ? null : String.valueOf(o).strip();
    }

    /** The {@code cases} format of p4-20261208-1: every case cites existing IDs (G-E2); no candidate id means a new case. */
    private static void readCases(Map<String, Object> answer, Set<String> ids, TestGenFacts f, ParamSchema schema,
                                  List<Candidate> candidates, Map<String, Refined> texts, List<Refined> added, List<String> warnings) {
        Map<String, Candidate> byId = new LinkedHashMap<>();
        candidates.forEach(c -> byId.put(c.id(), c));
        for (Object item : (List<?>) answer.get("cases")) {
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
            Candidate base = m.get("candidate") == null ? null : byId.get(String.valueOf(m.get("candidate")));
            if (base == null) {
                base = newCandidate(m, type, String.valueOf(m.get("expected")), targets, ev, f, schema, candidates, warnings);
                if (base == null) {
                    continue;
                }
            } else if (!base.type().equals(type)) {
                warnings.add("T1이 후보 " + base.id() + " 유형을 " + type + "로 바꾸려 해 규칙 유형 유지");
            }
            String key = base.tcKey();
            Candidate same = candidates.stream().filter(c -> c.tcKey().equals(key)).findFirst().orElse(null);
            if (same != null) {
                texts.putIfAbsent(same.id(), refined(same, m)); // the rule already makes this case: AI texts, rule values
            } else {
                added.add(refined(base, m));
            }
        }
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
            ParamSchema.Node byId = schema.byId(String.valueOf(b.get("param")));
            ParamSchema.Node n = byId != null ? byId : schema.byPath(String.valueOf(b.get("param")));
            if (n == null) {
                warnings.add("T1 branch.param이 P ID가 아니어서 TC 폐기: " + m.get("name"));
                return null;
            }
            String op = b.get("op") == null ? "=" : String.valueOf(b.get("op"));
            if (!"=".equals(op) && !"==".equals(op)) {
                // no input value follows from ">", "!=" ...: the case would run the normal input under another name
                warnings.add("T1 추가 TC의 분기 연산자(" + op + ")로는 입력값을 정할 수 없어 폐기: " + m.get("name"));
                return null;
            }
            op = "=";
            Object value = b.get("value");
            branch = new LinkedHashMap<>();
            branch.put("param", n.path());
            branch.put("op", op);
            branch.put("value", value);
            overrides.put(n.path(), value);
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
                value = boundary ? DefaultValueGenerator.atLength(n)
                        : DefaultValueGenerator.overLength(n);
            } else if (OVER.matcher(text).find() && num && n.maximum() != null) {
                rule = boundary ? "MAX" : "RANGE_MAX";
                value = boundary ? n.maximum() : DefaultValueGenerator.aboveMax(n);
            } else if (UNDER.matcher(text).find() && num && n.minimum() != null) {
                rule = boundary ? "MIN" : "RANGE_MIN";
                value = boundary ? n.minimum() : DefaultValueGenerator.belowMin(n);
            } else if (!boundary && FORMAT.matcher(text).find()) {
                rule = "PATTERN";
                String wrong = DefaultValueGenerator.wrongType(n);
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
