package com.testmanager.analyzer.ontology;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.data.ParamSchemaBuilder;
import com.testmanager.analyzer.testgen.fact.FactCollector;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor;
import com.testmanager.analyzer.testgen.gen.BranchHintExtractor.BranchHint;
import com.testmanager.analyzer.testgen.sql.SqlPrep;

/**
 * Business rules of a RUN (TB_BUSINESS_RULE, docs/ontology 02): the comparisons of an input that cases are made from, for every flow of the
 * analysis and not only the confirmed ones, and which test cases satisfy them with their input (INF-TC-13).
 */
final class BusinessRules {

    /** Methods and conditions read per flow; a flow with more is marked (LIMIT), its rules are not all of them. */
    static final int MAX_METHODS = 200;
    static final int MAX_CONDITIONS = 100;
    /** The kind kept when one comparison was found in several places, the one saying most first. */
    private static final List<String> KINDS = List.of("ALLOWED", "REJECTED", "THRESHOLD", "CODE", "CONDITIONAL", "DYN_SQL");

    private BusinessRules() {
    }

    record Rule(String kind, String path, String op, String value, Integer stepSeq, String text) {
        boolean ignoreCase() {
            return text != null && text.matches("(?s).*(?:IgnoreCase|toUpperCase|toLowerCase).*");
        }

        /** A value out of a list of values, not a limit of a range. */
        boolean code() {
            return !"THRESHOLD".equals(kind);
        }
    }

    private record Method(String cls, String name, String snippet, String file, Integer line) {
    }

    private record Statement(TestGenFacts.Sql sql, String file, Integer line, Collection<String> binds) {
    }

    /** The conditions of a flow; limited: there are more than were read. */
    private record Found(Flow flow, List<Rule> rules, List<TestGenFacts.Step> steps, Map<String, Statement> statements, Set<String> columns, boolean limited) {
    }

    private record Flow(long id, String hash, Long entry) {
    }

    /** The comparisons as rules: an input, an operator and a value. "Is it empty" and steps of a validator are none. */
    static List<Rule> rules(Collection<BranchHint> hints) {
        Map<String, Rule> m = new LinkedHashMap<>();
        for (BranchHint h : hints) {
            if (h.path() == null || h.op() == null || h.value() == null || h.value().isBlank() || !KINDS.contains(h.kind())) {
                continue;
            }
            Rule r = new Rule(h.kind(), h.path(), h.op(), Texts.cut(h.value().strip(), 200), h.stepSeq(), h.text());
            m.merge(r.path() + "|" + r.op() + "|" + r.value(), r, (a, b) -> KINDS.indexOf(a.kind()) <= KINDS.indexOf(b.kind()) ? a : b);
        }
        return new ArrayList<>(m.values());
    }

    /** Whether the input of a test case makes the condition true; null when it has no value there. One matching element of a list is enough. */
    static Boolean satisfied(Rule r, Object input) {
        List<Object> values = new ArrayList<>();
        collect(input, r.path(), values);
        return values.isEmpty() ? null : values.stream().anyMatch(v -> holds(r, String.valueOf(v)));
    }

    /** Where the input lies at the limit of a comparison by size: on it (0), one below or above it; null elsewhere. */
    static Integer edge(Rule r, Object input) {
        BigDecimal limit = number(r.value());
        if (limit == null || !r.op().startsWith("<") && !r.op().startsWith(">")) {
            return null;
        }
        List<Object> values = new ArrayList<>();
        collect(input, r.path(), values);
        for (Object v : values) {
            BigDecimal d = number(String.valueOf(v));
            if (d != null && d.subtract(limit).abs().compareTo(BigDecimal.ONE) <= 0 && d.subtract(limit).stripTrailingZeros().scale() <= 0) {
                return d.subtract(limit).intValue();
            }
        }
        return null;
    }

    private static void collect(Object at, String path, List<Object> out) {
        if (at instanceof Collection<?> c) {
            c.forEach(x -> collect(x, path, out));
        } else if (path.isEmpty()) {
            if (at != null) {
                out.add(at);
            }
        } else if (at instanceof Map<?, ?> m) {
            if (m.containsKey(path)) {
                collect(m.get(path), "", out);
                return;
            }
            int dot = path.indexOf('.');
            String head = (dot < 0 ? path : path.substring(0, dot)).replace("[]", "").replaceAll("\\[\\d+]", "");
            collect(m.get(head), dot < 0 ? "" : path.substring(dot + 1), out);
        }
    }

    private static boolean holds(Rule r, String actual) {
        BigDecimal a = number(actual);
        BigDecimal b = number(r.value());
        boolean same = a != null && b != null ? a.compareTo(b) == 0 : r.ignoreCase() ? actual.equalsIgnoreCase(r.value()) : actual.equals(r.value());
        if ("=".equals(r.op()) || "==".equals(r.op())) {
            return same;
        }
        if ("!=".equals(r.op())) {
            return !same;
        }
        if (a == null || b == null) {
            return false;
        }
        int c = a.compareTo(b);
        return switch (r.op()) {
            case ">" -> c > 0;
            case ">=" -> c >= 0;
            case "<" -> c < 0;
            case "<=" -> c <= 0;
            default -> false;
        };
    }

    private static BigDecimal number(String s) {
        try {
            return new BigDecimal(s.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** sanctnSttusCdId → SANCTN_STTUS_CD_ID. */
    static String columnName(String path) {
        String last = path.substring(path.lastIndexOf('.') + 1).replace("[]", "");
        return last.contains("_") ? last.toUpperCase(Locale.ROOT) : last.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
    }

    /** The line of the method the condition is on; the first one of the method when it cannot be told. */
    static Integer line(String snippet, Integer begin, String text) {
        if (snippet == null || begin == null || text == null || text.isBlank()) {
            return begin;
        }
        String[] lines = snippet.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains(text)) {
                return begin + i;
            }
        }
        return begin;
    }

    // ------------------------------------------------------------------ storing

    /** Makes the rules of the backend RUN again; part of the transaction of a load. */
    static Map<String, Object> store(NamedParameterJdbcTemplate jdbc, String system, long be, Long fe) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be).addValue("sys", system).addValue("fe", fe, java.sql.Types.NUMERIC);
        Map<Long, Method> methods = new HashMap<>();
        jdbc.query("SELECT METHOD_ID, CLASS_FQN, METHOD_NAME, FILE_PATH, BEGIN_LINE, CODE_SNIPPET FROM TB_SRC_METHOD WHERE RUN_ID = :be", p, rs -> {
            methods.put(rs.getLong(1), new Method(rs.getString(2), rs.getString(3), rs.getString(6), rs.getString(4), rs.getObject(5) == null ? null : rs.getInt(5)));
        });
        Map<Long, List<TestGenFacts.Param>> params = new HashMap<>();
        jdbc.query("SELECT p.METHOD_ID, p.PARAM_SEQ, p.PARAM_NAME, p.PARAM_TYPE, p.PARAM_TYPE_FQN, p.INPUT_SOURCE, p.SOURCE_NAME, p.REQUIRED_YN, JSON_SERIALIZE(p.ANNOTATIONS_JSON RETURNING CLOB) FROM TB_METHOD_PARAM p"
                + " JOIN TB_ANALYSIS_FLOW f ON f.RUN_ID = :be AND f.ENTRY_METHOD_ID = p.METHOD_ID WHERE p.RUN_ID = :be ORDER BY p.METHOD_ID, p.PARAM_SEQ", p, rs -> {
            params.computeIfAbsent(rs.getLong(1), k -> new ArrayList<>()).add(new TestGenFacts.Param(rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7),
                    "Y".equals(rs.getString(8)), maps(rs.getString(9))));
        });
        Map<String, List<TestGenFacts.Field>> types = types(jdbc, p);
        Map<Long, Statement> sqls = new HashMap<>();
        jdbc.query("SELECT SQL_STMT_ID, SQL_KEY, STMT_TYPE, STATIC_SQL, DYNAMIC_YN, HAS_DOLLAR_YN, JSON_SERIALIZE(DYNAMIC_TAGS_JSON RETURNING CLOB), FILE_PATH, BEGIN_LINE FROM TB_SQL_STMT WHERE RUN_ID = :be", p, rs -> {
            sqls.put(rs.getLong(1), new Statement(new TestGenFacts.Sql(rs.getString(2), rs.getString(3), rs.getString(4), "Y".equals(rs.getString(5)), "Y".equals(rs.getString(6)), rs.getString(7)), rs.getString(8),
                    rs.getObject(9) == null ? null : rs.getInt(9), rs.getString(4) == null ? List.of() : SqlPrep.of(rs.getString(4)).binds().values()));
        });
        Map<Long, Set<String>> columns = new HashMap<>(); // statement → TABLE|COLUMN
        jdbc.query("SELECT DISTINCT SQL_STMT_ID, TABLE_NAME, COLUMN_NAME FROM TB_SQL_COLUMN_USE WHERE RUN_ID = :be AND RESOLVE_STATUS <> 'AMBIGUOUS' AND COLUMN_NAME <> '*' AND TABLE_NAME <> '?'", p, rs -> {
            columns.computeIfAbsent(rs.getLong(1), k -> new LinkedHashSet<>()).add(rs.getString(2) + "|" + rs.getString(3));
        });
        Map<Long, List<TestGenFacts.UiCall>> screens = screens(jdbc, p);
        Map<String, Map<String, Object>> inputs = new LinkedHashMap<>(); // flow hash → TC → input
        jdbc.query("SELECT TRIM(s.FLOW_KEY_HASH), t.TC_ID, JSON_SERIALIZE(t.INPUT_PARAM_JSON RETURNING CLOB) FROM TEST_CASE_STEP t JOIN TEST_CASE_SPEC c ON c.TC_ID = t.TC_ID"
                + " JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID WHERE s.PROJECT_CODE = :sys AND t.INPUT_PARAM_JSON IS NOT NULL ORDER BY t.TC_ID, t.STEP_SEQ", p, rs -> {
            Object v = JsonUtil.parse(rs.getString(3));
            if (v != null) {
                inputs.computeIfAbsent(rs.getString(1), k -> new LinkedHashMap<>()).putIfAbsent(rs.getString(2), v);
            }
        });

        jdbc.update("DELETE FROM TB_BUSINESS_RULE WHERE RUN_ID = :be", p);
        List<MapSqlParameterSource> rows = new ArrayList<>();
        List<MapSqlParameterSource> links = new ArrayList<>();
        int limited = 0;
        // reading the conditions takes the time, and one flow needs nothing of another
        List<Found> all = flows(jdbc, p, methods, sqls).parallelStream().map(x -> {
            Flow flow = x.flow();
            List<TestGenFacts.Step> steps = x.steps();
            TestGenFacts f = new TestGenFacts();
            f.setEntryMethodId(flow.entry());
            f.setParams(params.getOrDefault(flow.entry(), List.of()));
            f.setTypeFields(types);
            f.setSteps(steps);
            f.setUiCalls(screens.getOrDefault(flow.entry(), List.of()));
            Set<Long> ids = new LinkedHashSet<>();
            ids.add(flow.entry());
            steps.stream().map(TestGenFacts.Step::methodId).filter(java.util.Objects::nonNull).forEach(ids::add);
            ids.stream().limit(MAX_METHODS).filter(i -> methods.containsKey(i) && methods.get(i).snippet() != null).forEach(i -> f.getSnippets().put(i, methods.get(i).snippet()));
            Set<String> binds = new LinkedHashSet<>();
            Set<String> cols = new LinkedHashSet<>();
            Map<String, Statement> byKey = new HashMap<>();
            for (Long id : x.statements()) {
                Statement s = sqls.get(id);
                f.getSqls().put(s.sql().sqlKey(), s.sql());
                byKey.put(s.sql().sqlKey(), s);
                cols.addAll(columns.getOrDefault(id, Set.of()));
                binds.addAll(s.binds());
            }
            ParamSchema schema = ParamSchemaBuilder.build(f, binds);
            if (schema.nodes().isEmpty()) {
                return new Found(flow, List.of(), List.of(), Map.of(), Set.of(), false); // no input: nothing a test case could choose
            }
            List<BranchHint> hints = BranchHintExtractor.extract(f, schema, MAX_CONDITIONS);
            boolean more = ids.size() > MAX_METHODS || hints.stream().filter(h -> List.of("CODE", "ALLOWED", "REJECTED", "CONDITIONAL", "THRESHOLD").contains(h.kind())).count() >= MAX_CONDITIONS;
            return new Found(flow, rules(hints), steps, byKey, cols, more);
        }).toList();
        for (Found x : all) {
            Flow flow = x.flow();
            String cls = methods.containsKey(flow.entry()) ? methods.get(flow.entry()).cls() : "?";
            Map<Integer, TestGenFacts.Step> bySeq = new HashMap<>();
            x.steps().forEach(s -> bySeq.put(s.stepSeq(), s));
            for (Rule r : x.rules()) {
                TestGenFacts.Step step = r.stepSeq() == null ? null : bySeq.get(r.stepSeq());
                Statement st = "DYN_SQL".equals(r.kind()) && step != null ? x.statements().get(step.sqlKey()) : null;
                Method m = methods.get(step == null || step.methodId() == null ? flow.entry() : step.methodId());
                List<String> same = r.code() ? x.columns().stream().filter(c -> c.endsWith("|" + columnName(r.path()))).toList() : List.of();
                rows.add(row(be, rows.size() + 1, flow.id(), r.kind(), r.path(), r.op(), r.value()).addValue("g", r.code() ? Texts.cut(cls + "|" + r.path(), 1000) : null)
                        .addValue("t", same.size() == 1 ? same.get(0).substring(0, same.get(0).indexOf('|')) : null).addValue("c", same.size() == 1 ? same.get(0).substring(same.get(0).indexOf('|') + 1) : null)
                        .addValue("file", st != null ? st.file() : m == null ? null : m.file()).addValue("line", st != null ? st.line() : m == null ? null : line(m.snippet(), m.line(), r.text()))
                        .addValue("text", Texts.cut(r.text(), 400)));
                inputs.getOrDefault(flow.hash(), Map.of()).forEach((tc, input) -> {
                    Boolean ok = satisfied(r, input);
                    if (ok != null) {
                        links.add(new MapSqlParameterSource("r", be).addValue("s", rows.size()).addValue("tc", tc).addValue("v", ok ? "SATISFIED" : "VIOLATED").addValue("e", edge(r, input), java.sql.Types.NUMERIC));
                    }
                });
            }
            if (x.limited()) {
                rows.add(row(be, rows.size() + 1, flow.id(), "LIMIT", "-", "-", "-"));
                limited++;
            }
        }
        batch(jdbc, "INSERT INTO TB_BUSINESS_RULE (RUN_ID, RULE_SEQ, FLOW_ID, RULE_KIND, PARAM_PATH, OP, RULE_VALUE, CODE_GROUP, TABLE_NAME, COLUMN_NAME, FILE_PATH, LINE_NO, RULE_TEXT)"
                + " VALUES (:r, :s, :f, :k, :p, :o, :v, :g, :t, :c, :file, :line, :text)", rows);
        batch(jdbc, "INSERT INTO TB_BUSINESS_RULE_TC (RUN_ID, RULE_SEQ, TC_ID, RESULT, EDGE) VALUES (:r, :s, :tc, :v, :e)", links);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("rules", rows.size() - limited);
        out.put("testCaseLinks", links.size());
        out.put("limitedFlows", limited);
        return out;
    }

    private static MapSqlParameterSource row(long run, int seq, long flow, String kind, String path, String op, String value) {
        return new MapSqlParameterSource("r", run).addValue("s", seq).addValue("f", flow).addValue("k", kind).addValue("p", Texts.cut(path, 500)).addValue("o", "==".equals(op) ? "=" : op).addValue("v", value)
                .addValue("g", null, java.sql.Types.VARCHAR).addValue("t", null, java.sql.Types.VARCHAR).addValue("c", null, java.sql.Types.VARCHAR).addValue("file", null, java.sql.Types.VARCHAR)
                .addValue("line", null, java.sql.Types.NUMERIC).addValue("text", null, java.sql.Types.VARCHAR);
    }

    static void batch(NamedParameterJdbcTemplate jdbc, String sql, List<MapSqlParameterSource> rows) {
        for (int i = 0; i < rows.size(); i += 1000) {
            jdbc.batchUpdate(sql, rows.subList(i, Math.min(rows.size(), i + 1000)).toArray(MapSqlParameterSource[]::new));
        }
    }

    private record Steps(Flow flow, List<TestGenFacts.Step> steps, Set<Long> statements) {
    }

    /** The flows with their steps in order. */
    private static List<Steps> flows(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p, Map<Long, Method> methods, Map<Long, Statement> sqls) {
        Map<Long, Flow> flows = new LinkedHashMap<>();
        jdbc.query("SELECT FLOW_ID, TRIM(FLOW_KEY_HASH), ENTRY_METHOD_ID FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be AND ENTRY_METHOD_ID IS NOT NULL ORDER BY FLOW_ID", p, rs -> {
            flows.put(rs.getLong(1), new Flow(rs.getLong(1), rs.getString(2), rs.getLong(3)));
        });
        Map<Long, List<TestGenFacts.Step>> steps = new HashMap<>();
        Map<Long, Set<Long>> statements = new HashMap<>();
        jdbc.query("SELECT FLOW_ID, STEP_SEQ, METHOD_ID, SQL_STMT_ID FROM RAW_METHOD_MATRIX WHERE RUN_ID = :be ORDER BY FLOW_ID, STEP_SEQ", p, rs -> {
            long flow = rs.getLong(1);
            Long m = rs.getObject(3) == null ? null : rs.getLong(3);
            Statement s = rs.getObject(4) == null ? null : sqls.get(rs.getLong(4));
            Method x = m == null ? null : methods.get(m);
            if (s != null) {
                statements.computeIfAbsent(flow, k -> new LinkedHashSet<>()).add(rs.getLong(4));
            }
            steps.computeIfAbsent(flow, k -> new ArrayList<>()).add(new TestGenFacts.Step(rs.getInt(2), rs.getInt(2), null, null, 0, m, x == null ? null : x.cls(), x == null ? null : x.name(), null, null,
                    s == null ? null : s.sql().sqlKey(), s == null ? null : s.sql().stmtType(), List.of(), null, null, false, null, null, null));
        });
        return flows.values().stream().map(f -> new Steps(f, steps.getOrDefault(f.id(), List.of()), statements.getOrDefault(f.id(), Set.of()))).toList();
    }

    /** Fields of every type of the RUN, inherited ones included. */
    private static Map<String, List<TestGenFacts.Field>> types(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        Map<String, List<TestGenFacts.Field>> types = new LinkedHashMap<>();
        Map<String, String> superOf = new HashMap<>();
        jdbc.query("SELECT TYPE_FQN, FIELD_SEQ, FIELD_NAME, JSON_NAME, FIELD_TYPE, FIELD_TYPE_FQN, COLLECTION_YN, ELEMENT_TYPE_FQN, JSON_SERIALIZE(ANNOTATIONS_JSON RETURNING CLOB), SUPER_FQN FROM TB_TYPE_FIELD"
                + " WHERE RUN_ID = :be ORDER BY TYPE_FQN, FIELD_SEQ", p, rs -> {
            String t = rs.getString(1);
            types.computeIfAbsent(t, k -> new ArrayList<>()).add(new TestGenFacts.Field(t, rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), "Y".equals(rs.getString(7)), rs.getString(8),
                    maps(rs.getString(9)), null));
            if (rs.getString(10) != null && !rs.getString(10).isBlank()) {
                superOf.putIfAbsent(t, rs.getString(10));
            }
        });
        FactCollector.mergeInherited(types, superOf);
        return types;
    }

    /** Entry method → its screen calls with the parameters they give: the keys of a Map parameter are known from them. */
    private static Map<Long, List<TestGenFacts.UiCall>> screens(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        Map<Long, Map<Long, TestGenFacts.UiCall>> calls = new HashMap<>();
        jdbc.query("SELECT c.TARGET_METHOD_ID, c.CALL_ID, c.SCREEN_ID, b.PARAM_NAME, b.VALUE_SOURCE, b.ELEMENT_ID FROM TB_FE_API_CALL c JOIN TB_FE_PARAM_BINDING b ON b.CALL_ID = c.CALL_ID WHERE c.RUN_ID = :fe"
                + " AND c.MATCH_STATUS = 'MATCHED' AND c.TARGET_METHOD_ID IS NOT NULL AND b.PARAM_NAME IS NOT NULL AND (b.VALUE_SOURCE <> 'UNKNOWN' OR b.ELEMENT_ID IS NOT NULL)"
                + " ORDER BY CASE WHEN c.EVENT_ID IS NULL THEN 1 ELSE 0 END, c.CALL_ID, b.PARAM_SEQ", p, rs -> {
            long id = rs.getLong(2);
            long screen = rs.getLong(3);
            String name = rs.getString(4);
            Long element = rs.getObject(6) == null ? null : rs.getLong(6);
            calls.computeIfAbsent(rs.getLong(1), k -> new LinkedHashMap<>()).computeIfAbsent(id, k -> new TestGenFacts.UiCall(id, screen, null, null, null, null, null, List.of(), null, null, new LinkedHashMap<>()))
                    .bindings().putIfAbsent(name, new TestGenFacts.Binding(name, rs.getString(5), null, null, element, null, null, null, null, false, null, null, List.of(), null));
        });
        Map<Long, List<TestGenFacts.UiCall>> out = new HashMap<>();
        calls.forEach((m, c) -> out.put(m, new ArrayList<>(c.values())));
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> maps(String json) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : JsonUtil.toList(json)) {
            if (o instanceof Map<?, ?> m) {
                out.add((Map<String, Object>) m);
            }
        }
        return out;
    }
}
