# JSP → React 전환 요구사항 정의서 — CPI_080205 정보점검 사후관리

> 근거: `blueit/docs/screen_analize.pdf` 4.14 정보보호점검 관리(현업(집행)부서) No.147 · 메뉴 ID CPI_080205 · 진입 URL `/cpic/flpmn/list.do`  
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
| 포함 범위 | CPI_080205 메뉴(정보보호점검 관리 > 정보보호 수시점검 > 정보점검 사후관리) 화면 JSP 4본: CpicFlpmnList, CpicFlpmnDtlsList, CpicFlpmnDtlsRegist, CpicFlpmnDtlsView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 준법점검 점검 종류 | 공통코드 CPW_014 — 정기, 수시, 기타 |
| 준법점검 사후관리 구분 | 공통코드 CPW_022 — 지적사항 및 처분, 인사처분 |
| 준법점검 사후관리 상태 | 공통코드 CPW_023 — 진행, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPI_080205_01 | 정보점검 사후관리 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 사후관리 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnList.jsp | /cpic/flpmn/list.do, /cpic/flpmn/search.do | CpicFlpmnController.list(), CpicFlpmnController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPI_080205_02 | 정보점검 사후관리 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 사후관리 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnDtlsList.jsp | /cpic/flpmn/dtls/list.do | CpicFlpmnDtlsController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPI_080205_03 | 정보점검 사후관리 등록/수정 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 사후관리 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnDtlsRegist.jsp | /cpic/flpmn/dtls/regist.do, /cpic/flpmn/dtls/modify.do | CpicFlpmnDtlsController.regist(), CpicFlpmnDtlsController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPI_080205_04 | 정보점검 사후관리 상세 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 사후관리 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnDtlsView.jsp | /cpic/flpmn/dtls/view.do | CpicFlpmnDtlsController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |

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
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPI_080205_01] 정보점검 사후관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080205_01 / 정보점검 사후관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnList.jsp (102 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpic/flpmn/list.do); CpicFlpmnController.list → /cpic/flpmn/list.do; CpicFlpmnController.list → /cpic/flpmn/search.do |
| 호출 파라미터 | flpmnTyCdId, resultId, dspsSn, flpmnId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 사후관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검종류, 구분, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpic/flpmn/CpicFlpmnList.jsp:L11-L48 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.flpmnTyCdId}', '${r.flpmnId}', '${r.resultId}', '${r.dspsSn}'); | cpic/flpmn/CpicFlpmnList.jsp:L49-L86 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpic/flpmn/CpicFlpmnList.jsp:L87 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/flpmn/CpicFlpmnList.jsp:L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검종류 | srchResultKndCdId | 선택(콤보) | N | 전체 | - | ${cpicFlpmnVO.srchResultKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L15 |
| 2 | 구분 | srchFlpmnTyCdId | 선택(콤보) | N | 전체 | - | ${cpicFlpmnVO.srchFlpmnTyCdId} | 공통코드 CPW_022(준법점검 사후관리 구분) | 검색 조건 · L19 |
| 3 | 상태 | srchFlpmnSttusCdId | 선택(콤보) | N | 전체 | - | ${cpicFlpmnVO.srchFlpmnSttusCdId} | 공통코드 CPW_023(준법점검 사후관리 상태) | 검색 조건 · L24 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 점검결과제목 | - | ${cpicFlpmnVO.srchTy} | 고정 옵션 | 검색 조건 · L30 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpicFlpmnVO.srchWrd} | - | 검색 조건 · L37 |
| 6 | 점검종류 | resultKndCdNm | 출력(그리드) | - | - | - | ${list[].resultKndCdNm} | - | 목록 표 #1 L49 · 정렬키 RESULT_KND_CD_NM |
| 7 | 점검결과제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L49 · 정렬키 RESULT_SJ |
| 8 | 구분 | flpmnTyCdNm | 출력(그리드) | - | - | - | ${list[].flpmnTyCdNm} | - | 목록 표 #1 L49 · 정렬키 FLPMN_TY_CD_NM |
| 9 | 처분·담당 부서 | dspsDeptNm | 출력(그리드) | - | - | - | ${list[].dspsDeptNm} | - | 목록 표 #1 L49 · 정렬키 DSPS_DEPT_NM |
| 10 | 제목 | dspsSj | 출력(그리드) | - | - | - | ${list[].dspsSj} | - | 목록 표 #1 L49 · 정렬키 DSPS_SJ |
| 11 | 관리건수 | dtlsCnt | 출력(그리드) | - | - | - | ${list[].dtlsCnt} | - | 목록 표 #1 L49 · 정렬키 DTLS_CNT |
| 12 | 상태 | flpmnSttusCdNm | 출력(그리드) | - | - | - | ${list[].flpmnSttusCdNm} | - | 목록 표 #1 L49 · 정렬키 FLPMN_STTUS_CD_NM |
| 13 | flpmnTyCdId | flpmnTyCdId | hidden | - | - | - | ${cpicFlpmnVO.flpmnTyCdId} | - | 화면 간 전달 값 · L6 |
| 14 | resultId | resultId | hidden | - | - | - | ${cpicFlpmnVO.resultId} | - | 화면 간 전달 값 · L7 |
| 15 | dspsSn | dspsSn | hidden | - | - | - | ${cpicFlpmnVO.dspsSn} | - | 화면 간 전달 값 · L8 |
| 16 | flpmnId | flpmnId | hidden | - | - | - | ${cpicFlpmnVO.flpmnId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpic/flpmn/search.do / goAction | 페이지 새로고침(목록 재조회) | cpic/flpmn/CpicFlpmnList.jsp:L41 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpic/flpmn/view.do / fn_view | 페이지 이동(새로고침) | cpic/flpmn/CpicFlpmnList.jsp:L49 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L74 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="cpicFlpmnVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 4건 (flpmnTyCdId, resultId, dspsSn, flpmnId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L15 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchFlpmnTyCdId" queryKey="selectCodeList" paramVal="CPW_022"> | 공통코드 CPW_022(준법점검 사후관리 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_022" /> + /api/codes/CPW_022 | L19 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchFlpmnSttusCdId" queryKey="selectCodeList" paramVal="CPW_023"> | 공통코드 CPW_023(준법점검 사후관리 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_023" /> + /api/codes/CPW_023 | L24 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L87 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L41 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L87 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L64 |

화면 스크립트 함수: `fn_view()` L94

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
|  (/cpic/flpmn/view.do) | 이동 | flpmnTyCdId, resultId, dspsSn, flpmnId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080205_01-001 | FN | 검색 조건(점검종류, 구분, 상태, 검색구분, 검색어)으로 정보점검 사후관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPI_080205_01-002 | FN | '검색 결과 총 n 건' 목록에 점검종류, 점검결과제목, 구분, 처분·담당 부서, 제목, 관리건수, 상태 컬럼을 표시해야 한다 (정렬: 점검종류, 점검결과제목, 구분, 처분·담당 부서, 제목, 관리건수, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080205_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpic/flpmn/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080205_01-004 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPI_080205_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPI_080205_01-006 | DT | 화면에서 사용하는 서버 요청 4건(/cpic/flpmn/list.do, /cpic/flpmn/search.do, /goPagination.do, /cpic/flpmn/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080205_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPI_080205_02] 정보점검 사후관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080205_02 / 정보점검 사후관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnDtlsList.jsp (83 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpicFlpmnDtlsController.list → /cpic/flpmn/dtls/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 사후관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 행 클릭: fn_FlpmnDtlsView('${r.flpmnId}','${r.dtlsSn}'); | cpic/flpmn/CpicFlpmnDtlsList.jsp:L14-L42 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/flpmn/CpicFlpmnDtlsList.jsp:L9 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L14 |
| 2 | 일자 | dtlsDe | 출력(그리드) | - | - | - | ${plist[].dtlsDe} | - | 목록 표 #1 L14 |
| 3 | 제목 | dtlsSj | 출력(그리드) | - | - | - | ${plist[].dtlsSj} | - | 목록 표 #1 L14 |
| 4 | 등록일 | updDt | 출력(그리드) | - | - | - | ${plist[].updDt} | - | 목록 표 #1 L14 |
| 5 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${plist[].updUserNm} | - | 목록 표 #1 L14 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpic/flpmn/dtls/regist.do / fn_FlpmnDtlsRegist | 화면 내 처리 | cpic/flpmn/CpicFlpmnDtlsList.jsp:L9, cpic/flpmn/CpicFlpmnDtlsList.jsp:L47 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpic/flpmn/dtls/view.do / fn_FlpmnDtlsView | 화면 내 처리 | cpic/flpmn/CpicFlpmnDtlsList.jsp:L14 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicFlpmnDtlsVO.pbtnFlag}"> | 조건부 표시 — cpicFlpmnDtlsVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:forEach> | <c:forEach items="${plist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L32 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L6 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L62 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L50 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L73 |

화면 스크립트 함수: `fn_FlpmnDtlsRegist()` L47, `fn_FlpmnDtlsView()` L54, `fn_FlpmnDtlsSearch()` L61

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpicFlpmnDtlsRegist (/cpic/flpmn/dtls/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicFlpmnDtlsView (/cpic/flpmn/dtls/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpic/flpmn/dtls/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080205_02-001 | FN | '표 #1' 목록에 번호, 일자, 제목, 등록일, 등록자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080205_02-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/flpmn/dtls/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080205_02-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPI_080205_02-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080205_02-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpic/flpmn/dtls/list.do, /cpic/flpmn/dtls/regist.do, /cpic/flpmn/dtls/view.do, /cpic/flpmn/dtls/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080205_02-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPI_080205_03] 정보점검 사후관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080205_03 / 정보점검 사후관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnDtlsRegist.jsp (70 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpicFlpmnDtlsController.regist → /cpic/flpmn/dtls/regist.do; CpicFlpmnDtlsController.modify → /cpic/flpmn/dtls/modify.do |
| 호출 파라미터 | flpmnId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 사후관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 일자, 금액, 제목, 내용, 파일첨부 | 항목 5개 · 필수 2개 | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L13-L49 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L44 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L53 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 일자 | dtlsDe | 날짜 | Y | - | date | ${cpicFlpmnDtlsVO.dtlsDe} | - | 입력 · 표 #1 L13 |
| 2 | 금액 | dtlsAmount | 텍스트 | N | - | 최대 15 byte | ${cpicFlpmnDtlsVO.dtlsAmount} | - | 입력 · 표 #1 L13 |
| 3 | 제목 | dtlsSj | 텍스트 | Y | - | 최대 500 byte | ${cpicFlpmnDtlsVO.dtlsSj} | - | 입력 · 표 #1 L13 |
| 4 | 내용 | dtlsCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpicFlpmnDtlsVO.dtlsCn} | - | 입력 · 표 #1 L13 |
| 5 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 6 | flpmnId | flpmnId | hidden | - | - | - | ${cpicFlpmnDtlsVO.flpmnId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpic/flpmn/dtls/insert.do, /cpic/flpmn/dtls/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L53, cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L61 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpicFlpmnDtlsVO.dtlsSn}"> | 데이터 존재 여부에 따른 표시 — empty cpicFlpmnDtlsVO.dtlsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L24 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="dtlsDeTemp" value="${ sdate }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L23 |
| JSTL <c:set> | <c:set var="dtlsDeTemp" value="${ cpicFlpmnDtlsVO.dtlsDe }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L24 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpicFlpmnDtlsVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (flpmnId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L44 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpicFlpmnDtlsVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpicFlpmnDtlsVO) | Zod 스키마 + 서버 @Valid | L3 |
| <fmt:formatNumber> | <fmt:formatNumber var="dtlsAmountTemp" value="${cpicFlpmnDtlsVO.dtlsAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L29 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L66 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L44 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L62 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L65 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L25 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L30 |

화면 스크립트 함수: `fn_save()` L61

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cpic/flpmn/dtls/insert.do) | 처리 | flpmnId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpic/flpmn/dtls/update.do) | 처리 | flpmnId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080205_03-001 | FN | 일자, 금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 일자, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080205_03-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/flpmn/dtls/insert.do, /cpic/flpmn/dtls/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPI_080205_03-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080205_03-004 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/flpmn/dtls/regist.do, /cpic/flpmn/dtls/modify.do, /file/fileUpload.do, /cpic/flpmn/dtls/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080205_03-005 | BR | 필수 항목(일자, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPI_080205_03-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080205_03-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.4 [CPI_080205_04] 정보점검 사후관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080205_04 / 정보점검 사후관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cpic/flpmn/CpicFlpmnDtlsView.jsp (81 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpicFlpmnDtlsController.view → /cpic/flpmn/dtls/view.do |
| 호출 파라미터 | flpmnId, dtlsSn |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 사후관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 일자, 금액, 제목, 내용, 파일첨부 | 항목 5개 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L10-L40 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L34 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L45-L48 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 일자 | dtlsDe | 표시(조회) | - | - | date | ${cpicFlpmnDtlsVO.dtlsDe} | - | 출력 · 표 #1 L10 |
| 2 | 금액 | dtlsAmount | 표시(조회) | - | - | 최대 15 byte | ${cpicFlpmnDtlsVO.dtlsAmount} | - | 출력 · 표 #1 L10 |
| 3 | 제목 | dtlsSj | 표시(조회) | - | - | 최대 500 byte | ${cpicFlpmnDtlsVO.dtlsSj} | - | 출력 · 표 #1 L10 |
| 4 | 내용 | dtlsCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpicFlpmnDtlsVO.dtlsCn} | - | 출력 · 표 #1 L10 |
| 5 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L10 |
| 6 | flpmnId | flpmnId | hidden | - | - | - | ${cpicFlpmnDtlsVO.flpmnId} | - | 화면 간 전달 값 · L6 |
| 7 | dtlsSn | dtlsSn | hidden | - | - | - | ${cpicFlpmnDtlsVO.dtlsSn} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/flpmn/dtls/regist.do / goAction | 페이지 이동(새로고침) | cpic/flpmn/CpicFlpmnDtlsView.jsp:L45 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpic/flpmn/dtls/modify.do / goAction | 페이지 이동(새로고침) | cpic/flpmn/CpicFlpmnDtlsView.jsp:L46 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpic/flpmn/dtls/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L48, cpic/flpmn/CpicFlpmnDtlsView.jsp:L67 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L43 |
| JSTL <c:if> | <c:if test="${!empty cpicFlpmnDtlsVO.dtlsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpicFlpmnDtlsVO.dtlsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L47 |
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L18 |
| <form:form> | <form:form commandName="cpicFlpmnDtlsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (flpmnId, dtlsSn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L34 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpicFlpmnDtlsVO.dtlsAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L21 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L45 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L69 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L68 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L78 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L57 |

화면 스크립트 함수: `fn_delete()` L67, `openerReload()` L76

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpicFlpmnDtlsRegist (/cpic/flpmn/dtls/regist.do) | 이동 | flpmnId, dtlsSn | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicFlpmnDtlsRegist (/cpic/flpmn/dtls/modify.do) | 이동 | flpmnId, dtlsSn | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpic/flpmn/dtls/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080205_04-001 | FN | 일자, 금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080205_04-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/flpmn/dtls/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080205_04-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/flpmn/dtls/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080205_04-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/flpmn/dtls/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080205_04-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPI_080205_04-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080205_04-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/flpmn/dtls/view.do, /file/fileList.do, /cpic/flpmn/dtls/regist.do, /cpic/flpmn/dtls/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080205_04-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080205_04-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPI_080205_01 | /cpic/flpmn/list.do | POST | 화면 진입(GET/POST) | srchResultKndCdId, srchFlpmnTyCdId, srchFlpmnSttusCdId, srchTy, srchWrd | ModelAndView → CpicFlpmnList | CpicFlpmnController.list (GenericController) | 목록 조회 |
| 2 | CPI_080205_01 | /cpic/flpmn/search.do | POST | 화면 진입(GET/POST) | srchResultKndCdId, srchFlpmnTyCdId, srchFlpmnSttusCdId, srchTy, srchWrd | ModelAndView → CpicFlpmnList | CpicFlpmnController.list (GenericController) | 목록 조회 |
| 3 | CPI_080205_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CPI_080205_01 | /cpic/flpmn/view.do | POST | form submit(POST) | srchResultKndCdId, srchFlpmnTyCdId, srchFlpmnSttusCdId, srchTy, srchWrd | ModelAndView →  | CpicFlpmnController.view | 상세 조회 |
| 5 | CPI_080205_02 | /cpic/flpmn/dtls/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicFlpmnDtlsList | CpicFlpmnDtlsController.list | 목록 조회 |
| 6 | CPI_080205_02 | /cpic/flpmn/dtls/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicFlpmnDtlsRegist | CpicFlpmnDtlsController.regist | 등록 화면 |
| 7 | CPI_080205_02 | /cpic/flpmn/dtls/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicFlpmnDtlsView | CpicFlpmnDtlsController.view | 상세 조회 |
| 8 | CPI_080205_02 | /cpic/flpmn/dtls/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicFlpmnDtlsController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 9 | CPI_080205_03 | /cpic/flpmn/dtls/regist.do | POST | 화면 진입(GET/POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | ModelAndView → CpicFlpmnDtlsRegist | CpicFlpmnDtlsController.regist | 등록 화면 |
| 10 | CPI_080205_03 | /cpic/flpmn/dtls/modify.do | POST | 화면 진입(GET/POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | ModelAndView → CpicFlpmnDtlsRegist | CpicFlpmnDtlsController.modify | 수정 화면 |
| 11 | CPI_080205_03 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 12 | CPI_080205_03 | /cpic/flpmn/dtls/insert.do | POST | form submit(POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | 리다이렉트(PRG) | CpicFlpmnDtlsController.insert (GenericController) | 등록 처리 |
| 13 | CPI_080205_03 | /cpic/flpmn/dtls/update.do | POST | form submit(POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | 리다이렉트(PRG) | CpicFlpmnDtlsController.update (GenericController) | 수정 처리 |
| 14 | CPI_080205_04 | /cpic/flpmn/dtls/view.do | POST | 화면 진입(GET/POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | ModelAndView → CpicFlpmnDtlsView | CpicFlpmnDtlsController.view | 상세 조회 |
| 15 | CPI_080205_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 16 | CPI_080205_04 | /cpic/flpmn/dtls/regist.do | POST | form submit(POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | ModelAndView → CpicFlpmnDtlsRegist | CpicFlpmnDtlsController.regist | 등록 화면 |
| 17 | CPI_080205_04 | /cpic/flpmn/dtls/modify.do | POST | form submit(POST) | dtlsDe, dtlsAmount, dtlsSj, dtlsCn, unityId | ModelAndView → CpicFlpmnDtlsRegist | CpicFlpmnDtlsController.modify | 수정 화면 |
| 18 | CPI_080205_04 | /cpic/flpmn/dtls/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicFlpmnDtlsController.ajaxDelete (GenericController) | 비동기 삭제 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPI_080205_01 | list | /api/cpic/flpmn | GET | ?srchResultKndCdId&srchFlpmnTyCdId&srchFlpmnSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [resultKndCdNm, resultSj, flpmnTyCdNm, dspsDeptNm, dspsSj, dtlsCnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPI_080205_01 | /cpic/flpmn/view.do | /api/cpic/flpmn/{flpmnTyCdId} | GET | path: flpmnTyCdId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_02 | plist | /api/cpic/flpmn/dtls | GET | - | { items: [dtlsDe, dtlsSj, updDt, updUserNm], total } | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_02 | /cpic/flpmn/dtls/regist.do | /api/cpic/flpmn/dtls/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_02 | /cpic/flpmn/dtls/view.do | /api/cpic/flpmn/dtls/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_03 | cpicFlpmnDtlsVO | /api/cpic/flpmn/dtls/new | GET | - | { cpicFlpmnDtlsVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_03 | /cpic/flpmn/dtls/insert.do | /api/cpic/flpmn/dtls | POST | body: CpicFlpmnDtlsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_03 | /cpic/flpmn/dtls/update.do | /api/cpic/flpmn/dtls/{flpmnId} | PUT | body: CpicFlpmnDtlsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_04 | cpicFlpmnDtlsVO | /api/cpic/flpmn/dtls/{flpmnId} | GET | path: flpmnId | { cpicFlpmnDtlsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080205_04 | /cpic/flpmn/dtls/regist.do | /api/cpic/flpmn/dtls/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_014 | 준법점검 점검 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_014 | React Query, 세션 동안 유지 |
| CPW_022 | 준법점검 사후관리 구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_022 | React Query, 세션 동안 유지 |
| CPW_023 | 준법점검 사후관리 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_023 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPI_080205_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPI_080205_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPI_080205_01 | CPI_080205_02 | CPI_080205_03 | CPI_080205_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COCM_GWDOC | 그룹웨어 문서 | R |  |  |  |  |
| TB_COSY_CODE | 공통 코드 | R |  |  |  |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R |  |  |  |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R |  |  |  |  |
| TB_CPIC_PLAN | 정보보호 수시점검 계획 | R |  |  |  |  |
| TB_CPIC_RESULT | 정보보호 수시점검 결과 | C, R, U, D |  |  |  |  |
| TB_CPIC_RESULT_ADM_DSPS | 정보보호 수시점검 결과 행정처분 | C, R, U, D |  |  |  |  |
| TB_CPIC_RESULT_ADM_EXPLN | 정보보호 수시점검 결과 행정처분 소명 | C, R, U |  |  |  |  |
| TB_CPIC_RESULT_DEPT | 정보보호 수시점검 결과 점검부서 | C, R, D |  |  |  |  |
| TB_CPIC_RESULT_DOC_MAPNG | 정보보호 수시점검 결과 관련문서 매핑 | C, R, D |  |  |  |  |
| TB_CPIC_RESULT_FLPMN | 정보보호 수시점검 결과 사후관리 | C, R, U |  |  |  |  |
| TB_CPIC_RESULT_FLPMN_DTLS | 정보보호 수시점검 결과 사후관리 상세 | R | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPIC_RESULT_HR_DSPS | 정보보호 수시점검 결과 인사처분 | C, R, U, D |  |  |  |  |
| TB_CPIC_RESULT_PNTT | 정보보호 수시점검 결과 지적사항 | R |  |  |  |  |
| TB_CPIC_RESULT_USER | 정보보호 수시점검 결과 점검인 | C, R, D |  |  |  |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPI_080205_01 | CpicFlpmnController | CpicFlpmnServiceImpl | CpicFlpmnMapper | cpic/flpmn/CpicFlpmnMapper.xml |
| CPI_080205_02 | CpicFlpmnDtlsController | CpicFlpmnDtlsServiceImpl | CpicFlpmnDtlsMapper | cpic/flpmn/CpicFlpmnDtlsMapper.xml |
| CPI_080205_03 | CpicFlpmnDtlsController | CpicFlpmnDtlsServiceImpl | CpicFlpmnDtlsMapper | cpic/flpmn/CpicFlpmnDtlsMapper.xml |
| CPI_080205_04 | CpicFlpmnDtlsController | CpicFlpmnDtlsServiceImpl | CpicFlpmnDtlsMapper | cpic/flpmn/CpicFlpmnDtlsMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpic/flpmn | GET | CpicFlpmnController.list → CpicFlpmnServiceImpl → CpicFlpmnMapper | ?srchResultKndCdId&srchFlpmnTyCdId&srchFlpmnSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [resultKndCdNm, resultSj, flpmnTyCdNm, dspsDeptNm, dspsSj, dtlsCnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/{flpmnTyCdId} | GET | CpicFlpmnController.view → CpicFlpmnServiceImpl → CpicFlpmnMapper | path: flpmnTyCdId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/dtls | GET | CpicFlpmnDtlsController.list → CpicFlpmnDtlsServiceImpl → CpicFlpmnDtlsMapper | - | { items: [dtlsDe, dtlsSj, updDt, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/dtls/new | GET | CpicFlpmnDtlsController.regist → CpicFlpmnDtlsServiceImpl → CpicFlpmnDtlsMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/dtls/{id} | GET | CpicFlpmnDtlsController.view → CpicFlpmnDtlsServiceImpl → CpicFlpmnDtlsMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/dtls | POST | CpicFlpmnDtlsController.insert → CpicFlpmnDtlsServiceImpl → CpicFlpmnDtlsMapper | body: CpicFlpmnDtlsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/dtls/{flpmnId} | PUT | CpicFlpmnDtlsController.update → CpicFlpmnDtlsServiceImpl → CpicFlpmnDtlsMapper | body: CpicFlpmnDtlsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/flpmn/dtls/{flpmnId} | GET | CpicFlpmnDtlsController.view → CpicFlpmnDtlsServiceImpl → CpicFlpmnDtlsMapper | path: flpmnId | { cpicFlpmnDtlsVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPI_080205_02 | 조건부 표시: cpicFlpmnDtlsVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/flpmn/CpicFlpmnDtlsList.jsp:L9 |
| BR-002 | CPI_080205_04 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L45 |
| BR-003 | CPI_080205_04 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L46 |
| BR-004 | CPI_080205_04 | 데이터 존재 여부에 따른 표시: !empty cpicFlpmnDtlsVO.dtlsSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L48 |
| BR-005 | 전 화면 | updateConfm() — 승인정보 수정 [코드: COM_023_006(승인반려)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicAdmExplnServiceImpl.java:L43 |
| BR-006 | 전 화면 | trsmSend() — 알림 전송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicAdmExplnServiceImpl.java:L57 |
| BR-007 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicAdmExplnServiceImpl.java:L90 |
| BR-008 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicHrDspsServiceImpl.java:L25 |
| BR-009 | 전 화면 | updateDscn() — 인사처분 확정 내용 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicHrDspsServiceImpl.java:L36 |
| BR-010 | 전 화면 | listUser() — 점검인 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L44 |
| BR-011 | 전 화면 | listDept() — 점검부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L50 |
| BR-012 | 전 화면 | docList() — 관련문서(그룹웨어) 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L56 |
| BR-013 | 전 화면 | comSaveDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L128 |
| BR-014 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L147 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 일자(dtlsDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L21 |
| 제목(dtlsSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L34 |
| 일자(dtlsDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicFlpmnDtlsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/flpmn/CpicFlpmnDtls.xml |
| 금액(dtlsAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicFlpmnDtlsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/flpmn/CpicFlpmnDtls.xml |
| 제목(dtlsSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicFlpmnDtlsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/flpmn/CpicFlpmnDtls.xml |
| 내용(dtlsCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicFlpmnDtlsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/flpmn/CpicFlpmnDtls.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpic/flpmn/CpicFlpmnDtlsRegist.jsp:L65 |
| MSG-002 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpic/flpmn/CpicFlpmnDtlsView.jsp:L68 |
| MSG-003 | 서버 | 사후관리 (cpw.ic.flpmn.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 정보보호 수시점검 사후관리 목록 (/cpic/flpmn/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080205_01 |
| 정보보호 수시점검 사후관리 검색 (/cpic/flpmn/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080205_02 |
| 정보보호 수시점검 사후관리 상세조회 (/cpic/flpmn/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080205_03 |
| 정보보호 수시점검 사후관리 수정화면 (/cpic/flpmn/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPI_080205_04 |
| 정보보호 수시점검 사후관리 저장처리 (/cpic/flpmn/save.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080205_05 |
| 정보보호 수시점검 결과 인사처분 목록 (/cpic/flpmn/dtls/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080205_11 |
| 정보보호 수시점검 결과 인사처분 ajax검색 (/cpic/flpmn/dtls/ajaxListAll.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080205_12 |
| 정보보호 수시점검 결과 인사처분 상세조회 (/cpic/flpmn/dtls/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080205_13 |
| 정보보호 수시점검 결과 인사처분 등록화면 (/cpic/flpmn/dtls/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPI_080205_14 |
| 정보보호 수시점검 결과 인사처분 수정화면 (/cpic/flpmn/dtls/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPI_080205_15 |
| 정보보호 수시점검 결과 인사처분 입력처리 (/cpic/flpmn/dtls/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080205_16 |
| 정보보호 수시점검 결과 인사처분 수정처리 (/cpic/flpmn/dtls/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080205_17 |
| 정보보호 수시점검 결과 인사처분 ajax삭제처리 (/cpic/flpmn/dtls/ajaxDelete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPI_080205_18 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 20곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: flpmnTyCdId, resultId, dspsSn, flpmnId, dtlsSn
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
| CPI_080205_01 | /cpic/flpmn/list.do, /cpic/flpmn/search.do | /cpic/flpmn | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080205_02 | /cpic/flpmn/dtls/list.do | /cpic/flpmn/dtls | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080205_03 | /cpic/flpmn/dtls/regist.do, /cpic/flpmn/dtls/modify.do | /cpic/flpmn/dtls/new , /cpic/flpmn/dtls/:flpmnId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080205_04 | /cpic/flpmn/dtls/view.do | /cpic/flpmn/dtls/:flpmnId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPI_080205_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPI_080205_01, CPI_080205_02 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPI_080205_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPI_080205_01, CPI_080205_02, CPI_080205_03, CPI_080205_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPI_080205_01 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPI_080205_03, CPI_080205_04 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPI_080205_03 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPI_080205_04 |  |
| 업무 | <CpicFlpmnList /> | cpic/flpmn/CpicFlpmnList.jsp | CPI_080205_01 | 목록 |
| 업무 | <CpicFlpmnDtlsList /> | cpic/flpmn/CpicFlpmnDtlsList.jsp | CPI_080205_02 | 목록 |
| 업무 | <CpicFlpmnDtlsRegist /> | cpic/flpmn/CpicFlpmnDtlsRegist.jsp | CPI_080205_03 | 등록·수정 |
| 업무 | <CpicFlpmnDtlsView /> | cpic/flpmn/CpicFlpmnDtlsView.jsp | CPI_080205_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPI_080205_01, CPI_080205_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPI_080205_01, CPI_080205_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPI_080205_02, CPI_080205_04 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | CPI_080205_03, CPI_080205_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-005 | CPI_080205_03 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPI_080205_01, CPI_080205_02, CPI_080205_03, CPI_080205_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPI_080205_01 | REQ-FN-CPI_080205_01-001 — 검색 조건(점검종류, 구분, 상태, 검색구분, 검색어)으로 정보점검 사후관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_01 | REQ-FN-CPI_080205_01-002 — '검색 결과 총 n 건' 목록에 점검종류, 점검결과제목, 구분, 처분·담당 부서, 제목, 관리건수, 상태 컬럼을 표시해야 한다 (정렬: 점검종류, 점검결과제목, 구분, 처분·담당  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_01 | REQ-FN-CPI_080205_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpic/flpmn/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_01 | REQ-FN-CPI_080205_01-004 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_01 | REQ-SC-CPI_080205_01-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_02 | REQ-FN-CPI_080205_02-001 — '표 #1' 목록에 번호, 일자, 제목, 등록일, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_02 | REQ-FN-CPI_080205_02-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/flpmn/dtls/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_02 | REQ-FN-CPI_080205_02-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_02 | REQ-SC-CPI_080205_02-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_03 | REQ-FN-CPI_080205_03-001 — 일자, 금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 일자, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_03 | REQ-FN-CPI_080205_03-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/flpmn/dtls/insert.do, /cpic/flpmn/dtls/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_03 | REQ-BR-CPI_080205_03-005 — 필수 항목(일자, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_03 | REQ-SC-CPI_080205_03-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_03 | REQ-FN-CPI_080205_03-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_04 | REQ-FN-CPI_080205_04-001 — 일자, 금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_04 | REQ-FN-CPI_080205_04-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/flpmn/dtls/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_04 | REQ-FN-CPI_080205_04-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/flpmn/dtls/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_04 | REQ-FN-CPI_080205_04-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/flpmn/dtls/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_04 | REQ-SC-CPI_080205_04-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080205_04 | REQ-FN-CPI_080205_04-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
