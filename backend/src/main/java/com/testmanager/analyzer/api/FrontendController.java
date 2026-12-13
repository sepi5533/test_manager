package com.testmanager.analyzer.api;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.CaptureFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.frontend.service.FrontendService;

import jakarta.servlet.http.HttpServletRequest;

/** Frontend analyzer API (frontend design 11.1). */
@RestController
public class FrontendController {

    private static final String MD = "text/markdown;charset=UTF-8";
    private static final String CSV = "text/csv;charset=UTF-8";

    private final FrontendService fe;

    public FrontendController(FrontendService fe) {
        this.fe = fe;
    }

    @GetMapping("/api/v1/runs/{runId}/fe/menus")
    public List<Map<String, Object>> menus(@PathVariable long runId, @RequestParam(required = false) String group,
                                           @RequestParam(required = false) String q, @RequestParam(required = false) String mapStatus) {
        return fe.menus(runId, group, q, mapStatus);
    }

    @GetMapping("/api/v1/runs/{runId}/fe/menus/{menuId}/screens")
    public List<Map<String, Object>> menuScreens(@PathVariable long runId, @PathVariable String menuId) {
        return fe.menuScreens(runId, menuId);
    }

    @GetMapping("/api/v1/runs/{runId}/fe/menus/{menuId}/programs")
    public List<MenuProgramFact> menuPrograms(@PathVariable long runId, @PathVariable String menuId) {
        return fe.menuPrograms(runId, menuId);
    }

    @GetMapping("/api/v1/runs/{runId}/fe/screens/{screenId}")
    public Map<String, Object> screen(@PathVariable long runId, @PathVariable long screenId) {
        return fe.screen(runId, screenId);
    }

    /** Without matchStatus: every call that is not MATCHED (NO_HANDLER, AMBIGUOUS, UNRESOLVED). */
    @GetMapping("/api/v1/runs/{runId}/fe/calls")
    public List<ApiCallFact> calls(@PathVariable long runId, @RequestParam(required = false) String matchStatus) {
        return fe.calls(runId, matchStatus);
    }

    @GetMapping("/api/v1/runs/{runId}/fe/reports/menu-screen.{format}")
    public ResponseEntity<String> menuScreenReport(@PathVariable long runId, @PathVariable String format) {
        return text(fe.menuScreenReport(runId, format(format)), format, "menu-screen-" + runId);
    }

    @GetMapping("/api/v1/runs/{runId}/fe/reports/menu-program.{format}")
    public ResponseEntity<String> menuProgramReport(@PathVariable long runId, @PathVariable String format) {
        return text(fe.menuProgramReport(runId, format(format)), format, "menu-program-" + runId);
    }

    @GetMapping(value = "/api/v1/runs/{runId}/fe/reports/gold-diff", produces = MD)
    public String goldDiff(@PathVariable long runId) {
        return fe.goldDiff(runId);
    }

    @PostMapping(value = "/api/v1/runs/{runId}/fe/captures", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CaptureFact capture(@PathVariable long runId, @RequestPart("file") MultipartFile file, @RequestParam String baseUrl,
                               @RequestParam(required = false) String menuId,
                               @RequestParam(defaultValue = "PW_RECORDER") String captureTool,
                               @RequestParam(required = false) String capturedBy, HttpServletRequest http) throws IOException {
        if (!List.of("PW_RECORDER", "HAR", "PW_TRACE").contains(captureTool)) {
            throw new AnalyzerException(ErrorCode.API_001, "captureTool must be PW_RECORDER, HAR or PW_TRACE");
        }
        String user = http.getRemoteUser() != null ? http.getRemoteUser() : capturedBy;
        return fe.ingestCapture(runId, file.getBytes(), baseUrl, menuId, captureTool, user);
    }

    @PostMapping(value = "/api/v1/projects/{code}/fe/menus/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importMenus(@PathVariable String code, @RequestPart("file") MultipartFile file) throws IOException {
        return fe.importMenus(code, file.getBytes(), file.getOriginalFilename());
    }

    @PostMapping(value = "/api/v1/projects/{code}/fe/gold", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importGold(@PathVariable String code, @RequestPart("file") MultipartFile file) throws IOException {
        return fe.importGold(code, file.getBytes());
    }

    @GetMapping("/api/v1/projects/{code}/fe/mappings")
    public List<UserDecision> decisions(@PathVariable String code, @RequestParam(defaultValue = "true") boolean activeOnly) {
        return fe.decisions(code, activeOnly);
    }

    @PostMapping("/api/v1/projects/{code}/fe/mappings")
    public UserDecision addDecision(@PathVariable String code, @RequestBody UserDecision d, HttpServletRequest http) {
        return fe.addDecision(code, d, http.getRemoteUser() != null ? http.getRemoteUser() : d.getDecidedBy());
    }

    @DeleteMapping("/api/v1/projects/{code}/fe/mappings/{decisionId}")
    public ResponseEntity<Void> deactivate(@PathVariable String code, @PathVariable long decisionId, HttpServletRequest http) {
        fe.deactivateDecision(code, decisionId, http.getRemoteUser());
        return ResponseEntity.noContent().build();
    }

    private static String format(String f) {
        if (!"md".equals(f) && !"csv".equals(f)) {
            throw new AnalyzerException(ErrorCode.API_001, "format must be md or csv");
        }
        return f;
    }

    private static ResponseEntity<String> text(String body, String format, String name) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "csv".equals(format) ? CSV : MD)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + name + "." + format + "\"")
                .body(body);
    }
}
