package com.testmanager.analyzer.exec.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.sql.MyBatisRenderer;
import com.testmanager.analyzer.testgen.sql.SqlRelaxer;

/**
 * Executes DATA_PREP_JSON mode FIT_QUERY before the steps of a query TC (see QueryFitBuilder):
 * <ol>
 * <li><b>Fit the inputs to the data</b> (read only): the screen's SELECT is rendered with the TC input and counted.
 * No row: the search inputs are left out to see whether the login user has data at all, then put back one by one;
 * an input that finds nothing is moved to the value of its column with the most rows (year 2023 → 2026), or emptied
 * when the condition is not an equality (keyword LIKE).</li>
 * <li><b>Add data</b> when even the query without search inputs is empty (and the run allows it): the condition on
 * the login user ({@code SANCTN_USER_ID = :user}) names a table; a row of that table belonging to another user who
 * does see rows is copied with the login user in that column (primary key moved on when needed). The copy is
 * kept only when the query then finds rows; otherwise it is rolled back and the next row is tried.</li>
 * </ol>
 */
public final class DataFitter {

    /** Read-only query (the run's verification connection). */
    public interface Reader {
        ExpectedJudge.Rows query(String sql, Map<String, Object> binds, int cap) throws Exception;
    }

    /** Write access of phase 2: one transaction, its own inserts visible to {@link #query}. */
    public interface Writer {
        ExpectedJudge.Rows query(String sql, Map<String, Object> binds, int cap) throws Exception;

        /** Copies the row {@code rowid} of {@code table} with {@code column} = {@code value}; returns table / key / delete SQL. */
        Map<String, Object> cloneRow(String table, String rowid, String column, Object value) throws Exception;

        void commit() throws Exception;

        void rollback();
    }

    /**
     * @param status  PASS (rows found, inputs possibly moved), WARN (no rows: the TC runs with the inputs as they are), SKIP
     * @param applied input path → new value
     * @param created rows phase 2 added (table, key, delete)
     */
    public record Outcome(String status, String message, Map<String, Object> applied, List<Map<String, Object>> created,
                          List<String> trace) {
    }

    static final Set<String> ALL_TOKENS = Set.of("ALL", "전체", "*", "%", "-1");
    private static final Pattern IDENT = Pattern.compile("^[A-Z][A-Z0-9_$#]{0,127}(\\.[A-Z][A-Z0-9_$#]{0,127})?$");
    private static final int MAX_PROBES = 40;

    private final String template;
    private final Map<String, Map<String, Object>> sources;
    private final Map<String, Object> input;
    private final String login;
    private final Reader reader;
    private final List<String> trace = new ArrayList<>();
    private int probes;

    private DataFitter(String template, Map<String, Map<String, Object>> sources, Map<String, Object> input, String login, Reader reader) {
        this.template = template;
        this.sources = sources;
        this.input = input;
        this.login = login;
        this.reader = reader;
    }

    @SuppressWarnings("unchecked")
    public static Outcome fit(Map<String, Object> spec, Map<String, Object> input, String login, Reader reader, Writer writer) {
        String tpl = spec.get("template") == null ? null : String.valueOf(spec.get("template"));
        Map<String, Map<String, Object>> src = new LinkedHashMap<>();
        if (spec.get("binds") instanceof Map<?, ?> b) {
            b.forEach((k, v) -> {
                if (v instanceof Map<?, ?> m) {
                    src.put(String.valueOf(k), (Map<String, Object>) m);
                }
            });
        }
        if (tpl == null || tpl.isBlank()) {
            return new Outcome("SKIP", "화면 조회 SQL 템플릿 없음 — 백엔드를 다시 분석하고 TC를 다시 생성하세요", Map.of(), List.of(), List.of());
        }
        boolean needsLogin = src.values().stream().anyMatch(v -> Boolean.TRUE.equals(v.get("login")));
        if (needsLogin && (login == null || login.isBlank())) {
            return new Outcome("SKIP", "로그인 사용자 ID를 알 수 없어 데이터를 확인하지 못함 (테스트 환경의 로그인 ID 또는 변수 loginUserId)",
                    Map.of(), List.of(), List.of());
        }
        DataFitter f = new DataFitter(tpl, src, input == null ? Map.of() : input, login, reader);
        try {
            return f.run(writer);
        } catch (Exception e) {
            return new Outcome("SKIP", "데이터 확인 실패: " + oneLine(e.getMessage()), Map.of(), List.of(), f.trace);
        }
    }

    private Outcome run(Writer writer) throws Exception {
        Map<String, Object> params = params();
        List<String> inputs = new ArrayList<>();
        sources.forEach((k, v) -> {
            if (v.containsKey("input") && params.get(k) != null) {
                inputs.add(k);
            }
        });
        long c0 = countQ(params, reader::query);
        if (c0 > 0) {
            return new Outcome("PASS", "조회 조건에 맞는 데이터 " + c0 + "건 확인 — 입력값 그대로 실행", Map.of(), List.of(), trace);
        }
        Map<String, Object> cur = new LinkedHashMap<>(params);
        inputs.forEach(k -> cur.put(k, null));
        long base = countQ(cur, reader::query);
        List<Map<String, Object>> created = new ArrayList<>();
        if (base == 0) {
            if (writer == null) {
                return new Outcome("WARN", who() + "조회되는 데이터가 없음 (검색 조건을 빼도 0건) — 테스트 데이터 자동 생성이 꺼져 있어 입력값 그대로 실행",
                        Map.of(), List.of(), trace);
            }
            String why = synth(cur, writer, created);
            if (why != null) {
                return new Outcome("WARN", who() + "조회되는 데이터가 없고 테스트 데이터를 만들지 못함: " + why + " — 입력값 그대로 실행", Map.of(), List.of(),
                        trace);
            }
            base = countQ(cur, reader::query);
            if (base == 0) {
                return new Outcome("WARN", "테스트 데이터를 넣었지만 조회되지 않음 — 입력값 그대로 실행", Map.of(), created, trace);
            }
        }
        // put the search inputs back one by one; move the ones that find nothing
        Map<String, Object> applied = new LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        for (String k : inputs) {
            Object orig = params.get(k);
            cur.put(k, orig);
            if (probes < MAX_PROBES && countQ(cur, reader::query) > 0) {
                continue;
            }
            Object pick = null;
            for (String v : values(cur, k)) {
                cur.put(k, v);
                if (countQ(cur, reader::query) > 0) {
                    pick = v;
                    break;
                }
            }
            cur.put(k, pick);
            String path = String.valueOf(sources.get(k).get("input"));
            applied.put(path, pick == null ? "" : pick);
            notes.add(path + " " + orig + "→" + (pick == null ? "(비움)" : pick));
        }
        long n = countQ(cur, reader::query);
        String msg = (created.isEmpty() ? "" : "테스트 데이터 " + created.size() + "건 추가 (" + created.get(0).get("table") + "), ")
                + (notes.isEmpty() ? "" : "검색 조건 변경: " + String.join(", ", notes) + " — ")
                + "조회 데이터 " + n + "건";
        return new Outcome("PASS", msg, applied, created, trace);
    }

    private String who() {
        return login == null ? "" : "로그인 사용자(" + login + ")로 ";
    }

    /** Parameter values: input paths of the TC ("ALL"/"전체" mean no condition), constants, the login user. */
    private Map<String, Object> params() {
        Map<String, Object> p = new LinkedHashMap<>();
        sources.forEach((k, v) -> {
            Object val = null;
            if (v.containsKey("input")) {
                val = normalize(path(input, String.valueOf(v.get("input"))));
            } else if (v.containsKey("const")) {
                val = v.get("const");
            } else if (Boolean.TRUE.equals(v.get("login"))) {
                val = login;
            }
            p.put(k, val);
        });
        return p;
    }

    static Object normalize(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof String s) {
            String t = s.strip();
            return t.isEmpty() || ALL_TOKENS.contains(t.toUpperCase(Locale.ROOT)) ? null : t;
        }
        return v;
    }

    @SuppressWarnings("unchecked")
    static Object path(Map<String, Object> in, String path) {
        if (in.containsKey(path)) {
            return in.get(path);
        }
        Object cur = in;
        for (String part : path.split("\\.")) {
            if (!(cur instanceof Map<?, ?> m)) {
                return null;
            }
            cur = ((Map<String, Object>) m).get(part);
        }
        return cur;
    }

    private interface Q {
        ExpectedJudge.Rows query(String sql, Map<String, Object> binds, int cap) throws Exception;
    }

    private long countQ(Map<String, Object> params, Q q) throws Exception {
        probes++;
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template, params);
        String sql = SqlRelaxer.countSql(SqlRelaxer.relax(r.sql(), r.unresolved()));
        ExpectedJudge.Rows rows = q.query(sql, r.binds(), 1);
        long n = rows.rows().isEmpty() || rows.rows().get(0).get(0) == null ? 0 : Long.parseLong(rows.rows().get(0).get(0));
        trace.add(n + "건 ← " + shown(params));
        return n;
    }

    private String shown(Map<String, Object> params) {
        List<String> s = new ArrayList<>();
        params.forEach((k, v) -> {
            if (v != null && !Boolean.TRUE.equals(sources.getOrDefault(k, Map.of()).get("login")) && !sources.getOrDefault(k, Map.of()).containsKey("const")) {
                s.add(k + "=" + v);
            }
        });
        return s.isEmpty() ? "(검색 조건 없음)" : String.join(", ", s);
    }

    /** Values of the column {@code param} is compared with (equality in the outer query), most rows first. */
    private List<String> values(Map<String, Object> cur, String param) throws Exception {
        Map<String, Object> with = new LinkedHashMap<>(cur);
        with.put(param, "__FIT__");
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template, with);
        Set<String> mine = r.bindsOf(param);
        Set<String> drop = new LinkedHashSet<>(r.unresolved());
        drop.removeAll(mine);
        String sql = SqlRelaxer.valuesSql(r.sql(), drop, mine, 5);
        if (sql == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (List<String> row : reader.query(sql, r.binds(), 5).rows()) {
            if (row.get(0) != null) {
                out.add(row.get(0));
            }
        }
        return out;
    }

    /** Phase 2: copies another user's row of the table that carries the login user condition. Null when done, else why not. */
    private String synth(Map<String, Object> base, Writer w, List<Map<String, Object>> created) throws Exception {
        List<String> loginParams = sources.entrySet().stream().filter(e -> Boolean.TRUE.equals(e.getValue().get("login")))
                .map(Map.Entry::getKey).toList();
        if (loginParams.isEmpty()) {
            return "조회 SQL에 로그인 사용자 조건이 없음 (검색 조건 없이도 데이터가 없음)";
        }
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template, base);
        Set<String> loginBinds = new LinkedHashSet<>();
        loginParams.forEach(p -> loginBinds.addAll(r.bindsOf(p)));
        Map<String, SqlRelaxer.Anchor> anchors = new LinkedHashMap<>();
        for (SqlRelaxer.Anchor a : SqlRelaxer.anchors(r.sql(), loginBinds)) {
            if (IDENT.matcher(a.table()).matches() && IDENT.matcher(a.column()).matches()) {
                anchors.putIfAbsent(a.table() + "." + a.column(), a);
            }
        }
        if (anchors.isEmpty()) {
            return "로그인 사용자와 비교하는 컬럼을 찾지 못함";
        }
        for (SqlRelaxer.Anchor a : anchors.values()) {
            // another user who sees rows with the same search conditions
            String donor = null;
            ExpectedJudge.Rows users = reader.query("SELECT " + a.column() + " AS V, COUNT(*) AS CNT FROM " + a.table() + " WHERE " + a.column()
                    + " IS NOT NULL AND " + a.column() + " <> :u GROUP BY " + a.column() + " ORDER BY CNT DESC FETCH FIRST 15 ROWS ONLY",
                    Map.of("u", login), 15);
            for (List<String> u : users.rows()) {
                if (probes >= MAX_PROBES) {
                    break;
                }
                Map<String, Object> as = new LinkedHashMap<>(base);
                loginParams.forEach(p -> as.put(p, u.get(0)));
                if (countQ(as, reader::query) > 0) {
                    donor = u.get(0);
                    break;
                }
            }
            if (donor == null) {
                continue;
            }
            for (String rid : contributing(base, loginParams, donor, a)) {
                List<String> row = List.of(rid);
                Map<String, Object> key;
                try {
                    key = w.cloneRow(a.table(), row.get(0), a.column(), login);
                } catch (Exception e) {
                    w.rollback();
                    trace.add("복제 실패 " + a.table() + ": " + oneLine(e.getMessage()));
                    continue;
                }
                if (countQ(base, w::query) > 0) {
                    w.commit();
                    key.put("copiedFrom", donor);
                    created.add(key);
                    return null;
                }
                w.rollback();
                if (probes >= MAX_PROBES) {
                    break;
                }
            }
        }
        return "다른 사용자 데이터를 복사해도 조회 조건을 만족하지 않음 (" + String.join(", ", anchors.keySet()) + ")";
    }

    /**
     * Rows of the anchor table that belong to the donor, those sharing the most values with the donor's own result
     * first (the approval line of a document the donor sees, not of one long finished).
     */
    private List<String> contributing(Map<String, Object> base, List<String> loginParams, String donor, SqlRelaxer.Anchor a) throws Exception {
        Map<String, Object> as = new LinkedHashMap<>(base);
        loginParams.forEach(p -> as.put(p, donor));
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template, as);
        Set<String> seen = new java.util.HashSet<>();
        for (List<String> row : reader.query(SqlRelaxer.relax(r.sql(), r.unresolved()), r.binds(), 50).rows()) {
            for (String v : row) {
                if (v != null && v.length() >= 3 && !v.equals(donor)) {
                    seen.add(v);
                }
            }
        }
        ExpectedJudge.Rows rows = reader.query("SELECT ROWIDTOCHAR(ROWID) AS FIT_RID, T.* FROM " + a.table() + " T WHERE " + a.column()
                + " = :v FETCH FIRST 300 ROWS ONLY", Map.of("v", donor), 300);
        List<Map.Entry<String, Integer>> scored = new ArrayList<>();
        for (List<String> row : rows.rows()) {
            int score = 0;
            for (int i = 1; i < row.size(); i++) {
                if (row.get(i) != null && seen.contains(row.get(i))) {
                    score++;
                }
            }
            scored.add(Map.entry(row.get(0), score));
        }
        scored.sort((x, y) -> Integer.compare(y.getValue(), x.getValue()));
        return scored.stream().limit(10).map(Map.Entry::getKey).toList();
    }

    static String oneLine(String s) {
        if (s == null) {
            return "";
        }
        int i = s.indexOf('\n');
        return (i < 0 ? s : s.substring(0, i)).strip();
    }
}
