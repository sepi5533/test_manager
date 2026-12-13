package com.testmanager.analyzer.parse;

import java.nio.file.Path;
import java.util.List;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ParserConfiguration.LanguageLevel;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JarTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Builds a JavaParser whose SymbolSolver knows the JDK (reflection), every source root of the
 * project and the dependency JARs found by the scanner (design 4.1). A JAR that cannot be loaded
 * is reported (SRC-003) and skipped.
 */
public final class ParserFactory {

    public record Setup(JavaParser parser, int loadedJars) {
    }

    private ParserFactory() {
    }

    public static Setup create(List<Path> sourceRoots, List<Path> jars, String languageLevel, IssueCollector issues) {
        CombinedTypeSolver solver = new CombinedTypeSolver();
        solver.add(new ReflectionTypeSolver(true)); // JDK classes only
        LanguageLevel level = LanguageLevel.valueOf(languageLevel);
        for (Path root : sourceRoots) {
            solver.add(new JavaParserTypeSolver(root, new ParserConfiguration().setLanguageLevel(level)));
        }
        int loaded = 0;
        for (Path jar : jars) {
            try {
                solver.add(new JarTypeSolver(jar));
                loaded++;
            } catch (Exception | LinkageError e) {
                issues.warn(ErrorCode.SRC_003, "JAR 로딩 실패: " + e.getClass().getSimpleName(), jar.toString(), null, null);
            }
        }
        ParserConfiguration config = new ParserConfiguration()
                .setLanguageLevel(level)
                .setSymbolResolver(new JavaSymbolSolver(solver));
        return new Setup(new JavaParser(config), loaded);
    }
}
