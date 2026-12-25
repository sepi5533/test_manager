package com.testmanager.analyzer.testgen.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;

/** Inputs the program makes for an {@code added} item of T1. */
class CaseRefinerAdditionTest {

    static final ParamSchema SCHEMA = new ParamSchema(Map.of(), List.of(
            new ParamSchema.Node("P1", "eduNm", "string", "BODY", true, 5, null, null, null, null, null, "교육명", "SERVER", null),
            new ParamSchema.Node("P2", "cnt", "integer", "BODY", false, null, null, 1L, 30L, null, null, "인원", "SERVER", null),
            new ParamSchema.Node("P3", "eduType", "string", "BODY", false, null, null, null, null, "^[A-Z]{2}$", null, "구분", "SERVER", null)),
            List.of());
    static final List<BranchHint> HINTS = List.of(
            new BranchHint("B1", "CODE", "eduType", "eduType", "=", "ON", 4, ""),
            new BranchHint("B2", "CODE", "eduType", "eduType", "!=", "OFF", 4, ""));
    static final Candidate NORMAL = new Candidate("C1", "NORMAL", "N", "정상", "p", null, List.of(4), "REFLECTED", List.of("C1"),
            Map.of(), Set.of(), null);

    final List<String> warnings = new ArrayList<>();

    Candidate add(String technique, String param, String value) {
        return CaseRefiner.addition(Map.of("technique", technique, "param", param, "value", value, "name", "추가", "purpose", "p"),
                SCHEMA, HINTS, List.of(4), List.of(NORMAL), warnings);
    }

    @Test
    void factsGiveTheInput() {
        assertThat(add("BRANCH_VALUE", "P3", "ON")).satisfies(c -> {
            assertThat(c.type()).isEqualTo("ALTERNATE");
            assertThat(c.tcKey()).isEqualTo("A:eduType=ON");
            assertThat(c.overrides()).containsEntry("eduType", "ON");
            assertThat(c.evidence()).containsExactly("B1", "P3", "S4");
        });
        assertThat(add("REQUIRED", "P1", "").omit()).containsExactly("eduNm");
        assertThat(add("OVER_LENGTH", "P1", "").overrides()).containsEntry("eduNm", "XXXXXX");
        assertThat(add("ABOVE_MAX", "P2", "").overrides()).containsEntry("cnt", 31L);
        assertThat(add("BELOW_MIN", "P2", "")).satisfies(c -> {
            assertThat(c.overrides()).containsEntry("cnt", 0L);
            assertThat(c.expected()).isEqualTo("NOT_REFLECTED");
        });
        assertThat(add("MIN_EDGE", "P2", "")).satisfies(c -> {
            assertThat(c.type()).isEqualTo("BOUNDARY");
            assertThat(c.expected()).isEqualTo("REFLECTED");
            assertThat(c.overrides()).containsEntry("cnt", 1L);
        });
        assertThat(add("FORMAT", "P3", "").overrides()).containsEntry("eduType", "!@#$");
        assertThat(warnings).isEmpty();
    }

    @Test
    void conditionsWithoutAFactAreRejected() {
        assertThat(add("BRANCH_VALUE", "P3", "OFF")).isNull();   // compared with != only
        assertThat(add("REQUIRED", "P2", "")).isNull();
        assertThat(add("BELOW_MIN", "P1", "")).isNull();
        assertThat(add("OVER_LENGTH", "P2", "")).isNull();
        assertThat(add("REQUIRED", "P9", "")).isNull();
        assertThat(warnings).hasSize(5);
    }

    @Test
    void schemaLeavesNoRoomForAdditionsWhenTheCapIsReached() {
        Map<String, Object> base = TestGenPrompts.load("p4-20261225-1").schemas().get(TestGenPrompts.Pass.T1);
        assertThat(((Map<?, ?>) CaseRefiner.splitSchema(base, List.of(NORMAL), SCHEMA, 0).get("properties")).containsKey("added")).isFalse();
        Map<?, ?> added = (Map<?, ?>) ((Map<?, ?>) CaseRefiner.splitSchema(base, List.of(NORMAL), SCHEMA, 2).get("properties")).get("added");
        assertThat(added.get("maxItems")).isEqualTo(2);
        assertThat(((Map<?, ?>) base.get("properties")).containsKey("added")).isTrue(); // the shared schema is not changed
    }
}
