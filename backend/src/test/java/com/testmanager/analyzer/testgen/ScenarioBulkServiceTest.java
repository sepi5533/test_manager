package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.testgen.service.ScenarioBulkService;
import com.testmanager.analyzer.testgen.service.TestSpecService;
import com.testmanager.analyzer.userflow.HitlException;

class ScenarioBulkServiceTest {

    /** Each id goes through the single path; failures are sorted into what a person acts on, the rest still runs. */
    @Test
    void confirmKeepsGoingPastFailures() {
        TestSpecService specs = Mockito.mock(TestSpecService.class);
        Mockito.when(specs.validate(Mockito.anyString())).thenReturn(Map.of("errorCount", 0, "warningCount", 0));
        Mockito.when(specs.confirm(Mockito.anyString(), Mockito.any(), Mockito.anyString())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            Map<String, Object> b = inv.getArgument(1);
            switch (id) {
                case "E" -> throw new HitlException(ErrorCode.TGEN_001, "명세 검증 실패").with("errors", List.of(Map.of(), Map.of()));
                case "W" -> throw new HitlException(ErrorCode.TGEN_005, "경고 확인 필요").with("warnings", List.of(Map.of()));
                case "R" -> throw new HitlException(ErrorCode.TGEN_007, "DRAFT 상태만 확정할 수 있음 (현재 READY)");
                case "V" -> throw new HitlException(ErrorCode.TGEN_007, "검토 승인 후 확정할 수 있음");
                default -> {
                    assertThat(b).containsEntry("acknowledgeWarnings", false).doesNotContainKey("lockVersion");
                    return Map.of("specVersion", 2, "caseCount", 3);
                }
            }
        });
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("scenarioIds", Arrays.asList("OK", "E", "W", "R", "V", "OK", null));
        Map<String, Object> r = new ScenarioBulkService(specs).confirm(body, "tester");
        assertThat(r).containsEntry("total", 5).containsEntry("confirmed", 1).containsEntry("skipped", 1).containsEntry("failed", 3);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) r.get("items");
        assertThat(items).extracting(m -> m.get("result")).containsExactly("CONFIRMED", "ERROR", "WARNING", "STATE", "REVIEW");
        assertThat(items.get(1)).containsEntry("errorCount", 2);
        assertThat(items.get(2)).containsEntry("warningCount", 1);
    }

    @Test
    void needsIdsAndUser() {
        ScenarioBulkService bulk = new ScenarioBulkService(null);
        assertThatThrownBy(() -> bulk.validate(Map.of("scenarioIds", List.of()))).hasMessageContaining("scenarioIds");
        assertThatThrownBy(() -> bulk.confirm(Map.of("scenarioIds", List.of("A")), " ")).hasMessageContaining("X-User");
    }
}
