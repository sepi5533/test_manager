package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.JsonUtil;

/** Definitions that refer to each other (docs/ontology 08, 7.3: step 2). No DB. */
class OntologyDefinitionTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Pattern RULE = Pattern.compile("\\b(?:DEF|INF|POL)-(?:[A-Z]+-)?\\d{2}\\b");
    private static final Pattern REGISTERED = Pattern.compile("INSERT INTO ONT_RULE_VERSION [^;]*?VALUES \\('([A-Z0-9-]+)', '([0-9.]+)', '([A-Z]+)', '(\\{.*?\\})', '([A-Z]+)'");

    @Test
    void migrationsAreNumberedWithoutGaps() throws IOException {
        List<Integer> versions = new ArrayList<>();
        for (Path p : files(MIGRATIONS, ".sql")) {
            Matcher m = Pattern.compile("V(\\d+)__[a-z0-9_]+\\.sql").matcher(p.getFileName().toString());
            assertThat(m.matches()).as(p.toString()).isTrue();
            versions.add(Integer.valueOf(m.group(1)));
        }
        assertThat(versions.stream().sorted().toList()).isEqualTo(IntStream.rangeClosed(1, versions.size()).boxed().toList());
    }

    /** A rule the code names in its answers must be registered with a version. */
    @Test
    void rulesInTheCodeAreRegistered() throws IOException {
        Map<String, Map<String, Object>> registered = registered();
        assertThat(registered).hasSizeGreaterThan(50);
        TreeSet<String> missing = new TreeSet<>();
        for (Path p : files(Path.of("src/main/java"), ".java")) {
            Matcher text = Pattern.compile("\"(?:[^\"\\\\\\n]|\\\\.)*\"").matcher(Files.readString(p).replaceAll("(?m)^\\s*(?:/?\\*|//).*$", ""));
            while (text.find()) {
                Matcher id = RULE.matcher(text.group());
                while (id.find()) {
                    if (!registered.containsKey(id.group())) {
                        missing.add(id.group() + " (" + p.getFileName() + ")");
                    }
                }
            }
        }
        assertThat(missing).isEmpty();
    }

    @Test
    void registeredRulesAreWellFormed() throws IOException {
        assertThat(registered()).allSatisfy((id, d) -> {
            assertThat(id).startsWith(d.get("layer") + "-");
            assertThat((String) d.get("name")).isNotBlank();
            // the classes named by a rule are there
            Matcher cls = Pattern.compile("(?<![.\\w])[A-Z][a-z]\\w+").matcher(String.valueOf(d.get("implementedBy")));
            while (cls.find()) {
                assertThat(CLASSES).as(id).contains(cls.group());
            }
        });
    }

    private static final java.util.Set<String> CLASSES = classes();

    private static java.util.Set<String> classes() {
        try {
            return files(Path.of("src/main/java"), ".java").stream().map(p -> p.getFileName().toString().replace(".java", "")).collect(java.util.stream.Collectors.toSet());
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static Map<String, Map<String, Object>> registered() throws IOException {
        Map<String, Map<String, Object>> out = new TreeMap<>();
        for (Path p : files(MIGRATIONS, ".sql")) {
            Matcher m = REGISTERED.matcher(Files.readString(p));
            while (m.find()) {
                Map<String, Object> d = new java.util.LinkedHashMap<>(JsonUtil.toMap(m.group(4).replace("''", "'")));
                d.put("layer", m.group(3));
                out.put(m.group(1), d);
            }
        }
        return out;
    }

    private static List<Path> files(Path dir, String suffix) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(suffix)).sorted().toList();
        }
    }
}
