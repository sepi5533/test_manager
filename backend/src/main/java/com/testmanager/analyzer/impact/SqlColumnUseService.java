package com.testmanager.analyzer.impact;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.sql.SqlColumnExtractor;
import com.testmanager.analyzer.testgen.fact.ColumnMetaLoader;

/**
 * Columns every SQL of a RUN reads and writes (TB_SQL_COLUMN_USE). The dictionary of the tables is read from the system's target DB
 * first (TB_DB_COLUMN_META); without it the names of a join stay undetermined, which is reported and is no error.
 */
@Service
public class SqlColumnUseService {

    private static final int CHUNK = 500;

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final ColumnMetaLoader meta;

    public SqlColumnUseService(DataSource dataSource, PlatformTransactionManager tm, ColumnMetaLoader meta) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(tm);
        this.meta = meta;
    }

    private record Stmt(long id, String type, String sql) {
    }

    /** Extracts the columns again and replaces what the RUN had; returns the counts. */
    public Map<String, Object> store(long runId) {
        List<String> project = jdbc.queryForList("SELECT PROJECT_CODE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", Map.of("r", runId), String.class);
        if (project.isEmpty()) {
            throw new AnalyzerException(ErrorCode.API_001, "RUN 없음: " + runId);
        }
        List<Stmt> stmts = new ArrayList<>();
        jdbc.query("SELECT SQL_STMT_ID, STMT_TYPE, NORMALIZED_SQL, STATIC_SQL FROM TB_SQL_STMT WHERE RUN_ID = :r", Map.of("r", runId), rs -> {
            String sql = ImpactService.clobText(rs, 3);
            stmts.add(new Stmt(rs.getLong(1), rs.getString(2), sql == null || sql.isBlank() ? ImpactService.clobText(rs, 4) : sql));
        });

        Set<String> tables = new TreeSet<>();
        for (Stmt s : stmts) {
            SqlTableExtractor.of(s.sql(), s.type()).forEach(u -> tables.add(u.table().substring(u.table().lastIndexOf('.') + 1)));
        }
        List<String> names = new ArrayList<>(tables);
        List<String[]> rows = new ArrayList<>();
        String warning = null;
        for (int i = 0; i < names.size(); i += CHUNK) {
            List<String> part = names.subList(i, Math.min(names.size(), i + CHUNK));
            String w = meta.ensure(project.get(0), part);
            warning = warning == null ? w : warning;
            jdbc.query("SELECT TABLE_NAME, COLUMN_NAME FROM TB_DB_COLUMN_META WHERE PROJECT_CODE = :p AND TABLE_NAME IN (:t) ORDER BY TABLE_NAME, COLUMN_ID",
                    new MapSqlParameterSource("p", project.get(0)).addValue("t", part), rs -> {
                        rows.add(new String[] {rs.getString(1), rs.getString(2)});
                    });
        }
        Map<String, Set<String>> dictionary = SqlColumnExtractor.dictionary(rows);

        List<MapSqlParameterSource> batch = new ArrayList<>();
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        Set<String> notInDictionary = new TreeSet<>();
        Map<String, Integer> unmatched = new TreeMap<>();
        int withColumns = 0;
        for (Stmt s : stmts) {
            SqlColumnExtractor.Result r = SqlColumnExtractor.of(s.sql(), dictionary);
            withColumns += r.uses().isEmpty() ? 0 : 1;
            notInDictionary.addAll(r.notInDictionary());
            r.unmatched().forEach(u -> unmatched.merge(u, 1, Integer::sum));
            for (SqlColumnExtractor.Use u : r.uses()) {
                byStatus.merge(u.resolve(), 1, Integer::sum);
                batch.add(new MapSqlParameterSource("r", runId).addValue("s", s.id()).addValue("t", Texts.cut(u.table(), 200))
                        .addValue("c", Texts.cut(u.column(), 200)).addValue("a", u.access()).addValue("k", u.useKind())
                        .addValue("v", u.valueKind()).addValue("x", u.resolve()));
            }
        }
        tx.executeWithoutResult(t -> {
            jdbc.update("DELETE FROM TB_SQL_COLUMN_USE WHERE RUN_ID = :r", Map.of("r", runId));
            for (int i = 0; i < batch.size(); i += 1000) {
                jdbc.batchUpdate("""
                        INSERT INTO TB_SQL_COLUMN_USE (RUN_ID, SQL_STMT_ID, TABLE_NAME, COLUMN_NAME, ACCESS_TYPE, USE_KIND, VALUE_KIND, RESOLVE_STATUS, EXTRACT_RULE)
                        VALUES (:r, :s, :t, :c, :a, :k, :v, :x, 'TOKEN')""", batch.subList(i, Math.min(batch.size(), i + 1000)).toArray(MapSqlParameterSource[]::new));
            }
        });

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("statements", stmts.size());
        out.put("statementsWithColumns", withColumns);
        out.put("tables", names.size());
        out.put("tablesWithDictionary", dictionary.size());
        out.put("columnUses", batch.size());
        out.put("byResolveStatus", byStatus);
        out.put("notInDictionary", notInDictionary.size());
        out.put("notInDictionarySample", notInDictionary.stream().limit(50).toList());
        out.put("unmatchedNames", unmatched.size());
        out.put("unmatchedSample", unmatched.keySet().stream().limit(50).toList());
        if (warning != null) {
            out.put("warning", warning);
        }
        return out;
    }
}
