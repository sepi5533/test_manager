# JSP → React 전환 요구사항 정의서 — CPM_070302 사규검토

> 근거: `blueit/docs/screen_analize.pdf` 4.17 준법활동 관리(현업(집행)부서) No.168 · 메뉴 ID CPM_070302 · 진입 URL `/cpcm/exmnt/list.do`  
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
| 포함 범위 | CPM_070302 메뉴(준법활동 관리 > 사규 관리 > 사규검토) 화면 JSP 3본: CpcmExmntList, CpcmExmntRegist, CpcmExmntView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사규유형 | 공통코드 CPW_111 — 규정, 세칙, 지침 |
| 사규구분 | 공통코드 CPW_112 — 제정, 개정, 폐기 |
| 사규분류 | 공통코드 CPW_123 — 경영, 일반관리, 인사, 회계, 자산운용, 리스크관리, 계약보전, 감사, 내부통제, IT, 기타(미분류) |
| 업무상태[7단계] | 공통코드 COM_023 — 작성, 회수, 진행, 반려, 승인요청, 승인반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPM_070302_01 | 사규검토 목록 | 준법활동 관리 > 사규 관리 > 사규검토 | /WEB-INF/jsp/cpcm/exmnt/CpcmExmntList.jsp | /cpcm/exmnt/list.do, /cpcm/exmnt/search.do | CpcmExmntController.list(), CpcmExmntController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPM_070302_02 | 사규검토 등록/수정 | 준법활동 관리 > 사규 관리 > 사규검토 | /WEB-INF/jsp/cpcm/exmnt/CpcmExmntRegist.jsp | /cpcm/exmnt/regist.do, /cpcm/exmnt/modify.do | CpcmExmntController.regist(), CpcmExmntController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPM_070302_03 | 사규검토 상세 | 준법활동 관리 > 사규 관리 > 사규검토 | /WEB-INF/jsp/cpcm/exmnt/CpcmExmntView.jsp | /cpcm/exmnt/view.do | CpcmExmntController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |

## 3. 화면 상세 분석

### 3.1 [CPM_070302_01] 사규검토 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPM_070302_01 / 사규검토 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcm/exmnt/CpcmExmntList.jsp (118 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcm/exmnt/list.do); CpcmExmntController.list → /cpcm/exmnt/list.do; CpcmExmntController.list → /cpcm/exmnt/search.do |
| 호출 파라미터 | cmnlId, histBgndt |
| 화면 목적 | 현업(집행)부서 담당자가 사규검토 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 유형, 구분, 제정/개정/폐기일, ~, 분류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 8개 · 조회 시 goAction/ajax 호출 | cpcm/exmnt/CpcmExmntList.jsp:L9-L54 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 페이징 | 행 클릭: fn_view('${r.cmnlId}','${r.histBgndt}','${r.exmntSttusCdId}'); | cpcm/exmnt/CpcmExmntList.jsp:L55-L97 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcm/exmnt/CpcmExmntList.jsp:L98 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/exmnt/CpcmExmntList.jsp:L47 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | srchTyCdId | 선택(콤보) | N | 전체 | - | ${cpcmExmntVO.srchTyCdId} | 공통코드 CPW_111(사규유형) | 검색 조건 · L13 |
| 2 | 구분 | srchSeCdId | 선택(콤보) | N | 전체 | - | ${cpcmExmntVO.srchSeCdId} | 공통코드 CPW_112(사규구분) | 검색 조건 · L17 |
| 3 | 제정/개정/폐기일 | srchBgnde | 날짜 | N | - | date | ${cpcmExmntVO.srchBgnde} | - | 검색 조건 · L21 |
| 4 | ~ | srchEndde | 날짜 | N | - | date | ${cpcmExmntVO.srchEndde} | - | 검색 조건 · L23 |
| 5 | 분류 | srchClCdId | 선택(콤보) | N | 전체 | - | ${cpcmExmntVO.srchClCdId} | 공통코드 CPW_123(사규분류) | 검색 조건 · L29 |
| 6 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcmExmntVO.srchSttusCdId} | 공통코드 COM_023(업무상태[7단계]) | 검색 조건 · L33 |
| 7 | 검색구분 | srchTy | 선택(콤보) | N | 사규명 | - | ${cpcmExmntVO.srchTy} | 고정 옵션 | 검색 조건 · L37 |
| 8 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcmExmntVO.srchWrd} | - | 검색 조건 · L44 |
| 9 | 유형 | tyCdNm | 출력(그리드) | - | - | - | ${list[].tyCdNm} | - | 목록 표 #1 L55 · 정렬키 TY_CD_ID |
| 10 | 분류 | clCdNm | 출력(그리드) | - | - | - | ${list[].clCdNm} | - | 목록 표 #1 L55 · 정렬키 CL_CD_ID |
| 11 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${list[].cmnlNm} | - | 목록 표 #1 L55 · 정렬키 CMNL_NM |
| 12 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${list[].seCdNm} | - | 목록 표 #1 L55 · 정렬키 SE_CD_ID |
| 13 | 시행일 | opertnDe | 출력(그리드) | - | - | - | ${list[].opertnDe} | - | 목록 표 #1 L55 · 정렬키 OPERTN_DE |
| 14 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${list[].estbshDe} | - | 목록 표 #1 L55 · 정렬키 ESTBSH_DE |
| 15 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${list[].mngtDeptNm} | - | 목록 표 #1 L55 · 정렬키 MNGT_DEPT_NM |
| 16 | 상태 | exmntSttusCdNm | 출력(그리드) | - | - | - | ${list[].exmntSttusCdNm} | - | 목록 표 #1 L55 · 정렬키 EXMNT_STTUS_CD_ID |
| 17 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmExmntVO.cmnlId} | - | 화면 간 전달 값 · L6 |
| 18 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmExmntVO.histBgndt} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcm/exmnt/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcm/exmnt/CpcmExmntList.jsp:L47 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 수정 화면 | form submit(POST) | /cpcm/exmnt/modify.do / fn_view | 페이지 이동(새로고침) | cpcm/exmnt/CpcmExmntList.jsp:L55 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L82 |
| <spring:message> | 다국어 메시지 키 20건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpcmExmntVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (cmnlId, histBgndt) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTyCdId" queryKey="selectCodeList" paramVal="CPW_111"> | 공통코드 CPW_111(사규유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_111" /> + /api/codes/CPW_111 | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSeCdId" queryKey="selectCodeList" paramVal="CPW_112"> | 공통코드 CPW_112(사규구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_112" /> + /api/codes/CPW_112 | L17 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchClCdId" queryKey="selectCodeList" paramVal="CPW_123"> | 공통코드 CPW_123(사규분류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_123" /> + /api/codes/CPW_123 | L29 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_023"> | 공통코드 COM_023(업무상태[7단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_023" /> + /api/codes/COM_023 | L33 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L98 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L47 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L98 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L71 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L21 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L104 |

화면 스크립트 함수: `fn_view()` L109

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcmExmntRegist (/cpcm/exmnt/modify.do) | 이동 | cmnlId, histBgndt | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcmExmntView (/cpcm/exmnt/view.do) | 이동 | cmnlId, histBgndt | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPM_070302_01-001 | FN | 검색 조건(유형, 구분, 제정/개정/폐기일, ~, 분류, 상태, 검색구분, 검색어)으로 사규검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPM_070302_01-002 | FN | '검색 결과 총 n 건' 목록에 유형, 분류, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태 컬럼을 표시해야 한다 (정렬: 유형, 분류, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPM_070302_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcm/exmnt/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPM_070302_01-004 | FN | 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPM_070302_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPM_070302_01-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpcm/exmnt/list.do, /cpcm/exmnt/search.do, /goPagination.do, /cpcm/exmnt/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPM_070302_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPM_070302_02] 사규검토 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPM_070302_02 / 사규검토 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcm/exmnt/CpcmExmntRegist.jsp (227 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileList.do |
| 진입 경로 | CpcmExmntController.regist → /cpcm/exmnt/regist.do; CpcmExmntController.modify → /cpcm/exmnt/modify.do |
| 호출 파라미터 | cmnlId, histBgndt, exmntSttusCdId, cmnlIdArr, histBgndtArr, lrgIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 사규검토 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpcm/exmnt/CpcmExmntRegist.jsp:L25-L111 |
| 목록 영역 — 표 #2 | 그리드(2개 컬럼) | 행 클릭: fn_lawViewPopup('${r.lrgId}'); | cpcm/exmnt/CpcmExmntRegist.jsp:L117-L139 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcm/exmnt/CpcmExmntRegist.jsp:L12 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcm/exmnt/CpcmExmntRegist.jsp:L145 |
| 버튼 영역 | 목록, 반려, 결재요청 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/exmnt/CpcmExmntRegist.jsp:L159-L161 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | cmnlId | 출력(그리드) | - | - | - | ${cmnlList[].cmnlId} | - | 목록 표 #1 L25 |
| 2 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${cmnlList[].cmnlNm} | - | 목록 표 #1 L25 |
| 3 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${cmnlList[].seCdNm} | - | 목록 표 #1 L25 |
| 4 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${cmnlList[].estbshDe} | - | 목록 표 #1 L25 |
| 5 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${cmnlList[].mngtDeptNm} | - | 목록 표 #1 L25 |
| 6 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${lrgList[].lrgCdNm} | - | 목록 표 #2 L117 |
| 7 | 법규명 | lrgId | 출력(그리드) | - | - | - | ${lrgList[].lrgId} | - | 목록 표 #2 L117 |
| 8 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmExmntVO.cmnlId} | - | 화면 간 전달 값 · L7 |
| 9 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmExmntVO.histBgndt} | - | 화면 간 전달 값 · L8 |
| 10 | exmntSttusCdId | exmntSttusCdId | hidden | - | - | - | ${cpcmExmntVO.exmntSttusCdId} | - | 화면 간 전달 값 · L9 |
| 11 | cmnlIdArr | cmnlIdArr | hidden | - | - | - | ${cpcmExmntVO.cmnlIdArr} | - | 화면 간 전달 값 · L100 |
| 12 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${cpcmExmntVO.histBgndtArr} | - | 화면 간 전달 값 · L101 |
| 13 | lrgIdArr | lrgIdArr | hidden | - | - | - | ${cpcmExmntVO.lrgIdArr} | - | 화면 간 전달 값 · L133 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcm/exmnt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcm/exmnt/CpcmExmntRegist.jsp:L159 |
| 2 | 반려 | click | 수정 처리 | form submit(POST) | /cpcm/exmnt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcm/exmnt/CpcmExmntRegist.jsp:L160, cpcm/exmnt/CpcmExmntRegist.jsp:L189 |
| 3 | 결재요청 | click | 수정 처리 | form submit(POST) | /cpcm/exmnt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcm/exmnt/CpcmExmntRegist.jsp:L161, cpcm/exmnt/CpcmExmntRegist.jsp:L189 |
| 4 | 목록 행(표 #2) | click | 행 선택 → 처리(lawAllPopupView) | 스크립트 처리(URL 참조) | /cplw/law/lawAllPopupView.do / fn_lawViewPopup | 화면 내 처리 | cpcm/exmnt/CpcmExmntRegist.jsp:L117 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcmExmntVO.seCdId eq 'CPW_112_001'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmExmntVO.seCdId eq 'CPW_112_001'(제정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${cpcmExmntVO.seCdId eq 'CPW_112_002'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmExmntVO.seCdId eq 'CPW_112_002'(개정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L43 |
| JSTL <c:if> | <c:if test="${cpcmExmntVO.seCdId eq 'CPW_112_003'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmExmntVO.seCdId eq 'CPW_112_003'(폐기) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L44 |
| JSTL <c:forEach> | <c:forEach items="${cmnlList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L97 |
| JSTL <c:forEach> | <c:forEach items="${lrgList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L129 |
| <spring:message> | 다국어 메시지 키 35건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L34 |
| <form:form> | <form:form commandName="cpcmExmntVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 6건 (cmnlId, histBgndt, exmntSttusCdId, cmnlIdArr, histBgndtArr, lrgIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L12 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L145 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcmExmntVO" staticJavascript="false" xhtml="true" cdata=" | Commons Validator 클라이언트 검증 스크립트 생성(cpcmExmntVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L159 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L201 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L197 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L178 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L168 |

화면 스크립트 함수: `fn_viewPopup()` L172, `fn_lawViewPopup()` L181, `fn_save()` L189

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcmExmntList (/cpcm/exmnt/list.do) | 이동 | cmnlId, histBgndt, exmntSttusCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cpcm/exmnt/update.do) | 처리 | cmnlId, histBgndt, exmntSttusCdId, cmnlIdArr, histBgndtArr, lrgIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CplwLawAllPopupView (/cplw/law/lawAllPopupView.do) | 이동 | cmnlId, histBgndt, exmntSttusCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm, psanctnVriablNm, psanctnIdArr, psanctnHead, psanctnHeadArr | 서버 include(c:import) | React: <SanctnLine /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPM_070302_02-001 | FN | '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPM_070302_02-002 | FN | '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPM_070302_02-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/exmnt/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPM_070302_02-004 | FN | [반려] 기능을 제공해야 한다 — 수정 처리 (/cpcm/exmnt/update.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPM_070302_02-005 | FN | [결재요청] 기능을 제공해야 한다 — 수정 처리 (/cpcm/exmnt/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPM_070302_02-006 | FN | 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPM_070302_02-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPM_070302_02-008 | DT | 화면에서 사용하는 서버 요청 8건(/cpcm/exmnt/regist.do, /cpcm/exmnt/modify.do, /sanctn/incSanctnLine.do, /file/fileList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPM_070302_02-009 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPM_070302_02-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 반려, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPM_070302_02-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPM_070302_02-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPM_070302_03] 사규검토 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPM_070302_03 / 사규검토 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcm/exmnt/CpcmExmntView.jsp (229 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpcmExmntController.view → /cpcm/exmnt/view.do |
| 호출 파라미터 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 사규검토 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpcm/exmnt/CpcmExmntView.jsp:L21-L107 |
| 목록 영역 — 표 #2 | 그리드(2개 컬럼) | 행 클릭: fn_lawViewPopup('${r.lrgId}'); | cpcm/exmnt/CpcmExmntView.jsp:L113-L135 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼) | 행 클릭: fn_viewPopup('${r.cmnlId}','${r.histBgndt}'); | cpcm/exmnt/CpcmExmntView.jsp:L165-L193 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcm/exmnt/CpcmExmntView.jsp:L11 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcm/exmnt/CpcmExmntView.jsp:L141 |
| 버튼 영역 | 목록, 수정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/exmnt/CpcmExmntView.jsp:L198-L200 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | cmnlId | 출력(그리드) | - | - | - | ${cmnlList[].cmnlId} | - | 목록 표 #1 L21 |
| 2 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${cmnlList[].cmnlNm} | - | 목록 표 #1 L21 |
| 3 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${cmnlList[].seCdNm} | - | 목록 표 #1 L21 |
| 4 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${cmnlList[].estbshDe} | - | 목록 표 #1 L21 |
| 5 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${cmnlList[].mngtDeptNm} | - | 목록 표 #1 L21 |
| 6 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${lrgList[].lrgCdNm} | - | 목록 표 #2 L113 |
| 7 | 법규명 | lrgId | 출력(그리드) | - | - | - | ${lrgList[].lrgId} | - | 목록 표 #2 L113 |
| 8 | 유형 | tyCdNm | 출력(그리드) | - | - | - | ${histList[].tyCdNm} | - | 목록 표 #3 L165 |
| 9 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${histList[].cmnlNm} | - | 목록 표 #3 L165 |
| 10 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${histList[].seCdNm} | - | 목록 표 #3 L165 |
| 11 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${histList[].estbshDe} | - | 목록 표 #3 L165 |
| 12 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${histList[].mngtDeptNm} | - | 목록 표 #3 L165 |
| 13 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmExmntVO.cmnlId} | - | 화면 간 전달 값 · L6 |
| 14 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmExmntVO.histBgndt} | - | 화면 간 전달 값 · L7 |
| 15 | seCdId | seCdId | hidden | - | - | - | ${cpcmExmntVO.seCdId} | - | 화면 간 전달 값 · L8 |
| 16 | cmnlIdArr | cmnlIdArr | hidden | - | - | - | ${cpcmExmntVO.cmnlIdArr} | - | 화면 간 전달 값 · L96 |
| 17 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${cpcmExmntVO.histBgndtArr} | - | 화면 간 전달 값 · L97 |
| 18 | lrgIdArr | lrgIdArr | hidden | - | - | - | ${cpcmExmntVO.lrgIdArr} | - | 화면 간 전달 값 · L129 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcm/exmnt/search.do / goSrchList | 화면 내 처리 | cpcm/exmnt/CpcmExmntView.jsp:L198 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcm/exmnt/modify.do / goAction | 페이지 이동(새로고침) | cpcm/exmnt/CpcmExmntView.jsp:L200 |
| 3 | 목록 행(표 #2) | click | 행 선택 → 처리(lawAllPopupView) | 스크립트 처리(URL 참조) | /cplw/law/lawAllPopupView.do / fn_lawViewPopup | 화면 내 처리 | cpcm/exmnt/CpcmExmntView.jsp:L113 |
| 4 | 목록 행(표 #3) | click | 행 선택 → 처리(popupView) | 스크립트 처리(URL 참조) | /cpcm/regist/popupView.do / fn_viewPopup | 화면 내 처리 | cpcm/exmnt/CpcmExmntView.jsp:L165 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcmExmntVO.seCdId eq 'CPW_112_001'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmExmntVO.seCdId eq 'CPW_112_001'(제정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${cpcmExmntVO.seCdId eq 'CPW_112_002'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmExmntVO.seCdId eq 'CPW_112_002'(개정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L39 |
| JSTL <c:if> | <c:if test="${cpcmExmntVO.seCdId eq 'CPW_112_003'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmExmntVO.seCdId eq 'CPW_112_003'(폐기) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${!empty cpcmExmntVO.confmOpn}"> | 데이터 존재 여부에 따른 표시 — !empty cpcmExmntVO.confmOpn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L146 |
| JSTL <c:if> | <c:if test="${fn:length(histList) != 0 and cpcmExmntVO.sttusCdId eq 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — fn:length(histList) != 0 and cpcmExmntVO.sttusCdId eq 'COM_023_007'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L162 |
| JSTL <c:if> | <c:if test="${cpcmExmntVO.calBtn}"> | 조건부 표시 — cpcmExmntVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L199 |
| JSTL <c:forEach> | <c:forEach items="${cmnlList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L93 |
| JSTL <c:forEach> | <c:forEach items="${lrgList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L125 |
| JSTL <c:forEach> | <c:forEach items="${histList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L183 |
| <spring:message> | 다국어 메시지 키 37건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L30 |
| <form:form> | <form:form commandName="cpcmExmntVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 6건 (cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L11 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L141 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L200 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L218 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L208 |

화면 스크립트 함수: `fn_viewPopup()` L212, `fn_lawViewPopup()` L221

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcmExmntList (/cpcm/exmnt/search.do) | 이동 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcmExmntRegist (/cpcm/exmnt/modify.do) | 이동 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLawAllPopupView (/cplw/law/lawAllPopupView.do) | 이동 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcmRegistPopupView (/cpcm/regist/popupView.do) | 이동 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId, psanctnIdArr, psanctnHead, psanctnHeadArr | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPM_070302_03-001 | FN | '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPM_070302_03-002 | FN | '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPM_070302_03-003 | FN | '표 #3' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPM_070302_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/exmnt/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPM_070302_03-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcm/exmnt/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPM_070302_03-006 | FN | 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-FN-CPM_070302_03-007 | FN | 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-DT-CPM_070302_03-008 | DT | 화면에서 사용하는 서버 요청 7건(/cpcm/exmnt/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcm/exmnt/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPM_070302_03-009 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPM_070302_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPM_070302_03-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPM_070302_03-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPM_070302_01 | /cpcm/exmnt/list.do | POST | 화면 진입(GET/POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmExmntList | CpcmExmntController.list (GenericController) | 목록 조회 |
| 2 | CPM_070302_01 | /cpcm/exmnt/search.do | POST | 화면 진입(GET/POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmExmntList | CpcmExmntController.list (GenericController) | 목록 조회 |
| 3 | CPM_070302_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CPM_070302_01 | /cpcm/exmnt/modify.do | POST | form submit(POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmExmntRegist | CpcmExmntController.modify (GenericController) | 수정 화면 |
| 5 | CPM_070302_01 | /cpcm/exmnt/view.do | POST | form submit(POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmExmntView | CpcmExmntController.view (GenericController) | 상세 조회 |
| 6 | CPM_070302_02 | /cpcm/exmnt/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmExmntRegist | CpcmExmntController.regist (GenericController) | 등록 화면 |
| 7 | CPM_070302_02 | /cpcm/exmnt/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmExmntRegist | CpcmExmntController.modify (GenericController) | 수정 화면 |
| 8 | CPM_070302_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPM_070302_02 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 10 | CPM_070302_02 | /cpcm/exmnt/list.do | POST | form submit(POST) | - | ModelAndView → CpcmExmntList | CpcmExmntController.list (GenericController) | 목록 조회 |
| 11 | CPM_070302_02 | /cpcm/exmnt/popupView.do | POST | 스크립트 처리(URL 참조) | - | 확인 필요 | 확인 필요(매핑 미검출) | 처리(popupView) |
| 12 | CPM_070302_02 | /cplw/law/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |
| 13 | CPM_070302_02 | /cpcm/exmnt/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpcmExmntController.update (GenericController) | 수정 처리 |
| 14 | CPM_070302_03 | /cpcm/exmnt/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmExmntView | CpcmExmntController.view (GenericController) | 상세 조회 |
| 15 | CPM_070302_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 16 | CPM_070302_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 17 | CPM_070302_03 | /cpcm/exmnt/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcmExmntList | CpcmExmntController.list (GenericController) | 목록 조회 |
| 18 | CPM_070302_03 | /cpcm/exmnt/modify.do | POST | form submit(POST) | - | ModelAndView → CpcmExmntRegist | CpcmExmntController.modify (GenericController) | 수정 화면 |
| 19 | CPM_070302_03 | /cpcm/regist/popupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpcmRegistPopupView | CpcmRegistController.popupView | 처리(popupView) |
| 20 | CPM_070302_03 | /cplw/law/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPM_070302_01 | list | /api/cpcm/exmnt | GET | ?srchTyCdId&srchSeCdId&srchBgnde&srchEndde&srchClCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [tyCdNm, clCdNm, cmnlNm, seCdNm, opertnDe, estbshDe], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPM_070302_01 | /cpcm/exmnt/modify.do | /api/cpcm/exmnt/{cmnlId} | GET | path: cmnlId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_02 | cpcmExmntVO | /api/cpcm/exmnt/new | GET | - | { cpcmExmntVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_02 | /cpcm/exmnt/list.do | /api/cpcm/exmnt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_02 | /cpcm/exmnt/popupView.do | /api/cpcm/exmnt/popupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_02 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | POST | body: CpcmExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_02 | /cpcm/exmnt/update.do | /api/cpcm/exmnt/{cmnlId} | PUT | body: CpcmExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_03 | cpcmExmntVO | /api/cpcm/exmnt/{cmnlId} | GET | path: cmnlId | { cpcmExmntVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_03 | /cpcm/exmnt/search.do | /api/cpcm/exmnt | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_03 | /cpcm/regist/popupView.do | /api/cpcm/regist/popupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPM_070302_03 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | POST | body: CpcmExmntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_111 | 사규유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_111 | React Query, 세션 동안 유지 |
| CPW_112 | 사규구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_112 | React Query, 세션 동안 유지 |
| CPW_123 | 사규분류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_123 | React Query, 세션 동안 유지 |
| COM_023 | 업무상태[7단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_023 | React Query, 세션 동안 유지 |
| CPW_112 | 사규구분 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_112 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_023 | 업무상태[7단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_023 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPM_070302_02 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPM_070302_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPM_070302_01 | CPM_070302_02 | CPM_070302_03 | 비고 |
|---|---|---|---|---|---|
| TB_COBZ_JOBCHRG | 업무담당자관리 | R | R | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R | R | R |  |
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R |  |
| TB_COSY_AUTH_DEPT | 권한부서 | R | R | R |  |
| TB_COSY_AUTH_USER | 권한사용자 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |
| TB_CPCA_TARGET_DEPT | 준법 대상부서 | R | R | R |  |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 | R | R | R |  |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 | R | R | R |  |
| TB_CPCM_CMNL | 사규 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCM_CMNL_DOC_MAPNG | 사규 문서 매핑 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCM_CMNL_LRG_MAPNG | 사규 법규 매핑 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCM_CMNL_MAPNG | 관련사규 매핑 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPLW_LRG | 법규기본 | R | R | R |  |
| TB_CPLW_LRG_IF | 법규코드 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPM_070302_01 | CpcmExmntController | CpcmExmntServiceImpl | CpcmExmntMapper | cpcm/exmnt/CpcmExmntMapper.xml |
| CPM_070302_01 | CpcmExmntController | CpcmExmntServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |
| CPM_070302_02 | CpcmExmntController | CpcmExmntServiceImpl | CpcmExmntMapper | cpcm/exmnt/CpcmExmntMapper.xml |
| CPM_070302_02 | CpcmExmntController | CpcmExmntServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |
| CPM_070302_03 | CpcmExmntController | CpcmExmntServiceImpl | CpcmExmntMapper | cpcm/exmnt/CpcmExmntMapper.xml |
| CPM_070302_03 | CpcmExmntController | CpcmExmntServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcm/exmnt | GET | CpcmExmntController.list → CpcmExmntServiceImpl → CpcmExmntMapper | ?srchTyCdId&srchSeCdId&srchBgnde&srchEndde&srchClCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [tyCdNm, clCdNm, cmnlNm, seCdNm, opertnDe, estbshDe], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/exmnt/{cmnlId} | GET | CpcmExmntController.modify → CpcmExmntServiceImpl → CpcmExmntMapper | path: cmnlId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/exmnt/new | GET | CpcmExmntController.regist → CpcmExmntServiceImpl → CpcmExmntMapper | - | { cpcmExmntVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/exmnt/popupView | GET | 확인 필요 | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lawAllPopupView | POST | CplwLawController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | body: CpcmExmntVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/exmnt/{cmnlId} | PUT | CpcmExmntController.update → CpcmExmntServiceImpl → CpcmExmntMapper | body: CpcmExmntVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/popupView | GET | CpcmRegistController.popupView → CpcmRegistServiceImpl → CpcmRegistMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPM_070302_03 | 조건부 표시: cpcmExmntVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/exmnt/CpcmExmntView.jsp:L200 |
| BR-002 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcmExmntServiceImpl.java:L55 |
| BR-003 | 전 화면 | comSave() — 관련사규, 관련법규, 관련문서 등록/삭제 [코드: CPW_111_001(규정), CPW_111_002(세칙), CPW_111_003(지침)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcmRegistServiceImpl.java:L91 |
| BR-004 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcmRegistServiceImpl.java:L151 |

### 6.2 입력값 검증

_해당 없음_

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpcm/exmnt/CpcmExmntRegist.jsp:L197 |
| MSG-002 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpcm/exmnt/CpcmExmntRegist.jsp:L211 |
| MSG-003 | 확인 | 반려하시겠습니까? | confirm() → 확인 모달 | cpcm/exmnt/CpcmExmntRegist.jsp:L218 |
| MSG-004 | 서버 | 유형 (cpw.cpcm.tyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 분류 (cpw.cpcm.clCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 사규명 (cpw.cpcm.cmnlNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 구분 (cpw.cpcm.seCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 시행일 (cpw.cpcm.opertnDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 제정/개정/폐기일 (cpw.cpcm.estbshDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 주관부서 (cpw.cpcm.mngtDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 관련사규 (cpw.cpcm.relateCmnl) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | cpw.cpcm.exmnt (cpw.cpcm.exmnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사규검토 목록 (/cpcm/exmnt/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPM_070302_01 |
| 사규검토 검색 (/cpcm/exmnt/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPM_070302_02 |
| 사규검토 상세조회 (/cpcm/exmnt/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPM_070302_03 |
| 사규검토 등록화면 (/cpcm/exmnt/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPM_070302_04 |
| 사규검토 수정화면 (/cpcm/exmnt/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPM_070302_05 |
| 사규검토 등록처리 (/cpcm/exmnt/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPM_070302_06 |
| 사규검토 수정처리 (/cpcm/exmnt/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPM_070302_07 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 51곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: cmnlId, histBgndt, exmntSttusCdId, cmnlIdArr, histBgndtArr, lrgIdArr, seCdId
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
| CPM_070302_01 | /cpcm/exmnt/list.do, /cpcm/exmnt/search.do | /cpcm/exmnt | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPM_070302_02 | /cpcm/exmnt/regist.do, /cpcm/exmnt/modify.do | /cpcm/exmnt/new , /cpcm/exmnt/:cmnlId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPM_070302_03 | /cpcm/exmnt/view.do | /cpcm/exmnt/:cmnlId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPM_070302_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPM_070302_01, CPM_070302_02, CPM_070302_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPM_070302_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPM_070302_01, CPM_070302_02, CPM_070302_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPM_070302_01 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPM_070302_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPM_070302_02, CPM_070302_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPM_070302_02, CPM_070302_03 |  |
| 업무 | <CpcmExmntList /> | cpcm/exmnt/CpcmExmntList.jsp | CPM_070302_01 | 목록 |
| 업무 | <CpcmExmntRegist /> | cpcm/exmnt/CpcmExmntRegist.jsp | CPM_070302_02 | 등록·수정 |
| 업무 | <CpcmExmntView /> | cpcm/exmnt/CpcmExmntView.jsp | CPM_070302_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPM_070302_01, CPM_070302_02, CPM_070302_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPM_070302_01, CPM_070302_02, CPM_070302_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPM_070302_02 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPM_070302_01, CPM_070302_02, CPM_070302_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPM_070302_01 | REQ-FN-CPM_070302_01-001 — 검색 조건(유형, 구분, 제정/개정/폐기일, ~, 분류, 상태, 검색구분, 검색어)으로 사규검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_01 | REQ-FN-CPM_070302_01-002 — '검색 결과 총 n 건' 목록에 유형, 분류, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태 컬럼을 표시해야 한다 (정렬: 유형, 분류, 사규명, 구분, 시행일, 제 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_01 | REQ-FN-CPM_070302_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcm/exmnt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_01 | REQ-FN-CPM_070302_01-004 — 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_01 | REQ-SC-CPM_070302_01-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-001 — '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-002 — '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/exmnt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-004 — [반려] 기능을 제공해야 한다 — 수정 처리 (/cpcm/exmnt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-005 — [결재요청] 기능을 제공해야 한다 — 수정 처리 (/cpcm/exmnt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-006 — 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-BR-CPM_070302_02-009 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-SC-CPM_070302_02-010 — 버튼유형(COM_020) 권한에 따라 [목록, 반려, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_02 | REQ-FN-CPM_070302_02-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-001 — '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-002 — '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-003 — '표 #3' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/exmnt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcm/exmnt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-006 — 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-007 — 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-BR-CPM_070302_03-009 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-SC-CPM_070302_03-010 — 버튼유형(COM_020) 권한에 따라 [목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPM_070302_03 | REQ-FN-CPM_070302_03-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
