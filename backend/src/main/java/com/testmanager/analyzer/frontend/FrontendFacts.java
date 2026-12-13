package com.testmanager.analyzer.frontend;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ParamBindingFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;

/** All frontend facts of one RUN, filled stage by stage (FE_SCANNED → FE_PARSED → FE_LINKED). */
public class FrontendFacts {

    public final Map<String, FrontendConfig> configs = new LinkedHashMap<>();
    public final List<MenuFact> menus = new ArrayList<>();
    public final List<ScreenFact> screens = new ArrayList<>();
    public final List<ViewResolveFact> viewResolves = new ArrayList<>();
    public final List<ScreenRelFact> rels = new ArrayList<>();
    public final List<ElementFact> elements = new ArrayList<>();
    public final List<EventFact> events = new ArrayList<>();
    public final List<ApiCallFact> calls = new ArrayList<>();
    public final List<MenuScreenFact> menuScreens = new ArrayList<>();
    public final List<MenuProgramFact> menuPrograms = new ArrayList<>();
    public final Map<String, Object> stats = new LinkedHashMap<>();
    /** Decisions of the RUN, applied across stages (MENU/SCREEN_TYPE at scan, the rest while linking). */
    public com.testmanager.analyzer.frontend.link.DecisionApplier decisions;

    public List<ParamBindingFact> params() {
        List<ParamBindingFact> out = new ArrayList<>();
        calls.forEach(c -> out.addAll(c.getParams()));
        return out;
    }

    public ScreenFact screen(long id) {
        return screens.stream().filter(s -> s.getScreenId() == id).findFirst().orElse(null);
    }
}
