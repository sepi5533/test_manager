package com.testmanager.analyzer.impact;

import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.sql.DataSource;

import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.impact.ChangeDetector.Change;
import com.testmanager.analyzer.impact.ChangeDetector.MethodRow;
import com.testmanager.analyzer.impact.ChangeDetector.Snapshot;
import com.testmanager.analyzer.impact.ChangeDetector.SqlRow;
import com.testmanager.analyzer.impact.SourceFileHasher.SrcFile;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.SequenceIdGenerator;

/**
 * Change detection of a RUN against its base RUN (impact analysis phase 1): stores the RUN's file hashes, picks the base
 * RUN, compares both RUNs' stored facts and keeps the changes in TB_CHG_ITEM with one TB_CHG_RUN row.
 */
@Service
public class ChangeDetectionService {

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final AnalysisRunMapper runs;
    private final ScreenImpactService screens;

    public ChangeDetectionService(DataSource dataSource, PlatformTransactionManager tm, AnalysisRunMapper runs, ScreenImpactService screens) {
        this.screens = screens;
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(tm);
        this.runs = runs;
    }

    /** Replaces the RUN's file hashes. */
    public void storeFiles(long runId, List<SrcFile> files) {
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM TB_SRC_FILE WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId));
            List<MapSqlParameterSource> batch = new ArrayList<>();
            for (SrcFile f : files) {
                batch.add(new MapSqlParameterSource("r", runId).addValue("p", Texts.cut(f.path(), 1000)).addValue("k", f.kind())
                        .addValue("d", f.domain()).addValue("h", f.hash()).addValue("s", f.size()).addValue("l", f.lines())
                        .addValue("j", new SqlParameterValue(Types.CLOB, f.keys() == null ? null : JsonUtil.toJson(f.keys()))));
                if (batch.size() == 1000) {
                    flushFiles(batch);
                }
            }
            flushFiles(batch);
        });
    }

    private void flushFiles(List<MapSqlParameterSource> batch) {
        if (!batch.isEmpty()) {
            jdbc.batchUpdate("INSERT INTO TB_SRC_FILE (RUN_ID, FILE_PATH, FILE_KIND, DOMAIN, FILE_HASH, FILE_SIZE, LINE_COUNT, KEYS_JSON) "
                    + "VALUES (:r, :p, :k, :d, :h, :s, :l, :j)", batch.toArray(MapSqlParameterSource[]::new));
            batch.clear();
        }
    }

    /**
     * Base RUN: the one asked for, else the latest completed RUN of the same project, kind and source (source unit, else
     * the same path / repository and branch) before this RUN; null when there is none.
     */
    public Long baseRun(long runId, Long requested) {
        Map<String, Object> r = run(runId);
        if (requested != null) {
            if (requested == runId) {
                throw new AnalyzerException(ErrorCode.API_001, "기준 회차는 이번 회차와 달라야 합니다");
            }
            Map<String, Object> b = run(requested);
            if (!Objects.equals(b.get("PROJECT_CODE"), r.get("PROJECT_CODE"))) {
                throw new AnalyzerException(ErrorCode.API_001, "기준 회차 #" + requested + "는 다른 프로젝트의 회차입니다");
            }
            return requested;
        }
        Object sid = r.get("SOURCE_ID");
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId).addValue("p", r.get("PROJECT_CODE"))
                .addValue("k", r.get("SOURCE_KIND")).addValue("sid", sid == null ? -1L : ((Number) sid).longValue())
                .addValue("path", nvl(r.get("SOURCE_PATH"))).addValue("repo", nvl(r.get("REPO_URL"))).addValue("br", nvl(r.get("BRANCH")));
        Number n = jdbc.queryForObject("""
                SELECT MAX(RUN_ID) FROM TB_ANALYSIS_RUN
                 WHERE PROJECT_CODE = :p AND SOURCE_KIND = :k AND STATUS = 'COMPLETED' AND RUN_ID < :r
                   AND (SOURCE_ID = :sid OR (NVL(SOURCE_PATH, '~') = :path AND NVL(REPO_URL, '~') = :repo AND NVL(BRANCH, '~') = :br))""",
                p, Number.class);
        return n == null ? null : n.longValue();
    }

    /**
     * Compares the RUN with its base RUN and replaces its change list. Returns the TB_CHG_RUN row as a map
     * (status SKIPPED without a base RUN).
     */
    public Map<String, Object> detect(long runId, Long requestedBase) {
        Long base = baseRun(runId, requestedBase);
        if (base == null) {
            save(runId, null, "SKIPPED", "비교할 이전 회차가 없음 (같은 프로젝트·소스·분석 종류의 완료 회차)", false, false, List.of(), null);
            return summary(runId);
        }
        Snapshot b = snapshot(base);
        Snapshot c = snapshot(runId);
        List<Change> changes = new ArrayList<>(ChangeDetector.detect(b, c));
        // screens, routes, elements, screen calls and menus (screen RUNs); origin from the files each screen uses
        java.util.Set<String> changedFiles = null;
        if (b.files() != null) {
            changedFiles = new java.util.HashSet<>();
            for (Change x : changes) {
                if ("FILE".equals(x.objType())) {
                    changedFiles.add(x.objKey());
                }
            }
        }
        changes.addAll(screens.detect(base, runId, changedFiles));
        boolean toolDiff = !Objects.equals(run(base).get("TOOL_VERSION"), run(runId).get("TOOL_VERSION"));
        List<String> notes = new ArrayList<>();
        if (b.files() == null) {
            notes.add("기준 회차 #" + base + "에 파일 해시가 없어 파일·설정·클래스 수준 변경은 판정하지 않음 (기능 추가 전 회차)");
        }
        if (toolDiff) {
            notes.add("두 회차의 분석기 버전이 다름: 소스는 같고 분석 결과만 바뀐 변경(ANALYZER)이 섞일 수 있음");
        }
        save(runId, base, "DONE", notes.isEmpty() ? null : String.join(" · ", notes), b.files() != null, toolDiff, changes,
                ChangeDetector.summary(changes));
        return summary(runId);
    }

    /** Records that change detection failed; the RUN itself stays completed. */
    public void fail(long runId, String message) {
        try {
            save(runId, null, "FAILED", Texts.cut(message, 1000), false, false, List.of(), null);
        } catch (RuntimeException e) {
            // nothing more to do: the RUN result does not depend on it
        }
    }

    /** TB_CHG_RUN row of the RUN (empty map when change detection never ran). */
    public Map<String, Object> summary(long runId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT RUN_ID, BASE_RUN_ID, STATUS, MESSAGE, BASE_FILES_YN, TOOL_DIFF_YN, SUMMARY_JSON, DETECTED_AT
                  FROM TB_CHG_RUN WHERE RUN_ID = :r""", new MapSqlParameterSource("r", runId));
        if (rows.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> r = rows.get(0);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("baseRunId", r.get("BASE_RUN_ID") == null ? null : ((Number) r.get("BASE_RUN_ID")).longValue());
        out.put("status", r.get("STATUS"));
        out.put("message", r.get("MESSAGE"));
        out.put("baseFiles", "Y".equals(r.get("BASE_FILES_YN")));
        out.put("toolVersionDiffers", "Y".equals(r.get("TOOL_DIFF_YN")));
        String json = text(r.get("SUMMARY_JSON"));
        out.put("summary", json == null ? null : JsonUtil.toMap(json));
        out.put("detectedAt", String.valueOf(r.get("DETECTED_AT")));
        return out;
    }

    // ------------------------------------------------------------------ load and save

    Snapshot snapshot(long runId) {
        MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
        Integer fileCount = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SRC_FILE WHERE RUN_ID = :r", p, Integer.class);
        List<SrcFile> files = null;
        if (fileCount != null && fileCount > 0) {
            files = new ArrayList<>();
            List<SrcFile> fs = files;
            jdbc.query("SELECT FILE_PATH, FILE_KIND, DOMAIN, FILE_HASH, FILE_SIZE, LINE_COUNT, KEYS_JSON FROM TB_SRC_FILE WHERE RUN_ID = :r", p, rs -> {
                java.sql.Clob c = rs.getClob(7);
                String j = c == null ? null : c.getSubString(1, (int) c.length());
                fs.add(new SrcFile(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getLong(5), rs.getInt(6), keys(j)));
            });
        }
        List<MethodRow> methods = new ArrayList<>();
        jdbc.query("""
                SELECT METHOD_ID, METHOD_KEY, CLASS_FQN, METHOD_NAME, FILE_PATH, BEGIN_LINE, END_LINE, ENTRY_TYPE, HTTP_METHOD,
                       URL_PATH, BODY_HASH FROM TB_SRC_METHOD WHERE RUN_ID = :r""", p, rs -> {
            methods.add(new MethodRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                    intOrNull(rs, 6), intOrNull(rs, 7), rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11)));
        });
        List<SqlRow> sqls = new ArrayList<>();
        jdbc.query("""
                SELECT SQL_STMT_ID, SQL_KEY, STMT_TYPE, FILE_PATH, BEGIN_LINE, END_LINE, NORM_HASH, RAW_HASH
                  FROM TB_SQL_STMT WHERE RUN_ID = :r""", p, rs -> {
            sqls.add(new SqlRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), intOrNull(rs, 5), intOrNull(rs, 6),
                    rs.getString(7), rs.getString(8)));
        });
        return new Snapshot(files, methods, sqls);
    }

    private void save(long runId, Long base, String status, String message, boolean baseFiles, boolean toolDiff, List<Change> changes,
                      Map<String, Object> summary) {
        SequenceIdGenerator ids = new SequenceIdGenerator(runs);
        tx.executeWithoutResult(s -> {
            MapSqlParameterSource p = new MapSqlParameterSource("r", runId);
            jdbc.update("DELETE FROM TB_CHG_ITEM WHERE RUN_ID = :r", p);
            jdbc.update("DELETE FROM TB_CHG_RUN WHERE RUN_ID = :r", p);
            jdbc.update("""
                    INSERT INTO TB_CHG_RUN (RUN_ID, BASE_RUN_ID, STATUS, MESSAGE, BASE_FILES_YN, TOOL_DIFF_YN, SUMMARY_JSON)
                    VALUES (:r, :b, :s, :m, :bf, :td, :j)""",
                    new MapSqlParameterSource("r", runId).addValue("b", base, Types.NUMERIC).addValue("s", status)
                            .addValue("m", Texts.cut(message, 1000), Types.VARCHAR).addValue("bf", Texts.yn(baseFiles))
                            .addValue("td", Texts.yn(toolDiff))
                            .addValue("j", new SqlParameterValue(Types.CLOB, summary == null ? null : JsonUtil.toJson(summary))));
            List<MapSqlParameterSource> batch = new ArrayList<>();
            for (Change c : changes) {
                batch.add(new MapSqlParameterSource("id", ids.getAsLong()).addValue("r", runId).addValue("b", base, Types.NUMERIC)
                        .addValue("d", c.domain()).addValue("t", c.objType()).addValue("ct", c.changeType()).addValue("o", c.origin())
                        .addValue("n", Texts.cut(c.objName(), 500), Types.VARCHAR).addValue("k", Texts.cut(c.objKey(), 2000))
                        .addValue("oid", c.objId(), Types.NUMERIC).addValue("boid", c.baseObjId(), Types.NUMERIC)
                        .addValue("f", Texts.cut(c.file(), 1000), Types.VARCHAR)
                        .addValue("lf", c.lineFrom(), Types.NUMERIC).addValue("lt", c.lineTo(), Types.NUMERIC)
                        .addValue("dt", Texts.cut(c.detail(), 2000), Types.VARCHAR)
                        .addValue("j", new SqlParameterValue(Types.CLOB, c.detailJson() == null ? null : JsonUtil.toJson(c.detailJson()))));
                if (batch.size() == 1000) {
                    flushChanges(batch);
                }
            }
            flushChanges(batch);
        });
    }

    private void flushChanges(List<MapSqlParameterSource> batch) {
        if (!batch.isEmpty()) {
            jdbc.batchUpdate("""
                    INSERT INTO TB_CHG_ITEM (CHG_ID, RUN_ID, BASE_RUN_ID, DOMAIN, OBJ_TYPE, CHANGE_TYPE, CHANGE_ORIGIN, OBJ_NAME, OBJ_KEY,
                                             OBJ_ID, BASE_OBJ_ID, FILE_PATH, LINE_FROM, LINE_TO, DETAIL, DETAIL_JSON)
                    VALUES (:id, :r, :b, :d, :t, :ct, :o, :n, :k, :oid, :boid, :f, :lf, :lt, :dt, :j)""",
                    batch.toArray(MapSqlParameterSource[]::new));
            batch.clear();
        }
    }

    private Map<String, Object> run(long runId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT RUN_ID, PROJECT_CODE, SOURCE_KIND, SOURCE_ID, SOURCE_PATH, REPO_URL, BRANCH, TOOL_VERSION
                  FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r""", new MapSqlParameterSource("r", runId));
        if (rows.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "분석 회차 없음: #" + runId);
        }
        return rows.get(0);
    }

    private static Map<String, String> keys(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        Map<String, String> out = new LinkedHashMap<>();
        JsonUtil.toMap(json).forEach((k, v) -> out.put(k, v == null ? null : String.valueOf(v)));
        return out;
    }

    private static String text(Object v) {
        if (v instanceof java.sql.Clob c) {
            try {
                return c.getSubString(1, (int) c.length());
            } catch (java.sql.SQLException e) {
                return null;
            }
        }
        return v == null ? null : String.valueOf(v);
    }

    private static Integer intOrNull(java.sql.ResultSet rs, int c) throws java.sql.SQLException {
        int v = rs.getInt(c);
        return rs.wasNull() ? null : v;
    }

    private static String nvl(Object v) {
        return v == null || String.valueOf(v).isBlank() ? "~" : String.valueOf(v);
    }
}
