package com.testmanager.analyzer.run;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;
import com.testmanager.analyzer.system.rule.SettingsTree;

/**
 * The analysis settings of one RUN (system_info_manager 5.4, 5.5). A RUN with a settings snapshot (SETTINGS_JSON) runs
 * and re-runs with it; an older RUN without one gets the global settings with its OPTIONS_JSON source-unit values
 * (phase 1), as before. Pipeline stages read these instead of the injected global AnalyzerProperties.
 */
@Component
public class RunSettings {

    private final EffectiveSettingsResolver resolver;
    private final AnalysisRunMapper runs;

    public RunSettings(EffectiveSettingsResolver resolver, AnalysisRunMapper runs) {
        this.resolver = resolver;
        this.runs = runs;
    }

    public AnalyzerProperties of(RunRecord run) {
        if (run != null && run.getSettingsJson() != null && !run.getSettingsJson().isBlank()) {
            return resolver.fromSnapshot(run.getSettingsJson());
        }
        return legacy(resolver.global(), run);
    }

    public AnalyzerProperties of(long runId) {
        return of(runs.findRun(runId));
    }

    /** Global settings with the phase-1 OPTIONS_JSON values of the RUN (exclude / JAR folders, tests, charset, Java level). */
    static AnalyzerProperties legacy(AnalyzerProperties current, RunRecord run) {
        // before phase 2 every system ran with the former global values (cocm/**, GenericController, MS949, ...)
        AnalyzerProperties global = com.testmanager.analyzer.system.rule.LegacyRules.apply(current);
        AnalyzerProperties p = SettingsTree.copy(global);
        RunOptions o = RunOptions.of(run);
        p.getSource().setExcludeDirs(o.excludeDirs(global));
        p.getSource().setLibDirs(o.libDirs(global));
        p.getSource().setIncludeTestSources(o.includeTestSources(global));
        p.setCharsetFallback(o.charset() != null ? o.charset() : global.getCharsetFallback());
        p.setLanguageLevel(o.languageLevel(global));
        return p;
    }
}
