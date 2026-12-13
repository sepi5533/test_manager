package com.testmanager.analyzer.api;

import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.workbench.AppSettingsService;

/** Test Manager home screen settings: AI of test generation and the target DB of the SQL runner. */
@RestController
public class SettingsController {

    private final AppSettingsService settings;

    public SettingsController(AppSettingsService settings) {
        this.settings = settings;
    }

    @GetMapping("/api/v1/settings")
    public Map<String, Object> get() {
        return settings.get();
    }

    @PutMapping("/api/v1/settings/ai")
    public Map<String, Object> saveAi(@RequestBody Map<String, Object> body, @RequestHeader(value = "X-User", required = false) String user) {
        return settings.saveAi(body == null ? Map.of() : body, requireUser(user));
    }

    @PostMapping("/api/v1/settings/ai/test")
    public Map<String, Object> testAi(@RequestBody(required = false) Map<String, Object> body) {
        return settings.testAi(body == null ? Map.of() : body);
    }

    @PutMapping("/api/v1/settings/target-db")
    public Map<String, Object> saveTargetDb(@RequestBody Map<String, Object> body,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return settings.saveTargetDb(body == null ? Map.of() : body, requireUser(user));
    }

    @PostMapping("/api/v1/settings/target-db/test")
    public Map<String, Object> testTargetDb(@RequestBody(required = false) Map<String, Object> body) {
        return settings.testTargetDb(body == null ? Map.of() : body);
    }

    /** Drops the saved values of a section (ai | target-db); the yml / .env values apply after a restart. */
    @DeleteMapping("/api/v1/settings/{section}")
    public Map<String, Object> reset(@PathVariable String section, @RequestHeader(value = "X-User", required = false) String user) {
        return settings.reset(section, requireUser(user));
    }

    private static String requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요");
        }
        return user.strip();
    }
}
