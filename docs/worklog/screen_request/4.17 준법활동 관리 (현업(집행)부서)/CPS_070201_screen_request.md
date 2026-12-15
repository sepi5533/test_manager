# JSP → React 전환 요구사항 정의서 — CPS_070201 계약정보 등록

> 근거: `blueit/docs/screen_analize.pdf` 4.17 준법활동 관리(현업(집행)부서) No.166 · 메뉴 ID CPS_070201 · 진입 URL `/cpcn/ctrtrcept/list.do`  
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
| 포함 범위 | CPS_070201 메뉴(준법활동 관리 > 클린계약정보 관리 > 계약정보 등록) 화면 JSP 6본: CpcnCtrtRceptList, CpcnCtrtRceptRegist, CpcnCtrtRceptView, IncCpcnCtrtRceptBidEntRegist, IncCpcnCtrtRceptBidRegist, IncCpcnCtrtRceptView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 클린계약 등록 상태 | 공통코드 CPW_313 — 작성, 검토요청, 검토반려, 완료 |
| 입찰 방식 | 공통코드 CPW_310 — 일반경쟁입찰, 지명경쟁입찰, 수의계약 |
| 선정 방식 | 공통코드 CPW_311 — 종합평가, 최저가, 최고가 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_070201_01 | 계약정보 등록 목록 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 | /WEB-INF/jsp/cpcn/ctrtrcept/CpcnCtrtRceptList.jsp | /cpcn/ctrtrcept/list.do, /cpcn/ctrtrcept/search.do | CpcnCtrtRceptController.list(), CpcnCtrtRceptController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_070201_02 | 계약정보 등록 등록/수정 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 | /WEB-INF/jsp/cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp | /cpcn/ctrtrcept/regist.do, /cpcn/ctrtrcept/modify.do, /cpcn/ctrtrcept/insert.do | CpcnCtrtRceptController.regist(), CpcnCtrtRceptController.modify(), CpcnCtrtRceptController.insert() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPS_070201_03 | 계약정보 등록 상세 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 | /WEB-INF/jsp/cpcn/ctrtrcept/CpcnCtrtRceptView.jsp | /cpcn/ctrtrcept/view.do | CpcnCtrtRceptController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPS_070201_04 | 계약정보 등록 조각 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 | /WEB-INF/jsp/cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | CpcnCtrtRceptController.incCpcnCtrtRceptBidEntRegist() | 조각(include) | N | 유지 | 상 | 하 | 첨부파일 |
| CPS_070201_05 | 계약정보 등록 조각 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 | /WEB-INF/jsp/cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | CpcnCtrtRceptController.incCpcnCtrtRceptBidRegist() | 조각(include) | N | 유지 | 상 | 중 | 첨부파일 |
| CPS_070201_06 | 계약정보 등록 조각 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 | /WEB-INF/jsp/cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | CpcnCtrtRceptController.incCpcnCtrtRceptView() | 조각(include) | N | 유지 | 상 | 중 | 첨부파일 |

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
| /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | 11 | <FileUpload multiple /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPS_070201_01] 계약정보 등록 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070201_01 / 계약정보 등록 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrcept/CpcnCtrtRceptList.jsp (110 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcn/ctrtrcept/list.do); CpcnCtrtRceptController.list → /cpcn/ctrtrcept/list.do; CpcnCtrtRceptController.list → /cpcn/ctrtrcept/search.do |
| 호출 파라미터 | ctrtId |
| 화면 목적 | 현업(집행)부서 담당자가 계약정보 등록 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 접수상태, 결과상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L8-L39 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(9개 컬럼), 페이징 | 행 클릭: fn_view('${r.ctrtId}'); | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L50-L93 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L94 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L33-L45 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 접수상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcnCtrtRceptVO.srchSttusCdId} | 공통코드 CPW_313(클린계약 등록 상태) | 검색 조건 · L12 |
| 2 | 결과상태 | srchResultSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcnCtrtRceptVO.srchResultSttusCdId} | 공통코드 COM_030(코드) | 검색 조건 · L16 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 프로젝트 명 | - | ${cpcnCtrtRceptVO.srchTy} | 고정 옵션 | 검색 조건 · L22 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcnCtrtRceptVO.srchWrd} | - | 검색 조건 · L30 |
| 5 | 프로젝트 명 | ctrtJobNm | 출력(그리드) | - | - | - | ${list[].ctrtJobNm} | - | 목록 표 #1 L50 · 정렬키 CTRT_JOB_NM |
| 6 | 주관부서 | chrgDeptNm | 출력(그리드) | - | - | - | ${list[].chrgDeptNm} | - | 목록 표 #1 L50 · 정렬키 CHRG_DEPT_NM |
| 7 | 담당 사용자 | chrgUserNm | 출력(그리드) | - | - | - | ${list[].chrgUserNm} | - | 목록 표 #1 L50 · 정렬키 CHRG_USER_NM |
| 8 | 프로젝트 관련부서 | relateDeptCnt | 출력(그리드) | - | - | - | ${list[].relateDeptCnt} | - | 목록 표 #1 L50 · 정렬키 RELATE_DEPT_CNT |
| 9 | 입찰 지명 업체 | bidEntCnt | 출력(그리드) | - | - | - | ${list[].bidEntCnt} | - | 목록 표 #1 L50 · 정렬키 BID_ENT_CNT |
| 10 | 접수상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L50 · 정렬키 STTUS_CD_ID |
| 11 | 결과상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #1 L50 · 정렬키 RESULT_STTUS_CD_ID |
| 12 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L50 · 정렬키 UPD_USER_NM |
| 13 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L50 · 정렬키 UPD_DE |
| 14 | ctrtId | ctrtId | hidden | - | - | - | ${cpcnCtrtRceptVO.ctrtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcn/ctrtrcept/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L33 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcn/ctrtrcept/regist.do / goAction | 페이지 이동(새로고침) | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L43 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcn/ctrtrcept/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L45 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcn/ctrtrcept/view.do / fn_view | 페이지 이동(새로고침) | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L50 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${menuMngrAt eq 'Y'}"> | 조건부 표시 — menuMngrAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L79 |
| <spring:message> | 다국어 메시지 키 20건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcnCtrtRceptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (ctrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_313"> | 공통코드 CPW_313(클린계약 등록 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_313" /> + /api/codes/CPW_313 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultSttusCdId" queryKey="selectCodeList" paramVal="COM_030"> | 공통코드 COM_030() 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_030" /> + /api/codes/COM_030 | L16 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L94 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L33 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L94 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L67 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L101 |

화면 스크립트 함수: `fn_view()` L105

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcnCtrtRceptRegist (/cpcn/ctrtrcept/regist.do) | 이동 | ctrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpcn/ctrtrcept/exceldown.do) | 호출 | ctrtId | 파일 다운로드 | React: Blob 다운로드 |
| CpcnCtrtRceptView (/cpcn/ctrtrcept/view.do) | 이동 | ctrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070201_01-001 | FN | 검색 조건(접수상태, 결과상태, 검색구분, 검색어)으로 계약정보 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_070201_01-002 | FN | '검색 결과 총 n 건' 목록에 프로젝트 명, 주관부서, 담당 사용자, 프로젝트 관련부서, 입찰 지명 업체, 접수상태, 결과상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 프로젝트 명, 주관부서, 담당 사용자, 프로젝트 관련부서, 입찰 지명 업체, 접수상태, 결과상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrcept/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070201_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcn/ctrtrcept/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_070201_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcn/ctrtrcept/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_070201_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_070201_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_070201_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpcn/ctrtrcept/list.do, /cpcn/ctrtrcept/search.do, /cpcn/ctrtrcept/regist.do, /cpcn/ctrtrcept/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_070201_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070201_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_070201_02] 계약정보 등록 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070201_02 / 계약정보 등록 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp (753 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUploadArr.do, /file/fileUploadArr.do |
| 진입 경로 | CpcnCtrtRceptController.regist → /cpcn/ctrtrcept/regist.do; CpcnCtrtRceptController.modify → /cpcn/ctrtrcept/modify.do; CpcnCtrtRceptController.insert → /cpcn/ctrtrcept/insert.do |
| 호출 파라미터 | ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 계약정보 등록 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | 행 클릭: fn_docViewPopup('${r.docUrl}'); | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L15-L117 |
| 입력/표시 영역 — 표 #2 | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, indi ">공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) | 항목 16개 · 필수 8개 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L151-L308 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L123 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L301 |
| 버튼 영역 | 검색, 취소, 추가, 입찰 추가, 목록, 임시저장, 검토요청 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L29-L323 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 문서번호 | docId | 출력(그리드) | - | - | - | ${rlist[].docId} | - | 목록 표 #1 L15 |
| 2 | 문서제목 | docUrl | 출력(그리드) | - | - | - | ${rlist[].docUrl} | - | 목록 표 #1 L15 |
| 3 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L15 |
| 4 | 입찰 명 | ctrtNm_${br.bidId } | 텍스트 | Y | - | - | ${cpcnCtrtRceptVO.ctrtNm_${br.bidId }} | - | 입력 · 표 #2 L151 |
| 5 | 입찰 방법 | bidMthCdId_${br.bidId } | 선택(콤보) | Y | 전체 | - | ${cpcnCtrtRceptVO.bidMthCdId_${br.bidId }} | 공통코드 CPW_310(입찰 방식) | 입력 · 표 #2 L151 |
| 6 | 입찰 내용 | bidId | 표시(조회) | - | - | - | ${br.bidId} | - | 출력 · 표 #2 L151 |
| 7 | 입찰 내용 | bidCn | 표시(조회) | - | - | - | ${br.bidCn} | - | 출력 · 표 #2 L151 |
| 8 | 선정 방식 | propseEvl | 텍스트 | Y | - | - | ${cpcnCtrtRceptVO.propseEvl} | - | 입력 · 표 #2 L151 |
| 9 | 선정 방식 | pcEvl | 텍스트 | Y | - | - | ${cpcnCtrtRceptVO.pcEvl} | - | 입력 · 표 #2 L151 |
| 10 | 공고/제안기간 | pblancBgnde | 날짜 | Y | - | date | ${cpcnCtrtRceptVO.pblancBgnde} | - | 입력 · 표 #2 L151 |
| 11 | 공고/제안기간 | pblancEndde | 날짜 | Y | - | date | ${cpcnCtrtRceptVO.pblancEndde} | - | 입력 · 표 #2 L151 |
| 12 | indi ">공고 매체 | pblancMedia | 텍스트 | N | - | - | ${cpcnCtrtRceptVO.pblancMedia} | - | 입력 · 표 #2 L151 |
| 13 | 접수 마감일시 | rceptClosDe | 날짜 | Y | - | date | ${cpcnCtrtRceptVO.rceptClosDe} | - | 입력 · 표 #2 L151 |
| 14 | 접수 마감일시 | rceptClosHh_${br.bidId } | 선택(콤보) | Y | - | - | ${cpcnCtrtRceptVO.rceptClosHh_${br.bidId }} | - | 입력 · 표 #2 L151 |
| 15 | 접수 마감일시 | rceptClosMi_${br.bidId } | 선택(콤보) | Y | - | - | ${cpcnCtrtRceptVO.rceptClosMi_${br.bidId }} | - | 입력 · 표 #2 L151 |
| 16 | 입찰 지명 업체 | bidId | 표시(조회) | - | - | - | ${br.bidId} | - | 출력 · 표 #2 L151 |
| 17 | 입찰 지명 업체 | typeList | 표시(조회) | - | - | - | ${br.typeList} | - | 출력 · 표 #2 L151 |
| 18 | 입찰 지명 업체 | bidEntId | 표시(조회) | - | - | - | ${brlist.bidEntId} | - | 출력 · 표 #2 L151 |
| 19 | 업체 명 | entNm | 텍스트 | Y | - | - | ${cpcnCtrtRceptVO.entNm} | - | 입력 · 표 #2 L151 |
| 20 | 계약 담당자 | entChrg | 텍스트 | N | - | - | ${cpcnCtrtRceptVO.entChrg} | - | 입력 · 표 #2 L151 |
| 21 | 입찰 여부 | bidId | 표시(조회) | - | - | - | ${brlist.bidId} | - | 출력 · 표 #2 L151 |
| 22 | 입찰 여부 | bidEntId | 표시(조회) | - | - | - | ${brlist.bidEntId} | - | 출력 · 표 #2 L151 |
| 23 | 입찰 여부 | bidAt | 표시(조회) | - | - | - | ${brlist.bidAt} | - | 출력 · 표 #2 L151 |
| 24 | 접수일시 | rceptDe | 날짜 | N | - | date | ${cpcnCtrtRceptVO.rceptDe} | - | 입력 · 표 #2 L151 |
| 25 | 접수일시 | rceptHh_${brlist.bidId }_${brlist.bidEntId } | 선택(콤보) | N | - | - | ${cpcnCtrtRceptVO.rceptHh_${brlist.bidId }_${brlist.bidEntId }} | - | 입력 · 표 #2 L151 |
| 26 | 접수일시 | rceptMi_${brlist.bidId }_${brlist.bidEntId } | 선택(콤보) | N | - | - | ${cpcnCtrtRceptVO.rceptMi_${brlist.bidId }_${brlist.bidEntId }} | - | 입력 · 표 #2 L151 |
| 27 | 거절일시 | rejectDe | 날짜 | N | - | date | ${cpcnCtrtRceptVO.rejectDe} | - | 입력 · 표 #2 L151 |
| 28 | 거절일시 | rejectHh_${brlist.bidId }_${brlist.bidEntId } | 선택(콤보) | N | - | - | ${cpcnCtrtRceptVO.rejectHh_${brlist.bidId }_${brlist.bidEntId }} | - | 입력 · 표 #2 L151 |
| 29 | 거절일시 | rejectMi_${brlist.bidId }_${brlist.bidEntId } | 선택(콤보) | N | - | - | ${cpcnCtrtRceptVO.rejectMi_${brlist.bidId }_${brlist.bidEntId }} | - | 입력 · 표 #2 L151 |
| 30 | 접수 서류 | rceptPapers | 텍스트 | N | - | - | ${cpcnCtrtRceptVO.rceptPapers} | - | 입력 · 표 #2 L151 |
| 31 | 비고 | rm | 텍스트 | N | - | - | ${cpcnCtrtRceptVO.rm} | - | 입력 · 표 #2 L151 |
| 32 | 관련문서(제출서류 Scan) | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #2 L151 |
| 33 | ctrtId | ctrtId | hidden | - | - | - | ${cpcnCtrtRceptVO.ctrtId} | - | 화면 간 전달 값 · L10 |
| 34 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcnCtrtRceptVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 35 | chrgDeptId | chrgDeptId | hidden | - | - | - | ${cpcnCtrtRceptVO.chrgDeptId} | - | 화면 간 전달 값 · L32 |
| 36 | chrgDeptBgnde | chrgDeptBgnde | hidden | - | - | - | ${cpcnCtrtRceptVO.chrgDeptBgnde} | - | 화면 간 전달 값 · L33 |
| 37 | chrgUserId | chrgUserId | hidden | - | - | - | ${cpcnCtrtRceptVO.chrgUserId} | - | 화면 간 전달 값 · L34 |
| 38 | chrgUserBgnde | chrgUserBgnde | hidden | - | - | - | ${cpcnCtrtRceptVO.chrgUserBgnde} | - | 화면 간 전달 값 · L35 |
| 39 | relateDeptIdArr | relateDeptIdArr | hidden | - | - | - | ${cpcnCtrtRceptVO.relateDeptIdArr} | - | 화면 간 전달 값 · L58 |
| 40 | relateDeptBgndeArr | relateDeptBgndeArr | hidden | - | - | - | ${cpcnCtrtRceptVO.relateDeptBgndeArr} | - | 화면 간 전달 값 · L59 |
| 41 | docIdArr | docIdArr | hidden | - | - | - | ${cpcnCtrtRceptVO.docIdArr} | - | 화면 간 전달 값 · L109 |
| 42 | bidIdArr | bidIdArr | hidden | - | - | - | ${cpcnCtrtRceptVO.bidIdArr} | - | 화면 간 전달 값 · L150 |
| 43 | bidEntIdArr | bidEntIdArr | hidden | - | - | - | ${cpcnCtrtRceptVO.bidEntIdArr} | - | 화면 간 전달 값 · L246 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L29 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setUserInfo() | 화면 내 처리 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L30, cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L414 |
| 3 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L52 |
| 4 | 입찰 추가 | click | 처리(incCpcnCtrtRceptBidRegist) | 스크립트 처리(URL 참조) | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do / fn_setBid | 화면 내 처리 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L138, cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L371 |
| 5 | 목록 | click | 목록 조회 | form submit(POST) | /cpcn/ctrtrcept/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L320 |
| 6 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcn/ctrtrcept/insert.do, /cpcn/ctrtrcept/update.do / fn_save | 처리 후 리다이렉트(PRG) | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L322, cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L449 |
| 7 | 검토요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcn/ctrtrcept/insert.do, /cpcn/ctrtrcept/update.do / fn_save | 처리 후 리다이렉트(PRG) | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L323, cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L449 |
| 8 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_docViewPopup('${r.docUrl}'); | 화면 내 처리 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L15 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcnCtrtRceptVO.ctrtId}"> | 데이터 존재 여부에 따른 표시 — empty cpcnCtrtRceptVO.ctrtId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgDeptId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgDeptId and !empty cpcnCtrtRceptVO.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgDeptId and !empty cpcnCtrtRceptVO.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${br.slctnMthCdId eq 'CPW_311_001'}"> | 업무 상태(코드)에 따른 표시 분기 — br.slctnMthCdId eq 'CPW_311_001'(종합평가) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L178 |
| JSTL <c:if> | <c:if test="${br.slctnMthCdId eq 'CPW_311_002'}"> | 업무 상태(코드)에 따른 표시 분기 — br.slctnMthCdId eq 'CPW_311_002'(최저가) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L197 |
| JSTL <c:if> | <c:if test="${br.slctnMthCdId eq 'CPW_311_003'}"> | 업무 상태(코드)에 따른 표시 분기 — br.slctnMthCdId eq 'CPW_311_003'(최고가) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L203 |
| JSTL <c:if> | <c:if test="${br.bidMthCdId eq 'CPW_310_001'}"> | 업무 상태(코드)에 따른 표시 분기 — br.bidMthCdId eq 'CPW_310_001'(일반경쟁입찰) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L217 |
| JSTL <c:if> | <c:if test="${brlist.bidAt eq 'Y'}"> | 조건부 표시 — brlist.bidAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L267 |
| JSTL <c:if> | <c:if test="${brlist.bidAt eq 'N'}"> | 조건부 표시 — brlist.bidAt eq 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L269 |
| JSTL <c:if> | <c:if test="${brlist.bidAt ne 'Y'}"> | 조건부 표시 — brlist.bidAt ne 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L274 |
| JSTL <c:if> | <c:if test="${brlist.bidAt ne 'N'}"> | 조건부 표시 — brlist.bidAt ne 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L282 |
| JSTL <c:if> | <c:if test="${menuMngrAt eq 'Y'}"> | 조건부 표시 — menuMngrAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L321 |
| JSTL <c:if> | <c:if test="${registFlag eq 'insert'}"> | 조건부 표시 — registFlag eq 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L332 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="dr"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L55 |
| JSTL <c:forEach> | <c:forEach items="${glist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L106 |
| JSTL <c:forEach> | <c:forEach items="${bidList}" var="br"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L142 |
| JSTL <c:forEach> | <c:forEach items="${br.typeList}" var="brlist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L237 |
| <spring:message> | 다국어 메시지 키 88건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L14 |
| <form:form> | <form:form commandName="cpcnCtrtRceptVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 11건 (ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="bidMthCdId_${br.bidId }" queryKey="selectCodeList" paramVal="CPW_310"> | 공통코드 CPW_310(입찰 방식) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_310" /> + /api/codes/CPW_310 | L164 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptClosHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L224 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptClosMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L225 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L278 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L279 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rejectHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L286 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rejectMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L287 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L123 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L301 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcnCtrtRceptVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L320 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L123 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L453 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L460 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L29 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L213 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L331 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L113 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L185 |

화면 스크립트 함수: `fn_changeIem()` L338, `fn_changeBidMth()` L352, `fn_changeSlctnMth()` L361, `fn_setBid()` L371, `fn_setBidEnt()` L385, `fn_delBid()` L401, `fn_delBidEnt()` L408, `fn_setUserInfo()` L414, `fn_save()` L449, `fn_docAdd()` L715, `fn_setFindDeptArr()` L744

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindDeptPopup (/find/dept/list.do) | 팝업 | ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| IncCpcnCtrtRceptBidRegist (/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do) | 이동 | ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcnCtrtRceptList (/cpcn/ctrtrcept/list.do) | 이동 | ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cpcn/ctrtrcept/update.do) | 처리 | ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUploadArr (/file/fileUploadArr.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileUpload multiple /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070201_02-001 | FN | '표 #1' 목록에 문서번호, 문서제목, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070201_02-002 | FN | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, indi ">공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) 항목을 입력·수정해야 한다 (필수: 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 접수 마감일시, 입찰 지명 업체, 업체 명). | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_070201_02-003 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070201_02-004 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_070201_02-005 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_070201_02-006 | FN | [입찰 추가] 기능을 제공해야 한다 — 처리(incCpcnCtrtRceptBidRegist) (/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_070201_02-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrcept/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_070201_02-008 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcn/ctrtrcept/insert.do, /cpcn/ctrtrcept/update.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPS_070201_02-009 | FN | [검토요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcn/ctrtrcept/insert.do, /cpcn/ctrtrcept/update.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPS_070201_02-010 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-8 |
| REQ-UI-CPS_070201_02-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_070201_02-012 | DT | 화면에서 사용하는 서버 요청 8건(/cpcn/ctrtrcept/regist.do, /cpcn/ctrtrcept/modify.do, /cpcn/ctrtrcept/insert.do, /file/fileUploadArr.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070201_02-013 | BR | 필수 항목(입찰 명, 입찰 방법, 선정 방식, 공고/제안기간, 접수 마감일시, 업체 명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-BR-CPS_070201_02-014 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_070201_02-015 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 추가, 입찰 추가, 목록, 임시저장, 검토요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070201_02-016 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [CPS_070201_03] 계약정보 등록 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070201_03 / 계약정보 등록 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrcept/CpcnCtrtRceptView.jsp (298 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpcnCtrtRceptController.view → /cpcn/ctrtrcept/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 계약정보 등록 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(2개 컬럼) | 행 클릭: fn_docViewPopup('${r.docUrl}'); | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L9-L98 |
| 입력/표시 영역 — 표 #2 | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) | 항목 16개 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L123-L247 |
| 입력/표시 영역 — 표 #3 | 검토의견, 검토일시, 검토자 | 항목 3개 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L264-L281 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L104 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L240 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L287-L292 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 문서번호 | docNo | 출력(그리드) | - | - | - | ${rlist[].docNo} | - | 목록 표 #1 L9 |
| 2 | 문서제목 | docUrl | 출력(그리드) | - | - | - | ${rlist[].docUrl} | - | 목록 표 #1 L9 |
| 3 | 입찰 명 | ctrtNm | 표시(조회) | - | - | - | ${br.ctrtNm} | - | 출력 · 표 #2 L123 |
| 4 | 입찰 방법 | bidMthCdNm | 표시(조회) | - | - | - | ${br.bidMthCdNm} | - | 출력 · 표 #2 L123 |
| 5 | 입찰 내용 | bidId | 표시(조회) | - | - | - | ${br.bidId} | - | 출력 · 표 #2 L123 |
| 6 | 입찰 내용 | bidCn | 표시(조회) | - | - | - | ${br.bidCn} | - | 출력 · 표 #2 L123 |
| 7 | 선정 방식 | slctnMthCdNm | 표시(조회) | - | - | - | ${br.slctnMthCdNm} | - | 출력 · 표 #2 L123 |
| 8 | 선정 방식 | slctnMthCdId | 표시(조회) | - | - | - | ${br.slctnMthCdId} | - | 출력 · 표 #2 L123 |
| 9 | 선정 방식 | propseEvl | 표시(조회) | - | - | - | ${br.propseEvl} | - | 출력 · 표 #2 L123 |
| 10 | 선정 방식 | pcEvl | 표시(조회) | - | - | - | ${br.pcEvl} | - | 출력 · 표 #2 L123 |
| 11 | 공고/제안기간 | pblancBgnde | 표시(조회) | - | - | date | ${br.pblancBgnde} | - | 출력 · 표 #2 L123 |
| 12 | 공고/제안기간 | pblancEndde | 표시(조회) | - | - | date | ${br.pblancEndde} | - | 출력 · 표 #2 L123 |
| 13 | 공고 매체 | pblancMedia | 표시(조회) | - | - | - | ${br.pblancMedia} | - | 출력 · 표 #2 L123 |
| 14 | 접수 마감일시 | rceptClosDe | 표시(조회) | - | - | date | ${br.rceptClosDe} | - | 출력 · 표 #2 L123 |
| 15 | 접수 마감일시 | rceptClosHh | 표시(조회) | - | - | - | ${br.rceptClosHh} | - | 출력 · 표 #2 L123 |
| 16 | 접수 마감일시 | rceptClosMi | 표시(조회) | - | - | - | ${br.rceptClosMi} | - | 출력 · 표 #2 L123 |
| 17 | 입찰 지명 업체 | typeList | 표시(조회) | - | - | - | ${br.typeList} | - | 출력 · 표 #2 L123 |
| 18 | 입찰 지명 업체 | bidId | 표시(조회) | - | - | - | ${br.bidId} | - | 출력 · 표 #2 L123 |
| 19 | 입찰 지명 업체 | bidEntId | 표시(조회) | - | - | - | ${brlist.bidEntId} | - | 출력 · 표 #2 L123 |
| 20 | 입찰 지명 업체 | entNm | 표시(조회) | - | - | - | ${brlist.entNm} | - | 출력 · 표 #2 L123 |
| 21 | 업체 명 | entNm | 표시(조회) | - | - | - | ${brlist.entNm} | - | 출력 · 표 #2 L123 |
| 22 | 계약 담당자 | entChrg | 표시(조회) | - | - | - | ${brlist.entChrg} | - | 출력 · 표 #2 L123 |
| 23 | 입찰 여부 | bidAt | 표시(조회) | - | - | - | ${brlist.bidAt} | - | 출력 · 표 #2 L123 |
| 24 | 접수일시 | rceptDe | 표시(조회) | - | - | date | ${brlist.rceptDe} | - | 출력 · 표 #2 L123 |
| 25 | 접수일시 | rceptHh | 표시(조회) | - | - | - | ${brlist.rceptHh} | - | 출력 · 표 #2 L123 |
| 26 | 접수일시 | rceptMi | 표시(조회) | - | - | - | ${brlist.rceptMi} | - | 출력 · 표 #2 L123 |
| 27 | 거절일시 | rejectDe | 표시(조회) | - | - | date | ${brlist.rejectDe} | - | 출력 · 표 #2 L123 |
| 28 | 거절일시 | rejectHh | 표시(조회) | - | - | - | ${brlist.rejectHh} | - | 출력 · 표 #2 L123 |
| 29 | 거절일시 | rejectMi | 표시(조회) | - | - | - | ${brlist.rejectMi} | - | 출력 · 표 #2 L123 |
| 30 | 접수 서류 | rceptPapers | 표시(조회) | - | - | - | ${brlist.rceptPapers} | - | 출력 · 표 #2 L123 |
| 31 | 비고 | rm | 표시(조회) | - | - | - | ${brlist.rm} | - | 출력 · 표 #2 L123 |
| 32 | 관련문서(제출서류 Scan) | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L123 |
| 33 | 검토의견 | exmntOpn | 장문(textarea) | - | - | - | ${cpcnCtrtRceptVO.exmntOpn} | - | 출력 · 표 #3 L264 |
| 34 | 검토일시 | exmntDt | 표시(조회) | - | - | date | ${cpcnCtrtRceptVO.exmntDt} | - | 출력 · 표 #3 L264 |
| 35 | 검토자 | exmntUserNm | 표시(조회) | - | - | - | ${cpcnCtrtRceptVO.exmntUserNm} | - | 출력 · 표 #3 L264 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcn/ctrtrcept/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L287 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcn/ctrtrcept/regist.do / goAction | 페이지 이동(새로고침) | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L289 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpcn/ctrtrcept/modify.do / goAction | 페이지 이동(새로고침) | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L291 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcn/ctrtrcept/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L292 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_docViewPopup('${r.docUrl}'); | 화면 내 처리 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L9 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgDeptId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L24 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgDeptId and !empty cpcnCtrtRceptVO.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgDeptId and !empty cpcnCtrtRceptVO.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:if> | <c:if test="${br.slctnMthCdId eq 'CPW_311_001'}"> | 업무 상태(코드)에 따른 표시 분기 — br.slctnMthCdId eq 'CPW_311_001'(종합평가) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L148 |
| JSTL <c:if> | <c:if test="${!empty br.pblancBgnde or !empty br.pblancEndde}"> | 데이터 존재 여부에 따른 표시 — !empty br.pblancBgnde or !empty br.pblancEndde | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L157 |
| JSTL <c:if> | <c:if test="${!empty br.rceptClosHh}"> | 데이터 존재 여부에 따른 표시 — !empty br.rceptClosHh | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L167 |
| JSTL <c:if> | <c:if test="${!empty br.rceptClosMi}"> | 데이터 존재 여부에 따른 표시 — !empty br.rceptClosMi | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L168 |
| JSTL <c:if> | <c:if test="${brlist.bidAt eq 'Y'}"> | 조건부 표시 — brlist.bidAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L209 |
| JSTL <c:if> | <c:if test="${!empty brlist.rceptHh}"> | 데이터 존재 여부에 따른 표시 — !empty brlist.rceptHh | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L214 |
| JSTL <c:if> | <c:if test="${brlist.bidAt eq 'N'}"> | 조건부 표시 — brlist.bidAt eq 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L219 |
| JSTL <c:if> | <c:if test="${!empty brlist.rejectHh}"> | 데이터 존재 여부에 따른 표시 — !empty brlist.rejectHh | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L224 |
| JSTL <c:if> | <c:if test="${!empty brlist.rejectMi}"> | 데이터 존재 여부에 따른 표시 — !empty brlist.rejectMi | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L225 |
| JSTL <c:if> | <c:if test="${cpcnCtrtRceptVO.sttusCdId eq 'CPW_313_003'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcnCtrtRceptVO.sttusCdId eq 'CPW_313_003'(검토반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L258 |
| JSTL <c:if> | <c:if test="${menuMngrAt eq 'Y'}"> | 조건부 표시 — menuMngrAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L288 |
| JSTL <c:if> | <c:if test="${cpcnCtrtRceptVO.calBtn}"> | 조건부 표시 — cpcnCtrtRceptVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L290 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.bidAt eq 'Y'}"> | 조건부 표시 — brlist.bidAt eq 'Y' | 삼항 연산자/switch 렌더링 | L200 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.bidAt eq 'N'}"> | 조건부 표시 — brlist.bidAt eq 'N' | 삼항 연산자/switch 렌더링 | L203 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="dr"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L45 |
| JSTL <c:forEach> | <c:forEach items="${glist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L89 |
| JSTL <c:forEach> | <c:forEach items="${bidList}" var="br"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L118 |
| JSTL <c:forEach> | <c:forEach items="${br.typeList}" var="brlist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L174 |
| <spring:message> | 다국어 메시지 키 51건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cpcnCtrtRceptVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L104 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L240 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcnCtrtRceptVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L287 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L292 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcnCtrtRceptList (/cpcn/ctrtrcept/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcnCtrtRceptRegist (/cpcn/ctrtrcept/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcnCtrtRceptRegist (/cpcn/ctrtrcept/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcn/ctrtrcept/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070201_03-001 | FN | '표 #1' 목록에 문서번호, 문서제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070201_03-002 | FN | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) 항목을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_070201_03-003 | FN | 검토의견, 검토일시, 검토자 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_070201_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrcept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070201_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcn/ctrtrcept/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_070201_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcn/ctrtrcept/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_070201_03-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcn/ctrtrcept/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_070201_03-008 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-CPS_070201_03-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_070201_03-010 | DT | 화면에서 사용하는 서버 요청 6건(/cpcn/ctrtrcept/view.do, /file/fileList.do, /cpcn/ctrtrcept/list.do, /cpcn/ctrtrcept/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070201_03-011 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_070201_03-012 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070201_03-013 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.4 [CPS_070201_04] 계약정보 등록 조각

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070201_04 / 계약정보 등록 조각 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp (83 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUploadArr.do |
| 진입 경로 | CpcnCtrtRceptController.incCpcnCtrtRceptBidEntRegist → /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do |
| 호출 파라미터 | bidEntIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 계약정보 등록 업무의 조각(포함 화면) 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) | 항목 8개 · 필수 1개 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp:L12-L73 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp:L66 |
| 버튼 영역 | ');" class="btn btn-type4">삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp:L8 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 업체 명 | entNm | 텍스트 | Y | - | - | ${.entNm} | - | 입력 · 표 #1 L12 |
| 2 | 계약 담당자 | entChrg | 텍스트 | N | - | - | ${.entChrg} | - | 입력 · 표 #1 L12 |
| 3 | 입찰 여부 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L12 |
| 4 | 접수일시 | rceptDe | 날짜 | N | - | date | ${.rceptDe} | - | 입력 · 표 #1 L12 |
| 5 | 접수일시 | rceptHh_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rceptHh_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L12 |
| 6 | 접수일시 | rceptMi_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rceptMi_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L12 |
| 7 | 거절일시 | rejectDe | 날짜 | N | - | date | ${.rejectDe} | - | 입력 · 표 #1 L12 |
| 8 | 거절일시 | rejectHh_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rejectHh_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L12 |
| 9 | 거절일시 | rejectMi_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rejectMi_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L12 |
| 10 | 접수 서류 | rceptPapers | 텍스트 | N | - | - | ${.rceptPapers} | - | 입력 · 표 #1 L12 |
| 11 | 비고 | rm | 텍스트 | N | - | - | ${.rm} | - | 입력 · 표 #1 L12 |
| 12 | 관련문서(제출서류 Scan) | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 13 | bidEntIdArr | bidEntIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | ');" class="btn btn-type4">삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_delBidEnt() | 화면 내 처리 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp:L8 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L6 |
| <form:hidden> | hidden 필드 1건 (bidEntIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L43 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L44 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rejectHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L51 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rejectMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L52 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L66 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L66 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L42 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L77 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileUploadArr (/file/fileUploadArr.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileUpload multiple /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070201_04-001 | FN | 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) 항목을 입력·수정해야 한다 (필수: 업체 명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070201_04-002 | FN | [');" class="btn btn-type4">삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-DT-CPS_070201_04-003 | DT | 화면에서 사용하는 서버 요청 2건(/cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do, /file/fileUploadArr.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070201_04-004 | BR | 필수 항목(업체 명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_070201_04-005 | SC | 버튼유형(COM_020) 권한에 따라 [');" class="btn btn-type4">삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070201_04-006 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.5 [CPS_070201_05] 계약정보 등록 조각

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070201_05 / 계약정보 등록 조각 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp (193 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /file/fileUploadArr.do |
| 진입 경로 | CpcnCtrtRceptController.incCpcnCtrtRceptBidRegist → /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do |
| 호출 파라미터 | bidIdArr, bidEntIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 계약정보 등록 업무의 조각(포함 화면) 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) | 항목 16개 · 필수 8개 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L16-L173 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L166 |
| 버튼 영역 | ');" class="btn btn-type4">삭제, ');" class="btn btn-type4">입찰 업체 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L12-L108 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 입찰 명 | ctrtNm_${bidId } | 텍스트 | Y | - | - | ${.ctrtNm_${bidId }} | - | 입력 · 표 #1 L16 |
| 2 | 입찰 방법 | bidMthCdId_${bidId } | 선택(콤보) | Y | 전체 | - | ${.bidMthCdId_${bidId }} | 공통코드 CPW_310(입찰 방식) | 입력 · 표 #1 L16 |
| 3 | 입찰 내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L16 |
| 4 | 선정 방식 | propseEvl | 텍스트 | Y | - | - | ${.propseEvl} | - | 입력 · 표 #1 L16 |
| 5 | 선정 방식 | pcEvl | 텍스트 | Y | - | - | ${.pcEvl} | - | 입력 · 표 #1 L16 |
| 6 | 공고/제안기간 | pblancBgnde | 날짜 | Y | - | date | ${.pblancBgnde} | - | 입력 · 표 #1 L16 |
| 7 | 공고/제안기간 | pblancEndde | 날짜 | Y | - | date | ${.pblancEndde} | - | 입력 · 표 #1 L16 |
| 8 | 공고 매체 | pblancMedia | 텍스트 | N | - | - | ${.pblancMedia} | - | 입력 · 표 #1 L16 |
| 9 | 접수 마감일시 | rceptClosDe | 날짜 | Y | - | date | ${.rceptClosDe} | - | 입력 · 표 #1 L16 |
| 10 | 접수 마감일시 | rceptClosHh_${bidId } | 선택(콤보) | Y | - | - | ${.rceptClosHh_${bidId }} | - | 입력 · 표 #1 L16 |
| 11 | 접수 마감일시 | rceptClosMi_${bidId } | 선택(콤보) | Y | - | - | ${.rceptClosMi_${bidId }} | - | 입력 · 표 #1 L16 |
| 12 | 입찰 지명 업체 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L16 |
| 13 | 업체 명 | entNm | 텍스트 | Y | - | - | ${.entNm} | - | 입력 · 표 #1 L16 |
| 14 | 계약 담당자 | entChrg | 텍스트 | N | - | - | ${.entChrg} | - | 입력 · 표 #1 L16 |
| 15 | 입찰 여부 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L16 |
| 16 | 접수일시 | rceptDe | 날짜 | N | - | date | ${.rceptDe} | - | 입력 · 표 #1 L16 |
| 17 | 접수일시 | rceptHh_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rceptHh_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L16 |
| 18 | 접수일시 | rceptMi_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rceptMi_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L16 |
| 19 | 거절일시 | rejectDe | 날짜 | N | - | date | ${.rejectDe} | - | 입력 · 표 #1 L16 |
| 20 | 거절일시 | rejectHh_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rejectHh_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L16 |
| 21 | 거절일시 | rejectMi_${bidId }_${bidEntId } | 선택(콤보) | N | - | - | ${.rejectMi_${bidId }_${bidEntId }} | - | 입력 · 표 #1 L16 |
| 22 | 접수 서류 | rceptPapers | 텍스트 | N | - | - | ${.rceptPapers} | - | 입력 · 표 #1 L16 |
| 23 | 비고 | rm | 텍스트 | N | - | - | ${.rm} | - | 입력 · 표 #1 L16 |
| 24 | 관련문서(제출서류 Scan) | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L16 |
| 25 | bidIdArr | bidIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L17 |
| 26 | bidEntIdArr | bidEntIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L111 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | ');" class="btn btn-type4">삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_delBid() | 화면 내 처리 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L12 |
| 2 | ');" class="btn btn-type4">입찰 업체 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setBidEnt() | 화면 내 처리 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L101 |
| 3 | ');" class="btn btn-type4">삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_delBidEnt() | 화면 내 처리 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L108 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 30건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:hidden> | hidden 필드 2건 (bidIdArr, bidEntIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L17 |
| 커스텀 태그 <ct:comm> | <ct:comm id="bidMthCdId_${bidId }" queryKey="selectCodeList" paramVal="CPW_310"> | 공통코드 CPW_310(입찰 방식) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_310" /> + /api/codes/CPW_310 | L30 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptClosHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L90 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptClosMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L91 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L143 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L144 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rejectHh" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L151 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rejectMi" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L152 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L166 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L166 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L79 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L182 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L51 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileUploadArr (/file/fileUploadArr.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileUpload multiple /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070201_05-001 | FN | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) 항목을 입력·수정해야 한다 (필수: 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 접수 마감일시, 입찰 지명 업체, 업체 명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070201_05-002 | FN | [');" class="btn btn-type4">삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_070201_05-003 | FN | [');" class="btn btn-type4">입찰 업체 추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_070201_05-004 | FN | [');" class="btn btn-type4">삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-DT-CPS_070201_05-005 | DT | 화면에서 사용하는 서버 요청 2건(/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do, /file/fileUploadArr.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070201_05-006 | BR | 필수 항목(입찰 명, 입찰 방법, 선정 방식, 공고/제안기간, 접수 마감일시, 업체 명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_070201_05-007 | SC | 버튼유형(COM_020) 권한에 따라 [');" class="btn btn-type4">삭제, ');" class="btn btn-type4">입찰 업체 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070201_05-008 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.6 [CPS_070201_06] 계약정보 등록 조각

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070201_06 / 계약정보 등록 조각 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp (270 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpcnCtrtRceptController.incCpcnCtrtRceptView → /cpcn/ctrtrcept/incCpcnCtrtRceptView.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 계약정보 등록 업무의 조각(포함 화면) 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 조회 버튼 | 검색 조건 0개 · 조회 시 goAction/ajax 호출 | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp:L125-L133 |
| 입력/표시 영역 — 표 #1 | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) | 항목 16개 | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp:L134-L259 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp:L109 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp:L251 |
| 버튼 영역 | 접기/펼치기 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp:L11 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 입찰 명 | ctrtNm | 표시(조회) | - | - | - | ${br.ctrtNm} | - | 출력 · 표 #1 L134 |
| 2 | 입찰 방법 | bidMthCdNm | 표시(조회) | - | - | - | ${br.bidMthCdNm} | - | 출력 · 표 #1 L134 |
| 3 | 입찰 내용 | bidCn | 장문(textarea) | - | - | - | ${.bidCn} | - | 출력 · 표 #1 L134 |
| 4 | 선정 방식 | slctnMthCdNm | 표시(조회) | - | - | - | ${br.slctnMthCdNm} | - | 출력 · 표 #1 L134 |
| 5 | 선정 방식 | slctnMthCdId | 표시(조회) | - | - | - | ${br.slctnMthCdId} | - | 출력 · 표 #1 L134 |
| 6 | 선정 방식 | propseEvl | 표시(조회) | - | - | - | ${br.propseEvl} | - | 출력 · 표 #1 L134 |
| 7 | 선정 방식 | pcEvl | 표시(조회) | - | - | - | ${br.pcEvl} | - | 출력 · 표 #1 L134 |
| 8 | 공고/제안기간 | pblancBgnde | 표시(조회) | - | - | date | ${br.pblancBgnde} | - | 출력 · 표 #1 L134 |
| 9 | 공고/제안기간 | pblancEndde | 표시(조회) | - | - | date | ${br.pblancEndde} | - | 출력 · 표 #1 L134 |
| 10 | 공고 매체 | pblancMedia | 표시(조회) | - | - | - | ${br.pblancMedia} | - | 출력 · 표 #1 L134 |
| 11 | 접수 마감일시 | rceptClosDe | 표시(조회) | - | - | date | ${br.rceptClosDe} | - | 출력 · 표 #1 L134 |
| 12 | 접수 마감일시 | rceptClosHh | 표시(조회) | - | - | - | ${br.rceptClosHh} | - | 출력 · 표 #1 L134 |
| 13 | 접수 마감일시 | rceptClosMi | 표시(조회) | - | - | - | ${br.rceptClosMi} | - | 출력 · 표 #1 L134 |
| 14 | 입찰 지명 업체 | typeList | 표시(조회) | - | - | - | ${br.typeList} | - | 출력 · 표 #1 L134 |
| 15 | 입찰 지명 업체 | bidId | 표시(조회) | - | - | - | ${br.bidId} | - | 출력 · 표 #1 L134 |
| 16 | 입찰 지명 업체 | bidEntId | 표시(조회) | - | - | - | ${brlist.bidEntId} | - | 출력 · 표 #1 L134 |
| 17 | 입찰 지명 업체 | entNm | 표시(조회) | - | - | - | ${brlist.entNm} | - | 출력 · 표 #1 L134 |
| 18 | 업체 명 | entNm | 표시(조회) | - | - | - | ${brlist.entNm} | - | 출력 · 표 #1 L134 |
| 19 | 계약 담당자 | entChrg | 표시(조회) | - | - | - | ${brlist.entChrg} | - | 출력 · 표 #1 L134 |
| 20 | 입찰 여부 | bidAt | 표시(조회) | - | - | - | ${brlist.bidAt} | - | 출력 · 표 #1 L134 |
| 21 | 접수일시 | rceptDe | 표시(조회) | - | - | date | ${brlist.rceptDe} | - | 출력 · 표 #1 L134 |
| 22 | 접수일시 | rceptHh | 표시(조회) | - | - | - | ${brlist.rceptHh} | - | 출력 · 표 #1 L134 |
| 23 | 접수일시 | rceptMi | 표시(조회) | - | - | - | ${brlist.rceptMi} | - | 출력 · 표 #1 L134 |
| 24 | 거절일시 | rejectDe | 표시(조회) | - | - | date | ${brlist.rejectDe} | - | 출력 · 표 #1 L134 |
| 25 | 거절일시 | rejectHh | 표시(조회) | - | - | - | ${brlist.rejectHh} | - | 출력 · 표 #1 L134 |
| 26 | 거절일시 | rejectMi | 표시(조회) | - | - | - | ${brlist.rejectMi} | - | 출력 · 표 #1 L134 |
| 27 | 접수 서류 | rceptPapers | 표시(조회) | - | - | - | ${brlist.rceptPapers} | - | 출력 · 표 #1 L134 |
| 28 | 비고 | rm | 표시(조회) | - | - | - | ${brlist.rm} | - | 출력 · 표 #1 L134 |
| 29 | 관련문서(제출서류 Scan) | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L134 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgDeptId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgDeptId and !empty cpcnCtrtRceptVO.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgDeptId and !empty cpcnCtrtRceptVO.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRceptVO.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRceptVO.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L34 |
| JSTL <c:if> | <c:if test="${br.slctnMthCdId eq 'CPW_311_001'}"> | 업무 상태(코드)에 따른 표시 분기 — br.slctnMthCdId eq 'CPW_311_001'(종합평가) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L159 |
| JSTL <c:if> | <c:if test="${!empty br.pblancBgnde or !empty br.pblancEndde}"> | 데이터 존재 여부에 따른 표시 — !empty br.pblancBgnde or !empty br.pblancEndde | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L168 |
| JSTL <c:if> | <c:if test="${!empty br.rceptClosHh}"> | 데이터 존재 여부에 따른 표시 — !empty br.rceptClosHh | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L178 |
| JSTL <c:if> | <c:if test="${!empty br.rceptClosMi}"> | 데이터 존재 여부에 따른 표시 — !empty br.rceptClosMi | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L179 |
| JSTL <c:if> | <c:if test="${brlist.bidAt eq 'Y'}"> | 조건부 표시 — brlist.bidAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L220 |
| JSTL <c:if> | <c:if test="${!empty brlist.rceptHh}"> | 데이터 존재 여부에 따른 표시 — !empty brlist.rceptHh | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L225 |
| JSTL <c:if> | <c:if test="${brlist.bidAt eq 'N'}"> | 조건부 표시 — brlist.bidAt eq 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L230 |
| JSTL <c:if> | <c:if test="${!empty brlist.rejectHh}"> | 데이터 존재 여부에 따른 표시 — !empty brlist.rejectHh | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L235 |
| JSTL <c:if> | <c:if test="${!empty brlist.rejectMi}"> | 데이터 존재 여부에 따른 표시 — !empty brlist.rejectMi | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L236 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.bidAt eq 'Y'}"> | 조건부 표시 — brlist.bidAt eq 'Y' | 삼항 연산자/switch 렌더링 | L211 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.bidAt eq 'N'}"> | 조건부 표시 — brlist.bidAt eq 'N' | 삼항 연산자/switch 렌더링 | L214 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="dr"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L51 |
| JSTL <c:forEach> | <c:forEach items="${glist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L94 |
| JSTL <c:forEach> | <c:forEach items="${bidList}" var="br"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L126 |
| JSTL <c:forEach> | <c:forEach items="${br.typeList}" var="brlist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L185 |
| <spring:message> | 다국어 메시지 키 45건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L109 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L251 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileVriablNm, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070201_06-001 | FN | 검색 조건()으로 계약정보 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_070201_06-002 | FN | 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070201_06-003 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-DT-CPS_070201_06-004 | DT | 화면에서 사용하는 서버 요청 2건(/cpcn/ctrtrcept/incCpcnCtrtRceptView.do, /file/fileList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070201_06-005 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_070201_06-006 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070201_06-007 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_070201_01 | /cpcn/ctrtrcept/list.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRceptList | CpcnCtrtRceptController.list | 목록 조회 |
| 2 | CPS_070201_01 | /cpcn/ctrtrcept/search.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRceptList | CpcnCtrtRceptController.list | 목록 조회 |
| 3 | CPS_070201_01 | /cpcn/ctrtrcept/regist.do | POST | form submit(POST) | srchSttusCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRceptRegist | CpcnCtrtRceptController.regist | 등록 화면 |
| 4 | CPS_070201_01 | /cpcn/ctrtrcept/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpcnCtrtRceptController.exceldown | 엑셀 다운로드 |
| 5 | CPS_070201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPS_070201_01 | /cpcn/ctrtrcept/view.do | POST | form submit(POST) | srchSttusCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRceptView | CpcnCtrtRceptController.view (GenericController) | 상세 조회 |
| 7 | CPS_070201_02 | /cpcn/ctrtrcept/regist.do | POST | 화면 진입(GET/POST) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | ModelAndView → CpcnCtrtRceptRegist | CpcnCtrtRceptController.regist | 등록 화면 |
| 8 | CPS_070201_02 | /cpcn/ctrtrcept/modify.do | POST | 화면 진입(GET/POST) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | ModelAndView → CpcnCtrtRceptRegist | CpcnCtrtRceptController.modify (GenericController) | 수정 화면 |
| 9 | CPS_070201_02 | /cpcn/ctrtrcept/insert.do | POST | 화면 진입(GET/POST) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | ModelAndView → CpcnCtrtRceptRegist | CpcnCtrtRceptController.insert | 등록 처리 |
| 10 | CPS_070201_02 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUploadArr | 처리(fileUploadArr) |
| 11 | CPS_070201_02 | /cpcn/ctrtrcept/list.do | POST | form submit(POST) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | ModelAndView → CpcnCtrtRceptList | CpcnCtrtRceptController.list | 목록 조회 |
| 12 | CPS_070201_02 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | POST | 스크립트 처리(URL 참조) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | ModelAndView → IncCpcnCtrtRceptBidRegist | CpcnCtrtRceptController.incCpcnCtrtRceptBidRegist | 처리(incCpcnCtrtRceptBidRegist) |
| 13 | CPS_070201_02 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | POST | 스크립트 처리(URL 참조) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | ModelAndView → IncCpcnCtrtRceptBidEntRegist | CpcnCtrtRceptController.incCpcnCtrtRceptBidEntRegist | 처리(incCpcnCtrtRceptBidEntRegist) |
| 14 | CPS_070201_02 | /cpcn/ctrtrcept/update.do | POST | form submit(POST) | ctrtNm_${br.bidId }, bidMthCdId_${br.bidId }, bidId, bidCn, propseEvl, pcEvl, pblancBgnde, pblancEndde 외 23 | 리다이렉트(PRG) | CpcnCtrtRceptController.update (GenericController) | 수정 처리 |
| 15 | CPS_070201_03 | /cpcn/ctrtrcept/view.do | POST | 화면 진입(GET/POST) | ctrtNm, bidMthCdNm, bidId, bidCn, slctnMthCdNm, slctnMthCdId, propseEvl, pcEvl 외 27 | ModelAndView → CpcnCtrtRceptView | CpcnCtrtRceptController.view (GenericController) | 상세 조회 |
| 16 | CPS_070201_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 17 | CPS_070201_03 | /cpcn/ctrtrcept/list.do | POST | form submit(POST) | ctrtNm, bidMthCdNm, bidId, bidCn, slctnMthCdNm, slctnMthCdId, propseEvl, pcEvl 외 27 | ModelAndView → CpcnCtrtRceptList | CpcnCtrtRceptController.list | 목록 조회 |
| 18 | CPS_070201_03 | /cpcn/ctrtrcept/regist.do | POST | form submit(POST) | ctrtNm, bidMthCdNm, bidId, bidCn, slctnMthCdNm, slctnMthCdId, propseEvl, pcEvl 외 27 | ModelAndView → CpcnCtrtRceptRegist | CpcnCtrtRceptController.regist | 등록 화면 |
| 19 | CPS_070201_03 | /cpcn/ctrtrcept/modify.do | POST | form submit(POST) | ctrtNm, bidMthCdNm, bidId, bidCn, slctnMthCdNm, slctnMthCdId, propseEvl, pcEvl 외 27 | ModelAndView → CpcnCtrtRceptRegist | CpcnCtrtRceptController.modify (GenericController) | 수정 화면 |
| 20 | CPS_070201_03 | /cpcn/ctrtrcept/delete.do | POST | confirm 후 form submit(POST) | ctrtNm, bidMthCdNm, bidId, bidCn, slctnMthCdNm, slctnMthCdId, propseEvl, pcEvl 외 27 | 리다이렉트(PRG) | CpcnCtrtRceptController.delete (GenericController) | 삭제 처리 |
| 21 | CPS_070201_04 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | POST | 화면 진입(GET/POST) | entNm, entChrg, rceptDe, rceptHh_${bidId }_${bidEntId }, rceptMi_${bidId }_${bidEntId }, rejectDe, rejectHh_${bidId }_${bidEntId }, rejectMi_${bidId }_${bidEntId } 외 3 | ModelAndView → IncCpcnCtrtRceptBidEntRegist | CpcnCtrtRceptController.incCpcnCtrtRceptBidEntRegist | 처리(incCpcnCtrtRceptBidEntRegist) |
| 22 | CPS_070201_04 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUploadArr | 처리(fileUploadArr) |
| 23 | CPS_070201_05 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | POST | 화면 진입(GET/POST) | ctrtNm_${bidId }, bidMthCdId_${bidId }, propseEvl, pcEvl, pblancBgnde, pblancEndde, pblancMedia, rceptClosDe 외 12 | ModelAndView → IncCpcnCtrtRceptBidRegist | CpcnCtrtRceptController.incCpcnCtrtRceptBidRegist | 처리(incCpcnCtrtRceptBidRegist) |
| 24 | CPS_070201_05 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUploadArr | 처리(fileUploadArr) |
| 25 | CPS_070201_06 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | POST | 화면 진입(GET/POST) | ctrtNm, bidMthCdNm, bidCn, slctnMthCdNm, slctnMthCdId, propseEvl, pcEvl, pblancBgnde 외 23 | ModelAndView → IncCpcnCtrtRceptView | CpcnCtrtRceptController.incCpcnCtrtRceptView | 처리(incCpcnCtrtRceptView) |
| 26 | CPS_070201_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_070201_01 | list | /api/cpcn/ctrtrcept | GET | ?srchSttusCdId&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [ctrtJobNm, chrgDeptNm, chrgUserNm, relateDeptCnt, bidEntCnt, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_070201_01 | /cpcn/ctrtrcept/regist.do | /api/cpcn/ctrtrcept/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_01 | /cpcn/ctrtrcept/exceldown.do | /api/cpcn/ctrtrcept/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_01 | /cpcn/ctrtrcept/view.do | /api/cpcn/ctrtrcept/{ctrtId} | GET | path: ctrtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_02 | cpcnCtrtRceptVO | /api/cpcn/ctrtrcept/new | GET | - | { cpcnCtrtRceptVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_02 | /cpcn/ctrtrcept/list.do | /api/cpcn/ctrtrcept | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_02 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | /api/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_02 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | /api/cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_02 | /cpcn/ctrtrcept/update.do | /api/cpcn/ctrtrcept/{ctrtId} | PUT | body: CpcnCtrtRceptVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_03 | cpcnCtrtRceptVO | /api/cpcn/ctrtrcept/{id} | GET | path: id | { cpcnCtrtRceptVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_03 | /cpcn/ctrtrcept/list.do | /api/cpcn/ctrtrcept | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_03 | /cpcn/ctrtrcept/regist.do | /api/cpcn/ctrtrcept/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_04 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | /api/cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist | GET | - | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_05 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | /api/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist | GET | - | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_070201_06 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | /api/cpcn/ctrtrcept/incCpcnCtrtRceptView | GET | - | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_313 | 클린계약 등록 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_313 | React Query, 세션 동안 유지 |
| COM_030 | (그룹명 확인 필요) | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_030 | React Query, 세션 동안 유지 |
| CPW_310 | 입찰 방식 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_310 | React Query, 세션 동안 유지 |
|  | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
| CPW_311 | 선정 방식 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_311 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_310 | 입찰 방식 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_310 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_313 | 클린계약 등록 상태 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_313 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_070201_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_070201_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_070201_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_070201_04 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_070201_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_070201_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPS_070201_01 | CPS_070201_02 | CPS_070201_03 | CPS_070201_04 | CPS_070201_05 | CPS_070201_06 | 비고 |
|---|---|---|---|---|---|---|---|---|
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R | R | R |  |
| TB_CPCN_CTRT_RCEPT | 클린계약 접수 정보 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCN_CTRT_RCEPT_BID | 클린계약 접수 입찰정보 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RCEPT_BID_ENT | 클린계약 접수 입찰지명업체 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RCEPT_DEPT | 클린계약 접수 관련부서 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RCEPT_GWDOC | 클린계약 접수 관련문서 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RSLT | 클린계약 결과 정보 | R | R | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_070201_01 | CpcnCtrtRceptController | CpcnCtrtRceptServiceImpl | CpcnCtrtRceptMapper | cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |
| CPS_070201_02 | CpcnCtrtRceptController | CpcnCtrtRceptServiceImpl | CpcnCtrtRceptMapper | cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |
| CPS_070201_03 | CpcnCtrtRceptController | CpcnCtrtRceptServiceImpl | CpcnCtrtRceptMapper | cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |
| CPS_070201_04 | CpcnCtrtRceptController | CpcnCtrtRceptServiceImpl | CpcnCtrtRceptMapper | cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |
| CPS_070201_05 | CpcnCtrtRceptController | CpcnCtrtRceptServiceImpl | CpcnCtrtRceptMapper | cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |
| CPS_070201_06 | CpcnCtrtRceptController | CpcnCtrtRceptServiceImpl | CpcnCtrtRceptMapper | cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcn/ctrtrcept | GET | CpcnCtrtRceptController.list → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | ?srchSttusCdId&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [ctrtJobNm, chrgDeptNm, chrgUserNm, relateDeptCnt, bidEntCnt, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/new | GET | CpcnCtrtRceptController.regist → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/excel | GET | CpcnCtrtRceptController.exceldown → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/{ctrtId} | GET | CpcnCtrtRceptController.view → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | path: ctrtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist | GET | CpcnCtrtRceptController.incCpcnCtrtRceptBidRegist → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist | GET | CpcnCtrtRceptController.incCpcnCtrtRceptBidEntRegist → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/{ctrtId} | PUT | CpcnCtrtRceptController.update → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | body: CpcnCtrtRceptVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/{id} | GET | CpcnCtrtRceptController.view → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | path: id | { cpcnCtrtRceptVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrcept/incCpcnCtrtRceptView | GET | CpcnCtrtRceptController.incCpcnCtrtRceptView → CpcnCtrtRceptServiceImpl → CpcnCtrtRceptMapper | - | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_070201_01 | 조건부 표시: menuMngrAt eq 'Y' 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L43 |
| BR-002 | CPS_070201_02 | 조건부 표시: menuMngrAt eq 'Y' 일 때 [임시저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L322 |
| BR-003 | CPS_070201_02 | 조건부 표시: menuMngrAt eq 'Y' 일 때 [검토요청] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L323 |
| BR-004 | CPS_070201_03 | 조건부 표시: menuMngrAt eq 'Y' 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L289 |
| BR-005 | CPS_070201_03 | 조건부 표시: cpcnCtrtRceptVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L291 |
| BR-006 | CPS_070201_03 | 조건부 표시: cpcnCtrtRceptVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L292 |
| BR-007 | 전 화면 | comSave() — comSave [코드: CPW_311_001(종합평가)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcnCtrtRceptServiceImpl.java:L53 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 입찰 명(ctrtNm_${br.bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L159 |
| 입찰 방법(bidMthCdId_${br.bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L163 |
| 선정 방식(propseEvl) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L173 |
| 선정 방식(pcEvl) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L173 |
| 공고/제안기간(pblancBgnde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L211 |
| 공고/제안기간(pblancEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L211 |
| 접수 마감일시(rceptClosDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L221 |
| 접수 마감일시(rceptClosHh_${br.bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L221 |
| 접수 마감일시(rceptClosMi_${br.bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L221 |
| 업체 명(entNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L256 |
| 프로젝트 명(ctrtJobNm) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| 주관부서/담당자(chrgUserId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| 프로젝트 내용(ctrtCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| 기타 사항(etcMatter) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| 접수방법(rceptMth) | 최대 200 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| 제안 평가 기준(propseEvlStdr) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| 가격 평가 기준(pcEvlStdr) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcnCtrtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |
| bidIdArr.length < -1 \|\| bidIdArr.get(0) == null | 스크립트 검증 | 입찰 정보를 입력해주세요. | JS | Zod refine / 서버 검증 | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L459 |
| 업체 명(entNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp:L21 |
| 입찰 명(ctrtNm_${bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L25 |
| 입찰 방법(bidMthCdId_${bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L29 |
| 선정 방식(propseEvl) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L39 |
| 선정 방식(pcEvl) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L39 |
| 공고/제안기간(pblancBgnde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L77 |
| 공고/제안기간(pblancEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L77 |
| 접수 마감일시(rceptClosDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L87 |
| 접수 마감일시(rceptClosHh_${bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L87 |
| 접수 마감일시(rceptClosMi_${bidId }) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L87 |
| 업체 명(entNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp:L121 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 입찰 정보를 입력해주세요. | alert() → Toast | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L460 |
| MSG-002 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp:L502 |
| MSG-003 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp:L292 |
| MSG-004 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 프로젝트 명 (cpw.cpcn.ctrtJobNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 주관부서 (cpw.cpcn.chrgDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 담당 사용자 (cpw.cpcn.chrgUserId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 프로젝트 관련부서 (cpw.cpcn.relateDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 입찰 지명 업체 (cpw.cpcn.bidEntId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 접수상태 (cpw.cpcn.rceptSttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 결과상태 (cpw.cpcn.resultSttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 등록자 (common.rgsUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 등록일 (common.rgsDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 클린 계약 등록 (cpw.cpcn.ctrt.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 클린계약 접수 목록 (/cpcn/ctrtrcept/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_070201_01 |
| 클린계약 접수 검색 (/cpcn/ctrtrcept/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_070201_02 |
| 클린계약 접수 상세조회 (/cpcn/ctrtrcept/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_070201_03 |
| 클린계약 접수 등록화면 (/cpcn/ctrtrcept/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_070201_04 |
| 클린계약 접수 수정화면 (/cpcn/ctrtrcept/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_070201_05 |
| 클린계약 접수 등록처리 (/cpcn/ctrtrcept/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_070201_06 |
| 클린계약 접수 수정처리 (/cpcn/ctrtrcept/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_070201_07 |
| 클린계약 접수 삭제처리 (/cpcn/ctrtrcept/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_070201_08 |
| 클린계약 접수 엑셀다운 (/cpcn/ctrtrcept/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_070201_09 |
| 클린계약 접수 엑셀다운 (/cpcn/ctrtrcept/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_070201_10 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 249곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: ctrtId, sttusCdId, chrgDeptId, chrgDeptBgnde, chrgUserId, chrgUserBgnde, relateDeptIdArr, relateDeptBgndeArr, docIdArr, bidIdArr, bidEntIdArr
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
| CPS_070201_01 | /cpcn/ctrtrcept/list.do, /cpcn/ctrtrcept/search.do | /cpcn/ctrtrcept | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_070201_02 | /cpcn/ctrtrcept/regist.do, /cpcn/ctrtrcept/modify.do, /cpcn/ctrtrcept/insert.do | /cpcn/ctrtrcept/new , /cpcn/ctrtrcept/:ctrtId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_070201_03 | /cpcn/ctrtrcept/view.do | /cpcn/ctrtrcept/:id | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_070201_04 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | 컴포넌트(라우트 없음) | - | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 부모 화면에 포함 |
| CPS_070201_05 | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | 컴포넌트(라우트 없음) | - | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 부모 화면에 포함 |
| CPS_070201_06 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | 컴포넌트(라우트 없음) | - | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 부모 화면에 포함 |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_070201_01, CPS_070201_06 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_070201_01, CPS_070201_02, CPS_070201_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_070201_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_070201_01, CPS_070201_02, CPS_070201_03, CPS_070201_04, CPS_070201_05, CPS_070201_06 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_070201_01, CPS_070201_02, CPS_070201_04, CPS_070201_05 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_070201_02, CPS_070201_03 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPS_070201_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_070201_02, CPS_070201_04, CPS_070201_05 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_070201_03, CPS_070201_06 |  |
| 업무 | <CpcnCtrtRceptList /> | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp | CPS_070201_01 | 목록 |
| 업무 | <CpcnCtrtRceptRegist /> | cpcn/ctrtrcept/CpcnCtrtRceptRegist.jsp | CPS_070201_02 | 등록·수정 |
| 업무 | <CpcnCtrtRceptView /> | cpcn/ctrtrcept/CpcnCtrtRceptView.jsp | CPS_070201_03 | 상세 |
| 업무 | <IncCpcnCtrtRceptBidEntRegist /> | cpcn/ctrtrcept/IncCpcnCtrtRceptBidEntRegist.jsp | CPS_070201_04 | 조각(include) |
| 업무 | <IncCpcnCtrtRceptBidRegist /> | cpcn/ctrtrcept/IncCpcnCtrtRceptBidRegist.jsp | CPS_070201_05 | 조각(include) |
| 업무 | <IncCpcnCtrtRceptView /> | cpcn/ctrtrcept/IncCpcnCtrtRceptView.jsp | CPS_070201_06 | 조각(include) |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_070201_01, CPS_070201_02, CPS_070201_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_070201_01, CPS_070201_02, CPS_070201_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_070201_02, CPS_070201_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-004 | CPS_070201_02, CPS_070201_04, CPS_070201_05 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_070201_01, CPS_070201_02, CPS_070201_03, CPS_070201_04, CPS_070201_05, CPS_070201_06 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_070201_01 | REQ-FN-CPS_070201_01-001 — 검색 조건(접수상태, 결과상태, 검색구분, 검색어)으로 계약정보 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-FN-CPS_070201_01-002 — '검색 결과 총 n 건' 목록에 프로젝트 명, 주관부서, 담당 사용자, 프로젝트 관련부서, 입찰 지명 업체, 접수상태, 결과상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 프 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-FN-CPS_070201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrcept/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-FN-CPS_070201_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcn/ctrtrcept/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-FN-CPS_070201_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcn/ctrtrcept/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-FN-CPS_070201_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-SC-CPS_070201_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_01 | REQ-FN-CPS_070201_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-001 — '표 #1' 목록에 문서번호, 문서제목, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-002 — 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, indi ">공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-003 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-004 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-005 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-006 — [입찰 추가] 기능을 제공해야 한다 — 처리(incCpcnCtrtRceptBidRegist) (/cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrcept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-008 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcn/ctrtrcept/insert.do, /cpcn/ctrtrcept/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-009 — [검토요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcn/ctrtrcept/insert.do, /cpcn/ctrtrcept/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-010 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-BR-CPS_070201_02-013 — 필수 항목(입찰 명, 입찰 방법, 선정 방식, 공고/제안기간, 접수 마감일시, 업체 명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-BR-CPS_070201_02-014 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-SC-CPS_070201_02-015 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 추가, 입찰 추가, 목록, 임시저장, 검토요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_02 | REQ-FN-CPS_070201_02-016 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-001 — '표 #1' 목록에 문서번호, 문서제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-002 — 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-003 — 검토의견, 검토일시, 검토자 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrcept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcn/ctrtrcept/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcn/ctrtrcept/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcn/ctrtrcept/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-008 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-BR-CPS_070201_03-011 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-SC-CPS_070201_03-012 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_03 | REQ-FN-CPS_070201_03-013 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_04 | REQ-FN-CPS_070201_04-001 — 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류, 비고, 관련문서(제출서류 Scan) 항목을 입력·수정해야 한다 (필수: 업체 명). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_04 | REQ-FN-CPS_070201_04-002 — [');" class="btn btn-type4">삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_04 | REQ-BR-CPS_070201_04-004 — 필수 항목(업체 명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_04 | REQ-SC-CPS_070201_04-005 — 버튼유형(COM_020) 권한에 따라 [');" class="btn btn-type4">삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_04 | REQ-FN-CPS_070201_04-006 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-FN-CPS_070201_05-001 — 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-FN-CPS_070201_05-002 — [');" class="btn btn-type4">삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-FN-CPS_070201_05-003 — [');" class="btn btn-type4">입찰 업체 추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-FN-CPS_070201_05-004 — [');" class="btn btn-type4">삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-BR-CPS_070201_05-006 — 필수 항목(입찰 명, 입찰 방법, 선정 방식, 공고/제안기간, 접수 마감일시, 업체 명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-SC-CPS_070201_05-007 — 버튼유형(COM_020) 권한에 따라 [');" class="btn btn-type4">삭제, ');" class="btn btn-type4">입찰 업체 추가] 버튼 노출을 제어하 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_05 | REQ-FN-CPS_070201_05-008 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_06 | REQ-FN-CPS_070201_06-001 — 검색 조건()으로 계약정보 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_06 | REQ-FN-CPS_070201_06-002 — 입찰 명, 입찰 방법, 입찰 내용, 선정 방식, 공고/제안기간, 공고 매체, 접수 마감일시, 입찰 지명 업체, 업체 명, 계약 담당자, 입찰 여부, 접수일시, 거절일시, 접수 서류 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_06 | REQ-FN-CPS_070201_06-003 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_06 | REQ-BR-CPS_070201_06-005 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_06 | REQ-SC-CPS_070201_06-006 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070201_06 | REQ-FN-CPS_070201_06-007 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
