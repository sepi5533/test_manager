package com.testmanager.analyzer.frontend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.adapter.AdapterRegistry;
import com.testmanager.analyzer.frontend.link.BackendModel;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * React + TypeScript + Vite fixture through the Node extractor (frontend design 6), linked to the
 * backend of the JSP fixture (a FRONTEND RUN against a backend RUN). Runs only when node and a
 * typescript.js are available: set FE_TYPESCRIPT_PATH to typescript/lib/typescript.js.
 */
class ReactFixtureTest {

    @Test
    void routesCallsAndProxyRewrite() throws Exception {
        String ts = System.getenv("FE_TYPESCRIPT_PATH");
        assumeTrue(ts != null && Files.exists(Path.of(ts)), "FE_TYPESCRIPT_PATH not set");
        Path root = Path.of("src/test/resources/fixtures/react-restde");
        AnalyzerProperties.Frontend settings = new AnalyzerProperties().getFrontend();
        settings.getReact().setTypescriptPath(ts);
        settings.getMenu().setFile("none.csv");
        IssueCollector issues = new IssueCollector("FE", 1000);
        AtomicLong ids = new AtomicLong(2_000_000);
        FrontendAnalyzer fa = new FrontendAnalyzer(settings, AdapterRegistry.create(settings));
        FrontendFacts facts = new FrontendFacts();
        var inv = FrontendAnalyzer.inventory(root, new AnalyzerProperties().getSource().getExcludeDirs(), StandardCharsets.UTF_8);
        fa.scan(facts, inv, null, List.of(), ids::incrementAndGet, issues);
        fa.parse(facts, inv, List.of(), ids::incrementAndGet, issues);
        FixtureAnalysis.Result be = FixtureAnalysis.analyze(Path.of("src/test/resources/fixtures/cosy"), List.of());
        fa.link(facts, new BackendModel(be.java().methods(), be.java().calls(), be.flows(), List.of(), null), issues);

        assertThat(issues.issues()).noneMatch(i -> i.getIssueCode().equals("FE-050"));
        assertThat(facts.screens).extracting(ScreenFact::getRoutePath).contains("/restde", "/restde/new");
        ApiCallFact save = facts.calls.stream().filter(c -> "POST".equals(c.getHttpMethod())).findFirst().orElseThrow();
        assertThat(save.getUrlNorm()).isEqualTo("/cosy/restde/save.do");
        assertThat(save.getMatchStatus()).isEqualTo("MATCHED");
        assertThat(save.getParams()).extracting(p -> p.getParamName()).contains("restdeDe", "restdeNm");
        ApiCallFact load = facts.calls.stream().filter(c -> "GET".equals(c.getHttpMethod())).findFirst().orElseThrow();
        assertThat(load.getUrlNorm()).isEqualTo("/cosy/restde/list.do");
        assertThat(facts.rels).anyMatch(r -> "NAVIGATE".equals(r.getRelType()) && r.getToScreenId() != null);
    }

    @Test
    void everyRouteOfAScreenLoopRoutesAndTheMostSpecificMatch() throws Exception {
        String ts = System.getenv("FE_TYPESCRIPT_PATH");
        assumeTrue(ts != null && Files.exists(Path.of(ts)), "FE_TYPESCRIPT_PATH not set");
        AnalyzerProperties.Frontend settings = new AnalyzerProperties().getFrontend();
        settings.getReact().setTypescriptPath(ts);
        settings.getMenu().setFile("none.csv");
        IssueCollector issues = new IssueCollector("FE", 1000);
        AtomicLong ids = new AtomicLong(2_000_000);
        FrontendAnalyzer fa = new FrontendAnalyzer(settings, AdapterRegistry.create(settings));
        FrontendFacts facts = new FrontendFacts();
        var inv = FrontendAnalyzer.inventory(Path.of("src/test/resources/fixtures/react-restde"),
                new AnalyzerProperties().getSource().getExcludeDirs(), StandardCharsets.UTF_8);
        fa.scan(facts, inv, null, List.of(), ids::incrementAndGet, issues);

        ScreenFact admin = screen(facts, "AdminPage");
        assertThat(admin.routes()).containsExactly("/admin/menus", "/admin/codes");
        assertThat(screen(facts, "FaqPage").routes()).containsExactlyInAnyOrder("/faq/manage", "/faq/manage/new", "/faq/employee");
        // /approvals/history: the literal route, not /approvals/:id? with id=history; /approvals: the optional parameter absent
        assertThat(com.testmanager.analyzer.frontend.link.ScreenClosureBuilder.bestRouteScreens(facts.screens, "/approvals/history"))
                .extracting(ScreenFact::getFileName).containsExactly("ApprovalHistoryPage");
        assertThat(com.testmanager.analyzer.frontend.link.ScreenClosureBuilder.bestRouteScreens(facts.screens, "/approvals"))
                .extracting(ScreenFact::getFileName).containsExactly("ApprovalsPage");
        assertThat(com.testmanager.analyzer.frontend.link.ScreenClosureBuilder.bestRouteScreens(facts.screens, "/admin/codes"))
                .extracting(ScreenFact::getFileName).containsExactly("AdminPage");

        // route tables: [path, Page] tuples and { path, Page, Editor } records looped into <Route>s
        assertThat(screen(facts, "Regulations").routes()).containsExactly("/regulations", "/regulations/:id");
        assertThat(screen(facts, "Courses").routes()).containsExactly("/education/courses");
        assertThat(screen(facts, "CourseEditor").routes()).containsExactly("/education/courses/new");
        // the list a project hook loads (useListPage({ load })) through the wrapper the effect's call already used
        fa.parse(facts, inv, List.of(), ids::incrementAndGet, issues);
        long history = screen(facts, "ApprovalHistoryPage").getScreenId();
        assertThat(facts.calls).filteredOn(c -> c.getScreenId() == history).extracting(ApiCallFact::getRawUrl)
                .contains("/api/codes").anyMatch(u -> u != null && u.startsWith("/api/approvals/history/list"));
    }

    private static ScreenFact screen(FrontendFacts facts, String name) {
        return facts.screens.stream().filter(s -> name.equals(s.getFileName())).findFirst().orElseThrow();
    }
}
