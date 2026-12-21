package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.impact.SourceFileHasher.SrcFile;

class SourceFileHasherTest {

    private static void write(Path p, String text) throws Exception {
        Files.createDirectories(p.getParent());
        Files.writeString(p, text, StandardCharsets.UTF_8);
    }

    @Test
    void hashesSourcesIgnoringLineEndingsAndSkipsBuildFoldersAndSecrets(@TempDir Path dir) throws Exception {
        write(dir.resolve("src/main/java/a/A.java"), "class A {\r\n  int x;\r\n}\r\n");
        write(dir.resolve("src/main/resources/application.yml"), "server:\n  port: 8080\napp:\n  names: [a, b]\n---\nspring:\n  profiles: dev\n");
        write(dir.resolve("src/main/resources/app.properties"), "a.b=1\nc=2\n");
        write(dir.resolve("web/src/Page.tsx"), "export default function Page() { return null }\n");
        write(dir.resolve("web/node_modules/x/index.js"), "module.exports = 1\n");
        write(dir.resolve("target/classes/A.class.txt.java"), "class A {}\n");
        write(dir.resolve(".env.local"), "SECRET=1\n");
        write(dir.resolve("docs/logo.png"), "png");

        List<SrcFile> files = SourceFileHasher.scan(dir, List.of(), false);
        assertThat(files).extracting(SrcFile::path).containsExactly(
                "src/main/java/a/A.java", "src/main/resources/app.properties", "src/main/resources/application.yml", "web/src/Page.tsx");

        SrcFile a = files.get(0);
        assertThat(a.kind()).isEqualTo("JAVA");
        assertThat(a.domain()).isEqualTo("BACKEND");
        assertThat(a.lines()).isEqualTo(4);
        assertThat(a.hash()).isEqualTo(SourceFileHasher.hash("x", "JAVA", "BACKEND",
                "class A {\n  int x;\n}\n".getBytes(StandardCharsets.UTF_8)).hash());

        assertThat(files.get(1).keys()).containsOnlyKeys("a.b", "c");
        assertThat(files.get(2).keys()).containsOnlyKeys("server.port", "app.names[0]", "app.names[1]", "[1].spring.profiles");
        assertThat(files.get(2).keys().get("server.port")).hasSize(12).isNotEqualTo("8080");
        assertThat(files.get(3).domain()).isEqualTo("FRONTEND");
    }
}
