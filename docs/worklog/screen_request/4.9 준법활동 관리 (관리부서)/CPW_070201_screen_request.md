# JSP → React 전환 요구사항 정의서 — CPW_070201 계약결과 등록

> 근거: `blueit/docs/screen_analize.pdf` 4.9 준법활동 관리(관리부서) No.83 · 메뉴 ID CPW_070201 · 진입 URL `/cpcn/ctrtrslt/list.do`  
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
| 포함 범위 | CPW_070201 메뉴(준법활동 관리 > 클린계약정보 관리 > 계약결과 등록) 화면 JSP 3본: CpcnCtrtRsltList, CpcnCtrtRsltRegist, CpcnCtrtRsltView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |
| 클린계약 등록 상태 | 공통코드 CPW_313 — 작성, 검토요청, 검토반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_070201_01 | 계약결과 등록 목록 | 준법활동 관리 > 클린계약정보 관리 > 계약결과 등록 | /WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltList.jsp | /cpcn/ctrtrslt/list.do, /cpcn/ctrtrslt/search.do | CpcnCtrtRsltController.list(), CpcnCtrtRsltController.search() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_070201_02 | 계약결과 등록 등록/수정 | 준법활동 관리 > 클린계약정보 관리 > 계약결과 등록 | /WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp | /cpcn/ctrtrslt/regist.do, /cpcn/ctrtrslt/modify.do | CpcnCtrtRsltController.regist(), CpcnCtrtRsltController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPW_070201_03 | 계약결과 등록 상세 | 준법활동 관리 > 클린계약정보 관리 > 계약결과 등록 | /WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltView.jsp | /cpcn/ctrtrslt/view.do | CpcnCtrtRsltController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | 부분화면 | 3 | 하위 컴포넌트 |
| /file/fileUploadArr.do | 부분화면 | 11 | 하위 컴포넌트 |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | 88 | <SanctnPanel /> |

## 3. 화면 상세 분석

### 3.1 [CPW_070201_01] 계약결과 등록 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070201_01 / 계약결과 등록 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltList.jsp (107 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcn/ctrtrslt/list.do); CpcnCtrtRsltController.list → /cpcn/ctrtrslt/list.do; CpcnCtrtRsltController.search → /cpcn/ctrtrslt/search.do |
| 호출 파라미터 | ctrtId |
| 화면 목적 | 관리부서 담당자가 계약결과 등록 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 접수상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L8-L36 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(9개 컬럼), 페이징 | 행 클릭: fn_view('${r.ctrtId}', '${r.resultSttusCdId}'); | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L43-L86 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L87 |
| 버튼 영역 | 검색, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L29-L38 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 접수상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcnCtrtRsltVO.srchSttusCdId} | 공통코드 COM_030 | 검색 조건 · L12 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 프로젝트 명 | - | ${cpcnCtrtRsltVO.srchTy} | 고정 옵션 | 검색 조건 · L18 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcnCtrtRsltVO.srchWrd} | - | 검색 조건 · L26 |
| 4 | 프로젝트 명 | ctrtJobNm | 출력(그리드) | - | - | - | ${list[].ctrtJobNm} | - | 목록 표 #1 L43 · 정렬키 CTRT_JOB_NM |
| 5 | 주관부서 | chrgDeptNm | 출력(그리드) | - | - | - | ${list[].chrgDeptNm} | - | 목록 표 #1 L43 · 정렬키 CHRG_DEPT_NM |
| 6 | 담당 사용자 | chrgUserNm | 출력(그리드) | - | - | - | ${list[].chrgUserNm} | - | 목록 표 #1 L43 · 정렬키 CHRG_USER_NM |
| 7 | 프로젝트 관련부서 | relateDeptCnt | 출력(그리드) | - | - | - | ${list[].relateDeptCnt} | - | 목록 표 #1 L43 · 정렬키 RELATE_DEPT_CNT |
| 8 | 입찰 정보 | bidCnt | 출력(그리드) | - | - | - | ${list[].bidCnt} | - | 목록 표 #1 L43 · 정렬키 BID_CNT |
| 9 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L43 · 정렬키 UPD_USER_NM |
| 10 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L43 · 정렬키 UPD_DE |
| 11 | 결과상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #1 L43 · 정렬키 STTUS_CD_ID |
| 12 | 결과보고일 | reprtDe | 출력(그리드) | - | - | - | ${list[].reprtDe} | - | 목록 표 #1 L43 · 정렬키 REPRT_DE |
| 13 | ctrtId | ctrtId | hidden | - | - | - | ${cpcnCtrtRsltVO.ctrtId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcn/ctrtrslt/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L29 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcn/ctrtrslt/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L38 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 수정 화면, 상세 조회 | form submit(POST) | /cpcn/ctrtrslt/modify.do, /cpcn/ctrtrslt/view.do / fn_view | 페이지 이동(새로고침) | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp:L43 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L72 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcnCtrtRsltVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (ctrtId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_030"> | 공통코드 COM_030 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_030" /> + /api/codes/COM_030 | L12 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L94 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L29 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L87 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L60 |

화면 스크립트 함수: `fn_view()` L98

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcnCtrtRsltList (/cpcn/ctrtrslt/search.do) | 이동 | ctrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpcn/ctrtrslt/exceldown.do) | 호출 | ctrtId | 파일 다운로드 | React: Blob 다운로드 |
| CpcnCtrtRsltRegist (/cpcn/ctrtrslt/modify.do) | 이동 | ctrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcnCtrtRsltView (/cpcn/ctrtrslt/view.do) | 이동 | ctrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070201_01-001 | FN | 검색 조건(접수상태, 검색구분, 검색어)으로 계약결과 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070201_01-002 | FN | '검색 결과 총 n 건' 목록에 프로젝트 명, 주관부서, 담당 사용자, 프로젝트 관련부서, 입찰 정보, 등록자, 등록일, 결과상태, 결과보고일 컬럼을 표시해야 한다 (정렬: 프로젝트 명, 주관부서, 담당 사용자, 프로젝트 관련부서, 입찰 정보, 등록자, 등록일, 결과상태, 결과보고일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrslt/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070201_01-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcn/ctrtrslt/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070201_01-005 | FN | 목록 행 선택 시 '수정 화면, 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_070201_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070201_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpcn/ctrtrslt/list.do, /cpcn/ctrtrslt/search.do, /cpcn/ctrtrslt/exceldown.do, /cpcn/ctrtrslt/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070201_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070201_01-009 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPW_070201_02] 계약결과 등록 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070201_02 / 계약결과 등록 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp (473 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /cpcn/ctrtrcept/incCpcnCtrtRceptView.do, /file/fileUploadArr.do |
| 진입 경로 | CpcnCtrtRsltController.regist → /cpcn/ctrtrslt/regist.do; CpcnCtrtRsltController.modify → /cpcn/ctrtrslt/modify.do |
| 호출 파라미터 | ctrtId, sttusCdId |
| 화면 목적 | 관리부서 담당자가 계약결과 등록 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 검토의견, 검토일시, 검토자 | 항목 3개 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L24-L43 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | 데이터: ${mlist} | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L71-L105 |
| 입력/표시 영역 — 표 #3 | 회의록 | 항목 1개 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L58-L108 |
| 목록 영역 — 표 #4 | 그리드(7개 컬럼) | 데이터: ${br.typeList} | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L138-L187 |
| 목록 영역 — 표 #5 | 그리드(3개 컬럼) | 데이터: ${br.rsltGwdocTypeList} | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L204-L229 |
| 입력/표시 영역 — 표 #6 | 입찰 명, 입찰 지명 업체, 특이 사항, 관련문서 (그룹웨어), 계약서 스캔본 첨부문서, 계약서 품의/인장 첨부문서 | 항목 6개 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L123-L257 |
| 포함 영역 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | 서버 include 부분화면 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L14 |
| 포함 영역 | /file/fileUploadArr.do | 서버 include 부분화면 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L239 |
| 버튼 영역 | 반려, 승인, 목록, 임시저장, 확정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L47-L265 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검토의견 | exmntOpn | 장문(textarea) | N | - | - | ${cpcnCtrtRsltVO.exmntOpn} | - | 입력 · 표 #1 L24 |
| 2 | 검토일시 | exmntDt | 표시(조회) | - | - | - | ${cpcnCtrtRsltVO.exmntDt} | - | 출력 · 표 #1 L24 |
| 3 | 검토자 | exmntUserNm | 표시(조회) | - | - | - | ${cpcnCtrtRsltVO.exmntUserNm} | - | 출력 · 표 #1 L24 |
| 4 | 회의록 | mtgId | 출력(그리드) | - | - | - | ${mlist[].mtgId} | - | 목록 표 #2 L71 |
| 5 | 회의록제목 | mtgId | 출력(그리드) | - | - | - | ${mlist[].mtgId} | - | 목록 표 #2 L71 |
| 6 | 회의장소 | mtgPlace | 출력(그리드) | - | - | - | ${mlist[].mtgPlace} | - | 목록 표 #2 L71 |
| 7 | 회의시작일시 | mtgBgndt | 출력(그리드) | - | - | - | ${mlist[].mtgBgndt} | - | 목록 표 #2 L71 |
| 8 | 회의종료일시 | mtgEnddt | 출력(그리드) | - | - | - | ${mlist[].mtgEnddt} | - | 목록 표 #2 L71 |
| 9 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L71 |
| 10 | 업체 명 | bidId | 출력(그리드) | - | - | - | ${br.typeList[].bidId} | - | 목록 표 #4 L138 |
| 11 | 응찰 여부 | bidId | 출력(그리드) | - | - | - | ${br.typeList[].bidId} | - | 목록 표 #4 L138 |
| 12 | 입찰가 | bidPc | 출력(그리드) · 텍스트 | - | - | - | ${br.typeList[].bidPc} | - | 목록 표 #4 L138 |
| 13 | 종합평가점수 | evlScore | 출력(그리드) · 텍스트 | - | - | - | ${br.typeList[].evlScore} | - | 목록 표 #4 L138 |
| 14 | 우선순위 | priorRank | 출력(그리드) · 텍스트 | - | - | - | ${br.typeList[].priorRank} | - | 목록 표 #4 L138 |
| 15 | 체결 여부 | bidId | 출력(그리드) | - | - | - | ${br.typeList[].bidId} | - | 목록 표 #4 L138 |
| 16 | 비고 | rm | 출력(그리드) · 텍스트 | - | - | - | ${br.typeList[].rm} | - | 목록 표 #4 L138 |
| 17 | 문서번호 | bidId | 출력(그리드) | - | - | - | ${br.rsltGwdocTypeList[].bidId} | - | 목록 표 #5 L204 |
| 18 | 문서제목 | docSj | 출력(그리드) | - | - | - | ${br.rsltGwdocTypeList[].docSj} | - | 목록 표 #5 L204 |
| 19 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L204 |
| 20 | 입찰 명 | ctrtNm | 표시(조회) | - | - | - | ${cpcnCtrtRsltVO.ctrtNm} | - | 출력 · 표 #6 L123 |
| 21 | 특이 사항 | bidId | 표시(조회) | - | - | - | ${cpcnCtrtRsltVO.bidId} | - | 출력 · 표 #6 L123 |
| 22 | 특이 사항 | partclrMatter | 표시(조회) | - | - | 최대 4000 byte | ${cpcnCtrtRsltVO.partclrMatter} | - | 출력 · 표 #6 L123 |
| 23 | 계약서 스캔본 첨부문서 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #6 L123 |
| 24 | 계약서 품의/인장 첨부문서 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #6 L123 |
| 25 | ctrtId | ctrtId | hidden | - | - | - | ${cpcnCtrtRsltVO.ctrtId} | - | 화면 간 전달 값 · L10 |
| 26 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcnCtrtRsltVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 27 | bidIdArr | bidIdArr | hidden | - | - | - | ${cpcnCtrtRsltVO.bidIdArr} | - | 화면 간 전달 값 · L122 |
| 28 | mtgIdArr | mtgIdArr | hidden | - | - | - | ${cpcnCtrtRsltVO.mtgIdArr} | - | 화면 간 전달 값 · L95 |
| 29 | bidEntIdArr | bidEntIdArr | hidden | - | - | - | ${cpcnCtrtRsltVO.bidEntIdArr} | - | 화면 간 전달 값 · L161 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 반려 | click | 수정 처리 | form submit(POST) | /cpcn/ctrtrslt/updateSttus.do / fn_exmnt | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L47, cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L458 |
| 2 | 승인 | click | 수정 처리 | form submit(POST) | /cpcn/ctrtrslt/updateSttus.do / fn_exmnt | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L48, cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L458 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpcn/ctrtrslt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L263 |
| 4 | 임시저장 | click | 저장 | form submit(POST) | /cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L264, cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L273 |
| 5 | 확정 | click | 저장 | form submit(POST) | /cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L265, cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L273 |
| 6 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L93 |
| 7 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L94 |
| 8 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L98 |
| 9 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L99 |
| 10 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L100 |
| 11 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L101 |
| 12 | td | click | fn_docViewPopup('${glist.docUrl}') | 팝업(window.open) | fn_docViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L220 |
| 13 | td | click | fn_docViewPopup('${glist.docUrl}') | 팝업(window.open) | fn_docViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L224 |
| 14 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L225 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcnCtrtRsltVO.sttusCdId}"> | 데이터 존재 여부에 따른 표시 — empty cpcnCtrtRsltVO.sttusCdId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRsltVO.exmntOpn}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRsltVO.exmntOpn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L35 |
| JSTL <c:if> | <c:if test="${brlist.entendAt eq 'Y'}"> | 조건부 표시 — brlist.entendAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L166 |
| JSTL <c:if> | <c:if test="${brlist.entendAt eq 'N'}"> | 조건부 표시 — brlist.entendAt eq 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L168 |
| JSTL <c:if> | <c:if test="${brlist.cnclsAt eq 'Y'}"> | 조건부 표시 — brlist.cnclsAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L177 |
| JSTL <c:if> | <c:if test="${brlist.cnclsAt eq 'N'}"> | 조건부 표시 — brlist.cnclsAt eq 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L179 |
| JSTL <c:forEach> | <c:forEach items="${mlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L91 |
| JSTL <c:forEach> | <c:forEach items="${bidList}" var="br"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L117 |
| JSTL <c:forEach> | <c:forEach items="${br.typeList}" var="brlist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L158 |
| JSTL <c:forEach> | <c:forEach items="${br.rsltGwdocTypeList}" var="glist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L218 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 60건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cpcnCtrtRsltVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (ctrtId, sttusCdId, bidIdArr, mtgIdArr, bidEntIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/cpcn/ctrtrcept/incCpcnCtrtRceptView.do"> | 서버 측 부분화면 포함(부분화면) | 하위 컴포넌트 | L14 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> (외 동일 1건) | 서버 측 부분화면 포함(부분화면) | 하위 컴포넌트 | L239 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcnCtrtRsltVO" staticJavascript="false" xhtml="true" cdat | Commons Validator 클라이언트 검증 스크립트 생성(cpcnCtrtRsltVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L263 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L239 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L277 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L406 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L363 |

화면 스크립트 함수: `fn_save()` L273 — 저장, `fn_mtgAdd()` L399 — 팝업에서 연계회의록 문서 추가, `fn_docAdd()` L431 — 팝업에서 그룹웨어 문서 추가, `fn_exmnt()` L458

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 수정 처리 (/cpcn/ctrtrslt/updateSttus.do) | 처리 | ctrtId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CpcnCtrtRsltList (/cpcn/ctrtrslt/list.do) | 이동 | ctrtId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpcn/ctrtrslt/insert.do) | 처리 | ctrtId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcn/ctrtrslt/update.do) | 처리 | ctrtId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| IncCpcnCtrtRceptView (/cpcn/ctrtrcept/incCpcnCtrtRceptView.do) | 포함 | c:param | 서버 include(c:import) | React: 하위 컴포넌트 |
| /file/fileUploadArr.do (/file/fileUploadArr.do) | 포함 | c:param | 서버 include(c:import) | React: 하위 컴포넌트 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070201_02-001 | FN | 검토의견, 검토일시, 검토자 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070201_02-002 | FN | '목록' 목록에 회의록, 회의록제목, 회의장소, 회의시작일시, 회의종료일시, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070201_02-003 | FN | 회의록 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070201_02-004 | FN | '목록' 목록에 업체 명, 응찰 여부, 입찰가, 종합평가점수, 우선순위, 체결 여부, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070201_02-005 | FN | '목록' 목록에 문서번호, 문서제목, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPW_070201_02-006 | FN | 입찰 명, 입찰 지명 업체, 특이 사항, 관련문서 (그룹웨어), 계약서 스캔본 첨부문서, 계약서 품의/인장 첨부문서 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #6, ③ |
| REQ-FN-CPW_070201_02-007 | FN | [반려] 기능을 제공해야 한다 — 수정 처리 (/cpcn/ctrtrslt/updateSttus.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070201_02-008 | FN | [승인] 기능을 제공해야 한다 — 수정 처리 (/cpcn/ctrtrslt/updateSttus.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070201_02-009 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrslt/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070201_02-010 | FN | [임시저장] 기능을 제공해야 한다 — 저장 (/cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070201_02-011 | FN | [확정] 기능을 제공해야 한다 — 저장 (/cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/update.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_070201_02-012 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070201_02-013 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070201_02-014 | DT | 화면에서 사용하는 서버 요청 6건(/cpcn/ctrtrslt/regist.do, /cpcn/ctrtrslt/modify.do, /cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070201_02-015 | SC | 버튼유형(COM_020) 권한에 따라 [반려, 승인, 목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070201_02-016 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [CPW_070201_03] 계약결과 등록 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070201_03 / 계약결과 등록 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltView.jsp (228 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /cpcn/ctrtrcept/incCpcnCtrtRceptView.do, /file/fileList.do, /sanctn/incSanctn.do |
| 진입 경로 | CpcnCtrtRsltController.view → /cpcn/ctrtrslt/view.do |
| 호출 파라미터 | ctrtId, sttusCdId |
| 화면 목적 | 관리부서 담당자가 계약결과 등록 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 데이터: ${mlist} | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L43-L73 |
| 입력/표시 영역 — 표 #2 | 회의록 | 항목 1개 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L33-L76 |
| 목록 영역 — 표 #3 | 그리드(7개 컬럼) | 데이터: ${br.typeList} | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L106-L148 |
| 목록 영역 — 표 #4 | 그리드(2개 컬럼) | 데이터: ${br.rsltGwdocTypeList} | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L162-L183 |
| 입력/표시 영역 — 표 #5 | 입찰 명, 입찰 지명 업체, 특이 사항, 관련문서 (그룹웨어), 계약서 스캔본 첨부문서, 계약서 품의/인장 첨부문서 | 항목 6개 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L91-L211 |
| 포함 영역 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | 서버 include 부분화면 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L23 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L193 |
| 포함 영역 | /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L14 |
| 버튼 영역 | 목록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L217-L220 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 회의록 | mtgId | 출력(그리드) | - | - | - | ${mlist[].mtgId} | - | 목록 표 #1 L43 |
| 2 | 회의록제목 | mtgSj | 출력(그리드) | - | - | - | ${mlist[].mtgSj} | - | 목록 표 #1 L43 |
| 3 | 회의장소 | mtgPlace | 출력(그리드) | - | - | - | ${mlist[].mtgPlace} | - | 목록 표 #1 L43 |
| 4 | 회의시작일시 | mtgBgndt | 출력(그리드) | - | - | - | ${mlist[].mtgBgndt} | - | 목록 표 #1 L43 |
| 5 | 회의종료일시 | mtgEnddt | 출력(그리드) | - | - | - | ${mlist[].mtgEnddt} | - | 목록 표 #1 L43 |
| 6 | 업체 명 | entNm | 출력(그리드) | - | - | - | ${br.typeList[].entNm} | - | 목록 표 #3 L106 |
| 7 | 응찰 여부 | entendAt | 출력(그리드) | - | - | - | ${br.typeList[].entendAt} | - | 목록 표 #3 L106 |
| 8 | 입찰가 | bidPc | 출력(그리드) | - | - | - | ${br.typeList[].bidPc} | - | 목록 표 #3 L106 |
| 9 | 종합평가점수 | evlScore | 출력(그리드) | - | - | - | ${br.typeList[].evlScore} | - | 목록 표 #3 L106 |
| 10 | 우선순위 | priorRank | 출력(그리드) | - | - | - | ${br.typeList[].priorRank} | - | 목록 표 #3 L106 |
| 11 | 체결 여부 | cnclsAt | 출력(그리드) | - | - | - | ${br.typeList[].cnclsAt} | - | 목록 표 #3 L106 |
| 12 | 비고 | rm | 출력(그리드) | - | - | - | ${br.typeList[].rm} | - | 목록 표 #3 L106 |
| 13 | 문서번호 | docNo | 출력(그리드) | - | - | - | ${br.rsltGwdocTypeList[].docNo} | - | 목록 표 #4 L162 |
| 14 | 문서제목 | docSj | 출력(그리드) | - | - | - | ${br.rsltGwdocTypeList[].docSj} | - | 목록 표 #4 L162 |
| 15 | 입찰 명 | ctrtNm | 표시(조회) | - | - | - | ${cpcnCtrtRsltVO.ctrtNm} | - | 출력 · 표 #5 L91 |
| 16 | 특이 사항 | bidId | 표시(조회) | - | - | - | ${cpcnCtrtRsltVO.bidId} | - | 출력 · 표 #5 L91 |
| 17 | 특이 사항 | partclrMatter | 표시(조회) | - | - | 최대 4000 byte | ${cpcnCtrtRsltVO.partclrMatter} | - | 출력 · 표 #5 L91 |
| 18 | 계약서 스캔본 첨부문서 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #5 L91 |
| 19 | 계약서 품의/인장 첨부문서 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #5 L91 |
| 20 | ctrtId | ctrtId | hidden | - | - | - | ${cpcnCtrtRsltVO.ctrtId} | - | 화면 간 전달 값 · L9 |
| 21 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcnCtrtRsltVO.sttusCdId} | - | 화면 간 전달 값 · L10 |
| 22 | bidIdArr | bidIdArr | hidden | - | - | - | ${cpcnCtrtRsltVO.bidIdArr} | - | 화면 간 전달 값 · L90 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcn/ctrtrslt/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L217 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcn/ctrtrslt/modify.do / goAction | 페이지 이동(새로고침) | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L219 |
| 3 | 삭제 | click | 삭제 처리 | form submit(POST) | /cpcn/ctrtrslt/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L220 |
| 4 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L63 |
| 5 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L64 |
| 6 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L67 |
| 7 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L68 |
| 8 | td | click | fn_mtgViewPopup('${r.mtgUrl}') | 팝업(window.open) | fn_mtgViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L69 |
| 9 | td | click | fn_docViewPopup('${glist.docUrl}') | 팝업(window.open) | fn_docViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L176 |
| 10 | td | click | fn_docViewPopup('${glist.docUrl}') | 팝업(window.open) | fn_docViewPopup | 팝업 표시 → 선택 값 콜백 반영 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L179 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcnCtrtRsltVO.sttusCdId}"> | 데이터 존재 여부에 따른 표시 — empty cpcnCtrtRsltVO.sttusCdId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${!empty cpcnCtrtRsltVO.sanctnId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcnCtrtRsltVO.sanctnId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L12 |
| JSTL <c:if> | <c:if test="${cpcnCtrtRsltVO.calBtn}"> | 조건부 표시 — cpcnCtrtRsltVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L218 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.entendAt eq 'Y'}"> | 조건부 표시 — brlist.entendAt eq 'Y' | 삼항 연산자/switch 렌더링 | L131 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.entendAt eq 'N'}"> | 조건부 표시 — brlist.entendAt eq 'N' | 삼항 연산자/switch 렌더링 | L132 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.cnclsAt eq 'Y'}"> | 조건부 표시 — brlist.cnclsAt eq 'Y' | 삼항 연산자/switch 렌더링 | L140 |
| JSTL <c:choose>/<c:when> | <c:when test="${brlist.cnclsAt eq 'N'}"> | 조건부 표시 — brlist.cnclsAt eq 'N' | 삼항 연산자/switch 렌더링 | L141 |
| JSTL <c:forEach> | <c:forEach items="${mlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L61 |
| JSTL <c:forEach> | <c:forEach items="${bidList}" var="br"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L85 |
| JSTL <c:forEach> | <c:forEach items="${br.typeList}" var="brlist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L126 |
| JSTL <c:forEach> | <c:forEach items="${br.rsltGwdocTypeList}" var="glist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L174 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| <spring:message> | 다국어 메시지 키 29건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L29 |
| <form:form> | <form:form commandName="cpcnCtrtRsltVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (ctrtId, sttusCdId, bidIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(결재 정보·결재 처리 영역) | <SanctnPanel /> | L14 |
| <c:import> | <c:import url="/cpcn/ctrtrcept/incCpcnCtrtRceptView.do"> | 서버 측 부분화면 포함(부분화면) | 하위 컴포넌트 | L23 |
| <c:import> | <c:import url="/file/fileList.do"> (외 동일 1건) | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L193 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L217 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcnCtrtRsltList (/cpcn/ctrtrslt/list.do) | 이동 | ctrtId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcnCtrtRsltRegist (/cpcn/ctrtrslt/modify.do) | 이동 | ctrtId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcn/ctrtrslt/delete.do) | 처리 | ctrtId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| IncCpcnCtrtRceptView (/cpcn/ctrtrcept/incCpcnCtrtRceptView.do) | 포함 | c:param | 서버 include(c:import) | React: 하위 컴포넌트 |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| IncSanctn, IncSanctnBase (/sanctn/incSanctn.do) | 포함 | c:param | 서버 include(c:import) | React: <SanctnPanel /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070201_03-001 | FN | '목록' 목록에 회의록, 회의록제목, 회의장소, 회의시작일시, 회의종료일시 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070201_03-002 | FN | 회의록 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070201_03-003 | FN | '목록' 목록에 업체 명, 응찰 여부, 입찰가, 종합평가점수, 우선순위, 체결 여부, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070201_03-004 | FN | '목록' 목록에 문서번호, 문서제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070201_03-005 | FN | 입찰 명, 입찰 지명 업체, 특이 사항, 관련문서 (그룹웨어), 계약서 스캔본 첨부문서, 계약서 품의/인장 첨부문서 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPW_070201_03-006 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrslt/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070201_03-007 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcn/ctrtrslt/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070201_03-008 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcn/ctrtrslt/delete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_070201_03-009 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070201_03-010 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070201_03-011 | DT | 화면에서 사용하는 서버 요청 4건(/cpcn/ctrtrslt/view.do, /cpcn/ctrtrslt/delete.do, /cpcn/ctrtrslt/list.do, /cpcn/ctrtrslt/modify.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070201_03-012 | BR | 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpcnCtrtRsltVO.calBtn). | 유지 | 상 | ④-2, ⑤, 6.1 |
| REQ-SC-CPW_070201_03-013 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070201_03-014 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_070201_01 | /cpcn/ctrtrslt/list.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRsltList | CpcnCtrtRsltController.list (GenericController) | 목록 조회 |
| 2 | CPW_070201_01 | /cpcn/ctrtrslt/search.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRsltList | CpcnCtrtRsltController.search (GenericController) | 목록 조회 |
| 3 | CPW_070201_01 | /cpcn/ctrtrslt/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpcnCtrtRsltController.exceldown (GenericController) | 엑셀 다운로드 |
| 4 | CPW_070201_01 | /cpcn/ctrtrslt/modify.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRsltRegist | CpcnCtrtRsltController.modify (GenericController) | 수정 화면 |
| 5 | CPW_070201_01 | /cpcn/ctrtrslt/view.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcnCtrtRsltView | CpcnCtrtRsltController.view (GenericController) | 상세 조회 |
| 6 | CPW_070201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 7 | CPW_070201_02 | /cpcn/ctrtrslt/regist.do | POST | 화면 진입(GET/POST) | exmntOpn, exmntDt, exmntUserNm, ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | ModelAndView → CpcnCtrtRsltRegist | CpcnCtrtRsltController.regist (GenericController) | 등록 화면 |
| 8 | CPW_070201_02 | /cpcn/ctrtrslt/modify.do | POST | 화면 진입(GET/POST) | exmntOpn, exmntDt, exmntUserNm, ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | ModelAndView → CpcnCtrtRsltRegist | CpcnCtrtRsltController.modify (GenericController) | 수정 화면 |
| 9 | CPW_070201_02 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpcnCtrtRceptController.incCpcnCtrtRceptView | 상세 조회 |
| 10 | CPW_070201_02 | /cpcn/ctrtrslt/insert.do | POST | form submit(POST) | exmntOpn, exmntDt, exmntUserNm, ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | redirect / ModelAndView | CpcnCtrtRsltController.insert (GenericController) | 등록 처리 |
| 11 | CPW_070201_02 | /cpcn/ctrtrslt/list.do | POST | form submit(POST) | exmntOpn, exmntDt, exmntUserNm, ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | ModelAndView → CpcnCtrtRsltList | CpcnCtrtRsltController.list (GenericController) | 목록 조회 |
| 12 | CPW_070201_02 | /cpcn/ctrtrslt/update.do | POST | form submit(POST) | exmntOpn, exmntDt, exmntUserNm, ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | redirect / ModelAndView | CpcnCtrtRsltController.update (GenericController) | 수정 처리 |
| 13 | CPW_070201_02 | /cpcn/ctrtrslt/updateSttus.do | POST | form submit(POST) | exmntOpn, exmntDt, exmntUserNm, ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | redirect / ModelAndView | CpcnCtrtRsltController.updateSttus (GenericController) | 수정 처리 |
| 14 | CPW_070201_02 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 업로드 |
| 15 | CPW_070201_03 | /cpcn/ctrtrslt/view.do | POST | 화면 진입(GET/POST) | ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | ModelAndView → CpcnCtrtRsltView | CpcnCtrtRsltController.view (GenericController) | 상세 조회 |
| 16 | CPW_070201_03 | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpcnCtrtRceptController.incCpcnCtrtRceptView | 상세 조회 |
| 17 | CPW_070201_03 | /cpcn/ctrtrslt/delete.do | POST | form submit(POST) | ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | redirect / ModelAndView | CpcnCtrtRsltController.delete (GenericController) | 삭제 처리 |
| 18 | CPW_070201_03 | /cpcn/ctrtrslt/list.do | POST | form submit(POST) | ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | ModelAndView → CpcnCtrtRsltList | CpcnCtrtRsltController.list (GenericController) | 목록 조회 |
| 19 | CPW_070201_03 | /cpcn/ctrtrslt/modify.do | POST | form submit(POST) | ctrtNm, bidId, partclrMatter, 첨부파일, 첨부파일 | ModelAndView → CpcnCtrtRsltRegist | CpcnCtrtRsltController.modify (GenericController) | 수정 화면 |
| 20 | CPW_070201_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 21 | CPW_070201_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_070201_01 | cpcnCtrtRsltVO, list | /api/cpcn/ctrtrslt | GET | ?srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [ctrtJobNm, chrgDeptNm, chrgUserNm, relateDeptCnt, bidCnt, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070201_01 | /cpcn/ctrtrslt/exceldown.do | /api/cpcn/ctrtrslt/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_070201_02 | bidList, br, brlist, cpcnCtrtRsltVO, glist, mlist, registFlag | /api/cpcn/ctrtrslt/{ctrtId} | GET | path: ctrtId | { cpcnCtrtRsltVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070201_02 | /cpcn/ctrtrslt/insert.do | /api/cpcn/ctrtrslt | POST | CpcnCtrtRsltRegistReq(JSON) | { ctrtId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070201_02 | /cpcn/ctrtrslt/update.do | /api/cpcn/ctrtrslt/{ctrtId} | PUT | CpcnCtrtRsltRegistReq(JSON) | { ctrtId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070201_02 | /cpcn/ctrtrslt/updateSttus.do | /api/cpcn/ctrtrslt/{ctrtId} | PUT | CpcnCtrtRsltRegistReq(JSON) | { ctrtId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070201_03 | bidList, br, brlist, cpcnCtrtRsltReprtVO, cpcnCtrtRsltVO, glist, mlist | /api/cpcn/ctrtrslt/{ctrtId} | GET | path: ctrtId | { cpcnCtrtRsltVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070201_03 | /cpcn/ctrtrslt/delete.do | /api/cpcn/ctrtrslt/{ctrtId} | DELETE | path: ctrtId | 204 No Content | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_030 |  | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_030 | TanStack Query, 세션 동안 유지(제안) |
| COM_021 | 업무상태[5단계] | JSP/JS에 코드값 하드코딩(COM_021_003 등) | /api/codes/COM_021 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| CPW_313 | 클린계약 등록 상태 | JSP/JS에 코드값 하드코딩(CPW_313_003 등) | /api/codes/CPW_313 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_070201_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_070201_02 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070201_03 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070201_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPW_070201_01 | CPW_070201_02 | CPW_070201_03 | 비고 |
|---|---|---|---|---|---|
| TB_CPCN_CTRT_RCEPT | 클린계약 접수 정보 | R, U | R, U | R, U |  |
| TB_CPCN_CTRT_RSLT | 클린계약 결과 정보 | C, R, U | C, R, U | C, R, U |  |
| TB_CPCN_CTRT_RSLT_BID | 클린계약 결과 입찰 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RSLT_BID_ENT | 클린계약 결과 입찰 업체 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RSLT_BID_GWDOC | 클린계약 결과 관련문서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCN_CTRT_RSLT_MTG | 클린계약 결과 OPEN회의 | C, R, D | C, R, D | C, R, D |  |
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R |  |
| TB_COCM_GWMTG | 그룹웨어 회의록 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |
| TB_CPCN_CTRT_RCEPT_BID | 클린계약 접수 입찰정보 | R | R | R |  |
| TB_CPCN_CTRT_RCEPT_BID_ENT | 클린계약 접수 입찰지명업체 | R | R | R |  |
| TB_CPCN_CTRT_RCEPT_DEPT | 클린계약 접수 관련부서 | R | R | R |  |
| TB_CPCN_CTRT_REPRT | 클린계약 결과보고 | R | R | R |  |
| TB_CPCN_CTRT_REPRT_DTLS | 클린계약 결과보고_회의록내역 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_070201_01 | CpcnCtrtRsltController | CpcnCtrtRsltServiceImpl | CpcnCtrtRsltMapper | cpcn/ctrcrslt/CpcnCtrtRsltMapper.xml |
| CPW_070201_02 | CpcnCtrtRsltController | CpcnCtrtRsltServiceImpl | CpcnCtrtRsltMapper | cpcn/ctrcrslt/CpcnCtrtRsltMapper.xml |
| CPW_070201_03 | CpcnCtrtRsltController | CpcnCtrtRsltServiceImpl | CpcnCtrtRsltMapper | cpcn/ctrcrslt/CpcnCtrtRsltMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcn/ctrtrslt | ?srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | CpcnCtrtRsltController.list → CpcnCtrtRsltServiceImpl → CpcnCtrtRsltMapper | { items: [ctrtJobNm, chrgDeptNm, chrgUserNm, relateDeptCnt, bidCnt, updUserNm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrslt/excel | 검색 조건 쿼리 | CpcnCtrtRsltController.exceldown → CpcnCtrtRsltServiceImpl → CpcnCtrtRsltMapper | Blob(xlsx) | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrslt/{ctrtId} | path: ctrtId | CpcnCtrtRsltController.delete → CpcnCtrtRsltServiceImpl → CpcnCtrtRsltMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrslt | CpcnCtrtRsltRegistReq(JSON) | CpcnCtrtRsltController.insert → CpcnCtrtRsltServiceImpl → CpcnCtrtRsltMapper | { ctrtId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcn/ctrtrslt/{ctrtId} | CpcnCtrtRsltRegistReq(JSON) | CpcnCtrtRsltController.updateSttus → CpcnCtrtRsltServiceImpl → CpcnCtrtRsltMapper | { ctrtId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_070201_03 | 조건부 표시: cpcnCtrtRsltVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L219 |

### 6.2 입력값 검증

_해당 없음_

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | n은(는) 필수 입력값입니다. | alert() → Toast | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L363 |
| MSG-002 | 알림 | 반려일때 검토의견은 필수입력 입니다. | alert() → Toast | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L465 |
| MSG-003 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 번호 (common.no) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 회의시작일시 (cpw.cocm.mtgBgndt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 회의장소 (cpw.cocm.mtgPlace) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 참여업체 (cpw.cpcn.bidEnts) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 입찰 방법 (cpw.cpcn.bidMthCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 주관부서 (cpw.cpcn.chrgDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 담당 사용자 (cpw.cpcn.chrgUserId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 클린 계약 결과 (cpw.cpcn.ctrt.result.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 계약업무 (cpw.cpcn.ctrtJob) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 선정업체 (cpw.cpcn.priorEnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 클린계약 결과 목록 (/cpcn/ctrtrslt/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070201_01 |
| 클린계약 결과 검색 (/cpcn/ctrtrslt/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070201_02 |
| 클린계약 결과 상세조회 (/cpcn/ctrtrslt/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070201_03 |
| 클린계약 결과 등록화면 (/cpcn/ctrtrslt/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_070201_04 |
| 클린계약 결과 수정화면 (/cpcn/ctrtrslt/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_070201_05 |
| 클린계약 결과 등록처리 (/cpcn/ctrtrslt/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070201_06 |
| 클린계약 결과 수정처리 (/cpcn/ctrtrslt/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070201_07 |
| 클린계약 결과 삭제처리 (/cpcn/ctrtrslt/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_070201_08 |
| 클린계약 결과 엑셀다운 (/cpcn/ctrtrslt/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_070201_09 |
| 클린계약 결과 엑셀다운 (/cpcn/ctrtrslt/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_070201_10 |
| [수정] 버튼 (CPW_070201_03) | X | 조건부 | 조건부 | JSP <c:if> cpcnCtrtRsltVO.calBtn | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp:L219 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 91곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: bidEntIdArr, bidIdArr, ctrtId, mtgIdArr, sttusCdId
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
| CPW_070201_01 | /cpcn/ctrtrslt/list.do, /cpcn/ctrtrslt/search.do | /cpcn/ctrtrslt | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070201_02 | /cpcn/ctrtrslt/regist.do, /cpcn/ctrtrslt/modify.do | /cpcn/ctrtrslt/new , /cpcn/ctrtrslt/:ctrtId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070201_03 | /cpcn/ctrtrslt/view.do | /cpcn/ctrtrslt/:ctrtId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_070201_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_070201_01, CPW_070201_02, CPW_070201_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_070201_01 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CPW_070201_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_070201_01, CPW_070201_02, CPW_070201_03 |  |
| 공통 | <ConfirmModal /> | confirm() | CPW_070201_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_070201_03 |  |
| 공통 | <SanctnPanel /> | c:import /sanctn/incSanctn.do | CPW_070201_03 |  |
| 업무 | <CpcnCtrtRsltList /> | cpcn/ctrtrslt/CpcnCtrtRsltList.jsp | CPW_070201_01 | 목록 |
| 업무 | <CpcnCtrtRsltRegist /> | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp | CPW_070201_02 | 등록·수정 |
| 업무 | <CpcnCtrtRsltView /> | cpcn/ctrtrslt/CpcnCtrtRsltView.jsp | CPW_070201_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_070201_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_070201_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_070201_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-004 | CPW_070201_02 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-005 | CPW_070201_02 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-006 | CPW_070201_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-007 | CPW_070201_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-008 | CPW_070201_03 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-009 | CPW_070201_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| RSK-005 | 전자결재 연계(결재선·결재 처리·sanctnAfterCall 상태 갱신) 전환 누락 | 상 | 중 | 공통 결재 컴포넌트·API 선행 개발, 상태 흐름 회귀 테스트 |  |
| RSK-006 | 첨부파일 업로드/다운로드 호환(기존 파일 경로·권한) | 중 | 중 | 파일 API 공통화, 기존 첨부 데이터 다운로드 검증 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_070201_01, CPW_070201_02, CPW_070201_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_070201_01 | REQ-FN-CPW_070201_01-001 — 검색 조건(접수상태, 검색구분, 검색어)으로 계약결과 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_01 | REQ-FN-CPW_070201_01-002 — '검색 결과 총 n 건' 목록에 프로젝트 명, 주관부서, 담당 사용자, 프로젝트 관련부서, 입찰 정보, 등록자, 등록일, 결과상태, 결과보고일 컬럼을 표시해야 한 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_01 | REQ-FN-CPW_070201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrslt/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_01 | REQ-FN-CPW_070201_01-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcn/ctrtrslt/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_01 | REQ-FN-CPW_070201_01-005 — 목록 행 선택 시 '수정 화면, 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_01 | REQ-SC-CPW_070201_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_01 | REQ-FN-CPW_070201_01-009 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-001 — 검토의견, 검토일시, 검토자 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-002 — '목록' 목록에 회의록, 회의록제목, 회의장소, 회의시작일시, 회의종료일시, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-003 — 회의록 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-004 — '목록' 목록에 업체 명, 응찰 여부, 입찰가, 종합평가점수, 우선순위, 체결 여부, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-005 — '목록' 목록에 문서번호, 문서제목, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-006 — 입찰 명, 입찰 지명 업체, 특이 사항, 관련문서 (그룹웨어), 계약서 스캔본 첨부문서, 계약서 품의/인장 첨부문서 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-007 — [반려] 기능을 제공해야 한다 — 수정 처리 (/cpcn/ctrtrslt/updateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-008 — [승인] 기능을 제공해야 한다 — 수정 처리 (/cpcn/ctrtrslt/updateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-009 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrslt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-010 — [임시저장] 기능을 제공해야 한다 — 저장 (/cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-011 — [확정] 기능을 제공해야 한다 — 저장 (/cpcn/ctrtrslt/insert.do, /cpcn/ctrtrslt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-SC-CPW_070201_02-015 — 버튼유형(COM_020) 권한에 따라 [반려, 승인, 목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_02 | REQ-FN-CPW_070201_02-016 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-001 — '목록' 목록에 회의록, 회의록제목, 회의장소, 회의시작일시, 회의종료일시 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-002 — 회의록 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-003 — '목록' 목록에 업체 명, 응찰 여부, 입찰가, 종합평가점수, 우선순위, 체결 여부, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-004 — '목록' 목록에 문서번호, 문서제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-005 — 입찰 명, 입찰 지명 업체, 특이 사항, 관련문서 (그룹웨어), 계약서 스캔본 첨부문서, 계약서 품의/인장 첨부문서 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-006 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcn/ctrtrslt/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-007 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcn/ctrtrslt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-008 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcn/ctrtrslt/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-BR-CPW_070201_03-012 — 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpcnCtrtRsltVO.calBtn). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-SC-CPW_070201_03-013 — 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070201_03 | REQ-FN-CPW_070201_03-014 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

