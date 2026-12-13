package com.testmanager.analyzer.system.runset;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.frontend.menu.MenuExtractor;
import com.testmanager.analyzer.system.readiness.SystemReadinessServiceAccess;

/** Phase 3 pure parts: analysis set plan, drop check, menu extraction from screen sources, readiness roles. */
class Phase3UnitTest {

    @Test
    void webSetRunsBackendThenLinkedScreenAndMarksTheBaseline() {
        List<AnalysisProfile.Step> steps = AnalysisProfile.of("WEB_SSR").plan(List.of(
                new AnalysisProfile.Unit(10, "WebContent", "FRONTEND", 11L),
                new AnalysisProfile.Unit(11, "src", "BACKEND", null),
                new AnalysisProfile.Unit(12, "docs", "DOC", null)));
        assertThat(steps).extracting(AnalysisProfile.Step::kind).containsExactly("BACKEND", "FRONTEND");
        assertThat(steps.get(0).sourceId()).isEqualTo(11);
        assertThat(steps.get(1).linkTo()).isEqualTo(0);
        assertThat(steps.get(0).baseBe()).isTrue();
        assertThat(steps.get(1).baseFe()).isTrue();
    }

    @Test
    void apiSetRunsBackendsOnly() {
        List<AnalysisProfile.Step> steps = AnalysisProfile.of("API").plan(List.of(
                new AnalysisProfile.Unit(1, "api", "BACKEND", null), new AnalysisProfile.Unit(2, "web", "FRONTEND", null)));
        assertThat(steps).extracting(AnalysisProfile.Step::kind).containsExactly("BACKEND");
        assertThat(steps.get(0).baseBe()).isTrue();
        assertThat(AnalysisProfile.of("API").unitKinds()).containsExactlyInAnyOrder("API", "JOB");
    }

    @Test
    void fullUnitIsBothBaselines() {
        List<AnalysisProfile.Step> steps = AnalysisProfile.of("WEB_SSR").plan(List.of(new AnalysisProfile.Unit(5, "all", "FULL", null)));
        assertThat(steps).singleElement().satisfies(s -> {
            assertThat(s.baseBe()).isTrue();
            assertThat(s.baseFe()).isTrue();
        });
    }

    @Test
    void dropBeyondTheLimitHoldsTheSet() {
        List<String> out = new ArrayList<>();
        RunSetService.compare(out, "흐름", 1000L, 950L);
        assertThat(out).isEmpty();
        RunSetService.compare(out, "흐름", 1000L, 800L);
        assertThat(out).singleElement().asString().contains("1000 → 800").contains("-20%");
    }

    @Test
    void jspLeftMenuBecomesATree() {
        String jsp = "<%@ page contentType=\"text/html\" %>\n<ul class=\"lnb\">\n"
                + " <li><span>시스템관리</span><ul>\n"
                + "   <li><a href=\"<c:url value='/cosy/code/list.do'/>\">코드관리</a></li>\n"
                + "   <li><a href=\"/cosy/menu/list.do\">메뉴관리</a></li>\n"
                + " </ul></li>\n"
                + " <li><a href=\"/cobz/faq/list.do\">FAQ</a></li>\n</ul>";
        MenuExtractor.Result r = MenuExtractor.jspLinks(jsp, "left.jsp", "href", "JSP");
        assertThat(r.dynamic()).isFalse();
        assertThat(r.rows()).extracting(m -> m.get("MENU_NAME")).containsExactly("시스템관리", "코드관리", "메뉴관리", "FAQ");
        Map<String, String> code = r.rows().get(1);
        assertThat(code.get("ENTRY_URL")).isEqualTo("/cosy/code/list.do");
        assertThat(code.get("PARENT_MENU_ID")).isEqualTo("JSP001");
        assertThat(code.get("MENU_LEVEL")).isEqualTo("2");
        assertThat(r.rows().get(3).get("PARENT_MENU_ID")).isNull();
    }

    @Test
    void menuDrawnFromDataIsFlaggedDynamic() {
        String jsp = "<ul><c:forEach items=\"${menus}\" var=\"m\"><li><a href=\"${m.url}\">${m.name}</a></li></c:forEach></ul>";
        MenuExtractor.Result r = MenuExtractor.jspLinks(jsp, "gnb.jsp", "href", null);
        assertThat(r.dynamic()).isTrue();
        assertThat(r.rows()).isEmpty();
        assertThat(r.problems()).anyMatch(p -> p.contains("DB_QUERY"));
    }

    @Test
    void menuWrittenByScriptInADataLoopIsDynamicToo() {
        String jsp = "<div id=\"leftMenu\"><script>\n<c:forEach var=\"r\" items=\"${leftMenuList}\">\n"
                + "$(\"#leftMenu\").append('<li><a href=\"javascript:goMenu()\">x</a></li>');\n</c:forEach>\n</script></div>";
        MenuExtractor.Result r = MenuExtractor.jspLinks(jsp, "IncLeftMenu.jsp", "href", null);
        assertThat(r.dynamic()).isTrue();
        assertThat(r.problems()).anyMatch(p -> p.contains("DB_QUERY"));
    }

    @Test
    void menuJsonAndReactRoutes() {
        MenuExtractor.Result j = MenuExtractor.menuJson("[{\"title\":\"주문\",\"children\":[{\"title\":\"목록\",\"path\":\"/order\"}]}]", "menu.json", "M");
        assertThat(j.rows()).extracting(m -> m.get("MENU_NAME")).containsExactly("주문", "목록");
        assertThat(j.rows().get(1).get("PARENT_MENU_ID")).isEqualTo(j.rows().get(0).get("MENU_ID"));
        MenuExtractor.Result r = MenuExtractor.routes(List.of(new String[] {"/order", "Order"}, new String[] {"/order/:id", "OrderDetail"}),
                "routes", "R");
        assertThat(r.rows()).hasSize(2);
        assertThat(r.rows().get(1).get("PARENT_MENU_ID")).isEqualTo(r.rows().get(0).get("MENU_ID"));
    }

    @Test
    void readinessRolesPerSystemType() {
        assertThat(SystemReadinessServiceAccess.missing("WEB_SSR", Set.of("FULL"))).isNull();
        assertThat(SystemReadinessServiceAccess.missing("WEB_SSR", Set.of("BACKEND"))).isEqualTo("FRONTEND 없음");
        assertThat(SystemReadinessServiceAccess.missing("WEB_SPA", Set.of("FULL"))).isEqualTo("BACKEND 없음");
        assertThat(SystemReadinessServiceAccess.missing("API", Set.of("BACKEND"))).isNull();
        assertThat(SystemReadinessServiceAccess.missing("BATCH", Set.of("FRONTEND"))).isEqualTo("BACKEND 없음");
    }
}
