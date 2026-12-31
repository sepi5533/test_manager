package com.testmanager.analyzer.exec.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.mail.MockMailServer;

/** A small server that runs a "batch" on in-memory tables: safety checks, request, comparison and verdicts. */
class BatchExecutorTest {

    private final Map<String, List<List<String>>> tables = new LinkedHashMap<>();
    private final List<String> asked = java.util.Collections.synchronizedList(new ArrayList<>());
    private final AtomicBoolean busy = new AtomicBoolean();
    private final AnalyzerProperties.Target rules = new AnalyzerProperties.Target();
    private final MockMailServer mail = new MockMailServer();
    private HttpServer server;
    private Function<Map<String, String>, Object[]> batch;
    private boolean missingTable;

    private final DbSnapshot.Source db = new DbSnapshot.Source() {
        @Override
        public long count(String t) throws DbVerifier.DbFailure {
            if (missingTable && "ASSIGN".equals(t)) {
                throw new DbVerifier.DbFailure(true, "ORA-00942", "없는 테이블");
            }
            return tables.get(t).size();
        }

        @Override
        public List<String> keys(String t) {
            return "PLAN".equals(t) ? List.of("ID") : List.of();
        }

        @Override
        public ExpectedJudge.Rows rows(String t, int cap) {
            List<List<String>> out = new ArrayList<>();
            synchronized (tables) {
                int n = 0;
                for (List<String> r : tables.get(t)) {
                    List<String> x = new ArrayList<>(r);
                    x.add("ROW" + n++);
                    out.add(x);
                }
            }
            return new ExpectedJudge.Rows(List.of("ID", "USER_NM", "STATE", "TM_ROWID"), out);
        }
    };

    @BeforeEach
    void start() throws IOException {
        for (String t : List.of("PLAN", "ASSIGN", "STANDARD", "HISTORY")) {
            tables.put(t, new ArrayList<>(List.of(List.of(t + "1", "홍길동", "A"))));
        }
        rules.setBatchRequest("POST /run?id={registryId}&jobDate={jobDate}");
        rules.setBatchSuccess("data.success=true");
        rules.setBatchMessage("data.message");
        rules.setBatchSideTables(List.of("HISTORY"));
        rules.setEnvironmentCheck("GET /which => TEST_DB");
        rules.setBlockedSchemas(List.of("KEEP_ONLY"));
        batch = p -> {
            add("PLAN", "P-" + p.get("jobDate") + "-" + tables.get("PLAN").size());
            add("HISTORY", "H" + tables.get("HISTORY").size());
            return new Object[] {200, true, "CREATED"};
        };
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/which", x -> reply(x, 200, "{\"db\":\"TEST_DB\"}"));
        server.createContext("/run", x -> {
            asked.add(x.getRequestMethod() + " " + x.getRequestURI().getRawQuery());
            Map<String, String> p = new LinkedHashMap<>();
            for (String kv : x.getRequestURI().getQuery().split("&")) {
                p.put(kv.split("=")[0], kv.split("=")[1]);
            }
            Object[] r = batch.apply(p);
            reply(x, (int) r[0], "{\"data\":{\"success\":" + r[1] + ",\"message\":\"" + r[2] + "\"}}");
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
        mail.stop();
    }

    private static void reply(com.sun.net.httpserver.HttpExchange x, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().add("Content-Type", "application/json");
        x.getResponseHeaders().add("Set-Cookie", "S=" + System.nanoTime());
        x.sendResponseHeaders(status, b.length);
        x.getResponseBody().write(b);
        x.close();
    }

    private void add(String table, String id) {
        synchronized (tables) {
            tables.get(table).add(List.of(id, "김철수", "N"));
        }
    }

    private BatchExecutor.Result run(String schema, String mode, String outcome, Map<String, Object> more) {
        EnvRuntime env = new EnvRuntime(1, "t", "http://127.0.0.1:" + server.getAddress().getPort(), List.of("127.0.0.1"), "NONE", Map.of(), null, null,
                List.of(), Map.of(), 10, "OWN", "x", "u", "p", schema, 10, 100);
        ExecContext ctx = new ExecContext();
        Map<String, Object> target = new LinkedHashMap<>(Map.of("registryId", "B 1", "execName", "job", "mode", mode, "writeTables", List.of("PLAN", "ASSIGN"),
                "readTables", List.of("PLAN", "STANDARD"), "expect", Map.of("outcome", outcome)));
        target.putAll(more);
        return new BatchExecutor(BatchRules.of(rules), env, new HttpTarget(env, ctx), ctx, db, mail, 20,
                r -> new LinkedHashMap<>(Map.of("status", r.status()))).run(target, Map.of("jobDate", "2026-11-30"));
    }

    private static String verdict(BatchExecutor.Result r, String change) {
        return BatchExecutor.judgeChanges(r, Map.of("change", change)).status();
    }

    @Test
    void comparesTheTablesAroundTheBatch() {
        BatchExecutor.Result r = run("TEST", "ONCE", "SUCCESS", Map.of());
        assertThat(r.status()).isEqualTo("PASS");
        assertThat(asked).containsExactly("POST id=B+1&jobDate=2026-11-30");
        assertThat(r.diffs()).extracting(d -> d.table() + ":" + d.role() + ":" + d.inserted())
                .containsExactly("PLAN:WRITE:1", "ASSIGN:WRITE:0", "HISTORY:SIDE:1", "STANDARD:READ:0");
        DbSnapshot.Diff plan = r.diffs().get(0);
        assertThat(plan.before()).isEqualTo(1);
        assertThat(plan.after()).isEqualTo(2);
        assertThat(plan.rows().toString()).contains("USER_NM=****").doesNotContain("김철수");
        assertThat(plan.cleanupSql()).isEqualTo("DELETE FROM TEST.PLAN WHERE ID = 'P-2026-11-30-1';");
        assertThat(r.diffs().get(2).cleanupSql()).isNull(); // no key
        assertThat(verdict(r, "SOME")).isEqualTo("PASS");
        assertThat(verdict(r, "NONE")).isEqualTo("FAIL");
        assertThat(verdict(r, "REVIEW")).isEqualTo("WAIT");
        assertThat(BatchExecutor.judgeChanges(r, Map.of("change", "ANY", "rows", Map.of("PLAN", Map.of("inserted", 2)))).status()).isEqualTo("FAIL");
        assertThat(BatchExecutor.judgeChanges(r, Map.of("change", "ANY", "rows", Map.of("PLAN", Map.of("inserted", 1)))).status()).isEqualTo("PASS");
    }

    @Test
    void waitsForLogsWrittenAfterTheResponse() {
        batch = p -> {
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    return;
                }
                add("HISTORY", "LATE");
            });
            t.start();
            return new Object[] {200, true, "ok"};
        };
        assertThat(run("TEST", "ONCE", "SUCCESS", Map.of()).diffs().get(2).inserted()).isEqualTo(1);
    }

    @Test
    void failsWhenAnotherTableChangesOrTheBatchFails() {
        batch = p -> {
            synchronized (tables) {
                tables.get("STANDARD").set(0, List.of("STANDARD1", "이영희", "A"));
            }
            return new Object[] {200, false, "작업 실패"};
        };
        BatchExecutor.Result r = run("TEST", "ONCE", "SUCCESS", Map.of());
        assertThat(r.status()).isEqualTo("FAIL");
        assertThat(r.message()).contains("작업 실패");
        assertThat(BatchExecutor.judgeChanges(r, Map.of("change", "ANY")).message()).contains("STANDARD 변경 1");
        assertThat(r.diffs().get(3).rows().toString()).doesNotContain("이영희").doesNotContain("홍길동");
    }

    @Test
    void anAuthorisationErrorIsNotARejection() {
        batch = p -> new Object[] {403, false, "권한 없음"};
        assertThat(run("TEST", "ONCE", "REJECT", Map.of()).status()).isEqualTo("BLOCK");
        batch = p -> new Object[] {400, false, "형식 오류"};
        BatchExecutor.Result r = run("TEST", "ONCE", "REJECT", Map.of());
        assertThat(r.status()).isEqualTo("PASS");
        assertThat(verdict(r, "NONE")).isEqualTo("PASS");
        batch = p -> new Object[] {500, false, "오류"};
        assertThat(run("TEST", "ONCE", "REJECT", Map.of()).status()).isEqualTo("FAIL");
    }

    @Test
    void sendsNothingUnlessEverySafetyCheckPasses() {
        assertThat(run("KEEP_ONLY", "ONCE", "SUCCESS", Map.of()).message()).contains("실행 금지 스키마");
        assertThat(run(null, "ONCE", "SUCCESS", Map.of()).status()).isEqualTo("BLOCK");
        assertThat(run("TEST", "ONCE", "SUCCESS", Map.of("sendsMail", true)).message()).contains("메일");
        rules.setMailMode("MOCK");
        assertThat(run("TEST", "ONCE", "SUCCESS", Map.of()).message()).contains("모의 메일 서버가 꺼져");
        rules.setMailMode("OFF");
        rules.setEnvironmentCheck("GET /which => OTHER_DB");
        BatchExecutor.Result r = run("TEST", "ONCE", "SUCCESS", Map.of());
        assertThat(r.status()).isEqualTo("BLOCK");
        assertThat(BatchExecutor.judgeChanges(r, Map.of()).status()).isEqualTo("BLOCK");
        assertThat(asked).isEmpty();
        rules.setEnvironmentCheck("GET /which");
        assertThat(BatchRules.brokenCheck(rules)).isTrue();
    }

    @Test
    void comparesEachOfTwoRuns() {
        BatchExecutor.Result r = run("TEST", "TWICE", "SUCCESS", Map.of());
        assertThat(asked).hasSize(2);
        assertThat(r.diffs().stream().filter(d -> "PLAN".equals(d.table())).map(d -> d.runNo() + ":" + d.inserted())).containsExactly("1:1", "2:1");
    }

    @Test
    void asksAPersonWhenBothParallelRequestsAreProcessed() {
        BatchExecutor.Result both = run("TEST", "PARALLEL", "SUCCESS", Map.of());
        assertThat(verdict(both, "ANY")).isEqualTo("WAIT");
        batch = p -> {
            if (!busy.compareAndSet(false, true)) {
                return new Object[] {200, false, "다른 배치가 실행 중"};
            }
            try {
                Thread.sleep(400);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            busy.set(false);
            return new Object[] {200, true, "ok"};
        };
        BatchExecutor.Result one = run("TEST", "PARALLEL", "SUCCESS", Map.of());
        assertThat(one.message()).contains("2건 중 1건 처리");
        assertThat(verdict(one, "ANY")).isEqualTo("WAIT"); // this batch stored nothing: not a pass by itself
        assertThat(BatchExecutor.judgeChanges(one, Map.of("change", "ANY", "rows", Map.of())).status()).isEqualTo("PASS");
    }

    @Test
    void doesNotRunWhenATableCannotBeCompared() {
        missingTable = true;
        BatchExecutor.Result r = run("TEST", "ONCE", "SUCCESS", Map.of());
        assertThat(r.status()).isEqualTo("BLOCK");
        assertThat(r.message()).contains("ASSIGN");
        assertThat(verdict(r, "ANY")).isEqualTo("BLOCK");
        assertThat(asked).isEmpty();
    }

    @Test
    void countsOnlyAboveTheRowLimit() {
        rules.setDiffMaxRows(1);
        add("PLAN", "P2");
        DbSnapshot.Diff d = run("TEST", "ONCE", "SUCCESS", Map.of()).diffs().get(0);
        assertThat(d.kind()).isEqualTo("COUNT");
        assertThat(d.changed()).isTrue();
        assertThat(d.text()).isEqualTo("PLAN 2행 → 3행");
    }

    @Test
    void namesAMissingInput() {
        assertThatThrownBy(() -> BatchExecutor.fill("/x?d={jobDate}", Map.of())).hasMessageContaining("{jobDate}");
    }
}
