package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.OntologyRetestService.Exclusion;

class OntologyRetestPlanTest {

    private static Map<String, Object> tc(String id, String level, String risk, String status) {
        Map<String, Object> m = new HashMap<>();
        m.put("key", id);
        m.put("name", "이름 " + id);
        m.put("level", level);
        m.put("risk", risk);
        m.put("confidence", "HIGH");
        m.put("status", status);
        return m;
    }

    private static final List<Map<String, Object>> TCS = List.of(tc("T1", "A", "H", "READY"), tc("T2", "B", "M", "DRAFT"), tc("T3", "C", "H", "READY"), tc("T4", "B", "H", "RETIRED"));

    private static Map<String, Map<String, Object>> now() {
        Map<String, Map<String, Object>> m = new LinkedHashMap<>();
        TCS.forEach(t -> m.put((String) t.get("key"), t));
        m.put("T5", tc("T5", null, "L", "READY"));
        m.put("T6", tc("T6", null, "L", "RETIRED"));
        return m;
    }

    @Test
    void onlyARiskyTestCaseCloseToTheChangeNeedsAReason() {
        assertThat(OntologyRetestService.mustExplain("A", "H")).isTrue();
        assertThat(OntologyRetestService.mustExplain("B", "H")).isTrue();
        assertThat(OntologyRetestService.mustExplain("C", "H")).isFalse();
        assertThat(OntologyRetestService.mustExplain("A", "M")).isFalse();
        assertThatThrownBy(() -> OntologyRetestService.selected(TCS, List.of(new Exclusion("T1", " ")), List.of(), now())).hasMessageContaining("T1");
        assertThat(OntologyRetestService.selected(TCS, List.of(new Exclusion("T1", "사유"), new Exclusion("T2", null)), List.of(), now())).hasSize(4);
    }

    @Test
    void theListKeepsItsOrderAndWhatAPersonAddedComesLast() {
        String s = OntologyRetestService.selected(TCS, List.of(new Exclusion("T2", null)), List.of("T5", "T1"), now()).toString();
        assertThat(s.indexOf("tcId=T1")).isLessThan(s.indexOf("tcId=T2"));
        assertThat(s.indexOf("tcId=T2")).isLessThan(s.indexOf("tcId=T3"));
        assertThat(s).contains("tcId=T5, name=이름 T5, source=ADDED, included=true").contains("tcId=T4, name=이름 T4, source=IMPACT, included=false")
                .contains("tcId=T2, name=이름 T2, source=IMPACT, included=false");
        assertThat(s.split("tcId=T1", -1)).hasSize(2); // already in the list
    }

    @Test
    void whatIsNotThereCannotBeTakenOutOrAdded() {
        assertThatThrownBy(() -> OntologyRetestService.selected(TCS, List.of(new Exclusion("T5", "x")), List.of(), now())).hasMessageContaining("T5");
        assertThatThrownBy(() -> OntologyRetestService.selected(TCS, List.of(new Exclusion("T2", "x"), new Exclusion("T2", "y")), List.of(), now())).hasMessageContaining("T2");
        assertThatThrownBy(() -> OntologyRetestService.selected(TCS, List.of(), List.of("T6"), now())).hasMessageContaining("T6");
        assertThatThrownBy(() -> OntologyRetestService.selected(TCS, List.of(), List.of("NONE"), now())).hasMessageContaining("NONE");
    }

    @Test
    void aFullRegressionRunsEverythingInUseWithTheAffectedFirst() {
        String s = OntologyRetestService.everything(TCS, now()).toString();
        assertThat(s).doesNotContain("T4").doesNotContain("T6").contains("tcId=T5, name=이름 T5, source=FULL");
        assertThat(s.indexOf("tcId=T3")).isLessThan(s.indexOf("tcId=T5"));
    }

    @Test
    void theVersionChangesWithWhatAPersonDecidesOn() {
        String v = OntologyRetestService.version(TCS, "1.0.0");
        List<Map<String, Object>> other = new ArrayList<>(TCS);
        java.util.Collections.reverse(other);
        assertThat(OntologyRetestService.version(other, "1.0.0")).isEqualTo(v); // the order alone is no reason
        other.set(3, tc("T1", "B", "H", "READY"));
        assertThat(OntologyRetestService.version(other, "1.0.0")).isNotEqualTo(v);
        other.set(3, tc("T1", "A", "H", "RETIRED"));
        assertThat(OntologyRetestService.version(other, "1.0.0")).isNotEqualTo(v);
        assertThat(OntologyRetestService.version(TCS, "1.1.0")).isNotEqualTo(v);
    }

    @Test
    void anApprovedNotApplicableIsNotAskedForAgain() {
        assertThat(ImpactReviewService.allowed(null, "NA")).isTrue();
        assertThat(ImpactReviewService.allowed("CHECKED", "NA")).isTrue();
        assertThat(ImpactReviewService.allowed("NA", "NA")).isFalse();
        assertThat(ImpactReviewService.allowed("NA_WAIT", "NA")).isFalse();
        assertThat(ImpactReviewService.allowed("NA", null)).isTrue();
        assertThat(ImpactReviewService.allowed("NA_WAIT", "CHECKED")).isTrue();
    }

    @Test
    void onePersonIsOnePersonHoweverTheNameIsTyped() {
        assertThat(OntologyActions.same(" UserA ", "usera")).isTrue();
        assertThat(OntologyActions.same("userA", "userB")).isFalse();
        assertThat(OntologyActions.same("userA", null)).isFalse();
    }
}
