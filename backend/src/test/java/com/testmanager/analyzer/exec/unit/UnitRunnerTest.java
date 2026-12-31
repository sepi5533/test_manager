package com.testmanager.analyzer.exec.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.config.AnalyzerProperties;

/** Real JUnit runs of a small target compiled here. */
class UnitRunnerTest {

    @TempDir
    static Path dir;
    static UnitRunner runner;
    static List<String> libs;

    @BeforeAll
    static void target() throws Exception {
        Path src = Files.createDirectories(dir.resolve("p/src/main/java/demo"));
        Files.writeString(src.resolve("Svc.java"), """
                package demo;
                import java.util.*;
                public class Svc {
                    public interface Dao { List<Map<String, Object>> rows(String id); int save(String id); }
                    public record Row(String id, String userName, java.math.BigDecimal score, Map<String, Object> more) {}
                    private final Dao dao;
                    public Svc(Dao dao) { this.dao = dao; }
                    static int twice(int n) { return n * 2; }
                    public List<Row> list(String id) {
                        return dao.rows(id).stream().map(r -> new Row((String) r.get("ID"), "홍길동", new java.math.BigDecimal("90"), new LinkedHashMap<>(Map.of("k", 1)))).toList();
                    }
                    public void save(String id) { if (id.isEmpty()) throw new IllegalArgumentException("빈 값"); dao.save(id); }
                    public Set<String> set() { dao.rows(Map.of("b", 1, "a", 2, "c", 3).toString().length() + ""); return Set.of("b", "a", "c"); }
                    public String env() { return String.valueOf(System.getenv("TM_SECRET_FOR_TEST")) + System.getenv().keySet().stream().filter(k -> k.contains("DB") || k.contains("KEY")).toList(); }
                }
                """);
        Path classes = Files.createDirectories(dir.resolve("p/target/classes"));
        assertThat(javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null, "-encoding", "UTF-8", "-d", classes.toString(), src.resolve("Svc.java").toString())).isZero();
        AnalyzerProperties props = new AnalyzerProperties();
        props.setWorkspaceDir(dir.resolve("work").toString());
        runner = new UnitRunner(props);
        String cp = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        libs = Arrays.stream(cp.split(java.util.regex.Pattern.quote(File.pathSeparator))).filter(e -> e.matches(".*(junit|mockito|byte-buddy|objenesis|opentest4j|apiguardian|jspecify).*\\.jar")).collect(Collectors.toList());
    }

    private static UnitCase call(String id, String method, Map<String, Object> args, Map<String, Object> stubs, List<String> ignore, Map<String, Object> expect) {
        return new UnitCase(id, id, "demo.Svc", method, args.keySet().stream().map(k -> new UnitCase.Param(args.get(k) instanceof Integer ? "int" : "String", k)).toList(), args, false,
                stubs, Map.of(), List.of("ID"), ignore, expect);
    }

    private static Map<String, Object> m(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    @SuppressWarnings("unchecked")
    void comparesItemByItemAndFindsEveryWrongExpectation() throws Exception {
        Map<String, Object> row = m("id", "TM_ID", "userName", "홍길동", "score", 90, "more", m("k", 1));
        Map<String, Object> wrong = m("id", "X", "userName", "홍길동", "score", "90", "more", m());
        List<UnitCase> cases = List.of(
                call("ok", "list", m("id", "A"), Map.of(), List.of(), m("return", List.of(row), "calls", List.of("Dao.rows(\"A\")"))),
                call("bad", "list", m("id", "A"), Map.of(), List.of(), m("return", List.of(wrong, wrong), "calls", List.of())),
                call("skip", "list", m("id", "A"), Map.of(), List.of("return[*].id"), m("return", List.of(m("id", "X", "userName", "홍길동", "score", 90.0, "more", m("k", 1))))),
                call("stub", "list", m("id", "A"), m("Dao.rows", List.of()), List.of(), m("return", List.of())),
                call("thrown", "save", m("id", ""), Map.of(), List.of(), m("throws", m("type", "IllegalArgumentException", "message", "빈 값"), "calls", List.of())),
                call("isStatic", "twice", m("n", 4), Map.of(), List.of(), m("return", 8)),
                call("set", "set", m(), Map.of(), List.of(), m("return", List.of("a", "b", "c"))),
                call("none", "nothing", m("n", 4), Map.of(), List.of(), m("return", 8)),
                call("env", "env", m(), Map.of(), List.of(), m("return", "null[]")));
        Map<String, Object> r = runner.run(dir.resolve("p"), libs, cases, k -> k.equalsIgnoreCase("userName"), dir.resolve("out"));
        Map<String, Map<String, Object>> by = new LinkedHashMap<>();
        ((List<Map<String, Object>>) r.get("cases")).forEach(c -> by.put((String) c.get("id"), c));

        for (String ok : List.of("ok", "skip", "stub", "thrown", "isStatic", "env", "set")) {
            assertThat(by.get(ok).get("status")).as(ok + " " + by.get(ok)).isEqualTo("SUCCESSFUL");
        }
        assertThat((List<String>) by.get("bad").get("mismatch")).containsExactlyInAnyOrder("return 건수", "return[0].id", "return[0].score", "return[0].more", "return[0].more.k",
                "return[1].id", "return[1].userName", "return[1].score", "return[1].more", "calls 건수", "calls[0]");
        assertThat((String) by.get("none").get("setupError")).contains("찾지 못함");
        String stored = Files.readString(dir.resolve("out/result.json"));
        assertThat(stored).doesNotContain("홍길동").contains("****");
        assertThat(Files.readString(dir.resolve("out/junit.xml"))).contains("tests=\"9\" failures=\"2\"");
        assertThat(dir.resolve("out/GeneratedTest.java")).exists();
        try (var left = Files.list(dir.resolve("work/unit"))) {
            assertThat(left.map(p -> p.getFileName().toString()).toList()).allMatch(n -> n.startsWith("h-"));
        }
    }

    @Test
    void saysWhyItCannotRun() {
        assertThatThrownBy(() -> runner.run(dir, libs, List.of(), k -> false, dir.resolve("o2"))).isInstanceOf(UnitRunner.Unavailable.class).hasMessageContaining("컴파일된 클래스가 없음");
        assertThatThrownBy(() -> runner.run(dir.resolve("p"), List.of("x.jar"), List.of(), k -> false, dir.resolve("o3"))).hasMessageContaining("JUnit 5와 Mockito");
    }
}
