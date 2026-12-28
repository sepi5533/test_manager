package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.common.Texts;

/** The test design techniques (ISO/IEC/IEEE 29119-4) a business rule needs (TB_RULE_TECHNIQUE, docs/ontology 07 INF-TEC-01–04). */
final class TestTechniques {

    /** The fixed list of docs/ontology 02: code → name. */
    static final Map<String, String> NAMES = names();
    private static final Pattern STATE = Pattern.compile("(?i).*(status|sttus|state(?!ment)|stts).*");

    private TestTechniques() {
    }

    private static Map<String, String> names() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("EP", "동등 분할");
        m.put("BVA", "경계값 분석");
        m.put("DT", "결정 테이블");
        m.put("ST", "상태 전이");
        return m;
    }

    /** Names a state: sttusCdId, filter.status, STTUS_CD_ID; not "statement". */
    static boolean state(String name) {
        return name != null && STATE.matcher(name).matches();
    }

    /** place: file and line, where another input is compared too. */
    record Rule(String kind, String path, String op, String value, String place) {
    }

    record Need(String technique, String ruleId, String reason) {
    }

    /** @param combined another input is compared in the same condition @param writes the flow writes data, so a state decides what is done and not what is listed */
    static List<Need> needed(Rule r, boolean combined, boolean writes) {
        List<Need> l = new ArrayList<>();
        boolean size = r.op().startsWith("<") || r.op().startsWith(">");
        l.add(new Need("EP", "INF-TEC-01", size ? "입력 구간이 나뉨: " + r.path() + " " + r.op() + " " + r.value() : "허용값·분기값이 있음: " + r.path() + " " + r.op() + " " + r.value()));
        if (size) {
            l.add(new Need("BVA", "INF-TEC-02", "크기를 비교함: " + r.path() + " " + r.op() + " " + r.value()));
        }
        if ("CONDITIONAL".equals(r.kind()) || combined) {
            l.add(new Need("DT", "INF-TEC-03", "다른 조건과 함께 결과를 가름: " + r.path()));
        }
        if (writes && !size && state(r.path())) {
            l.add(new Need("ST", "INF-TEC-04", "데이터를 바꾸는 처리가 상태값에 따라 달라짐: " + r.path() + " " + r.op() + " " + r.value()));
        }
        return l;
    }

    /** Conditions that must hold together; "is it given" before a comparison is none. */
    static boolean together(String text) {
        return text != null && text.replaceAll("[\\w.()]+\\s*!=\\s*null\\s*&&", "").contains("&&");
    }

    /** Makes the needs of the rules of the RUN again. */
    static Map<String, Integer> store(NamedParameterJdbcTemplate jdbc, long be) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be);
        Set<Long> writing = new HashSet<>(jdbc.queryForList("SELECT DISTINCT x.FLOW_ID FROM RAW_METHOD_MATRIX x JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID WHERE x.RUN_ID = :be"
                + " AND s.STMT_TYPE IN ('INSERT', 'UPDATE', 'DELETE', 'MERGE')", p, Long.class));
        Map<Integer, Rule> rules = new LinkedHashMap<>();
        Map<Integer, Long> flowOf = new HashMap<>();
        Map<String, Set<String>> paths = new HashMap<>(); // flow and place → inputs compared there
        jdbc.query("SELECT RULE_SEQ, FLOW_ID, RULE_KIND, PARAM_PATH, OP, RULE_VALUE, FILE_PATH || ':' || LINE_NO || ':' || RULE_TEXT, RULE_TEXT FROM TB_BUSINESS_RULE WHERE RUN_ID = :be AND RULE_KIND <> 'LIMIT' ORDER BY RULE_SEQ", p, rs -> {
            Rule r = new Rule(rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7));
            rules.put(rs.getInt(1), r);
            flowOf.put(rs.getInt(1), rs.getLong(2));
            // the conditions of a dynamic SQL share one place but stand alone, and so do the checks of one line joined with ||
            if (!"DYN_SQL".equals(r.kind()) && together(rs.getString(8))) {
                paths.computeIfAbsent(rs.getLong(2) + "|" + r.place(), k -> new HashSet<>()).add(r.path());
            }
        });
        List<MapSqlParameterSource> rows = new ArrayList<>();
        Map<String, Integer> counts = new TreeMap<>();
        rules.forEach((seq, r) -> {
            long flow = flowOf.get(seq);
            for (Need n : needed(r, paths.getOrDefault(flow + "|" + r.place(), Set.of()).size() > 1, writing.contains(flow))) {
                rows.add(new MapSqlParameterSource("be", be).addValue("s", seq).addValue("t", n.technique()).addValue("r", n.ruleId()).addValue("why", Texts.cut(n.reason(), 500)));
                counts.merge(n.technique(), 1, Integer::sum);
            }
        });
        jdbc.update("DELETE FROM TB_RULE_TECHNIQUE WHERE RUN_ID = :be", p);
        BusinessRules.batch(jdbc, "INSERT INTO TB_RULE_TECHNIQUE (RUN_ID, RULE_SEQ, TECHNIQUE, RULE_ID, REASON) VALUES (:be, :s, :t, :r, :why)", rows);
        return counts;
    }
}
