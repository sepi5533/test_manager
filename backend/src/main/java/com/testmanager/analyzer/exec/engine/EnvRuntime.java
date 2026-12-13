package com.testmanager.analyzer.exec.engine;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.env.TestEnvService;

/**
 * Everything the step executors need of one test environment (step5 5.1): base URL, allowed hosts,
 * login settings with their secrets, error patterns, variables and the verification DB. Secrets stay
 * in memory only.
 */
public record EnvRuntime(long envId, String envName, String baseUrl, List<String> allowedHosts, String authKind,
                         Map<String, Object> auth, String loginPassword, String authValue, List<String> errorPatterns,
                         Map<String, Object> vars, int timeoutSec, String dbMode, String dbUrl, String dbUser,
                         String dbPassword, String defaultSchema, int dbQueryTimeoutSec, int dbMaxRows) {

    @SuppressWarnings("unchecked")
    public static EnvRuntime of(Map<String, Object> view, Map<String, String> secrets, AnalyzerProperties props) {
        String base = strip(String.valueOf(view.get("baseUrl")));
        List<String> patterns = new ArrayList<>();
        Object ep = view.get("errorPatterns");
        if (ep != null) {
            for (String line : String.valueOf(ep).split("\\R")) {
                if (!line.isBlank()) {
                    patterns.add(line.strip());
                }
            }
        }
        String mode = String.valueOf(view.getOrDefault("dbMode", "GLOBAL"));
        AnalyzerProperties.TargetDb t = props.getTestgen().getTargetDb();
        String url;
        String user;
        String pw;
        if ("OWN".equals(mode)) {
            url = (String) view.get("dbUrl");
            user = (String) view.get("dbUsername");
            pw = secrets.get("DB_PASSWORD");
        } else if ("GLOBAL".equals(mode) && t.isEnabled()) {
            url = t.getUrl();
            user = t.getUsername();
            pw = t.getPassword();
        } else {
            url = null;
            user = null;
            pw = null;
        }
        Object timeout = view.get("requestTimeoutSec");
        return new EnvRuntime(((Number) view.get("envId")).longValue(), String.valueOf(view.get("envName")), base,
                TestEnvService.allowedHosts((String) view.get("allowedHosts"), base),
                String.valueOf(view.getOrDefault("authKind", "NONE")),
                view.get("auth") instanceof Map<?, ?> a ? (Map<String, Object>) a : Map.of(),
                secrets.get("LOGIN_PASSWORD"), secrets.get("AUTH_VALUE"), patterns,
                view.get("vars") instanceof Map<?, ?> v ? (Map<String, Object>) v : Map.of(),
                timeout instanceof Number n ? n.intValue() : props.getExec().getHttpTimeoutSeconds(),
                mode, url, user, pw, (String) view.get("defaultSchema"), Math.max(1, t.getQueryTimeoutSeconds()),
                Math.max(1, t.getMaxRows()));
    }

    public boolean dbAvailable() {
        return !"NONE".equals(dbMode) && dbUrl != null && !dbUrl.isBlank();
    }

    public boolean hostAllowed(URI u) {
        return u.getHost() != null && allowedHosts.stream().anyMatch(h -> h.equalsIgnoreCase(u.getHost()));
    }

    public String str(String key, String dflt) {
        Object o = auth.get(key);
        return o == null || String.valueOf(o).isBlank() ? dflt : String.valueOf(o);
    }

    private static String strip(String s) {
        String r = s == null ? "" : s.strip();
        while (r.endsWith("/")) {
            r = r.substring(0, r.length() - 1);
        }
        return r;
    }
}
