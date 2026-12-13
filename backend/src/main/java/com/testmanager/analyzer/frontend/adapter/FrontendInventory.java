package com.testmanager.analyzer.frontend.adapter;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.source.CharsetDetector;

/**
 * Frontend files of the source tree (FE_SCANNED): JSP, JavaScript, Spring/Tiles XML, Boot
 * properties, React sources and their build configuration. The backend {@code SourceInventory} only
 * holds Java and mapper files, so the frontend analyzer walks the tree once more.
 */
public class FrontendInventory {

    private static final Pattern PAGE_ENCODING = Pattern.compile(
            "<%@\\s*page[^%]*?(?:pageEncoding\\s*=\\s*\"([\\w\\-]+)\"|charset\\s*=\\s*([\\w\\-]+))",
            Pattern.CASE_INSENSITIVE);

    private final Path root;
    private final Charset fallback;
    private final List<Path> jsp = new ArrayList<>();
    private final List<Path> js = new ArrayList<>();
    private final List<Path> javaSources = new ArrayList<>();
    private final List<Path> xml = new ArrayList<>();
    private final List<Path> props = new ArrayList<>();
    private final List<Path> ts = new ArrayList<>();
    private final List<Path> configs = new ArrayList<>();
    private final List<Path> webRoots = new ArrayList<>();

    private FrontendInventory(Path root, Charset fallback) {
        this.root = root;
        this.fallback = fallback;
    }

    public static FrontendInventory scan(Path root, Set<String> excludeDirs, Charset fallback) throws IOException {
        FrontendInventory inv = new FrontendInventory(root, fallback);
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(root) && excludeDirs.contains(dir.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if (Files.isDirectory(dir.resolve("WEB-INF"))) {
                    inv.webRoots.add(dir);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String n = file.getFileName().toString();
                String lower = n.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".jsp") || lower.endsWith(".jspf")) {
                    inv.jsp.add(file);
                } else if (lower.endsWith(".js") && !lower.startsWith("vite.config")) {
                    inv.js.add(file);
                } else if (lower.endsWith(".java")) {
                    inv.javaSources.add(file);
                } else if (lower.endsWith(".xml")) {
                    inv.xml.add(file);
                } else if (lower.endsWith(".properties") || lower.endsWith(".yml") || lower.endsWith(".yaml")) {
                    inv.props.add(file);
                } else if (lower.endsWith(".ts") || lower.endsWith(".tsx") || lower.endsWith(".jsx")) {
                    if (lower.startsWith("vite.config")) {
                        inv.configs.add(file);
                    } else if (!lower.endsWith(".d.ts")) {
                        inv.ts.add(file);
                    }
                } else if (lower.equals("package.json") || lower.startsWith("tsconfig") || lower.startsWith(".env")
                        || lower.startsWith("vite.config")) {
                    inv.configs.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        inv.jsp.sort(null);
        inv.js.sort(null);
        return inv;
    }

    public Path root() {
        return root;
    }

    public List<Path> jspFiles() {
        return jsp;
    }

    public List<Path> jsFiles() {
        return js;
    }

    public List<Path> javaFiles() {
        return javaSources;
    }

    public List<Path> xmlFiles() {
        return xml;
    }

    public List<Path> propertyFiles() {
        return props;
    }

    public List<Path> tsFiles() {
        return ts;
    }

    public List<Path> configFiles() {
        return configs;
    }

    /** Directories holding a WEB-INF folder (one per web module). */
    public List<Path> webRoots() {
        return webRoots;
    }

    public String rel(Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    /** Decoded text: UTF-8, else the fallback charset (SRC-002 reported once per file). */
    public String read(Path file, IssueCollector issues) {
        try {
            CharsetDetector.Decoded d = CharsetDetector.decode(Files.readAllBytes(file), fallback);
            if (d.fallbackUsed() && issues != null) {
                issues.warn(ErrorCode.SRC_002, "UTF-8 디코딩 실패, " + d.charset().name() + " 적용", rel(file), null, null);
            }
            return d.text();
        } catch (IOException e) {
            if (issues != null) {
                issues.error(ErrorCode.SRC_001, "파일 읽기 실패: " + e.getMessage(), rel(file), null, null);
            }
            return "";
        }
    }

    /** JSP text: the page directive's pageEncoding/charset wins, else {@link #read} (design 5.4). */
    public String readJsp(Path file, IssueCollector issues) {
        try {
            byte[] bytes = Files.readAllBytes(file);
            String ascii = new String(bytes, 0, Math.min(bytes.length, 4096), java.nio.charset.StandardCharsets.ISO_8859_1);
            Matcher m = PAGE_ENCODING.matcher(ascii);
            if (m.find()) {
                String cs = m.group(1) != null ? m.group(1) : m.group(2);
                if (Charset.isSupported(cs)) {
                    return new String(bytes, Charset.forName(cs));
                }
            }
        } catch (IOException | RuntimeException e) {
            // fall through to detection
        }
        return read(file, issues);
    }
}
