# JSP → React 전환 요구사항 정의서 — COM_030201 배치작업

> 근거: `blueit/docs/screen_analize.pdf` 4.3 시스템 관리(시스템관리) No.18 · 메뉴 ID COM_030201 · 진입 URL `/cosy/batch/list.do`  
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
| 포함 범위 | COM_030201 메뉴(시스템 관리 > 배치관리 > 배치작업) 화면 JSP 3본: BatchList, BatchRegist, BatchView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 배치 실행구분 | 공통코드 COM_053 — 매번, 일회 |
| 배치 실행주기 | 공통코드 COM_055 — 분단위, 시간단위, 일단위, 주단위, 월단위, 년단위 |
| 배치 실행기간 | 공통코드 COM_054 — 영구, 기간 |
| 배치 구분 | 공통코드 COM_051 — 일반 |
| 배치 방법 | 공통코드 COM_052 — SQL문, 프로시저, BeanName, 인터페이스 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_030201_01 | 배치작업 목록 | 시스템 관리 > 배치관리 > 배치작업 | /WEB-INF/jsp/cosy/batch/BatchList.jsp | /cosy/batch/list.do, /cosy/batch/search.do | BatchController.list(), BatchController.list() | 목록 | N | 유지 | 상 | 하 |  |
| COM_030201_02 | 배치작업 등록/수정 | 시스템 관리 > 배치관리 > 배치작업 | /WEB-INF/jsp/cosy/batch/BatchRegist.jsp | /cosy/batch/regist.do, /cosy/batch/modify.do | BatchController.regist(), BatchController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| COM_030201_03 | 배치작업 상세 | 시스템 관리 > 배치관리 > 배치작업 | /WEB-INF/jsp/cosy/batch/BatchView.jsp | /cosy/batch/view.do | BatchController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |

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

### 3.1 [COM_030201_01] 배치작업 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030201_01 / 배치작업 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchList.jsp (80 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cosy/batch/list.do); BatchController.list → /cosy/batch/list.do; BatchController.list → /cosy/batch/search.do |
| 호출 파라미터 | batchId |
| 화면 목적 | 시스템 관리자가 배치작업 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cosy/batch/BatchList.jsp:L9-L27 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.batchId}'); | cosy/batch/BatchList.jsp:L34-L66 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/batch/BatchList.jsp:L67 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchList.jsp:L23-L30 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 배치명 | - | ${batchVO.srchTy} | 고정 옵션 | 검색 조건 · L14 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${batchVO.srchWrd} | - | 검색 조건 · L20 |
| 3 | 배치방법 | jobMethodCdNm | 출력(그리드) | - | - | - | ${list[].jobMethodCdNm} | - | 목록 표 #1 L34 · 정렬키 JOB_METHOD_CD_NM |
| 4 | 배치명 | batchNm | 출력(그리드) | - | - | - | ${list[].batchNm} | - | 목록 표 #1 L34 · 정렬키 BATCH_NM |
| 5 | 배치설명 | batchDc | 출력(그리드) | - | - | - | ${list[].batchDc} | - | 목록 표 #1 L34 · 정렬키 BATCH_DC |
| 6 | 실행주기 | jobCycleCdNm | 출력(그리드) | - | - | - | ${list[].jobCycleCdNm} | - | 목록 표 #1 L34 · 정렬키 JOB_CYCLE_CD_NM |
| 7 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L34 · 정렬키 USE_AT |
| 8 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L34 · 정렬키 UPD_DT |
| 9 | batchId | batchId | hidden | - | - | - | ${batchVO.batchId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/batch/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/batch/BatchList.jsp:L23 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/batch/regist.do / goAction | 페이지 이동(새로고침) | cosy/batch/BatchList.jsp:L30 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/batch/view.do / fn_view | 페이지 이동(새로고침) | cosy/batch/BatchList.jsp:L34 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L55 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="batchVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (batchId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L67 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L23 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L67 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L46 |

화면 스크립트 함수: `fn_view()` L74

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BatchRegist (/cosy/batch/regist.do) | 이동 | batchId | 페이지 이동(form submit) | React: navigate(route, state) |
| BatchView (/cosy/batch/view.do) | 이동 | batchId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030201_01-001 | FN | 검색 조건(검색구분, 검색어)으로 배치작업 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_030201_01-002 | FN | '검색 결과 총 n 건' 목록에 배치방법, 배치명, 배치설명, 실행주기, 사용여부, 등록일 컬럼을 표시해야 한다 (정렬: 배치방법, 배치명, 배치설명, 실행주기, 사용여부, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030201_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/batch/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_030201_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-COM_030201_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_030201_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/batch/list.do, /cosy/batch/search.do, /cosy/batch/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_030201_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [COM_030201_02] 배치작업 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030201_02 / 배치작업 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchRegist.jsp (652 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | BatchController.regist → /cosy/batch/regist.do; BatchController.modify → /cosy/batch/modify.do |
| 호출 파라미터 | jobSnArr, scenId, scenNm, hscenId, intrfcIdArr |
| 화면 목적 | 시스템 관리자가 배치작업 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cosy/batch/BatchRegist.jsp:L16-L136 |
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cosy/batch/BatchRegist.jsp:L193-L228 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cosy/batch/BatchRegist.jsp:L265 |
| 버튼 영역 | 추가, 검색, ※ 배치실행문 작성가이드, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchRegist.jsp:L46-L312 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | jobSeCdId | 출력(그리드) | - | - | - | ${list[].jobSeCdId} | - | 목록 표 #1 L16 |
| 2 | 주기 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L16 |
| 3 | 기간 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L16 |
| 4 | 인터페이스 ID | intrfcId | 출력(그리드) | - | - | - | ${ilist[].intrfcId} | - | 목록 표 #2 L193 |
| 5 | 인터페이스 명 | intrfcNm | 출력(그리드) | - | - | - | ${ilist[].intrfcNm} | - | 목록 표 #2 L193 |
| 6 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L193 |
| 7 | jobSnArr | jobSnArr | hidden | - | - | - | ${batchVO.jobSnArr} | - | 화면 간 전달 값 · L131 |
| 8 | scenId | scenId | hidden | - | - | - | ${batchVO.scenId} | - | 화면 간 전달 값 · L155 |
| 9 | scenNm | scenNm | hidden | - | - | - | ${batchVO.scenNm} | - | 화면 간 전달 값 · L156 |
| 10 | hscenId | hscenId | hidden | - | - | - | ${batchVO.hscenId} | - | 화면 간 전달 값 · L157 |
| 11 | intrfcIdArr | intrfcIdArr | hidden | - | - | - | ${batchVO.intrfcIdArr} | - | 화면 간 전달 값 · L216 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addJob() | 화면 내 처리 | cosy/batch/BatchRegist.jsp:L46, cosy/batch/BatchRegist.jsp:L422 |
| 2 | 검색 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /monsol/mon/scenario/popup/list.do, /monsol/mon/scenarioewi/popup/view/list.do / fn_popup | 화면 내 처리 | cosy/batch/BatchRegist.jsp:L150, cosy/batch/BatchRegist.jsp:L642 |
| 3 | 추가 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cosy/intrfc/popup/list.do / fn_addIntrfc | 화면 내 처리 | cosy/batch/BatchRegist.jsp:L190, cosy/batch/BatchRegist.jsp:L516 |
| 4 | ※ 배치실행문 작성가이드 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_toggleExecutGuide() | 화면 내 처리 | cosy/batch/BatchRegist.jsp:L237, cosy/batch/BatchRegist.jsp:L638 |
| 5 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/batch/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/batch/BatchRegist.jsp:L277 |
| 6 | 저장 | click | 중복 확인 | Ajax POST(동기, JSON) | /cosy/batch/ajaxDuplChk.do / fn_duplchk | 응답(JSON) 처리 후 화면 갱신 | cosy/batch/BatchRegist.jsp:L279, cosy/batch/BatchRegist.jsp:L614 |
| 7 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/batch/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/batch/BatchRegist.jsp:L282 |
| 8 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cosy/batch/BatchRegist.jsp:L312 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId != 'COM_055_002' && batchVO.jobCycleCdId != 'COM_055_001'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId != 'COM_055_002'(시간단위) && batchVO.jobCycleCdId != 'COM_055_001'(분단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L122 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L281 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty batchVO.batchId}"> | 데이터 존재 여부에 따른 표시 — empty batchVO.batchId | 삼항 연산자/switch 렌더링 | L8 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobSeCdId == 'COM_053_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobSeCdId == 'COM_053_002'(일회) | 삼항 연산자/switch 렌더링 | L102 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobCycleCdId == 'COM_055_004'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_004'(주단위) | 삼항 연산자/switch 렌더링 | L105 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobCycleCdId == 'COM_055_005'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_005'(월단위) | 삼항 연산자/switch 렌더링 | L108 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_006'(년단위) | 삼항 연산자/switch 렌더링 | L111 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobCycleCdId == 'COM_055_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_002'(시간단위) | 삼항 연산자/switch 렌더링 | L115 |
| JSTL <c:choose>/<c:when> | <c:when test="${batchVO.jobCycleCdId == 'COM_055_001'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_001'(분단위) | 삼항 연산자/switch 렌더링 | L118 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L98 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L213 |
| <spring:message> | 다국어 메시지 키 60건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L26 |
| <form:form> | <form:form commandName="batchVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (jobSnArr, scenId, scenNm, hscenId, intrfcIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L131 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobSeCdId" queryKey="selectCodeList" paramVal="COM_053"> | 공통코드 COM_053(배치 실행구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_053" /> + /api/codes/COM_053 | L62 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobCycleCdId" queryKey="selectCodeList" paramVal="COM_055"> | 공통코드 COM_055(배치 실행주기) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_055" /> + /api/codes/COM_055 | L70 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobPdCdId" queryKey="selectCodeList" paramVal="COM_054"> | 공통코드 COM_054(배치 실행기간) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_054" /> + /api/codes/COM_054 | L79 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobWeekArr" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L106 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobDayArr" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L109 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobMonthArr" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L112 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobHourArr" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L116 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobMinuteArr" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L119 |
| 커스텀 태그 <ct:comm> | <ct:comm id="batchSeCdId" queryKey="selectCodeList" paramVal="COM_051"> | 공통코드 COM_051(배치 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_051" /> + /api/codes/COM_051 | L146 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobMethodCdId" queryKey="selectCodeList" paramVal="COM_052"> | 공통코드 COM_052(배치 방법) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_052" /> + /api/codes/COM_052 | L168 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L265 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="batchVO" staticJavascript="false" xhtml="true" cdata="fals | Commons Validator 클라이언트 검증 스크립트 생성(batchVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L277 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L628 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L265 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L543 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L282 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L522 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L84 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L324 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L127 |

화면 스크립트 함수: `fn_changeJobSe()` L345, `fn_changeJobCycle()` L372, `fn_changeJobPd()` L376, `fn_changeJobMethod()` L386, `fn_addJob()` L422, `fn_changeBatchSeCd()` L490, `fn_setScenarioPopup()` L503, `fn_setEwiPopup()` L509, `fn_addIntrfc()` L516, `fn_setIntrfc()` L526, `fn_save()` L542, `fn_duplchk()` L614, `fn_toggleExecutGuide()` L638, `fn_popup()` L642

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 팝업 목록 조회 (/monsol/mon/scenario/popup/list.do) | 팝업 | jobSnArr, scenId, scenNm, hscenId, intrfcIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 팝업 목록 조회 (/monsol/mon/scenarioewi/popup/view/list.do) | 팝업 | jobSnArr, scenId, scenNm, hscenId, intrfcIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| IntrfcPopup (/cosy/intrfc/popup/list.do) | 팝업 | jobSnArr, scenId, scenNm, hscenId, intrfcIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| BatchList (/cosy/batch/list.do) | 이동 | jobSnArr, scenId, scenNm, hscenId, intrfcIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 중복 확인 (/cosy/batch/ajaxDuplChk.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 삭제 처리 (/cosy/batch/delete.do) | 처리 | jobSnArr, scenId, scenNm, hscenId, intrfcIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxNum, pfileAllowExtsn | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030201_02-001 | FN | '표 #1' 목록에 구분, 주기, 기간 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030201_02-002 | FN | '표 #2' 목록에 인터페이스 ID, 인터페이스 명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_030201_02-003 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-COM_030201_02-004 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/monsol/mon/scenario/popup/list.do, /monsol/mon/scenarioewi/popup/view/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_030201_02-005 | FN | [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cosy/intrfc/popup/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_030201_02-006 | FN | [※ 배치실행문 작성가이드] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-COM_030201_02-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-COM_030201_02-008 | FN | [저장] 기능을 제공해야 한다 — 중복 확인 (/cosy/batch/ajaxDuplChk.do). | 유지 | 상 | ④-6 |
| REQ-FN-COM_030201_02-009 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/batch/delete.do). | 유지 | 상 | ④-7 |
| REQ-FN-COM_030201_02-010 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-8 |
| REQ-UI-COM_030201_02-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_030201_02-012 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_030201_02-013 | DT | 화면에서 사용하는 서버 요청 9건(/cosy/batch/regist.do, /cosy/batch/modify.do, /file/fileUpload.do, /cosy/batch/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_030201_02-014 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-COM_030201_02-015 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 검색, ※ 배치실행문 작성가이드, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_030201_02-016 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [COM_030201_03] 배치작업 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_030201_03 / 배치작업 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/batch/BatchView.jsp (281 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | BatchController.view → /cosy/batch/view.do |
| 호출 파라미터 | jobDate, batchId, intrfcIdArr |
| 화면 목적 | 시스템 관리자가 배치작업 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cosy/batch/BatchView.jsp:L10-L139 |
| 목록 영역 — 표 #2 | 그리드(2개 컬럼) | - | cosy/batch/BatchView.jsp:L172-L200 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cosy/batch/BatchView.jsp:L231 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/batch/BatchView.jsp:L242-L248 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | jobSeCdId | 출력(그리드) | - | - | - | ${list[].jobSeCdId} | - | 목록 표 #1 L10 |
| 2 | 주기 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L10 |
| 3 | 기간 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L10 |
| 4 | 인터페이스 ID | intrfcId | 출력(그리드) | - | - | - | ${ilist[].intrfcId} | - | 목록 표 #2 L172 |
| 5 | 인터페이스 명 | intrfcNm | 출력(그리드) | - | - | - | ${ilist[].intrfcNm} | - | 목록 표 #2 L172 |
| 6 | jobDate | jobDate | hidden | - | - | - | ${batchVO.jobDate} | - | 화면 간 전달 값 · L6 |
| 7 | batchId | batchId | hidden | - | - | - | ${batchVO.batchId} | - | 화면 간 전달 값 · L7 |
| 8 | intrfcIdArr | intrfcIdArr | hidden | - | - | - | ${batchVO.intrfcIdArr} | - | 화면 간 전달 값 · L191 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cosy/batch/search.do / goSrchList | 화면 내 처리 | cosy/batch/BatchView.jsp:L242 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/batch/regist.do / goAction | 페이지 이동(새로고침) | cosy/batch/BatchView.jsp:L244 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cosy/batch/modify.do / goAction | 페이지 이동(새로고침) | cosy/batch/BatchView.jsp:L246 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/batch/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/batch/BatchView.jsp:L248 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${batchVO.jobSeCdId == 'COM_053_001'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobSeCdId == 'COM_053_001'(매번) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L68 |
| JSTL <c:if> | <c:if test="${batchVO.jobPdCdId == 'COM_054_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobPdCdId == 'COM_054_002'(기간) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L70 |
| JSTL <c:if> | <c:if test="${batchVO.jobSeCdId == 'COM_053_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobSeCdId == 'COM_053_002'(일회) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L84 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId == 'COM_055_004'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_004'(주단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L89 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_006'(년단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L116 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId == 'COM_055_005' \|\| batchVO.jobCycleCdId == 'COM_055_006'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId == 'COM_055_005'(월단위) \|\| batchVO.jobCycleCdId == 'COM_055_006'(년단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L121 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId != 'COM_055_001'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId != 'COM_055_001'(분단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L126 |
| JSTL <c:if> | <c:if test="${batchVO.jobCycleCdId != 'COM_055_002'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobCycleCdId != 'COM_055_002'(시간단위) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L131 |
| JSTL <c:if> | <c:if test="${batchVO.jobMethodCdId == 'COM_052_004'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobMethodCdId == 'COM_052_004'(인터페이스) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L166 |
| JSTL <c:if> | <c:if test="${batchVO.jobMethodCdId != 'COM_052_005'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobMethodCdId != 'COM_052_005' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L205 |
| JSTL <c:if> | <c:if test="${! empty batchVO.jobParam}"> | 데이터 존재 여부에 따른 표시 — ! empty batchVO.jobParam | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L215 |
| JSTL <c:if> | <c:if test="${batchVO.jobMethodCdId == 'COM_052_005'}"> | 업무 상태(코드)에 따른 표시 분기 — batchVO.jobMethodCdId == 'COM_052_005' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L225 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '0'}"> | 조건부 표시 — r.jobWeek == '0' | 삼항 연산자/switch 렌더링 | L91 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '1'}"> | 조건부 표시 — r.jobWeek == '1' | 삼항 연산자/switch 렌더링 | L94 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '2'}"> | 조건부 표시 — r.jobWeek == '2' | 삼항 연산자/switch 렌더링 | L97 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '3'}"> | 조건부 표시 — r.jobWeek == '3' | 삼항 연산자/switch 렌더링 | L100 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '4'}"> | 조건부 표시 — r.jobWeek == '4' | 삼항 연산자/switch 렌더링 | L103 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '5'}"> | 조건부 표시 — r.jobWeek == '5' | 삼항 연산자/switch 렌더링 | L106 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.jobWeek == '6'}"> | 조건부 표시 — r.jobWeek == '6' | 삼항 연산자/switch 렌더링 | L109 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L80 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L188 |
| <spring:message> | 다국어 메시지 키 32건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="batchVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (jobDate, batchId, intrfcIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L231 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L244 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L276 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L248 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L257 |

화면 스크립트 함수: `fn_execut()` L275

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BatchList (/cosy/batch/search.do) | 이동 | jobDate, batchId, intrfcIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| BatchRegist (/cosy/batch/regist.do) | 이동 | jobDate, batchId, intrfcIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| BatchRegist (/cosy/batch/modify.do) | 이동 | jobDate, batchId, intrfcIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cosy/batch/delete.do) | 처리 | jobDate, batchId, intrfcIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 처리(ajaxExecut) (/cosy/batch/ajaxExecut.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_030201_03-001 | FN | '표 #1' 목록에 구분, 주기, 기간 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_030201_03-002 | FN | '표 #2' 목록에 인터페이스 ID, 인터페이스 명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_030201_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_030201_03-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/batch/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_030201_03-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/batch/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_030201_03-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/batch/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_030201_03-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_030201_03-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_030201_03-009 | DT | 화면에서 사용하는 서버 요청 7건(/cosy/batch/view.do, /file/fileList.do, /cosy/batch/search.do, /cosy/batch/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_030201_03-010 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(11건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-COM_030201_03-011 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_030201_03-012 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_030201_01 | /cosy/batch/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → BatchList | BatchController.list (GenericController) | 목록 조회 |
| 2 | COM_030201_01 | /cosy/batch/search.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → BatchList | BatchController.list (GenericController) | 목록 조회 |
| 3 | COM_030201_01 | /cosy/batch/regist.do | POST | form submit(POST) | srchTy, srchWrd | ModelAndView → BatchRegist | BatchController.regist (GenericController) | 등록 화면 |
| 4 | COM_030201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | COM_030201_01 | /cosy/batch/view.do | POST | form submit(POST) | srchTy, srchWrd | ModelAndView → BatchView | BatchController.view (GenericController) | 상세 조회 |
| 6 | COM_030201_02 | /cosy/batch/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → BatchRegist | BatchController.regist (GenericController) | 등록 화면 |
| 7 | COM_030201_02 | /cosy/batch/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → BatchRegist | BatchController.modify (GenericController) | 수정 화면 |
| 8 | COM_030201_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 9 | COM_030201_02 | /cosy/batch/list.do | POST | form submit(POST) | - | ModelAndView → BatchList | BatchController.list (GenericController) | 목록 조회 |
| 10 | COM_030201_02 | /cosy/batch/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | BatchController.delete | 삭제 처리 |
| 11 | COM_030201_02 | /cosy/intrfc/popup/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → IntrfcPopup | IntrfcController.popupList | 팝업 목록 조회 |
| 12 | COM_030201_02 | /cosy/batch/ajaxDuplChk.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | BatchController.ajaxDuplChk (GenericController) | 중복 확인 |
| 13 | COM_030201_02 | /monsol/mon/scenario/popup/list.do | POST | 스크립트 처리(URL 참조) | - | 확인 필요 | 확인 필요(매핑 미검출) | 팝업 목록 조회 |
| 14 | COM_030201_02 | /monsol/mon/scenarioewi/popup/view/list.do | POST | 스크립트 처리(URL 참조) | - | 확인 필요 | 확인 필요(매핑 미검출) | 팝업 목록 조회 |
| 15 | COM_030201_03 | /cosy/batch/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → BatchView | BatchController.view (GenericController) | 상세 조회 |
| 16 | COM_030201_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 17 | COM_030201_03 | /cosy/batch/search.do | POST | 스크립트 처리 | - | ModelAndView → BatchList | BatchController.list (GenericController) | 목록 조회 |
| 18 | COM_030201_03 | /cosy/batch/regist.do | POST | form submit(POST) | - | ModelAndView → BatchRegist | BatchController.regist (GenericController) | 등록 화면 |
| 19 | COM_030201_03 | /cosy/batch/modify.do | POST | form submit(POST) | - | ModelAndView → BatchRegist | BatchController.modify (GenericController) | 수정 화면 |
| 20 | COM_030201_03 | /cosy/batch/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | BatchController.delete | 삭제 처리 |
| 21 | COM_030201_03 | /cosy/batch/ajaxExecut.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | BatchController.batchExecut | 비동기 처리(ajaxExecut) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_030201_01 | list | /api/cosy/batch | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobMethodCdNm, batchNm, batchDc, jobCycleCdNm, useAt, updDt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_030201_01 | /cosy/batch/regist.do | /api/cosy/batch/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_01 | /cosy/batch/view.do | /api/cosy/batch/{batchId} | GET | path: batchId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | batchVO | /api/cosy/batch/new | GET | - | { batchVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | /cosy/batch/list.do | /api/cosy/batch | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | /cosy/batch/delete.do | /api/cosy/batch/{scenId} | DELETE | path: scenId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | /cosy/intrfc/popup/list.do | /api/cosy/intrfc/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | /cosy/batch/ajaxDuplChk.do | /api/cosy/batch/duplChk | POST | body: BatchVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | /monsol/mon/scenario/popup/list.do | /api/monsol/mon/scenario/popup/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_02 | /monsol/mon/scenarioewi/popup/view/list.do | /api/monsol/mon/scenarioewi/popup/view/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_03 | batchVO | /api/cosy/batch/{batchId} | GET | path: batchId | { batchVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_030201_03 | /cosy/batch/search.do | /api/cosy/batch | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_03 | /cosy/batch/regist.do | /api/cosy/batch/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_030201_03 | /cosy/batch/ajaxExecut.do | /api/cosy/batch/execut | POST | body: BatchVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_053 | 배치 실행구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_053 | React Query, 세션 동안 유지 |
| COM_055 | 배치 실행주기 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_055 | React Query, 세션 동안 유지 |
| COM_054 | 배치 실행기간 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_054 | React Query, 세션 동안 유지 |
|  | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
| COM_051 | 배치 구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_051 | React Query, 세션 동안 유지 |
| COM_052 | 배치 방법 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_052 | React Query, 세션 동안 유지 |
| COM_055 | 배치 실행주기 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_055 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_053 | 배치 실행구분 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_053 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_054 | 배치 실행기간 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_054 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_052 | 배치 방법 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_052 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| COM_030201_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| COM_030201_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | COM_030201_01 | COM_030201_02 | COM_030201_03 | 비고 |
|---|---|---|---|---|---|
| TB_COCM_EXCEL_TEMP | 엑셀 업로드 TEMP | C, D | C, D | C, D |  |
| TB_COCM_FILE | 첨부파일 | R | R | R |  |
| TB_COSY_AUTH | 권한 | R | R | R |  |
| TB_COSY_BATCH | 배치정보 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_BATCH_INTRFC | 배치 인터페이스 맵핑 | C, R, D | C, R, D | C, R, D |  |
| TB_COSY_BATCH_JOB | 배치 JOB 스케줄 | C, R, D | C, R, D | C, R, D |  |
| TB_COSY_BATCH_RESULT | 배치 스케줄 결과 | C | C | C |  |
| TB_COSY_BBS_CTGRY | - | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_INTFRC | 인터페이스 관리 | R | R | R |  |
| TB_COSY_PSN_CLSF | 직급 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_OFCPS | 직위 | R | R | R |  |
| TB_COSY_PSN_RSP | 직책 | R | R | R |  |
| TB_COSY_SANCTN | 결재 정보 | R | R | R |  |
| TB_COSY_SANCTN_KND | 결재 종류 | R | R | R |  |
| TB_COSY_TRSM_KND | 전송 종류 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_030201_01 | BatchController | BatchServiceImpl | BatchMapper | cosy/batch/BatchMapper.xml |
| COM_030201_01 | BatchController | BatchServiceImpl | BatchJobMapper | cosy/batch/BatchJobMapper.xml |
| COM_030201_02 | BatchController | BatchServiceImpl | BatchMapper | cosy/batch/BatchMapper.xml |
| COM_030201_02 | BatchController | BatchServiceImpl | BatchJobMapper | cosy/batch/BatchJobMapper.xml |
| COM_030201_03 | BatchController | BatchServiceImpl | BatchMapper | cosy/batch/BatchMapper.xml |
| COM_030201_03 | BatchController | BatchServiceImpl | BatchJobMapper | cosy/batch/BatchJobMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/batch | GET | BatchController.list → BatchServiceImpl → BatchMapper | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobMethodCdNm, batchNm, batchDc, jobCycleCdNm, useAt, updDt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/new | GET | BatchController.regist → BatchServiceImpl → BatchMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/{batchId} | GET | BatchController.view → BatchServiceImpl → BatchMapper | path: batchId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/{scenId} | DELETE | BatchController.delete → BatchServiceImpl → BatchMapper | path: scenId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/intrfc/popup | GET | IntrfcController.popupList → IntrfcServiceImpl → IntrfcMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/duplChk | POST | BatchController.ajaxDuplChk → BatchServiceImpl → BatchMapper | body: BatchVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/monsol/mon/scenario/popup/popup | GET | 확인 필요 | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/monsol/mon/scenarioewi/popup/view/popup | GET | 확인 필요 | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/batch/execut | POST | BatchController.batchExecut → BatchServiceImpl → BatchMapper | body: BatchVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | COM_030201_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/batch/BatchRegist.jsp:L282 |
| BR-002 | 전 화면 | selectListIntrfc() — 배치 인터페이스 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | BatchServiceImpl.java:L56 |
| BR-003 | 전 화면 | batchExecut() — 배치 수동 실행 :QuartzStart.java와 동일 [코드: COM_052_001(SQL문), COM_052_002(프로시저), COM_052_003(BeanName), COM_052_004(인터페이스), COM_056_002(수동), COM_057_001(성공)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | BatchServiceImpl.java:L103 |
| BR-004 | 전 화면 | selectQuartzList() — 배치 스케줄 정보 목록을 조회한다. | 서버(ServiceImpl) | 백엔드 서비스 유지 | QuartzServiceImpl.java:L24 |
| BR-005 | 전 화면 | quartzSql() — SQL을 실행한다 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QuartzServiceImpl.java:L28 |
| BR-006 | 전 화면 | quartzProcedure() — 프로시져를 실행한다 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QuartzServiceImpl.java:L32 |
| BR-007 | 전 화면 | selectFileName() — 배치 File 정보를 조회한다. | 서버(ServiceImpl) | 백엔드 서비스 유지 | QuartzServiceImpl.java:L36 |
| BR-008 | 전 화면 | quartzResult() — 배치결과를 저장한다. | 서버(ServiceImpl) | 백엔드 서비스 유지 | QuartzServiceImpl.java:L40 |
| BR-009 | 전 화면 | noRollbackInsert() — 배치결과 로그 입력 : 자신 만의 트랜잭션을 가지고 실행(REQUIRES_NEW) | 서버(ServiceImpl) | 백엔드 서비스 유지 | QuartzServiceImpl.java:L45 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 배치명(batchNm) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBatchVO) | Zod 스키마 + 서버 @Valid | validator/cosy/batch/Batch.xml |
| 배치설명(batchDc) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBatchVO) | Zod 스키마 + 서버 @Valid | validator/cosy/batch/Batch.xml |
| 배치구분(batchSeCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBatchVO) | Zod 스키마 + 서버 @Valid | validator/cosy/batch/Batch.xml |
| 배치방법(jobMethodCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBatchVO) | Zod 스키마 + 서버 @Valid | validator/cosy/batch/Batch.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBatchVO) | Zod 스키마 + 서버 @Valid | validator/cosy/batch/Batch.xml |
| 배치실행문(jobExecut) | 최대 4000자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateBatchVO) | Zod 스키마 + 서버 @Valid | validator/cosy/batch/Batch.xml |
| jobCycleCdId != "COM_055_003" && jobSeCdId == "COM_053_002" | 스크립트 검증 | 구분이 '일회'인 경우는 '일단위'만 선택가능 합니다. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L436 |
| jobCycleCdId == "COM_055_002" && $("#tbody").find("select[name='jobHourArr']").length > 0 | 스크립트 검증 | 시간단위일 경우 한건만 입력 할수 있습니다. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L439 |
| jobCycleCdId == "COM_055_001" && $("#tbody").find("select[name='jobMinuteArr']").length > 0 | 스크립트 검증 | 분단위일 경우 한건만 입력 할수 있습니다. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L442 |
| jobMethodCdId == "COM_052_004" && $("#intrfcTbody").find("input[name='intrfcIdArr']").length == 0 | 스크립트 검증 | 선택된 인터페이스가 없습니다. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L597 |
| jobMethodCdId == "COM_052_005" && selectorListMap.get("multi_selectorunityId").getFileTotal() == 0 | 스크립트 검증 | {0}개의 파일 첨부는 필수입니다. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L602 |
| batchSeCdId == "COM_051_002" \|\| batchSeCdId == "COM_051_004") { if (scenId == "" | 스크립트 검증 | {0}를(을) 선택하세요. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L619 |
| r == null \|\| r.resultCd == "F" | 스크립트 검증 | 이미 등록된 {0} 배치가 존재합니다. | JS | Zod refine / 서버 검증 | cosy/batch/BatchRegist.jsp:L629 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | {0} 를(을) 먼저 선택하세요. | alert() → Toast | cosy/batch/BatchRegist.jsp:L430 |
| MSG-002 | 알림 | 구분이 '일회'인 경우는 '일단위'만 선택가능 합니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L437 |
| MSG-003 | 알림 | 시간단위일 경우 한건만 입력 할수 있습니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L440 |
| MSG-004 | 알림 | 분단위일 경우 한건만 입력 할수 있습니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L443 |
| MSG-005 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L564 |
| MSG-006 | 알림 | {0} 을(를) 추가하세요. | alert() → Toast | cosy/batch/BatchRegist.jsp:L572 |
| MSG-007 | 알림 | 선택된 인터페이스가 없습니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L598 |
| MSG-008 | 알림 | 1개의 파일 첨부는 필수입니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L603 |
| MSG-009 | 알림 | {0}를(을) 선택하세요. | alert() → Toast | cosy/batch/BatchRegist.jsp:L621 |
| MSG-010 | 알림 | 이미 등록된 {0} 배치가 존재합니다. | alert() → Toast | cosy/batch/BatchRegist.jsp:L630 |
| MSG-011 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cosy/batch/BatchRegist.jsp:L282 |
| MSG-012 | 서버 | 배치수동실행이 실패했습니다. (batch.msg.execut.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 배치수동실행이 정상적으로 수행되었습니다.<br>배치결과를 확인해주세요. (batch.msg.execut.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 배치작업 목록 (/cosy/batch/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_030201_01 |
| 배치작업 검색 (/cosy/batch/search.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_030201_02 |
| 배치작업 상세조회 (/cosy/batch/view.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_030201_03 |
| 배치작업 등록화면 (/cosy/batch/regist.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC COM_030201_04 |
| 배치작업 수정화면 (/cosy/batch/modify.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC COM_030201_05 |
| 배치작업 등록 (/cosy/batch/insert.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030201_06 |
| 배치작업 수정 (/cosy/batch/update.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_030201_07 |
| 배치작업 삭제 (/cosy/batch/delete.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_030201_08 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 36곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: batchId, jobSnArr, scenId, scenNm, hscenId, intrfcIdArr, jobDate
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
| COM_030201_01 | /cosy/batch/list.do, /cosy/batch/search.do | /cosy/batch | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030201_02 | /cosy/batch/regist.do, /cosy/batch/modify.do | /cosy/batch/new , /cosy/batch/:scenId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_030201_03 | /cosy/batch/view.do | /cosy/batch/:batchId | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_030201_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_030201_01, COM_030201_02, COM_030201_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_030201_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_030201_01, COM_030201_02, COM_030201_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_030201_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_030201_02, COM_030201_03 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | COM_030201_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | COM_030201_03 |  |
| 업무 | <BatchList /> | cosy/batch/BatchList.jsp | COM_030201_01 | 목록 |
| 업무 | <BatchRegist /> | cosy/batch/BatchRegist.jsp | COM_030201_02 | 등록·수정 |
| 업무 | <BatchView /> | cosy/batch/BatchView.jsp | COM_030201_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_030201_01, COM_030201_02, COM_030201_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_030201_01, COM_030201_02, COM_030201_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_030201_02, COM_030201_03 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | COM_030201_02, COM_030201_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_030201_01, COM_030201_02, COM_030201_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_030201_01 | REQ-FN-COM_030201_01-001 — 검색 조건(검색구분, 검색어)으로 배치작업 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_01 | REQ-FN-COM_030201_01-002 — '검색 결과 총 n 건' 목록에 배치방법, 배치명, 배치설명, 실행주기, 사용여부, 등록일 컬럼을 표시해야 한다 (정렬: 배치방법, 배치명, 배치설명, 실행주기, 사용여부, 등록일 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_01 | REQ-FN-COM_030201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_01 | REQ-FN-COM_030201_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/batch/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_01 | REQ-FN-COM_030201_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_01 | REQ-SC-COM_030201_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-001 — '표 #1' 목록에 구분, 주기, 기간 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-002 — '표 #2' 목록에 인터페이스 ID, 인터페이스 명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-003 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-004 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/monsol/mon/scenario/popup/list.do, /monsol/mon/scenarioewi/popup/view/ | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-005 — [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cosy/intrfc/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-006 — [※ 배치실행문 작성가이드] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-008 — [저장] 기능을 제공해야 한다 — 중복 확인 (/cosy/batch/ajaxDuplChk.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-009 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/batch/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-010 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-BR-COM_030201_02-014 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-SC-COM_030201_02-015 — 버튼유형(COM_020) 권한에 따라 [추가, 검색, ※ 배치실행문 작성가이드, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_02 | REQ-FN-COM_030201_02-016 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-001 — '표 #1' 목록에 구분, 주기, 기간 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-002 — '표 #2' 목록에 인터페이스 ID, 인터페이스 명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/batch/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/batch/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/batch/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/batch/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-BR-COM_030201_03-010 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(11건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-SC-COM_030201_03-011 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_030201_03 | REQ-FN-COM_030201_03-012 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
