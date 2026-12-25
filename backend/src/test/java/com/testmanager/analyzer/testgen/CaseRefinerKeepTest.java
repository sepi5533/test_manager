package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.TestGenEngine;

/** T1 never loses a rule candidate, whatever the LLM answers, and additions are checked against the source facts. */
class CaseRefinerKeepTest {

    /** Runs the fixture with one T1 answer; T2 always fails its schema, so inputs are the rule values. */
    static TestGenEngine.Result run(AnalyzerProperties p, String t1, List<LlmRequest> seen) {
        TestGenAiStubTest.StubClient client = new TestGenAiStubTest.StubClient(r -> {
            seen.add(r);
            return "testgen_case".equals(r.schemaName()) ? t1 : "{}";
        });
        return TestGenEngineTest.generate(TestGenFixtures.vacctIssue(), TestGenAiStubTest.ai(p, client, null, new ArrayList<>()));
    }

    static List<String> keys(TestGenEngine.Result r) {
        return r.scenario().getCases().stream().map(Spec.Case::getTcKey).toList();
    }

    static TestGenEngine.Result rules() {
        return TestGenEngineTest.generate(TestGenFixtures.vacctIssue(), TestGenEngineTest.ruleAi(new AnalyzerProperties()));
    }

    /** refined items for the candidates of the rule run; {@code twice} repeats the first ID instead of the others. */
    static String refined(int n, boolean twice) {
        List<String> ids = rules().scenario().getCases().stream().map(c -> String.valueOf(c.getOrigin().get("candidate"))).toList();
        return ids.stream().limit(n).map(id -> "{\"candidate\":\"" + (twice ? ids.get(0) : id) + "\",\"name\":\"AI " + id
                + "\",\"purpose\":\"p\"}").collect(Collectors.joining(","));
    }

    static String answer(String refined, String added) {
        return "{\"scenarioDesc\":\"설명\",\"refined\":[" + refined + "],\"added\":[" + added + "]}";
    }

    static String add(String technique, String param, String value) {
        return "{\"technique\":\"" + technique + "\",\"param\":\"" + param + "\",\"value\":\"" + value + "\",\"name\":\"추가 "
                + technique + " " + param + "\",\"purpose\":\"p\"}";
    }

    @Test
    void candidatesTheAnswerLeavesOutStayWithRuleTexts() {
        // the old format with NORMAL only used to shrink the list to one case without a warning
        AnalyzerProperties p = TestGenAiStubTest.casesFormat();
        TestGenEngine.Result r = run(p, """
                { "scenarioDesc": "x", "cases": [ { "candidate": "C1", "type": "NORMAL", "name": "AI 정상", "purpose": "p",
                  "expected": "REFLECTED", "evidence": ["C1"] } ] }""", new ArrayList<>());
        assertThat(keys(r)).containsExactlyInAnyOrderElementsOf(keys(rules()));
        assertThat(r.scenario().getCases().get(0).getTcName()).isEqualTo("AI 정상");
        assertThat(r.scenario().getCases()).extracting(Spec.Case::getSource).contains("AI", "RULE");
        assertThat(r.warnings()).anyMatch(w -> w.contains("규칙 문구로 유지") && w.contains("C2"));
    }

    @Test
    void additionsNeverPushCandidatesOverTheCap() {
        AnalyzerProperties p = TestGenAiStubTest.casesFormat();
        StringBuilder cases = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            cases.append(i == 0 ? "" : ",").append("{\"candidate\":null,\"type\":\"ALTERNATE\",\"name\":\"A").append(i)
                    .append("\",\"purpose\":\"p\",\"branch\":{\"param\":\"courtCode\",\"op\":\"=\",\"value\":\"V").append(i)
                    .append("\"},\"expected\":\"REFLECTED\",\"evidence\":[\"P1\"]}");
        }
        TestGenEngine.Result r = run(p, "{\"scenarioDesc\":\"x\",\"cases\":[" + cases + "]}", new ArrayList<>());
        assertThat(keys(r)).containsAll(keys(rules()));
        int cap = ((Number) ((Map<?, ?>) r.scenario().getOrigin().get("caseRules")).get("maxCases")).intValue();
        assertThat(keys(r)).hasSize(cap);
        assertThat(r.warnings()).anyMatch(w -> w.contains("최대 건수"));
    }

    @Test
    void branchOperatorWithoutAnInputValueIsDropped() {
        TestGenEngine.Result r = run(TestGenAiStubTest.casesFormat(), """
                { "scenarioDesc": "x", "cases": [ { "candidate": null, "type": "ALTERNATE", "name": "고액 발급", "purpose": "p",
                  "branch": { "param": "P2", "op": ">", "value": 100 }, "expected": "REFLECTED", "evidence": ["P2"] } ] }""",
                new ArrayList<>());
        assertThat(keys(r)).containsExactlyInAnyOrderElementsOf(keys(rules()));
        assertThat(r.warnings()).anyMatch(w -> w.contains("분기 연산자(>)"));
    }

    @Test
    void defaultPromptAsksForEveryCandidateAndKeepsThemAll() {
        int n = keys(rules()).size();
        List<LlmRequest> seen = new ArrayList<>();
        TestGenEngine.Result r = run(new AnalyzerProperties(), answer(refined(n, false), ""), seen);
        assertThat(keys(r)).containsExactlyElementsOf(keys(rules()));
        assertThat(r.scenario().getCases()).allMatch(c -> "AI".equals(c.getSource()) && c.getTcName().startsWith("AI C"));
        assertThat(r.scenario().getCases()).extracting(Spec.Case::getVerifyMethod)
                .containsExactlyElementsOf(rules().scenario().getCases().stream().map(Spec.Case::getVerifyMethod).toList());
        assertThat(r.warnings()).noneMatch(w -> w.startsWith("T1"));
        Map<?, ?> props = (Map<?, ?>) seen.get(0).schema().get("properties");
        assertThat(((Map<?, ?>) props.get("refined")).get("minItems")).isEqualTo(n);
        assertThat(((Map<?, ?>) props.get("refined")).get("maxItems")).isEqualTo(n);
    }

    @Test
    void repeatedIdKeepsTheOthersAsRules() {
        int n = keys(rules()).size();
        TestGenEngine.Result r = run(new AnalyzerProperties(), answer(refined(n, true), ""), new ArrayList<>());
        assertThat(keys(r)).containsExactlyElementsOf(keys(rules()));
        assertThat(r.scenario().getCases().stream().filter(c -> "RULE".equals(c.getSource())).count()).isEqualTo(n - 1);
        assertThat(r.warnings()).anyMatch(w -> w.contains((n - 1) + "건은 규칙 문구로 유지"));
    }

    @Test
    void additionsMustRestOnASourceFact() {
        int n = keys(rules()).size();
        // courtCode has no minimum, no such branch value, and its omission is already a rule candidate
        AnalyzerProperties p = new AnalyzerProperties();
        p.getTestgen().setMaxCasesPerScenario(20);
        String added = add("BELOW_MIN", "P1", "") + "," + add("BRANCH_VALUE", "P1", "NOPE") + "," + add("REQUIRED", "P1", "");
        TestGenEngine.Result r = run(p, answer(refined(n, false), added), new ArrayList<>());
        assertThat(keys(r)).containsExactlyInAnyOrderElementsOf(keys(rules()));
    }
}
