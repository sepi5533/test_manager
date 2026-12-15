package com.testmanager.analyzer.frontend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.frontend.react.FactJsonReader;

/**
 * fe-extract.js on a React app that builds its routes outside {@code <Routes>} (feature routes.tsx returning
 * {@code <Route>} arrays) and maps old menu URLs with {@code legacyPaths}. Needs node and TypeScript 5
 * (FE_TYPESCRIPT_PATH or tools/typescript5); skipped otherwise.
 */
class ReactExtractRoutesTest {

    @Test
    void routeArraysAndLegacyPaths(@TempDir Path dir) throws Exception {
        Path ts = typescript();
        assumeTrue(ts != null, "TypeScript 5 not installed");
        Path app = dir.resolve("app");
        write(app.resolve("src/features/holiday/routes.tsx"), """
                import { lazy } from 'react'
                import { Route } from 'react-router-dom'
                const HolidayPage = lazy(() => import('./HolidayPage'))
                export default function routes() {
                  return [<Route key="h" path="/system-admin/holidays" element={<HolidayPage />} />]
                }
                """);
        write(app.resolve("src/features/holiday/HolidayPage.tsx"), """
                export default function HolidayPage({ own }: { own?: boolean }) {
                  const api = own ? '/api/v1/holidays' : '/api/v1/system-admin/holidays'
                  return <button onClick={() => fetch(`${api}/detail`)}>상세</button>
                }
                """);
        write(app.resolve("src/features/holiday/routeMeta.ts"), """
                const base = '/system-admin/holidays'
                export const legacyPaths = {
                  '/cosy/restde/list.do': '/system-admin/holidays',
                  '/cosy/restde/view.do': `${base}/detail`,
                  '/cosy/restde/run.do': window.location.pathname,
                }
                export const legacyMenuPaths = { '/cosy/x.do': (p: string) => '/x/' + p }
                """);
        write(app.resolve("src/App.tsx"), """
                import { Route, Routes } from 'react-router-dom'
                function NotFound() { return null }
                export default function App() { return <Routes><Route path="*" element={<NotFound />} /></Routes> }
                """);
        Path script = dir.resolve("fe-extract.js");
        try (InputStream in = getClass().getResourceAsStream("/frontend/fe-extract.js")) {
            Files.copy(in, script);
        }
        Path out = dir.resolve("facts.jsonl");
        Process p = new ProcessBuilder(List.of("node", script.toString(), "--root", app.toString(), "--out", out.toString(),
                "--ts", ts.toString())).redirectErrorStream(true).start();
        String log = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(p.waitFor(60, TimeUnit.SECONDS)).isTrue();
        assertThat(p.exitValue()).as(log).isZero();

        FactJsonReader.Facts f = FactJsonReader.read(out);
        assertThat(f.screens()).extracting(s -> s.get("route")).containsExactly("/system-admin/holidays"); // "*" route skipped
        assertThat(String.valueOf(f.screens().get(0).get("file"))).endsWith("HolidayPage.tsx");
        assertThat(f.calls()).extracting(c -> c.get("url")) // `cond ? a : b` base: one call per alternative
                .contains("/api/v1/holidays/detail", "/api/v1/system-admin/holidays/detail");
        assertThat(f.aliases()).containsExactly(java.util.Map.entry("/cosy/restde/list.do", "/system-admin/holidays"),
                java.util.Map.entry("/cosy/restde/view.do", "/system-admin/holidays/detail")); // run-time value skipped
    }

    private static Path typescript() {
        try {
            if (new ProcessBuilder("node", "-v").start().waitFor() != 0) {
                return null;
            }
        } catch (Exception e) {
            return null;
        }
        String env = System.getenv("FE_TYPESCRIPT_PATH");
        for (Path p : new Path[] {env == null ? null : Path.of(env), Path.of("../tools/typescript5/node_modules/typescript")}) {
            if (p != null && Files.isRegularFile(p.resolve("lib/typescript.js"))) {
                return p.toAbsolutePath();
            }
        }
        return null;
    }

    private static void write(Path p, String text) throws Exception {
        Files.createDirectories(p.getParent());
        Files.writeString(p, text);
    }
}
