package com.testmanager.analyzer.system.doc;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReqDocParserTest {

    private static final String BE = """
            # EdcSrch 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

            ## 화면-프로그램 매핑 요약

            | No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
            |---|---|---|---|---|---|
            | 79 | CPW_070105 | 준법활동 관리(관리부서) > 교육관리 > 교육결과조회 | /cped/srch/list.do | 첨부파일(조회) | 진입: EdcSrchController |

            ## 0. 템플릿 사용 안내

            | 항목 | 규칙 |
            |---|---|
            | 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB) |

            | 요구사항 ID | 내용 | 근거 | TC | 비고 |
            |---|---|---|---|---|
            | REQ-EGV-001 | GenericController 상속 제거 | 5.1 | TC-EGV-001 | |
            | REQ-EGV-002 | GenericServiceImpl 상속 제거 | 5.1 | TC-EGV-002 | |
            | REQ-WEB-001 | 목록 API 기본 연도 | 7.1 | TC-WEB-001 | |
            | REQ-WEB-001 | (다른 표에 같은 ID 반복) | 7.1 | TC-WEB-001 | |
            """;

    private static final String FE = """
            # JSP → React 전환 요구사항 정의서 — CPW_070105 교육결과조회

            ## 2. 화면 목록 (인벤토리)

            | 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
            |---|---|---|---|---|---|---|---|---|---|---|---|
            | CPW_070105_01 | 교육결과조회 목록 | 준법활동 관리 > 교육관리 > 교육결과조회 | /WEB-INF/jsp/cped/srch/EdcSrchList.jsp | /cped/srch/list.do, /cped/srch/search.do | EdcSrchController.list() | 목록 | N | 유지 | 중 | 하 | |
            | CPW_070105_02 | 교육결과조회 상세 | 준법활동 관리 > 교육관리 > 교육결과조회 | /WEB-INF/jsp/cped/srch/EdcSrchView.jsp | /cped/srch/view.do | EdcSrchController.view() | 상세 | N | 유지 | 상 | 하 | |

            | 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
            |---|---|---|---|---|---|
            | REQ-FN-CPW_070105_01-001 | FN | 검색 조건으로 조회 | 유지 | 상 | ② |
            | REQ-UI-CPW_070105_01-006 | UI | 부분 갱신 | 개선 | 상 | ④ |
            """;

    @Test
    void backendProgramDocument() {
        ReqDocParser.Doc d = ReqDocParser.parse("BACKEND", "2.9 준법활동 관리 (관리부서)/EdcSrch_pgm_request.md", BE);
        assertThat(d.reqId()).isEqualTo("BE-EdcSrch");
        assertThat(d.name()).isEqualTo("EdcSrch (교육결과조회)");
        assertThat(d.bizArea()).isEqualTo("준법활동 관리 (관리부서)");
        assertThat(d.menuIds()).containsExactly("CPW_070105");
        assertThat(d.urls()).containsExactly("/cped/srch/list.do");
        assertThat(d.matchPattern()).isEqualTo(".EdcSrchController|/cped/srch/list.do");
        assertThat(d.detailCount()).isEqualTo(3);
        assertThat(d.detailByType()).containsEntry("EGV", 2).containsEntry("WEB", 1);
        assertThat(d.desc()).contains("세부 요구사항 3건", "EGV 2 · WEB 1");
    }

    @Test
    void frontendScreenDocument() {
        ReqDocParser.Doc d = ReqDocParser.parse("FRONTEND", "4.9 준법활동 관리 (관리부서)\\CPW_070105_screen_request.md", FE);
        assertThat(d.reqId()).isEqualTo("FE-CPW_070105");
        assertThat(d.name()).isEqualTo("CPW_070105 교육결과조회");
        assertThat(d.menuIds()).containsExactly("CPW_070105");
        assertThat(d.urls()).containsExactly("/cped/srch/list.do", "/cped/srch/search.do", "/cped/srch/view.do");
        assertThat(d.jsps()).containsExactly("/EdcSrchList.jsp", "/EdcSrchView.jsp");
        assertThat(d.matchPattern()).startsWith("CPW_070105|/EdcSrchList.jsp|/EdcSrchView.jsp|/cped/srch/list.do");
        assertThat(d.priority()).isEqualTo("상");
        assertThat(d.detailCount()).isEqualTo(2);
        assertThat(d.relPath()).isEqualTo("4.9 준법활동 관리 (관리부서)/CPW_070105_screen_request.md");
    }

    @Test
    void commonScreenDocumentKeepsItsName() {
        ReqDocParser.Doc d = ReqDocParser.parse("FRONTEND", "4.20 메뉴 외 화면/BoardList_common_request.md",
                "# JSP → React 전환 요구사항 정의서 — BoardList (공통 게시판 목록)\n");
        assertThat(d.reqId()).isEqualTo("FE-BoardList_common");
        assertThat(d.name()).isEqualTo("BoardList (공통 게시판 목록)");
        assertThat(d.menuIds()).isEmpty();
        assertThat(d.matchPattern()).isNull();
    }

    @Test
    void filePatterns() {
        assertThat(ReqDocParser.matches("EdcSrch_pgm_request.md", ReqDocParser.defaultPattern("BACKEND"))).isTrue();
        assertThat(ReqDocParser.matches("00_프로그램_색인.md", ReqDocParser.defaultPattern("BACKEND"))).isFalse();
        assertThat(ReqDocParser.matches("BoardList_common_request.md", ReqDocParser.defaultPattern("FRONTEND"))).isTrue();
        assertThat(ReqDocParser.matches("CPW_070105_SCREEN_REQUEST.MD", ReqDocParser.defaultPattern("FRONTEND"))).isTrue();
        assertThat(ReqDocParser.matches("a.md", null)).isTrue();
        assertThat(ReqDocParser.matches("a.pdf", "")).isFalse();
    }
}
