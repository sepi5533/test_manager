package com.testmanager.analyzer.impact;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Every source file under a RUN's root with its content hash (impact analysis 4.1): the next RUN compares these to tell
 * which files changed. Line endings are ignored (a CRLF checkout is not a change); settings files also get a hash per
 * key, never the values themselves.
 */
public final class SourceFileHasher {

    /** A source file of a RUN. keys: settings key → value hash (properties, yml), else null. */
    public record SrcFile(String path, String kind, String domain, String hash, long size, int lines, Map<String, String> keys) {
    }

    /** Folders that never hold the analyzed sources, besides the RUN's own exclude settings. */
    static final Set<String> ALWAYS_EXCLUDED = Set.of(".git", ".svn", ".hg", "node_modules", ".idea", ".vscode", "target", "build",
            "dist", "out", ".gradle", ".mvn", ".next", ".nuxt", "coverage", ".cache", "test-results", "playwright-report");

    static final long MAX_BYTES = 5L * 1024 * 1024;

    private SourceFileHasher() {
    }

    /** Kind of a file by its name, or null for a file the analysis does not use (images, binaries, .env …). */
    static String kindOf(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.startsWith(".env")) {
            return null; // secrets: not even hashed
        }
        int dot = n.lastIndexOf('.');
        String ext = dot < 0 ? "" : n.substring(dot + 1);
        return switch (ext) {
            case "java" -> "JAVA";
            case "xml" -> "XML";
            case "sql" -> "SQL";
            case "properties", "yml", "yaml", "json" -> "CONFIG";
            case "jsp", "jspf", "tag", "tagx" -> "JSP";
            case "js", "jsx", "ts", "tsx", "mjs", "cjs", "vue", "svelte" -> "SCRIPT";
            case "css", "scss", "sass", "less" -> "STYLE";
            case "html", "htm" -> "HTML";
            default -> null;
        };
    }

    /** BACKEND for Java, XML, SQL and server settings; FRONTEND for screens, scripts, styles and a frontend RUN's settings. */
    static String domainOf(String kind, String path, boolean frontendRun) {
        return switch (kind) {
            case "JSP", "SCRIPT", "STYLE", "HTML" -> "FRONTEND";
            case "CONFIG" -> frontendRun || path.endsWith(".json") ? "FRONTEND" : "BACKEND";
            default -> "BACKEND";
        };
    }

    public static List<SrcFile> scan(Path root, Collection<String> excludeDirs, boolean frontendRun) throws IOException {
        List<SrcFile> out = new ArrayList<>();
        if (root == null || !Files.isDirectory(root)) {
            return out;
        }
        Set<String> skip = new java.util.HashSet<>(ALWAYS_EXCLUDED);
        if (excludeDirs != null) {
            skip.addAll(excludeDirs);
        }
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                return !dir.equals(root) && skip.contains(dir.getFileName().toString()) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String kind = kindOf(file.getFileName().toString());
                if (kind == null || !attrs.isRegularFile() || attrs.size() > MAX_BYTES) {
                    return FileVisitResult.CONTINUE;
                }
                try {
                    String rel = root.relativize(file).toString().replace('\\', '/');
                    out.add(hash(rel, kind, domainOf(kind, rel, frontendRun), Files.readAllBytes(file)));
                } catch (IOException e) {
                    // unreadable file: not part of the comparison
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                return FileVisitResult.CONTINUE;
            }
        });
        out.sort(java.util.Comparator.comparing(SrcFile::path));
        return out;
    }

    static SrcFile hash(String rel, String kind, String domain, byte[] bytes) {
        byte[] noCr = new byte[bytes.length];
        int n = 0;
        int lines = bytes.length == 0 ? 0 : 1;
        for (byte b : bytes) {
            if (b != '\r') {
                noCr[n++] = b;
                if (b == '\n') {
                    lines++;
                }
            }
        }
        Map<String, String> keys = null;
        String lower = rel.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".properties") || lower.endsWith(".yml") || lower.endsWith(".yaml")) {
            keys = settingKeys(lower, new String(noCr, 0, n, lower.endsWith(".properties") ? StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_8));
        }
        return new SrcFile(rel, kind, domain, sha256(noCr, n), bytes.length, lines, keys);
    }

    /** Key → short hash of the value of a properties or yml file (flattened: spring.datasource.url); null when unreadable. */
    static Map<String, String> settingKeys(String name, String text) {
        Map<String, String> out = new TreeMap<>();
        try {
            if (name.endsWith(".properties")) {
                Properties p = new Properties();
                p.load(new StringReader(text));
                for (String k : p.stringPropertyNames()) {
                    out.put(k, shortHash(p.getProperty(k)));
                }
            } else {
                Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
                int doc = 0;
                for (Object d : yaml.loadAll(text)) {
                    flatten(doc++ == 0 ? "" : "[" + (doc - 1) + "]", d, out);
                }
            }
        } catch (Exception | StackOverflowError e) {
            return null;
        }
        return out;
    }

    private static void flatten(String prefix, Object v, Map<String, String> out) {
        if (v instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                flatten(prefix.isEmpty() ? String.valueOf(e.getKey()) : prefix + "." + e.getKey(), e.getValue(), out);
            }
        } else if (v instanceof List<?> l) {
            for (int i = 0; i < l.size(); i++) {
                flatten(prefix + "[" + i + "]", l.get(i), out);
            }
        } else if (!prefix.isEmpty()) {
            out.put(prefix, shortHash(v == null ? "" : String.valueOf(v)));
        }
    }

    static String shortHash(String value) {
        byte[] b = value.getBytes(StandardCharsets.UTF_8);
        return sha256(b, b.length).substring(0, 12);
    }

    private static String sha256(byte[] b, int len) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(b, 0, len);
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
