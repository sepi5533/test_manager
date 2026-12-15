# JSP → React 전환 요구사항 정의서 — CPW_010208 대상부서 관리

> 근거: `blueit/docs/screen_analize.pdf` 4.5 내부통제 점검(관리부서) No.36 · 메뉴 ID CPW_010208 · 진입 URL `/cpca/targetdept/list.do`  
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
| 포함 범위 | CPW_010208 메뉴(내부통제 점검 > 내부통제 자율점검 > 대상부서 관리) 화면 JSP 4본: CpcaTargetDeptList, CpcaTargetDeptPopupList, CpcaTargetDeptRegist, CpcaTargetDeptView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 대상부서유형 | 공통코드 CPW_030 — 본사, FC사업부, FC지점, 독립창구, DM사업부, HB지점, TM지점, TM지점(대), GA사업단, 방카사업단, 고객센터, 감사/준법 |
| 부서 상태 | 공통코드 COM_001 — 사용, 폐쇄 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_010208_01 | 대상부서 관리 목록 | 내부통제 점검 > 내부통제 자율점검 > 대상부서 관리 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptList.jsp | /cpca/targetdept/list.do, /cpca/targetdept/search.do | CpcaTargetDeptController.list(), CpcaTargetDeptController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_010208_02 | 대상부서 관리 팝업 | 내부통제 점검 > 내부통제 자율점검 > 대상부서 관리 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptPopupList.jsp | /cpca/targetdept/popup/list.do, /cpca/targetdept/popup/search.do | CpcaTargetDeptController.popupList(), CpcaTargetDeptController.popupList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPW_010208_03 | 대상부서 관리 등록/수정 | 내부통제 점검 > 내부통제 자율점검 > 대상부서 관리 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptRegist.jsp | /cpca/targetdept/regist.do, /cpca/targetdept/save.do | CpcaTargetDeptController.regist(), CpcaTargetDeptController.save() | 등록·수정 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_010208_04 | 대상부서 관리 상세 | 내부통제 점검 > 내부통제 자율점검 > 대상부서 관리 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptView.jsp | /cpca/targetdept/view.do | CpcaTargetDeptController.view() | 상세 | N | 유지 | 상 | 하 |  |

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

## 3. 화면 상세 분석

### 3.1 [CPW_010208_01] 대상부서 관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010208_01 / 대상부서 관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptList.jsp (112 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpca/targetdept/list.do); CpcaTargetDeptController.list → /cpca/targetdept/list.do; CpcaTargetDeptController.list → /cpca/targetdept/search.do |
| 호출 파라미터 | targetDeptId |
| 화면 목적 | 관리부서 담당자가 대상부서 관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대상유형, 준법담당자 자동지정, 폐쇄여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpca/targetdept/CpcaTargetDeptList.jsp:L8-L49 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 페이징 | 행 클릭: fn_view('${r.targetDeptId}'); | cpca/targetdept/CpcaTargetDeptList.jsp:L60-L100 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/targetdept/CpcaTargetDeptList.jsp:L101 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/targetdept/CpcaTargetDeptList.jsp:L43-L53 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상유형 | srchTargetTyCdId | 선택(콤보) | N | 전체 | - | ${cpcaTargetDeptVO.srchTargetTyCdId} | 공통코드 CPW_030(대상부서유형) | 검색 조건 · L12 |
| 2 | 준법담당자 자동지정 | srchUserAtmcAppnAt | 선택(콤보) | N | 전체 | - | ${cpcaTargetDeptVO.srchUserAtmcAppnAt} | 고정 옵션 | 검색 조건 · L17 |
| 3 | 폐쇄여부 | srchDelAt | 선택(콤보) | N | 전체 | - | ${cpcaTargetDeptVO.srchDelAt} | 공통코드 COM_001(부서 상태) | 검색 조건 · L26 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 부서명 | - | ${cpcaTargetDeptVO.srchTy} | 고정 옵션 | 검색 조건 · L32 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaTargetDeptVO.srchWrd} | - | 검색 조건 · L39 |
| 6 | 부서ID | targetDeptId | 출력(그리드) | - | - | - | ${list[].targetDeptId} | - | 목록 표 #1 L60 · 정렬키 TARGET_DEPT_ID |
| 7 | 부서명 | targetDeptNm | 출력(그리드) | - | - | - | ${list[].targetDeptNm} | - | 목록 표 #1 L60 · 정렬키 TARGET_DEPT_NM |
| 8 | 상위부서명 | upperDeptNm | 출력(그리드) | - | - | - | ${list[].upperDeptNm} | - | 목록 표 #1 L60 · 정렬키 UPPER_DEPT_NM |
| 9 | 차상위부서명 | bestUpperDeptNm | 출력(그리드) | - | - | - | ${list[].bestUpperDeptNm} | - | 목록 표 #1 L60 · 정렬키 BEST_UPPER_DEPT_NM |
| 10 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${list[].targetTyCdNm} | - | 목록 표 #1 L60 · 정렬키 TARGET_TY_CD_NM |
| 11 | 준법담당자 자동지정 | userAtmcAppnAt | 출력(그리드) | - | - | - | ${list[].userAtmcAppnAt} | - | 목록 표 #1 L60 · 정렬키 USER_ATMC_APPN_AT |
| 12 | 폐쇄여부 | delAt | 출력(그리드) | - | - | - | ${list[].delAt} | - | 목록 표 #1 L60 · 정렬키 DEL_AT |
| 13 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L60 · 정렬키 UPD_DT |
| 14 | targetDeptId | targetDeptId | hidden | - | - | - | ${cpcaTargetDeptVO.targetDeptId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpca/targetdept/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/targetdept/CpcaTargetDeptList.jsp:L43 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/targetdept/regist.do / goAction | 페이지 이동(새로고침) | cpca/targetdept/CpcaTargetDeptList.jsp:L52 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpca/targetdept/exceldown.do / goAction | 엑셀 파일 다운로드 | cpca/targetdept/CpcaTargetDeptList.jsp:L53 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpca/targetdept/view.do / fn_view | 페이지 이동(새로고침) | cpca/targetdept/CpcaTargetDeptList.jsp:L60 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L87 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcaTargetDeptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (targetDeptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTargetTyCdId" queryKey="selectCodeList" paramVal="CPW_030"> | 공통코드 CPW_030(대상부서유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_030" /> + /api/codes/CPW_030 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchDelAt" queryKey="selectCodeList" paramVal="COM_001"> | 공통코드 COM_001(부서 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_001" /> + /api/codes/COM_001 | L26 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L101 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L43 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L101 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L76 |

화면 스크립트 함수: `fn_view()` L107

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaTargetDeptRegist (/cpca/targetdept/regist.do) | 이동 | targetDeptId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpca/targetdept/exceldown.do) | 호출 | targetDeptId | 파일 다운로드 | React: Blob 다운로드 |
| CpcaTargetDeptView (/cpca/targetdept/view.do) | 이동 | targetDeptId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010208_01-001 | FN | 검색 조건(대상유형, 준법담당자 자동지정, 폐쇄여부, 검색구분, 검색어)으로 대상부서 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010208_01-002 | FN | '검색 결과 총 n 건' 목록에 부서ID, 부서명, 상위부서명, 차상위부서명, 대상유형, 준법담당자 자동지정, 폐쇄여부, 등록일 컬럼을 표시해야 한다 (정렬: 부서ID, 부서명, 상위부서명, 차상위부서명, 대상유형, 준법담당자 자동지정, 폐쇄여부, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010208_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/targetdept/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010208_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/targetdept/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010208_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpca/targetdept/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010208_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPW_010208_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010208_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpca/targetdept/list.do, /cpca/targetdept/search.do, /cpca/targetdept/regist.do, /cpca/targetdept/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010208_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010208_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPW_010208_02] 대상부서 관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010208_02 / 대상부서 관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptPopupList.jsp (323 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcaTargetDeptController.popupList → /cpca/targetdept/popup/list.do; CpcaTargetDeptController.popupList → /cpca/targetdept/popup/search.do |
| 호출 파라미터 | targetDeptId, deptId, deptNm, targetTyCdNm |
| 화면 목적 | 관리부서 담당자가 대상부서 관리 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대상유형, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L9-L46 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(4개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L47-L105 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L111-L124 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L106 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L27-L158 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상유형 | srchTargetTyCdId | 선택(콤보) | N | 전체 | - | ${cpcaTargetDeptVO.srchTargetTyCdId} | 공통코드 CPW_030(대상부서유형) | 검색 조건 · L12 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 부서명 | - | ${cpcaTargetDeptVO.srchTy} | 고정 옵션 | 검색 조건 · L17 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaTargetDeptVO.srchWrd} | - | 검색 조건 · L22 |
| 4 | 선택(체크박스) | targetDeptId | 출력(그리드) | - | - | - | ${list[].targetDeptId} | - | 목록 표 #1 L47 |
| 5 | 대상유형 | targetTyCdNm | 출력(그리드) | - | - | - | ${list[].targetTyCdNm} | - | 목록 표 #1 L47 |
| 6 | 부서명 | targetDeptNm | 출력(그리드) | - | - | - | ${list[].targetDeptNm} | - | 목록 표 #1 L47 |
| 7 | 상위부서명 | upperDeptNm | 출력(그리드) | - | - | - | ${list[].upperDeptNm} | - | 목록 표 #1 L47 |
| 8 | 선택된 리스트 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L111 |
| 9 | targetDeptId | targetDeptId | hidden | - | - | - | ${cpcaTargetDeptVO.targetDeptId} | - | 화면 간 전달 값 · L7 |
| 10 | deptId | deptId | hidden | - | - | - | ${cpcaTargetDeptVO.deptId} | - | 화면 간 전달 값 · L87 |
| 11 | deptNm | deptNm | hidden | - | - | - | ${cpcaTargetDeptVO.deptNm} | - | 화면 간 전달 값 · L88 |
| 12 | targetTyCdNm | targetTyCdNm | hidden | - | - | - | ${cpcaTargetDeptVO.targetTyCdNm} | - | 화면 간 전달 값 · L89 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpca/targetdept/popup/ajaxList.do / fn_selected | 부모창 콜백 후 닫기 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L27, cpca/targetdept/CpcaTargetDeptPopupList.jsp:L172 |
| 2 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cpca/targetdept/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L32 |
| 3 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L42, cpca/targetdept/CpcaTargetDeptPopupList.jsp:L228 |
| 4 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L158, cpca/targetdept/CpcaTargetDeptPopupList.jsp:L269 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L47 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcaTargetDeptVO.viewType == 'M'}"> | 조건부 표시 — cpcaTargetDeptVO.viewType == 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:choose>/<c:when> | <c:when test="${cpcaTargetDeptVO.viewType == 'M'}"> | 조건부 표시 — cpcaTargetDeptVO.viewType == 'M' | 삼항 연산자/switch 렌더링 | L26 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L75 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcaTargetDeptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (targetDeptId, deptId, deptNm, targetTyCdNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTargetTyCdId" queryKey="selectCodeList" paramVal="CPW_030"> | 공통코드 CPW_030(대상부서유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_030" /> + /api/codes/CPW_030 | L12 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L106 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L32 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L174 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L106 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L221 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L305 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L193 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L64 |

화면 스크립트 함수: `fn_search()` L167, `fn_selected()` L172, `fn_setData()` L188, `fn_selectedCheck()` L209, `fn_view()` L219, `fn_choice()` L228, `fn_selectedInfo()` L246, `fn_removeRow()` L269, `fn_mapCheck()` L275, `fn_checkbox()` L283, `fn_checkRow()` L293, `fn_selectedReset()` L300

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 팝업 비동기 목록 조회 (/cpca/targetdept/popup/ajaxList.do) | 호출 | targetDeptId, deptId, deptNm, targetTyCdNm | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setTargetDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010208_02-001 | FN | 검색 조건(대상유형, 검색구분, 검색어)으로 대상부서 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010208_02-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 대상유형, 부서명, 상위부서명 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010208_02-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010208_02-004 | FN | [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpca/targetdept/popup/ajaxList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010208_02-005 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/targetdept/popup/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010208_02-006 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-3 |
| REQ-FN-CPW_010208_02-007 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CPW_010208_02-008 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-CPW_010208_02-009 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_010208_02-010 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010208_02-011 | DT | 화면에서 사용하는 서버 요청 4건(/cpca/targetdept/popup/list.do, /cpca/targetdept/popup/search.do, /goPagination.do, /cpca/targetdept/popup/ajaxList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010208_02-012 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPW_010208_03] 대상부서 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010208_03 / 대상부서 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptRegist.jsp (126 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpcaTargetDeptController.regist → /cpca/targetdept/regist.do; CpcaTargetDeptController.save → /cpca/targetdept/save.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 대상부서 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 대상유형, 대상부서, 준법담당자 자동지정, 직책, 비고 | 항목 5개 · 필수 3개 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L10-L53 |
| 버튼 영역 | 추가, 엑셀양식다운로드, 엑셀업로드, 목록, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L24-L58 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상유형 | targetTyCdId | 선택(콤보) | Y | - | - | ${cpcaTargetDeptVO.targetTyCdId} | 공통코드 CPW_030(대상부서유형) | 입력 · 표 #1 L10 |
| 2 | 대상부서 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L10 |
| 3 | 준법담당자 자동지정 | userAtmcAppnAt | 라디오 | Y | - | - | ${cpcaTargetDeptVO.userAtmcAppnAt} | - | 입력 · 표 #1 L10 |
| 4 | 직책 | rspIdArr | 선택(콤보) | N | - | - | ${cpcaTargetDeptVO.rspIdArr} | - | 입력 · 표 #1 L10 |
| 5 | 비고 | targetRm | 장문(textarea) | N | - | 최대 1000 byte | ${cpcaTargetDeptVO.targetRm} | - | 입력 · 표 #1 L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpca/targetdept/CpcaTargetDeptRegist.jsp:L24 |
| 2 | 엑셀양식다운로드 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpca/targetdept/temp/exceldown.do / goAction | 엑셀 파일 다운로드 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L25 |
| 3 | 엑셀업로드 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goDeptExcelUp() | 화면 내 처리 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L26 |
| 4 | 목록 | click | 목록 조회 | form submit(POST) | /cpca/targetdept/list.do / goAction | 페이지 새로고침(목록 재조회) | cpca/targetdept/CpcaTargetDeptRegist.jsp:L57 |
| 5 | 저장 | click | 부서 찾기 팝업, 저장 처리 | 팝업(window.open) | /find/dept/list.do, /cpca/targetdept/save.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpca/targetdept/CpcaTargetDeptRegist.jsp:L58, cpca/targetdept/CpcaTargetDeptRegist.jsp:L94 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cpcaTargetDeptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="targetTyCdId" queryKey="selectCodeList" paramVal="CPW_030"> | 공통코드 CPW_030(대상부서유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_030" /> + /api/codes/CPW_030 | L18 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rspIdArr" queryKey="com.tyli.cpms.cocm.com.CommonMapper.rspList"> | 공통 조회(com.tyli.cpms.cocm.com.CommonMapper.rspList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cocm.com.CommonMapper.rspList" /> + 참조 데이터 API | L45 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcaTargetDeptVO" staticJavascript="false" xhtml="true" cd | Commons Validator 클라이언트 검증 스크립트 생성(cpcaTargetDeptVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L25 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L95 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L103 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L24 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L65 |

화면 스크립트 함수: `fn_setFindDeptArr()` L77, `fn_changeUserAtmcAppnAt()` L85, `fn_save()` L94

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | form 값 | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 엑셀 다운로드 (/cpca/targetdept/temp/exceldown.do) | 호출 | form 값 | 파일 다운로드 | React: Blob 다운로드 |
| CpcaTargetDeptList (/cpca/targetdept/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010208_03-001 | FN | 대상유형, 대상부서, 준법담당자 자동지정, 직책, 비고 항목을 입력·수정해야 한다 (필수: 대상유형, 대상부서, 준법담당자 자동지정). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010208_03-002 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010208_03-003 | FN | [엑셀양식다운로드] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpca/targetdept/temp/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010208_03-004 | FN | [엑셀업로드] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-CPW_010208_03-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/targetdept/list.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010208_03-006 | FN | [저장] 기능을 제공해야 한다 — 부서 찾기 팝업, 저장 처리 (/find/dept/list.do, /cpca/targetdept/save.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_010208_03-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010208_03-008 | DT | 화면에서 사용하는 서버 요청 4건(/cpca/targetdept/regist.do, /cpca/targetdept/save.do, /cpca/targetdept/temp/exceldown.do, /cpca/targetdept/list.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010208_03-009 | BR | 필수 항목(대상유형, 준법담당자 자동지정) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010208_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 엑셀양식다운로드, 엑셀업로드, 목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010208_03-011 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.4 [CPW_010208_04] 대상부서 관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010208_04 / 대상부서 관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptView.jsp (50 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpcaTargetDeptController.view → /cpca/targetdept/view.do |
| 호출 파라미터 | targetDeptId, srchDelAt, srchTargetTyCdId |
| 화면 목적 | 관리부서 담당자가 대상부서 관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 대상유형, 부서명, 폐쇄여부, 준법담당자 자동지정, 직책, 비고 | 항목 6개 | cpca/targetdept/CpcaTargetDeptView.jsp:L11-L38 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/targetdept/CpcaTargetDeptView.jsp:L42-L46 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상유형 | targetTyCdNm | 표시(조회) | - | - | - | ${cpcaTargetDeptVO.targetTyCdNm} | - | 출력 · 표 #1 L11 |
| 2 | 부서명 | targetDeptNm | 표시(조회) | - | - | - | ${cpcaTargetDeptVO.targetDeptNm} | - | 출력 · 표 #1 L11 |
| 3 | 폐쇄여부 | delAt | 표시(조회) | - | - | - | ${cpcaTargetDeptVO.delAt} | - | 출력 · 표 #1 L11 |
| 4 | 준법담당자 자동지정 | userAtmcAppnAtNm | 표시(조회) | - | - | - | ${cpcaTargetDeptVO.userAtmcAppnAtNm} | - | 출력 · 표 #1 L11 |
| 5 | 직책 | rspNmStr | 표시(조회) | - | - | - | ${cpcaTargetDeptVO.rspNmStr} | - | 출력 · 표 #1 L11 |
| 6 | 비고 | targetRm | 장문(textarea) | - | - | 최대 1000 byte | ${cpcaTargetDeptVO.targetRm} | - | 출력 · 표 #1 L11 |
| 7 | targetDeptId | targetDeptId | hidden | - | - | - | ${cpcaTargetDeptVO.targetDeptId} | - | 화면 간 전달 값 · L6 |
| 8 | srchDelAt | srchDelAt | hidden | - | - | - | ${cpcaTargetDeptVO.srchDelAt} | - | 화면 간 전달 값 · L7 |
| 9 | srchTargetTyCdId | srchTargetTyCdId | hidden | - | - | - | ${cpcaTargetDeptVO.srchTargetTyCdId} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpca/targetdept/search.do / goSrchList | 화면 내 처리 | cpca/targetdept/CpcaTargetDeptView.jsp:L42 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/targetdept/regist.do / goAction | 페이지 이동(새로고침) | cpca/targetdept/CpcaTargetDeptView.jsp:L43 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpca/targetdept/modify.do / goAction | 페이지 이동(새로고침) | cpca/targetdept/CpcaTargetDeptView.jsp:L45 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpca/targetdept/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/targetdept/CpcaTargetDeptView.jsp:L46 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcaTargetDeptVO.delAt != 'Y'}"> | 조건부 표시 — cpcaTargetDeptVO.delAt != 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L44 |
| <spring:message> | 다국어 메시지 키 10건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpcaTargetDeptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (targetDeptId, srchDelAt, srchTargetTyCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L43 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L46 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaTargetDeptList (/cpca/targetdept/search.do) | 이동 | targetDeptId, srchDelAt, srchTargetTyCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaTargetDeptRegist (/cpca/targetdept/regist.do) | 이동 | targetDeptId, srchDelAt, srchTargetTyCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaTargetDeptModify (/cpca/targetdept/modify.do) | 이동 | targetDeptId, srchDelAt, srchTargetTyCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpca/targetdept/delete.do) | 처리 | targetDeptId, srchDelAt, srchTargetTyCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010208_04-001 | FN | 대상유형, 부서명, 폐쇄여부, 준법담당자 자동지정, 직책, 비고 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010208_04-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/targetdept/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010208_04-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/targetdept/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010208_04-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/targetdept/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010208_04-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/targetdept/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_010208_04-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010208_04-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpca/targetdept/view.do, /cpca/targetdept/search.do, /cpca/targetdept/regist.do, /cpca/targetdept/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010208_04-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_010208_01 | /cpca/targetdept/list.do | POST | 화면 진입(GET/POST) | srchTargetTyCdId, srchUserAtmcAppnAt, srchDelAt, srchTy, srchWrd | ModelAndView → CpcaTargetDeptList | CpcaTargetDeptController.list (GenericController) | 목록 조회 |
| 2 | CPW_010208_01 | /cpca/targetdept/search.do | POST | 화면 진입(GET/POST) | srchTargetTyCdId, srchUserAtmcAppnAt, srchDelAt, srchTy, srchWrd | ModelAndView → CpcaTargetDeptList | CpcaTargetDeptController.list (GenericController) | 목록 조회 |
| 3 | CPW_010208_01 | /cpca/targetdept/regist.do | POST | form submit(POST) | srchTargetTyCdId, srchUserAtmcAppnAt, srchDelAt, srchTy, srchWrd | ModelAndView → CpcaTargetDeptRegist | CpcaTargetDeptController.regist (GenericController) | 등록 화면 |
| 4 | CPW_010208_01 | /cpca/targetdept/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpcaTargetDeptController.exceldown | 엑셀 다운로드 |
| 5 | CPW_010208_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPW_010208_01 | /cpca/targetdept/view.do | POST | form submit(POST) | srchTargetTyCdId, srchUserAtmcAppnAt, srchDelAt, srchTy, srchWrd | ModelAndView → CpcaTargetDeptView | CpcaTargetDeptController.view (GenericController) | 상세 조회 |
| 7 | CPW_010208_02 | /cpca/targetdept/popup/list.do | POST | 화면 진입(GET/POST) | srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaTargetDeptPopupList | CpcaTargetDeptController.popupList | 팝업 목록 조회 |
| 8 | CPW_010208_02 | /cpca/targetdept/popup/search.do | POST | 화면 진입(GET/POST) | srchTargetTyCdId, srchTy, srchWrd | ModelAndView → CpcaTargetDeptPopupList | CpcaTargetDeptController.popupList | 팝업 목록 조회 |
| 9 | CPW_010208_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 10 | CPW_010208_02 | /cpca/targetdept/popup/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchTargetTyCdId, srchTy, srchWrd | JSON {resultCd, message, ...} | CpcaTargetDeptController.ajaxList | 팝업 비동기 목록 조회 |
| 11 | CPW_010208_03 | /cpca/targetdept/regist.do | POST | 화면 진입(GET/POST) | targetTyCdId, userAtmcAppnAt, rspIdArr, targetRm | ModelAndView → CpcaTargetDeptRegist | CpcaTargetDeptController.regist (GenericController) | 등록 화면 |
| 12 | CPW_010208_03 | /cpca/targetdept/save.do | POST | 화면 진입(GET/POST) | targetTyCdId, userAtmcAppnAt, rspIdArr, targetRm | ModelAndView → CpcaTargetDeptRegist | CpcaTargetDeptController.save | 저장 처리 |
| 13 | CPW_010208_03 | /cpca/targetdept/temp/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpcaTargetDeptController.tempEexceldown | 엑셀 다운로드 |
| 14 | CPW_010208_03 | /cpca/targetdept/list.do | POST | form submit(POST) | targetTyCdId, userAtmcAppnAt, rspIdArr, targetRm | ModelAndView → CpcaTargetDeptList | CpcaTargetDeptController.list (GenericController) | 목록 조회 |
| 15 | CPW_010208_04 | /cpca/targetdept/view.do | POST | 화면 진입(GET/POST) | targetTyCdNm, targetDeptNm, delAt, userAtmcAppnAtNm, rspNmStr, targetRm | ModelAndView → CpcaTargetDeptView | CpcaTargetDeptController.view (GenericController) | 상세 조회 |
| 16 | CPW_010208_04 | /cpca/targetdept/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcaTargetDeptList | CpcaTargetDeptController.list (GenericController) | 목록 조회 |
| 17 | CPW_010208_04 | /cpca/targetdept/regist.do | POST | form submit(POST) | targetTyCdNm, targetDeptNm, delAt, userAtmcAppnAtNm, rspNmStr, targetRm | ModelAndView → CpcaTargetDeptRegist | CpcaTargetDeptController.regist (GenericController) | 등록 화면 |
| 18 | CPW_010208_04 | /cpca/targetdept/modify.do | POST | form submit(POST) | targetTyCdNm, targetDeptNm, delAt, userAtmcAppnAtNm, rspNmStr, targetRm | ModelAndView → CpcaTargetDeptModify | CpcaTargetDeptController.modify | 수정 화면 |
| 19 | CPW_010208_04 | /cpca/targetdept/delete.do | POST | confirm 후 form submit(POST) | targetTyCdNm, targetDeptNm, delAt, userAtmcAppnAtNm, rspNmStr, targetRm | 리다이렉트(PRG) | CpcaTargetDeptController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_010208_01 | list | /api/cpca/targetdept | GET | ?srchTargetTyCdId&srchUserAtmcAppnAt&srchDelAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [targetDeptId, targetDeptNm, upperDeptNm, bestUpperDeptNm, targetTyCdNm, userAtmcAppnAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010208_01 | /cpca/targetdept/regist.do | /api/cpca/targetdept/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_01 | /cpca/targetdept/exceldown.do | /api/cpca/targetdept/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_01 | /cpca/targetdept/view.do | /api/cpca/targetdept/{targetDeptId} | GET | path: targetDeptId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_02 | list | /api/cpca/targetdept/popup | GET | ?srchTargetTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [targetDeptId, targetTyCdNm, targetDeptNm, upperDeptNm, targetTyCdNm, targetDeptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010208_03 | cpcaTargetDeptVO | /api/cpca/targetdept/new | GET | - | { cpcaTargetDeptVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_03 | /cpca/targetdept/temp/exceldown.do | /api/cpca/targetdept/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_03 | /cpca/targetdept/list.do | /api/cpca/targetdept | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_04 | cpcaTargetDeptVO | /api/cpca/targetdept/{targetDeptId} | GET | path: targetDeptId | { cpcaTargetDeptVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_04 | /cpca/targetdept/search.do | /api/cpca/targetdept | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010208_04 | /cpca/targetdept/regist.do | /api/cpca/targetdept/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_030 | 대상부서유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_030 | React Query, 세션 동안 유지 |
| COM_001 | 부서 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_001 | React Query, 세션 동안 유지 |
| com.tyli.cpms.cocm.com.CommonMapper.rspList | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cocm.com.CommonMapper.rspList) | /api/ref/com.tyli.cpms.cocm.com.CommonMapper.rspList | React Query, 화면 진입 시 조회 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_010208_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_010208_03 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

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

| 테이블 | 설명 | CPW_010208_01 | CPW_010208_02 | CPW_010208_03 | CPW_010208_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_CPCA_TARGET_DEPT | 준법 대상부서 | C, U | C, U | C, U | C, U |  |
| TB_CPCA_TARGET_DEPT_HIST | 준법 대상부서 이력 | C, U | C, U | C, U | C, U |  |
| TB_CPCA_TARGET_DEPT_RSHS | 준법 대상부서 직책 이력 | C, U, D | C, U, D | C, U, D | C, U, D |  |
| TB_CPCA_TARGET_DEPT_RSP | 준법 대상부서 직책 | C, D | C, D | C, D | C, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_010208_01 | CpcaTargetDeptController | CpcaTargetDeptServiceImpl | CpcaTargetDeptMapper | cpca/targetdept/CpcaTargetDeptMapper.xml |
| CPW_010208_02 | CpcaTargetDeptController | CpcaTargetDeptServiceImpl | CpcaTargetDeptMapper | cpca/targetdept/CpcaTargetDeptMapper.xml |
| CPW_010208_03 | CpcaTargetDeptController | CpcaTargetDeptServiceImpl | CpcaTargetDeptMapper | cpca/targetdept/CpcaTargetDeptMapper.xml |
| CPW_010208_04 | CpcaTargetDeptController | CpcaTargetDeptServiceImpl | CpcaTargetDeptMapper | cpca/targetdept/CpcaTargetDeptMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpca/targetdept | GET | CpcaTargetDeptController.list → CpcaTargetDeptServiceImpl → CpcaTargetDeptMapper | ?srchTargetTyCdId&srchUserAtmcAppnAt&srchDelAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [targetDeptId, targetDeptNm, upperDeptNm, bestUpperDeptNm, targetTyCdNm, userAtmcAppnAt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/targetdept/new | GET | CpcaTargetDeptController.regist → CpcaTargetDeptServiceImpl → CpcaTargetDeptMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/targetdept/excel | GET | CpcaTargetDeptController.exceldown → CpcaTargetDeptServiceImpl → CpcaTargetDeptMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/targetdept/{targetDeptId} | GET | CpcaTargetDeptController.view → CpcaTargetDeptServiceImpl → CpcaTargetDeptMapper | path: targetDeptId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/targetdept/popup | GET | CpcaTargetDeptController.popupList → CpcaTargetDeptServiceImpl → CpcaTargetDeptMapper | ?srchTargetTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [targetDeptId, targetTyCdNm, targetDeptNm, upperDeptNm, targetTyCdNm, targetDeptNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_010208_02 | 조건부 표시: cpcaTargetDeptVO.viewType == 'M' 일 때 [선택] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/targetdept/CpcaTargetDeptPopupList.jsp:L42 |
| BR-002 | CPW_010208_04 | 조건부 표시: cpcaTargetDeptVO.delAt != 'Y' 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/targetdept/CpcaTargetDeptView.jsp:L45 |
| BR-003 | CPW_010208_04 | 조건부 표시: cpcaTargetDeptVO.delAt != 'Y' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/targetdept/CpcaTargetDeptView.jsp:L46 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 대상유형(targetTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L17 |
| 준법담당자 자동지정(userAtmcAppnAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L34 |
| 대상유형(targetTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaTargetDeptVO) | Zod 스키마 + 서버 @Valid | validator/cpca/targetdept/CpcaTargetDept.xml |
| 준법담당자 자동지정(userAtmcAppnAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaTargetDeptVO) | Zod 스키마 + 서버 @Valid | validator/cpca/targetdept/CpcaTargetDept.xml |
| 비고(targetRm) | 최대 1000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcaTargetDeptVO) | Zod 스키마 + 서버 @Valid | validator/cpca/targetdept/CpcaTargetDept.xml |
| userAtmcAppnAt == "Y"){ var rspIdVal = $("#rspIdArr").val(); if(rspIdVal == null \|\| rspIdVal == "" | 스크립트 검증 | 직책을 선택하세요 | JS | Zod refine / 서버 검증 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L100 |
| deptIdArr.length == 0 && deptIdArr.get(0) == null | 스크립트 검증 | 대상부서를 지정하세요 | JS | Zod refine / 서버 검증 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L111 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 직책을 선택하세요 | alert() → Toast | cpca/targetdept/CpcaTargetDeptRegist.jsp:L103 |
| MSG-002 | 알림 | 대상부서를 지정하세요 | alert() → Toast | cpca/targetdept/CpcaTargetDeptRegist.jsp:L112 |
| MSG-003 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpca/targetdept/CpcaTargetDeptRegist.jsp:L117 |
| MSG-004 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpca/targetdept/CpcaTargetDeptView.jsp:L46 |
| MSG-005 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 대상부서를 지정하세요 (cpw.ca.targetDept.msg.noDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 부서ID (cpw.ca.targetDept.targetDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 부서명 (cpw.ca.targetDept.targetDeptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 상위부서명 (cpw.ca.targetDept.upperDeptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 차상위부서명 (cpw.ca.targetDept.bestUpperDeptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 대상유형 (cpw.ca.targetDept.targetTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 준법담당자 자동지정 (cpw.ca.targetDept.userAtmcAppnAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 폐쇄여부 (cpw.ca.targetDept.delAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 등록일 (common.rgsDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 준법 대상부서 (cpw.ca.targetDept.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 부서코드 (dept.deptCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 부서명 (dept.deptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 부서 업로드 템플릿 (dept.uploadTempInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 자율점검 대상부서 목록 (/cpca/targetdept/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010208_01 |
| 자율점검 대상부서 검색 (/cpca/targetdept/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010208_02 |
| 자율점검 대상부서 상세조회 (/cpca/targetdept/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010208_03 |
| 자율점검 대상부서 등록화면 (/cpca/targetdept/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_010208_04 |
| 자율점검 대상부서 수정화면 (/cpca/targetdept/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010208_05 |
| 자율점검 대상부서 저장처리 (/cpca/targetdept/save.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010208_06 |
| 자율점검 대상부서 수정처리 (/cpca/targetdept/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010208_07 |
| 자율점검 대상부서 삭제처리 (/cpca/targetdept/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_010208_08 |
| 자율점검 대상부서 엑셀다운 (/cpca/targetdept/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_010208_09 |
| 자율점검 대상부서 팝업 목록 (/cpca/targetdept/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010208_10 |
| 자율점검 대상부서 팝업 검색 (/cpca/targetdept/popup/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010208_11 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 26곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: targetDeptId, deptId, deptNm, targetTyCdNm, srchDelAt, srchTargetTyCdId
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
| CPW_010208_01 | /cpca/targetdept/list.do, /cpca/targetdept/search.do | /cpca/targetdept | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010208_02 | /cpca/targetdept/popup/list.do, /cpca/targetdept/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010208_03 | /cpca/targetdept/regist.do, /cpca/targetdept/save.do | /cpca/targetdept/new , /cpca/targetdept/:id/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010208_04 | /cpca/targetdept/view.do | /cpca/targetdept/:targetDeptId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_010208_01, CPW_010208_02 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_010208_01, CPW_010208_02 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_010208_01, CPW_010208_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_010208_01, CPW_010208_02, CPW_010208_03, CPW_010208_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_010208_01, CPW_010208_02, CPW_010208_03 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_010208_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_010208_03, CPW_010208_04 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPW_010208_03 |  |
| 업무 | <CpcaTargetDeptList /> | cpca/targetdept/CpcaTargetDeptList.jsp | CPW_010208_01 | 목록 |
| 업무 | <CpcaTargetDeptPopupList /> | cpca/targetdept/CpcaTargetDeptPopupList.jsp | CPW_010208_02 | 팝업 |
| 업무 | <CpcaTargetDeptRegist /> | cpca/targetdept/CpcaTargetDeptRegist.jsp | CPW_010208_03 | 등록·수정 |
| 업무 | <CpcaTargetDeptView /> | cpca/targetdept/CpcaTargetDeptView.jsp | CPW_010208_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_010208_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_010208_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_010208_02 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_010208_02 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPW_010208_03, CPW_010208_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPW_010208_03 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-005 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_010208_01, CPW_010208_02, CPW_010208_03, CPW_010208_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_010208_01 | REQ-FN-CPW_010208_01-001 — 검색 조건(대상유형, 준법담당자 자동지정, 폐쇄여부, 검색구분, 검색어)으로 대상부서 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-FN-CPW_010208_01-002 — '검색 결과 총 n 건' 목록에 부서ID, 부서명, 상위부서명, 차상위부서명, 대상유형, 준법담당자 자동지정, 폐쇄여부, 등록일 컬럼을 표시해야 한다 (정렬: 부서ID, 부서명,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-FN-CPW_010208_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/targetdept/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-FN-CPW_010208_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/targetdept/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-FN-CPW_010208_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpca/targetdept/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-FN-CPW_010208_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-SC-CPW_010208_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_01 | REQ-FN-CPW_010208_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-001 — 검색 조건(대상유형, 검색구분, 검색어)으로 대상부서 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 대상유형, 부서명, 상위부서명 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-004 — [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpca/targetdept/popup/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-005 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpca/targetdept/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-006 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-007 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-FN-CPW_010208_02-008 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_02 | REQ-SC-CPW_010208_02-012 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-001 — 대상유형, 대상부서, 준법담당자 자동지정, 직책, 비고 항목을 입력·수정해야 한다 (필수: 대상유형, 대상부서, 준법담당자 자동지정). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-002 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-003 — [엑셀양식다운로드] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpca/targetdept/temp/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-004 — [엑셀업로드] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/targetdept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-006 — [저장] 기능을 제공해야 한다 — 부서 찾기 팝업, 저장 처리 (/find/dept/list.do, /cpca/targetdept/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-BR-CPW_010208_03-009 — 필수 항목(대상유형, 준법담당자 자동지정) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-SC-CPW_010208_03-010 — 버튼유형(COM_020) 권한에 따라 [추가, 엑셀양식다운로드, 엑셀업로드, 목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_03 | REQ-FN-CPW_010208_03-011 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_04 | REQ-FN-CPW_010208_04-001 — 대상유형, 부서명, 폐쇄여부, 준법담당자 자동지정, 직책, 비고 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_04 | REQ-FN-CPW_010208_04-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/targetdept/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_04 | REQ-FN-CPW_010208_04-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/targetdept/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_04 | REQ-FN-CPW_010208_04-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/targetdept/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_04 | REQ-FN-CPW_010208_04-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpca/targetdept/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010208_04 | REQ-SC-CPW_010208_04-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
