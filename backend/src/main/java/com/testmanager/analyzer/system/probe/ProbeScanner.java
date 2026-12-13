package com.testmanager.analyzer.system.probe;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a source folder once and finds settings worth proposing (system_info_manager 6.6): folders that are copies
 * or build output, web roots, Tiles and view resolver settings, the URL suffix, the charset, the Java level and
 * framework, generic base controllers and where the menu comes from. Text-only (no parsing), bounded in files and
 * bytes; the findings carry their evidence. Pure: no database, so it is unit-tested on fixture folders.
 */
public final class ProbeScanner {

    static final int MAX_FILES = 300_000;
    static final int MAX_READ_FILES = 4_000;
    static final long MAX_READ_BYTES = 1_000_000;
    /** Folder names that hold build output, servers or tools rather than sources. */
    static final Set<String> BUILD_NAMES = Set.of("node_modules", "target", "build", "bin", "out", "dist", ".git", ".svn", ".idea", ".gradle",
            "work", "catalina", "logs", "tmp", "temp", "localenv", "deploy", "backup", "bak", "old", "copy");
    private static final Pattern COPY_LIKE = Pattern.compile("(?i).*(deploy|localenv|build|target|work|dist|out|bin|backup|bak|copy|old|tmp).*");
    private static final Pattern MAPPING = Pattern.compile("@(?:Request|Get|Post|Put|Delete|Patch)Mapping\\s*\\(\\s*(?:value\\s*=\\s*|path\\s*=\\s*)?\\{?\\s*\"([^\"]*)\"");
    private static final Pattern EXTENDS = Pattern.compile("class\\s+(\\w+)\\s*(?:<[^>{]*>)?\\s+extends\\s+(\\w+)");
    private static final Pattern STRING_METHOD = Pattern.compile("(?:public|protected)\\s+(?:final\\s+)?String\\s+(\\w+)\\s*\\(");
    private static final Pattern PAGE_ENCODING = Pattern.compile("pageEncoding\\s*=\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern MENU_TABLE = Pattern.compile("(?i)\\bFROM\\s+(?:\\w+\\.)?(\\w*MENU\\w*)");

    private ProbeScanner() {
    }

    /** Everything the scan saw; the service turns it into suggestions. */
    public record Scan(Path root, int files, boolean truncated, Map<String, Integer> byExt, List<Copy> copies, List<Dir> buildDirs,
                       List<String> webRoots, List<String> tilesFiles, String viewPrefix, String viewSuffix, Map<String, Integer> urlSuffixes,
                       List<String> servletPatterns, int utf8Checked, int utf8Failed, Map<String, Integer> pageEncodings, String javaLevel,
                       String javaEvidence, String framework, String frameworkEvidence, List<BaseController> baseControllers,
                       List<String> menuScripts, Map<String, Integer> menuTables, List<String> menuJsps) {
    }

    /** A top folder whose JSP / Java files are mostly copies of another folder's. */
    public record Copy(String dir, int files, int duplicates, String of) {
    }

    /** A folder named like build output or a tool, with source-like files inside. */
    public record Dir(String path, int sourceFiles) {
    }

    /** A class with request mappings that many controllers extend; method = the String method children call most. */
    public record BaseController(String name, String file, int children, String method, int methodCalls) {
    }

    public static Scan scan(Path root, Set<String> alreadyExcluded) throws IOException {
        Set<String> excluded = new HashSet<>();
        alreadyExcluded.forEach(e -> excluded.add(e.toLowerCase(Locale.ROOT)));
        Map<String, Integer> byExt = new TreeMap<>();
        List<Path> jsps = new ArrayList<>();
        List<Path> javas = new ArrayList<>();
        List<Path> xmls = new ArrayList<>();
        List<Path> sqls = new ArrayList<>();
        List<Path> builds = new ArrayList<>();
        List<String> webRoots = new ArrayList<>();
        Map<Path, int[]> buildCounts = new LinkedHashMap<>();
        int[] count = {0};
        boolean[] truncated = {false};
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (dir.equals(root)) {
                    return FileVisitResult.CONTINUE;
                }
                String name = dir.getFileName().toString();
                String low = name.toLowerCase(Locale.ROOT);
                if (excluded.contains(low) || low.equals(".git") || low.equals(".svn")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if ("WEB-INF".equals(name)) {
                    webRoots.add(rel(root, dir.getParent()));
                }
                if (BUILD_NAMES.contains(low) && buildCounts.keySet().stream().noneMatch(dir::startsWith)) {
                    buildCounts.put(dir, new int[1]);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (++count[0] > MAX_FILES) {
                    truncated[0] = true;
                    return FileVisitResult.TERMINATE;
                }
                String name = file.getFileName().toString();
                int dot = name.lastIndexOf('.');
                String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
                byExt.merge(ext.isEmpty() ? "(없음)" : ext, 1, Integer::sum);
                switch (ext) {
                    case "jsp" -> jsps.add(file);
                    case "java" -> javas.add(file);
                    case "xml", "gradle" -> xmls.add(file);
                    case "sql" -> sqls.add(file);
                    case "classpath", "prefs" -> xmls.add(file);
                    default -> {
                    }
                }
                if (name.equals("pom.xml") || name.equals("build.gradle") || name.equals(".classpath")) {
                    builds.add(file);
                }
                if (ext.equals("jsp") || ext.equals("java") || ext.equals("js")) {
                    buildCounts.forEach((d, c) -> {
                        if (file.startsWith(d)) {
                            c[0]++;
                        }
                    });
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                return FileVisitResult.CONTINUE;
            }
        });

        List<Dir> buildDirs = new ArrayList<>();
        buildCounts.forEach((d, c) -> {
            if (c[0] > 0) {
                buildDirs.add(new Dir(rel(root, d), c[0]));
            }
        });
        List<Copy> copies = new ArrayList<>();
        copies.addAll(copies(root, jsps, ProbeScanner::jspTail));
        copies.addAll(copies(root, javas, ProbeScanner::javaTail));

        // web.xml, Tiles, view resolver
        List<String> tiles = new ArrayList<>();
        List<String> servlet = new ArrayList<>();
        String prefix = null;
        String suffix = null;
        for (Path x : xmls) {
            String name = x.getFileName().toString().toLowerCase(Locale.ROOT);
            if (!name.endsWith(".xml") || inCopy(root, x, copies, buildDirs)) {
                continue;
            }
            String t = read(x);
            if (t == null) {
                continue;
            }
            if (t.contains("tiles-definitions")) {
                tiles.add(rel(root, x));
            }
            if (name.equals("web.xml")) {
                Matcher m = Pattern.compile("<url-pattern>\\s*([^<\\s]+)\\s*</url-pattern>").matcher(t);
                while (m.find()) {
                    if (!servlet.contains(m.group(1))) {
                        servlet.add(m.group(1));
                    }
                }
            }
            int i = t.indexOf("InternalResourceViewResolver");
            if (i >= 0 && prefix == null) {
                String block = t.substring(i, Math.min(t.length(), i + 1500));
                prefix = property(block, "prefix");
                suffix = property(block, "suffix");
            }
        }

        // Java: URL suffixes, base controllers
        Map<String, Integer> urlSuffixes = new TreeMap<>();
        Map<String, Integer> childCount = new HashMap<>();
        Map<String, Path> classFile = new HashMap<>();
        Map<String, String> javaText = new HashMap<>();
        int read = 0;
        for (Path j : javas) {
            if (read >= MAX_READ_FILES || inCopy(root, j, copies, buildDirs)) {
                continue;
            }
            String t = read(j);
            if (t == null) {
                continue;
            }
            read++;
            String cls = j.getFileName().toString().replaceFirst("\\.java$", "");
            classFile.put(cls, j);
            if (t.contains("Mapping(")) {
                javaText.put(cls, t);
            }
            Matcher e = EXTENDS.matcher(t);
            if (e.find()) {
                childCount.merge(e.group(2), 1, Integer::sum);
                javaText.putIfAbsent(cls, t);
            }
            Matcher m = MAPPING.matcher(t);
            while (m.find()) {
                String url = m.group(1);
                String s = url.endsWith(".do") ? ".do" : url.endsWith(".action") ? ".action" : url.endsWith(".json") ? ".json"
                        : url.matches(".*\\.\\w{1,6}$") ? url.substring(url.lastIndexOf('.')) : "(없음)";
                urlSuffixes.merge(s, 1, Integer::sum);
            }
        }
        List<BaseController> bases = new ArrayList<>();
        childCount.forEach((parent, n) -> {
            Path f = classFile.get(parent);
            String t = f == null ? null : read(f);
            if (n < 3 || t == null || !t.contains("Mapping(")) {
                return;
            }
            Map<String, Integer> calls = new HashMap<>();
            Matcher sm = STRING_METHOD.matcher(t);
            List<String> methods = new ArrayList<>();
            while (sm.find()) {
                methods.add(sm.group(1));
            }
            for (Map.Entry<String, String> c : javaText.entrySet()) {
                if (!c.getValue().contains("extends " + parent)) {
                    continue;
                }
                for (String mth : methods) {
                    int k = c.getValue().split("\\b" + Pattern.quote(mth) + "\\s*\\(", -1).length - 1;
                    if (k > 0) {
                        calls.merge(mth, k, Integer::sum);
                    }
                }
            }
            Map.Entry<String, Integer> best = calls.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
            bases.add(new BaseController(parent, rel(root, f), n, best == null ? null : best.getKey(), best == null ? 0 : best.getValue()));
        });
        bases.sort((a, b) -> b.children() - a.children());

        // charset: strict UTF-8 decoding of JSP / Java, JSP pageEncoding
        int checked = 0;
        int failed = 0;
        Map<String, Integer> encodings = new TreeMap<>();
        // JSP and Java sampled evenly: in old systems the JSPs are often UTF-8 while the Java sources are MS949
        List<Path> sample = new ArrayList<>(spread(jsps, 300));
        sample.addAll(spread(javas, 300));
        for (Path p : sample) {
            if (inCopy(root, p, copies, buildDirs)) {
                continue;
            }
            byte[] b = bytes(p);
            if (b == null) {
                continue;
            }
            checked++;
            try {
                StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b));
            } catch (CharacterCodingException e) {
                failed++;
            }
            if (p.toString().endsWith(".jsp")) {
                Matcher m = PAGE_ENCODING.matcher(new String(b, 0, Math.min(b.length, 2000), StandardCharsets.ISO_8859_1));
                if (m.find()) {
                    encodings.merge(m.group(1).toUpperCase(Locale.ROOT), 1, Integer::sum);
                }
            }
        }

        // Java level, framework
        String level = null;
        String levelEv = null;
        String fw = null;
        String fwEv = null;
        for (Path b : builds) {
            if (inCopy(root, b, copies, buildDirs)) {
                continue;
            }
            String t = read(b);
            if (t == null) {
                continue;
            }
            String l = javaLevel(t);
            if (l != null && level == null) {
                level = l;
                levelEv = rel(root, b);
            }
            String f = t.contains("egovframework") ? "EGOV" : t.contains("spring-boot") ? "SPRING_BOOT"
                    : t.contains("spring-webmvc") || t.contains("org.springframework") ? "SPRING_MVC" : null;
            if (f != null && (fw == null || "EGOV".equals(f))) {
                fw = f;
                fwEv = rel(root, b);
            }
        }
        if (fw == null) {
            for (String w : webRoots) {
                Path lib = root.resolve(w).resolve("WEB-INF/lib");
                if (Files.isDirectory(lib)) {
                    try (var s = Files.list(lib)) {
                        List<String> jars = s.map(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)).toList();
                        if (jars.stream().anyMatch(j -> j.startsWith("egovframework"))) {
                            fw = "EGOV";
                            fwEv = w + "/WEB-INF/lib (egovframework jar)";
                        } else if (jars.stream().anyMatch(j -> j.startsWith("spring-webmvc"))) {
                            fw = "SPRING_MVC";
                            fwEv = w + "/WEB-INF/lib (spring-webmvc jar)";
                        }
                    }
                }
            }
        }

        // menu source candidates
        List<String> menuScripts = new ArrayList<>();
        for (Path s : sqls) {
            String n = s.getFileName().toString().toUpperCase(Locale.ROOT);
            if (n.contains("MENU") && n.contains("INSERT") && !inCopy(root, s, copies, buildDirs)) {
                menuScripts.add(rel(root, s));
            }
        }
        Map<String, Integer> menuTables = new TreeMap<>();
        for (Path x : xmls) {
            if (!x.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xml") || inCopy(root, x, copies, buildDirs)) {
                continue;
            }
            String t = read(x);
            if (t == null || !t.contains("<mapper")) {
                continue;
            }
            Matcher m = MENU_TABLE.matcher(t);
            while (m.find()) {
                menuTables.merge(m.group(1).toUpperCase(Locale.ROOT), 1, Integer::sum);
            }
        }
        List<String> menuJsps = new ArrayList<>();
        for (Path j : jsps) {
            String n = j.getFileName().toString().toLowerCase(Locale.ROOT);
            if (n.matches("(left|lnb|gnb|menu|sidebar|nav|top)[\\w-]*\\.jsp") && !inCopy(root, j, copies, buildDirs) && menuJsps.size() < 20) {
                menuJsps.add(rel(root, j));
            }
        }
        return new Scan(root, count[0], truncated[0], byExt, copies, buildDirs, webRoots, tiles, prefix, suffix, urlSuffixes, servlet, checked,
                failed, encodings, level, levelEv, fw, fwEv, bases, menuScripts, menuTables, menuJsps);
    }

    // ------------------------------------------------------------ copies

    interface Tail {
        String of(String relPath);
    }

    /** Path below WEB-INF (or the web root), the same in every copy of a web application. */
    static String jspTail(String rel) {
        int i = rel.indexOf("WEB-INF/");
        return i >= 0 ? rel.substring(i) : null;
    }

    /** Package path of a Java file (below the last "java/" or "src/" folder). */
    static String javaTail(String rel) {
        int i = rel.lastIndexOf("/java/");
        if (i >= 0) {
            return rel.substring(i + 6);
        }
        i = rel.lastIndexOf("src/");
        return i >= 0 ? rel.substring(i + 4) : null;
    }

    /**
     * Folders (two levels at most below the root) whose files are at least 80% copies of another folder's, when the
     * copy looks like a deploy / build folder or is the smaller one.
     */
    static List<Copy> copies(Path root, List<Path> files, Tail tail) {
        Map<String, Map<String, Integer>> tailsByDir = new HashMap<>(); // dir → tail → count
        Map<String, Set<String>> dirsByTail = new HashMap<>();
        for (Path f : files) {
            String rel = rel(root, f);
            String t = tail.of(rel);
            if (t == null) {
                continue;
            }
            String dir = owner(rel, t);
            if (dir == null) {
                continue;
            }
            tailsByDir.computeIfAbsent(dir, k -> new HashMap<>()).merge(t, 1, Integer::sum);
            dirsByTail.computeIfAbsent(t, k -> new HashSet<>()).add(dir);
        }
        List<Copy> out = new ArrayList<>();
        for (Map.Entry<String, Map<String, Integer>> d : tailsByDir.entrySet()) {
            int total = d.getValue().size();
            if (total < 10) {
                continue;
            }
            Map<String, Integer> shared = new HashMap<>();
            for (String t : d.getValue().keySet()) {
                for (String other : dirsByTail.get(t)) {
                    if (!other.equals(d.getKey())) {
                        shared.merge(other, 1, Integer::sum);
                    }
                }
            }
            Map.Entry<String, Integer> best = shared.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
            if (best == null || best.getValue() * 100 < total * 80) {
                continue;
            }
            int otherTotal = tailsByDir.get(best.getKey()).size();
            boolean copyLike = COPY_LIKE.matcher(d.getKey()).matches();
            boolean otherCopyLike = COPY_LIKE.matcher(best.getKey()).matches();
            if (copyLike && !otherCopyLike || !otherCopyLike && total < otherTotal) {
                out.add(new Copy(d.getKey(), total, best.getValue(), best.getKey()));
            }
        }
        out.sort((a, b) -> a.dir().compareTo(b.dir()));
        return out;
    }

    /** The folder that owns a file: the path before its tail, cut to two levels below the root. */
    static String owner(String rel, String tail) {
        String before = rel.substring(0, rel.length() - tail.length());
        String[] parts = before.split("/");
        List<String> keep = new ArrayList<>();
        for (String p : parts) {
            if (!p.isBlank() && keep.size() < 2) {
                keep.add(p);
            }
        }
        return keep.isEmpty() ? null : String.join("/", keep);
    }

    private static boolean inCopy(Path root, Path f, List<Copy> copies, List<Dir> builds) {
        String rel = rel(root, f);
        return copies.stream().anyMatch(c -> rel.startsWith(c.dir() + "/")) || builds.stream().anyMatch(d -> rel.startsWith(d.path() + "/"));
    }

    // ------------------------------------------------------------ helpers

    /** At most n items spread over the list (every k-th), so one folder does not fill the sample. */
    static <T> List<T> spread(List<T> list, int n) {
        if (list.size() <= n) {
            return list;
        }
        List<T> out = new ArrayList<>(n);
        double step = (double) list.size() / n;
        for (int i = 0; i < n; i++) {
            out.add(list.get((int) (i * step)));
        }
        return out;
    }

    static String javaLevel(String t) {
        Matcher m = Pattern.compile("<(?:maven\\.compiler\\.(?:source|target|release)|java\\.version|source|release)>\\s*(?:1\\.)?(\\d{1,2})\\s*<")
                .matcher(t);
        Matcher g = Pattern.compile("(?:sourceCompatibility|targetCompatibility)\\s*=\\s*['\"]?(?:JavaVersion\\.VERSION_)?(?:1[._])?(\\d{1,2})").matcher(t);
        Matcher c = Pattern.compile("JavaSE-(?:1\\.)?(\\d{1,2})").matcher(t);
        String v = m.find() ? m.group(1) : g.find() ? g.group(1) : c.find() ? c.group(1) : null;
        if (v == null) {
            return null;
        }
        int n = Integer.parseInt(v);
        return n >= 21 ? "JAVA_21" : n >= 17 ? "JAVA_17" : n >= 11 ? "JAVA_11" : "JAVA_8";
    }

    private static String property(String block, String name) {
        Matcher m = Pattern.compile("name\\s*=\\s*\"" + name + "\"\\s+value\\s*=\\s*\"([^\"]*)\"").matcher(block);
        if (m.find()) {
            return m.group(1);
        }
        m = Pattern.compile("p:" + name + "\\s*=\\s*\"([^\"]*)\"").matcher(block);
        return m.find() ? m.group(1) : null;
    }

    static String rel(Path root, Path p) {
        return root.relativize(p).toString().replace('\\', '/');
    }

    private static String read(Path p) {
        byte[] b = bytes(p);
        return b == null ? null : new String(b, StandardCharsets.ISO_8859_1);
    }

    private static byte[] bytes(Path p) {
        try {
            return Files.size(p) > MAX_READ_BYTES ? null : Files.readAllBytes(p);
        } catch (IOException e) {
            return null;
        }
    }
}
