package com.testmanager.analyzer.workbench;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Source explorer of the work-order screen: lists sub-directories (names only, never file contents)
 * under analyzer.source.allowed-local-roots, the same rule LocalSourceAcquirer applies to a LOCAL run.
 * With no roots configured the file-system roots are listed only when browse-any-directory is true,
 * which defaults to true in the local profile and false elsewhere.
 */
@Service
public class SourceBrowserService {

    static final int MAX_ENTRIES = 1000;
    static final Set<String> SKIP = Set.of("$RECYCLE.BIN", "System Volume Information", "node_modules", "target", "build", "out");

    private final AnalyzerProperties props;
    private final boolean localProfile;

    public SourceBrowserService(AnalyzerProperties props, Environment env) {
        this.props = props;
        this.localProfile = env.acceptsProfiles(Profiles.of("local"));
    }

    /** Directory entry with project markers (MAVEN, GRADLE, GIT, SVN, JAVA_SRC, WEBAPP, NODE). */
    public record Entry(String name, String path, List<String> markers) {
    }

    /** File of the chosen extensions (name and size only, never the content). */
    public record FileEntry(String name, String path, long size) {
    }

    /** Roots the explorer starts from. */
    public List<Path> roots() {
        List<String> allowed = props.getSource().getAllowedLocalRoots();
        List<Path> out = new ArrayList<>();
        if (allowed != null && !allowed.stream().allMatch(String::isBlank)) {
            for (String a : allowed) {
                if (a != null && !a.isBlank()) {
                    Path p = Path.of(a.strip()).toAbsolutePath().normalize();
                    if (Files.isDirectory(p)) {
                        out.add(real(p));
                    }
                }
            }
            return out;
        }
        Boolean any = props.getSource().getBrowseAnyDirectory();
        if (!(any != null ? any : localProfile)) {
            throw new AnalyzerException(ErrorCode.WORK_002,
                    "소스 탐색기를 쓰려면 analyzer.source.allowed-local-roots (ANALYZER_ALLOWED_LOCAL_ROOTS)를 설정하세요");
        }
        Set<Path> s = new LinkedHashSet<>();
        Path home = Path.of(System.getProperty("user.home"));
        if (Files.isDirectory(home)) {
            s.add(real(home));
        }
        for (File r : File.listRoots()) {
            if (r.exists()) {
                s.add(r.toPath());
            }
        }
        out.addAll(s);
        return out;
    }

    public Map<String, Object> list(String path) {
        return list(path, null);
    }

    /**
     * Sub-directories of path and, with fileExts (comma separated, e.g. "pdf,md"), its files of those extensions as
     * fileEntries (file picker mode).
     */
    public Map<String, Object> list(String path, String fileExts) {
        Set<String> pick = new LinkedHashSet<>();
        if (fileExts != null) {
            for (String x : fileExts.split(",")) {
                if (!x.isBlank()) {
                    pick.add(x.strip().toLowerCase(Locale.ROOT).replaceFirst("^\\.", ""));
                }
            }
        }
        List<Path> roots = roots();
        Map<String, Object> out = new LinkedHashMap<>();
        if (path == null || path.isBlank()) {
            out.put("path", null);
            out.put("parent", null);
            List<Entry> entries = new ArrayList<>();
            for (Path r : roots) {
                entries.add(new Entry(r.toString(), r.toString(), markers(r)));
            }
            out.put("entries", entries);
            out.put("roots", roots.stream().map(Path::toString).toList());
            return out;
        }
        Path dir = Path.of(path.strip()).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            throw new AnalyzerException(ErrorCode.API_004, "디렉터리 없음: " + dir);
        }
        Path realDir = real(dir);
        Path root = roots.stream().filter(realDir::startsWith).findFirst()
                .orElseThrow(() -> new AnalyzerException(ErrorCode.WORK_002, "허용된 소스 루트 밖의 경로: " + dir));
        List<Entry> entries = new ArrayList<>();
        List<FileEntry> picked = new ArrayList<>();
        Map<String, Integer> files = new LinkedHashMap<>();
        boolean truncated = false;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(realDir)) {
            for (Path p : ds) {
                String name = p.getFileName().toString();
                if (Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)) {
                    if (name.startsWith(".") || SKIP.contains(name)) {
                        continue;
                    }
                    if (entries.size() >= MAX_ENTRIES) {
                        truncated = true;
                        continue;
                    }
                    entries.add(new Entry(name, p.toString(), markers(p)));
                } else {
                    int dot = name.lastIndexOf('.');
                    String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
                    if ((pick.contains(ext) || pick.contains("*")) && picked.size() < MAX_ENTRIES) {
                        long size;
                        try {
                            size = Files.size(p);
                        } catch (IOException e) {
                            size = -1;
                        }
                        picked.add(new FileEntry(name, p.toString(), size));
                    }
                    if (Set.of("java", "xml", "jsp", "js", "html", "htm", "ts", "vue", "properties", "yml").contains(ext)) {
                        files.merge(ext, 1, Integer::sum);
                    }
                }
            }
        } catch (IOException | SecurityException e) {
            throw new AnalyzerException(ErrorCode.WORK_002, "디렉터리를 읽을 수 없음: " + dir + " (" + e.getClass().getSimpleName() + ")");
        }
        entries.sort(Comparator.comparing(e -> e.name().toLowerCase(Locale.ROOT)));
        Path parent = realDir.getParent();
        out.put("path", realDir.toString());
        out.put("parent", parent != null && parent.startsWith(root) && !realDir.equals(root) ? parent.toString() : null);
        out.put("root", root.toString());
        out.put("markers", markers(realDir));
        out.put("files", files);
        out.put("entries", entries);
        if (!pick.isEmpty()) {
            picked.sort(Comparator.comparing(e -> e.name().toLowerCase(Locale.ROOT)));
            out.put("fileEntries", picked);
        }
        out.put("truncated", truncated);
        return out;
    }

    static List<String> markers(Path p) {
        List<String> m = new ArrayList<>();
        try {
            if (Files.exists(p.resolve("pom.xml"))) {
                m.add("MAVEN");
            }
            if (Files.exists(p.resolve("build.gradle")) || Files.exists(p.resolve("build.gradle.kts"))) {
                m.add("GRADLE");
            }
            if (Files.exists(p.resolve(".git"))) {
                m.add("GIT");
            }
            if (Files.exists(p.resolve(".svn"))) {
                m.add("SVN");
            }
            if (Files.isDirectory(p.resolve("src/main/java"))) {
                m.add("JAVA_SRC");
            }
            if (Files.isDirectory(p.resolve("src/main/webapp")) || Files.isDirectory(p.resolve("WebContent"))
                    || Files.isDirectory(p.resolve("WEB-INF"))) {
                m.add("WEBAPP");
            }
            if (Files.exists(p.resolve("package.json"))) {
                m.add("NODE");
            }
        } catch (SecurityException e) {
            // unreadable: no markers
        }
        return m;
    }

    private static Path real(Path p) {
        try {
            return p.toRealPath();
        } catch (IOException e) {
            return p;
        }
    }
}
