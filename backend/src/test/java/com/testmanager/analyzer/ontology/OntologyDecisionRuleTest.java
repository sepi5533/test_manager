package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.JsonUtil;

class OntologyDecisionRuleTest {

    @Test
    void decisionsFollowTheStateOfTheRelation() {
        assertThat(OntologyDecisionService.refusal("CONFIRM", "CANDIDATE", false)).isNull();
        assertThat(OntologyDecisionService.refusal("CONFIRM", "REVIEW_REQUIRED", true)).isNull();
        assertThat(OntologyDecisionService.refusal("CONFIRM", "ASSERTED", false)).contains("후보");
        assertThat(OntologyDecisionService.refusal("REJECT", "ASSERTED", false)).isNull(); // the analyzer can be wrong
        assertThat(OntologyDecisionService.refusal("REJECT", "DERIVED", false)).isNotNull();
        assertThat(OntologyDecisionService.refusal("REJECT", "CONFIRMED", true)).contains("취소");
        assertThat(OntologyDecisionService.refusal("CANCEL", "REJECTED", true)).isNull();
        assertThat(OntologyDecisionService.refusal("CANCEL", "CANDIDATE", false)).isNotNull();
        assertThat(OntologyDecisionService.refusal("DELETE", "CANDIDATE", false)).isNotNull();
    }

    @Test
    void aCancelledDecisionGivesBackWhatTheAnalyzerFound() {
        assertThat(OntologyDecisionService.after("CONFIRM", "CANDIDATE")).isEqualTo("CONFIRMED");
        assertThat(OntologyDecisionService.after("REJECT", "ASSERTED")).isEqualTo("REJECTED");
        assertThat(OntologyDecisionService.after("CANCEL", "ASSERTED")).isEqualTo("ASSERTED");
        assertThat(OntologyDecisionService.after("CANCEL", null)).isEqualTo("CANDIDATE"); // added by a person
    }

    /** Gaps, records and the structure are not decided on: rejecting a gap would turn "판단 불가" into "영향 없음". */
    @Test
    void onlyRelationsOfTheCodeAreDecided() {
        assertThat(OntologySchema.RELATIONS.keySet()).containsAll(OntologyDecisionService.DECIDABLE);
        assertThat(OntologyDecisionService.DECIDABLE).containsAll(OntologyDecisionService.PROPOSABLE).doesNotContain("limitsAnalysisOf", "verifiesFlow", "executesCase", "revealsDefect")
                .doesNotContainAnyElementsOf(OntologySchema.EVENT_RELATIONS).doesNotContainAnyElementsOf(OntologyLoadService.ONE_SOURCE);
    }

    @Test
    void whatAPersonConfirmedIsSure() {
        assertThat(OntologyGraph.strength("LOW", "CONFIRMED")).isEqualTo("HIGH");
        assertThat(OntologyGraph.strength("LOW", "REVIEW_REQUIRED")).isEqualTo("MEDIUM");
        assertThat(OntologyGraph.strength("HIGH", "REVIEW_REQUIRED")).isEqualTo("HIGH");
        assertThat(OntologyGraph.strength("LOW", "CANDIDATE")).isEqualTo("LOW");
    }

    @Test
    void valuesStayInTheirRange() {
        Map<String, Object> depth = JsonUtil.toMap("{\"managed\":true,\"value\":8,\"min\":1,\"max\":30}");
        assertThat(OntologyRuleService.invalid(depth, new BigDecimal("10"))).isNull();
        assertThat(OntologyRuleService.invalid(depth, new BigDecimal("8.0"))).contains("같습니다");
        assertThat(OntologyRuleService.invalid(depth, new BigDecimal("8.5"))).contains("정수");
        assertThat(OntologyRuleService.invalid(depth, new BigDecimal("31"))).contains("30");
        assertThat(OntologyRuleService.invalid(depth, null)).isNotNull();
        assertThat(OntologyRuleService.invalid(JsonUtil.toMap("{\"managed\":true,\"value\":0.3,\"min\":0.01,\"max\":1}"), new BigDecimal("0.5"))).isNull();
        assertThat(OntologyRuleService.invalid(JsonUtil.toMap("{\"implementedBy\":\"HeaderBuilder\"}"), BigDecimal.ONE)).contains("HeaderBuilder");
    }

    @Test
    void aDraftIsApprovedAfterACurrentPreviewAndTheReviewOfTheBusiness() {
        Map<String, Object> now = Map.of("POL-IMP-01", Map.of("version", "1.0.0", "value", 8.0));
        Object seen = JsonUtil.toMap(JsonUtil.toJson(now));
        assertThat(OntologyRuleService.notReady(false, false, null, now)).contains("미리보기");
        assertThat(OntologyRuleService.notReady(false, false, seen, now)).isNull();
        assertThat(OntologyRuleService.notReady(false, false, seen, Map.of("POL-IMP-01", Map.of("version", "1.1.0", "value", 9.0)))).contains("다시");
        assertThat(OntologyRuleService.notReady(true, false, seen, now)).contains("검토");
        assertThat(OntologyRuleService.notReady(true, true, seen, now)).isNull();
    }

    @Test
    void versionsCountUp() {
        assertThat(OntologyRuleService.next(List.of("1.0.0"))).isEqualTo("1.1.0");
        assertThat(OntologyRuleService.next(List.of("1.0.0", "1.9.0", "1.10.0"))).isEqualTo("1.11.0");
    }

    /** The first versions registered by the migration are the values and the codes the analyzer has. */
    @Test
    void theFirstVersionsAreWhatTheCodeDoes() throws IOException {
        Map<String, Double> values = new HashMap<>();
        Map<String, String> codes = new HashMap<>();
        Matcher m = Pattern.compile("VALUES \\('([A-Z]+-[A-Z]+-\\d+|DEF-\\d+)', '1\\.0\\.0', '[A-Z]+', '(\\{.*?\\})'").matcher(resource("/db/migration/V39__ontology_decision_rule.sql"));
        while (m.find()) {
            Map<String, Object> d = JsonUtil.toMap(m.group(2).replace("''", "'"));
            if (d.get("value") instanceof Number n) {
                values.put(m.group(1), n.doubleValue());
            }
            if ("IMPACT".equals(d.get("domain")) && d.get("legacyCode") != null) {
                codes.put((String) d.get("legacyCode"), m.group(1));
            }
        }
        assertThat(values).hasSize(5);
        assertThat(RulePolicy.Settings.of(values)).isEqualTo(RulePolicy.Settings.defaults());
        assertThat(codes.keySet()).containsExactlyInAnyOrder("CHG", "R1", "R2", "R3", "R4", "R5", "R7", "R8", "R9", "R10", "R11", "R12", "CLS", "MBR", "CFG", "HUB", "MNU");
    }

    @Test
    void aStoredCalculationKeepsItsPolicies() {
        RulePolicy.Active a = new RulePolicy.Active(Map.of("POL-IMP-01", "1.1.0", "INF-IMP-02", "1.0.0"), Map.of("R1", "INF-IMP-02"), Map.of("POL-IMP-01", 5d));
        assertThat(a.settings().options().maxDepth()).isEqualTo(5);
        assertThat(a.version("R1")).isEqualTo("1.0.0");
        assertThat(a.rule("R99")).isNull();
        assertThat(RulePolicy.settingsOf(JsonUtil.toMap(JsonUtil.toJson(Map.of("policies", a.policies()))))).isEqualTo(a.settings());
        assertThat(RulePolicy.settingsOf(null)).isEqualTo(RulePolicy.Settings.defaults());
        assertThat(a.with("POL-IMP-05", 12).sharedScreens()).isEqualTo(12);
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = OntologyDecisionRuleTest.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
