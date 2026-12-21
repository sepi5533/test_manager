package com.testmanager.analyzer.testgen.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.ai.TestGenAi;
import com.testmanager.analyzer.testgen.data.PiiGuard;
import com.testmanager.analyzer.testgen.fact.FactCollector;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecMerger;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.gen.TestGenEngine;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.persist.SpecRepository;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;
import com.testmanager.analyzer.testgen.sql.VerifySqlSynthesizer;

import lombok.extern.slf4j.Slf4j;

/**
 * One flow of a generation job (step4 12.1): facts and generation (LLM calls) outside any
 * transaction, then the scenario is inserted or merged and the item recorded in its own transaction,
 * so a failure never undoes earlier flows.
 */
@Slf4j
@Component
public class FlowGenerator {

    /** Settings shared by the flows of one job. */
    /** @param reviveRetired REGENERATE also brings back a retired scenario (same ID, DRAFT) instead of skipping it */
    public record Job(long genRunId, String projectCode, String mode, String user, TestGenAi ai, Integer maxCases,
                      Long expectedLockVersion, boolean reviveRetired) {

        public Job(long genRunId, String projectCode, String mode, String user, TestGenAi ai, Integer maxCases, Long expectedLockVersion) {
            this(genRunId, projectCode, mode, user, ai, maxCases, expectedLockVersion, false);
        }
    }

    /** Outcome of a flow: DONE / SKIPPED / FAILED. */
    public record Outcome(String status, String scenarioId, Map<String, Object> stats, List<String> warnings, String error) {
    }

    private final AnalyzerProperties props;
    private final FactCollector collector;
    private final SpecRepository repo;
    private final TestSpecMapper mapper;
    private final IdAllocator ids;
    private final TransactionTemplate tx;
    private final DmlStructureParser parser = DmlStructureParser.standard();

    private final RequirementService requirements;

    public FlowGenerator(AnalyzerProperties props, FactCollector collector, SpecRepository repo, IdAllocator ids,
                         PlatformTransactionManager txm, RequirementService requirements) {
        this.requirements = requirements;
        this.props = props;
        this.collector = collector;
        this.repo = repo;
        this.mapper = repo.mapper();
        this.ids = ids;
        this.tx = new TransactionTemplate(txm);
    }

    public Outcome process(Job job, long uflowId) {
        try {
            TestGenFacts f = collector.collect(uflowId);
            String project = f.getHeader().getProjectCode();
            Spec.Scenario existing = repo.loadByFlowKey(project, f.getHeader().getFlowKeyHash());
            String skip = skipReason(job, existing);
            if (skip != null) {
                return item(job, uflowId, "SKIPPED", existing == null ? null : existing.getScenarioId(), null, null, null, null,
                        List.of(skip), null);
            }
            BizCodeResolver.Decision biz = BizCodeResolver.resolve(new BizCodeResolver.Target(f.getHeader().getFlowKey(), f.getUrlPath(),
                    f.getEntryClassFqn(), f.menuPath(), existing == null ? null : existing.getBizCode()), rules(project));
            AnalyzerProperties.Testgen tg = props.getTestgen();
            TestGenEngine.Options opt = new TestGenEngine.Options(job.maxCases() != null ? job.maxCases() : tg.getMaxCasesPerScenario(),
                    VerifySqlSynthesizer.auditPatterns(tg.getAuditColumns()), tg.getVerifySql().getMaxRows(), tg.getDefaultRoles().getDev(),
                    tg.getDefaultRoles().getTester(), tg.getDefaultRoles().getReviewer(), sidePatterns(tg), tg.getRiskCaseFactorHigh(),
                    tg.getRiskCaseFactorLow(), requirementsOf(project));
            job.ai().context(f.getFactRunId() != null ? f.getFactRunId() : f.getHeader().getBaseRunId(),
                    f.getFactFlowId() != null ? f.getFactFlowId() : f.getHeader().getBaseFlowId());
            TestGenEngine.Result r = TestGenEngine.generate(f, biz, job.user(), opt, job.ai(),
                    new PiiGuard(tg.getPii().getAccountPatterns()), parser);
            Spec.Scenario gen = r.scenario();
            gen.setGenRunId(job.genRunId());
            Map<String, Object> merge = new LinkedHashMap<>();
            String scenarioId = tx.execute(st -> existing == null ? insertNew(gen, job.user()) : regenerate(existing, gen, job, merge));
            Map<String, Object> stats = new LinkedHashMap<>(r.stats());
            if (!merge.isEmpty()) {
                stats.put("merge", merge);
            }
            return item(job, uflowId, "DONE", scenarioId, r.factsHash(), r.factsSummary(), r.aiOutput(), stats, r.warnings(), null);
        } catch (RuntimeException e) {
            log.warn("testgen run {} flow {} failed: {}", job.genRunId(), uflowId, e.toString());
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return item(job, uflowId, "FAILED", null, null, null, null, null, List.of(), msg);
        }
    }

    private static List<java.util.regex.Pattern> sidePatterns(AnalyzerProperties.Testgen tg) {
        List<java.util.regex.Pattern> out = new java.util.ArrayList<>();
        for (String p : tg.getSideTablePatterns()) {
            try {
                out.add(java.util.regex.Pattern.compile("(?i)" + p));
            } catch (RuntimeException e) {
                log.warn("side-table-patterns 무시: {} ({})", p, e.getMessage());
            }
        }
        return out;
    }

    private List<Map<String, Object>> requirementsOf(String project) {
        try {
            return requirements.list(project);
        } catch (RuntimeException e) {
            log.warn("requirement list unavailable: {}", e.toString());
            return List.of();
        }
    }

    /** NEW skips existing scenarios; REGENERATE skips RETIRED ones and drafts edited by someone else just now. */
    String skipReason(Job job, Spec.Scenario existing) {
        if (existing == null) {
            return null;
        }
        if ("NEW".equals(job.mode())) {
            return "이미 시나리오가 있음 (" + existing.getScenarioId() + ") — 재생성 모드에서만 갱신";
        }
        if ("RETIRED".equals(existing.getStatus()) && !job.reviveRetired()) {
            return "폐기된 시나리오 (" + existing.getScenarioId() + ") — [폐기된 시나리오 복원] 옵션을 켜고 재생성하면 같은 ID로 다시 만듭니다";
        }
        if (job.expectedLockVersion() != null) {
            return job.expectedLockVersion() == existing.getLockVersion() ? null
                    : "시나리오가 그 사이 수정됨 (LOCK_VERSION " + job.expectedLockVersion() + " → " + existing.getLockVersion() + ")";
        }
        if ("DRAFT".equals(existing.getStatus()) && existing.getModId() != null && !existing.getModId().equals(job.user())
                && existing.getModDt() != null && recentlyEdited(existing.getModDt())) {
            return "다른 사용자(" + existing.getModId() + ")가 편집 중인 임시 명세 — 재생성 건너뜀";
        }
        return null;
    }

    private boolean recentlyEdited(String modDt) {
        try {
            LocalDateTime t = LocalDateTime.parse(modDt);
            LocalDateTime now = mapper.dbNow();
            return t.isAfter(now.minusMinutes(props.getHitl().getLockTtlMinutes()));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private String insertNew(Spec.Scenario s, String user) {
        int no = ids.nextScenarioNo(s.getProjectCode(), s.getBizCode());
        s.setScenarioNo(no);
        s.setScenarioId(IdAllocator.scenarioId(s.getBizCode(), no));
        s.setStatus("DRAFT");
        s.setRegId(user);
        s.setModId(user);
        int floor = 0;
        for (Spec.Case c : s.getCases()) {
            int tcNo = ids.nextCaseNo(s.getProjectCode(), s.getScenarioId(), floor);
            floor = tcNo;
            c.setTcNo(tcNo);
            c.setTcId(IdAllocator.tcId(s.getBizCode(), s.getScenarioId(), tcNo));
            c.setScenarioId(s.getScenarioId());
            c.setNewYn("N");
        }
        s.setValidation(SpecValidator.validate(s).toMap());
        mapper.insertScenario(s);
        for (Spec.Case c : s.getCases()) {
            repo.insertCase(c, user);
        }
        return s.getScenarioId();
    }

    private String regenerate(Spec.Scenario loaded, Spec.Scenario gen, Job job, Map<String, Object> report) {
        Spec.Scenario old = repo.loadLocked(loaded.getScenarioId());
        if (old.getLockVersion() != loaded.getLockVersion()) {
            throw new IllegalStateException("재생성 중 시나리오가 수정됨 — 다시 시도");
        }
        Set<String> oldIds = new HashSet<>();
        int floor = 0;
        for (Spec.Case c : old.getCases()) {
            oldIds.add(c.getTcId());
            floor = Math.max(floor, c.getTcNo());
        }
        int[] fl = {floor};
        SpecMerger.Result m = SpecMerger.merge(old, gen, () -> {
            int no = ids.nextCaseNo(old.getProjectCode(), old.getScenarioId(), fl[0]);
            fl[0] = no;
            return new String[] {IdAllocator.tcId(old.getBizCode(), old.getScenarioId(), no), String.valueOf(no)};
        });
        Spec.Scenario s = m.scenario();
        s.setTestKind(gen.getTestKind());
        s.setModId(job.user());
        s.setGenRunId(job.genRunId());
        List<Object> genWarnings = new ArrayList<>();
        if (s.getOrigin().get("genWarnings") instanceof List<?> l) {
            genWarnings.addAll(l);
        }
        genWarnings.addAll(m.warnings());
        s.getOrigin().put("genWarnings", genWarnings);
        s.setValidation(SpecValidator.validate(s).toMap());
        if (mapper.updateScenario(s, old.getLockVersion()) != 1) {
            throw new IllegalStateException("시나리오 갱신 충돌");
        }
        for (String id : m.deletedTcIds()) {
            mapper.deleteCase(id);
        }
        for (Spec.Case c : s.getCases()) {
            c.setModId(job.user());
            if (!oldIds.contains(c.getTcId())) {
                repo.insertCase(c, job.user());
            } else {
                mapper.updateCase(c);
                if (!"RETIRED".equals(c.getStatus()) || !c.getSteps().isEmpty()) {
                    repo.replaceSteps(c, job.user());
                }
            }
        }
        report.putAll(m.report());
        return s.getScenarioId();
    }

    private List<BizCodeResolver.Rule> rules(String project) {
        List<BizCodeResolver.Rule> out = new ArrayList<>();
        for (Map<String, Object> r : mapper.selectBizCodes(project)) {
            out.add(new BizCodeResolver.Rule(((Number) r.get("ruleId")).intValue(), (String) r.get("bizCode"), (String) r.get("bizName"),
                    (String) r.get("matchType"), (String) r.get("matchValue"), ((Number) r.get("priority")).intValue(),
                    (String) r.get("ownerId"), "Y".equals(r.get("useYn"))));
        }
        return out;
    }

    private Outcome item(Job job, long uflowId, String status, String scenarioId, String factsHash, Map<String, Object> summary,
                         Map<String, Object> aiOut, Map<String, Object> stats, List<String> warnings, String error) {
        Map<String, Object> i = new LinkedHashMap<>();
        i.put("genRunId", job.genRunId());
        i.put("uflowId", uflowId);
        i.put("scenarioId", scenarioId);
        i.put("status", status);
        i.put("factsHash", factsHash);
        i.put("factsSummaryJson", summary == null ? null : JsonUtil.toJson(summary));
        i.put("aiOutputJson", aiOut == null || aiOut.isEmpty() ? null : JsonUtil.toJson(aiOut));
        i.put("resultSummaryJson", stats == null ? null : JsonUtil.toJson(stats));
        i.put("warningsJson", warnings == null || warnings.isEmpty() ? null : JsonUtil.toJson(warnings));
        i.put("errorMessage", error == null ? null : error.length() > 1000 ? error.substring(0, 1000) : error);
        try {
            tx.executeWithoutResult(st -> mapper.insertItem(i));
        } catch (RuntimeException e) {
            log.warn("testgen item insert failed (run {}, flow {}): {}", job.genRunId(), uflowId, e.toString());
        }
        return new Outcome(status, scenarioId, stats, warnings, error);
    }
}
