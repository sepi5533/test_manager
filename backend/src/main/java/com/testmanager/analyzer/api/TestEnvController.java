package com.testmanager.analyzer.api;

import java.util.Map;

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
import com.testmanager.analyzer.exec.env.ExecPrefService;
import com.testmanager.analyzer.exec.env.TestEnvService;

/** Test environments (step5 E1–E3) and the execution method chosen per scenario / TC. */
@RestController
public class TestEnvController {

    private final TestEnvService envs;
    private final ExecPrefService prefs;

    public TestEnvController(TestEnvService envs, ExecPrefService prefs) {
        this.envs = envs;
        this.prefs = prefs;
    }

    @GetMapping("/api/v1/projects/{projectCode}/test-envs")
    public Map<String, Object> list(@PathVariable String projectCode, @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return envs.list(projectCode, includeDeleted);
    }

    @PostMapping("/api/v1/projects/{projectCode}/test-envs")
    public Map<String, Object> create(@PathVariable String projectCode, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return envs.create(projectCode, body == null ? Map.of() : body, requireUser(user));
    }

    @GetMapping("/api/v1/test-envs/{envId}")
    public Map<String, Object> get(@PathVariable long envId) {
        return envs.get(envId);
    }

    @PutMapping("/api/v1/test-envs/{envId}")
    public Map<String, Object> update(@PathVariable long envId, @RequestBody Map<String, Object> body,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return envs.update(envId, body == null ? Map.of() : body, requireUser(user));
    }

    @DeleteMapping("/api/v1/test-envs/{envId}")
    public Map<String, Object> delete(@PathVariable long envId, @RequestHeader(value = "X-User", required = false) String user) {
        return envs.delete(envId, requireUser(user));
    }

    @PostMapping("/api/v1/test-envs/{envId}/check")
    public Map<String, Object> check(@PathVariable long envId) {
        return envs.check(envId);
    }

    @GetMapping("/api/v1/scenarios/{scenarioId}/exec-prefs")
    public Map<String, Object> execPrefs(@PathVariable String scenarioId) {
        return prefs.get(scenarioId);
    }

    @PutMapping("/api/v1/scenarios/{scenarioId}/exec-pref")
    public Map<String, Object> saveScenarioPref(@PathVariable String scenarioId, @RequestBody Map<String, Object> body,
                                                @RequestHeader(value = "X-User", required = false) String user) {
        return prefs.saveScenario(scenarioId, body == null ? Map.of() : body, requireUser(user));
    }

    @PutMapping("/api/v1/test-cases/{tcId}/exec-pref")
    public Map<String, Object> saveCasePref(@PathVariable String tcId, @RequestBody Map<String, Object> body,
                                            @RequestHeader(value = "X-User", required = false) String user) {
        return prefs.saveCase(tcId, body == null ? Map.of() : body, requireUser(user));
    }

    private static String requireUser(String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요");
        }
        return user.strip();
    }
}
