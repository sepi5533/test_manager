package com.testmanager.analyzer.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.frontend.service.FrontendService;
import com.testmanager.analyzer.workbench.ResultTableService;
import com.testmanager.analyzer.workbench.ScreenGroupService;
import com.testmanager.analyzer.workbench.SourceBrowserService;
import com.testmanager.analyzer.workbench.TargetSqlService;

/** Work-order screen support: source explorer, the read-only target-DB SQL runner and the per-project menu source. */
@RestController
public class WorkbenchController {

    private final SourceBrowserService browser;
    private final TargetSqlService sql;
    private final FrontendService fe;
    private final ResultTableService results;
    private final ScreenGroupService screenGroups;
    private final com.testmanager.analyzer.system.unit.FunctionUnitService units;

    public WorkbenchController(SourceBrowserService browser, TargetSqlService sql, FrontendService fe, ResultTableService results,
                               ScreenGroupService screenGroups, com.testmanager.analyzer.system.unit.FunctionUnitService units) {
        this.units = units;
        this.browser = browser;
        this.sql = sql;
        this.fe = fe;
        this.results = results;
        this.screenGroups = screenGroups;
    }

    /** Screen groups of a frontend RUN (SCR_nnn menu screens, COM_nnn other screens) in display order. */
    @GetMapping("/api/v1/runs/{runId}/screen-groups")
    public List<Map<String, Object>> screenGroups(@PathVariable long runId) {
        return screenGroups.groups(runId);
    }

    /** Rebuilds the screen groups of the RUN from its menu, screen and controller analysis. */
    @PostMapping("/api/v1/runs/{runId}/screen-groups/rebuild")
    public Map<String, Object> rebuildScreenGroups(@PathVariable long runId, @RequestHeader(value = "X-User", required = false) String user) {
        requireUser(user);
        Map<String, Object> out = new java.util.LinkedHashMap<>(screenGroups.rebuild(runId));
        // function units wrap the screen groups (MENU / COMMON): keep them in step
        out.put("functionUnits", units.rebuild(runId));
        return out;
    }

    /** Analysis result tables (backend · frontend · AI) of a RUN with their row counts. */
    @GetMapping("/api/v1/runs/{runId}/tables")
    public List<Map<String, Object>> resultTables(@PathVariable long runId, @RequestParam(required = false) String screenGroup) {
        return results.tables(runId, screenGroup);
    }

    /** One page of a result table, filtered by RUN_ID (read-only, catalog tables only). */
    @GetMapping("/api/v1/runs/{runId}/tables/{table}")
    public Map<String, Object> resultRows(@PathVariable long runId, @PathVariable String table,
                                          @RequestParam(required = false) String col, @RequestParam(required = false) String q,
                                          @RequestParam(required = false) String sort, @RequestParam(defaultValue = "false") boolean desc,
                                          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "100") int size,
                                          @RequestParam(required = false) String screenGroup) {
        return results.rows(runId, table, col, q, sort, desc, page, size, screenGroup);
    }

    /** Updates cells of one row: body {rid, values: {COLUMN: text|null}}; returns the updated row. */
    @PutMapping("/api/v1/runs/{runId}/tables/{table}/row")
    @SuppressWarnings("unchecked")
    public Map<String, Object> updateResultRow(@PathVariable long runId, @PathVariable String table, @RequestBody Map<String, Object> body,
                                               @RequestHeader(value = "X-User", required = false) String user) {
        requireUser(user);
        Object rid = body == null ? null : body.get("rid");
        Map<String, Object> values = body != null && body.get("values") instanceof Map<?, ?> m ? (Map<String, Object>) m : null;
        return results.update(runId, table, rid == null ? null : String.valueOf(rid), values, user.strip());
    }

    /** Candidate URLs to open a screen of the RUN in the target system (paths; the page adds the base URL). */
    @GetMapping("/api/v1/runs/{runId}/screens/{screenId}/urls")
    public Map<String, Object> screenUrls(@PathVariable long runId, @PathVariable long screenId) {
        return results.screenUrls(runId, screenId);
    }

    @GetMapping("/api/v1/runs/{runId}/tables/{table}/csv")
    public ResponseEntity<String> resultCsv(@PathVariable long runId, @PathVariable String table,
                                            @RequestParam(required = false) String col, @RequestParam(required = false) String q,
                                            @RequestParam(required = false) String sort, @RequestParam(defaultValue = "false") boolean desc,
                                            @RequestParam(required = false) String screenGroup) {
        String body = results.csv(runId, table, col, q, sort, desc, screenGroup);
        String name = table.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9_]", "") + "_RUN" + runId + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(body);
    }

    @GetMapping("/api/v1/workbench/source-browser")
    public Map<String, Object> browse(@RequestParam(required = false) String path, @RequestParam(required = false) String files) {
        return browser.list(path, files);
    }

    @GetMapping("/api/v1/workbench/target-db")
    public Map<String, Object> targetDb() {
        return sql.status();
    }

    @PostMapping("/api/v1/workbench/sql/execute")
    @SuppressWarnings("unchecked")
    public Map<String, Object> execute(@RequestBody Map<String, Object> body, @RequestHeader(value = "X-User", required = false) String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요");
        }
        Object s = body == null ? null : body.get("sql");
        if (!(s instanceof String text) || text.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "sql 필요");
        }
        Map<String, Object> binds = body.get("binds") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        Integer max = body.get("maxRows") instanceof Number n ? n.intValue() : null;
        // system code (projectCode): the system's default environment DB when it has one (system_info_manager 5.6)
        Object project = body.get("projectCode");
        return sql.execute(text, binds, max, user.strip(), project instanceof String pc && !pc.isBlank() ? pc : null);
    }

    /** Menu source the next screen-analysis RUN of the project uses (stored CSV preview, saved query). */
    @GetMapping("/api/v1/projects/{code}/fe/menus/source")
    public Map<String, Object> menuSource(@PathVariable String code) {
        return fe.menuSource(code);
    }

    /** Runs a menu SELECT on the target DB (read-only) and stores the rows as the project's menu CSV. */
    @PostMapping("/api/v1/projects/{code}/fe/menus/import-query")
    @SuppressWarnings("unchecked")
    public Map<String, Object> importMenuQuery(@PathVariable String code, @RequestBody Map<String, Object> body,
                                               @RequestHeader(value = "X-User", required = false) String user) {
        requireUser(user);
        Object s = body == null ? null : body.get("sql");
        if (!(s instanceof String text) || text.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "sql 필요");
        }
        Map<String, Object> r = sql.executeCapped(text, Map.of(), TargetSqlService.MENU_MAX_ROWS, user.strip(), sql.target(code, null));
        List<String> cols = ((List<Map<String, Object>>) r.get("columns")).stream().map(c -> String.valueOf(c.get("name"))).toList();
        List<List<Object>> rows = (List<List<Object>>) r.get("rows");
        if (rows.size() >= TargetSqlService.MENU_MAX_ROWS) {
            throw new AnalyzerException(ErrorCode.API_001, "메뉴 행이 " + TargetSqlService.MENU_MAX_ROWS + "건 이상 - 조건을 좁혀 주세요");
        }
        Map<String, Object> out = fe.importMenuRows(code, cols, rows, text.strip());
        out.put("columns", cols);
        out.put("elapsedMs", r.get("elapsedMs"));
        return out;
    }

    @DeleteMapping("/api/v1/projects/{code}/fe/menus")
    public ResponseEntity<Void> deleteMenus(@PathVariable String code, @RequestHeader(value = "X-User", required = false) String user) {
        requireUser(user);
        fe.deleteMenus(code);
        return ResponseEntity.noContent().build();
    }

    private static void requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요");
        }
    }
}
