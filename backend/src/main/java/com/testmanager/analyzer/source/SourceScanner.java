package com.testmanager.analyzer.source;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.model.IssueCollector;

/** Walks the source tree once and builds the {@link SourceInventory}. */
public class SourceScanner {

    private static final Pattern PACKAGE = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");
    private static final Pattern NAMESPACE = Pattern.compile("<mapper\\s+namespace\\s*=\\s*\"([^\"]+)\"");

    private final Set<String> excludeDirs;
    private final boolean includeTests;
    private final List<Pattern> mapperPatterns;
    private final List<String> extraLibDirs;
    private final Charset fallback;

    public SourceScanner(List<String> excludeDirs, boolean includeTests, List<String> mapperGlobs,
                         List<String> extraLibDirs, Charset fallback) {
        this.excludeDirs = Set.copyOf(excludeDirs);
        this.includeTests = includeTests;
        this.mapperPatterns = mapperGlobs.stream().map(SourceScanner::pathGlob).toList();
        this.extraLibDirs = extraLibDirs;
        this.fallback = fallback;
    }

    public SourceInventory scan(Path root, IssueCollector issues) throws IOException {
        List<Path> javaPaths = new ArrayList<>();
        List<Path> xmlPaths = new ArrayList<>();
        Set<Path> libDirs = new LinkedHashSet<>();
        for (String d : extraLibDirs) {
            Path p = Path.of(d);
            if (Files.isDirectory(p)) {
                libDirs.add(p);
            }
        }

        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (dir.equals(root)) {
                    return FileVisitResult.CONTINUE;
                }
                String name = dir.getFileName().toString();
                if ("target".equals(name) && Files.isDirectory(dir.resolve("dependency"))) {
                    libDirs.add(dir.resolve("dependency")); // mvn dependency:copy-dependencies
                }
                if (excludeDirs.contains(name)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if (!includeTests && "test".equals(name) && dir.getParent() != null
                        && "src".equals(dir.getParent().getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if ("lib".equals(name) && dir.getParent() != null
                        && "WEB-INF".equals(dir.getParent().getFileName().toString())) {
                    libDirs.add(dir);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String name = file.getFileName().toString();
                if (name.endsWith(".java")) {
                    javaPaths.add(file);
                } else if (name.endsWith(".xml")) {
                    String rel = rel(root, file);
                    if (mapperPatterns.stream().anyMatch(p -> p.matcher(rel).matches())) {
                        xmlPaths.add(file);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });

        int[] fallbackCount = {0};
        List<SourceFile> javaFiles = new ArrayList<>();
        for (Path p : javaPaths) {
            javaFiles.add(read(root, p, issues, fallbackCount));
        }
        List<SourceFile> mapperFiles = new ArrayList<>();
        Set<String> namespaces = new TreeSet<>();
        for (Path p : xmlPaths) {
            SourceFile f = read(root, p, issues, fallbackCount);
            Matcher m = NAMESPACE.matcher(f.content());
            if (m.find()) { // only real MyBatis mappers
                mapperFiles.add(f);
                namespaces.add(m.group(1).trim());
            }
        }

        Set<Path> roots = new LinkedHashSet<>();
        for (SourceFile f : javaFiles) {
            roots.add(sourceRootOf(f));
        }
        List<Path> jars = new ArrayList<>();
        for (Path dir : libDirs) {
            try (var s = Files.list(dir)) {
                s.filter(p -> p.getFileName().toString().endsWith(".jar")).sorted().forEach(jars::add);
            }
        }
        return new SourceInventory(root, javaFiles, mapperFiles, namespaces, new ArrayList<>(roots), jars, fallbackCount[0]);
    }

    private SourceFile read(Path root, Path file, IssueCollector issues, int[] fallbackCount) {
        String rel = rel(root, file);
        try {
            CharsetDetector.Decoded d = CharsetDetector.decode(Files.readAllBytes(file), fallback);
            if (d.fallbackUsed()) {
                fallbackCount[0]++;
                issues.warn(ErrorCode.SRC_002, "UTF-8 디코딩 실패, " + d.charset().name() + " 적용", rel, null, null);
            }
            return new SourceFile(file, rel, d.text(), d.charset());
        } catch (IOException e) {
            issues.error(ErrorCode.SRC_001, "파일 읽기 실패: " + e.getMessage(), rel, null, null);
            return new SourceFile(file, rel, "", fallback);
        }
    }

    /** Directory that holds the package root of this file (file dir minus the package path). */
    static Path sourceRootOf(SourceFile f) {
        Path dir = f.path().getParent();
        Matcher m = PACKAGE.matcher(f.content());
        if (m.find()) {
            String[] parts = m.group(1).split("\\.");
            Path p = dir;
            for (int i = parts.length - 1; i >= 0 && p != null; i--) {
                if (!p.getFileName().toString().equals(parts[i])) {
                    return dir;
                }
                p = p.getParent();
            }
            return p == null ? dir : p;
        }
        return dir;
    }

    static String rel(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    /** Ant-style glob on '/'-separated relative paths: ** = any dirs, * = within one segment. */
    static Pattern pathGlob(String glob) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            if (c == '*' && i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                boolean slash = i + 2 < glob.length() && glob.charAt(i + 2) == '/';
                sb.append(slash ? "(?:.*/)?" : ".*");
                i += slash ? 2 : 1;
            } else if (c == '*') {
                sb.append("[^/]*");
            } else if (c == '?') {
                sb.append("[^/]");
            } else {
                sb.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(sb.toString());
    }
}
