# JSP → React 전환 요구사항 정의서 — CPW_070107 년도별 교육현황

> 근거: `blueit/docs/screen_analize.pdf` 4.9 준법활동 관리(관리부서) No.81 · 메뉴 ID CPW_070107 · 진입 URL `/cped/sttusyear/list.do`  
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
| 포함 범위 | CPW_070107 메뉴(준법활동 관리 > 교육관리 > 년도별 교육현황) 화면 JSP 11본: EdcSttusYearExcel, EdcSttusYearList, EdcPlanList, EdcPlanPopupList, EdcPlanPopupView, EdcPlanRegist, EdcPlanView, EdcResultList, EdcResultPopupView, EdcResultRegist, EdcResultView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 교육계획 상태 | 공통코드 COM_026 — 작성, 완료 |
| 교육결과 상태 | 공통코드 COM_027 — 작성, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_070107_01 | 년도별 교육현황 엑셀 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/sttusyear/EdcSttusYearExcel.jsp | /cped/sttusyear/exceldownJsp.do | EdcSttusYearController.exceldownJsp() | 리포트(엑셀) | N | 개선(다운로드 API) | 상 | 하 |  |
| CPW_070107_02 | 년도별 교육현황 목록 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/sttusyear/EdcSttusYearList.jsp | /cped/sttusyear/list.do, /cped/sttusyear/search.do | EdcSttusYearController.list(), EdcSttusYearController.search() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_070107_03 | 년도별 교육현황 목록 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/plan/EdcPlanList.jsp | /cped/plan/list.do, /cped/plan/search.do | EdcPlanController.list(), EdcPlanController.search() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_070107_04 | 년도별 교육현황 팝업 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/plan/EdcPlanPopupList.jsp | /cped/plan/popup/list.do, /cped/plan/popup/search.do | EdcPlanController.popupList(), EdcPlanController.popupList() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_070107_05 | 년도별 교육현황 팝업 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/plan/EdcPlanPopupView.jsp | /cped/plan/popup/view.do | EdcPlanController.popubView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPW_070107_06 | 년도별 교육현황 등록/수정 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/plan/EdcPlanRegist.jsp | /cped/plan/regist.do, /cped/plan/modify.do | EdcPlanController.regist(), EdcPlanController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_070107_07 | 년도별 교육현황 상세 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/plan/EdcPlanView.jsp | /cped/plan/view.do | EdcPlanController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_070107_08 | 년도별 교육현황 목록 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/result/EdcResultList.jsp | /cped/result/list.do, /cped/result/search.do | EdcResultController.list(), EdcResultController.search() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_070107_09 | 년도별 교육현황 팝업 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/result/EdcResultPopupView.jsp | /cped/result/popup/view.do | EdcResultController.popubView() | 팝업 | N | 개선(모달) | 상 | 하 | 엑셀 다운로드; 첨부파일 |
| CPW_070107_10 | 년도별 교육현황 등록/수정 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/result/EdcResultRegist.jsp | /cped/result/regist.do, /cped/result/modify.do | EdcResultController.regist(), EdcResultController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 엑셀 다운로드; 첨부파일 |
| CPW_070107_11 | 년도별 교육현황 상세 | 준법활동 관리 > 교육관리 > 년도별 교육현황 | /WEB-INF/jsp/cped/result/EdcResultView.jsp | /cped/result/view.do | EdcResultController.view() | 상세 | N | 유지 | 상 | 중 | 엑셀 다운로드; 첨부파일 |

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
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |

## 3. 화면 상세 분석

### 3.1 [CPW_070107_01] 년도별 교육현황 엑셀

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_01 / 년도별 교육현황 엑셀 |
| JSP 경로 | /WEB-INF/jsp/cped/sttusyear/EdcSttusYearExcel.jsp (82 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | 메뉴 클릭 (/cped/sttusyear/list.do); EdcSttusYearController.exceldownJsp → /cped/sttusyear/exceldownJsp.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 리포트(엑셀) 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | 데이터: ${wlist} | cped/sttusyear/EdcSttusYearExcel.jsp:L33-L77 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 년도별 교육현황 | edcSj | 출력(그리드) | - | - | - | ${wlist[].edcSj} | - | 목록 표 #1 L33 |
| 2 | 제목 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L33 |
| 3 | 월 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L33 |
| 4 | (무제) | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L33 |

**④ 버튼 및 이벤트**

_해당 없음_

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${w.weekOfMonth == 1}"> | 조건부 표시 — w.weekOfMonth == 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L45 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.edcTy == 'P'}"> | 조건부 표시 — r.edcTy == 'P' | 삼항 연산자/switch 렌더링 | L59 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.edcTy == 'R'}"> | 조건부 표시 — r.edcTy == 'R' | 삼항 연산자/switch 렌더링 | L60 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.calYearStart == w.weekYear && r.calWeekCnt > 0}"> | 데이터 존재 여부에 따른 표시 — r.calYearStart == w.weekYear && r.calWeekCnt > 0 | 삼항 연산자/switch 렌더링 | L66 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.calYearStart > w.weekYear \|\| r.calYearEnd < w.weekYear}"> | 조건부 표시 — r.calYearStart > w.weekYear \|\| r.calYearEnd < w.weekYear | 삼항 연산자/switch 렌더링 | L69 |
| JSTL <c:forEach> | <c:forEach items="${wlist}" var="w"> (외 동일 3건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L36 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L55 |
| JSTL <c:set> | <c:set var="backColor" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L57 |
| JSTL <c:set> | <c:set var="backColor" value="#3A86AC"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L59 |
| JSTL <c:set> | <c:set var="backColor" value="#257e4a"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L60 |
| EL 함수 fn:length() | ${fn:length(...) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L41 |
| <spring:message> | 다국어 메시지 키 4건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L27 |
| <form:form> | <form:form commandName="edcSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L31 |
| 스크립틀릿 | <% request.setCharacterEncoding("UTF-8"); String excelFileNm = (reques | 서버 Java 코드 실행 | 백엔드/프론트 유틸로 이관 | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_01-001 | FN | '목록' 목록에 년도별 교육현황, 제목, 월 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-DT-CPW_070107_01-002 | DT | 화면에서 사용하는 서버 요청 1건(/cped/sttusyear/exceldownJsp.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.2 [CPW_070107_02] 년도별 교육현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_02 / 년도별 교육현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cped/sttusyear/EdcSttusYearList.jsp (147 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | EdcSttusYearController.list → /cped/sttusyear/list.do; EdcSttusYearController.search → /cped/sttusyear/search.do |
| 호출 파라미터 | edcResultId, srchSttusCdId |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 교육년도, 구분, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cped/sttusyear/EdcSttusYearList.jsp:L11-L45 |
| 목록 영역 — 검색 결과 총 n 건 교육계획 교육결과 | 그리드(4개 컬럼), 페이징 | 데이터: ${wlist} | cped/sttusyear/EdcSttusYearList.jsp:L53-L107 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cped/sttusyear/EdcSttusYearList.jsp:L110 |
| 버튼 영역 | 검색, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/sttusyear/EdcSttusYearList.jsp:L41-L47 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 교육년도 | srchYy | 텍스트 | N | - | - | ${edcSttusVO.srchYy} | - | 검색 조건 · L16 |
| 2 | 구분 | srchEdcTy | 선택(콤보) | N | 전체 | - | ${edcSttusVO.srchEdcTy} | 고정 옵션 | 검색 조건 · L22 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${edcSttusVO.srchTy} | 고정 옵션 | 검색 조건 · L32 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${edcSttusVO.srchWrd} | - | 검색 조건 · L38 |
| 5 | 제목 | edcSj | 출력(그리드) | - | - | - | ${wlist[].edcSj} | - | 목록 표 #1 L53 |
| 6 | 월 | edcTy | 출력(그리드) | - | - | - | ${wlist[].edcTy} | - | 목록 표 #1 L53 |
| 7 | 월 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L53 |
| 8 | (무제) | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L53 |
| 9 | edcResultId | edcResultId | hidden | - | - | - | ${edcSttusVO.edcResultId} | - | 화면 간 전달 값 · L8 |
| 10 | srchSttusCdId | srchSttusCdId | hidden | - | - | - | ${edcSttusVO.srchSttusCdId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cped/sttusyear/search.do / fn_search | 페이지 새로고침(목록 재조회) | cped/sttusyear/EdcSttusYearList.jsp:L41, cped/sttusyear/EdcSttusYearList.jsp:L123 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cped/sttusyear/exceldown.do, /cped/sttusyear/exceldownJsp.do / exceldown | 엑셀 파일 다운로드 | cped/sttusyear/EdcSttusYearList.jsp:L47, cped/sttusyear/EdcSttusYearList.jsp:L117 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${fn:length(wlist) eq i.index+1}"> | 반복 순번에 따른 표시 — fn:length(wlist) eq i.index+1 | 삼항 연산자/switch 렌더링 | L63 |
| JSTL <c:choose>/<c:when> | <c:when test="${w.weekOfMonth == 1 and fn:length(wlist) eq i.index+1}"> | 반복 순번에 따른 표시 — w.weekOfMonth == 1 and fn:length(wlist) eq i.index+1 | 삼항 연산자/switch 렌더링 | L73 |
| JSTL <c:choose>/<c:when> | <c:when test="${w.weekOfMonth == 1}"> | 조건부 표시 — w.weekOfMonth == 1 | 삼항 연산자/switch 렌더링 | L74 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.edcTy == 'P'}"> | 조건부 표시 — r.edcTy == 'P' | 삼항 연산자/switch 렌더링 | L89 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.edcTy == 'R'}"> | 조건부 표시 — r.edcTy == 'R' | 삼항 연산자/switch 렌더링 | L90 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.calYearStart == w.weekYear && r.calWeekCnt > 0}"> | 데이터 존재 여부에 따른 표시 — r.calYearStart == w.weekYear && r.calWeekCnt > 0 | 삼항 연산자/switch 렌더링 | L96 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.calYearStart > w.weekYear \|\| r.calYearEnd < w.weekYear}"> | 조건부 표시 — r.calYearStart > w.weekYear \|\| r.calYearEnd < w.weekYear | 삼항 연산자/switch 렌더링 | L99 |
| JSTL <c:forEach> | <c:forEach items="${wlist}" var="w"> (외 동일 3건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L61 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L85 |
| JSTL <c:set> | <c:set var="classNm" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L87 |
| JSTL <c:set> | <c:set var="classNm" value="fc-event_p"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L89 |
| JSTL <c:set> | <c:set var="classNm" value="fc-event_r"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L90 |
| EL 함수 fn:length() | ${fn:length(...) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L63 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="edcSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 2건 (edcResultId, srchSttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L119 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L138 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L110 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L126 |

화면 스크립트 함수: `exceldown()` L117 — 엑셀 다운로드, `fn_search()` L123, `fn_view()` L134

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcSttusYearList (/cped/sttusyear/search.do) | 이동 | edcResultId, srchSttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cped/sttusyear/exceldown.do) | 호출 | edcResultId, srchSttusCdId | 파일 다운로드 | React: Blob 다운로드 |
| EdcSttusYearExcel (/cped/sttusyear/exceldownJsp.do) | 호출 | edcResultId, srchSttusCdId | 파일 다운로드 | React: Blob 다운로드 |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_02-001 | FN | 검색 조건(교육년도, 구분, 검색구분, 검색어)으로 년도별 교육현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070107_02-002 | FN | '검색 결과 총 n 건 교육계획 교육결과' 목록에 제목, 월, 월 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_02-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/sttusyear/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_02-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/sttusyear/exceldown.do, /cped/sttusyear/exceldownJsp.do). | 유지 | 상 | ④-2 |
| REQ-UI-CPW_070107_02-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070107_02-006 | DT | 화면에서 사용하는 서버 요청 6건(/cped/sttusyear/list.do, /cped/sttusyear/search.do, /cped/plan/popup/view.do, /cped/result/popup/view.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070107_02-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070107_02-008 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.3 [CPW_070107_03] 년도별 교육현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_03 / 년도별 교육현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cped/plan/EdcPlanList.jsp (93 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | EdcPlanController.list → /cped/plan/list.do; EdcPlanController.search → /cped/plan/search.do |
| 호출 파라미터 | edcPlanId |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 교육년도, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cped/plan/EdcPlanList.jsp:L8-L39 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.edcPlanId}'); | cped/plan/EdcPlanList.jsp:L45-L80 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cped/plan/EdcPlanList.jsp:L81 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/plan/EdcPlanList.jsp:L35-L42 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 교육년도 | srchEdcPlanYy | 텍스트 | N | - | - | ${edcPlanVO.srchEdcPlanYy} | - | 검색 조건 · L13 |
| 2 | 상태 | srchPlanSttusCdId | 선택(콤보) | N | 전체 | - | ${edcPlanVO.srchPlanSttusCdId} | 공통코드 COM_026(교육계획 상태) | 검색 조건 · L19 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 교육명 | - | ${edcPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L25 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${edcPlanVO.srchWrd} | - | 검색 조건 · L32 |
| 5 | 교육년도 | edcPlanYy | 출력(그리드) | - | - | - | ${list[].edcPlanYy} | - | 목록 표 #1 L45 · 정렬키 EDC_PLAN_YY |
| 6 | 과정명 | crseNm | 출력(그리드) | - | - | - | ${list[].crseNm} | - | 목록 표 #1 L45 · 정렬키 CRSE_NM |
| 7 | 차수 | planOdr | 출력(그리드) | - | - | - | ${list[].planOdr} | - | 목록 표 #1 L45 · 정렬키 PLAN_ODR |
| 8 | 교육명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L45 · 정렬키 PLAN_SJ |
| 9 | 교육기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L45 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 10 | 상태 | planSttusCdNm | 출력(그리드) | - | - | - | ${list[].planSttusCdNm} | - | 목록 표 #1 L45 · 정렬키 PLAN_STTUS_CD_NM |
| 11 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L45 · 정렬키 UPD_USER_NM |
| 12 | edcPlanId | edcPlanId | hidden | - | - | - | ${edcPlanVO.edcPlanId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cped/plan/search.do / goAction | 페이지 새로고침(목록 재조회) | cped/plan/EdcPlanList.jsp:L35 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cped/plan/regist.do / goAction | 페이지 이동(새로고침) | cped/plan/EdcPlanList.jsp:L41 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cped/plan/exceldown.do / goAction | 엑셀 파일 다운로드 | cped/plan/EdcPlanList.jsp:L42 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cped/plan/view.do / fn_view | 페이지 이동(새로고침) | cped/plan/EdcPlanList.jsp:L45 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L68 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="edcPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (edcPlanId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchPlanSttusCdId" queryKey="selectCodeList" paramVal="COM_026"> | 공통코드 COM_026(교육계획 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_026" /> + /api/codes/COM_026 | L19 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L35 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L81 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L58 |

화면 스크립트 함수: `fn_view()` L87

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcPlanList (/cped/plan/search.do) | 이동 | edcPlanId | 페이지 이동(form submit) | React: navigate(route, state) |
| EdcPlanRegist (/cped/plan/regist.do) | 이동 | edcPlanId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cped/plan/exceldown.do) | 호출 | edcPlanId | 파일 다운로드 | React: Blob 다운로드 |
| EdcPlanView (/cped/plan/view.do) | 이동 | edcPlanId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_03-001 | FN | 검색 조건(교육년도, 상태, 검색구분, 검색어)으로 년도별 교육현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070107_03-002 | FN | '검색 결과 총 n 건' 목록에 교육년도, 과정명, 차수, 교육명, 교육기간, 상태, 등록자 컬럼을 표시해야 한다 (정렬: 교육년도, 과정명, 차수, 교육명, 교육기간, 상태, 등록자) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_03-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_03-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070107_03-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/plan/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070107_03-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPW_070107_03-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070107_03-008 | DT | 화면에서 사용하는 서버 요청 5건(/cped/plan/list.do, /cped/plan/search.do, /cped/plan/exceldown.do, /cped/plan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070107_03-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070107_03-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.4 [CPW_070107_04] 년도별 교육현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_04 / 년도별 교육현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cped/plan/EdcPlanPopupList.jsp (91 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | EdcPlanController.popupList → /cped/plan/popup/list.do; EdcPlanController.popupList → /cped/plan/popup/search.do |
| 호출 파라미터 | edcPlanId |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 교육년도, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cped/plan/EdcPlanPopupList.jsp:L8-L34 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.edcPlanId}'); | cped/plan/EdcPlanPopupList.jsp:L34-L66 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cped/plan/EdcPlanPopupList.jsp:L67 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/plan/EdcPlanPopupList.jsp:L29 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 교육년도 | srchEdcPlanYy | 텍스트 | N | - | - | ${edcPlanVO.srchEdcPlanYy} | - | 검색 조건 · L13 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 교육명 | - | ${edcPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L20 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${edcPlanVO.srchWrd} | - | 검색 조건 · L26 |
| 4 | 교육년도 | edcPlanYy | 출력(그리드) | - | - | - | ${list[].edcPlanYy} | - | 목록 표 #1 L34 · 정렬키 EDC_PLAN_YY |
| 5 | 과정명 | crseNm | 출력(그리드) | - | - | - | ${list[].crseNm} | - | 목록 표 #1 L34 · 정렬키 CRSE_NM |
| 6 | 차수 | planOdr | 출력(그리드) | - | - | - | ${list[].planOdr} | - | 목록 표 #1 L34 · 정렬키 PLAN_ODR |
| 7 | 교육명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L34 · 정렬키 PLAN_SJ |
| 8 | 교육기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L34 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 9 | 결과보고여부 | reportAt | 출력(그리드) | - | - | - | ${list[].reportAt} | - | 목록 표 #1 L34 · 정렬키 REPORT_AT |
| 10 | edcPlanId | edcPlanId | hidden | - | - | - | ${edcPlanVO.edcPlanId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cped/plan/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cped/plan/EdcPlanPopupList.jsp:L29 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 비동기 상세 조회 | Ajax POST(동기, JSON) | /cped/plan/ajaxView.do / fn_view | 부모창 콜백 후 닫기 | cped/plan/EdcPlanPopupList.jsp:L34 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L55 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="edcPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (edcPlanId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L72 |
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L29 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L80 |
| 부모창 연동 | 인라인 <script> 함수 | window.opener 직접 접근 | onSelect/onClose 콜백 prop | L85 |
| 페이징 | 인라인 <script> 함수 | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L67 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L46 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L74 |

화면 스크립트 함수: `fn_view()` L77

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcPlanPopupList (/cped/plan/popup/search.do) | 이동 | edcPlanId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 상세 조회 (/cped/plan/ajaxView.do) | 호출 | edcPlanId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_04-001 | FN | 검색 조건(교육년도, 검색구분, 검색어)으로 년도별 교육현황 팝업 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070107_04-002 | FN | '검색 결과 총 n 건' 목록에 교육년도, 과정명, 차수, 교육명, 교육기간, 결과보고여부 컬럼을 표시해야 한다 (정렬: 교육년도, 과정명, 차수, 교육명, 교육기간, 결과보고여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_04-004 | FN | 목록 행 선택 시 '비동기 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_070107_04-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_070107_04-006 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070107_04-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_070107_04-008 | DT | 화면에서 사용하는 서버 요청 3건(/cped/plan/popup/list.do, /cped/plan/popup/search.do, /cped/plan/ajaxView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070107_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPW_070107_05] 년도별 교육현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_05 / 년도별 교육현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cped/plan/EdcPlanPopupView.jsp (51 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | EdcPlanController.popubView → /cped/plan/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 | 항목 6개 | cped/plan/EdcPlanPopupView.jsp:L8-L44 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cped/plan/EdcPlanPopupView.jsp:L39 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 과정명 | crseNm | 표시(조회) | - | - | - | ${edcPlanVO.crseNm} | - | 출력 · 표 #1 L8 |
| 2 | 교육년도 / 차수 | edcPlanYy | 표시(조회) | - | - | - | ${edcPlanVO.edcPlanYy} | - | 출력 · 표 #1 L8 |
| 3 | 교육년도 / 차수 | planOdr | 표시(조회) | - | - | - | ${edcPlanVO.planOdr} | - | 출력 · 표 #1 L8 |
| 4 | 교육기간 | planBgnde | 표시(조회) | - | - | date | ${edcPlanVO.planBgnde} | - | 출력 · 표 #1 L8 |
| 5 | 교육기간 | planEndde | 표시(조회) | - | - | date | ${edcPlanVO.planEndde} | - | 출력 · 표 #1 L8 |
| 6 | 교육명 | planSj | 표시(조회) | - | - | 최대 500 byte | ${edcPlanVO.planSj} | - | 출력 · 표 #1 L8 |
| 7 | 내용 | planCn | 장문(textarea) | - | - | 최대 4000 byte | ${edcPlanVO.planCn} | - | 출력 · 표 #1 L8 |
| 8 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

_해당 없음_

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="edcPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L39 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_05-001 | FN | 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_070107_05-002 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-DT-CPW_070107_05-003 | DT | 화면에서 사용하는 서버 요청 1건(/cped/plan/popup/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.6 [CPW_070107_06] 년도별 교육현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_06 / 년도별 교육현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cped/plan/EdcPlanRegist.jsp (131 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | EdcPlanController.regist → /cped/plan/regist.do; EdcPlanController.modify → /cped/plan/modify.do |
| 호출 파라미터 | edcPlanId, edcCrseId, planSttusCdId |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 | 항목 6개 · 필수 4개 | cped/plan/EdcPlanRegist.jsp:L15-L76 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cped/plan/EdcPlanRegist.jsp:L70 |
| 버튼 영역 | 검색, 취소, 목록, 임시저장, 확정 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/plan/EdcPlanRegist.jsp:L26-L81 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 과정명 | crseNm | 표시(조회) | - | - | - | ${edcPlanVO.crseNm} | - | 출력 · 표 #1 L15 |
| 2 | 교육년도 / 차수 | edcPlanYy | 텍스트 | Y | - | - | ${edcPlanVO.edcPlanYy} | - | 입력 · 표 #1 L15 |
| 3 | 교육년도 / 차수 | planOdr | 텍스트 | Y | - | 최대 3자 | ${edcPlanVO.planOdr} | - | 입력 · 표 #1 L15 |
| 4 | 교육기간 | planBgnde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${edcPlanVO.planBgnde} | - | 입력 · 표 #1 L15 |
| 5 | 교육기간 | planEndde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${edcPlanVO.planEndde} | - | 입력 · 표 #1 L15 |
| 6 | 교육명 | planSj | 텍스트 | Y | - | 최대 500 byte | ${edcPlanVO.planSj} | - | 입력 · 표 #1 L15 |
| 7 | 내용 | planCn | 장문(textarea) | N | - | 최대 4000 byte | ${edcPlanVO.planCn} | - | 입력 · 표 #1 L15 |
| 8 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L15 |
| 9 | edcPlanId | edcPlanId | hidden | - | - | - | ${edcPlanVO.edcPlanId} | - | 화면 간 전달 값 · L10 |
| 10 | edcCrseId | edcCrseId | hidden | - | - | - | ${edcPlanVO.edcCrseId} | - | 화면 간 전달 값 · L11 |
| 11 | planSttusCdId | planSttusCdId | hidden | - | - | - | ${edcPlanVO.planSttusCdId} | - | 화면 간 전달 값 · L12 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 교육과정 | 팝업(window.open) | /cped/crse/popup/list.do / fn_edcCrsePopup | 팝업 표시 → 선택 값 콜백 반영 | cped/plan/EdcPlanRegist.jsp:L26, cped/plan/EdcPlanRegist.jsp:L92 |
| 2 | 취소 | click | 교육과정 셋팅 | 스크립트 처리 | fn_setEdcCrse | 화면 내 처리 | cped/plan/EdcPlanRegist.jsp:L27, cped/plan/EdcPlanRegist.jsp:L99 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cped/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cped/plan/EdcPlanRegist.jsp:L79 |
| 4 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cped/plan/insert.do, /cped/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cped/plan/EdcPlanRegist.jsp:L80, cped/plan/EdcPlanRegist.jsp:L111 |
| 5 | 확정 | click | 등록 처리, 수정 처리 | form submit(POST) | /cped/plan/insert.do, /cped/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cped/plan/EdcPlanRegist.jsp:L81, cped/plan/EdcPlanRegist.jsp:L111 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty edcPlanVO.edcPlanId}"> | 데이터 존재 여부에 따른 표시 — empty edcPlanVO.edcPlanId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty edcPlanVO.edcCrseId}"> | 데이터 존재 여부에 따른 표시 — !empty edcPlanVO.edcCrseId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L28 |
| JSTL <c:if> | <c:if test="${!empty edcPlanVO.edcPlanYy}"> | 데이터 존재 여부에 따른 표시 — !empty edcPlanVO.edcPlanYy | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L35 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="nowYy" value="${syear}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L34 |
| JSTL <c:set> | <c:set var="nowYy" value="${edcPlanVO.edcPlanYy}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L35 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L24 |
| <form:form> | <form:form commandName="edcPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (edcPlanId, edcCrseId, planSttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L70 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="edcPlanVO" staticJavascript="false" xhtml="true" cdata="fa | Commons Validator 클라이언트 검증 스크립트 생성(edcPlanVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L87 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L46 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L79 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L95 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L70 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L114 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L102 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L119 |

화면 스크립트 함수: `fn_edcCrsePopup()` L92 — 교육과정, `fn_setEdcCrse()` L99 — 교육과정 셋팅, `fn_save()` L111

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcCrsePopupList (/cped/crse/popup/list.do) | 호출 | edcPlanId, edcCrseId, planSttusCdId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| EdcPlanList (/cped/plan/list.do) | 이동 | edcPlanId, edcCrseId, planSttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cped/plan/insert.do) | 처리 | edcPlanId, edcCrseId, planSttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cped/plan/update.do) | 처리 | edcPlanId, edcCrseId, planSttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /file/fileUpload.do (/file/fileUpload.do) | 포함 | c:param | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_06-001 | FN | 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 과정명, 교육년도 / 차수, 교육기간, 교육명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_06-002 | FN | [검색] 기능을 제공해야 한다 — 교육과정 (/cped/crse/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_06-003 | FN | [취소] 기능을 제공해야 한다 — 교육과정 셋팅. | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070107_06-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070107_06-005 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cped/plan/insert.do, /cped/plan/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070107_06-006 | FN | [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cped/plan/insert.do, /cped/plan/update.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_070107_06-007 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070107_06-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070107_06-009 | DT | 화면에서 사용하는 서버 요청 6건(/cped/plan/regist.do, /cped/plan/modify.do, /cped/crse/popup/list.do, /cped/plan/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070107_06-010 | BR | 필수 항목(교육년도 / 차수, 교육기간, 교육명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_070107_06-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070107_06-012 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.7 [CPW_070107_07] 년도별 교육현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_07 / 년도별 교육현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cped/plan/EdcPlanView.jsp (68 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | EdcPlanController.view → /cped/plan/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 | 항목 6개 | cped/plan/EdcPlanView.jsp:L8-L52 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cped/plan/EdcPlanView.jsp:L46 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/plan/EdcPlanView.jsp:L56-L60 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 과정명 | crseNm | 표시(조회) | - | - | - | ${edcPlanVO.crseNm} | - | 출력 · 표 #1 L8 |
| 2 | 교육년도 / 차수 | edcPlanYy | 표시(조회) | - | - | - | ${edcPlanVO.edcPlanYy} | - | 출력 · 표 #1 L8 |
| 3 | 교육년도 / 차수 | planOdr | 표시(조회) | - | - | - | ${edcPlanVO.planOdr} | - | 출력 · 표 #1 L8 |
| 4 | 교육기간 | planBgnde | 표시(조회) | - | - | date | ${edcPlanVO.planBgnde} | - | 출력 · 표 #1 L8 |
| 5 | 교육기간 | planEndde | 표시(조회) | - | - | date | ${edcPlanVO.planEndde} | - | 출력 · 표 #1 L8 |
| 6 | 교육명 | planSj | 표시(조회) | - | - | 최대 500 byte | ${edcPlanVO.planSj} | - | 출력 · 표 #1 L8 |
| 7 | 내용 | planCn | 장문(textarea) | - | - | 최대 4000 byte | ${edcPlanVO.planCn} | - | 출력 · 표 #1 L8 |
| 8 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cped/plan/search.do / goSrchList | 화면 내 처리 | cped/plan/EdcPlanView.jsp:L56 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cped/plan/regist.do / goAction | 페이지 이동(새로고침) | cped/plan/EdcPlanView.jsp:L57 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cped/plan/modify.do / goAction | 페이지 이동(새로고침) | cped/plan/EdcPlanView.jsp:L59 |
| 4 | 삭제 | click | 삭제 처리 | form submit(POST) | /cped/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cped/plan/EdcPlanView.jsp:L60 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${edcPlanVO.planSttusCdId != 'COM_026_002'}"> | 업무 상태(코드)에 따른 표시 분기 — edcPlanVO.planSttusCdId != 'COM_026_002'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L58 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="edcPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L46 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L57 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcPlanList (/cped/plan/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| EdcPlanRegist (/cped/plan/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| EdcPlanRegist (/cped/plan/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cped/plan/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_07-001 | FN | 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_07-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_07-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070107_07-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cped/plan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070107_07-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cped/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_070107_07-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070107_07-007 | DT | 화면에서 사용하는 서버 요청 5건(/cped/plan/view.do, /cped/plan/delete.do, /cped/plan/modify.do, /cped/plan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070107_07-008 | BR | 업무 상태(코드)에 따른 표시 분기 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (edcPlanVO.planSttusCdId != 'COM_026_002'(완료)). | 유지 | 상 | ④-3, ⑤, 6.1 |
| REQ-SC-CPW_070107_07-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.8 [CPW_070107_08] 년도별 교육현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_08 / 년도별 교육현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cped/result/EdcResultList.jsp (104 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | EdcResultController.list → /cped/result/list.do; EdcResultController.search → /cped/result/search.do |
| 호출 파라미터 | edcResultId |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 교육년도, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cped/result/EdcResultList.jsp:L8-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(10개 컬럼), 페이징 | 행 클릭: fn_view('${r.edcResultId}'); | cped/result/EdcResultList.jsp:L47-L91 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cped/result/EdcResultList.jsp:L92 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/result/EdcResultList.jsp:L37-L44 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 교육년도 | srchEdcResultYy | 텍스트 | N | - | - | ${edcResultVO.srchEdcResultYy} | - | 검색 조건 · L13 |
| 2 | 상태 | srchResultSttusCdId | 선택(콤보) | N | 전체 | - | ${edcResultVO.srchResultSttusCdId} | 공통코드 COM_027(교육결과 상태) | 검색 조건 · L20 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${edcResultVO.srchTy} | 고정 옵션 | 검색 조건 · L27 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${edcResultVO.srchWrd} | - | 검색 조건 · L34 |
| 5 | 교육년도 | edcResultYy | 출력(그리드) | - | - | - | ${list[].edcResultYy} | - | 목록 표 #1 L47 · 정렬키 EDC_RESULT_YY |
| 6 | 과정명 | crseNm | 출력(그리드) | - | - | - | ${list[].crseNm} | - | 목록 표 #1 L47 · 정렬키 CRSE_NM |
| 7 | 차수 | resultOdr | 출력(그리드) | - | - | - | ${list[].resultOdr} | - | 목록 표 #1 L47 · 정렬키 RESULT_ODR |
| 8 | 제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L47 · 정렬키 RESULT_SJ |
| 9 | 교육기간 | resultBgnde | 출력(그리드) | - | - | - | ${list[].resultBgnde} | - | 목록 표 #1 L47 · 정렬키 RESULT_BGNDE, RESULT_ENDDE |
| 10 | 대상자 | userCnt | 출력(그리드) | - | - | - | ${list[].userCnt} | - | 목록 표 #1 L47 · 정렬키 USER_CNT |
| 11 | 참석자 | atndncCnt | 출력(그리드) | - | - | - | ${list[].atndncCnt} | - | 목록 표 #1 L47 · 정렬키 ATNDNC_CNT |
| 12 | 수료자 | complCnt | 출력(그리드) | - | - | - | ${list[].complCnt} | - | 목록 표 #1 L47 · 정렬키 COMPL_CNT |
| 13 | 상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #1 L47 · 정렬키 RESULT_STTUS_CD_NM |
| 14 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L47 · 정렬키 UPD_USER_NM |
| 15 | edcResultId | edcResultId | hidden | - | - | - | ${edcResultVO.edcResultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cped/result/search.do / goAction | 페이지 새로고침(목록 재조회) | cped/result/EdcResultList.jsp:L37 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cped/result/regist.do / goAction | 페이지 이동(새로고침) | cped/result/EdcResultList.jsp:L43 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cped/result/exceldown.do / goAction | 엑셀 파일 다운로드 | cped/result/EdcResultList.jsp:L44 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cped/result/view.do / fn_view | 페이지 이동(새로고침) | cped/result/EdcResultList.jsp:L47 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L76 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="edcResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (edcResultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultSttusCdId" queryKey="selectCodeList" paramVal="COM_027"> | 공통코드 COM_027(교육결과 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_027" /> + /api/codes/COM_027 | L20 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L37 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L92 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L63 |

화면 스크립트 함수: `fn_view()` L98

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcResultList (/cped/result/search.do) | 이동 | edcResultId | 페이지 이동(form submit) | React: navigate(route, state) |
| EdcResultRegist (/cped/result/regist.do) | 이동 | edcResultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cped/result/exceldown.do) | 호출 | edcResultId | 파일 다운로드 | React: Blob 다운로드 |
| EdcResultView (/cped/result/view.do) | 이동 | edcResultId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_08-001 | FN | 검색 조건(교육년도, 상태, 검색구분, 검색어)으로 년도별 교육현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070107_08-002 | FN | '검색 결과 총 n 건' 목록에 교육년도, 과정명, 차수, 제목, 교육기간, 대상자, 참석자, 수료자, 상태, 등록자 컬럼을 표시해야 한다 (정렬: 교육년도, 과정명, 차수, 제목, 교육기간, 대상자, 참석자, 수료자, 상태, 등록자) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_08-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/result/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_08-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/result/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070107_08-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070107_08-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPW_070107_08-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070107_08-008 | DT | 화면에서 사용하는 서버 요청 5건(/cped/result/list.do, /cped/result/search.do, /cped/result/exceldown.do, /cped/result/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070107_08-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070107_08-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.9 [CPW_070107_09] 년도별 교육현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_09 / 년도별 교육현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cped/result/EdcResultPopupView.jsp (149 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | EdcResultController.popubView → /cped/result/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 교육 대상자 | page-header 기준 영역 구분 | cped/result/EdcResultPopupView.jsp |
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 데이터: ${ilist} | cped/result/EdcResultPopupView.jsp:L64-L92 |
| 입력/표시 영역 — 표 #2 | 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 | 항목 13개 | cped/result/EdcResultPopupView.jsp:L8-L103 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼) | 데이터: ${tlist} | cped/result/EdcResultPopupView.jsp:L113-L141 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cped/result/EdcResultPopupView.jsp:L98 |
| 버튼 영역 | 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/result/EdcResultPopupView.jsp:L109 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 강사명 | instNm | 출력(그리드) | - | - | - | ${ilist[].instNm} | - | 목록 표 #1 L64 |
| 2 | 교육일수 | instDaycnt | 출력(그리드) | - | - | - | ${ilist[].instDaycnt} | - | 목록 표 #1 L64 |
| 3 | 교육시간 | instTime | 출력(그리드) | - | - | - | ${ilist[].instTime} | - | 목록 표 #1 L64 |
| 4 | 평점 | instScore | 출력(그리드) | - | - | - | ${ilist[].instScore} | - | 목록 표 #1 L64 |
| 5 | 비고 | resultInstRm | 출력(그리드) | - | - | - | ${ilist[].resultInstRm} | - | 목록 표 #1 L64 |
| 6 | 교육장소 | resultPlace | 표시(조회) | - | - | 최대 500 byte | ${edcResultVO.resultPlace} | - | 출력 · 표 #2 L8 |
| 7 | 교육명 | planSj | 표시(조회) | - | - | - | ${edcResultVO.planSj} | - | 출력 · 표 #2 L8 |
| 8 | 과정명 | crseNm | 표시(조회) | - | - | - | ${edcResultVO.crseNm} | - | 출력 · 표 #2 L8 |
| 9 | 교육대상유형 | edcTrgetTyCdNm | 표시(조회) | - | - | - | ${edcResultVO.edcTrgetTyCdNm} | - | 출력 · 표 #2 L8 |
| 10 | 교육년도 / 차수 | edcResultYy | 표시(조회) | - | - | - | ${edcResultVO.edcResultYy} | - | 출력 · 표 #2 L8 |
| 11 | 교육년도 / 차수 | resultOdr | 표시(조회) | - | - | - | ${edcResultVO.resultOdr} | - | 출력 · 표 #2 L8 |
| 12 | 교육기간 | resultBgnde | 표시(조회) | - | - | date | ${edcResultVO.resultBgnde} | - | 출력 · 표 #2 L8 |
| 13 | 교육기간 | resultEndde | 표시(조회) | - | - | date | ${edcResultVO.resultEndde} | - | 출력 · 표 #2 L8 |
| 14 | 교육일수 | resultDaycnt | 표시(조회) | - | - | - | ${edcResultVO.resultDaycnt} | - | 출력 · 표 #2 L8 |
| 15 | 교육시간 | resultTime | 표시(조회) | - | - | - | ${edcResultVO.resultTime} | - | 출력 · 표 #2 L8 |
| 16 | 제목 | resultSj | 표시(조회) | - | - | 최대 500 byte | ${edcResultVO.resultSj} | - | 출력 · 표 #2 L8 |
| 17 | 내용 | resultCn | 장문(textarea) | - | - | 최대 4000 byte | ${edcResultVO.resultCn} | - | 출력 · 표 #2 L8 |
| 18 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L8 |
| 19 | 교육대상자 | userNm | 출력(그리드) | - | - | - | ${tlist[].userNm} | - | 목록 표 #3 L113 |
| 20 | 참석여부 | atndncAt | 출력(그리드) | - | - | - | ${tlist[].atndncAt} | - | 목록 표 #3 L113 |
| 21 | 수료여부 | complAt | 출력(그리드) | - | - | - | ${tlist[].complAt} | - | 목록 표 #3 L113 |
| 22 | 교육점수 | edcScore | 출력(그리드) | - | - | - | ${tlist[].edcScore} | - | 목록 표 #3 L113 |
| 23 | 비고 | resultUserRm | 출력(그리드) | - | - | - | ${tlist[].resultUserRm} | - | 목록 표 #3 L113 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cped/result/target/exceldown.do / goAction | 엑셀 파일 다운로드 | cped/result/EdcResultPopupView.jsp:L109 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty r.deptNm}"> | 데이터 존재 여부에 따른 표시 — !empty r.deptNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L133 |
| JSTL <c:choose>/<c:when> | <c:when test="${edcResultVO.edcPlanAt == 'Y'}"> | 조건부 표시 — edcResultVO.edcPlanAt == 'Y' | 삼항 연산자/switch 렌더링 | L19 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L82 |
| JSTL <c:forEach> | <c:forEach items="${tlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L131 |
| <spring:message> | 다국어 메시지 키 30건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="edcResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L98 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L109 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cped/result/target/exceldown.do) | 호출 | form 값 | 파일 다운로드 | React: Blob 다운로드 |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_09-001 | FN | '목록' 목록에 강사명, 교육일수, 교육시간, 평점, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_09-002 | FN | 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070107_09-003 | FN | '목록' 목록에 교육대상자, 참석여부, 수료여부, 교육점수, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070107_09-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/target/exceldown.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_070107_09-005 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-DT-CPW_070107_09-006 | DT | 화면에서 사용하는 서버 요청 2건(/cped/result/popup/view.do, /cped/result/target/exceldown.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-FN-CPW_070107_09-007 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.10 [CPW_070107_10] 년도별 교육현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_10 / 년도별 교육현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cped/result/EdcResultRegist.jsp (607 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | EdcResultController.regist → /cped/result/regist.do; EdcResultController.modify → /cped/result/modify.do |
| 호출 파라미터 | edcResultId, edcPlanId, edcCrseId, resultSttusCdId |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 교육 대상자 | page-header 기준 영역 구분 | cped/result/EdcResultRegist.jsp |
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 데이터: ${ilist} | cped/result/EdcResultRegist.jsp:L116-L147 |
| 입력/표시 영역 — 표 #2 | 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 | 항목 13개 · 필수 8개 | cped/result/EdcResultRegist.jsp:L16-L159 |
| 목록 영역 — 표 #3 | 그리드(6개 컬럼) | 데이터: ${tlist} | cped/result/EdcResultRegist.jsp:L178-L223 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cped/result/EdcResultRegist.jsp:L153 |
| 버튼 영역 | 검색, 취소, 추가, 삭제, 목록, 임시저장, 확정, 엑셀양식다운로드, 엑셀업로드, 전체삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/result/EdcResultRegist.jsp:L40-L260 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 강사명 | edcInstId | 출력(그리드) | - | - | - | ${ilist[].edcInstId} | - | 목록 표 #1 L116 |
| 2 | 교육일수 | instDaycntArr | 출력(그리드) · 텍스트 | - | - | - | ${ilist[].instDaycntArr} | - | 목록 표 #1 L116 |
| 3 | 교육시간 | instTimeArr | 출력(그리드) · 텍스트 | - | - | - | ${ilist[].instTimeArr} | - | 목록 표 #1 L116 |
| 4 | 평점 | instScoreArr | 출력(그리드) · 텍스트 | - | - | - | ${ilist[].instScoreArr} | - | 목록 표 #1 L116 |
| 5 | 비고 | resultInstRmArr | 출력(그리드) · 텍스트 | - | - | - | ${ilist[].resultInstRmArr} | - | 목록 표 #1 L116 |
| 6 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L116 |
| 7 | 계획여부 | edcPlanAt | 라디오 | Y | Y | - | ${edcResultVO.edcPlanAt} | - | 입력 · 표 #2 L16 |
| 8 | 교육장소 | resultPlace | 텍스트 | N | - | 최대 500 byte | ${edcResultVO.resultPlace} | - | 입력 · 표 #2 L16 |
| 9 | 교육명 | planSj | 표시(조회) | - | - | - | ${edcResultVO.planSj} | - | 출력 · 표 #2 L16 |
| 10 | 과정명 | crseNm | 표시(조회) | - | - | - | ${edcResultVO.crseNm} | - | 출력 · 표 #2 L16 |
| 11 | 교육대상유형 | edcTrgetTyCdId | 라디오 | Y | 전체 | - | ${edcResultVO.edcTrgetTyCdId} | 공통코드 COM_028 | 입력 · 표 #2 L16 |
| 12 | 교육년도 / 차수 | edcResultYy | 텍스트 | Y | - | - | ${edcResultVO.edcResultYy} | - | 입력 · 표 #2 L16 |
| 13 | 교육년도 / 차수 | resultOdr | 텍스트 | Y | - | 최대 3자 | ${edcResultVO.resultOdr} | - | 입력 · 표 #2 L16 |
| 14 | 교육기간 | resultBgnde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${edcResultVO.resultBgnde} | - | 입력 · 표 #2 L16 |
| 15 | 교육기간 | resultEndde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${edcResultVO.resultEndde} | - | 입력 · 표 #2 L16 |
| 16 | 교육일수 | resultDaycnt | 텍스트 | N | - | 최대 3자 | ${edcResultVO.resultDaycnt} | - | 입력 · 표 #2 L16 |
| 17 | 교육시간 | resultTime | 텍스트 | N | - | 최대 3자 | ${edcResultVO.resultTime} | - | 입력 · 표 #2 L16 |
| 18 | 제목 | resultSj | 텍스트 | Y | - | 최대 500 byte | ${edcResultVO.resultSj} | - | 입력 · 표 #2 L16 |
| 19 | 내용 | resultCn | 장문(textarea) | N | - | 최대 4000 byte | ${edcResultVO.resultCn} | - | 입력 · 표 #2 L16 |
| 20 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #2 L16 |
| 21 | 교육대상자 | edcUserId | 출력(그리드) | - | - | - | ${tlist[].edcUserId} | - | 목록 표 #3 L178 |
| 22 | 참석여부 | atndncAtArr | 출력(그리드) · 선택(콤보) | - | - | - | ${tlist[].atndncAtArr} | - | 목록 표 #3 L178 |
| 23 | 수료여부 | complAtArr | 출력(그리드) · 선택(콤보) | - | - | - | ${tlist[].complAtArr} | - | 목록 표 #3 L178 |
| 24 | 교육점수 | edcScoreArr | 출력(그리드) · 텍스트 | - | - | - | ${tlist[].edcScoreArr} | - | 목록 표 #3 L178 |
| 25 | 비고 | resultUserRmArr | 출력(그리드) · 텍스트 | - | - | - | ${tlist[].resultUserRmArr} | - | 목록 표 #3 L178 |
| 26 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L178 |
| 27 | instDaycntArr | instDaycntArr | 텍스트 | N | - | - | ${edcResultVO.instDaycntArr} | - | 입력 · 표 #4 L229 |
| 28 | instTimeArr | instTimeArr | 텍스트 | N | - | - | ${edcResultVO.instTimeArr} | - | 입력 · 표 #4 L229 |
| 29 | instScoreArr | instScoreArr | 텍스트 | N | - | - | ${edcResultVO.instScoreArr} | - | 입력 · 표 #4 L229 |
| 30 | resultInstRmArr | resultInstRmArr | 텍스트 | N | - | - | ${edcResultVO.resultInstRmArr} | - | 입력 · 표 #4 L229 |
| 31 | atndncAtArr | atndncAtArr | 선택(콤보) | N | - | - | ${edcResultVO.atndncAtArr} | - | 입력 · 표 #5 L240 |
| 32 | complAtArr | complAtArr | 선택(콤보) | N | - | - | ${edcResultVO.complAtArr} | - | 입력 · 표 #5 L240 |
| 33 | edcScoreArr | edcScoreArr | 텍스트 | N | - | - | ${edcResultVO.edcScoreArr} | - | 입력 · 표 #5 L240 |
| 34 | resultUserRmArr | resultUserRmArr | 텍스트 | N | - | - | ${edcResultVO.resultUserRmArr} | - | 입력 · 표 #5 L240 |
| 35 | edcResultId | edcResultId | hidden | - | - | - | ${edcResultVO.edcResultId} | - | 화면 간 전달 값 · L10 |
| 36 | edcPlanId | edcPlanId | hidden | - | - | - | ${edcResultVO.edcPlanId} | - | 화면 간 전달 값 · L11 |
| 37 | edcCrseId | edcCrseId | hidden | - | - | - | ${edcResultVO.edcCrseId} | - | 화면 간 전달 값 · L12 |
| 38 | resultSttusCdId | resultSttusCdId | hidden | - | - | - | ${edcResultVO.resultSttusCdId} | - | 화면 간 전달 값 · L13 |
| 39 | edcInstIdArr | edcInstIdArr | hidden | - | - | - | ${edcResultVO.edcInstIdArr} | - | 화면 간 전달 값 · L138 |
| 40 | edcUserIdArr | edcUserIdArr | hidden | - | - | - | ${edcResultVO.edcUserIdArr} | - | 화면 간 전달 값 · L201 |
| 41 | edcUserBgndeArr | edcUserBgndeArr | hidden | - | - | - | ${edcResultVO.edcUserBgndeArr} | - | 화면 간 전달 값 · L202 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 교육계획 선택 | 팝업(window.open) | /cped/plan/popup/list.do / fn_edcPlanPopup | 팝업 표시 → 선택 값 콜백 반영 | cped/result/EdcResultRegist.jsp:L40, cped/result/EdcResultRegist.jsp:L334 |
| 2 | 취소 | click | 교육계획 셋팅 | 스크립트 처리 | fn_setEdcPlan | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L41, cped/result/EdcResultRegist.jsp:L340 |
| 3 | 검색 | click | 교육과정 | 팝업(window.open) | /cped/crse/popup/list.do / fn_edcCrsePopup | 팝업 표시 → 선택 값 콜백 반영 | cped/result/EdcResultRegist.jsp:L49, cped/result/EdcResultRegist.jsp:L287 |
| 4 | 취소 | click | 교육과정 셋팅 | 스크립트 처리 | fn_setEdcCrse | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L50, cped/result/EdcResultRegist.jsp:L294 |
| 5 | 추가 | click | 교육강사 추가 | 팝업(window.open) | /cped/inst/popup/list.do / fn_addEdcinst | 팝업 표시 → 선택 값 콜백 반영 | cped/result/EdcResultRegist.jsp:L114, cped/result/EdcResultRegist.jsp:L364 |
| 6 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L143 |
| 7 | 목록 | click | 목록 조회 | form submit(POST) | /cped/result/list.do / goAction | 페이지 새로고침(목록 재조회) | cped/result/EdcResultRegist.jsp:L162 |
| 8 | 임시저장 | click | 저장 | 팝업(window.open) | /cped/inst/popup/list.do, /cped/plan/popup/list.do, /cped/result/insert.do, /cped/result/u | confirm 확인 후 팝업 표시 → 선택 값 콜백 반영 | cped/result/EdcResultRegist.jsp:L163, cped/result/EdcResultRegist.jsp:L472 |
| 9 | 확정 | click | 저장 | 팝업(window.open) | /cped/inst/popup/list.do, /cped/plan/popup/list.do, /cped/result/insert.do, /cped/result/u | confirm 확인 후 팝업 표시 → 선택 값 콜백 반영 | cped/result/EdcResultRegist.jsp:L164, cped/result/EdcResultRegist.jsp:L472 |
| 10 | 추가 | click | 추가 | 팝업(window.open) | goFindUserPopup | 팝업 표시 → 선택 값 콜백 반영 | cped/result/EdcResultRegist.jsp:L171 |
| 11 | 엑셀양식다운로드 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cped/result/target/temp/exceldown.do / goAction | 엑셀 파일 다운로드 | cped/result/EdcResultRegist.jsp:L172 |
| 12 | 엑셀업로드 | click | 엑셀업로드 | 스크립트 처리 | goUserExcelUp | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L173 |
| 13 | 전체삭제 | click | 전체삭제 | 스크립트 처리 | getRemoveAllRow | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L174 |
| 14 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L219 |
| 15 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L236 |
| 16 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L260 |
| 17 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L143 |
| 18 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L219 |
| 19 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L236 |
| 20 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cped/result/EdcResultRegist.jsp:L260 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty edcResultVO.edcResultId}"> | 데이터 존재 여부에 따른 표시 — empty edcResultVO.edcResultId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty edcResultVO.edcPlanId}"> | 데이터 존재 여부에 따른 표시 — !empty edcResultVO.edcPlanId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${!empty edcResultVO.edcCrseId}"> | 데이터 존재 여부에 따른 표시 — !empty edcResultVO.edcCrseId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:if> | <c:if test="${!empty edcResultVO.edcResultYy}"> | 데이터 존재 여부에 따른 표시 — !empty edcResultVO.edcResultYy | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L65 |
| JSTL <c:if> | <c:if test="${!empty r.deptNm}"> | 데이터 존재 여부에 따른 표시 — !empty r.deptNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L203 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L136 |
| JSTL <c:forEach> | <c:forEach items="${tlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L198 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="nowYy" value="${syear}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L64 |
| JSTL <c:set> | <c:set var="nowYy" value="${edcResultVO.edcResultYy}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L65 |
| <spring:message> | 다국어 메시지 키 68건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L25 |
| <form:form> | <form:form commandName="edcResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 7건 (edcResultId, edcPlanId, edcCrseId, resultSttusCdId, edcInstIdArr, edcUserIdA | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcTrgetTyCdId" queryKey="selectCodeList" paramVal="COM_028"> | 공통코드 COM_028 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_028" /> + /api/codes/COM_028 | L58 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L153 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="edcResultVO" staticJavascript="false" xhtml="true" cdata=" | Commons Validator 클라이언트 검증 스크립트 생성(edcResultVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L267 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L83 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L162 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> | L171 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L290 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L153 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L484 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L297 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L480 |

화면 스크립트 함수: `fn_edcCrsePopup()` L287 — 교육과정, `fn_setEdcCrse()` L294 — 교육과정 셋팅, `fn_changePlanAt()` L307 — 교육계획여부, `calDaycnt()` L322 — 교육일수 계산, `fn_edcPlanPopup()` L334 — 교육계획 선택, `fn_setEdcPlan()` L340 — 교육계획 셋팅, `fn_addEdcinst()` L364 — 교육강사 추가, `fn_setEdcinst()` L370 — 교육강사 셋팅, `fn_setUserExcelUpload()` L390 — 엑셀 업로드 셋팅, `fn_setUserInfo()` L397 — 사용자 정보 추가, `fn_checkValidateAtndnc()` L434, `fn_checkValidateCompl()` L447, `fn_checkValidateScore()` L462, `fn_save()` L472 — 저장

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcPlanPopupList (/cped/plan/popup/list.do) | 호출 | edcResultId, edcPlanId, edcCrseId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| EdcCrsePopupList (/cped/crse/popup/list.do) | 호출 | edcResultId, edcPlanId, edcCrseId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| EdcInstPopupList (/cped/inst/popup/list.do) | 호출 | edcResultId, edcPlanId, edcCrseId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| EdcResultList (/cped/result/list.do) | 이동 | edcResultId, edcPlanId, edcCrseId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cped/result/insert.do) | 호출 | edcResultId, edcPlanId, edcCrseId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| 수정 처리 (/cped/result/update.do) | 호출 | edcResultId, edcPlanId, edcCrseId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| goFindUserPopup | 호출 | 'M', 'fn_setUserInfo' | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| 엑셀 다운로드 (/cped/result/target/temp/exceldown.do) | 호출 | edcResultId, edcPlanId, edcCrseId | 파일 다운로드 | React: Blob 다운로드 |
| /file/fileUpload.do (/file/fileUpload.do) | 포함 | c:param | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_10-001 | FN | '목록' 목록에 강사명, 교육일수, 교육시간, 평점, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_10-002 | FN | 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획여부, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 제목, 교육강사). | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070107_10-003 | FN | '목록' 목록에 교육대상자, 참석여부, 수료여부, 교육점수, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070107_10-004 | FN | [검색] 기능을 제공해야 한다 — 교육계획 선택 (/cped/plan/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_10-005 | FN | [취소] 기능을 제공해야 한다 — 교육계획 셋팅. | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070107_10-006 | FN | [검색] 기능을 제공해야 한다 — 교육과정 (/cped/crse/popup/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070107_10-007 | FN | [취소] 기능을 제공해야 한다 — 교육과정 셋팅. | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070107_10-008 | FN | [추가] 기능을 제공해야 한다 — 교육강사 추가 (/cped/inst/popup/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_070107_10-009 | FN | [삭제] 기능을 제공해야 한다 — 삭제. | 유지 | 상 | ④-6 |
| REQ-FN-CPW_070107_10-010 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/result/list.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPW_070107_10-011 | FN | [임시저장] 기능을 제공해야 한다 — 저장 (/cped/inst/popup/list.do, /cped/plan/popup/list.do, /cped/result/insert.do, /cped/result/update.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPW_070107_10-012 | FN | [확정] 기능을 제공해야 한다 — 저장 (/cped/inst/popup/list.do, /cped/plan/popup/list.do, /cped/result/insert.do, /cped/result/update.do). | 유지 | 상 | ④-9 |
| REQ-FN-CPW_070107_10-013 | FN | [추가] 기능을 제공해야 한다 — 추가. | 유지 | 상 | ④-10 |
| REQ-FN-CPW_070107_10-014 | FN | [엑셀양식다운로드] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/target/temp/exceldown.do). | 유지 | 상 | ④-11 |
| REQ-FN-CPW_070107_10-015 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 유지 | 상 | ④-12 |
| REQ-FN-CPW_070107_10-016 | FN | [전체삭제] 기능을 제공해야 한다 — 전체삭제. | 유지 | 상 | ④-13 |
| REQ-UI-CPW_070107_10-017 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070107_10-018 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070107_10-019 | DT | 화면에서 사용하는 서버 요청 9건(/cped/result/regist.do, /cped/result/modify.do, /cped/crse/popup/list.do, /cped/inst/popup/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070107_10-020 | BR | 필수 항목(계획여부, 교육대상유형, 교육년도 / 차수, 교육기간, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_070107_10-021 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070107_10-022 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPW_070107_10-023 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.11 [CPW_070107_11] 년도별 교육현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070107_11 / 년도별 교육현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cped/result/EdcResultView.jsp (159 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | EdcResultController.view → /cped/result/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 년도별 교육현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 교육 대상자 | page-header 기준 영역 구분 | cped/result/EdcResultView.jsp |
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 데이터: ${ilist} | cped/result/EdcResultView.jsp:L64-L92 |
| 입력/표시 영역 — 표 #2 | 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 | 항목 13개 | cped/result/EdcResultView.jsp:L8-L103 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼) | 데이터: ${tlist} | cped/result/EdcResultView.jsp:L123-L151 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cped/result/EdcResultView.jsp:L98 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cped/result/EdcResultView.jsp:L107-L118 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 강사명 | instNm | 출력(그리드) | - | - | - | ${ilist[].instNm} | - | 목록 표 #1 L64 |
| 2 | 교육일수 | instDaycnt | 출력(그리드) | - | - | - | ${ilist[].instDaycnt} | - | 목록 표 #1 L64 |
| 3 | 교육시간 | instTime | 출력(그리드) | - | - | - | ${ilist[].instTime} | - | 목록 표 #1 L64 |
| 4 | 평점 | instScore | 출력(그리드) | - | - | - | ${ilist[].instScore} | - | 목록 표 #1 L64 |
| 5 | 비고 | resultInstRm | 출력(그리드) | - | - | - | ${ilist[].resultInstRm} | - | 목록 표 #1 L64 |
| 6 | 교육장소 | resultPlace | 표시(조회) | - | - | 최대 500 byte | ${edcResultVO.resultPlace} | - | 출력 · 표 #2 L8 |
| 7 | 교육명 | planSj | 표시(조회) | - | - | - | ${edcResultVO.planSj} | - | 출력 · 표 #2 L8 |
| 8 | 과정명 | crseNm | 표시(조회) | - | - | - | ${edcResultVO.crseNm} | - | 출력 · 표 #2 L8 |
| 9 | 교육대상유형 | edcTrgetTyCdNm | 표시(조회) | - | - | - | ${edcResultVO.edcTrgetTyCdNm} | - | 출력 · 표 #2 L8 |
| 10 | 교육년도 / 차수 | edcResultYy | 표시(조회) | - | - | - | ${edcResultVO.edcResultYy} | - | 출력 · 표 #2 L8 |
| 11 | 교육년도 / 차수 | resultOdr | 표시(조회) | - | - | - | ${edcResultVO.resultOdr} | - | 출력 · 표 #2 L8 |
| 12 | 교육기간 | resultBgnde | 표시(조회) | - | - | date | ${edcResultVO.resultBgnde} | - | 출력 · 표 #2 L8 |
| 13 | 교육기간 | resultEndde | 표시(조회) | - | - | date | ${edcResultVO.resultEndde} | - | 출력 · 표 #2 L8 |
| 14 | 교육일수 | resultDaycnt | 표시(조회) | - | - | - | ${edcResultVO.resultDaycnt} | - | 출력 · 표 #2 L8 |
| 15 | 교육시간 | resultTime | 표시(조회) | - | - | - | ${edcResultVO.resultTime} | - | 출력 · 표 #2 L8 |
| 16 | 제목 | resultSj | 표시(조회) | - | - | 최대 500 byte | ${edcResultVO.resultSj} | - | 출력 · 표 #2 L8 |
| 17 | 내용 | resultCn | 장문(textarea) | - | - | 최대 4000 byte | ${edcResultVO.resultCn} | - | 출력 · 표 #2 L8 |
| 18 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L8 |
| 19 | 교육대상자 | userNm | 출력(그리드) | - | - | - | ${tlist[].userNm} | - | 목록 표 #3 L123 |
| 20 | 참석여부 | atndncAt | 출력(그리드) | - | - | - | ${tlist[].atndncAt} | - | 목록 표 #3 L123 |
| 21 | 수료여부 | complAt | 출력(그리드) | - | - | - | ${tlist[].complAt} | - | 목록 표 #3 L123 |
| 22 | 교육점수 | edcScore | 출력(그리드) | - | - | - | ${tlist[].edcScore} | - | 목록 표 #3 L123 |
| 23 | 비고 | resultUserRm | 출력(그리드) | - | - | - | ${tlist[].resultUserRm} | - | 목록 표 #3 L123 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cped/result/search.do / goSrchList | 화면 내 처리 | cped/result/EdcResultView.jsp:L107 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cped/result/regist.do / goAction | 페이지 이동(새로고침) | cped/result/EdcResultView.jsp:L108 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cped/result/modify.do / goAction | 페이지 이동(새로고침) | cped/result/EdcResultView.jsp:L110 |
| 4 | 삭제 | click | 삭제 처리 | form submit(POST) | /cped/result/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cped/result/EdcResultView.jsp:L111 |
| 5 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cped/result/target/exceldown.do / goAction | 엑셀 파일 다운로드 | cped/result/EdcResultView.jsp:L118 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${edcResultVO.resultSttusCdId != 'COM_027_002'}"> | 업무 상태(코드)에 따른 표시 분기 — edcResultVO.resultSttusCdId != 'COM_027_002'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L109 |
| JSTL <c:if> | <c:if test="${!empty r.deptNm}"> | 데이터 존재 여부에 따른 표시 — !empty r.deptNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L143 |
| JSTL <c:choose>/<c:when> | <c:when test="${edcResultVO.edcPlanAt == 'Y'}"> | 조건부 표시 — edcResultVO.edcPlanAt == 'Y' | 삼항 연산자/switch 렌더링 | L19 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L82 |
| JSTL <c:forEach> | <c:forEach items="${tlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L141 |
| <spring:message> | 다국어 메시지 키 34건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="edcResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L98 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L108 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| EdcResultList (/cped/result/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| EdcResultRegist (/cped/result/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| EdcResultRegist (/cped/result/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cped/result/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 엑셀 다운로드 (/cped/result/target/exceldown.do) | 호출 | form 값 | 파일 다운로드 | React: Blob 다운로드 |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070107_11-001 | FN | '목록' 목록에 강사명, 교육일수, 교육시간, 평점, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070107_11-002 | FN | 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070107_11-003 | FN | '목록' 목록에 교육대상자, 참석여부, 수료여부, 교육점수, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070107_11-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/result/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070107_11-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/result/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070107_11-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cped/result/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070107_11-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cped/result/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070107_11-008 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/target/exceldown.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_070107_11-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070107_11-010 | DT | 화면에서 사용하는 서버 요청 6건(/cped/result/view.do, /cped/result/delete.do, /cped/result/modify.do, /cped/result/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070107_11-011 | BR | 업무 상태(코드)에 따른 표시 분기 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (edcResultVO.resultSttusCdId != 'COM_027_002'(완료)). | 유지 | 상 | ④-3, ⑤, 6.1 |
| REQ-SC-CPW_070107_11-012 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070107_11-013 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_070107_01 | /cped/sttusyear/exceldownJsp.do | POST | 화면 진입(GET/POST) | 검색 조건 form | 파일(xlsx) | EdcSttusYearController.exceldownJsp (GenericController) | 엑셀 다운로드 |
| 2 | CPW_070107_02 | /cped/sttusyear/list.do | POST | 화면 진입(GET/POST) | srchYy, srchEdcTy, srchTy, srchWrd | ModelAndView → EdcSttusYearList | EdcSttusYearController.list (GenericController) | 목록 조회 |
| 3 | CPW_070107_02 | /cped/sttusyear/search.do | POST | 화면 진입(GET/POST) | srchYy, srchEdcTy, srchTy, srchWrd | ModelAndView → EdcSttusYearList | EdcSttusYearController.search (GenericController) | 목록 조회 |
| 4 | CPW_070107_02 | /cped/plan/popup/view.do | POST | 팝업(window.open) | - | ModelAndView → EdcPlanPopupView | EdcPlanController.popubView | 상세 조회 |
| 5 | CPW_070107_02 | /cped/result/popup/view.do | POST | 팝업(window.open) | - | ModelAndView → EdcResultPopupView | EdcResultController | 상세 조회 |
| 6 | CPW_070107_02 | /cped/sttusyear/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcSttusYearController.exceldown (GenericController) | 엑셀 다운로드 |
| 7 | CPW_070107_02 | /cped/sttusyear/exceldownJsp.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcSttusYearController.exceldownJsp (GenericController) | 엑셀 다운로드 |
| 8 | CPW_070107_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 9 | CPW_070107_03 | /cped/plan/list.do | POST | 화면 진입(GET/POST) | srchEdcPlanYy, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → EdcPlanList | EdcPlanController.list (GenericController) | 목록 조회 |
| 10 | CPW_070107_03 | /cped/plan/search.do | POST | 화면 진입(GET/POST) | srchEdcPlanYy, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → EdcPlanList | EdcPlanController.search (GenericController) | 목록 조회 |
| 11 | CPW_070107_03 | /cped/plan/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcPlanController.exceldown (GenericController) | 엑셀 다운로드 |
| 12 | CPW_070107_03 | /cped/plan/regist.do | POST | form submit(POST) | srchEdcPlanYy, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → EdcPlanRegist | EdcPlanController.regist (GenericController) | 등록 화면 |
| 13 | CPW_070107_03 | /cped/plan/view.do | POST | form submit(POST) | srchEdcPlanYy, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → EdcPlanView | EdcPlanController.view (GenericController) | 상세 조회 |
| 14 | CPW_070107_03 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 15 | CPW_070107_04 | /cped/plan/popup/list.do | POST | 화면 진입(GET/POST) | srchEdcPlanYy, srchTy, srchWrd | ModelAndView → EdcPlanPopupList | EdcPlanController.popupList | 목록 조회 |
| 16 | CPW_070107_04 | /cped/plan/popup/search.do | POST | 화면 진입(GET/POST) | srchEdcPlanYy, srchTy, srchWrd | ModelAndView → EdcPlanPopupList | EdcPlanController.popupList | 목록 조회 |
| 17 | CPW_070107_04 | /cped/plan/ajaxView.do | POST | Ajax POST(동기, JSON) | params 객체 | JSON (VO/ResultVO) | EdcPlanController.ajaxView (GenericController) | 비동기 상세 조회 |
| 18 | CPW_070107_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 19 | CPW_070107_05 | /cped/plan/popup/view.do | POST | 화면 진입(GET/POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanPopupView | EdcPlanController.popubView | 상세 조회 |
| 20 | CPW_070107_05 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 21 | CPW_070107_06 | /cped/plan/regist.do | POST | 화면 진입(GET/POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanRegist | EdcPlanController.regist (GenericController) | 등록 화면 |
| 22 | CPW_070107_06 | /cped/plan/modify.do | POST | 화면 진입(GET/POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanRegist | EdcPlanController.modify (GenericController) | 수정 화면 |
| 23 | CPW_070107_06 | /cped/crse/popup/list.do | POST | 팝업(window.open) | - | ModelAndView → EdcCrsePopupList | EdcCrseController.popupList | 목록 조회 |
| 24 | CPW_070107_06 | /cped/plan/insert.do | POST | form submit(POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | redirect / ModelAndView | EdcPlanController.insert (GenericController) | 등록 처리 |
| 25 | CPW_070107_06 | /cped/plan/list.do | POST | form submit(POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanList | EdcPlanController.list (GenericController) | 목록 조회 |
| 26 | CPW_070107_06 | /cped/plan/update.do | POST | form submit(POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | redirect / ModelAndView | EdcPlanController.update (GenericController) | 수정 처리 |
| 27 | CPW_070107_06 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 업로드 |
| 28 | CPW_070107_07 | /cped/plan/view.do | POST | 화면 진입(GET/POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanView | EdcPlanController.view (GenericController) | 상세 조회 |
| 29 | CPW_070107_07 | /cped/plan/delete.do | POST | form submit(POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | redirect / ModelAndView | EdcPlanController.delete (GenericController) | 삭제 처리 |
| 30 | CPW_070107_07 | /cped/plan/modify.do | POST | form submit(POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanRegist | EdcPlanController.modify (GenericController) | 수정 화면 |
| 31 | CPW_070107_07 | /cped/plan/regist.do | POST | form submit(POST) | crseNm, edcPlanYy, planOdr, planBgnde, planEndde, planSj, planCn, 첨부파일 | ModelAndView → EdcPlanRegist | EdcPlanController.regist (GenericController) | 등록 화면 |
| 32 | CPW_070107_07 | /cped/plan/search.do | POST | 스크립트 처리 | - | ModelAndView → EdcPlanList | EdcPlanController.search (GenericController) | 목록 조회 |
| 33 | CPW_070107_07 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 34 | CPW_070107_08 | /cped/result/list.do | POST | 화면 진입(GET/POST) | srchEdcResultYy, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → EdcResultList | EdcResultController.list (GenericController) | 목록 조회 |
| 35 | CPW_070107_08 | /cped/result/search.do | POST | 화면 진입(GET/POST) | srchEdcResultYy, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → EdcResultList | EdcResultController.search (GenericController) | 목록 조회 |
| 36 | CPW_070107_08 | /cped/result/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcResultController.exceldown (GenericController) | 엑셀 다운로드 |
| 37 | CPW_070107_08 | /cped/result/regist.do | POST | form submit(POST) | srchEdcResultYy, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → EdcResultRegist | EdcResultController.regist (GenericController) | 등록 화면 |
| 38 | CPW_070107_08 | /cped/result/view.do | POST | form submit(POST) | srchEdcResultYy, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → EdcResultView | EdcResultController.view (GenericController) | 상세 조회 |
| 39 | CPW_070107_08 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 40 | CPW_070107_09 | /cped/result/popup/view.do | POST | 화면 진입(GET/POST) | resultPlace, planSj, crseNm, edcTrgetTyCdNm, edcResultYy, resultOdr, resultBgnde, resultEndde 외 5 | ModelAndView → EdcResultPopupView | EdcResultController | 상세 조회 |
| 41 | CPW_070107_09 | /cped/result/target/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcResultController.targetEexceldown | 엑셀 다운로드 |
| 42 | CPW_070107_09 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 43 | CPW_070107_10 | /cped/result/regist.do | POST | 화면 진입(GET/POST) | edcPlanAt, resultPlace, planSj, crseNm, edcTrgetTyCdId, edcResultYy, resultOdr, resultBgnde 외 14 | ModelAndView → EdcResultRegist | EdcResultController.regist (GenericController) | 등록 화면 |
| 44 | CPW_070107_10 | /cped/result/modify.do | POST | 화면 진입(GET/POST) | edcPlanAt, resultPlace, planSj, crseNm, edcTrgetTyCdId, edcResultYy, resultOdr, resultBgnde 외 14 | ModelAndView → EdcResultRegist | EdcResultController.modify (GenericController) | 수정 화면 |
| 45 | CPW_070107_10 | /cped/crse/popup/list.do | POST | 팝업(window.open) | - | ModelAndView → EdcCrsePopupList | EdcCrseController.popupList | 목록 조회 |
| 46 | CPW_070107_10 | /cped/inst/popup/list.do | POST | 팝업(window.open) | - | ModelAndView → EdcInstPopupList | EdcInstController.popupList | 목록 조회 |
| 47 | CPW_070107_10 | /cped/plan/popup/list.do | POST | 팝업(window.open) | - | ModelAndView → EdcPlanPopupList | EdcPlanController.popupList | 목록 조회 |
| 48 | CPW_070107_10 | /cped/result/insert.do | POST | 팝업(window.open) | - | redirect / ModelAndView | EdcResultController.insert (GenericController) | 등록 처리 |
| 49 | CPW_070107_10 | /cped/result/list.do | POST | form submit(POST) | edcPlanAt, resultPlace, planSj, crseNm, edcTrgetTyCdId, edcResultYy, resultOdr, resultBgnde 외 14 | ModelAndView → EdcResultList | EdcResultController.list (GenericController) | 목록 조회 |
| 50 | CPW_070107_10 | /cped/result/target/temp/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcResultController.targetTempEexceldown | 엑셀 다운로드 |
| 51 | CPW_070107_10 | /cped/result/update.do | POST | 팝업(window.open) | - | redirect / ModelAndView | EdcResultController.update (GenericController) | 수정 처리 |
| 52 | CPW_070107_10 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 업로드 |
| 53 | CPW_070107_11 | /cped/result/view.do | POST | 화면 진입(GET/POST) | resultPlace, planSj, crseNm, edcTrgetTyCdNm, edcResultYy, resultOdr, resultBgnde, resultEndde 외 5 | ModelAndView → EdcResultView | EdcResultController.view (GenericController) | 상세 조회 |
| 54 | CPW_070107_11 | /cped/result/delete.do | POST | form submit(POST) | resultPlace, planSj, crseNm, edcTrgetTyCdNm, edcResultYy, resultOdr, resultBgnde, resultEndde 외 5 | redirect / ModelAndView | EdcResultController.delete (GenericController) | 삭제 처리 |
| 55 | CPW_070107_11 | /cped/result/modify.do | POST | form submit(POST) | resultPlace, planSj, crseNm, edcTrgetTyCdNm, edcResultYy, resultOdr, resultBgnde, resultEndde 외 5 | ModelAndView → EdcResultRegist | EdcResultController.modify (GenericController) | 수정 화면 |
| 56 | CPW_070107_11 | /cped/result/regist.do | POST | form submit(POST) | resultPlace, planSj, crseNm, edcTrgetTyCdNm, edcResultYy, resultOdr, resultBgnde, resultEndde 외 5 | ModelAndView → EdcResultRegist | EdcResultController.regist (GenericController) | 등록 화면 |
| 57 | CPW_070107_11 | /cped/result/search.do | POST | 스크립트 처리 | - | ModelAndView → EdcResultList | EdcResultController.search (GenericController) | 목록 조회 |
| 58 | CPW_070107_11 | /cped/result/target/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | EdcResultController.targetEexceldown | 엑셀 다운로드 |
| 59 | CPW_070107_11 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_070107_01 | backColor, list, w, wlist | /api/cped/sttusyear | GET | - | 화면 표시 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_02 | classNm, list, w, wlist | /api/cped/sttusyear | GET | ?srchYy&srchEdcTy&srchTy&srchWrd&pageNo&pageSize&sort | { items: [edcSj, edcTy, 월, ], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070107_02 | /cped/plan/popup/view.do | /api/cped/plan/popup/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_02 | /cped/result/popup/view.do | /api/cped/result/popup/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_02 | /cped/sttusyear/exceldown.do | /api/cped/sttusyear/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_02 | /cped/sttusyear/exceldownJsp.do | /api/cped/sttusyear/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_03 | edcPlanVO, list | /api/cped/plan | GET | ?srchEdcPlanYy&srchPlanSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [edcPlanYy, crseNm, planOdr, planSj, planBgnde, planSttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070107_03 | /cped/plan/exceldown.do | /api/cped/plan/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_04 | list | /api/cped/plan/popup | GET | ?srchEdcPlanYy&srchTy&srchWrd&pageNo&pageSize&sort | { items: [edcPlanYy, crseNm, planOdr, planSj, planBgnde, reportAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070107_04 | /cped/plan/ajaxView.do | /api/cped/plan/view | GET | params 객체 | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_05 | edcPlanVO | /api/cped/plan/popup/{edcResultId} | GET | path: edcResultId | { edcPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_06 | edcPlanVO, nowYy, registFlag, syear | /api/cped/plan/{edcResultId} | GET | path: edcResultId | { edcPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_06 | /cped/crse/popup/list.do | /api/cped/crse/popup | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070107_06 | /cped/plan/insert.do | /api/cped/plan | POST | EdcPlanRegistReq(JSON) | { edcResultId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_06 | /cped/plan/update.do | /api/cped/plan/{edcResultId} | PUT | EdcPlanRegistReq(JSON) | { edcResultId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_07 | edcPlanVO | /api/cped/plan/{edcResultId} | GET | path: edcResultId | { edcPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_07 | /cped/plan/delete.do | /api/cped/plan/{edcResultId} | DELETE | path: edcResultId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_07 | /cped/plan/search.do | /api/cped/plan/search | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_08 | edcResultVO, list | /api/cped/result | GET | ?srchEdcResultYy&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [edcResultYy, crseNm, resultOdr, resultSj, resultBgnde, userCnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070107_08 | /cped/result/exceldown.do | /api/cped/result/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_09 | edcResultVO, ilist, tlist | /api/cped/result/popup | GET | ?pageNo&pageSize&sort | { items: [instNm, instDaycnt, instTime, instScore, resultInstRm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070107_09 | /cped/result/target/exceldown.do | /api/cped/result/popup/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | edcResultVO, ilist, nowYy, registFlag, syear, tlist | /api/cped/result/{edcResultId} | GET | path: edcResultId | { edcResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | /cped/crse/popup/list.do | /api/cped/crse/popup | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | /cped/inst/popup/list.do | /api/cped/inst/popup | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | /cped/plan/popup/list.do | /api/cped/plan/popup | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | /cped/result/insert.do | /api/cped/result | POST | EdcResultRegistReq(JSON) | { edcResultId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | /cped/result/target/temp/exceldown.do | /api/cped/result/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_10 | /cped/result/update.do | /api/cped/result/{edcResultId} | PUT | EdcResultRegistReq(JSON) | { edcResultId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_11 | edcResultVO, ilist, tlist | /api/cped/result/{edcResultId} | GET | path: edcResultId | { edcResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_11 | /cped/result/delete.do | /api/cped/result/{edcResultId} | DELETE | path: edcResultId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_11 | /cped/result/search.do | /api/cped/result/search | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070107_11 | /cped/result/target/exceldown.do | /api/cped/result/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_026 | 교육계획 상태 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_026 | TanStack Query, 세션 동안 유지(제안) |
| COM_027 | 교육결과 상태 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_027 | TanStack Query, 세션 동안 유지(제안) |
| COM_028 |  | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_028 | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_070107_02 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_070107_03 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_070107_05 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070107_06 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070107_07 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070107_08 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_070107_09 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070107_09 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_070107_10 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070107_10 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_070107_11 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070107_11 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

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

해당 없음 — 대상 JSP 11본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPW_070107_01 | CPW_070107_02 | CPW_070107_03 | CPW_070107_04 | CPW_070107_05 | CPW_070107_06 | CPW_070107_07 | CPW_070107_08 | CPW_070107_09 | CPW_070107_10 | CPW_070107_11 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TB_CPED_PLAN | 교육계획 | R | R | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | R | R | R | R |  |
| TB_CPED_PLAN_GWDOC | 교육계획-근거(GW문서) |  |  | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |  |  |  |  |
| TB_CPED_RESULT | 교육결과 | R | R | R | R | R | R | R | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPED_RESULT_GWDOC | 교육결과_근거-근거(GW문서) |  |  |  |  |  |  |  | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPED_RESULT_INST | 교육결과 강사 |  |  |  |  |  |  |  | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPED_RESULT_TARGET | 교육결과 대상자 |  |  |  |  |  |  |  | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_COCM_GWDOC | 그룹웨어 문서 |  |  | R | R | R | R | R | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 |  |  | R | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 |  |  | R | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 |  |  |  |  |  |  |  | R | R | R | R |  |
| TB_CPED_CRSE | 교육과정 |  |  | R | R | R | R | R | R | R | R | R |  |
| TB_CPED_INST | 교육강사 |  |  |  |  |  |  |  | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_070107_01 | EdcSttusYearController | EdcSttusYearServiceImpl | EdcSttusYearMapper | cped/sttusyear/EdcSttusYearMapper.xml |
| CPW_070107_02 | EdcSttusYearController | EdcSttusYearServiceImpl | EdcSttusYearMapper | cped/sttusyear/EdcSttusYearMapper.xml |
| CPW_070107_03 | EdcPlanController | EdcPlanServiceImpl | EdcPlanMapper | cped/plan/EdcPlanMapper.xml |
| CPW_070107_04 | EdcPlanController | EdcPlanServiceImpl | EdcPlanMapper | cped/plan/EdcPlanMapper.xml |
| CPW_070107_05 | EdcPlanController | EdcPlanServiceImpl | EdcPlanMapper | cped/plan/EdcPlanMapper.xml |
| CPW_070107_06 | EdcPlanController | EdcPlanServiceImpl | EdcPlanMapper | cped/plan/EdcPlanMapper.xml |
| CPW_070107_07 | EdcPlanController | EdcPlanServiceImpl | EdcPlanMapper | cped/plan/EdcPlanMapper.xml |
| CPW_070107_08 | EdcResultController | EdcResultServiceImpl | EdcResultMapper | cped/result/EdcResultMapper.xml |
| CPW_070107_09 | EdcResultController | EdcResultServiceImpl | EdcResultMapper | cped/result/EdcResultMapper.xml |
| CPW_070107_10 | EdcResultController | EdcResultServiceImpl | EdcResultMapper | cped/result/EdcResultMapper.xml |
| CPW_070107_11 | EdcResultController | EdcResultServiceImpl | EdcResultMapper | cped/result/EdcResultMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cped/sttusyear | - | EdcSttusYearController.exceldownJsp → EdcSttusYearServiceImpl → EdcSttusYearMapper | 화면 표시 데이터 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/sttusyear | ?srchYy&srchEdcTy&srchTy&srchWrd&pageNo&pageSize&sort | EdcSttusYearController.list → EdcSttusYearServiceImpl → EdcSttusYearMapper | { items: [edcSj, edcTy, 월, ], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/popup/view | - | EdcPlanController.popubView → EdcPlanServiceImpl → EdcPlanMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/popup/view | - | EdcResultController.? → EdcResultServiceImpl → EdcResultMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/sttusyear/excel | 검색 조건 쿼리 | EdcSttusYearController.exceldownJsp → EdcSttusYearServiceImpl → EdcSttusYearMapper | Blob(xlsx) | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan | ?srchEdcPlanYy&srchPlanSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | EdcPlanController.list → EdcPlanServiceImpl → EdcPlanMapper | { items: [edcPlanYy, crseNm, planOdr, planSj, planBgnde, planSttusCdNm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/excel | 검색 조건 쿼리 | EdcPlanController.exceldown → EdcPlanServiceImpl → EdcPlanMapper | Blob(xlsx) | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/popup | ?srchEdcPlanYy&srchTy&srchWrd&pageNo&pageSize&sort | EdcPlanController.popupList → EdcPlanServiceImpl → EdcPlanMapper | { items: [edcPlanYy, crseNm, planOdr, planSj, planBgnde, reportAt], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/view | params 객체 | EdcPlanController.ajaxView → EdcPlanServiceImpl → EdcPlanMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/popup/{edcResultId} | path: edcResultId | EdcPlanController.popubView → EdcPlanServiceImpl → EdcPlanMapper | { edcPlanVO } 상세 필드 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/{edcResultId} | path: edcResultId | EdcPlanController.delete → EdcPlanServiceImpl → EdcPlanMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/crse/popup | 검색 조건 쿼리 | EdcCrseController.popupList → EdcCrseServiceImpl → EdcCrseMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan | EdcPlanRegistReq(JSON) | EdcPlanController.insert → EdcPlanServiceImpl → EdcPlanMapper | { edcResultId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/{edcResultId} | EdcPlanRegistReq(JSON) | EdcPlanController.update → EdcPlanServiceImpl → EdcPlanMapper | { edcResultId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/search | - | EdcPlanController.search → EdcPlanServiceImpl → EdcPlanMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result | ?srchEdcResultYy&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | EdcResultController.list → EdcResultServiceImpl → EdcResultMapper | { items: [edcResultYy, crseNm, resultOdr, resultSj, resultBgnde, userCnt], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/excel | 검색 조건 쿼리 | EdcResultController.targetEexceldown → EdcResultServiceImpl → EdcResultMapper | Blob(xlsx) | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/popup | ?pageNo&pageSize&sort | EdcResultController.popubView → EdcResultServiceImpl → EdcResultMapper | { items: [instNm, instDaycnt, instTime, instScore, resultInstRm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/popup/excel | 검색 조건 쿼리 | EdcResultController.targetEexceldown → EdcResultServiceImpl → EdcResultMapper | Blob(xlsx) | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/{edcResultId} | path: edcResultId | EdcResultController.delete → EdcResultServiceImpl → EdcResultMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/inst/popup | 검색 조건 쿼리 | EdcInstController.popupList → EdcInstServiceImpl → EdcInstMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/plan/popup | 검색 조건 쿼리 | EdcPlanController.popupList → EdcPlanServiceImpl → EdcPlanMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result | EdcResultRegistReq(JSON) | EdcResultController.insert → EdcResultServiceImpl → EdcResultMapper | { edcResultId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/{edcResultId} | EdcResultRegistReq(JSON) | EdcResultController.update → EdcResultServiceImpl → EdcResultMapper | { edcResultId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cped/result/search | - | EdcResultController.search → EdcResultServiceImpl → EdcResultMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_070107_07 | 업무 상태(코드)에 따른 표시 분기: edcPlanVO.planSttusCdId != 'COM_026_002'(완료) 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cped/plan/EdcPlanView.jsp:L59 |
| BR-002 | CPW_070107_11 | 업무 상태(코드)에 따른 표시 분기: edcResultVO.resultSttusCdId != 'COM_027_002'(완료) 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cped/result/EdcResultView.jsp:L110 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 교육년도 / 차수(edcPlanYy,planOdr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/plan/EdcPlanRegist.jsp:L15 |
| 교육기간(planBgnde,planEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/plan/EdcPlanRegist.jsp:L15 |
| 교육명(planSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/plan/EdcPlanRegist.jsp:L15 |
| 계획여부(edcPlanAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/result/EdcResultRegist.jsp:L16 |
| 교육대상유형(edcTrgetTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/result/EdcResultRegist.jsp:L16 |
| 교육년도 / 차수(edcResultYy,resultOdr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/result/EdcResultRegist.jsp:L16 |
| 교육기간(resultBgnde,resultEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/result/EdcResultRegist.jsp:L16 |
| 제목(resultSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/result/EdcResultRegist.jsp:L16 |
| 교육강사(목록(표)) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cped/result/EdcResultRegist.jsp:L16 |
| edcInstIdArr.length == 0 | 스크립트 검증 | 교육강사를 선택하세요. | JS | Zod refine / 서버 검증 | cped/result/EdcResultRegist.jsp:L501 |
| edcUserIdArr.length == 0 | 스크립트 검증 | 교육대상자를 선택하세요. | JS | Zod refine / 서버 검증 | cped/result/EdcResultRegist.jsp:L549 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | n은(는) 필수 입력값입니다. | alert() → Toast | cped/sttusyear/EdcSttusYearList.jsp:L126 |
| MSG-002 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cped/plan/EdcPlanRegist.jsp:L124 |
| MSG-003 | 알림 | 교육강사를 선택하세요. | alert() → Toast | cped/result/EdcResultRegist.jsp:L502 |
| MSG-004 | 알림 | 교육대상자를 선택하세요. | alert() → Toast | cped/result/EdcResultRegist.jsp:L550 |
| MSG-005 | 서버 | 월 (common.month) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 등록자 (common.rgsUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 교육기간 (edc.edcPd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 교육년도 (edc.edcYy) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 년도별 교육현황 (edc.edcsttusYear) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 차수 (edc.odr) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 상태 (edc.sttusCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 과정명 (edccrse.crseNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 교육계획 (edcplan.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 교육명 (edcplan.planSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 참석자 (edcresult.atndncCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 수료자 (edcresult.complCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 교육결과 (edcresult.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 제목 (edcresult.resultSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 교육대상자 (edcresult.target) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 교육 대상자 (edcresult.targetInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 사용자 업로드 템플릿 (edcresult.targetTempInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 참석여부 (edcresult.userAtndncAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 대상자 (edcresult.userCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 수료여부 (edcresult.userComplAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 비고 (edcresult.userRm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 교육점수 (edcresult.userScore) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 사번 (user.userCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 이름 (user.userNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 년도별 교육현황 목록 (/cped/sttusyear/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070107_01 |
| 년도별 교육현황 검색 (/cped/sttusyear/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070107_02 |
| 년도별 교육현황 엑셀다운 (/cped/sttusyear/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_070107_03 |
| 교육계획 팝업 상세조회 (/cped/plan/popup/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070103_13 |
| 교육결과관리 팝업 상세조회 (/cped/result/popup/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070104_11 |
| [수정] 버튼 (CPW_070107_07) | X | 조건부 | 조건부 | JSP <c:if> edcPlanVO.planSttusCdId != 'COM_026_002'(완료) | cped/plan/EdcPlanView.jsp:L59 |
| [수정] 버튼 (CPW_070107_11) | X | 조건부 | 조건부 | JSP <c:if> edcResultVO.resultSttusCdId != 'COM_027_002'(완료) | cped/result/EdcResultView.jsp:L110 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 124곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: edcCrseId, edcInstIdArr, edcPlanId, edcResultId, edcUserBgndeArr, edcUserIdArr, planSttusCdId, resultSttusCdId, srchSttusCdId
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
| CPW_070107_01 | /cped/sttusyear/exceldownJsp.do | 다운로드 API(라우트 없음) | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_02 | /cped/sttusyear/list.do, /cped/sttusyear/search.do | /cped/sttusyear | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_03 | /cped/plan/list.do, /cped/plan/search.do | /cped/plan | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_04 | /cped/plan/popup/list.do, /cped/plan/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_070107_05 | /cped/plan/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_070107_06 | /cped/plan/regist.do, /cped/plan/modify.do | /cped/plan/new , /cped/plan/:edcResultId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_07 | /cped/plan/view.do | /cped/plan/:edcResultId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_08 | /cped/result/list.do, /cped/result/search.do | /cped/result | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_09 | /cped/result/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_070107_10 | /cped/result/regist.do, /cped/result/modify.do | /cped/result/new , /cped/result/:edcResultId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070107_11 | /cped/result/view.do | /cped/result/:edcResultId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_070107_01, CPW_070107_02, CPW_070107_03, CPW_070107_04, CPW_070107_08, CPW_070107_09, CPW_070107_10, CPW_070107_11 |  |
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_070107_02, CPW_070107_03, CPW_070107_04, CPW_070107_08 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_070107_02, CPW_070107_03, CPW_070107_04, CPW_070107_08 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_070107_02, CPW_070107_03, CPW_070107_04, CPW_070107_06, CPW_070107_07, CPW_070107_08, CPW_070107_10, CPW_070107_11 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CPW_070107_03, CPW_070107_08, CPW_070107_10 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_070107_05, CPW_070107_07, CPW_070107_09, CPW_070107_11 |  |
| 공통 | <ConfirmModal /> | confirm() | CPW_070107_06, CPW_070107_10 |  |
| 공통 | <DatePicker /> | Zebra Datepicker | CPW_070107_06, CPW_070107_10 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_070107_06, CPW_070107_10 |  |
| 공통 | <UserFindModal /> | goFindUserPopup (FindUserPopup.jsp) | CPW_070107_10 |  |
| 업무 | <EdcSttusYearExcel /> | cped/sttusyear/EdcSttusYearExcel.jsp | CPW_070107_01 | 리포트(엑셀) |
| 업무 | <EdcSttusYearList /> | cped/sttusyear/EdcSttusYearList.jsp | CPW_070107_02 | 목록 |
| 업무 | <EdcPlanList /> | cped/plan/EdcPlanList.jsp | CPW_070107_03 | 목록 |
| 업무 | <EdcPlanPopupList /> | cped/plan/EdcPlanPopupList.jsp | CPW_070107_04 | 팝업 |
| 업무 | <EdcPlanPopupView /> | cped/plan/EdcPlanPopupView.jsp | CPW_070107_05 | 팝업 |
| 업무 | <EdcPlanRegist /> | cped/plan/EdcPlanRegist.jsp | CPW_070107_06 | 등록·수정 |
| 업무 | <EdcPlanView /> | cped/plan/EdcPlanView.jsp | CPW_070107_07 | 상세 |
| 업무 | <EdcResultList /> | cped/result/EdcResultList.jsp | CPW_070107_08 | 목록 |
| 업무 | <EdcResultPopupView /> | cped/result/EdcResultPopupView.jsp | CPW_070107_09 | 팝업 |
| 업무 | <EdcResultRegist /> | cped/result/EdcResultRegist.jsp | CPW_070107_10 | 등록·수정 |
| 업무 | <EdcResultView /> | cped/result/EdcResultView.jsp | CPW_070107_11 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_070107_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-002 | CPW_070107_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-003 | CPW_070107_02 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-004 | CPW_070107_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-005 | CPW_070107_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-006 | CPW_070107_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-007 | CPW_070107_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-008 | CPW_070107_04 | 동기 Ajax(async:false)로 처리 중 화면 멈춤 | 비동기 호출 + 로딩 표시 + 버튼 중복 클릭 방지 | 응답성·안정성 개선 | 상 |
| UX-009 | CPW_070107_04 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-010 | CPW_070107_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-011 | CPW_070107_05 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-012 | CPW_070107_06 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-013 | CPW_070107_06 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-014 | CPW_070107_06 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-015 | CPW_070107_07 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-016 | CPW_070107_08 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-017 | CPW_070107_08 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-018 | CPW_070107_09 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-019 | CPW_070107_09 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-020 | CPW_070107_10 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-021 | CPW_070107_10 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-022 | CPW_070107_10 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-023 | CPW_070107_10 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-024 | CPW_070107_11 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-025 | CPW_070107_11 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_070107_01, CPW_070107_02, CPW_070107_03, CPW_070107_04, CPW_070107_05, CPW_070107_06, CPW_070107_07, CPW_070107_08, CPW_070107_09, CPW_070107_10, CPW_070107_11 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_070107_01 | REQ-FN-CPW_070107_01-001 — '목록' 목록에 년도별 교육현황, 제목, 월 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_02 | REQ-FN-CPW_070107_02-001 — 검색 조건(교육년도, 구분, 검색구분, 검색어)으로 년도별 교육현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_02 | REQ-FN-CPW_070107_02-002 — '검색 결과 총 n 건 교육계획 교육결과' 목록에 제목, 월, 월 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_02 | REQ-FN-CPW_070107_02-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/sttusyear/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_02 | REQ-FN-CPW_070107_02-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/sttusyear/exceldown.do, /cped/sttusyear/exceldownJsp.d | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_02 | REQ-SC-CPW_070107_02-007 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_02 | REQ-FN-CPW_070107_02-008 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-001 — 검색 조건(교육년도, 상태, 검색구분, 검색어)으로 년도별 교육현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-002 — '검색 결과 총 n 건' 목록에 교육년도, 과정명, 차수, 교육명, 교육기간, 상태, 등록자 컬럼을 표시해야 한다 (정렬: 교육년도, 과정명, 차수, 교육명, 교 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/plan/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-SC-CPW_070107_03-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_03 | REQ-FN-CPW_070107_03-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_04 | REQ-FN-CPW_070107_04-001 — 검색 조건(교육년도, 검색구분, 검색어)으로 년도별 교육현황 팝업 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_04 | REQ-FN-CPW_070107_04-002 — '검색 결과 총 n 건' 목록에 교육년도, 과정명, 차수, 교육명, 교육기간, 결과보고여부 컬럼을 표시해야 한다 (정렬: 교육년도, 과정명, 차수, 교육명, 교육 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_04 | REQ-FN-CPW_070107_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_04 | REQ-FN-CPW_070107_04-004 — 목록 행 선택 시 '비동기 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_04 | REQ-SC-CPW_070107_04-009 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_05 | REQ-FN-CPW_070107_05-001 — 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-001 — 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 과정명, 교육년도 / 차수, 교육기간, 교육명). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-002 — [검색] 기능을 제공해야 한다 — 교육과정 (/cped/crse/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-003 — [취소] 기능을 제공해야 한다 — 교육과정 셋팅. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-005 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cped/plan/insert.do, /cped/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-006 — [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cped/plan/insert.do, /cped/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-BR-CPW_070107_06-010 — 필수 항목(교육년도 / 차수, 교육기간, 교육명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-SC-CPW_070107_06-011 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_06 | REQ-FN-CPW_070107_06-012 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-FN-CPW_070107_07-001 — 과정명, 교육년도 / 차수, 교육기간, 교육명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-FN-CPW_070107_07-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-FN-CPW_070107_07-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-FN-CPW_070107_07-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cped/plan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-FN-CPW_070107_07-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cped/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-BR-CPW_070107_07-008 — 업무 상태(코드)에 따른 표시 분기 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (edcPlanVO.planSttusCdId != 'C | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_07 | REQ-SC-CPW_070107_07-009 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-001 — 검색 조건(교육년도, 상태, 검색구분, 검색어)으로 년도별 교육현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-002 — '검색 결과 총 n 건' 목록에 교육년도, 과정명, 차수, 제목, 교육기간, 대상자, 참석자, 수료자, 상태, 등록자 컬럼을 표시해야 한다 (정렬: 교육년도, 과 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cped/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/result/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-SC-CPW_070107_08-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_08 | REQ-FN-CPW_070107_08-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_09 | REQ-FN-CPW_070107_09-001 — '목록' 목록에 강사명, 교육일수, 교육시간, 평점, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_09 | REQ-FN-CPW_070107_09-002 — 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 항목을 입력·수정해야 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_09 | REQ-FN-CPW_070107_09-003 — '목록' 목록에 교육대상자, 참석여부, 수료여부, 교육점수, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_09 | REQ-FN-CPW_070107_09-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/target/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_09 | REQ-FN-CPW_070107_09-007 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-001 — '목록' 목록에 강사명, 교육일수, 교육시간, 평점, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-002 — 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 항목을 입력·수정해야 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-003 — '목록' 목록에 교육대상자, 참석여부, 수료여부, 교육점수, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-004 — [검색] 기능을 제공해야 한다 — 교육계획 선택 (/cped/plan/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-005 — [취소] 기능을 제공해야 한다 — 교육계획 셋팅. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-006 — [검색] 기능을 제공해야 한다 — 교육과정 (/cped/crse/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-007 — [취소] 기능을 제공해야 한다 — 교육과정 셋팅. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-008 — [추가] 기능을 제공해야 한다 — 교육강사 추가 (/cped/inst/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-009 — [삭제] 기능을 제공해야 한다 — 삭제. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-010 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/result/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-011 — [임시저장] 기능을 제공해야 한다 — 저장 (/cped/inst/popup/list.do, /cped/plan/popup/list.do, /cped/result/ | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-012 — [확정] 기능을 제공해야 한다 — 저장 (/cped/inst/popup/list.do, /cped/plan/popup/list.do, /cped/result/in | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-013 — [추가] 기능을 제공해야 한다 — 추가. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-014 — [엑셀양식다운로드] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/target/temp/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-015 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-016 — [전체삭제] 기능을 제공해야 한다 — 전체삭제. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-BR-CPW_070107_10-020 — 필수 항목(계획여부, 교육대상유형, 교육년도 / 차수, 교육기간, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-SC-CPW_070107_10-021 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-022 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_10 | REQ-FN-CPW_070107_10-023 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-001 — '목록' 목록에 강사명, 교육일수, 교육시간, 평점, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-002 — 계획여부, 교육장소, 교육명, 과정명, 교육대상유형, 교육년도 / 차수, 교육기간, 교육일수, 교육시간, 제목, 내용, 교육강사, 파일첨부 항목을 입력·수정해야 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-003 — '목록' 목록에 교육대상자, 참석여부, 수료여부, 교육점수, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cped/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cped/result/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cped/result/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cped/result/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-008 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cped/result/target/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-BR-CPW_070107_11-011 — 업무 상태(코드)에 따른 표시 분기 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (edcResultVO.resultSttusCdId ! | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-SC-CPW_070107_11-012 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070107_11 | REQ-FN-CPW_070107_11-013 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

