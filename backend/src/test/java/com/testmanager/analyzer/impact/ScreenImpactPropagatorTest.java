package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.impact.ImpactPropagator.Change;
import com.testmanager.analyzer.impact.ImpactPropagator.Item;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.ApiImpact;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.CallChange;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.FeCall;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.Graph;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.MenuLink;
import com.testmanager.analyzer.impact.ScreenImpactPropagator.Screen;
import com.testmanager.analyzer.impact.ScreenImpactService.ScreenFile;

class ScreenImpactPropagatorTest {

    private static Graph graph(int extraScreens) {
        Map<Long, Screen> screens = new LinkedHashMap<>();
        screens.put(1L, new Screen(1, "REACT:src/List.tsx", "목록", "src/List.tsx", "/list"));
        screens.put(2L, new Screen(2, "REACT:src/Detail.tsx", "상세", "src/Detail.tsx", "/detail"));
        List<ScreenFile> files = new ArrayList<>(List.of(
                new ScreenFile(1, "src/List.tsx", "ENTRY", 0), new ScreenFile(1, "src/Grid.tsx", "COMPONENT", 1),
                new ScreenFile(1, "src/api.ts", "IMPORT", 1), new ScreenFile(2, "src/Detail.tsx", "ENTRY", 0),
                new ScreenFile(2, "src/util.ts", "IMPORT", 3), new ScreenFile(1, "src/ui.tsx", "IMPORT", 1)));
        for (long i = 0; i < extraScreens; i++) {
            screens.put(100 + i, new Screen(100 + i, "REACT:src/P" + i + ".tsx", "P" + i, "src/P" + i + ".tsx", null));
            files.add(new ScreenFile(100 + i, "src/ui.tsx", "IMPORT", 1));
        }
        List<MenuLink> menus = List.of(new MenuLink(1, "M1", "업무 > 목록", "HIGH"), new MenuLink(2, "M2", "업무 > 상세", "MEDIUM"));
        List<FeCall> calls = List.of(
                new FeCall(50, 1, "GET", "/api/items", "c.Api#list()", "GET /api/items  Api.list()", "MATCHED", "src/List.tsx", 12, 70L,
                        "BUTTON:label=조회", "조회"),
                new FeCall(51, 2, "DELETE", "/api/items/{*}", "c.Api#remove(long)", "DELETE /api/items/{id}  Api.remove(long)", "MATCHED",
                        "src/Detail.tsx", 30, null, null, null));
        return new Graph(9, screens, files, new HashMap<>(), menus, calls);
    }

    private static Change file(long id, String path, String type) {
        return new Change(id, "FRONTEND", "FILE", type, path, path, null, path, "내용 변경", null);
    }

    private static Map<String, Item> byKey(List<Item> items) {
        Map<String, Item> m = new LinkedHashMap<>();
        items.forEach(i -> m.put(i.objType() + "|" + i.key(), i));
        return m;
    }

    @Test
    void changedFilesReachTheScreensUsingThemAndTheirMenus() {
        ScreenImpactPropagator.Result r = ScreenImpactPropagator.propagate(graph(0),
                List.of(file(1, "src/Grid.tsx", "MODIFIED"), file(2, "src/util.ts", "MODIFIED"), file(3, "src/Other.java", "MODIFIED")),
                List.of(), List.of(), List.of(), 30);
        Map<String, Item> m = byKey(r.items());
        assertThat(m.get("SCREEN|REACT:src/List.tsx")).extracting(Item::level, Item::rule).containsExactly("B", "R10");
        assertThat(m.get("SCREEN|REACT:src/Detail.tsx")).extracting(Item::level, Item::conf).containsExactly("C", "MEDIUM");
        assertThat(m.get("MENU|M1")).extracting(Item::level, Item::rule).containsExactly("B", "MNU");
        assertThat(m.get("MENU|M2").path()).isEqualTo("util.ts ⋯ 상세 ⋯ 업무 > 상세");
        assertThat(r.items()).allMatch(i -> "FRONTEND".equals(i.domain()));
    }

    @Test
    void aFileMostScreensShareMarksThemLowWithANote() {
        ScreenImpactPropagator.Result r = ScreenImpactPropagator.propagate(graph(40), List.of(file(1, "src/ui.tsx", "MODIFIED")), List.of(),
                List.of(), List.of(), 30);
        assertThat(r.items()).filteredOn(i -> "SCREEN".equals(i.objType())).hasSize(41)
                .allMatch(i -> "C".equals(i.level()) && "LOW".equals(i.conf()));
        assertThat(r.notes()).singleElement().asString().contains("ui.tsx", "41");
    }

    @Test
    void backendApisReachTheirScreenCallsButtonsAndRemovedApisAreRisks() {
        List<ApiImpact> apis = List.of(new ApiImpact("c.Api#list()", "GET /api/items  Api.list()", "A", "HIGH", "Api.list()", 7, "Api.list()", Set.of(7L, 9L)));
        List<Change> backend = List.of(new Change(8, "BACKEND", "ENTRY", "REMOVED", "Api.remove(long)", "c.Api#remove(long)", null,
                "src/Api.java", "진입점 삭제", null));
        ScreenImpactPropagator.Result r = ScreenImpactPropagator.propagate(graph(0), List.of(), List.of(), backend, apis, 30);
        Map<String, Item> m = byKey(r.items());
        assertThat(m.get("FE_CALL|REACT:src/List.tsx|50")).extracting(Item::level, Item::rule).containsExactly("B", "R9");
        assertThat(m.get("ELEMENT|REACT:src/List.tsx|BUTTON:label=조회").name()).isEqualTo("목록 › 조회");
        assertThat(m.get("SCREEN|REACT:src/List.tsx").causeChgId()).isEqualTo(7);
        assertThat(m.get("MENU|M1").causeCount()).isEqualTo(2); // all changes behind the API, not only the one it names
        assertThat(r.causes().get("SCREEN|REACT:src/List.tsx")).containsExactlyInAnyOrder(7L, 9L);
        assertThat(r.risks()).singleElement().satisfies(k -> {
            assertThat(k.type()).isEqualTo("ENDPOINT_REMOVED");
            assertThat(k.screenName()).isEqualTo("상세");
            assertThat(k.menuName()).isEqualTo("업무 > 상세");
            assertThat(k.causeChgId()).isEqualTo(8L);
        });
    }

    @Test
    void lostAndMissingLinksOfScreenCallsAreRisks() {
        List<CallChange> calls = List.of(
                new CallChange(1, "MODIFIED", "목록 › GET /api/items", "src/List.tsx",
                        Map.of("screenId", 1, "matchBefore", "MATCHED", "matchAfter", "NO_HANDLER", "httpMethod", "GET", "url", "/api/items")),
                new CallChange(2, "ADDED", "상세 › POST /api/x", "src/Detail.tsx",
                        Map.of("screenId", 2, "matchAfter", "UNRESOLVED", "httpMethod", "POST", "url", "/api/x")),
                new CallChange(3, "ADDED", "상세 › GET /api/ok", "src/Detail.tsx", Map.of("screenId", 2, "matchAfter", "MATCHED")));
        ScreenImpactPropagator.Result r = ScreenImpactPropagator.propagate(graph(0), List.of(), calls, List.of(), List.of(), 30);
        assertThat(r.risks()).extracting(k -> k.type() + " " + k.severity() + " " + k.screenName())
                .containsExactly("LINK_LOST HIGH 목록", "CALL_UNMATCHED MEDIUM 상세");
    }
}
