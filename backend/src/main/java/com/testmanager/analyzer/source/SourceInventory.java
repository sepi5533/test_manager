package com.testmanager.analyzer.source;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Result of scanning a source tree: Java files, MyBatis mapper XMLs (with their namespaces,
 * known before Java analysis so mapper calls can be classified), source roots and dependency JARs.
 */
public record SourceInventory(
        Path root,
        List<SourceFile> javaFiles,
        List<SourceFile> mapperXmlFiles,
        Set<String> mapperNamespaces,
        List<Path> sourceRoots,
        List<Path> dependencyJars,
        int fallbackDecodedFiles) {
}
