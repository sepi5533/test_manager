package com.testmanager.analyzer.ai.validate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.ai.grounding.Grounding;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Server-side checks after the engine's structured output (design 8.3): ① JSON parsing (a code fence
 * is stripped), ② JSON Schema, ③ evidence ids, ④ phase rules (Pass 2), ⑤ identifiers absent from
 * the grounding (hallucination suspect), ⑥ answer language. ①②④⑥ return re-request errors; ③⑤ only
 * lower the confidence and add issues, the value is kept for HITL.
 */
public final class ResponseValidator {

    private static final Pattern FENCE = Pattern.compile("(?s)^\\s*```[a-zA-Z]*\\s*(.*?)\\s*```\\s*$");
    private static final Pattern IDENT = Pattern.compile("\\b[A-Z][A-Z0-9]*_[A-Z0-9_]*[A-Z0-9]\\b");
    private static final Pattern HANGUL = Pattern.compile("[\\uAC00-\\uD7A3]");

    public record Warning(ErrorCode code, String message) {
    }

    /** Result of one check: parsed answer (possibly cleaned), re-request errors, warnings. */
    public record Checked(Map<String, Object> answer, List<String> errors, List<Warning> warnings) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    private ResponseValidator() {
    }

    @SuppressWarnings("unchecked")
    public static Checked parse(String content, Map<String, Object> schema) {
        String text = content == null ? "" : content.strip();
        Matcher f = FENCE.matcher(text);
        if (f.matches()) {
            text = f.group(1);
        }
        Object parsed;
        try {
            parsed = JsonUtil.parse(text);
        } catch (RuntimeException e) {
            return new Checked(null, List.of("/ 응답이 올바른 JSON이 아님"), List.of());
        }
        if (!(parsed instanceof Map<?, ?> map)) {
            return new Checked(null, List.of("/ 응답 최상위는 JSON 객체여야 함"), List.of());
        }
        List<String> errors = new ArrayList<>();
        for (SchemaValidator.Error e : SchemaValidator.validate(map, schema)) {
            errors.add(e.toString());
        }
        return new Checked((Map<String, Object>) map, errors, new ArrayList<>());
    }

    // ------------------------------------------------------------------ Pass 1

    public static Checked checkMethod(Checked c, Grounding g) {
        if (!c.ok()) {
            return c;
        }
        Map<String, Object> a = c.answer();
        List<String> errors = new ArrayList<>();
        List<Warning> warnings = new ArrayList<>(c.warnings());
        String desc = String.valueOf(a.get("ai_desc"));
        if (!HANGUL.matcher(desc).find()) {
            errors.add("/ai_desc 한국어 문장으로 작성해야 함");
        }
        List<String> evidence = keepKnown(a, "evidence", g, warnings);
        if (evidence.isEmpty()) {
            a.put("confidence", "LOW");
            warnings.add(new Warning(ErrorCode.AI_004, "유효한 근거 ID 없음"));
        }
        Set<String> unknown = unknownIdentifiers(g, desc, String.valueOf(a.get("verify_note")));
        if (!unknown.isEmpty()) {
            a.put("confidence", "LOW");
            warnings.add(new Warning(ErrorCode.AI_005, "그라운딩에 없는 식별자 " + unknown));
        }
        return new Checked(a, errors, warnings);
    }

    // ------------------------------------------------------------------ Pass 2

    @SuppressWarnings("unchecked")
    public static Checked checkFlow(Checked c, Grounding g, Set<Integer> seqs) {
        if (!c.ok()) {
            return c;
        }
        Map<String, Object> a = c.answer();
        List<String> errors = new ArrayList<>();
        List<Warning> warnings = new ArrayList<>(c.warnings());
        int from = g.fromSeq();
        int to = g.toSeq();
        List<Map<String, Object>> phases = new ArrayList<>((List<Map<String, Object>>) a.get("phases"));
        phases.sort(Comparator.comparingInt(p -> ((Number) p.get("from_seq")).intValue()));
        int expect = from;
        for (Map<String, Object> p : phases) {
            int f = ((Number) p.get("from_seq")).intValue();
            int t = ((Number) p.get("to_seq")).intValue();
            if (f > t) {
                errors.add("/phases 구간 " + p.get("phase_no") + " from_seq > to_seq");
            } else if (f != expect) {
                errors.add("/phases 구간은 " + expect + " 부터 겹치거나 빈틈 없이 이어져야 함 (구간 " + p.get("phase_no")
                        + " 이 " + f + " 에서 시작)");
            }
            expect = t + 1;
            if (!seqs.contains(f) || !seqs.contains(t)) {
                errors.add("/phases 구간 " + p.get("phase_no") + " 에 없는 단계 번호");
            }
        }
        if (errors.isEmpty() && expect != to + 1) {
            errors.add("/phases 마지막 구간이 " + to + " 에서 끝나야 함");
        }
        a.put("phases", phases);
        List<Map<String, Object>> notes = new ArrayList<>();
        for (Map<String, Object> n : (List<Map<String, Object>>) a.get("step_notes")) {
            int seq = ((Number) n.get("seq")).intValue();
            if (seqs.contains(seq)) {
                List<String> ev = keepKnown(n, "evidence", g, warnings);
                n.put("evidence", ev);
                notes.add(n);
            }
        }
        a.put("step_notes", notes);
        keepKnown(a, "evidence", g, warnings);
        StringBuilder texts = new StringBuilder(String.valueOf(a.get("flow_summary")));
        phases.forEach(p -> texts.append(' ').append(p.get("desc")).append(' ').append(p.get("name")));
        Set<String> unknown = unknownIdentifiers(g, texts.toString());
        if (!unknown.isEmpty()) {
            warnings.add(new Warning(ErrorCode.AI_005, "그라운딩에 없는 식별자 " + unknown));
        }
        if (!HANGUL.matcher(String.valueOf(a.get("flow_summary"))).find()) {
            errors.add("/flow_summary 한국어 문장으로 작성해야 함");
        }
        return new Checked(a, errors, warnings);
    }

    // ------------------------------------------------------------------ helpers

    private static List<String> keepKnown(Map<String, Object> obj, String field, Grounding g, List<Warning> warnings) {
        List<String> kept = new ArrayList<>();
        List<String> dropped = new ArrayList<>();
        Object v = obj.get(field);
        if (v instanceof List<?> l) {
            for (Object o : l) {
                String id = String.valueOf(o);
                if (g.ids().contains(id)) {
                    if (!kept.contains(id)) {
                        kept.add(id);
                    }
                } else {
                    dropped.add(id);
                }
            }
        }
        if (!dropped.isEmpty()) {
            warnings.add(new Warning(ErrorCode.AI_004, "무효 근거 ID 제거 " + dropped));
        }
        obj.put(field, kept);
        return kept;
    }

    /** Upper-case identifiers with an underscore (table-like) that the grounding never mentions. */
    static Set<String> unknownIdentifiers(Grounding g, String... texts) {
        String known = g.text().toUpperCase(Locale.ROOT);
        Set<String> out = new LinkedHashSet<>();
        for (String t : texts) {
            if (t == null) {
                continue;
            }
            Matcher m = IDENT.matcher(t);
            while (m.find()) {
                if (!known.contains(m.group())) {
                    out.add(m.group());
                }
            }
        }
        return out;
    }
}
