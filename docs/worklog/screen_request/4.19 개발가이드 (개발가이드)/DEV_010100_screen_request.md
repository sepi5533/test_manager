# JSP → React 전환 요구사항 정의서 — DEV_010100 가이드

> 근거: `blueit/docs/screen_analize.pdf` 4.19 개발가이드(개발가이드) No.182 · 메뉴 ID DEV_010100 · 진입 URL `/dev/guide/list.do`  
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
| 포함 범위 | DEV_010100 메뉴(가이드) 화면 JSP 3본: ChartList, EChartList, GuideList |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사용자 유형 | 공통코드 COM_002 — 내부, 외부, 관리자 |
| 부서 상태 | 공통코드 COM_001 — 사용, 폐쇄 |
| 사용자 상태 | 공통코드 COM_003 — 재직, 퇴직, 휴직 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| DEV_010100_01 | 가이드 목록 | 가이드 | /WEB-INF/jsp/dev/guide/ChartList.jsp | /dev/guide/chart.do | GuideController.chartList() | 목록 | N | 유지 | 상 | 중 |  |
| DEV_010100_02 | 가이드 목록 | 가이드 | /WEB-INF/jsp/dev/guide/EChartList.jsp | /dev/guide/eChart.do | GuideController.eChartList() | 목록 | N | 유지 | 상 | 상 |  |
| DEV_010100_03 | 가이드 목록 | 가이드 | /WEB-INF/jsp/dev/guide/GuideList.jsp | /dev/guide/list.do | GuideController.guideList() | 목록 | N | 유지 | 상 | 상 |  |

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
| /WEB-INF/jsp/cocm/com/CommonChart.jsp | 부분 화면 포함(CommonChart) | 3 | <CommonChart /> |
| /WEB-INF/jsp/cocm/com/CommonEchart.jsp | 부분 화면 포함(CommonEchart) | 2 | <CommonEchart /> |

## 3. 화면 상세 분석

### 3.1 [DEV_010100_01] 가이드 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010100_01 / 가이드 목록 |
| JSP 경로 | /WEB-INF/jsp/dev/guide/ChartList.jsp (243 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cocm/com/CommonChart.jsp |
| 진입 경로 | GuideController.chartList → /dev/guide/chart.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 가이드 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 조회 버튼 | 검색 조건 0개 · 조회 시 goAction/ajax 호출 | dev/guide/ChartList.jsp:L8-L20 |
| 입력/표시 영역 — 표 #1 | 바차트, 바차트, 바차트(기준선), 바차트, 바차트, 바차트, 방사형 차트, 방사형 차트2, 파이차트, 파이(도넛) 차트 | 항목 10개 | dev/guide/ChartList.jsp:L21-L69 |
| 버튼 영역 | 개발가이드, 차트, E차트 | 권한(버튼유형)·상태 조건에 따라 노출 | dev/guide/ChartList.jsp:L10-L12 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 바차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 2 | 바차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 3 | 바차트(기준선) | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 4 | 바차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 5 | 바차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 6 | 바차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 7 | 방사형 차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 8 | 방사형 차트2 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 9 | 파이차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |
| 10 | 파이(도넛) 차트 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L21 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 개발가이드 | click | 목록 조회 | form submit(POST) | /dev/guide/list.do / goAction | 페이지 새로고침(목록 재조회) | dev/guide/ChartList.jsp:L10 |
| 2 | 차트 | click | 처리(chart) | form submit(POST) | /dev/guide/chart.do / goAction | 페이지 이동(새로고침) | dev/guide/ChartList.jsp:L11 |
| 3 | E차트 | click | 처리(eChart) | form submit(POST) | /dev/guide/eChart.do / goAction | 페이지 이동(새로고침) | dev/guide/ChartList.jsp:L12 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <form> | <form> | HTML 폼 제출 | React Hook Form + API 호출(DTO) | L7 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/CommonChart.jsp" %> | 정적 include (부분 화면 포함(CommonChart)) | <CommonChart /> | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L10 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L177 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L103 |

화면 스크립트 함수: `showAttribute()` L84, `getChartBarLineInfo()` L136, `setChartBarLineInfo()` L176, `setChartBarInfo()` L180, `getChartPieInfo()` L185, `setChartPieInfo()` L193, `getChartRadarInfo()` L198, `setChartRadarInfo()` L237

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| GuideList (/dev/guide/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| EChartList (/dev/guide/eChart.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010100_01-001 | FN | 검색 조건()으로 가이드 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-DEV_010100_01-002 | FN | 바차트, 바차트, 바차트(기준선), 바차트, 바차트, 바차트, 방사형 차트, 방사형 차트2, 파이차트, 파이(도넛) 차트 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010100_01-003 | FN | [개발가이드] 기능을 제공해야 한다 — 목록 조회 (/dev/guide/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010100_01-004 | FN | [차트] 기능을 제공해야 한다 — 처리(chart) (/dev/guide/chart.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010100_01-005 | FN | [E차트] 기능을 제공해야 한다 — 처리(eChart) (/dev/guide/eChart.do). | 유지 | 상 | ④-3 |
| REQ-UI-DEV_010100_01-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-DEV_010100_01-007 | DT | 화면에서 사용하는 서버 요청 3건(/dev/guide/chart.do, /dev/guide/list.do, /dev/guide/eChart.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010100_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [개발가이드, 차트, E차트] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [DEV_010100_02] 가이드 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010100_02 / 가이드 목록 |
| JSP 경로 | /WEB-INF/jsp/dev/guide/EChartList.jsp (1537 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cocm/com/CommonEchart.jsp |
| 진입 경로 | GuideController.eChartList → /dev/guide/eChart.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 가이드 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색일시, ~, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | dev/guide/EChartList.jsp:L7-L40 |
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | dev/guide/EChartList.jsp:L41-L56 |
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | dev/guide/EChartList.jsp:L67-L84 |
| 입력/표시 영역 — 표 #3 | pieChart1 소스보기 × Echart PieChart1 Source, pieChart2 소스보기 × Echart PieChart2 Source, minipieChart 소스보기 × Echart minipieChart Source, multiDonutChart 소스보기 × Echart multiDonutChart Source, donutChart 소스보기 × Echart donutChart Source, donut2Chart 소스보기 × Echart donut2Chart Source, pyramid1 Chart 소스보기 × Echart pyramid1 Chart Source, pyramid2 Chart 소스보기 × Echart pyramid2 Chart Source, pyramidArea1 Chart 소스보기 × Echart pyramidArea1 Chart Source, pyramidArea2 Chart 소스보기 × Echart pyramidArea2 Chart Source, bar Chart 소스보기 × Echart bar Chart Source, horizontalBar Chart 소스보기 × Echart horizontalBar Chart Source, line Chart 소스보기 × Echart line Chart Source, smoothLine Chart 소스보기 × Echart smoothLine Chart Source, areaLine Chart 소스보기 × Echart areaLine Chart Source, smoothAreaLine Chart 소스보기 × Echart smoothAreaLine Chart Source, rader Chart 소스보기 × Echart rader Chart Source, raderArea Chart 소스보기 × Echart raderArea Chart Source, gauge1 Chart 소스보기 × Echart gauge1 Chart Source /gauge2 Chart 소스보기 × Echart gauge2 Chart Source /gauge3 Chart 소스보기 × Echart gauge3 Chart Source 차트생성 | 항목 19개 | dev/guide/EChartList.jsp:L90-L501 |
| 버튼 영역 | 개발가이드, 차트, E차트, 검색, 샘플조회, 차트생성 | 권한(버튼유형)·상태 조건에 따라 노출 | dev/guide/EChartList.jsp:L9-L491 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색일시 | srchBgnde | 날짜 | N | - | date | ${.srchBgnde} | - | 검색 조건 · L21 |
| 2 | ~ | srchEndde | 날짜 | N | - | date | ${.srchEndde} | - | 검색 조건 · L23 |
| 3 | INDEX | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L41 |
| 4 | colNm | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L41 |
| 5 | colCnt | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L41 |
| 6 | INDEX | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L67 |
| 7 | logDe | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L67 |
| 8 | logTotCnt | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L67 |
| 9 | logStoprtCnt | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L67 |
| 10 | pieChart1 소스보기 × Echart PieChart1 Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 11 | pieChart2 소스보기 × Echart PieChart2 Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 12 | minipieChart 소스보기 × Echart minipieChart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 13 | multiDonutChart 소스보기 × Echart multiDonutChart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 14 | donutChart 소스보기 × Echart donutChart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 15 | donut2Chart 소스보기 × Echart donut2Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 16 | pyramid1 Chart 소스보기 × Echart pyramid1 Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 17 | pyramid2 Chart 소스보기 × Echart pyramid2 Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 18 | pyramidArea1 Chart 소스보기 × Echart pyramidArea1 Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 19 | pyramidArea2 Chart 소스보기 × Echart pyramidArea2 Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 20 | bar Chart 소스보기 × Echart bar Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 21 | horizontalBar Chart 소스보기 × Echart horizontalBar Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 22 | line Chart 소스보기 × Echart line Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 23 | smoothLine Chart 소스보기 × Echart smoothLine Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 24 | areaLine Chart 소스보기 × Echart areaLine Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 25 | smoothAreaLine Chart 소스보기 × Echart smoothAreaLine Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 26 | rader Chart 소스보기 × Echart rader Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 27 | raderArea Chart 소스보기 × Echart raderArea Chart Source | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |
| 28 | gauge1 Chart 소스보기 × Echart gauge1 Chart Source /gauge2 Chart 소스보기 × Echart gauge2 Chart Source /gauge3 Chart 소스보기 × Echart gauge3 Chart Source 차트생성 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #3 L90 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 개발가이드 | click | 목록 조회 | form submit(POST) | /dev/guide/list.do / goAction | 페이지 새로고침(목록 재조회) | dev/guide/EChartList.jsp:L9 |
| 2 | 차트 | click | 처리(chart) | form submit(POST) | /dev/guide/chart.do / goAction | 페이지 이동(새로고침) | dev/guide/EChartList.jsp:L10 |
| 3 | E차트 | click | 처리(eChart) | form submit(POST) | /dev/guide/eChart.do / goAction | 페이지 이동(새로고침) | dev/guide/EChartList.jsp:L11 |
| 4 | 검색 | click | 비동기 처리(ajaxStatsList1) | Ajax POST(동기, JSON) | /cosy/log/ajaxStatsList1.do / fn_get_eChartData1 | 응답(JSON) 처리 후 화면 갱신 | dev/guide/EChartList.jsp:L26, dev/guide/EChartList.jsp:L603 |
| 5 | 샘플조회 | click | 비동기 처리(ajaxStatsList1) | Ajax POST(동기, JSON) | /cosy/log/ajaxStatsList1.do / fn_get_eChartData1 | 응답(JSON) 처리 후 화면 갱신 | dev/guide/EChartList.jsp:L37, dev/guide/EChartList.jsp:L603 |
| 6 | 차트생성 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_create_eChart1() | 화면 내 처리 | dev/guide/EChartList.jsp:L38, dev/guide/EChartList.jsp:L632 |
| 7 | 샘플조회 | click | 비동기 처리(ajaxDailyLogStatsList2) | Ajax POST(동기, JSON) | /cosy/log/ajaxDailyLogStatsList2.do / fn_get_eChartData2 | 응답(JSON) 처리 후 화면 갱신 | dev/guide/EChartList.jsp:L63, dev/guide/EChartList.jsp:L971 |
| 8 | 차트생성 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_create_eChart2() | 화면 내 처리 | dev/guide/EChartList.jsp:L64, dev/guide/EChartList.jsp:L1001 |
| 9 | 차트생성 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_create_eChart3() | 화면 내 처리 | dev/guide/EChartList.jsp:L491, dev/guide/EChartList.jsp:L1463 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L26 |
| <form> | <form> | HTML 폼 제출 | React Hook Form + API 호출(DTO) | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/CommonEchart.jsp" %> | 정적 include (부분 화면 포함(CommonEchart)) | <CommonEchart /> | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L9 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L608 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L668 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L21 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L594 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L619 |

화면 스크립트 함수: `fn_get_eChartData1()` L603, `fn_create_eChart1()` L632, `fn_create_eChart1_pie1()` L666, `fn_create_eChart1_pie2()` L695, `fn_create_eChart1_minipieChart()` L725, `fn_create_eChart1_multiDonutChart()` L755, `fn_create_eChart1_donutChart()` L785, `fn_create_eChart1_donut2Chart()` L815, `fn_create_eChart1_pyramid1Chart()` L845, `fn_create_eChart1_pyramid2Chart()` L876, `fn_create_eChart1_pyramidArea1Chart()` L907, `fn_create_eChart1_pyramidArea2Chart()` L938, `fn_get_eChartData2()` L971, `fn_create_eChart2()` L1001, `fn_create_eChart2_barChart()` L1029, `fn_create_eChart2_horizontalBarChart()` L1083, `fn_create_eChart2_lineChart()` L1137, `fn_create_eChart2_smoothLineChart()` L1191, `fn_create_eChart2_areaLineChart()` L1247, `fn_create_eChart2_smoothAreaLineChart()` L1301, `fn_create_eChart2_raderChart()` L1357, `fn_create_eChart2_raderAreaChart()` L1410, `fn_create_eChart3()` L1463, `fn_create_eChart3_gauge1Chart()` L1472, `fn_create_eChart3_gauge2Chart()` L1493, `fn_create_eChart3_gauge3Chart()` L1514

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| GuideList (/dev/guide/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| ChartList (/dev/guide/chart.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 처리(ajaxStatsList1) (/cosy/log/ajaxStatsList1.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxDailyLogStatsList2) (/cosy/log/ajaxDailyLogStatsList2.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010100_02-001 | FN | 검색 조건(검색일시, ~)으로 가이드 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-DEV_010100_02-002 | FN | '표 #1' 목록에 INDEX, colNm, colCnt 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010100_02-003 | FN | '표 #2' 목록에 INDEX, logDe, logTotCnt, logStoprtCnt 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-DEV_010100_02-004 | FN | pieChart1 소스보기 × Echart PieChart1 Source, pieChart2 소스보기 × Echart PieChart2 Source, minipieChart 소스보기 × Echart minipieChart Source, multiDonutChart 소스보기 × Echart multiDonutChart Source, donutChart 소스보기 × Echart donutChart Source, donut2Chart 소스보기 × Echart donut2Chart Source, pyramid1 Chart 소스보기 × Echart pyramid1 Chart Source, pyramid2 Chart 소스보기 × Echart pyramid2 Chart Source, pyramidArea1 Chart 소스보기 × Echart pyramidArea1 Chart Source, pyramidArea2 Chart 소스보기 × Echart pyramidArea2 Chart Source, bar Chart 소스보기 × Echart bar Chart Source, horizontalBar Chart 소스보기 × Echart horizontalBar Chart Source, line Chart 소스보기 × Echart line Chart Source, smoothLine Chart 소스보기 × Echart smoothLine Chart Source, areaLine Chart 소스보기 × Echart areaLine Chart Source, smoothAreaLine Chart 소스보기 × Echart smoothAreaLine Chart Source, rader Chart 소스보기 × Echart rader Chart Source, raderArea Chart 소스보기 × Echart raderArea Chart Source, gauge1 Chart 소스보기 × Echart gauge1 Chart Source /gauge2 Chart 소스보기 × Echart gauge2 Chart Source /gauge3 Chart 소스보기 × Echart gauge3 Chart Source 차트생성 항목을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-DEV_010100_02-005 | FN | [개발가이드] 기능을 제공해야 한다 — 목록 조회 (/dev/guide/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010100_02-006 | FN | [차트] 기능을 제공해야 한다 — 처리(chart) (/dev/guide/chart.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010100_02-007 | FN | [E차트] 기능을 제공해야 한다 — 처리(eChart) (/dev/guide/eChart.do). | 유지 | 상 | ④-3 |
| REQ-FN-DEV_010100_02-008 | FN | [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxStatsList1) (/cosy/log/ajaxStatsList1.do). | 유지 | 상 | ④-4 |
| REQ-FN-DEV_010100_02-009 | FN | [샘플조회] 기능을 제공해야 한다 — 비동기 처리(ajaxStatsList1) (/cosy/log/ajaxStatsList1.do). | 유지 | 상 | ④-5 |
| REQ-FN-DEV_010100_02-010 | FN | [차트생성] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-FN-DEV_010100_02-011 | FN | [샘플조회] 기능을 제공해야 한다 — 비동기 처리(ajaxDailyLogStatsList2) (/cosy/log/ajaxDailyLogStatsList2.do). | 유지 | 상 | ④-7 |
| REQ-FN-DEV_010100_02-012 | FN | [차트생성] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-8 |
| REQ-FN-DEV_010100_02-013 | FN | [차트생성] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-9 |
| REQ-UI-DEV_010100_02-014 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-DEV_010100_02-015 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-DEV_010100_02-016 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-DEV_010100_02-017 | DT | 화면에서 사용하는 서버 요청 5건(/dev/guide/eChart.do, /dev/guide/list.do, /dev/guide/chart.do, /cosy/log/ajaxStatsList1.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010100_02-018 | SC | 버튼유형(COM_020) 권한에 따라 [개발가이드, 차트, E차트, 검색, 샘플조회, 차트생성] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [DEV_010100_03] 가이드 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010100_03 / 가이드 목록 |
| JSP 경로 | /WEB-INF/jsp/dev/guide/GuideList.jsp (670 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | 메뉴 클릭 (/dev/guide/list.do); GuideController.guideList → /dev/guide/list.do |
| 호출 파라미터 | sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr |
| 화면 목적 | 시스템 관리자가 가이드 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 조회 버튼 | 검색 조건 0개 · 조회 시 goAction/ajax 호출 | dev/guide/GuideList.jsp:L52-L60 |
| 목록 영역 — 총 n개 | 그리드(4개 컬럼) | - | dev/guide/GuideList.jsp:L66-L340 |
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | dev/guide/GuideList.jsp:L342-L357 |
| 버튼 영역 | 개발가이드, 차트, E차트, 단일 부서, 멀티 부서, 단일 사용자, 멀티 사용자, 결재자, 주의사항, 양식, 업무소개, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | dev/guide/GuideList.jsp:L54-L502 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L66 |
| 2 | 사용자ID | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L66 |
| 3 | 사용자명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L66 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L66 |
| 5 | 부서ID | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L342 |
| 6 | 부서명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L342 |
| 7 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L342 |
| 8 | sanctnUserSeCdIdArr | sanctnUserSeCdIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L375 |
| 9 | sanctnUserIdArr | sanctnUserIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L376 |
| 10 | sanctnUserBgndeArr | sanctnUserBgndeArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L377 |
| 11 | userIdArr | userIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L485 |
| 12 | deptIdArr | deptIdArr | hidden | - | - | - | - | - | 화면 간 전달 값 · L498 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 개발가이드 | click | 목록 조회 | form submit(POST) | /dev/guide/list.do / goAction | 페이지 새로고침(목록 재조회) | dev/guide/GuideList.jsp:L54 |
| 2 | 차트 | click | 처리(chart) | form submit(POST) | /dev/guide/chart.do / goAction | 페이지 이동(새로고침) | dev/guide/GuideList.jsp:L55 |
| 3 | E차트 | click | 처리(eChart) | form submit(POST) | /dev/guide/eChart.do / goAction | 페이지 이동(새로고침) | dev/guide/GuideList.jsp:L56 |
| 4 | 단일 부서 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | dev/guide/GuideList.jsp:L316 |
| 5 | 멀티 부서 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | dev/guide/GuideList.jsp:L317 |
| 6 | 단일 사용자 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | dev/guide/GuideList.jsp:L318 |
| 7 | 멀티 사용자 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | dev/guide/GuideList.jsp:L319 |
| 8 | 결재자 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | dev/guide/GuideList.jsp:L320 |
| 9 | 주의사항 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goJobAtpn() | 화면 내 처리 | dev/guide/GuideList.jsp:L413 |
| 10 | 주의사항 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fncw_setStdAtpn() | 화면 내 처리 | dev/guide/GuideList.jsp:L418 |
| 11 | 주의사항 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fncw_setStdAtpn() | 화면 내 처리 | dev/guide/GuideList.jsp:L419 |
| 12 | 양식 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goJobForm() | 화면 내 처리 | dev/guide/GuideList.jsp:L433 |
| 13 | 업무소개 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goJobIntrcn() | 화면 내 처리 | dev/guide/GuideList.jsp:L449 |
| 14 | 업무소개 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goJobIntrcn() | 화면 내 처리 | dev/guide/GuideList.jsp:L450 |
| 15 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | dev/guide/GuideList.jsp:L489 |
| 16 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | dev/guide/GuideList.jsp:L502 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty commonJsNm}"> | 데이터 존재 여부에 따른 표시 — !empty commonJsNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L10 |
| <spring:message> | 다국어 메시지 키 20건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L316 |
| <form> | <form> | HTML 폼 제출 | React Hook Form + API 호출(DTO) | L38 |
| <form:hidden> | hidden 필드 5건 (sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L375 |
| 커스텀 태그 <ct:comm> | <ct:comm id="radio1" queryKey="" paramVal="COM_002"> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L127 |
| 커스텀 태그 <ct:comm> | <ct:comm id="radio2" queryKey="" paramVal="COM_002"> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L132 |
| 커스텀 태그 <ct:comm> | <ct:comm id="checkbox" queryKey="" paramVal="COM_002"> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L140 |
| 커스텀 태그 <ct:comm> | <ct:comm id="checkbox2" queryKey="" paramVal="COM_002"> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L145 |
| 커스텀 태그 <ct:comm> | <ct:comm id="radio11" queryKey="" paramVal="COM_012"> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L156 |
| 커스텀 태그 <ct:comm> | <ct:comm id="checkbox" queryKey="" paramVal="COM_012"> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L161 |
| 커스텀 태그 <ct:comm> | <ct:comm id="selectId" queryKey="selectCodeList" paramVal="COM_002"> | 공통코드 COM_002(사용자 유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_002" /> + /api/codes/COM_002 | L173 |
| 커스텀 태그 <ct:comm> | <ct:comm id="radioId" queryKey="selectCodeList" paramVal="COM_002"> | 공통코드 COM_002(사용자 유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_002" /> + /api/codes/COM_002 | L177 |
| 커스텀 태그 <ct:comm> | <ct:comm id="checkId" queryKey="selectCodeList" paramVal="COM_002"> | 공통코드 COM_002(사용자 유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_002" /> + /api/codes/COM_002 | L182 |
| 커스텀 태그 <ct:comm> | <ct:comm id="checkId2" queryKey="selectCodeList" paramVal="COM_002"> | 공통코드 COM_002(사용자 유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_002" /> + /api/codes/COM_002 | L187 |
| 커스텀 태그 <ct:comm> | <ct:comm id="checkboxweek" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L211 |
| 커스텀 태그 <ct:comm> | <ct:comm id="radioweek" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L218 |
| 커스텀 태그 <ct:comm> | <ct:comm id="selectmonth" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L227 |
| 커스텀 태그 <ct:comm> | <ct:comm id="selectday" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L229 |
| 커스텀 태그 <ct:comm> | <ct:comm id="selecthour" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L231 |
| 커스텀 태그 <ct:comm> | <ct:comm id="selectminute" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L233 |
| 커스텀 태그 <ct:comm> | <ct:comm id="selectweek" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L235 |
| 커스텀 태그 <ct:comm> | <ct:comm id="category_1" queryKey="selectCodeList" paramVal="COM_001"> | 공통코드 COM_001(부서 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_001" /> + /api/codes/COM_001 | L245 |
| 커스텀 태그 <ct:comm> | <ct:comm id="category_2" queryKey="selectCodeList" paramVal="COM_002"> | 공통코드 COM_002(사용자 유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_002" /> + /api/codes/COM_002 | L248 |
| 커스텀 태그 <ct:comm> | <ct:comm id="category_3" queryKey="selectCodeList" paramVal="COM_003"> | 공통코드 COM_003(사용자 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_003" /> + /api/codes/COM_003 | L251 |
| 커스텀 태그 <ct:comm> | <ct:comm id="category_4" queryKey="selectCodeList" paramVal="COM_003"> | 공통코드 COM_003(사용자 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_003" /> + /api/codes/COM_003 | L254 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| 스크립틀릿 | <%=com.tyli.cpms.cosy.util.DateUtil.getNow("yyyyMMdd")%> | 서버 측 Java 코드 실행(화면 표시용) | API 응답 필드 / 프론트 유틸로 대체 | L9 |
| 스크립틀릿 | <%=com.tyli.cpms.cosy.util.DateUtil.getNow("yyyyMMdd") %> | 서버 측 Java 코드 실행(화면 표시용) | API 응답 필드 / 프론트 유틸로 대체 | L11 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L54 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L416 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L655 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L316 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L5 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L510 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L456 |

화면 스크립트 함수: `selectCategory()` L550, `fn_setFindSanctnUser()` L568, `fn_setFindUserArr()` L594, `fn_setFindUser()` L614, `fn_setFindDeptArr()` L625, `fn_setFindDept()` L644, `selectedCode()` L654, `selectedRadio()` L659, `selectedCheckbox()` L665

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| ChartList (/dev/guide/chart.do) | 이동 | sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| EChartList (/dev/guide/eChart.do) | 이동 | sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| FindDeptPopup (/find/dept/list.do) | 팝업 | sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindUserPopup (/find/user/list.do) | 팝업 | sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 비동기 목록 조회 (/cosy/code/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010100_03-001 | FN | 검색 조건()으로 가이드 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-DEV_010100_03-002 | FN | '총 n개' 목록에 부서명, 사용자ID, 사용자명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010100_03-003 | FN | '표 #2' 목록에 부서ID, 부서명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-DEV_010100_03-004 | FN | [개발가이드] 기능을 제공해야 한다 — 목록 조회 (/dev/guide/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010100_03-005 | FN | [차트] 기능을 제공해야 한다 — 처리(chart) (/dev/guide/chart.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010100_03-006 | FN | [E차트] 기능을 제공해야 한다 — 처리(eChart) (/dev/guide/eChart.do). | 유지 | 상 | ④-3 |
| REQ-FN-DEV_010100_03-007 | FN | [단일 부서] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-4 |
| REQ-FN-DEV_010100_03-008 | FN | [멀티 부서] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-DEV_010100_03-009 | FN | [단일 사용자] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-6 |
| REQ-FN-DEV_010100_03-010 | FN | [멀티 사용자] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-7 |
| REQ-FN-DEV_010100_03-011 | FN | [결재자] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-8 |
| REQ-FN-DEV_010100_03-012 | FN | [주의사항] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-9 |
| REQ-FN-DEV_010100_03-013 | FN | [주의사항] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-10 |
| REQ-FN-DEV_010100_03-014 | FN | [주의사항] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-11 |
| REQ-FN-DEV_010100_03-015 | FN | [양식] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-12 |
| REQ-FN-DEV_010100_03-016 | FN | [업무소개] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-13 |
| REQ-FN-DEV_010100_03-017 | FN | [업무소개] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-14 |
| REQ-FN-DEV_010100_03-018 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-15 |
| REQ-FN-DEV_010100_03-019 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-16 |
| REQ-UI-DEV_010100_03-020 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-DEV_010100_03-021 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-DEV_010100_03-022 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-DEV_010100_03-023 | DT | 화면에서 사용하는 서버 요청 8건(/dev/guide/list.do, /dev/guide/chart.do, /dev/guide/eChart.do, /cobz/jobatpn/incView.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010100_03-024 | SC | 버튼유형(COM_020) 권한에 따라 [개발가이드, 차트, E차트, 단일 부서, 멀티 부서, 단일 사용자, 멀티 사용자, 결재자, 주의사항, 양식, 업무소개, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | DEV_010100_01 | /dev/guide/chart.do | POST | 화면 진입(GET/POST) | - | ModelAndView → ChartList | GuideController.chartList | 처리(chart) |
| 2 | DEV_010100_01 | /dev/guide/list.do | POST | form submit(POST) | - | ModelAndView → GuideList | GuideController.guideList | 목록 조회 |
| 3 | DEV_010100_01 | /dev/guide/eChart.do | POST | form submit(POST) | - | ModelAndView → EChartList | GuideController.eChartList | 처리(eChart) |
| 4 | DEV_010100_02 | /dev/guide/eChart.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde | ModelAndView → EChartList | GuideController.eChartList | 처리(eChart) |
| 5 | DEV_010100_02 | /dev/guide/list.do | POST | form submit(POST) | srchBgnde, srchEndde | ModelAndView → GuideList | GuideController.guideList | 목록 조회 |
| 6 | DEV_010100_02 | /dev/guide/chart.do | POST | form submit(POST) | srchBgnde, srchEndde | ModelAndView → ChartList | GuideController.chartList | 처리(chart) |
| 7 | DEV_010100_02 | /cosy/log/ajaxStatsList1.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | 확인 필요(매핑 미검출) | 비동기 처리(ajaxStatsList1) |
| 8 | DEV_010100_02 | /cosy/log/ajaxDailyLogStatsList2.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | 확인 필요(매핑 미검출) | 비동기 처리(ajaxDailyLogStatsList2) |
| 9 | DEV_010100_03 | /dev/guide/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → GuideList | GuideController.guideList | 목록 조회 |
| 10 | DEV_010100_03 | /dev/guide/chart.do | POST | form submit(POST) | - | ModelAndView → ChartList | GuideController.chartList | 처리(chart) |
| 11 | DEV_010100_03 | /dev/guide/eChart.do | POST | form submit(POST) | - | ModelAndView → EChartList | GuideController.eChartList | 처리(eChart) |
| 12 | DEV_010100_03 | /cobz/jobatpn/incView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → JobAtpnIncStrView | JobAtpnController.incView | 주의사항 관리 inc화면 |
| 13 | DEV_010100_03 | /cobz/jobatpn/ajaxString.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | JobAtpnController.ajaxString | 비동기 처리(ajaxString) |
| 14 | DEV_010100_03 | /cobz/jobform/incView.do | POST | 스크립트 처리(URL 참조) | - | 확인 필요 | 확인 필요(매핑 미검출) | 처리(incView) |
| 15 | DEV_010100_03 | /cobz/jobintrcn/incView.do | POST | Ajax POST(HTML 조각) | - | 확인 필요 | 확인 필요(매핑 미검출) | 처리(incView) |
| 16 | DEV_010100_03 | /cosy/code/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CodeController.ajaxListAll (GenericController) | 비동기 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| DEV_010100_01 | list | /api/dev/guide/chart | GET | - | { items: [], total } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_01 | /dev/guide/list.do | /api/dev/guide | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_01 | /dev/guide/eChart.do | /api/dev/guide/eChart | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_02 | list | /api/dev/guide/eChart | GET | ?srchBgnde&srchEndde&sort | { items: [], total } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_02 | /dev/guide/list.do | /api/dev/guide | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_02 | /dev/guide/chart.do | /api/dev/guide/chart | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_02 | /cosy/log/ajaxStatsList1.do | /api/cosy/log/statsList1 | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_02 | /cosy/log/ajaxDailyLogStatsList2.do | /api/cosy/log/dailyLogStatsList2 | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | list | /api/dev/guide | GET | - | { items: [], total } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /dev/guide/chart.do | /api/dev/guide/chart | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /dev/guide/eChart.do | /api/dev/guide/eChart | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /cobz/jobatpn/incView.do | /api/cobz/jobatpn/incView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /cobz/jobatpn/ajaxString.do | /api/cobz/jobatpn/string | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /cobz/jobform/incView.do | /api/cobz/jobform/incView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /cobz/jobintrcn/incView.do | /api/cobz/jobintrcn/incView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010100_03 | /cosy/code/ajaxListAll.do | /api/cosy/code | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
|  / COM_002 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
|  / COM_012 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
| COM_002 | 사용자 유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_002 | React Query, 세션 동안 유지 |
|  | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
| COM_001 | 부서 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_001 | React Query, 세션 동안 유지 |
| COM_003 | 사용자 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_003 | React Query, 세션 동안 유지 |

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

해당 없음 — 대상 JSP 3본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

_해당 없음 (Mapper 미검출)_

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

_Mapper 미검출_

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/dev/guide/chart | GET | GuideController.chartList → - → - | - | { items: [], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/guide | GET | GuideController.guideList → - → - | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/guide/eChart | POST | GuideController.eChartList → - → - | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/guide/eChart | GET | GuideController.eChartList → - → - | ?srchBgnde&srchEndde&sort | { items: [], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/guide/chart | POST | GuideController.chartList → - → - | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/log/statsList1 | POST | 확인 필요 | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/log/dailyLogStatsList2 | POST | 확인 필요 | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobatpn/incView | GET | JobAtpnController.incView → JobAtpnServiceImpl → JobAtpnMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobatpn/string | POST | JobAtpnController.ajaxString → JobAtpnServiceImpl → JobAtpnMapper | body: FormReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobform/incView | GET | 확인 필요 | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobintrcn/incView | GET | 확인 필요 | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/code | GET | CodeController.ajaxListAll → CodeServiceImpl → CodeMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| !isData(data_sample_eChart1) | 스크립트 검증 | 데이터가 없습니다! | JS | Zod refine / 서버 검증 | dev/guide/EChartList.jsp:L667 |
| !isData(data_sample_eChart2) | 스크립트 검증 | 데이터가 없습니다! | JS | Zod refine / 서버 검증 | dev/guide/EChartList.jsp:L1030 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | :   :   : | alert() → Toast | dev/guide/ChartList.jsp:L177 |
| MSG-002 | 알림 | 데이터가 없습니다! | alert() → Toast | dev/guide/EChartList.jsp:L668 |
| MSG-003 | 알림 | eChartPie1 onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L690 |
| MSG-004 | 알림 | eChartPie2 onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L720 |
| MSG-005 | 알림 | multiDonut onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L780 |
| MSG-006 | 알림 | donutChart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L810 |
| MSG-007 | 알림 | donut2 onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L840 |
| MSG-008 | 알림 | pyramid1 Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L871 |
| MSG-009 | 알림 | pyramid2 Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L902 |
| MSG-010 | 알림 | pyramidArea1 Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L933 |
| MSG-011 | 알림 | pyramidArea2 Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L965 |
| MSG-012 | 알림 | bar Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1077 |
| MSG-013 | 알림 | horizontalBar Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1132 |
| MSG-014 | 알림 | line Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1186 |
| MSG-015 | 알림 | smoothLine Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1242 |
| MSG-016 | 알림 | areaLine Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1296 |
| MSG-017 | 알림 | smoothAreaLine Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1352 |
| MSG-018 | 알림 | rader Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1404 |
| MSG-019 | 알림 | raderArea Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1458 |
| MSG-020 | 알림 | eChartGauge1 Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1487 |
| MSG-021 | 알림 | eChartGauge3 Chart onClick!! data console창 확인! | alert() → Toast | dev/guide/EChartList.jsp:L1529 |
| MSG-022 | 알림 | value  :     text :  #  option:selected | alert() → Toast | dev/guide/GuideList.jsp:L655 |
| MSG-023 | 알림 | value  :     text :  # _ _Nm | alert() → Toast | dev/guide/GuideList.jsp:L660 |
| MSG-024 | 알림 | 라디오 선택값  :  :radio[name=' ']:checked | alert() → Toast | dev/guide/GuideList.jsp:L661 |
| MSG-025 | 알림 | value  :     text :  # _ _Nm    체크여부  :  # _ :checked | alert() → Toast | dev/guide/GuideList.jsp:L666 |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

_메뉴 자원(TB_COSY_MENU_RSC) 미등록 — 확인 필요_

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 8곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: sanctnUserSeCdIdArr, sanctnUserIdArr, sanctnUserBgndeArr, userIdArr, deptIdArr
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
| DEV_010100_01 | /dev/guide/chart.do | /dev/guide | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010100_02 | /dev/guide/eChart.do | /dev/guide | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010100_03 | /dev/guide/list.do | /dev/guide | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | DEV_010100_01, DEV_010100_02, DEV_010100_03 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | DEV_010100_02, DEV_010100_03 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | DEV_010100_01, DEV_010100_02, DEV_010100_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | DEV_010100_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | DEV_010100_01, DEV_010100_02, DEV_010100_03 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | DEV_010100_03 |  |
| 업무 | <ChartList /> | dev/guide/ChartList.jsp | DEV_010100_01 | 목록 |
| 업무 | <EChartList /> | dev/guide/EChartList.jsp | DEV_010100_02 | 목록 |
| 업무 | <GuideList /> | dev/guide/GuideList.jsp | DEV_010100_03 | 목록 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | DEV_010100_02, DEV_010100_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | DEV_010100_02, DEV_010100_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | DEV_010100_02, DEV_010100_03 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | DEV_010100_01, DEV_010100_02, DEV_010100_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | DEV_010100_01, DEV_010100_02, DEV_010100_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| DEV_010100_01 | REQ-FN-DEV_010100_01-001 — 검색 조건()으로 가이드 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_01 | REQ-FN-DEV_010100_01-002 — 바차트, 바차트, 바차트(기준선), 바차트, 바차트, 바차트, 방사형 차트, 방사형 차트2, 파이차트, 파이(도넛) 차트 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_01 | REQ-FN-DEV_010100_01-003 — [개발가이드] 기능을 제공해야 한다 — 목록 조회 (/dev/guide/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_01 | REQ-FN-DEV_010100_01-004 — [차트] 기능을 제공해야 한다 — 처리(chart) (/dev/guide/chart.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_01 | REQ-FN-DEV_010100_01-005 — [E차트] 기능을 제공해야 한다 — 처리(eChart) (/dev/guide/eChart.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_01 | REQ-SC-DEV_010100_01-008 — 버튼유형(COM_020) 권한에 따라 [개발가이드, 차트, E차트] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-001 — 검색 조건(검색일시, ~)으로 가이드 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-002 — '표 #1' 목록에 INDEX, colNm, colCnt 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-003 — '표 #2' 목록에 INDEX, logDe, logTotCnt, logStoprtCnt 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-004 — pieChart1 소스보기 × Echart PieChart1 Source, pieChart2 소스보기 × Echart PieChart2 Source, minipieChart 소스보 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-005 — [개발가이드] 기능을 제공해야 한다 — 목록 조회 (/dev/guide/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-006 — [차트] 기능을 제공해야 한다 — 처리(chart) (/dev/guide/chart.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-007 — [E차트] 기능을 제공해야 한다 — 처리(eChart) (/dev/guide/eChart.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-008 — [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxStatsList1) (/cosy/log/ajaxStatsList1.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-009 — [샘플조회] 기능을 제공해야 한다 — 비동기 처리(ajaxStatsList1) (/cosy/log/ajaxStatsList1.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-010 — [차트생성] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-011 — [샘플조회] 기능을 제공해야 한다 — 비동기 처리(ajaxDailyLogStatsList2) (/cosy/log/ajaxDailyLogStatsList2.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-012 — [차트생성] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-FN-DEV_010100_02-013 — [차트생성] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_02 | REQ-SC-DEV_010100_02-018 — 버튼유형(COM_020) 권한에 따라 [개발가이드, 차트, E차트, 검색, 샘플조회, 차트생성] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-001 — 검색 조건()으로 가이드 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-002 — '총 n개' 목록에 부서명, 사용자ID, 사용자명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-003 — '표 #2' 목록에 부서ID, 부서명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-004 — [개발가이드] 기능을 제공해야 한다 — 목록 조회 (/dev/guide/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-005 — [차트] 기능을 제공해야 한다 — 처리(chart) (/dev/guide/chart.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-006 — [E차트] 기능을 제공해야 한다 — 처리(eChart) (/dev/guide/eChart.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-007 — [단일 부서] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-008 — [멀티 부서] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-009 — [단일 사용자] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-010 — [멀티 사용자] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-011 — [결재자] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-012 — [주의사항] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-013 — [주의사항] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-014 — [주의사항] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-015 — [양식] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-016 — [업무소개] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-017 — [업무소개] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-018 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-FN-DEV_010100_03-019 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010100_03 | REQ-SC-DEV_010100_03-024 — 버튼유형(COM_020) 권한에 따라 [개발가이드, 차트, E차트, 단일 부서, 멀티 부서, 단일 사용자, 멀티 사용자, 결재자, 주의사항, 양식, 업무소개, 삭제] 버튼 노출을  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
