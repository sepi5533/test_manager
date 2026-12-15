package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;

/** Mapping paths written with String constants resolve to their values (newcpms: {@code @GetMapping(API + "/detail")}). */
class AnnotationConstantTest {

    private static final String SRC = """
            package a;
            class Routes {
                static final String BASE = "/api/v1/reports";
                static final String DETAIL = BASE + "/detail";
            }
            interface Paths {
                String ADMIN = "/admin";
            }
            class HolidayController {
                static final String API = "/api/v1/system-admin/holidays";
                static String notFinal = "/x";
                @GetMapping({API + "/list", API + "/search"}) void list() {}
                @GetMapping(Routes.DETAIL) void detail() {}
                @GetMapping(Paths.ADMIN + "/" + 1) void admin() {}
                @RequestMapping(value = API, method = RequestMethod.POST) void post() {}
                @GetMapping(notFinal) void other() {}
                @GetMapping(Unknown.PATH + "/z") void unknown() {}
            }
            """;

    private static java.util.List<String> attr(CompilationUnit cu, String method, String... keys) {
        MethodDeclaration m = cu.findFirst(MethodDeclaration.class, x -> x.getNameAsString().equals(method)).orElseThrow();
        return Annotations.attr(m.getAnnotation(0), keys);
    }

    @Test
    void constantsResolveToTheirValues() {
        CompilationUnit cu = StaticJavaParser.parse(SRC);
        assertThat(attr(cu, "list", "value")).containsExactly("/api/v1/system-admin/holidays/list", "/api/v1/system-admin/holidays/search");
        assertThat(attr(cu, "detail", "value")).containsExactly("/api/v1/reports/detail");
        assertThat(attr(cu, "admin", "value")).containsExactly("/admin/1");
        assertThat(attr(cu, "post", "value")).containsExactly("/api/v1/system-admin/holidays");
        assertThat(attr(cu, "post", "method")).containsExactly("POST"); // enum outside the sources: its name
        assertThat(attr(cu, "other", "value")).containsExactly("notFinal"); // not a constant: unchanged
        assertThat(attr(cu, "unknown", "value")).containsExactly("PATH/z"); // unresolvable: unchanged
    }

    @Test
    void constantsOfAnotherFileResolveThroughTheSymbolSolver(@org.junit.jupiter.api.io.TempDir java.nio.file.Path root) throws Exception {
        java.nio.file.Path pkg = java.nio.file.Files.createDirectories(root.resolve("a/routes"));
        java.nio.file.Files.writeString(pkg.resolve("ReportRoutes.java"), """
                package a.routes;
                public final class ReportRoutes {
                    public static final String BASE = "/api/v1/" + "reports";
                }
                """);
        String ctl = """
                package a;
                import a.routes.ReportRoutes;
                class ReportController {
                    @PostMapping(ReportRoutes.BASE + "/delete") void delete() {}
                }
                """;
        var setup = com.testmanager.analyzer.parse.ParserFactory.create(java.util.List.of(root), java.util.List.of(), "JAVA_17",
                new com.testmanager.analyzer.model.IssueCollector("PARSED", 100));
        CompilationUnit cu = setup.parser().parse(ctl).getResult().orElseThrow();
        assertThat(attr(cu, "delete", "value")).containsExactly("/api/v1/reports/delete");
    }
}
