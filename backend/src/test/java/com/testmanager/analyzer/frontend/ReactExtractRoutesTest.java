package com.testmanager.analyzer.frontend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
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

    /**
     * The HTTP method a shared request(path, init) wrapper sends is the one its caller names: read through
     * `(init.method ?? 'GET').toUpperCase()` and `{ ...init, method }`, a helper returning options, or a method parameter.
     */
    @Test
    void methodThroughRequestWrapper(@TempDir Path dir) throws Exception {
        Path ts = typescript();
        assumeTrue(ts != null, "TypeScript 5 not installed");
        Path app = dir.resolve("app");
        write(app.resolve("src/shared/http.ts"), """
                interface Init { method?: string; body?: string; signal?: number }
                export async function request<T>(path: string, init: Init = {}, optional = false): Promise<T> {
                  const method = (init.method ?? 'GET').toUpperCase()
                  const response = await fetch(path, { ...init, method, credentials: 'include' })
                  return (await response.json()) as T
                }
                export const json = (method: string, body: unknown): Init => ({ method, body: JSON.stringify(body) })
                export function send(path: string, method = 'PUT') { return request(path, { method }) }
                """);
        write(app.resolve("src/features/item/ItemPage.tsx"), """
                import { json, request, send } from '../../shared/http'
                const removal = { method: 'delete' }
                export default function ItemPage({ id, init }: { id: string; init: { method?: string } }) {
                  const signal = 1
                  return <div>
                    <button onClick={() => request('/api/list')}>a</button>
                    <button onClick={() => request('/api/signal', { signal })}>b</button>
                    <button onClick={() => request('/api/create', { method: 'POST', body: '{}' })}>c</button>
                    <button onClick={() => request('/api/remove', removal)}>d</button>
                    <button onClick={() => request('/api/helper', json('PATCH', {}))}>e</button>
                    <button onClick={() => send('/api/default')}>f</button>
                    <button onClick={() => send('/api/named', 'POST')}>g</button>
                    <button onClick={() => request('/api/either', { method: id ? 'PUT' : 'POST' })}>h</button>
                    <button onClick={() => request('/api/unknown', init)}>i</button>
                    <button onClick={() => request('/api/spread', { ...removal, method: 'POST' })}>j</button>
                    <button onClick={() => request('/api/override', { method: 'POST', ...removal })}>k</button>
                  </div>
                }
                """);
        write(app.resolve("src/App.tsx"), """
                import { Route, Routes } from 'react-router-dom'
                import ItemPage from './features/item/ItemPage'
                export default function App() { return <Routes><Route path="/items" element={<ItemPage id="1" init={{}} />} /></Routes> }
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

        Map<String, Object> methods = new java.util.TreeMap<>();
        FactJsonReader.read(out).calls().forEach(c -> methods.put(String.valueOf(c.get("url")), c.get("method")));
        assertThat(methods).isEqualTo(new java.util.TreeMap<>(Map.ofEntries(Map.entry("/api/list", "GET"), Map.entry("/api/signal", "GET"),
                Map.entry("/api/create", "POST"), Map.entry("/api/remove", "DELETE"), Map.entry("/api/helper", "PATCH"),
                Map.entry("/api/default", "PUT"), Map.entry("/api/named", "POST"), Map.entry("/api/either", "{*}"),
                Map.entry("/api/unknown", "{*}"), Map.entry("/api/spread", "POST"), Map.entry("/api/override", "DELETE"))));
    }

    /**
     * Route paths built from constants (newcpms): path={paths.reports}, template paths in a loop over a string array,
     * paths[scope] in a loop over Object.keys, a path helper function, an element behind a login condition or held in
     * a local const; a component taken from a loop parameter never makes routes.tsx a screen.
     */
    @Test
    void computedRoutePaths(@TempDir Path dir) throws Exception {
        Path ts = typescript();
        assumeTrue(ts != null, "TypeScript 5 not installed");
        Path app = dir.resolve("app");
        write(app.resolve("src/features/comm/api.ts"), """
                const base = '/communication-records'
                export const paths = { records: `${base}/records`, reports: `${base}/reports` }
                export const scopes = { manage: 1, review: 2 }
                export function scopePath(scope: string) {
                  return `/company-regulations/${scope}`
                }
                """);
        write(app.resolve("src/features/comm/routes.tsx"), """
                import { lazy } from 'react'
                import { Navigate, Route } from 'react-router-dom'
                import { paths, scopes, scopePath } from './api'
                const ReportList = lazy(() => import('./ReportList'))
                const ReportRecord = lazy(() => import('./ReportRecord'))
                const RecordList = lazy(() => import('./RecordList'))
                const ScopeList = lazy(() => import('./ScopeList'))
                const keys = Object.keys(scopes) as (keyof typeof scopes)[]
                export default function routes(principal: unknown, pages: { Page: () => null }[]) {
                  const login = <Navigate to="/login" replace />
                  const records = principal ? <RecordList /> : login
                  return [
                    <Route key="r" path={paths.reports} element={principal ? <ReportList /> : login} />,
                    ...(['new', 'edit'] as const).map((mode) => (
                      <Route key={mode} path={`${paths.reports}/${mode}`} element={principal ? <ReportRecord /> : login} />
                    )),
                    <Route key="c" path={paths.records} element={records} />,
                    ...keys.map((scope) => <Route key={scope} path={scopePath(scope)} element={<ScopeList />} />),
                    ...pages.map(({ Page }) => <Route key="p" path="/dynamic" element={<Page />} />),
                  ]
                }
                """);
        for (String c : List.of("ReportList", "ReportRecord", "RecordList", "ScopeList")) {
            write(app.resolve("src/features/comm/" + c + ".tsx"), "export default function " + c + "() { return null }\n");
        }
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

        java.util.Map<String, Object> routes = new java.util.TreeMap<>();
        FactJsonReader.read(out).screens().forEach(s -> routes.put(String.valueOf(s.get("component")), s.get("route")));
        assertThat(routes).containsExactly(java.util.Map.entry("RecordList", "/communication-records/records"),
                java.util.Map.entry("ReportList", "/communication-records/reports"),
                java.util.Map.entry("ReportRecord", "/communication-records/reports/new"),
                java.util.Map.entry("ScopeList", "/company-regulations/manage"));
    }

    /**
     * Server-call URLs built by helpers (newcpms): detailPath(id), withMenuId(path, menu) with an early return, and two
     * calls through the same request() wrapper in one handler.
     */
    @Test
    void callUrlsThroughPathHelpers(@TempDir Path dir) throws Exception {
        Path ts = typescript();
        assumeTrue(ts != null, "TypeScript 5 not installed");
        Path app = dir.resolve("app");
        write(app.resolve("src/http.ts"), """
                export async function request<T>(path: string, init?: RequestInit): Promise<T> {
                  const r = await fetch(path, init)
                  return r.json() as Promise<T>
                }
                """);
        write(app.resolve("src/features/doc/api.ts"), """
                import { request } from '../../http'
                const root = '/api/v1/docs/external'
                function detailPath(id: string) {
                  return root + '/' + encodeURIComponent(id)
                }
                export function withMenuId(path: string, menuId: string) {
                  if (!path || !menuId) {
                    return path
                  }
                  const separator = path.includes('?') ? '&' : '?'
                  return `${path}${separator}${new URLSearchParams({ selectedMenuId: menuId })}`
                }
                export function readDoc(id: string) {
                  return request(detailPath(id))
                }
                """);
        write(app.resolve("src/features/doc/DocPage.tsx"), """
                import { request } from '../../http'
                import { readDoc, withMenuId } from './api'
                const api = '/api/v1/docs/holidays'
                export default function DocPage({ id, menuId }: { id: string; menuId: string }) {
                  async function save() {
                    const dup = await request<boolean>(withMenuId(`${api}/duplicate-check?date=1`, menuId))
                    if (!dup) await request(withMenuId(`${api}/create`, menuId), { method: 'POST' })
                  }
                  return <><button onClick={() => readDoc(id)}>상세</button><button onClick={save}>저장</button></>
                }
                """);
        write(app.resolve("src/App.tsx"), """
                import { Route, Routes } from 'react-router-dom'
                import DocPage from './features/doc/DocPage'
                export default function App() { return <Routes><Route path="/docs" element={<DocPage id="1" menuId="m" />} /></Routes> }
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

        assertThat(FactJsonReader.read(out).calls()).extracting(c -> c.get("url")).contains(
                "/api/v1/docs/external/{*}",
                "/api/v1/docs/holidays/duplicate-check?date=1{*}",
                "/api/v1/docs/holidays/create{*}");
    }

    /**
     * A frame around the routes (LegacyBusinessFrame) is a LAYOUT screen of its own, and its logout button reaches the
     * server through the onLogout prop App passes; a shared FilterBar's onSubmit is the one of the screen using it.
     */
    @Test
    void layoutFrameAndPropCallbacks(@TempDir Path dir) throws Exception {
        Path ts = typescript();
        assumeTrue(ts != null, "TypeScript 5 not installed");
        Path app = dir.resolve("app");
        write(app.resolve("src/api.ts"), """
                export async function logout() { await fetch('/api/v1/auth/logout', { method: 'POST' }) }
                export async function searchA() { await fetch('/api/v1/a/list') }
                export async function searchB() { await fetch('/api/v1/b/list') }
                """);
        write(app.resolve("src/Frame.tsx"), """
                import type { ReactNode } from 'react'
                export default function Frame({ onLogout, children }: { onLogout: () => Promise<void>; children: ReactNode }) {
                  async function leave() { await onLogout() }
                  return <div><button onClick={() => void leave()}>로그아웃</button>{children}</div>
                }
                """);
        write(app.resolve("src/FilterBar.tsx"), """
                export default function FilterBar(props: { onSubmit: () => void }) {
                  return <form onSubmit={() => props.onSubmit()}><button type="submit">검색</button></form>
                }
                """);
        write(app.resolve("src/PageA.tsx"), """
                import FilterBar from './FilterBar'
                import { searchA } from './api'
                export default function PageA() { return <FilterBar onSubmit={() => void searchA()} /> }
                """);
        write(app.resolve("src/PageB.tsx"), """
                import FilterBar from './FilterBar'
                import { searchB } from './api'
                export default function PageB() { return <FilterBar onSubmit={() => void searchB()} /> }
                """);
        write(app.resolve("src/App.tsx"), """
                import { Route, Routes } from 'react-router-dom'
                import Frame from './Frame'
                import PageA from './PageA'
                import PageB from './PageB'
                import { logout } from './api'
                export default function App() {
                  const onLogout = async () => { await logout() }
                  const routes = (<Routes><Route path="/a" element={<PageA />} /><Route path="/b" element={<PageB />} /></Routes>)
                  return <Frame onLogout={onLogout}>{routes}</Frame>
                }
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
        assertThat(f.screens()).anySatisfy(s -> {
            assertThat(String.valueOf(s.get("file"))).endsWith("Frame.tsx");
            assertThat(s.get("kind")).isEqualTo("LAYOUT");
        });
        java.util.function.Function<String, java.util.Set<String>> urlsOf = (screen) -> f.calls().stream()
                .filter(c -> String.valueOf(c.get("screen")).endsWith(screen)).map(c -> String.valueOf(c.get("url")))
                .collect(java.util.stream.Collectors.toSet());
        assertThat(urlsOf.apply("Frame.tsx")).contains("/api/v1/auth/logout");
        assertThat(urlsOf.apply("PageA.tsx")).contains("/api/v1/a/list").doesNotContain("/api/v1/b/list");
        assertThat(urlsOf.apply("PageB.tsx")).contains("/api/v1/b/list").doesNotContain("/api/v1/a/list");
    }

    @Test
    void callbacksGivenToProjectHooksAreScreenLoads(@TempDir Path dir) throws Exception {
        Path ts = typescript();
        assumeTrue(ts != null, "TypeScript 5 not installed");
        Path app = dir.resolve("app");
        write(app.resolve("src/useListPage.ts"), """
                import { useEffect, useState } from 'react'
                export default function useListPage<D>(o: { load: (search: string) => Promise<D> }) {
                  const [data, setData] = useState<D>()
                  useEffect(() => { void o.load('?page=1').then(setData) }, [])
                  return data
                }
                """);
        write(app.resolve("src/ListPage.tsx"), """
                import useListPage from './useListPage'
                async function request<T>(path: string): Promise<T> { return (await fetch(path)).json() }
                export default function ListPage() {
                  const data = useListPage({ load: (search) => request<string[]>(`/api/v1/approvals${search}`) })
                  return <ul>{data?.map((x) => <li key={x}>{x}</li>)}</ul>
                }
                """);
        write(app.resolve("src/App.tsx"), """
                import { Route, Routes } from 'react-router-dom'
                import ListPage from './ListPage'
                export default function App() { return <Routes><Route path="/approvals" element={<ListPage />} /></Routes> }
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
        assertThat(f.calls()).anySatisfy(c -> {
            assertThat(String.valueOf(c.get("screen"))).endsWith("ListPage.tsx");
            assertThat(String.valueOf(c.get("url"))).startsWith("/api/v1/approvals");
            assertThat(c.get("load")).isEqualTo(true);
        });
        // the files the screen uses (change impact): its own file and the hook it imports, not the router file
        assertThat(f.screenFiles()).singleElement().satisfies(r -> {
            assertThat(String.valueOf(r.get("screen"))).isEqualTo("src/ListPage.tsx");
            assertThat((List<?>) r.get("files")).extracting(x -> ((Map<?, ?>) x).get("file") + " " + ((Map<?, ?>) x).get("role"))
                    .containsExactlyInAnyOrder("src/ListPage.tsx ENTRY", "src/useListPage.ts IMPORT");
        });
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
