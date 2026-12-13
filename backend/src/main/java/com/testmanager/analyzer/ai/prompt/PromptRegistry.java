package com.testmanager.analyzer.ai.prompt;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Loads {@code classpath:ai/prompts/{version}/} (design 7.1). Prompts are resources, not code
 * strings; the manifest lists the files and the few-shot pairs so loading works inside the jar.
 */
public final class PromptRegistry {

    private static final Map<String, PromptSet> CACHE = new ConcurrentHashMap<>();

    private PromptRegistry() {
    }

    public static PromptSet load(String version) {
        if (version == null || !version.matches("[A-Za-z0-9._-]{1,50}")) {
            throw new IllegalArgumentException("invalid prompt version " + version);
        }
        return CACHE.computeIfAbsent(version, PromptRegistry::read);
    }

    @SuppressWarnings("unchecked")
    private static PromptSet read(String version) {
        String base = "ai/prompts/" + version + "/";
        String manifestText = text(base + "manifest.json");
        Map<String, Object> manifest = JsonUtil.toMap(manifestText);
        StringBuilder all = new StringBuilder(manifestText);
        String system = text(base + "system.md");
        String method = text(base + "method.user.md");
        String flow = text(base + "flow.user.md");
        String methodSchema = text(base + "method.schema.json");
        String flowSchema = text(base + "flow.schema.json");
        all.append(system).append(method).append(flow).append(methodSchema).append(flowSchema);
        Map<String, Object> shots = (Map<String, Object>) manifest.getOrDefault("fewshot", Map.of());
        List<PromptSet.Example> methodShots = examples(base, (List<Object>) shots.getOrDefault("method", List.of()), all);
        List<PromptSet.Example> flowShots = examples(base, (List<Object>) shots.getOrDefault("flow", List.of()), all);
        double temp = num(manifest.get("temperature"), 0);
        double retryTemp = num(manifest.get("retryTemperature"), 0.2);
        return new PromptSet(version, HashUtil.sha256Hex(all.toString()).substring(0, 16), temp, retryTemp,
                system.strip(), method.strip(), flow.strip(), withoutMeta(JsonUtil.toMap(methodSchema)),
                withoutMeta(JsonUtil.toMap(flowSchema)), methodShots, flowShots);
    }

    @SuppressWarnings("unchecked")
    private static List<PromptSet.Example> examples(String base, List<Object> files, StringBuilder all) {
        List<PromptSet.Example> out = new ArrayList<>();
        for (Object f : files) {
            String t = text(base + f);
            all.append(t);
            Map<String, Object> m = JsonUtil.toMap(t);
            out.add(new PromptSet.Example((Map<String, Object>) m.get("input"), (Map<String, Object>) m.get("output")));
        }
        return List.copyOf(out);
    }

    /** "$schema" is documentation; some engines reject unknown top-level keywords. */
    private static Map<String, Object> withoutMeta(Map<String, Object> schema) {
        schema.remove("$schema");
        return schema;
    }

    private static double num(Object v, double dflt) {
        return v instanceof Number n ? n.doubleValue() : dflt;
    }

    private static String text(String path) {
        try (InputStream in = PromptRegistry.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("prompt resource not found: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
