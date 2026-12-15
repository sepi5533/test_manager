# JSP → React 전환 요구사항 정의서 — CPW_040301 제·개정 등록

> 근거: `blueit/docs/screen_analize.pdf` 4.7 법무지원(관리부서) No.58 · 메뉴 ID CPW_040301 · 진입 URL `/cplw/lrgif/list.do`  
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
| 포함 범위 | CPW_040301 메뉴(법무지원 > 법령관리 > 제·개정 등록) 화면 JSP 9본: CplwLrgIfCmprPopupView, CplwLrgIfLawAllPopupView, CplwLrgIfLawPopupView, CplwLrgIfList, CplwLrgIfMasterLawPopupView, CplwLrgIfRegist, CplwLrgIfView, CplwLrgCtgryRegistPopup, CplwLrgSortRegistPopup |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 법규구분코드 | 공통코드 CPW_917 — 법령, 행정규칙 |
| 세부구분코드 | 공통코드 CPW_914 — 장, 절, 조, 항, 호, 목, 편, 관 |
| 인터페이스 로그 결과 | 공통코드 COM_041 — 성공, 실패 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_040301_01 | 제·개정 등록 팝업 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfCmprPopupView.jsp | /cplw/lrgif/CplwLrgIfCmprView.do | CplwLrgIfController.CplwLrgIfCmprView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_040301_02 | 제·개정 등록 팝업 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfLawAllPopupView.jsp | /cplw/lrgif/lawAllPopupView.do | CplwLrgIfController.lawAllPopupView() | 팝업 | N | 개선(모달) | 상 | 중 |  |
| CPW_040301_03 | 제·개정 등록 팝업 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfLawPopupView.jsp | /cplw/lrgif/selectPopupView.do | CplwLrgIfController.selectPopupView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_040301_04 | 제·개정 등록 목록 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfList.jsp | /cplw/lrgif/list.do, /cplw/lrgif/search.do | CplwLrgIfController.list(), CplwLrgIfController.list() | 목록 | N | 유지 | 상 | 상 | 엑셀 다운로드 |
| CPW_040301_05 | 제·개정 등록 팝업 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfMasterLawPopupView.jsp | /cplw/lrgif/masterPopupView.do | CplwLrgIfController.masterPopupView() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| CPW_040301_06 | 제·개정 등록 등록/수정 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfRegist.jsp | /cplw/lrgif/regist.do, /cplw/lrgif/modify.do | CplwLrgIfController.regist(), CplwLrgIfController.modify() | 등록·수정 | N | 유지 | 상 | 중 |  |
| CPW_040301_07 | 제·개정 등록 상세 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfView.jsp | /cplw/lrgif/view.do | CplwLrgIfController.view() | 상세 | N | 유지 | 상 | 중 |  |
| CPW_040301_08 | 제·개정 등록 팝업 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp | /cplw/lrgctgry/popup/regist.do | CplwLrgCtgryController.mngRegist() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPW_040301_09 | 제·개정 등록 팝업 | 법무지원 > 법령관리 > 제·개정 등록 | /WEB-INF/jsp/cplw/lrgsort/CplwLrgSortRegistPopup.jsp | /cplw/lrgsort/popup/regist.do | CplwLrgSortController.sortRegist() | 팝업 | N | 개선(모달) | 상 | 중 |  |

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

## 3. 화면 상세 분석

### 3.1 [CPW_040301_01] 제·개정 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_01 / 제·개정 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfCmprPopupView.jsp (95 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgIfController.CplwLrgIfCmprView → /cplw/lrgif/CplwLrgIfCmprView.do |
| 호출 파라미터 | inputId, infoId, lrgNm |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | - | cplw/lrgif/CplwLrgIfCmprPopupView.jsp:L27-L56 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 신규등록 공포번호/발령번호 : | artclInfo | 출력(그리드) | - | - | - | ${resultList[].artclInfo} | - | 목록 표 #1 L27 |
| 2 | 공포번호/발령번호 : | artclInfoBasis | 출력(그리드) | - | - | - | ${resultList[].artclInfoBasis} | - | 목록 표 #1 L27 |
| 3 | 조항번호 | artclInfo | 출력(그리드) | - | - | - | ${resultList[].artclInfo} | - | 목록 표 #1 L27 |
| 4 | 법규내용 | artclInfoRecent | 출력(그리드) | - | - | - | ${resultList[].artclInfoRecent} | - | 목록 표 #1 L27 |
| 5 | 조항번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L27 |
| 6 | 법규내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L27 |
| 7 | inputId | inputId | hidden | - | - | - | ${cplwLrgIfVO.inputId} | - | 화면 간 전달 값 · L6 |
| 8 | infoId | infoId | hidden | - | - | - | ${cplwLrgIfVO.infoId} | - | 화면 간 전달 값 · L7 |
| 9 | lrgNm | lrgNm | hidden | - | - | - | ${cplwLrgIfVO.lrgNm} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.prmlgtNoBasis ne '0' && !empty r.prmlgtNoBasis}"> | 데이터 존재 여부에 따른 표시 — r.prmlgtNoBasis ne '0' && !empty r.prmlgtNoBasis | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L24 |
| JSTL <c:if> | <c:if test="${r.prmlgtNoRecent ne '0' && !empty r.prmlgtNoRecent}"> | 데이터 존재 여부에 따른 표시 — r.prmlgtNoRecent ne '0' && !empty r.prmlgtNoRecent | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L25 |
| JSTL <c:if> | <c:if test="${prmlgtNoBasis eq '0'}"> | 조건부 표시 — prmlgtNoBasis eq '0' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${prmlgtNoBasis ne '0'}"> | 조건부 표시 — prmlgtNoBasis ne '0' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${!empty r.artclInfoBasis}"> | 데이터 존재 여부에 따른 표시 — !empty r.artclInfoBasis | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L49 |
| JSTL <c:if> | <c:if test="${!empty r.artclInfoRecent}"> | 데이터 존재 여부에 따른 표시 — !empty r.artclInfoRecent | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L51 |
| JSTL <c:set> | <c:set var="prmlgtNoBasis" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L21 |
| JSTL <c:set> | <c:set var="prmlgtNoRecent" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L22 |
| JSTL <c:set> | <c:set var="prmlgtNoBasis" value="${r.prmlgtNoBasis}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L24 |
| JSTL <c:set> | <c:set var="prmlgtNoRecent" value="${r.prmlgtNoRecent}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L25 |
| JSTL <c:forEach> | <c:forEach items="${resultList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L23 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cplwLrgIfVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (inputId, infoId, lrgNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L76 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L62 |

화면 스크립트 함수: `fn_viewLaw()` L72, `fn_selectInputViewPopup()` L79

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_01-001 | FN | '표 #1' 목록에 신규등록 공포번호/발령번호 :, 공포번호/발령번호 :, 조항번호, 법규내용, 조항번호, 법규내용 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_040301_01-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_040301_01-003 | DT | 화면에서 사용하는 서버 요청 3건(/cplw/lrgif/CplwLrgIfCmprView.do, /cplw/lrg/lrgPopupView.do, /cplw/lrgif/selectPopupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.2 [CPW_040301_02] 제·개정 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_02 / 제·개정 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfLawAllPopupView.jsp (260 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgIfController.lawAllPopupView → /cplw/lrgif/lawAllPopupView.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | -, - | 항목 2개 | cplw/lrgif/CplwLrgIfLawAllPopupView.jsp:L101-L107 |

**③ 입력 항목 / 출력 항목**

_해당 없음_

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T1'}"> | 조건부 표시 — provision.lrgSe eq 'T1' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T2'}"> | 조건부 표시 — provision.lrgSe eq 'T2' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L21 |
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T3'}"> | 조건부 표시 — provision.lrgSe eq 'T3' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L24 |
| JSTL <c:if> | <c:if test="${provision.lrgSe eq 'T4'}"> | 조건부 표시 — provision.lrgSe eq 'T4' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:if> | <c:if test="${mastr.lrgCdId eq 'CPW_917_001'}"> | 업무 상태(코드)에 따른 표시 분기 — mastr.lrgCdId eq 'CPW_917_001'(법령) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L94 |
| JSTL <c:if> | <c:if test="${result.detailSeCdId eq 'CPW_914_001' \|\| result.detailSeCdId eq 'CPW_914_003'}"> | 업무 상태(코드)에 따른 표시 분기 — result.detailSeCdId eq 'CPW_914_001'(장) \|\| result.detailSeCdId eq 'CPW_914_003'(조) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L114 |
| JSTL <c:if> | <c:if test="${result.detailSeCdId eq 'CPW_914_001' \|\| result.detailSeCdId eq 'CPW_914_002' \|\| result.detailSeCdId eq 'CPW_914_007' \|\| result.detailSeCdId eq 'CPW_914_008'}"> | 업무 상태(코드)에 따른 표시 분기 — result.detailSeCdId eq 'CPW_914_001'(장) \|\| result.detailSeCdId eq 'CPW_914_002'(절) \|\| result.detailSeCdId eq 'CPW_914_007'(편) \|\| result.detailSeCdId eq 'CPW_914_008'(관) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L118 |
| JSTL <c:if> | <c:if test="${not empty adrueList}"> | 데이터 존재 여부에 따른 표시 — not empty adrueList | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L126 |
| JSTL <c:if> | <c:if test="${not empty attlistList}"> | 데이터 존재 여부에 따른 표시 — not empty attlistList | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L140 |
| JSTL <c:if> | <c:if test="${result.detailSeCdId eq 'CPW_914_003'}"> | 업무 상태(코드)에 따른 표시 분기 — result.detailSeCdId eq 'CPW_914_003'(조) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L190 |
| JSTL <c:set> | <c:set var="grpArtclPu" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L13 |
| JSTL <c:set> | <c:set var="grpArtclJa" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L14 |
| JSTL <c:set> | <c:set var="grpArtclJu" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L15 |
| JSTL <c:set> | <c:set var="grpArtclGa" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L16 |
| JSTL <c:set> | <c:set var="grpArtclPu" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L19 |
| JSTL <c:set> | <c:set var="grpArtclJa" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L22 |
| JSTL <c:set> | <c:set var="grpArtclJu" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L25 |
| JSTL <c:set> | <c:set var="grpArtclGa" value="${provision.lrgDiv}_${provision.artclInfo}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L28 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T1'}"> | 조건부 표시 — provision.lrgSe eq 'T1' | 삼항 연산자/switch 렌더링 | L31 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T2'}"> | 조건부 표시 — provision.lrgSe eq 'T2' | 삼항 연산자/switch 렌더링 | L41 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T3'}"> | 조건부 표시 — provision.lrgSe eq 'T3' | 삼항 연산자/switch 렌더링 | L52 |
| JSTL <c:choose>/<c:when> | <c:when test="${provision.lrgSe eq 'T4'}"> | 조건부 표시 — provision.lrgSe eq 'T4' | 삼항 연산자/switch 렌더링 | L63 |
| JSTL <c:forEach> | <c:forEach items="${provisionList}" var="provision"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L17 |
| JSTL <c:forEach> | <c:forEach items="${regltnList}" var="result"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L113 |
| JSTL <c:forEach> | <c:forEach items="${adrueList}" var="result"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L130 |
| JSTL <c:forEach> | <c:forEach items="${attlistList}" var="result"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L144 |
| <spring:message> | 다국어 메시지 키 5건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form> | <form> | HTML 폼 제출 | React Hook Form + API 호출(DTO) | L4 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${mastr.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L104 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L224 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L93 |

화면 스크립트 함수: `fn_viewArtcl()` L234

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_02-001 | FN | -, - 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_040301_02-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_040301_02-003 | DT | 화면에서 사용하는 서버 요청 1건(/cplw/lrgif/lawAllPopupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040301_02-004 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |

### 3.3 [CPW_040301_03] 제·개정 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_03 / 제·개정 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfLawPopupView.jsp (73 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgIfController.selectPopupView → /cplw/lrgif/selectPopupView.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 조항번호, 조항번호, 법규제목, 법규제목, 제·개정유형, 제·개정유형, 시행일자, 변경여부, 시행일자, 변경여부, 법규내용, 법규내용, 참고, 참고 | 항목 14개 | cplw/lrgif/CplwLrgIfLawPopupView.jsp:L10-L69 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 조항번호 | artclInfo | 표시(조회) | - | - | - | ${resultBasis.artclInfo} | - | 출력 · 표 #1 L10 |
| 2 | 조항번호 | artclInfo | 표시(조회) | - | - | - | ${resultRecent.artclInfo} | - | 출력 · 표 #1 L10 |
| 3 | 법규제목 | provsSj | 표시(조회) | - | - | - | ${resultBasis.provsSj} | - | 출력 · 표 #1 L10 |
| 4 | 법규제목 | provsSj | 표시(조회) | - | - | - | ${resultRecent.provsSj} | - | 출력 · 표 #1 L10 |
| 5 | 제·개정유형 | provsReformNm | 표시(조회) | - | - | - | ${resultBasis.provsReformNm} | - | 출력 · 표 #1 L10 |
| 6 | 제·개정유형 | provsReformNm | 표시(조회) | - | - | - | ${resultRecent.provsReformNm} | - | 출력 · 표 #1 L10 |
| 7 | 시행일자 | provsOpertnDt | 표시(조회) | - | - | date | ${resultBasis.provsOpertnDt} | - | 출력 · 표 #1 L10 |
| 8 | 변경여부 | changeAt | 표시(조회) | - | - | - | ${resultBasis.changeAt} | - | 출력 · 표 #1 L10 |
| 9 | 시행일자 | provsOpertnDt | 표시(조회) | - | - | date | ${resultRecent.provsOpertnDt} | - | 출력 · 표 #1 L10 |
| 10 | 변경여부 | changeAt | 표시(조회) | - | - | - | ${resultRecent.changeAt} | - | 출력 · 표 #1 L10 |
| 11 | 법규내용 | provsCn | 표시(조회) | - | - | - | ${resultBasis.provsCn} | - | 출력 · 표 #1 L10 |
| 12 | 법규내용 | provsCn | 표시(조회) | - | - | - | ${resultRecent.provsCn} | - | 출력 · 표 #1 L10 |
| 13 | 참고 | referDta | 표시(조회) | - | - | - | ${resultBasis.referDta} | - | 출력 · 표 #1 L10 |
| 14 | 참고 | referDta | 표시(조회) | - | - | - | ${resultRecent.referDta} | - | 출력 · 표 #1 L10 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty resultBasis.prmlgtNo}"> | 데이터 존재 여부에 따른 표시 — !empty resultBasis.prmlgtNo | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L22 |
| JSTL <c:if> | <c:if test="${!empty resultRecent.prmlgtNo}"> | 데이터 존재 여부에 따른 표시 — !empty resultRecent.prmlgtNo | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L23 |
| JSTL <c:if> | <c:if test="${!empty resultBasis.provsSj}"> | 데이터 존재 여부에 따른 표시 — !empty resultBasis.provsSj | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L31 |
| JSTL <c:if> | <c:if test="${!empty resultBasis.provsReformNm}"> | 데이터 존재 여부에 따른 표시 — !empty resultBasis.provsReformNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L39 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="cplwLrgIfVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${resultBasis.provsOpertnDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L49 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_03-001 | FN | 조항번호, 조항번호, 법규제목, 법규제목, 제·개정유형, 제·개정유형, 시행일자, 변경여부, 시행일자, 변경여부, 법규내용, 법규내용, 참고, 참고 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_040301_03-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_040301_03-003 | DT | 화면에서 사용하는 서버 요청 1건(/cplw/lrgif/selectPopupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.4 [CPW_040301_04] 제·개정 등록 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_04 / 제·개정 등록 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfList.jsp (222 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cplw/lrgif/list.do); CplwLrgIfController.list → /cplw/lrgif/list.do; CplwLrgIfController.list → /cplw/lrgif/search.do |
| 호출 파라미터 | lrgIfId, successAt |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대분류명, 중분류명, 법규구분, 연계 상태, 반영여부, 사용여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 8개 · 조회 시 goAction/ajax 호출 | cplw/lrgif/CplwLrgIfList.jsp:L9-L72 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(9개 컬럼), 페이징 | - | cplw/lrgif/CplwLrgIfList.jsp:L83-L135 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cplw/lrgif/CplwLrgIfList.jsp:L136 |
| 버튼 영역 | 검색, 분류관리, 법규 정렬, 엑셀다운, 전체 연계 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lrgif/CplwLrgIfList.jsp:L66-L78 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대분류명 | srchBestUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLrgIfVO.srchBestUpperLrgCtgryId} | 공통코드 1(코드) | 검색 조건 · L13 |
| 2 | 중분류명 | srchUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLrgIfVO.srchUpperLrgCtgryId} | 공통코드 2;${srchUpperLrgCtgryId}(코드) | 검색 조건 · L19 |
| 3 | 법규구분 | srchLrgCdId | 선택(콤보) | N | - | - | ${cplwLrgIfVO.srchLrgCdId} | 공통코드 CPW_917(법규구분코드) | 검색 조건 · L25 |
| 4 | 연계 상태 | srchResultSttusCdId | 선택(콤보) | N | - | - | ${cplwLrgIfVO.srchResultSttusCdId} | 공통코드 COM_041(인터페이스 로그 결과) | 검색 조건 · L29 |
| 5 | 반영여부 | srchReflctAt | 선택(콤보) | N | 전체 | - | ${cplwLrgIfVO.srchReflctAt} | 고정 옵션 | 검색 조건 · L33 |
| 6 | 사용여부 | srchUseAt | 선택(콤보) | N | 전체 | - | ${cplwLrgIfVO.srchUseAt} | 고정 옵션 | 검색 조건 · L42 |
| 7 | 검색구분 | srchTy | 선택(콤보) | N | 법규명 | - | ${cplwLrgIfVO.srchTy} | 고정 옵션 | 검색 조건 · L55 |
| 8 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cplwLrgIfVO.srchWrd} | - | 검색 조건 · L62 |
| 9 | 대분류 | bestUpperLrgCtgryNm | 출력(그리드) | - | - | - | ${list[].bestUpperLrgCtgryNm} | - | 목록 표 #1 L83 |
| 10 | 중분류 | upperLrgCtgryNm | 출력(그리드) | - | - | - | ${list[].upperLrgCtgryNm} | - | 목록 표 #1 L83 |
| 11 | 법규명 | lrgNm | 출력(그리드) | - | - | - | ${list[].lrgNm} | - | 목록 표 #1 L83 |
| 12 | 법규구분 | target | 출력(그리드) | - | - | - | ${list[].target} | - | 목록 표 #1 L83 |
| 13 | 연계일자 | lastIfDe | 출력(그리드) | - | - | - | ${list[].lastIfDe} | - | 목록 표 #1 L83 |
| 14 | 연계 상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #1 L83 |
| 15 | 반영여부 | reflctAt | 출력(그리드) | - | - | - | ${list[].reflctAt} | - | 목록 표 #1 L83 |
| 16 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L83 |
| 17 | 수동연계 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L83 |
| 18 | lrgIfId | lrgIfId | hidden | - | - | - | ${cplwLrgIfVO.lrgIfId} | - | 화면 간 전달 값 · L6 |
| 19 | successAt | successAt | hidden | - | - | - | ${cplwLrgIfVO.successAt} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cplw/lrgif/search.do / goAction | 페이지 새로고침(목록 재조회) | cplw/lrgif/CplwLrgIfList.jsp:L66 |
| 2 | 분류관리 | click | 팝업 등록 화면 | 스크립트 처리(URL 참조) | /cplw/lrgctgry/popup/regist.do / fn_itemMng | 화면 내 처리 | cplw/lrgif/CplwLrgIfList.jsp:L75, cplw/lrgif/CplwLrgIfList.jsp:L172 |
| 3 | 법규 정렬 | click | 팝업 등록 화면 | 스크립트 처리(URL 참조) | /cplw/lrgsort/popup/regist.do / fn_sortMng | 화면 내 처리 | cplw/lrgif/CplwLrgIfList.jsp:L76, cplw/lrgif/CplwLrgIfList.jsp:L178 |
| 4 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cplw/lrgif/exceldown.do / goAction | 엑셀 파일 다운로드 | cplw/lrgif/CplwLrgIfList.jsp:L77 |
| 5 | 전체 연계 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_allLrgIf() | 화면 내 처리 | cplw/lrgif/CplwLrgIfList.jsp:L78 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cplwLrgIfVO.srchBestUpperLrgCtgryId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLrgIfVO.srchBestUpperLrgCtgryId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| JSTL <c:if> | <c:if test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L128 |
| JSTL <c:set> | <c:set var="srchUpperLrgCtgryId" value="X"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L17 |
| JSTL <c:set> | <c:set var="srchUpperLrgCtgryId" value="${ cplwLrgIfVO.srchBestUpperLrgCtgryId }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L18 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 삼항 연산자/switch 렌더링 | L123 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L112 |
| <spring:message> | 다국어 메시지 키 36건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cplwLrgIfVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (lrgIfId, successAt) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchBestUpperLrgCtgryId" queryKey="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" paramVal="1"> | 공통 조회(com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" /> + 참조 데이터 API | L13 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchUpperLrgCtgryId" queryKey="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" paramVal="2;${srchUpperLrgCtgryId}"> | 공통 조회(com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" /> + 참조 데이터 API | L19 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchLrgCdId" queryKey="selectCodeList" paramVal="CPW_917"> | 공통코드 CPW_917(법규구분코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_917" /> + /api/codes/CPW_917 | L25 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultSttusCdId" queryKey="selectCodeList" paramVal="COM_041"> | 공통코드 COM_041(인터페이스 로그 결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_041" /> + /api/codes/COM_041 | L29 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L136 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L66 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L207 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L136 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L153 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L174 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L142 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L200 |

화면 스크립트 함수: `fn_itemMng()` L172, `fn_sortMng()` L178, `fn_view()` L184, `fn_callLrgIf()` L190, `fn_clearOption()` L196, `fn_setLevelList()` L205

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLrgCtgryRegistPopup (/cplw/lrgctgry/popup/regist.do) | 팝업 | lrgIfId, successAt | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CplwLrgSortRegistPopup (/cplw/lrgsort/popup/regist.do) | 팝업 | lrgIfId, successAt | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 엑셀 다운로드 (/cplw/lrgif/exceldown.do) | 호출 | lrgIfId, successAt | 파일 다운로드 | React: Blob 다운로드 |
| CplwLrgIfView (/cplw/lrgif/view.do) | 이동 | lrgIfId, successAt | 페이지 이동(form submit) | React: navigate(route, state) |
| 처리(callLrgIf) (/cplw/lrgif/callLrgIf.do) | 이동 | lrgIfId, successAt | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 처리(ajaxSelectLevelList) (/cplw/lrgctgry/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_04-001 | FN | 검색 조건(대분류명, 중분류명, 법규구분, 연계 상태, 반영여부, 사용여부, 검색구분, 검색어)으로 제·개정 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040301_04-002 | FN | '검색 결과 총 n 건' 목록에 대분류, 중분류, 법규명, 법규구분, 연계일자, 연계 상태, 반영여부, 사용여부, 수동연계 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040301_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrgif/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040301_04-004 | FN | [분류관리] 기능을 제공해야 한다 — 팝업 등록 화면 (/cplw/lrgctgry/popup/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040301_04-005 | FN | [법규 정렬] 기능을 제공해야 한다 — 팝업 등록 화면 (/cplw/lrgsort/popup/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_040301_04-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/lrgif/exceldown.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_040301_04-007 | FN | [전체 연계] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-5 |
| REQ-UI-CPW_040301_04-008 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CPW_040301_04-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040301_04-010 | DT | 화면에서 사용하는 서버 요청 9건(/cplw/lrgif/list.do, /cplw/lrgif/search.do, /cplw/lrgif/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040301_04-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 분류관리, 법규 정렬, 엑셀다운, 전체 연계] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040301_04-012 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.5 [CPW_040301_05] 제·개정 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_05 / 제·개정 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfMasterLawPopupView.jsp (47 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgIfController.masterPopupView → /cplw/lrgif/masterPopupView.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 법규구분, 공포일자/발령일자, 공포번호/발령번호, 소관부서명, 시행일자, 제·개정구분, 공포규정여부 | 항목 7개 | cplw/lrgif/CplwLrgIfMasterLawPopupView.jsp:L12-L43 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 법규구분 | lrgCdNm | 표시(조회) | - | - | - | ${result.lrgCdNm} | - | 출력 · 표 #1 L12 |
| 2 | 공포일자/발령일자 | prmlgtDe | 표시(조회) | - | - | date | ${result.prmlgtDe} | - | 출력 · 표 #1 L12 |
| 3 | 공포번호/발령번호 | prmlgtNo | 표시(조회) | - | - | - | ${result.prmlgtNo} | - | 출력 · 표 #1 L12 |
| 4 | 소관부서명 | jrsdMiryfcNm | 표시(조회) | - | - | - | ${result.jrsdMiryfcNm} | - | 출력 · 표 #1 L12 |
| 5 | 시행일자 | opertnDe | 표시(조회) | - | - | date | ${result.opertnDe} | - | 출력 · 표 #1 L12 |
| 6 | 제·개정구분 | reformNm | 표시(조회) | - | - | - | ${result.reformNm} | - | 출력 · 표 #1 L12 |
| 7 | 공포규정여부 | prmlgtLawAt | 표시(조회) | - | - | - | ${result.prmlgtLawAt} | - | 출력 · 표 #1 L12 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLrgIfVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:parseDate> | <fmt:parseDate value="${result.prmlgtDe}" var="prmlgtDe" pattern="yyyymmdd"> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L25 |
| <fmt:formatDate> | <fmt:formatDate value="${prmlgtDe}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L26 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

_해당 없음_

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_05-001 | FN | 법규구분, 공포일자/발령일자, 공포번호/발령번호, 소관부서명, 시행일자, 제·개정구분, 공포규정여부 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_040301_05-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_040301_05-003 | DT | 화면에서 사용하는 서버 요청 1건(/cplw/lrgif/masterPopupView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.6 [CPW_040301_06] 제·개정 등록 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_06 / 제·개정 등록 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfRegist.jsp (128 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgIfController.regist → /cplw/lrgif/regist.do; CplwLrgIfController.modify → /cplw/lrgif/modify.do |
| 호출 파라미터 | lrgIfId, inputId, lrgNm |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 대분류명, 중분류명, 법규명, 사용여부, 정렬번호 | 항목 5개 | cplw/lrgif/CplwLrgIfRegist.jsp:L16-L48 |
| 버튼 영역 | 목록, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lrgif/CplwLrgIfRegist.jsp:L53-L54 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대분류명 | bestUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLrgIfVO.bestUpperLrgCtgryId} | 공통코드 1;Y(코드) | 입력 · 표 #1 L16 |
| 2 | 중분류명 | upperLrgCtgryId | 선택(콤보) | Y | - | - | ${cplwLrgIfVO.upperLrgCtgryId} | - | 입력 · 표 #1 L16 |
| 3 | 법규명 | lrgNm | 표시(조회) | - | - | - | ${cplwLrgIfVO.lrgNm} | - | 출력 · 표 #1 L16 |
| 4 | 사용여부 | useAt | 라디오 | Y | - | - | ${cplwLrgIfVO.useAt} | - | 입력 · 표 #1 L16 |
| 5 | 정렬번호 | sortSn | 텍스트 | Y | - | - | ${cplwLrgIfVO.sortSn} | - | 입력 · 표 #1 L16 |
| 6 | lrgIfId | lrgIfId | hidden | - | - | - | ${cplwLrgIfVO.lrgIfId} | - | 화면 간 전달 값 · L8 |
| 7 | inputId | inputId | hidden | - | - | - | ${cplwLrgIfVO.inputId} | - | 화면 간 전달 값 · L9 |
| 8 | lrgNm | lrgNm | hidden | - | - | - | ${cplwLrgIfVO.lrgNm} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cplw/lrgif/list.do / goAction | 페이지 새로고침(목록 재조회) | cplw/lrgif/CplwLrgIfRegist.jsp:L53 |
| 2 | 저장 | click | 수정 처리 | form submit(POST) | /cplw/lrgif/update.do / fn_save | 처리 후 리다이렉트(PRG) | cplw/lrgif/CplwLrgIfRegist.jsp:L54, cplw/lrgif/CplwLrgIfRegist.jsp:L65 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L14 |
| <form:form> | <form:form commandName="cplwLrgIfVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 3건 (lrgIfId, inputId, lrgNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| 커스텀 태그 <ct:comm> | <ct:comm id="bestUpperLrgCtgryId" queryKey="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" paramVal="1;Y"> | 공통 조회(com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList" /> + 참조 데이터 API | L26 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLrgIfVO" staticJavascript="false" xhtml="true" cdata=" | Commons Validator 클라이언트 검증 스크립트 생성(cplwLrgIfVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L53 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L113 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L66 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L71 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L82 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L61 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L106 |

화면 스크립트 함수: `fn_save()` L65, `fn_view()` L78, `fn_masterViewPopup()` L85, `fn_viewLawAllPopupView()` L93, `fn_clearOption()` L102, `fn_setLevelList()` L111

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLrgIfList (/cplw/lrgif/list.do) | 이동 | lrgIfId, inputId, lrgNm | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cplw/lrgif/update.do) | 처리 | lrgIfId, inputId, lrgNm | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 처리(ajaxSelectLevelList) (/cplw/lrgctgry/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_06-001 | FN | 대분류명, 중분류명, 법규명, 사용여부, 정렬번호 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040301_06-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrgif/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040301_06-003 | FN | [저장] 기능을 제공해야 한다 — 수정 처리 (/cplw/lrgif/update.do). | 유지 | 상 | ④-2 |
| REQ-UI-CPW_040301_06-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040301_06-005 | DT | 화면에서 사용하는 서버 요청 8건(/cplw/lrgif/regist.do, /cplw/lrgif/modify.do, /cplw/lrgif/list.do, /cplw/lrgif/update.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040301_06-006 | BR | 필수 항목(중분류명, 사용여부, 정렬번호) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040301_06-007 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.7 [CPW_040301_07] 제·개정 등록 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_07 / 제·개정 등록 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgif/CplwLrgIfView.jsp (189 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgIfController.view → /cplw/lrgif/view.do |
| 호출 파라미터 | lrgIfId, inputId, lrgNm |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 법규 연계 이력 총 n 건 | 그리드(8개 컬럼) | 행 클릭: fn_view('<c:out value=; | cplw/lrgif/CplwLrgIfView.jsp:L71-L147 |
| 입력/표시 영역 — 표 #1 | 대분류명, 중분류명, 법규명, 사용여부, 정렬번호, 배치기간, 상태, 배치결과 | 항목 8개 | cplw/lrgif/CplwLrgIfView.jsp:L14-L58 |
| 버튼 영역 | 목록, 수정, ');" class="btn btn-primary btn_regist">연계 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lrgif/CplwLrgIfView.jsp:L63-L66 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 연계일자 | lrgIfDe | 출력(그리드) | - | - | - | ${list[].lrgIfDe} | - | 목록 표 #2 L71 |
| 2 | 연계 상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #2 L71 |
| 3 | 반영여부 | reflctAt | 출력(그리드) | - | - | - | ${list[].reflctAt} | - | 목록 표 #2 L71 |
| 4 | 배치기간 | lrgIfBgndt | 출력(그리드) | - | - | - | ${list[].lrgIfBgndt} | - | 목록 표 #2 L71 |
| 5 | 제·개정구분 | reformNm | 출력(그리드) | - | - | - | ${list[].reformNm} | - | 목록 표 #2 L71 |
| 6 | 공포일자/발령일자 | prmlgtDt | 출력(그리드) | - | - | - | ${list[].prmlgtDt} | - | 목록 표 #2 L71 |
| 7 | 기본정보 | resultSttusCdId | 출력(그리드) | - | - | - | ${list[].resultSttusCdId} | - | 목록 표 #2 L71 |
| 8 | 전문보기 | resultSttusCdId | 출력(그리드) | - | - | - | ${list[].resultSttusCdId} | - | 목록 표 #2 L71 |
| 9 | 대분류명 | bestUpperLrgCtgryNm | 표시(조회) | - | - | - | ${cplwLrgIfVO.bestUpperLrgCtgryNm} | - | 출력 · 표 #1 L14 |
| 10 | 중분류명 | upperLrgCtgryNm | 표시(조회) | - | - | - | ${cplwLrgIfVO.upperLrgCtgryNm} | - | 출력 · 표 #1 L14 |
| 11 | 법규명 | lrgNm | 표시(조회) | - | - | - | ${cplwLrgIfVO.lrgNm} | - | 출력 · 표 #1 L14 |
| 12 | 사용여부 | useAt | 표시(조회) | - | - | - | ${cplwLrgIfVO.useAt} | - | 출력 · 표 #1 L14 |
| 13 | 정렬번호 | sortSn | 표시(조회) | - | - | - | ${cplwLrgIfVO.sortSn} | - | 출력 · 표 #1 L14 |
| 14 | 배치기간 | lrgIfBgndt | 표시(조회) | - | - | - | ${cplwLrgIfVO.lrgIfBgndt} | - | 출력 · 표 #1 L14 |
| 15 | 배치기간 | lrgIfEnddt | 표시(조회) | - | - | - | ${cplwLrgIfVO.lrgIfEnddt} | - | 출력 · 표 #1 L14 |
| 16 | 상태 | resultSttusCdNm | 표시(조회) | - | - | - | ${cplwLrgIfVO.resultSttusCdNm} | - | 출력 · 표 #1 L14 |
| 17 | 배치결과 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L14 |
| 18 | lrgIfId | lrgIfId | hidden | - | - | - | ${cplwLrgIfVO.lrgIfId} | - | 화면 간 전달 값 · L6 |
| 19 | inputId | inputId | hidden | - | - | - | ${cplwLrgIfVO.inputId} | - | 화면 간 전달 값 · L7 |
| 20 | lrgNm | lrgNm | hidden | - | - | - | ${cplwLrgIfVO.lrgNm} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cplw/lrgif/search.do / goSrchList | 화면 내 처리 | cplw/lrgif/CplwLrgIfView.jsp:L63 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lrgif/modify.do / goAction | 페이지 이동(새로고침) | cplw/lrgif/CplwLrgIfView.jsp:L64 |
| 3 | ');" class="btn btn-primary btn_regist">연계 | click | 처리(callLrgIf) | form submit(POST) | /cplw/lrgif/callLrgIf.do / fn_callLrgIf | 페이지 이동(새로고침) | cplw/lrgif/CplwLrgIfView.jsp:L66, cplw/lrgif/CplwLrgIfView.jsp:L183 |
| 4 | 목록 행(표 #2) | click | 행 선택 → 처리(CplwLrgIfCmprView) | 스크립트 처리(URL 참조) | /cplw/lrgif/CplwLrgIfCmprView.do / fn_view | 화면 내 처리 | cplw/lrgif/CplwLrgIfView.jsp:L71 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cplwLrgIfVO.lrgIfBgndt \|\| !empty cplwLrgIfVO.lrgIfEnddt}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLrgIfVO.lrgIfBgndt \|\| !empty cplwLrgIfVO.lrgIfEnddt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L46 |
| JSTL <c:if> | <c:if test="${cplwLrgIfVO.useAt == 'Y'}"> | 조건부 표시 — cplwLrgIfVO.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L65 |
| JSTL <c:if> | <c:if test="${!empty r.lrgIfBgndt \|\| !empty r.lrgIfEnddt}"> | 데이터 존재 여부에 따른 표시 — !empty r.lrgIfBgndt \|\| !empty r.lrgIfEnddt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L107 |
| JSTL <c:if> | <c:if test="${r.resultSttusCdId eq 'COM_041_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.resultSttusCdId eq 'COM_041_001'(성공) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L121 |
| JSTL <c:choose>/<c:when> | <c:when test="${cplwLrgIfVO.useAt == 'Y'}"> | 조건부 표시 — cplwLrgIfVO.useAt == 'Y' | 삼항 연산자/switch 렌더링 | L35 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.reflctAt eq 'Y'}"> | 조건부 표시 — r.reflctAt eq 'Y' | 삼항 연산자/switch 렌더링 | L100 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.resultSttusCdId eq 'COM_041_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.resultSttusCdId eq 'COM_041_001'(성공) | 삼항 연산자/switch 렌더링 | L114 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L98 |
| <spring:message> | 다국어 메시지 키 26건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L12 |
| <form:form> | <form:form commandName="cplwLrgIfVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (lrgIfId, inputId, lrgNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${r.prmlgtDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L111 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L64 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L162 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L154 |

화면 스크립트 함수: `fn_view()` L158, `fn_masterViewPopup()` L165, `fn_viewLawAllPopupView()` L173, `fn_callLrgIf()` L183

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLrgIfList (/cplw/lrgif/search.do) | 이동 | lrgIfId, inputId, lrgNm | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLrgIfRegist (/cplw/lrgif/modify.do) | 이동 | lrgIfId, inputId, lrgNm | 페이지 이동(form submit) | React: navigate(route, state) |
| 처리(callLrgIf) (/cplw/lrgif/callLrgIf.do) | 이동 | lrgIfId, inputId, lrgNm | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLrgIfCmprPopupView (/cplw/lrgif/CplwLrgIfCmprView.do) | 이동 | lrgIfId, inputId, lrgNm | 페이지 이동(form submit) | React: navigate(route, state) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_07-001 | FN | '법규 연계 이력 총 n 건' 목록에 연계일자, 연계 상태, 반영여부, 배치기간, 제·개정구분, 공포일자/발령일자, 기본정보, 전문보기 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_040301_07-002 | FN | 대분류명, 중분류명, 법규명, 사용여부, 정렬번호, 배치기간, 상태, 배치결과 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040301_07-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrgif/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040301_07-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lrgif/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040301_07-005 | FN | [');" class="btn btn-primary btn_regist">연계] 기능을 제공해야 한다 — 처리(callLrgIf) (/cplw/lrgif/callLrgIf.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_040301_07-006 | FN | 목록 행 선택 시 '처리(CplwLrgIfCmprView)' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-DT-CPW_040301_07-007 | DT | 화면에서 사용하는 서버 요청 7건(/cplw/lrgif/view.do, /cplw/lrgif/search.do, /cplw/lrgif/modify.do, /cplw/lrgif/CplwLrgIfCmprView.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040301_07-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_040301_07-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정, ');" class="btn btn-primary btn_regist">연계] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.8 [CPW_040301_08] 제·개정 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_08 / 제·개정 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp (263 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgCtgryController.mngRegist → /cplw/lrgctgry/popup/regist.do |
| 호출 파라미터 | editTy, lrgCtgryId, lrgCtgryLevel, upperLrgCtgryId |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 분류선택, 중분류, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L7-L26 |
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L27-L67 |
| 버튼 영역 | 추가, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L22-L91 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 분류선택 | srchLrgCtgryLevel | 라디오 | N | - | - | ${cplwLrgCtgryVO.srchLrgCtgryLevel} | - | 검색 조건 · L11 |
| 2 | 중분류 | srchUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLrgCtgryVO.srchUpperLrgCtgryId} | - | 검색 조건 · L17 |
| 3 | 분류 구분 | lrgCtgryId | 출력(그리드) | - | - | - | ${list[].lrgCtgryId} | - | 목록 표 #1 L27 |
| 4 | 정렬번호 | sortSn | 출력(그리드) | - | - | - | ${list[].sortSn} | - | 목록 표 #1 L27 |
| 5 | 사용여부 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L27 |
| 6 | 삭제 | lowerCnt | 출력(그리드) | - | - | - | ${list[].lowerCnt} | - | 목록 표 #1 L27 |
| 7 | editTy | editTy | hidden | - | - | - | ${cplwLrgCtgryVO.editTy} | - | 화면 간 전달 값 · L46 |
| 8 | lrgCtgryId | lrgCtgryId | hidden | - | - | - | ${cplwLrgCtgryVO.lrgCtgryId} | - | 화면 간 전달 값 · L47 |
| 9 | lrgCtgryLevel | lrgCtgryLevel | hidden | - | - | - | ${cplwLrgCtgryVO.lrgCtgryLevel} | - | 화면 간 전달 값 · L48 |
| 10 | upperLrgCtgryId | upperLrgCtgryId | hidden | - | - | - | ${cplwLrgCtgryVO.upperLrgCtgryId} | - | 화면 간 전달 값 · L49 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addRow() | 화면 내 처리 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L22, cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L181 |
| 2 | 저장 | click | 비동기 처리(ajaxSaveList), 목록 조회 | Ajax form submit(동기, JSON) | /cplw/lrgctgry/ajaxSaveList.do, /cplw/lrgif/list.do / fn_save | 부모창 콜백 후 닫기 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L23, cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L221 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_delRow() | 화면 내 처리 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L91, cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L208 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.lowerCnt > 0}"> | 조건부 표시 — r.lowerCnt > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L54 |
| JSTL <c:if> | <c:if test="${r.useAt == 'Y'}"> | 조건부 표시 — r.useAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L55 |
| JSTL <c:if> | <c:if test="${r.useAt == 'N'}"> | 조건부 표시 — r.useAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L56 |
| JSTL <c:if> | <c:if test="${r.lowerCnt < 1}"> | 조건부 표시 — r.lowerCnt < 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L60 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L43 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cplwLrgCtgryVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 4건 (editTy, lrgCtgryId, lrgCtgryLevel, upperLrgCtgryId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L46 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L258 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L115 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L187 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L258 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L98 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L140 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L52 |

화면 스크립트 함수: `fn_selectLevel()` L108, `fn_clearOption()` L136, `fn_onChangeBestUpperCtgry()` L144, `fn_selectLevelList()` L149, `fn_addRow()` L181, `fn_delRow()` L208, `fn_save()` L221

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxSaveList) (/cplw/lrgctgry/ajaxSaveList.do) | 호출 | editTy, lrgCtgryId, lrgCtgryLevel, upperLrgCtgryId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CplwLrgIfList (/cplw/lrgif/list.do) | 부모창 이동 | editTy, lrgCtgryId, lrgCtgryLevel, upperLrgCtgryId | 부모창 form submit 후 닫기 | React: onClose 콜백에서 목록 재조회 |
| 비동기 처리(ajaxSelectLevelList) (/cplw/lrgctgry/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.goAction | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_08-001 | FN | 검색 조건(분류선택, 중분류)으로 제·개정 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040301_08-002 | FN | '표 #1' 목록에 분류 구분, 정렬번호, 사용여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040301_08-003 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_040301_08-004 | FN | [저장] 기능을 제공해야 한다 — 비동기 처리(ajaxSaveList), 목록 조회 (/cplw/lrgctgry/ajaxSaveList.do, /cplw/lrgif/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040301_08-005 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-UI-CPW_040301_08-006 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_040301_08-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040301_08-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040301_08-009 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/lrgctgry/popup/regist.do, /cplw/lrgctgry/ajaxSelectLevelList.do, /cplw/lrgctgry/ajaxSaveList.do, /cplw/lrgif/list.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040301_08-010 | SC | 버튼유형(COM_020) 권한에 따라 [추가, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.9 [CPW_040301_09] 제·개정 등록 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040301_09 / 제·개정 등록 팝업 |
| JSP 경로 | /WEB-INF/jsp/cplw/lrgsort/CplwLrgSortRegistPopup.jsp (205 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLrgSortController.sortRegist → /cplw/lrgsort/popup/regist.do |
| 호출 파라미터 | lrgIfId, upperLrgCtgryId |
| 화면 목적 | 관리부서 담당자가 제·개정 등록 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 대분류, 중분류, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L7-L23 |
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L24-L42 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L20 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 대분류 | srchBestUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLrgSortVO.srchBestUpperLrgCtgryId} | - | 검색 조건 · L10 |
| 2 | 중분류 | srchUpperLrgCtgryId | 선택(콤보) | N | - | - | ${cplwLrgSortVO.srchUpperLrgCtgryId} | - | 검색 조건 · L15 |
| 3 | 대분류 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 4 | 중분류 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 5 | 법규명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 6 | 정렬번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 7 | lrgIfId | lrgIfId | hidden | - | - | - | ${cplwLrgSortVO.lrgIfId} | - | 화면 간 전달 값 · L64 |
| 8 | upperLrgCtgryId | upperLrgCtgryId | hidden | - | - | - | ${cplwLrgSortVO.upperLrgCtgryId} | - | 화면 간 전달 값 · L65 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 비동기 처리(ajaxSortSaveList), 목록 조회 | Ajax form submit(동기, JSON) | /cplw/lrgsort/ajaxSortSaveList.do, /cplw/lrgif/list.do / fn_save | 부모창 콜백 후 닫기 | cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L20, cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L171 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cplwLrgSortVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (lrgIfId, upperLrgCtgryId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L64 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L201 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L100 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L177 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L201 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L74 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L123 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L67 |

화면 스크립트 함수: `fn_onChangeDtlClCd()` L79, `fn_selectUpper()` L97, `fn_clearOption()` L117, `fn_selectLevelList()` L136, `fn_save()` L171

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxSortSaveList) (/cplw/lrgsort/ajaxSortSaveList.do) | 호출 | lrgIfId, upperLrgCtgryId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| CplwLrgIfList (/cplw/lrgif/list.do) | 부모창 이동 | lrgIfId, upperLrgCtgryId | 부모창 form submit 후 닫기 | React: onClose 콜백에서 목록 재조회 |
| 비동기 처리(ajaxSelectLevelList) (/cplw/lrgctgry/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxSelectLevelList) (/cplw/lrgsort/ajaxSelectLevelList.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.goAction | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040301_09-001 | FN | 검색 조건(대분류, 중분류)으로 제·개정 등록 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040301_09-002 | FN | '표 #1' 목록에 대분류, 중분류, 법규명, 정렬번호 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040301_09-003 | FN | [저장] 기능을 제공해야 한다 — 비동기 처리(ajaxSortSaveList), 목록 조회 (/cplw/lrgsort/ajaxSortSaveList.do, /cplw/lrgif/list.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_040301_09-004 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_040301_09-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040301_09-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040301_09-007 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lrgsort/popup/regist.do, /cplw/lrgctgry/ajaxSelectLevelList.do, /cplw/lrgsort/ajaxSelectLevelList.do, /cplw/lrgsort/ajaxSortSaveList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040301_09-008 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_040301_01 | /cplw/lrgif/CplwLrgIfCmprView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLrgIfCmprPopupView | CplwLrgIfController.CplwLrgIfCmprView | 처리(CplwLrgIfCmprView) |
| 2 | CPW_040301_01 | /cplw/lrg/lrgPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLrgPopupView | CplwLrgController.selectLawAllViewPopup | 처리(lrgPopupView) |
| 3 | CPW_040301_01 | /cplw/lrgif/selectPopupView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CplwLrgIfLawPopupView | CplwLrgIfController.selectPopupView | 처리(selectPopupView) |
| 4 | CPW_040301_02 | /cplw/lrgif/lawAllPopupView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLrgIfLawAllPopupView | CplwLrgIfController.lawAllPopupView | 처리(lawAllPopupView) |
| 5 | CPW_040301_03 | /cplw/lrgif/selectPopupView.do | POST | 화면 진입(GET/POST) | artclInfo, artclInfo, provsSj, provsSj, provsReformNm, provsReformNm, provsOpertnDt, changeAt 외 6 | ModelAndView → CplwLrgIfLawPopupView | CplwLrgIfController.selectPopupView | 처리(selectPopupView) |
| 6 | CPW_040301_04 | /cplw/lrgif/list.do | POST | 화면 진입(GET/POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchTy, srchWrd | ModelAndView → CplwLrgIfList | CplwLrgIfController.list (GenericController) | 목록 조회 |
| 7 | CPW_040301_04 | /cplw/lrgif/search.do | POST | 화면 진입(GET/POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchTy, srchWrd | ModelAndView → CplwLrgIfList | CplwLrgIfController.list (GenericController) | 목록 조회 |
| 8 | CPW_040301_04 | /cplw/lrgif/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CplwLrgIfController.exceldown | 엑셀 다운로드 |
| 9 | CPW_040301_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 10 | CPW_040301_04 | /cplw/lrgif/view.do | POST | form submit(POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchTy, srchWrd | ModelAndView → CplwLrgIfView | CplwLrgIfController.view | 상세 조회 |
| 11 | CPW_040301_04 | /cplw/lrgctgry/popup/regist.do | POST | 스크립트 처리(URL 참조) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchTy, srchWrd | ModelAndView → CplwLrgCtgryRegistPopup | CplwLrgCtgryController.mngRegist | 팝업 등록 화면 |
| 12 | CPW_040301_04 | /cplw/lrgsort/popup/regist.do | POST | 스크립트 처리(URL 참조) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchTy, srchWrd | ModelAndView → CplwLrgSortRegistPopup | CplwLrgSortController.sortRegist | 팝업 등록 화면 |
| 13 | CPW_040301_04 | /cplw/lrgif/callLrgIf.do | POST | form submit(POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchLrgCdId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchTy, srchWrd | 확인 필요 | CplwLrgIfController.callLrgIf | 처리(callLrgIf) |
| 14 | CPW_040301_04 | /cplw/lrgctgry/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLrgCtgryController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 15 | CPW_040301_05 | /cplw/lrgif/masterPopupView.do | POST | 화면 진입(GET/POST) | lrgCdNm, prmlgtDe, prmlgtNo, jrsdMiryfcNm, opertnDe, reformNm, prmlgtLawAt | ModelAndView → CplwLrgIfMasterLawPopupView | CplwLrgIfController.masterPopupView | 처리(masterPopupView) |
| 16 | CPW_040301_06 | /cplw/lrgif/regist.do | POST | 화면 진입(GET/POST) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | ModelAndView → CplwLrgIfRegist | CplwLrgIfController.regist (GenericController) | 등록 화면 |
| 17 | CPW_040301_06 | /cplw/lrgif/modify.do | POST | 화면 진입(GET/POST) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | ModelAndView → CplwLrgIfRegist | CplwLrgIfController.modify | 수정 화면 |
| 18 | CPW_040301_06 | /cplw/lrgif/list.do | POST | form submit(POST) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | ModelAndView → CplwLrgIfList | CplwLrgIfController.list (GenericController) | 목록 조회 |
| 19 | CPW_040301_06 | /cplw/lrgif/update.do | POST | form submit(POST) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | 리다이렉트(PRG) | CplwLrgIfController.update (GenericController) | 수정 처리 |
| 20 | CPW_040301_06 | /cplw/lrgif/CplwLrgIfCmprView.do | POST | 스크립트 처리(URL 참조) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | ModelAndView → CplwLrgIfCmprPopupView | CplwLrgIfController.CplwLrgIfCmprView | 처리(CplwLrgIfCmprView) |
| 21 | CPW_040301_06 | /cplw/lrgif/masterPopupView.do | POST | 스크립트 처리(URL 참조) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | ModelAndView → CplwLrgIfMasterLawPopupView | CplwLrgIfController.masterPopupView | 처리(masterPopupView) |
| 22 | CPW_040301_06 | /cplw/lrgif/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | bestUpperLrgCtgryId, upperLrgCtgryId, lrgNm, useAt, sortSn | ModelAndView → CplwLrgIfLawAllPopupView | CplwLrgIfController.lawAllPopupView | 처리(lawAllPopupView) |
| 23 | CPW_040301_06 | /cplw/lrgctgry/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLrgCtgryController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 24 | CPW_040301_07 | /cplw/lrgif/view.do | POST | 화면 진입(GET/POST) | bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, useAt, sortSn, lrgIfBgndt, lrgIfEnddt, resultSttusCdNm | ModelAndView → CplwLrgIfView | CplwLrgIfController.view | 상세 조회 |
| 25 | CPW_040301_07 | /cplw/lrgif/search.do | POST | 스크립트 처리 | - | ModelAndView → CplwLrgIfList | CplwLrgIfController.list (GenericController) | 목록 조회 |
| 26 | CPW_040301_07 | /cplw/lrgif/modify.do | POST | form submit(POST) | bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, useAt, sortSn, lrgIfBgndt, lrgIfEnddt, resultSttusCdNm | ModelAndView → CplwLrgIfRegist | CplwLrgIfController.modify | 수정 화면 |
| 27 | CPW_040301_07 | /cplw/lrgif/CplwLrgIfCmprView.do | POST | 스크립트 처리(URL 참조) | bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, useAt, sortSn, lrgIfBgndt, lrgIfEnddt, resultSttusCdNm | ModelAndView → CplwLrgIfCmprPopupView | CplwLrgIfController.CplwLrgIfCmprView | 처리(CplwLrgIfCmprView) |
| 28 | CPW_040301_07 | /cplw/lrgif/masterPopupView.do | POST | 스크립트 처리(URL 참조) | bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, useAt, sortSn, lrgIfBgndt, lrgIfEnddt, resultSttusCdNm | ModelAndView → CplwLrgIfMasterLawPopupView | CplwLrgIfController.masterPopupView | 처리(masterPopupView) |
| 29 | CPW_040301_07 | /cplw/lrgif/lawAllPopupView.do | POST | 스크립트 처리(URL 참조) | bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, useAt, sortSn, lrgIfBgndt, lrgIfEnddt, resultSttusCdNm | ModelAndView → CplwLrgIfLawAllPopupView | CplwLrgIfController.lawAllPopupView | 처리(lawAllPopupView) |
| 30 | CPW_040301_07 | /cplw/lrgif/callLrgIf.do | POST | form submit(POST) | bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, useAt, sortSn, lrgIfBgndt, lrgIfEnddt, resultSttusCdNm | 확인 필요 | CplwLrgIfController.callLrgIf | 처리(callLrgIf) |
| 31 | CPW_040301_08 | /cplw/lrgctgry/popup/regist.do | POST | 화면 진입(GET/POST) | srchLrgCtgryLevel, srchUpperLrgCtgryId | ModelAndView → CplwLrgCtgryRegistPopup | CplwLrgCtgryController.mngRegist | 팝업 등록 화면 |
| 32 | CPW_040301_08 | /cplw/lrgctgry/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLrgCtgryController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 33 | CPW_040301_08 | /cplw/lrgctgry/ajaxSaveList.do | POST | Ajax form submit(동기, JSON) | srchLrgCtgryLevel, srchUpperLrgCtgryId | JSON {resultCd, message, ...} | CplwLrgCtgryController.ajaxSaveList | 비동기 처리(ajaxSaveList) |
| 34 | CPW_040301_08 | /cplw/lrgif/list.do | POST | 부모창 form submit | srchLrgCtgryLevel, srchUpperLrgCtgryId | ModelAndView → CplwLrgIfList | CplwLrgIfController.list (GenericController) | 목록 조회 |
| 35 | CPW_040301_09 | /cplw/lrgsort/popup/regist.do | POST | 화면 진입(GET/POST) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId | ModelAndView → CplwLrgSortRegistPopup | CplwLrgSortController.sortRegist | 팝업 등록 화면 |
| 36 | CPW_040301_09 | /cplw/lrgctgry/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLrgCtgryController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 37 | CPW_040301_09 | /cplw/lrgsort/ajaxSelectLevelList.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLrgSortController.ajaxSelectLevelList | 비동기 처리(ajaxSelectLevelList) |
| 38 | CPW_040301_09 | /cplw/lrgsort/ajaxSortSaveList.do | POST | Ajax form submit(동기, JSON) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId | JSON {resultCd, message, ...} | CplwLrgSortController.ajaxSortSaveList | 비동기 처리(ajaxSortSaveList) |
| 39 | CPW_040301_09 | /cplw/lrgif/list.do | POST | 부모창 form submit | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId | ModelAndView → CplwLrgIfList | CplwLrgIfController.list (GenericController) | 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_040301_01 | cplwLrgIfVO | /api/cplw/lrgif/cplwLrgIfCmprView | GET | - | { cplwLrgIfVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_01 | /cplw/lrg/lrgPopupView.do | /api/cplw/lrg/lrgPopupView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_01 | /cplw/lrgif/selectPopupView.do | /api/cplw/lrgif/selectPopupView | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_02 | /cplw/lrgif/lawAllPopupView.do | /api/cplw/lrgif/lawAllPopupView | GET | - | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_03 | cplwLrgIfVO | /api/cplw/lrgif/selectPopupView | GET | - | { cplwLrgIfVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | list | /api/cplw/lrgif | GET | ?srchBestUpperLrgCtgryId&srchUpperLrgCtgryId&srchLrgCdId&srchResultSttusCdId&srchReflctAt&srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, target, lastIfDe, resultSttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | /cplw/lrgif/exceldown.do | /api/cplw/lrgif/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | /cplw/lrgif/view.do | /api/cplw/lrgif/{lrgIfId} | GET | path: lrgIfId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | /cplw/lrgctgry/popup/regist.do | /api/cplw/lrgctgry/popup/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | /cplw/lrgsort/popup/regist.do | /api/cplw/lrgsort/popup/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | /cplw/lrgif/callLrgIf.do | /api/cplw/lrgif/callLrgIf | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_04 | /cplw/lrgctgry/ajaxSelectLevelList.do | /api/cplw/lrgctgry/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_05 | cplwLrgIfVO | /api/cplw/lrgif/masterPopupView | GET | - | { cplwLrgIfVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | cplwLrgIfVO | /api/cplw/lrgif/new | GET | - | { cplwLrgIfVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | /cplw/lrgif/list.do | /api/cplw/lrgif | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | /cplw/lrgif/update.do | /api/cplw/lrgif/{lrgIfId} | PUT | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | /cplw/lrgif/CplwLrgIfCmprView.do | /api/cplw/lrgif/cplwLrgIfCmprView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | /cplw/lrgif/masterPopupView.do | /api/cplw/lrgif/masterPopupView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | /cplw/lrgif/lawAllPopupView.do | /api/cplw/lrgif/lawAllPopupView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_06 | /cplw/lrgctgry/ajaxSelectLevelList.do | /api/cplw/lrgctgry/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_07 | cplwLrgIfVO | /api/cplw/lrgif/{lrgIfId} | GET | path: lrgIfId | { cplwLrgIfVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_07 | /cplw/lrgif/search.do | /api/cplw/lrgif | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_07 | /cplw/lrgif/CplwLrgIfCmprView.do | /api/cplw/lrgif/cplwLrgIfCmprView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_07 | /cplw/lrgif/masterPopupView.do | /api/cplw/lrgif/masterPopupView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_07 | /cplw/lrgif/lawAllPopupView.do | /api/cplw/lrgif/lawAllPopupView | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_07 | /cplw/lrgif/callLrgIf.do | /api/cplw/lrgif/callLrgIf | POST | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_08 | cplwLrgCtgryVO | /api/cplw/lrgctgry/popup/new | GET | - | { cplwLrgCtgryVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_08 | /cplw/lrgctgry/ajaxSelectLevelList.do | /api/cplw/lrgctgry/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_08 | /cplw/lrgctgry/ajaxSaveList.do | /api/cplw/lrgctgry/saveList | POST | body: CplwLrgCtgryVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_08 | /cplw/lrgif/list.do | /api/cplw/lrgif | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_09 | cplwLrgSortVO | /api/cplw/lrgsort/popup/new | GET | - | { cplwLrgSortVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_09 | /cplw/lrgctgry/ajaxSelectLevelList.do | /api/cplw/lrgctgry/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_09 | /cplw/lrgsort/ajaxSelectLevelList.do | /api/cplw/lrgsort/selectLevelList | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_09 | /cplw/lrgsort/ajaxSortSaveList.do | /api/cplw/lrgsort/sortSaveList | POST | body: CplwLrgSortVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040301_09 | /cplw/lrgif/list.do | /api/cplw/lrgif | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_917 | 법규구분코드 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_917 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_914 | 세부구분코드 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_914 (상태 판단은 API 응답 플래그 권장) | React Query |
| com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList / 1 | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) | /api/ref/com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList / 2;${srchUpperLrgCtgryId} | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) | /api/ref/com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| CPW_917 | 법규구분코드 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_917 | React Query, 세션 동안 유지 |
| COM_041 | 인터페이스 로그 결과 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_041 | React Query, 세션 동안 유지 |
| com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList / 1;Y | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList) | /api/ref/com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList | React Query, 화면 진입 시 조회 |
| COM_041 | 인터페이스 로그 결과 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_041 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_040301_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |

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

| 테이블 | 설명 | CPW_040301_01 | CPW_040301_02 | CPW_040301_03 | CPW_040301_04 | CPW_040301_05 | CPW_040301_06 | CPW_040301_07 | CPW_040301_08 | CPW_040301_09 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R | R | R | R | R |  |  |  |
| TB_CPLW_LRG | 법규기본 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |
| TB_CPLW_LRG_ADRUE | 부칙기본 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |  |  |
| TB_CPLW_LRG_ADRUE_HIST | 부칙이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |  |  |
| TB_CPLW_LRG_ADRUE_INPUT | 부칙입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |  |  |
| TB_CPLW_LRG_ATTLIST | 별표기본 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |  |  |
| TB_CPLW_LRG_ATTLIST_HIST | 별표이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |  |  |
| TB_CPLW_LRG_ATTLIST_INPUT | 별표입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |  |  |
| TB_CPLW_LRG_CTGRY | 법규 카테고리 | R | R | R | R | R | R | R | C, R, U, D | R |  |
| TB_CPLW_LRG_HIST | 법규이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |  |  |
| TB_CPLW_LRG_IF | 법규코드 | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | R | R, U |  |
| TB_CPLW_LRG_IF_RESULT | 법규 연계 결과 | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |  |  |
| TB_CPLW_LRG_INPUT | 법규입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |  |  |
| TB_CPLW_LRG_PROVS | 조문기본 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |
| TB_CPLW_LRG_PROVS_HIST | 조문이력 | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U |  |  |  |
| TB_CPLW_LRG_PROVS_INPUT | 조문입력 | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U | C, R, U |  |  |  |
| TB_CPLW_LRG_REFORM | 개정문기본 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |  |  |
| TB_CPLW_LRG_REFORM_HIST | 개정문이력 | C, U | C, U | C, U | C, U | C, U | C, U | C, U |  |  |  |
| TB_CPLW_LRG_REFORM_INPUT | 개정문입력 | C, R | C, R | C, R | C, R | C, R | C, R | C, R |  |  |  |
| TB_CPLW_LRG_XML | 법규XML | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |  |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_040301_01 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_02 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_03 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_04 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_05 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_06 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_07 | CplwLrgIfController | CplwLrgIfServiceImpl | CplwLrgIfMapper | cplw/lrgIf/CplwLrgIfMapper.xml |
| CPW_040301_08 | CplwLrgCtgryController | CplwLrgCtgryServiceImpl | CplwLrgCtgryMapper | cplw/lrgctgry/CplwLrgCtgryMapper.xml |
| CPW_040301_09 | CplwLrgSortController | CplwLrgSortServiceImpl | CplwLrgSortMapper | cplw/lrgsort/CplwLrgSortMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cplw/lrgif/cplwLrgIfCmprView | GET | CplwLrgIfController.CplwLrgIfCmprView → CplwLrgIfServiceImpl → CplwLrgIfMapper | - | { cplwLrgIfVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrg/lrgPopupView | POST | CplwLrgController.selectLawAllViewPopup → CplwLawServiceImpl → CplwLawMapper | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/selectPopupView | GET | CplwLrgIfController.selectPopupView → CplwLrgIfServiceImpl → CplwLrgIfMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/lawAllPopupView | GET | CplwLrgIfController.lawAllPopupView → CplwLrgIfServiceImpl → CplwLrgIfMapper | - | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif | GET | CplwLrgIfController.list → CplwLrgIfServiceImpl → CplwLrgIfMapper | ?srchBestUpperLrgCtgryId&srchUpperLrgCtgryId&srchLrgCdId&srchResultSttusCdId&srchReflctAt&srchUseAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgNm, target, lastIfDe, resultSttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/excel | GET | CplwLrgIfController.exceldown → CplwLrgIfServiceImpl → CplwLrgIfMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/{lrgIfId} | GET | CplwLrgIfController.view → CplwLrgIfServiceImpl → CplwLrgIfMapper | path: lrgIfId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgctgry/popup/new | GET | CplwLrgCtgryController.mngRegist → CplwLrgCtgryServiceImpl → CplwLrgCtgryMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgsort/popup/new | GET | CplwLrgSortController.sortRegist → CplwLrgSortServiceImpl → CplwLrgSortMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/callLrgIf | POST | CplwLrgIfController.callLrgIf → CplwLrgIfServiceImpl → CplwLrgIfMapper | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgctgry/selectLevelList | GET | CplwLrgCtgryController.ajaxSelectLevelList → CplwLrgCtgryServiceImpl → CplwLrgCtgryMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/masterPopupView | GET | CplwLrgIfController.masterPopupView → CplwLrgIfServiceImpl → CplwLrgIfMapper | - | { cplwLrgIfVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/new | GET | CplwLrgIfController.regist → CplwLrgIfServiceImpl → CplwLrgIfMapper | - | { cplwLrgIfVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/{lrgIfId} | PUT | CplwLrgIfController.update → CplwLrgIfServiceImpl → CplwLrgIfMapper | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/cplwLrgIfCmprView | POST | CplwLrgIfController.CplwLrgIfCmprView → CplwLrgIfServiceImpl → CplwLrgIfMapper | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/masterPopupView | POST | CplwLrgIfController.masterPopupView → CplwLrgIfServiceImpl → CplwLrgIfMapper | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgif/lawAllPopupView | POST | CplwLrgIfController.lawAllPopupView → CplwLrgIfServiceImpl → CplwLrgIfMapper | body: CplwLrgIfVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgctgry/saveList | POST | CplwLrgCtgryController.ajaxSaveList → CplwLrgCtgryServiceImpl → CplwLrgCtgryMapper | body: CplwLrgCtgryVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgsort/selectLevelList | GET | CplwLrgSortController.ajaxSelectLevelList → CplwLrgSortServiceImpl → CplwLrgSortMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lrgsort/sortSaveList | POST | CplwLrgSortController.ajaxSortSaveList → CplwLrgSortServiceImpl → CplwLrgSortMapper | body: CplwLrgSortVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_040301_07 | 조건부 표시: cplwLrgIfVO.useAt == 'Y' 일 때 [');" class="btn btn-primary btn_regist">연계] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lrgif/CplwLrgIfView.jsp:L66 |
| BR-002 | 전 화면 | insertLrgXml() — insertLrgXml [코드: CPW_914_001(장), CPW_914_002(절), CPW_914_003(조), CPW_914_004(항), CPW_914_005(호), CPW_914_006(목)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CplwLrgIfServiceImpl.java:L55 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 중분류명(upperLrgCtgryId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lrgif/CplwLrgIfRegist.jsp:L28 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lrgif/CplwLrgIfRegist.jsp:L38 |
| 정렬번호(sortSn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lrgif/CplwLrgIfRegist.jsp:L45 |
| 중분류명(upperLrgCtgryId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLrgIfVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lrgif/CplwLrgIf.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLrgIfVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lrgif/CplwLrgIf.xml |
| 정렬번호(sortSn) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLrgIfVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lrgif/CplwLrgIf.xml |
| srchUpperLrgCtgryId == null \|\| srchUpperLrgCtgryId == "" | 스크립트 검증 | 대분류를 선택하세요. | JS | Zod refine / 서버 검증 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L186 |
| len > 0) sortSn.eq(len-1).val(len); } // row삭제 function fn_delRow(obj, lrgCtgryId, lowerCnt){ if(lowerCnt > 0 | 스크립트 검증 | 하위 정보를 먼저 삭제해 주세요. | JS | Zod refine / 서버 검증 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L204 |
| lrgIfIdArr.length == 0 && lrgIfIdArr.get(0) == null | 스크립트 검증 | 저장할 점검항목이 없습니다. | JS | Zod refine / 서버 검증 | cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L176 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 대분류를 선택하세요. | alert() → Toast | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L187 |
| MSG-002 | 알림 | 하위 정보를 먼저 삭제해 주세요. | alert() → Toast | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L210 |
| MSG-003 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L230 |
| MSG-004 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp:L247 |
| MSG-005 | 알림 | 저장할 점검항목이 없습니다. | alert() → Toast | cplw/lrgsort/CplwLrgSortRegistPopup.jsp:L177 |
| MSG-006 | 서버 | 대분류 (cpw.lrg.bestUpperLrgCtgryId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 중분류 (cpw.lrg.upperLrgCtgryId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 법규명 (cpw.lrg.lrgNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 법규구분 (cpw.lrg.lrgCdNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 연계일자 (cpw.lrg.lastIfDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 연계 상태 (cpw.lrg.resultSttusCdNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 사용여부 (common.useAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 법규 연계 목록 (cpw.lrg.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 데이터 연계에 실패했습니다. (cpw.lrg.noLrgIfDta) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 연계에 실패했습니다.{0} (cpw.lrg.lawIntrlckFail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 등록되어 있는 법규ID가 없습니다. (cpw.lrg.noLrgIfId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 법규 변경 조회 (cpw.lrg.info.cmpr) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 전문보기 (cpw.lrg.allDocView) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 법규 (cpw.lrg) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 기본정보 (cpw.lrg.master) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 법규 (cpw.lrg.law) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 편 (cpw.lrg.artclPyun) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 의 (cpw.lrg.artclOf) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 장 (cpw.lrg.artclJang) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 절 (cpw.lrg.artclJul) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 관 (cpw.lrg.artclGwan) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 조 (cpw.lrg.artclJo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 항 (cpw.lrg.artclHang) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 대상업무 (cpw.ca.planstdr.jobType) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-030 | 서버 | 분류관리 (cpw.lrg.upperMng) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-031 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-032 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-033 | 서버 | 정렬번호 (common.sortSn) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 제·개정 등록 목록 (/cplw/lrgif/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_01 |
| 제·개정 등록 검색 (/cplw/lrgif/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_02 |
| 제·개정 등록 상세조회 (/cplw/lrgif/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040301_03 |
| 제·개정 등록 등록화면 (/cplw/lrgif/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040301_04 |
| 제·개정 등록 수정화면 (/cplw/lrgif/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040301_05 |
| 제·개정 등록 입력처리 (/cplw/lrgif/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040301_06 |
| 제·개정 등록 수정처리 (/cplw/lrgif/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040301_07 |
| 제·개정 등록 삭제처리 (/cplw/lrgif/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040301_08 |
| 제·개정 등록 엑셀다운로드 (/cplw/lrgif/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_040301_09 |
| 법규 분류 관리 팝업 목록 (/cplw/lrgctgry/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_10 |
| 법규 분류 관리 팝업 검색 (/cplw/lrgctgry/popup/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_11 |
| 법규 분류 관리 등록 (/cplw/lrgctgry/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040301_12 |
| 법규 분류 관리 수정 (/cplw/lrgctgry/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040301_13 |
| 법규 분류 관리 삭제 (/cplw/lrgctgry/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040301_14 |
| 법규 분류 관리 ajax목록 (/cplw/lrgctgry/ajaxListAll.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_15 |
| 법규 분류 관리 팝업 목록 (/cplw/lrgsort/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_16 |
| 법규 분류 관리 팝업 검색 (/cplw/lrgsort/popup/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040301_17 |
| 법규 정렬 관리 처리 (/cplw/lrgsort/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040301_18 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 105곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: inputId, infoId, lrgNm, lrgIfId, successAt, editTy, lrgCtgryId, lrgCtgryLevel, upperLrgCtgryId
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
| CPW_040301_01 | /cplw/lrgif/CplwLrgIfCmprView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040301_02 | /cplw/lrgif/lawAllPopupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040301_03 | /cplw/lrgif/selectPopupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040301_04 | /cplw/lrgif/list.do, /cplw/lrgif/search.do | /cplw/lrgif | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040301_05 | /cplw/lrgif/masterPopupView.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040301_06 | /cplw/lrgif/regist.do, /cplw/lrgif/modify.do | /cplw/lrgif/new , /cplw/lrgif/:lrgIfId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040301_07 | /cplw/lrgif/view.do | /cplw/lrgif/:lrgIfId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040301_08 | /cplw/lrgctgry/popup/regist.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_040301_09 | /cplw/lrgsort/popup/regist.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_040301_04, CPW_040301_08, CPW_040301_09 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_040301_01, CPW_040301_04, CPW_040301_07, CPW_040301_08, CPW_040301_09 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_040301_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_040301_04, CPW_040301_06, CPW_040301_07, CPW_040301_08, CPW_040301_09 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_040301_04, CPW_040301_06 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_040301_01, CPW_040301_02, CPW_040301_03, CPW_040301_05, CPW_040301_08, CPW_040301_09 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_040301_08, CPW_040301_09 |  |
| 업무 | <CplwLrgIfCmprPopupView /> | cplw/lrgif/CplwLrgIfCmprPopupView.jsp | CPW_040301_01 | 팝업 |
| 업무 | <CplwLrgIfLawAllPopupView /> | cplw/lrgif/CplwLrgIfLawAllPopupView.jsp | CPW_040301_02 | 팝업 |
| 업무 | <CplwLrgIfLawPopupView /> | cplw/lrgif/CplwLrgIfLawPopupView.jsp | CPW_040301_03 | 팝업 |
| 업무 | <CplwLrgIfList /> | cplw/lrgif/CplwLrgIfList.jsp | CPW_040301_04 | 목록 |
| 업무 | <CplwLrgIfMasterLawPopupView /> | cplw/lrgif/CplwLrgIfMasterLawPopupView.jsp | CPW_040301_05 | 팝업 |
| 업무 | <CplwLrgIfRegist /> | cplw/lrgif/CplwLrgIfRegist.jsp | CPW_040301_06 | 등록·수정 |
| 업무 | <CplwLrgIfView /> | cplw/lrgif/CplwLrgIfView.jsp | CPW_040301_07 | 상세 |
| 업무 | <CplwLrgCtgryRegistPopup /> | cplw/lrgctgry/CplwLrgCtgryRegistPopup.jsp | CPW_040301_08 | 팝업 |
| 업무 | <CplwLrgSortRegistPopup /> | cplw/lrgsort/CplwLrgSortRegistPopup.jsp | CPW_040301_09 | 팝업 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_040301_04, CPW_040301_07 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_040301_04, CPW_040301_07 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_040301_01, CPW_040301_02, CPW_040301_03, CPW_040301_05, CPW_040301_08, CPW_040301_09 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_040301_04, CPW_040301_06, CPW_040301_08, CPW_040301_09 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPW_040301_08, CPW_040301_09 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPW_040301_06 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-005 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_040301_01, CPW_040301_02, CPW_040301_03, CPW_040301_04, CPW_040301_05, CPW_040301_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_040301_01 | REQ-FN-CPW_040301_01-001 — '표 #1' 목록에 신규등록 공포번호/발령번호 :, 공포번호/발령번호 :, 조항번호, 법규내용, 조항번호, 법규내용 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_02 | REQ-FN-CPW_040301_02-001 — -, - 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_02 | REQ-BR-CPW_040301_02-004 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_03 | REQ-FN-CPW_040301_03-001 — 조항번호, 조항번호, 법규제목, 법규제목, 제·개정유형, 제·개정유형, 시행일자, 변경여부, 시행일자, 변경여부, 법규내용, 법규내용, 참고, 참고 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-001 — 검색 조건(대분류명, 중분류명, 법규구분, 연계 상태, 반영여부, 사용여부, 검색구분, 검색어)으로 제·개정 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-002 — '검색 결과 총 n 건' 목록에 대분류, 중분류, 법규명, 법규구분, 연계일자, 연계 상태, 반영여부, 사용여부, 수동연계 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrgif/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-004 — [분류관리] 기능을 제공해야 한다 — 팝업 등록 화면 (/cplw/lrgctgry/popup/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-005 — [법규 정렬] 기능을 제공해야 한다 — 팝업 등록 화면 (/cplw/lrgsort/popup/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/lrgif/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-007 — [전체 연계] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-SC-CPW_040301_04-011 — 버튼유형(COM_020) 권한에 따라 [검색, 분류관리, 법규 정렬, 엑셀다운, 전체 연계] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_04 | REQ-FN-CPW_040301_04-012 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_05 | REQ-FN-CPW_040301_05-001 — 법규구분, 공포일자/발령일자, 공포번호/발령번호, 소관부서명, 시행일자, 제·개정구분, 공포규정여부 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_06 | REQ-FN-CPW_040301_06-001 — 대분류명, 중분류명, 법규명, 사용여부, 정렬번호 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_06 | REQ-FN-CPW_040301_06-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrgif/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_06 | REQ-FN-CPW_040301_06-003 — [저장] 기능을 제공해야 한다 — 수정 처리 (/cplw/lrgif/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_06 | REQ-BR-CPW_040301_06-006 — 필수 항목(중분류명, 사용여부, 정렬번호) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_06 | REQ-SC-CPW_040301_06-007 — 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-FN-CPW_040301_07-001 — '법규 연계 이력 총 n 건' 목록에 연계일자, 연계 상태, 반영여부, 배치기간, 제·개정구분, 공포일자/발령일자, 기본정보, 전문보기 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-FN-CPW_040301_07-002 — 대분류명, 중분류명, 법규명, 사용여부, 정렬번호, 배치기간, 상태, 배치결과 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-FN-CPW_040301_07-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lrgif/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-FN-CPW_040301_07-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lrgif/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-FN-CPW_040301_07-005 — [');" class="btn btn-primary btn_regist">연계] 기능을 제공해야 한다 — 처리(callLrgIf) (/cplw/lrgif/callLrgIf.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-FN-CPW_040301_07-006 — 목록 행 선택 시 '처리(CplwLrgIfCmprView)' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-BR-CPW_040301_07-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_07 | REQ-SC-CPW_040301_07-009 — 버튼유형(COM_020) 권한에 따라 [목록, 수정, ');" class="btn btn-primary btn_regist">연계] 버튼 노출을 제어하고(useAuth), 해당 A | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_08 | REQ-FN-CPW_040301_08-001 — 검색 조건(분류선택, 중분류)으로 제·개정 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_08 | REQ-FN-CPW_040301_08-002 — '표 #1' 목록에 분류 구분, 정렬번호, 사용여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_08 | REQ-FN-CPW_040301_08-003 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_08 | REQ-FN-CPW_040301_08-004 — [저장] 기능을 제공해야 한다 — 비동기 처리(ajaxSaveList), 목록 조회 (/cplw/lrgctgry/ajaxSaveList.do, /cplw/lrgif/list.do) | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_08 | REQ-FN-CPW_040301_08-005 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_08 | REQ-SC-CPW_040301_08-010 — 버튼유형(COM_020) 권한에 따라 [추가, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_09 | REQ-FN-CPW_040301_09-001 — 검색 조건(대분류, 중분류)으로 제·개정 등록 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_09 | REQ-FN-CPW_040301_09-002 — '표 #1' 목록에 대분류, 중분류, 법규명, 정렬번호 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_09 | REQ-FN-CPW_040301_09-003 — [저장] 기능을 제공해야 한다 — 비동기 처리(ajaxSortSaveList), 목록 조회 (/cplw/lrgsort/ajaxSortSaveList.do, /cplw/lrgif/l | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040301_09 | REQ-SC-CPW_040301_09-008 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
