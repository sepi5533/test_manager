package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.ai.TestGenAi;
import com.testmanager.analyzer.testgen.ai.TestGenPrompts;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.data.ParamSchemaBuilder;
import com.testmanager.analyzer.testgen.data.PiiGuard;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.gen.TestGenEngine;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;
import com.testmanager.analyzer.testgen.sql.VerifySqlSynthesizer;

/** Rule-mode generation of the fixture flows (step4 7–9장, 21.1 CaseCandidateDeriverTest). */
class TestGenEngineTest {

    static TestGenAi ruleAi(AnalyzerProperties p) {
        return new TestGenAi(p, TestGenPrompts.load(p.getTestgen().getPromptVersion()), null, memStore());
    }

    static TestGenAi.Store memStore() {
        Map<String, String> cache = new HashMap<>();
        return new TestGenAi.Store() {
            @Override
            public String findCache(String key) {
                return cache.get(key);
            }

            @Override
            public void putCache(String key, TestGenPrompts.Pass pass, String promptVer, String model, String json) {
                cache.put(key, json);
            }

            @Override
            public void log(Map<String, Object> row) {
            }
        };
    }

    static TestGenEngine.Result generate(TestGenFacts f, TestGenAi ai) {
        AnalyzerProperties p = new AnalyzerProperties();
        TestGenEngine.Options o = new TestGenEngine.Options(8, VerifySqlSynthesizer.auditPatterns(p.getTestgen().getAuditColumns()), 100,
                null, null, null);
        BizCodeResolver.Decision biz = BizCodeResolver.resolve(new BizCodeResolver.Target(f.getHeader().getFlowKey(), f.getUrlPath(),
                f.getEntryClassFqn(), f.menuPath(), null), List.of());
        return TestGenEngine.generate(f, biz, "tester", o, ai, PiiGuard.standard(), DmlStructureParser.standard());
    }

    /** Assigns IDs as the service does. */
    static void assignIds(Spec.Scenario s) {
        s.setScenarioNo(1);
        s.setScenarioId(IdAllocator.scenarioId(s.getBizCode(), 1));
        int n = 1;
        for (Spec.Case c : s.getCases()) {
            c.setTcNo(n);
            c.setTcId(IdAllocator.tcId(s.getBizCode(), s.getScenarioId(), n++));
        }
    }

    @Test
    void branchHintsFindThresholdValidatorAndExternal() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        ParamSchema s = ParamSchemaBuilder.build(f, List.of());
        List<BranchHint> hints = BranchHintExtractor.extract(f, s);
        assertThat(hints).anyMatch(h -> "THRESHOLD".equals(h.kind()) && "amount".equals(h.path()) && ">".equals(h.op())
                && "100000000".equals(h.value()));
        assertThat(hints).anyMatch(h -> "VALIDATOR".equals(h.kind()) && h.stepSeq() == 3);
        assertThat(hints).anyMatch(h -> "EXTERNAL".equals(h.kind()) && h.stepSeq() == 6);
        // local variable comparisons are not input branches
        assertThat(hints).noneMatch(h -> "CODE".equals(h.kind()));
    }

    @Test
    void dynamicSqlTestsBecomeAlternates() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        String key = "com.example.vacct.mapper.VirtualAccountMapper.insertAccount";
        TestGenFacts.Sql sql = f.getSqls().get(key);
        f.getSqls().put(key, new TestGenFacts.Sql(key, "INSERT", sql.staticSql(), true, false,
                "[{\"tag\":\"if\",\"test\":\"courtCode == 'SEOUL'\",\"line\":3},{\"tag\":\"if\",\"test\":\"courtCode == 'BUSAN'\",\"line\":5}]"));
        ParamSchema s = ParamSchemaBuilder.build(f, List.of());
        List<BranchHint> hints = BranchHintExtractor.extract(f, s);
        List<Candidate> c = CaseCandidateDeriver.derive(f, s, hints, "가상계좌 발급", List.of(5, 6), 8);
        assertThat(c.get(0).type()).isEqualTo("NORMAL");
        assertThat(c.get(0).overrides()).containsEntry("courtCode", "SEOUL");
        assertThat(c).anyMatch(x -> "ALTERNATE".equals(x.type()) && "A:courtCode=BUSAN".equals(x.tcKey()));
    }

    @Test
    void candidatesFollowPriorityAndCap() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        ParamSchema s = ParamSchemaBuilder.build(f, List.of());
        List<BranchHint> hints = BranchHintExtractor.extract(f, s);
        List<Candidate> c = CaseCandidateDeriver.derive(f, s, hints, "가상계좌 발급", List.of(5, 6), 8);
        assertThat(c).extracting(Candidate::tcKey).startsWith("N", "E:courtCode:REQUIRED", "E:amount:REQUIRED", "E:amount:RANGE");
        assertThat(c).extracting(Candidate::tcKey).contains("X:" + String.format("%064d", 6).substring(0, 12) + ":EXT_FAIL",
                "X:" + String.format("%064d", 3).substring(0, 12) + ":VALIDATION", "B:amount:MAX");
        Candidate range = c.stream().filter(x -> x.tcKey().equals("E:amount:RANGE")).findFirst().orElseThrow();
        assertThat(range.overrides()).containsEntry("amount", 100000001L);
        Candidate edge = c.stream().filter(x -> x.tcKey().equals("B:amount:MAX")).findFirst().orElseThrow();
        assertThat(edge.overrides()).containsEntry("amount", 100000000L);
        assertThat(CaseCandidateDeriver.derive(f, s, hints, "x", List.of(5), 3)).hasSize(3);
        // every id cited
        c.forEach(x -> assertThat(x.evidence()).contains(x.id()));
    }

    @Test
    void vacctRuleModeProducesApiCasesWithVerifySql() {
        AnalyzerProperties p = new AnalyzerProperties();
        TestGenEngine.Result r = generate(TestGenFixtures.vacctIssue(), ruleAi(p));
        Spec.Scenario s = r.scenario();
        assertThat(s.getBizCode()).isEqualTo("VACCT");
        assertThat(s.getScenarioName()).isEqualTo("가상계좌 발급");
        assertThat(String.valueOf(s.getHeader().get("coreTables"))).contains("TB_VACCT");
        assertThat(s.getHeader()).containsKeys("riskLevel", "precondition", "testType");
        Spec.Case dup = s.getCases().stream().filter(c -> c.getTcKey().endsWith(":DUPLICATE")).findFirst().orElseThrow();
        assertThat(dup.getHeader()).containsEntry("testCategory", "DUPLICATE");
        assertThat(dup.getExpectedKind()).isEqualTo("REFLECTED");
        Spec.Case normal = s.getCases().get(0);
        assertThat(normal.getTcType()).isEqualTo("NORMAL");
        assertThat(normal.getExecChannel()).isEqualTo("API");
        assertThat(normal.getPriority()).isEqualTo("H");
        assertThat(normal.getSteps()).extracting(Spec.Step::getActionKind).containsExactly("API_CALL", "VERIFY_DB", "VERIFY_EXT");
        Spec.Step call = normal.getSteps().get(0);
        assertThat(call.getInput()).containsKeys("courtCode", "amount");
        assertThat(call.getTarget()).containsEntry("method", "POST").containsEntry("url", "/api/v1/vacct/issue");
        Spec.Query q = normal.getSteps().get(1).getQueries().get(0);
        assertThat(q.getTargetTable()).isEqualTo("TB_VACCT");
        assertThat(q.getVerifySql()).startsWith("SELECT ACCT_NO, COURT_CODE, AMOUNT, STAT_CD").contains("WHERE ACCT_NO = :acctNo")
                .contains("FETCH FIRST 100 ROWS ONLY");
        assertThat(q.getGuardStatus()).isEqualTo("OK");
        assertThat(q.getBind()).containsKey("acctNo");
        assertThat(normal.getSteps().get(2).getQueries().get(0).getVerifyKind()).isEqualTo("EXT_IF");

        Spec.Case missing = s.getCases().stream().filter(c -> "E:courtCode:REQUIRED".equals(c.getTcKey())).findFirst().orElseThrow();
        assertThat(missing.getPriority()).isEqualTo("H"); // risk H (amount column) raises exception priority;
        assertThat(missing.getExpectedKind()).isEqualTo("NOT_REFLECTED");
        assertThat(missing.getSteps().get(0).getInput()).doesNotContainKey("courtCode");
        Spec.Query nq = missing.getSteps().get(1).getQueries().get(0);
        assertThat(nq.getVerifySql()).startsWith("SELECT COUNT(*) AS CNT");
        // the exception case does not verify the court notification (not reached)
        assertThat(missing.getSteps()).extracting(Spec.Step::getActionKind).doesNotContain("VERIFY_EXT");
        Spec.Case ext = s.getCases().stream().filter(c -> c.getTcKey().endsWith(":EXT_FAIL")).findFirst().orElseThrow();
        assertThat(ext.getSteps()).extracting(Spec.Step::getActionKind).contains("VERIFY_EXT");
        assertThat(r.stats()).containsEntry("sqlRule", 1).containsEntry("sqlMissing", 0);

        assignIds(s);
        SpecValidator.Report v = SpecValidator.validate(s);
        assertThat(v.errors()).isEmpty();
        assertThat(v.warnings()).extracting(SpecValidator.Finding::code).contains("W1", "W5");
        assertThat(normal.getTcId()).isEqualTo("VACCT_VACCT_001_CASE_01");
    }

    @Test
    void cosyRuleModeProducesUiStepsAndWarnsAboutMissingSql() {
        AnalyzerProperties p = new AnalyzerProperties();
        TestGenEngine.Result r = generate(TestGenFixtures.cosyRestde(), ruleAi(p));
        Spec.Scenario s = r.scenario();
        assertThat(s.getBizCode()).isEqualTo("RESTDE");
        Spec.Case normal = s.getCases().get(0);
        assertThat(normal.getExecChannel()).isEqualTo("UI");
        assertThat(normal.getMenuId()).isEqualTo("M0301");
        assertThat(normal.getSteps()).extracting(Spec.Step::getActionKind)
                .containsExactly("OPEN_MENU", "UI_INPUT", "UI_ACTION", "VERIFY_UI", "VERIFY_DB");
        Spec.Step input = normal.getSteps().get(1);
        assertThat(input.getUiBinding()).containsKeys("restdeDe", "restdeNm", "restdeSeCode");
        assertThat(((Map<?, ?>) input.getUiBinding().get("restdeDe")).get("locator")).isEqualTo("#restdeDe");
        assertThat(normal.getSteps().get(2).getTarget()).containsEntry("locator", "#btnSave").containsEntry("waitForResponse",
                "POST /restde/save.do");
        assertThat(normal.getSteps().get(4).getQueries()).isEmpty();
        assertThat(s.getCases()).anyMatch(c -> "E:restdeDe:REQUIRED".equals(c.getTcKey()));
        assertThat(s.getCases()).anyMatch(c -> "B:restdeNm:MAX".equals(c.getTcKey()));
        assertThat(r.warnings()).anyMatch(w -> w.startsWith("W2:"));
        assignIds(s);
        SpecValidator.Report v = SpecValidator.validate(s);
        assertThat(v.errors()).isEmpty();
        assertThat(v.warnings()).extracting(SpecValidator.Finding::code).contains("W2");
    }

    @Test
    void screenLinkEvidenceGivesUiStepsWithoutApiCallRecord() {
        TestGenFacts f = TestGenFixtures.cosyRestde();
        f.getUiCalls().clear();
        f.getMenus().clear();
        f.setScreenLink("LINKED");
        List<Map<String, Object>> ev = List.of(
                Map.of("status", "LINKED", "file", "WEB-INF/jsp/egov/restde/RestdeRegist.jsp", "line", 31, "function", "fn_save",
                        "trigger", "RestdeRegist.jsp [common.btn.save] 버튼", "chain", "RestdeRegist.jsp [common.btn.save] 버튼 → fn_save()"));
        f.setScreenEvidence(com.testmanager.analyzer.testgen.fact.FactCollector.screenEvidence(9L, "RestdeRegist.jsp [common.btn.save] 버튼 → fn_save()",
                "WEB-INF/jsp/egov/restde/RestdeRegist.jsp", ev, "M0301", "기준정보 > 휴일관리",
                file -> Map.of("screenKey", "JSP:egov/restde/RestdeRegist"), code -> "common.btn.save".equals(code) ? "저장" : null));
        Spec.Case normal = generate(f, ruleAi(new AnalyzerProperties())).scenario().getCases().get(0);
        assertThat(normal.getExecChannel()).isEqualTo("UI");
        assertThat(normal.getMenuId()).isEqualTo("M0301");
        // Map parameter without screen bindings: no input schema, so no UI_INPUT step
        assertThat(normal.getSteps()).extracting(Spec.Step::getActionKind)
                .containsExactly("OPEN_MENU", "UI_ACTION", "VERIFY_UI", "VERIFY_DB");
        assertThat(normal.getSteps().get(0).getActionDesc()).isEqualTo("기준정보 > 휴일관리 메뉴 진입 → RestdeRegist 화면");
        Spec.Step action = normal.getSteps().get(1);
        assertThat(action.getActionDesc()).isEqualTo("'저장' 버튼 클릭");
        assertThat(action.getScreenKey()).isEqualTo("JSP:egov/restde/RestdeRegist");
        assertThat(action.getTarget()).containsEntry("text", "저장").containsEntry("messageCode", "common.btn.save")
                .containsEntry("chain", "RestdeRegist.jsp [저장] 버튼 → fn_save()").containsEntry("waitForResponse", "POST /restde/save.do")
                .containsEntry("evidence", "WEB-INF/jsp/egov/restde/RestdeRegist.jsp:31");
    }

    @Test
    void menuTriggerAndRowClickEvidence() {
        List<Map<String, Object>> menu = List.of(
                Map.of("status", "LINKED", "trigger", "메뉴: 투자상품거래관리 > 신고 대상자 관리"));
        TestGenFacts.ScreenEvidence m = com.testmanager.analyzer.testgen.fact.FactCollector.screenEvidence(9L, "메뉴: 투자상품거래관리 > 신고 대상자 관리",
                null, menu, null, null, file -> null, code -> null);
        assertThat(m.menuTrigger()).isTrue();
        assertThat(m.menuPath()).isEqualTo("투자상품거래관리 > 신고 대상자 관리");
        assertThat(com.testmanager.analyzer.testgen.gen.StepPlanner.evidenceAction(m, true)).isEqualTo("메뉴 진입 시 조회 요청");
        List<Map<String, Object>> row = List.of(Map.of("status", "LINKED", "file", "WEB-INF/jsp/a/AList.jsp", "line", 118,
                "function", "fn_view", "trigger", "AList.jsp <tr>", "chain", "AList.jsp <tr> → fn_view()"));
        TestGenFacts.ScreenEvidence r = com.testmanager.analyzer.testgen.fact.FactCollector.screenEvidence(9L, "AList.jsp <tr> → fn_view()",
                "WEB-INF/jsp/a/AList.jsp", row, null, null, file -> null, code -> null);
        assertThat(r.element()).isEqualTo("tr");
        assertThat(r.screenTitle()).isEqualTo("AList");
        assertThat(com.testmanager.analyzer.testgen.gen.StepPlanner.evidenceAction(r, true)).isEqualTo("목록 행 클릭");
    }

    /** cpms 신고 대상자 삭제: [사용중지] is on the view (list row → view.do) and on the modify screen only the view opens. */
    @Test
    void triggerScreenNearestToTheMenuIsPicked() {
        String list = "WEB-INF/jsp/a/AList.jsp", view = "WEB-INF/jsp/a/AView.jsp", modify = "WEB-INF/jsp/a/AModify.jsp";
        Map<String, List<Map<String, Object>>> nav = new java.util.LinkedHashMap<>();
        nav.put("/a/list.do", List.of(Map.of("status", "LINKED", "trigger", "메뉴: 업무 > 목록"),
                Map.of("status", "LINKED", "file", view, "trigger", "AView.jsp [목록] 버튼")));
        nav.put("/a/view.do", List.of(Map.of("status", "LINKED", "file", list, "trigger", "AList.jsp <tr>")));
        nav.put("/a/modify.do", List.of(Map.of("status", "LINKED", "file", view, "trigger", "AView.jsp [수정] 버튼")));
        assertThat(com.testmanager.analyzer.testgen.fact.FactCollector.navDepth(list, nav)).isZero();
        assertThat(com.testmanager.analyzer.testgen.fact.FactCollector.navDepth(view, nav)).isEqualTo(1);
        assertThat(com.testmanager.analyzer.testgen.fact.FactCollector.navDepth(modify, nav)).isEqualTo(2);

        List<Map<String, Object>> delete = List.of(
                Map.of("status", "LINKED", "file", modify, "line", 34, "trigger", "AModify.jsp [삭제] 버튼"),
                Map.of("status", "LINKED", "file", view, "line", 77, "trigger", "AView.jsp [삭제] 버튼"));
        TestGenFacts.ScreenEvidence e = com.testmanager.analyzer.testgen.fact.FactCollector.screenEvidence(9L, "AModify.jsp [삭제] 버튼",
                modify, delete, null, null, file -> null, code -> null,
                file -> com.testmanager.analyzer.testgen.fact.FactCollector.navDepth(file, nav));
        assertThat(e.screenFile()).isEqualTo(view);
        assertThat(e.line()).isEqualTo(77);
        // without navigation the first screen stays the trigger
        assertThat(com.testmanager.analyzer.testgen.fact.FactCollector.screenEvidence(9L, "AModify.jsp [삭제] 버튼",
                modify, delete, null, null, file -> null, code -> null).screenFile()).isEqualTo(modify);
    }

    /** A request about one record: its own screen is opened, a button nobody found is not replaced by the search button. */
    @Test
    void recordRequestsOpenTheDetailScreenOrStopAtAnUnknownButton() {
        TestGenFacts f = approval("/api/v1/approvals/{id}/display", "LOAD");
        TestGenEngine.Result r = generate(f, ruleAi(new AnalyzerProperties()));
        Spec.Step act = step(r, "UI_ACTION");
        assertThat(act.getTarget()).containsEntry("openRoute", "/approvals/{id}").containsKey("waitForResponse").doesNotContainKey("text");
        assertThat(step(r, "OPEN_MENU").getTarget()).doesNotContainKey("openRoute");
        assertThat(r.scenario().getCases()).noneMatch(c -> "E:id:REQUIRED".equals(c.getTcKey()));

        f = approval("/api/v1/approvals/{id}/process", "CUSTOM");
        r = generate(f, ruleAi(new AnalyzerProperties()));
        assertThat(step(r, "OPEN_MENU").getTarget()).containsEntry("openRoute", "/approvals/{id}");
        assertThat(step(r, "UI_ACTION").getTarget()).containsEntry("unknownTrigger", true).doesNotContainKeys("text", "openRoute");

        f = approval("/api/v1/approvals/inbox", "LOAD");
        r = generate(f, ruleAi(new AnalyzerProperties()));
        assertThat(step(r, "UI_ACTION").getTarget()).containsEntry("text", "검색");
    }

    private static Spec.Step step(TestGenEngine.Result r, String kind) {
        return r.scenario().getCases().get(0).getSteps().stream().filter(s -> kind.equals(s.getActionKind())).findFirst().orElseThrow();
    }

    private static TestGenFacts approval(String url, String event) {
        TestGenFacts f = TestGenFixtures.cosyRestde();
        f.setUrlPath(url);
        f.getHeader().setUrlPath(url);
        f.getParams().clear();
        if (url.contains("{id}")) {
            f.getParams().add(new TestGenFacts.Param(1, "id", "String", "java.lang.String", "PATH", null, true, List.of()));
        }
        f.getUiCalls().clear();
        f.getUiCalls().add(new TestGenFacts.UiCall(1L, 5L, "ApprovalsPage", "결재", "POST", url.replace("{id}", "{*}"), null, List.of(), null,
                null, Map.of(), event, List.of("/approvals/:id?")));
        return f;
    }

    @Test
    void validatorFindsErrors() {
        AnalyzerProperties p = new AnalyzerProperties();
        Spec.Scenario s = generate(TestGenFixtures.vacctIssue(), ruleAi(p)).scenario();
        assignIds(s);
        Spec.Case normal = s.getCases().get(0);
        normal.getSteps().get(0).getInput().remove("courtCode");                       // E3
        normal.getSteps().get(1).getQueries().get(0).setGuardStatus("REJECTED");       // E4
        normal.getSteps().get(1).getQueries().get(0).getBind().clear();                // E4 undefined bind
        s.getCases().get(1).setTcId("BAD");                                           // E2
        normal.setExecChannel("UI");                                                  // E5
        List<String> codes = new ArrayList<>();
        SpecValidator.validate(s).errors().forEach(e -> codes.add(e.code()));
        assertThat(codes).contains("E2", "E3", "E4", "E5");
        s.getCases().forEach(c -> c.setTcType("EXCEPTION"));
        assertThat(SpecValidator.validate(s).errors()).extracting(SpecValidator.Finding::code).contains("E1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void columnMetaMakesWrittenColumnsRequiredAndBounded() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        f.getColumnMeta().put("TB_VACCT", List.of(
                new TestGenFacts.ColumnMeta("TB_VACCT", "ACCT_NO", "VARCHAR2", 20, false, 1),
                new TestGenFacts.ColumnMeta("TB_VACCT", "COURT_CODE", "VARCHAR2", 5, true, null),
                new TestGenFacts.ColumnMeta("TB_VACCT", "AMOUNT", "NUMBER", 15, false, null),
                new TestGenFacts.ColumnMeta("TB_VACCT", "STAT_CD", "CHAR", 2, false, null)));
        TestGenEngine.Result r = generate(f, ruleAi(new AnalyzerProperties()));
        Spec.Scenario s = r.scenario();
        assertThat(s.getCases()).extracting(Spec.Case::getTcKey).contains("E:acctNo:REQUIRED");
        Map<String, Object> rules = (Map<String, Object>) s.getOrigin().get("caseRules");
        assertThat(rules).containsEntry("baseMaxCases", 8).containsEntry("risk", "H").containsEntry("maxCases", 12);
        List<Map<String, Object>> rows = (List<Map<String, Object>>) rules.get("rows");
        assertThat(rows).extracting(m -> m.get("rule")).containsExactly("NORMAL", "ALTERNATE", "REQUIRED", "INPUT_RULE", "PROCESS", "INTEGRITY", "BOUNDARY");
        Map<String, Object> req = rows.get(2);
        assertThat((String) req.get("detail")).contains("NOT NULL 컬럼 +1");
        Map<String, Object> sql = (Map<String, Object>) rules.get("sqlConstraints");
        assertThat((List<String>) sql.get("tablesWithMeta")).containsExactly("TB_VACCT");
        assertThat((Map<String, List<String>>) sql.get("reasons")).containsKey("acctNo");
        assertThat((int) rules.get("possible")).isGreaterThanOrEqualTo((int) rules.get("made"));
        // the court code got the column length: a second boundary candidate; risk H raises the cap 8 → 12
        assertThat((int) rows.get(6).get("possible")).isGreaterThanOrEqualTo(2);
        assertThat((int) rules.get("made")).isLessThanOrEqualTo(12);
    }

    @Test
    @SuppressWarnings("unchecked")
    void screenInputsAreInferredFromBackendParametersAndColumnComments() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        TestGenFacts.Param p = f.getParams().get(0);
        f.getParams().set(0, new TestGenFacts.Param(p.seq(), p.name(), p.type(), p.typeFqn(), "MODEL", null, false, p.annotations()));
        f.getColumnMeta().put("TB_VACCT", List.of(
                new TestGenFacts.ColumnMeta("TB_VACCT", "ACCT_NO", "VARCHAR2", 20, false, 1, "계좌번호"),
                new TestGenFacts.ColumnMeta("TB_VACCT", "COURT_CODE", "VARCHAR2", 5, true, null, "법원코드")));
        f.setScreenLink("LINKED");
        f.setScreenEvidence(new TestGenFacts.ScreenEvidence(9L, "VacctRegist.jsp [발급] 버튼", "WEB-INF/jsp/vacct/VacctRegist.jsp", 20,
                "JSP:vacct/VacctRegist", null, "발급", null, null, null, "M01", "가상계좌 > 발급", false));
        Spec.Case normal = generate(f, ruleAi(new AnalyzerProperties())).scenario().getCases().get(0);
        assertThat(normal.getExecChannel()).isEqualTo("UI");
        Spec.Step input = normal.getSteps().stream().filter(st -> "UI_INPUT".equals(st.getActionKind())).findFirst().orElseThrow();
        Map<String, Object> acct = (Map<String, Object>) input.getUiBinding().get("acctNo");
        assertThat(acct).containsEntry("locator", "[name='acctNo']").containsEntry("label", "계좌번호")
                .containsEntry("source", "BACKEND_INFER").containsEntry("screenKey", "JSP:vacct/VacctRegist");
        assertThat((List<String>) acct.get("candidates")).contains("#acctNo");
        assertThat(input.getUiBinding()).containsKeys("courtCode", "amount");
        assertThat(((Map<String, Object>) input.getParamSchema().get("properties")).get("acctNo")).isInstanceOf(Map.class)
                .extracting(m -> ((Map<String, Object>) m).get("title")).isEqualTo("계좌번호");
    }

    @Test
    @SuppressWarnings("unchecked")
    void whereKeysOfUpdateAreRequired() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        String key = "com.example.vacct.mapper.VirtualAccountMapper.insertAccount";
        f.getSqls().put(key, new TestGenFacts.Sql(key, "UPDATE", "UPDATE TB_VACCT SET STAT_CD = '09', COURT_CODE = #{courtCode} WHERE ACCT_NO = #{acctNo}",
                false, false, null));
        f.getSteps().set(4, TestGenFixtures.step(5, 2, 5L, "com.example.vacct.mapper.VirtualAccountMapper", "insertAccount", "MAPPER", null, key,
                "UPDATE", List.of("TB_VACCT"), "가상계좌 변경", true));
        TestGenEngine.Result r = generate(f, ruleAi(new AnalyzerProperties()));
        Spec.Scenario s = r.scenario();
        assertThat(s.getCases()).extracting(Spec.Case::getTcKey).contains("E:acctNo:REQUIRED");
        Map<String, Object> rules = (Map<String, Object>) s.getOrigin().get("caseRules");
        Map<String, Object> sql = (Map<String, Object>) rules.get("sqlConstraints");
        assertThat((Map<String, List<String>>) sql.get("reasons")).containsKey("acctNo");
        assertThat(((Map<String, List<String>>) sql.get("reasons")).get("acctNo").get(0)).startsWith("SQL_KEY TB_VACCT.ACCT_NO");
        assertThat((List<String>) sql.get("tablesWithoutMeta")).containsExactly("TB_VACCT");
        assertThat((String) ((List<Map<String, Object>>) rules.get("rows")).get(2).get("detail")).contains("변경 SQL 조건 키 +1");
    }
}
