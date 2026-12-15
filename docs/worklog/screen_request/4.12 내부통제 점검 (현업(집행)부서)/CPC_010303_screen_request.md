# JSP → React 전환 요구사항 정의서 — CPC_010303 사무점검 계획

> 근거: `blueit/docs/screen_analize.pdf` 4.12 내부통제 점검(현업(집행)부서) No.109 · 메뉴 ID CPC_010303 · 진입 URL `/cpoc/planrprt/list.do`  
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
| 포함 범위 | CPC_010303 메뉴(내부통제 점검 > 사무지도점검 > 사무점검 계획) 화면 JSP 8본: CpocPlanRprtList, CpocPlanRprtRegist, CpocPlanRprtView, CpocPlanList, CpocPlanPopupList, CpocPlanPopupView, CpocPlanRegist, CpocPlanView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사무지도점검 상태 | 공통코드 CPW_212 — 작성, 회수, 결재진행, 결재반려, 승인요청, 승인반려, 이행조치, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPC_010303_01 | 사무점검 계획 목록 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtList.jsp | /cpoc/planrprt/list.do, /cpoc/planrprt/search.do | CpocPlanRprtController.list(), CpocPlanRprtController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPC_010303_02 | 사무점검 계획 등록/수정 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtRegist.jsp | /cpoc/planrprt/regist.do, /cpoc/planrprt/modify.do | CpocPlanRprtController.regist(), CpocPlanRprtController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPC_010303_03 | 사무점검 계획 상세 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtView.jsp | /cpoc/planrprt/view.do | CpocPlanRprtController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |
| CPC_010303_04 | 사무점검 계획 목록 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/plan/CpocPlanList.jsp | /cpoc/plan/list.do, /cpoc/plan/search.do | CpocPlanController.list(), CpocPlanController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPC_010303_05 | 사무점검 계획 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/plan/CpocPlanPopupList.jsp | /cpoc/plan/popup/list.do, /cpoc/plan/popup/search.do | CpocPlanController.popupList(), CpocPlanController.popupList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPC_010303_06 | 사무점검 계획 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/plan/CpocPlanPopupView.jsp | /cpoc/plan/popup/view.do | CpocPlanController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPC_010303_07 | 사무점검 계획 등록/수정 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/plan/CpocPlanRegist.jsp | /cpoc/plan/regist.do, /cpoc/plan/modify.do | CpocPlanController.regist(), CpocPlanController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPC_010303_08 | 사무점검 계획 상세 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 | /WEB-INF/jsp/cpoc/plan/CpocPlanView.jsp | /cpoc/plan/view.do | CpocPlanController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |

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
| /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp | 업무 공통 조각 화면(IncCpocPlanView) | 17 | <IncCpocPlanView /> |

## 3. 화면 상세 분석

### 3.1 [CPC_010303_01] 사무점검 계획 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_01 / 사무점검 계획 목록 |
| JSP 경로 | /WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtList.jsp (98 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpoc/planrprt/list.do); CpocPlanRprtController.list → /cpoc/planrprt/list.do; CpocPlanRprtController.list → /cpoc/planrprt/search.do |
| 호출 파라미터 | planRprtId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년월, 점검계획기간, ~, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpoc/planrprt/CpocPlanRprtList.jsp:L8-L46 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(5개 컬럼), 페이징 | 행 클릭: fn_view('${r.planRprtId}','${r.sttusCdId}'); | cpoc/planrprt/CpocPlanRprtList.jsp:L54-L86 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/planrprt/CpocPlanRprtList.jsp:L87 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/planrprt/CpocPlanRprtList.jsp:L40-L49 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | srchPlanRprtYm | 텍스트 | N | - | - | ${cpocPlanRprtVO.srchPlanRprtYm} | - | 검색 조건 · L12 |
| 2 | 점검계획기간 | srchPlanRprtBgnde | 날짜 | N | - | date | ${cpocPlanRprtVO.srchPlanRprtBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchPlanRprtEndde | 날짜 | N | - | date | ${cpocPlanRprtVO.srchPlanRprtEndde} | - | 검색 조건 · L19 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpocPlanRprtVO.srchSttusCdId} | 공통코드 CPW_212(사무지도점검 상태) | 검색 조건 · L24 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 점검명 | - | ${cpocPlanRprtVO.srchTy} | 고정 옵션 | 검색 조건 · L30 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocPlanRprtVO.srchWrd} | - | 검색 조건 · L36 |
| 7 | 계획년월 | planRprtYm | 출력(그리드) | - | - | - | ${list[].planRprtYm} | - | 목록 표 #1 L54 · 정렬키 PLAN_RPRT_YM |
| 8 | 점검명 | planRprtSj | 출력(그리드) | - | - | - | ${list[].planRprtSj} | - | 목록 표 #1 L54 · 정렬키 PLAN_RPRT_SJ |
| 9 | 점검계획기간 | planRprtBgnde | 출력(그리드) | - | - | - | ${list[].planRprtBgnde} | - | 목록 표 #1 L54 · 정렬키 PLAN_RPRT_BGNDE, PLAN_RPRT_ENDDE |
| 10 | 점검대상부서 | planDeptNm | 출력(그리드) | - | - | - | ${list[].planDeptNm} | - | 목록 표 #1 L54 · 정렬키 PLAN_DEPT_NM_SUM |
| 11 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L54 · 정렬키 STTUS_CD_ID |
| 12 | planRprtId | planRprtId | hidden | - | - | - | ${cpocPlanRprtVO.planRprtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpoc/planrprt/search.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/planrprt/CpocPlanRprtList.jsp:L40 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpoc/planrprt/regist.do / goAction | 페이지 이동(새로고침) | cpoc/planrprt/CpocPlanRprtList.jsp:L49 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpoc/planrprt/view.do / fn_view | 페이지 이동(새로고침) | cpoc/planrprt/CpocPlanRprtList.jsp:L54 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.planDeptCnt - 1 > 0}"> | 조건부 표시 — r.planDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L81 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L76 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocPlanRprtVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planRprtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_212"> | 공통코드 CPW_212(사무지도점검 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_212" /> + /api/codes/CPW_212 | L24 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L87 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L40 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L87 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L68 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |

화면 스크립트 함수: `fn_view()` L93

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocPlanRprtRegist (/cpoc/planrprt/regist.do) | 이동 | planRprtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanRprtView (/cpoc/planrprt/view.do) | 이동 | planRprtId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_01-001 | FN | 검색 조건(계획년월, 점검계획기간, ~, 상태, 검색구분, 검색어)으로 사무점검 계획 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPC_010303_01-002 | FN | '검색 결과 총 n 건' 목록에 계획년월, 점검명, 점검계획기간, 점검대상부서, 상태 컬럼을 표시해야 한다 (정렬: 계획년월, 점검명, 점검계획기간, 점검대상부서, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/planrprt/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/planrprt/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPC_010303_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPC_010303_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPC_010303_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpoc/planrprt/list.do, /cpoc/planrprt/search.do, /cpoc/planrprt/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPC_010303_02] 사무점검 계획 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_02 / 사무점검 계획 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtRegist.jsp (232 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpocPlanRprtController.regist → /cpoc/planrprt/regist.do; CpocPlanRprtController.modify → /cpoc/planrprt/modify.do |
| 호출 파라미터 | planRprtId, sttusCdId, planIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_findPlanViewPopup('${r.planId}'); | cpoc/planrprt/CpocPlanRprtRegist.jsp:L21-L101 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L13 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L107 |
| 버튼 영역 | 추가, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L55-L137 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서 | reprtDeptNm | 출력(그리드) | - | - | - | ${plandlist[].reprtDeptNm} | - | 목록 표 #1 L21 |
| 2 | 계획년월 | planYm | 출력(그리드) | - | - | - | ${plandlist[].planYm} | - | 목록 표 #1 L21 |
| 3 | 점검계획기간 | planBgnde | 출력(그리드) | - | - | - | ${plandlist[].planBgnde} | - | 목록 표 #1 L21 |
| 4 | 점검대상부서 | planId | 출력(그리드) | - | - | - | ${plandlist[].planId} | - | 목록 표 #1 L21 |
| 5 | 교육대상부서 | planId | 출력(그리드) | - | - | - | ${plandlist[].planId} | - | 목록 표 #1 L21 |
| 6 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L21 |
| 7 | planRprtId | planRprtId | hidden | - | - | - | ${cpocPlanRprtVO.planRprtId} | - | 화면 간 전달 값 · L9 |
| 8 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpocPlanRprtVO.sttusCdId} | - | 화면 간 전달 값 · L10 |
| 9 | planIdArr | planIdArr | hidden | - | - | - | ${cpocPlanRprtVO.planIdArr} | - | 화면 간 전달 값 · L81 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpoc/plan/popup/list.do / fn_findPlanDeptPopup | 화면 내 처리 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L55, cpoc/planrprt/CpocPlanRprtRegist.jsp:L150 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/planrprt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/planrprt/CpocPlanRprtRegist.jsp:L117 |
| 3 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpoc/planrprt/insert.do, /cpoc/planrprt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/planrprt/CpocPlanRprtRegist.jsp:L118, cpoc/planrprt/CpocPlanRprtRegist.jsp:L195 |
| 4 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpoc/planrprt/insert.do, /cpoc/planrprt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/planrprt/CpocPlanRprtRegist.jsp:L119, cpoc/planrprt/CpocPlanRprtRegist.jsp:L195 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpoc/planrprt/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/planrprt/CpocPlanRprtRegist.jsp:L120 |
| 6 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L137 |
| 7 | 목록 행(표 #1) | click | 행 선택 → 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cpoc/plan/popup/view.do / fn_findPlanViewPopup | 화면 내 처리 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L21 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpocPlanRprtVO.planRprtId}"> | 데이터 존재 여부에 따른 표시 — empty cpocPlanRprtVO.planRprtId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L33 |
| JSTL <c:if> | <c:if test="${r.chkDeptCnt - 1 > 0}"> | 조건부 표시 — r.chkDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L90 |
| JSTL <c:if> | <c:if test="${r.edcDeptCnt - 1 > 0}"> | 조건부 표시 — r.edcDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L93 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L120 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L32 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ cpocPlanRprtVO.planRprtYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L33 |
| JSTL <c:forEach> | <c:forEach items="${plandlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L30 |
| <form:form> | <form:form commandName="cpocPlanRprtVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (planRprtId, sttusCdId, planIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L13 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L107 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpocPlanRprtVO" staticJavascript="false" xhtml="true" cdat | Commons Validator 클라이언트 검증 스크립트 생성(cpocPlanRprtVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L117 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L107 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L199 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L120 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L154 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L34 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L144 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L96 |

화면 스크립트 함수: `fn_findPlanDeptPopup()` L150, `fn_setPlanDept()` L158, `fn_findPlanViewPopup()` L188, `fn_save()` L195

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocPlanPopupList (/cpoc/plan/popup/list.do) | 팝업 | planRprtId, sttusCdId, planIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpocPlanRprtList (/cpoc/planrprt/list.do) | 이동 | planRprtId, sttusCdId, planIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpoc/planrprt/insert.do) | 처리 | planRprtId, sttusCdId, planIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpoc/planrprt/update.do) | 처리 | planRprtId, sttusCdId, planIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpoc/planrprt/delete.do) | 처리 | planRprtId, sttusCdId, planIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CpocPlanPopupView (/cpoc/plan/popup/view.do) | 팝업 | planRprtId, sttusCdId, planIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_02-001 | FN | '표 #1' 목록에 부서, 계획년월, 점검계획기간, 점검대상부서, 교육대상부서, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_02-002 | FN | [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpoc/plan/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_02-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/planrprt/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPC_010303_02-004 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/planrprt/insert.do, /cpoc/planrprt/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPC_010303_02-005 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/planrprt/insert.do, /cpoc/planrprt/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPC_010303_02-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/planrprt/delete.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPC_010303_02-007 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-FN-CPC_010303_02-008 | FN | 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-7 |
| REQ-UI-CPC_010303_02-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPC_010303_02-010 | DT | 화면에서 사용하는 서버 요청 10건(/cpoc/planrprt/regist.do, /cpoc/planrprt/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_02-011 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPC_010303_02-012 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPC_010303_02-013 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPC_010303_03] 사무점검 계획 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_03 / 사무점검 계획 상세 |
| JSP 경로 | /WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtView.jsp (117 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpocPlanRprtController.view → /cpoc/planrprt/view.do |
| 호출 파라미터 | planRprtId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 행 클릭: fn_findPlanViewPopup('${r.planId}'); | cpoc/planrprt/CpocPlanRprtView.jsp:L15-L78 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpoc/planrprt/CpocPlanRprtView.jsp:L9 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/planrprt/CpocPlanRprtView.jsp:L84 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/planrprt/CpocPlanRprtView.jsp:L94-L98 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서 | reprtDeptNm | 출력(그리드) | - | - | - | ${plandlist[].reprtDeptNm} | - | 목록 표 #1 L15 |
| 2 | 계획년월 | planYm | 출력(그리드) | - | - | - | ${plandlist[].planYm} | - | 목록 표 #1 L15 |
| 3 | 점검계획기간 | planBgnde | 출력(그리드) | - | - | - | ${plandlist[].planBgnde} | - | 목록 표 #1 L15 |
| 4 | 점검대상부서 | chkDeptNm | 출력(그리드) | - | - | - | ${plandlist[].chkDeptNm} | - | 목록 표 #1 L15 |
| 5 | 교육대상부서 | edcDeptNm | 출력(그리드) | - | - | - | ${plandlist[].edcDeptNm} | - | 목록 표 #1 L15 |
| 6 | planRprtId | planRprtId | hidden | - | - | - | ${cpocPlanRprtVO.planRprtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/planrprt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/planrprt/CpocPlanRprtView.jsp:L94 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpoc/planrprt/regist.do / goAction | 페이지 이동(새로고침) | cpoc/planrprt/CpocPlanRprtView.jsp:L95 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpoc/planrprt/modify.do / goAction | 페이지 이동(새로고침) | cpoc/planrprt/CpocPlanRprtView.jsp:L97 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpoc/planrprt/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/planrprt/CpocPlanRprtView.jsp:L98 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cpoc/plan/popup/view.do / fn_findPlanViewPopup | 화면 내 처리 | cpoc/planrprt/CpocPlanRprtView.jsp:L15 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.chkDeptCnt - 1 > 0}"> | 조건부 표시 — r.chkDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L70 |
| JSTL <c:if> | <c:if test="${r.edcDeptCnt - 1 > 0}"> | 조건부 표시 — r.edcDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L73 |
| JSTL <c:if> | <c:if test="${cpocPlanRprtVO.calBtn}"> | 조건부 표시 — cpocPlanRprtVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L96 |
| JSTL <c:forEach> | <c:forEach items="${plandlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L58 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L24 |
| <form:form> | <form:form commandName="cpocPlanRprtVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planRprtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L9 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L84 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L94 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L98 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L112 |

화면 스크립트 함수: `fn_findPlanViewPopup()` L109

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocPlanRprtList (/cpoc/planrprt/list.do) | 이동 | planRprtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanRprtRegist (/cpoc/planrprt/regist.do) | 이동 | planRprtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanRprtRegist (/cpoc/planrprt/modify.do) | 이동 | planRprtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpoc/planrprt/delete.do) | 처리 | planRprtId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CpocPlanPopupView (/cpoc/plan/popup/view.do) | 팝업 | planRprtId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_03-001 | FN | '표 #1' 목록에 부서, 계획년월, 점검계획기간, 점검대상부서, 교육대상부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_03-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/planrprt/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_03-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/planrprt/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPC_010303_03-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/planrprt/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPC_010303_03-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/planrprt/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPC_010303_03-006 | FN | 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-CPC_010303_03-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPC_010303_03-008 | DT | 화면에서 사용하는 서버 요청 8건(/cpoc/planrprt/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpoc/planrprt/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_03-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPC_010303_03-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPC_010303_03-011 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPC_010303_04] 사무점검 계획 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_04 / 사무점검 계획 목록 |
| JSP 경로 | /WEB-INF/jsp/cpoc/plan/CpocPlanList.jsp (107 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpocPlanController.list → /cpoc/plan/list.do; CpocPlanController.list → /cpoc/plan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년월, 점검계획기간, ~, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpoc/plan/CpocPlanList.jsp:L8-L46 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}','${r.sttusCdId}'); | cpoc/plan/CpocPlanList.jsp:L54-L89 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/plan/CpocPlanList.jsp:L90 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/plan/CpocPlanList.jsp:L40-L49 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | srchPlanYm | 텍스트 | N | - | - | ${cpocPlanVO.srchPlanYm} | - | 검색 조건 · L12 |
| 2 | 점검계획기간 | srchPlanBgnde | 날짜 | N | - | date | ${cpocPlanVO.srchPlanBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchPlanEndde | 날짜 | N | - | date | ${cpocPlanVO.srchPlanEndde} | - | 검색 조건 · L19 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpocPlanVO.srchSttusCdId} | 공통코드 CPW_212(사무지도점검 상태) | 검색 조건 · L24 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 점검명 | - | ${cpocPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L30 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocPlanVO.srchWrd} | - | 검색 조건 · L36 |
| 7 | 계획년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L54 · 정렬키 PLAN_YM |
| 8 | 점검명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L54 · 정렬키 PLAN_SJ |
| 9 | 점검계획기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L54 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 10 | 점검대상부서 | chkDeptNm | 출력(그리드) | - | - | - | ${list[].chkDeptNm} | - | 목록 표 #1 L54 · 정렬키 CHK_DEPT_NM_SUM |
| 11 | 교육대상부서 | edcDeptNm | 출력(그리드) | - | - | - | ${list[].edcDeptNm} | - | 목록 표 #1 L54 · 정렬키 EDC_DEPT_NM_SUM |
| 12 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L54 · 정렬키 STTUS_CD_ID |
| 13 | planId | planId | hidden | - | - | - | ${cpocPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpoc/plan/search.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/plan/CpocPlanList.jsp:L40 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpoc/plan/regist.do / goAction | 페이지 이동(새로고침) | cpoc/plan/CpocPlanList.jsp:L49 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 수정 화면 | form submit(POST) | /cpoc/plan/modify.do / fn_view | 페이지 이동(새로고침) | cpoc/plan/CpocPlanList.jsp:L54 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.chkDeptCnt - 1 > 0}"> | 조건부 표시 — r.chkDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L83 |
| JSTL <c:if> | <c:if test="${r.edcDeptCnt - 1 > 0}"> | 조건부 표시 — r.edcDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L84 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L78 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_212"> | 공통코드 CPW_212(사무지도점검 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_212" /> + /api/codes/CPW_212 | L24 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L90 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L40 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L90 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L69 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |

화면 스크립트 함수: `fn_view()` L96

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocPlanRegist (/cpoc/plan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanRegist (/cpoc/plan/modify.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanView (/cpoc/plan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_04-001 | FN | 검색 조건(계획년월, 점검계획기간, ~, 상태, 검색구분, 검색어)으로 사무점검 계획 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPC_010303_04-002 | FN | '검색 결과 총 n 건' 목록에 계획년월, 점검명, 점검계획기간, 점검대상부서, 교육대상부서, 상태 컬럼을 표시해야 한다 (정렬: 계획년월, 점검명, 점검계획기간, 점검대상부서, 교육대상부서, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_04-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPC_010303_04-005 | FN | 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPC_010303_04-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPC_010303_04-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpoc/plan/list.do, /cpoc/plan/search.do, /cpoc/plan/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_04-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPC_010303_05] 사무점검 계획 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_05 / 사무점검 계획 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/plan/CpocPlanPopupList.jsp (381 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpocPlanController.popupList → /cpoc/plan/popup/list.do; CpocPlanController.popupList → /cpoc/plan/popup/search.do |
| 호출 파라미터 | planId, reprtDeptNm, planYm, planSj, planBgnde, planEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년월, 점검계획기간, ~, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpoc/plan/CpocPlanPopupList.jsp:L8-L46 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cpoc/plan/CpocPlanPopupList.jsp:L47-L108 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cpoc/plan/CpocPlanPopupList.jsp:L113-L126 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/plan/CpocPlanPopupList.jsp:L109 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/plan/CpocPlanPopupList.jsp:L35-L178 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | srchPlanYm | 텍스트 | N | - | - | ${cpocPlanVO.srchPlanYm} | - | 검색 조건 · L12 |
| 2 | 점검계획기간 | srchPlanBgnde | 날짜 | N | - | date | ${cpocPlanVO.srchPlanBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchPlanEndde | 날짜 | N | - | date | ${cpocPlanVO.srchPlanEndde} | - | 검색 조건 · L19 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 점검명 | - | ${cpocPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L25 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocPlanVO.srchWrd} | - | 검색 조건 · L32 |
| 6 | 선택(체크박스) | planId | 출력(그리드) | - | - | - | ${list[].planId} | - | 목록 표 #1 L47 |
| 7 | 보고부서 | reprtDeptNm | 출력(그리드) | - | - | - | ${list[].reprtDeptNm} | - | 목록 표 #1 L47 |
| 8 | 계획년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L47 |
| 9 | 점검명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L47 |
| 10 | 점검계획기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L47 |
| 11 | 점검대상부서 | chkDeptNm | 출력(그리드) | - | - | - | ${list[].chkDeptNm} | - | 목록 표 #1 L47 |
| 12 | 교육대상부서 | edcDeptNm | 출력(그리드) | - | - | - | ${list[].edcDeptNm} | - | 목록 표 #1 L47 |
| 13 | 선택된 리스트 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L113 |
| 14 | planId | planId | hidden | - | - | - | ${cpocPlanVO.planId} | - | 화면 간 전달 값 · L87 |
| 15 | reprtDeptNm | reprtDeptNm | hidden | - | - | - | ${cpocPlanVO.reprtDeptNm} | - | 화면 간 전달 값 · L88 |
| 16 | planYm | planYm | hidden | - | - | - | ${cpocPlanVO.planYm} | - | 화면 간 전달 값 · L89 |
| 17 | planSj | planSj | hidden | - | - | - | ${cpocPlanVO.planSj} | - | 화면 간 전달 값 · L90 |
| 18 | planBgnde | planBgnde | hidden | - | - | - | ${cpocPlanVO.planBgnde} | - | 화면 간 전달 값 · L91 |
| 19 | planEndde | planEndde | hidden | - | - | - | ${cpocPlanVO.planEndde} | - | 화면 간 전달 값 · L92 |
| 20 | chkDeptNm | chkDeptNm | hidden | - | - | - | ${cpocPlanVO.chkDeptNm} | - | 화면 간 전달 값 · L93 |
| 21 | chkDeptCnt | chkDeptCnt | hidden | - | - | - | ${cpocPlanVO.chkDeptCnt} | - | 화면 간 전달 값 · L94 |
| 22 | chkDeptNmSum | chkDeptNmSum | hidden | - | - | - | ${cpocPlanVO.chkDeptNmSum} | - | 화면 간 전달 값 · L95 |
| 23 | edcDeptNm | edcDeptNm | hidden | - | - | - | ${cpocPlanVO.edcDeptNm} | - | 화면 간 전달 값 · L96 |
| 24 | edcDeptCnt | edcDeptCnt | hidden | - | - | - | ${cpocPlanVO.edcDeptCnt} | - | 화면 간 전달 값 · L97 |
| 25 | edcDeptNmSum | edcDeptNmSum | hidden | - | - | - | ${cpocPlanVO.edcDeptNmSum} | - | 화면 간 전달 값 · L98 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpoc/plan/popup/ajaxList.do / fn_selected | 부모창 콜백 후 닫기 | cpoc/plan/CpocPlanPopupList.jsp:L35, cpoc/plan/CpocPlanPopupList.jsp:L192 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cpoc/plan/CpocPlanPopupList.jsp:L43, cpoc/plan/CpocPlanPopupList.jsp:L261 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cpoc/plan/CpocPlanPopupList.jsp:L178, cpoc/plan/CpocPlanPopupList.jsp:L329 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cpoc/plan/CpocPlanPopupList.jsp:L47 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.chkDeptCnt - 1 > 0}"> | 조건부 표시 — r.chkDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L103 |
| JSTL <c:if> | <c:if test="${r.edcDeptCnt - 1 > 0}"> | 조건부 표시 — r.edcDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L104 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 12건 (planId, reprtDeptNm, planYm, planSj, planBgnde, planEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum) | 화면 간 키·상태 전달 | state / URL 파라미터 | L87 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L109 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L194 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L109 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L281 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L365 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L213 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L64 |

화면 스크립트 함수: `fn_search()` L187, `fn_selected()` L192, `fn_setData()` L208, `fn_selectedCheck()` L251, `fn_choice()` L261, `fn_selectedInfo()` L288, `fn_removeRow()` L329, `fn_mapCheck()` L335, `fn_checkbox()` L343, `fn_checkRow()` L353, `fn_selectedReset()` L360

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 팝업 비동기 목록 조회 (/cpoc/plan/popup/ajaxList.do) | 호출 | planId, reprtDeptNm, planYm, planSj, planBgnde, planEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setPlanDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_05-001 | FN | 검색 조건(계획년월, 점검계획기간, ~, 검색구분, 검색어)으로 사무점검 계획 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPC_010303_05-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 보고부서, 계획년월, 점검명, 점검계획기간, 점검대상부서, 교육대상부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_05-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPC_010303_05-004 | FN | [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpoc/plan/popup/ajaxList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_05-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-CPC_010303_05-006 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-CPC_010303_05-007 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPC_010303_05-008 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPC_010303_05-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPC_010303_05-010 | DT | 화면에서 사용하는 서버 요청 4건(/cpoc/plan/popup/list.do, /cpoc/plan/popup/search.do, /goPagination.do, /cpoc/plan/popup/ajaxList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_05-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.6 [CPC_010303_06] 사무점검 계획 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_06 / 사무점검 계획 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/plan/CpocPlanPopupView.jsp (11 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp |
| 진입 경로 | CpocPlanController.popupView → /cpoc/plan/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 팝업 기능을 수행한다. |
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
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-UI-CPC_010303_06-001 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPC_010303_06-002 | DT | 화면에서 사용하는 서버 요청 1건(/cpoc/plan/popup/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.7 [CPC_010303_07] 사무점검 계획 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_07 / 사무점검 계획 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpoc/plan/CpocPlanRegist.jsp (493 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpocPlanController.regist → /cpoc/plan/regist.do; CpocPlanController.modify → /cpoc/plan/modify.do |
| 호출 파라미터 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | - | cpoc/plan/CpocPlanRegist.jsp:L13-L99 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cpoc/plan/CpocPlanRegist.jsp:L109-L154 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpoc/plan/CpocPlanRegist.jsp:L160 |
| 버튼 영역 | 추가, 목록, 임시저장, 확정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/plan/CpocPlanRegist.jsp:L47-L228 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서 | chkDeptNm | 출력(그리드) | - | - | - | ${chkdlist[].chkDeptNm} | - | 목록 표 #1 L13 |
| 2 | 점검자 | chkDeptId | 출력(그리드) | - | - | - | ${chkdlist[].chkDeptId} | - | 목록 표 #1 L13 |
| 3 | 점검일자 | chkDe | 출력(그리드) | - | - | - | ${chkdlist[].chkDe} | - | 목록 표 #1 L13 |
| 4 | 전점검월 | beforeChkYm | 출력(그리드) | - | - | - | ${chkdlist[].beforeChkYm} | - | 목록 표 #1 L13 |
| 5 | 점검대상기간 | chkBgnym | 출력(그리드) | - | - | - | ${chkdlist[].chkBgnym} | - | 목록 표 #1 L13 |
| 6 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L13 |
| 7 | 부서 | edcDeptNm | 출력(그리드) | - | - | - | ${edcdlist[].edcDeptNm} | - | 목록 표 #2 L109 |
| 8 | 교육일자 | edcDe | 출력(그리드) | - | - | - | ${edcdlist[].edcDe} | - | 목록 표 #2 L109 |
| 9 | 교육지역/장소 | edcPlace | 출력(그리드) | - | - | - | ${edcdlist[].edcPlace} | - | 목록 표 #2 L109 |
| 10 | 교육대상자 | edcTrgter | 출력(그리드) | - | - | - | ${edcdlist[].edcTrgter} | - | 목록 표 #2 L109 |
| 11 | 교육내용 | edcCn | 출력(그리드) | - | - | - | ${edcdlist[].edcCn} | - | 목록 표 #2 L109 |
| 12 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L109 |
| 13 | planId | planId | hidden | - | - | - | ${cpocPlanVO.planId} | - | 화면 간 전달 값 · L9 |
| 14 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpocPlanVO.sttusCdId} | - | 화면 간 전달 값 · L10 |
| 15 | chkDeptIdArr | chkDeptIdArr | hidden | - | - | - | ${cpocPlanVO.chkDeptIdArr} | - | 화면 간 전달 값 · L73 |
| 16 | chkDeptBgndeArr | chkDeptBgndeArr | hidden | - | - | - | ${cpocPlanVO.chkDeptBgndeArr} | - | 화면 간 전달 값 · L74 |
| 17 | insctrIdArr | insctrIdArr | hidden | - | - | - | ${cpocPlanVO.insctrIdArr} | - | 화면 간 전달 값 · L79 |
| 18 | insctrBgndeArr | insctrBgndeArr | hidden | - | - | - | ${cpocPlanVO.insctrBgndeArr} | - | 화면 간 전달 값 · L80 |
| 19 | edcDeptIdArr | edcDeptIdArr | hidden | - | - | - | ${cpocPlanVO.edcDeptIdArr} | - | 화면 간 전달 값 · L133 |
| 20 | edcDeptBgndeArr | edcDeptBgndeArr | hidden | - | - | - | ${cpocPlanVO.edcDeptBgndeArr} | - | 화면 간 전달 값 · L134 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/plan/CpocPlanRegist.jsp:L47 |
| 2 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/plan/CpocPlanRegist.jsp:L107 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/plan/CpocPlanRegist.jsp:L170 |
| 4 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpoc/plan/insert.do, /cpoc/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/plan/CpocPlanRegist.jsp:L171, cpoc/plan/CpocPlanRegist.jsp:L303 |
| 5 | 확정 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpoc/plan/insert.do, /cpoc/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/plan/CpocPlanRegist.jsp:L172, cpoc/plan/CpocPlanRegist.jsp:L303 |
| 6 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpoc/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/plan/CpocPlanRegist.jsp:L173 |
| 7 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/plan/CpocPlanRegist.jsp:L202 |
| 8 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/plan/CpocPlanRegist.jsp:L228 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpocPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty cpocPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L25 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L173 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L24 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ cpocPlanVO.planYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L25 |
| JSTL <c:forEach> | <c:forEach items="${chkdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L69 |
| JSTL <c:forEach> | <c:forEach items="${edcdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L129 |
| <spring:message> | 다국어 메시지 키 45건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="cpocPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 8건 (planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L160 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpocPlanVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpocPlanVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L170 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L160 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L307 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L173 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L47 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L26 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L237 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L94 |

화면 스크립트 함수: `fn_setChkDept()` L243, `fn_setInsctrUserInfo()` L270, `fn_setEdcDept()` L278, `fn_save()` L303

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpocPlanList (/cpoc/plan/list.do) | 이동 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpoc/plan/insert.do) | 처리 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpoc/plan/update.do) | 처리 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpoc/plan/delete.do) | 처리 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FindUserPopup (/find/user/list.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr, edcDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_07-001 | FN | '표 #1' 목록에 부서, 점검자, 점검일자, 전점검월, 점검대상기간, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_07-002 | FN | '표 #2' 목록에 부서, 교육일자, 교육지역/장소, 교육대상자, 교육내용, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPC_010303_07-003 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_07-004 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPC_010303_07-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/plan/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPC_010303_07-006 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/plan/insert.do, /cpoc/plan/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPC_010303_07-007 | FN | [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/plan/insert.do, /cpoc/plan/update.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPC_010303_07-008 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/plan/delete.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPC_010303_07-009 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-7 |
| REQ-FN-CPC_010303_07-010 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-8 |
| REQ-UI-CPC_010303_07-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPC_010303_07-012 | DT | 화면에서 사용하는 서버 요청 7건(/cpoc/plan/regist.do, /cpoc/plan/modify.do, /file/fileUpload.do, /cpoc/plan/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_07-013 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 확정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPC_010303_07-014 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.8 [CPC_010303_08] 사무점검 계획 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPC_010303_08 / 사무점검 계획 상세 |
| JSP 경로 | /WEB-INF/jsp/cpoc/plan/CpocPlanView.jsp (165 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpocPlanController.view → /cpoc/plan/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 계획 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpoc/plan/CpocPlanView.jsp:L7-L69 |
| 목록 영역 — 표 #2 | 그리드(5개 컬럼) | - | cpoc/plan/CpocPlanView.jsp:L75-L113 |
| 입력/표시 영역 — 표 #3 | 검토의견, 검토자, 검토일자 | 항목 3개 | cpoc/plan/CpocPlanView.jsp:L132-L149 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/plan/CpocPlanView.jsp:L119 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/plan/CpocPlanView.jsp:L154-L158 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서 | chkDeptNm | 출력(그리드) | - | - | - | ${chkdlist[].chkDeptNm} | - | 목록 표 #1 L7 |
| 2 | 점검자 | chkDeptId | 출력(그리드) | - | - | - | ${chkdlist[].chkDeptId} | - | 목록 표 #1 L7 |
| 3 | 점검일자 | chkDe | 출력(그리드) | - | - | - | ${chkdlist[].chkDe} | - | 목록 표 #1 L7 |
| 4 | 전점검월 | beforeChkYm | 출력(그리드) | - | - | - | ${chkdlist[].beforeChkYm} | - | 목록 표 #1 L7 |
| 5 | 점검대상기간 | chkBgnym | 출력(그리드) | - | - | - | ${chkdlist[].chkBgnym} | - | 목록 표 #1 L7 |
| 6 | 부서 | edcDeptNm | 출력(그리드) | - | - | - | ${edcdlist[].edcDeptNm} | - | 목록 표 #2 L75 |
| 7 | 교육일자 | edcDe | 출력(그리드) | - | - | - | ${edcdlist[].edcDe} | - | 목록 표 #2 L75 |
| 8 | 교육지역/장소 | edcPlace | 출력(그리드) | - | - | - | ${edcdlist[].edcPlace} | - | 목록 표 #2 L75 |
| 9 | 교육대상자 | edcTrgter | 출력(그리드) | - | - | - | ${edcdlist[].edcTrgter} | - | 목록 표 #2 L75 |
| 10 | 교육내용 | edcCn | 출력(그리드) | - | - | - | ${edcdlist[].edcCn} | - | 목록 표 #2 L75 |
| 11 | 검토의견 | exmntCn | 장문(textarea) | - | - | - | ${cpocPlanVO.exmntCn} | - | 출력 · 표 #3 L132 |
| 12 | 검토자 | exmntNm | 표시(조회) | - | - | - | ${cpocPlanVO.exmntNm} | - | 출력 · 표 #3 L132 |
| 13 | 검토일자 | exmntDt | 표시(조회) | - | - | date | ${cpocPlanVO.exmntDt} | - | 출력 · 표 #3 L132 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/plan/CpocPlanView.jsp:L154 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpoc/plan/regist.do / goAction | 페이지 이동(새로고침) | cpoc/plan/CpocPlanView.jsp:L155 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpoc/plan/modify.do / goAction | 페이지 이동(새로고침) | cpoc/plan/CpocPlanView.jsp:L157 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpoc/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/plan/CpocPlanView.jsp:L158 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpocPlanVO.exmntId}"> | 데이터 존재 여부에 따른 표시 — !empty cpocPlanVO.exmntId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L128 |
| JSTL <c:if> | <c:if test="${cpocPlanVO.calBtn}"> | 조건부 표시 — cpocPlanVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L156 |
| JSTL <c:forEach> | <c:forEach items="${chkdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L49 |
| JSTL <c:forEach> | <c:forEach items="${edcdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L93 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpocPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L119 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L154 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L158 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocPlanList (/cpoc/plan/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanRegist (/cpoc/plan/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocPlanRegist (/cpoc/plan/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpoc/plan/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPC_010303_08-001 | FN | '표 #1' 목록에 부서, 점검자, 점검일자, 전점검월, 점검대상기간 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPC_010303_08-002 | FN | '표 #2' 목록에 부서, 교육일자, 교육지역/장소, 교육대상자, 교육내용 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPC_010303_08-003 | FN | 검토의견, 검토자, 검토일자 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPC_010303_08-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/plan/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPC_010303_08-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPC_010303_08-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/plan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPC_010303_08-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPC_010303_08-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPC_010303_08-009 | DT | 화면에서 사용하는 서버 요청 6건(/cpoc/plan/view.do, /file/fileList.do, /cpoc/plan/list.do, /cpoc/plan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPC_010303_08-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPC_010303_08-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPC_010303_01 | /cpoc/planrprt/list.do | POST | 화면 진입(GET/POST) | srchPlanRprtYm, srchPlanRprtBgnde, srchPlanRprtEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanRprtList | CpocPlanRprtController.list (GenericController) | 목록 조회 |
| 2 | CPC_010303_01 | /cpoc/planrprt/search.do | POST | 화면 진입(GET/POST) | srchPlanRprtYm, srchPlanRprtBgnde, srchPlanRprtEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanRprtList | CpocPlanRprtController.list (GenericController) | 목록 조회 |
| 3 | CPC_010303_01 | /cpoc/planrprt/regist.do | POST | form submit(POST) | srchPlanRprtYm, srchPlanRprtBgnde, srchPlanRprtEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanRprtRegist | CpocPlanRprtController.regist (GenericController) | 등록 화면 |
| 4 | CPC_010303_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPC_010303_01 | /cpoc/planrprt/view.do | POST | form submit(POST) | srchPlanRprtYm, srchPlanRprtBgnde, srchPlanRprtEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanRprtView | CpocPlanRprtController.view (GenericController) | 상세 조회 |
| 6 | CPC_010303_02 | /cpoc/planrprt/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocPlanRprtRegist | CpocPlanRprtController.regist (GenericController) | 등록 화면 |
| 7 | CPC_010303_02 | /cpoc/planrprt/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocPlanRprtRegist | CpocPlanRprtController.modify (GenericController) | 수정 화면 |
| 8 | CPC_010303_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPC_010303_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 10 | CPC_010303_02 | /cpoc/planrprt/list.do | POST | form submit(POST) | - | ModelAndView → CpocPlanRprtList | CpocPlanRprtController.list (GenericController) | 목록 조회 |
| 11 | CPC_010303_02 | /cpoc/planrprt/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpocPlanRprtController.delete (GenericController) | 삭제 처리 |
| 12 | CPC_010303_02 | /cpoc/plan/popup/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocPlanPopupList | CpocPlanController.popupList | 팝업 목록 조회 |
| 13 | CPC_010303_02 | /cpoc/plan/popup/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocPlanPopupView | CpocPlanController.popupView | 팝업 상세 조회 |
| 14 | CPC_010303_02 | /cpoc/planrprt/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocPlanRprtController.insert (GenericController) | 등록 처리 |
| 15 | CPC_010303_02 | /cpoc/planrprt/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocPlanRprtController.update (GenericController) | 수정 처리 |
| 16 | CPC_010303_03 | /cpoc/planrprt/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocPlanRprtView | CpocPlanRprtController.view (GenericController) | 상세 조회 |
| 17 | CPC_010303_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 18 | CPC_010303_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 19 | CPC_010303_03 | /cpoc/planrprt/list.do | POST | form submit(POST) | - | ModelAndView → CpocPlanRprtList | CpocPlanRprtController.list (GenericController) | 목록 조회 |
| 20 | CPC_010303_03 | /cpoc/planrprt/regist.do | POST | form submit(POST) | - | ModelAndView → CpocPlanRprtRegist | CpocPlanRprtController.regist (GenericController) | 등록 화면 |
| 21 | CPC_010303_03 | /cpoc/planrprt/modify.do | POST | form submit(POST) | - | ModelAndView → CpocPlanRprtRegist | CpocPlanRprtController.modify (GenericController) | 수정 화면 |
| 22 | CPC_010303_03 | /cpoc/planrprt/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpocPlanRprtController.delete (GenericController) | 삭제 처리 |
| 23 | CPC_010303_03 | /cpoc/plan/popup/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocPlanPopupView | CpocPlanController.popupView | 팝업 상세 조회 |
| 24 | CPC_010303_04 | /cpoc/plan/list.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanList | CpocPlanController.list (GenericController) | 목록 조회 |
| 25 | CPC_010303_04 | /cpoc/plan/search.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanList | CpocPlanController.list (GenericController) | 목록 조회 |
| 26 | CPC_010303_04 | /cpoc/plan/regist.do | POST | form submit(POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanRegist | CpocPlanController.regist (GenericController) | 등록 화면 |
| 27 | CPC_010303_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 28 | CPC_010303_04 | /cpoc/plan/modify.do | POST | form submit(POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanRegist | CpocPlanController.modify (GenericController) | 수정 화면 |
| 29 | CPC_010303_04 | /cpoc/plan/view.do | POST | form submit(POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocPlanView | CpocPlanController.view (GenericController) | 상세 조회 |
| 30 | CPC_010303_05 | /cpoc/plan/popup/list.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchTy, srchWrd | ModelAndView → CpocPlanPopupList | CpocPlanController.popupList | 팝업 목록 조회 |
| 31 | CPC_010303_05 | /cpoc/plan/popup/search.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchTy, srchWrd | ModelAndView → CpocPlanPopupList | CpocPlanController.popupList | 팝업 목록 조회 |
| 32 | CPC_010303_05 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 33 | CPC_010303_05 | /cpoc/plan/popup/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchPlanYm, srchPlanBgnde, srchPlanEndde, srchTy, srchWrd | JSON {resultCd, message, ...} | CpocPlanController.ajaxList | 팝업 비동기 목록 조회 |
| 34 | CPC_010303_06 | /cpoc/plan/popup/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocPlanPopupView | CpocPlanController.popupView | 팝업 상세 조회 |
| 35 | CPC_010303_07 | /cpoc/plan/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocPlanRegist | CpocPlanController.regist (GenericController) | 등록 화면 |
| 36 | CPC_010303_07 | /cpoc/plan/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocPlanRegist | CpocPlanController.modify (GenericController) | 수정 화면 |
| 37 | CPC_010303_07 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 38 | CPC_010303_07 | /cpoc/plan/list.do | POST | form submit(POST) | - | ModelAndView → CpocPlanList | CpocPlanController.list (GenericController) | 목록 조회 |
| 39 | CPC_010303_07 | /cpoc/plan/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpocPlanController.delete (GenericController) | 삭제 처리 |
| 40 | CPC_010303_07 | /cpoc/plan/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocPlanController.insert (GenericController) | 등록 처리 |
| 41 | CPC_010303_07 | /cpoc/plan/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocPlanController.update (GenericController) | 수정 처리 |
| 42 | CPC_010303_08 | /cpoc/plan/view.do | POST | 화면 진입(GET/POST) | exmntCn, exmntNm, exmntDt | ModelAndView → CpocPlanView | CpocPlanController.view (GenericController) | 상세 조회 |
| 43 | CPC_010303_08 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 44 | CPC_010303_08 | /cpoc/plan/list.do | POST | form submit(POST) | exmntCn, exmntNm, exmntDt | ModelAndView → CpocPlanList | CpocPlanController.list (GenericController) | 목록 조회 |
| 45 | CPC_010303_08 | /cpoc/plan/regist.do | POST | form submit(POST) | exmntCn, exmntNm, exmntDt | ModelAndView → CpocPlanRegist | CpocPlanController.regist (GenericController) | 등록 화면 |
| 46 | CPC_010303_08 | /cpoc/plan/modify.do | POST | form submit(POST) | exmntCn, exmntNm, exmntDt | ModelAndView → CpocPlanRegist | CpocPlanController.modify (GenericController) | 수정 화면 |
| 47 | CPC_010303_08 | /cpoc/plan/delete.do | POST | confirm 후 form submit(POST) | exmntCn, exmntNm, exmntDt | 리다이렉트(PRG) | CpocPlanController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPC_010303_01 | list | /api/cpoc/planrprt | GET | ?srchPlanRprtYm&srchPlanRprtBgnde&srchPlanRprtEndde&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planRprtYm, planRprtSj, planRprtBgnde, planDeptNm, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPC_010303_01 | /cpoc/planrprt/regist.do | /api/cpoc/planrprt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_01 | /cpoc/planrprt/view.do | /api/cpoc/planrprt/{planRprtId} | GET | path: planRprtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_02 | cpocPlanRprtVO | /api/cpoc/planrprt/new | GET | - | { cpocPlanRprtVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_02 | /cpoc/planrprt/list.do | /api/cpoc/planrprt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_02 | /cpoc/planrprt/delete.do | /api/cpoc/planrprt/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_02 | /cpoc/plan/popup/list.do | /api/cpoc/plan/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_02 | /cpoc/plan/popup/view.do | /api/cpoc/plan/popup/{sttusCdId} | GET | path: sttusCdId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_03 | cpocPlanRprtVO | /api/cpoc/planrprt/{planRprtId} | GET | path: planRprtId | { cpocPlanRprtVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_03 | /cpoc/planrprt/list.do | /api/cpoc/planrprt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_03 | /cpoc/planrprt/regist.do | /api/cpoc/planrprt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_03 | /cpoc/plan/popup/view.do | /api/cpoc/plan/popup/{planRprtId} | GET | path: planRprtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_04 | list | /api/cpoc/plan | GET | ?srchPlanYm&srchPlanBgnde&srchPlanEndde&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planSj, planBgnde, chkDeptNm, edcDeptNm, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPC_010303_04 | /cpoc/plan/regist.do | /api/cpoc/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_04 | /cpoc/plan/modify.do | /api/cpoc/plan/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_05 | list | /api/cpoc/plan/popup | GET | ?srchPlanYm&srchPlanBgnde&srchPlanEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planId, reprtDeptNm, planYm, planSj, planBgnde, chkDeptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPC_010303_06 | /cpoc/plan/popup/view.do | /api/cpoc/plan/popup/{id} | GET | path: id | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_07 | cpocPlanVO | /api/cpoc/plan/new | GET | - | { cpocPlanVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_07 | /cpoc/plan/list.do | /api/cpoc/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_07 | /cpoc/plan/delete.do | /api/cpoc/plan/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_08 | cpocPlanVO | /api/cpoc/plan/{id} | GET | path: id | { cpocPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_08 | /cpoc/plan/list.do | /api/cpoc/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPC_010303_08 | /cpoc/plan/regist.do | /api/cpoc/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_212 | 사무지도점검 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_212 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPC_010303_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPC_010303_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPC_010303_07 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPC_010303_08 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 8본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPC_010303_01 | CPC_010303_02 | CPC_010303_03 | CPC_010303_04 | CPC_010303_05 | CPC_010303_06 | CPC_010303_07 | CPC_010303_08 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |  |  |  |  |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 |  |  |  | R | R | R | R | R |  |
| TB_CPOC_PLAN | 사무지도 점검계획 | R | R | R | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPOC_PLAN_CHKDEPT | 사무지도 점검계획 점검대상부서 | R | R | R | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_PLAN_EDUDEPT | 사무지도 점검계획 교육대상부서 | R | R | R | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPOC_PLAN_RPRT | 사무지도 점검계획 보고 | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |  |  |  |
| TB_CPOC_PLAN_RPRT_CHKDEPT | 사무지도 점검계획 보고 점검대상부서 | C, R, D | C, R, D | C, R, D | R | R | R | R | R |  |
| TB_CPOC_RESULT | 사무지도 점검결과 | C | C | C |  |  |  |  |  |  |
| TB_CPOC_RESULT_CHKDEPT | 사무지도 점검결과 점검대상부서 | C | C | C |  |  |  |  |  |  |
| TB_CPOC_RESULT_EDUDEPT | 사무지도 점검결과 교육대상부서 | C | C | C |  |  |  |  |  |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPC_010303_01 | CpocPlanRprtController | CpocPlanRprtServiceImpl | CpocPlanRprtMapper | cpoc/planrprt/CpocPlanRprtMapper.xml |
| CPC_010303_02 | CpocPlanRprtController | CpocPlanRprtServiceImpl | CpocPlanRprtMapper | cpoc/planrprt/CpocPlanRprtMapper.xml |
| CPC_010303_03 | CpocPlanRprtController | CpocPlanRprtServiceImpl | CpocPlanRprtMapper | cpoc/planrprt/CpocPlanRprtMapper.xml |
| CPC_010303_04 | CpocPlanController | CpocPlanServiceImpl | CpocPlanMapper | cpoc/plan/CpocPlanMapper.xml |
| CPC_010303_05 | CpocPlanController | CpocPlanServiceImpl | CpocPlanMapper | cpoc/plan/CpocPlanMapper.xml |
| CPC_010303_06 | CpocPlanController | CpocPlanServiceImpl | CpocPlanMapper | cpoc/plan/CpocPlanMapper.xml |
| CPC_010303_07 | CpocPlanController | CpocPlanServiceImpl | CpocPlanMapper | cpoc/plan/CpocPlanMapper.xml |
| CPC_010303_08 | CpocPlanController | CpocPlanServiceImpl | CpocPlanMapper | cpoc/plan/CpocPlanMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpoc/planrprt | GET | CpocPlanRprtController.list → CpocPlanRprtServiceImpl → CpocPlanRprtMapper | ?srchPlanRprtYm&srchPlanRprtBgnde&srchPlanRprtEndde&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planRprtYm, planRprtSj, planRprtBgnde, planDeptNm, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/planrprt/new | GET | CpocPlanRprtController.regist → CpocPlanRprtServiceImpl → CpocPlanRprtMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/planrprt/{planRprtId} | GET | CpocPlanRprtController.view → CpocPlanRprtServiceImpl → CpocPlanRprtMapper | path: planRprtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/planrprt/{sttusCdId} | DELETE | CpocPlanRprtController.delete → CpocPlanRprtServiceImpl → CpocPlanRprtMapper | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/popup | GET | CpocPlanController.popupList → CpocPlanServiceImpl → CpocPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/popup/{sttusCdId} | GET | CpocPlanController.popupView → CpocPlanServiceImpl → CpocPlanMapper | path: sttusCdId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/popup/{planRprtId} | GET | CpocPlanController.popupView → CpocPlanServiceImpl → CpocPlanMapper | path: planRprtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan | GET | CpocPlanController.list → CpocPlanServiceImpl → CpocPlanMapper | ?srchPlanYm&srchPlanBgnde&srchPlanEndde&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planSj, planBgnde, chkDeptNm, edcDeptNm, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/new | GET | CpocPlanController.regist → CpocPlanServiceImpl → CpocPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/{planId} | GET | CpocPlanController.modify → CpocPlanServiceImpl → CpocPlanMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/popup/{id} | GET | CpocPlanController.popupView → CpocPlanServiceImpl → CpocPlanMapper | path: id | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/{sttusCdId} | DELETE | CpocPlanController.delete → CpocPlanServiceImpl → CpocPlanMapper | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/plan/{id} | GET | CpocPlanController.view → CpocPlanServiceImpl → CpocPlanMapper | path: id | { cpocPlanVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPC_010303_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L120 |
| BR-002 | CPC_010303_03 | 조건부 표시: cpocPlanRprtVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/planrprt/CpocPlanRprtView.jsp:L97 |
| BR-003 | CPC_010303_03 | 조건부 표시: cpocPlanRprtVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/planrprt/CpocPlanRprtView.jsp:L98 |
| BR-004 | CPC_010303_07 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/plan/CpocPlanRegist.jsp:L173 |
| BR-005 | CPC_010303_08 | 조건부 표시: cpocPlanVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/plan/CpocPlanView.jsp:L157 |
| BR-006 | CPC_010303_08 | 조건부 표시: cpocPlanVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/plan/CpocPlanView.jsp:L158 |
| BR-007 | 전 화면 | listPlanDept() — 계획보고부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanRprtServiceImpl.java:L51 |
| BR-008 | 전 화면 | trsmTargetArr() — 메일발송 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanRprtServiceImpl.java:L72 |
| BR-009 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), CPW_212_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanRprtServiceImpl.java:L86 |
| BR-010 | 전 화면 | listChkDept() — 점검대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L116 |
| BR-011 | 전 화면 | listEdcDept() — 교육대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L121 |
| BR-012 | 전 화면 | listPlanSelect() — 계획보고부서 선택 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L126 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 계획년월(planRprtYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanRprtVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/planrprt/CpocPlanRprt.xml |
| 점검시작일자(planRprtBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanRprtVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/planrprt/CpocPlanRprt.xml |
| 점검종료일자(planRprtEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanRprtVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/planrprt/CpocPlanRprt.xml |
| 점검명(planRprtSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanRprtVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/planrprt/CpocPlanRprt.xml |
| 점검내용(planRprtCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpocPlanRprtVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/planrprt/CpocPlanRprt.xml |
| 계획년월(planYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/plan/CpocPlan.xml |
| 점검시작일자(planBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/plan/CpocPlan.xml |
| 점검종료일자(planEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/plan/CpocPlan.xml |
| 점검명(planSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/plan/CpocPlan.xml |
| 점검내용(planCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpocPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/plan/CpocPlan.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 점검대상 부서를 추가해 주세요. | alert() → Toast | cpoc/planrprt/CpocPlanRprtRegist.jsp:L218 |
| MSG-002 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L222 |
| MSG-003 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpoc/planrprt/CpocPlanRprtRegist.jsp:L120 |
| MSG-004 | 알림 | 점검자를 선택해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L334 |
| MSG-005 | 알림 | 점검일자를 입력해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L341 |
| MSG-006 | 알림 | 점검일자가 점검계획기간에 포함되지 않습니다. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L354 |
| MSG-007 | 알림 | 전점검월을 입력해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L363 |
| MSG-008 | 알림 | 점검기간 시작일자를 선택해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L376 |
| MSG-009 | 알림 | 점검기간 종료일자를 선택해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L389 |
| MSG-010 | 알림 | 교육일자를 입력해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L426 |
| MSG-011 | 알림 | 교육장소를 입력해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L439 |
| MSG-012 | 알림 | 교육대상자를 입력해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L452 |
| MSG-013 | 알림 | 교육내용을 입력해 주세요. | alert() → Toast | cpoc/plan/CpocPlanRegist.jsp:L465 |
| MSG-014 | 확인 | 확정하시겠습니까? | confirm() → 확인 모달 | cpoc/plan/CpocPlanRegist.jsp:L483 |
| MSG-015 | 서버 | 점검계획 (cpw.cpoc.planInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사무점검 계획 목록 (/cpoc/planrprt/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPC_010303_01 |
| 사무점검 계획 검색 (/cpoc/planrprt/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPC_010303_02 |
| 사무점검 계획 상세조회 (/cpoc/planrprt/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPC_010303_03 |
| 사무점검 계획 등록화면 (/cpoc/planrprt/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPC_010303_04 |
| 사무점검 계획 수정화면 (/cpoc/planrprt/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPC_010303_05 |
| 사무점검 계획 입력처리 (/cpoc/planrprt/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPC_010303_06 |
| 사무점검 계획 수정처리 (/cpoc/planrprt/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPC_010303_07 |
| 사무점검 계획 삭제처리 (/cpoc/planrprt/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPC_010303_08 |
| 사무점검 계획 엑셀다운 (/cpoc/planrprt/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPC_010303_09 |
| 사무점검 계획보고 계획선택 팝업 목록 (/cpoc/plan/popup/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010301_10 |
| 사무점검 계획보고 계획선택 팝업 검색 (/cpoc/plan/popup/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010301_11 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 114곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planRprtId, sttusCdId, planIdArr, planId, reprtDeptNm, planYm, planSj, planBgnde, planEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum, chkDeptIdArr, chkDeptBgndeArr, insctrIdArr, insctrBgndeArr, edcDeptIdArr 외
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
| CPC_010303_01 | /cpoc/planrprt/list.do, /cpoc/planrprt/search.do | /cpoc/planrprt | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPC_010303_02 | /cpoc/planrprt/regist.do, /cpoc/planrprt/modify.do | /cpoc/planrprt/new , /cpoc/planrprt/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPC_010303_03 | /cpoc/planrprt/view.do | /cpoc/planrprt/:planRprtId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPC_010303_04 | /cpoc/plan/list.do, /cpoc/plan/search.do | /cpoc/plan | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPC_010303_05 | /cpoc/plan/popup/list.do, /cpoc/plan/popup/search.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPC_010303_06 | /cpoc/plan/popup/view.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPC_010303_07 | /cpoc/plan/regist.do, /cpoc/plan/modify.do | /cpoc/plan/new , /cpoc/plan/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPC_010303_08 | /cpoc/plan/view.do | /cpoc/plan/:id | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPC_010303_01, CPC_010303_04, CPC_010303_05 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPC_010303_01, CPC_010303_02, CPC_010303_03, CPC_010303_04, CPC_010303_05, CPC_010303_07, CPC_010303_08 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPC_010303_01, CPC_010303_04, CPC_010303_05 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPC_010303_01, CPC_010303_02, CPC_010303_03, CPC_010303_04, CPC_010303_05, CPC_010303_07, CPC_010303_08 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPC_010303_01, CPC_010303_04 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPC_010303_05, CPC_010303_06 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPC_010303_02, CPC_010303_03, CPC_010303_07, CPC_010303_08 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPC_010303_07 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPC_010303_02, CPC_010303_07 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPC_010303_03, CPC_010303_08 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPC_010303_02, CPC_010303_03 |  |
| 업무 | <CpocPlanRprtList /> | cpoc/planrprt/CpocPlanRprtList.jsp | CPC_010303_01 | 목록 |
| 업무 | <CpocPlanRprtRegist /> | cpoc/planrprt/CpocPlanRprtRegist.jsp | CPC_010303_02 | 등록·수정 |
| 업무 | <CpocPlanRprtView /> | cpoc/planrprt/CpocPlanRprtView.jsp | CPC_010303_03 | 상세 |
| 업무 | <CpocPlanList /> | cpoc/plan/CpocPlanList.jsp | CPC_010303_04 | 목록 |
| 업무 | <CpocPlanPopupList /> | cpoc/plan/CpocPlanPopupList.jsp | CPC_010303_05 | 팝업 |
| 업무 | <CpocPlanPopupView /> | cpoc/plan/CpocPlanPopupView.jsp | CPC_010303_06 | 팝업 |
| 업무 | <CpocPlanRegist /> | cpoc/plan/CpocPlanRegist.jsp | CPC_010303_07 | 등록·수정 |
| 업무 | <CpocPlanView /> | cpoc/plan/CpocPlanView.jsp | CPC_010303_08 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPC_010303_01, CPC_010303_02, CPC_010303_03, CPC_010303_04, CPC_010303_07, CPC_010303_08 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPC_010303_01, CPC_010303_02, CPC_010303_03, CPC_010303_04, CPC_010303_07, CPC_010303_08 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPC_010303_05, CPC_010303_06 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPC_010303_05 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPC_010303_02, CPC_010303_03, CPC_010303_07, CPC_010303_08 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPC_010303_01, CPC_010303_02, CPC_010303_03, CPC_010303_04, CPC_010303_05, CPC_010303_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPC_010303_01 | REQ-FN-CPC_010303_01-001 — 검색 조건(계획년월, 점검계획기간, ~, 상태, 검색구분, 검색어)으로 사무점검 계획 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_01 | REQ-FN-CPC_010303_01-002 — '검색 결과 총 n 건' 목록에 계획년월, 점검명, 점검계획기간, 점검대상부서, 상태 컬럼을 표시해야 한다 (정렬: 계획년월, 점검명, 점검계획기간, 점검대상부서, 상태) · 서버 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_01 | REQ-FN-CPC_010303_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/planrprt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_01 | REQ-FN-CPC_010303_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/planrprt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_01 | REQ-FN-CPC_010303_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_01 | REQ-SC-CPC_010303_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-001 — '표 #1' 목록에 부서, 계획년월, 점검계획기간, 점검대상부서, 교육대상부서, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-002 — [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpoc/plan/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/planrprt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-004 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/planrprt/insert.do, /cpoc/planrprt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-005 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/planrprt/insert.do, /cpoc/planrprt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/planrprt/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-007 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-008 — 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-SC-CPC_010303_02-011 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-012 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_02 | REQ-FN-CPC_010303_02-013 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-001 — '표 #1' 목록에 부서, 계획년월, 점검계획기간, 점검대상부서, 교육대상부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/planrprt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/planrprt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/planrprt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/planrprt/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-006 — 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-SC-CPC_010303_03-009 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_03 | REQ-FN-CPC_010303_03-011 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_04 | REQ-FN-CPC_010303_04-001 — 검색 조건(계획년월, 점검계획기간, ~, 상태, 검색구분, 검색어)으로 사무점검 계획 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_04 | REQ-FN-CPC_010303_04-002 — '검색 결과 총 n 건' 목록에 계획년월, 점검명, 점검계획기간, 점검대상부서, 교육대상부서, 상태 컬럼을 표시해야 한다 (정렬: 계획년월, 점검명, 점검계획기간, 점검대상부서,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_04 | REQ-FN-CPC_010303_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_04 | REQ-FN-CPC_010303_04-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_04 | REQ-FN-CPC_010303_04-005 — 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_04 | REQ-SC-CPC_010303_04-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-001 — 검색 조건(계획년월, 점검계획기간, ~, 검색구분, 검색어)으로 사무점검 계획 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 보고부서, 계획년월, 점검명, 점검계획기간, 점검대상부서, 교육대상부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-004 — [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpoc/plan/popup/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-006 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-FN-CPC_010303_05-007 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_05 | REQ-SC-CPC_010303_05-011 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-001 — '표 #1' 목록에 부서, 점검자, 점검일자, 전점검월, 점검대상기간, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-002 — '표 #2' 목록에 부서, 교육일자, 교육지역/장소, 교육대상자, 교육내용, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-003 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-004 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-006 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/plan/insert.do, /cpoc/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-007 — [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpoc/plan/insert.do, /cpoc/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-008 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-009 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-010 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-SC-CPC_010303_07-013 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 확정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_07 | REQ-FN-CPC_010303_07-014 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-001 — '표 #1' 목록에 부서, 점검자, 점검일자, 전점검월, 점검대상기간 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-002 — '표 #2' 목록에 부서, 교육일자, 교육지역/장소, 교육대상자, 교육내용 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-003 — 검토의견, 검토자, 검토일자 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpoc/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/plan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpoc/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-SC-CPC_010303_08-010 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPC_010303_08 | REQ-FN-CPC_010303_08-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
