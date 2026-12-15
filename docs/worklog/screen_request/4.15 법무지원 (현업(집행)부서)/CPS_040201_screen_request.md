# JSP → React 전환 요구사항 정의서 — CPS_040201 자문/심사 의뢰

> 근거: `blueit/docs/screen_analize.pdf` 4.15 법무지원(현업(집행)부서) No.150 · 메뉴 ID CPS_040201 · 진입 URL `/cpjs/lglreqest/list.do`  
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
| 포함 범위 | CPS_040201 메뉴(법무지원 > 법률 자문/심사 > 자문/심사 의뢰) 화면 JSP 3본: CpjsLglReqestList, CpjsLglReqestRegist, CpjsLglReqestView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 검토구분 | 공통코드 CPW_066 — 계약서검토, 법률자문 |
| 업무상태[7단계] | 공통코드 COM_023 — 작성, 회수, 진행, 반려, 승인요청, 승인반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_040201_01 | 자문/심사 의뢰 목록 | 법무지원 > 법률 자문/심사 > 자문/심사 의뢰 | /WEB-INF/jsp/cpjs/lglreqest/CpjsLglReqestList.jsp | /cpjs/lglreqest/list.do, /cpjs/lglreqest/search.do | CpjsLglReqestController.list(), CpjsLglReqestController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPS_040201_02 | 자문/심사 의뢰 등록/수정 | 법무지원 > 법률 자문/심사 > 자문/심사 의뢰 | /WEB-INF/jsp/cpjs/lglreqest/CpjsLglReqestRegist.jsp | /cpjs/lglreqest/regist.do, /cpjs/lglreqest/modify.do | CpjsLglReqestController.regist(), CpjsLglReqestController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPS_040201_03 | 자문/심사 의뢰 상세 | 법무지원 > 법률 자문/심사 > 자문/심사 의뢰 | /WEB-INF/jsp/cpjs/lglreqest/CpjsLglReqestView.jsp | /cpjs/lglreqest/view.do | CpjsLglReqestController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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

### 3.1 [CPS_040201_01] 자문/심사 의뢰 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_040201_01 / 자문/심사 의뢰 목록 |
| JSP 경로 | /WEB-INF/jsp/cpjs/lglreqest/CpjsLglReqestList.jsp (93 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpjs/lglreqest/list.do); CpjsLglReqestController.list → /cpjs/lglreqest/list.do; CpjsLglReqestController.list → /cpjs/lglreqest/search.do |
| 호출 파라미터 | lglReqestId |
| 화면 목적 | 현업(집행)부서 담당자가 자문/심사 의뢰 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 의뢰년도, 검토구분, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpjs/lglreqest/CpjsLglReqestList.jsp:L8-L35 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.lglReqestId}'); | cpjs/lglreqest/CpjsLglReqestList.jsp:L43-L80 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpjs/lglreqest/CpjsLglReqestList.jsp:L81 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpjs/lglreqest/CpjsLglReqestList.jsp:L30-L38 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 의뢰년도 | srchYy | 텍스트 | N | - | - | ${cpjsLglReqestVO.srchYy} | - | 검색 조건 · L10 |
| 2 | 검토구분 | srchExmntCdId | 선택(콤보) | N | 전체 | - | ${cpjsLglReqestVO.srchExmntCdId} | 공통코드 CPW_066(검토구분) | 검색 조건 · L13 |
| 3 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpjsLglReqestVO.srchSttusCdId} | 공통코드 COM_023(업무상태[7단계]) | 검색 조건 · L17 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cpjsLglReqestVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpjsLglReqestVO.srchWrd} | - | 검색 조건 · L27 |
| 6 | 접수번호 | rceptNo | 출력(그리드) | - | - | - | ${list[].rceptNo} | - | 목록 표 #1 L43 · 정렬키 RCEPT_NO |
| 7 | 의뢰일자 | reqestDe | 출력(그리드) | - | - | - | ${list[].reqestDe} | - | 목록 표 #1 L43 · 정렬키 REQEST_DE |
| 8 | 검토구분 | exmntCdNm | 출력(그리드) | - | - | - | ${list[].exmntCdNm} | - | 목록 표 #1 L43 · 정렬키 EXMNT_CD_NM |
| 9 | 제목 | reqestSj | 출력(그리드) | - | - | - | ${list[].reqestSj} | - | 목록 표 #1 L43 · 정렬키 REQEST_SJ |
| 10 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L43 · 정렬키 UPD_DT |
| 11 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L43 · 정렬키 UPD_USER_NM |
| 12 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L43 · 정렬키 STTUS_CD_ID |
| 13 | lglReqestId | lglReqestId | hidden | - | - | - | ${cpjsLglReqestVO.lglReqestId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpjs/lglreqest/search.do / goAction | 페이지 새로고침(목록 재조회) | cpjs/lglreqest/CpjsLglReqestList.jsp:L30 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpjs/lglreqest/regist.do / goAction | 페이지 이동(새로고침) | cpjs/lglreqest/CpjsLglReqestList.jsp:L38 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpjs/lglreqest/view.do / fn_view | 페이지 이동(새로고침) | cpjs/lglreqest/CpjsLglReqestList.jsp:L43 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L68 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpjsLglReqestVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lglReqestId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchExmntCdId" queryKey="selectCodeList" paramVal="CPW_066"> | 공통코드 CPW_066(검토구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_066" /> + /api/codes/CPW_066 | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_023"> | 공통코드 COM_023(업무상태[7단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_023" /> + /api/codes/COM_023 | L17 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L81 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L30 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L81 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L58 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L10 |

화면 스크립트 함수: `fn_view()` L88

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpjsLglReqestRegist (/cpjs/lglreqest/regist.do) | 이동 | lglReqestId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpjsLglReqestView (/cpjs/lglreqest/view.do) | 이동 | lglReqestId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_040201_01-001 | FN | 검색 조건(의뢰년도, 검토구분, 상태, 검색구분, 검색어)으로 자문/심사 의뢰 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_040201_01-002 | FN | '검색 결과 총 n 건' 목록에 접수번호, 의뢰일자, 검토구분, 제목, 등록일, 등록자, 상태 컬럼을 표시해야 한다 (정렬: 접수번호, 의뢰일자, 검토구분, 제목, 등록일, 등록자, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_040201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpjs/lglreqest/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_040201_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpjs/lglreqest/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_040201_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPS_040201_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_040201_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpjs/lglreqest/list.do, /cpjs/lglreqest/search.do, /cpjs/lglreqest/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_040201_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPS_040201_02] 자문/심사 의뢰 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_040201_02 / 자문/심사 의뢰 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpjs/lglreqest/CpjsLglReqestRegist.jsp (316 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpjsLglReqestController.regist → /cpjs/lglreqest/regist.do; CpjsLglReqestController.modify → /cpjs/lglreqest/modify.do |
| 호출 파라미터 | lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr |
| 화면 목적 | 현업(집행)부서 담당자가 자문/심사 의뢰 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L128-L158 |
| 목록 영역 — 표 #3 | 그리드(3개 컬럼) | - | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L178-L205 |
| 입력/표시 영역 — 표 #1 | 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목, 의뢰배경 및 사실관계, 질의사항, 검토시 참고사항, 파일첨부, 반려의견, 반려일자, 반려자 | 항목 13개 · 필수 6개 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L21-L105 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L14 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L86 |
| 버튼 영역 | 추가, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L172-L237 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${userTrsmList[].deptNm} | - | 목록 표 #2 L128 |
| 2 | 사용자ID | userId | 출력(그리드) | - | - | - | ${userTrsmList[].userId} | - | 목록 표 #2 L128 |
| 3 | 사용자명 | userNm | 출력(그리드) | - | - | - | ${userTrsmList[].userNm} | - | 목록 표 #2 L128 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L128 |
| 5 | 부서ID | deptId | 출력(그리드) | - | - | - | ${deptTrsmList[].deptId} | - | 목록 표 #3 L178 |
| 6 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${deptTrsmList[].deptNm} | - | 목록 표 #3 L178 |
| 7 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L178 |
| 8 | 검토구분 | exmntCdId | 선택(콤보) | Y | - | - | ${cpjsLglReqestVO.exmntCdId} | 공통코드 CPW_066(검토구분) | 입력 · 표 #1 L21 |
| 9 | 의뢰일자 | reqestDe | 날짜 | Y | - | date | ${cpjsLglReqestVO.reqestDe} | - | 입력 · 표 #1 L21 |
| 10 | 처리기한 | tmlmtDe | 날짜 | Y | - | date | ${cpjsLglReqestVO.tmlmtDe} | - | 입력 · 표 #1 L21 |
| 11 | 공개여부 | othbcAt | 라디오 | Y | - | - | ${cpjsLglReqestVO.othbcAt} | - | 입력 · 표 #1 L21 |
| 12 | 현업담당자 | userId | 표시(조회) | - | - | - | ${user.userId} | - | 출력 · 표 #1 L21 |
| 13 | 현업담당자 | userBgnde | 표시(조회) | - | - | date | ${user.userBgnde} | - | 출력 · 표 #1 L21 |
| 14 | 현업담당자 | userNm | 표시(조회) | - | - | - | ${user.userNm} | - | 출력 · 표 #1 L21 |
| 15 | 현업담당자 | userCd | 표시(조회) | - | - | - | ${user.userCd} | - | 출력 · 표 #1 L21 |
| 16 | 제목 | reqestSj | 텍스트 | Y | - | 최대 500 byte | ${cpjsLglReqestVO.reqestSj} | - | 입력 · 표 #1 L21 |
| 17 | 의뢰배경 및 사실관계 | reqestBcrn | 장문(textarea) | N | - | 최대 4000 byte | ${cpjsLglReqestVO.reqestBcrn} | - | 입력 · 표 #1 L21 |
| 18 | 질의사항 | reqestCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpjsLglReqestVO.reqestCn} | - | 입력 · 표 #1 L21 |
| 19 | 검토시 참고사항 | referMatter | 장문(textarea) | N | - | 최대 4000 byte | ${cpjsLglReqestVO.referMatter} | - | 입력 · 표 #1 L21 |
| 20 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L21 |
| 21 | 반려의견 | returnOpn | 장문(textarea)(읽기전용) | N | - | - | ${cpjsLglReqestVO.returnOpn} | - | 입력 · 표 #1 L21 |
| 22 | 반려일자 | returnDt | 표시(조회) | - | - | date | ${cpjsLglReqestVO.returnDt} | - | 출력 · 표 #1 L21 |
| 23 | 반려자 | returnUserNm | 표시(조회) | - | - | - | ${cpjsLglReqestVO.returnUserNm} | - | 출력 · 표 #1 L21 |
| 24 | lglReqestId | lglReqestId | hidden | - | - | - | ${cpjsLglReqestVO.lglReqestId} | - | 화면 간 전달 값 · L10 |
| 25 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpjsLglReqestVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 26 | chrgUserId | chrgUserId | hidden | - | - | - | ${cpjsLglReqestVO.chrgUserId} | - | 화면 간 전달 값 · L62 |
| 27 | chrgUserBgnde | chrgUserBgnde | hidden | - | - | - | ${cpjsLglReqestVO.chrgUserBgnde} | - | 화면 간 전달 값 · L63 |
| 28 | userIdTrsmArr | userIdTrsmArr | hidden | - | - | - | ${cpjsLglReqestVO.userIdTrsmArr} | - | 화면 간 전달 값 · L148 |
| 29 | deptIdTrsmArr | deptIdTrsmArr | hidden | - | - | - | ${cpjsLglReqestVO.deptIdTrsmArr} | - | 화면 간 전달 값 · L195 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L172 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpjs/lglreqest/list.do / goAction | 페이지 새로고침(목록 재조회) | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L209 |
| 3 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpjs/lglreqest/insert.do, /cpjs/lglreqest/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L210, cpjs/lglreqest/CpjsLglReqestRegist.jsp:L295 |
| 4 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpjs/lglreqest/insert.do, /cpjs/lglreqest/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L211, cpjs/lglreqest/CpjsLglReqestRegist.jsp:L295 |
| 5 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L224 |
| 6 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L237 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpjsLglReqestVO.lglReqestId}"> | 데이터 존재 여부에 따른 표시 — empty cpjsLglReqestVO.lglReqestId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpjsLglReqestVO.reqestDe}"> | 데이터 존재 여부에 따른 표시 — !empty cpjsLglReqestVO.reqestDe | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${!empty cpjsLglReqestVO.tmlmtDe}"> | 데이터 존재 여부에 따른 표시 — !empty cpjsLglReqestVO.tmlmtDe | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${registFlag eq  'insert'}"> | 조건부 표시 — registFlag eq  'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L51 |
| JSTL <c:if> | <c:if test="${registFlag ne  'insert'}"> | 조건부 표시 — registFlag ne  'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L54 |
| JSTL <c:if> | <c:if test="${!empty cpjsLglReqestVO.returnOpn}"> | 데이터 존재 여부에 따른 표시 — !empty cpjsLglReqestVO.returnOpn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L93 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="reqNowDate" value="${ sdate }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L35 |
| JSTL <c:set> | <c:set var="reqNowDate" value="${ cpjsLglReqestVO.reqestDe }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L36 |
| JSTL <c:set> | <c:set var="tmNowDate" value="${ sdate }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L41 |
| JSTL <c:set> | <c:set var="tmNowDate" value="${ cpjsLglReqestVO.tmlmtDe }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L42 |
| JSTL <c:forEach> | <c:forEach items="${userTrsmList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L144 |
| JSTL <c:forEach> | <c:forEach items="${deptTrsmList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L192 |
| <spring:message> | 다국어 메시지 키 31건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L29 |
| <form:form> | <form:form commandName="cpjsLglReqestVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 6건 (lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="exmntCdId" queryKey="selectCodeList" paramVal="CPW_066"> | 공통코드 CPW_066(검토구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_066" /> + /api/codes/CPW_066 | L30 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L14 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L86 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpjsLglReqestVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L209 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L86 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L298 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L307 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L121 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L37 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L244 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L153 |

화면 스크립트 함수: `fn_setViewUserTrsmInfo()` L250, `fn_setViewDeptTrsmInfo()` L273, `fn_save()` L295

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpjsLglReqestList (/cpjs/lglreqest/list.do) | 이동 | lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpjs/lglreqest/insert.do) | 처리 | lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpjs/lglreqest/update.do) | 처리 | lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxSize, pfileAllowExtsn | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_040201_02-001 | FN | '표 #2' 목록에 부서명, 사용자ID, 사용자명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_040201_02-002 | FN | '표 #3' 목록에 부서ID, 부서명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_040201_02-003 | FN | 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목, 의뢰배경 및 사실관계, 질의사항, 검토시 참고사항, 파일첨부, 반려의견, 반려일자, 반려자 항목을 입력·수정해야 한다 (필수: 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_040201_02-004 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_040201_02-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpjs/lglreqest/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_040201_02-006 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpjs/lglreqest/insert.do, /cpjs/lglreqest/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_040201_02-007 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpjs/lglreqest/insert.do, /cpjs/lglreqest/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_040201_02-008 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-5 |
| REQ-FN-CPS_040201_02-009 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-UI-CPS_040201_02-010 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_040201_02-011 | DT | 화면에서 사용하는 서버 요청 7건(/cpjs/lglreqest/regist.do, /cpjs/lglreqest/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_040201_02-012 | BR | 필수 항목(검토구분, 의뢰일자, 처리기한, 공개여부, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_040201_02-013 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_040201_02-014 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_040201_02-015 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_040201_03] 자문/심사 의뢰 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_040201_03 / 자문/심사 의뢰 상세 |
| JSP 경로 | /WEB-INF/jsp/cpjs/lglreqest/CpjsLglReqestView.jsp (171 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpjsLglReqestController.view → /cpjs/lglreqest/view.do |
| 호출 파라미터 | lglReqestId, sttusCdId, userIdTrsmArr, deptIdTrsmArr |
| 화면 목적 | 현업(집행)부서 담당자가 자문/심사 의뢰 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cpjs/lglreqest/CpjsLglReqestView.jsp:L96-L121 |
| 목록 영역 — 표 #3 | 그리드(2개 컬럼) | - | cpjs/lglreqest/CpjsLglReqestView.jsp:L132-L154 |
| 입력/표시 영역 — 표 #1 | 접수번호, 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목, 의뢰배경 및 사실관계, 질의사항, 검토시 참고사항, 파일첨부, 반려의견, 반려일자, 반려자 | 항목 14개 · 필수 1개 | cpjs/lglreqest/CpjsLglReqestView.jsp:L19-L83 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpjs/lglreqest/CpjsLglReqestView.jsp:L14 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpjs/lglreqest/CpjsLglReqestView.jsp:L66 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpjs/lglreqest/CpjsLglReqestView.jsp:L159-L163 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${userTrsmList[].deptNm} | - | 목록 표 #2 L96 |
| 2 | 사용자ID | userId | 출력(그리드) | - | - | - | ${userTrsmList[].userId} | - | 목록 표 #2 L96 |
| 3 | 사용자명 | userNm | 출력(그리드) | - | - | - | ${userTrsmList[].userNm} | - | 목록 표 #2 L96 |
| 4 | 부서ID | deptId | 출력(그리드) | - | - | - | ${deptTrsmList[].deptId} | - | 목록 표 #3 L132 |
| 5 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${deptTrsmList[].deptNm} | - | 목록 표 #3 L132 |
| 6 | 접수번호 | rceptNo | 표시(조회) | - | - | - | ${cpjsLglReqestVO.rceptNo} | - | 출력 · 표 #1 L19 |
| 7 | 검토구분 | exmntCdNm | 표시(조회) | - | - | - | ${cpjsLglReqestVO.exmntCdNm} | - | 출력 · 표 #1 L19 |
| 8 | 의뢰일자 | reqestDe | 표시(조회) | - | - | date | ${cpjsLglReqestVO.reqestDe} | - | 출력 · 표 #1 L19 |
| 9 | 처리기한 | tmlmtDe | 표시(조회) | - | - | date | ${cpjsLglReqestVO.tmlmtDe} | - | 출력 · 표 #1 L19 |
| 10 | 공개여부 | othbcAt | 표시(조회) | - | - | - | ${cpjsLglReqestVO.othbcAt} | - | 출력 · 표 #1 L19 |
| 11 | 현업담당자 | chrgUserNm | 표시(조회) | - | - | - | ${cpjsLglReqestVO.chrgUserNm} | - | 출력 · 표 #1 L19 |
| 12 | 현업담당자 | chrgUserCd | 표시(조회) | - | - | - | ${cpjsLglReqestVO.chrgUserCd} | - | 출력 · 표 #1 L19 |
| 13 | 제목 | reqestSj | 표시(조회) | - | - | 최대 500 byte | ${cpjsLglReqestVO.reqestSj} | - | 출력 · 표 #1 L19 |
| 14 | 의뢰배경 및 사실관계 | reqestBcrn | 장문(textarea) | - | - | 최대 4000 byte | ${cpjsLglReqestVO.reqestBcrn} | - | 출력 · 표 #1 L19 |
| 15 | 질의사항 | reqestCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpjsLglReqestVO.reqestCn} | - | 출력 · 표 #1 L19 |
| 16 | 검토시 참고사항 | referMatter | 장문(textarea) | - | - | 최대 4000 byte | ${cpjsLglReqestVO.referMatter} | - | 출력 · 표 #1 L19 |
| 17 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L19 |
| 18 | 반려의견 | returnOpn | 장문(textarea) | - | - | - | ${cpjsLglReqestVO.returnOpn} | - | 출력 · 표 #1 L19 |
| 19 | 반려일자 | returnDt | 표시(조회) | - | - | date | ${cpjsLglReqestVO.returnDt} | - | 출력 · 표 #1 L19 |
| 20 | 반려자 | returnUserNm | 표시(조회) | - | - | - | ${cpjsLglReqestVO.returnUserNm} | - | 출력 · 표 #1 L19 |
| 21 | lglReqestId | lglReqestId | hidden | - | - | - | ${cpjsLglReqestVO.lglReqestId} | - | 화면 간 전달 값 · L10 |
| 22 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpjsLglReqestVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 23 | userIdTrsmArr | userIdTrsmArr | hidden | - | - | - | ${cpjsLglReqestVO.userIdTrsmArr} | - | 화면 간 전달 값 · L114 |
| 24 | deptIdTrsmArr | deptIdTrsmArr | hidden | - | - | - | ${cpjsLglReqestVO.deptIdTrsmArr} | - | 화면 간 전달 값 · L147 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpjs/lglreqest/search.do / goSrchList | 화면 내 처리 | cpjs/lglreqest/CpjsLglReqestView.jsp:L159 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpjs/lglreqest/regist.do / goAction | 페이지 이동(새로고침) | cpjs/lglreqest/CpjsLglReqestView.jsp:L160 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpjs/lglreqest/modify.do / goAction | 페이지 이동(새로고침) | cpjs/lglreqest/CpjsLglReqestView.jsp:L162 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpjs/lglreqest/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpjs/lglreqest/CpjsLglReqestView.jsp:L163 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpjsLglReqestVO.lglReqestId}"> | 데이터 존재 여부에 따른 표시 — empty cpjsLglReqestVO.lglReqestId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${cpjsLglReqestVO.othbcAt == 'Y'}"> | 조건부 표시 — cpjsLglReqestVO.othbcAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L41 |
| JSTL <c:if> | <c:if test="${cpjsLglReqestVO.othbcAt != 'Y'}"> | 조건부 표시 — cpjsLglReqestVO.othbcAt != 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${!empty cpjsLglReqestVO.returnOpn and  cpjsLglReqestVO.sttusCdId ne 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — !empty cpjsLglReqestVO.returnOpn and  cpjsLglReqestVO.sttusCdId ne 'COM_023_007'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L71 |
| JSTL <c:if> | <c:if test="${cpjsLglReqestVO.calBtn}"> | 조건부 표시 — cpjsLglReqestVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L161 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:forEach> | <c:forEach items="${userTrsmList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L110 |
| JSTL <c:forEach> | <c:forEach items="${deptTrsmList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L144 |
| <spring:message> | 다국어 메시지 키 27건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L27 |
| <form:form> | <form:form commandName="cpjsLglReqestVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (lglReqestId, sttusCdId, userIdTrsmArr, deptIdTrsmArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L14 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L66 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclMtgVO" staticJavascript="false" xhtml="true" cdata="fa | Commons Validator 클라이언트 검증 스크립트 생성(cpclMtgVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L160 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L163 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpjsLglReqestList (/cpjs/lglreqest/search.do) | 이동 | lglReqestId, sttusCdId, userIdTrsmArr, deptIdTrsmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpjsLglReqestRegist (/cpjs/lglreqest/regist.do) | 이동 | lglReqestId, sttusCdId, userIdTrsmArr, deptIdTrsmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpjsLglReqestRegist (/cpjs/lglreqest/modify.do) | 이동 | lglReqestId, sttusCdId, userIdTrsmArr, deptIdTrsmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpjs/lglreqest/delete.do) | 처리 | lglReqestId, sttusCdId, userIdTrsmArr, deptIdTrsmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_040201_03-001 | FN | '표 #2' 목록에 부서명, 사용자ID, 사용자명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_040201_03-002 | FN | '표 #3' 목록에 부서ID, 부서명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_040201_03-003 | FN | 접수번호, 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목, 의뢰배경 및 사실관계, 질의사항, 검토시 참고사항, 파일첨부, 반려의견, 반려일자, 반려자 항목을 입력·수정해야 한다 (필수: 공개여부). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_040201_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpjs/lglreqest/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_040201_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpjs/lglreqest/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_040201_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpjs/lglreqest/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_040201_03-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpjs/lglreqest/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPS_040201_03-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_040201_03-009 | DT | 화면에서 사용하는 서버 요청 7건(/cpjs/lglreqest/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpjs/lglreqest/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_040201_03-010 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_040201_03-011 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_040201_03-012 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_040201_03-013 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_040201_01 | /cpjs/lglreqest/list.do | POST | 화면 진입(GET/POST) | srchYy, srchExmntCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpjsLglReqestList | CpjsLglReqestController.list (GenericController) | 목록 조회 |
| 2 | CPS_040201_01 | /cpjs/lglreqest/search.do | POST | 화면 진입(GET/POST) | srchYy, srchExmntCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpjsLglReqestList | CpjsLglReqestController.list (GenericController) | 목록 조회 |
| 3 | CPS_040201_01 | /cpjs/lglreqest/regist.do | POST | form submit(POST) | srchYy, srchExmntCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpjsLglReqestRegist | CpjsLglReqestController.regist (GenericController) | 등록 화면 |
| 4 | CPS_040201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPS_040201_01 | /cpjs/lglreqest/view.do | POST | form submit(POST) | srchYy, srchExmntCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpjsLglReqestView | CpjsLglReqestController.view (GenericController) | 상세 조회 |
| 6 | CPS_040201_02 | /cpjs/lglreqest/regist.do | POST | 화면 진입(GET/POST) | exmntCdId, reqestDe, tmlmtDe, othbcAt, userId, userBgnde, userNm, userCd 외 8 | ModelAndView → CpjsLglReqestRegist | CpjsLglReqestController.regist (GenericController) | 등록 화면 |
| 7 | CPS_040201_02 | /cpjs/lglreqest/modify.do | POST | 화면 진입(GET/POST) | exmntCdId, reqestDe, tmlmtDe, othbcAt, userId, userBgnde, userNm, userCd 외 8 | ModelAndView → CpjsLglReqestRegist | CpjsLglReqestController.modify (GenericController) | 수정 화면 |
| 8 | CPS_040201_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPS_040201_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 10 | CPS_040201_02 | /cpjs/lglreqest/list.do | POST | form submit(POST) | exmntCdId, reqestDe, tmlmtDe, othbcAt, userId, userBgnde, userNm, userCd 외 8 | ModelAndView → CpjsLglReqestList | CpjsLglReqestController.list (GenericController) | 목록 조회 |
| 11 | CPS_040201_02 | /cpjs/lglreqest/insert.do | POST | form submit(POST) | exmntCdId, reqestDe, tmlmtDe, othbcAt, userId, userBgnde, userNm, userCd 외 8 | 리다이렉트(PRG) | CpjsLglReqestController.insert (GenericController) | 등록 처리 |
| 12 | CPS_040201_02 | /cpjs/lglreqest/update.do | POST | form submit(POST) | exmntCdId, reqestDe, tmlmtDe, othbcAt, userId, userBgnde, userNm, userCd 외 8 | 리다이렉트(PRG) | CpjsLglReqestController.update (GenericController) | 수정 처리 |
| 13 | CPS_040201_03 | /cpjs/lglreqest/view.do | POST | 화면 진입(GET/POST) | rceptNo, exmntCdNm, reqestDe, tmlmtDe, othbcAt, chrgUserNm, chrgUserCd, reqestSj 외 7 | ModelAndView → CpjsLglReqestView | CpjsLglReqestController.view (GenericController) | 상세 조회 |
| 14 | CPS_040201_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 15 | CPS_040201_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 16 | CPS_040201_03 | /cpjs/lglreqest/search.do | POST | 스크립트 처리 | - | ModelAndView → CpjsLglReqestList | CpjsLglReqestController.list (GenericController) | 목록 조회 |
| 17 | CPS_040201_03 | /cpjs/lglreqest/regist.do | POST | form submit(POST) | rceptNo, exmntCdNm, reqestDe, tmlmtDe, othbcAt, chrgUserNm, chrgUserCd, reqestSj 외 7 | ModelAndView → CpjsLglReqestRegist | CpjsLglReqestController.regist (GenericController) | 등록 화면 |
| 18 | CPS_040201_03 | /cpjs/lglreqest/modify.do | POST | form submit(POST) | rceptNo, exmntCdNm, reqestDe, tmlmtDe, othbcAt, chrgUserNm, chrgUserCd, reqestSj 외 7 | ModelAndView → CpjsLglReqestRegist | CpjsLglReqestController.modify (GenericController) | 수정 화면 |
| 19 | CPS_040201_03 | /cpjs/lglreqest/delete.do | POST | confirm 후 form submit(POST) | rceptNo, exmntCdNm, reqestDe, tmlmtDe, othbcAt, chrgUserNm, chrgUserCd, reqestSj 외 7 | 리다이렉트(PRG) | CpjsLglReqestController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_040201_01 | list | /api/cpjs/lglreqest | GET | ?srchYy&srchExmntCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, reqestDe, exmntCdNm, reqestSj, updDt, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_040201_01 | /cpjs/lglreqest/regist.do | /api/cpjs/lglreqest/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_01 | /cpjs/lglreqest/view.do | /api/cpjs/lglreqest/{lglReqestId} | GET | path: lglReqestId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_02 | cpjsLglReqestVO | /api/cpjs/lglreqest/new | GET | - | { cpjsLglReqestVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_02 | /cpjs/lglreqest/list.do | /api/cpjs/lglreqest | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_02 | /cpjs/lglreqest/update.do | /api/cpjs/lglreqest/{lglReqestId} | PUT | body: CpjsLglReqestVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_03 | cpjsLglReqestVO | /api/cpjs/lglreqest/{lglReqestId} | GET | path: lglReqestId | { cpjsLglReqestVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_03 | /cpjs/lglreqest/search.do | /api/cpjs/lglreqest | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_040201_03 | /cpjs/lglreqest/regist.do | /api/cpjs/lglreqest/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_066 | 검토구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_066 | React Query, 세션 동안 유지 |
| COM_023 | 업무상태[7단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_023 | React Query, 세션 동안 유지 |
| COM_023 | 업무상태[7단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_023 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_040201_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_040201_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPS_040201_01 | CPS_040201_02 | CPS_040201_03 | 비고 |
|---|---|---|---|---|---|
| TB_COBZ_JOBCHRG | 업무담당자관리 | R | R | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R | R | R |  |
| TB_COCM_FILE | 첨부파일 | R | R | R |  |
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |
| TB_CPJS_LGL_AUTH_DEPT | 법률 자문/심사 권한 부서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPJS_LGL_AUTH_USER | 법률 자문/심사 권한 사용자 | C, R, D | C, R, D | C, R, D |  |
| TB_CPJS_LGL_REQEST | 법률 자문/심사의뢰 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPJS_LGL_REQEST_DOC | 법률 자문/심사의뢰 문서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPJS_LGL_RESULT | 법률 자문/심사 검토결과 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPJS_LGL_TRSM_DEPT | 법률 자문/심사 알림 대상부서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPJS_LGL_TRSM_USER | 법률 자문/심사 알림 대상자 | C, R, D | C, R, D | C, R, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_040201_01 | CpjsLglReqestController | CpjsLglReqestServiceImpl | CpjsLglReqestMapper | cpjs/lglreqest/CpjsLglReqestMapper.xml |
| CPS_040201_01 | CpjsLglReqestController | CpjsLglReqestServiceImpl | CpjsLglResultMapper | cpjs/lglresult/CpjsLglResultMapper.xml |
| CPS_040201_02 | CpjsLglReqestController | CpjsLglReqestServiceImpl | CpjsLglReqestMapper | cpjs/lglreqest/CpjsLglReqestMapper.xml |
| CPS_040201_02 | CpjsLglReqestController | CpjsLglReqestServiceImpl | CpjsLglResultMapper | cpjs/lglresult/CpjsLglResultMapper.xml |
| CPS_040201_03 | CpjsLglReqestController | CpjsLglReqestServiceImpl | CpjsLglReqestMapper | cpjs/lglreqest/CpjsLglReqestMapper.xml |
| CPS_040201_03 | CpjsLglReqestController | CpjsLglReqestServiceImpl | CpjsLglResultMapper | cpjs/lglresult/CpjsLglResultMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpjs/lglreqest | GET | CpjsLglReqestController.list → CpjsLglReqestServiceImpl → CpjsLglReqestMapper | ?srchYy&srchExmntCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [rceptNo, reqestDe, exmntCdNm, reqestSj, updDt, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpjs/lglreqest/new | GET | CpjsLglReqestController.regist → CpjsLglReqestServiceImpl → CpjsLglReqestMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpjs/lglreqest/{lglReqestId} | GET | CpjsLglReqestController.view → CpjsLglReqestServiceImpl → CpjsLglReqestMapper | path: lglReqestId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpjs/lglreqest/{lglReqestId} | PUT | CpjsLglReqestController.update → CpjsLglReqestServiceImpl → CpjsLglReqestMapper | body: CpjsLglReqestVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_040201_03 | 조건부 표시: cpjsLglReqestVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpjs/lglreqest/CpjsLglReqestView.jsp:L162 |
| BR-002 | CPS_040201_03 | 조건부 표시: cpjsLglReqestVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpjs/lglreqest/CpjsLglReqestView.jsp:L163 |
| BR-003 | 전 화면 | comSave() — 알림대상자, 알림대상부서 삭제/등록 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpjsLglReqestServiceImpl.java:L64 |
| BR-004 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpjsLglReqestServiceImpl.java:L106 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 검토구분(exmntCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L29 |
| 의뢰일자(reqestDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L33 |
| 처리기한(tmlmtDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L39 |
| 공개여부(othbcAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L48 |
| 제목(reqestSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L68 |
| 검토구분(exmntCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 의뢰일자(reqestDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 처리기한(tmlmtDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 공개여부(othbcAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 현업담당자(chrgUserId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 제목(reqestSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 의뢰배경 및 사실관계(reqestBcrn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 질의사항(reqestCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 검토시 참고사항(referMatter) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpjsLglReqestVO) | Zod 스키마 + 서버 @Valid | validator/cpjs/lglreqest/CpjsLglReqest.xml |
| 회의 제목(mtgSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 회의일자(optmDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 소요시간(reqreTime) | 최대 100 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 회의장소(mtgPlace) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 회의목적(mtgPurps) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 이해상충여부(udstdprcpColsnAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |
| 주요내용(mtgCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclMtgVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/mtg/CpclMtg.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L307 |
| MSG-002 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpjs/lglreqest/CpjsLglReqestView.jsp:L163 |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 자문/심사 의뢰 목록 (/cpjs/lglreqest/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_040201_01 |
| 자문/심사 의뢰 검색 (/cpjs/lglreqest/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_040201_02 |
| 자문/심사 의뢰 상세조회 (/cpjs/lglreqest/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_040201_03 |
| 자문/심사 의뢰 등록화면 (/cpjs/lglreqest/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_040201_04 |
| 자문/심사 의뢰 수정화면 (/cpjs/lglreqest/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_040201_05 |
| 자문/심사 의뢰 입력처리 (/cpjs/lglreqest/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_040201_06 |
| 자문/심사 의뢰 수정처리 (/cpjs/lglreqest/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_040201_07 |
| 자문/심사 의뢰 삭제처리 (/cpjs/lglreqest/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_040201_08 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 35곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: lglReqestId, sttusCdId, chrgUserId, chrgUserBgnde, userIdTrsmArr, deptIdTrsmArr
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
| CPS_040201_01 | /cpjs/lglreqest/list.do, /cpjs/lglreqest/search.do | /cpjs/lglreqest | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_040201_02 | /cpjs/lglreqest/regist.do, /cpjs/lglreqest/modify.do | /cpjs/lglreqest/new , /cpjs/lglreqest/:lglReqestId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_040201_03 | /cpjs/lglreqest/view.do | /cpjs/lglreqest/:lglReqestId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_040201_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_040201_01, CPS_040201_02, CPS_040201_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_040201_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_040201_01, CPS_040201_02, CPS_040201_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_040201_01, CPS_040201_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_040201_02, CPS_040201_03 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPS_040201_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_040201_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_040201_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_040201_02, CPS_040201_03 |  |
| 업무 | <CpjsLglReqestList /> | cpjs/lglreqest/CpjsLglReqestList.jsp | CPS_040201_01 | 목록 |
| 업무 | <CpjsLglReqestRegist /> | cpjs/lglreqest/CpjsLglReqestRegist.jsp | CPS_040201_02 | 등록·수정 |
| 업무 | <CpjsLglReqestView /> | cpjs/lglreqest/CpjsLglReqestView.jsp | CPS_040201_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_040201_01, CPS_040201_02, CPS_040201_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_040201_01, CPS_040201_02, CPS_040201_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_040201_02, CPS_040201_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-004 | CPS_040201_02 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_040201_01, CPS_040201_02, CPS_040201_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_040201_01 | REQ-FN-CPS_040201_01-001 — 검색 조건(의뢰년도, 검토구분, 상태, 검색구분, 검색어)으로 자문/심사 의뢰 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_01 | REQ-FN-CPS_040201_01-002 — '검색 결과 총 n 건' 목록에 접수번호, 의뢰일자, 검토구분, 제목, 등록일, 등록자, 상태 컬럼을 표시해야 한다 (정렬: 접수번호, 의뢰일자, 검토구분, 제목, 등록일, 등록자 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_01 | REQ-FN-CPS_040201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpjs/lglreqest/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_01 | REQ-FN-CPS_040201_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpjs/lglreqest/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_01 | REQ-FN-CPS_040201_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_01 | REQ-SC-CPS_040201_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-001 — '표 #2' 목록에 부서명, 사용자ID, 사용자명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-002 — '표 #3' 목록에 부서ID, 부서명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-003 — 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목, 의뢰배경 및 사실관계, 질의사항, 검토시 참고사항, 파일첨부, 반려의견, 반려일자, 반려자 항목을 입력·수정해야 한다 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-004 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpjs/lglreqest/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-006 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpjs/lglreqest/insert.do, /cpjs/lglreqest/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-007 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpjs/lglreqest/insert.do, /cpjs/lglreqest/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-008 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-009 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-BR-CPS_040201_02-012 — 필수 항목(검토구분, 의뢰일자, 처리기한, 공개여부, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-SC-CPS_040201_02-013 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-014 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_02 | REQ-FN-CPS_040201_02-015 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-001 — '표 #2' 목록에 부서명, 사용자ID, 사용자명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-002 — '표 #3' 목록에 부서ID, 부서명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-003 — 접수번호, 검토구분, 의뢰일자, 처리기한, 공개여부, 현업담당자, 제목, 의뢰배경 및 사실관계, 질의사항, 검토시 참고사항, 파일첨부, 반려의견, 반려일자, 반려자 항목을 입력·수 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpjs/lglreqest/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpjs/lglreqest/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpjs/lglreqest/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpjs/lglreqest/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-BR-CPS_040201_03-010 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-SC-CPS_040201_03-011 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-012 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_040201_03 | REQ-FN-CPS_040201_03-013 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
