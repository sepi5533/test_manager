# JSP → React 전환 요구사항 정의서 — CPW_070503 서약서 제출 현황

> 근거: `blueit/docs/screen_analize.pdf` 4.9 준법활동 관리(관리부서) No.87 · 메뉴 ID CPW_070503 · 진입 URL `/cobz/oathsttus/list.do`  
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
| 포함 범위 | CPW_070503 메뉴(준법활동 관리 > 서약서 관리 > 서약서 제출 현황) 화면 JSP 4본: OathStatsList, OathSttusList, OathSttusPopupView, OathSttusView |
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
| CPW_070503_01 | 서약서 제출 현황 목록 | 준법활동 관리 > 서약서 관리 > 서약서 제출 현황 | /WEB-INF/jsp/cobz/oath/OathStatsList.jsp | /cobz/oathsttus/stats/list.do, /cobz/oathsttus/stats/search.do | OathSttusController.statsList(), OathSttusController.statsList() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_070503_02 | 서약서 제출 현황 목록 | 준법활동 관리 > 서약서 관리 > 서약서 제출 현황 | /WEB-INF/jsp/cobz/oath/OathSttusList.jsp | /cobz/oathsttus/list.do, /cobz/oathsttus/search.do | OathSttusController.list(), OathSttusController.search() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_070503_03 | 서약서 제출 현황 팝업 | 준법활동 관리 > 서약서 관리 > 서약서 제출 현황 | /WEB-INF/jsp/cobz/oath/OathSttusPopupView.jsp | /cobz/oathsttus/popupView.do | OathSttusController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPW_070503_04 | 서약서 제출 현황 상세 | 준법활동 관리 > 서약서 관리 > 서약서 제출 현황 | /WEB-INF/jsp/cobz/oath/OathSttusView.jsp | /cobz/oathsttus/view.do | OathSttusController.view() | 상세 | N | 유지 | 상 | 상 | 엑셀 다운로드; 첨부파일 |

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
| /WEB-INF/jsp/cocm/layout/popupLayout.jsp | Tiles 팝업 레이아웃(tilespopup) | 전 화면(Tiles) | <Modal /> · <PopupLayout /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPW_070503_01] 서약서 제출 현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070503_01 / 서약서 제출 현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathStatsList.jsp (85 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cobz/oathsttus/list.do); OathSttusController.statsList → /cobz/oathsttus/stats/list.do; OathSttusController.statsList → /cobz/oathsttus/stats/search.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 서약서 제출 현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼), 페이징 | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/oath/OathStatsList.jsp:L7-L36 |
| 목록 영역 — 표 #2 | 그리드(7개 컬럼), 페이징 | 데이터: ${list} | cobz/oath/OathStatsList.jsp:L39-L75 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/oath/OathStatsList.jsp:L76 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 양식 | formCnt | 출력(그리드) | - | - | - | ${list[].formCnt} | - | 목록 표 #1 L7 |
| 2 | 제출대상 | userCnt | 출력(그리드) | - | - | - | ${list[].userCnt} | - | 목록 표 #1 L7 |
| 3 | 제출완료 | submitCnt | 출력(그리드) | - | - | - | ${list[].submitCnt} | - | 목록 표 #1 L7 |
| 4 | 미제출 | userCnt | 출력(그리드) | - | - | - | ${list[].userCnt} | - | 목록 표 #1 L7 |
| 5 | 제외 | exclCnt | 출력(그리드) | - | - | - | ${list[].exclCnt} | - | 목록 표 #1 L7 |
| 6 | 제출율(%) | statsRate | 출력(그리드) | - | - | - | ${list[].statsRate} | - | 목록 표 #1 L7 |
| 7 | 부서 | userDeptNm | 출력(그리드) | - | - | - | ${list[].userDeptNm} | - | 목록 표 #2 L39 |
| 8 | 양식 | formSj | 출력(그리드) | - | - | - | ${list[].formSj} | - | 목록 표 #2 L39 |
| 9 | 제출대상 | userCnt | 출력(그리드) | - | - | - | ${list[].userCnt} | - | 목록 표 #2 L39 |
| 10 | 제출완료 | submitCnt | 출력(그리드) | - | - | - | ${list[].submitCnt} | - | 목록 표 #2 L39 |
| 11 | 미제출 | noSubmitCnt | 출력(그리드) | - | - | - | ${list[].noSubmitCnt} | - | 목록 표 #2 L39 |
| 12 | 제외 | exclCnt | 출력(그리드) | - | - | - | ${list[].exclCnt} | - | 목록 표 #2 L39 |
| 13 | 제출율(%) | statsRate | 출력(그리드) | - | - | - | ${list[].statsRate} | - | 목록 표 #2 L39 |

**④ 버튼 및 이벤트**

_해당 없음_

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${tvo.statsRate ne '-'}"> | 조건부 표시 — tvo.statsRate ne '-' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L33 |
| JSTL <c:if> | <c:if test="${r.statsRate ne '-'}"> | 조건부 표시 — r.statsRate ne '-' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L70 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L61 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L18 |
| <form:form> | <form:form commandName="oathSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L82 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L76 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070503_01-001 | FN | '목록' 목록에 양식, 제출대상, 제출완료, 미제출, 제외, 제출율(%) 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070503_01-002 | FN | '목록' 목록에 부서, 양식, 제출대상, 제출완료, 미제출, 제외, 제출율(%) 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-DT-CPW_070503_01-003 | DT | 화면에서 사용하는 서버 요청 2건(/cobz/oathsttus/stats/list.do, /cobz/oathsttus/stats/search.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.2 [CPW_070503_02] 서약서 제출 현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070503_02 / 서약서 제출 현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathSttusList.jsp (109 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | OathSttusController.list → /cobz/oathsttus/list.do; OathSttusController.search → /cobz/oathsttus/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 서약서 제출 현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 등록기간, 대상 구분, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cobz/oath/OathSttusList.jsp:L8-L56 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(9개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cobz/oath/OathSttusList.jsp:L56-L97 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/oath/OathSttusList.jsp:L98 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/oath/OathSttusList.jsp:L51 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 등록기간 | srchBgnde | 날짜(달력) | N | - | YYYY-MM-DD | ${oathSttusVO.srchBgnde} | - | 검색 조건 · L13 |
| 2 | 기간(종료) | srchEndde | 날짜(달력) | N | - | YYYY-MM-DD | ${oathSttusVO.srchEndde} | - | 검색 조건 · L17 |
| 3 | 대상 구분 | srchTargetSe | 선택(콤보) | N | 전체 | - | ${oathSttusVO.srchTargetSe} | 공통코드 COM_908(대상 구분) | 검색 조건 · L24 |
| 4 | 상태 | sttusCdId | 선택(콤보) | N | 전체 | - | ${oathSttusVO.sttusCdId} | 고정 옵션 | 검색 조건 · L30 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${oathSttusVO.srchTy} | 고정 옵션 | 검색 조건 · L42 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${oathSttusVO.srchWrd} | - | 검색 조건 · L48 |
| 7 | 대상 구분 | targetSeNm | 출력(그리드) | - | - | - | ${list[].targetSeNm} | - | 목록 표 #1 L56 · 정렬키 TARGET_SE |
| 8 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L56 · 정렬키 PLAN_SJ |
| 9 | 양식 | formCnt | 출력(그리드) | - | - | - | ${list[].formCnt} | - | 목록 표 #1 L56 · 정렬키 FORM_CNT |
| 10 | 제출대상 | userCnt | 출력(그리드) | - | - | - | ${list[].userCnt} | - | 목록 표 #1 L56 · 정렬키 USER_CNT |
| 11 | 제출완료 | submitCnt | 출력(그리드) | - | - | - | ${list[].submitCnt} | - | 목록 표 #1 L56 · 정렬키 SUBMIT_CNT |
| 12 | 제출 기간 | submitBgnde | 출력(그리드) | - | - | - | ${list[].submitBgnde} | - | 목록 표 #1 L56 · 정렬키 SUBMIT_BGNDE,SUBMIT_ENDDE |
| 13 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L56 · 정렬키 UPD_USER_NM |
| 14 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L56 · 정렬키 UPD_DE |
| 15 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L56 · 정렬키 STTUS_CD_ID |
| 16 | planId | planId | hidden | - | - | - | ${oathSttusVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cobz/oathsttus/search.do / goAction | 페이지 새로고침(목록 재조회) | cobz/oath/OathSttusList.jsp:L51 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cobz/oathsttus/view.do / fn_view | 페이지 이동(새로고침) | cobz/oath/OathSttusList.jsp:L56 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L83 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="oathSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTargetSe" queryKey="selectCodeList" paramVal="COM_908"> | 공통코드 COM_908(대상 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_908" /> + /api/codes/COM_908 | L24 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L13 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L51 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L98 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L71 |

화면 스크립트 함수: `fn_view()` L104

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| OathSttusList (/cobz/oathsttus/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| OathSttusView (/cobz/oathsttus/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070503_02-001 | FN | 검색 조건(등록기간, 대상 구분, 상태, 검색구분, 검색어)으로 서약서 제출 현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070503_02-002 | FN | '검색 결과 총 n 건' 목록에 대상 구분, 제목, 양식, 제출대상, 제출완료, 제출 기간, 등록자, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 대상 구분, 제목, 양식, 제출대상, 제출완료, 제출 기간, 등록자, 등록일, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070503_02-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathsttus/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070503_02-004 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_070503_02-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070503_02-006 | DT | 화면에서 사용하는 서버 요청 3건(/cobz/oathsttus/list.do, /cobz/oathsttus/search.do, /cobz/oathsttus/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.3 [CPW_070503_03] 서약서 제출 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070503_03 / 서약서 제출 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathSttusPopupView.jsp (148 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | OathSttusController.popupView → /cobz/oathsttus/popupView.do |
| 호출 파라미터 | formId, planId |
| 화면 목적 | 관리부서 담당자가 서약서 제출 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 파일첨부 / 제출파일 | page-header 기준 영역 구분 | cobz/oath/OathSttusPopupView.jsp |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/oath/OathSttusPopupView.jsp:L79 |
| 버튼 영역 | 프린트 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/oath/OathSttusPopupView.jsp:L126 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | formId | formId | hidden | - | - | - | ${oathSttusVO.formId} | - | 화면 간 전달 값 · L6 |
| 2 | planId | planId | hidden | - | - | - | ${oathSttusVO.planId} | - | 화면 간 전달 값 · L7 |
| 3 | itemArr | itemArr | hidden | - | - | - | ${oathSttusVO.itemArr} | - | 화면 간 전달 값 · L41 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 프린트 | click | 프린트 | 스크립트 처리 | goPrint | 화면 내 처리 | cobz/oath/OathSttusPopupView.jsp:L126 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.cnfirmWord != null}"> | 조건부 표시 — r.cnfirmWord != null | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${r.cnfirmWord == null}"> | 조건부 표시 — r.cnfirmWord == null | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L39 |
| JSTL <c:if> | <c:if test="${r.cnfirmWord != null and !empty r.cnfirmAt}"> (외 동일 1건) | 데이터 존재 여부에 따른 표시 — r.cnfirmWord != null and !empty r.cnfirmAt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L43 |
| JSTL <c:if> | <c:if test="${r.cnfirmAt eq 'Y'}"> | 조건부 표시 — r.cnfirmAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L53 |
| JSTL <c:if> | <c:if test="${oathSttusVO.atchAt == 'Y'}"> | 업무 상태(코드)에 따른 표시 분기 — oathSttusVO.atchAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L87 |
| JSTL <c:if> | <c:if test="${!empty oathSttusVO.deptNm}"> | 데이터 존재 여부에 따른 표시 — !empty oathSttusVO.deptNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L113 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L36 |
| EL 함수 cf:crlfToHtml() | ${cf:crlfToHtml(...) (외 동일 2건) | 커스텀 EL 함수(BITFunction.tld) | JS 유틸 함수로 대체 | L29 |
| <spring:message> | 다국어 메시지 키 4건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L74 |
| <form:form> | <form:form commandName="oathSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (formId, planId, itemArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> (외 동일 1건) | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L79 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L133 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070503_03-001 | FN | [프린트] 기능을 제공해야 한다 — 프린트. | 유지 | 상 | ④-1 |
| REQ-UI-CPW_070503_03-002 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-DT-CPW_070503_03-003 | DT | 화면에서 사용하는 서버 요청 1건(/cobz/oathsttus/popupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070503_03-004 | SC | 버튼유형(COM_020) 권한에 따라 [프린트] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.4 [CPW_070503_04] 서약서 제출 현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070503_04 / 서약서 제출 현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cobz/oath/OathSttusView.jsp (428 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do, /goPagination.do |
| 진입 경로 | OathSttusController.view → /cobz/oathsttus/view.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 서약서 제출 현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 서약서 계획 정보 | page-header 기준 영역 구분 | cobz/oath/OathSttusView.jsp |
| 검색 영역 | 제출여부, 양식, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cobz/oath/OathSttusView.jsp:L86-L141 |
| 입력/표시 영역 — 표 #1 | 제목, 제출 기간, 상태, 제출대상, 제출완료, 내용, 파일첨부 | 항목 7개 | cobz/oath/OathSttusView.jsp:L16-L74 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼), 페이징 | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/oath/OathSttusView.jsp:L141-L168 |
| 입력/표시 영역 — 표 #4 | 미제출 사유 | 항목 1개 | cobz/oath/OathSttusView.jsp:L194-L203 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/oath/OathSttusView.jsp:L68 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/oath/OathSttusView.jsp:L169 |
| 버튼 영역 | 기간연장, 목록, 엑셀다운, 제출종료, 검색, 알림, 통계 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/oath/OathSttusView.jsp:L47-L160 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 제출여부 | submitAt | 선택(콤보) | N | - | - | ${oathSttusVO.submitAt} | - | 검색 조건 · L91 |
| 2 | 양식 | formId | 선택(콤보) | N | 전체 | - | ${oathSttusVO.formId} | 고정 옵션 | 검색 조건 · L102 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 대상자 | - | ${oathSttusVO.srchTy} | 고정 옵션 | 검색 조건 · L117 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${oathSttusVO.srchWrd} | - | 검색 조건 · L123 |
| 5 | 제목 | planSj | 표시(조회) | - | - | - | ${oathSttusVO.planSj} | - | 출력 · 표 #1 L16 |
| 6 | 제출 기간 | submitBgnde | 날짜(달력) | - | - | YYYY-MM-DD | ${oathSttusVO.submitBgnde} | - | 출력 · 표 #1 L16 |
| 7 | 제출 기간 | submitEndde | 날짜(달력) | N | - | YYYY-MM-DD | ${oathSttusVO.submitEndde} | - | 입력 · 표 #1 L16 |
| 8 | 상태 | sttusCdNm | 표시(조회) | - | - | - | ${oathSttusVO.sttusCdNm} | - | 출력 · 표 #1 L16 |
| 9 | 제출대상 | userCnt | 표시(조회) | - | - | - | ${oathSttusVO.userCnt} | - | 출력 · 표 #1 L16 |
| 10 | 제출완료 | submitCnt | 표시(조회) | - | - | - | ${oathSttusVO.submitCnt} | - | 출력 · 표 #1 L16 |
| 11 | 내용 | planCn | 장문(textarea) | - | - | - | ${oathSttusVO.planCn} | - | 출력 · 표 #1 L16 |
| 12 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L16 |
| 13 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L141 |
| 14 | 대상자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L141 |
| 15 | 알림 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L141 |
| 16 | 양식 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L141 |
| 17 | 제출여부 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L141 |
| 18 | 제출일시 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L141 |
| 19 | 미제출 사유 | prvonsh | 텍스트 | N | - | 최대 500자 | ${oathSttusVO.prvonsh} | - | 입력 · 표 #4 L194 |
| 20 | planId | planId | hidden | - | - | - | ${oathSttusVO.planId} | - | 화면 간 전달 값 · L6 |
| 21 | targetSe | targetSe | hidden | - | - | - | ${oathSttusVO.targetSe} | - | 화면 간 전달 값 · L7 |
| 22 | userBgndeArr | userBgndeArr | hidden | - | - | - | ${oathSttusVO.userBgndeArr} | - | 화면 간 전달 값 · L182 |
| 23 | formIdArr | formIdArr | hidden | - | - | - | ${oathSttusVO.formIdArr} | - | 화면 간 전달 값 · L183 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 기간연장 | click | 제출연장하기 | form submit(POST) | /cobz/oathsttus/update.do / fn_delaySubmit | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/oath/OathSttusView.jsp:L47, cobz/oath/OathSttusView.jsp:L214 |
| 2 | 목록 | click | 목록 조회 | 스크립트 처리 | /cobz/oathsttus/search.do / goSrchList | 화면 내 처리 | cobz/oath/OathSttusView.jsp:L78 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cobz/oathsttus/exceldown.do / goAction | 엑셀 파일 다운로드 | cobz/oath/OathSttusView.jsp:L79 |
| 4 | 제출종료 | click | 제출 종료하기 | form submit(POST) | /cobz/oathsttus/update.do / fn_endSubmit | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/oath/OathSttusView.jsp:L81, cobz/oath/OathSttusView.jsp:L222 |
| 5 | 검색 | click | 검색 | Ajax POST(form 직렬화, 동기) | /cobz/oathsttus/ajaxList.do / fn_setUserFormInfoSearch | DOM 갱신 | cobz/oath/OathSttusView.jsp:L126, cobz/oath/OathSttusView.jsp:L208 |
| 6 | 알림 | click | 알림 전송 | Ajax POST(동기, JSON) | /cobz/oathsttus/ajaxTrsmSend.do / fn_trsmSend | confirm 확인 후 결과 메시지(alert) 표시 후 DOM 갱신 | cobz/oath/OathSttusView.jsp:L136, cobz/oath/OathSttusView.jsp:L230 |
| 7 | 통계 | click | 목록 조회 | 팝업(window.open) | /cobz/oathsttus/stats/list.do / fn_statsList | 팝업 표시 → 선택 값 콜백 반영 | cobz/oath/OathSttusView.jsp:L138, cobz/oath/OathSttusView.jsp:L418 |
| 8 | 알림 | click | 알림 | 스크립트 처리 | getCheckBoxAll | 화면 내 처리 | cobz/oath/OathSttusView.jsp:L160 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${oathSttusVO.sttusCdId == 'COM_024_005'}"> (외 동일 3건) | 업무 상태(코드)에 따른 표시 분기 — oathSttusVO.sttusCdId == 'COM_024_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${oathSttusVO.sttusCdId == 'COM_024_006'}"> | 업무 상태(코드)에 따른 표시 분기 — oathSttusVO.sttusCdId == 'COM_024_006'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L41 |
| JSTL <c:forEach> | <c:forEach items="${flist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L106 |
| <spring:message> | 다국어 메시지 키 50건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="oathSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 4건 (planId, targetSe, userBgndeArr, formIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L68 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp"%> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L387 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L32 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L79 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L246 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L415 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L169 |
| 조회 결과 없음 표시 | 인라인 <script> 함수 | Common.jsp callEmptyData() | <EmptyState /> | L341 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L263 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L215 |

화면 스크립트 함수: `fn_setUserFormInfoSearch()` L208 — 검색, `fn_delaySubmit()` L214 — 제출연장하기, `fn_endSubmit()` L222 — 제출 종료하기, `fn_trsmSend()` L230 — 알림 전송, `fn_prvonshDialog()` L252 — 사유입력, `fn_prvonshSave()` L296 — 사유입력 저장, `fn_drawUserFormList()` L322 — 서약서 제출 대상자 목록 그리기, `fn_setData()` L336, `fn_view()` L404, `fn_statsList()` L418

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 수정 처리 (/cobz/oathsttus/update.do) | 처리 | planId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| OathSttusList (/cobz/oathsttus/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cobz/oathsttus/exceldown.do) | 호출 | planId | 파일 다운로드 | React: Blob 다운로드 |
| 비동기 목록 조회 (/cobz/oathsttus/ajaxList.do) | 호출 | planId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxTrsmSend) (/cobz/oathsttus/ajaxTrsmSend.do) | 호출 | planId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| OathStatsList (/cobz/oathsttus/stats/list.do) | 호출 | planId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070503_04-001 | FN | 검색 조건(제출여부, 양식, 검색구분, 검색어)으로 서약서 제출 현황 상세 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070503_04-002 | FN | 제목, 제출 기간, 상태, 제출대상, 제출완료, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070503_04-003 | FN | '목록' 목록에 부서, 대상자, 알림, 양식, 제출여부, 제출일시 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070503_04-004 | FN | 미제출 사유 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070503_04-005 | FN | [기간연장] 기능을 제공해야 한다 — 제출연장하기 (/cobz/oathsttus/update.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070503_04-006 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathsttus/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070503_04-007 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cobz/oathsttus/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070503_04-008 | FN | [제출종료] 기능을 제공해야 한다 — 제출 종료하기 (/cobz/oathsttus/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070503_04-009 | FN | [검색] 기능을 제공해야 한다 — 검색 (/cobz/oathsttus/ajaxList.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_070503_04-010 | FN | [알림] 기능을 제공해야 한다 — 알림 전송 (/cobz/oathsttus/ajaxTrsmSend.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_070503_04-011 | FN | [통계] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathsttus/stats/list.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPW_070503_04-012 | FN | [알림] 기능을 제공해야 한다 — 알림. | 유지 | 상 | ④-8 |
| REQ-UI-CPW_070503_04-013 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070503_04-014 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-UI-CPW_070503_04-015 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070503_04-016 | DT | 화면에서 사용하는 서버 요청 10건(/cobz/oathsttus/view.do, /cobz/oathsttus/ajaxDelete.do, /cobz/oathsttus/ajaxInsertPrvonsh.do, /cobz/oathsttus/ajaxList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070503_04-017 | BR | 업무 상태(코드)에 따른 표시 분기 조건에서만 [기간연장] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathSttusVO.sttusCdId == 'COM_024_005'(제출중)). | 유지 | 상 | ④-1, ⑤, 6.1 |
| REQ-BR-CPW_070503_04-018 | BR | 업무 상태(코드)에 따른 표시 분기 조건에서만 [제출종료] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathSttusVO.sttusCdId == 'COM_024_005'(제출중)). | 유지 | 상 | ④-4, ⑤, 6.1 |
| REQ-BR-CPW_070503_04-019 | BR | 업무 상태(코드)에 따른 표시 분기 조건에서만 [알림] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathSttusVO.sttusCdId == 'COM_024_005'(제출중)). | 유지 | 상 | ④-6, ⑤, 6.1 |
| REQ-SC-CPW_070503_04-020 | SC | 버튼유형(COM_020) 권한에 따라 [기간연장, 목록, 엑셀다운, 제출종료, 알림, 통계] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070503_04-021 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_070503_01 | /cobz/oathsttus/stats/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → OathStatsList | OathSttusController.statsList | 목록 조회 |
| 2 | CPW_070503_01 | /cobz/oathsttus/stats/search.do | POST | 화면 진입(GET/POST) | - | ModelAndView → OathStatsList | OathSttusController.statsList | 목록 조회 |
| 3 | CPW_070503_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CPW_070503_02 | /cobz/oathsttus/list.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathSttusList | OathSttusController.list (GenericController) | 목록 조회 |
| 5 | CPW_070503_02 | /cobz/oathsttus/search.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathSttusList | OathSttusController.search (GenericController) | 목록 조회 |
| 6 | CPW_070503_02 | /cobz/oathsttus/view.do | POST | form submit(POST) | srchBgnde, srchEndde, srchTargetSe, sttusCdId, srchTy, srchWrd | ModelAndView → OathSttusView | OathSttusController.view (GenericController) | 상세 조회 |
| 7 | CPW_070503_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 8 | CPW_070503_03 | /cobz/oathsttus/popupView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → OathSttusPopupView | OathSttusController | 상세 조회 |
| 9 | CPW_070503_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 10 | CPW_070503_04 | /cobz/oathsttus/view.do | POST | 화면 진입(GET/POST) | submitAt, formId, srchTy, srchWrd, planSj, submitBgnde, submitEndde, sttusCdNm 외 5 | ModelAndView → OathSttusView | OathSttusController.view (GenericController) | 상세 조회 |
| 11 | CPW_070503_04 | /cobz/oathsttus/ajaxDelete.do | POST | Ajax POST(동기, JSON) | params 객체 | JSON (VO/ResultVO) | OathSttusController.ajaxDelete (GenericController) | 비동기 삭제 처리 |
| 12 | CPW_070503_04 | /cobz/oathsttus/ajaxInsertPrvonsh.do | POST | Ajax POST(동기, JSON) | params 객체 | JSON (VO/ResultVO) | OathSttusController.ajaxInsertPrvonsh | 비동기 등록 처리 |
| 13 | CPW_070503_04 | /cobz/oathsttus/ajaxList.do | POST | Ajax POST(form 직렬화, 동기) | form 전체 직렬화 | JSON (VO/ResultVO) | OathSttusController.ajaxList (GenericController) | 비동기 목록 조회 |
| 14 | CPW_070503_04 | /cobz/oathsttus/ajaxTrsmSend.do | POST | Ajax POST(동기, JSON) | params 객체 | JSON (VO/ResultVO) | OathSttusController.ajaxTrsmSend | 비동기 처리(ajaxTrsmSend) |
| 15 | CPW_070503_04 | /cobz/oathsttus/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | OathSttusController.exceldown (GenericController) | 엑셀 다운로드 |
| 16 | CPW_070503_04 | /cobz/oathsttus/popupView.do | POST | 팝업(window.open) | - | ModelAndView → OathSttusPopupView | OathSttusController | 상세 조회 |
| 17 | CPW_070503_04 | /cobz/oathsttus/search.do | POST | 스크립트 처리 | - | ModelAndView → OathSttusList | OathSttusController.search (GenericController) | 목록 조회 |
| 18 | CPW_070503_04 | /cobz/oathsttus/stats/list.do | POST | 팝업(window.open) | - | ModelAndView → OathStatsList | OathSttusController.statsList | 목록 조회 |
| 19 | CPW_070503_04 | /cobz/oathsttus/update.do | POST | form submit(POST) | submitAt, formId, srchTy, srchWrd, planSj, submitBgnde, submitEndde, sttusCdNm 외 5 | redirect / ModelAndView | OathSttusController.update (GenericController) | 수정 처리 |
| 20 | CPW_070503_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 21 | CPW_070503_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_070503_01 | list, tvo | /api/cobz/oathsttus/stats | GET | ?pageNo&pageSize&sort | { items: [formCnt, userCnt, submitCnt, userCnt, exclCnt, statsRate], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070503_02 | list, oathSttusVO | /api/cobz/oathsttus | GET | ?srchBgnde&srchEndde&srchTargetSe&sttusCdId&srchTy&pageNo&pageSize&sort | { items: [targetSeNm, planSj, formCnt, userCnt, submitCnt, submitBgnde], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070503_03 | cf, oathSttusVO, rlist | /api/cobz/oathsttus/{planId} | GET | path: planId | { oathSttusVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | flist, oathSttusVO | /api/cobz/oathsttus/{planId} | GET | path: planId | { oathSttusVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/ajaxDelete.do | /api/cobz/oathsttus/{planId} | DELETE | path: planId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/ajaxInsertPrvonsh.do | /api/cobz/oathsttus | POST | OathSttusViewReq(JSON) | { planId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/ajaxList.do | /api/cobz/oathsttus/list | GET | form 전체 직렬화 | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/ajaxTrsmSend.do | /api/cobz/oathsttus/trsmSend | POST | params 객체 | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/exceldown.do | /api/cobz/oathsttus/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/popupView.do | /api/cobz/oathsttus/popupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/search.do | /api/cobz/oathsttus/search | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/stats/list.do | /api/cobz/oathsttus/stats | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070503_04 | /cobz/oathsttus/update.do | /api/cobz/oathsttus/{planId} | PUT | OathSttusViewReq(JSON) | { planId } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_908 | 대상 구분 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_908 | TanStack Query, 세션 동안 유지(제안) |
| COM_024 | 업무상태[6단계] | JSP/JS에 코드값 하드코딩(COM_024_005 등) | /api/codes/COM_024 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_070503_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070503_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070503_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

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

| 테이블 | 설명 | CPW_070503_01 | CPW_070503_02 | CPW_070503_03 | CPW_070503_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COBZ_OATH_PLAN | 서약서 계획 | R, U | R, U | R, U | R, U |  |
| TB_COBZ_OATH_PLAN_FORM | 서약서 계획 양식 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_OATH_PLAN_PRSENTR | 서약서 제출자 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_OATH_PLAN_USER | 서약서 계획 대상자 | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_JOBCHRG | 업무담당자관리 | R | R | R | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R | R | R | R |  |
| TB_COBZ_OATH_FORM_HIST | 서약서 양식 이력 | R | R | R | R |  |
| TB_COBZ_OATH_FORM_ITEM_HIST | 서약서 양식 항목 이력 | R | R | R | R |  |
| TB_COBZ_OATH_PLAN_CLSF | 서약서 계획 대상직급 | R | R | R | R |  |
| TB_COBZ_OATH_PLAN_DEPT | 서약서 계획 대상 부서 | R | R | R | R |  |
| TB_COBZ_OATH_PLAN_ITEM_RESULT | 서약서 계획 항목결과 | R | R | R | R |  |
| TB_COBZ_OATH_PLAN_JOB_CHRG | 서약서 계획 대상 업무담당자 | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_070503_01 | OathSttusController | OathSttusServiceImpl | OathSttusMapper | cobz/oath/OathSttusMapper.xml |
| CPW_070503_01 | OathSttusController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070503_01 | OathSttusController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |
| CPW_070503_02 | OathSttusController | OathSttusServiceImpl | OathSttusMapper | cobz/oath/OathSttusMapper.xml |
| CPW_070503_02 | OathSttusController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070503_02 | OathSttusController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |
| CPW_070503_03 | OathSttusController | OathSttusServiceImpl | OathSttusMapper | cobz/oath/OathSttusMapper.xml |
| CPW_070503_03 | OathSttusController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070503_03 | OathSttusController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |
| CPW_070503_04 | OathSttusController | OathSttusServiceImpl | OathSttusMapper | cobz/oath/OathSttusMapper.xml |
| CPW_070503_04 | OathSttusController | OathPlanFormServiceImpl | OathPlanFormMapper | cobz/oath/OathPlanFormMapper.xml |
| CPW_070503_04 | OathSttusController | OathPlanUserServiceImpl | OathPlanUserMapper | cobz/oath/OathPlanUserMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cobz/oathsttus/stats | ?pageNo&pageSize&sort | OathSttusController.statsList → OathSttusServiceImpl → OathSttusMapper | { items: [formCnt, userCnt, submitCnt, userCnt, exclCnt, statsRate], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus | ?srchBgnde&srchEndde&srchTargetSe&sttusCdId&srchTy&pageNo&pageSize&sort | OathSttusController.list → OathSttusServiceImpl → OathSttusMapper | { items: [targetSeNm, planSj, formCnt, userCnt, submitCnt, submitBgnde], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/{planId} | path: planId | OathSttusController.ajaxDelete → OathSttusServiceImpl → OathSttusMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus | OathSttusViewReq(JSON) | OathSttusController.ajaxInsertPrvonsh → OathSttusServiceImpl → OathSttusMapper | { planId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/list | form 전체 직렬화 | OathSttusController.ajaxList → OathSttusServiceImpl → OathSttusMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/trsmSend | params 객체 | OathSttusController.ajaxTrsmSend → OathSttusServiceImpl → OathSttusMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/excel | 검색 조건 쿼리 | OathSttusController.exceldown → OathSttusServiceImpl → OathSttusMapper | Blob(xlsx) | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/popupView | - | OathSttusController.? → OathSttusServiceImpl → OathSttusMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/search | - | OathSttusController.search → OathSttusServiceImpl → OathSttusMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/stats | 검색 조건 쿼리 | OathSttusController.statsList → OathSttusServiceImpl → OathSttusMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/oathsttus/{planId} | OathSttusViewReq(JSON) | OathSttusController.update → OathSttusServiceImpl → OathSttusMapper | { planId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_070503_04 | 업무 상태(코드)에 따른 표시 분기: oathSttusVO.sttusCdId == 'COM_024_005'(제출중) 일 때 [기간연장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/oath/OathSttusView.jsp:L47 |
| BR-002 | CPW_070503_04 | 업무 상태(코드)에 따른 표시 분기: oathSttusVO.sttusCdId == 'COM_024_005'(제출중) 일 때 [제출종료] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/oath/OathSttusView.jsp:L81 |
| BR-003 | CPW_070503_04 | 업무 상태(코드)에 따른 표시 분기: oathSttusVO.sttusCdId == 'COM_024_005'(제출중) 일 때 [알림] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/oath/OathSttusView.jsp:L136 |
| BR-004 | 전 화면 | trsmTargetArr() — 알림 대상자 IdArr | 서버(ServiceImpl) | 백엔드 서비스 유지 | OathPlanUserServiceImpl.java:L21 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| !getCheckboxAt("checkArr") | 스크립트 검증 | 알림 대상자가 선택되지 않았습니다. | JS | Zod refine / 서버 검증 | cobz/oath/OathSttusView.jsp:L231 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 제출기간을 연장하시겠습니까? | confirm() → 확인 모달 | cobz/oath/OathSttusView.jsp:L215 |
| MSG-002 | 확인 | 제출기간을 종료하시겠습니까? | confirm() → 확인 모달 | cobz/oath/OathSttusView.jsp:L223 |
| MSG-003 | 알림 | 알림 대상자가 선택되지 않았습니다. | alert() → Toast | cobz/oath/OathSttusView.jsp:L232 |
| MSG-004 | 확인 | 알림 전송하시겠습니까? | confirm() → 확인 모달 | cobz/oath/OathSttusView.jsp:L235 |
| MSG-005 | 확인 | 사유를 입력하지 않으면 제출대상자로 변경됩니다. | confirm() → 확인 모달 | cobz/oath/OathSttusView.jsp:L301 |
| MSG-006 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cobz/oath/OathSttusView.jsp:L310 |
| MSG-007 | 서버 | 부서 (common.dept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 전송중 실패하였습니다. (common.msg.trsm.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 정상적으로 전송되었습니다. (common.msg.trsm.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 제출여부 (common.submitAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 제출일시 (common.submitDt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 양식 (oath.form.form) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 대상자 (oath.plan.user) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 사유 (oath.sttus.btn.prvonsh) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 제출한 서약서 보기 (oath.sttus.form) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 서약서 제출 현황 (oath.sttus.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 서약서 제출 현황 부서별 통계 (oath.sttus.stats) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 서약서제출현황 목록 (/cobz/oathsttus/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070503_01 |
| 서약서제출현황 검색 (/cobz/oathsttus/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070503_02 |
| 서약서제출현황 상세조회 (/cobz/oathsttus/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070503_03 |
| 서약서제출현황 등록화면 (/cobz/oathsttus/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_070503_04 |
| 서약서제출현황 수정화면 (/cobz/oathsttus/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_070503_05 |
| 서약서제출현황 입력처리 (/cobz/oathsttus/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070503_06 |
| 서약서제출현황 수정처리 (/cobz/oathsttus/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070503_07 |
| 서약서제출현황 삭제처리 (/cobz/oathsttus/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_070503_08 |
| 서약서제출현황 ajax목록 (/cobz/oathsttus/ajaxList.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070503_09 |
| 서약서제출현황 ajax알림 (/cobz/oathsttus/ajaxTrsmSend.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070503_10 |
| 서약서제출현황 엑셀다운 (/cobz/oathsttus/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_070503_11 |
| [기간연장] 버튼 (CPW_070503_04) | X | 조건부 | 조건부 | JSP <c:if> oathSttusVO.sttusCdId == 'COM_024_005'(제출중) | cobz/oath/OathSttusView.jsp:L47 |
| [제출종료] 버튼 (CPW_070503_04) | X | 조건부 | 조건부 | JSP <c:if> oathSttusVO.sttusCdId == 'COM_024_005'(제출중) | cobz/oath/OathSttusView.jsp:L81 |
| [알림] 버튼 (CPW_070503_04) | X | 조건부 | 조건부 | JSP <c:if> oathSttusVO.sttusCdId == 'COM_024_005'(제출중) | cobz/oath/OathSttusView.jsp:L136 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 37곳, 태그 본문 EL 직접 출력 1곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: formId, formIdArr, itemArr, planId, targetSe, userBgndeArr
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
| CPW_070503_01 | /cobz/oathsttus/stats/list.do, /cobz/oathsttus/stats/search.do | /cobz/oathsttus/stats | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070503_02 | /cobz/oathsttus/list.do, /cobz/oathsttus/search.do | /cobz/oathsttus | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070503_03 | /cobz/oathsttus/popupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_070503_04 | /cobz/oathsttus/view.do | /cobz/oathsttus/:planId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_070503_01, CPW_070503_02, CPW_070503_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_070503_01, CPW_070503_02, CPW_070503_04 |  |
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_070503_02, CPW_070503_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CPW_070503_02 |  |
| 공통 | <DatePicker /> | Zebra Datepicker | CPW_070503_02, CPW_070503_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_070503_02, CPW_070503_03, CPW_070503_04 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_070503_03, CPW_070503_04 |  |
| 공통 | <ConfirmModal /> | confirm() | CPW_070503_04 |  |
| 업무 | <OathStatsList /> | cobz/oath/OathStatsList.jsp | CPW_070503_01 | 목록 |
| 업무 | <OathSttusList /> | cobz/oath/OathSttusList.jsp | CPW_070503_02 | 목록 |
| 업무 | <OathSttusPopupView /> | cobz/oath/OathSttusPopupView.jsp | CPW_070503_03 | 팝업 |
| 업무 | <OathSttusView /> | cobz/oath/OathSttusView.jsp | CPW_070503_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_070503_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-002 | CPW_070503_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-003 | CPW_070503_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-004 | CPW_070503_03 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-005 | CPW_070503_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-006 | CPW_070503_04 | 동기 Ajax(async:false)로 처리 중 화면 멈춤 | 비동기 호출 + 로딩 표시 + 버튼 중복 클릭 방지 | 응답성·안정성 개선 | 상 |
| UX-007 | CPW_070503_04 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-008 | CPW_070503_04 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-009 | CPW_070503_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_070503_01, CPW_070503_02, CPW_070503_03, CPW_070503_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_070503_01 | REQ-FN-CPW_070503_01-001 — '목록' 목록에 양식, 제출대상, 제출완료, 미제출, 제외, 제출율(%) 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_01 | REQ-FN-CPW_070503_01-002 — '목록' 목록에 부서, 양식, 제출대상, 제출완료, 미제출, 제외, 제출율(%) 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_02 | REQ-FN-CPW_070503_02-001 — 검색 조건(등록기간, 대상 구분, 상태, 검색구분, 검색어)으로 서약서 제출 현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_02 | REQ-FN-CPW_070503_02-002 — '검색 결과 총 n 건' 목록에 대상 구분, 제목, 양식, 제출대상, 제출완료, 제출 기간, 등록자, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 대상 구분, 제 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_02 | REQ-FN-CPW_070503_02-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathsttus/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_02 | REQ-FN-CPW_070503_02-004 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_03 | REQ-FN-CPW_070503_03-001 — [프린트] 기능을 제공해야 한다 — 프린트. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_03 | REQ-SC-CPW_070503_03-004 — 버튼유형(COM_020) 권한에 따라 [프린트] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-001 — 검색 조건(제출여부, 양식, 검색구분, 검색어)으로 서약서 제출 현황 상세 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-002 — 제목, 제출 기간, 상태, 제출대상, 제출완료, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-003 — '목록' 목록에 부서, 대상자, 알림, 양식, 제출여부, 제출일시 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-004 — 미제출 사유 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-005 — [기간연장] 기능을 제공해야 한다 — 제출연장하기 (/cobz/oathsttus/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-006 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathsttus/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-007 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cobz/oathsttus/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-008 — [제출종료] 기능을 제공해야 한다 — 제출 종료하기 (/cobz/oathsttus/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-009 — [검색] 기능을 제공해야 한다 — 검색 (/cobz/oathsttus/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-010 — [알림] 기능을 제공해야 한다 — 알림 전송 (/cobz/oathsttus/ajaxTrsmSend.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-011 — [통계] 기능을 제공해야 한다 — 목록 조회 (/cobz/oathsttus/stats/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-012 — [알림] 기능을 제공해야 한다 — 알림. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-BR-CPW_070503_04-017 — 업무 상태(코드)에 따른 표시 분기 조건에서만 [기간연장] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathSttusVO.sttusCdId == 'C | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-BR-CPW_070503_04-018 — 업무 상태(코드)에 따른 표시 분기 조건에서만 [제출종료] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathSttusVO.sttusCdId == 'C | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-BR-CPW_070503_04-019 — 업무 상태(코드)에 따른 표시 분기 조건에서만 [알림] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (oathSttusVO.sttusCdId == 'COM | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-SC-CPW_070503_04-020 — 버튼유형(COM_020) 권한에 따라 [기간연장, 목록, 엑셀다운, 제출종료, 알림, 통계] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070503_04 | REQ-FN-CPW_070503_04-021 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

