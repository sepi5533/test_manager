package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.BusinessRules.Rule;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;

class BusinessRulesTest {

    private static Rule rule(String op, String value) {
        return new Rule("CODE", "action", op, value, null, "if (\"" + value + "\".equals(action))");
    }

    private static BranchHint hint(String kind, String path, String op, String value) {
        return new BranchHint("B1", kind, path, path, op, value, 1, "x");
    }

    @Test
    void aRuleIsAnInputComparedWithAValue() {
        List<Rule> l = BusinessRules.rules(List.of(hint("DYN_SQL", "kind", "=", "ALL"), hint("ALLOWED", "kind", "=", "ALL"), hint("DYN_SQL", "kind", "!=", ""), hint("DYN_SQL", null, "=", "Y"),
                hint("VALIDATOR", null, null, null), hint("THRESHOLD", "page", ">", "100")));
        assertThat(l).extracting(r -> r.kind() + " " + r.path() + r.op() + r.value()).containsExactly("ALLOWED kind=ALL", "THRESHOLD page>100"); // the kind that says most
    }

    @Test
    void inputSatisfiesTheCondition() {
        assertThat(BusinessRules.satisfied(rule("=", "REJECT"), Map.of("action", "REJECT"))).isTrue();
        assertThat(BusinessRules.satisfied(rule("=", "REJECT"), Map.of("action", "reject"))).isFalse();
        assertThat(BusinessRules.satisfied(rule("!=", "REJECT"), Map.of("action", "APPROVE"))).isTrue();
        assertThat(BusinessRules.satisfied(rule("=", "REJECT"), Map.of("id", "1"))).isNull(); // the case leaves it out: it says nothing
        assertThat(BusinessRules.satisfied(new Rule("CODE", "action", "=", "asc", null, "\"asc\".equalsIgnoreCase(action)"), Map.of("action", "ASC"))).isTrue();
    }

    @Test
    void numbersAreComparedAsNumbers() {
        assertThat(BusinessRules.satisfied(rule(">", "100"), Map.of("action", 100001))).isTrue();
        assertThat(BusinessRules.satisfied(rule(">", "100"), Map.of("action", "99"))).isFalse();
        assertThat(BusinessRules.satisfied(rule("<=", "1"), Map.of("action", "1.0"))).isTrue();
        assertThat(BusinessRules.satisfied(rule(">", "100"), Map.of("action", "many"))).isFalse();
    }

    @Test
    void valuesInsideListsAndObjectsAreFound() {
        Rule r = new Rule("CODE", "items[0].draft.level", "=", "2", null, null);
        assertThat(BusinessRules.satisfied(r, Map.of("items", List.of(Map.of("draft", Map.of("level", 1)), Map.of("draft", Map.of("level", 2)))))).isTrue();
        assertThat(BusinessRules.satisfied(r, Map.of("items", List.of()))).isNull();
    }

    @Test
    void theLineOfTheConditionIsFoundInTheMethod() {
        assertThat(BusinessRules.line("void a() {\n  int x;\n  if (a > 1) throw b;\n}", 10, "if (a > 1) throw b;")).isEqualTo(12);
        assertThat(BusinessRules.line("void a() {}", 10, "gone")).isEqualTo(10);
        assertThat(BusinessRules.columnName("draft.sanctnSttusCdId")).isEqualTo("SANCTN_STTUS_CD_ID");
    }
}
