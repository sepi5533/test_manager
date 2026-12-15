# JSP → React 전환 요구사항 정의서 — CPW_070502 서약서 계획 관리

> 근거: `blueit/docs/screen_analize.pdf` 4.9 준법활동 관리(관리부서) No.86 · 메뉴 ID CPW_070502 · 진입 URL `/cobz/oathplan/list.do`  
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
| 작성일 | 2026-12-02 |
| 검토/승인자 | (기입) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-02 |  | 최초 작성 (소스 역분석 자동 생성) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CPW_070502 메뉴(준법활동 관리 > 서약서 관리 > 서약서 계획 관리) 화면 JSP 3본: OathPlanList, OathPlanRegist, OathPlanView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[6단계] | 공통코드 COM_024 — 작성, 회수, 진행, 반려, 제출중, 완료 |
| 대상 구분 | 공통코드 COM_908 — 전사, 대상부서, 대상자, 직급, 업무담당자 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_070502_01 | 서약서 계획 관리 목록 | 준법활동 관리 > 서약서 관리 > 서약서 계획 관리 | /WEB-INF/jsp/cobz/oath/OathPlanList.jsp | /cobz/oathplan/list.do, /cobz/oathplan/search.do | OathPlanController.list(), OathPlanController.search() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_070502_02 | 서약서 계획 관리 등록/수정 | 준법활동 관리 > 서약서 관리 > 서약서 계획 관리 | /WEB-INF/jsp/cobz/oath/OathPlanRegist.jsp | /cobz/oathplan/regist.do, /cobz/oathplan/modify.do | OathPlanController.regist(), OathPlanController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPW_070502_03 | 서약서 계획 관리 상세 | 준법활동 관리 > 서약서 관리 > 서약서 계획 관리 | /WEB-INF/jsp/cobz/oath/OathPlanView.jsp | /cobz/oathplan/view.do | OathPlanController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /WEB-INF/jsp/cocm/com/Common.jsp | 공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등) | 606 | 공통 유틸(utils) · <EmptyState /> |
| /goPagination.do | 페이징 네비게이션 | 210 | <Pagination /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctnLine.do | 결재선 지정 영역 | 53 | <SanctnLine /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | 88 | <SanctnPanel /> |

## 3. 화면 상세 분석

### 3.1 [CPW_070502_01] 서약서 계획 관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070502_01 / 서약서 계획 관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathPlanList.jsp (104 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cobz/oathplan/list.do); OathPlanController.list → /cobz/oathplan/list.do; OathPlanController.search → /cobz/oathplan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 서약서 계획 관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 등록기간, 대상 구분, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cobz/oath/OathPlanList.jsp:L8-L54 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cobz/oath/OathPlanList.jsp:L61-L93 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/oath/OathPlanList.jsp:L94 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/oath/OathPlanList.jsp:L47-L56 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 등록기간 | srchBgnde | 날짜(달력) | N | - | YYYY-MM-DD | ${oathPlanVO.srchBgnde} | - | 검색 조건 · L13 |
| 2 | 기간(종료) | srchEndde | 날짜(달력) | N | - | YYYY-MM-DD | ${oathPlanVO.srchEndde} | - | 검색 조건 · L17 |
| 3 | 대상 구분 | srchTargetSe | 선택(콤보) | N | 전체 | - | ${oathPlanVO.srchTargetSe} | 공통코드 COM_908(대상 구분) | 검색 조건 · L24 |
| 4 | 상태 | sttusCdId | 선택(콤보) | N | 전체 | - | ${oathPlanVO.sttusCdId} | 공통코드 COM_024(업무상태[6단계]) | 검색 조건 · L30 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${oathPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L38 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${oathPlanVO.srchWrd} | - | 검색 조건 · L44 |
| 7 | 대상 구분 | targetSeNm | 출력(그리드) | - | - | - | ${list[].targetSeNm} | - | 목록 표 #1 L61 · 정렬키 TARGET_SE |
| 8 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L61 · 정렬키 PLAN_SJ |
| 9 | 제출 기간 | submitBgnde | 출력(그리드) | - | - | - | ${list[].submitBgnde} | - | 목록 표 #1 L61 · 정렬키 SUBMIT_BGNDE,SUBMIT_ENDDE |
| 10 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L61 · 정렬키 UPD_USER_NM |
| 11 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L61 · 정렬키 UPD_DE |
| 12 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L61 · 정렬키 STTUS_CD_ID |
| 13 | planId | planId | hidden | - | - | - | ${oathPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cobz/oathplan/search.do / goAction | 페이지 새로고침(목록 재조회) | cobz/oath/OathPlanList.jsp:L47 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/oathplan/regist.do / goAction | 페이지 이동(새로고침) | cobz/oath/OathPlanList.jsp:L56 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cobz/oathplan/view.do / fn_view | 페이지 이동(새로고침) | cobz/oath/OathPlanList.jsp:L61 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L82 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="oathPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTargetSe" queryKey="selectCodeList" paramVal="COM_908"> | 공통코드 COM_908(대상 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_908" /> + /api/codes/COM_908 | L24 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sttusCdId" queryKey="selectCodeList" paramVal="COM_024"> | 공통코드 COM_024(업무상태[6단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_024" /> + /api/codes/COM_024 | L30 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L13 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L47 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L94 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L73 |

화면 스크립트 함수: `fn_view()` L99

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| OathPlanList (/cobz/oathplan/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| OathPlanRegist (/cobz/oathplan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| OathPlanView (/cobz/oathplan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070502_01-001 | FN | 검색 조건(등록기간, 대상 구분, 상태, 검색구분, 검색어)으로 서약서 계획 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070502_01-002 | FN | '검색 결과 총 n 건' 목록에 대상 구분, 제목, 제출 기간, 등록자, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 대상 구분, 제목, 제출 기간, 등록자, 등록일, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070502_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathplan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070502_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/oathplan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070502_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_070502_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070502_01-007 | DT | 화면에서 사용하는 서버 요청 4건(/cobz/oathplan/list.do, /cobz/oathplan/search.do, /cobz/oathplan/regist.do, /cobz/oathplan/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070502_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_070502_02] 서약서 계획 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070502_02 / 서약서 계획 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathPlanRegist.jsp (469 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do, /sanctn/incSanctnLine.do |
| 진입 경로 | OathPlanController.regist → /cobz/oathplan/regist.do; OathPlanController.modify → /cobz/oathplan/modify.do |
| 호출 파라미터 | planId, sttusCdId |
| 화면 목적 | 관리부서 담당자가 서약서 계획 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 서약서 계획 대상부서 정보 / 서약서 계획 대상자 정보 | page-header 기준 영역 구분 | cobz/oath/OathPlanRegist.jsp |
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | 데이터: ${flist} | cobz/oath/OathPlanRegist.jsp:L34-L63 |
| 입력/표시 영역 — 표 #2 | 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간, 내용, 파일첨부 | 항목 8개 · 필수 6개 | cobz/oath/OathPlanRegist.jsp:L20-L122 |
| 목록 영역 — 표 #3 | 그리드(1개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/oath/OathPlanRegist.jsp:L141-L157 |
| 목록 영역 — 표 #4 | 그리드(3개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/oath/OathPlanRegist.jsp:L170-L186 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cobz/oath/OathPlanRegist.jsp:L117 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 지정 영역 | cobz/oath/OathPlanRegist.jsp:L13 |
| 버튼 영역 | 추가, 삭제, 목록, 임시저장, 결재요청, 엑셀업로드 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/oath/OathPlanRegist.jsp:L33-L167 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 양식종류 | kndCdNm | 출력(그리드) | - | - | - | ${flist[].kndCdNm} | - | 목록 표 #1 L34 |
| 2 | 양식 | formSj | 출력(그리드) | - | - | - | ${flist[].formSj} | - | 목록 표 #1 L34 |
| 3 | 항목 수 | itemCnt | 출력(그리드) | - | - | - | ${flist[].itemCnt} | - | 목록 표 #1 L34 |
| 4 | 삭제 | formId | 출력(그리드) | - | - | - | ${flist[].formId} | - | 목록 표 #1 L34 |
| 5 | 제목 | planSj | 텍스트 | Y | - | 최대 500 byte | ${oathPlanVO.planSj} | - | 입력 · 표 #2 L20 |
| 6 | 대상 구분 | targetSe | 라디오 | Y | - | - | ${oathPlanVO.targetSe} | 공통코드 COM_908(대상 구분) | 입력 · 표 #2 L20 |
| 7 | 직급 | clsfIdArr | 다중선택 | Y | - | - | ${oathPlanVO.clsfIdArr} | 코드조회: clsfList | 입력 · 표 #2 L20 |
| 8 | 업무담당자 | targetSeJobChrgCdIdArr | 다중선택 | Y | - | - | ${oathPlanVO.targetSeJobChrgCdIdArr} | 코드조회: chrgCodeList | 입력 · 표 #2 L20 |
| 9 | 제출 기간 | submitBgnde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${oathPlanVO.submitBgnde} | - | 입력 · 표 #2 L20 |
| 10 | 제출 기간 | submitEndde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${oathPlanVO.submitEndde} | - | 입력 · 표 #2 L20 |
| 11 | 내용 | planCn | 장문(textarea) | N | - | - | ${oathPlanVO.planCn} | - | 입력 · 표 #2 L20 |
| 12 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #2 L20 |
| 13 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L141 |
| 14 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L170 |
| 15 | 인원 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L170 |
| 16 | 대상자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L170 |
| 17 | planId | planId | hidden | - | - | - | ${oathPlanVO.planId} | - | 화면 간 전달 값 · L9 |
| 18 | sttusCdId | sttusCdId | hidden | - | - | - | ${oathPlanVO.sttusCdId} | - | 화면 간 전달 값 · L10 |
| 19 | formIdArr | formIdArr | hidden | - | - | - | ${oathPlanVO.formIdArr} | - | 화면 간 전달 값 · L52 |
| 20 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${oathPlanVO.histBgndtArr} | - | 화면 간 전달 값 · L53 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 양식 멀티 선택 팝업 | 팝업(window.open) | /cobz/oathform/popup/list.do / fn_goFindFormPopup | 팝업 표시 → 선택 값 콜백 반영 | cobz/oath/OathPlanRegist.jsp:L33, cobz/oath/OathPlanRegist.jsp:L310 |
| 2 | 삭제 | click | 삭제 | 스크립트 처리 | fn_delRow | 화면 내 처리 | cobz/oath/OathPlanRegist.jsp:L59, cobz/oath/OathPlanRegist.jsp:L355 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cobz/oathplan/list.do / goAction | 페이지 새로고침(목록 재조회) | cobz/oath/OathPlanRegist.jsp:L126 |
| 4 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cobz/oathplan/insert.do, /cobz/oathplan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/oath/OathPlanRegist.jsp:L127, cobz/oath/OathPlanRegist.jsp:L266 |
| 5 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cobz/oathplan/insert.do, /cobz/oathplan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/oath/OathPlanRegist.jsp:L128, cobz/oath/OathPlanRegist.jsp:L266 |
| 6 | 삭제 | click | 삭제 처리 | form submit(POST) | /cobz/oathplan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/oath/OathPlanRegist.jsp:L129 |
| 7 | 추가 | click | 추가 | 팝업(window.open) | goFindDeptPopup | 팝업 표시 → 선택 값 콜백 반영 | cobz/oath/OathPlanRegist.jsp:L137 |
| 8 | 엑셀업로드 | click | 엑셀업로드 | 스크립트 처리 | goDeptExcelUp | 화면 내 처리 | cobz/oath/OathPlanRegist.jsp:L138 |
| 9 | 추가 | click | 추가 | 팝업(window.open) | goFindUserPopup | 팝업 표시 → 선택 값 콜백 반영 | cobz/oath/OathPlanRegist.jsp:L166 |
| 10 | 엑셀업로드 | click | 엑셀업로드 | 스크립트 처리 | goUserExcelUp | 화면 내 처리 | cobz/oath/OathPlanRegist.jsp:L167 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty oathPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty oathPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty oathPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — !empty oathPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L129 |
| JSTL <c:forEach> | <c:forEach items="${flist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L50 |
| JSTL <c:forEach> | <c:forEach items="${flist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L402 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L420 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L445 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 39건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L26 |
| <form:form> | <form:form commandName="oathPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (planId, sttusCdId, formIdArr, histBgndtArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="targetSe" queryKey="selectCodeList" paramVal="COM_908"> | 공통코드 COM_908(대상 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_908" /> + /api/codes/COM_908 | L70 |
| 커스텀 태그 <ct:comm> | <ct:comm id="clsfIdArr" queryKey="com.tyli.cpms.cocm.com.CommonMapper.clsfList" paramVal=" | 코드 조회 콤보 | <CodeSelect query="clsfList" /> + 코드성 조회 API | L79 |
| 커스텀 태그 <ct:comm> | <ct:comm id="targetSeJobChrgCdIdArr" queryKey="com.tyli.cpms.cobz.jobchrg.JobChrgMapper.ch | 코드 조회 콤보 | <CodeSelect query="chrgCodeList" /> + 코드성 조회 API | L87 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 지정 영역) | <SanctnLine /> | L13 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L117 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="oathPlanVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(oathPlanVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L222 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L98 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L126 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> | L137 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L263 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L117 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L270 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L223 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L274 |

화면 스크립트 함수: `fn_preview()` L256 — 양식 미리보기 팝업, `fn_save()` L266, `fn_goFindFormPopup()` L310 — 양식 멀티 선택 팝업, `fn_setFormInfo()` L317 — 양식 선택, `fn_delRow()` L355 — 삭제, `fn_changeTarget()` L362, `fn_setFormInfoArray()` L399 — 양식 정보 Array fn_setFormInfo에 전달, `fn_setDeptInfoArray()` L417 — 대상부서 정보 Array fn_setDeptInfo에 전달, `fn_setDeptInfo()` L434 — 부서 멀티 선택, `fn_setUserInfoArray()` L442 — 대상자 정보 Array fn_setUserInfo에 전달, `fn_setUserInfo()` L461 — 사용자 정보 추가

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| OathFormPopupList (/cobz/oathform/popup/list.do) | 호출 | planId, sttusCdId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| OathPlanList (/cobz/oathplan/list.do) | 이동 | planId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cobz/oathplan/insert.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cobz/oathplan/update.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cobz/oathplan/delete.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| goFindDeptPopup | 호출 | 'M', 'fn_setDeptInfo', 'temp' | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| goFindUserPopup | 호출 | 'M', 'fn_setUserInfo', 'temp' | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| /file/fileUpload.do (/file/fileUpload.do) | 포함 | c:param | 서버 include(c:import) | React: <FileUpload /> |
| IncSanctnLine, IncSanctnLineBase (/sanctn/incSanctnLine.do) | 포함 | c:param | 서버 include(c:import) | React: <SanctnLine /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070502_02-001 | FN | '목록' 목록에 양식종류, 양식, 항목 수, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070502_02-002 | FN | 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간). | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070502_02-003 | FN | '목록' 목록에 부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070502_02-004 | FN | '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070502_02-005 | FN | [추가] 기능을 제공해야 한다 — 양식 멀티 선택 팝업 (/cobz/oathform/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070502_02-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제. | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070502_02-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathplan/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070502_02-008 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/oathplan/insert.do, /cobz/oathplan/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070502_02-009 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/oathplan/insert.do, /cobz/oathplan/update.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_070502_02-010 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/oathplan/delete.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_070502_02-011 | FN | [추가] 기능을 제공해야 한다 — 추가. | 유지 | 상 | ④-7 |
| REQ-FN-CPW_070502_02-012 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 유지 | 상 | ④-8 |
| REQ-FN-CPW_070502_02-013 | FN | [추가] 기능을 제공해야 한다 — 추가. | 유지 | 상 | ④-9 |
| REQ-FN-CPW_070502_02-014 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 유지 | 상 | ④-10 |
| REQ-UI-CPW_070502_02-015 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070502_02-016 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070502_02-017 | DT | 화면에서 사용하는 서버 요청 8건(/cobz/oathplan/regist.do, /cobz/oathplan/modify.do, /cobz/oathform/popup/list.do, /cobz/oathform/preview.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070502_02-018 | BR | 데이터 존재 여부에 따른 표시 조건에서만 [삭제] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (!empty oathPlanVO.planId). | 유지 | 상 | ④-6, ⑤, 6.1 |
| REQ-BR-CPW_070502_02-019 | BR | 필수 항목(제목, 대상 구분, 직급, 업무담당자, 제출 기간) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_070502_02-020 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070502_02-021 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [CPW_070502_03] 서약서 계획 관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070502_03 / 서약서 계획 관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathPlanView.jsp (234 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do, /sanctn/incSanctn.do |
| 진입 경로 | OathPlanController.view → /cobz/oathplan/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 서약서 계획 관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 서약서 계획 대상부서 정보 (총 n 건) / 서약서 계획 대상자 정보 (총 n 건) | page-header 기준 영역 구분 | cobz/oath/OathPlanView.jsp |
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | 데이터: ${flist} | cobz/oath/OathPlanView.jsp:L27-L54 |
| 입력/표시 영역 — 표 #2 | 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간, 상태, 내용, 파일첨부 | 항목 9개 · 필수 2개 | cobz/oath/OathPlanView.jsp:L12-L99 |
| 목록 영역 — 표 #3 | 그리드(1개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/oath/OathPlanView.jsp:L117-L133 |
| 목록 영역 — 표 #4 | 그리드(3개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/oath/OathPlanView.jsp:L141-L156 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/oath/OathPlanView.jsp:L93 |
| 포함 영역 | /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | cobz/oath/OathPlanView.jsp:L7 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/oath/OathPlanView.jsp:L103-L107 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 양식종류 | kndCdNm | 출력(그리드) | - | - | - | ${flist[].kndCdNm} | - | 목록 표 #1 L27 |
| 2 | 양식 | formSj | 출력(그리드) | - | - | - | ${flist[].formSj} | - | 목록 표 #1 L27 |
| 3 | 항목 수 | itemCnt | 출력(그리드) | - | - | - | ${flist[].itemCnt} | - | 목록 표 #1 L27 |
| 4 | 제목 | planSj | 표시(조회) | - | - | 최대 500 byte | ${oathPlanVO.planSj} | - | 출력 · 표 #2 L12 |
| 5 | 대상 구분 | targetSeNm | 표시(조회) | - | - | - | ${oathPlanVO.targetSeNm} | - | 출력 · 표 #2 L12 |
| 6 | 직급 | clsfNmStr | 표시(조회) | - | - | - | ${oathPlanVO.clsfNmStr} | - | 출력 · 표 #2 L12 |
| 7 | 업무담당자 | targetSeJobChrgCdNmStr | 표시(조회) | - | - | - | ${oathPlanVO.targetSeJobChrgCdNmStr} | - | 출력 · 표 #2 L12 |
| 8 | 제출 기간 | submitBgnde | 표시(조회) | - | - | date | ${oathPlanVO.submitBgnde} | - | 출력 · 표 #2 L12 |
| 9 | 제출 기간 | submitEndde | 표시(조회) | - | - | date | ${oathPlanVO.submitEndde} | - | 출력 · 표 #2 L12 |
| 10 | 상태 | sttusCdNm | 표시(조회) | - | - | - | ${oathPlanVO.sttusCdNm} | - | 출력 · 표 #2 L12 |
| 11 | 내용 | planCn | 장문(textarea) | - | - | - | ${oathPlanVO.planCn} | - | 출력 · 표 #2 L12 |
| 12 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L12 |
| 13 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L117 |
| 14 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L141 |
| 15 | 인원 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L141 |
| 16 | 대상자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L141 |
| 17 | formIdArr | formIdArr | hidden | - | - | - | ${oathPlanVO.formIdArr} | - | 화면 간 전달 값 · L44 |
| 18 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${oathPlanVO.histBgndtArr} | - | 화면 간 전달 값 · L45 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cobz/oathplan/list.do / goAction | 페이지 새로고침(목록 재조회) | cobz/oath/OathPlanView.jsp:L103 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/oathplan/regist.do / goAction | 페이지 이동(새로고침) | cobz/oath/OathPlanView.jsp:L104 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cobz/oathplan/modify.do / goAction | 페이지 이동(새로고침) | cobz/oath/OathPlanView.jsp:L106 |
| 4 | 삭제 | click | 삭제 처리 | form submit(POST) | /cobz/oathplan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/oath/OathPlanView.jsp:L107 |
| 5 | td | click | fn_preview('${r.formId}','${r.histBgndt}') | 팝업(window.open) | /cobz/oathform/preview.do / fn_preview | 팝업 표시 → 선택 값 콜백 반영 | cobz/oath/OathPlanView.jsp:L47 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${oathPlanVO.calBtn == true}"> | 조건부 표시 — oathPlanVO.calBtn == true | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L105 |
| JSTL <c:forEach> | <c:forEach items="${flist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L42 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L196 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L212 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="oathPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(결재 정보·결재 처리 영역) | <SanctnPanel /> | L7 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L93 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L185 |
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L103 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L182 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L188 |

화면 스크립트 함수: `fn_preview()` L175

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| OathPlanList (/cobz/oathplan/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| OathPlanRegist (/cobz/oathplan/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| OathPlanRegist (/cobz/oathplan/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cobz/oathplan/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| OathFormPreview (/cobz/oathform/preview.do) | 호출 | form 값 | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| IncSanctn, IncSanctnBase (/sanctn/incSanctn.do) | 포함 | c:param | 서버 include(c:import) | React: <SanctnPanel /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070502_03-001 | FN | '목록' 목록에 양식종류, 양식, 항목 수 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070502_03-002 | FN | 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간, 상태, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 직급, 업무담당자). | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070502_03-003 | FN | '목록' 목록에 부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070502_03-004 | FN | '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070502_03-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathplan/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070502_03-006 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/oathplan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070502_03-007 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/oathplan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070502_03-008 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/oathplan/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070502_03-009 | FN | td click 이벤트 시 fn_preview('${r.formId}','${r.histBgndt}') 처리를 수행해야 한다 (/cobz/oathform/preview.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_070502_03-010 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070502_03-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070502_03-012 | DT | 화면에서 사용하는 서버 요청 6건(/cobz/oathplan/view.do, /cobz/oathform/preview.do, /cobz/oathplan/delete.do, /cobz/oathplan/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070502_03-013 | BR | 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathPlanVO.calBtn == true). | 유지 | 상 | ④-3, ⑤, 6.1 |
| REQ-SC-CPW_070502_03-014 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_070502_01 | /cobz/oathplan/list.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathPlanList | OathPlanController.list (GenericController) | 목록 조회 |
| 2 | CPW_070502_01 | /cobz/oathplan/search.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathPlanList | OathPlanController.search (GenericController) | 목록 조회 |
| 3 | CPW_070502_01 | /cobz/oathplan/regist.do | POST | form submit(POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathPlanRegist | OathPlanController.regist (GenericController) | 등록 화면 |
| 4 | CPW_070502_01 | /cobz/oathplan/view.do | POST | form submit(POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathPlanView | OathPlanController.view (GenericController) | 상세 조회 |
| 5 | CPW_070502_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPW_070502_02 | /cobz/oathplan/regist.do | POST | 화면 진입(GET/POST) | planSj, targetSe, clsfIdArr, targetSeJobChrgCdIdArr, submitBgnde, submitEndde, planCn, 첨부파일 | ModelAndView → OathPlanRegist | OathPlanController.regist (GenericController) | 등록 화면 |
| 7 | CPW_070502_02 | /cobz/oathplan/modify.do | POST | 화면 진입(GET/POST) | planSj, targetSe, clsfIdArr, targetSeJobChrgCdIdArr, submitBgnde, submitEndde, planCn, 첨부파일 | ModelAndView → OathPlanRegist | OathPlanController.modify (GenericController) | 수정 화면 |
| 8 | CPW_070502_02 | /cobz/oathform/popup/list.do | POST | 팝업(window.open) | - | ModelAndView → OathFormPopupList | OathFormController.popupList | 목록 조회 |
| 9 | CPW_070502_02 | /cobz/oathform/preview.do | POST | 팝업(window.open) | - | ModelAndView → OathFormPreview | OathFormController.preview | 상세 조회 |
| 10 | CPW_070502_02 | /cobz/oathplan/delete.do | POST | form submit(POST) | planSj, targetSe, clsfIdArr, targetSeJobChrgCdIdArr, submitBgnde, submitEndde, planCn, 첨부파일 | redirect / ModelAndView | OathPlanController.delete (GenericController) | 삭제 처리 |
| 11 | CPW_070502_02 | /cobz/oathplan/insert.do | POST | form submit(POST) | planSj, targetSe, clsfIdArr, targetSeJobChrgCdIdArr, submitBgnde, submitEndde, planCn, 첨부파일 | redirect / ModelAndView | OathPlanController.insert (GenericController) | 등록 처리 |
| 12 | CPW_070502_02 | /cobz/oathplan/list.do | POST | form submit(POST) | planSj, targetSe, clsfIdArr, targetSeJobChrgCdIdArr, submitBgnde, submitEndde, planCn, 첨부파일 | ModelAndView → OathPlanList | OathPlanController.list (GenericController) | 목록 조회 |
| 13 | CPW_070502_02 | /cobz/oathplan/update.do | POST | form submit(POST) | planSj, targetSe, clsfIdArr, targetSeJobChrgCdIdArr, submitBgnde, submitEndde, planCn, 첨부파일 | redirect / ModelAndView | OathPlanController.update (GenericController) | 수정 처리 |
| 14 | CPW_070502_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 업로드 |
| 15 | CPW_070502_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 16 | CPW_070502_03 | /cobz/oathplan/view.do | POST | 화면 진입(GET/POST) | planSj, targetSeNm, clsfNmStr, targetSeJobChrgCdNmStr, submitBgnde, submitEndde, sttusCdNm, planCn 외 1 | ModelAndView → OathPlanView | OathPlanController.view (GenericController) | 상세 조회 |
| 17 | CPW_070502_03 | /cobz/oathform/preview.do | POST | 팝업(window.open) | - | ModelAndView → OathFormPreview | OathFormController.preview | 상세 조회 |
| 18 | CPW_070502_03 | /cobz/oathplan/delete.do | POST | form submit(POST) | planSj, targetSeNm, clsfNmStr, targetSeJobChrgCdNmStr, submitBgnde, submitEndde, sttusCdNm, planCn 외 1 | redirect / ModelAndView | OathPlanController.delete (GenericController) | 삭제 처리 |
| 19 | CPW_070502_03 | /cobz/oathplan/list.do | POST | form submit(POST) | planSj, targetSeNm, clsfNmStr, targetSeJobChrgCdNmStr, submitBgnde, submitEndde, sttusCdNm, planCn 외 1 | ModelAndView → OathPlanList | OathPlanController.list (GenericController) | 목록 조회 |
| 20 | CPW_070502_03 | /cobz/oathplan/modify.do | POST | form submit(POST) | planSj, targetSeNm, clsfNmStr, targetSeJobChrgCdNmStr, submitBgnde, submitEndde, sttusCdNm, planCn 외 1 | ModelAndView → OathPlanRegist | OathPlanController.modify (GenericController) | 수정 화면 |
| 21 | CPW_070502_03 | /cobz/oathplan/regist.do | POST | form submit(POST) | planSj, targetSeNm, clsfNmStr, targetSeJobChrgCdNmStr, submitBgnde, submitEndde, sttusCdNm, planCn 외 1 | ModelAndView → OathPlanRegist | OathPlanController.regist (GenericController) | 등록 화면 |
| 22 | CPW_070502_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 23 | CPW_070502_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_070502_01 | list, oathPlanVO | /api/cobz/oathplan | GET | ?srchBgnde&srchEndde&srchTargetSe&sttusCdId&srchTy&pageNo&pageSize&sort | { items: [targetSeNm, planSj, submitBgnde, updUserNm, updDe, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070502_02 | dlist, flist, oathPlanVO, registFlag, ulist, vo | /api/cobz/oathplan/{planId} | GET | path: planId | { oathPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_02 | /cobz/oathform/popup/list.do | /api/cobz/oathform/popup | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070502_02 | /cobz/oathform/preview.do | /api/cobz/oathform/preview | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_02 | /cobz/oathplan/delete.do | /api/cobz/oathplan/{planId} | DELETE | path: planId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_02 | /cobz/oathplan/insert.do | /api/cobz/oathplan | POST | OathPlanRegistReq(JSON) | { planId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_02 | /cobz/oathplan/update.do | /api/cobz/oathplan/{planId} | PUT | OathPlanRegistReq(JSON) | { planId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_03 | dlist, flist, oathPlanVO, ulist, vo | /api/cobz/oathplan/{planId} | GET | path: planId | { oathPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_03 | /cobz/oathform/preview.do | /api/cobz/oathform/preview | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070502_03 | /cobz/oathplan/delete.do | /api/cobz/oathplan/{planId} | DELETE | path: planId | 204 No Content | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_908 | 대상 구분 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_908 | TanStack Query, 세션 동안 유지(제안) |
| COM_024 | 업무상태[6단계] | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_024 | TanStack Query, 세션 동안 유지(제안) |
| com.tyli.cpms.cocm.com.CommonMapper.clsfList | 코드성 목록 조회(clsfList) | <ct:comm queryKey> 커스텀 태그 조회 | /api/codes/query/clsfList | TanStack Query, 세션 동안 유지(제안) |
| com.tyli.cpms.cobz.jobchrg.JobChrgMapper.chrgCodeList | 코드성 목록 조회(chrgCodeList) | <ct:comm queryKey> 커스텀 태그 조회 | /api/codes/query/chrgCodeList | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_070502_02 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070502_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 3본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPW_070502_01 | CPW_070502_02 | CPW_070502_03 | 비고 |
|---|---|---|---|---|---|
| TB_COBZ_OATH_PLAN | 서약서 계획 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_OATH_PLAN_CLSF | 서약서 계획 대상직급 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_OATH_PLAN_DEPT | 서약서 계획 대상 부서 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_OATH_PLAN_FORM | 서약서 계획 양식 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_OATH_PLAN_JOB_CHRG | 서약서 계획 대상 업무담당자 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_OATH_PLAN_USER | 서약서 계획 대상자 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_JOBCHRG | 업무담당자관리 | R | R | R |  |
| TB_COBZ_JOBCHRG_CODE | 업무담당자구분관리 | R | R | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R | R | R |  |
| TB_COBZ_OATH_FORM_HIST | 서약서 양식 이력 | R | R | R |  |
| TB_COBZ_OATH_FORM_ITEM_HIST | 서약서 양식 항목 이력 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_CLSF | 직급 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_070502_01 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanMapper.xml |
| CPW_070502_01 | OathPlanController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070502_01 | OathPlanController | OathPlanAllUserServiceImpl | OathPlanAllUserMapper | cobz/oath/OathPlanAllUserMapper.xml |
| CPW_070502_01 | OathPlanController | OathPlanDeptServiceImpl | OathPlanDeptMapper | cobz/oath/OathPlanDeptMapper.xml |
| CPW_070502_01 | OathPlanController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |
| CPW_070502_01 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanClsfMapper.xml |
| CPW_070502_01 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanJobChrgMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanAllUserServiceImpl | OathPlanAllUserMapper | cobz/oath/OathPlanAllUserMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanDeptServiceImpl | OathPlanDeptMapper | cobz/oath/OathPlanDeptMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanClsfMapper.xml |
| CPW_070502_02 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanJobChrgMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanAllUserServiceImpl | OathPlanAllUserMapper | cobz/oath/OathPlanAllUserMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanDeptServiceImpl | OathPlanDeptMapper | cobz/oath/OathPlanDeptMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanClsfMapper.xml |
| CPW_070502_03 | OathPlanController | OathPlanServiceImpl | OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | cobz/oath/OathPlanJobChrgMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cobz/oathplan | ?srchBgnde&srchEndde&srchTargetSe&sttusCdId&srchTy&pageNo&pageSize&sort | OathPlanController.list → OathPlanServiceImpl → OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | { items: [targetSeNm, planSj, submitBgnde, updUserNm, updDe, sttusCdNm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathplan/{planId} | path: planId | OathPlanController.delete → OathPlanServiceImpl → OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathform/popup | 검색 조건 쿼리 | OathFormController.popupList → OathFormServiceImpl → OathFormMapper, OathFormItemMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathform/preview | - | OathFormController.preview → OathFormServiceImpl → OathFormMapper, OathFormItemMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathplan | OathPlanRegistReq(JSON) | OathPlanController.insert → OathPlanServiceImpl → OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | { planId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathplan/{planId} | OathPlanRegistReq(JSON) | OathPlanController.update → OathPlanServiceImpl → OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper | { planId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_070502_02 | 데이터 존재 여부에 따른 표시: !empty oathPlanVO.planId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L129 |
| BR-002 | CPW_070502_03 | 조건부 표시: oathPlanVO.calBtn == true 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/oath/OathPlanView.jsp:L106 |
| BR-003 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L55 |
| BR-004 | 전 화면 | insertPlanForm() — 서약서 양식 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L175 |
| BR-005 | 전 화면 | insertPlanDept() — 대상구분:대상부서(COM_908_002) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L188 |
| BR-006 | 전 화면 | insertPlanUser() — 대상구분:대상자(COM_908_003) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L206 |
| BR-007 | 전 화면 | insertPlanClsf() — 대상구분:직급(COM_908_004) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L224 |
| BR-008 | 전 화면 | insertPlanJobChrg() — 대상구분:업무담당자(COM_908_005) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L241 |
| BR-009 | 전 화면 | deletePlanCom() — 삭제 : 서약서 양식, 대상구분 해당자 | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanServiceImpl.java:L259 |
| BR-010 | 전 화면 | trsmTargetArr() — 알림 대상자 IdArr | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanAllUserServiceImpl.java:L21 |
| BR-011 | 전 화면 | trsmTargetArr() — 알림 대상자 IdArr | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanDeptServiceImpl.java:L21 |
| BR-012 | 전 화면 | trsmTargetArr() — 알림 대상자 IdArr | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanUserServiceImpl.java:L21 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 제목(planSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L20 |
| 계획 양식(목록(표)) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L20 |
| 대상 구분(targetSe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L20 |
| 직급(clsfIdArr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L20 |
| 업무담당자(targetSeJobChrgCdIdArr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L20 |
| 제출 기간(submitBgnde,submitEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/oath/OathPlanRegist.jsp:L20 |
| $("input[name='formIdArr']").get(0) == null | 스크립트 검증 | 양식을 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/oath/OathPlanRegist.jsp:L273 |
| sttusCheck && targetSe == "COM_908_002" && $("#deptList #liN | 스크립트 검증 | 대상부서를 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/oath/OathPlanRegist.jsp:L278 |
| sttusCheck && targetSe == "COM_908_003" && $("#tbodyUser #ro | 스크립트 검증 | 대상자를 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/oath/OathPlanRegist.jsp:L282 |
| sttusCheck && targetSe == "COM_908_004" && $("#clsfIdArr").v | 스크립트 검증 | 직급을 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/oath/OathPlanRegist.jsp:L286 |
| sttusCheck && targetSe == "COM_908_005" && $("#targetSeJobCh | 스크립트 검증 | 업무담당자를 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/oath/OathPlanRegist.jsp:L290 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 양식을 선택해주세요 | alert() → Toast | cobz/oath/OathPlanRegist.jsp:L274 |
| MSG-002 | 알림 | 대상부서를 선택해주세요 | alert() → Toast | cobz/oath/OathPlanRegist.jsp:L279 |
| MSG-003 | 알림 | 대상자를 선택해주세요 | alert() → Toast | cobz/oath/OathPlanRegist.jsp:L283 |
| MSG-004 | 알림 | 직급을 선택해주세요 | alert() → Toast | cobz/oath/OathPlanRegist.jsp:L287 |
| MSG-005 | 알림 | 업무담당자를 선택해주세요 | alert() → Toast | cobz/oath/OathPlanRegist.jsp:L291 |
| MSG-006 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cobz/oath/OathPlanRegist.jsp:L300 |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 서약서계획관리 목록 (/cobz/oathplan/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070502_01 |
| 서약서계획관리 검색 (/cobz/oathplan/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070502_02 |
| 서약서계획관리 상세조회 (/cobz/oathplan/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070502_03 |
| 서약서계획관리 등록화면 (/cobz/oathplan/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_070502_04 |
| 서약서계획관리 수정화면 (/cobz/oathplan/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_070502_05 |
| 서약서계획관리 입력처리 (/cobz/oathplan/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070502_06 |
| 서약서계획관리 수정처리 (/cobz/oathplan/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070502_07 |
| 서약서계획관리 삭제처리 (/cobz/oathplan/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_070502_08 |
| [삭제] 버튼 (CPW_070502_02) | X | 조건부 | 조건부 | JSP <c:if> !empty oathPlanVO.planId | cobz/oath/OathPlanRegist.jsp:L129 |
| [수정] 버튼 (CPW_070502_03) | X | 조건부 | 조건부 | JSP <c:if> oathPlanVO.calBtn == true | cobz/oath/OathPlanView.jsp:L106 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 28곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: formIdArr, histBgndtArr, planId, sttusCdId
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
| CPW_070502_01 | /cobz/oathplan/list.do, /cobz/oathplan/search.do | /cobz/oathplan | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070502_02 | /cobz/oathplan/regist.do, /cobz/oathplan/modify.do | /cobz/oathplan/new , /cobz/oathplan/:planId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070502_03 | /cobz/oathplan/view.do | /cobz/oathplan/:planId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_070502_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_070502_01, CPW_070502_02, CPW_070502_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_070502_01 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CPW_070502_01, CPW_070502_02 |  |
| 공통 | <DatePicker /> | Zebra Datepicker | CPW_070502_01, CPW_070502_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_070502_01, CPW_070502_02, CPW_070502_03 |  |
| 공통 | <ConfirmModal /> | confirm() | CPW_070502_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_070502_02 |  |
| 공통 | <SanctnLine /> | c:import /sanctn/incSanctnLine.do | CPW_070502_02 |  |
| 공통 | <UserFindModal /> | goFindUserPopup (FindUserPopup.jsp) | CPW_070502_02 |  |
| 공통 | <DeptFindModal /> | goFindDeptPopup (FindDeptPopup.jsp) | CPW_070502_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_070502_03 |  |
| 공통 | <SanctnPanel /> | c:import /sanctn/incSanctn.do | CPW_070502_03 |  |
| 업무 | <OathPlanList /> | cobz/oath/OathPlanList.jsp | CPW_070502_01 | 목록 |
| 업무 | <OathPlanRegist /> | cobz/oath/OathPlanRegist.jsp | CPW_070502_02 | 등록·수정 |
| 업무 | <OathPlanView /> | cobz/oath/OathPlanView.jsp | CPW_070502_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_070502_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_070502_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_070502_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-004 | CPW_070502_02 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-005 | CPW_070502_02 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-006 | CPW_070502_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-007 | CPW_070502_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-008 | CPW_070502_03 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-009 | CPW_070502_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| RSK-005 | 전자결재 연계(결재선·결재 처리·sanctnAfterCall 상태 갱신) 전환 누락 | 상 | 중 | 공통 결재 컴포넌트·API 선행 개발, 상태 흐름 회귀 테스트 |  |
| RSK-006 | 첨부파일 업로드/다운로드 호환(기존 파일 경로·권한) | 중 | 중 | 파일 API 공통화, 기존 첨부 데이터 다운로드 검증 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_070502_01, CPW_070502_02, CPW_070502_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_070502_01 | REQ-FN-CPW_070502_01-001 — 검색 조건(등록기간, 대상 구분, 상태, 검색구분, 검색어)으로 서약서 계획 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_01 | REQ-FN-CPW_070502_01-002 — '검색 결과 총 n 건' 목록에 대상 구분, 제목, 제출 기간, 등록자, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 대상 구분, 제목, 제출 기간, 등록자, 등 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_01 | REQ-FN-CPW_070502_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathplan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_01 | REQ-FN-CPW_070502_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/oathplan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_01 | REQ-FN-CPW_070502_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_01 | REQ-SC-CPW_070502_01-008 — 버튼유형(COM_020) 권한에 따라 [신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-001 — '목록' 목록에 양식종류, 양식, 항목 수, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-002 — 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 제목, 계획 양식, 대상 구분, 직급, 업무담 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-003 — '목록' 목록에 부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-004 — '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-005 — [추가] 기능을 제공해야 한다 — 양식 멀티 선택 팝업 (/cobz/oathform/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-006 — [삭제] 기능을 제공해야 한다 — 삭제. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathplan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-008 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/oathplan/insert.do, /cobz/oathplan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-009 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/oathplan/insert.do, /cobz/oathplan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-010 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/oathplan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-011 — [추가] 기능을 제공해야 한다 — 추가. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-012 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-013 — [추가] 기능을 제공해야 한다 — 추가. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-014 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-BR-CPW_070502_02-018 — 데이터 존재 여부에 따른 표시 조건에서만 [삭제] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (!empty oathPlanVO.planId). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-BR-CPW_070502_02-019 — 필수 항목(제목, 대상 구분, 직급, 업무담당자, 제출 기간) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-SC-CPW_070502_02-020 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_02 | REQ-FN-CPW_070502_02-021 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-001 — '목록' 목록에 양식종류, 양식, 항목 수 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-002 — 제목, 계획 양식, 대상 구분, 직급, 업무담당자, 제출 기간, 상태, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 직급, 업무담당자). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-003 — '목록' 목록에 부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-004 — '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathplan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-006 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/oathplan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-007 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/oathplan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-008 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/oathplan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-FN-CPW_070502_03-009 — td click 이벤트 시 fn_preview('${r.formId}','${r.histBgndt}') 처리를 수행해야 한다 (/cobz/oathform/pre | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-BR-CPW_070502_03-013 — 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathPlanVO.calBtn == true). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070502_03 | REQ-SC-CPW_070502_03-014 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

