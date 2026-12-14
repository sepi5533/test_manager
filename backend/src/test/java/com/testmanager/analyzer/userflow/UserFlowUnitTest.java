package com.testmanager.analyzer.userflow;

import static com.testmanager.analyzer.userflow.UserFlowFixtures.row;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.ai.MermaidLint;
import com.testmanager.analyzer.userflow.model.Issue;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.model.ValidationResult;

/** Rules of the step-3 editor without a database (step3 17.1). */
class UserFlowUnitTest {

    static final UserFlowValidator.Options OPT = UserFlowValidator.Options.defaults();
    static final UserFlowStructureMapper.Meta META = new UserFlowStructureMapper.Meta("HTTP", "POST", "/restde/insert",
            List.of(new FlowStructure.Ui("기준정보 > 휴일관리", "ENTRY", "저장")));

    static Set<Integer> origins(List<UfRow> rows) {
        return rows.stream().map(UfRow::getOriginSeq).collect(Collectors.toSet());
    }

    static List<String> codes(List<Issue> issues) {
        return issues.stream().map(i -> i.code() + (i.originSeq() == null ? "" : ":" + i.originSeq())).toList();
    }

    static ValidationResult validate(List<UfRow> rows, List<UfPhase> phases, UserFlowValidator.Mode mode) {
        return UserFlowValidator.validate(rows, phases, "휴일 등록", origins(rows), OPT, mode);
    }

    // ================================================================== StepPath / FlowFingerprint (9.1, 9.3)

    @Test
    void stepPathSeparatesRepeatedCallsAndIgnoresSeqShift() {
        List<Map<String, Object>> v = new ArrayList<>(UserFlowFixtures.views());
        v.add(UserFlowFixtures.view(9, 2, 2, "RestdeMapper#insert", "MAPPER", "MAPPER", "restde.insert", "INSERT", List.of("TB_RESTDE"),
                "Y", "Y", "N", "휴일 저장", "INSERT TB_RESTDE", "LLM", 2));
        List<UfRow> rows = UserFlowFixtures.raw(v, UserFlowFixtures.aiPhases()).rows();
        assertThat(row(rows, 5).getStepPathHash()).isNotEqualTo(row(rows, 9).getStepPathHash()).hasSize(32);

        // same steps numbered differently (a step inserted earlier shifts STEP_SEQ): paths and fingerprints stay
        List<Map<String, Object>> shifted = new ArrayList<>();
        for (Map<String, Object> m : UserFlowFixtures.views()) {
            Map<String, Object> c = new HashMap<>(m);
            c.put("stepSeq", (Integer) m.get("stepSeq") + 10);
            if (m.get("parentStepSeq") != null) {
                c.put("parentStepSeq", (Integer) m.get("parentStepSeq") + 10);
            }
            shifted.add(c);
        }
        List<UfRow> a = UserFlowFixtures.raw().rows();
        List<UfRow> b = UserFlowFixtures.raw(shifted, List.of()).rows();
        assertThat(b.get(4).getStepPathHash()).isEqualTo(a.get(4).getStepPathHash());
        assertThat(FlowFingerprint.structure(b)).isEqualTo(FlowFingerprint.structure(a));
    }

    @Test
    void aiChangeOnlyMovesTheAiFingerprint() {
        UserFlowFixtures.Raw a = UserFlowFixtures.raw();
        List<Map<String, Object>> v = UserFlowFixtures.views();
        v.get(2).put("aiBizTerm", "입력 검증");
        UserFlowFixtures.Raw b = UserFlowFixtures.raw(v, UserFlowFixtures.aiPhases());
        List<UfPhase> ph = List.of(new UfPhase(1, "요청 접수", null, "LLM"), new UfPhase(2, "휴일 등록", null, "LLM"));
        assertThat(FlowFingerprint.structure(b.rows())).isEqualTo(FlowFingerprint.structure(a.rows()));
        assertThat(FlowFingerprint.ai(b.rows(), b.rawPhaseNo(), ph)).isNotEqualTo(FlowFingerprint.ai(a.rows(), a.rawPhaseNo(), ph));

        v.get(4).put("isVerifyPoint", "N");
        UserFlowFixtures.Raw c = UserFlowFixtures.raw(v, UserFlowFixtures.aiPhases());
        assertThat(FlowFingerprint.structure(c.rows())).isNotEqualTo(FlowFingerprint.structure(a.rows()));
    }

    // ================================================================== DraftAssembler (8.1)

    @Test
    void initialValuesFollowTheStep2Table() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = raw.rows();
        assertThat(row(rows, 1).getBizTerm()).isEqualTo("휴일 등록 요청");
        assertThat(row(rows, 3).getBizTerm()).isNull();
        assertThat(row(rows, 8).getDesc()).isEqualTo("CourtClient#build"); // no AI desc → step name
        assertThat(row(rows, 5).getVerify()).isEqualTo("Y");              // suggest Y
        assertThat(row(rows, 6).getVerify()).isEqualTo("Y");              // suggest REVIEW
        assertThat(row(rows, 7).getVerify()).isEqualTo("N");              // suggest N although rule Y
        assertThat(row(rows, 1).getOrigin().getSource()).isEqualTo("AI");
        assertThat(row(rows, 4).getOrigin().getSource()).isEqualTo("RULE");
        assertThat(row(rows, 6).needsReview()).isTrue();
        assertThat(row(rows, 7).needsReview()).isTrue();
        assertThat(row(rows, 5).getOrigin().getPos()).isEqualTo(4);
        assertThat(raw.phases()).extracting(UfPhase::getName).containsExactly("요청 접수", "휴일 등록");
        assertThat(rows).extracting(UfRow::getPhaseNo).containsExactly(1, 1, 1, 1, 2, 2, 2, 2);
        assertThat(row(rows, 5).getClassName()).isEqualTo("RestdeMapper");
        assertThat(row(rows, 5).getMethodName()).isEqualTo("insert");
    }

    @Test
    void withoutSuggestionTheRuleFlagIsUsedAndDefaultPhasesAreBuilt() {
        List<Map<String, Object>> v = UserFlowFixtures.views();
        for (Map<String, Object> m : v) {
            m.put("verifySuggest", null);
            m.put("phaseNo", null);
            m.put("aiDesc", null);
            m.put("aiBizTerm", null);
            m.put("aiSource", null);
        }
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw(v, List.of());
        assertThat(row(raw.rows(), 5).getVerify()).isEqualTo("Y");
        assertThat(row(raw.rows(), 7).getVerify()).isEqualTo("Y");
        assertThat(row(raw.rows(), 6).getVerify()).isEqualTo("N");
        assertThat(raw.phases()).hasSize(1);
        assertThat(raw.phases().get(0).getSource()).isEqualTo("RULE");
        assertThat(raw.rows()).allMatch(r -> r.getPhaseNo() == 1);
    }

    // ================================================================== Validator (8.4)

    @Test
    void initialStateNeedsReviewAndReasons() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        ValidationResult v = validate(raw.rows(), raw.phases(), UserFlowValidator.Mode.CONFIRM);
        assertThat(codes(v.errors())).containsExactlyInAnyOrder("E5:6", "E5:7", "E6:7");

        // draft save: business rules are only warnings
        ValidationResult d = validate(raw.rows(), raw.phases(), UserFlowValidator.Mode.DRAFT);
        assertThat(d.errors()).isEmpty();
        assertThat(codes(d.warnings())).contains("E5:6", "E6:7");

        row(raw.rows(), 6).setReviewed("Y");
        row(raw.rows(), 7).setReviewed("Y");
        row(raw.rows(), 7).setVerifyNote("통보 결과는 수작업으로 확인");
        assertThat(validate(raw.rows(), raw.phases(), UserFlowValidator.Mode.CONFIRM).errors()).isEmpty();
    }

    @Test
    void eachErrorRule() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = raw.rows();
        rows.forEach(r -> r.setReviewed("Y"));
        row(rows, 7).setVerify("Y");
        // E1 entry excluded
        row(rows, 1).setExcluded(true);
        row(rows, 1).setExcludeReason("OTHER");
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).errors())).contains("E1:1");
        row(rows, 1).setExcluded(false);
        // E2 missing / unknown step
        List<UfRow> missing = new ArrayList<>(rows.subList(0, 7));
        assertThat(codes(UserFlowValidator.validate(missing, raw.phases(), null, origins(rows), OPT,
                UserFlowValidator.Mode.DRAFT).errors())).contains("E2:8");
        // E3 lengths, required, control characters
        row(rows, 3).setBizTerm("가".repeat(101));
        row(rows, 2).setDesc(" ");
        row(rows, 4).setVerifyNote("a\u0007b");
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).errors()))
                .contains("E3:3", "E3:2", "E3:4");
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.DRAFT).errors()))
                .contains("E3:3", "E3:4").doesNotContain("E3:2");
        row(rows, 3).setBizTerm(null);
        row(rows, 2).setDesc("휴일을 등록한다");
        row(rows, 4).setVerifyNote(null);
        // E4 phase not contiguous
        row(rows, 3).setPhaseNo(2);
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).errors())).contains("E4:4");
        row(rows, 3).setPhaseNo(1);
        // E4 numbering
        row(rows, 1).setPhaseNo(2);
        row(rows, 2).setPhaseNo(2);
        row(rows, 3).setPhaseNo(2);
        row(rows, 4).setPhaseNo(2);
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).errors())).contains("E4");
        rows.forEach(r -> r.setPhaseNo(r.getOriginSeq() <= 4 ? 1 : 2));
        // E6 rule step excluded without text
        row(rows, 5).setExcluded(true);
        row(rows, 5).setExcludeReason("DUP");
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).errors())).contains("E6:5");
        row(rows, 5).setExcludeText("하위 단계와 중복");
        ValidationResult ok = validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM);
        assertThat(ok.errors()).isEmpty();
        assertThat(codes(ok.warnings())).contains("W4:5"); // DB step excluded
    }

    @Test
    void warnings() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = new ArrayList<>(raw.rows());
        rows.forEach(r -> {
            r.setReviewed("Y");
            r.setVerify("N");
            r.setVerifyNote("확인함");
        });
        // W1: child (8) before its parent (7)
        UfRow eight = row(rows, 8);
        rows.remove(eight);
        rows.add(6, eight);
        ValidationResult v = validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM);
        assertThat(codes(v.warnings())).contains("W1:8", "W2");
        // W2 needs a step to verify: a flow that only reads / opens a screen gets none
        List<UfRow> readOnly = new ArrayList<>(rows);
        readOnly.forEach(r -> {
            r.setSqlType(r.getSqlType() == null ? null : "SELECT");
            r.setCallKind(null);
            r.setStepType("SERVICE");
            r.setRuleVerify("N");
        });
        assertThat(codes(validate(readOnly, raw.phases(), UserFlowValidator.Mode.CONFIRM).warnings())).doesNotContain("W2");
        // W3: low confidence and description untouched
        row(rows, 3).setConfidence("LOW");
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).warnings())).contains("W3:3");
        row(rows, 3).setDesc("입력 필수값과 날짜 형식을 검증한다");
        assertThat(codes(validate(rows, raw.phases(), UserFlowValidator.Mode.CONFIRM).warnings())).doesNotContain("W3:3");
    }

    // ================================================================== structure mapping (7.2)

    @Test
    void excludedStepsReconnectToTheNearestIncludedAncestor() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = raw.rows();
        row(rows, 2).setExcluded(true);
        row(rows, 2).setExcludeReason("TECH");
        row(rows, 4).setExcluded(true);
        row(rows, 4).setExcludeReason("LOG");
        FlowStructure st = UserFlowStructureMapper.toStructure(META, rows, raw.phases());
        assertThat(st.steps()).hasSize(6);
        FlowStructure.Node check = st.steps().get(1); // V#check
        assertThat(check.name()).isEqualTo("Validator#check");
        assertThat(check.parent()).isEqualTo(1);
        assertThat(check.depth()).isEqualTo(1);
        FlowStructure.Node build = st.steps().get(5);
        assertThat(build.parent()).isEqualTo(5);
        assertThat(build.depth()).isEqualTo(2);
        assertThat(st.steps().get(3).suggest()).isEqualTo("Y");      // select: REVIEW → verify Y initially
        assertThat(st.steps().get(4).suggest()).isEqualTo("REVIEW"); // send: conflict, not reviewed, verify N
        assertThat(st.phases()).extracting(FlowStructure.Phase::fromSeq).containsExactly(1, 3);
        assertThat(st.phases()).extracting(FlowStructure.Phase::toSeq).containsExactly(2, 6);
        String mermaid = MermaidRenderer.render(st, 4, 150, null);
        assertThat(MermaidLint.check(mermaid)).isEmpty();
        assertThat(mermaid).contains("actor U as 화면: 기준정보 › 휴일관리");
    }

    @Test
    void childMovedBeforeParentGetsTheParentDepth() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = new ArrayList<>(raw.rows());
        UfRow eight = row(rows, 8);
        rows.remove(eight);
        rows.add(0, eight);
        FlowStructure st = UserFlowStructureMapper.toStructure(META, rows, raw.phases());
        assertThat(st.steps().get(0).parent()).isEqualTo(8);
        assertThat(st.steps().get(0).depth()).isEqualTo(3);
    }

    // ================================================================== edit log / stats (10.7, 15.1)

    @Test
    void editLogAndStats() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = new ArrayList<>(raw.rows());
        row(rows, 3).setBizTerm("입력 검증");
        row(rows, 5).setDesc("휴일 정보를 TB_RESTDE에 저장한다");
        row(rows, 4).setExcluded(true);
        row(rows, 4).setExcludeReason("LOG");
        row(rows, 6).setReviewed("Y");
        row(rows, 6).setVerify("N");
        UfRow seven = row(rows, 7);
        rows.remove(seven);
        rows.add(4, seven); // 7 before 5: one row moved
        assertThat(EditLogBuilder.moved(rows)).containsExactly(7);
        List<Map<String, Object>> log = EditLogBuilder.build(rows, "휴일 등록", "휴일 등록 처리", "AI");
        List<String> fields = log.stream().map(m -> m.get("field") + ":" + m.get("originSeq")).toList();
        assertThat(fields).containsExactlyInAnyOrder("TERM:3", "DESC:5", "EXCLUDE:4", "VERIFY:6", "REVIEW:6", "ORDER:7",
                "HEADER:null");
        assertThat(log).filteredOn(m -> "EXCLUDE".equals(m.get("field"))).first().extracting(m -> m.get("sourceKind")).isEqualTo("RULE");
        assertThat(log).filteredOn(m -> "TERM".equals(m.get("field"))).first().extracting(m -> m.get("sourceKind")).isEqualTo("AI");
        assertThat(log).extracting(m -> m.get("logSeq")).containsExactly(1, 2, 3, 4, 5, 6, 7);
        assertThat(EditLogBuilder.flags(row(rows, 3), false)).isEqualTo("T");

        Map<String, Object> s = UserFlowStats.compute(rows, LocalDateTime.now().minusSeconds(90), LocalDateTime.now());
        assertThat(s.get("steps")).isEqualTo(8);
        assertThat(s.get("excluded")).isEqualTo(1);
        assertThat(s.get("moved")).isEqualTo(1);
        assertThat(s.get("descEdited")).isEqualTo(1);
        assertThat(s.get("ruleOverride")).isEqualTo(1); // rule Y step 7 stays N
        assertThat((Long) s.get("editSeconds")).isBetween(89L, 91L);
    }

    // ================================================================== differ / rebase (9.3, 9.4)

    @Test
    void differFindsAddedRemovedModifiedAndUsesLcsForBrokenPaths() {
        List<UfRow> base = UserFlowFixtures.raw().rows();
        List<Map<String, Object>> v = UserFlowFixtures.views();
        v.remove(5); // M#select removed
        v.get(4).put("sqlKey", "restde.insert2");
        v.add(4, UserFlowFixtures.view(99, 2, 2, "AuditMapper#insert", "MAPPER", "MAPPER", "audit.insert", "INSERT",
                List.of("TB_AUDIT"), "Y", "Y", "N", "감사 기록", "INSERT TB_AUDIT", "LLM", 2));
        renumber(v);
        List<UfRow> next = UserFlowFixtures.raw(v, UserFlowFixtures.aiPhases()).rows();
        FlowDiffer.Diff d = FlowDiffer.match(base, next);
        assertThat(d.added()).hasSize(1);
        assertThat(row(next, d.added().get(0)).getStepName()).isEqualTo("AuditMapper#insert");
        assertThat(d.removed()).containsExactly(6);
        assertThat(d.modified()).containsExactly(5);
        assertThat(d.pairOf(7)).isEqualTo(7);

        // a base without path hashes for two siblings: matched in the 2nd pass by STEP_KEY under the matched parent
        List<UfRow> broken = UserFlowFixtures.raw().rows();
        row(broken, 3).setStepPathHash("x1");
        row(broken, 4).setStepPathHash("x2");
        FlowDiffer.Diff d2 = FlowDiffer.match(broken, UserFlowFixtures.raw().rows());
        assertThat(d2.added()).isEmpty();
        assertThat(d2.removed()).isEmpty();
        assertThat(d2.pairOf(3)).isEqualTo(3);
        assertThat(d2.pairOf(4)).isEqualTo(4);
    }

    static void renumber(List<Map<String, Object>> v) {
        Map<Integer, Integer> map = new HashMap<>();
        for (int i = 0; i < v.size(); i++) {
            map.put((Integer) v.get(i).get("stepSeq"), i + 1);
        }
        for (Map<String, Object> m : v) {
            m.put("stepSeq", map.get(m.get("stepSeq")));
            if (m.get("parentStepSeq") != null) {
                m.put("parentStepSeq", map.get(m.get("parentStepSeq")));
            }
        }
    }

    @Test
    void rebaseKeepsUserDecisionsAndAppliesUntouchedAiChanges() {
        UserFlowFixtures.Raw baseRaw = UserFlowFixtures.raw();
        List<UfRow> base = new ArrayList<>(baseRaw.rows());
        List<UfPhase> basePh = new ArrayList<>(baseRaw.phases());
        // confirmed decisions: term of 3 changed by the user, 4 excluded into its own phase 3, 6 kept as verify
        row(base, 3).setBizTerm("입력 검증(사용자)");
        row(base, 4).setExcluded(true);
        row(base, 4).setExcludeReason("LOG");
        row(base, 6).setReviewed("Y");
        row(base, 7).setReviewed("Y");
        row(base, 7).setVerifyNote("수작업 확인");
        basePh.add(new UfPhase(3, "기타", null, "USER"));
        row(base, 8).setPhaseNo(3);

        List<Map<String, Object>> v = UserFlowFixtures.views();
        v.get(2).put("aiBizTerm", "입력값 검증");          // AI changed, user had changed it → kept
        v.get(4).put("aiDesc", "휴일 정보를 저장한다");     // AI changed, user had not → applied
        v.get(6).put("sqlKey", "court.send.v2");            // rule fact changed → MOD
        v.remove(7);                                        // 8 removed (only step of phase 3)
        v.remove(5);                                        // 6 removed (was a verify point)
        v.add(5, UserFlowFixtures.view(99, 2, 2, "AuditMapper#insert", "MAPPER", "MAPPER", "audit.insert", "INSERT",
                List.of("TB_AUDIT"), "Y", "Y", "N", "감사 기록", "INSERT TB_AUDIT", "LLM", 2));
        renumber(v);
        List<UfRow> next = UserFlowFixtures.raw(v, UserFlowFixtures.aiPhases()).rows();

        FlowRebaser.Result res = FlowRebaser.rebase(base, basePh, next);
        List<UfRow> rows = res.rows();
        UfRow r3 = rows.stream().filter(r -> "Validator#check".equals(r.getStepName())).findFirst().orElseThrow();
        assertThat(r3.getBizTerm()).isEqualTo("입력 검증(사용자)");
        assertThat(r3.getFlags()).contains("AI_CHANGED");
        UfRow r5 = rows.stream().filter(r -> "RestdeMapper#insert".equals(r.getStepName())).findFirst().orElseThrow();
        assertThat(r5.getDesc()).isEqualTo("휴일 정보를 저장한다");
        assertThat(r5.getFlags()).contains("AI");
        UfRow audit = rows.stream().filter(r -> "AuditMapper#insert".equals(r.getStepName())).findFirst().orElseThrow();
        assertThat(audit.getFlags()).containsExactly("NEW");
        assertThat(rows.indexOf(audit)).isEqualTo(rows.indexOf(r5) + 1);
        assertThat(audit.getPhaseNo()).isEqualTo(r5.getPhaseNo());
        UfRow send = rows.stream().filter(r -> "CourtClient#send".equals(r.getStepName())).findFirst().orElseThrow();
        assertThat(send.getFlags()).contains("MOD");
        assertThat(send.getReviewed()).isEqualTo("N");
        assertThat(send.getVerifyNote()).isEqualTo("수작업 확인");
        UfRow log = rows.stream().filter(r -> "LogUtil#log".equals(r.getStepName())).findFirst().orElseThrow();
        assertThat(log.isExcluded()).isTrue();
        assertThat(res.phases()).extracting(UfPhase::getName).containsExactly("요청 접수", "휴일 등록");
        assertThat(res.report().get("verifyLost")).isEqualTo(1);
        assertThat(res.report().get("phasesRemoved")).isEqualTo(1);
        assertThat(rows).allMatch(r -> "PREV_CONFIRMED".equals(r.getOrigin().getSource()));
        // NEW and MOD steps must be judged before confirm (E5)
        ValidationResult val = UserFlowValidator.validate(rows, res.phases(), null, origins(next), OPT, UserFlowValidator.Mode.CONFIRM);
        assertThat(val.errors()).extracting(Issue::code).contains("E5");
    }

    // ================================================================== draft merge

    @Test
    void clientCannotChangeRawFactsOrServerFlags() {
        List<UfRow> base = UserFlowFixtures.raw().rows();
        row(base, 5).getFlags().add("NEW");
        List<UfRow> client = new ArrayList<>();
        for (UfRow r : base) {
            UfRow c = r.copy();
            c.setRuleVerify("N");
            c.setStepName("hacked");
            c.setFlags(new ArrayList<>(List.of("AI")));
            client.add(c);
        }
        client.get(2).setBizTerm("  입력 검증  ");
        List<UfRow> merged = UserFlowService.merge(base, client);
        assertThat(row(merged, 5).getRuleVerify()).isEqualTo("Y");
        assertThat(row(merged, 5).getStepName()).isEqualTo("RestdeMapper#insert");
        assertThat(row(merged, 5).getFlags()).containsExactly("NEW", "AI");
        assertThat(row(merged, 3).getBizTerm()).isEqualTo("입력 검증");
    }

    @Test
    void phasesAreNormalizedInOrderOfAppearance() {
        UserFlowFixtures.Raw raw = UserFlowFixtures.raw();
        List<UfRow> rows = raw.rows();
        rows.forEach(r -> r.setPhaseNo(r.getOriginSeq() <= 4 ? 2 : 1));
        List<UfPhase> out = DraftAssembler.normalizePhases(rows, raw.phases());
        assertThat(out).extracting(UfPhase::getName).containsExactly("휴일 등록", "요청 접수");
        assertThat(rows).extracting(UfRow::getPhaseNo).containsExactly(1, 1, 1, 1, 2, 2, 2, 2);
    }
}
