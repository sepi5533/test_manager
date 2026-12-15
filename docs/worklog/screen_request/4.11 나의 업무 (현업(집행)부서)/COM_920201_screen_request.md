# JSP → React 전환 요구사항 정의서 — COM_920201 위임신청

> 근거: `blueit/docs/screen_analize.pdf` 4.11 나의 업무(현업(집행)부서) No.103 · 메뉴 ID COM_920201 · 진입 URL `/cosy/mndt/list.do`  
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
| 포함 범위 | COM_920201 메뉴(나의 업무 > 위임 > 위임신청) 화면 JSP 4본: MndtAllList, MndtList, MndtRegist, MndtView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 위임 종류 | 공통코드 COM_019 — 메뉴권한, 결재 |
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |
| 서버 코드 | 공통코드 COM_013 — 로컬서버, 동기화서버 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_920201_01 | 위임신청 목록 | 나의 업무 > 위임 > 위임신청 | /WEB-INF/jsp/cosy/mndt/MndtAllList.jsp | /cosy/mndt/listAll.do, /cosy/mndt/searchAll.do | MndtController.listAll(), MndtController.listAll() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| COM_920201_02 | 위임신청 목록 | 나의 업무 > 위임 > 위임신청 | /WEB-INF/jsp/cosy/mndt/MndtList.jsp | /cosy/mndt/list.do, /cosy/mndt/search.do | MndtController.list(), MndtController.list() | 목록 | N | 유지 | 상 | 하 |  |
| COM_920201_03 | 위임신청 등록/수정 | 나의 업무 > 위임 > 위임신청 | /WEB-INF/jsp/cosy/mndt/MndtRegist.jsp | /cosy/mndt/regist.do, /cosy/mndt/modify.do | MndtController.regist(), MndtController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| COM_920201_04 | 위임신청 상세 | 나의 업무 > 위임 > 위임신청 | /WEB-INF/jsp/cosy/mndt/MndtView.jsp | /cosy/mndt/view.do | MndtController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |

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
| /WEB-INF/jsp/cocm/com/Common.jsp | 공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등) | 631 | 공통 유틸(utils) · <EmptyState /> |
| /goPagination.do | 페이징 네비게이션 | 210 | <Pagination /> |
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [COM_920201_01] 위임신청 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_920201_01 / 위임신청 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/mndt/MndtAllList.jsp (105 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | MndtController.listAll → /cosy/mndt/listAll.do; MndtController.listAll → /cosy/mndt/searchAll.do |
| 호출 파라미터 | mndtId, srchPage |
| 화면 목적 | 현업(집행)부서 담당자가 위임신청 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 위임종류, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cosy/mndt/MndtAllList.jsp:L10-L33 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.mndtId}'); | cosy/mndt/MndtAllList.jsp:L42-L89 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/mndt/MndtAllList.jsp:L90 |
| 버튼 영역 | 검색, 엑셀다운, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/mndt/MndtAllList.jsp:L30-L37 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 위임종류 | mndtKndCdId | 선택(콤보) | N | 전체 | - | ${mndtVO.mndtKndCdId} | 공통코드 COM_019(위임 종류) | 검색 조건 · L15 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 위임사유 | - | ${mndtVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${mndtVO.srchWrd} | - | 검색 조건 · L27 |
| 4 | 위임사유 | mndtNm | 출력(그리드) | - | - | - | ${list[].mndtNm} | - | 목록 표 #1 L42 · 정렬키 MNDT_NM |
| 5 | 위임기간 | mndtBgnde | 출력(그리드) | - | - | - | ${list[].mndtBgnde} | - | 목록 표 #1 L42 · 정렬키 MNDT_BGNDE |
| 6 | 위임자 | mndtUserNm | 출력(그리드) | - | - | - | ${list[].mndtUserNm} | - | 목록 표 #1 L42 · 정렬키 MNDT_USER_NM |
| 7 | 대리자 | agentUserNm | 출력(그리드) | - | - | - | ${list[].agentUserNm} | - | 목록 표 #1 L42 · 정렬키 AGENT_USER_NM |
| 8 | 위임종류 | mndtKndCdNmAgg | 출력(그리드) | - | - | - | ${list[].mndtKndCdNmAgg} | - | 목록 표 #1 L42 · 정렬키 MNDT_KND_CD_NM_AGG |
| 9 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L42 · 정렬키 STTUS_CD_NM |
| 10 | 위임상태 | sttusCdId | 출력(그리드) | - | - | - | ${list[].sttusCdId} | - | 목록 표 #1 L42 |
| 11 | mndtId | mndtId | hidden | - | - | - | ${mndtVO.mndtId} | - | 화면 간 전달 값 · L6 |
| 12 | srchPage | srchPage | hidden | - | - | - | ${mndtVO.srchPage} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/mndt/searchAll.do / goAction | 페이지 새로고침(목록 재조회) | cosy/mndt/MndtAllList.jsp:L30 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cosy/mndt/exceldown.do / goAction | 엑셀 파일 다운로드 | cosy/mndt/MndtAllList.jsp:L36 |
| 3 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/mndt/regist.do / goAction | 페이지 이동(새로고침) | cosy/mndt/MndtAllList.jsp:L37 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/mndt/view.do / fn_view | 페이지 이동(새로고침) | cosy/mndt/MndtAllList.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_005' && r.mndtEndAt == 'P'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_005'(완료) && r.mndtEndAt == 'P' | 삼항 연산자/switch 렌더링 | L75 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_005' && r.mndtEndAt == 'N'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_005'(완료) && r.mndtEndAt == 'N' | 삼항 연산자/switch 렌더링 | L78 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_005' && r.mndtEndAt == 'Y'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_005'(완료) && r.mndtEndAt == 'Y' | 삼항 연산자/switch 렌더링 | L81 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L65 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L12 |
| <form:form> | <form:form commandName="mndtVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (mndtId, srchPage) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtKndCdId" queryKey="selectCodeList" paramVal="COM_019"> | 공통코드 COM_019(위임 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_019" /> + /api/codes/COM_019 | L15 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L90 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L30 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L90 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L55 |

화면 스크립트 함수: `fn_view()` L98

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cosy/mndt/exceldown.do) | 호출 | mndtId, srchPage | 파일 다운로드 | React: Blob 다운로드 |
| MndtRegist (/cosy/mndt/regist.do) | 이동 | mndtId, srchPage | 페이지 이동(form submit) | React: navigate(route, state) |
| MndtView (/cosy/mndt/view.do) | 이동 | mndtId, srchPage | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_920201_01-001 | FN | 검색 조건(위임종류, 검색구분, 검색어)으로 위임신청 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_920201_01-002 | FN | '검색 결과 총 n 건' 목록에 위임사유, 위임기간, 위임자, 대리자, 위임종류, 상태, 위임상태 컬럼을 표시해야 한다 (정렬: 위임사유, 위임기간, 위임자, 대리자, 위임종류, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_920201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/searchAll.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_920201_01-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cosy/mndt/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_920201_01-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/mndt/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_920201_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-COM_920201_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_920201_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cosy/mndt/listAll.do, /cosy/mndt/searchAll.do, /cosy/mndt/exceldown.do, /cosy/mndt/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_920201_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_920201_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [COM_920201_02] 위임신청 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_920201_02 / 위임신청 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/mndt/MndtList.jsp (140 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cosy/mndt/list.do); MndtController.list → /cosy/mndt/list.do; MndtController.list → /cosy/mndt/search.do |
| 호출 파라미터 | mndtId |
| 화면 목적 | 현업(집행)부서 담당자가 위임신청 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 위임종류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cosy/mndt/MndtList.jsp:L7-L39 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.mndtId}'); | cosy/mndt/MndtList.jsp:L45-L101 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/mndt/MndtList.jsp:L102 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/mndt/MndtList.jsp:L34-L42 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 위임종류 | mndtKndCdId | 선택(콤보) | N | 전체 | - | ${mndtVO.mndtKndCdId} | 공통코드 COM_019(위임 종류) | 검색 조건 · L12 |
| 2 | 상태 | sttusCdId | 선택(콤보) | N | 전체 | - | ${mndtVO.sttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L19 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 위임사유 | - | ${mndtVO.srchTy} | 고정 옵션 | 검색 조건 · L25 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${mndtVO.srchWrd} | - | 검색 조건 · L31 |
| 5 | 위임사유 | mndtNm | 출력(그리드) | - | - | - | ${list[].mndtNm} | - | 목록 표 #1 L45 · 정렬키 MNDT_NM |
| 6 | 위임기간 | mndtBgnde | 출력(그리드) | - | - | - | ${list[].mndtBgnde} | - | 목록 표 #1 L45 · 정렬키 MNDT_BGNDE |
| 7 | 대리자 | agentUserNm | 출력(그리드) | - | - | - | ${list[].agentUserNm} | - | 목록 표 #1 L45 · 정렬키 AGENT_USER_NM |
| 8 | 위임종류 | mndtKndCdNmAgg | 출력(그리드) | - | - | - | ${list[].mndtKndCdNmAgg} | - | 목록 표 #1 L45 · 정렬키 MNDT_KND_CD_NM_AGG |
| 9 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L45 · 정렬키 STTUS_CD_NM |
| 10 | 위임상태 | sttusCdId | 출력(그리드) | - | - | - | ${list[].sttusCdId} | - | 목록 표 #1 L45 |
| 11 | 취소 | sttusCdId | 출력(그리드) | - | - | - | ${list[].sttusCdId} | - | 목록 표 #1 L45 |
| 12 | mndtId | mndtId | hidden | - | - | - | ${mndtVO.mndtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/mndt/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/mndt/MndtList.jsp:L34 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/mndt/regist.do / goAction | 페이지 이동(새로고침) | cosy/mndt/MndtList.jsp:L42 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/mndt/view.do / fn_view | 페이지 이동(새로고침) | cosy/mndt/MndtList.jsp:L45 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_005' && r.mndtEndAt == 'P'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_005'(완료) && r.mndtEndAt == 'P' | 삼항 연산자/switch 렌더링 | L77 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_005' && r.mndtEndAt == 'N'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_005'(완료) && r.mndtEndAt == 'N' | 삼항 연산자/switch 렌더링 | L80 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_005' && r.mndtEndAt == 'Y'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_005'(완료) && r.mndtEndAt == 'Y' | 삼항 연산자/switch 렌더링 | L83 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L68 |
| <spring:message> | 다국어 메시지 키 23건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="mndtVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (mndtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtKndCdId" queryKey="selectCodeList" paramVal="COM_019"> | 공통코드 COM_019(위임 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_019" /> + /api/codes/COM_019 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L19 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L102 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L34 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L102 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L58 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L119 |

화면 스크립트 함수: `fn_view()` L110, `fn_mndtEnd()` L116, `fn_mndtDel()` L128

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| MndtRegist (/cosy/mndt/regist.do) | 이동 | mndtId | 페이지 이동(form submit) | React: navigate(route, state) |
| MndtView (/cosy/mndt/view.do) | 이동 | mndtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 위임 종료 수정처리 (/cosy/mndt/updateMndtEnd.do) | 처리 | mndtId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cosy/mndt/delete.do) | 처리 | mndtId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_920201_02-001 | FN | 검색 조건(위임종류, 상태, 검색구분, 검색어)으로 위임신청 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_920201_02-002 | FN | '검색 결과 총 n 건' 목록에 위임사유, 위임기간, 대리자, 위임종류, 상태, 위임상태, 취소 컬럼을 표시해야 한다 (정렬: 위임사유, 위임기간, 대리자, 위임종류, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_920201_02-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_920201_02-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/mndt/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_920201_02-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-COM_920201_02-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-COM_920201_02-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_920201_02-008 | DT | 화면에서 사용하는 서버 요청 7건(/cosy/mndt/list.do, /cosy/mndt/search.do, /cosy/mndt/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_920201_02-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [COM_920201_03] 위임신청 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_920201_03 / 위임신청 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/mndt/MndtRegist.jsp (173 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | MndtController.regist → /cosy/mndt/regist.do; MndtController.modify → /cosy/mndt/modify.do |
| 호출 파라미터 | mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde |
| 화면 목적 | 현업(집행)부서 담당자가 위임신청 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 위임사유, 위임설명, 위임종류, 위임기간, 대리자, 파일첨부 | 항목 6개 · 필수 4개 | cosy/mndt/MndtRegist.jsp:L25-L81 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cosy/mndt/MndtRegist.jsp:L17 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cosy/mndt/MndtRegist.jsp:L75 |
| 버튼 영역 | 검색, 목록, 저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/mndt/MndtRegist.jsp:L67-L86 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 위임사유 | mndtNm | 텍스트 | Y | - | 최대 200 byte | ${mndtVO.mndtNm} | - | 입력 · 표 #1 L25 |
| 2 | 위임설명 | mndtDc | 장문(textarea) | N | - | - | ${mndtVO.mndtDc} | - | 입력 · 표 #1 L25 |
| 3 | 위임종류 | mndtKndCdIdArr | 선택(콤보) | Y | - | - | ${mndtVO.mndtKndCdIdArr} | 공통코드 COM_019(위임 종류) | 입력 · 표 #1 L25 |
| 4 | 위임기간 | mndtBgnde | 날짜 | Y | - | date | ${mndtVO.mndtBgnde} | - | 입력 · 표 #1 L25 |
| 5 | 위임기간 | mndtBgnHour | 선택(콤보) | Y | - | - | ${mndtVO.mndtBgnHour} | - | 입력 · 표 #1 L25 |
| 6 | 위임기간 | mndtBgnMin | 선택(콤보) | Y | - | - | ${mndtVO.mndtBgnMin} | - | 입력 · 표 #1 L25 |
| 7 | 위임기간 | mndtEndde | 날짜 | Y | - | date | ${mndtVO.mndtEndde} | - | 입력 · 표 #1 L25 |
| 8 | 위임기간 | mndtEndHour | 선택(콤보) | Y | - | - | ${mndtVO.mndtEndHour} | - | 입력 · 표 #1 L25 |
| 9 | 위임기간 | mndtEndMin | 선택(콤보) | Y | - | - | ${mndtVO.mndtEndMin} | - | 입력 · 표 #1 L25 |
| 10 | 대리자 | agentUserNm | 텍스트 | Y | - | - | ${mndtVO.agentUserNm} | - | 입력 · 표 #1 L25 |
| 11 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L25 |
| 12 | mndtId | mndtId | hidden | - | - | - | ${mndtVO.mndtId} | - | 화면 간 전달 값 · L11 |
| 13 | sttusCdId | sttusCdId | hidden | - | - | - | ${mndtVO.sttusCdId} | - | 화면 간 전달 값 · L12 |
| 14 | mndtUserId | mndtUserId | hidden | - | - | - | ${mndtVO.mndtUserId} | - | 화면 간 전달 값 · L13 |
| 15 | mndtUserBgnde | mndtUserBgnde | hidden | - | - | - | ${mndtVO.mndtUserBgnde} | - | 화면 간 전달 값 · L14 |
| 16 | agentUserId | agentUserId | hidden | - | - | - | ${mndtVO.agentUserId} | - | 화면 간 전달 값 · L68 |
| 17 | agentUserBgnde | agentUserBgnde | hidden | - | - | - | ${mndtVO.agentUserBgnde} | - | 화면 간 전달 값 · L69 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cosy/mndt/MndtRegist.jsp:L67 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/mndt/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/mndt/MndtRegist.jsp:L83 |
| 3 | 저장 | click | 등록 처리, 수정 처리 | 스크립트 처리(URL 참조) | /cosy/mndt/insert.do, /cosy/mndt/update.do / fn_save | 화면 내 처리 | cosy/mndt/MndtRegist.jsp:L84, cosy/mndt/MndtRegist.jsp:L119 |
| 4 | 결재요청 | click | 등록 처리, 수정 처리 | 스크립트 처리(URL 참조) | /cosy/mndt/insert.do, /cosy/mndt/update.do / fn_save | 화면 내 처리 | cosy/mndt/MndtRegist.jsp:L85, cosy/mndt/MndtRegist.jsp:L119 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/mndt/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/mndt/MndtRegist.jsp:L86 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty mndtVO.mndtId}"> | 데이터 존재 여부에 따른 표시 — !empty mndtVO.mndtId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L86 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="setUrl" value="/cosy/mndt/insert.do"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L166 |
| JSTL <c:set> | <c:set var="setUrl" value="/cosy/mndt/update.do"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L167 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty mndtVO.mndtId}"> | 데이터 존재 여부에 따른 표시 — empty mndtVO.mndtId | 삼항 연산자/switch 렌더링 | L8 |
| JSTL <c:choose>/<c:when> | <c:when test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 삼항 연산자/switch 렌더링 | L166 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L32 |
| <form:form> | <form:form commandName="mndtVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 6건 (mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtKndCdIdArr" queryKey="selectCodeList" paramVal="COM_019"> | 공통코드 COM_019(위임 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_019" /> + /api/codes/COM_019 | L44 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtBgnHour" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L55 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtBgnMin" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L56 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtEndHour" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L59 |
| 커스텀 태그 <ct:comm> | <ct:comm id="mndtEndMin" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L60 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L17 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L75 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="mndtVO" staticJavascript="false" xhtml="true" cdata="false | Commons Validator 클라이언트 검증 스크립트 생성(mndtVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L83 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L75 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L120 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L86 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L67 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L54 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L94 |

화면 스크립트 함수: `fn_setUserInfo()` L99, `fn_save()` L119

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| MndtList (/cosy/mndt/list.do) | 이동 | mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cosy/mndt/insert.do) | 처리 | mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cosy/mndt/update.do) | 처리 | mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cosy/mndt/delete.do) | 처리 | mndtId, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_920201_03-001 | FN | 위임사유, 위임설명, 위임종류, 위임기간, 대리자, 파일첨부 항목을 입력·수정해야 한다 (필수: 위임사유, 위임종류, 위임기간, 대리자). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_920201_03-002 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_920201_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_920201_03-004 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cosy/mndt/insert.do, /cosy/mndt/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_920201_03-005 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cosy/mndt/insert.do, /cosy/mndt/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-COM_920201_03-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/mndt/delete.do). | 유지 | 상 | ④-5 |
| REQ-UI-COM_920201_03-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_920201_03-008 | DT | 화면에서 사용하는 서버 요청 8건(/cosy/mndt/regist.do, /cosy/mndt/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_920201_03-009 | BR | 필수 항목(위임사유, 위임종류, 위임기간, 대리자) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_920201_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 목록, 저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_920201_03-011 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-COM_920201_03-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [COM_920201_04] 위임신청 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_920201_04 / 위임신청 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/mndt/MndtView.jsp (104 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | MndtController.view → /cosy/mndt/view.do |
| 호출 파라미터 | mndtId |
| 화면 목적 | 현업(집행)부서 담당자가 위임신청 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 위임사유, 위임설명, 위임종류, 위임기간, 대리자, 파일첨부 | 항목 6개 | cosy/mndt/MndtView.jsp:L16-L51 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cosy/mndt/MndtView.jsp:L10 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cosy/mndt/MndtView.jsp:L45 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제, 위임삭제, 위임종료 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/mndt/MndtView.jsp:L55-L70 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 위임사유 | mndtNm | 표시(조회) | - | - | 최대 200 byte | ${mndtVO.mndtNm} | - | 출력 · 표 #1 L16 |
| 2 | 위임설명 | mndtDc | 장문(textarea) | - | - | - | ${mndtVO.mndtDc} | - | 출력 · 표 #1 L16 |
| 3 | 위임종류 | mndtKndCdNmAgg | 표시(조회) | - | - | - | ${mndtVO.mndtKndCdNmAgg} | - | 출력 · 표 #1 L16 |
| 4 | 위임기간 | mndtBgnde | 표시(조회) | - | - | date | ${mndtVO.mndtBgnde} | - | 출력 · 표 #1 L16 |
| 5 | 위임기간 | mndtBgntm | 표시(조회) | - | - | - | ${mndtVO.mndtBgntm} | - | 출력 · 표 #1 L16 |
| 6 | 위임기간 | mndtEndde | 표시(조회) | - | - | date | ${mndtVO.mndtEndde} | - | 출력 · 표 #1 L16 |
| 7 | 위임기간 | mndtEndtm | 표시(조회) | - | - | - | ${mndtVO.mndtEndtm} | - | 출력 · 표 #1 L16 |
| 8 | 대리자 | agentUserNm | 표시(조회) | - | - | - | ${mndtVO.agentUserNm} | - | 출력 · 표 #1 L16 |
| 9 | 대리자 | agentDeptNm | 표시(조회) | - | - | - | ${mndtVO.agentDeptNm} | - | 출력 · 표 #1 L16 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L16 |
| 11 | mndtId | mndtId | hidden | - | - | - | ${mndtVO.mndtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/mndt/listAll.do / goAction | 페이지 새로고침(목록 재조회) | cosy/mndt/MndtView.jsp:L55 |
| 2 | 목록 | click | 목록 조회 | 스크립트 처리 | /cosy/mndt/search.do / goSrchList | 화면 내 처리 | cosy/mndt/MndtView.jsp:L57 |
| 3 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/mndt/regist.do / goAction | 페이지 이동(새로고침) | cosy/mndt/MndtView.jsp:L58 |
| 4 | 수정 | click | 수정 화면 | form submit(POST) | /cosy/mndt/modify.do / goAction | 페이지 이동(새로고침) | cosy/mndt/MndtView.jsp:L62 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/mndt/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/mndt/MndtView.jsp:L63 |
| 6 | 위임삭제 | click | 삭제 처리 | form submit(POST) | /cosy/mndt/delete.do / fn_mndtDel | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/mndt/MndtView.jsp:L67, cosy/mndt/MndtView.jsp:L93 |
| 7 | 위임종료 | click | 위임 종료 수정처리 | form submit(POST) | /cosy/mndt/updateMndtEnd.do / fn_mndtEnd | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/mndt/MndtView.jsp:L70, cosy/mndt/MndtView.jsp:L82 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${mndtVO.mndtServerCdId == 'COM_013_001'}"> | 업무 상태(코드)에 따른 표시 분기 — mndtVO.mndtServerCdId == 'COM_013_001'(로컬서버) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${mndtVO.calBtn && mndtVO.mndtServerCdId == 'COM_013_001'}"> | 업무 상태(코드)에 따른 표시 분기 — mndtVO.calBtn && mndtVO.mndtServerCdId == 'COM_013_001'(로컬서버) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L61 |
| JSTL <c:if> | <c:if test="${mndtVO.sttusCdId == 'COM_021_005' && mndtVO.mndtEndAt == 'P'}"> | 업무 상태(코드)에 따른 표시 분기 — mndtVO.sttusCdId == 'COM_021_005'(완료) && mndtVO.mndtEndAt == 'P' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L66 |
| JSTL <c:if> | <c:if test="${mndtVO.sttusCdId == 'COM_021_005' && mndtVO.mndtEndAt == 'N'}"> | 업무 상태(코드)에 따른 표시 분기 — mndtVO.sttusCdId == 'COM_021_005'(완료) && mndtVO.mndtEndAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L69 |
| JSTL <c:choose>/<c:when> | <c:when test="${ivo.srchPage == 'ALL'}"> | 조건부 표시 — ivo.srchPage == 'ALL' | 삼항 연산자/switch 렌더링 | L55 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="mndtVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (mndtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L10 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L45 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L55 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L63 |

화면 스크립트 함수: `fn_mndtEnd()` L82, `fn_mndtDel()` L93

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| MndtAllList (/cosy/mndt/listAll.do) | 이동 | mndtId | 페이지 이동(form submit) | React: navigate(route, state) |
| MndtList (/cosy/mndt/search.do) | 이동 | mndtId | 페이지 이동(form submit) | React: navigate(route, state) |
| MndtRegist (/cosy/mndt/regist.do) | 이동 | mndtId | 페이지 이동(form submit) | React: navigate(route, state) |
| MndtRegist (/cosy/mndt/modify.do) | 이동 | mndtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cosy/mndt/delete.do) | 처리 | mndtId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 위임 종료 수정처리 (/cosy/mndt/updateMndtEnd.do) | 처리 | mndtId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_920201_04-001 | FN | 위임사유, 위임설명, 위임종류, 위임기간, 대리자, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_920201_04-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/listAll.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_920201_04-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_920201_04-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/mndt/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_920201_04-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/mndt/modify.do). | 유지 | 상 | ④-4 |
| REQ-FN-COM_920201_04-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/mndt/delete.do). | 유지 | 상 | ④-5 |
| REQ-FN-COM_920201_04-007 | FN | [위임삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/mndt/delete.do). | 유지 | 상 | ④-6 |
| REQ-FN-COM_920201_04-008 | FN | [위임종료] 기능을 제공해야 한다 — 위임 종료 수정처리 (/cosy/mndt/updateMndtEnd.do). | 유지 | 상 | ④-7 |
| REQ-UI-COM_920201_04-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_920201_04-010 | DT | 화면에서 사용하는 서버 요청 9건(/cosy/mndt/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cosy/mndt/listAll.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_920201_04-011 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-COM_920201_04-012 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제, 위임삭제, 위임종료] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_920201_04-013 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-COM_920201_04-014 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_920201_01 | /cosy/mndt/listAll.do | POST | 화면 진입(GET/POST) | mndtKndCdId, srchTy, srchWrd | ModelAndView → MndtAllList | MndtController.listAll | 목록 조회 |
| 2 | COM_920201_01 | /cosy/mndt/searchAll.do | POST | 화면 진입(GET/POST) | mndtKndCdId, srchTy, srchWrd | ModelAndView → MndtAllList | MndtController.listAll | 목록 조회 |
| 3 | COM_920201_01 | /cosy/mndt/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | MndtController.exceldown | 엑셀 다운로드 |
| 4 | COM_920201_01 | /cosy/mndt/regist.do | POST | form submit(POST) | mndtKndCdId, srchTy, srchWrd | ModelAndView → MndtRegist | MndtController.regist (GenericController) | 등록 화면 |
| 5 | COM_920201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | COM_920201_01 | /cosy/mndt/view.do | POST | form submit(POST) | mndtKndCdId, srchTy, srchWrd | ModelAndView → MndtView | MndtController.view (GenericController) | 상세 조회 |
| 7 | COM_920201_02 | /cosy/mndt/list.do | POST | 화면 진입(GET/POST) | mndtKndCdId, sttusCdId, srchTy, srchWrd | ModelAndView → MndtList | MndtController.list (GenericController) | 목록 조회 |
| 8 | COM_920201_02 | /cosy/mndt/search.do | POST | 화면 진입(GET/POST) | mndtKndCdId, sttusCdId, srchTy, srchWrd | ModelAndView → MndtList | MndtController.list (GenericController) | 목록 조회 |
| 9 | COM_920201_02 | /cosy/mndt/regist.do | POST | form submit(POST) | mndtKndCdId, sttusCdId, srchTy, srchWrd | ModelAndView → MndtRegist | MndtController.regist (GenericController) | 등록 화면 |
| 10 | COM_920201_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 11 | COM_920201_02 | /cosy/mndt/view.do | POST | form submit(POST) | mndtKndCdId, sttusCdId, srchTy, srchWrd | ModelAndView → MndtView | MndtController.view (GenericController) | 상세 조회 |
| 12 | COM_920201_02 | /cosy/mndt/updateMndtEnd.do | POST | form submit(POST) | mndtKndCdId, sttusCdId, srchTy, srchWrd | 리다이렉트(PRG) | MndtController.updateMndtEnd | 위임 종료 수정처리 |
| 13 | COM_920201_02 | /cosy/mndt/delete.do | POST | form submit(POST) | mndtKndCdId, sttusCdId, srchTy, srchWrd | 리다이렉트(PRG) | MndtController.delete (GenericController) | 삭제 처리 |
| 14 | COM_920201_03 | /cosy/mndt/regist.do | POST | 화면 진입(GET/POST) | mndtNm, mndtDc, mndtKndCdIdArr, mndtBgnde, mndtBgnHour, mndtBgnMin, mndtEndde, mndtEndHour 외 3 | ModelAndView → MndtRegist | MndtController.regist (GenericController) | 등록 화면 |
| 15 | COM_920201_03 | /cosy/mndt/modify.do | POST | 화면 진입(GET/POST) | mndtNm, mndtDc, mndtKndCdIdArr, mndtBgnde, mndtBgnHour, mndtBgnMin, mndtEndde, mndtEndHour 외 3 | ModelAndView → MndtRegist | MndtController.modify (GenericController) | 수정 화면 |
| 16 | COM_920201_03 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 17 | COM_920201_03 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 18 | COM_920201_03 | /cosy/mndt/list.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdIdArr, mndtBgnde, mndtBgnHour, mndtBgnMin, mndtEndde, mndtEndHour 외 3 | ModelAndView → MndtList | MndtController.list (GenericController) | 목록 조회 |
| 19 | COM_920201_03 | /cosy/mndt/delete.do | POST | confirm 후 form submit(POST) | mndtNm, mndtDc, mndtKndCdIdArr, mndtBgnde, mndtBgnHour, mndtBgnMin, mndtEndde, mndtEndHour 외 3 | 리다이렉트(PRG) | MndtController.delete (GenericController) | 삭제 처리 |
| 20 | COM_920201_03 | /cosy/mndt/insert.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdIdArr, mndtBgnde, mndtBgnHour, mndtBgnMin, mndtEndde, mndtEndHour 외 3 | 리다이렉트(PRG) | MndtController.insert (GenericController) | 등록 처리 |
| 21 | COM_920201_03 | /cosy/mndt/update.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdIdArr, mndtBgnde, mndtBgnHour, mndtBgnMin, mndtEndde, mndtEndHour 외 3 | 리다이렉트(PRG) | MndtController.update (GenericController) | 수정 처리 |
| 22 | COM_920201_04 | /cosy/mndt/view.do | POST | 화면 진입(GET/POST) | mndtNm, mndtDc, mndtKndCdNmAgg, mndtBgnde, mndtBgntm, mndtEndde, mndtEndtm, agentUserNm 외 2 | ModelAndView → MndtView | MndtController.view (GenericController) | 상세 조회 |
| 23 | COM_920201_04 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 24 | COM_920201_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 25 | COM_920201_04 | /cosy/mndt/listAll.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdNmAgg, mndtBgnde, mndtBgntm, mndtEndde, mndtEndtm, agentUserNm 외 2 | ModelAndView → MndtAllList | MndtController.listAll | 목록 조회 |
| 26 | COM_920201_04 | /cosy/mndt/search.do | POST | 스크립트 처리 | - | ModelAndView → MndtList | MndtController.list (GenericController) | 목록 조회 |
| 27 | COM_920201_04 | /cosy/mndt/regist.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdNmAgg, mndtBgnde, mndtBgntm, mndtEndde, mndtEndtm, agentUserNm 외 2 | ModelAndView → MndtRegist | MndtController.regist (GenericController) | 등록 화면 |
| 28 | COM_920201_04 | /cosy/mndt/modify.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdNmAgg, mndtBgnde, mndtBgntm, mndtEndde, mndtEndtm, agentUserNm 외 2 | ModelAndView → MndtRegist | MndtController.modify (GenericController) | 수정 화면 |
| 29 | COM_920201_04 | /cosy/mndt/delete.do | POST | confirm 후 form submit(POST) | mndtNm, mndtDc, mndtKndCdNmAgg, mndtBgnde, mndtBgntm, mndtEndde, mndtEndtm, agentUserNm 외 2 | 리다이렉트(PRG) | MndtController.delete (GenericController) | 삭제 처리 |
| 30 | COM_920201_04 | /cosy/mndt/updateMndtEnd.do | POST | form submit(POST) | mndtNm, mndtDc, mndtKndCdNmAgg, mndtBgnde, mndtBgntm, mndtEndde, mndtEndtm, agentUserNm 외 2 | 리다이렉트(PRG) | MndtController.updateMndtEnd | 위임 종료 수정처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_920201_01 | list | /api/cosy/mndt | GET | ?mndtKndCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [mndtNm, mndtBgnde, mndtUserNm, agentUserNm, mndtKndCdNmAgg, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_920201_01 | /cosy/mndt/exceldown.do | /api/cosy/mndt/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| COM_920201_01 | /cosy/mndt/regist.do | /api/cosy/mndt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_01 | /cosy/mndt/view.do | /api/cosy/mndt/{mndtId} | GET | path: mndtId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_02 | list | /api/cosy/mndt | GET | ?mndtKndCdId&sttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [mndtNm, mndtBgnde, agentUserNm, mndtKndCdNmAgg, sttusCdNm, sttusCdId], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_920201_02 | /cosy/mndt/regist.do | /api/cosy/mndt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_02 | /cosy/mndt/view.do | /api/cosy/mndt/{mndtId} | GET | path: mndtId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_02 | /cosy/mndt/updateMndtEnd.do | /api/cosy/mndt/updateMndtEnd | POST | body: MndtVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_920201_03 | mndtVO | /api/cosy/mndt/new | GET | - | { mndtVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| COM_920201_03 | /cosy/mndt/list.do | /api/cosy/mndt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_03 | /cosy/mndt/delete.do | /api/cosy/mndt/{mndtId} | DELETE | path: mndtId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| COM_920201_04 | mndtVO | /api/cosy/mndt/{mndtId} | GET | path: mndtId | { mndtVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_920201_04 | /cosy/mndt/listAll.do | /api/cosy/mndt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_04 | /cosy/mndt/regist.do | /api/cosy/mndt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_920201_04 | /cosy/mndt/updateMndtEnd.do | /api/cosy/mndt/updateMndtEnd | POST | body: MndtVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_019 | 위임 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_019 | React Query, 세션 동안 유지 |
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |
|  | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
| COM_013 | 서버 코드 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_013 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_021 | 업무상태[5단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_021 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| COM_920201_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| COM_920201_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| COM_920201_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | COM_920201_01 | COM_920201_02 | COM_920201_03 | COM_920201_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COSY_MNDT | 사용자 위임관리 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_MNDT_KND | 위임종류 | C, R, D | C, R, D | C, R, D | C, R, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_920201_01 | MndtController | MndtServiceImpl | MndtMapper | cosy/mndt/MndtMapper.xml |
| COM_920201_02 | MndtController | MndtServiceImpl | MndtMapper | cosy/mndt/MndtMapper.xml |
| COM_920201_03 | MndtController | MndtServiceImpl | MndtMapper | cosy/mndt/MndtMapper.xml |
| COM_920201_04 | MndtController | MndtServiceImpl | MndtMapper | cosy/mndt/MndtMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/mndt | GET | MndtController.listAll → MndtServiceImpl → MndtMapper | ?mndtKndCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [mndtNm, mndtBgnde, mndtUserNm, agentUserNm, mndtKndCdNmAgg, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/mndt/excel | GET | MndtController.exceldown → MndtServiceImpl → MndtMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/mndt/new | GET | MndtController.regist → MndtServiceImpl → MndtMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/mndt/{mndtId} | GET | MndtController.view → MndtServiceImpl → MndtMapper | path: mndtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/mndt/updateMndtEnd | POST | MndtController.updateMndtEnd → MndtServiceImpl → MndtMapper | body: MndtVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/mndt/{mndtId} | DELETE | MndtController.delete → MndtServiceImpl → MndtMapper | path: mndtId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | COM_920201_03 | 데이터 존재 여부에 따른 표시: !empty mndtVO.mndtId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/mndt/MndtRegist.jsp:L86 |
| BR-002 | COM_920201_04 | 업무 상태(코드)에 따른 표시 분기: mndtVO.calBtn && mndtVO.mndtServerCdId == 'COM_013_001'(로컬서버) 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/mndt/MndtView.jsp:L62 |
| BR-003 | COM_920201_04 | 업무 상태(코드)에 따른 표시 분기: mndtVO.calBtn && mndtVO.mndtServerCdId == 'COM_013_001'(로컬서버) 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/mndt/MndtView.jsp:L63 |
| BR-004 | COM_920201_04 | 업무 상태(코드)에 따른 표시 분기: mndtVO.sttusCdId == 'COM_021_005'(완료) && mndtVO.mndtEndAt == 'P' 일 때 [위임삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/mndt/MndtView.jsp:L67 |
| BR-005 | COM_920201_04 | 업무 상태(코드)에 따른 표시 분기: mndtVO.sttusCdId == 'COM_021_005'(완료) && mndtVO.mndtEndAt == 'N' 일 때 [위임종료] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/mndt/MndtView.jsp:L70 |
| BR-006 | 전 화면 | mndtKndSave() — 위임 종류 등록 | 서버(ServiceImpl) | 백엔드 서비스 유지 | MndtServiceImpl.java:L58 |
| BR-007 | 전 화면 | agentUserIdList() — 위임자ID 별 대리자ID List<EgovMap> 리턴 | 서버(ServiceImpl) | 백엔드 서비스 유지 | MndtServiceImpl.java:L79 |
| BR-008 | 전 화면 | agentUserIdArr() — 위임자ID 별 대리자ID String[] 리턴 | 서버(ServiceImpl) | 백엔드 서비스 유지 | MndtServiceImpl.java:L89 |
| BR-009 | 전 화면 | sanctnAfterCall() — 결재 상태 변경 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | MndtServiceImpl.java:L106 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 위임사유(mndtNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L32 |
| 위임종류(mndtKndCdIdArr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L41 |
| 위임기간(mndtBgnde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L50 |
| 위임기간(mndtBgnHour) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L50 |
| 위임기간(mndtBgnMin) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L50 |
| 위임기간(mndtEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L50 |
| 위임기간(mndtEndHour) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L50 |
| 위임기간(mndtEndMin) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L50 |
| 대리자(agentUserNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/mndt/MndtRegist.jsp:L64 |
| 위임사유(mndtNm) | 필수, 최대 200 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMndtVO) | Zod 스키마 + 서버 @Valid | validator/cosy/mndt/Mndt.xml |
| 위임종류(mndtKndCdIdArr) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMndtVO) | Zod 스키마 + 서버 @Valid | validator/cosy/mndt/Mndt.xml |
| 위임기간(mndtBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMndtVO) | Zod 스키마 + 서버 @Valid | validator/cosy/mndt/Mndt.xml |
| 위임기간(mndtEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMndtVO) | Zod 스키마 + 서버 @Valid | validator/cosy/mndt/Mndt.xml |
| 위임자(mndtUserId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMndtVO) | Zod 스키마 + 서버 @Valid | validator/cosy/mndt/Mndt.xml |
| 대리자(agentUserId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMndtVO) | Zod 스키마 + 서버 @Valid | validator/cosy/mndt/Mndt.xml |
| (Number(mndtEndHour) - Number(mndtBgnHour)) < 0 | 스크립트 검증 | 위임기간 종료 시각을 확인하세요. | JS | Zod refine / 서버 검증 | cosy/mndt/MndtRegist.jsp:L136 |
| (Number(mndtEndMin) - Number(mndtBgnMin)) <= 0 | 스크립트 검증 | 위임기간 종료 분을 확인하세요. | JS | Zod refine / 서버 검증 | cosy/mndt/MndtRegist.jsp:L146 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 위임을 종료 하시겠습니까? | confirm() → 확인 모달 | cosy/mndt/MndtList.jsp:L119 |
| MSG-002 | 확인 | 예정 위임을 삭제 하시겠습니까? | confirm() → 확인 모달 | cosy/mndt/MndtList.jsp:L131 |
| MSG-003 | 알림 | 위임기간 종료 시각을 확인하세요. | alert() → Toast | cosy/mndt/MndtRegist.jsp:L137 |
| MSG-004 | 알림 | 위임기간 종료 분을 확인하세요. | alert() → Toast | cosy/mndt/MndtRegist.jsp:L147 |
| MSG-005 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cosy/mndt/MndtRegist.jsp:L159 |
| MSG-006 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cosy/mndt/MndtRegist.jsp:L86 |
| MSG-007 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 위임사유 (mndt.mndtNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 위임기간 (mndt.mndtPd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 위임자 (mndt.mndtUser) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 대리자 (mndt.agentUser) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 위임종류 (mndt.mndtKndCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 위임정보 (mndt.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 위임 목록 (/cosy/mndt/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_010402_01 |
| 위임 검색 (/cosy/mndt/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_010402_02 |
| 위임 상세조회 (/cosy/mndt/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_010402_03 |
| 위임 등록화면 (/cosy/mndt/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC COM_010402_04 |
| 위임 수정화면 (/cosy/mndt/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC COM_010402_05 |
| 위임 입력처리 (/cosy/mndt/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_010402_06 |
| 위임 수정처리 (/cosy/mndt/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_010402_07 |
| 위임 삭제처리 (/cosy/mndt/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_010402_08 |
| 위임 종료 수정처리 (/cosy/mndt/updateMndtEnd.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_010402_10 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 27곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: mndtId, srchPage, sttusCdId, mndtUserId, mndtUserBgnde, agentUserId, agentUserBgnde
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
| COM_920201_01 | /cosy/mndt/listAll.do, /cosy/mndt/searchAll.do | /cosy/mndt | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| COM_920201_02 | /cosy/mndt/list.do, /cosy/mndt/search.do | /cosy/mndt | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| COM_920201_03 | /cosy/mndt/regist.do, /cosy/mndt/modify.do | /cosy/mndt/new , /cosy/mndt/:mndtId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| COM_920201_04 | /cosy/mndt/view.do | /cosy/mndt/:mndtId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_920201_01, COM_920201_02 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_920201_01, COM_920201_02 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_920201_01, COM_920201_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_920201_01, COM_920201_02, COM_920201_03, COM_920201_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_920201_01, COM_920201_02, COM_920201_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_920201_02, COM_920201_03, COM_920201_04 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | COM_920201_03 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | COM_920201_03 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | COM_920201_04 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | COM_920201_03, COM_920201_04 |  |
| 업무 | <MndtAllList /> | cosy/mndt/MndtAllList.jsp | COM_920201_01 | 목록 |
| 업무 | <MndtList /> | cosy/mndt/MndtList.jsp | COM_920201_02 | 목록 |
| 업무 | <MndtRegist /> | cosy/mndt/MndtRegist.jsp | COM_920201_03 | 등록·수정 |
| 업무 | <MndtView /> | cosy/mndt/MndtView.jsp | COM_920201_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_920201_01, COM_920201_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_920201_01, COM_920201_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_920201_02, COM_920201_03, COM_920201_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-004 | COM_920201_03 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_920201_01, COM_920201_02, COM_920201_03, COM_920201_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_920201_01 | REQ-FN-COM_920201_01-001 — 검색 조건(위임종류, 검색구분, 검색어)으로 위임신청 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-FN-COM_920201_01-002 — '검색 결과 총 n 건' 목록에 위임사유, 위임기간, 위임자, 대리자, 위임종류, 상태, 위임상태 컬럼을 표시해야 한다 (정렬: 위임사유, 위임기간, 위임자, 대리자, 위임종류,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-FN-COM_920201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/searchAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-FN-COM_920201_01-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cosy/mndt/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-FN-COM_920201_01-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/mndt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-FN-COM_920201_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-SC-COM_920201_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_01 | REQ-FN-COM_920201_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_02 | REQ-FN-COM_920201_02-001 — 검색 조건(위임종류, 상태, 검색구분, 검색어)으로 위임신청 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_02 | REQ-FN-COM_920201_02-002 — '검색 결과 총 n 건' 목록에 위임사유, 위임기간, 대리자, 위임종류, 상태, 위임상태, 취소 컬럼을 표시해야 한다 (정렬: 위임사유, 위임기간, 대리자, 위임종류, 상태) ·  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_02 | REQ-FN-COM_920201_02-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_02 | REQ-FN-COM_920201_02-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/mndt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_02 | REQ-FN-COM_920201_02-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_02 | REQ-SC-COM_920201_02-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-001 — 위임사유, 위임설명, 위임종류, 위임기간, 대리자, 파일첨부 항목을 입력·수정해야 한다 (필수: 위임사유, 위임종류, 위임기간, 대리자). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-002 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-004 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cosy/mndt/insert.do, /cosy/mndt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-005 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cosy/mndt/insert.do, /cosy/mndt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/mndt/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-BR-COM_920201_03-009 — 필수 항목(위임사유, 위임종류, 위임기간, 대리자) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-SC-COM_920201_03-010 — 버튼유형(COM_020) 권한에 따라 [검색, 목록, 저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-011 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_03 | REQ-FN-COM_920201_03-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-001 — 위임사유, 위임설명, 위임종류, 위임기간, 대리자, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/listAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/mndt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/mndt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/mndt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/mndt/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-007 — [위임삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/mndt/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-008 — [위임종료] 기능을 제공해야 한다 — 위임 종료 수정처리 (/cosy/mndt/updateMndtEnd.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-BR-COM_920201_04-011 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-SC-COM_920201_04-012 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제, 위임삭제, 위임종료] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-013 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_920201_04 | REQ-FN-COM_920201_04-014 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
