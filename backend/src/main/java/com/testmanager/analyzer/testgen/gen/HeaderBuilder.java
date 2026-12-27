package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.sql.DmlStructure;

/**
 * Standard header items of the test standard guide (chapter 3 scenario, chapter 4 case), generated from the flow
 * facts: requirement ID (requirement list match), business area, menu / screen path, test type, risk level with its
 * reasons, external systems, scenario precondition, verification scope (core / side tables) and the business
 * procedure. Deterministic; ORIGIN_JSON.header keeps the generated values so that a person's change survives
 * regeneration (SpecMerger.keepHeader).
 */
public final class HeaderBuilder {

    /** Test type codes (label in the UI): FUNC 기능, INTEGRATION 연계, BATCH 배치, SECURITY 보안. */
    public static final String FUNC = "FUNC";
    public static final String INTEGRATION = "INTEGRATION";
    public static final String BATCH = "BATCH";
    public static final String SECURITY = "SECURITY";

    static final Pattern AMOUNT = Pattern.compile("(?i).*(AMT|AMOUNT|BAL|BALANCE|PRICE|FEE|금액|잔액|수수료|단가).*");
    static final Pattern AUTH_STEP = Pattern.compile("(?i).*(auth|author|permission|perm|role|grant|access|권한).*");

    private HeaderBuilder() {
    }

    /** Facts summary the case derivation and the header both need. */
    public record Profile(String risk, List<String> riskReasons, List<String> extSystems, boolean authCheck, boolean amount,
                          Set<String> dmlTypes) {
    }

    public static Profile profile(TestGenFacts f, QueryPlanner.Plan plan, VerifyScope.Result scope) {
        Set<String> dml = new LinkedHashSet<>();
        boolean amount = false;
        for (QueryPlanner.Point p : plan.points()) {
            if (p.structure == null) {
                continue;
            }
            for (DmlStructure d : p.structure.statements()) {
                String t = d == p.structure ? VerifyScope.table(p) : d.table();
                if (t == null || "SIDE".equals(scope.role(t))) {
                    continue;
                }
                if (d.dmlType() != null) {
                    dml.add(d.dmlType().startsWith("INSERT") ? "INSERT" : d.dmlType());
                }
                for (var c : d.columns()) {
                    if (AMOUNT.matcher(c.column()).matches() || AMOUNT.matcher(comment(f, t, c.column())).matches()) {
                        amount = true;
                    }
                }
            }
        }
        List<String> ext = new ArrayList<>();
        for (TestGenFacts.Step s : f.getSteps()) {
            if (s.external()) {
                String name = s.className() == null ? s.label() : s.className().replaceAll("^.*\\.", "");
                if (!ext.contains(name)) {
                    ext.add(name);
                }
            }
        }
        boolean auth = f.getSteps().stream().anyMatch(s -> s.methodName() != null && s.callDepth() <= 3
                && AUTH_STEP.matcher(s.methodName()).matches() && !s.methodName().toLowerCase(Locale.ROOT).startsWith("get"));
        List<String> reasons = new ArrayList<>();
        if (dml.contains("DELETE")) {
            reasons.add("데이터 삭제");
        }
        if (amount) {
            reasons.add("금액 컬럼 변경");
        }
        if (!ext.isEmpty()) {
            reasons.add("대외 연계 " + ext.size() + "건");
        }
        String risk;
        if (!reasons.isEmpty()) {
            risk = "H";
        } else if (dml.contains("INSERT") || dml.contains("UPDATE") || dml.contains("MERGE")) {
            risk = "M";
            reasons.add("데이터 저장·변경");
        } else {
            risk = "L";
            reasons.add("조회·데이터 변경 없음");
        }
        if (auth) {
            reasons.add("권한 검사 코드 있음");
        }
        return new Profile(risk, reasons, ext, auth, amount, dml);
    }

    public static Map<String, Object> scenario(TestGenFacts f, String channel, Profile pr, VerifyScope.Result scope,
                                               List<Map<String, Object>> requirements, String scenarioName) {
        Map<String, Object> h = new LinkedHashMap<>();
        String menuPath = f.menuPath();
        TestGenFacts.ScreenEvidence ev = f.getScreenEvidence();
        if (menuPath == null && ev != null) {
            menuPath = ev.menuPath();
        }
        List<String> reqs = matchRequirements(f, requirements, scenarioName, menuId(f));
        h.put("reqId", reqs.isEmpty() ? null : String.join(", ", reqs));
        String area = menuPath == null ? null : menuPath.split("\\s*>\\s*")[0].strip();
        if (area == null && !reqs.isEmpty()) {
            area = requirements.stream().filter(r -> reqs.contains(String.valueOf(r.get("reqId")))).map(r -> r.get("bizArea"))
                    .filter(a -> a != null && !String.valueOf(a).isBlank()).map(String::valueOf).findFirst().orElse(null);
        }
        h.put("bizAreaName", area);
        h.put("menuPath", menuPath);
        h.put("screenPath", screenPath(f, channel));
        String type = "BATCH".equals(channel) ? BATCH : !pr.extSystems().isEmpty() || "MQ".equals(channel) ? INTEGRATION : FUNC;
        h.put("testType", type);
        h.put("riskLevel", pr.risk());
        h.put("riskReasons", String.join(", ", pr.riskReasons()));
        h.put("extSystems", pr.extSystems().isEmpty() ? "없음" : String.join(", ", pr.extSystems()));
        h.put("precondition", String.join("\n", precondition(f, channel, pr, scope)));
        h.put("remark", null);
        h.put("coreTables", String.join(", ", scope.core()));
        h.put("sideTables", String.join(", ", scope.side()));
        return h;
    }

    /** Scenario precondition lines: login, target data, common codes, external systems. */
    static List<String> precondition(TestGenFacts f, String channel, Profile pr, VerifyScope.Result scope) {
        List<String> l = new ArrayList<>();
        if ("UI".equals(channel) || "API".equals(channel)) {
            l.add("테스트 환경 계정으로 로그인되어 있고 해당 메뉴·기능 권한이 있어야 함");
        }
        if (pr.dmlTypes().contains("UPDATE") || pr.dmlTypes().contains("DELETE")) {
            l.add((pr.dmlTypes().contains("DELETE") ? "삭제" : "변경") + " 대상 데이터가 존재해야 함 ("
                    + (scope.core().isEmpty() ? "대상 테이블" : String.join(", ", scope.core())) + " — 실행 시 기존 행을 자동 선택)");
        }
        if (!pr.extSystems().isEmpty()) {
            l.add("연계 시스템(" + String.join(", ", pr.extSystems()) + ")이 응답 가능하거나 모의 응답이 준비되어 있어야 함");
        }
        if (l.isEmpty()) {
            l.add("없음");
        }
        return l;
    }

    static String screenPath(TestGenFacts f, String channel) {
        if (!"UI".equals(channel)) {
            return null;
        }
        if (!f.getUiCalls().isEmpty()) {
            TestGenFacts.UiCall c = f.getUiCalls().get(0);
            String screen = c.screenName() != null ? c.screenName() : c.screenKey();
            return screen + (c.triggerText() != null ? " → [" + c.triggerText() + "] 버튼" : "");
        }
        TestGenFacts.ScreenEvidence ev = f.getScreenEvidence();
        if (ev != null) {
            String screen = ev.screenName() != null ? ev.screenName() : ev.screenFile();
            String btn = ev.buttonLabel() != null ? ev.buttonLabel() : ev.buttonCode();
            return (screen == null ? "화면" : screen) + (btn != null ? " → [" + btn + "] 버튼" : "");
        }
        return null;
    }

    static String menuId(TestGenFacts f) {
        if (!f.getMenus().isEmpty()) {
            return f.getMenus().get(0).menuId();
        }
        return f.getScreenEvidence() == null ? null : f.getScreenEvidence().menuId();
    }

    /**
     * Requirement IDs whose MATCH_PATTERN parts (| separated) occur in the URL, menu ID, scenario name, entry class or
     * screen file (JSP of the screen evidence / UI call).
     */
    static List<String> matchRequirements(TestGenFacts f, List<Map<String, Object>> reqs, String name, String menuId) {
        if (reqs == null || reqs.isEmpty()) {
            return new ArrayList<>();
        }
        TestGenFacts.ScreenEvidence ev = f.getScreenEvidence();
        String screen = ev == null ? null : ev.screenFile();
        String ui = f.getUiCalls().isEmpty() ? null : f.getUiCalls().get(0).screenKey();
        return matchRequirements(String.join("\n", nz(f.getUrlPath()), nz(menuId), nz(name), nz(f.getEntryClassFqn()), nz(f.menuPath()),
                nz(screen == null ? null : "/" + screen), nz(ui)), reqs);
    }

    /** Requirement IDs whose MATCH_PATTERN parts occur in the text (case ignored, parts shorter than 2 skipped). */
    public static List<String> matchRequirements(String text, List<Map<String, Object>> reqs) {
        List<String> out = new ArrayList<>();
        if (reqs == null || reqs.isEmpty() || text == null) {
            return out;
        }
        String hay = text.toLowerCase(Locale.ROOT);
        for (Map<String, Object> r : reqs) {
            Object pat = r.get("matchPattern");
            if (pat == null || String.valueOf(pat).isBlank()) {
                continue;
            }
            for (String part : String.valueOf(pat).split("\\|")) {
                String p = part.strip().toLowerCase(Locale.ROOT);
                if (p.length() >= 2 && hay.contains(p)) {
                    out.add(String.valueOf(r.get("reqId")));
                    break;
                }
            }
        }
        return out;
    }

    /** TC header: inherited requirement / external systems, the test category from the TC key. */
    public static Map<String, Object> caseHeader(Spec.Case c, Map<String, Object> scenarioHeader) {
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("reqId", scenarioHeader.get("reqId"));
        h.put("testCategory", category(c.getTcKey(), c.getTcType()));
        h.put("extSystems", scenarioHeader.get("extSystems"));
        return h;
    }

    /**
     * Category codes: NORMAL 정상, BRANCH 업무 분기, INPUT_ERROR 입력 오류, BOUNDARY 경계값, PROCESS_ERROR 처리 오류,
     * EXT_FAIL 연계 장애, NOT_FOUND 대상 없음, ALREADY_DONE 이미 처리된 대상, DUPLICATE 중복 요청, AUTH 권한.
     */
    public static String category(String tcKey, String type) {
        if (tcKey == null) {
            return "NORMAL";
        }
        if (tcKey.startsWith("X:")) {
            String kind = tcKey.substring(tcKey.lastIndexOf(':') + 1);
            return switch (kind) {
                case "EXT_FAIL" -> "EXT_FAIL";
                case "NOT_FOUND", "ALREADY_DONE", "DUPLICATE", "AUTH" -> kind;
                default -> "PROCESS_ERROR";
            };
        }
        if (tcKey.startsWith("A:")) {
            return "BRANCH";
        }
        if (tcKey.startsWith("E:")) {
            return "INPUT_ERROR";
        }
        if (tcKey.startsWith("B:")) {
            return "BOUNDARY";
        }
        return "U".equals(tcKey.substring(0, 1)) ? (type == null ? "NORMAL" : type) : "NORMAL";
    }

    /** Priority from the case type and the scenario risk (guide: priority follows the risk). */
    public static String priority(String type, String risk) {
        boolean main = CaseCandidateDeriver.NORMAL.equals(type) || CaseCandidateDeriver.ALTERNATE.equals(type);
        boolean exc = CaseCandidateDeriver.EXCEPTION.equals(type);
        return switch (risk == null ? "M" : risk) {
            case "H" -> main || exc ? "H" : "M";
            case "L" -> main ? "M" : "L";
            default -> main ? "H" : exc ? "M" : "L";
        };
    }

    /** Case cap by risk (H × riskHigh, L × riskLow), 1..20. */
    public static int maxCases(int base, String risk, double high, double low) {
        double f = "H".equals(risk) ? high : "L".equals(risk) ? low : 1.0;
        return Math.max(1, Math.min(20, (int) Math.round(base * f)));
    }

    /** Business procedure of the scenario (what a tester does), from the normal case's steps. */
    public static List<String> businessSteps(Spec.Case normal, VerifyScope.Result scope) {
        List<String> l = new ArrayList<>();
        if (normal == null) {
            return l;
        }
        int n = 1;
        boolean dbDone = false;
        for (Spec.Step s : normal.getSteps()) {
            String a = s.getActionKind();
            String line = switch (a) {
                case "OPEN_MENU" -> s.getActionDesc();
                case "UI_INPUT" -> "입력값 입력 (" + (s.getInput() == null ? 0 : s.getInput().size()) + "개 항목)";
                case "UI_ACTION", "API_CALL", "MQ_SEND", "BATCH_RUN", "VERIFY_UI", "VERIFY_EXT" -> s.getActionDesc();
                case "VERIFY_DB" -> dbDone ? null : "DB 반영 확인: " + (scope.core().isEmpty() ? "대상 테이블" : String.join(", ", scope.core()))
                        + (scope.side().isEmpty() ? "" : " (부수 영향 참고: " + String.join(", ", scope.side()) + ")");
                default -> s.getActionDesc();
            };
            if ("VERIFY_DB".equals(a)) {
                dbDone = true;
            }
            if (line != null && !line.isBlank()) {
                l.add(n++ + ". " + line);
            }
        }
        return l;
    }

    private static String comment(TestGenFacts f, String table, String column) {
        for (TestGenFacts.ColumnMeta c : f.getColumnMeta().getOrDefault(VerifyScope.norm(table), List.of())) {
            if (c.column().equalsIgnoreCase(column)) {
                return c.comments() == null ? "" : c.comments();
            }
        }
        return "";
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
