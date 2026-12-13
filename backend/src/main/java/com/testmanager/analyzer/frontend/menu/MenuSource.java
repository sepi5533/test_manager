package com.testmanager.analyzer.frontend.menu;

import java.util.List;

import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.model.IssueCollector;

/** Where menus come from (design 4): target DB, uploaded CSV, source-tree definition. */
public interface MenuSource {

    /** DB / FILE / STATIC */
    String kind();

    List<MenuFact> load(IssueCollector issues);
}
