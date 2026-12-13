package com.testmanager.analyzer.frontend;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.extract.ViewReturnExtractor;
import com.testmanager.analyzer.frontend.adapter.AdapterRegistry;
import com.testmanager.analyzer.frontend.adapter.FrontendInventory;
import com.testmanager.analyzer.frontend.link.BackendModel;
import com.testmanager.analyzer.frontend.menu.MenuSources;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.frontend.report.GoldSetComparator;
import com.testmanager.analyzer.frontend.report.MenuProgramReport;
import com.testmanager.analyzer.frontend.report.MenuScreenReport;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * JSP fixture "cosy" (an excerpt of 표1·표2, frontend design 2.1/2.2) analyzed end to end in memory:
 * backend facts → view returns → FE scan/parse/link → 표1·표2 → gold-set comparison.
 */
class CosyFrontendFixtureTest {

    static final Path ROOT = Path.of("src/test/resources/fixtures/cosy");
    static FrontendFacts facts;
    static IssueCollector issues;
    static BackendModel backend;

    @BeforeAll
    static void analyze() throws Exception {
        FixtureAnalysis.Result be = FixtureAnalysis.analyze(ROOT, List.of());
        // cpms excerpt: the cpms-only values are system rules since phase 2 (legacy-analyze-rules.json)
        AnalyzerProperties.Frontend settings = legacyCpms().getFrontend();
        issues = new IssueCollector("FE", 1000);
        AtomicLong ids = new AtomicLong(1_000_000);
        FrontendInventory inv = FrontendAnalyzer.inventory(ROOT, new AnalyzerProperties().getSource().getExcludeDirs(),
                Charset.forName("MS949"));
        FrontendAnalyzer fa = new FrontendAnalyzer(settings, AdapterRegistry.create(settings));
        facts = new FrontendFacts();
        fa.scan(facts, inv, MenuSources.of(settings.getMenu(), ROOT, null, StandardCharsets.UTF_8), List.of(), ids::incrementAndGet, issues);
        List<ViewResolveFact> views = new ViewReturnExtractor().extract(be.java().types(), issues);
        fa.parse(facts, inv, views, ids::incrementAndGet, issues);
        backend = new BackendModel(be.java().methods(), be.java().calls(), be.flows(), facts.viewResolves, be.java().types());
        fa.link(facts, backend, issues);
        System.out.println(MenuScreenReport.markdown(facts.menus, facts.screens, facts.menuScreens, true));
        System.out.println(MenuProgramReport.markdown(facts.menus, facts.menuPrograms, true));
    }

    @Test
    void discoversScreensWithTypes() {
        assertThat(facts.screens).extracting(ScreenFact::getFileName)
                .contains("RestdeList", "RestdeRegist", "RestdeView", "CodeList", "AuthRegist", "FindDeptPopup", "IncDeptTree", "AuthMenuList");
        assertThat(type("RestdeList")).isEqualTo("L");
        assertThat(type("RestdeRegist")).isEqualTo("R");
        assertThat(type("RestdeView")).isEqualTo("V");
        assertThat(type("FindDeptPopup")).isEqualTo("P");
        assertThat(type("IncDeptTree")).isEqualTo("I");
        assertThat(facts.configs.get("JSP").getContextPaths()).contains("/cosy-app");
    }

    @Test
    void matchesCallsToHandlers() {
        ApiCallFact save = facts.calls.stream().filter(c -> "/cosy/restde/save.do".equals(c.getUrlNorm())).findFirst().orElseThrow();
        assertThat(save.getMatchStatus()).isEqualTo("MATCHED");
        assertThat(save.getHttpMethod()).isEqualTo("POST");
        assertThat(save.getParams()).extracting(p -> p.getParamName()).contains("restdeDe", "restdeNm");
        ApiCallFact popup = facts.calls.stream().filter(c -> "/cocm/find/deptPopup.do".equals(c.getUrlNorm())).findFirst().orElseThrow();
        assertThat(popup.getMatchStatus()).isEqualTo("MATCHED");
    }

    @Test
    void menuProgramRoles() {
        assertThat(roles("COM_010301")).containsExactly("ENTRY:RestdeController");
        assertThat(roles("COM_010501")).containsExactly("NONE:null");
        assertThat(roles("COM_020101")).contains("ENTRY:CodeGroupController", "SCREEN:CodeController");
        assertThat(roles("COM_020201")).contains("ENTRY:AuthController", "SCREEN:FindController");
        assertThat(roles("COM_020202")).contains("ENTRY:AuthMenuController", "CALL:AuthMenuRscController");
        MenuProgramFact none = facts.menuPrograms.stream().filter(p -> p.getMenuId().equals("COM_010501")).findFirst().orElseThrow();
        assertThat(none.getNote()).contains("미구현");
        MenuProgramFact restde = facts.menuPrograms.stream().filter(p -> p.getMenuId().equals("COM_010301")).findFirst().orElseThrow();
        assertThat(restde.getServiceName()).isEqualTo("RestdeService");
        assertThat(restde.getServiceImplName()).isEqualTo("RestdeServiceImpl");
        assertThat(restde.getMapperText()).contains("RestdeMapper");
    }

    @Test
    void goldSetFullyRecalled() throws Exception {
        GoldSetComparator.Gold gold = GoldSetComparator.readGold(Files.readString(ROOT.resolve("gold.csv"), StandardCharsets.UTF_8));
        GoldSetComparator.Result r = GoldSetComparator.compare(gold, facts.screens, facts.menuScreens, facts.menuPrograms);
        System.out.println(GoldSetComparator.markdown(r));
        assertThat(r.screenScore().recall()).isEqualTo(1.0);
        assertThat(r.programScore().recall()).isEqualTo(1.0);
        assertThat(r.screenScore().precision()).isEqualTo(1.0);
        assertThat(r.programScore().precision()).isEqualTo(1.0);
    }

    static AnalyzerProperties legacyCpms() {
        return com.testmanager.analyzer.system.rule.LegacyRules.apply(new AnalyzerProperties());
    }

    @Test
    void commonFeatureFromFindController() {
        assertThat(facts.menus.stream().filter(m -> m.getMenuId().equals("COM_020201")).findFirst().orElseThrow().getCommonFeatures())
                .contains("사용자/부서 찾기");
    }

    @Test
    void runtimeCaptureMatchesScreensElementsAndCalls() {
        long t = 1_767_225_600_000L;
        String jsonl = String.join("\n",
                "{\"kind\":\"NAVIGATE\",\"ts\":" + t + ",\"pageUrl\":\"http://test/cosy-app/cosy/restde/regist.do\"}",
                "{\"kind\":\"ACTION\",\"ts\":" + (t + 1000) + ",\"pageUrl\":\"http://test/cosy-app/cosy/restde/regist.do\",\"action\":\"CLICK\",\"target\":{\"id\":\"btnSave\",\"tag\":\"button\"}}",
                "{\"kind\":\"REQUEST\",\"ts\":" + (t + 1200) + ",\"pageUrl\":\"http://test/cosy-app/cosy/restde/regist.do\",\"method\":\"POST\",\"url\":\"http://test/cosy-app/cosy/restde/save.do\",\"postData\":\"restdeDe=20260101&restdeNm=x\",\"status\":200,\"resourceType\":\"xhr\"}",
                "{\"kind\":\"REQUEST\",\"ts\":" + (t + 1400) + ",\"pageUrl\":\"http://test/cosy-app/cosy/restde/regist.do\",\"method\":\"POST\",\"url\":\"http://test/cosy-app/cosy/restde/checkDup.do\",\"paramKeys\":[\"restdeDe\"],\"status\":404,\"resourceType\":\"xhr\"}");
        com.testmanager.analyzer.frontend.runtime.CaptureMasker masker = new com.testmanager.analyzer.frontend.runtime.CaptureMasker(List.of("cookie"));
        var svc = new com.testmanager.analyzer.frontend.runtime.CaptureIngestService(masker,
                new com.testmanager.analyzer.frontend.runtime.ActionRequestCorrelator(1500));
        AtomicLong ids = new AtomicLong(9_000_000);
        var res = svc.ingest(1L, jsonl, new com.testmanager.analyzer.frontend.runtime.CaptureIngestService.Input(facts.screens, facts.elements,
                facts.events, facts.calls, facts.viewResolves, new com.testmanager.analyzer.frontend.link.HandlerMatcher(backend.handlers(), ".do"),
                List.of("/cosy-app"), List.of()), ids::incrementAndGet);
        long regist = facts.screens.stream().filter(x -> x.getFileName().equals("RestdeRegist")).findFirst().orElseThrow().getScreenId();
        assertThat(res.events()).hasSize(4);
        assertThat(res.events().get(0).getMatchedScreenId()).isEqualTo(regist);
        assertThat(res.events().get(1).getMatchedElementId()).isNotNull();
        assertThat(res.events().get(2).getMatchedCallId()).isIn(facts.calls.stream().map(ApiCallFact::getCallId).toList());
        assertThat(res.events().get(2).getReqParamKeysJson()).contains("restdeDe").doesNotContain("20260101");
        assertThat(res.newCalls()).singleElement().satisfies(c -> {
            assertThat(c.getCallSource()).isEqualTo("RUNTIME");
            assertThat(c.getUrlNorm()).isEqualTo("/cosy/restde/checkDup.do");
            assertThat(c.getMatchStatus()).isEqualTo("NO_HANDLER");
        });
    }

    private static String type(String file) {
        return facts.screens.stream().filter(s -> s.getFileName().equals(file)).findFirst().orElseThrow().getScreenType();
    }

    private static List<String> roles(String menuId) {
        return facts.menuPrograms.stream().filter(p -> p.getMenuId().equals(menuId)).map(p -> p.getRoleType() + ":" + p.getControllerName())
                .distinct().toList();
    }
}
