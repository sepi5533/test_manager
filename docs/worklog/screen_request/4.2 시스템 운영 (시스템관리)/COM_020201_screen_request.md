# JSP → React 전환 요구사항 정의서 — COM_020201 권한그룹관리

> 근거: `blueit/docs/screen_analize.pdf` 4.2 시스템 운영(시스템관리) No.5 · 메뉴 ID COM_020201 · 진입 URL `/cosy/auth/list.do`  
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
| 포함 범위 | COM_020201 메뉴(시스템 운영 > 메뉴권한 > 권한그룹관리) 화면 JSP 6본: AuthList, AuthRegist, AuthView, FindDeptPopup, FindUserPopup, IncDeptTree |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사용자 상태 | 공통코드 COM_003 — 재직, 퇴직, 휴직 |
| 결재자 구분 | 공통코드 COM_008 — 기안, 결재, 검토, 합의 |
| 사용자 유형 | 공통코드 COM_002 — 내부, 외부, 관리자 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_020201_01 | 권한그룹관리 목록 | 시스템 운영 > 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cosy/auth/AuthList.jsp | /cosy/auth/list.do, /cosy/auth/search.do | AuthController.list(), AuthController.list() | 목록 | N | 유지 | 상 | 하 |  |
| COM_020201_02 | 권한그룹관리 등록/수정 | 시스템 운영 > 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cosy/auth/AuthRegist.jsp | /cosy/auth/regist.do, /cosy/auth/modify.do | AuthController.regist(), AuthController.modify() | 등록·수정 | N | 유지 | 상 | 상 |  |
| COM_020201_03 | 권한그룹관리 상세 | 시스템 운영 > 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cosy/auth/AuthView.jsp | /cosy/auth/view.do | AuthController.view() | 상세 | N | 유지 | 상 | 하 |  |
| COM_020201_04 | 권한그룹관리 팝업 | 시스템 운영 > 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cocm/find/FindDeptPopup.jsp | /find/dept/list.do | FindController.deptList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| COM_020201_05 | 권한그룹관리 팝업 | 시스템 운영 > 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cocm/find/FindUserPopup.jsp | /find/user/list.do | FindController.userList() | 팝업 | N | 개선(모달) | 상 | 상 | 전자결재 |
| COM_020201_06 | 권한그룹관리 조각 | 시스템 운영 > 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cocm/find/IncDeptTree.jsp | /find/incDeptTree.do | FindController.incDeptTree() | 조각(include) | N | 유지 | 상 | 중 |  |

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
| /find/incDeptTree.do | 업무 공통 조각 화면(incDeptTree) | 2 | <IncDeptTree /> |

## 3. 화면 상세 분석

### 3.1 [COM_020201_01] 권한그룹관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020201_01 / 권한그룹관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/auth/AuthList.jsp (83 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cosy/auth/list.do); AuthController.list → /cosy/auth/list.do; AuthController.list → /cosy/auth/search.do |
| 호출 파라미터 | authId |
| 화면 목적 | 시스템 관리자가 권한그룹관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cosy/auth/AuthList.jsp:L9-L27 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(5개 컬럼), 페이징 | 행 클릭: fn_view('${r.authId}'); | cosy/auth/AuthList.jsp:L34-L69 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/auth/AuthList.jsp:L70 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/auth/AuthList.jsp:L23-L30 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 권한 | - | ${authVO.srchTy} | 고정 옵션 | 검색 조건 · L14 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${authVO.srchWrd} | - | 검색 조건 · L20 |
| 3 | 권한코드 | authId | 출력(그리드) | - | - | - | ${list[].authId} | - | 목록 표 #1 L34 · 정렬키 AUTH_ID |
| 4 | 권한 | authNm | 출력(그리드) | - | - | - | ${list[].authNm} | - | 목록 표 #1 L34 · 정렬키 AUTH_NM |
| 5 | 권한설명 | authDc | 출력(그리드) | - | - | - | ${list[].authDc} | - | 목록 표 #1 L34 · 정렬키 AUTH_DC |
| 6 | 대상 | userNm | 출력(그리드) | - | - | - | ${list[].userNm} | - | 목록 표 #1 L34 · 정렬키 USER_NM, DEPT_NM |
| 7 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L34 · 정렬키 USE_AT |
| 8 | authId | authId | hidden | - | - | - | ${authVO.authId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/auth/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/auth/AuthList.jsp:L23 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/auth/regist.do / goAction | 페이지 이동(새로고침) | cosy/auth/AuthList.jsp:L30 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/auth/view.do / fn_view | 페이지 이동(새로고침) | cosy/auth/AuthList.jsp:L34 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.userCnt - 1 > 0}"> | 조건부 표시 — r.userCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L60 |
| JSTL <c:if> | <c:if test="${!empty r.userNm and !empty r.deptNm}"> | 데이터 존재 여부에 따른 표시 — !empty r.userNm and !empty r.deptNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L61 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L63 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L53 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="authVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (authId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L70 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L23 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L70 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L45 |

화면 스크립트 함수: `fn_view()` L77

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| AuthRegist (/cosy/auth/regist.do) | 이동 | authId | 페이지 이동(form submit) | React: navigate(route, state) |
| AuthView (/cosy/auth/view.do) | 이동 | authId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020201_01-001 | FN | 검색 조건(검색구분, 검색어)으로 권한그룹관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_020201_01-002 | FN | '검색 결과 총 n 건' 목록에 권한코드, 권한, 권한설명, 대상, 사용여부 컬럼을 표시해야 한다 (정렬: 권한코드, 권한, 권한설명, 대상, 사용여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/auth/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020201_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/auth/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020201_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-COM_020201_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_020201_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/auth/list.do, /cosy/auth/search.do, /cosy/auth/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020201_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [COM_020201_02] 권한그룹관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020201_02 / 권한그룹관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/auth/AuthRegist.jsp (336 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | AuthController.regist → /cosy/auth/regist.do; AuthController.modify → /cosy/auth/modify.do |
| 호출 파라미터 | msgTy, authId, userIdArr, userBgndeArr, deptIdArr |
| 화면 목적 | 시스템 관리자가 권한그룹관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cosy/auth/AuthRegist.jsp:L109-L151 |
| 목록 영역 — 표 #3 | 그리드(3개 컬럼) | - | cosy/auth/AuthRegist.jsp:L171-L206 |
| 입력/표시 영역 — 표 #1 | 권한코드, 권한, 권한설명, 사용여부 | 항목 4개 · 필수 3개 | cosy/auth/AuthRegist.jsp:L18-L74 |
| 버튼 영역 | 중복체크, 목록, 저장, 삭제, 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/auth/AuthRegist.jsp:L36-L233 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${userList[].deptNm} | - | 목록 표 #2 L109 |
| 2 | 사용자ID | userId | 출력(그리드) | - | - | - | ${userList[].userId} | - | 목록 표 #2 L109 |
| 3 | 사용자명 | userNm | 출력(그리드) | - | - | - | ${userList[].userNm} | - | 목록 표 #2 L109 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L109 |
| 5 | 부서ID | deptId | 출력(그리드) | - | - | - | ${deptList[].deptId} | - | 목록 표 #3 L171 |
| 6 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${deptList[].deptNm} | - | 목록 표 #3 L171 |
| 7 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L171 |
| 8 | 권한코드 | authId | 텍스트 | Y | - | - | ${authVO.authId} | - | 입력 · 표 #1 L18 |
| 9 | 권한 | authNm | 텍스트 | Y | - | - | ${authVO.authNm} | - | 입력 · 표 #1 L18 |
| 10 | 권한설명 | authDc | 장문(textarea) | N | - | - | ${authVO.authDc} | - | 입력 · 표 #1 L18 |
| 11 | 사용여부 | useAt | 선택(콤보) | Y | 사용 | - | ${authVO.useAt} | 고정 옵션 | 입력 · 표 #1 L18 |
| 12 | msgTy | msgTy | hidden | - | - | - | ${authVO.msgTy} | - | 화면 간 전달 값 · L15 |
| 13 | authId | authId | hidden | - | - | - | ${authVO.authId} | - | 화면 간 전달 값 · L30 |
| 14 | userIdArr | userIdArr | hidden | - | - | - | ${authVO.userIdArr} | - | 화면 간 전달 값 · L102 |
| 15 | userBgndeArr | userBgndeArr | hidden | - | - | - | ${authVO.userBgndeArr} | - | 화면 간 전달 값 · L103 |
| 16 | deptIdArr | deptIdArr | hidden | - | - | - | ${authVO.deptIdArr} | - | 화면 간 전달 값 · L165 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 중복체크 | click | 중복 확인 | 스크립트 처리(URL 참조) | /cosy/auth/ajaxDuplChk.do / fn_duplchk | 화면 내 처리 | cosy/auth/AuthRegist.jsp:L36, cosy/auth/AuthRegist.jsp:L305 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/auth/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/auth/AuthRegist.jsp:L78 |
| 3 | 저장 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_save() | 화면 내 처리 | cosy/auth/AuthRegist.jsp:L80, cosy/auth/AuthRegist.jsp:L319 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/auth/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/auth/AuthRegist.jsp:L83 |
| 5 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cosy/auth/AuthRegist.jsp:L163 |
| 6 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cosy/auth/AuthRegist.jsp:L220 |
| 7 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cosy/auth/AuthRegist.jsp:L233 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:if> | <c:if test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L33 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty authVO.authId}"> | 데이터 존재 여부에 따른 표시 — empty authVO.authId | 삼항 연산자/switch 렌더링 | L8 |
| JSTL <c:forEach> | <c:forEach items="${userList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L133 |
| JSTL <c:forEach> | <c:forEach items="${deptList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L191 |
| <spring:message> | 다국어 메시지 키 24건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L26 |
| <form:form> | <form:form commandName="authVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (msgTy, authId, userIdArr, userBgndeArr, deptIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L15 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="authVO" staticJavascript="false" xhtml="true" cdata="false | Commons Validator 클라이언트 검증 스크립트 생성(authVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L78 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L320 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L83 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L100 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L240 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L146 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L34 |

화면 스크립트 함수: `fn_setUserInfo()` L244, `fn_setDeptInfo()` L276, `fn_duplchk()` L305, `fn_save()` L319

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 중복 확인 (/cosy/auth/ajaxDuplChk.do) | 호출 | msgTy, authId, userIdArr, userBgndeArr, deptIdArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| AuthList (/cosy/auth/list.do) | 이동 | msgTy, authId, userIdArr, userBgndeArr, deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cosy/auth/delete.do) | 처리 | msgTy, authId, userIdArr, userBgndeArr, deptIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FindDeptPopup (/find/dept/list.do) | 팝업 | msgTy, authId, userIdArr, userBgndeArr, deptIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020201_02-001 | FN | '표 #2' 목록에 부서명, 사용자ID, 사용자명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_020201_02-002 | FN | '표 #3' 목록에 부서ID, 부서명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-COM_020201_02-003 | FN | 권한코드, 권한, 권한설명, 사용여부 항목을 입력·수정해야 한다 (필수: 권한코드, 권한, 사용여부). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020201_02-004 | FN | [중복체크] 기능을 제공해야 한다 — 중복 확인 (/cosy/auth/ajaxDuplChk.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020201_02-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/auth/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020201_02-006 | FN | [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-COM_020201_02-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/auth/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-COM_020201_02-008 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-COM_020201_02-009 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-FN-COM_020201_02-010 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-7 |
| REQ-UI-COM_020201_02-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_020201_02-012 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/auth/regist.do, /cosy/auth/modify.do, /cosy/auth/list.do, /cosy/auth/delete.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_020201_02-013 | BR | 필수 항목(권한코드, 권한, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_020201_02-014 | SC | 버튼유형(COM_020) 권한에 따라 [중복체크, 목록, 저장, 삭제, 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [COM_020201_03] 권한그룹관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020201_03 / 권한그룹관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/auth/AuthView.jsp (99 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | AuthController.view → /cosy/auth/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 권한그룹관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cosy/auth/AuthView.jsp:L46-L68 |
| 목록 영역 — 표 #3 | 그리드(2개 컬럼) | - | cosy/auth/AuthView.jsp:L75-L94 |
| 입력/표시 영역 — 표 #1 | 권한코드, 권한, 권한설명, 사용여부 | 항목 4개 | cosy/auth/AuthView.jsp:L8-L31 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/auth/AuthView.jsp:L35-L38 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${userList[].deptNm} | - | 목록 표 #2 L46 |
| 2 | 사용자ID | userCd | 출력(그리드) | - | - | - | ${userList[].userCd} | - | 목록 표 #2 L46 |
| 3 | 사용자명 | userNm | 출력(그리드) | - | - | - | ${userList[].userNm} | - | 목록 표 #2 L46 |
| 4 | 부서ID | deptCd | 출력(그리드) | - | - | - | ${deptList[].deptCd} | - | 목록 표 #3 L75 |
| 5 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${deptList[].deptNm} | - | 목록 표 #3 L75 |
| 6 | 권한코드 | authId | 표시(조회) | - | - | - | ${authVO.authId} | - | 출력 · 표 #1 L8 |
| 7 | 권한 | authNm | 표시(조회) | - | - | - | ${authVO.authNm} | - | 출력 · 표 #1 L8 |
| 8 | 권한설명 | authDc | 장문(textarea) | - | - | - | ${authVO.authDc} | - | 출력 · 표 #1 L8 |
| 9 | 사용여부 | useAt | 표시(조회) | - | - | - | ${authVO.useAt} | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cosy/auth/search.do / goSrchList | 화면 내 처리 | cosy/auth/AuthView.jsp:L35 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/auth/regist.do / goAction | 페이지 이동(새로고침) | cosy/auth/AuthView.jsp:L36 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cosy/auth/modify.do / goAction | 페이지 이동(새로고침) | cosy/auth/AuthView.jsp:L37 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/auth/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/auth/AuthView.jsp:L38 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${userList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L60 |
| JSTL <c:forEach> | <c:forEach items="${deptList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L87 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="authVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L36 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L38 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| AuthList (/cosy/auth/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| AuthRegist (/cosy/auth/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| AuthRegist (/cosy/auth/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cosy/auth/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020201_03-001 | FN | '표 #2' 목록에 부서명, 사용자ID, 사용자명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_020201_03-002 | FN | '표 #3' 목록에 부서ID, 부서명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-COM_020201_03-003 | FN | 권한코드, 권한, 권한설명, 사용여부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020201_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/auth/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020201_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/auth/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020201_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/auth/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_020201_03-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/auth/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_020201_03-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_020201_03-009 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/auth/view.do, /cosy/auth/search.do, /cosy/auth/regist.do, /cosy/auth/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020201_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.4 [COM_020201_04] 권한그룹관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020201_04 / 권한그룹관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cocm/find/FindDeptPopup.jsp (229 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /find/incDeptTree.do |
| 진입 경로 | FindController.deptList → /find/dept/list.do |
| 호출 파라미터 | incOpenTy, _lowerDeptAt, deptId, deptCd, deptNm, deptBgnde, upperDeptId, upperDeptCd, upperDeptNm, dprlrUserId, dprlrUserCd, dprlrUserNm |
| 화면 목적 | 시스템 관리자가 권한그룹관리 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | 행 클릭: fn_removeRow(this); | cocm/find/FindDeptPopup.jsp:L35-L73 |
| 포함 영역 | /find/incDeptTree.do | 업무 공통 조각 화면(incDeptTree) | cocm/find/FindDeptPopup.jsp:L10 |
| 버튼 영역 | 선택, 초기화, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cocm/find/FindDeptPopup.jsp:L21-L98 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L35 |
| 2 | 부서 | deptId | 출력(그리드) | - | - | - | ${selectedList[].deptId} | - | 목록 표 #1 L35 |
| 3 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L35 |
| 4 | incOpenTy | incOpenTy | hidden | - | - | - | ${findVO.incOpenTy} | - | 화면 간 전달 값 · L6 |
| 5 | _lowerDeptAt | _lowerDeptAt | hidden | - | - | - | ${findVO._lowerDeptAt} | - | 화면 간 전달 값 · L28 |
| 6 | deptId | deptId | hidden | - | - | - | ${findVO.deptId} | - | 화면 간 전달 값 · L54 |
| 7 | deptCd | deptCd | hidden | - | - | - | ${findVO.deptCd} | - | 화면 간 전달 값 · L55 |
| 8 | deptNm | deptNm | hidden | - | - | - | ${findVO.deptNm} | - | 화면 간 전달 값 · L56 |
| 9 | deptBgnde | deptBgnde | hidden | - | - | - | ${findVO.deptBgnde} | - | 화면 간 전달 값 · L57 |
| 10 | upperDeptId | upperDeptId | hidden | - | - | - | ${findVO.upperDeptId} | - | 화면 간 전달 값 · L58 |
| 11 | upperDeptCd | upperDeptCd | hidden | - | - | - | ${findVO.upperDeptCd} | - | 화면 간 전달 값 · L59 |
| 12 | upperDeptNm | upperDeptNm | hidden | - | - | - | ${findVO.upperDeptNm} | - | 화면 간 전달 값 · L60 |
| 13 | dprlrUserId | dprlrUserId | hidden | - | - | - | ${findVO.dprlrUserId} | - | 화면 간 전달 값 · L61 |
| 14 | dprlrUserCd | dprlrUserCd | hidden | - | - | - | ${findVO.dprlrUserCd} | - | 화면 간 전달 값 · L62 |
| 15 | dprlrUserNm | dprlrUserNm | hidden | - | - | - | ${findVO.dprlrUserNm} | - | 화면 간 전달 값 · L63 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cocm/find/FindDeptPopup.jsp:L21, cocm/find/FindDeptPopup.jsp:L179 |
| 2 | 초기화 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_selectedReset() | 화면 내 처리 | cocm/find/FindDeptPopup.jsp:L22, cocm/find/FindDeptPopup.jsp:L112 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cocm/find/FindDeptPopup.jsp:L98, cocm/find/FindDeptPopup.jsp:L165 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_removeRow(this); | 화면 내 처리 | cocm/find/FindDeptPopup.jsp:L35 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${findVO.incOpenTy == 'M'}"> | 조건부 표시 — findVO.incOpenTy == 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${findVO.incOpenTy != 'M'}"> | 조건부 표시 — findVO.incOpenTy != 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${!empty r.deptId}"> | 데이터 존재 여부에 따른 표시 — !empty r.deptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:forEach> | <c:forEach items="${selectedList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L49 |
| <spring:message> | 다국어 메시지 키 10건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L18 |
| <form:form> | <form:form commandName="findVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 12건 (incOpenTy, _lowerDeptAt, deptId, deptCd, deptNm, deptBgnde, upperDeptId, upperDeptCd, upperDeptNm, dprlrUserId, dprlrUserCd, dprlrUserNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/find/incDeptTree.do"> | 서버 측 부분화면 포함(업무 공통 조각 화면(incDeptTree)) | <IncDeptTree /> | L10 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L122 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L223 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L106 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L156 |

화면 스크립트 함수: `fn_selectedReset()` L112, `fn_selected()` L117, `fn_addDept()` L137, `fn_addRow()` L160, `fn_removeRow()` L165, `fn_rownum()` L172, `fn_choice()` L179

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxDeptList) (/find/ajaxDeptList.do) | 호출 | incOpenTy, _lowerDeptAt, deptId, deptCd, deptNm, deptBgnde, upperDeptId, upperDeptCd, upperDeptNm, dprlrUserId, dprlrUserCd, dprlrUserNm | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| IncDeptTree (/find/incDeptTree.do) | 포함 | incFindTy | 서버 include(c:import) | React: <IncDeptTree /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener. | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020201_04-001 | FN | '표 #1' 목록에 번호, 부서, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020201_04-002 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-1 |
| REQ-FN-COM_020201_04-003 | FN | [초기화] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-COM_020201_04-004 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-COM_020201_04-005 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-COM_020201_04-006 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-COM_020201_04-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_020201_04-008 | DT | 화면에서 사용하는 서버 요청 3건(/find/dept/list.do, /find/incDeptTree.do, /find/ajaxDeptList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020201_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [선택, 초기화, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [COM_020201_05] 권한그룹관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020201_05 / 권한그룹관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cocm/find/FindUserPopup.jsp (684 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /find/incDeptTree.do, /goPagination.do |
| 진입 경로 | FindController.userList → /find/user/list.do |
| 호출 파라미터 | incOpenTy, selectedDeptId, findSttusCdId, userId, userCd, userNm, userBgnde, deptId, deptCd, deptNm, deptBgnde, clsfNm, rspNm, sanctnUserSeCdId |
| 화면 목적 | 시스템 관리자가 권한그룹관리 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cocm/find/FindUserPopup.jsp:L21-L52 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cocm/find/FindUserPopup.jsp:L60-L120 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | 행 클릭: fn_removeSpan(this); | cocm/find/FindUserPopup.jsp:L128-L160 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼), 페이징 | 행 클릭: fn_sanctnRemoveRow(this); | cocm/find/FindUserPopup.jsp:L172-L244 |
| 포함 영역 | /find/incDeptTree.do | 업무 공통 조각 화면(incDeptTree) | cocm/find/FindUserPopup.jsp:L15 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cocm/find/FindUserPopup.jsp:L121 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cocm/find/FindUserPopup.jsp:L48-L316 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 이름 | - | ${findVO.srchTy} | 고정 옵션 | 검색 조건 · L39 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${findVO.srchWrd} | - | 검색 조건 · L45 |
| 3 | 선택(체크박스) | userId | 출력(그리드) | - | - | - | ${userList[].userId} | - | 목록 표 #1 L60 |
| 4 | 이름 | userId | 출력(그리드) | - | - | - | ${userList[].userId} | - | 목록 표 #1 L60 |
| 5 | 사번 | userCd | 출력(그리드) | - | - | - | ${userList[].userCd} | - | 목록 표 #1 L60 |
| 6 | 직급 | clsfNm | 출력(그리드) | - | - | - | ${userList[].clsfNm} | - | 목록 표 #1 L60 |
| 7 | 직책 | rspNm | 출력(그리드) | - | - | - | ${userList[].rspNm} | - | 목록 표 #1 L60 |
| 8 | 부서 | deptNm | 출력(그리드) | - | - | - | ${userList[].deptNm} | - | 목록 표 #1 L60 |
| 9 | 선택된 리스트 | userId | 출력(그리드) | - | - | - | ${selectedList[].userId} | - | 목록 표 #2 L128 |
| 10 | 결재구분 | userId | 출력(그리드) | - | - | - | ${selectedList[].userId} | - | 목록 표 #3 L172 |
| 11 | 이름 | userNm | 출력(그리드) | - | - | - | ${selectedList[].userNm} | - | 목록 표 #3 L172 |
| 12 | 사번 | userCd | 출력(그리드) | - | - | - | ${selectedList[].userCd} | - | 목록 표 #3 L172 |
| 13 | 부서 | deptNm | 출력(그리드) | - | - | - | ${selectedList[].deptNm} | - | 목록 표 #3 L172 |
| 14 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L172 |
| 15 | incOpenTy | incOpenTy | hidden | - | - | - | ${findVO.incOpenTy} | - | 화면 간 전달 값 · L10 |
| 16 | selectedDeptId | selectedDeptId | hidden | - | - | - | ${findVO.selectedDeptId} | - | 화면 간 전달 값 · L11 |
| 17 | findSttusCdId | findSttusCdId | hidden | - | - | - | ${findVO.findSttusCdId} | - | 화면 간 전달 값 · L29 |
| 18 | userId | userId | hidden | - | - | - | ${findVO.userId} | - | 화면 간 전달 값 · L101 |
| 19 | userCd | userCd | hidden | - | - | - | ${findVO.userCd} | - | 화면 간 전달 값 · L102 |
| 20 | userNm | userNm | hidden | - | - | - | ${findVO.userNm} | - | 화면 간 전달 값 · L103 |
| 21 | userBgnde | userBgnde | hidden | - | - | - | ${findVO.userBgnde} | - | 화면 간 전달 값 · L104 |
| 22 | deptId | deptId | hidden | - | - | - | ${findVO.deptId} | - | 화면 간 전달 값 · L105 |
| 23 | deptCd | deptCd | hidden | - | - | - | ${findVO.deptCd} | - | 화면 간 전달 값 · L106 |
| 24 | deptNm | deptNm | hidden | - | - | - | ${findVO.deptNm} | - | 화면 간 전달 값 · L107 |
| 25 | deptBgnde | deptBgnde | hidden | - | - | - | ${findVO.deptBgnde} | - | 화면 간 전달 값 · L108 |
| 26 | clsfNm | clsfNm | hidden | - | - | - | ${findVO.clsfNm} | - | 화면 간 전달 값 · L109 |
| 27 | rspNm | rspNm | hidden | - | - | - | ${findVO.rspNm} | - | 화면 간 전달 값 · L110 |
| 28 | sanctnUserSeCdId | sanctnUserSeCdId | hidden | - | - | - | ${findVO.sanctnUserSeCdId} | - | 화면 간 전달 값 · L205 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 처리(ajaxUserList) | Ajax form submit(동기, JSON) | /find/ajaxUserList.do / fn_selected | 부모창 콜백 후 닫기 | cocm/find/FindUserPopup.jsp:L48, cocm/find/FindUserPopup.jsp:L329 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cocm/find/FindUserPopup.jsp:L55, cocm/find/FindUserPopup.jsp:L548 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeSpan() | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L293, cocm/find/FindUserPopup.jsp:L520 |
| 4 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_sanctnRemoveRow() | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L316, cocm/find/FindUserPopup.jsp:L534 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L60 |
| 6 | 목록 행(표 #2) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_removeSpan(this); | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L128 |
| 7 | 목록 행(표 #3) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_sanctnRemoveRow(this); | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L172 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${findVO.incOpenTy == 'L'}"> | 조건부 표시 — findVO.incOpenTy == 'L' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L4 |
| JSTL <c:if> | <c:if test="${findVO.incOpenTy != 'S'}"> | 조건부 표시 — findVO.incOpenTy != 'S' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:if> | <c:if test="${findVO.incOpenTy == 'M'}"> | 조건부 표시 — findVO.incOpenTy == 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L65 |
| JSTL <c:if> | <c:if test="${!empty r.userId}"> | 데이터 존재 여부에 따른 표시 — !empty r.userId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L139 |
| JSTL <c:if> | <c:if test="${s.index == 0}"> | 조건부 표시 — s.index == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L191 |
| JSTL <c:if> | <c:if test="${s.index != 0}"> | 조건부 표시 — s.index != 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L217 |
| JSTL <c:choose>/<c:when> | <c:when test="${findVO.incOpenTy == 'L'}"> | 조건부 표시 — findVO.incOpenTy == 'L' | 삼항 연산자/switch 렌더링 | L28 |
| JSTL <c:forEach> | <c:forEach items="${userList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L90 |
| JSTL <c:forEach> | <c:forEach items="${selectedList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L138 |
| <spring:message> | 다국어 메시지 키 23건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="findVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L9 |
| <form:hidden> | hidden 필드 14건 (incOpenTy, selectedDeptId, findSttusCdId, userId, userCd, userNm, userBgnde, deptId, deptCd, deptNm, deptBgnde, clsfNm 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="findSttusCdId" queryKey="selectCodeList" paramVal="COM_003"> | 공통코드 COM_003(사용자 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_003" /> + /api/codes/COM_003 | L33 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sanctnUserSeCdId" queryKey="selectCodeList" paramVal="COM_008"> | 공통코드 COM_008(결재자 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_008" /> + /api/codes/COM_008 | L230 |
| <c:import> | <c:import url="/find/incDeptTree.do"> | 서버 측 부분화면 포함(업무 공통 조각 화면(incDeptTree)) | <IncDeptTree /> | L15 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L121 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L341 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L121 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L574 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L641 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L647 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L384 |

화면 스크립트 함수: `fn_selected()` L329, `fn_userSearch()` L355, `fn_selectedCheck()` L360, `fn_setData()` L378, `fn_selectedAll()` L410, `fn_selectedInfo()` L419, `fn_checkbox()` L490, `fn_checkRow()` L507, `fn_removeSpan()` L520, `fn_mapCheck()` L526, `fn_sanctnRemoveRow()` L534, `fn_choice()` L548

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxUserList) (/find/ajaxUserList.do) | 호출 | incOpenTy, selectedDeptId, findSttusCdId, userId, userCd, userNm, userBgnde, deptId, deptCd, deptNm, deptBgnde, clsfNm, rspNm, sanctnUserSeCdId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| IncDeptTree (/find/incDeptTree.do) | 포함 | incFindTy | 서버 include(c:import) | React: <IncDeptTree /> |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener. | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020201_05-001 | FN | 검색 조건(검색구분, 검색어)으로 권한그룹관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_020201_05-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 이름, 사번, 직급, 직책, 부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020201_05-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_020201_05-004 | FN | '표 #3' 목록에 결재구분, 이름, 사번, 부서, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-COM_020201_05-005 | FN | [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxUserList) (/find/ajaxUserList.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020201_05-006 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-COM_020201_05-007 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-COM_020201_05-008 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-COM_020201_05-009 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-FN-COM_020201_05-010 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-6 |
| REQ-FN-COM_020201_05-011 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-7 |
| REQ-UI-COM_020201_05-012 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-COM_020201_05-013 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_020201_05-014 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_020201_05-015 | DT | 화면에서 사용하는 서버 요청 4건(/find/user/list.do, /find/incDeptTree.do, /goPagination.do, /find/ajaxUserList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020201_05-016 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_020201_05-017 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.6 [COM_020201_06] 권한그룹관리 조각

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020201_06 / 권한그룹관리 조각 |
| JSP 경로 | /WEB-INF/jsp/cocm/find/IncDeptTree.jsp (209 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | FindController.incDeptTree → /find/incDeptTree.do |
| 호출 파라미터 | findDeptId, incFindTy, findDeptTyCdId |
| 화면 목적 | 시스템 관리자가 권한그룹관리 업무의 조각(포함 화면) 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | findDeptTyCdId, 부서명, 부서명, 부서명, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cocm/find/IncDeptTree.jsp:L7-L208 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cocm/find/IncDeptTree.jsp:L29 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | findDeptTyCdId | findDeptTyCdId | 선택(콤보) | N | - | - | ${.findDeptTyCdId} | 공통코드 COM_002(사용자 유형) | 검색 조건 · L11 |
| 2 | 부서명 | findDeptNm | 텍스트 | N | - | - | ${.findDeptNm} | - | 검색 조건 · L20 |
| 3 | 부서명 | srchYy | 선택(콤보) | N | - | - | ${.srchYy} | - | 검색 조건 · L23 |
| 4 | 부서명 | srchMt | 선택(콤보) | N | - | - | ${.srchMt} | - | 검색 조건 · L26 |
| 5 | findDeptId | findDeptId | hidden | - | - | - | - | - | 화면 간 전달 값 · L4 |
| 6 | incFindTy | incFindTy | hidden | - | - | - | - | - | 화면 간 전달 값 · L5 |
| 7 | findDeptTyCdId | findDeptTyCdId | hidden | - | - | - | - | - | 화면 간 전달 값 · L19 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 처리(ajaxDeptList) | Ajax form submit(동기, JSON) | /find/ajaxDeptList.do / fn_ajaxTree | 응답(JSON) 처리 후 화면 갱신 | cocm/find/IncDeptTree.jsp:L29, cocm/find/IncDeptTree.jsp:L131 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${findVO.incDeptTy == 'A'}"> | 조건부 표시 — findVO.incDeptTy == 'A' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${findVO.incDeptTy != 'A'}"> | 조건부 표시 — findVO.incDeptTy != 'A' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L19 |
| JSTL <c:forEach> | <c:forEach items="${deptUpperList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L181 |
| <spring:message> | 다국어 메시지 키 4건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form> | <form> | HTML 폼 제출 | React Hook Form + API 호출(DTO) | L4 |
| <form:hidden> | hidden 필드 3건 (findDeptId, incFindTy, findDeptTyCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L4 |
| 커스텀 태그 <ct:comm> | <ct:comm id="findDeptTyCdId" queryKey="selectCodeList" paramVal="COM_002"> | 공통코드 COM_002(사용자 유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_002" /> + /api/codes/COM_002 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchYy" queryKey="deptYearList"> | 공통 조회(deptYearList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="deptYearList" /> + 참조 데이터 API | L23 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchMt" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L26 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L134 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L195 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L55 |

화면 스크립트 함수: `fn_deptSearch()` L41, `fn_treeAppend()` L47, `fn_treeEnd()` L75, `fn_openTree()` L91, `fn_selectedCall()` L106, `fn_ajaxTree()` L131, `getObject()` L156, `setDeptUpper()` L178

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxDeptList) (/find/ajaxDeptList.do) | 호출 | findDeptId, incFindTy, findDeptTyCdId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020201_06-001 | FN | 검색 조건(findDeptTyCdId, 부서명, 부서명, 부서명)으로 권한그룹관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_020201_06-002 | FN | [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxDeptList) (/find/ajaxDeptList.do). | 유지 | 상 | ④-1 |
| REQ-UI-COM_020201_06-003 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_020201_06-004 | DT | 화면에서 사용하는 서버 요청 2건(/find/incDeptTree.do, /find/ajaxDeptList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020201_06-005 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_020201_01 | /cosy/auth/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → AuthList | AuthController.list (GenericController) | 목록 조회 |
| 2 | COM_020201_01 | /cosy/auth/search.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → AuthList | AuthController.list (GenericController) | 목록 조회 |
| 3 | COM_020201_01 | /cosy/auth/regist.do | POST | form submit(POST) | srchTy, srchWrd | ModelAndView → AuthRegist | AuthController.regist (GenericController) | 등록 화면 |
| 4 | COM_020201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | COM_020201_01 | /cosy/auth/view.do | POST | form submit(POST) | srchTy, srchWrd | ModelAndView → AuthView | AuthController.view (GenericController) | 상세 조회 |
| 6 | COM_020201_02 | /cosy/auth/regist.do | POST | 화면 진입(GET/POST) | authId, authNm, authDc, useAt | ModelAndView → AuthRegist | AuthController.regist (GenericController) | 등록 화면 |
| 7 | COM_020201_02 | /cosy/auth/modify.do | POST | 화면 진입(GET/POST) | authId, authNm, authDc, useAt | ModelAndView → AuthRegist | AuthController.modify (GenericController) | 수정 화면 |
| 8 | COM_020201_02 | /cosy/auth/list.do | POST | form submit(POST) | authId, authNm, authDc, useAt | ModelAndView → AuthList | AuthController.list (GenericController) | 목록 조회 |
| 9 | COM_020201_02 | /cosy/auth/delete.do | POST | confirm 후 form submit(POST) | authId, authNm, authDc, useAt | 리다이렉트(PRG) | AuthController.delete | 삭제 처리 |
| 10 | COM_020201_02 | /cosy/auth/ajaxDuplChk.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | AuthController.ajaxDuplChk (GenericController) | 중복 확인 |
| 11 | COM_020201_03 | /cosy/auth/view.do | POST | 화면 진입(GET/POST) | authId, authNm, authDc, useAt | ModelAndView → AuthView | AuthController.view (GenericController) | 상세 조회 |
| 12 | COM_020201_03 | /cosy/auth/search.do | POST | 스크립트 처리 | - | ModelAndView → AuthList | AuthController.list (GenericController) | 목록 조회 |
| 13 | COM_020201_03 | /cosy/auth/regist.do | POST | form submit(POST) | authId, authNm, authDc, useAt | ModelAndView → AuthRegist | AuthController.regist (GenericController) | 등록 화면 |
| 14 | COM_020201_03 | /cosy/auth/modify.do | POST | form submit(POST) | authId, authNm, authDc, useAt | ModelAndView → AuthRegist | AuthController.modify (GenericController) | 수정 화면 |
| 15 | COM_020201_03 | /cosy/auth/delete.do | POST | confirm 후 form submit(POST) | authId, authNm, authDc, useAt | 리다이렉트(PRG) | AuthController.delete | 삭제 처리 |
| 16 | COM_020201_04 | /find/dept/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → FindDeptPopup | FindController.deptList | 부서 찾기 팝업 |
| 17 | COM_020201_04 | /find/incDeptTree.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FindController.incDeptTree | 처리(incDeptTree) |
| 18 | COM_020201_04 | /find/ajaxDeptList.do | POST | Ajax form submit(동기, JSON) | - | JSON {resultCd, message, ...} | FindController.ajaxDeptList | 비동기 처리(ajaxDeptList) |
| 19 | COM_020201_05 | /find/user/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → FindUserPopup | FindController.userList | 사용자 찾기 팝업 |
| 20 | COM_020201_05 | /find/incDeptTree.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FindController.incDeptTree | 처리(incDeptTree) |
| 21 | COM_020201_05 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 22 | COM_020201_05 | /find/ajaxUserList.do | POST | Ajax form submit(동기, JSON) | srchTy, srchWrd | JSON {resultCd, message, ...} | FindController.ajaxUserList | 비동기 처리(ajaxUserList) |
| 23 | COM_020201_06 | /find/incDeptTree.do | POST | 화면 진입(GET/POST) | findDeptTyCdId, findDeptNm, srchYy, srchMt | ModelAndView → IncDeptTree | FindController.incDeptTree | 처리(incDeptTree) |
| 24 | COM_020201_06 | /find/ajaxDeptList.do | POST | Ajax form submit(동기, JSON) | findDeptTyCdId, findDeptNm, srchYy, srchMt | JSON {resultCd, message, ...} | FindController.ajaxDeptList | 비동기 처리(ajaxDeptList) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_020201_01 | list | /api/cosy/auth | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [authId, authNm, authDc, userNm, useAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_020201_01 | /cosy/auth/regist.do | /api/cosy/auth/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020201_01 | /cosy/auth/view.do | /api/cosy/auth/{authId} | GET | path: authId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020201_02 | authVO | /api/cosy/auth/new | GET | - | { authVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| COM_020201_02 | /cosy/auth/list.do | /api/cosy/auth | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020201_02 | /cosy/auth/delete.do | /api/cosy/auth/{authId} | DELETE | path: authId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| COM_020201_02 | /cosy/auth/ajaxDuplChk.do | /api/cosy/auth/duplChk | POST | body: AuthVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_020201_03 | authVO | /api/cosy/auth/{id} | GET | path: id | { authVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_020201_03 | /cosy/auth/search.do | /api/cosy/auth | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020201_03 | /cosy/auth/regist.do | /api/cosy/auth/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020201_04 | selectedList | /api/find | GET | - | { items: [deptId], total } | - | 백엔드팀(미정) | 미개발 |
| COM_020201_04 | /find/ajaxDeptList.do | /api/find/deptList | POST | body: FindVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_020201_05 | userList | /api/find | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [userId, userId, userCd, clsfNm, rspNm, deptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_020201_05 | /find/ajaxUserList.do | /api/find/userList | POST | body: FindVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_020201_06 | /find/incDeptTree.do | /api/find/incDeptTree | GET | - | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_020201_06 | /find/ajaxDeptList.do | /api/find/deptList | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_003 | 사용자 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_003 | React Query, 세션 동안 유지 |
| COM_008 | 결재자 구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_008 | React Query, 세션 동안 유지 |
| COM_002 | 사용자 유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_002 | React Query, 세션 동안 유지 |
| deptYearList | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=deptYearList) | /api/ref/deptYearList | React Query, 화면 진입 시 조회 |
|  | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |

### 4.4 파일 업로드·다운로드

_해당 없음_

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

해당 없음 — 대상 JSP 6본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | COM_020201_01 | COM_020201_02 | COM_020201_03 | COM_020201_04 | COM_020201_05 | COM_020201_06 | 비고 |
|---|---|---|---|---|---|---|---|---|
| TB_COSY_AUTH | 권한 | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |  |
| TB_COSY_AUTH_DEPT | 권한부서 | C, R, D | C, R, D | C, R, D |  |  |  |  |
| TB_COSY_AUTH_DEPT_HIST | 부서권한 이력 | C, U | C, U | C, U |  |  |  |  |
| TB_COSY_AUTH_MENU | 권한메뉴 | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |  |
| TB_COSY_AUTH_MENU_RSC | 권한메뉴자원 | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |  |
| TB_COSY_AUTH_USER | 권한사용자 | C, R, D | C, R, D | C, R, D |  |  |  |  |
| TB_COSY_AUTH_USER_HIST | 권한사용자 이력 | C, U | C, U | C, U |  |  |  |  |
| TB_COSY_CODE | 공통 코드 |  |  |  | R | R | R |  |
| TB_COSY_MENU | 메뉴 | R | R | R |  |  |  |  |
| TB_COSY_MENU_RSC | 메뉴자원 | R | R | R |  |  |  |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 |  |  |  | R | R | R |  |
| TB_COSY_PSN_RSP | 직책 |  |  |  | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 |  |  |  | R | R | R |  |
| TB_COSY_RSC | 자원 | R | R | R |  |  |  |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_020201_01 | AuthController | AuthServiceImpl | AuthMapper | cosy/auth/AuthMapper.xml |
| COM_020201_01 | AuthController | AuthServiceImpl | AuthUserMapper | cosy/auth/AuthUserMapper.xml |
| COM_020201_01 | AuthController | AuthServiceImpl | AuthDeptMapper | cosy/auth/AuthDeptMapper.xml |
| COM_020201_01 | AuthController | AuthServiceImpl | AuthUserHistMapper | cosy/auth/AuthUserHistMapper.xml |
| COM_020201_01 | AuthController | AuthServiceImpl | AuthDeptHistMapper | cosy/auth/AuthDeptHistMapper.xml |
| COM_020201_01 | AuthController | AuthServiceImpl | AuthMenuMapper | cosy/auth/AuthMenuMapper.xml |
| COM_020201_01 | AuthController | AuthServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthMapper | cosy/auth/AuthMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthUserMapper | cosy/auth/AuthUserMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthDeptMapper | cosy/auth/AuthDeptMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthUserHistMapper | cosy/auth/AuthUserHistMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthDeptHistMapper | cosy/auth/AuthDeptHistMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthMenuMapper | cosy/auth/AuthMenuMapper.xml |
| COM_020201_02 | AuthController | AuthServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthMapper | cosy/auth/AuthMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthUserMapper | cosy/auth/AuthUserMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthDeptMapper | cosy/auth/AuthDeptMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthUserHistMapper | cosy/auth/AuthUserHistMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthDeptHistMapper | cosy/auth/AuthDeptHistMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthMenuMapper | cosy/auth/AuthMenuMapper.xml |
| COM_020201_03 | AuthController | AuthServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020201_04 | FindController | FindServiceImpl | FindMapper | cocm/find/FindMapper.xml |
| COM_020201_05 | FindController | FindServiceImpl | FindMapper | cocm/find/FindMapper.xml |
| COM_020201_06 | FindController | FindServiceImpl | FindMapper | cocm/find/FindMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/auth | GET | AuthController.list → AuthServiceImpl → AuthMapper | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [authId, authNm, authDc, userNm, useAt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/auth/new | GET | AuthController.regist → AuthServiceImpl → AuthMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/auth/{authId} | GET | AuthController.view → AuthServiceImpl → AuthMapper | path: authId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/auth/{authId} | DELETE | AuthController.delete → AuthServiceImpl → AuthMapper | path: authId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/auth/duplChk | POST | AuthController.ajaxDuplChk → AuthServiceImpl → AuthMapper | body: AuthVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/auth/{id} | GET | AuthController.view → AuthServiceImpl → AuthMapper | path: id | { authVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/find | GET | FindController.deptList → FindServiceImpl → FindMapper | - | { items: [deptId], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/find/deptList | POST | FindController.ajaxDeptList → FindServiceImpl → FindMapper | body: FindVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/find/userList | POST | FindController.ajaxUserList → FindServiceImpl → FindMapper | body: FindVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/find/incDeptTree | GET | FindController.incDeptTree → FindServiceImpl → FindMapper | - | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | COM_020201_02 | 조건부 표시: registFlag == 'insert' 일 때 [중복체크] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/auth/AuthRegist.jsp:L36 |
| BR-002 | COM_020201_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/auth/AuthRegist.jsp:L83 |
| BR-003 | COM_020201_04 | 조건부 표시: findVO.incOpenTy == 'M' 일 때 [선택] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cocm/find/FindDeptPopup.jsp:L21 |
| BR-004 | COM_020201_04 | 조건부 표시: findVO.incOpenTy == 'M' 일 때 [초기화] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cocm/find/FindDeptPopup.jsp:L22 |
| BR-005 | COM_020201_05 | 조건부 표시: findVO.incOpenTy != 'S' 일 때 [선택] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cocm/find/FindUserPopup.jsp:L55 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 권한코드(authId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/auth/AuthRegist.jsp:L25 |
| 권한(authNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/auth/AuthRegist.jsp:L43 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/auth/AuthRegist.jsp:L59 |
| 권한코드(authId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateAuthVO) | Zod 스키마 + 서버 @Valid | validator/cosy/auth/Auth.xml |
| 권한(authNm) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateAuthVO) | Zod 스키마 + 서버 @Valid | validator/cosy/auth/Auth.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateAuthVO) | Zod 스키마 + 서버 @Valid | validator/cosy/auth/Auth.xml |
| $("#authId").val().indexOf("ROLE_") != 0 | 스크립트 검증 | 권한코드는 ROLE_ 로 시작하여 작성해야됩니다. | JS | Zod refine / 서버 검증 | cosy/auth/AuthRegist.jsp:L306 |
| $("#authId").val().trim().length < 6 | 스크립트 검증 | 사용할수 없는코드입니다. | JS | Zod refine / 서버 검증 | cosy/auth/AuthRegist.jsp:L311 |
| dragLen > 0 && lastSeCdId != "COM_008_002" | 스크립트 검증 | 최종 결재권자는 결재만 선택 가능합니다. | JS | Zod refine / 서버 검증 | cocm/find/FindUserPopup.jsp:L573 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 권한코드는 ROLE_ 로 시작하여 작성해야됩니다. | alert() → Toast | cosy/auth/AuthRegist.jsp:L307 |
| MSG-002 | 알림 | 사용할수 없는코드입니다. | alert() → Toast | cosy/auth/AuthRegist.jsp:L312 |
| MSG-003 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cosy/auth/AuthRegist.jsp:L83 |
| MSG-004 | 알림 | 최종 결재권자는 결재만 선택 가능합니다. | alert() → Toast | cocm/find/FindUserPopup.jsp:L574 |
| MSG-005 | 서버 | 부서정보 (find.dept.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 사용자정보 (find.user.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 결재자정보 (find.sanctn.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 권한그룹관리 목록 (/cosy/auth/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020201_01 |
| 권한그룹관리 검색 (/cosy/auth/search.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020201_02 |
| 권한그룹관리 상세조회 (/cosy/auth/view.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_020201_03 |
| 권한그룹관리 등록화면 (/cosy/auth/regist.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC COM_020201_04 |
| 권한그룹관리 수정화면 (/cosy/auth/modify.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC COM_020201_05 |
| 권한그룹관리 등록 (/cosy/auth/insert.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020201_06 |
| 권한그룹관리 수정 (/cosy/auth/update.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020201_07 |
| 권한그룹관리 삭제 (/cosy/auth/delete.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_020201_08 |
| 권한그룹관리 중복체크 (/cosy/auth/ajaxDuplChk.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020201_09 |
| 사용자 팝업 (/find/user/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_000004_01 |
| 부서 팝업 (/find/dept/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_000004_02 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 99곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: authId, msgTy, userIdArr, userBgndeArr, deptIdArr, incOpenTy, _lowerDeptAt, deptId, deptCd, deptNm, deptBgnde, upperDeptId, upperDeptCd, upperDeptNm, dprlrUserId, dprlrUserCd, dprlrUserNm, selectedDeptId, findSttusCdId, userId 외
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
| COM_020201_01 | /cosy/auth/list.do, /cosy/auth/search.do | /cosy/auth | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_020201_02 | /cosy/auth/regist.do, /cosy/auth/modify.do | /cosy/auth/new , /cosy/auth/:authId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_020201_03 | /cosy/auth/view.do | /cosy/auth/:id | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_020201_04 | /find/dept/list.do | 모달(라우트 없음) | Modal | 시스템관리자(ROLE_ADMIN) |  |
| COM_020201_05 | /find/user/list.do | 모달(라우트 없음) | Modal | 시스템관리자(ROLE_ADMIN) |  |
| COM_020201_06 | /find/incDeptTree.do | 컴포넌트(라우트 없음) | - | 시스템관리자(ROLE_ADMIN) | 부모 화면에 포함 |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_020201_01, COM_020201_05, COM_020201_06 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_020201_01, COM_020201_02, COM_020201_03, COM_020201_04, COM_020201_05 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_020201_01, COM_020201_05 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_020201_01, COM_020201_02, COM_020201_03, COM_020201_04, COM_020201_05, COM_020201_06 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_020201_05, COM_020201_06 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | COM_020201_04, COM_020201_05 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_020201_02, COM_020201_03, COM_020201_05 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | COM_020201_02 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | COM_020201_05 |  |
| 업무 | <AuthList /> | cosy/auth/AuthList.jsp | COM_020201_01 | 목록 |
| 업무 | <AuthRegist /> | cosy/auth/AuthRegist.jsp | COM_020201_02 | 등록·수정 |
| 업무 | <AuthView /> | cosy/auth/AuthView.jsp | COM_020201_03 | 상세 |
| 업무 | <FindDeptPopup /> | cocm/find/FindDeptPopup.jsp | COM_020201_04 | 팝업 |
| 업무 | <FindUserPopup /> | cocm/find/FindUserPopup.jsp | COM_020201_05 | 팝업 |
| 업무 | <IncDeptTree /> | cocm/find/IncDeptTree.jsp | COM_020201_06 | 조각(include) |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_020201_01, COM_020201_02, COM_020201_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_020201_01, COM_020201_02, COM_020201_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_020201_04, COM_020201_05 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | COM_020201_04, COM_020201_05, COM_020201_06 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | COM_020201_02, COM_020201_03, COM_020201_05 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | COM_020201_02 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-005 | 전자결재(결재선·상신·결재 후처리 sanctnAfterCall) 연계 누락 | 상 | 중 | 결재 공통 모듈 선행 전환, 결재 상태별 시나리오 테스트 |  |
| RSK-006 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_020201_01, COM_020201_02, COM_020201_03, COM_020201_04, COM_020201_05, COM_020201_06 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_020201_01 | REQ-FN-COM_020201_01-001 — 검색 조건(검색구분, 검색어)으로 권한그룹관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_01 | REQ-FN-COM_020201_01-002 — '검색 결과 총 n 건' 목록에 권한코드, 권한, 권한설명, 대상, 사용여부 컬럼을 표시해야 한다 (정렬: 권한코드, 권한, 권한설명, 대상, 사용여부) · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_01 | REQ-FN-COM_020201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/auth/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_01 | REQ-FN-COM_020201_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/auth/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_01 | REQ-FN-COM_020201_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_01 | REQ-SC-COM_020201_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-001 — '표 #2' 목록에 부서명, 사용자ID, 사용자명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-002 — '표 #3' 목록에 부서ID, 부서명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-003 — 권한코드, 권한, 권한설명, 사용여부 항목을 입력·수정해야 한다 (필수: 권한코드, 권한, 사용여부). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-004 — [중복체크] 기능을 제공해야 한다 — 중복 확인 (/cosy/auth/ajaxDuplChk.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/auth/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-006 — [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/auth/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-008 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-009 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-FN-COM_020201_02-010 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-BR-COM_020201_02-013 — 필수 항목(권한코드, 권한, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_02 | REQ-SC-COM_020201_02-014 — 버튼유형(COM_020) 권한에 따라 [중복체크, 목록, 저장, 삭제, 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-001 — '표 #2' 목록에 부서명, 사용자ID, 사용자명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-002 — '표 #3' 목록에 부서ID, 부서명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-003 — 권한코드, 권한, 권한설명, 사용여부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/auth/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/auth/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/auth/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-FN-COM_020201_03-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/auth/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_03 | REQ-SC-COM_020201_03-010 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_04 | REQ-FN-COM_020201_04-001 — '표 #1' 목록에 번호, 부서, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_04 | REQ-FN-COM_020201_04-002 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_04 | REQ-FN-COM_020201_04-003 — [초기화] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_04 | REQ-FN-COM_020201_04-004 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_04 | REQ-FN-COM_020201_04-005 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_04 | REQ-SC-COM_020201_04-009 — 버튼유형(COM_020) 권한에 따라 [선택, 초기화, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-001 — 검색 조건(검색구분, 검색어)으로 권한그룹관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 이름, 사번, 직급, 직책, 부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-004 — '표 #3' 목록에 결재구분, 이름, 사번, 부서, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-005 — [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxUserList) (/find/ajaxUserList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-006 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-007 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-008 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-009 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-010 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-011 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-SC-COM_020201_05-016 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_05 | REQ-FN-COM_020201_05-017 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_06 | REQ-FN-COM_020201_06-001 — 검색 조건(findDeptTyCdId, 부서명, 부서명, 부서명)으로 권한그룹관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_06 | REQ-FN-COM_020201_06-002 — [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxDeptList) (/find/ajaxDeptList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020201_06 | REQ-SC-COM_020201_06-005 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
