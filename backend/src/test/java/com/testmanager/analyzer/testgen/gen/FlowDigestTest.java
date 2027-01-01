package com.testmanager.analyzer.testgen.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.fact.ValueReaders;
import com.testmanager.analyzer.userflow.model.UfHeader;

class FlowDigestTest {

    private static final String TEXT = """
            /** Reads a column. */
            public static String text(Map<String, Object> row, String key) {
                return row.entrySet().stream()
                        .filter(e -> e.getKey().replace("_", "").equalsIgnoreCase(key.replace("_", "")))
                        .map(e -> Objects.toString(e.getValue(), "")).findFirst().orElse("");
            }""";

    @Test
    void readsOneValueByItsKey() {
        assertTrue(ValueReaders.is(TEXT));
        assertTrue(ValueReaders.is("""
                private static int number(Map<String, Object> row, String key) {
                    String value = text(row, key);
                    return value.isBlank() ? 0 : Integer.parseInt(value);
                }"""));
    }

    @Test
    void businessMethodsOfTheSameShapeAreNotValueReaders() {
        // a decision
        assertFalse(ValueReaders.is("private static boolean canApprove(Map<String, Object> r, String actor) { return actor.equals(text(r, actor)); }"));
        // a business code, a check, a mapper call, another method, a change of the row
        assertFalse(ValueReaders.is("String a(Map<String, Object> r, String k) { return \"COM_011\".equals(r.get(k)) ? k : \"\"; }"));
        assertFalse(ValueReaders.is("String a(Map<String, Object> r, String k) { if (r.get(k) == null) throw new X(); return k; }"));
        assertFalse(ValueReaders.is("String a(Map<String, Object> r, String k) { return mapper.find(r, k); }"));
        assertFalse(ValueReaders.is("String a(Map<String, Object> r, String k) { r.get(k); return lookup(k); }"));
        assertFalse(ValueReaders.is("Object a(Map<String, Object> r, String k) { return r.put(k, k); }"));
        assertFalse(ValueReaders.is("private String kindName(String id) { return callbacks.serviceName(id); }"));
        assertFalse(ValueReaders.is(null));
        assertFalse(ValueReaders.is("not java"));
    }

    private static TestGenFacts.Step step(int seq, Integer parent, int depth, Long method, String name, String desc, boolean verify) {
        return new TestGenFacts.Step(seq, seq, "h" + seq, parent, depth, method, "S", name, "SERVICE", "INTERNAL", null, null, List.of(), null,
                desc, verify, null, 1, "S#" + name);
    }

    private static TestGenFacts facts(List<TestGenFacts.Step> steps) {
        TestGenFacts f = new TestGenFacts();
        UfHeader h = new UfHeader();
        h.setMermaidText("confirmed");
        f.setHeader(h);
        f.setSteps(new ArrayList<>(steps));
        f.getPhases().add(new TestGenFacts.Phase(1, "조회", null, 1, steps.size()));
        f.setValueReaders(Set.of(9L));
        f.setStructure(new FlowStructure("REST", "GET", "/a", List.of(), steps.stream().map(s -> new FlowStructure.Node(s.stepSeq(),
                s.parentStepSeq(), s.callDepth(), s.className(), s.stepName(), s.callKind(), null, List.of(), s.label(),
                s.verifyPoint() ? "Y" : "N")).toList(), List.of(new FlowStructure.Phase(1, "조회", 1, steps.size()))));
        return f;
    }

    @Test
    void leavesOutValueReadersAndCountsRepeats() {
        TestGenFacts f = facts(List.of(step(1, null, 0, 1L, "detail", null, false), step(2, 1, 1, 9L, "text", "S#text", false),
                step(3, 1, 1, 2L, "line", null, false), step(4, 1, 1, 9L, "text", null, false), step(5, 1, 1, 2L, "line", null, false),
                step(6, 1, 1, 3L, "save", null, true), step(7, 1, 1, 3L, "save", null, true)));
        assertEquals("1. 조회\n  - S#detail\n  - S#line (×2)\n  - [검증] S#save\n  - [검증] S#save", ScenarioBuilder.procedure(f));
        String d = FlowDigest.diagram(f);
        assertFalse(d.contains("text"), d);
        assertTrue(d.contains("S.line (×2)\n"), d);
        assertEquals(2, d.split("S\\.save \\[검증]", -1).length - 1, d);
        assertEquals(7, f.getSteps().size());
    }

    @Test
    void keepsWhatAPersonDescribedOrChecksAndParentsOfKeptSteps() {
        TestGenFacts f = facts(List.of(step(1, null, 0, 1L, "detail", null, false), step(2, 1, 1, 9L, "text", "사용자 이름을 읽는다", false),
                step(3, 1, 1, 9L, "text", null, true), step(4, 1, 1, 9L, "text", null, false), step(5, 4, 2, 2L, "find", null, false)));
        assertEquals(Set.of(), FlowDigest.noise(f));
    }

    @Test
    void confirmedDiagramStaysWhenNothingChanges() {
        TestGenFacts f = facts(List.of(step(1, null, 0, 1L, "detail", null, false), step(2, 1, 1, 2L, "line", null, false)));
        assertSame(f.getHeader().getMermaidText(), FlowDigest.diagram(f));
        f.setStructure(null);
        assertEquals("confirmed", FlowDigest.diagram(f));
    }
}
