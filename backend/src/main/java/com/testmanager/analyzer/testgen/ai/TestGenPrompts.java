package com.testmanager.analyzer.testgen.ai;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.testmanager.analyzer.ai.llm.LlmRequest.Message;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * Step-4 prompt set {@code classpath:ai/prompts/p4-…/} (step4 10.1): system + case / data / sql
 * templates, output schemas and few-shot pairs. {@code hash} covers every file (cache key).
 */
public record TestGenPrompts(String version, String hash, double temperature, double retryTemperature, String system,
                             Map<Pass, String> templates, Map<Pass, Map<String, Object>> schemas, Map<Pass, List<Example>> shots) {

    public static final String PLACEHOLDER = "{{grounding}}";
    private static final Map<String, TestGenPrompts> CACHE = new ConcurrentHashMap<>();

    /** T1 / T2 / T3 and their TB_AI_CALL_LOG.PASS_NO (3 / 4 / 5). */
    public enum Pass {
        T1("case", 3), T2("data", 4), T3("sql", 5);

        public final String file;
        public final int passNo;

        Pass(String file, int passNo) {
            this.file = file;
            this.passNo = passNo;
        }
    }

    public record Example(Map<String, Object> input, Map<String, Object> output) {
    }

    public static TestGenPrompts load(String version) {
        if (version == null || !version.matches("[A-Za-z0-9._-]{1,50}")) {
            throw new IllegalArgumentException("invalid prompt version " + version);
        }
        return CACHE.computeIfAbsent(version, TestGenPrompts::read);
    }

    @SuppressWarnings("unchecked")
    private static TestGenPrompts read(String version) {
        String base = "ai/prompts/" + version + "/";
        String manifestText = text(base + "manifest.json");
        Map<String, Object> manifest = JsonUtil.toMap(manifestText);
        StringBuilder all = new StringBuilder(manifestText);
        String system = text(base + "system.md");
        all.append(system);
        Map<Pass, String> templates = new java.util.EnumMap<>(Pass.class);
        Map<Pass, Map<String, Object>> schemas = new java.util.EnumMap<>(Pass.class);
        Map<Pass, List<Example>> shots = new java.util.EnumMap<>(Pass.class);
        Map<String, Object> fewshot = (Map<String, Object>) manifest.getOrDefault("fewshot", Map.of());
        for (Pass p : Pass.values()) {
            String t = text(base + p.file + ".user.md");
            String s = text(base + p.file + ".schema.json");
            all.append(t).append(s);
            templates.put(p, t.strip());
            Map<String, Object> schema = JsonUtil.toMap(s);
            schema.remove("$schema");
            schemas.put(p, schema);
            List<Example> ex = new ArrayList<>();
            for (Object f : (List<Object>) fewshot.getOrDefault(p.file, List.of())) {
                String et = text(base + f);
                all.append(et);
                Map<String, Object> m = JsonUtil.toMap(et);
                ex.add(new Example((Map<String, Object>) m.get("input"), (Map<String, Object>) m.get("output")));
            }
            shots.put(p, List.copyOf(ex));
        }
        double temp = manifest.get("temperature") instanceof Number n ? n.doubleValue() : 0;
        double retry = manifest.get("retryTemperature") instanceof Number n ? n.doubleValue() : 0.2;
        return new TestGenPrompts(version, HashUtil.sha256Hex(all.toString()).substring(0, 16), temp, retry, system.strip(),
                templates, schemas, shots);
    }

    /** The same set with the system's business context in the system message; the hash (cache key) changes with it. */
    public TestGenPrompts withSystemContext(String context) {
        if (context == null || context.isBlank()) {
            return this;
        }
        return new TestGenPrompts(version, HashUtil.sha256Hex(hash + context).substring(0, 16), temperature, retryTemperature,
                system + com.testmanager.analyzer.ai.prompt.PromptSet.SYSTEM_CONTEXT_HEADER + context.strip(), templates, schemas, shots);
    }

    public List<Message> messages(Pass pass, String factsJson) {
        String template = templates.get(pass);
        List<Message> out = new ArrayList<>();
        out.add(Message.system(system));
        for (Example e : shots.get(pass)) {
            out.add(Message.user(template.replace(PLACEHOLDER, JsonUtil.toJson(e.input()))));
            out.add(Message.assistant(JsonUtil.toJson(e.output())));
        }
        out.add(Message.user(template.replace(PLACEHOLDER, factsJson)));
        return out;
    }

    private static String text(String path) {
        try (InputStream in = TestGenPrompts.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("prompt resource not found: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
