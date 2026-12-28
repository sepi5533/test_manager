package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.ChangeMeaning.Meaning;

/** INF-CHG-01–03: found only when the text before and after shows it. */
class ChangeMeaningTest {

    @Test
    void anotherLimitIsAThresholdAndAnotherStateValueAState() {
        assertThat(ChangeMeaning.comparisons(Map.of("amount", Set.of("> 100"), "statusCd", Set.of("= 10"), "size", Set.of("> 5")),
                Map.of("amount", Set.of("> 200"), "statusCd", Set.of("= 20"), "size", Set.of("> 5"))))
                .extracting(m -> m.type() + " " + m.ruleId()).containsExactly("THRESHOLD INF-CHG-01", "STATE INF-CHG-03");
    }

    @Test
    void anInputOnlyOneSideComparesSaysNothing() {
        assertThat(ChangeMeaning.comparisons(Map.of("amount", Set.of("> 100")), Map.of("other", Set.of("> 1")))).isEmpty();
    }

    @Test
    void statesAreReadFromComparisonsAndAssignmentsOnly() {
        assertThat(ChangeMeaning.states("if (\"10\".equals(r.getSttusCdId())) { x.setStatus(\"DONE\"); } // status == \"OLD\"")).containsExactly("10", "DONE");
        assertThat(ChangeMeaning.states("if (doc.status() != State.CLOSED) return;")).containsExactly("State.CLOSED");
        assertThat(ChangeMeaning.states("if (Set.of(\"A\", \"B\").contains(status)) return;")).containsExactly("A", "B");
        assertThat(ChangeMeaning.states("String statement = \"SELECT\"; log(\"status\", offset);")).isEmpty();
    }

    @Test
    void sqlStatesAndLimitsAreToldApart() {
        assertThat(ChangeMeaning.sql("SELECT * FROM T WHERE STTUS_CD_ID = '10' AND AMT >= 100", "SELECT * FROM T WHERE STTUS_CD_ID IN ('10', '20') AND AMT >= 200"))
                .extracting(Meaning::type).containsExactly("STATE", "THRESHOLD");
        assertThat(ChangeMeaning.sql("SELECT A FROM T WHERE STTUS_CD_ID = '10' -- STTUS_CD_ID = '30'", "SELECT A, B FROM T WHERE  STTUS_CD_ID='10'")).isEmpty();
        assertThat(ChangeMeaning.sql("SELECT A FROM T WHERE A <> 1", "SELECT A FROM T WHERE A <> 2")).isEmpty(); // not a limit
    }

    @Test
    void oneMeaningKeepsAllOfItsReasons() {
        assertThat(ChangeMeaning.merged(List.of(new Meaning("INPUT", "a"), new Meaning("STATE", "b"), new Meaning("INPUT", "c"), new Meaning("INPUT", "a"))))
                .extracting(m -> m.type() + " " + m.reason()).containsExactly("INPUT a; c", "STATE b");
    }
}
