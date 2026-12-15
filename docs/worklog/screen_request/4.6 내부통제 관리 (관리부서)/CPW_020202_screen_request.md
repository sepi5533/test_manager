# JSP → React 전환 요구사항 정의서 — CPW_020202 이행조치 계획관리

> 근거: `blueit/docs/screen_analize.pdf` 4.6 내부통제 관리(관리부서) No.46 · 메뉴 ID CPW_020202 · 진입 URL `/cprt/reportmng/list.do`  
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
| 포함 범위 | CPW_020202 메뉴(내부통제 관리 > 이행과제관리 > 이행조치 계획관리) 화면 JSP 6본: CprtReportMngList, CprtReportMngView, CprtReportPopupView, CprtRceptList, CprtRceptRegist, CprtRceptView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 감독기관대응 문서구분 | 공통코드 CPW_002 — 대외, 대내 |
| 감독기관대응 발송기관 | 공통코드 CPW_004 — 금융감독원, 금융위원회, 생명보험협회, 상장사협의회, 보험개발원, 예금보험공사, 한국거래소, 기타 |
| 감독기관대응 요청유형 | 공통코드 CPW_006 — 법규개정, 자료요청, 가이드라인/모범규준, 지적사항, 유의(권고)사항, 보도자료, 결과통보, 자료제출, 행정자료, 기타 |
| 감독기관대응 이행단계 | 공통코드 CPW_007 — 계획보고, 결과보고, 완료 |
| 제출상태 | 공통코드 COM_012 — 미제출, 승인요청, 승인반려, 완료 |
| 감독기관대응 이행부서 추가타입 | 공통코드 CPW_008 — 접수, 계획, 결과 |
| 업무상태[7단계] | 공통코드 COM_023 — 작성, 회수, 진행, 반려, 승인요청, 승인반려, 완료 |
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |
| 감독기관대응 접수유형 | 공통코드 CPW_003 — 전자문서, 개인메일, 우편, FAX, 기타 |
| 감독기관대응 보고유형 | 공통코드 CPW_005 — 계획보고요청, 즉시보고요청, 안내 |
| 감독기관대응 대응유형 | 공통코드 CPW_001 — 김독기관 대응, 기타 대응, 기타 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_020202_01 | 이행조치 계획관리 목록 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | /WEB-INF/jsp/cprt/report/CprtReportMngList.jsp | /cprt/reportmng/list.do, /cprt/reportmng/search.do | CprtReportMngController.list(), CprtReportMngController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_020202_02 | 이행조치 계획관리 상세 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | /WEB-INF/jsp/cprt/report/CprtReportMngView.jsp | /cprt/reportmng/view.do | CprtReportMngController.view() | 상세 | N | 유지 | 상 | 상 | 엑셀 다운로드; 첨부파일 |
| CPW_020202_03 | 이행조치 계획관리 팝업 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | /WEB-INF/jsp/cprt/report/CprtReportPopupView.jsp | /cprt/reportmng/popupView.do | CprtReportMngController.popupView() | 팝업 | N | 개선(모달) | 상 | 중 | 첨부파일; 전자결재 |
| CPW_020202_04 | 이행조치 계획관리 목록 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | /WEB-INF/jsp/cprt/rcept/CprtRceptList.jsp | /cprt/rcept/list.do, /cprt/rcept/search.do | CprtRceptController.list(), CprtRceptController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_020202_05 | 이행조치 계획관리 등록/수정 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | /WEB-INF/jsp/cprt/rcept/CprtRceptRegist.jsp | /cprt/rcept/regist.do, /cprt/rcept/modify.do | CprtRceptController.regist(), CprtRceptController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPW_020202_06 | 이행조치 계획관리 상세 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | /WEB-INF/jsp/cprt/rcept/CprtRceptView.jsp | /cprt/rcept/view.do | CprtRceptController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |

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
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |

## 3. 화면 상세 분석

### 3.1 [CPW_020202_01] 이행조치 계획관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020202_01 / 이행조치 계획관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cprt/report/CprtReportMngList.jsp (129 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cprt/reportmng/list.do); CprtReportMngController.list → /cprt/reportmng/list.do; CprtReportMngController.list → /cprt/reportmng/search.do |
| 호출 파라미터 | rceptId, excelTypCd |
| 화면 목적 | 관리부서 담당자가 이행조치 계획관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 문서구분, 발송기관, 요청유형, 이행단계, 접수일자, ~, 검색구분, 검색어, 조회 버튼 | 검색 조건 8개 · 조회 시 goAction/ajax 호출 | cprt/report/CprtReportMngList.jsp:L9-L57 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(11개 컬럼), 페이징 | 행 클릭: fn_view('${r.rceptId}'); | cprt/report/CprtReportMngList.jsp:L65-L114 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cprt/report/CprtReportMngList.jsp:L115 |
| 버튼 영역 | 검색, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cprt/report/CprtReportMngList.jsp:L51-L60 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 문서구분 | srchDocSeCdId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.srchDocSeCdId} | 공통코드 CPW_002(감독기관대응 문서구분) | 검색 조건 · L13 |
| 2 | 발송기관 | srchSndngInsttCdId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.srchSndngInsttCdId} | 공통코드 CPW_004(감독기관대응 발송기관) | 검색 조건 · L17 |
| 3 | 요청유형 | srchRequestTyCdId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.srchRequestTyCdId} | 공통코드 CPW_006(감독기관대응 요청유형) | 검색 조건 · L21 |
| 4 | 이행단계 | srchStageCdId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.srchStageCdId} | 공통코드 CPW_007(감독기관대응 이행단계) | 검색 조건 · L25 |
| 5 | 접수일자 | srchBgnde | 날짜 | N | - | date | ${cprtReportVO.srchBgnde} | - | 검색 조건 · L32 |
| 6 | ~ | srchEndde | 날짜 | N | - | date | ${cprtReportVO.srchEndde} | - | 검색 조건 · L38 |
| 7 | 검색구분 | srchTy | 선택(콤보) | N | 문서명 | - | ${cprtReportVO.srchTy} | 고정 옵션 | 검색 조건 · L42 |
| 8 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cprtReportVO.srchWrd} | - | 검색 조건 · L48 |
| 9 | 접수번호 | rceptNo | 출력(그리드) | - | - | - | ${list[].rceptNo} | - | 목록 표 #1 L65 · 정렬키 RCEPT_NO |
| 10 | 문서구분 | docSeCdNm | 출력(그리드) | - | - | - | ${list[].docSeCdNm} | - | 목록 표 #1 L65 · 정렬키 DOC_SE_CD_ID |
| 11 | 요청유형 | requestTyCdNm | 출력(그리드) | - | - | - | ${list[].requestTyCdNm} | - | 목록 표 #1 L65 · 정렬키 REQUEST_TY_CD_ID |
| 12 | 발송기관 | sndngInsttCdNm | 출력(그리드) | - | - | - | ${list[].sndngInsttCdNm} | - | 목록 표 #1 L65 · 정렬키 SNDNG_INSTT_CD_ID |
| 13 | 접수일자 | rceptDe | 출력(그리드) | - | - | - | ${list[].rceptDe} | - | 목록 표 #1 L65 · 정렬키 RCEPT_DE |
| 14 | 보고기한 | reportTmlmtDe | 출력(그리드) | - | - | - | ${list[].reportTmlmtDe} | - | 목록 표 #1 L65 · 정렬키 REPORT_TMLMT_DE |
| 15 | 문서명 | docSj | 출력(그리드) | - | - | - | ${list[].docSj} | - | 목록 표 #1 L65 · 정렬키 DOC_SJ |
| 16 | 전체 | totalCnt | 출력(그리드) | - | - | - | ${list[].totalCnt} | - | 목록 표 #1 L65 · 정렬키 TOTAL_CNT |
| 17 | 승인요청 | requestCnt | 출력(그리드) | - | - | - | ${list[].requestCnt} | - | 목록 표 #1 L65 · 정렬키 REQUEST_CNT |
| 18 | 완료 | comptCnt | 출력(그리드) | - | - | - | ${list[].comptCnt} | - | 목록 표 #1 L65 · 정렬키 COMPT_CNT |
| 19 | 이행단계 | stageCdNm | 출력(그리드) | - | - | - | ${list[].stageCdNm} | - | 목록 표 #1 L65 · 정렬키 STAGE_CD_ID |
| 20 | rceptId | rceptId | hidden | - | - | - | ${cprtReportVO.rceptId} | - | 화면 간 전달 값 · L6 |
| 21 | excelTypCd | excelTypCd | hidden | - | - | - | ${cprtReportVO.excelTypCd} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cprt/reportmng/search.do / goAction | 페이지 새로고침(목록 재조회) | cprt/report/CprtReportMngList.jsp:L51 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cprt/reportmng/exceldown.do / goAction | 엑셀 파일 다운로드 | cprt/report/CprtReportMngList.jsp:L60 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cprt/reportmng/view.do / fn_view | 페이지 이동(새로고침) | cprt/report/CprtReportMngList.jsp:L65 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L98 |
| <spring:message> | 다국어 메시지 키 22건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cprtReportVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (rceptId, excelTypCd) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchDocSeCdId" queryKey="selectCodeList" paramVal="CPW_002"> | 공통코드 CPW_002(감독기관대응 문서구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_002" /> + /api/codes/CPW_002 | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSndngInsttCdId" queryKey="selectCodeList" paramVal="CPW_004"> | 공통코드 CPW_004(감독기관대응 발송기관) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_004" /> + /api/codes/CPW_004 | L17 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchRequestTyCdId" queryKey="selectCodeList" paramVal="CPW_006"> | 공통코드 CPW_006(감독기관대응 요청유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_006" /> + /api/codes/CPW_006 | L21 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchStageCdId" queryKey="selectCodeList" paramVal="CPW_007"> | 공통코드 CPW_007(감독기관대응 이행단계) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_007" /> + /api/codes/CPW_007 | L25 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L115 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L51 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L115 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L84 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L32 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L121 |

화면 스크립트 함수: `fn_view()` L125

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cprt/reportmng/exceldown.do) | 호출 | rceptId, excelTypCd | 파일 다운로드 | React: Blob 다운로드 |
| CprtReportMngView (/cprt/reportmng/view.do) | 이동 | rceptId, excelTypCd | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020202_01-001 | FN | 검색 조건(문서구분, 발송기관, 요청유형, 이행단계, 접수일자, ~, 검색구분, 검색어)으로 이행조치 계획관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_020202_01-002 | FN | '검색 결과 총 n 건' 목록에 접수번호, 문서구분, 요청유형, 발송기관, 접수일자, 보고기한, 문서명, 전체, 승인요청, 완료, 이행단계 컬럼을 표시해야 한다 (정렬: 접수번호, 문서구분, 요청유형, 발송기관, 접수일자, 보고기한, 문서명, 전체, 승인요청, 완료, 이행단계) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020202_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cprt/reportmng/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020202_01-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprt/reportmng/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020202_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_020202_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_020202_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cprt/reportmng/list.do, /cprt/reportmng/search.do, /cprt/reportmng/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020202_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020202_01-009 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPW_020202_02] 이행조치 계획관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020202_02 / 이행조치 계획관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cprt/report/CprtReportMngView.jsp (350 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CprtReportMngController.view → /cprt/reportmng/view.do |
| 호출 파라미터 | rceptId, excelTypCd |
| 화면 목적 | 관리부서 담당자가 이행조치 계획관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 제출여부, 부서추가, 이행부서, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cprt/report/CprtReportMngView.jsp:L115-L157 |
| 목록 영역 — 표 #1 | 그리드(10개 컬럼), 체크박스 | 행 클릭: fn_reportView('${r.rceptId}', '${r.deptId}', '${r.sttusCdId}'); | cprt/report/CprtReportMngView.jsp:L158-L225 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprt/report/CprtReportMngView.jsp:L99 |
| 버튼 영역 | 상세보기, 목록, 검색, 엑셀다운, 알림, 부서추가, 일괄승인, 보고완료, 승인 | 권한(버튼유형)·상태 조건에 따라 노출 | cprt/report/CprtReportMngView.jsp:L110-L174 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 제출여부 | submitSttusCdId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.submitSttusCdId} | 공통코드 COM_012(제출상태) | 검색 조건 · L118 |
| 2 | 부서추가 | addTyCdId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.addTyCdId} | 공통코드 CPW_008;1(코드) | 검색 조건 · L122 |
| 3 | 이행부서 | deptId | 선택(콤보) | N | 전체 | - | ${cprtReportVO.deptId} | 모델 목록(동적 옵션) | 검색 조건 · L126 |
| 4 | 승인 | deptId | 출력(그리드) | - | - | - | ${slist[].deptId} | - | 목록 표 #1 L158 |
| 5 | 알림 | deptId | 출력(그리드) | - | - | - | ${slist[].deptId} | - | 목록 표 #1 L158 |
| 6 | 이행부서 | deptNm | 출력(그리드) | - | - | - | ${slist[].deptNm} | - | 목록 표 #1 L158 |
| 7 | 보고 제목 | reportSj | 출력(그리드) | - | - | - | ${slist[].reportSj} | - | 목록 표 #1 L158 |
| 8 | 이행건수 | applcCnt | 출력(그리드) | - | - | - | ${slist[].applcCnt} | - | 목록 표 #1 L158 |
| 9 | 제출여부 | submitSttusCdNm | 출력(그리드) | - | - | - | ${slist[].submitSttusCdNm} | - | 목록 표 #1 L158 |
| 10 | 제출자 | submitSttusCdId | 출력(그리드) | - | - | - | ${slist[].submitSttusCdId} | - | 목록 표 #1 L158 |
| 11 | 제출일자 | submitSttusCdId | 출력(그리드) | - | - | - | ${slist[].submitSttusCdId} | - | 목록 표 #1 L158 |
| 12 | 부서추가 | addTyCdNm | 출력(그리드) | - | - | - | ${slist[].addTyCdNm} | - | 목록 표 #1 L158 |
| 13 | 삭제 | rceptId | 출력(그리드) | - | - | - | ${slist[].rceptId} | - | 목록 표 #1 L158 |
| 14 | rceptId | rceptId | hidden | - | - | - | ${cprtReportVO.rceptId} | - | 화면 간 전달 값 · L9 |
| 15 | excelTypCd | excelTypCd | hidden | - | - | - | ${cprtReportVO.excelTypCd} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 상세보기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cprt/report/CprtReportMngView.jsp:L110 |
| 2 | 목록 | click | 목록 조회 | 스크립트 처리 | /cprt/reportmng/search.do / goSrchList | 화면 내 처리 | cprt/report/CprtReportMngView.jsp:L111 |
| 3 | 검색 | click | 상세 조회 | form submit(POST) | /cprt/reportmng/view.do / fn_setReportSearch | 페이지 이동(새로고침) | cprt/report/CprtReportMngView.jsp:L139, cprt/report/CprtReportMngView.jsp:L232 |
| 4 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cprt/reportmng/exceldown.do / goAction | 엑셀 파일 다운로드 | cprt/report/CprtReportMngView.jsp:L149 |
| 5 | 알림 | click | 이행조치 계획관리 알림 | Ajax POST(동기, JSON) | /cprt/reportmng/ajaxTrsmSend.do / fn_trsmSend | 응답(JSON) 처리 후 화면 갱신 | cprt/report/CprtReportMngView.jsp:L151, cprt/report/CprtReportMngView.jsp:L267 |
| 6 | 부서추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cprt/report/CprtReportMngView.jsp:L152 |
| 7 | 일괄승인 | click | 비동기 상태 변경, 상세 조회 | Ajax POST(동기, JSON) | /cprt/reportmng/ajaxUpdateSttus.do, /cprt/reportmng/view.do / fn_confmAll | 응답(JSON) 처리 후 화면 갱신 | cprt/report/CprtReportMngView.jsp:L153, cprt/report/CprtReportMngView.jsp:L290 |
| 8 | 보고완료 | click | 접수문서 이행단계수정, 상세 조회 | Ajax POST(동기, JSON) | /cprt/rcept/updateStage.do, /cprt/reportmng/view.do / fn_reportCompt | 응답(JSON) 처리 후 화면 갱신 | cprt/report/CprtReportMngView.jsp:L154, cprt/report/CprtReportMngView.jsp:L237 |
| 9 | 승인 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cprt/report/CprtReportMngView.jsp:L173 |
| 10 | 알림 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cprt/report/CprtReportMngView.jsp:L174 |
| 11 | 목록 행(표 #1) | click | 행 선택 → 처리(popupView) | 스크립트 처리(URL 참조) | /cprt/reportmng/popupView.do / fn_reportView | 화면 내 처리 | cprt/report/CprtReportMngView.jsp:L158 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${rvo.stageCdId == 'CPW_007_001'}"> | 업무 상태(코드)에 따른 표시 분기 — rvo.stageCdId == 'CPW_007_001'(계획보고) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${r.deptId == ivo.deptId}"> | 조건부 표시 — r.deptId == ivo.deptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L129 |
| JSTL <c:if> | <c:if test="${stageFlag}"> | 조건부 표시 — stageFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L150 |
| JSTL <c:if> | <c:if test="${r.submitSttusCdId != 'COM_012_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.submitSttusCdId != 'COM_012_001'(미제출) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L218 |
| JSTL <c:if> | <c:if test="${stageFlag && empty r.sttusCdId && r.addTyCdId == 'CPW_008_002'}"> | 업무 상태(코드)에 따른 표시 분기 — stageFlag && empty r.sttusCdId && r.addTyCdId == 'CPW_008_002'(계획) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L221 |
| JSTL <c:set> | <c:set var="stageFlag" value="${ false }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="stageFlag" value="${true}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:choose>/<c:when> | <c:when test="${rvo.insttRplyAt == 'Y'}"> | 조건부 표시 — rvo.insttRplyAt == 'Y' | 삼항 연산자/switch 렌더링 | L54 |
| JSTL <c:choose>/<c:when> | <c:when test="${rvo.insttRplyAt == 'N'}"> | 조건부 표시 — rvo.insttRplyAt == 'N' | 삼항 연산자/switch 렌더링 | L55 |
| JSTL <c:choose>/<c:when> | <c:when test="${rvo.othbcAt == 'Y'}"> | 조건부 표시 — rvo.othbcAt == 'Y' | 삼항 연산자/switch 렌더링 | L70 |
| JSTL <c:choose>/<c:when> | <c:when test="${rvo.othbcAt == 'N'}"> | 조건부 표시 — rvo.othbcAt == 'N' | 삼항 연산자/switch 렌더링 | L71 |
| JSTL <c:choose>/<c:when> | <c:when test="${stageFlag && r.sttusCdId == 'COM_023_005'}"> | 업무 상태(코드)에 따른 표시 분기 — stageFlag && r.sttusCdId == 'COM_023_005'(승인요청) | 삼항 연산자/switch 렌더링 | L191 |
| JSTL <c:choose>/<c:when> | <c:when test="${!stageFlag \|\| r.sttusCdId == 'COM_023_005' \|\| r.sttusCdId == 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — !stageFlag \|\| r.sttusCdId == 'COM_023_005'(승인요청) \|\| r.sttusCdId == 'COM_023_007'(완료) | 삼항 연산자/switch 렌더링 | L204 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L89 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L128 |
| JSTL <c:forEach> | <c:forEach items="${slist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L186 |
| <spring:message> | 다국어 메시지 키 55건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="cprtReportVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (rceptId, excelTypCd) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="submitSttusCdId" queryKey="selectCodeList" paramVal="COM_012"> | 공통코드 COM_012(제출상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_012" /> + /api/codes/COM_012 | L118 |
| 커스텀 태그 <ct:comm> | <ct:comm id="addTyCdId" queryKey="selectCodeList" paramVal="CPW_008;1"> | 공통코드 CPW_008;1() 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_008;1" /> + /api/codes/CPW_008;1 | L122 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L99 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L149 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L247 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L239 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L259 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L152 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L173 |

화면 스크립트 함수: `fn_setReportSearch()` L232, `fn_reportCompt()` L237, `fn_reportView()` L255, `fn_trsmSend()` L267, `fn_confmAll()` L290, `fn_deptDdelete()` L317, `fn_setFindDeptArr()` L328

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprtReportMngList (/cprt/reportmng/search.do) | 이동 | rceptId, excelTypCd | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cprt/reportmng/exceldown.do) | 호출 | rceptId, excelTypCd | 파일 다운로드 | React: Blob 다운로드 |
| 이행조치 계획관리 알림 (/cprt/reportmng/ajaxTrsmSend.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FindDeptPopup (/find/dept/list.do) | 팝업 | rceptId, excelTypCd | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 비동기 상태 변경 (/cprt/reportmng/ajaxUpdateSttus.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 접수문서 이행단계수정 (/cprt/rcept/updateStage.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CprtReportPopupView (/cprt/reportmng/popupView.do) | 이동 | rceptId, excelTypCd | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cprt/rceptdept/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 저장 (/cprt/rceptdept/ajaxSave.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020202_02-001 | FN | 검색 조건(제출여부, 부서추가, 이행부서)으로 이행조치 계획관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_020202_02-002 | FN | '표 #1' 목록에 승인, 알림, 이행부서, 보고 제목, 이행건수, 제출여부, 제출자, 제출일자, 부서추가, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020202_02-003 | FN | [상세보기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_020202_02-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cprt/reportmng/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020202_02-005 | FN | [검색] 기능을 제공해야 한다 — 상세 조회 (/cprt/reportmng/view.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020202_02-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprt/reportmng/exceldown.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_020202_02-007 | FN | [알림] 기능을 제공해야 한다 — 이행조치 계획관리 알림 (/cprt/reportmng/ajaxTrsmSend.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_020202_02-008 | FN | [부서추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_020202_02-009 | FN | [일괄승인] 기능을 제공해야 한다 — 비동기 상태 변경, 상세 조회 (/cprt/reportmng/ajaxUpdateSttus.do, /cprt/reportmng/view.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPW_020202_02-010 | FN | [보고완료] 기능을 제공해야 한다 — 접수문서 이행단계수정, 상세 조회 (/cprt/rcept/updateStage.do, /cprt/reportmng/view.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPW_020202_02-011 | FN | [승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-9 |
| REQ-FN-CPW_020202_02-012 | FN | [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-10 |
| REQ-FN-CPW_020202_02-013 | FN | 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-11 |
| REQ-UI-CPW_020202_02-014 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_020202_02-015 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_020202_02-016 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_020202_02-017 | DT | 화면에서 사용하는 서버 요청 10건(/cprt/reportmng/view.do, /file/fileList.do, /cprt/reportmng/search.do, /cprt/reportmng/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_020202_02-018 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_020202_02-019 | SC | 버튼유형(COM_020) 권한에 따라 [상세보기, 목록, 검색, 엑셀다운, 알림, 부서추가, 일괄승인, 보고완료, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020202_02-020 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |
| REQ-FN-CPW_020202_02-021 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.3 [CPW_020202_03] 이행조치 계획관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020202_03 / 이행조치 계획관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cprt/report/CprtReportPopupView.jsp (141 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CprtReportMngController.popupView → /cprt/reportmng/popupView.do |
| 호출 파라미터 | rceptId, deptId, sttusCdId |
| 화면 목적 | 관리부서 담당자가 이행조치 계획관리 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 보고 제목, 내용, 파일첨부, 의견, 의견, 승인일시, 승인자 | 항목 7개 | cprt/report/CprtReportPopupView.jsp:L17-L58 |
| 입력/표시 영역 — 표 #2 | 적용여부, 완료여부, 담당자, 완료(예정)일, 이행사항, 이행내용 | 항목 6개 | cprt/report/CprtReportPopupView.jsp:L71-L103 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cprt/report/CprtReportPopupView.jsp:L11 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprt/report/CprtReportPopupView.jsp:L35 |
| 버튼 영역 | 반려, 승인 | 권한(버튼유형)·상태 조건에 따라 노출 | cprt/report/CprtReportPopupView.jsp:L63-L64 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 보고 제목 | reportSj | 표시(조회) | - | - | 최대 500 byte | ${cprtReportVO.reportSj} | - | 출력 · 표 #1 L17 |
| 2 | 내용 | reportCn | 장문(textarea) | - | - | 최대 4000 byte | ${cprtReportVO.reportCn} | - | 출력 · 표 #1 L17 |
| 3 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L17 |
| 4 | 의견 | confmOpn | 장문(textarea) | N | - | - | ${cprtReportVO.confmOpn} | - | 입력 · 표 #1 L17 |
| 5 | 의견 | confmOpn | 장문(textarea) | - | - | - | ${cprtReportVO.confmOpn} | - | 출력 · 표 #1 L17 |
| 6 | 승인일시 | confmDt | 표시(조회) | - | - | date | ${cprtReportVO.confmDt} | - | 출력 · 표 #1 L17 |
| 7 | 승인자 | confmUserNm | 표시(조회) | - | - | - | ${cprtReportVO.confmUserNm} | - | 출력 · 표 #1 L17 |
| 8 | 적용여부 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L71 |
| 9 | 완료여부 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L71 |
| 10 | 담당자 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L71 |
| 11 | 완료(예정)일 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L71 |
| 12 | 이행사항 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L71 |
| 13 | 이행내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L71 |
| 14 | rceptId | rceptId | hidden | - | - | - | ${cprtReportVO.rceptId} | - | 화면 간 전달 값 · L6 |
| 15 | deptId | deptId | hidden | - | - | - | ${cprtReportVO.deptId} | - | 화면 간 전달 값 · L7 |
| 16 | sttusCdId | sttusCdId | hidden | - | - | - | ${cprtReportVO.sttusCdId} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 반려 | click | 비동기 상태 변경 | Ajax POST(동기, JSON) | /cprt/reportmng/ajaxUpdateSttus.do / fn_save | 부모창 콜백 후 닫기 | cprt/report/CprtReportPopupView.jsp:L63, cprt/report/CprtReportPopupView.jsp:L110 |
| 2 | 승인 | click | 비동기 상태 변경 | Ajax POST(동기, JSON) | /cprt/reportmng/ajaxUpdateSttus.do / fn_save | 부모창 콜백 후 닫기 | cprt/report/CprtReportPopupView.jsp:L64, cprt/report/CprtReportPopupView.jsp:L110 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.srchPage == 'M' && cprtReportVO.sttusCdId == 'COM_023_005'}"> | 업무 상태(코드)에 따른 표시 분기 — ivo.srchPage == 'M' && cprtReportVO.sttusCdId == 'COM_023_005'(승인요청) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${!empty cprtReportVO.confmOpn}"> | 데이터 존재 여부에 따른 표시 — !empty cprtReportVO.confmOpn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L46 |
| JSTL <c:if> | <c:if test="${!empty r.chrgUserId}"> | 데이터 존재 여부에 따른 표시 — !empty r.chrgUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L89 |
| JSTL <c:forEach> | <c:forEach items="${rplist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L79 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L25 |
| <form:form> | <form:form commandName="cprtReportVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (rceptId, deptId, sttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L11 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L35 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L132 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L113 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L134 |

화면 스크립트 함수: `fn_save()` L110

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 상태 변경 (/cprt/reportmng/ajaxUpdateSttus.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setReportSearch | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020202_03-001 | FN | 보고 제목, 내용, 파일첨부, 의견, 의견, 승인일시, 승인자 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020202_03-002 | FN | 적용여부, 완료여부, 담당자, 완료(예정)일, 이행사항, 이행내용 항목을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_020202_03-003 | FN | [반려] 기능을 제공해야 한다 — 비동기 상태 변경 (/cprt/reportmng/ajaxUpdateSttus.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020202_03-004 | FN | [승인] 기능을 제공해야 한다 — 비동기 상태 변경 (/cprt/reportmng/ajaxUpdateSttus.do). | 유지 | 상 | ④-2 |
| REQ-UI-CPW_020202_03-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_020202_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_020202_03-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_020202_03-008 | DT | 화면에서 사용하는 서버 요청 4건(/cprt/reportmng/popupView.do, /sanctn/incSanctn.do, /file/fileList.do, /cprt/reportmng/ajaxUpdateSttus.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_020202_03-009 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_020202_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [반려, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020202_03-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPW_020202_03-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPW_020202_04] 이행조치 계획관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020202_04 / 이행조치 계획관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cprt/rcept/CprtRceptList.jsp (126 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CprtRceptController.list → /cprt/rcept/list.do; CprtRceptController.list → /cprt/rcept/search.do |
| 호출 파라미터 | rceptId |
| 화면 목적 | 관리부서 담당자가 이행조치 계획관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 문서구분, 발송기관, 요청유형, 상태, 접수일자, ~, 검색구분, 검색어, 조회 버튼 | 검색 조건 8개 · 조회 시 goAction/ajax 호출 | cprt/rcept/CprtRceptList.jsp:L8-L53 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(11개 컬럼), 페이징 | 행 클릭: fn_view('${r.rceptId}'); | cprt/rcept/CprtRceptList.jsp:L60-L109 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cprt/rcept/CprtRceptList.jsp:L110 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cprt/rcept/CprtRceptList.jsp:L46-L57 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 문서구분 | srchDocSeCdId | 선택(콤보) | N | 전체 | - | ${cprtRceptVO.srchDocSeCdId} | 공통코드 CPW_002(감독기관대응 문서구분) | 검색 조건 · L12 |
| 2 | 발송기관 | srchSndngInsttCdId | 선택(콤보) | N | 전체 | - | ${cprtRceptVO.srchSndngInsttCdId} | 공통코드 CPW_004(감독기관대응 발송기관) | 검색 조건 · L16 |
| 3 | 요청유형 | srchRequestTyCdId | 선택(콤보) | N | 전체 | - | ${cprtRceptVO.srchRequestTyCdId} | 공통코드 CPW_006(감독기관대응 요청유형) | 검색 조건 · L20 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cprtRceptVO.srchSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L24 |
| 5 | 접수일자 | srchBgnde | 날짜 | N | - | date | ${cprtRceptVO.srchBgnde} | - | 검색 조건 · L30 |
| 6 | ~ | srchEndde | 날짜 | N | - | date | ${cprtRceptVO.srchEndde} | - | 검색 조건 · L32 |
| 7 | 검색구분 | srchTy | 선택(콤보) | N | 문서명 | - | ${cprtRceptVO.srchTy} | 고정 옵션 | 검색 조건 · L35 |
| 8 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cprtRceptVO.srchWrd} | - | 검색 조건 · L43 |
| 9 | 접수번호 | rceptNo | 출력(그리드) | - | - | - | ${list[].rceptNo} | - | 목록 표 #1 L60 · 정렬키 RCEPT_NO |
| 10 | 문서구분 | docSeCdNm | 출력(그리드) | - | - | - | ${list[].docSeCdNm} | - | 목록 표 #1 L60 · 정렬키 DOC_SE_CD_ID |
| 11 | 요청유형 | requestTyCdNm | 출력(그리드) | - | - | - | ${list[].requestTyCdNm} | - | 목록 표 #1 L60 · 정렬키 REQUEST_TY_CD_ID |
| 12 | 발송기관 | sndngInsttCdNm | 출력(그리드) | - | - | - | ${list[].sndngInsttCdNm} | - | 목록 표 #1 L60 · 정렬키 SNDNG_INSTT_CD_ID |
| 13 | 보고유형 | reportTyCdNm | 출력(그리드) | - | - | - | ${list[].reportTyCdNm} | - | 목록 표 #1 L60 · 정렬키 REPORT_TY_CD_NM |
| 14 | 접수일자 | rceptDe | 출력(그리드) | - | - | - | ${list[].rceptDe} | - | 목록 표 #1 L60 · 정렬키 RCEPT_DE |
| 15 | 보고기한 | reportTmlmtDe | 출력(그리드) | - | - | - | ${list[].reportTmlmtDe} | - | 목록 표 #1 L60 · 정렬키 REPORT_TMLMT_DE |
| 16 | 문서명 | docSj | 출력(그리드) | - | - | - | ${list[].docSj} | - | 목록 표 #1 L60 · 정렬키 DOC_SJ |
| 17 | 자료회신여부 | insttRplyAtNm | 출력(그리드) | - | - | - | ${list[].insttRplyAtNm} | - | 목록 표 #1 L60 · 정렬키 INSTT_RPLY_AT_NM |
| 18 | 기안자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L60 · 정렬키 UPD_USER_NM |
| 19 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L60 · 정렬키 STTUS_CD_ID |
| 20 | rceptId | rceptId | hidden | - | - | - | ${cprtRceptVO.rceptId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cprt/rcept/search.do / goAction | 페이지 새로고침(목록 재조회) | cprt/rcept/CprtRceptList.jsp:L46 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cprt/rcept/regist.do / goAction | 페이지 이동(새로고침) | cprt/rcept/CprtRceptList.jsp:L56 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cprt/rcept/exceldown.do / goAction | 엑셀 파일 다운로드 | cprt/rcept/CprtRceptList.jsp:L57 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cprt/rcept/view.do / fn_view | 페이지 이동(새로고침) | cprt/rcept/CprtRceptList.jsp:L60 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L93 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cprtRceptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (rceptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchDocSeCdId" queryKey="selectCodeList" paramVal="CPW_002"> | 공통코드 CPW_002(감독기관대응 문서구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_002" /> + /api/codes/CPW_002 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSndngInsttCdId" queryKey="selectCodeList" paramVal="CPW_004"> | 공통코드 CPW_004(감독기관대응 발송기관) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_004" /> + /api/codes/CPW_004 | L16 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchRequestTyCdId" queryKey="selectCodeList" paramVal="CPW_006"> | 공통코드 CPW_006(감독기관대응 요청유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_006" /> + /api/codes/CPW_006 | L20 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L24 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L110 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L46 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L110 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L79 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L30 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L117 |

화면 스크립트 함수: `fn_view()` L122

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprtRceptRegist (/cprt/rcept/regist.do) | 이동 | rceptId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cprt/rcept/exceldown.do) | 호출 | rceptId | 파일 다운로드 | React: Blob 다운로드 |
| CprtRceptView (/cprt/rcept/view.do) | 이동 | rceptId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020202_04-001 | FN | 검색 조건(문서구분, 발송기관, 요청유형, 상태, 접수일자, ~, 검색구분, 검색어)으로 이행조치 계획관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_020202_04-002 | FN | '검색 결과 총 n 건' 목록에 접수번호, 문서구분, 요청유형, 발송기관, 보고유형, 접수일자, 보고기한, 문서명, 자료회신여부, 기안자, 상태 컬럼을 표시해야 한다 (정렬: 접수번호, 문서구분, 요청유형, 발송기관, 보고유형, 접수일자, 보고기한, 문서명, 자료회신여부, 기안자, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020202_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cprt/rcept/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020202_04-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprt/rcept/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020202_04-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprt/rcept/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020202_04-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPW_020202_04-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_020202_04-008 | DT | 화면에서 사용하는 서버 요청 6건(/cprt/rcept/list.do, /cprt/rcept/search.do, /cprt/rcept/regist.do, /cprt/rcept/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020202_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020202_04-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.5 [CPW_020202_05] 이행조치 계획관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020202_05 / 이행조치 계획관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cprt/rcept/CprtRceptRegist.jsp (332 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CprtRceptController.regist → /cprt/rcept/regist.do; CprtRceptController.modify → /cprt/rcept/modify.do |
| 호출 파라미터 | rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr |
| 화면 목적 | 관리부서 담당자가 이행조치 계획관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 접수번호, 요청유형, 문서구분, 접수유형, 발송기관, 발송부서, 발송문서번호, 접수일자, 보고유형, 접수부서, 보고기한, 자료회신여부, 대응유형, 기관요구일자, 공개여부, 문서명, 내용, 이행사항 | 항목 18개 · 필수 11개 | cprt/rcept/CprtRceptRegist.jsp:L28-L157 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cprt/rcept/CprtRceptRegist.jsp:L20 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cprt/rcept/CprtRceptRegist.jsp:L182 |
| 버튼 영역 | 검색, 추가, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cprt/rcept/CprtRceptRegist.jsp:L80-L194 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 접수번호 | rceptNo | 표시(조회) | - | - | - | ${cprtRceptVO.rceptNo} | - | 출력 · 표 #1 L28 |
| 2 | 요청유형 | requestTyCdId | 선택(콤보) | Y | - | - | ${cprtRceptVO.requestTyCdId} | 공통코드 CPW_006(감독기관대응 요청유형) | 입력 · 표 #1 L28 |
| 3 | 문서구분 | docSeCdId | 선택(콤보) | Y | - | - | ${cprtRceptVO.docSeCdId} | 공통코드 CPW_002(감독기관대응 문서구분) | 입력 · 표 #1 L28 |
| 4 | 접수유형 | rceptTyCdId | 선택(콤보) | Y | - | - | ${cprtRceptVO.rceptTyCdId} | 공통코드 CPW_003(감독기관대응 접수유형) | 입력 · 표 #1 L28 |
| 5 | 발송기관 | sndngInsttCdId | 선택(콤보) | Y | - | - | ${cprtRceptVO.sndngInsttCdId} | 공통코드 CPW_004(감독기관대응 발송기관) | 입력 · 표 #1 L28 |
| 6 | 발송부서 | sndngDept | 텍스트 | N | - | 최대 100 byte | ${cprtRceptVO.sndngDept} | - | 입력 · 표 #1 L28 |
| 7 | 발송문서번호 | sndngDocNo | 텍스트 | N | - | 최대 100 byte | ${cprtRceptVO.sndngDocNo} | - | 입력 · 표 #1 L28 |
| 8 | 접수일자 | rceptDe | 날짜 | Y | - | date | ${cprtRceptVO.rceptDe} | - | 입력 · 표 #1 L28 |
| 9 | 보고유형 | reportTyCdId | 선택(콤보) | Y | - | - | ${cprtRceptVO.reportTyCdId} | 공통코드 CPW_005(감독기관대응 보고유형) | 입력 · 표 #1 L28 |
| 10 | 접수부서 | deptNm | 표시(조회) | - | - | - | ${user.deptNm} | - | 출력 · 표 #1 L28 |
| 11 | 접수부서 | deptId | 표시(조회) | - | - | - | ${user.deptId} | - | 출력 · 표 #1 L28 |
| 12 | 접수부서 | rceptDeptNm | 표시(조회) | - | - | - | ${cprtRceptVO.rceptDeptNm} | - | 출력 · 표 #1 L28 |
| 13 | 접수부서 | rceptDeptCd | 표시(조회) | - | - | - | ${cprtRceptVO.rceptDeptCd} | - | 출력 · 표 #1 L28 |
| 14 | 보고기한 | reportTmlmtDe | 날짜 | N | - | date | ${cprtRceptVO.reportTmlmtDe} | - | 입력 · 표 #1 L28 |
| 15 | 자료회신여부 | insttRplyAt | 라디오 | Y | - | - | ${cprtRceptVO.insttRplyAt} | - | 입력 · 표 #1 L28 |
| 16 | 대응유형 | cntrmstTyCdId | 선택(콤보) | N | - | - | ${cprtRceptVO.cntrmstTyCdId} | 공통코드 CPW_001(감독기관대응 대응유형) | 입력 · 표 #1 L28 |
| 17 | 기관요구일자 | insttDemdDe | 날짜 | N | - | date | ${cprtRceptVO.insttDemdDe} | - | 입력 · 표 #1 L28 |
| 18 | 공개여부 | othbcAt | 라디오 | Y | - | - | ${cprtRceptVO.othbcAt} | - | 입력 · 표 #1 L28 |
| 19 | 문서명 | docSj | 텍스트 | Y | - | 최대 500 byte | ${cprtRceptVO.docSj} | - | 입력 · 표 #1 L28 |
| 20 | 내용 | docCn | 장문(textarea) | N | - | 최대 4000 byte | ${cprtRceptVO.docCn} | - | 입력 · 표 #1 L28 |
| 21 | 이행사항 | itemCnArr | 장문(textarea) | Y | - | - | ${cprtRceptVO.itemCnArr} | - | 입력 · 표 #1 L28 |
| 22 | rceptDeptId | rceptDeptId | hidden | - | - | - | ${cprtRceptVO.rceptDeptId} | - | 화면 간 전달 값 · L15 |
| 23 | rceptDeptBgnde | rceptDeptBgnde | hidden | - | - | - | ${cprtRceptVO.rceptDeptBgnde} | - | 화면 간 전달 값 · L16 |
| 24 | sttusCdId | sttusCdId | hidden | - | - | - | ${cprtRceptVO.sttusCdId} | - | 화면 간 전달 값 · L17 |
| 25 | deptIdArr | deptIdArr | hidden | - | - | - | ${cprtRceptVO.deptIdArr} | - | 화면 간 전달 값 · L169 |
| 26 | deptBgndeArr | deptBgndeArr | hidden | - | - | - | ${cprtRceptVO.deptBgndeArr} | - | 화면 간 전달 값 · L170 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cprt/rcept/CprtRceptRegist.jsp:L80 |
| 2 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getAddRow() | 화면 내 처리 | cprt/rcept/CprtRceptRegist.jsp:L132 |
| 3 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cprt/rcept/CprtRceptRegist.jsp:L164 |
| 4 | 목록 | click | 목록 조회 | form submit(POST) | /cprt/rcept/list.do / goAction | 페이지 새로고침(목록 재조회) | cprt/rcept/CprtRceptRegist.jsp:L191 |
| 5 | 임시저장 | click | 부서 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/dept/list.do, /cprt/rcept/insert.do, /cprt/rcept/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cprt/rcept/CprtRceptRegist.jsp:L192, cprt/rcept/CprtRceptRegist.jsp:L259 |
| 6 | 결재요청 | click | 부서 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/dept/list.do, /cprt/rcept/insert.do, /cprt/rcept/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cprt/rcept/CprtRceptRegist.jsp:L193, cprt/rcept/CprtRceptRegist.jsp:L259 |
| 7 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cprt/rcept/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cprt/rcept/CprtRceptRegist.jsp:L194 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cprtRceptVO.rceptId}"> | 데이터 존재 여부에 따른 표시 — empty cprtRceptVO.rceptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L12 |
| JSTL <c:if> | <c:if test="${fn:length(ilist) == 0}"> | 조건부 표시 — fn:length(ilist) == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L136 |
| JSTL <c:if> | <c:if test="${fn:length(dlist) == 0}"> | 조건부 표시 — fn:length(dlist) == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L175 |
| JSTL <c:if> | <c:if test="${!empty cprtRceptVO.rceptId}"> | 데이터 존재 여부에 따른 표시 — !empty cprtRceptVO.rceptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L194 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="rceptDeptIdTemp" value="${ user.deptId }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| JSTL <c:set> | <c:set var="rceptDeptBgndeTemp" value="${ user.deptBgnde }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L11 |
| JSTL <c:set> | <c:set var="rceptDeptIdTemp" value="${cprtRceptVO.rceptDeptId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:set> | <c:set var="rceptDeptBgndeTemp" value="${cprtRceptVO.rceptDeptBgnde}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L13 |
| JSTL <c:set> | <c:set var="docSeCdIdTemp" value="CPW_002_001"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L44 |
| JSTL <c:set> | <c:set var="docSeCdIdTemp" value="${cprtRceptVO.docSeCdId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L45 |
| JSTL <c:choose>/<c:when> | <c:when test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 삼항 연산자/switch 렌더링 | L83 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L146 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L167 |
| <spring:message> | 다국어 메시지 키 45건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L36 |
| <form:form> | <form:form commandName="cprtRceptVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L15 |
| 커스텀 태그 <ct:comm> | <ct:comm id="requestTyCdId" queryKey="selectCodeList" paramVal="CPW_006"> | 공통코드 CPW_006(감독기관대응 요청유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_006" /> + /api/codes/CPW_006 | L39 |
| 커스텀 태그 <ct:comm> | <ct:comm id="docSeCdId" queryKey="selectCodeList" paramVal="CPW_002"> | 공통코드 CPW_002(감독기관대응 문서구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_002" /> + /api/codes/CPW_002 | L47 |
| 커스텀 태그 <ct:comm> | <ct:comm id="rceptTyCdId" queryKey="selectCodeList" paramVal="CPW_003"> | 공통코드 CPW_003(감독기관대응 접수유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_003" /> + /api/codes/CPW_003 | L51 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sndngInsttCdId" queryKey="selectCodeList" paramVal="CPW_004"> | 공통코드 CPW_004(감독기관대응 발송기관) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_004" /> + /api/codes/CPW_004 | L55 |
| 커스텀 태그 <ct:comm> | <ct:comm id="reportTyCdId" queryKey="selectCodeList" paramVal="CPW_005"> | 공통코드 CPW_005(감독기관대응 보고유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_005" /> + /api/codes/CPW_005 | L75 |
| 커스텀 태그 <ct:comm> | <ct:comm id="cntrmstTyCdId" queryKey="selectCodeList" paramVal="CPW_001"> | 공통코드 CPW_001(감독기관대응 대응유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_001" /> + /api/codes/CPW_001 | L102 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L20 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L182 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cprtRceptVO" staticJavascript="false" xhtml="true" cdata=" | Commons Validator 클라이언트 검증 스크립트 생성(cprtRceptVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L191 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L182 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L265 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L194 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L80 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L66 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L132 |

화면 스크립트 함수: `fn_setFindDept()` L216, `fn_setFindDeptArr()` L223, `fn_delRow()` L245, `fn_save()` L259

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CprtRceptList (/cprt/rcept/list.do) | 이동 | rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cprt/rcept/insert.do) | 처리 | rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cprt/rcept/update.do) | 처리 | rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cprt/rcept/delete.do) | 처리 | rceptDeptId, rceptDeptBgnde, sttusCdId, deptIdArr, deptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020202_05-001 | FN | 접수번호, 요청유형, 문서구분, 접수유형, 발송기관, 발송부서, 발송문서번호, 접수일자, 보고유형, 접수부서, 보고기한, 자료회신여부, 대응유형, 기관요구일자, 공개여부, 문서명, 내용, 이행사항 항목을 입력·수정해야 한다 (필수: 요청유형, 문서구분, 접수유형, 발송기관, 접수일자, 보고유형, 접수부서, 자료회신여부, 공개여부, 문서명, 이행사항). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020202_05-002 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020202_05-003 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_020202_05-004 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020202_05-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cprt/rcept/list.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_020202_05-006 | FN | [임시저장] 기능을 제공해야 한다 — 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/dept/list.do, /cprt/rcept/insert.do, /cprt/rcept/update.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_020202_05-007 | FN | [결재요청] 기능을 제공해야 한다 — 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/dept/list.do, /cprt/rcept/insert.do, /cprt/rcept/update.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_020202_05-008 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprt/rcept/delete.do). | 유지 | 상 | ④-7 |
| REQ-UI-CPW_020202_05-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_020202_05-010 | DT | 화면에서 사용하는 서버 요청 8건(/cprt/rcept/regist.do, /cprt/rcept/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_020202_05-011 | BR | 필수 항목(요청유형, 문서구분, 접수유형, 발송기관, 접수일자, 보고유형, 자료회신여부, 공개여부, 문서명, 이행사항) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_020202_05-012 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020202_05-013 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPW_020202_05-014 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.6 [CPW_020202_06] 이행조치 계획관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_020202_06 / 이행조치 계획관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cprt/rcept/CprtRceptView.jsp (137 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CprtRceptController.view → /cprt/rcept/view.do |
| 호출 파라미터 | deptIdArr, deptBgndeArr |
| 화면 목적 | 관리부서 담당자가 이행조치 계획관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 접수번호, 요청유형, 문서구분, 접수유형, 발송기관, 발송부서, 발송문서번호, 접수일자, 보고유형, 접수부서, 보고기한, 자료회신여부, 대응유형, 기관요구일자, 공개여부, 문서명, 내용, 이행사항 | 항목 18개 | cprt/rcept/CprtRceptView.jsp:L12-L94 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cprt/rcept/CprtRceptView.jsp:L7 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprt/rcept/CprtRceptView.jsp:L115 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cprt/rcept/CprtRceptView.jsp:L124-L128 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 접수번호 | rceptNo | 표시(조회) | - | - | - | ${cprtRceptVO.rceptNo} | - | 출력 · 표 #1 L12 |
| 2 | 요청유형 | requestTyCdNm | 표시(조회) | - | - | - | ${cprtRceptVO.requestTyCdNm} | - | 출력 · 표 #1 L12 |
| 3 | 문서구분 | docSeCdNm | 표시(조회) | - | - | - | ${cprtRceptVO.docSeCdNm} | - | 출력 · 표 #1 L12 |
| 4 | 접수유형 | rceptTyCdNm | 표시(조회) | - | - | - | ${cprtRceptVO.rceptTyCdNm} | - | 출력 · 표 #1 L12 |
| 5 | 발송기관 | sndngInsttCdNm | 표시(조회) | - | - | - | ${cprtRceptVO.sndngInsttCdNm} | - | 출력 · 표 #1 L12 |
| 6 | 발송부서 | sndngDept | 표시(조회) | - | - | 최대 100 byte | ${cprtRceptVO.sndngDept} | - | 출력 · 표 #1 L12 |
| 7 | 발송문서번호 | sndngDocNo | 표시(조회) | - | - | 최대 100 byte | ${cprtRceptVO.sndngDocNo} | - | 출력 · 표 #1 L12 |
| 8 | 접수일자 | rceptDe | 표시(조회) | - | - | date | ${cprtRceptVO.rceptDe} | - | 출력 · 표 #1 L12 |
| 9 | 보고유형 | reportTyCdNm | 표시(조회) | - | - | - | ${cprtRceptVO.reportTyCdNm} | - | 출력 · 표 #1 L12 |
| 10 | 접수부서 | rceptDeptNm | 표시(조회) | - | - | - | ${cprtRceptVO.rceptDeptNm} | - | 출력 · 표 #1 L12 |
| 11 | 접수부서 | rceptDeptCd | 표시(조회) | - | - | - | ${cprtRceptVO.rceptDeptCd} | - | 출력 · 표 #1 L12 |
| 12 | 보고기한 | reportTmlmtDe | 표시(조회) | - | - | date | ${cprtRceptVO.reportTmlmtDe} | - | 출력 · 표 #1 L12 |
| 13 | 자료회신여부 | insttRplyAt | 표시(조회) | - | - | - | ${cprtRceptVO.insttRplyAt} | - | 출력 · 표 #1 L12 |
| 14 | 대응유형 | cntrmstTyCdNm | 표시(조회) | - | - | - | ${cprtRceptVO.cntrmstTyCdNm} | - | 출력 · 표 #1 L12 |
| 15 | 기관요구일자 | insttDemdDe | 표시(조회) | - | - | date | ${cprtRceptVO.insttDemdDe} | - | 출력 · 표 #1 L12 |
| 16 | 공개여부 | othbcAt | 표시(조회) | - | - | - | ${cprtRceptVO.othbcAt} | - | 출력 · 표 #1 L12 |
| 17 | 문서명 | docSj | 표시(조회) | - | - | 최대 500 byte | ${cprtRceptVO.docSj} | - | 출력 · 표 #1 L12 |
| 18 | 내용 | docCn | 장문(textarea) | - | - | 최대 4000 byte | ${cprtRceptVO.docCn} | - | 출력 · 표 #1 L12 |
| 19 | 이행사항 | itemCnArr | 장문(textarea) | - | - | - | ${cprtRceptVO.itemCnArr} | - | 출력 · 표 #1 L12 |
| 20 | deptIdArr | deptIdArr | hidden | - | - | - | ${cprtRceptVO.deptIdArr} | - | 화면 간 전달 값 · L103 |
| 21 | deptBgndeArr | deptBgndeArr | hidden | - | - | - | ${cprtRceptVO.deptBgndeArr} | - | 화면 간 전달 값 · L104 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cprt/rcept/search.do / goSrchList | 화면 내 처리 | cprt/rcept/CprtRceptView.jsp:L124 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cprt/rcept/regist.do / goAction | 페이지 이동(새로고침) | cprt/rcept/CprtRceptView.jsp:L125 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cprt/rcept/modify.do / goAction | 페이지 이동(새로고침) | cprt/rcept/CprtRceptView.jsp:L127 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cprt/rcept/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cprt/rcept/CprtRceptView.jsp:L128 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${fn:length(dlist) == 0}"> | 조건부 표시 — fn:length(dlist) == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L108 |
| JSTL <c:if> | <c:if test="${cprtRceptVO.calBtn}"> | 조건부 표시 — cprtRceptVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L126 |
| JSTL <c:choose>/<c:when> | <c:when test="${cprtRceptVO.insttRplyAt == 'Y'}"> | 조건부 표시 — cprtRceptVO.insttRplyAt == 'Y' | 삼항 연산자/switch 렌더링 | L55 |
| JSTL <c:choose>/<c:when> | <c:when test="${cprtRceptVO.insttRplyAt == 'N'}"> | 조건부 표시 — cprtRceptVO.insttRplyAt == 'N' | 삼항 연산자/switch 렌더링 | L56 |
| JSTL <c:choose>/<c:when> | <c:when test="${cprtRceptVO.othbcAt == 'Y'}"> | 조건부 표시 — cprtRceptVO.othbcAt == 'Y' | 삼항 연산자/switch 렌더링 | L71 |
| JSTL <c:choose>/<c:when> | <c:when test="${cprtRceptVO.othbcAt == 'N'}"> | 조건부 표시 — cprtRceptVO.othbcAt == 'N' | 삼항 연산자/switch 렌더링 | L72 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L90 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L101 |
| <spring:message> | 다국어 메시지 키 29건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cprtRceptVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (deptIdArr, deptBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L103 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L7 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L115 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L125 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L128 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprtRceptList (/cprt/rcept/search.do) | 이동 | deptIdArr, deptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CprtRceptRegist (/cprt/rcept/regist.do) | 이동 | deptIdArr, deptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CprtRceptRegist (/cprt/rcept/modify.do) | 이동 | deptIdArr, deptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cprt/rcept/delete.do) | 처리 | deptIdArr, deptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_020202_06-001 | FN | 접수번호, 요청유형, 문서구분, 접수유형, 발송기관, 발송부서, 발송문서번호, 접수일자, 보고유형, 접수부서, 보고기한, 자료회신여부, 대응유형, 기관요구일자, 공개여부, 문서명, 내용, 이행사항 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_020202_06-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cprt/rcept/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_020202_06-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprt/rcept/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_020202_06-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cprt/rcept/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_020202_06-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprt/rcept/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_020202_06-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_020202_06-007 | DT | 화면에서 사용하는 서버 요청 7건(/cprt/rcept/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cprt/rcept/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_020202_06-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_020202_06-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPW_020202_06-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_020202_01 | /cprt/reportmng/list.do | POST | 화면 진입(GET/POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchStageCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtReportMngList | CprtReportMngController.list (GenericController) | 목록 조회 |
| 2 | CPW_020202_01 | /cprt/reportmng/search.do | POST | 화면 진입(GET/POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchStageCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtReportMngList | CprtReportMngController.list (GenericController) | 목록 조회 |
| 3 | CPW_020202_01 | /cprt/reportmng/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CprtReportMngController.exceldown | 엑셀 다운로드 |
| 4 | CPW_020202_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPW_020202_01 | /cprt/reportmng/view.do | POST | form submit(POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchStageCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtReportMngView | CprtReportMngController.view | 상세 조회 |
| 6 | CPW_020202_02 | /cprt/reportmng/view.do | POST | 화면 진입(GET/POST) | submitSttusCdId, addTyCdId, deptId | ModelAndView → CprtReportMngView | CprtReportMngController.view | 상세 조회 |
| 7 | CPW_020202_02 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 8 | CPW_020202_02 | /cprt/reportmng/search.do | POST | 스크립트 처리 | - | ModelAndView → CprtReportMngList | CprtReportMngController.list (GenericController) | 목록 조회 |
| 9 | CPW_020202_02 | /cprt/reportmng/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CprtReportMngController.exceldown | 엑셀 다운로드 |
| 10 | CPW_020202_02 | /cprt/rcept/updateStage.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprtRceptController.updateStage | 접수문서 이행단계수정 |
| 11 | CPW_020202_02 | /cprt/reportmng/popupView.do | POST | 스크립트 처리(URL 참조) | submitSttusCdId, addTyCdId, deptId | ModelAndView → CprtReportPopupView | CprtReportMngController.popupView | 처리(popupView) |
| 12 | CPW_020202_02 | /cprt/reportmng/ajaxTrsmSend.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprtReportMngController.ajaxTrsmSend | 이행조치 계획관리 알림 |
| 13 | CPW_020202_02 | /cprt/reportmng/ajaxUpdateSttus.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprtReportMngController.ajaxUpdateSttus (GenericController) | 비동기 상태 변경 |
| 14 | CPW_020202_02 | /cprt/rceptdept/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprtRceptDeptController.ajaxDelete (GenericController) | 비동기 삭제 |
| 15 | CPW_020202_02 | /cprt/rceptdept/ajaxSave.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprtRceptDeptController.ajaxSave (GenericController) | 비동기 저장 |
| 16 | CPW_020202_03 | /cprt/reportmng/popupView.do | POST | 화면 진입(GET/POST) | reportSj, reportCn, unityId, confmOpn, confmOpn, confmDt, confmUserNm | ModelAndView → CprtReportPopupView | CprtReportMngController.popupView | 처리(popupView) |
| 17 | CPW_020202_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 18 | CPW_020202_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 19 | CPW_020202_03 | /cprt/reportmng/ajaxUpdateSttus.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprtReportMngController.ajaxUpdateSttus (GenericController) | 비동기 상태 변경 |
| 20 | CPW_020202_04 | /cprt/rcept/list.do | POST | 화면 진입(GET/POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchSttusCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtRceptList | CprtRceptController.list (GenericController) | 목록 조회 |
| 21 | CPW_020202_04 | /cprt/rcept/search.do | POST | 화면 진입(GET/POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchSttusCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtRceptList | CprtRceptController.list (GenericController) | 목록 조회 |
| 22 | CPW_020202_04 | /cprt/rcept/regist.do | POST | form submit(POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchSttusCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtRceptRegist | CprtRceptController.regist (GenericController) | 등록 화면 |
| 23 | CPW_020202_04 | /cprt/rcept/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CprtRceptController.exceldown | 엑셀 다운로드 |
| 24 | CPW_020202_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 25 | CPW_020202_04 | /cprt/rcept/view.do | POST | form submit(POST) | srchDocSeCdId, srchSndngInsttCdId, srchRequestTyCdId, srchSttusCdId, srchBgnde, srchEndde, srchTy, srchWrd | ModelAndView → CprtRceptView | CprtRceptController.view (GenericController) | 상세 조회 |
| 26 | CPW_020202_05 | /cprt/rcept/regist.do | POST | 화면 진입(GET/POST) | rceptNo, requestTyCdId, docSeCdId, rceptTyCdId, sndngInsttCdId, sndngDept, sndngDocNo, rceptDe 외 13 | ModelAndView → CprtRceptRegist | CprtRceptController.regist (GenericController) | 등록 화면 |
| 27 | CPW_020202_05 | /cprt/rcept/modify.do | POST | 화면 진입(GET/POST) | rceptNo, requestTyCdId, docSeCdId, rceptTyCdId, sndngInsttCdId, sndngDept, sndngDocNo, rceptDe 외 13 | ModelAndView → CprtRceptRegist | CprtRceptController.modify (GenericController) | 수정 화면 |
| 28 | CPW_020202_05 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 29 | CPW_020202_05 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 30 | CPW_020202_05 | /cprt/rcept/list.do | POST | form submit(POST) | rceptNo, requestTyCdId, docSeCdId, rceptTyCdId, sndngInsttCdId, sndngDept, sndngDocNo, rceptDe 외 13 | ModelAndView → CprtRceptList | CprtRceptController.list (GenericController) | 목록 조회 |
| 31 | CPW_020202_05 | /cprt/rcept/delete.do | POST | confirm 후 form submit(POST) | rceptNo, requestTyCdId, docSeCdId, rceptTyCdId, sndngInsttCdId, sndngDept, sndngDocNo, rceptDe 외 13 | 리다이렉트(PRG) | CprtRceptController.delete (GenericController) | 삭제 처리 |
| 32 | CPW_020202_05 | /cprt/rcept/insert.do | POST | form submit(POST) | rceptNo, requestTyCdId, docSeCdId, rceptTyCdId, sndngInsttCdId, sndngDept, sndngDocNo, rceptDe 외 13 | 리다이렉트(PRG) | CprtRceptController.insert (GenericController) | 등록 처리 |
| 33 | CPW_020202_05 | /cprt/rcept/update.do | POST | form submit(POST) | rceptNo, requestTyCdId, docSeCdId, rceptTyCdId, sndngInsttCdId, sndngDept, sndngDocNo, rceptDe 외 13 | 리다이렉트(PRG) | CprtRceptController.update (GenericController) | 수정 처리 |
| 34 | CPW_020202_06 | /cprt/rcept/view.do | POST | 화면 진입(GET/POST) | rceptNo, requestTyCdNm, docSeCdNm, rceptTyCdNm, sndngInsttCdNm, sndngDept, sndngDocNo, rceptDe 외 11 | ModelAndView → CprtRceptView | CprtRceptController.view (GenericController) | 상세 조회 |
| 35 | CPW_020202_06 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 36 | CPW_020202_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 37 | CPW_020202_06 | /cprt/rcept/search.do | POST | 스크립트 처리 | - | ModelAndView → CprtRceptList | CprtRceptController.list (GenericController) | 목록 조회 |
| 38 | CPW_020202_06 | /cprt/rcept/regist.do | POST | form submit(POST) | rceptNo, requestTyCdNm, docSeCdNm, rceptTyCdNm, sndngInsttCdNm, sndngDept, sndngDocNo, rceptDe 외 11 | ModelAndView → CprtRceptRegist | CprtRceptController.regist (GenericController) | 등록 화면 |
| 39 | CPW_020202_06 | /cprt/rcept/modify.do | POST | form submit(POST) | rceptNo, requestTyCdNm, docSeCdNm, rceptTyCdNm, sndngInsttCdNm, sndngDept, sndngDocNo, rceptDe 외 11 | ModelAndView → CprtRceptRegist | CprtRceptController.modify (GenericController) | 수정 화면 |
| 40 | CPW_020202_06 | /cprt/rcept/delete.do | POST | confirm 후 form submit(POST) | rceptNo, requestTyCdNm, docSeCdNm, rceptTyCdNm, sndngInsttCdNm, sndngDept, sndngDocNo, rceptDe 외 11 | 리다이렉트(PRG) | CprtRceptController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_020202_01 | list | /api/cprt/reportmng | GET | ?srchDocSeCdId&srchSndngInsttCdId&srchRequestTyCdId&srchStageCdId&srchBgnde&srchEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, docSeCdNm, requestTyCdNm, sndngInsttCdNm, rceptDe, reportTmlmtDe], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_020202_01 | /cprt/reportmng/exceldown.do | /api/cprt/reportmng/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_01 | /cprt/reportmng/view.do | /api/cprt/reportmng/{rceptId} | GET | path: rceptId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | cprtReportVO | /api/cprt/reportmng/{rceptId} | GET | path: rceptId | { cprtReportVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/reportmng/search.do | /api/cprt/reportmng | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/reportmng/exceldown.do | /api/cprt/reportmng/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/rcept/updateStage.do | /api/cprt/rcept/updateStage | POST | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/reportmng/popupView.do | /api/cprt/reportmng/popupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/reportmng/ajaxTrsmSend.do | /api/cprt/reportmng/trsmSend | POST | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/reportmng/ajaxUpdateSttus.do | /api/cprt/reportmng/{rceptId}/status | PATCH | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/rceptdept/ajaxDelete.do | /api/cprt/rceptdept/{rceptId} | DELETE | path: rceptId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_02 | /cprt/rceptdept/ajaxSave.do | /api/cprt/rceptdept | POST | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_03 | cprtReportVO | /api/cprt/reportmng/popupView | GET | - | { cprtReportVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_03 | /cprt/reportmng/ajaxUpdateSttus.do | /api/cprt/reportmng/{rceptId}/status | PATCH | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_04 | list | /api/cprt/rcept | GET | ?srchDocSeCdId&srchSndngInsttCdId&srchRequestTyCdId&srchSttusCdId&srchBgnde&srchEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, docSeCdNm, requestTyCdNm, sndngInsttCdNm, reportTyCdNm, rceptDe], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_020202_04 | /cprt/rcept/regist.do | /api/cprt/rcept/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_04 | /cprt/rcept/exceldown.do | /api/cprt/rcept/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_04 | /cprt/rcept/view.do | /api/cprt/rcept/{rceptId} | GET | path: rceptId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_05 | cprtRceptVO | /api/cprt/rcept/new | GET | - | { cprtRceptVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_05 | /cprt/rcept/list.do | /api/cprt/rcept | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_05 | /cprt/rcept/delete.do | /api/cprt/rcept/{rceptDeptId} | DELETE | path: rceptDeptId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_06 | cprtRceptVO | /api/cprt/rcept/{deptIdArr} | GET | path: deptIdArr | { cprtRceptVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_06 | /cprt/rcept/search.do | /api/cprt/rcept | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_020202_06 | /cprt/rcept/regist.do | /api/cprt/rcept/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_002 | 감독기관대응 문서구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_002 | React Query, 세션 동안 유지 |
| CPW_004 | 감독기관대응 발송기관 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_004 | React Query, 세션 동안 유지 |
| CPW_006 | 감독기관대응 요청유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_006 | React Query, 세션 동안 유지 |
| CPW_007 | 감독기관대응 이행단계 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_007 | React Query, 세션 동안 유지 |
| COM_012 | 제출상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_012 | React Query, 세션 동안 유지 |
| CPW_008;1 | (그룹명 확인 필요) | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_008;1 | React Query, 세션 동안 유지 |
| CPW_007 | 감독기관대응 이행단계 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_007 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_012 | 제출상태 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_012 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_008 | 감독기관대응 이행부서 추가타입 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_008 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_023 | 업무상태[7단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_023 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |
| CPW_003 | 감독기관대응 접수유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_003 | React Query, 세션 동안 유지 |
| CPW_005 | 감독기관대응 보고유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_005 | React Query, 세션 동안 유지 |
| CPW_001 | 감독기관대응 대응유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_001 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_020202_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_020202_02 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_020202_02 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_020202_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_020202_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_020202_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_020202_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPW_020202_01 | CPW_020202_02 | CPW_020202_03 | CPW_020202_04 | CPW_020202_05 | CPW_020202_06 | 비고 |
|---|---|---|---|---|---|---|---|---|
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R | R | R |  |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 | R | R | R | R | R | R |  |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 | R | R | R | R | R | R |  |
| TB_CPRT_RCEPT | 접수문서 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPRT_RCEPT_DEPT | 이행요청부서 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPRT_RCEPT_DOC | 접수문서 문서 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPRT_RCEPT_ITEM | 이행요청항목 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPRT_REPORT | 이행조치보고 | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |  |
| TB_CPRT_REPORT_ITEM | 이행조치보고 항목 | R | R | R |  |  |  |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_020202_01 | CprtReportMngController | CprtReportMngServiceImpl | CprtReportMngMapper | cprt/report/CprtReportMngMapper.xml |
| CPW_020202_01 | CprtReportMngController | CprtReportMngServiceImpl | CprtReportMapper | cprt/report/CprtReportMapper.xml |
| CPW_020202_02 | CprtReportMngController | CprtReportMngServiceImpl | CprtReportMngMapper | cprt/report/CprtReportMngMapper.xml |
| CPW_020202_02 | CprtReportMngController | CprtReportMngServiceImpl | CprtReportMapper | cprt/report/CprtReportMapper.xml |
| CPW_020202_03 | CprtReportMngController | CprtReportMngServiceImpl | CprtReportMngMapper | cprt/report/CprtReportMngMapper.xml |
| CPW_020202_03 | CprtReportMngController | CprtReportMngServiceImpl | CprtReportMapper | cprt/report/CprtReportMapper.xml |
| CPW_020202_04 | CprtRceptController | CprtRceptServiceImpl | CprtRceptMapper | cprt/rcept/CprtRceptMapper.xml |
| CPW_020202_04 | CprtRceptController | CprtRceptServiceImpl | CprtRceptItemMapper | cprt/rcept/CprtRceptItemMapper.xml |
| CPW_020202_04 | CprtRceptController | CprtRceptServiceImpl | CprtRceptDeptMapper | cprt/rcept/CprtRceptDeptMapper.xml |
| CPW_020202_05 | CprtRceptController | CprtRceptServiceImpl | CprtRceptMapper | cprt/rcept/CprtRceptMapper.xml |
| CPW_020202_05 | CprtRceptController | CprtRceptServiceImpl | CprtRceptItemMapper | cprt/rcept/CprtRceptItemMapper.xml |
| CPW_020202_05 | CprtRceptController | CprtRceptServiceImpl | CprtRceptDeptMapper | cprt/rcept/CprtRceptDeptMapper.xml |
| CPW_020202_06 | CprtRceptController | CprtRceptServiceImpl | CprtRceptMapper | cprt/rcept/CprtRceptMapper.xml |
| CPW_020202_06 | CprtRceptController | CprtRceptServiceImpl | CprtRceptItemMapper | cprt/rcept/CprtRceptItemMapper.xml |
| CPW_020202_06 | CprtRceptController | CprtRceptServiceImpl | CprtRceptDeptMapper | cprt/rcept/CprtRceptDeptMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cprt/reportmng | GET | CprtReportMngController.list → CprtReportMngServiceImpl → CprtReportMngMapper | ?srchDocSeCdId&srchSndngInsttCdId&srchRequestTyCdId&srchStageCdId&srchBgnde&srchEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, docSeCdNm, requestTyCdNm, sndngInsttCdNm, rceptDe, reportTmlmtDe], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/reportmng/excel | GET | CprtReportMngController.exceldown → CprtReportMngServiceImpl → CprtReportMngMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/reportmng/{rceptId} | GET | CprtReportMngController.view → CprtReportMngServiceImpl → CprtReportMngMapper | path: rceptId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept/updateStage | POST | CprtRceptController.updateStage → CprtRceptServiceImpl → CprtRceptMapper | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/reportmng/popupView | GET | CprtReportMngController.popupView → CprtReportMngServiceImpl → CprtReportMngMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/reportmng/trsmSend | POST | CprtReportMngController.ajaxTrsmSend → CprtReportMngServiceImpl → CprtReportMngMapper | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/reportmng/{rceptId}/status | PATCH | CprtReportMngController.ajaxUpdateSttus → CprtReportMngServiceImpl → CprtReportMngMapper | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rceptdept/{rceptId} | DELETE | CprtRceptDeptController.ajaxDelete → CprtRceptDeptServiceImpl → CprtRceptDeptMapper | path: rceptId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rceptdept | POST | CprtRceptDeptController.ajaxSave → CprtRceptDeptServiceImpl → CprtRceptDeptMapper | body: CprtReportVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept | GET | CprtRceptController.list → CprtRceptServiceImpl → CprtRceptMapper | ?srchDocSeCdId&srchSndngInsttCdId&srchRequestTyCdId&srchSttusCdId&srchBgnde&srchEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, docSeCdNm, requestTyCdNm, sndngInsttCdNm, reportTyCdNm, rceptDe], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept/new | GET | CprtRceptController.regist → CprtRceptServiceImpl → CprtRceptMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept/excel | GET | CprtRceptController.exceldown → CprtRceptServiceImpl → CprtRceptMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept/{rceptId} | GET | CprtRceptController.view → CprtRceptServiceImpl → CprtRceptMapper | path: rceptId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept/{rceptDeptId} | DELETE | CprtRceptController.delete → CprtRceptServiceImpl → CprtRceptMapper | path: rceptDeptId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprt/rcept/{deptIdArr} | GET | CprtRceptController.view → CprtRceptServiceImpl → CprtRceptMapper | path: deptIdArr | { cprtRceptVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_020202_02 | 조건부 표시: stageFlag 일 때 [알림] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/report/CprtReportMngView.jsp:L151 |
| BR-002 | CPW_020202_02 | 조건부 표시: stageFlag 일 때 [부서추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/report/CprtReportMngView.jsp:L152 |
| BR-003 | CPW_020202_02 | 조건부 표시: stageFlag 일 때 [일괄승인] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/report/CprtReportMngView.jsp:L153 |
| BR-004 | CPW_020202_02 | 조건부 표시: stageFlag 일 때 [보고완료] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/report/CprtReportMngView.jsp:L154 |
| BR-005 | CPW_020202_03 | 업무 상태(코드)에 따른 표시 분기: ivo.srchPage == 'M' && cprtReportVO.sttusCdId == 'COM_023_005'(승인요청) 일 때 [반려] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/report/CprtReportPopupView.jsp:L63 |
| BR-006 | CPW_020202_03 | 업무 상태(코드)에 따른 표시 분기: ivo.srchPage == 'M' && cprtReportVO.sttusCdId == 'COM_023_005'(승인요청) 일 때 [승인] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/report/CprtReportPopupView.jsp:L64 |
| BR-007 | CPW_020202_05 | 데이터 존재 여부에 따른 표시: !empty cprtRceptVO.rceptId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L194 |
| BR-008 | CPW_020202_06 | 조건부 표시: cprtRceptVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/rcept/CprtRceptView.jsp:L127 |
| BR-009 | CPW_020202_06 | 조건부 표시: cprtRceptVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprt/rcept/CprtRceptView.jsp:L128 |
| BR-010 | 전 화면 | deleteRceptCom() — 삭제 : 요청사항, 이행부서 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L76 |
| BR-011 | 전 화면 | insertRceptItem() — 이행항목 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L82 |
| BR-012 | 전 화면 | insertRceptDept() — 이행부서 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L97 |
| BR-013 | 전 화면 | insertDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L112 |
| BR-014 | 전 화면 | updateStage() — 이행단계 수정 [코드: CPW_007_003(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L130 |
| BR-015 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L156 |
| BR-016 | 전 화면 | rceptStatsList() — 접수문서 통계 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtRceptServiceImpl.java:L229 |
| BR-017 | 전 화면 | listStats() — 이행조치 계획보고 현황 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtReportMngServiceImpl.java:L37 |
| BR-018 | 전 화면 | trsmSend() — 알림 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprtReportMngServiceImpl.java:L73 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| totalCnt != comptCnt | 스크립트 검증 | 미제출된 대상이 존재합니다. | JS | Zod refine / 서버 검증 | cprt/report/CprtReportMngView.jsp:L238 |
| !getCheckboxAt("trsmArr") | 스크립트 검증 | 알림 대상을 선택하세요. | JS | Zod refine / 서버 검증 | cprt/report/CprtReportMngView.jsp:L268 |
| !getCheckboxAt("confmArr") | 스크립트 검증 | 승인 대상을 선택하세요. | JS | Zod refine / 서버 검증 | cprt/report/CprtReportMngView.jsp:L291 |
| sttusCdId == "COM_023_006"){ if($("#confmOpn").val() == "" | 스크립트 검증 | 검토의견을 입력해주세요. | JS | Zod refine / 서버 검증 | cprt/report/CprtReportPopupView.jsp:L111 |
| 요청유형(requestTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L38 |
| 문서구분(docSeCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L42 |
| 접수유형(rceptTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L50 |
| 발송기관(sndngInsttCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L54 |
| 접수일자(rceptDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L62 |
| 보고유형(reportTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L70 |
| 자료회신여부(insttRplyAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L92 |
| 공개여부(othbcAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L107 |
| 문서명(docSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L119 |
| 이행사항(itemCnArr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L129 |
| 요청유형(requestTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 문서구분(docSeCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 접수유형(rceptTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 발송기관(sndngInsttCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 발송부서(sndngDept) | 최대 100 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 발송문서번호(sndngDocNo) | 최대 100 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 접수일자(rceptDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 보고유형(reportTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 접수부서(rceptDeptId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 보고기한(reportTmlmtDe) | date | Commons Validator 기본 메시지(errors.date) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 자료회신여부(insttRplyAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 기관요구일자(insttDemdDe) | date | Commons Validator 기본 메시지(errors.date) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 공개여부(othbcAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 문서명(docSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| 내용(docCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCprtRceptVO) | Zod 스키마 + 서버 @Valid | validator/cprt/rcept/CprtRcept.xml |
| sttusCheck && itemCnArr.length == 0 && itemCnArr.get(0) == null && reportTyCheck | 스크립트 검증 | 이행요청사항을 추가하세요. | JS | Zod refine / 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L281 |
| sttusCheck && deptIdArr.length == 0 && deptIdArr.get(0) == null | 스크립트 검증 | 이행부서를 추가하세요. | JS | Zod refine / 서버 검증 | cprt/rcept/CprtRceptRegist.jsp:L313 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 미제출된 대상이 존재합니다. | alert() → Toast | cprt/report/CprtReportMngView.jsp:L239 |
| MSG-002 | 확인 | 보고를 완료 하시겠습니까? | confirm() → 확인 모달 | cprt/report/CprtReportMngView.jsp:L242 |
| MSG-003 | 알림 | 제출된 정보가 없습니다. | alert() → Toast | cprt/report/CprtReportMngView.jsp:L261 |
| MSG-004 | 알림 | 알림 대상을 선택하세요. | alert() → Toast | cprt/report/CprtReportMngView.jsp:L269 |
| MSG-005 | 확인 | 알림 전송하시겠습니까? | confirm() → 확인 모달 | cprt/report/CprtReportMngView.jsp:L272 |
| MSG-006 | 알림 | 승인 대상을 선택하세요. | alert() → Toast | cprt/report/CprtReportMngView.jsp:L292 |
| MSG-007 | 확인 | 일괄 승인하시겠습니까? | confirm() → 확인 모달 | cprt/report/CprtReportMngView.jsp:L295 |
| MSG-008 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cprt/report/CprtReportMngView.jsp:L318 |
| MSG-009 | 알림 | 검토의견을 입력해주세요. | alert() → Toast | cprt/report/CprtReportPopupView.jsp:L113 |
| MSG-010 | 확인 | 승인하시겠습니까? | confirm() → 확인 모달 | cprt/report/CprtReportPopupView.jsp:L118 |
| MSG-011 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cprt/rcept/CprtRceptRegist.jsp:L273 |
| MSG-012 | 알림 | 이행요청사항을 추가하세요. | alert() → Toast | cprt/rcept/CprtRceptRegist.jsp:L282 |
| MSG-013 | 알림 | 이행부서를 추가하세요. | alert() → Toast | cprt/rcept/CprtRceptRegist.jsp:L314 |
| MSG-014 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cprt/rcept/CprtRceptRegist.jsp:L323 |
| MSG-015 | 서버 | 접수번호 (cpw.rt.rcept.rceptNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 문서구분 (cpw.rt.rcept.docSeCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 요청유형 (cpw.rt.rcept.requestTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 발송기관 (cpw.rt.rcept.sndngInsttCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 보고유형 (cpw.rt.rcept.reportTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 접수일자 (cpw.rt.rcept.rceptDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 보고기한 (cpw.rt.rcept.reportTmlmtDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 문서명 (cpw.rt.rcept.docSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 전체 (cpw.rt.result.totalCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 승인요청 (cpw.rt.result.requestCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 완료 (cpw.rt.result.comptCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 이행단계 (cpw.rt.rcept.stageCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 이행조치 계획관리 (cpw.rt.report.manage) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 이행부서 (cpw.rt.rcept.flflDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 보고 제목 (cpw.rt.report.reportSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-030 | 서버 | 이행건수 (cpw.rt.report.flflCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-031 | 서버 | 제출여부 (common.submitAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-032 | 서버 | 제출자 (common.submitUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-033 | 서버 | 제출일자 (common.submitDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-034 | 서버 | 부서추가 (cpw.rt.report.addTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-035 | 서버 | 이행조치 보고 현황 (cpw.rt.report.stats.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-036 | 서버 | 이행조치 계획보고 (cpw.rt.report.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-037 | 서버 | 전송중 실패하였습니다. (common.msg.trsm.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-038 | 서버 | 정상적으로 전송되었습니다. (common.msg.trsm.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-039 | 서버 | 등록된 부서 사용자가 없습니다. (common.msg.trsm.noUser) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-040 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-041 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-042 | 서버 | 접수유형 (cpw.rt.rcept.rceptTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-043 | 서버 | 발송부서 (cpw.rt.rcept.sndngDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-044 | 서버 | 발송문서번호 (cpw.rt.rcept.sndngDocNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-045 | 서버 | 기안자 (cpw.rt.rcept.drafter) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-046 | 서버 | 접수부서 (cpw.rt.rcept.rceptDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-047 | 서버 | 자료회신여부 (cpw.rt.rcept.insttRplyAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-048 | 서버 | 대응유형 (cpw.rt.rcept.cntrmstTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-049 | 서버 | 기관요구일자 (cpw.rt.rcept.insttDemdDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-050 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-051 | 서버 | 접수문서관리 (cpw.rt.rcept.manage) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 이행조치 계획관리 목록 (/cprt/reportmng/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020202_01 |
| 이행조치 계획관리 검색 (/cprt/reportmng/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_020202_02 |
| 이행조치 계획관리 상세조회 (/cprt/reportmng/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_020202_03 |
| 이행조치 계획관리 승인처리 (/cprt/reportmng/ajaxUpdateSttus.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020202_04 |
| 이행조치 계획관리 알림 (/cprt/reportmng/ajaxTrsmSend.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020202_05 |
| 이행조치 계획관리 엑셀다운 (/cprt/reportmng/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_020202_06 |
| 접수문서 이행단계수정 (/cprt/rcept/updateStage.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020201_09 |
| 대상부서 ajax저장 (/cprt/rceptdept/ajaxSave.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_020201_21 |
| 대상부서 ajax삭제 (/cprt/rceptdept/ajaxDelete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_020201_22 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 108곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: rceptId, excelTypCd, deptId, sttusCdId, rceptDeptId, rceptDeptBgnde, deptIdArr, deptBgndeArr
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
| CPW_020202_01 | /cprt/reportmng/list.do, /cprt/reportmng/search.do | /cprt/reportmng | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020202_02 | /cprt/reportmng/view.do | /cprt/reportmng/:rceptId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020202_03 | /cprt/reportmng/popupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_020202_04 | /cprt/rcept/list.do, /cprt/rcept/search.do | /cprt/rcept | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020202_05 | /cprt/rcept/regist.do, /cprt/rcept/modify.do | /cprt/rcept/new , /cprt/rcept/:rceptDeptId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_020202_06 | /cprt/rcept/view.do | /cprt/rcept/:deptIdArr | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_020202_01, CPW_020202_02, CPW_020202_04 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_020202_01, CPW_020202_02, CPW_020202_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_020202_01, CPW_020202_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_020202_01, CPW_020202_02, CPW_020202_03, CPW_020202_04, CPW_020202_05, CPW_020202_06 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_020202_01, CPW_020202_02, CPW_020202_04, CPW_020202_05 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_020202_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_020202_02, CPW_020202_03, CPW_020202_05, CPW_020202_06 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPW_020202_02, CPW_020202_05 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_020202_05 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_020202_02, CPW_020202_03, CPW_020202_06 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPW_020202_03, CPW_020202_05, CPW_020202_06 |  |
| 업무 | <CprtReportMngList /> | cprt/report/CprtReportMngList.jsp | CPW_020202_01 | 목록 |
| 업무 | <CprtReportMngView /> | cprt/report/CprtReportMngView.jsp | CPW_020202_02 | 상세 |
| 업무 | <CprtReportPopupView /> | cprt/report/CprtReportPopupView.jsp | CPW_020202_03 | 팝업 |
| 업무 | <CprtRceptList /> | cprt/rcept/CprtRceptList.jsp | CPW_020202_04 | 목록 |
| 업무 | <CprtRceptRegist /> | cprt/rcept/CprtRceptRegist.jsp | CPW_020202_05 | 등록·수정 |
| 업무 | <CprtRceptView /> | cprt/rcept/CprtRceptView.jsp | CPW_020202_06 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_020202_01, CPW_020202_02, CPW_020202_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_020202_01, CPW_020202_02, CPW_020202_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_020202_03 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_020202_02, CPW_020202_03 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPW_020202_02, CPW_020202_03, CPW_020202_05, CPW_020202_06 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPW_020202_05 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-006 | 전자결재(결재선·상신·결재 후처리 sanctnAfterCall) 연계 누락 | 상 | 중 | 결재 공통 모듈 선행 전환, 결재 상태별 시나리오 테스트 |  |
| RSK-007 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_020202_01, CPW_020202_02, CPW_020202_03, CPW_020202_04, CPW_020202_05, CPW_020202_06 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_020202_01 | REQ-FN-CPW_020202_01-001 — 검색 조건(문서구분, 발송기관, 요청유형, 이행단계, 접수일자, ~, 검색구분, 검색어)으로 이행조치 계획관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_01 | REQ-FN-CPW_020202_01-002 — '검색 결과 총 n 건' 목록에 접수번호, 문서구분, 요청유형, 발송기관, 접수일자, 보고기한, 문서명, 전체, 승인요청, 완료, 이행단계 컬럼을 표시해야 한다 (정렬: 접수번호, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_01 | REQ-FN-CPW_020202_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cprt/reportmng/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_01 | REQ-FN-CPW_020202_01-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprt/reportmng/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_01 | REQ-FN-CPW_020202_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_01 | REQ-SC-CPW_020202_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_01 | REQ-FN-CPW_020202_01-009 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-001 — 검색 조건(제출여부, 부서추가, 이행부서)으로 이행조치 계획관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-002 — '표 #1' 목록에 승인, 알림, 이행부서, 보고 제목, 이행건수, 제출여부, 제출자, 제출일자, 부서추가, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-003 — [상세보기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cprt/reportmng/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-005 — [검색] 기능을 제공해야 한다 — 상세 조회 (/cprt/reportmng/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprt/reportmng/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-007 — [알림] 기능을 제공해야 한다 — 이행조치 계획관리 알림 (/cprt/reportmng/ajaxTrsmSend.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-008 — [부서추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-009 — [일괄승인] 기능을 제공해야 한다 — 비동기 상태 변경, 상세 조회 (/cprt/reportmng/ajaxUpdateSttus.do, /cprt/reportmng/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-010 — [보고완료] 기능을 제공해야 한다 — 접수문서 이행단계수정, 상세 조회 (/cprt/rcept/updateStage.do, /cprt/reportmng/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-011 — [승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-012 — [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-013 — 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-BR-CPW_020202_02-018 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-SC-CPW_020202_02-019 — 버튼유형(COM_020) 권한에 따라 [상세보기, 목록, 검색, 엑셀다운, 알림, 부서추가, 일괄승인, 보고완료, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-020 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_02 | REQ-FN-CPW_020202_02-021 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-FN-CPW_020202_03-001 — 보고 제목, 내용, 파일첨부, 의견, 의견, 승인일시, 승인자 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-FN-CPW_020202_03-002 — 적용여부, 완료여부, 담당자, 완료(예정)일, 이행사항, 이행내용 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-FN-CPW_020202_03-003 — [반려] 기능을 제공해야 한다 — 비동기 상태 변경 (/cprt/reportmng/ajaxUpdateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-FN-CPW_020202_03-004 — [승인] 기능을 제공해야 한다 — 비동기 상태 변경 (/cprt/reportmng/ajaxUpdateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-BR-CPW_020202_03-009 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-SC-CPW_020202_03-010 — 버튼유형(COM_020) 권한에 따라 [반려, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-FN-CPW_020202_03-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_03 | REQ-FN-CPW_020202_03-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-001 — 검색 조건(문서구분, 발송기관, 요청유형, 상태, 접수일자, ~, 검색구분, 검색어)으로 이행조치 계획관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-002 — '검색 결과 총 n 건' 목록에 접수번호, 문서구분, 요청유형, 발송기관, 보고유형, 접수일자, 보고기한, 문서명, 자료회신여부, 기안자, 상태 컬럼을 표시해야 한다 (정렬: 접수 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cprt/rcept/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprt/rcept/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprt/rcept/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-SC-CPW_020202_04-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_04 | REQ-FN-CPW_020202_04-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-001 — 접수번호, 요청유형, 문서구분, 접수유형, 발송기관, 발송부서, 발송문서번호, 접수일자, 보고유형, 접수부서, 보고기한, 자료회신여부, 대응유형, 기관요구일자, 공개여부, 문서명, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-002 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-003 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-004 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cprt/rcept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-006 — [임시저장] 기능을 제공해야 한다 — 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/dept/list.do, /cprt/rcept/insert.do, /cprt/rcept/ | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-007 — [결재요청] 기능을 제공해야 한다 — 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/dept/list.do, /cprt/rcept/insert.do, /cprt/rcept/ | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-008 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprt/rcept/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-BR-CPW_020202_05-011 — 필수 항목(요청유형, 문서구분, 접수유형, 발송기관, 접수일자, 보고유형, 자료회신여부, 공개여부, 문서명, 이행사항) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-SC-CPW_020202_05-012 — 버튼유형(COM_020) 권한에 따라 [검색, 추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-013 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_05 | REQ-FN-CPW_020202_05-014 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-001 — 접수번호, 요청유형, 문서구분, 접수유형, 발송기관, 발송부서, 발송문서번호, 접수일자, 보고유형, 접수부서, 보고기한, 자료회신여부, 대응유형, 기관요구일자, 공개여부, 문서명, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cprt/rcept/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprt/rcept/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cprt/rcept/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprt/rcept/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-SC-CPW_020202_06-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_020202_06 | REQ-FN-CPW_020202_06-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
