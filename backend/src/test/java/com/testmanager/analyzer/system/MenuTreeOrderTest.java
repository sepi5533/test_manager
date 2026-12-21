package com.testmanager.analyzer.system;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.frontend.model.MenuFact;

class MenuTreeOrderTest {

    private static MenuFact m(String id, String parent, int level, int sort, int row) {
        MenuFact f = new MenuFact();
        f.setMenuId(id);
        f.setParentMenuId(parent);
        f.setMenuLevel(level);
        f.setSortOrder(sort);
        f.setSourceRowNo(row);
        return f;
    }

    @Test
    void groupsChildrenUnderTheirTopMenu() {
        // source rows come ordered by level, as the cpms query returns them
        List<MenuFact> in = List.of(
                m("A", null, 1, 1, 1), m("B", null, 1, 2, 2),
                m("B1", "B", 2, 1, 3), m("A2", "A", 2, 2, 4), m("A1", "A", 2, 1, 5),
                m("A11", "A1", 3, 1, 6), m("B11", "B1", 3, 1, 7), m("A21", "A2", 3, 1, 8));
        List<String> ids = SystemMenuSourceService.treeOrder(in).stream().map(MenuFact::getMenuId).toList();
        assertThat(ids).containsExactly("A", "A1", "A11", "A2", "A21", "B", "B1", "B11");
    }

    @Test
    void keepsOrphansAndCycles() {
        List<MenuFact> in = List.of(m("X", "MISSING", 2, 1, 1), m("C1", "C2", 2, 1, 2), m("C2", "C1", 2, 2, 3));
        assertThat(SystemMenuSourceService.treeOrder(in)).hasSize(3);
    }
}
