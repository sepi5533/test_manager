package com.testmanager.analyzer.frontend.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.frontend.model.MenuFact;

/**
 * Fills what a flat menu list leaves out (design 4): level from the parent chain, system name
 * (root), business group (second level) and middle menu (parent) names. Explicit values win.
 */
public final class MenuTree {

    private MenuTree() {
    }

    public static List<MenuFact> complete(List<MenuFact> menus) {
        Map<String, MenuFact> byId = new HashMap<>();
        menus.forEach(m -> byId.putIfAbsent(m.getMenuId(), m));
        for (MenuFact m : menus) {
            List<MenuFact> chain = new ArrayList<>(); // root ... parent
            MenuFact p = m.getParentMenuId() == null ? null : byId.get(m.getParentMenuId());
            while (p != null && chain.size() < 10 && !chain.contains(p) && p != m) {
                chain.add(0, p);
                p = p.getParentMenuId() == null ? null : byId.get(p.getParentMenuId());
            }
            if (m.getMenuLevel() <= 0) {
                m.setMenuLevel(Math.min(99, chain.size() + 1));
            }
            if (!chain.isEmpty()) {
                if (m.getSystemName() == null) {
                    m.setSystemName(chain.get(0).getMenuName());
                }
                if (m.getMenuGroupName() == null && chain.size() >= 3) {
                    m.setMenuGroupName(chain.get(1).getMenuName());
                }
                if (m.getMidMenuName() == null && chain.size() >= 2) {
                    m.setMidMenuName(chain.get(chain.size() - 1).getMenuName());
                }
            }
        }
        return menus;
    }
}
