package com.testmanager.analyzer.exec.engine;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.testmanager.analyzer.ai.llm.GpuLease;
import com.testmanager.analyzer.ai.llm.LlmCaller;
import com.testmanager.analyzer.ai.llm.LlmClient;
import com.testmanager.analyzer.ai.llm.LlmClients;
import com.testmanager.analyzer.ai.llm.LlmException;
import com.testmanager.analyzer.ai.llm.LlmRequest;
import com.testmanager.analyzer.ai.llm.LlmResponse;
import com.testmanager.analyzer.ai.validate.SchemaValidator;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * The LLM (Test Manager AI setting: LM Studio / Ollama / vLLM, or Claude) in step 5. Three roles, none
 * of which decides PASS/FAIL by itself:
 * <ol>
 * <li>{@link #planRequest} — turns a TC step (description, URL, input, parameter schema) into a concrete
 * HTTP request: method, encoding, parameter values;</li>
 * <li>{@link #suggestVerdict} — for steps whose expectation is only a sentence (VERIFY_UI, VERIFY_EXT),
 * proposes PASS/FAIL from the observed response; a person confirms;</li>
 * <li>{@link #analyzeFailure} — cause, category and a defect draft for a FAIL / BLOCK result.</li>
 * </ol>
 * Never throws: an unavailable or failing LLM returns null and the caller keeps the rule result.
 */
public class ExecAi {

    private static final Logger log = LoggerFactory.getLogger(ExecAi.class);

    private final LlmCaller caller;
    private final String model;
    private final int numCtx;
    private final AnalyzerProperties.Exec cfg;
    private final long seed;
    private final String engine;
    private String disabledReason;
    private int calls;
    private int failures;

    private ExecAi(LlmCaller caller, String model, int numCtx, AnalyzerProperties.Exec cfg, long seed, String engine, String disabled) {
        this.caller = caller;
        this.model = model;
        this.numCtx = numCtx;
        this.cfg = cfg;
        this.seed = seed;
        this.engine = engine;
        this.disabledReason = disabled;
    }

    /** @param mode run option ai: ON / OFF / AUTO (AUTO follows analyzer.ai.enabled) */
    public static ExecAi create(AnalyzerProperties props, GpuLease lease, String mode) {
        AnalyzerProperties.Exec cfg = props.getExec();
        if ("OFF".equalsIgnoreCase(mode)) {
            return new ExecAi(null, null, 0, cfg, 0, null, "AI 끔 (실행 옵션)");
        }
        if (!"ON".equalsIgnoreCase(mode) && !props.getAi().isEnabled()) {
            return new ExecAi(null, null, 0, cfg, 0, null, "AI 꺼짐 (analyzer.ai.enabled=false)");
        }
        AnalyzerProperties.Ai a = props.getTestgen().usesClaude() ? props.getAi().forClaude() : props.getAi();
        try {
            AnalyzerProperties.Profile p = a.profile(cfg.getAiProfile());
            LlmClient client = LlmClients.create(a);
            LlmCaller caller = new LlmCaller(client, a.getRetry().getMaxAttempts(), a.getRetry().getInitialBackoffMillis(),
                    a.getCircuitOpenAfter(), lease);
            return new ExecAi(caller, p.getModel(), p.getNumCtx(), cfg, a.getSeed(), client.engine(), null);
        } catch (RuntimeException e) {
            return new ExecAi(null, null, 0, cfg, 0, null, "AI 사용 불가: " + e.getMessage());
        }
    }

    public boolean enabled() {
        return caller != null && !caller.isOpen() && disabledReason == null;
    }

    public String disabledReason() {
        return disabledReason != null ? disabledReason : caller != null && caller.isOpen() ? "AI 연속 실패로 차단" : null;
    }

    public Map<String, Object> info() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", enabled());
        m.put("engine", engine);
        m.put("model", model);
        m.put("calls", calls);
        m.put("failures", failures);
        if (disabledReason() != null) {
            m.put("reason", disabledReason());
        }
        return m;
    }

    // ------------------------------------------------------------------ 1. request planning

    private static final String PLAN_SYSTEM = """
            너는 웹 애플리케이션 API 테스트 실행기의 요청 구성 보조다.
            테스트 케이스 단계 정보(설명, 호출 URL, 규칙이 만든 요청, 파라미터 스키마, 입력값)를 보고
            대상 서버(Spring MVC, JSP 화면의 form 제출 또는 @RequestBody JSON)에 실제로 보낼 HTTP 요청을 정한다.
            규칙:
            - URL은 바꾸지 않는다. 경로 변수 {x}는 params의 같은 이름 값으로 채워진다.
            - method: GET/POST/PUT/DELETE/PATCH 중 하나. 등록·수정·삭제·저장은 POST, 조회·목록·화면 열기는 GET이 보통이다.
            - encoding: form(application/x-www-form-urlencoded, @ModelAttribute·@RequestParam), json(@RequestBody), query(GET 쿼리스트링).
            - params: 평탄화된 이름(a.b, list[0].name) → 문자열 값. 규칙 요청의 값을 기본으로 쓰고, 비어 있거나 형식이 틀린 필수 값만 고친다.
              없는 이름을 지어내지 말고 스키마나 규칙 요청에 있는 이름만 쓴다. 비밀번호·실데이터(주민번호 등)는 넣지 않는다.
            - 테스트 기대 종류가 NOT_REFLECTED(예외) 이면 일부러 잘못된 값이 들어 있을 수 있으니 그런 값은 고치지 않는다.
            - reason에 결정 근거를 한국어 한두 문장으로 쓴다.
            JSON만 출력한다.""";

    private static final Map<String, Object> PLAN_SCHEMA = schema(Map.of(
            "method", Map.of("type", "string", "enum", List.of("GET", "POST", "PUT", "DELETE", "PATCH")),
            "encoding", Map.of("type", "string", "enum", List.of("form", "json", "query")),
            "params", Map.of("type", "object", "additionalProperties", Map.of("type", "string")),
            "reason", Map.of("type", "string")), List.of("method", "encoding", "params", "reason"));

    public Map<String, Object> planRequest(Map<String, Object> facts) {
        return call("plan", PLAN_SYSTEM, facts, PLAN_SCHEMA, 0.1);
    }

    // ------------------------------------------------------------------ 2. verdict suggestion

    private static final String VERDICT_SYSTEM = """
            너는 테스트 실행 결과 판정 보조다. 기대 결과가 문장으로만 적힌 단계(화면 확인, 대외 연계 확인 등)에 대해
            실제로 관찰된 HTTP 응답(상태 코드, 이동한 주소, 본문 앞부분, 경고창 문구 후보)을 보고 기대 결과를 만족하는지 판단한다.
            - verdict: PASS(만족), FAIL(어긋남), UNKNOWN(관찰 자료로 판단 불가).
            - confidence: HIGH / MEDIUM / LOW. 근거가 직접 보이지 않으면 LOW 또는 UNKNOWN.
            - reason: 판단 근거가 된 문구나 상태를 인용해 한국어 두 문장 이내로.
            너의 판단은 제안이며 사람이 확정한다. 추측으로 PASS를 주지 말 것. JSON만 출력한다.""";

    private static final Map<String, Object> VERDICT_SCHEMA = schema(Map.of(
            "verdict", Map.of("type", "string", "enum", List.of("PASS", "FAIL", "UNKNOWN")),
            "confidence", Map.of("type", "string", "enum", List.of("HIGH", "MEDIUM", "LOW")),
            "reason", Map.of("type", "string")), List.of("verdict", "confidence", "reason"));

    public Map<String, Object> suggestVerdict(Map<String, Object> facts) {
        return call("verdict", VERDICT_SYSTEM, facts, VERDICT_SCHEMA, 0.0);
    }

    // ------------------------------------------------------------------ 3. failure analysis

    private static final String ANALYZE_SYSTEM = """
            너는 테스트 실패 분석가다. 실패(FAIL) 또는 판정 불가(BLOCK)로 끝난 테스트 케이스의 단계별 실행 기록
            (HTTP 요청·응답 요약, 검증 SQL 판정표: 연산자·기대·실제)을 보고 원인을 분석한다.
            - category: APP(대상 프로그램 결함), SPEC(테스트 명세·검증 SQL·입력값 오류), ENV(환경·서버·권한·로그인 문제), DATA(테스트 데이터 문제).
            - cause: 가장 그럴듯한 원인을 근거와 함께 한국어 3문장 이내.
            - summary: 한 줄 요약.
            - severity: CRITICAL(5xx·데이터 손상) / MAJOR(정상 업무 실패) / MINOR(예외·경계 처리) / TRIVIAL.
            - defectTitle: 결함 제목 (60자 이내).
            - defectDesc: 결함 내용 초안 (현상, 재현 절차, 기대·실제 비교). 기록에 없는 사실은 쓰지 않는다.
            - nextAction: 담당자가 다음에 확인할 일 1~3개.
            JSON만 출력한다.""";

    private static final Map<String, Object> ANALYZE_SCHEMA = schema(Map.of(
            "category", Map.of("type", "string", "enum", List.of("APP", "SPEC", "ENV", "DATA")),
            "cause", Map.of("type", "string"),
            "summary", Map.of("type", "string"),
            "severity", Map.of("type", "string", "enum", List.of("CRITICAL", "MAJOR", "MINOR", "TRIVIAL")),
            "defectTitle", Map.of("type", "string"),
            "defectDesc", Map.of("type", "string"),
            "nextAction", Map.of("type", "array", "items", Map.of("type", "string"))),
            List.of("category", "cause", "summary", "severity", "defectTitle", "defectDesc", "nextAction"));

    public Map<String, Object> analyzeFailure(Map<String, Object> facts) {
        return call("analyze", ANALYZE_SYSTEM, facts, ANALYZE_SCHEMA, 0.1);
    }

    // ------------------------------------------------------------------ call

    private Map<String, Object> call(String role, String system, Map<String, Object> facts, Map<String, Object> schema, double temp) {
        if (!enabled()) {
            return null;
        }
        calls++;
        List<LlmRequest.Message> messages = new ArrayList<>();
        messages.add(LlmRequest.Message.system(system));
        messages.add(LlmRequest.Message.user(cut(JsonUtil.toJson(facts), 24000)));
        LlmRequest req = new LlmRequest(model, messages, schema, "exec_" + role, temp, seed, numCtx, cfg.getAiMaxTokens(),
                Duration.ofSeconds(cfg.getAiTimeoutSeconds()));
        for (int round = 0; round < 2; round++) {
            LlmResponse res;
            try {
                res = caller.call(req, (attempt, response, error, latency) -> {
                });
            } catch (LlmException e) {
                failures++;
                log.info("exec AI {} failed: {}", role, e.getMessage());
                return null;
            }
            Map<String, Object> a = res.truncated() ? null : parse(res.content());
            List<String> problems = new ArrayList<>();
            if (a == null) {
                problems.add(res.truncated() ? "출력 토큰 한도에서 잘림" : "JSON 파싱 실패");
            } else {
                SchemaValidator.validate(a, schema).forEach(err -> problems.add(err.toString()));
            }
            if (problems.isEmpty()) {
                a.put("_model", model);
                a.put("_latencyMs", res.latencyMs());
                return a;
            }
            messages.add(LlmRequest.Message.assistant(res.content() == null ? "" : cut(res.content(), 4000)));
            messages.add(LlmRequest.Message.user("응답이 규칙을 어겼다: " + String.join("; ", problems) + ". 규칙을 지킨 JSON만 다시 출력하라."));
            req = req.withMessages(List.copyOf(messages), 0.0);
        }
        failures++;
        return null;
    }

    private static Map<String, Object> parse(String s) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        int a = t.indexOf('{');
        int b = t.lastIndexOf('}');
        if (a < 0 || b <= a) {
            return null;
        }
        try {
            Map<String, Object> m = JsonUtil.toMap(t.substring(a, b + 1));
            return m == null || m.isEmpty() ? null : new LinkedHashMap<>(m);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Map<String, Object> schema(Map<String, Object> props, List<String> required) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("type", "object");
        s.put("properties", new LinkedHashMap<>(props));
        s.put("required", required);
        s.put("additionalProperties", false);
        return s;
    }

    static String cut(String s, int n) {
        return s == null || s.length() <= n ? s : s.substring(0, n) + "…";
    }
}
