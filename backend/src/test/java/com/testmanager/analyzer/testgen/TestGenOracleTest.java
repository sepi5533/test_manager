package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.persist.SpecRepository;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.testgen.service.TestSpecService;
import com.testmanager.analyzer.userflow.HitlException;

/**
 * V7 schema and the step-4 MyBatis statements against Oracle (step4 21.2): store a generated spec, edit
 * header / case / steps / queries with lock versions, confirm (snapshot), reopen, confirm again, diff,
 * edit log, READY list and export, biz-code rules, retire. Uses a random project and biz code and removes
 * its rows afterwards. Opt-in: ./mvnw test -Dit.oracle=true -Dtest=TestGenOracleTest
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "it.oracle", matches = "true")
class TestGenOracleTest {

    static final String PROJECT = "IT_TG_" + ThreadLocalRandom.current().nextInt(100000, 999999);
    static final String BIZ = "ITG" + ThreadLocalRandom.current().nextInt(10000, 99999);
    static final String U = "it-user";
    static JdbcTemplate cleanupJdbc;
    static final List<String> scenarioIds = new ArrayList<>();

    @Autowired
    TestSpecService specs;
    @Autowired
    SpecRepository repo;
    @Autowired
    TestSpecMapper mapper;
    @Autowired
    IdAllocator ids;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PlatformTransactionManager txm;

    String store() {
        Spec.Scenario s = TestGenEngineTest.generate(TestGenFixtures.vacctIssue(), TestGenEngineTest.ruleAi(new AnalyzerProperties())).scenario();
        s.setProjectCode(PROJECT);
        s.setBizCode(BIZ);
        cleanupJdbc = jdbc;
        return new TransactionTemplate(txm).execute(st -> {
            int no = ids.nextScenarioNo(PROJECT, BIZ);
            s.setScenarioNo(no);
            s.setScenarioId(IdAllocator.scenarioId(BIZ, no));
            s.setStatus("DRAFT");
            s.setRegId(U);
            s.setModId(U);
            int floor = 0;
            for (Spec.Case c : s.getCases()) {
                int n = ids.nextCaseNo(PROJECT, s.getScenarioId(), floor);
                floor = n;
                c.setTcNo(n);
                c.setTcId(IdAllocator.tcId(BIZ, s.getScenarioId(), n));
                c.setScenarioId(s.getScenarioId());
                c.setNewYn("N");
            }
            s.setValidation(SpecValidator.validate(s).toMap());
            mapper.insertScenario(s);
            s.getCases().forEach(c -> repo.insertCase(c, U));
            scenarioIds.add(s.getScenarioId());
            return s.getScenarioId();
        });
    }

    static long lv(Map<String, Object> m) {
        return ((Number) m.get("lockVersion")).longValue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void specLifecycleOnOracle() {
        String id = store();
        Map<String, Object> d = specs.detail(id);
        Map<String, Object> sc = (Map<String, Object>) d.get("scenario");
        List<Map<String, Object>> cases = (List<Map<String, Object>>) d.get("cases");
        assertThat(cases).isNotEmpty();
        long lock = ((Number) sc.get("lockVersion")).longValue();
        Spec.Scenario loaded = repo.load(id);
        assertThat(loaded.getCases()).hasSameSizeAs(cases);
        assertThat(loaded.getCases().get(0).getSteps()).isNotEmpty();
        assertThat(((Map<String, Object>) specs.list(PROJECT, null, null, null, null, 0, 50)).get("total")).isEqualTo(1L);

        // header, stale lock
        lock = lv(specs.updateScenario(id, new LinkedHashMap<>(Map.of("scenarioName", "IT 가상계좌 발급", "lockVersion", lock)), U));
        long stale = lock - 1;
        assertThatThrownBy(() -> specs.updateScenario(id, new LinkedHashMap<>(Map.of("bizDesc", "x", "lockVersion", stale)), U))
                .isInstanceOf(HitlException.class);

        // case add / update
        Map<String, Object> add = specs.addCase(id, new LinkedHashMap<>(Map.of("tcName", "직접 추가 TC", "lockVersion", lock,
                "copyStepsFrom", cases.get(0).get("tcId"))), U);
        lock = lv(add);
        String userTc = (String) add.get("tcId");
        assertThat(repo.loadCase(userTc).getSteps()).isNotEmpty();
        String tc1 = (String) cases.get(0).get("tcId");
        lock = lv(specs.updateCase(tc1, new LinkedHashMap<>(Map.of("tcName", "정상 발급 (IT)", "testerId", "kim", "lockVersion", lock)), U));

        // steps: keep order, edit a description, append a USER step
        Spec.Case c1 = repo.loadCase(tc1);
        List<Map<String, Object>> steps = new ArrayList<>();
        for (Spec.Step st : c1.getSteps()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("origStepSeq", st.getStepSeq());
            m.put("actionKind", st.getActionKind());
            m.put("actionDesc", st.getStepSeq() == 1 ? st.getActionDesc() + " (IT)" : st.getActionDesc());
            m.put("expectedDesc", st.getExpectedDesc());
            steps.add(m);
        }
        steps.add(new LinkedHashMap<>(Map.of("actionKind", "VERIFY_UI", "actionDesc", "결과 화면 확인")));
        Map<String, Object> saved = specs.saveSteps(tc1, new LinkedHashMap<>(Map.of("steps", steps, "lockVersion", lock)), U);
        lock = lv(saved);
        Spec.Case after = repo.loadCase(tc1);
        assertThat(after.getSteps()).hasSize(c1.getSteps().size() + 1);
        assertThat(after.getSteps().get(after.getSteps().size() - 1).getSource()).isEqualTo("USER");
        int qCount = after.getSteps().stream().mapToInt(s -> s.getQueries().size()).sum();
        assertThat(qCount).isEqualTo(c1.getSteps().stream().mapToInt(s -> s.getQueries().size()).sum());

        // queries of the first step that has one: edit SQL, guard result stored
        Spec.Step qs = after.getSteps().stream().filter(s -> !s.getQueries().isEmpty()).findFirst().orElseThrow();
        Spec.Query q = qs.getQueries().get(0);
        Map<String, Object> qm = new LinkedHashMap<>();
        qm.put("origQuerySeq", q.getQuerySeq());
        qm.put("verifyKind", q.getVerifyKind());
        qm.put("targetTable", q.getTargetTable());
        qm.put("verifySql", q.getVerifySql() == null ? null : q.getVerifySql().replace("SELECT ", "SELECT /* IT */ "));
        qm.put("bind", q.getBind());
        qm.put("expected", q.getExpected());
        qm.put("expectedResult", q.getExpectedResult());
        Map<String, Object> qr = specs.saveQueries(tc1, qs.getStepSeq(), new LinkedHashMap<>(Map.of("queries", List.of(qm), "lockVersion", lock)), U);
        lock = lv(qr);
        Spec.Query q2 = repo.loadCase(tc1).getSteps().get(qs.getStepSeq() - 1).getQueries().get(0);
        assertThat(q2.getSqlSource()).isEqualTo("USER");
        assertThat(q2.getGuardStatus()).isIn("OK", "REJECTED");

        // confirm v1
        Map<String, Object> v = specs.validate(id);
        assertThat(v).containsKeys("errorCount", "warningCount");
        if (((Number) v.get("errorCount")).intValue() == 0) {
            Map<String, Object> c = specs.confirm(id, new LinkedHashMap<>(Map.of("lockVersion", lock, "memo", "IT v1", "acknowledgeWarnings", true)), U);
            assertThat(c.get("specVersion")).isEqualTo(1);
            assertThat(specs.versions(id)).hasSize(1);
            assertThat(specs.version(id, 1)).containsKey("cases");
            assertThat(specs.readyCases(PROJECT, null, null, null, 0, 100)).isNotEmpty();
            assertThat(specs.export(tc1)).containsKeys("steps", "expressions");

            // reopen, edit, confirm v2, diff
            lock = repo.load(id).getLockVersion();
            lock = lv(specs.startEdit(id, lock, U));
            lock = lv(specs.updateCase(tc1, new LinkedHashMap<>(Map.of("purpose", "IT 목적 변경", "lockVersion", lock)), U));
            Map<String, Object> c2 = specs.confirm(id, new LinkedHashMap<>(Map.of("lockVersion", lock, "acknowledgeWarnings", true)), U);
            assertThat(c2.get("specVersion")).isEqualTo(2);
            Map<String, Object> diff = specs.diff(id, 2, 1);
            assertThat((List<Map<String, Object>>) diff.get("cases")).anyMatch(r -> "CHANGED".equals(r.get("status")) && tc1.equals(r.get("tcId")));

            // retire (confirmed once)
            assertThat(specs.delete(id, U)).isFalse();
            assertThat(repo.load(id).getStatus()).isEqualTo("RETIRED");
        } else {
            // spec has validation errors on this fixture: delete before ever confirmed
            assertThat(specs.delete(id, U)).isTrue();
        }
        assertThat(specs.editLog(id)).isNotEmpty().anyMatch(r -> "TC_ADD".equals(r.get("field")));
    }

    @Test
    void bizCodeRulesRoundTrip() {
        cleanupJdbc = jdbc;
        List<Map<String, Object>> rules = List.of(
                new LinkedHashMap<>(Map.of("bizCode", BIZ, "bizName", "IT", "matchType", "URL_PREFIX", "matchValue", "/api/v1/vacct", "priority", 10)));
        assertThat(specs.replaceBizCodes(PROJECT, rules, U)).hasSize(1);
        assertThat(specs.bizCodes(PROJECT)).extracting(m -> m.get("bizCode")).containsExactly(BIZ);
        assertThat(specs.previewBizCodes(PROJECT)).isEmpty();          // no confirmed flows in the IT project
        assertThatThrownBy(() -> specs.replaceBizCodes(PROJECT, List.of(Map.of("bizCode", "bad code!", "matchType", "URL_PREFIX",
                "matchValue", "/x")), U)).isInstanceOf(RuntimeException.class);
    }

    @AfterAll
    static void cleanup() {
        if (cleanupJdbc == null) {
            return;
        }
        for (String id : scenarioIds) {
            cleanupJdbc.update("DELETE FROM TB_TEST_SPEC_EDIT_LOG WHERE SCENARIO_ID = ?", id);
            cleanupJdbc.update("DELETE FROM TB_TEST_SPEC_SNAPSHOT WHERE SCENARIO_ID = ?", id);
            cleanupJdbc.update("DELETE FROM TEST_CASE_SPEC WHERE SCENARIO_ID = ?", id);
            cleanupJdbc.update("DELETE FROM TEST_SCENARIO_MASTER WHERE SCENARIO_ID = ?", id);
        }
        cleanupJdbc.update("DELETE FROM TB_TEST_ID_SEQ WHERE PROJECT_CODE = ?", PROJECT);
        cleanupJdbc.update("DELETE FROM TB_TEST_BIZ_CODE WHERE PROJECT_CODE = ?", PROJECT);
    }
}
