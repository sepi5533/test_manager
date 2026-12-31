package com.testmanager.analyzer.target;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.gen.Spec;

class BatchCasesTest {

    private static List<Spec.Case> of(boolean dated, List<?> writes) {
        return BatchCases.of(new BatchCases.Input("B1", "계획 생성", "job", "N", false, List.of("STD"), writes, dated, LocalDate.of(2023, 11, 10),
                LocalDate.of(1900, 1, 1)));
    }

    @Test
    void makesACasePerViewpoint() {
        List<Spec.Case> c = of(true, List.of("PLAN"));
        assertThat(c).extracting(Spec.Case::getTcKey).containsExactly("U:BATCH:NORMAL", "U:BATCH:NO_DATA", "U:BATCH:RERUN", "U:BATCH:MONTH_END",
                "U:BATCH:LEAP_DAY", "U:BATCH:BAD_DATE", "U:BATCH:UNKNOWN_ID", "U:BATCH:PARALLEL");
        assertThat(c).allSatisfy(x -> assertThat(x.getSteps()).extracting(Spec.Step::getActionKind).containsExactly("BATCH_RUN", "VERIFY_DIFF"));
        assertThat(c.get(3).getSteps().get(0).getInput()).isEqualTo(Map.of("jobDate", "2023-11-30"));
        assertThat(c.get(2).getSteps().get(1).getTarget()).isEqualTo(Map.of("expect", Map.of("outcome", "SUCCESS", "change", "REVIEW")));
    }

    @Test
    void leavesOutDatesAndRerunWhenTheyDoNotApply() {
        List<Spec.Case> c = of(false, List.of());
        assertThat(c).extracting(Spec.Case::getTcKey).containsExactly("U:BATCH:NORMAL", "U:BATCH:UNKNOWN_ID", "U:BATCH:PARALLEL");
        assertThat(c.get(0).getSteps().get(0).getInput()).isNull();
        assertThat(c.get(0).getExpectedKind()).isEqualTo("NOT_REFLECTED");
    }
}
