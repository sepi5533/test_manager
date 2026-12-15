# JSP → React 전환 요구사항 정의서 — CPS_020304 협회심의필번호 등록

> 근거: `blueit/docs/screen_analize.pdf` 4.13 내부통제 관리(현업(집행)부서) No.130 · 메뉴 ID CPS_020304 · 진입 URL `/cpad/asoc/list.do`  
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
| 포함 범위 | CPS_020304 메뉴(내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록) 화면 JSP 4본: CpadAsocList, CpadAsocView, CpadAsocPopupRegist, CpadAsocPopupView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 광고 종류 | 공통코드 CPW_113 — 인쇄물광고(안내장,제안서), 인쇄물광고(리플렛), 인쇄물광고(상품설명서), 온라인광고, 방송광고, 홈쇼핑 판매광고, 간행물광고, 게시물광고, 리크루팅 광고, 교육용 자료, 기타 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_020304_01 | 협회심의필번호 등록 목록 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | /WEB-INF/jsp/cpad/asoc/CpadAsocList.jsp | /cpad/asoc/list.do, /cpad/asoc/search.do | CpadAsocController.list(), CpadAsocController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_020304_02 | 협회심의필번호 등록 상세 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | /WEB-INF/jsp/cpad/asoc/CpadAsocView.jsp | /cpad/asoc/view.do | CpadAsocController.view() | 상세 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPS_020304_03 | 협회심의필번호 등록 팝업 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | /WEB-INF/jsp/cpad/asoc/CpadAsocPopupRegist.jsp | /cpad/asoc/popup/modify.do, /cpad/asoc/popup/regist.do | CpadAsocPopupController.modify(), CpadAsocPopupController.regist() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPS_020304_04 | 협회심의필번호 등록 팝업 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | /WEB-INF/jsp/cpad/asoc/CpadAsocPopupView.jsp | /cpad/asoc/popup/view.do | CpadAsocPopupController.view() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |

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
| /WEB-INF/jsp/cpad/requst/IncCpadRequstView.jsp | 업무 공통 조각 화면(IncCpadRequstView) | 9 | <IncCpadRequstView /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |

## 3. 화면 상세 분석

### 3.1 [CPS_020304_01] 협회심의필번호 등록 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020304_01 / 협회심의필번호 등록 목록 |
| JSP 경로 | /WEB-INF/jsp/cpad/asoc/CpadAsocList.jsp (121 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpad/asoc/list.do); CpadAsocController.list → /cpad/asoc/list.do; CpadAsocController.list → /cpad/asoc/search.do |
| 호출 파라미터 | advrtsDlbrtId |
| 화면 목적 | 현업(집행)부서 담당자가 협회심의필번호 등록 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 종류, 의뢰일자, ~, 확정자료등록여부, 유형, 검색구분, 검색어, 조회 버튼 | 검색 조건 7개 · 조회 시 goAction/ajax 호출 | cpad/asoc/CpadAsocList.jsp:L8-L60 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 페이징 | 행 클릭: fn_view('${r.advrtsDlbrtId}'); | cpad/asoc/CpadAsocList.jsp:L68-L108 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpad/asoc/CpadAsocList.jsp:L109 |
| 버튼 영역 | 검색, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/asoc/CpadAsocList.jsp:L54-L63 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 종류 | srchKndCdId | 선택(콤보) | N | 전체 | - | ${cpadAsocVO.srchKndCdId} | 공통코드 CPW_113(광고 종류) | 검색 조건 · L12 |
| 2 | 의뢰일자 | srchBgnde | 날짜 | N | - | date | ${cpadAsocVO.srchBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchEndde | 날짜 | N | - | date | ${cpadAsocVO.srchEndde} | - | 검색 조건 · L23 |
| 4 | 확정자료등록여부 | srchDscndtaAt | 선택(콤보) | N | 전체 | - | ${cpadAsocVO.srchDscndtaAt} | 고정 옵션 | 검색 조건 · L28 |
| 5 | 유형 | srchTyCdId | 선택(콤보) | N | - | - | ${cpadAsocVO.srchTyCdId} | 공통코드 Y;1(코드) | 검색 조건 · L38 |
| 6 | 검색구분 | srchTy | 선택(콤보) | N | 광고명칭 | - | ${cpadAsocVO.srchTy} | 고정 옵션 | 검색 조건 · L42 |
| 7 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpadAsocVO.srchWrd} | - | 검색 조건 · L51 |
| 8 | 접수번호 | rceptNo | 출력(그리드) | - | - | - | ${list[].rceptNo} | - | 목록 표 #1 L68 · 정렬키 RCEPT_NO |
| 9 | 종류 | kndCdNm | 출력(그리드) | - | - | - | ${list[].kndCdNm} | - | 목록 표 #1 L68 · 정렬키 KND_CD_ID |
| 10 | 광고명칭 | advrtsNm | 출력(그리드) | - | - | - | ${list[].advrtsNm} | - | 목록 표 #1 L68 · 정렬키 ADVRTS_NM |
| 11 | 의뢰일자 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L68 · 정렬키 UPD_DT |
| 12 | 의뢰자 | clientNm | 출력(그리드) | - | - | - | ${list[].clientNm} | - | 목록 표 #1 L68 · 정렬키 CLIENT_NM |
| 13 | 심의필번호 | dlbrtNo | 출력(그리드) | - | - | - | ${list[].dlbrtNo} | - | 목록 표 #1 L68 · 정렬키 DLBRT_NO |
| 14 | 협회심의필번호 | asocDlbrtNo | 출력(그리드) | - | - | - | ${list[].asocDlbrtNo} | - | 목록 표 #1 L68 · 정렬키 ASOC_DLBRT_NO |
| 15 | 확정자료등록여부 | dscndtaAt | 출력(그리드) | - | - | - | ${list[].dscndtaAt} | - | 목록 표 #1 L68 · 정렬키 DSCNDTA_AT |
| 16 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadAsocVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpad/asoc/search.do / goAction | 페이지 새로고침(목록 재조회) | cpad/asoc/CpadAsocList.jsp:L54 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpad/asoc/exceldown.do / goAction | 엑셀 파일 다운로드 | cpad/asoc/CpadAsocList.jsp:L63 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpad/asoc/view.do / fn_view | 페이지 이동(새로고침) | cpad/asoc/CpadAsocList.jsp:L68 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L95 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpadAsocVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (advrtsDlbrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchKndCdId" queryKey="selectCodeList" paramVal="CPW_113"> | 공통코드 CPW_113(광고 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_113" /> + /api/codes/CPW_113 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTyCdId" queryKey="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" paramVal="Y;1"> | 공통 조회(com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" /> + 참조 데이터 API | L38 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L109 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L54 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L109 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L84 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L17 |

화면 스크립트 함수: `fn_view()` L116

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cpad/asoc/exceldown.do) | 호출 | advrtsDlbrtId | 파일 다운로드 | React: Blob 다운로드 |
| CpadAsocView (/cpad/asoc/view.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020304_01-001 | FN | 검색 조건(종류, 의뢰일자, ~, 확정자료등록여부, 유형, 검색구분, 검색어)으로 협회심의필번호 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_020304_01-002 | FN | '검색 결과 총 n 건' 목록에 접수번호, 종류, 광고명칭, 의뢰일자, 의뢰자, 심의필번호, 협회심의필번호, 확정자료등록여부 컬럼을 표시해야 한다 (정렬: 접수번호, 종류, 광고명칭, 의뢰일자, 의뢰자, 심의필번호, 협회심의필번호, 확정자료등록여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020304_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpad/asoc/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_020304_01-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpad/asoc/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_020304_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPS_020304_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_020304_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpad/asoc/list.do, /cpad/asoc/search.do, /cpad/asoc/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_020304_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020304_01-009 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_020304_02] 협회심의필번호 등록 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020304_02 / 협회심의필번호 등록 상세 |
| JSP 경로 | /WEB-INF/jsp/cpad/asoc/CpadAsocView.jsp (356 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpad/requst/IncCpadRequstView.jsp, /sanctn/incSanctn.do, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpadAsocController.view → /cpad/asoc/view.do |
| 호출 파라미터 | advrtsDlbrtId |
| 화면 목적 | 현업(집행)부서 담당자가 협회심의필번호 등록 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #3 | 그리드(4개 컬럼) | - | cpad/asoc/CpadAsocView.jsp:L105-L132 |
| 목록 영역 — 표 #4 | 그리드(5개 컬럼) | 행 클릭: fn_opnPopupView('${r.acptncDeptId}','${r.opnSn}'); | cpad/asoc/CpadAsocView.jsp:L141-L169 |
| 목록 영역 — 표 #5 | 그리드(4개 컬럼) | - | cpad/asoc/CpadAsocView.jsp:L175-L207 |
| 목록 영역 — 표 #6 | 그리드(4개 컬럼) | 행 클릭: fn_asocPopupView('${r.asocinfoSn}'); | cpad/asoc/CpadAsocView.jsp:L216-L241 |
| 입력/표시 영역 — 표 #1 | 최종의견, 파일첨부 | 항목 2개 | cpad/asoc/CpadAsocView.jsp:L30-L47 |
| 입력/표시 영역 — 표 #2 | 심의필번호, 검토자, 검토일, 검토의견, 준법감시인 요약 점검표 | 항목 5개 | cpad/asoc/CpadAsocView.jsp:L53-L82 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpad/asoc/CpadAsocView.jsp:L17 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpad/asoc/CpadAsocView.jsp:L42 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpad/asoc/CpadAsocView.jsp:L77 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpad/asoc/CpadAsocView.jsp:L196 |
| 버튼 영역 | 목록, 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/asoc/CpadAsocView.jsp:L87-L214 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 규정항목 | sehighChkiemCn | 출력(그리드) | - | - | - | ${clist[].sehighChkiemCn} | - | 목록 표 #3 L105 |
| 2 | 구분 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #3 L105 |
| 3 | 항목명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L105 |
| 4 | 결과 | typeDisabled | 출력(그리드) | - | - | - | ${clist[].typeDisabled} | - | 목록 표 #3 L105 |
| 5 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${opnList[].seCdNm} | - | 목록 표 #4 L141 |
| 6 | 제목 | opnSj | 출력(그리드) | - | - | - | ${opnList[].opnSj} | - | 목록 표 #4 L141 |
| 7 | 부서 | acptncDeptNm | 출력(그리드) | - | - | - | ${opnList[].acptncDeptNm} | - | 목록 표 #4 L141 |
| 8 | 등록일 | updDt | 출력(그리드) | - | - | - | ${opnList[].updDt} | - | 목록 표 #4 L141 |
| 9 | 등록자 | wrterNm | 출력(그리드) | - | - | - | ${opnList[].wrterNm} | - | 목록 표 #4 L141 |
| 10 | 확정자료내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L175 |
| 11 | 파일첨부 | unityId | 출력(그리드) | - | - | - | ${dscndtaList[].unityId} | - | 목록 표 #5 L175 |
| 12 | 등록일 | updDt | 출력(그리드) | - | - | - | ${dscndtaList[].updDt} | - | 목록 표 #5 L175 |
| 13 | 등록자 | wrterNm | 출력(그리드) | - | - | - | ${dscndtaList[].wrterNm} | - | 목록 표 #5 L175 |
| 14 | 제목 | asocinfoSn | 출력(그리드) | - | - | - | ${asocList[].asocinfoSn} | - | 목록 표 #6 L216 |
| 15 | 협회심의필번호 | asocDlbrtNo | 출력(그리드) | - | - | - | ${asocList[].asocDlbrtNo} | - | 목록 표 #6 L216 |
| 16 | 등록일 | updDt | 출력(그리드) | - | - | - | ${asocList[].updDt} | - | 목록 표 #6 L216 |
| 17 | 등록자 | wrterNm | 출력(그리드) | - | - | - | ${asocList[].wrterNm} | - | 목록 표 #6 L216 |
| 18 | 최종의견 | lastAdvrtsOpn | 장문(textarea) | - | - | - | ${cpadAsocVO.lastAdvrtsOpn} | - | 출력 · 표 #1 L30 |
| 19 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L30 |
| 20 | 심의필번호 | dlbrtNo | 표시(조회) | - | - | - | ${cpadRequstVO.dlbrtNo} | - | 출력 · 표 #2 L53 |
| 21 | 검토자 | exmntUserNm | 표시(조회) | - | - | - | ${cpadRequstVO.exmntUserNm} | - | 출력 · 표 #2 L53 |
| 22 | 검토일 | exmntDe | 표시(조회) | - | - | date | ${cpadRequstVO.exmntDe} | - | 출력 · 표 #2 L53 |
| 23 | 검토의견 | exmntCn | 장문(textarea) | - | - | - | ${cpadAsocVO.exmntCn} | - | 출력 · 표 #2 L53 |
| 24 | 준법감시인 요약 점검표 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L53 |
| 25 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadAsocVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpad/asoc/search.do / goSrchList | 화면 내 처리 | cpad/asoc/CpadAsocView.jsp:L87 |
| 2 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpad/acptnc/opn/regist.do / fn_opnPopupRegist | 화면 내 처리 | cpad/asoc/CpadAsocView.jsp:L139, cpad/asoc/CpadAsocView.jsp:L275 |
| 3 | 추가 | click | 팝업 등록 화면 | 스크립트 처리(URL 참조) | /cpad/asoc/popup/regist.do / fn_asocPopupRegist | 화면 내 처리 | cpad/asoc/CpadAsocView.jsp:L214, cpad/asoc/CpadAsocView.jsp:L311 |
| 4 | 목록 행(표 #4) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpad/acptnc/opn/view.do / fn_opnPopupView | 화면 내 처리 | cpad/asoc/CpadAsocView.jsp:L141 |
| 5 | 목록 행(표 #6) | click | 행 선택 → 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cpad/asoc/popup/view.do / fn_asocPopupView | 화면 내 처리 | cpad/asoc/CpadAsocView.jsp:L216 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpadRequstVO.exmntCn}"> | 데이터 존재 여부에 따른 표시 — !empty cpadRequstVO.exmntCn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:set> | <c:set var="aDeptNm" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="aSanctnId" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| JSTL <c:set> | <c:set var="aSanctnId" value="${aSanctnId};${r.sanctnId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:set> | <c:set var="aDeptNm" value="${aDeptNm};[검수]${r.acptncDeptNm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L13 |
| JSTL <c:forEach> | <c:forEach items="${dptList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L11 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L121 |
| JSTL <c:forEach> | <c:forEach items="${opnList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L159 |
| JSTL <c:forEach> | <c:forEach items="${dscndtaList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L191 |
| <spring:message> | 다국어 메시지 키 34건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L29 |
| <form:form> | <form:form commandName="cpadAsocVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (advrtsDlbrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L17 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L42 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L77 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L196 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpad/requst/IncCpadRequstView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpadRequstView)) | <IncCpadRequstView /> | L26 |
| <validator:javascript> | <validator:javascript formName="cpadAsocVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpadAsocVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L291 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L326 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L271 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L250 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L302 |
| 탭 전환 | 인라인 <script> 함수 | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L94 |

화면 스크립트 함수: `ctbRowspan()` L257, `fn_detail()` L263, `fn_popupView()` L268, `fn_opnPopupRegist()` L275, `fn_opnPopupView()` L282, `fn_opnPopupList()` L289, `fn_asocPopupRegist()` L311, `fn_asocPopupView()` L318, `fn_delete()` L325, `fn_asocPopupList()` L336

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadAsocList (/cpad/asoc/search.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadAcptncOpnRegist (/cpad/acptnc/opn/regist.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadAsocPopupRegist (/cpad/asoc/popup/regist.do) | 팝업 | advrtsDlbrtId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpadAcptncOpnView (/cpad/acptnc/opn/view.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadAsocPopupView (/cpad/asoc/popup/view.do) | 팝업 | advrtsDlbrtId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 비동기 목록 조회 (/cpad/acptnc/opn/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 팝업 비동기 삭제 (/cpad/asoc/popup/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 팝업 비동기 목록 조회 (/cpad/asoc/popup/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId, psanctnIdArr, psanctnHead, psanctnHeadArr | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020304_02-001 | FN | '표 #3' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_020304_02-002 | FN | '표 #4' 목록에 구분, 제목, 부서, 등록일, 등록자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPS_020304_02-003 | FN | '표 #5' 목록에 확정자료내용, 파일첨부, 등록일, 등록자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPS_020304_02-004 | FN | '표 #6' 목록에 제목, 협회심의필번호, 등록일, 등록자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #6, ③ |
| REQ-FN-CPS_020304_02-005 | FN | 최종의견, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020304_02-006 | FN | 심의필번호, 검토자, 검토일, 검토의견, 준법감시인 요약 점검표 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_020304_02-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/asoc/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_020304_02-008 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpad/acptnc/opn/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_020304_02-009 | FN | [추가] 기능을 제공해야 한다 — 팝업 등록 화면 (/cpad/asoc/popup/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_020304_02-010 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-FN-CPS_020304_02-011 | FN | 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-CPS_020304_02-012 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPS_020304_02-013 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_020304_02-014 | DT | 화면에서 사용하는 서버 요청 12건(/cpad/asoc/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpad/asoc/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_020304_02-015 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020304_02-016 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_020304_02-017 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_020304_03] 협회심의필번호 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020304_03 / 협회심의필번호 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpad/asoc/CpadAsocPopupRegist.jsp (82 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpadAsocPopupController.modify → /cpad/asoc/popup/modify.do; CpadAsocPopupController.regist → /cpad/asoc/popup/regist.do |
| 호출 파라미터 | advrtsDlbrtId |
| 화면 목적 | 현업(집행)부서 담당자가 협회심의필번호 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 승인여부, 승인일자, 협회심의필번호, 제목, 협회의견, 파일첨부 | 항목 6개 · 필수 4개 | cpad/asoc/CpadAsocPopupRegist.jsp:L13-L55 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpad/asoc/CpadAsocPopupRegist.jsp:L50 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/asoc/CpadAsocPopupRegist.jsp:L58 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 승인여부 | confmAt | 라디오 | Y | - | - | ${cpadAsocPopupVO.confmAt} | - | 입력 · 표 #1 L13 |
| 2 | 승인일자 | confmDe | 날짜 | Y | - | date | ${cpadAsocPopupVO.confmDe} | - | 입력 · 표 #1 L13 |
| 3 | 협회심의필번호 | asocDlbrtNo | 텍스트 | N | - | 최대 100 byte | ${cpadAsocPopupVO.asocDlbrtNo} | - | 입력 · 표 #1 L13 |
| 4 | 제목 | asocinfoSj | 텍스트 | Y | - | 최대 500 byte | ${cpadAsocPopupVO.asocinfoSj} | - | 입력 · 표 #1 L13 |
| 5 | 협회의견 | asocOpn | 장문(textarea) | N | - | 최대 4000 byte | ${cpadAsocPopupVO.asocOpn} | - | 입력 · 표 #1 L13 |
| 6 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 7 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadAsocPopupVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 팝업 등록 처리, 팝업 수정 처리 | form submit(POST) | /cpad/asoc/popup/insert.do, /cpad/asoc/popup/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpad/asoc/CpadAsocPopupRegist.jsp:L58, cpad/asoc/CpadAsocPopupRegist.jsp:L65 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpadAsocPopupVO.asocinfoSn}"> | 데이터 존재 여부에 따른 표시 — empty cpadAsocPopupVO.asocinfoSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpadAsocPopupVO.confmDe}"> | 데이터 존재 여부에 따른 표시 — !empty cpadAsocPopupVO.confmDe | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L31 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="tmNowDate" value="${ sdate }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L30 |
| JSTL <c:set> | <c:set var="tmNowDate" value="${ cpadAsocPopupVO.confmDe }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L31 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpadAsocPopupVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (advrtsDlbrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L50 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpadAsocPopupVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L78 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L50 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L66 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L73 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L32 |

화면 스크립트 함수: `fn_save()` L65

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 팝업 등록 처리 (/cpad/asoc/popup/insert.do) | 팝업 | advrtsDlbrtId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 팝업 수정 처리 (/cpad/asoc/popup/update.do) | 팝업 | advrtsDlbrtId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020304_03-001 | FN | 승인여부, 승인일자, 협회심의필번호, 제목, 협회의견, 파일첨부 항목을 입력·수정해야 한다 (필수: 승인여부, 승인일자, 제목, 파일첨부). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020304_03-002 | FN | [저장] 기능을 제공해야 한다 — 팝업 등록 처리, 팝업 수정 처리 (/cpad/asoc/popup/insert.do, /cpad/asoc/popup/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPS_020304_03-003 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPS_020304_03-004 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_020304_03-005 | DT | 화면에서 사용하는 서버 요청 5건(/cpad/asoc/popup/modify.do, /cpad/asoc/popup/regist.do, /file/fileUpload.do, /cpad/asoc/popup/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_020304_03-006 | BR | 필수 항목(승인여부, 승인일자, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_020304_03-007 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020304_03-008 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.4 [CPS_020304_04] 협회심의필번호 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020304_04 / 협회심의필번호 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpad/asoc/CpadAsocPopupView.jsp (75 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpadAsocPopupController.view → /cpad/asoc/popup/view.do |
| 호출 파라미터 | advrtsDlbrtId, asocinfoSn |
| 화면 목적 | 현업(집행)부서 담당자가 협회심의필번호 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 승인여부, 승인일자, 협회심의필번호, 제목, 협회의견, 파일첨부 | 항목 6개 · 필수 3개 | cpad/asoc/CpadAsocPopupView.jsp:L11-L49 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpad/asoc/CpadAsocPopupView.jsp:L44 |
| 버튼 영역 | 수정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/asoc/CpadAsocPopupView.jsp:L53 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 승인여부 | confmAt | 라디오 | Y | - | - | ${cpadAsocPopupVO.confmAt} | - | 입력 · 표 #1 L11 |
| 2 | 승인일자 | confmDe | 표시(조회) | - | - | date | ${cpadAsocPopupVO.confmDe} | - | 출력 · 표 #1 L11 |
| 3 | 협회심의필번호 | asocDlbrtNo | 표시(조회) | - | - | 최대 100 byte | ${cpadAsocPopupVO.asocDlbrtNo} | - | 출력 · 표 #1 L11 |
| 4 | 제목 | asocinfoSj | 표시(조회) | - | - | 최대 500 byte | ${cpadAsocPopupVO.asocinfoSj} | - | 출력 · 표 #1 L11 |
| 5 | 협회의견 | asocOpn | 장문(textarea) | - | - | 최대 4000 byte | ${cpadAsocPopupVO.asocOpn} | - | 출력 · 표 #1 L11 |
| 6 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L11 |
| 7 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadAsocPopupVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L7 |
| 8 | asocinfoSn | asocinfoSn | hidden | - | - | - | ${cpadAsocPopupVO.asocinfoSn} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 수정 | click | 팝업 수정 화면 | form submit(POST) | /cpad/asoc/popup/modify.do / goAction | 페이지 이동(새로고침) | cpad/asoc/CpadAsocPopupView.jsp:L53 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpadAsocPopupVO.modifyAt eq 'Y'}"> | 조건부 표시 — cpadAsocPopupVO.modifyAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cpadAsocPopupVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 2건 (advrtsDlbrtId, asocinfoSn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L44 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpadAsocPopupVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L53 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L71 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L60 |

화면 스크립트 함수: `openerReload()` L69

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadAsocPopupRegist (/cpad/asoc/popup/modify.do) | 팝업 | advrtsDlbrtId, asocinfoSn | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener. | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020304_04-001 | FN | 승인여부, 승인일자, 협회심의필번호, 제목, 협회의견, 파일첨부 항목을 입력·수정해야 한다 (필수: 승인여부, 승인일자, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020304_04-002 | FN | [수정] 기능을 제공해야 한다 — 팝업 수정 화면 (/cpad/asoc/popup/modify.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPS_020304_04-003 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_020304_04-004 | DT | 화면에서 사용하는 서버 요청 4건(/cpad/asoc/popup/view.do, /file/fileList.do, /cpad/asoc/popup/modify.do, /cpad/asoc/popup/regist.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_020304_04-005 | BR | 필수 항목(승인여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_020304_04-006 | SC | 버튼유형(COM_020) 권한에 따라 [수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020304_04-007 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_020304_01 | /cpad/asoc/list.do | POST | 화면 진입(GET/POST) | srchKndCdId, srchBgnde, srchEndde, srchDscndtaAt, srchTyCdId, srchTy, srchWrd | ModelAndView → CpadAsocList | CpadAsocController.list (GenericController) | 목록 조회 |
| 2 | CPS_020304_01 | /cpad/asoc/search.do | POST | 화면 진입(GET/POST) | srchKndCdId, srchBgnde, srchEndde, srchDscndtaAt, srchTyCdId, srchTy, srchWrd | ModelAndView → CpadAsocList | CpadAsocController.list (GenericController) | 목록 조회 |
| 3 | CPS_020304_01 | /cpad/asoc/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpadAsocController.exceldown | 엑셀 다운로드 |
| 4 | CPS_020304_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPS_020304_01 | /cpad/asoc/view.do | POST | form submit(POST) | srchKndCdId, srchBgnde, srchEndde, srchDscndtaAt, srchTyCdId, srchTy, srchWrd | ModelAndView → CpadAsocView | CpadAsocController.view (GenericController) | 상세 조회 |
| 6 | CPS_020304_02 | /cpad/asoc/view.do | POST | 화면 진입(GET/POST) | lastAdvrtsOpn, lastUnityId, dlbrtNo, exmntUserNm, exmntDe, exmntCn, exmntUnityId | ModelAndView → CpadAsocView | CpadAsocController.view (GenericController) | 상세 조회 |
| 7 | CPS_020304_02 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 8 | CPS_020304_02 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 9 | CPS_020304_02 | /cpad/asoc/search.do | POST | 스크립트 처리 | - | ModelAndView → CpadAsocList | CpadAsocController.list (GenericController) | 목록 조회 |
| 10 | CPS_020304_02 | /cpad/acptnc/popup/view.do | POST | 스크립트 처리(URL 참조) | lastAdvrtsOpn, lastUnityId, dlbrtNo, exmntUserNm, exmntDe, exmntCn, exmntUnityId | ModelAndView → CpadAcptncPopupView | CpadAcptncController.popupView | 팝업 상세 조회 |
| 11 | CPS_020304_02 | /cpad/acptnc/opn/regist.do | POST | 스크립트 처리(URL 참조) | lastAdvrtsOpn, lastUnityId, dlbrtNo, exmntUserNm, exmntDe, exmntCn, exmntUnityId | ModelAndView → CpadAcptncOpnRegist | CpadAcptncOpnController.regist | 등록 화면 |
| 12 | CPS_020304_02 | /cpad/acptnc/opn/view.do | POST | 스크립트 처리(URL 참조) | lastAdvrtsOpn, lastUnityId, dlbrtNo, exmntUserNm, exmntDe, exmntCn, exmntUnityId | ModelAndView → CpadAcptncOpnView | CpadAcptncOpnController.view | 상세 조회 |
| 13 | CPS_020304_02 | /cpad/acptnc/opn/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadAcptncOpnController.ajaxListAll | 비동기 목록 조회 |
| 14 | CPS_020304_02 | /cpad/asoc/popup/regist.do | POST | 스크립트 처리(URL 참조) | lastAdvrtsOpn, lastUnityId, dlbrtNo, exmntUserNm, exmntDe, exmntCn, exmntUnityId | ModelAndView → CpadAsocPopupRegist | CpadAsocPopupController.regist | 팝업 등록 화면 |
| 15 | CPS_020304_02 | /cpad/asoc/popup/view.do | POST | 스크립트 처리(URL 참조) | lastAdvrtsOpn, lastUnityId, dlbrtNo, exmntUserNm, exmntDe, exmntCn, exmntUnityId | ModelAndView → CpadAsocPopupView | CpadAsocPopupController.view | 팝업 상세 조회 |
| 16 | CPS_020304_02 | /cpad/asoc/popup/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadAsocPopupController.ajaxDelete | 팝업 비동기 삭제 |
| 17 | CPS_020304_02 | /cpad/asoc/popup/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadAsocPopupController.ajaxListAll | 팝업 비동기 목록 조회 |
| 18 | CPS_020304_03 | /cpad/asoc/popup/modify.do | POST | 화면 진입(GET/POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | ModelAndView → CpadAsocPopupRegist | CpadAsocPopupController.modify | 팝업 수정 화면 |
| 19 | CPS_020304_03 | /cpad/asoc/popup/regist.do | POST | 화면 진입(GET/POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | ModelAndView → CpadAsocPopupRegist | CpadAsocPopupController.regist | 팝업 등록 화면 |
| 20 | CPS_020304_03 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 21 | CPS_020304_03 | /cpad/asoc/popup/insert.do | POST | form submit(POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | 리다이렉트(PRG) | CpadAsocPopupController.insert (GenericController) | 팝업 등록 처리 |
| 22 | CPS_020304_03 | /cpad/asoc/popup/update.do | POST | form submit(POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | 리다이렉트(PRG) | CpadAsocPopupController.update (GenericController) | 팝업 수정 처리 |
| 23 | CPS_020304_04 | /cpad/asoc/popup/view.do | POST | 화면 진입(GET/POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | ModelAndView → CpadAsocPopupView | CpadAsocPopupController.view | 팝업 상세 조회 |
| 24 | CPS_020304_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 25 | CPS_020304_04 | /cpad/asoc/popup/modify.do | POST | form submit(POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | ModelAndView → CpadAsocPopupRegist | CpadAsocPopupController.modify | 팝업 수정 화면 |
| 26 | CPS_020304_04 | /cpad/asoc/popup/regist.do | POST | form submit(POST) | confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId | ModelAndView → CpadAsocPopupRegist | CpadAsocPopupController.regist | 팝업 등록 화면 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_020304_01 | list | /api/cpad/asoc | GET | ?srchKndCdId&srchBgnde&srchEndde&srchDscndtaAt&srchTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, kndCdNm, advrtsNm, updDt, clientNm, dlbrtNo], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_020304_01 | /cpad/asoc/exceldown.do | /api/cpad/asoc/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_01 | /cpad/asoc/view.do | /api/cpad/asoc/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | cpadAsocVO | /api/cpad/asoc/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | { cpadAsocVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/asoc/search.do | /api/cpad/asoc | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/acptnc/popup/view.do | /api/cpad/acptnc/popup/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/acptnc/opn/regist.do | /api/cpad/acptnc/opn/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/acptnc/opn/view.do | /api/cpad/acptnc/opn/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/acptnc/opn/ajaxListAll.do | /api/cpad/acptnc/opn | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/asoc/popup/regist.do | /api/cpad/asoc/popup/popup/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/asoc/popup/view.do | /api/cpad/asoc/popup/popup/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_02 | /cpad/asoc/popup/ajaxListAll.do | /api/cpad/asoc/popup/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_03 | cpadAsocPopupVO | /api/cpad/asoc/popup/popup/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | { cpadAsocPopupVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_03 | /cpad/asoc/popup/insert.do | /api/cpad/asoc/popup/popup | POST | body: CpadAsocPopupVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_04 | cpadAsocPopupVO | /api/cpad/asoc/popup/popup/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | { cpadAsocPopupVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_020304_04 | /cpad/asoc/popup/regist.do | /api/cpad/asoc/popup/popup/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_113 | 광고 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_113 | React Query, 세션 동안 유지 |
| com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList / Y;1 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) | /api/ref/com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList | React Query, 화면 진입 시 조회 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_020304_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_020304_02 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_020304_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_020304_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 4본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPS_020304_01 | CPS_020304_02 | CPS_020304_03 | CPS_020304_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R |  |  |  |
| TB_COSY_PSN_DEPT | 부서 | R | R |  |  |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R |  |  |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R |  |
| TB_CPAD_CHKIEM | 심의 점검항목 | R | R |  |  |  |
| TB_CPAD_CHKIEM_TYPE | 심의 점검항목 유형 | R | R |  |  |  |
| TB_CPAD_DLBRT | 광고심의 | C, R, U, D | C, R, U, D |  |  |  |
| TB_CPAD_DLBRT_ACPTNC | 광고심의 요청 검수 | C, R, D | C, R, D |  |  |  |
| TB_CPAD_DLBRT_ACPTNC_OPN | 광고심의 요청 검수의견 | C, R, U, D | C, R, U, D |  |  |  |
| TB_CPAD_DLBRT_ASOCINFO | 광고심의 협회정보 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPAD_DLBRT_CHKIEM | 광고심의 요청 점검항목 | C, R, D | C, R, D |  |  |  |
| TB_CPAD_DLBRT_CHKIEM_TYPE | 광고심의 요청 점검항목 유형 | C, R, D | C, R, D |  |  |  |
| TB_CPAD_DLBRT_DCSNDTA | 광고심의 확정자료 | C, R, U, D | C, R, U, D |  |  |  |
| TB_CPAD_DLBRT_EXC_CHKIEM | 광고심의 요청 점검항목 결과 | C, R, D | C, R, D |  |  |  |
| TB_CPAD_DLBRT_EXMNT | 광고심의 검토 | R | R |  |  |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_020304_01 | CpadAsocController | CpadAsocServiceImpl | CpadAsocMapper | cpad/asoc/CpadAsocMapper.xml |
| CPS_020304_02 | CpadAsocController | CpadAsocServiceImpl | CpadAsocMapper | cpad/asoc/CpadAsocMapper.xml |
| CPS_020304_03 | CpadAsocPopupController | CpadAsocPopupServiceImpl | CpadAsocPopupMapper | cpad/asoc/CpadAsocPopupMapper.xml |
| CPS_020304_04 | CpadAsocPopupController | CpadAsocPopupServiceImpl | CpadAsocPopupMapper | cpad/asoc/CpadAsocPopupMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpad/asoc | GET | CpadAsocController.list → CpadAsocServiceImpl → CpadAsocMapper | ?srchKndCdId&srchBgnde&srchEndde&srchDscndtaAt&srchTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, kndCdNm, advrtsNm, updDt, clientNm, dlbrtNo], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/asoc/excel | GET | CpadAsocController.exceldown → CpadAsocServiceImpl → CpadAsocMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/asoc/{advrtsDlbrtId} | GET | CpadAsocController.view → CpadAsocServiceImpl → CpadAsocMapper | path: advrtsDlbrtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/popup/{advrtsDlbrtId} | GET | CpadAcptncController.popupView → CpadAcptncServiceImpl → CpadAcptncMapper | path: advrtsDlbrtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/opn/new | GET | CpadAcptncOpnController.regist → CpadAcptncOpnServiceImpl → CpadAcptncOpnMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/opn/{advrtsDlbrtId} | GET | CpadAcptncOpnController.view → CpadAcptncOpnServiceImpl → CpadAcptncOpnMapper | path: advrtsDlbrtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/opn | GET | CpadAcptncOpnController.ajaxListAll → CpadAcptncOpnServiceImpl → CpadAcptncOpnMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/asoc/popup/popup/new | GET | CpadAsocPopupController.regist → CpadAsocPopupServiceImpl → CpadAsocPopupMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/asoc/popup/popup/{advrtsDlbrtId} | GET | CpadAsocPopupController.view → CpadAsocPopupServiceImpl → CpadAsocPopupMapper | path: advrtsDlbrtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/asoc/popup/popup | GET | CpadAsocPopupController.ajaxListAll → CpadAsocPopupServiceImpl → CpadAsocPopupMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/asoc/popup/popup | POST | CpadAsocPopupController.insert → CpadAsocPopupServiceImpl → CpadAsocPopupMapper | body: CpadAsocPopupVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_020304_04 | 조건부 표시: cpadAsocPopupVO.modifyAt eq 'Y' 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/asoc/CpadAsocPopupView.jsp:L53 |
| BR-002 | 전 화면 | trsmTargetArr() — 검수 담당자 및 의뢰자 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadAcptncOpnServiceImpl.java:L58 |
| BR-003 | 전 화면 | comSaveSub() — 점검항목 저장 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L84 |
| BR-004 | 전 화면 | comDeleteSub() — 점검항목 결과 및 검수부서 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L119 |
| BR-005 | 전 화면 | acptncUpdate() — 최종의견 등록 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L126 |
| BR-006 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), CPW_118_002(검수)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L146 |
| BR-007 | 전 화면 | trsmTargetArr() — 검수 담당자 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L192 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 승인여부(confmAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpad/asoc/CpadAsocPopupRegist.jsp:L21 |
| 승인일자(confmDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpad/asoc/CpadAsocPopupRegist.jsp:L28 |
| 제목(asocinfoSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpad/asoc/CpadAsocPopupRegist.jsp:L40 |
| 승인여부(confmAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | validator/cpad/asoc/CpadAsocPopup.xml |
| 승인일자(confmDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | validator/cpad/asoc/CpadAsocPopup.xml |
| 협회심의필번호(asocDlbrtNo) | 최대 100 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | validator/cpad/asoc/CpadAsocPopup.xml |
| 제목(asocinfoSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | validator/cpad/asoc/CpadAsocPopup.xml |
| 협회의견(asocOpn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadAsocPopupVO) | Zod 스키마 + 서버 @Valid | validator/cpad/asoc/CpadAsocPopup.xml |
| 승인여부(confmAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpad/asoc/CpadAsocPopupView.jsp:L19 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpad/asoc/CpadAsocView.jsp:L326 |
| MSG-002 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpad/asoc/CpadAsocPopupRegist.jsp:L73 |
| MSG-003 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpad/asoc/CpadAsocPopupRegist.jsp:L77 |
| MSG-004 | 서버 | 광고심의정보 (cpw.cpad.advrtsDlbrtInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 협회정보 (cpw.cpad.asoc.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 접수번호 (cpw.cpad.rceptNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 종류 (cpw.cpad.kndCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 광고명칭 (cpw.cpad.advrtsNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 의뢰일자 (cpw.cpad.reqestDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 의뢰자 (cpw.cpad.clientId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 협회심의여부 (cpw.cpad.asocDlbrtAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 심의필번호 (cpw.cpad.dlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 단계 (cpw.cpad.stageCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 심의신청일 (cpw.cpad.dlbrtRqstdt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 최초사용일 및 사용기간 (cpw.cpad.frstUseDeUsgpd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 대상배포지역 (cpw.cpad.trgetWdtbArea) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 규격 등 실시방법 (cpw.cpad.stndrdMth) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 유사광고의 심의필번호 (cpw.cpad.similrAdvrtsDlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 최종의견 (cpw.cpad.lastAdvrtsOpn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 검토의견 (cpw.cpad.exmntCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 확정자료등록여부 (cpw.cpad.dscndtaAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 승인여부 (cpw.cpad.confmAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 승인일자 (cpw.cpad.confmDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 협회심의필번호 (cpw.cpad.asocDlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 제목 (cpw.cpad.asocinfoSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 협회의견 (cpw.cpad.asocOpn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 삭제중 실패하였습니다. (common.msg.delete.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 정상적으로 삭제되었습니다. (common.msg.delete.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 광고선전물 심의 협회심의필번호  목록 (/cpad/asoc/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_020304_01 |
| 광고선전물 심의 협회심의필번호  검색 (/cpad/asoc/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_020304_02 |
| 광고선전물 심의 협회심의필번호  상세조회 (/cpad/asoc/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_020304_03 |
| 광고선전물 심의 협회심의필번호  등록  팝업 ajax 검색 (/cpad/asoc/popup/ajaxListAll.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_020304_04 |
| 광고선전물 심의 협회심의필번호  등록  팝업 상세조회 (/cpad/asoc/popup/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_020304_05 |
| 광고선전물 심의 협회심의필번호  등록  팝업 등록화면 (/cpad/asoc/popup/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_020304_06 |
| 광고선전물 심의 협회심의필번호  등록  팝업 수정화면 (/cpad/asoc/popup/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_020304_07 |
| 광고선전물 심의 협회심의필번호  등록  팝업 입력처리 (/cpad/asoc/popup/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_020304_08 |
| 광고선전물 심의 협회심의필번호  등록  팝업 수정처리 (/cpad/asoc/popup/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_020304_09 |
| 광고선전물 심의 협회심의필번호  등록  팝업 ajax삭제처리 (/cpad/asoc/popup/ajaxDelete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_020304_10 |
| 광고선전물 심의 협회심의필번호  엑셀다운 (/cpad/asoc/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_020304_11 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 35곳, 태그 본문 EL 직접 출력 1곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: advrtsDlbrtId, asocinfoSn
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
| CPS_020304_01 | /cpad/asoc/list.do, /cpad/asoc/search.do | /cpad/asoc | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_020304_02 | /cpad/asoc/view.do | /cpad/asoc/:advrtsDlbrtId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_020304_03 | /cpad/asoc/popup/modify.do, /cpad/asoc/popup/regist.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_020304_04 | /cpad/asoc/popup/view.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_020304_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_020304_01, CPS_020304_02 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_020304_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_020304_01, CPS_020304_02, CPS_020304_03, CPS_020304_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_020304_01 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPS_020304_03, CPS_020304_04 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_020304_02, CPS_020304_03 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_020304_03 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_020304_02, CPS_020304_04 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_020304_02 |  |
| 업무 | <CpadAsocList /> | cpad/asoc/CpadAsocList.jsp | CPS_020304_01 | 목록 |
| 업무 | <CpadAsocView /> | cpad/asoc/CpadAsocView.jsp | CPS_020304_02 | 상세 |
| 업무 | <CpadAsocPopupRegist /> | cpad/asoc/CpadAsocPopupRegist.jsp | CPS_020304_03 | 팝업 |
| 업무 | <CpadAsocPopupView /> | cpad/asoc/CpadAsocPopupView.jsp | CPS_020304_04 | 팝업 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_020304_01, CPS_020304_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_020304_01, CPS_020304_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_020304_03, CPS_020304_04 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPS_020304_02 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPS_020304_02, CPS_020304_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPS_020304_03, CPS_020304_04 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_020304_01, CPS_020304_02, CPS_020304_03, CPS_020304_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_020304_01 | REQ-FN-CPS_020304_01-001 — 검색 조건(종류, 의뢰일자, ~, 확정자료등록여부, 유형, 검색구분, 검색어)으로 협회심의필번호 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_01 | REQ-FN-CPS_020304_01-002 — '검색 결과 총 n 건' 목록에 접수번호, 종류, 광고명칭, 의뢰일자, 의뢰자, 심의필번호, 협회심의필번호, 확정자료등록여부 컬럼을 표시해야 한다 (정렬: 접수번호, 종류, 광고명 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_01 | REQ-FN-CPS_020304_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpad/asoc/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_01 | REQ-FN-CPS_020304_01-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpad/asoc/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_01 | REQ-FN-CPS_020304_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_01 | REQ-SC-CPS_020304_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_01 | REQ-FN-CPS_020304_01-009 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-001 — '표 #3' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-002 — '표 #4' 목록에 구분, 제목, 부서, 등록일, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-003 — '표 #5' 목록에 확정자료내용, 파일첨부, 등록일, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-004 — '표 #6' 목록에 제목, 협회심의필번호, 등록일, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-005 — 최종의견, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-006 — 심의필번호, 검토자, 검토일, 검토의견, 준법감시인 요약 점검표 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/asoc/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-008 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpad/acptnc/opn/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-009 — [추가] 기능을 제공해야 한다 — 팝업 등록 화면 (/cpad/asoc/popup/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-010 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-011 — 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-SC-CPS_020304_02-015 — 버튼유형(COM_020) 권한에 따라 [목록, 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-016 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_02 | REQ-FN-CPS_020304_02-017 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_03 | REQ-FN-CPS_020304_03-001 — 승인여부, 승인일자, 협회심의필번호, 제목, 협회의견, 파일첨부 항목을 입력·수정해야 한다 (필수: 승인여부, 승인일자, 제목, 파일첨부). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_03 | REQ-FN-CPS_020304_03-002 — [저장] 기능을 제공해야 한다 — 팝업 등록 처리, 팝업 수정 처리 (/cpad/asoc/popup/insert.do, /cpad/asoc/popup/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_03 | REQ-BR-CPS_020304_03-006 — 필수 항목(승인여부, 승인일자, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_03 | REQ-SC-CPS_020304_03-007 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_03 | REQ-FN-CPS_020304_03-008 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_04 | REQ-FN-CPS_020304_04-001 — 승인여부, 승인일자, 협회심의필번호, 제목, 협회의견, 파일첨부 항목을 입력·수정해야 한다 (필수: 승인여부, 승인일자, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_04 | REQ-FN-CPS_020304_04-002 — [수정] 기능을 제공해야 한다 — 팝업 수정 화면 (/cpad/asoc/popup/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_04 | REQ-BR-CPS_020304_04-005 — 필수 항목(승인여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_04 | REQ-SC-CPS_020304_04-006 — 버튼유형(COM_020) 권한에 따라 [수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020304_04 | REQ-FN-CPS_020304_04-007 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
