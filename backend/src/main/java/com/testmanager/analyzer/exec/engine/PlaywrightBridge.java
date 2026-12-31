package com.testmanager.analyzer.exec.engine;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;

import lombok.extern.slf4j.Slf4j;

/**
 * Backend side of the Playwright runner (step5 12.2). Starts {@code node tm-runner.js} with ProcessBuilder and talks
 * to it in JSON lines over stdin / stdout – one command, one answer, in the same process, so no network callback and
 * no firewall rule is needed. A command that does not answer in time stops the runner (the step becomes BLOCK).
 */
@Slf4j
public final class PlaywrightBridge implements UiDriver {

    private static final String EOF = "\u0000EOF";

    private final Process process;
    private final BufferedWriter in;
    private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
    private final long stepTimeoutMs;
    private final long deadline;
    private final AtomicLong ids = new AtomicLong();

    private PlaywrightBridge(Process p, long stepTimeoutMs, long tcTimeoutMs) {
        this.process = p;
        this.stepTimeoutMs = stepTimeoutMs;
        this.deadline = System.currentTimeMillis() + tcTimeoutMs;
        this.in = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8));
        Thread out = new Thread(() -> pump(new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8)), true),
                "tm-runner-out");
        out.setDaemon(true);
        out.start();
        Thread err = new Thread(() -> pump(new BufferedReader(new InputStreamReader(p.getErrorStream(), StandardCharsets.UTF_8)), false),
                "tm-runner-err");
        err.setDaemon(true);
        err.start();
    }

    private void pump(BufferedReader r, boolean stdout) {
        try (r) {
            String line;
            while ((line = r.readLine()) != null) {
                if (stdout) {
                    lines.add(line);
                } else {
                    log.debug("{}", line);
                }
            }
        } catch (IOException e) {
            // process ended
        } finally {
            if (stdout) {
                lines.add(EOF);
            }
        }
    }

    /** Factory for one environment; {@code null} when Phase 4 is off or the runner is not installed. */
    public static UiDriver.Factory factory(AnalyzerProperties.Playwright cfg) {
        if (cfg == null || !cfg.isEnabled() || runnerDir(cfg) == null) {
            return null;
        }
        return (baseUrl, cookies, hosts, evidenceDir) -> start(cfg, baseUrl, cookies, hosts, evidenceDir);
    }

    /** runner-dir setting, else ./runner or ../runner (backend started from its own folder). */
    public static Path runnerDir(AnalyzerProperties.Playwright cfg) {
        List<Path> cands = new ArrayList<>();
        if (cfg.getRunnerDir() != null && !cfg.getRunnerDir().isBlank()) {
            cands.add(Paths.get(cfg.getRunnerDir()));
        } else {
            cands.add(Paths.get("runner"));
            cands.add(Paths.get("..", "runner"));
        }
        for (Path p : cands) {
            if (Files.isRegularFile(p.resolve("tm-runner.js")) && Files.isDirectory(p.resolve("node_modules").resolve("playwright"))) {
                return p.toAbsolutePath().normalize();
            }
        }
        return null;
    }

    static PlaywrightBridge start(AnalyzerProperties.Playwright cfg, String baseUrl, Map<String, String> cookies, List<String> hosts,
                                  Path evidenceDir) throws UiFailure {
        Path dir = runnerDir(cfg);
        if (dir == null) {
            throw new UiFailure("UI 러너(tm-runner.js·playwright)가 설치되지 않음");
        }
        ProcessBuilder pb = new ProcessBuilder(cfg.getNodeCommand(), "tm-runner.js").directory(dir.toFile());
        if (cfg.getBrowsersPath() != null && !cfg.getBrowsersPath().isBlank()) {
            pb.environment().put("PLAYWRIGHT_BROWSERS_PATH", cfg.getBrowsersPath());
        }
        Process p;
        try {
            p = pb.start();
        } catch (IOException e) {
            throw new UiFailure("UI 러너 실행 실패(" + cfg.getNodeCommand() + "): " + e.getMessage());
        }
        PlaywrightBridge b = new PlaywrightBridge(p, cfg.getStepTimeoutSeconds() * 1000L, cfg.getTcTimeoutSeconds() * 1000L);
        Map<String, Object> init = new LinkedHashMap<>();
        init.put("baseUrl", baseUrl);
        init.put("cookies", cookies == null ? Map.of() : cookies);
        init.put("allowedHosts", hosts == null ? List.of() : hosts);
        init.put("evidenceDir", evidenceDir == null ? null : evidenceDir.toAbsolutePath().toString());
        init.put("headless", cfg.isHeadless());
        init.put("timeoutMs", cfg.getStepTimeoutSeconds() * 1000);
        try {
            Map<String, Object> r = b.send("init", null, init, 60_000);
            if (!Boolean.TRUE.equals(r.get("ok"))) {
                b.close();
                throw new UiFailure("브라우저 시작 실패: " + r.get("error"));
            }
        } catch (UiFailure e) {
            b.close();
            throw e;
        }
        return b;
    }

    Map<String, Object> send(String cmd, Integer seq, Map<String, Object> body, long timeoutMs) throws UiFailure {
        long id = ids.incrementAndGet();
        Map<String, Object> m = new LinkedHashMap<>(body == null ? Map.of() : body);
        m.put("id", id);
        m.put("cmd", cmd);
        if (seq != null) {
            m.put("seq", seq);
        }
        long wait = Math.min(timeoutMs, Math.max(1000, deadline - System.currentTimeMillis()));
        if (deadline - System.currentTimeMillis() <= 0) {
            throw new UiFailure("TC 브라우저 실행 제한 시간 초과");
        }
        try {
            in.write(JsonUtil.toJson(m));
            in.write('\n');
            in.flush();
            long until = System.currentTimeMillis() + wait;
            while (true) {
                long left = until - System.currentTimeMillis();
                String line = left <= 0 ? null : lines.poll(left, TimeUnit.MILLISECONDS);
                if (line == null) {
                    close();
                    throw new UiFailure("UI 러너 응답 없음(" + cmd + ", " + wait / 1000 + "초)");
                }
                if (EOF.equals(line)) {
                    throw new UiFailure("UI 러너가 종료됨(" + cmd + ")");
                }
                Map<String, Object> r;
                try {
                    r = JsonUtil.toMap(line);
                } catch (RuntimeException e) {
                    log.debug("runner non-json line: {}", line);
                    continue;
                }
                if ("fatal".equals(r.get("event"))) {
                    throw new UiFailure(String.valueOf(r.get("error")));
                }
                if (r.get("id") instanceof Number n && n.longValue() == id) {
                    return r;
                }
            }
        } catch (IOException e) {
            throw new UiFailure("UI 러너 통신 실패: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new UiFailure("중단됨");
        }
    }

    private long stepWait() {
        return stepTimeoutMs * 2 + 15_000; // the runner's own timeouts plus screenshot time
    }

    @Override
    public Map<String, Object> gotoUrl(int seq, String url) throws UiFailure {
        return send("goto", seq, Map.of("url", url), stepWait());
    }

    @Override
    public Map<String, Object> openAndWait(int seq, String url, String waitMethod, String waitUrl) throws UiFailure {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("url", url);
        b.put("waitFor", waitFor(waitMethod, waitUrl));
        return send("goto", seq, b, stepWait());
    }

    private static Map<String, Object> waitFor(String method, String url) {
        Map<String, Object> w = new LinkedHashMap<>();
        w.put("url", url);
        w.put("method", method);
        return w;
    }

    @Override
    public Map<String, Object> postForm(int seq, String url, Map<String, String> form) throws UiFailure {
        return send("goto", seq, Map.of("url", url, "method", "POST", "form", form), stepWait());
    }

    @Override
    public Map<String, Object> fill(int seq, List<Map<String, Object>> fields) throws UiFailure {
        return send("fill", seq, Map.of("fields", fields), stepWait() + fields.size() * 2000L);
    }

    @Override
    public Map<String, Object> click(int seq, String text, List<String> locators, String waitMethod, String waitUrl) throws UiFailure {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("text", text);
        b.put("locators", locators == null ? List.of() : locators);
        if (waitUrl != null) {
            b.put("waitFor", waitFor(waitMethod, waitUrl));
        }
        return send("click", seq, b, stepWait());
    }

    @Override
    public Map<String, Object> observe(int seq) throws UiFailure {
        return send("observe", seq, Map.of(), stepWait());
    }

    @Override
    public Map<String, Object> research(int seq, List<Map<String, Object>> filters, List<String> find) throws UiFailure {
        return send("research", seq, Map.of("filters", filters, "find", find), stepWait() * 2);
    }

    @Override
    public void close() {
        if (!process.isAlive()) {
            return;
        }
        try {
            in.write("{\"cmd\":\"close\"}\n");
            in.flush();
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        } catch (IOException e) {
            process.destroyForcibly();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
    }

    /** Captures a local HTML file as a PNG; @return null when done, else why not. The page runs no script and loads nothing. */
    public static String capture(AnalyzerProperties.Playwright cfg, Path html, Path png) {
        Path dir = cfg.isEnabled() ? runnerDir(cfg) : null;
        if (dir == null) {
            return "UI 러너가 꺼져 있거나 설치되지 않음";
        }
        Path out = null;
        try {
            out = Files.createTempFile("tm-capture", ".log");
            ProcessBuilder pb = new ProcessBuilder(cfg.getNodeCommand(), "tm-runner.js", "--capture", html.toAbsolutePath().toString(),
                    png.toAbsolutePath().toString()).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(out.toFile());
            if (cfg.getBrowsersPath() != null && !cfg.getBrowsersPath().isBlank()) {
                pb.environment().put("PLAYWRIGHT_BROWSERS_PATH", cfg.getBrowsersPath());
            }
            Process p = pb.start();
            if (!p.waitFor(60, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return "화면 캡처 시간 초과";
            }
            return p.exitValue() == 0 && Files.isRegularFile(png) ? null : "화면 캡처 실패: " + Files.readString(out).strip();
        } catch (IOException e) {
            return "화면 캡처 실패: " + e.getMessage();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "중단됨";
        } finally {
            try {
                if (out != null) {
                    Files.deleteIfExists(out);
                }
            } catch (IOException e) {
                log.debug("{}", e.toString());
            }
        }
    }

    /** [Playwright 점검]: node version, runner folder, self test (Chromium renders, a dialog is handled, a screenshot is taken). */
    public static Map<String, Object> check(AnalyzerProperties.Playwright cfg) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("enabled", cfg.isEnabled());
        Path dir = runnerDir(cfg);
        out.put("runnerDir", dir == null ? null : dir.toString());
        if (dir == null) {
            out.put("ok", false);
            out.put("message", "runner 폴더(tm-runner.js, node_modules/playwright)를 찾지 못함 — runner 폴더에서 npm install, npx playwright install chromium");
            return out;
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(cfg.getNodeCommand(), "tm-runner.js", "--selftest").directory(dir.toFile()).redirectErrorStream(true);
            if (cfg.getBrowsersPath() != null && !cfg.getBrowsersPath().isBlank()) {
                pb.environment().put("PLAYWRIGHT_BROWSERS_PATH", cfg.getBrowsersPath());
            }
            Process p = pb.start();
            String text = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(60, TimeUnit.SECONDS)) {
                p.destroyForcibly();
            }
            String last = null;
            for (String l : text.split("\\R")) {
                if (l.strip().startsWith("{")) {
                    last = l.strip();
                }
            }
            Map<String, Object> r = last == null ? Map.of("ok", false, "error", text.strip()) : JsonUtil.toMap(last);
            out.putAll(r);
            out.put("message", Boolean.TRUE.equals(r.get("ok")) ? "브라우저 실행 가능 (Chromium " + r.get("browser") + ", Node " + r.get("node") + ")"
                    : "자체 시험 실패: " + r.get("error"));
        } catch (IOException e) {
            out.put("ok", false);
            out.put("message", "node 실행 실패(" + cfg.getNodeCommand() + "): " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            out.put("ok", false);
        }
        return out;
    }
}
