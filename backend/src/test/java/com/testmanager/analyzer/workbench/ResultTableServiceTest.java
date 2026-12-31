package com.testmanager.analyzer.workbench;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.common.AnalyzerException;

/** Result table browser: only catalog tables, only dictionary columns, search text as bind value. */
class ResultTableServiceTest {

    private static final List<Map<String, Object>> COLS = List.of(
            Map.of("name", "RUN_ID", "type", "NUMBER"),
            Map.of("name", "FILE_PATH", "type", "VARCHAR2"),
            Map.of("name", "SCREEN_TYPE", "type", "CHAR"),
            Map.of("name", "BODY", "type", "CLOB"));

    @Test
    void onlyCatalogTablesAreReadable() {
        assertThat(ResultTableService.info("tb_fe_screen").name()).isEqualTo("TB_FE_SCREEN");
        assertThat(ResultTableService.info("TB_SRC_METHOD").group()).isEqualTo("BACKEND");
        assertThatThrownBy(() -> ResultTableService.info("TM_COMMON_CODE")).isInstanceOf(AnalyzerException.class);
        assertThatThrownBy(() -> ResultTableService.info("TB_FE_SCREEN WHERE 1=1 --")).isInstanceOf(AnalyzerException.class);
        assertThat(ResultTableService.CATALOG).extracting(ResultTableService.TableInfo::name).doesNotHaveDuplicates();
    }

    @Test
    void changeListIsShownPerDomainFromOneTable() {
        ResultTableService.TableInfo be = ResultTableService.info("tb_chg_item@backend");
        assertThat(be.table()).isEqualTo("TB_CHG_ITEM");
        assertThat(be.group()).isEqualTo("BACKEND");
        assertThat(be.fixed()).isEqualTo(" AND x.DOMAIN = 'BACKEND'");
        assertThat(be.section()).isEqualTo(ResultTableService.IMPACT_SECTION);
        assertThat(ResultTableService.info("TB_CHG_ITEM@FRONTEND").group()).isEqualTo("FRONTEND");
        assertThat(ResultTableService.info("TB_SRC_METHOD").fixed()).isEmpty();
        assertThatThrownBy(() -> ResultTableService.info("TB_CHG_ITEM")).isInstanceOf(AnalyzerException.class);
    }

    @Test
    void searchUsesDictionaryColumnsAndBindsTheText() {
        ResultTableService.Query all = ResultTableService.where(COLS, null, "list_%.do");
        assertThat(all.sql()).isEqualTo(" AND (UPPER(FILE_PATH) LIKE ? ESCAPE '\\' OR UPPER(SCREEN_TYPE) LIKE ? ESCAPE '\\')");
        assertThat(all.binds()).containsExactly("%LIST\\_\\%.DO%", "%LIST\\_\\%.DO%");

        ResultTableService.Query one = ResultTableService.where(COLS, "body", "x' OR '1'='1");
        assertThat(one.sql()).isEqualTo(" AND (UPPER(DBMS_LOB.SUBSTR(BODY, 4000, 1)) LIKE ? ESCAPE '\\')");
        assertThat(one.binds()).containsExactly("%X' OR '1'='1%");

        assertThat(ResultTableService.where(COLS, "RUN_ID", "45").sql()).contains("UPPER(TO_CHAR(RUN_ID))");
        assertThat(ResultTableService.where(COLS, null, " ").sql()).isEmpty();
        assertThatThrownBy(() -> ResultTableService.where(COLS, "FILE_PATH) OR (1=1", "a")).isInstanceOf(AnalyzerException.class);
    }

    @Test
    void menuUrlInTheJspFolderIsAScreenUrlGuess() {
        assertThat(ResultTableService.sameFolder("/cosy/auth/list.do", "cosy/auth/")).isTrue();
        assertThat(ResultTableService.sameFolder("/COSY/Auth/list.do?x=1", "cosy/auth")).isTrue();
        assertThat(ResultTableService.sameFolder("/cosy/authmenu/listAll.do", "cosy/auth/")).isFalse();
        assertThat(ResultTableService.sameFolder("/cosy/auth/sub/list.do", "cosy/auth/")).isFalse();
        assertThat(ResultTableService.sameFolder("/list.do", "")).isFalse();
    }

    @Test
    void partlyResolvedViewNamesMatchAsPatterns() {
        assertThat(ResultTableService.wildcardViewMatches("{*}/FileUpload", "cocm/file/FileUpload")).isTrue();
        assertThat(ResultTableService.wildcardViewMatches("{*}/FileUpload", "cocm/file/FileUploadArr")).isFalse();
        assertThat(ResultTableService.wildcardViewMatches("{*}/FileUpload", "cocm/file/MyFileUpload")).isFalse();
        assertThat(ResultTableService.wildcardViewMatches("tilespopup{*}/FileUploadPopup", "cocm/file/FileUploadPopup")).isTrue();
        assertThat(ResultTableService.wildcardViewMatches("cobz/{*}/List", "cosy/auth/List")).isFalse();
        assertThat(ResultTableService.pathOnly("/file/fileUpload.do?x=1")).isEqualTo("/file/fileUpload.do");
        assertThat(ResultTableService.pathOnly("file/a.do")).isEqualTo("/file/a.do");
    }

    @Test
    void spaScreensNeverOpenByFilePath() {
        assertThat(ResultTableService.isSpaScreen("REACT", "src/features/communication-records/ReportList.tsx")).isTrue();
        assertThat(ResultTableService.isSpaScreen("VUE", "src/views/A.vue")).isTrue();
        assertThat(ResultTableService.isSpaScreen(null, "src/pages/List.jsx")).isTrue();
        assertThat(ResultTableService.isSpaScreen("JSP", "cobz/faq/FaqList.jsp")).isFalse();
        assertThat(ResultTableService.isSpaScreen("JSP_TILES", "cobz/faq/FaqList.jsp")).isFalse();
        assertThat(ResultTableService.isSpaScreen(null, "html/index.html")).isFalse();
    }

    @Test
    void actionUrlsAreNotPageUrls() {
        assertThat(ResultTableService.isRequestOnly("/cobz/faqmng/view.do")).isFalse();
        assertThat(ResultTableService.isRequestOnly("/cobz/faqmng/regist.do")).isFalse();
        assertThat(ResultTableService.isRequestOnly("/cobz/faqmng/modify.do")).isFalse();
        assertThat(ResultTableService.isRequestOnly("/cobz/faqmng/save.do")).isTrue();
        assertThat(ResultTableService.isRequestOnly("/cobz/faqmng/ajaxList.do")).isTrue();
        assertThat(ResultTableService.isRequestOnly("/cobz/faqmng/updateSttus.do")).isTrue();
    }

    @Test
    void editableColumnsAndValueParsing() {
        assertThat(ResultTableService.editable("RUN_ID", "NUMBER")).isFalse();
        assertThat(ResultTableService.editable("REVIEW_STATUS", "VARCHAR2")).isFalse(); // would go around the approval
        assertThat(ResultTableService.editable("MENU_NAME", "VARCHAR2")).isTrue();
        assertThat(ResultTableService.editable("SORT_ORDER", "NUMBER")).isTrue();
        assertThat(ResultTableService.editable("BODY", "CLOB")).isTrue();
        assertThat(ResultTableService.editable("CREATED_AT", "TIMESTAMP(6)")).isTrue();
        assertThat(ResultTableService.editable("META", "JSON")).isFalse();
        assertThat(ResultTableService.editable("DATA", "BLOB")).isFalse();

        assertThat(ResultTableService.parseNumber(" 12.5 ", "X")).isEqualByComparingTo("12.5");
        assertThatThrownBy(() -> ResultTableService.parseNumber("abc", "X")).isInstanceOf(AnalyzerException.class);
        assertThat(ResultTableService.parseDateTime("2026-12-11", "D")).isEqualTo(java.time.LocalDateTime.of(2026, 12, 11, 0, 0));
        assertThat(ResultTableService.parseDateTime("2026-12-11 10:20:30", "D")).isEqualTo(java.time.LocalDateTime.of(2026, 12, 11, 10, 20, 30));
        assertThat(ResultTableService.parseDateTime("2026-12-11T10:20:30.5", "D").getNano()).isEqualTo(500_000_000);
        assertThatThrownBy(() -> ResultTableService.parseDateTime("11/12/2026", "D")).isInstanceOf(AnalyzerException.class);
    }

    @Test
    void menuOpensByTheRouteOfTheSpa() {
        String legacy = "/cosy/mndt/listAll.do";
        assertThat(ResultTableService.menuUrl(legacy, "/system-admin/delegations")).isEqualTo("/system-admin/delegations");
        assertThat(ResultTableService.menuUrlNote(legacy, "/system-admin/delegations", true)).isEqualTo(" · 메뉴 등록 주소 " + legacy);
        // no route known: the registered URL stays, with a warning only for a SPA (a JSP system opens it as is)
        assertThat(ResultTableService.menuUrl(legacy, null)).isEqualTo(legacy);
        assertThat(ResultTableService.menuUrlNote(legacy, null, true)).contains("열리지 않을 수 있음");
        assertThat(ResultTableService.menuUrlNote(legacy, " ", false)).isEqualTo("");
        assertThat(ResultTableService.menuUrlNote("/reports", "/reports", true)).isEqualTo("");
    }
}
