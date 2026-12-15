# JSP → React 전환 요구사항 정의서 — MainStoprt (메인 - 집행(현업)부서)

> 근거: `blueit/docs/screen_analize.pdf` 4.20 메뉴 외 화면 — (1) 공통 화면 No.44 · 구분 main  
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
| 포함 범위 | 4.20 메뉴 외 화면 (1) 공통 화면 No.44 — `/WEB-INF/jsp/cocm/main/MainStoprt.jsp` 1본 |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) |
| 제외 범위 | 이 화면을 호출하는 업무 메뉴 화면 자체(각 메뉴 `*_screen_request.md`) |
| 전제 조건 | 공통 컴포넌트로 전환 시 사용하는 모든 업무 화면에 동일 적용 (사용처: 확인 필요) |
| 제약 사항 | - |

### 1.4 용어 정의

_용어 없음_

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CMN044 | 메인 - 집행(현업)부서 | -(메뉴 외) | /WEB-INF/jsp/cocm/main/MainStoprt.jsp | - | 없음 (include/Tiles) | 대시보드 | N | 유지 | 상 | 중 |  |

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
| /layout/incToDoList.do | 부분화면 | 전 화면(Tiles) | 하위 컴포넌트 |

## 3. 화면 상세 분석

### 3.1 [CMN044] 메인 - 집행(현업)부서

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CMN044 / 메인 - 집행(현업)부서 |
| JSP 경로 | /WEB-INF/jsp/cocm/main/MainStoprt.jsp (261 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /layout/incToDoList.do |
| 진입 경로 | 설정 참조: src/main/resources/egovProps/globals.properties |
| 호출 파라미터 | - |
| 화면 목적 | 메인 - 집행(현업)부서 — 로그인 후 권한별로 분기되는 메인(대시보드) 화면이다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | 행 클릭: fn_moreView('type04', '${r.planId}', '${r.deptId}' | cocm/main/MainStoprt.jsp:L58-L80 |
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | 행 클릭: fn_moreView('type08', '${r.nticeId}'); | cocm/main/MainStoprt.jsp:L91-L113 |
| 목록 영역 — 표 #3 | 그리드(3개 컬럼) | 행 클릭: fn_moreView('type05', '${r.lglReqestId}'); | cocm/main/MainStoprt.jsp:L126-L148 |
| 목록 영역 — 표 #4 | 그리드(3개 컬럼) | 행 클릭: fn_moreView('type06', '${r.jobDtaId}'); | cocm/main/MainStoprt.jsp:L159-L181 |
| 포함 영역 | /layout/incToDoList.do | 서버 include 부분화면 | cocm/main/MainStoprt.jsp:L8 |
| 버튼 영역 | +더보기 | 권한(버튼유형)·상태 조건에 따라 노출 | cocm/main/MainStoprt.jsp:L54-L155 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${caList[].planYm} | - | 목록 표 #1 L58 |
| 2 | 계획명 | planSj | 출력(그리드) | - | - | - | ${caList[].planSj} | - | 목록 표 #1 L58 |
| 3 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${caList[].sttusCdNm} | - | 목록 표 #1 L58 |
| 4 | 등록일 | updDt | 출력(그리드) | - | - | - | ${ntList[].updDt} | - | 목록 표 #2 L91 |
| 5 | 제목 | nticeSj | 출력(그리드) | - | - | - | ${ntList[].nticeSj} | - | 목록 표 #2 L91 |
| 6 | 조회수 | nticeHit | 출력(그리드) | - | - | - | ${ntList[].nticeHit} | - | 목록 표 #2 L91 |
| 7 | 의뢰일자 | reqestDe | 출력(그리드) | - | - | - | ${lgList[].reqestDe} | - | 목록 표 #3 L126 |
| 8 | 업무영역 | jobRelmCdNm | 출력(그리드) | - | - | - | ${lgList[].jobRelmCdNm} | - | 목록 표 #3 L126 |
| 9 | 제목 | reqestSj | 출력(그리드) | - | - | - | ${lgList[].reqestSj} | - | 목록 표 #3 L126 |
| 10 | 등록일 | updDe | 출력(그리드) | - | - | - | ${jbList[].updDe} | - | 목록 표 #4 L159 |
| 11 | 업무 구분 | jobSeCdNm | 출력(그리드) | - | - | - | ${jbList[].jobSeCdNm} | - | 목록 표 #4 L159 |
| 12 | 제목 | sj | 출력(그리드) | - | - | - | ${jbList[].sj} | - | 목록 표 #4 L159 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | +더보기 | click | 현황별 더보기 | 스크립트 처리 | /cobz/ntice/sopr/list.do, /cpca/exc/list.do, /cpco/jobdta/list.do, /cpjs/lglcheck/list.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L54, cocm/main/MainStoprt.jsp:L194 |
| 2 | +더보기 | click | 현황별 더보기 | 스크립트 처리 | /cobz/ntice/sopr/list.do, /cpca/exc/list.do, /cpco/jobdta/list.do, /cpjs/lglcheck/list.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L87, cocm/main/MainStoprt.jsp:L194 |
| 3 | +더보기 | click | 현황별 더보기 | 스크립트 처리 | /cobz/ntice/sopr/list.do, /cpca/exc/list.do, /cpco/jobdta/list.do, /cpjs/lglcheck/list.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L122, cocm/main/MainStoprt.jsp:L194 |
| 4 | +더보기 | click | 현황별 더보기 | 스크립트 처리 | /cobz/ntice/sopr/list.do, /cpca/exc/list.do, /cpco/jobdta/list.do, /cpjs/lglcheck/list.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L155, cocm/main/MainStoprt.jsp:L194 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 상세 조회, 상세 조회, 상세 조회, 상세 조회 | 스크립트 처리 | /cobz/ntice/sopr/view.do, /cpca/exc/view.do, /cpco/jobdta/view.do, /cpjs/lglcheck/view.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L58 |
| 6 | 목록 행(표 #2) | click | 행 선택 → 상세 조회, 상세 조회, 상세 조회, 상세 조회 | 스크립트 처리 | /cobz/ntice/sopr/view.do, /cpca/exc/view.do, /cpco/jobdta/view.do, /cpjs/lglcheck/view.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L91 |
| 7 | 목록 행(표 #3) | click | 행 선택 → 상세 조회, 상세 조회, 상세 조회, 상세 조회 | 스크립트 처리 | /cobz/ntice/sopr/view.do, /cpca/exc/view.do, /cpco/jobdta/view.do, /cpjs/lglcheck/view.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L126 |
| 8 | 목록 행(표 #4) | click | 행 선택 → 상세 조회, 상세 조회, 상세 조회, 상세 조회 | 스크립트 처리 | /cobz/ntice/sopr/view.do, /cpca/exc/view.do, /cpco/jobdta/view.do, /cpjs/lglcheck/view.do | 화면 내 처리 | cocm/main/MainStoprt.jsp:L159 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${caList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L72 |
| JSTL <c:forEach> | <c:forEach items="${ntList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L105 |
| JSTL <c:forEach> | <c:forEach items="${lgList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L140 |
| JSTL <c:forEach> | <c:forEach items="${jbList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L173 |
| <spring:message> | 다국어 메시지 키 26건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L25 |
| <c:import> | <c:import url="/layout/incToDoList.do"> | 서버 측 부분화면 포함(부분화면) | 하위 컴포넌트 | L8 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

화면 스크립트 함수: `fn_moreList()` L194 — 현황별 더보기, `fn_moreView()` L225 — 준법점검결과 상세 바로가기

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 목록 조회 (/cobz/ntice/sopr/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaExcList (/cpca/exc/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcoJobDtaList (/cpco/jobdta/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpjsLglCheckList (/cpjs/lglcheck/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 상세 조회 (/cobz/ntice/sopr/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaExcView (/cpca/exc/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcoJobDtaView (/cpco/jobdta/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpjsLglCheckView (/cpjs/lglcheck/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| IncToDoList (/layout/incToDoList.do) | 포함 | c:param | 서버 include(c:import) | React: 하위 컴포넌트 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CMN044-001 | FN | '목록' 목록에 점검년월, 계획명, 상태 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CMN044-002 | FN | '목록' 목록에 등록일, 제목, 조회수 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CMN044-003 | FN | '목록' 목록에 의뢰일자, 업무영역, 제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CMN044-004 | FN | '목록' 목록에 등록일, 업무 구분, 제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CMN044-005 | FN | [+더보기] 기능을 제공해야 한다 — 현황별 더보기 (/cobz/ntice/sopr/list.do, /cpca/exc/list.do, /cpco/jobdta/list.do, /cpjs/lglcheck/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CMN044-006 | FN | 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-FN-CMN044-007 | FN | 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-6 |
| REQ-FN-CMN044-008 | FN | 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-7 |
| REQ-FN-CMN044-009 | FN | 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-8 |
| REQ-DT-CMN044-010 | DT | 화면에서 사용하는 서버 요청 8건(/cobz/ntice/sopr/list.do, /cobz/ntice/sopr/view.do, /cpca/exc/list.do, /cpca/exc/view.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CMN044 | /cobz/ntice/sopr/list.do | POST | 스크립트 처리 | - | ModelAndView | NticeController.soprList | 목록 조회 |
| 2 | CMN044 | /cobz/ntice/sopr/view.do | POST | 스크립트 처리 | - | ModelAndView | NticeController.soprView | 상세 조회 |
| 3 | CMN044 | /cpca/exc/list.do | POST | 스크립트 처리 | - | ModelAndView → CpcaExcList | CpcaExcController.list (GenericController) | 목록 조회 |
| 4 | CMN044 | /cpca/exc/view.do | POST | 스크립트 처리 | - | ModelAndView → CpcaExcView | CpcaExcController.view (GenericController) | 상세 조회 |
| 5 | CMN044 | /cpco/jobdta/list.do | POST | 스크립트 처리 | - | ModelAndView → CpcoJobDtaList | CpcoJobDtaController.list (GenericController) | 목록 조회 |
| 6 | CMN044 | /cpco/jobdta/view.do | POST | 스크립트 처리 | - | ModelAndView → CpcoJobDtaView | CpcoJobDtaController.view (GenericController) | 상세 조회 |
| 7 | CMN044 | /cpjs/lglcheck/list.do | POST | 스크립트 처리 | - | ModelAndView → CpjsLglCheckList | CpjsLglCheckController.list (GenericController) | 목록 조회 |
| 8 | CMN044 | /cpjs/lglcheck/view.do | POST | 스크립트 처리 | - | ModelAndView → CpjsLglCheckView | CpjsLglCheckController.view (GenericController) | 상세 조회 |
| 9 | CMN044 | /layout/incToDoList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | IncMenuController.incToDoList | 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CMN044 | caList, jbList, lgList, ntList | /api/cobz/ntice/sopr | GET | - | 화면 표시 데이터 | - | 백엔드팀(미정) | 미개발 |
| CMN044 | /cobz/ntice/sopr/list.do | /api/cobz/ntice/sopr/list | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CMN044 | /cobz/ntice/sopr/view.do | /api/cobz/ntice/sopr/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CMN044 | /cpca/exc/list.do | /api/cpca/exc | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CMN044 | /cpca/exc/view.do | /api/cpca/exc/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CMN044 | /cpco/jobdta/list.do | /api/cpco/jobdta | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CMN044 | /cpco/jobdta/view.do | /api/cpco/jobdta/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CMN044 | /cpjs/lglcheck/list.do | /api/cpjs/lglcheck | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CMN044 | /cpjs/lglcheck/view.do | /api/cpjs/lglcheck/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

_해당 없음_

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

해당 없음 — 대상 JSP 1본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

_해당 없음 (전용 Controller/Mapper 없음)_

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

_해당 없음_

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cobz/ntice/sopr | - | - | 화면 표시 데이터 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/ntice/sopr/list | - | NticeController.soprList → NticeServiceImpl → NticeMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/ntice/sopr/view | - | NticeController.soprView → NticeServiceImpl → NticeMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/exc | 검색 조건 쿼리 | CpcaExcController.list → CpcaExcServiceImpl → CpcaExcMapper, CpcaExcChkiemMapper, CpcaExcRptiemMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/exc/view | - | CpcaExcController.view → CpcaExcServiceImpl → CpcaExcMapper, CpcaExcChkiemMapper, CpcaExcRptiemMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpco/jobdta | 검색 조건 쿼리 | CpcoJobDtaController.list → CpcoJobDtaServiceImpl → CpcoJobDtaMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpco/jobdta/view | - | CpcoJobDtaController.view → CpcoJobDtaServiceImpl → CpcoJobDtaMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpjs/lglcheck | 검색 조건 쿼리 | CpjsLglCheckController.list → CpjsLglCheckServiceImpl → CpjsLglCheckMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpjs/lglcheck/view | - | CpjsLglCheckController.view → CpjsLglCheckServiceImpl → CpjsLglCheckMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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

_해당 없음_

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 일반 사용자 | 관리자 | 현행 제어 위치 | 출처 |
|---|---|---|---|---|
| [+더보기] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L54 |
| [+더보기] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L87 |
| [+더보기] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L122 |
| [+더보기] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L155 |
| [목록 행(표 #1)] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L58 |
| [목록 행(표 #2)] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L91 |
| [목록 행(표 #3)] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L126 |
| [목록 행(표 #4)] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/main/MainStoprt.jsp:L159 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 16곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: 없음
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
| CMN044 | - | /cobz/ntice/sopr | MainLayout | 로그인 사용자(공통) |  |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CMN044 |  |
| 업무 | <MainStoprt /> | cocm/main/MainStoprt.jsp | CMN044 | 대시보드 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CMN044 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CMN044 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CMN044 | REQ-FN-CMN044-001 — '목록' 목록에 점검년월, 계획명, 상태 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-002 — '목록' 목록에 등록일, 제목, 조회수 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-003 — '목록' 목록에 의뢰일자, 업무영역, 제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-004 — '목록' 목록에 등록일, 업무 구분, 제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-005 — [+더보기] 기능을 제공해야 한다 — 현황별 더보기 (/cobz/ntice/sopr/list.do, /cpca/exc/list.do, /cpco/jobdta/li | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-006 — 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-007 — 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-008 — 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN044 | REQ-FN-CMN044-009 — 목록 행 선택 시 '상세 조회, 상세 조회, 상세 조회, 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

