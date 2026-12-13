package com.testmanager.analyzer.testgen.fact;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Message texts of a source tree ({@code message*.properties}, the default or Korean bundle), so that a button
 * written as {@code <spring:message code="common.btn.save"/>} reads "저장" in a TC step. Read once per source root;
 * a missing or unreadable tree just gives no labels.
 */
@Component
public class MessageLabels {

    private static final Logger log = LoggerFactory.getLogger(MessageLabels.class);
    /** message-common.properties, messages_ko.properties, message_ko_KR.properties (not _en, _ja, ...). */
    private static final Pattern BUNDLE = Pattern.compile("(?i)messages?[\\w-]*?(_ko(_kr)?)?\\.properties");
    private static final Pattern OTHER_LOCALE = Pattern.compile("(?i)_(?!ko)[a-z]{2}(_[a-z]{2})?\\.properties$");
    private static final Set<String> SKIP = Set.of("build", "target", "bin", "out", "node_modules", ".git", ".svn", "localenv",
            "deploy", "dist", "classes");
    private static final int MAX_DEPTH = 10;

    private final Map<String, Map<String, String>> byRoot = new ConcurrentHashMap<>();

    /** Text of {@code code} in the bundles under any of {@code roots}, or null. */
    public String text(Collection<String> roots, String code) {
        if (code == null || roots == null) {
            return null;
        }
        for (String r : roots) {
            if (r == null || r.isBlank()) {
                continue;
            }
            String v = byRoot.computeIfAbsent(r, MessageLabels::load).get(code);
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    static Map<String, String> load(String root) {
        Map<String, String> out = new HashMap<>();
        Path base = Path.of(root);
        if (!Files.isDirectory(base)) {
            return out;
        }
        List<Path> files = new ArrayList<>();
        try {
            Files.walkFileTree(base, Set.of(), MAX_DEPTH, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    Path n = dir.getFileName();
                    return n != null && !dir.equals(base) && SKIP.contains(n.toString().toLowerCase(java.util.Locale.ROOT))
                            ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String n = file.getFileName().toString();
                    if (BUNDLE.matcher(n).matches() && !OTHER_LOCALE.matcher(n).find()) {
                        files.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            log.debug("message bundles under {} not readable: {}", root, e.getMessage());
            return out;
        }
        // Korean bundle before the default one, shorter paths (src/main/resources) first
        files.sort(Comparator.comparing((Path p) -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).contains("_ko") ? 0 : 1)
                .thenComparing(p -> p.getNameCount()));
        for (Path f : files) {
            Properties p = read(f);
            for (String k : p.stringPropertyNames()) {
                String v = p.getProperty(k);
                if (v != null && !v.isBlank()) {
                    out.putIfAbsent(k, v.strip());
                }
            }
        }
        return out;
    }

    /** UTF-8 when the file decodes as UTF-8, else ISO-8859-1 (\\u escapes work either way). */
    static Properties read(Path f) {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f);
             Reader r = new InputStreamReader(in, StandardCharsets.UTF_8.newDecoder()
                     .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT))) {
            p.load(r);
            return p;
        } catch (CharacterCodingException e) {
            p.clear();
        } catch (IOException | IllegalArgumentException e) {
            return new Properties();
        }
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return new Properties();
        }
        return p;
    }
}
