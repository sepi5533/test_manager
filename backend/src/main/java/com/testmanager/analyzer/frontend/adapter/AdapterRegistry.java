package com.testmanager.analyzer.frontend.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.jsp.JspAdapter;
import com.testmanager.analyzer.frontend.react.ReactAdapter;

/** Adapters enabled by analyzer.frontend.adapters (design 3.4). New per RUN: adapters cache parsed files. */
public final class AdapterRegistry {

    private AdapterRegistry() {
    }

    public static List<FrontendAdapter> create(AnalyzerProperties.Frontend settings) {
        List<FrontendAdapter> out = new ArrayList<>();
        for (String a : settings.getAdapters()) {
            switch (a.toUpperCase(Locale.ROOT)) {
                case "JSP" -> out.add(new JspAdapter(settings));
                case "REACT" -> out.add(new ReactAdapter(settings));
                default -> {
                }
            }
        }
        return out;
    }
}
