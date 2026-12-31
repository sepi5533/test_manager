package com.testmanager.analyzer.exec.engine;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.exec.mail.MockMailServer;

/**
 * Runs the batch of a BATCH_RUN step through the request the system's rules name, and compares the tables before and after
 * (테스트기능고도화설계서 7장). Nothing is sent until every safety check has passed: schema, mail, login and the check that the
 * server under test works on the intended DB. The step says what is expected ({@code target.expect}); data changes are
 * judged by {@link #judgeChanges} in the VERIFY_DIFF step.
 */
final class BatchExecutor {

    /** {@code review}: why a person has to look although nothing failed (null: no reason). */
    record Result(String status, String message, Map<String, Object> request, Map<String, Object> response, List<DbSnapshot.Diff> diffs,
                  String review) {
    }

    /** PASS / FAIL / BLOCK / WAIT with the reason. */
    record Verdict(String status, String message) {
    }

    private record Call(boolean accepted, HttpTarget.Response response, String message, String blocked) {
    }

    private static final Pattern VAR = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_.]*)}");
    private static final int SETTLE_TRIES = 10;

    private final BatchRules rules;
    private final EnvRuntime env;
    private final HttpTarget http;
    private final ExecContext ctx;
    private final DbSnapshot.Source db;
    private final MockMailServer mail;
    private final long intervalMs;
    private final Function<HttpTarget.Response, Map<String, Object>> view;

    BatchExecutor(BatchRules rules, EnvRuntime env, HttpTarget http, ExecContext ctx, DbSnapshot.Source db, MockMailServer mail, long intervalMs,
                  Function<HttpTarget.Response, Map<String, Object>> view) {
        this.rules = rules;
        this.env = env;
        this.http = http;
        this.ctx = ctx;
        this.db = db;
        this.mail = mail;
        this.intervalMs = intervalMs;
        this.view = view;
    }

    Result run(Map<String, Object> target, Map<String, Object> input) {
        Map<String, Object> request = new LinkedHashMap<>();
        String blocked = unsafe(target);
        if (blocked != null) {
            return new Result("BLOCK", blocked, request, null, List.of(), null);
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("registryId", target.get("registryId"));
        values.put("execName", target.get("execName"));
        values.putAll(input);
        String url;
        try {
            url = fill(rules.url(), values);
            Map<String, Object> login = http.ensureLogin();
            if (login != null) {
                request.put("login", login);
            }
            String wrong = wrongServer(request);
            if (wrong != null) {
                return new Result("BLOCK", wrong, request, null, List.of(), null);
            }
        } catch (IllegalArgumentException | HttpTarget.Blocked e) {
            return new Result("BLOCK", e.getMessage(), request, null, List.of(), null);
        }
        Map<String, Object> expect = TcRunner.map(target.get("expect"));
        String mode = TcRunner.nz(target.get("mode"), "ONCE");
        request.put("method", rules.method());
        request.put("url", http.absolute(url));
        request.put("params", Masker.maskMap(input));
        request.put("mode", mode);
        request.put("mail", rules.mailMode());
        if ("Y".equals(target.get("registryUseYn"))) {
            request.put("note", "스케줄이 켜진 배치입니다. 같은 시각에 스케줄이 실행되면 결과가 섞일 수 있습니다.");
        }

        Map<String, String> roles = roles(target);
        long mark = mail == null ? 0 : mail.received();
        List<DbSnapshot.Diff> diffs = new ArrayList<>();
        List<Call> calls = new ArrayList<>();
        List<String> review = new ArrayList<>();
        Map<String, DbSnapshot.Table> before = DbSnapshot.take(db, roles, rules.maxRows());
        List<String> unread = roles.entrySet().stream().filter(e -> !"SIDE".equals(e.getValue()) && before.get(e.getKey()).error() != null)
                .map(Map.Entry::getKey).toList();
        if (!unread.isEmpty()) {
            return new Result("BLOCK", "비교할 테이블을 읽을 수 없어 배치를 실행하지 않음: " + String.join(", ", unread.subList(0, Math.min(5, unread.size())))
                    + (unread.size() > 5 ? " 외 " + (unread.size() - 5) + "개" : "") + " (" + before.get(unread.get(0)).error() + ")", request, null, List.of(), null);
        }
        Map<String, DbSnapshot.Table> base = before;
        int rounds = "TWICE".equals(mode) ? 2 : 1;
        for (int n = 1; n <= rounds; n++) {
            if ("PARALLEL".equals(mode)) {
                // the second request has its own copy of the session: the cookie map is not made for two threads
                HttpTarget other = new HttpTarget(env, ExecContext.fromMap(ctx.toMap()));
                CompletableFuture<Call> second = CompletableFuture.supplyAsync(() -> call(other, url));
                calls.add(call(http, url));
                calls.add(second.join());
            } else {
                calls.add(call(http, url));
            }
            Map<String, DbSnapshot.Table> after = DbSnapshot.take(db, roles, rules.maxRows());
            boolean settled = false;
            for (int i = 0; i < SETTLE_TRIES && !settled; i++) { // logs written after the response
                if (!pause()) {
                    break;
                }
                Map<String, DbSnapshot.Table> again = DbSnapshot.take(db, roles, rules.maxRows());
                settled = again.equals(after);
                after = again;
            }
            if (!settled) {
                review.add("응답 뒤에도 데이터가 계속 바뀌어 비교가 끝난 상태가 아닐 수 있음");
            }
            diffs.addAll(DbSnapshot.diff(n, base, after, roles, rules.masked(), env.defaultSchema()));
            base = after;
        }

        Call last = calls.get(calls.size() - 1);
        Map<String, Object> response = new LinkedHashMap<>();
        if (last.response() != null) {
            response.putAll(view.apply(last.response()));
        }
        List<Map<String, Object>> runs = new ArrayList<>();
        for (Call c : calls) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("no", runs.size() + 1);
            m.put("status", c.response() == null ? null : c.response().status());
            m.put("accepted", c.accepted());
            m.put("message", c.blocked() != null ? c.blocked() : Masker.text(c.message()));
            m.put("elapsedMs", c.response() == null ? null : c.response().elapsedMs());
            runs.add(m);
        }
        response.put("runs", runs);
        if (mail != null && "MOCK".equals(rules.mailMode())) {
            response.put("mails", mail.since(mark).stream().map(x -> Map.of("to", x.to(), "subject", x.subject())).toList());
        }
        ctx.lastResponse.clear();
        ctx.lastResponse.putAll(response);
        Verdict v = judgeCalls(calls, mode, expect, review);
        return new Result(v.status(), v.message(), request, response, diffs, review.isEmpty() ? null : String.join(" / ", review));
    }

    // ------------------------------------------------------------------ safety

    private String unsafe(Map<String, Object> target) {
        if (db == null) {
            return "검증 DB가 없어 실행 전후를 비교할 수 없음 — 배치를 실행하지 않음";
        }
        String schema = env.defaultSchema();
        if (!rules.blockedSchemas().isEmpty() && (schema == null || schema.isBlank())) {
            return "테스트 환경에 기본 스키마가 없어 실행 금지 스키마인지 확인할 수 없음";
        }
        if (rules.blocked(schema)) {
            return "실행 금지 스키마: " + schema;
        }
        if (Boolean.TRUE.equals(target.get("sendsMail")) && !List.of("OFF", "MOCK").contains(rules.mailMode())) {
            return "메일을 보내는 배치인데 테스트 환경의 메일 발송 상태를 모름 — 규칙 target.mail-mode를 정하세요";
        }
        if ("MOCK".equals(rules.mailMode()) && (mail == null || !mail.running())) {
            return "모의 메일 서버가 꺼져 있음 — 테스트 환경 화면에서 켜세요";
        }
        return null;
    }

    private String wrongServer(Map<String, Object> request) throws HttpTarget.Blocked {
        if (rules.checkUrl() == null) {
            request.put("environmentCheck", "규칙 없음 (target.environment-check)");
            return null;
        }
        HttpTarget.Response r = http.send(rules.checkMethod(), http.absolute(rules.checkUrl()), "query", Map.of(), true);
        if (r.status() < 400 && r.body() != null && r.body().contains(rules.checkText())) {
            request.put("environmentCheck", "확인됨: " + rules.checkUrl());
            return null;
        }
        return "대상 서버가 테스트할 DB를 쓰는지 확인하지 못함 (HTTP " + r.status() + ", " + rules.checkUrl() + ") — 배치를 실행하지 않음";
    }

    // ------------------------------------------------------------------ request

    /** Fills {name} of the request address, URL-encoded. */
    static String fill(String template, Map<String, Object> values) {
        Matcher m = VAR.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object v = values.get(m.group(1));
            if (v == null) {
                throw new IllegalArgumentException("배치 실행 요청에 넣을 값이 없음: {" + m.group(1) + "}");
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(URLEncoder.encode(String.valueOf(v), StandardCharsets.UTF_8)));
        }
        return m.appendTail(sb).toString();
    }

    private Call call(HttpTarget h, String url) {
        try {
            HttpTarget.Response r = h.send(rules.method(), h.absolute(url), "query", Map.of(), true);
            if (h.loginPage(r) || r.status() == 401 || r.status() == 403) {
                return new Call(false, r, null, "로그인되지 않았거나 배치 실행 권한이 없음 (HTTP " + r.status() + ")");
            }
            Object msg = rules.messagePath().isEmpty() ? null : TcRunner.jsonPath(r.body(), rules.messagePath());
            if (msg == null) {
                msg = TcRunner.jsonPath(r.body(), "message"); // error responses usually have it at the top
            }
            Object ok = rules.successPath() == null ? null : TcRunner.jsonPath(r.body(), rules.successPath());
            boolean accepted = r.status() < 400 && (rules.successPath() == null || rules.successValue().equals(String.valueOf(ok)));
            return new Call(accepted, r, msg == null ? null : String.valueOf(msg), null);
        } catch (HttpTarget.Blocked e) {
            return new Call(false, null, null, "응답을 받지 못함: " + e.getMessage() + " — 배치가 서버에서 계속 실행 중일 수 있음");
        }
    }

    private boolean pause() {
        try {
            Thread.sleep(intervalMs);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Tables to compare, the ones the batch should change first. */
    private Map<String, String> roles(Map<String, Object> target) {
        Map<String, String> out = new LinkedHashMap<>();
        names(target.get("writeTables")).forEach(t -> out.put(t, "WRITE"));
        rules.sideTables().forEach(t -> out.putIfAbsent(plain(t), "SIDE"));
        names(target.get("readTables")).forEach(t -> out.putIfAbsent(t, "READ"));
        return out;
    }

    private List<String> names(Object o) {
        return o instanceof List<?> l ? l.stream().map(x -> plain(String.valueOf(x))).toList() : List.of();
    }

    private String plain(String table) {
        String t = table.strip().toUpperCase(Locale.ROOT);
        String own = env.defaultSchema() == null ? "" : env.defaultSchema().strip().toUpperCase(Locale.ROOT) + ".";
        return own.length() > 1 && t.startsWith(own) ? t.substring(own.length()) : t;
    }

    // ------------------------------------------------------------------ verdicts

    private static Verdict judgeCalls(List<Call> calls, String mode, Map<String, Object> expect, List<String> review) {
        for (Call c : calls) {
            if (c.blocked() != null) {
                return new Verdict("BLOCK", c.blocked());
            }
            if (c.response().status() >= 500) {
                return new Verdict("FAIL", "서버 오류 HTTP " + c.response().status());
            }
        }
        String said = String.join(" / ", calls.stream().map(c -> "HTTP " + c.response().status() + (c.message() == null ? "" : " " + Masker.text(c.message()))).toList());
        long accepted = calls.stream().filter(Call::accepted).count();
        if ("PARALLEL".equals(mode)) {
            if (accepted == 0) {
                return new Verdict("FAIL", "동시 요청이 모두 처리되지 않음: " + said);
            }
            if (accepted == calls.size()) {
                review.add("동시 요청이 모두 처리됨. 실행이 겹치지 않았거나 동시 실행을 막지 못한 것이므로 확인이 필요함");
            }
            return new Verdict("PASS", "동시 요청 " + calls.size() + "건 중 " + accepted + "건 처리: " + said);
        }
        boolean reject = "REJECT".equals(expect.get("outcome"));
        if (reject ? accepted > 0 : accepted < calls.size()) {
            return new Verdict("FAIL", (reject ? "거부되어야 하는데 처리됨: " : "배치가 성공하지 않음: ") + said);
        }
        String text = TcRunner.str(expect.get("messageContains"));
        if (text != null && calls.stream().noneMatch(c -> c.response().body() != null && c.response().body().contains(text))) {
            return new Verdict("FAIL", "응답에 '" + text + "'이(가) 없음: " + said);
        }
        return new Verdict("PASS", (reject ? "예상대로 거부됨: " : "배치 실행 성공: ") + said);
    }

    /**
     * Judges the data changes against {@code expect}: change SOME (the batch's own tables changed), NONE (nothing changed),
     * ANY (only that no other table changed), REVIEW (a person decides), and rows {TABLE: {inserted, updated, deleted}}.
     * Tables of the run history (SIDE) are shown but never judged.
     */
    static Verdict judgeChanges(Result r, Map<String, Object> expect) {
        List<DbSnapshot.Diff> diffs = r.diffs();
        if (diffs.isEmpty()) {
            return new Verdict("BLOCK", "비교한 데이터가 없음 (배치를 실행하지 않음)");
        }
        List<String> unread = diffs.stream().filter(d -> "ERROR".equals(d.kind()) && !"SIDE".equals(d.role())).map(d -> d.table() + " " + d.note()).toList();
        if (!unread.isEmpty()) {
            return new Verdict("BLOCK", "비교하지 못한 테이블이 있음: " + String.join(", ", unread));
        }
        List<DbSnapshot.Diff> own = diffs.stream().filter(d -> "WRITE".equals(d.role()) && d.changed()).toList();
        List<DbSnapshot.Diff> others = diffs.stream().filter(d -> "READ".equals(d.role()) && d.changed()).toList();
        String seen = own.isEmpty() ? "바뀐 행 없음" : String.join(", ", own.stream().map(d -> (d.runNo() > 1 ? d.runNo() + "회차 " : "") + d.text()).toList());
        if (!others.isEmpty()) {
            return new Verdict("FAIL", "바꾸지 않아야 하는 테이블이 바뀜: " + String.join(", ", others.stream().map(DbSnapshot.Diff::text).toList()));
        }
        for (Map.Entry<String, Object> e : TcRunner.map(expect.get("rows")).entrySet()) {
            for (Map.Entry<String, Object> n : TcRunner.map(e.getValue()).entrySet()) {
                int actual = 0;
                boolean known = false;
                for (DbSnapshot.Diff d : diffs) {
                    if (d.table().equalsIgnoreCase(e.getKey()) && d.inserted() != null) {
                        known = true;
                        actual += switch (n.getKey()) {
                            case "inserted" -> d.inserted();
                            case "updated" -> d.updated();
                            case "deleted" -> d.deleted();
                            default -> 0;
                        };
                    }
                }
                if (!known) {
                    return new Verdict("BLOCK", "기대 건수를 정한 테이블을 행 단위로 비교하지 못함: " + e.getKey());
                }
                if (actual != TcRunner.num(n.getValue())) {
                    return new Verdict("FAIL", e.getKey() + " " + n.getKey() + " 기대 " + n.getValue() + "건, 실제 " + actual + "건 (" + seen + ")");
                }
            }
        }
        String change = TcRunner.nz(expect.get("change"), "REVIEW");
        if ("NONE".equals(change) && !own.isEmpty()) {
            return new Verdict("FAIL", "바뀌지 않아야 하는데 바뀜: " + seen);
        }
        if ("SOME".equals(change) && own.isEmpty()) {
            return new Verdict("FAIL", "처리 결과가 저장되지 않음 (바뀐 행 없음) — 기준일에 처리할 대상이 있는지도 확인하세요");
        }
        if ("REVIEW".equals(change) || r.review() != null) {
            return new Verdict("WAIT", (r.review() == null ? "" : r.review() + ". ") + "실행 전후 비교: " + seen);
        }
        if ("ANY".equals(change) && own.isEmpty() && !(expect.get("rows") instanceof Map<?, ?>)) {
            // Success with nothing stored is right only when there was nothing to do, which the source does not tell
            return new Verdict("WAIT", "실행 전후 비교: " + seen + ". 이 조건에서 처리할 대상이 없는 것이 맞는지 확인하세요");
        }
        return new Verdict("PASS", "실행 전후 비교: " + seen);
    }
}
