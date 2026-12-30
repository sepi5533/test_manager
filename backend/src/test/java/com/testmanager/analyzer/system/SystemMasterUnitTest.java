package com.testmanager.analyzer.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.system.SystemBootstrap.RunInfo;
import com.testmanager.analyzer.system.SystemBootstrap.SystemPlan;

/** System master phase 1 rules that need no database (system_info_manager 4.8 단위 테스트). */
class SystemMasterUnitTest {

    private static Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    // ------------------------------------------------------------ system values

    @Test
    void systemCodeFormat() {
        assertEquals("cpms_webcontent", SysValues.requireCode(" cpms_webcontent "));
        assertEquals("a.b-c_1", SysValues.requireCode("a.b-c_1"));
        for (String bad : new String[] {null, "", "cpms web", "한글", "a/b", "x".repeat(51)}) {
            assertThrows(AnalyzerException.class, () -> SysValues.requireCode(bad), String.valueOf(bad));
        }
    }

    @Test
    void systemValuesDefaultsAndCodes() {
        Map<String, Object> v = TargetSystemService.values(body("systemName", "CPMS 준법지원시스템", "framework", "egov",
                "languageLevel", "java_8", "sourceCharset", "ms949"), null);
        assertEquals("WEB_SSR", v.get("systemType"));
        assertEquals("ACTIVE", v.get("status"));
        assertEquals("EGOV", v.get("framework"));
        assertEquals("JAVA_8", v.get("languageLevel"));
        assertEquals("MS949", v.get("sourceCharset"));
        assertThrows(AnalyzerException.class, () -> TargetSystemService.values(body("systemType", "WEB_SSR"), null));
        assertThrows(AnalyzerException.class, () -> TargetSystemService.values(body("systemName", "x", "systemType", "DESKTOP"), null));
        assertThrows(AnalyzerException.class, () -> TargetSystemService.values(body("systemName", "x", "sourceCharset", "nope-cs"), null));
    }

    @Test
    void updateKeepsValuesTheBodyLeavesOut() {
        Map<String, Object> cur = body("systemName", "CPMS", "systemType", "API", "status", "HOLD", "framework", "EGOV");
        Map<String, Object> v = TargetSystemService.values(body("status", "ACTIVE"), cur);
        assertEquals("CPMS", v.get("systemName"));
        assertEquals("API", v.get("systemType"));
        assertEquals("ACTIVE", v.get("status"));
        assertEquals("EGOV", v.get("framework"));
    }

    // ------------------------------------------------------------ baseline

    private static Map<String, Object> run(long id, String project, String kind, String status, Long linked) {
        return body("RUN_ID", id, "PROJECT_CODE", project, "SOURCE_KIND", kind, "STATUS", status, "LINKED_RUN_ID", linked);
    }

    @Test
    void baselineAcceptsOnlyCompletedRunsOfTheSystemWithFittingKind() {
        assertNull(TargetSystemService.baselineError("cpms", "BE", run(56, "cpms", "BACKEND", "COMPLETED", null)));
        assertNull(TargetSystemService.baselineError("cpms", "FE", run(60, "cpms", "FRONTEND", "COMPLETED", 56L)));
        assertNull(TargetSystemService.baselineError("cpms", "BE", run(58, "cpms", "FULL", "COMPLETED", null)));
        assertNull(TargetSystemService.baselineError("cpms", "FE", run(58, "cpms", "FULL", "COMPLETED", null)));
        assertTrue(TargetSystemService.baselineError("cpms", "BE", run(9, "hrapi", "BACKEND", "COMPLETED", null)).contains("다른 시스템"));
        assertTrue(TargetSystemService.baselineError("cpms", "BE", run(62, "cpms", "BACKEND", "RUNNING", null)).contains("완료되지"));
        assertTrue(TargetSystemService.baselineError("cpms", "BE", run(60, "cpms", "FRONTEND", "COMPLETED", 56L)).contains("백엔드"));
        assertTrue(TargetSystemService.baselineError("cpms", "FE", run(56, "cpms", "BACKEND", "COMPLETED", null)).contains("화면"));
        assertTrue(TargetSystemService.baselineError("cpms", "BE", null).contains("찾을 수"));
    }

    @Test
    void baselineWarnsWhenTheFrontendRunIsNotLinkedToTheBackendBaseline() {
        Map<String, Object> be = body("runId", 56L, "sourceKind", "BACKEND");
        assertNull(TargetSystemService.baselineWarning(body("baseBeRun", be, "baseFeRun", body("runId", 60L, "sourceKind", "FRONTEND", "linkedRunId", 56L))));
        assertTrue(TargetSystemService.baselineWarning(body("baseBeRun", be,
                "baseFeRun", body("runId", 58L, "sourceKind", "FRONTEND", "linkedRunId", null))).contains("매핑이 없습니다"));
        assertTrue(TargetSystemService.baselineWarning(body("baseBeRun", be,
                "baseFeRun", body("runId", 61L, "sourceKind", "FRONTEND", "linkedRunId", 59L))).contains("#59"));
        assertNull(TargetSystemService.baselineWarning(body("baseBeRun", be)));
    }

    // ------------------------------------------------------------ source units

    @Test
    void sourceValues() {
        Map<String, Object> v = SystemSourceService.values(body("sourceName", "화면 WebContent", "sourceRole", "frontend",
                "localPath", "F:\\src\\cpms\\WebContent", "excludeDirs", "localenv, DATABASE\nlocalenv", "charset", "cp949", "includeTest", true), null);
        assertEquals("FRONTEND", v.get("sourceRole"));
        assertEquals("LOCAL", v.get("vcsType"));
        assertEquals("localenv,DATABASE", v.get("excludeDirs"));
        assertEquals("MS949", v.get("charset"));
        assertEquals("Y", v.get("includeTestYn"));
        assertNull(v.get("repoUrl"));

        Map<String, Object> g = SystemSourceService.values(body("sourceName", "api", "sourceRole", "BACKEND", "vcsType", "GIT",
                "repoUrl", "https://git/x.git", "branch", "main", "localPath", "ignored"), null);
        assertNull(g.get("localPath"));
        assertEquals("main", g.get("branch"));

        assertThrows(AnalyzerException.class, () -> SystemSourceService.values(body("sourceName", "x", "sourceRole", "BACKEND"), null));
        assertThrows(AnalyzerException.class, () -> SystemSourceService.values(body("sourceName", "x", "sourceRole", "BACKEND", "vcsType", "SVN"), null));
        assertThrows(AnalyzerException.class, () -> SystemSourceService.values(body("sourceName", "x", "sourceRole", "WEB", "localPath", "C:/a"), null));
        assertThrows(AnalyzerException.class, () -> SystemSourceService.values(body("sourceRole", "BACKEND", "localPath", "C:/a"), null));
        assertThrows(AnalyzerException.class, () -> SystemSourceService.values(body("sourceName", "x", "sourceRole", "BACKEND",
                "localPath", "C:/a", "excludeDirs", "a/localenv"), null));
    }

    // ------------------------------------------------------------ modules

    @Test
    void moduleValuesNormalizeAndScope() {
        List<Map<String, Object>> rows = SystemModuleService.values(List.of(
                body("moduleCode", "cobz", "moduleName", "공통업무", "urlPrefix", "cobz", "viewFolder", "/cobz", "bizCode", "cb"),
                body("moduleCode", "cosy", "moduleName", "시스템관리", "urlPrefix", "/cosy/", "inScopeYn", "N")));
        assertEquals("/cobz/", rows.get(0).get("urlPrefix"));
        assertEquals("cobz/", rows.get(0).get("viewFolder"));
        assertEquals("CB", rows.get(0).get("bizCode"));
        assertEquals(2L, ((Number) rows.get(1).get("sortNo")).longValue());
        String scope = SystemModuleService.scopeJson(rows);
        assertTrue(scope.contains("\"modules\":[\"cobz\"]") && scope.contains("/cobz/"), scope);
        assertNull(SystemModuleService.scopeJson(List.of(rows.get(0))));
        assertNull(SystemModuleService.scopeJson(List.of()));
        assertThrows(AnalyzerException.class, () -> SystemModuleService.values(List.of(body("moduleCode", "a", "moduleName", "x"),
                body("moduleCode", "A", "moduleName", "y"))));
        assertThrows(AnalyzerException.class, () -> SystemModuleService.values(List.of(body("moduleCode", "a.b", "moduleName", "x"))));
    }

    @Test
    void moduleSuggestionFollowsThePackageSegment() {
        List<String[]> entries = List.of(
                new String[] {"/cobz/notice/list.do,/cobz/notice/search.do", "com.tyli.cpms.cobz.notice.NoticeController"},
                new String[] {"/cobz/faq/list.do", "com.tyli.cpms.cobz.faq.FaqController"},
                new String[] {"/cosy/auth/list.do", "com.tyli.cpms.cosy.auth.AuthController"},
                new String[] {"/bbs/modify.do", "com.tyli.cpms.cosy.bbs.BbscttController"},
                new String[] {"/cosy/menu/list.do", "com.tyli.cpms.cosy.menu.MenuController"},
                new String[] {"/sanctn/list.do", "com.tyli.cpms.sanctn.SanctnController"});
        assertEquals("com.tyli.cpms", SystemModuleService.packageRoot(entries.stream().map(e -> SystemModuleService.pkg(e[1])).toList()));
        List<Map<String, Object>> m = SystemModuleService.suggestModules(entries, Set.of("cobz", "cosy", "cocm"));
        assertEquals(List.of("cosy", "cobz", "sanctn"), m.stream().map(x -> x.get("moduleCode")).toList());
        Map<String, Object> cosy = m.get(0);
        assertEquals("/cosy/", cosy.get("urlPrefix"));
        assertEquals("com.tyli.cpms.cosy", cosy.get("packagePrefix"));
        assertEquals("cosy/", cosy.get("viewFolder"));
        assertEquals(3, cosy.get("entryPoints"));
        assertNull(m.get(2).get("viewFolder"));
        assertEquals("/sanctn/", m.get(2).get("urlPrefix"));
        assertEquals("cobz", SystemModuleService.firstSegment(" /cobz/a.do"));
        assertNull(SystemModuleService.firstSegment("/login.do"));
    }

    // ------------------------------------------------------------ bootstrap (design 4.7)

    private static RunInfo ri(long id, String kind, String path, Long linked, long flows, long menuScreens) {
        return new RunInfo(id, "cpms_webcontent", kind, "LOCAL", path, null, null, "COMPLETED", linked, flows, menuScreens);
    }

    /** The cpms RUNs of 2026-12-11: the full-src backend #56 and its linked frontend #60 must be the baseline. */
    @Test
    void bootstrapGroupsCpmsRunsAndPicksTheFullAnalysisAsBaseline() {
        String root = "F:\\cns_as_source\\reference\\blueit\\cpms";
        List<RunInfo> runs = List.of(
                ri(56, "BACKEND", root + "\\src", null, 4684, 0),
                ri(57, "FRONTEND", root + "\\WebContent", 56L, 0, 300),
                ri(58, "FULL", root + "\\WebContent", null, 0, 0),
                ri(59, "BACKEND", root + "\\src\\main\\java\\com\\tyli\\cpms\\cobz", null, 27, 0),
                ri(60, "FRONTEND", "F:/cns_as_source/reference/blueit/cpms/WebContent/", 56L, 0, 337),
                ri(61, "FRONTEND", root + "\\WebContent", 59L, 0, 0),
                new RunInfo(62, "cpms_webcontent", "BACKEND", "LOCAL", root + "\\src", null, null, "FAILED", null, 0, 0),
                new RunInfo(70, "other", "BACKEND", "LOCAL", "C:\\x", null, null, "COMPLETED", null, 9999, 0));
        SystemPlan p = SystemBootstrap.plan("cpms_webcontent", runs);
        assertEquals(56L, p.baseBeRunId());
        assertEquals(60L, p.baseFeRunId());
        assertEquals(4, p.sources().size(), SystemBootstrap.describe(p));
        var fe = p.sources().stream().filter(s -> "FRONTEND".equals(s.role())).findFirst().orElseThrow();
        assertEquals(List.of(57L, 60L, 61L), fe.runIds());
        assertEquals("화면 WebContent", fe.name());
        assertEquals("F:\\cns_as_source\\reference\\blueit\\cpms\\WebContent", fe.localPath()); // latest RUN #61's spelling
        assertEquals(List.of("백엔드 src", "백엔드 cobz", "백엔드+화면 WebContent", "화면 WebContent"),
                p.sources().stream().map(SystemBootstrap.SourcePlan::name).toList());
        assertTrue(p.sources().stream().noneMatch(s -> s.runIds().contains(62L)), "failed RUNs are not grouped");
        // the frontend unit links to the baseline backend RUN #56 (#60), not to #59 of its latest RUN #61
        assertEquals(56L, SystemBootstrap.linkedBackendRun(fe, runs, p.baseBeRunId()));
        assertEquals(59L, SystemBootstrap.linkedBackendRun(fe, runs, null));
        assertNull(SystemBootstrap.linkedBackendRun(p.sources().get(0), runs, 56L));
    }

    /** cpms #56: 4,683 entry points under com.tyli.cpms and one in com.tyli.com must not pull the root up. */
    @Test
    void moduleRootIgnoresOutliers() {
        List<String> pkgs = new java.util.ArrayList<>();
        for (int i = 0; i < 95; i++) {
            pkgs.add("com.tyli.cpms." + (i % 2 == 0 ? "cobz.a" : "cosy.b"));
        }
        pkgs.add("com.tyli.com.sec");
        assertEquals("com.tyli.cpms", SystemModuleService.packageRoot(pkgs));
        assertEquals("com.x", SystemModuleService.packageRoot(List.of("com.x.app")));
        assertEquals("", SystemModuleService.packageRoot(List.of()));
        List<String[]> entries = List.of(new String[] {"/cobz/a.do", "com.tyli.cpms.cobz.A"}, new String[] {"/cobz/b.do", "com.tyli.cpms.cobz.B"},
                new String[] {"/cosy/a.do", "com.tyli.cpms.cosy.A"}, new String[] {"/cosy/b.do", "com.tyli.cpms.cosy.B"},
                new String[] {"/cosy/c.do", "com.tyli.cpms.cosy.C"}, new String[] {"/cobz/c.do", "com.tyli.cpms.cobz.C"},
                new String[] {"/cosy/d.do", "com.tyli.cpms.cosy.D"}, new String[] {"/cobz/d.do", "com.tyli.cpms.cobz.D"},
                new String[] {"/cosy/e.do", "com.tyli.cpms.cosy.E"}, new String[] {"/cobz/e.do", "com.tyli.cpms.cobz.E"},
                new String[] {"/sec/login.do", "com.tyli.com.sec.LoginController"});
        assertEquals(List.of("cobz", "cosy"), SystemModuleService.suggestModules(entries, Set.of()).stream().map(x -> x.get("moduleCode")).toList());
    }

    @Test
    void bootstrapWithoutRunsOrWithOnlyFrontend() {
        SystemPlan none = SystemBootstrap.plan("x", List.of());
        assertNull(none.baseBeRunId());
        assertNull(none.baseFeRunId());
        assertTrue(none.sources().isEmpty());
        SystemPlan fe = SystemBootstrap.plan("cpms_webcontent", List.of(ri(5, "FRONTEND", "C:/w", null, 0, 0)));
        assertNull(fe.baseBeRunId());
        assertEquals(5L, fe.baseFeRunId());
        assertEquals(SystemBootstrap.groupKey(ri(1, "BACKEND", "C:\\A\\src\\", null, 0, 0)), SystemBootstrap.groupKey(ri(2, "BACKEND", "c:/a/src", null, 0, 0)));
    }

    @Test
    void moduleScanHelpers() {
        assertEquals("com.tyli.cpms", SystemModuleService.packageOf(java.nio.file.Path.of("F:/x/cpms/src/main/java/com/tyli/cpms")));
        assertEquals("com.x", SystemModuleService.packageOf(java.nio.file.Path.of("F:/y/src/com/x")));
        assertEquals("", SystemModuleService.packageOf(java.nio.file.Path.of("F:/y/z")));
        assertEquals("/cobz/", SystemModuleService.urlPrefix("cobz", Map.of("cobz", 3, "common", 3)));
        assertEquals("/cpm/", SystemModuleService.urlPrefix("cpcm", Map.of("cpm", 5, "cpcm", 1)));
        assertNull(SystemModuleService.urlPrefix("cpcm", Map.of()));
        assertTrue(SystemModuleService.skipDir(".svn") && SystemModuleService.skipDir("Target") && !SystemModuleService.skipDir("cobz"));
        assertEquals("CB", SystemModuleService.bizFor("cobz", Map.of("com.tyli.cpms.cobz", "CB")));
    }

    /** newcpms: every API is under /api/v1, so the prefix must stay empty; cpms /cobz/ stays. */
    @Test
    void modulePrefixOnlyWhenItTellsModulesApart() {
        assertEquals(List.of("api"), SystemModuleService.urlSegments("@RestController\n@RequestMapping(\"/api/v1/x\")\n"
                + "@PreAuthorize(\"hasRole('A')\")\npublic class A {\n @GetMapping(\"/search\") void a() {}\n @PostMapping(\"/save\") void b() {}\n}"));
        assertEquals(List.of(), SystemModuleService.urlSegments("@RequestMapping(Paths.X)\n/**\n * (doc) <p>x</p>\n */\n// note\nclass A {\n @GetMapping(\"/search\") void a() {}\n}"));
        assertEquals(List.of("cobz", "cobz"), SystemModuleService.urlSegments("@Controller\npublic class A {\n"
                + " @RequestMapping(\"/cobz/a.do\") void a() {}\n @RequestMapping(value = \"/cobz/b.do\") void b() {}\n}"));

        List<Map<String, Object>> c = List.of(body("moduleCode", "adv", "urlPrefix", "/api/"), body("moduleCode", "cobz", "urlPrefix", "/cobz/"),
                body("moduleCode", "cobz2", "urlPrefix", "/cobz/"), body("moduleCode", "cpcm", "urlPrefix", "/cpm/"),
                body("moduleCode", "x", "urlPrefix", "/shared/"), body("moduleCode", "none", "urlPrefix", null));
        SystemModuleService.keepDistinctPrefixes(c, List.of(body("moduleCode", "old", "urlPrefix", "/shared/"),
                body("moduleCode", "cpcm", "urlPrefix", "/cpm/")));
        assertEquals(java.util.Arrays.asList(null, "/cobz/", null, "/cpm/", null, null), c.stream().map(m -> m.get("urlPrefix")).toList());
    }

    /** Shared folders beside the business folder: siblings on every package level, entry files told from plain services. */
    @Test
    void moduleScanFindsFoldersOutside(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tmp) throws Exception {
        java.nio.file.Path cms = tmp.resolve("src/main/java/com/x/cms");
        for (String d : List.of("modules/adv", "common", "identity", "../ext", "../../../../resources/zz")) {
            java.nio.file.Files.createDirectories(cms.resolve(d).normalize());
        }
        assertEquals(List.of("common", "identity", "ext"), SystemModuleService.outsideFolders(cms.resolve("modules")).stream()
                .map(p -> p.getFileName().toString()).toList());
        assertTrue(SystemModuleService.outsideFolders(tmp).isEmpty());
        assertTrue(SystemModuleService.ENTRY_FILE.matcher("import a;\n@RestController\nclass A {}").find());
        assertTrue(SystemModuleService.ENTRY_FILE.matcher("class A {\n    @Scheduled(cron = \"0\")\n void a() {}}").find());
        assertTrue(SystemModuleService.ENTRY_FILE.matcher("class A implements Serializable, Job {}").find());
        assertTrue(!SystemModuleService.ENTRY_FILE.matcher("/** used by @Controller */\n@ControllerAdvice\nclass A implements JobX {}").find());
    }

    @Test
    void moduleScopeMatching() {
        var mods = List.of(
                new ModuleScopeService.Module("cobz", "공통", "/cobz/", "com.tyli.cpms.cobz", true, 1),
                new ModuleScopeService.Module("cocm", "레이아웃", "/layout/", "com.tyli.cpms.cocm", true, 2),
                new ModuleScopeService.Module("cobzx", "하위", null, "com.tyli.cpms.cobz.x", false, 3));
        assertEquals("cobz", ModuleScopeService.moduleOf(mods, "com.tyli.cpms.cobz.web.AController", "/other/a.do"));
        assertEquals("cobzx", ModuleScopeService.moduleOf(mods, "com.tyli.cpms.cobz.x.B", null));
        assertEquals("cocm", ModuleScopeService.moduleOf(mods, "com.tyli.com.Z", "/x.do, /layout/top.do"));
        assertEquals("cobz", ModuleScopeService.moduleOf(mods, null, "/COBZ/list.do"));
        assertEquals(ModuleScopeService.NONE, ModuleScopeService.moduleOf(mods, "com.tyli.cpms.cobzy.C", "/cobzy/a.do"));
        assertEquals(ModuleScopeService.NONE, ModuleScopeService.moduleOf(List.of(), "a.b.C", "/a/"));
        var ids = new java.util.ArrayList<Long>();
        for (long i = 0; i < 1801; i++) {
            ids.add(i);
        }
        var ch = ModuleScopeService.chunks(ids, -1L);
        assertEquals(3, ch.size());
        assertEquals(900, ch.get(0).size());
        assertEquals(1, ch.get(2).size());
        assertEquals(List.of(List.of(-1L)), ModuleScopeService.chunks(List.<Long>of(), -1L));
    }
}
