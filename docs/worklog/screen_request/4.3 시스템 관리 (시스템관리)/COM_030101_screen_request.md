# JSP → React 전환 요구사항 정의서 — COM_030101 사용자정보

> 근거: `blueit/docs/screen_analize.pdf` 4.3 시스템 관리(시스템관리) No.13 · 메뉴 ID COM_030101 · 진입 URL `/cosy/psn/user/list.do`  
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
| 포함 범위 | COM_030101 메뉴(시스템 관리 > 인사정보 > 사용자정보) 화면 JSP 4본: UserList, UserPwModify, UserSignModify, UserView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사용자 상태 | 공통코드 COM_003 — 재직, 퇴직, 휴직 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_030101_01 | 사용자정보 목록 | 시스템 관리 > 인사정보 > 사용자정보 | /WEB-INF/jsp/cosy/psn/UserList.jsp | /cosy/psn/user/list.do, /cosy/psn/user/search.do | UserController.list(), UserController.list() | 목록 | N | 유지 | 상 | 중 | 엑셀 다운로드; 엑셀 업로드 |
| COM_030101_02 | 사용자정보 등록/수정 | 시스템 관리 > 인사정보 > 사용자정보 | /WEB-INF/jsp/cosy/psn/UserPwModify.jsp | /cosy/psn/user/userPwModify.do | UserController.userPwModify() | 등록·수정 | N | 유지 | 상 | 중 |  |
| COM_030101_03 | 사용자정보 등록/수정 | 시스템 관리 > 인사정보 > 사용자정보 | /WEB-INF/jsp/cosy/psn/UserSignModify.jsp | /cosy/psn/user/userSignModify.do, /cosy/psn/user/userSignUpdate.do | UserController.userSignModify(), UserController.userSignUpdate() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| COM_030101_04 | 사용자정보 상세 | 시스템 관리 > 인사정보 > 사용자정보 | /WEB-INF/jsp/cosy/psn/UserView.jsp | /cosy/psn/user/view.do | UserController.view() | 상세 | N | 유지 | 상 | 중 |  |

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

## 3. 화면 상세 분석

### 3.1 [COM_030101_01] 사용자정보 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030101_01 / 사용자정보 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/psn/UserList.jsp (137 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cosy/psn/user/list.do); UserController.list → /cosy/psn/user/list.do; UserController.list → /cosy/psn/user/search.do |
| 호출 파라미터 | userId, syncDate |
| 화면 목적 | 시스템 관리자가 사용자정보 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 재직여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cosy/psn/UserList.jsp:L10-L38 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.userId}'); | cosy/psn/UserList.jsp:L49-L84 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/psn/UserList.jsp:L86 |
| 버튼 영역 | 검색, 엑셀다운, 엑셀업로드, 비밀번호 초기화 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/psn/UserList.jsp:L34-L45 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 재직여부 | sttusCdId | 선택(콤보) | N | 전체 | - | ${userVO.sttusCdId} | 공통코드 COM_003(사용자 상태) | 검색 조건 · L15 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 이름 | - | ${userVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${userVO.srchWrd} | - | 검색 조건 · L31 |
| 4 | 사번 | userCd | 출력(그리드) | - | - | - | ${list[].userCd} | - | 목록 표 #1 L49 · 정렬키 USER_CD |
| 5 | 이름 | userNm | 출력(그리드) | - | - | - | ${list[].userNm} | - | 목록 표 #1 L49 · 정렬키 USER_NM |
| 6 | 부서 | deptNm | 출력(그리드) | - | - | - | ${list[].deptNm} | - | 목록 표 #1 L49 · 정렬키 DEPT_NM |
| 7 | 회사전화 | cmpnyPhone | 출력(그리드) | - | - | - | ${list[].cmpnyPhone} | - | 목록 표 #1 L49 · 정렬키 CMPNY_PHONE |
| 8 | 이메일 | email | 출력(그리드) | - | - | - | ${list[].email} | - | 목록 표 #1 L49 · 정렬키 EMAIL |
| 9 | 직위 | ofcpsNm | 출력(그리드) | - | - | - | ${list[].ofcpsNm} | - | 목록 표 #1 L49 · 정렬키 OFCPS_NM |
| 10 | 재직여부 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L49 · 정렬키 STTUS_CD_NM |
| 11 | userId | userId | hidden | - | - | - | ${userVO.userId} | - | 화면 간 전달 값 · L6 |
| 12 | syncDate | syncDate | hidden | - | - | - | ${userVO.syncDate} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/psn/user/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/psn/UserList.jsp:L34 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cosy/psn/user/exceldown.do / goAction | 엑셀 파일 다운로드 | cosy/psn/UserList.jsp:L41 |
| 3 | 엑셀업로드 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelup | 팝업 창 열기(선택 결과 콜백) | cosy/psn/UserList.jsp:L44, cosy/psn/UserList.jsp:L120 |
| 4 | 비밀번호 초기화 | click | 비밀번호 초기화 | Ajax form submit(동기, JSON) | /cosy/psn/user/ajaxUserPwInit.do / fn_userPwInit | 응답(JSON) 처리 후 화면 갱신 | cosy/psn/UserList.jsp:L45, cosy/psn/UserList.jsp:L131 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/psn/user/view.do / fn_view | 페이지 이동(새로고침) | cosy/psn/UserList.jsp:L49 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L72 |
| <spring:message> | 다국어 메시지 키 24건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L12 |
| <form:form> | <form:form commandName="userVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (userId, syncDate) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sttusCdId" queryKey="selectCodeList" paramVal="COM_003"> | 공통코드 COM_003(사용자 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_003" /> + /api/codes/COM_003 | L15 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L86 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L34 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L111 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L86 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L62 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L110 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L92 |
| 엑셀 업로드 | 인라인 <script> 함수 | common.js goExcelUpload (/excel/upload.do 팝업) | <ExcelUploadModal /> + 업로드 API | L121 |

화면 스크립트 함수: `fn_sync()` L109, `fn_view()` L115, `fn_excelup()` L120, `fn_redirect()` L124, `fn_userPwInit()` L131

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cosy/psn/user/exceldown.do) | 호출 | userId, syncDate | 파일 다운로드 | React: Blob 다운로드 |
| ExcelUpload (/excel/upload.do) | 팝업 | userId, syncDate | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 비밀번호 초기화 (/cosy/psn/user/ajaxUserPwInit.do) | 호출 | userId, syncDate | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| UserView (/cosy/psn/user/view.do) | 이동 | userId, syncDate | 페이지 이동(form submit) | React: navigate(route, state) |
| 사용자 동기화 (/cosy/psn/user/ajaxSync.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030101_01-001 | FN | 검색 조건(재직여부, 검색구분, 검색어)으로 사용자정보 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_030101_01-002 | FN | '검색 결과 총 n 건' 목록에 사번, 이름, 부서, 회사전화, 이메일, 직위, 재직여부 컬럼을 표시해야 한다 (정렬: 사번, 이름, 부서, 회사전화, 이메일, 직위, 재직여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030101_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/psn/user/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030101_01-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cosy/psn/user/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_030101_01-005 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_030101_01-006 | FN | [비밀번호 초기화] 기능을 제공해야 한다 — 비밀번호 초기화 (/cosy/psn/user/ajaxUserPwInit.do). | 유지 | 상 | ④-4 |
| REQ-FN-COM_030101_01-007 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-COM_030101_01-008 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-COM_030101_01-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_030101_01-010 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_030101_01-011 | DT | 화면에서 사용하는 서버 요청 7건(/cosy/psn/user/list.do, /cosy/psn/user/search.do, /cosy/psn/user/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_030101_01-012 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운, 엑셀업로드, 비밀번호 초기화] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_030101_01-013 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |
| REQ-FN-COM_030101_01-014 | FN | 엑셀 업로드(양식 다운로드·검증·일괄 등록)를 공통 엑셀 업로드 모달과 업로드 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.2 [COM_030101_02] 사용자정보 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030101_02 / 사용자정보 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/psn/UserPwModify.jsp (93 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | UserController.userPwModify → /cosy/psn/user/userPwModify.do |
| 호출 파라미터 | userId, userCd, userPwMode, userPw |
| 화면 목적 | 시스템 관리자가 사용자정보 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사번, 이름, 비밀번호, 비밀번호 확인 | 항목 4개 · 필수 2개 | cosy/psn/UserPwModify.jsp:L25-L46 |
| 버튼 영역 | 다음에 변경, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/psn/UserPwModify.jsp:L19-L21 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사번 | userCd | 표시(조회) | - | - | - | ${userVO.userCd} | - | 출력 · 표 #1 L25 |
| 2 | 이름 | userNm | 표시(조회) | - | - | - | ${userVO.userNm} | - | 출력 · 표 #1 L25 |
| 3 | 비밀번호 | userPwTemp | 비밀번호 | Y | - | - | ${userVO.userPwTemp} | - | 입력 · 표 #1 L25 |
| 4 | 비밀번호 확인 | userPwConfirm | 비밀번호 | Y | - | - | ${userVO.userPwConfirm} | - | 입력 · 표 #1 L25 |
| 5 | userId | userId | hidden | - | - | - | ${userVO.userId} | - | 화면 간 전달 값 · L12 |
| 6 | userCd | userCd | hidden | - | - | - | ${userVO.userCd} | - | 화면 간 전달 값 · L13 |
| 7 | userPwMode | userPwMode | hidden | - | - | - | ${userVO.userPwMode} | - | 화면 간 전달 값 · L14 |
| 8 | userPw | userPw | hidden | - | - | - | ${userVO.userPw} | - | 화면 간 전달 값 · L15 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 다음에 변경 | click | 비밀번호 다음에 변경 | Ajax form submit(동기, JSON) | /cosy/psn/user/ajaxNextUserPw.do / fn_nextChange | 응답(JSON) 처리 후 화면 갱신 | cosy/psn/UserPwModify.jsp:L19, cosy/psn/UserPwModify.jsp:L86 |
| 2 | 저장 | click | 비밀번호 변경 처리 | Ajax form submit(동기, JSON) | /cosy/psn/user/ajaxUserPw.do / fn_ajaxSave | 응답(JSON) 처리 후 화면 갱신 | cosy/psn/UserPwModify.jsp:L21, cosy/psn/UserPwModify.jsp:L55 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty svo.userPwMode && svo.userPwMode != 'M'}"> | 데이터 존재 여부에 따른 표시 — !empty svo.userPwMode && svo.userPwMode != 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="userVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L9 |
| <form:hidden> | hidden 필드 4건 (userId, userCd, userPwMode, userPw) | 화면 간 키·상태 전달 | state / URL 파라미터 | L12 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="userVO" staticJavascript="false" xhtml="true" cdata="false | Commons Validator 클라이언트 검증 스크립트 생성(userVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L76 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L56 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L60 |

화면 스크립트 함수: `fn_ajaxSave()` L55, `fn_nextChange()` L86

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비밀번호 다음에 변경 (/cosy/psn/user/ajaxNextUserPw.do) | 호출 | userId, userCd, userPwMode, userPw | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비밀번호 변경 처리 (/cosy/psn/user/ajaxUserPw.do) | 호출 | userId, userCd, userPwMode, userPw | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030101_02-001 | FN | 사번, 이름, 비밀번호, 비밀번호 확인 항목을 입력·수정해야 한다 (필수: 비밀번호, 비밀번호 확인). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030101_02-002 | FN | [다음에 변경] 기능을 제공해야 한다 — 비밀번호 다음에 변경 (/cosy/psn/user/ajaxNextUserPw.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030101_02-003 | FN | [저장] 기능을 제공해야 한다 — 비밀번호 변경 처리 (/cosy/psn/user/ajaxUserPw.do). | 유지 | 상 | ④-2 |
| REQ-UI-COM_030101_02-004 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_030101_02-005 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_030101_02-006 | DT | 화면에서 사용하는 서버 요청 3건(/cosy/psn/user/userPwModify.do, /cosy/psn/user/ajaxUserPw.do, /cosy/psn/user/ajaxNextUserPw.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_030101_02-007 | BR | 필수 항목(비밀번호, 비밀번호 확인) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_030101_02-008 | SC | 버튼유형(COM_020) 권한에 따라 [다음에 변경, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [COM_030101_03] 사용자정보 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030101_03 / 사용자정보 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/psn/UserSignModify.jsp (66 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | UserController.userSignModify → /cosy/psn/user/userSignModify.do; UserController.userSignUpdate → /cosy/psn/user/userSignUpdate.do |
| 호출 파라미터 | userId |
| 화면 목적 | 시스템 관리자가 사용자정보 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사번, 이름, 파일 | 항목 3개 · 필수 1개 | cosy/psn/UserSignModify.jsp:L12-L39 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cosy/psn/UserSignModify.jsp:L28 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/psn/UserSignModify.jsp:L9 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사번 | userCd | 표시(조회) | - | - | - | ${userVO.userCd} | - | 출력 · 표 #1 L12 |
| 2 | 이름 | userNm | 표시(조회) | - | - | - | ${userVO.userNm} | - | 출력 · 표 #1 L12 |
| 3 | 파일 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 4 | userId | userId | hidden | - | - | - | ${userVO.userId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 서명 변경 처리 | form submit(POST) | /cosy/psn/user/userSignUpdate.do / fn_save | 페이지 이동(새로고침) | cosy/psn/UserSignModify.jsp:L9, cosy/psn/UserSignModify.jsp:L46 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 6건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="userVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (userId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L28 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L51 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L28 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L48 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L60 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L56 |

화면 스크립트 함수: `fn_save()` L46

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileUpload (/file/fileUpload.do) | 포함 | pfileVriablNm, pfileUnityId, pfileMaxNum, pfileMaxSize, pfileAllowExtsn, pfileExtsnTy | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030101_03-001 | FN | 사번, 이름, 파일 항목을 입력·수정해야 한다 (필수: 파일). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030101_03-002 | FN | [저장] 기능을 제공해야 한다 — 서명 변경 처리 (/cosy/psn/user/userSignUpdate.do). | 유지 | 상 | ④-1 |
| REQ-UI-COM_030101_03-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_030101_03-004 | DT | 화면에서 사용하는 서버 요청 3건(/cosy/psn/user/userSignModify.do, /cosy/psn/user/userSignUpdate.do, /file/fileUpload.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_030101_03-005 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_030101_03-006 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.4 [COM_030101_04] 사용자정보 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030101_04 / 사용자정보 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/psn/UserView.jsp (201 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | UserController.view → /cosy/psn/user/view.do |
| 호출 파라미터 | userId, userCd |
| 화면 목적 | 시스템 관리자가 사용자정보 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cosy/psn/UserView.jsp:L113-L165 |
| 입력/표시 영역 — 표 #1 | 사번, 이름, 부서, 이메일, 직위, 직급, 직책, 재직여부, 입사일, 사인 사인 변경, 퇴사일, 핸드폰번호, 집전화, 회사전화, 입사일, 퇴사일, 핸드폰번호, 집전화, 회사전화 | 항목 19개 | cosy/psn/UserView.jsp:L10-L96 |
| 버튼 영역 | 사인 변경, 목록, 사용자전환, 비밀번호 변경 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/psn/UserView.jsp:L48-L106 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 변경일자 | rgsDt | 출력(그리드) | - | - | - | ${histList[].rgsDt} | - | 목록 표 #2 L113 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${histList[].deptNm} | - | 목록 표 #2 L113 |
| 3 | 직위 | ofcpsNm | 출력(그리드) | - | - | - | ${histList[].ofcpsNm} | - | 목록 표 #2 L113 |
| 4 | 직급 | clsfNm | 출력(그리드) | - | - | - | ${histList[].clsfNm} | - | 목록 표 #2 L113 |
| 5 | 직책 | rspNm | 출력(그리드) | - | - | - | ${histList[].rspNm} | - | 목록 표 #2 L113 |
| 6 | 상태 | sttusCdId | 출력(그리드) | - | - | - | ${histList[].sttusCdId} | - | 목록 표 #2 L113 |
| 7 | 사번 | userCd | 표시(조회) | - | - | - | ${userVO.userCd} | - | 출력 · 표 #1 L10 |
| 8 | 이름 | userNm | 표시(조회) | - | - | - | ${userVO.userNm} | - | 출력 · 표 #1 L10 |
| 9 | 부서 | deptNm | 표시(조회) | - | - | - | ${userVO.deptNm} | - | 출력 · 표 #1 L10 |
| 10 | 이메일 | email | 표시(조회) | - | - | - | ${userVO.email} | - | 출력 · 표 #1 L10 |
| 11 | 직위 | ofcpsNm | 표시(조회) | - | - | - | ${userVO.ofcpsNm} | - | 출력 · 표 #1 L10 |
| 12 | 직급 | clsfNm | 표시(조회) | - | - | - | ${userVO.clsfNm} | - | 출력 · 표 #1 L10 |
| 13 | 직책 | rspNm | 표시(조회) | - | - | - | ${userVO.rspNm} | - | 출력 · 표 #1 L10 |
| 14 | 재직여부 | sttusCdNm | 표시(조회) | - | - | - | ${userVO.sttusCdNm} | - | 출력 · 표 #1 L10 |
| 15 | 입사일 | ecnyDe | 표시(조회) | - | - | date | ${userVO.ecnyDe} | - | 출력 · 표 #1 L10 |
| 16 | 사인 사인 변경 | signFileNm | 표시(조회) | - | - | - | ${userVO.signFileNm} | - | 출력 · 표 #1 L10 |
| 17 | 사인 사인 변경 | signFileFullNm | 표시(조회) | - | - | - | ${userVO.signFileFullNm} | - | 출력 · 표 #1 L10 |
| 18 | 퇴사일 | retireDe | 표시(조회) | - | - | date | ${userVO.retireDe} | - | 출력 · 표 #1 L10 |
| 19 | 핸드폰번호 | cellPhone | 표시(조회) | - | - | - | ${userVO.cellPhone} | - | 출력 · 표 #1 L10 |
| 20 | 집전화 | homePhone | 표시(조회) | - | - | - | ${userVO.homePhone} | - | 출력 · 표 #1 L10 |
| 21 | 회사전화 | cmpnyPhone | 표시(조회) | - | - | - | ${userVO.cmpnyPhone} | - | 출력 · 표 #1 L10 |
| 22 | 입사일 | ecnyDe | 표시(조회) | - | - | date | ${userVO.ecnyDe} | - | 출력 · 표 #1 L10 |
| 23 | 퇴사일 | retireDe | 표시(조회) | - | - | date | ${userVO.retireDe} | - | 출력 · 표 #1 L10 |
| 24 | 핸드폰번호 | cellPhone | 표시(조회) | - | - | - | ${userVO.cellPhone} | - | 출력 · 표 #1 L10 |
| 25 | 집전화 | homePhone | 표시(조회) | - | - | - | ${userVO.homePhone} | - | 출력 · 표 #1 L10 |
| 26 | 회사전화 | cmpnyPhone | 표시(조회) | - | - | - | ${userVO.cmpnyPhone} | - | 출력 · 표 #1 L10 |
| 27 | userId | userId | hidden | - | - | - | ${userVO.userId} | - | 화면 간 전달 값 · L6 |
| 28 | userCd | userCd | hidden | - | - | - | ${userVO.userCd} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 사인 변경 | click | 서명 변경 화면 | 스크립트 처리(URL 참조) | /cosy/psn/user/userSignModify.do / fn_signChange | 화면 내 처리 | cosy/psn/UserView.jsp:L48, cosy/psn/UserView.jsp:L190 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/psn/user/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/psn/UserView.jsp:L100 |
| 3 | 사용자전환 | click | 처리(loginUserChange) | form submit(POST) | /loginUserChange.do / fn_userChange | 페이지 이동(새로고침) | cosy/psn/UserView.jsp:L102, cosy/psn/UserView.jsp:L172 |
| 4 | 비밀번호 변경 | click | 비밀번호 변경 화면 | 스크립트 처리(URL 참조) | /cosy/psn/user/userPwModify.do / fn_userPwModify | 화면 내 처리 | cosy/psn/UserView.jsp:L106, cosy/psn/UserView.jsp:L183 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty userPwAt && userPwAt == 'Y'}"> | 데이터 존재 여부에 따른 표시 — !empty userPwAt && userPwAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L105 |
| JSTL <c:if> | <c:if test="${s.index > 0}"> | 조건부 표시 — s.index > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L137 |
| JSTL <c:set> | <c:set var="prevCdId" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L134 |
| JSTL <c:set> | <c:set var="prevCdId" value="${histList[s.index-1].sttusCdId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L137 |
| JSTL <c:choose>/<c:when> | <c:when test="${!empty userSignAt && userSignAt == 'Y'}"> | 데이터 존재 여부에 따른 표시 — !empty userSignAt && userSignAt == 'Y' | 삼항 연산자/switch 렌더링 | L43 |
| JSTL <c:choose>/<c:when> | <c:when test="${userVO.signFileNm  != ''}"> | 조건부 표시 — userVO.signFileNm  != '' | 삼항 연산자/switch 렌더링 | L52 |
| JSTL <c:choose>/<c:when> | <c:when test="${prevCdId == '' && r.sttusCdId == 'COM_003_001'}"> | 업무 상태(코드)에 따른 표시 분기 — prevCdId == '' && r.sttusCdId == 'COM_003_001'(재직) | 삼항 연산자/switch 렌더링 | L143 |
| JSTL <c:choose>/<c:when> | <c:when test="${prevCdId == 'COM_003_002' && r.sttusCdId == 'COM_003_001'}"> | 업무 상태(코드)에 따른 표시 분기 — prevCdId == 'COM_003_002'(퇴직) && r.sttusCdId == 'COM_003_001'(재직) | 삼항 연산자/switch 렌더링 | L144 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_003_002'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_003_002'(퇴직) | 삼항 연산자/switch 렌더링 | L145 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_003_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_003_001'(재직) | 삼항 연산자/switch 렌더링 | L158 |
| JSTL <c:forEach> | <c:forEach items="${histList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L136 |
| <spring:message> | 다국어 메시지 키 34건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="userVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (userId, userCd) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L100 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L175 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L186 |

화면 스크립트 함수: `fn_userChange()` L172, `fn_userPwModify()` L183, `fn_signChange()` L190, `fn_viewRedirect()` L197

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| UserSignModify (/cosy/psn/user/userSignModify.do) | 이동 | userId, userCd | 페이지 이동(form submit) | React: navigate(route, state) |
| UserList (/cosy/psn/user/list.do) | 이동 | userId, userCd | 페이지 이동(form submit) | React: navigate(route, state) |
| 처리(loginUserChange) (/loginUserChange.do) | 이동 | userId, userCd | 페이지 이동(form submit) | React: navigate(route, state) |
| UserPwModify (/cosy/psn/user/userPwModify.do) | 이동 | userId, userCd | 페이지 이동(form submit) | React: navigate(route, state) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030101_04-001 | FN | '표 #2' 목록에 변경일자, 부서, 직위, 직급, 직책, 상태 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_030101_04-002 | FN | 사번, 이름, 부서, 이메일, 직위, 직급, 직책, 재직여부, 입사일, 사인 사인 변경, 퇴사일, 핸드폰번호, 집전화, 회사전화, 입사일, 퇴사일, 핸드폰번호, 집전화, 회사전화 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030101_04-003 | FN | [사인 변경] 기능을 제공해야 한다 — 서명 변경 화면 (/cosy/psn/user/userSignModify.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030101_04-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/psn/user/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_030101_04-005 | FN | [사용자전환] 기능을 제공해야 한다 — 처리(loginUserChange) (/loginUserChange.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_030101_04-006 | FN | [비밀번호 변경] 기능을 제공해야 한다 — 비밀번호 변경 화면 (/cosy/psn/user/userPwModify.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_030101_04-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_030101_04-008 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/psn/user/view.do, /cosy/psn/user/list.do, /loginUserChange.do, /cosy/psn/user/userPwModify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_030101_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [사인 변경, 목록, 사용자전환, 비밀번호 변경] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_030101_01 | /cosy/psn/user/list.do | POST | 화면 진입(GET/POST) | sttusCdId, srchTy, srchWrd | ModelAndView → UserList | UserController.list (GenericController) | 목록 조회 |
| 2 | COM_030101_01 | /cosy/psn/user/search.do | POST | 화면 진입(GET/POST) | sttusCdId, srchTy, srchWrd | ModelAndView → UserList | UserController.list (GenericController) | 목록 조회 |
| 3 | COM_030101_01 | /cosy/psn/user/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | UserController.exceldown | 엑셀 다운로드 |
| 4 | COM_030101_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | COM_030101_01 | /cosy/psn/user/ajaxSync.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | UserController.ajaxSync | 사용자 동기화 |
| 6 | COM_030101_01 | /cosy/psn/user/view.do | POST | form submit(POST) | sttusCdId, srchTy, srchWrd | ModelAndView → UserView | UserController.view | 상세 조회 |
| 7 | COM_030101_01 | /cosy/psn/user/ajaxUserPwInit.do | POST | Ajax form submit(동기, JSON) | sttusCdId, srchTy, srchWrd | JSON {resultCd, message, ...} | UserController.ajaxUserPwInit | 비밀번호 초기화 |
| 8 | COM_030101_02 | /cosy/psn/user/userPwModify.do | POST | 화면 진입(GET/POST) | userCd, userNm, userPwTemp, userPwConfirm | ModelAndView → UserPwModify | UserController.userPwModify | 비밀번호 변경 화면 |
| 9 | COM_030101_02 | /cosy/psn/user/ajaxUserPw.do | POST | Ajax form submit(동기, JSON) | userCd, userNm, userPwTemp, userPwConfirm | JSON {resultCd, message, ...} | UserController.ajaxUserPw | 비밀번호 변경 처리 |
| 10 | COM_030101_02 | /cosy/psn/user/ajaxNextUserPw.do | POST | Ajax form submit(동기, JSON) | userCd, userNm, userPwTemp, userPwConfirm | JSON {resultCd, message, ...} | UserController.ajaxNextUserPw | 비밀번호 다음에 변경 |
| 11 | COM_030101_03 | /cosy/psn/user/userSignModify.do | POST | 화면 진입(GET/POST) | userCd, userNm | ModelAndView → UserSignModify | UserController.userSignModify | 서명 변경 화면 |
| 12 | COM_030101_03 | /cosy/psn/user/userSignUpdate.do | POST | 화면 진입(GET/POST) | userCd, userNm | ModelAndView → UserSignModify | UserController.userSignUpdate | 서명 변경 처리 |
| 13 | COM_030101_03 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 14 | COM_030101_04 | /cosy/psn/user/view.do | POST | 화면 진입(GET/POST) | userCd, userNm, deptNm, email, ofcpsNm, clsfNm, rspNm, sttusCdNm 외 12 | ModelAndView → UserView | UserController.view | 상세 조회 |
| 15 | COM_030101_04 | /cosy/psn/user/list.do | POST | form submit(POST) | userCd, userNm, deptNm, email, ofcpsNm, clsfNm, rspNm, sttusCdNm 외 12 | ModelAndView → UserList | UserController.list (GenericController) | 목록 조회 |
| 16 | COM_030101_04 | /loginUserChange.do | POST | form submit(POST) | userCd, userNm, deptNm, email, ofcpsNm, clsfNm, rspNm, sttusCdNm 외 12 | 확인 필요 | LoginController.loginUserChange | 처리(loginUserChange) |
| 17 | COM_030101_04 | /cosy/psn/user/userPwModify.do | POST | 스크립트 처리(URL 참조) | userCd, userNm, deptNm, email, ofcpsNm, clsfNm, rspNm, sttusCdNm 외 12 | ModelAndView → UserPwModify | UserController.userPwModify | 비밀번호 변경 화면 |
| 18 | COM_030101_04 | /cosy/psn/user/userSignModify.do | POST | 스크립트 처리(URL 참조) | userCd, userNm, deptNm, email, ofcpsNm, clsfNm, rspNm, sttusCdNm 외 12 | ModelAndView → UserSignModify | UserController.userSignModify | 서명 변경 화면 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_030101_01 | list | /api/cosy/psn/user | GET | ?sttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [userCd, userNm, deptNm, cmpnyPhone, email, ofcpsNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_030101_01 | /cosy/psn/user/exceldown.do | /api/cosy/psn/user/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| COM_030101_01 | /cosy/psn/user/ajaxSync.do | /api/cosy/psn/user/sync | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030101_01 | /cosy/psn/user/view.do | /api/cosy/psn/user/{userId} | GET | path: userId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030101_01 | /cosy/psn/user/ajaxUserPwInit.do | /api/cosy/psn/user/userPwInit | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030101_02 | userVO | /api/cosy/psn/user/userPwModify | GET | - | { userVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030101_02 | /cosy/psn/user/ajaxUserPw.do | /api/cosy/psn/user/userPw | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030101_02 | /cosy/psn/user/ajaxNextUserPw.do | /api/cosy/psn/user/nextUserPw | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030101_03 | userVO | /api/cosy/psn/user/userSignModify | GET | - | { userVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030101_04 | userVO | /api/cosy/psn/user/{userId} | GET | path: userId | { userVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030101_04 | /cosy/psn/user/list.do | /api/cosy/psn/user | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030101_04 | /loginUserChange.do | /api/loginUserChange | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030101_04 | /cosy/psn/user/userPwModify.do | /api/cosy/psn/user/userPwModify | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030101_04 | /cosy/psn/user/userSignModify.do | /api/cosy/psn/user/userSignModify | POST | body: UserVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_003 | 사용자 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_003 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| COM_030101_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| COM_030101_01 | 엑셀 업로드 | goExcelUpload → /excel/upload.do 팝업(ExcelUpload.jsp) | xls/xlsx, 양식 고정 | 업로드 API + 검증 결과 응답 |
| COM_030101_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |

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

| 테이블 | 설명 | COM_030101_01 | COM_030101_02 | COM_030101_03 | COM_030101_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COCM_EXCEL_TEMP | 엑셀 업로드 TEMP | C, D | C, D | C, D | C, D |  |
| TB_COCM_FILE | 첨부파일 | R | R | R | R |  |
| TB_COSY_AUTH | 권한 | R | R | R | R |  |
| TB_COSY_AUTH_USER | 권한사용자 | D | D | D | D |  |
| TB_COSY_AUTH_USER_HIST | 권한사용자 이력 | U | U | U | U |  |
| TB_COSY_BBS_CTGRY | - | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | C, R, U | C, R, U | C, R, U | C, R, U |  |
| TB_COSY_PSN_CLSF | 직급 | R | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R |  |
| TB_COSY_PSN_OFCPS | 직위 | R | R | R | R |  |
| TB_COSY_PSN_RSP | 직책 | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | C, R, U | C, R, U | C, R, U | C, R, U |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_SANCTN | 결재 정보 | R | R | R | R |  |
| TB_COSY_SANCTN_KND | 결재 종류 | R | R | R | R |  |
| TB_COSY_SYNC_USER | 사용자 동기화 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_TRSM_KND | 전송 종류 | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_030101_01 | UserController | UserServiceImpl | UserMapper | cosy/psn/UserMapper.xml |
| COM_030101_02 | UserController | UserServiceImpl | UserMapper | cosy/psn/UserMapper.xml |
| COM_030101_03 | UserController | UserServiceImpl | UserMapper | cosy/psn/UserMapper.xml |
| COM_030101_04 | UserController | UserServiceImpl | UserMapper | cosy/psn/UserMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/psn/user | GET | UserController.list → UserServiceImpl → UserMapper | ?sttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [userCd, userNm, deptNm, cmpnyPhone, email, ofcpsNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/excel | GET | UserController.exceldown → UserServiceImpl → UserMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/sync | POST | UserController.ajaxSync → UserServiceImpl → UserMapper | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/{userId} | GET | UserController.view → UserServiceImpl → UserMapper | path: userId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/userPwInit | POST | UserController.ajaxUserPwInit → UserServiceImpl → UserMapper | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/userPwModify | GET | UserController.userPwModify → UserServiceImpl → UserMapper | - | { userVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/userPw | POST | UserController.ajaxUserPw → UserServiceImpl → UserMapper | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/nextUserPw | POST | UserController.ajaxNextUserPw → UserServiceImpl → UserMapper | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/userSignModify | GET | UserController.userSignModify → UserServiceImpl → UserMapper | - | { userVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/loginUserChange | POST | LoginController.loginUserChange → - → - | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/userPwModify | POST | UserController.userPwModify → UserServiceImpl → UserMapper | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/psn/user/userSignModify | POST | UserController.userSignModify → UserServiceImpl → UserMapper | body: UserVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | COM_030101_02 | 데이터 존재 여부에 따른 표시: !empty svo.userPwMode && svo.userPwMode != 'M' 일 때 [다음에 변경] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/psn/UserPwModify.jsp:L19 |
| BR-002 | COM_030101_04 | 데이터 존재 여부에 따른 표시: !empty userPwAt && userPwAt == 'Y' 일 때 [비밀번호 변경] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/psn/UserView.jsp:L106 |
| BR-003 | 전 화면 | updateUserPw() — 사용자 비빌번호 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | UserServiceImpl.java:L40 |
| BR-004 | 전 화면 | userPwInitList() — 사용자 비빌번호 초기화 | 서버(ServiceImpl) | 백엔드 서비스 유지 | UserServiceImpl.java:L44 |
| BR-005 | 전 화면 | userSignUpdate() — 사용자 서명 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | UserServiceImpl.java:L60 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 비밀번호(userPwTemp) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/psn/UserPwModify.jsp:L39 |
| 비밀번호 확인(userPwConfirm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/psn/UserPwModify.jsp:L43 |
| 비밀번호(userPwTemp) | 필수, password1, password2, password3, password4 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateUserVO) | Zod 스키마 + 서버 @Valid | validator/cosy/psn/UserPw.xml |
| 비밀번호 확인(userPwConfirm) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateUserVO) | Zod 스키마 + 서버 @Valid | validator/cosy/psn/UserPw.xml |
| !validateUserVO(document.form1)){ return; }else{ if( $("#userPwTemp").val() != $("#userPwConfirm").val() | 스크립트 검증 | 비밀번호와 비밀번호 확인이 일치하지 않습니다. | JS | Zod refine / 서버 검증 | cosy/psn/UserPwModify.jsp:L56 |
| newPw == "<c:out value='${userVO.userPw}'/>" | 스크립트 검증 | 사용불가 비밀번호입니다. | JS | Zod refine / 서버 검증 | cosy/psn/UserPwModify.jsp:L71 |
| selectorListMap.get("multi_selectorsignUnityId").getFileTotal() == 0 | 스크립트 검증 | 서명 이미지 파일은 필수입니다. | JS | Zod refine / 서버 검증 | cosy/psn/UserSignModify.jsp:L47 |
| sttusCdId == "COM_003_002" | 스크립트 검증 | 전환이 불가능한 사용자입니다. | JS | Zod refine / 서버 검증 | cosy/psn/UserView.jsp:L174 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 동기화 하시겠습니까? | confirm() → 확인 모달 | cosy/psn/UserList.jsp:L110 |
| MSG-002 | 확인 | 비밀번호를 초기화 하시겠습니까? | confirm() → 확인 모달 | cosy/psn/UserList.jsp:L132 |
| MSG-003 | 알림 | 비밀번호와 비밀번호 확인이 일치하지 않습니다. | alert() → Toast | cosy/psn/UserPwModify.jsp:L60 |
| MSG-004 | 알림 | 사용불가 비밀번호입니다. | alert() → Toast | cosy/psn/UserPwModify.jsp:L72 |
| MSG-005 | 알림 | 서명 이미지 파일은 필수입니다. | alert() → Toast | cosy/psn/UserSignModify.jsp:L48 |
| MSG-006 | 알림 | 전환이 불가능한 사용자입니다. | alert() → Toast | cosy/psn/UserView.jsp:L175 |
| MSG-007 | 서버 | 사번 (user.userCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 이름 (user.userNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 부서 정보 (dept.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 이메일 (user.email) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 회사전화 (user.cmpnyPhone) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 핸드폰번호 (user.cellPhone) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 재직여부 (user.sttusCdNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 직위정보 (ofcps.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 직책정보 (rsp.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 직급정보 (clsf.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 부서코드 (dept.deptCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 부서명 (dept.deptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 직위코드 (ofcps.ofcpsCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 직위명 (ofcps.ofcpsNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 직책코드 (rsp.rspCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 직책명 (rsp.rspNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 직급코드 (clsf.clsfCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 직급명 (clsf.clsfNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 사용자 정보 (user.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 정상적으로 동기화되었습니다. (common.msg.sync.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 비밀번호 변경 (user.userPw.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-030 | 서버 | 다음 로그인시 변경해 주세요. (user.msg.nextUserPw) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-031 | 서버 | 총 {0} 건 초기화 되었습니다. (user.msg.userPw.initCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-032 | 서버 | 사인 변경 (sanctn.signChange.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사용자 목록 (/cosy/psn/user/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_030101_01 |
| 사용자 검색 (/cosy/psn/user/search.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_030101_02 |
| 사용자 상세조회 (/cosy/psn/user/view.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_030101_03 |
| 사용자 엑셀다운 (/cosy/psn/user/exceldown.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC COM_030101_04 |
| 사용자 동기화 (/cosy/psn/user/ajaxSync.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030101_05 |
| 비밀번호 초기화 (/cosy/psn/user/ajaxUserPwInit.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030101_06 |
| 비밀번호 변경 화면 (/cosy/psn/user/userPwModify.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC COM_030101_07 |
| 비밀번호 변경 처리 (/cosy/psn/user/ajaxUserPw.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030101_08 |
| 서명 변경 화면 (/cosy/psn/user/userSignModify.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030101_10 |
| 서명 변경 처리 (/cosy/psn/user/userSignUpdate.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030101_11 |
| 사용자 변경 (/ajaxLoginChange.go) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_000007_01 |
| 엑셀업로드 화면 (/excel/upload.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀업로드(COM_020_008) | TB_COSY_RSC COM_000001_11 |
| 엑셀업로드 처리 (/excel/ajaxUploadSave.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_000001_12 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 42곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: userId, syncDate, userCd, userPwMode, userPw
- [ ] 프론트 권한 제어와 별도로 API 단에서 권한을 검증하는지 확인 (현행 URL 자원 권한 TB_COSY_RSC 유지)
- [ ] 개인정보 마스킹 위치 — 개인정보 추정 필드: fn_userPwInit, userPw, email, userPwMode, userPwTemp, userPwConfirm, j_userPw, userPwAt, fn_userPwModify, userPwModify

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
| COM_030101_01 | /cosy/psn/user/list.do, /cosy/psn/user/search.do | /cosy/psn/user | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030101_02 | /cosy/psn/user/userPwModify.do | /cosy/psn/user/new , /cosy/psn/user/:userId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030101_03 | /cosy/psn/user/userSignModify.do, /cosy/psn/user/userSignUpdate.do | /cosy/psn/user/new , /cosy/psn/user/:userId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030101_04 | /cosy/psn/user/view.do | /cosy/psn/user/:userId | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_030101_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_030101_01, COM_030101_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_030101_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_030101_01, COM_030101_02, COM_030101_03, COM_030101_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_030101_01 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_030101_01, COM_030101_02, COM_030101_03, COM_030101_04 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | COM_030101_03 |  |
| 공통 | <ExcelUploadModal /> | goExcelUpload | COM_030101_01 |  |
| 업무 | <UserList /> | cosy/psn/UserList.jsp | COM_030101_01 | 목록 |
| 업무 | <UserPwModify /> | cosy/psn/UserPwModify.jsp | COM_030101_02 | 등록·수정 |
| 업무 | <UserSignModify /> | cosy/psn/UserSignModify.jsp | COM_030101_03 | 등록·수정 |
| 업무 | <UserView /> | cosy/psn/UserView.jsp | COM_030101_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_030101_01, COM_030101_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_030101_01, COM_030101_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_030101_01, COM_030101_02 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | COM_030101_01, COM_030101_02, COM_030101_03, COM_030101_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-005 | COM_030101_02 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-006 | 엑셀 업로드 양식·검증 규칙 차이 | 중 | 중 | 현행 양식/검증 규칙 문서화 후 동일 적용 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_030101_01, COM_030101_02, COM_030101_03, COM_030101_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_030101_01 | REQ-FN-COM_030101_01-001 — 검색 조건(재직여부, 검색구분, 검색어)으로 사용자정보 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-002 — '검색 결과 총 n 건' 목록에 사번, 이름, 부서, 회사전화, 이메일, 직위, 재직여부 컬럼을 표시해야 한다 (정렬: 사번, 이름, 부서, 회사전화, 이메일, 직위, 재직여부)  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/psn/user/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cosy/psn/user/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-005 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-006 — [비밀번호 초기화] 기능을 제공해야 한다 — 비밀번호 초기화 (/cosy/psn/user/ajaxUserPwInit.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-007 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-SC-COM_030101_01-012 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운, 엑셀업로드, 비밀번호 초기화] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-013 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_01 | REQ-FN-COM_030101_01-014 — 엑셀 업로드(양식 다운로드·검증·일괄 등록)를 공통 엑셀 업로드 모달과 업로드 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_02 | REQ-FN-COM_030101_02-001 — 사번, 이름, 비밀번호, 비밀번호 확인 항목을 입력·수정해야 한다 (필수: 비밀번호, 비밀번호 확인). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_02 | REQ-FN-COM_030101_02-002 — [다음에 변경] 기능을 제공해야 한다 — 비밀번호 다음에 변경 (/cosy/psn/user/ajaxNextUserPw.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_02 | REQ-FN-COM_030101_02-003 — [저장] 기능을 제공해야 한다 — 비밀번호 변경 처리 (/cosy/psn/user/ajaxUserPw.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_02 | REQ-BR-COM_030101_02-007 — 필수 항목(비밀번호, 비밀번호 확인) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_02 | REQ-SC-COM_030101_02-008 — 버튼유형(COM_020) 권한에 따라 [다음에 변경, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_03 | REQ-FN-COM_030101_03-001 — 사번, 이름, 파일 항목을 입력·수정해야 한다 (필수: 파일). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_03 | REQ-FN-COM_030101_03-002 — [저장] 기능을 제공해야 한다 — 서명 변경 처리 (/cosy/psn/user/userSignUpdate.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_03 | REQ-SC-COM_030101_03-005 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_03 | REQ-FN-COM_030101_03-006 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-FN-COM_030101_04-001 — '표 #2' 목록에 변경일자, 부서, 직위, 직급, 직책, 상태 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-FN-COM_030101_04-002 — 사번, 이름, 부서, 이메일, 직위, 직급, 직책, 재직여부, 입사일, 사인 사인 변경, 퇴사일, 핸드폰번호, 집전화, 회사전화, 입사일, 퇴사일, 핸드폰번호, 집전화, 회사전화  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-FN-COM_030101_04-003 — [사인 변경] 기능을 제공해야 한다 — 서명 변경 화면 (/cosy/psn/user/userSignModify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-FN-COM_030101_04-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/psn/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-FN-COM_030101_04-005 — [사용자전환] 기능을 제공해야 한다 — 처리(loginUserChange) (/loginUserChange.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-FN-COM_030101_04-006 — [비밀번호 변경] 기능을 제공해야 한다 — 비밀번호 변경 화면 (/cosy/psn/user/userPwModify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030101_04 | REQ-SC-COM_030101_04-009 — 버튼유형(COM_020) 권한에 따라 [사인 변경, 목록, 사용자전환, 비밀번호 변경] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
