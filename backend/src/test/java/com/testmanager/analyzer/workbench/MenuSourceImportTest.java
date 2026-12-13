package com.testmanager.analyzer.workbench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.service.FrontendService;

/** Per-project menu source of the work-order screen: query rows → stored CSV → menu facts (no DB needed). */
class MenuSourceImportTest {

    @TempDir
    Path tmp;

    private FrontendService service() {
        AnalyzerProperties props = new AnalyzerProperties();
        props.setWorkspaceDir(tmp.toString());
        return new FrontendService(props, null, null, null, null);
    }

    private static List<Object> r(Object... v) {
        return new ArrayList<>(Arrays.asList(v));
    }

    @Test
    void queryRowsAreStoredAsCsvAndReadBack() throws Exception {
        FrontendService fe = service();
        List<String> cols = List.of("MENU_ID", "PARENT_MENU_ID", "MENU_NAME", "MENU_LEVEL", "ENTRY_URL", "SORT_ORDER", "USE_YN");
        List<List<Object>> rows = List.of(
                r("CPW_010000", null, "내부통제 점검", 1, null, 2, "Y"),
                r("CPW_010100", "CPW_010000", "준법점검, \"정기\"", 2, null, 1, "Y"),
                r("CPW_010101", "CPW_010100", "점검 목록", 3, "/cpw/chk/list.do", 1, "Y"));
        Map<String, Object> out = fe.importMenuRows("CPMS", cols, rows, "SELECT 1 FROM DUAL");
        assertThat(out.get("menus")).isEqualTo(3);
        assertThat(out.get("withEntryUrl")).isEqualTo(1L);
        assertThat(Files.readString(tmp.resolve("menus/CPMS.sql"))).isEqualTo("SELECT 1 FROM DUAL");

        Map<String, Object> src = fe.menuSource("CPMS");
        assertThat(src.get("uploaded")).isEqualTo(true);
        assertThat(src.get("query")).isEqualTo("SELECT 1 FROM DUAL");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> preview = (List<Map<String, Object>>) src.get("preview");
        assertThat(preview).extracting(m -> m.get("menuName")).contains("준법점검, \"정기\"");
        assertThat(preview).filteredOn(m -> "CPW_010101".equals(m.get("menuId")))
                .singleElement().satisfies(m -> assertThat(m.get("entryUrl")).isEqualTo("/cpw/chk/list.do"));

        fe.deleteMenus("CPMS");
        assertThat(fe.menuSource("CPMS").get("uploaded")).isEqualTo(false);
    }

    @Test
    void rowsWithoutMenuColumnsAreRejectedAndBadProjectCodes() {
        FrontendService fe = service();
        List<List<Object>> rows = List.of(r("a", "b"));
        assertThatThrownBy(() -> fe.importMenuRows("CPMS", List.of("X", "Y"), rows, null)).isInstanceOf(AnalyzerException.class);
        assertThatThrownBy(() -> fe.menuSource("../etc")).isInstanceOf(AnalyzerException.class);
        assertThat(Files.exists(tmp.resolve("menus/CPMS.csv"))).isFalse();
    }
}
