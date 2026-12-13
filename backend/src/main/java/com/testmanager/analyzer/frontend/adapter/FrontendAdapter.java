package com.testmanager.analyzer.frontend.adapter;

import java.util.List;
import java.util.function.LongSupplier;

import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Technology adapter (design 3.4). Linking, aggregation and reports only see the facts adapters
 * return, so a new UI technology needs one new adapter.
 */
public interface FrontendAdapter {

    /** "JSP" | "REACT" */
    String techType();

    /** Whether the source tree holds screens of this technology. */
    boolean supports(FrontendInventory inventory);

    /** Read ViewResolver/Tiles or vite/tsconfig/env settings. */
    FrontendConfig readConfig(FrontendInventory inventory, IssueCollector issues);

    /** Screen inventory with stable keys and screen types (FE_SCANNED). */
    List<ScreenFact> discoverScreens(FrontendInventory inventory, FrontendConfig config, LongSupplier ids,
                                     IssueCollector issues);

    /**
     * Elements, events, calls and relations of one screen (FE_PARSED). {@code all} is the screen
     * inventory of this adapter so relations (include, import) can point at their targets.
     */
    ScreenExtraction extract(ScreenFact screen, List<ScreenFact> all, FrontendInventory inventory,
                             FrontendConfig config, LongSupplier ids, IssueCollector issues);
}
