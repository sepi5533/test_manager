package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.ai.TestGenAi;
import com.testmanager.analyzer.testgen.ai.TestGenPrompts;
import com.testmanager.analyzer.testgen.data.PiiGuard;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.gen.TestGenEngine;

/** T1 / T2 / T3 with a stub engine: success, grounding violations, schema retry, cache, fallback (step4 10장, 21.1). */
class TestGenAiStubTest {

    static final String T1 = """
            { "scenarioDesc": "법원이 요청하면 가상계좌를 발급하고 법원에 통보한다.",
              "cases": [
                { "candidate": "C1", "type": "NORMAL", "name": "가상계좌 정상 발급", "purpose": "정상 발급 확인",
                  "precondition": "법원코드 등록됨", "verifyMethod": "[DB] TB_VACCT 1건", "targetSteps": ["S5", "S6"],
                  "branch": null, "expected": "REFLECTED", "evidence": ["C1", "S5"] },
                { "candidate": null, "type": "ALTERNATE", "name": "서울법원 발급", "purpose": "법원코드별 처리",
                  "targetSteps": ["S5"], "branch": { "param": "P1", "op": "=", "value": "SEOUL" },
                  "expected": "REFLECTED", "evidence": ["P1", "S5"] },
                { "candidate": null, "type": "EXCEPTION", "name": "근거 없는 TC", "purpose": "x",
                  "targetSteps": ["S5"], "expected": "NOT_REFLECTED", "evidence": ["Z9"] },
                { "candidate": "C2", "type": "EXCEPTION", "name": "법원코드 누락 시 오류", "purpose": "필수값",
                  "targetSteps": ["S5"], "expected": "NOT_REFLECTED", "evidence": ["C2", "P1"] } ] }""";
    static final String T2 = """
            { "values": { "courtCode": "SEOUL_TEST", "amount": 5000, "acctNo": "800101-1234567" },
              "notes": { "amount": "소액" }, "evidence": ["P1", "P2"] }""";
    static final String T3 = """
            { "table": "TB_VACCT", "sql": "SELECT ACCT_NO, COURT_CODE FROM TB_VACCT WHERE ACCT_NO = :acctNo",
              "binds": { "acctNo": { "param": "P3" } },
              "expected": { "rowCount": { "op": "=", "value": 1 } }, "expectedText": "TB_VACCT에 1건", "evidence": ["S5", "Q1"] }""";

    static class StubClient implements LlmClient {
        final Function<LlmRequest, String> answer;
        final List<String> calls = new ArrayList<>();

        StubClient(Function<LlmRequest, String> answer) {
            this.answer = answer;
        }

        @Override
        public String engine() {
            return "stub";
        }

        @Override
        public LlmResponse chat(LlmRequest r) {
            calls.add(r.schemaName());
            return new LlmResponse(answer.apply(r), 100, 50, false, 5);
        }

        @Override
        public Health health() {
            return new Health(true, List.of(), null);
        }
    }

    /** The first prompt set: T1 answers with "cases". The default set (refined / added) is tested in CaseRefinerKeepTest. */
    static AnalyzerProperties casesFormat() {
        AnalyzerProperties p = new AnalyzerProperties();
        p.getTestgen().setPromptVersion("p4-20261208-1");
        return p;
    }

    static TestGenAi ai(AnalyzerProperties p, LlmClient client, TestGenAi.Store store, List<Map<String, Object>> logs) {
        LlmCaller caller = new LlmCaller(client, 1, 0, 50, null);
        TestGenAi.Store s = store != null ? store : TestGenEngineTest.memStore();
        TestGenAi.Store logging = new TestGenAi.Store() {
            @Override
            public String findCache(String key) {
                return s.findCache(key);
            }

            @Override
            public void putCache(String key, TestGenPrompts.Pass pass, String promptVer, String model, String json) {
                s.putCache(key, pass, promptVer, model, json);
            }

            @Override
            public void log(Map<String, Object> row) {
                logs.add(row);
            }
        };
        TestGenAi a = new TestGenAi(p, TestGenPrompts.load(p.getTestgen().getPromptVersion()), caller, logging);
        a.context(1, 10L);
        return a;
    }

    /** vacct issue with a statement neither parser reads (procedure call) → T3. */
    static TestGenFacts unparsable() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        String key = "com.example.vacct.mapper.VirtualAccountMapper.insertAccount";
        f.getSqls().put(key, new TestGenFacts.Sql(key, "INSERT", "{call PKG_VACCT.ISSUE(#{acctNo}, #{courtCode})}", false, false, null));
        return f;
    }

    static String route(LlmRequest r) {
        return switch (r.schemaName()) {
            case "testgen_case" -> T1;
            case "testgen_data" -> T2;
            default -> T3;
        };
    }

    @Test
    void llmOutputIsGroundedValidatedAndGuarded() {
        AnalyzerProperties p = casesFormat();
        List<Map<String, Object>> logs = new ArrayList<>();
        StubClient client = new StubClient(TestGenAiStubTest::route);
        TestGenAi ai = ai(p, client, null, logs);
        TestGenEngine.Result r = TestGenEngineTest.generate(unparsable(), ai);
        Spec.Scenario s = r.scenario();
        assertThat(s.getSource()).isEqualTo("AI");
        assertThat(s.getBizDesc()).startsWith("법원이 요청하면");
        assertThat(s.getOrigin()).containsKey("ruleBizDesc");
        assertThat(s.getCases()).extracting(Spec.Case::getTcName).contains("가상계좌 정상 발급", "서울법원 발급", "법원코드 누락 시 오류")
                .doesNotContain("근거 없는 TC");
        assertThat(r.warnings()).anyMatch(w -> w.contains("근거 ID 오류"));
        Spec.Case alt = s.getCases().stream().filter(c -> "서울법원 발급".equals(c.getTcName())).findFirst().orElseThrow();
        assertThat(alt.getTcKey()).isEqualTo("A:courtCode=SEOUL");
        assertThat(alt.getSteps().get(0).getInput()).containsEntry("courtCode", "SEOUL");  // fixed branch value wins over T2
        Spec.Case normal = s.getCases().get(0);
        assertThat(normal.getSource()).isEqualTo("AI");
        Map<String, Object> input = normal.getSteps().get(0).getInput();
        assertThat(input).containsEntry("courtCode", "SEOUL_TEST").containsEntry("amount", 5000);
        assertThat(input.get("acctNo")).isEqualTo(PiiGuard.RESERVED_RRN);                  // G-E5
        int perCase = s.getCases().stream().mapToInt(c -> c.getOrigin() != null && c.getOrigin().get("piiReplaced") instanceof List<?> l ? l.size() : 0).sum();
        assertThat(perCase).isPositive();
        assertThat(r.stats()).containsEntry("piiReplaced", perCase).containsEntry("sqlAi", 1);
        Spec.Query q = normal.getSteps().get(1).getQueries().get(0);
        assertThat(q.getSqlSource()).isEqualTo("AI");
        assertThat(q.getBind()).containsEntry("acctNo", Map.of("param", "acctNo"));
        assertThat(q.getGuardStatus()).isEqualTo("OK");
        Spec.Case missing = s.getCases().stream().filter(c -> "E:courtCode:REQUIRED".equals(c.getTcKey())).findFirst().orElseThrow();
        assertThat(missing.getSteps().get(1).getQueries().get(0).getExpected()).containsEntry("rowCount", Map.of("op", "=", "value", 0));
        assertThat(r.aiOutput()).containsKeys("T1", "T2", "T3");
        assertThat(logs).isNotEmpty().allMatch(l -> "OK".equals(l.get("result")));
        assertThat(logs).extracting(l -> l.get("passNo")).contains(3, 4, 5);
        TestGenEngineTest.assignIds(s);
        assertThat(SpecValidator.validate(s).warnings()).anyMatch(w -> "W4".equals(w.code()) && w.message().contains("AI"));
    }

    @Test
    void secondRunHitsTheCache() {
        AnalyzerProperties p = casesFormat();
        TestGenAi.Store store = TestGenEngineTest.memStore();
        StubClient first = new StubClient(TestGenAiStubTest::route);
        TestGenEngineTest.generate(unparsable(), ai(p, first, store, new ArrayList<>()));
        StubClient second = new StubClient(TestGenAiStubTest::route);
        TestGenAi ai2 = ai(p, second, store, new ArrayList<>());
        TestGenEngineTest.generate(unparsable(), ai2);
        assertThat(first.calls).isNotEmpty();
        assertThat(second.calls).isEmpty();
        assertThat(((Map<?, ?>) ai2.stats().get("T1")).get("cache")).isEqualTo(1);
    }

    @Test
    void invalidAnswerIsRetriedThenAccepted() {
        AnalyzerProperties p = casesFormat();
        AtomicInteger n = new AtomicInteger();
        StubClient client = new StubClient(r -> "testgen_case".equals(r.schemaName()) && n.getAndIncrement() == 0 ? "{ not json" : route(r));
        TestGenEngine.Result r = TestGenEngineTest.generate(unparsable(), ai(p, client, null, new ArrayList<>()));
        assertThat(r.scenario().getCases()).extracting(Spec.Case::getTcName).contains("가상계좌 정상 발급");
        assertThat(client.calls.stream().filter("testgen_case"::equals).count()).isEqualTo(2);
    }

    @Test
    void engineFailureFallsBackToRules() {
        AnalyzerProperties p = casesFormat();
        StubClient client = new StubClient(r -> {
            throw LlmException.transport("down", null);
        });
        List<Map<String, Object>> logs = new ArrayList<>();
        TestGenAi ai = ai(p, client, null, logs);
        TestGenEngine.Result r = TestGenEngineTest.generate(unparsable(), ai);
        Spec.Scenario s = r.scenario();
        assertThat(s.getSource()).isEqualTo("RULE");
        assertThat(s.getCases()).isNotEmpty().allMatch(c -> "RULE".equals(c.getSource()));
        assertThat(r.warnings()).anyMatch(w -> w.startsWith("T1 규칙 후보로 대체"));
        assertThat(r.warnings()).anyMatch(w -> w.startsWith("W4:S5 AI 보조 SQL 실패"));
        assertThat(r.stats()).containsEntry("sqlMissing", 1);
        assertThat(logs).allMatch(l -> !"OK".equals(l.get("result")));
        assertThat(ai.degraded()).isTrue();   // every call failed: the rest of the job runs without the LLM
    }

    @Test
    void aiAddedExceptionAppliesItsInputVariationOrIsDropped() {
        AnalyzerProperties p = casesFormat();
        String t1 = """
                { "scenarioDesc": "x", "cases": [
                  { "candidate": "C1", "type": "NORMAL", "name": "정상", "purpose": "p", "expected": "REFLECTED", "evidence": ["C1", "S5"] },
                  { "candidate": null, "type": "EXCEPTION", "name": "금액 누락 시 오류", "purpose": "금액 없이 발급하면 오류",
                    "targetSteps": ["S5"], "expected": "NOT_REFLECTED", "evidence": ["P2", "S5"] },
                  { "candidate": null, "type": "EXCEPTION", "name": "알 수 없는 오류 처리", "purpose": "오류 시 처리",
                    "targetSteps": ["S5"], "expected": "NOT_REFLECTED", "evidence": ["S5"] } ] }""";
        StubClient client = new StubClient(r -> "testgen_case".equals(r.schemaName()) ? t1 : route(r));
        TestGenEngine.Result r = TestGenEngineTest.generate(TestGenFixtures.vacctIssue(), ai(p, client, null, new ArrayList<>()));
        Spec.Scenario s = r.scenario();
        Spec.Case missing = s.getCases().stream().filter(c -> "금액 누락 시 오류".equals(c.getTcName())).findFirst().orElseThrow();
        assertThat(missing.getTcKey()).isEqualTo("E:amount:REQUIRED");
        Map<String, Object> input = missing.getSteps().stream().filter(st -> st.getInput() != null).findFirst().orElseThrow().getInput();
        assertThat(input).doesNotContainKey("amount");          // the omission the name promises is applied
        assertThat(s.getCases()).extracting(Spec.Case::getTcName).doesNotContain("알 수 없는 오류 처리");
        assertThat(r.warnings()).anyMatch(w -> w.contains("입력 변형") && w.contains("알 수 없는 오류 처리"));
    }

    @Test
    void groundingViolationOfEveryCaseFallsBack() {
        AnalyzerProperties p = casesFormat();
        StubClient client = new StubClient(r -> "testgen_case".equals(r.schemaName())
                ? "{\"scenarioDesc\":\"x\",\"cases\":[{\"type\":\"NORMAL\",\"name\":\"n\",\"purpose\":\"p\",\"expected\":\"REFLECTED\",\"evidence\":[\"S99\"]}]}"
                : route(r));
        TestGenEngine.Result r = TestGenEngineTest.generate(TestGenFixtures.vacctIssue(), ai(p, client, null, new ArrayList<>()));
        assertThat(r.scenario().getCases().get(0).getSource()).isEqualTo("RULE");
        assertThat(r.warnings()).anyMatch(w -> w.contains("T1 규칙 후보로 대체"));
    }
}
