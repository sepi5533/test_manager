package com.testmanager.analyzer.system.doc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.frontend.report.GoldSetComparator;

class GoldItemsTest {

    private static final String DOC = String.join("\n",
            "CPMS 화면 분석서",
            "요약 메뉴 271개(대 19 / 화면메뉴 185) · 화면(JSP) 810개 · 기능 자원(URL) 1531개",
            "목차",
            " . . . 44. 화면 목록",
            "4. 화면 목록",
            "4.1 시스템 업무 (시스템관리)",
            "No 메뉴ID 중메뉴 > 화면메뉴 진입 URL 화면(JSP)",
            "1 COM_010301 휴일관리 > 휴일관리 /cosy/restde/list.do",
            "cosy/restde/ RestdeList[L], RestdeRegist[R],",
            "3 COM_010501 로그 > 시스템로그 /cosy/log/list.do (     /      )",
            "28 CPW_010104",
            "준법활동 > 점검 /cprs/chk/list.do",
            "5. 화면별 기능 목록",
            "COM_010301 휴일관리 기본 조회 12",
            "부록 A. 전체 화면(JSP) 목록",
            "A.1 cobz — 공통업무",
            "No 폴더 JSP 파일 유형 화면명 / 연결 메뉴",
            "1 faq FaqMngList.jsp 목록 FAQ관리 목록 (COM_930402, COM_940402)",
            "2 faq FaqMngRegist.jsp 등록/수정 FAQ관리 등록화면 (COM_930402)",
            "A.2 cocm — 공통(Common)",
            "1 find FindUserPopup.jsp 팝업 사용자 찾기");

    @Test
    void readsMenusScreensAndStatedCountsOfTheScreenDocument() {
        GoldItems.Parsed p = GoldItems.fromScreenDoc(DOC);
        assertThat(p.items()).filteredOn(i -> "MENU".equals(i.kind())).extracting(GoldItems.Item::key)
                .containsExactly("COM_010301", "COM_010501", "CPW_010104");
        GoldItems.Item first = p.items().get(0);
        assertThat(first.name()).isEqualTo("휴일관리");
        assertThat(first.parent()).isEqualTo("휴일관리");
        assertThat(first.attr()).containsEntry("url", "/cosy/restde/list.do");
        assertThat(p.items()).filteredOn(i -> "MENU".equals(i.kind()) && "CPW_010104".equals(i.key())).singleElement()
                .satisfies(i -> assertThat(i.attr()).containsEntry("url", "/cprs/chk/list.do"));
        assertThat(p.items()).filteredOn(i -> "SCREEN".equals(i.kind())).extracting(GoldItems.Item::key)
                .containsExactly("cobz/faq/FaqMngList", "cobz/faq/FaqMngRegist", "cocm/find/FindUserPopup");
        assertThat(p.items()).filteredOn(i -> "URL".equals(i.kind())).hasSize(3);
        assertThat(p.stated()).containsEntry("MENU", 185).containsEntry("SCREEN", 810).containsEntry("RESOURCE_URL", 1531);
    }

    @Test
    void csvNeedsKindAndKey() {
        GoldItems.Parsed p = GoldItems.fromCsv("ITEM_KIND,ITEM_KEY,ITEM_NAME\nMENU,COM_1,휴일\nBAD,x,\nSCREEN,cobz/faq/FaqList,\nMENU,COM_1,dup\n");
        assertThat(p.items()).extracting(GoldItems.Item::key).containsExactly("COM_1", "cobz/faq/FaqList");
        assertThat(p.problems()).singleElement().asString().contains("3행");
        assertThatThrownBy(() -> GoldItems.fromCsv("A,B\n1,2\n")).hasMessageContaining("ITEM_KIND");
    }

    @Test
    void flatComparisonMatchesBySuffix() {
        GoldSetComparator.KeyDiff d = GoldSetComparator.compareKeys(List.of("COM_1", "faq/FaqList", "cobz/x/Gone"),
                List.of("COM_1", "cobz/faq/FaqList", "cobz/y/New"));
        assertThat(d.matched()).containsExactly("COM_1", "faq/FaqList");
        assertThat(d.missing()).containsExactly("cobz/x/Gone");
        assertThat(d.extra()).containsExactly("cobz/y/New");
        assertThat(d.score().recall()).isEqualTo(2.0 / 3);
    }

    @Test
    void docxParagraphsAndTextDecoding() {
        String xml = "<w:document><w:body><w:p><w:r><w:t>업무 &amp; 설명</w:t></w:r></w:p><w:p><w:r><w:t>둘째</w:t></w:r></w:p></w:body></w:document>";
        assertThat(DocText.docxXml(xml)).isEqualTo("업무 & 설명\n둘째\n");
        assertThat(DocText.decode("﻿가나".getBytes(java.nio.charset.StandardCharsets.UTF_8))).isEqualTo("가나");
        assertThat(DocText.decode("가나".getBytes(java.nio.charset.Charset.forName("MS949")))).isEqualTo("가나");
        assertThatThrownBy(() -> DocText.extract(new byte[] {1}, "a.hwp")).hasMessageContaining(".hwp");
    }
}
