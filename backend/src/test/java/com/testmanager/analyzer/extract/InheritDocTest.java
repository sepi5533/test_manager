package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.model.MethodFact;

/** Javadoc {@inheritDoc} on an implementation takes the interface's text (eGov ServiceImpl). */
class InheritDocTest {

    @TempDir
    Path root;

    @Test
    void inheritDocTakesInterfaceJavadoc() throws Exception {
        Path pkg = Files.createDirectories(root.resolve("src/main/java/com/ex/file"));
        Files.writeString(pkg.resolve("FileService.java"), """
                package com.ex.file;
                public interface FileService {
                    /** 파일 정보 삭제. */
                    void deleteFile(String id);
                    /** 첨부파일 저장. */
                    void save(String id);
                    void list(String id);
                }
                """, StandardCharsets.UTF_8);
        Files.writeString(pkg.resolve("FileServiceImpl.java"), """
                package com.ex.file;
                public class FileServiceImpl implements FileService {
                    /** {@inheritDoc} */
                    public void deleteFile(String id) { }
                    /** 저장 구현: {@inheritDoc} */
                    public void save(String id) { }
                    /** {@inheritDoc} */
                    public void list(String id) { }
                }
                """, StandardCharsets.UTF_8);
        List<MethodFact> methods = FixtureAnalysis.analyze(root, List.of()).java().methods();
        assertThat(doc(methods, "deleteFile")).isEqualTo("파일 정보 삭제.");
        assertThat(doc(methods, "save")).isEqualTo("저장 구현: 첨부파일 저장.");
        assertThat(doc(methods, "list")).isNull(); // interface has no Javadoc: tag dropped
    }

    private static String doc(List<MethodFact> methods, String name) {
        return methods.stream().filter(m -> m.getClassFqn().endsWith("Impl") && m.getMethodName().equals(name)).findFirst()
                .orElseThrow().getJavadoc();
    }
}
