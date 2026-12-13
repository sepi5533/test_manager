package com.testmanager.analyzer.api;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.system.doc.SystemDocService;
import com.testmanager.analyzer.system.probe.SystemProbeService;
import com.testmanager.analyzer.system.readiness.SystemReadinessService;
import com.testmanager.analyzer.system.runset.RunSetService;
import com.testmanager.analyzer.system.unit.FunctionUnitService;

/**
 * System automation API (system_info_manager 6.10): analysis sets, settings probe, function units, documents and
 * gold list, readiness check and dashboard.
 */
@RestController
public class SystemAutomationController {

    private static final long MAX_FILE = 30L * 1024 * 1024;

    private final RunSetService runSets;
    private final SystemProbeService probes;
    private final FunctionUnitService units;
    private final SystemDocService docs;
    private final SystemReadinessService readiness;

    public SystemAutomationController(RunSetService runSets, SystemProbeService probes, FunctionUnitService units, SystemDocService docs,
                                      SystemReadinessService readiness) {
        this.runSets = runSets;
        this.probes = probes;
        this.units = units;
        this.docs = docs;
        this.readiness = readiness;
    }

    // ------------------------------------------------------------ dashboard, readiness

    @GetMapping("/api/v1/systems/{code}/dashboard")
    public Map<String, Object> dashboard(@PathVariable String code) {
        return readiness.dashboard(code);
    }

    @GetMapping("/api/v1/systems/{code}/readiness")
    public Map<String, Object> readiness(@PathVariable String code) {
        return readiness.readiness(code);
    }

    // ------------------------------------------------------------ analysis sets

    /** Plan preview: the steps the set would run (sourceIds optional, comma separated). */
    @GetMapping("/api/v1/systems/{code}/run-sets/plan")
    public Map<String, Object> plan(@PathVariable String code, @RequestParam(required = false) List<Long> sourceIds) {
        return runSets.plan(code, sourceIds);
    }

    @GetMapping("/api/v1/systems/{code}/run-sets")
    public List<Map<String, Object>> runSets(@PathVariable String code, @RequestParam(defaultValue = "20") int size) {
        return runSets.list(code, size);
    }

    /** Starts a set: {sourceIds?, promote?, ai?}. */
    @PostMapping("/api/v1/systems/{code}/run-sets")
    public Map<String, Object> startRunSet(@PathVariable String code, @RequestBody(required = false) Map<String, Object> body,
                                           @RequestHeader(value = "X-User", required = false) String user) {
        return runSets.start(code, body == null ? Map.of() : body, user);
    }

    @GetMapping("/api/v1/run-sets/{setId}")
    public Map<String, Object> runSet(@PathVariable long setId) {
        return runSets.get(setId);
    }

    @PostMapping("/api/v1/run-sets/{setId}/cancel")
    public Map<String, Object> cancelRunSet(@PathVariable long setId, @RequestHeader(value = "X-User", required = false) String user) {
        return runSets.cancel(setId, user);
    }

    /** Sets the baseline of a HELD set (the person accepted the drop). */
    @PostMapping("/api/v1/run-sets/{setId}/promote")
    public Map<String, Object> promoteRunSet(@PathVariable long setId, @RequestHeader(value = "X-User", required = false) String user) {
        return runSets.promote(setId, user);
    }

    // ------------------------------------------------------------ probe

    /** Probes {sourceId?, path?}; neither = every LOCAL source unit of the system. */
    @PostMapping("/api/v1/systems/{code}/probe")
    public Map<String, Object> probe(@PathVariable String code, @RequestBody(required = false) Map<String, Object> body,
                                     @RequestHeader(value = "X-User", required = false) String user) {
        return probes.probe(code, body == null ? Map.of() : body, user);
    }

    @GetMapping("/api/v1/systems/{code}/probe")
    public List<Map<String, Object>> probes(@PathVariable String code, @RequestParam(defaultValue = "10") int size) {
        return probes.list(code, size);
    }

    @GetMapping("/api/v1/systems/{code}/probe/{probeId}")
    public Map<String, Object> probeResult(@PathVariable String code, @PathVariable long probeId) {
        return probes.get(code, probeId);
    }

    /** {ids:[...], action: APPLY | DISMISS}. */
    @PostMapping("/api/v1/systems/{code}/probe/{probeId}/apply")
    public Map<String, Object> applyProbe(@PathVariable String code, @PathVariable long probeId, @RequestBody Map<String, Object> body,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        return probes.apply(code, probeId, body == null ? Map.of() : body, user);
    }

    // ------------------------------------------------------------ function units

    @GetMapping("/api/v1/runs/{runId}/func-units")
    public List<Map<String, Object>> funcUnits(@PathVariable long runId) {
        return units.list(runId);
    }

    @PostMapping("/api/v1/runs/{runId}/func-units/rebuild")
    public Map<String, Object> rebuildFuncUnits(@PathVariable long runId, @RequestHeader(value = "X-User", required = false) String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더가 필요합니다");
        }
        return units.rebuild(runId);
    }

    // ------------------------------------------------------------ documents, gold list

    @GetMapping("/api/v1/systems/{code}/docs")
    public List<Map<String, Object>> docs(@PathVariable String code) {
        return docs.list(code);
    }

    @GetMapping("/api/v1/systems/{code}/docs/{docId}")
    public Map<String, Object> doc(@PathVariable String code, @PathVariable long docId) {
        return docs.get(code, docId);
    }

    /** Multipart: docKind, title?, aiUseYn?, text? and an optional file (txt·md·csv·docx·pdf). */
    @PostMapping(value = "/api/v1/systems/{code}/docs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> createDoc(@PathVariable String code, @RequestPart(value = "file", required = false) MultipartFile file,
                                         @RequestParam(required = false) String docKind, @RequestParam(required = false) String title,
                                         @RequestParam(required = false) String aiUseYn, @RequestParam(required = false) String text,
                                         @RequestHeader(value = "X-User", required = false) String user) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("docKind", docKind);
        body.put("title", title);
        body.put("aiUseYn", aiUseYn);
        body.put("text", text);
        return docs.create(code, body, bytes(file), file == null ? null : file.getOriginalFilename(), user);
    }

    /** JSON: {docKind, title, aiUseYn, text} (typed business description or glossary). */
    @PostMapping(value = "/api/v1/systems/{code}/docs", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> createDocJson(@PathVariable String code, @RequestBody Map<String, Object> body,
                                             @RequestHeader(value = "X-User", required = false) String user) {
        return docs.create(code, body == null ? Map.of() : body, null, null, user);
    }

    @PutMapping("/api/v1/systems/{code}/docs/{docId}")
    public Map<String, Object> updateDoc(@PathVariable String code, @PathVariable long docId, @RequestBody Map<String, Object> body,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        return docs.update(code, docId, body == null ? Map.of() : body, user);
    }

    @DeleteMapping("/api/v1/systems/{code}/docs/{docId}")
    public Map<String, Object> deleteDoc(@PathVariable String code, @PathVariable long docId,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        return docs.delete(code, docId, user);
    }

    /** Gold list from a CSV file (ITEM_KIND, ITEM_KEY, ITEM_NAME, PARENT_KEY). */
    @PostMapping(value = "/api/v1/systems/{code}/gold-set", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> goldSetCsv(@PathVariable String code, @RequestPart("file") MultipartFile file,
                                          @RequestParam(required = false) String title,
                                          @RequestHeader(value = "X-User", required = false) String user) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title);
        return docs.goldSet(code, body, bytes(file), file.getOriginalFilename(), user);
    }

    /** Gold list read out of a registered reference document: {fromDocId, title?}. */
    @PostMapping(value = "/api/v1/systems/{code}/gold-set", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> goldSetFromDoc(@PathVariable String code, @RequestBody Map<String, Object> body,
                                              @RequestHeader(value = "X-User", required = false) String user) {
        return docs.goldSet(code, body == null ? Map.of() : body, null, null, user);
    }

    /** Gold list vs a RUN (runId omitted = the baseline RUNs). */
    @GetMapping("/api/v1/systems/{code}/gold-compare")
    public Map<String, Object> goldCompare(@PathVariable String code, @RequestParam(required = false) Long runId,
                                           @RequestParam(required = false) Long docId) {
        return docs.compare(code, runId, docId);
    }

    private static byte[] bytes(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE) {
            throw new AnalyzerException(ErrorCode.API_001, "파일은 30MB 이하만 올릴 수 있습니다");
        }
        return file.getBytes();
    }
}
