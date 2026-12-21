package com.testmanager.analyzer.workbench;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ScreenDescriberTest {

    private static final String INC_BTN = """
            <%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
            <%@ taglib prefix="c" 		uri="http://java.sun.com/jsp/jstl/core"%>

            <script type="text/javascript">
            	$(function(){
            		<c:forEach var="r" items="${removeBtnList}" varStatus="s">
            			if($(".${r.btnTyCdId}").prop("tagName") == "TR" || $(".${r.btnTyCdId}").prop("tagName") == "TD"){
            				$(".${r.btnTyCdId}").removeAttr("onclick").off("click");
            			} else {
            				$(".${r.btnTyCdId}").remove();
            			}
            		</c:forEach>
            	});
            </script>
            """;

    private static final String INC_BTN_CTRL = """
            	@RequestMapping("/incBtn.do")
            	public String incBtn(@ModelAttribute IncMenuVO entity, HttpServletRequest request, ModelMap model) throws BaseException {
            		try {
            			model.addAttribute("removeBtnList", incMenuService.removeBtnList(entity));
            		} catch (Exception e) {
            			throw new EgovBizException(StringUtil.getPrintStackTraceString(e));
            		}
            		return "cocm/layout/IncBtn";
            	}
            """;

    @Test
    @SuppressWarnings("unchecked")
    void scriptOnlyFragmentThatRemovesButtons() {
        Map<String, Object> d = ScreenDescriber.describe(INC_BTN, "LAYOUT",
                List.of(new ScreenDescriber.Controller("com.tyli.cpms.cocm.layout.IncMenuController", "incBtn", INC_BTN_CTRL)),
                List.of(new ScreenDescriber.TilesUse("WEB-INF/config/tiles/layout.xml", "incBtn", 3)), List.of());
        String summary = (String) d.get("summary");
        assertThat(summary).contains("스크립트만 들어 있는 조각")
                .contains("removeBtnList 목록")
                .contains("btnTyCdId")
                .contains("지웁니다")
                .contains("클릭 동작만 해제")
                .contains("허용되지 않은 버튼을 감추는 권한 처리용");
        List<String> points = (List<String>) d.get("points");
        assertThat(points).anyMatch(p -> p.contains("보이는 HTML 요소 없음"));
        assertThat(points).anyMatch(p -> p.contains("IncMenuController.incBtn") && p.contains("removeBtnList ← incMenuService.removeBtnList(entity)")
                && p.contains("반환 \"cocm/layout/IncBtn\""));
        assertThat(points).anyMatch(p -> p.contains("layout.xml") && p.contains("'incBtn'") && p.contains("3곳"));
        assertThat(points).anyMatch(p -> p.contains("단독으로 열지 않습니다"));
        assertThat(d.get("standalone")).isEqualTo(true);
        assertThat(d.get("noView")).isEqualTo(true);
        // the loop variable r is not a model value
        assertThat(points).contains("컨트롤러에서 받는 값: removeBtnList");
    }

    @Test
    void listScreenWithSearchForm() {
        String jsp = """
                <h3 class="tit">FAQ 관리</h3>
                <form id="searchForm" action="list.do">
                  <input type="text" name="searchWrd"/><select name="searchCnd"><option>제목</option></select>
                  <input type="button" class="btn" value="조회" onclick="fn_search()"/>
                </form>
                <table><c:forEach var="row" items="${resultList}"><tr><td>${row.qestnSj}</td></tr></c:forEach></table>
                <script>function fn_search(){ document.searchForm.submit(); } function fn_view(id){ location.href='/cobz/faqmng/view.do?id='+id; }</script>
                """;
        Map<String, Object> d = ScreenDescriber.describe(jsp, "ETC", List.of(), List.of(), List.of());
        assertThat((String) d.get("summary")).contains("목록 화면");
        assertThat(d.get("points").toString()).contains("화면 제목: FAQ 관리").contains("resultList").contains("폼 전송").contains("/cobz/faqmng/view.do");
        assertThat(d.get("standalone")).isEqualTo(false);
        assertThat(d.get("noView")).isEqualTo(false);
    }

    @Test
    void springFormEntryScreen() {
        String jsp = "<form:form commandName=\"vo\" id=\"frm\"><table><tr><td><form:input path=\"qestnSj\"/></td></tr>"
                + "<tr><td><form:textarea path=\"answerCn\"/></td></tr></table></form:form>"
                + "<a href=\"#\" class=\"btn\" onclick=\"fn_save()\">저장</a>"
                + "<script>function fn_save(){ $('#frm').attr('action','/cobz/faqmng/insert.do').submit(); }</script>";
        Map<String, Object> d = ScreenDescriber.describe(jsp, "ETC", List.of(), List.of(), List.of());
        assertThat((String) d.get("summary")).contains("입력(등록·수정) 화면");
        assertThat(d.get("points").toString()).contains("폼 1").contains("입력 항목 1").contains("여러 줄 입력 1").contains("/cobz/faqmng/insert.do");
    }

    @Test
    void layoutWithTilesSlots() {
        String jsp = "<html><body><tiles:insertAttribute name=\"header\"/><tiles:insertAttribute name=\"incBtn\"/>"
                + "<div id=\"content\"><tiles:insertAttribute name=\"body\"/></div></body></html>";
        Map<String, Object> d = ScreenDescriber.describe(jsp, "LAYOUT", List.of(), List.of(), List.of());
        assertThat((String) d.get("summary")).contains("레이아웃 틀").contains("header, incBtn, body");
    }

    @Test
    void unreadableSource() {
        Map<String, Object> d = ScreenDescriber.describe(null, null, List.of(), List.of(), List.of());
        assertThat((String) d.get("summary")).contains("소스를 읽지 못해");
    }

    @Test
    @SuppressWarnings("unchecked")
    void errorPageShownByExceptionResolver() {
        String jsp = "<html><body><table><tr><th>오류</th><td>${exception.message}</td></tr></table><script>history.back();</script></body></html>";
        Map<String, Object> d = ScreenDescriber.describe(jsp, "ERROR", List.of(), List.of(),
                List.of(new ScreenDescriber.ErrorUse("WEB-INF/config/dispatcher-servlet.xml", "EXCEPTION",
                        "egovframework.rte.fdl.cmmn.exception.EgovBizException")));
        assertThat((String) d.get("summary")).contains("EgovBizException").contains("오류 화면").contains("화면 URL이 따로 없고")
                .doesNotContain("상세 화면");
        assertThat((List<String>) d.get("points")).anyMatch(p -> p.contains("dispatcher-servlet.xml") && p.contains("SimpleMappingExceptionResolver"));
        assertThat(d.get("noView")).isEqualTo(true);
        assertThat(d.get("errorView")).isEqualTo(true);
    }

    @Test
    void errorPageReturnedByControllerStaysOpenable() {
        Map<String, Object> d = ScreenDescriber.describe("<html><body><p>권한이 없습니다</p></body></html>", "ERROR",
                List.of(new ScreenDescriber.Controller("a.AuthController", "denied", "return \"cocm/error/accessDenied\";")), List.of(),
                List.of(new ScreenDescriber.ErrorUse("WEB-INF/config/dispatcher-servlet.xml", "EXCEPTION", "AccessDeniedException")));
        assertThat(d.get("noView")).isEqualTo(false);
        assertThat(d.get("errorView")).isEqualTo(true);
    }

    @Test
    void errorUsesReadsResolverAndSkipsComments(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path cfg = java.nio.file.Files.createDirectories(dir.resolve("WEB-INF/config"));
        java.nio.file.Files.writeString(cfg.resolve("dispatcher-servlet.xml"), """
                <beans>
                <bean class="org.springframework.web.servlet.handler.SimpleMappingExceptionResolver">
                    <property name="defaultErrorView" value="cocm/error/error"/>
                    <property name="exceptionMappings"><props>
                        <prop key="egovframework.rte.fdl.cmmn.exception.EgovBizException">cocm/error/bizException</prop>
                        <!-- <prop key="x.Other">cocm/error/bizException</prop> -->
                    </props></property>
                </bean></beans>""");
        java.nio.file.Files.writeString(dir.resolve("WEB-INF/web.xml"), """
                <web-app><!-- <error-page><error-code>404</error-code><location>/WEB-INF/jsp/cocm/error/error.jsp</location></error-page> -->
                <error-page><error-code>500</error-code><location>/WEB-INF/jsp/cocm/error/bizException.jsp</location></error-page></web-app>""");
        List<ScreenDescriber.ErrorUse> biz = ResultTableService.errorUses(dir, "WEB-INF/jsp/cocm/error/bizException.jsp");
        assertThat(biz).extracting(ScreenDescriber.ErrorUse::kind).containsExactlyInAnyOrder("EXCEPTION", "ERROR_PAGE");
        assertThat(biz).extracting(ScreenDescriber.ErrorUse::trigger).contains("egovframework.rte.fdl.cmmn.exception.EgovBizException", "500");
        assertThat(ResultTableService.errorUses(dir, "WEB-INF/jsp/cocm/error/error.jsp")).extracting(ScreenDescriber.ErrorUse::kind)
                .containsExactly("DEFAULT");
        assertThat(ResultTableService.errorUses(dir, "WEB-INF/jsp/cobz/faq/FaqMngList.jsp")).isEmpty();
    }

    private static final String BIZ_EXCEPTION = """
            <%@ page contentType="text/html; charset=utf-8"%>
            <html><head><title><spring:message code="solution.name"/></title></head>
            <body><table style="width:100%"><tr><td align="center" valign="top">
                <spring:message code='common.msg.bizException' />
            </td></tr></table>
            <script>function fncGoAfterErrorPage(){ history.back(-2); }</script></body></html>""";

    @Test
    @SuppressWarnings("unchecked")
    void errorPageShowsItsTextWithMessages() {
        assertThat(ScreenDescriber.messageCodes(BIZ_EXCEPTION)).containsExactly("common.msg.bizException");
        Map<String, Object> d = ScreenDescriber.describe(BIZ_EXCEPTION, "ERROR", List.of(), List.of(),
                List.of(new ScreenDescriber.ErrorUse("WEB-INF/config/dispatcher-servlet.xml", "EXCEPTION", "EgovBizException")),
                Map.of("common.msg.bizException", "수행중 오류가 발생하였습니다."));
        assertThat((List<String>) d.get("points")).contains("화면에 보이는 내용: \"수행중 오류가 발생하였습니다.\"");
        // without the message file the code is shown
        assertThat(ScreenDescriber.shownText(BIZ_EXCEPTION, Map.of())).isEqualTo("[메시지 common.msg.bizException]");
        assertThat(ScreenDescriber.shownText("<html><body><table><tr><td>파일 업로드 용량 제한</td></tr></table></body></html>", Map.of()))
                .isEqualTo("파일 업로드 용량 제한");
    }

    @Test
    void messagesFromProjectResources(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path res = java.nio.file.Files.createDirectories(dir.resolve("src/main/resources/message"));
        java.nio.file.Files.writeString(res.resolve("message-common_en.properties"), "common.msg.bizException=An error occurred.\n");
        java.nio.file.Files.writeString(res.resolve("message-common.properties"),
                "common.msg.bizException=\\uc218\\ud589\\uc911 \\uc624\\ub958\n");
        java.nio.file.Path web = java.nio.file.Files.createDirectories(dir.resolve("WebContent"));
        assertThat(ResultTableService.messages(List.of(web), java.util.Set.of("common.msg.bizException", "none")))
                .containsExactly(Map.entry("common.msg.bizException", "수행중 오류"));
    }

    private static final String PROTO_PAGE = """
            @RequestMapping("/protoTypePage.do")
            public String protoTypePage(HttpServletRequest request, ModelMap model) throws BaseException {
                String url = request.getParameter("url");
                if("".equals(url) || url == null){
                    url = "/protoTypeMain";
                }
                return "dev/prototype" + url;
            }""";

    @Test
    @SuppressWarnings("unchecked")
    void screenPickedByRequestParameter() {
        ScreenDescriber.Controller c = new ScreenDescriber.Controller("com.tyli.cpms.dev.prototype.web.ProtoTypeController", "protoTypePage", PROTO_PAGE);
        ScreenDescriber.ParamView v = ScreenDescriber.paramView("WEB-INF/jsp/dev/prototype/cpms/cpad/cpadRegist03.jsp", c, "/protoTypePage.do");
        assertThat(v).isNotNull();
        assertThat(v.param()).isEqualTo("url");
        assertThat(v.value()).isEqualTo("/cpms/cpad/cpadRegist03");
        assertThat(v.example()).isEqualTo("/protoTypePage.do?url=/cpms/cpad/cpadRegist03");
        Map<String, Object> d = ScreenDescriber.describe("<html><body><table><tr><td>x</td></tr></table></body></html>", "DEV",
                List.of(), List.of(), List.of(), Map.of(), List.of(v));
        assertThat((List<String>) d.get("points"))
                .anyMatch(p -> p.contains("ProtoTypeController.protoTypePage (/protoTypePage.do)") && p.contains("요청 파라미터 url"))
                .contains("이 화면을 지정하는 값: url=/cpms/cpad/cpadRegist03 (예: /protoTypePage.do?url=/cpms/cpad/cpadRegist03)");
        // not under the prefix, a path-variable mapping, or a fixed return
        assertThat(ScreenDescriber.paramView("WEB-INF/jsp/cobz/faq/FaqMngList.jsp", c, "/protoTypePage.do")).isNull();
        assertThat(ScreenDescriber.paramView("WEB-INF/jsp/dev/prototype/cpms/cpad/cpadRegist03.jsp", c, "/{pkgNm}/x.do").example()).isNull();
        assertThat(ScreenDescriber.paramView("WEB-INF/jsp/dev/prototype/cpms/cpad/cpadRegist03.jsp",
                new ScreenDescriber.Controller("A", "m", "String u = request.getParameter(\"u\"); return \"dev/prototype/protoType\";"), "/a.do")).isNull();
        // a prefix that is only part of a folder name does not match
        assertThat(ScreenDescriber.paramView("WEB-INF/jsp/dev/prototypeX/a.jsp", c, "/protoTypePage.do")).isNull();
    }
}
