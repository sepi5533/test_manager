package com.testmanager.analyzer.frontend.link;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.frontend.model.ScreenFact;

/** react-router path matching: optional parameters, the most specific route first, every route of a screen. */
class RouteScoreTest {

    private static ScreenFact screen(String name, String first, String json) {
        ScreenFact s = new ScreenFact();
        s.setFileName(name);
        s.setRoutePath(first);
        s.setRoutePathsJson(json);
        return s;
    }

    @Test
    void optionalParameterMayBeAbsentAndLiteralRoutesWin() {
        assertThat(ScreenClosureBuilder.routeMatches("/approvals/:id?", "/approvals")).isTrue();
        assertThat(ScreenClosureBuilder.routeMatches("/approvals/:id?", "/approvals/7")).isTrue();
        assertThat(ScreenClosureBuilder.routeMatches("/approvals/:id", "/approvals")).isFalse();
        assertThat(ScreenClosureBuilder.routeMatches("/files/*", "/files")).isTrue();
        assertThat(ScreenClosureBuilder.routeMatches("/files/*", "/files/a/b")).isTrue();
        assertThat(ScreenClosureBuilder.routeScore("/approvals/history", "/approvals/history"))
                .isGreaterThan(ScreenClosureBuilder.routeScore("/approvals/:id?", "/approvals/history"));
    }

    @Test
    void aScreenOnSeveralRoutesIsFoundByAnyOfThem() {
        ScreenFact admin = screen("AdminPage", "/admin/menus", "[\"/admin/menus\",\"/admin/codes\"]");
        ScreenFact approvals = screen("ApprovalsPage", "/approvals/:id?", null);
        ScreenFact history = screen("ApprovalHistoryPage", "/approvals/history", null);
        List<ScreenFact> all = List.of(admin, approvals, history);

        assertThat(ScreenClosureBuilder.bestRouteScreens(all, "/admin/codes")).containsExactly(admin);
        assertThat(ScreenClosureBuilder.bestRouteScreens(all, "/approvals/history")).containsExactly(history);
        assertThat(ScreenClosureBuilder.bestRouteScreens(all, "/approvals")).containsExactly(approvals);
        assertThat(ScreenClosureBuilder.bestRouteScreens(all, "/nothing")).isEmpty();
    }
}
