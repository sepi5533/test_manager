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

import com.testmanager.analyzer.system.doc.ReqDocSourceService;

/**
 * Requirement definition documents of a system, backend (program documents) and frontend (screen documents) apart:
 * list file / folder / file pattern per scope, preview of the documents found, load into the requirement list.
 */
@RestController
public class SystemReqDocController {

    private final ReqDocSourceService service;

    public SystemReqDocController(ReqDocSourceService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/systems/{code}/req-docs")
    public Map<String, Object> get(@PathVariable String code) {
        return service.get(code);
    }

    /** Body {listFilePath?, folderPath?, filePattern?, useYn?}; scope BACKEND or FRONTEND. */
    @PutMapping("/api/v1/systems/{code}/req-docs/{scope}")
    public Map<String, Object> save(@PathVariable String code, @PathVariable String scope, @RequestBody Map<String, Object> body,
                                    @RequestHeader(value = "X-User", required = false) String user) {
        return service.save(code, scope, body == null ? Map.of() : body, user);
    }

    @GetMapping("/api/v1/systems/{code}/req-docs/{scope}/scan")
    public Map<String, Object> scan(@PathVariable String code, @PathVariable String scope) {
        return service.scan(code, scope);
    }

    @PostMapping("/api/v1/systems/{code}/req-docs/{scope}/load")
    public Map<String, Object> load(@PathVariable String code, @PathVariable String scope,
                                    @RequestHeader(value = "X-User", required = false) String user) {
        return service.load(code, scope, user);
    }

    @DeleteMapping("/api/v1/systems/{code}/req-docs/{scope}/load")
    public Map<String, Object> unload(@PathVariable String code, @PathVariable String scope,
                                      @RequestHeader(value = "X-User", required = false) String user) {
        return service.unload(code, scope, user);
    }

    /** Text of the list file (path omitted) or of one document (path relative to the folder). */
    @GetMapping("/api/v1/systems/{code}/req-docs/{scope}/text")
    public Map<String, Object> text(@PathVariable String code, @PathVariable String scope, @RequestParam(required = false) String path) {
        return service.text(code, scope, path);
    }
}
