package com.testmanager.analyzer.testgen.fact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** A flow confirmed on a deleted RUN reads the method sources of the latest one. */
class RelinkMethodsTest {

    static TestGenFacts.Step step(int seq, Long methodId) {
        return new TestGenFacts.Step(seq, seq, "h" + seq, null, 0, methodId, "C", "m", "SERVICE", null, null, null, List.of(), null, null,
                false, null, null, null);
    }

    @Test
    void stepsPointAtTheSameSignatureOfTheLatestRun() {
        TestGenFacts f = new TestGenFacts();
        f.getSteps().addAll(List.of(step(1, 10L), step(2, 11L), step(3, 12L), step(4, null)));
        FactCollector.relinkMethods(f, List.of(Map.of("stepKey", "C#m(A)"), Map.of("stepKey", "C#m(B)"), Map.of("stepKey", "C#gone()"), Map.of()),
                List.of(Map.of("stepKey", "C#m(B)", "methodId", 902L), Map.of("stepKey", "C#m(A)", "methodId", 901L)));
        assertThat(f.getSteps()).extracting(TestGenFacts.Step::methodId).containsExactly(901L, 902L, null, null); // overloads kept apart
        assertThat(f.getWarnings()).singleElement().asString().contains("1개의 메서드");
    }
}
