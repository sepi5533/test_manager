# JSP → React 전환 요구사항 정의서 — CPS_060101 회의록 등록

> 근거: `blueit/docs/screen_analize.pdf` 4.16 이해상충방지(현업(집행)부서) No.155 · 메뉴 ID CPS_060101 · 진입 URL `/cpcl/mtg/list.do`  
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
| 포함 범위 | CPS_060101 메뉴(이해상충방지 > 회의록 > 회의록 등록) 화면 JSP 3본: CpclMtgList, CpclMtgRegist, CpclMtgView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_060101_01 | 회의록 등록 목록 | 이해상충방지 > 회의록 > 회의록 등록 | /WEB-INF/jsp/cpcl/mtg/CpclMtgList.jsp | /cpcl/mtg/list.do, /cpcl/mtg/search.do | CpclMtgController.list(), CpclMtgController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_060101_02 | 회의록 등록 등록/수정 | 이해상충방지 > 회의록 > 회의록 등록 | /WEB-INF/jsp/cpcl/mtg/CpclMtgRegist.jsp | /cpcl/mtg/regist.do, /cpcl/mtg/modify.do | CpclMtgController.regist(), CpclMtgController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPS_060101_03 | 회의록 등록 상세 | 이해상충방지 > 회의록 > 회의록 등록 | /WEB-INF/jsp/cpcl/mtg/CpclMtgView.jsp | /cpcl/mtg/view.do | CpclMtgController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |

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

### 3.1 [CPS_060101_01] 회의록 등록 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060101_01 / 회의록 등록 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcl/mtg/CpclMtgList.jsp (117 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcl/mtg/list.do); CpclMtgController.list → /cpcl/mtg/list.do; CpclMtgController.list → /cpcl/mtg/search.do |
| 호출 파라미터 | mtgId |
| 화면 목적 | 현업(집행)부서 담당자가 회의록 등록 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 회의 기간, ~, 이해상충여부, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpcl/mtg/CpclMtgList.jsp:L8-L50 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 페이징 | 행 클릭: fn_view('${r.mtgId}'); | cpcl/mtg/CpclMtgList.jsp:L60-L100 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/mtg/CpclMtgList.jsp:L101 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/mtg/CpclMtgList.jsp:L42-L54 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 회의 기간 | srchBgnym | 텍스트 | N | - | - | ${cpclMtgVO.srchBgnym} | - | 검색 조건 · L12 |
| 2 | ~ | srchEndym | 텍스트 | N | - | - | ${cpclMtgVO.srchEndym} | - | 검색 조건 · L14 |
| 3 | 이해상충여부 | srchUdstdprcpColsnAt | 선택(콤보) | N | 전체 | - | ${cpclMtgVO.srchUdstdprcpColsnAt} | 고정 옵션 | 검색 조건 · L18 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpclMtgVO.srchSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L26 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 회의 제목 | - | ${cpclMtgVO.srchTy} | 고정 옵션 | 검색 조건 · L32 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclMtgVO.srchWrd} | - | 검색 조건 · L39 |
| 7 | 회의일자 | optmDe | 출력(그리드) | - | - | - | ${list[].optmDe} | - | 목록 표 #1 L60 · 정렬키 OPTM_DE |
| 8 | 회의 제목 | mtgSj | 출력(그리드) | - | - | - | ${list[].mtgSj} | - | 목록 표 #1 L60 · 정렬키 MTG_SJ |
| 9 | 이해상충여부 | udstdprcpColsnAt | 출력(그리드) | - | - | - | ${list[].udstdprcpColsnAt} | - | 목록 표 #1 L60 · 정렬키 UDSTDPRCP_COLSN_AT |
| 10 | 참석자 (대내/대외) | atdrnCnt | 출력(그리드) | - | - | - | ${list[].atdrnCnt} | - | 목록 표 #1 L60 · 정렬키 ATDRN_CNT, ATDRN_EXTRL_CNT |
| 11 | 등록자 | mtgUserNm | 출력(그리드) | - | - | - | ${list[].mtgUserNm} | - | 목록 표 #1 L60 · 정렬키 MTG_USER_ID |
| 12 | 등록부서 | mtgDeptNm | 출력(그리드) | - | - | - | ${list[].mtgDeptNm} | - | 목록 표 #1 L60 · 정렬키 MTG_DEPT_ID |
| 13 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L60 · 정렬키 UPD_DE |
| 14 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L60 · 정렬키 STTUS_CD_NM |
| 15 | mtgId | mtgId | hidden | - | - | - | ${cpclMtgVO.mtgId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcl/mtg/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/mtg/CpclMtgList.jsp:L42 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcl/mtg/regist.do / goAction | 페이지 이동(새로고침) | cpcl/mtg/CpclMtgList.jsp:L53 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcl/mtg/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcl/mtg/CpclMtgList.jsp:L54 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcl/mtg/view.do / fn_view | 페이지 이동(새로고침) | cpcl/mtg/CpclMtgList.jsp:L60 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L87 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpclMtgVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (mtgId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L26 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L101 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L42 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L101 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L76 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L108 |

화면 스크립트 함수: `fn_view()` L112

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclMtgRegist (/cpcl/mtg/regist.do) | 이동 | mtgId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpcl/mtg/exceldown.do) | 호출 | mtgId | 파일 다운로드 | React: Blob 다운로드 |
| CpclMtgView (/cpcl/mtg/view.do) | 이동 | mtgId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060101_01-001 | FN | 검색 조건(회의 기간, ~, 이해상충여부, 상태, 검색구분, 검색어)으로 회의록 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_060101_01-002 | FN | '검색 결과 총 n 건' 목록에 회의일자, 회의 제목, 이해상충여부, 참석자 (대내/대외), 등록자, 등록부서, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 회의일자, 회의 제목, 이해상충여부, 참석자 (대내/대외), 등록자, 등록부서, 등록일, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060101_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/mtg/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060101_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/mtg/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060101_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/mtg/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060101_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060101_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_060101_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpcl/mtg/list.do, /cpcl/mtg/search.do, /cpcl/mtg/regist.do, /cpcl/mtg/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060101_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060101_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_060101_02] 회의록 등록 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060101_02 / 회의록 등록 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcl/mtg/CpclMtgRegist.jsp (277 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpclMtgController.regist → /cpcl/mtg/regist.do; CpclMtgController.modify → /cpcl/mtg/modify.do |
| 호출 파라미터 | mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr |
| 화면 목적 | 현업(집행)부서 담당자가 회의록 등록 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cpcl/mtg/CpclMtgRegist.jsp:L21-L106 |
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cpcl/mtg/CpclMtgRegist.jsp:L115-L145 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcl/mtg/CpclMtgRegist.jsp:L14 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcl/mtg/CpclMtgRegist.jsp:L151 |
| 버튼 영역 | 추가, 목록, 임시저장, 결재요청 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/mtg/CpclMtgRegist.jsp:L75-L161 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | atdrnUserId | 출력(그리드) | - | - | - | ${alist[].atdrnUserId} | - | 목록 표 #1 L21 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${alist[].deptNm} | - | 목록 표 #1 L21 |
| 3 | 비고 | atdrnRm | 출력(그리드) | - | - | - | ${alist[].atdrnRm} | - | 목록 표 #1 L21 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L21 |
| 5 | 참석자명 | atdrnExtrlUserSn | 출력(그리드) | - | - | - | ${aelist[].atdrnExtrlUserSn} | - | 목록 표 #2 L115 |
| 6 | 참석자 회사명 | atdrnExtrlCmpnyNm | 출력(그리드) | - | - | - | ${aelist[].atdrnExtrlCmpnyNm} | - | 목록 표 #2 L115 |
| 7 | 비고 | atdrnExtrlRm | 출력(그리드) | - | - | - | ${aelist[].atdrnExtrlRm} | - | 목록 표 #2 L115 |
| 8 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L115 |
| 9 | mtgId | mtgId | hidden | - | - | - | ${cpclMtgVO.mtgId} | - | 화면 간 전달 값 · L10 |
| 10 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclMtgVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 11 | atdrnUserIdArr | atdrnUserIdArr | hidden | - | - | - | ${cpclMtgVO.atdrnUserIdArr} | - | 화면 간 전달 값 · L96 |
| 12 | atdrnUserBgndeArr | atdrnUserBgndeArr | hidden | - | - | - | ${cpclMtgVO.atdrnUserBgndeArr} | - | 화면 간 전달 값 · L97 |
| 13 | atdrnExtrlUserSnArr | atdrnExtrlUserSnArr | hidden | - | - | - | ${cpclMtgVO.atdrnExtrlUserSnArr} | - | 화면 간 전달 값 · L134 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpcl/mtg/CpclMtgRegist.jsp:L75 |
| 2 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setExtrlUserAddRow() | 화면 내 처리 | cpcl/mtg/CpclMtgRegist.jsp:L113, cpcl/mtg/CpclMtgRegist.jsp:L213 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpcl/mtg/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/mtg/CpclMtgRegist.jsp:L159 |
| 4 | 임시저장 | click | 사용자 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /cpcl/mtg/insert.do, /cpcl/mtg/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpcl/mtg/CpclMtgRegist.jsp:L160, cpcl/mtg/CpclMtgRegist.jsp:L228 |
| 5 | 결재요청 | click | 사용자 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /cpcl/mtg/insert.do, /cpcl/mtg/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpcl/mtg/CpclMtgRegist.jsp:L161, cpcl/mtg/CpclMtgRegist.jsp:L228 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpclMtgVO.mtgId}"> | 데이터 존재 여부에 따른 표시 — empty cpclMtgVO.mtgId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpclMtgVO.optmDe}"> | 데이터 존재 여부에 따른 표시 — !empty cpclMtgVO.optmDe | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L43 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="nowDate" value="${ sdate }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L42 |
| JSTL <c:set> | <c:set var="nowDate" value="${ cpclMtgVO.optmDe }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L43 |
| JSTL <c:forEach> | <c:forEach items="${alist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L93 |
| JSTL <c:forEach> | <c:forEach items="${aelist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L131 |
| <spring:message> | 다국어 메시지 키 39건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L30 |
| <form:form> | <form:form commandName="cpclMtgVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L14 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L151 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclMtgVO" staticJavascript="false" xhtml="true" cdata="fa | Commons Validator 클라이언트 검증 스크립트 생성(cpclMtgVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L159 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L151 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L231 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L259 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L75 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L44 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L102 |

화면 스크립트 함수: `fn_setUserInfo()` L197, `fn_setExtrlUserAddRow()` L213, `fn_save()` L228

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpclMtgList (/cpcl/mtg/list.do) | 이동 | mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpcl/mtg/insert.do) | 처리 | mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcl/mtg/update.do) | 처리 | mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060101_02-001 | FN | '표 #1' 목록에 이름, 부서, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060101_02-002 | FN | '표 #2' 목록에 참석자명, 참석자 회사명, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_060101_02-003 | FN | [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060101_02-004 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_060101_02-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/mtg/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060101_02-006 | FN | [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpcl/mtg/insert.do, /cpcl/mtg/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_060101_02-007 | FN | [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpcl/mtg/insert.do, /cpcl/mtg/update.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPS_060101_02-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060101_02-009 | DT | 화면에서 사용하는 서버 요청 7건(/cpcl/mtg/regist.do, /cpcl/mtg/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060101_02-010 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060101_02-011 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_060101_02-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_060101_03] 회의록 등록 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060101_03 / 회의록 등록 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcl/mtg/CpclMtgView.jsp (134 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpclMtgController.view → /cpcl/mtg/view.do |
| 호출 파라미터 | atdrnUserIdArr, atdrnUserBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 회의록 등록 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpcl/mtg/CpclMtgView.jsp:L13-L79 |
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cpcl/mtg/CpclMtgView.jsp:L85-L107 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcl/mtg/CpclMtgView.jsp:L8 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/mtg/CpclMtgView.jsp:L113 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/mtg/CpclMtgView.jsp:L122-L126 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | atdrnUserId | 출력(그리드) | - | - | - | ${alist[].atdrnUserId} | - | 목록 표 #1 L13 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${alist[].deptNm} | - | 목록 표 #1 L13 |
| 3 | 비고 | atdrnRm | 출력(그리드) | - | - | - | ${alist[].atdrnRm} | - | 목록 표 #1 L13 |
| 4 | 참석자명 | atdrnExtrlUserNm | 출력(그리드) | - | - | - | ${aelist[].atdrnExtrlUserNm} | - | 목록 표 #2 L85 |
| 5 | 참석자 회사명 | atdrnExtrlCmpnyNm | 출력(그리드) | - | - | - | ${aelist[].atdrnExtrlCmpnyNm} | - | 목록 표 #2 L85 |
| 6 | 비고 | atdrnExtrlRm | 출력(그리드) | - | - | - | ${aelist[].atdrnExtrlRm} | - | 목록 표 #2 L85 |
| 7 | atdrnUserIdArr | atdrnUserIdArr | hidden | - | - | - | ${cpclMtgVO.atdrnUserIdArr} | - | 화면 간 전달 값 · L70 |
| 8 | atdrnUserBgndeArr | atdrnUserBgndeArr | hidden | - | - | - | ${cpclMtgVO.atdrnUserBgndeArr} | - | 화면 간 전달 값 · L71 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcl/mtg/search.do / goSrchList | 화면 내 처리 | cpcl/mtg/CpclMtgView.jsp:L122 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcl/mtg/regist.do / goAction | 페이지 이동(새로고침) | cpcl/mtg/CpclMtgView.jsp:L123 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpcl/mtg/modify.do / goAction | 페이지 이동(새로고침) | cpcl/mtg/CpclMtgView.jsp:L125 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcl/mtg/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/mtg/CpclMtgView.jsp:L126 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpclMtgVO.calBtn}"> | 조건부 표시 — cpclMtgVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L124 |
| JSTL <c:forEach> | <c:forEach items="${alist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L67 |
| JSTL <c:forEach> | <c:forEach items="${aelist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L99 |
| <spring:message> | 다국어 메시지 키 23건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpclMtgVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (atdrnUserIdArr, atdrnUserBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L70 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L8 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L113 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L123 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L126 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclMtgList (/cpcl/mtg/search.do) | 이동 | atdrnUserIdArr, atdrnUserBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclMtgRegist (/cpcl/mtg/regist.do) | 이동 | atdrnUserIdArr, atdrnUserBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclMtgRegist (/cpcl/mtg/modify.do) | 이동 | atdrnUserIdArr, atdrnUserBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcl/mtg/delete.do) | 처리 | atdrnUserIdArr, atdrnUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060101_03-001 | FN | '표 #1' 목록에 이름, 부서, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060101_03-002 | FN | '표 #2' 목록에 참석자명, 참석자 회사명, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_060101_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/mtg/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060101_03-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/mtg/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060101_03-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/mtg/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060101_03-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/mtg/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060101_03-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060101_03-008 | DT | 화면에서 사용하는 서버 요청 7건(/cpcl/mtg/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcl/mtg/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060101_03-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060101_03-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_060101_03-011 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_060101_01 | /cpcl/mtg/list.do | POST | 화면 진입(GET/POST) | srchBgnym, srchEndym, srchUdstdprcpColsnAt, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclMtgList | CpclMtgController.list (GenericController) | 목록 조회 |
| 2 | CPS_060101_01 | /cpcl/mtg/search.do | POST | 화면 진입(GET/POST) | srchBgnym, srchEndym, srchUdstdprcpColsnAt, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclMtgList | CpclMtgController.list (GenericController) | 목록 조회 |
| 3 | CPS_060101_01 | /cpcl/mtg/regist.do | POST | form submit(POST) | srchBgnym, srchEndym, srchUdstdprcpColsnAt, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclMtgRegist | CpclMtgController.regist (GenericController) | 등록 화면 |
| 4 | CPS_060101_01 | /cpcl/mtg/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpclMtgController.exceldown | 엑셀 다운로드 |
| 5 | CPS_060101_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPS_060101_01 | /cpcl/mtg/view.do | POST | form submit(POST) | srchBgnym, srchEndym, srchUdstdprcpColsnAt, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclMtgView | CpclMtgController.view (GenericController) | 상세 조회 |
| 7 | CPS_060101_02 | /cpcl/mtg/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclMtgRegist | CpclMtgController.regist (GenericController) | 등록 화면 |
| 8 | CPS_060101_02 | /cpcl/mtg/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclMtgRegist | CpclMtgController.modify (GenericController) | 수정 화면 |
| 9 | CPS_060101_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 10 | CPS_060101_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 11 | CPS_060101_02 | /cpcl/mtg/list.do | POST | form submit(POST) | - | ModelAndView → CpclMtgList | CpclMtgController.list (GenericController) | 목록 조회 |
| 12 | CPS_060101_02 | /cpcl/mtg/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpclMtgController.insert (GenericController) | 등록 처리 |
| 13 | CPS_060101_02 | /cpcl/mtg/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpclMtgController.update (GenericController) | 수정 처리 |
| 14 | CPS_060101_03 | /cpcl/mtg/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpclMtgView | CpclMtgController.view (GenericController) | 상세 조회 |
| 15 | CPS_060101_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 16 | CPS_060101_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 17 | CPS_060101_03 | /cpcl/mtg/search.do | POST | 스크립트 처리 | - | ModelAndView → CpclMtgList | CpclMtgController.list (GenericController) | 목록 조회 |
| 18 | CPS_060101_03 | /cpcl/mtg/regist.do | POST | form submit(POST) | - | ModelAndView → CpclMtgRegist | CpclMtgController.regist (GenericController) | 등록 화면 |
| 19 | CPS_060101_03 | /cpcl/mtg/modify.do | POST | form submit(POST) | - | ModelAndView → CpclMtgRegist | CpclMtgController.modify (GenericController) | 수정 화면 |
| 20 | CPS_060101_03 | /cpcl/mtg/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpclMtgController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_060101_01 | list | /api/cpcl/mtg | GET | ?srchBgnym&srchEndym&srchUdstdprcpColsnAt&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [optmDe, mtgSj, udstdprcpColsnAt, atdrnCnt, mtgUserNm, mtgDeptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_060101_01 | /cpcl/mtg/regist.do | /api/cpcl/mtg/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_01 | /cpcl/mtg/exceldown.do | /api/cpcl/mtg/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_01 | /cpcl/mtg/view.do | /api/cpcl/mtg/{mtgId} | GET | path: mtgId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_02 | cpclMtgVO | /api/cpcl/mtg/new | GET | - | { cpclMtgVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_02 | /cpcl/mtg/list.do | /api/cpcl/mtg | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_02 | /cpcl/mtg/update.do | /api/cpcl/mtg/{mtgId} | PUT | body: CpclMtgVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_03 | cpclMtgVO | /api/cpcl/mtg/{atdrnUserIdArr} | GET | path: atdrnUserIdArr | { cpclMtgVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_03 | /cpcl/mtg/search.do | /api/cpcl/mtg | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060101_03 | /cpcl/mtg/regist.do | /api/cpcl/mtg/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_060101_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_060101_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_060101_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPS_060101_01 | CPS_060101_02 | CPS_060101_03 | 비고 |
|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |
| TB_CPCL_MTG | 회의 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCL_MTG_ATDRN | 회의 참석자(대내) | C, R, D | C, R, D | C, R, D |  |
| TB_CPCL_MTG_ATDRN_EXTRL | 회의 참석자(대외) | C, R, D | C, R, D | C, R, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_060101_01 | CpclMtgController | CpclMtgServiceImpl | CpclMtgMapper | cpcl/mtg/CpclMtgMapper.xml |
| CPS_060101_02 | CpclMtgController | CpclMtgServiceImpl | CpclMtgMapper | cpcl/mtg/CpclMtgMapper.xml |
| CPS_060101_03 | CpclMtgController | CpclMtgServiceImpl | CpclMtgMapper | cpcl/mtg/CpclMtgMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcl/mtg | GET | CpclMtgController.list → CpclMtgServiceImpl → CpclMtgMapper | ?srchBgnym&srchEndym&srchUdstdprcpColsnAt&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [optmDe, mtgSj, udstdprcpColsnAt, atdrnCnt, mtgUserNm, mtgDeptNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/mtg/new | GET | CpclMtgController.regist → CpclMtgServiceImpl → CpclMtgMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/mtg/excel | GET | CpclMtgController.exceldown → CpclMtgServiceImpl → CpclMtgMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/mtg/{mtgId} | GET | CpclMtgController.view → CpclMtgServiceImpl → CpclMtgMapper | path: mtgId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/mtg/{mtgId} | PUT | CpclMtgController.update → CpclMtgServiceImpl → CpclMtgMapper | body: CpclMtgVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/mtg/{atdrnUserIdArr} | GET | CpclMtgController.view → CpclMtgServiceImpl → CpclMtgMapper | path: atdrnUserIdArr | { cpclMtgVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_060101_03 | 조건부 표시: cpclMtgVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/mtg/CpclMtgView.jsp:L125 |
| BR-002 | CPS_060101_03 | 조건부 표시: cpclMtgVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/mtg/CpclMtgView.jsp:L126 |
| BR-003 | 전 화면 | comSave() — 저장 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclMtgServiceImpl.java:L62 |
| BR-004 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclMtgServiceImpl.java:L93 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 회의 제목(mtgSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 회의일자(optmDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 소요시간(reqreTime) | 최대 100 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 회의장소(mtgPlace) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 회의목적(mtgPurps) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 이해상충여부(udstdprcpColsnAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 주요내용(mtgCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| atdrnUserIdArr.length == 0 && atdrnExtrlUserSnArr.length == 0 | 스크립트 검증 | 참석자를 선택해주세요. | JS | Zod refine / 서버 검증 | cpcl/mtg/CpclMtgRegist.jsp:L258 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 참석자를 선택해주세요. | alert() → Toast | cpcl/mtg/CpclMtgRegist.jsp:L259 |
| MSG-002 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpcl/mtg/CpclMtgView.jsp:L126 |
| MSG-003 | 서버 | 회의일자 (cpw.cl.mtg.optmDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 소요시간 (cpw.cl.mtg.reqreTime) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 회의장소 (cpw.cl.mtg.mtgPlace) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 회의목적 (cpw.cl.mtg.mtgPurps) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 이해상충여부 (cpw.cl.mtg.udstdprcpColsnAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 참석자 (cpw.cl.mtg.atdrn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 대내 (cpw.cl.mtg.inner) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 대외 (cpw.cl.mtg.extrl) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 회의 제목 (cpw.cl.mtg.mtgSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 주요내용 (cpw.cl.mtg.mtgCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 등록일 (common.rgsDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 회의록 등록자 (cpw.cl.mtg.mtgUserId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 회의록 등록부서 (cpw.cl.mtg.mtgDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 회의 정보 (cpw.cl.mtg.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 회의 목록 (/cpcl/mtg/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_060101_01 |
| 회의 검색 (/cpcl/mtg/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_060101_02 |
| 회의 상세조회 (/cpcl/mtg/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_060101_03 |
| 회의 등록화면 (/cpcl/mtg/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_060101_04 |
| 회의 수정화면 (/cpcl/mtg/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_060101_05 |
| 회의 입력처리 (/cpcl/mtg/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_060101_06 |
| 회의 수정처리 (/cpcl/mtg/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_060101_07 |
| 회의 삭제처리 (/cpcl/mtg/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_060101_08 |
| 회의 엑셀다운 (/cpcl/mtg/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_060101_09 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 47곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: mtgId, sttusCdId, atdrnUserIdArr, atdrnUserBgndeArr, atdrnExtrlUserSnArr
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
| CPS_060101_01 | /cpcl/mtg/list.do, /cpcl/mtg/search.do | /cpcl/mtg | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060101_02 | /cpcl/mtg/regist.do, /cpcl/mtg/modify.do | /cpcl/mtg/new , /cpcl/mtg/:mtgId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060101_03 | /cpcl/mtg/view.do | /cpcl/mtg/:atdrnUserIdArr | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_060101_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_060101_01, CPS_060101_02, CPS_060101_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_060101_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_060101_01, CPS_060101_02, CPS_060101_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_060101_01 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_060101_02, CPS_060101_03 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPS_060101_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_060101_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_060101_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_060101_02, CPS_060101_03 |  |
| 업무 | <CpclMtgList /> | cpcl/mtg/CpclMtgList.jsp | CPS_060101_01 | 목록 |
| 업무 | <CpclMtgRegist /> | cpcl/mtg/CpclMtgRegist.jsp | CPS_060101_02 | 등록·수정 |
| 업무 | <CpclMtgView /> | cpcl/mtg/CpclMtgView.jsp | CPS_060101_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_060101_01, CPS_060101_02, CPS_060101_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_060101_01, CPS_060101_02, CPS_060101_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_060101_02, CPS_060101_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_060101_01, CPS_060101_02, CPS_060101_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_060101_01 | REQ-FN-CPS_060101_01-001 — 검색 조건(회의 기간, ~, 이해상충여부, 상태, 검색구분, 검색어)으로 회의록 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-FN-CPS_060101_01-002 — '검색 결과 총 n 건' 목록에 회의일자, 회의 제목, 이해상충여부, 참석자 (대내/대외), 등록자, 등록부서, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 회의일자, 회의 제목, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-FN-CPS_060101_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/mtg/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-FN-CPS_060101_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/mtg/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-FN-CPS_060101_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/mtg/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-FN-CPS_060101_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-SC-CPS_060101_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_01 | REQ-FN-CPS_060101_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-001 — '표 #1' 목록에 이름, 부서, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-002 — '표 #2' 목록에 참석자명, 참석자 회사명, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-003 — [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-004 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/mtg/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-006 — [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpcl/mtg/insert.do, /cpcl/mtg/upd | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-007 — [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /cpcl/mtg/insert.do, /cpcl/mtg/upd | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-SC-CPS_060101_02-010 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-011 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_02 | REQ-FN-CPS_060101_02-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-001 — '표 #1' 목록에 이름, 부서, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-002 — '표 #2' 목록에 참석자명, 참석자 회사명, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/mtg/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/mtg/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/mtg/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/mtg/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-SC-CPS_060101_03-009 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060101_03 | REQ-FN-CPS_060101_03-011 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
