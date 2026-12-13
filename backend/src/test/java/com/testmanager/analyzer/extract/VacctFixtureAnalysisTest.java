package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/** End-to-end phase-1 analysis of the VACCT sample (no dependency JARs, like a fresh closed-network node). */
class VacctFixtureAnalysisTest {

    static FixtureAnalysis.Result r;

    @BeforeAll
    static void analyze() throws Exception {
        Path root = Path.of(VacctFixtureAnalysisTest.class.getResource("/fixtures/vacct").toURI());
        r = FixtureAnalysis.analyze(root, List.of("TmEntry"));
    }

    @Test
    void brokenFileIsSkippedAndReported() {
        assertThat(r.parsed().failed()).isEqualTo(1);
        assertThat(r.issues().counts()).containsEntry("PARSE-001", 1);
    }

    @Test
    void entryPointsOfEveryType() {
        Map<String, Long> byType = r.java().methods().stream().filter(m -> m.getEntryType() != null)
                .collect(Collectors.groupingBy(m -> m.getEntryType().name(), Collectors.counting()));
        assertThat(byType).containsExactlyInAnyOrderEntriesOf(
                Map.of("REST", 3L, "MQ", 1L, "BATCH", 1L, "QUARTZ", 1L, "CUSTOM", 1L));

        MethodFact issue = method("VirtualAccountController#issue");
        assertThat(issue.getHttpMethod()).isEqualTo("POST");
        assertThat(issue.getUrlPath()).isEqualTo("/api/vacct/issue");
        assertThat(issue.getMethodKey())
                .isEqualTo("com.example.vacct.controller.VirtualAccountController#issue(com.example.vacct.dto.IssueReq)");
        assertThat(method("VirtualAccountController#search").getHttpMethod()).isEqualTo("GET");
        assertThat(method("ResultListener#onResult").getEntryDetail()).isEqualTo("topics=court-result");
        assertThat(method("ExpireScheduler#expire").getEntryDetail()).isEqualTo("cron=0 0 2 * * *");
    }

    @Test
    void parameterSources() {
        List<ParamFact> p = method("VirtualAccountController#close").getParams();
        assertThat(p.get(0).getInputSource()).isEqualTo("PATH");
        assertThat(p.get(0).getSourceName()).isEqualTo("acctNo");
        assertThat(p.get(0).isRequired()).isTrue();
        assertThat(p.get(1).getInputSource()).isEqualTo("QUERY");
        assertThat(p.get(1).isRequired()).isFalse();
        assertThat(method("VirtualAccountController#issue").getParams().get(0).getInputSource()).isEqualTo("BODY");
    }

    @Test
    void implementationResolution() {
        CallFact toService = call("VirtualAccountController#issue", "issue");
        assertThat(toService.getImplResolve()).isEqualTo("SINGLE");
        assertThat(toService.getCalleeKey()).contains("VirtualAccountServiceImpl#issue");

        List<CallFact> sends = calls("VirtualAccountServiceImpl#issue", "send");
        assertThat(sends).extracting(c -> c.getResolveStatus().name()).containsExactly("AMBIGUOUS", "RESOLVED");
        assertThat(sends.get(0).getCandidatesJson()).contains("SmsSender", "EmailSender");
        assertThat(sends.get(1).getImplResolve()).isEqualTo("QUALIFIER");
        assertThat(sends.get(1).getCalleeKey()).contains("SmsSender#send");
    }

    @Test
    void issueFlowFollowsBusinessCalls() {
        FlowFact f = flow("VirtualAccountController#issue");
        List<String> names = f.getSteps().stream().map(FlowStep::getStepName).toList();
        assertThat(names).containsSubsequence(
                "VirtualAccountController#issue", "VirtualAccountServiceImpl#issue", "AccountValidator#check",
                "AccountValidator#normalize", "VirtualAccountMapper#nextAccountNo", "VirtualAccountMapper#insertAccount",
                "CourtClient#sendIssued", "RestTemplate#postForObject", "KafkaTemplate#send",
                "NotifySender#send", "SmsSender#send", "JdbcAuditWriter#write", "JdbcTemplate#update");
        assertThat(names).noneMatch(n -> n.contains("Logger") || n.contains("getAmount"));

        FlowStep insert = step(f, "VirtualAccountMapper#insertAccount");
        assertThat(insert.isDbAccess()).isTrue();
        assertThat(insert.isVerifyPoint()).isTrue();
        assertThat(insert.getVerifyReason()).isEqualTo("DML_INSERT");
        assertThat(insert.getSqlKey()).isEqualTo("com.example.vacct.mapper.VirtualAccountMapper.insertAccount");
        assertThat(step(f, "VirtualAccountMapper#nextAccountNo").isVerifyPoint()).isFalse();
        assertThat(step(f, "RestTemplate#postForObject").getVerifyReason()).isEqualTo("EXT_IF");
        assertThat(step(f, "KafkaTemplate#send").getCallKind()).isEqualTo("MQ_SEND");
        assertThat(step(f, "JdbcTemplate#update").getVerifyReason()).isEqualTo("DML_JDBC");
        assertThat(step(f, "NotifySender#send").getResolveStatus()).isEqualTo("AMBIGUOUS");

        FlowStep service = step(f, "VirtualAccountServiceImpl#issue");
        assertThat(service.getParentStepSeq()).isEqualTo(1);
        assertThat(service.getCallDepth()).isEqualTo(1);
        assertThat(step(f, "AccountValidator#normalize").getCallDepth()).isEqualTo(3);
    }

    @Test
    void lombokGeneratedMembersAreInferred() {
        CallFact trim = call("AccountValidator#normalize", "trim");
        assertThat(trim.getScopeType()).isEqualTo("java.lang.String"); // req.getCourtCode() is a Lombok getter
        assertThat(trim.getResolveStatus().name()).isEqualTo("INFERRED");
        CallFact log = call("ExpireScheduler#expire", "info");
        assertThat(log.getScopeType()).isEqualTo("org.slf4j.Logger"); // @Slf4j field
        assertThat(r.java().calls()).noneMatch(c -> c.getResolveStatus().name().equals("UNRESOLVED"));
    }

    @Test
    void recursionIsCut() {
        FlowFact f = flow("VirtualAccountController#close");
        assertThat(f.getCycleCutCount()).isEqualTo(1);
        assertThat(f.getSteps()).anyMatch(s -> "CYCLE_CUT".equals(s.getCutReason())
                && s.getStepName().equals("VirtualAccountServiceImpl#retry"));
        assertThat(step(f, "VirtualAccountMapper#updateStatus").getVerifyReason()).isEqualTo("DML_UPDATE");
    }

    @Test
    void mybatisStatementsAndLinks() {
        Map<String, SqlStmtFact> sql = r.sql().statements().stream()
                .collect(Collectors.toMap(SqlStmtFact::getStmtId, s -> s));
        assertThat(sql).containsOnlyKeys("insertAccount", "updateStatus", "selectByCourt", "deleteOld", "nextAccountNo");
        assertThat(sql.get("nextAccountNo").getSqlSource()).isEqualTo("MYBATIS_ANNOTATION");
        assertThat(sql.get("insertAccount").getStaticSql()).contains("INSERT INTO TB_VACCT (ACCT_NO, COURT_CODE, AMOUNT, STAT_CD)");
        assertThat(sql.get("updateStatus").getStaticSql()).contains("SET STAT_CD = #{status},").contains("CLOSED_AT = SYSDATE\nWHERE");
        SqlStmtFact sel = sql.get("selectByCourt");
        assertThat(sel.isDynamic()).isTrue();
        assertThat(sel.isHasDollar()).isTrue();
        assertThat(sel.getStaticSql()).contains("WHERE COURT_CODE = #{courtCode}").contains("IN\n(#{id})");
        assertThat(sel.getNormalizedSql()).contains("WHERE COURT_CODE = ?").contains("STAT_CD = '01'");
        assertThat(sel.getDynamicTagsJson()).contains("\"tag\":\"foreach\"", "\"collection\":\"ids\"");
        assertThat(sel.getBeginLine()).isEqualTo(21);
        assertThat(r.issues().counts()).containsEntry("SQL-003", 1);
        assertThat(r.sql().stats()).containsEntry("mapperMethods", 5).containsEntry("mapperMethodsLinked", 5);
    }

    private static MethodFact method(String shortName) {
        return r.java().methods().stream().filter(m -> m.shortName().equals(shortName)).findFirst().orElseThrow();
    }

    private static List<CallFact> calls(String caller, String name) {
        long id = method(caller).getMethodId();
        return r.java().calls().stream().filter(c -> c.getCallerMethodId() == id && c.getCalleeName().equals(name)).toList();
    }

    private static CallFact call(String caller, String name) {
        return calls(caller, name).get(0);
    }

    private static FlowFact flow(String entry) {
        return r.flows().stream().filter(f -> f.getFlowKey().contains(entry)).findFirst().orElseThrow();
    }

    private static FlowStep step(FlowFact f, String name) {
        return f.getSteps().stream().filter(s -> s.getStepName().equals(name)).findFirst().orElseThrow();
    }
}
