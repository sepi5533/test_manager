package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.testmanager.analyzer.ai.grounding.SecretMasker;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.testgen.data.PiiGuard;

/**
 * What an answer may be written from (docs/ontology 09, 4장): the result of a query as numbered facts, the conclusion and what could not be
 * told. All of it comes from the graph and the rules; the AI only gets it to put into words.
 */
record AnswerFacts(String conclusion, boolean negative, List<Fact> facts, List<Map<String, Object>> unknowns, int unknownTotal, List<String> notes, List<String> actions) {

    private static final int ITEMS = 8;
    private static final int UNKNOWNS = 5;
    private static final Map<String, String> CONF = Map.of("HIGH", "높음", "MEDIUM", "보통", "LOW", "낮음");
    /** Conclusions that say there is nothing; only after these an answer may say so. */
    private static final Set<String> NOTHING = Set.of("영향 없음 확인", "없음 확인");

    private static final String PATH = "영향이 전달된 경로 ";

    /** The facts the AI is given: a path is shown as it is, half of one says something else. */
    List<Fact> told() {
        return facts.stream().filter(f -> !f.text().startsWith(PATH)).toList();
    }

    /** key: of what the fact is about; level, confidence: as the analysis has them. */
    record Fact(String id, String text, String key, String level, String confidence, boolean candidate, String place) {
    }

    private static final class Builder {
        final List<Fact> facts = new ArrayList<>();
        final List<String> notes = new ArrayList<>();
        final List<Map<String, Object>> unknowns = new ArrayList<>();
        final List<String> actions = new ArrayList<>();
        int unknownTotal;

        void total(String text) {
            add(text, null, null);
        }

        /** m: the item, with level, confidence, candidate, file and line when it has them. */
        void add(String text, Object key, Map<String, Object> m) {
            Map<String, Object> x = m == null ? Map.of() : m;
            StringBuilder s = new StringBuilder(text);
            if (x.get("level") != null) {
                s.append(" · 영향 등급 ").append(x.get("level"));
            }
            if (CONF.containsKey(String.valueOf(x.get("confidence")))) {
                s.append(" · 신뢰도 ").append(CONF.get(String.valueOf(x.get("confidence"))));
            }
            boolean candidate = Boolean.TRUE.equals(x.get("candidate"));
            if (candidate) {
                s.append(" · 후보(확정 전)");
            }
            facts.add(new Fact("E" + (facts.size() + 1), masked(s.toString(), 320), key == null ? null : String.valueOf(key), str(x.get("level")), str(x.get("confidence")), candidate,
                    x.get("file") == null ? null : x.get("file") + (x.get("line") == null ? "" : ":" + x.get("line"))));
        }

        void unknown(List<Map<String, Object>> gaps) {
            unknownTotal = gaps.size();
            // what concerns only this target before what concerns all alike
            gaps.stream().sorted(java.util.Comparator.comparing(g -> Boolean.TRUE.equals(g.get("common")))).limit(UNKNOWNS)
                    .forEach(g -> unknowns.add(OntologyQueryService.row("type", g.get("type"), "on", g.get("on"), "reason", masked(String.valueOf(g.get("reason")), 300))));
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    static String masked(String s, int max) {
        return s == null ? null : Texts.cut(PiiGuard.mask(SecretMasker.mask(s).text()), max);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(Map<String, Object> r, String key) {
        return r.get(key) instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Map<String, Object> r, String key) {
        return r.get(key) instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static int num(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private static String joined(Object l, int max) {
        return l instanceof List<?> x ? x.stream().limit(max).map(v -> String.valueOf(v).replaceAll("^[\\s>]+", "")).collect(Collectors.joining(", ")) + (x.size() > max ? " 등" : "") : "";
    }

    /** ", label a, b"; nothing for an empty list: what was not found is not said to be absent. */
    private static String part(String label, Object l, int max) {
        String s = joined(l, max);
        return s.isEmpty() ? "" : ", " + label + " " + s;
    }

    /** "GET /a  AController.b(..)" → "GET /a" */
    private static String name(Object o) {
        String s = String.valueOf(o);
        int cut = s.indexOf("  ");
        return Texts.cut(cut > 0 ? s.substring(0, cut) : s, 160);
    }

    static AnswerFacts of(AskQuestions q, Map<String, Object> r) {
        Builder b = new Builder();
        String target = name(map(r, "target").getOrDefault("name", map(r, "target").get("key")));
        String answer = str(r.get("answer"));
        switch (q) {
            case CQ_01, CQ_02 -> {
                b.total(target + "을(를) 바꾸면 영향받는 것으로 확인된 " + (q == AskQuestions.CQ_02 ? "SQL " + list(r, "sqls").size() + "개, " : "") + "API " + list(r, "apis").size() + "개, 화면 " + list(r, "screens").size()
                        + "개, 메뉴 " + list(r, "menus").size() + "개, 시나리오·TC " + list(r, "tests").size() + "건");
                list(r, "sqls").stream().limit(3).forEach(x -> b.add("영향받는 SQL " + x.get("name") + " (" + joined(x.get("uses"), 4) + ")", x.get("key"), x));
                list(r, "apis").stream().limit(5).forEach(x -> b.add("영향받는 API " + name(x.get("name")) + (name(x.get("name")).equals(name(x.get("flow"))) || x.get("flow") == null ? "" : ", 흐름 " + name(x.get("flow"))), x.get("name"), x));
                list(r, "screens").stream().limit(3).forEach(x -> b.add("영향받는 화면 " + x.get("name") + ", API " + name(x.get("api")) + " 호출", x.get("key"), x));
                b.unknown(list(r, "gaps"));
                b.actions.add("ACT-01");
            }
            case CQ_03 -> {
                long only = list(r, "flows").stream().filter(x -> Boolean.TRUE.equals(x.get("query"))).count();
                b.total(target + " 테이블에 쓰는 SQL " + list(r, "writers").size() + "개, 바뀐 값을 읽는 기능 " + list(r, "flows").size() + "개(조회만 하는 기능 " + only + "개)");
                list(r, "writers").stream().limit(3).forEach(x -> b.add("쓰는 SQL " + x.get("name") + " (" + x.get("stmtType") + ")" + part("쓰는 컬럼", x.get("columns"), 5), x.get("key"), x));
                list(r, "flows").stream().limit(ITEMS).forEach(x -> b.add("바뀐 값을 읽는 기능 " + name(x.get("name")) + (Boolean.TRUE.equals(x.get("query")) ? " (조회)" : " (조회+변경)") + part("화면", x.get("screens"), 3), x.get("key"), x));
                b.unknown(list(r, "gaps"));
                b.actions.add("ACT-01");
            }
            case CQ_04A -> {
                b.total(target + " API를 호출하는 것으로 확인된 화면 " + list(r, "screens").size() + "개");
                list(r, "screens").stream().limit(ITEMS).forEach(x -> {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> buttons = (List<Map<String, Object>>) x.getOrDefault("buttons", List.of());
                    b.add("이 API를 호출하는 화면 " + x.get("name") + part("메뉴", x.get("menus"), 3) + part("버튼·이벤트", buttons.stream().map(u -> u.get("name")).toList(), 4), x.get("key"), x);
                });
                b.unknown(list(r, "gaps"));
            }
            case CQ_04B -> {
                long sure = list(r, "calls").stream().filter(x -> "HIGH".equals(x.get("severity"))).count();
                b.total("확인할 화면 호출 " + list(r, "calls").size() + "건, 그중 확실히 끊긴 호출 " + sure + "건");
                list(r, "calls").stream().limit(ITEMS).forEach(x -> b.add(("HIGH".equals(x.get("severity")) ? "끊김: " : "확인 필요: ") + "화면 " + x.get("screen") + " → " + x.get("call") + ", " + x.get("message"), x.get("screen"), x));
                if (Boolean.FALSE.equals(r.get("compared"))) {
                    b.notes.add("비교할 이전 화면 분석이 없습니다.");
                }
                b.actions.add("ACT-05");
            }
            case CQ_05 -> {
                for (Map<String, Object> f : list(r, "findings")) {
                    b.add(name(f.get("name")) + "이(가) 영향받았다고 판정한 이유: " + String.valueOf(f.get("reason")).split(": ")[0], f.get("name"), f);
                    b.add(PATH + Texts.cut(String.valueOf(f.get("path")), 250), null, null);
                    b.total("원인이 된 변경 " + (f.get("causeCount") == null ? list(f, "causes").size() : num(f.get("causeCount"))) + "건");
                    list(f, "causes").stream().limit(ITEMS).forEach(c -> b.add((Boolean.TRUE.equals(c.get("main")) ? "대표 원인이 된 변경 " : "원인이 된 변경 ") + c.get("name") + " (" + c.get("objType") + " " + c.get("changeType") + ")"
                            + (c.get("detail") == null ? "" : ", " + c.get("detail")), c.get("key"), c));
                    if (Boolean.FALSE.equals(f.get("causesComplete"))) {
                        b.notes.add("이 스냅샷에는 대표 원인만 저장되어 있어 나머지 원인은 보여줄 수 없습니다.");
                    }
                }
                if (list(r, "findings").isEmpty()) {
                    b.total("이 스냅샷의 영향 목록에 이 대상이 없음");
                }
                b.actions.add("ACT-05");
            }
            case CQ_06 -> {
                int onImpact = list(r, "byType").stream().mapToInt(x -> num(x.get("onImpact"))).sum();
                b.total("분석 공백 " + list(r, "byType").stream().mapToInt(x -> num(x.get("total"))).sum() + "건, 그중 이번 변경의 영향 범위 안 " + onImpact + "건");
                list(r, "byType").forEach(x -> b.add(GAP.getOrDefault(String.valueOf(x.get("type")), String.valueOf(x.get("type"))) + " " + x.get("total") + "건, 영향 범위 안 " + x.get("onImpact") + "건", null, null));
                list(r, "gaps").stream().limit(5).forEach(x -> b.add("영향 범위 안: " + x.get("name") + ", 대상 " + x.get("on") + ", " + x.get("reason"), x.get("name"), x));
                answer = b.facts.size() > 1 ? "있음" : "없음 확인";
                b.actions.add("ACT-04");
            }
            case CQ_07 -> {
                List<Map<String, Object>> l = list(r, "testCases");
                b.total("다시 실행할 TC " + l.size() + "건" + (l.isEmpty() ? "" : ". 순서 기준: " + r.get("orderBy")));
                l.stream().limit(ITEMS).forEach(x -> b.add(x.get("order") + "순위 TC " + x.get("key") + " (이름: " + x.get("name") + "), 흐름 " + x.get("flow") + ", 위험도 " + x.get("risk")
                        + (x.get("lastResult") == null ? "" : ", 최근 공식 결과 " + x.get("lastResult")) + ("DRAFT".equals(x.get("status")) ? ", 확정 전 초안" : ""), x.get("key"), x));
                answer = l.isEmpty() ? "재실행 대상 없음" : "재실행 대상 있음";
                b.actions.add("ACT-01");
            }
            case CQ_08 -> {
                List<Map<String, Object>> l = list(r, "untested");
                b.total("영향받은 흐름 " + r.get("affectedFlows") + "개, 그중 TC가 없는 흐름 " + l.size() + "개");
                l.stream().limit(ITEMS).forEach(x -> b.add("TC가 없는 흐름 " + name(x.get("flow")) + part("화면", x.get("screens"), 3), x.get("key"), x));
                answer = num(r.get("affectedFlows")) == 0 ? "영향받은 흐름 없음" : l.isEmpty() ? "없음 확인" : "있음";
                b.actions.add("ACT-03");
            }
            case CQ_09 -> {
                Map<String, Object> c = map(r, "counts");
                if (num(c.get("rules")) == 0) {
                    b.total("이 스냅샷에는 업무 규칙 분석 결과가 없어 TC가 있는지 판단할 수 없음");
                    break;
                }
                b.total("업무 규칙 " + num(c.get("rules")) + "개 중 TC가 없는 규칙 " + num(c.get("untested")) + "개");
                b.total("TC가 있는 흐름만 보면 TC가 없는 규칙 " + num(c.get("untestedInTestedFlows")) + "개");
                b.total("코드값 " + num(c.get("codeValues")) + "개 중 TC가 쓰지 않은 코드값 " + num(c.get("untestedCodeValues")) + "개");
                list(r, "rules").stream().limit(ITEMS).forEach(x -> b.add("TC가 없는 규칙 " + x.get("name") + ", 흐름 " + name(x.get("flow")), x.get("key"), x));
                if (num(c.get("listOptions")) > 0) {
                    b.notes.add("정렬·페이지만 정하는 조건 " + num(c.get("listOptions")) + "건은 뺐습니다.");
                }
                b.actions.add("ACT-03");
            }
            case CQ_10 -> {
                Map<String, Object> c = map(r, "counts");
                if (num(r.get("registered")) == 0) {
                    b.total("등록된 요구사항이 없어 검증 결과를 판단할 수 없음");
                    b.actions.add("ACT-03");
                    break;
                }
                b.total("등록된 요구사항 " + num(r.get("registered")) + "건: 모두 성공 " + num(c.get("PASSED")) + ", 실패 있음 " + num(c.get("FAILED")) + ", 실행 안 한 TC 있음 " + num(c.get("NOT_RUN")) + ", TC 없음 "
                        + num(c.get("NO_CASE")) + ", 연결 확인 필요 " + num(c.get("UNSURE")));
                list(r, "requirements").stream().limit(ITEMS).forEach(x -> b.add("요구사항 " + x.get("name") + ", 상태 " + STATE.getOrDefault(String.valueOf(x.get("state")), "") + ", TC "
                        + (x.get("testCases") instanceof List<?> t ? t.size() : 0) + "건, 실행함 " + num(x.get("executed")) + "건", x.get("key"), null));
                b.actions.add("ACT-03");
            }
            case CQ_11 -> {
                b.total(target + "에 관련된 테이블 " + list(r, "tables").size() + "개, 그중 데이터를 미리 준비할 테이블 " + list(r, "tables").stream().filter(x -> Boolean.TRUE.equals(x.get("needed"))).count() + "개");
                list(r, "tables").stream().limit(ITEMS).forEach(x -> b.add("테이블 " + x.get("name") + (Boolean.TRUE.equals(x.get("needed")) ? ", 미리 있어야 함" : "") + (Boolean.TRUE.equals(x.get("checked")) ? ", 결과 확인에 사용" : "")
                        + part("키", x.get("keys"), 4) + part("조회 조건", x.get("conditions"), 4) + part("꼭 있어야 하는 값", x.get("required"), 4), x.get("key"), null));
                // the names of the conditions only: their values are data of the target system
                list(map(r, "prep"), "values").stream().limit(4).forEach(x -> b.total("행을 고르는 조건 " + x.get("name") + ", 값의 출처 " + SOURCE.getOrDefault(String.valueOf(x.get("source")), "알 수 없음")));
                b.unknown(list(r, "gaps"));
                b.actions.add("ACT-07");
            }
            case CQ_12 -> {
                b.total("등록된 결함 " + list(r, "defects").size() + "건, 그중 두 번 이상 발생한 결함 " + num(r.get("repeated")) + "건");
                b.total("성공·실패로 판정된 공식 실행 " + num(r.get("officialRuns")) + "건");
                b.total("차단되어 판정하지 못한 실행 " + num(r.get("blockedRuns")) + "건");
                b.total("결함으로 등록하지 않은 실패 " + num(r.get("failuresWithoutDefect")) + "건");
                list(r, "defects").stream().limit(ITEMS).forEach(x -> b.add("결함 " + x.get("name") + ", 심각도 " + x.get("severity") + ", 상태 " + x.get("status") + ", 발생 " + x.get("occurrences") + "회", x.get("key"), null));
                b.actions.add("ACT-09");
            }
            case CQ_16 -> {
                map(r, "techniques").forEach((t, v) -> {
                    if (v instanceof Map<?, ?> c && !c.isEmpty()) {
                        b.total(TestTechniques.NAMES.getOrDefault(t, t) + "이(가) 필요한 규칙 중 적용된 규칙 " + num(c.get("APPLIED")) + "건, 적용되지 않은 규칙 " + (num(c.get("MISSING")) + num(c.get("WEAK")) + num(c.get("NO_TEST"))) + "건"
                                + (num(c.get("UNKNOWN")) > 0 ? ", 판단 불가 " + num(c.get("UNKNOWN")) + "건" : ""));
                    }
                });
                list(r, "rules").stream().limit(ITEMS).forEach(x -> b.add("규칙 " + x.get("name") + ", " + x.get("techniqueName") + " 필요, 상태 " + LACK.getOrDefault(String.valueOf(x.get("status")), "") + ", 흐름 " + name(x.get("flow")), x.get("key"), x));
                if (b.facts.isEmpty()) {
                    b.total("이 스냅샷의 이 범위에서 기법이 필요한 규칙을 찾지 못함");
                }
                b.notes.add("TC가 있는 흐름의 규칙만 봤습니다.");
                b.actions.add("ACT-03");
            }
            case CQ_17 -> {
                Map<String, Object> c = map(r, "counts");
                b.total("영향받은 흐름 " + num(r.get("affected")) + "개의 리스크: H " + num(c.get("H")) + "개, M " + num(c.get("M")) + "개, L " + num(c.get("L")) + "개");
                list(r, "flows").stream().limit(ITEMS).forEach(x -> b.add("영향받은 흐름 " + name(x.get("name")) + ", 리스크 " + x.get("risk") + ", 영향도 " + x.get("impact") + "(" + x.get("impactReason") + "), 발생 가능성 " + x.get("likelihood")
                        + "(" + joined(x.get("likelihoodReasons"), 4) + ")", x.get("key"), x));
                if (Boolean.FALSE.equals(r.get("assessed"))) {
                    b.notes.add("이 스냅샷은 리스크를 산정하지 않았습니다. 리스크 탭에서 산정할 수 있습니다.");
                }
                b.notes.add("발생 가능성 기준은 임시 값입니다.");
                b.actions.add("ACT-12");
            }
            default -> throw new IllegalStateException(q.name());
        }
        if (Boolean.TRUE.equals(r.get("incomplete"))) {
            b.notes.add("분석하지 못한 부분이 있어 목록보다 더 있을 수 있습니다.");
        }
        return new AnswerFacts(answer, NOTHING.contains(answer), b.facts, b.unknowns, b.unknownTotal, b.notes, b.actions);
    }

    private static final Map<String, String> SOURCE = Map.of("LOGIN", "로그인 사용자", "INPUT", "TC 입력값", "CONST", "고정값", "PICKED", "조회한 행");
    private static final Map<String, String> LACK = Map.of("NO_TEST", "TC 없음", "MISSING", "적용되지 않음", "WEAK", "경계값 부족", "UNKNOWN", "판단 불가");
    private static final Map<String, String> STATE = Map.of("PASSED", "모두 성공", "FAILED", "실패 있음", "NOT_RUN", "실행 안 한 TC 있음", "NO_CASE", "TC 없음", "UNSURE", "연결 확인 필요");
    static final Map<String, String> GAP = gapNames();

    private static Map<String, String> gapNames() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("CALL_UNRESOLVED", "대상을 알 수 없는 호출");
        m.put("SQL_DYNAMIC", "실행할 때 정해지는 SQL");
        m.put("SQL_PARSE", "소속을 알 수 없는 컬럼");
        m.put("API_UNMATCHED", "연결할 API를 못 찾은 화면 호출");
        m.put("FLOW_TRUNCATED", "단계 제한에서 잘린 흐름");
        m.put("DB_META_MISSING", "DB 딕셔너리에 없는 테이블");
        return m;
    }
}
