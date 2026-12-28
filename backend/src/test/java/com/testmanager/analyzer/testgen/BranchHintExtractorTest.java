package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;

/** Comparison forms of real sources, and the cases that follow from them. */
class BranchHintExtractorTest {

    static final ParamSchema SCHEMA = new ParamSchema(Map.of(), List.of("type", "useAt", "state", "status").stream()
            .map(n -> new ParamSchema.Node("P_" + n, n, "string", "BODY", false, null, null, null, null, null, null, null, "SERVER", null))
            .toList(), List.of());

    static TestGenFacts facts(String snippet) {
        TestGenFacts f = new TestGenFacts();
        f.setEntryMethodId(1L);
        f.getSnippets().put(1L, snippet);
        return f;
    }

    /** kind path=value of every hint in {@code void m(Req req, Map<String, Object> param, Row saved) { body }}. */
    static List<String> hints(String body) {
        return BranchHintExtractor.extract(facts("@PostMapping(\"/x\")\npublic void m(@Valid Req req, Map<String, Object> param, Row saved)"
                + " throws Exception {\n" + body + "\n}"), SCHEMA).stream().map(h -> h.kind() + " " + h.path() + h.op() + h.value()).toList();
    }

    static List<Candidate> cases(String body) {
        TestGenFacts f = facts("void m(Req req) {" + body + "}");
        return CaseCandidateDeriver.derive(f, SCHEMA, BranchHintExtractor.extract(f, SCHEMA), "처리", List.of(), 20);
    }

    @Test
    void readsTheUsualComparisonForms() {
        for (String c : List.of("\"A\".equals(req.getType())", "\"A\".equals(req.type())", "\"A\".equals(type)",
                "req.getType().equals(\"A\")", "\"A\".equalsIgnoreCase(req.getType().trim())", "\"A\".equals(param.get(\"type\"))",
                "\"A\".equals(Objects.toString(req.type(), \"\"))", "\"A\".equals(String.valueOf(param.get(\"type\")))",
                "List.of(\"A\").contains(req.type())")) {
            assertThat(hints("if (" + c + ") { go(); }")).as(c).containsExactly("CODE type=A");
        }
        assertThat(hints("switch (req.type()) { case \"A\", \"B\" -> a(); case \"C\" -> b(); default -> c(); }"))
                .containsExactly("CODE type=A", "CODE type=B", "CODE type=C");
        assertThat(hints("for (Item item : req.items()) { if (\"A\".equals(item.type())) go(); }")).containsExactly("CODE type=A");
        assertThat(hints("for (var r : req) { switch (r.type()) { case \"A\" -> go(); } }")).containsExactly("CODE type=A");
    }

    @Test
    void theFirstSwitchCaseIsTheNormalValue() {
        assertThat(cases("if (type == Act.REJECT && x) throw bad(); switch (type) { case APPROVE -> a(); case REJECT -> b(); }"))
                .satisfies(c -> assertThat(c.get(0).overrides()).containsEntry("type", "APPROVE"))
                .extracting(Candidate::tcKey).containsExactly("N", "A:type=REJECT");
    }

    @Test
    void rowsReadFromTheDbAreNotInput() {
        assertThat(hints("if (\"A\".equals(saved.status())) go();")).isEmpty();
        assertThat(hints("Doc doc = mapper.find(1); if (\"A\".equals(doc.status()) || doc.status().equals(\"B\")) go();")).isEmpty();
        assertThat(hints("if (\"A\".equals(text(req, \"status\"))) go();")).isEmpty();
        assertThat(hints("if (doc.type() > 3) throw new X();")).isEmpty();
    }

    @Test
    void aThrowTellsWhichValuesAreAllowed() {
        assertThat(hints("if (!\"Y\".equals(req.useAt()) && !\"N\".equals(req.useAt())) throw new X();"))
                .containsExactly("ALLOWED useAt=Y", "ALLOWED useAt=N");
        assertThat(hints("if (req == null || !(\"Y\".equals(req.useAt()) || \"N\".equals(req.useAt()))) { throw bad(); }"))
                .containsExactly("ALLOWED useAt=Y", "ALLOWED useAt=N");
        assertThat(hints("if (req.type() != null && !List.of(\"I\", \"U\").contains(req.type())) throw bad();"))
                .containsExactly("ALLOWED type=I", "ALLOWED type=U");
        assertThat(hints("if (x == null || \"N\".equals(req.useAt())) throw bad();")).containsExactly("REJECTED useAt=N");
        assertThat(hints("if (locked && \"N\".equals(req.useAt())) throw bad();")).containsExactly("CONDITIONAL useAt=N");
        assertThat(hints("if (!\"N\".equals(req.useAt())) return;")).containsExactly("CODE useAt=N");
        assertThat(hints("if (\"N\".equals(req.useAt())) { go(); } throw bad();")).containsExactly("CODE useAt=N");
    }

    @Test
    void anEmptyValueInAListIsNoValue() {
        assertThat(hints("if (!List.of(\"\", \"Y\", \"N\").contains(req.type())) throw bad();")).containsExactly("ALLOWED type=Y", "ALLOWED type=N");
    }

    @Test
    void oneComparedValueMakesOneAlternate() {
        List<Candidate> c = cases("if (\"A\".equals(req.type())) go();");
        assertThat(c).extracting(Candidate::tcKey).containsExactly("N", "A:type=A");
        assertThat(c.get(1).overrides()).containsEntry("type", "A");
        // the normal value of useAt is Y: the same input again would be no new case
        assertThat(cases("if (\"Y\".equals(req.useAt())) go();")).extracting(Candidate::tcKey).containsExactly("N");
    }

    @Test
    void allowedValuesGiveTheNormalInputAndARefusedOne() {
        List<Candidate> c = cases("if (!\"S1\".equals(req.state())) throw bad();");
        assertThat(c).extracting(Candidate::tcKey).containsExactly("N", "E:state:NOT_ALLOWED");
        assertThat(c.get(0).overrides()).containsEntry("state", "S1"); // any other value would fail the normal case
        assertThat(c.get(1).overrides()).containsEntry("state", "#INVALID");
        assertThat(c.get(1).expected()).isEqualTo("NOT_REFLECTED");
        assertThat(cases("if (!List.of(\"I\", \"U\").contains(req.type())) throw bad(); if (\"X\".equals(req.type())) go();"))
                .extracting(Candidate::tcKey).containsExactly("N", "A:type=U", "E:type:NOT_ALLOWED");
    }

    @Test
    void aValueThatThrowsIsAnException() {
        List<Candidate> c = cases("if (\"D\".equals(req.type())) throw bad();");
        assertThat(c).extracting(Candidate::tcKey).containsExactly("N", "E:type:REFUSED_D");
        assertThat(c.get(1).expected()).isEqualTo("NOT_REFLECTED");
        assertThat(cases("if (locked && \"D\".equals(req.type())) throw bad();")).extracting(Candidate::tcKey).containsExactly("N");
    }
}
