package com.testmanager.analyzer.system.rule;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import com.testmanager.analyzer.config.AnalyzerProperties;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The global values before system_info_manager phase 2 (system/legacy-analyze-rules.json). A RUN made before phase 2
 * has no settings snapshot: it ran with these values for every system, so they are put back when its settings are
 * estimated (RUN settings view, screen group rebuild of an old RUN).
 */
public final class LegacyRules {

    private static final JsonNode FILE = load();

    private LegacyRules() {
    }

    /** The legacy file: {charset, rules: [{key, mergeMode, value, memo}]}. */
    public static JsonNode file() {
        return FILE;
    }

    /** global with the former global values applied (rules merged, charset fallback). */
    public static AnalyzerProperties apply(AnalyzerProperties global) {
        ObjectNode tree = SettingsTree.toTree(global);
        for (JsonNode r : FILE.get("rules")) {
            SettingsTree.merge(tree, r.get("key").asString(), r.get("value"), r.get("mergeMode").asString());
        }
        AnalyzerProperties p = SettingsTree.fromTree(tree);
        if (FILE.hasNonNull("charset")) {
            p.setCharsetFallback(FILE.get("charset").asString());
        }
        return p;
    }

    private static JsonNode load() {
        try (InputStream in = LegacyRules.class.getResourceAsStream("/system/legacy-analyze-rules.json")) {
            if (in == null) {
                throw new IllegalStateException("system/legacy-analyze-rules.json missing");
            }
            return SettingsTree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("system/legacy-analyze-rules.json not readable", e);
        }
    }
}
