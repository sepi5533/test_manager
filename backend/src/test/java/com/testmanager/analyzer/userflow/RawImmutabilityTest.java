package com.testmanager.analyzer.userflow;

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
 * Static checks of the update policy (step3 10.1, 17.1): the userflow mapper has no DML against
 * RAW_METHOD_MATRIX or TB_AI_*, the only RUN-side update is the fingerprint, the only update of a
 * CONFIRMED snapshot is the CONFIRMED → SUPERSEDED switch, and every other TB_USER_FLOW update or child
 * delete is restricted to DRAFT rows. The userflow Java code does not call AI write methods.
 */
class RawImmutabilityTest {

    static final Path XML = Path.of("src/main/resources/mapper/userflow/UserFlowMapper.xml");
    static final Path JAVA = Path.of("src/main/java/com/testmanager/analyzer/userflow");

    record Stmt(String kind, String id, String sql) {
    }

    static List<Stmt> statements() throws IOException {
        String xml = Files.readString(XML, StandardCharsets.UTF_8).replaceAll("(?s)<!--.*?-->", "");
        Matcher m = Pattern.compile("(?s)<(insert|update|delete)\\s+id=\"(\\w+)\"[^>]*>(.*?)</\\1>").matcher(xml);
        List<Stmt> out = new ArrayList<>();
        while (m.find()) {
            out.add(new Stmt(m.group(1), m.group(2), m.group(3).replaceAll("\\s+", " ").toUpperCase()));
        }
        return out;
    }

    @Test
    void noDmlOnRawOrAiTables() throws IOException {
        List<Stmt> stmts = statements();
        assertThat(stmts).isNotEmpty();
        for (Stmt s : stmts) {
            assertThat(s.sql()).as(s.id()).doesNotContain("RAW_METHOD_MATRIX").doesNotContain("TB_AI_");
        }
    }

    @Test
    void runSideUpdateIsOnlyTheFingerprint() throws IOException {
        for (Stmt s : statements()) {
            if (s.sql().contains("TB_ANALYSIS_FLOW") || s.sql().contains("TB_ANALYSIS_RUN") || s.sql().contains("TB_SRC_METHOD")) {
                assertThat(s.id()).isEqualTo("updateFingerprints");
                assertThat(s.sql()).matches(".*SET RAW_STRUCT_FP = #\\{STRUCTFP\\}, RAW_AI_FP = #\\{AIFP\\} WHERE FLOW_ID = .*");
            }
        }
    }

    @Test
    void confirmedSnapshotsOnlyChangeStatusToSuperseded() throws IOException {
        for (Stmt s : statements()) {
            boolean userFlowUpdate = "update".equals(s.kind()) && s.sql().startsWith("UPDATE TB_USER_FLOW ");
            if (!userFlowUpdate) {
                continue;
            }
            if ("supersede".equals(s.id())) {
                assertThat(s.sql()).contains("SET STATUS = 'SUPERSEDED'").contains("STATUS = 'CONFIRMED'");
                assertThat(s.sql().replace("SET STATUS = 'SUPERSEDED'", "")).doesNotContain(" SET ").doesNotContain(",");
            } else {
                assertThat(s.sql()).as(s.id()).contains("AND STATUS = 'DRAFT'");
            }
        }
        for (Stmt s : statements()) {
            if ("delete".equals(s.kind()) && !s.sql().contains("TB_USER_FLOW_LOCK")) {
                assertThat(s.sql()).as(s.id()).contains("STATUS = 'DRAFT'");
            }
            if ("update".equals(s.kind())) {
                assertThat(s.sql()).as(s.id()).doesNotContain("USER_PROCESS_FLOW").doesNotContain("TB_USER_FLOW_EDIT_LOG")
                        .doesNotContain("TB_USER_FLOW_PHASE").doesNotContain("TB_USER_FLOW_EXCLUDED");
            }
        }
    }

    @Test
    void userflowCodeDoesNotWriteAiTables() throws IOException {
        Pattern write = Pattern.compile("\\bai\\.(update|insert|delete|clear|merge|touch|purge)\\w*\\(");
        try (Stream<Path> files = Files.walk(JAVA)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String src = Files.readString(p, StandardCharsets.UTF_8);
                assertThat(write.matcher(src).find()).as(p.toString()).isFalse();
                assertThat(src).as(p.toString()).doesNotContain("BatchWriter");
            }
        }
    }
}
