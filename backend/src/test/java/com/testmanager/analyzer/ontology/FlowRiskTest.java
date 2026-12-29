package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.ontology.FlowRisk.Size;
import com.testmanager.analyzer.ontology.OntologyGraph.Entity;
import com.testmanager.analyzer.ontology.OntologyRiskService.Risk;
import com.testmanager.analyzer.ontology.TestTechniques.Need;

/** Stage 8: complexity, likelihood and final risk, the techniques a rule needs, and which of them the test cases lack (CQ-16). */
class FlowRiskTest {

    private final FlowRisk.Policy policy = FlowRisk.Policy.defaults();

    /** Flows of 리스크기준표_검증거래목록.xlsx with the score the workbook gives them. */
    @Test
    void theScoreIsTheOneOfTheWorkbook() {
        assertThat(policy.score(new Size(2, 5, 14, 1, 0, 0))).isEqualTo(5.0);
        assertThat(policy.score(new Size(4, 7, 129, 3, 1, 0))).isEqualTo(26.7);
        assertThat(policy.score(new Size(10, 10, 14, 3, 0, 2))).isEqualTo(30.0);
        assertThat(policy.score(new Size(21, 9, 22, 7, 4, 1))).isEqualTo(60.0);
        assertThat(policy.score(new Size(37, 26, 31, 13, 7, 4))).isEqualTo(91.7);
        assertThat(policy.score(new Size(0, 0, 0, 0, 0, 0))).isZero();
        assertThat(policy.score(new Size(99, 99, 99, 99, 99, 99))).isEqualTo(100.0);
    }

    @Test
    void likelihoodIsTheComplexityUnlessThereIsADefect() {
        assertThat(List.of(policy.likelihood(0, 29.9), policy.likelihood(0, 30), policy.likelihood(0, 59.9), policy.likelihood(0, 60))).containsExactly("L", "M", "M", "H");
        assertThat(policy.likelihood(1, 0)).isEqualTo("H");
    }

    @Test
    void theRegisteredPolicyIsTheDefaultOfTheCode() throws Exception {
        String sql = new String(getClass().getResourceAsStream("/db/migration/V47__ontology_complexity_likelihood.sql").readAllBytes(), StandardCharsets.UTF_8);
        String json = sql.substring(sql.indexOf("'{\"name\"") + 1, sql.indexOf("}}}'") + 3);
        assertThat(FlowRisk.Policy.of(JsonUtil.toMap(json), policy.table(), Map.of())).isEqualTo(policy);
    }

    @Test
    void aPolicyOfTheFirstVersionIsNotReadAsScores() {
        assertThat(FlowRisk.Policy.of(Map.of("branches", 20, "high", 2, "medium", 1), policy.table(), Map.of())).isEqualTo(policy);
    }

    @Test
    void theReasonNamesWhatGivesPoints() {
        Risk r = new Risk("k", "n", "H", "why", "H", false, new Size(4, 7, 129, 3, 1, 0), 26.7, 0, 3, "L", "M", "{}", null, null, null);
        assertThat(OntologyRiskService.signs(r, policy)).containsExactly("기능 복잡도 26.7점 (SQL 복잡도 129, SQL 3, 변경하는 테이블 1)");
        assertThat(OntologyRiskService.signs(risk("H", "L", true, "H"), policy).get(0)).startsWith("이전 기준으로 산정함");
    }

    @Test
    void sqlComplexityCountsJoinsSubqueriesConditionsAndFunctions() {
        assertThat(SqlComplexity.of("SELECT A.X, NVL(B.Y, 0) FROM TA A INNER JOIN TB B ON A.I = B.I LEFT OUTER JOIN TC C ON C.I = B.I WHERE A.X IN (1, 2)")).isEqualTo(3);
        assertThat(SqlComplexity.of("SELECT 1 FROM TA A, TB B, (SELECT X, Y FROM TC) C WHERE A.I IN (SELECT I FROM TD)")).isEqualTo(4);
        assertThat(SqlComplexity.of("SELECT CASE WHEN X = 1 THEN 'A' WHEN X = 2 THEN 'B' END FROM T")).isEqualTo(2);
        assertThat(SqlComplexity.of("INSERT INTO T (A, B) VALUES (#{a}, TO_DATE(#{b}, 'JOIN (SELECT'))")).isEqualTo(1);
        assertThat(SqlComplexity.of("/* A JOIN B, NVL(X) */ WITH W AS (SELECT 1 FROM DUAL) SELECT * FROM W")).isEqualTo(1);
        assertThat(SqlComplexity.of("MERGE INTO T USING S ON (T.I = S.I) WHEN MATCHED THEN UPDATE SET X = 1 WHEN NOT MATCHED THEN INSERT (I) VALUES (S.I)")).isZero();
        assertThat(SqlComplexity.of(null)).isZero();
    }

    @Test
    void riskComesFromTheTable() {
        assertThat(List.of(policy.risk("H", "H"), policy.risk("H", "M"), policy.risk("H", "L"))).containsExactly("H", "H", "M");
        assertThat(List.of(policy.risk("M", "H"), policy.risk("M", "M"), policy.risk("M", "L"))).containsExactly("H", "M", "L");
        assertThat(List.of(policy.risk("L", "H"), policy.risk("L", "M"), policy.risk("L", "L"))).containsExactly("M", "L", "L");
    }

    @Test
    void branchesAreCountedOutsideCommentsTextsAndGenerics() {
        assertThat(FlowRisk.branches("if (a && b) { x = c ? 1 : 2; } // if (d)\nString s = \"if && ?\"; List<?> l; Map<?, ? extends T> m;")).isEqualTo(3);
        assertThat(FlowRisk.branches(null)).isZero();
    }

    @Test
    void aProposalThatChangedAfterTheDecisionIsReviewed() {
        assertThat(risk("H", "L", true, "H").reviewRequired()).isFalse();
        assertThat(risk("M", "L", true, "H").reviewRequired()).isTrue();
        assertThat(risk("M", "M", false, null).reviewRequired()).isFalse();
    }

    private static Risk risk(String proposed, String impact, boolean confirmed, String decidedOn) {
        return new Risk("k", "n", proposed, "why", impact, confirmed, new Size(0, 0, 0, 0, 0, 0), null, 0, 0, "L", "L", "{}", decidedOn, null, null);
    }

    @Test
    void onlyLoweringNeedsApproval() {
        assertThat(OntologyRiskService.lower("L", "H")).isTrue();
        assertThat(OntologyRiskService.lower("H", "M")).isFalse();
        assertThat(OntologyRiskService.lower("M", "M")).isFalse();
    }

    @Test
    void meaningsAreStoredTogetherButNoChangeStandsAlone() {
        assertThat(OntologyRiskService.value(List.of("STATE", "DATA", "STATE"))).isEqualTo("DATA,STATE");
        assertThat(OntologyRiskService.value(List.of())).isNull();
        assertThatThrownBy(() -> OntologyRiskService.value(List.of("NONE", "DATA"))).isInstanceOf(AnalyzerException.class);
        assertThatThrownBy(() -> OntologyRiskService.value(List.of("UNKNOWN"))).isInstanceOf(AnalyzerException.class);
    }

    // ------------------------------------------------------------------ techniques

    private static List<String> needs(String kind, String path, String op, boolean combined, boolean writes) {
        return TestTechniques.needed(new TestTechniques.Rule(kind, path, op, "1", "f:1"), combined, writes).stream().map(Need::technique).toList();
    }

    @Test
    void theRuleSaysWhichTechniquesItNeeds() {
        assertThat(needs("ALLOWED", "kind", "=", false, true)).containsExactly("EP");
        assertThat(needs("THRESHOLD", "pageNo", ">", false, true)).containsExactly("EP", "BVA");
        assertThat(needs("CONDITIONAL", "kind", "=", false, false)).containsExactly("EP", "DT");
        assertThat(needs("CODE", "sttusCdId", "=", true, true)).containsExactly("EP", "DT", "ST");
        assertThat(needs("CODE", "sttusCdId", "=", false, false)).containsExactly("EP"); // a search by state changes nothing
    }

    @Test
    void conditionsStandTogetherOnlyWhenBothMustHold() {
        assertThat(TestTechniques.together("if (a > 1 && b < 2)")).isTrue();
        assertThat(TestTechniques.together("if (a > 1 || b < 2)")).isFalse();
        assertThat(TestTechniques.together("if (a != null && a > 1)")).isFalse();
    }

    @Test
    void theEdgeIsTheDistanceFromTheLimit() {
        BusinessRules.Rule r = new BusinessRules.Rule("THRESHOLD", "page", ">", "100", null, "x");
        assertThat(BusinessRules.edge(r, Map.of("page", 101))).isEqualTo(1);
        assertThat(BusinessRules.edge(r, Map.of("page", "100"))).isZero();
        assertThat(BusinessRules.edge(r, Map.of("page", 99))).isEqualTo(-1);
        assertThat(BusinessRules.edge(r, Map.of("page", 50))).isNull();
        assertThat(BusinessRules.edge(r, Map.of())).isNull();
        assertThat(BusinessRules.edge(new BusinessRules.Rule("CODE", "page", "=", "100", null, "x"), Map.of("page", 100))).isNull();
    }

    // ------------------------------------------------------------------ CQ-16

    private final List<Entity> entities = new ArrayList<>();
    private final List<Object[]> links = new ArrayList<>();
    private final Entity flow = add("TransactionFlow", "flow:s:F", Map.of());
    private final Entity rule = add("BusinessRule", "rule:s:F|page|>|100", Map.of("path", "page"));

    private Entity add(String cls, String key, Map<String, Object> props) {
        Entity e = new Entity(entities.size() + 1, cls, key, key, props);
        entities.add(e);
        return e;
    }

    private void link(String rel, Entity a, Entity b, String q, String status) {
        links.add(new Object[] {rel, a.id(), b.id(), q, "HIGH", status});
    }

    private Entity needs(String technique) {
        Entity t = add("TestTechnique", "technique:t:" + technique, Map.of());
        link("requiresTechnique", rule, t, "-", "DERIVED");
        return t;
    }

    private Entity testCase(String source) {
        Entity t = add("TestCase", "testcase:*:T" + entities.size(), Map.of("status", "READY", "source", source));
        link("exercisesRule", t, rule, "VIOLATED", "DERIVED");
        return t;
    }

    @SuppressWarnings("unchecked")
    private String status(Map<String, Set<Integer>> edges, String risk) {
        if (links.stream().noneMatch(l -> "governsFlow".equals(l[0]))) {
            link("governsFlow", rule, flow, "-", "DERIVED");
        }
        Map<String, Object> r = OntologyRiskService.missingTechniques(new OntologyGraph(entities, links), new HashMap<>(), "ALL", false, edges, Map.of("F", risk), Map.of("H", 3, "M", 2, "L", 2));
        List<Map<String, Object>> rows = (List<Map<String, Object>>) r.get("rules");
        return rows.isEmpty() ? r.get("answer") + "" : r.get("answer") + " " + rows.get(0).get("status");
    }

    @Test
    void aRuleWithoutATestCaseLacksTheTechnique() {
        needs("EP");
        assertThat(status(Map.of(), "L")).isEqualTo("있음 NO_TEST");
    }

    @Test
    void theTechniqueMustBeAppliedToTheInputOfTheRule() {
        Entity ep = needs("EP");
        Entity tc = testCase("RULE");
        link("appliesTechnique", tc, ep, "size", "CANDIDATE");
        assertThat(status(Map.of(), "L")).isEqualTo("있음 MISSING");
        link("appliesTechnique", tc, ep, "page", "CANDIDATE");
        assertThat(status(Map.of(), "L")).isEqualTo("없음 확인");
    }

    @Test
    void boundaryValuesAreCountedAgainstTheRiskOfTheFlow() {
        needs("BVA");
        testCase("RULE");
        Map<String, Set<Integer>> two = Map.of("F|page|>|100", Set.of(0, 1));
        assertThat(status(two, "H")).isEqualTo("있음 WEAK");
        assertThat(status(two, "M")).isEqualTo("없음 확인");
    }

    @Test
    void aCaseAPersonWroteIsNotJudged() {
        needs("DT");
        testCase("USER");
        assertThat(status(Map.of(), "H")).isEqualTo("판단 불가 UNKNOWN");
    }

    @Test
    void withoutRulesNothingCanBeTold() {
        assertThat(OntologyRiskService.missingTechniques(new OntologyGraph(entities, links), Map.of(), "ALL", false, Map.of(), Map.of(), Map.of())).containsEntry("loaded", false).containsEntry("answer", "판단 불가");
    }
}
