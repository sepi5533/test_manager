package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.fact.ScreenRoutes;

class ScreenRoutesTest {

    private static final String DISPLAY = "/api/v1/approvals/{id}/display";

    @Test
    void menuOfTheRequestAddressFitsBest() {
        int own = ScreenRoutes.score(DISPLAY, "/approvals");
        assertThat(own).isGreaterThan(ScreenRoutes.score(DISPLAY, "/approvals/history"));
        assertThat(ScreenRoutes.score(DISPLAY, "/approvals/history")).isPositive();
        assertThat(ScreenRoutes.score(DISPLAY, "/system-admin/delegations")).isZero();
        assertThat(ScreenRoutes.score(DISPLAY, null)).isZero();
        assertThat(ScreenRoutes.score("/restde/save.do", null)).isZero();
    }

    @Test
    void detailRouteTakesItsVariablesFromTheRequest() {
        assertThat(ScreenRoutes.detailRoute(DISPLAY, List.of("/approvals/:id?"))).isEqualTo("/approvals/{id}");
        assertThat(ScreenRoutes.detailRoute("/api/v1/results/{resultId}", List.of("/results/:id/edit", "/results/:id"))).isEqualTo("/results/{resultId}");
        assertThat(ScreenRoutes.detailRoute("/api/v1/ex/{result}/{sequence}/files", List.of("/ex/:result/:sequence")))
                .isEqualTo("/ex/{result}/{sequence}");
        // the id of another record: a follow-up is not an approval document
        assertThat(ScreenRoutes.detailRoute(DISPLAY, List.of("/compliance-inspections/follow-ups/:id"))).isNull();
        assertThat(ScreenRoutes.detailRoute("/api/v1/ex/{a}/{b}", List.of("/ex/:result/:sequence"))).isNull();
        assertThat(ScreenRoutes.detailRoute("/api/v1/approvals", List.of("/approvals/:id?"))).isNull();
    }
}
