package com.testmanager.analyzer.impact;

import java.util.Map;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Columns of the SQL of a RUN; the rows are read through the result tables API (TB_SQL_COLUMN_USE). */
@RestController
@RequestMapping("/api/v1/runs/{runId}/sql-columns")
public class SqlColumnUseController {

    private final SqlColumnUseService columns;

    public SqlColumnUseController(SqlColumnUseService columns) {
        this.columns = columns;
    }

    /** Extracts them again from the stored SQL, for RUNs analyzed before this feature or before the dictionary was there. */
    @PostMapping
    public Map<String, Object> store(@PathVariable long runId) {
        return columns.store(runId);
    }
}
