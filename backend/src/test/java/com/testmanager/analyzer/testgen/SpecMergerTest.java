package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecMerger;
import com.testmanager.analyzer.testgen.naming.IdAllocator;

/** Regeneration merge, each row of step4 12.3. */
class SpecMergerTest {

    static Spec.Scenario stored() {
        Spec.Scenario s = TestGenEngineTest.generate(TestGenFixtures.vacctIssue(), TestGenEngineTest.ruleAi(new AnalyzerProperties())).scenario();
        TestGenEngineTest.assignIds(s);
        s.setLockVersion(7);
        s.setSpecVersion(1);
        s.setStatus("READY");
        // JSON round trip, as when read back from the DB
        return JsonUtil.fromJson(JsonUtil.toJson(s), Spec.Scenario.class);
    }

    static Spec.Scenario regenerated(TestGenFacts f) {
        return TestGenEngineTest.generate(f, TestGenEngineTest.ruleAi(new AnalyzerProperties())).scenario();
    }

    @Test
    void requirementIdSetByPersonIsKeptAndTcsFollowIt() {
        Spec.Scenario old = stored();
        old.getHeader().put("reqId", "BE-Vacct, FE-VAC_000001"); // typed by a person; ORIGIN_JSON keeps the generated null
        old.getCases().forEach(c -> c.getHeader().put("reqId", "BE-Vacct, FE-VAC_000001"));
        old.getCases().get(0).getHeader().put("reqId", "FE-ONLY-THIS"); // TC-level override
        Spec.Scenario gen = regenerated(TestGenFixtures.vacctIssue());
        AtomicInteger next = new AtomicInteger(100);
        Spec.Scenario m = SpecMerger.merge(old, gen, () -> {
            int n = next.incrementAndGet();
            return new String[] {IdAllocator.tcId("VACCT", "VACCT_001", n), String.valueOf(n)};
        }).scenario();
        assertThat(m.getHeader()).containsEntry("reqId", "BE-Vacct, FE-VAC_000001");
        assertThat(m.getCases().get(0).getHeader()).containsEntry("reqId", "FE-ONLY-THIS");
        assertThat(m.getCases().subList(1, m.getCases().size())).allSatisfy(c -> assertThat(c.getHeader()).containsEntry("reqId", "BE-Vacct, FE-VAC_000001"));
    }

    @Test
    void personEditsAreKeptAndIdsStay() {
        Spec.Scenario old = stored();
        old.setScenarioName("가상계좌 발급 (수정)");
        Spec.Case normal = old.getCases().get(0);
        normal.setTcName("정상 발급 - 담당자 수정");
        normal.setTesterId("kim");
        normal.getSteps().get(0).getInput().put("courtCode", "BUSAN_TEST");
        Spec.Query q = normal.getSteps().get(1).getQueries().get(0);
        q.setVerifySql(q.getVerifySql().replace("SELECT ACCT_NO,", "SELECT ACCT_NO, REG_DT,"));
        q.setSqlSource("USER");
        normal.getSteps().add(userStep());
        old.getCases().forEach(c -> c.setEverReadyYn("Y"));

        Spec.Scenario gen = regenerated(TestGenFixtures.vacctIssue());
        AtomicInteger next = new AtomicInteger(100);
        SpecMerger.Result r = SpecMerger.merge(old, gen, () -> {
            int n = next.incrementAndGet();
            return new String[] {IdAllocator.tcId("VACCT", "VACCT_001", n), String.valueOf(n)};
        });
        Spec.Scenario m = r.scenario();
        assertThat(m.getScenarioId()).isEqualTo("VACCT_001");
        assertThat(m.getStatus()).isEqualTo("DRAFT");
        assertThat(m.getStaleYn()).isEqualTo("N");
        assertThat(m.getScenarioName()).isEqualTo("가상계좌 발급 (수정)");
        Spec.Case mn = m.getCases().get(0);
        assertThat(mn.getTcId()).isEqualTo("VACCT_VACCT_001_CASE_01");
        assertThat(mn.getTcName()).isEqualTo("정상 발급 - 담당자 수정");
        assertThat(mn.getTesterId()).isEqualTo("kim");
        assertThat(mn.getSteps().get(0).getInput()).containsEntry("courtCode", "BUSAN_TEST");
        assertThat(mn.getSteps().get(1).getQueries().get(0).getVerifySql()).contains("REG_DT");
        assertThat(mn.getSteps().get(mn.getSteps().size() - 1).getSource()).isEqualTo("USER");
        assertThat(r.report()).containsEntry("added", 0).containsEntry("retired", 0);
        assertThat((int) r.report().get("keptEdited")).isGreaterThanOrEqualTo(1);
        assertThat(r.deletedTcIds()).isEmpty();
    }

    @Test
    void vanishedCasesAreRetiredOrDeletedAndNewOnesMarked() {
        Spec.Scenario old = stored();
        old.getCases().forEach(c -> c.setEverReadyYn("N"));
        Spec.Case confirmedOnce = old.getCases().stream().filter(c -> c.getTcKey().endsWith(":EXT_FAIL")).findFirst().orElseThrow();
        confirmedOnce.setEverReadyYn("Y");
        Spec.Case user = new Spec.Case();
        user.setTcId("VACCT_VACCT_001_CASE_50");
        user.setTcNo(50);
        user.setTcKey("U:1");
        user.setTcName("직접 추가");
        user.setTcType("NORMAL");
        user.setStatus("READY");
        old.getCases().add(user);

        // new flow version: the court call and the validator are gone, the amount threshold too
        TestGenFacts f = TestGenFixtures.vacctIssue();
        f.getSteps().removeIf(s -> s.stepSeq() == 6 || s.stepSeq() == 3);
        f.getSnippets().clear();
        String dto = "com.example.vacct.dto.IssueReq";
        List<TestGenFacts.Field> fields = new ArrayList<>(f.getTypeFields().get(dto));
        fields.add(new TestGenFacts.Field(dto, 4, "memo", null, "String", "java.lang.String", false, null,
                List.of(Map.of("name", "Size", "attrs", Map.of("max", List.of("100")))), null));
        f.getTypeFields().put(dto, fields);
        Spec.Scenario gen = regenerated(f);
        AtomicInteger next = new AtomicInteger(60);
        SpecMerger.Result r = SpecMerger.merge(old, gen, () -> {
            int n = next.incrementAndGet();
            return new String[] {IdAllocator.tcId("VACCT", "VACCT_001", n), String.valueOf(n)};
        });
        Spec.Scenario m = r.scenario();
        Spec.Case retired = m.getCases().stream().filter(c -> c.getTcId().equals(confirmedOnce.getTcId())).findFirst().orElseThrow();
        assertThat(retired.getStatus()).isEqualTo("RETIRED");
        assertThat(r.deletedTcIds()).isNotEmpty();
        assertThat(m.getCases()).anyMatch(c -> "U:1".equals(c.getTcKey()) && "DRAFT".equals(c.getStatus()));
        Spec.Case added = m.getCases().stream().filter(c -> "B:memo:MAX".equals(c.getTcKey())).findFirst().orElseThrow();
        assertThat(added.getNewYn()).isEqualTo("Y");
        assertThat(added.getTcId()).isEqualTo("VACCT_VACCT_001_CASE_61");
        assertThat((List<?>) r.report().get("removedKeys")).isNotEmpty();
    }

    static Spec.Step userStep() {
        Spec.Step s = new Spec.Step();
        s.setActionKind("VERIFY_UI");
        s.setActionDesc("발급 결과 화면 확인");
        s.setSource("USER");
        return s;
    }
}
