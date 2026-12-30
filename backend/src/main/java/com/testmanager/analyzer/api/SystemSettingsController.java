package com.testmanager.analyzer.api;

import java.io.IOException;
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
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.system.SystemMenuSourceService;
import com.testmanager.analyzer.system.SystemSecretService;
import com.testmanager.analyzer.system.rule.AnalyzeRuleService;

/**
 * System master API, phase 2 (system_info_manager 5.7): menu source, analysis rules and their history, the effective
 * settings of the next RUN and the system secrets. Changes need the X-User header. Secret values are never returned.
 */
@RestController
public class SystemSettingsController {

    private final SystemMenuSourceService menus;
    private final AnalyzeRuleService rules;
    private final SystemSecretService secrets;

    public SystemSettingsController(SystemMenuSourceService menus, AnalyzeRuleService rules, SystemSecretService secrets) {
        this.menus = menus;
        this.rules = rules;
        this.secrets = secrets;
    }

    // ------------------------------------------------------------ menu source

    @GetMapping("/api/v1/systems/{code}/menu-source")
    public Map<String, Object> menuSource(@PathVariable String code) {
        return menus.get(code);
    }

    @PutMapping("/api/v1/systems/{code}/menu-source")
    public Map<String, Object> saveMenuSource(@PathVariable String code, @RequestBody Map<String, Object> body,
                                              @RequestHeader(value = "X-User", required = false) String user) {
        return menus.save(code, body == null ? Map.of() : body, user);
    }

    /** Preview with the saved settings overlaid by "settings" (JSON text, unsaved form values) and an optional CSV file. */
    @PostMapping(value = "/api/v1/systems/{code}/menu-source/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> previewMenus(@PathVariable String code, @RequestPart(value = "file", required = false) MultipartFile file,
                                            @RequestParam(value = "settings", required = false) String settings,
                                            @RequestHeader(value = "X-User", required = false) String user) throws IOException {
        return menus.preview(code, settingsBody(settings), bytes(file), file == null ? null : file.getOriginalFilename(), user);
    }

    @PostMapping(value = "/api/v1/systems/{code}/menu-source/preview", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> previewMenusJson(@PathVariable String code, @RequestBody(required = false) Map<String, Object> body,
                                                @RequestHeader(value = "X-User", required = false) String user) {
        return menus.preview(code, body == null ? Map.of() : body, null, null, user);
    }

    /** DB_QUERY connection check: {dbUrl, dbUsername, dbPassword?, envId?} over the saved settings; the password is never returned. */
    @PostMapping("/api/v1/systems/{code}/menu-source/test-connection")
    public Map<String, Object> testMenuDb(@PathVariable String code, @RequestBody(required = false) Map<String, Object> body,
                                          @RequestHeader(value = "X-User", required = false) String user) {
        return menus.testConnection(code, body == null ? Map.of() : body, user);
    }

    /** The loaded menus as an Excel-readable CSV; leaf menus without an entry URL are marked. */
    @GetMapping("/api/v1/systems/{code}/menu-source/csv")
    public org.springframework.http.ResponseEntity<String> menuCsv(@PathVariable String code) {
        String body = menus.exportCsv(code);
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"menu_" + code.replaceAll("[^A-Za-z0-9_.-]", "_") + ".csv\"")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8)).body(body);
    }

    /** Reads the menus with the saved settings (FILE_CSV: the uploaded file) and stores them for the next RUN. */
    @PostMapping("/api/v1/systems/{code}/menu-source/load")
    public Map<String, Object> loadMenus(@PathVariable String code, @RequestPart(value = "file", required = false) MultipartFile file,
                                         @RequestHeader(value = "X-User", required = false) String user) throws IOException {
        return menus.load(code, bytes(file), file == null ? null : file.getOriginalFilename(), user);
    }

    // ------------------------------------------------------------ analysis rules

    @GetMapping("/api/v1/analyze-rules/catalog")
    public List<Map<String, Object>> catalog() {
        return rules.catalog();
    }

    @GetMapping("/api/v1/systems/{code}/rules")
    public Map<String, Object> rules(@PathVariable String code) {
        return rules.list(code);
    }

    @PutMapping("/api/v1/systems/{code}/rules/{key:.+}")
    public Map<String, Object> putRule(@PathVariable String code, @PathVariable String key, @RequestBody Map<String, Object> body,
                                       @RequestHeader(value = "X-User", required = false) String user) {
        return rules.put(code, key, body == null ? Map.of() : body, user);
    }

    @DeleteMapping("/api/v1/systems/{code}/rules/{key:.+}")
    public Map<String, Object> resetRule(@PathVariable String code, @PathVariable String key,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        return rules.reset(code, key, user);
    }

    @GetMapping("/api/v1/systems/{code}/rules/history")
    public List<Map<String, Object>> ruleHistory(@PathVariable String code, @RequestParam(defaultValue = "100") int size) {
        return rules.history(code, size);
    }

    @GetMapping("/api/v1/systems/{code}/effective-settings")
    public Map<String, Object> effective(@PathVariable String code, @RequestParam(required = false) Long sourceId) {
        return rules.effective(code, sourceId);
    }

    // ------------------------------------------------------------ secrets

    @GetMapping("/api/v1/systems/{code}/secrets")
    public List<Map<String, Object>> secrets(@PathVariable String code) {
        return secrets.status(code);
    }

    /** Stores ({"value": "..."}) or removes ({"value": ""} / DELETE) a secret. The value is never returned. */
    @PutMapping("/api/v1/systems/{code}/secrets/{kind}")
    public Map<String, Object> putSecret(@PathVariable String code, @PathVariable String kind, @RequestBody Map<String, Object> body,
                                         @RequestHeader(value = "X-User", required = false) String user) {
        Object v = body == null ? null : body.get("value");
        return secrets.put(code, kind, v == null ? null : String.valueOf(v), user);
    }

    @DeleteMapping("/api/v1/systems/{code}/secrets/{kind}")
    public Map<String, Object> deleteSecret(@PathVariable String code, @PathVariable String kind,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return secrets.put(code, kind, null, user);
    }

    private static byte[] bytes(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > 20L * 1024 * 1024) {
            throw new AnalyzerException(ErrorCode.API_001, "파일은 20MB 이하만 올릴 수 있습니다");
        }
        return file.getBytes();
    }

    private static Map<String, Object> settingsBody(String settings) {
        if (settings == null || settings.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, Object> m = JsonUtil.toMap(settings);
            return m == null ? Map.of() : m;
        } catch (RuntimeException e) {
            throw new AnalyzerException(ErrorCode.API_001, "settings는 JSON 객체여야 합니다");
        }
    }
}
