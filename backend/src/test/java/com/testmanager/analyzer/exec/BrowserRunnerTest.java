package com.testmanager.analyzer.exec;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.engine.EnvRuntime;
import com.testmanager.analyzer.exec.engine.ExecAi;
import com.testmanager.analyzer.exec.engine.TcRunner;
import com.testmanager.analyzer.exec.engine.UiDriver;
import com.testmanager.analyzer.exec.engine.UiJudge;

/** Phase 4: UI steps of an AUTO run go to a browser (fake driver here); VERIFY_UI is judged by rule (step5 12.1). */
class BrowserRunnerTest {

    /** Scripted browser: records every call, answers the click with the given dialogs / response. */
    static class FakeDriver implements UiDriver {
        final List<String> calls = new ArrayList<>();
        final List<Map<String, Object>> filled = new ArrayList<>();
        final List<Map<String, Object>> clickDialogs;
        final Map<String, Object> clickResponse;
        boolean closed;

        FakeDriver(List<Map<String, Object>> clickDialogs, Map<String, Object> clickResponse) {
            this.clickDialogs = clickDialogs;
            this.clickResponse = clickResponse;
        }

        @Override
        public Map<String, Object> gotoUrl(int seq, String url) {
            calls.add("goto " + url);
            return new LinkedHashMap<>(Map.of("ok", true, "status", 200, "url", "http://t" + url, "title", "화면", "screenshot", "s.png"));
        }

        @Override
        public Map<String, Object> openAndWait(int seq, String url, String waitMethod, String waitUrl) {
            calls.add("open " + url + " wait " + waitMethod + " " + waitUrl);
            Map<String, Object> r = gotoUrl(seq, url);
            calls.remove(calls.size() - 1);
            if (clickResponse != null) {
                r.put("response", clickResponse);
            }
            return r;
        }

        @Override
        public Map<String, Object> postForm(int seq, String url, Map<String, String> form) {
            calls.add("post " + url + " " + new java.util.TreeMap<>(form));
            return new LinkedHashMap<>(Map.of("ok", true, "status", 200, "url", "http://t" + url, "title", "화면", "screenshot", "s.png"));
        }

        @Override
        public Map<String, Object> fill(int seq, List<Map<String, Object>> fields) throws UiDriver.UiFailure {
            calls.add("fill " + fields.size());
            filled.addAll(fields);
            List<Map<String, Object>> rs = new ArrayList<>();
            fields.forEach(f -> rs.add(Map.of("key", f.get("key"), "ok", true, "locator", "#" + f.get("key"))));
            return new LinkedHashMap<>(Map.of("ok", true, "fields", rs));
        }

        @Override
        public Map<String, Object> click(int seq, String text, List<String> locators, String waitMethod, String waitUrl) {
            calls.add("click " + text + " wait " + waitMethod + " " + waitUrl);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("ok", true);
            r.put("locator", "text=" + text);
            r.put("dialogs", clickDialogs);
            r.put("messages", List.of());
            r.put("url", "http://t/after");
            if (clickResponse != null) {
                r.put("response", clickResponse);
            }
            return r;
        }

        @Override
        public Map<String, Object> observe(int seq) {
            calls.add("observe");
            return new LinkedHashMap<>(Map.of("ok", true, "dialogs", List.of(), "messages", List.of(), "url", "http://t/after"));
        }

        final List<List<Map<String, Object>>> researched = new ArrayList<>();

        @Override
        public Map<String, Object> research(int seq, List<Map<String, Object>> filters, List<String> find) {
            calls.add("research " + find);
            researched.add(filters);
            return new LinkedHashMap<>(Map.of("ok", true, "applied", List.of(Map.of("name", "srchDelAt", "value", "Y")), "searched", true,
                    "found", find, "screenshot", "ev/04_research.png"));
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    static class MemSink implements TcRunner.Sink {
        final List<Map<String, Object>> steps = new ArrayList<>();
        final List<String> evidence = new ArrayList<>();
        String verdict;

        @Override
        public void step(Map<String, Object> step) {
            Map<String, Object> m = new LinkedHashMap<>(step);
            m.put("stepSeq", step.get("seq"));
            m.put("actionKind", step.get("action"));
            steps.add(m);
        }

        @Override
        public void query(int stepSeq, Map<String, Object> query) {
        }

        @Override
        public void waiting(String stateJson) {
        }

        @Override
        public void finish(String status, String summary, Integer failStep, Map<String, Object> context, Map<String, Object> detail,
                           Map<String, Object> aiAnalysis) {
            verdict = status;
        }

        @Override
        public List<Map<String, Object>> recordedSteps() {
            return steps;
        }

        @Override
        public List<Map<String, Object>> recordedQueries() {
            return List.of();
        }

        @Override
        public Path evidenceDir() {
            return Path.of("ev");
        }

        @Override
        public void evidence(int stepSeq, String kind, String filePath) {
            evidence.add(stepSeq + ":" + kind);
        }

        Map<String, Object> step(int seq) {
            return steps.stream().filter(s -> ((Number) s.get("seq")).intValue() == seq).reduce((a, b) -> b).orElseThrow();
        }
    }

    static EnvRuntime env() {
        return new EnvRuntime(1, "test", "http://t", List.of("t"), "NONE", Map.of(), null, null, List.of(), Map.of(), 5, "NONE", null, null,
                null, null, 5, 50);
    }

    static Map<String, Object> spec(String expectedKind, String tcKey) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("tcId", "CPCL_CPCL_001_CASE_02");
        s.put("channel", "UI");
        s.put("expectedKind", expectedKind);
        s.put("tcKey", tcKey);
        s.put("steps", List.of(
                Map.of("seq", 1, "action", "OPEN_MENU", "desc", "메뉴 진입", "target", Map.of("menuId", "CNF_060401", "menuPath", "A > B")),
                Map.of("seq", 2, "action", "UI_INPUT", "desc", "입력", "input", Map.of("aplcntRm", "A-101", "sortSn", "1"),
                        "binding", Map.of("aplcntRm", Map.of("locator", "#aplcntRm"))),
                Map.of("seq", 3, "action", "UI_ACTION", "desc", "'사용중지' 버튼 클릭",
                        "target", Map.of("text", "사용중지", "waitForResponse", "POST /cpcl/sataplcnt/delete.do")),
                Map.of("seq", 4, "action", "VERIFY_UI", "desc", "오류 메시지 확인", "expected", "오류 메시지가 표시되고 처리되지 않음")));
        return s;
    }

    static TcRunner runner(Map<String, Object> spec, FakeDriver d, MemSink sink) {
        AnalyzerProperties p = new AnalyzerProperties();
        TcRunner r = new TcRunner(spec, "AUTO", env(), ExecAi.create(p, null, "OFF"), p.getExec(), Map.of(), sink, () -> false);
        return r.withUi((base, cookies, hosts, dir) -> d, Map.of("entryUrl", "/cpcl/sataplcnt/list.do", "screenUrl", "/cpcl/sataplcnt/modify.do"));
    }

    /** cpms 사용중지: the list hides stopped rows by default; the verify step searches again with srchDelAt = Y. */
    @Test
    void processedRowIsSearchedAgainWithTheStateTheActionWrote() {
        FakeDriver d = new FakeDriver(List.of(Map.of("type", "confirm", "message", "사용을 중지하시겠습니까?"),
                Map.of("type", "alert", "message", "정상적으로 삭제되었습니다.")),
                Map.of("status", 302, "url", "http://t/cpcl/sataplcnt/delete.do", "method", "POST"));
        MemSink sink = new MemSink();
        Map<String, Object> spec = spec("REFLECTED", "N:normal");
        List<Map<String, Object>> steps = new ArrayList<>((List<Map<String, Object>>) spec.get("steps"));
        steps.set(1, Map.of("seq", 2, "action", "UI_INPUT", "desc", "입력", "input", Map.of("aplcntUserId", "MIGREADU01")));
        steps.add(Map.of("seq", 5, "action", "VERIFY_DB", "desc", "DB", "queries", List.of(Map.of("querySeq", 1, "dmlType", "UPDATE",
                "sql", "SELECT DEL_AT FROM TB_CPCL_SAT_APLCNT WHERE APLCNT_USER_ID = :aplcntUserId",
                "binds", Map.of("aplcntUserId", Map.of("param", "aplcntUserId")),
                "expected", Map.of("columns", Map.of("DEL_AT", Map.of("eq", Map.of("literal", "Y")), "UPD_DT", Map.of("notNull", true)))))));
        spec.put("steps", steps);
        runner(spec, d, sink).run(null, 1);
        assertThat(d.calls).contains("research [MIGREADU01]");
        assertThat(d.researched.get(0)).containsExactly(Map.of("names", List.of("srchDelAt", "searchDelAt", "schDelAt"), "value", "Y"));
        assertThat(String.valueOf(sink.step(4).get("message"))).contains("처리 상태로 재조회(srchDelAt=Y)").contains("MIGREADU01 확인");
    }

    /** The browser runner gave up on the input step: the TC is BLOCK, not PASS on the menu entry alone. */
    @Test
    void blockedInputStepBlocksTheCaseInsteadOfPassingOnTheMenuEntry() {
        FakeDriver d = new FakeDriver(List.of(), null) {
            @Override
            public Map<String, Object> fill(int seq, List<Map<String, Object>> fields) throws UiDriver.UiFailure {
                throw new UiDriver.UiFailure("UI 러너 응답 없음(fill, 69초)");
            }
        };
        MemSink sink = new MemSink();
        TcRunner.Outcome o = runner(spec("REFLECTED", "N:normal"), d, sink).run(null, 1);
        assertThat(sink.step(1).get("status")).isEqualTo("PASS");
        assertThat(sink.step(2).get("status")).isEqualTo("BLOCK");
        assertThat(o.status()).isEqualTo("BLOCK");
    }

    @Test
    void requiredMissingCaseClearsTheFieldAndPassesOnTheScreenMessage() {
        FakeDriver d = new FakeDriver(List.of(Map.of("type", "confirm", "message", "사용중지 하시겠습니까?"),
                Map.of("type", "alert", "message", "통합 ID를 입력하세요")), null);
        MemSink sink = new MemSink();
        TcRunner.Outcome o = runner(spec("NOT_REFLECTED", "E:unityId:REQUIRED"), d, sink).run(null, 1);
        assertThat(d.calls.get(0)).isEqualTo("goto /cpcl/sataplcnt/list.do");
        // no query string in the address (eGov URL-pattern security answers 403 to one): the key goes in a POST form
        assertThat(d.calls.get(1)).startsWith("post /cpcl/sataplcnt/modify.do {").contains("sortSn=1").doesNotContain("?");
        assertThat(d.filled).anyMatch(f -> "unityId".equals(f.get("key")) && "".equals(f.get("value")));     // omission is real on the screen
        assertThat(d.filled).anyMatch(f -> "aplcntRm".equals(f.get("key")) && ((List<?>) f.get("locators")).get(0).equals("#aplcntRm"));
        assertThat(d.calls).anyMatch(c -> c.equals("click 사용중지 wait POST /cpcl/sataplcnt/delete.do"));
        assertThat(sink.step(3).get("status")).isEqualTo("FAIL");          // the request never left: the screen stopped it
        assertThat(sink.step(4).get("status")).isEqualTo("PASS");
        assertThat(String.valueOf(sink.step(4).get("message"))).contains("통합 ID를 입력하세요");
        assertThat(o.status()).isEqualTo("PASS");
        assertThat(sink.evidence).contains("1:SCREENSHOT");
        assertThat(d.closed).isTrue();
    }

    @Test
    void exceptionCaseProcessedNormallyFailsWithoutWaitingForAPerson() {
        FakeDriver d = new FakeDriver(List.of(), Map.of("status", 200, "url", "http://t/cpcl/sataplcnt/delete.do", "method", "POST"));
        MemSink sink = new MemSink();
        TcRunner.Outcome o = runner(spec("NOT_REFLECTED", "X:abc:AI"), d, sink).run(null, 1);
        assertThat(sink.step(3).get("status")).isEqualTo("PASS");
        assertThat(sink.step(4).get("status")).isEqualTo("FAIL");
        assertThat(String.valueOf(sink.step(4).get("message"))).contains("정상 응답");
        assertThat(o.status()).isEqualTo("FAIL");
        assertThat(d.filled).noneMatch(f -> "unityId".equals(f.get("key")));
    }

    private static Map<String, Object> approvalSpec(Map<String, Object> menuTarget, Map<String, Object> action, Object id) {
        Map<String, Object> s = new LinkedHashMap<>(spec("REFLECTED", "N"));
        s.put("steps", List.of(
                Map.of("seq", 1, "action", "OPEN_MENU", "desc", "메뉴 진입", "target", menuTarget),
                Map.of("seq", 2, "action", "UI_INPUT", "desc", "입력", "input", Map.of("id", id)),
                Map.of("seq", 3, "action", "UI_ACTION", "desc", "동작", "target", action),
                Map.of("seq", 4, "action", "VERIFY_UI", "desc", "확인")));
        return s;
    }

    private static TcRunner approvals(Map<String, Object> spec, FakeDriver d, MemSink sink) {
        return runner(spec, d, sink).withUi((base, cookies, hosts, dir) -> d, Map.of("entryUrl", "/approvals"));
    }

    @Test
    void detailRequestOpensTheRecordsOwnScreen() {
        FakeDriver d = new FakeDriver(List.of(), Map.of("status", 200, "url", "http://t/api/v1/approvals/A%201/display", "method", "POST"));
        MemSink sink = new MemSink();
        approvals(approvalSpec(Map.of("menuId", "COM_910101"),
                Map.of("openRoute", "/approvals/{id}", "waitForResponse", "POST /api/v1/approvals/{*}/display"), "A 1"), d, sink).run(null, 1);
        assertThat(d.calls).contains("goto /approvals", "open /approvals/A%201 wait POST /api/v1/approvals/A%201/display")
                .noneMatch(c -> c.startsWith("click") || c.startsWith("fill"));
        assertThat(sink.step(3).get("status")).isEqualTo("PASS");
        assertThat(String.valueOf(sink.step(3).get("message"))).contains("상세 화면 열기 /approvals/A%201").contains("HTTP 200");
    }

    @Test
    void detailWithoutTheRecordIdIsBlocked() {
        FakeDriver d = new FakeDriver(List.of(), null);
        MemSink sink = new MemSink();
        TcRunner.Outcome o = approvals(approvalSpec(Map.of("menuId", "COM_910101"),
                Map.of("openRoute", "/approvals/{id}", "waitForResponse", "GET /api/v1/approvals/{*}"), ""), d, sink).run(null, 1);
        assertThat(sink.step(3).get("status")).isEqualTo("BLOCK");
        assertThat(d.calls).noneMatch(c -> c.startsWith("open") || c.startsWith("click"));
        assertThat(o.status()).isEqualTo("BLOCK");
    }

    @Test
    void unknownButtonIsBlockedAndNothingIsClicked() {
        FakeDriver d = new FakeDriver(List.of(), null);
        MemSink sink = new MemSink();
        TcRunner.Outcome o = approvals(approvalSpec(Map.of("menuId", "COM_910101", "openRoute", "/approvals/{id}"),
                Map.of("unknownTrigger", true, "waitForResponse", "POST /api/v1/approvals/{*}/process"), "A1"), d, sink).run(null, 1);
        assertThat(d.calls).contains("goto /approvals", "goto /approvals/A1").noneMatch(c -> c.startsWith("click"));
        assertThat(sink.step(3).get("status")).isEqualTo("BLOCK");
        assertThat(String.valueOf(sink.step(3).get("message"))).contains("실행할 버튼을 찾지 못함");
        assertThat(o.status()).isEqualTo("BLOCK");
    }

    @Test
    void ruleJudgeReadsDialogsAndMessages() {
        Map<String, Object> ok = UiJudge.judge(Map.of("status", 200, "dialogs", List.of(Map.of("type", "alert", "message", "저장되었습니다."))),
                "REFLECTED", List.of());
        assertThat(ok).containsEntry("verdict", "PASS").containsEntry("confidence", "HIGH");
        Map<String, Object> quiet = UiJudge.judge(Map.of("status", 200), "REFLECTED", List.of());
        assertThat(quiet).containsEntry("verdict", "PASS").containsEntry("confidence", "MEDIUM");   // a person still looks
        Map<String, Object> err = UiJudge.judge(Map.of("status", 200, "messages", List.of("처리 중 문제가 발생")), "NOT_REFLECTED",
                List.of("문제가 발생"));
        assertThat(err).containsEntry("verdict", "PASS");                                           // environment pattern
        Map<String, Object> done = UiJudge.judge(Map.of("status", 200, "dialogs", List.of(Map.of("type", "alert", "message", "삭제되었습니다"))),
                "NOT_REFLECTED", List.of());
        assertThat(done).containsEntry("verdict", "FAIL");
        Map<String, Object> blocked = UiJudge.judge(Map.of("requestSent", false,
                "dialogs", List.of(Map.of("type", "alert", "message", "신고자를 선택해주세요"))), "REFLECTED", List.of());
        assertThat(blocked).containsEntry("verdict", "FAIL").containsEntry("confidence", "HIGH");   // a required input is missing
    }
}
