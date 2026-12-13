package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.jsp.TilesReader;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.system.rule.LegacyRules;

/**
 * cpms "viewMapper(GenericCode.LIST)": the view name is built at run time by the generic base
 * controller, so the analyzer evaluates it with the view-conventions rule of application.yml
 * (class path or constructor path + VO name or constructor suffix), and Tiles "tilessub/**" maps it
 * to the JSP.
 */
class ViewConventionFixtureTest {

    static FixtureAnalysis.Result r;
    static List<AnalyzerProperties.ViewConvention> conventions;

    @BeforeAll
    static void analyze() throws Exception {
        Path root = Path.of(ViewConventionFixtureTest.class.getResource("/fixtures/generic").toURI());
        r = FixtureAnalysis.analyze(root, List.of());

        // phase 2: the cpms rule left application.yml and is a system rule (legacy-analyze-rules.json)
        conventions = LegacyRules.apply(new AnalyzerProperties()).getFrontend().getJsp().getViewConventions();
    }

    private Map<String, String> views(List<AnalyzerProperties.ViewConvention> rules) {
        List<ViewResolveFact> facts = new ViewReturnExtractor(rules).extract(r.java().types(), new IssueCollector("FE", 1000));
        Map<String, String> out = new TreeMap<>();
        for (ViewResolveFact f : facts) {
            MethodFact m = r.java().methods().stream().filter(x -> x.getMethodId() == f.getMethodId()).findFirst().orElseThrow();
            String key = m.getClassFqn().substring(m.getClassFqn().lastIndexOf('.') + 1) + "#" + m.getMethodName();
            out.put(key, f.getResultType() + " " + (f.getViewName() != null ? f.getViewName() : f.getTargetUrl()) + " " + f.getResolveStatus());
        }
        return out;
    }

    @Test
    void ymlRuleLoads() {
        assertThat(conventions).singleElement().satisfies(c -> {
            assertThat(c.getBaseClass()).isEqualTo("GenericController");
            assertThat(c.getViews()).containsEntry("LIST", "tilessub{path}/{suffix}List");
            assertThat(c.getViews().keySet()).anyMatch(k -> k.replace("[", "").replace("]", "").equals("*"));
            assertThat(c.getCtorArgs()).containsEntry("suffix", 3);
        });
    }

    @Test
    void viewMapperCallsResolveByConvention() {
        Map<String, String> v = views(conventions);
        // class path "/foo/*" + VO name FooVO -> Foo
        assertThat(v.get("FooController#list")).startsWith("VIEW tilessub/foo/FooList");
        assertThat(v.get("FooController#list")).endsWith("RESOLVED");
        // super(FooVO.class, FooService.class, "/bar/mng", "BarMng") overrides path and suffix
        assertThat(v.get("BarController#list")).startsWith("VIEW tilessub/bar/mng/BarMngList");
        assertThat(v.get("BarController#view")).startsWith("VIEW tilessub/bar/mng/BarMngView");
        assertThat(v.get("BarController#save")).startsWith("REDIRECT");
        assertThat(v.get("BarController#save")).contains("/bar/list.do");
        // the override returns a literal
        assertThat(v.get("FooController#view")).startsWith("VIEW fooView");
    }

    @Test
    void withoutConventionsTheViewStaysUnresolved() {
        assertThat(views(List.of()).get("FooController#list")).doesNotContain("tilessub/foo/FooList");
    }

    @Test
    void tilesWildcards() {
        Map<String, String> defs = new java.util.LinkedHashMap<>();
        defs.put("cosy/*", "/WEB-INF/jsp/cosy/{1}.jsp");
        defs.put("tilessub/**", "/WEB-INF/jsp/{1}.jsp");
        assertThat(TilesReader.resolve(defs, "tilessub/foo/FooList")).isEqualTo("/WEB-INF/jsp/foo/FooList.jsp");
        assertThat(TilesReader.resolve(defs, "cosy/menuList")).isEqualTo("/WEB-INF/jsp/cosy/menuList.jsp");
        assertThat(TilesReader.resolve(defs, "cosy/a/b")).isNull(); // "*" stays inside one segment
    }
}
