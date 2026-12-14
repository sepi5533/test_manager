package com.testmanager.analyzer.workbench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.userflow.HitlException;

/** Source explorer roots and the SQL runner's guard / bind handling (no DB needed). */
class WorkbenchTest {

    @TempDir
    Path tmp;

    @Test
    void namedBindsBecomePositionalOutsideLiteralsAndComments() {
        TargetSqlService.Positional p = TargetSqlService.positional(
                "SELECT ':x' AS A, \"COL:Y\" FROM T -- :c\n WHERE A = :acctNo AND B = :d1 /* :z */ AND C = TO_DATE('12:30', 'HH24:MI') AND D=:acctNo");
        assertThat(p.names()).containsExactly("acctNo", "d1", "acctNo");
        assertThat(p.sql()).contains("':x'").contains("\"COL:Y\"").contains("-- :c").contains("/* :z */").contains("'12:30'")
                .contains("A = ?").contains("D=?");
    }

    @Test
    void expressionsResolve() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 8, 9, 5, 7);
        assertThat(TargetSqlService.resolve("${today}", now)).isEqualTo("20261208");
        assertThat(TargetSqlService.resolve("${today-7d}", now)).isEqualTo("20261201");
        assertThat(TargetSqlService.resolve("${now}", now)).isEqualTo("20261208090507");
        assertThat(TargetSqlService.resolve(5, now)).isEqualTo(5);
        assertThatThrownBy(() -> TargetSqlService.resolve("${capture.x}", now)).isInstanceOf(AnalyzerException.class);
    }

    @Test
    void runnerRejectsNonSelectBeforeTouchingTheDb() {
        AnalyzerProperties p = new AnalyzerProperties();
        TargetSqlService s = new TargetSqlService(p);
        assertThatThrownBy(() -> s.execute("DELETE FROM T", Map.of(), null, "u")).isInstanceOf(HitlException.class);
        assertThatThrownBy(() -> s.execute("SELECT 1 FROM DUAL; DROP TABLE T", Map.of(), null, "u")).isInstanceOf(HitlException.class);
        // SELECT passes the guard but the target DB is not configured
        assertThatThrownBy(() -> s.execute("SELECT 1 FROM DUAL", Map.of(), null, "u"))
                .isInstanceOf(AnalyzerException.class).hasMessageContaining("대상 DB");
        assertThat(s.status()).containsEntry("enabled", false);
    }

    @Test
    void explorerStaysUnderAllowedRoots() throws Exception {
        Path root = Files.createDirectories(tmp.resolve("src-root"));
        Path app = Files.createDirectories(root.resolve("app/src/main/java"));
        Files.writeString(root.resolve("app/pom.xml"), "<project/>");
        Files.createDirectories(root.resolve(".hidden"));
        Files.writeString(root.resolve("README.java"), "class R {}");
        Path outside = Files.createDirectories(tmp.resolve("outside"));
        AnalyzerProperties p = new AnalyzerProperties();
        p.getSource().setAllowedLocalRoots(List.of(root.toString()));
        SourceBrowserService b = new SourceBrowserService(p, new MockEnvironment());

        Map<String, Object> top = b.list(null);
        assertThat((List<?>) top.get("entries")).hasSize(1);
        Map<String, Object> l = b.list(root.toString());
        assertThat(l.get("parent")).isNull();
        @SuppressWarnings("unchecked")
        List<SourceBrowserService.Entry> entries = (List<SourceBrowserService.Entry>) l.get("entries");
        assertThat(entries).extracting(SourceBrowserService.Entry::name).containsExactly("app");
        assertThat(entries.get(0).markers()).contains("MAVEN", "JAVA_SRC");
        assertThat(String.valueOf(l.get("files"))).isEqualTo("{java=1}");
        assertThat(b.list(app.toString()).get("parent")).isEqualTo(app.getParent().toRealPath().toString());
        assertThatThrownBy(() -> b.list(outside.toString())).isInstanceOf(AnalyzerException.class).hasMessageContaining("허용");
        assertThatThrownBy(() -> b.list(root.resolve("app/../../outside").toString())).isInstanceOf(AnalyzerException.class);
    }

    @Test
    void explorerFilePickerListsOnlyChosenExtensions() throws Exception {
        Path root = Files.createDirectories(tmp.resolve("docs-root"));
        Files.createDirectories(root.resolve("backend_request"));
        Files.writeString(root.resolve("list.PDF"), "x");
        Files.writeString(root.resolve("guide.md"), "# g");
        Files.writeString(root.resolve("data.bin"), "b");
        AnalyzerProperties p = new AnalyzerProperties();
        p.getSource().setAllowedLocalRoots(List.of(root.toString()));
        SourceBrowserService b = new SourceBrowserService(p, new MockEnvironment());

        @SuppressWarnings("unchecked")
        List<SourceBrowserService.FileEntry> files = (List<SourceBrowserService.FileEntry>) b.list(root.toString(), "pdf, .md").get("fileEntries");
        assertThat(files).extracting(SourceBrowserService.FileEntry::name).containsExactly("guide.md", "list.PDF");
        assertThat(files.get(1).size()).isEqualTo(1L);
        assertThat(b.list(root.toString())).doesNotContainKey("fileEntries");
    }

    @Test
    void explorerWithoutRootsNeedsLocalProfileOrFlag() {
        AnalyzerProperties p = new AnalyzerProperties();
        assertThatThrownBy(() -> new SourceBrowserService(p, new MockEnvironment()).list(null)).isInstanceOf(AnalyzerException.class);
        MockEnvironment local = new MockEnvironment();
        local.setActiveProfiles("local");
        assertThat((List<?>) new SourceBrowserService(p, local).list(null).get("entries")).isNotEmpty();
        p.getSource().setBrowseAnyDirectory(false);
        assertThatThrownBy(() -> new SourceBrowserService(p, local).list(null)).isInstanceOf(AnalyzerException.class);
    }
}
