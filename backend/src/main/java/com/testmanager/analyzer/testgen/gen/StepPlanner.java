package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.ScreenRoutes;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;

/**
 * TC procedure (step4 7.5): only externally observable points become steps – menu, input, trigger,
 * call, and the verify points. Exception cases keep the input, the error check and the
 * not-reflected verification.
 */
public final class StepPlanner {

    private StepPlanner() {
    }

    /** Execution channel from entry type and menu mapping (7.4). */
    public static String channel(TestGenFacts f) {
        String t = f.getEntryType() == null ? "REST" : f.getEntryType();
        return switch (t) {
            case "MQ", "EVENT" -> "MQ";
            case "BATCH", "QUARTZ", "STARTUP" -> "BATCH";
            default -> !backendOnly(f) && (!f.getMenus().isEmpty() || !f.getUiCalls().isEmpty() || f.getScreenEvidence() != null)
                    ? "UI" : "API";
        };
    }

    /** No screen calls the entry: the backend API is tested directly (authority, response, DB reflection). */
    public static boolean backendOnly(TestGenFacts f) {
        String l = f.getScreenLink();
        return "DEFINED_ONLY".equals(l) || "SERVER_ONLY".equals(l) || "UNLINKED".equals(l) || "NO_SCREEN".equals(l);
    }

    /**
     * Scenario kind: SCREEN (a screen calls the entry), BACKEND (backend-only flow), or null when no frontend analysis
     * judged the entry (shown as "판정 전"; not guessed from the menu mapping).
     */
    public static String testKind(TestGenFacts f, String channel) {
        if (backendOnly(f)) {
            return "BACKEND";
        }
        return "LINKED".equals(f.getScreenLink()) ? "SCREEN" : null;
    }

    /** How the screen sends the request of a recorded screen call. */
    enum Trigger {
        /** a known button or link */
        BUTTON,
        /** the list a screen loads by itself and reloads on its search button */
        LIST,
        /** the detail a screen loads when it is opened for one record */
        DETAIL,
        /** a button the analysis did not find */
        UNKNOWN
    }

    static Trigger trigger(TestGenFacts f, TestGenFacts.UiCall call) {
        if (call.triggerLocator() != null || call.triggerText() != null
                || call.triggerCandidates() != null && !call.triggerCandidates().isEmpty()) {
            return Trigger.BUTTON;
        }
        boolean load = call.eventType() == null || "LOAD".equals(call.eventType());
        if (!ScreenRoutes.hasPathVariable(f.getUrlPath())) {
            return load || "GET".equalsIgnoreCase(call.httpMethod()) ? Trigger.LIST : Trigger.UNKNOWN;
        }
        return "LOAD".equals(call.eventType()) && ScreenRoutes.detailRoute(f.getUrlPath(), call.routes()) != null ? Trigger.DETAIL
                : Trigger.UNKNOWN;
    }

    /** True when the steps of a screen scenario end at a button nobody knows: the run stops there until a person names it. */
    static boolean unknownTrigger(TestGenFacts f) {
        return !f.getUiCalls().isEmpty() && trigger(f, f.getUiCalls().get(0)) == Trigger.UNKNOWN;
    }

    /**
     * @param input nested input parameter set of the case
     */
    public static List<Spec.Step> plan(TestGenFacts f, ParamSchema schema, QueryPlanner.Plan plan, Spec.Case c,
                                       CaseCandidateDeriver.Candidate cand, Map<String, Object> input) {
        List<Spec.Step> steps = new ArrayList<>();
        String channel = c.getExecChannel();
        boolean ok = !CaseCandidateDeriver.NOT_REFLECTED.equals(c.getExpectedKind())
                && !CaseCandidateDeriver.ERROR_LOGGED.equals(c.getExpectedKind());
        TestGenFacts.UiCall call = f.getUiCalls().isEmpty() ? null : f.getUiCalls().get(0);
        Map<String, Object> schemaJson = schema.jsonSchema();
        switch (channel) {
            case "UI" -> {
                TestGenFacts.Menu menu = f.getMenus().isEmpty() ? null : f.getMenus().get(0);
                // screen-link evidence fills in what the screen analysis did not record (no API call, no menu mapping)
                TestGenFacts.ScreenEvidence ev = call == null ? f.getScreenEvidence() : null;
                String evMenu = menu == null && f.getScreenEvidence() != null ? f.getScreenEvidence().menuPath() : null;
                Map<String, Object> target = new LinkedHashMap<>();
                if (menu != null) {
                    target.put("menuId", menu.menuId());
                    target.put("menuPath", menu.menuPath());
                    target.put("screenKey", menu.entryScreenKey());
                } else if (evMenu != null) {
                    if (f.getScreenEvidence().menuId() != null) {
                        target.put("menuId", f.getScreenEvidence().menuId());
                    }
                    target.put("menuPath", evMenu);
                }
                String menuPath = menu != null ? menu.menuPath() : evMenu;
                String open = menuPath != null ? menuPath + " 메뉴 진입" : "업무 화면 진입";
                String evScreen = ev == null ? null : ev.screenKey() != null ? ev.screenKey() : ev.screenFile();
                if (ev != null && ev.screenTitle() != null && !(ev.menuTrigger() && ev.screenFile() == null)) {
                    open += " → " + ev.screenTitle() + " 화면";
                    target.put("screenKey", evScreen);
                    target.put("screenFile", ev.screenFile());
                }
                Trigger trigger = call == null ? Trigger.BUTTON : trigger(f, call);
                String detail = call == null ? null : ScreenRoutes.detailRoute(f.getUrlPath(), call.routes());
                if (trigger == Trigger.UNKNOWN && detail != null) {
                    open += " → 상세 화면"; // the button is on the record's own screen
                    target.put("openRoute", detail);
                }
                add(steps, "OPEN_MENU", open, menu != null ? menu.entryScreenKey() : evScreen, target, null, null, null, null);
                String screen = call != null ? call.screenKey() : ev != null && evScreen != null ? evScreen
                        : menu == null ? null : menu.entryScreenKey();
                Map<String, Object> binding = call != null ? uiBinding(schema, call) : inferredBinding(schema, screen);
                if (!schema.nodes().isEmpty()) {
                    add(steps, "UI_INPUT", inputDesc(c, cand), screen, null, input, schemaJson, binding, null);
                }
                Map<String, Object> trig = new LinkedHashMap<>();
                if (ev != null) {
                    if (ev.buttonLabel() != null) {
                        trig.put("text", ev.buttonLabel());
                        trig.put("candidates", List.of("button:has-text('" + ev.buttonLabel() + "')", "a:has-text('" + ev.buttonLabel() + "')",
                                "input[value='" + ev.buttonLabel() + "']"));
                    }
                    if (ev.buttonCode() != null) {
                        trig.put("messageCode", ev.buttonCode());
                    }
                    if (ev.chain() != null) {
                        trig.put("chain", ev.chain());
                    }
                    if (ev.screenFile() != null) {
                        trig.put("evidence", ev.screenFile() + (ev.line() == null ? "" : ":" + ev.line()));
                    }
                    trig.put("source", "SCREEN_LINK");
                    if (f.getUrlPath() != null) {
                        trig.put("waitForResponse", (f.getHttpMethod() == null ? "" : f.getHttpMethod() + " ") + firstUrl(f.getUrlPath()));
                    }
                    add(steps, "UI_ACTION", evidenceAction(ev, schema.nodes().isEmpty()), screen, trig, null, null, null, null);
                    add(steps, "VERIFY_UI", ok ? "처리 결과 확인" : "오류 메시지 확인", screen, null, null, null, null,
                            ok ? "정상 처리 (결과 화면·메시지 표시)" : "오류 메시지가 표시되고 처리되지 않음");
                    break;
                }
                if (call != null) {
                    trig.put("locator", call.triggerLocator());
                    if (call.triggerCandidates() != null && !call.triggerCandidates().isEmpty()) {
                        trig.put("candidates", call.triggerCandidates());
                    }
                    if (call.triggerText() != null) {
                        trig.put("text", call.triggerText());
                    }
                    trig.put("waitForResponse", (call.httpMethod() == null ? "" : call.httpMethod() + " ") + call.urlNorm());
                } else if (f.getUrlPath() != null) {
                    trig.put("waitForResponse", (f.getHttpMethod() == null ? "" : f.getHttpMethod() + " ") + firstUrl(f.getUrlPath()));
                }
                if (trigger == Trigger.DETAIL) {
                    trig.put("openRoute", detail);
                    add(steps, "UI_ACTION", "상세 화면 열기 (" + detail + ")", screen, trig, null, null, null, null);
                    add(steps, "VERIFY_UI", ok ? "상세 화면 확인" : "오류 메시지 확인", screen, null, null, null, null,
                            ok ? "상세 내용 표시 (오류 메시지 없음)" : "오류 메시지가 표시되고 처리되지 않음");
                    break;
                }
                // a list the screen loads on entry and reloads by its search condition: the step is the search, its result the list
                boolean load = trigger == Trigger.LIST;
                if (trigger == Trigger.UNKNOWN) {
                    trig.put("unknownTrigger", true);
                }
                if (load) {
                    trig.put("text", "검색");
                    trig.put("candidates", com.testmanager.analyzer.exec.engine.TcRunner.SEARCH_BUTTONS);
                }
                String btn = load ? "'검색' 버튼 클릭 (목록 조회)"
                        : call != null && call.triggerText() != null ? "'" + call.triggerText() + "' 버튼 클릭"
                        : trigger == Trigger.UNKNOWN ? "처리 버튼 클릭 (버튼 미확인 — 버튼 지정 필요)" : "처리 버튼 클릭";
                add(steps, "UI_ACTION", btn, screen, trig, null, null, null, null);
                add(steps, "VERIFY_UI", load ? "조회 결과 확인" : ok ? "처리 결과 메시지 확인" : "오류 메시지 확인", screen, null, null, null, null,
                        load ? (ok ? "조회 결과 목록 표시 (오류 메시지 없음)" : "오류 메시지가 표시되고 조회되지 않음")
                                : ok ? "정상 처리 메시지 표시" : "오류 메시지가 표시되고 처리되지 않음");
            }
            case "MQ" -> add(steps, "MQ_SEND", ("EVENT".equals(f.getEntryType()) ? "이벤트를 발생시키는 업무 처리: " : "메시지 전송: ") + entryName(f), null, Map.of("entry", entryName(f)), input, schemaJson,
                    null, ok ? "메시지 정상 처리" : "메시지 처리 오류");
            case "BATCH" -> add(steps, "BATCH_RUN", "배치 실행: " + entryName(f), null, Map.of("job", entryName(f)), input,
                    schemaJson, null, ok ? "배치 정상 종료" : "배치 오류 종료");
            default -> {
                Map<String, Object> target = new LinkedHashMap<>();
                target.put("method", f.getHttpMethod() == null ? "POST" : f.getHttpMethod());
                target.put("url", firstUrl(f.getUrlPath()));
                add(steps, "API_CALL", (f.getHttpMethod() == null ? "" : f.getHttpMethod() + " ") + (f.getUrlPath() == null ? entryName(f) : firstUrl(f.getUrlPath())) + " 호출",
                        null, target, input, schemaJson, null, ok ? "응답 상태 2xx" : "오류 응답(4xx·5xx) 반환");
            }
        }
        // verify points
        for (QueryPlanner.Point p : plan.points()) {
            if (!c.getTargetSteps().isEmpty() && !c.getTargetSteps().contains(p.step.stepSeq())) {
                continue;
            }
            if ("EXT_IF".equals(p.kind)) {
                boolean failing = cand != null && cand.failStep() != null && cand.failStep() == p.step.stepSeq();
                if (!ok && !failing) {
                    continue; // exception: the other external calls are not reached / not the subject
                }
                Spec.Step st = add(steps, "VERIFY_EXT", p.step.label() + (failing ? " 연계 오류 상황 확인" : " 연계 확인"), null, null, null,
                        null, null, failing ? "연계 오류 시 처리 취소" : "연계 요청·응답 정상");
                link(st, p.step);
                Spec.Query q = copy(failing ? p.notReflected : p.reflected);
                if (q != null) {
                    st.getQueries().add(q);
                }
                continue;
            }
            Spec.Query src = ok ? p.reflected : p.notReflected;
            Spec.Step st = add(steps, "VERIFY_DB", p.step.label() + " 결과 확인", null, null, null, null, null,
                    src != null ? src.getExpectedResult() : "검증 쿼리 수동 작성 필요");
            link(st, p.step);
            if (src != null) {
                Spec.Query q = copy(src);
                st.getQueries().add(q);
                if (ok && q.getOrigin().get("capture") instanceof Map<?, ?> cap && !cap.isEmpty()) {
                    Map<String, Object> capture = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> e : cap.entrySet()) {
                        Map<String, Object> v = new LinkedHashMap<>();
                        v.put("from", "sql");
                        v.put("queryRef", List.of(st.getStepSeq(), 1));
                        if (e.getValue() instanceof Map<?, ?> m && m.get("column") != null) {
                            v.put("column", m.get("column"));
                        }
                        capture.put(String.valueOf(e.getKey()), v);
                    }
                    st.setCapture(capture);
                }
            }
        }
        return steps;
    }

    private static void link(Spec.Step st, TestGenFacts.Step s) {
        st.setUflowStepSeq(s.stepSeq());
        st.setOriginSeq(s.originSeq());
        st.setStepPathHash(s.stepPathHash());
        st.getOrigin().put("uflowStepSeq", s.stepSeq());
    }

    private static Spec.Step add(List<Spec.Step> steps, String kind, String desc, String screen, Map<String, Object> target,
                                 Map<String, Object> input, Map<String, Object> schema, Map<String, Object> binding, String expected) {
        Spec.Step s = new Spec.Step();
        s.setStepSeq(steps.size() + 1);
        s.setActionKind(kind);
        s.setActionDesc(desc);
        s.setScreenKey(screen);
        s.setTarget(target == null ? null : new LinkedHashMap<>(target));
        s.setInput(input);
        s.setParamSchema(schema);
        s.setUiBinding(binding);
        s.setExpectedDesc(expected);
        s.setSource("RULE");
        Map<String, Object> origin = new LinkedHashMap<>();
        origin.put("actionDesc", desc);
        if (input != null) {
            origin.put("input", JsonUtil.toMap(JsonUtil.toJson(input)));
        }
        if (expected != null) {
            origin.put("expectedDesc", expected);
        }
        s.setOrigin(origin);
        steps.add(s);
        return s;
    }

    /** Action text of a screen-link trigger: "'저장' 버튼 클릭", "목록 행 클릭", or opening the menu itself. */
    public static String evidenceAction(TestGenFacts.ScreenEvidence ev, boolean noInputs) {
        if (ev.buttonLabel() != null) {
            return "'" + ev.buttonLabel() + "' 버튼 클릭";
        }
        if (ev.element() != null) {
            return switch (ev.element()) {
                case "tr", "td" -> "목록 행 클릭";
                case "a" -> "링크 클릭";
                case "select" -> "선택값 변경";
                default -> "<" + ev.element() + "> 요소 클릭";
            };
        }
        if (ev.menuTrigger() && ev.screenFile() == null) {
            return noInputs ? "메뉴 진입 시 조회 요청" : "조회 버튼 클릭";
        }
        return "처리 버튼 클릭";
    }

    /** First of comma-separated mapping URLs (/a/list.do,/a/search.do → /a/list.do). */
    static String firstUrl(String url) {
        return url == null ? null : url.split(",")[0].strip();
    }

    private static String inputDesc(Spec.Case c, CaseCandidateDeriver.Candidate cand) {
        if (cand != null && !cand.omit().isEmpty()) {
            return "입력값 입력 (" + String.join(", ", cand.omit()) + " 비움)";
        }
        return "입력값 입력";
    }

    private static String entryName(TestGenFacts f) {
        String cls = f.getEntryClassFqn() == null ? "" : f.getEntryClassFqn().replaceAll("^.*\\.", "") + ".";
        return cls + (f.getEntryMethodName() == null ? "" : f.getEntryMethodName());
    }

    /** 8.3: schema path → screen element of the call's bindings. */
    static Map<String, Object> uiBinding(ParamSchema schema, TestGenFacts.UiCall call) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (call == null) {
            return out;
        }
        for (TestGenFacts.Binding b : call.bindings().values()) {
            if (b.elementId() == null && b.locator() == null) {
                continue;
            }
            String path = b.backendParamPath() != null && schema.byPath(b.backendParamPath()) != null ? b.backendParamPath()
                    : b.paramName() == null ? null : schema.resolve(b.paramName());
            if (path == null || out.containsKey(path)) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            if (b.elementId() != null) {
                m.put("element", "F" + b.elementId());
            }
            if (b.elementKey() != null) {
                m.put("elementKey", b.elementKey());
            }
            m.put("locator", b.locator());
            if (b.candidates() != null && !b.candidates().isEmpty()) {
                m.put("candidates", b.candidates());
            }
            if (b.inputType() != null) {
                m.put("inputType", b.inputType());
            }
            if (b.screenKey() != null) {
                m.put("screenKey", b.screenKey());
            }
            out.put(path, m);
        }
        return out;
    }

    /**
     * Screen inputs inferred from the backend parameters when no screen call was recorded: Spring binds a request
     * parameter to the field of the same name, so the form element is {@code name="<path>"} (id often the same).
     * The label comes from the DTO comment or the column comment of the SQL bind (SqlConstraints). Candidates, not
     * facts: marked {@code source: BACKEND_INFER}.
     */
    static Map<String, Object> inferredBinding(ParamSchema schema, String screenKey) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (ParamSchema.Node n : schema.nodes()) {
            String in = n.in() == null ? "" : n.in();
            if ("HEADER".equals(in) || "PATH".equals(in) || "BODY".equals(in) || "array".equals(n.type()) || "object".equals(n.type())
                    || n.path().contains("[") || "SCREEN".equals(n.source())) {
                continue;
            }
            String name = n.path();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("locator", "[name='" + name + "']");
            List<String> cands = new ArrayList<>();
            cands.add("#" + n.lastName());
            if (n.label() != null && !n.label().isBlank()) {
                m.put("label", n.label());
                cands.add("label:has-text('" + n.label() + "') + input");
            }
            m.put("candidates", cands);
            m.put("inputType", n.inputType() != null ? n.inputType() : switch (n.type()) {
                case "date" -> "date";
                case "integer", "number" -> "number";
                case "boolean" -> "checkbox";
                default -> "text";
            });
            if (screenKey != null) {
                m.put("screenKey", screenKey);
            }
            m.put("source", "BACKEND_INFER");
            out.put(n.path(), m);
        }
        return out;
    }

    /** Deep copy so that cases do not share mutable maps. */
    static Spec.Query copy(Spec.Query q) {
        if (q == null) {
            return null;
        }
        Spec.Query r = new Spec.Query();
        r.setVerifyKind(q.getVerifyKind());
        r.setTargetTable(q.getTargetTable());
        r.setVerifySql(q.getVerifySql());
        r.setBind(q.getBind() == null ? null : JsonUtil.toMap(JsonUtil.toJson(q.getBind())));
        r.setExpectedResult(q.getExpectedResult());
        r.setExpected(q.getExpected() == null ? null : JsonUtil.toMap(JsonUtil.toJson(q.getExpected())));
        r.setSqlKey(q.getSqlKey());
        r.setDmlType(q.getDmlType());
        r.setSqlSource(q.getSqlSource());
        r.setConfidence(q.getConfidence());
        r.setGuardStatus(q.getGuardStatus());
        r.setGuard(new ArrayList<>(q.getGuard() == null ? List.of() : q.getGuard()));
        r.setCheckStatus(q.getCheckStatus());
        r.setOrigin(JsonUtil.toMap(JsonUtil.toJson(q.getOrigin())));
        r.setQuerySeq(1);
        return r;
    }
}
