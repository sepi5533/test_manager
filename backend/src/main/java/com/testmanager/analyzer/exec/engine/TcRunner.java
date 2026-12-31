package com.testmanager.analyzer.exec.engine;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.testgen.data.InputAssembler;

/**
 * Runs the frozen spec of one TC (step5 4.3, 7, 8). Steps run in SPEC order; a step that needs a person
 * (ASSIST / MANUAL action, sentence-only verification, missing verification DB) stops the TC in
 * WAITING with its state saved, and {@link #run} continues from there once the person has judged it.
 * PASS / FAIL / BLOCK come only from rules (HTTP outcome, EXPECTED_JSON operators); the LLM plans
 * requests, suggests verdicts for sentences and analyses failures.
 */
public class TcRunner {

    /** Persistence used by the runner (ExecStore in production). */
    public interface Sink {
        void step(Map<String, Object> step);

        void query(int stepSeq, Map<String, Object> query);

        void waiting(String stateJson);

        void finish(String status, String summary, Integer failStep, Map<String, Object> context, Map<String, Object> detail,
                    Map<String, Object> aiAnalysis);

        /** Steps already recorded for this result (resume). */
        List<Map<String, Object>> recordedSteps();

        List<Map<String, Object>> recordedQueries();

        /** Folder for the runner's screenshots of this result (null: none are kept). */
        default java.nio.file.Path evidenceDir() {
            return null;
        }

        /** Registers a file the runner wrote (SCREENSHOT / DOM) as evidence of step {@code stepSeq}. */
        default void evidence(int stepSeq, String kind, String filePath) {
        }

        /** Stores what a batch changed in one table. */
        default void diff(int stepSeq, DbSnapshot.Diff diff) {
        }
    }

    public record Outcome(String status, String summary) {
    }

    private static final Set<String> ACTIONS = Set.of("API_CALL", "UI_ACTION", "MQ_SEND", "BATCH_RUN", "UNIT_CALL");
    /** The search button of a list screen, for an action with no trigger element (a load request). */
    public static final List<String> SEARCH_BUTTONS = List.of("button:text-is('검색')", "button:text-is('조회')", "a:text-is('검색')",
            "a:text-is('조회')", "input[type=submit][value='검색']", "input[type=button][value='검색']", "input[type=button][value='조회']",
            "form button[type=submit]"); // exact text: "검색 조건" (filter toggle) must not match
    private static final Set<String> BROWSER_ACTIONS = Set.of("OPEN_MENU", "UI_INPUT", "UI_ACTION", "VERIFY_UI");
    private static final Pattern ID_NAME = Pattern.compile("(?i).*(id|no|seq|sn|key|cd|code)$");
    private static final Pattern WRITE_VERB = Pattern.compile("(?i)(insert|save|update|delete|regist|modify|create|del|remove|proc|exec|store|apply|confirm|cancel|upload|send|submit)");
    private static final Pattern PATH_VAR = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_.]*)}");

    private final Map<String, Object> spec;
    private final String mode;
    private final EnvRuntime env;
    private final ExecAi ai;
    private final AnalyzerProperties.Exec cfg;
    private final Map<String, Object> options;
    private final Sink sink;
    private final BooleanSupplier cancelled;
    private ExecContext ctx;
    private DbVerifier db;
    private HttpTarget http;
    private UiDriver.Factory uiFactory;
    /** entryUrl (menu), screenUrl (screen of the steps), elements {name → [locator]} of that screen. */
    private Map<String, Object> ui = Map.of();
    private UiDriver browser;
    private BatchRules batchRules;
    private ApiExpect.Rules apiRules = new ApiExpect.Rules(null, null, c -> false);
    private com.testmanager.analyzer.exec.mail.MockMailServer mail;
    private UnitExec unit;
    /** Result of the BATCH_RUN step, judged by the VERIFY_DIFF step after it. */
    private BatchExecutor.Result batch;

    /** Batches run through the system's own request; without rules (or a request in them) a person runs them. */
    public TcRunner withBatch(BatchRules rules, com.testmanager.analyzer.exec.mail.MockMailServer mailServer) {
        this.batchRules = rules;
        this.mail = mailServer;
        return this;
    }

    /** Runs one unit case and leaves its files in the folder; the answer is result.json of the JUnit run. */
    public interface UnitExec {
        Map<String, Object> run(com.testmanager.analyzer.exec.unit.UnitCase c, java.nio.file.Path dir);
    }

    public TcRunner withUnit(UnitExec u) {
        this.unit = u;
        return this;
    }

    /** How API steps with an expected outcome are judged. */
    public TcRunner withApi(ApiExpect.Rules rules) {
        this.apiRules = rules;
        return this;
    }

    /** The TC has an API step that says what it expects (made from the target list). */
    @SuppressWarnings("unchecked")
    public static boolean expectsApi(Map<String, Object> spec) {
        return spec.get("steps") instanceof List<?> l && l.stream().anyMatch(s -> expected((Map<String, Object>) s) != null);
    }

    private static String expected(Map<String, Object> step) {
        return "API_CALL".equals(step.get("action")) ? str(map(map(step.get("target")).get("expect")).get("outcome")) : null;
    }

    /** Phase 4: UI steps of an AUTO run of a UI-channel TC go to a browser instead of HTTP calls. */
    public TcRunner withUi(UiDriver.Factory factory, Map<String, Object> uiTargets) {
        this.uiFactory = factory;
        this.ui = uiTargets == null ? Map.of() : uiTargets;
        return this;
    }

    boolean browserMode() {
        return "AUTO".equals(mode) && "UI".equals(spec.get("channel")) && uiFactory != null && env != null
                && !Boolean.FALSE.equals(options.get("browser"));
    }

    public TcRunner(Map<String, Object> spec, String mode, EnvRuntime env, ExecAi ai, AnalyzerProperties.Exec cfg,
                    Map<String, Object> options, Sink sink, BooleanSupplier cancelled) {
        this.spec = spec;
        this.mode = mode;
        this.env = env;
        this.ai = ai;
        this.cfg = cfg;
        this.options = options == null ? Map.of() : options;
        this.sink = sink;
        this.cancelled = cancelled;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> steps() {
        Object s = spec.get("steps");
        return s instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
    }

    /**
     * @param state saved state of a waiting TC (null: start); {@code nextSeq} in it is the first step to run
     * @param seq   run-wide counter for ${seq}
     */
    public Outcome run(Map<String, Object> state, int seq) {
        int next;
        if (state == null) {
            ctx = new ExecContext();
            ctx.seq = seq;
            ctx.env.putAll(env == null ? Map.of() : env.vars());
            next = 1;
        } else {
            ctx = ExecContext.fromMap(state.get("ctx") instanceof Map<?, ?> m ? (Map<String, Object>) (Map<?, ?>) m : null);
            next = state.get("nextSeq") instanceof Number n ? n.intValue() : 1;
        }
        try (DbVerifier d = env != null && env.dbAvailable() ? new DbVerifier(env) : null) {
            db = d;
            http = env == null ? null : new HttpTarget(env, ctx);
            if (state == null && !prepareData()) {
                return finish();
            }
            if (state != null) {
                reapplyPrepared();
            }
            for (Map<String, Object> st : steps()) {
                int s = num(st.get("seq"));
                if (s < next) {
                    continue;
                }
                if (cancelled.getAsBoolean()) {
                    record(st, "BLOCK", "AUTO", "실행 작업 취소", null, null, null, null, 0);
                    continue;
                }
                String action = str(st.get("action"));
                if (ACTIONS.contains(action) && !ctx.baselineTaken) {
                    takeBaselines();
                }
                boolean waits;
                if ("AUTH".equals(category()) && ACTIONS.contains(action) && !"FAIL".equals(ctx.actionOutcome)
                        && !"BLOCK".equals(ctx.actionOutcome)) {
                    // a user without the permission is needed: the environment logs in with the test account only
                    waits = waitUser(st, guide(st, "권한 없는 계정으로 로그인한 뒤 이 단계를 수행하고, 차단(오류·접근 거부)되면 PASS로 판정하세요"),
                            null);
                } else {
                    waits = browserMode() && BROWSER_ACTIONS.contains(action) && num(map(st.get("target")).get("repeat")) < 2
                            ? browserStep(st, action) : execute(st, action);
                }
                if (waits) {
                    Map<String, Object> saved = new LinkedHashMap<>();
                    saved.put("nextSeq", s);
                    saved.put("ctx", ctx.toMap());
                    sink.waiting(JsonUtil.toJson(saved));
                    return new Outcome("WAITING", "단계 " + s + " 사람 확인 대기");
                }
            }
        } finally {
            if (browser != null) {
                browser.close();
                browser = null;
            }
        }
        return finish();
    }

    /** Called after a person judged waiting step {@code seq}: records the action outcome and returns the state to resume. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> afterUserStep(Map<String, Object> state, Map<String, Object> step, String status) {
        Map<String, Object> s = new LinkedHashMap<>(state == null ? Map.of() : state);
        ExecContext c = ExecContext.fromMap(s.get("ctx") instanceof Map<?, ?> m ? (Map<String, Object>) (Map<?, ?>) m : null);
        if (ACTIONS.contains(str(step.get("action"))) && ("FAIL".equals(status) || "BLOCK".equals(status))) {
            c.actionOutcome = status;
        }
        s.put("ctx", c.toMap());
        s.put("nextSeq", num(step.get("seq")) + 1);
        return s;
    }

    // ------------------------------------------------------------------ dispatch

    /** @return true when the step waits for a person */
    private boolean execute(Map<String, Object> st, String action) {
        boolean auto = "AUTO".equals(mode);
        boolean manual = "MANUAL".equals(mode);
        switch (action) {
            case "API_CALL" -> {
                if (manual) {
                    return waitUser(st, guide(st, "API를 직접 호출(또는 해당 화면에서 처리)한 뒤 결과를 판정하세요"), null);
                }
                if (expected(st) != null) {
                    return expectedCall(st);
                }
                return apiStep(st, str(map(st.get("target")).get("url")), str(map(st.get("target")).get("method")), inputOf(st));
            }
            case "OPEN_MENU" -> {
                if (auto) {
                    record(st, "SKIP", "AUTO", "API 대체 실행: 화면 진입 생략 (" + nz(map(st.get("target")).get("menuPath"), "메뉴") + ")",
                            null, null, null, null, 0);
                    return false;
                }
                record(st, "SKIP", "AUTO", "안내 단계: 다음 조작 단계에서 함께 수행", guide(st, null), null, null, null, 0);
                return false;
            }
            case "UI_INPUT" -> {
                Map<String, Object> in = inputOf(st);
                if (in == null) {
                    return true; // BLOCK recorded inside
                }
                ctx.pendingInput.clear();
                ctx.pendingInput.putAll(in);
                ctx.input.putAll(in);
                if (auto) {
                    record(st, "PASS", "AUTO", "입력값 준비 " + in.size() + "개 (다음 처리 단계의 요청으로 전송)", Map.of("input", Masker.maskMap(in)),
                            null, null, null, 0);
                } else {
                    record(st, "SKIP", "AUTO", "안내 단계: 아래 입력값을 화면에 입력", guide(st, null), null, null, null, 0);
                }
                return false;
            }
            case "UI_ACTION" -> {
                if (!auto) {
                    return waitUser(st, guide(st, "화면에서 입력 후 버튼을 누르고 결과를 판정하세요"), null);
                }
                String wait = str(map(st.get("target")).get("waitForResponse"));
                Matcher m = Pattern.compile("^\\s*(GET|POST|PUT|DELETE|PATCH|ANY)?\\s*(\\S+)\\s*$", Pattern.CASE_INSENSITIVE).matcher(nz(wait, ""));
                if (!m.matches()) {
                    return waitUser(st, guide(st, "호출 주소를 알 수 없어 자동 실행 불가 — 화면에서 직접 수행하세요"), null);
                }
                Map<String, Object> in = new LinkedHashMap<>(ctx.pendingInput);
                return apiStep(st, m.group(2), m.group(1), in);
            }
            case "VERIFY_UI", "VERIFY_EXT" -> {
                Map<String, Object> rule = "VERIFY_UI".equals(action) && auto && !ctx.lastResponse.isEmpty() ? httpUiJudge() : null;
                if (rule != null && "HIGH".equals(rule.get("confidence")) && autoConfirm()) {
                    record(st, str(rule.get("verdict")), "AUTO", "화면 확인(규칙, HTTP 응답 기준 · 화면 미확인): " + rule.get("reason"), null,
                            map(rule.get("observed")), rule, null, 0);
                    return false;
                }
                Map<String, Object> facts = new LinkedHashMap<>();
                facts.put("tc", tcFacts());
                facts.put("step", Map.of("seq", st.get("seq"), "action", action, "desc", nz(st.get("desc"), ""),
                        "expected", nz(st.get("expected"), "")));
                if ("VERIFY_EXT".equals(action)) {
                    facts.put("externalExpected", st.get("queries"));
                }
                facts.put("observed", ctx.lastResponse.isEmpty() ? Map.of("note", "관찰된 응답 없음 (사람이 조작한 단계)") : ctx.lastResponse);
                Map<String, Object> suggestion = ctx.lastResponse.isEmpty() ? null : ai.suggestVerdict(facts);
                if (suggestion != null && Boolean.TRUE.equals(options.get("aiAutoConfirm")) && "HIGH".equals(suggestion.get("confidence"))
                        && !"UNKNOWN".equals(suggestion.get("verdict"))) {
                    record(st, str(suggestion.get("verdict")), "AI", "AI 판정 자동 확정: " + nz(suggestion.get("reason"), ""), null, null,
                            null, suggestion, 0);
                    return false;
                }
                Map<String, Object> g = guide(st, "기대 결과를 확인하고 판정하세요" + (suggestion != null ? " (AI 제안 참고)" : ""));
                if (rule != null) {
                    g.put("observed", rule.get("observed"));
                    Map<String, Object> rs = new LinkedHashMap<>(rule);
                    rs.remove("observed");
                    g.put("ruleSuggest", rs);
                } else if (!ctx.lastResponse.isEmpty()) {
                    g.put("observed", Map.of("status", nz(ctx.lastResponse.get("status"), "-"), "url", nz(ctx.lastResponse.get("finalUrl"), "")));
                }
                return waitUser(st, g, suggestion);
            }
            case "MQ_SEND" -> {
                return waitUser(st, guide(st, "메시지를 발행한 뒤 완료를 누르세요 (자동 실행 미지원)"), null);
            }
            case "BATCH_RUN" -> {
                // a step without a registered ID (generated from a flow) cannot fill the request
                if (manual || batchRules == null || !batchRules.runnable() || map(st.get("target")).get("registryId") == null) {
                    return waitUser(st, guide(st, "배치를 실행한 뒤 완료를 누르세요" + (manual ? "" : " (자동 실행 요청이 없음: 규칙 target.batch-request, 배치 ID)")), null);
                }
                Map<String, Object> in = inputOf(st);
                if (in == null) {
                    return false; // BLOCK recorded inside
                }
                long t0 = System.currentTimeMillis();
                batch = new BatchExecutor(batchRules, env, http, ctx, db, mail, Math.max(200, cfg.getVerifyIntervalMs()), this::response)
                        .run(map(st.get("target")), in);
                batch.diffs().forEach(d -> sink.diff(num(st.get("seq")), d));
                ctx.input.putAll(in);
                if (!"PASS".equals(batch.status())) {
                    ctx.actionOutcome = batch.status();
                }
                record(st, batch.status(), "AUTO", batch.message(), batch.request(), batch.response(), null, null, System.currentTimeMillis() - t0);
                return false;
            }
            case "UNIT_CALL" -> {
                if (manual || unit == null) {
                    return waitUser(st, guide(st, "이 메서드를 호출하는 테스트를 직접 실행한 뒤 결과를 판정하세요"), null);
                }
                return unitCall(st);
            }
            case "VERIFY_DIFF" -> {
                if (batch == null) {
                    return waitUser(st, guide(st, "배치를 자동으로 실행하지 않아 전후 비교가 없습니다. 데이터를 직접 확인하고 판정하세요"), null);
                }
                BatchExecutor.Verdict v = BatchExecutor.judgeChanges(batch, map(map(st.get("target")).get("expect")));
                if ("WAIT".equals(v.status())) {
                    return waitUser(st, guide(st, v.message() + ". 아래 데이터 변화를 보고 판정하세요"), null);
                }
                record(st, v.status(), "AUTO", v.message(), null, null, null, null, 0);
                return false;
            }
            case "VERIFY_DB" -> {
                return verifyDb(st);
            }
            default -> {
                return waitUser(st, guide(st, "자동 실행할 수 없는 단계(" + action + ") — 직접 수행 후 판정하세요"), null);
            }
        }
    }

    // ------------------------------------------------------------------ browser (Phase 4)

    private UiDriver browser() throws UiDriver.UiFailure {
        if (browser == null) {
            try {
                http.ensureLogin();
            } catch (HttpTarget.Blocked b) {
                throw new UiDriver.UiFailure("로그인 실패: " + b.getMessage());
            }
            browser = uiFactory.open(env.baseUrl(), new LinkedHashMap<>(ctx.cookies), env.allowedHosts(), sink.evidenceDir());
        }
        return browser;
    }

    /** One UI step in the browser. @return true when the step waits for a person */
    private boolean browserStep(Map<String, Object> st, String action) {
        int seq = num(st.get("seq"));
        if (("UI_ACTION".equals(action) || "UI_INPUT".equals(action))
                && ("FAIL".equals(ctx.actionOutcome) || "BLOCK".equals(ctx.actionOutcome))) {
            record(st, "SKIP", "RUNNER", "앞선 단계 실패로 생략", null, null, null, null, 0);
            return false;
        }
        long t0 = System.currentTimeMillis();
        try {
            UiDriver b = browser();
            return switch (action) {
                case "OPEN_MENU" -> uiOpen(b, st, seq, t0);
                case "UI_INPUT" -> uiInput(b, st, seq, t0);
                case "UI_ACTION" -> uiAction(b, st, seq, t0);
                default -> uiVerify(b, st, seq, t0);
            };
        } catch (UiDriver.UiFailure e) {
            if (!"VERIFY_UI".equals(action)) {
                ctx.actionOutcome = "BLOCK";
            }
            record(st, "BLOCK", "RUNNER", "브라우저 실행 불가: " + e.getMessage(), null, null, null, null, System.currentTimeMillis() - t0);
            return false;
        }
    }

    private boolean uiOpen(UiDriver b, Map<String, Object> st, int seq, long t0) throws UiDriver.UiFailure {
        String entry = str(ui.get("entryUrl"));
        String screen = str(ui.get("screenUrl"));
        Map<String, Object> target = map(st.get("target"));
        if (entry == null && screen == null) {
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "RUNNER", "메뉴 진입 URL을 알 수 없음 (메뉴 " + nz(target.get("menuId"), nz(spec.get("menuId"), "-"))
                    + ") — 화면 분석 메뉴의 진입 URL 확인", null, null, null, null, 0);
            return false;
        }
        Map<String, Object> request = new LinkedHashMap<>();
        List<String> trail = new ArrayList<>();
        // the menu as the system's own menu link opens it (goMenu(url, menuId) → POST selectedMenuId): the system keys the
        // screen's button permissions to the selected menu, a bare GET leaves them for no menu and removes the buttons
        Map<String, String> menuForm = menuForm(target);
        Map<String, Object> r = menuForm.isEmpty() || entry == null ? b.gotoUrl(seq, entry != null ? entry : screen)
                : b.postForm(seq, entry, menuForm);
        if (!menuForm.isEmpty() && entry != null && num(r.get("status")) == 405) {
            r = b.gotoUrl(seq, entry + query(entry, menuForm));
        }
        evidence(seq, r);
        request.put("entryUrl", entry != null ? entry : screen);
        if (!menuForm.isEmpty() && entry != null) {
            request.put("menuForm", menuForm);
        }
        trail.add(entry != null ? "메뉴 " + entry + (menuForm.isEmpty() ? "" : " (" + menuForm + ")") : "화면 " + screen);
        if (Boolean.TRUE.equals(r.get("ok")) && entry != null && screen != null && !sameUrl(entry, screen)) {
            Map<String, String> params = new LinkedHashMap<>(menuForm);
            params.putAll(screenParams());
            if (params.isEmpty()) {
                r = b.gotoUrl(seq, screen);
            } else {
                // as the screen itself does (form submit): parameters in the POST body, never in the address
                r = b.postForm(seq, screen, params);
                if (num(r.get("status")) == 405) {
                    r = b.gotoUrl(seq, screen + query(screen, params));
                    request.put("fallback", "POST 거부(405) → GET");
                }
                request.put("screenForm", Masker.maskMap(new LinkedHashMap<String, Object>(params)));
            }
            evidence(seq, r);
            request.put("screenUrl", screen);
            trail.add("화면 " + screen + (params.isEmpty() ? "" : " (POST " + String.join(", ", params.keySet()) + ")"));
        }
        String route = str(target.get("openRoute"));
        if (route != null && pageBlock(r) == null) {
            String url = routeUrl(route); // the record's own screen, below the menu
            if (url == null) {
                blockRoute(st, route, request, r, t0);
                return false;
            }
            r = b.gotoUrl(seq, url);
            evidence(seq, r);
            request.put("detailUrl", url);
            trail.add("상세 화면 " + url);
        }
        String block = pageBlock(r);
        if (block != null) {
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "RUNNER", block, request, observed(r), null, null, System.currentTimeMillis() - t0);
            return false;
        }
        record(st, "PASS", "RUNNER", "화면 진입: " + String.join(" → ", trail) + (r.get("title") != null ? " (" + r.get("title") + ")" : ""),
                request, observed(r), null, null, System.currentTimeMillis() - t0);
        return false;
    }

    /** {menuParam: menuId} when the environment names the parameter its menus send (env variable menuParam), else empty. */
    private Map<String, String> menuForm(Map<String, Object> target) {
        Object name = env.vars() == null ? null : env.vars().get("menuParam");
        String menuId = str(ui.get("menuId"));
        if (menuId == null) {
            menuId = target.get("menuId") == null ? str(spec.get("menuId")) : str(target.get("menuId"));
        }
        if (name == null || String.valueOf(name).isBlank() || menuId == null) {
            return Map.of();
        }
        Map<String, String> m = new LinkedHashMap<>();
        m.put(String.valueOf(name).strip(), menuId);
        return m;
    }

    private static String query(String url, Map<String, String> params) {
        List<String> parts = new ArrayList<>();
        params.forEach((k, v) -> parts.add(java.net.URLEncoder.encode(k, java.nio.charset.StandardCharsets.UTF_8) + "="
                + java.net.URLEncoder.encode(v, java.nio.charset.StandardCharsets.UTF_8)));
        return parts.isEmpty() ? "" : (url.contains("?") ? "&" : "?") + String.join("&", parts);
    }

    /** Parameters that open the screen: the identifying scalar inputs (…Id, …No, …Seq, …Cd) of the TC's UI_INPUT step. */
    @SuppressWarnings("unchecked")
    private Map<String, String> screenParams() {
        Map<String, String> parts = new LinkedHashMap<>();
        for (Map<String, Object> s : steps()) {
            if (!"UI_INPUT".equals(s.get("action")) || s.get("input") == null) {
                continue;
            }
            try {
                Object r = ExpressionResolver.resolve(s.get("input"), ctx);
                if (r instanceof Map<?, ?> m) {
                    InputAssembler.flatten((Map<String, Object>) m).forEach((k, v) -> {
                        if (v != null && !(v instanceof Map) && !(v instanceof List) && ID_NAME.matcher(k).matches() && !k.contains(".")
                                && !omitted().contains(k)) {
                            parts.put(k, String.valueOf(v));
                        }
                    });
                }
            } catch (ExpressionResolver.Unresolved u) {
                // no query
            }
            break;
        }
        return parts;
    }

    private void blockRoute(Map<String, Object> st, String route, Map<String, Object> request, Map<String, Object> page, long t0) {
        ctx.actionOutcome = "BLOCK";
        record(st, "BLOCK", "RUNNER", "상세 화면을 열 수 없음 — 주소 " + route + "에 넣을 값이 입력값에 없음", request,
                page == null ? null : observed(page), null, null, System.currentTimeMillis() - t0);
    }

    /** Address of a detail screen (/approvals/{id}) with the TC's input values, null when a value is missing or empty. */
    private String routeUrl(String route) {
        Map<String, Object> in = routeValues();
        Matcher m = PATH_VAR.matcher(route);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object v = in.get(m.group(1));
            if (v == null || String.valueOf(v).isBlank()) {
                return null;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(java.net.URLEncoder.encode(String.valueOf(v).strip(),
                    java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20")));
        }
        return m.appendTail(sb).toString();
    }

    /** Input values that go into the address of a detail screen instead of a field: variable name → value. */
    @SuppressWarnings("unchecked")
    private Map<String, Object> routeValues() {
        Set<String> names = new LinkedHashSet<>();
        Map<String, Object> flat = Map.of();
        for (Map<String, Object> s : steps()) {
            String route = str(map(s.get("target")).get("openRoute"));
            if (route != null) {
                PATH_VAR.matcher(route).results().forEach(x -> names.add(x.group(1)));
            }
            if (flat.isEmpty() && "UI_INPUT".equals(s.get("action")) && s.get("input") != null) {
                try {
                    if (ExpressionResolver.resolve(s.get("input"), ctx) instanceof Map<?, ?> m) {
                        flat = InputAssembler.flatten((Map<String, Object>) m);
                    }
                } catch (ExpressionResolver.Unresolved u) {
                    // the input step reports it
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        for (String n : names) {
            out.put(n, omitted().contains(n) ? null : flat.get(n));
        }
        return out;
    }

    /** Parameter paths the TC leaves out on purpose (required-missing exception, key E:path:REQUIRED). */
    private Set<String> omitted() {
        String k = str(spec.get("tcKey"));
        if (k != null && k.startsWith("E:") && k.endsWith(":REQUIRED")) {
            return Set.of(k.substring(2, k.length() - ":REQUIRED".length()));
        }
        return Set.of();
    }

    @SuppressWarnings("unchecked")
    private boolean uiInput(UiDriver b, Map<String, Object> st, int seq, long t0) throws UiDriver.UiFailure {
        Map<String, Object> in = inputOf(st);
        if (in == null) {
            return false;
        }
        ctx.pendingInput.clear();
        ctx.pendingInput.putAll(in);
        ctx.input.putAll(in);
        Map<String, Object> binding = map(st.get("binding"));
        Map<String, Object> elements = map(ui.get("elements"));
        List<Map<String, Object>> fields = new ArrayList<>();
        Map<String, Object> values = new LinkedHashMap<>(in);
        for (String o : omitted()) {
            values.putIfAbsent(o, ""); // the screen may hold a value already: clear it so the omission really happens
        }
        Set<String> inAddress = new LinkedHashSet<>(routeValues().keySet());
        inAddress.retainAll(values.keySet());
        for (Map.Entry<String, Object> e : values.entrySet()) {
            String key = e.getKey();
            if (inAddress.contains(key)) {
                continue; // sent with the address of the detail screen, not typed
            }
            String last = key.contains(".") ? key.substring(key.lastIndexOf('.') + 1) : key;
            Map<String, Object> bd = map(binding.get(key));
            Set<String> locs = new LinkedHashSet<>();
            if (bd.get("locator") != null) {
                locs.add(str(bd.get("locator")));
            }
            if (bd.get("candidates") instanceof List<?> cs) {
                cs.forEach(c -> locs.add(String.valueOf(c)));
            }
            if (elements.get(last) instanceof List<?> el) {
                el.forEach(c -> locs.add(String.valueOf(c)));
            }
            locs.add("[name='" + key + "']");
            locs.add("[name='" + last + "']");
            locs.add("#" + last);
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("key", key);
            f.put("value", e.getValue());
            f.put("locators", new ArrayList<>(locs));
            if (bd.get("label") != null) {
                f.put("label", bd.get("label"));
            }
            if (bd.get("inputType") != null) {
                f.put("inputType", bd.get("inputType"));
            }
            fields.add(f);
        }
        Map<String, Object> r = fields.isEmpty() && !inAddress.isEmpty() ? b.observe(seq) : b.fill(seq, fields);
        evidence(seq, r);
        int ok = 0;
        int scalar = 0;
        List<String> missing = new ArrayList<>();
        List<String> disabled = new ArrayList<>();
        List<String> noOption = new ArrayList<>();
        Set<String> opened = screenParams().keySet();
        if (r.get("fields") instanceof List<?> rs) {
            for (Object o : rs) {
                Map<String, Object> fr = (Map<String, Object>) o;
                if (fr.get("skipped") != null) {
                    continue;
                }
                scalar++;
                String key = str(fr.get("key"));
                if (Boolean.TRUE.equals(fr.get("ok"))) {
                    ok++;
                    ctx.notSent.remove(key);
                    continue;
                }
                if (str(fr.get("error")) != null && str(fr.get("error")).startsWith("선택지에 없는 값")) {
                    noOption.add(key + "=" + str(fr.get("error")).replaceFirst("^선택지에 없는 값 ", ""));
                } else {
                    (Boolean.TRUE.equals(fr.get("disabled")) ? disabled : missing).add(key);
                }
                if (!opened.contains(key)) {
                    ctx.notSent.add(key); // the screen sends its own value (or none): not the test input
                }
            }
        }
        String msg = "화면 입력 " + ok + "/" + scalar + "개" + (missing.isEmpty() ? "" : " · 화면에 없는 항목: "
                + String.join(", ", missing.subList(0, Math.min(8, missing.size()))) + (missing.size() > 8 ? " 외 " + (missing.size() - 8) + "개" : ""))
                + (disabled.isEmpty() ? "" : " · 비활성 항목(전송 안 됨): " + String.join(", ", disabled))
                + (noOption.isEmpty() ? "" : " · 선택지에 없는 값: " + String.join(" / ", noOption))
                + (inAddress.isEmpty() ? "" : " · 상세 화면 주소로 전달: " + String.join(", ", inAddress));
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("fields", r.get("fields"));
        resp.put("screenshot", r.get("screenshot"));
        record(st, "PASS", "RUNNER", msg, Map.of("input", Masker.maskMap(values)), resp, null, null, System.currentTimeMillis() - t0);
        return false;
    }

    private boolean uiAction(UiDriver b, Map<String, Object> st, int seq, long t0) throws UiDriver.UiFailure {
        Map<String, Object> target = map(st.get("target"));
        List<String> locs = new ArrayList<>();
        if (target.get("locator") != null) {
            locs.add(str(target.get("locator")));
        }
        if (target.get("candidates") instanceof List<?> cs) {
            cs.forEach(c -> locs.add(String.valueOf(c)));
        }
        String text = str(target.get("text"));
        String route = str(target.get("openRoute"));
        if (locs.isEmpty() && text == null && route == null && Boolean.TRUE.equals(target.get("unknownTrigger"))) {
            Map<String, Object> page = b.observe(seq);
            evidence(seq, page);
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "RUNNER", "실행할 버튼을 찾지 못함 — 화면 분석에 이 요청을 보내는 버튼이 없음, 동작 단계에 버튼 이름이나 위치 지정 필요",
                    null, observed(page), null, null, System.currentTimeMillis() - t0);
            return false;
        }
        if (locs.isEmpty() && text == null && route == null) {
            // no trigger element in the analysis: a list the screen loads by itself and reloads on its search condition
            // (useListPage load). Press the screen's search button, which re-runs that request.
            locs.addAll(SEARCH_BUTTONS);
        }
        String waitMethod = null;
        String waitUrl = null;
        Matcher m = Pattern.compile("^\\s*(GET|POST|PUT|DELETE|PATCH|ANY)?\\s*(\\S+)\\s*$", Pattern.CASE_INSENSITIVE)
                .matcher(nz(target.get("waitForResponse"), ""));
        if (m.matches()) {
            waitMethod = m.group(1) == null ? null : m.group(1).toUpperCase(Locale.ROOT);
            waitUrl = m.group(2).split(",")[0];
        }
        Map<String, Object> request = new LinkedHashMap<>();
        String url = null;
        if (route != null) {
            url = routeUrl(route);
            if (url == null) {
                blockRoute(st, route, request, null, t0);
                return false;
            }
            request.put("detailUrl", url);
            // the request of this very record: /approvals/{*}/display → /approvals/123/display
            Matcher id = PATH_VAR.matcher(route);
            if (waitUrl != null && id.find() && !id.find() && waitUrl.split("\\{", -1).length == 2) {
                waitUrl = waitUrl.replaceFirst("\\{[^}]*}", Matcher.quoteReplacement(url.substring(route.indexOf('{'))));
            }
        } else {
            request.put("text", text);
            request.put("locators", locs);
        }
        if (waitUrl != null) {
            request.put("waitForResponse", (waitMethod == null ? "" : waitMethod + " ") + waitUrl);
        }
        Map<String, Object> r = route == null ? b.click(seq, text, locs, waitMethod, waitUrl)
                : waitUrl == null ? b.gotoUrl(seq, url) : b.openAndWait(seq, url, waitMethod, waitUrl);
        evidence(seq, r);
        if (!Boolean.TRUE.equals(r.get("ok"))) {
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "RUNNER", nz(r.get("error"), "클릭 실패") + (text == null ? "" : " ('" + text + "')"), request, observed(r), null, null,
                    System.currentTimeMillis() - t0);
            return false;
        }
        if (route == null) {
            request.put("clicked", r.get("locator"));
        }
        Map<String, Object> obs = observed(r);
        Map<String, Object> resp = map(r.get("response"));
        obs.put("status", resp.get("status"));
        obs.put("requestSent", waitUrl == null || !resp.isEmpty());
        if (!resp.isEmpty()) {
            obs.put("responseUrl", resp.get("url"));
        }
        ctx.lastResponse.clear();
        ctx.lastResponse.putAll(obs);
        ctx.lastResponse.put("browser", true);
        String block = pageBlock(r);
        String status;
        String msg;
        if (block != null) {
            status = "BLOCK";
            msg = block;
        } else {
            Map<String, Object> j = UiJudge.judge(obs, "REFLECTED", env.errorPatterns());
            status = "FAIL".equals(j.get("verdict")) ? "FAIL" : "PASS";
            msg = (route == null ? "'" + nz(text, "버튼") + "' 클릭" : "상세 화면 열기 " + url) + " · " + (resp.isEmpty() ? waitUrl == null ? "응답 대기 없음" : "요청 미전송" : "HTTP " + resp.get("status"))
                    + ("FAIL".equals(status) ? " · " + j.get("reason") : "") + dialogsText(r);
        }
        if (!"PASS".equals(status)) {
            ctx.actionOutcome = status;
        }
        record(st, status, "RUNNER", msg, request, obs, null, null, System.currentTimeMillis() - t0);
        return false;
    }

    @SuppressWarnings("unchecked")
    private boolean uiVerify(UiDriver b, Map<String, Object> st, int seq, long t0) throws UiDriver.UiFailure {
        if ("BLOCK".equals(ctx.actionOutcome) && ctx.lastResponse.isEmpty()) {
            record(st, "SKIP", "RUNNER", "앞선 단계 실행 불가로 생략", null, null, null, null, 0);
            return false;
        }
        Map<String, Object> r = b.observe(seq);
        evidence(seq, r);
        Map<String, Object> obs = new LinkedHashMap<>(ctx.lastResponse);
        List<Object> dialogs = new ArrayList<>(obs.get("dialogs") instanceof List<?> l ? (List<Object>) l : List.of());
        if (r.get("dialogs") instanceof List<?> l) {
            dialogs.addAll(l);
        }
        obs.put("dialogs", dialogs);
        obs.put("messages", r.get("messages"));
        obs.put("url", r.get("url"));
        obs.put("title", r.get("title"));
        obs.put("screenshot", r.get("screenshot"));
        Map<String, Object> j = UiJudge.judge(obs, nz(spec.get("expectedKind"), "REFLECTED"), env.errorPatterns());
        settle(j, obs);
        String again = "PASS".equals(j.get("verdict")) ? research(b, seq, obs) : "";
        if ("HIGH".equals(j.get("confidence")) && autoConfirm()) {
            record(st, str(j.get("verdict")), "RUNNER", "화면 확인(규칙): " + j.get("reason") + again, null, obs, j, null,
                    System.currentTimeMillis() - t0);
            return false;
        }
        Map<String, Object> g = guide(st, "기대 결과를 확인하고 판정하세요 (브라우저 캡처 참고)");
        g.put("observed", obs);
        g.put("ruleSuggest", j);
        record(st, "WAITING_USER", "USER", str(g.get("instruction")), g, obs, null, null, System.currentTimeMillis() - t0);
        return true;
    }

    /**
     * A normal case that got a normal response with no message on the screen: nothing is left for a person to see when
     * the function changes no data (open, view, download) or a DB check step decides afterwards. Raises the rule's
     * MEDIUM pass to HIGH (auto-confirmed) in those two cases only; any message on the screen still goes to a person.
     */
    private void settle(Map<String, Object> j, Map<String, Object> obs) {
        if (!"PASS".equals(j.get("verdict")) || !"MEDIUM".equals(j.get("confidence")) || Boolean.FALSE.equals(obs.get("requestSent"))
                || !"REFLECTED".equals(nz(spec.get("expectedKind"), "REFLECTED"))
                || j.get("neutral") instanceof List<?> n && !n.isEmpty()) {
            return;
        }
        boolean db = steps().stream().anyMatch(s -> "VERIFY_DB".equals(s.get("action")) && s.get("queries") instanceof List<?> q && !q.isEmpty());
        j.put("confidence", "HIGH");
        j.put("reason", j.get("reason") + (db ? " — 반영 여부는 DB 확인 단계에서 판정" : " — 데이터를 바꾸지 않는 기능(화면 열기·조회·다운로드)"));
    }

    /**
     * After a processed action: the list again with the state the action wrote as its search condition (UPDATE … SET
     * DEL_AT = 'Y' → srchDelAt = Y), so the evidence shows the processed row a default list hides. Evidence only.
     * @return text for the step message, "" when the screen has no such condition
     */
    @SuppressWarnings("unchecked")
    private String research(UiDriver b, int seq, Map<String, Object> obs) {
        List<Map<String, Object>> filters = new ArrayList<>();
        Set<String> find = new LinkedHashSet<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Map<String, Object> s : steps()) {
            if (!"VERIFY_DB".equals(s.get("action")) || !(s.get("queries") instanceof List<?> qs)) {
                continue;
            }
            for (Object o : qs) {
                Map<String, Object> q = (Map<String, Object>) o;
                if (!"UPDATE".equals(str(q.get("dmlType")))) {
                    continue;
                }
                boolean any = false;
                for (Map.Entry<String, Object> e : map(map(q.get("expected")).get("columns")).entrySet()) {
                    Object lit = map(map(e.getValue()).get("eq")).get("literal");
                    String col = e.getKey();
                    if (lit == null || String.valueOf(lit).length() > 20 || !seen.add(col)) {
                        continue;
                    }
                    String c = com.testmanager.analyzer.testgen.sql.VerifySqlSynthesizer.camel(col);
                    filters.add(Map.of("names", List.of("srch" + c, "search" + c, "sch" + c), "value", String.valueOf(lit)));
                    any = true;
                }
                if (any) {
                    for (Object src : map(q.get("binds")).values()) {
                        try {
                            Object v = ExpressionResolver.source(src, ctx);
                            if (v != null && String.valueOf(v).length() >= 3) {
                                find.add(String.valueOf(v));
                            }
                        } catch (RuntimeException e) {
                            // a key that does not resolve is just not looked for
                        }
                    }
                }
            }
        }
        if (filters.isEmpty()) {
            return "";
        }
        try {
            Map<String, Object> r = b.research(seq, filters, new ArrayList<>(find));
            if (!(r.get("applied") instanceof List<?> applied) || applied.isEmpty()) {
                return "";
            }
            evidence(seq, r);
            List<String> conds = new ArrayList<>();
            for (Object a : applied) {
                Map<String, Object> m = (Map<String, Object>) a;
                conds.add(m.get("name") + "=" + m.get("value"));
            }
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("conditions", conds);
            info.put("searched", r.get("searched"));
            info.put("found", r.get("found"));
            info.put("screenshot", r.get("screenshot"));
            obs.put("research", info);
            if (!Boolean.TRUE.equals(r.get("searched"))) {
                return " · 처리 상태 재조회 실패(" + String.join(", ", conds) + "): " + nz(r.get("error"), "검색하지 못함");
            }
            List<?> found = r.get("found") instanceof List<?> f ? f : List.of();
            return " · 처리 상태로 재조회(" + String.join(", ", conds) + "): "
                    + (find.isEmpty() ? "화면 캡처" : found.isEmpty() ? "대상 " + String.join(", ", find) + " 목록에 없음"
                            : "대상 " + found.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(", ")) + " 확인");
        } catch (UiDriver.UiFailure | RuntimeException e) {
            return " · 처리 상태 재조회 실패: " + e.getMessage();
        }
    }

    private boolean autoConfirm() {
        return cfg.isUiRuleAutoConfirm() && !Boolean.FALSE.equals(options.get("uiRuleAutoConfirm"));
    }

    /** Navigation / page outcome that stops the TC: runner error, HTTP ≥ 400 on the page, login page. */
    private static String pageBlock(Map<String, Object> r) {
        if (!Boolean.TRUE.equals(r.get("ok"))) {
            return nz(r.get("error"), "화면 진입 실패");
        }
        if (r.get("status") instanceof Number n && n.intValue() >= 400) {
            return "화면 응답 HTTP " + n.intValue() + " (" + nz(r.get("url"), "") + ")";
        }
        String url = nz(r.get("url"), "").toLowerCase(Locale.ROOT);
        if (url.matches(".*/(login|signin|logon)[^/]*$") || url.contains("/login.") || url.contains("login.do")) {
            return "로그인 화면으로 이동 (세션 만료·권한 없음): " + r.get("url");
        }
        return null;
    }

    private static Map<String, Object> observed(Map<String, Object> r) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String k : List.of("url", "title", "status", "dialogs", "messages", "screenshot", "locator", "fields", "dom", "tried")) {
            if (r.get(k) != null) {
                m.put(k, r.get(k));
            }
        }
        return m;
    }

    private static String dialogsText(Map<String, Object> r) {
        if (!(r.get("dialogs") instanceof List<?> l) || l.isEmpty()) {
            return "";
        }
        List<String> t = new ArrayList<>();
        for (Object o : l) {
            if (o instanceof Map<?, ?> d) {
                t.add(d.get("type") + " '" + d.get("message") + "'");
            }
        }
        return " · 대화상자: " + String.join(", ", t);
    }

    private static boolean sameUrl(String a, String b) {
        return a.split("\\?")[0].replaceAll("/+$", "").equalsIgnoreCase(b.split("\\?")[0].replaceAll("/+$", ""));
    }

    private void evidence(int seq, Map<String, Object> r) {
        if (r.get("screenshot") != null) {
            sink.evidence(seq, "SCREENSHOT", str(r.get("screenshot")));
        }
        if (r.get("dom") != null) {
            sink.evidence(seq, "DOM", str(r.get("dom")));
        }
    }

    /**
     * VERIFY_UI of an AUTO run without a browser: the rule judges the HTTP response the action got (alerts of a short
     * script response, the business error pattern, the status) against the TC's expected kind.
     */
    private Map<String, Object> httpUiJudge() {
        Map<String, Object> obs = new LinkedHashMap<>();
        Object status = ctx.lastResponse.get("status");
        obs.put("status", status);
        obs.put("requestSent", true);
        List<String> msgs = new ArrayList<>();
        long len = ctx.lastResponse.get("bodyLength") instanceof Number n ? n.longValue() : Long.MAX_VALUE;
        if (ctx.lastResponse.get("alerts") instanceof List<?> al && len < 3000) {
            al.forEach(a -> msgs.add(String.valueOf(a))); // a short "<script>alert(..);history.back()</script>" answer
        }
        if ("FAIL".equals(ctx.actionOutcome) && status instanceof Number n && n.intValue() < 400) {
            msgs.add("업무 오류 응답(환경 오류 패턴 일치)");
        }
        obs.put("messages", msgs);
        obs.put("url", ctx.lastResponse.get("finalUrl"));
        obs.put("title", ctx.lastResponse.get("title"));
        Map<String, Object> j = UiJudge.judge(obs, nz(spec.get("expectedKind"), "REFLECTED"), env == null ? List.of() : env.errorPatterns());
        j.put("observed", obs);
        return j;
    }

    // ------------------------------------------------------------------ API

    private boolean apiStep(Map<String, Object> st, String urlRaw, String methodRaw, Map<String, Object> input) {
        if (input == null) {
            return false; // BLOCK already recorded
        }
        if ("FAIL".equals(ctx.actionOutcome) || "BLOCK".equals(ctx.actionOutcome)) {
            record(st, "SKIP", "AUTO", "앞선 동작 단계 실패로 생략", null, null, null, null, 0);
            return false;
        }
        long t0 = System.currentTimeMillis();
        Map<String, Object> decision = new LinkedHashMap<>();
        String url = urlRaw == null ? "" : urlRaw.split(",")[0].strip();
        Map<String, Object> flat = new LinkedHashMap<>(input);
        // path variables
        Matcher pv = PATH_VAR.matcher(url);
        StringBuilder sb = new StringBuilder();
        while (pv.find()) {
            Object v = ExpressionResolver.lookup(flat, pv.group(1));
            if (v == ExpressionResolver.NONE) {
                record(st, "BLOCK", "AUTO", "경로 변수 값 없음: {" + pv.group(1) + "}", null, null, null, null, 0);
                ctx.actionOutcome = "BLOCK";
                return false;
            }
            pv.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(v)));
            flat.remove(pv.group(1));
        }
        pv.appendTail(sb);
        url = sb.toString();
        Map<String, Object> schema = map(st.get("paramSchema"));
        String method = method(methodRaw, url, decision);
        String encoding = encoding(schema, method, url, decision);
        flat.entrySet().removeIf(e -> e.getValue() instanceof List<?> l && l.isEmpty());
        Map<String, Object> rule = new LinkedHashMap<>();
        rule.put("method", method);
        rule.put("encoding", encoding);
        rule.put("params", flat);
        decision.put("rule", Map.of("method", method, "encoding", encoding, "paramCount", flat.size()));
        // LLM request planning
        if (!Boolean.FALSE.equals(options.get("aiRequest")) && ai.enabled()) {
            Map<String, Object> facts = new LinkedHashMap<>();
            facts.put("tc", tcFacts());
            facts.put("step", Map.of("seq", st.get("seq"), "desc", nz(st.get("desc"), ""), "expected", nz(st.get("expected"), "")));
            facts.put("url", url);
            facts.put("ruleRequest", Map.of("method", method, "encoding", encoding, "params", Masker.maskMap(flat)));
            facts.put("paramSchema", schemaSummary(schema));
            Map<String, Object> plan = ai.planRequest(facts);
            if (plan != null) {
                Set<String> allowed = new LinkedHashSet<>(flat.keySet());
                if (schema.get("properties") instanceof Map<?, ?> pm) {
                    pm.keySet().forEach(k -> allowed.add(String.valueOf(k)));
                }
                Map<String, Object> params = new LinkedHashMap<>();
                List<String> dropped = new ArrayList<>();
                if (plan.get("params") instanceof Map<?, ?> pp) {
                    pp.forEach((k, v) -> {
                        String key = String.valueOf(k);
                        if (allowed.contains(key) && !Masker.MASK.equals(String.valueOf(v))) {
                            params.put(key, v);
                        } else if (!allowed.contains(key)) {
                            dropped.add(key);
                        }
                    });
                }
                // keep rule values the LLM left out (it may only change, not remove)
                flat.forEach(params::putIfAbsent);
                boolean methodLocked = methodRaw != null && !"ANY".equalsIgnoreCase(methodRaw.strip()) && !methodRaw.isBlank();
                String aiMethod = str(plan.get("method"));
                if (!methodLocked && aiMethod != null) {
                    method = aiMethod;
                }
                if (aiMethod != null && !"GET".equals(method) && "query".equals(plan.get("encoding"))) {
                    // query encoding only for GET
                } else if (plan.get("encoding") != null) {
                    encoding = str(plan.get("encoding"));
                }
                flat = params;
                Map<String, Object> aiRec = new LinkedHashMap<>();
                aiRec.put("method", aiMethod);
                aiRec.put("encoding", plan.get("encoding"));
                aiRec.put("reason", plan.get("reason"));
                aiRec.put("model", plan.get("_model"));
                if (!dropped.isEmpty()) {
                    aiRec.put("droppedUnknownParams", dropped);
                }
                if (methodLocked && aiMethod != null && !aiMethod.equalsIgnoreCase(methodRaw.strip())) {
                    aiRec.put("methodIgnored", "명세의 메서드 " + methodRaw + " 유지");
                }
                decision.put("ai", aiRec);
                decision.put("used", "AI");
            } else {
                decision.put("used", "RULE");
                decision.put("aiNote", ai.disabledReason() != null ? ai.disabledReason() : "AI 응답 없음 → 규칙 요청 사용");
            }
        } else {
            decision.put("used", "RULE");
        }
        Object override = options.get("methodOverride") instanceof Map<?, ?> mo ? mo.get(spec.get("tcId")) : null;
        if (override != null) {
            method = String.valueOf(override).toUpperCase(Locale.ROOT);
            decision.put("methodOverride", method);
        }
        decision.put("method", method);
        decision.put("encoding", encoding);
        ctx.input.putAll(flat);
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("method", method);
        request.put("url", http.absolute(url));
        request.put("encoding", encoding);
        request.put("params", Masker.maskMap(flat));
        try {
            Map<String, Object> login = http.ensureLogin();
            if (login != null) {
                request.put("login", login);
            }
            HttpTarget.Response r = http.send(method, http.absolute(url), encoding, flat, true);
            if (http.loginPage(r) && "FORM".equals(env.authKind())) {
                ctx.loggedIn = false; // session expired: log in once more
                http.ensureLogin();
                r = http.send(method, http.absolute(url), encoding, flat, true);
                request.put("relogin", true);
            }
            Map<String, Object> response = response(r);
            if (num(map(st.get("target")).get("repeat")) >= 2 && !http.loginPage(r)) {
                // duplicate request case: the same request once more right away; the DB verification decides
                HttpTarget.Response r2 = http.send(method, http.absolute(url), encoding, flat, true);
                Map<String, Object> second = new LinkedHashMap<>();
                second.put("status", r2.status());
                Map<String, Object> rr = response(r2);
                second.put("alerts", rr.get("alerts"));
                second.put("title", rr.get("title"));
                response.put("repeat", second);
                request.put("repeat", 2);
            }
            ctx.lastResponse.clear();
            ctx.lastResponse.putAll(response);
            String status;
            String msg;
            if (http.loginPage(r)) {
                status = "BLOCK";
                msg = "로그인 화면으로 이동 (세션 만료·권한 없음)";
            } else if (r.status() >= 500) {
                status = "FAIL";
                msg = "서버 오류 HTTP " + r.status();
            } else if (r.status() >= 400) {
                status = "FAIL";
                msg = "HTTP " + r.status();
            } else {
                String body = r.body();
                String hit = env.errorPatterns().stream().filter(p -> matches(body, p)).findFirst().orElse(null);
                status = hit == null ? "PASS" : "FAIL";
                msg = hit == null ? "HTTP " + r.status() + " 정상 응답" : "HTTP " + r.status() + " · 업무 오류 패턴 '" + hit + "' 발견";
            }
            captureResponse(st, r);
            if (!"PASS".equals(status)) {
                ctx.actionOutcome = status;
            }
            record(st, status, "AUTO", msg, request, response, decision, null, System.currentTimeMillis() - t0);
        } catch (HttpTarget.Blocked b) {
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "AUTO", b.getMessage(), request, null, decision, null, System.currentTimeMillis() - t0);
        }
        return false;
    }

    /** An API step with an expected outcome: exactly the request of the spec (no AI), judged by {@link ApiExpect}. */
    private boolean expectedCall(Map<String, Object> st) {
        Map<String, Object> in = inputOf(st);
        if (in == null) {
            return false; // BLOCK recorded inside
        }
        long t0 = System.currentTimeMillis();
        Map<String, Object> target = map(st.get("target"));
        String method = nz(target.get("method"), "GET");
        boolean anonymous = Boolean.TRUE.equals(target.get("anonymous"));
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("method", method);
        Map<String, Object> response = null;
        ApiExpect.Verdict v;
        try {
            List<String> empty = target.get("required") instanceof List<?> l
                    ? l.stream().map(String::valueOf).filter(k -> in.get(k) == null || String.valueOf(in.get(k)).isBlank()).toList() : List.of();
            if (!empty.isEmpty()) {
                throw new IllegalArgumentException("입력값이 없음: " + String.join(", ", empty) + ". 있는 자료의 값을 TC에 넣으세요");
            }
            if (anonymous && "NONE".equals(nz(env.authKind(), "NONE"))) {
                throw new IllegalArgumentException("로그인을 쓰지 않는 테스트 환경이라 미로그인 차단을 확인할 수 없음");
            }
            Map<String, Object> params = new LinkedHashMap<>(in);
            params.values().removeIf(java.util.Objects::isNull);
            request.put("params", Masker.maskMap(cutLong(params)));
            String url = http.absolute(ApiExpect.fill(nz(target.get("url"), ""), params));
            request.put("url", url);
            HttpTarget h = anonymous ? http.anonymous() : http;
            if (anonymous) {
                request.put("login", "로그인하지 않음");
            } else {
                Map<String, Object> login = h.ensureLogin();
                if (login != null) {
                    request.put("login", login);
                }
            }
            HttpTarget.Response r = h.send(method, url, "query", params, !anonymous);
            if (!anonymous && (h.loginPage(r) || r.status() == 401) && "FORM".equals(env.authKind())) {
                ctx.loggedIn = false; // session expired: log in once more
                h.ensureLogin();
                r = h.send(method, url, "query", params, true);
                request.put("relogin", true);
            }
            v = ApiExpect.judge(expected(st), r, h.loginPage(r), apiRules, env.errorPatterns());
            if ("FAIL".equals(v.status()) && r.status() == 404 && "PICK_EXISTING".equals(map(spec.get("dataPrep")).get("mode"))) {
                v = new ApiExpect.Verdict("WAIT", v.message() + ". DB에서 고른 자료가 이 계정에 보이지 않는 자료이거나 연결된 자료가 없을 수 있습니다. "
                        + "이 계정이 볼 수 있는 자료의 값으로 바꾸거나 직접 판정하세요");
            }
            response = new LinkedHashMap<>();
            response.put("status", r.status());
            if (r.location() != null) {
                response.put("location", r.location());
            }
            response.put("contentType", String.join(",", r.headers().getOrDefault("content-type", List.of())));
            int rows = ApiExpect.rows(r);
            if (r.status() < 300 && rows >= 0) {
                response.put("rowCount", rows);
            }
            response.put("bodyHead", ApiExpect.body(r, apiRules, Math.max(4, cfg.getResponseBodyMaxKb()) * 1024));
            response.put("elapsedMs", r.elapsedMs());
        } catch (HttpTarget.Blocked | IllegalArgumentException e) {
            v = new ApiExpect.Verdict("BLOCK", e.getMessage());
        }
        ctx.input.putAll(in);
        if ("WAIT".equals(v.status())) {
            Map<String, Object> g = guide(st, v.message());
            g.putAll(request);
            record(st, "WAITING_USER", "USER", v.message(), g, response, null, null, System.currentTimeMillis() - t0);
            return true;
        }
        if (!"PASS".equals(v.status())) {
            ctx.actionOutcome = v.status();
        }
        record(st, v.status(), "AUTO", v.message(), request, response, null, null, System.currentTimeMillis() - t0);
        return false;
    }

    /** A method of the target run as a JUnit test. An expected result no person has confirmed never makes a verdict. */
    private boolean unitCall(Map<String, Object> st) {
        long t0 = System.currentTimeMillis();
        int seq = num(st.get("seq"));
        Map<String, Object> target = map(st.get("target"));
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("method", target.get("classFqn") + "." + target.get("method"));
        Map<String, Object> run;
        try {
            java.nio.file.Path dir = sink.evidenceDir();
            run = unit.run(com.testmanager.analyzer.exec.unit.UnitCase.of("test", nz(spec.get("tcName"), "test"), target, map(st.get("input"))), dir);
            for (String f : List.of("GeneratedTest.java", "junit.xml", "result.json")) {
                sink.evidence(seq, "FILE", dir.resolve(f).toString());
            }
        } catch (com.testmanager.analyzer.exec.unit.UnitRunner.Unavailable | IllegalArgumentException e) {
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "AUTO", e.getMessage(), request, null, null, null, System.currentTimeMillis() - t0);
            return false;
        }
        Map<String, Object> r = run.get("cases") instanceof List<?> l && !l.isEmpty() ? map(l.get(0)) : Map.of();
        request.put("inputs", r.get("inputs"));
        request.put("emptyMocks", target.get("emptyMocks"));
        if (target.get("outside") != null) {
            request.put("outside", target.get("outside"));
        }
        request.put("runtime", "Java " + run.get("java") + ", JUnit " + run.get("junit"));
        if (run.get("notes") instanceof List<?> n && !n.isEmpty()) {
            request.put("notes", n);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        for (String k : List.of("returnType", "actual", "thrownAt", "diff", "mismatch", "elapsedMs")) {
            if (r.get(k) != null) {
                response.put(k, r.get(k));
            }
        }
        if (run.get("console") instanceof String s && !s.isBlank()) {
            response.put("console", s);
        }
        long ms = System.currentTimeMillis() - t0;
        if (r.get("diff") == null) {
            ctx.actionOutcome = "BLOCK";
            record(st, "BLOCK", "AUTO", "메서드를 호출하지 못함: " + nz(r.get("setupError"), nz(r.get("error"), "기대값이 없음")), request, response, null, null, ms);
            return false;
        }
        int bad = r.get("mismatch") instanceof List<?> l ? l.size() : 0;
        long same = ((List<?>) r.get("diff")).stream().filter(d -> "SAME".equals(map(d).get("result"))).count();
        String counts = "일치 " + same + "개, 불일치 " + bad + "개" + (bad == 0 ? "" : ": " + ((List<?>) r.get("mismatch")).stream().limit(5).map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(", ")) + (bad > 5 ? " 외 " + (bad - 5) : ""));
        if (!Boolean.TRUE.equals(target.get("confirmed"))) {
            String msg = "기대값을 담당자가 확인하지 않아 자동으로 판정하지 않음 (" + counts + "). 입력값과 결과가 맞는지 보고 판정하세요";
            Map<String, Object> g = guide(st, msg);
            g.putAll(request);
            record(st, "WAITING_USER", "USER", msg, g, response, null, null, ms);
            return true;
        }
        if (bad > 0) {
            ctx.actionOutcome = "FAIL";
        }
        record(st, bad > 0 ? "FAIL" : "PASS", "AUTO", counts, request, response, null, null, ms);
        return false;
    }

    private static Map<String, Object> cutLong(Map<String, Object> params) {
        Map<String, Object> out = new LinkedHashMap<>();
        params.forEach((k, x) -> out.put(k, x instanceof String s && s.length() > 300 ? s.substring(0, 60) + "… (" + s.length() + "자)" : x));
        return out;
    }

    private String method(String raw, String url, Map<String, Object> decision) {
        String m = raw == null ? "" : raw.strip().toUpperCase(Locale.ROOT);
        if (Set.of("GET", "POST", "PUT", "DELETE", "PATCH").contains(m)) {
            decision.put("methodReason", "명세 메서드");
            return m;
        }
        boolean writes = steps().stream().anyMatch(s -> s.get("queries") instanceof List<?> qs && qs.stream()
                .anyMatch(q -> q instanceof Map<?, ?> qm && Set.of("INSERT", "UPDATE", "DELETE", "MERGE").contains(str(qm.get("dmlType")))));
        String last = url.contains("/") ? url.substring(url.lastIndexOf('/') + 1) : url;
        if (writes || WRITE_VERB.matcher(last).find()) {
            decision.put("methodReason", "ANY → POST (" + (writes ? "DB 변경 검증 쿼리 보유" : "변경 동사 URL") + ")");
            return "POST";
        }
        decision.put("methodReason", "ANY → GET (조회성 URL)");
        return "GET";
    }

    private static String encoding(Map<String, Object> schema, String method, String url, Map<String, Object> decision) {
        Set<String> ins = new LinkedHashSet<>();
        if (schema.get("properties") instanceof Map<?, ?> pm) {
            pm.values().forEach(v -> {
                if (v instanceof Map<?, ?> p && p.get("x-in") != null) {
                    ins.add(String.valueOf(p.get("x-in")));
                }
            });
        }
        if (ins.contains("BODY")) {
            decision.put("encodingReason", "@RequestBody 파라미터");
            return "json";
        }
        if ("GET".equals(method)) {
            decision.put("encodingReason", "GET 쿼리스트링");
            return "query";
        }
        if (!ins.isEmpty()) {
            decision.put("encodingReason", "@ModelAttribute·@RequestParam → form");
            return "form";
        }
        boolean form = url.endsWith(".do") || url.contains(".do?");
        decision.put("encodingReason", form ? "파라미터 근거 없음, .do URL → form" : "파라미터 근거 없음 → json");
        return form ? "form" : "json";
    }

    private static Map<String, Object> schemaSummary(Map<String, Object> schema) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (schema.get("properties") instanceof Map<?, ?> pm) {
            int i = 0;
            for (Map.Entry<?, ?> e : pm.entrySet()) {
                if (i++ >= 80) {
                    break;
                }
                if (e.getValue() instanceof Map<?, ?> p) {
                    Map<String, Object> s = new LinkedHashMap<>();
                    for (String k : List.of("type", "format", "maxLength", "x-in", "title", "pattern", "enum")) {
                        if (p.get(k) != null) {
                            s.put(k, p.get(k));
                        }
                    }
                    out.put(String.valueOf(e.getKey()), s);
                }
            }
        }
        if (schema.get("required") != null) {
            out.put("_required", schema.get("required"));
        }
        return out;
    }

    private Map<String, Object> response(HttpTarget.Response r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", r.status());
        m.put("finalUrl", r.url());
        if (r.location() != null) {
            m.put("location", r.location());
        }
        Map<String, Object> h = new LinkedHashMap<>();
        for (String k : List.of("content-type", "content-length")) {
            if (r.headers().containsKey(k)) {
                h.put(k, String.join(",", r.headers().get(k)));
            }
        }
        m.put("headers", h);
        int max = Math.max(4, cfg.getResponseBodyMaxKb()) * 1024;
        String body = r.body() == null ? "" : r.body();
        m.put("bodyLength", body.length());
        m.put("bodyHead", Masker.text(body.length() > max ? body.substring(0, max) : body));
        List<String> alerts = new ArrayList<>();
        Matcher a = Pattern.compile("alert\\s*\\(\\s*['\"]([^'\"]{1,200})['\"]").matcher(body);
        while (a.find() && alerts.size() < 5) {
            alerts.add(a.group(1));
        }
        if (!alerts.isEmpty()) {
            m.put("alerts", alerts);
        }
        Matcher t = Pattern.compile("(?is)<title>(.{0,200}?)</title>").matcher(body);
        if (t.find()) {
            m.put("title", t.group(1).strip());
        }
        m.put("elapsedMs", r.elapsedMs());
        return m;
    }

    private static boolean matches(String body, String pattern) {
        if (body == null) {
            return false;
        }
        if (pattern.startsWith("re:")) {
            try {
                return Pattern.compile(pattern.substring(3)).matcher(body).find();
            } catch (RuntimeException e) {
                return false;
            }
        }
        return body.contains(pattern);
    }

    /** CAPTURE_JSON {"name": {"from":"response","path":"$.a.b"} | {"from":"header","name":..} | {"from":"redirect","param":..}}. */
    private void captureResponse(Map<String, Object> st, HttpTarget.Response r) {
        for (Map.Entry<String, Object> e : map(st.get("capture")).entrySet()) {
            Map<String, Object> rule = map(e.getValue());
            String from = str(rule.get("from"));
            Object v = null;
            if ("response".equals(from) || "body".equals(from)) {
                v = jsonPath(r.body(), str(rule.get("path")));
            } else if ("header".equals(from)) {
                List<String> hv = r.headers().get(nz(rule.get("name"), "").toLowerCase(Locale.ROOT));
                v = hv == null || hv.isEmpty() ? null : hv.get(0);
            } else if ("redirect".equals(from) && r.location() != null) {
                try {
                    String q = URI.create(r.location()).getRawQuery();
                    if (q != null) {
                        for (String kv : q.split("&")) {
                            String[] p = kv.split("=", 2);
                            if (p[0].equals(str(rule.get("param")))) {
                                v = p.length > 1 ? java.net.URLDecoder.decode(p[1], java.nio.charset.StandardCharsets.UTF_8) : "";
                            }
                        }
                    }
                } catch (RuntimeException ex) {
                    // no capture
                }
            }
            if (v != null) {
                ctx.capture.put(e.getKey(), v);
            }
        }
    }

    @SuppressWarnings("unchecked")
    static Object jsonPath(String body, String path) {
        if (body == null || path == null) {
            return null;
        }
        Object cur;
        try {
            String t = body.strip();
            cur = t.startsWith("[") ? JsonUtil.toList(t) : JsonUtil.toMap(t);
        } catch (RuntimeException e) {
            return null;
        }
        for (String part : path.replaceFirst("^\\$\\.?", "").split("\\.")) {
            if (part.isEmpty()) {
                continue;
            }
            Matcher m = Pattern.compile("([^\\[]*)((?:\\[\\d+])*)").matcher(part);
            if (!m.matches()) {
                return null;
            }
            if (!m.group(1).isEmpty()) {
                if (!(cur instanceof Map<?, ?> mm)) {
                    return null;
                }
                cur = ((Map<String, Object>) mm).get(m.group(1));
            }
            Matcher idx = Pattern.compile("\\[(\\d+)]").matcher(m.group(2));
            while (idx.find()) {
                if (!(cur instanceof List<?> l) || l.size() <= Integer.parseInt(idx.group(1))) {
                    return null;
                }
                cur = l.get(Integer.parseInt(idx.group(1)));
            }
        }
        return cur instanceof Map || cur instanceof List ? JsonUtil.toJson(cur) : cur;
    }

    // ------------------------------------------------------------------ DB verification

    @SuppressWarnings("unchecked")
    private void takeBaselines() {
        ctx.baselineTaken = true;
        if (db == null || "NONE".equalsIgnoreCase(String.valueOf(options.getOrDefault("baseline", cfg.getBaseline())))) {
            return;
        }
        for (Map<String, Object> st : steps()) {
            if (!"VERIFY_DB".equals(st.get("action")) || !(st.get("queries") instanceof List<?> qs)) {
                continue;
            }
            for (Object o : qs) {
                Map<String, Object> q = (Map<String, Object>) o;
                if (!"INSERT".equals(str(q.get("dmlType"))) || !"SQL".equals(nz(q.get("kind"), "SQL")) || "REJECTED".equals(q.get("guardStatus"))) {
                    continue;
                }
                try {
                    Map<String, Object> binds = binds(q);
                    ExpectedJudge.Rows rows = db.query(str(q.get("sql")), binds, cap());
                    ctx.baselines.put(st.get("seq") + ":" + q.get("querySeq"), rows.rows());
                } catch (ExpressionResolver.Unresolved | DbVerifier.DbFailure e) {
                    // baseline not possible (e.g. bind from a later capture): judged on all rows
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    // ------------------------------------------------------------------ data preparation (precondition)

    private String category() {
        Object c = map(spec.get("header")).get("testCategory");
        return c == null ? str(spec.get("category")) : String.valueOf(c);
    }

    /**
     * DATA_PREP_JSON: picks the target row (an existing one, or an already processed one) and puts its key values into
     * the input of every step, so an UPDATE / DELETE test changes a real row. No row: the TC is BLOCK (precondition).
     *
     * @return false when the TC cannot run
     */
    @SuppressWarnings("unchecked")
    private boolean prepareData() {
        Map<String, Object> dp = map(spec.get("dataPrep"));
        String mode = str(dp.get("mode"));
        if ("FIT_QUERY".equals(mode)) {
            fitData(dp);
            return true;
        }
        if (dp.isEmpty() || mode == null || "NONE".equals(mode) || dp.get("sql") == null) {
            return true;
        }
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("seq", 0);
        st.put("action", "PREP");
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("mode", mode);
        request.put("table", dp.get("table"));
        request.put("sql", dp.get("sql"));
        if (Boolean.FALSE.equals(options.get("dataPrep"))) {
            record(st, "SKIP", "AUTO", "데이터 준비 끔(실행 옵션) — 명세의 입력값 그대로 실행", request, null, null, null, 0);
            return true;
        }
        if (db == null) {
            record(st, "SKIP", "AUTO", "검증 DB가 설정되지 않아 대상 데이터를 고르지 못함 — 명세의 입력값 그대로 실행", request, null, null, null, 0);
            return true;
        }
        long t0 = System.currentTimeMillis();
        ExpectedJudge.Rows rows;
        try {
            rows = db.query(str(dp.get("sql")), Map.of(), 1);
        } catch (DbVerifier.DbFailure f) {
            record(st, "BLOCK", "AUTO", "데이터 준비 SQL 오류: " + f.getMessage(), request, null, null, null, System.currentTimeMillis() - t0);
            return false;
        }
        if (rows.rows().isEmpty()) {
            record(st, "BLOCK", "AUTO", ("PICK_PROCESSED".equals(mode) ? "이미 처리된 대상 데이터가 없음" : "처리할 대상 데이터가 없음") + " ("
                    + nz(dp.get("table"), "대상 테이블") + ") — 테스트 데이터를 먼저 등록하세요", request, null, null, null,
                    System.currentTimeMillis() - t0);
            return false;
        }
        List<String> row = rows.rows().get(0);
        Map<String, Object> applied = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : map(dp.get("map")).entrySet()) {
            int ci = rows.columns().indexOf(String.valueOf(e.getValue()).toUpperCase(Locale.ROOT));
            if (ci < 0) {
                continue;
            }
            String v = row.get(ci);
            applied.put(e.getKey(), v);
            for (Map<String, Object> s : steps()) {
                if (s.get("input") instanceof Map<?, ?> in) {
                    setPath((Map<String, Object>) in, e.getKey(), v);
                }
            }
            ctx.input.put(e.getKey(), v);
            ctx.capture.put("prep." + e.getKey(), v);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("columns", rows.columns());
        response.put("row", row.stream().map(Masker::text).toList());
        response.put("applied", Masker.maskMap(applied));
        List<String> parts = new ArrayList<>();
        applied.forEach((k, v) -> parts.add(k + "=" + Masker.text(String.valueOf(v))));
        record(st, "PASS", "AUTO", "대상 데이터 준비: " + String.join(", ", parts), request, response, null, null, System.currentTimeMillis() - t0);
        return true;
    }

    /**
     * FIT_QUERY: checks the screen's query with the TC input against the DB; moves search inputs that find nothing to
     * values the data has and, when the login user has no data at all (and the run allows it), adds a copy of another
     * user's row. Never stops the TC: without a fit it runs with its own input.
     */
    @SuppressWarnings("unchecked")
    private void fitData(Map<String, Object> dp) {
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("seq", 0);
        st.put("action", "PREP");
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("mode", "FIT_QUERY");
        request.put("sqlKey", dp.get("sqlKey"));
        request.put("binds", dp.get("binds"));
        if (Boolean.FALSE.equals(options.get("dataPrep")) || Boolean.FALSE.equals(options.get("dataFit"))) {
            record(st, "SKIP", "AUTO", "조회 데이터 맞춤 끔(실행 옵션) — 명세의 입력값 그대로 실행", request, null, null, null, 0);
            return;
        }
        if (db == null) {
            record(st, "SKIP", "AUTO", "검증 DB가 설정되지 않아 조회 데이터를 확인하지 못함 — 명세의 입력값 그대로 실행", request, null, null, null, 0);
            return;
        }
        long t0 = System.currentTimeMillis();
        Object lv = env.vars().get("loginUserId");
        String login = lv != null && !String.valueOf(lv).isBlank() ? String.valueOf(lv) : env.str("loginId", null);
        Map<String, Object> input = new LinkedHashMap<>(ctx.input);
        for (Map<String, Object> s : steps()) {
            if (s.get("input") instanceof Map<?, ?> in) {
                ((Map<String, Object>) in).forEach(input::putIfAbsent);
            }
        }
        DataFitter.Outcome o;
        boolean gen = !Boolean.FALSE.equals(options.get("dataGen"));
        try (DataSynth w = gen ? new DataSynth(env) : null) {
            o = DataFitter.fit(dp, input, login, (sql, b, cap) -> db.probe(sql, b, cap), w);
        }
        for (Map.Entry<String, Object> e : o.applied().entrySet()) {
            for (Map<String, Object> s : steps()) {
                if (s.get("input") instanceof Map<?, ?> in) {
                    setPath((Map<String, Object>) in, e.getKey(), e.getValue());
                }
            }
            ctx.input.put(e.getKey(), e.getValue());
            ctx.capture.put("prep." + e.getKey(), e.getValue());
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("applied", o.applied());
        if (!o.created().isEmpty()) {
            response.put("created", o.created()); // test data added to the system's DB (with the DELETE to take it out)
        }
        response.put("trace", o.trace());
        String status = "PASS".equals(o.status()) ? "PASS" : "SKIP"; // WARN: no data, the TC still runs (message says why)
        record(st, status, "AUTO", o.message(), request, response, null, null, System.currentTimeMillis() - t0);
    }

    /** A resumed TC re-reads its spec: the prepared key values (capture prep.*) go into the step inputs again. */
    @SuppressWarnings("unchecked")
    private void reapplyPrepared() {
        ctx.capture.forEach((k, v) -> {
            if (k.startsWith("prep.")) {
                for (Map<String, Object> s : steps()) {
                    if (s.get("input") instanceof Map<?, ?> in) {
                        setPath((Map<String, Object>) in, k.substring(5), v);
                    }
                }
            }
        });
    }

    /** Sets {@code path} (a.b.c) in a nested input map: the exact key when present, else the nested position, else top level. */
    @SuppressWarnings("unchecked")
    static void setPath(Map<String, Object> in, String path, Object v) {
        if (in.containsKey(path) || !path.contains(".")) {
            in.put(path, v);
            return;
        }
        String[] p = path.split("\\.");
        Map<String, Object> cur = in;
        for (int i = 0; i < p.length - 1; i++) {
            if (!(cur.get(p[i]) instanceof Map<?, ?> m)) {
                in.put(path, v);
                return;
            }
            cur = (Map<String, Object>) m;
        }
        cur.put(p[p.length - 1], v);
    }

    private boolean verifyDb(Map<String, Object> st) {
        List<Map<String, Object>> qs = st.get("queries") instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
        List<Map<String, Object>> sqls = qs.stream().filter(q -> "SQL".equals(nz(q.get("kind"), "SQL")) && q.get("sql") != null).toList();
        if (sqls.isEmpty()) {
            return waitUser(st, guide(st, "검증 쿼리가 없는 확인 단계 — 기대 결과를 직접 확인하세요"), null);
        }
        if (db == null) {
            return waitUser(st, guide(st, "검증 DB가 설정되지 않음(환경 DB_MODE·홈 대상 DB) — 아래 SQL을 직접 실행해 확인하세요"), null);
        }
        long t0 = System.currentTimeMillis();
        boolean anyFail = false;
        boolean anyBlock = false;
        List<String> notes = new ArrayList<>();
        int sideNotes = 0;
        for (Map<String, Object> q : sqls) {
            Map<String, Object> rec = verifyQuery(st, q);
            if ("SIDE".equals(q.get("role"))) {
                // side effect of shared code (attachment, approval, log ...): recorded for reference, never fails the TC
                rec.put("role", "SIDE");
                if ("FAIL".equals(rec.get("status"))) {
                    rec.put("status", "WARN");
                    rec.put("note", "부수 영향 불일치(참고): " + nz(rec.get("note"), nz(rec.get("error"), "")));
                    rec.put("error", rec.get("note"));
                    rec.put("errorCode", "SIDE");
                    sideNotes++;
                } else if ("BLOCK".equals(rec.get("status"))) {
                    rec.put("status", "SKIP");
                    rec.put("note", "부수 영향 검증 생략: " + nz(rec.get("error"), "판정 불가"));
                    rec.put("error", rec.get("note"));
                    rec.put("errorCode", "SIDE");
                    sideNotes++;
                }
                sink.query(num(st.get("seq")), rec);
                continue;
            }
            sink.query(num(st.get("seq")), rec);
            if ("FAIL".equals(rec.get("status"))) {
                anyFail = true;
                notes.add(nz(q.get("table"), "쿼리 " + q.get("querySeq")) + ": " + nz(rec.get("note"), "불일치"));
            } else if ("BLOCK".equals(rec.get("status"))) {
                anyBlock = true;
                notes.add(nz(q.get("table"), "쿼리 " + q.get("querySeq")) + ": " + nz(rec.get("error"), "판정 불가"));
            }
        }
        String status = anyFail ? "FAIL" : anyBlock ? "BLOCK" : "PASS";
        String side = sideNotes > 0 ? " (부수 영향 참고 " + sideNotes + "건)" : "";
        record(st, status, "AUTO", ("PASS".equals(status) ? "검증 쿼리 " + (sqls.size() - sideNotes) + "건 통과" : String.join(" / ", notes)) + side,
                null, null, null, null, System.currentTimeMillis() - t0);
        return false;
    }

    private Map<String, Object> verifyQuery(Map<String, Object> st, Map<String, Object> q) {
        Map<String, Object> rec = new LinkedHashMap<>();
        rec.put("querySeq", num(q.get("querySeq")));
        rec.put("table", q.get("table"));
        rec.put("sql", q.get("sql"));
        long t0 = System.currentTimeMillis();
        if ("REJECTED".equals(q.get("guardStatus"))) {
            rec.put("status", "BLOCK");
            rec.put("error", "SQL 안전 검사 거부(GUARD REJECTED) — 4단계에서 검증 SQL 수정 필요");
            rec.put("errorCode", "GUARD");
            return rec;
        }
        Map<String, Object> binds;
        try {
            binds = binds(q);
        } catch (ExpressionResolver.Unresolved u) {
            rec.put("status", "BLOCK");
            rec.put("error", "바인드 값 해석 실패: " + u.getMessage());
            rec.put("errorCode", "BIND");
            return rec;
        }
        rec.put("binds", Masker.maskMap(binds));
        String key = st.get("seq") + ":" + q.get("querySeq");
        List<List<String>> base = ctx.baselines.get(key);
        boolean delta = base != null;
        rec.put("baselineMode", delta ? "DELTA" : "NONE");
        if (delta) {
            rec.put("baselineRows", base.size());
        }
        int attempts = 0;
        int retry = Math.max(1, cfg.getVerifyRetry());
        ExpectedJudge.Verdict v = null;
        ExpectedJudge.Rows rows = null;
        List<List<String>> judged = null;
        while (attempts < retry) {
            attempts++;
            try {
                rows = db.query(str(q.get("sql")), binds, cap());
            } catch (DbVerifier.DbFailure f) {
                rec.put("status", f.block ? "BLOCK" : "FAIL");
                rec.put("error", (f.block ? "" : "검증 SQL 오류: ") + f.getMessage());
                rec.put("errorCode", f.code);
                rec.put("note", "검증 SQL 오류 (명세 결함 가능)");
                rec.put("attempts", attempts);
                rec.put("elapsedMs", System.currentTimeMillis() - t0);
                return rec;
            }
            judged = delta ? ExpectedJudge.delta(rows.rows(), base) : rows.rows();
            v = ExpectedJudge.judge(sentOnly(map(q.get("expected")), rec), new ExpectedJudge.Rows(rows.columns(), judged), ctx);
            if (v.pass() || v.blockReason() != null || attempts >= retry) {
                break;
            }
            try {
                Thread.sleep(Math.max(0, cfg.getVerifyIntervalMs()));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        rec.put("attempts", attempts);
        rec.put("rowCount", rows.rows().size());
        rec.put("judgedRows", judged.size());
        Map<String, Object> sample = new LinkedHashMap<>();
        sample.put("columns", rows.columns());
        sample.put("rows", judged.subList(0, Math.min(judged.size(), Math.max(1, cfg.getEvidenceRows()))).stream()
                .map(r -> r.stream().map(Masker::text).toList()).toList());
        rec.put("rows", sample);
        List<Object> items = new ArrayList<>(v.items());
        if (rec.get("notJudged") != null) {
            items.add(Map.of("target", "note", "pass", true, "note", rec.get("notJudged")));
        }
        rec.put("judge", items);
        if (v.blockReason() != null) {
            rec.put("status", "BLOCK");
            rec.put("error", v.blockReason());
        } else {
            rec.put("status", v.pass() ? "PASS" : "FAIL");
            if (!v.pass()) {
                rec.put("note", v.items().stream().filter(i -> !Boolean.TRUE.equals(i.get("pass"))).findFirst()
                        .map(i -> i.get("target") + " " + i.get("op") + " 기대 " + i.get("expected") + " / 실제 " + i.get("actual")).orElse("불일치"));
            }
        }
        ctx.capture.putAll(v.captures());
        // CAPTURE_JSON {"from":"sql","queryRef":[step, query],"column":..}
        for (Map.Entry<String, Object> e : map(st.get("capture")).entrySet()) {
            Map<String, Object> rule = map(e.getValue());
            if ("sql".equals(rule.get("from")) && rule.get("column") != null && !judged.isEmpty()) {
                int ci = rows.columns().indexOf(str(rule.get("column")).toUpperCase(Locale.ROOT));
                if (ci >= 0) {
                    ctx.capture.put(e.getKey(), judged.get(0).get(ci));
                }
            }
        }
        rec.put("elapsedMs", System.currentTimeMillis() - t0);
        return rec;
    }

    /**
     * The expected values without the columns compared with an input the screen did not send (ctx.notSent): the row
     * then holds what the screen itself had (a disabled field, a value kept in the session), not the test input.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> sentOnly(Map<String, Object> expected, Map<String, Object> rec) {
        if (ctx.notSent.isEmpty() || !(expected.get("columns") instanceof Map<?, ?> cols)) {
            return expected;
        }
        Map<String, Object> kept = new LinkedHashMap<>();
        List<String> skipped = new ArrayList<>();
        for (Map.Entry<String, Object> e : ((Map<String, Object>) cols).entrySet()) {
            String param = null;
            if (e.getValue() instanceof Map<?, ?> rule) {
                for (Object v : rule.values()) {
                    if (v instanceof Map<?, ?> src && src.get("param") != null) {
                        param = String.valueOf(src.get("param"));
                    }
                }
            }
            String last = param == null ? null : param.contains(".") ? param.substring(param.lastIndexOf('.') + 1) : param;
            if (param != null && (ctx.notSent.contains(param) || ctx.notSent.contains(last))) {
                skipped.add(e.getKey() + "(" + param + ")");
            } else {
                kept.put(e.getKey(), e.getValue());
            }
        }
        if (skipped.isEmpty()) {
            return expected;
        }
        rec.put("notJudged", "화면에서 전송되지 않은 입력값이라 비교 제외: " + String.join(", ", skipped));
        Map<String, Object> out = new LinkedHashMap<>(expected);
        out.put("columns", kept);
        return out;
    }

    private Map<String, Object> binds(Map<String, Object> q) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : map(q.get("binds")).entrySet()) {
            Object src = e.getValue();
            if (src instanceof Map<?, ?> m && Boolean.TRUE.equals(m.get("unresolved")) && m.get("param") != null
                    && ExpressionResolver.lookup(ctx.input, String.valueOf(m.get("param"))) == ExpressionResolver.NONE) {
                throw new ExpressionResolver.Unresolved("4단계에서 연결되지 않은 바인드: " + e.getKey());
            }
            Object v = ExpressionResolver.source(src, ctx);
            out.put(e.getKey(), v instanceof Map || v instanceof List ? JsonUtil.toJson(v) : v);
        }
        return out;
    }

    private int cap() {
        return env == null ? 500 : env.dbMaxRows();
    }

    // ------------------------------------------------------------------ waiting / recording

    private boolean waitUser(Map<String, Object> st, Map<String, Object> guide, Map<String, Object> suggestion) {
        record(st, "WAITING_USER", "USER", nz(guide.get("instruction"), "사람 확인 대기"), guide, null, null, suggestion, 0);
        return true;
    }

    /** What the person sees in the ASSIST panel: menu path, input table, button, expected result, SQL. */
    @SuppressWarnings("unchecked")
    private Map<String, Object> guide(Map<String, Object> st, String instruction) {
        Map<String, Object> g = new LinkedHashMap<>();
        if (instruction != null) {
            g.put("instruction", instruction);
        }
        g.put("desc", st.get("desc"));
        // menu / screen of the TC (from the OPEN_MENU step)
        for (Map<String, Object> s : steps()) {
            if ("OPEN_MENU".equals(s.get("action"))) {
                Map<String, Object> t = map(s.get("target"));
                if (t.get("menuPath") != null) {
                    g.put("menuPath", t.get("menuPath"));
                }
                break;
            }
        }
        Map<String, Object> t = map(st.get("target"));
        if (!t.isEmpty()) {
            g.put("target", t);
        }
        Map<String, Object> in = !ctx.pendingInput.isEmpty() && "UI_ACTION".equals(st.get("action")) ? ctx.pendingInput : null;
        if (in == null && st.get("input") != null) {
            try {
                Object r = ExpressionResolver.resolve(st.get("input"), ctx);
                in = r instanceof Map<?, ?> m ? InputAssembler.flatten((Map<String, Object>) m) : null;
            } catch (ExpressionResolver.Unresolved u) {
                g.put("inputError", u.getMessage());
            }
        }
        if (in == null && "UI_ACTION".equals(st.get("action"))) {
            for (Map<String, Object> s : steps()) {
                if ("UI_INPUT".equals(s.get("action")) && s.get("input") != null) {
                    try {
                        Object r = ExpressionResolver.resolve(s.get("input"), ctx);
                        in = r instanceof Map<?, ?> m ? InputAssembler.flatten((Map<String, Object>) m) : null;
                    } catch (ExpressionResolver.Unresolved u) {
                        g.put("inputError", u.getMessage());
                    }
                    if (s.get("binding") != null) {
                        g.put("binding", s.get("binding"));
                    }
                }
            }
        }
        if (in != null) {
            g.put("input", Masker.maskMap(in));
        }
        if (st.get("binding") != null) {
            g.put("binding", st.get("binding"));
        }
        if (st.get("expected") != null) {
            g.put("expected", st.get("expected"));
        }
        if (st.get("queries") instanceof List<?> qs && !qs.isEmpty()) {
            g.put("queries", qs);
        }
        return g;
    }

    private void record(Map<String, Object> st, String status, String by, String message, Map<String, Object> request,
                        Map<String, Object> response, Map<String, Object> decision, Map<String, Object> aiSuggest, long ms) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("seq", num(st.get("seq")));
        m.put("action", str(st.get("action")));
        m.put("status", status);
        m.put("executedBy", by);
        m.put("message", message);
        m.put("request", request);
        m.put("response", response);
        m.put("decision", decision);
        m.put("aiSuggest", aiSuggest);
        m.put("elapsedMs", ms);
        sink.step(m);
    }

    /** Resolved input of a step, flattened; records BLOCK and returns null on an unresolvable expression. */
    @SuppressWarnings("unchecked")
    private Map<String, Object> inputOf(Map<String, Object> st) {
        if (st.get("input") == null) {
            return new LinkedHashMap<>();
        }
        try {
            Object r = ExpressionResolver.resolve(st.get("input"), ctx);
            return r instanceof Map<?, ?> m ? new LinkedHashMap<>(InputAssembler.flatten((Map<String, Object>) m)) : new LinkedHashMap<>();
        } catch (ExpressionResolver.Unresolved u) {
            record(st, "BLOCK", "AUTO", "표현식 해석 실패: " + u.getMessage(), null, null, null, null, 0);
            if (ACTIONS.contains(str(st.get("action")))) {
                ctx.actionOutcome = "BLOCK";
            }
            return null;
        }
    }

    private Map<String, Object> tcFacts() {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String k : List.of("tcId", "name", "type", "expectedKind", "channel")) {
            if (spec.get(k) != null) {
                m.put(k, spec.get(k));
            }
        }
        return m;
    }

    // ------------------------------------------------------------------ aggregation (8.2, 8.3)

    private Outcome finish() {
        List<Map<String, Object>> rec = sink.recordedSteps();
        String expectedKind = nz(spec.get("expectedKind"), "REFLECTED");
        boolean exception = "NOT_REFLECTED".equals(expectedKind) || "ERROR_LOGGED".equals(expectedKind);
        String verdict = null;
        Integer failStep = null;
        String summary = null;
        int verifyJudged = 0;
        boolean judged = expectsApi(spec); // the step already compares the answer with what it expects
        boolean actionPass = false;
        boolean verifyBlock = false;
        for (Map<String, Object> s : rec) {
            String action = str(s.get("actionKind"));
            String status = str(s.get("status"));
            int seq = num(s.get("stepSeq"));
            boolean isAction = ACTIONS.contains(action);
            if ("SKIP".equals(status)) {
                continue;
            }
            if ("PREP".equals(action)) {
                if ("BLOCK".equals(status)) {
                    verdict = "BLOCK";
                    failStep = seq;
                    summary = "사전 조건 미충족: " + nz(s.get("message"), "");
                    break;
                }
                continue;
            }
            if (isAction) {
                if ("BLOCK".equals(status)) {
                    verdict = "BLOCK";
                    failStep = seq;
                    summary = "단계 " + seq + " " + action + " 판정 불가: " + nz(s.get("message"), "");
                    break;
                }
                // automatic HTTP outcomes are inverted for exception TCs; a person judges against the step's expected result
                // (a batch step already compares the outcome with what it expects)
                if (exception && !judged && !"BATCH_RUN".equals(action) && !"UNIT_CALL".equals(action) && ("AUTO".equals(s.get("executedBy")) || "RUNNER".equals(s.get("executedBy")))) {
                    if ("PASS".equals(status)) {
                        verdict = "FAIL";
                        failStep = seq;
                        summary = "단계 " + seq + " 예외 기대(" + expectedKind + ")인데 정상 응답: " + nz(s.get("message"), "");
                        break;
                    }
                    actionPass = true;
                } else if ("FAIL".equals(status)) {
                    if (verdict == null) {
                        verdict = "FAIL";
                        failStep = seq;
                        summary = "단계 " + seq + " " + action + " 실패: " + nz(s.get("message"), "");
                    }
                } else if ("PASS".equals(status)) {
                    actionPass = true;
                }
            } else if (!action.startsWith("VERIFY") && "BLOCK".equals(status)) {
                // a preparing step the next steps need (menu entry, screen input, data) could not run: nothing after it is judged
                verdict = "BLOCK";
                failStep = seq;
                summary = "단계 " + seq + " " + action + " 실행 불가: " + nz(s.get("message"), "");
                break;
            } else if (("OPEN_MENU".equals(action) || "UI_INPUT".equals(action)) && "PASS".equals(status)) {
                // entering the screen and typing the input prepare the action; they verify nothing
                continue;
            } else if (action.startsWith("VERIFY") || "PASS".equals(status) || "FAIL".equals(status)) {
                if ("FAIL".equals(status)) {
                    verifyJudged++;
                    if (verdict == null) {
                        verdict = "FAIL";
                        failStep = seq;
                        summary = "단계 " + seq + " " + nz(s.get("message"), "검증 실패");
                    }
                } else if ("PASS".equals(status)) {
                    verifyJudged++;
                } else if ("BLOCK".equals(status)) {
                    verifyBlock = true;
                    if (failStep == null) {
                        failStep = seq;
                        summary = "단계 " + seq + " " + nz(s.get("message"), "판정 불가");
                    }
                }
            }
        }
        if (verdict == null) {
            if (verifyBlock) {
                verdict = "BLOCK";
            } else if (verifyJudged == 0 && !actionPass) {
                verdict = "BLOCK";
                summary = "실행 가능한 검증이 없음";
            } else {
                verdict = "PASS";
                failStep = null;
                summary = "모든 검증 통과 (" + rec.stream().filter(s -> !"SKIP".equals(s.get("status"))).count() + "단계)";
            }
        }
        Map<String, Object> detail = new LinkedHashMap<>();
        Map<String, Long> counts = new LinkedHashMap<>();
        rec.forEach(s -> counts.merge(str(s.get("status")), 1L, Long::sum));
        detail.put("stepStatus", counts);
        detail.put("expectedKind", expectedKind);
        detail.put("ai", ai.info());
        Map<String, Object> analysis = null;
        if (!"PASS".equals(verdict) && ai.enabled() && !Boolean.FALSE.equals(options.get("aiAnalyze"))) {
            analysis = ai.analyzeFailure(failureFacts(verdict, summary, rec));
        }
        sink.finish(verdict, summary, failStep, ctx.publicView(), detail, analysis);
        return new Outcome(verdict, summary);
    }

    private Map<String, Object> failureFacts(String verdict, String summary, List<Map<String, Object>> rec) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("tc", tcFacts());
        f.put("verdict", verdict);
        f.put("summary", summary);
        List<Map<String, Object>> steps = new ArrayList<>();
        for (Map<String, Object> s : rec) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("seq", s.get("stepSeq"));
            m.put("action", s.get("actionKind"));
            m.put("status", s.get("status"));
            m.put("message", s.get("message"));
            if (s.get("requestJson") != null) {
                m.put("request", ExecAi.cut(str(s.get("requestJson")), 2000));
            }
            if (s.get("responseJson") != null) {
                m.put("response", ExecAi.cut(str(s.get("responseJson")), 3000));
            }
            steps.add(m);
        }
        f.put("steps", steps);
        List<Map<String, Object>> qs = new ArrayList<>();
        for (Map<String, Object> q : sink.recordedQueries()) {
            if ("PASS".equals(q.get("status"))) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("step", q.get("stepSeq"));
            m.put("table", q.get("targetTable"));
            m.put("status", q.get("status"));
            m.put("sql", ExecAi.cut(str(q.get("sqlText")), 1500));
            m.put("judge", q.get("judgeJson"));
            m.put("error", q.get("errorMsg"));
            m.put("rowCount", q.get("rowCount"));
            m.put("judgedRows", q.get("judgedRows"));
            qs.add(m);
        }
        f.put("failedQueries", qs);
        f.put("specSteps", steps().stream().map(s -> Map.of("seq", s.get("seq"), "action", nz(s.get("action"), ""), "desc", nz(s.get("desc"), ""),
                "expected", nz(s.get("expected"), ""))).toList());
        return f;
    }

    // ------------------------------------------------------------------ helpers

    @SuppressWarnings("unchecked")
    static Map<String, Object> map(Object o) {
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    static String nz(Object o, String d) {
        return o == null || String.valueOf(o).isBlank() ? d : String.valueOf(o);
    }

    static int num(Object o) {
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return o == null ? 0 : Integer.parseInt(String.valueOf(o));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
