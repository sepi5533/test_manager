package com.testmanager.analyzer.userflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.testmanager.analyzer.ai.MermaidLint;
import com.testmanager.analyzer.OracleIt;
import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.AnalysisRunService;
import com.testmanager.analyzer.userflow.model.ConfirmRequest;
import com.testmanager.analyzer.userflow.model.DraftPayload;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.model.ValidationResult;

/**
 * Step 3 end to end against the real Oracle (step3 17.2): list → editor model → lock → draft save →
 * validation (E6) → confirm v1 → lock / version conflicts → edit → confirm v2 (v1 superseded) →
 * versions, diff, Mermaid, project list. RAW_METHOD_MATRIX and TB_AI_* stay byte-for-byte unchanged.
 * Opt-in: ./mvnw test -Dit.oracle=true
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "it.oracle", matches = "true")
class UserFlowOracleTest {

    @Autowired
    AnalysisRunService runs;
    @Autowired
    UserFlowService service;
    @Autowired
    JdbcTemplate jdbc;

    static final String RAW_HASH = "SELECT COUNT(*) || ':' || NVL(SUM(ORA_HASH(FLOW_ID || '|' || STEP_SEQ || '|' || PARENT_STEP_SEQ || '|' "
            + "|| CALL_DEPTH || '|' || STEP_NAME || '|' || STEP_TYPE || '|' || CALL_KIND || '|' || DBMS_LOB.SUBSTR(STEP_KEY, 2000, 1))), 0) "
            + "FROM RAW_METHOD_MATRIX WHERE RUN_ID = ?";

    @Test
    void editConfirmEditConfirm() throws Exception {
        String project = "IT-UF-" + (System.currentTimeMillis() % 100_000_000L);
        String fixture = Path.of(getClass().getResource("/fixtures/cosy").toURI()).toString();
        OracleIt.register(jdbc, project);
        RunRecord run = runs.create(new RunCreateRequest(project, "LOCAL", null, fixture, null, null, null, "API"), "it");
        for (int i = 0; i < 480 && !run.getStatus().matches("COMPLETED|FAILED"); i++) {
            Thread.sleep(500);
            run = runs.get(run.getRunId());
        }
        assertThat(run.getStatus()).as(run.getFailedStage() + " " + run.getErrorMessage()).isEqualTo("COMPLETED");
        long runId = run.getRunId();

        // a flow with a rule verify point and a few steps
        Long flowId = jdbc.queryForObject("SELECT FLOW_ID FROM (SELECT F.FLOW_ID FROM TB_ANALYSIS_FLOW F "
                + "WHERE F.RUN_ID = ? AND F.STEP_COUNT >= 3 AND EXISTS (SELECT 1 FROM RAW_METHOD_MATRIX R WHERE R.FLOW_ID = F.FLOW_ID "
                + "AND R.IS_VERIFY_POINT = 'Y') ORDER BY F.STEP_COUNT DESC, F.FLOW_ID) WHERE ROWNUM = 1", Long.class, runId);
        assertThat(flowId).isNotNull();
        String rawBefore = jdbc.queryForObject(RAW_HASH, String.class, runId);
        long aiBefore = aiRows(runId);

        // 1. list: not confirmed yet
        Map<String, Object> list = service.listFlows(runId, null, null, null, null, false, false, 0, 500);
        Map<String, Object> item = item(list, flowId);
        assertThat(confirm(item).get("state")).isEqualTo("NONE");

        // 2. editor model from RAW
        Map<String, Object> model = service.editorModel(flowId, "alice");
        assertThat(model.get("source")).isEqualTo("INITIAL");
        List<UfRow> rows = rows(model);
        @SuppressWarnings("unchecked")
        List<UfPhase> phases = (List<UfPhase>) model.get("phases");
        assertThat(rows).isNotEmpty();
        assertThat(phases).isNotEmpty();
        UfRow rule = rows.stream().filter(r -> "Y".equals(r.getRuleVerify())).findFirst().orElseThrow();

        // 3. lock: alice holds, bob is refused
        service.acquireLock(flowId, "alice", "c-alice");
        assertCode(() -> service.acquireLock(flowId, "bob", "c-bob"), ErrorCode.HITL_002);
        assertCode(() -> service.saveDraft(flowId, "bob", payload(0L, rows, phases)), ErrorCode.HITL_002);

        // 4. draft save + stale lockVersion
        rows.forEach(r -> r.setReviewed("Y"));
        rule.setVerify("N");
        rule.setVerifyNote(null);
        Map<String, Object> s0 = service.saveDraft(flowId, "alice", payload(0L, rows, phases));
        long lv0 = ((Number) s0.get("lockVersion")).longValue();
        Map<String, Object> s1 = service.saveDraft(flowId, "alice", payload(lv0, rows, phases));
        long lv = ((Number) s1.get("lockVersion")).longValue();
        assertThat(lv).isEqualTo(lv0 + 1);
        assertThat(s1.get("uflowId")).isEqualTo(s0.get("uflowId"));
        assertCode(() -> service.saveDraft(flowId, "alice", payload(lv0, rows, phases)), ErrorCode.HITL_003);
        assertThat(confirm(item(service.listFlows(runId, null, null, null, null, false, false, 0, 500), flowId)).get("state"))
                .isEqualTo("DRAFT");

        // 5. validate: lifting a rule verify point without a note is E6, and confirm refuses it
        ValidationResult v = service.validate(flowId, "alice", null);
        assertThat(v.errors()).anyMatch(e -> "E6".equals(e.code()) && e.originSeq() == rule.getOriginSeq());
        assertCode(() -> service.confirm(flowId, "alice", new ConfirmRequest(lv, null, true)), ErrorCode.HITL_001);

        // 6. fix and confirm v1
        rule.setVerifyNote("업무상 확인 불필요");
        Map<String, Object> s2 = service.saveDraft(flowId, "alice", payload(lv, rows, phases));
        long lv2 = ((Number) s2.get("lockVersion")).longValue();
        assertThat(service.validate(flowId, "alice", null).errors()).isEmpty();
        Map<String, Object> c1 = service.confirm(flowId, "alice", new ConfirmRequest(lv2, "1차 확정", true));
        assertThat(c1.get("versionNo")).isEqualTo(1);
        long v1 = ((Number) c1.get("uflowId")).longValue();
        assertThat(c1.get("supersededUflowId")).isNull();

        Map<String, Object> afterV1 = service.editorModel(flowId, "alice");
        assertThat(afterV1.get("source")).isEqualTo("CONFIRMED");
        assertThat(afterV1.get("stale")).isEqualTo(false);
        assertThat(confirm(item(service.listFlows(runId, null, null, null, null, false, false, 0, 500), flowId)).get("state"))
                .isEqualTo("CONFIRMED");
        // confirm released the lock; without a draft, a plain save is refused: edit first
        assertThat(afterV1.get("lock")).isNull();
        service.acquireLock(flowId, "alice", "c-alice");
        assertCode(() -> service.saveDraft(flowId, "alice", payload(0L, rows, phases)), ErrorCode.API_001);

        // 7. edit → second draft is refused → change a term → confirm v2
        Map<String, Object> e = service.edit(flowId, "alice", "c-alice");
        assertThat(e.get("lockVersion")).isEqualTo(0);
        assertCode(() -> service.edit(flowId, "alice", "c-alice"), ErrorCode.HITL_006);
        List<UfRow> rows2 = rows(service.editorModel(flowId, "alice"));
        UfRow first = rows2.get(0);
        first.setBizTerm("IT 변경 용어");
        Map<String, Object> s3 = service.saveDraft(flowId, "alice", payload(0L, rows2, phases(service.editorModel(flowId, "alice"))));
        Map<String, Object> c2 = service.confirm(flowId, "alice",
                new ConfirmRequest(((Number) s3.get("lockVersion")).longValue(), "2차", true));
        assertThat(c2.get("versionNo")).isEqualTo(2);
        long v2 = ((Number) c2.get("uflowId")).longValue();
        assertThat(((Number) c2.get("supersededUflowId")).longValue()).isEqualTo(v1);

        // 8. versions, diff, Mermaid, project list, feedback
        List<Map<String, Object>> versions = service.versions(flowId);
        assertThat(versions).extracting(x -> x.get("status")).containsExactly("CONFIRMED", "SUPERSEDED");
        Map<String, Object> diff = service.versionDiff(v2, v1);
        assertThat(diff.toString()).contains("IT 변경 용어");
        String mermaid = service.snapshotMermaid(v2);
        assertThat(mermaid).startsWith("sequenceDiagram").contains("IT 변경 용어");
        assertThat(MermaidLint.check(mermaid)).isEmpty();
        assertThat(((Map<?, ?>) service.snapshot(v1).get("header")).get("status")).isEqualTo("SUPERSEDED");
        Map<String, Object> projectList = service.confirmedForProject(project, null, null, 0, 50);
        assertThat(projectList.toString()).contains(String.valueOf(v2)).doesNotContain("uflowId=" + v1 + ",");
        // the run had AI off: no AI-sourced edits to feed back, but the term edit is in the v2 edit log
        assertThat(service.feedback(project, null, null, 0, 50)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TB_USER_FLOW_EDIT_LOG WHERE UFLOW_ID = ? AND FIELD = 'TERM' "
                + "AND AFTER_VAL = 'IT 변경 용어'", Long.class, v2)).isEqualTo(1L);

        // 9. release; RAW and AI tables unchanged
        service.releaseLock(flowId, "alice");
        service.acquireLock(flowId, "bob", "c-bob");
        service.releaseLock(flowId, "bob");
        assertThat(jdbc.queryForObject(RAW_HASH, String.class, runId)).isEqualTo(rawBefore);
        assertThat(aiRows(runId)).isEqualTo(aiBefore);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TB_USER_FLOW WHERE PROJECT_CODE = ? AND STATUS = 'CONFIRMED'",
                Long.class, project)).isEqualTo(1L);
    }

    private long aiRows(long runId) {
        long n = 0;
        for (String t : List.of("TB_AI_FLOW_SUMMARY", "TB_AI_FLOW_PHASE")) {
            n += jdbc.queryForObject("SELECT COUNT(*) FROM " + t + " WHERE RUN_ID = ?", Long.class, runId);
        }
        return n;
    }

    private static DraftPayload payload(Long lockVersion, List<UfRow> rows, List<UfPhase> phases) {
        DraftPayload p = new DraftPayload();
        p.setLockVersion(lockVersion);
        p.setRows(new ArrayList<>(rows.stream().map(UfRow::copy).toList()));
        p.setPhases(new ArrayList<>(phases));
        return p;
    }

    @SuppressWarnings("unchecked")
    private static List<UfRow> rows(Map<String, Object> model) {
        return new ArrayList<>(((List<UfRow>) model.get("rows")).stream().map(UfRow::copy).toList());
    }

    @SuppressWarnings("unchecked")
    private static List<UfPhase> phases(Map<String, Object> model) {
        return (List<UfPhase>) model.get("phases");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> item(Map<String, Object> list, long flowId) {
        return ((List<Map<String, Object>>) list.get("items")).stream()
                .filter(m -> ((Number) m.get("flowId")).longValue() == flowId).findFirst().orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> confirm(Map<String, Object> item) {
        return (Map<String, Object>) item.get("confirm");
    }

    private static void assertCode(Runnable call, ErrorCode code) {
        assertThatThrownBy(call::run).isInstanceOf(AnalyzerException.class)
                .satisfies(x -> assertThat(((AnalyzerException) x).getErrorCode()).isEqualTo(code));
    }
}
