package com.testmanager.analyzer.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.grounding.SecretMasker;
import com.testmanager.analyzer.ai.grounding.SnippetTrimmer;
import com.testmanager.analyzer.ai.grounding.SqlTables;
import com.testmanager.analyzer.ai.grounding.TokenEstimator;
import com.testmanager.analyzer.ai.prompt.PromptRegistry;
import com.testmanager.analyzer.ai.prompt.PromptSet;
import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.ai.validate.SchemaValidator;
import com.testmanager.analyzer.ai.verify.VerifyPointMerger;
import com.testmanager.analyzer.ai.verify.VerifyPointMerger.Suggest;

/** Unit tests of the agent's deterministic parts (design 19.1). */
class AiUnitTest {

    static final PromptSet PROMPTS = PromptRegistry.load("p2-20261208-1");

    // ------------------------------------------------------------------ prompts

    @Test
    void promptSetLoadsVersionedResources() {
        assertThat(PROMPTS.version()).isEqualTo("p2-20261208-1");
        assertThat(PROMPTS.hash()).hasSize(16);
        assertThat(PROMPTS.methodSchema()).doesNotContainKey("$schema").containsKey("properties");
        var msgs = PROMPTS.messages(PromptSet.Pass.METHOD, "{\"x\":1}");
        assertThat(msgs).hasSize(4); // system + few-shot pair + user
        assertThat(msgs.get(0).role()).isEqualTo("system");
        assertThat(msgs.get(3).content()).contains("<facts>").contains("{\"x\":1}");
        // the few-shot answers satisfy the schemas
        assertThat(SchemaValidator.validate(PROMPTS.methodShots().get(0).output(), PROMPTS.methodSchema())).isEmpty();
        assertThat(SchemaValidator.validate(PROMPTS.flowShots().get(0).output(), PROMPTS.flowSchema())).isEmpty();
    }

    // ------------------------------------------------------------------ schema

    @Test
    void schemaValidatorReportsPointers() {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("ai_desc", "가".repeat(200)); // 200 code points: allowed
        a.put("biz_term", "휴일 등록");
        a.put("verify_point", "X");
        a.put("verify_reason", "DB_WRITE");
        a.put("verify_note", "");
        a.put("evidence", List.of("S1", "bad id"));
        a.put("extra", 1);
        List<String> errs = SchemaValidator.validate(a, PROMPTS.methodSchema()).stream().map(Object::toString).toList();
        assertThat(errs).anyMatch(e -> e.startsWith("/verify_point"))
                .anyMatch(e -> e.startsWith("/evidence/1"))
                .anyMatch(e -> e.startsWith("/confidence") && e.contains("필수"))
                .anyMatch(e -> e.startsWith("/extra"))
                .noneMatch(e -> e.startsWith("/ai_desc"));
        a.put("ai_desc", "가".repeat(201));
        assertThat(SchemaValidator.validate(a, PROMPTS.methodSchema())).anyMatch(e -> e.pointer().equals("/ai_desc"));
    }

    // ------------------------------------------------------------------ grounding helpers

    @Test
    void secretMaskerMasksLiteralsAndPersonalData() {
        String code = String.join("\n",
                "String password = \"p@ss!\";",
                "ds.setPassword(\"secret1\");",
                "String url = \"jdbc:oracle:thin:scott/tiger@db:1521/X\";",
                "map.put(\"apiKey\", \"abc\");",
                "String rrn = \"900101-1234567\";",
                "String card = \"1234-5678-9012-3456\";",
                "String title = \"password policy\";");
        SecretMasker.Result r = SecretMasker.mask(code);
        assertThat(r.text()).doesNotContain("p@ss!", "secret1", "scott/tiger", "abc\"", "900101-1234567", "1234-5678-9012-3456")
                .contains("String title = \"password policy\"");
        assertThat(r.count()).isEqualTo(6);
    }

    @Test
    void snippetTrimmerKeepsStringsAndDropsComments() {
        String code = "int a = 1; // comment\n/* block\n comment */\nString u = \"http://x\"; // tail\n\n  log.debug(\"x\");\nreturn a;";
        String s = SnippetTrimmer.stripComments(code);
        assertThat(s).contains("\"http://x\"").doesNotContain("comment", "tail").doesNotContain("\n\n");
        assertThat(SnippetTrimmer.dropLogging(s)).doesNotContain("log.debug");
        String many = String.join("\n", java.util.stream.IntStream.range(0, 100).mapToObj(i -> "line" + i).toList());
        String ht = SnippetTrimmer.headTail(many, 60, 20);
        assertThat(ht).contains("line59", "line80", "(20줄 생략)").doesNotContain("line60\n");
    }

    @Test
    void sqlTablesFromClauses() {
        assertThat(SqlTables.extract("SELECT a.x FROM tb_a a JOIN TB_B b ON a.id = b.id WHERE a.y = ?"))
                .containsExactly("TB_A", "TB_B");
        assertThat(SqlTables.extract("select * from TB_A a, TB_C c where a.k = c.k")).containsExactly("TB_A", "TB_C");
        assertThat(SqlTables.extract("INSERT INTO TB_RESTDE (A) VALUES (?)")).containsExactly("TB_RESTDE");
        assertThat(SqlTables.extract("UPDATE SCH.TB_X SET A = ? WHERE B = ?")).containsExactly("SCH.TB_X");
        assertThat(SqlTables.extract("MERGE INTO TB_M t USING TB_S s ON (t.k = s.k) WHEN MATCHED THEN UPDATE SET t.v = s.v"))
                .containsExactly("TB_M", "TB_S");
        assertThat(SqlTables.extract("SELECT SYSDATE FROM DUAL")).isEmpty();
    }

    @Test
    void tokenEstimate() {
        assertThat(TokenEstimator.estimate("abcdef")).isEqualTo(2);
        assertThat(TokenEstimator.estimate("가나다")).isEqualTo(2);
        assertThat(TokenEstimator.estimate(null)).isZero();
    }

    // ------------------------------------------------------------------ verify merge (9.2)

    @Test
    void verifyPointMergeTable() {
        assertMerge(true, "DML_INSERT", "Y", true, "HIGH", false, Suggest.Y, false);
        assertMerge(true, "EXT_IF", "N", true, "HIGH", false, Suggest.Y, true);
        assertMerge(true, "DML_NAME", "Y", true, "HIGH", false, Suggest.Y, false);
        assertMerge(true, "DML_JDBC", "N", true, "HIGH", false, Suggest.REVIEW, true);
        assertMerge(false, null, "Y", true, "MEDIUM", false, Suggest.REVIEW, true);
        assertMerge(false, null, "Y", true, "LOW", false, Suggest.N, false);
        assertMerge(false, null, "Y", false, "HIGH", false, Suggest.N, false);
        assertMerge(false, null, "N", true, "HIGH", false, Suggest.N, false);
        assertMerge(true, "DML_UPDATE", null, false, null, false, Suggest.Y, false);
        assertMerge(false, null, null, false, null, false, Suggest.N, false);
        // refinement: the write is already flagged on the child step
        assertMerge(false, null, "Y", true, "HIGH", true, Suggest.N, false);
    }

    private static void assertMerge(boolean rule, String reason, String ai, boolean grounded, String conf, boolean covered,
                                    Suggest s, boolean conflict) {
        VerifyPointMerger.Merged m = VerifyPointMerger.merge(rule, reason, ai, grounded, conf, covered);
        assertThat(m.suggest()).as(rule + "/" + reason + "/" + ai + "/" + conf).isEqualTo(s);
        assertThat(m.conflict()).as("conflict " + rule + "/" + reason + "/" + ai).isEqualTo(conflict);
    }

    // ------------------------------------------------------------------ Mermaid (10.3)

    static FlowStructure sample(int extraDepth) {
        List<FlowStructure.Node> n = new ArrayList<>();
        n.add(new FlowStructure.Node(1, null, 0, "RestdeController", "RestdeController#save", "INTERNAL", null, List.of(),
                "휴일 저장 요청; <script>", "N"));
        n.add(new FlowStructure.Node(2, 1, 1, "RestdeServiceImpl", "RestdeServiceImpl#selectCnt", "INTERNAL", null, List.of(),
                "휴일 중복 확인 #1", "N"));
        n.add(new FlowStructure.Node(3, 2, 2, "RestdeMapper", "RestdeMapper#selectCnt", "MAPPER", "SELECT", List.of("TB_RESTDE"),
                "SELECT TB_RESTDE", "N"));
        n.add(new FlowStructure.Node(4, 1, 1, "RestdeServiceImpl", "RestdeServiceImpl#insert", "INTERNAL", null, List.of(),
                "휴일 등록", "REVIEW"));
        n.add(new FlowStructure.Node(5, 4, 2, "RestdeMapper", "RestdeMapper#insert", "MAPPER", "INSERT", List.of("TB_RESTDE"),
                "INSERT TB_RESTDE", "Y"));
        for (int i = 0; i < extraDepth; i++) {
            n.add(new FlowStructure.Node(6 + i, i == 0 ? 4 : 5 + i, 2 + i, "Deep" + i, "Deep" + i + "#run", "INTERNAL", null,
                    List.of(), "깊은 단계 " + i, "N"));
        }
        int last = n.get(n.size() - 1).seq();
        return new FlowStructure("REST", "POST", "/cosy/restde/save.do",
                List.of(new FlowStructure.Ui("시스템업무 > 휴일관리", "ENTRY", "fn_save CLICK")), n,
                List.of(new FlowStructure.Phase(1, "입력 검증", 1, 3), new FlowStructure.Phase(2, "휴일 등록", 4, last)));
    }

    @Test
    void mermaidRendersPhasesVerifyAndEscapes() {
        String m = MermaidRenderer.render(sample(0), 4, 150, null);
        assertThat(MermaidLint.check(m)).isEmpty();
        assertThat(m).startsWith("sequenceDiagram\n  autonumber\n")
                .contains("actor U as 화면: 시스템업무 › 휴일관리")
                .contains("participant DB as DB(TB_RESTDE)")
                .contains("U->>P1: fn_save CLICK → 휴일 저장 요청, ‹script› (POST /cosy/restde/save.do)")
                .contains("P2-)DB: INSERT TB_RESTDE [검증]")
                .contains("Note right of P2: 검토 필요")
                .contains("Note over P1,DB: 2. 휴일 등록 [검증]")
                .doesNotContain("#1");
        assertThat(m.split("\n  rect ", -1)).hasSize(3);
    }

    @Test
    void mermaidFoldsDeepStepsAndSplitsLongFlows() {
        String m = MermaidRenderer.render(sample(4), 3, 150, null);
        assertThat(MermaidLint.check(m)).isEmpty();
        assertThat(m).contains("단계 생략)").doesNotContain("Deep3");
        String parts = MermaidRenderer.render(sample(0), 4, 3, null);
        assertThat(parts).contains("%% ---- part 1/2 ----", "%% ---- part 2/2 ----");
        assertThat(MermaidLint.check(parts)).isEmpty();
        String one = MermaidRenderer.render(sample(0), 4, 150, 2);
        assertThat(one).contains("2. 휴일 등록").doesNotContain("1. 입력 검증");
        assertThat(MermaidLint.check(one)).isEmpty();
    }
}
