package com.testmanager.analyzer.api;

import java.io.IOException;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.testmanager.analyzer.exec.mail.MockMailServer;
import com.testmanager.analyzer.system.SysValues;

/** The mock mail server of batch tests: status with the received mails, start, stop, clear. */
@RestController
@RequestMapping("/api/v1/mock-mail")
public class MockMailController {

    private final MockMailServer mail;

    public MockMailController(MockMailServer mail) {
        this.mail = mail;
    }

    @GetMapping
    public Map<String, Object> status() {
        return mail.status();
    }

    @PostMapping("/start")
    public Map<String, Object> start(@RequestParam(defaultValue = "2525") int port, @RequestHeader(value = "X-User", required = false) String user) {
        SysValues.requireUser(user);
        if (port < 1024 || port > 65535) {
            throw SysValues.bad("포트는 1024~65535여야 합니다: " + port);
        }
        try {
            return mail.start(port);
        } catch (IOException e) {
            throw SysValues.bad("모의 메일 서버를 켜지 못했습니다 (포트 " + port + "): " + e.getMessage());
        }
    }

    @PostMapping("/stop")
    public Map<String, Object> stop(@RequestHeader(value = "X-User", required = false) String user) {
        SysValues.requireUser(user);
        mail.stop();
        return mail.status();
    }

    @DeleteMapping("/mails")
    public Map<String, Object> clear(@RequestHeader(value = "X-User", required = false) String user) {
        SysValues.requireUser(user);
        mail.clear();
        return mail.status();
    }
}
