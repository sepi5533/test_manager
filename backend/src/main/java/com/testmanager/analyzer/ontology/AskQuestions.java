package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The questions the AI may choose from (docs/ontology 09, 5장): each is one of the fixed queries, with the classes its target can have.
 * The AI never writes a query; what it takes for the target must stand in the question of the person.
 */
enum AskQuestions {

    CQ_01("CQ-01", "메서드나 SQL을 바꾸면 영향받는 API·화면", "메서드나 SQL(쿼리, 매퍼)을 수정·변경하면 어디에 영향이 가는지", List.of("Method", "SqlStatement"), true, "impact"),
    CQ_02("CQ-02", "컬럼을 바꾸면 영향받는 SQL·API·화면", "테이블의 컬럼을 변경·삭제하면 어디에 영향이 가는지, 컬럼을 쓰는 곳", List.of("DbColumn"), true, "impact"),
    CQ_03("CQ-03", "테이블에 쓰는 처리가 바뀌면 달라지는 조회", "테이블에 저장하는 처리나 테이블이 바뀌면 달라지는 조회 기능, 테이블을 읽는 기능", List.of("DbTable"), true, "impact"),
    CQ_04A("CQ-04", "API를 없애거나 바꾸면 영향받는 화면", "지정한 API(HTTP 메서드와 URL)를 호출하는 화면, 그 API를 삭제·변경하면 깨지는 화면", List.of("EntryPoint"), true, "impact"),
    CQ_04B("CQ-04", "이번 변경으로 끊긴 화면 호출", "특정 API를 지정하지 않고, 이번 변경 때문에 끊기거나 연결되지 않는 화면 호출", List.of(), false, "calls"),
    CQ_05("CQ-05", "영향이 있다고 판단한 이유", "지정한 API나 흐름이 왜 영향받았는지, 그 API에 영향을 준 변경과 판정 근거", List.of("EntryPoint", "TransactionFlow", "Method"), true, "retest"),
    CQ_06("CQ-06", "분석하지 못해 판단할 수 없는 구간", "분석하지 못했거나 알 수 없음·판단 불가로 남은 구간, 해석하지 못한 호출이나 SQL, 분석의 한계", List.of(), false, "gaps"),
    CQ_07("CQ-07", "다시 실행할 TC와 순서", "이미 있는 테스트 케이스 중 이번 변경으로 다시 실행할 것, 재테스트·회귀 테스트 목록과 우선순위", List.of(), false, "retest"),
    CQ_08("CQ-08", "영향받았지만 TC가 없는 흐름", "변경에 영향받았는데 테스트 케이스나 시나리오가 없는 거래·흐름·API·기능, 커버되지 않은 흐름, TC를 새로 만들어야 하는 거래", List.of(), false, "untested"),
    CQ_09("CQ-09", "TC가 없는 업무 규칙·코드값", "TC가 없는 업무 규칙, 조건문, 분기 조건, 입력값 검사 조건, 허용값, 코드값 (흐름이 아니라 규칙·조건·값)", List.of(), false, "rules"),
    CQ_10("CQ-10", "요구사항별 검증 결과", "요구사항에 관한 모든 질문: 어떤 TC로 검증했는지, 추적표, 커버리지, 충족 여부와 결과", List.of(), false, "quality"),
    CQ_11("CQ-11", "TC 실행에 필요한 데이터", "지정한 TC를 실행하기 전에 준비할 데이터, 테이블, 조건", List.of("TestCase"), true, "data"),
    CQ_12("CQ-12", "과거 결함 이력", "과거에 발생하거나 반복된 결함·버그·장애 기록", List.of(), false, "quality"),
    CQ_16("CQ-16", "필요한 설계 기법이 빠진 규칙", "경계값 분석, 동등 분할, 결정 테이블, 상태 전이 같은 테스트 설계 기법이 빠진 규칙", List.of(), false, "techniques"),
    CQ_17("CQ-17", "리스크가 높은 흐름과 이유", "리스크·위험도가 높은 거래·흐름과 이유, 위험 등급별 건수, 조심할 흐름 (TC가 있는지는 묻지 않음)", List.of(), false, "risk");

    static final String NONE = "NONE";
    /** A name of code: a table, column, method, URL or test case. */
    private static final Pattern NAME = Pattern.compile("(?:(?:GET|POST|PUT|DELETE|PATCH)\\s+)?/[A-Za-z0-9_\\-/{}*.]+|[A-Za-z_$][\\w$]*(?:[.#][A-Za-z_$][\\w$]*)*(?:\\([\\w.,<>\\[\\] ]*\\))?");
    private static final Pattern WORD = Pattern.compile("(?i)API|SQL|TC|URL|INSERT|UPDATE|DELETE|SELECT|GET|POST|PUT|PATCH|H|M|L|A|B|C|D|CPMS|newcpms");

    final String cq;
    final String title;
    final String meaning;
    final List<String> classes;
    final boolean needsTarget;
    final String tab;

    AskQuestions(String cq, String title, String meaning, List<String> classes, boolean needsTarget, String tab) {
        this.cq = cq;
        this.title = title;
        this.meaning = meaning;
        this.classes = classes;
        this.needsTarget = needsTarget;
        this.tab = tab;
    }

    static AskQuestions of(String id) {
        for (AskQuestions q : values()) {
            if (q.name().equals(id)) {
                return q;
            }
        }
        return null;
    }

    /** What would be affected is asked in one way for every kind of target, so the target found decides which question it is. */
    AskQuestions forTarget(String cls) {
        if (!List.of(CQ_01, CQ_02, CQ_03, CQ_04A).contains(this)) {
            return this;
        }
        for (AskQuestions q : List.of(CQ_01, CQ_02, CQ_03, CQ_04A)) {
            if (q.classes.contains(cls)) {
                return q;
            }
        }
        return this;
    }

    /** Classes to look for the target in: any that can be changed when the question is about a change. */
    List<String> searched() {
        return List.of(CQ_01, CQ_02, CQ_03, CQ_04A).contains(this) ? List.of("Method", "SqlStatement", "DbColumn", "DbTable", "EntryPoint") : classes;
    }

    /** The names of code in the question. */
    static List<String> names(String question) {
        List<String> l = new ArrayList<>();
        Matcher m = NAME.matcher(question);
        while (m.find()) {
            String s = m.group().replaceAll("[.]+$", "");
            if (s.length() > 1 && !WORD.matcher(s).matches() && !l.contains(s)) {
                l.add(s);
            }
        }
        return l;
    }

    /**
     * The target asked about. The words the AI took must be in the question; a column named apart from its table is put together; when the AI
     * took none, the only name of code in the question.
     */
    static String target(String question, String taken) {
        String t = taken == null ? "" : taken.strip();
        String q = question.toUpperCase(Locale.ROOT);
        if (!t.isEmpty()) {
            for (String part : t.toUpperCase(Locale.ROOT).split("\\s+|(?<=\\w)\\.(?=\\w)")) {
                if (!q.contains(part)) {
                    t = "";
                    break;
                }
            }
        }
        List<String> names = names(question);
        String table = names.stream().filter(n -> n.toUpperCase(Locale.ROOT).startsWith("TB_") && !n.contains(".")).findFirst().orElse(null);
        String column = names.stream().filter(n -> !n.equals(table) && n.matches("[A-Z][A-Z0-9]*(_[A-Z0-9]+)+")).findFirst().orElse(null);
        if (table != null && column != null) {
            return table + "." + column;
        }
        // the AI may leave out a part of a name, such as the HTTP method of an API
        for (String n : names) {
            if (!t.isEmpty() && n.toUpperCase(Locale.ROOT).contains(t.toUpperCase(Locale.ROOT))) {
                return n;
            }
        }
        return t.isEmpty() ? names.size() == 1 ? names.get(0) : null : t;
    }
}
