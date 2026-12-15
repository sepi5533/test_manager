# JSP → React 전환 요구사항 정의서 — COM_030203 배치결과 현황

> 근거: `blueit/docs/screen_analize.pdf` 4.3 시스템 관리(시스템관리) No.19 · 메뉴 ID COM_030203 · 진입 URL `/cosy/batch/sttus/list.do`  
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
| 포함 범위 | COM_030203 메뉴(시스템 관리 > 배치관리 > 배치결과 현황) 화면 JSP 5본: BatchSttusList, BatchSttusView, BatchResultList, BatchResultPopupView, BatchResultView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 배치 결과상태 | 공통코드 COM_057 — 성공, 실패 |
| 배치 실행구분 | 공통코드 COM_053 — 매번, 일회 |
| 배치 실행주기 | 공통코드 COM_055 — 분단위, 시간단위, 일단위, 주단위, 월단위, 년단위 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_030203_01 | 배치결과 현황 목록 | 시스템 관리 > 배치관리 > 배치결과 현황 | /WEB-INF/jsp/cosy/batch/BatchSttusList.jsp | /cosy/batch/sttus/list.do, /cosy/batch/sttus/search.do | BatchSttusController.list(), BatchSttusController.list() | 목록 | N | 유지 | 상 | 하 |  |
| COM_030203_02 | 배치결과 현황 상세 | 시스템 관리 > 배치관리 > 배치결과 현황 | /WEB-INF/jsp/cosy/batch/BatchSttusView.jsp | /cosy/batch/sttus/view.do | BatchSttusController.view() | 상세 | N | 유지 | 상 | 하 |  |
| COM_030203_03 | 배치결과 현황 목록 | 시스템 관리 > 배치관리 > 배치결과 현황 | /WEB-INF/jsp/cosy/batch/BatchResultList.jsp | /cosy/batch/result/list.do, /cosy/batch/result/search.do | BatchResultController.list(), BatchResultController.list() | 목록 | N | 유지 | 상 | 하 |  |
| COM_030203_04 | 배치결과 현황 팝업 | 시스템 관리 > 배치관리 > 배치결과 현황 | /WEB-INF/jsp/cosy/batch/BatchResultPopupView.jsp | /cosy/batch/result/popup/view.do | BatchResultController.popubView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| COM_030203_05 | 배치결과 현황 상세 | 시스템 관리 > 배치관리 > 배치결과 현황 | /WEB-INF/jsp/cosy/batch/BatchResultView.jsp | /cosy/batch/result/view.do | BatchResultController.view() | 상세 | N | 유지 | 상 | 하 |  |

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
| /WEB-INF/jsp/cosy/batch/IncBatchResultView.jsp | 업무 공통 조각 화면(IncBatchResultView) | 2 | <IncBatchResultView /> |

## 3. 화면 상세 분석

### 3.1 [COM_030203_01] 배치결과 현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030203_01 / 배치결과 현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchSttusList.jsp (136 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cosy/batch/sttus/list.do); BatchSttusController.list → /cosy/batch/sttus/list.do; BatchSttusController.list → /cosy/batch/sttus/search.do |
| 호출 파라미터 | batchId, resultSn, jobSn |
| 화면 목적 | 시스템 관리자가 배치결과 현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 배치일자, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cosy/batch/BatchSttusList.jsp:L10-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.batchId}', '${r.resultSn}', '${r.jobSn}'); | cosy/batch/BatchSttusList.jsp:L42-L110 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/batch/BatchSttusList.jsp:L111 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchSttusList.jsp:L36 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 배치일자 | srchDe | 날짜 | N | - | date | ${batchResultVO.srchDe} | - | 검색 조건 · L15 |
| 2 | 상태 | resultSttusCdId | 선택(콤보) | N | 전체 | - | ${batchResultVO.resultSttusCdId} | 공통코드 COM_057(배치 결과상태) | 검색 조건 · L21 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 배치ID | - | ${batchResultVO.srchTy} | 고정 옵션 | 검색 조건 · L27 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${batchResultVO.srchWrd} | - | 검색 조건 · L33 |
| 5 | 배치ID | batchId | 출력(그리드) | - | - | - | ${list[].batchId} | - | 목록 표 #1 L42 · 정렬키 BATCH_ID |
| 6 | 배치명 | batchNm | 출력(그리드) | - | - | - | ${list[].batchNm} | - | 목록 표 #1 L42 · 정렬키 BATCH_NM |
| 7 | 배치방법 | jobMethodCdNm | 출력(그리드) | - | - | - | ${list[].jobMethodCdNm} | - | 목록 표 #1 L42 · 정렬키 JOB_METHOD_CD_NM |
| 8 | 실행주기 | jobSeCdNm | 출력(그리드) | - | - | - | ${list[].jobSeCdNm} | - | 목록 표 #1 L42 · 정렬키 JOB_SE_CD_NM |
| 9 | 사용여부 | jobSeCdId | 출력(그리드) | - | - | - | ${list[].jobSeCdId} | - | 목록 표 #1 L42 · 정렬키 USE_AT |
| 10 | 상태 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L42 · 정렬키 RESULT_STTUS_CD_NM |
| 11 | batchId | batchId | hidden | - | - | - | ${batchResultVO.batchId} | - | 화면 간 전달 값 · L6 |
| 12 | resultSn | resultSn | hidden | - | - | - | ${batchResultVO.resultSn} | - | 화면 간 전달 값 · L7 |
| 13 | jobSn | jobSn | hidden | - | - | - | ${batchResultVO.jobSn} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/batch/sttus/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/batch/BatchSttusList.jsp:L36 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/batch/sttus/view.do / fn_view | 페이지 이동(새로고침) | cosy/batch/BatchSttusList.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.jobSeCdId == 'COM_053_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobSeCdId == 'COM_053_001'(매번) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L69 |
| JSTL <c:if> | <c:if test="${r.jobSeCdId == 'COM_053_002'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobSeCdId == 'COM_053_002'(일회) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L72 |
| JSTL <c:if> | <c:if test="${r.jobCycleCdId == 'COM_055_004'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobCycleCdId == 'COM_055_004'(주단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L76 |
| JSTL <c:if> | <c:if test="${r.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobCycleCdId == 'COM_055_006'(년단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L89 |
| JSTL <c:if> | <c:if test="${r.jobCycleCdId == 'COM_055_005' \|\| r.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobCycleCdId == 'COM_055_005'(월단위) \|\| r.jobCycleCdId == 'COM_055_006'(년단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L93 |
| JSTL <c:if> | <c:if test="${r.jobCycleCdId != 'COM_055_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobCycleCdId != 'COM_055_001'(분단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L97 |
| JSTL <c:if> | <c:if test="${r.jobCycleCdId != 'COM_055_002'}"> | 업무 상태(코드)에 따른 표시 분기 — r.jobCycleCdId != 'COM_055_002'(시간단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L101 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '0'}"> | 조건부 표시 — r.jobWeek == '0' | 삼항 연산자/switch 렌더링 | L78 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '1'}"> | 조건부 표시 — r.jobWeek == '1' | 삼항 연산자/switch 렌더링 | L79 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '2'}"> | 조건부 표시 — r.jobWeek == '2' | 삼항 연산자/switch 렌더링 | L80 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '3'}"> | 조건부 표시 — r.jobWeek == '3' | 삼항 연산자/switch 렌더링 | L81 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '4'}"> | 조건부 표시 — r.jobWeek == '4' | 삼항 연산자/switch 렌더링 | L82 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '5'}"> | 조건부 표시 — r.jobWeek == '5' | 삼항 연산자/switch 렌더링 | L83 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '6'}"> | 조건부 표시 — r.jobWeek == '6' | 삼항 연산자/switch 렌더링 | L84 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L64 |
| <spring:message> | 다국어 메시지 키 26건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L12 |
| <form:form> | <form:form commandName="batchResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (batchId, resultSn, jobSn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultSttusCdId" queryKey="selectCodeList" paramVal="COM_057"> | 공통코드 COM_057(배치 결과상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_057" /> + /api/codes/COM_057 | L21 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L111 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L36 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L111 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L55 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L15 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L117 |

화면 스크립트 함수: `fn_view()` L128

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BatchSttusView (/cosy/batch/sttus/view.do) | 이동 | batchId, resultSn, jobSn | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030203_01-001 | FN | 검색 조건(배치일자, 상태, 검색구분, 검색어)으로 배치결과 현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_030203_01-002 | FN | '검색 결과 총 n 건' 목록에 배치ID, 배치명, 배치방법, 실행주기, 사용여부, 상태 컬럼을 표시해야 한다 (정렬: 배치ID, 배치명, 배치방법, 실행주기, 사용여부, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030203_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/sttus/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030203_01-004 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-COM_030203_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_030203_01-006 | DT | 화면에서 사용하는 서버 요청 4건(/cosy/batch/sttus/list.do, /cosy/batch/sttus/search.do, /goPagination.do, /cosy/batch/sttus/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_030203_01-007 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(7건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-COM_030203_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [COM_030203_02] 배치결과 현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030203_02 / 배치결과 현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchSttusView.jsp (133 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | BatchSttusController.view → /cosy/batch/sttus/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 배치결과 현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(7개 컬럼) | 행 클릭: fn_view('${r.batchId}', '${r.resultSn}'); | cosy/batch/BatchSttusView.jsp:L85-L119 |
| 입력/표시 영역 — 표 #1 | 배치명, 배치설명, 실행주기, 배치구분, 배치방법, 사용여부 | 항목 6개 | cosy/batch/BatchSttusView.jsp:L8-L76 |
| 버튼 영역 | 목록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchSttusView.jsp:L79 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 배치ID | batchId | 출력(그리드) | - | - | - | ${slist[].batchId} | - | 목록 표 #2 L85 |
| 2 | 배치명 | batchNm | 출력(그리드) | - | - | - | ${slist[].batchNm} | - | 목록 표 #2 L85 |
| 3 | 시작일시 | batchBgndt | 출력(그리드) | - | - | - | ${slist[].batchBgndt} | - | 목록 표 #2 L85 |
| 4 | 종료일시 | batchEnddt | 출력(그리드) | - | - | - | ${slist[].batchEnddt} | - | 목록 표 #2 L85 |
| 5 | 수행방법 | batchExcCdNm | 출력(그리드) | - | - | - | ${slist[].batchExcCdNm} | - | 목록 표 #2 L85 |
| 6 | 상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${slist[].resultSttusCdNm} | - | 목록 표 #2 L85 |
| 7 | 배치결과 | resultMsg | 출력(그리드) | - | - | - | ${slist[].resultMsg} | - | 목록 표 #2 L85 |
| 8 | 배치명 | batchId | 표시(조회) | - | - | - | ${batchVO.batchId} | - | 출력 · 표 #1 L8 |
| 9 | 배치명 | batchNm | 표시(조회) | - | - | - | ${batchVO.batchNm} | - | 출력 · 표 #1 L8 |
| 10 | 배치설명 | batchDc | 표시(조회) | - | - | - | ${batchVO.batchDc} | - | 출력 · 표 #1 L8 |
| 11 | 실행주기 | jobSeCdNm | 표시(조회) | - | - | - | ${batchVO.jobSeCdNm} | - | 출력 · 표 #1 L8 |
| 12 | 실행주기 | jobSeCdId | 표시(조회) | - | - | - | ${batchVO.jobSeCdId} | - | 출력 · 표 #1 L8 |
| 13 | 실행주기 | jobCycleCdNm | 표시(조회) | - | - | - | ${batchVO.jobCycleCdNm} | - | 출력 · 표 #1 L8 |
| 14 | 실행주기 | jobDe | 표시(조회) | - | - | date | ${batchVO.jobDe} | - | 출력 · 표 #1 L8 |
| 15 | 실행주기 | jobCycleCdId | 표시(조회) | - | - | - | ${batchVO.jobCycleCdId} | - | 출력 · 표 #1 L8 |
| 16 | 실행주기 | jobWeek | 표시(조회) | - | - | - | ${batchVO.jobWeek} | - | 출력 · 표 #1 L8 |
| 17 | 실행주기 | jobMonth | 표시(조회) | - | - | - | ${batchVO.jobMonth} | - | 출력 · 표 #1 L8 |
| 18 | 실행주기 | jobDay | 표시(조회) | - | - | - | ${batchVO.jobDay} | - | 출력 · 표 #1 L8 |
| 19 | 실행주기 | jobHour | 표시(조회) | - | - | - | ${batchVO.jobHour} | - | 출력 · 표 #1 L8 |
| 20 | 실행주기 | jobMinute | 표시(조회) | - | - | - | ${batchVO.jobMinute} | - | 출력 · 표 #1 L8 |
| 21 | 배치구분 | batchSeCdNm | 표시(조회) | - | - | - | ${batchVO.batchSeCdNm} | - | 출력 · 표 #1 L8 |
| 22 | 배치구분 | scenNm | 표시(조회) | - | - | - | ${batchVO.scenNm} | - | 출력 · 표 #1 L8 |
| 23 | 배치방법 | jobMethodCdNm | 표시(조회) | - | - | - | ${batchVO.jobMethodCdNm} | - | 출력 · 표 #1 L8 |
| 24 | 사용여부 | useAt | 표시(조회) | - | - | - | ${batchVO.useAt} | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cosy/batch/sttus/search.do / goSrchList | 화면 내 처리 | cosy/batch/BatchSttusView.jsp:L79 |
| 2 | 목록 행(표 #2) | click | 행 선택 → 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cosy/batch/result/popup/view.do / fn_view | 화면 내 처리 | cosy/batch/BatchSttusView.jsp:L85 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${batchVO.jobSeCdId == 'COM_053_001'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobSeCdId == 'COM_053_001'(매번) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L26 |
| JSTL <c:if> | <c:if test="${batchVO.jobSeCdId == 'COM_053_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobSeCdId == 'COM_053_002'(일회) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L28 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId == 'COM_055_004'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_004'(주단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_006'(년단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L45 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId == 'COM_055_005' \|\| batchVO.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_005'(월단위) \|\| batchVO.jobCycleCdId == 'COM_055_006'(년단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L49 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId != 'COM_055_001'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId != 'COM_055_001'(분단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L53 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId != 'COM_055_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId != 'COM_055_002'(시간단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L57 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '0'}"> | 조건부 표시 — batchVO.jobWeek == '0' | 삼항 연산자/switch 렌더링 | L34 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '1'}"> | 조건부 표시 — batchVO.jobWeek == '1' | 삼항 연산자/switch 렌더링 | L35 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '2'}"> | 조건부 표시 — batchVO.jobWeek == '2' | 삼항 연산자/switch 렌더링 | L36 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '3'}"> | 조건부 표시 — batchVO.jobWeek == '3' | 삼항 연산자/switch 렌더링 | L37 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '4'}"> | 조건부 표시 — batchVO.jobWeek == '4' | 삼항 연산자/switch 렌더링 | L38 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '5'}"> | 조건부 표시 — batchVO.jobWeek == '5' | 삼항 연산자/switch 렌더링 | L39 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobWeek == '6'}"> | 조건부 표시 — batchVO.jobWeek == '6' | 삼항 연산자/switch 렌더링 | L40 |
| JSTL <c:forEach> | <c:forEach items="${slist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L107 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="batchResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L129 |

화면 스크립트 함수: `fn_view()` L126

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BatchSttusList (/cosy/batch/sttus/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| BatchResultPopupView (/cosy/batch/result/popup/view.do) | 팝업 | form 값 | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030203_02-001 | FN | '표 #2' 목록에 배치ID, 배치명, 시작일시, 종료일시, 수행방법, 상태, 배치결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_030203_02-002 | FN | 배치명, 배치설명, 실행주기, 배치구분, 배치방법, 사용여부 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030203_02-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/sttus/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030203_02-004 | FN | 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-DT-COM_030203_02-005 | DT | 화면에서 사용하는 서버 요청 3건(/cosy/batch/sttus/view.do, /cosy/batch/sttus/search.do, /cosy/batch/result/popup/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_030203_02-006 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(7건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-COM_030203_02-007 | SC | 버튼유형(COM_020) 권한에 따라 [목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [COM_030203_03] 배치결과 현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030203_03 / 배치결과 현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchResultList.jsp (92 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | BatchResultController.list → /cosy/batch/result/list.do; BatchResultController.list → /cosy/batch/result/search.do |
| 호출 파라미터 | batchId, resultSn |
| 화면 목적 | 시스템 관리자가 배치결과 현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 배치일자, ~, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cosy/batch/BatchResultList.jsp:L9-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.batchId}', '${r.resultSn}'); | cosy/batch/BatchResultList.jsp:L42-L74 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/batch/BatchResultList.jsp:L75 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchResultList.jsp:L37 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 배치일자 | srchBgnde | 날짜 | N | - | date | ${batchResultVO.srchBgnde} | - | 검색 조건 · L14 |
| 2 | ~ | srchEndde | 날짜 | N | - | date | ${batchResultVO.srchEndde} | - | 검색 조건 · L16 |
| 3 | 상태 | resultSttusCdId | 선택(콤보) | N | 전체 | - | ${batchResultVO.resultSttusCdId} | 공통코드 COM_057(배치 결과상태) | 검색 조건 · L22 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 배치ID | - | ${batchResultVO.srchTy} | 고정 옵션 | 검색 조건 · L28 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${batchResultVO.srchWrd} | - | 검색 조건 · L34 |
| 6 | 배치ID | batchId | 출력(그리드) | - | - | - | ${list[].batchId} | - | 목록 표 #1 L42 · 정렬키 BATCH_ID |
| 7 | 배치명 | batchNm | 출력(그리드) | - | - | - | ${list[].batchNm} | - | 목록 표 #1 L42 · 정렬키 BATCH_NM |
| 8 | 시작일시 | batchBgndt | 출력(그리드) | - | - | - | ${list[].batchBgndt} | - | 목록 표 #1 L42 · 정렬키 BATCH_BGNDT |
| 9 | 종료일시 | batchEnddt | 출력(그리드) | - | - | - | ${list[].batchEnddt} | - | 목록 표 #1 L42 · 정렬키 BATCH_ENDDT |
| 10 | 상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #1 L42 · 정렬키 RESULT_STTUS |
| 11 | 배치결과 | resultMsg | 출력(그리드) | - | - | - | ${list[].resultMsg} | - | 목록 표 #1 L42 · 정렬키 RESULT_MSG |
| 12 | batchId | batchId | hidden | - | - | - | ${batchResultVO.batchId} | - | 화면 간 전달 값 · L6 |
| 13 | resultSn | resultSn | hidden | - | - | - | ${batchResultVO.resultSn} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/batch/result/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/batch/BatchResultList.jsp:L37 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/batch/result/view.do / fn_view | 페이지 이동(새로고침) | cosy/batch/BatchResultList.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L63 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="batchResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (batchId, resultSn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultSttusCdId" queryKey="selectCodeList" paramVal="COM_057"> | 공통코드 COM_057(배치 결과상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_057" /> + /api/codes/COM_057 | L22 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L75 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L37 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L75 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L54 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L14 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L81 |

화면 스크립트 함수: `fn_view()` L85

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BatchResultView (/cosy/batch/result/view.do) | 이동 | batchId, resultSn | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030203_03-001 | FN | 검색 조건(배치일자, ~, 상태, 검색구분, 검색어)으로 배치결과 현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_030203_03-002 | FN | '검색 결과 총 n 건' 목록에 배치ID, 배치명, 시작일시, 종료일시, 상태, 배치결과 컬럼을 표시해야 한다 (정렬: 배치ID, 배치명, 시작일시, 종료일시, 상태, 배치결과) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030203_03-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/result/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030203_03-004 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-COM_030203_03-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_030203_03-006 | DT | 화면에서 사용하는 서버 요청 4건(/cosy/batch/result/list.do, /cosy/batch/result/search.do, /goPagination.do, /cosy/batch/result/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_030203_03-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.4 [COM_030203_04] 배치결과 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030203_04 / 배치결과 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchResultPopupView.jsp (11 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cosy/batch/IncBatchResultView.jsp |
| 진입 경로 | BatchResultController.popubView → /cosy/batch/result/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 배치결과 현황 업무의 팝업 기능을 수행한다. |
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
| <form:form> | <form:form commandName="batchResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cosy/batch/IncBatchResultView.jsp" %> | 정적 include (업무 공통 조각 화면(IncBatchResultView)) | <IncBatchResultView /> | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-UI-COM_030203_04-001 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-COM_030203_04-002 | DT | 화면에서 사용하는 서버 요청 1건(/cosy/batch/result/popup/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.5 [COM_030203_05] 배치결과 현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030203_05 / 배치결과 현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchResultView.jsp (14 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cosy/batch/IncBatchResultView.jsp |
| 진입 경로 | BatchResultController.view → /cosy/batch/result/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 배치결과 현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 버튼 영역 | 목록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchResultView.jsp:L10 |

**③ 입력 항목 / 출력 항목**

_해당 없음_

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cosy/batch/result/search.do / goSrchList | 화면 내 처리 | cosy/batch/BatchResultView.jsp:L10 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 1건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="batchResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cosy/batch/IncBatchResultView.jsp" %> | 정적 include (업무 공통 조각 화면(IncBatchResultView)) | <IncBatchResultView /> | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BatchResultList (/cosy/batch/result/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030203_05-001 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/result/search.do). | 유지 | 상 | ④-1 |
| REQ-DT-COM_030203_05-002 | DT | 화면에서 사용하는 서버 요청 2건(/cosy/batch/result/view.do, /cosy/batch/result/search.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_030203_05-003 | SC | 버튼유형(COM_020) 권한에 따라 [목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_030203_01 | /cosy/batch/sttus/list.do | POST | 화면 진입(GET/POST) | srchDe, resultSttusCdId, srchTy, srchWrd | ModelAndView → BatchSttusList | BatchSttusController.list | 목록 조회 |
| 2 | COM_030203_01 | /cosy/batch/sttus/search.do | POST | 화면 진입(GET/POST) | srchDe, resultSttusCdId, srchTy, srchWrd | ModelAndView → BatchSttusList | BatchSttusController.list | 목록 조회 |
| 3 | COM_030203_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | COM_030203_01 | /cosy/batch/sttus/view.do | POST | form submit(POST) | srchDe, resultSttusCdId, srchTy, srchWrd | ModelAndView → BatchSttusView | BatchSttusController.view | 상세 조회 |
| 5 | COM_030203_02 | /cosy/batch/sttus/view.do | POST | 화면 진입(GET/POST) | batchId, batchNm, batchDc, jobSeCdNm, jobSeCdId, jobCycleCdNm, jobDe, jobCycleCdId 외 9 | ModelAndView → BatchSttusView | BatchSttusController.view | 상세 조회 |
| 6 | COM_030203_02 | /cosy/batch/sttus/search.do | POST | 스크립트 처리 | - | ModelAndView → BatchSttusList | BatchSttusController.list | 목록 조회 |
| 7 | COM_030203_02 | /cosy/batch/result/popup/view.do | POST | 스크립트 처리(URL 참조) | batchId, batchNm, batchDc, jobSeCdNm, jobSeCdId, jobCycleCdNm, jobDe, jobCycleCdId 외 9 | ModelAndView → BatchResultPopupView | BatchResultController.popubView | 팝업 상세 조회 |
| 8 | COM_030203_03 | /cosy/batch/result/list.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, resultSttusCdId, srchTy, srchWrd | ModelAndView → BatchResultList | BatchResultController.list (GenericController) | 목록 조회 |
| 9 | COM_030203_03 | /cosy/batch/result/search.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, resultSttusCdId, srchTy, srchWrd | ModelAndView → BatchResultList | BatchResultController.list (GenericController) | 목록 조회 |
| 10 | COM_030203_03 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 11 | COM_030203_03 | /cosy/batch/result/view.do | POST | form submit(POST) | srchBgnde, srchEndde, resultSttusCdId, srchTy, srchWrd | ModelAndView → BatchResultView | BatchResultController.view (GenericController) | 상세 조회 |
| 12 | COM_030203_04 | /cosy/batch/result/popup/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → BatchResultPopupView | BatchResultController.popubView | 팝업 상세 조회 |
| 13 | COM_030203_05 | /cosy/batch/result/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → BatchResultView | BatchResultController.view (GenericController) | 상세 조회 |
| 14 | COM_030203_05 | /cosy/batch/result/search.do | POST | 스크립트 처리 | - | ModelAndView → BatchResultList | BatchResultController.list (GenericController) | 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_030203_01 | list | /api/cosy/batch/sttus | GET | ?srchDe&resultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [batchId, batchNm, jobMethodCdNm, jobSeCdNm, jobSeCdId, useAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_030203_01 | /cosy/batch/sttus/view.do | /api/cosy/batch/sttus/{batchId} | GET | path: batchId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030203_02 | batchResultVO | /api/cosy/batch/sttus/{id} | GET | path: id | { batchResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030203_02 | /cosy/batch/sttus/search.do | /api/cosy/batch/sttus | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030203_02 | /cosy/batch/result/popup/view.do | /api/cosy/batch/result/popup/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030203_03 | list | /api/cosy/batch/result | GET | ?srchBgnde&srchEndde&resultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [batchId, batchNm, batchBgndt, batchEnddt, resultSttusCdNm, resultMsg], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_030203_03 | /cosy/batch/result/view.do | /api/cosy/batch/result/{batchId} | GET | path: batchId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030203_04 | batchResultVO | /api/cosy/batch/result/popup/{id} | GET | path: id | { batchResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030203_05 | batchResultVO | /api/cosy/batch/result/{id} | GET | path: id | { batchResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030203_05 | /cosy/batch/result/search.do | /api/cosy/batch/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_057 | 배치 결과상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_057 | React Query, 세션 동안 유지 |
| COM_053 | 배치 실행구분 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_053 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_055 | 배치 실행주기 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_055 (상태 판단은 API 응답 플래그 권장) | React Query |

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

해당 없음 — 대상 JSP 5본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | COM_030203_01 | COM_030203_02 | COM_030203_03 | COM_030203_04 | COM_030203_05 | 비고 |
|---|---|---|---|---|---|---|---|
| TB_COSY_BATCH | 배치정보 | R | R |  |  |  |  |
| TB_COSY_BATCH_JOB | 배치 JOB 스케줄 | C, R, D | C, R, D |  |  |  |  |
| TB_COSY_BATCH_RESULT | 배치 스케줄 결과 | R | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_030203_01 | BatchSttusController | BatchSttusServiceImpl | BatchSttusMapper | cosy/batch/BatchSttusMapper.xml |
| COM_030203_02 | BatchSttusController | BatchSttusServiceImpl | BatchSttusMapper | cosy/batch/BatchSttusMapper.xml |
| COM_030203_03 | BatchResultController | BatchResultServiceImpl | BatchResultMapper | cosy/batch/BatchResultMapper.xml |
| COM_030203_04 | BatchResultController | BatchResultServiceImpl | BatchResultMapper | cosy/batch/BatchResultMapper.xml |
| COM_030203_05 | BatchResultController | BatchResultServiceImpl | BatchResultMapper | cosy/batch/BatchResultMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/batch/sttus | GET | BatchSttusController.list → BatchSttusServiceImpl → BatchSttusMapper | ?srchDe&resultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [batchId, batchNm, jobMethodCdNm, jobSeCdNm, jobSeCdId, useAt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/sttus/{batchId} | GET | BatchSttusController.view → BatchSttusServiceImpl → BatchSttusMapper | path: batchId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/sttus/{id} | GET | BatchSttusController.view → BatchSttusServiceImpl → BatchSttusMapper | path: id | { batchResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/result/popup/{id} | GET | BatchResultController.popubView → BatchResultServiceImpl → BatchResultMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/result | GET | BatchResultController.list → BatchResultServiceImpl → BatchResultMapper | ?srchBgnde&srchEndde&resultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [batchId, batchNm, batchBgndt, batchEnddt, resultSttusCdNm, resultMsg], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/result/{batchId} | GET | BatchResultController.view → BatchResultServiceImpl → BatchResultMapper | path: batchId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/result/{id} | GET | BatchResultController.view → BatchResultServiceImpl → BatchResultMapper | path: id | { batchResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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

_해당 없음_

### 6.2 입력값 검증

_해당 없음_

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 서버 | 배치결과 (batch.result.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 배치결과 현황 목록 (/cosy/batch/sttus/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_030203_01 |
| 배치결과 현황 검색 (/cosy/batch/sttus/search.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_030203_02 |
| 배치결과 현황 상세조회 (/cosy/batch/sttus/view.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_030203_03 |
| 배치결과 로그 팝업 상세조회 (/cosy/batch/result/popup/view.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_030202_04 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 43곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: batchId, resultSn, jobSn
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
| COM_030203_01 | /cosy/batch/sttus/list.do, /cosy/batch/sttus/search.do | /cosy/batch/sttus | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030203_02 | /cosy/batch/sttus/view.do | /cosy/batch/sttus/:id | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030203_03 | /cosy/batch/result/list.do, /cosy/batch/result/search.do | /cosy/batch/result | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030203_04 | /cosy/batch/result/popup/view.do | 모달(라우트 없음) | Modal | 시스템관리자(ROLE_ADMIN) |  |
| COM_030203_05 | /cosy/batch/result/view.do | /cosy/batch/result/:id | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_030203_01, COM_030203_03 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_030203_01, COM_030203_02, COM_030203_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_030203_01, COM_030203_03 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_030203_01, COM_030203_02, COM_030203_03, COM_030203_05 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_030203_01, COM_030203_03 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | COM_030203_04 |  |
| 업무 | <BatchSttusList /> | cosy/batch/BatchSttusList.jsp | COM_030203_01 | 목록 |
| 업무 | <BatchSttusView /> | cosy/batch/BatchSttusView.jsp | COM_030203_02 | 상세 |
| 업무 | <BatchResultList /> | cosy/batch/BatchResultList.jsp | COM_030203_03 | 목록 |
| 업무 | <BatchResultPopupView /> | cosy/batch/BatchResultPopupView.jsp | COM_030203_04 | 팝업 |
| 업무 | <BatchResultView /> | cosy/batch/BatchResultView.jsp | COM_030203_05 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_030203_01, COM_030203_02, COM_030203_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_030203_01, COM_030203_02, COM_030203_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_030203_04 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_030203_01, COM_030203_02, COM_030203_03, COM_030203_04, COM_030203_05 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_030203_01 | REQ-FN-COM_030203_01-001 — 검색 조건(배치일자, 상태, 검색구분, 검색어)으로 배치결과 현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_01 | REQ-FN-COM_030203_01-002 — '검색 결과 총 n 건' 목록에 배치ID, 배치명, 배치방법, 실행주기, 사용여부, 상태 컬럼을 표시해야 한다 (정렬: 배치ID, 배치명, 배치방법, 실행주기, 사용여부, 상태)  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_01 | REQ-FN-COM_030203_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/sttus/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_01 | REQ-FN-COM_030203_01-004 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_01 | REQ-BR-COM_030203_01-007 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(7건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_01 | REQ-SC-COM_030203_01-008 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_02 | REQ-FN-COM_030203_02-001 — '표 #2' 목록에 배치ID, 배치명, 시작일시, 종료일시, 수행방법, 상태, 배치결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_02 | REQ-FN-COM_030203_02-002 — 배치명, 배치설명, 실행주기, 배치구분, 배치방법, 사용여부 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_02 | REQ-FN-COM_030203_02-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/sttus/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_02 | REQ-FN-COM_030203_02-004 — 목록 행 선택 시 '팝업 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_02 | REQ-BR-COM_030203_02-006 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(7건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_02 | REQ-SC-COM_030203_02-007 — 버튼유형(COM_020) 권한에 따라 [목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_03 | REQ-FN-COM_030203_03-001 — 검색 조건(배치일자, ~, 상태, 검색구분, 검색어)으로 배치결과 현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_03 | REQ-FN-COM_030203_03-002 — '검색 결과 총 n 건' 목록에 배치ID, 배치명, 시작일시, 종료일시, 상태, 배치결과 컬럼을 표시해야 한다 (정렬: 배치ID, 배치명, 시작일시, 종료일시, 상태, 배치결과)  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_03 | REQ-FN-COM_030203_03-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_03 | REQ-FN-COM_030203_03-004 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_03 | REQ-SC-COM_030203_03-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_05 | REQ-FN-COM_030203_05-001 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030203_05 | REQ-SC-COM_030203_05-003 — 버튼유형(COM_020) 권한에 따라 [목록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
