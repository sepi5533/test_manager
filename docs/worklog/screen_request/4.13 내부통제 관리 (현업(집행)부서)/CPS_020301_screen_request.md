# JSP → React 전환 요구사항 정의서 — CPS_020301 심의 요청

> 근거: `blueit/docs/screen_analize.pdf` 4.13 내부통제 관리(현업(집행)부서) No.127 · 메뉴 ID CPS_020301 · 진입 URL `/cpad/requst/list.do`  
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
| 포함 범위 | CPS_020301 메뉴(내부통제 관리 > 광고선전물 심의 > 심의 요청) 화면 JSP 3본: CpadRequstList, CpadRequstRegist, CpadRequstView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 광고 종류 | 공통코드 CPW_113 — 인쇄물광고(안내장,제안서), 인쇄물광고(리플렛), 인쇄물광고(상품설명서), 온라인광고, 방송광고, 홈쇼핑 판매광고, 간행물광고, 게시물광고, 리크루팅 광고, 교육용 자료, 기타 |
| 광고심의 단계 | 공통코드 CPW_118 — 심의요청, 검수, 준법검토, 최종완료 |
| 광고심의 상태 | 공통코드 CPW_120 — 작성, 회수, 진행, 반려, 검수진행, 검수완료, 승인요청, 승인반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_020301_01 | 심의 요청 목록 | 내부통제 관리 > 광고선전물 심의 > 심의 요청 | /WEB-INF/jsp/cpad/requst/CpadRequstList.jsp | /cpad/requst/list.do, /cpad/requst/search.do | CpadRequstController.list(), CpadRequstController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_020301_02 | 심의 요청 등록/수정 | 내부통제 관리 > 광고선전물 심의 > 심의 요청 | /WEB-INF/jsp/cpad/requst/CpadRequstRegist.jsp | /cpad/requst/regist.do, /cpad/requst/modify.do | CpadRequstController.regist(), CpadRequstController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPS_020301_03 | 심의 요청 상세 | 내부통제 관리 > 광고선전물 심의 > 심의 요청 | /WEB-INF/jsp/cpad/requst/CpadRequstView.jsp | /cpad/requst/view.do | CpadRequstController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPS_020301_01] 심의 요청 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020301_01 / 심의 요청 목록 |
| JSP 경로 | /WEB-INF/jsp/cpad/requst/CpadRequstList.jsp (135 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpad/requst/list.do); CpadRequstController.list → /cpad/requst/list.do; CpadRequstController.list → /cpad/requst/search.do |
| 호출 파라미터 | advrtsDlbrtId |
| 화면 목적 | 현업(집행)부서 담당자가 심의 요청 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 종류, 유형, 협회심의여부, 의뢰일자, ~, 단계, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 9개 · 조회 시 goAction/ajax 호출 | cpad/requst/CpadRequstList.jsp:L8-L66 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(9개 컬럼), 페이징 | 행 클릭: fn_view('${r.advrtsDlbrtId}', '${r.stageCdId}'); | cpad/requst/CpadRequstList.jsp:L75-L118 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpad/requst/CpadRequstList.jsp:L119 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/requst/CpadRequstList.jsp:L60-L70 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 종류 | srchKndCdId | 선택(콤보) | N | 전체 | - | ${cpadRequstVO.srchKndCdId} | 공통코드 CPW_113(광고 종류) | 검색 조건 · L12 |
| 2 | 유형 | srchTyCdId | 선택(콤보) | N | - | - | ${cpadRequstVO.srchTyCdId} | 공통코드 Y;1(코드) | 검색 조건 · L16 |
| 3 | 협회심의여부 | srchAsocDlbrtAt | 선택(콤보) | N | 전체 | - | ${cpadRequstVO.srchAsocDlbrtAt} | 고정 옵션 | 검색 조건 · L20 |
| 4 | 의뢰일자 | srchBgnde | 날짜 | N | - | date | ${cpadRequstVO.srchBgnde} | - | 검색 조건 · L29 |
| 5 | ~ | srchEndde | 날짜 | N | - | date | ${cpadRequstVO.srchEndde} | - | 검색 조건 · L35 |
| 6 | 단계 | srchStageCdId | 선택(콤보) | N | 전체 | - | ${cpadRequstVO.srchStageCdId} | 공통코드 CPW_118(광고심의 단계) | 검색 조건 · L42 |
| 7 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpadRequstVO.srchSttusCdId} | 공통코드 CPW_120(광고심의 상태) | 검색 조건 · L46 |
| 8 | 검색구분 | srchTy | 선택(콤보) | N | 광고명칭 | - | ${cpadRequstVO.srchTy} | 고정 옵션 | 검색 조건 · L50 |
| 9 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpadRequstVO.srchWrd} | - | 검색 조건 · L57 |
| 10 | 접수번호 | rceptNo | 출력(그리드) | - | - | - | ${list[].rceptNo} | - | 목록 표 #1 L75 · 정렬키 RCEPT_NO |
| 11 | 종류 | kndCdNm | 출력(그리드) | - | - | - | ${list[].kndCdNm} | - | 목록 표 #1 L75 · 정렬키 KND_CD_ID |
| 12 | 광고명칭 | advrtsNm | 출력(그리드) | - | - | - | ${list[].advrtsNm} | - | 목록 표 #1 L75 · 정렬키 ADVRTS_NM |
| 13 | 의뢰일자 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L75 · 정렬키 UPD_DT |
| 14 | 의뢰자 | clientNm | 출력(그리드) | - | - | - | ${list[].clientNm} | - | 목록 표 #1 L75 · 정렬키 CLIENT_NM |
| 15 | 협회심의여부 | asocDlbrtAtNm | 출력(그리드) | - | - | - | ${list[].asocDlbrtAtNm} | - | 목록 표 #1 L75 · 정렬키 ASOC_DLBRT_AT_NM |
| 16 | 심의필번호 | dlbrtNo | 출력(그리드) | - | - | - | ${list[].dlbrtNo} | - | 목록 표 #1 L75 · 정렬키 DLBRT_NO |
| 17 | 단계 | stageCdNm | 출력(그리드) | - | - | - | ${list[].stageCdNm} | - | 목록 표 #1 L75 · 정렬키 STAGE_CD_ID |
| 18 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L75 · 정렬키 STTUS_CD_ID |
| 19 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadRequstVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpad/requst/search.do / goAction | 페이지 새로고침(목록 재조회) | cpad/requst/CpadRequstList.jsp:L60 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpad/requst/regist.do / goAction | 페이지 이동(새로고침) | cpad/requst/CpadRequstList.jsp:L69 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpad/requst/exceldown.do / goAction | 엑셀 파일 다운로드 | cpad/requst/CpadRequstList.jsp:L70 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpad/requst/view.do / fn_view | 페이지 이동(새로고침) | cpad/requst/CpadRequstList.jsp:L75 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L104 |
| <spring:message> | 다국어 메시지 키 27건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpadRequstVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (advrtsDlbrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchKndCdId" queryKey="selectCodeList" paramVal="CPW_113"> | 공통코드 CPW_113(광고 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_113" /> + /api/codes/CPW_113 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTyCdId" queryKey="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" paramVal="Y;1"> | 공통 조회(com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" /> + 참조 데이터 API | L16 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchStageCdId" queryKey="selectCodeList" paramVal="CPW_118"> | 공통코드 CPW_118(광고심의 단계) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_118" /> + /api/codes/CPW_118 | L42 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_120"> | 공통코드 CPW_120(광고심의 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_120" /> + /api/codes/CPW_120 | L46 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L119 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L60 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L119 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L92 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L29 |

화면 스크립트 함수: `fn_view()` L126

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadRequstRegist (/cpad/requst/regist.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpad/requst/exceldown.do) | 호출 | advrtsDlbrtId | 파일 다운로드 | React: Blob 다운로드 |
| CpadRequstView (/cpad/requst/view.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadRequstAcptncView (/cpad/requst/acptncView.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020301_01-001 | FN | 검색 조건(종류, 유형, 협회심의여부, 의뢰일자, ~, 단계, 상태, 검색구분, 검색어)으로 심의 요청 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_020301_01-002 | FN | '검색 결과 총 n 건' 목록에 접수번호, 종류, 광고명칭, 의뢰일자, 의뢰자, 협회심의여부, 심의필번호, 단계, 상태 컬럼을 표시해야 한다 (정렬: 접수번호, 종류, 광고명칭, 의뢰일자, 의뢰자, 협회심의여부, 심의필번호, 단계, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020301_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_020301_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpad/requst/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_020301_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpad/requst/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_020301_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_020301_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_020301_01-008 | DT | 화면에서 사용하는 서버 요청 7건(/cpad/requst/list.do, /cpad/requst/search.do, /cpad/requst/regist.do, /cpad/requst/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_020301_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020301_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_020301_02] 심의 요청 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020301_02 / 심의 요청 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpad/requst/CpadRequstRegist.jsp (429 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpadRequstController.regist → /cpad/requst/regist.do; CpadRequstController.modify → /cpad/requst/modify.do |
| 호출 파라미터 | advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr |
| 화면 목적 | 현업(집행)부서 담당자가 심의 요청 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cpad/requst/CpadRequstRegist.jsp:L23-L145 |
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cpad/requst/CpadRequstRegist.jsp:L163-L192 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpad/requst/CpadRequstRegist.jsp:L16 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpad/requst/CpadRequstRegist.jsp:L151 |
| 버튼 영역 | 추가, ', '');" class="btn btn-default type3">검색, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/requst/CpadRequstRegist.jsp:L89-L215 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서 | lwDeptId | 출력(그리드) | - | - | - | ${dptList[].lwDeptId} | - | 목록 표 #1 L23 |
| 2 | 담당자 | lwDeptId | 출력(그리드) | - | - | - | ${dptList[].lwDeptId} | - | 목록 표 #1 L23 |
| 3 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L23 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L23 |
| 5 | 규정항목 | sehighChkiemCn | 출력(그리드) | - | - | - | ${clist[].sehighChkiemCn} | - | 목록 표 #2 L163 |
| 6 | 구분 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #2 L163 |
| 7 | 항목명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L163 |
| 8 | 결과 | typeString | 출력(그리드) | - | - | - | ${clist[].typeString} | - | 목록 표 #2 L163 |
| 9 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadRequstVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L10 |
| 10 | beforeAdvrtsDlbrtId | beforeAdvrtsDlbrtId | hidden | - | - | - | ${cpadRequstVO.beforeAdvrtsDlbrtId} | - | 화면 간 전달 값 · L11 |
| 11 | stageCdId | stageCdId | hidden | - | - | - | ${cpadRequstVO.stageCdId} | - | 화면 간 전달 값 · L12 |
| 12 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpadRequstVO.sttusCdId} | - | 화면 간 전달 값 · L13 |
| 13 | clientId | clientId | hidden | - | - | - | ${cpadRequstVO.clientId} | - | 화면 간 전달 값 · L33 |
| 14 | clientBgnde | clientBgnde | hidden | - | - | - | ${cpadRequstVO.clientBgnde} | - | 화면 간 전달 값 · L34 |
| 15 | clientDeptId | clientDeptId | hidden | - | - | - | ${cpadRequstVO.clientDeptId} | - | 화면 간 전달 값 · L39 |
| 16 | clientDeptBgnde | clientDeptBgnde | hidden | - | - | - | ${cpadRequstVO.clientDeptBgnde} | - | 화면 간 전달 값 · L40 |
| 17 | acptncDeptIdArr | acptncDeptIdArr | hidden | - | - | - | ${cpadRequstVO.acptncDeptIdArr} | - | 화면 간 전달 값 · L111 |
| 18 | chargerIdArr | chargerIdArr | hidden | - | - | - | ${cpadRequstVO.chargerIdArr} | - | 화면 간 전달 값 · L115 |
| 19 | chargerBgndeArr | chargerBgndeArr | hidden | - | - | - | ${cpadRequstVO.chargerBgndeArr} | - | 화면 간 전달 값 · L116 |
| 20 | chkiemIdArr | chkiemIdArr | hidden | - | - | - | ${cpadRequstVO.chkiemIdArr} | - | 화면 간 전달 값 · L186 |
| 21 | resultTypeRmArr | resultTypeRmArr | hidden | - | - | - | ${cpadRequstVO.resultTypeRmArr} | - | 화면 간 전달 값 · L187 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpad/requst/CpadRequstRegist.jsp:L89 |
| 2 | ', '');" class="btn btn-default type3">검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpad/requst/CpadRequstRegist.jsp:L117 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpad/requst/list.do / goAction | 페이지 새로고침(목록 재조회) | cpad/requst/CpadRequstRegist.jsp:L195 |
| 4 | 임시저장 | click | 사용자 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /cpad/requst/insert.do, /cpad/requst/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpad/requst/CpadRequstRegist.jsp:L196, cpad/requst/CpadRequstRegist.jsp:L318 |
| 5 | 결재요청 | click | 사용자 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /cpad/requst/insert.do, /cpad/requst/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpad/requst/CpadRequstRegist.jsp:L197, cpad/requst/CpadRequstRegist.jsp:L318 |
| 6 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpad/requst/CpadRequstRegist.jsp:L215 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpadRequstVO.advrtsDlbrtId}"> | 데이터 존재 여부에 따른 표시 — empty cpadRequstVO.advrtsDlbrtId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpadRequstVO.dlbrtRqstdt}"> | 데이터 존재 여부에 따른 표시 — !empty cpadRequstVO.dlbrtRqstdt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L48 |
| JSTL <c:if> | <c:if test="${fn:length(dptList) == 0 and cpadRequstVO.lwDeptId ne ''}"> | 조건부 표시 — fn:length(dptList) == 0 and cpadRequstVO.lwDeptId ne '' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L108 |
| JSTL <c:if> | <c:if test="${!empty r.chargerId}"> | 데이터 존재 여부에 따른 표시 — !empty r.chargerId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L134 |
| JSTL <c:if> | <c:if test="${cpadRequstVO.lwDeptId ne r.acptncDeptId}"> | 조건부 표시 — cpadRequstVO.lwDeptId ne r.acptncDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L138 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="tmNowDate" value="${ sdate }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L47 |
| JSTL <c:set> | <c:set var="tmNowDate" value="${ cpadRequstVO.dlbrtRqstdt }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L48 |
| JSTL <c:forEach> | <c:forEach items="${dptList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L124 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L179 |
| <spring:message> | 다국어 메시지 키 45건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L31 |
| <form:form> | <form:form commandName="cpadRequstVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 13건 (advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="kndCdId" queryKey="selectCodeList" paramVal="CPW_113"> | 공통코드 CPW_113(광고 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_113" /> + /api/codes/CPW_113 | L52 |
| 커스텀 태그 <ct:comm> | <ct:comm id="tyCdId" queryKey="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" paramVal="Y;1"> | 공통 조회(com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList" /> + 참조 데이터 API | L60 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L16 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L151 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpadRequstVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpadRequstVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L195 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L291 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L151 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L321 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L332 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L89 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L49 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L235 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L139 |

화면 스크립트 함수: `fn_setViewDeptInfo()` L249, `fn_setOpetrInfo()` L274, `selectTarget()` L282, `ctbRowspan()` L312, `fn_save()` L318

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindUserPopup (/find/user/list.do) | 팝업 | advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpadRequstList (/cpad/requst/list.do) | 이동 | advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpad/requst/insert.do) | 처리 | advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpad/requst/update.do) | 처리 | advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 목록 조회 (/cpad/requst/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxSize, pfileAllowExtsn | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020301_02-001 | FN | '표 #1' 목록에 부서, 담당자, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020301_02-002 | FN | '표 #2' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_020301_02-003 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_020301_02-004 | FN | [', '');" class="btn btn-default type3">검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_020301_02-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_020301_02-006 | FN | [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpad/requst/insert.do, /cpad/requst/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_020301_02-007 | FN | [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpad/requst/insert.do, /cpad/requst/update.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_020301_02-008 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-UI-CPS_020301_02-009 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPS_020301_02-010 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_020301_02-011 | DT | 화면에서 사용하는 서버 요청 8건(/cpad/requst/regist.do, /cpad/requst/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_020301_02-012 | SC | 버튼유형(COM_020) 권한에 따라 [추가, ', '');" class="btn btn-default type3">검색, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020301_02-013 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_020301_02-014 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_020301_03] 심의 요청 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_020301_03 / 심의 요청 상세 |
| JSP 경로 | /WEB-INF/jsp/cpad/requst/CpadRequstView.jsp (157 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpadRequstController.view → /cpad/requst/view.do |
| 호출 파라미터 | advrtsDlbrtId |
| 화면 목적 | 현업(집행)부서 담당자가 심의 요청 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpad/requst/CpadRequstView.jsp:L15-L90 |
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cpad/requst/CpadRequstView.jsp:L106-L133 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpad/requst/CpadRequstView.jsp:L10 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpad/requst/CpadRequstView.jsp:L96 |
| 버튼 영역 | 목록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/requst/CpadRequstView.jsp:L137-L140 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서 | acptncDeptNm | 출력(그리드) | - | - | - | ${dptList[].acptncDeptNm} | - | 목록 표 #1 L15 |
| 2 | 담당자 | chargerNm | 출력(그리드) | - | - | - | ${dptList[].chargerNm} | - | 목록 표 #1 L15 |
| 3 | 비고 | advrtsRm | 출력(그리드) | - | - | - | ${dptList[].advrtsRm} | - | 목록 표 #1 L15 |
| 4 | 규정항목 | sehighChkiemCn | 출력(그리드) | - | - | - | ${clist[].sehighChkiemCn} | - | 목록 표 #2 L106 |
| 5 | 구분 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #2 L106 |
| 6 | 항목명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L106 |
| 7 | 결과 | typeDisabled | 출력(그리드) | - | - | - | ${clist[].typeDisabled} | - | 목록 표 #2 L106 |
| 8 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadRequstVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpad/requst/search.do / goSrchList | 화면 내 처리 | cpad/requst/CpadRequstView.jsp:L137 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpad/requst/modify.do / goAction | 페이지 이동(새로고침) | cpad/requst/CpadRequstView.jsp:L139 |
| 3 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpad/requst/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpad/requst/CpadRequstView.jsp:L140 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpadRequstVO.useBgnde and !empty cpadRequstVO.useEndde}"> | 데이터 존재 여부에 따른 표시 — !empty cpadRequstVO.useBgnde and !empty cpadRequstVO.useEndde | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L47 |
| JSTL <c:if> | <c:if test="${!empty r.chargerId}"> | 데이터 존재 여부에 따른 표시 — !empty r.chargerId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L85 |
| JSTL <c:if> | <c:if test="${cpadRequstVO.calBtn}"> | 조건부 표시 — cpadRequstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L138 |
| JSTL <c:forEach> | <c:forEach items="${dptList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L82 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L122 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="cpadRequstVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (advrtsDlbrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L10 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L96 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpadRequstVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpadRequstVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L139 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L140 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L147 |

화면 스크립트 함수: `ctbRowspan()` L152

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadRequstList (/cpad/requst/search.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadRequstRegist (/cpad/requst/modify.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpad/requst/delete.do) | 처리 | advrtsDlbrtId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_020301_03-001 | FN | '표 #1' 목록에 부서, 담당자, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_020301_03-002 | FN | '표 #2' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_020301_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_020301_03-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpad/requst/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_020301_03-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpad/requst/delete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPS_020301_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_020301_03-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpad/requst/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpad/requst/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_020301_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_020301_03-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_020301_03-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_020301_01 | /cpad/requst/list.do | POST | 화면 진입(GET/POST) | srchKndCdId, srchTyCdId, srchAsocDlbrtAt, srchBgnde, srchEndde, srchStageCdId, srchSttusCdId, srchTy 외 1 | ModelAndView → CpadRequstList | CpadRequstController.list (GenericController) | 목록 조회 |
| 2 | CPS_020301_01 | /cpad/requst/search.do | POST | 화면 진입(GET/POST) | srchKndCdId, srchTyCdId, srchAsocDlbrtAt, srchBgnde, srchEndde, srchStageCdId, srchSttusCdId, srchTy 외 1 | ModelAndView → CpadRequstList | CpadRequstController.list (GenericController) | 목록 조회 |
| 3 | CPS_020301_01 | /cpad/requst/regist.do | POST | form submit(POST) | srchKndCdId, srchTyCdId, srchAsocDlbrtAt, srchBgnde, srchEndde, srchStageCdId, srchSttusCdId, srchTy 외 1 | ModelAndView → CpadRequstRegist | CpadRequstController.regist | 등록 화면 |
| 4 | CPS_020301_01 | /cpad/requst/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpadRequstController.exceldown | 엑셀 다운로드 |
| 5 | CPS_020301_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPS_020301_01 | /cpad/requst/view.do | POST | form submit(POST) | srchKndCdId, srchTyCdId, srchAsocDlbrtAt, srchBgnde, srchEndde, srchStageCdId, srchSttusCdId, srchTy 외 1 | ModelAndView → CpadRequstView | CpadRequstController.view | 상세 조회 |
| 7 | CPS_020301_01 | /cpad/requst/acptncView.do | POST | form submit(POST) | srchKndCdId, srchTyCdId, srchAsocDlbrtAt, srchBgnde, srchEndde, srchStageCdId, srchSttusCdId, srchTy 외 1 | ModelAndView → CpadRequstAcptncView | CpadRequstController.acptncView | 처리(acptncView) |
| 8 | CPS_020301_02 | /cpad/requst/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpadRequstRegist | CpadRequstController.regist | 등록 화면 |
| 9 | CPS_020301_02 | /cpad/requst/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpadRequstRegist | CpadRequstController.modify | 수정 화면 |
| 10 | CPS_020301_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 11 | CPS_020301_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 12 | CPS_020301_02 | /cpad/requst/list.do | POST | form submit(POST) | - | ModelAndView → CpadRequstList | CpadRequstController.list (GenericController) | 목록 조회 |
| 13 | CPS_020301_02 | /cpad/requst/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpadRequstController.ajaxListAll | 비동기 목록 조회 |
| 14 | CPS_020301_02 | /cpad/requst/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpadRequstController.insert (GenericController) | 등록 처리 |
| 15 | CPS_020301_02 | /cpad/requst/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpadRequstController.update (GenericController) | 수정 처리 |
| 16 | CPS_020301_03 | /cpad/requst/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpadRequstView | CpadRequstController.view | 상세 조회 |
| 17 | CPS_020301_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 18 | CPS_020301_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 19 | CPS_020301_03 | /cpad/requst/search.do | POST | 스크립트 처리 | - | ModelAndView → CpadRequstList | CpadRequstController.list (GenericController) | 목록 조회 |
| 20 | CPS_020301_03 | /cpad/requst/modify.do | POST | form submit(POST) | - | ModelAndView → CpadRequstRegist | CpadRequstController.modify | 수정 화면 |
| 21 | CPS_020301_03 | /cpad/requst/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpadRequstController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_020301_01 | list | /api/cpad/requst | GET | ?srchKndCdId&srchTyCdId&srchAsocDlbrtAt&srchBgnde&srchEndde&srchStageCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, kndCdNm, advrtsNm, updDt, clientNm, asocDlbrtAtNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_020301_01 | /cpad/requst/regist.do | /api/cpad/requst/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_01 | /cpad/requst/exceldown.do | /api/cpad/requst/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_01 | /cpad/requst/view.do | /api/cpad/requst/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_01 | /cpad/requst/acptncView.do | /api/cpad/requst/acptncView | POST | body: CpadRequstVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_02 | cpadRequstVO | /api/cpad/requst/new | GET | - | { cpadRequstVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_02 | /cpad/requst/list.do | /api/cpad/requst | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_02 | /cpad/requst/update.do | /api/cpad/requst/{advrtsDlbrtId} | PUT | body: CpadRequstVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_03 | cpadRequstVO | /api/cpad/requst/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | { cpadRequstVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_020301_03 | /cpad/requst/search.do | /api/cpad/requst | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_113 | 광고 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_113 | React Query, 세션 동안 유지 |
| com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList / Y;1 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList) | /api/ref/com.tyli.cpms.cpad.chkiem.CpadChkiemMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| CPW_118 | 광고심의 단계 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_118 | React Query, 세션 동안 유지 |
| CPW_120 | 광고심의 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_120 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_020301_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_020301_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_020301_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPS_020301_01 | CPS_020301_02 | CPS_020301_03 | 비고 |
|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |
| TB_CPAD_CHKIEM | 심의 점검항목 | R | R | R |  |
| TB_CPAD_CHKIEM_TYPE | 심의 점검항목 유형 | R | R | R |  |
| TB_CPAD_DLBRT | 광고심의 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPAD_DLBRT_ACPTNC | 광고심의 요청 검수 | C, R, D | C, R, D | C, R, D |  |
| TB_CPAD_DLBRT_ACPTNC_OPN | 광고심의 요청 검수의견 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPAD_DLBRT_CHKIEM | 광고심의 요청 점검항목 | C, R, D | C, R, D | C, R, D |  |
| TB_CPAD_DLBRT_CHKIEM_TYPE | 광고심의 요청 점검항목 유형 | C, R, D | C, R, D | C, R, D |  |
| TB_CPAD_DLBRT_DCSNDTA | 광고심의 확정자료 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPAD_DLBRT_EXC_CHKIEM | 광고심의 요청 점검항목 결과 | C, R, D | C, R, D | C, R, D |  |
| TB_CPAD_DLBRT_EXMNT | 광고심의 검토 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_020301_01 | CpadRequstController | CpadRequstServiceImpl | CpadRequstMapper | cpad/requst/CpadRequstMapper.xml |
| CPS_020301_02 | CpadRequstController | CpadRequstServiceImpl | CpadRequstMapper | cpad/requst/CpadRequstMapper.xml |
| CPS_020301_03 | CpadRequstController | CpadRequstServiceImpl | CpadRequstMapper | cpad/requst/CpadRequstMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpad/requst | GET | CpadRequstController.list → CpadRequstServiceImpl → CpadRequstMapper | ?srchKndCdId&srchTyCdId&srchAsocDlbrtAt&srchBgnde&srchEndde&srchStageCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, kndCdNm, advrtsNm, updDt, clientNm, asocDlbrtAtNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/requst/new | GET | CpadRequstController.regist → CpadRequstServiceImpl → CpadRequstMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/requst/excel | GET | CpadRequstController.exceldown → CpadRequstServiceImpl → CpadRequstMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/requst/{advrtsDlbrtId} | GET | CpadRequstController.view → CpadRequstServiceImpl → CpadRequstMapper | path: advrtsDlbrtId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/requst/acptncView | POST | CpadRequstController.acptncView → CpadRequstServiceImpl → CpadRequstMapper | body: CpadRequstVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/requst/{advrtsDlbrtId} | PUT | CpadRequstController.update → CpadRequstServiceImpl → CpadRequstMapper | body: CpadRequstVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_020301_02 | 조건부 표시: fn:length(dptList) == 0 and cpadRequstVO.lwDeptId ne '' 일 때 [', '');" class="btn btn-default type3">검색] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/requst/CpadRequstRegist.jsp:L117 |
| BR-002 | CPS_020301_03 | 조건부 표시: cpadRequstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/requst/CpadRequstView.jsp:L139 |
| BR-003 | CPS_020301_03 | 조건부 표시: cpadRequstVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/requst/CpadRequstView.jsp:L140 |
| BR-004 | 전 화면 | trsmTargetArr() — 검수 담당자 및 의뢰자 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadAcptncOpnServiceImpl.java:L58 |
| BR-005 | 전 화면 | comSaveSub() — 점검항목 저장 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L84 |
| BR-006 | 전 화면 | comDeleteSub() — 점검항목 결과 및 검수부서 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L119 |
| BR-007 | 전 화면 | acptncUpdate() — 최종의견 등록 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L126 |
| BR-008 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), CPW_118_002(검수)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L146 |
| BR-009 | 전 화면 | trsmTargetArr() — 검수 담당자 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L192 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 심의신청일(dlbrtRqstdt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 종류(kndCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 광고명칭(advrtsNm) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 유형(tyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 협회심의여부(asocDlbrtAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 사용시작일(useBgnde) | date | Commons Validator 기본 메시지(errors.date) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 사용종료일(useEndde) | date | Commons Validator 기본 메시지(errors.date) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 대상배포지역(trgetWdtbArea) | 최대 100 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 규격 등 실시방법(stndrdMth) | 최대 500 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 유사광고의 심의필번호(similrAdvrtsDlbrtNo) | 최대 200 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| 내용(advrtsCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpadRequstVO) | Zod 스키마 + 서버 @Valid | validator/cpad/requst/CpadRequst.xml |
| acptncDeptIdArr.length == 0 && acptncDeptIdArr.get(0) == null | 스크립트 검증 | 검수대상부서를 추가하세요. | JS | Zod refine / 서버 검증 | cpad/requst/CpadRequstRegist.jsp:L331 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 검수대상부서를 추가하세요. | alert() → Toast | cpad/requst/CpadRequstRegist.jsp:L332 |
| MSG-002 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpad/requst/CpadRequstRegist.jsp:L343 |
| MSG-003 | 알림 | 점검항목이 없습니다. | alert() → Toast | cpad/requst/CpadRequstRegist.jsp:L374 |
| MSG-004 | 알림 | 점검항목의 점검결과를 체크하세요. | alert() → Toast | cpad/requst/CpadRequstRegist.jsp:L382 |
| MSG-005 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpad/requst/CpadRequstRegist.jsp:L420 |
| MSG-006 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpad/requst/CpadRequstView.jsp:L140 |
| MSG-007 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 접수번호 (cpw.cpad.rceptNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 종류 (cpw.cpad.kndCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 광고명칭 (cpw.cpad.advrtsNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 의뢰일자 (cpw.cpad.reqestDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 의뢰자 (cpw.cpad.clientId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 협회심의여부 (cpw.cpad.asocDlbrtAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 심의필번호 (cpw.cpad.dlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 단계 (cpw.cpad.stageCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 심의신청일 (cpw.cpad.dlbrtRqstdt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 최초사용일 및 사용기간 (cpw.cpad.frstUseDeUsgpd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 대상배포지역 (cpw.cpad.trgetWdtbArea) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 규격 등 실시방법 (cpw.cpad.stndrdMth) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 유사광고의 심의필번호 (cpw.cpad.similrAdvrtsDlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 검수대상부서(담당자) (cpw.cpad.acptncDeptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 광고심의요청 (cpw.cpad.requst.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 광고선전물 심의 요청 목록 (/cpad/requst/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_020301_01 |
| 광고선전물 심의 요청 검색 (/cpad/requst/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_020301_02 |
| 광고선전물 심의 요청 상세조회 (/cpad/requst/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_020301_03 |
| 광고선전물 심의 요청 등록화면 (/cpad/requst/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_020301_04 |
| 광고선전물 심의 요청 수정화면 (/cpad/requst/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_020301_05 |
| 광고선전물 심의 요청 저장처리 (/cpad/requst/save.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_020301_06 |
| 광고선전물 심의 요청 삭제처리 (/cpad/requst/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_020301_07 |
| 광고선전물 심의 요청 엑셀다운 (/cpad/requst/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_020301_08 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 46곳, 태그 본문 EL 직접 출력 2곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: advrtsDlbrtId, beforeAdvrtsDlbrtId, stageCdId, sttusCdId, clientId, clientBgnde, clientDeptId, clientDeptBgnde, acptncDeptIdArr, chargerIdArr, chargerBgndeArr, chkiemIdArr, resultTypeRmArr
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
| CPS_020301_01 | /cpad/requst/list.do, /cpad/requst/search.do | /cpad/requst | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_020301_02 | /cpad/requst/regist.do, /cpad/requst/modify.do | /cpad/requst/new , /cpad/requst/:advrtsDlbrtId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_020301_03 | /cpad/requst/view.do | /cpad/requst/:advrtsDlbrtId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_020301_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_020301_01, CPS_020301_02, CPS_020301_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_020301_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_020301_01, CPS_020301_02, CPS_020301_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_020301_01, CPS_020301_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_020301_02, CPS_020301_03 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPS_020301_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_020301_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_020301_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_020301_02, CPS_020301_03 |  |
| 업무 | <CpadRequstList /> | cpad/requst/CpadRequstList.jsp | CPS_020301_01 | 목록 |
| 업무 | <CpadRequstRegist /> | cpad/requst/CpadRequstRegist.jsp | CPS_020301_02 | 등록·수정 |
| 업무 | <CpadRequstView /> | cpad/requst/CpadRequstView.jsp | CPS_020301_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_020301_01, CPS_020301_02, CPS_020301_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_020301_01, CPS_020301_02, CPS_020301_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_020301_02 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | CPS_020301_02, CPS_020301_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_020301_01, CPS_020301_02, CPS_020301_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_020301_01 | REQ-FN-CPS_020301_01-001 — 검색 조건(종류, 유형, 협회심의여부, 의뢰일자, ~, 단계, 상태, 검색구분, 검색어)으로 심의 요청 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-FN-CPS_020301_01-002 — '검색 결과 총 n 건' 목록에 접수번호, 종류, 광고명칭, 의뢰일자, 의뢰자, 협회심의여부, 심의필번호, 단계, 상태 컬럼을 표시해야 한다 (정렬: 접수번호, 종류, 광고명칭,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-FN-CPS_020301_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-FN-CPS_020301_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpad/requst/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-FN-CPS_020301_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpad/requst/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-FN-CPS_020301_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-SC-CPS_020301_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_01 | REQ-FN-CPS_020301_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-001 — '표 #1' 목록에 부서, 담당자, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-002 — '표 #2' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-003 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-004 — [', '');" class="btn btn-default type3">검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-006 — [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpad/requst/insert.do, /cpad/requ | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-007 — [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpad/requst/insert.do, /cpad/requ | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-008 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-SC-CPS_020301_02-012 — 버튼유형(COM_020) 권한에 따라 [추가, ', '');" class="btn btn-default type3">검색, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-013 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_02 | REQ-FN-CPS_020301_02-014 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-001 — '표 #1' 목록에 부서, 담당자, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-002 — '표 #2' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpad/requst/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpad/requst/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-SC-CPS_020301_03-008 — 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_020301_03 | REQ-FN-CPS_020301_03-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
