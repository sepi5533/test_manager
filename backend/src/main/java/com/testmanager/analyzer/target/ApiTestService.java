package com.testmanager.analyzer.target;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.exec.engine.ApiExpect;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.testgen.gen.Spec;

/** Makes draft test cases of reading APIs no screen calls, one scenario per API. Each API is stored on its own. */
@Service
public class ApiTestService {

    private static final int MAX = 200;

    private final TestTargetService targets;
    private final TargetScenarios scenarios;
    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public ApiTestService(TestTargetService targets, TargetScenarios scenarios, NamedParameterJdbcTemplate jdbc, TransactionTemplate tx) {
        this.targets = targets;
        this.scenarios = scenarios;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** body {targetIds: [..]} → {scenarios, created, kept, items: [{targetId, name, scenarioId, created, kept} | {.., skipped}]}. */
    public Map<String, Object> create(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Set<Long> ids = ids(body, MAX);
        Map<Long, Map<Long, List<Long>>> calls = new HashMap<>(); // RUN → caller → callees
        List<Map<String, Object>> items = new ArrayList<>();
        int made = 0;
        int created = 0;
        int kept = 0;
        for (long id : ids) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("targetId", id);
            Map<String, Object> t = targets.detail(code, id);
            item.put("name", t.get("name"));
            String no = unfit(t);
            if (no == null) {
                try {
                    long run = ((Number) t.get("runId")).longValue();
                    List<Spec.Case> cases = ApiCases.of(input(t, calls.computeIfAbsent(run, this::calls)));
                    Map<String, Object> r = tx.execute(s -> scenarios.save(code, t, String.valueOf(t.get("name")), "API", cases, u));
                    item.putAll(r);
                    made++;
                    created += (int) r.get("created");
                    kept += (int) r.get("kept");
                } catch (AnalyzerException e) {
                    no = e.getMessage();
                }
            }
            if (no != null) {
                item.put("skipped", no);
            }
            items.add(item);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarios", made);
        out.put("created", created);
        out.put("kept", kept);
        out.put("items", items);
        return out;
    }

    /** targetIds of a request body. */
    static Set<Long> ids(Map<String, Object> body, int max) {
        Set<Long> ids = new LinkedHashSet<>();
        if (body != null && body.get("targetIds") instanceof List<?> l) {
            for (Object o : l) {
                if (!(o instanceof Number n)) {
                    throw SysValues.bad("targetIds는 숫자 목록이어야 합니다");
                }
                ids.add(n.longValue());
            }
        }
        if (ids.isEmpty() || ids.size() > max) {
            throw SysValues.bad("대상을 1개 이상 " + max + "개 이하로 고르세요");
        }
        return ids;
    }

    private static String unfit(Map<String, Object> t) {
        if (!"API".equals(t.get("type")) || !"REST".equals(t.get("subKind"))) {
            return "화면 미연결 API가 아님";
        }
        if (Boolean.TRUE.equals(t.get("excluded"))) {
            return "테스트에서 제외한 대상: " + t.get("reason");
        }
        if (Boolean.FALSE.equals(t.get("runnable"))) {
            return "이 테스트 환경에서는 실행 조건이 맞지 않음: " + t.get("runCondition");
        }
        if (!Boolean.TRUE.equals(t.get("readOnly"))) {
            return "데이터를 바꾸는 API: 업무 흐름을 확정한 뒤 시나리오를 만들면 DB 반영까지 확인";
        }
        return null;
    }

    private ApiCases.Input input(Map<String, Object> t, Map<Long, List<Long>> calls) {
        long method = ((Number) t.get("methodId")).longValue();
        List<ApiCases.Param> params = jdbc.query("SELECT COALESCE(SOURCE_NAME, PARAM_NAME), INPUT_SOURCE, PARAM_TYPE, REQUIRED_YN FROM TB_METHOD_PARAM "
                + "WHERE METHOD_ID = :m ORDER BY PARAM_SEQ", Map.of("m", method),
                (rs, i) -> new ApiCases.Param(rs.getString(1), rs.getString(2), rs.getString(3), "Y".equals(rs.getString(4))));
        String urls = (String) t.get("urlPath");
        Map<String, String> vars = ApiExpect.variables(ApiExpect.firstUrl(urls));
        List<String> names = params.stream().filter(p -> "PATH".equals(p.in()) ? vars.containsKey(p.name()) && vars.get(p.name()) == null
                : "QUERY".equals(p.in()) && p.required()).map(ApiCases.Param::name).toList();
        KeyColumns.Hit hit = names.isEmpty() ? null : keys(method, (String) t.get("classFqn"), names, calls);
        return new ApiCases.Input((String) t.get("name"), "GET", urls, params, hit == null ? null : hit.pick(), hit == null ? null : hit.text());
    }

    private Map<Long, List<Long>> calls(long run) {
        Map<Long, List<Long>> out = new HashMap<>();
        jdbc.query("SELECT CALLER_METHOD_ID, CALLEE_METHOD_ID FROM TB_METHOD_CALL WHERE RUN_ID = :r AND CALLEE_METHOD_ID IS NOT NULL ORDER BY CALLER_METHOD_ID, CALL_SEQ",
                Map.of("r", run), rs -> {
                    out.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(rs.getLong(2));
                });
        return out;
    }

    /** Columns the request values are compared with: the nearest SELECT of the API's own package first (the permission check also reads by ID). */
    private KeyColumns.Hit keys(long method, String controller, List<String> names, Map<Long, List<Long>> calls) {
        Map<Long, Integer> depth = new LinkedHashMap<>(Map.of(method, 0));
        Deque<Long> todo = new ArrayDeque<>(depth.keySet());
        while (!todo.isEmpty() && depth.size() < 900) { // one IN list
            long m = todo.poll();
            for (Long c : calls.getOrDefault(m, List.of())) {
                if (depth.putIfAbsent(c, depth.get(m) + 1) == null) {
                    todo.add(c);
                }
            }
        }
        record Sql(int same, int depth, String key, String text) {
        }
        List<Sql> sqls = new ArrayList<>();
        jdbc.query("SELECT x.METHOD_ID, m.CLASS_FQN, q.SQL_KEY, q.STATIC_SQL FROM TB_METHOD_SQL_MAP x JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID "
                + "JOIN TB_SQL_STMT q ON q.SQL_STMT_ID = x.SQL_STMT_ID WHERE x.METHOD_ID IN (:ids) AND q.STMT_TYPE = 'SELECT'",
                Map.of("ids", depth.keySet().stream().limit(1000).toList()), rs -> {
                    sqls.add(new Sql(samePackage(controller, rs.getString(2)), depth.get(rs.getLong(1)), rs.getString(3), rs.getString(4)));
                });
        sqls.sort(java.util.Comparator.comparingInt((Sql s) -> -s.same()).thenComparingInt(Sql::depth).thenComparing(Sql::key));
        for (Sql s : sqls) {
            KeyColumns.Hit h = KeyColumns.find(s.text(), names);
            if (h != null) {
                return h;
            }
        }
        return null;
    }

    private static int samePackage(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        int n = 0;
        while (n < x.length - 1 && n < y.length - 1 && x[n].equals(y[n])) {
            n++;
        }
        return n;
    }
}
