# JSP → React 전환 요구사항 정의서 — CPS_060401 계좌신고

> 근거: `blueit/docs/screen_analize.pdf` 4.16 이해상충방지(현업(집행)부서) No.161 · 메뉴 ID CPS_060401 · 진입 URL `/cpcl/satacnut/list.do`  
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
| 포함 범위 | CPS_060401 메뉴(이해상충방지 > 투자상품 거래관리 > 계좌신고) 화면 JSP 3본: CpclSatAcnutList, CpclSatAcnutRegist, CpclSatAcnutView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 자기매매 계좌 관계코드 | 공통코드 CPW_024 — 본인, 배우자, 자녀, 부모, 기타 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_060401_01 | 계좌신고 목록 | 이해상충방지 > 투자상품 거래관리 > 계좌신고 | /WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutList.jsp | /cpcl/satacnut/list.do, /cpcl/satacnut/search.do | CpclSatAcnutController.list(), CpclSatAcnutController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_060401_02 | 계좌신고 등록/수정 | 이해상충방지 > 투자상품 거래관리 > 계좌신고 | /WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutRegist.jsp | /cpcl/satacnut/regist.do, /cpcl/satacnut/modify.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do | CpclSatAcnutController.regist(), CpclSatAcnutController.modify(), CpclSatAcnutController.insert(), CpclSatAcnutController.update() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPS_060401_03 | 계좌신고 상세 | 이해상충방지 > 투자상품 거래관리 > 계좌신고 | /WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutView.jsp | /cpcl/satacnut/view.do | CpclSatAcnutController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |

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

### 3.1 [CPS_060401_01] 계좌신고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060401_01 / 계좌신고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutList.jsp (114 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcl/satacnut/list.do); CpclSatAcnutController.list → /cpcl/satacnut/list.do; CpclSatAcnutController.list → /cpcl/satacnut/search.do |
| 호출 파라미터 | acnutId, aplcntUserId |
| 화면 목적 | 현업(집행)부서 담당자가 계좌신고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 등록기간, ~, 계좌 보유여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpcl/satacnut/CpclSatAcnutList.jsp:L9-L50 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 페이징 | 행 클릭: fn_view('${r.acnutId}'); | cpcl/satacnut/CpclSatAcnutList.jsp:L59-L102 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/satacnut/CpclSatAcnutList.jsp:L103 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satacnut/CpclSatAcnutList.jsp:L43-L54 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 등록기간 | srchBgnde | 날짜 | N | - | date | ${cpclSatAcnutVO.srchBgnde} | - | 검색 조건 · L14 |
| 2 | ~ | srchEndde | 날짜 | N | - | date | ${cpclSatAcnutVO.srchEndde} | - | 검색 조건 · L18 |
| 3 | 계좌 보유여부 | srchAcnutAt | 선택(콤보) | N | 전체 | - | ${cpclSatAcnutVO.srchAcnutAt} | 고정 옵션 | 검색 조건 · L25 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 계좌명 | - | ${cpclSatAcnutVO.srchTy} | 고정 옵션 | 검색 조건 · L33 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclSatAcnutVO.srchWrd} | - | 검색 조건 · L40 |
| 6 | 계좌 보유여부 | acnutAt | 출력(그리드) | - | - | - | ${list[].acnutAt} | - | 목록 표 #1 L59 · 정렬키 ACNUT_AT |
| 7 | 개설일자 | bstblDe | 출력(그리드) | - | - | - | ${list[].bstblDe} | - | 목록 표 #1 L59 · 정렬키 BSTBL_DE |
| 8 | 개설지점 | acnutNo | 출력(그리드) | - | - | - | ${list[].acnutNo} | - | 목록 표 #1 L59 · 정렬키 BSTBL_PLACE |
| 9 | 계좌명 | relateCdNm | 출력(그리드) | - | - | - | ${list[].relateCdNm} | - | 목록 표 #1 L59 · 정렬키 ACNUT_SJ |
| 10 | 계좌번호 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L59 · 정렬키 ACNUT_NO |
| 11 | 본인관계 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L59 · 정렬키 RELATE_CD_ID |
| 12 | 등록일 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L59 · 정렬키 UPD_DT |
| 13 | 상태 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L59 · 정렬키 STTUS_CD_ID |
| 14 | acnutId | acnutId | hidden | - | - | - | ${cpclSatAcnutVO.acnutId} | - | 화면 간 전달 값 · L5 |
| 15 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatAcnutVO.aplcntUserId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcl/satacnut/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satacnut/CpclSatAcnutList.jsp:L43 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcl/satacnut/regist.do / goAction | 페이지 이동(새로고침) | cpcl/satacnut/CpclSatAcnutList.jsp:L53 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcl/satacnut/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcl/satacnut/CpclSatAcnutList.jsp:L54 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcl/satacnut/view.do / fn_view | 페이지 이동(새로고침) | cpcl/satacnut/CpclSatAcnutList.jsp:L59 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${trgetAt == 'Y'}"> | 조건부 표시 — trgetAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:if> | <c:if test="${r.acnutAt == 'Y'}"> | 조건부 표시 — r.acnutAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L89 |
| JSTL <c:if> | <c:if test="${r.acnutAt == 'N'}"> | 조건부 표시 — r.acnutAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L90 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L86 |
| <spring:message> | 다국어 메시지 키 24건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpclSatAcnutVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L4 |
| <form:hidden> | hidden 필드 2건 (acnutId, aplcntUserId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L5 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L103 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L43 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L103 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L75 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L14 |

화면 스크립트 함수: `fn_view()` L110

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatAcnutRegist (/cpcl/satacnut/regist.do) | 이동 | acnutId, aplcntUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpcl/satacnut/exceldown.do) | 호출 | acnutId, aplcntUserId | 파일 다운로드 | React: Blob 다운로드 |
| CpclSatAcnutView (/cpcl/satacnut/view.do) | 이동 | acnutId, aplcntUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060401_01-001 | FN | 검색 조건(등록기간, ~, 계좌 보유여부, 검색구분, 검색어)으로 계좌신고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_060401_01-002 | FN | '검색 결과 총 n 건' 목록에 계좌 보유여부, 개설일자, 개설지점, 계좌명, 계좌번호, 본인관계, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 계좌 보유여부, 개설일자, 개설지점, 계좌명, 계좌번호, 본인관계, 등록일, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060401_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satacnut/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060401_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satacnut/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060401_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satacnut/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060401_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060401_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_060401_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpcl/satacnut/list.do, /cpcl/satacnut/search.do, /cpcl/satacnut/regist.do, /cpcl/satacnut/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060401_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060401_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_060401_02] 계좌신고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060401_02 / 계좌신고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutRegist.jsp (296 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpclSatAcnutController.regist → /cpcl/satacnut/regist.do; CpclSatAcnutController.modify → /cpcl/satacnut/modify.do; CpclSatAcnutController.insert → /cpcl/satacnut/insert.do; CpclSatAcnutController.update → /cpcl/satacnut/update.do |
| 호출 파라미터 | aplcntUserId, acnutId, sttusCdId, acnutItemSnArr |
| 화면 목적 | 현업(집행)부서 담당자가 계좌신고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | - | cpcl/satacnut/CpclSatAcnutRegist.jsp:L26-L114 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L18 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L120 |
| 버튼 영역 | 추가, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L78-L147 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 취득일 | acnutItemSn | 출력(그리드) | - | - | - | ${ilist[].acnutItemSn} | - | 목록 표 #1 L26 |
| 2 | 종목명 | itemNm | 출력(그리드) | - | - | - | ${ilist[].itemNm} | - | 목록 표 #1 L26 |
| 3 | 보유수량 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L26 |
| 4 | 취득가액 | acqspc | 출력(그리드) | - | - | - | ${ilist[].acqspc} | - | 목록 표 #1 L26 |
| 5 | 보유사유 | rm | 출력(그리드) | - | - | - | ${ilist[].rm} | - | 목록 표 #1 L26 |
| 6 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L26 |
| 7 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatAcnutVO.aplcntUserId} | - | 화면 간 전달 값 · L13 |
| 8 | acnutId | acnutId | hidden | - | - | - | ${cpclSatAcnutVO.acnutId} | - | 화면 간 전달 값 · L14 |
| 9 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatAcnutVO.sttusCdId} | - | 화면 간 전달 값 · L15 |
| 10 | acnutItemSnArr | acnutItemSnArr | hidden | - | - | - | ${cpclSatAcnutVO.acnutItemSnArr} | - | 화면 간 전달 값 · L103 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_getAddRow() | 화면 내 처리 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L78, cpcl/satacnut/CpclSatAcnutRegist.jsp:L171 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpcl/satacnut/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satacnut/CpclSatAcnutRegist.jsp:L129 |
| 3 | 임시저장 | click | 중복 확인, 등록 처리, 수정 처리 | Ajax POST(동기, JSON) | /cpcl/satacnut/ajaxDuplChk.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L130, cpcl/satacnut/CpclSatAcnutRegist.jsp:L212 |
| 4 | 결재요청 | click | 중복 확인, 등록 처리, 수정 처리 | Ajax POST(동기, JSON) | /cpcl/satacnut/ajaxDuplChk.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L131, cpcl/satacnut/CpclSatAcnutRegist.jsp:L212 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcl/satacnut/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satacnut/CpclSatAcnutRegist.jsp:L132 |
| 6 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L147 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpclSatAcnutVO.acnutId}"> | 데이터 존재 여부에 따른 표시 — empty cpclSatAcnutVO.acnutId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpclSatAcnutVO.acnutId}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatAcnutVO.acnutId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L132 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="aplcntUserId" value="${cpclSatAcnutVO.suserId }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L100 |
| <spring:message> | 다국어 메시지 키 37건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L34 |
| <form:form> | <form:form commandName="cpclSatAcnutVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (aplcntUserId, acnutId, sttusCdId, acnutItemSnArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="relateCdId" queryKey="selectCodeList" paramVal="CPW_024"> | 공통코드 CPW_024(자기매매 계좌 관계코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_024" /> + /api/codes/CPW_024 | L54 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L18 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L120 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclSatAcnutVO" staticJavascript="false" xhtml="true" cdat | Commons Validator 클라이언트 검증 스크립트 생성(cpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L129 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L221 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L120 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L215 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L132 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L52 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L152 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L110 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L48 |

화면 스크립트 함수: `fn_getAddRow()` L171, `fn_checkAcnutAt()` L186, `fn_save()` L212

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatAcnutList (/cpcl/satacnut/list.do) | 이동 | aplcntUserId, acnutId, sttusCdId, acnutItemSnArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 중복 확인 (/cpcl/satacnut/ajaxDuplChk.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 삭제 처리 (/cpcl/satacnut/delete.do) | 처리 | aplcntUserId, acnutId, sttusCdId, acnutItemSnArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060401_02-001 | FN | '표 #1' 목록에 취득일, 종목명, 보유수량, 취득가액, 보유사유, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060401_02-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_060401_02-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satacnut/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060401_02-004 | FN | [임시저장] 기능을 제공해야 한다 — 중복 확인, 등록 처리, 수정 처리 (/cpcl/satacnut/ajaxDuplChk.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060401_02-005 | FN | [결재요청] 기능을 제공해야 한다 — 중복 확인, 등록 처리, 수정 처리 (/cpcl/satacnut/ajaxDuplChk.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_060401_02-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satacnut/delete.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_060401_02-007 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-UI-CPS_060401_02-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPS_060401_02-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_060401_02-010 | DT | 화면에서 사용하는 서버 요청 9건(/cpcl/satacnut/regist.do, /cpcl/satacnut/modify.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060401_02-011 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060401_02-012 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_060401_02-013 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_060401_03] 계좌신고 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060401_03 / 계좌신고 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutView.jsp (123 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpclSatAcnutController.view → /cpcl/satacnut/view.do |
| 호출 파라미터 | aplcntUserId, acnutId, sttusCdId |
| 화면 목적 | 현업(집행)부서 담당자가 계좌신고 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpcl/satacnut/CpclSatAcnutView.jsp:L20-L94 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcl/satacnut/CpclSatAcnutView.jsp:L14 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satacnut/CpclSatAcnutView.jsp:L101 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satacnut/CpclSatAcnutView.jsp:L110-L114 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 취득일 | acqsDe | 출력(그리드) | - | - | - | ${ilist[].acqsDe} | - | 목록 표 #1 L20 |
| 2 | 종목명 | itemNm | 출력(그리드) | - | - | - | ${ilist[].itemNm} | - | 목록 표 #1 L20 |
| 3 | 보유수량 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L20 |
| 4 | 취득가액 | acqspc | 출력(그리드) | - | - | - | ${ilist[].acqspc} | - | 목록 표 #1 L20 |
| 5 | 보유사유 | rm | 출력(그리드) | - | - | - | ${ilist[].rm} | - | 목록 표 #1 L20 |
| 6 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatAcnutVO.aplcntUserId} | - | 화면 간 전달 값 · L9 |
| 7 | acnutId | acnutId | hidden | - | - | - | ${cpclSatAcnutVO.acnutId} | - | 화면 간 전달 값 · L10 |
| 8 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatAcnutVO.sttusCdId} | - | 화면 간 전달 값 · L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcl/satacnut/search.do / goSrchList | 화면 내 처리 | cpcl/satacnut/CpclSatAcnutView.jsp:L110 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcl/satacnut/regist.do / goAction | 페이지 이동(새로고침) | cpcl/satacnut/CpclSatAcnutView.jsp:L111 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpcl/satacnut/modify.do / goAction | 페이지 이동(새로고침) | cpcl/satacnut/CpclSatAcnutView.jsp:L113 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcl/satacnut/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satacnut/CpclSatAcnutView.jsp:L114 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpclSatAcnutVO.acnutId}"> | 데이터 존재 여부에 따른 표시 — empty cpclSatAcnutVO.acnutId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${cpclSatAcnutVO.acnutAt == 'Y'}"> | 조건부 표시 — cpclSatAcnutVO.acnutAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L30 |
| JSTL <c:if> | <c:if test="${cpclSatAcnutVO.acnutAt == 'N'}"> | 조건부 표시 — cpclSatAcnutVO.acnutAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L31 |
| JSTL <c:if> | <c:if test="${!empty cpclSatAcnutVO.dlamt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatAcnutVO.dlamt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L55 |
| JSTL <c:if> | <c:if test="${cpclSatAcnutVO.acnutAt eq 'Y'}"> | 조건부 표시 — cpclSatAcnutVO.acnutAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L62 |
| JSTL <c:if> | <c:if test="${cpclSatAcnutVO.calBtn == true}"> | 조건부 표시 — cpclSatAcnutVO.calBtn == true | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L112 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:forEach> | <c:forEach items="${ilist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L84 |
| <spring:message> | 다국어 메시지 키 23건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L28 |
| <form:form> | <form:form commandName="cpclSatAcnutVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (aplcntUserId, acnutId, sttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L14 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L101 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L111 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L114 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L121 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatAcnutList (/cpcl/satacnut/search.do) | 이동 | aplcntUserId, acnutId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatAcnutRegist (/cpcl/satacnut/regist.do) | 이동 | aplcntUserId, acnutId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatAcnutRegist (/cpcl/satacnut/modify.do) | 이동 | aplcntUserId, acnutId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcl/satacnut/delete.do) | 처리 | aplcntUserId, acnutId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060401_03-001 | FN | '표 #1' 목록에 취득일, 종목명, 보유수량, 취득가액, 보유사유 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060401_03-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satacnut/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060401_03-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satacnut/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060401_03-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/satacnut/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060401_03-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satacnut/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060401_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060401_03-007 | DT | 화면에서 사용하는 서버 요청 7건(/cpcl/satacnut/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcl/satacnut/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060401_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060401_03-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_060401_03-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_060401_01 | /cpcl/satacnut/list.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchAcnutAt, srchTy, srchWrd | ModelAndView → CpclSatAcnutList | CpclSatAcnutController.list | 목록 조회 |
| 2 | CPS_060401_01 | /cpcl/satacnut/search.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchAcnutAt, srchTy, srchWrd | ModelAndView → CpclSatAcnutList | CpclSatAcnutController.list | 목록 조회 |
| 3 | CPS_060401_01 | /cpcl/satacnut/regist.do | POST | form submit(POST) | srchBgnde, srchEndde, srchAcnutAt, srchTy, srchWrd | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.regist (GenericController) | 등록 화면 |
| 4 | CPS_060401_01 | /cpcl/satacnut/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpclSatAcnutController.exceldown | 엑셀 다운로드 |
| 5 | CPS_060401_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPS_060401_01 | /cpcl/satacnut/view.do | POST | form submit(POST) | srchBgnde, srchEndde, srchAcnutAt, srchTy, srchWrd | ModelAndView → CpclSatAcnutView | CpclSatAcnutController.view (GenericController) | 상세 조회 |
| 7 | CPS_060401_02 | /cpcl/satacnut/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.regist (GenericController) | 등록 화면 |
| 8 | CPS_060401_02 | /cpcl/satacnut/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.modify (GenericController) | 수정 화면 |
| 9 | CPS_060401_02 | /cpcl/satacnut/insert.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.insert | 등록 처리 |
| 10 | CPS_060401_02 | /cpcl/satacnut/update.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.update | 수정 처리 |
| 11 | CPS_060401_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 12 | CPS_060401_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 13 | CPS_060401_02 | /cpcl/satacnut/list.do | POST | form submit(POST) | - | ModelAndView → CpclSatAcnutList | CpclSatAcnutController.list | 목록 조회 |
| 14 | CPS_060401_02 | /cpcl/satacnut/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpclSatAcnutController.delete (GenericController) | 삭제 처리 |
| 15 | CPS_060401_02 | /cpcl/satacnut/ajaxDuplChk.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpclSatAcnutController.ajaxDuplChk | 중복 확인 |
| 16 | CPS_060401_03 | /cpcl/satacnut/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclSatAcnutView | CpclSatAcnutController.view (GenericController) | 상세 조회 |
| 17 | CPS_060401_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 18 | CPS_060401_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 19 | CPS_060401_03 | /cpcl/satacnut/search.do | POST | 스크립트 처리 | - | ModelAndView → CpclSatAcnutList | CpclSatAcnutController.list | 목록 조회 |
| 20 | CPS_060401_03 | /cpcl/satacnut/regist.do | POST | form submit(POST) | - | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.regist (GenericController) | 등록 화면 |
| 21 | CPS_060401_03 | /cpcl/satacnut/modify.do | POST | form submit(POST) | - | ModelAndView → CpclSatAcnutRegist | CpclSatAcnutController.modify (GenericController) | 수정 화면 |
| 22 | CPS_060401_03 | /cpcl/satacnut/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpclSatAcnutController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_060401_01 | list | /api/cpcl/satacnut | GET | ?srchBgnde&srchEndde&srchAcnutAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [acnutAt, bstblDe, acnutNo, relateCdNm, updDe, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_060401_01 | /cpcl/satacnut/regist.do | /api/cpcl/satacnut/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_01 | /cpcl/satacnut/exceldown.do | /api/cpcl/satacnut/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_01 | /cpcl/satacnut/view.do | /api/cpcl/satacnut/{acnutId} | GET | path: acnutId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_02 | cpclSatAcnutVO | /api/cpcl/satacnut/new | GET | - | { cpclSatAcnutVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_02 | /cpcl/satacnut/list.do | /api/cpcl/satacnut | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_02 | /cpcl/satacnut/delete.do | /api/cpcl/satacnut/{aplcntUserId} | DELETE | path: aplcntUserId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_02 | /cpcl/satacnut/ajaxDuplChk.do | /api/cpcl/satacnut/duplChk | POST | body: CpclSatAcnutVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_03 | cpclSatAcnutVO | /api/cpcl/satacnut/{aplcntUserId} | GET | path: aplcntUserId | { cpclSatAcnutVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_03 | /cpcl/satacnut/search.do | /api/cpcl/satacnut | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060401_03 | /cpcl/satacnut/regist.do | /api/cpcl/satacnut/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_024 | 자기매매 계좌 관계코드 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_024 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_060401_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_060401_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_060401_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPS_060401_01 | CPS_060401_02 | CPS_060401_03 | 비고 |
|---|---|---|---|---|---|
| TB_CPCL_SAT_ACNUT | 자기매매 계좌신고 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCL_SAT_ACNUT_ITEM | 자기매매 계좌신고_종목 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCL_SAT_ACNUT_ITEM_HIST | 자기매매 계좌신고_종목_이력 | C, D | C, D | C, D |  |
| TB_CPCL_SAT_APLCNT | 자기매매 신고 대상자 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_060401_01 | CpclSatAcnutController | CpclSatAcnutServiceImpl | CpclSatAcnutMapper | cpcl/satacnut/CpclSatAcnutMapper.xml |
| CPS_060401_02 | CpclSatAcnutController | CpclSatAcnutServiceImpl | CpclSatAcnutMapper | cpcl/satacnut/CpclSatAcnutMapper.xml |
| CPS_060401_03 | CpclSatAcnutController | CpclSatAcnutServiceImpl | CpclSatAcnutMapper | cpcl/satacnut/CpclSatAcnutMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcl/satacnut | GET | CpclSatAcnutController.list → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | ?srchBgnde&srchEndde&srchAcnutAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [acnutAt, bstblDe, acnutNo, relateCdNm, updDe, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satacnut/new | GET | CpclSatAcnutController.regist → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satacnut/excel | GET | CpclSatAcnutController.exceldown → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satacnut/{acnutId} | GET | CpclSatAcnutController.view → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | path: acnutId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satacnut/{aplcntUserId} | DELETE | CpclSatAcnutController.delete → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | path: aplcntUserId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satacnut/duplChk | POST | CpclSatAcnutController.ajaxDuplChk → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | body: CpclSatAcnutVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satacnut/{aplcntUserId} | GET | CpclSatAcnutController.view → CpclSatAcnutServiceImpl → CpclSatAcnutMapper | path: aplcntUserId | { cpclSatAcnutVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_060401_01 | 조건부 표시: trgetAt == 'Y' 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satacnut/CpclSatAcnutList.jsp:L53 |
| BR-002 | CPS_060401_01 | 조건부 표시: trgetAt == 'Y' 일 때 [엑셀다운] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satacnut/CpclSatAcnutList.jsp:L54 |
| BR-003 | CPS_060401_02 | 데이터 존재 여부에 따른 표시: !empty cpclSatAcnutVO.acnutId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L132 |
| BR-004 | CPS_060401_03 | 조건부 표시: cpclSatAcnutVO.calBtn == true 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satacnut/CpclSatAcnutView.jsp:L113 |
| BR-005 | CPS_060401_03 | 조건부 표시: cpclSatAcnutVO.calBtn == true 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satacnut/CpclSatAcnutView.jsp:L114 |
| BR-006 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclSatAcnutServiceImpl.java:L85 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 계좌 보유여부(acnutAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| 계좌명(acnutSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| 계좌번호(acnutNo) | 필수, 최대 100 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| 개설일자(bstblDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| 개설지점(bstblPlace) | 필수, 최대 200 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| 본인관계(relateCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| 내용(acnutCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclSatAcnutVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satacnut/CpclSatAcnut.xml |
| duplCheck.resultCd != "S" \|\| duplCheck.resultCd == null){ return; } }else{ if("" == isString($("#relateCdId").val()) | 스크립트 검증 | 본인관계은(는) 필수입력입니다. | JS | Zod refine / 서버 검증 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L222 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 본인관계은(는) 필수입력입니다. | alert() → Toast | cpcl/satacnut/CpclSatAcnutRegist.jsp:L227 |
| MSG-002 | 알림 | 취득일은(는) 필수입력입니다. | alert() → Toast | cpcl/satacnut/CpclSatAcnutRegist.jsp:L252 |
| MSG-003 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L280 |
| MSG-004 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpcl/satacnut/CpclSatAcnutRegist.jsp:L132 |
| MSG-005 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 사용할수 없는 계좌번호입니다. (cpw.cl.sat.msg.unuse.acnutNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 신고 대상자 (cpw.cl.sat.aplcntUser) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 대상자 부서 (cpw.cl.sat.aplcntDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 계좌 보유여부 (cpw.cl.sat.acnutAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 개설일자 (cpw.cl.sat.bstblDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 개설지점 (cpw.cl.sat.bstblPlace) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 계좌명 (cpw.cl.sat.acnutSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 계좌번호 (cpw.cl.sat.acnutNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 본인관계 (cpw.cl.sat.relateCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 등록일 (common.rgsDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 등록자 (common.rgsUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 계좌신고 현황 (cpw.cl.sat.acnut.excelFileNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 계좌신고 목록 (cpw.cl.sat.acnut.excelListNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 계좌신고 목록 (/cpcl/satacnut/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_060401_01 |
| 계좌신고 검색 (/cpcl/satacnut/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_060401_02 |
| 계좌신고 상세조회 (/cpcl/satacnut/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_060401_03 |
| 계좌신고 등록화면 (/cpcl/satacnut/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_060401_04 |
| 계좌신고 수정화면 (/cpcl/satacnut/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_060401_05 |
| 계좌신고 입력처리 (/cpcl/satacnut/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_060401_06 |
| 계좌신고 수정처리 (/cpcl/satacnut/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_060401_07 |
| 계좌신고 삭제처리 (/cpcl/satacnut/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_060401_08 |
| 계좌신고 엑셀다운로드 (/cpcl/satacnut/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_060401_09 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 27곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: acnutId, aplcntUserId, sttusCdId, acnutItemSnArr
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
| CPS_060401_01 | /cpcl/satacnut/list.do, /cpcl/satacnut/search.do | /cpcl/satacnut | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060401_02 | /cpcl/satacnut/regist.do, /cpcl/satacnut/modify.do, /cpcl/satacnut/insert.do, /cpcl/satacnut/update.do | /cpcl/satacnut/new , /cpcl/satacnut/:aplcntUserId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060401_03 | /cpcl/satacnut/view.do | /cpcl/satacnut/:aplcntUserId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_060401_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_060401_01, CPS_060401_02, CPS_060401_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_060401_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_060401_01, CPS_060401_02, CPS_060401_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_060401_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_060401_02, CPS_060401_03 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_060401_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_060401_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_060401_02, CPS_060401_03 |  |
| 업무 | <CpclSatAcnutList /> | cpcl/satacnut/CpclSatAcnutList.jsp | CPS_060401_01 | 목록 |
| 업무 | <CpclSatAcnutRegist /> | cpcl/satacnut/CpclSatAcnutRegist.jsp | CPS_060401_02 | 등록·수정 |
| 업무 | <CpclSatAcnutView /> | cpcl/satacnut/CpclSatAcnutView.jsp | CPS_060401_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_060401_01, CPS_060401_02, CPS_060401_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_060401_01, CPS_060401_02, CPS_060401_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_060401_02 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | CPS_060401_02, CPS_060401_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_060401_01, CPS_060401_02, CPS_060401_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_060401_01 | REQ-FN-CPS_060401_01-001 — 검색 조건(등록기간, ~, 계좌 보유여부, 검색구분, 검색어)으로 계좌신고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-FN-CPS_060401_01-002 — '검색 결과 총 n 건' 목록에 계좌 보유여부, 개설일자, 개설지점, 계좌명, 계좌번호, 본인관계, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 계좌 보유여부, 개설일자, 개설지점 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-FN-CPS_060401_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satacnut/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-FN-CPS_060401_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satacnut/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-FN-CPS_060401_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satacnut/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-FN-CPS_060401_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-SC-CPS_060401_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_01 | REQ-FN-CPS_060401_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-001 — '표 #1' 목록에 취득일, 종목명, 보유수량, 취득가액, 보유사유, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satacnut/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-004 — [임시저장] 기능을 제공해야 한다 — 중복 확인, 등록 처리, 수정 처리 (/cpcl/satacnut/ajaxDuplChk.do, /cpcl/satacnut/insert.do, / | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-005 — [결재요청] 기능을 제공해야 한다 — 중복 확인, 등록 처리, 수정 처리 (/cpcl/satacnut/ajaxDuplChk.do, /cpcl/satacnut/insert.do, / | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satacnut/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-007 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-SC-CPS_060401_02-011 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-012 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_02 | REQ-FN-CPS_060401_02-013 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-001 — '표 #1' 목록에 취득일, 종목명, 보유수량, 취득가액, 보유사유 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satacnut/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satacnut/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/satacnut/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satacnut/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-SC-CPS_060401_03-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060401_03 | REQ-FN-CPS_060401_03-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
