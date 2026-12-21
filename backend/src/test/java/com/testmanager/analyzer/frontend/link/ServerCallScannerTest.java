package com.testmanager.analyzer.frontend.link;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ServerCallScannerTest {

    private static final String SECURITY_XML = """
            <beans>
            <security:http pattern="/css/**" security="none"/>
            <egov-security:config id="securityConfig"
                loginUrl="/login.do"
                logoutSuccessUrl="/logoutSuccess.do"
                defaultTargetUrl="/loginSuccess.do"
                accessDeniedUrl="/sec/ram/accessDenied.do"/>
            <security:intercept-url pattern="/admin/list.do" access="ROLE_ADMIN"/>
            <!-- <property name="oldTargetUrl" value="/old.do"/> -->
            <bean class="x.Handler"><property name="targetUrl" value="/main.do"/></bean>
            <bean class="x.Other"><property name="failUrl"><value>/fail.do</value></property></bean>
            </beans>""";

    @Test
    void configUrlsByAttributeAndProperty() {
        List<ServerCallScanner.ServerRef> refs = ServerCallScanner.configRefs("spring/context-security.xml", SECURITY_XML);
        assertThat(refs).extracting(ServerCallScanner.ServerRef::url)
                .containsExactlyInAnyOrder("/login.do", "/logoutSuccess.do", "/loginSuccess.do", "/sec/ram/accessDenied.do", "/main.do", "/fail.do");
        assertThat(refs).filteredOn(r -> r.url().equals("/loginSuccess.do")).singleElement()
                .satisfies(r -> {
                    assertThat(r.trigger()).isEqualTo("context-security.xml defaultTargetUrl");
                    assertThat(r.line()).isEqualTo(6);
                });
    }

    @Test
    void javaRedirectsAndForwards() {
        List<ServerCallScanner.ServerRef> refs = ServerCallScanner.javaRefs(List.of(
                new ServerCallScanner.Method(1, "a.LoginSuccessHandler", "onAuthenticationSuccess",
                        "public void onAuthenticationSuccess(...) {\n if (s) { response.sendRedirect(request.getContextPath()+\"/ssoLoginSuccess.do\"); }"
                                + " else { response.sendRedirect(request.getContextPath()+\"/loginSuccess.do\"); } }"),
                new ServerCallScanner.Method(2, "a.MainController", "go",
                        "String go() { log.info(\"redirect to main\"); // return \"redirect:/old.do\";\n return \"redirect:/main.do?x=1\"; }"),
                new ServerCallScanner.Method(3, "a.F", "f", "String f() { return \"forward:/inner/view.do\"; }")));
        assertThat(refs).extracting(ServerCallScanner.ServerRef::url)
                .containsExactly("/ssoLoginSuccess.do", "/loginSuccess.do", "/main.do", "/inner/view.do");
        assertThat(refs.get(1).trigger()).isEqualTo("LoginSuccessHandler.onAuthenticationSuccess 리다이렉트");
        assertThat(refs.get(3).trigger()).isEqualTo("F.f 포워드");
    }

    @Test
    void unlinkedEndpointCalledByTheServerIsServerOnly() {
        List<ScreenLinkAnalyzer.Endpoint> eps = List.of(new ScreenLinkAnalyzer.Endpoint(10, "/loginSuccess.do"),
                new ScreenLinkAnalyzer.Endpoint(11, "/unused.do"), new ScreenLinkAnalyzer.Endpoint(12, "/main.do"));
        List<ScreenLinkAnalyzer.Link> links = ScreenLinkAnalyzer.analyze(Map.of(), eps, Map.of());
        List<ServerCallScanner.ServerRef> refs = List.of(
                new ServerCallScanner.ServerRef("/loginSuccess.do", "spring/context-security.xml", 32, "context-security.xml defaultTargetUrl", null),
                new ServerCallScanner.ServerRef("/main.do", "a.MainController", 0, "MainController.main 리다이렉트", 12L));
        List<ScreenLinkAnalyzer.Link> out = ScreenLinkAnalyzer.withServerCalls(links, eps, refs);
        assertThat(out).filteredOn(l -> l.methodId() == 10).singleElement().satisfies(l -> {
            assertThat(l.status()).isEqualTo(ScreenLinkAnalyzer.SERVER_ONLY);
            assertThat(l.trigger()).isEqualTo("서버 호출: context-security.xml defaultTargetUrl");
            assertThat(l.evidence()).singleElement().satisfies(e -> assertThat(e.line()).isEqualTo(32));
        });
        assertThat(out).filteredOn(l -> l.methodId() == 11).singleElement()
                .satisfies(l -> assertThat(l.status()).isEqualTo(ScreenLinkAnalyzer.UNLINKED));
        // a method redirecting to its own URL does not make it server-called
        assertThat(out).filteredOn(l -> l.methodId() == 12).singleElement()
                .satisfies(l -> assertThat(l.status()).isEqualTo(ScreenLinkAnalyzer.UNLINKED));
    }

    @Test
    void screenLinkedEndpointStaysLinked() {
        List<ScreenLinkAnalyzer.Endpoint> eps = List.of(new ScreenLinkAnalyzer.Endpoint(10, "/login.do"));
        List<ScreenLinkAnalyzer.Link> links = ScreenLinkAnalyzer.analyze(
                Map.of("WEB-INF/jsp/a.jsp", "<a href=\"/login.do\">로그인</a>"), eps, Map.of());
        List<ScreenLinkAnalyzer.Link> out = ScreenLinkAnalyzer.withServerCalls(links, eps,
                List.of(new ServerCallScanner.ServerRef("/login.do", "x.xml", 1, "x.xml loginUrl", null)));
        assertThat(out.get(0).status()).isEqualTo(ScreenLinkAnalyzer.LINKED);
    }

    @Test
    void redirectToUrlConstant(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Files.writeString(dir.resolve("GenericCode.java"), """
                public class GenericCode {
                    public static final int LIST_REDIRECT = 11;
                    public static final String MAIN_REDIRECT   = "/goMain.do";        // 메인
                    public static final String CLOSE_REDIRECT  = "/goClosePage.do";
                }""");
        Map<String, String> consts = ServerCallScanner.urlConstants(List.of(dir));
        assertThat(consts).containsEntry("GenericCode.CLOSE_REDIRECT", "/goClosePage.do").containsEntry("MAIN_REDIRECT", "/goMain.do")
                .doesNotContainKey("GenericCode.LIST_REDIRECT");
        List<ServerCallScanner.ServerRef> refs = ServerCallScanner.javaRefs(List.of(new ServerCallScanner.Method(1, "a.LoginController", "loginSuccess",
                "ModelAndView loginSuccess() { log.debug(\"MAIN_REDIRECT\"); return CommonUtil.getRedirectView(GenericCode.CLOSE_REDIRECT); }")), consts);
        assertThat(refs).singleElement().satisfies(r -> {
            assertThat(r.url()).isEqualTo("/goClosePage.do");
            assertThat(r.trigger()).isEqualTo("LoginController.loginSuccess 리다이렉트 (GenericCode.CLOSE_REDIRECT)");
        });
    }
}
