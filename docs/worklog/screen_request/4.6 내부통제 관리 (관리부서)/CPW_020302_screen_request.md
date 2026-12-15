# JSP → React 전환 요구사항 정의서 — CPW_020302 심의점검항목 관리

> 근거: `blueit/docs/screen_analize.pdf` 4.6 내부통제 관리(관리부서) No.51 · 메뉴 ID CPW_020302 · 진입 URL `/cpad/chkiem/list.do`  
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
| 포함 범위 | CPW_020302 메뉴(내부통제 관리 > 광고선전물 심의 > 심의점검항목 관리) 화면 JSP 5본: CpadChkiemList, CpadChkiemMngRegist, CpadChkiemRegist, CpadChkiemSortRegist, CpadChkiemView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 준수여부 | 공통코드 CPW_046 — 정상, 비정상 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_020302_01 | 심의점검항목 관리 목록 | 내부통제 관리 > 광고선전물 심의 > 심의점검항목 관리 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemList.jsp | /cpad/chkiem/list.do, /cpad/chkiem/search.do | CpadChkiemController.list(), CpadChkiemController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_020302_02 | 심의점검항목 관리 등록/수정 | 내부통제 관리 > 광고선전물 심의 > 심의점검항목 관리 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemMngRegist.jsp | /cpad/chkiem/mngRegist.do | CpadChkiemController.mngRegist() | 등록·수정 | N | 유지 | 상 | 상 |  |
| CPW_020302_03 | 심의점검항목 관리 등록/수정 | 내부통제 관리 > 광고선전물 심의 > 심의점검항목 관리 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemRegist.jsp | /cpad/chkiem/regist.do, /cpad/chkiem/modify.do | CpadChkiemController.regist(), CpadChkiemController.modify() | 등록·수정 | N | 유지 | 상 | 중 |  |
| CPW_020302_04 | 심의점검항목 관리 등록/수정 | 내부통제 관리 > 광고선전물 심의 > 심의점검항목 관리 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemSortRegist.jsp | /cpad/chkiem/sortRegist.do | CpadChkiemController.sortRegist() | 등록·수정 | N | 유지 | 상 | 중 |  |
| CPW_020302_05 | 심의점검항목 관리 상세 | 내부통제 관리 > 광고선전물 심의 > 심의점검항목 관리 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemView.jsp | /cpad/chkiem/view.do | CpadChkiemController.view() | 상세 | N | 유지 | 상 | 하 |  |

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

## 3. 화면 상세 분석

### 3.1 [CPW_020302_01] 심의점검항목 관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020302_01 / 심의점검항목 관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemList.jsp (103 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpad/chkiem/list.do); CpadChkiemController.list → /cpad/chkiem/list.do; CpadChkiemController.list → /cpad/chkiem/search.do |
| 호출 파라미터 | chkiemId |
| 화면 목적 | 관리부서 담당자가 심의점검항목 관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 사용여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpad/chkiem/CpadChkiemList.jsp:L7-L31 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(5개 컬럼), 페이징 | 행 클릭: fn_view('${r.chkiemId}'); | cpad/chkiem/CpadChkiemList.jsp:L42-L73 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpad/chkiem/CpadChkiemList.jsp:L74 |
| 버튼 영역 | 검색, 구분관리, 점검항목 정렬, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/chkiem/CpadChkiemList.jsp:L26-L37 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사용여부 | srchUseAt | 선택(콤보) | N | 전체 | - | ${cpadChkiemVO.srchUseAt} | 고정 옵션 | 검색 조건 · L10 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 점검내용 | - | ${cpadChkiemVO.srchTy} | 고정 옵션 | 검색 조건 · L17 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpadChkiemVO.srchWrd} | - | 검색 조건 · L23 |
| 4 | 유형 | topChkiemCn | 출력(그리드) | - | - | - | ${list[].topChkiemCn} | - | 목록 표 #1 L42 |
| 5 | 규정항목 | sehighChkiemCn | 출력(그리드) | - | - | - | ${list[].sehighChkiemCn} | - | 목록 표 #1 L42 |
| 6 | 구분 | upperChkiemCn | 출력(그리드) | - | - | - | ${list[].upperChkiemCn} | - | 목록 표 #1 L42 |
| 7 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L42 |
| 8 | 사용여부 | useAtNm | 출력(그리드) | - | - | - | ${list[].useAtNm} | - | 목록 표 #1 L42 |
| 9 | chkiemId | chkiemId | hidden | - | - | - | ${cpadChkiemVO.chkiemId} | - | 화면 간 전달 값 · L5 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpad/chkiem/search.do / goAction | 페이지 새로고침(목록 재조회) | cpad/chkiem/CpadChkiemList.jsp:L26 |
| 2 | 구분관리 | click | 심의 점검항목 관리 관리화면 | 스크립트 처리(URL 참조) | /cpad/chkiem/mngRegist.do / fn_itemMng | 화면 내 처리 | cpad/chkiem/CpadChkiemList.jsp:L34, cpad/chkiem/CpadChkiemList.jsp:L88 |
| 3 | 점검항목 정렬 | click | 처리(sortRegist) | 스크립트 처리(URL 참조) | /cpad/chkiem/sortRegist.do / fn_sortMng | 화면 내 처리 | cpad/chkiem/CpadChkiemList.jsp:L35, cpad/chkiem/CpadChkiemList.jsp:L93 |
| 4 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpad/chkiem/regist.do / goAction | 페이지 이동(새로고침) | cpad/chkiem/CpadChkiemList.jsp:L36 |
| 5 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpad/chkiem/exceldown.do / goAction | 엑셀 파일 다운로드 | cpad/chkiem/CpadChkiemList.jsp:L37 |
| 6 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpad/chkiem/view.do / fn_view | 페이지 이동(새로고침) | cpad/chkiem/CpadChkiemList.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L63 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cpadChkiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L4 |
| <form:hidden> | hidden 필드 1건 (chkiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L5 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L74 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L26 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L74 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L90 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L80 |

화면 스크립트 함수: `fn_itemMng()` L88, `fn_sortMng()` L93, `fn_view()` L98

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadChkiemMngRegist (/cpad/chkiem/mngRegist.do) | 이동 | chkiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadChkiemSortRegist (/cpad/chkiem/sortRegist.do) | 이동 | chkiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadChkiemRegist (/cpad/chkiem/regist.do) | 이동 | chkiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpad/chkiem/exceldown.do) | 호출 | chkiemId | 파일 다운로드 | React: Blob 다운로드 |
| CpadChkiemView (/cpad/chkiem/view.do) | 이동 | chkiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020302_01-001 | FN | 검색 조건(사용여부, 검색구분, 검색어)으로 심의점검항목 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_020302_01-002 | FN | '검색 결과 총 n 건' 목록에 유형, 규정항목, 구분, 점검내용, 사용여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020302_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpad/chkiem/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020302_01-004 | FN | [구분관리] 기능을 제공해야 한다 — 심의 점검항목 관리 관리화면 (/cpad/chkiem/mngRegist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020302_01-005 | FN | [점검항목 정렬] 기능을 제공해야 한다 — 처리(sortRegist) (/cpad/chkiem/sortRegist.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020302_01-006 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpad/chkiem/regist.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_020302_01-007 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpad/chkiem/exceldown.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_020302_01-008 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-6 |
| REQ-UI-CPW_020302_01-009 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_020302_01-010 | DT | 화면에서 사용하는 서버 요청 8건(/cpad/chkiem/list.do, /cpad/chkiem/search.do, /cpad/chkiem/regist.do, /cpad/chkiem/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020302_01-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 구분관리, 점검항목 정렬, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020302_01-012 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPW_020302_02] 심의점검항목 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020302_02 / 심의점검항목 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemMngRegist.jsp (373 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpadChkiemController.mngRegist → /cpad/chkiem/mngRegist.do |
| 호출 파라미터 | editTy, chkiemId, chkiemLevel, upperChkiemId |
| 화면 목적 | 관리부서 담당자가 심의점검항목 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | srchChkiemLevel, 구분, 구분, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpad/chkiem/CpadChkiemMngRegist.jsp:L7-L30 |
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpad/chkiem/CpadChkiemMngRegist.jsp:L31-L81 |
| 버튼 영역 | 추가, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/chkiem/CpadChkiemMngRegist.jsp:L26-L27 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | srchChkiemLevel | srchChkiemLevel | 라디오 | N | - | - | ${cpadChkiemVO.srchChkiemLevel} | - | 검색 조건 · L10 |
| 2 | 구분 | srchSehighChkiemId | 선택(콤보) | N | - | - | ${cpadChkiemVO.srchSehighChkiemId} | - | 검색 조건 · L17 |
| 3 | 구분 | srchUpperChkiemId | 선택(콤보) | N | - | - | ${cpadChkiemVO.srchUpperChkiemId} | - | 검색 조건 · L21 |
| 4 | 구분명 | chkiemId | 출력(그리드) | - | - | - | ${list[].chkiemId} | - | 목록 표 #1 L31 |
| 5 | 정렬번호 | sortSn | 출력(그리드) | - | - | - | ${list[].sortSn} | - | 목록 표 #1 L31 |
| 6 | 사용여부 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L31 |
| 7 | 자체심의여부 | chkiemLevel | 출력(그리드) | - | - | - | ${list[].chkiemLevel} | - | 목록 표 #1 L31 |
| 8 | 삭제 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L31 |
| 9 | editTy | editTy | hidden | - | - | - | ${cpadChkiemVO.editTy} | - | 화면 간 전달 값 · L52 |
| 10 | chkiemId | chkiemId | hidden | - | - | - | ${cpadChkiemVO.chkiemId} | - | 화면 간 전달 값 · L53 |
| 11 | chkiemLevel | chkiemLevel | hidden | - | - | - | ${cpadChkiemVO.chkiemLevel} | - | 화면 간 전달 값 · L54 |
| 12 | upperChkiemId | upperChkiemId | hidden | - | - | - | ${cpadChkiemVO.upperChkiemId} | - | 화면 간 전달 값 · L55 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addRow() | 화면 내 처리 | cpad/chkiem/CpadChkiemMngRegist.jsp:L26, cpad/chkiem/CpadChkiemMngRegist.jsp:L269 |
| 2 | 저장 | click | 심의 점검항목 관리 관리처리, 목록 조회 | Ajax form submit(동기, JSON) | /cpad/chkiem/ajaxSaveList.do, /cpad/chkiem/list.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cpad/chkiem/CpadChkiemMngRegist.jsp:L27, cpad/chkiem/CpadChkiemMngRegist.jsp:L327 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.lowerCnt > 0}"> | 조건부 표시 — r.lowerCnt > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L60 |
| JSTL <c:if> | <c:if test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L61 |
| JSTL <c:if> | <c:if test="${r.useAt == 'N'}"> | 조건부 표시 — r.useAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L62 |
| JSTL <c:if> | <c:if test="${r.chkiemLevel eq 1}"> | 조건부 표시 — r.chkiemLevel eq 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L66 |
| JSTL <c:if> | <c:if test="${r.onslfDlbrtAt == 'Y'}"> | 조건부 표시 — r.onslfDlbrtAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L68 |
| JSTL <c:if> | <c:if test="${r.onslfDlbrtAt == 'N' or empty r.onslfDlbrtAt}"> | 데이터 존재 여부에 따른 표시 — r.onslfDlbrtAt == 'N' or empty r.onslfDlbrtAt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L69 |
| JSTL <c:if> | <c:if test="${r.lowerCnt < 1}"> | 조건부 표시 — r.lowerCnt < 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L74 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L49 |
| <spring:message> | 다국어 메시지 키 34건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpadChkiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 4건 (editTy, chkiemId, chkiemLevel, upperChkiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L52 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L369 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L179 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L339 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L275 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L369 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L116 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L201 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L58 |

화면 스크립트 함수: `fn_selectLevel()` L131, `fn_selectUpper()` L176, `fn_clearOption()` L196, `fn_onChangeDtlClCd()` L212, `fn_selectLevelList()` L233, `fn_addRow()` L269, `fn_delRow()` L314, `fn_save()` L327

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 심의 점검항목 관리 관리처리 (/cpad/chkiem/ajaxSaveList.do) | 호출 | editTy, chkiemId, chkiemLevel, upperChkiemId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CpadChkiemList (/cpad/chkiem/list.do) | 부모창 이동 | editTy, chkiemId, chkiemLevel, upperChkiemId | 부모창 form submit 후 닫기 | React: onClose 콜백에서 목록 재조회 |
| 비동기 처리(ajaxSelectLevelList) (/cpad/chkiem/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020302_02-001 | FN | 검색 조건(srchChkiemLevel, 구분, 구분)으로 심의점검항목 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_020302_02-002 | FN | '표 #1' 목록에 구분명, 정렬번호, 사용여부, 자체심의여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020302_02-003 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_020302_02-004 | FN | [저장] 기능을 제공해야 한다 — 심의 점검항목 관리 관리처리, 목록 조회 (/cpad/chkiem/ajaxSaveList.do, /cpad/chkiem/list.do). | 유지 | 상 | ④-2 |
| REQ-UI-CPW_020302_02-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_020302_02-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_020302_02-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_020302_02-008 | DT | 화면에서 사용하는 서버 요청 4건(/cpad/chkiem/mngRegist.do, /cpad/chkiem/ajaxSelectLevelList.do, /cpad/chkiem/ajaxSaveList.do, /cpad/chkiem/list.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020302_02-009 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPW_020302_03] 심의점검항목 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020302_03 / 심의점검항목 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemRegist.jsp (239 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpadChkiemController.regist → /cpad/chkiem/regist.do; CpadChkiemController.modify → /cpad/chkiem/modify.do |
| 호출 파라미터 | chkiemLevel, chkiemId |
| 화면 목적 | 관리부서 담당자가 심의점검항목 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpad/chkiem/CpadChkiemRegist.jsp:L22-L112 |
| 버튼 영역 | 추가, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/chkiem/CpadChkiemRegist.jsp:L67-L121 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L22 |
| 2 | 준수여부 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L22 |
| 3 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L22 |
| 4 | chkiemLevel | chkiemLevel | hidden | - | - | - | ${cpadChkiemVO.chkiemLevel} | - | 화면 간 전달 값 · L11 |
| 5 | chkiemId | chkiemId | hidden | - | - | - | ${cpadChkiemVO.chkiemId} | - | 화면 간 전달 값 · L14 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getAddRow() | 화면 내 처리 | cpad/chkiem/CpadChkiemRegist.jsp:L67 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpad/chkiem/list.do / goAction | 페이지 새로고침(목록 재조회) | cpad/chkiem/CpadChkiemRegist.jsp:L119 |
| 3 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpad/chkiem/insert.do, /cpad/chkiem/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpad/chkiem/CpadChkiemRegist.jsp:L120, cpad/chkiem/CpadChkiemRegist.jsp:L197 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpad/chkiem/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpad/chkiem/CpadChkiemRegist.jsp:L121 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpadChkiemVO.chkiemId}"> | 데이터 존재 여부에 따른 표시 — empty cpadChkiemVO.chkiemId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpadChkiemVO.topChkiemId}"> | 데이터 존재 여부에 따른 표시 — !empty cpadChkiemVO.topChkiemId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| JSTL <c:if> | <c:if test="${!empty cpadChkiemVO.sehighChkiemId}"> | 데이터 존재 여부에 따른 표시 — !empty cpadChkiemVO.sehighChkiemId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L19 |
| JSTL <c:if> | <c:if test="${fn:length(ilist) == 0}"> | 조건부 표시 — fn:length(ilist) == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L82 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L121 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="tmpTopChkiemId" value="X"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L16 |
| JSTL <c:set> | <c:set var="tmpSehighChkiemId" value="X"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L17 |
| JSTL <c:set> | <c:set var="tmpTopChkiemId" value="${ cpadChkiemVO.topChkiemId }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L18 |
| JSTL <c:set> | <c:set var="tmpSehighChkiemId" value="${ cpadChkiemVO.sehighChkiemId }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L19 |
| JSTL <c:choose>/<c:when> | <c:when test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 삼항 연산자/switch 렌더링 | L11 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L104 |
| <spring:message> | 다국어 메시지 키 32건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L30 |
| <form:form> | <form:form commandName="cpadChkiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 2건 (chkiemLevel, chkiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="topChkiemId" queryKey="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" paramVal="Y;1"> | 공통 조회(com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" /> + 참조 데이터 API | L32 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sehighChkiemId" queryKey="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" paramVal="Y;2;${tmpTopChkiemId};"> | 공통 조회(com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" /> + 참조 데이터 API | L36 |
| 커스텀 태그 <ct:comm> | <ct:comm id="upperChkiemId" queryKey="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" paramVal="Y;3;${tmpSehighChkiemId}"> | 공통 조회(com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" /> + 참조 데이터 API | L42 |
| 커스텀 태그 <ct:comm> | <ct:comm id="obsrtCdIdArr" queryKey="selectCodeList" paramVal="CPW_046"> | 공통코드 CPW_046(준수여부) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_046" /> + /api/codes/CPW_046 | L85 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpadChkiemVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpadChkiemVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L119 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L151 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L198 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L121 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L67 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L55 |

화면 스크립트 함수: `fn_onChangeDtlClCd()` L140, `fn_selectLevelList()` L149, `fn_clearOption()` L178, `fn_save()` L197

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadChkiemList (/cpad/chkiem/list.do) | 이동 | chkiemLevel, chkiemId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpad/chkiem/insert.do) | 처리 | chkiemLevel, chkiemId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpad/chkiem/update.do) | 처리 | chkiemLevel, chkiemId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpad/chkiem/delete.do) | 처리 | chkiemLevel, chkiemId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 처리(ajaxSelectLevelList) (/cpad/chkiem/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020302_03-001 | FN | '표 #1' 목록에 유형명, 준수여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020302_03-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_020302_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/chkiem/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020302_03-004 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpad/chkiem/insert.do, /cpad/chkiem/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020302_03-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpad/chkiem/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_020302_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_020302_03-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_020302_03-008 | DT | 화면에서 사용하는 서버 요청 7건(/cpad/chkiem/regist.do, /cpad/chkiem/modify.do, /cpad/chkiem/list.do, /cpad/chkiem/delete.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020302_03-009 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.4 [CPW_020302_04] 심의점검항목 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020302_04 / 심의점검항목 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemSortRegist.jsp (207 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpadChkiemController.sortRegist → /cpad/chkiem/sortRegist.do |
| 호출 파라미터 | chkiemId, chkiemLevel, upperChkiemId |
| 화면 목적 | 관리부서 담당자가 심의점검항목 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | srchSehighChkiemId, srchUpperChkiemId, srchChkiemId, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpad/chkiem/CpadChkiemSortRegist.jsp:L7-L25 |
| 목록 영역 — 표 #1 | 그리드(2개 컬럼) | - | cpad/chkiem/CpadChkiemSortRegist.jsp:L26-L40 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/chkiem/CpadChkiemSortRegist.jsp:L22 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | srchSehighChkiemId | srchSehighChkiemId | 선택(콤보) | N | - | - | ${cpadChkiemVO.srchSehighChkiemId} | - | 검색 조건 · L9 |
| 2 | srchUpperChkiemId | srchUpperChkiemId | 선택(콤보) | N | - | - | ${cpadChkiemVO.srchUpperChkiemId} | - | 검색 조건 · L13 |
| 3 | srchChkiemId | srchChkiemId | 선택(콤보) | N | - | - | ${cpadChkiemVO.srchChkiemId} | - | 검색 조건 · L17 |
| 4 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L26 |
| 5 | 정렬번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L26 |
| 6 | chkiemId | chkiemId | hidden | - | - | - | ${cpadChkiemVO.chkiemId} | - | 화면 간 전달 값 · L50 |
| 7 | chkiemLevel | chkiemLevel | hidden | - | - | - | ${cpadChkiemVO.chkiemLevel} | - | 화면 간 전달 값 · L51 |
| 8 | upperChkiemId | upperChkiemId | hidden | - | - | - | ${cpadChkiemVO.upperChkiemId} | - | 화면 간 전달 값 · L52 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 비동기 처리(ajaxSortSaveList), 목록 조회 | Ajax form submit(동기, JSON) | /cpad/chkiem/ajaxSortSaveList.do, /cpad/chkiem/list.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cpad/chkiem/CpadChkiemSortRegist.jsp:L22, cpad/chkiem/CpadChkiemSortRegist.jsp:L173 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 11건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpadChkiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (chkiemId, chkiemLevel, upperChkiemId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L50 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L203 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L110 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L179 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L203 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L60 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L132 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L54 |

화면 스크립트 함수: `fn_onChangeDtlClCd()` L64, `fn_selectUpper()` L107, `fn_clearOption()` L127, `fn_selectLevelList()` L148, `fn_save()` L173

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxSortSaveList) (/cpad/chkiem/ajaxSortSaveList.do) | 호출 | chkiemId, chkiemLevel, upperChkiemId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CpadChkiemList (/cpad/chkiem/list.do) | 부모창 이동 | chkiemId, chkiemLevel, upperChkiemId | 부모창 form submit 후 닫기 | React: onClose 콜백에서 목록 재조회 |
| 비동기 처리(ajaxSelectLevelList) (/cpad/chkiem/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020302_04-001 | FN | 검색 조건(srchSehighChkiemId, srchUpperChkiemId, srchChkiemId)으로 심의점검항목 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_020302_04-002 | FN | '표 #1' 목록에 점검내용, 정렬번호 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020302_04-003 | FN | [저장] 기능을 제공해야 한다 — 비동기 처리(ajaxSortSaveList), 목록 조회 (/cpad/chkiem/ajaxSortSaveList.do, /cpad/chkiem/list.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_020302_04-004 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_020302_04-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_020302_04-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_020302_04-007 | DT | 화면에서 사용하는 서버 요청 4건(/cpad/chkiem/sortRegist.do, /cpad/chkiem/ajaxSelectLevelList.do, /cpad/chkiem/ajaxSortSaveList.do, /cpad/chkiem/list.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020302_04-008 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPW_020302_05] 심의점검항목 관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020302_05 / 심의점검항목 관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cpad/chkiem/CpadChkiemView.jsp (94 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CpadChkiemController.view → /cpad/chkiem/view.do |
| 호출 파라미터 | chkiemId, lowerCnt |
| 화면 목적 | 관리부서 담당자가 심의점검항목 관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(2개 컬럼) | - | cpad/chkiem/CpadChkiemView.jsp:L10-L68 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/chkiem/CpadChkiemView.jsp:L75-L78 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형명 | typeNm | 출력(그리드) | - | - | - | ${ilist[].typeNm} | - | 목록 표 #1 L10 |
| 2 | 준수여부 | obsrtCdNm | 출력(그리드) | - | - | - | ${ilist[].obsrtCdNm} | - | 목록 표 #1 L10 |
| 3 | chkiemId | chkiemId | hidden | - | - | - | ${cpadChkiemVO.chkiemId} | - | 화면 간 전달 값 · L6 |
| 4 | lowerCnt | lowerCnt | hidden | - | - | - | ${cpadChkiemVO.lowerCnt} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpad/chkiem/search.do / goSrchList | 화면 내 처리 | cpad/chkiem/CpadChkiemView.jsp:L75 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpad/chkiem/regist.do / goAction | 페이지 이동(새로고침) | cpad/chkiem/CpadChkiemView.jsp:L76 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpad/chkiem/modify.do / goAction | 페이지 이동(새로고침) | cpad/chkiem/CpadChkiemView.jsp:L77 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpad/chkiem/delete.do / fn_delete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpad/chkiem/CpadChkiemView.jsp:L78, cpad/chkiem/CpadChkiemView.jsp:L85 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${cpadChkiemVO.useAt == 'Y'}"> | 조건부 표시 — cpadChkiemVO.useAt == 'Y' | 삼항 연산자/switch 렌더링 | L41 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L61 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L18 |
| <form:form> | <form:form commandName="cpadChkiemVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (chkiemId, lowerCnt) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L76 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L88 |

화면 스크립트 함수: `fn_delete()` L85

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadChkiemList (/cpad/chkiem/search.do) | 이동 | chkiemId, lowerCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadChkiemRegist (/cpad/chkiem/regist.do) | 이동 | chkiemId, lowerCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadChkiemRegist (/cpad/chkiem/modify.do) | 이동 | chkiemId, lowerCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpad/chkiem/delete.do) | 처리 | chkiemId, lowerCnt | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020302_05-001 | FN | '표 #1' 목록에 유형명, 준수여부 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020302_05-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/chkiem/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020302_05-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpad/chkiem/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020302_05-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpad/chkiem/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020302_05-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpad/chkiem/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_020302_05-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_020302_05-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpad/chkiem/view.do, /cpad/chkiem/search.do, /cpad/chkiem/regist.do, /cpad/chkiem/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020302_05-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_020302_01 | /cpad/chkiem/list.do | POST | 화면 진입(GET/POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpadChkiemList | CpadChkiemController.list (GenericController) | 목록 조회 |
| 2 | CPW_020302_01 | /cpad/chkiem/search.do | POST | 화면 진입(GET/POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpadChkiemList | CpadChkiemController.list (GenericController) | 목록 조회 |
| 3 | CPW_020302_01 | /cpad/chkiem/regist.do | POST | form submit(POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpadChkiemRegist | CpadChkiemController.regist (GenericController) | 등록 화면 |
| 4 | CPW_020302_01 | /cpad/chkiem/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpadChkiemController.exceldown | 엑셀 다운로드 |
| 5 | CPW_020302_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPW_020302_01 | /cpad/chkiem/mngRegist.do | POST | 스크립트 처리(URL 참조) | srchUseAt, srchTy, srchWrd | ModelAndView → CpadChkiemMngRegist | CpadChkiemController.mngRegist | 심의 점검항목 관리 관리화면 |
| 7 | CPW_020302_01 | /cpad/chkiem/sortRegist.do | POST | 스크립트 처리(URL 참조) | srchUseAt, srchTy, srchWrd | ModelAndView → CpadChkiemSortRegist | CpadChkiemController.sortRegist | 처리(sortRegist) |
| 8 | CPW_020302_01 | /cpad/chkiem/view.do | POST | form submit(POST) | srchUseAt, srchTy, srchWrd | ModelAndView → CpadChkiemView | CpadChkiemController.view (GenericController) | 상세 조회 |
| 9 | CPW_020302_02 | /cpad/chkiem/mngRegist.do | POST | 화면 진입(GET/POST) | srchChkiemLevel, srchSehighChkiemId, srchUpperChkiemId | ModelAndView → CpadChkiemMngRegist | CpadChkiemController.mngRegist | 심의 점검항목 관리 관리화면 |
| 10 | CPW_020302_02 | /cpad/chkiem/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadChkiemController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 11 | CPW_020302_02 | /cpad/chkiem/ajaxSaveList.do | POST | Ajax form submit(동기, JSON) | srchChkiemLevel, srchSehighChkiemId, srchUpperChkiemId | JSON {resultCd, message, ...} | CpadChkiemController.ajaxSaveList | 심의 점검항목 관리 관리처리 |
| 12 | CPW_020302_02 | /cpad/chkiem/list.do | POST | 부모창 form submit | srchChkiemLevel, srchSehighChkiemId, srchUpperChkiemId | ModelAndView → CpadChkiemList | CpadChkiemController.list (GenericController) | 목록 조회 |
| 13 | CPW_020302_03 | /cpad/chkiem/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpadChkiemRegist | CpadChkiemController.regist (GenericController) | 등록 화면 |
| 14 | CPW_020302_03 | /cpad/chkiem/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpadChkiemRegist | CpadChkiemController.modify (GenericController) | 수정 화면 |
| 15 | CPW_020302_03 | /cpad/chkiem/list.do | POST | form submit(POST) | - | ModelAndView → CpadChkiemList | CpadChkiemController.list (GenericController) | 목록 조회 |
| 16 | CPW_020302_03 | /cpad/chkiem/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpadChkiemController.delete (GenericController) | 삭제 처리 |
| 17 | CPW_020302_03 | /cpad/chkiem/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadChkiemController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 18 | CPW_020302_03 | /cpad/chkiem/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpadChkiemController.insert (GenericController) | 등록 처리 |
| 19 | CPW_020302_03 | /cpad/chkiem/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpadChkiemController.update (GenericController) | 수정 처리 |
| 20 | CPW_020302_04 | /cpad/chkiem/sortRegist.do | POST | 화면 진입(GET/POST) | srchSehighChkiemId, srchUpperChkiemId, srchChkiemId | ModelAndView → CpadChkiemSortRegist | CpadChkiemController.sortRegist | 처리(sortRegist) |
| 21 | CPW_020302_04 | /cpad/chkiem/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadChkiemController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 22 | CPW_020302_04 | /cpad/chkiem/ajaxSortSaveList.do | POST | Ajax form submit(동기, JSON) | srchSehighChkiemId, srchUpperChkiemId, srchChkiemId | JSON {resultCd, message, ...} | CpadChkiemController.ajaxSortSaveList | 비동기 처리(ajaxSortSaveList) |
| 23 | CPW_020302_04 | /cpad/chkiem/list.do | POST | 부모창 form submit | srchSehighChkiemId, srchUpperChkiemId, srchChkiemId | ModelAndView → CpadChkiemList | CpadChkiemController.list (GenericController) | 목록 조회 |
| 24 | CPW_020302_05 | /cpad/chkiem/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpadChkiemView | CpadChkiemController.view (GenericController) | 상세 조회 |
| 25 | CPW_020302_05 | /cpad/chkiem/search.do | POST | 스크립트 처리 | - | ModelAndView → CpadChkiemList | CpadChkiemController.list (GenericController) | 목록 조회 |
| 26 | CPW_020302_05 | /cpad/chkiem/regist.do | POST | form submit(POST) | - | ModelAndView → CpadChkiemRegist | CpadChkiemController.regist (GenericController) | 등록 화면 |
| 27 | CPW_020302_05 | /cpad/chkiem/modify.do | POST | form submit(POST) | - | ModelAndView → CpadChkiemRegist | CpadChkiemController.modify (GenericController) | 수정 화면 |
| 28 | CPW_020302_05 | /cpad/chkiem/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpadChkiemController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_020302_01 | list | /api/cpad/chkiem | GET | ?srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [topChkiemCn, sehighChkiemCn, upperChkiemCn, useAtNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_020302_01 | /cpad/chkiem/regist.do | /api/cpad/chkiem/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_01 | /cpad/chkiem/exceldown.do | /api/cpad/chkiem/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_01 | /cpad/chkiem/mngRegist.do | /api/cpad/chkiem/mngRegist | POST | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_01 | /cpad/chkiem/sortRegist.do | /api/cpad/chkiem/sortRegist | POST | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_01 | /cpad/chkiem/view.do | /api/cpad/chkiem/{chkiemId} | GET | path: chkiemId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_02 | cpadChkiemVO | /api/cpad/chkiem/mngRegist | GET | - | { cpadChkiemVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_02 | /cpad/chkiem/ajaxSelectLevelList.do | /api/cpad/chkiem/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_02 | /cpad/chkiem/ajaxSaveList.do | /api/cpad/chkiem/saveList | POST | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_02 | /cpad/chkiem/list.do | /api/cpad/chkiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_03 | cpadChkiemVO | /api/cpad/chkiem/new | GET | - | { cpadChkiemVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_03 | /cpad/chkiem/list.do | /api/cpad/chkiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_03 | /cpad/chkiem/delete.do | /api/cpad/chkiem/{chkiemId} | DELETE | path: chkiemId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_03 | /cpad/chkiem/ajaxSelectLevelList.do | /api/cpad/chkiem/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_04 | cpadChkiemVO | /api/cpad/chkiem/sortRegist | GET | - | { cpadChkiemVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_04 | /cpad/chkiem/ajaxSelectLevelList.do | /api/cpad/chkiem/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_04 | /cpad/chkiem/ajaxSortSaveList.do | /api/cpad/chkiem/sortSaveList | POST | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_04 | /cpad/chkiem/list.do | /api/cpad/chkiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_05 | cpadChkiemVO | /api/cpad/chkiem/{chkiemId} | GET | path: chkiemId | { cpadChkiemVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_05 | /cpad/chkiem/search.do | /api/cpad/chkiem | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020302_05 | /cpad/chkiem/regist.do | /api/cpad/chkiem/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList / Y;1 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) | /api/ref/com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList / Y;2;${tmpTopChkiemId}; | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) | /api/ref/com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList / Y;3;${tmpSehighChkiemId} | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) | /api/ref/com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| CPW_046 | 준수여부 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_046 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_020302_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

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

| 테이블 | 설명 | CPW_020302_01 | CPW_020302_02 | CPW_020302_03 | CPW_020302_04 | CPW_020302_05 | 비고 |
|---|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R |  |
| TB_CPAD_CHKIEM | 심의 점검항목 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPAD_CHKIEM_TYPE | 심의 점검항목 유형 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_020302_01 | CpadChkiemController | CpadChkiemServiceImpl | CpadChkiemMapper | cpad/chkiem/CpadChkiemMapper.xml |
| CPW_020302_02 | CpadChkiemController | CpadChkiemServiceImpl | CpadChkiemMapper | cpad/chkiem/CpadChkiemMapper.xml |
| CPW_020302_03 | CpadChkiemController | CpadChkiemServiceImpl | CpadChkiemMapper | cpad/chkiem/CpadChkiemMapper.xml |
| CPW_020302_04 | CpadChkiemController | CpadChkiemServiceImpl | CpadChkiemMapper | cpad/chkiem/CpadChkiemMapper.xml |
| CPW_020302_05 | CpadChkiemController | CpadChkiemServiceImpl | CpadChkiemMapper | cpad/chkiem/CpadChkiemMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpad/chkiem | GET | CpadChkiemController.list → CpadChkiemServiceImpl → CpadChkiemMapper | ?srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [topChkiemCn, sehighChkiemCn, upperChkiemCn, useAtNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/new | GET | CpadChkiemController.regist → CpadChkiemServiceImpl → CpadChkiemMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/excel | GET | CpadChkiemController.exceldown → CpadChkiemServiceImpl → CpadChkiemMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/mngRegist | POST | CpadChkiemController.mngRegist → CpadChkiemServiceImpl → CpadChkiemMapper | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/sortRegist | POST | CpadChkiemController.sortRegist → CpadChkiemServiceImpl → CpadChkiemMapper | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/{chkiemId} | GET | CpadChkiemController.view → CpadChkiemServiceImpl → CpadChkiemMapper | path: chkiemId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/mngRegist | GET | CpadChkiemController.mngRegist → CpadChkiemServiceImpl → CpadChkiemMapper | - | { cpadChkiemVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/selectLevelList | GET | CpadChkiemController.ajaxSelectLevelList → CpadChkiemServiceImpl → CpadChkiemMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/saveList | POST | CpadChkiemController.ajaxSaveList → CpadChkiemServiceImpl → CpadChkiemMapper | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/{chkiemId} | DELETE | CpadChkiemController.delete → CpadChkiemServiceImpl → CpadChkiemMapper | path: chkiemId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/sortRegist | GET | CpadChkiemController.sortRegist → CpadChkiemServiceImpl → CpadChkiemMapper | - | { cpadChkiemVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/chkiem/sortSaveList | POST | CpadChkiemController.ajaxSortSaveList → CpadChkiemServiceImpl → CpadChkiemMapper | body: CpadChkiemVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_020302_03 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/chkiem/CpadChkiemRegist.jsp:L121 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| srchSehighChkiemId == null \|\| srchSehighChkiemId == "" | 스크립트 검증 | 유형을 선택하세요. | JS | Zod refine / 서버 검증 | cpad/chkiem/CpadChkiemMngRegist.jsp:L274 |
| srchUpperChkiemId == null \|\| srchUpperChkiemId == "" | 스크립트 검증 | 규정항목을 선택하세요. | JS | Zod refine / 서버 검증 | cpad/chkiem/CpadChkiemMngRegist.jsp:L285 |
| lowerCnt > 0 | 스크립트 검증 | 하위 정보를 먼저 삭제해 주세요. | JS | Zod refine / 서버 검증 | cpad/chkiem/CpadChkiemMngRegist.jsp:L315 |
| 레벨(chkiemLevel) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadChkiemVO) | Zod 스키마 + 서버 @Valid | validator/cpad/chkiem/CpadChkiem.xml |
| 구분(upperChkiemId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadChkiemVO) | Zod 스키마 + 서버 @Valid | validator/cpad/chkiem/CpadChkiem.xml |
| 점검내용(chkiemCn) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadChkiemVO) | Zod 스키마 + 서버 @Valid | validator/cpad/chkiem/CpadChkiem.xml |
| 비고(chkiemRm) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadChkiemVO) | Zod 스키마 + 서버 @Valid | validator/cpad/chkiem/CpadChkiem.xml |
| 정렬번호(sortSn) | 필수, integer | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadChkiemVO) | Zod 스키마 + 서버 @Valid | validator/cpad/chkiem/CpadChkiem.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadChkiemVO) | Zod 스키마 + 서버 @Valid | validator/cpad/chkiem/CpadChkiem.xml |
| typeNmArr.length == 0 && typeNmArr.get(0) == null | 스크립트 검증 | 점검유형을 추가하세요. | JS | Zod refine / 서버 검증 | cpad/chkiem/CpadChkiemRegist.jsp:L203 |
| chkiemIdArr.length == 0 && chkiemIdArr.get(0) == null | 스크립트 검증 | 저장할 점검항목이 없습니다. | JS | Zod refine / 서버 검증 | cpad/chkiem/CpadChkiemSortRegist.jsp:L178 |
| lowerCnt > 0 | 스크립트 검증 | 하위 정보를 먼저 삭제해 주세요. | JS | Zod refine / 서버 검증 | cpad/chkiem/CpadChkiemView.jsp:L87 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 유형을 선택하세요. | alert() → Toast | cpad/chkiem/CpadChkiemMngRegist.jsp:L275 |
| MSG-002 | 알림 | 규정항목을 선택하세요. | alert() → Toast | cpad/chkiem/CpadChkiemMngRegist.jsp:L286 |
| MSG-003 | 알림 | 하위 정보를 먼저 삭제해 주세요. | alert() → Toast | cpad/chkiem/CpadChkiemMngRegist.jsp:L316 |
| MSG-004 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpad/chkiem/CpadChkiemMngRegist.jsp:L335 |
| MSG-005 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpad/chkiem/CpadChkiemMngRegist.jsp:L358 |
| MSG-006 | 알림 | 점검유형을 추가하세요. | alert() → Toast | cpad/chkiem/CpadChkiemRegist.jsp:L204 |
| MSG-007 | 알림 | 유형명을 입력하세요. | alert() → Toast | cpad/chkiem/CpadChkiemRegist.jsp:L212 |
| MSG-008 | 알림 | 준수여부를 선택하세요. | alert() → Toast | cpad/chkiem/CpadChkiemRegist.jsp:L219 |
| MSG-009 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpad/chkiem/CpadChkiemRegist.jsp:L121 |
| MSG-010 | 알림 | 저장할 점검항목이 없습니다. | alert() → Toast | cpad/chkiem/CpadChkiemSortRegist.jsp:L179 |
| MSG-011 | 서버 | 유형 (cpw.ad.chkiem.tyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 규정항목 (cpw.ad.chkiem.regltnIemCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 구분 (cpw.ad.chkiem.upperChkiemId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 점검내용 (cpw.ad.chkiem.chkiemCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 정렬번호 (common.sortSn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 사용여부 (common.useAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 점검항목 (cpw.ad.chkiem.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 구분관리 (cpw.ca.chkiem.upperMng) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 심의 점검항목 관리 목록 (/cpad/chkiem/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020302_01 |
| 심의 점검항목 관리 검색 (/cpad/chkiem/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020302_02 |
| 심의 점검항목 관리 상세조회 (/cpad/chkiem/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_020302_03 |
| 심의 점검항목 관리 등록화면 (/cpad/chkiem/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_020302_04 |
| 심의 점검항목 관리 수정화면 (/cpad/chkiem/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_020302_05 |
| 심의 점검항목 관리 입력처리 (/cpad/chkiem/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020302_06 |
| 심의 점검항목 관리 수정처리 (/cpad/chkiem/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020302_07 |
| 심의 점검항목 관리 삭제처리 (/cpad/chkiem/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_020302_08 |
| 심의 점검항목 관리 엑셀다운 (/cpad/chkiem/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_020302_09 |
| 심의 점검항목 관리 관리화면 (/cpad/chkiem/mngRegist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_020302_10 |
| 심의 점검항목 관리 관리처리 (/cpad/chkiem/ajaxSaveList.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020302_11 |
| 심의 점검항목 관리 팝업 목록 (/cpad/chkiem/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020302_12 |
| 심의 점검항목 관리 팝업 검색 (/cpad/chkiem/popup/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020302_13 |
| 심의 점검항목 관리 ajax목록 (/cpad/chkiem/ajaxListAll.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020302_14 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 19곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: chkiemId, editTy, chkiemLevel, upperChkiemId, lowerCnt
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
| CPW_020302_01 | /cpad/chkiem/list.do, /cpad/chkiem/search.do | /cpad/chkiem | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020302_02 | /cpad/chkiem/mngRegist.do | /cpad/chkiem/new , /cpad/chkiem/:chkiemId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020302_03 | /cpad/chkiem/regist.do, /cpad/chkiem/modify.do | /cpad/chkiem/new , /cpad/chkiem/:chkiemId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020302_04 | /cpad/chkiem/sortRegist.do | /cpad/chkiem/new , /cpad/chkiem/:chkiemId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020302_05 | /cpad/chkiem/view.do | /cpad/chkiem/:chkiemId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_020302_01, CPW_020302_02, CPW_020302_04 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_020302_01, CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_020302_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_020302_01, CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_020302_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 |  |
| 업무 | <CpadChkiemList /> | cpad/chkiem/CpadChkiemList.jsp | CPW_020302_01 | 목록 |
| 업무 | <CpadChkiemMngRegist /> | cpad/chkiem/CpadChkiemMngRegist.jsp | CPW_020302_02 | 등록·수정 |
| 업무 | <CpadChkiemRegist /> | cpad/chkiem/CpadChkiemRegist.jsp | CPW_020302_03 | 등록·수정 |
| 업무 | <CpadChkiemSortRegist /> | cpad/chkiem/CpadChkiemSortRegist.jsp | CPW_020302_04 | 등록·수정 |
| 업무 | <CpadChkiemView /> | cpad/chkiem/CpadChkiemView.jsp | CPW_020302_05 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_020302_01, CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_020302_01, CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_020302_02, CPW_020302_03, CPW_020302_04 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_020302_01, CPW_020302_02, CPW_020302_03, CPW_020302_04, CPW_020302_05 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_020302_01 | REQ-FN-CPW_020302_01-001 — 검색 조건(사용여부, 검색구분, 검색어)으로 심의점검항목 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-002 — '검색 결과 총 n 건' 목록에 유형, 규정항목, 구분, 점검내용, 사용여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpad/chkiem/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-004 — [구분관리] 기능을 제공해야 한다 — 심의 점검항목 관리 관리화면 (/cpad/chkiem/mngRegist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-005 — [점검항목 정렬] 기능을 제공해야 한다 — 처리(sortRegist) (/cpad/chkiem/sortRegist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-006 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpad/chkiem/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-007 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpad/chkiem/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-008 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-SC-CPW_020302_01-011 — 버튼유형(COM_020) 권한에 따라 [검색, 구분관리, 점검항목 정렬, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_01 | REQ-FN-CPW_020302_01-012 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_02 | REQ-FN-CPW_020302_02-001 — 검색 조건(srchChkiemLevel, 구분, 구분)으로 심의점검항목 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_02 | REQ-FN-CPW_020302_02-002 — '표 #1' 목록에 구분명, 정렬번호, 사용여부, 자체심의여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_02 | REQ-FN-CPW_020302_02-003 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_02 | REQ-FN-CPW_020302_02-004 — [저장] 기능을 제공해야 한다 — 심의 점검항목 관리 관리처리, 목록 조회 (/cpad/chkiem/ajaxSaveList.do, /cpad/chkiem/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_02 | REQ-SC-CPW_020302_02-009 — 버튼유형(COM_020) 권한에 따라 [추가, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_03 | REQ-FN-CPW_020302_03-001 — '표 #1' 목록에 유형명, 준수여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_03 | REQ-FN-CPW_020302_03-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_03 | REQ-FN-CPW_020302_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/chkiem/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_03 | REQ-FN-CPW_020302_03-004 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpad/chkiem/insert.do, /cpad/chkiem/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_03 | REQ-FN-CPW_020302_03-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpad/chkiem/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_03 | REQ-SC-CPW_020302_03-009 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_04 | REQ-FN-CPW_020302_04-001 — 검색 조건(srchSehighChkiemId, srchUpperChkiemId, srchChkiemId)으로 심의점검항목 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_04 | REQ-FN-CPW_020302_04-002 — '표 #1' 목록에 점검내용, 정렬번호 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_04 | REQ-FN-CPW_020302_04-003 — [저장] 기능을 제공해야 한다 — 비동기 처리(ajaxSortSaveList), 목록 조회 (/cpad/chkiem/ajaxSortSaveList.do, /cpad/chkiem/l | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_04 | REQ-SC-CPW_020302_04-008 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_05 | REQ-FN-CPW_020302_05-001 — '표 #1' 목록에 유형명, 준수여부 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_05 | REQ-FN-CPW_020302_05-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/chkiem/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_05 | REQ-FN-CPW_020302_05-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpad/chkiem/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_05 | REQ-FN-CPW_020302_05-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpad/chkiem/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_05 | REQ-FN-CPW_020302_05-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpad/chkiem/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020302_05 | REQ-SC-CPW_020302_05-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
