package com.testmanager.analyzer.parse;

import java.util.ArrayList;
import java.util.List;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.source.SourceFile;

/** Parses every file; a file with syntax errors is skipped and recorded (PARSE-001). */
public final class JavaSourceParser {

    public record Result(List<ParsedUnit> units, int failed) {
    }

    private JavaSourceParser() {
    }

    public static Result parse(JavaParser parser, List<SourceFile> files, IssueCollector issues) {
        List<ParsedUnit> units = new ArrayList<>();
        int failed = 0;
        for (SourceFile f : files) {
            ParseResult<CompilationUnit> r = parser.parse(f.content());
            if (r.isSuccessful() && r.getResult().isPresent()) {
                units.add(new ParsedUnit(f, r.getResult().get()));
            } else {
                failed++;
                Problem p = r.getProblems().isEmpty() ? null : r.getProblems().get(0);
                Integer line = p == null ? null
                        : p.getLocation().flatMap(l -> l.toRange()).map(rg -> rg.begin.line).orElse(null);
                String msg = p == null ? "parse failed" : p.getMessage().lines().findFirst().orElse("parse failed");
                issues.error(ErrorCode.PARSE_001, Texts.cut(msg.replaceAll("expected one of .*", "(구문 오류)"), 300), f.relPath(), line, null);
            }
        }
        return new Result(units, failed);
    }
}
