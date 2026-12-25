package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.sql.MyBatisRenderer;

/**
 * Data fitting of a query scenario (DATA_PREP_JSON mode FIT_QUERY). The executor renders the screen's own SELECT
 * with the TC input before the steps run: when it finds no rows it moves the search inputs to values the data has
 * (year 2023 → 2026), and when even the relaxed query is empty it adds a row for the login user (copy of another
 * user's row). This class picks that SELECT and says where each of its parameters comes from:
 * <ul>
 * <li>{@code input}: a TC input path: same name ({@code #{year}}), or what the service puts under that name
 * ({@code Map.of("srchYy", year)}, {@code vo.setSrchYy(search.year())});</li>
 * <li>{@code const}: a literal the service always passes ({@code "sanctnPageTy", "WT"});</li>
 * <li>{@code login}: the logged-in user ({@code "suserId", actor}, {@code #{userId}} without such input).</li>
 * </ul>
 * Parameters with none of these stay unknown: their conditions are left out when the data is probed.
 */
public final class QueryFitBuilder {

    static final Pattern COUNT_LIKE = Pattern.compile("(?i).*(count|cnt|total|exists|check|years|year|options|option|codes|code|kinds|"
            + "menu|auth|perm|seq|nextval|max|lock).*");
    static final Pattern LOGIN_NAME = Pattern.compile("(?i)^(s|login|sess|session|current|cur|my|reg|req)?_?(user|usr|emp|member|mber)_?"
            + "(id|cd|code|no|num|key)$|^(actor|loginid|loginuser|principal|uid|username|empno|emplno)$");
    static final Pattern LOGIN_EXPR = Pattern.compile("(?i)\\b(actor|principal|auth|authentication|login\\w*|session\\w*|currentuser|"
            + "securitycontext\\w*|userdetails|me)\\b");
    private static final Pattern GETTER = Pattern.compile("\\.(?:get|is)?([A-Za-z_]\\w*)\\(\\s*\\)");
    private static final Set<String> NOT_FIELD = Set.of("toString", "trim", "strip", "toUpperCase", "toLowerCase", "intValue",
            "longValue", "orElse", "get", "getValue", "name", "valueOf", "length", "size", "isEmpty", "isBlank", "build", "current");

    private QueryFitBuilder() {
    }

    /**
     * The FIT_QUERY specification, or null when the flow has no SELECT the inputs or the login user filter (no
     * template before a re-analysis, only counts / code lists).
     */
    public static Map<String, Object> build(TestGenFacts f, ParamSchema schema) {
        String bestKey = null;
        String bestTpl = null;
        Map<String, Map<String, Object>> bestBinds = null;
        int bestScore = Integer.MIN_VALUE;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (TestGenFacts.Step s : f.getSteps()) {
            TestGenFacts.Sql sql = s.sqlKey() == null ? null : f.getSqls().get(s.sqlKey());
            if (sql == null || !seen.add(sql.sqlKey()) || !"SELECT".equalsIgnoreCase(sql.stmtType()) || sql.templateSql() == null) {
                continue;
            }
            Map<String, Map<String, Object>> binds = binds(sql.templateSql(), f, schema);
            long inputs = binds.values().stream().filter(b -> b.containsKey("input")).count();
            boolean login = binds.values().stream().anyMatch(b -> b.containsKey("login"));
            if (inputs == 0 && !login) {
                continue;
            }
            String id = sql.sqlKey().substring(sql.sqlKey().lastIndexOf('.') + 1);
            int score = (int) inputs * 3 + (login ? 2 : 0) + (sql.dynamic() ? 2 : 0) - (COUNT_LIKE.matcher(id).matches() ? 6 : 0);
            if (score > bestScore) {
                bestScore = score;
                bestKey = sql.sqlKey();
                bestTpl = sql.templateSql();
                bestBinds = binds;
            }
        }
        if (bestKey == null) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mode", "FIT_QUERY");
        m.put("sqlKey", bestKey);
        m.put("binds", bestBinds);
        m.put("template", bestTpl);
        List<String> in = new ArrayList<>();
        bestBinds.forEach((k, v) -> {
            if (v.containsKey("input")) {
                in.add(v.get("input") + (k.equals(v.get("input")) ? "" : "→" + k));
            }
        });
        m.put("note", "실행 전 화면 조회 SQL(" + bestKey.substring(bestKey.lastIndexOf('.') + 1) + ")로 데이터를 확인: 조회되지 않으면 검색 조건"
                + (in.isEmpty() ? "" : "(" + String.join(", ", in) + ")") + "을 데이터가 있는 값으로 바꾸고, 그래도 없으면 로그인 사용자의 테스트 데이터를 추가");
        return m;
    }

    /** Parameter of the template → its source ({input: path} / {const: value} / {login: true}); unknown ones are left out. */
    static Map<String, Map<String, Object>> binds(String template, TestGenFacts f, ParamSchema schema) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        String code = String.join("\n", f.getSnippets().values());
        for (String p : MyBatisRenderer.parameters(template)) {
            Map<String, Object> src = source(p, code, schema);
            if (src != null) {
                out.put(p, src);
            }
        }
        return out;
    }

    static Map<String, Object> source(String param, String code, ParamSchema schema) {
        String last = param.contains(".") ? param.substring(param.lastIndexOf('.') + 1) : param;
        String path = schema == null ? null : schema.resolve(param);
        if (path != null && !path.contains("[")) {
            return Map.of("input", path);
        }
        String expr = serviceExpr(last, code);
        if (expr != null) {
            Map<String, Object> s = fromExpr(expr, code, schema, 0);
            if (s != null) {
                return s;
            }
        }
        if (LOGIN_NAME.matcher(last).matches()) {
            return Map.of("login", true);
        }
        return null;
    }

    /** What the service code puts under {@code name}: {@code "name", expr} (Map.of / put) or {@code setName(expr)}. */
    static String serviceExpr(String name, String code) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(name) + "\"\\s*,").matcher(code);
        if (m.find()) {
            return arg(code, m.end());
        }
        m = Pattern.compile("\\.set" + Pattern.quote(Character.toUpperCase(name.charAt(0)) + name.substring(1)) + "\\s*\\(").matcher(code);
        if (m.find()) {
            return arg(code, m.end());
        }
        return null;
    }

    /** The argument expression starting at {@code from}, up to the ',' or ')' that closes it. */
    private static String arg(String code, int from) {
        int depth = 0;
        boolean str = false;
        for (int i = from; i < code.length() && i < from + 400; i++) {
            char c = code.charAt(i);
            if (c == '"' && (i == 0 || code.charAt(i - 1) != '\\')) {
                str = !str;
            }
            if (str) {
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                if (depth == 0) {
                    return code.substring(from, i).strip();
                }
                depth--;
            } else if ((c == ',' || c == ';') && depth == 0) {
                return code.substring(from, i).strip();
            }
        }
        return null;
    }

    private static Map<String, Object> fromExpr(String expr, String code, ParamSchema schema, int depth) {
        String e = expr.strip();
        if (e.matches("\"[^\"]*\"")) {
            return Map.of("const", e.substring(1, e.length() - 1));
        }
        if (e.matches("-?\\d+L?")) {
            return Map.of("const", e.replace("L", ""));
        }
        if (e.equals("true") || e.equals("false")) {
            return Map.of("const", e);
        }
        // a getter of the request: search.year(), req.getKind(), Objects.toString(search.kind(), "")
        Matcher g = GETTER.matcher(e);
        String found = null;
        while (g.find()) {
            String n = g.group(1);
            if (!NOT_FIELD.contains(n)) {
                found = Character.toLowerCase(n.charAt(0)) + n.substring(1);
            }
        }
        if (found != null) {
            String path = schema == null ? null : schema.resolve(found);
            if (path != null && !path.contains("[")) {
                return Map.of("input", path);
            }
        }
        if (LOGIN_EXPR.matcher(e).find() && (found == null || LOGIN_NAME.matcher(found).matches() || found.toLowerCase(Locale.ROOT).contains("user"))) {
            return Map.of("login", true);
        }
        // a local variable: year → String year = Objects.toString(search.year(), "")
        if (e.matches("[A-Za-z_]\\w*") && depth < 2) {
            String path = schema == null ? null : schema.resolve(e);
            if (path != null && !path.contains("[")) {
                return Map.of("input", path);
            }
            Matcher a = Pattern.compile("\\b" + Pattern.quote(e) + "\\s*=(?!=)").matcher(code);
            if (a.find()) {
                String rhs = arg(code, a.end());
                if (rhs != null) {
                    return fromExpr(rhs, code, schema, depth + 1);
                }
            }
        }
        return null;
    }
}
