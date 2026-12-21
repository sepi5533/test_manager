package com.testmanager.analyzer.frontend;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.frontend.jsp.JspMasker;
import com.testmanager.analyzer.frontend.jsp.ScreenTypeClassifier;
import com.testmanager.analyzer.frontend.link.HandlerMatcher;
import com.testmanager.analyzer.frontend.link.UrlNormalizer;
import com.testmanager.analyzer.frontend.menu.FileMenuSource;
import com.testmanager.analyzer.frontend.model.CaptureEventFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.report.GoldSetComparator;
import com.testmanager.analyzer.frontend.runtime.ActionRequestCorrelator;
import com.testmanager.analyzer.frontend.runtime.CaptureMasker;
import com.testmanager.analyzer.model.EntryType;
import com.testmanager.analyzer.model.MethodFact;

class FrontendUnitTest {

    private static final Map<String, List<String>> SUFFIX = new com.testmanager.analyzer.config.AnalyzerProperties().getFrontend().getJsp().getTypeSuffix();

    @Test
    void maskerBlanksJspCodeAndKeepsOffsets() {
        String src = "<%@ include file=\"/WEB-INF/jsp/inc/head.jsp\" %>\n<%-- note --%><% int a = 1; %>\n"
                + "<script>var u = \"${pageContext.request.contextPath}/a/list.do\"; var n = '${name}';</script>\n"
                + "<a href=\"<c:url value='/b/view.do'/>\">x</a>";
        JspMasker.Masked m = JspMasker.mask(src, Set.of("${pageContext.request.contextPath}"));
        assertThat(m.text()).hasSameSizeAs(src);
        assertThat(m.text()).doesNotContain("<%", "int a").contains("/a/list.do").contains("_E_").contains("/b/view.do");
        assertThat(m.includes()).extracting(JspMasker.Include::path).containsExactly("/WEB-INF/jsp/inc/head.jsp");
    }

    @Test
    void urlNormalization() {
        List<String> ctx = List.of("/cosy-app");
        assertThat(UrlNormalizer.normalize("/cosy-app/cosy/restde/list.do?x=1", ctx).norm()).isEqualTo("/cosy/restde/list.do");
        assertThat(UrlNormalizer.normalize("http://host:8080//cosy/a.do;jsessionid=AB", ctx).norm()).isEqualTo("/cosy/a.do");
        assertThat(UrlNormalizer.normalize("/cosy/restde/_E___/view.do", ctx).norm()).isEqualTo("/cosy/restde/{*}/view.do");
        UrlNormalizer.Result rel = UrlNormalizer.normalize("save.do", ctx);
        assertThat(rel.relative()).isTrue();
        assertThat(UrlNormalizer.normalize("_E____", ctx).resolve()).isEqualTo("UNRESOLVED");
    }

    @Test
    void handlerMatchRules() {
        HandlerMatcher hm = new HandlerMatcher(List.of(
                handler(1, "GET", "/cosy/restde/list.do"),
                handler(2, "POST", "/cosy/restde/save.do"),
                handler(3, "GET", "/api/restde/{id}"),
                handler(4, "GET", "/cosy/code/list")), ".do");
        assertThat(hm.match("/cosy/restde/list.do", "GET").rule()).isEqualTo("EXACT");
        assertThat(hm.match("/api/restde/42", "GET").rule()).isEqualTo("PATH_VAR");
        assertThat(hm.match("/cosy/code/list.do", "GET").rule()).isEqualTo("SUFFIX");
        assertThat(hm.match("/cosy/restde/{*}.do", null).status()).isIn("MATCHED", "AMBIGUOUS");
        assertThat(hm.match("/cosy/log/list.do", "GET").status()).isEqualTo("NO_HANDLER");
    }

    @Test
    void wildcardSegmentPrefersPathVariable() {
        HandlerMatcher hm = new HandlerMatcher(List.of(
                handler(1, "GET", "/api/v1/docs/external"),
                handler(2, "GET", "/api/v1/docs/external/{id}"),
                handler(3, "GET", "/api/v1/docs/external/export"),
                handler(4, "GET", "/api/v1/docs/external/{id}/entries"),
                handler(5, "GET", "/api/v1/docs/external/{id}/entries/{entry}"),
                handler(6, "GET", "/api/v1/files/**")), null);
        // root + '/' + encodeURIComponent(id): one segment, the {id} handler over the literal export
        HandlerMatcher.Match m = hm.match("/api/v1/docs/external/{*}", null);
        assertThat(m.status()).isEqualTo("MATCHED");
        assertThat(m.methodId()).isEqualTo(2L);
        assertThat(hm.match("/api/v1/docs/external/{*}/entries", null).methodId()).isEqualTo(4L);
        assertThat(hm.match("/api/v1/docs/external/{*}/entries/{*}", null).methodId()).isEqualTo(5L);
        // nothing with as many segments: a {*} still spans several
        assertThat(hm.match("/api/v1/files/{*}", null).methodId()).isEqualTo(6L);
        // withMenuId(`${api}/external`, menu) -> "/external{*}": the query glued on is dropped first
        assertThat(hm.match("/api/v1/docs/external{*}", null).methodId()).isEqualTo(1L);
    }

    @Test
    void menuCsvWithKoreanHeaders() {
        List<MenuFact> menus = FileMenuSource.parse("메뉴ID,업무구분,중메뉴>화면메뉴,진입URL,순서\n"
                + "COM_010301,4.1 시스템 업무,휴일관리 > 휴일관리,/cosy/restde/list.do,1\n"
                + "\"COM_010401\",4.1 시스템 업무,\"위임 > 위임조회\",/cosy/mndt/listAll.do,2\n", "menu.csv");
        assertThat(menus).hasSize(2);
        assertThat(menus.get(0).getMidMenuName()).isEqualTo("휴일관리");
        assertThat(menus.get(1).getMenuName()).isEqualTo("위임조회");
        assertThat(menus.get(1).getEntryUrl()).isEqualTo("/cosy/mndt/listAll.do");
    }

    @Test
    void screenTypeByName() {
        assertThat(ScreenTypeClassifier.byName("RestdeList", SUFFIX).type()).isEqualTo("L");
        assertThat(ScreenTypeClassifier.byName("FindDeptPopup", SUFFIX).type()).isEqualTo("P");
        assertThat(ScreenTypeClassifier.byName("IncDeptTree", SUFFIX).type()).isEqualTo("I");
    }

    @Test
    void captureMaskerKeepsKeysOnly() {
        CaptureMasker masker = new CaptureMasker(List.of("cookie", "authorization"));
        Map<String, Object> req = masker.mask(Map.of("kind", "request", "url", "http://h/ctx/a.do?userId=kim&pw=1",
                "postData", "{\"restdeNm\":\"설날\",\"password\":\"x\"}", "method", "post", "status", 200));
        assertThat(req.get("url")).isEqualTo("http://h/ctx/a.do");
        assertThat(String.valueOf(req.get("paramKeys"))).isEqualTo("[userId, pw, restdeNm, password]");
        assertThat(req.toString()).doesNotContain("kim", "설날");
        Map<String, Object> act = masker.mask(Map.of("kind", "ACTION", "action", "fill",
                "target", Map.of("id", "pwd", "type", "password", "text", "secret")));
        assertThat(act.toString()).doesNotContain("secret");
    }

    @Test
    void requestsFollowTheirActionUntilTheNetworkSettles() {
        LocalDateTime t = LocalDateTime.of(2026, 1, 1, 0, 0);
        List<CaptureEventFact> ev = new ArrayList<>();
        ev.add(ev(1, "ACTION", t));
        ev.add(ev(2, "REQUEST", t.plusNanos(300_000_000)));
        ev.add(ev(3, "REQUEST", t.plusNanos(1_500_000_000)));
        ev.add(ev(4, "REQUEST", t.plusSeconds(5)));
        Map<Integer, Integer> m = new ActionRequestCorrelator(1500).correlate(ev);
        assertThat(m).containsEntry(2, 1).containsEntry(3, 1).doesNotContainKey(4);
    }

    @Test
    void goldScreenNotation() {
        assertThat(GoldSetComparator.parseScreens("cosy/auth/ AuthList[L], AuthRegist[R]\ncocm/find/ FindDeptPopup[P], IncDeptTree[-]"))
                .containsExactly("cosy/auth/AuthList", "cosy/auth/AuthRegist", "cocm/find/FindDeptPopup", "cocm/find/IncDeptTree");
        assertThat(GoldSetComparator.parseScreens("(  /  )")).isEmpty();
    }

    private static CaptureEventFact ev(int seq, String kind, LocalDateTime at) {
        CaptureEventFact e = new CaptureEventFact();
        e.setEventSeq(seq);
        e.setEventKind(kind);
        e.setOccurredAt(at);
        return e;
    }

    private static MethodFact handler(long id, String http, String url) {
        MethodFact m = new MethodFact();
        m.setMethodId(id);
        m.setMethodKey("k" + id);
        m.setClassFqn("a.C" + id);
        m.setEntryType(EntryType.REST);
        m.setHttpMethod(http);
        m.setUrlPath(url);
        return m;
    }
}
