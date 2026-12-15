package com.testmanager.analyzer.testgen.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.userflow.HitlException;

/**
 * Validates or confirms many scenarios in one request. Each scenario goes through the single-item path in its own
 * transaction, so one failure (errors, unacknowledged warnings, wrong state, missing review) never undoes the others.
 */
@Service
public class ScenarioBulkService {

    static final int MAX = 500;

    private final TestSpecService specs;

    public ScenarioBulkService(TestSpecService specs) {
        this.specs = specs;
    }

    public Map<String, Object> validate(Map<String, Object> body) {
        List<Map<String, Object>> items = new ArrayList<>();
        int ok = 0, warn = 0, err = 0, failed = 0;
        for (String id : ids(body)) {
            Map<String, Object> r = item(id);
            try {
                Map<String, Object> v = specs.validate(id);
                int e = count(v.get("errorCount")), w = count(v.get("warningCount"));
                r.put("errorCount", e);
                r.put("warningCount", w);
                r.put("result", e > 0 ? "ERROR" : w > 0 ? "WARNING" : "OK");
                if (e > 0) err++; else if (w > 0) warn++; else ok++;
            } catch (RuntimeException ex) {
                fail(r, ex);
                failed++;
            }
            items.add(r);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", items.size());
        out.put("ok", ok);
        out.put("warning", warn);
        out.put("error", err);
        out.put("failed", failed);
        out.put("items", items);
        return out;
    }

    public Map<String, Object> confirm(Map<String, Object> body, String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.TGEN_007, "X-User 헤더 필요");
        }
        boolean ack = Boolean.TRUE.equals(body.get("acknowledgeWarnings"));
        Object memo = body.get("memo");
        List<Map<String, Object>> items = new ArrayList<>();
        int done = 0, skipped = 0, failed = 0;
        for (String id : ids(body)) {
            Map<String, Object> r = item(id);
            try {
                specs.validate(id); // keeps the list's 오류/경고 columns current even when the confirm is refused
                Map<String, Object> one = new LinkedHashMap<>();
                one.put("acknowledgeWarnings", ack);
                if (memo != null && !String.valueOf(memo).isBlank()) {
                    one.put("memo", String.valueOf(memo));
                }
                Map<String, Object> c = specs.confirm(id, one, user); // no lockVersion: the current row is confirmed as it is
                r.put("result", "CONFIRMED");
                r.put("specVersion", c.get("specVersion"));
                r.put("caseCount", c.get("caseCount"));
                done++;
            } catch (RuntimeException ex) {
                fail(r, ex);
                if ("STATE".equals(r.get("result"))) skipped++; else failed++;
            }
            items.add(r);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", items.size());
        out.put("confirmed", done);
        out.put("skipped", skipped);
        out.put("failed", failed);
        out.put("items", items);
        return out;
    }

    static List<String> ids(Map<String, Object> body) {
        Object raw = body == null ? null : body.get("scenarioIds");
        if (!(raw instanceof List<?> list) || list.isEmpty()) {
            throw new AnalyzerException(ErrorCode.TGEN_002, "scenarioIds 필요");
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (Object o : list) {
            if (o != null && !String.valueOf(o).isBlank()) {
                set.add(String.valueOf(o).trim());
            }
        }
        if (set.size() > MAX) {
            throw new AnalyzerException(ErrorCode.TGEN_007, "한 번에 " + MAX + "건까지 처리할 수 있음 (요청 " + set.size() + "건)");
        }
        return new ArrayList<>(set);
    }

    private static Map<String, Object> item(String id) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("scenarioId", id);
        return r;
    }

    /** Sorts a single-item failure into the reason a person acts on. */
    static void fail(Map<String, Object> r, RuntimeException ex) {
        ErrorCode code = ex instanceof AnalyzerException a ? a.getErrorCode() : null;
        String result = code == ErrorCode.TGEN_001 ? "ERROR"
                : code == ErrorCode.TGEN_005 ? "WARNING"
                : code == ErrorCode.TGEN_007 && String.valueOf(ex.getMessage()).contains("검토") ? "REVIEW"
                : code == ErrorCode.TGEN_007 ? "STATE"
                : code == ErrorCode.TGEN_003 ? "CONFLICT"
                : code == ErrorCode.TGEN_002 ? "NOT_FOUND" : "FAILED";
        r.put("result", result);
        r.put("message", ex.getMessage());
        if (ex instanceof HitlException h) {
            Object e = h.properties().get("errors"), w = h.properties().get("warnings");
            if (e instanceof List<?> l) r.put("errorCount", l.size());
            if (w instanceof List<?> l) r.put("warningCount", l.size());
        }
    }

    private static int count(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }
}
