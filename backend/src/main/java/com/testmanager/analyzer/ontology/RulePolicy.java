package com.testmanager.analyzer.ontology;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.impact.ImpactPropagator;

/** The rule versions in force and the policy values the impact rules run with (docs/ontology 07, 6장, 8장). */
@Component
public class RulePolicy {

    static final String DEPTH = "POL-IMP-01";
    static final String HUB = "POL-IMP-02";
    static final String MASS = "POL-IMP-03";
    static final String ITEMS = "POL-IMP-04";
    static final String SHARED = "POL-IMP-05";

    /** Values of the impact policies. */
    public record Settings(ImpactPropagator.Options options, int sharedScreens) {
        public static Settings defaults() {
            return of(Map.of());
        }

        /** Policy ID → value; what is missing keeps the value the code always had (version 1.0.0). */
        static Settings of(Map<String, Double> v) {
            ImpactPropagator.Options d = ImpactPropagator.Options.defaults();
            return new Settings(new ImpactPropagator.Options(v.getOrDefault(DEPTH, (double) d.maxDepth()).intValue(), v.getOrDefault(HUB, (double) d.hubCallers()).intValue(),
                    v.getOrDefault(MASS, d.massChangeRatio()), v.getOrDefault(ITEMS, (double) d.maxItems()).intValue()), v.getOrDefault(SHARED, 30d).intValue());
        }
    }

    /** What is in force: rule → version, code of the analyzer (R1, HUB) → rule, policy → value. */
    public record Active(Map<String, String> versions, Map<String, String> ruleOfCode, Map<String, Double> values) {
        public Settings settings() {
            return Settings.of(values);
        }

        /** Rule ID of a code of the analyzer, null for one that is not registered. */
        public String rule(String code) {
            return ruleOfCode.get(code);
        }

        public String version(String code) {
            String r = ruleOfCode.get(code);
            return r == null ? null : versions.get(r);
        }

        /** The policies a calculation ran with, to be kept with its result. */
        public Map<String, Object> policies() {
            Map<String, Object> m = new TreeMap<>();
            values.forEach((id, v) -> m.put(id, Map.of("version", versions.get(id), "value", v)));
            return m;
        }

        /** The same with one policy value replaced. */
        Settings with(String ruleId, double value) {
            Map<String, Double> v = new HashMap<>(values);
            v.put(ruleId, value);
            return Settings.of(v);
        }
    }

    private final NamedParameterJdbcTemplate jdbc;

    public RulePolicy(DataSource dataSource) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
    }

    public Active active() {
        Map<String, String> versions = new TreeMap<>();
        Map<String, String> codes = new HashMap<>();
        Map<String, Double> values = new TreeMap<>();
        jdbc.query("SELECT RULE_ID, VERSION, JSON_VALUE(DEFINITION_JSON, '$.legacyCode'), JSON_VALUE(DEFINITION_JSON, '$.value' RETURNING NUMBER), JSON_VALUE(DEFINITION_JSON, '$.domain')"
                + " FROM ONT_RULE_VERSION WHERE STATUS = 'ACTIVE'", Map.of(), rs -> {
            String id = rs.getString(1);
            versions.put(id, rs.getString(2));
            if (rs.getString(3) != null && "IMPACT".equals(rs.getString(5))) {
                codes.put(rs.getString(3), id);
            }
            double v = rs.getDouble(4);
            if (!rs.wasNull()) {
                values.put(id, v);
            }
        });
        return new Active(versions, codes, values);
    }

    /** The settings a stored calculation ran with: the policies of its summary, or the first version when it is older than the versions. */
    static Settings settingsOf(Map<String, Object> summary) {
        Map<String, Double> values = new HashMap<>();
        if (summary != null && summary.get("policies") instanceof Map<?, ?> p) {
            p.forEach((id, o) -> {
                if (o instanceof Map<?, ?> m && m.get("value") instanceof Number n) {
                    values.put(String.valueOf(id), n.doubleValue());
                }
            });
        }
        return Settings.of(values);
    }
}
