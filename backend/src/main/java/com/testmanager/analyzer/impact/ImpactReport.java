package com.testmanager.analyzer.impact;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Printable change impact report of a RUN (impact analysis phase 4, O9): summary, link risks, change list and the
 * verification list by level. Plain HTML with print styles; the browser saves it as PDF.
 */
final class ImpactReport {

    /** Rows listed per level and domain before the rest is only counted (A and B are listed whole up to this too). */
    static final int MAX_ROWS = 1000;
    static final int MAX_LOW_ROWS = 200;

    static final Map<String, String> TYPES = Map.ofEntries(Map.entry("METHOD", "메서드"), Map.entry("ENTRY", "API"),
            Map.entry("SQL", "SQL"), Map.entry("TABLE", "테이블"), Map.entry("SCENARIO", "시나리오"), Map.entry("TC", "테스트 케이스"),
            Map.entry("USER_FLOW", "확정 흐름"), Map.entry("CONFIG", "설정"), Map.entry("HUB", "공통 메서드"), Map.entry("SCREEN", "화면"),
            Map.entry("MENU", "메뉴"), Map.entry("ELEMENT", "버튼·입력"), Map.entry("FE_CALL", "화면 호출"), Map.entry("FILE", "파일"),
            Map.entry("CLASS", "클래스"), Map.entry("MEMBER", "클래스 멤버"), Map.entry("ROUTE", "화면 주소"));
    static final Map<String, String> CHANGES = Map.of("ADDED", "추가", "REMOVED", "삭제", "MODIFIED", "변경", "MOVED", "이동",
            "SIGNATURE_CHANGED", "시그니처 변경", "ENTRY_CHANGED", "진입점 변경", "CLASS_LEVEL", "클래스 수준");
    static final Map<String, String> LEVELS = Map.of("A", "A 직접", "B", "B 영향", "C", "C 간접", "D", "D 참고");
    static final Map<String, String> RISKS = Map.of("ENDPOINT_REMOVED", "API 삭제", "URL_CHANGED", "API 주소 변경", "LINK_LOST", "연결 끊김",
            "CALL_UNMATCHED", "맞는 API 없음");
    static final Map<String, String> REVIEWS = Map.of("CHECKED", "확인", "NA", "해당 없음", "NA_WAIT", "해당 없음 (승인 대기)");

    private ImpactReport() {
    }

    static String html(Map<String, Object> run, Map<String, Object> summary, List<Map<String, Object>> changes,
                       List<Map<String, Object>> items, List<Map<String, Object>> risks) {
        StringBuilder h = new StringBuilder(64 * 1024);
        Object runId = run.get("RUN_ID");
        h.append("<!DOCTYPE html><html lang=\"ko\"><head><meta charset=\"UTF-8\"><title>변경 영향도 보고서 RUN #").append(e(runId))
                .append("</title><style>").append(CSS).append("</style></head><body>");
        h.append("<header><h1>변경 영향도 보고서</h1><p class=\"meta\">RUN #").append(e(runId)).append(" · ").append(e(run.get("PROJECT_CODE")))
                .append(" · ").append(e(run.get("SOURCE_KIND"))).append(" · 기준 회차 ")
                .append(summary.get("baseRunId") == null ? "없음" : "#" + summary.get("baseRunId")).append(" · 작성 ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append("</p>")
                .append("<button class=\"noprint\" onclick=\"window.print()\">인쇄 / PDF 저장</button></header>");

        // 1. summary
        h.append("<h2>1. 요약</h2><table class=\"kv\">");
        long source = changes.stream().filter(c -> "SOURCE".equals(c.get("CHANGE_ORIGIN"))).count();
        kv(h, "변경 감지", e(summary.get("status")) + (summary.get("message") == null ? "" : " · " + e(summary.get("message"))));
        kv(h, "변경", "소스 변경 " + source + "건" + (changes.size() > source ? " · 분석 결과만 다른 변경 " + (changes.size() - source) + "건" : ""));
        kv(h, "영향 전파", e(summary.get("impactStatus")) + (summary.get("impactMessage") == null ? "" : " · " + e(summary.get("impactMessage"))));
        Map<String, Map<String, Integer>> byDomain = new LinkedHashMap<>();
        for (Map<String, Object> i : items) {
            byDomain.computeIfAbsent(String.valueOf(i.get("DOMAIN")), k -> new LinkedHashMap<>())
                    .merge(String.valueOf(i.get("IMPACT_LEVEL")), 1, Integer::sum);
        }
        for (Map.Entry<String, Map<String, Integer>> d : byDomain.entrySet()) {
            StringBuilder v = new StringBuilder();
            for (String l : List.of("A", "B", "C", "D")) {
                Integer n = d.getValue().get(l);
                if (n != null) {
                    v.append("<span class=\"lv lv-").append(l).append("\">").append(LEVELS.get(l)).append(' ').append(n).append("</span> ");
                }
            }
            kv(h, "검증 대상 (" + domain(d.getKey()) + ")", v.toString());
        }
        kv(h, "화면↔백엔드 연결 위험", risks.isEmpty() ? "없음" : risks.size() + "건");
        long done = items.stream().filter(i -> List.of("CHECKED", "NA").contains(String.valueOf(i.get("REVIEW_STATUS")))).count();
        kv(h, "검토", items.isEmpty() ? "-" : done + " / " + items.size() + "건 (" + Math.round(done * 100.0 / items.size()) + "%)");
        h.append("</table>");
        h.append("<p class=\"note\">등급: A 직접 바뀐 대상 · B 바뀐 대상을 바로 쓰는 대상 · C 여러 단계 떨어진 대상 · D 참고. "
                + "신뢰도: 호출 관계가 확실하면 HIGH, 추정이 섞이면 MEDIUM·LOW.</p>");

        // 2. risks
        h.append("<h2>2. 화면↔백엔드 연결 위험</h2>");
        if (risks.isEmpty()) {
            h.append("<p>없음</p>");
        } else {
            h.append("<table><tr><th>심각도</th><th>종류</th><th>화면 · 메뉴</th><th>화면 호출</th><th>관련 API</th><th>설명</th><th>검토</th></tr>");
            for (Map<String, Object> r : risks) {
                h.append("<tr><td>").append(e(r.get("SEVERITY"))).append("</td><td>").append(e(RISKS.getOrDefault(s(r.get("RISK_TYPE")), s(r.get("RISK_TYPE")))))
                        .append("</td><td>").append(e(r.get("SCREEN_NAME"))).append(r.get("MENU_NAME") == null ? "" : "<br><small>" + e(r.get("MENU_NAME")) + "</small>")
                        .append("</td><td>").append(e(join(r.get("HTTP_METHOD"), r.get("URL_TEXT"))))
                        .append(r.get("FILE_PATH") == null ? "" : "<br><small>" + e(r.get("FILE_PATH")) + (r.get("LINE_NO") == null ? "" : ":" + r.get("LINE_NO")) + "</small>")
                        .append("</td><td>").append(e(r.get("API_NAME"))).append("</td><td>").append(e(r.get("MESSAGE")))
                        .append("</td><td>").append(review(r)).append("</td></tr>");
            }
            h.append("</table>");
        }

        // 3. changes
        h.append("<h2>3. 변경 목록</h2>");
        if (changes.isEmpty()) {
            h.append("<p>없음</p>");
        } else {
            h.append("<table><tr><th>영역</th><th>대상</th><th>변경</th><th>이름</th><th>내용</th></tr>");
            int n = 0;
            for (Map<String, Object> c : changes) {
                if (++n > MAX_ROWS) {
                    h.append("<tr><td colspan=\"5\">외 ").append(changes.size() - MAX_ROWS).append("건 (화면의 CSV 내려받기 참고)</td></tr>");
                    break;
                }
                boolean analyzer = "ANALYZER".equals(c.get("CHANGE_ORIGIN"));
                h.append("<tr").append(analyzer ? " class=\"dim\"" : "").append("><td>").append(domain(s(c.get("DOMAIN")))).append("</td><td>")
                        .append(e(TYPES.getOrDefault(s(c.get("OBJ_TYPE")), s(c.get("OBJ_TYPE"))))).append("</td><td>")
                        .append(e(CHANGES.getOrDefault(s(c.get("CHANGE_TYPE")), s(c.get("CHANGE_TYPE"))))).append(analyzer ? "<br><small>분석 결과만</small>" : "")
                        .append("</td><td>").append(e(c.get("OBJ_NAME"))).append("</td><td>").append(e(c.get("DETAIL"))).append("</td></tr>");
            }
            h.append("</table>");
        }

        // 4. verification list per domain and level
        h.append("<h2>4. 검증 대상</h2>");
        if (items.isEmpty()) {
            h.append("<p>없음</p>");
        }
        int section = 0;
        for (String d : byDomain.keySet()) {
            for (String l : List.of("A", "B", "C", "D")) {
                List<Map<String, Object>> rows = items.stream().filter(i -> d.equals(s(i.get("DOMAIN"))) && l.equals(s(i.get("IMPACT_LEVEL")))).toList();
                if (rows.isEmpty()) {
                    continue;
                }
                int cap = "C".equals(l) || "D".equals(l) ? MAX_LOW_ROWS : MAX_ROWS;
                h.append("<h3>4.").append(++section).append(' ').append(domain(d)).append(" · <span class=\"lv lv-").append(l).append("\">")
                        .append(LEVELS.get(l)).append("</span> ").append(rows.size()).append("건</h3>");
                h.append("<table><tr><th>종류</th><th>대상</th><th>신뢰도</th><th>확인할 내용</th><th>원인</th><th>검토</th></tr>");
                for (int k = 0; k < rows.size() && k < cap; k++) {
                    Map<String, Object> i = rows.get(k);
                    Object cc = i.get("CAUSE_COUNT");
                    h.append("<tr><td>").append(e(TYPES.getOrDefault(s(i.get("OBJ_TYPE")), s(i.get("OBJ_TYPE"))))).append("</td><td>").append(e(i.get("OBJ_NAME")))
                            .append("</td><td>").append(e(i.get("CONFIDENCE"))).append("</td><td>").append(e(i.get("REASON")))
                            .append(i.get("PATH_TEXT") == null ? "" : "<br><small class=\"path\">" + e(i.get("PATH_TEXT")) + "</small>")
                            .append("</td><td>").append(e(i.get("CAUSE_NAME")))
                            .append(cc instanceof Number n && n.intValue() > 1 ? " 외 " + (n.intValue() - 1) + "건" : "")
                            .append("</td><td>").append(review(i)).append("</td></tr>");
                }
                if (rows.size() > cap) {
                    h.append("<tr><td colspan=\"6\">외 ").append(rows.size() - cap).append("건 (화면의 CSV 내려받기 참고)</td></tr>");
                }
                h.append("</table>");
            }
        }
        h.append("</body></html>");
        return h.toString();
    }

    private static String review(Map<String, Object> r) {
        String st = s(r.get("REVIEW_STATUS"));
        String note = s(r.get("REVIEW_NOTE"));
        String by = s(r.get("REVIEWED_BY"));
        if (st == null && note == null) {
            return "";
        }
        return e(st == null ? "미검토" : REVIEWS.getOrDefault(st, st)) + (by == null ? "" : " <small>" + e(by) + "</small>")
                + (note == null ? "" : "<br><small>" + e(note) + "</small>");
    }

    private static void kv(StringBuilder h, String k, String htmlValue) {
        h.append("<tr><th>").append(e(k)).append("</th><td>").append(htmlValue).append("</td></tr>");
    }

    private static String domain(String d) {
        return "BACKEND".equals(d) ? "백엔드" : "FRONTEND".equals(d) ? "화면" : e(d);
    }

    private static String join(Object a, Object b) {
        String x = s(a);
        String y = s(b);
        return ((x == null || "{*}".equals(x) ? "" : x + " ") + (y == null ? "" : y)).strip();
    }

    private static String s(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    static String e(Object o) {
        if (o == null) {
            return "";
        }
        String s = String.valueOf(o);
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '&' -> b.append("&amp;");
                case '"' -> b.append("&quot;");
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    private static final String CSS = """
            body{font-family:'Malgun Gothic','맑은 고딕',sans-serif;font-size:12px;color:#222;margin:24px}
            h1{font-size:20px;margin:0 0 4px}h2{font-size:15px;margin:22px 0 8px;border-bottom:2px solid #333;padding-bottom:3px}
            h3{font-size:13px;margin:14px 0 6px}.meta{color:#555;margin:0 0 8px}
            table{border-collapse:collapse;width:100%;margin-bottom:8px}th,td{border:1px solid #bbb;padding:3px 5px;vertical-align:top;text-align:left}
            th{background:#f0f2f4}table.kv th{width:22%}small{color:#666}.path{color:#456}.note{color:#555;font-size:11px}
            tr.dim td{color:#888}.lv{display:inline-block;padding:0 6px;border-radius:8px;font-weight:600}
            .lv-A{background:#fde2e1;color:#a1260d}.lv-B{background:#fff0c7;color:#7a5200}.lv-C{background:#e3effa;color:#134e78}
            .lv-D{background:#eceff1;color:#4a5560}button{margin:6px 0;padding:4px 12px}
            @media print{.noprint{display:none}body{margin:0}tr{page-break-inside:avoid}h2,h3{page-break-after:avoid}}
            """;
}
