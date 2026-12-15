# JSP → React 전환 요구사항 정의서 — CPW_070601 질문 관리

> 근거: `blueit/docs/screen_analize.pdf` 4.9 준법활동 관리(관리부서) No.88 · 메뉴 ID CPW_070601 · 진입 URL `/cobz/qustnrqestn/list.do`  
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
| 포함 범위 | CPW_070601 메뉴(준법활동 관리 > 설문 관리 > 질문 관리) 화면 JSP 5본: QustnrQestnList, QustnrQestnPopupList, QustnrQestnPreview, QustnrQestnRegist, QustnrQestnView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 질문종류 | 공통코드 COM_905 — 공통, 교육, 평가, 복지 |
| 답변타입 | 공통코드 COM_906 — 단일선택, 복수선택, 직접입력 |
| 보기유형 타입 | 공통코드 COM_907 — 텍스트, 첨부파일 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_070601_01 | 질문 관리 목록 | 준법활동 관리 > 설문 관리 > 질문 관리 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnList.jsp | /cobz/qustnrqestn/list.do, /cobz/qustnrqestn/search.do | QustnrQestnController.list(), QustnrQestnController.search() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_070601_02 | 질문 관리 팝업 | 준법활동 관리 > 설문 관리 > 질문 관리 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnPopupList.jsp | /cobz/qustnrqestn/popup/list.do, /cobz/qustnrqestn/popup/search.do | QustnrQestnController.popupList(), QustnrQestnController.popupList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPW_070601_03 | 질문 관리 QustnrQestnPreview | 준법활동 관리 > 설문 관리 > 질문 관리 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnPreview.jsp | /cobz/qustnrqestn/preview.do | QustnrQestnController.preview() | 기타 | N | 유지 | 상 | 상 | 첨부파일 |
| CPW_070601_04 | 질문 관리 등록/수정 | 준법활동 관리 > 설문 관리 > 질문 관리 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnRegist.jsp | /cobz/qustnrqestn/regist.do, /cobz/qustnrqestn/modify.do | QustnrQestnController.regist(), QustnrQestnController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_070601_05 | 질문 관리 상세 | 준법활동 관리 > 설문 관리 > 질문 관리 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnView.jsp | /cobz/qustnrqestn/view.do | QustnrQestnController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |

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
| /WEB-INF/jsp/cocm/layout/popupLayout.jsp | Tiles 팝업 레이아웃(tilespopup) | 전 화면(Tiles) | <Modal /> · <PopupLayout /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /file/imageFileList.do | 이미지 첨부 목록 | 14 | <ImageFileList /> |
| /file/fileUploadArr.do | 부분화면 | 11 | 하위 컴포넌트 |

## 3. 화면 상세 분석

### 3.1 [CPW_070601_01] 질문 관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070601_01 / 질문 관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnList.jsp (92 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cobz/qustnrqestn/list.do); QustnrQestnController.list → /cobz/qustnrqestn/list.do; QustnrQestnController.search → /cobz/qustnrqestn/search.do |
| 호출 파라미터 | qestnId |
| 화면 목적 | 관리부서 담당자가 질문 관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 질문종류, 사용여부, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cobz/qustnr/QustnrQestnList.jsp:L8-L39 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(4개 컬럼), 페이징 | 행 클릭: fn_view('${fn:escapeXml(r.qestnId)}'); | cobz/qustnr/QustnrQestnList.jsp:L46-L75 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/qustnr/QustnrQestnList.jsp:L76 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrQestnList.jsp:L35-L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 질문종류 | srchQestnKndCdId | 선택(콤보) | N | 전체 | - | ${qustnrQestnVO.srchQestnKndCdId} | 공통코드 COM_905(질문종류) | 검색 조건 · L13 |
| 2 | 사용여부 | srchUseAt | 선택(콤보) | N | 전체 | - | ${qustnrQestnVO.srchUseAt} | 고정 옵션 | 검색 조건 · L19 |
| 3 | 사용여부 | srchTy | 선택(콤보) | N | 질문명 | - | ${qustnrQestnVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 4 | 사용여부 | srchWrd | 텍스트 | N | - | - | ${qustnrQestnVO.srchWrd} | - | 검색 조건 · L32 |
| 5 | 질문종류 | qestnKndCdNm | 출력(그리드) | - | - | - | ${list[].qestnKndCdNm} | - | 목록 표 #1 L46 · 정렬키 QESTN_KND_CD_NM |
| 6 | 질문명 | qestnNm | 출력(그리드) | - | - | - | ${list[].qestnNm} | - | 목록 표 #1 L46 · 정렬키 QESTN_NM |
| 7 | 답변타입 | answerTyCdNm | 출력(그리드) | - | - | - | ${list[].answerTyCdNm} | - | 목록 표 #1 L46 · 정렬키 ANSWER_TY_CD_ID |
| 8 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L46 · 정렬키 USE_AT |
| 9 | qestnId | qestnId | hidden | - | - | - | ${qustnrQestnVO.qestnId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cobz/qustnrqestn/search.do / goAction | 페이지 새로고침(목록 재조회) | cobz/qustnr/QustnrQestnList.jsp:L35 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/qustnrqestn/regist.do / goAction | 페이지 이동(새로고침) | cobz/qustnr/QustnrQestnList.jsp:L41 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cobz/qustnrqestn/view.do / fn_view | 페이지 이동(새로고침) | cobz/qustnr/QustnrQestnList.jsp:L46 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L69 |
| JSTL <c:if> | <c:if test="${r.useAt == 'N'}"> | 조건부 표시 — r.useAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L70 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L63 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 1건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L13 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="qustnrQestnVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (qestnId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchQestnKndCdId" queryKey="selectCodeList" paramVal="COM_905"> | 공통코드 COM_905(질문종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_905" /> + /api/codes/COM_905 | L13 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L35 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L89 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L76 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L56 |

화면 스크립트 함수: `fn_view()` L82, `fn_preview()` L86

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| QustnrQestnList (/cobz/qustnrqestn/search.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrQestnRegist (/cobz/qustnrqestn/regist.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrQestnView (/cobz/qustnrqestn/view.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070601_01-001 | FN | 검색 조건(질문종류, 사용여부)으로 질문 관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070601_01-002 | FN | '검색 결과 총 n 건' 목록에 질문종류, 질문명, 답변타입, 사용여부 컬럼을 표시해야 한다 (정렬: 질문종류, 질문명, 답변타입, 사용여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070601_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrqestn/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070601_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrqestn/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070601_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_070601_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070601_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cobz/qustnrqestn/list.do, /cobz/qustnrqestn/search.do, /cobz/qustnrqestn/preview.do, /cobz/qustnrqestn/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070601_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_070601_02] 질문 관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070601_02 / 질문 관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnPopupList.jsp (334 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | QustnrQestnController.popupList → /cobz/qustnrqestn/popup/list.do; QustnrQestnController.popupList → /cobz/qustnrqestn/popup/search.do |
| 호출 파라미터 | qestnId |
| 화면 목적 | 관리부서 담당자가 질문 관리 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 질문종류, 답변타입, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cobz/qustnr/QustnrQestnPopupList.jsp:L11-L37 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(4개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cobz/qustnr/QustnrQestnPopupList.jsp:L44-L86 |
| 목록 영역 — 검색 결과 선택된 리스트 | 그리드(4개 컬럼), 페이징 | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/qustnr/QustnrQestnPopupList.jsp:L91-L110 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/qustnr/QustnrQestnPopupList.jsp:L87 |
| 버튼 영역 | 검색, 선택 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrQestnPopupList.jsp:L33-L39 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 질문종류 | srchQestnKndCdId | 선택(콤보) | N | - | - | ${qustnrQestnVO.srchQestnKndCdId} | 공통코드 COM_905(질문종류) | 검색 조건 · L16 |
| 2 | 답변타입 | srchAnswerTyCdId | 선택(콤보) | N | - | - | ${qustnrQestnVO.srchAnswerTyCdId} | 공통코드 COM_906(답변타입) | 검색 조건 · L22 |
| 3 | 답변타입 | srchTy | 선택(콤보) | N | 질문명 | - | ${qustnrQestnVO.srchTy} | 고정 옵션 | 검색 조건 · L25 |
| 4 | 답변타입 | srchWrd | 텍스트 | N | - | - | ${qustnrQestnVO.srchWrd} | - | 검색 조건 · L30 |
| 5 | 선택(체크박스) | checkbox | 출력(그리드) · 체크박스 | - | - | - | ${list[].checkbox} | - | 목록 표 #1 L44 |
| 6 | 질문종류 | qestnKndCdNm | 출력(그리드) | - | - | - | ${list[].qestnKndCdNm} | - | 목록 표 #1 L44 |
| 7 | 질문명 | qestnId | 출력(그리드) | - | - | - | ${list[].qestnId} | - | 목록 표 #1 L44 |
| 8 | 답변타입 | answerTyCdNm | 출력(그리드) | - | - | - | ${list[].answerTyCdNm} | - | 목록 표 #1 L44 |
| 9 | 질문종류 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L91 |
| 10 | 질문명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L91 |
| 11 | 답변타입 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L91 |
| 12 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L91 |
| 13 | qestnId | qestnId | hidden | - | - | - | ${qustnrQestnVO.qestnId} | - | 화면 간 전달 값 · L6 |
| 14 | srchPage | srchPage | hidden | - | - | - | ${qustnrQestnVO.srchPage} | - | 화면 간 전달 값 · L7 |
| 15 | ajaxPageUnit | ajaxPageUnit | hidden | - | - | - | ${qustnrQestnVO.ajaxPageUnit} | - | 화면 간 전달 값 · L8 |
| 16 | qestnNm | qestnNm | hidden | - | - | - | ${qustnrQestnVO.qestnNm} | - | 화면 간 전달 값 · L77 |
| 17 | answerTyCdNm | answerTyCdNm | hidden | - | - | - | ${qustnrQestnVO.answerTyCdNm} | - | 화면 간 전달 값 · L78 |
| 18 | qestnKndCdNm | qestnKndCdNm | hidden | - | - | - | ${qustnrQestnVO.qestnKndCdNm} | - | 화면 간 전달 값 · L79 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 목록 조회 | Ajax POST(form 직렬화, 동기) | /cobz/qustnrqestn/ajaxList.do / fn_formSearch | DOM 갱신 | cobz/qustnr/QustnrQestnPopupList.jsp:L33, cobz/qustnr/QustnrQestnPopupList.jsp:L157 |
| 2 | 선택 | click | 선택 값 넘겨주기 | 창 닫기 | fn_choice | 팝업 창 닫기 | cobz/qustnr/QustnrQestnPopupList.jsp:L39, cobz/qustnr/QustnrQestnPopupList.jsp:L163 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 선택 처리 | 스크립트 처리 | / fn_checkRow | 화면 내 처리 | cobz/qustnr/QustnrQestnPopupList.jsp:L44 |
| 4 | input checkboxAll | click | fn_selectedAll(this) | 스크립트 처리 | fn_selectedAll | 화면 내 처리 | cobz/qustnr/QustnrQestnPopupList.jsp:L56 |
| 5 | input ${r.qestnId} | click | event.cancelBubble=true;fn_checkbox(this) | 스크립트 처리 | event.cancelBubble=true;fn_checkbox | 화면 내 처리 | cobz/qustnr/QustnrQestnPopupList.jsp:L70 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L66 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 1건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L16 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="qustnrQestnVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 6건 (qestnId, srchPage, ajaxPageUnit, qestnNm, answerTyCdNm, qestnKndCdNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchQestnKndCdId" queryKey="selectCodeList" paramVal="COM_905"> | 공통코드 COM_905(질문종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_905" /> + /api/codes/COM_905 | L16 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchAnswerTyCdId" queryKey="selectCodeList" paramVal="COM_906"> | 공통코드 COM_906(답변타입) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_906" /> + /api/codes/COM_906 | L22 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L320 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L308 |
| 부모창 연동 | 인라인 <script> 함수 | window.opener 직접 접근 | onSelect/onClose 콜백 prop | L179 |
| 페이징 | 인라인 <script> 함수 | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L87 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L60 |
| 조회 결과 없음 표시 | 인라인 <script> 함수 | Common.jsp callEmptyData() | <EmptyState /> | L233 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L188 |
| 전역 변수 | <script> 최상위 var 선언 | var map, pageUnit | 컴포넌트 state / 전역 store | L154 |

화면 스크립트 함수: `fn_formSearch()` L157, `fn_choice()` L163 — 선택 값 넘겨주기, `fn_mapCheck()` L187, `fn_removeTr()` L196 — 선택된 리스트에서 삭제, `fn_selectedInfo()` L203 — 선택된 리스트에 추가, `fn_checkbox()` L244 — 체크 박스 선택표시, `fn_checkRow()` L255 — 체크박스 단일 선택, `fn_selectedAll()` L262 — 체크박스 모두 선택, `fn_selectedCheck()` L272 — map에 id가 존재하면 체크박스 선택, `fn_setData()` L282 — 리스트에 데이터 넣기, `fn_ajaxSearch()` L306 — ajax 리스트 그리기

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cobz/qustnrqestn/ajaxList.do) | 호출 | qestnId, qestnId, qestnId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070601_02-001 | FN | 검색 조건(질문종류, 답변타입)으로 질문 관리 팝업 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070601_02-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 질문종류, 질문명, 답변타입 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070601_02-003 | FN | '검색 결과 선택된 리스트' 목록에 질문종류, 질문명, 답변타입, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070601_02-004 | FN | [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cobz/qustnrqestn/ajaxList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070601_02-005 | FN | [선택] 기능을 제공해야 한다 — 선택 값 넘겨주기. | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070601_02-006 | FN | 목록 행 선택 시 '선택 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_070601_02-007 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070601_02-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_070601_02-009 | DT | 화면에서 사용하는 서버 요청 3건(/cobz/qustnrqestn/popup/list.do, /cobz/qustnrqestn/popup/search.do, /cobz/qustnrqestn/ajaxList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.3 [CPW_070601_03] 질문 관리 QustnrQestnPreview

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070601_03 / 질문 관리 QustnrQestnPreview |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnPreview.jsp (277 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do, /file/imageFileList.do |
| 진입 경로 | QustnrQestnController.preview → /cobz/qustnrqestn/preview.do |
| 호출 파라미터 | planId, srchTy |
| 화면 목적 | 관리부서 담당자가 질문 관리 업무의 기타 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/qustnr/QustnrQestnPreview.jsp:L42 |
| 포함 영역 | /file/imageFileList.do | 이미지 첨부 목록 | cobz/qustnr/QustnrQestnPreview.jsp:L36 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | extySn_${rlist.qestnId } | extySn_${rlist.qestnId } | 라디오 | N | - | - | - | - | 입력 · 표 #1 L10 |
| 2 | extyAnswer_${rlist.qestnId } | extyAnswer_${rlist.qestnId } | 텍스트 | N | - | - | - | - | 입력 · 표 #1 L10 |
| 3 | extySn_${fn:escapeXml(rlist.qestnId)} | extySn_${fn:escapeXml(rlist.qestnId)} | 체크박스 | N | - | - | - | - | 입력 · 표 #1 L10 |
| 4 | extyAnswer_${fn:escapeXml(rlist.qestnId)}_${fn:escapeXml(rlist.extySn)} | extyAnswer_${fn:escapeXml(rlist.qestnId)}_${fn:escapeXml(rlist.extySn)} | 텍스트 | N | - | - | - | - | 입력 · 표 #1 L10 |
| 5 | extyAnswer_${r.qestnId } | extyAnswer_${r.qestnId } | 텍스트 | N | - | - | - | - | 입력 · 표 #1 L10 |
| 6 | 첨부파일 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L10 |
| 7 | planId | planId | hidden | - | - | - | ${qustnrQestnVO.planId} | - | 화면 간 전달 값 · L6 |
| 8 | srchTy | srchTy | hidden | - | - | - | ${qustnrQestnVO.srchTy} | - | 화면 간 전달 값 · L7 |
| 9 | id | id | hidden | - | - | - | ${qustnrQestnVO.id} | - | 화면 간 전달 값 · L108 |
| 10 | sn | sn | hidden | - | - | - | ${qustnrQestnVO.sn} | - | 화면 간 전달 값 · L109 |

**④ 버튼 및 이벤트**

_해당 없음_

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${rlist.extyTyCdId == 'COM_907_001'}"> (외 동일 1건) | 조건부 표시 — rlist.extyTyCdId == 'COM_907_001'(텍스트) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:if> | <c:if test="${rlist.extyTyCdId == 'COM_907_002'}"> (외 동일 1건) | 조건부 표시 — rlist.extyTyCdId == 'COM_907_002'(첨부파일) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${rlist.inputBoxAt == 'Y'}"> (외 동일 1건) | 조건부 표시 — rlist.inputBoxAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.answerTyCdId == 'COM_906_001'}"> | 조건부 표시 — r.answerTyCdId == 'COM_906_001'(단일선택) | 삼항 연산자/switch 렌더링 | L21 |
| JSTL <c:choose>/<c:when> | <c:when test="${rlist.imageAt == 'Y'}"> (외 동일 1건) | 조건부 표시 — rlist.imageAt == 'Y' | 삼항 연산자/switch 렌더링 | L34 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.answerTyCdId == 'COM_906_002'}"> | 조건부 표시 — r.answerTyCdId == 'COM_906_002'(복수선택) | 삼항 연산자/switch 렌더링 | L58 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.answerTyCdId == 'COM_906_003'}"> | 조건부 표시 — r.answerTyCdId == 'COM_906_003'(직접입력) | 삼항 연산자/switch 렌더링 | L95 |
| JSTL <c:forEach> | <c:forEach items="${qlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L12 |
| JSTL <c:forEach> | <c:forEach items="${r.typeList}" var="rlist"> (외 동일 1건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L22 |
| JSTL <c:forEach> | <c:forEach items="${arrList}" var="r1"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L106 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 5건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L62 |
| <form:form> | <form:form commandName="qustnrQestnVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 4건 (planId, srchTy, id, sn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/imageFileList.do"> (외 동일 1건) | 서버 측 부분화면 포함(이미지 첨부 목록) | <ImageFileList /> | L36 |
| <c:import> | <c:import url="/file/fileList.do"> (외 동일 1건) | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L42 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L131 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L151 |
| 조회 결과 없음 표시 | 인라인 <script> 함수 | Common.jsp callEmptyData() | <EmptyState /> | L156 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L166 |
| 전역 변수 | <script> 최상위 var 선언 | var arrList | 컴포넌트 state / 전역 store | L129 |

화면 스크립트 함수: `fn_setQestnList()` L162

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| ImageFileList (/file/imageFileList.do) | 포함 | c:param | 서버 include(c:import) | React: <ImageFileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-DT-CPW_070601_03-001 | DT | 화면에서 사용하는 서버 요청 3건(/cobz/qustnrqestn/preview.do, /cobz/qustnrqestn/ajaxQestnList.do, /file/imageView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.4 [CPW_070601_04] 질문 관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070601_04 / 질문 관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnRegist.jsp (365 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUploadArr.do |
| 진입 경로 | QustnrQestnController.regist → /cobz/qustnrqestn/regist.do; QustnrQestnController.modify → /cobz/qustnrqestn/modify.do |
| 호출 파라미터 | qestnId |
| 화면 목적 | 관리부서 담당자가 질문 관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | 데이터: ${elist} | cobz/qustnr/QustnrQestnRegist.jsp:L55-L200 |
| 입력/표시 영역 — 표 #2 | 질문종류, 질문명, 답변타입, 보기유형, 사용여부, 비고 | 항목 6개 · 필수 5개 | cobz/qustnr/QustnrQestnRegist.jsp:L15-L230 |
| 포함 영역 | /file/fileUploadArr.do | 서버 include 부분화면 | cobz/qustnr/QustnrQestnRegist.jsp:L90 |
| 버튼 영역 | 추가, 삭제, 목록, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrQestnRegist.jsp:L52-L272 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 보기유형 타입 | extyTyCdIdArr | 출력(그리드) · 선택(콤보) | - | - | - | ${elist[].extyTyCdIdArr} | - | 목록 표 #1 L55 |
| 2 | 보기유형명 | extyNmArr | 출력(그리드) · 장문(textarea) | - | - | - | ${elist[].extyNmArr} | - | 목록 표 #1 L55 |
| 3 | 입력박스여부 | inputBoxAtArr | 출력(그리드) · 선택(콤보) | - | - | - | ${elist[].inputBoxAtArr} | - | 목록 표 #1 L55 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L55 |
| 5 | 질문종류 | qestnKndCdId | 선택(콤보) | Y | - | - | ${qustnrQestnVO.qestnKndCdId} | 공통코드 COM_905(질문종류) | 입력 · 표 #2 L15 |
| 6 | 질문명 | qestnNm | 텍스트 | Y | - | 최대 500 byte | ${qustnrQestnVO.qestnNm} | - | 입력 · 표 #2 L15 |
| 7 | 답변타입 | answerTyCdId | 선택(콤보) | Y | - | - | ${qustnrQestnVO.answerTyCdId} | 공통코드 COM_906(답변타입) | 입력 · 표 #2 L15 |
| 8 | 사용여부 | useAt | 라디오 | Y | Y | - | ${qustnrQestnVO.useAt} | - | 입력 · 표 #2 L15 |
| 9 | 비고 | qestnRm | 장문(textarea) | N | - | 최대 4000 byte | ${qustnrQestnVO.qestnRm} | - | 입력 · 표 #2 L15 |
| 10 | extyTyCdIdArr | extyTyCdIdArr | 선택(콤보) | N | - | - | ${qustnrQestnVO.extyTyCdIdArr} | 공통코드 COM_907(보기유형 타입) | 입력 · 표 #3 L247 |
| 11 | extyNmArr | extyNmArr | 장문(textarea) | N | - | 최대 330자 | ${qustnrQestnVO.extyNmArr} | - | 입력 · 표 #3 L247 |
| 12 | inputBoxAtArr | inputBoxAtArr | 선택(콤보) | N | - | - | ${qustnrQestnVO.inputBoxAtArr} | - | 입력 · 표 #3 L247 |
| 13 | qestnId | qestnId | hidden | - | - | - | ${qustnrQestnVO.qestnId} | - | 화면 간 전달 값 · L12 |
| 14 | extySnArr | extySnArr | hidden | - | - | - | ${qustnrQestnVO.extySnArr} | - | 화면 간 전달 값 · L83 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 업로드 | 스크립트 처리 | /file/fileUploadArr.do / fn_getAddRow | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L52, cobz/qustnr/QustnrQestnRegist.jsp:L334 |
| 2 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L107 |
| 3 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L137 |
| 4 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L194 |
| 5 | 목록 | click | 목록 조회 | form submit(POST) | /cobz/qustnrqestn/list.do / goAction | 페이지 새로고침(목록 재조회) | cobz/qustnr/QustnrQestnRegist.jsp:L233 |
| 6 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cobz/qustnrqestn/insert.do, /cobz/qustnrqestn/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrQestnRegist.jsp:L235, cobz/qustnr/QustnrQestnRegist.jsp:L286 |
| 7 | 삭제 | click | 삭제 처리 | form submit(POST) | /cpsol/cm/targetdept/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrQestnRegist.jsp:L238 |
| 8 | 삭제 | click | 삭제 | 스크립트 처리 | void | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L272 |
| 9 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L107 |
| 10 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L137 |
| 11 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L194 |
| 12 | a | click | getRemoveRow(this) | 스크립트 처리 | getRemoveRow | 화면 내 처리 | cobz/qustnr/QustnrQestnRegist.jsp:L272 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty qustnrQestnVO.qestnId}"> | 데이터 존재 여부에 따른 표시 — empty qustnrQestnVO.qestnId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L79 |
| JSTL <c:if> | <c:if test="${r.extyTyCdId == 'COM_907_001'}"> | 조건부 표시 — r.extyTyCdId == 'COM_907_001'(텍스트) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L149 |
| JSTL <c:if> | <c:if test="${r.extyTyCdId == 'COM_907_002'}"> | 조건부 표시 — r.extyTyCdId == 'COM_907_002'(첨부파일) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L161 |
| JSTL <c:if> | <c:if test="${r.inputBoxAt == 'Y'}"> | 조건부 표시 — r.inputBoxAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L176 |
| JSTL <c:if> | <c:if test="${r.inputBoxAt == 'N'}"> | 조건부 표시 — r.inputBoxAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L184 |
| JSTL <c:if> | <c:if test="${!empty qustnrQestnVO.qestnId}"> | 데이터 존재 여부에 따른 표시 — !empty qustnrQestnVO.qestnId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L237 |
| JSTL <c:choose>/<c:when> | <c:when test="${qustnrQesntVO.useAt == 'N'}"> | 조건부 표시 — qustnrQesntVO.useAt == 'N' | 삼항 연산자/switch 렌더링 | L210 |
| JSTL <c:forEach> | <c:forEach items="${elist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L142 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 6건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L27 |
| <spring:message> | 다국어 메시지 키 35건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L24 |
| <form:form> | <form:form commandName="qustnrQestnVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 2건 (qestnId, extySnArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="qestnKndCdId" queryKey="selectCodeList" paramVal="COM_905"> | 공통코드 COM_905(질문종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_905" /> + /api/codes/COM_905 | L27 |
| 커스텀 태그 <ct:comm> | <ct:comm id="answerTyCdId" queryKey="selectCodeList" paramVal="COM_906"> | 공통코드 COM_906(답변타입) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_906" /> + /api/codes/COM_906 | L43 |
| 커스텀 태그 <ct:comm> | <ct:comm id="extyTyCdIdArr" queryKey="selectCodeList" paramVal="COM_907"> (외 동일 3건) | 공통코드 COM_907(보기유형 타입) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_907" /> + /api/codes/COM_907 | L82 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> (외 동일 3건) | 서버 측 부분화면 포함(부분화면) | 하위 컴포넌트 | L90 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="qustnrQestnVO" staticJavascript="false" xhtml="true" cdata | Commons Validator 클라이언트 검증 스크립트 생성(qustnrQestnVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L280 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L233 |
| 첨부파일 업로드 | 인라인 <script> 함수 | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L90 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L287 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L282 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L303 |

화면 스크립트 함수: `fn_save()` L286, `fn_changeAnswerType()` L326, `fn_getAddRow()` L334, `fn_changeExtyType()` L354

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 업로드 (/file/fileUploadArr.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrQestnList (/cobz/qustnrqestn/list.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cobz/qustnrqestn/insert.do) | 처리 | qestnId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cobz/qustnrqestn/update.do) | 처리 | qestnId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpsol/cm/targetdept/delete.do) | 처리 | qestnId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /file/fileUploadArr.do (/file/fileUploadArr.do) | 포함 | c:param | 서버 include(c:import) | React: 하위 컴포넌트 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070601_04-001 | FN | '목록' 목록에 보기유형 타입, 보기유형명, 입력박스여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070601_04-002 | FN | 질문종류, 질문명, 답변타입, 보기유형, 사용여부, 비고 항목을 입력·수정해야 한다 (필수: 질문종류, 질문명, 답변타입, 보기유형, 사용여부). | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070601_04-003 | FN | [추가] 기능을 제공해야 한다 — 업로드 (/file/fileUploadArr.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070601_04-004 | FN | [삭제] 기능을 제공해야 한다 — 삭제. | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070601_04-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrqestn/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_070601_04-006 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/qustnrqestn/insert.do, /cobz/qustnrqestn/update.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPW_070601_04-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpsol/cm/targetdept/delete.do). | 유지 | 상 | ④-7 |
| REQ-UI-CPW_070601_04-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070601_04-009 | DT | 화면에서 사용하는 서버 요청 6건(/cobz/qustnrqestn/regist.do, /cobz/qustnrqestn/modify.do, /cobz/qustnrqestn/insert.do, /cobz/qustnrqestn/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070601_04-010 | BR | 데이터 존재 여부에 따른 표시 조건에서만 [삭제] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (!empty qustnrQestnVO.qestnId). | 유지 | 상 | ④-7, ⑤, 6.1 |
| REQ-BR-CPW_070601_04-011 | BR | 필수 항목(질문종류, 질문명, 답변타입, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_070601_04-012 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070601_04-013 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.5 [CPW_070601_05] 질문 관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070601_05 / 질문 관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrQestnView.jsp (250 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do, /file/imageFileList.do |
| 진입 경로 | QustnrQestnController.view → /cobz/qustnrqestn/view.do |
| 호출 파라미터 | qestnId |
| 화면 목적 | 관리부서 담당자가 질문 관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 질문 미리보기 | page-header 기준 영역 구분 | cobz/qustnr/QustnrQestnView.jsp |
| 입력/표시 영역 — 표 #2 | 질문종류, 질문명, 답변타입, 보기유형, 사용여부, 비고 | 항목 6개 | cobz/qustnr/QustnrQestnView.jsp:L13-L122 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/qustnr/QustnrQestnView.jsp:L79 |
| 포함 영역 | /file/imageFileList.do | 이미지 첨부 목록 | cobz/qustnr/QustnrQestnView.jsp:L162 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrQestnView.jsp:L236-L242 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | extyTyCdNm | extyTyCdNm | 표시(조회) | - | - | - | ${qustnrQestnVO.extyTyCdNm} | - | 출력 · 표 #1 L51 |
| 2 | 첨부파일 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L51 |
| 3 | 질문종류 | qestnKndCdNm | 표시(조회) | - | - | - | ${qustnrQestnVO.qestnKndCdNm} | - | 출력 · 표 #2 L13 |
| 4 | 질문명 | qestnNm | 표시(조회) | - | - | 최대 500 byte | ${qustnrQestnVO.qestnNm} | - | 출력 · 표 #2 L13 |
| 5 | 답변타입 | answerTyCdNm | 표시(조회) | - | - | - | ${qustnrQestnVO.answerTyCdNm} | - | 출력 · 표 #2 L13 |
| 6 | 비고 | qestnRm | 장문(textarea) | - | - | 최대 4000 byte | ${qustnrQestnVO.qestnRm} | - | 출력 · 표 #2 L13 |
| 7 | extySn_${fn:escapeXml(rlist.qestnId)} | extySn_${fn:escapeXml(rlist.qestnId)} | 라디오 | N | - | - | - | - | 입력 · 표 #3 L129 |
| 8 | extyAnswer_${fn:escapeXml(rlist.qestnId)} | extyAnswer_${fn:escapeXml(rlist.qestnId)} | 텍스트 | N | - | - | - | - | 입력 · 표 #3 L129 |
| 9 | extySn_${fn:escapeXml(rlist.qestnId)} | extySn_${fn:escapeXml(rlist.qestnId)} | 체크박스 | N | - | - | - | - | 입력 · 표 #3 L129 |
| 10 | extyAnswer_${fn:escapeXml(rlist.qestnId)}_${fn:escapeXml(rlist.extySn)} | extyAnswer_${fn:escapeXml(rlist.qestnId)}_${fn:escapeXml(rlist.extySn)} | 텍스트 | N | - | - | - | - | 입력 · 표 #3 L129 |
| 11 | extyAnswer_${fn:escapeXml(r.qestnId)} | extyAnswer_${fn:escapeXml(r.qestnId)} | 텍스트 | N | - | - | - | - | 입력 · 표 #3 L129 |
| 12 | 첨부파일 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #3 L129 |
| 13 | qestnId | qestnId | hidden | - | - | - | ${qustnrQestnVO.qestnId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cobz/qustnrqestn/search.do / goSrchList | 화면 내 처리 | cobz/qustnr/QustnrQestnView.jsp:L236 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/qustnrqestn/regist.do / goAction | 페이지 이동(새로고침) | cobz/qustnr/QustnrQestnView.jsp:L238 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cobz/qustnrqestn/modify.do / goAction | 페이지 이동(새로고침) | cobz/qustnr/QustnrQestnView.jsp:L240 |
| 4 | 삭제 | click | 삭제 처리 | form submit(POST) | /cobz/qustnrqestn/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrQestnView.jsp:L242 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty qustnrQestnVO.qestnId}"> | 데이터 존재 여부에 따른 표시 — empty qustnrQestnVO.qestnId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${qustnrQestnVO.answerTyCdId != 'COM_906_003'}"> | 조건부 표시 — qustnrQestnVO.answerTyCdId != 'COM_906_003'(직접입력) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L45 |
| JSTL <c:if> | <c:if test="${r.extyTyCdId =='COM_907_001'}"> | 조건부 표시 — r.extyTyCdId =='COM_907_001'(텍스트) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L75 |
| JSTL <c:if> | <c:if test="${r.extyTyCdId =='COM_907_002'}"> | 조건부 표시 — r.extyTyCdId =='COM_907_002'(첨부파일) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L78 |
| JSTL <c:if> | <c:if test="${r.inputBoxAt == 'Y'}"> | 조건부 표시 — r.inputBoxAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L86 |
| JSTL <c:if> | <c:if test="${r.inputBoxAt == 'N'}"> | 조건부 표시 — r.inputBoxAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L89 |
| JSTL <c:if> | <c:if test="${qustnrQestnVO.useAt == 'Y'}"> | 조건부 표시 — qustnrQestnVO.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L105 |
| JSTL <c:if> | <c:if test="${qustnrQestnVO.useAt == 'N'}"> | 조건부 표시 — qustnrQestnVO.useAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L108 |
| JSTL <c:if> | <c:if test="${rlist.extyTyCdId == 'COM_907_001'}"> (외 동일 1건) | 조건부 표시 — rlist.extyTyCdId == 'COM_907_001'(텍스트) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L155 |
| JSTL <c:if> | <c:if test="${rlist.extyTyCdId == 'COM_907_002'}"> (외 동일 1건) | 조건부 표시 — rlist.extyTyCdId == 'COM_907_002'(첨부파일) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L158 |
| JSTL <c:if> | <c:if test="${rlist.inputBoxAt == 'Y'}"> (외 동일 1건) | 조건부 표시 — rlist.inputBoxAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L174 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.answerTyCdId == 'COM_906_001'}"> | 조건부 표시 — r.answerTyCdId == 'COM_906_001'(단일선택) | 삼항 연산자/switch 렌더링 | L140 |
| JSTL <c:choose>/<c:when> | <c:when test="${rlist.checkAt == 'Y'}"> (외 동일 1건) | 조건부 표시 — rlist.checkAt == 'Y' | 삼항 연산자/switch 렌더링 | L145 |
| JSTL <c:choose>/<c:when> | <c:when test="${rlist.imageAt == 'Y'}"> (외 동일 1건) | 조건부 표시 — rlist.imageAt == 'Y' | 삼항 연산자/switch 렌더링 | L160 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.answerTyCdId == 'COM_906_002'}"> | 조건부 표시 — r.answerTyCdId == 'COM_906_002'(복수선택) | 삼항 연산자/switch 렌더링 | L182 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.answerTyCdId == 'COM_906_003'}"> | 조건부 표시 — r.answerTyCdId == 'COM_906_003'(직접입력) | 삼항 연산자/switch 렌더링 | L224 |
| JSTL <c:forEach> | <c:forEach items="${elist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L69 |
| JSTL <c:forEach> | <c:forEach items="${qlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L131 |
| JSTL <c:forEach> | <c:forEach items="${r.typeList}" var="rlist"> (외 동일 1건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L141 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 11건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L146 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="qustnrQestnVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (qestnId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| <c:import> | <c:import url="/file/fileList.do"> (외 동일 2건) | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L79 |
| <c:import> | <c:import url="/file/imageFileList.do"> (외 동일 1건) | 서버 측 부분화면 포함(이미지 첨부 목록) | <ImageFileList /> | L162 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L238 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| QustnrQestnList (/cobz/qustnrqestn/search.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrQestnRegist (/cobz/qustnrqestn/regist.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrQestnRegist (/cobz/qustnrqestn/modify.do) | 이동 | qestnId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cobz/qustnrqestn/delete.do) | 처리 | qestnId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| ImageFileList (/file/imageFileList.do) | 포함 | c:param | 서버 include(c:import) | React: <ImageFileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070601_05-001 | FN | 질문종류, 질문명, 답변타입, 보기유형, 사용여부, 비고 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070601_05-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrqestn/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070601_05-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrqestn/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070601_05-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/qustnrqestn/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070601_05-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/qustnrqestn/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_070601_05-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070601_05-007 | DT | 화면에서 사용하는 서버 요청 5건(/cobz/qustnrqestn/view.do, /cobz/qustnrqestn/delete.do, /cobz/qustnrqestn/modify.do, /cobz/qustnrqestn/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070601_05-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_070601_01 | /cobz/qustnrqestn/list.do | POST | 화면 진입(GET/POST) | srchQestnKndCdId, srchUseAt, srchTy, srchWrd | ModelAndView → QustnrQestnList | QustnrQestnController.list (GenericController) | 목록 조회 |
| 2 | CPW_070601_01 | /cobz/qustnrqestn/search.do | POST | 화면 진입(GET/POST) | srchQestnKndCdId, srchUseAt, srchTy, srchWrd | ModelAndView → QustnrQestnList | QustnrQestnController.search (GenericController) | 목록 조회 |
| 3 | CPW_070601_01 | /cobz/qustnrqestn/preview.do | POST | 팝업(window.open) | - | ModelAndView → QustnrQestnPreview | QustnrQestnController.preview | 상세 조회 |
| 4 | CPW_070601_01 | /cobz/qustnrqestn/regist.do | POST | form submit(POST) | srchQestnKndCdId, srchUseAt, srchTy, srchWrd | ModelAndView → QustnrQestnRegist | QustnrQestnController.regist (GenericController) | 등록 화면 |
| 5 | CPW_070601_01 | /cobz/qustnrqestn/view.do | POST | form submit(POST) | srchQestnKndCdId, srchUseAt, srchTy, srchWrd | ModelAndView → QustnrQestnView | QustnrQestnController.view (GenericController) | 상세 조회 |
| 6 | CPW_070601_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 7 | CPW_070601_02 | /cobz/qustnrqestn/popup/list.do | POST | 화면 진입(GET/POST) | srchQestnKndCdId, srchAnswerTyCdId, srchTy, srchWrd | ModelAndView → QustnrQestnPopupList | QustnrQestnController.popupList | 목록 조회 |
| 8 | CPW_070601_02 | /cobz/qustnrqestn/popup/search.do | POST | 화면 진입(GET/POST) | srchQestnKndCdId, srchAnswerTyCdId, srchTy, srchWrd | ModelAndView → QustnrQestnPopupList | QustnrQestnController.popupList | 목록 조회 |
| 9 | CPW_070601_02 | /cobz/qustnrqestn/ajaxList.do | POST | Ajax POST(form 직렬화, 동기) | form 전체 직렬화 | JSON (VO/ResultVO) | QustnrQestnController.ajaxList (GenericController) | 비동기 목록 조회 |
| 10 | CPW_070601_02 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 11 | CPW_070601_03 | /cobz/qustnrqestn/preview.do | POST | 화면 진입(GET/POST) | 첨부파일 | ModelAndView → QustnrQestnPreview | QustnrQestnController.preview | 상세 조회 |
| 12 | CPW_070601_03 | /cobz/qustnrqestn/ajaxQestnList.do | POST | 링크/import | - | ModelAndView | QustnrQestnController.ajaxQestnList | 비동기 목록 조회 |
| 13 | CPW_070601_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 14 | CPW_070601_03 | /file/imageFileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.imageFileList | 목록 조회 |
| 15 | CPW_070601_03 | /file/imageView.do | POST | 스크립트 처리 | - | ModelAndView | FileController.imageView | 상세 조회 |
| 16 | CPW_070601_04 | /cobz/qustnrqestn/regist.do | POST | 화면 진입(GET/POST) | qestnKndCdId, qestnNm, answerTyCdId, useAt, qestnRm, extyTyCdIdArr, extyNmArr, inputBoxAtArr | ModelAndView → QustnrQestnRegist | QustnrQestnController.regist (GenericController) | 등록 화면 |
| 17 | CPW_070601_04 | /cobz/qustnrqestn/modify.do | POST | 화면 진입(GET/POST) | qestnKndCdId, qestnNm, answerTyCdId, useAt, qestnRm, extyTyCdIdArr, extyNmArr, inputBoxAtArr | ModelAndView → QustnrQestnRegist | QustnrQestnController.modify (GenericController) | 수정 화면 |
| 18 | CPW_070601_04 | /cobz/qustnrqestn/insert.do | POST | form submit(POST) | qestnKndCdId, qestnNm, answerTyCdId, useAt, qestnRm, extyTyCdIdArr, extyNmArr, inputBoxAtArr | redirect / ModelAndView | QustnrQestnController.insert (GenericController) | 등록 처리 |
| 19 | CPW_070601_04 | /cobz/qustnrqestn/list.do | POST | form submit(POST) | qestnKndCdId, qestnNm, answerTyCdId, useAt, qestnRm, extyTyCdIdArr, extyNmArr, inputBoxAtArr | ModelAndView → QustnrQestnList | QustnrQestnController.list (GenericController) | 목록 조회 |
| 20 | CPW_070601_04 | /cobz/qustnrqestn/update.do | POST | form submit(POST) | qestnKndCdId, qestnNm, answerTyCdId, useAt, qestnRm, extyTyCdIdArr, extyNmArr, inputBoxAtArr | redirect / ModelAndView | QustnrQestnController.update (GenericController) | 수정 처리 |
| 21 | CPW_070601_04 | /cpsol/cm/targetdept/delete.do | POST | form submit(POST) | qestnKndCdId, qestnNm, answerTyCdId, useAt, qestnRm, extyTyCdIdArr, extyNmArr, inputBoxAtArr | redirect / ModelAndView | - | 삭제 처리 |
| 22 | CPW_070601_04 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 업로드 |
| 23 | CPW_070601_05 | /cobz/qustnrqestn/view.do | POST | 화면 진입(GET/POST) | extyTyCdNm, 첨부파일, qestnKndCdNm, qestnNm, answerTyCdNm, qestnRm, 첨부파일 | ModelAndView → QustnrQestnView | QustnrQestnController.view (GenericController) | 상세 조회 |
| 24 | CPW_070601_05 | /cobz/qustnrqestn/delete.do | POST | form submit(POST) | extyTyCdNm, 첨부파일, qestnKndCdNm, qestnNm, answerTyCdNm, qestnRm, 첨부파일 | redirect / ModelAndView | QustnrQestnController.delete (GenericController) | 삭제 처리 |
| 25 | CPW_070601_05 | /cobz/qustnrqestn/modify.do | POST | form submit(POST) | extyTyCdNm, 첨부파일, qestnKndCdNm, qestnNm, answerTyCdNm, qestnRm, 첨부파일 | ModelAndView → QustnrQestnRegist | QustnrQestnController.modify (GenericController) | 수정 화면 |
| 26 | CPW_070601_05 | /cobz/qustnrqestn/regist.do | POST | form submit(POST) | extyTyCdNm, 첨부파일, qestnKndCdNm, qestnNm, answerTyCdNm, qestnRm, 첨부파일 | ModelAndView → QustnrQestnRegist | QustnrQestnController.regist (GenericController) | 등록 화면 |
| 27 | CPW_070601_05 | /cobz/qustnrqestn/search.do | POST | 스크립트 처리 | - | ModelAndView → QustnrQestnList | QustnrQestnController.search (GenericController) | 목록 조회 |
| 28 | CPW_070601_05 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 29 | CPW_070601_05 | /file/imageFileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.imageFileList | 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_070601_01 | list | /api/cobz/qustnrqestn | GET | ?srchQestnKndCdId&srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [qestnKndCdNm, qestnNm, answerTyCdNm, useAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070601_01 | /cobz/qustnrqestn/preview.do | /api/cobz/qustnrqestn/preview | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_02 | list | /api/cobz/qustnrqestn/popup | GET | ?srchQestnKndCdId&srchAnswerTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [checkbox, qestnKndCdNm, qestnId, answerTyCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070601_02 | /cobz/qustnrqestn/ajaxList.do | /api/cobz/qustnrqestn | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070601_03 | arrList, qlist, rlist | /api/cobz/qustnrqestn | GET | - | 화면 표시 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_03 | /cobz/qustnrqestn/ajaxQestnList.do | /api/cobz/qustnrqestn/qestnList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_03 | /file/imageView.do | /api/file/imageView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_04 | elist, qustnrQesntVO, qustnrQestnVO, registFlag | /api/cobz/qustnrqestn/{qestnId} | GET | path: qestnId | { qustnrQestnVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_04 | /cobz/qustnrqestn/insert.do | /api/cobz/qustnrqestn | POST | QustnrQestnRegistReq(JSON) | { qestnId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_04 | /cobz/qustnrqestn/update.do | /api/cobz/qustnrqestn/{qestnId} | PUT | QustnrQestnRegistReq(JSON) | { qestnId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_04 | /cpsol/cm/targetdept/delete.do | /api/cobz/qustnrqestn/{qestnId} | DELETE | path: qestnId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_05 | elist, qlist, qustnrQestnVO, rlist | /api/cobz/qustnrqestn/{qestnId} | GET | path: qestnId | { qustnrQestnVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_05 | /cobz/qustnrqestn/delete.do | /api/cobz/qustnrqestn/{qestnId} | DELETE | path: qestnId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070601_05 | /cobz/qustnrqestn/search.do | /api/cobz/qustnrqestn/search | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_905 | 질문종류 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_905 | TanStack Query, 세션 동안 유지(제안) |
| COM_906 | 답변타입 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_906 | TanStack Query, 세션 동안 유지(제안) |
| COM_907 | 보기유형 타입 | JSP/JS에 코드값 하드코딩(COM_907_001 등) | /api/codes/COM_907 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_070601_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_070601_04 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070601_05 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | CPW_070601_01 | CPW_070601_02 | CPW_070601_03 | CPW_070601_04 | CPW_070601_05 | 비고 |
|---|---|---|---|---|---|---|---|
| TB_COBZ_QUSTNR_EXTY | 설문 답변 보기유형 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_QUSTNR_QESTN | 설문 질문 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_QUSTNR_PLAN_EXTY | 설문 답변 보기유형 | R | R | R | R | R |  |
| TB_COBZ_QUSTNR_PLAN_QESTN | 설문 계획_질문 | R | R | R | R | R |  |
| TB_COCM_FILE | 첨부파일 | R | R | R | R | R | 첨부파일 |
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_070601_01 | QustnrQestnController | QustnrQestnServiceImpl | QustnrQestnMapper, QustnrExtyMapper | cobz/qustnr/QustnrQestnMapper.xml |
| CPW_070601_01 | QustnrQestnController | QustnrExtyServiceImpl | QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |
| CPW_070601_02 | QustnrQestnController | QustnrQestnServiceImpl | QustnrQestnMapper, QustnrExtyMapper | cobz/qustnr/QustnrQestnMapper.xml |
| CPW_070601_02 | QustnrQestnController | QustnrExtyServiceImpl | QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |
| CPW_070601_03 | QustnrQestnController | QustnrQestnServiceImpl | QustnrQestnMapper, QustnrExtyMapper | cobz/qustnr/QustnrQestnMapper.xml |
| CPW_070601_03 | QustnrQestnController | QustnrExtyServiceImpl | QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |
| CPW_070601_04 | QustnrQestnController | QustnrQestnServiceImpl | QustnrQestnMapper, QustnrExtyMapper | cobz/qustnr/QustnrQestnMapper.xml |
| CPW_070601_04 | QustnrQestnController | QustnrExtyServiceImpl | QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |
| CPW_070601_05 | QustnrQestnController | QustnrQestnServiceImpl | QustnrQestnMapper, QustnrExtyMapper | cobz/qustnr/QustnrQestnMapper.xml |
| CPW_070601_05 | QustnrQestnController | QustnrExtyServiceImpl | QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cobz/qustnrqestn | ?srchQestnKndCdId&srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | QustnrQestnController.list → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | { items: [qestnKndCdNm, qestnNm, answerTyCdNm, useAt], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/preview | - | QustnrQestnController.preview → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/popup | ?srchQestnKndCdId&srchAnswerTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | QustnrQestnController.popupList → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | { items: [checkbox, qestnKndCdNm, qestnId, answerTyCdNm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn | 검색 조건 쿼리 | QustnrQestnController.ajaxList → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn | - | QustnrQestnController.preview → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | 화면 표시 데이터 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/qestnList | - | QustnrQestnController.ajaxQestnList → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/file/imageView | - | FileController.imageView → FileServiceImpl → FileMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/{qestnId} | path: qestnId | QustnrQestnController.delete → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn | QustnrQestnRegistReq(JSON) | QustnrQestnController.insert → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | { qestnId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/{qestnId} | QustnrQestnRegistReq(JSON) | QustnrQestnController.update → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | { qestnId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/search | - | QustnrQestnController.search → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_070601_04 | 데이터 존재 여부에 따른 표시: !empty qustnrQestnVO.qestnId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/qustnr/QustnrQestnRegist.jsp:L238 |
| BR-002 | 전 화면 | insertExty() — 보기유형 입력 [코드: COM_907_001(텍스트), COM_907_002(첨부파일)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrQestnServiceImpl.java:L59 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 질문종류(qestnKndCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrQestnRegist.jsp:L15 |
| 질문명(qestnNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrQestnRegist.jsp:L15 |
| 답변타입(answerTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrQestnRegist.jsp:L15 |
| 보기유형(목록(표)) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrQestnRegist.jsp:L15 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrQestnRegist.jsp:L15 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 보기유형명은 필수입력입니다. | alert() → Toast | cobz/qustnr/QustnrQestnRegist.jsp:L303 |
| MSG-002 | 알림 | 파일 첨부는 필수입니다. | alert() → Toast | cobz/qustnr/QustnrQestnRegist.jsp:L308 |
| MSG-003 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cobz/qustnr/QustnrQestnRegist.jsp:L317 |
| MSG-004 | 서버 | 질문 목록 (qustnr.qestnPopupTitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 질문 미리보기 (qustnr.qestnPreviewTitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 질문관리 목록 (/cobz/qustnrqestn/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070601_01 |
| 질문관리 검색 (/cobz/qustnrqestn/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070601_02 |
| 질문관리 상세조회 (/cobz/qustnrqestn/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070601_03 |
| 질문관리 등록화면 (/cobz/qustnrqestn/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_070601_04 |
| 질문관리 수정화면 (/cobz/qustnrqestn/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_070601_05 |
| 질문관리 등록처리 (/cobz/qustnrqestn/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070601_06 |
| 질문관리 수정처리 (/cobz/qustnrqestn/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070601_07 |
| 질문관리 삭제처리 (/cobz/qustnrqestn/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_070601_08 |
| 질문관리 팝업 목록 (/cobz/qustnrqestn/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070601_09 |
| 질문관리 미리보기 (/cobz/qustnrqestn/preview.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070601_10 |
| 질문관리 ajax 질문 목록 (/cobz/qustnrqestn/ajaxQestnList.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070601_11 |
| [삭제] 버튼 (CPW_070601_04) | X | 조건부 | 조건부 | JSP <c:if> !empty qustnrQestnVO.qestnId | cobz/qustnr/QustnrQestnRegist.jsp:L238 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 34곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: ajaxPageUnit, answerTyCdNm, extySnArr, id, planId, qestnId, qestnKndCdNm, qestnNm, sn, srchPage, srchTy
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
| CPW_070601_01 | /cobz/qustnrqestn/list.do, /cobz/qustnrqestn/search.do | /cobz/qustnrqestn | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070601_02 | /cobz/qustnrqestn/popup/list.do, /cobz/qustnrqestn/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_070601_03 | /cobz/qustnrqestn/preview.do | /cobz/qustnrqestn | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070601_04 | /cobz/qustnrqestn/regist.do, /cobz/qustnrqestn/modify.do | /cobz/qustnrqestn/new , /cobz/qustnrqestn/:qestnId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070601_05 | /cobz/qustnrqestn/view.do | /cobz/qustnrqestn/:qestnId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_070601_01, CPW_070601_02 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_070601_01, CPW_070601_02, CPW_070601_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_070601_01, CPW_070601_02 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CPW_070601_01, CPW_070601_02, CPW_070601_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_070601_01, CPW_070601_04, CPW_070601_05 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_070601_03, CPW_070601_05 |  |
| 공통 | <ImageFileList /> | c:import /file/imageFileList.do | CPW_070601_03, CPW_070601_05 |  |
| 공통 | <ConfirmModal /> | confirm() | CPW_070601_04 |  |
| 업무 | <QustnrQestnList /> | cobz/qustnr/QustnrQestnList.jsp | CPW_070601_01 | 목록 |
| 업무 | <QustnrQestnPopupList /> | cobz/qustnr/QustnrQestnPopupList.jsp | CPW_070601_02 | 팝업 |
| 업무 | <QustnrQestnPreview /> | cobz/qustnr/QustnrQestnPreview.jsp | CPW_070601_03 | 기타 |
| 업무 | <QustnrQestnRegist /> | cobz/qustnr/QustnrQestnRegist.jsp | CPW_070601_04 | 등록·수정 |
| 업무 | <QustnrQestnView /> | cobz/qustnr/QustnrQestnView.jsp | CPW_070601_05 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_070601_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_070601_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_070601_02 | 동기 Ajax(async:false)로 처리 중 화면 멈춤 | 비동기 호출 + 로딩 표시 + 버튼 중복 클릭 방지 | 응답성·안정성 개선 | 상 |
| UX-004 | CPW_070601_02 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-005 | CPW_070601_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-006 | CPW_070601_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-007 | CPW_070601_04 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-008 | CPW_070601_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-009 | CPW_070601_05 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |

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

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_070601_01, CPW_070601_02, CPW_070601_03, CPW_070601_04, CPW_070601_05 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_070601_01 | REQ-FN-CPW_070601_01-001 — 검색 조건(질문종류, 사용여부)으로 질문 관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_01 | REQ-FN-CPW_070601_01-002 — '검색 결과 총 n 건' 목록에 질문종류, 질문명, 답변타입, 사용여부 컬럼을 표시해야 한다 (정렬: 질문종류, 질문명, 답변타입, 사용여부) · 서버 페이징 지 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_01 | REQ-FN-CPW_070601_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrqestn/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_01 | REQ-FN-CPW_070601_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrqestn/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_01 | REQ-FN-CPW_070601_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_01 | REQ-SC-CPW_070601_01-008 — 버튼유형(COM_020) 권한에 따라 [신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_02 | REQ-FN-CPW_070601_02-001 — 검색 조건(질문종류, 답변타입)으로 질문 관리 팝업 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_02 | REQ-FN-CPW_070601_02-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 질문종류, 질문명, 답변타입 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_02 | REQ-FN-CPW_070601_02-003 — '검색 결과 선택된 리스트' 목록에 질문종류, 질문명, 답변타입, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_02 | REQ-FN-CPW_070601_02-004 — [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cobz/qustnrqestn/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_02 | REQ-FN-CPW_070601_02-005 — [선택] 기능을 제공해야 한다 — 선택 값 넘겨주기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_02 | REQ-FN-CPW_070601_02-006 — 목록 행 선택 시 '선택 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-001 — '목록' 목록에 보기유형 타입, 보기유형명, 입력박스여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-002 — 질문종류, 질문명, 답변타입, 보기유형, 사용여부, 비고 항목을 입력·수정해야 한다 (필수: 질문종류, 질문명, 답변타입, 보기유형, 사용여부). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-003 — [추가] 기능을 제공해야 한다 — 업로드 (/file/fileUploadArr.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-004 — [삭제] 기능을 제공해야 한다 — 삭제. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrqestn/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-006 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/qustnrqestn/insert.do, /cobz/qustnrqestn/update.do) | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpsol/cm/targetdept/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-BR-CPW_070601_04-010 — 데이터 존재 여부에 따른 표시 조건에서만 [삭제] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (!empty qustnrQestnVO.qestnId). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-BR-CPW_070601_04-011 — 필수 항목(질문종류, 질문명, 답변타입, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-SC-CPW_070601_04-012 — 버튼유형(COM_020) 권한에 따라 [목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_04 | REQ-FN-CPW_070601_04-013 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_05 | REQ-FN-CPW_070601_05-001 — 질문종류, 질문명, 답변타입, 보기유형, 사용여부, 비고 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_05 | REQ-FN-CPW_070601_05-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrqestn/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_05 | REQ-FN-CPW_070601_05-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrqestn/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_05 | REQ-FN-CPW_070601_05-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/qustnrqestn/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_05 | REQ-FN-CPW_070601_05-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/qustnrqestn/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070601_05 | REQ-SC-CPW_070601_05-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

