package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.FixtureAnalysis;

/** BODY_HASH ignores comments and formatting but not code (design 4.3). */
class BodyHashTest {

    private static String hash(Path dir, String body) throws Exception {
        Path f = dir.resolve("src/main/java/p/A.java");
        Files.createDirectories(f.getParent());
        Files.writeString(f, "package p;\nclass A {\n" + body + "\n}\n");
        return FixtureAnalysis.analyze(dir, List.of()).java().methods().get(0).getBodyHash();
    }

    @Test
    void commentsAndWhitespaceDoNotChangeTheHash(@TempDir Path a, @TempDir Path b, @TempDir Path c) throws Exception {
        String h1 = hash(a, "int f(int x) { return x + 1; }");
        String h2 = hash(b, "/** doc */\n  int f(int x) {\n    // comment\n    return x   +   1; /* tail */\n  }");
        String h3 = hash(c, "int f(int x) { return x + 2; }");
        assertThat(h1).isEqualTo(h2).hasSize(64);
        assertThat(h3).isNotEqualTo(h1);
    }
}
