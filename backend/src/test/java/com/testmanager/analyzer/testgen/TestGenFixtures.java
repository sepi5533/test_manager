package com.testmanager.analyzer.testgen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.userflow.model.UfHeader;

/** In-memory facts of the two step-4 fixture flows (vacct issue: API channel, cosy restde: UI channel). */
public final class TestGenFixtures {

    private TestGenFixtures() {
    }

    static final String SERVICE_SNIPPET = """
            public IssueRes issue(IssueReq req) {
                log.info("issue {}", req.getCourtCode());
                accountValidator.check(req);
                if (req.getAmount() > 100_000_000L) {
                    throw new IllegalArgumentException("limit");
                }
                String acctNo = virtualAccountMapper.nextAccountNo();
                virtualAccountMapper.insertAccount(req);
                courtClient.sendIssued(acctNo);
                return new IssueRes(acctNo);
            }""";

    public static TestGenFacts vacctIssue() {
        TestGenFacts f = new TestGenFacts();
        UfHeader h = new UfHeader();
        h.setUflowId(101L);
        h.setProjectCode("IT-VACCT");
        h.setFlowKeyHash("a".repeat(64));
        h.setFlowKey("REST:POST /api/v1/vacct/issue");
        h.setVersionNo(1);
        h.setStatus("CONFIRMED");
        h.setBaseRunId(1);
        h.setBaseFlowId(10);
        h.setEntryType("REST");
        h.setHttpMethod("POST");
        h.setUrlPath("/api/v1/vacct/issue");
        h.setFlowTitle("가상계좌 발급");
        h.setFlowSummary("법원 요청으로 가상계좌를 발급하고 법원에 통보한다.");
        h.setMermaidText("flowchart TD\n  S1-->S2");
        f.setHeader(h);
        f.setEntryType("REST");
        f.setHttpMethod("POST");
        f.setUrlPath("/api/v1/vacct/issue");
        f.setEntryMethodId(1L);
        f.setEntryClassFqn("com.example.vacct.controller.VirtualAccountController");
        f.setEntryMethodName("issue");
        f.setReturnType("IssueRes");
        String svc = "com.example.vacct.service.impl.VirtualAccountServiceImpl";
        f.getSteps().add(step(1, 0, 1L, "com.example.vacct.controller.VirtualAccountController", "issue", "CONTROLLER", null, null, null,
                List.of(), "가상계좌 발급 요청", false));
        f.getSteps().add(step(2, 1, 2L, svc, "issue", "SERVICE", null, null, null, List.of(), "가상계좌 발급 처리", false));
        f.getSteps().add(step(3, 2, 3L, "com.example.vacct.support.AccountValidator", "check", "VALIDATOR", null, null, null, List.of(),
                "발급 요청 검증", false));
        f.getSteps().add(step(4, 2, 4L, "com.example.vacct.mapper.VirtualAccountMapper", "nextAccountNo", "MAPPER", null,
                "com.example.vacct.mapper.VirtualAccountMapper.nextAccountNo", "SELECT", List.of("DUAL"), "계좌번호 채번", false));
        f.getSteps().add(step(5, 2, 5L, "com.example.vacct.mapper.VirtualAccountMapper", "insertAccount", "MAPPER", null,
                "com.example.vacct.mapper.VirtualAccountMapper.insertAccount", "INSERT", List.of("TB_VACCT"), "가상계좌 저장", true));
        f.getSteps().add(step(6, 2, 6L, "com.example.vacct.client.CourtClient", "sendIssued", "HTTP", "HTTP", null, null, List.of(),
                "법원 발급 통보", true));
        f.getParams().add(new TestGenFacts.Param(1, "req", "IssueReq", "com.example.vacct.dto.IssueReq", "BODY", null, false,
                List.of(Map.of("name", "Valid"))));
        String dto = "com.example.vacct.dto.IssueReq";
        f.getTypeFields().put(dto, List.of(
                field(dto, 1, "courtCode", "String", List.of(Map.of("name", "NotBlank"))),
                field(dto, 2, "amount", "Long", List.of(Map.of("name", "NotNull"))),
                field(dto, 3, "acctNo", "String", List.of())));
        f.getTypeFields().put("com.example.vacct.dto.IssueRes", List.of(field("com.example.vacct.dto.IssueRes", 1, "acctNo", "String", List.of())));
        f.setTypeFieldFacts(true);
        f.getSqls().put("com.example.vacct.mapper.VirtualAccountMapper.insertAccount", new TestGenFacts.Sql(
                "com.example.vacct.mapper.VirtualAccountMapper.insertAccount", "INSERT",
                "INSERT INTO TB_VACCT (ACCT_NO, COURT_CODE, AMOUNT, STAT_CD) VALUES (#{acctNo},#{courtCode},#{amount},'01')", false, false,
                null));
        f.getSqls().put("com.example.vacct.mapper.VirtualAccountMapper.nextAccountNo", new TestGenFacts.Sql(
                "com.example.vacct.mapper.VirtualAccountMapper.nextAccountNo", "SELECT", "SELECT 'VA' || SEQ_VACCT.NEXTVAL FROM DUAL", false,
                false, null));
        f.getSnippets().put(2L, SERVICE_SNIPPET);
        return f;
    }

    /** cosy restde save: Map parameter, no mapper XML, screen bindings and a menu. */
    public static TestGenFacts cosyRestde() {
        TestGenFacts f = new TestGenFacts();
        UfHeader h = new UfHeader();
        h.setUflowId(201L);
        h.setProjectCode("IT-COSY");
        h.setFlowKeyHash("b".repeat(64));
        h.setFlowKey("REST:POST /restde/save.do");
        h.setVersionNo(1);
        h.setStatus("CONFIRMED");
        h.setBaseRunId(2);
        h.setBaseFlowId(20);
        h.setEntryType("REST");
        h.setHttpMethod("POST");
        h.setUrlPath("/restde/save.do");
        h.setFlowTitle("휴일 저장");
        f.setHeader(h);
        f.setEntryType("REST");
        f.setHttpMethod("POST");
        f.setUrlPath("/restde/save.do");
        f.setEntryMethodId(11L);
        f.setEntryClassFqn("egov.restde.RestdeController");
        f.setEntryMethodName("save");
        f.getSteps().add(step(1, 0, 11L, "egov.restde.RestdeController", "save", "CONTROLLER", null, null, null, List.of(), "휴일 저장 요청", false));
        f.getSteps().add(step(2, 1, 12L, "egov.restde.RestdeService", "save", "SERVICE", null, "egov.restde.RestdeDAO.insertRestde", "INSERT",
                List.of("TB_RESTDE"), "휴일 저장", true));
        f.getParams().add(new TestGenFacts.Param(1, "param", "Map<String,Object>", "java.util.Map", "BODY", null, false, List.of()));
        f.getMenus().add(new TestGenFacts.Menu("M0301", "기준정보 > 휴일관리", "PROGRAM", "egov/restde/RestdeList", true));
        Map<String, TestGenFacts.Binding> b = new LinkedHashMap<>();
        b.put("restdeDe", new TestGenFacts.Binding("restdeDe", "FORM", null, null, 1L, "RestdeRegist#restdeDe", "input", "text", "휴일일자 *",
                true, 8, "#restdeDe", List.of("[name=restdeDe]"), "egov/restde/RestdeRegist"));
        b.put("restdeNm", new TestGenFacts.Binding("restdeNm", "FORM", null, null, 2L, "RestdeRegist#restdeNm", "input", "text", "휴일명",
                false, 50, "#restdeNm", List.of(), "egov/restde/RestdeRegist"));
        b.put("restdeSeCode", new TestGenFacts.Binding("restdeSeCode", "FORM", null, null, 3L, "RestdeRegist#restdeSeCode", "select", "select",
                "휴일구분", false, null, "#restdeSeCode", List.of(), "egov/restde/RestdeRegist"));
        f.getUiCalls().add(new TestGenFacts.UiCall(1L, 5L, "egov/restde/RestdeRegist", "휴일 등록", "POST", "/restde/save.do", "#btnSave",
                List.of("button:has-text('저장')"), "저장", "click", b));
        return f;
    }

    static TestGenFacts.Step step(int seq, int depth, Long methodId, String cls, String method, String type, String callKind, String sqlKey,
                                  String sqlType, List<String> tables, String bizTerm, boolean verify) {
        return new TestGenFacts.Step(seq, seq, String.format("%064d", seq), depth == 0 ? null : seq - 1, depth, methodId, cls, method, type,
                callKind, sqlKey, sqlType, new ArrayList<>(tables), bizTerm, null, verify, null, null, method);
    }

    static TestGenFacts.Field field(String type, int seq, String name, String javaType, List<Map<String, Object>> ann) {
        return new TestGenFacts.Field(type, seq, name, null, javaType, "java.lang." + javaType, false, null, ann, null);
    }
}
