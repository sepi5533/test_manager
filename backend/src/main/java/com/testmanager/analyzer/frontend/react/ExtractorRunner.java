package com.testmanager.analyzer.frontend.react;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Runs resources/frontend/fe-extract.js (design 6.2). NODE: an external Node.js process with the
 * project's (or a configured) typescript.js. GRAAL: in-JVM GraalJS, only when the polyglot runtime is
 * on the classpath — the runner is chosen by the F2 PoC, so the default build ships NODE only.
 * AUTO tries NODE. Failures are reported as FE-050 and the React screens are skipped.
 */
public class ExtractorRunner {

    private final AnalyzerProperties.React settings;

    public ExtractorRunner(AnalyzerProperties.React settings) {
        this.settings = settings;
    }

    /** Facts file, or null when the extractor could not run. */
    public Path run(Path projectRoot, Path workDir, IssueCollector issues) {
        String runner = settings.getRunner() == null ? "AUTO" : settings.getRunner().toUpperCase(Locale.ROOT);
        if (runner.equals("GRAAL")) {
            boolean graal = isClassPresent("org.graalvm.polyglot.Context");
            issues.error(ErrorCode.FE_050, graal ? "GRAAL 실행기는 F2 PoC 결정 후 제공 (runner=NODE 사용)"
                    : "GraalJS 런타임이 classpath에 없음 (runner=NODE 사용)", null, null, null);
            return null;
        }
        Path ts = typescript(projectRoot);
        if (ts != null && Files.isDirectory(ts) && !Files.isRegularFile(ts.resolve("lib").resolve("typescript.js"))) {
            // TypeScript 7+ (native compiler) ships no JS compiler API (lib/typescript.js) for the extractor
            issues.error(ErrorCode.FE_050, "TypeScript JS API(lib/typescript.js) 없음: " + ts
                    + " — TypeScript 7 이상은 지원하지 않음. TypeScript 5.x를 따로 설치하고 FE_TYPESCRIPT_PATH"
                    + " (analyzer.frontend.react.typescript-path)에 그 경로를 지정", null, null, null);
            return null;
        }
        if (ts == null) {
            issues.error(ErrorCode.FE_050, "typescript.js 없음: analyzer.frontend.react.typescript-path 설정 또는 node_modules/typescript 필요",
                    null, null, null);
            return null;
        }
        try {
            Files.createDirectories(workDir);
            Path script = workDir.resolve("fe-extract.js");
            try (InputStream in = ExtractorRunner.class.getResourceAsStream("/frontend/fe-extract.js")) {
                if (in == null) {
                    issues.error(ErrorCode.FE_050, "fe-extract.js 리소스 없음", null, null, null);
                    return null;
                }
                Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
            }
            Path config = workDir.resolve("fe-config.json");
            Files.writeString(config, JsonUtil.toJson(java.util.Map.of("uiComponents", settings.getUiComponents())));
            Path out = workDir.resolve("fe-facts.jsonl");
            Path log = workDir.resolve("fe-extract.log");
            ProcessBuilder pb = new ProcessBuilder(List.of(settings.getNodePath(), script.toString(), "--root",
                    projectRoot.toString(), "--out", out.toString(), "--ts", ts.toString(), "--config", config.toString()));
            pb.redirectErrorStream(true);
            pb.redirectOutput(log.toFile());
            Process p = pb.start();
            if (!p.waitFor(settings.getTimeoutSeconds(), TimeUnit.SECONDS)) {
                p.destroyForcibly();
                issues.error(ErrorCode.FE_050, "React 추출 시간 초과 (" + settings.getTimeoutSeconds() + "초)", null, null, null);
                return null;
            }
            if (p.exitValue() != 0 || !Files.isRegularFile(out)) {
                String msg = Files.isRegularFile(log) ? Files.readString(log, StandardCharsets.UTF_8) : "";
                issues.error(ErrorCode.FE_050, "React 추출 실패 (exit " + p.exitValue() + "): " + Texts.cut(msg.strip(), 800),
                        null, null, null);
                return null;
            }
            return out;
        } catch (IOException e) {
            issues.error(ErrorCode.FE_050, "Node 실행 실패: " + e.getMessage(), null, null, null);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            issues.error(ErrorCode.FE_050, "React 추출 중단", null, null, null);
            return null;
        }
    }

    private Path typescript(Path projectRoot) {
        if (settings.getTypescriptPath() != null && !settings.getTypescriptPath().isBlank()) {
            Path p = Path.of(settings.getTypescriptPath());
            return Files.exists(p) ? p.toAbsolutePath() : null;
        }
        Path p = projectRoot.resolve("node_modules").resolve("typescript");
        return Files.isDirectory(p) ? p.toAbsolutePath() : null;
    }

    private static boolean isClassPresent(String name) {
        try {
            Class.forName(name, false, ExtractorRunner.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
