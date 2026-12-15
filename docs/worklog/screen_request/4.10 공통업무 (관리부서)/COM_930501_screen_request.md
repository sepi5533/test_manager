# JSP → React 전환 요구사항 정의서 — COM_930501 업무 담당자 관리

> 근거: `blueit/docs/screen_analize.pdf` 4.10 공통업무(관리부서) No.98 · 메뉴 ID COM_930501 · 진입 URL `/cobz/jobchrg/list.do`  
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
| 포함 범위 | COM_930501 메뉴(공통업무 > 업무 관리 > 업무 담당자 관리) 화면 JSP 4본: JobChrgCodeRegist, JobChrgList, JobChrgRegist, JobChrgView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 담당자구분 | 공통코드 COM_904 — 책임자, 정, 부 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_930501_01 | 업무 담당자 관리 등록/수정 | 공통업무 > 업무 관리 > 업무 담당자 관리 | /WEB-INF/jsp/cobz/jobchrg/JobChrgCodeRegist.jsp | /cobz/jobchrg/code/regist.do | JobChrgController.codeRegist() | 등록·수정 | N | 유지 | 상 | 중 |  |
| COM_930501_02 | 업무 담당자 관리 목록 | 공통업무 > 업무 관리 > 업무 담당자 관리 | /WEB-INF/jsp/cobz/jobchrg/JobChrgList.jsp | /cobz/jobchrg/list.do, /cobz/jobchrg/search.do | JobChrgController.list(), JobChrgController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| COM_930501_03 | 업무 담당자 관리 등록/수정 | 공통업무 > 업무 관리 > 업무 담당자 관리 | /WEB-INF/jsp/cobz/jobchrg/JobChrgRegist.jsp | /cobz/jobchrg/regist.do, /cobz/jobchrg/modify.do, /cobz/jobchrg/save.do | JobChrgController.regist(), JobChrgController.modify(), JobChrgController.save() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일 |
| COM_930501_04 | 업무 담당자 관리 상세 | 공통업무 > 업무 관리 > 업무 담당자 관리 | /WEB-INF/jsp/cobz/jobchrg/JobChrgView.jsp | /cobz/jobchrg/view.do | JobChrgController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |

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

### 3.1 [COM_930501_01] 업무 담당자 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_930501_01 / 업무 담당자 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cobz/jobchrg/JobChrgCodeRegist.jsp (147 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | JobChrgController.codeRegist → /cobz/jobchrg/code/regist.do |
| 호출 파라미터 | editTy, jobChrgCdId |
| 화면 목적 | 관리부서 담당자가 업무 담당자 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cobz/jobchrg/JobChrgCodeRegist.jsp:L12-L53 |
| 버튼 영역 | 추가, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/jobchrg/JobChrgCodeRegist.jsp:L7-L8 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 업무담당 코드 | jobChrgCdId | 출력(그리드) | - | - | - | ${list[].jobChrgCdId} | - | 목록 표 #1 L12 |
| 2 | 업무담당코드명 | jobChrgCdId | 출력(그리드) | - | - | - | ${list[].jobChrgCdId} | - | 목록 표 #1 L12 |
| 3 | 정렬번호 | sortSn | 출력(그리드) | - | - | - | ${list[].sortSn} | - | 목록 표 #1 L12 |
| 4 | 사용여부 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L12 |
| 5 | 삭제 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L12 |
| 6 | editTy | editTy | hidden | - | - | - | ${jobChrgVO.editTy} | - | 화면 간 전달 값 · L34 |
| 7 | jobChrgCdId | jobChrgCdId | hidden | - | - | - | ${jobChrgVO.jobChrgCdId} | - | 화면 간 전달 값 · L35 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addRow() | 화면 내 처리 | cobz/jobchrg/JobChrgCodeRegist.jsp:L7, cobz/jobchrg/JobChrgCodeRegist.jsp:L82 |
| 2 | 저장 | click | 비동기 저장, 목록 조회 | Ajax form submit(동기, JSON) | /cobz/jobchrg/code/ajaxSave.do, /cobz/jobchrg/list.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cobz/jobchrg/JobChrgCodeRegist.jsp:L8, cobz/jobchrg/JobChrgCodeRegist.jsp:L106 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.lowerCnt > 0}"> | 조건부 표시 — r.lowerCnt > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L41 |
| JSTL <c:if> | <c:if test="${r.useAt == 'N'}"> | 조건부 표시 — r.useAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${r.lowerCnt < 1}"> | 조건부 표시 — r.lowerCnt < 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L46 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L30 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L7 |
| <form:form> | <form:form commandName="jobChrgVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (editTy, jobChrgCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L34 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L143 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L141 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L95 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L143 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L83 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L38 |

화면 스크립트 함수: `fn_addRow()` L82, `fn_delRow()` L93, `fn_save()` L106

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 저장 (/cobz/jobchrg/code/ajaxSave.do) | 호출 | editTy, jobChrgCdId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| JobChrgList (/cobz/jobchrg/list.do) | 부모창 이동 | editTy, jobChrgCdId | 부모창 form submit 후 닫기 | React: onClose 콜백에서 목록 재조회 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_930501_01-001 | FN | '표 #1' 목록에 업무담당 코드, 업무담당코드명, 정렬번호, 사용여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_930501_01-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-COM_930501_01-003 | FN | [저장] 기능을 제공해야 한다 — 비동기 저장, 목록 조회 (/cobz/jobchrg/code/ajaxSave.do, /cobz/jobchrg/list.do). | 유지 | 상 | ④-2 |
| REQ-UI-COM_930501_01-004 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_930501_01-005 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_930501_01-006 | DT | 화면에서 사용하는 서버 요청 3건(/cobz/jobchrg/code/regist.do, /cobz/jobchrg/code/ajaxSave.do, /cobz/jobchrg/list.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_930501_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [COM_930501_02] 업무 담당자 관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_930501_02 / 업무 담당자 관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cobz/jobchrg/JobChrgList.jsp (107 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cobz/jobchrg/list.do); JobChrgController.list → /cobz/jobchrg/list.do; JobChrgController.list → /cobz/jobchrg/search.do |
| 호출 파라미터 | jobChrgId, excelTmplatNm |
| 화면 목적 | 관리부서 담당자가 업무 담당자 관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 최신여부, 업무담당 코드, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cobz/jobchrg/JobChrgList.jsp:L11-L43 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.jobChrgId}'); | cobz/jobchrg/JobChrgList.jsp:L53-L89 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/jobchrg/JobChrgList.jsp:L91 |
| 버튼 영역 | 검색, 신규등록, 코드관리, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/jobchrg/JobChrgList.jsp:L38-L48 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 최신여부 | lastAt | 선택(콤보) | N | 전체 | - | ${jobChrgVO.lastAt} | 고정 옵션 | 검색 조건 · L16 |
| 2 | 업무담당 코드 | jobChrgCdId | 선택(콤보) | N | 전체 | - | ${jobChrgVO.jobChrgCdId} | - | 검색 조건 · L26 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${jobChrgVO.srchTy} | 고정 옵션 | 검색 조건 · L29 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${jobChrgVO.srchWrd} | - | 검색 조건 · L35 |
| 5 | 업무담당 코드 | jobChrgCdNm | 출력(그리드) | - | - | - | ${list[].jobChrgCdNm} | - | 목록 표 #1 L53 · 정렬키 JOB_CHRG_CD_NM |
| 6 | 제목 | jobChrgSj | 출력(그리드) | - | - | - | ${list[].jobChrgSj} | - | 목록 표 #1 L53 · 정렬키 JOB_CHRG_SJ |
| 7 | 담당자 | jobChrgUserNms | 출력(그리드) | - | - | - | ${list[].jobChrgUserNms} | - | 목록 표 #1 L53 · 정렬키 JOB_CHRG_USER_NMS |
| 8 | 최신여부 | lastAt | 출력(그리드) | - | - | - | ${list[].lastAt} | - | 목록 표 #1 L53 · 정렬키 LAST_AT |
| 9 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L53 · 정렬키 UPD_DT |
| 10 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L53 · 정렬키 UPD_USER_NM |
| 11 | jobChrgId | jobChrgId | hidden | - | - | - | ${jobChrgVO.jobChrgId} | - | 화면 간 전달 값 · L6 |
| 12 | excelTmplatNm | excelTmplatNm | hidden | - | - | - | ${jobChrgVO.excelTmplatNm} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cobz/jobchrg/search.do / goAction | 페이지 새로고침(목록 재조회) | cobz/jobchrg/JobChrgList.jsp:L38 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/jobchrg/regist.do / goAction | 페이지 이동(새로고침) | cobz/jobchrg/JobChrgList.jsp:L46 |
| 3 | 코드관리 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cobz/jobchrg/code/regist.do / fn_CodeMng | 화면 내 처리 | cobz/jobchrg/JobChrgList.jsp:L47, cobz/jobchrg/JobChrgList.jsp:L102 |
| 4 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cobz/jobchrg/exceldown.do / goAction | 엑셀 파일 다운로드 | cobz/jobchrg/JobChrgList.jsp:L48 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cobz/jobchrg/view.do / fn_view | 페이지 이동(새로고침) | cobz/jobchrg/JobChrgList.jsp:L53 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.lastAt == 'Y'}"> | 조건부 표시 — r.lastAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L81 |
| JSTL <c:if> | <c:if test="${r.lastAt != 'Y'}"> | 조건부 표시 — r.lastAt != 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L82 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L75 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="jobChrgVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (jobChrgId, excelTmplatNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobChrgCdId" queryKey="chrgCodeList"> | 공통 조회(chrgCodeList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="chrgCodeList" /> + 참조 데이터 API | L26 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L91 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L38 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L91 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L66 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L104 |

화면 스크립트 함수: `fn_view()` L98, `fn_CodeMng()` L102

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| JobChrgRegist (/cobz/jobchrg/regist.do) | 이동 | jobChrgId, excelTmplatNm | 페이지 이동(form submit) | React: navigate(route, state) |
| JobChrgCodeRegist (/cobz/jobchrg/code/regist.do) | 이동 | jobChrgId, excelTmplatNm | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cobz/jobchrg/exceldown.do) | 호출 | jobChrgId, excelTmplatNm | 파일 다운로드 | React: Blob 다운로드 |
| JobChrgView (/cobz/jobchrg/view.do) | 이동 | jobChrgId, excelTmplatNm | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_930501_02-001 | FN | 검색 조건(최신여부, 업무담당 코드, 검색구분, 검색어)으로 업무 담당자 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_930501_02-002 | FN | '검색 결과 총 n 건' 목록에 업무담당 코드, 제목, 담당자, 최신여부, 등록일, 등록자 컬럼을 표시해야 한다 (정렬: 업무담당 코드, 제목, 담당자, 최신여부, 등록일, 등록자) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_930501_02-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/jobchrg/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_930501_02-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/jobchrg/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_930501_02-005 | FN | [코드관리] 기능을 제공해야 한다 — 등록 화면 (/cobz/jobchrg/code/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_930501_02-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cobz/jobchrg/exceldown.do). | 유지 | 상 | ④-4 |
| REQ-FN-COM_930501_02-007 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-COM_930501_02-008 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_930501_02-009 | DT | 화면에서 사용하는 서버 요청 7건(/cobz/jobchrg/list.do, /cobz/jobchrg/search.do, /cobz/jobchrg/regist.do, /cobz/jobchrg/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_930501_02-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 코드관리, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_930501_02-011 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.3 [COM_930501_03] 업무 담당자 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_930501_03 / 업무 담당자 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cobz/jobchrg/JobChrgRegist.jsp (210 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | JobChrgController.regist → /cobz/jobchrg/regist.do; JobChrgController.modify → /cobz/jobchrg/modify.do; JobChrgController.save → /cobz/jobchrg/save.do |
| 호출 파라미터 | jobChrgId, jobChrgUserIdArr, jobChrgUserBgndeArr |
| 화면 목적 | 관리부서 담당자가 업무 담당자 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(7개 컬럼) | - | cobz/jobchrg/JobChrgRegist.jsp:L69-L118 |
| 입력/표시 영역 — 표 #1 | 업무담당 코드, 제목, 내용, 파일첨부 | 항목 4개 · 필수 2개 | cobz/jobchrg/JobChrgRegist.jsp:L13-L51 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cobz/jobchrg/JobChrgRegist.jsp:L45 |
| 버튼 영역 | 추가, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/jobchrg/JobChrgRegist.jsp:L61-L123 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | jobChrgUserSe | 출력(그리드) | - | - | - | ${list[].jobChrgUserSe} | - | 목록 표 #2 L69 |
| 2 | 부서 | jobChrgUserDeptNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserDeptNm} | - | 목록 표 #2 L69 |
| 3 | 이름 | jobChrgUserNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserNm} | - | 목록 표 #2 L69 |
| 4 | 직급 | jobChrgUserClsfNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserClsfNm} | - | 목록 표 #2 L69 |
| 5 | 알림여부 | ntcnAt | 출력(그리드) | - | - | - | ${list[].ntcnAt} | - | 목록 표 #2 L69 |
| 6 | 비고 | jobChrgUserRm | 출력(그리드) | - | - | - | ${list[].jobChrgUserRm} | - | 목록 표 #2 L69 |
| 7 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L69 |
| 8 | 업무담당 코드 | jobChrgCdId | 선택(콤보) | Y | 선택 | - | ${jobChrgVO.jobChrgCdId} | 모델 목록(동적 옵션) | 입력 · 표 #1 L13 |
| 9 | 제목 | jobChrgSj | 텍스트 | Y | - | 최대 500 byte | ${jobChrgVO.jobChrgSj} | - | 입력 · 표 #1 L13 |
| 10 | 내용 | jobChrgCn | 장문(textarea) | N | - | 최대 4000 byte | ${jobChrgVO.jobChrgCn} | - | 입력 · 표 #1 L13 |
| 11 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 12 | jobChrgId | jobChrgId | hidden | - | - | - | ${jobChrgVO.jobChrgId} | - | 화면 간 전달 값 · L10 |
| 13 | jobChrgUserIdArr | jobChrgUserIdArr | hidden | - | - | - | ${jobChrgVO.jobChrgUserIdArr} | - | 화면 간 전달 값 · L63 |
| 14 | jobChrgUserBgndeArr | jobChrgUserBgndeArr | hidden | - | - | - | ${jobChrgVO.jobChrgUserBgndeArr} | - | 화면 간 전달 값 · L64 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cobz/jobchrg/JobChrgRegist.jsp:L61 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cobz/jobchrg/list.do / goAction | 페이지 새로고침(목록 재조회) | cobz/jobchrg/JobChrgRegist.jsp:L121 |
| 3 | 저장 | click | 저장 처리 | form submit(POST) | /cobz/jobchrg/save.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/jobchrg/JobChrgRegist.jsp:L122, cobz/jobchrg/JobChrgRegist.jsp:L177 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cobz/jobchrg/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/jobchrg/JobChrgRegist.jsp:L123 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty empty jobChrgVO.jobChrgId}"> | 데이터 존재 여부에 따른 표시 — empty empty jobChrgVO.jobChrgId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${empty jobChrgVO.jobChrgId}"> | 데이터 존재 여부에 따른 표시 — empty jobChrgVO.jobChrgId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L23 |
| JSTL <c:if> | <c:if test="${r.ntcnAt == 'Y'}"> | 조건부 표시 — r.ntcnAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L103 |
| JSTL <c:if> | <c:if test="${r.ntcnAt == 'N'}"> | 조건부 표시 — r.ntcnAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L107 |
| JSTL <c:if> | <c:if test="${!empty jobChrgVO.jobChrgId}"> | 데이터 존재 여부에 따른 표시 — !empty jobChrgVO.jobChrgId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L123 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="selectFlag" value="${true}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L22 |
| JSTL <c:set> | <c:set var="selectFlag" value="${false}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L23 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L27 |
| JSTL <c:forEach> | <c:forEach items="${ulist }" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L91 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="jobChrgVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (jobChrgId, jobChrgUserIdArr, jobChrgUserBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobChrgUserSeArr" queryKey="selectCodeList" paramVal="COM_904"> | 공통코드 COM_904(담당자구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_904" /> + /api/codes/COM_904 | L94 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L45 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="jobChrgVO" staticJavascript="false" xhtml="true" cdata="fa | Commons Validator 클라이언트 검증 스크립트 생성(jobChrgVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L121 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L45 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L178 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L123 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L61 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L155 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L114 |

화면 스크립트 함수: `fn_setUserInfo()` L159, `fn_save()` L177

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | jobChrgId, jobChrgUserIdArr, jobChrgUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| JobChrgList (/cobz/jobchrg/list.do) | 이동 | jobChrgId, jobChrgUserIdArr, jobChrgUserBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cobz/jobchrg/delete.do) | 처리 | jobChrgId, jobChrgUserIdArr, jobChrgUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_930501_03-001 | FN | '표 #2' 목록에 구분, 부서, 이름, 직급, 알림여부, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_930501_03-002 | FN | 업무담당 코드, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 업무담당 코드, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_930501_03-003 | FN | [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_930501_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/jobchrg/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_930501_03-005 | FN | [저장] 기능을 제공해야 한다 — 저장 처리 (/cobz/jobchrg/save.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_930501_03-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/jobchrg/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_930501_03-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_930501_03-008 | DT | 화면에서 사용하는 서버 요청 6건(/cobz/jobchrg/regist.do, /cobz/jobchrg/modify.do, /cobz/jobchrg/save.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_930501_03-009 | BR | 필수 항목(업무담당 코드, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_930501_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_930501_03-011 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.4 [COM_930501_04] 업무 담당자 관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_930501_04 / 업무 담당자 관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cobz/jobchrg/JobChrgView.jsp (102 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | JobChrgController.view → /cobz/jobchrg/view.do |
| 호출 파라미터 | jobChrgId |
| 화면 목적 | 관리부서 담당자가 업무 담당자 관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cobz/jobchrg/JobChrgView.jsp:L54-L88 |
| 입력/표시 영역 — 표 #1 | 업무담당 코드, 최신여부, 등록자, 등록일, 제목, 내용, 파일첨부 | 항목 7개 | cobz/jobchrg/JobChrgView.jsp:L9-L49 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/jobchrg/JobChrgView.jsp:L43 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/jobchrg/JobChrgView.jsp:L93-L97 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | jobChrgUserSeNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserSeNm} | - | 목록 표 #2 L54 |
| 2 | 부서 | jobChrgUserDeptNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserDeptNm} | - | 목록 표 #2 L54 |
| 3 | 이름 | jobChrgUserNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserNm} | - | 목록 표 #2 L54 |
| 4 | 직급 | jobChrgUserClsfNm | 출력(그리드) | - | - | - | ${list[].jobChrgUserClsfNm} | - | 목록 표 #2 L54 |
| 5 | 알림여부 | ntcnAt | 출력(그리드) | - | - | - | ${list[].ntcnAt} | - | 목록 표 #2 L54 |
| 6 | 비고 | jobChrgUserRm | 출력(그리드) | - | - | - | ${list[].jobChrgUserRm} | - | 목록 표 #2 L54 |
| 7 | 업무담당 코드 | jobChrgCdNm | 표시(조회) | - | - | - | ${jobChrgVO.jobChrgCdNm} | - | 출력 · 표 #1 L9 |
| 8 | 최신여부 | lastAt | 표시(조회) | - | - | - | ${jobChrgVO.lastAt} | - | 출력 · 표 #1 L9 |
| 9 | 등록자 | updUserNm | 표시(조회) | - | - | - | ${jobChrgVO.updUserNm} | - | 출력 · 표 #1 L9 |
| 10 | 등록일 | updDt | 표시(조회) | - | - | date | ${jobChrgVO.updDt} | - | 출력 · 표 #1 L9 |
| 11 | 제목 | jobChrgSj | 표시(조회) | - | - | 최대 500 byte | ${jobChrgVO.jobChrgSj} | - | 출력 · 표 #1 L9 |
| 12 | 내용 | jobChrgCn | 장문(textarea) | - | - | 최대 4000 byte | ${jobChrgVO.jobChrgCn} | - | 출력 · 표 #1 L9 |
| 13 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 14 | jobChrgId | jobChrgId | hidden | - | - | - | ${jobChrgVO.jobChrgId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cobz/jobchrg/search.do / goSrchList | 화면 내 처리 | cobz/jobchrg/JobChrgView.jsp:L93 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/jobchrg/regist.do / goAction | 페이지 이동(새로고침) | cobz/jobchrg/JobChrgView.jsp:L94 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cobz/jobchrg/modify.do / goAction | 페이지 이동(새로고침) | cobz/jobchrg/JobChrgView.jsp:L96 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cobz/jobchrg/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/jobchrg/JobChrgView.jsp:L97 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${jobChrgVO.lastAt == 'Y'}"> | 조건부 표시 — jobChrgVO.lastAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L21 |
| JSTL <c:if> | <c:if test="${jobChrgVO.lastAt != 'Y'}"> | 조건부 표시 — jobChrgVO.lastAt != 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L22 |
| JSTL <c:if> | <c:if test="${r.ntcnAt ==  'Y'}"> | 조건부 표시 — r.ntcnAt ==  'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L81 |
| JSTL <c:if> | <c:if test="${r.ntcnAt ==  'N'}"> | 조건부 표시 — r.ntcnAt ==  'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L82 |
| JSTL <c:if> | <c:if test="${jobChrgVO.calBtn && jobChrgVO.lastAt == 'Y'}"> | 조건부 표시 — jobChrgVO.calBtn && jobChrgVO.lastAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L95 |
| JSTL <c:forEach> | <c:forEach items="${ulist }" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L74 |
| <spring:message> | 다국어 메시지 키 22건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="jobChrgVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (jobChrgId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L43 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L94 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L97 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| JobChrgList (/cobz/jobchrg/search.do) | 이동 | jobChrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| JobChrgRegist (/cobz/jobchrg/regist.do) | 이동 | jobChrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| JobChrgRegist (/cobz/jobchrg/modify.do) | 이동 | jobChrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cobz/jobchrg/delete.do) | 처리 | jobChrgId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_930501_04-001 | FN | '표 #2' 목록에 구분, 부서, 이름, 직급, 알림여부, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_930501_04-002 | FN | 업무담당 코드, 최신여부, 등록자, 등록일, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_930501_04-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/jobchrg/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_930501_04-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/jobchrg/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_930501_04-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/jobchrg/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_930501_04-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/jobchrg/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_930501_04-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_930501_04-008 | DT | 화면에서 사용하는 서버 요청 6건(/cobz/jobchrg/view.do, /file/fileList.do, /cobz/jobchrg/search.do, /cobz/jobchrg/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_930501_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-COM_930501_04-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_930501_01 | /cobz/jobchrg/code/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → JobChrgCodeRegist | JobChrgController.codeRegist | 등록 화면 |
| 2 | COM_930501_01 | /cobz/jobchrg/code/ajaxSave.do | POST | Ajax form submit(동기, JSON) | - | JSON {resultCd, message, ...} | JobChrgController.codeAjaxSave | 비동기 저장 |
| 3 | COM_930501_01 | /cobz/jobchrg/list.do | POST | 부모창 form submit | - | ModelAndView → JobChrgList | JobChrgController.list (GenericController) | 목록 조회 |
| 4 | COM_930501_02 | /cobz/jobchrg/list.do | POST | 화면 진입(GET/POST) | lastAt, jobChrgCdId, srchTy, srchWrd | ModelAndView → JobChrgList | JobChrgController.list (GenericController) | 목록 조회 |
| 5 | COM_930501_02 | /cobz/jobchrg/search.do | POST | 화면 진입(GET/POST) | lastAt, jobChrgCdId, srchTy, srchWrd | ModelAndView → JobChrgList | JobChrgController.list (GenericController) | 목록 조회 |
| 6 | COM_930501_02 | /cobz/jobchrg/regist.do | POST | form submit(POST) | lastAt, jobChrgCdId, srchTy, srchWrd | ModelAndView → JobChrgRegist | JobChrgController.regist | 등록 화면 |
| 7 | COM_930501_02 | /cobz/jobchrg/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | JobChrgController.exceldown | 엑셀 다운로드 |
| 8 | COM_930501_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 9 | COM_930501_02 | /cobz/jobchrg/view.do | POST | form submit(POST) | lastAt, jobChrgCdId, srchTy, srchWrd | ModelAndView → JobChrgView | JobChrgController.view (GenericController) | 상세 조회 |
| 10 | COM_930501_02 | /cobz/jobchrg/code/regist.do | POST | 스크립트 처리(URL 참조) | lastAt, jobChrgCdId, srchTy, srchWrd | ModelAndView → JobChrgCodeRegist | JobChrgController.codeRegist | 등록 화면 |
| 11 | COM_930501_03 | /cobz/jobchrg/regist.do | POST | 화면 진입(GET/POST) | jobChrgCdId, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgRegist | JobChrgController.regist | 등록 화면 |
| 12 | COM_930501_03 | /cobz/jobchrg/modify.do | POST | 화면 진입(GET/POST) | jobChrgCdId, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgRegist | JobChrgController.modify (GenericController) | 수정 화면 |
| 13 | COM_930501_03 | /cobz/jobchrg/save.do | POST | 화면 진입(GET/POST) | jobChrgCdId, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgRegist | JobChrgController.save | 저장 처리 |
| 14 | COM_930501_03 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 15 | COM_930501_03 | /cobz/jobchrg/list.do | POST | form submit(POST) | jobChrgCdId, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgList | JobChrgController.list (GenericController) | 목록 조회 |
| 16 | COM_930501_03 | /cobz/jobchrg/delete.do | POST | confirm 후 form submit(POST) | jobChrgCdId, jobChrgSj, jobChrgCn, unityId | 리다이렉트(PRG) | JobChrgController.delete (GenericController) | 삭제 처리 |
| 17 | COM_930501_04 | /cobz/jobchrg/view.do | POST | 화면 진입(GET/POST) | jobChrgCdNm, lastAt, updUserNm, updDt, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgView | JobChrgController.view (GenericController) | 상세 조회 |
| 18 | COM_930501_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 19 | COM_930501_04 | /cobz/jobchrg/search.do | POST | 스크립트 처리 | - | ModelAndView → JobChrgList | JobChrgController.list (GenericController) | 목록 조회 |
| 20 | COM_930501_04 | /cobz/jobchrg/regist.do | POST | form submit(POST) | jobChrgCdNm, lastAt, updUserNm, updDt, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgRegist | JobChrgController.regist | 등록 화면 |
| 21 | COM_930501_04 | /cobz/jobchrg/modify.do | POST | form submit(POST) | jobChrgCdNm, lastAt, updUserNm, updDt, jobChrgSj, jobChrgCn, unityId | ModelAndView → JobChrgRegist | JobChrgController.modify (GenericController) | 수정 화면 |
| 22 | COM_930501_04 | /cobz/jobchrg/delete.do | POST | confirm 후 form submit(POST) | jobChrgCdNm, lastAt, updUserNm, updDt, jobChrgSj, jobChrgCn, unityId | 리다이렉트(PRG) | JobChrgController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_930501_01 | jobChrgVO | /api/cobz/jobchrg/new | GET | - | { jobChrgVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| COM_930501_01 | /cobz/jobchrg/code/ajaxSave.do | /api/cobz/jobchrg | POST | body: JobChrgVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_930501_02 | list | /api/cobz/jobchrg | GET | ?lastAt&jobChrgCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobChrgCdNm, jobChrgSj, jobChrgUserNms, lastAt, updDt, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_930501_02 | /cobz/jobchrg/regist.do | /api/cobz/jobchrg/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_930501_02 | /cobz/jobchrg/exceldown.do | /api/cobz/jobchrg/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| COM_930501_02 | /cobz/jobchrg/view.do | /api/cobz/jobchrg/{jobChrgId} | GET | path: jobChrgId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_930501_03 | jobChrgVO | /api/cobz/jobchrg/new | GET | - | { jobChrgVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| COM_930501_03 | /cobz/jobchrg/list.do | /api/cobz/jobchrg | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_930501_03 | /cobz/jobchrg/delete.do | /api/cobz/jobchrg/{jobChrgId} | DELETE | path: jobChrgId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| COM_930501_04 | jobChrgVO | /api/cobz/jobchrg/{jobChrgId} | GET | path: jobChrgId | { jobChrgVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_930501_04 | /cobz/jobchrg/search.do | /api/cobz/jobchrg | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_930501_04 | /cobz/jobchrg/regist.do | /api/cobz/jobchrg/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| chrgCodeList | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=chrgCodeList) | /api/ref/chrgCodeList | React Query, 화면 진입 시 조회 |
| COM_904 | 담당자구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_904 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| COM_930501_02 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| COM_930501_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| COM_930501_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | COM_930501_01 | COM_930501_02 | COM_930501_03 | COM_930501_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COBZ_JOBCHRG | 업무담당자관리 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_JOBCHRG_CODE | 업무담당자구분관리 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_930501_01 | JobChrgController | JobChrgServiceImpl | JobChrgMapper | cobz/jobchrg/JobChrgMapper.xml |
| COM_930501_02 | JobChrgController | JobChrgServiceImpl | JobChrgMapper | cobz/jobchrg/JobChrgMapper.xml |
| COM_930501_03 | JobChrgController | JobChrgServiceImpl | JobChrgMapper | cobz/jobchrg/JobChrgMapper.xml |
| COM_930501_04 | JobChrgController | JobChrgServiceImpl | JobChrgMapper | cobz/jobchrg/JobChrgMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cobz/jobchrg/new | GET | JobChrgController.codeRegist → JobChrgServiceImpl → JobChrgMapper | - | { jobChrgVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobchrg | POST | JobChrgController.codeAjaxSave → JobChrgServiceImpl → JobChrgMapper | body: JobChrgVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobchrg | GET | JobChrgController.list → JobChrgServiceImpl → JobChrgMapper | ?lastAt&jobChrgCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobChrgCdNm, jobChrgSj, jobChrgUserNms, lastAt, updDt, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobchrg/excel | GET | JobChrgController.exceldown → JobChrgServiceImpl → JobChrgMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobchrg/{jobChrgId} | GET | JobChrgController.view → JobChrgServiceImpl → JobChrgMapper | path: jobChrgId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobchrg/{jobChrgId} | DELETE | JobChrgController.delete → JobChrgServiceImpl → JobChrgMapper | path: jobChrgId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | COM_930501_03 | 데이터 존재 여부에 따른 표시: !empty jobChrgVO.jobChrgId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/jobchrg/JobChrgRegist.jsp:L123 |
| BR-002 | COM_930501_04 | 조건부 표시: jobChrgVO.calBtn && jobChrgVO.lastAt == 'Y' 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/jobchrg/JobChrgView.jsp:L96 |
| BR-003 | COM_930501_04 | 조건부 표시: jobChrgVO.calBtn && jobChrgVO.lastAt == 'Y' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/jobchrg/JobChrgView.jsp:L97 |
| BR-004 | 전 화면 | trsmChrgUserArr() — 메일알림을 받을 담당자를 array로 리턴 | 서버(ServiceImpl) | 백엔드 서비스 유지 | JobChrgUserServiceImpl.java:L36 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| len > 0) sortSn.eq(len-1).val(len); } // row삭제 function fn_delRow(obj, jobChrgCdId, lowerCnt){ if(lowerCnt > 0 | 스크립트 검증 | 하위 정보를 먼저 삭제해 주세요. | JS | Zod refine / 서버 검증 | cobz/jobchrg/JobChrgCodeRegist.jsp:L89 |
| 업무담당 코드(jobChrgCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/jobchrg/JobChrgRegist.jsp:L20 |
| 제목(jobChrgSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/jobchrg/JobChrgRegist.jsp:L34 |
| 업무담당 코드(jobChrgCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateJobChrgVO) | Zod 스키마 + 서버 @Valid | validator/cobz/jobchrg/JobChrg.xml |
| 제목(jobChrgSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateJobChrgVO) | Zod 스키마 + 서버 @Valid | validator/cobz/jobchrg/JobChrg.xml |
| 내용(jobChrgCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateJobChrgVO) | Zod 스키마 + 서버 @Valid | validator/cobz/jobchrg/JobChrg.xml |
| jobChrgUser.length == 0 && jobChrgUser.get(0) == null | 스크립트 검증 | 업무담당자를 추가하세요. | JS | Zod refine / 서버 검증 | cobz/jobchrg/JobChrgRegist.jsp:L183 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 하위 정보를 먼저 삭제해 주세요. | alert() → Toast | cobz/jobchrg/JobChrgCodeRegist.jsp:L95 |
| MSG-002 | 알림 | 구분을 추가하세요. | alert() → Toast | cobz/jobchrg/JobChrgCodeRegist.jsp:L110 |
| MSG-003 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cobz/jobchrg/JobChrgCodeRegist.jsp:L119 |
| MSG-004 | 알림 | 업무담당자를 추가하세요. | alert() → Toast | cobz/jobchrg/JobChrgRegist.jsp:L184 |
| MSG-005 | 알림 | 업무담당자의 대상구분을 선택하세요 | alert() → Toast | cobz/jobchrg/JobChrgRegist.jsp:L194 |
| MSG-006 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cobz/jobchrg/JobChrgRegist.jsp:L205 |
| MSG-007 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cobz/jobchrg/JobChrgRegist.jsp:L123 |
| MSG-008 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 업무담당ID (job.jobChrgId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 업무담당 코드 (job.jobChrgCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 제목 (common.sj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 담당자 (dept.chrgUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 최신여부 (job.lastAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 등록일 (common.rgsDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 등록자 (common.rgsUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 업무담당자관리 (job.jobChrgInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 코드관리 (job.mngCode) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 업무담당자 관리 목록 (/cobz/jobchrg/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_930501_01 |
| 업무담당자 관리 검색 (/cobz/jobchrg/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_930501_02 |
| 업무담당자 관리 상세조회 (/cobz/jobchrg/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC COM_930501_03 |
| 업무담당자 관리 등록화면 (/cobz/jobchrg/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC COM_930501_04 |
| 업무담당자 관리 수정화면 (/cobz/jobchrg/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC COM_930501_05 |
| 업무담당자 관리 입력처리 (/cobz/jobchrg/save.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_930501_06 |
| 업무담당자 관리 삭제처리 (/cobz/jobchrg/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_930501_07 |
| 업무담당자 관리 inc화면 (/cobz/jobchrg/incView.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_930501_08 |
| 업무담당자 관리 팝업화면 (/cobz/jobchrg/popupView.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_930501_09 |
| 업무담당자 관리 엑셀다운 (/cobz/jobchrg/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC COM_930501_10 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 30곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: editTy, jobChrgCdId, jobChrgId, excelTmplatNm, jobChrgUserIdArr, jobChrgUserBgndeArr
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
| COM_930501_01 | /cobz/jobchrg/code/regist.do | /cobz/jobchrg/new , /cobz/jobchrg/:jobChrgCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| COM_930501_02 | /cobz/jobchrg/list.do, /cobz/jobchrg/search.do | /cobz/jobchrg | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| COM_930501_03 | /cobz/jobchrg/regist.do, /cobz/jobchrg/modify.do, /cobz/jobchrg/save.do | /cobz/jobchrg/new , /cobz/jobchrg/:jobChrgId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| COM_930501_04 | /cobz/jobchrg/view.do | /cobz/jobchrg/:jobChrgId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_930501_02 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_930501_01, COM_930501_02, COM_930501_03, COM_930501_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_930501_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_930501_01, COM_930501_02, COM_930501_03, COM_930501_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_930501_02, COM_930501_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_930501_01, COM_930501_03, COM_930501_04 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | COM_930501_03 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | COM_930501_03 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | COM_930501_04 |  |
| 업무 | <JobChrgCodeRegist /> | cobz/jobchrg/JobChrgCodeRegist.jsp | COM_930501_01 | 등록·수정 |
| 업무 | <JobChrgList /> | cobz/jobchrg/JobChrgList.jsp | COM_930501_02 | 목록 |
| 업무 | <JobChrgRegist /> | cobz/jobchrg/JobChrgRegist.jsp | COM_930501_03 | 등록·수정 |
| 업무 | <JobChrgView /> | cobz/jobchrg/JobChrgView.jsp | COM_930501_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_930501_01, COM_930501_02, COM_930501_03, COM_930501_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_930501_01, COM_930501_02, COM_930501_03, COM_930501_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_930501_01 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | COM_930501_01, COM_930501_03, COM_930501_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-005 | COM_930501_03 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_930501_01, COM_930501_02, COM_930501_03, COM_930501_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_930501_01 | REQ-FN-COM_930501_01-001 — '표 #1' 목록에 업무담당 코드, 업무담당코드명, 정렬번호, 사용여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_01 | REQ-FN-COM_930501_01-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_01 | REQ-FN-COM_930501_01-003 — [저장] 기능을 제공해야 한다 — 비동기 저장, 목록 조회 (/cobz/jobchrg/code/ajaxSave.do, /cobz/jobchrg/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_01 | REQ-SC-COM_930501_01-007 — 버튼유형(COM_020) 권한에 따라 [추가, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-001 — 검색 조건(최신여부, 업무담당 코드, 검색구분, 검색어)으로 업무 담당자 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-002 — '검색 결과 총 n 건' 목록에 업무담당 코드, 제목, 담당자, 최신여부, 등록일, 등록자 컬럼을 표시해야 한다 (정렬: 업무담당 코드, 제목, 담당자, 최신여부, 등록일, 등록자 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/jobchrg/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/jobchrg/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-005 — [코드관리] 기능을 제공해야 한다 — 등록 화면 (/cobz/jobchrg/code/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cobz/jobchrg/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-007 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-SC-COM_930501_02-010 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 코드관리, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_02 | REQ-FN-COM_930501_02-011 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-001 — '표 #2' 목록에 구분, 부서, 이름, 직급, 알림여부, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-002 — 업무담당 코드, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 업무담당 코드, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-003 — [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/jobchrg/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-005 — [저장] 기능을 제공해야 한다 — 저장 처리 (/cobz/jobchrg/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/jobchrg/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-BR-COM_930501_03-009 — 필수 항목(업무담당 코드, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-SC-COM_930501_03-010 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_03 | REQ-FN-COM_930501_03-011 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-001 — '표 #2' 목록에 구분, 부서, 이름, 직급, 알림여부, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-002 — 업무담당 코드, 최신여부, 등록자, 등록일, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/jobchrg/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/jobchrg/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/jobchrg/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/jobchrg/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-SC-COM_930501_04-009 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_930501_04 | REQ-FN-COM_930501_04-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
