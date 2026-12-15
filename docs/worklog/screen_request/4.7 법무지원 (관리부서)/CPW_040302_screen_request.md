# JSP → React 전환 요구사항 정의서 — CPW_040302 법규 등록현황

> 근거: `blueit/docs/screen_analize.pdf` 4.7 법무지원(관리부서) No.59 · 메뉴 ID CPW_040302 · 진입 URL `/cplw/law/list.do`  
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
| 포함 범위 | CPW_040302 메뉴(법무지원 > 법령관리 > 법규 등록현황) 화면 JSP 9본: CplwFindLawPopup, CplwFindProvsPopup, CplwLawAllPopupView, CplwLawList, CplwLawPopupView, CplwLawRegist, CplwLawView, CplwLrgList, CplwLrgPopupView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 법규구분코드 | 공통코드 CPW_917 — 법령, 행정규칙 |
| 세부구분코드 | 공통코드 CPW_914 — 장, 절, 조, 항, 호, 목, 편, 관 |
| 제개정구분코드 | 공통코드 CPW_912 — 제정, 개정, 일부개정, 타법개정 |
| 메뉴 타입 | 공통코드 COM_005 — 시스템관리, 관리부서, 현업부서 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_040302_01 | 법규 등록현황 팝업 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwFindLawPopup.jsp | /cplw/law/findLaw/list.do | CplwLawController.findLawList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPW_040302_02 | 법규 등록현황 팝업 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwFindProvsPopup.jsp | /cplw/law/findProvs/list.do, /cplw/law/findProvs/search.do | CplwLawController.findProvsList(), CplwLawController.findProvsList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPW_040302_03 | 법규 등록현황 팝업 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLawAllPopupView.jsp | /cplw/law/lawAllPopupView.do | CplwLawController.selectLawAllViewPopup() | 팝업 | N | 개선(모달) | 상 | 중 |  |
| CPW_040302_04 | 법규 등록현황 목록 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLawList.jsp | /cplw/law/list.do, /cplw/law/search.do | CplwLawController.list(), CplwLawController.list() | 목록 | N | 유지 | 상 | 중 | 엑셀 다운로드 |
| CPW_040302_05 | 법규 등록현황 팝업 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLawPopupView.jsp | /cplw/law/popup/view.do | CplwLawController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPW_040302_06 | 법규 등록현황 등록/수정 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLawRegist.jsp | /cplw/law/modify.do, /cplw/law/update.do | CplwLawController.modify(), CplwLawController.update() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040302_07 | 법규 등록현황 상세 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLawView.jsp | /cplw/law/view.do | CplwLawController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040302_08 | 법규 등록현황 목록 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLrgList.jsp | /cplw/lrg/list.do, /cplw/lrg/search.do | CplwLrgController.list(), CplwLrgController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPW_040302_09 | 법규 등록현황 팝업 | 법무지원 > 법령관리 > 법규 등록현황 | /WEB-INF/jsp/cplw/law/CplwLrgPopupView.jsp | /cplw/lrg/lrgPopupView.do | CplwLrgController.selectLawAllViewPopup() | 팝업 | N | 개선(모달) | 상 | 중 |  |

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
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |

## 3. 화면 상세 분석

### 3.1 [CPW_040302_01] 법규 등록현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_01 / 법규 등록현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwFindLawPopup.jsp (286 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CplwLawController.findLawList → /cplw/law/findLaw/list.do |
| 호출 파라미터 | lrgId, lrgNm, lrgCdNm |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 법규구분, 법규명, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cplw/law/CplwFindLawPopup.jsp:L8-L24 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(3개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cplw/law/CplwFindLawPopup.jsp:L25-L65 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cplw/law/CplwFindLawPopup.jsp:L72-L97 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cplw/law/CplwFindLawPopup.jsp:L68 |
| 버튼 영역 | 검색, 선택 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwFindLawPopup.jsp:L14-L20 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 법규구분 | srchLrgCdId | 선택(콤보) | N | 전체 | - | ${cplwLawVO.srchLrgCdId} | 공통코드 CPW_917(법규구분코드) | 검색 조건 · L10 |
| 2 | 법규명 | srchLrgNm | 텍스트 | N | - | - | ${cplwLawVO.srchLrgNm} | - | 검색 조건 · L12 |
| 3 | 선택(체크박스) | lrgId | 출력(그리드) | - | - | - | ${list[].lrgId} | - | 목록 표 #1 L25 |
| 4 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${list[].lrgCdNm} | - | 목록 표 #1 L25 |
| 5 | 법규명 | lrgId | 출력(그리드) | - | - | - | ${list[].lrgId} | - | 목록 표 #1 L25 |
| 6 | 선택된 리스트 | lrgId | 출력(그리드) | - | - | - | ${selectedList[].lrgId} | - | 목록 표 #2 L72 |
| 7 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L57 |
| 8 | lrgNm | lrgNm | hidden | - | - | - | ${cplwLawVO.lrgNm} | - | 화면 간 전달 값 · L58 |
| 9 | lrgCdNm | lrgCdNm | hidden | - | - | - | ${cplwLawVO.lrgCdNm} | - | 화면 간 전달 값 · L59 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 처리(ajaxLawList) | Ajax form submit(동기, JSON) | /cplw/law/ajaxLawList.do / fn_selected | 부모창 콜백 후 닫기 | cplw/law/CplwFindLawPopup.jsp:L14, cplw/law/CplwFindLawPopup.jsp:L139 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cplw/law/CplwFindLawPopup.jsp:L20, cplw/law/CplwFindLawPopup.jsp:L241 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cplw/law/CplwFindLawPopup.jsp:L25 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty r.lrgId}"> | 데이터 존재 여부에 따른 표시 — !empty r.lrgId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L83 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L47 |
| JSTL <c:forEach> | <c:forEach items="${selectedList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L82 |
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cplwLawVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (lrgId, lrgNm, lrgCdNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L57 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchLrgCdId" queryKey="selectCodeList" paramVal="CPW_917"> | 공통코드 CPW_917(법규구분코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_917" /> + /api/codes/CPW_917 | L10 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L68 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L141 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L68 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L259 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L265 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L160 |

화면 스크립트 함수: `fn_lawSearch()` L134, `fn_selected()` L139, `fn_setData()` L155, `fn_selectedCheck()` L175, `fn_selectedAll()` L185, `fn_selectedInfo()` L194, `fn_mapCheck()` L212, `fn_checkbox()` L220, `fn_checkRow()` L229, `fn_removeSpan()` L235, `fn_choice()` L241

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxLawList) (/cplw/law/ajaxLawList.do) | 호출 | lrgId, lrgNm, lrgCdNm | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener. | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_01-001 | FN | 검색 조건(법규구분, 법규명)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040302_01-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 법규구분, 법규명 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_01-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_040302_01-004 | FN | [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxLawList) (/cplw/law/ajaxLawList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040302_01-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_040302_01-006 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040302_01-007 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_040302_01-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040302_01-009 | DT | 화면에서 사용하는 서버 요청 3건(/cplw/law/findLaw/list.do, /goPagination.do, /cplw/law/ajaxLawList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040302_01-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_040302_02] 법규 등록현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_02 / 법규 등록현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwFindProvsPopup.jsp (392 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CplwLawController.findProvsList → /cplw/law/findProvs/list.do; CplwLawController.findProvsList → /cplw/law/findProvs/search.do |
| 호출 파라미터 | lrgId, provsId, lrgNm, artclInfo, provsCn, penlclsCn |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 법규구분, 규정, 장번호, 조번호, 법규내용, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cplw/law/CplwFindProvsPopup.jsp:L8-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(5개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cplw/law/CplwFindProvsPopup.jsp:L42-L104 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cplw/law/CplwFindProvsPopup.jsp:L111-L139 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cplw/law/CplwFindProvsPopup.jsp:L107 |
| 버튼 영역 | 검색, 선택 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwFindProvsPopup.jsp:L31-L37 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 법규구분 | srchLrgCdId | 선택(콤보) | N | 전체 | - | ${cplwLawVO.srchLrgCdId} | 공통코드 CPW_917(법규구분코드) | 검색 조건 · L10 |
| 2 | 규정 | srchLrgId | 선택(콤보) | N | - | - | ${cplwLawVO.srchLrgId} | - | 검색 조건 · L12 |
| 3 | 장번호 | srchArtclJangNo | 텍스트 | N | - | - | ${cplwLawVO.srchArtclJangNo} | - | 검색 조건 · L16 |
| 4 | 조번호 | srchArtclJoNo | 텍스트 | N | - | - | ${cplwLawVO.srchArtclJoNo} | - | 검색 조건 · L22 |
| 5 | 법규내용 | srchProvsCn | 텍스트 | N | - | - | ${cplwLawVO.srchProvsCn} | - | 검색 조건 · L29 |
| 6 | 선택(체크박스) | lrgId | 출력(그리드) | - | - | - | ${list[].lrgId} | - | 목록 표 #1 L42 |
| 7 | 법규명 | lrgNm | 출력(그리드) | - | - | - | ${list[].lrgNm} | - | 목록 표 #1 L42 |
| 8 | 조항번호 | artclInfo | 출력(그리드) | - | - | - | ${list[].artclInfo} | - | 목록 표 #1 L42 |
| 9 | 법규내용 | lrgId | 출력(그리드) | - | - | - | ${list[].lrgId} | - | 목록 표 #1 L42 |
| 10 | 벌칙 | penlclsCn | 출력(그리드) | - | - | - | ${list[].penlclsCn} | - | 목록 표 #1 L42 |
| 11 | 선택된 리스트 | lrgId | 출력(그리드) | - | - | - | ${selectedList[].lrgId} | - | 목록 표 #2 L111 |
| 12 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L91 |
| 13 | provsId | provsId | hidden | - | - | - | ${cplwLawVO.provsId} | - | 화면 간 전달 값 · L92 |
| 14 | lrgNm | lrgNm | hidden | - | - | - | ${cplwLawVO.lrgNm} | - | 화면 간 전달 값 · L93 |
| 15 | artclInfo | artclInfo | hidden | - | - | - | ${cplwLawVO.artclInfo} | - | 화면 간 전달 값 · L94 |
| 16 | provsCn | provsCn | hidden | - | - | - | ${cplwLawVO.provsCn} | - | 화면 간 전달 값 · L95 |
| 17 | penlclsCn | penlclsCn | hidden | - | - | - | ${cplwLawVO.penlclsCn} | - | 화면 간 전달 값 · L96 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 처리(ajaxProvsList) | Ajax form submit(동기, JSON) | /cplw/law/ajaxProvsList.do / fn_selected | 부모창 콜백 후 닫기 | cplw/law/CplwFindProvsPopup.jsp:L31, cplw/law/CplwFindProvsPopup.jsp:L189 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cplw/law/CplwFindProvsPopup.jsp:L37, cplw/law/CplwFindProvsPopup.jsp:L319 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cplw/law/CplwFindProvsPopup.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.detailSeCdId eq 'CPW_914_001' and r.detailSeCdId eq 'CPW_914_007' and r.detailSeCdId eq 'CPW_914_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.detailSeCdId eq 'CPW_914_001'(장) and r.detailSeCdId eq 'CPW_914_007'(편) and r.detailSeCdId eq 'CPW_914_008'(관) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L69 |
| JSTL <c:if> | <c:if test="${r.detailSeCdId eq 'CPW_914_002'}"> | 업무 상태(코드)에 따른 표시 분기 — r.detailSeCdId eq 'CPW_914_002'(절) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L72 |
| JSTL <c:if> | <c:if test="${r.detailSeCdId eq 'CPW_914_003'}"> | 업무 상태(코드)에 따른 표시 분기 — r.detailSeCdId eq 'CPW_914_003'(조) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L75 |
| JSTL <c:if> | <c:if test="${r.detailSeCdId eq 'CPW_914_004'}"> | 업무 상태(코드)에 따른 표시 분기 — r.detailSeCdId eq 'CPW_914_004'(항) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L78 |
| JSTL <c:if> | <c:if test="${r.detailSeCdId ne 'CPW_914_001' and r.detailSeCdId ne 'CPW_914_007' and r.detailSeCdId ne 'CPW_914_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.detailSeCdId ne 'CPW_914_001'(장) and r.detailSeCdId ne 'CPW_914_007'(편) and r.detailSeCdId ne 'CPW_914_008'(관) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L98 |
| JSTL <c:if> | <c:if test="${!empty r.provsId}"> | 데이터 존재 여부에 따른 표시 — !empty r.provsId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L122 |
| JSTL <c:set> | <c:set var="pixel" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L70 |
| JSTL <c:set> | <c:set var="pixel" value="14"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L73 |
| JSTL <c:set> | <c:set var="pixel" value="28"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L76 |
| JSTL <c:set> | <c:set var="pixel" value="42"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L79 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L68 |
| JSTL <c:forEach> | <c:forEach items="${selectedList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L121 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cplwLawVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 6건 (lrgId, provsId, lrgNm, artclInfo, provsCn, penlclsCn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L91 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchLrgCdId" queryKey="selectCodeList" paramVal="CPW_917"> | 공통코드 CPW_917(법규구분코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_917" /> + /api/codes/CPW_917 | L10 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L107 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L191 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L107 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L340 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L346 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L210 |

화면 스크립트 함수: `fn_lawSearch()` L184, `fn_selected()` L189, `fn_setData()` L205, `fn_selectedCheck()` L249, `fn_selectedAll()` L259, `fn_selectedInfo()` L268, `fn_mapCheck()` L290, `fn_checkbox()` L298, `fn_checkRow()` L307, `fn_removeSpan()` L313, `fn_choice()` L319, `fn_selectLrgInfoList()` L368, `fn_clearOption()` L385

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxProvsList) (/cplw/law/ajaxProvsList.do) | 호출 | lrgId, provsId, lrgNm, artclInfo, provsCn, penlclsCn | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxLrgInfoList) (/cplw/law/ajaxLrgInfoList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener. | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_02-001 | FN | 검색 조건(법규구분, 규정, 장번호, 조번호, 법규내용)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040302_02-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 법규명, 조항번호, 법규내용, 벌칙 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_02-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_040302_02-004 | FN | [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxProvsList) (/cplw/law/ajaxProvsList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040302_02-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_040302_02-006 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040302_02-007 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_040302_02-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040302_02-009 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/law/findProvs/list.do, /cplw/law/findProvs/search.do, /goPagination.do, /cplw/law/ajaxProvsList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040302_02-010 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(5건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_040302_02-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPW_040302_03] 법규 등록현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_03 / 법규 등록현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLawAllPopupView.jsp (254 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLawController.selectLawAllViewPopup → /cplw/law/lawAllPopupView.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | -, - | 항목 2개 | cplw/law/CplwLawAllPopupView.jsp:L97-L102 |

**③ 입력 항목 / 출력 항목**

_해당 없음_

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T1'}"> | 조건부 표시 — provision.lrgSe eq 'T1' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L15 |
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T2'}"> | 조건부 표시 — provision.lrgSe eq 'T2' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T3'}"> | 조건부 표시 — provision.lrgSe eq 'T3' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L21 |
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T4'}"> | 조건부 표시 — provision.lrgSe eq 'T4' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L24 |
| JSTL <c:if> | <c:if test="${mastr.lrgCdId eq 'CPW_917_001'}"> | 업무 상태(코드)에 따른 표시 분기 — mastr.lrgCdId eq 'CPW_917_001'(법령) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L91 |
| JSTL <c:if> | <c:if test="${result.detailSeCdId eq 'CPW_914_001' \|\| result.detailSeCdId eq 'CPW_914_003'}"> | 업무 상태(코드)에 따른 표시 분기 — result.detailSeCdId eq 'CPW_914_001'(장) \|\| result.detailSeCdId eq 'CPW_914_003'(조) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L109 |
| JSTL <c:if> | <c:if test="${result.detailSeCdId eq 'CPW_914_001' \|\| result.detailSeCdId eq 'CPW_914_002' \|\| result.detailSeCdId eq 'CPW_914_007' \|\| result.detailSeCdId eq 'CPW_914_008'}"> | 업무 상태(코드)에 따른 표시 분기 — result.detailSeCdId eq 'CPW_914_001'(장) \|\| result.detailSeCdId eq 'CPW_914_002'(절) \|\| result.detailSeCdId eq 'CPW_914_007'(편) \|\| result.detailSeCdId eq 'CPW_914_008'(관) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L113 |
| JSTL <c:if> | <c:if test="${not empty adrueList}"> | 데이터 존재 여부에 따른 표시 — not empty adrueList | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L121 |
| JSTL <c:if> | <c:if test="${not empty attlistList}"> | 데이터 존재 여부에 따른 표시 — not empty attlistList | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L135 |
| JSTL <c:if> | <c:if test="${result.detailSeCdId eq 'CPW_914_003'}"> | 업무 상태(코드)에 따른 표시 분기 — result.detailSeCdId eq 'CPW_914_003'(조) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L181 |
| JSTL <c:set> | <c:set var="grpArtclPu" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L16 |
| JSTL <c:set> | <c:set var="grpArtclJa" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L19 |
| JSTL <c:set> | <c:set var="grpArtclJu" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L22 |
| JSTL <c:set> | <c:set var="grpArtclGa" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L25 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T1'}"> | 조건부 표시 — provision.lrgSe eq 'T1' | 삼항 연산자/switch 렌더링 | L28 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T2'}"> | 조건부 표시 — provision.lrgSe eq 'T2' | 삼항 연산자/switch 렌더링 | L38 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T3'}"> | 조건부 표시 — provision.lrgSe eq 'T3' | 삼항 연산자/switch 렌더링 | L49 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T4'}"> | 조건부 표시 — provision.lrgSe eq 'T4' | 삼항 연산자/switch 렌더링 | L60 |
| JSTL <c:forEach> | <c:forEach items="${provisionList}" var="provision"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L14 |
| JSTL <c:forEach> | <c:forEach items="${regltnList}" var="result"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L108 |
| JSTL <c:forEach> | <c:forEach items="${adrueList}" var="result"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L125 |
| JSTL <c:forEach> | <c:forEach items="${attlistList}" var="result"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L139 |
| <spring:message> | 다국어 메시지 키 5건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form> | <form> | HTML 폼 제출 | React Hook Form + API 호출(DTO) | L4 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${mastr.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L100 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L214 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L90 |

화면 스크립트 함수: `fn_viewArtcl()` L226

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_03-001 | FN | -, - 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_040302_03-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_040302_03-003 | DT | 화면에서 사용하는 서버 요청 1건(/cplw/law/lawAllPopupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040302_03-004 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |

### 3.4 [CPW_040302_04] 법규 등록현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_04 / 법규 등록현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLawList.jsp (194 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cplw/law/list.do); CplwLawController.list → /cplw/law/list.do; CplwLawController.list → /cplw/law/search.do |
| 호출 파라미터 | lrgId |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대분류명, 중분류명, 법규구분, 제·개정구분, 공포/발령일, ~, 검색구분, 검색어, 조회 버튼 | 검색 조건 8개 · 조회 시 goAction/ajax 호출 | cplw/law/CplwLawList.jsp:L9-L64 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(10개 컬럼), 페이징 | 행 클릭: fn_view('${r.lrgId}','${r.lrgCdId}'); | cplw/law/CplwLawList.jsp:L74-L127 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cplw/law/CplwLawList.jsp:L129 |
| 버튼 영역 | 검색, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwLawList.jsp:L57-L67 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대분류명 | srchBestUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLawVO.srchBestUpperLrgCtgryId} | 공통코드 1(코드) | 검색 조건 · L13 |
| 2 | 중분류명 | srchUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLawVO.srchUpperLrgCtgryId} | 공통코드 2;${srchUpperLrgCtgryId}(코드) | 검색 조건 · L19 |
| 3 | 법규구분 | srchLrgCdId | 선택(콤보) | N | - | - | ${cplwLawVO.srchLrgCdId} | 공통코드 CPW_917(법규구분코드) | 검색 조건 · L26 |
| 4 | 제·개정구분 | srchReformCdId | 선택(콤보) | N | - | - | ${cplwLawVO.srchReformCdId} | 공통코드 CPW_912(제개정구분코드) | 검색 조건 · L30 |
| 5 | 공포/발령일 | srchPrmlgtDtBgnde | 날짜 | N | - | date | ${cplwLawVO.srchPrmlgtDtBgnde} | - | 검색 조건 · L34 |
| 6 | ~ | srchPrmlgtDtEndde | 날짜 | N | - | date | ${cplwLawVO.srchPrmlgtDtEndde} | - | 검색 조건 · L36 |
| 7 | 검색구분 | srchTy | 선택(콤보) | N | 법규명 | - | ${cplwLawVO.srchTy} | 고정 옵션 | 검색 조건 · L45 |
| 8 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cplwLawVO.srchWrd} | - | 검색 조건 · L53 |
| 9 | 번호 | index | 출력(그리드) | - | - | - | ${list[].index} | - | 목록 표 #1 L74 |
| 10 | 대분류 | bestUpperLrgCtgryNm | 출력(그리드) | - | - | - | ${list[].bestUpperLrgCtgryNm} | - | 목록 표 #1 L74 |
| 11 | 중분류 | upperLrgCtgryNm | 출력(그리드) | - | - | - | ${list[].upperLrgCtgryNm} | - | 목록 표 #1 L74 |
| 12 | 법규명 | lrgNm | 출력(그리드) | - | - | - | ${list[].lrgNm} | - | 목록 표 #1 L74 |
| 13 | 법규구분 | lrgCdNm | 출력(그리드) | - | - | - | ${list[].lrgCdNm} | - | 목록 표 #1 L74 |
| 14 | 공포일자/ 발령일자 | prmlgtDt | 출력(그리드) | - | - | - | ${list[].prmlgtDt} | - | 목록 표 #1 L74 |
| 15 | 공포번호/ 발령번호 | prmlgtNo | 출력(그리드) | - | - | - | ${list[].prmlgtNo} | - | 목록 표 #1 L74 |
| 16 | 제·개정구분 | reformNm | 출력(그리드) | - | - | - | ${list[].reformNm} | - | 목록 표 #1 L74 |
| 17 | 전문보기 | lrgId | 출력(그리드) | - | - | - | ${list[].lrgId} | - | 목록 표 #1 L74 |
| 18 | 상세보기 | incMenuTyCdId | 출력(그리드) | - | - | - | ${list[].incMenuTyCdId} | - | 목록 표 #1 L74 |
| 19 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cplw/law/search.do / goAction | 페이지 새로고침(목록 재조회) | cplw/law/CplwLawList.jsp:L57 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cplw/law/exceldown.do / goAction | 엑셀 파일 다운로드 | cplw/law/CplwLawList.jsp:L67 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 목록 조회 | form submit(POST) | /cplw/lrg/list.do / fn_view | 페이지 새로고침(목록 재조회) | cplw/law/CplwLawList.jsp:L74 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cplwLawVO.srchBestUpperLrgCtgryId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLawVO.srchBestUpperLrgCtgryId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| JSTL <c:if> | <c:if test="${incMenuVO.incMenuTyCdId eq 'COM_005_002'}"> | 업무 상태(코드)에 따른 표시 분기 — incMenuVO.incMenuTyCdId eq 'COM_005_002'(관리부서) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L117 |
| JSTL <c:if> | <c:if test="${incMenuVO.incMenuTyCdId eq 'COM_005_003'}"> | 업무 상태(코드)에 따른 표시 분기 — incMenuVO.incMenuTyCdId eq 'COM_005_003'(현업부서) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L120 |
| JSTL <c:set> | <c:set var="srchUpperLrgCtgryId" value="X"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L17 |
| JSTL <c:set> | <c:set var="srchUpperLrgCtgryId" value="${ cplwLawVO.srchBestUpperLrgCtgryId }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L18 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L105 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cplwLawVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lrgId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchBestUpperLrgCtgryId" queryKey="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" paramVal="1"> | 공통 조회(com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" /> + 참조 데이터 API | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchUpperLrgCtgryId" queryKey="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" paramVal="2;${srchUpperLrgCtgryId}"> | 공통 조회(com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" /> + 참조 데이터 API | L19 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchLrgCdId" queryKey="selectCodeList" paramVal="CPW_917"> | 공통코드 CPW_917(법규구분코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_917" /> + /api/codes/CPW_917 | L26 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchReformCdId" queryKey="selectCodeList" paramVal="CPW_912"> | 공통코드 CPW_912(제개정구분코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_912" /> + /api/codes/CPW_912 | L30 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L129 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${r.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L112 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L57 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L179 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L129 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L152 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L34 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L135 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L172 |

화면 스크립트 함수: `fn_view()` L141, `fn_lawAllPopupView()` L148, `fn_lawView()` L155, `fn_lawPopupView()` L160, `fn_clearOption()` L168, `fn_setLevelList()` L177

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cplw/law/exceldown.do) | 호출 | lrgId | 파일 다운로드 | React: Blob 다운로드 |
| CplwLrgList (/cplw/lrg/list.do) | 이동 | lrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLawView (/cplw/law/view.do) | 이동 | lrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 처리(ajaxSelectLevelList) (/cplw/lrgctgry/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_04-001 | FN | 검색 조건(대분류명, 중분류명, 법규구분, 제·개정구분, 공포/발령일, ~, 검색구분, 검색어)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040302_04-002 | FN | '검색 결과 총 n 건' 목록에 번호, 대분류, 중분류, 법규명, 법규구분, 공포일자/ 발령일자, 공포번호/ 발령번호, 제·개정구분, 전문보기, 상세보기 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040302_04-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/law/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040302_04-005 | FN | 목록 행 선택 시 '목록 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040302_04-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_040302_04-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040302_04-008 | DT | 화면에서 사용하는 서버 요청 9건(/cplw/law/list.do, /cplw/law/search.do, /cplw/law/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040302_04-009 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_040302_04-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040302_04-011 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.5 [CPW_040302_05] 법규 등록현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_05 / 법규 등록현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLawPopupView.jsp (56 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLawController.popupView → /cplw/law/popup/view.do |
| 호출 파라미터 | lrgId |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 | 항목 10개 | cplw/law/CplwLawPopupView.jsp:L8-L51 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/law/CplwLawPopupView.jsp:L46 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 법규ID | lrgNm | 표시(조회) | - | - | - | ${result.lrgNm} | - | 출력 · 표 #1 L8 |
| 2 | 법규ID | lrgIfId | 표시(조회) | - | - | - | ${result.lrgIfId} | - | 출력 · 표 #1 L8 |
| 3 | 제·개정구분 | reformNm | 표시(조회) | - | - | - | ${result.reformNm} | - | 출력 · 표 #1 L8 |
| 4 | 공포일자/발령일자 | prmlgtDt | 표시(조회) | - | - | date | ${result.prmlgtDt} | - | 출력 · 표 #1 L8 |
| 5 | 공포번호/발령번호 | prmlgtNo | 표시(조회) | - | - | - | ${result.prmlgtNo} | - | 출력 · 표 #1 L8 |
| 6 | 법규구분 | lrgCdNm | 표시(조회) | - | - | - | ${result.lrgCdNm} | - | 출력 · 표 #1 L8 |
| 7 | 소관부서명 | jrsdMiryfcNm | 표시(조회) | - | - | - | ${result.jrsdMiryfcNm} | - | 출력 · 표 #1 L8 |
| 8 | 시행일자 | opertnDt | 표시(조회) | - | - | date | ${result.opertnDt} | - | 출력 · 표 #1 L8 |
| 9 | 공포규정여부 | prmlgtLawAt | 표시(조회) | - | - | - | ${result.prmlgtLawAt} | - | 출력 · 표 #1 L8 |
| 10 | 사용여부 | useAt | 표시(조회) | - | - | - | ${result.useAt} | - | 출력 · 표 #1 L8 |
| 11 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |
| 12 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 10건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cplwLawVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lrgId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L46 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${result.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L23 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_05-001 | FN | 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_040302_05-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_040302_05-003 | DT | 화면에서 사용하는 서버 요청 2건(/cplw/law/popup/view.do, /file/fileList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-FN-CPW_040302_05-004 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.6 [CPW_040302_06] 법규 등록현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_06 / 법규 등록현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLawRegist.jsp (103 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CplwLawController.modify → /cplw/law/modify.do; CplwLawController.update → /cplw/law/update.do |
| 호출 파라미터 | lrgId, srchLrgCdId, srchLrgId, jrsdMiryfcCd, jrsdMiryfcNm |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 | 항목 10개 | cplw/law/CplwLawRegist.jsp:L13-L70 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cplw/law/CplwLawRegist.jsp:L62 |
| 버튼 영역 | 목록, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwLawRegist.jsp:L74-L75 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 법규ID | lrgNm | 표시(조회) | - | - | - | ${result.lrgNm} | - | 출력 · 표 #1 L13 |
| 2 | 법규ID | lrgIfId | 표시(조회) | - | - | - | ${result.lrgIfId} | - | 출력 · 표 #1 L13 |
| 3 | 제·개정구분 | reformNm | 표시(조회) | - | - | - | ${result.reformNm} | - | 출력 · 표 #1 L13 |
| 4 | 공포일자/발령일자 | prmlgtDt | 표시(조회) | - | - | date | ${result.prmlgtDt} | - | 출력 · 표 #1 L13 |
| 5 | 공포번호/발령번호 | prmlgtNo | 표시(조회) | - | - | - | ${result.prmlgtNo} | - | 출력 · 표 #1 L13 |
| 6 | 법규구분 | lrgCdNm | 표시(조회) | - | - | - | ${result.lrgCdNm} | - | 출력 · 표 #1 L13 |
| 7 | 소관부서명 | modifyDeptInfo | 텍스트(읽기전용) | N | - | - | ${cplwLawVO.modifyDeptInfo} | - | 입력 · 표 #1 L13 |
| 8 | 시행일자 | opertnDt | 표시(조회) | - | - | date | ${result.opertnDt} | - | 출력 · 표 #1 L13 |
| 9 | 공포규정여부 | prmlgtLawAt | 표시(조회) | - | - | - | ${result.prmlgtLawAt} | - | 출력 · 표 #1 L13 |
| 10 | 사용여부 | useAt | 표시(조회) | - | - | - | ${result.useAt} | - | 출력 · 표 #1 L13 |
| 11 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 12 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L6 |
| 13 | srchLrgCdId | srchLrgCdId | hidden | - | - | - | ${cplwLawVO.srchLrgCdId} | - | 화면 간 전달 값 · L7 |
| 14 | srchLrgId | srchLrgId | hidden | - | - | - | ${cplwLawVO.srchLrgId} | - | 화면 간 전달 값 · L8 |
| 15 | jrsdMiryfcCd | jrsdMiryfcCd | hidden | - | - | - | ${cplwLawVO.jrsdMiryfcCd} | - | 화면 간 전달 값 · L9 |
| 16 | jrsdMiryfcNm | jrsdMiryfcNm | hidden | - | - | - | ${cplwLawVO.jrsdMiryfcNm} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cplw/law/search.do / goSrchList | 화면 내 처리 | cplw/law/CplwLawRegist.jsp:L74 |
| 2 | 저장 | click | 수정 처리 | form submit(POST) | /cplw/law/update.do / fn_save | 처리 후 리다이렉트(PRG) | cplw/law/CplwLawRegist.jsp:L75, cplw/law/CplwLawRegist.jsp:L82 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${result.lrgCdId eq 'CPW_917_002'}"> | 업무 상태(코드)에 따른 표시 분기 — result.lrgCdId eq 'CPW_917_002' | 삼항 연산자/switch 렌더링 | L40 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cplwLawVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 5건 (lrgId, srchLrgCdId, srchLrgId, jrsdMiryfcCd, jrsdMiryfcNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L62 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${result.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L28 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L86 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L62 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L85 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L41 |

화면 스크립트 함수: `fn_save()` L82, `fn_setJrsdMiryfcInfo()` L91, `fn_removeSpan()` L97

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLawList (/cplw/law/search.do) | 이동 | lrgId, srchLrgCdId, srchLrgId, jrsdMiryfcCd, jrsdMiryfcNm | 페이지 이동(form submit) | React: navigate(route, state) |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxNum, pfileMaxSize, pfileAllowExtsn | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_06-001 | FN | 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_06-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040302_06-003 | FN | [저장] 기능을 제공해야 한다 — 수정 처리 (/cplw/law/update.do). | 유지 | 상 | ④-2 |
| REQ-DT-CPW_040302_06-004 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/law/modify.do, /cplw/law/update.do, /file/fileUpload.do, /cplw/law/search.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040302_06-005 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040302_06-006 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.7 [CPW_040302_07] 법규 등록현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_07 / 법규 등록현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLawView.jsp (63 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLawController.view → /cplw/law/view.do |
| 호출 파라미터 | lrgId |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 | 항목 10개 | cplw/law/CplwLawView.jsp:L8-L51 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/law/CplwLawView.jsp:L46 |
| 버튼 영역 | 목록, 수정 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwLawView.jsp:L56-L57 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 법규ID | lrgNm | 표시(조회) | - | - | - | ${result.lrgNm} | - | 출력 · 표 #1 L8 |
| 2 | 법규ID | lrgIfId | 표시(조회) | - | - | - | ${result.lrgIfId} | - | 출력 · 표 #1 L8 |
| 3 | 제·개정구분 | reformNm | 표시(조회) | - | - | - | ${result.reformNm} | - | 출력 · 표 #1 L8 |
| 4 | 공포일자/발령일자 | prmlgtDt | 표시(조회) | - | - | date | ${result.prmlgtDt} | - | 출력 · 표 #1 L8 |
| 5 | 공포번호/발령번호 | prmlgtNo | 표시(조회) | - | - | - | ${result.prmlgtNo} | - | 출력 · 표 #1 L8 |
| 6 | 법규구분 | lrgCdNm | 표시(조회) | - | - | - | ${result.lrgCdNm} | - | 출력 · 표 #1 L8 |
| 7 | 소관부서명 | jrsdMiryfcNm | 표시(조회) | - | - | - | ${result.jrsdMiryfcNm} | - | 출력 · 표 #1 L8 |
| 8 | 시행일자 | opertnDt | 표시(조회) | - | - | date | ${result.opertnDt} | - | 출력 · 표 #1 L8 |
| 9 | 공포규정여부 | prmlgtLawAt | 표시(조회) | - | - | - | ${result.prmlgtLawAt} | - | 출력 · 표 #1 L8 |
| 10 | 사용여부 | useAt | 표시(조회) | - | - | - | ${result.useAt} | - | 출력 · 표 #1 L8 |
| 11 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |
| 12 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cplw/law/search.do / goSrchList | 화면 내 처리 | cplw/law/CplwLawView.jsp:L56 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/law/modify.do / goAction | 페이지 이동(새로고침) | cplw/law/CplwLawView.jsp:L57 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cplwLawVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lrgId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L46 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${result.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L23 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L57 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLawList (/cplw/law/search.do) | 이동 | lrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLawRegist (/cplw/law/modify.do) | 이동 | lrgId | 페이지 이동(form submit) | React: navigate(route, state) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_07-001 | FN | 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_07-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040302_07-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/law/modify.do). | 유지 | 상 | ④-2 |
| REQ-DT-CPW_040302_07-004 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/law/view.do, /file/fileList.do, /cplw/law/search.do, /cplw/law/modify.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040302_07-005 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040302_07-006 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.8 [CPW_040302_08] 법규 등록현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_08 / 법규 등록현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLrgList.jsp (114 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CplwLrgController.list → /cplw/lrg/list.do; CplwLrgController.list → /cplw/lrg/search.do |
| 호출 파라미터 | lrgId, srchLrgId, provsId |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 장, 조, 법규내용, 법규구분, 규정, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cplw/law/CplwLrgList.jsp:L15-L48 |
| 목록 영역 — 검색 결과 [] --%> | 그리드(4개 컬럼), 페이징 | 행 클릭: fn_view('${r.provsId}'); | cplw/law/CplwLrgList.jsp:L58-L86 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cplw/law/CplwLrgList.jsp:L88 |
| 버튼 영역 | 검색, 목록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwLrgList.jsp:L27-L52 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 장 | srchArtclJangNo | 텍스트 | N | - | - | ${cplwLawVO.srchArtclJangNo} | - | 검색 조건 · L18 |
| 2 | 조 | srchArtclJoNo | 텍스트 | N | - | - | ${cplwLawVO.srchArtclJoNo} | - | 검색 조건 · L20 |
| 3 | 법규내용 | srchProvsCn | 텍스트 | N | - | - | ${cplwLawVO.srchProvsCn} | - | 검색 조건 · L25 |
| 4 | 법규구분 | srchLrgCdId | 선택(콤보) | N | - | - | ${cplwLawVO.srchLrgCdId} | 공통코드 CPW_917(법규구분코드) | 검색 조건 · L33 |
| 5 | 규정 | srchLrgId | 선택(콤보) | N | - | - | ${cplwLawVO.srchLrgId} | - | 검색 조건 · L37 |
| 6 | 번호 | pageSnDesc | 출력(그리드) | - | - | - | ${list[].pageSnDesc} | - | 목록 표 #1 L58 |
| 7 | 법규명 | lrgNm | 출력(그리드) | - | - | - | ${list[].lrgNm} | - | 목록 표 #1 L58 |
| 8 | 조항번호 | artclInfo | 출력(그리드) | - | - | - | ${list[].artclInfo} | - | 목록 표 #1 L58 |
| 9 | 법규내용 | provsCn | 출력(그리드) | - | - | - | ${list[].provsCn} | - | 목록 표 #1 L58 |
| 10 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L8 |
| 11 | srchLrgId | srchLrgId | hidden | - | - | - | ${cplwLawVO.srchLrgId} | - | 화면 간 전달 값 · L9 |
| 12 | provsId | provsId | hidden | - | - | - | ${cplwLawVO.provsId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cplw/lrg/search.do / fn_search | 페이지 새로고침(목록 재조회) | cplw/law/CplwLrgList.jsp:L27, cplw/law/CplwLrgList.jsp:L106 |
| 2 | 검색 | click | 목록 조회 | form submit(POST) | /cplw/lrg/search.do / fn_search | 페이지 새로고침(목록 재조회) | cplw/law/CplwLrgList.jsp:L44, cplw/law/CplwLrgList.jsp:L106 |
| 3 | 목록 | click | 목록 조회 | 스크립트 처리 | /cplw/law/search.do / goSrchList | 화면 내 처리 | cplw/law/CplwLrgList.jsp:L51 |
| 4 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cplw/lrg/exceldown.do / goAction | 엑셀 파일 다운로드 | cplw/law/CplwLrgList.jsp:L52 |
| 5 | 목록 행(표 #1) | click | 행 선택 → 처리(lrgPopupView) | 스크립트 처리(URL 참조) | /cplw/lrg/lrgPopupView.do / fn_view | 화면 내 처리 | cplw/law/CplwLrgList.jsp:L58 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cplwLawVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 3건 (lrgId, srchLrgId, provsId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchLrgCdId" queryKey="selectCodeList" paramVal="CPW_917"> | 공통코드 CPW_917(법규구분코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_917" /> + /api/codes/CPW_917 | L33 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L88 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLawVO" staticJavascript="false" xhtml="true" cdata="fa | Commons Validator 클라이언트 검증 스크립트 생성(cplwLawVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L52 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L88 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L103 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L94 |

화면 스크립트 함수: `fn_view()` L98, `fn_search()` L106

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLawList (/cplw/law/search.do) | 이동 | lrgId, srchLrgId, provsId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cplw/lrg/exceldown.do) | 호출 | lrgId, srchLrgId, provsId | 파일 다운로드 | React: Blob 다운로드 |
| CplwLrgPopupView (/cplw/lrg/lrgPopupView.do) | 이동 | lrgId, srchLrgId, provsId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_08-001 | FN | 검색 조건(장, 조, 법규내용, 법규구분, 규정)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040302_08-002 | FN | '검색 결과 [] --%>' 목록에 번호, 법규명, 조항번호, 법규내용 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_08-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrg/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040302_08-004 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrg/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040302_08-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_040302_08-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/lrg/exceldown.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_040302_08-007 | FN | 목록 행 선택 시 '처리(lrgPopupView)' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-CPW_040302_08-008 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_040302_08-009 | DT | 화면에서 사용하는 서버 요청 6건(/cplw/lrg/list.do, /cplw/lrg/search.do, /cplw/law/search.do, /cplw/lrg/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040302_08-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 목록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040302_08-011 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.9 [CPW_040302_09] 법규 등록현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040302_09 / 법규 등록현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/law/CplwLrgPopupView.jsp (219 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgController.selectLawAllViewPopup → /cplw/lrg/lrgPopupView.do |
| 호출 파라미터 | provsId, lrgId, lrgProvsIdArr, lrgIdArr, provsIdArr, addFlag |
| 화면 목적 | 관리부서 담당자가 법규 등록현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cplw/law/CplwLrgPopupView.jsp:L82-L100 |
| 목록 영역 — 표 #3 | 그리드(3개 컬럼) | - | cplw/law/CplwLrgPopupView.jsp:L105-L121 |
| 목록 영역 — 표 #4 | 그리드(2개 컬럼) | - | cplw/law/CplwLrgPopupView.jsp:L128-L141 |
| 목록 영역 — 표 #5 | 그리드(4개 컬럼) | - | cplw/law/CplwLrgPopupView.jsp:L146-L162 |
| 입력/표시 영역 — 표 #1 | 법규구분, 법규명, 조항번호, 법규제목, 제·개정유형, 시행일자, 변경여부, 법규내용, 참고, 벌칙 | 항목 10개 | cplw/law/CplwLrgPopupView.jsp:L9-L65 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/law/CplwLrgPopupView.jsp:L79 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpw.std.ty | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L82 |
| 2 | cpw.std.section | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L82 |
| 3 | cpw.std.chckIem | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L82 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L82 |
| 5 | cpw.std.ty | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L105 |
| 6 | cpw.std.section | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L105 |
| 7 | cpw.std.chckIem | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L105 |
| 8 | 번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L128 |
| 9 | sgc.ocf.list.ocfNm | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L128 |
| 10 | 법규구분 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L146 |
| 11 | 조항번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L146 |
| 12 | 법규내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L146 |
| 13 | 벌칙 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L146 |
| 14 | 법규구분 | lrgCdNm | 표시(조회) | - | - | - | ${result.lrgCdNm} | - | 출력 · 표 #1 L9 |
| 15 | 법규명 | lrgNm | 표시(조회) | - | - | - | ${result.lrgNm} | - | 출력 · 표 #1 L9 |
| 16 | 조항번호 | artclInfo | 표시(조회) | - | - | - | ${result.artclInfo} | - | 출력 · 표 #1 L9 |
| 17 | 법규제목 | provsSj | 표시(조회) | - | - | - | ${result.provsSj} | - | 출력 · 표 #1 L9 |
| 18 | 제·개정유형 | provsReformNm | 표시(조회) | - | - | - | ${result.provsReformNm} | - | 출력 · 표 #1 L9 |
| 19 | 시행일자 | provsOpertnDt | 표시(조회) | - | - | date | ${result.provsOpertnDt} | - | 출력 · 표 #1 L9 |
| 20 | 변경여부 | changeAt | 표시(조회) | - | - | - | ${result.changeAt} | - | 출력 · 표 #1 L9 |
| 21 | 법규내용 | provsCn | 표시(조회) | - | - | - | ${result.provsCn} | - | 출력 · 표 #1 L9 |
| 22 | 참고 | referDta | 표시(조회) | - | - | - | ${result.referDta} | - | 출력 · 표 #1 L9 |
| 23 | 벌칙 | penlclsCn | 표시(조회) | - | - | - | ${result.penlclsCn} | - | 출력 · 표 #1 L9 |
| 24 | provsId | provsId | hidden | - | - | - | ${cplwLawVO.provsId} | - | 화면 간 전달 값 · L6 |
| 25 | lrgId | lrgId | hidden | - | - | - | ${cplwLawVO.lrgId} | - | 화면 간 전달 값 · L7 |
| 26 | lrgProvsIdArr | lrgProvsIdArr | hidden | - | - | - | ${cplwLawVO.lrgProvsIdArr} | - | 화면 간 전달 값 · L208 |
| 27 | lrgIdArr | lrgIdArr | hidden | - | - | - | ${cplwLawVO.lrgIdArr} | - | 화면 간 전달 값 · L208 |
| 28 | provsIdArr | provsIdArr | hidden | - | - | - | ${cplwLawVO.provsIdArr} | - | 화면 간 전달 값 · L208 |
| 29 | addFlag | addFlag | hidden | - | - | - | ${cplwLawVO.addFlag} | - | 화면 간 전달 값 · L208 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_lawStdSave() | 화면 내 처리 | cplw/law/CplwLrgPopupView.jsp:L79 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty result.provsSj}"> | 데이터 존재 여부에 따른 표시 — !empty result.provsSj | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${!empty result.provsReformNm}"> | 데이터 존재 여부에 따른 표시 — !empty result.provsReformNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L39 |
| JSTL <c:if> | <c:if test="${!empty result.penlclsCn}"> | 데이터 존재 여부에 따른 표시 — !empty result.penlclsCn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L59 |
| JSTL <c:if> | <c:if test="${cplwLawVO.viewChk eq 'Y'}"> | 조건부 표시 — cplwLawVO.viewChk eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L76 |
| JSTL <c:if> | <c:if test="${cplwLawVO.viewChk eq 'N'}"> | 조건부 표시 — cplwLawVO.viewChk eq 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L103 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cplwLawVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 6건 (provsId, lrgId, lrgProvsIdArr, lrgIdArr, provsIdArr, addFlag) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${result.provsOpertnDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L47 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L197 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L177 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L207 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L69 |

화면 스크립트 함수: `fn_setLaw()` L190

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxLawLawList) (/cplw/law/ajaxLawLawList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040302_09-001 | FN | '표 #2' 목록에 cpw.std.ty, cpw.std.section, cpw.std.chckIem, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_040302_09-002 | FN | '표 #3' 목록에 cpw.std.ty, cpw.std.section, cpw.std.chckIem 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_040302_09-003 | FN | '표 #4' 목록에 번호, sgc.ocf.list.ocfNm 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_040302_09-004 | FN | '표 #5' 목록에 법규구분, 조항번호, 법규내용, 벌칙 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPW_040302_09-005 | FN | 법규구분, 법규명, 조항번호, 법규제목, 제·개정유형, 시행일자, 변경여부, 법규내용, 참고, 벌칙 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040302_09-006 | FN | [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-UI-CPW_040302_09-007 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_040302_09-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040302_09-009 | DT | 화면에서 사용하는 서버 요청 2건(/cplw/lrg/lrgPopupView.do, /cplw/law/ajaxLawLawList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040302_09-010 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_040302_01 | /cplw/law/findLaw/list.do | POST | 화면 진입(GET/POST) | srchLrgCdId, srchLrgNm | ModelAndView → CplwFindLawPopup | CplwLawController.findLawList | 목록 조회 |
| 2 | CPW_040302_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 3 | CPW_040302_01 | /cplw/law/ajaxLawList.do | POST | Ajax form submit(동기, JSON) | srchLrgCdId, srchLrgNm | JSON {resultCd, message, ...} | CplwLawController.ajaxLawList | 비동기 처리(ajaxLawList) |
| 4 | CPW_040302_02 | /cplw/law/findProvs/list.do | POST | 화면 진입(GET/POST) | srchLrgCdId, srchLrgId, srchArtclJangNo, srchArtclJoNo, srchProvsCn | ModelAndView → CplwFindProvsPopup | CplwLawController.findProvsList | 목록 조회 |
| 5 | CPW_040302_02 | /cplw/law/findProvs/search.do | POST | 화면 진입(GET/POST) | srchLrgCdId, srchLrgId, srchArtclJangNo, srchArtclJoNo, srchProvsCn | ModelAndView → CplwFindProvsPopup | CplwLawController.findProvsList | 목록 조회 |
| 6 | CPW_040302_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 7 | CPW_040302_02 | /cplw/law/ajaxProvsList.do | POST | Ajax form submit(동기, JSON) | srchLrgCdId, srchLrgId, srchArtclJangNo, srchArtclJoNo, srchProvsCn | JSON {resultCd, message, ...} | CplwLawController.ajaxProvsList | 비동기 처리(ajaxProvsList) |
| 8 | CPW_040302_02 | /cplw/law/ajaxLrgInfoList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLawController.ajaxLrgInfoList | 비동기 처리(ajaxLrgInfoList) |
| 9 | CPW_040302_03 | /cplw/law/lawAllPopupView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |
| 10 | CPW_040302_04 | /cplw/law/list.do | POST | 화면 진입(GET/POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchReformCdId, srchPrmlgtDtBgnde, srchPrmlgtDtEndde, srchTy, srchWrd | ModelAndView → CplwLawList | CplwLawController.list | 목록 조회 |
| 11 | CPW_040302_04 | /cplw/law/search.do | POST | 화면 진입(GET/POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchReformCdId, srchPrmlgtDtBgnde, srchPrmlgtDtEndde, srchTy, srchWrd | ModelAndView → CplwLawList | CplwLawController.list | 목록 조회 |
| 12 | CPW_040302_04 | /cplw/law/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CplwLawController.exceldown | 엑셀 다운로드 |
| 13 | CPW_040302_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 14 | CPW_040302_04 | /cplw/lrg/list.do | POST | form submit(POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchReformCdId, srchPrmlgtDtBgnde, srchPrmlgtDtEndde, srchTy, srchWrd | ModelAndView → CplwLrgList | CplwLrgController.list | 목록 조회 |
| 15 | CPW_040302_04 | /cplw/law/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchReformCdId, srchPrmlgtDtBgnde, srchPrmlgtDtEndde, srchTy, srchWrd | ModelAndView → CplwLawAllPopupView | CplwLawController.selectLawAllViewPopup | 처리(lawAllPopupView) |
| 16 | CPW_040302_04 | /cplw/law/view.do | POST | form submit(POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchReformCdId, srchPrmlgtDtBgnde, srchPrmlgtDtEndde, srchTy, srchWrd | ModelAndView → CplwLawView | CplwLawController.view | 상세 조회 |
| 17 | CPW_040302_04 | /cplw/law/popup/view.do | POST | 스크립트 처리(URL 참조) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchReformCdId, srchPrmlgtDtBgnde, srchPrmlgtDtEndde, srchTy, srchWrd | ModelAndView → CplwLawPopupView | CplwLawController.popupView | 팝업 상세 조회 |
| 18 | CPW_040302_04 | /cplw/lrgctgry/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLrgCtgryController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 19 | CPW_040302_05 | /cplw/law/popup/view.do | POST | 화면 진입(GET/POST) | lrgNm, lrgIfId, reformNm, prmlgtDt, prmlgtNo, lrgCdNm, jrsdMiryfcNm, opertnDt 외 3 | ModelAndView → CplwLawPopupView | CplwLawController.popupView | 팝업 상세 조회 |
| 20 | CPW_040302_05 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 21 | CPW_040302_06 | /cplw/law/modify.do | POST | 화면 진입(GET/POST) | lrgNm, lrgIfId, reformNm, prmlgtDt, prmlgtNo, lrgCdNm, modifyDeptInfo, opertnDt 외 3 | ModelAndView → CplwLawRegist | CplwLawController.modify | 수정 화면 |
| 22 | CPW_040302_06 | /cplw/law/update.do | POST | 화면 진입(GET/POST) | lrgNm, lrgIfId, reformNm, prmlgtDt, prmlgtNo, lrgCdNm, modifyDeptInfo, opertnDt 외 3 | ModelAndView → CplwLawRegist | CplwLawController.update | 수정 처리 |
| 23 | CPW_040302_06 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 24 | CPW_040302_06 | /cplw/law/search.do | POST | 스크립트 처리 | - | ModelAndView → CplwLawList | CplwLawController.list | 목록 조회 |
| 25 | CPW_040302_07 | /cplw/law/view.do | POST | 화면 진입(GET/POST) | lrgNm, lrgIfId, reformNm, prmlgtDt, prmlgtNo, lrgCdNm, jrsdMiryfcNm, opertnDt 외 3 | ModelAndView → CplwLawView | CplwLawController.view | 상세 조회 |
| 26 | CPW_040302_07 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 27 | CPW_040302_07 | /cplw/law/search.do | POST | 스크립트 처리 | - | ModelAndView → CplwLawList | CplwLawController.list | 목록 조회 |
| 28 | CPW_040302_07 | /cplw/law/modify.do | POST | form submit(POST) | lrgNm, lrgIfId, reformNm, prmlgtDt, prmlgtNo, lrgCdNm, jrsdMiryfcNm, opertnDt 외 3 | ModelAndView → CplwLawRegist | CplwLawController.modify | 수정 화면 |
| 29 | CPW_040302_08 | /cplw/lrg/list.do | POST | 화면 진입(GET/POST) | srchArtclJangNo, srchArtclJoNo, srchProvsCn, srchLrgCdId, srchLrgId | ModelAndView → CplwLrgList | CplwLrgController.list | 목록 조회 |
| 30 | CPW_040302_08 | /cplw/lrg/search.do | POST | 화면 진입(GET/POST) | srchArtclJangNo, srchArtclJoNo, srchProvsCn, srchLrgCdId, srchLrgId | ModelAndView → CplwLrgList | CplwLrgController.list | 목록 조회 |
| 31 | CPW_040302_08 | /cplw/law/search.do | POST | 스크립트 처리 | - | ModelAndView → CplwLawList | CplwLawController.list | 목록 조회 |
| 32 | CPW_040302_08 | /cplw/lrg/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CplwLrgController.exceldown | 엑셀 다운로드 |
| 33 | CPW_040302_08 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 34 | CPW_040302_08 | /cplw/lrg/lrgPopupView.do | POST | 스크립트 처리(URL 참조) | srchArtclJangNo, srchArtclJoNo, srchProvsCn, srchLrgCdId, srchLrgId | ModelAndView → CplwLrgPopupView | CplwLrgController.selectLawAllViewPopup | 처리(lrgPopupView) |
| 35 | CPW_040302_09 | /cplw/lrg/lrgPopupView.do | POST | 화면 진입(GET/POST) | lrgCdNm, lrgNm, artclInfo, provsSj, provsReformNm, provsOpertnDt, changeAt, provsCn 외 2 | ModelAndView → CplwLrgPopupView | CplwLrgController.selectLawAllViewPopup | 처리(lrgPopupView) |
| 36 | CPW_040302_09 | /cplw/law/ajaxLawLawList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLawController.ajaxLawLawList | 비동기 처리(ajaxLawLawList) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_040302_01 | list | /api/cplw/law | GET | ?srchLrgCdId&srchLrgNm&pageNo&pageSize&sort | { items: [lrgId, lrgCdNm, lrgId, lrgId], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_040302_01 | /cplw/law/ajaxLawList.do | /api/cplw/law/lawList | POST | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_02 | list | /api/cplw/law | GET | ?srchLrgCdId&srchLrgId&srchArtclJangNo&srchArtclJoNo&srchProvsCn&pageNo&pageSize&sort | { items: [lrgId, lrgNm, artclInfo, lrgId, penlclsCn, lrgId], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_040302_02 | /cplw/law/ajaxProvsList.do | /api/cplw/law/provsList | POST | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_02 | /cplw/law/ajaxLrgInfoList.do | /api/cplw/law/lrgInfoList | POST | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_03 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | GET | - | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | list | /api/cplw/law | GET | ?srchBestUpperLrgCtgryId&srchUpperLrgCtgryId&srchLrgCdId&srchReformCdId&srchPrmlgtDtBgnde&srchPrmlgtDtEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [index, bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, lrgCdNm, prmlgtDt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | /cplw/law/exceldown.do | /api/cplw/law/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | /cplw/lrg/list.do | /api/cplw/lrg | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | /cplw/law/lawAllPopupView.do | /api/cplw/law/lawAllPopupView | POST | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | /cplw/law/view.do | /api/cplw/law/{lrgId} | GET | path: lrgId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | /cplw/law/popup/view.do | /api/cplw/law/popup/{lrgId} | GET | path: lrgId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_04 | /cplw/lrgctgry/ajaxSelectLevelList.do | /api/cplw/lrgctgry/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_05 | cplwLawVO | /api/cplw/law/popup/{lrgId} | GET | path: lrgId | { cplwLawVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_06 | cplwLawVO | /api/cplw/law/{lrgId} | GET | path: lrgId | { cplwLawVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_06 | /cplw/law/search.do | /api/cplw/law | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_07 | cplwLawVO | /api/cplw/law/{lrgId} | GET | path: lrgId | { cplwLawVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_07 | /cplw/law/search.do | /api/cplw/law | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_08 | list | /api/cplw/lrg | GET | ?srchArtclJangNo&srchArtclJoNo&srchProvsCn&srchLrgCdId&srchLrgId&pageNo&pageSize&sort | { items: [pageSnDesc, lrgNm, artclInfo, provsCn], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_040302_08 | /cplw/law/search.do | /api/cplw/law | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_08 | /cplw/lrg/exceldown.do | /api/cplw/lrg/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_08 | /cplw/lrg/lrgPopupView.do | /api/cplw/lrg/lrgPopupView | POST | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_09 | cplwLawVO | /api/cplw/lrg/lrgPopupView | GET | - | { cplwLawVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040302_09 | /cplw/law/ajaxLawLawList.do | /api/cplw/law/lawLawList | POST | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_917 | 법규구분코드 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_917 | React Query, 세션 동안 유지 |
| CPW_914 | 세부구분코드 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_914 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_917 | 법규구분코드 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_917 (상태 판단은 API 응답 플래그 권장) | React Query |
| com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList / 1 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) | /api/ref/com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList / 2;${srchUpperLrgCtgryId} | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) | /api/ref/com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| CPW_912 | 제개정구분코드 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_912 | React Query, 세션 동안 유지 |
| COM_005 | 메뉴 타입 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_005 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_040302_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_040302_05 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_040302_06 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_040302_07 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_040302_08 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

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

| 테이블 | 설명 | CPW_040302_01 | CPW_040302_02 | CPW_040302_03 | CPW_040302_04 | CPW_040302_05 | CPW_040302_06 | CPW_040302_07 | CPW_040302_08 | CPW_040302_09 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R | R | R | R | R |  |
| TB_CPLW_LRG | 법규기본 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPLW_LRG_ADRUE | 부칙기본 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPLW_LRG_ADRUE_HIST | 부칙이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |
| TB_CPLW_LRG_ADRUE_INPUT | 부칙입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |
| TB_CPLW_LRG_ATTLIST | 별표기본 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPLW_LRG_ATTLIST_HIST | 별표이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |
| TB_CPLW_LRG_ATTLIST_INPUT | 별표입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |
| TB_CPLW_LRG_CTGRY | 법규 카테고리 | R | R | R | R | R | R | R | R | R |  |
| TB_CPLW_LRG_HIST | 법규이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |
| TB_CPLW_LRG_IF | 법규코드 | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U |  |
| TB_CPLW_LRG_IF_RESULT | 법규 연계 결과 | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |
| TB_CPLW_LRG_INPUT | 법규입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |
| TB_CPLW_LRG_PROVS | 조문기본 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPLW_LRG_PROVS_HIST | 조문이력 | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U |  |
| TB_CPLW_LRG_PROVS_INPUT | 조문입력 | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U |  |
| TB_CPLW_LRG_REFORM | 개정문기본 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPLW_LRG_REFORM_HIST | 개정문이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |
| TB_CPLW_LRG_REFORM_INPUT | 개정문입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |
| TB_CPLW_LRG_XML | 법규XML | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_040302_01 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_01 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_02 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_02 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_03 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_03 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_04 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_04 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_05 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_05 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_06 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_06 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_07 | CplwLawController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_07 | CplwLawController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_08 | CplwLrgController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_08 | CplwLrgController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040302_09 | CplwLrgController | CplwLawServiceImpl | CplwLawMapper | cplw/law/CplwLawMapper.xml |
| CPW_040302_09 | CplwLrgController | CplwLawServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cplw/law | GET | CplwLawController.findLawList → CplwLawServiceImpl → CplwLawMapper | ?srchLrgCdId&srchLrgNm&pageNo&pageSize&sort | { items: [lrgId, lrgCdNm, lrgId, lrgId], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lawList | POST | CplwLawController.ajaxLawList → CplwLawServiceImpl → CplwLawMapper | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/provsList | POST | CplwLawController.ajaxProvsList → CplwLawServiceImpl → CplwLawMapper | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lrgInfoList | POST | CplwLawController.ajaxLrgInfoList → CplwLawServiceImpl → CplwLawMapper | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lawAllPopupView | GET | CplwLawController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | - | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/excel | GET | CplwLawController.exceldown → CplwLawServiceImpl → CplwLawMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrg | GET | CplwLrgController.list → CplwLawServiceImpl → CplwLawMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lawAllPopupView | POST | CplwLawController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/{lrgId} | GET | CplwLawController.view → CplwLawServiceImpl → CplwLawMapper | path: lrgId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/popup/{lrgId} | GET | CplwLawController.popupView → CplwLawServiceImpl → CplwLawMapper | path: lrgId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgctgry/selectLevelList | GET | CplwLrgCtgryController.ajaxSelectLevelList → CplwLrgCtgryServiceImpl → CplwLrgCtgryMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrg/excel | GET | CplwLrgController.exceldown → CplwLawServiceImpl → CplwLawMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrg/lrgPopupView | POST | CplwLrgController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrg/lrgPopupView | GET | CplwLrgController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | - | { cplwLawVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/law/lawLawList | POST | CplwLawController.ajaxLawLawList → CplwLawServiceImpl → CplwLawMapper | body: CplwLawVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_040302_09 | 조건부 표시: cplwLawVO.viewChk eq 'Y' 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/law/CplwLrgPopupView.jsp:L79 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 규정(srchLrgId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLawVO) | Zod 스키마 + 서버 @Valid | validator/cplw/law/CplwLaw.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 서버 | 법규 (cpw.lrg.law) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-002 | 서버 | 기본정보 (cpw.lrg.master) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-003 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 대분류 (cpw.lrg.bestUpperLrgCtgryId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 중분류 (cpw.lrg.upperLrgCtgryId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 법규명 (cpw.lrg.lrgNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 법규구분 (cpw.lrg.lrgCdNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 공포일자/발령일자 (cpw.lrg.prmlgtDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 공포번호/발령번호 (cpw.lrg.prmlgtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 제·개정구분 (cpw.lrg.reformNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 법규 목록 (cpw.lrg.info.list) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 전문보기 (cpw.lrg.allDocView) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 법규 (cpw.lrg) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 선택 (common.choose) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 규정조항조회 (cpw.lrg.artclSearch) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 조항번호 (cpw.lrg.artclNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 법규내용 (cpw.lrg.lrgCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 사용여부 (common.useAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 법규 등록현황 목록 (/cplw/law/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040302_01 |
| 법규 등록현황 검색 (/cplw/law/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040302_02 |
| 법규 등록현황 법규 목록 (/cplw/lrg/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040302_03 |
| 법규 등록현황 법규 검색 (/cplw/lrg/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040302_04 |
| 법규 등록현황 법규 엑셀다운로드 (/cplw/lrg/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_040302_05 |
| 법규 등록현황 엑셀다운로드 (/cplw/law/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_040302_06 |
| 법규 등록현황 상세조회 (/cplw/law/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040302_07 |
| 법규 등록현황 수정화면 (/cplw/law/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040302_08 |
| 법규 등록현황 법규 상세조회 (/cplw/lrg/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040302_09 |
| 엑셀업로드 화면 (/excel/upload.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀업로드(COM_020_008) | TB_COSY_RSC COM_000001_11 |
| 엑셀업로드 처리 (/excel/ajaxUploadSave.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_000001_12 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 115곳, 태그 본문 EL 직접 출력 12곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: lrgId, lrgNm, lrgCdNm, provsId, artclInfo, provsCn, penlclsCn, srchLrgCdId, srchLrgId, jrsdMiryfcCd, jrsdMiryfcNm, lrgProvsIdArr, lrgIdArr, provsIdArr, addFlag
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
| CPW_040302_01 | /cplw/law/findLaw/list.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040302_02 | /cplw/law/findProvs/list.do, /cplw/law/findProvs/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040302_03 | /cplw/law/lawAllPopupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040302_04 | /cplw/law/list.do, /cplw/law/search.do | /cplw/law | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040302_05 | /cplw/law/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040302_06 | /cplw/law/modify.do, /cplw/law/update.do | /cplw/law/new , /cplw/law/:lrgId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040302_07 | /cplw/law/view.do | /cplw/law/:lrgId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040302_08 | /cplw/lrg/list.do, /cplw/lrg/search.do | /cplw/lrg | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040302_09 | /cplw/lrg/lrgPopupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_040302_01, CPW_040302_02, CPW_040302_04, CPW_040302_08 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_040302_01, CPW_040302_02, CPW_040302_04, CPW_040302_08, CPW_040302_09 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_040302_01, CPW_040302_02, CPW_040302_04, CPW_040302_08 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_040302_01, CPW_040302_02, CPW_040302_04, CPW_040302_06, CPW_040302_07, CPW_040302_08, CPW_040302_09 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_040302_01, CPW_040302_02, CPW_040302_04, CPW_040302_08 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_040302_01, CPW_040302_02, CPW_040302_03, CPW_040302_05, CPW_040302_09 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPW_040302_06 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_040302_06 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_040302_05, CPW_040302_07 |  |
| 업무 | <CplwFindLawPopup /> | cplw/law/CplwFindLawPopup.jsp | CPW_040302_01 | 팝업 |
| 업무 | <CplwFindProvsPopup /> | cplw/law/CplwFindProvsPopup.jsp | CPW_040302_02 | 팝업 |
| 업무 | <CplwLawAllPopupView /> | cplw/law/CplwLawAllPopupView.jsp | CPW_040302_03 | 팝업 |
| 업무 | <CplwLawList /> | cplw/law/CplwLawList.jsp | CPW_040302_04 | 목록 |
| 업무 | <CplwLawPopupView /> | cplw/law/CplwLawPopupView.jsp | CPW_040302_05 | 팝업 |
| 업무 | <CplwLawRegist /> | cplw/law/CplwLawRegist.jsp | CPW_040302_06 | 등록·수정 |
| 업무 | <CplwLawView /> | cplw/law/CplwLawView.jsp | CPW_040302_07 | 상세 |
| 업무 | <CplwLrgList /> | cplw/law/CplwLrgList.jsp | CPW_040302_08 | 목록 |
| 업무 | <CplwLrgPopupView /> | cplw/law/CplwLrgPopupView.jsp | CPW_040302_09 | 팝업 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_040302_04, CPW_040302_08 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_040302_04, CPW_040302_08 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_040302_01, CPW_040302_02, CPW_040302_03, CPW_040302_05, CPW_040302_09 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_040302_01, CPW_040302_02, CPW_040302_04, CPW_040302_09 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |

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
| RSK-006 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_040302_01, CPW_040302_02, CPW_040302_03, CPW_040302_04, CPW_040302_05, CPW_040302_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_040302_01 | REQ-FN-CPW_040302_01-001 — 검색 조건(법규구분, 법규명)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_01 | REQ-FN-CPW_040302_01-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 법규구분, 법규명 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_01 | REQ-FN-CPW_040302_01-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_01 | REQ-FN-CPW_040302_01-004 — [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxLawList) (/cplw/law/ajaxLawList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_01 | REQ-FN-CPW_040302_01-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_01 | REQ-FN-CPW_040302_01-006 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_01 | REQ-SC-CPW_040302_01-010 — 버튼유형(COM_020) 권한에 따라 [검색, 선택] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-FN-CPW_040302_02-001 — 검색 조건(법규구분, 규정, 장번호, 조번호, 법규내용)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-FN-CPW_040302_02-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 법규명, 조항번호, 법규내용, 벌칙 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-FN-CPW_040302_02-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-FN-CPW_040302_02-004 — [검색] 기능을 제공해야 한다 — 비동기 처리(ajaxProvsList) (/cplw/law/ajaxProvsList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-FN-CPW_040302_02-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-FN-CPW_040302_02-006 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-BR-CPW_040302_02-010 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(5건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_02 | REQ-SC-CPW_040302_02-011 — 버튼유형(COM_020) 권한에 따라 [검색, 선택] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_03 | REQ-FN-CPW_040302_03-001 — -, - 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_03 | REQ-BR-CPW_040302_03-004 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-FN-CPW_040302_04-001 — 검색 조건(대분류명, 중분류명, 법규구분, 제·개정구분, 공포/발령일, ~, 검색구분, 검색어)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-FN-CPW_040302_04-002 — '검색 결과 총 n 건' 목록에 번호, 대분류, 중분류, 법규명, 법규구분, 공포일자/ 발령일자, 공포번호/ 발령번호, 제·개정구분, 전문보기, 상세보기 컬럼을 표시해야 한다 ·  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-FN-CPW_040302_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-FN-CPW_040302_04-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/law/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-FN-CPW_040302_04-005 — 목록 행 선택 시 '목록 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-BR-CPW_040302_04-009 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-SC-CPW_040302_04-010 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_04 | REQ-FN-CPW_040302_04-011 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_05 | REQ-FN-CPW_040302_05-001 — 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_05 | REQ-FN-CPW_040302_05-004 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_06 | REQ-FN-CPW_040302_06-001 — 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_06 | REQ-FN-CPW_040302_06-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_06 | REQ-FN-CPW_040302_06-003 — [저장] 기능을 제공해야 한다 — 수정 처리 (/cplw/law/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_06 | REQ-SC-CPW_040302_06-005 — 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_06 | REQ-FN-CPW_040302_06-006 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_07 | REQ-FN-CPW_040302_07-001 — 법규ID, 제·개정구분, 공포일자/발령일자, 공포번호/발령번호, 법규구분, 소관부서명, 시행일자, 공포규정여부, 사용여부, 파일첨부 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_07 | REQ-FN-CPW_040302_07-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_07 | REQ-FN-CPW_040302_07-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/law/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_07 | REQ-SC-CPW_040302_07-005 — 버튼유형(COM_020) 권한에 따라 [목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_07 | REQ-FN-CPW_040302_07-006 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-001 — 검색 조건(장, 조, 법규내용, 법규구분, 규정)으로 법규 등록현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-002 — '검색 결과 [] --%>' 목록에 번호, 법규명, 조항번호, 법규내용 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrg/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-004 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrg/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/law/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/lrg/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-007 — 목록 행 선택 시 '처리(lrgPopupView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-SC-CPW_040302_08-010 — 버튼유형(COM_020) 권한에 따라 [검색, 목록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_08 | REQ-FN-CPW_040302_08-011 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-FN-CPW_040302_09-001 — '표 #2' 목록에 cpw.std.ty, cpw.std.section, cpw.std.chckIem, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-FN-CPW_040302_09-002 — '표 #3' 목록에 cpw.std.ty, cpw.std.section, cpw.std.chckIem 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-FN-CPW_040302_09-003 — '표 #4' 목록에 번호, sgc.ocf.list.ocfNm 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-FN-CPW_040302_09-004 — '표 #5' 목록에 법규구분, 조항번호, 법규내용, 벌칙 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-FN-CPW_040302_09-005 — 법규구분, 법규명, 조항번호, 법규제목, 제·개정유형, 시행일자, 변경여부, 법규내용, 참고, 벌칙 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-FN-CPW_040302_09-006 — [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040302_09 | REQ-SC-CPW_040302_09-010 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
