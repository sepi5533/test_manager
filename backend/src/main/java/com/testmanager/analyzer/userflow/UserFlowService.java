package com.testmanager.analyzer.userflow;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.ai.grounding.SecretMasker;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.userflow.model.ConfirmRequest;
import com.testmanager.analyzer.userflow.model.DraftPayload;
import com.testmanager.analyzer.userflow.model.FlowHead;
import com.testmanager.analyzer.userflow.model.Issue;
import com.testmanager.analyzer.userflow.model.RawFlow;
import com.testmanager.analyzer.userflow.model.UfHeader;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.model.ValidationResult;
import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * Transaction boundary of the step-3 editor (step3 8장, 11장): editor model, draft save, validation,
 * confirm, edit, rebase, versions and diffs. RAW_METHOD_MATRIX and TB_AI_* are only read. A confirmed
 * snapshot is never changed except CONFIRMED → SUPERSEDED when a newer version is confirmed.
 */
@Slf4j
@Service
public class UserFlowService {

    public static final String DRAFT = "DRAFT";
    public static final String CONFIRMED = "CONFIRMED";

    private final AnalyzerProperties props;
    private final UserFlowMapper uf;
    private final RawFlowLoader loader;
    private final SnapshotStore store;
    private final EditLockService locks;
    private final AnalysisRunMapper runs;
    private final ApplicationEventPublisher events;
    private final MenuTitles menuTitles;
    private final com.testmanager.analyzer.system.ModuleScopeService moduleScope;
    private final com.testmanager.analyzer.frontend.service.ScreenLinkService screenLinks;

    public UserFlowService(AnalyzerProperties props, UserFlowMapper uf, RawFlowLoader loader, SnapshotStore store,
                           EditLockService locks, AnalysisRunMapper runs, ApplicationEventPublisher events,
                           MenuTitles menuTitles, com.testmanager.analyzer.system.ModuleScopeService moduleScope,
                           com.testmanager.analyzer.frontend.service.ScreenLinkService screenLinks) {
        this.screenLinks = screenLinks;
        this.moduleScope = moduleScope;
        this.menuTitles = menuTitles;
        this.props = props;
        this.uf = uf;
        this.loader = loader;
        this.store = store;
        this.locks = locks;
        this.runs = runs;
        this.events = events;
    }

    // ================================================================== editor model (API 2)

    @Transactional
    public Map<String, Object> editorModel(long flowId, String user) {
        FlowHead head = loader.head(flowId);
        RawFlow raw = loader.load(head);
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        UfHeader confirmed = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), CONFIRMED);
        Map<String, Object> out = new LinkedHashMap<>();
        List<UfRow> rows;
        List<UfPhase> phases;
        String title;
        String summary;
        boolean readOnly = false;
        boolean stale = false;
        boolean aiUpdated = false;
        boolean rebaseRecommended = false;
        Object rawDiff = null;
        if (draft != null) {
            SnapshotStore.State st = store.read(draft);
            rows = st.rows();
            phases = st.phases();
            title = draft.getFlowTitle();
            summary = draft.getFlowSummary();
            rebaseRecommended = !raw.structFp().equals(draft.getRawStructFp());
            out.put("source", DRAFT);
            out.put("uflowId", draft.getUflowId());
            out.put("lockVersion", draft.getLockVersion());
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("uflowId", draft.getUflowId());
            d.put("originKind", draft.getOriginKind());
            d.put("parentUflowId", draft.getParentUflowId());
            d.put("createdBy", draft.getCreatedBy());
            d.put("modId", draft.getModId());
            d.put("modDt", draft.getModDt());
            d.put("baseRunId", draft.getBaseRunId());
            d.put("rebaseReport", JsonUtil.parse(draft.getRebaseReportJson()));
            out.put("draft", d);
        } else if (confirmed != null) {
            SnapshotStore.State st = store.read(confirmed);
            rows = st.rows();
            phases = st.phases();
            title = confirmed.getFlowTitle();
            summary = confirmed.getFlowSummary();
            readOnly = true;
            stale = !raw.structFp().equals(confirmed.getRawStructFp());
            if (stale) {
                rawDiff = diffSummary(FlowDiffer.match(rows, raw.rows()));
            } else {
                aiUpdated = !Objects.equals(confirmed.getRawAiFp(), raw.aiFp());
                for (UfRow r : rows) {
                    UfRow n = raw.row(r.getOriginSeq());
                    if (n != null && FlowDiffer.aiChanged(r, n) && !r.getFlags().contains("AI_CHANGED")) {
                        r.getFlags().add("AI_CHANGED");
                    }
                }
            }
            out.put("source", CONFIRMED);
            out.put("uflowId", confirmed.getUflowId());
            out.put("lockVersion", null);
        } else {
            rows = raw.rows();
            phases = raw.phases();
            title = raw.title();
            if (MenuTitles.isCodeTitle(title)) {
                MenuTitles.Menu menu = urlMenu(head);
                if (menu != null) {
                    title = MenuTitles.title(menu, title, head.getUrlPath());
                }
            }
            summary = raw.summary();
            out.put("source", "INITIAL");
            out.put("uflowId", null);
            out.put("lockVersion", 0);
        }
        out.put("readOnly", readOnly);
        out.put("stale", stale);
        out.put("aiUpdated", aiUpdated);
        out.put("rebaseRecommended", rebaseRecommended);
        out.put("rawDiff", rawDiff);
        out.put("flow", flowView(raw, title, summary));
        out.put("rows", rows);
        out.put("phases", phases);
        out.put("lock", locks.current(head.getProjectCode(), head.getFlowKeyHash(), user));
        out.put("latestConfirmed", confirmed == null ? null : confirmedView(confirmed));
        boolean sameRaw = draft == null && confirmed == null || draft != null && !rebaseRecommended || draft == null && !stale;
        out.put("details", sameRaw ? raw.details() : Map.of());
        out.put("tooLarge", rows.size() > props.getHitl().getMaxSteps());
        out.put("config", config());
        return out;
    }

    /** Menu of the flow's URL in the linked FRONTEND RUN's menu tree, or null. */
    private MenuTitles.Menu urlMenu(FlowHead head) {
        try {
            return menuTitles.menuForUrl(menuTitles.menuRunId(head.getRunId(), head.getProjectCode()), head.getUrlPath(),
                    head.getEntryMethodId());
        } catch (RuntimeException e) {
            log.warn("menu lookup of flow {} failed: {}", head.getFlowId(), e.getMessage());
            return null;
        }
    }

    private Map<String, Object> flowView(RawFlow raw, String title, String summary) {
        FlowHead h = raw.head();
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("flowId", h.getFlowId());
        f.put("runId", h.getRunId());
        f.put("projectCode", h.getProjectCode());
        f.put("flowKey", h.getFlowKey());
        f.put("flowKeyHash", h.getFlowKeyHash());
        f.put("entryType", h.getEntryType());
        f.put("httpMethod", h.getHttpMethod());
        f.put("url", h.getUrlPath());
        f.put("title", title);
        f.put("summary", summary);
        f.put("ui", raw.ui());
        f.put("aiStatus", h.getAiStatus());
        f.put("aiTitle", raw.title());
        f.put("aiSummary", raw.summary());
        f.put("stepCount", raw.rows().size());
        f.put("rawStructFp", raw.structFp());
        f.put("rawAiFp", raw.aiFp());
        return f;
    }

    private static Map<String, Object> confirmedView(UfHeader c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("uflowId", c.getUflowId());
        m.put("versionNo", c.getVersionNo());
        m.put("confirmedBy", c.getConfirmedBy());
        m.put("confirmedAt", c.getConfirmedAt());
        m.put("baseRunId", c.getBaseRunId());
        m.put("rawStructFp", c.getRawStructFp());
        return m;
    }

    private Map<String, Object> config() {
        AnalyzerProperties.Hitl h = props.getHitl();
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("lockTtlMinutes", h.getLockTtlMinutes());
        c.put("autosaveSeconds", h.getAutosaveSeconds());
        c.put("renderDebounceMs", h.getRenderDebounceMs());
        c.put("mermaidMaxDepth", h.getMermaidMaxDepth());
        c.put("mermaidMaxSteps", h.getMermaidMaxSteps());
        c.put("conflictMustResolve", h.isConflictMustResolve());
        c.put("requireReasonOnRuleOverride", h.isRequireReasonOnRuleOverride());
        c.put("maxSteps", h.getMaxSteps());
        c.put("maxPhases", h.getMaxPhases());
        return c;
    }

    // ================================================================== draft save / discard (API 3, 4)

    @Transactional
    public Map<String, Object> saveDraft(long flowId, String user, DraftPayload p) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.requireHeld(head.getProjectCode(), head.getFlowKeyHash(), user);
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        Saved s = saveDraftInternal(head, draft, user, p);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("uflowId", s.uflowId);
        out.put("lockVersion", s.lockVersion);
        out.put("warnings", s.warnings);
        return out;
    }

    private record Saved(long uflowId, long lockVersion, List<Issue> warnings) {
    }

    private Saved saveDraftInternal(FlowHead head, UfHeader draft, String user, DraftPayload p) {
        if (p == null || p.getRows() == null) {
            throw new AnalyzerException(ErrorCode.API_001, "편집 상태(rows)가 필요함");
        }
        if (p.getRows().size() > props.getHitl().getMaxSteps()) {
            throw new AnalyzerException(ErrorCode.API_001, "편집 가능한 최대 단계 수(" + props.getHitl().getMaxSteps() + ") 초과");
        }
        List<UfRow> baseline;
        RawFlow raw = null;
        if (draft != null) {
            if (p.getLockVersion() == null || p.getLockVersion() != draft.getLockVersion()) {
                throw new HitlException(ErrorCode.HITL_003, "다른 사용자의 변경이 있음").with("lockVersion", draft.getLockVersion())
                        .with("modId", draft.getModId());
            }
            baseline = store.read(draft).rows();
        } else {
            if (uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), CONFIRMED) != null) {
                throw new AnalyzerException(ErrorCode.API_001, "확정본이 있는 흐름은 수정(edit) 또는 재기준화(rebase)로 임시저장본을 만들어야 함");
            }
            raw = loader.load(head);
            baseline = raw.rows();
        }
        List<UfRow> rows = merge(baseline, p.getRows());
        List<UfPhase> phases = phases(p.getPhases());
        ValidationResult v = UserFlowValidator.validate(rows, phases, p.getTitle(), originSet(baseline), options(),
                UserFlowValidator.Mode.DRAFT);
        if (!v.ok()) {
            throw new HitlException(ErrorCode.HITL_001, "임시저장 형식 검증 실패").with("errors", v.errors()).with("warnings", v.warnings());
        }
        if (draft == null) {
            UfHeader h = newHeader(raw, "INITIAL", null, user, p.getTitle() != null ? p.getTitle() : raw.title(),
                    p.getSummary() != null ? p.getSummary() : raw.summary());
            uf.insertHeader(h);
            store.writeChildren(h.getUflowId(), h.getBaseFlowId(), rows, phases, user);
            log.info("user-flow draft {} created for flow {}", h.getUflowId(), head.getFlowId());
            return new Saved(h.getUflowId(), 0, v.warnings());
        }
        long expected = draft.getLockVersion();
        if (p.getTitle() != null) {
            draft.setFlowTitle(Uf.cut(Uf.norm(p.getTitle()), 200));
        }
        if (p.getSummary() != null) {
            draft.setFlowSummary(p.getSummary());
        }
        draft.setModId(user);
        if (uf.updateDraftHeader(draft, expected) == 0) {
            throw new HitlException(ErrorCode.HITL_003, "다른 사용자의 변경이 있음");
        }
        store.clearDraftChildren(draft.getUflowId());
        store.writeChildren(draft.getUflowId(), draft.getBaseFlowId(), rows, phases, user);
        return new Saved(draft.getUflowId(), expected + 1, v.warnings());
    }

    /** Client user fields over the server baseline (RAW facts, origin and NEW/MOD flags stay server side). */
    static List<UfRow> merge(List<UfRow> baseline, List<UfRow> client) {
        Map<Integer, UfRow> base = new HashMap<>();
        for (UfRow b : baseline) {
            base.put(b.getOriginSeq(), b);
        }
        List<UfRow> out = new ArrayList<>();
        for (UfRow c : client) {
            UfRow b = base.get(c.getOriginSeq());
            UfRow m;
            if (b == null) {
                m = new UfRow();
                m.setOriginSeq(c.getOriginSeq());
            } else {
                m = b.copy();
            }
            m.setBizTerm(Uf.norm(c.getBizTerm()));
            m.setDesc(Uf.norm(c.getDesc()));
            m.setVerify(Uf.yn(c.getVerify()));
            m.setVerifyNote(Uf.norm(c.getVerifyNote()));
            m.setReviewed(Uf.yn(c.getReviewed()));
            m.setPhaseNo(c.getPhaseNo());
            m.setExcluded(c.isExcluded());
            m.setExcludeReason(c.isExcluded() ? Uf.norm(c.getExcludeReason()) : null);
            m.setExcludeText(c.isExcluded() ? Uf.norm(c.getExcludeText()) : null);
            List<String> flags = new ArrayList<>();
            for (String f : m.getFlags()) {
                if ("NEW".equals(f) || "MOD".equals(f)) {
                    flags.add(f);
                }
            }
            if (c.getFlags() != null) {
                for (String f : c.getFlags()) {
                    if (("AI".equals(f) || "AI_CHANGED".equals(f)) && !flags.contains(f)) {
                        flags.add(f);
                    }
                }
            }
            m.setFlags(flags);
            out.add(m);
        }
        return out;
    }

    private static List<UfPhase> phases(List<UfPhase> in) {
        List<UfPhase> out = new ArrayList<>();
        if (in == null) {
            return out;
        }
        for (UfPhase p : in) {
            String src = p.getSource() == null || !Set.of("AI", "RULE", "USER").contains(p.getSource()) ? "USER" : p.getSource();
            out.add(new UfPhase(p.getNo(), Uf.norm(p.getName()), Uf.norm(p.getDesc()), src));
        }
        return out;
    }

    private static Set<Integer> originSet(List<UfRow> rows) {
        Set<Integer> s = new LinkedHashSet<>();
        for (UfRow r : rows) {
            s.add(r.getOriginSeq());
        }
        return s;
    }

    private UserFlowValidator.Options options() {
        AnalyzerProperties.Hitl h = props.getHitl();
        return new UserFlowValidator.Options(h.isConflictMustResolve(), h.isRequireReasonOnRuleOverride(), h.getMaxPhases());
    }

    private UfHeader newHeader(RawFlow raw, String kind, Long parent, String user, String title, String summary) {
        FlowHead head = raw.head();
        UfHeader h = new UfHeader();
        h.setProjectCode(head.getProjectCode());
        h.setFlowKeyHash(head.getFlowKeyHash());
        h.setFlowKey(head.getFlowKey());
        h.setOriginKind(kind);
        h.setParentUflowId(parent);
        h.setBaseRunId(head.getRunId());
        h.setBaseFlowId(head.getFlowId());
        h.setRawStructFp(raw.structFp());
        h.setRawAiFp(raw.aiFp());
        h.setAiModel(raw.aiModel());
        h.setAiPromptVer(raw.aiPromptVer());
        h.setEntryType(head.getEntryType());
        h.setHttpMethod(head.getHttpMethod());
        h.setUrlPath(head.getUrlPath());
        h.setUiContextJson(raw.uiContextJson());
        h.setFlowTitle(Uf.cut(Uf.norm(title), 200));
        h.setFlowSummary(summary);
        h.setCreatedBy(user);
        h.setModId(user);
        return h;
    }

    @Transactional
    public void discardDraft(long flowId, String user) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.requireHeld(head.getProjectCode(), head.getFlowKeyHash(), user);
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        if (draft != null) {
            uf.deleteDraft(draft.getUflowId());
            log.info("user-flow draft {} discarded", draft.getUflowId());
        }
    }

    // ================================================================== validate (API 5)

    @Transactional
    public ValidationResult validate(long flowId, String user, DraftPayload p) {
        FlowHead head = loader.head(flowId);
        RawFlow raw = loader.load(head);
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        List<UfRow> rows;
        List<UfPhase> phases;
        String title;
        List<UfRow> baseline;
        if (p != null && p.getRows() != null && !p.getRows().isEmpty()) {
            baseline = draft != null ? store.read(draft).rows() : raw.rows();
            rows = merge(baseline, p.getRows());
            phases = phases(p.getPhases());
            title = p.getTitle();
        } else if (draft != null) {
            SnapshotStore.State st = store.read(draft);
            baseline = st.rows();
            rows = st.rows();
            phases = st.phases();
            title = draft.getFlowTitle();
        } else {
            throw new AnalyzerException(ErrorCode.API_004, "검증할 임시저장본이 없음 (편집 상태를 본문으로 보내세요)");
        }
        ValidationResult v = UserFlowValidator.validate(rows, phases, title, originSet(baseline), options(),
                UserFlowValidator.Mode.CONFIRM);
        if (draft != null && !raw.structFp().equals(draft.getRawStructFp())) {
            v.errors().add(Issue.of("E7", null, null, "기준 RAW가 바뀜 (재기준화 필요)"));
        }
        return v;
    }

    // ================================================================== confirm (API 6, 7)

    @Transactional
    public Map<String, Object> confirm(long flowId, String user, ConfirmRequest req) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.requireHeld(head.getProjectCode(), head.getFlowKeyHash(), user);
        ConfirmRequest r = req == null ? new ConfirmRequest(null, null, false) : req;
        return confirmInternal(head, user, r.lockVersion(), r.memo(), r.acknowledgeWarnings());
    }

    /** Draft save + confirm in one call (통합설계서 9장 PUT user-flow); takes a free lock if needed. */
    @Transactional
    public Map<String, Object> saveAndConfirm(long flowId, String user, DraftPayload p) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.acquire(head.getProjectCode(), head.getFlowKeyHash(), user, p == null ? null : p.getClientId());
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        if (draft == null && uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), CONFIRMED) != null) {
            editInternal(head, user);
            draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        }
        if (p != null && p.getLockVersion() == null && draft != null) {
            p.setLockVersion(draft.getLockVersion());
        }
        Saved s = saveDraftInternal(head, draft, user, p);
        return confirmInternal(head, user, s.lockVersion, p == null ? null : p.getMemo(), p != null && p.isAcknowledgeWarnings());
    }

    private Map<String, Object> confirmInternal(FlowHead head, String user, Long lockVersion, String memo, boolean ack) {
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        if (draft == null) {
            throw new AnalyzerException(ErrorCode.API_004, "확정할 임시저장본이 없음");
        }
        if (lockVersion != null && lockVersion != draft.getLockVersion()) {
            throw new HitlException(ErrorCode.HITL_003, "다른 사용자의 변경이 있음").with("lockVersion", draft.getLockVersion());
        }
        RawFlow raw = loader.load(head);
        if (!raw.structFp().equals(draft.getRawStructFp())) {
            throw new HitlException(ErrorCode.HITL_004, "임시저장본의 기준 RAW가 바뀜 (재기준화 필요)");
        }
        SnapshotStore.State st = store.read(draft);
        ValidationResult v = UserFlowValidator.validate(st.rows(), st.phases(), draft.getFlowTitle(), originSet(raw.rows()),
                options(), UserFlowValidator.Mode.CONFIRM);
        if (memo != null && memo.length() > 1000) {
            v.errors().add(Issue.of("E3", null, "memo", "확정 메모는 1000자 이하"));
        }
        if (!v.ok()) {
            throw new HitlException(ErrorCode.HITL_001, "확정 검증 실패").with("errors", v.errors()).with("warnings", v.warnings());
        }
        if (!v.warnings().isEmpty() && !ack) {
            throw new HitlException(ErrorCode.HITL_005, "경고 확인 필요").with("warnings", v.warnings());
        }
        UfHeader cur = uf.lockConfirmed(head.getProjectCode(), head.getFlowKeyHash());
        Long superseded = null;
        if (cur != null) {
            if (uf.supersede(cur.getUflowId()) != 1) {
                throw new HitlException(ErrorCode.HITL_007, "확정본 상태 전환 실패");
            }
            superseded = cur.getUflowId();
        }
        Integer max = uf.maxVersion(head.getProjectCode(), head.getFlowKeyHash());
        int version = (max == null ? 0 : max) + 1;

        AnalyzerProperties.Hitl cfg = props.getHitl();
        String mermaid = UserFlowStructureMapper.mermaid(meta(draft), st.rows(), st.phases(), cfg.getMermaidMaxDepth(),
                cfg.getMermaidMaxSteps());
        String originTitle;
        String headerSource;
        if (draft.getParentUflowId() != null) {
            UfHeader parent = uf.findHeader(draft.getParentUflowId());
            originTitle = parent == null ? null : parent.getFlowTitle();
            headerSource = "PREV_CONFIRMED";
        } else {
            originTitle = raw.title();
            headerSource = raw.aiModel() != null && !"RULE".equals(raw.aiModel()) ? "AI" : "RULE";
        }
        for (Map<String, Object> l : EditLogBuilder.build(st.rows(), originTitle, draft.getFlowTitle(), headerSource)) {
            uf.insertEditLog(draft.getUflowId(), l);
        }
        Map<String, Object> stats = UserFlowStats.compute(st.rows(), draft.getCreatedAt(), uf.dbNow());
        draft.setVersionNo(version);
        draft.setMermaidText(mermaid);
        draft.setStatsJson(JsonUtil.toJson(stats));
        draft.setConfirmMemo(Uf.cut(Uf.norm(memo), 1000));
        draft.setConfirmedBy(user);
        if (uf.confirmDraft(draft) != 1) {
            throw new HitlException(ErrorCode.HITL_003, "다른 사용자의 변경이 있음");
        }
        locks.release(head.getProjectCode(), head.getFlowKeyHash(), user);
        events.publishEvent(new FlowConfirmedEvent(head.getProjectCode(), head.getFlowKeyHash(), draft.getUflowId(), version, user));
        log.info("user-flow {} confirmed as v{} (flow {}, superseded {})", draft.getUflowId(), version, head.getFlowId(), superseded);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("uflowId", draft.getUflowId());
        out.put("versionNo", version);
        out.put("supersededUflowId", superseded);
        out.put("stats", stats);
        return out;
    }

    public static UserFlowStructureMapper.Meta meta(UfHeader h) {
        return new UserFlowStructureMapper.Meta(h.getEntryType(), h.getHttpMethod(), h.getUrlPath(), RawFlowLoader.ui(h.getUiContextJson()));
    }

    // ================================================================== edit / rebase (API 8, 9)

    @Transactional
    public Map<String, Object> edit(long flowId, String user, String clientId) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.acquire(head.getProjectCode(), head.getFlowKeyHash(), user, clientId);
        UfHeader h = editInternal(head, user);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("uflowId", h.getUflowId());
        out.put("lockVersion", 0);
        return out;
    }

    private UfHeader editInternal(FlowHead head, String user) {
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        if (draft != null) {
            throw new HitlException(ErrorCode.HITL_006, "임시저장본이 이미 있음").with("draftUflowId", draft.getUflowId())
                    .with("modId", draft.getModId());
        }
        UfHeader confirmed = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), CONFIRMED);
        if (confirmed == null) {
            throw new AnalyzerException(ErrorCode.API_004, "수정할 확정본이 없음");
        }
        RawFlow raw = loader.load(head);
        if (!raw.structFp().equals(confirmed.getRawStructFp())) {
            throw new HitlException(ErrorCode.HITL_004, "확정본 이후 RAW가 바뀜 (재기준화로 시작하세요)");
        }
        List<UfRow> rows = new ArrayList<>();
        for (UfRow c : store.read(confirmed).rows()) {
            UfRow n = raw.row(c.getOriginSeq());
            UfRow m = n == null ? c.copy() : n.copy();
            m.setBizTerm(c.getBizTerm());
            m.setDesc(c.getDesc());
            m.setVerify(c.getVerify());
            m.setVerifyNote(c.getVerifyNote());
            m.setReviewed(c.getReviewed());
            m.setPhaseNo(c.getPhaseNo());
            m.setExcluded(c.isExcluded());
            m.setExcludeReason(c.getExcludeReason());
            m.setExcludeText(c.getExcludeText());
            List<String> flags = new ArrayList<>();
            if (n != null && FlowDiffer.aiChanged(c, n)) {
                flags.add("AI_CHANGED");
            }
            m.setFlags(flags);
            rows.add(m);
        }
        List<UfPhase> phases = store.read(confirmed).phases();
        DraftAssembler.resetOrigins(rows, "PREV_CONFIRMED");
        UfHeader h = newHeader(raw, "EDIT", confirmed.getUflowId(), user, confirmed.getFlowTitle(), confirmed.getFlowSummary());
        uf.insertHeader(h);
        store.writeChildren(h.getUflowId(), h.getBaseFlowId(), rows, phases, user);
        log.info("user-flow draft {} created from confirmed {} (EDIT)", h.getUflowId(), confirmed.getUflowId());
        return h;
    }

    @Transactional
    public Map<String, Object> rebase(long flowId, String user, String clientId, boolean replaceDraft) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.acquire(head.getProjectCode(), head.getFlowKeyHash(), user, clientId);
        UfHeader draft = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), DRAFT);
        UfHeader confirmed = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), CONFIRMED);
        UfHeader src;
        if (draft != null) {
            if (!replaceDraft) {
                throw new HitlException(ErrorCode.HITL_006, "임시저장본이 이미 있음 (replaceDraft=true로 교체)")
                        .with("draftUflowId", draft.getUflowId());
            }
            src = draft;
        } else if (confirmed != null) {
            src = confirmed;
        } else {
            throw new AnalyzerException(ErrorCode.API_004, "재기준화할 확정본·임시저장본이 없음");
        }
        RawFlow raw = loader.load(head);
        SnapshotStore.State st = store.read(src);
        FlowRebaser.Result res = FlowRebaser.rebase(st.rows(), st.phases(), raw.rows());
        Long parent = src == draft ? (draft.getParentUflowId() != null ? draft.getParentUflowId()
                : confirmed == null ? null : confirmed.getUflowId()) : confirmed.getUflowId();
        if (draft != null) {
            uf.deleteDraft(draft.getUflowId());
        }
        Map<String, Object> report = new LinkedHashMap<>(res.report());
        report.put("baseUflowId", src.getUflowId());
        report.put("baseStatus", src.getStatus());
        report.put("baseRunId", src.getBaseRunId());
        report.put("newRunId", head.getRunId());
        report.put("newSummary", raw.summary());
        UfHeader h = newHeader(raw, "REBASE", parent, user, src.getFlowTitle(), src.getFlowSummary());
        h.setRebaseReportJson(JsonUtil.toJson(report));
        uf.insertHeader(h);
        store.writeChildren(h.getUflowId(), h.getBaseFlowId(), res.rows(), res.phases(), user);
        log.info("user-flow draft {} rebased from {} onto flow {}", h.getUflowId(), src.getUflowId(), head.getFlowId());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("uflowId", h.getUflowId());
        out.put("lockVersion", 0);
        out.put("report", report);
        return out;
    }

    // ================================================================== raw diff / versions (API 10~14)

    @Transactional
    public Map<String, Object> rawDiff(long flowId) {
        FlowHead head = loader.head(flowId);
        RawFlow raw = loader.load(head);
        UfHeader confirmed = uf.findByStatus(head.getProjectCode(), head.getFlowKeyHash(), CONFIRMED);
        Map<String, Object> out = new LinkedHashMap<>();
        if (confirmed == null) {
            out.put("state", "NONE");
            return out;
        }
        List<UfRow> base = store.read(confirmed).rows();
        boolean structSame = raw.structFp().equals(confirmed.getRawStructFp());
        out.put("state", !structSame ? "STALE" : Objects.equals(raw.aiFp(), confirmed.getRawAiFp()) ? CONFIRMED : "AI_UPDATED");
        out.put("baseUflowId", confirmed.getUflowId());
        out.put("baseVersionNo", confirmed.getVersionNo());
        out.put("baseRunId", confirmed.getBaseRunId());
        out.put("runId", head.getRunId());
        out.putAll(diffDetail(FlowDiffer.match(base, raw.rows()), base, raw.rows()));
        return out;
    }

    private static Map<String, Object> diffSummary(FlowDiffer.Diff d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("added", d.added().size());
        m.put("removed", d.removed().size());
        m.put("modified", d.modified().size());
        m.put("aiChanged", d.aiChanged().size());
        return m;
    }

    private static Map<String, Object> diffDetail(FlowDiffer.Diff d, List<UfRow> base, List<UfRow> next) {
        Map<Integer, UfRow> b = new HashMap<>();
        for (UfRow r : base) {
            b.put(r.getOriginSeq(), r);
        }
        Map<Integer, UfRow> n = new HashMap<>();
        for (UfRow r : next) {
            n.put(r.getOriginSeq(), r);
        }
        List<Map<String, Object>> added = new ArrayList<>();
        for (int s : d.added()) {
            added.add(stepItem(n.get(s)));
        }
        List<Map<String, Object>> removed = new ArrayList<>();
        int lost = 0;
        for (int s : d.removed()) {
            UfRow r = b.get(s);
            Map<String, Object> m = stepItem(r);
            boolean wasVerify = !r.isExcluded() && "Y".equals(r.getVerify());
            m.put("wasVerifyPoint", wasVerify);
            if (wasVerify) {
                lost++;
            }
            removed.add(m);
        }
        List<Map<String, Object>> modified = new ArrayList<>();
        for (int s : d.modified()) {
            UfRow r = b.get(s);
            UfRow x = n.get(d.pairOf(s));
            Map<String, Object> m = stepItem(x);
            m.put("baseOriginSeq", s);
            List<Map<String, Object>> changes = new ArrayList<>();
            for (String f : FlowDiffer.changes(r, x)) {
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("field", f);
                c.put("before", field(r, f));
                c.put("after", field(x, f));
                changes.add(c);
            }
            m.put("changes", changes);
            modified.add(m);
        }
        List<Map<String, Object>> aiChanged = new ArrayList<>();
        for (int s : d.aiChanged()) {
            UfRow r = b.get(s);
            UfRow x = n.get(d.pairOf(s));
            Map<String, Object> m = stepItem(x);
            m.put("baseOriginSeq", s);
            m.put("before", Map.of("aiBizTerm", String.valueOf(r.getAiBizTerm()), "aiDesc", String.valueOf(r.getAiDesc()),
                    "suggest", String.valueOf(r.getSuggest())));
            m.put("after", Map.of("aiBizTerm", String.valueOf(x.getAiBizTerm()), "aiDesc", String.valueOf(x.getAiDesc()),
                    "suggest", String.valueOf(x.getSuggest())));
            m.put("userValue", Map.of("bizTerm", String.valueOf(r.getBizTerm()), "desc", String.valueOf(r.getDesc())));
            aiChanged.add(m);
        }
        Map<String, Object> delta = new LinkedHashMap<>();
        delta.put("ruleBefore", base.stream().filter(r -> "Y".equals(r.getRuleVerify())).count());
        delta.put("ruleAfter", next.stream().filter(r -> "Y".equals(r.getRuleVerify())).count());
        delta.put("verifyLost", lost);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("added", added);
        out.put("removed", removed);
        out.put("modified", modified);
        out.put("aiChanged", aiChanged);
        out.put("verifyDelta", delta);
        return out;
    }

    private static Object field(UfRow r, String f) {
        return switch (f) {
            case "sqlKey" -> r.getSqlKey();
            case "stepType" -> r.getStepType();
            case "callKind" -> r.getCallKind();
            case "ruleVerify" -> r.getRuleVerify();
            default -> null;
        };
    }

    private static Map<String, Object> stepItem(UfRow r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("originSeq", r.getOriginSeq());
        m.put("stepName", r.getStepName());
        m.put("stepType", r.getStepType());
        m.put("callKind", r.getCallKind());
        m.put("sqlKey", r.getSqlKey());
        m.put("ruleVerify", r.getRuleVerify());
        m.put("depth", r.getOriginDepth());
        return m;
    }

    public List<Map<String, Object>> versions(long flowId) {
        FlowHead head = loader.head(flowId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (UfHeader h : uf.selectVersions(head.getProjectCode(), head.getFlowKeyHash())) {
            out.add(headerView(h, false));
        }
        return out;
    }

    private static Map<String, Object> headerView(UfHeader h, boolean full) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("uflowId", h.getUflowId());
        m.put("projectCode", h.getProjectCode());
        m.put("flowKeyHash", h.getFlowKeyHash());
        m.put("flowKey", h.getFlowKey());
        m.put("versionNo", h.getVersionNo());
        m.put("status", h.getStatus());
        m.put("originKind", h.getOriginKind());
        m.put("parentUflowId", h.getParentUflowId());
        m.put("baseRunId", h.getBaseRunId());
        m.put("baseFlowId", h.getBaseFlowId());
        m.put("entryType", h.getEntryType());
        m.put("httpMethod", h.getHttpMethod());
        m.put("urlPath", h.getUrlPath());
        m.put("flowTitle", h.getFlowTitle());
        m.put("confirmedBy", h.getConfirmedBy());
        m.put("confirmedAt", h.getConfirmedAt());
        m.put("createdBy", h.getCreatedBy());
        m.put("createdAt", h.getCreatedAt());
        m.put("modId", h.getModId());
        m.put("modDt", h.getModDt());
        m.put("confirmMemo", h.getConfirmMemo());
        m.put("stats", JsonUtil.parse(h.getStatsJson()));
        if (full) {
            m.put("flowSummary", h.getFlowSummary());
            m.put("rawStructFp", h.getRawStructFp());
            m.put("rawAiFp", h.getRawAiFp());
            m.put("aiModel", h.getAiModel());
            m.put("aiPromptVer", h.getAiPromptVer());
            m.put("uiContext", JsonUtil.parse(h.getUiContextJson()));
            m.put("rebaseReport", JsonUtil.parse(h.getRebaseReportJson()));
            m.put("lockVersion", h.getLockVersion());
        }
        return m;
    }

    private UfHeader header(long uflowId) {
        UfHeader h = uf.findHeader(uflowId);
        if (h == null) {
            throw new HitlException(ErrorCode.HITL_008, "스냅샷 " + uflowId + " 없음");
        }
        return h;
    }

    public Map<String, Object> snapshot(long uflowId) {
        UfHeader h = header(uflowId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("header", headerView(h, true));
        List<Map<String, Object>> steps = new ArrayList<>();
        for (Map<String, Object> s : uf.selectSteps(uflowId)) {
            Map<String, Object> m = new LinkedHashMap<>(s);
            m.put("tables", JsonUtil.parse((String) m.remove("tablesJson")));
            Object row = JsonUtil.parse((String) m.remove("originJson"));
            if (row instanceof Map<?, ?> rm) {
                m.put("stepName", rm.get("stepName"));
                m.put("ruleVerify", rm.get("ruleVerify"));
                m.put("origin", rm.get("origin"));
                m.put("flags", rm.get("flags"));
            }
            if (SnapshotStore.NO_NAME.equals(m.get("className"))) {
                m.put("className", null);
            }
            if (m.get("userDesc") instanceof String d && d.isBlank()) {
                m.put("userDesc", null);
            }
            steps.add(m);
        }
        out.put("steps", steps);
        out.put("phases", uf.selectPhases(uflowId));
        List<Map<String, Object>> excl = new ArrayList<>();
        for (Map<String, Object> x : uf.selectExcluded(uflowId)) {
            Map<String, Object> m = new LinkedHashMap<>(x);
            m.remove("rowJson");
            excl.add(m);
        }
        out.put("excluded", excl);
        out.put("editLog", uf.selectEditLog(uflowId));
        return out;
    }

    public String snapshotMermaid(long uflowId) {
        UfHeader h = header(uflowId);
        if (h.getMermaidText() != null) {
            return h.getMermaidText();
        }
        SnapshotStore.State st = store.read(h);
        AnalyzerProperties.Hitl cfg = props.getHitl();
        return UserFlowStructureMapper.mermaid(meta(h), st.rows(), st.phases(), cfg.getMermaidMaxDepth(), cfg.getMermaidMaxSteps());
    }

    /** Step-level differences of two snapshots, matched by step path hash (9.5). */
    public Map<String, Object> versionDiff(long uflowId, long against) {
        UfHeader ha = header(against);
        UfHeader hb = header(uflowId);
        SnapshotStore.State a = store.read(ha);
        SnapshotStore.State b = store.read(hb);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("from", headerView(ha, false));
        out.put("to", headerView(hb, false));
        out.put("sameFlowKey", Objects.equals(ha.getFlowKeyHash(), hb.getFlowKeyHash()));
        Map<String, UfRow> ra = byPath(a.rows());
        Map<String, UfRow> rb = byPath(b.rows());
        Map<String, Integer> sa = seqByPath(a.rows());
        Map<String, Integer> sb = seqByPath(b.rows());
        Set<String> keys = new LinkedHashSet<>();
        b.rows().forEach(r -> keys.add(r.getStepPathHash()));
        a.rows().forEach(r -> keys.add(r.getStepPathHash()));
        List<Map<String, Object>> steps = new ArrayList<>();
        for (String k : keys) {
            UfRow x = ra.get(k);
            UfRow y = rb.get(k);
            List<Map<String, Object>> changes = new ArrayList<>();
            String status;
            if (x == null) {
                status = "ADDED";
            } else if (y == null) {
                status = "REMOVED";
            } else {
                status = "SAME";
                change(changes, "ORDER", sa.get(k), sb.get(k));
                change(changes, "TERM", Uf.norm(x.getBizTerm()), Uf.norm(y.getBizTerm()));
                change(changes, "DESC", Uf.norm(x.getDesc()), Uf.norm(y.getDesc()));
                change(changes, "VERIFY", x.isExcluded() ? null : x.getVerify(), y.isExcluded() ? null : y.getVerify());
                change(changes, "NOTE", Uf.norm(x.getVerifyNote()), Uf.norm(y.getVerifyNote()));
                change(changes, "PHASE", phaseName(a.phases(), x), phaseName(b.phases(), y));
                change(changes, "EXCLUDE", x.isExcluded() ? x.getExcludeReason() : null, y.isExcluded() ? y.getExcludeReason() : null);
                if (!changes.isEmpty()) {
                    status = "CHANGED";
                }
            }
            if ("SAME".equals(status)) {
                continue;
            }
            UfRow any = y != null ? y : x;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("originKey", k);
            m.put("stepName", any.getStepName());
            m.put("status", status);
            m.put("from", x == null ? null : Map.of("originSeq", x.getOriginSeq(), "seq", String.valueOf(sa.get(k))));
            m.put("to", y == null ? null : Map.of("originSeq", y.getOriginSeq(), "seq", String.valueOf(sb.get(k))));
            m.put("changes", changes);
            steps.add(m);
        }
        out.put("steps", steps);
        Map<String, Object> ph = new LinkedHashMap<>();
        ph.put("from", a.phases());
        ph.put("to", b.phases());
        out.put("phases", ph);
        Map<String, Object> ex = new LinkedHashMap<>();
        ex.put("from", a.rows().stream().filter(UfRow::isExcluded).count());
        ex.put("to", b.rows().stream().filter(UfRow::isExcluded).count());
        out.put("excluded", ex);
        Map<String, Object> hd = new LinkedHashMap<>();
        hd.put("from", ha.getFlowTitle());
        hd.put("to", hb.getFlowTitle());
        out.put("title", hd);
        return out;
    }

    private static void change(List<Map<String, Object>> out, String field, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("field", field);
            c.put("before", before);
            c.put("after", after);
            out.add(c);
        }
    }

    private static String phaseName(List<UfPhase> phases, UfRow r) {
        if (r.isExcluded() || r.getPhaseNo() == null) {
            return null;
        }
        for (UfPhase p : phases) {
            if (p.getNo() == r.getPhaseNo()) {
                return p.getName();
            }
        }
        return String.valueOf(r.getPhaseNo());
    }

    private static Map<String, UfRow> byPath(List<UfRow> rows) {
        Map<String, UfRow> m = new HashMap<>();
        for (UfRow r : rows) {
            m.putIfAbsent(r.getStepPathHash(), r);
        }
        return m;
    }

    private static Map<String, Integer> seqByPath(List<UfRow> rows) {
        Map<String, Integer> m = new HashMap<>();
        int seq = 0;
        for (UfRow r : rows) {
            if (!r.isExcluded()) {
                m.put(r.getStepPathHash(), ++seq);
            }
        }
        return m;
    }

    // ================================================================== lock (API 15)

    public Map<String, Object> acquireLock(long flowId, String user, String clientId) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        return locks.acquire(head.getProjectCode(), head.getFlowKeyHash(), user, clientId);
    }

    public Map<String, Object> refreshLock(long flowId, String user, String clientId) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        return locks.refresh(head.getProjectCode(), head.getFlowKeyHash(), user, clientId);
    }

    public void releaseLock(long flowId, String user) {
        requireUser(user);
        FlowHead head = loader.head(flowId);
        locks.release(head.getProjectCode(), head.getFlowKeyHash(), user);
    }

    // ================================================================== flow list, step 4 input, feedback, source (API 1, 16~18)

    @Transactional
    public Map<String, Object> listFlows(long runId, String q, String entryType, String aiStatus, String confirm,
                                         boolean menuOnly, boolean verifyOnly, int page, int size) {
        return listFlows(runId, q, entryType, aiStatus, confirm, menuOnly, verifyOnly, null, page, size);
    }

    public Map<String, Object> listFlows(long runId, String q, String entryType, String aiStatus, String confirm,
                                         boolean menuOnly, boolean verifyOnly, List<String> modules, int page, int size) {
        return listFlows(runId, q, entryType, aiStatus, confirm, menuOnly, verifyOnly, modules, null, null, page, size);
    }

    /** Flow views: ALL (default), SCREEN (a screen calls the entry), BACKEND (no screen calls it). Old names still accepted. */
    static final List<String> VIEWS = List.of("ALL", "SCREEN", "BACKEND");

    static String view(String v) {
        String x = v == null || v.isBlank() ? "ALL" : v.strip().toUpperCase(java.util.Locale.ROOT);
        x = switch (x) {
            case "HIDE_UNUSED" -> "SCREEN";
            case "UNUSED_ONLY" -> "BACKEND";
            default -> x;
        };
        if (!VIEWS.contains(x)) {
            throw new AnalyzerException(ErrorCode.API_001, "view는 " + VIEWS);
        }
        return x;
    }

    /**
     * Flow list; modules (business module codes) narrows it to the flows whose entry belongs to them. view splits the
     * process flows by screen link (TB_FE_ENDPOINT_LINK, judged by the frontend analysis): SCREEN flows start at an
     * endpoint a screen button, event or menu calls; BACKEND flows start at one no screen calls (inherited handlers,
     * URLs only inside uncalled JS functions, batch / MQ entries). A system type without screens (API, BATCH, EAI,
     * FEP, INTERFACE) only has BACKEND flows.
     */
    public Map<String, Object> listFlows(long runId, String q, String entryType, String aiStatus, String confirm,
                                         boolean menuOnly, boolean verifyOnly, List<String> modules, String viewName, String sort,
                                         int page, int size) {
        String requested = view(viewName);
        String sortKey = "MENU".equalsIgnoreCase(sort) ? "MENU" : "URL".equalsIgnoreCase(sort) ? "URL" : null;
        RunRecord run = runs.findRun(runId);
        if (run == null) {
            throw new HitlException(ErrorCode.HITL_008, "RUN " + runId + " 없음");
        }
        List<List<Long>> chunks = null;
        if (modules != null && !modules.isEmpty()) {
            try {
                chunks = com.testmanager.analyzer.system.ModuleScopeService.chunks(moduleScope.runFlows(run.getProjectCode(), runId, modules), -1L);
            } catch (RuntimeException e) {
                throw new AnalyzerException(ErrorCode.API_001, e.getMessage());
            }
        }
        for (Long id : uf.selectFlowsNeedingFingerprint(runId)) {
            try {
                loader.load(id);
            } catch (RuntimeException e) {
                log.warn("fingerprint backfill of flow {} failed: {}", id, e.getMessage());
            }
        }
        int s = Math.max(1, Math.min(500, size));
        int p = Math.max(0, page);
        String qq = Uf.norm(q);
        Long menuRunId = menuTitles.menuRunId(runId, run.getProjectCode());
        String systemType = uf.findSystemType(run.getProjectCode());
        boolean hasScreens = com.testmanager.analyzer.system.runset.AnalysisProfile.hasScreens(systemType);
        Long linkRunId = hasScreens ? screenLinks.linkRunFor(runId) : null;
        // without screens every flow is a backend flow; without a judgment the split is unknown (ALL)
        String view = !hasScreens ? "ALL" : linkRunId == null ? "ALL" : requested;
        List<List<Long>> exclude = null;
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> r : uf.selectFlows(runId, run.getProjectCode(), menuRunId, linkRunId, view, qq, Uf.norm(entryType), Uf.norm(aiStatus),
                Uf.norm(confirm), menuOnly, verifyOnly, chunks, exclude, sortKey, p * s, s)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("flowId", r.get("flowId"));
            m.put("inheritedEntry", "Y".equals(r.get("inheritedEntry")));
            m.put("screenLink", !hasScreens ? "NO_SCREEN" : r.get("screenLink") == null ? "UNKNOWN" : r.get("screenLink"));
            m.put("screenTrigger", r.get("screenTrigger"));
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("type", r.get("entryType"));
            entry.put("httpMethod", r.get("httpMethod"));
            entry.put("url", r.get("urlPath"));
            m.put("entry", entry);
            m.put("flowKey", r.get("flowKey"));
            String title = (String) r.get("title");
            MenuTitles.Menu urlMenu = menuRunId == null ? null : menuTitles.menu(menuRunId, (String) r.get("urlMenuId"));
            if (urlMenu != null && MenuTitles.isCodeTitle(title)) {
                m.put("title", MenuTitles.title(urlMenu, title, (String) r.get("urlPath")));
                m.put("titleSource", "MENU");
            } else {
                m.put("title", MenuTitles.humanize(title));
                m.put("titleSource", title == null ? null : "AI");
            }
            m.put("rawTitle", title);
            Map<String, Object> menus = new LinkedHashMap<>();
            Object uiMenu = r.get("menuPath");
            // an API many menus call with no home menu (csrf, codes, button rights): common, not the first menu by ID
            boolean common = uiMenu == null && urlMenu == null && r.get("commonApi") != null && Uf.num(r.get("commonApi")) == 1;
            int uiMenus = r.get("uiMenuCount") == null ? 0 : Uf.num(r.get("uiMenuCount"));
            menus.put("first", uiMenu != null ? uiMenu : urlMenu != null ? urlMenu.path() : common ? "공통 API" : null);
            menus.put("source", uiMenu != null ? "UI" : urlMenu != null ? "URL" : common ? "COMMON" : null);
            menus.put("menuId", urlMenu == null ? null : urlMenu.menuId());
            menus.put("count", r.get("menuCount") == null ? 0 : Uf.num(r.get("menuCount")));
            menus.put("uiMenus", uiMenus);
            m.put("menus", menus);
            m.put("stepCount", r.get("stepCount"));
            m.put("verifyCount", r.get("verifyCount"));
            m.put("aiStatus", r.get("aiStatus"));
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("state", r.get("confirmState"));
            c.put("versionNo", r.get("versionNo"));
            c.put("by", r.get("confirmedBy"));
            c.put("at", r.get("confirmedAt"));
            c.put("confirmedUflowId", r.get("confirmedUflowId"));
            c.put("draftUflowId", r.get("draftUflowId"));
            c.put("draftBy", r.get("draftBy"));
            m.put("confirm", c);
            m.put("lockedBy", r.get("lockedBy"));
            items.add(m);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("projectCode", run.getProjectCode());
        out.put("page", p);
        out.put("size", s);
        out.put("menuRunId", menuRunId);
        out.put("systemType", systemType);
        out.put("hasScreens", hasScreens);
        out.put("linkRunId", linkRunId);
        out.put("view", hasScreens ? view : "BACKEND");
        out.put("total", uf.countFlows(runId, run.getProjectCode(), menuRunId, linkRunId, view, qq, Uf.norm(entryType), Uf.norm(aiStatus),
                Uf.norm(confirm), menuOnly, verifyOnly, chunks, exclude));
        Map<String, Object> viewCounts = new LinkedHashMap<>();
        if (hasScreens && linkRunId != null) {
            for (String v : List.of("SCREEN", "BACKEND")) {
                viewCounts.put(v, v.equals(view) ? out.get("total") : uf.countFlows(runId, run.getProjectCode(), menuRunId, linkRunId, v, qq,
                        Uf.norm(entryType), Uf.norm(aiStatus), Uf.norm(confirm), menuOnly, verifyOnly, chunks, exclude));
            }
        }
        out.put("viewCounts", viewCounts);
        out.put("items", items);
        return out;
    }

    public Map<String, Object> confirmedForProject(String projectCode, String status, String updatedSince, int page, int size) {
        if (status != null && !status.isBlank() && !CONFIRMED.equals(status)) {
            throw new AnalyzerException(ErrorCode.API_001, "status는 CONFIRMED만 지원");
        }
        LocalDateTime since = parseTime(updatedSince);
        int s = Math.max(1, Math.min(500, size));
        int p = Math.max(0, page);
        List<Map<String, Object>> items = new ArrayList<>();
        for (UfHeader h : uf.selectConfirmedForProject(projectCode, since, p * s, s)) {
            items.add(headerView(h, false));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("projectCode", projectCode);
        out.put("page", p);
        out.put("size", s);
        out.put("total", uf.countConfirmedForProject(projectCode, since));
        out.put("items", items);
        return out;
    }

    public List<Map<String, Object>> feedback(String projectCode, String field, String since, int page, int size) {
        if (field != null && !field.isBlank() && !Set.of("TERM", "DESC").contains(field)) {
            throw new AnalyzerException(ErrorCode.API_001, "field는 TERM 또는 DESC");
        }
        int s = Math.max(1, Math.min(500, size));
        int p = Math.max(0, page);
        return uf.selectFeedback(projectCode, Uf.norm(field), parseTime(since), p * s, s);
    }

    public Map<String, Object> methodSource(long methodId) {
        Map<String, Object> m = uf.findMethodSource(methodId);
        if (m == null) {
            throw new AnalyzerException(ErrorCode.API_004, "메서드 " + methodId + " 없음");
        }
        Map<String, Object> out = new LinkedHashMap<>(m);
        String snippet = (String) m.get("snippet");
        if (snippet != null) {
            SecretMasker.Result r = SecretMasker.mask(snippet);
            out.put("snippet", r.text());
            out.put("maskedCount", r.count());
        } else {
            out.put("maskedCount", 0);
        }
        return out;
    }

    // ================================================================== helpers

    static void requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "쓰기 요청에는 X-User 헤더가 필요함");
        }
    }

    static LocalDateTime parseTime(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return s.length() <= 10 ? LocalDate.parse(s).atStartOfDay() : LocalDateTime.parse(s.length() > 19 ? s.substring(0, 19) : s);
        } catch (DateTimeParseException e) {
            throw new AnalyzerException(ErrorCode.API_001, "날짜 형식은 YYYY-MM-DD 또는 YYYY-MM-DDTHH:MM:SS");
        }
    }

    /** ORIGIN_SEQ of the rows of a state (for tests). */
    static Set<Integer> origins(List<UfRow> rows) {
        Set<Integer> s = new HashSet<>();
        rows.forEach(r -> s.add(r.getOriginSeq()));
        return s;
    }
}
