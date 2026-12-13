package com.testmanager.analyzer.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.system.SystemModuleService;
import com.testmanager.analyzer.system.SystemSourceService;
import com.testmanager.analyzer.system.TargetSystemService;

/**
 * System master API, phase 1 (system_info_manager 4.4): systems, source units, business modules and baseline RUNs.
 * Changes need the X-User header (recorded as REG_ID / MOD_ID).
 */
@RestController
@RequestMapping("/api/v1/systems")
public class TargetSystemController {

    private final TargetSystemService systems;
    private final SystemSourceService sources;
    private final SystemModuleService modules;
    private final com.testmanager.analyzer.system.SystemPurgeService purge;
    private final com.testmanager.analyzer.system.ModuleScopeService moduleScope;

    public TargetSystemController(TargetSystemService systems, SystemSourceService sources, SystemModuleService modules,
                                  com.testmanager.analyzer.system.SystemPurgeService purge,
                                  com.testmanager.analyzer.system.ModuleScopeService moduleScope) {
        this.moduleScope = moduleScope;
        this.purge = purge;
        this.systems = systems;
        this.sources = sources;
        this.modules = modules;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "false") boolean includeUnused,
                                    @RequestParam(required = false) String status) {
        return systems.list(includeUnused, status);
    }

    @GetMapping("/codes")
    public Map<String, Object> codes() {
        return TargetSystemService.codes();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@RequestBody Map<String, Object> body, @RequestHeader(value = "X-User", required = false) String user) {
        return systems.create(body(body), user);
    }

    @GetMapping("/{code}")
    public Map<String, Object> get(@PathVariable String code) {
        return systems.get(code);
    }

    @PutMapping("/{code}")
    public Map<String, Object> update(@PathVariable String code, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return systems.update(code, body(body), user);
    }

    @DeleteMapping("/{code}")
    public Map<String, Object> delete(@PathVariable String code, @RequestHeader(value = "X-User", required = false) String user) {
        return systems.delete(code, user);
    }

    /** What a permanent delete would remove, and what blocks it. */
    @GetMapping("/{code}/purge-check")
    public Map<String, Object> purgeCheck(@PathVariable String code) {
        return purge.check(code);
    }

    /** Permanent delete: {confirmCode, deleteRuns}. */
    @PostMapping("/{code}/purge")
    public Map<String, Object> purge(@PathVariable String code, @RequestBody Map<String, Object> body,
                                     @RequestHeader(value = "X-User", required = false) String user) {
        return purge.purge(code, body(body), user);
    }

    @PutMapping("/{code}/baseline")
    public Map<String, Object> baseline(@PathVariable String code, @RequestBody Map<String, Object> body,
                                        @RequestHeader(value = "X-User", required = false) String user) {
        return systems.baseline(code, body(body), user);
    }

    @GetMapping("/{code}/runs")
    public List<Map<String, Object>> runs(@PathVariable String code, @RequestParam(defaultValue = "100") int size) {
        return systems.runs(code, size);
    }

    // ------------------------------------------------------------ source units

    @GetMapping("/{code}/sources")
    public List<Map<String, Object>> sources(@PathVariable String code, @RequestParam(defaultValue = "false") boolean includeUnused) {
        return sources.list(code, includeUnused);
    }

    @PostMapping("/{code}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createSource(@PathVariable String code, @RequestBody Map<String, Object> body,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return sources.create(code, body(body), user);
    }

    @PutMapping("/{code}/sources/{sourceId}")
    public Map<String, Object> updateSource(@PathVariable String code, @PathVariable long sourceId, @RequestBody Map<String, Object> body,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return sources.update(code, sourceId, body(body), user);
    }

    @DeleteMapping("/{code}/sources/{sourceId}")
    public Map<String, Object> deleteSource(@PathVariable String code, @PathVariable long sourceId,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return sources.delete(code, sourceId, user);
    }

    /** Path check of the source unit editor: file counts and WEB-INF location (read-only). */
    @GetMapping("/{code}/sources/inspect")
    public Map<String, Object> inspect(@PathVariable String code, @RequestParam String path,
                                       @RequestParam(required = false) String excludeDirs) {
        return sources.inspect(path, excludeDirs);
    }

    // ------------------------------------------------------------ business modules

    @GetMapping("/{code}/modules")
    public List<Map<String, Object>> modules(@PathVariable String code) {
        return modules.list(code);
    }

    @PutMapping("/{code}/modules")
    public Map<String, Object> saveModules(@PathVariable String code, @RequestBody Map<String, Object> body,
                                           @RequestHeader(value = "X-User", required = false) String user) {
        return modules.save(code, body(body), user);
    }

    /** Per module: the RUN's flows and AI DONE counts (AI re-annotation by module). */
    @GetMapping("/{code}/modules/run-flows")
    public List<Map<String, Object>> moduleRunFlows(@PathVariable String code, @RequestParam long runId) {
        return moduleScope.runSummary(code, runId);
    }

    /** Per module: confirmed user flows and how many have a scenario (test generation by module). */
    @GetMapping("/{code}/modules/confirmed-flows")
    public List<Map<String, Object>> moduleConfirmedFlows(@PathVariable String code) {
        return moduleScope.confirmedSummary(code);
    }

    @GetMapping("/{code}/modules/scan")
    public Map<String, Object> scanModules(@PathVariable String code, @RequestParam String path) {
        return modules.scan(code, path);
    }

    @GetMapping("/{code}/modules/suggest")
    public Map<String, Object> suggestModules(@PathVariable String code, @RequestParam long runId) {
        return modules.suggest(code, runId);
    }

    private static Map<String, Object> body(Map<String, Object> body) {
        return body == null ? Map.of() : body;
    }
}
