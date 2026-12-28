package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.ontology.AnswerFacts.Fact;

/** The parts of the answers in words that do not depend on the AI: what may be asked, of what, and which sentences hold. */
class OntologyAskTest {

    private static final Fact TOTAL = new Fact("E1", "TB_A.COL을(를) 바꾸면 영향받는 SQL 12개, API 1,234개, 화면 0개", null, null, null, false, null);
    private static final Fact API = new Fact("E2", "API POST /api/v1/orders/{id}, 흐름 POST /api/v1/orders/{id} · 영향 등급 A · 신뢰도 높음", "k", "A", "HIGH", false, "A.java:10");
    private static final Fact GUESS = new Fact("E3", "SQL OrderMapper.find · 영향 등급 C · 신뢰도 낮음 · 후보(확정 전)", "k2", "C", "LOW", true, null);

    private static final Fact RULES = new Fact("E4", "업무 규칙 1044개 중 TC가 없는 규칙 1039개", null, null, null, false, null);
    private static final Fact GAPS = new Fact("E5", "2순위 TC 정상 처리 (A_002_CASE_01), 흐름 결재 · display, 위험도 M, 최근 공식 결과 BLOCK", "tc", null, null, false, null);

    private static AnswerCheck.Result check(boolean negative, String text, String ref) {
        return AnswerCheck.check(new AnswerFacts(negative ? "영향 없음 확인" : "영향 있음", negative, List.of(TOTAL, API, GUESS, RULES, GAPS), List.of(), 0, List.of(), List.of()), List.of(ref == null ? Map.of("text", text) : Map.of("text", text, "ref", ref)));
    }

    private static String rule(boolean negative, String text, String ref) {
        AnswerCheck.Result r = check(negative, text, ref);
        return r.dropped().isEmpty() ? "KEPT" : r.dropped().get(0).rule();
    }

    @Test
    void keepsWhatTheFactsSay() {
        assertThat(rule(false, "TB_A.COL을 바꾸면 SQL 12개와 API 1234개가 영향을 받습니다.", "E1")).isEqualTo("KEPT");
        assertThat(rule(false, "POST /api/v1/orders/{id} API는 영향 등급 A이고 신뢰도가 높습니다.", "E2")).isEqualTo("KEPT");
        assertThat(rule(false, "OrderMapper.find는 아직 확정되지 않은 후보입니다.", "E3")).isEqualTo("KEPT");
    }

    @Test
    void leavesOutWhatHasNoFact() {
        assertThat(rule(false, "API가 영향을 받습니다.", null)).isEqualTo("AV-02");
        assertThat(rule(false, "API가 영향을 받습니다.", "E9")).isEqualTo("AV-03");
        assertThat(rule(false, "SQL 13개가 영향을 받습니다.", "E1")).isEqualTo("AV-03");
        assertThat(rule(false, "PaymentService도 영향을 받습니다.", "E2")).isEqualTo("AV-03");
        // the number is in another fact than the one cited
        assertThat(rule(false, "SQL 12개가 영향을 받습니다.", "E2")).isEqualTo("AV-03");
        assertThat(rule(false, "影响 범위가 넓습니다.", "E1")).isEqualTo("AV-01");
    }

    /** Sentences the 7B model really wrote, which held against looser checks. */
    @Test
    void leavesOutWhatTurnsTheFactAround() {
        assertThat(rule(false, "업무 규칙 1044개 중 TC가 없는 규칙은 1039개입니다.", "E4")).isEqualTo("KEPT");
        assertThat(rule(false, "TC가 없는 규칙은 1044개입니다.", "E4")).isEqualTo("AV-03");
        assertThat(rule(false, "TC가 있는 규칙은 1039개입니다.", "E4")).isEqualTo("AV-03");
        assertThat(rule(false, "API 12개와 SQL 1,234개가 영향을 받습니다.", "E1")).isEqualTo("AV-03");
        assertThat(rule(false, "A_002_CASE_01은 2순위이고 위험도는 M입니다.", "E5")).isEqualTo("KEPT");
        assertThat(rule(false, "A_002_CASE_01은 2건입니다.", "E5")).isEqualTo("AV-03");
        assertThat(rule(false, "POST /api/v1/orders/{id}는 영향을 받을 수 있습니다.", "E2")).isEqualTo("AV-04");
        assertThat(rule(false, "TC가 없는 업무 규칙·코드값이 없습니다. 규칙 1044개를 봤습니다.", "E4")).isNotEqualTo("KEPT");
        assertThat(rule(false, "OrderMapper.find API는 후보입니다.", "E3")).isEqualTo("AV-03");
        assertThat(rule(false, "POST /api/v1/orders/{id} 흐름에도 영향을 받습니다.", "E2")).isEqualTo("AV-04");
        assertThat(rule(false, "POST /api/v1/orders/{id} API가 이 값을 읽습니다.", "E2")).isEqualTo("AV-03");
        assertThat(rule(false, "A_002_CASE_01은 오류를 일으킵니다.", "E5")).isEqualTo("AV-04");
        assertThat(rule(false, "TC가 없는 규칙은 1039개이며 나머지 규칙은 문제가 없습니다.", "E4")).isEqualTo("AV-06");
        assertThat(rule(false, "특정 API가 영향을 받습니다.", "E2")).isEqualTo("AV-02");
        assertThat(rule(false, "영향받는 API가 있습니다.", "E1")).isEqualTo("AV-02");
    }

    @Test
    void leavesOutAnotherGradeAndMoreCertaintyThanThereIs() {
        assertThat(rule(false, "POST /api/v1/orders/{id}의 영향 등급은 B입니다.", "E2")).isEqualTo("AV-04");
        assertThat(rule(false, "POST /api/v1/orders/{id}의 신뢰도는 낮습니다.", "E2")).isEqualTo("AV-04");
        assertThat(rule(false, "OrderMapper.find가 확실히 영향을 받습니다.", "E3")).isEqualTo("AV-04");
    }

    @Test
    void saysThereIsNothingOnlyWhenTheConclusionDoes() {
        assertThat(rule(false, "화면은 0개로 영향이 없습니다.", "E1")).isEqualTo("AV-06");
        assertThat(rule(false, "SQL 12개 변경은 안전하다.", "E1")).isEqualTo("AV-06");
        assertThat(rule(true, "화면 0개로 영향이 없습니다.", "E1")).isEqualTo("KEPT");
    }

    @Test
    void targetMustStandInTheQuestion() {
        assertThat(AskQuestions.target("OrderService.cancel 고치면?", "OrderService.cancel")).isEqualTo("OrderService.cancel");
        assertThat(AskQuestions.target("OrderService.cancel 고치면?", "PaymentService.pay")).isEqualTo("OrderService.cancel");
        assertThat(AskQuestions.target("주문 취소를 고치면 어디가 영향받아?", "OrderService.cancel")).isNull();
        assertThat(AskQuestions.target("TB_ORDER 테이블의 ORDER_ST 컬럼을 지우면?", "ORDER_ST")).isEqualTo("TB_ORDER.ORDER_ST");
        assertThat(AskQuestions.target("GET /api/orders/{id}를 쓰는 화면은?", "/api/orders/{id}")).isEqualTo("GET /api/orders/{id}");
        assertThat(AskQuestions.target("이번 변경으로 다시 실행할 TC는?", "")).isNull();
    }

    @Test
    void theTargetFoundDecidesWhichChangeIsAskedAbout() {
        assertThat(AskQuestions.CQ_01.forTarget("DbColumn")).isEqualTo(AskQuestions.CQ_02);
        assertThat(AskQuestions.CQ_02.forTarget("DbTable")).isEqualTo(AskQuestions.CQ_03);
        assertThat(AskQuestions.CQ_05.forTarget("EntryPoint")).isEqualTo(AskQuestions.CQ_05);
    }

    @Test
    void namesAnEntityInFull() {
        assertThat(OntologyAskService.names("EntryPoint", "GET /api/a", "GET /api/a  AController.a", "/api/a")).isTrue();
        assertThat(OntologyAskService.names("EntryPoint", "GET /api/a/b", "x", "/api/a")).isFalse();
        assertThat(OntologyAskService.names("DbColumn", "OWN.TB_A.COL", "TB_A.COL", "TB_A.COL")).isTrue();
        assertThat(OntologyAskService.names("DbColumn", "OWN.TB_A.COL", "TB_A.COL2", "COL")).isFalse();
        assertThat(OntologyAskService.names("DbTable", "OWN.TB_AB", "TB_AB", "TB_A")).isFalse();
        assertThat(OntologyAskService.names("Method", "com.x.AService#run(int)", "AService.run(int)", "AService.run")).isTrue();
        assertThat(OntologyAskService.names("Method", "com.x.AService#runAll()", "AService.runAll()", "AService.run")).isFalse();
    }

    @Test
    void onlyAnEngineInsideIsUsed() {
        AnalyzerProperties.Ai ai = new AnalyzerProperties.Ai();
        assertThat(OntologyAskService.unavailable(ai)).contains("꺼져");
        ai.setEnabled(true);
        assertThat(OntologyAskService.unavailable(ai)).isNull();
        assertThat(OntologyAskService.unavailable(ai.forClaude())).contains("내부 AI만");
        ai.setBaseUrl("http://ai.example.com");
        assertThat(OntologyAskService.unavailable(ai)).contains("allowed-hosts");
        ai.setAllowedHosts(List.of());
        assertThat(OntologyAskService.unavailable(ai)).contains("허용한");
    }

    @Test
    void factsKeepWhatCouldNotBeToldAndHideValues() {
        Map<String, Object> r = OntologyQueryService.row("target", Map.of("name", "A.b"), "answer", "판단 불가", "incomplete", true, "apis", List.of(), "screens", List.of(), "menus", List.of(), "tests", List.of(),
                "gaps", List.of(Map.of("type", "SQL_DYNAMIC", "on", "x", "reason", "담당 hong@corp.co.kr"), Map.of("type", "CALL_UNRESOLVED", "on", "y", "reason", "z")));
        AnswerFacts a = AnswerFacts.of(AskQuestions.CQ_01, r);
        assertThat(a.negative()).isFalse();
        assertThat(a.unknownTotal()).isEqualTo(2);
        assertThat(a.unknowns()).hasSize(2);
        assertThat(String.valueOf(a.unknowns())).doesNotContain("hong@corp.co.kr");
        assertThat(a.notes()).isNotEmpty();
        AnswerFacts d = AnswerFacts.of(AskQuestions.CQ_11, OntologyQueryService.row("target", Map.of("name", "TC1"), "answer", "있음", "tables", List.of(), "gaps", List.of(), "prep",
                Map.of("values", List.of(OntologyQueryService.row("name", "USER_ID", "source", "PICKED", "value", "secret77")))));
        assertThat(String.valueOf(d.facts())).contains("USER_ID").doesNotContain("secret77");
    }
}
