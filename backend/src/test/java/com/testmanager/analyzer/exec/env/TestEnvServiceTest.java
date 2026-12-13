package com.testmanager.analyzer.exec.env;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.config.AnalyzerProperties;

class TestEnvServiceTest {

    private final TestEnvService svc = new TestEnvService(new DriverManagerDataSource(), new AnalyzerProperties(), 8080,
            "http://localhost:5510,http://127.0.0.1:5510");

    private static Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    void validCpmsEnvironment() {
        Map<String, Object> v = svc.values(body("envName", "cpms 로컬", "envKind", "dev", "baseUrl", "http://localhost:8090/",
                "healthPath", "/login.do", "authKind", "FORM",
                "auth", Map.of("loginUrl", "/login.do", "loginId", "tester", "idField", "userId"),
                "defaultSchema", "lcs", "vars", "{\"compCd\":\"1000\"}"), null);
        assertEquals("DEV", v.get("envKind"));
        assertEquals("http://localhost:8090", v.get("baseUrl"));
        assertEquals("LCS", v.get("defaultSchema"));
        assertEquals("GLOBAL", v.get("dbMode"));
        assertEquals("L1", v.get("cleanupLevel"));
        assertTrue(((String) v.get("authJson")).contains("\"loginId\":\"tester\""));
        assertTrue(((String) v.get("varsJson")).contains("compCd"));
        assertNull(v.get("allowedHosts"));
    }

    @Test
    void productionIsRefused() {
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "운영", "envKind", "PROD", "baseUrl", "http://cpms.example.com"), null));
    }

    @Test
    void testManagerItselfIsRefused() {
        for (String url : List.of("http://localhost:8080", "http://127.0.0.1:8080/api", "http://localhost:5510")) {
            assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", url), null), url);
        }
        svc.refuseSelf(URI.create("http://localhost:8090"));
        svc.refuseSelf(URI.create("http://192.168.123.100:8080"));
    }

    @Test
    void badValuesAreRefused() {
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "", "baseUrl", "http://h:1"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "ftp://h"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "http://h:1", "healthPath", "login.do"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "http://h:1", "authKind", "FORM"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "http://h:1", "defaultSchema", "LCS; drop"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "http://h:1", "dbMode", "OWN"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "http://h:1", "vars", "not json"), null));
        assertThrows(AnalyzerException.class, () -> svc.values(body("envName", "x", "baseUrl", "http://h:1", "maxParallel", 9), null));
    }

    @Test
    void allowedHostsAlwaysContainBaseHost() {
        Map<String, Object> v = svc.values(body("envName", "x", "baseUrl", "http://10.0.0.5:8090", "allowedHosts", "sso.local"), null);
        assertEquals("10.0.0.5,sso.local", v.get("allowedHosts"));
        assertEquals(List.of("h", "a"), TestEnvService.allowedHosts("a", "http://h:1"));
    }

    @Test
    void channelDefaults() {
        assertEquals("AUTO", ExecPrefService.defaultMode("API"));
        assertEquals("ASSIST", ExecPrefService.defaultMode("UI"));
        assertEquals("MANUAL", ExecPrefService.defaultMode("BATCH"));
        assertNull(ExecPrefService.autoBlocked("API"));
        assertTrue(ExecPrefService.autoBlocked("MQ") != null);
    }
}
