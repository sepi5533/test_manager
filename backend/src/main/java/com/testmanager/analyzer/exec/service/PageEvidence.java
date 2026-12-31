package com.testmanager.analyzer.exec.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.util.HtmlUtils;

import com.testmanager.analyzer.common.JsonUtil;

/**
 * Evidence of a finished batch or API TC: the recorded result as JSON (원본), the same as a page a person can read, whose capture
 * is taken by the browser runner. Both are made from the stored rows, where personal data is already masked. The page shows
 * the SHA-256 of the JSON, so page and original can be matched.
 */
final class PageEvidence {

    private static final int ROWS_SHOWN = 10;
    private static final int BODY_SHOWN = 3000;
    private static final int ITEMS_SHOWN = 200;
    private static final Map<String, String> ROLE = Map.of("WRITE", "처리 대상", "READ", "읽기만", "SIDE", "실행 기록");
    private static final Map<String, String> ACTION = Map.of("BATCH_RUN", "배치 실행", "API_CALL", "API 호출", "UNIT_CALL", "JUnit 실행", "VERIFY_DIFF", "전후 비교", "VERIFY_DB", "DB 확인");
    private static final Map<String, String> MODE = Map.of("ONCE", "한 번 실행", "TWICE", "이어서 두 번 실행", "PARALLEL", "동시에 두 번 요청");

    private static final Map<String, String> SENT = Map.of("result", "결과", "toEmail", "받는 주소", "fromEmail", "보내는 주소", "toUserName", "받는 사람 이름", "fromUserName", "보내는 사람 이름",
            "subject", "제목", "body", "본문", "contentType", "형식", "attachments", "첨부");

    private PageEvidence() {
    }

    /** Writes the JSON and the page into {@code dir}; returns the file name without its ending. */
    static String write(Path dir, Map<String, Object> result, List<Map<String, Object>> steps, List<Map<String, Object>> diffs) throws IOException {
        Files.createDirectories(dir);
        Map<String, Object> data = data(result, steps, diffs);
        byte[] json = JsonUtil.toJson(data).getBytes(StandardCharsets.UTF_8);
        String name = unit(data) ? "unit_result" : api(data) ? "api_result" : "batch_result";
        Files.write(dir.resolve(name + ".json"), json);
        Files.writeString(dir.resolve(name + ".html"), page(data, sha256(json), name + ".json"), StandardCharsets.UTF_8);
        return name;
    }

    private static boolean unit(Map<String, Object> d) {
        return "UNIT".equals(d.get("channel"));
    }

    private static boolean api(Map<String, Object> d) {
        return !"BATCH".equals(d.get("channel")) && list(d.get("steps")).stream().noneMatch(s -> "BATCH_RUN".equals(map(s).get("action")));
    }

    static String sha256(byte[] b) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<String, Object> data(Map<String, Object> r, List<Map<String, Object>> steps, List<Map<String, Object>> diffs) {
        Map<String, Object> d = new LinkedHashMap<>();
        for (String k : List.of("resultId", "tcId", "tcName", "scenarioName", "execStatus", "resultSummary", "envName", "executorId", "execMode",
                "resultKind", "specVersion", "execDate", "endDate")) {
            d.put(k, r.get(k));
        }
        Map<Integer, Map<String, Object>> spec = new LinkedHashMap<>();
        if (parse(r.get("specJson")) instanceof Map<?, ?> s && s.get("steps") instanceof List<?> l) {
            for (Object o : l) {
                Map<String, Object> m = map(o);
                spec.put(((Number) m.get("seq")).intValue(), m);
            }
        }
        List<Map<String, Object>> ss = new ArrayList<>();
        for (Map<String, Object> s : steps) {
            Map<String, Object> m = new LinkedHashMap<>();
            Map<String, Object> sp = spec.getOrDefault(((Number) s.get("stepSeq")).intValue(), Map.of());
            m.put("seq", s.get("stepSeq"));
            m.put("action", s.get("actionKind"));
            m.put("desc", sp.get("desc"));
            m.put("expected", sp.get("expected"));
            for (String k : List.of("status", "message", "executedBy", "userId", "userNote", "startedAt", "elapsedMs")) {
                m.put(k, s.get(k));
            }
            m.put("request", parse(s.get("requestJson")));
            m.put("response", parse(s.get("responseJson")));
            ss.add(m);
        }
        d.put("steps", ss);
        d.put("channel", parse(r.get("specJson")) instanceof Map<?, ?> s ? s.get("channel") : null);
        List<Map<String, Object>> ds = new ArrayList<>();
        for (Map<String, Object> x : diffs) {
            Map<String, Object> m = new LinkedHashMap<>(x);
            m.remove("diffId");
            m.remove("resultId");
            m.put("rows", parse(m.remove("rowsJson")));
            ds.add(m);
        }
        d.put("diffs", ds);
        return d;
    }

    static String page(Map<String, Object> d, String sha, String original) {
        StringBuilder b = new StringBuilder(8192);
        String status = s(d.get("execStatus"));
        b.append("<!DOCTYPE html><html lang=\"ko\"><head><meta charset=\"UTF-8\"><title>").append(h(d.get("tcId"))).append("</title><style>")
                .append("body{font:14px/1.5 'Malgun Gothic','Noto Sans KR',sans-serif;color:#222;margin:24px;width:1150px}h1{font-size:20px;margin:0 0 4px}")
                .append("h2{font-size:16px;margin:22px 0 6px}table{border-collapse:collapse;width:100%;margin:4px 0}th,td{border:1px solid #ccc;padding:4px 7px;")
                .append("text-align:left;vertical-align:top;word-break:break-all}th{background:#f3f5f8;white-space:nowrap}.n{text-align:right}")
                .append(".k{color:#555}.DIFF td{background:#fdecea}.SKIP td{color:#777}.PASS{color:#0a7a2f}.FAIL{color:#c0271c}.BLOCK{color:#9a6700}b.v{font-size:18px}.f{color:#666;font-size:12px}</style></head><body>");
        String what = unit(d) ? "JUnit" : api(d) ? "API" : "배치";
        b.append("<h1>").append(what).append(" 실행 결과</h1><p class=\"k\">Test Manager가 ").append(what).append(unit(d) ? "으로 메서드를 실행하고" : "를 실행하고").append(" 기록한 화면입니다. 대상 시스템의 화면이 아닙니다.</p>");
        b.append("<p><b class=\"v ").append(h(status)).append("\">").append(h(status)).append("</b> ").append(h(d.get("resultSummary"))).append("</p><table>");
        kv(b, "테스트 케이스", s(d.get("tcId")) + " " + s(d.get("tcName")));
        kv(b, "결과 번호", d.get("resultId"));
        kv(b, "테스트 환경", d.get("envName"));
        kv(b, "수행자", d.get("executorId"));
        kv(b, "실행 시각", s(d.get("execDate")).replace('T', ' ').replaceAll("\\.\\d+$", ""));
        b.append("</table>");
        for (Object o : list(d.get("steps"))) {
            step(b, map(o));
        }
        List<?> diffs = list(d.get("diffs"));
        if (!diffs.isEmpty()) {
            b.append("<h2>실행 전후 데이터</h2><table><tr><th>회차</th><th>테이블</th><th>구분</th><th>실행 전</th><th>실행 후</th><th>추가</th><th>변경</th><th>삭제</th><th>비고</th></tr>");
            int same = 0;
            for (Object o : diffs) {
                Map<String, Object> x = map(o);
                if ("READ".equals(x.get("tableRole")) && unchanged(x)) {
                    same++;
                    continue;
                }
                b.append("<tr><td>").append(h(x.get("runNo"))).append("</td><td>").append(h(x.get("tableName"))).append("</td><td style=\"white-space:nowrap\">")
                        .append(h(ROLE.getOrDefault(s(x.get("tableRole")), ""))).append("</td>");
                for (String k : List.of("beforeCnt", "afterCnt", "insCnt", "updCnt", "delCnt")) {
                    b.append("<td class=\"n\">").append(h(x.get(k))).append("</td>");
                }
                b.append("<td>").append(h(x.get("note"))).append("</td></tr>");
            }
            b.append("</table>");
            if (same > 0) {
                b.append("<p class=\"k\">읽기만 하는 테이블 비교 ").append(same).append("건은 변화 없음 (목록은 원본에 있음)</p>");
            }
            for (Object o : diffs) {
                rows(b, map(o));
            }
        }
        return b.append("<p class=\"f\">원본 ").append(original).append(" SHA-256 ").append(h(sha))
                .append("<br>개인정보로 지정된 값은 ****로 가렸습니다. 판정은 가리기 전 값으로 했습니다.</p></body></html>").toString();
    }

    private static boolean unchanged(Map<String, Object> x) {
        return switch (s(x.get("compareKind"))) {
            case "ERROR" -> false;
            case "COUNT" -> s(x.get("beforeCnt")).equals(s(x.get("afterCnt")));
            default -> List.of("insCnt", "updCnt", "delCnt").stream().allMatch(k -> "0".equals(s(x.get(k))));
        };
    }

    private static void step(StringBuilder b, Map<String, Object> s) {
        b.append("<h2>").append(h(s.get("seq"))).append(". ").append(h(ACTION.getOrDefault(s(s.get("action")), s(s.get("action"))))).append(" <span class=\"")
                .append(h(s.get("status"))).append("\">").append(h(s.get("status"))).append("</span></h2><table>");
        kv(b, "내용", s.get("desc"));
        kv(b, "기대 결과", s.get("expected"));
        kv(b, "실제 결과", s.get("message"));
        if ("BATCH_RUN".equals(s.get("action")) && "AUTO".equals(s.get("executedBy"))) {
            Map<String, Object> q = map(s.get("request"));
            kv(b, "요청", q.get("url") == null ? null : s(q.get("method")) + " " + s(q.get("url")));
            map(q.get("params")).forEach((k, v) -> kv(b, "입력값 " + k, v));
            kv(b, "실행 방식", MODE.get(s(q.get("mode"))));
            kv(b, "대상 서버 확인", q.get("environmentCheck"));
            for (Object o : list(map(s.get("response")).get("runs"))) {
                Map<String, Object> r = map(o);
                kv(b, "응답 " + s(r.get("no")), "HTTP " + s(r.get("status")) + " · " + s(r.get("message")) + " · " + s(r.get("elapsedMs")) + "ms");
            }
            Object mails = map(s.get("response")).get("mails");
            if (mails instanceof List<?> m) {
                kv(b, "모의 메일", m.size() + "건" + (m.isEmpty() ? "" : " " + JsonUtil.toJson(m)));
            }
        }
        if ("API_CALL".equals(s.get("action"))) {
            Map<String, Object> q = map(s.get("request"));
            Map<String, Object> r = map(s.get("response"));
            kv(b, "요청", q.get("url") == null ? null : s(q.get("method")) + " " + cut(s(q.get("url")), 500));
            map(q.get("params")).forEach((k, v) -> kv(b, "입력값 " + k, v));
            kv(b, "로그인", q.get("login") instanceof String ? q.get("login") : q.get("url") == null ? null : "테스트 계정");
            kv(b, "응답", r.isEmpty() ? null : "HTTP " + s(r.get("status")) + (r.get("rowCount") == null ? "" : " · " + s(r.get("rowCount")) + "건")
                    + " · " + s(r.get("elapsedMs")) + "ms · " + s(r.get("contentType")));
            String body = s(r.get("bodyHead"));
            if (!body.isBlank()) {
                b.append("<tr><th>응답 내용</th><td><code>").append(h(cut(body, BODY_SHOWN))).append("</code>")
                        .append(body.length() > BODY_SHOWN ? "<p class=\"f\">앞의 " + BODY_SHOWN + "자만 표시. 나머지는 원본에 있음</p>" : "").append("</td></tr>");
            }
        }
        String items = "";
        if ("UNIT_CALL".equals(s.get("action"))) {
            Map<String, Object> q = map(s.get("request"));
            Map<String, Object> r = map(s.get("response"));
            kv(b, "대상 메서드", q.get("method"));
            kv(b, "반환 타입", r.get("returnType"));
            kv(b, "실행 환경", q.get("runtime"));
            kv(b, "의존 서비스", list(map(r.get("actual")).get("calls")).isEmpty() ? "호출 없음" : "모의 객체로 대신함" + (Boolean.TRUE.equals(q.get("emptyMocks")) ? " (빈 결과를 돌려줌)" : ""));
            kv(b, "상대 시스템", outside(map(q.get("outside"))));
            kv(b, "DB 변경", "해당 없음 (DB에 접속하지 않음)");
            kv(b, "예외 발생 위치", String.join("\n", list(r.get("thrownAt")).stream().map(PageEvidence::s).toList()));
            kv(b, "참고", String.join(" / ", list(q.get("notes")).stream().map(PageEvidence::s).toList()));
            kv(b, "실행 중 로그", r.get("console") == null ? null : cut(s(r.get("console")), BODY_SHOWN));
            items = unitTables(q, r);
        }
        if (s.get("userId") != null) {
            kv(b, "사람 판정", s(s.get("userId")) + (s.get("userNote") == null ? "" : ": " + s.get("userNote")));
        }
        b.append("</table>").append(items);
    }

    /** Input values, then expected and actual result side by side; what differs comes first. */
    private static String unitTables(Map<String, Object> q, Map<String, Object> r) {
        StringBuilder b = new StringBuilder();
        List<?> in = list(q.get("inputs"));
        if (!in.isEmpty()) {
            b.append("<h2>입력값</h2><table><tr><th>항목</th><th>타입</th><th>값</th></tr>");
            for (Object o : in.subList(0, Math.min(ITEMS_SHOWN, in.size()))) {
                Map<String, Object> x = map(o);
                b.append("<tr><td>").append(h(x.get("path"))).append("</td><td>").append(h(x.get("type"))).append("</td><td>").append(h(cut(s(x.get("value")), 500))).append("</td></tr>");
            }
            b.append("</table>").append(more(in.size()));
        }
        List<Map<String, Object>> diff = new ArrayList<>(list(r.get("diff")).stream().map(PageEvidence::map).toList());
        if (!diff.isEmpty()) {
            long bad = diff.stream().filter(x -> "DIFF".equals(x.get("result"))).count();
            diff.sort(java.util.Comparator.comparingInt(x -> "DIFF".equals(x.get("result")) ? 0 : 1));
            b.append("<h2>기대값과 실제값 (불일치 ").append(bad).append("개 / 전체 ").append(diff.size()).append("개)</h2>")
                    .append("<table><tr><th>항목</th><th>기대값</th><th>실제값</th><th>판정</th></tr>");
            int shown = Math.max(ITEMS_SHOWN, (int) Math.min(bad, 2000)); // every difference is shown
            for (Map<String, Object> x : diff.subList(0, Math.min(shown, diff.size()))) {
                b.append("<tr class=\"").append(h(x.get("result"))).append("\"><td>").append(h(unitPath(s(x.get("path"))))).append("</td><td>").append(h(typed(x, "want"))).append("</td><td>")
                        .append(h(typed(x, "got"))).append("</td><td>").append("DIFF".equals(x.get("result")) ? "불일치" : "SKIP".equals(x.get("result")) ? "비교 제외" : "일치").append("</td></tr>");
            }
            b.append("</table>").append(diff.size() > shown ? "<p class=\"f\">앞의 " + shown + "개만 표시. 나머지는 원본에 있음</p>" : "");
        }
        return b.toString();
    }

    private static String more(int n) {
        return n > ITEMS_SHOWN ? "<p class=\"f\">앞의 " + ITEMS_SHOWN + "개만 표시. 나머지는 원본에 있음</p>" : "";
    }

    private static String typed(Map<String, Object> x, String k) {
        String type = s(x.get(k + "Type"));
        return cut(s(x.get(k)), 500) + (type.isEmpty() || "목록".equals(type) ? "" : " (" + type + ")");
    }

    /** The mock server of the run and how it behaved. */
    private static String outside(Map<String, Object> o) {
        if (o.isEmpty()) {
            return null;
        }
        String how = switch (s(o.get("mode"))) {
            case "ACCEPT" -> "모두 받음";
            case "REJECT_TO" -> o.get("rejectTo") == null ? "모든 수신자를 거부" : "수신자 " + o.get("rejectTo") + "만 거부";
            case "REJECT_DATA" -> "내용을 거부";
            case "ANSWER" -> "HTTP " + s(o.get("status")) + " 응답";
            case "SILENT" -> "15초 동안 응답하지 않음";
            case "DOWN" -> "연결할 수 없음";
            default -> s(o.get("mode"));
        };
        return "모의 " + ("MAIL".equals(o.get("kind")) ? "메일" : "HTTP") + " 서버로 대신함: " + how + " (실제로 보내지 않음)";
    }

    private static String unitPath(String p) {
        if (p.startsWith("sent")) {
            String t = "외부 발송" + p.substring(4);
            for (Map.Entry<String, String> e : SENT.entrySet()) {
                t = t.replaceFirst("\\." + e.getKey() + "\\b", " " + e.getValue());
            }
            return t;
        }
        return p.startsWith("return") ? "반환값" + p.substring(6) : p.startsWith("throws") ? "예외" + p.substring(6) : p.startsWith("calls") ? "의존 서비스 호출" + p.substring(5) : p;
    }

    private static void rows(StringBuilder b, Map<String, Object> diff) {
        Map<String, Object> rows = map(diff.get("rows"));
        for (Map.Entry<String, String> k : List.of(Map.entry("inserted", "추가된 행"), Map.entry("updated", "변경된 행"), Map.entry("deleted", "삭제된 행"))) {
            List<?> l = list(rows.get(k.getKey()));
            if (l.isEmpty()) {
                continue;
            }
            b.append("<h2>").append(h(diff.get("tableName"))).append(" ").append(k.getValue()).append(" (").append(h(diff.get("runNo"))).append("회차)</h2><table>");
            for (Object o : l.subList(0, Math.min(ROWS_SHOWN, l.size()))) {
                Map<String, Object> r = map(o);
                b.append("<tr><td>");
                if ("updated".equals(k.getKey())) {
                    Map<String, Object> after = map(r.get("after"));
                    b.append("<b>").append(h(text(map(r.get("key"))))).append("</b>");
                    map(r.get("before")).forEach((c, v) -> b.append("<br>").append(h(c)).append(": ").append(h(s(v))).append(" → ").append(h(s(after.get(c)))));
                } else {
                    b.append(h(text(r)));
                }
                b.append("</td></tr>");
            }
            b.append("</table>");
            if (l.size() > ROWS_SHOWN) {
                b.append("<p class=\"f\">앞의 ").append(ROWS_SHOWN).append("행만 표시. 나머지는 원본에 있음</p>");
            }
        }
    }

    private static String text(Map<String, Object> row) {
        return String.join(", ", row.entrySet().stream().filter(e -> e.getValue() != null).map(e -> e.getKey() + "=" + e.getValue()).toList());
    }

    private static void kv(StringBuilder b, String k, Object v) {
        if (v != null && !s(v).isBlank()) {
            b.append("<tr><th style=\"width:150px\">").append(h(k)).append("</th><td>").append(h(v)).append("</td></tr>");
        }
    }

    private static String cut(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }

    private static Object parse(Object json) {
        if (json == null) {
            return null;
        }
        String t = String.valueOf(json).strip();
        return t.startsWith("{") ? JsonUtil.toMap(t) : t.startsWith("[") ? JsonUtil.toList(t) : t;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static List<?> list(Object o) {
        return o instanceof List<?> l ? l : List.of();
    }

    private static String s(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String h(Object o) {
        return HtmlUtils.htmlEscape(s(o));
    }
}
