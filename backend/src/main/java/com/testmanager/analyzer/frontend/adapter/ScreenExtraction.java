package com.testmanager.analyzer.frontend.adapter;

import java.util.ArrayList;
import java.util.List;

import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;

/** What an adapter extracted from one screen (design 3.4). Parameters travel inside the calls. */
public record ScreenExtraction(List<ElementFact> elements, List<EventFact> events, List<ApiCallFact> calls,
                               List<ScreenRelFact> rels) {

    public static ScreenExtraction empty() {
        return new ScreenExtraction(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }
}
