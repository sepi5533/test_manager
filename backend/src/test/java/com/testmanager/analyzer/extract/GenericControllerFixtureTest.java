package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.EntryType;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;

/**
 * The eGov "GenericController" pattern (cpms): handlers inherited from a generic base controller, a
 * class-level "/foo/*" mapping, overrides without their own @RequestMapping, and generic service /
 * mapper base types bound by the subclass. Each URL must become an entry point that reaches the
 * subclass's mapper SQL.
 */
class GenericControllerFixtureTest {

    static FixtureAnalysis.Result r;

    @BeforeAll
    static void analyze() throws Exception {
        Path root = Path.of(GenericControllerFixtureTest.class.getResource("/fixtures/generic").toURI());
        r = FixtureAnalysis.analyze(root, List.of());
    }

    private static MethodFact method(String classSimple, String name) {
        return r.java().methods().stream()
                .filter(m -> m.getClassFqn().endsWith("." + classSimple) && m.getMethodName().equals(name))
                .findFirst().orElseThrow(() -> new AssertionError(classSimple + "#" + name));
    }

    private static CallFact call(MethodFact caller, String calleeName) {
        return r.java().calls().stream()
                .filter(c -> c.getCallerMethodId() == caller.getMethodId() && c.getCalleeName().equals(calleeName))
                .findFirst().orElseThrow(() -> new AssertionError(caller.getMethodKey() + " -> " + calleeName));
    }

    @Test
    void inheritedAndOverriddenHandlersAreEntryPointsWithSpringPaths() {
        Map<String, String> urls = new java.util.TreeMap<>();
        r.java().methods().stream().filter(m -> m.getEntryType() == EntryType.REST)
                .forEach(m -> urls.put(m.getClassFqn().substring(m.getClassFqn().lastIndexOf('.') + 1) + "#" + m.getMethodName(),
                        m.getUrlPath()));
        assertThat(urls).containsExactlyInAnyOrderEntriesOf(Map.of(
                "FooController#list", "/foo/list.do,/foo/search.do",     // inherited copy
                "FooController#view", "/foo/view.do",                    // override without its own mapping
                "FooController#excel", "/foo/target/excel.do",           // "/foo/*" + "/target/excel.do"
                "FooController#delete", "/foo/delete.do",
                "BarController#delete", "/bar/delete.do",
                "BarController#list", "/bar/list.do,/bar/search.do",
                "BarController#view", "/bar/view.do",
                "BarController#save", "/bar/save.do"));
        assertThat(EntryPointDetector.joinPath("/a/*", "/list.do")).isEqualTo("/a/list.do");
        assertThat(EntryPointDetector.joinPath("/a/*", "")).isEqualTo("/a/*");
        assertThat(EntryPointDetector.joinPath("/a/**", "/b")).isEqualTo("/a/**/b");
        assertThat(EntryPointDetector.joinPath("/api", "x")).isEqualTo("/api/x");
    }

    @Test
    void inheritedCopiesResolveOverridesAndBoundTypeVariables() {
        MethodFact list = method("FooController", "list");
        assertThat(list.getFilePath()).endsWith("GenericController.java"); // the code is the base class's

        assertThat(call(list, "addReference").getCallee().getClassFqn()).endsWith(".FooController"); // the override
        CallFact svc = call(list, "list");
        assertThat(svc.getCallee()).isNotNull();
        assertThat(svc.getCallee().getClassFqn()).endsWith(".FooServiceImpl");                    // S = FooService -> impl

        CallFact mapper = call(svc.getCallee(), "list");
        assertThat(mapper.getCallee()).isNotNull();
        assertThat(mapper.getCallee().getClassFqn()).endsWith(".FooMapper");                       // M = FooMapper

        MethodFact view = method("FooController", "view");
        assertThat(call(call(view, "view").getCallee(), "view").getCallee().getClassFqn()).endsWith(".FooMapper");
    }

    @Test
    void subclassOverrideWinsOverBaseImplementationWithExactSignature() {
        // GenericController.delete -> service.delete(T): FooServiceImpl.delete(FooVO) overrides
        // GenericServiceImpl.delete(T), whose signature text matches the interface exactly
        CallFact svc = call(method("FooController", "delete"), "delete");
        assertThat(svc.getCallee()).isNotNull();
        assertThat(svc.getCallee().getClassFqn()).endsWith(".FooServiceImpl");
        assertThat(svc.getCallee().getFilePath()).endsWith("FooServiceImpl.java");
        assertThat(call(svc.getCallee(), "softDelete").getCallee().getClassFqn()).endsWith(".FooMapper");

        FlowFact flow = r.flows().stream().filter(f -> "/foo/delete.do".equals(f.getUrlPath())).findFirst().orElseThrow();
        assertThat(flow.getSteps()).filteredOn(FlowStep::isDbAccess).extracting(FlowStep::getSqlKey)
                .containsExactly("com.example.gen.foo.FooMapper.softDelete");
    }

    @Test
    void flowsReachTheSubclassMapperSql() {
        FlowFact flow = r.flows().stream().filter(f -> "/foo/list.do,/foo/search.do".equals(f.getUrlPath()))
                .findFirst().orElseThrow();
        assertThat(flow.getDbStepCount()).isEqualTo(1);
        assertThat(flow.getSteps()).filteredOn(FlowStep::isDbAccess).singleElement()
                .satisfies(s -> assertThat(s.getSqlKey()).isEqualTo("com.example.gen.foo.FooMapper.list"));
        assertThat(r.java().stats().get("inheritedMethodCopies")).isNotNull();
    }
}
