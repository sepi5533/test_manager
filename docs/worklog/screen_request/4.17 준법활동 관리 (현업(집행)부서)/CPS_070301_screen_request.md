# JSP → React 전환 요구사항 정의서 — CPS_070301 사규등록

> 근거: `blueit/docs/screen_analize.pdf` 4.17 준법활동 관리(현업(집행)부서) No.167 · 메뉴 ID CPS_070301 · 진입 URL `/cpcm/regist/list.do`  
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
| 포함 범위 | CPS_070301 메뉴(준법활동 관리 > 사규 관리 > 사규등록) 화면 JSP 5본: CpcmRegistList, CpcmRegistPopupList, CpcmRegistPopupView, CpcmRegistRegist, CpcmRegistView |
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
| CPS_070301_01 | 사규등록 목록 | 준법활동 관리 > 사규 관리 > 사규등록 | /WEB-INF/jsp/cpcm/regist/CpcmRegistList.jsp | /cpcm/regist/list.do, /cpcm/regist/search.do | CpcmRegistController.list(), CpcmRegistController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_070301_02 | 사규등록 팝업 | 준법활동 관리 > 사규 관리 > 사규등록 | /WEB-INF/jsp/cpcm/regist/CpcmRegistPopupList.jsp | /cpcm/regist/popup/list.do, /cpcm/regist/popup/search.do | CpcmRegistController.popupList(), CpcmRegistController.popupList() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPS_070301_03 | 사규등록 팝업 | 준법활동 관리 > 사규 관리 > 사규등록 | /WEB-INF/jsp/cpcm/regist/CpcmRegistPopupView.jsp | /cpcm/regist/popupView.do | CpcmRegistController.popupView() | 팝업 | N | 개선(모달) | 상 | 중 | 첨부파일; 전자결재 |
| CPS_070301_04 | 사규등록 등록/수정 | 준법활동 관리 > 사규 관리 > 사규등록 | /WEB-INF/jsp/cpcm/regist/CpcmRegistRegist.jsp | /cpcm/regist/modify.do, /cpcm/regist/regist.do | CpcmRegistController.modify(), CpcmRegistController.regist() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPS_070301_05 | 사규등록 상세 | 준법활동 관리 > 사규 관리 > 사규등록 | /WEB-INF/jsp/cpcm/regist/CpcmRegistView.jsp | /cpcm/regist/view.do | CpcmRegistController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |

## 3. 화면 상세 분석

### 3.1 [CPS_070301_01] 사규등록 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070301_01 / 사규등록 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcm/regist/CpcmRegistList.jsp (135 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcm/regist/list.do); CpcmRegistController.list → /cpcm/regist/list.do; CpcmRegistController.list → /cpcm/regist/search.do |
| 호출 파라미터 | cmnlId, histBgndt, typeCd |
| 화면 목적 | 현업(집행)부서 담당자가 사규등록 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 유형, 구분, 제정/개정/폐기일, ~, 분류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 8개 · 조회 시 goAction/ajax 호출 | cpcm/regist/CpcmRegistList.jsp:L10-L59 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 페이징 | 행 클릭: fn_view('${r.cmnlId}','${r.histBgndt}'); | cpcm/regist/CpcmRegistList.jsp:L71-L113 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcm/regist/CpcmRegistList.jsp:L114 |
| 버튼 영역 | 검색, 제정등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/regist/CpcmRegistList.jsp:L53-L66 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | srchTyCdId | 선택(콤보) | N | 전체 | - | ${cpcmRegistVO.srchTyCdId} | 공통코드 CPW_111(사규유형) | 검색 조건 · L14 |
| 2 | 구분 | srchSeCdId | 선택(콤보) | N | 전체 | - | ${cpcmRegistVO.srchSeCdId} | 공통코드 CPW_112(사규구분) | 검색 조건 · L18 |
| 3 | 제정/개정/폐기일 | srchBgnde | 날짜 | N | - | date | ${cpcmRegistVO.srchBgnde} | - | 검색 조건 · L23 |
| 4 | ~ | srchEndde | 날짜 | N | - | date | ${cpcmRegistVO.srchEndde} | - | 검색 조건 · L29 |
| 5 | 분류 | srchClCdId | 선택(콤보) | N | 전체 | - | ${cpcmRegistVO.srchClCdId} | 공통코드 CPW_123(사규분류) | 검색 조건 · L36 |
| 6 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcmRegistVO.srchSttusCdId} | 공통코드 COM_023(업무상태[7단계]) | 검색 조건 · L40 |
| 7 | 검색구분 | srchTy | 선택(콤보) | N | 사규명 | - | ${cpcmRegistVO.srchTy} | 고정 옵션 | 검색 조건 · L44 |
| 8 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcmRegistVO.srchWrd} | - | 검색 조건 · L50 |
| 9 | 유형 | tyCdNm | 출력(그리드) | - | - | - | ${list[].tyCdNm} | - | 목록 표 #1 L71 · 정렬키 TY_CD_ID |
| 10 | 분류 | clCdNm | 출력(그리드) | - | - | - | ${list[].clCdNm} | - | 목록 표 #1 L71 · 정렬키 CL_CD_ID |
| 11 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${list[].cmnlNm} | - | 목록 표 #1 L71 · 정렬키 CMNL_NM |
| 12 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${list[].seCdNm} | - | 목록 표 #1 L71 · 정렬키 SE_CD_ID |
| 13 | 시행일 | opertnDe | 출력(그리드) | - | - | - | ${list[].opertnDe} | - | 목록 표 #1 L71 · 정렬키 OPERTN_DE |
| 14 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${list[].estbshDe} | - | 목록 표 #1 L71 · 정렬키 ESTBSH_DE |
| 15 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${list[].mngtDeptNm} | - | 목록 표 #1 L71 · 정렬키 MNGT_DEPT_NM |
| 16 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L71 · 정렬키 STTUS_CD_ID |
| 17 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmRegistVO.cmnlId} | - | 화면 간 전달 값 · L6 |
| 18 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmRegistVO.histBgndt} | - | 화면 간 전달 값 · L7 |
| 19 | typeCd | typeCd | hidden | - | - | - | ${cpcmRegistVO.typeCd} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcm/regist/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcm/regist/CpcmRegistList.jsp:L53 |
| 2 | 제정등록 | click | 등록 화면 | form submit(POST) | /cpcm/regist/regist.do / fn_regist | 페이지 이동(새로고침) | cpcm/regist/CpcmRegistList.jsp:L64, cpcm/regist/CpcmRegistList.jsp:L124 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcm/regist/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcm/regist/CpcmRegistList.jsp:L66 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcm/regist/view.do / fn_view | 페이지 이동(새로고침) | cpcm/regist/CpcmRegistList.jsp:L71 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${authAt eq 'Y'}"> | 권한·사용자에 따른 표시 — authAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L63 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L98 |
| <spring:message> | 다국어 메시지 키 22건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L12 |
| <form:form> | <form:form commandName="cpcmRegistVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (cmnlId, histBgndt, typeCd) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTyCdId" queryKey="selectCodeList" paramVal="CPW_111"> | 공통코드 CPW_111(사규유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_111" /> + /api/codes/CPW_111 | L14 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSeCdId" queryKey="selectCodeList" paramVal="CPW_112"> | 공통코드 CPW_112(사규구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_112" /> + /api/codes/CPW_112 | L18 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchClCdId" queryKey="selectCodeList" paramVal="CPW_123"> | 공통코드 CPW_123(사규분류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_123" /> + /api/codes/CPW_123 | L36 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_023"> | 공통코드 COM_023(업무상태[7단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_023" /> + /api/codes/COM_023 | L40 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L114 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L53 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L114 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L87 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L23 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L120 |

화면 스크립트 함수: `fn_regist()` L124, `fn_view()` L130

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcmRegistRegist (/cpcm/regist/regist.do) | 이동 | cmnlId, histBgndt, typeCd | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpcm/regist/exceldown.do) | 호출 | cmnlId, histBgndt, typeCd | 파일 다운로드 | React: Blob 다운로드 |
| CpcmRegistView (/cpcm/regist/view.do) | 이동 | cmnlId, histBgndt, typeCd | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070301_01-001 | FN | 검색 조건(유형, 구분, 제정/개정/폐기일, ~, 분류, 상태, 검색구분, 검색어)으로 사규등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_070301_01-002 | FN | '검색 결과 총 n 건' 목록에 유형, 분류, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태 컬럼을 표시해야 한다 (정렬: 유형, 분류, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070301_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcm/regist/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070301_01-004 | FN | [제정등록] 기능을 제공해야 한다 — 등록 화면 (/cpcm/regist/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_070301_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcm/regist/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_070301_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_070301_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_070301_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpcm/regist/list.do, /cpcm/regist/search.do, /cpcm/regist/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_070301_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 제정등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070301_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_070301_02] 사규등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070301_02 / 사규등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpcm/regist/CpcmRegistPopupList.jsp (84 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpcmRegistController.popupList → /cpcm/regist/popup/list.do; CpcmRegistController.popupList → /cpcm/regist/popup/search.do |
| 호출 파라미터 | srchTyCd |
| 화면 목적 | 현업(집행)부서 담당자가 사규등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cpcm/regist/CpcmRegistPopupList.jsp:L8-L29 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_choice('${r.cmnlId}','${r.histBgndt}', '${r.tyCdNm}', '<c:out value=; | cpcm/regist/CpcmRegistPopupList.jsp:L30-L67 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcm/regist/CpcmRegistPopupList.jsp:L68 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/regist/CpcmRegistPopupList.jsp:L22 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 사규명 | - | ${cpcmRegistVO.srchTy} | 고정 옵션 | 검색 조건 · L12 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcmRegistVO.srchWrd} | - | 검색 조건 · L19 |
| 3 | 유형 | tyCdNm | 출력(그리드) | - | - | - | ${list[].tyCdNm} | - | 목록 표 #1 L30 · 정렬키 TY_CD_NM |
| 4 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${list[].cmnlNm} | - | 목록 표 #1 L30 · 정렬키 CMNL_NM |
| 5 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${list[].seCdNm} | - | 목록 표 #1 L30 · 정렬키 SE_CD_NM |
| 6 | 시행일 | opertnDe | 출력(그리드) | - | - | - | ${list[].opertnDe} | - | 목록 표 #1 L30 · 정렬키 OPERTN_DE |
| 7 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${list[].estbshDe} | - | 목록 표 #1 L30 · 정렬키 ESTBSH_DE |
| 8 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${list[].mngtDeptNm} | - | 목록 표 #1 L30 · 정렬키 DEPT_NM |
| 9 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L30 · 정렬키 STTUS_CD_ID |
| 10 | srchTyCd | srchTyCd | hidden | - | - | - | ${cpcmRegistVO.srchTyCd} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cpcm/regist/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcm/regist/CpcmRegistPopupList.jsp:L22 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_choice('${r.cmnlId}','${r.histBgndt}', '${r.tyCdNm}', '<c:out value=; | 화면 내 처리 | cpcm/regist/CpcmRegistPopupList.jsp:L30 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L55 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpcmRegistVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (srchTyCd) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L68 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L22 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L68 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L45 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L78 |

화면 스크립트 함수: `fn_choice()` L75

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setRelateCmnl | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070301_02-001 | FN | 검색 조건(검색구분, 검색어)으로 사규등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_070301_02-002 | FN | '검색 결과 총 n 건' 목록에 유형, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태 컬럼을 표시해야 한다 (정렬: 유형, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070301_02-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcm/regist/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070301_02-004 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPS_070301_02-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_070301_02-006 | DT | 화면에서 사용하는 서버 요청 3건(/cpcm/regist/popup/list.do, /cpcm/regist/popup/search.do, /goPagination.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_070301_02-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPS_070301_03] 사규등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070301_03 / 사규등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpcm/regist/CpcmRegistPopupView.jsp (207 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpcmRegistController.popupView → /cpcm/regist/popupView.do |
| 호출 파라미터 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 사규등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpcm/regist/CpcmRegistPopupView.jsp:L18-L104 |
| 목록 영역 — 표 #2 | 그리드(2개 컬럼) | 행 클릭: fn_lawViewPopup('${r.lrgId}'); | cpcm/regist/CpcmRegistPopupView.jsp:L110-L132 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼) | 행 클릭: fn_viewPopup('${r.cmnlId}','${r.histBgndt}'); | cpcm/regist/CpcmRegistPopupView.jsp:L150-L178 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcm/regist/CpcmRegistPopupView.jsp:L12 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcm/regist/CpcmRegistPopupView.jsp:L138 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | cmnlId | 출력(그리드) | - | - | - | ${cmnlList[].cmnlId} | - | 목록 표 #1 L18 |
| 2 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${cmnlList[].cmnlNm} | - | 목록 표 #1 L18 |
| 3 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${cmnlList[].seCdNm} | - | 목록 표 #1 L18 |
| 4 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${cmnlList[].estbshDe} | - | 목록 표 #1 L18 |
| 5 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${cmnlList[].mngtDeptNm} | - | 목록 표 #1 L18 |
| 6 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${lrgList[].lrgCdNm} | - | 목록 표 #2 L110 |
| 7 | 법규명 | lrgId | 출력(그리드) | - | - | - | ${lrgList[].lrgId} | - | 목록 표 #2 L110 |
| 8 | 유형 | tyCdNm | 출력(그리드) | - | - | - | ${histList[].tyCdNm} | - | 목록 표 #3 L150 |
| 9 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${histList[].cmnlNm} | - | 목록 표 #3 L150 |
| 10 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${histList[].seCdNm} | - | 목록 표 #3 L150 |
| 11 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${histList[].estbshDe} | - | 목록 표 #3 L150 |
| 12 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${histList[].mngtDeptNm} | - | 목록 표 #3 L150 |
| 13 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmRegistVO.cmnlId} | - | 화면 간 전달 값 · L7 |
| 14 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmRegistVO.histBgndt} | - | 화면 간 전달 값 · L8 |
| 15 | seCdId | seCdId | hidden | - | - | - | ${cpcmRegistVO.seCdId} | - | 화면 간 전달 값 · L9 |
| 16 | cmnlIdArr | cmnlIdArr | hidden | - | - | - | ${cpcmRegistVO.cmnlIdArr} | - | 화면 간 전달 값 · L93 |
| 17 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${cpcmRegistVO.histBgndtArr} | - | 화면 간 전달 값 · L94 |
| 18 | lrgIdArr | lrgIdArr | hidden | - | - | - | ${cpcmRegistVO.lrgIdArr} | - | 화면 간 전달 값 · L126 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 행(표 #2) | click | 행 선택 → 처리(lawAllPopupView) | 스크립트 처리(URL 참조) | /cplw/law/lawAllPopupView.do / fn_lawViewPopup | 화면 내 처리 | cpcm/regist/CpcmRegistPopupView.jsp:L110 |
| 2 | 목록 행(표 #3) | click | 행 선택 → 처리(popupView) | 스크립트 처리(URL 참조) | /cpcm/regist/popupView.do / fn_viewPopup | 화면 내 처리 | cpcm/regist/CpcmRegistPopupView.jsp:L150 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_001'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_001'(제정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L35 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_002'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_002'(개정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_003'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_003'(폐기) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:if> | <c:if test="${fn:length(histList) != 0 and cpcmRegistVO.sttusCdId eq 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — fn:length(histList) != 0 and cpcmRegistVO.sttusCdId eq 'COM_023_007'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L147 |
| JSTL <c:forEach> | <c:forEach items="${cmnlList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L90 |
| JSTL <c:forEach> | <c:forEach items="${lrgList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L122 |
| JSTL <c:forEach> | <c:forEach items="${histList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L168 |
| <spring:message> | 다국어 메시지 키 32건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L27 |
| <form:form> | <form:form commandName="cpcmRegistVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 6건 (cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L12 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L138 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcmRegistVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpcmRegistVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L196 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L186 |

화면 스크립트 함수: `fn_viewPopup()` L190, `fn_lawViewPopup()` L199

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLawAllPopupView (/cplw/law/lawAllPopupView.do) | 이동 | cmnlId, histBgndt, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070301_03-001 | FN | '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070301_03-002 | FN | '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_070301_03-003 | FN | '표 #3' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_070301_03-004 | FN | 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070301_03-005 | FN | 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPS_070301_03-006 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_070301_03-007 | DT | 화면에서 사용하는 서버 요청 4건(/cpcm/regist/popupView.do, /sanctn/incSanctn.do, /file/fileList.do, /cplw/law/lawAllPopupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070301_03-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-FN-CPS_070301_03-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_070301_03-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPS_070301_04] 사규등록 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070301_04 / 사규등록 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcm/regist/CpcmRegistRegist.jsp (393 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpcmRegistController.modify → /cpcm/regist/modify.do; CpcmRegistController.regist → /cpcm/regist/regist.do |
| 호출 파라미터 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 사규등록 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | - | cpcm/regist/CpcmRegistRegist.jsp:L25-L133 |
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | 행 클릭: fn_lawViewPopup('${r.lrgId}'); | cpcm/regist/CpcmRegistRegist.jsp:L143-L168 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcm/regist/CpcmRegistRegist.jsp:L18 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcm/regist/CpcmRegistRegist.jsp:L174 |
| 버튼 영역 | 추가, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/regist/CpcmRegistRegist.jsp:L96-L216 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | cmnlId | 출력(그리드) | - | - | - | ${cmnlList[].cmnlId} | - | 목록 표 #1 L25 |
| 2 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${cmnlList[].cmnlNm} | - | 목록 표 #1 L25 |
| 3 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${cmnlList[].seCdNm} | - | 목록 표 #1 L25 |
| 4 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${cmnlList[].estbshDe} | - | 목록 표 #1 L25 |
| 5 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${cmnlList[].mngtDeptNm} | - | 목록 표 #1 L25 |
| 6 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L25 |
| 7 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${lrgList[].lrgCdNm} | - | 목록 표 #2 L143 |
| 8 | 법규명 | lrgId | 출력(그리드) | - | - | - | ${lrgList[].lrgId} | - | 목록 표 #2 L143 |
| 9 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L143 |
| 10 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcmRegistVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 11 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmRegistVO.cmnlId} | - | 화면 간 전달 값 · L12 |
| 12 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmRegistVO.histBgndt} | - | 화면 간 전달 값 · L13 |
| 13 | seCdId | seCdId | hidden | - | - | - | ${cpcmRegistVO.seCdId} | - | 화면 간 전달 값 · L14 |
| 14 | srchTyCd | srchTyCd | hidden | - | - | - | ${cpcmRegistVO.srchTyCd} | - | 화면 간 전달 값 · L15 |
| 15 | tyCdId | tyCdId | hidden | - | - | - | ${cpcmRegistVO.tyCdId} | - | 화면 간 전달 값 · L41 |
| 16 | mngtDeptId | mngtDeptId | hidden | - | - | - | ${cpcmRegistVO.mngtDeptId} | - | 화면 간 전달 값 · L67 |
| 17 | mngtDeptBgnde | mngtDeptBgnde | hidden | - | - | - | ${cpcmRegistVO.mngtDeptBgnde} | - | 화면 간 전달 값 · L68 |
| 18 | cmnlIdArr | cmnlIdArr | hidden | - | - | - | ${cpcmRegistVO.cmnlIdArr} | - | 화면 간 전달 값 · L121 |
| 19 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${cpcmRegistVO.histBgndtArr} | - | 화면 간 전달 값 · L122 |
| 20 | lrgIdArr | lrgIdArr | hidden | - | - | - | ${cpcmRegistVO.lrgIdArr} | - | 화면 간 전달 값 · L161 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpcm/regist/popup/list.do / fn_relateCmnlPopup | 화면 내 처리 | cpcm/regist/CpcmRegistRegist.jsp:L96, cpcm/regist/CpcmRegistRegist.jsp:L239 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpcm/regist/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcm/regist/CpcmRegistRegist.jsp:L196 |
| 3 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcm/regist/insert.do, /cpcm/regist/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcm/regist/CpcmRegistRegist.jsp:L197, cpcm/regist/CpcmRegistRegist.jsp:L372 |
| 4 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcm/regist/insert.do, /cpcm/regist/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcm/regist/CpcmRegistRegist.jsp:L198, cpcm/regist/CpcmRegistRegist.jsp:L372 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcm/reqest/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcm/regist/CpcmRegistRegist.jsp:L199 |
| 6 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpcm/regist/CpcmRegistRegist.jsp:L216 |
| 7 | 목록 행(표 #2) | click | 행 선택 → 처리(lawAllPopupView) | 스크립트 처리(URL 참조) | /cplw/law/lawAllPopupView.do / fn_lawViewPopup | 화면 내 처리 | cpcm/regist/CpcmRegistRegist.jsp:L143 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcmRegistVO.cmnlId}"> | 데이터 존재 여부에 따른 표시 — empty cpcmRegistVO.cmnlId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${empty cpcmRegistVO.sanctnId}"> | 데이터 존재 여부에 따른 표시 — empty cpcmRegistVO.sanctnId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L10 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_001'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_001'(제정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_002'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_002'(개정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L53 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_003'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_003'(폐기) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L54 |
| JSTL <c:if> | <c:if test="${!empty cpcmRegistVO.confmOpn}"> | 데이터 존재 여부에 따른 표시 — !empty cpcmRegistVO.confmOpn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L179 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L199 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty cpcmRegistVO.tyCdId}"> | 데이터 존재 여부에 따른 표시 — empty cpcmRegistVO.tyCdId | 삼항 연산자/switch 렌더링 | L37 |
| JSTL <c:forEach> | <c:forEach items="${cmnlList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L118 |
| JSTL <c:forEach> | <c:forEach items="${lrgList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L157 |
| <spring:message> | 다국어 메시지 키 47건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L34 |
| <form:form> | <form:form commandName="cpcmRegistVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 11건 (sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="tyCdId" queryKey="selectCodeList" paramVal="CPW_111"> | 공통코드 CPW_111(사규유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_111" /> + /api/codes/CPW_111 | L38 |
| 커스텀 태그 <ct:comm> | <ct:comm id="clCdId" queryKey="selectCodeList" paramVal="CPW_123"> | 공통코드 CPW_123(사규분류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_123" /> + /api/codes/CPW_123 | L47 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L18 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L174 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcmRegistVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpcmRegistVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L196 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L174 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L375 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L199 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L251 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L74 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L221 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L129 |

화면 스크립트 함수: `fn_relateCmnlPopup()` L239, `fn_setRelateCmnl()` L275, `goFindLawPopup()` L311, `fn_lawAdd()` L335, `fn_lawViewPopup()` L364, `fn_save()` L372

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcmRegistPopupList (/cpcm/regist/popup/list.do) | 팝업 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpcmRegistList (/cpcm/regist/list.do) | 이동 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpcm/regist/insert.do) | 처리 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcm/regist/update.do) | 처리 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpcm/reqest/delete.do) | 처리 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CplwLawAllPopupView (/cplw/law/lawAllPopupView.do) | 이동 | sttusCdId, cmnlId, histBgndt, seCdId, srchTyCd, tyCdId, mngtDeptId, mngtDeptBgnde, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070301_04-001 | FN | '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070301_04-002 | FN | '표 #2' 목록에 법규구분, 법규명, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_070301_04-003 | FN | [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcm/regist/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070301_04-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/regist/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_070301_04-005 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcm/regist/insert.do, /cpcm/regist/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_070301_04-006 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcm/regist/insert.do, /cpcm/regist/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_070301_04-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcm/reqest/delete.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_070301_04-008 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-FN-CPS_070301_04-009 | FN | 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-7 |
| REQ-UI-CPS_070301_04-010 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_070301_04-011 | DT | 화면에서 사용하는 서버 요청 11건(/cpcm/regist/modify.do, /cpcm/regist/regist.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070301_04-012 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_070301_04-013 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070301_04-014 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_070301_04-015 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.5 [CPS_070301_05] 사규등록 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_070301_05 / 사규등록 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcm/regist/CpcmRegistView.jsp (237 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpcmRegistController.view → /cpcm/regist/view.do |
| 호출 파라미터 | cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr |
| 화면 목적 | 현업(집행)부서 담당자가 사규등록 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpcm/regist/CpcmRegistView.jsp:L19-L105 |
| 목록 영역 — 표 #2 | 그리드(2개 컬럼) | 행 클릭: fn_lawViewPopup('${r.lrgId}'); | cpcm/regist/CpcmRegistView.jsp:L111-L133 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼) | 행 클릭: fn_viewPopup('${r.cmnlId}','${r.histBgndt}'); | cpcm/regist/CpcmRegistView.jsp:L163-L191 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcm/regist/CpcmRegistView.jsp:L13 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcm/regist/CpcmRegistView.jsp:L139 |
| 버튼 영역 | 목록, 수정, 삭제, 개정, 폐기 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcm/regist/CpcmRegistView.jsp:L196-L203 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 유형 | cmnlId | 출력(그리드) | - | - | - | ${cmnlList[].cmnlId} | - | 목록 표 #1 L19 |
| 2 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${cmnlList[].cmnlNm} | - | 목록 표 #1 L19 |
| 3 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${cmnlList[].seCdNm} | - | 목록 표 #1 L19 |
| 4 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${cmnlList[].estbshDe} | - | 목록 표 #1 L19 |
| 5 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${cmnlList[].mngtDeptNm} | - | 목록 표 #1 L19 |
| 6 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${lrgList[].lrgCdNm} | - | 목록 표 #2 L111 |
| 7 | 법규명 | lrgId | 출력(그리드) | - | - | - | ${lrgList[].lrgId} | - | 목록 표 #2 L111 |
| 8 | 유형 | tyCdNm | 출력(그리드) | - | - | - | ${histList[].tyCdNm} | - | 목록 표 #3 L163 |
| 9 | 사규명 | cmnlNm | 출력(그리드) | - | - | - | ${histList[].cmnlNm} | - | 목록 표 #3 L163 |
| 10 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${histList[].seCdNm} | - | 목록 표 #3 L163 |
| 11 | 제정/개정/폐기일 | estbshDe | 출력(그리드) | - | - | - | ${histList[].estbshDe} | - | 목록 표 #3 L163 |
| 12 | 주관부서 | mngtDeptNm | 출력(그리드) | - | - | - | ${histList[].mngtDeptNm} | - | 목록 표 #3 L163 |
| 13 | cmnlId | cmnlId | hidden | - | - | - | ${cpcmRegistVO.cmnlId} | - | 화면 간 전달 값 · L7 |
| 14 | histBgndt | histBgndt | hidden | - | - | - | ${cpcmRegistVO.histBgndt} | - | 화면 간 전달 값 · L8 |
| 15 | seCdId | seCdId | hidden | - | - | - | ${cpcmRegistVO.seCdId} | - | 화면 간 전달 값 · L9 |
| 16 | typeCd | typeCd | hidden | - | - | - | ${cpcmRegistVO.typeCd} | - | 화면 간 전달 값 · L10 |
| 17 | cmnlIdArr | cmnlIdArr | hidden | - | - | - | ${cpcmRegistVO.cmnlIdArr} | - | 화면 간 전달 값 · L94 |
| 18 | histBgndtArr | histBgndtArr | hidden | - | - | - | ${cpcmRegistVO.histBgndtArr} | - | 화면 간 전달 값 · L95 |
| 19 | lrgIdArr | lrgIdArr | hidden | - | - | - | ${cpcmRegistVO.lrgIdArr} | - | 화면 간 전달 값 · L127 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcm/regist/search.do / goSrchList | 화면 내 처리 | cpcm/regist/CpcmRegistView.jsp:L196 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcm/regist/modify.do / goAction | 페이지 이동(새로고침) | cpcm/regist/CpcmRegistView.jsp:L198 |
| 3 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcm/regist/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcm/regist/CpcmRegistView.jsp:L199 |
| 4 | 개정 | click | 수정 화면 | form submit(POST) | /cpcm/regist/modify.do / fn_modify | 페이지 이동(새로고침) | cpcm/regist/CpcmRegistView.jsp:L202, cpcm/regist/CpcmRegistView.jsp:L231 |
| 5 | 폐기 | click | 수정 화면 | form submit(POST) | /cpcm/regist/modify.do / fn_modify | 페이지 이동(새로고침) | cpcm/regist/CpcmRegistView.jsp:L203, cpcm/regist/CpcmRegistView.jsp:L231 |
| 6 | 목록 행(표 #2) | click | 행 선택 → 처리(lawAllPopupView) | 스크립트 처리(URL 참조) | /cplw/law/lawAllPopupView.do / fn_lawViewPopup | 화면 내 처리 | cpcm/regist/CpcmRegistView.jsp:L111 |
| 7 | 목록 행(표 #3) | click | 행 선택 → 처리(popupView) | 스크립트 처리(URL 참조) | /cpcm/regist/popupView.do / fn_viewPopup | 화면 내 처리 | cpcm/regist/CpcmRegistView.jsp:L163 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_001'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_001'(제정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_002'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_002'(개정) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.seCdId eq 'CPW_112_003'}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.seCdId eq 'CPW_112_003'(폐기) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${!empty cpcmRegistVO.confmOpn}"> | 데이터 존재 여부에 따른 표시 — !empty cpcmRegistVO.confmOpn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L144 |
| JSTL <c:if> | <c:if test="${fn:length(histList) != 0 and cpcmRegistVO.sttusCdId eq 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — fn:length(histList) != 0 and cpcmRegistVO.sttusCdId eq 'COM_023_007'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L160 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.calBtn and authAt eq 'Y'}"> | 권한·사용자에 따른 표시 — cpcmRegistVO.calBtn and authAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L197 |
| JSTL <c:if> | <c:if test="${cpcmRegistVO.sttusCdId eq 'COM_023_007' and cpcmRegistVO.seCdId ne 'CPW_112_003' and authAt eq 'Y' and cpcmRegistVO.mngtDeptId eq user.deptId}"> | 업무 상태(코드)에 따른 표시 분기 — cpcmRegistVO.sttusCdId eq 'COM_023_007'(완료) and cpcmRegistVO.seCdId ne 'CPW_112_003'(폐기) and authAt eq 'Y' and cpcmRegistVO.mngtDeptId eq user.deptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L201 |
| JSTL <c:forEach> | <c:forEach items="${cmnlList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L91 |
| JSTL <c:forEach> | <c:forEach items="${lrgList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L123 |
| JSTL <c:forEach> | <c:forEach items="${histList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L181 |
| <spring:message> | 다국어 메시지 키 40건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L28 |
| <form:form> | <form:form commandName="cpcmRegistVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 7건 (cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L13 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L139 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpcmRegistVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpcmRegistVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L198 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L199 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L221 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L211 |

화면 스크립트 함수: `fn_viewPopup()` L215, `fn_lawViewPopup()` L224, `fn_modify()` L231

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcmRegistList (/cpcm/regist/search.do) | 이동 | cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcmRegistRegist (/cpcm/regist/modify.do) | 이동 | cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcm/regist/delete.do) | 처리 | cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CplwLawAllPopupView (/cplw/law/lawAllPopupView.do) | 이동 | cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcmRegistPopupView (/cpcm/regist/popupView.do) | 이동 | cmnlId, histBgndt, seCdId, typeCd, cmnlIdArr, histBgndtArr, lrgIdArr | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_070301_05-001 | FN | '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_070301_05-002 | FN | '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_070301_05-003 | FN | '표 #3' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_070301_05-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/regist/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_070301_05-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcm/regist/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_070301_05-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcm/regist/delete.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_070301_05-007 | FN | [개정] 기능을 제공해야 한다 — 수정 화면 (/cpcm/regist/modify.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_070301_05-008 | FN | [폐기] 기능을 제공해야 한다 — 수정 화면 (/cpcm/regist/modify.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_070301_05-009 | FN | 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-6 |
| REQ-FN-CPS_070301_05-010 | FN | 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-7 |
| REQ-UI-CPS_070301_05-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_070301_05-012 | DT | 화면에서 사용하는 서버 요청 8건(/cpcm/regist/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcm/regist/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_070301_05-013 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(5건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_070301_05-014 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제, 개정, 폐기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_070301_05-015 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_070301_05-016 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_070301_01 | /cpcm/regist/list.do | POST | 화면 진입(GET/POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmRegistList | CpcmRegistController.list | 목록 조회 |
| 2 | CPS_070301_01 | /cpcm/regist/search.do | POST | 화면 진입(GET/POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmRegistList | CpcmRegistController.list | 목록 조회 |
| 3 | CPS_070301_01 | /cpcm/regist/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpcmRegistController.exceldown | 엑셀 다운로드 |
| 4 | CPS_070301_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPS_070301_01 | /cpcm/regist/regist.do | POST | form submit(POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmRegistRegist | CpcmRegistController.regist | 등록 화면 |
| 6 | CPS_070301_01 | /cpcm/regist/view.do | POST | form submit(POST) | srchTyCdId, srchSeCdId, srchBgnde, srchEndde, srchClCdId, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcmRegistView | CpcmRegistController.view (GenericController) | 상세 조회 |
| 7 | CPS_070301_02 | /cpcm/regist/popup/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → CpcmRegistPopupList | CpcmRegistController.popupList | 팝업 목록 조회 |
| 8 | CPS_070301_02 | /cpcm/regist/popup/search.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → CpcmRegistPopupList | CpcmRegistController.popupList | 팝업 목록 조회 |
| 9 | CPS_070301_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 10 | CPS_070301_03 | /cpcm/regist/popupView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmRegistPopupView | CpcmRegistController.popupView | 처리(popupView) |
| 11 | CPS_070301_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 12 | CPS_070301_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 13 | CPS_070301_03 | /cplw/law/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |
| 14 | CPS_070301_04 | /cpcm/regist/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmRegistRegist | CpcmRegistController.modify | 수정 화면 |
| 15 | CPS_070301_04 | /cpcm/regist/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmRegistRegist | CpcmRegistController.regist | 등록 화면 |
| 16 | CPS_070301_04 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 17 | CPS_070301_04 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 18 | CPS_070301_04 | /cpcm/regist/list.do | POST | form submit(POST) | - | ModelAndView → CpcmRegistList | CpcmRegistController.list | 목록 조회 |
| 19 | CPS_070301_04 | /cpcm/reqest/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | 확인 필요(매핑 미검출) | 삭제 처리 |
| 20 | CPS_070301_04 | /cpcm/regist/popup/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpcmRegistPopupList | CpcmRegistController.popupList | 팝업 목록 조회 |
| 21 | CPS_070301_04 | /cplw/law/findLaw/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwFindLawPopup | CplwLawController.findLawList | 목록 조회 |
| 22 | CPS_070301_04 | /cplw/law/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |
| 23 | CPS_070301_04 | /cpcm/regist/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpcmRegistController.insert (GenericController) | 등록 처리 |
| 24 | CPS_070301_04 | /cpcm/regist/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpcmRegistController.update (GenericController) | 수정 처리 |
| 25 | CPS_070301_05 | /cpcm/regist/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpcmRegistView | CpcmRegistController.view (GenericController) | 상세 조회 |
| 26 | CPS_070301_05 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 27 | CPS_070301_05 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 28 | CPS_070301_05 | /cpcm/regist/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcmRegistList | CpcmRegistController.list | 목록 조회 |
| 29 | CPS_070301_05 | /cpcm/regist/modify.do | POST | form submit(POST) | - | ModelAndView → CpcmRegistRegist | CpcmRegistController.modify | 수정 화면 |
| 30 | CPS_070301_05 | /cpcm/regist/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpcmRegistController.delete (GenericController) | 삭제 처리 |
| 31 | CPS_070301_05 | /cpcm/regist/popupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpcmRegistPopupView | CpcmRegistController.popupView | 처리(popupView) |
| 32 | CPS_070301_05 | /cplw/law/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_070301_01 | list | /api/cpcm/regist | GET | ?srchTyCdId&srchSeCdId&srchBgnde&srchEndde&srchClCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [tyCdNm, clCdNm, cmnlNm, seCdNm, opertnDe, estbshDe], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_070301_01 | /cpcm/regist/exceldown.do | /api/cpcm/regist/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_01 | /cpcm/regist/regist.do | /api/cpcm/regist/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_01 | /cpcm/regist/view.do | /api/cpcm/regist/{cmnlId} | GET | path: cmnlId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_02 | list | /api/cpcm/regist/popup | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [tyCdNm, cmnlNm, seCdNm, opertnDe, estbshDe, mngtDeptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_070301_03 | cpcmRegistVO | /api/cpcm/regist/popupView | GET | - | { cpcmRegistVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_03 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | POST | body: CpcmRegistVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_04 | cpcmRegistVO | /api/cpcm/regist/{sttusCdId} | GET | path: sttusCdId | { cpcmRegistVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_04 | /cpcm/regist/list.do | /api/cpcm/regist | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_04 | /cpcm/reqest/delete.do | /api/cpcm/reqest/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_04 | /cpcm/regist/popup/list.do | /api/cpcm/regist/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_04 | /cplw/law/findLaw/list.do | /api/cplw/law | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_04 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | POST | body: CpcmRegistVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_05 | cpcmRegistVO | /api/cpcm/regist/{cmnlId} | GET | path: cmnlId | { cpcmRegistVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_05 | /cpcm/regist/search.do | /api/cpcm/regist | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_05 | /cpcm/regist/popupView.do | /api/cpcm/regist/popupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_070301_05 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | POST | body: CpcmRegistVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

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
| CPS_070301_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_070301_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_070301_04 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_070301_05 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 5본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPS_070301_01 | CPS_070301_02 | CPS_070301_03 | CPS_070301_04 | CPS_070301_05 | 비고 |
|---|---|---|---|---|---|---|---|
| TB_COBZ_JOBCHRG | 업무담당자관리 | R | R | R | R | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R | R | R | R | R |  |
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R | R | R |  |
| TB_COSY_AUTH_DEPT | 권한부서 | R | R | R | R | R |  |
| TB_COSY_AUTH_USER | 권한사용자 | R | R | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R | R |  |
| TB_CPCA_TARGET_DEPT | 준법 대상부서 | R | R | R | R | R |  |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 | R | R | R | R | R |  |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 | R | R | R | R | R |  |
| TB_CPCM_CMNL | 사규 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCM_CMNL_DOC_MAPNG | 사규 문서 매핑 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCM_CMNL_LRG_MAPNG | 사규 법규 매핑 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCM_CMNL_MAPNG | 관련사규 매핑 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPLW_LRG | 법규기본 | R | R | R | R | R |  |
| TB_CPLW_LRG_IF | 법규코드 | R | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_070301_01 | CpcmRegistController | CpcmRegistServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |
| CPS_070301_02 | CpcmRegistController | CpcmRegistServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |
| CPS_070301_03 | CpcmRegistController | CpcmRegistServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |
| CPS_070301_04 | CpcmRegistController | CpcmRegistServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |
| CPS_070301_05 | CpcmRegistController | CpcmRegistServiceImpl | CpcmRegistMapper | cpcm/regist/CpcmRegistMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcm/regist | GET | CpcmRegistController.list → CpcmRegistServiceImpl → CpcmRegistMapper | ?srchTyCdId&srchSeCdId&srchBgnde&srchEndde&srchClCdId&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [tyCdNm, clCdNm, cmnlNm, seCdNm, opertnDe, estbshDe], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/excel | GET | CpcmRegistController.exceldown → CpcmRegistServiceImpl → CpcmRegistMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/new | GET | CpcmRegistController.regist → CpcmRegistServiceImpl → CpcmRegistMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/{cmnlId} | GET | CpcmRegistController.view → CpcmRegistServiceImpl → CpcmRegistMapper | path: cmnlId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/popup | GET | CpcmRegistController.popupList → CpcmRegistServiceImpl → CpcmRegistMapper | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [tyCdNm, cmnlNm, seCdNm, opertnDe, estbshDe, mngtDeptNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/popupView | GET | CpcmRegistController.popupView → CpcmRegistServiceImpl → CpcmRegistMapper | - | { cpcmRegistVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lawAllPopupView | POST | CplwLawController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | body: CpcmRegistVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/regist/{sttusCdId} | GET | CpcmRegistController.modify → CpcmRegistServiceImpl → CpcmRegistMapper | path: sttusCdId | { cpcmRegistVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcm/reqest/{sttusCdId} | DELETE | 확인 필요 | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law | GET | CplwLawController.findLawList → CplwLawServiceImpl → CplwLawMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_070301_01 | 권한·사용자에 따른 표시: authAt eq 'Y' 일 때 [제정등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/regist/CpcmRegistList.jsp:L64 |
| BR-002 | CPS_070301_04 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/regist/CpcmRegistRegist.jsp:L199 |
| BR-003 | CPS_070301_05 | 권한·사용자에 따른 표시: cpcmRegistVO.calBtn and authAt eq 'Y' 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/regist/CpcmRegistView.jsp:L198 |
| BR-004 | CPS_070301_05 | 권한·사용자에 따른 표시: cpcmRegistVO.calBtn and authAt eq 'Y' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/regist/CpcmRegistView.jsp:L199 |
| BR-005 | CPS_070301_05 | 업무 상태(코드)에 따른 표시 분기: cpcmRegistVO.sttusCdId eq 'COM_023_007'(완료) and cpcmRegistVO.seCdId ne 'CPW_112_003'(폐기) and authAt eq 'Y' and cpcmRegistVO.mngtDeptId eq user.deptId 일 때 [개정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/regist/CpcmRegistView.jsp:L202 |
| BR-006 | CPS_070301_05 | 업무 상태(코드)에 따른 표시 분기: cpcmRegistVO.sttusCdId eq 'COM_023_007'(완료) and cpcmRegistVO.seCdId ne 'CPW_112_003'(폐기) and authAt eq 'Y' and cpcmRegistVO.mngtDeptId eq user.deptId 일 때 [폐기] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcm/regist/CpcmRegistView.jsp:L203 |
| BR-007 | 전 화면 | comSave() — 관련사규, 관련법규, 관련문서 등록/삭제 [코드: CPW_111_001(규정), CPW_111_002(세칙), CPW_111_003(지침)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcmRegistServiceImpl.java:L91 |
| BR-008 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcmRegistServiceImpl.java:L151 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 분류(clCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 유형(tyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 구분(seCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 공개여부(othbcAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 시행일(opertnDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 제정/개정/폐기일(estbshDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 사규명(cmnlNm) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| 내용(cmnlCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpcmRegistVO) | Zod 스키마 + 서버 @Valid | validator/cpcm/regist/CpcmRegist.xml |
| $(this).find("#cmnlIdArr").val() == vo.cmnlId && $(this).find("#histBgndtArr").val() == vo.histBgndt | 스크립트 검증 | 이미 선택한 사규입니다. | JS | Zod refine / 서버 검증 | cpcm/regist/CpcmRegistRegist.jsp:L282 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 유형을 선택하셔야 관련사규를 선택 할 수 있습니다. | alert() → Toast | cpcm/regist/CpcmRegistRegist.jsp:L253 |
| MSG-002 | 알림 | 이미 선택한 사규입니다. | alert() → Toast | cpcm/regist/CpcmRegistRegist.jsp:L283 |
| MSG-003 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpcm/regist/CpcmRegistRegist.jsp:L384 |
| MSG-004 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpcm/regist/CpcmRegistRegist.jsp:L199 |
| MSG-005 | 서버 | 사규이력 (cpw.cpcm.histinfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 관련사규 (cpw.cpcm.relateCmnl) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 유형 (cpw.cpcm.tyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 분류 (cpw.cpcm.clCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 사규명 (cpw.cpcm.cmnlNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 구분 (cpw.cpcm.seCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 시행일 (cpw.cpcm.opertnDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 제정/개정/폐기일 (cpw.cpcm.estbshDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 주관부서 (cpw.cpcm.mngtDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 사규등록 (cpw.cpcm.regist) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사규등록 목록 (/cpcm/regist/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_070301_01 |
| 사규등록 검색 (/cpcm/regist/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_070301_02 |
| 사규등록 상세조회 (/cpcm/regist/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_070301_03 |
| 사규등록 등록화면 (/cpcm/regist/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPS_070301_04 |
| 사규등록 수정화면 (/cpcm/regist/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_070301_05 |
| 사규등록 등록처리 (/cpcm/regist/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_070301_06 |
| 사규등록 수정처리 (/cpcm/regist/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_070301_07 |
| 사규등록 삭제처리 (/cpcm/regist/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_070301_08 |
| 사규등록 엑셀다운 (/cpcm/regist/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_070301_09 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 83곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: cmnlId, histBgndt, typeCd, srchTyCd, seCdId, cmnlIdArr, histBgndtArr, lrgIdArr, sttusCdId, tyCdId, mngtDeptId, mngtDeptBgnde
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
| CPS_070301_01 | /cpcm/regist/list.do, /cpcm/regist/search.do | /cpcm/regist | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_070301_02 | /cpcm/regist/popup/list.do, /cpcm/regist/popup/search.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_070301_03 | /cpcm/regist/popupView.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_070301_04 | /cpcm/regist/modify.do, /cpcm/regist/regist.do | /cpcm/regist/new , /cpcm/regist/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_070301_05 | /cpcm/regist/view.do | /cpcm/regist/:cmnlId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_070301_01, CPS_070301_02 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_070301_01, CPS_070301_02, CPS_070301_03, CPS_070301_04, CPS_070301_05 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_070301_01, CPS_070301_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_070301_01, CPS_070301_02, CPS_070301_04, CPS_070301_05 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_070301_01, CPS_070301_04 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPS_070301_02, CPS_070301_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_070301_04, CPS_070301_05 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_070301_04 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_070301_03, CPS_070301_05 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_070301_03, CPS_070301_04, CPS_070301_05 |  |
| 업무 | <CpcmRegistList /> | cpcm/regist/CpcmRegistList.jsp | CPS_070301_01 | 목록 |
| 업무 | <CpcmRegistPopupList /> | cpcm/regist/CpcmRegistPopupList.jsp | CPS_070301_02 | 팝업 |
| 업무 | <CpcmRegistPopupView /> | cpcm/regist/CpcmRegistPopupView.jsp | CPS_070301_03 | 팝업 |
| 업무 | <CpcmRegistRegist /> | cpcm/regist/CpcmRegistRegist.jsp | CPS_070301_04 | 등록·수정 |
| 업무 | <CpcmRegistView /> | cpcm/regist/CpcmRegistView.jsp | CPS_070301_05 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_070301_01, CPS_070301_04, CPS_070301_05 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_070301_01, CPS_070301_04, CPS_070301_05 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_070301_02, CPS_070301_03 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPS_070301_04, CPS_070301_05 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_070301_01, CPS_070301_02, CPS_070301_03, CPS_070301_04, CPS_070301_05 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_070301_01 | REQ-FN-CPS_070301_01-001 — 검색 조건(유형, 구분, 제정/개정/폐기일, ~, 분류, 상태, 검색구분, 검색어)으로 사규등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-FN-CPS_070301_01-002 — '검색 결과 총 n 건' 목록에 유형, 분류, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태 컬럼을 표시해야 한다 (정렬: 유형, 분류, 사규명, 구분, 시행일, 제 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-FN-CPS_070301_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcm/regist/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-FN-CPS_070301_01-004 — [제정등록] 기능을 제공해야 한다 — 등록 화면 (/cpcm/regist/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-FN-CPS_070301_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcm/regist/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-FN-CPS_070301_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-SC-CPS_070301_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 제정등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_01 | REQ-FN-CPS_070301_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_02 | REQ-FN-CPS_070301_02-001 — 검색 조건(검색구분, 검색어)으로 사규등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_02 | REQ-FN-CPS_070301_02-002 — '검색 결과 총 n 건' 목록에 유형, 사규명, 구분, 시행일, 제정/개정/폐기일, 주관부서, 상태 컬럼을 표시해야 한다 (정렬: 유형, 사규명, 구분, 시행일, 제정/개정/폐기일 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_02 | REQ-FN-CPS_070301_02-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcm/regist/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_02 | REQ-FN-CPS_070301_02-004 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_02 | REQ-SC-CPS_070301_02-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-001 — '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-002 — '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-003 — '표 #3' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-004 — 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-005 — 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-BR-CPS_070301_03-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_03 | REQ-FN-CPS_070301_03-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-001 — '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-002 — '표 #2' 목록에 법규구분, 법규명, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-003 — [추가] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcm/regist/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/regist/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-005 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcm/regist/insert.do, /cpcm/regist/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-006 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcm/regist/insert.do, /cpcm/regist/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcm/reqest/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-008 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-009 — 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-BR-CPS_070301_04-012 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-SC-CPS_070301_04-013 — 버튼유형(COM_020) 권한에 따라 [추가, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-014 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_04 | REQ-FN-CPS_070301_04-015 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-001 — '표 #1' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-002 — '표 #2' 목록에 법규구분, 법규명 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-003 — '표 #3' 목록에 유형, 사규명, 구분, 제정/개정/폐기일, 주관부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcm/regist/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcm/regist/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcm/regist/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-007 — [개정] 기능을 제공해야 한다 — 수정 화면 (/cpcm/regist/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-008 — [폐기] 기능을 제공해야 한다 — 수정 화면 (/cpcm/regist/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-009 — 목록 행 선택 시 '처리(lawAllPopupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-010 — 목록 행 선택 시 '처리(popupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-BR-CPS_070301_05-013 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(5건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-SC-CPS_070301_05-014 — 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제, 개정, 폐기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-015 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_070301_05 | REQ-FN-CPS_070301_05-016 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
