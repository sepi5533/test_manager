package com.testmanager.analyzer.frontend.react;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;

/** Reads the JSON Lines written by fe-extract.js into records grouped by type (design 6.2). */
public final class FactJsonReader {

    /** Records of one extraction. */
    public record Facts(Map<String, Object> config, List<Map<String, Object>> screens, List<Map<String, Object>> rels,
                        List<Map<String, Object>> elements, List<Map<String, Object>> events,
                        List<Map<String, Object>> calls, Map<String, String> aliases, List<Map<String, Object>> urlRefs,
                        List<Map<String, Object>> screenFiles) {

        public static Facts empty() {
            return new Facts(new LinkedHashMap<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                    new ArrayList<>(), new ArrayList<>(), new LinkedHashMap<>(), new ArrayList<>(), new ArrayList<>());
        }
    }

    private FactJsonReader() {
    }

    @SuppressWarnings("unchecked")
    public static Facts read(Path file) throws IOException {
        Facts f = Facts.empty();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            Map<String, Object> r = JsonUtil.toMap(line);
            switch (String.valueOf(r.get("t"))) {
                case "config" -> f.config().putAll(r);
                case "screen" -> f.screens().add(r);
                case "rel" -> f.rels().add(r);
                case "element" -> f.elements().add(r);
                case "event" -> f.events().add(r);
                case "call" -> f.calls().add(r);
                case "alias" -> f.aliases().putIfAbsent(s(r, "from"), s(r, "to")); // legacy menu URL -> route
                case "urlref" -> f.urlRefs().add(r); // a URL string of the sources, not a screen call
                case "screenFile" -> f.screenFiles().add(r); // the project files a screen uses (change impact)
                default -> {
                }
            }
        }
        return f;
    }

    static String s(Map<String, Object> r, String k) {
        Object v = r.get(k);
        return v == null ? null : String.valueOf(v);
    }

    static Integer i(Map<String, Object> r, String k) {
        Object v = r.get(k);
        return v instanceof Number n ? n.intValue() : null;
    }

    static boolean b(Map<String, Object> r, String k) {
        return Boolean.TRUE.equals(r.get(k));
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> list(Map<String, Object> r, String k) {
        Object v = r.get(k);
        return v instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
    }
}
