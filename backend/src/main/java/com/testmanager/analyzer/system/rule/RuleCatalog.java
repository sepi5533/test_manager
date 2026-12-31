package com.testmanager.analyzer.system.rule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;

import tools.jackson.databind.JsonNode;

/**
 * Keys a system can set (system_info_manager 부록 A): the analyzer.* property path, group, value type, default merge
 * mode, label and the RUN stages it affects. A key that is not here cannot be stored. Server-wide values (workspace,
 * queue, gpu, batch, issue, ai, testgen, exec) are never in the catalog. MENU keys are filled from the system's menu
 * source, not from rules; they are part of the RUN snapshot.
 */
public final class RuleCatalog {

    public enum Type { TEXT, NUMBER, BOOL, LIST, MAP, MAP_LIST, JSON_LIST }

    /**
     * @param affects BACKEND (Java stages: backend and FULL RUNs), FRONTEND (screen stages: FRONTEND and FULL RUNs), BOTH, or NONE (screen helpers only, not analysis)
     * @param choices allowed values of a TEXT key, or of the entries of a MAP key (empty = free text)
     */
    public record Rule(String key, String group, Type type, String merge, String label, String affects, List<String> choices,
                       boolean editable, String example) {

        public boolean listLike() {
            return type == Type.LIST || type == Type.MAP || type == Type.MAP_LIST || type == Type.JSON_LIST;
        }

        public Map<String, Object> view() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", key);
            m.put("group", group);
            m.put("type", type.name());
            m.put("merge", merge);
            m.put("mergeSelectable", listLike());
            m.put("label", label);
            m.put("affects", affects);
            if (!choices.isEmpty()) {
                m.put("choices", choices);
            }
            m.put("editable", editable);
            if (example != null) {
                m.put("example", example);
            }
            String help = RuleHelp.of(key);
            if (help != null) {
                m.put("help", help);
            }
            return m;
        }
    }

    public static final String APPEND = "APPEND";
    public static final String REPLACE = "REPLACE";

    private static final List<Rule> RULES = new ArrayList<>();
    private static final Map<String, Rule> BY_KEY = new LinkedHashMap<>();

    static {
        add("source.exclude-dirs", "SOURCE", Type.LIST, APPEND, "제외 폴더 (이름)", "BOTH", null, "[\"localenv\"]");
        add("source.lib-dirs", "SOURCE", Type.LIST, APPEND, "SymbolSolver JAR 폴더", "BACKEND", null, null);
        add("source.include-test-sources", "SOURCE", Type.BOOL, REPLACE, "테스트 소스 포함", "BACKEND", null, null);
        add("language-level", "PARSE", Type.TEXT, REPLACE, "Java 언어 수준", "BACKEND",
                List.of("JAVA_8", "JAVA_11", "JAVA_17", "JAVA_21"), null);
        add("charset-fallback", "PARSE", Type.TEXT, REPLACE, "소스 문자셋 (자동 판별 실패 시)", "BOTH", List.of("UTF-8", "MS949", "EUC-KR"), null);
        add("entry.custom-annotations", "ENTRY", Type.LIST, APPEND, "사내 진입점 어노테이션", "BACKEND", null, "[\"BizController\"]");
        add("entry.interfaces", "ENTRY", Type.MAP, APPEND, "진입점 인터페이스 (인터페이스#메서드 → 유형)", "BACKEND",
                List.of("BATCH", "STARTUP", "EVENT", "MQ", "CUSTOM"), "{\"BatchJob#execute\": \"BATCH\"}");
        add("entry.annotation-types", "ENTRY", Type.MAP, APPEND, "진입점 어노테이션 (어노테이션 → 유형)", "BACKEND",
                List.of("BATCH", "STARTUP", "EVENT", "MQ", "CUSTOM"), "{\"NightlyJob\": \"BATCH\"}");
        add("external.calls", "ENTRY", Type.MAP, APPEND, "대외 연계 호출 (클래스 또는 클래스#메서드 → 방식)", "BACKEND",
                List.of("HTTP", "MQ_SEND", "MAIL", "EXT_IF"), "{\"EaiSender#send\": \"EXT_IF\"}");
        add("target.common-min-callers", "TARGET", Type.NUMBER, REPLACE, "공통 기능 기준: 호출 클래스 수 (이상)", "NONE", null, "3");
        add("target.active-profiles", "TARGET", Type.LIST, REPLACE, "테스트 환경의 Spring 프로필", "NONE", null, "[\"local\", \"customer-a\"]");
        add("target.external-api-paths", "TARGET", Type.LIST, REPLACE, "외부 시스템이 호출하는 API 주소 (패턴)", "NONE", null, "[\"/api/external/**\"]");
        add("target.api-success", "TARGET", Type.TEXT, REPLACE, "API 성공 판단 (응답 경로=값)", "NONE", null, "\"success=true\"");
        add("target.unit-project-dir", "TARGET", Type.TEXT, REPLACE, "JUnit 실행: 빌드한 대상 시스템 폴더", "NONE", null, "\"D:/work/target-system/backend\"");
        add("target.unit-classpath", "TARGET", Type.LIST, REPLACE, "JUnit 실행: 라이브러리 경로", "NONE", null, "[\"D:/work/target-system/lib/*\"]");
        add("target.batch-name-method", "TARGET", Type.TEXT, REPLACE, "배치 등록 이름을 돌려주는 메서드", "NONE", null, "\"executableName\"");
        add("target.batch-registry-sql", "TARGET", Type.TEXT, REPLACE, "배치 등록 목록 조회 SQL (업무 DB, 조회만)", "NONE", null,
                "\"SELECT BATCH_ID, BATCH_NM, JOB_EXECUT, USE_AT FROM TB_COSY_BATCH\"");
        add("target.batch-request", "TARGET", Type.TEXT, REPLACE, "배치 실행 요청 (메서드 주소)", "NONE", null,
                "\"POST /api/batches/execute?id={registryId}&jobDate={jobDate}\"");
        add("target.batch-success", "TARGET", Type.TEXT, REPLACE, "배치 성공 판단 (응답 경로=값)", "NONE", null, "\"data.success=true\"");
        add("target.batch-message", "TARGET", Type.TEXT, REPLACE, "배치 결과 메시지의 응답 경로", "NONE", null, "\"data.message\"");
        add("target.batch-side-tables", "TARGET", Type.LIST, REPLACE, "배치 실행 기록 테이블", "NONE", null, "[\"TB_BATCH_RESULT\"]");
        add("target.environment-check", "TARGET", Type.TEXT, REPLACE, "대상 서버 확인 (요청 => 응답에 있을 문구)", "NONE", null,
                "\"GET /api/batches/BAT_01 => BAT_01\"");
        add("target.blocked-schemas", "TARGET", Type.LIST, REPLACE, "테스트를 실행하지 않을 스키마", "NONE", null, "[\"KEEP_ONLY\"]");
        add("target.mail-mode", "TARGET", Type.TEXT, REPLACE, "테스트 환경의 메일 발송 상태", "NONE", List.of("OFF", "MOCK", "UNKNOWN"), null);
        add("target.mask-columns", "TARGET", Type.LIST, APPEND, "증적에서 가릴 열 (이름 패턴)", "NONE", null, "[\"*USER_NM*\"]");
        add("target.diff-max-rows", "TARGET", Type.NUMBER, REPLACE, "전후 비교 최대 행 수 (넘으면 건수만)", "NONE", null, "20000");
        add("flow.exclude-patterns", "FLOW", Type.LIST, APPEND, "흐름 제외 패턴 (METHOD_KEY glob)", "BACKEND", null, null);
        add("flow.max-depth", "FLOW", Type.NUMBER, REPLACE, "흐름 최대 깊이", "BACKEND", null, null);
        add("flow.max-steps-per-flow", "FLOW", Type.NUMBER, REPLACE, "흐름당 최대 단계", "BACKEND", null, null);
        add("sql.mapper-patterns", "SQL", Type.LIST, APPEND, "MyBatis Mapper XML 패턴", "BACKEND", null, null);
        add("frontend.adapters", "FRONTEND", Type.LIST, REPLACE, "화면 기술 어댑터", "FRONTEND", null, "[\"JSP\"]");
        add("frontend.common-paths", "FRONTEND", Type.LIST, APPEND, "공통 화면 경로 (glob)", "FRONTEND", null, "[\"cocm/**\"]");
        add("frontend.common-screen-min-menus", "FRONTEND", Type.NUMBER, REPLACE, "공통 화면 판단 최소 메뉴 수", "FRONTEND", null, null);
        add("frontend.common-controllers", "FRONTEND", Type.MAP, REPLACE, "공통 컨트롤러 → 기능명", "FRONTEND", null,
                "{\"FileController\": \"첨부파일\"}");
        add("frontend.context-paths", "FRONTEND", Type.LIST, APPEND, "추가 컨텍스트 경로", "FRONTEND", null, "[\"/cpms\"]");
        add("frontend.menu-open-param", "FRONTEND", Type.TEXT, REPLACE, "메뉴 화면 열기 파라미터", "NONE", null, "\"selectedMenuId\"");
        add("frontend.closure.max-depth", "FRONTEND", Type.NUMBER, REPLACE, "화면 연결 최대 깊이", "FRONTEND", null, null);
        add("frontend.closure.expand-link-menu", "FRONTEND", Type.BOOL, REPLACE, "다른 메뉴 진입 화면까지 펼침", "FRONTEND", null, null);
        add("frontend.program.scope", "FRONTEND", Type.TEXT, REPLACE, "메뉴 프로그램 범위", "FRONTEND", List.of("REACHED", "CONTROLLER_ALL"), null);
        add("frontend.program.nested-service", "FRONTEND", Type.TEXT, REPLACE, "중첩 서비스 Mapper 표시", "FRONTEND",
                List.of("MERGE", "SPLIT"), null);
        add("frontend.jsp.webapp-root", "JSP", Type.TEXT, REPLACE, "웹 루트 (WEB-INF 자동 탐지가 우선)", "FRONTEND", null, null);
        add("frontend.jsp.view-prefix", "JSP", Type.TEXT, REPLACE, "뷰 prefix", "FRONTEND", null, null);
        add("frontend.jsp.view-suffix", "JSP", Type.TEXT, REPLACE, "뷰 suffix", "FRONTEND", null, null);
        add("frontend.jsp.url-suffix", "JSP", Type.TEXT, REPLACE, "URL 확장자", "FRONTEND", null, null);
        add("frontend.jsp.context-path-exprs", "JSP", Type.LIST, APPEND, "컨텍스트 경로 표현식", "FRONTEND", null, null);
        add("frontend.jsp.library-excludes", "JSP", Type.LIST, APPEND, "라이브러리 JS 제외 패턴", "FRONTEND", null, null);
        add("frontend.jsp.layout-patterns", "JSP", Type.LIST, APPEND, "레이아웃 파일 패턴", "FRONTEND", null, null);
        add("frontend.jsp.type-suffix", "JSP", Type.MAP_LIST, REPLACE, "화면 유형(L/R/V/P) 판단 파일명 접미사", "FRONTEND", null, null);
        add("frontend.jsp.ajax-wrappers", "JSP", Type.JSON_LIST, APPEND, "Ajax·팝업 공통 래퍼", "FRONTEND", null,
                "[{\"name\": \"fn_ajax\", \"url-arg\": 0, \"data-arg\": 1, \"purpose\": \"DATA\"}]");
        add("frontend.jsp.view-conventions", "JSP", Type.JSON_LIST, APPEND, "공통 컨트롤러 뷰 이름 규칙", "BOTH", null,
                "[{\"base-class\": \"GenericController\", \"method\": \"viewMapper\", \"vars\": {\"path\": \"{classPath}\"}, "
                        + "\"ctor-args\": {\"path\": 2}, \"views\": {\"LIST\": \"tilessub{path}/{voName}List\"}}]");
        add("frontend.jsp.call-chain-max-depth", "JSP", Type.NUMBER, REPLACE, "JS 호출 추적 깊이", "FRONTEND", null, null);
        add("frontend.react.ui-components", "REACT", Type.MAP, APPEND, "UI 컴포넌트 → 요소 유형", "FRONTEND", null,
                "{\"TextField\": \"INPUT\"}");
        add("screen-group.prefixes", "SCREEN_GROUP", Type.MAP, REPLACE, "화면 구분 ID 접두어", "FRONTEND", null,
                "{\"MENU\": \"SCR\", \"COMMON\": \"COM\"}");
        add("screen-group.dev-paths", "SCREEN_GROUP", Type.LIST, APPEND, "개발용 화면 폴더", "FRONTEND", null, "[\"prototype\"]");
        add("screen-group.key-params", "SCREEN_GROUP", Type.JSON_LIST, APPEND, "상세 화면 키 파라미터 규칙", "FRONTEND", null,
                "[{\"view\": \"*View\", \"param\": \"{voKey}\"}]");
        // filled from the menu source (TB_SYS_MENU_SOURCE), not editable as rules
        menu("frontend.menu.source", Type.TEXT, "메뉴 원천");
        menu("frontend.menu.order-rule", Type.TEXT, "화면 구분 번호 순서");
        menu("frontend.menu.menu-type-labels", Type.JSON_LIST, "메뉴 유형");
        menu("frontend.menu.leaf-only", Type.BOOL, "URL 있는 말단 메뉴만");
    }

    private RuleCatalog() {
    }

    private static void add(String key, String group, Type type, String merge, String label, String affects, List<String> choices,
                            String example) {
        Rule r = new Rule(key, group, type, merge, label, affects, choices == null ? List.of() : choices, true, example);
        RULES.add(r);
        BY_KEY.put(key, r);
    }

    private static void menu(String key, Type type, String label) {
        Rule r = new Rule(key, "MENU", type, REPLACE, label, "FRONTEND", List.of(), false, null);
        RULES.add(r);
        BY_KEY.put(key, r);
    }

    public static List<Rule> all() {
        return RULES;
    }

    public static Rule get(String key) {
        return BY_KEY.get(key);
    }

    /** The rule of a key a person may store, or API-001. */
    public static Rule editable(String key) {
        Rule r = BY_KEY.get(key);
        if (r == null || !r.editable()) {
            throw new AnalyzerException(ErrorCode.API_001, "규칙 카탈로그에 없는 키입니다: " + key);
        }
        return r;
    }

    /** Checks the JSON shape of a value against the rule type; returns the message of the first problem or null. */
    public static String check(Rule r, JsonNode v) {
        if (v == null || v.isNull()) {
            return "값이 필요합니다";
        }
        switch (r.type()) {
            case TEXT -> {
                if (!v.isString() || v.asString().isBlank()) {
                    return "문자열이어야 합니다";
                }
                if (!r.choices().isEmpty() && !r.choices().contains(v.asString())) {
                    return "다음 중 하나여야 합니다: " + String.join(", ", r.choices());
                }
            }
            case NUMBER -> {
                if (!v.isIntegralNumber() || v.asInt() < 0 || v.asInt() > 100_000) {
                    return "0 이상의 정수여야 합니다";
                }
            }
            case BOOL -> {
                if (!v.isBoolean()) {
                    return "true 또는 false여야 합니다";
                }
            }
            case LIST -> {
                if (!v.isArray()) {
                    return "문자열 목록이어야 합니다";
                }
                for (JsonNode n : v) {
                    if (!n.isString() || n.asString().isBlank()) {
                        return "목록 항목은 빈 값이 아닌 문자열이어야 합니다";
                    }
                }
            }
            case MAP -> {
                if (!v.isObject()) {
                    return "키=값 객체여야 합니다";
                }
                for (Map.Entry<String, JsonNode> e : v.properties()) {
                    if (e.getKey().isBlank() || !e.getValue().isString()) {
                        return "값은 문자열이어야 합니다: " + e.getKey();
                    }
                    if (!r.choices().isEmpty() && !r.choices().contains(e.getValue().asString())) {
                        return "'" + e.getKey() + "'의 값은 다음 중 하나여야 합니다: " + String.join(", ", r.choices());
                    }
                    if ("entry.interfaces".equals(r.key()) && !e.getKey().matches("[\\w.$]+#\\w+")) {
                        return "키는 인터페이스#메서드 형식이어야 합니다: " + e.getKey();
                    }
                }
            }
            case MAP_LIST -> {
                if (!v.isObject()) {
                    return "키=목록 객체여야 합니다";
                }
                for (Map.Entry<String, JsonNode> e : v.properties()) {
                    if (!e.getValue().isArray()) {
                        return "값은 문자열 목록이어야 합니다: " + e.getKey();
                    }
                }
            }
            case JSON_LIST -> {
                if (!v.isArray()) {
                    return "객체 목록(JSON 배열)이어야 합니다";
                }
                for (JsonNode n : v) {
                    if (!n.isObject()) {
                        return "목록 항목은 JSON 객체여야 합니다";
                    }
                }
            }
            default -> {
                return null;
            }
        }
        return null;
    }
}
