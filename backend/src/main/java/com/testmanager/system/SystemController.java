package com.testmanager.system;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Environment check used by the frontend status bar. */
@Slf4j
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemController {

    private final SystemMapper systemMapper;

    @Value("${spring.application.name}")
    private String appName;

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        return Map.of("app", appName, "status", "UP");
    }

    @GetMapping("/db")
    public ResponseEntity<Map<String, Object>> db() {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            DbStatus status = systemMapper.selectDbStatus();
            body.put("status", "UP");
            body.put("dbTime", status.dbTime());
            body.put("user", status.currentUser());
            body.put("pdb", status.containerName());
            return ResponseEntity.ok(body);
        } catch (RuntimeException e) {
            log.warn("DB check failed", e);
            body.put("status", "DOWN");
            body.put("error", e.getClass().getSimpleName());
            return ResponseEntity.status(503).body(body);
        }
    }
}
