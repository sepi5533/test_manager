package com.testmanager.analyzer.parse;

import com.github.javaparser.ast.CompilationUnit;
import com.testmanager.analyzer.source.SourceFile;

public record ParsedUnit(SourceFile file, CompilationUnit cu) {
}
