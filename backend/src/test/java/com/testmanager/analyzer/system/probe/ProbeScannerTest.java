package com.testmanager.analyzer.system.probe;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProbeScannerTest {

    @TempDir
    Path root;

    private void write(String rel, String text) throws IOException {
        write(rel, text.getBytes(StandardCharsets.UTF_8));
    }

    private void write(String rel, byte[] b) throws IOException {
        Path p = root.resolve(rel);
        Files.createDirectories(p.getParent());
        Files.write(p, b);
    }

    @Test
    void findsBuildFoldersCopiesWebRootAndSettings() throws IOException {
        for (int i = 0; i < 12; i++) {
            String jsp = "<%@ page pageEncoding=\"EUC-KR\" %><p>화면 " + i + "</p>";
            write("WebContent/WEB-INF/jsp/cobz/faq/Faq" + i + "List.jsp", jsp.getBytes(Charset.forName("MS949")));
            write("deploy/WebContent/WEB-INF/jsp/cobz/faq/Faq" + i + "List.jsp", jsp.getBytes(Charset.forName("MS949")));
        }
        write("localenv/server/work/Catalina/localhost/ROOT/org/apache/jsp/index_jsp.java", "class index_jsp {}");
        write("WebContent/WEB-INF/tiles/tiles-def.xml", "<tiles-definitions></tiles-definitions>");
        write("WebContent/WEB-INF/web.xml", "<web-app><servlet-mapping><url-pattern>*.do</url-pattern></servlet-mapping></web-app>");
        write("src/main/resources/spring/context-mvc.xml", "<bean class=\"org.springframework.web.servlet.view.InternalResourceViewResolver\">"
                + "<property name=\"prefix\" value=\"/WEB-INF/jsp/\"/><property name=\"suffix\" value=\".jsp\"/></bean>");
        write("pom.xml", "<project><properties><java.version>1.8</java.version></properties>"
                + "<dependency><groupId>egovframework.rte</groupId></dependency></project>");
        write("src/main/java/com/x/cmm/GenericController.java", "public abstract class GenericController<T> {\n"
                + "  @RequestMapping(\"/list.do\") public String list() { return viewMapper(\"LIST\"); }\n"
                + "  protected String viewMapper(String k) { return k; }\n}");
        for (String n : new String[] {"Faq", "Ntice", "Code", "Auth"}) {
            write("src/main/java/com/x/" + n.toLowerCase() + "/" + n + "Controller.java", "@RequestMapping(\"/cobz/" + n.toLowerCase() + "\")\n"
                    + "public class " + n + "Controller extends GenericController<" + n + "Vo> {\n"
                    + "  @RequestMapping(\"/view.do\") public String view() { return viewMapper(\"VIEW\"); }\n}");
        }
        write("DATABASE/MENU_INSERT.sql", "insert into TB_COSY_MENU values (1);");

        ProbeScanner.Scan s = ProbeScanner.scan(root, Set.of("node_modules"));

        assertThat(s.buildDirs()).extracting(ProbeScanner.Dir::path).contains("localenv", "deploy");
        assertThat(s.webRoots()).contains("WebContent");
        assertThat(s.tilesFiles()).containsExactly("WebContent/WEB-INF/tiles/tiles-def.xml");
        assertThat(s.viewPrefix()).isEqualTo("/WEB-INF/jsp/");
        assertThat(s.viewSuffix()).isEqualTo(".jsp");
        assertThat(s.urlSuffixes()).containsEntry(".do", 5);
        assertThat(s.servletPatterns()).containsExactly("*.do");
        assertThat(s.javaLevel()).isEqualTo("JAVA_8");
        assertThat(s.framework()).isEqualTo("EGOV");
        assertThat(s.utf8Failed()).isGreaterThan(0);
        assertThat(s.pageEncodings()).containsKey("EUC-KR");
        assertThat(s.baseControllers()).first().satisfies(b -> {
            assertThat(b.name()).isEqualTo("GenericController");
            assertThat(b.children()).isEqualTo(4);
            assertThat(b.method()).isEqualTo("viewMapper");
        });
        assertThat(s.menuScripts()).containsExactly("DATABASE/MENU_INSERT.sql");
    }

    @Test
    void copyOfAWebAppIsTheBuildLikeFolder() {
        Path r = Path.of("/r");
        java.util.List<Path> files = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            files.add(r.resolve("WebContent/WEB-INF/jsp/a/F" + i + ".jsp"));
            files.add(r.resolve("backup/WebContent/WEB-INF/jsp/a/F" + i + ".jsp"));
        }
        assertThat(ProbeScanner.copies(r, files, ProbeScanner::jspTail)).singleElement().satisfies(c -> {
            assertThat(c.dir()).isEqualTo("backup/WebContent");
            assertThat(c.of()).isEqualTo("WebContent");
        });
        assertThat(SystemProbeService.excludeName("backup/WebContent")).isEqualTo("backup");
        assertThat(SystemProbeService.excludeName("src2")).isEqualTo("src2");
    }

    @Test
    void javaLevelFromMavenGradleOrEclipse() {
        assertThat(ProbeScanner.javaLevel("<maven.compiler.source>11</maven.compiler.source>")).isEqualTo("JAVA_11");
        assertThat(ProbeScanner.javaLevel("sourceCompatibility = JavaVersion.VERSION_17")).isEqualTo("JAVA_17");
        assertThat(ProbeScanner.javaLevel("org.eclipse.jdt.launching.JRE_CONTAINER/JavaSE-1.8")).isEqualTo("JAVA_8");
        assertThat(ProbeScanner.javaLevel("<project/>")).isNull();
    }

    @Test
    void unionKeepsOrderWithoutDuplicates() {
        assertThat(SystemProbeService.union(java.util.List.of("a", "b"), java.util.List.of("b", "c"))).containsExactly("a", "b", "c");
    }
}
