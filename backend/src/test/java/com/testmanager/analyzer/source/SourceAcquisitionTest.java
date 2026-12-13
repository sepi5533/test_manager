package com.testmanager.analyzer.source;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.revwalk.RevCommit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.model.IssueCollector;

class SourceAcquisitionTest {

    @Test
    void gitCloneRecordsCommit(@TempDir Path repo, @TempDir Path work) throws Exception {
        RevCommit commit;
        try (Git git = Git.init().setDirectory(repo.toFile()).setInitialBranch("main").call()) {
            Files.writeString(repo.resolve("A.java"), "class A {}");
            git.add().addFilepattern(".").call();
            commit = git.commit().setMessage("init").setAuthor("t", "t@example.com").setSign(false).call();
        }
        AcquiredSource src = new GitSourceAcquirer(null, null)
                .acquire(new SourceRequest("GIT", repo.toUri().toString(), null, "main", null), work.resolve("clone"));
        assertThat(src.commitId()).isEqualTo(commit.getName());
        assertThat(src.root().resolve("A.java")).exists();

        AcquiredSource local = new LocalSourceAcquirer(List.of())
                .acquire(new SourceRequest("LOCAL", null, repo.toString(), null, null), work);
        assertThat(local.commitId()).isEqualTo(commit.getName());
    }

    @Test
    void localRootRestriction(@TempDir Path allowed, @TempDir Path other) {
        LocalSourceAcquirer acq = new LocalSourceAcquirer(List.of(allowed.toString()));
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                acq.acquire(new SourceRequest("LOCAL", null, other.toString(), null, null), other))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ms949FallbackAndSourceRoots(@TempDir Path root) throws Exception {
        Path f = root.resolve("module/src/main/java/kr/court/Vacct.java");
        Files.createDirectories(f.getParent());
        Files.write(f, "package kr.court;\n// 가상계좌 발급\nclass Vacct {}\n".getBytes(Charset.forName("MS949")));
        Path m = root.resolve("module/src/main/resources/mapper/VacctMapper.xml");
        Files.createDirectories(m.getParent());
        Files.writeString(m, "<mapper namespace=\"kr.court.VacctMapper\"></mapper>");
        Files.createDirectories(root.resolve("module/target/dependency"));
        Files.writeString(root.resolve("module/target/dependency/x.jar"), "");

        IssueCollector issues = new IssueCollector("T", 10);
        SourceInventory inv = new SourceScanner(List.of("target", ".git"), false, List.of("**/mapper/**/*.xml"),
                List.of(), Charset.forName("MS949")).scan(root, issues);
        assertThat(inv.javaFiles().get(0).content()).contains("가상계좌 발급");
        assertThat(inv.fallbackDecodedFiles()).isEqualTo(1);
        assertThat(issues.counts()).containsEntry("SRC-002", 1);
        assertThat(inv.sourceRoots()).containsExactly(root.resolve("module/src/main/java"));
        assertThat(inv.mapperNamespaces()).containsExactly("kr.court.VacctMapper");
        assertThat(inv.dependencyJars()).hasSize(1);
    }
}
