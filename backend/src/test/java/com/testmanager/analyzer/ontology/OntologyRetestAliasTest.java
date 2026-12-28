package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.OntologyAliases.Rename;

class OntologyRetestAliasTest {

    private static Map<String, Object> tc(String key, String level, String risk, int openDefects, String lastResult, String confidence, String priority, int failures) {
        Map<String, Object> m = new HashMap<>();
        m.put("key", key);
        m.put("level", level);
        m.put("risk", risk);
        m.put("openDefects", openDefects);
        m.put("lastResult", lastResult);
        m.put("confidence", confidence);
        m.put("priority", priority);
        m.put("failures90d", failures);
        return m;
    }

    /** POL-REG-01: each criterion decides only when the ones before are equal. */
    @Test
    void retestOrderComparesOneCriterionAfterTheOther() {
        List<Map<String, Object>> expected = List.of(
                tc("k", "A", null, 0, null, "LOW", "L", 0), // the level comes before everything
                tc("j", "B", "H", 0, "PASS", "LOW", "L", 0),
                tc("i", "B", "M", 1, "PASS", "LOW", "L", 0), // an open defect
                tc("h", "B", "M", 0, "FAIL", "LOW", "L", 0), // a failed last result counts the same, the key decides
                tc("g", "B", "M", 0, "PASS", "HIGH", "L", 0),
                tc("f", "B", "M", 0, "PASS", "MEDIUM", "H", 0),
                tc("e", "B", "M", 0, "PASS", "MEDIUM", "M", 3),
                tc("a", "B", "M", 0, "PASS", "MEDIUM", "M", 1),
                tc("d", "B", "M", 0, null, "MEDIUM", "M", 1),
                tc("c", "B", "L", 9, "FAIL", "HIGH", "H", 9),
                tc("b", "B", null, 9, "FAIL", "HIGH", "H", 9)); // an unknown risk comes last
        List<Map<String, Object>> l = new ArrayList<>(expected);
        Collections.reverse(l);
        l.sort(OntologyQueryService.RETEST_ORDER);
        assertThat(l).extracting(m -> m.get("key")).containsExactly("k", "j", "h", "i", "g", "f", "e", "a", "d", "c", "b");
    }

    @Test
    void onlyOneToOneRenamesAreFollowed() {
        Rename sure = new Rename("a.A#x()", "a.A#x(int)", "시그니처 변경");
        assertThat(OntologyAliases.oneToOne(List.of(sure, new Rename("a.B#y()", "a.B#y(int)", ""), new Rename("a.B#y()", "a.B#y(long)", ""), // one became two
                new Rename("a.C#z()", "a.D#z()", ""), new Rename("a.E#z()", "a.D#z()", ""), // two became one
                new Rename(null, "a.F#f()", ""), new Rename("a.G#g()", "a.G#g()", "")))).containsExactly(sure);
        List<Rename> chain = List.of(new Rename("a.A#x()", "a.B#x()", ""), new Rename("a.B#x()", "a.C#x()", ""));
        assertThat(OntologyAliases.oneToOne(chain)).isEqualTo(chain);
    }
}
