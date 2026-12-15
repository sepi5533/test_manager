package com.testmanager.analyzer.api;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.exec.service.ExecOrderService;

/** Run order of the functions of one screen (menu): read the screens with their scenarios, save one screen's order. */
@RestController
public class ExecOrderController {

    private final ExecOrderService order;

    public ExecOrderController(ExecOrderService order) {
        this.order = order;
    }

    @GetMapping("/api/v1/projects/{projectCode}/exec-order")
    public Map<String, Object> groups(@PathVariable String projectCode, @RequestParam(required = false) Long analysisRunId) {
        return order.groups(projectCode, analysisRunId);
    }

    /** body: {menuKey, scenarioIds: [in run order]} or {menuKey, reset: true} for the default order. */
    @PutMapping("/api/v1/projects/{projectCode}/exec-order")
    @SuppressWarnings("unchecked")
    public Map<String, Object> save(@PathVariable String projectCode, @RequestBody Map<String, Object> body,
                                    @RequestHeader(value = "X-User", required = false) String user) {
        if (user == null || user.isBlank()) {
            throw new AnalyzerException(ErrorCode.API_001, "쓰기 요청에는 X-User 헤더가 필요함");
        }
        List<Object> ids = body.get("scenarioIds") instanceof List<?> l ? (List<Object>) l : List.of();
        Object key = body.get("menuKey") != null ? body.get("menuKey") : body.get("menuPath");
        return order.save(projectCode, key == null ? null : String.valueOf(key), ids, Boolean.TRUE.equals(body.get("reset")), user);
    }
}
