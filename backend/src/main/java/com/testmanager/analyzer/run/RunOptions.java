package com.testmanager.analyzer.run;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.RunRecord;

/**
 * Source-unit values a RUN carries in OPTIONS_JSON (system_info_manager 4.6): extra exclude folders, extra JAR
 * folders, test sources, charset and Java language level. A value that is absent falls back to the global
 * analyzer setting, so a RUN without them behaves exactly as before. List values are added to the global list.
 */
public record RunOptions(List<String> excludeDirs, List<String> libDirs, Boolean includeTestSources, String charset,
                         String languageLevel) {

    public static final String EXCLUDE_DIRS = "excludeDirs";
    public static final String LIB_DIRS = "libDirs";
    public static final String INCLUDE_TEST = "includeTestSources";
    public static final String CHARSET = "charset";
    public static final String LANGUAGE_LEVEL = "languageLevel";

    public static RunOptions of(RunRecord run) {
        return of(run == null ? null : run.getOptionsJson());
    }

    public static RunOptions of(String optionsJson) {
        Map<String, Object> m = optionsJson == null || optionsJson.isBlank() ? Map.of() : JsonUtil.toMap(optionsJson);
        if (m == null) {
            m = Map.of();
        }
        Object test = m.get(INCLUDE_TEST);
        return new RunOptions(strings(m.get(EXCLUDE_DIRS)), strings(m.get(LIB_DIRS)),
                test instanceof Boolean b ? b : null, text(m.get(CHARSET)), text(m.get(LANGUAGE_LEVEL)));
    }

    public List<String> excludeDirs(AnalyzerProperties props) {
        return union(props.getSource().getExcludeDirs(), excludeDirs);
    }

    public List<String> libDirs(AnalyzerProperties props) {
        return union(props.getSource().getLibDirs(), libDirs);
    }

    public boolean includeTestSources(AnalyzerProperties props) {
        return includeTestSources != null ? includeTestSources : props.getSource().isIncludeTestSources();
    }

    public Charset charset(AnalyzerProperties props) {
        return Charset.forName(charset != null ? charset : props.getCharsetFallback());
    }

    public String languageLevel(AnalyzerProperties props) {
        return languageLevel != null ? languageLevel : props.getLanguageLevel();
    }

    private static List<String> union(Collection<String> global, List<String> extra) {
        LinkedHashSet<String> all = new LinkedHashSet<>(global == null ? List.of() : global);
        all.addAll(extra);
        return new ArrayList<>(all);
    }

    private static List<String> strings(Object v) {
        List<String> out = new ArrayList<>();
        if (v instanceof Collection<?> c) {
            for (Object o : c) {
                String s = text(o);
                if (s != null) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    private static String text(Object v) {
        return v == null || v.toString().isBlank() ? null : v.toString().strip();
    }
}
