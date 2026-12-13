package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Static checks (step4 11.1, 21.1): step-4 mappers never write USER_* / RAW / analysis fact tables; the
 * fact mapper is read-only; items, snapshots and the edit log are INSERT-only; the testgen code calls
 * no step-3 or analysis write mapper.
 */
class TestGenImmutabilityTest {

    static final Path DIR = Path.of("src/main/resources/mapper/testgen");
    static final Path JAVA = Path.of("src/main/java/com/testmanager/analyzer/testgen");

    record Stmt(String file, String kind, String id, String sql) {
    }

    static List<Stmt> statements() throws IOException {
        List<Stmt> out = new ArrayList<>();
        try (Stream<Path> files = Files.list(DIR)) {
            for (Path p : files.toList()) {
                String xml = Files.readString(p, StandardCharsets.UTF_8).replaceAll("(?s)<!--.*?-->", "");
                Matcher m = Pattern.compile("(?s)<(insert|update|delete)\\s+id=\"(\\w+)\"[^>]*>(.*?)</\\1>").matcher(xml);
                while (m.find()) {
                    out.add(new Stmt(p.getFileName().toString(), m.group(1), m.group(2), m.group(3).replaceAll("\\s+", " ").toUpperCase()));
                }
            }
        }
        return out;
    }

    static String target(Stmt s) {
        Matcher m = Pattern.compile("^(?:INSERT INTO|UPDATE|DELETE FROM|MERGE INTO)\\s+(\\w+)").matcher(s.sql().strip());
        return m.find() ? m.group(1) : "?";
    }

    @Test
    void writesOnlyStep4Tables() throws IOException {
        List<Stmt> stmts = statements();
        assertThat(stmts).isNotEmpty();
        for (Stmt s : stmts) {
            String t = target(s);
            boolean ok = t.startsWith("TEST_") || t.startsWith("TB_TEST_") || t.startsWith("TB_TESTGEN_") || t.equals("TB_DB_COLUMN_META")
                    || t.equals("TB_AI_CALL_LOG") && "insert".equals(s.kind());
            assertThat(ok).as(s.file() + "#" + s.id() + " writes " + t).isTrue();
            assertThat(s.sql()).as(s.id()).doesNotContain("USER_PROCESS_FLOW").doesNotContain("RAW_METHOD_MATRIX")
                    .doesNotContain("TB_USER_FLOW ").doesNotContain("TB_TYPE_FIELD");
        }
    }

    @Test
    void factMapperIsReadOnly() throws IOException {
        assertThat(statements()).noneMatch(s -> s.file().equals("TestGenFactMapper.xml"));
    }

    @Test
    void auditTablesAreInsertOnly() throws IOException {
        for (Stmt s : statements()) {
            String t = target(s);
            if (t.equals("TB_TESTGEN_ITEM") || t.equals("TB_TEST_SPEC_SNAPSHOT") || t.equals("TB_TEST_SPEC_EDIT_LOG")) {
                assertThat(s.kind()).as(s.id()).isEqualTo("insert");
            }
        }
    }

    @Test
    void testgenCodeUsesNoForeignWriteMapper() throws IOException {
        try (Stream<Path> files = Files.walk(JAVA)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String src = Files.readString(p, StandardCharsets.UTF_8);
                assertThat(src).as(p.toString()).doesNotContain("AnalysisFactMapper").doesNotContain("AiMapper")
                        .doesNotContain(".insertEditLog(draft").doesNotContain("uf.confirmDraft").doesNotContain("uf.supersede");
                if (src.contains("UserFlowMapper")) {
                    assertThat(src.replaceAll("findHeader|selectSteps|selectPhases|UserFlowMapper", "")).as(p.toString())
                            .doesNotContainPattern("\\buf\\.(insert|update|delete|save|confirm)");
                }
            }
        }
    }
}
