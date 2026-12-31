package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;

/**
 * What a change means for the behaviour (TB_CHANGE_MEANING, docs/ontology 07 INF-CHG-01–04): the text before and after is compared for limits,
 * inputs, states and external calls. What shows none of them has no row and stays 분류 불가: nothing is guessed. A new or removed method has
 * nothing to compare with. What only the analyzer changed (CHANGE_ORIGIN ANALYZER) is no change of the source and left out, as in the ontology.
 */
final class ChangeMeaning {

    static final String THRESHOLD = "THRESHOLD";
    static final String INPUT = "INPUT";
    static final String STATE = "STATE";
    static final String EXTERNAL = "EXTERNAL";
    private static final Map<String, String> RULE = Map.of(THRESHOLD, "INF-CHG-01", INPUT, "INF-CHG-02", STATE, "INF-CHG-03", EXTERNAL, "INF-CHG-04");

    private static final Pattern COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|(?<!:)//[^\\n]*");
    private static final String STATE_NAME = "\\b[\\w.]*(?i:status|sttus|state(?!ment)|stts)\\w*(?:\\(\\))?";
    private static final String JAVA_VALUE = "(?:\"[A-Za-z0-9_\\-가-힣 ]{1,40}\"|\\b[A-Z]\\w*\\.[A-Z][A-Z0-9_]+\\b)";
    /** A state compared with a value, in either order or with a list of values, or set to one. */
    private static final List<Pattern> JAVA_STATE = List.of(
            Pattern.compile(STATE_NAME + "\\s*(?:==|!=)\\s*(" + JAVA_VALUE + ")"), Pattern.compile("(" + JAVA_VALUE + ")\\s*(?:==|!=)\\s*" + STATE_NAME),
            Pattern.compile("(" + JAVA_VALUE + ")\\.equals(?:IgnoreCase)?\\(\\s*" + STATE_NAME), Pattern.compile(STATE_NAME + "\\.equals(?:IgnoreCase)?\\(\\s*(" + JAVA_VALUE + ")"),
            Pattern.compile("\\.of\\(((?:\\s*" + JAVA_VALUE + "\\s*,?)+)\\)\\s*\\.contains\\(\\s*" + STATE_NAME),
            Pattern.compile("\\bset\\w*(?i:status|sttus|state(?!ment)|stts)\\w*\\(\\s*(" + JAVA_VALUE + ")"), Pattern.compile("\\w*(?i:status|sttus|state(?!ment)|stts)\\w*\\s*=\\s*(" + JAVA_VALUE + ")"));
    private static final Pattern VALUE = Pattern.compile(JAVA_VALUE);
    private static final String LITERAL = "'[^']*'|-?\\d+(?:\\.\\d+)?";
    private static final Pattern SQL_STATE = Pattern.compile("(?i)\\b(\\w*(?:status|sttus|state|stts)\\w*)\\s*(=|<>|!=|(?:not\\s+)?in\\s*\\()\\s*((?:" + LITERAL + ")(?:\\s*,\\s*(?:" + LITERAL + "))*)");
    private static final Pattern SQL_LIMIT = Pattern.compile("(?i)\\b([a-z]\\w*)\\s*(<=|>=|<(?!>)|(?<!<)>)\\s*(" + LITERAL + ")");
    private static final Set<String> INPUT_ELEMENTS = Set.of("INPUT", "SELECT", "TEXTAREA", "CHECK", "RADIO");
    private static final Pattern INPUT_DETAIL = Pattern.compile("필수|길이|형식|타입|종류");

    private ChangeMeaning() {
    }

    record Meaning(String type, String reason) {
        String ruleId() {
            return RULE.get(type);
        }
    }

    // ------------------------------------------------------------------ comparing

    /** INF-CHG-01, 03: an input compared before and after, with other values or operators. before/after: input → "op value". */
    static List<Meaning> comparisons(Map<String, Set<String>> before, Map<String, Set<String>> after) {
        List<Meaning> l = new ArrayList<>();
        for (Map.Entry<String, Set<String>> e : new TreeMap<>(before).entrySet()) {
            Set<String> now = after.get(e.getKey());
            if (now != null && !now.equals(e.getValue())) {
                l.add(new Meaning(TestTechniques.state(e.getKey()) ? STATE : THRESHOLD, e.getKey() + ": " + diff(e.getValue(), now)));
            }
        }
        return l;
    }

    /** The values a state is compared with or set to in Java. */
    static Set<String> states(String source) {
        Set<String> out = new TreeSet<>();
        if (source == null) {
            return out;
        }
        String code = COMMENT.matcher(source).replaceAll(" ");
        for (Pattern p : JAVA_STATE) {
            p.matcher(code).results().forEach(r -> VALUE.matcher(r.group(1)).results().forEach(v -> out.add(v.group().replace("\"", ""))));
        }
        return out;
    }

    /** Comparisons of a column with a fixed value in SQL. state: with a state column (=, IN), otherwise by size. */
    static Map<String, Set<String>> literals(String sql, boolean state) {
        Map<String, Set<String>> out = new HashMap<>();
        if (sql != null) {
            Matcher m = (state ? SQL_STATE : SQL_LIMIT).matcher(sql.replaceAll("(?s)/\\*.*?\\*/|--[^\\n]*", " "));
            while (m.find()) {
                out.computeIfAbsent(m.group(1).toUpperCase(java.util.Locale.ROOT), k -> new TreeSet<>()).add(m.group(2).replaceAll("[\\s(]+", " ").strip().toUpperCase(java.util.Locale.ROOT) + " "
                        + m.group(3).replaceAll("\\s+", ""));
            }
        }
        return out;
    }

    static List<Meaning> sql(String before, String after) {
        List<Meaning> l = new ArrayList<>();
        Map<String, Set<String>> was = literals(before, true);
        Map<String, Set<String>> now = literals(after, true);
        Set<String> columns = new TreeSet<>(was.keySet());
        columns.addAll(now.keySet());
        for (String c : columns) {
            if (!was.getOrDefault(c, Set.of()).equals(now.getOrDefault(c, Set.of()))) {
                l.add(new Meaning(STATE, c + ": " + diff(was.getOrDefault(c, Set.of()), now.getOrDefault(c, Set.of()))));
            }
        }
        l.addAll(comparisons(literals(before, false), literals(after, false)));
        return l;
    }

    static String diff(Collection<String> before, Collection<String> after) {
        List<String> gone = before.stream().filter(x -> !after.contains(x)).toList();
        List<String> come = after.stream().filter(x -> !before.contains(x)).toList();
        return (gone.isEmpty() ? "" : "없어짐 " + String.join(" / ", gone)) + (gone.isEmpty() || come.isEmpty() ? "" : ", ") + (come.isEmpty() ? "" : "생김 " + String.join(" / ", come));
    }

    /** One meaning once, with all of its reasons. */
    static List<Meaning> merged(List<Meaning> l) {
        Map<String, Set<String>> m = new LinkedHashMap<>();
        l.forEach(x -> m.computeIfAbsent(x.type(), k -> new LinkedHashSet<>()).add(x.reason()));
        return m.entrySet().stream().map(e -> new Meaning(e.getKey(), Texts.cut(String.join("; ", e.getValue()), 1000))).toList();
    }

    // ------------------------------------------------------------------ storing

    private record Change(long id, String type, String how, Long obj, Long base, String detail, Map<String, Object> more) {
    }

    private record Source(String text, String file, int from, int to) {
    }

    /** Makes the meanings of the changes of the pair again, and which flows have which change inside. */
    static Map<String, Object> store(NamedParameterJdbcTemplate jdbc, String system, long be, Long fe) {
        MapSqlParameterSource p = FlowRisk.runs(be, fe);
        jdbc.update("DELETE FROM TB_CHANGE_MEANING WHERE RUN_ID IN (:be, :fe)", p);
        jdbc.update("DELETE FROM TB_FLOW_CHANGE WHERE RUN_ID = :be", p);
        Map<String, Object> out = new LinkedHashMap<>();
        List<Change> changes = new ArrayList<>();
        Map<Long, Long> runOf = new HashMap<>();
        jdbc.query("SELECT CHG_ID, OBJ_TYPE, CHANGE_TYPE, OBJ_ID, BASE_OBJ_ID, DETAIL, JSON_SERIALIZE(DETAIL_JSON RETURNING CLOB), RUN_ID FROM TB_CHG_ITEM WHERE RUN_ID IN (:be, :fe) AND CHANGE_ORIGIN = 'SOURCE'"
                + " AND OBJ_TYPE IN ('METHOD', 'SQL', 'MEMBER', 'ELEMENT', 'ENTRY') ORDER BY CHG_ID", p, rs -> {
            changes.add(new Change(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getObject(4) == null ? null : rs.getLong(4), rs.getObject(5) == null ? null : rs.getLong(5), rs.getString(6),
                    rs.getString(7) == null ? Map.of() : JsonUtil.toMap(rs.getString(7))));
            runOf.put(rs.getLong(1), rs.getLong(8));
        });
        out.put("changes", changes.size());
        if (changes.isEmpty()) {
            return out;
        }
        List<Long> bases = jdbc.queryForList("SELECT BASE_RUN_ID FROM TB_CHG_RUN WHERE RUN_ID = :be AND STATUS = 'DONE' AND BASE_RUN_ID IS NOT NULL", p, Long.class);
        Long base = bases.isEmpty() ? null : bases.get(0);
        if (base != null && jdbc.queryForObject("SELECT COUNT(*) FROM TB_BUSINESS_RULE WHERE RUN_ID = :b", Map.of("b", base), Long.class) == 0) {
            BusinessRules.store(jdbc, system, base, FlowRisk.screensOf(jdbc, base));
        }
        p.addValue("base", base, java.sql.Types.NUMERIC);
        Map<Long, Source> methods = sources(jdbc, p, "SELECT METHOD_ID, CODE_SNIPPET, FILE_PATH, BEGIN_LINE, END_LINE FROM TB_SRC_METHOD WHERE METHOD_ID IN (SELECT OBJ_ID FROM TB_CHG_ITEM WHERE RUN_ID = :be AND CHANGE_ORIGIN = 'SOURCE' AND OBJ_TYPE = 'METHOD'"
                + " UNION SELECT BASE_OBJ_ID FROM TB_CHG_ITEM WHERE RUN_ID = :be AND CHANGE_ORIGIN = 'SOURCE' AND OBJ_TYPE = 'METHOD')");
        // the rules of a dynamic SQL are kept with the first line of the statement
        Map<Long, Source> sqls = sources(jdbc, p, "SELECT SQL_STMT_ID, STATIC_SQL, FILE_PATH, BEGIN_LINE, BEGIN_LINE FROM TB_SQL_STMT WHERE SQL_STMT_ID IN (SELECT OBJ_ID FROM TB_CHG_ITEM WHERE RUN_ID = :be AND CHANGE_ORIGIN = 'SOURCE' AND OBJ_TYPE = 'SQL'"
                + " UNION SELECT BASE_OBJ_ID FROM TB_CHG_ITEM WHERE RUN_ID = :be AND CHANGE_ORIGIN = 'SOURCE' AND OBJ_TYPE = 'SQL')");
        Map<String, List<Object[]>> was = rules(jdbc, p, "base", "be");
        Map<String, List<Object[]>> now = rules(jdbc, p, "be", "base");
        Map<Long, Set<String>> external = names(jdbc, p, "SELECT CALLER_METHOD_ID, CALLEE_NAME FROM TB_METHOD_CALL WHERE RUN_ID IN (:be, :base) AND CALL_KIND IN ('HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF')");
        Map<Long, Set<String>> inputs = names(jdbc, p, "SELECT x.METHOD_ID, NVL(x.SOURCE_NAME, x.PARAM_NAME) || ' ' || x.PARAM_TYPE || CASE x.REQUIRED_YN WHEN 'Y' THEN ' 필수' END FROM TB_METHOD_PARAM x"
                + " JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID AND m.ENTRY_TYPE IS NOT NULL WHERE x.RUN_ID IN (:be, :base) AND x.INPUT_SOURCE IN ('PATH', 'QUERY', 'BODY', 'MODEL')");
        Map<Long, Set<String>> inputTypes = inputTypes(jdbc, p); // entry method → the types it reads its input into
        Set<String> anyInput = new HashSet<>();
        inputTypes.values().forEach(anyInput::addAll);

        List<MapSqlParameterSource> rows = new ArrayList<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (Change c : changes) {
            List<Meaning> l = new ArrayList<>();
            boolean both = c.obj() != null && c.base() != null;
            if ("METHOD".equals(c.type()) && both && methods.containsKey(c.obj()) && methods.containsKey(c.base())) {
                Source a = methods.get(c.base());
                Source b = methods.get(c.obj());
                l.addAll(comparisons(in(was, a, false), in(now, b, false)));
                Set<String> x = states(a.text());
                Set<String> y = states(b.text());
                if (!x.equals(y)) {
                    l.add(new Meaning(STATE, "상태값 " + diff(x, y)));
                }
                x = external.getOrDefault(c.base(), Set.of());
                y = external.getOrDefault(c.obj(), Set.of());
                if (!x.equals(y)) {
                    l.add(new Meaning(EXTERNAL, "대외 연계 호출 " + diff(x, y)));
                }
                x = inputs.getOrDefault(c.base(), Set.of());
                y = inputs.getOrDefault(c.obj(), Set.of());
                if (!x.equals(y)) {
                    l.add(new Meaning(INPUT, "API 입력 " + diff(x, y)));
                }
            } else if ("SQL".equals(c.type()) && both && sqls.containsKey(c.obj()) && sqls.containsKey(c.base())) {
                l.addAll(comparisons(in(was, sqls.get(c.base()), true), in(now, sqls.get(c.obj()), true)));
                l.addAll(sql(sqls.get(c.base()).text(), sqls.get(c.obj()).text()));
            } else if ("MEMBER".equals(c.type()) && member(c) && anyInput.contains(String.valueOf(c.more().get("type")))) {
                l.add(new Meaning(INPUT, "입력 항목 " + c.more().get("member") + " " + how(c.how())));
            } else if ("ELEMENT".equals(c.type()) && INPUT_ELEMENTS.contains(String.valueOf(c.more().get("elementType")))
                    && (!"MODIFIED".equals(c.how()) || c.detail() != null && INPUT_DETAIL.matcher(c.detail()).find())) {
                l.add(new Meaning(INPUT, "화면 입력 요소 " + ("MODIFIED".equals(c.how()) ? c.detail() : how(c.how()))));
            }
            for (Meaning m : merged(l)) {
                rows.add(new MapSqlParameterSource("r", runOf.get(c.id())).addValue("c", c.id()).addValue("m", m.type()).addValue("id", m.ruleId()).addValue("why", m.reason()));
                counts.merge(m.type(), 1, Integer::sum);
            }
        }
        BusinessRules.batch(jdbc, "INSERT INTO TB_CHANGE_MEANING (RUN_ID, CHG_ID, MEANING, RULE_ID, REASON) VALUES (:r, :c, :m, :id, :why)", rows);

        // which flows have the change: in a step, as the cause the impact analysis found (it also follows what is not a step; an old RUN keeps
        // the main cause only), and in the types its input is read into
        int links = jdbc.update("INSERT INTO TB_FLOW_CHANGE (FLOW_ID, CHG_ID, RUN_ID) SELECT x.FLOW_ID, c.CHG_ID, :be FROM TB_CHG_ITEM c JOIN RAW_METHOD_MATRIX x ON x.RUN_ID = :be"
                + " AND x.METHOD_ID = c.OBJ_ID WHERE c.RUN_ID = :be AND c.CHANGE_ORIGIN = 'SOURCE' AND c.OBJ_TYPE = 'METHOD' UNION SELECT x.FLOW_ID, c.CHG_ID, :be FROM TB_CHG_ITEM c JOIN RAW_METHOD_MATRIX x ON x.RUN_ID = :be"
                + " AND x.SQL_STMT_ID = c.OBJ_ID WHERE c.RUN_ID = :be AND c.CHANGE_ORIGIN = 'SOURCE' AND c.OBJ_TYPE = 'SQL'"
                + " UNION SELECT f.FLOW_ID, k.CHG_ID, :be FROM (SELECT OBJ_KEY, CAUSE_CHG_ID AS CHG_ID FROM TB_IMPACT_ITEM WHERE RUN_ID = :be AND OBJ_TYPE = 'ENTRY'"
                + " UNION SELECT i.OBJ_KEY, k.CHG_ID FROM TB_IMPACT_ITEM i JOIN TB_IMPACT_CAUSE k ON k.IMPACT_ID = i.IMPACT_ID WHERE i.RUN_ID = :be AND i.OBJ_TYPE = 'ENTRY') k"
                + " JOIN TB_CHG_ITEM c ON c.CHG_ID = k.CHG_ID AND c.CHANGE_ORIGIN = 'SOURCE' JOIN TB_ANALYSIS_FLOW f ON f.RUN_ID = :be AND f.FLOW_KEY = k.OBJ_KEY", p);
        Map<Long, Long> flows = new HashMap<>();
        jdbc.query("SELECT ENTRY_METHOD_ID, FLOW_ID FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be AND ENTRY_METHOD_ID IS NOT NULL", p, rs -> {
            flows.put(rs.getLong(1), rs.getLong(2));
        });
        List<MapSqlParameterSource> more = new ArrayList<>();
        changes.stream().filter(c -> "MEMBER".equals(c.type()) && member(c)).forEach(c -> inputTypes.forEach((entry, types) -> {
            if (flows.containsKey(entry) && types.contains(String.valueOf(c.more().get("type")))) {
                more.add(new MapSqlParameterSource("f", flows.get(entry)).addValue("c", c.id()).addValue("be", be));
            }
        }));
        BusinessRules.batch(jdbc, "INSERT INTO TB_FLOW_CHANGE (FLOW_ID, CHG_ID, RUN_ID) SELECT :f, :c, :be FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM TB_FLOW_CHANGE WHERE FLOW_ID = :f AND CHG_ID = :c)", more);
        out.put("meanings", counts);
        out.put("flowLinks", links + more.size());
        return out;
    }

    /** A record component or a field; imports and constructors say nothing about an input. */
    private static boolean member(Change c) {
        return "COMP".equals(c.more().get("kind")) || "FIELD".equals(c.more().get("kind"));
    }

    private static String how(String change) {
        return switch (change) {
            case "ADDED" -> "추가";
            case "REMOVED" -> "삭제";
            default -> "변경 (타입·검증 조건)";
        };
    }

    private static Map<Long, Source> sources(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p, String sql) {
        Map<Long, Source> m = new HashMap<>();
        jdbc.query(sql, p, rs -> {
            m.put(rs.getLong(1), new Source(rs.getString(2), rs.getString(3), rs.getInt(4), rs.getInt(5)));
        });
        return m;
    }

    private static Map<Long, Set<String>> names(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p, String sql) {
        Map<Long, Set<String>> m = new HashMap<>();
        jdbc.query(sql, p, rs -> {
            m.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getString(2));
        });
        return m;
    }

    /** File → rules [line, SQL or not, path, comparison] of the flows both RUNs have and read completely: a rule only one of them has would look like a change. */
    private static Map<String, List<Object[]>> rules(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p, String run, String other) {
        Map<String, List<Object[]>> m = new HashMap<>();
        jdbc.query("SELECT b.FILE_PATH, b.LINE_NO, b.RULE_KIND, b.PARAM_PATH, b.OP || ' ' || b.RULE_VALUE FROM TB_BUSINESS_RULE b JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = b.FLOW_ID WHERE b.RUN_ID = :" + run
                + " AND b.RULE_KIND <> 'LIMIT' AND b.LINE_NO IS NOT NULL AND EXISTS (SELECT 1 FROM TB_ANALYSIS_FLOW o WHERE o.RUN_ID = :" + other + " AND o.FLOW_KEY_HASH = f.FLOW_KEY_HASH)"
                + " AND f.FLOW_KEY_HASH NOT IN (SELECT y.FLOW_KEY_HASH FROM TB_BUSINESS_RULE x JOIN TB_ANALYSIS_FLOW y ON y.FLOW_ID = x.FLOW_ID WHERE x.RUN_ID IN (:be, :base) AND x.RULE_KIND = 'LIMIT')", p, rs -> {
            m.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(new Object[] {rs.getInt(2), "DYN_SQL".equals(rs.getString(3)), rs.getString(4), rs.getString(5)});
        });
        return m;
    }

    private static Map<String, Set<String>> in(Map<String, List<Object[]>> rules, Source s, boolean sql) {
        Map<String, Set<String>> m = new HashMap<>();
        for (Object[] r : rules.getOrDefault(s.file(), List.of())) {
            if ((Boolean) r[1] == sql && (Integer) r[0] >= s.from() && (Integer) r[0] <= s.to()) {
                m.computeIfAbsent((String) r[2], k -> new TreeSet<>()).add((String) r[3]);
            }
        }
        return m;
    }

    /** Entry method → the types of its request parameters and of their fields. */
    private static Map<Long, Set<String>> inputTypes(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        Map<String, Set<String>> fields = new HashMap<>();
        jdbc.query("SELECT DISTINCT TYPE_FQN, NVL(ELEMENT_TYPE_FQN, FIELD_TYPE_FQN), SUPER_FQN FROM TB_TYPE_FIELD WHERE RUN_ID IN (:be, :base)", p, rs -> {
            Set<String> s = fields.computeIfAbsent(rs.getString(1), k -> new HashSet<>());
            s.add(String.valueOf(rs.getString(2)));
            s.add(String.valueOf(rs.getString(3)));
        });
        Map<Long, Set<String>> out = new HashMap<>();
        jdbc.query("SELECT x.METHOD_ID, x.PARAM_TYPE_FQN FROM TB_METHOD_PARAM x JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID AND m.ENTRY_TYPE IS NOT NULL WHERE x.RUN_ID IN (:be, :base)"
                + " AND x.INPUT_SOURCE IN ('QUERY', 'BODY', 'MODEL') AND x.PARAM_TYPE_FQN IS NOT NULL", p, (RowCallbackHandler) rs -> {
            Set<String> seen = out.computeIfAbsent(rs.getLong(1), k -> new HashSet<>());
            List<String> todo = new ArrayList<>(List.of(rs.getString(2)));
            while (!todo.isEmpty()) {
                String t = todo.remove(todo.size() - 1);
                if (fields.containsKey(t) && seen.add(t)) {
                    todo.addAll(fields.get(t));
                }
            }
        });
        return out;
    }
}
