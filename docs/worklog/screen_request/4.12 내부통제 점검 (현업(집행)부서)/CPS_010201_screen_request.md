# JSP → React 전환 요구사항 정의서 — CPS_010201 자율점검 수행

> 근거: `blueit/docs/screen_analize.pdf` 4.12 내부통제 점검(현업(집행)부서) No.105 · 메뉴 ID CPS_010201 · 진입 URL `/cpca/exc/list.do`  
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
| 포함 범위 | CPS_010201 메뉴(내부통제 점검 > 내부통제 자율점검 > 자율점검 수행) 화면 JSP 3본: CpcaExcList, CpcaExcRegist, CpcaExcView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 자율점검 업무구분 | 공통코드 CPW_201 — 자율점검, 공정거래, 수시(기타)점검 |
| 업무상태[7단계] | 공통코드 COM_023 — 작성, 회수, 진행, 반려, 승인요청, 승인반려, 완료 |
| 보고항목[있음/없음] | 공통코드 CPW_042 — 있음, 없음 |
| 보고항목[예/아니요] | 공통코드 CPW_043 — 예, 아니요 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_010201_01 | 자율점검 수행 목록 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 수행 | /WEB-INF/jsp/cpca/exc/CpcaExcList.jsp | /cpca/exc/list.do, /cpca/exc/search.do | CpcaExcController.list(), CpcaExcController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPS_010201_02 | 자율점검 수행 등록/수정 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 수행 | /WEB-INF/jsp/cpca/exc/CpcaExcRegist.jsp | /cpca/exc/regist.do, /cpca/exc/modify.do | CpcaExcController.regist(), CpcaExcController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPS_010201_03 | 자율점검 수행 상세 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 수행 | /WEB-INF/jsp/cpca/exc/CpcaExcView.jsp | /cpca/exc/view.do | CpcaExcController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp | 업무 공통 조각 화면(IncCpcaPlanView) | 4 | <IncCpcaPlanView /> |
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | 11 | <FileUpload multiple /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPS_010201_01] 자율점검 수행 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010201_01 / 자율점검 수행 목록 |
| JSP 경로 | /WEB-INF/jsp/cpca/exc/CpcaExcList.jsp (101 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpca/exc/list.do); CpcaExcController.list → /cpca/exc/list.do; CpcaExcController.list → /cpca/exc/search.do |
| 호출 파라미터 | planId, deptId |
| 화면 목적 | 현업(집행)부서 담당자가 자율점검 수행 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대상업무, 점검년월, ~, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpca/exc/CpcaExcList.jsp:L9-L47 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}', '${r.deptId}', '${r.sttusCdId}', '${r.submitSttusAt}', '${r.targetUserAt}'); | cpca/exc/CpcaExcList.jsp:L48-L82 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpca/exc/CpcaExcList.jsp:L83 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/exc/CpcaExcList.jsp:L40 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대상업무 | srchJobTypeCdId | 선택(콤보) | N | - | - | ${cpcaExcVO.srchJobTypeCdId} | 공통코드 CPW_201(자율점검 업무구분) | 검색 조건 · L13 |
| 2 | 점검년월 | srchPlanBgnYm | 텍스트 | N | - | - | ${cpcaExcVO.srchPlanBgnYm} | - | 검색 조건 · L18 |
| 3 | ~ | srchPlanEndYm | 텍스트 | N | - | - | ${cpcaExcVO.srchPlanEndYm} | - | 검색 조건 · L20 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpcaExcVO.srchSttusCdId} | 공통코드 COM_023(업무상태[7단계]) | 검색 조건 · L24 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cpcaExcVO.srchTy} | 고정 옵션 | 검색 조건 · L30 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpcaExcVO.srchWrd} | - | 검색 조건 · L37 |
| 7 | 대상업무 | jobTypeCdNm | 출력(그리드) | - | - | - | ${list[].jobTypeCdNm} | - | 목록 표 #1 L48 · 정렬키 JOB_TYPE_CD_ID |
| 8 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L48 · 정렬키 PLAN_YM |
| 9 | 제출기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L48 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 10 | 계획명 | deptNm | 출력(그리드) | - | - | - | ${list[].deptNm} | - | 목록 표 #1 L48 · 정렬키 PLAN_SJ |
| 11 | 보고제목 | excSj | 출력(그리드) | - | - | - | ${list[].excSj} | - | 목록 표 #1 L48 · 정렬키 EXC_SJ |
| 12 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L48 · 정렬키 STTUS_CD_ID |
| 13 | planId | planId | hidden | - | - | - | ${cpcaExcVO.planId} | - | 화면 간 전달 값 · L6 |
| 14 | deptId | deptId | hidden | - | - | - | ${cpcaExcVO.deptId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpca/exc/search.do / goAction | 페이지 새로고침(목록 재조회) | cpca/exc/CpcaExcList.jsp:L40 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 수정 화면 | form submit(POST) | /cpca/exc/modify.do / fn_view | 페이지 이동(새로고침) | cpca/exc/CpcaExcList.jsp:L48 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L71 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpcaExcVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (planId, deptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchJobTypeCdId" queryKey="selectCodeList" paramVal="CPW_201"> | 공통코드 CPW_201(자율점검 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_201" /> + /api/codes/CPW_201 | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_023"> | 공통코드 COM_023(업무상태[7단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_023" /> + /api/codes/COM_023 | L24 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L83 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L40 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L83 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L62 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L18 |

화면 스크립트 함수: `fn_view()` L89

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaExcRegist (/cpca/exc/modify.do) | 이동 | planId, deptId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaExcView (/cpca/exc/view.do) | 이동 | planId, deptId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010201_01-001 | FN | 검색 조건(대상업무, 점검년월, ~, 상태, 검색구분, 검색어)으로 자율점검 수행 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_010201_01-002 | FN | '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 제출기간, 계획명, 보고제목, 상태 컬럼을 표시해야 한다 (정렬: 대상업무, 점검년월, 제출기간, 계획명, 보고제목, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010201_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/exc/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010201_01-004 | FN | 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPS_010201_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_010201_01-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpca/exc/list.do, /cpca/exc/search.do, /goPagination.do, /cpca/exc/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010201_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPS_010201_02] 자율점검 수행 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010201_02 / 자율점검 수행 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpca/exc/CpcaExcRegist.jsp (434 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do, /file/fileUploadArr.do |
| 진입 경로 | CpcaExcController.regist → /cpca/exc/regist.do; CpcaExcController.modify → /cpca/exc/modify.do |
| 호출 파라미터 | planId, deptId, sttusCdId, chkiemIdArr, atchAtArr, atchExcpAtArr, rptiemIdArr, resultUnityCntArr, resultUnityIdArr, rptiemIdDetailArr, detailSnArr, dltyCdIdArr, resultDltyRmArr |
| 화면 목적 | 현업(집행)부서 담당자가 자율점검 수행 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(5개 컬럼) | - | cpca/exc/CpcaExcRegist.jsp:L76-L109 |
| 목록 영역 — 표 #3 | 그리드(7개 컬럼), 체크박스 | - | cpca/exc/CpcaExcRegist.jsp:L116-L207 |
| 입력/표시 영역 — 표 #1 | 보고제목, 내용, 파일첨부 | 항목 3개 · 필수 1개 | cpca/exc/CpcaExcRegist.jsp:L25-L46 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpca/exc/CpcaExcRegist.jsp:L18 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpca/exc/CpcaExcRegist.jsp:L41 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cpca/exc/CpcaExcRegist.jsp:L159 |
| 버튼 영역 | 목록, 임시저장, 결재요청 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/exc/CpcaExcRegist.jsp:L50-L52 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대분류 | bestUpperChkiemCn | 출력(그리드) | - | - | - | ${clist[].bestUpperChkiemCn} | - | 목록 표 #2 L76 |
| 2 | 중분류 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #2 L76 |
| 3 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L76 |
| 4 | 점검결과 | typeString | 출력(그리드) | - | - | - | ${clist[].typeString} | - | 목록 표 #2 L76 |
| 5 | 비고 | resultTypeRm | 출력(그리드) | - | - | - | ${clist[].resultTypeRm} | - | 목록 표 #2 L76 |
| 6 | 대분류 | bestUpperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].bestUpperRptiemCn} | - | 목록 표 #3 L116 |
| 7 | 중분류 | upperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].upperRptiemCn} | - | 목록 표 #3 L116 |
| 8 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L116 |
| 9 | 점검결과 | resultRptiemRm | 출력(그리드) | - | - | - | ${rlist[].resultRptiemRm} | - | 목록 표 #3 L116 |
| 10 | 파일첨부 | atchAt | 출력(그리드) | - | - | - | ${rlist[].atchAt} | - | 목록 표 #3 L116 |
| 11 | 항목명 | detailNm | 출력(그리드) | - | - | - | ${rlist[].detailNm} | - | 목록 표 #3 L116 |
| 12 | 항목결과 | rptiemId | 출력(그리드) | - | - | - | ${rlist[].rptiemId} | - | 목록 표 #3 L116 |
| 13 | 보고제목 | excSj | 텍스트 | Y | - | 최대 500 byte | ${cpcaExcVO.excSj} | - | 입력 · 표 #1 L25 |
| 14 | 내용 | excCn | 장문(textarea) | N | - | - | ${cpcaExcVO.excCn} | - | 입력 · 표 #1 L25 |
| 15 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L25 |
| 16 | planId | planId | hidden | - | - | - | ${cpcaExcVO.planId} | - | 화면 간 전달 값 · L8 |
| 17 | deptId | deptId | hidden | - | - | - | ${cpcaExcVO.deptId} | - | 화면 간 전달 값 · L9 |
| 18 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpcaExcVO.sttusCdId} | - | 화면 간 전달 값 · L10 |
| 19 | chkiemIdArr | chkiemIdArr | hidden | - | - | - | ${cpcaExcVO.chkiemIdArr} | - | 화면 간 전달 값 · L101 |
| 20 | atchAtArr | atchAtArr | hidden | - | - | - | ${cpcaExcVO.atchAtArr} | - | 화면 간 전달 값 · L152 |
| 21 | atchExcpAtArr | atchExcpAtArr | hidden | - | - | - | ${cpcaExcVO.atchExcpAtArr} | - | 화면 간 전달 값 · L153 |
| 22 | rptiemIdArr | rptiemIdArr | hidden | - | - | - | ${cpcaExcVO.rptiemIdArr} | - | 화면 간 전달 값 · L154 |
| 23 | resultUnityCntArr | resultUnityCntArr | hidden | - | - | - | ${cpcaExcVO.resultUnityCntArr} | - | 화면 간 전달 값 · L155 |
| 24 | resultUnityIdArr | resultUnityIdArr | hidden | - | - | - | ${cpcaExcVO.resultUnityIdArr} | - | 화면 간 전달 값 · L156 |
| 25 | rptiemIdDetailArr | rptiemIdDetailArr | hidden | - | - | - | ${cpcaExcVO.rptiemIdDetailArr} | - | 화면 간 전달 값 · L180 |
| 26 | detailSnArr | detailSnArr | hidden | - | - | - | ${cpcaExcVO.detailSnArr} | - | 화면 간 전달 값 · L181 |
| 27 | dltyCdIdArr | dltyCdIdArr | hidden | - | - | - | ${cpcaExcVO.dltyCdIdArr} | - | 화면 간 전달 값 · L182 |
| 28 | resultDltyRmArr | resultDltyRmArr | hidden | - | - | - | ${cpcaExcVO.resultDltyRmArr} | - | 화면 간 전달 값 · L192 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpca/exc/list.do / goAction | 페이지 새로고침(목록 재조회) | cpca/exc/CpcaExcRegist.jsp:L50 |
| 2 | 임시저장 | click | 수정 처리 | form submit(POST) | /cpca/exc/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/exc/CpcaExcRegist.jsp:L51, cpca/exc/CpcaExcRegist.jsp:L246 |
| 3 | 결재요청 | click | 수정 처리 | form submit(POST) | /cpca/exc/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpca/exc/CpcaExcRegist.jsp:L52, cpca/exc/CpcaExcRegist.jsp:L246 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpcaExcVO.excSj}"> | 데이터 존재 여부에 따른 표시 — empty cpcaExcVO.excSj | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L13 |
| JSTL <c:if> | <c:if test="${r.rptiemId != '' && r.rptiemId != rptiemIdTemp}"> | 조건부 표시 — r.rptiemId != '' && r.rptiemId != rptiemIdTemp | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L141 |
| JSTL <c:if> | <c:if test="${r.atchAt == 'Y'}"> | 조건부 표시 — r.atchAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L166 |
| JSTL <c:if> | <c:if test="${r.atchExcpAt == 'Y'}"> | 조건부 표시 — r.atchExcpAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L170 |
| JSTL <c:set> | <c:set var="excSjTmp" value="${cpcaExcVO.excSj }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:set> | <c:set var="rptiemIdTemp" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L138 |
| JSTL <c:set> | <c:set var="rptiemIdTemp" value="${r.rptiemId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L142 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_001'(숫자) | 삼항 연산자/switch 렌더링 | L184 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_002'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_002'(문자) | 삼항 연산자/switch 렌더링 | L187 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_003'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_003'(있음/없음) | 삼항 연산자/switch 렌더링 | L190 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_004'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_004'(예/아니요) | 삼항 연산자/switch 렌더링 | L196 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L94 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L139 |
| <spring:message> | 다국어 메시지 키 35건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L14 |
| <form:form> | <form:form commandName="cpcaExcVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 13건 (planId, deptId, sttusCdId, chkiemIdArr, atchAtArr, atchExcpAtArr, rptiemIdArr, resultUnityCntArr, resultUnityIdArr, rptiemIdDetailArr, detailSnArr, dltyCdIdArr 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultDltyCdId_${r.rptiemId}_${r.detailSn}" queryKey="selectCodeList" paramVal="CPW_042"> | 공통코드 CPW_042(보고항목[있음/없음]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_042" /> + /api/codes/CPW_042 | L193 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultDltyCdId_${r.rptiemId}_${r.detailSn}" queryKey="selectCodeList" paramVal="CPW_043"> | 공통코드 CPW_043(보고항목[예/아니요]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_043" /> + /api/codes/CPW_043 | L199 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L18 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L41 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L159 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpcaPlanView)) | <IncCpcaPlanView /> | L69 |
| <validator:javascript> | <validator:javascript formName="cpcaExcVO" staticJavascript="false" xhtml="true" cdata="fa | Commons Validator 클라이언트 검증 스크립트 생성(cpcaExcVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L50 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L41 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L250 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L264 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L218 |
| 탭 전환 | 인라인 <script> 함수 | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L59 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L185 |

화면 스크립트 함수: `fn_getObjectNo()` L226, `fn_checkAtchExcp()` L239, `fn_save()` L246

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaExcList (/cpca/exc/list.do) | 이동 | planId, deptId, sttusCdId, chkiemIdArr, atchAtArr, atchExcpAtArr, rptiemIdArr, resultUnityCntArr, resultUnityIdArr, rptiemIdDetailArr, detailSnArr, dltyCdIdArr, resultDltyRmArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cpca/exc/update.do) | 처리 | planId, deptId, sttusCdId, chkiemIdArr, atchAtArr, atchExcpAtArr, rptiemIdArr, resultUnityCntArr, resultUnityIdArr, rptiemIdDetailArr, detailSnArr, dltyCdIdArr, resultDltyRmArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |
| FileUploadArr (/file/fileUploadArr.do) | 포함 | pfileUnityId, pfileVriablNm, expHelpViewAt | 서버 include(c:import) | React: <FileUpload multiple /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010201_02-001 | FN | '표 #2' 목록에 대분류, 중분류, 점검내용, 점검결과, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010201_02-002 | FN | '표 #3' 목록에 대분류, 중분류, 점검내용, 점검결과, 파일첨부, 항목명, 항목결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010201_02-003 | FN | 보고제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 보고제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010201_02-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/exc/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010201_02-005 | FN | [임시저장] 기능을 제공해야 한다 — 수정 처리 (/cpca/exc/update.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010201_02-006 | FN | [결재요청] 기능을 제공해야 한다 — 수정 처리 (/cpca/exc/update.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPS_010201_02-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_010201_02-008 | DT | 화면에서 사용하는 서버 요청 7건(/cpca/exc/regist.do, /cpca/exc/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010201_02-009 | BR | 필수 항목(보고제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_010201_02-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010201_02-011 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_010201_02-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_010201_03] 자율점검 수행 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010201_03 / 자율점검 수행 상세 |
| JSP 경로 | /WEB-INF/jsp/cpca/exc/CpcaExcView.jsp (196 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp, /sanctn/incSanctn.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpcaExcController.view → /cpca/exc/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 자율점검 수행 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(5개 컬럼) | - | cpca/exc/CpcaExcView.jsp:L85-L113 |
| 목록 영역 — 표 #3 | 그리드(7개 컬럼) | - | cpca/exc/CpcaExcView.jsp:L120-L178 |
| 입력/표시 영역 — 표 #1 | 보고제목, 내용, 파일첨부, 검토의견, 승인일자, 승인자 | 항목 6개 | cpca/exc/CpcaExcView.jsp:L14-L49 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpca/exc/CpcaExcView.jsp:L8 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpca/exc/CpcaExcView.jsp:L32 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpca/exc/CpcaExcView.jsp:L156 |
| 버튼 영역 | 목록, 신규등록, 수정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpca/exc/CpcaExcView.jsp:L57-L60 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대분류 | bestUpperChkiemCn | 출력(그리드) | - | - | - | ${clist[].bestUpperChkiemCn} | - | 목록 표 #2 L85 |
| 2 | 중분류 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #2 L85 |
| 3 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L85 |
| 4 | 점검결과 | typeDisabled | 출력(그리드) | - | - | - | ${clist[].typeDisabled} | - | 목록 표 #2 L85 |
| 5 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L85 |
| 6 | 대분류 | bestUpperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].bestUpperRptiemCn} | - | 목록 표 #3 L120 |
| 7 | 중분류 | upperRptiemCn | 출력(그리드) | - | - | - | ${rlist[].upperRptiemCn} | - | 목록 표 #3 L120 |
| 8 | 점검내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L120 |
| 9 | 점검결과 | resultRptiemRm | 출력(그리드) | - | - | - | ${rlist[].resultRptiemRm} | - | 목록 표 #3 L120 |
| 10 | 파일첨부 | resultUnityCnt | 출력(그리드) | - | - | - | ${rlist[].resultUnityCnt} | - | 목록 표 #3 L120 |
| 11 | 항목명 | detailNm | 출력(그리드) | - | - | - | ${rlist[].detailNm} | - | 목록 표 #3 L120 |
| 12 | 항목결과 | dltyCdId | 출력(그리드) | - | - | - | ${rlist[].dltyCdId} | - | 목록 표 #3 L120 |
| 13 | 보고제목 | excSj | 표시(조회) | - | - | 최대 500 byte | ${cpcaExcVO.excSj} | - | 출력 · 표 #1 L14 |
| 14 | 내용 | excCn | 장문(textarea) | - | - | - | ${cpcaExcVO.excCn} | - | 출력 · 표 #1 L14 |
| 15 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L14 |
| 16 | 검토의견 | confmOpn | 장문(textarea) | - | - | - | ${cpcaExcVO.confmOpn} | - | 출력 · 표 #1 L14 |
| 17 | 승인일자 | confmDt | 표시(조회) | - | - | date | ${cpcaExcVO.confmDt} | - | 출력 · 표 #1 L14 |
| 18 | 승인자 | confmUserNm | 표시(조회) | - | - | - | ${cpcaExcVO.confmUserNm} | - | 출력 · 표 #1 L14 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpca/exc/search.do / goSrchList | 화면 내 처리 | cpca/exc/CpcaExcView.jsp:L57 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpca/exc/regist.do / goAction | 페이지 이동(새로고침) | cpca/exc/CpcaExcView.jsp:L58 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpca/exc/modify.do / goAction | 페이지 이동(새로고침) | cpca/exc/CpcaExcView.jsp:L60 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpcaExcVO.confmUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cpcaExcVO.confmUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:if> | <c:if test="${cpcaExcVO.submitSttusAt == 'N'}"> | 조건부 표시 — cpcaExcVO.submitSttusAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L53 |
| JSTL <c:if> | <c:if test="${cpcaExcVO.calBtn}"> | 조건부 표시 — cpcaExcVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L59 |
| JSTL <c:if> | <c:if test="${r.rptiemId != '' && r.rptiemId != rptiemIdTemp}"> | 조건부 표시 — r.rptiemId != '' && r.rptiemId != rptiemIdTemp | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L145 |
| JSTL <c:if> | <c:if test="${r.resultUnityCnt > 0}"> | 조건부 표시 — r.resultUnityCnt > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L154 |
| JSTL <c:set> | <c:set var="rptiemIdTemp" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L142 |
| JSTL <c:set> | <c:set var="rptiemIdTemp" value="${r.rptiemId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L146 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_001'(숫자) | 삼항 연산자/switch 렌더링 | L169 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_002'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_002'(문자) | 삼항 연산자/switch 렌더링 | L170 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_003'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_003'(있음/없음) | 삼항 연산자/switch 렌더링 | L171 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.dltyCdId == 'CPW_041_004'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dltyCdId == 'CPW_041_004'(예/아니요) | 삼항 연산자/switch 렌더링 | L172 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L103 |
| JSTL <c:forEach> | <c:forEach items="${rlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L143 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="cpcaExcVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultDltyCdId_${r.rptiemId}_${r.detailSn}" queryKey="selectCodeList" paramVal="CPW_042"> | 공통코드 CPW_042(보고항목[있음/없음]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_042" /> + /api/codes/CPW_042 | L171 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultDltyCdId_${r.rptiemId}_${r.detailSn}" queryKey="selectCodeList" paramVal="CPW_043"> | 공통코드 CPW_043(보고항목[예/아니요]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_043" /> + /api/codes/CPW_043 | L172 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L8 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L32 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L156 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpca/plan/IncCpcaPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpcaPlanView)) | <IncCpcaPlanView /> | L78 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L58 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L189 |
| 탭 전환 | 인라인 <script> 함수 | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L68 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpcaExcList (/cpca/exc/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaExcRegist (/cpca/exc/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpcaExcRegist (/cpca/exc/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010201_03-001 | FN | '표 #2' 목록에 대분류, 중분류, 점검내용, 점검결과, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010201_03-002 | FN | '표 #3' 목록에 대분류, 중분류, 점검내용, 점검결과, 파일첨부, 항목명, 항목결과 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010201_03-003 | FN | 보고제목, 내용, 파일첨부, 검토의견, 승인일자, 승인자 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010201_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/exc/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010201_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/exc/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010201_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/exc/modify.do). | 유지 | 상 | ④-3 |
| REQ-DT-CPS_010201_03-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpca/exc/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpca/exc/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010201_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010201_03-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_010201_03-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_010201_01 | /cpca/exc/list.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaExcList | CpcaExcController.list (GenericController) | 목록 조회 |
| 2 | CPS_010201_01 | /cpca/exc/search.do | POST | 화면 진입(GET/POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaExcList | CpcaExcController.list (GenericController) | 목록 조회 |
| 3 | CPS_010201_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CPS_010201_01 | /cpca/exc/modify.do | POST | form submit(POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaExcRegist | CpcaExcController.modify (GenericController) | 수정 화면 |
| 5 | CPS_010201_01 | /cpca/exc/view.do | POST | form submit(POST) | srchJobTypeCdId, srchPlanBgnYm, srchPlanEndYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpcaExcView | CpcaExcController.view (GenericController) | 상세 조회 |
| 6 | CPS_010201_02 | /cpca/exc/regist.do | POST | 화면 진입(GET/POST) | excSj, excCn, unityId | ModelAndView → CpcaExcRegist | CpcaExcController.regist (GenericController) | 등록 화면 |
| 7 | CPS_010201_02 | /cpca/exc/modify.do | POST | 화면 진입(GET/POST) | excSj, excCn, unityId | ModelAndView → CpcaExcRegist | CpcaExcController.modify (GenericController) | 수정 화면 |
| 8 | CPS_010201_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPS_010201_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 10 | CPS_010201_02 | /cpca/exc/list.do | POST | form submit(POST) | excSj, excCn, unityId | ModelAndView → CpcaExcList | CpcaExcController.list (GenericController) | 목록 조회 |
| 11 | CPS_010201_02 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUploadArr | 처리(fileUploadArr) |
| 12 | CPS_010201_02 | /cpca/exc/update.do | POST | form submit(POST) | excSj, excCn, unityId | 리다이렉트(PRG) | CpcaExcController.update (GenericController) | 수정 처리 |
| 13 | CPS_010201_03 | /cpca/exc/view.do | POST | 화면 진입(GET/POST) | excSj, excCn, unityId, confmOpn, confmDt, confmUserNm | ModelAndView → CpcaExcView | CpcaExcController.view (GenericController) | 상세 조회 |
| 14 | CPS_010201_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 15 | CPS_010201_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 16 | CPS_010201_03 | /cpca/exc/search.do | POST | 스크립트 처리 | - | ModelAndView → CpcaExcList | CpcaExcController.list (GenericController) | 목록 조회 |
| 17 | CPS_010201_03 | /cpca/exc/regist.do | POST | form submit(POST) | excSj, excCn, unityId, confmOpn, confmDt, confmUserNm | ModelAndView → CpcaExcRegist | CpcaExcController.regist (GenericController) | 등록 화면 |
| 18 | CPS_010201_03 | /cpca/exc/modify.do | POST | form submit(POST) | excSj, excCn, unityId, confmOpn, confmDt, confmUserNm | ModelAndView → CpcaExcRegist | CpcaExcController.modify (GenericController) | 수정 화면 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_010201_01 | list | /api/cpca/exc | GET | ?srchJobTypeCdId&srchPlanBgnYm&srchPlanEndYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planBgnde, deptNm, excSj, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_010201_01 | /cpca/exc/modify.do | /api/cpca/exc/{deptId} | GET | path: deptId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010201_02 | cpcaExcVO | /api/cpca/exc/new | GET | - | { cpcaExcVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_010201_02 | /cpca/exc/list.do | /api/cpca/exc | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010201_02 | /cpca/exc/update.do | /api/cpca/exc/{deptId} | PUT | body: CpcaExcVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010201_03 | cpcaExcVO | /api/cpca/exc/{id} | GET | path: id | { cpcaExcVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010201_03 | /cpca/exc/search.do | /api/cpca/exc | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010201_03 | /cpca/exc/regist.do | /api/cpca/exc/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_201 | 자율점검 업무구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_201 | React Query, 세션 동안 유지 |
| COM_023 | 업무상태[7단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_023 | React Query, 세션 동안 유지 |
| CPW_042 | 보고항목[있음/없음] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_042 | React Query, 세션 동안 유지 |
| CPW_043 | 보고항목[예/아니요] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_043 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_010201_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_010201_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPS_010201_01 | CPS_010201_02 | CPS_010201_03 | 비고 |
|---|---|---|---|---|---|
| TB_COCM_FILE | 첨부파일 | R | R | R |  |
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |
| TB_CPCA_CHKIEM | 내부통제 자율점검 점검항목 | R | R | R |  |
| TB_CPCA_CHKIEM_DEPT | 내부통제 자율점검 점검항목 대상부서 | R | R | R |  |
| TB_CPCA_CHKIEM_TARGET | 내부통제 자율점검 점검항목 대상유형 | R | R | R |  |
| TB_CPCA_CHKIEM_TYPE | 내부통제 자율점검 점검항목 유형 | R | R | R |  |
| TB_CPCA_EXC | 내부통제 자율점검 수행부서 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCA_EXC_CHKIEM | 내부통제 자율점검 수행 점검항목 결과 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_EXC_DOC_MAPNG | 내부통제 자율점검 수행 관련문서 매핑 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_EXC_RPTIEM | 내부통제 자율점검 수행 보고항목 결과 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_EXC_RPTIEM_DETAIL | 내부통제 자율점검 수행 보고항목 세부항목 결과 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN | 내부통제 자율점검 계획 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCA_PLAN_CHKIEM | 내부통제 자율점검 계획 점검항목 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_CHKIEM_DEPT | 내부통제 자율점검 계획 점검항목 대상부서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_CHKIEM_TARGET | 내부통제 자율점검 계획 점검항목 대상유형 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_CHKIEM_TYPE | 내부통제 자율점검 계획 점검항목 유형 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_DEPT | 내부통제 자율점검 계획 대상부서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_RPTIEM | 내부통제 자율점검 계획 보고항목 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_RPTIEM_DEPT | 내부통제 자율점검 계획 보고항목 대상부서 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_RPTIEM_DETAIL | 내부통제 자율점검 계획 보고항목 세부항목 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_RPTIEM_TARGET | 내부통제 자율점검 계획 보고항목 대상유형 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_PLAN_TARGET | 내부통제 자율점검 계획 대상유형 | C, R, D | C, R, D | C, R, D |  |
| TB_CPCA_RESULT_REPORT | 내부통제 자율점검 결과 보고 | R | R | R |  |
| TB_CPCA_RPTIEM | 내부통제 자율점검 보고항목 | R | R | R |  |
| TB_CPCA_RPTIEM_DEPT | 내부통제 자율점검 보고항목 대상부서 | R | R | R |  |
| TB_CPCA_RPTIEM_DETAIL | 내부통제 자율점검 보고항목 세부항목 | R | R | R |  |
| TB_CPCA_RPTIEM_TARGET | 내부통제 자율점검 보고항목 대상유형 | R | R | R |  |
| TB_CPCA_TARGET_DEPT | 준법 대상부서 | R | R | R |  |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 | R | R | R |  |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_010201_01 | CpcaExcController | CpcaExcServiceImpl | CpcaExcMapper | cpca/exc/CpcaExcMapper.xml |
| CPS_010201_01 | CpcaExcController | CpcaExcServiceImpl | CpcaExcChkiemMapper | cpca/exc/CpcaExcChkiemMapper.xml |
| CPS_010201_01 | CpcaExcController | CpcaExcServiceImpl | CpcaExcRptiemMapper | cpca/exc/CpcaExcRptiemMapper.xml |
| CPS_010201_02 | CpcaExcController | CpcaExcServiceImpl | CpcaExcMapper | cpca/exc/CpcaExcMapper.xml |
| CPS_010201_02 | CpcaExcController | CpcaExcServiceImpl | CpcaExcChkiemMapper | cpca/exc/CpcaExcChkiemMapper.xml |
| CPS_010201_02 | CpcaExcController | CpcaExcServiceImpl | CpcaExcRptiemMapper | cpca/exc/CpcaExcRptiemMapper.xml |
| CPS_010201_03 | CpcaExcController | CpcaExcServiceImpl | CpcaExcMapper | cpca/exc/CpcaExcMapper.xml |
| CPS_010201_03 | CpcaExcController | CpcaExcServiceImpl | CpcaExcChkiemMapper | cpca/exc/CpcaExcChkiemMapper.xml |
| CPS_010201_03 | CpcaExcController | CpcaExcServiceImpl | CpcaExcRptiemMapper | cpca/exc/CpcaExcRptiemMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpca/exc | GET | CpcaExcController.list → CpcaExcServiceImpl → CpcaExcMapper | ?srchJobTypeCdId&srchPlanBgnYm&srchPlanEndYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [jobTypeCdNm, planYm, planBgnde, deptNm, excSj, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/exc/{deptId} | GET | CpcaExcController.modify → CpcaExcServiceImpl → CpcaExcMapper | path: deptId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/exc/new | GET | CpcaExcController.regist → CpcaExcServiceImpl → CpcaExcMapper | - | { cpcaExcVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/exc/{deptId} | PUT | CpcaExcController.update → CpcaExcServiceImpl → CpcaExcMapper | body: CpcaExcVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpca/exc/{id} | GET | CpcaExcController.view → CpcaExcServiceImpl → CpcaExcMapper | path: id | { cpcaExcVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_010201_03 | 조건부 표시: cpcaExcVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpca/exc/CpcaExcView.jsp:L60 |
| BR-002 | 전 화면 | mainList() — 메인화면 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaExcServiceImpl.java:L38 |
| BR-003 | 전 화면 | comSaveExc() — 점검항목, 보고항목 저장 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaExcServiceImpl.java:L53 |
| BR-004 | 전 화면 | comDeleteExc() — 점검항목, 보고항목 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaExcServiceImpl.java:L114 |
| BR-005 | 전 화면 | comSaveDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaExcServiceImpl.java:L123 |
| BR-006 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaExcServiceImpl.java:L142 |
| BR-007 | 전 화면 | batchInsert() — 배치월계획 생성 [코드: CPW_202_002(제출중)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L63 |
| BR-008 | 전 화면 | listDept() — 대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L106 |
| BR-009 | 전 화면 | listChkiem() — 점검항목 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L111 |
| BR-010 | 전 화면 | listRptiem() — 보고항목 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L116 |
| BR-011 | 전 화면 | trsmTargetArr() — 알림 전송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L121 |
| BR-012 | 전 화면 | updatePeriod() — 제출기간 수정 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L135 |
| BR-013 | 전 화면 | sendTrsm() — 메일발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L140 |
| BR-014 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_024_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpcaPlanServiceImpl.java:L156 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 보고제목(excSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpca/exc/CpcaExcRegist.jsp:L31 |
| 보고제목(excSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpcaExcVO) | Zod 스키마 + 서버 @Valid | validator/cpca/exc/CpcaExc.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 점검항목의 점검결과를 체크하세요. | alert() → Toast | cpca/exc/CpcaExcRegist.jsp:L264 |
| MSG-002 | 알림 | 보고항목의 점검결과를 입력하세요. | alert() → Toast | cpca/exc/CpcaExcRegist.jsp:L294 |
| MSG-003 | 알림 | 파일 첨부는 필수입니다. | alert() → Toast | cpca/exc/CpcaExcRegist.jsp:L309 |
| MSG-004 | 알림 | 보고항목의 항목결과를 입력하세요. | alert() → Toast | cpca/exc/CpcaExcRegist.jsp:L329 |
| MSG-005 | 알림 | 보고항목의 항목결과를 체크하세요. | alert() → Toast | cpca/exc/CpcaExcRegist.jsp:L348 |
| MSG-006 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpca/exc/CpcaExcRegist.jsp:L425 |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 자율점검 수행 목록 (/cpca/exc/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010201_01 |
| 자율점검 수행 검색 (/cpca/exc/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010201_02 |
| 자율점검 수행 상세조회 (/cpca/exc/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_010201_03 |
| 자율점검 수행 수정화면 (/cpca/exc/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_010201_04 |
| 자율점검 수행 수정처리 (/cpca/exc/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_010201_05 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 35곳, 태그 본문 EL 직접 출력 2곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planId, deptId, sttusCdId, chkiemIdArr, atchAtArr, atchExcpAtArr, rptiemIdArr, resultUnityCntArr, resultUnityIdArr, rptiemIdDetailArr, detailSnArr, dltyCdIdArr, resultDltyRmArr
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
| CPS_010201_01 | /cpca/exc/list.do, /cpca/exc/search.do | /cpca/exc | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010201_02 | /cpca/exc/regist.do, /cpca/exc/modify.do | /cpca/exc/new , /cpca/exc/:deptId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010201_03 | /cpca/exc/view.do | /cpca/exc/:id | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_010201_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_010201_01, CPS_010201_02, CPS_010201_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_010201_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_010201_01, CPS_010201_02, CPS_010201_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_010201_01, CPS_010201_02, CPS_010201_03 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_010201_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_010201_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_010201_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_010201_02, CPS_010201_03 |  |
| 업무 | <CpcaExcList /> | cpca/exc/CpcaExcList.jsp | CPS_010201_01 | 목록 |
| 업무 | <CpcaExcRegist /> | cpca/exc/CpcaExcRegist.jsp | CPS_010201_02 | 등록·수정 |
| 업무 | <CpcaExcView /> | cpca/exc/CpcaExcView.jsp | CPS_010201_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_010201_01, CPS_010201_02, CPS_010201_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_010201_01, CPS_010201_02, CPS_010201_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_010201_02 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-004 | CPS_010201_02 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_010201_01, CPS_010201_02, CPS_010201_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_010201_01 | REQ-FN-CPS_010201_01-001 — 검색 조건(대상업무, 점검년월, ~, 상태, 검색구분, 검색어)으로 자율점검 수행 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_01 | REQ-FN-CPS_010201_01-002 — '검색 결과 총 n 건' 목록에 대상업무, 점검년월, 제출기간, 계획명, 보고제목, 상태 컬럼을 표시해야 한다 (정렬: 대상업무, 점검년월, 제출기간, 계획명, 보고제목, 상태)  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_01 | REQ-FN-CPS_010201_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpca/exc/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_01 | REQ-FN-CPS_010201_01-004 — 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_01 | REQ-SC-CPS_010201_01-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-001 — '표 #2' 목록에 대분류, 중분류, 점검내용, 점검결과, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-002 — '표 #3' 목록에 대분류, 중분류, 점검내용, 점검결과, 파일첨부, 항목명, 항목결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-003 — 보고제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 보고제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/exc/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-005 — [임시저장] 기능을 제공해야 한다 — 수정 처리 (/cpca/exc/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-006 — [결재요청] 기능을 제공해야 한다 — 수정 처리 (/cpca/exc/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-BR-CPS_010201_02-009 — 필수 항목(보고제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-SC-CPS_010201_02-010 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-011 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_02 | REQ-FN-CPS_010201_02-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-001 — '표 #2' 목록에 대분류, 중분류, 점검내용, 점검결과, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-002 — '표 #3' 목록에 대분류, 중분류, 점검내용, 점검결과, 파일첨부, 항목명, 항목결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-003 — 보고제목, 내용, 파일첨부, 검토의견, 승인일자, 승인자 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpca/exc/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpca/exc/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpca/exc/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-SC-CPS_010201_03-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010201_03 | REQ-FN-CPS_010201_03-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
