package com.testmanager.analyzer.userflow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MenuTitlesTest {

    private static final MenuTitles.Menu JOB = new MenuTitles.Menu("COM_930501", "업무 담당자 관리", "공통업무 > 업무 관리 > 업무 담당자 관리");

    @Test
    void codeTitleIsReplacedByMenuNameAndAction() {
        assertThat(MenuTitles.isCodeTitle("JobChrgController#save")).isTrue();
        assertThat(MenuTitles.isCodeTitle(null)).isTrue();
        assertThat(MenuTitles.isCodeTitle("업무 담당자 저장")).isFalse();
        assertThat(MenuTitles.title(JOB, "JobChrgController#save", "/cobz/jobchrg/save.do")).isEqualTo("업무 담당자 관리 · 저장");
    }

    @Test
    void actionComesFromMethodThenUrl() {
        assertThat(MenuTitles.action("XController#ajaxListAll", null)).isEqualTo("목록 조회");
        assertThat(MenuTitles.action("XController#insertForm", null)).isEqualTo("등록 화면");
        assertThat(MenuTitles.action("XController#exceldownJxls", null)).isEqualTo("엑셀 다운로드");
        assertThat(MenuTitles.action("XController#ajaxDuplChk", null)).isEqualTo("중복 확인");
        assertThat(MenuTitles.action(null, "/cobz/jobchrg/delete.do,/cobz/jobchrg/remove.do")).isEqualTo("삭제");
        assertThat(MenuTitles.action("XController#doSomething", null)).isEqualTo("doSomething");
        // screen-opening handler vs the processing handler its save button posts to
        assertThat(MenuTitles.action(null, "/cosy/restde/regist.do")).isEqualTo("등록 화면");
        assertThat(MenuTitles.action(null, "/cosy/restde/insert.do")).isEqualTo("등록 처리");
        assertThat(MenuTitles.action(null, "/cosy/restde/modify.do")).isEqualTo("수정 화면");
        assertThat(MenuTitles.action(null, "/cosy/restde/update.do")).isEqualTo("수정 처리");
        assertThat(MenuTitles.action("XController#ajaxUpdate", null)).isEqualTo("수정 처리");
    }

    @Test
    void camelCaseVerbInsideTheName() {
        assertThat(MenuTitles.action("XController#codeAjaxSave", null)).isEqualTo("저장 (codeAjaxSave)");
        assertThat(MenuTitles.action("XController#incView", null)).isEqualTo("상세 조회 (incView)");
        assertThat(MenuTitles.action(null, "/cpcl/sataplcnt/target/temp/targetTempEexceldown.do"))
                .isEqualTo("엑셀 다운로드 (targetTempEexceldown)");
        assertThat(MenuTitles.action("XController#ajaxString", null)).isEqualTo("ajaxString");
        assertThat(MenuTitles.action("XController#homeAddress", null)).isEqualTo("homeAddress"); // Address is not "add"
        assertThat(MenuTitles.action("XController#codeSaveForm", null)).isEqualTo("입력 화면 (codeSaveForm)");
    }

    @Test
    void storedTitleIsHumanized() {
        assertThat(MenuTitles.humanize("주의사항 관리 · codeAjaxSave")).isEqualTo("주의사항 관리 · 저장 (codeAjaxSave)");
        assertThat(MenuTitles.humanize("신고 대상자 관리 · 삭제")).isEqualTo("신고 대상자 관리 · 삭제");
        assertThat(MenuTitles.humanize("주의사항 관리 · ajaxString")).isEqualTo("주의사항 관리 · ajaxString");
        assertThat(MenuTitles.humanize("FAQ")).isEqualTo("FAQ");
    }
}
