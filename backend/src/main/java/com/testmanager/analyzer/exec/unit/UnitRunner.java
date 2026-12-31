package com.testmanager.analyzer.exec.unit;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Runs methods of a target system as JUnit tests in a separate process (테스트기능고도화설계서 5.3). It uses the classes the target's own
 * build left in its folder and reads them only; everything written goes to TestManager's work folder. The process gets no
 * environment of this server (DB accounts, keys) and no Spring context, so the business DB is out of its reach.
 */
@Component
public class UnitRunner {

    /** Cannot run at all: no compiled classes, no JUnit, time out. */
    public static class Unavailable extends RuntimeException {
        public Unavailable(String message) {
            super(message);
        }
    }

    private static final Logger log = LoggerFactory.getLogger(UnitRunner.class);
    private static final String TEST_CLASS = "GeneratedTest";
    private static final Pattern ENGINE = Pattern.compile("^(.*)[/\\\\]junit-platform-engine[/\\\\]([^/\\\\]+)[/\\\\]junit-platform-engine-[^/\\\\]+\\.jar$");
    private static final String DEPENDENCY_PLUGIN = "org.apache.maven.plugins:maven-dependency-plugin:";

    private final AnalyzerProperties props;

    public UnitRunner(AnalyzerProperties props) {
        this.props = props;
    }

    /**
     * @param project folder of the target system with its build file
     * @param entries class path given by a rule instead of the build tool's; may be empty
     * @param masked  names of values that may not be stored
     * @param out     folder for the test source, junit.xml and result.json; created
     * @return result.json: {java, junit, cases: [{id, status, inputs, actual, diff, mismatch, setupError, ..}]}, plus notes
     */
    public Map<String, Object> run(Path project, List<String> entries, List<UnitCase> cases, Predicate<String> masked, Path out) {
        try {
            List<String> notes = new ArrayList<>();
            Path classes = classes(project);
            Path harness;
            List<String> cp;
            synchronized (this) {
                cp = classpath(project, entries);
                harness = harness(cp);
            }
            for (String c : cases.stream().map(UnitCase::classFqn).distinct().toList()) {
                stale(project, classes, c, notes);
            }
            Files.createDirectories(out);
            Path src = out.resolve(TEST_CLASS + ".java");
            Files.writeString(src, UnitCode.source(TEST_CLASS, cases), StandardCharsets.UTF_8);
            Path tmp = Files.createTempDirectory(Files.createDirectories(work()), "run-");
            try {
                Path compiled = Files.createDirectories(tmp.resolve("classes"));
                List<String> all = new ArrayList<>(List.of(harness.toString(), compiled.toString(), classes.toString()));
                all.addAll(cp);
                Path args = argFile(tmp, all);
                Path console = tmp.resolve("console.log");
                AnalyzerProperties.Unit cfg = props.getExec().getUnit();
                int rc = process(tmp, console, cfg.getTimeoutSeconds(), java("java"), "-Xmx" + cfg.getMaxHeapMb() + "m", "-XX:+EnableDynamicAgentLoading", "-XX:TieredStopAtLevel=1",
                        "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "@" + args, "tmunit.Unit", src.toAbsolutePath().toString(),
                        "tmunit." + TEST_CLASS, compiled.toString(), tmp.toString());
                String text = Files.isRegularFile(console) ? Files.readString(console, StandardCharsets.UTF_8) : "";
                Path json = tmp.resolve("result.json");
                if (!Files.isRegularFile(json)) {
                    throw new Unavailable("JUnit 실행이 끝나지 않음 (종료 코드 " + rc + "): " + Texts.cut(text.strip(), 600));
                }
                Map<String, Object> r = JsonUtil.toMap(Files.readString(json, StandardCharsets.UTF_8));
                if (r.get("compileError") != null) {
                    throw new Unavailable("테스트 코드를 컴파일하지 못함: " + Texts.cut(String.valueOf(r.get("compileError")), 600));
                }
                r.put("notes", notes);
                r.put("console", Texts.cut(text.lines().filter(l -> !l.contains("Sharing is only supported") && !l.startsWith("WARNING:")).reduce("", (a, b) -> a + b + "\n").strip(), 4000));
                mask(r, masked);
                Files.writeString(out.resolve("result.json"), JsonUtil.toJson(r), StandardCharsets.UTF_8);
                if (Files.isRegularFile(tmp.resolve("junit.xml"))) {
                    Files.copy(tmp.resolve("junit.xml"), out.resolve("junit.xml"), StandardCopyOption.REPLACE_EXISTING);
                }
                return r;
            } finally {
                delete(tmp);
            }
        } catch (IOException e) {
            throw new Unavailable("JUnit 실행 준비 실패: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------ class path

    private Path work() {
        return Path.of(props.getWorkspaceDir(), "unit").toAbsolutePath();
    }

    static Path classes(Path project) {
        for (String d : List.of("target/classes", "build/classes/java/main")) {
            if (Files.isDirectory(project.resolve(d))) {
                return project.resolve(d).toAbsolutePath();
            }
        }
        throw new Unavailable("컴파일된 클래스가 없음: " + project + " (대상 시스템을 먼저 빌드하세요. target/classes 또는 build/classes/java/main)");
    }

    private List<String> classpath(Path project, List<String> entries) throws IOException {
        List<String> cp = new ArrayList<>();
        if (!entries.isEmpty()) {
            for (String e : entries) {
                if (e.endsWith("*")) {
                    try (Stream<Path> s = Files.list(Path.of(e.substring(0, e.length() - 1)))) {
                        s.filter(p -> p.toString().endsWith(".jar")).sorted().forEach(p -> cp.add(p.toString()));
                    }
                } else {
                    cp.add(e);
                }
            }
        } else {
            Path pom = project.resolve("pom.xml");
            if (!Files.isRegularFile(pom)) {
                throw new Unavailable("pom.xml이 없어 라이브러리 목록을 알 수 없음. 시스템 규칙 target.unit-classpath에 적으세요");
            }
            Path cache = Files.createDirectories(work()).resolve("cp-" + HashUtil.sha256Hex(pom.toAbsolutePath() + "\n" + Files.readString(pom, StandardCharsets.UTF_8)).substring(0, 16) + ".txt");
            if (!Files.isRegularFile(cache)) {
                resolve(project, pom, cache);
            }
            for (String e : Files.readString(cache, StandardCharsets.UTF_8).strip().split(Pattern.quote(File.pathSeparator))) {
                if (!Files.exists(Path.of(e))) {
                    Files.delete(cache);
                    throw new Unavailable("라이브러리 파일이 없어짐: " + e + ". 다시 실행하세요");
                }
                cp.add(e);
            }
        }
        if (cp.stream().noneMatch(e -> e.contains("mockito-core")) || cp.stream().noneMatch(e -> e.contains("junit-jupiter-engine"))) {
            throw new Unavailable("대상 시스템의 라이브러리에 JUnit 5와 Mockito가 있어야 함");
        }
        if (cp.stream().noneMatch(e -> e.contains("junit-platform-launcher"))) {
            Matcher m = cp.stream().map(ENGINE::matcher).filter(Matcher::matches).findFirst().orElse(null);
            Path jar = m == null ? null : Path.of(m.group(1), "junit-platform-launcher", m.group(2), "junit-platform-launcher-" + m.group(2) + ".jar");
            if (jar != null && !Files.isRegularFile(jar) && entries.isEmpty()) {
                maven(project, project.resolve("pom.xml"), work().resolve("maven.log"), "dependency:get", "-Dartifact=org.junit.platform:junit-platform-launcher:" + m.group(2));
            }
            if (jar == null || !Files.isRegularFile(jar)) {
                throw new Unavailable("junit-platform-launcher를 찾지 못함" + (jar == null ? "" : ": " + jar));
            }
            cp.add(jar.toString());
        }
        return cp;
    }

    /** Offline first, with a dependency plugin that is already here; then as the build itself would. */
    private void resolve(Path project, Path pom, Path cache) throws IOException {
        Path part = cache.resolveSibling(cache.getFileName() + ".part");
        Path mlog = cache.resolveSibling("maven.log");
        String file = "-Dmdep.outputFile=" + part;
        List<String[]> tries = new ArrayList<>();
        Path plugin = Path.of(System.getProperty("user.home"), ".m2/repository/org/apache/maven/plugins/maven-dependency-plugin");
        if (Files.isDirectory(plugin)) {
            try (Stream<Path> s = Files.list(plugin)) {
                s.filter(v -> Files.isRegularFile(v.resolve("maven-dependency-plugin-" + v.getFileName() + ".jar"))).sorted(java.util.Comparator.reverseOrder()).limit(2)
                        .forEach(v -> tries.add(new String[] {"-o", DEPENDENCY_PLUGIN + v.getFileName() + ":build-classpath", file, "-DincludeScope=test"}));
            }
        }
        tries.add(new String[] {"dependency:build-classpath", file, "-DincludeScope=test"});
        for (String[] t : tries) {
            Files.deleteIfExists(part);
            if (maven(project, pom, mlog, t) == 0 && Files.isRegularFile(part)) {
                Files.move(part, cache, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
        }
        throw new Unavailable("Maven으로 라이브러리 목록을 만들지 못함: "
                + Texts.cut(Files.readString(mlog, StandardCharsets.UTF_8).lines().filter(l -> l.contains("ERROR")).findFirst().orElse("로그 " + mlog), 400));
    }

    private int maven(Path project, Path pom, Path mlog, String... goals) throws IOException {
        List<String> cmd = new ArrayList<>();
        boolean win = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        String given = props.getExec().getUnit().getMavenCommand();
        if (given != null && !given.isBlank()) {
            cmd.add(given);
        } else {
            String w = win ? "mvnw.cmd" : "mvnw";
            cmd.add(Stream.of(project.resolve(w), Path.of(w), Path.of("backend", w), Path.of("..", "backend", w)).filter(Files::isRegularFile).findFirst()
                    .map(p -> p.toAbsolutePath().normalize().toString()).orElse(win ? "mvn.cmd" : "mvn"));
        }
        cmd.addAll(List.of("-q", "-B", "-f", pom.toAbsolutePath().toString()));
        cmd.addAll(List.of(goals));
        ProcessBuilder pb = new ProcessBuilder(cmd).directory(work().toFile()).redirectErrorStream(true).redirectOutput(mlog.toFile());
        pb.environment().put("JAVA_HOME", javaHome().toString());
        return await(pb.start(), 300, "Maven");
    }

    /** The class that runs the tests, compiled once per class path. */
    private Path harness(List<String> cp) throws IOException {
        Map<String, String> src = new LinkedHashMap<>();
        for (String f : List.of("Unit.java", "Outside.java")) {
            try (InputStream in = UnitRunner.class.getResourceAsStream("/unit/" + f)) {
                src.put(f, new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        Path dir = work().resolve("h-" + HashUtil.sha256Hex(String.join("\n", src.values()) + String.join("\n", cp) + javaHome()).substring(0, 16));
        if (Files.isRegularFile(dir.resolve("tmunit/Unit.class"))) {
            return dir;
        }
        Path tmp = Files.createTempDirectory(Files.createDirectories(work()), "h-tmp-");
        try {
            for (Map.Entry<String, String> f : src.entrySet()) {
                Files.writeString(tmp.resolve(f.getKey()), f.getValue(), StandardCharsets.UTF_8);
            }
            Path console = tmp.resolve("javac.log");
            int rc = process(tmp, console, 120, java("javac"), "@" + argFile(tmp, cp), "-encoding", "UTF-8", "-proc:none", "-d", dir.toString(), tmp.resolve("Unit.java").toString(), tmp.resolve("Outside.java").toString());
            if (rc != 0) {
                delete(dir);
                throw new Unavailable("테스트 실행기를 컴파일하지 못함: " + Texts.cut(Files.readString(console), 600));
            }
            return dir;
        } finally {
            delete(tmp);
        }
    }

    /** A source changed after the last build: the result is not of the source that was analyzed. */
    private static void stale(Path project, Path classes, String fqn, List<String> notes) throws IOException {
        String rel = fqn.replace('.', '/');
        Path src = project.resolve("src/main/java").resolve(rel + ".java");
        Path cls = classes.resolve(rel + ".class");
        if (Files.isRegularFile(src) && Files.isRegularFile(cls) && Files.getLastModifiedTime(src).compareTo(Files.getLastModifiedTime(cls)) > 0) {
            notes.add("소스가 컴파일된 뒤에 바뀜: " + fqn.substring(fqn.lastIndexOf('.') + 1) + ". 대상 시스템을 다시 빌드해야 바뀐 소스로 테스트됨");
        }
    }

    // ------------------------------------------------------------ process

    private Path javaHome() {
        String h = props.getExec().getUnit().getJavaHome();
        return Path.of(h == null || h.isBlank() ? System.getProperty("java.home") : h);
    }

    private String java(String tool) {
        Path bin = javaHome().resolve("bin");
        Path exe = bin.resolve(tool + ".exe");
        Path p = Files.isRegularFile(exe) ? exe : bin.resolve(tool);
        if (!Files.isRegularFile(p)) {
            throw new Unavailable("JDK가 아님(" + tool + " 없음): " + javaHome() + ". analyzer.exec.unit.java-home을 지정하세요");
        }
        return p.toString();
    }

    private static Path argFile(Path dir, List<String> cp) throws IOException {
        return Files.writeString(dir.resolve("cp.args"), "-cp\n\"" + String.join(File.pathSeparator, cp).replace("\\", "\\\\") + "\"\n", StandardCharsets.UTF_8);
    }

    private static int process(Path dir, Path console, int seconds, String... cmd) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(cmd).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(console.toFile());
        Map<String, String> env = pb.environment();
        Map<String, String> keep = new LinkedHashMap<>();
        for (String k : List.of("SystemRoot", "SYSTEMROOT", "PATH", "Path", "TEMP", "TMP", "TMPDIR", "LANG")) {
            if (env.get(k) != null) {
                keep.put(k, env.get(k));
            }
        }
        env.clear(); // no accounts or keys of this server reach the target's code
        env.putAll(keep);
        return await(pb.start(), seconds, "JUnit 실행");
    }

    private static int await(Process p, int seconds, String what) {
        try {
            p.getOutputStream().close();
            if (!p.waitFor(seconds, TimeUnit.SECONDS)) {
                p.descendants().forEach(ProcessHandle::destroyForcibly);
                p.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
                throw new Unavailable(what + " 시간 초과 (" + seconds + "초)");
            }
            return p.exitValue();
        } catch (InterruptedException e) {
            p.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new Unavailable(what + " 중단됨");
        } catch (IOException e) {
            throw new Unavailable(what + " 실패: " + e.getMessage());
        }
    }

    private static void delete(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> s = Files.walk(dir)) {
            for (Path p : s.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        } catch (IOException e) {
            log.debug("work folder {} not removed: {}", dir, e.toString());
        }
    }

    // ------------------------------------------------------------ hiding personal data

    @SuppressWarnings("unchecked")
    static void mask(Map<String, Object> result, Predicate<String> masked) {
        if (!(result.get("cases") instanceof List<?> l)) {
            return;
        }
        for (Object o : l) {
            Map<String, Object> c = (Map<String, Object>) o;
            for (String part : List.of("inputs", "diff")) {
                if (c.get(part) instanceof List<?> rows) {
                    for (Object r : rows) {
                        Map<String, Object> row = (Map<String, Object>) r;
                        if (hidden(String.valueOf(row.get("path")), masked)) {
                            for (String k : List.of("value", "want", "got")) {
                                row.computeIfPresent(k, (x, v) -> "null".equals(v) || "(없음)".equals(v) || made(v) ? v : "****");
                            }
                        }
                    }
                }
            }
            if (c.get("actual") instanceof Map<?, ?> a) {
                c.put("actual", tree(null, a, masked));
            }
        }
    }

    private static Object tree(String key, Object v, Predicate<String> masked) {
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, x) -> out.put(String.valueOf(k), tree(String.valueOf(k), x, masked)));
            return out;
        }
        if (v instanceof List<?> l) {
            List<Object> out = new ArrayList<>();
            l.forEach(x -> out.add(tree(key, x, masked)));
            return out;
        }
        return v != null && key != null && !made(v) && hidden(key, masked) ? "****" : v;
    }

    /** A value TestManager made up (TM_..., an address at a domain nobody can own) is nobody's data. */
    static boolean made(Object v) {
        return v instanceof String s && s.matches("\"?(?:TM[ _][^\\r\\n]*|[\\w.+-]+@example\\.(?:com|org|net))?\"?");
    }

    private static boolean hidden(String path, Predicate<String> masked) {
        if (path.endsWith(" 건수")) {
            return false; // how many, not who
        }
        String key = path.replaceAll("(\\[\\d+])+$", "").replaceAll("^.*[.\\]]", "");
        return masked.test(key) || masked.test(key.replaceAll("([a-z0-9])([A-Z])", "$1_$2"));
    }
}
