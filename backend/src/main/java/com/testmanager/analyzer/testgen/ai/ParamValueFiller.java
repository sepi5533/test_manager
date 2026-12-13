package com.testmanager.analyzer.testgen.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.testgen.ai.TestGenPrompts.Pass;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;

/**
 * T2 (step4 8.2): business-plausible values per case. Only the values are taken; each field is
 * accepted by {@code InputAssembler} when it satisfies the schema (G-E4), the case's fixed values
 * always win and PiiGuard runs afterwards (G-E5).
 */
public final class ParamValueFiller {

    public record Result(Map<String, Object> values, Map<String, Object> notes, Map<String, Object> raw, String source, String error) {
    }

    private ParamValueFiller() {
    }

    public static Result fill(TestGenAi ai, ParamSchema schema, Candidate c, String name, String purpose, List<String> terms) {
        if (schema.nodes().isEmpty()) {
            return new Result(null, null, null, null, null);
        }
        Map<String, Object> facts = new LinkedHashMap<>();
        Map<String, Object> cm = new LinkedHashMap<>();
        cm.put("id", c.id());
        cm.put("type", c.type());
        cm.put("name", name);
        cm.put("purpose", purpose);
        facts.put("case", cm);
        facts.put("params", schema.summaries());
        facts.put("fixed", c.overrides());
        facts.put("omit", new ArrayList<>(c.omit()));
        facts.put("terms", terms.size() > 20 ? terms.subList(0, 20) : terms);
        Set<String> ids = new LinkedHashSet<>();
        ids.add(c.id());
        schema.nodes().forEach(n -> ids.add(n.id()));
        TestGenAi.Outcome o = ai.call(Pass.T2, facts, null, a -> check(a, ids));
        if (!o.ok()) {
            return new Result(null, null, null, null, o.error());
        }
        Map<String, Object> values = new LinkedHashMap<>();
        if (o.answer().get("values") instanceof Map<?, ?> v) {
            for (Map.Entry<?, ?> e : v.entrySet()) {
                String k = String.valueOf(e.getKey());
                ParamSchema.Node byId = schema.byId(k);
                values.put(byId != null ? byId.path() : k, e.getValue());
            }
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> notes = o.answer().get("notes") instanceof Map<?, ?> n ? (Map<String, Object>) n : null;
        return new Result(values, notes, o.answer(), o.source(), null);
    }

    static List<String> check(Map<String, Object> a, Set<String> ids) {
        List<String> p = new ArrayList<>();
        if (!(a.get("values") instanceof Map<?, ?>)) {
            p.add("values가 객체가 아님");
        }
        List<String> ev = CaseRefiner.strings(a.get("evidence"));
        if (ev.isEmpty() || !ids.containsAll(ev)) {
            p.add("evidence ID 오류");
        }
        return p;
    }
}
