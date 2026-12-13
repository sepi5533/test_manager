package com.testmanager.analyzer.run;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

import com.testmanager.analyzer.extract.JavaFactExtractor;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.source.AcquiredSource;
import com.testmanager.analyzer.source.SourceInventory;
import com.testmanager.analyzer.sql.SqlAnalyzer;

import lombok.Getter;
import lombok.Setter;

/** In-memory state of one RUN while the pipeline runs. */
@Getter
@Setter
public class RunContext {
    private final RunRecord run;
    private final LongSupplier ids;
    private final Map<String, Object> stats = new LinkedHashMap<>();
    private final Map<String, Map<String, Integer>> issueCounts = new LinkedHashMap<>();
    private AcquiredSource source;
    private SourceInventory inventory;
    private JavaFactExtractor.Result java;
    private SqlAnalyzer.Result sql;
    private java.util.List<com.testmanager.analyzer.model.FlowFact> flows;
    private com.testmanager.analyzer.frontend.FrontendFacts frontend;
    private com.testmanager.analyzer.frontend.FrontendAnalyzer frontendAnalyzer;
    private com.testmanager.analyzer.frontend.adapter.FrontendInventory frontendInventory;
    /** Effective analysis settings of this RUN (snapshot, system_info_manager 5.4); stages read these, not the global ones. */
    private com.testmanager.analyzer.config.AnalyzerProperties settings;

    public RunContext(RunRecord run, LongSupplier ids) {
        this.run = run;
        this.ids = ids;
    }

    public com.testmanager.analyzer.config.AnalyzerProperties settings() {
        return settings;
    }

    public long runId() {
        return run.getRunId();
    }
}
