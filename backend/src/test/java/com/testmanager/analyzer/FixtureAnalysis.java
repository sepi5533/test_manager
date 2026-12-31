package com.testmanager.analyzer;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.extract.JavaFactExtractor;
import com.testmanager.analyzer.flow.FlowBuilder;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.parse.JavaSourceParser;
import com.testmanager.analyzer.parse.ParserFactory;
import com.testmanager.analyzer.source.SourceInventory;
import com.testmanager.analyzer.source.SourceScanner;
import com.testmanager.analyzer.sql.SqlAnalyzer;

/** Runs the whole phase-1 analysis in memory (no Spring, no DB), as the pipeline does. */
public final class FixtureAnalysis {

    public record Result(SourceInventory inventory, JavaSourceParser.Result parsed, JavaFactExtractor.Result java,
                         SqlAnalyzer.Result sql, List<FlowFact> flows, IssueCollector issues) {
    }

    private FixtureAnalysis() {
    }

    public static Result analyze(Path root, List<String> customEntries) throws Exception {
        return analyze(root, new JavaFactExtractor.Settings(customEntries, 20000));
    }

    public static Result analyze(Path root, JavaFactExtractor.Settings settings) throws Exception {
        AnalyzerProperties p = new AnalyzerProperties();
        IssueCollector issues = new IssueCollector("TEST", 1000);
        SourceScanner scanner = new SourceScanner(p.getSource().getExcludeDirs(), false, p.getSql().getMapperPatterns(),
                List.of(), Charset.forName("MS949"));
        SourceInventory inv = scanner.scan(root, issues);
        ParserFactory.Setup setup = ParserFactory.create(inv.sourceRoots(), inv.dependencyJars(), "JAVA_17", issues);
        JavaSourceParser.Result parsed = JavaSourceParser.parse(setup.parser(), inv.javaFiles(), issues);
        AtomicLong ids = new AtomicLong(1000);
        JavaFactExtractor.Result java = new JavaFactExtractor(settings)
                .extract(parsed.units(), inv.mapperNamespaces(), ids::incrementAndGet, issues);
        SqlAnalyzer.Result sql = new SqlAnalyzer(10).analyze(inv.mapperXmlFiles(), java.types(), java.methods(),
                java.calls(), ids::incrementAndGet, issues);
        List<FlowFact> flows = new FlowBuilder(new FlowBuilder.Settings(15, 300, p.getFlow().getExcludePatterns()),
                java.methods(), java.calls(), sql.statements(), sql.links(), ids::incrementAndGet, issues).buildAll();
        return new Result(inv, parsed, java, sql, flows, issues);
    }
}
