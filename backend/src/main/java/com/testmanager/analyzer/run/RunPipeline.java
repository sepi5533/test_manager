package com.testmanager.analyzer.run;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.apache.ibatis.exceptions.PersistenceException;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.ai.AiAnnotationStage;
import com.testmanager.analyzer.ai.AiRunService;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.extract.JavaFactExtractor;
import com.testmanager.analyzer.flow.FlowBuilder;
import com.testmanager.analyzer.impact.ChangeDetectionService;
import com.testmanager.analyzer.impact.ImpactService;
import com.testmanager.analyzer.impact.SourceFileHasher;
import com.testmanager.analyzer.impact.SqlColumnUseService;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.IssueFact;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.MethodSqlLink;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.model.SqlStmtFact;
import com.testmanager.analyzer.parse.JavaSourceParser;
import com.testmanager.analyzer.parse.ParserFactory;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.BatchWriter;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.persist.SequenceIdGenerator;
import com.testmanager.analyzer.source.AcquiredSource;
import com.testmanager.analyzer.source.GitSourceAcquirer;
import com.testmanager.analyzer.source.LocalSourceAcquirer;
import com.testmanager.analyzer.source.SourceAcquirer;
import com.testmanager.analyzer.source.SourceRequest;
import com.testmanager.analyzer.source.SourceScanner;
import com.testmanager.analyzer.source.SvnSourceAcquirer;
import com.testmanager.analyzer.sql.SqlAnalyzer;
import com.testmanager.analyzer.sql.SqlStandardChecker;

import lombok.extern.slf4j.Slf4j;

/**
 * Phase-1 RUN pipeline (design 6): SOURCE_READY → PARSED → SQL_ANALYZED → (META skipped)
 * → FLOW_BUILT → [FE_SCANNED → FE_PARSED → FE_LINKED for FULL / FRONTEND RUNs] → DIFFED (change detection against the base RUN)
 * → AI_DONE (step2 code analysis agent; AI-disabled mode gives rule results) → COMPLETED. A FRONTEND RUN skips the Java stages and links to its LINKED_RUN_ID. Each stage writes in its own
 * transaction after deleting what the same stage wrote before, so it can be re-run safely.
 */
@Slf4j
@Component
public class RunPipeline {

    private final AnalyzerProperties props;
    private final AnalysisRunMapper runs;
    private final BatchWriter writer;
    private final FrontendStages frontend;
    private final AiAnnotationStage ai;
    private final AiRunService aiRuns;
    private final RunSettings runSettings;
    private final com.testmanager.analyzer.system.SystemSecretService secrets;

    private final org.springframework.context.ApplicationEventPublisher events;
    private final ChangeDetectionService changes;
    private final ImpactService impact;
    private final SqlColumnUseService sqlColumns;

    public RunPipeline(AnalyzerProperties props, AnalysisRunMapper runs, BatchWriter writer, FrontendStages frontend,
                       AiAnnotationStage ai, AiRunService aiRuns, RunSettings runSettings,
                       com.testmanager.analyzer.system.SystemSecretService secrets,
                       org.springframework.context.ApplicationEventPublisher events, ChangeDetectionService changes, ImpactService impact,
                       SqlColumnUseService sqlColumns) {
        this.sqlColumns = sqlColumns;
        this.events = events;
        this.changes = changes;
        this.impact = impact;
        this.runSettings = runSettings;
        this.secrets = secrets;
        this.ai = ai;
        this.aiRuns = aiRuns;
        this.props = props;
        this.runs = runs;
        this.writer = writer;
        this.frontend = frontend;
    }

    public void execute(long runId) {
        RunRecord run = runs.findRun(runId);
        if (run == null) {
            log.warn("run {} not found", runId);
            return;
        }
        RunContext ctx = new RunContext(run, new SequenceIdGenerator(runs));
        runs.markStarted(runId);
        long started = System.currentTimeMillis();
        RunStage stage = RunStage.SOURCE_READY;
        try {
            ctx.setSettings(runSettings.of(run)); // settings snapshot of the RUN (system_info_manager 5.5)
            acquireSource(ctx);
            progress(ctx, stage);

            boolean javaStages = !"FRONTEND".equals(run.getSourceKind());
            if (javaStages) {
                stage = RunStage.PARSED;
                analyzeJava(ctx);
                progress(ctx, stage);

                stage = RunStage.SQL_ANALYZED;
                analyzeSql(ctx);
                storeSqlColumns(ctx);
                progress(ctx, stage);

                ctx.getStats().put("metaLoad", "SKIPPED"); // META_LOADED: optional, disabled in phase 1

                stage = RunStage.FLOW_BUILT;
                buildFlows(ctx);
                if (!frontend.applies(ctx)) { // BACKEND RUN: keep the view names for FRONTEND RUNs linked later
                    IssueCollector viewIssues = collector(stage);
                    frontend.storeBackendViews(ctx, viewIssues);
                    saveIssues(ctx, viewIssues);
                }
                progress(ctx, stage);
            }
            if (frontend.applies(ctx)) {
                stage = RunStage.FE_SCANNED;
                IssueCollector scanIssues = collector(stage);
                frontend.scan(ctx, scanIssues);
                saveIssues(ctx, scanIssues);
                progress(ctx, stage);

                stage = RunStage.FE_PARSED;
                IssueCollector parseIssues = collector(stage);
                frontend.parse(ctx, parseIssues);
                saveIssues(ctx, parseIssues);
                progress(ctx, stage);

                stage = RunStage.FE_LINKED;
                IssueCollector linkIssues = collector(stage);
                frontend.link(ctx, linkIssues);
                saveIssues(ctx, linkIssues);
                progress(ctx, stage);
            }
            stage = RunStage.DIFFED;
            detectChanges(ctx);
            progress(ctx, stage);
            if (javaStages) {
                stage = RunStage.AI_DONE;
                IssueCollector aiIssues = collector(stage);
                ctx.getStats().put("ai", annotate(ctx, aiIssues));
                saveIssues(ctx, aiIssues);
                progress(ctx, stage);
            } else {
                ctx.getStats().put("ai", reannotateLinked(ctx));
            }
            ctx.getStats().put("elapsedMillis", System.currentTimeMillis() - started);
            runs.markCompleted(runId, statsJson(ctx));
            log.info("run {} completed in {} ms", runId, System.currentTimeMillis() - started);
        } catch (AnalyzerException e) {
            fail(ctx, stage, e.getErrorCode(), e.getMessage(), e, started);
        } catch (PersistenceException | DataAccessException e) {
            fail(ctx, stage, ErrorCode.DB_001, rootMessage(e), e, started);
        } catch (Exception | StackOverflowError e) {
            fail(ctx, stage, defaultCode(stage), rootMessage(e), e, started);
        }
        try {
            events.publishEvent(new RunFinishedEvent(runId)); // function units, analysis sets (system_info_manager 6.3/6.4)
        } catch (RuntimeException e) {
            log.warn("run {} finished, but a follow-up failed: {}", runId, e.toString());
        }
    }

    // ------------------------------------------------------------------ stages

    /**
     * DIFFED (impact analysis phases 1-2): stores the file hashes of this RUN, compares it with its base RUN and propagates the
     * changes to the verification list. A failure
     * here is recorded (TB_CHG_RUN FAILED) but never fails the RUN.
     */
    private void detectChanges(RunContext ctx) {
        long id = ctx.runId();
        try {
            boolean feRun = "FRONTEND".equals(ctx.getRun().getSourceKind());
            List<SourceFileHasher.SrcFile> files = SourceFileHasher.scan(ctx.getSource().root(),
                    ctx.settings().getSource().getExcludeDirs(), feRun);
            if (ctx.getJava() != null) {
                // members outside the method bodies, so the next RUN can tell which component / field / constructor changed
                Map<String, Map<String, String>> members = com.testmanager.analyzer.extract.MemberFingerprint.of(ctx.getJava().types());
                files = files.stream().map(f -> "JAVA".equals(f.kind()) && members.containsKey(f.path())
                        ? new SourceFileHasher.SrcFile(f.path(), f.kind(), f.domain(), f.hash(), f.size(), f.lines(), members.get(f.path()))
                        : f).toList();
            }
            changes.storeFiles(id, files);
            ctx.getStats().put("sourceFilesHashed", files.size());
            Map<String, Object> r = impact.analyze(id, ctx.getRun().getBaseRunId());
            Object total = r.get("summary") instanceof Map<?, ?> m ? m.get("total") : null;
            Object items = r.get("impact") instanceof Map<?, ?> m ? m.get("total") : null;
            ctx.getStats().put("diff", "DONE".equals(r.get("status"))
                    ? "기준 #" + r.get("baseRunId") + " 대비 변경 " + total + "건 · 검증 대상 " + (items == null ? 0 : items) + "건"
                    : String.valueOf(r.get("status")));
        } catch (Exception | StackOverflowError e) {
            log.warn("run {} change detection failed: {}", id, e.toString());
            changes.fail(id, rootMessage(e));
            ctx.getStats().put("diff", "FAILED: " + Texts.cut(rootMessage(e), 200));
        }
    }

    private void acquireSource(RunContext ctx) throws IOException, InterruptedException {
        RunRecord run = ctx.getRun();
        IssueCollector issues = collector(RunStage.SOURCE_READY);
        SourceRequest req = new SourceRequest(run.getVcsType(), run.getRepoUrl(), run.getSourcePath(),
                run.getBranch(), run.getRequestedRevision());
        SourceAcquirer acquirer = acquirer(run.getVcsType(), run.getProjectCode());
        Path workDir = Path.of(props.getWorkspaceDir(), "runs", String.valueOf(ctx.runId()));

        AcquiredSource src = null;
        int attempts = "LOCAL".equals(run.getVcsType()) ? 1 : Math.max(1, props.getSource().getRetryCount());
        for (int i = 1; i <= attempts && src == null; i++) {
            try {
                deleteRecursively(workDir);
                Files.createDirectories(workDir);
                src = acquirer.acquire(req, workDir);
            } catch (IllegalArgumentException e) {
                throw new AnalyzerException(ErrorCode.API_001, e.getMessage());
            } catch (Exception e) {
                log.warn("run {} source attempt {}/{} failed: {}", ctx.runId(), i, attempts, e.getMessage());
                if (i == attempts) {
                    throw new AnalyzerException(ErrorCode.SRC_001, "소스 확보 실패: " + rootMessage(e), e);
                }
                Thread.sleep(props.getSource().getRetryIntervalSeconds() * 1000L);
            }
        }
        ctx.setSource(src);
        if (src.commitId() != null) {
            runs.updateCommit(ctx.runId(), src.commitId());
        }

        // effective settings: global ← system rules ← source unit ← RUN request (system_info_manager 5.4)
        AnalyzerProperties set = ctx.settings();
        SourceScanner scanner = new SourceScanner(set.getSource().getExcludeDirs(),
                set.getSource().isIncludeTestSources(), set.getSql().getMapperPatterns(),
                set.getSource().getLibDirs(), Charset.forName(set.getCharsetFallback()));
        ctx.setInventory(scanner.scan(src.root(), issues));
        Map<String, Object> s = ctx.getStats();
        s.put("commitId", src.commitId());
        s.put("javaFiles", ctx.getInventory().javaFiles().size());
        s.put("mapperXmlFiles", ctx.getInventory().mapperXmlFiles().size());
        s.put("sourceRoots", ctx.getInventory().sourceRoots().size());
        s.put("dependencyJars", ctx.getInventory().dependencyJars().size());
        s.put("fallbackDecodedFiles", ctx.getInventory().fallbackDecodedFiles());
        saveIssues(ctx, issues);
    }

    private void analyzeJava(RunContext ctx) {
        IssueCollector issues = collector(RunStage.PARSED);
        var inv = ctx.getInventory();
        ParserFactory.Setup setup = ParserFactory.create(inv.sourceRoots(), inv.dependencyJars(),
                ctx.settings().getLanguageLevel(), issues);
        JavaSourceParser.Result parsed = JavaSourceParser.parse(setup.parser(), inv.javaFiles(), issues);
        int total = inv.javaFiles().size();
        Map<String, Object> s = ctx.getStats();
        s.put("loadedJars", setup.loadedJars());
        s.put("javaFilesParsed", parsed.units().size());
        s.put("javaParseFailed", parsed.failed());
        s.put("parseSuccessRate", total == 0 ? 100.0 : Math.round(parsed.units().size() * 1000.0 / total) / 10.0);
        if (total > 0 && (double) parsed.failed() / total > props.getParse().getMaxFailureRate()) {
            saveIssues(ctx, issues);
            throw new AnalyzerException(ErrorCode.PARSE_001, "Java 파싱 실패율 " + parsed.failed() + "/" + total
                    + " 이 임계치(" + props.getParse().getMaxFailureRate() + ")를 초과");
        }

        JavaFactExtractor extractor = new JavaFactExtractor(new JavaFactExtractor.Settings(
                ctx.settings().getEntry().getCustomAnnotations(), ctx.settings().getEntry().getInterfaces(),
                ctx.settings().getEntry().getAnnotationTypes(), ctx.settings().getExternal().getCalls(), props.getParse().getSnippetMaxChars()));
        JavaFactExtractor.Result java = extractor.extract(parsed.units(), inv.mapperNamespaces(), ctx.getIds(), issues);
        ctx.setJava(java);
        s.putAll(java.stats());

        long id = ctx.runId();
        var typeFields = com.testmanager.analyzer.extract.TypeFieldExtractor.extract(java.types());
        s.put("typeFieldCount", typeFields.size());
        writer.inTransaction(b -> {
            b.add(m -> m.deleteTypeFields(id));
            for (var tf : typeFields) {
                b.add(m -> m.insertTypeField(id, tf));
            }
            b.add(m -> m.deleteParams(id));
            b.add(m -> m.deleteCalls(id));
            b.add(m -> m.deleteMemberRefs(id));
            b.add(m -> m.deleteTypeRels(id));
            b.add(m -> m.deleteMethodOverrides(id));
            b.add(m -> m.deleteMethods(id));
            for (MethodFact f : java.methods()) {
                b.add(m -> m.insertMethod(id, f));
                for (ParamFact p : f.getParams()) {
                    b.add(m -> m.insertParam(id, p));
                }
            }
            for (CallFact c : java.calls()) {
                b.add(m -> m.insertCall(id, c));
            }
            for (var r : java.refs()) {
                b.add(m -> m.insertMemberRef(id, r));
            }
            for (var r : java.inheritance().types()) {
                b.add(m -> m.insertTypeRel(id, r));
            }
            for (var o : java.inheritance().overrides()) {
                b.add(m -> m.insertMethodOverride(id, o));
            }
        });
        saveIssues(ctx, issues);
    }

    private void analyzeSql(RunContext ctx) {
        IssueCollector issues = collector(RunStage.SQL_ANALYZED);
        SqlAnalyzer analyzer = new SqlAnalyzer(props.getSql().getIncludeMaxDepth());
        SqlAnalyzer.Result sql = analyzer.analyze(ctx.getInventory().mapperXmlFiles(), ctx.getJava().types(),
                ctx.getJava().methods(), ctx.getJava().calls(), ctx.getIds(), issues);
        ctx.setSql(sql);
        ctx.getStats().putAll(sql.stats());
        long id = ctx.runId();
        writer.inTransaction(b -> {
            b.add(m -> m.deleteSqlMaps(id));
            b.add(m -> m.deleteSqls(id));
            for (SqlStmtFact f : sql.statements()) {
                b.add(m -> m.insertSql(id, f));
            }
            for (MethodSqlLink l : sql.links()) {
                b.add(m -> m.insertSqlMap(id, l));
            }
        });
        saveIssues(ctx, issues);
        // every violation is kept: the list is the work list for the fixes, so no limit per code
        IssueCollector standard = new IssueCollector(SqlStandardChecker.STAGE, Integer.MAX_VALUE);
        ctx.getStats().put("sqlStandardErrors", SqlStandardChecker.check(sql.statements(), standard));
        saveIssues(ctx, standard);
    }

    /** Columns of the SQL, with the dictionary of the target DB when it can be reached. A failure is recorded and never fails the RUN. */
    private void storeSqlColumns(RunContext ctx) {
        try {
            ctx.getStats().put("sqlColumns", sqlColumns.store(ctx.runId()));
        } catch (RuntimeException | StackOverflowError e) {
            log.warn("run {} SQL columns failed: {}", ctx.runId(), e.toString());
            ctx.getStats().put("sqlColumns", "FAILED: " + Texts.cut(rootMessage(e), 200));
        }
    }

    private void buildFlows(RunContext ctx) {
        IssueCollector issues = collector(RunStage.FLOW_BUILT);
        FlowBuilder builder = new FlowBuilder(
                new FlowBuilder.Settings(ctx.settings().getFlow().getMaxDepth(), ctx.settings().getFlow().getMaxStepsPerFlow(),
                        ctx.settings().getFlow().getExcludePatterns()),
                ctx.getJava().methods(), ctx.getJava().calls(), ctx.getSql().statements(), ctx.getSql().links(),
                ctx.getIds(), issues);
        List<FlowFact> flows = builder.buildAll();
        ctx.setFlows(flows);
        Map<String, Object> s = ctx.getStats();
        s.put("flows", flows.size());
        s.put("flowSteps", flows.stream().mapToInt(FlowFact::getStepCount).sum());
        s.put("flowVerifyPoints", flows.stream().mapToInt(FlowFact::getVerifyPointCount).sum());
        s.put("flowCycleCuts", flows.stream().mapToInt(FlowFact::getCycleCutCount).sum());
        s.put("flowUnresolvedSteps", flows.stream().mapToInt(FlowFact::getUnresolvedCount).sum());
        s.put("flowsTruncated", flows.stream().filter(FlowFact::isTruncated).count());
        long id = ctx.runId();
        writer.inTransaction(b -> {
            b.add(m -> m.deleteSteps(id));
            b.add(m -> m.deleteFlows(id));
            for (FlowFact f : flows) {
                b.add(m -> m.insertFlow(id, f));
                for (FlowStep st : f.getSteps()) {
                    b.add(m -> m.insertStep(id, st));
                }
            }
        });
        saveIssues(ctx, issues);
    }

    /**
     * AI_DONE (step2 design 5.1). AI problems are recorded as issues and in the stats and never fail the
     * RUN; database errors still do (DB-001), like every other stage.
     */
    private Object annotate(RunContext ctx, IssueCollector issues) {
        try {
            return ai.runStage(ctx, issues);
        } catch (PersistenceException | DataAccessException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("run {} AI stage failed: {}", ctx.runId(), rootMessage(e), e);
            issues.error(ErrorCode.AI_006, "AI 단계 오류: " + Texts.cut(rootMessage(e), 500), null, null, null);
            return Map.of("mode", "FAILED", "error", Texts.cut(rootMessage(e), 300));
        }
    }

    /**
     * A FRONTEND RUN has no flows of its own. With options.ai=ON it queues the AI re-annotation of its
     * linked BACKEND RUN, so the flows are interpreted again with the screen and menu facts just stored.
     * The job runs on the same single worker after this RUN completes; a failure to queue never fails the RUN.
     */
    private Object reannotateLinked(RunContext ctx) {
        Object opt = JsonUtil.toMap(ctx.getRun().getOptionsJson()).get("ai");
        Long linked = ctx.getRun().getLinkedRunId();
        if (!"ON".equalsIgnoreCase(String.valueOf(opt)) || linked == null) {
            return "SKIPPED (no flows in a FRONTEND RUN)";
        }
        try {
            aiRuns.annotateRun(linked, null, "FRONTEND RUN " + ctx.runId());
            log.info("run {}: AI re-annotation of linked run {} queued", ctx.runId(), linked);
            return Map.of("mode", "LINKED_REANNOTATE", "linkedRunId", linked, "state", "QUEUED");
        } catch (RuntimeException e) {
            log.warn("run {}: AI re-annotation of linked run {} not queued: {}", ctx.runId(), linked, rootMessage(e));
            return Map.of("mode", "LINKED_REANNOTATE", "linkedRunId", linked, "state", "NOT_QUEUED",
                    "error", Texts.cut(rootMessage(e), 300));
        }
    }

    // ------------------------------------------------------------------ helpers

    /** VCS account: the system secrets (TB_SYS_SECRET) first, then the global .env values (system_info_manager 5.6). */
    private SourceAcquirer acquirer(String vcsType, String systemCode) {
        AnalyzerProperties.Source s = props.getSource();
        return switch (vcsType) {
            case "LOCAL" -> new LocalSourceAcquirer(s.getAllowedLocalRoots());
            case "GIT" -> {
                var acc = secrets.gitAccount(systemCode, s.getGitUsername(), s.getGitPassword());
                yield new GitSourceAcquirer(acc.username(), acc.password());
            }
            case "SVN" -> {
                var acc = secrets.svnAccount(systemCode, s.getSvnUsername(), s.getSvnPassword());
                yield new SvnSourceAcquirer(s.getSvnCommand(), acc.username(), acc.password(), s.getSvnTimeoutMinutes());
            }
            default -> throw new AnalyzerException(ErrorCode.API_001, "unknown vcsType " + vcsType);
        };
    }

    private IssueCollector collector(RunStage stage) {
        return new IssueCollector(stage.name(), props.getIssue().getMaxPerCode());
    }

    private void saveIssues(RunContext ctx, IssueCollector issues) {
        ctx.getIssueCounts().put(issues.stage(), new LinkedHashMap<>(issues.counts()));
        long id = ctx.runId();
        writer.inTransaction(b -> {
            b.add(m -> m.deleteIssues(id, issues.stage()));
            for (IssueFact f : issues.issues()) {
                b.add(m -> m.insertIssue(id, f));
            }
        });
    }

    private void progress(RunContext ctx, RunStage stage) {
        runs.updateProgress(ctx.runId(), stage.name(), statsJson(ctx));
    }

    private String statsJson(RunContext ctx) {
        Map<String, Object> all = new LinkedHashMap<>(ctx.getStats());
        all.put("issues", ctx.getIssueCounts());
        return JsonUtil.toJson(all);
    }

    private void fail(RunContext ctx, RunStage stage, ErrorCode code, String message, Throwable e, long started) {
        log.error("run {} failed at {} ({}): {}", ctx.runId(), stage, code.code(), message, e);
        ctx.getStats().put("elapsedMillis", System.currentTimeMillis() - started);
        try {
            runs.markFailed(ctx.runId(), stage.name(), code.code(), Texts.cut(message, 1000), statsJson(ctx));
        } catch (RuntimeException ex) {
            log.error("could not record failure of run {}", ctx.runId(), ex);
        }
    }

    private static ErrorCode defaultCode(RunStage stage) {
        return switch (stage) {
            case SOURCE_READY -> ErrorCode.SRC_001;
            case PARSED -> ErrorCode.PARSE_001;
            case SQL_ANALYZED -> ErrorCode.SQL_001;
            case FE_SCANNED, FE_PARSED, FE_LINKED -> ErrorCode.FE_001;
            case AI_DONE -> ErrorCode.AI_006;
            default -> ErrorCode.FLOW_001;
        };
    }

    private static String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        String msg = t.getMessage() == null ? t.getClass().getSimpleName() : t.getClass().getSimpleName() + ": " + t.getMessage();
        return msg.lines().findFirst().orElse(msg);
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                p.toFile().setWritable(true); // Git pack files are read-only on Windows
                Files.delete(p);
            }
        }
    }
}
