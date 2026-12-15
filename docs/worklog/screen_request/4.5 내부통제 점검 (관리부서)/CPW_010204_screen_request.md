# JSP → React 전환 요구사항 정의서 — CPW_010204 자율점검 결과보고

> 근거: `blueit/docs/screen_analize.pdf` 4.5 내부통제 점검(관리부서) No.32 · 메뉴 ID CPW_010204 · 진입 URL `/cpca/report/list.do`  
> 템플릿: `blueit/docs/screen_request_template.md` · 소스 분석(`blueit/cpms`) 기반 자동 역분석 결과 — **전환 방식·우선순위·API 설계는 제안값이며 현업/설계 검토 후 확정**한다.

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | 준법지원시스템(CPMS, COMPLIANCE WARE) JSP → React 전환 |
| 대상 시스템 | 준법지원시스템 CPMS (eGovFrame 3.x · Spring MVC · Spring Security 3.2 · JSP/Apache Tiles · MyBatis · Oracle) |
| 전환 목표 기술 | React + TypeScript + Vite (확정 필요) |
| 백엔드 방식 | 기존 Spring Controller → Service → Mapper 재사용, REST API(JSON) 엔드포인트 신규 개발 (확정 필요) |
| 작성자 | (작성자 기입) |
| 작성일 | 2026-12-13 |
| 검토/승인자 | (기입) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 |  | 최초 작성 (소스 역분석 자동 생성) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CPW_010204 메뉴(내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고) 화면 JSP 14본: CpcaReportList, CpcaReportRegist, CpcaReportView, CpcaPlanList, CpcaPlanPopupList, CpcaPlanPopupView, CpcaPlanRegist, CpcaPlanView, CpcaRetiemChoiseList, CpcaRetiemList, CpcaRetiemMngRegist, CpcaRetiemPopupList, CpcaRetiemRegist, CpcaRetiemView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 자율점검 업무구분 | 공통코드 CPW_201 — 자율점검, 공정거래, 수시(기타)점검 |
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |
| 자율점검 계획상태 | 공통코드 CPW_202 — 작성, 제출중, 완료 |
| 대상부서유형 | 공통코드 CPW_030 — 본사, FC사업부, FC지점, 독립창구, DM사업부, HB지점, TM지점, TM지점(대), GA사업단, 방카사업단, 고객센터, 감사/준법 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_010204_01 | 자율점검 결과보고 목록 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/report/CpcaReportList.jsp | /cpca/report/list.do, /cpca/report/search.do | CpcaReportController.list(), CpcaReportController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_010204_02 | 자율점검 결과보고 등록/수정 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/report/CpcaReportRegist.jsp | /cpca/report/regist.do, /cpca/report/modify.do | CpcaReportController.regist(), CpcaReportController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPW_010204_03 | 자율점검 결과보고 상세 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/report/CpcaReportView.jsp | /cpca/report/view.do | CpcaReportController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |
| CPW_010204_04 | 자율점검 결과보고 목록 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/plan/CpcaPlanList.jsp | /cpca/plan/list.do, /cpca/plan/search.do | CpcaPlanController.list(), CpcaPlanController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_010204_05 | 자율점검 결과보고 팝업 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/plan/CpcaPlanPopupList.jsp | /cpca/plan/popup/list.do, /cpca/plan/popup/search.do | CpcaPlanController.popupList(), CpcaPlanController.popupList() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_010204_06 | 자율점검 결과보고 팝업 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/plan/CpcaPlanPopupView.jsp | /cpca/plan/popup/view.do | CpcaPlanController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_010204_07 | 자율점검 결과보고 등록/수정 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/plan/CpcaPlanRegist.jsp | /cpca/plan/regist.do, /cpca/plan/modify.do | CpcaPlanController.regist(), CpcaPlanController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPW_010204_08 | 자율점검 결과보고 상세 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/plan/CpcaPlanView.jsp | /cpca/plan/view.do | CpcaPlanController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_010204_09 | 자율점검 결과보고 목록 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemChoiseList.jsp | /cpca/retiem/choise/list.do | CpcaRetiemController.choiseList() | 목록 | N | 유지 | 상 | 상 |  |
| CPW_010204_10 | 자율점검 결과보고 목록 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemList.jsp | /cpca/retiem/list.do, /cpca/retiem/search.do | CpcaRetiemController.list(), CpcaRetiemController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_010204_11 | 자율점검 결과보고 등록/수정 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemMngRegist.jsp | /cpca/retiem/mngRegist.do | CpcaRetiemController.mngRegist() | 등록·수정 | N | 유지 | 상 | 중 |  |
| CPW_010204_12 | 자율점검 결과보고 팝업 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemPopupList.jsp | /cpca/retiem/popup/list.do, /cpca/retiem/popup/search.do | CpcaRetiemController.popupList(), CpcaRetiemController.popupList() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_010204_13 | 자율점검 결과보고 등록/수정 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemRegist.jsp | /cpca/retiem/regist.do, /cpca/retiem/modify.do | CpcaRetiemController.regist(), CpcaRetiemController.modify() | 등록·수정 | N | 유지 | 상 | 하 |  |
| CPW_010204_14 | 자율점검 결과보고 상세 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemView.jsp | /cpca/retiem/view.do | CpcaRetiemController.view() | 상세 | N | 유지 | 상 | 하 |  |

### 2.1 공통 레이아웃·Include 목록

| 파일 | 역할 | 사용 화면 수 | React 대응 |
|---|---|---|---|
| /WEB-INF/jsp/cocm/layout/layout.jsp | Tiles 기본 레이아웃(tilesbase/tilessub) | 전 화면(Tiles) | <MainLayout /> |
| /layout/incHead.do (IncHead.jsp) | 공통 CSS/JS 로딩, 메타 | 전 화면(Tiles) | index.html · 전역 스타일 |
| /layout/incHeader.do (IncHeader.jsp) | 상단 헤더(로그인 사용자·로그아웃) | 전 화면(Tiles) | <AppHeader /> |
| /layout/incTopMenuList.do (IncTopMenu.jsp) | 상단 GNB 메뉴 | 전 화면(Tiles) | <TopMenu /> |
| /layout/incLeftMenuList.do (IncLeftMenu.jsp) | 좌측 메뉴 | 전 화면(Tiles) | <SideMenu /> |
| /layout/incLocationList.do (IncLocation.jsp) | Location(브레드크럼) | 전 화면(Tiles) | <Breadcrumb /> |
| /layout/incBtn.do (IncBtn.jsp) | 권한(버튼유형)별 버튼 제어 | 전 화면(Tiles) | useAuth() · <AuthButton /> |
| /WEB-INF/jsp/cocm/layout/IncFooter.jsp | 하단 푸터 | 전 화면(Tiles) | <AppFooter /> |
| /WEB-INF/jsp/cocm/layout/popupLayout.jsp | Tiles 팝업 레이아웃(tilespopup) | 전 화면(Tiles) | <Modal /> · <PopupLayout /> |
| /WEB-INF/jsp/cocm/com/Common.jsp | 공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등) | 631 | 공통 유틸(utils) · <EmptyState /> |
| /goPagination.do | 페이징 네비게이션 | 210 | <Pagination /> |
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp | 업무 공통 조각 화면(IncCpcaPlanView) | 4 | <IncCpcaPlanView /> |

## 3. 화면 상세 분석

### 3.1 [CPW_010204_01] 자율점검 결과보고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_01 / 자율점검 결과보고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpca/report/CpcaReportList.jsp (102 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpca/report/list.do); CpcaReportController.list → /cpca/report/list.do; CpcaReportController.list → /cpca/report/search.do |
| 호출 파라미터 | reportId |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대상업무, 점검년월, ~, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpca/report/CpcaReportList.jsp:L8-L45 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.reportId}'); | cpca/report/CpcaReportList.jsp:L53-L90 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/report/CpcaReportList.jsp:L91 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/report/CpcaReportList.jsp:L38-L48 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상업무 | srchJobTypeCdId | 선택(콤보) | N | - | - | ${cpcaReportVO.srchJobTypeCdId} | 공통코드 CPW_201(자율점검 업무구분) | 검색 조건 · L12 |
| 2 | 점검년월 | srchPlanBgnYm | 텍스트 | N | - | - | ${cpcaReportVO.srchPlanBgnYm} | - | 검색 조건 · L16 |
| 3 | ~ | srchPlanEndYm | 텍스트 | N | - | - | ${cpcaReportVO.srchPlanEndYm} | - | 검색 조건 · L18 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcaReportVO.srchSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L22 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cpcaReportVO.srchTy} | 고정 옵션 | 검색 조건 · L28 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaReportVO.srchWrd} | - | 검색 조건 · L35 |
| 7 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${list[].jobTypeCdNm} | - | 목록 표 #1 L53 · 정렬키 JOB_TYPE_CD_ID |
| 8 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L53 · 정렬키 PLAN_YM |
| 9 | 계획명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L53 · 정렬키 PLAN_SJ |
| 10 | 보고서 제목 | reportSj | 출력(그리드) | - | - | - | ${list[].reportSj} | - | 목록 표 #1 L53 · 정렬키 REPORT_SJ |
| 11 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L53 · 정렬키 STTUS_CD_ID |
| 12 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L53 · 정렬키 UPD_USER_NM |
| 13 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L53 · 정렬키 UPD_DT |
| 14 | reportId | reportId | hidden | - | - | - | ${cpcaReportVO.reportId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpca/report/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/report/CpcaReportList.jsp:L38 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/report/regist.do / goAction | 페이지 이동(새로고침) | cpca/report/CpcaReportList.jsp:L48 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpca/report/view.do / fn_view | 페이지 이동(새로고침) | cpca/report/CpcaReportList.jsp:L53 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L78 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcaReportVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (reportId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchJobTypeCdId" queryKey="selectCodeList" paramVal="CPW_201"> | 공통코드 CPW_201(자율점검 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_201" /> + /api/codes/CPW_201 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L22 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L91 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L38 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L91 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L68 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L16 |

화면 스크립트 함수: `fn_view()` L97

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaReportRegist (/cpca/report/regist.do) | 이동 | reportId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaReportView (/cpca/report/view.do) | 이동 | reportId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_01-001 | FN | 검색 조건(대상업무, 점검년월, ~, 상태, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010204_01-002 | FN | '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 계획명, 보고서 제목, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 대상업무, 점검년월, 계획명, 보고서 제목, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/report/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/report/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010204_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010204_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpca/report/list.do, /cpca/report/search.do, /cpca/report/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_010204_02] 자율점검 결과보고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_02 / 자율점검 결과보고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpca/report/CpcaReportRegist.jsp (217 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpcaReportController.regist → /cpca/report/regist.do; CpcaReportController.modify → /cpca/report/modify.do |
| 호출 파라미터 | sttusCdId, planId, retiemIdArr, resultRmArr |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cpca/report/CpcaReportRegist.jsp:L71-L102 |
| 입력/표시 영역 — 표 #1 | 계획정보, 보고서 제목, 내용, 파일첨부 | 항목 4개 · 필수 2개 | cpca/report/CpcaReportRegist.jsp:L21-L53 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpca/report/CpcaReportRegist.jsp:L14 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpca/report/CpcaReportRegist.jsp:L47 |
| 버튼 영역 | 검색, 목록, 임시저장, 결재요청, 삭제, 추가, 전체삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/report/CpcaReportRegist.jsp:L30-L118 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | upperRetiemCn | 출력(그리드) | - | - | - | ${slist[].upperRetiemCn} | - | 목록 표 #2 L71 |
| 2 | 항목내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L71 |
| 3 | 결과 | retiemId | 출력(그리드) | - | - | - | ${slist[].retiemId} | - | 목록 표 #2 L71 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L71 |
| 5 | 계획정보 | planSj | 표시(조회) | - | - | - | ${cpcaReportVO.planSj} | - | 출력 · 표 #1 L21 |
| 6 | 보고서 제목 | reportSj | 텍스트 | Y | - | 최대 500 byte | ${cpcaReportVO.reportSj} | - | 입력 · 표 #1 L21 |
| 7 | 내용 | reportCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpcaReportVO.reportCn} | - | 입력 · 표 #1 L21 |
| 8 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L21 |
| 9 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcaReportVO.sttusCdId} | - | 화면 간 전달 값 · L10 |
| 10 | planId | planId | hidden | - | - | - | ${cpcaReportVO.planId} | - | 화면 간 전달 값 · L11 |
| 11 | retiemIdArr | retiemIdArr | hidden | - | - | - | ${cpcaReportVO.retiemIdArr} | - | 화면 간 전달 값 · L92 |
| 12 | resultRmArr | resultRmArr | hidden | - | - | - | ${cpcaReportVO.resultRmArr} | - | 화면 간 전달 값 · L93 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpca/plan/popup/list.do / fn_planPopup | 화면 내 처리 | cpca/report/CpcaReportRegist.jsp:L30, cpca/report/CpcaReportRegist.jsp:L155 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpca/report/list.do / goAction | 페이지 새로고침(목록 재조회) | cpca/report/CpcaReportRegist.jsp:L57 |
| 3 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpca/report/insert.do, /cpca/report/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/report/CpcaReportRegist.jsp:L58, cpca/report/CpcaReportRegist.jsp:L171 |
| 4 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpca/report/insert.do, /cpca/report/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/report/CpcaReportRegist.jsp:L59, cpca/report/CpcaReportRegist.jsp:L171 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/report/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/report/CpcaReportRegist.jsp:L60 |
| 6 | 추가 | click | 목록 조회 | 스크립트 처리(URL 참조) | /cpca/retiem/choise/list.do / fn_getRetiemChoise | 화면 내 처리 | cpca/report/CpcaReportRegist.jsp:L67, cpca/report/CpcaReportRegist.jsp:L130 |
| 7 | 전체삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveAllRow() | 화면 내 처리 | cpca/report/CpcaReportRegist.jsp:L68 |
| 8 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpca/report/CpcaReportRegist.jsp:L118 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcaReportVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty cpcaReportVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L60 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:forEach> | <c:forEach items="${slist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L87 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L28 |
| <form:form> | <form:form commandName="cpcaReportVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 4건 (sttusCdId, planId, retiemIdArr, resultRmArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L14 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L47 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcaReportVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpcaReportVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L57 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L47 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L174 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L60 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L132 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L125 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L68 |

화면 스크립트 함수: `fn_getRetiemChoise()` L130, `fn_setRetiemChoise()` L136, `fn_planPopup()` L155, `fn_setPlanInfo()` L160, `fn_planCancl()` L165, `fn_save()` L171

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaPlanPopupList (/cpca/plan/popup/list.do) | 팝업 | sttusCdId, planId, retiemIdArr, resultRmArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpcaReportList (/cpca/report/list.do) | 이동 | sttusCdId, planId, retiemIdArr, resultRmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpca/report/insert.do) | 처리 | sttusCdId, planId, retiemIdArr, resultRmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpca/report/update.do) | 처리 | sttusCdId, planId, retiemIdArr, resultRmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpca/report/delete.do) | 처리 | sttusCdId, planId, retiemIdArr, resultRmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CpcaRetiemChoiseList (/cpca/retiem/choise/list.do) | 이동 | sttusCdId, planId, retiemIdArr, resultRmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_02-001 | FN | '표 #2' 목록에 구분, 항목내용, 결과, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010204_02-002 | FN | 계획정보, 보고서 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획정보, 보고서 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_02-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/plan/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_02-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/report/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_02-005 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/report/insert.do, /cpca/report/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_02-006 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/report/insert.do, /cpca/report/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010204_02-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/report/delete.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_010204_02-008 | FN | [추가] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/choise/list.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_010204_02-009 | FN | [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-7 |
| REQ-FN-CPW_010204_02-010 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-8 |
| REQ-UI-CPW_010204_02-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010204_02-012 | DT | 화면에서 사용하는 서버 요청 10건(/cpca/report/regist.do, /cpca/report/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010204_02-013 | BR | 필수 항목(보고서 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010204_02-014 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 목록, 임시저장, 결재요청, 삭제, 추가, 전체삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010204_02-015 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPW_010204_02-016 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPW_010204_03] 자율점검 결과보고 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_03 / 자율점검 결과보고 상세 |
| JSP 경로 | /WEB-INF/jsp/cpca/report/CpcaReportView.jsp (95 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpcaReportController.view → /cpca/report/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cpca/report/CpcaReportView.jsp:L52-L76 |
| 입력/표시 영역 — 표 #1 | 계획정보, 보고서 제목, 내용, 파일첨부 | 항목 4개 | cpca/report/CpcaReportView.jsp:L12-L37 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpca/report/CpcaReportView.jsp:L7 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpca/report/CpcaReportView.jsp:L32 |
| 버튼 영역 | 계획보기, 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/report/CpcaReportView.jsp:L19-L45 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | upperRetiemCn | 출력(그리드) | - | - | - | ${slist[].upperRetiemCn} | - | 목록 표 #2 L52 |
| 2 | 항목명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L52 |
| 3 | 결과 | resultCn | 출력(그리드) | - | - | - | ${slist[].resultCn} | - | 목록 표 #2 L52 |
| 4 | 계획정보 | planSj | 표시(조회) | - | - | - | ${cpcaReportVO.planSj} | - | 출력 · 표 #1 L12 |
| 5 | 보고서 제목 | reportSj | 표시(조회) | - | - | 최대 500 byte | ${cpcaReportVO.reportSj} | - | 출력 · 표 #1 L12 |
| 6 | 내용 | reportCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpcaReportVO.reportCn} | - | 출력 · 표 #1 L12 |
| 7 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L12 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 계획보기 | click | 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cpca/plan/popup/view.do / fn_planViewPopup | 화면 내 처리 | cpca/report/CpcaReportView.jsp:L19, cpca/report/CpcaReportView.jsp:L88 |
| 2 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpca/report/search.do / goSrchList | 화면 내 처리 | cpca/report/CpcaReportView.jsp:L41 |
| 3 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/report/regist.do / goAction | 페이지 이동(새로고침) | cpca/report/CpcaReportView.jsp:L42 |
| 4 | 수정 | click | 수정 화면 | form submit(POST) | /cpca/report/modify.do / goAction | 페이지 이동(새로고침) | cpca/report/CpcaReportView.jsp:L44 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/report/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/report/CpcaReportView.jsp:L45 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcaReportVO.calBtn}"> | 조건부 표시 — cpcaReportVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L43 |
| JSTL <c:forEach> | <c:forEach items="${slist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L66 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L18 |
| <form:form> | <form:form commandName="cpcaReportVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L7 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L32 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L42 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L45 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L91 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L83 |

화면 스크립트 함수: `fn_planViewPopup()` L88

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaPlanPopupView (/cpca/plan/popup/view.do) | 팝업 | form 값 | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpcaReportList (/cpca/report/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaReportRegist (/cpca/report/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaReportRegist (/cpca/report/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpca/report/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_03-001 | FN | '표 #2' 목록에 구분, 항목명, 결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010204_03-002 | FN | 계획정보, 보고서 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_03-003 | FN | [계획보기] 기능을 제공해야 한다 — 팝업 상세 조회 (/cpca/plan/popup/view.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/report/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/report/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/report/modify.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010204_03-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/report/delete.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_010204_03-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010204_03-009 | DT | 화면에서 사용하는 서버 요청 8건(/cpca/report/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpca/report/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [계획보기, 목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010204_03-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPW_010204_03-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPW_010204_04] 자율점검 결과보고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_04 / 자율점검 결과보고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpca/plan/CpcaPlanList.jsp (115 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcaPlanController.list → /cpca/plan/list.do; CpcaPlanController.list → /cpca/plan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대상업무, 점검년월, ~, 상태, 대상유형, 검색구분, 검색어, 조회 버튼 | 검색 조건 7개 · 조회 시 goAction/ajax 호출 | cpca/plan/CpcaPlanList.jsp:L8-L51 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(9개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cpca/plan/CpcaPlanList.jsp:L59-L103 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/plan/CpcaPlanList.jsp:L104 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/plan/CpcaPlanList.jsp:L45-L54 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상업무 | srchJobTypeCdId | 선택(콤보) | N | - | - | ${cpcaPlanVO.srchJobTypeCdId} | 공통코드 CPW_201(자율점검 업무구분) | 검색 조건 · L12 |
| 2 | 점검년월 | srchPlanBgnYm | 텍스트 | N | - | - | ${cpcaPlanVO.srchPlanBgnYm} | - | 검색 조건 · L17 |
| 3 | ~ | srchPlanEndYm | 텍스트 | N | - | - | ${cpcaPlanVO.srchPlanEndYm} | - | 검색 조건 · L19 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcaPlanVO.srchSttusCdId} | 공통코드 CPW_202(자율점검 계획상태) | 검색 조건 · L24 |
| 5 | 대상유형 | srchTargetTyCdId | 선택(콤보) | N | 전체 | - | ${cpcaPlanVO.srchTargetTyCdId} | 공통코드 CPW_030(대상부서유형) | 검색 조건 · L29 |
| 6 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cpcaPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L35 |
| 7 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaPlanVO.srchWrd} | - | 검색 조건 · L41 |
| 8 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${list[].jobTypeCdNm} | - | 목록 표 #1 L59 · 정렬키 JOB_TYPE_CD_ID |
| 9 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L59 · 정렬키 PLAN_YM |
| 10 | 제출기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L59 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 11 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L59 · 정렬키 PLAN_SJ |
| 12 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${list[].targetTyCdNm} | - | 목록 표 #1 L59 · 정렬키 TARGET_TY_CD_NM_SUM |
| 13 | 대상부서 | deptNm | 출력(그리드) | - | - | - | ${list[].deptNm} | - | 목록 표 #1 L59 · 정렬키 DEPT_NM_SUM |
| 14 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L59 · 정렬키 STTUS_CD_ID |
| 15 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L59 · 정렬키 UPD_USER_NM |
| 16 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L59 · 정렬키 UPD_DT |
| 17 | planId | planId | hidden | - | - | - | ${cpcaPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpca/plan/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/plan/CpcaPlanList.jsp:L45 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/plan/regist.do / goAction | 페이지 이동(새로고침) | cpca/plan/CpcaPlanList.jsp:L54 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpca/plan/view.do / fn_view | 페이지 이동(새로고침) | cpca/plan/CpcaPlanList.jsp:L59 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.targetCnt - 1 > 0}"> | 조건부 표시 — r.targetCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L95 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L96 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L89 |
| <spring:message> | 다국어 메시지 키 22건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcaPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchJobTypeCdId" queryKey="selectCodeList" paramVal="CPW_201"> | 공통코드 CPW_201(자율점검 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_201" /> + /api/codes/CPW_201 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_202"> | 공통코드 CPW_202(자율점검 계획상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_202" /> + /api/codes/CPW_202 | L24 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTargetTyCdId" queryKey="selectCodeList" paramVal="CPW_030"> | 공통코드 CPW_030(대상부서유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_030" /> + /api/codes/CPW_030 | L29 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L104 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L45 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L104 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L77 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L17 |

화면 스크립트 함수: `fn_view()` L110

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaPlanRegist (/cpca/plan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaPlanView (/cpca/plan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_04-001 | FN | 검색 조건(대상업무, 점검년월, ~, 상태, 대상유형, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010204_04-002 | FN | '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 제출기간, 제목, 대상유형, 대상부서, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 대상업무, 점검년월, 제출기간, 제목, 대상유형, 대상부서, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_04-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_04-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010204_04-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010204_04-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpca/plan/list.do, /cpca/plan/search.do, /cpca/plan/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_04-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPW_010204_05] 자율점검 결과보고 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_05 / 자율점검 결과보고 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpca/plan/CpcaPlanPopupList.jsp (94 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcaPlanController.popupList → /cpca/plan/popup/list.do; CpcaPlanController.popupList → /cpca/plan/popup/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대상업무, 점검년월, 대상유형, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpca/plan/CpcaPlanPopupList.jsp:L8-L40 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}', '<c:out value=; | cpca/plan/CpcaPlanPopupList.jsp:L41-L78 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/plan/CpcaPlanPopupList.jsp:L79 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/plan/CpcaPlanPopupList.jsp:L34 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상업무 | srchJobTypeCdId | 선택(콤보) | N | - | - | ${cpcaPlanVO.srchJobTypeCdId} | 공통코드 CPW_201(자율점검 업무구분) | 검색 조건 · L11 |
| 2 | 점검년월 | srchPlanYm | 텍스트 | N | - | - | ${cpcaPlanVO.srchPlanYm} | - | 검색 조건 · L16 |
| 3 | 대상유형 | srchTargetTyCdId | 선택(콤보) | N | 전체 | - | ${cpcaPlanVO.srchTargetTyCdId} | 공통코드 CPW_030(대상부서유형) | 검색 조건 · L21 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cpcaPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaPlanVO.srchWrd} | - | 검색 조건 · L31 |
| 6 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${list[].jobTypeCdNm} | - | 목록 표 #1 L41 |
| 7 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L41 |
| 8 | 제출기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L41 |
| 9 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L41 |
| 10 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${list[].targetTyCdNm} | - | 목록 표 #1 L41 |
| 11 | 대상부서 | deptNm | 출력(그리드) | - | - | - | ${list[].deptNm} | - | 목록 표 #1 L41 |
| 12 | 결과보고여부 | reportAt | 출력(그리드) | - | - | - | ${list[].reportAt} | - | 목록 표 #1 L41 |
| 13 | planId | planId | hidden | - | - | - | ${cpcaPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cpca/plan/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/plan/CpcaPlanPopupList.jsp:L34 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('${r.planId}', '<c:out value=; | 화면 내 처리 | cpca/plan/CpcaPlanPopupList.jsp:L41 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.targetCnt - 1 > 0}"> | 조건부 표시 — r.targetCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L72 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L73 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L66 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpcaPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchJobTypeCdId" queryKey="selectCodeList" paramVal="CPW_201"> | 공통코드 CPW_201(자율점검 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_201" /> + /api/codes/CPW_201 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTargetTyCdId" queryKey="selectCodeList" paramVal="CPW_030"> | 공통코드 CPW_030(대상부서유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_030" /> + /api/codes/CPW_030 | L21 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L79 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L34 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L79 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L87 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L16 |

화면 스크립트 함수: `fn_view()` L85

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setPlanInfo | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_05-001 | FN | 검색 조건(대상업무, 점검년월, 대상유형, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010204_05-002 | FN | '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 제출기간, 제목, 대상유형, 대상부서, 결과보고여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_05-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/plan/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_05-004 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010204_05-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010204_05-006 | DT | 화면에서 사용하는 서버 요청 3건(/cpca/plan/popup/list.do, /cpca/plan/popup/search.do, /goPagination.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_05-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.6 [CPW_010204_06] 자율점검 결과보고 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_06 / 자율점검 결과보고 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpca/plan/CpcaPlanPopupView.jsp (12 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp |
| 진입 경로 | CpcaPlanController.popupView → /cpca/plan/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

_해당 없음_

**③ 입력 항목 / 출력 항목**

_해당 없음_

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <form:form> | <form:form commandName="cpcaPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpcaPlanView)) | <IncCpcaPlanView /> | L8 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-UI-CPW_010204_06-001 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010204_06-002 | DT | 화면에서 사용하는 서버 요청 1건(/cpca/plan/popup/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.7 [CPW_010204_07] 자율점검 결과보고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_07 / 자율점검 결과보고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpca/plan/CpcaPlanRegist.jsp (504 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpcaPlanController.regist → /cpca/plan/regist.do; CpcaPlanController.modify → /cpca/plan/modify.do |
| 호출 파라미터 | planId, sttusCdId, deptIdArr |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpca/plan/CpcaPlanRegist.jsp:L14-L85 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cpca/plan/CpcaPlanRegist.jsp:L128-L159 |
| 목록 영역 — 표 #3 | 그리드(8개 컬럼) | - | cpca/plan/CpcaPlanRegist.jsp:L165-L202 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpca/plan/CpcaPlanRegist.jsp:L99 |
| 버튼 영역 | 전체선택, 전체해제, 추가, 목록, 임시저장, 확정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/plan/CpcaPlanRegist.jsp:L46-L220 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${dlist[].targetTyCdNm} | - | 목록 표 #1 L14 |
| 2 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${dlist[].deptNm} | - | 목록 표 #1 L14 |
| 3 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L14 |
| 4 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${clist[].jobTypeCdNm} | - | 목록 표 #2 L128 |
| 5 | 대분류 | bestUpperChkiemCn | 출력(그리드) | - | - | - | ${clist[].bestUpperChkiemCn} | - | 목록 표 #2 L128 |
| 6 | 중분류 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #2 L128 |
| 7 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L128 |
| 8 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${clist[].targetTyCdNm} | - | 목록 표 #2 L128 |
| 9 | 대상부서 | deptNm | 출력(그리드) | - | - | - | ${clist[].deptNm} | - | 목록 표 #2 L128 |
| 10 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${rlist[].jobTypeCdNm} | - | 목록 표 #3 L165 |
| 11 | 대분류 | bestUpperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].bestUpperRptiemCn} | - | 목록 표 #3 L165 |
| 12 | 중분류 | upperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].upperRptiemCn} | - | 목록 표 #3 L165 |
| 13 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L165 |
| 14 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${rlist[].targetTyCdNm} | - | 목록 표 #3 L165 |
| 15 | 대상부서 | deptNm | 출력(그리드) | - | - | - | ${rlist[].deptNm} | - | 목록 표 #3 L165 |
| 16 | 항목명 | detailNm | 출력(그리드) | - | - | - | ${rlist[].detailNm} | - | 목록 표 #3 L165 |
| 17 | 유형 | dltyCdNm | 출력(그리드) | - | - | - | ${rlist[].dltyCdNm} | - | 목록 표 #3 L165 |
| 18 | planId | planId | hidden | - | - | - | ${cpcaPlanVO.planId} | - | 화면 간 전달 값 · L10 |
| 19 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcaPlanVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 20 | deptIdArr | deptIdArr | hidden | - | - | - | ${cpcaPlanVO.deptIdArr} | - | 화면 간 전달 값 · L77 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 전체선택 | click | 비동기 목록 조회 | Ajax POST(동기, JSON) | /cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do / selectTarget | 응답(JSON) 처리 후 화면 갱신 | cpca/plan/CpcaPlanRegist.jsp:L46, cpca/plan/CpcaPlanRegist.jsp:L301 |
| 2 | 전체해제 | click | 비동기 목록 조회 | Ajax POST(동기, JSON) | /cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do / selectTarget | 응답(JSON) 처리 후 화면 갱신 | cpca/plan/CpcaPlanRegist.jsp:L47, cpca/plan/CpcaPlanRegist.jsp:L301 |
| 3 | 추가 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpca/targetdept/popup/list.do / fn_targetDeptPopup | 화면 내 처리 | cpca/plan/CpcaPlanRegist.jsp:L56, cpca/plan/CpcaPlanRegist.jsp:L409 |
| 4 | 목록 | click | 목록 조회 | form submit(POST) | /cpca/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cpca/plan/CpcaPlanRegist.jsp:L109 |
| 5 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpca/plan/insert.do, /cpca/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/plan/CpcaPlanRegist.jsp:L110, cpca/plan/CpcaPlanRegist.jsp:L451 |
| 6 | 확정 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpca/plan/insert.do, /cpca/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/plan/CpcaPlanRegist.jsp:L111, cpca/plan/CpcaPlanRegist.jsp:L451 |
| 7 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/plan/CpcaPlanRegist.jsp:L112 |
| 8 | 삭제 | click | 비동기 목록 조회 | Ajax POST(동기, JSON) | /cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do / selectTarget | 응답(JSON) 처리 후 화면 갱신 | cpca/plan/CpcaPlanRegist.jsp:L220, cpca/plan/CpcaPlanRegist.jsp:L301 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcaPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty cpcaPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L112 |
| JSTL <c:if> | <c:if test="${r.targetCnt - 1 > 0}"> | 조건부 표시 — r.targetCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L154 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L155 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L31 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ cpcaPlanVO.planYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L32 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L72 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L148 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L189 |
| <spring:message> | 다국어 메시지 키 48건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="cpcaPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 3건 (planId, sttusCdId, deptIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobTypeCdId" queryKey="selectCodeList" paramVal="CPW_201"> | 공통코드 CPW_201(자율점검 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_201" /> + /api/codes/CPW_201 | L25 |
| 커스텀 태그 <ct:comm> | <ct:comm id="targetTyCdIdArr" queryKey="selectCodeList" paramVal="CPW_030"> | 공통코드 CPW_030(대상부서유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_030" /> + /api/codes/CPW_030 | L49 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L99 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcaPlanVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpcaPlanVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L109 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L341 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L99 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L457 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L112 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L419 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L33 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L253 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L345 |
| 탭 전환 | 인라인 <script> 함수 | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L119 |

화면 스크립트 함수: `ctbRowspan()` L263, `rtbRowspan()` L270, `fn_allTargetSelect()` L281, `fn_allTargetCancle()` L291, `selectTarget()` L301, `fn_targetDeptPopup()` L409, `fn_setTargetDept()` L423, `getRemoveDept()` L441, `fn_save()` L451

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 목록 조회 (/cpca/rptiem/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CpcaTargetDeptPopupList (/cpca/targetdept/popup/list.do) | 팝업 | planId, sttusCdId, deptIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpcaPlanList (/cpca/plan/list.do) | 이동 | planId, sttusCdId, deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpca/plan/insert.do) | 처리 | planId, sttusCdId, deptIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpca/plan/update.do) | 처리 | planId, sttusCdId, deptIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpca/plan/delete.do) | 처리 | planId, sttusCdId, deptIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_07-001 | FN | '표 #1' 목록에 대상유형, 부서명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_07-002 | FN | '표 #2' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010204_07-003 | FN | '표 #3' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서, 항목명, 유형 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_010204_07-004 | FN | [전체선택] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_07-005 | FN | [전체해제] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_07-006 | FN | [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/targetdept/popup/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_07-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/plan/list.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010204_07-008 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/plan/insert.do, /cpca/plan/update.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_010204_07-009 | FN | [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/plan/insert.do, /cpca/plan/update.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_010204_07-010 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/plan/delete.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPW_010204_07-011 | FN | [삭제] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do). | 유지 | 상 | ④-8 |
| REQ-UI-CPW_010204_07-012 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010204_07-013 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010204_07-014 | DT | 화면에서 사용하는 서버 요청 10건(/cpca/plan/regist.do, /cpca/plan/modify.do, /file/fileUpload.do, /cpca/plan/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_07-015 | SC | 버튼유형(COM_020) 권한에 따라 [전체선택, 전체해제, 추가, 목록, 임시저장, 확정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010204_07-016 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.8 [CPW_010204_08] 자율점검 결과보고 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_08 / 자율점검 결과보고 상세 |
| JSP 경로 | /WEB-INF/jsp/cpca/plan/CpcaPlanView.jsp (198 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpcaPlanController.view → /cpca/plan/view.do |
| 호출 파라미터 | deptIdArr |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(2개 컬럼) | - | cpca/plan/CpcaPlanView.jsp:L7-L53 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cpca/plan/CpcaPlanView.jsp:L97-L128 |
| 목록 영역 — 표 #3 | 그리드(8개 컬럼) | - | cpca/plan/CpcaPlanView.jsp:L134-L171 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpca/plan/CpcaPlanView.jsp:L67 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/plan/CpcaPlanView.jsp:L76-L80 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${dlist[].targetTyCdNm} | - | 목록 표 #1 L7 |
| 2 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${dlist[].deptNm} | - | 목록 표 #1 L7 |
| 3 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${clist[].jobTypeCdNm} | - | 목록 표 #2 L97 |
| 4 | 대분류 | bestUpperChkiemCn | 출력(그리드) | - | - | - | ${clist[].bestUpperChkiemCn} | - | 목록 표 #2 L97 |
| 5 | 중분류 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #2 L97 |
| 6 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L97 |
| 7 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${clist[].targetTyCdNm} | - | 목록 표 #2 L97 |
| 8 | 대상부서 | deptNm | 출력(그리드) | - | - | - | ${clist[].deptNm} | - | 목록 표 #2 L97 |
| 9 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${rlist[].jobTypeCdNm} | - | 목록 표 #3 L134 |
| 10 | 대분류 | bestUpperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].bestUpperRptiemCn} | - | 목록 표 #3 L134 |
| 11 | 중분류 | upperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].upperRptiemCn} | - | 목록 표 #3 L134 |
| 12 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L134 |
| 13 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${rlist[].targetTyCdNm} | - | 목록 표 #3 L134 |
| 14 | 대상부서 | deptNm | 출력(그리드) | - | - | - | ${rlist[].deptNm} | - | 목록 표 #3 L134 |
| 15 | 항목명 | detailNm | 출력(그리드) | - | - | - | ${rlist[].detailNm} | - | 목록 표 #3 L134 |
| 16 | 유형 | dltyCdNm | 출력(그리드) | - | - | - | ${rlist[].dltyCdNm} | - | 목록 표 #3 L134 |
| 17 | deptIdArr | deptIdArr | hidden | - | - | - | ${cpcaPlanVO.deptIdArr} | - | 화면 간 전달 값 · L48 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpca/plan/search.do / goSrchList | 화면 내 처리 | cpca/plan/CpcaPlanView.jsp:L76 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/plan/regist.do / goAction | 페이지 이동(새로고침) | cpca/plan/CpcaPlanView.jsp:L77 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpca/plan/modify.do / goAction | 페이지 이동(새로고침) | cpca/plan/CpcaPlanView.jsp:L79 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/plan/CpcaPlanView.jsp:L80 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcaPlanVO.calBtn}"> | 조건부 표시 — cpcaPlanVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L78 |
| JSTL <c:if> | <c:if test="${r.targetCnt - 1 > 0}"> | 조건부 표시 — r.targetCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L123 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L124 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L43 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L117 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L158 |
| <spring:message> | 다국어 메시지 키 34건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpcaPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (deptIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L48 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L67 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L77 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L80 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L182 |
| 탭 전환 | 인라인 <script> 함수 | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L88 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaPlanList (/cpca/plan/search.do) | 이동 | deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaPlanRegist (/cpca/plan/regist.do) | 이동 | deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaPlanRegist (/cpca/plan/modify.do) | 이동 | deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpca/plan/delete.do) | 처리 | deptIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_08-001 | FN | '표 #1' 목록에 대상유형, 부서명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_08-002 | FN | '표 #2' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010204_08-003 | FN | '표 #3' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서, 항목명, 유형 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_010204_08-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_08-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_08-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/plan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_08-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_010204_08-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010204_08-009 | DT | 화면에서 사용하는 서버 요청 6건(/cpca/plan/view.do, /file/fileList.do, /cpca/plan/search.do, /cpca/plan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_08-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010204_08-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.9 [CPW_010204_09] 자율점검 결과보고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_09 / 자율점검 결과보고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemChoiseList.jsp (260 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcaRetiemController.choiseList → /cpca/retiem/choise/list.do |
| 호출 파라미터 | ajaxPageUnit, srchUseAt, upperRetiemId, upperRetiemCn, retiemId, retiemCn |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cpca/retiem/CpcaRetiemChoiseList.jsp:L9-L29 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(2개 컬럼), 페이징 | 행 클릭: fn_checkRow(this); | cpca/retiem/CpcaRetiemChoiseList.jsp:L30-L58 |
| 목록 영역 — 표 #2 | 그리드(3개 컬럼), 페이징 | - | cpca/retiem/CpcaRetiemChoiseList.jsp:L66-L82 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/retiem/CpcaRetiemChoiseList.jsp:L59 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/retiem/CpcaRetiemChoiseList.jsp:L19-L114 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 항목내용 | - | ${cpcaRetiemVO.srchTy} | 고정 옵션 | 검색 조건 · L12 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaRetiemVO.srchWrd} | - | 검색 조건 · L17 |
| 3 | 구분 | upperRetiemCn | 출력(그리드) | - | - | - | ${list[].upperRetiemCn} | - | 목록 표 #1 L30 |
| 4 | 항목내용 | retiemCn | 출력(그리드) | - | - | - | ${list[].retiemCn} | - | 목록 표 #1 L30 |
| 5 | 구분 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L66 |
| 6 | 항목내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L66 |
| 7 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L66 |
| 8 | ajaxPageUnit | ajaxPageUnit | hidden | - | - | - | ${cpcaRetiemVO.ajaxPageUnit} | - | 화면 간 전달 값 · L6 |
| 9 | srchUseAt | srchUseAt | hidden | - | - | - | ${cpcaRetiemVO.srchUseAt} | - | 화면 간 전달 값 · L7 |
| 10 | upperRetiemId | upperRetiemId | hidden | - | - | - | ${cpcaRetiemVO.upperRetiemId} | - | 화면 간 전달 값 · L49 |
| 11 | upperRetiemCn | upperRetiemCn | hidden | - | - | - | ${cpcaRetiemVO.upperRetiemCn} | - | 화면 간 전달 값 · L50 |
| 12 | retiemId | retiemId | hidden | - | - | - | ${cpcaRetiemVO.retiemId} | - | 화면 간 전달 값 · L51 |
| 13 | retiemCn | retiemCn | hidden | - | - | - | ${cpcaRetiemVO.retiemCn} | - | 화면 간 전달 값 · L52 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpca/retiem/ajaxList.do / fn_selected | 응답(JSON) 처리 후 화면 갱신 | cpca/retiem/CpcaRetiemChoiseList.jsp:L19, cpca/retiem/CpcaRetiemChoiseList.jsp:L143 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cpca/retiem/CpcaRetiemChoiseList.jsp:L26, cpca/retiem/CpcaRetiemChoiseList.jsp:L231 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_choiseRemoveRow() | 화면 내 처리 | cpca/retiem/CpcaRetiemChoiseList.jsp:L114, cpca/retiem/CpcaRetiemChoiseList.jsp:L209 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cpca/retiem/CpcaRetiemChoiseList.jsp:L30 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L45 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcaRetiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 6건 (ajaxPageUnit, srchUseAt, upperRetiemId, upperRetiemCn, retiemId, retiemCn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L59 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L145 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L59 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L234 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L247 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L124 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L162 |

화면 스크립트 함수: `fn_search()` L137, `fn_selected()` L143, `fn_createRow()` L157, `fn_checkRow()` L186, `fn_choiseRemoveRow()` L209, `fn_changeClass()` L219, `fn_choice()` L231

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cpca/retiem/ajaxList.do) | 호출 | ajaxPageUnit, srchUseAt, upperRetiemId, upperRetiemCn, retiemId, retiemCn | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_09-001 | FN | 검색 조건(검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010204_09-002 | FN | '검색 결과 총 n 건' 목록에 구분, 항목내용 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_09-003 | FN | '표 #2' 목록에 구분, 항목내용, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010204_09-004 | FN | [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/retiem/ajaxList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_09-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_010204_09-006 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-CPW_010204_09-007 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPW_010204_09-008 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_010204_09-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010204_09-010 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010204_09-011 | DT | 화면에서 사용하는 서버 요청 3건(/cpca/retiem/choise/list.do, /goPagination.do, /cpca/retiem/ajaxList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_09-012 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.10 [CPW_010204_10] 자율점검 결과보고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_10 / 자율점검 결과보고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemList.jsp (88 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcaRetiemController.list → /cpca/retiem/list.do; CpcaRetiemController.list → /cpca/retiem/search.do |
| 호출 파라미터 | retiemId |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpca/retiem/CpcaRetiemList.jsp:L8-L33 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(3개 컬럼), 페이징 | 행 클릭: fn_view('${r.retiemId}'); | cpca/retiem/CpcaRetiemList.jsp:L42-L68 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/retiem/CpcaRetiemList.jsp:L69 |
| 버튼 영역 | 검색, 구분관리, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/retiem/CpcaRetiemList.jsp:L28-L38 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색 | srchUseAt | 선택(콤보) | N | 전체 | - | ${cpcaRetiemVO.srchUseAt} | 고정 옵션 | 검색 조건 · L11 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 항목내용 | - | ${cpcaRetiemVO.srchTy} | 고정 옵션 | 검색 조건 · L19 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaRetiemVO.srchWrd} | - | 검색 조건 · L25 |
| 4 | 구분 | upperRetiemCn | 출력(그리드) | - | - | - | ${list[].upperRetiemCn} | - | 목록 표 #1 L42 |
| 5 | 항목내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L42 |
| 6 | 사용여부 | useAtNm | 출력(그리드) | - | - | - | ${list[].useAtNm} | - | 목록 표 #1 L42 |
| 7 | retiemId | retiemId | hidden | - | - | - | ${cpcaRetiemVO.retiemId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpca/retiem/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/retiem/CpcaRetiemList.jsp:L28 |
| 2 | 구분관리 | click | 결과보고서항목 관리화면 | 스크립트 처리(URL 참조) | /cpca/retiem/mngRegist.do / fn_itemMng | 화면 내 처리 | cpca/retiem/CpcaRetiemList.jsp:L36, cpca/retiem/CpcaRetiemList.jsp:L79 |
| 3 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/retiem/regist.do / goAction | 페이지 이동(새로고침) | cpca/retiem/CpcaRetiemList.jsp:L37 |
| 4 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpca/retiem/exceldown.do / goAction | 엑셀 파일 다운로드 | cpca/retiem/CpcaRetiemList.jsp:L38 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpca/retiem/view.do / fn_view | 페이지 이동(새로고침) | cpca/retiem/CpcaRetiemList.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L60 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpcaRetiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (retiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L69 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L28 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L69 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L81 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L75 |

화면 스크립트 함수: `fn_itemMng()` L79, `fn_view()` L84

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaRetiemMngRegist (/cpca/retiem/mngRegist.do) | 이동 | retiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaRetiemRegist (/cpca/retiem/regist.do) | 이동 | retiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpca/retiem/exceldown.do) | 호출 | retiemId | 파일 다운로드 | React: Blob 다운로드 |
| CpcaRetiemView (/cpca/retiem/view.do) | 이동 | retiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_10-001 | FN | 검색 조건(검색, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010204_10-002 | FN | '검색 결과 총 n 건' 목록에 구분, 항목내용, 사용여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_10-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_10-004 | FN | [구분관리] 기능을 제공해야 한다 — 결과보고서항목 관리화면 (/cpca/retiem/mngRegist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_10-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/retiem/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_10-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpca/retiem/exceldown.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010204_10-007 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-CPW_010204_10-008 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010204_10-009 | DT | 화면에서 사용하는 서버 요청 7건(/cpca/retiem/list.do, /cpca/retiem/search.do, /cpca/retiem/regist.do, /cpca/retiem/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_10-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 구분관리, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010204_10-011 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.11 [CPW_010204_11] 자율점검 결과보고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_11 / 자율점검 결과보고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemMngRegist.jsp (152 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpcaRetiemController.mngRegist → /cpca/retiem/mngRegist.do |
| 호출 파라미터 | editTy, retiemLevel, retiemId |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cpca/retiem/CpcaRetiemMngRegist.jsp:L12-L53 |
| 버튼 영역 | 추가, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/retiem/CpcaRetiemMngRegist.jsp:L7-L78 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분명 | retiemLevel | 출력(그리드) | - | - | - | ${list[].retiemLevel} | - | 목록 표 #1 L12 |
| 2 | 정렬번호 | sortSn | 출력(그리드) | - | - | - | ${list[].sortSn} | - | 목록 표 #1 L12 |
| 3 | 사용여부 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L12 |
| 4 | 삭제 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L12 |
| 5 | editTy | editTy | hidden | - | - | - | ${cpcaRetiemVO.editTy} | - | 화면 간 전달 값 · L31 |
| 6 | retiemLevel | retiemLevel | hidden | - | - | - | ${cpcaRetiemVO.retiemLevel} | - | 화면 간 전달 값 · L32 |
| 7 | retiemId | retiemId | hidden | - | - | - | ${cpcaRetiemVO.retiemId} | - | 화면 간 전달 값 · L33 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addRow() | 화면 내 처리 | cpca/retiem/CpcaRetiemMngRegist.jsp:L7, cpca/retiem/CpcaRetiemMngRegist.jsp:L86 |
| 2 | 저장 | click | 결과보고서항목 관리처리, 목록 조회 | Ajax form submit(동기, JSON) | /cpca/retiem/ajaxSaveList.do, /cpca/retiem/list.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cpca/retiem/CpcaRetiemMngRegist.jsp:L8, cpca/retiem/CpcaRetiemMngRegist.jsp:L110 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_delRow() | 화면 내 처리 | cpca/retiem/CpcaRetiemMngRegist.jsp:L78, cpca/retiem/CpcaRetiemMngRegist.jsp:L97 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.lowerCnt > 0}"> | 조건부 표시 — r.lowerCnt > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L41 |
| JSTL <c:if> | <c:if test="${r.useAt == 'N'}"> | 조건부 표시 — r.useAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${r.lowerCnt < 1}"> | 조건부 표시 — r.lowerCnt < 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L46 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L28 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L7 |
| <form:form> | <form:form commandName="cpcaRetiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (editTy, retiemLevel, retiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L31 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L147 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L145 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L99 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L147 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L87 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L37 |

화면 스크립트 함수: `fn_addRow()` L86, `fn_delRow()` L97, `fn_save()` L110

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 결과보고서항목 관리처리 (/cpca/retiem/ajaxSaveList.do) | 호출 | editTy, retiemLevel, retiemId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CpcaRetiemList (/cpca/retiem/list.do) | 부모창 이동 | editTy, retiemLevel, retiemId | 부모창 form submit 후 닫기 | React: onClose 콜백에서 목록 재조회 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_11-001 | FN | '표 #1' 목록에 구분명, 정렬번호, 사용여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_11-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_010204_11-003 | FN | [저장] 기능을 제공해야 한다 — 결과보고서항목 관리처리, 목록 조회 (/cpca/retiem/ajaxSaveList.do, /cpca/retiem/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_11-004 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-UI-CPW_010204_11-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010204_11-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010204_11-007 | DT | 화면에서 사용하는 서버 요청 3건(/cpca/retiem/mngRegist.do, /cpca/retiem/ajaxSaveList.do, /cpca/retiem/list.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_11-008 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.12 [CPW_010204_12] 자율점검 결과보고 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_12 / 자율점검 결과보고 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemPopupList.jsp (56 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcaRetiemController.popupList → /cpca/retiem/popup/list.do; CpcaRetiemController.popupList → /cpca/retiem/popup/search.do |
| 호출 파라미터 | srchTy |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 구분명, 조회 버튼 | 검색 조건 1개 · 조회 시 goAction/ajax 호출 | cpca/retiem/CpcaRetiemPopupList.jsp:L7-L17 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(2개 컬럼), 페이징 | 행 클릭: fn_choice('${r.retiemId}','<c:out value=; | cpca/retiem/CpcaRetiemPopupList.jsp:L18-L40 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/retiem/CpcaRetiemPopupList.jsp:L41 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/retiem/CpcaRetiemPopupList.jsp:L11 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분명 | srchWrd | 텍스트 | N | - | - | ${cpcaRetiemVO.srchWrd} | - | 검색 조건 · L9 |
| 2 | 구분명 | retiemCn | 출력(그리드) | - | - | - | ${list[].retiemCn} | - | 목록 표 #1 L18 |
| 3 | 정렬번호 | sortSn | 출력(그리드) | - | - | - | ${list[].sortSn} | - | 목록 표 #1 L18 |
| 4 | srchTy | srchTy | hidden | - | - | - | ${cpcaRetiemVO.srchTy} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cpca/retiem/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/retiem/CpcaRetiemPopupList.jsp:L11 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_choice('${r.retiemId}','<c:out value=; | 화면 내 처리 | cpca/retiem/CpcaRetiemPopupList.jsp:L18 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L33 |
| <spring:message> | 다국어 메시지 키 6건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cpcaRetiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (srchTy) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L41 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L11 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L41 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L50 |

화면 스크립트 함수: `fn_choice()` L48

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setRetiemPopup | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_12-001 | FN | 검색 조건(구분명)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010204_12-002 | FN | '검색 결과 총 n 건' 목록에 구분명, 정렬번호 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_12-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/retiem/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_12-004 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010204_12-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010204_12-006 | DT | 화면에서 사용하는 서버 요청 3건(/cpca/retiem/popup/list.do, /cpca/retiem/popup/search.do, /goPagination.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_12-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.13 [CPW_010204_13] 자율점검 결과보고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_13 / 자율점검 결과보고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemRegist.jsp (95 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpcaRetiemController.regist → /cpca/retiem/regist.do; CpcaRetiemController.modify → /cpca/retiem/modify.do |
| 호출 파라미터 | retiemLevel, retiemId, upperRetiemId |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 구분, 항목내용, 정렬번호, 사용여부 | 항목 4개 · 필수 4개 | cpca/retiem/CpcaRetiemRegist.jsp:L19-L51 |
| 버튼 영역 | 검색, 취소, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/retiem/CpcaRetiemRegist.jsp:L30-L57 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | upperRetiemCn | 표시(조회) | - | - | - | ${cpcaRetiemVO.upperRetiemCn} | - | 출력 · 표 #1 L19 |
| 2 | 항목내용 | retiemCn | 장문(textarea) | Y | - | 최대 4000 byte | ${cpcaRetiemVO.retiemCn} | - | 입력 · 표 #1 L19 |
| 3 | 정렬번호 | sortSn | 텍스트 | Y | - | - | ${cpcaRetiemVO.sortSn} | - | 입력 · 표 #1 L19 |
| 4 | 사용여부 | useAt | 라디오 | Y | - | - | ${cpcaRetiemVO.useAt} | - | 입력 · 표 #1 L19 |
| 5 | retiemLevel | retiemLevel | hidden | - | - | - | ${cpcaRetiemVO.retiemLevel} | - | 화면 간 전달 값 · L11 |
| 6 | retiemId | retiemId | hidden | - | - | - | ${cpcaRetiemVO.retiemId} | - | 화면 간 전달 값 · L15 |
| 7 | upperRetiemId | upperRetiemId | hidden | - | - | - | ${cpcaRetiemVO.upperRetiemId} | - | 화면 간 전달 값 · L16 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpca/retiem/popup/list.do / fn_retiemPopup | 화면 내 처리 | cpca/retiem/CpcaRetiemRegist.jsp:L30, cpca/retiem/CpcaRetiemRegist.jsp:L64 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setUpperCancl() | 화면 내 처리 | cpca/retiem/CpcaRetiemRegist.jsp:L31, cpca/retiem/CpcaRetiemRegist.jsp:L76 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpca/retiem/list.do / goAction | 페이지 새로고침(목록 재조회) | cpca/retiem/CpcaRetiemRegist.jsp:L55 |
| 4 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpca/retiem/insert.do, /cpca/retiem/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/retiem/CpcaRetiemRegist.jsp:L56, cpca/retiem/CpcaRetiemRegist.jsp:L82 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/retiem/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/retiem/CpcaRetiemRegist.jsp:L57 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcaRetiemVO.retiemId}"> | 데이터 존재 여부에 따른 표시 — empty cpcaRetiemVO.retiemId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L57 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:choose>/<c:when> | <c:when test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 삼항 연산자/switch 렌더링 | L11 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L28 |
| <form:form> | <form:form commandName="cpcaRetiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (retiemLevel, retiemId, upperRetiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcaRetiemVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpcaRetiemVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L55 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L83 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L57 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L66 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L41 |

화면 스크립트 함수: `fn_retiemPopup()` L64, `fn_setRetiemPopup()` L70, `fn_setUpperCancl()` L76, `fn_save()` L82

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaRetiemPopupList (/cpca/retiem/popup/list.do) | 팝업 | retiemLevel, retiemId, upperRetiemId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpcaRetiemList (/cpca/retiem/list.do) | 이동 | retiemLevel, retiemId, upperRetiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpca/retiem/insert.do) | 처리 | retiemLevel, retiemId, upperRetiemId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpca/retiem/update.do) | 처리 | retiemLevel, retiemId, upperRetiemId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpca/retiem/delete.do) | 처리 | retiemLevel, retiemId, upperRetiemId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_13-001 | FN | 구분, 항목내용, 정렬번호, 사용여부 항목을 입력·수정해야 한다 (필수: 구분, 항목내용, 정렬번호, 사용여부). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_13-002 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/retiem/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_13-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_010204_13-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_13-005 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/retiem/insert.do, /cpca/retiem/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010204_13-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/retiem/delete.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_010204_13-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010204_13-008 | DT | 화면에서 사용하는 서버 요청 7건(/cpca/retiem/regist.do, /cpca/retiem/modify.do, /cpca/retiem/list.do, /cpca/retiem/delete.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010204_13-009 | BR | 필수 항목(항목내용, 정렬번호, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010204_13-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.14 [CPW_010204_14] 자율점검 결과보고 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010204_14 / 자율점검 결과보고 상세 |
| JSP 경로 | /WEB-INF/jsp/cpca/retiem/CpcaRetiemView.jsp (45 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpcaRetiemController.view → /cpca/retiem/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 자율점검 결과보고 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 구분, 항목내용, 정렬번호, 사용여부 | 항목 4개 | cpca/retiem/CpcaRetiemView.jsp:L8-L34 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/retiem/CpcaRetiemView.jsp:L38-L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | upperRetiemCn | 표시(조회) | - | - | - | ${cpcaRetiemVO.upperRetiemCn} | - | 출력 · 표 #1 L8 |
| 2 | 항목내용 | retiemCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpcaRetiemVO.retiemCn} | - | 출력 · 표 #1 L8 |
| 3 | 정렬번호 | sortSn | 표시(조회) | - | - | - | ${cpcaRetiemVO.sortSn} | - | 출력 · 표 #1 L8 |
| 4 | 사용여부 | useAt | 표시(조회) | - | - | - | ${cpcaRetiemVO.useAt} | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpca/retiem/search.do / goSrchList | 화면 내 처리 | cpca/retiem/CpcaRetiemView.jsp:L38 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/retiem/regist.do / goAction | 페이지 이동(새로고침) | cpca/retiem/CpcaRetiemView.jsp:L39 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpca/retiem/modify.do / goAction | 페이지 이동(새로고침) | cpca/retiem/CpcaRetiemView.jsp:L40 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/retiem/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/retiem/CpcaRetiemView.jsp:L41 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${cpcaRetiemVO.useAt == 'Y'}"> | 조건부 표시 — cpcaRetiemVO.useAt == 'Y' | 삼항 연산자/switch 렌더링 | L29 |
| <spring:message> | 다국어 메시지 키 10건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cpcaRetiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L39 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L41 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaRetiemList (/cpca/retiem/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaRetiemRegist (/cpca/retiem/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaRetiemRegist (/cpca/retiem/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpca/retiem/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010204_14-001 | FN | 구분, 항목내용, 정렬번호, 사용여부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010204_14-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010204_14-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/retiem/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010204_14-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/retiem/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010204_14-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/retiem/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_010204_14-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010204_14-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpca/retiem/view.do, /cpca/retiem/search.do, /cpca/retiem/regist.do, /cpca/retiem/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010204_14-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_010204_01 | /cpca/report/list.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaReportList | CpcaReportController.list (GenericController) | 목록 조회 |
| 2 | CPW_010204_01 | /cpca/report/search.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaReportList | CpcaReportController.list (GenericController) | 목록 조회 |
| 3 | CPW_010204_01 | /cpca/report/regist.do | POST | form submit(POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaReportRegist | CpcaReportController.regist | 등록 화면 |
| 4 | CPW_010204_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPW_010204_01 | /cpca/report/view.do | POST | form submit(POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaReportView | CpcaReportController.view (GenericController) | 상세 조회 |
| 6 | CPW_010204_02 | /cpca/report/regist.do | POST | 화면 진입(GET/POST) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaReportRegist | CpcaReportController.regist | 등록 화면 |
| 7 | CPW_010204_02 | /cpca/report/modify.do | POST | 화면 진입(GET/POST) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaReportRegist | CpcaReportController.modify (GenericController) | 수정 화면 |
| 8 | CPW_010204_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPW_010204_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 10 | CPW_010204_02 | /cpca/report/list.do | POST | form submit(POST) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaReportList | CpcaReportController.list (GenericController) | 목록 조회 |
| 11 | CPW_010204_02 | /cpca/report/delete.do | POST | confirm 후 form submit(POST) | planSj, reportSj, reportCn, unityId | 리다이렉트(PRG) | CpcaReportController.delete (GenericController) | 삭제 처리 |
| 12 | CPW_010204_02 | /cpca/retiem/choise/list.do | POST | 스크립트 처리(URL 참조) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaRetiemChoiseList | CpcaRetiemController.choiseList | 목록 조회 |
| 13 | CPW_010204_02 | /cpca/plan/popup/list.do | POST | 스크립트 처리(URL 참조) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaPlanPopupList | CpcaPlanController.popupList | 팝업 목록 조회 |
| 14 | CPW_010204_02 | /cpca/report/insert.do | POST | form submit(POST) | planSj, reportSj, reportCn, unityId | 리다이렉트(PRG) | CpcaReportController.insert (GenericController) | 등록 처리 |
| 15 | CPW_010204_02 | /cpca/report/update.do | POST | form submit(POST) | planSj, reportSj, reportCn, unityId | 리다이렉트(PRG) | CpcaReportController.update (GenericController) | 수정 처리 |
| 16 | CPW_010204_03 | /cpca/report/view.do | POST | 화면 진입(GET/POST) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaReportView | CpcaReportController.view (GenericController) | 상세 조회 |
| 17 | CPW_010204_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 18 | CPW_010204_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 19 | CPW_010204_03 | /cpca/report/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcaReportList | CpcaReportController.list (GenericController) | 목록 조회 |
| 20 | CPW_010204_03 | /cpca/report/regist.do | POST | form submit(POST) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaReportRegist | CpcaReportController.regist | 등록 화면 |
| 21 | CPW_010204_03 | /cpca/report/modify.do | POST | form submit(POST) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaReportRegist | CpcaReportController.modify (GenericController) | 수정 화면 |
| 22 | CPW_010204_03 | /cpca/report/delete.do | POST | confirm 후 form submit(POST) | planSj, reportSj, reportCn, unityId | 리다이렉트(PRG) | CpcaReportController.delete (GenericController) | 삭제 처리 |
| 23 | CPW_010204_03 | /cpca/plan/popup/view.do | POST | 스크립트 처리(URL 참조) | planSj, reportSj, reportCn, unityId | ModelAndView → CpcaPlanPopupView | CpcaPlanController.popupView | 팝업 상세 조회 |
| 24 | CPW_010204_04 | /cpca/plan/list.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaPlanList | CpcaPlanController.list (GenericController) | 목록 조회 |
| 25 | CPW_010204_04 | /cpca/plan/search.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaPlanList | CpcaPlanController.list (GenericController) | 목록 조회 |
| 26 | CPW_010204_04 | /cpca/plan/regist.do | POST | form submit(POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaPlanRegist | CpcaPlanController.regist (GenericController) | 등록 화면 |
| 27 | CPW_010204_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 28 | CPW_010204_04 | /cpca/plan/view.do | POST | form submit(POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaPlanView | CpcaPlanController.view (GenericController) | 상세 조회 |
| 29 | CPW_010204_05 | /cpca/plan/popup/list.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanYm, srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaPlanPopupList | CpcaPlanController.popupList | 팝업 목록 조회 |
| 30 | CPW_010204_05 | /cpca/plan/popup/search.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanYm, srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaPlanPopupList | CpcaPlanController.popupList | 팝업 목록 조회 |
| 31 | CPW_010204_05 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 32 | CPW_010204_06 | /cpca/plan/popup/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcaPlanPopupView | CpcaPlanController.popupView | 팝업 상세 조회 |
| 33 | CPW_010204_07 | /cpca/plan/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcaPlanRegist | CpcaPlanController.regist (GenericController) | 등록 화면 |
| 34 | CPW_010204_07 | /cpca/plan/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcaPlanRegist | CpcaPlanController.modify (GenericController) | 수정 화면 |
| 35 | CPW_010204_07 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 36 | CPW_010204_07 | /cpca/plan/list.do | POST | form submit(POST) | - | ModelAndView → CpcaPlanList | CpcaPlanController.list (GenericController) | 목록 조회 |
| 37 | CPW_010204_07 | /cpca/plan/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpcaPlanController.delete (GenericController) | 삭제 처리 |
| 38 | CPW_010204_07 | /cpca/chkiem/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpcaChkiemController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 39 | CPW_010204_07 | /cpca/rptiem/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpcaRptiemController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 40 | CPW_010204_07 | /cpca/targetdept/popup/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpcaTargetDeptPopupList | CpcaTargetDeptController.popupList | 팝업 목록 조회 |
| 41 | CPW_010204_07 | /cpca/plan/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpcaPlanController.insert (GenericController) | 등록 처리 |
| 42 | CPW_010204_07 | /cpca/plan/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpcaPlanController.update (GenericController) | 수정 처리 |
| 43 | CPW_010204_08 | /cpca/plan/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcaPlanView | CpcaPlanController.view (GenericController) | 상세 조회 |
| 44 | CPW_010204_08 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 45 | CPW_010204_08 | /cpca/plan/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcaPlanList | CpcaPlanController.list (GenericController) | 목록 조회 |
| 46 | CPW_010204_08 | /cpca/plan/regist.do | POST | form submit(POST) | - | ModelAndView → CpcaPlanRegist | CpcaPlanController.regist (GenericController) | 등록 화면 |
| 47 | CPW_010204_08 | /cpca/plan/modify.do | POST | form submit(POST) | - | ModelAndView → CpcaPlanRegist | CpcaPlanController.modify (GenericController) | 수정 화면 |
| 48 | CPW_010204_08 | /cpca/plan/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpcaPlanController.delete (GenericController) | 삭제 처리 |
| 49 | CPW_010204_09 | /cpca/retiem/choise/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → CpcaRetiemChoiseList | CpcaRetiemController.choiseList | 목록 조회 |
| 50 | CPW_010204_09 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 51 | CPW_010204_09 | /cpca/retiem/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchTy, srchWrd | JSON {resultCd, message, ...} | CpcaRetiemController.ajaxList (GenericController) | 비동기 목록 조회 |
| 52 | CPW_010204_10 | /cpca/retiem/list.do | POST | 화면 진입(GET/POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpcaRetiemList | CpcaRetiemController.list (GenericController) | 목록 조회 |
| 53 | CPW_010204_10 | /cpca/retiem/search.do | POST | 화면 진입(GET/POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpcaRetiemList | CpcaRetiemController.list (GenericController) | 목록 조회 |
| 54 | CPW_010204_10 | /cpca/retiem/regist.do | POST | form submit(POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpcaRetiemRegist | CpcaRetiemController.regist (GenericController) | 등록 화면 |
| 55 | CPW_010204_10 | /cpca/retiem/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpcaRetiemController.exceldown | 엑셀 다운로드 |
| 56 | CPW_010204_10 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 57 | CPW_010204_10 | /cpca/retiem/mngRegist.do | POST | 스크립트 처리(URL 참조) | srchUseAt, srchTy, srchWrd | ModelAndView → CpcaRetiemMngRegist | CpcaRetiemController.mngRegist | 결과보고서항목 관리화면 |
| 58 | CPW_010204_10 | /cpca/retiem/view.do | POST | form submit(POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpcaRetiemView | CpcaRetiemController.view (GenericController) | 상세 조회 |
| 59 | CPW_010204_11 | /cpca/retiem/mngRegist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcaRetiemMngRegist | CpcaRetiemController.mngRegist | 결과보고서항목 관리화면 |
| 60 | CPW_010204_11 | /cpca/retiem/ajaxSaveList.do | POST | Ajax form submit(동기, JSON) | - | JSON {resultCd, message, ...} | CpcaRetiemController.ajaxSaveList | 결과보고서항목 관리처리 |
| 61 | CPW_010204_11 | /cpca/retiem/list.do | POST | 부모창 form submit | - | ModelAndView → CpcaRetiemList | CpcaRetiemController.list (GenericController) | 목록 조회 |
| 62 | CPW_010204_12 | /cpca/retiem/popup/list.do | POST | 화면 진입(GET/POST) | srchWrd | ModelAndView → CpcaRetiemPopupList | CpcaRetiemController.popupList | 팝업 목록 조회 |
| 63 | CPW_010204_12 | /cpca/retiem/popup/search.do | POST | 화면 진입(GET/POST) | srchWrd | ModelAndView → CpcaRetiemPopupList | CpcaRetiemController.popupList | 팝업 목록 조회 |
| 64 | CPW_010204_12 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 65 | CPW_010204_13 | /cpca/retiem/regist.do | POST | 화면 진입(GET/POST) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemRegist | CpcaRetiemController.regist (GenericController) | 등록 화면 |
| 66 | CPW_010204_13 | /cpca/retiem/modify.do | POST | 화면 진입(GET/POST) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemRegist | CpcaRetiemController.modify (GenericController) | 수정 화면 |
| 67 | CPW_010204_13 | /cpca/retiem/list.do | POST | form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemList | CpcaRetiemController.list (GenericController) | 목록 조회 |
| 68 | CPW_010204_13 | /cpca/retiem/delete.do | POST | confirm 후 form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | 리다이렉트(PRG) | CpcaRetiemController.delete (GenericController) | 삭제 처리 |
| 69 | CPW_010204_13 | /cpca/retiem/popup/list.do | POST | 스크립트 처리(URL 참조) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemPopupList | CpcaRetiemController.popupList | 팝업 목록 조회 |
| 70 | CPW_010204_13 | /cpca/retiem/insert.do | POST | form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | 리다이렉트(PRG) | CpcaRetiemController.insert (GenericController) | 등록 처리 |
| 71 | CPW_010204_13 | /cpca/retiem/update.do | POST | form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | 리다이렉트(PRG) | CpcaRetiemController.update (GenericController) | 수정 처리 |
| 72 | CPW_010204_14 | /cpca/retiem/view.do | POST | 화면 진입(GET/POST) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemView | CpcaRetiemController.view (GenericController) | 상세 조회 |
| 73 | CPW_010204_14 | /cpca/retiem/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcaRetiemList | CpcaRetiemController.list (GenericController) | 목록 조회 |
| 74 | CPW_010204_14 | /cpca/retiem/regist.do | POST | form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemRegist | CpcaRetiemController.regist (GenericController) | 등록 화면 |
| 75 | CPW_010204_14 | /cpca/retiem/modify.do | POST | form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | ModelAndView → CpcaRetiemRegist | CpcaRetiemController.modify (GenericController) | 수정 화면 |
| 76 | CPW_010204_14 | /cpca/retiem/delete.do | POST | confirm 후 form submit(POST) | upperRetiemCn, retiemCn, sortSn, useAt | 리다이렉트(PRG) | CpcaRetiemController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_010204_01 | list | /api/cpca/report | GET | ?srchJobTypeCdId&srchPlanBgnYm&srchPlanEndYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planSj, reportSj, sttusCdNm, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010204_01 | /cpca/report/regist.do | /api/cpca/report/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_01 | /cpca/report/view.do | /api/cpca/report/{reportId} | GET | path: reportId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_02 | cpcaReportVO | /api/cpca/report/new | GET | - | { cpcaReportVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_02 | /cpca/report/list.do | /api/cpca/report | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_02 | /cpca/report/delete.do | /api/cpca/report/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_02 | /cpca/retiem/choise/list.do | /api/cpca/retiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_02 | /cpca/plan/popup/list.do | /api/cpca/plan/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_03 | cpcaReportVO | /api/cpca/report/{id} | GET | path: id | { cpcaReportVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_03 | /cpca/report/search.do | /api/cpca/report | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_03 | /cpca/report/regist.do | /api/cpca/report/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_03 | /cpca/plan/popup/view.do | /api/cpca/plan/popup/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_04 | list | /api/cpca/plan | GET | ?srchJobTypeCdId&srchPlanBgnYm&srchPlanEndYm&srchSttusCdId&srchTargetTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planBgnde, planSj, targetTyCdNm, deptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010204_04 | /cpca/plan/regist.do | /api/cpca/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_04 | /cpca/plan/view.do | /api/cpca/plan/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_05 | list | /api/cpca/plan/popup | GET | ?srchJobTypeCdId&srchPlanYm&srchTargetTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planBgnde, planSj, targetTyCdNm, deptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010204_06 | cpcaPlanVO | /api/cpca/plan/popup/{id} | GET | path: id | { cpcaPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_07 | cpcaPlanVO | /api/cpca/plan/new | GET | - | { cpcaPlanVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_07 | /cpca/plan/list.do | /api/cpca/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_07 | /cpca/plan/delete.do | /api/cpca/plan/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_07 | /cpca/chkiem/ajaxListAll.do | /api/cpca/chkiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_07 | /cpca/rptiem/ajaxListAll.do | /api/cpca/rptiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_07 | /cpca/targetdept/popup/list.do | /api/cpca/targetdept/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_08 | cpcaPlanVO | /api/cpca/plan/{deptIdArr} | GET | path: deptIdArr | { cpcaPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_08 | /cpca/plan/search.do | /api/cpca/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_08 | /cpca/plan/regist.do | /api/cpca/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_09 | list | /api/cpca/retiem | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [upperRetiemCn, retiemCn], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010204_10 | list | /api/cpca/retiem | GET | ?srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [upperRetiemCn, useAtNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010204_10 | /cpca/retiem/regist.do | /api/cpca/retiem/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_10 | /cpca/retiem/exceldown.do | /api/cpca/retiem/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_10 | /cpca/retiem/mngRegist.do | /api/cpca/retiem/mngRegist | POST | body: CpcaRetiemVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_10 | /cpca/retiem/view.do | /api/cpca/retiem/{retiemId} | GET | path: retiemId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_11 | cpcaRetiemVO | /api/cpca/retiem/mngRegist | GET | - | { cpcaRetiemVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_11 | /cpca/retiem/ajaxSaveList.do | /api/cpca/retiem/saveList | POST | body: CpcaRetiemVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_11 | /cpca/retiem/list.do | /api/cpca/retiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_12 | list | /api/cpca/retiem/popup | GET | ?srchWrd&pageNo&pageSize&sort | { items: [retiemCn, sortSn], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010204_13 | cpcaRetiemVO | /api/cpca/retiem/new | GET | - | { cpcaRetiemVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_13 | /cpca/retiem/list.do | /api/cpca/retiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_13 | /cpca/retiem/delete.do | /api/cpca/retiem/{retiemId} | DELETE | path: retiemId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_13 | /cpca/retiem/popup/list.do | /api/cpca/retiem/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_14 | cpcaRetiemVO | /api/cpca/retiem/{id} | GET | path: id | { cpcaRetiemVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_14 | /cpca/retiem/search.do | /api/cpca/retiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010204_14 | /cpca/retiem/regist.do | /api/cpca/retiem/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_201 | 자율점검 업무구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_201 | React Query, 세션 동안 유지 |
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |
| CPW_202 | 자율점검 계획상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_202 | React Query, 세션 동안 유지 |
| CPW_030 | 대상부서유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_030 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_010204_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010204_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010204_07 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010204_08 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010204_10 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

## 5. 백엔드 전환 요건 (JSP 내 DB 직접 접근)

JSP가 스크립틀릿 JDBC, JSTL SQL 태그, DAO 직접 호출 등으로 DB에 접근하는 코드는 React로 옮길 수 없으므로 백엔드 API로 전환한다. 본 장은 대상 화면의 탐지 결과와 테이블 CRUD를 정리한다.

### 5.1 탐지 기준

| 유형 | 탐지 패턴 (검색 키워드) | 비고 | 탐지 결과 |
|---|---|---|---|
| 스크립틀릿 JDBC | java.sql · DriverManager · PreparedStatement · ResultSet · bStatementbs+w+s*= | 가장 흔한 유형 | 0건 |
| JSTL SQL 태그 | <sql:w+ | taglib .../jstl/sql | 0건 |
| JNDI DataSource | InitialContexts*(s*)s*.lookup |  | 0건 |
| 저장 프로시저 | CallableStatement · {s*calls+w+ |  | 0건 |
| DAO·Mapper 직접 호출 | news+w+DAOs*( · SqlSession · getBeans*( | 서비스 계층을 건너뜀 | 0건 |
| 처리 전용 JSP | request.getParameters*(.*?(sendRedirect · executeUpdate) | form action을 따라가며 찾음 | 0건 |
| 접속 정보 하드코딩 | jdbc:w+: · passwords*=s*"[^"]+" | 보안 이슈로 함께 기록 | 0건 |

### 5.2 DB 직접 접근 목록

해당 없음 — 대상 JSP 14본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

화면 수가 많아 화면별 열 대신 전체 CRUD와 사용 화면 번호(화면 ID 끝 2자리)로 표기한다.

| 테이블 | 설명 | CRUD(전체) | 사용 화면 |
|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | 01, 02, 03, 04, 05, 06, 07, 08 |
| TB_COSY_PSN_DEPT | 부서 | R | 04, 05, 06, 07, 08 |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | 04, 05, 06, 07, 08 |
| TB_COSY_PSN_USER | 사용자 | R | 01, 02, 03, 04, 05, 06, 07, 08 |
| TB_CPCA_CHKIEM | 내부통제 자율점검 점검항목 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_CHKIEM_DEPT | 내부통제 자율점검 점검항목 대상부서 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_CHKIEM_TARGET | 내부통제 자율점검 점검항목 대상유형 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_CHKIEM_TYPE | 내부통제 자율점검 점검항목 유형 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_EXC | 내부통제 자율점검 수행부서 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_EXC_CHKIEM | 내부통제 자율점검 수행 점검항목 결과 | D | 04, 05, 06, 07, 08 |
| TB_CPCA_EXC_RPTIEM | 내부통제 자율점검 수행 보고항목 결과 | D | 04, 05, 06, 07, 08 |
| TB_CPCA_EXC_RPTIEM_DETAIL | 내부통제 자율점검 수행 보고항목 세부항목 결과 | D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN | 내부통제 자율점검 계획 | C, R, U, D | 01, 02, 03, 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_CHKIEM | 내부통제 자율점검 계획 점검항목 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_CHKIEM_DEPT | 내부통제 자율점검 계획 점검항목 대상부서 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_CHKIEM_TARGET | 내부통제 자율점검 계획 점검항목 대상유형 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_CHKIEM_TYPE | 내부통제 자율점검 계획 점검항목 유형 | C, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_DEPT | 내부통제 자율점검 계획 대상부서 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_RPTIEM | 내부통제 자율점검 계획 보고항목 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_RPTIEM_DEPT | 내부통제 자율점검 계획 보고항목 대상부서 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_RPTIEM_DETAIL | 내부통제 자율점검 계획 보고항목 세부항목 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_RPTIEM_TARGET | 내부통제 자율점검 계획 보고항목 대상유형 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_PLAN_TARGET | 내부통제 자율점검 계획 대상유형 | C, R, D | 04, 05, 06, 07, 08 |
| TB_CPCA_RESULT_REPORT | 내부통제 자율점검 결과 보고 | C, R, U, D | 01, 02, 03, 04, 05, 06, 07, 08 |
| TB_CPCA_RESULT_RETIEM | 내부통제 자율점검 결과 결과항목 | C, R, U, D | 01, 02, 03 |
| TB_CPCA_RETIEM | 내부통제 자율점검 결과항목 | C, R, U, D | 01, 02, 03, 09, 10, 11, 12, 13, 14 |
| TB_CPCA_RPTIEM | 내부통제 자율점검 보고항목 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_RPTIEM_DEPT | 내부통제 자율점검 보고항목 대상부서 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_RPTIEM_DETAIL | 내부통제 자율점검 보고항목 세부항목 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_RPTIEM_TARGET | 내부통제 자율점검 보고항목 대상유형 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_TARGET_DEPT | 준법 대상부서 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 | R | 04, 05, 06, 07, 08 |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 | R | 04, 05, 06, 07, 08 |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_010204_01 | CpcaReportController | CpcaReportServiceImpl | CpcaReportMapper | cpca/report/CpcaReportMapper.xml |
| CPW_010204_02 | CpcaReportController | CpcaReportServiceImpl | CpcaReportMapper | cpca/report/CpcaReportMapper.xml |
| CPW_010204_03 | CpcaReportController | CpcaReportServiceImpl | CpcaReportMapper | cpca/report/CpcaReportMapper.xml |
| CPW_010204_04 | CpcaPlanController | CpcaPlanServiceImpl | CpcaPlanMapper | cpca/plan/CpcaPlanMapper.xml |
| CPW_010204_05 | CpcaPlanController | CpcaPlanServiceImpl | CpcaPlanMapper | cpca/plan/CpcaPlanMapper.xml |
| CPW_010204_06 | CpcaPlanController | CpcaPlanServiceImpl | CpcaPlanMapper | cpca/plan/CpcaPlanMapper.xml |
| CPW_010204_07 | CpcaPlanController | CpcaPlanServiceImpl | CpcaPlanMapper | cpca/plan/CpcaPlanMapper.xml |
| CPW_010204_08 | CpcaPlanController | CpcaPlanServiceImpl | CpcaPlanMapper | cpca/plan/CpcaPlanMapper.xml |
| CPW_010204_09 | CpcaRetiemController | CpcaRetiemServiceImpl | CpcaRetiemMapper | cpca/retiem/CpcaRetiemMapper.xml |
| CPW_010204_10 | CpcaRetiemController | CpcaRetiemServiceImpl | CpcaRetiemMapper | cpca/retiem/CpcaRetiemMapper.xml |
| CPW_010204_11 | CpcaRetiemController | CpcaRetiemServiceImpl | CpcaRetiemMapper | cpca/retiem/CpcaRetiemMapper.xml |
| CPW_010204_12 | CpcaRetiemController | CpcaRetiemServiceImpl | CpcaRetiemMapper | cpca/retiem/CpcaRetiemMapper.xml |
| CPW_010204_13 | CpcaRetiemController | CpcaRetiemServiceImpl | CpcaRetiemMapper | cpca/retiem/CpcaRetiemMapper.xml |
| CPW_010204_14 | CpcaRetiemController | CpcaRetiemServiceImpl | CpcaRetiemMapper | cpca/retiem/CpcaRetiemMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpca/report | GET | CpcaReportController.list → CpcaReportServiceImpl → CpcaReportMapper | ?srchJobTypeCdId&srchPlanBgnYm&srchPlanEndYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planSj, reportSj, sttusCdNm, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/report/new | GET | CpcaReportController.regist → CpcaReportServiceImpl → CpcaReportMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/report/{reportId} | GET | CpcaReportController.view → CpcaReportServiceImpl → CpcaReportMapper | path: reportId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/report/{sttusCdId} | DELETE | CpcaReportController.delete → CpcaReportServiceImpl → CpcaReportMapper | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem | GET | CpcaRetiemController.choiseList → CpcaRetiemServiceImpl → CpcaRetiemMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan/popup | GET | CpcaPlanController.popupList → CpcaPlanServiceImpl → CpcaPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/report/{id} | GET | CpcaReportController.view → CpcaReportServiceImpl → CpcaReportMapper | path: id | { cpcaReportVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan/popup/{id} | GET | CpcaPlanController.popupView → CpcaPlanServiceImpl → CpcaPlanMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan | GET | CpcaPlanController.list → CpcaPlanServiceImpl → CpcaPlanMapper | ?srchJobTypeCdId&srchPlanBgnYm&srchPlanEndYm&srchSttusCdId&srchTargetTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planBgnde, planSj, targetTyCdNm, deptNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan/new | GET | CpcaPlanController.regist → CpcaPlanServiceImpl → CpcaPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan/{planId} | GET | CpcaPlanController.view → CpcaPlanServiceImpl → CpcaPlanMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan/{sttusCdId} | DELETE | CpcaPlanController.delete → CpcaPlanServiceImpl → CpcaPlanMapper | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/chkiem | GET | CpcaChkiemController.ajaxListAll → CpcaChkiemServiceImpl → CpcaChkiemMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/rptiem | GET | CpcaRptiemController.ajaxListAll → CpcaRptiemServiceImpl → CpcaRptiemMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/targetdept/popup | GET | CpcaTargetDeptController.popupList → CpcaTargetDeptServiceImpl → CpcaTargetDeptMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/plan/{deptIdArr} | GET | CpcaPlanController.view → CpcaPlanServiceImpl → CpcaPlanMapper | path: deptIdArr | { cpcaPlanVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/new | GET | CpcaRetiemController.regist → CpcaRetiemServiceImpl → CpcaRetiemMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/excel | GET | CpcaRetiemController.exceldown → CpcaRetiemServiceImpl → CpcaRetiemMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/mngRegist | POST | CpcaRetiemController.mngRegist → CpcaRetiemServiceImpl → CpcaRetiemMapper | body: CpcaRetiemVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/{retiemId} | GET | CpcaRetiemController.view → CpcaRetiemServiceImpl → CpcaRetiemMapper | path: retiemId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/mngRegist | GET | CpcaRetiemController.mngRegist → CpcaRetiemServiceImpl → CpcaRetiemMapper | - | { cpcaRetiemVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/saveList | POST | CpcaRetiemController.ajaxSaveList → CpcaRetiemServiceImpl → CpcaRetiemMapper | body: CpcaRetiemVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/popup | GET | CpcaRetiemController.popupList → CpcaRetiemServiceImpl → CpcaRetiemMapper | ?srchWrd&pageNo&pageSize&sort | { items: [retiemCn, sortSn], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/{retiemId} | DELETE | CpcaRetiemController.delete → CpcaRetiemServiceImpl → CpcaRetiemMapper | path: retiemId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/retiem/{id} | GET | CpcaRetiemController.view → CpcaRetiemServiceImpl → CpcaRetiemMapper | path: id | { cpcaRetiemVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

※ BE ID '-' : JSP 내 DB 직접 접근이 아닌 기존 서비스 계층 재사용 API (4.2 매핑표와 동일)

### 5.6 백엔드 전환 요구사항

| 요구사항 ID | 요구사항 내용 | 근거 BE ID | 우선순위 | 비고 |
|---|---|---|---|---|
| - | JSP 내 DB 직접 접근이 없으므로 별도 BE 전환 요구사항 없음. 기존 Controller의 ModelAndView 반환을 JSON 응답(@RestController/@ResponseBody)으로 추가 제공한다. | - | 상 | 4.2, 5.5 참조 |

### 5.7 백엔드 전환 체크리스트

- [ ] 문자열 연결 SQL을 바인딩 변수(#{}, ?)로 바꿨다 — 해당 없음(JSP 내 SQL 없음) · Mapper XML의 `${}` 사용 여부 확인
- [ ] JSP의 수동 commit/rollback을 서비스 계층 트랜잭션(@Transactional)으로 옮겼다 — 해당 없음(JSP 내 SQL 없음)
- [ ] JSP에서 화면 분기로만 막던 권한을 API에서도 검증한다
- [ ] 서버 측 입력값 검증(@Valid)을 추가했다 (현행 Commons Validator 규칙 이관)
- [ ] JSP·설정에 하드코딩된 DB 접속 정보를 제거했다 — 해당 없음(JSP 내 SQL 없음)
- [ ] Connection·ResultSet 미반환(누수) 코드가 신규 코드에 남지 않았다 — 해당 없음(JSP 내 SQL 없음)
- [ ] 이력·감사 로그 기록이 현행과 같다
- [ ] 코드→명칭 변환, 합계 계산 같은 가공 로직의 위치(백엔드/프론트)를 정했다
- [ ] 대량 조회에 페이징·정렬 조건을 추가했다
- [ ] 현행 JSP 결과와 신규 API 결과를 같은 조건으로 비교 검증했다

## 6. 비즈니스 규칙 및 유효성 검증

### 6.1 비즈니스 규칙

| 규칙 ID | 화면 ID | 규칙 내용 | 적용 위치 (현행) | 적용 위치 (전환 후) | 출처 |
|---|---|---|---|---|---|
| BR-001 | CPW_010204_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/report/CpcaReportRegist.jsp:L60 |
| BR-002 | CPW_010204_03 | 조건부 표시: cpcaReportVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/report/CpcaReportView.jsp:L44 |
| BR-003 | CPW_010204_03 | 조건부 표시: cpcaReportVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/report/CpcaReportView.jsp:L45 |
| BR-004 | CPW_010204_07 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/plan/CpcaPlanRegist.jsp:L112 |
| BR-005 | CPW_010204_08 | 조건부 표시: cpcaPlanVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/plan/CpcaPlanView.jsp:L79 |
| BR-006 | CPW_010204_08 | 조건부 표시: cpcaPlanVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/plan/CpcaPlanView.jsp:L80 |
| BR-007 | CPW_010204_13 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/retiem/CpcaRetiemRegist.jsp:L57 |
| BR-008 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaReportServiceImpl.java:L69 |
| BR-009 | 전 화면 | batchInsert() — 배치월계획 생성 [코드: CPW_202_002(제출중)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L63 |
| BR-010 | 전 화면 | listDept() — 대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L106 |
| BR-011 | 전 화면 | listChkiem() — 점검항목 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L111 |
| BR-012 | 전 화면 | listRptiem() — 보고항목 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L116 |
| BR-013 | 전 화면 | trsmTargetArr() — 알림 전송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L121 |
| BR-014 | 전 화면 | updatePeriod() — 제출기간 수정 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L135 |
| BR-015 | 전 화면 | sendTrsm() — 메일발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L140 |
| BR-016 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_024_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L156 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 보고서 제목(reportSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/report/CpcaReportRegist.jsp:L35 |
| 계획정보(planId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaReportVO) | Zod 스키마 + 서버 @Valid | validator/cpca/report/CpcaReport.xml |
| 보고서 제목(reportSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaReportVO) | Zod 스키마 + 서버 @Valid | validator/cpca/report/CpcaReport.xml |
| 내용(reportCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcaReportVO) | Zod 스키마 + 서버 @Valid | validator/cpca/report/CpcaReport.xml |
| 대상업무(jobTypeCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpca/plan/CpcaPlan.xml |
| 점검년월(planYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpca/plan/CpcaPlan.xml |
| 제출 시작일(planBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpca/plan/CpcaPlan.xml |
| 제출 시작일(planEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpca/plan/CpcaPlan.xml |
| 제목(planSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpca/plan/CpcaPlan.xml |
| 내용(planCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcaPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpca/plan/CpcaPlan.xml |
| (targetTyCdIdArr.length == 0 && targetTyCdIdArr.get(0) == null) && (deptIdArr.length == 0) | 스크립트 검증 | 대상유형이나 대상부서를 선택해 주세요. | JS | Zod refine / 서버 검증 | cpca/plan/CpcaPlanRegist.jsp:L471 |
| idLen == 0 | 스크립트 검증 | 보고서항목을 선택하세요. | JS | Zod refine / 서버 검증 | cpca/retiem/CpcaRetiemChoiseList.jsp:L233 |
| len > 0) sortSn.eq(len-1).val(len); } // row삭제 function fn_delRow(obj, retiemId, lowerCnt){ if(lowerCnt > 0 | 스크립트 검증 | 하위 정보를 먼저 삭제해 주세요. | JS | Zod refine / 서버 검증 | cpca/retiem/CpcaRetiemMngRegist.jsp:L93 |
| 항목내용(retiemCn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/retiem/CpcaRetiemRegist.jsp:L36 |
| 정렬번호(sortSn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/retiem/CpcaRetiemRegist.jsp:L40 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/retiem/CpcaRetiemRegist.jsp:L42 |
| cpw.ca.retiem.retiemLevel(retiemLevel) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaRetiemVO) | Zod 스키마 + 서버 @Valid | validator/cpca/retiem/CpcaRetiem.xml |
| 구분(upperRetiemId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaRetiemVO) | Zod 스키마 + 서버 @Valid | validator/cpca/retiem/CpcaRetiem.xml |
| 항목내용(retiemCn) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaRetiemVO) | Zod 스키마 + 서버 @Valid | validator/cpca/retiem/CpcaRetiem.xml |
| 정렬번호(sortSn) | 필수, integer | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaRetiemVO) | Zod 스키마 + 서버 @Valid | validator/cpca/retiem/CpcaRetiem.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaRetiemVO) | Zod 스키마 + 서버 @Valid | validator/cpca/retiem/CpcaRetiem.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 보고서항목을 선택하세요. | alert() → Toast | cpca/report/CpcaReportRegist.jsp:L184 |
| MSG-002 | 알림 | 결과를 입력하세요. | alert() → Toast | cpca/report/CpcaReportRegist.jsp:L192 |
| MSG-003 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpca/report/CpcaReportRegist.jsp:L208 |
| MSG-004 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpca/report/CpcaReportRegist.jsp:L60 |
| MSG-005 | 알림 | 대상유형이나 대상부서를 선택해 주세요. | alert() → Toast | cpca/plan/CpcaPlanRegist.jsp:L472 |
| MSG-006 | 확인 | 점검항목이 없습니다. 진행하시겠습니까? | confirm() → 확인 모달 | cpca/plan/CpcaPlanRegist.jsp:L483 |
| MSG-007 | 확인 | 보고항목이 없습니다. 진행하시겠습니까? | confirm() → 확인 모달 | cpca/plan/CpcaPlanRegist.jsp:L489 |
| MSG-008 | 확인 | 확정하시겠습니까? | confirm() → 확인 모달 | cpca/plan/CpcaPlanRegist.jsp:L495 |
| MSG-009 | 알림 | 하위 정보를 먼저 삭제해 주세요. | alert() → Toast | cpca/retiem/CpcaRetiemMngRegist.jsp:L99 |
| MSG-010 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpca/retiem/CpcaRetiemMngRegist.jsp:L119 |
| MSG-011 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpca/retiem/CpcaRetiemMngRegist.jsp:L136 |
| MSG-012 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 자율점검 계획선택 (cpw.ca.plan.popup.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 자율점검 계획 (cpw.ca.plan.stitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 구분관리 (cpw.ca.retiem.upperMng) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 구분정보 (cpw.ca.retiem.upperInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 보고서항목 선택 (cpw.ca.retiem.choise) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 구분 (cpw.ca.retiem.upperRetiemId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 항목내용 (cpw.ca.retiem.retiemCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 정렬번호 (common.sortSn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 사용여부 (common.useAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 보고서항목 (cpw.ca.retiem.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 자율점검 결과보고 목록 (/cpca/report/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010204_01 |
| 자율점검 결과보고 검색 (/cpca/report/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010204_02 |
| 자율점검 결과보고 상세조회 (/cpca/report/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010204_03 |
| 자율점검 결과보고 등록화면 (/cpca/report/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_010204_04 |
| 자율점검 결과보고 수정화면 (/cpca/report/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010204_05 |
| 자율점검 결과보고 입력처리 (/cpca/report/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010204_06 |
| 자율점검 결과보고 수정처리 (/cpca/report/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010204_07 |
| 자율점검 결과보고 삭제처리 (/cpca/report/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_010204_08 |
| 자율점검 계획 선택 (/cpca/plan/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010202_11 |
| 자율점검 계획 선택 (/cpca/plan/popup/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010202_12 |
| 결과보고서항목 선택 리스트 (/cpca/retiem/choise/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010207_14 |
| 결과보고서항목 ajax 검색 (/cpca/retiem/ajaxList.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010207_15 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 130곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: reportId, sttusCdId, planId, retiemIdArr, resultRmArr, deptIdArr, ajaxPageUnit, srchUseAt, upperRetiemId, upperRetiemCn, retiemId, retiemCn, editTy, retiemLevel, srchTy
- [ ] 프론트 권한 제어와 별도로 API 단에서 권한을 검증하는지 확인 (현행 URL 자원 권한 TB_COSY_RSC 유지)
- [ ] 개인정보 마스킹 위치 — 개인정보 추정 필드: 미검출

## 8. React UI/UX 요구사항

### 8.1 기술 스택

| 영역 | 선정 기술 | 비고 |
|---|---|---|
| 프레임워크 | React + Vite (제안) | SPA, 기존 Spring은 API 서버 |
| 언어 | TypeScript |  |
| 라우팅 | React Router (제안) | 8.2 |
| 서버 상태 | TanStack Query (제안) | 현행 동기 Ajax 대체 |
| 클라이언트 상태 | Zustand (제안) | 사용자·권한·메뉴 |
| 폼·검증 | React Hook Form + Zod (제안) | Commons Validator 규칙 이관 |
| UI 라이브러리 | 사내 디자인 시스템 / MUI / Ant Design 중 선정 | 현행 Bootstrap 3 기반 |
| 그리드 | AG Grid / TanStack Table 중 선정 | 정렬(orderNm)·페이징·체크박스 지원 필요 |
| 차트 | 해당 시 선정 | 현행 echarts·Chart.js·jqPlot |

### 8.2 라우팅 설계

| 화면 ID | 현행 URL | 신규 Route | 레이아웃 | 권한 | 비고 |
|---|---|---|---|---|---|
| CPW_010204_01 | /cpca/report/list.do, /cpca/report/search.do | /cpca/report | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_02 | /cpca/report/regist.do, /cpca/report/modify.do | /cpca/report/new , /cpca/report/:sttusCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_03 | /cpca/report/view.do | /cpca/report/:id | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_04 | /cpca/plan/list.do, /cpca/plan/search.do | /cpca/plan | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_05 | /cpca/plan/popup/list.do, /cpca/plan/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010204_06 | /cpca/plan/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010204_07 | /cpca/plan/regist.do, /cpca/plan/modify.do | /cpca/plan/new , /cpca/plan/:sttusCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_08 | /cpca/plan/view.do | /cpca/plan/:deptIdArr | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_09 | /cpca/retiem/choise/list.do | /cpca/retiem | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_10 | /cpca/retiem/list.do, /cpca/retiem/search.do | /cpca/retiem | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_11 | /cpca/retiem/mngRegist.do | /cpca/retiem/new , /cpca/retiem/:retiemId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_12 | /cpca/retiem/popup/list.do, /cpca/retiem/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010204_13 | /cpca/retiem/regist.do, /cpca/retiem/modify.do | /cpca/retiem/new , /cpca/retiem/:retiemId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010204_14 | /cpca/retiem/view.do | /cpca/retiem/:id | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_010204_01, CPW_010204_04, CPW_010204_05, CPW_010204_09, CPW_010204_10, CPW_010204_12 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_010204_01, CPW_010204_02, CPW_010204_03, CPW_010204_04, CPW_010204_05, CPW_010204_07, CPW_010204_08, CPW_010204_09, CPW_010204_10, CPW_010204_11, CPW_010204_12 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_010204_01, CPW_010204_04, CPW_010204_05, CPW_010204_09, CPW_010204_10, CPW_010204_12 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_010204_01, CPW_010204_02, CPW_010204_03, CPW_010204_04, CPW_010204_05, CPW_010204_07, CPW_010204_08, CPW_010204_09, CPW_010204_10, CPW_010204_11, CPW_010204_12, CPW_010204_13, CPW_010204_14 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_010204_01, CPW_010204_04, CPW_010204_05, CPW_010204_07 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_010204_05, CPW_010204_06, CPW_010204_12 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_010204_02, CPW_010204_03, CPW_010204_07, CPW_010204_08, CPW_010204_09, CPW_010204_11, CPW_010204_13, CPW_010204_14 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_010204_02, CPW_010204_07 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_010204_03, CPW_010204_08 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPW_010204_02, CPW_010204_03 |  |
| 업무 | <CpcaReportList /> | cpca/report/CpcaReportList.jsp | CPW_010204_01 | 목록 |
| 업무 | <CpcaReportRegist /> | cpca/report/CpcaReportRegist.jsp | CPW_010204_02 | 등록·수정 |
| 업무 | <CpcaReportView /> | cpca/report/CpcaReportView.jsp | CPW_010204_03 | 상세 |
| 업무 | <CpcaPlanList /> | cpca/plan/CpcaPlanList.jsp | CPW_010204_04 | 목록 |
| 업무 | <CpcaPlanPopupList /> | cpca/plan/CpcaPlanPopupList.jsp | CPW_010204_05 | 팝업 |
| 업무 | <CpcaPlanPopupView /> | cpca/plan/CpcaPlanPopupView.jsp | CPW_010204_06 | 팝업 |
| 업무 | <CpcaPlanRegist /> | cpca/plan/CpcaPlanRegist.jsp | CPW_010204_07 | 등록·수정 |
| 업무 | <CpcaPlanView /> | cpca/plan/CpcaPlanView.jsp | CPW_010204_08 | 상세 |
| 업무 | <CpcaRetiemChoiseList /> | cpca/retiem/CpcaRetiemChoiseList.jsp | CPW_010204_09 | 목록 |
| 업무 | <CpcaRetiemList /> | cpca/retiem/CpcaRetiemList.jsp | CPW_010204_10 | 목록 |
| 업무 | <CpcaRetiemMngRegist /> | cpca/retiem/CpcaRetiemMngRegist.jsp | CPW_010204_11 | 등록·수정 |
| 업무 | <CpcaRetiemPopupList /> | cpca/retiem/CpcaRetiemPopupList.jsp | CPW_010204_12 | 팝업 |
| 업무 | <CpcaRetiemRegist /> | cpca/retiem/CpcaRetiemRegist.jsp | CPW_010204_13 | 등록·수정 |
| 업무 | <CpcaRetiemView /> | cpca/retiem/CpcaRetiemView.jsp | CPW_010204_14 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_010204_01, CPW_010204_02, CPW_010204_03, CPW_010204_04, CPW_010204_07, CPW_010204_08, CPW_010204_09, CPW_010204_10, CPW_010204_11 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_010204_01, CPW_010204_02, CPW_010204_03, CPW_010204_04, CPW_010204_07, CPW_010204_08, CPW_010204_09, CPW_010204_10, CPW_010204_11 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_010204_05, CPW_010204_06, CPW_010204_12 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_010204_07, CPW_010204_09, CPW_010204_11 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPW_010204_02, CPW_010204_03, CPW_010204_07, CPW_010204_08, CPW_010204_09, CPW_010204_11, CPW_010204_13, CPW_010204_14 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPW_010204_02, CPW_010204_13 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

함께 검토할 개선 관점: 로딩·빈 상태·오류 표시, 반응형, 키보드 조작, 일괄 처리, 검색 조건 유지, 알림(Toast) 표준화

## 9. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 첫 화면 로딩 시간 | LCP 2.5초 이하 (제안) | Lighthouse |
| NF-002 | 성능 | 목록 조회 응답 | 1초 이하 (제안, 데이터 규모 확인 필요) | API 응답시간 측정 |
| NF-003 | 브라우저 | 지원 브라우저 | Chrome, Edge 최신 2개 버전 (제안) | 크로스 브라우저 테스트 |
| NF-004 | 해상도 | 최소 해상도 | 1280×720 (제안) | 화면 점검 |
| NF-005 | 접근성 | 웹 접근성 | KWCAG 2.2 AA (제안) | 접근성 점검 도구 |
| NF-006 | 다국어 | 지원 언어 | 한국어, 영어 (현행 message-common / message-common_en) | i18n 리소스 점검 |
| NF-007 | 로깅 | 프론트 오류 수집 | Sentry 등 (제안) | 오류 수집 대시보드 |
| NF-008 | 보안 | 권한 없는 API 호출 차단 | 403 응답, 메뉴 자원 권한 동일 | 권한별 테스트 |

## 10. 전환 리스크, 미결 사항, 검수 기준

### 10.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | JSP 안에 숨은 비즈니스 로직(c:if 상태 분기 등)이 누락됨 | 상 | 중 | ⑤ 서버측 로직 목록 전수 검토, 현업 검증 |  |
| RSK-002 | API 개발 일정 지연 | 상 | 중 | Mock API(MSW)로 병행 개발 |  |
| RSK-003 | 구·신 화면 병행 운영 중 세션 공유 문제 | 중 | 중 | 세션/토큰 공유 방식 사전 결정 |  |
| RSK-004 | JSP에 흩어진 SQL·트랜잭션 처리가 백엔드 전환 때 누락됨 | 상 | 하 | 5.1 탐지 결과 0건 — Mapper/서비스 계층 재사용, 5.3 CRUD 매트릭스로 교차 확인 |  |
| RSK-005 | 첨부파일 업로드/다운로드 호환(기존 파일 경로·권한) | 중 | 중 | 파일 API 공통화, 기존 첨부 데이터 다운로드 검증 |  |
| RSK-006 | 전자결재(결재선·상신·결재 후처리 sanctnAfterCall) 연계 누락 | 상 | 중 | 결재 공통 모듈 선행 전환, 결재 상태별 시나리오 테스트 |  |
| RSK-007 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_010204_01, CPW_010204_02, CPW_010204_03, CPW_010204_04, CPW_010204_05, CPW_010204_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_010204_01 | REQ-FN-CPW_010204_01-001 — 검색 조건(대상업무, 점검년월, ~, 상태, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_01 | REQ-FN-CPW_010204_01-002 — '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 계획명, 보고서 제목, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 대상업무, 점검년월, 계획명, 보고서 제목, 상태 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_01 | REQ-FN-CPW_010204_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/report/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_01 | REQ-FN-CPW_010204_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/report/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_01 | REQ-FN-CPW_010204_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_01 | REQ-SC-CPW_010204_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-001 — '표 #2' 목록에 구분, 항목내용, 결과, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-002 — 계획정보, 보고서 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획정보, 보고서 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/plan/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/report/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-005 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/report/insert.do, /cpca/report/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-006 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/report/insert.do, /cpca/report/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/report/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-008 — [추가] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/choise/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-009 — [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-010 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-BR-CPW_010204_02-013 — 필수 항목(보고서 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-SC-CPW_010204_02-014 — 버튼유형(COM_020) 권한에 따라 [검색, 목록, 임시저장, 결재요청, 삭제, 추가, 전체삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-015 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_02 | REQ-FN-CPW_010204_02-016 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-001 — '표 #2' 목록에 구분, 항목명, 결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-002 — 계획정보, 보고서 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-003 — [계획보기] 기능을 제공해야 한다 — 팝업 상세 조회 (/cpca/plan/popup/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/report/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/report/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/report/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/report/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-SC-CPW_010204_03-010 — 버튼유형(COM_020) 권한에 따라 [계획보기, 목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_03 | REQ-FN-CPW_010204_03-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_04 | REQ-FN-CPW_010204_04-001 — 검색 조건(대상업무, 점검년월, ~, 상태, 대상유형, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_04 | REQ-FN-CPW_010204_04-002 — '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 제출기간, 제목, 대상유형, 대상부서, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 대상업무, 점검년월, 제출기간,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_04 | REQ-FN-CPW_010204_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_04 | REQ-FN-CPW_010204_04-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_04 | REQ-FN-CPW_010204_04-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_04 | REQ-SC-CPW_010204_04-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_05 | REQ-FN-CPW_010204_05-001 — 검색 조건(대상업무, 점검년월, 대상유형, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_05 | REQ-FN-CPW_010204_05-002 — '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 제출기간, 제목, 대상유형, 대상부서, 결과보고여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_05 | REQ-FN-CPW_010204_05-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/plan/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_05 | REQ-FN-CPW_010204_05-004 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_05 | REQ-SC-CPW_010204_05-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-001 — '표 #1' 목록에 대상유형, 부서명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-002 — '표 #2' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-003 — '표 #3' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서, 항목명, 유형 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-004 — [전체선택] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-005 — [전체해제] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-006 — [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/targetdept/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-008 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/plan/insert.do, /cpca/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-009 — [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/plan/insert.do, /cpca/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-010 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-011 — [삭제] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/chkiem/ajaxListAll.do, /cpca/rptiem/ajaxListAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-SC-CPW_010204_07-015 — 버튼유형(COM_020) 권한에 따라 [전체선택, 전체해제, 추가, 목록, 임시저장, 확정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_07 | REQ-FN-CPW_010204_07-016 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-001 — '표 #1' 목록에 대상유형, 부서명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-002 — '표 #2' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-003 — '표 #3' 목록에 대상업무, 대분류, 중분류, 점검내용, 대상유형, 대상부서, 항목명, 유형 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/plan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-SC-CPW_010204_08-010 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_08 | REQ-FN-CPW_010204_08-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-001 — 검색 조건(검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-002 — '검색 결과 총 n 건' 목록에 구분, 항목내용 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-003 — '표 #2' 목록에 구분, 항목내용, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-004 — [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpca/retiem/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-006 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-FN-CPW_010204_09-007 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_09 | REQ-SC-CPW_010204_09-012 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-001 — 검색 조건(검색, 검색구분, 검색어)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-002 — '검색 결과 총 n 건' 목록에 구분, 항목내용, 사용여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-004 — [구분관리] 기능을 제공해야 한다 — 결과보고서항목 관리화면 (/cpca/retiem/mngRegist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/retiem/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpca/retiem/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-007 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-SC-CPW_010204_10-010 — 버튼유형(COM_020) 권한에 따라 [검색, 구분관리, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_10 | REQ-FN-CPW_010204_10-011 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_11 | REQ-FN-CPW_010204_11-001 — '표 #1' 목록에 구분명, 정렬번호, 사용여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_11 | REQ-FN-CPW_010204_11-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_11 | REQ-FN-CPW_010204_11-003 — [저장] 기능을 제공해야 한다 — 결과보고서항목 관리처리, 목록 조회 (/cpca/retiem/ajaxSaveList.do, /cpca/retiem/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_11 | REQ-FN-CPW_010204_11-004 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_11 | REQ-SC-CPW_010204_11-008 — 버튼유형(COM_020) 권한에 따라 [추가, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_12 | REQ-FN-CPW_010204_12-001 — 검색 조건(구분명)으로 자율점검 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_12 | REQ-FN-CPW_010204_12-002 — '검색 결과 총 n 건' 목록에 구분명, 정렬번호 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_12 | REQ-FN-CPW_010204_12-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/retiem/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_12 | REQ-FN-CPW_010204_12-004 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_12 | REQ-SC-CPW_010204_12-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-FN-CPW_010204_13-001 — 구분, 항목내용, 정렬번호, 사용여부 항목을 입력·수정해야 한다 (필수: 구분, 항목내용, 정렬번호, 사용여부). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-FN-CPW_010204_13-002 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/retiem/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-FN-CPW_010204_13-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-FN-CPW_010204_13-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-FN-CPW_010204_13-005 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpca/retiem/insert.do, /cpca/retiem/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-FN-CPW_010204_13-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/retiem/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-BR-CPW_010204_13-009 — 필수 항목(항목내용, 정렬번호, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_13 | REQ-SC-CPW_010204_13-010 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_14 | REQ-FN-CPW_010204_14-001 — 구분, 항목내용, 정렬번호, 사용여부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_14 | REQ-FN-CPW_010204_14-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/retiem/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_14 | REQ-FN-CPW_010204_14-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/retiem/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_14 | REQ-FN-CPW_010204_14-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/retiem/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_14 | REQ-FN-CPW_010204_14-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/retiem/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010204_14 | REQ-SC-CPW_010204_14-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

- [ ] 모든 요구사항 ID가 테스트 시나리오와 연결되어 있다
- [ ] 현행과 신규 화면의 조회 결과가 같다 (데이터 정합성)
- [ ] 권한별 노출·차단이 현행과 같다
- [ ] 현업 담당자가 검수에 서명했다

## 부록 A. JSP → React 변환 매핑표

| JSP / 현행 | React 대응 |
|---|---|
| <c:if>, <c:choose> | 조건부 렌더링 (&&, 삼항 연산자) |
| <c:forEach> | array.map() + key |
| ${model.attr} (EL) | API 응답 → state / props |
| <fmt:formatNumber>, <fmt:formatDate> | Intl.NumberFormat, date-fns/dayjs 유틸 |
| <spring:message> | i18n 라이브러리 (react-i18next) |
| <form:form>, form submit | React Hook Form + API 호출 |
| <jsp:include>, Tiles, SiteMesh | 레이아웃 컴포넌트, 공통 컴포넌트 |
| sessionScope, request.getAttribute | 사용자 정보 API + 전역 상태 |
| hidden 필드로 값 전달 | state, URL 파라미터 |
| window.open 팝업 + opener | 모달 컴포넌트 + 콜백 prop |
| location.href 이동 | useNavigate() / <Link> |
| $.ajax | fetch/axios + TanStack Query |
| jQuery DOM 조작 ($('#id').show()) | state 변경으로 다시 렌더링 |
| alert / confirm | Toast / 확인 모달 |
| 전역 JS 변수 | 컴포넌트 state, 전역 store |
| 서버 측 페이징 (page 파라미터) | API 페이징 + URL 쿼리 동기화 |
| 스크립틀릿 JDBC (Connection, PreparedStatement) | 백엔드 Controller → Service → Mapper + React에서 API 호출 |
| <sql:query>, <sql:update> | 백엔드 Mapper SQL + REST API |
| JSP 수동 commit() / rollback() | 백엔드 @Transactional |
| 처리 전용 JSP (xxx_proc.jsp) | 백엔드 POST/PUT/DELETE API + React 저장 후 화면 이동 |
| JSP 안의 코드→명칭 if문 변환 | 백엔드 응답에 명칭 포함, 또는 공통 코드 API |
| (본 시스템) goAction(url, form) — common.js | React Router 이동 / API 호출 후 navigate |
| (본 시스템) goAjax / goAjaxSubmit — common.js (동기 POST, JSON) | axios + TanStack Query (비동기) |
| (본 시스템) <ct:comm> 공통코드 커스텀 태그 | <CodeSelect group="..." /> + /api/codes/{group} |
| (본 시스템) goFindUserPopup / goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect 콜백 |
| (본 시스템) <validator:javascript> (Commons Validator) | Zod 스키마 + 서버 @Valid |
| (본 시스템) IncBtn 버튼유형(COM_020) 권한 제어 | useAuth() 훅 + <AuthButton btnType="..." /> |

## 부록 B. 코드 분석 체크리스트

**JSP 파일**

- [x] 상단 `<%@ page %>`, `<%@ taglib %>`, `<%@ include %>` 지시어 (Common.jsp 공통 taglib)
- [x] 스크립틀릿(`<% %>`, `<%= %>`)에 들어 있는 로직 — ⑤
- [x] JSTL·EL로 출력하는 모델 속성 목록 — ③, 4.2
- [x] 커스텀 태그(.tld: BITTag·BITMessage·BITFunction) 사용 여부 — ⑤
- [x] 권한·세션 분기 조건 — ⑤, 7.1
- [x] hidden 필드와 그 용도 — ③
- [x] 인라인 `<script>`와 onclick 같은 인라인 이벤트 — ④, ⑥
- [x] DB 직접 접근 코드 (5.1 탐지 기준의 키워드로 전체 검색) → 5장 — 0건
- [x] form action이 다른 JSP를 가리키는 경우의 DB 반영 로직 — 해당 없음(Controller 경유)

**JS 파일**

- [x] 이벤트 바인딩 목록 (인라인 onclick/onchange) — ④
- [x] Ajax 호출 URL·파라미터·성공/실패 처리 — ④, 4.1
- [x] 입력값 검증 함수 — 6.2
- [ ] 전역 변수와 공통 함수 의존성 (common.js goAction/goAjax 등 상세 동작은 공통 분석 필요)
- [ ] 외부 라이브러리와 버전 (jquery-1.11.3, bootstrap 3, zebra_datepicker 등 — 전체 목록 확정 필요)

**서버 측 (함께 확인)**

- [x] 컨트롤러 매핑, 모델에 담는 속성 — 2장, 4.1
- [ ] Interceptor·Filter의 권한·로그 처리 (context-security.xml, 메뉴 자원 권한 — 상세 확인 필요)
- [x] 서비스 계층의 비즈니스 규칙 — 6.1
- [x] 화면 전용 SQL(MyBatis mapper) 조회 조건 — 5.3, 5.4 Mapper XML 목록
