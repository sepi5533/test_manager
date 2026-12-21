package com.testmanager.analyzer.frontend.link;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ScreenLinkAnalyzerTest {

    private static final String REST_DE_VIEW = """
            <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %>
            <div class="btn_area">
                <a href="javascript:goSrchList('/cosy/restde/search.do');" class="btn"><spring:message code="common.btn.list"/></a>
                <a href="javascript:goDelete('/cosy/restde/delete.do');" class="btn btn_delete"><spring:message code="common.btn.delete"/></a>
            </div>
            <script type="text/javascript">
                function fn_ajaxDelete() {
                    if (confirm("삭제?")) {
                        var r = goAjaxSubmit("/cosy/restde/ajaxDelete.do");
                        if (r != null && r.resultCd == "S") { goAction("/cosy/restde/list.do"); }
                    }
                }
                // fn_ajaxDelete();
                /* fn_ajaxDelete(); */
            </script>
            """;

    private static final String CODE_LIST = """
            <a href="javascript:fn_save();" class="btn btn-primary btn_save"><span><spring:message code="common.btn.save" /></span></a>
            <button type="button" onclick="fn_delete()">삭제</button>
            <script>
                function fn_save() {
                    if (check()) {
                        var r = goAjaxSubmit($("#groupId").val() == "" ? '/cosy/codegroup/ajaxInsert.do' : '/cosy/codegroup/ajaxUpdate.do');
                    }
                }
                function check() { return true; }
                function fn_delete() {
                    doDelete();
                }
                var doDelete = function () {
                    goAjaxSubmit('ajaxDelete.do');
                };
            </script>
            """;

    private static final String COMMON_JS = """
            function goAjaxSubmit(url) { return $.ajax({ url: url, async: false }); }
            function goLogout() { location.href = '/cosy/login/logout.do'; }
            function goUnusedPopup() { window.open('/cosy/popup/unused.do'); }
            """;

    private static List<ScreenLinkAnalyzer.Endpoint> endpoints() {
        return List.of(
                new ScreenLinkAnalyzer.Endpoint(1, "/cosy/restde/delete.do"),
                new ScreenLinkAnalyzer.Endpoint(2, "/cosy/restde/ajaxDelete.do"),
                new ScreenLinkAnalyzer.Endpoint(3, "/cosy/restde/ajaxInsert.do"),
                new ScreenLinkAnalyzer.Endpoint(4, "/cosy/codegroup/ajaxInsert.do"),
                new ScreenLinkAnalyzer.Endpoint(5, "/cosy/codegroup/ajaxDelete.do"),
                new ScreenLinkAnalyzer.Endpoint(6, "/cosy/login/logout.do"),
                new ScreenLinkAnalyzer.Endpoint(7, "/cosy/popup/unused.do"),
                new ScreenLinkAnalyzer.Endpoint(8, "/cosy/restde/list.do"),
                new ScreenLinkAnalyzer.Endpoint(9, "/cosy/restde/search.do,/cosy/restde/srch.do"),
                new ScreenLinkAnalyzer.Endpoint(10, "/cosy/other/x.do"),
                new ScreenLinkAnalyzer.Endpoint(11, "/cosy/another/x.do"));
    }

    private static Map<Long, ScreenLinkAnalyzer.Link> run(Map<String, String> files, Map<String, String> menus) {
        Map<Long, ScreenLinkAnalyzer.Link> out = new LinkedHashMap<>();
        ScreenLinkAnalyzer.analyze(files, endpoints(), menus).forEach(l -> out.put(l.methodId(), l));
        return out;
    }

    private static Map<String, String> files() {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("WEB-INF/jsp/cosy/restde/RestdeView.jsp", REST_DE_VIEW);
        f.put("WEB-INF/jsp/cosy/codegroup/CodeList.jsp", CODE_LIST);
        f.put("js/common.js", COMMON_JS);
        f.put("WEB-INF/jsp/cocm/layout/Header.jsp", "<a href=\"#\" onclick=\"goLogout(); return false;\">로그아웃</a>");
        // the same local function name in two screens: only the screen that calls it links its URL
        f.put("WEB-INF/jsp/cosy/other/A.jsp", "<script>function fn_x() { goAction('/cosy/other/x.do'); }</script>");
        f.put("WEB-INF/jsp/cosy/another/B.jsp", "<a href=\"javascript:fn_x()\">x</a><script>function fn_x() { goAction('/cosy/another/x.do'); }</script>");
        return f;
    }

    @Test
    void buttonUrlIsLinkedAndUrlInUncalledFunctionIsDefinedOnly() {
        Map<Long, ScreenLinkAnalyzer.Link> l = run(files(), Map.of());
        assertThat(l.get(1L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
        assertThat(l.get(1L).trigger()).contains("common.btn.delete").contains("버튼");
        assertThat(l.get(1L).screenFile()).isEqualTo("WEB-INF/jsp/cosy/restde/RestdeView.jsp");
        // commented-out calls do not count
        assertThat(l.get(2L).status()).isEqualTo(ScreenLinkAnalyzer.DEFINED_ONLY);
        assertThat(l.get(2L).trigger()).contains("fn_ajaxDelete");
        assertThat(l.get(3L).status()).isEqualTo(ScreenLinkAnalyzer.UNLINKED);
        // list.do only appears inside the uncalled function
        assertThat(l.get(8L).status()).isEqualTo(ScreenLinkAnalyzer.DEFINED_ONLY);
        // one of several URLs of a handler is enough
        assertThat(l.get(9L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
    }

    @Test
    void ajaxCallBehindAButtonIsLinkedThroughTheFunctionChain() {
        Map<Long, ScreenLinkAnalyzer.Link> l = run(files(), Map.of());
        assertThat(l.get(4L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
        assertThat(l.get(4L).trigger()).contains("common.btn.save").contains("fn_save()");
        // relative 'ajaxDelete.do' in the codegroup folder, reached button → fn_delete → doDelete
        assertThat(l.get(5L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
        assertThat(l.get(5L).trigger()).contains("[삭제]").contains("fn_delete()").contains("doDelete()");
    }

    @Test
    void globalScriptFunctionsAreLinkedWhenAScreenCallsThem() {
        Map<Long, ScreenLinkAnalyzer.Link> l = run(files(), Map.of());
        assertThat(l.get(6L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
        assertThat(l.get(6L).trigger()).contains("로그아웃").contains("goLogout()");
        assertThat(l.get(7L).status()).isEqualTo(ScreenLinkAnalyzer.DEFINED_ONLY);
    }

    @Test
    void localFunctionsDoNotLeakIntoOtherScreens() {
        Map<Long, ScreenLinkAnalyzer.Link> l = run(files(), Map.of());
        assertThat(l.get(10L).status()).isEqualTo(ScreenLinkAnalyzer.DEFINED_ONLY);
        assertThat(l.get(11L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
    }

    @Test
    void menuEntryUrlIsLinked() {
        Map<Long, ScreenLinkAnalyzer.Link> l = run(files(), Map.of("/cosy/restde/ajaxInsert.do", "시스템관리 > 휴일관리"));
        assertThat(l.get(3L).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
        assertThat(l.get(3L).trigger()).isEqualTo("메뉴: 시스템관리 > 휴일관리");
    }

    @Test
    void unusedGuessOnlyWhenNoSourceNamesTheLastFixedWord(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Files.createDirectories(dir.resolve("src/features/doc"));
        java.nio.file.Files.writeString(dir.resolve("src/features/doc/api.ts"),
                "const api = '/api/v1/docs'\nexport const list = () => request(`${api}/list`)\nexport const x = (id: string) => request(api + '/' + id + '/files')\n");
        java.nio.file.Files.createDirectories(dir.resolve("node_modules/lib"));
        java.nio.file.Files.writeString(dir.resolve("node_modules/lib/index.js"), "'/api/v1/auth/page-unit'"); // never read
        java.util.function.BiFunction<Long, String, ScreenLinkAnalyzer.Link> unlinked = (id, url) ->
                new ScreenLinkAnalyzer.Link(id, url, ScreenLinkAnalyzer.UNLINKED, 0, 0, null, null, List.of());
        Map<Long, String> hints = ScreenLinkAnalyzer.unusedHints(dir, List.of(
                unlinked.apply(1L, "/api/v1/auth/page-unit"),
                unlinked.apply(2L, "/api/v1/docs/list,/api/v1/docs/search"),     // one URL named: used
                unlinked.apply(3L, "/api/v1/docs/{id}/files"),
                unlinked.apply(4L, "/api/v1/docs/{id}"),                         // "docs" is in the sources
                new ScreenLinkAnalyzer.Link(5L, "/api/v1/zzz/never", ScreenLinkAnalyzer.LINKED, 1, 0, null, null, List.of())));
        assertThat(hints).containsOnlyKeys(1L);
        assertThat(hints.get(1L)).contains("'page-unit'");
        assertThat(ScreenLinkAnalyzer.lastFixedWord("/x/{id}/files?y=1")).isEqualTo("files");
        assertThat(ScreenLinkAnalyzer.lastFixedWord("/{a}/{b}")).isNull();
    }
}
