# JSP → React 전환 요구사항 정의서 — CPS_010308 사후관리 검토

> 근거: `blueit/docs/screen_analize.pdf` 4.12 내부통제 점검(현업(집행)부서) No.114 · 메뉴 ID CPS_010308 · 진입 URL `/cpoc/flpmnexmnt/list.do`  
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
| 포함 범위 | CPS_010308 메뉴(내부통제 점검 > 사무지도점검 > 사후관리 검토) 화면 JSP 5본: CpocFlpmnExmntList, CpocFlpmnExmntPopupList, CpocFlpmnExmntPopupView, CpocFlpmnExmntRegist, CpocFlpmnExmntView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사무지도조치결과 | 공통코드 CPW_215 — 완료, 완료예정, 해당없음 |
| 사무지도점검 상태 | 공통코드 CPW_212 — 작성, 회수, 결재진행, 결재반려, 승인요청, 승인반려, 이행조치, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_010308_01 | 사후관리 검토 목록 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp | /cpoc/flpmnexmnt/list.do, /cpoc/flpmnexmnt/search.do | CpocFlpmnExmntController.list(), CpocFlpmnExmntController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPS_010308_02 | 사후관리 검토 팝업 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp | /cpoc/flpmnexmnt/popup/list.do | CpocFlpmnExmntController.popupList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPS_010308_03 | 사후관리 검토 팝업 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp | /cpoc/flpmnexmnt/popup/view.do | CpocFlpmnExmntController.popupView() | 팝업 | N | 개선(모달) | 상 | 중 | 첨부파일 |
| CPS_010308_04 | 사후관리 검토 등록/수정 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp | /cpoc/flpmnexmnt/modify.do | CpocFlpmnExmntController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPS_010308_05 | 사후관리 검토 상세 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp | /cpoc/flpmnexmnt/view.do | CpocFlpmnExmntController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |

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
| /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp | 업무 공통 조각 화면(IncCpocPlanView) | 17 | <IncCpocPlanView /> |
| /WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp | 업무 공통 조각 화면(IncCpocResultView) | 10 | <IncCpocResultView /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPS_010308_01] 사후관리 검토 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010308_01 / 사후관리 검토 목록 |
| JSP 경로 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp (118 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpoc/flpmnexmnt/list.do); CpocFlpmnExmntController.list → /cpoc/flpmnexmnt/list.do; CpocFlpmnExmntController.list → /cpoc/flpmnexmnt/search.do |
| 호출 파라미터 | planId, flmgDeptId |
| 화면 목적 | 현업(집행)부서 담당자가 사후관리 검토 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 점검기간, ~, 완료여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L9-L52 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(10개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}','${r.flpmnComptAt}'); | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L53-L100 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L101 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L45 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchChkYm | 텍스트 | N | - | - | ${cpocFlpmnExmntVO.srchChkYm} | - | 검색 조건 · L13 |
| 2 | 점검기간 | srchChkBgnde | 날짜 | N | - | date | ${cpocFlpmnExmntVO.srchChkBgnde} | - | 검색 조건 · L18 |
| 3 | ~ | srchChkEndde | 날짜 | N | - | date | ${cpocFlpmnExmntVO.srchChkEndde} | - | 검색 조건 · L20 |
| 4 | 완료여부 | srchFlpmnComptAt | 선택(콤보) | N | 전체 | - | ${cpocFlpmnExmntVO.srchFlpmnComptAt} | 고정 옵션 | 검색 조건 · L25 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 점검결과제목 | - | ${cpocFlpmnExmntVO.srchTy} | 고정 옵션 | 검색 조건 · L35 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocFlpmnExmntVO.srchWrd} | - | 검색 조건 · L41 |
| 7 | 점검년월 | chkYm | 출력(그리드) | - | - | - | ${list[].chkYm} | - | 목록 표 #1 L53 · 정렬키 CHK_YM |
| 8 | 점검결과제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L53 · 정렬키 RESULT_SJ |
| 9 | 점검기간 | chkBgnde | 출력(그리드) | - | - | - | ${list[].chkBgnde} | - | 목록 표 #1 L53 · 정렬키 CHK_BGNDE, CHK_ENDDE |
| 10 | 사후관리대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${list[].flpmnDeptNm} | - | 목록 표 #1 L53 · 정렬키 FLPMN_DEPT_NM_SUM |
| 11 | 사후관리 | flpmnCompCnt | 출력(그리드) | - | - | - | ${list[].flpmnCompCnt} | - | 목록 표 #1 L53 |
| 12 | 완료여부 | flpmnAprqCnt | 출력(그리드) | - | - | - | ${list[].flpmnAprqCnt} | - | 목록 표 #1 L53 · 정렬키 FLPMN_COMPT_AT |
| 13 | 완료 | flpmnNorqCnt | 출력(그리드) | - | - | - | ${list[].flpmnNorqCnt} | - | 목록 표 #1 L53 · 정렬키 FLPMN_COMP_CNT |
| 14 | 승인요청 | flpmnAllCnt | 출력(그리드) | - | - | - | ${list[].flpmnAllCnt} | - | 목록 표 #1 L53 · 정렬키 FLPMN_APRQ_CNT |
| 15 | 미제출 | flpmnComptAtNm | 출력(그리드) | - | - | - | ${list[].flpmnComptAtNm} | - | 목록 표 #1 L53 · 정렬키 FLPMN_NORQ_CNT |
| 16 | 전체 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L53 · 정렬키 FLPMN_ALL_CNT |
| 17 | planId | planId | hidden | - | - | - | ${cpocFlpmnExmntVO.planId} | - | 화면 간 전달 값 · L6 |
| 18 | flmgDeptId | flmgDeptId | hidden | - | - | - | ${cpocFlpmnExmntVO.flmgDeptId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpoc/flpmnexmnt/search.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L45 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpoc/flpmnexmnt/view.do / fn_view | 페이지 이동(새로고침) | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L53 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.flpmnDeptCnt - 1 > 0}"> | 조건부 표시 — r.flpmnDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L91 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L86 |
| <spring:message> | 다국어 메시지 키 23건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpocFlpmnExmntVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (planId, flmgDeptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L101 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L45 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L101 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L71 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L13 |

화면 스크립트 함수: `fn_view()` L107

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocFlpmnExmntView (/cpoc/flpmnexmnt/view.do) | 이동 | planId, flmgDeptId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocFlpmnExmntRegist (/cpoc/flpmnexmnt/modify.do) | 이동 | planId, flmgDeptId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010308_01-001 | FN | 검색 조건(점검년월, 점검기간, ~, 완료여부, 검색구분, 검색어)으로 사후관리 검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_010308_01-002 | FN | '검색 결과 총 n 건' 목록에 점검년월, 점검결과제목, 점검기간, 사후관리대상부서, 사후관리, 완료여부, 완료, 승인요청, 미제출, 전체 컬럼을 표시해야 한다 (정렬: 점검년월, 점검결과제목, 점검기간, 사후관리대상부서, 완료여부, 완료, 승인요청, 미제출, 전체) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010308_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/flpmnexmnt/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010308_01-004 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPS_010308_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_010308_01-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpoc/flpmnexmnt/list.do, /cpoc/flpmnexmnt/search.do, /goPagination.do, /cpoc/flpmnexmnt/view.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010308_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPS_010308_02] 사후관리 검토 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010308_02 / 사후관리 검토 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp (362 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpocFlpmnExmntController.popupList → /cpoc/flpmnexmnt/popup/list.do |
| 호출 파라미터 | planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, flpmnDeptNm, flpmnDeptCnt, flpmnDeptNmSum, flpmnAllCnt |
| 화면 목적 | 현업(집행)부서 담당자가 사후관리 검토 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 점검기간, ~, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L8-L46 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L47-L106 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L111-L124 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L107 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L35-L172 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchChkYm | 텍스트 | N | - | - | ${cpocFlpmnExmntVO.srchChkYm} | - | 검색 조건 · L12 |
| 2 | 점검기간 | srchChkBgnde | 날짜 | N | - | date | ${cpocFlpmnExmntVO.srchChkBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchChkEndde | 날짜 | N | - | date | ${cpocFlpmnExmntVO.srchChkEndde} | - | 검색 조건 · L19 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 점검결과제목 | - | ${cpocFlpmnExmntVO.srchTy} | 고정 옵션 | 검색 조건 · L25 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocFlpmnExmntVO.srchWrd} | - | 검색 조건 · L32 |
| 6 | 선택(체크박스) | planId | 출력(그리드) | - | - | - | ${list[].planId} | - | 목록 표 #1 L47 |
| 7 | 보고부서 | reprtDeptNm | 출력(그리드) | - | - | - | ${list[].reprtDeptNm} | - | 목록 표 #1 L47 |
| 8 | 점검년월 | chkYm | 출력(그리드) | - | - | - | ${list[].chkYm} | - | 목록 표 #1 L47 |
| 9 | 점검결과제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L47 |
| 10 | 점검기간 | chkBgnde | 출력(그리드) | - | - | - | ${list[].chkBgnde} | - | 목록 표 #1 L47 |
| 11 | 사후관리대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${list[].flpmnDeptNm} | - | 목록 표 #1 L47 |
| 12 | 사후관리건수 | flpmnAllCnt | 출력(그리드) | - | - | - | ${list[].flpmnAllCnt} | - | 목록 표 #1 L47 |
| 13 | 선택된 리스트 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L111 |
| 14 | planId | planId | hidden | - | - | - | ${cpocFlpmnExmntVO.planId} | - | 화면 간 전달 값 · L87 |
| 15 | reprtDeptNm | reprtDeptNm | hidden | - | - | - | ${cpocFlpmnExmntVO.reprtDeptNm} | - | 화면 간 전달 값 · L88 |
| 16 | chkYm | chkYm | hidden | - | - | - | ${cpocFlpmnExmntVO.chkYm} | - | 화면 간 전달 값 · L89 |
| 17 | resultSj | resultSj | hidden | - | - | - | ${cpocFlpmnExmntVO.resultSj} | - | 화면 간 전달 값 · L90 |
| 18 | chkBgnde | chkBgnde | hidden | - | - | - | ${cpocFlpmnExmntVO.chkBgnde} | - | 화면 간 전달 값 · L91 |
| 19 | chkEndde | chkEndde | hidden | - | - | - | ${cpocFlpmnExmntVO.chkEndde} | - | 화면 간 전달 값 · L92 |
| 20 | flpmnDeptNm | flpmnDeptNm | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnDeptNm} | - | 화면 간 전달 값 · L93 |
| 21 | flpmnDeptCnt | flpmnDeptCnt | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnDeptCnt} | - | 화면 간 전달 값 · L94 |
| 22 | flpmnDeptNmSum | flpmnDeptNmSum | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnDeptNmSum} | - | 화면 간 전달 값 · L95 |
| 23 | flpmnAllCnt | flpmnAllCnt | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnAllCnt} | - | 화면 간 전달 값 · L96 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpoc/flpmnexmnt/popup/ajaxList.do / fn_selected | 부모창 콜백 후 닫기 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L35, cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L186 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L43, cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L248 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L172, cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L310 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L47 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.flpmnDeptCnt - 1 > 0}"> | 조건부 표시 — r.flpmnDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L101 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocFlpmnExmntVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 10건 (planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, flpmnDeptNm, flpmnDeptCnt, flpmnDeptNmSum, flpmnAllCnt) | 화면 간 키·상태 전달 | state / URL 파라미터 | L87 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L107 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L188 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L107 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L266 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L346 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L207 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L64 |

화면 스크립트 함수: `fn_search()` L181, `fn_selected()` L186, `fn_setData()` L202, `fn_selectedCheck()` L238, `fn_choice()` L248, `fn_selectedInfo()` L273, `fn_removeRow()` L310, `fn_mapCheck()` L316, `fn_checkbox()` L324, `fn_checkRow()` L334, `fn_selectedReset()` L341

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 팝업 비동기 목록 조회 (/cpoc/flpmnexmnt/popup/ajaxList.do) | 호출 | planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, flpmnDeptNm, flpmnDeptCnt, flpmnDeptNmSum, flpmnAllCnt | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setFlpmnDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010308_02-001 | FN | 검색 조건(점검년월, 점검기간, ~, 검색구분, 검색어)으로 사후관리 검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_010308_02-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 보고부서, 점검년월, 점검결과제목, 점검기간, 사후관리대상부서, 사후관리건수 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010308_02-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010308_02-004 | FN | [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpoc/flpmnexmnt/popup/ajaxList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010308_02-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010308_02-006 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-CPS_010308_02-007 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_010308_02-008 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPS_010308_02-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_010308_02-010 | DT | 화면에서 사용하는 서버 요청 3건(/cpoc/flpmnexmnt/popup/list.do, /goPagination.do, /cpoc/flpmnexmnt/popup/ajaxList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010308_02-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPS_010308_03] 사후관리 검토 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010308_03 / 사후관리 검토 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp (189 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocFlpmnExmntController.popupView → /cpoc/flpmnexmnt/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 사후관리 검토 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(8개 컬럼) | - | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L31-L95 |
| 목록 영역 — 표 #2 | 그리드(9개 컬럼) | - | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L103-L168 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L68 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L85 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L145 |
| 버튼 영역 | 접기/펼치기 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L12-L21 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flmgDeptNm} | - | 목록 표 #1 L31 |
| 2 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flmgSeqNo} | - | 목록 표 #1 L31 |
| 3 | 보완조치 요구내용 | flmgRequstCn | 출력(그리드) | - | - | - | ${flpmndlist[].flmgRequstCn} | - | 목록 표 #1 L31 |
| 4 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgUnityId} | - | 목록 표 #1 L31 |
| 5 | 조치결과 | flmgDeptId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgDeptId} | - | 목록 표 #1 L31 |
| 6 | 조치일자 | flmgManagtDe | 출력(그리드) | - | - | - | ${flpmndlist[].flmgManagtDe} | - | 목록 표 #1 L31 |
| 7 | 조치결과내용 | flmgManagtResultCn | 출력(그리드) | - | - | - | ${flpmndlist[].flmgManagtResultCn} | - | 목록 표 #1 L31 |
| 8 | 증적파일 | flmgResultUnityId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgResultUnityId} | - | 목록 표 #1 L31 |
| 9 | 점검대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnDeptNm} | - | 목록 표 #2 L103 |
| 10 | 번호 | flpmnSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSeqNo} | - | 목록 표 #2 L103 |
| 11 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flpmndlist[].managtDe} | - | 목록 표 #2 L103 |
| 12 | 사후조치결과 | managtCn | 출력(그리드) | - | - | - | ${flpmndlist[].managtCn} | - | 목록 표 #2 L103 |
| 13 | 증적파일 | unityId | 출력(그리드) | - | - | - | ${flpmndlist[].unityId} | - | 목록 표 #2 L103 |
| 14 | 조치상태 | flpmnSttusCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdNm} | - | 목록 표 #2 L103 |
| 15 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flpmndlist[].exmntCn} | - | 목록 표 #2 L103 |
| 16 | 검토결과 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #2 L103 |
| 17 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flpmndlist[].exmntDt} | - | 목록 표 #2 L103 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L12 |
| 2 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp:L21 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L158 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L159 |
| JSTL <c:forEach> | <c:forEach items="${flpmndlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L55 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="flmgResultCdId_${r.flmgDeptId}_${r.flmgSeqNo}" queryKey="selectCodeList" paramVal="CPW_215"> | 공통코드 CPW_215(사무지도조치결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_215" /> + /api/codes/CPW_215 | L75 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L68 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L85 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L145 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L15 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocResultView)) | <IncCpocResultView /> | L24 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L178 |

화면 스크립트 함수: `fn_chkResultViewPopup()` L175, `fn_edcResultViewPopup()` L182

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010308_03-001 | FN | '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010308_03-002 | FN | '표 #2' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010308_03-003 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010308_03-004 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-UI-CPS_010308_03-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_010308_03-006 | DT | 화면에서 사용하는 서버 요청 4건(/cpoc/flpmnexmnt/popup/view.do, /file/fileList.do, /cpoc/result/popup/chkView.do, /cpoc/result/popup/edcView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010308_03-007 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_010308_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010308_03-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.4 [CPS_010308_04] 사후관리 검토 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010308_04 / 사후관리 검토 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp (283 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocFlpmnExmntController.modify → /cpoc/flpmnexmnt/modify.do |
| 호출 파라미터 | planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn |
| 화면 목적 | 현업(집행)부서 담당자가 사후관리 검토 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(8개 컬럼) | - | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L37-L101 |
| 목록 영역 — 표 #2 | 그리드(10개 컬럼), 체크박스 | - | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L114-L202 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L74 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L91 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L171 |
| 버튼 영역 | 접기/펼치기, 알림, 목록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L18-L206 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flmgDeptNm} | - | 목록 표 #1 L37 |
| 2 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flmgSeqNo} | - | 목록 표 #1 L37 |
| 3 | 보완조치 요구내용 | flmgRequstCn | 출력(그리드) | - | - | - | ${flpmndlist[].flmgRequstCn} | - | 목록 표 #1 L37 |
| 4 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgUnityId} | - | 목록 표 #1 L37 |
| 5 | 조치결과 | flmgResultCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flmgResultCdNm} | - | 목록 표 #1 L37 |
| 6 | 조치일자 | flmgManagtDe | 출력(그리드) | - | - | - | ${flpmndlist[].flmgManagtDe} | - | 목록 표 #1 L37 |
| 7 | 조치결과내용 | flmgManagtResultCn | 출력(그리드) | - | - | - | ${flpmndlist[].flmgManagtResultCn} | - | 목록 표 #1 L37 |
| 8 | 증적파일 | flmgResultUnityId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgResultUnityId} | - | 목록 표 #1 L37 |
| 9 | 알림 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #2 L114 |
| 10 | 점검대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnDeptNm} | - | 목록 표 #2 L114 |
| 11 | 번호 | flpmnSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSeqNo} | - | 목록 표 #2 L114 |
| 12 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flpmndlist[].managtDe} | - | 목록 표 #2 L114 |
| 13 | 사후조치결과 | managtCn | 출력(그리드) | - | - | - | ${flpmndlist[].managtCn} | - | 목록 표 #2 L114 |
| 14 | 증적파일 | unityId | 출력(그리드) | - | - | - | ${flpmndlist[].unityId} | - | 목록 표 #2 L114 |
| 15 | 조치상태 | flpmnSttusCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdNm} | - | 목록 표 #2 L114 |
| 16 | 검토의견 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #2 L114 |
| 17 | 검토결과 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #2 L114 |
| 18 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flpmndlist[].exmntDt} | - | 목록 표 #2 L114 |
| 19 | planId | planId | hidden | - | - | - | ${cpocFlpmnExmntVO.planId} | - | 화면 간 전달 값 · L6 |
| 20 | flpmnDeptId | flpmnDeptId | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnDeptId} | - | 화면 간 전달 값 · L7 |
| 21 | flpmnSeqNo | flpmnSeqNo | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnSeqNo} | - | 화면 간 전달 값 · L8 |
| 22 | flpmnSttusCdId | flpmnSttusCdId | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnSttusCdId} | - | 화면 간 전달 값 · L9 |
| 23 | exmntCn | exmntCn | hidden | - | - | - | ${cpocFlpmnExmntVO.exmntCn} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L18 |
| 2 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L27 |
| 3 | 알림 | click | 비동기 처리(ajaxTrsmSend) | Ajax POST(동기, JSON) | /cpoc/flpmnexmnt/ajaxTrsmSend.do / fn_trsmSend | 응답(JSON) 처리 후 화면 갱신 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L109, cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L228 |
| 4 | 알림 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L129 |
| 5 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/flpmnexmnt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L206 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpocFlpmnExmntVO.flpmnComptAt != 'Y'}"> | 조건부 표시 — cpocFlpmnExmntVO.flpmnComptAt != 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L108 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId != 'CPW_212_005'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId != 'CPW_212_005'(승인요청) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L181 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L190 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L191 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.flpmnSttusCdId == 'CPW_212_005' \|\| r.flpmnSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_005'(승인요청) \|\| r.flpmnSttusCdId == 'CPW_212_008'(완료) | 삼항 연산자/switch 렌더링 | L147 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.flpmnSttusCdId == 'CPW_212_005'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_005'(승인요청) | 삼항 연산자/switch 렌더링 | L185 |
| JSTL <c:forEach> | <c:forEach items="${flpmndlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L61 |
| <spring:message> | 다국어 메시지 키 36건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpocFlpmnExmntVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 5건 (planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L74 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L91 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L171 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L21 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocResultView)) | <IncCpocResultView /> | L30 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L206 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L241 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L261 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L230 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L217 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L129 |

화면 스크립트 함수: `fn_chkResultViewPopup()` L214, `fn_edcResultViewPopup()` L221, `fn_trsmSend()` L228, `fn_confmSave()` L247

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxTrsmSend) (/cpoc/flpmnexmnt/ajaxTrsmSend.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CpocFlpmnExmntList (/cpoc/flpmnexmnt/list.do) | 이동 | planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cpoc/flpmnexmnt/update.do) | 처리 | planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010308_04-001 | FN | '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010308_04-002 | FN | '표 #2' 목록에 알림, 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010308_04-003 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010308_04-004 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010308_04-005 | FN | [알림] 기능을 제공해야 한다 — 비동기 처리(ajaxTrsmSend) (/cpoc/flpmnexmnt/ajaxTrsmSend.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010308_04-006 | FN | [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CPS_010308_04-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/flpmnexmnt/list.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPS_010308_04-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPS_010308_04-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_010308_04-010 | DT | 화면에서 사용하는 서버 요청 7건(/cpoc/flpmnexmnt/modify.do, /file/fileList.do, /cpoc/flpmnexmnt/list.do, /cpoc/result/popup/chkView.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010308_04-011 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_010308_04-012 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 알림, 목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010308_04-013 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.5 [CPS_010308_05] 사후관리 검토 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010308_05 / 사후관리 검토 상세 |
| JSP 경로 | /WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp (200 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocFlpmnExmntController.view → /cpoc/flpmnexmnt/view.do |
| 호출 파라미터 | planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn |
| 화면 목적 | 현업(집행)부서 담당자가 사후관리 검토 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(8개 컬럼) | - | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L37-L101 |
| 목록 영역 — 표 #2 | 그리드(9개 컬럼) | - | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L109-L174 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L74 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L91 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L151 |
| 버튼 영역 | 접기/펼치기, 목록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L18-L178 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flmgDeptNm} | - | 목록 표 #1 L37 |
| 2 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flmgSeqNo} | - | 목록 표 #1 L37 |
| 3 | 보완조치 요구내용 | flmgRequstCn | 출력(그리드) | - | - | - | ${flpmndlist[].flmgRequstCn} | - | 목록 표 #1 L37 |
| 4 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgUnityId} | - | 목록 표 #1 L37 |
| 5 | 조치결과 | flmgResultCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flmgResultCdNm} | - | 목록 표 #1 L37 |
| 6 | 조치일자 | flmgManagtDe | 출력(그리드) | - | - | - | ${flpmndlist[].flmgManagtDe} | - | 목록 표 #1 L37 |
| 7 | 조치결과내용 | flmgManagtResultCn | 출력(그리드) | - | - | - | ${flpmndlist[].flmgManagtResultCn} | - | 목록 표 #1 L37 |
| 8 | 증적파일 | flmgResultUnityId | 출력(그리드) | - | - | - | ${flpmndlist[].flmgResultUnityId} | - | 목록 표 #1 L37 |
| 9 | 점검대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnDeptNm} | - | 목록 표 #2 L109 |
| 10 | 번호 | flpmnSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSeqNo} | - | 목록 표 #2 L109 |
| 11 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flpmndlist[].managtDe} | - | 목록 표 #2 L109 |
| 12 | 사후조치결과 | managtCn | 출력(그리드) | - | - | - | ${flpmndlist[].managtCn} | - | 목록 표 #2 L109 |
| 13 | 증적파일 | unityId | 출력(그리드) | - | - | - | ${flpmndlist[].unityId} | - | 목록 표 #2 L109 |
| 14 | 조치상태 | flpmnSttusCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdNm} | - | 목록 표 #2 L109 |
| 15 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flpmndlist[].exmntCn} | - | 목록 표 #2 L109 |
| 16 | 검토결과 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #2 L109 |
| 17 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flpmndlist[].exmntDt} | - | 목록 표 #2 L109 |
| 18 | planId | planId | hidden | - | - | - | ${cpocFlpmnExmntVO.planId} | - | 화면 간 전달 값 · L6 |
| 19 | flpmnDeptId | flpmnDeptId | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnDeptId} | - | 화면 간 전달 값 · L7 |
| 20 | flpmnSeqNo | flpmnSeqNo | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnSeqNo} | - | 화면 간 전달 값 · L8 |
| 21 | flpmnSttusCdId | flpmnSttusCdId | hidden | - | - | - | ${cpocFlpmnExmntVO.flpmnSttusCdId} | - | 화면 간 전달 값 · L9 |
| 22 | exmntCn | exmntCn | hidden | - | - | - | ${cpocFlpmnExmntVO.exmntCn} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L18 |
| 2 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L27 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/flpmnexmnt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp:L178 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L164 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L165 |
| JSTL <c:forEach> | <c:forEach items="${flpmndlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L61 |
| <spring:message> | 다국어 메시지 키 26건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpocFlpmnExmntVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 5건 (planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L74 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L91 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L151 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L21 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocResultView)) | <IncCpocResultView /> | L30 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L178 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L189 |

화면 스크립트 함수: `fn_chkResultViewPopup()` L186, `fn_edcResultViewPopup()` L193

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocFlpmnExmntList (/cpoc/flpmnexmnt/list.do) | 이동 | planId, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn | 페이지 이동(form submit) | React: navigate(route, state) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010308_05-001 | FN | '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010308_05-002 | FN | '표 #2' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010308_05-003 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010308_05-004 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010308_05-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/flpmnexmnt/list.do). | 유지 | 상 | ④-3 |
| REQ-DT-CPS_010308_05-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpoc/flpmnexmnt/view.do, /file/fileList.do, /cpoc/flpmnexmnt/list.do, /cpoc/result/popup/chkView.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010308_05-007 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_010308_05-008 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010308_05-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_010308_01 | /cpoc/flpmnexmnt/list.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnComptAt, srchTy, srchWrd | ModelAndView → CpocFlpmnExmntList | CpocFlpmnExmntController.list (GenericController) | 목록 조회 |
| 2 | CPS_010308_01 | /cpoc/flpmnexmnt/search.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnComptAt, srchTy, srchWrd | ModelAndView → CpocFlpmnExmntList | CpocFlpmnExmntController.list (GenericController) | 목록 조회 |
| 3 | CPS_010308_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CPS_010308_01 | /cpoc/flpmnexmnt/view.do | POST | form submit(POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnComptAt, srchTy, srchWrd | ModelAndView → CpocFlpmnExmntView | CpocFlpmnExmntController.view (GenericController) | 상세 조회 |
| 5 | CPS_010308_01 | /cpoc/flpmnexmnt/modify.do | POST | form submit(POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnComptAt, srchTy, srchWrd | ModelAndView → CpocFlpmnExmntRegist | CpocFlpmnExmntController.modify (GenericController) | 수정 화면 |
| 6 | CPS_010308_02 | /cpoc/flpmnexmnt/popup/list.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchTy, srchWrd | ModelAndView → CpocFlpmnExmntPopupList | CpocFlpmnExmntController.popupList | 팝업 목록 조회 |
| 7 | CPS_010308_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 8 | CPS_010308_02 | /cpoc/flpmnexmnt/popup/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchChkYm, srchChkBgnde, srchChkEndde, srchTy, srchWrd | JSON {resultCd, message, ...} | CpocFlpmnExmntController.ajaxList | 팝업 비동기 목록 조회 |
| 9 | CPS_010308_03 | /cpoc/flpmnexmnt/popup/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocFlpmnExmntPopupView | CpocFlpmnExmntController.popupView | 팝업 상세 조회 |
| 10 | CPS_010308_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 11 | CPS_010308_03 | /cpoc/result/popup/chkView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 12 | CPS_010308_03 | /cpoc/result/popup/edcView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |
| 13 | CPS_010308_04 | /cpoc/flpmnexmnt/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocFlpmnExmntRegist | CpocFlpmnExmntController.modify (GenericController) | 수정 화면 |
| 14 | CPS_010308_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 15 | CPS_010308_04 | /cpoc/flpmnexmnt/list.do | POST | form submit(POST) | - | ModelAndView → CpocFlpmnExmntList | CpocFlpmnExmntController.list (GenericController) | 목록 조회 |
| 16 | CPS_010308_04 | /cpoc/result/popup/chkView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 17 | CPS_010308_04 | /cpoc/result/popup/edcView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |
| 18 | CPS_010308_04 | /cpoc/flpmnexmnt/ajaxTrsmSend.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocFlpmnExmntController.ajaxTrsmSend | 비동기 처리(ajaxTrsmSend) |
| 19 | CPS_010308_04 | /cpoc/flpmnexmnt/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocFlpmnExmntController.update | 수정 처리 |
| 20 | CPS_010308_05 | /cpoc/flpmnexmnt/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocFlpmnExmntView | CpocFlpmnExmntController.view (GenericController) | 상세 조회 |
| 21 | CPS_010308_05 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 22 | CPS_010308_05 | /cpoc/flpmnexmnt/list.do | POST | form submit(POST) | - | ModelAndView → CpocFlpmnExmntList | CpocFlpmnExmntController.list (GenericController) | 목록 조회 |
| 23 | CPS_010308_05 | /cpoc/result/popup/chkView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 24 | CPS_010308_05 | /cpoc/result/popup/edcView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_010308_01 | list | /api/cpoc/flpmnexmnt | GET | ?srchChkYm&srchChkBgnde&srchChkEndde&srchFlpmnComptAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [chkYm, resultSj, chkBgnde, flpmnDeptNm, flpmnCompCnt, flpmnAprqCnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_010308_01 | /cpoc/flpmnexmnt/view.do | /api/cpoc/flpmnexmnt/{flmgDeptId} | GET | path: flmgDeptId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_02 | list | /api/cpoc/flpmnexmnt/popup | GET | ?srchChkYm&srchChkBgnde&srchChkEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planId, reprtDeptNm, chkYm, resultSj, chkBgnde, flpmnDeptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_010308_03 | /cpoc/flpmnexmnt/popup/view.do | /api/cpoc/flpmnexmnt/popup/{id} | GET | path: id | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_03 | /cpoc/result/popup/chkView.do | /api/cpoc/result/popup/chkView | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_03 | /cpoc/result/popup/edcView.do | /api/cpoc/result/popup/edcView | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_04 | cpocFlpmnExmntVO | /api/cpoc/flpmnexmnt/{flpmnDeptId} | GET | path: flpmnDeptId | { cpocFlpmnExmntVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_04 | /cpoc/flpmnexmnt/list.do | /api/cpoc/flpmnexmnt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_04 | /cpoc/result/popup/chkView.do | /api/cpoc/result/popup/chkView | POST | body: CpocFlpmnExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_04 | /cpoc/result/popup/edcView.do | /api/cpoc/result/popup/edcView | POST | body: CpocFlpmnExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_04 | /cpoc/flpmnexmnt/ajaxTrsmSend.do | /api/cpoc/flpmnexmnt/trsmSend | POST | body: CpocFlpmnExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_05 | cpocFlpmnExmntVO | /api/cpoc/flpmnexmnt/{flpmnDeptId} | GET | path: flpmnDeptId | { cpocFlpmnExmntVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_05 | /cpoc/flpmnexmnt/list.do | /api/cpoc/flpmnexmnt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_05 | /cpoc/result/popup/chkView.do | /api/cpoc/result/popup/chkView | POST | body: CpocFlpmnExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010308_05 | /cpoc/result/popup/edcView.do | /api/cpoc/result/popup/edcView | POST | body: CpocFlpmnExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_215 | 사무지도조치결과 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_215 | React Query, 세션 동안 유지 |
| CPW_212 | 사무지도점검 상태 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_212 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_010308_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010308_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010308_05 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 5본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPS_010308_01 | CPS_010308_02 | CPS_010308_03 | CPS_010308_04 | CPS_010308_05 | 비고 |
|---|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R | R |  |
| TB_CPOC_PLAN | 사무지도 점검계획 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPOC_PLAN_CHKDEPT | 사무지도 점검계획 점검대상부서 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_PLAN_EDUDEPT | 사무지도 점검계획 교육대상부서 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_PLAN_RPRT_CHKDEPT | 사무지도 점검계획 보고 점검대상부서 | R | R | R | R | R |  |
| TB_CPOC_RESULT | 사무지도 점검결과 | R, U | R, U | R, U | R, U | R, U |  |
| TB_CPOC_RESULT_CHKDEPT | 사무지도 점검결과 점검대상부서 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPOC_RESULT_CHKDEPT_CHRG | 사무지도 점검결과 점검대상부서 담당자 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_RESULT_EDUDEPT | 사무지도 점검결과 교육대상부서 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPOC_RESULT_EXPNS | 사무지도 점검결과 사용경비 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_RESULT_FLMG | 사무지도 점검결과 조치요구사항 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_RESULT_FLMGDTL | 사무지도 점검결과 조치요구사항 상세 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_RESULT_FLPMN | 사무지도 점검결과 사후관리 | R, U | R, U | R, U | R, U | R, U |  |
| TB_CPOC_RESULT_RPRT_CHKDEPT | 사무지도 점검결과 보고 점검대상부서 | R | R | R | R | R |  |
| TB_CPOC_RESULT_WORKSP | 사무지도 점검결과 근무지원현황 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_010308_01 | CpocFlpmnExmntController | CpocFlpmnExmntServiceImpl | CpocFlpmnExmntMapper | cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml |
| CPS_010308_02 | CpocFlpmnExmntController | CpocFlpmnExmntServiceImpl | CpocFlpmnExmntMapper | cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml |
| CPS_010308_03 | CpocFlpmnExmntController | CpocFlpmnExmntServiceImpl | CpocFlpmnExmntMapper | cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml |
| CPS_010308_04 | CpocFlpmnExmntController | CpocFlpmnExmntServiceImpl | CpocFlpmnExmntMapper | cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml |
| CPS_010308_05 | CpocFlpmnExmntController | CpocFlpmnExmntServiceImpl | CpocFlpmnExmntMapper | cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpoc/flpmnexmnt | GET | CpocFlpmnExmntController.list → CpocFlpmnExmntServiceImpl → CpocFlpmnExmntMapper | ?srchChkYm&srchChkBgnde&srchChkEndde&srchFlpmnComptAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [chkYm, resultSj, chkBgnde, flpmnDeptNm, flpmnCompCnt, flpmnAprqCnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/flpmnexmnt/{flmgDeptId} | GET | CpocFlpmnExmntController.view → CpocFlpmnExmntServiceImpl → CpocFlpmnExmntMapper | path: flmgDeptId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/flpmnexmnt/popup | GET | CpocFlpmnExmntController.popupList → CpocFlpmnExmntServiceImpl → CpocFlpmnExmntMapper | ?srchChkYm&srchChkBgnde&srchChkEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planId, reprtDeptNm, chkYm, resultSj, chkBgnde, flpmnDeptNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/flpmnexmnt/popup/{id} | GET | CpocFlpmnExmntController.popupView → CpocFlpmnExmntServiceImpl → CpocFlpmnExmntMapper | path: id | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkView | POST | CpocResultController.chkView → CpocResultServiceImpl → CpocResultMapper | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/edcView | POST | CpocResultController.edcView → CpocResultServiceImpl → CpocResultMapper | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/flpmnexmnt/{flpmnDeptId} | GET | CpocFlpmnExmntController.modify → CpocFlpmnExmntServiceImpl → CpocFlpmnExmntMapper | path: flpmnDeptId | { cpocFlpmnExmntVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/flpmnexmnt/trsmSend | POST | CpocFlpmnExmntController.ajaxTrsmSend → CpocFlpmnExmntServiceImpl → CpocFlpmnExmntMapper | body: CpocFlpmnExmntVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_010308_04 | 조건부 표시: cpocFlpmnExmntVO.flpmnComptAt != 'Y' 일 때 [알림] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L109 |
| BR-002 | 전 화면 | listFlpmnDept() — 조치요구사항 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L31 |
| BR-003 | 전 화면 | listFlpmnSelect() — 사후보고대상부서 선택 리스트(팝업) | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L37 |
| BR-004 | 전 화면 | selectFlpmnCompCnt() — 미처리건 수 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L72 |
| BR-005 | 전 화면 | trsmSend() — 메일발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L78 |
| BR-006 | 전 화면 | trsmTargetArr() — 메일발송 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L92 |
| BR-007 | 전 화면 | listChkDept() — 점검대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L116 |
| BR-008 | 전 화면 | listEdcDept() — 교육대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L121 |
| BR-009 | 전 화면 | listPlanSelect() — 계획보고부서 선택 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L126 |
| BR-010 | 전 화면 | listChkDept() — 점검대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L184 |
| BR-011 | 전 화면 | chkResultView() — 점검대상부서 점검결과 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L190 |
| BR-012 | 전 화면 | listChkDeptChrg() — 점검대상부서 담당자 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L196 |
| BR-013 | 전 화면 | listEdcDept() — 교육대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L202 |
| BR-014 | 전 화면 | edcResultView() — 교육대상부서 교육결과 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L208 |
| BR-015 | 전 화면 | listFlmgDept() — 조치요구사항 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L214 |
| BR-016 | 전 화면 | listWorkDept() — 근무지원 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L220 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| !getCheckboxAt("trsmArr") | 스크립트 검증 | 알림 대상을 선택하세요. | JS | Zod refine / 서버 검증 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L229 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 알림 대상을 선택하세요. | alert() → Toast | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L230 |
| MSG-002 | 확인 | 알림 전송하시겠습니까? | confirm() → 확인 모달 | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L233 |
| MSG-003 | 알림 | 검토의견을 입력해 주세요. | alert() → Toast | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L258 |
| MSG-004 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 전송중 실패하였습니다. (common.msg.trsm.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 정상적으로 전송되었습니다. (common.msg.trsm.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 사후관리 (cpw.cpoc.flpmnInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사무점검 사후관리 검토 목록 (/cpoc/flpmnexmnt/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010308_01 |
| 사무점검 사후관리 검토 검색 (/cpoc/flpmnexmnt/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010308_02 |
| 사무점검 사후관리 검토 상세조회 (/cpoc/flpmnexmnt/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_010308_03 |
| 사무점검 사후관리 검토 수정화면 (/cpoc/flpmnexmnt/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_010308_04 |
| 사무점검 사후관리 검토 수정처리 (/cpoc/flpmnexmnt/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_010308_05 |
| 사무점검 사후관리 검토 엑셀다운 (/cpoc/flpmnexmnt/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_010308_06 |
| 사무점검 사후관리 검토 팝업 조회 (/cpoc/flpmnexmnt/popup/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010308_07 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 92곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planId, flmgDeptId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, flpmnDeptNm, flpmnDeptCnt, flpmnDeptNmSum, flpmnAllCnt, flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn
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
| CPS_010308_01 | /cpoc/flpmnexmnt/list.do, /cpoc/flpmnexmnt/search.do | /cpoc/flpmnexmnt | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010308_02 | /cpoc/flpmnexmnt/popup/list.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010308_03 | /cpoc/flpmnexmnt/popup/view.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010308_04 | /cpoc/flpmnexmnt/modify.do | /cpoc/flpmnexmnt/new , /cpoc/flpmnexmnt/:flpmnDeptId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010308_05 | /cpoc/flpmnexmnt/view.do | /cpoc/flpmnexmnt/:flpmnDeptId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_010308_01, CPS_010308_02 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_010308_01, CPS_010308_02, CPS_010308_03, CPS_010308_04, CPS_010308_05 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_010308_01, CPS_010308_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_010308_01, CPS_010308_02, CPS_010308_03, CPS_010308_04, CPS_010308_05 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_010308_03 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPS_010308_02, CPS_010308_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_010308_04 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_010308_03, CPS_010308_04, CPS_010308_05 |  |
| 업무 | <CpocFlpmnExmntList /> | cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp | CPS_010308_01 | 목록 |
| 업무 | <CpocFlpmnExmntPopupList /> | cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp | CPS_010308_02 | 팝업 |
| 업무 | <CpocFlpmnExmntPopupView /> | cpoc/flpmnexmnt/CpocFlpmnExmntPopupView.jsp | CPS_010308_03 | 팝업 |
| 업무 | <CpocFlpmnExmntRegist /> | cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp | CPS_010308_04 | 등록·수정 |
| 업무 | <CpocFlpmnExmntView /> | cpoc/flpmnexmnt/CpocFlpmnExmntView.jsp | CPS_010308_05 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_010308_01, CPS_010308_04, CPS_010308_05 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_010308_01, CPS_010308_04, CPS_010308_05 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_010308_02, CPS_010308_03 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPS_010308_02, CPS_010308_04 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPS_010308_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| RSK-006 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_010308_01, CPS_010308_02, CPS_010308_03, CPS_010308_04, CPS_010308_05 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_010308_01 | REQ-FN-CPS_010308_01-001 — 검색 조건(점검년월, 점검기간, ~, 완료여부, 검색구분, 검색어)으로 사후관리 검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_01 | REQ-FN-CPS_010308_01-002 — '검색 결과 총 n 건' 목록에 점검년월, 점검결과제목, 점검기간, 사후관리대상부서, 사후관리, 완료여부, 완료, 승인요청, 미제출, 전체 컬럼을 표시해야 한다 (정렬: 점검년월, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_01 | REQ-FN-CPS_010308_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/flpmnexmnt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_01 | REQ-FN-CPS_010308_01-004 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_01 | REQ-SC-CPS_010308_01-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-001 — 검색 조건(점검년월, 점검기간, ~, 검색구분, 검색어)으로 사후관리 검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 보고부서, 점검년월, 점검결과제목, 점검기간, 사후관리대상부서, 사후관리건수 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-004 — [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpoc/flpmnexmnt/popup/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-006 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-FN-CPS_010308_02-007 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_02 | REQ-SC-CPS_010308_02-011 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-FN-CPS_010308_03-001 — '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-FN-CPS_010308_03-002 — '표 #2' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-FN-CPS_010308_03-003 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-FN-CPS_010308_03-004 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-BR-CPS_010308_03-007 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-SC-CPS_010308_03-008 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_03 | REQ-FN-CPS_010308_03-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-001 — '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-002 — '표 #2' 목록에 알림, 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-003 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-004 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-005 — [알림] 기능을 제공해야 한다 — 비동기 처리(ajaxTrsmSend) (/cpoc/flpmnexmnt/ajaxTrsmSend.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-006 — [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/flpmnexmnt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-BR-CPS_010308_04-011 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-SC-CPS_010308_04-012 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 알림, 목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_04 | REQ-FN-CPS_010308_04-013 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-FN-CPS_010308_05-001 — '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-FN-CPS_010308_05-002 — '표 #2' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-FN-CPS_010308_05-003 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-FN-CPS_010308_05-004 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-FN-CPS_010308_05-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/flpmnexmnt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-BR-CPS_010308_05-007 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-SC-CPS_010308_05-008 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010308_05 | REQ-FN-CPS_010308_05-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
