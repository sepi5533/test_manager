package com.testmanager.analyzer.testgen.fact;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.testgen.persist.TestGenFactMapper;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;
import com.testmanager.analyzer.workbench.TargetSqlService;

/**
 * Fills TB_DB_COLUMN_META from the system's target DB for the tables a flow's SQL uses and that have no meta yet
 * (LOADED_BY TARGET_DB), so required / length rules of TC generation have NOT NULL and lengths to work with.
 * Tables looked up are remembered for a while (also those the DB does not have) and a DB that fails is not
 * asked again for a while; failures become a warning of the flow, never an error.
 */
@Component
public class ColumnMetaLoader {

    private static final Logger log = LoggerFactory.getLogger(ColumnMetaLoader.class);
    static final long TTL_MS = 30 * 60_000L;
    static final long FAIL_PAUSE_MS = 5 * 60_000L;

    private final TargetSqlService target;
    private final TestSpecMapper mapper;
    private final TestGenFactMapper facts;
    private final Map<String, Long> checked = new ConcurrentHashMap<>();
    private final Map<String, Long> failedUntil = new ConcurrentHashMap<>();

    public ColumnMetaLoader(TargetSqlService target, TestSpecMapper mapper, TestGenFactMapper facts) {
        this.target = target;
        this.mapper = mapper;
        this.facts = facts;
    }

    /** Loads the missing tables; returns a warning (W2) or null. */
    public String ensure(String projectCode, Collection<String> tables) {
        if (projectCode == null || tables == null || tables.isEmpty()) {
            return null;
        }
        long now = System.currentTimeMillis();
        Long pause = failedUntil.get(projectCode);
        if (pause != null && pause > now) {
            return null;
        }
        Set<String> want = new LinkedHashSet<>();
        for (String t : tables) {
            if (t != null && !t.isBlank()) {
                String u = t.strip().toUpperCase(Locale.ROOT);
                Long at = checked.get(projectCode + "|" + u);
                if (at == null || now - at > TTL_MS) {
                    want.add(u);
                }
            }
        }
        if (want.isEmpty()) {
            return null;
        }
        Set<String> have = new LinkedHashSet<>();
        for (Map<String, Object> c : facts.selectColumnMeta(projectCode, want)) {
            have.add((String) c.get("tableName"));
        }
        List<String> missing = new ArrayList<>();
        for (String t : want) {
            if (have.contains(t)) {
                checked.put(projectCode + "|" + t, now);
            } else {
                missing.add(t);
            }
        }
        if (missing.isEmpty()) {
            return null;
        }
        List<Map<String, Object>> rows;
        try {
            rows = target.columnMeta(projectCode, missing);
        } catch (RuntimeException e) {
            failedUntil.put(projectCode, now + FAIL_PAUSE_MS);
            log.warn("column meta of {} not loaded: {}", projectCode, e.getMessage());
            return "W2:대상 DB 컬럼 메타 자동 적재 실패 — 필수(NOT NULL)·길이 경계 TC 근거 없음: " + e.getMessage();
        }
        Map<String, List<Map<String, Object>>> byTable = new LinkedHashMap<>();
        rows.forEach(r -> byTable.computeIfAbsent((String) r.get("tableName"), k -> new ArrayList<>()).add(r));
        synchronized (this) {
            for (Map.Entry<String, List<Map<String, Object>>> e : byTable.entrySet()) {
                mapper.deleteColumnMeta(projectCode, e.getKey());
                for (Map<String, Object> c : e.getValue()) {
                    mapper.insertColumnMeta(projectCode, c, "TARGET_DB");
                }
            }
        }
        missing.forEach(t -> checked.put(projectCode + "|" + t, now));
        if (!byTable.isEmpty()) {
            log.info("column meta of {}: {} table(s) loaded from target DB", projectCode, byTable.size());
        }
        return null;
    }
}
