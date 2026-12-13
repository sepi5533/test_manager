package com.testmanager.analyzer.run;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.system.rule.AnalyzeRuleService;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;
import com.testmanager.analyzer.system.rule.RuleCatalog;
import com.testmanager.analyzer.system.rule.SettingsTree;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * The applied settings of a RUN and the key-by-key difference of two RUNs (system_info_manager 5.5, 화면 5-3). A RUN
 * from before phase 2 has no snapshot: its values are the current global settings with its OPTIONS_JSON (origin
 * LEGACY), which is only an approximation of what it ran with.
 */
@Service
public class RunSettingsView {

    public static final String LEGACY = "LEGACY";

    private final AnalysisRunMapper runs;
    private final EffectiveSettingsResolver resolver;

    public RunSettingsView(AnalysisRunMapper runs, EffectiveSettingsResolver resolver) {
        this.runs = runs;
        this.resolver = resolver;
    }

    public Map<String, Object> settings(long runId) {
        RunRecord r = run(runId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("projectCode", r.getProjectCode());
        out.put("sourceKind", r.getSourceKind());
        out.put("sourceId", r.getSourceId());
        out.put("snapshot", r.getSettingsJson() != null);
        if (r.getSettingsJson() != null) {
            out.putAll(AnalyzeRuleService.snapshotView(SettingsTree.parse(r.getSettingsJson()), r.getSettingsHash()));
        } else {
            ObjectNode snap = legacySnapshot(r);
            out.putAll(AnalyzeRuleService.snapshotView(snap, SettingsTree.hash(snap.get("values"))));
            out.put("message", "2차 이전 RUN이라 설정 스냅샷이 없습니다. 값은 2차 이전 전역값(cocm·GenericController·MS949 등) + 현재 전역 설정 + RUN 옵션으로 추정한 것입니다.");
        }
        return out;
    }

    /** Differences of two RUNs' settings; changed rows first. */
    public Map<String, Object> diff(long a, long b) {
        Map<String, Object> sa = settings(a);
        Map<String, Object> sb = settings(b);
        Map<String, Map<String, Object>> va = byKey(sa);
        Map<String, Map<String, Object>> vb = byKey(sb);
        List<Map<String, Object>> rows = new ArrayList<>();
        int changed = 0;
        for (RuleCatalog.Rule rule : RuleCatalog.all()) {
            Map<String, Object> x = va.get(rule.key());
            Map<String, Object> y = vb.get(rule.key());
            Object xv = x == null ? null : x.get("value");
            Object yv = y == null ? null : y.get("value");
            boolean diff = !Objects.equals(SettingsTree.hash(SettingsTree.node(xv)), SettingsTree.hash(SettingsTree.node(yv)));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", rule.key());
            m.put("label", rule.label());
            m.put("group", rule.group());
            m.put("a", xv);
            m.put("b", yv);
            m.put("originA", x == null ? null : x.get("origin"));
            m.put("originB", y == null ? null : y.get("origin"));
            m.put("changed", diff);
            if (diff) {
                changed++;
            }
            rows.add(m);
        }
        rows.sort((p, q) -> Boolean.compare((Boolean) q.get("changed"), (Boolean) p.get("changed")));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("a", head(sa));
        out.put("b", head(sb));
        out.put("total", rows.size());
        out.put("changed", changed);
        out.put("rows", rows);
        return out;
    }

    private ObjectNode legacySnapshot(RunRecord r) {
        AnalyzerProperties p = RunSettings.legacy(resolver.global(), r);
        ObjectNode tree = SettingsTree.toTree(p);
        JsonNodeFactory f = JsonNodeFactory.instance;
        ObjectNode snap = f.objectNode();
        snap.put("systemCode", r.getProjectCode());
        ObjectNode values = snap.putObject("values");
        ObjectNode origins = snap.putObject("origins");
        for (RuleCatalog.Rule rule : RuleCatalog.all()) {
            JsonNode v = SettingsTree.get(tree, rule.key());
            values.set(rule.key(), v == null ? f.nullNode() : v);
            origins.put(rule.key(), LEGACY);
        }
        return snap;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Map<String, Object>> byKey(Map<String, Object> s) {
        Map<String, Map<String, Object>> m = new LinkedHashMap<>();
        Object rows = s.get("values");
        if (rows instanceof List<?> l) {
            for (Object o : l) {
                Map<String, Object> row = (Map<String, Object>) o;
                m.put(String.valueOf(row.get("key")), row);
            }
        }
        return m;
    }

    private static Map<String, Object> head(Map<String, Object> s) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String k : List.of("runId", "projectCode", "sourceKind", "sourceId", "snapshot", "hash", "resolvedAt")) {
            m.put(k, s.get(k));
        }
        return m;
    }

    private RunRecord run(long runId) {
        RunRecord r = runs.findRun(runId);
        if (r == null) {
            throw new AnalyzerException(ErrorCode.API_004, "run " + runId + " not found");
        }
        return r;
    }
}
