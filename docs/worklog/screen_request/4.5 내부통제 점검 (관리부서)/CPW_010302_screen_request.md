# JSP → React 전환 요구사항 정의서 — CPW_010302 내부통제실태평가 검토

> 근거: `blueit/docs/screen_analize.pdf` 4.5 내부통제 점검(관리부서) No.40 · 메뉴 ID CPW_010302 · 진입 URL `/cprs/excmng/list.do`  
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
| 포함 범위 | CPW_010302 메뉴(내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토) 화면 JSP 9본: CprsExcMngList, CprsExcMngPopupEvlGradView, CprsExcMngPopupView, CprsExcMngView, CprsPlanList, CprsPlanPopupList, CprsPlanPopupView, CprsPlanRegist, CprsPlanView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[6단계] | 공통코드 COM_024 — 작성, 회수, 진행, 반려, 제출중, 완료 |
| RASS평가결과코드 | 공통코드 CPW_221 — 상, 중상, 중, 중하, 하 |
| 업무상태[7단계] | 공통코드 COM_023 — 작성, 회수, 진행, 반려, 승인요청, 승인반려, 완료 |
| 제출상태 | 공통코드 COM_012 — 미제출, 승인요청, 승인반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_010302_01 | 내부통제실태평가 검토 목록 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/exc/CprsExcMngList.jsp | /cprs/excmng/list.do, /cprs/excmng/search.do | CprsExcMngController.list(), CprsExcMngController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_010302_02 | 내부통제실태평가 검토 팝업 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/exc/CprsExcMngPopupEvlGradView.jsp | /cprs/excmng/popupEvlGradView.do | CprsExcMngController.popupEvlGradView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_010302_03 | 내부통제실태평가 검토 팝업 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/exc/CprsExcMngPopupView.jsp | /cprs/excmng/mngUpdate.do, /cprs/excmng/popupView.do | CprsExcMngController.mngUpdate(), CprsExcMngController.popupView() | 팝업 | N | 개선(모달) | 상 | 중 | 첨부파일; 전자결재 |
| CPW_010302_04 | 내부통제실태평가 검토 상세 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/exc/CprsExcMngView.jsp | /cprs/excmng/view.do | CprsExcMngController.view() | 상세 | N | 유지 | 상 | 상 | 엑셀 다운로드 |
| CPW_010302_05 | 내부통제실태평가 검토 목록 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/plan/CprsPlanList.jsp | /cprs/plan/list.do, /cprs/plan/search.do | CprsPlanController.list(), CprsPlanController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_010302_06 | 내부통제실태평가 검토 팝업 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/plan/CprsPlanPopupList.jsp | /cprs/plan/popup/list.do, /cprs/plan/popup/search.do | CprsPlanController.popupList(), CprsPlanController.popupList() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_010302_07 | 내부통제실태평가 검토 팝업 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/plan/CprsPlanPopupView.jsp | /cprs/plan/popup/view.do | CprsPlanController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_010302_08 | 내부통제실태평가 검토 등록/수정 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/plan/CprsPlanRegist.jsp | /cprs/plan/regist.do, /cprs/plan/modify.do | CprsPlanController.regist(), CprsPlanController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPW_010302_09 | 내부통제실태평가 검토 상세 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 | /WEB-INF/jsp/cprs/plan/CprsPlanView.jsp | /cprs/plan/view.do | CprsPlanController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |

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
| /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | 11 | <FileUpload multiple /> |
| /WEB-INF/jsp/cprs/plan/IncCprsPlanView.jsp | 업무 공통 조각 화면(IncCprsPlanView) | 4 | <IncCprsPlanView /> |
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |

## 3. 화면 상세 분석

### 3.1 [CPW_010302_01] 내부통제실태평가 검토 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_01 / 내부통제실태평가 검토 목록 |
| JSP 경로 | /WEB-INF/jsp/cprs/exc/CprsExcMngList.jsp (86 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cprs/excmng/list.do); CprsExcMngController.list → /cprs/excmng/list.do; CprsExcMngController.list → /cprs/excmng/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cprs/exc/CprsExcMngList.jsp:L8-L36 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cprs/exc/CprsExcMngList.jsp:L37-L74 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cprs/exc/CprsExcMngList.jsp:L75 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/exc/CprsExcMngList.jsp:L30 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchYm | 텍스트 | N | - | - | ${cprsExcMngVO.srchYm} | - | 검색 조건 · L11 |
| 2 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cprsExcMngVO.srchSttusCdId} | 공통코드 COM_024(업무상태[6단계]) | 검색 조건 · L16 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cprsExcMngVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cprsExcMngVO.srchWrd} | - | 검색 조건 · L27 |
| 5 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L37 · 정렬키 PLAN_YM |
| 6 | 제출기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L37 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 7 | 계획명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L37 · 정렬키 PLAN_SJ |
| 8 | 대상부서 | totalCnt | 출력(그리드) | - | - | - | ${list[].totalCnt} | - | 목록 표 #1 L37 · 정렬키 TOTAL_CNT |
| 9 | 승인요청 | requestCnt | 출력(그리드) | - | - | - | ${list[].requestCnt} | - | 목록 표 #1 L37 · 정렬키 REQUEST_CNT |
| 10 | 완료 | comptCnt | 출력(그리드) | - | - | - | ${list[].comptCnt} | - | 목록 표 #1 L37 · 정렬키 COMPT_CNT |
| 11 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L37 · 정렬키 STTUS_CD_ID |
| 12 | planId | planId | hidden | - | - | - | ${cprsExcMngVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cprs/excmng/search.do / goAction | 페이지 새로고침(목록 재조회) | cprs/exc/CprsExcMngList.jsp:L30 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cprs/excmng/view.do / fn_view | 페이지 이동(새로고침) | cprs/exc/CprsExcMngList.jsp:L37 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L62 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cprsExcMngVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_024"> | 공통코드 COM_024(업무상태[6단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_024" /> + /api/codes/COM_024 | L16 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L75 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L30 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L75 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L52 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L11 |

화면 스크립트 함수: `fn_view()` L81

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprsExcMngView (/cprs/excmng/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_01-001 | FN | 검색 조건(점검년월, 상태, 검색구분, 검색어)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010302_01-002 | FN | '검색 결과 총 n 건' 목록에 점검년월, 제출기간, 계획명, 대상부서, 승인요청, 완료, 상태 컬럼을 표시해야 한다 (정렬: 점검년월, 제출기간, 계획명, 대상부서, 승인요청, 완료, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cprs/excmng/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_01-004 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010302_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010302_01-006 | DT | 화면에서 사용하는 서버 요청 4건(/cprs/excmng/list.do, /cprs/excmng/search.do, /goPagination.do, /cprs/excmng/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010302_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_010302_02] 내부통제실태평가 검토 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_02 / 내부통제실태평가 검토 팝업 |
| JSP 경로 | /WEB-INF/jsp/cprs/exc/CprsExcMngPopupEvlGradView.jsp (98 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CprsExcMngController.popupEvlGradView → /cprs/excmng/popupEvlGradView.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(7개 컬럼) | - | cprs/exc/CprsExcMngPopupEvlGradView.jsp:L16-L87 |
| 버튼 영역 | 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/exc/CprsExcMngPopupEvlGradView.jsp:L11 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검항목 | chkiemLevelNm | 출력(그리드) | - | - | - | ${glist[].chkiemLevelNm} | - | 목록 표 #1 L16 |
| 2 | 평가기준 | resultEvlGrad | 출력(그리드) | - | - | - | ${glist[].resultEvlGrad} | - | 목록 표 #1 L16 |
| 3 | 평가등급 | resultEvlScore | 출력(그리드) | - | - | - | ${glist[].resultEvlScore} | - | 목록 표 #1 L16 |
| 4 | 평가점수 | exmntEvlGrad | 출력(그리드) | - | - | - | ${glist[].exmntEvlGrad} | - | 목록 표 #1 L16 |
| 5 | 최종등급 | exmntEvlScore | 출력(그리드) | - | - | - | ${glist[].exmntEvlScore} | - | 목록 표 #1 L16 |
| 6 | 최종점수 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L16 |
| 7 | 대상부서 | chkiemLevelNm | 출력(그리드) | - | - | - | ${glist[].chkiemLevelNm} | - | 목록 표 #1 L16 |
| 8 | planId | planId | hidden | - | - | - | ${cprsExcMngVO.planId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 엑셀다운 | click | 내부통제실태평가 현황 평가등급 엑셀다운 | form submit(POST) | /cprs/excmng/evlGradexceldown.do / goAction | 엑셀 파일 다운로드 | cprs/exc/CprsExcMngPopupEvlGradView.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '0'}"> | 조건부 표시 — r.chkiemLevel == '0' | 삼항 연산자/switch 렌더링 | L41 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '1'}"> | 조건부 표시 — r.chkiemLevel == '1' | 삼항 연산자/switch 렌더링 | L49 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '2'}"> | 조건부 표시 — r.chkiemLevel == '2' | 삼항 연산자/switch 렌더링 | L57 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '3'}"> | 조건부 표시 — r.chkiemLevel == '3' | 삼항 연산자/switch 렌더링 | L65 |
| JSTL <c:forEach> | <c:forEach items="${glist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L38 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cprsExcMngVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L11 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L94 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cprs/excmng/evlGradexceldown.do) | 호출 | planId | 파일 다운로드 | React: Blob 다운로드 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_02-001 | FN | '표 #1' 목록에 점검항목, 평가기준, 평가등급, 평가점수, 최종등급, 최종점수, 대상부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_02-002 | FN | [엑셀다운] 기능을 제공해야 한다 — 내부통제실태평가 현황 평가등급 엑셀다운 (/cprs/excmng/evlGradexceldown.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_010302_02-003 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010302_02-004 | DT | 화면에서 사용하는 서버 요청 2건(/cprs/excmng/popupEvlGradView.do, /cprs/excmng/evlGradexceldown.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010302_02-005 | SC | 버튼유형(COM_020) 권한에 따라 [엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPW_010302_03] 내부통제실태평가 검토 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_03 / 내부통제실태평가 검토 팝업 |
| JSP 경로 | /WEB-INF/jsp/cprs/exc/CprsExcMngPopupView.jsp (263 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do, /file/fileList.do, /file/fileUploadArr.do, /file/fileList.do |
| 진입 경로 | CprsExcMngController.mngUpdate → /cprs/excmng/mngUpdate.do; CprsExcMngController.popupView → /cprs/excmng/popupView.do |
| 호출 파라미터 | planId, deptId, sttusCdId, chkiemIdArr |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(8개 컬럼) | - | cprs/exc/CprsExcMngPopupView.jsp:L82-L181 |
| 입력/표시 영역 — 표 #1 | 보고제목, 내용, 파일첨부, 검토의견, 검토의견, 승인일자, 승인자 | 항목 7개 | cprs/exc/CprsExcMngPopupView.jsp:L18-L60 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cprs/exc/CprsExcMngPopupView.jsp:L12 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprs/exc/CprsExcMngPopupView.jsp:L36 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprs/exc/CprsExcMngPopupView.jsp:L127 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cprs/exc/CprsExcMngPopupView.jsp:L146 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprs/exc/CprsExcMngPopupView.jsp:L161 |
| 버튼 영역 | 반려, 승인 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/exc/CprsExcMngPopupView.jsp:L65-L66 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검항목 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L82 |
| 2 | 평가기준 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L82 |
| 3 | 평가결과 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L82 |
| 4 | 평가내용 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L82 |
| 5 | 평가근거문서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L82 |
| 6 | 검토결과 | resultEvlCdNm | 출력(그리드) | - | - | - | ${clist[].resultEvlCdNm} | - | 목록 표 #2 L82 |
| 7 | 검토내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L82 |
| 8 | 검토근거문서 | resultUnityId | 출력(그리드) | - | - | - | ${clist[].resultUnityId} | - | 목록 표 #2 L82 |
| 9 | 보고제목 | excSj | 표시(조회) | - | - | 최대 500 byte | ${cprsExcVO.excSj} | - | 출력 · 표 #1 L18 |
| 10 | 내용 | excCn | 장문(textarea) | - | - | - | ${cprsExcVO.excCn} | - | 출력 · 표 #1 L18 |
| 11 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L18 |
| 12 | 검토의견 | confmOpn | 장문(textarea) | N | - | - | ${cprsExcVO.confmOpn} | - | 입력 · 표 #1 L18 |
| 13 | 검토의견 | confmOpn | 장문(textarea) | - | - | - | ${cprsExcVO.confmOpn} | - | 출력 · 표 #1 L18 |
| 14 | 승인일자 | confmDt | 표시(조회) | - | - | date | ${cprsExcVO.confmDt} | - | 출력 · 표 #1 L18 |
| 15 | 승인자 | confmUserNm | 표시(조회) | - | - | - | ${cprsExcVO.confmUserNm} | - | 출력 · 표 #1 L18 |
| 16 | planId | planId | hidden | - | - | - | ${cprsExcVO.planId} | - | 화면 간 전달 값 · L7 |
| 17 | deptId | deptId | hidden | - | - | - | ${cprsExcVO.deptId} | - | 화면 간 전달 값 · L8 |
| 18 | sttusCdId | sttusCdId | hidden | - | - | - | ${cprsExcVO.sttusCdId} | - | 화면 간 전달 값 · L9 |
| 19 | chkiemIdArr | chkiemIdArr | hidden | - | - | - | ${cprsExcVO.chkiemIdArr} | - | 화면 간 전달 값 · L138 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 반려 | click | 내부통제실태평가 현황 승인처리 | form submit(POST) | /cprs/excmng/mngUpdate.do / fn_save | 페이지 이동(새로고침) | cprs/exc/CprsExcMngPopupView.jsp:L65, cprs/exc/CprsExcMngPopupView.jsp:L193 |
| 2 | 승인 | click | 내부통제실태평가 현황 승인처리 | form submit(POST) | /cprs/excmng/mngUpdate.do / fn_save | 페이지 이동(새로고침) | cprs/exc/CprsExcMngPopupView.jsp:L66, cprs/exc/CprsExcMngPopupView.jsp:L193 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.srchPage == 'M' && cprsExcVO.sttusCdId == 'COM_023_005'}"> | 업무 상태(코드)에 따른 표시 분기 — ivo.srchPage == 'M' && cprsExcVO.sttusCdId == 'COM_023_005'(승인요청) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${!empty cprsExcVO.confmUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cprsExcVO.confmUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L48 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '1'}"> | 조건부 표시 — r.chkiemLevel == '1' | 삼항 연산자/switch 렌더링 | L109 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '2'}"> | 조건부 표시 — r.chkiemLevel == '2' | 삼항 연산자/switch 렌더링 | L112 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '3'}"> | 조건부 표시 — r.chkiemLevel == '3' | 삼항 연산자/switch 렌더링 | L115 |
| JSTL <c:choose>/<c:when> | <c:when test="${cprsExcVO.sttusCdId == 'COM_023_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cprsExcVO.sttusCdId == 'COM_023_005'(승인요청) | 삼항 연산자/switch 렌더링 | L136 |
| JSTL <c:choose>/<c:when> | <c:when test="${cprsExcVO.sttusCdId == 'COM_023_006' \|\| cprsExcVO.sttusCdId == 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — cprsExcVO.sttusCdId == 'COM_023_006'(승인반려) \|\| cprsExcVO.sttusCdId == 'COM_023_007'(완료) | 삼항 연산자/switch 렌더링 | L154 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L106 |
| <spring:message> | 다국어 메시지 키 24건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L26 |
| <form:form> | <form:form commandName="cprsExcVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (planId, deptId, sttusCdId, chkiemIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="exmntEvlCdIdArr" queryKey="selectCodeList" paramVal="CPW_221"> | 공통코드 CPW_221(RASS평가결과코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_221" /> + /api/codes/CPW_221 | L139 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L12 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L36 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L127 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L146 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L161 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L248 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L146 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L219 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L199 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L254 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L251 |
| 탭 전환 | 인라인 <script> 함수 | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L74 |

화면 스크립트 함수: `fn_save()` L193

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |
| FileUploadArr (/file/fileUploadArr.do) | 포함 | pfileUnityId, pfileVriablNm, expHelpViewAt | 서버 include(c:import) | React: <FileUpload multiple /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_subSearch | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_03-001 | FN | '표 #2' 목록에 점검항목, 평가기준, 평가결과, 평가내용, 평가근거문서, 검토결과, 검토내용, 검토근거문서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010302_03-002 | FN | 보고제목, 내용, 파일첨부, 검토의견, 검토의견, 승인일자, 승인자 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_03-003 | FN | [반려] 기능을 제공해야 한다 — 내부통제실태평가 현황 승인처리 (/cprs/excmng/mngUpdate.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_03-004 | FN | [승인] 기능을 제공해야 한다 — 내부통제실태평가 현황 승인처리 (/cprs/excmng/mngUpdate.do). | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010302_03-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_010302_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010302_03-007 | DT | 화면에서 사용하는 서버 요청 5건(/cprs/excmng/mngUpdate.do, /cprs/excmng/popupView.do, /sanctn/incSanctn.do, /file/fileList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010302_03-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_010302_03-009 | SC | 버튼유형(COM_020) 권한에 따라 [반려, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010302_03-010 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPW_010302_03-011 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPW_010302_04] 내부통제실태평가 검토 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_04 / 내부통제실태평가 검토 상세 |
| JSP 경로 | /WEB-INF/jsp/cprs/exc/CprsExcMngView.jsp (261 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cprs/plan/IncCprsPlanView.jsp, /goPagination.do |
| 진입 경로 | CprsExcMngController.view → /cprs/excmng/view.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 제출여부, 검색, 검색, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cprs/exc/CprsExcMngView.jsp:L20-L56 |
| 목록 영역 — 표 #1 | 그리드(6개 컬럼), 체크박스, 페이징 | 행 클릭: fn_subView('${r.planId}', '${r.deptId}', '${r.sttusCdId}'); | cprs/exc/CprsExcMngView.jsp:L57-L100 |
| 입력/표시 영역 — 표 #2 | 제출기간 | 항목 1개 | cprs/exc/CprsExcMngView.jsp:L108-L121 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cprs/exc/CprsExcMngView.jsp:L101 |
| 버튼 영역 | 목록, 검색, 엑셀다운, 평가등급산정, 평가등급조회, 알림, 기간연장, 보고완료 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/exc/CprsExcMngView.jsp:L15-L68 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 제출여부 | submitSttusCdId | 선택(콤보) | N | 전체 | - | ${cprsExcMngVO.submitSttusCdId} | 공통코드 COM_012(제출상태) | 검색 조건 · L23 |
| 2 | 검색 | subSrchTy | 선택(콤보) | N | 부서명 | - | ${cprsExcMngVO.subSrchTy} | 고정 옵션 | 검색 조건 · L27 |
| 3 | 검색 | subSrchWrd | 텍스트 | N | - | - | ${cprsExcMngVO.subSrchWrd} | - | 검색 조건 · L33 |
| 4 | 알림 | deptId | 출력(그리드) | - | - | - | ${slist[].deptId} | - | 목록 표 #1 L57 |
| 5 | 부서명 | deptNm | 출력(그리드) | - | - | - | ${slist[].deptNm} | - | 목록 표 #1 L57 |
| 6 | 보고제목 | excSj | 출력(그리드) | - | - | - | ${slist[].excSj} | - | 목록 표 #1 L57 |
| 7 | 제출여부 | submitSttusCdNm | 출력(그리드) | - | - | - | ${slist[].submitSttusCdNm} | - | 목록 표 #1 L57 |
| 8 | 제출자 | submitSttusCdId | 출력(그리드) | - | - | - | ${slist[].submitSttusCdId} | - | 목록 표 #1 L57 |
| 9 | 제출일자 | submitSttusCdId | 출력(그리드) | - | - | - | ${slist[].submitSttusCdId} | - | 목록 표 #1 L57 |
| 10 | 제출기간 | planBgnde | 표시(조회) | - | - | date | ${pvo.planBgnde} | - | 출력 · 표 #2 L108 |
| 11 | 제출기간 | planEndde | 표시(조회) | - | - | date | ${pvo.planEndde} | - | 출력 · 표 #2 L108 |
| 12 | planId | planId | hidden | - | - | - | ${cprsExcMngVO.planId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cprs/excmng/search.do / goSrchList | 화면 내 처리 | cprs/exc/CprsExcMngView.jsp:L15 |
| 2 | 검색 | click | 상세 조회 | form submit(POST) | /cprs/excmng/view.do / fn_subSearch | 페이지 이동(새로고침) | cprs/exc/CprsExcMngView.jsp:L36, cprs/exc/CprsExcMngView.jsp:L134 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cprs/excmng/exceldown.do / goAction | 엑셀 파일 다운로드 | cprs/exc/CprsExcMngView.jsp:L47 |
| 4 | 평가등급산정 | click | 내부통제실태평가 현황 평가등급 산정 | Ajax POST(동기, JSON) | /cprs/excmng/ajaxEvlGradCalc.do / fn_evlGradCalc | 응답(JSON) 처리 후 화면 갱신 | cprs/exc/CprsExcMngView.jsp:L48, cprs/exc/CprsExcMngView.jsp:L218 |
| 5 | 평가등급조회 | click | 내부통제실태평가 현황 평가등급 조회 | 스크립트 처리(URL 참조) | /cprs/excmng/popupEvlGradView.do / fn_evlGradView | 화면 내 처리 | cprs/exc/CprsExcMngView.jsp:L49, cprs/exc/CprsExcMngView.jsp:L235 |
| 6 | 알림 | click | 내부통제실태평가 현황 알림 | Ajax POST(동기, JSON) | /cprs/excmng/ajaxTrsmSend.do / fn_trsmSend | 응답(JSON) 처리 후 화면 갱신 | cprs/exc/CprsExcMngView.jsp:L51, cprs/exc/CprsExcMngView.jsp:L242 |
| 7 | 기간연장 | click | 내부통제실태평가 계획 ajax 기간 수정, 상세 조회 | Ajax POST(동기, JSON) | /cprs/plan/ajaxUpdatePeriod.do, /cprs/excmng/view.do / fn_submitExtnSave | 응답(JSON) 처리 후 화면 갱신 | cprs/exc/CprsExcMngView.jsp:L52, cprs/exc/CprsExcMngView.jsp:L162 |
| 8 | 보고완료 | click | 비동기 상태 변경, 상세 조회 | Ajax POST(동기, JSON) | /cprs/plan/ajaxUpdateSttus.do, /cprs/excmng/view.do / fn_reportCompt | 응답(JSON) 처리 후 화면 갱신 | cprs/exc/CprsExcMngView.jsp:L53, cprs/exc/CprsExcMngView.jsp:L188 |
| 9 | 알림 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cprs/exc/CprsExcMngView.jsp:L68 |
| 10 | 목록 행(표 #1) | click | 행 선택 → 내부통제실태평가 현황 팝업상세조회 | 스크립트 처리(URL 참조) | /cprs/excmng/popupView.do / fn_subView | 화면 내 처리 | cprs/exc/CprsExcMngView.jsp:L57 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${pvo.sttusCdId == 'COM_024_005'}"> | 업무 상태(코드)에 따른 표시 분기 — pvo.sttusCdId == 'COM_024_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${eventFlag}"> | 조건부 표시 — eventFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:if> | <c:if test="${r.submitSttusCdId != 'COM_012_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.submitSttusCdId != 'COM_012_001'(미제출) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L95 |
| JSTL <c:set> | <c:set var="eventFlag" value="${false}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="eventFlag" value="${true}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:choose>/<c:when> | <c:when test="${!eventFlag \|\| r.sttusCdId == 'COM_023_005' \|\| r.sttusCdId == 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — !eventFlag \|\| r.sttusCdId == 'COM_023_005'(승인요청) \|\| r.sttusCdId == 'COM_023_007'(완료) | 삼항 연산자/switch 렌더링 | L82 |
| JSTL <c:forEach> | <c:forEach items="${slist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| <spring:message> | 다국어 메시지 키 33건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cprsExcMngVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="submitSttusCdId" queryKey="selectCodeList" paramVal="COM_012"> | 공통코드 COM_012(제출상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_012" /> + /api/codes/COM_012 | L23 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L101 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cprs/plan/IncCprsPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCprsPlanView)) | <IncCprsPlanView /> | L12 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L47 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L181 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L101 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L166 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L210 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L116 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L125 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L68 |

화면 스크립트 함수: `fn_subSearch()` L134, `fn_submitExtn()` L139, `fn_submitExtnSave()` L162, `fn_reportCompt()` L188, `fn_subView()` L205, `fn_evlGradCalc()` L218, `fn_evlGradView()` L235, `fn_trsmSend()` L242

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprsExcMngList (/cprs/excmng/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cprs/excmng/exceldown.do) | 호출 | planId | 파일 다운로드 | React: Blob 다운로드 |
| 내부통제실태평가 현황 평가등급 산정 (/cprs/excmng/ajaxEvlGradCalc.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CprsExcMngPopupEvlGradView (/cprs/excmng/popupEvlGradView.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| 내부통제실태평가 현황 알림 (/cprs/excmng/ajaxTrsmSend.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 내부통제실태평가 계획 ajax 기간 수정 (/cprs/plan/ajaxUpdatePeriod.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 상태 변경 (/cprs/plan/ajaxUpdateSttus.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CprsExcMngPopupView (/cprs/excmng/popupView.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_04-001 | FN | 검색 조건(제출여부, 검색, 검색)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010302_04-002 | FN | '표 #1' 목록에 알림, 부서명, 보고제목, 제출여부, 제출자, 제출일자 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_04-003 | FN | 제출기간 항목을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010302_04-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cprs/excmng/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_04-005 | FN | [검색] 기능을 제공해야 한다 — 상세 조회 (/cprs/excmng/view.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010302_04-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprs/excmng/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010302_04-007 | FN | [평가등급산정] 기능을 제공해야 한다 — 내부통제실태평가 현황 평가등급 산정 (/cprs/excmng/ajaxEvlGradCalc.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010302_04-008 | FN | [평가등급조회] 기능을 제공해야 한다 — 내부통제실태평가 현황 평가등급 조회 (/cprs/excmng/popupEvlGradView.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_010302_04-009 | FN | [알림] 기능을 제공해야 한다 — 내부통제실태평가 현황 알림 (/cprs/excmng/ajaxTrsmSend.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_010302_04-010 | FN | [기간연장] 기능을 제공해야 한다 — 내부통제실태평가 계획 ajax 기간 수정, 상세 조회 (/cprs/plan/ajaxUpdatePeriod.do, /cprs/excmng/view.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPW_010302_04-011 | FN | [보고완료] 기능을 제공해야 한다 — 비동기 상태 변경, 상세 조회 (/cprs/plan/ajaxUpdateSttus.do, /cprs/excmng/view.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPW_010302_04-012 | FN | [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-9 |
| REQ-FN-CPW_010302_04-013 | FN | 목록 행 선택 시 '내부통제실태평가 현황 팝업상세조회' 기능을 수행해야 한다. | 유지 | 상 | ④-10 |
| REQ-UI-CPW_010302_04-014 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_010302_04-015 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010302_04-016 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010302_04-017 | DT | 화면에서 사용하는 서버 요청 10건(/cprs/excmng/view.do, /cprs/excmng/search.do, /cprs/excmng/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010302_04-018 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_010302_04-019 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 검색, 엑셀다운, 평가등급산정, 평가등급조회, 알림, 기간연장, 보고완료] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010302_04-020 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.5 [CPW_010302_05] 내부통제실태평가 검토 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_05 / 내부통제실태평가 검토 목록 |
| JSP 경로 | /WEB-INF/jsp/cprs/plan/CprsPlanList.jsp (94 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CprsPlanController.list → /cprs/plan/list.do; CprsPlanController.list → /cprs/plan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cprs/plan/CprsPlanList.jsp:L8-L36 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cprs/plan/CprsPlanList.jsp:L44-L82 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cprs/plan/CprsPlanList.jsp:L83 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/plan/CprsPlanList.jsp:L31-L39 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchPlanYm | 텍스트 | N | - | - | ${cprsPlanVO.srchPlanYm} | - | 검색 조건 · L11 |
| 2 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cprsPlanVO.srchSttusCdId} | 공통코드 COM_024(업무상태[6단계]) | 검색 조건 · L16 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cprsPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cprsPlanVO.srchWrd} | - | 검색 조건 · L27 |
| 5 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L44 · 정렬키 PLAN_YM |
| 6 | 제출기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L44 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 7 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L44 · 정렬키 PLAN_SJ |
| 8 | 대상부서 | deptCnt | 출력(그리드) | - | - | - | ${list[].deptCnt} | - | 목록 표 #1 L44 · 정렬키 DEPT_CNT |
| 9 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L44 · 정렬키 STTUS_CD_ID |
| 10 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L44 · 정렬키 UPD_USER_NM |
| 11 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L44 · 정렬키 UPD_DT |
| 12 | planId | planId | hidden | - | - | - | ${cprsPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cprs/plan/search.do / goAction | 페이지 새로고침(목록 재조회) | cprs/plan/CprsPlanList.jsp:L31 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cprs/plan/regist.do / goAction | 페이지 이동(새로고침) | cprs/plan/CprsPlanList.jsp:L39 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cprs/plan/view.do / fn_view | 페이지 이동(새로고침) | cprs/plan/CprsPlanList.jsp:L44 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L70 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cprsPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_024"> | 공통코드 COM_024(업무상태[6단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_024" /> + /api/codes/COM_024 | L16 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L83 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L31 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L83 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L60 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L11 |

화면 스크립트 함수: `fn_view()` L89

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprsPlanRegist (/cprs/plan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CprsPlanView (/cprs/plan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_05-001 | FN | 검색 조건(점검년월, 상태, 검색구분, 검색어)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010302_05-002 | FN | '검색 결과 총 n 건' 목록에 점검년월, 제출기간, 제목, 대상부서, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 점검년월, 제출기간, 제목, 대상부서, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_05-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cprs/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_05-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprs/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010302_05-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010302_05-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010302_05-007 | DT | 화면에서 사용하는 서버 요청 5건(/cprs/plan/list.do, /cprs/plan/search.do, /cprs/plan/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010302_05-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.6 [CPW_010302_06] 내부통제실태평가 검토 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_06 / 내부통제실태평가 검토 팝업 |
| JSP 경로 | /WEB-INF/jsp/cprs/plan/CprsPlanPopupList.jsp (81 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CprsPlanController.popupList → /cprs/plan/popup/list.do; CprsPlanController.popupList → /cprs/plan/popup/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cprs/plan/CprsPlanPopupList.jsp:L8-L30 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}', '<c:out value=; | cprs/plan/CprsPlanPopupList.jsp:L31-L65 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cprs/plan/CprsPlanPopupList.jsp:L66 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/plan/CprsPlanPopupList.jsp:L24 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchPlanYm | 텍스트 | N | - | - | ${cprsPlanVO.srchPlanYm} | - | 검색 조건 · L11 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cprsPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L16 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cprsPlanVO.srchWrd} | - | 검색 조건 · L21 |
| 4 | 점검년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L31 |
| 5 | 제출기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L31 |
| 6 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L31 |
| 7 | 대상부서 | deptCnt | 출력(그리드) | - | - | - | ${list[].deptCnt} | - | 목록 표 #1 L31 |
| 8 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L31 |
| 9 | 결과보고여부 | reportAt | 출력(그리드) | - | - | - | ${list[].reportAt} | - | 목록 표 #1 L31 |
| 10 | planId | planId | hidden | - | - | - | ${cprsPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cprs/plan/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cprs/plan/CprsPlanPopupList.jsp:L24 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('${r.planId}', '<c:out value=; | 화면 내 처리 | cprs/plan/CprsPlanPopupList.jsp:L31 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L54 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cprsPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L66 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L24 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L66 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L74 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L11 |

화면 스크립트 함수: `fn_view()` L72

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setPlanInfo | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_06-001 | FN | 검색 조건(점검년월, 검색구분, 검색어)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010302_06-002 | FN | '검색 결과 총 n 건' 목록에 점검년월, 제출기간, 제목, 대상부서, 등록자, 결과보고여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_06-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cprs/plan/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_06-004 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010302_06-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010302_06-006 | DT | 화면에서 사용하는 서버 요청 3건(/cprs/plan/popup/list.do, /cprs/plan/popup/search.do, /goPagination.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010302_06-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.7 [CPW_010302_07] 내부통제실태평가 검토 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_07 / 내부통제실태평가 검토 팝업 |
| JSP 경로 | /WEB-INF/jsp/cprs/plan/CprsPlanPopupView.jsp (12 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cprs/plan/IncCprsPlanView.jsp |
| 진입 경로 | CprsPlanController.popupView → /cprs/plan/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

_해당 없음_

**③ 입력 항목 / 출력 항목**

_해당 없음_

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <form:form> | <form:form commandName="cprsPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cprs/plan/IncCprsPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCprsPlanView)) | <IncCprsPlanView /> | L8 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-UI-CPW_010302_07-001 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010302_07-002 | DT | 화면에서 사용하는 서버 요청 1건(/cprs/plan/popup/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.8 [CPW_010302_08] 내부통제실태평가 검토 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_08 / 내부통제실태평가 검토 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cprs/plan/CprsPlanRegist.jsp (167 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CprsPlanController.regist → /cprs/plan/regist.do; CprsPlanController.modify → /cprs/plan/modify.do |
| 호출 파라미터 | planId, sttusCdId |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cprs/plan/CprsPlanRegist.jsp:L79-L115 |
| 입력/표시 영역 — 표 #1 | 점검년월, 제출기간, 제목, 내용, 파일첨부 | 항목 5개 · 필수 3개 | cprs/plan/CprsPlanRegist.jsp:L22-L61 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cprs/plan/CprsPlanRegist.jsp:L14 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cprs/plan/CprsPlanRegist.jsp:L55 |
| 버튼 영역 | 목록, 임시저장, 결재요청, 삭제, 접기/펼치기 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/plan/CprsPlanRegist.jsp:L65-L75 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검항목 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L79 |
| 2 | 평가기준 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L79 |
| 3 | 대상부서 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L79 |
| 4 | 점검년월 | planYm | 텍스트 | Y | - | - | ${cprsPlanVO.planYm} | - | 입력 · 표 #1 L22 |
| 5 | 제출기간 | planBgnde | 날짜 | Y | - | date | ${cprsPlanVO.planBgnde} | - | 입력 · 표 #1 L22 |
| 6 | 제출기간 | planEndde | 날짜 | Y | - | date | ${cprsPlanVO.planEndde} | - | 입력 · 표 #1 L22 |
| 7 | 제목 | planSj | 텍스트 | Y | - | 최대 500 byte | ${cprsPlanVO.planSj} | - | 입력 · 표 #1 L22 |
| 8 | 내용 | planCn | 장문(textarea) | N | - | 최대 4000 byte | ${cprsPlanVO.planCn} | - | 입력 · 표 #1 L22 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L22 |
| 10 | planId | planId | hidden | - | - | - | ${cprsPlanVO.planId} | - | 화면 간 전달 값 · L10 |
| 11 | sttusCdId | sttusCdId | hidden | - | - | - | ${cprsPlanVO.sttusCdId} | - | 화면 간 전달 값 · L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cprs/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cprs/plan/CprsPlanRegist.jsp:L65 |
| 2 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cprs/plan/insert.do, /cprs/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cprs/plan/CprsPlanRegist.jsp:L66, cprs/plan/CprsPlanRegist.jsp:L128 |
| 3 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cprs/plan/insert.do, /cprs/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cprs/plan/CprsPlanRegist.jsp:L67, cprs/plan/CprsPlanRegist.jsp:L128 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cprs/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cprs/plan/CprsPlanRegist.jsp:L68 |
| 5 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cprs/plan/CprsPlanRegist.jsp:L75 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cprsPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty cprsPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L34 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L68 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L108 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L33 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ cprsPlanVO.planYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L34 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '1'}"> | 조건부 표시 — r.chkiemLevel == '1' | 삼항 연산자/switch 렌더링 | L96 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '2'}"> | 조건부 표시 — r.chkiemLevel == '2' | 삼항 연산자/switch 렌더링 | L99 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '3'}"> | 조건부 표시 — r.chkiemLevel == '3' | 삼항 연산자/switch 렌더링 | L102 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L93 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L31 |
| <form:form> | <form:form commandName="cprsPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 2건 (planId, sttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L14 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L55 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cprsPlanVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cprsPlanVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L65 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L55 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L133 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L68 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L35 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L122 |

화면 스크립트 함수: `fn_save()` L128

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprsPlanList (/cprs/plan/list.do) | 이동 | planId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cprs/plan/insert.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cprs/plan/update.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cprs/plan/delete.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_08-001 | FN | '표 #2' 목록에 점검항목, 평가기준, 대상부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010302_08-002 | FN | 점검년월, 제출기간, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 점검년월, 제출기간, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_08-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cprs/plan/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_08-004 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cprs/plan/insert.do, /cprs/plan/update.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010302_08-005 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cprs/plan/insert.do, /cprs/plan/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010302_08-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprs/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010302_08-007 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-5 |
| REQ-UI-CPW_010302_08-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010302_08-009 | DT | 화면에서 사용하는 서버 요청 8건(/cprs/plan/regist.do, /cprs/plan/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010302_08-010 | BR | 필수 항목(점검년월, 제출기간, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010302_08-011 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청, 삭제, 접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010302_08-012 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPW_010302_08-013 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.9 [CPW_010302_09] 내부통제실태평가 검토 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010302_09 / 내부통제실태평가 검토 상세 |
| JSP 경로 | /WEB-INF/jsp/cprs/plan/CprsPlanView.jsp (104 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CprsPlanController.view → /cprs/plan/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 내부통제실태평가 검토 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(3개 컬럼) | - | cprs/plan/CprsPlanView.jsp:L62-L98 |
| 입력/표시 영역 — 표 #1 | 점검년월, 제출기간, 제목, 내용, 파일첨부 | 항목 5개 | cprs/plan/CprsPlanView.jsp:L13-L42 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cprs/plan/CprsPlanView.jsp:L7 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cprs/plan/CprsPlanView.jsp:L37 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제, 접기/펼치기 | 권한(버튼유형)·상태 조건에 따라 노출 | cprs/plan/CprsPlanView.jsp:L46-L58 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검항목 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L62 |
| 2 | 평가기준 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L62 |
| 3 | 대상부서 | chkiemLevelNm | 출력(그리드) | - | - | - | ${clist[].chkiemLevelNm} | - | 목록 표 #2 L62 |
| 4 | 점검년월 | planYm | 표시(조회) | - | - | - | ${cprsPlanVO.planYm} | - | 출력 · 표 #1 L13 |
| 5 | 제출기간 | planBgnde | 표시(조회) | - | - | date | ${cprsPlanVO.planBgnde} | - | 출력 · 표 #1 L13 |
| 6 | 제출기간 | planEndde | 표시(조회) | - | - | date | ${cprsPlanVO.planEndde} | - | 출력 · 표 #1 L13 |
| 7 | 제목 | planSj | 표시(조회) | - | - | 최대 500 byte | ${cprsPlanVO.planSj} | - | 출력 · 표 #1 L13 |
| 8 | 내용 | planCn | 장문(textarea) | - | - | 최대 4000 byte | ${cprsPlanVO.planCn} | - | 출력 · 표 #1 L13 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L13 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cprs/plan/search.do / goSrchList | 화면 내 처리 | cprs/plan/CprsPlanView.jsp:L46 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cprs/plan/regist.do / goAction | 페이지 이동(새로고침) | cprs/plan/CprsPlanView.jsp:L47 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cprs/plan/modify.do / goAction | 페이지 이동(새로고침) | cprs/plan/CprsPlanView.jsp:L49 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cprs/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cprs/plan/CprsPlanView.jsp:L50 |
| 5 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cprs/plan/CprsPlanView.jsp:L58 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cprsPlanVO.calBtn}"> | 조건부 표시 — cprsPlanVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L48 |
| JSTL <c:if> | <c:if test="${r.deptCnt - 1 > 0}"> | 조건부 표시 — r.deptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L91 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '1'}"> | 조건부 표시 — r.chkiemLevel == '1' | 삼항 연산자/switch 렌더링 | L79 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '2'}"> | 조건부 표시 — r.chkiemLevel == '2' | 삼항 연산자/switch 렌더링 | L82 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.chkiemLevel == '3'}"> | 조건부 표시 — r.chkiemLevel == '3' | 삼항 연산자/switch 렌더링 | L85 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L76 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cprsPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L7 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L37 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L47 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L50 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CprsPlanList (/cprs/plan/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CprsPlanRegist (/cprs/plan/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CprsPlanRegist (/cprs/plan/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cprs/plan/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010302_09-001 | FN | '표 #2' 목록에 점검항목, 평가기준, 대상부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_010302_09-002 | FN | 점검년월, 제출기간, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010302_09-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cprs/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010302_09-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprs/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010302_09-005 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cprs/plan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010302_09-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprs/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010302_09-007 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-5 |
| REQ-UI-CPW_010302_09-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010302_09-009 | DT | 화면에서 사용하는 서버 요청 7건(/cprs/plan/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cprs/plan/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010302_09-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제, 접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010302_09-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPW_010302_09-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_010302_01 | /cprs/excmng/list.do | POST | 화면 진입(GET/POST) | srchYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsExcMngList | CprsExcMngController.list (GenericController) | 목록 조회 |
| 2 | CPW_010302_01 | /cprs/excmng/search.do | POST | 화면 진입(GET/POST) | srchYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsExcMngList | CprsExcMngController.list (GenericController) | 목록 조회 |
| 3 | CPW_010302_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CPW_010302_01 | /cprs/excmng/view.do | POST | form submit(POST) | srchYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsExcMngView | CprsExcMngController.view | 상세 조회 |
| 5 | CPW_010302_02 | /cprs/excmng/popupEvlGradView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CprsExcMngPopupEvlGradView | CprsExcMngController.popupEvlGradView | 내부통제실태평가 현황 평가등급 조회 |
| 6 | CPW_010302_02 | /cprs/excmng/evlGradexceldown.do | POST | form submit(POST) | 검색 조건 form | 파일(xlsx) | CprsExcMngController.evlGradExceldown | 내부통제실태평가 현황 평가등급 엑셀다운 |
| 7 | CPW_010302_03 | /cprs/excmng/mngUpdate.do | POST | 화면 진입(GET/POST) | excSj, excCn, unityId, confmOpn, confmOpn, confmDt, confmUserNm | ModelAndView → CprsExcMngPopupView | CprsExcMngController.mngUpdate | 내부통제실태평가 현황 승인처리 |
| 8 | CPW_010302_03 | /cprs/excmng/popupView.do | POST | 화면 진입(GET/POST) | excSj, excCn, unityId, confmOpn, confmOpn, confmDt, confmUserNm | ModelAndView → CprsExcMngPopupView | CprsExcMngController.popupView | 내부통제실태평가 현황 팝업상세조회 |
| 9 | CPW_010302_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 10 | CPW_010302_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 11 | CPW_010302_03 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUploadArr | 처리(fileUploadArr) |
| 12 | CPW_010302_04 | /cprs/excmng/view.do | POST | 화면 진입(GET/POST) | submitSttusCdId, subSrchTy, subSrchWrd | ModelAndView → CprsExcMngView | CprsExcMngController.view | 상세 조회 |
| 13 | CPW_010302_04 | /cprs/excmng/search.do | POST | 스크립트 처리 | - | ModelAndView → CprsExcMngList | CprsExcMngController.list (GenericController) | 목록 조회 |
| 14 | CPW_010302_04 | /cprs/excmng/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CprsExcMngController.exceldown | 엑셀 다운로드 |
| 15 | CPW_010302_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 16 | CPW_010302_04 | /cprs/plan/ajaxUpdatePeriod.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprsPlanController.ajaxUpdatePeriod | 내부통제실태평가 계획 ajax 기간 수정 |
| 17 | CPW_010302_04 | /cprs/plan/ajaxUpdateSttus.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprsPlanController.ajaxUpdateSttus (GenericController) | 비동기 상태 변경 |
| 18 | CPW_010302_04 | /cprs/excmng/popupView.do | POST | 스크립트 처리(URL 참조) | submitSttusCdId, subSrchTy, subSrchWrd | ModelAndView → CprsExcMngPopupView | CprsExcMngController.popupView | 내부통제실태평가 현황 팝업상세조회 |
| 19 | CPW_010302_04 | /cprs/excmng/ajaxEvlGradCalc.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprsExcMngController.ajaxEvlGradCalc | 내부통제실태평가 현황 평가등급 산정 |
| 20 | CPW_010302_04 | /cprs/excmng/popupEvlGradView.do | POST | 스크립트 처리(URL 참조) | submitSttusCdId, subSrchTy, subSrchWrd | ModelAndView → CprsExcMngPopupEvlGradView | CprsExcMngController.popupEvlGradView | 내부통제실태평가 현황 평가등급 조회 |
| 21 | CPW_010302_04 | /cprs/excmng/ajaxTrsmSend.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CprsExcMngController.ajaxTrsmSend | 내부통제실태평가 현황 알림 |
| 22 | CPW_010302_05 | /cprs/plan/list.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsPlanList | CprsPlanController.list (GenericController) | 목록 조회 |
| 23 | CPW_010302_05 | /cprs/plan/search.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsPlanList | CprsPlanController.list (GenericController) | 목록 조회 |
| 24 | CPW_010302_05 | /cprs/plan/regist.do | POST | form submit(POST) | srchPlanYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsPlanRegist | CprsPlanController.regist | 등록 화면 |
| 25 | CPW_010302_05 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 26 | CPW_010302_05 | /cprs/plan/view.do | POST | form submit(POST) | srchPlanYm, srchSttusCdId, srchTy, srchWrd | ModelAndView → CprsPlanView | CprsPlanController.view (GenericController) | 상세 조회 |
| 27 | CPW_010302_06 | /cprs/plan/popup/list.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchTy, srchWrd | ModelAndView → CprsPlanPopupList | CprsPlanController.popupList | 팝업 목록 조회 |
| 28 | CPW_010302_06 | /cprs/plan/popup/search.do | POST | 화면 진입(GET/POST) | srchPlanYm, srchTy, srchWrd | ModelAndView → CprsPlanPopupList | CprsPlanController.popupList | 팝업 목록 조회 |
| 29 | CPW_010302_06 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 30 | CPW_010302_07 | /cprs/plan/popup/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CprsPlanPopupView | CprsPlanController.popupView | 팝업 상세 조회 |
| 31 | CPW_010302_08 | /cprs/plan/regist.do | POST | 화면 진입(GET/POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | ModelAndView → CprsPlanRegist | CprsPlanController.regist | 등록 화면 |
| 32 | CPW_010302_08 | /cprs/plan/modify.do | POST | 화면 진입(GET/POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | ModelAndView → CprsPlanRegist | CprsPlanController.modify | 수정 화면 |
| 33 | CPW_010302_08 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 34 | CPW_010302_08 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 35 | CPW_010302_08 | /cprs/plan/list.do | POST | form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | ModelAndView → CprsPlanList | CprsPlanController.list (GenericController) | 목록 조회 |
| 36 | CPW_010302_08 | /cprs/plan/delete.do | POST | confirm 후 form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | 리다이렉트(PRG) | CprsPlanController.delete (GenericController) | 삭제 처리 |
| 37 | CPW_010302_08 | /cprs/plan/insert.do | POST | form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | 리다이렉트(PRG) | CprsPlanController.insert (GenericController) | 등록 처리 |
| 38 | CPW_010302_08 | /cprs/plan/update.do | POST | form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | 리다이렉트(PRG) | CprsPlanController.update (GenericController) | 수정 처리 |
| 39 | CPW_010302_09 | /cprs/plan/view.do | POST | 화면 진입(GET/POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | ModelAndView → CprsPlanView | CprsPlanController.view (GenericController) | 상세 조회 |
| 40 | CPW_010302_09 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 41 | CPW_010302_09 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 42 | CPW_010302_09 | /cprs/plan/search.do | POST | 스크립트 처리 | - | ModelAndView → CprsPlanList | CprsPlanController.list (GenericController) | 목록 조회 |
| 43 | CPW_010302_09 | /cprs/plan/regist.do | POST | form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | ModelAndView → CprsPlanRegist | CprsPlanController.regist | 등록 화면 |
| 44 | CPW_010302_09 | /cprs/plan/modify.do | POST | form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | ModelAndView → CprsPlanRegist | CprsPlanController.modify | 수정 화면 |
| 45 | CPW_010302_09 | /cprs/plan/delete.do | POST | confirm 후 form submit(POST) | planYm, planBgnde, planEndde, planSj, planCn, unityId | 리다이렉트(PRG) | CprsPlanController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_010302_01 | list | /api/cprs/excmng | GET | ?srchYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planBgnde, planSj, totalCnt, requestCnt, comptCnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010302_01 | /cprs/excmng/view.do | /api/cprs/excmng/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_02 | cprsExcMngVO | /api/cprs/excmng/popupEvlGradView | GET | - | { cprsExcMngVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_02 | /cprs/excmng/evlGradexceldown.do | /api/cprs/excmng/evlGradexceldown | POST | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_03 | cprsExcVO | /api/cprs/excmng/mngUpdate | GET | - | { cprsExcVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | cprsExcMngVO | /api/cprs/excmng/{planId} | GET | path: planId | { cprsExcMngVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/excmng/search.do | /api/cprs/excmng | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/excmng/exceldown.do | /api/cprs/excmng/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/plan/ajaxUpdatePeriod.do | /api/cprs/plan/updatePeriod | POST | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/plan/ajaxUpdateSttus.do | /api/cprs/plan/{planId}/status | PATCH | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/excmng/popupView.do | /api/cprs/excmng/popupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/excmng/ajaxEvlGradCalc.do | /api/cprs/excmng/evlGradCalc | POST | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/excmng/popupEvlGradView.do | /api/cprs/excmng/popupEvlGradView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_04 | /cprs/excmng/ajaxTrsmSend.do | /api/cprs/excmng/trsmSend | POST | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_05 | list | /api/cprs/plan | GET | ?srchPlanYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planBgnde, planSj, deptCnt, sttusCdNm, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010302_05 | /cprs/plan/regist.do | /api/cprs/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_05 | /cprs/plan/view.do | /api/cprs/plan/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_06 | list | /api/cprs/plan/popup | GET | ?srchPlanYm&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planBgnde, planSj, deptCnt, updUserNm, reportAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010302_07 | cprsPlanVO | /api/cprs/plan/popup/{id} | GET | path: id | { cprsPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_08 | cprsPlanVO | /api/cprs/plan/new | GET | - | { cprsPlanVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_08 | /cprs/plan/list.do | /api/cprs/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_08 | /cprs/plan/delete.do | /api/cprs/plan/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_09 | cprsPlanVO | /api/cprs/plan/{id} | GET | path: id | { cprsPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_09 | /cprs/plan/search.do | /api/cprs/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010302_09 | /cprs/plan/regist.do | /api/cprs/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_024 | 업무상태[6단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_024 | React Query, 세션 동안 유지 |
| CPW_221 | RASS평가결과코드 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_221 | React Query, 세션 동안 유지 |
| COM_023 | 업무상태[7단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_023 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_012 | 제출상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_012 | React Query, 세션 동안 유지 |
| COM_024 | 업무상태[6단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_024 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_012 | 제출상태 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_012 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_010302_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010302_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010302_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_010302_08 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010302_09 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 9본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPW_010302_01 | CPW_010302_02 | CPW_010302_03 | CPW_010302_04 | CPW_010302_05 | CPW_010302_06 | CPW_010302_07 | CPW_010302_08 | CPW_010302_09 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| TB_COCM_GWDOC | 그룹웨어 문서 | R | R | R | R |  |  |  |  |  |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R | R | R | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R | R | R | R | R | R |  |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 | R | R | R | R | R | R | R | R | R |  |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 | R | R | R | R | R | R | R | R | R |  |
| TB_CPRS_CHKIEM | RAAS평가 점검항목 | R | R | R | R | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPRS_CHKIEM_DEPT | RAAS평가 점검항목 대상부서 | R | R | R | R | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPRS_EXC | RAAS평가 수행부서 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPRS_EXC_CHKIEM | RAAS평가 수행부서 점검항목 결과 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | D | D | D | D | D |  |
| TB_CPRS_EXC_DOC_MAPNG | RAAS평가 수행 관련문서 매핑 | C, R, D | C, R, D | C, R, D | C, R, D |  |  |  |  |  |  |
| TB_CPRS_EXC_EVL_GRAD | RAAS평가 수행 평가등급  | C, R, D | C, R, D | C, R, D | C, R, D | D | D | D | D | D |  |
| TB_CPRS_PLAN | RAAS평가 계획 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPRS_PLAN_CHKIEM | RAAS평가 계획 점검항목 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPRS_PLAN_CHKIEM_DEPT | RAAS평가 계획 점검항목 대상부서 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPRS_RESULT_REPORT | RAAS평가 결과 보고 | R | R | R | R | R | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_010302_01 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMngMapper | cprs/exc/CprsExcMngMapper.xml |
| CPW_010302_01 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMapper | cprs/exc/CprsExcMapper.xml |
| CPW_010302_01 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcChkiemMapper | cprs/exc/CprsExcChkiemMapper.xml |
| CPW_010302_02 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMngMapper | cprs/exc/CprsExcMngMapper.xml |
| CPW_010302_02 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMapper | cprs/exc/CprsExcMapper.xml |
| CPW_010302_02 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcChkiemMapper | cprs/exc/CprsExcChkiemMapper.xml |
| CPW_010302_03 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMngMapper | cprs/exc/CprsExcMngMapper.xml |
| CPW_010302_03 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMapper | cprs/exc/CprsExcMapper.xml |
| CPW_010302_03 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcChkiemMapper | cprs/exc/CprsExcChkiemMapper.xml |
| CPW_010302_04 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMngMapper | cprs/exc/CprsExcMngMapper.xml |
| CPW_010302_04 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcMapper | cprs/exc/CprsExcMapper.xml |
| CPW_010302_04 | CprsExcMngController | CprsExcMngServiceImpl | CprsExcChkiemMapper | cprs/exc/CprsExcChkiemMapper.xml |
| CPW_010302_05 | CprsPlanController | CprsPlanServiceImpl | CprsPlanMapper | cprs/plan/CprsPlanMapper.xml |
| CPW_010302_06 | CprsPlanController | CprsPlanServiceImpl | CprsPlanMapper | cprs/plan/CprsPlanMapper.xml |
| CPW_010302_07 | CprsPlanController | CprsPlanServiceImpl | CprsPlanMapper | cprs/plan/CprsPlanMapper.xml |
| CPW_010302_08 | CprsPlanController | CprsPlanServiceImpl | CprsPlanMapper | cprs/plan/CprsPlanMapper.xml |
| CPW_010302_09 | CprsPlanController | CprsPlanServiceImpl | CprsPlanMapper | cprs/plan/CprsPlanMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cprs/excmng | GET | CprsExcMngController.list → CprsExcMngServiceImpl → CprsExcMngMapper | ?srchYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planBgnde, planSj, totalCnt, requestCnt, comptCnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/{planId} | GET | CprsExcMngController.view → CprsExcMngServiceImpl → CprsExcMngMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/popupEvlGradView | GET | CprsExcMngController.popupEvlGradView → CprsExcMngServiceImpl → CprsExcMngMapper | - | { cprsExcMngVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/evlGradexceldown | POST | CprsExcMngController.evlGradExceldown → CprsExcMngServiceImpl → CprsExcMngMapper | 검색 조건 쿼리 | Blob(xlsx) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/mngUpdate | GET | CprsExcMngController.mngUpdate → CprsExcMngServiceImpl → CprsExcMngMapper | - | { cprsExcVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/excel | GET | CprsExcMngController.exceldown → CprsExcMngServiceImpl → CprsExcMngMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/updatePeriod | POST | CprsPlanController.ajaxUpdatePeriod → CprsPlanServiceImpl → CprsPlanMapper | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/{planId}/status | PATCH | CprsPlanController.ajaxUpdateSttus → CprsPlanServiceImpl → CprsPlanMapper | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/popupView | GET | CprsExcMngController.popupView → CprsExcMngServiceImpl → CprsExcMngMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/evlGradCalc | POST | CprsExcMngController.ajaxEvlGradCalc → CprsExcMngServiceImpl → CprsExcMngMapper | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/excmng/trsmSend | POST | CprsExcMngController.ajaxTrsmSend → CprsExcMngServiceImpl → CprsExcMngMapper | body: CprsExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan | GET | CprsPlanController.list → CprsPlanServiceImpl → CprsPlanMapper | ?srchPlanYm&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planBgnde, planSj, deptCnt, sttusCdNm, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/new | GET | CprsPlanController.regist → CprsPlanServiceImpl → CprsPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/{planId} | GET | CprsPlanController.view → CprsPlanServiceImpl → CprsPlanMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/popup | GET | CprsPlanController.popupList → CprsPlanServiceImpl → CprsPlanMapper | ?srchPlanYm&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planBgnde, planSj, deptCnt, updUserNm, reportAt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/popup/{id} | GET | CprsPlanController.popupView → CprsPlanServiceImpl → CprsPlanMapper | path: id | { cprsPlanVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/{sttusCdId} | DELETE | CprsPlanController.delete → CprsPlanServiceImpl → CprsPlanMapper | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cprs/plan/{id} | GET | CprsPlanController.view → CprsPlanServiceImpl → CprsPlanMapper | path: id | { cprsPlanVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_010302_03 | 업무 상태(코드)에 따른 표시 분기: ivo.srchPage == 'M' && cprsExcVO.sttusCdId == 'COM_023_005'(승인요청) 일 때 [반려] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/exc/CprsExcMngPopupView.jsp:L65 |
| BR-002 | CPW_010302_03 | 업무 상태(코드)에 따른 표시 분기: ivo.srchPage == 'M' && cprsExcVO.sttusCdId == 'COM_023_005'(승인요청) 일 때 [승인] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/exc/CprsExcMngPopupView.jsp:L66 |
| BR-003 | CPW_010302_04 | 조건부 표시: eventFlag 일 때 [알림] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/exc/CprsExcMngView.jsp:L51 |
| BR-004 | CPW_010302_04 | 조건부 표시: eventFlag 일 때 [기간연장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/exc/CprsExcMngView.jsp:L52 |
| BR-005 | CPW_010302_04 | 조건부 표시: eventFlag 일 때 [보고완료] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/exc/CprsExcMngView.jsp:L53 |
| BR-006 | CPW_010302_08 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/plan/CprsPlanRegist.jsp:L68 |
| BR-007 | CPW_010302_09 | 조건부 표시: cprsPlanVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/plan/CprsPlanView.jsp:L49 |
| BR-008 | CPW_010302_09 | 조건부 표시: cprsPlanVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cprs/plan/CprsPlanView.jsp:L50 |
| BR-009 | 전 화면 | listStats() — 현황 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsExcMngServiceImpl.java:L37 |
| BR-010 | 전 화면 | evlGradCalc() — 평가등급 산정 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsExcMngServiceImpl.java:L85 |
| BR-011 | 전 화면 | evlGradList() — 평가등급 산정 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsExcMngServiceImpl.java:L92 |
| BR-012 | 전 화면 | trsmSend() — 알림메일 발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsExcMngServiceImpl.java:L97 |
| BR-013 | 전 화면 | listChkiem() — 점검항목 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsPlanServiceImpl.java:L57 |
| BR-014 | 전 화면 | updatePeriod() — 제출기간 수정 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsPlanServiceImpl.java:L62 |
| BR-015 | 전 화면 | sendTrsm() — 메일발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsPlanServiceImpl.java:L67 |
| BR-016 | 전 화면 | trsmTargetArr() — 알림 전송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsPlanServiceImpl.java:L82 |
| BR-017 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_024_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CprsPlanServiceImpl.java:L97 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| sttusCdId == "COM_023_006"){ if($("#confmOpn").val() == "" | 스크립트 검증 | 검토의견을 입력해주세요. | JS | Zod refine / 서버 검증 | cprs/exc/CprsExcMngPopupView.jsp:L197 |
| sttusCdId == "COM_023_007" | 스크립트 검증 | 승인 확정 시 평가내용을 변경할 수 없습니다. | JS | Zod refine / 서버 검증 | cprs/exc/CprsExcMngPopupView.jsp:L239 |
| enddeObj.val() == "" | 스크립트 검증 | 제출기간을 입력하세요. | JS | Zod refine / 서버 검증 | cprs/exc/CprsExcMngView.jsp:L165 |
| !getCheckboxAt("trsmArr") | 스크립트 검증 | 알림 대상을 선택하세요. | JS | Zod refine / 서버 검증 | cprs/exc/CprsExcMngView.jsp:L243 |
| 점검년월(planYm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprs/plan/CprsPlanRegist.jsp:L31 |
| 제출기간(planBgnde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprs/plan/CprsPlanRegist.jsp:L37 |
| 제출기간(planEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprs/plan/CprsPlanRegist.jsp:L37 |
| 제목(planSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cprs/plan/CprsPlanRegist.jsp:L45 |
| 점검년월(planYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprsPlanVO) | Zod 스키마 + 서버 @Valid | validator/cprs/plan/CprsPlan.xml |
| 제출 시작일(planBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprsPlanVO) | Zod 스키마 + 서버 @Valid | validator/cprs/plan/CprsPlan.xml |
| 제출 시작일(planEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprsPlanVO) | Zod 스키마 + 서버 @Valid | validator/cprs/plan/CprsPlan.xml |
| 제목(planSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCprsPlanVO) | Zod 스키마 + 서버 @Valid | validator/cprs/plan/CprsPlan.xml |
| 내용(planCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCprsPlanVO) | Zod 스키마 + 서버 @Valid | validator/cprs/plan/CprsPlan.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 검토의견을 입력해주세요. | alert() → Toast | cprs/exc/CprsExcMngPopupView.jsp:L199 |
| MSG-002 | 알림 | 점검항목의 평가결과를 체크하세요. | alert() → Toast | cprs/exc/CprsExcMngPopupView.jsp:L212 |
| MSG-003 | 확인 | 반려하시겠습니까? | confirm() → 확인 모달 | cprs/exc/CprsExcMngPopupView.jsp:L233 |
| MSG-004 | 알림 | 승인 확정 시 평가내용을 변경할 수 없습니다. | alert() → Toast | cprs/exc/CprsExcMngPopupView.jsp:L240 |
| MSG-005 | 확인 | 승인하시겠습니까? | confirm() → 확인 모달 | cprs/exc/CprsExcMngPopupView.jsp:L242 |
| MSG-006 | 알림 | 제출기간을 입력하세요. | alert() → Toast | cprs/exc/CprsExcMngView.jsp:L166 |
| MSG-007 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cprs/exc/CprsExcMngView.jsp:L175 |
| MSG-008 | 확인 | 미제출 또는 미승인된 대상이 존재합니다. 진행하시겠습니까? 보고완료 후에는 실태평가 수행 보고서 제출이 불가능합니다. | confirm() → 확인 모달 | cprs/exc/CprsExcMngView.jsp:L190 |
| MSG-009 | 확인 | 보고를 완료 하시겠습니까? | confirm() → 확인 모달 | cprs/exc/CprsExcMngView.jsp:L195 |
| MSG-010 | 알림 | 제출된 정보가 없습니다. | alert() → Toast | cprs/exc/CprsExcMngView.jsp:L212 |
| MSG-011 | 확인 | 미제출 또는 미승인된 대상이 존재합니다. | confirm() → 확인 모달 | cprs/exc/CprsExcMngView.jsp:L220 |
| MSG-012 | 확인 | 평가등급을 산정 하시겠습니까? | confirm() → 확인 모달 | cprs/exc/CprsExcMngView.jsp:L225 |
| MSG-013 | 알림 | 알림 대상을 선택하세요. | alert() → Toast | cprs/exc/CprsExcMngView.jsp:L244 |
| MSG-014 | 확인 | 알림 전송하시겠습니까? | confirm() → 확인 모달 | cprs/exc/CprsExcMngView.jsp:L247 |
| MSG-015 | 확인 | 점검항목이 없습니다. 진행하시겠습니까? | confirm() → 확인 모달 | cprs/plan/CprsPlanRegist.jsp:L153 |
| MSG-016 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cprs/plan/CprsPlanRegist.jsp:L158 |
| MSG-017 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cprs/plan/CprsPlanRegist.jsp:L68 |
| MSG-018 | 서버 | 부서명 (cpw.rs.excmng.deptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 보고제목 (cpw.rs.exc.excSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 제출여부 (common.submitAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 제출자 (common.submitUserNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 제출일자 (common.submitDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 실태평가 현황 (cpw.rs.excmng.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 평가등급조회 (cpw.rs.excmng.evlGradView) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 분류명 (cpw.rs.chkiem.levelNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 상세항목 (cpw.rs.chkiem.chkiemCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 평가기준 (cpw.rs.chkiem.chkiemEvlStdrCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-030 | 서버 | 평가등급 (cpw.rs.exc.resultEvlGrad) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-031 | 서버 | 평가점수 (cpw.rs.exc.resultEvlScore) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-032 | 서버 | 최종등급 (cpw.rs.excmng.exmntEvlGrad) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-033 | 서버 | 최종점수 (cpw.rs.excmng.exmntEvlScore) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-034 | 서버 | 대상부서 (cpw.rs.chkiem.dept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-035 | 서버 | 전송중 실패하였습니다. (common.msg.trsm.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-036 | 서버 | 정상적으로 전송되었습니다. (common.msg.trsm.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-037 | 서버 | 등록된 준법담당자가 없습니다. (cpw.rs.excmng.msg.noCharger) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-038 | 서버 | 실태평가 계획선택 (cpw.rs.plan.popup.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-039 | 서버 | 실태평가 계획 (cpw.rs.plan.stitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 내부통제실태평가 현황 목록 (/cprs/excmng/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010302_01 |
| 내부통제실태평가 현황 검색 (/cprs/excmng/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010302_02 |
| 내부통제실태평가 현황 상세조회 (/cprs/excmng/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010302_03 |
| 내부통제실태평가 현황 팝업상세조회 (/cprs/excmng/popupView.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010302_04 |
| 내부통제실태평가 현황 승인처리 (/cprs/excmng/mngUpdate.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010302_05 |
| 내부통제실태평가 현황 알림 (/cprs/excmng/ajaxTrsmSend.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010302_06 |
| 내부통제실태평가 현황 엑셀다운 (/cprs/excmng/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_010302_07 |
| 내부통제실태평가 현황 평가등급 산정 (/cprs/excmng/ajaxEvlGradCalc.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010302_08 |
| 내부통제실태평가 현황 평가등급 조회 (/cprs/excmng/popupEvlGradView.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010302_09 |
| 내부통제실태평가 현황 평가등급 엑셀다운 (/cprs/excmng/evlGradexceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_010302_10 |
| 내부통제실태평가 계획 ajax 기간 수정 (/cprs/plan/ajaxUpdatePeriod.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010301_10 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 118곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planId, deptId, sttusCdId, chkiemIdArr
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
| CPW_010302_01 | /cprs/excmng/list.do, /cprs/excmng/search.do | /cprs/excmng | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010302_02 | /cprs/excmng/popupEvlGradView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010302_03 | /cprs/excmng/mngUpdate.do, /cprs/excmng/popupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010302_04 | /cprs/excmng/view.do | /cprs/excmng/:planId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010302_05 | /cprs/plan/list.do, /cprs/plan/search.do | /cprs/plan | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010302_06 | /cprs/plan/popup/list.do, /cprs/plan/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010302_07 | /cprs/plan/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010302_08 | /cprs/plan/regist.do, /cprs/plan/modify.do | /cprs/plan/new , /cprs/plan/:sttusCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010302_09 | /cprs/plan/view.do | /cprs/plan/:id | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_010302_01, CPW_010302_04, CPW_010302_05, CPW_010302_06 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_010302_01, CPW_010302_02, CPW_010302_03, CPW_010302_04, CPW_010302_05, CPW_010302_06, CPW_010302_08, CPW_010302_09 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_010302_01, CPW_010302_04, CPW_010302_05, CPW_010302_06 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_010302_01, CPW_010302_02, CPW_010302_03, CPW_010302_04, CPW_010302_05, CPW_010302_06, CPW_010302_08, CPW_010302_09 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_010302_01, CPW_010302_03, CPW_010302_04, CPW_010302_05 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_010302_02, CPW_010302_03, CPW_010302_06, CPW_010302_07 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_010302_03, CPW_010302_04, CPW_010302_08, CPW_010302_09 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_010302_03, CPW_010302_08 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_010302_03, CPW_010302_09 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPW_010302_03, CPW_010302_08, CPW_010302_09 |  |
| 업무 | <CprsExcMngList /> | cprs/exc/CprsExcMngList.jsp | CPW_010302_01 | 목록 |
| 업무 | <CprsExcMngPopupEvlGradView /> | cprs/exc/CprsExcMngPopupEvlGradView.jsp | CPW_010302_02 | 팝업 |
| 업무 | <CprsExcMngPopupView /> | cprs/exc/CprsExcMngPopupView.jsp | CPW_010302_03 | 팝업 |
| 업무 | <CprsExcMngView /> | cprs/exc/CprsExcMngView.jsp | CPW_010302_04 | 상세 |
| 업무 | <CprsPlanList /> | cprs/plan/CprsPlanList.jsp | CPW_010302_05 | 목록 |
| 업무 | <CprsPlanPopupList /> | cprs/plan/CprsPlanPopupList.jsp | CPW_010302_06 | 팝업 |
| 업무 | <CprsPlanPopupView /> | cprs/plan/CprsPlanPopupView.jsp | CPW_010302_07 | 팝업 |
| 업무 | <CprsPlanRegist /> | cprs/plan/CprsPlanRegist.jsp | CPW_010302_08 | 등록·수정 |
| 업무 | <CprsPlanView /> | cprs/plan/CprsPlanView.jsp | CPW_010302_09 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_010302_01, CPW_010302_04, CPW_010302_05, CPW_010302_08, CPW_010302_09 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_010302_01, CPW_010302_04, CPW_010302_05, CPW_010302_08, CPW_010302_09 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_010302_02, CPW_010302_03, CPW_010302_06, CPW_010302_07 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_010302_04 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPW_010302_03, CPW_010302_04, CPW_010302_08, CPW_010302_09 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPW_010302_08 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_010302_01, CPW_010302_02, CPW_010302_03, CPW_010302_04, CPW_010302_05, CPW_010302_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_010302_01 | REQ-FN-CPW_010302_01-001 — 검색 조건(점검년월, 상태, 검색구분, 검색어)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_01 | REQ-FN-CPW_010302_01-002 — '검색 결과 총 n 건' 목록에 점검년월, 제출기간, 계획명, 대상부서, 승인요청, 완료, 상태 컬럼을 표시해야 한다 (정렬: 점검년월, 제출기간, 계획명, 대상부서, 승인요청,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_01 | REQ-FN-CPW_010302_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cprs/excmng/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_01 | REQ-FN-CPW_010302_01-004 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_01 | REQ-SC-CPW_010302_01-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_02 | REQ-FN-CPW_010302_02-001 — '표 #1' 목록에 점검항목, 평가기준, 평가등급, 평가점수, 최종등급, 최종점수, 대상부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_02 | REQ-FN-CPW_010302_02-002 — [엑셀다운] 기능을 제공해야 한다 — 내부통제실태평가 현황 평가등급 엑셀다운 (/cprs/excmng/evlGradexceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_02 | REQ-SC-CPW_010302_02-005 — 버튼유형(COM_020) 권한에 따라 [엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-FN-CPW_010302_03-001 — '표 #2' 목록에 점검항목, 평가기준, 평가결과, 평가내용, 평가근거문서, 검토결과, 검토내용, 검토근거문서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-FN-CPW_010302_03-002 — 보고제목, 내용, 파일첨부, 검토의견, 검토의견, 승인일자, 승인자 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-FN-CPW_010302_03-003 — [반려] 기능을 제공해야 한다 — 내부통제실태평가 현황 승인처리 (/cprs/excmng/mngUpdate.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-FN-CPW_010302_03-004 — [승인] 기능을 제공해야 한다 — 내부통제실태평가 현황 승인처리 (/cprs/excmng/mngUpdate.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-BR-CPW_010302_03-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-SC-CPW_010302_03-009 — 버튼유형(COM_020) 권한에 따라 [반려, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-FN-CPW_010302_03-010 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_03 | REQ-FN-CPW_010302_03-011 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-001 — 검색 조건(제출여부, 검색, 검색)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-002 — '표 #1' 목록에 알림, 부서명, 보고제목, 제출여부, 제출자, 제출일자 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-003 — 제출기간 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cprs/excmng/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-005 — [검색] 기능을 제공해야 한다 — 상세 조회 (/cprs/excmng/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cprs/excmng/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-007 — [평가등급산정] 기능을 제공해야 한다 — 내부통제실태평가 현황 평가등급 산정 (/cprs/excmng/ajaxEvlGradCalc.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-008 — [평가등급조회] 기능을 제공해야 한다 — 내부통제실태평가 현황 평가등급 조회 (/cprs/excmng/popupEvlGradView.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-009 — [알림] 기능을 제공해야 한다 — 내부통제실태평가 현황 알림 (/cprs/excmng/ajaxTrsmSend.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-010 — [기간연장] 기능을 제공해야 한다 — 내부통제실태평가 계획 ajax 기간 수정, 상세 조회 (/cprs/plan/ajaxUpdatePeriod.do, /cprs/excmng/vie | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-011 — [보고완료] 기능을 제공해야 한다 — 비동기 상태 변경, 상세 조회 (/cprs/plan/ajaxUpdateSttus.do, /cprs/excmng/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-012 — [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-013 — 목록 행 선택 시 '내부통제실태평가 현황 팝업상세조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-BR-CPW_010302_04-018 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-SC-CPW_010302_04-019 — 버튼유형(COM_020) 권한에 따라 [목록, 검색, 엑셀다운, 평가등급산정, 평가등급조회, 알림, 기간연장, 보고완료] 버튼 노출을 제어하고(useAuth), 해당 API에서도  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_04 | REQ-FN-CPW_010302_04-020 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_05 | REQ-FN-CPW_010302_05-001 — 검색 조건(점검년월, 상태, 검색구분, 검색어)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_05 | REQ-FN-CPW_010302_05-002 — '검색 결과 총 n 건' 목록에 점검년월, 제출기간, 제목, 대상부서, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 점검년월, 제출기간, 제목, 대상부서, 상태, 등록자, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_05 | REQ-FN-CPW_010302_05-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cprs/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_05 | REQ-FN-CPW_010302_05-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprs/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_05 | REQ-FN-CPW_010302_05-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_05 | REQ-SC-CPW_010302_05-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_06 | REQ-FN-CPW_010302_06-001 — 검색 조건(점검년월, 검색구분, 검색어)으로 내부통제실태평가 검토 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_06 | REQ-FN-CPW_010302_06-002 — '검색 결과 총 n 건' 목록에 점검년월, 제출기간, 제목, 대상부서, 등록자, 결과보고여부 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_06 | REQ-FN-CPW_010302_06-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cprs/plan/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_06 | REQ-FN-CPW_010302_06-004 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_06 | REQ-SC-CPW_010302_06-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-001 — '표 #2' 목록에 점검항목, 평가기준, 대상부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-002 — 점검년월, 제출기간, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 점검년월, 제출기간, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cprs/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-004 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cprs/plan/insert.do, /cprs/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-005 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cprs/plan/insert.do, /cprs/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprs/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-007 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-BR-CPW_010302_08-010 — 필수 항목(점검년월, 제출기간, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-SC-CPW_010302_08-011 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청, 삭제, 접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-012 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_08 | REQ-FN-CPW_010302_08-013 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-001 — '표 #2' 목록에 점검항목, 평가기준, 대상부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-002 — 점검년월, 제출기간, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cprs/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cprs/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-005 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cprs/plan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cprs/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-007 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-SC-CPW_010302_09-010 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제, 접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010302_09 | REQ-FN-CPW_010302_09-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
