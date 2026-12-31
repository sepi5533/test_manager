package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.testgen.ai.CaseRefiner;
import com.testmanager.analyzer.testgen.ai.ParamValueFiller;
import com.testmanager.analyzer.testgen.ai.SqlAssistant;
import com.testmanager.analyzer.testgen.ai.TestGenAi;
import com.testmanager.analyzer.testgen.data.InputAssembler;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.data.ParamSchemaBuilder;
import com.testmanager.analyzer.testgen.data.PiiGuard;
import com.testmanager.analyzer.testgen.data.SqlConstraints;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.gen.CaseCandidateDeriver.Candidate;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;
import com.testmanager.analyzer.testgen.sql.SqlPrep;

/**
 * Generation of one confirmed flow, G1–G5 without persistence (step4 4.2): skeleton, candidates (+T1),
 * parameter schema and values (+T2), verify queries (+T3), procedure. IDs are assigned and the result
 * validated / merged / stored by the service.
 */
public final class TestGenEngine {

    /** Settings of a generation. */
    public record Options(int maxCases, List<Pattern> auditColumns, int maxRows, String devId, String testerId, String reviewerId,
                          List<Pattern> sideTables, double riskHigh, double riskLow, List<Map<String, Object>> requirements) {
        public Options(int maxCases, List<Pattern> auditColumns, int maxRows, String devId, String testerId, String reviewerId) {
            this(maxCases, auditColumns, maxRows, devId, testerId, reviewerId, List.of(), 1.5, 0.75, List.of());
        }
    }

    /** One flow's result. */
    public record Result(Spec.Scenario scenario, List<String> warnings, Map<String, Object> aiOutput, Map<String, Object> stats,
                         String factsHash, Map<String, Object> factsSummary) {
    }

    private TestGenEngine() {
    }

    public static Result generate(TestGenFacts f, BizCodeResolver.Decision biz, String owner, Options o, TestGenAi ai, PiiGuard pii,
                                  DmlStructureParser parser) {
        List<String> warnings = new ArrayList<>(f.getWarnings());
        Map<String, Object> aiOut = new LinkedHashMap<>();
        // G3 schema (needs the mapper bind paths for Map parameters)
        Set<String> binds = new LinkedHashSet<>();
        for (TestGenFacts.Sql s : f.getSqls().values()) {
            if (s.staticSql() != null) {
                binds.addAll(SqlPrep.of(s.staticSql()).binds().values());
            }
        }
        ParamSchema schema = ParamSchemaBuilder.build(f, binds);
        warnings.addAll(schema.warnings());

        // G4 verify points (+T3)
        QueryPlanner.Plan plan = QueryPlanner.plan(f, schema, o.auditColumns(), o.maxRows(), parser);
        List<String> planWarnings = new ArrayList<>(plan.warnings());
        Map<String, Object> t3 = new LinkedHashMap<>();
        for (QueryPlanner.Point p : plan.points()) {
            if (!p.needsAssist()) {
                continue;
            }
            String before = p.warning;
            String w = SqlAssistant.assist(ai, f, schema, p, o.maxRows(), t3);
            if (p.reflected != null && before != null) {
                planWarnings.remove(before);
            }
            if (w != null) {
                planWarnings.add(w);
            }
        }
        if (!t3.isEmpty()) {
            aiOut.put("T3", t3);
        }
        warnings.addAll(planWarnings);
        // SQL facts of the schema: WHERE keys of DELETE/UPDATE and NOT NULL / length of written columns
        int requiredBefore = (int) schema.nodes().stream().filter(ParamSchema.Node::required).count();
        SqlConstraints.Result sqlRules = SqlConstraints.apply(f, schema, plan, o.auditColumns());
        // verification scope (core / side tables), risk profile, target data preparation
        VerifyScope.Result scope = VerifyScope.classify(f, plan, o.sideTables());
        VerifyScope.apply(plan, scope);
        if (scope.commonOnly()) {
            warnings.add("W2:업무 테이블 DML이 분석되지 않아 공통 테이블(" + String.join(", ", scope.core())
                    + ")만 검증 대상으로 잡힘 — 업무 테이블 검증 쿼리를 직접 추가하거나 공통 서비스 매핑 확인");
        }
        HeaderBuilder.Profile profile = HeaderBuilder.profile(f, plan, scope);
        DataPrepBuilder.Prep prep = DataPrepBuilder.build(plan, scope, schema);
        if (prep == null) {
            String why = DataPrepBuilder.missingReason(plan, scope, schema);
            if (why != null) {
                warnings.add("W8:" + why);
            }
        }
        // query scenarios: fit the search inputs to the data (and add data for the login user) before the steps
        Map<String, Object> fit = prep == null ? QueryFitBuilder.build(f, schema) : null;

        // G1 skeleton
        Spec.Scenario sc = ScenarioBuilder.build(f, plan, biz.bizCode(), owner);
        String fullDesc = sc.getBizDesc(); // summary + menu + verify targets: context of the AI pass
        sc.setBizDesc(Texts.cut(ScenarioBuilder.summary(f), 4000));
        sc.getOrigin().put("bizDesc", sc.getBizDesc());
        sc.getOrigin().put("bizCodeSource", biz.source());
        String channel = StepPlanner.channel(f);
        sc.setTestKind(StepPlanner.testKind(f, channel));
        sc.setHeader(HeaderBuilder.scenario(f, channel, profile, scope, o.requirements(), sc.getScenarioName()));
        sc.getOrigin().put("screenLink", f.getScreenLink());
        if (StepPlanner.backendOnly(f) && !"NO_SCREEN".equals(f.getScreenLink())) {
            warnings.add("W3:화면에서 호출하지 않는 엔드포인트(" + f.getScreenLink() + ") — 백엔드 API 테스트로 생성: 권한·응답·DB 반영 확인");
        }
        if ("UI".equals(channel) && f.getMenus().size() > 1) {
            warnings.add("W3:실행 메뉴 후보가 " + f.getMenus().size() + "개 — 첫 번째(" + f.getMenus().get(0).menuId() + ") 사용, 확인 필요");
        }
        TestGenFacts.ScreenEvidence ev = f.getScreenEvidence();
        if ("UI".equals(channel) && f.getMenus().isEmpty() && (ev == null || ev.menuId() == null)) {
            warnings.add("W3:UI 호출은 있으나 메뉴 매핑이 없음 — 메뉴 지정 필요(E5)");
        } else if ("UI".equals(channel) && f.getMenus().isEmpty()) {
            warnings.add("W6:메뉴는 URL 모듈 기준으로 연결함(" + ev.menuPath() + ") — 다른 메뉴에서 실행하면 메뉴 ID 수정");
        }
        if ("UI".equals(channel) && StepPlanner.unknownTrigger(f)) {
            warnings.add("W3:화면에서 이 요청을 보내는 버튼을 찾지 못함 — 실행하면 해당 단계에서 BLOCK, 동작 단계에 버튼 지정 필요");
        }
        if ("UI".equals(channel) && f.getUiCalls().isEmpty() && ev != null) {
            warnings.add("W3:화면 API 호출 기록이 없어 화면 연결 근거(" + (ev.trigger() == null ? "-" : ev.trigger())
                    + ")로 UI 단계 생성 — 버튼 위치 확인 권장");
            sc.getOrigin().put("screenEvidence", ev.screenFile() == null ? ev.trigger() : ev.screenFile()
                    + (ev.line() == null ? "" : ":" + ev.line()));
        }

        // G2 candidates (+T1)
        List<BranchHint> hints = BranchHintExtractor.extract(f, schema);
        int cap = HeaderBuilder.maxCases(o.maxCases(), profile.risk(), o.riskHigh(), o.riskLow());
        String insertHash = plan.points().stream().filter(p -> p.structure != null && p.structure.dmlType() != null
                && p.structure.dmlType().startsWith("INSERT") && "CORE".equals(scope.role(VerifyScope.table(p))))
                .map(p -> p.step.stepPathHash() == null ? "000000000000" : p.step.stepPathHash()).findFirst().orElse(null);
        List<Candidate> possible = CaseCandidateDeriver.withIntegrityCases(
                CaseCandidateDeriver.derive(f, schema, hints, sc.getScenarioName(), plan.stepSeqs(), Integer.MAX_VALUE), schema, prep,
                profile, sc.getScenarioName(), plan.stepSeqs(), insertHash);
        List<Candidate> candidates = new ArrayList<>(possible.subList(0, Math.min(cap, possible.size())));
        CaseRefiner.Result refined = CaseRefiner.refine(ai, f, schema, hints, plan, candidates, sc.getScenarioName(), fullDesc,
                channel, cap);
        warnings.addAll(refined.warnings());
        if (refined.raw() != null) {
            aiOut.put("T1", refined.raw());
        }
        if (refined.scenarioDesc() != null && !refined.scenarioDesc().isBlank()) {
            String ruleDesc = sc.getBizDesc();
            sc.setBizDesc(Texts.cut(refined.scenarioDesc().strip(), 4000));
            sc.getOrigin().put("bizDesc", sc.getBizDesc());
            sc.getOrigin().put("ruleBizDesc", ruleDesc);
            sc.setSource("AI");
            sc.setAiModel(ai.model(com.testmanager.analyzer.testgen.ai.TestGenPrompts.Pass.T1));
        }
        sc.setPromptVer(ai.enabled() || refined.raw() != null ? ai.promptVersion() : null);

        // cases: values (+T2), steps, queries
        List<String> terms = new ArrayList<>();
        f.getPhases().forEach(p -> {
            if (p.name() != null) {
                terms.add(p.name());
            }
        });
        f.getSteps().stream().filter(s -> s.bizTerm() != null).forEach(s -> terms.add(s.bizTerm()));
        Map<String, Object> t2 = new LinkedHashMap<>();
        int piiReplaced = 0;
        int aiValueRejected = 0;
        for (CaseRefiner.Refined r : refined.cases()) {
            Candidate cand = r.base();
            Spec.Case c = new Spec.Case();
            c.setTcKey(cand.tcKey());
            c.setTcType(cand.type());
            c.setTcName(Texts.cut(r.name() == null || r.name().isBlank() ? cand.name() : r.name(), 255));
            c.setPurpose(r.purpose() == null ? cand.purpose() : r.purpose());
            c.setPrecondition(r.precondition());
            c.setExpectedKind(cand.expected());
            c.setBranch(cand.branch());
            c.setExecChannel(channel);
            if ("UI".equals(channel) && !f.getMenus().isEmpty()) {
                c.setMenuId(f.getMenus().get(0).menuId());
                c.setStartScreenKey(f.getMenus().get(0).entryScreenKey());
            } else if ("UI".equals(channel) && ev != null) {
                c.setMenuId(ev.menuId());
                c.setStartScreenKey(ev.screenKey());
            }
            c.setPriority(HeaderBuilder.priority(cand.type(), profile.risk()));
            c.setHeader(HeaderBuilder.caseHeader(c, sc.getHeader()));
            String category = String.valueOf(c.getHeader().get("testCategory"));
            if (prep != null && !"NOT_FOUND".equals(category)) {
                c.setDataPrep(prep.spec("ALREADY_DONE".equals(category)));
            } else if (fit != null && ("NORMAL".equals(category) || "BRANCH".equals(category))) {
                c.setDataPrep(new LinkedHashMap<>(fit));
            }
            if (c.getPrecondition() == null || c.getPrecondition().isBlank()) {
                c.setPrecondition(Texts.cut(casePrecondition(sc, category, prep), 1000));
            }
            c.setDevId(o.devId());
            c.setTesterId(o.testerId());
            c.setReviewerId(o.reviewerId());
            c.setSource(r.source());
            c.setEvidence(new ArrayList<>(cand.evidence()));
            c.setTargetSteps(new ArrayList<>(cand.targetSteps()));
            if (cand.failStep() != null && !c.getTargetSteps().isEmpty() && !c.getTargetSteps().contains(cand.failStep())
                    && plan.point(cand.failStep()) != null) {
                c.getTargetSteps().add(cand.failStep());
            }

            ParamValueFiller.Result values = ParamValueFiller.fill(ai, schema, cand, c.getTcName(), c.getPurpose(), terms);
            if (values.raw() != null) {
                t2.put(cand.tcKey(), values.raw());
            }
            InputAssembler.Result in = InputAssembler.assemble(schema, cand.overrides(), cand.omit(), values.values(), pii);
            piiReplaced += in.piiReplaced().size();
            aiValueRejected += in.aiRejected().size();
            c.setSteps(StepPlanner.plan(f, schema, plan, c, cand, in.nested()));
            if ("DUPLICATE".equals(category)) {
                duplicateRequest(c);
            }
            c.setVerifyMethod(Texts.cut(r.verifyMethod() != null ? r.verifyMethod() : ruleVerifyMethod(c, f), 1000));

            Map<String, Object> origin = new LinkedHashMap<>();
            origin.put("tcName", c.getTcName());
            origin.put("tcType", c.getTcType());
            origin.put("purpose", c.getPurpose());
            origin.put("precondition", c.getPrecondition());
            origin.put("verifyMethod", c.getVerifyMethod());
            origin.put("expectedKind", c.getExpectedKind());
            origin.put("execChannel", c.getExecChannel());
            origin.put("menuId", c.getMenuId());
            origin.put("startScreenKey", c.getStartScreenKey());
            origin.put("priority", c.getPriority());
            origin.put("evidence", c.getEvidence());
            origin.put("candidate", cand.id());
            origin.put("header", new LinkedHashMap<>(c.getHeader()));
            if (c.getDataPrep() != null) {
                origin.put("dataPrep", JsonUtil.toMap(JsonUtil.toJson(c.getDataPrep())));
            }
            if (!in.piiReplaced().isEmpty()) {
                origin.put("piiReplaced", in.piiReplaced());
            }
            if (values.notes() != null) {
                origin.put("valueNotes", values.notes());
            }
            if (!in.aiRejected().isEmpty()) {
                origin.put("aiValueRejected", in.aiRejected());
            }
            c.setOrigin(origin);
            sc.getCases().add(c);
        }
        if (!t2.isEmpty()) {
            aiOut.put("T2", t2);
        }
        Spec.Case normal = sc.getCases().stream().filter(c -> CaseCandidateDeriver.NORMAL.equals(c.getTcType())).findFirst()
                .orElse(sc.getCases().isEmpty() ? null : sc.getCases().get(0));
        sc.getHeader().put("businessSteps", String.join("\n", HeaderBuilder.businessSteps(normal, scope)));
        sc.getOrigin().put("header", new LinkedHashMap<>(sc.getHeader()));
        sc.getOrigin().put("genWarnings", warnings);
        Map<String, Object> caseRules = CaseRuleReport.build(schema, hints, requiredBefore, sqlRules, possible,
                refined.cases().stream().map(CaseRefiner.Refined::base).toList(), cap);
        caseRules.put("risk", profile.risk());
        caseRules.put("baseMaxCases", o.maxCases());
        sc.getOrigin().put("caseRules", caseRules);

        Map<String, Object> stats = stats(sc, plan, piiReplaced, aiValueRejected, biz);
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("uflowId", f.getHeader().getUflowId());
        summary.put("versionNo", f.getHeader().getVersionNo());
        summary.put("steps", f.getSteps().size());
        summary.put("verifyPoints", plan.stepSeqs());
        summary.put("params", schema.nodes().size());
        summary.put("branches", hints.size());
        summary.put("candidates", candidates.size());
        summary.put("possibleCandidates", possible.size());
        summary.put("requiredParams", schema.nodes().stream().filter(ParamSchema.Node::required).count());
        summary.put("sqlRequired", sqlRules.requiredByKey() + sqlRules.requiredByNotNull());
        summary.put("tablesWithoutMeta", List.copyOf(sqlRules.tablesWithoutMeta()));
        summary.put("channel", channel);
        return new Result(sc, warnings, aiOut, stats, factsHash(f, schema), summary);
    }

    /** Rule precondition of a case: the scenario's lines plus what the case category needs. */
    static String casePrecondition(Spec.Scenario sc, String category, DataPrepBuilder.Prep prep) {
        List<String> l = new ArrayList<>();
        String base = sc.head("precondition");
        if (base != null && !base.isBlank() && !"없음".equals(base)) {
            for (String line : base.split("\n")) {
                if ("AUTH".equals(category) && line.startsWith("테스트 환경 계정으로 로그인")) {
                    continue;
                }
                if (("NOT_FOUND".equals(category) || "ALREADY_DONE".equals(category)) && line.contains("대상 데이터가 존재해야 함")) {
                    continue;
                }
                l.add(line);
            }
        }
        switch (category) {
            case "NOT_FOUND" -> l.add("대상 키는 존재하지 않는 값(TM_NOTFOUND_9 등)을 사용");
            case "ALREADY_DONE" -> l.add("이미 처리된 행이 있어야 함 (" + (prep == null ? "" : prep.flagColumn() + " = '" + prep.flagValue() + "'")
                    + " — 실행 시 자동 선택)");
            case "AUTH" -> l.add("해당 기능 권한이 없는 계정으로 로그인 (테스트 환경 보조 계정 또는 직접 로그인)");
            case "DUPLICATE" -> l.add("같은 요청을 연속 두 번 전송 (실행기가 자동 반복)");
            default -> {
            }
        }
        return l.isEmpty() ? null : String.join("\n", l);
    }

    /** DUPLICATE: the action step is sent twice; an INSERT verify query expects exactly one new row. */
    static void duplicateRequest(Spec.Case c) {
        for (Spec.Step s : c.getSteps()) {
            if ("UI_ACTION".equals(s.getActionKind()) || "API_CALL".equals(s.getActionKind())) {
                Map<String, Object> t = s.getTarget() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(s.getTarget());
                t.put("repeat", 2);
                s.setTarget(t);
                s.setActionDesc(Texts.cut(s.getActionDesc() + " (같은 요청 2회 연속)", 1000));
            }
            for (Spec.Query q : s.getQueries()) {
                if (q.getDmlType() != null && q.getDmlType().startsWith("INSERT") && q.getExpected() != null) {
                    q.getExpected().put("rowCount", Map.of("op", "=", "value", 1));
                    q.setExpectedResult((q.getExpectedResult() == null ? "" : q.getExpectedResult() + " ") + "(중복 전송에도 1건만 반영)");
                }
            }
        }
    }

    static String priority(String type) {
        return switch (type) {
            case CaseCandidateDeriver.NORMAL, CaseCandidateDeriver.ALTERNATE -> "H";
            case CaseCandidateDeriver.EXCEPTION -> "M";
            default -> "L";
        };
    }

    /** 7.4 VERIFY_METHOD rule text. */
    static String ruleVerifyMethod(Spec.Case c, TestGenFacts f) {
        List<String> parts = new ArrayList<>();
        Set<String> tables = new LinkedHashSet<>();
        int n = 0;
        boolean ext = false;
        for (Spec.Step s : c.getSteps()) {
            for (Spec.Query q : s.getQueries()) {
                if ("SQL".equals(q.getVerifyKind())) {
                    n++;
                    if (q.getTargetTable() != null) {
                        tables.add(q.getTargetTable());
                    }
                } else {
                    ext = true;
                }
            }
        }
        boolean ok = CaseCandidateDeriver.REFLECTED.equals(c.getExpectedKind());
        if (n > 0) {
            parts.add("[DB] " + String.join(", ", tables) + (ok ? " 반영" : " 미반영") + " 확인 (검증 쿼리 " + n + "건)");
        }
        if (ext) {
            parts.add("[연계] 대외 요청·응답 확인");
        }
        if ("UI".equals(c.getExecChannel())) {
            parts.add(ok ? "[화면] 처리 결과 메시지 확인" : "[화면] 오류 메시지 확인");
        } else if ("API".equals(c.getExecChannel())) {
            parts.add(ok ? "[응답] 정상 응답 확인" : "[응답] 오류 응답 확인");
        }
        for (Integer seq : c.getTargetSteps()) {
            TestGenFacts.Step s = f.step(seq);
            if (s != null && s.verifyNote() != null && !s.verifyNote().isBlank()) {
                parts.add(s.verifyNote().strip());
            }
        }
        return String.join("\n", parts);
    }

    static Map<String, Object> stats(Spec.Scenario sc, QueryPlanner.Plan plan, int pii, int aiRejected, BizCodeResolver.Decision biz) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cases", sc.getCases().size());
        Map<String, Integer> mix = new LinkedHashMap<>();
        sc.getCases().forEach(c -> mix.merge(c.getTcType(), 1, Integer::sum));
        m.put("typeMix", mix);
        int rule = 0;
        int aiSql = 0;
        int missing = 0;
        Map<String, Integer> conf = new LinkedHashMap<>();
        for (QueryPlanner.Point p : plan.points()) {
            if (!"SQL".equals(p.kind) && !"SELECT".equals(p.kind) && !"NONE".equals(p.kind)) {
                continue;
            }
            if (p.reflected == null) {
                missing++;
            } else if ("AI".equals(p.reflected.getSqlSource())) {
                aiSql++;
            } else {
                rule++;
            }
            if (p.reflected != null) {
                conf.merge(p.reflected.getConfidence(), 1, Integer::sum);
            }
        }
        m.put("sqlRule", rule);
        m.put("sqlAi", aiSql);
        m.put("sqlMissing", missing);
        m.put("keyConfidence", conf);
        m.put("piiReplaced", pii);
        m.put("aiValueRejected", aiRejected);
        m.put("bizCodeFallback", biz.needsReview() ? 1 : 0);
        return m;
    }

    static String factsHash(TestGenFacts f, ParamSchema schema) {
        Map<String, Object> m = new LinkedHashMap<>();
        List<Object> steps = new ArrayList<>();
        f.getSteps().forEach(s -> steps.add(List.of(s.stepSeq(), String.valueOf(s.stepPathHash()), String.valueOf(s.sqlKey()),
                s.verifyPoint(), String.valueOf(s.bizTerm()))));
        m.put("steps", steps);
        Map<String, Object> sqls = new LinkedHashMap<>();
        f.getSqls().forEach((k, v) -> sqls.put(k, String.valueOf(v.staticSql())));
        m.put("sqls", sqls);
        m.put("schema", schema.jsonSchema());
        m.put("menus", f.getMenus().stream().map(TestGenFacts.Menu::menuId).toList());
        return HashUtil.sha256Hex(JsonUtil.toJson(m));
    }
}
