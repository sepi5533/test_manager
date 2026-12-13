package com.testmanager.analyzer.workbench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.AnalyzerException;

/** Screen grouping rules: owner menu, common category, view name → screen, group filter. */
class ScreenGroupServiceTest {

    private static ScreenGroupService.Screen screen(String path, String type, boolean common, boolean layout) {
        return new ScreenGroupService.Screen(1, path, null, type, common, layout);
    }

    @Test
    void commonScreensGetACategory() {
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/dev/prototype/cpms/cpad/A.jsp", "P", false, false))).isEqualTo("DEV");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cocm/layout/Header.jsp", "X", false, false))).isEqualTo("LAYOUT");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cocm/x/Top.jsp", "X", false, true))).isEqualTo("LAYOUT");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cocm/error/bizException.jsp", "X", false, false))).isEqualTo("ERROR");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cocm/find/FindUserPopup.jsp", "X", false, false))).isEqualTo("POPUP");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp", "V", false, false))).isEqualTo("INCLUDE");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cocm/com/Common.jsp", "X", true, false))).isEqualTo("COMMON");
        assertThat(ScreenGroupService.category(screen("WEB-INF/jsp/cobz/faq/FaqMngView.jsp", "V", false, false))).isEqualTo("ETC");
    }

    @Test
    void ownerIsTheEntryMenuThenTheControllerMenuThenTheOnlyMenu() {
        Map<String, Map<Long, String>> reach = new LinkedHashMap<>();
        reach.put("A", Map.of(1L, "INCLUDE", 2L, "CONTROLLER", 3L, "POPUP", 4L, "POPUP"));
        reach.put("B", Map.of(1L, "ENTRY", 2L, "CONTROLLER", 4L, "POPUP"));
        assertThat(ScreenGroupService.owner(1, List.of("A", "B"), reach)).isEqualTo("B");
        assertThat(ScreenGroupService.owner(2, List.of("A", "B"), reach)).isEqualTo("A");
        assertThat(ScreenGroupService.owner(3, List.of("A"), reach)).isEqualTo("A");
        assertThat(ScreenGroupService.owner(4, List.of("A", "B"), reach)).isNull(); // shared popup → COM
    }

    @Test
    void resolvedViewNamesFindTheirScreen() {
        Map<String, Long> byView = Map.of("cosy/auth/AuthView", 10L, "cocm/file/FileUpload", 20L, "index", 30L);
        assertThat(ScreenGroupService.viewScreen("tilessub/cosy/auth/AuthView", byView)).isEqualTo(10L);
        assertThat(ScreenGroupService.viewScreen("cosy/auth/AuthView", byView)).isEqualTo(10L);
        assertThat(ScreenGroupService.viewScreen("{*}/FileUpload", byView)).isEqualTo(20L);
        assertThat(ScreenGroupService.viewScreen("index", byView)).isEqualTo(30L);
        assertThat(ScreenGroupService.viewScreen("tiles/index", byView)).isNull();
        assertThat(ScreenGroupService.viewScreen("redirect:/x.do", byView)).isNull();
    }

    @Test
    void groupFilterOnlyForFrontendTables() {
        assertThat(ResultTableService.groupId(" scr_001 ")).isEqualTo("SCR_001");
        assertThat(ResultTableService.groupId(null)).isNull();
        assertThatThrownBy(() -> ResultTableService.groupId("SCR_1' OR 1=1")).isInstanceOf(AnalyzerException.class);
        assertThat(ResultTableService.groupFilter("TB_FE_ELEMENT")).contains("x.SCREEN_ID IN").contains("GROUP_ID = ?");
        assertThat(ResultTableService.groupFilter("TB_FE_MENU")).contains("x.MENU_ID =");
        assertThat(ResultTableService.groupFilter("TB_SRC_METHOD")).isNull();
        ResultTableService.Query q = ResultTableService.withGroup(" AND x.GROUP_ID = ?", "SCR_002",
                new ResultTableService.Query(" AND (UPPER(A) LIKE ?)", List.of("%B%")));
        assertThat(q.sql()).isEqualTo(" AND x.GROUP_ID = ? AND (UPPER(A) LIKE ?)");
        assertThat(q.binds()).containsExactly("SCR_002", "%B%");
    }

    @Test
    void menuOrderRules() {
        Map<String, ScreenGroupService.MenuRow> all = new LinkedHashMap<>();
        all.put("B", new ScreenGroupService.MenuRow("B", null, "현업", null, "1", "현업부서", 1));
        all.put("B1", new ScreenGroupService.MenuRow("B1", "B", "업무", "/b1.do", "1", "현업부서", 2));
        all.put("A", new ScreenGroupService.MenuRow("A", null, "관리", null, "2", "시스템관리", 3));
        all.put("A1", new ScreenGroupService.MenuRow("A1", "A", "사용자", "/a1.do", "2", "시스템관리", 4));
        all.put("A0", new ScreenGroupService.MenuRow("A0", "A", "권한", "/a0.do", "1", "시스템관리", 5));
        List<String> types = List.of("시스템관리", "관리부서", "현업부서");
        assertThat(ScreenGroupService.order(all, ScreenGroupService.Opts.DEFAULT).stream().map(ScreenGroupService.Menu::id))
                .containsExactly("B1", "A0", "A1");
        ScreenGroupService.Opts typeTree = new ScreenGroupService.Opts(java.util.Set.of(), "SCR", "COM", "TYPE_TREE", types);
        List<ScreenGroupService.Menu> t = ScreenGroupService.order(all, typeTree);
        assertThat(t.stream().map(ScreenGroupService.Menu::id)).containsExactly("A0", "A1", "B1");
        assertThat(t.get(0).path()).isEqualTo("시스템관리 > 관리 > 권한");
        ScreenGroupService.Opts source = new ScreenGroupService.Opts(java.util.Set.of(), "SCR", "COM", "SOURCE", types);
        assertThat(ScreenGroupService.order(all, source).stream().map(ScreenGroupService.Menu::id)).containsExactly("B1", "A1", "A0");
        assertThat(ScreenGroupService.order(all, new ScreenGroupService.Opts(java.util.Set.of(), "SCR", "COM", "MENU_ID", types))
                .stream().map(ScreenGroupService.Menu::id)).containsExactly("A0", "A1", "B1");
    }
}
