# JSP → React 전환 요구사항 정의서 — CNF_060406 거래 사후신고 현황 

> 근거: `blueit/docs/screen_analize.pdf` 4.8 이해상충방지(관리부서) No.74 · 메뉴 ID CNF_060406 · 진입 URL `/cpcl/satexcmng/list.do`  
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
| 포함 범위 | CNF_060406 메뉴(이해상충방지 > 투자상품거래관리 > 거래 사후신고 현황 ) 화면 JSP 4본: CpclSatExcMngList, CpclSatExcMngPopupView, CpclSatExcMngRegist, CpclSatExcMngView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |
| 업무상태[7단계] | 공통코드 COM_023 — 작성, 회수, 진행, 반려, 승인요청, 승인반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CNF_060406_01 | 거래 사후신고 현황  목록 | 이해상충방지 > 투자상품거래관리 > 거래 사후신고 현황  | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngList.jsp | /cpcl/satexcmng/list.do, /cpcl/satexcmng/search.do | CpclSatExcMngController.list(), CpclSatExcMngController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CNF_060406_02 | 거래 사후신고 현황  팝업 | 이해상충방지 > 투자상품거래관리 > 거래 사후신고 현황  | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngPopupView.jsp | /cpcl/satexcmng/popup/view.do | CpclSatExcMngController.popupView() | 팝업 | N | 개선(모달) | 상 | 중 | 첨부파일; 전자결재 |
| CNF_060406_03 | 거래 사후신고 현황  등록/수정 | 이해상충방지 > 투자상품거래관리 > 거래 사후신고 현황  | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngRegist.jsp | /cpcl/satexcmng/modify.do | CpclSatExcMngController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 엑셀 다운로드; 첨부파일; 전자결재 |
| CNF_060406_04 | 거래 사후신고 현황  상세 | 이해상충방지 > 투자상품거래관리 > 거래 사후신고 현황  | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngView.jsp | /cpcl/satexcmng/view.do | CpclSatExcMngController.view() | 상세 | N | 유지 | 상 | 상 | 엑셀 다운로드; 첨부파일; 전자결재 |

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

## 3. 화면 상세 분석

### 3.1 [CNF_060406_01] 거래 사후신고 현황  목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CNF_060406_01 / 거래 사후신고 현황  목록 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngList.jsp (99 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcl/satexcmng/list.do); CpclSatExcMngController.list → /cpcl/satexcmng/list.do; CpclSatExcMngController.list → /cpcl/satexcmng/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 거래 사후신고 현황  업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 상태, 결과보고 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cpcl/satexc/CpclSatExcMngList.jsp:L7-L37 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(4개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}', '${r.sttusCdId}', '${r.reprtSttusCdId}'); | cpcl/satexc/CpclSatExcMngList.jsp:L38-L66 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/satexc/CpclSatExcMngList.jsp:L67 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satexc/CpclSatExcMngList.jsp:L30 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpclSatExcMngVO.srchSttusCdId} | 공통코드 CPW_314(코드) | 검색 조건 · L11 |
| 2 | 결과보고 상태 | srchReprtSttusCdId | 선택(콤보) | N | 전체 | - | ${cpclSatExcMngVO.srchReprtSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L15 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 계획제목 | - | ${cpclSatExcMngVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclSatExcMngVO.srchWrd} | - | 검색 조건 · L27 |
| 5 | 계획제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L38 · 정렬키 PLAN_SJ |
| 6 | 제출일자 | submitBgnde | 출력(그리드) | - | - | - | ${list[].submitBgnde} | - | 목록 표 #1 L38 · 정렬키 SUBMIT_BGNDE, SUBMIT_ENDDE |
| 7 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L38 · 정렬키 STTUS_CD_ID |
| 8 | 결과보고 상태 | reprtSttusCdNm | 출력(그리드) | - | - | - | ${list[].reprtSttusCdNm} | - | 목록 표 #1 L38 · 정렬키 REPRT_STTUS_CD_ID |
| 9 | planId | planId | hidden | - | - | - | ${cpclSatExcMngVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcl/satexcmng/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satexc/CpclSatExcMngList.jsp:L30 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 수정 화면 | form submit(POST) | /cpcl/satexcmng/modify.do / fn_view | 페이지 이동(새로고침) | cpcl/satexc/CpclSatExcMngList.jsp:L38 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L57 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpclSatExcMngVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_314"> | 공통코드 CPW_314() 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_314" /> + /api/codes/CPW_314 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchReprtSttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L15 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L67 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L30 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L67 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L50 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L73 |

화면 스크립트 함수: `fn_view()` L91

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatExcMngRegist (/cpcl/satexcmng/modify.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatExcMngView (/cpcl/satexcmng/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CNF_060406_01-001 | FN | 검색 조건(상태, 결과보고 상태, 검색구분, 검색어)으로 거래 사후신고 현황  목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CNF_060406_01-002 | FN | '검색 결과 총 n 건' 목록에 계획제목, 제출일자, 상태, 결과보고 상태 컬럼을 표시해야 한다 (정렬: 계획제목, 제출일자, 상태, 결과보고 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CNF_060406_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satexcmng/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CNF_060406_01-004 | FN | 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CNF_060406_01-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CNF_060406_01-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpcl/satexcmng/list.do, /cpcl/satexcmng/search.do, /goPagination.do, /cpcl/satexcmng/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CNF_060406_01-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CNF_060406_02] 거래 사후신고 현황  팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CNF_060406_02 / 거래 사후신고 현황  팝업 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngPopupView.jsp (282 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpclSatExcMngController.popupView → /cpcl/satexcmng/popup/view.do |
| 호출 파라미터 | planId, aplcntUserId, submitEndde, sttusCdId |
| 화면 목적 | 관리부서 담당자가 거래 사후신고 현황  업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | - | cpcl/satexc/CpclSatExcMngPopupView.jsp:L30-L90 |
| 목록 영역 — 표 #4 | 그리드(7개 컬럼) | - | cpcl/satexc/CpclSatExcMngPopupView.jsp:L119-L167 |
| 입력/표시 영역 — 표 #2 | 계좌 미보유 | 항목 1개 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L97-L99 |
| 입력/표시 영역 — 표 #5 | 신고 대상자, 거래제목, 거래내용, 파일첨부 | 항목 4개 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L172-L199 |
| 입력/표시 영역 — 표 #6 | 검토의견, 검토자, 검토일시, 상태 | 항목 4개 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L203-L229 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L13 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L194 |
| 버튼 영역 | 계좌 목록 조회, 반려, 승인 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L24-L235 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 개설일자 | acnutId | 출력(그리드) | - | - | - | ${r.typeList[].acnutId} | - | 목록 표 #1 L30 |
| 2 | 개설지점 | holdQy | 출력(그리드) | - | - | - | ${r.typeList[].holdQy} | - | 목록 표 #1 L30 |
| 3 | 계좌명 | acqspc | 출력(그리드) | - | - | - | ${r.typeList[].acqspc} | - | 목록 표 #1 L30 |
| 4 | 계좌번호 | rm | 출력(그리드) | - | - | - | ${r.typeList[].rm} | - | 목록 표 #1 L30 |
| 5 | 본인관계 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L30 |
| 6 | 계좌명 | delngAcnutNm | 출력(그리드) | - | - | - | ${dlist[].delngAcnutNm} | - | 목록 표 #4 L119 |
| 7 | 거래일 | delngDe | 출력(그리드) | - | - | - | ${dlist[].delngDe} | - | 목록 표 #4 L119 |
| 8 | 종목명 | delngItemNm | 출력(그리드) | - | - | - | ${dlist[].delngItemNm} | - | 목록 표 #4 L119 |
| 9 | 매매유형 | delngTrdeTyCdNm | 출력(그리드) | - | - | - | ${dlist[].delngTrdeTyCdNm} | - | 목록 표 #4 L119 |
| 10 | 수량 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L119 |
| 11 | 거래금액 | delngAmount | 출력(그리드) | - | - | - | ${dlist[].delngAmount} | - | 목록 표 #4 L119 |
| 12 | 거래사유 | delngRm | 출력(그리드) | - | - | - | ${dlist[].delngRm} | - | 목록 표 #4 L119 |
| 13 | 계좌 미보유 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L97 |
| 14 | 신고 대상자 | aplcntUserNm | 표시(조회) | - | - | - | ${cpclSatExcMngVO.aplcntUserNm} | - | 출력 · 표 #5 L172 |
| 15 | 신고 대상자 | aplcntDeptNm | 표시(조회) | - | - | - | ${cpclSatExcMngVO.aplcntDeptNm} | - | 출력 · 표 #5 L172 |
| 16 | 거래제목 | excSj | 표시(조회) | - | - | - | ${cpclSatExcMngVO.excSj} | - | 출력 · 표 #5 L172 |
| 17 | 거래내용 | excCn | 장문(textarea) | - | - | - | ${cpclSatExcMngVO.excCn} | - | 출력 · 표 #5 L172 |
| 18 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #5 L172 |
| 19 | 검토의견 | exmntOpn | 장문(textarea) | N | - | 최대 4000 byte | ${cpclSatExcMngVO.exmntOpn} | - | 입력 · 표 #6 L203 |
| 20 | 검토자 | exmntUserNm | 표시(조회) | - | - | - | ${cpclSatExcMngVO.exmntUserNm} | - | 출력 · 표 #6 L203 |
| 21 | 검토자 | exmntDeptNm | 표시(조회) | - | - | - | ${cpclSatExcMngVO.exmntDeptNm} | - | 출력 · 표 #6 L203 |
| 22 | 검토일시 | exmntDt | 표시(조회) | - | - | date | ${cpclSatExcMngVO.exmntDt} | - | 출력 · 표 #6 L203 |
| 23 | 상태 | sttusCdNm | 표시(조회) | - | - | - | ${cpclSatExcMngVO.sttusCdNm} | - | 출력 · 표 #6 L203 |
| 24 | planId | planId | hidden | - | - | - | ${cpclSatExcMngVO.planId} | - | 화면 간 전달 값 · L7 |
| 25 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatExcMngVO.aplcntUserId} | - | 화면 간 전달 값 · L8 |
| 26 | submitEndde | submitEndde | hidden | - | - | - | ${cpclSatExcMngVO.submitEndde} | - | 화면 간 전달 값 · L9 |
| 27 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatExcMngVO.sttusCdId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 계좌 목록 조회 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_getShowHide() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L24, cpcl/satexc/CpclSatExcMngPopupView.jsp:L242 |
| 2 | 반려 | click | 비동기 수정, 팝업 상세 조회 | Ajax POST(동기, JSON) | /cpcl/satexcmng/ajaxUpdate.do, /cpcl/satexcmng/popup/view.do / fn_save | 부모창 콜백 후 닫기 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L234, cpcl/satexc/CpclSatExcMngPopupView.jsp:L255 |
| 3 | 승인 | click | 비동기 수정, 팝업 상세 조회 | Ajax POST(동기, JSON) | /cpcl/satexcmng/ajaxUpdate.do, /cpcl/satexcmng/popup/view.do / fn_save | 부모창 콜백 후 닫기 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L235, cpcl/satexc/CpclSatExcMngPopupView.jsp:L255 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty rlist.acqspc}"> | 데이터 존재 여부에 따른 표시 — !empty rlist.acqspc | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L84 |
| JSTL <c:if> | <c:if test="${empty alist}"> | 데이터 존재 여부에 따른 표시 — empty alist | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L103 |
| JSTL <c:if> | <c:if test="${empty dlist}"> | 데이터 존재 여부에 따른 표시 — empty dlist | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L158 |
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId == 'COM_023_005' && cpclSatExcMngVO.planSttusCdId == 'CPW_314_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId == 'COM_023_005'(승인요청) && cpclSatExcMngVO.planSttusCdId == 'CPW_314_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L213 |
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId == 'COM_023_006' \|\| cpclSatExcMngVO.sttusCdId == 'COM_023_007'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId == 'COM_023_006'(승인반려) \|\| cpclSatExcMngVO.sttusCdId == 'COM_023_007'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L214 |
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.planSttusCdId == 'CPW_314_005' && cpclSatExcMngVO.sttusCdId == 'COM_023_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.planSttusCdId == 'CPW_314_005'(제출중) && cpclSatExcMngVO.sttusCdId == 'COM_023_005'(승인요청) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L233 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.acnutAt eq 'Y'}"> | 조건부 표시 — r.acnutAt eq 'Y' | 삼항 연산자/switch 렌더링 | L29 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.acnutAt eq 'N' and fn:length(alist) eq 1}"> | 조건부 표시 — r.acnutAt eq 'N' and fn:length(alist) eq 1 | 삼항 연산자/switch 렌더링 | L96 |
| JSTL <c:forEach> | <c:forEach items="${alist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L27 |
| JSTL <c:forEach> | <c:forEach items="${r.typeList}" var="rlist"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="dr"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L141 |
| <spring:message> | 다국어 메시지 키 44건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpclSatExcMngVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (planId, aplcntUserId, submitEndde, sttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L13 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L194 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclSatExcMngVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpclSatExcMngVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L277 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L275 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L257 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L261 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L278 |

화면 스크립트 함수: `fn_getShowHide()` L242, `fn_save()` L255

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 수정 (/cpcl/satexcmng/ajaxUpdate.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_drawAplcntUserList | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CNF_060406_02-001 | FN | '표 #1' 목록에 개설일자, 개설지점, 계좌명, 계좌번호, 본인관계 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CNF_060406_02-002 | FN | '표 #4' 목록에 계좌명, 거래일, 종목명, 매매유형, 수량, 거래금액, 거래사유 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CNF_060406_02-003 | FN | 계좌 미보유 항목을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CNF_060406_02-004 | FN | 신고 대상자, 거래제목, 거래내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CNF_060406_02-005 | FN | 검토의견, 검토자, 검토일시, 상태 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #6, ③ |
| REQ-FN-CNF_060406_02-006 | FN | [계좌 목록 조회] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CNF_060406_02-007 | FN | [반려] 기능을 제공해야 한다 — 비동기 수정, 팝업 상세 조회 (/cpcl/satexcmng/ajaxUpdate.do, /cpcl/satexcmng/popup/view.do). | 유지 | 상 | ④-2 |
| REQ-FN-CNF_060406_02-008 | FN | [승인] 기능을 제공해야 한다 — 비동기 수정, 팝업 상세 조회 (/cpcl/satexcmng/ajaxUpdate.do, /cpcl/satexcmng/popup/view.do). | 유지 | 상 | ④-3 |
| REQ-UI-CNF_060406_02-009 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CNF_060406_02-010 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CNF_060406_02-011 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CNF_060406_02-012 | DT | 화면에서 사용하는 서버 요청 4건(/cpcl/satexcmng/popup/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcl/satexcmng/ajaxUpdate.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CNF_060406_02-013 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CNF_060406_02-014 | SC | 버튼유형(COM_020) 권한에 따라 [계좌 목록 조회, 반려, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CNF_060406_02-015 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CNF_060406_02-016 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CNF_060406_03] 거래 사후신고 현황  등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CNF_060406_03 / 거래 사후신고 현황  등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngRegist.jsp (270 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileList.do, /goPagination.do |
| 진입 경로 | CpclSatExcMngController.modify → /cpcl/satexcmng/modify.do |
| 호출 파라미터 | planId, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId |
| 화면 목적 | 관리부서 담당자가 거래 사후신고 현황  업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpcl/satexc/CpclSatExcMngRegist.jsp:L108-L127 |
| 목록 영역 — 검색 결과 | 그리드(7개 컬럼), 페이징 | - | cpcl/satexc/CpclSatExcMngRegist.jsp:L128-L154 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcl/satexc/CpclSatExcMngRegist.jsp:L14 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satexc/CpclSatExcMngRegist.jsp:L58 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/satexc/CpclSatExcMngRegist.jsp:L155 |
| 버튼 영역 | 목록, 임시저장, 결재요청, 일괄승인, 알림, 엑셀다운, 검색, 승인 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satexc/CpclSatExcMngRegist.jsp:L89-L144 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpclSatExcMngVO.srchSttusCdId} | 공통코드 COM_023(업무상태[7단계]) | 검색 조건 · L111 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 사번 | - | ${cpclSatExcMngVO.srchTy} | 고정 옵션 | 검색 조건 · L114 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclSatExcMngVO.srchWrd} | - | 검색 조건 · L121 |
| 4 | 승인 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 5 | 알림 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 6 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 7 | 신고자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 8 | 거래제목 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 9 | 상태 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 10 | 수정일 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L128 |
| 11 | planId | planId | hidden | - | - | - | ${cpclSatExcMngVO.planId} | - | 화면 간 전달 값 · L7 |
| 12 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatExcMngVO.sttusCdId} | - | 화면 간 전달 값 · L8 |
| 13 | reprtSttusCdId | reprtSttusCdId | hidden | - | - | - | ${cpclSatExcMngVO.reprtSttusCdId} | - | 화면 간 전달 값 · L9 |
| 14 | exmntOpn | exmntOpn | hidden | - | - | - | ${cpclSatExcMngVO.exmntOpn} | - | 화면 간 전달 값 · L10 |
| 15 | acnutUserId | acnutUserId | hidden | - | - | - | ${cpclSatExcMngVO.acnutUserId} | - | 화면 간 전달 값 · L164 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcl/satexcmng/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satexc/CpclSatExcMngRegist.jsp:L89 |
| 2 | 임시저장 | click | 저장 처리 | form submit(POST) | /cpcl/satexcmng/save.do / fn_save | 처리 후 리다이렉트(PRG) | cpcl/satexc/CpclSatExcMngRegist.jsp:L91, cpcl/satexc/CpclSatExcMngRegist.jsp:L187 |
| 3 | 결재요청 | click | 저장 처리 | form submit(POST) | /cpcl/satexcmng/save.do / fn_save | 처리 후 리다이렉트(PRG) | cpcl/satexc/CpclSatExcMngRegist.jsp:L92, cpcl/satexc/CpclSatExcMngRegist.jsp:L187 |
| 4 | 일괄승인 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_confmAll() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngRegist.jsp:L102 |
| 5 | 알림 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_trsmSend() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngRegist.jsp:L103 |
| 6 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcl/satexcmng/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcl/satexc/CpclSatExcMngRegist.jsp:L104 |
| 7 | 검색 | click | 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpcl/satexcmng/ajaxList.do / fn_drawAplcntUserList | 응답(JSON) 처리 후 화면 갱신 | cpcl/satexc/CpclSatExcMngRegist.jsp:L123, cpcl/satexc/CpclSatExcMngRegist.jsp:L193 |
| 8 | 승인 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngRegist.jsp:L143 |
| 9 | 알림 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngRegist.jsp:L144 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId == 'CPW_314_006'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId == 'CPW_314_006'(제출종료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L90 |
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId == 'CPW_314_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L101 |
| <spring:message> | 다국어 메시지 키 31건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L24 |
| <form:form> | <form:form commandName="cpclSatExcMngVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (planId, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_023"> | 공통코드 COM_023(업무상태[7단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_023" /> + /api/codes/COM_023 | L111 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L14 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L58 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L155 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclSatExcMngVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpclSatExcMngVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L89 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L195 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L155 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L266 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L43 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L244 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L208 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L143 |

화면 스크립트 함수: `fn_setAplcntUserInfoSearch()` L182, `fn_save()` L187, `fn_drawAplcntUserList()` L193, `fn_setData()` L202, `fn_view()` L260

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatExcMngList (/cpcl/satexcmng/list.do) | 이동 | planId, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| 저장 처리 (/cpcl/satexcmng/save.do) | 처리 | planId, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 엑셀 다운로드 (/cpcl/satexcmng/exceldown.do) | 호출 | planId, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId | 파일 다운로드 | React: Blob 다운로드 |
| 비동기 목록 조회 (/cpcl/satexcmng/ajaxList.do) | 호출 | planId, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnVriablNm, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileList /> |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CNF_060406_03-001 | FN | 검색 조건(상태, 검색구분, 검색어)으로 거래 사후신고 현황  목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CNF_060406_03-002 | FN | '검색 결과' 목록에 승인, 알림, 부서, 신고자, 거래제목, 상태, 수정일 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CNF_060406_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satexcmng/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CNF_060406_03-004 | FN | [임시저장] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satexcmng/save.do). | 유지 | 상 | ④-2 |
| REQ-FN-CNF_060406_03-005 | FN | [결재요청] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satexcmng/save.do). | 유지 | 상 | ④-3 |
| REQ-FN-CNF_060406_03-006 | FN | [일괄승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CNF_060406_03-007 | FN | [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-5 |
| REQ-FN-CNF_060406_03-008 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satexcmng/exceldown.do). | 유지 | 상 | ④-6 |
| REQ-FN-CNF_060406_03-009 | FN | [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpcl/satexcmng/ajaxList.do). | 유지 | 상 | ④-7 |
| REQ-FN-CNF_060406_03-010 | FN | [승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-8 |
| REQ-FN-CNF_060406_03-011 | FN | [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-9 |
| REQ-UI-CNF_060406_03-012 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CNF_060406_03-013 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CNF_060406_03-014 | DT | 화면에서 사용하는 서버 요청 9건(/cpcl/satexcmng/modify.do, /sanctn/incSanctnLine.do, /file/fileList.do, /cpcl/satexcmng/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CNF_060406_03-015 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CNF_060406_03-016 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청, 일괄승인, 알림, 엑셀다운, 검색, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CNF_060406_03-017 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |
| REQ-FN-CNF_060406_03-018 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CNF_060406_03-019 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CNF_060406_04] 거래 사후신고 현황  상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CNF_060406_04 / 거래 사후신고 현황  상세 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satexc/CpclSatExcMngView.jsp (362 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do, /goPagination.do |
| 진입 경로 | CpclSatExcMngController.view → /cpcl/satexcmng/view.do |
| 호출 파라미터 | planId, sttusCdId, exmntOpn, acnutUserId |
| 화면 목적 | 관리부서 담당자가 거래 사후신고 현황  업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cpcl/satexc/CpclSatExcMngView.jsp:L122-L142 |
| 목록 영역 — 검색 결과 | 그리드(7개 컬럼), 페이징 | - | cpcl/satexc/CpclSatExcMngView.jsp:L143-L169 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcl/satexc/CpclSatExcMngView.jsp:L12 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satexc/CpclSatExcMngView.jsp:L69 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/satexc/CpclSatExcMngView.jsp:L170 |
| 버튼 영역 | 기간연장, 목록, 수행종료, 일괄승인, 알림, 엑셀다운, 검색, 승인 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satexc/CpclSatExcMngView.jsp:L43-L159 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpclSatExcMngVO.srchSttusCdId} | 공통코드 COM_023(업무상태[7단계]) | 검색 조건 · L125 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 사번 | - | ${cpclSatExcMngVO.srchTy} | 고정 옵션 | 검색 조건 · L128 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclSatExcMngVO.srchWrd} | - | 검색 조건 · L135 |
| 4 | 승인 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 5 | 알림 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 6 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 7 | 신고자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 8 | 거래제목 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 9 | 상태 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 10 | 수정일 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L143 |
| 11 | planId | planId | hidden | - | - | - | ${cpclSatExcMngVO.planId} | - | 화면 간 전달 값 · L7 |
| 12 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatExcMngVO.sttusCdId} | - | 화면 간 전달 값 · L8 |
| 13 | exmntOpn | exmntOpn | hidden | - | - | - | ${cpclSatExcMngVO.exmntOpn} | - | 화면 간 전달 값 · L9 |
| 14 | acnutUserId | acnutUserId | hidden | - | - | - | ${cpclSatExcMngVO.acnutUserId} | - | 화면 간 전달 값 · L181 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 기간연장 | click | 상태 변경 처리 | form submit(POST) | /cpcl/satexcmng/updateSttus.do / fn_delaySubmit | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satexc/CpclSatExcMngView.jsp:L43, cpcl/satexc/CpclSatExcMngView.jsp:L207 |
| 2 | 기간연장 | click | 상태 변경 처리 | form submit(POST) | /cpcl/satexcmng/updateSttus.do / fn_delaySubmit | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satexc/CpclSatExcMngView.jsp:L55, cpcl/satexc/CpclSatExcMngView.jsp:L207 |
| 3 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcl/satexcmng/search.do / goSrchList | 화면 내 처리 | cpcl/satexc/CpclSatExcMngView.jsp:L103 |
| 4 | 수행종료 | click | 상태 변경 처리 | form submit(POST) | /cpcl/satexcmng/updateSttus.do / fn_endSubmit | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satexc/CpclSatExcMngView.jsp:L105, cpcl/satexc/CpclSatExcMngView.jsp:L219 |
| 5 | 일괄승인 | click | 처리(confmAll), 비동기 목록 조회 | Ajax POST(동기, JSON) | /cpcl/satexcmng/confmAll.do, /cpcl/satexcmng/ajaxList.do / fn_confmAll | 응답(JSON) 처리 후 화면 갱신 | cpcl/satexc/CpclSatExcMngView.jsp:L115, cpcl/satexc/CpclSatExcMngView.jsp:L338 |
| 6 | 알림 | click | 거래 사후신고 현황 ajax알림 | Ajax POST(동기, JSON) | /cpcl/satexcmng/ajaxTrsmSend.do / fn_trsmSend | 응답(JSON) 처리 후 화면 갱신 | cpcl/satexc/CpclSatExcMngView.jsp:L116, cpcl/satexc/CpclSatExcMngView.jsp:L237 |
| 7 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcl/satexcmng/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcl/satexc/CpclSatExcMngView.jsp:L117 |
| 8 | 검색 | click | 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpcl/satexcmng/ajaxList.do / fn_drawAplcntUserList | 응답(JSON) 처리 후 화면 갱신 | cpcl/satexc/CpclSatExcMngView.jsp:L137, cpcl/satexc/CpclSatExcMngView.jsp:L258 |
| 9 | 승인 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngView.jsp:L158 |
| 10 | 알림 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getCheckBoxAll() | 화면 내 처리 | cpcl/satexc/CpclSatExcMngView.jsp:L159 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId ne 'CPW_314_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId ne 'CPW_314_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L10 |
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId == 'CPW_314_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L39 |
| JSTL <c:if> | <c:if test="${cpclSatExcMngVO.sttusCdId != 'CPW_314_005'}"> | 업무 상태(코드)에 따른 표시 분기 — cpclSatExcMngVO.sttusCdId != 'CPW_314_005'(제출중) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L47 |
| <spring:message> | 다국어 메시지 키 39건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cpclSatExcMngVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (planId, sttusCdId, exmntOpn, acnutUserId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_023"> | 공통코드 COM_023(업무상태[7단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_023" /> + /api/codes/COM_023 | L125 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L12 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L69 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L170 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclSatExcMngVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpclSatExcMngVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L117 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L252 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L170 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L209 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L212 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L334 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L38 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L312 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L273 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L158 |

화면 스크립트 함수: `fn_setAplcntUserInfoSearch()` L201, `fn_delaySubmit()` L207, `fn_endSubmit()` L219, `fn_trsmSend()` L237, `fn_drawAplcntUserList()` L258, `fn_setData()` L267, `fn_view()` L328, `fn_confmAll()` L338

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do) | 처리 | planId, sttusCdId, exmntOpn, acnutUserId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CpclSatExcMngList (/cpcl/satexcmng/search.do) | 이동 | planId, sttusCdId, exmntOpn, acnutUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| 처리(confmAll) (/cpcl/satexcmng/confmAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 목록 조회 (/cpcl/satexcmng/ajaxList.do) | 호출 | planId, sttusCdId, exmntOpn, acnutUserId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 거래 사후신고 현황 ajax알림 (/cpcl/satexcmng/ajaxTrsmSend.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 엑셀 다운로드 (/cpcl/satexcmng/exceldown.do) | 호출 | planId, sttusCdId, exmntOpn, acnutUserId | 파일 다운로드 | React: Blob 다운로드 |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileList /> |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CNF_060406_04-001 | FN | 검색 조건(상태, 검색구분, 검색어)으로 거래 사후신고 현황  목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CNF_060406_04-002 | FN | '검색 결과' 목록에 승인, 알림, 부서, 신고자, 거래제목, 상태, 수정일 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CNF_060406_04-003 | FN | [기간연장] 기능을 제공해야 한다 — 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do). | 유지 | 상 | ④-1 |
| REQ-FN-CNF_060406_04-004 | FN | [기간연장] 기능을 제공해야 한다 — 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do). | 유지 | 상 | ④-2 |
| REQ-FN-CNF_060406_04-005 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satexcmng/search.do). | 유지 | 상 | ④-3 |
| REQ-FN-CNF_060406_04-006 | FN | [수행종료] 기능을 제공해야 한다 — 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do). | 유지 | 상 | ④-4 |
| REQ-FN-CNF_060406_04-007 | FN | [일괄승인] 기능을 제공해야 한다 — 처리(confmAll), 비동기 목록 조회 (/cpcl/satexcmng/confmAll.do, /cpcl/satexcmng/ajaxList.do). | 유지 | 상 | ④-5 |
| REQ-FN-CNF_060406_04-008 | FN | [알림] 기능을 제공해야 한다 — 거래 사후신고 현황 ajax알림 (/cpcl/satexcmng/ajaxTrsmSend.do). | 유지 | 상 | ④-6 |
| REQ-FN-CNF_060406_04-009 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satexcmng/exceldown.do). | 유지 | 상 | ④-7 |
| REQ-FN-CNF_060406_04-010 | FN | [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpcl/satexcmng/ajaxList.do). | 유지 | 상 | ④-8 |
| REQ-FN-CNF_060406_04-011 | FN | [승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-9 |
| REQ-FN-CNF_060406_04-012 | FN | [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-10 |
| REQ-UI-CNF_060406_04-013 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-CNF_060406_04-014 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CNF_060406_04-015 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CNF_060406_04-016 | DT | 화면에서 사용하는 서버 요청 11건(/cpcl/satexcmng/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcl/satexcmng/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CNF_060406_04-017 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CNF_060406_04-018 | SC | 버튼유형(COM_020) 권한에 따라 [기간연장, 목록, 수행종료, 일괄승인, 알림, 엑셀다운, 검색, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CNF_060406_04-019 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |
| REQ-FN-CNF_060406_04-020 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CNF_060406_04-021 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CNF_060406_01 | /cpcl/satexcmng/list.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchReprtSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngList | CpclSatExcMngController.list (GenericController) | 목록 조회 |
| 2 | CNF_060406_01 | /cpcl/satexcmng/search.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchReprtSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngList | CpclSatExcMngController.list (GenericController) | 목록 조회 |
| 3 | CNF_060406_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 4 | CNF_060406_01 | /cpcl/satexcmng/modify.do | POST | form submit(POST) | srchSttusCdId, srchReprtSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngRegist | CpclSatExcMngController.modify (GenericController) | 수정 화면 |
| 5 | CNF_060406_01 | /cpcl/satexcmng/view.do | POST | form submit(POST) | srchSttusCdId, srchReprtSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngView | CpclSatExcMngController.view (GenericController) | 상세 조회 |
| 6 | CNF_060406_02 | /cpcl/satexcmng/popup/view.do | POST | 화면 진입(GET/POST) | aplcntUserNm, aplcntDeptNm, excSj, excCn, unityId, exmntOpn, exmntUserNm, exmntDeptNm 외 2 | ModelAndView → CpclSatExcMngPopupView | CpclSatExcMngController.popupView | 팝업 상세 조회 |
| 7 | CNF_060406_02 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 8 | CNF_060406_02 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 9 | CNF_060406_02 | /cpcl/satexcmng/ajaxUpdate.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpclSatExcMngController.ajaxUpdate (GenericController) | 비동기 수정 |
| 10 | CNF_060406_03 | /cpcl/satexcmng/modify.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngRegist | CpclSatExcMngController.modify (GenericController) | 수정 화면 |
| 11 | CNF_060406_03 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 12 | CNF_060406_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 13 | CNF_060406_03 | /cpcl/satexcmng/list.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngList | CpclSatExcMngController.list (GenericController) | 목록 조회 |
| 14 | CNF_060406_03 | /cpcl/satexcmng/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpclSatExcMngController.exceldown | 엑셀 다운로드 |
| 15 | CNF_060406_03 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 16 | CNF_060406_03 | /cpcl/satexcmng/save.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | 리다이렉트(PRG) | CpclSatExcMngController.save (GenericController) | 저장 처리 |
| 17 | CNF_060406_03 | /cpcl/satexcmng/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchSttusCdId, srchTy, srchWrd | JSON {resultCd, message, ...} | CpclSatExcMngController.ajaxList | 비동기 목록 조회 |
| 18 | CNF_060406_03 | /cpcl/satexcmng/popup/view.do | POST | 스크립트 처리(URL 참조) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngPopupView | CpclSatExcMngController.popupView | 팝업 상세 조회 |
| 19 | CNF_060406_04 | /cpcl/satexcmng/view.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngView | CpclSatExcMngController.view (GenericController) | 상세 조회 |
| 20 | CNF_060406_04 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 21 | CNF_060406_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 22 | CNF_060406_04 | /cpcl/satexcmng/search.do | POST | 스크립트 처리 | - | ModelAndView → CpclSatExcMngList | CpclSatExcMngController.list (GenericController) | 목록 조회 |
| 23 | CNF_060406_04 | /cpcl/satexcmng/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpclSatExcMngController.exceldown | 엑셀 다운로드 |
| 24 | CNF_060406_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 25 | CNF_060406_04 | /cpcl/satexcmng/updateSttus.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | 리다이렉트(PRG) | CpclSatExcMngController.updateSttus | 상태 변경 처리 |
| 26 | CNF_060406_04 | /cpcl/satexcmng/ajaxTrsmSend.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpclSatExcMngController.ajaxTrsmSend | 거래 사후신고 현황 ajax알림 |
| 27 | CNF_060406_04 | /cpcl/satexcmng/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchSttusCdId, srchTy, srchWrd | JSON {resultCd, message, ...} | CpclSatExcMngController.ajaxList | 비동기 목록 조회 |
| 28 | CNF_060406_04 | /cpcl/satexcmng/popup/view.do | POST | 스크립트 처리(URL 참조) | srchSttusCdId, srchTy, srchWrd | ModelAndView → CpclSatExcMngPopupView | CpclSatExcMngController.popupView | 팝업 상세 조회 |
| 29 | CNF_060406_04 | /cpcl/satexcmng/confmAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpclSatExcMngController.confmAll | 처리(confmAll) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CNF_060406_01 | list | /api/cpcl/satexcmng | GET | ?srchSttusCdId&srchReprtSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planSj, submitBgnde, sttusCdNm, reprtSttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CNF_060406_01 | /cpcl/satexcmng/modify.do | /api/cpcl/satexcmng/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_02 | cpclSatExcMngVO | /api/cpcl/satexcmng/popup/{aplcntUserId} | GET | path: aplcntUserId | { cpclSatExcMngVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_02 | /cpcl/satexcmng/ajaxUpdate.do | /api/cpcl/satexcmng/{aplcntUserId} | PUT | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_03 | cpclSatExcMngVO | /api/cpcl/satexcmng/{sttusCdId} | GET | path: sttusCdId | { cpclSatExcMngVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_03 | /cpcl/satexcmng/list.do | /api/cpcl/satexcmng | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_03 | /cpcl/satexcmng/exceldown.do | /api/cpcl/satexcmng/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_03 | /cpcl/satexcmng/popup/view.do | /api/cpcl/satexcmng/popup/{sttusCdId} | GET | path: sttusCdId | JSON | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | cpclSatExcMngVO | /api/cpcl/satexcmng/{sttusCdId} | GET | path: sttusCdId | { cpclSatExcMngVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | /cpcl/satexcmng/search.do | /api/cpcl/satexcmng | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | /cpcl/satexcmng/exceldown.do | /api/cpcl/satexcmng/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | /cpcl/satexcmng/updateSttus.do | /api/cpcl/satexcmng/{sttusCdId}/status | PATCH | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | /cpcl/satexcmng/ajaxTrsmSend.do | /api/cpcl/satexcmng/trsmSend | POST | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | /cpcl/satexcmng/popup/view.do | /api/cpcl/satexcmng/popup/{sttusCdId} | GET | path: sttusCdId | JSON | - | 백엔드팀(미정) | 미개발 |
| CNF_060406_04 | /cpcl/satexcmng/confmAll.do | /api/cpcl/satexcmng/confmAll | POST | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_314 | (그룹명 확인 필요) | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_314 | React Query, 세션 동안 유지 |
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |
| COM_023 | 업무상태[7단계] | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/COM_023 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_314 | (그룹명 확인 필요) | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_314 (상태 판단은 API 응답 플래그 권장) | React Query |
| COM_023 | 업무상태[7단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_023 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CNF_060406_02 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CNF_060406_03 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CNF_060406_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CNF_060406_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CNF_060406_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 4본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CNF_060406_01 | CNF_060406_02 | CNF_060406_03 | CNF_060406_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R |  |
| TB_CPCL_SAT_ACNUT | 자기매매 계좌신고 | R | R | R | R |  |
| TB_CPCL_SAT_ACNUT_ITEM | 자기매매 계좌신고_종목 | C, D | C, D | C, D | C, D |  |
| TB_CPCL_SAT_ACNUT_ITEM_HIST | 자기매매 계좌신고_종목_이력 | C | C | C | C |  |
| TB_CPCL_SAT_AFTER_DELNG | 자기매매 사후신고 거내래역 | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCL_SAT_AFTER_EXC | 자기매매 사후신고 수행 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_CPCL_SAT_AFTER_ITEM | 자기매매 사후 계좌신고_종목 | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_CPCL_SAT_AFTER_PLAN | 자기매매 사후신고 계획 | R, U | R, U | R, U | R, U |  |
| TB_CPCL_SAT_AFTER_REPRT | 자기매매 사후신고 결과보고   | C, R, U | C, R, U | C, R, U | C, R, U |  |
| TB_CPCL_SAT_APLCNT_HIST | 자기매매 신고 대상자 이력 | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CNF_060406_01 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMngMapper | cpcl/satexc/CpclSatExcMngMapper.xml |
| CNF_060406_01 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMapper | cpcl/satexc/CpclSatExcMapper.xml |
| CNF_060406_02 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMngMapper | cpcl/satexc/CpclSatExcMngMapper.xml |
| CNF_060406_02 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMapper | cpcl/satexc/CpclSatExcMapper.xml |
| CNF_060406_03 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMngMapper | cpcl/satexc/CpclSatExcMngMapper.xml |
| CNF_060406_03 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMapper | cpcl/satexc/CpclSatExcMapper.xml |
| CNF_060406_04 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMngMapper | cpcl/satexc/CpclSatExcMngMapper.xml |
| CNF_060406_04 | CpclSatExcMngController | CpclSatExcMngServiceImpl | CpclSatExcMapper | cpcl/satexc/CpclSatExcMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcl/satexcmng | GET | CpclSatExcMngController.list → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | ?srchSttusCdId&srchReprtSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planSj, submitBgnde, sttusCdNm, reprtSttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/{planId} | GET | CpclSatExcMngController.modify → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/popup/{aplcntUserId} | GET | CpclSatExcMngController.popupView → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | path: aplcntUserId | { cpclSatExcMngVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/{aplcntUserId} | PUT | CpclSatExcMngController.ajaxUpdate → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/{sttusCdId} | GET | CpclSatExcMngController.modify → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | path: sttusCdId | { cpclSatExcMngVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/excel | GET | CpclSatExcMngController.exceldown → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/popup/{sttusCdId} | GET | CpclSatExcMngController.popupView → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | path: sttusCdId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/{sttusCdId}/status | PATCH | CpclSatExcMngController.updateSttus → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/trsmSend | POST | CpclSatExcMngController.ajaxTrsmSend → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satexcmng/confmAll | POST | CpclSatExcMngController.confmAll → CpclSatExcMngServiceImpl → CpclSatExcMngMapper | body: CpclSatExcMngVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CNF_060406_02 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.planSttusCdId == 'CPW_314_005'(제출중) && cpclSatExcMngVO.sttusCdId == 'COM_023_005'(승인요청) 일 때 [반려] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L234 |
| BR-002 | CNF_060406_02 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.planSttusCdId == 'CPW_314_005'(제출중) && cpclSatExcMngVO.sttusCdId == 'COM_023_005'(승인요청) 일 때 [승인] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L235 |
| BR-003 | CNF_060406_03 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_006'(제출종료) 일 때 [임시저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngRegist.jsp:L91 |
| BR-004 | CNF_060406_03 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_006'(제출종료) 일 때 [결재요청] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngRegist.jsp:L92 |
| BR-005 | CNF_060406_03 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [일괄승인] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngRegist.jsp:L102 |
| BR-006 | CNF_060406_03 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [알림] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngRegist.jsp:L103 |
| BR-007 | CNF_060406_03 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [엑셀다운] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngRegist.jsp:L104 |
| BR-008 | CNF_060406_04 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [기간연장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L43 |
| BR-009 | CNF_060406_04 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [기간연장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L55 |
| BR-010 | CNF_060406_04 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [수행종료] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L105 |
| BR-011 | CNF_060406_04 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [일괄승인] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L115 |
| BR-012 | CNF_060406_04 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [알림] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L116 |
| BR-013 | CNF_060406_04 | 업무 상태(코드)에 따른 표시 분기: cpclSatExcMngVO.sttusCdId == 'CPW_314_005'(제출중) 일 때 [엑셀다운] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L117 |
| BR-014 | 전 화면 | confmAll() — confmAll [코드: COM_023_007(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclSatExcMngServiceImpl.java:L73 |
| BR-015 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclSatExcMngServiceImpl.java:L102 |
| BR-016 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_023_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclSatExcServiceImpl.java:L124 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 제출 종료일자(submitEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatExcMngVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satexc/CpclSatExcMng.xml |
| 검토의견(exmntOpn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclSatExcMngVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satexc/CpclSatExcMng.xml |
| sttusCheck != "COM_023_007"){ flag = false; } }); if(!flag | 스크립트 검증 | 미완료 보고서가 존재합니다. | JS | Zod refine / 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L223 |
| !getCheckboxAt("trsmArr") | 스크립트 검증 | 알림 대상자가 선택되지 않았습니다. | JS | Zod refine / 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L238 |
| !getCheckboxAt("confmArr") | 스크립트 검증 | 대상을 선택하세요. | JS | Zod refine / 서버 검증 | cpcl/satexc/CpclSatExcMngView.jsp:L339 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpcl/satexc/CpclSatExcMngPopupView.jsp:L261 |
| MSG-002 | 확인 | 승인하시겠습니까? | confirm() → 확인 모달 | cpcl/satexc/CpclSatExcMngPopupView.jsp:L265 |
| MSG-003 | 확인 | 거래보고 기간을 연장하시겠습니까? | confirm() → 확인 모달 | cpcl/satexc/CpclSatExcMngView.jsp:L212 |
| MSG-004 | 알림 | 미완료 보고서가 존재합니다. | alert() → Toast | cpcl/satexc/CpclSatExcMngView.jsp:L228 |
| MSG-005 | 확인 | 거래보고 기간을 종료하시겠습니까? | confirm() → 확인 모달 | cpcl/satexc/CpclSatExcMngView.jsp:L230 |
| MSG-006 | 알림 | 알림 대상자가 선택되지 않았습니다. | alert() → Toast | cpcl/satexc/CpclSatExcMngView.jsp:L239 |
| MSG-007 | 확인 | 알림 전송하시겠습니까? | confirm() → 확인 모달 | cpcl/satexc/CpclSatExcMngView.jsp:L242 |
| MSG-008 | 알림 | 대상을 선택하세요. | alert() → Toast | cpcl/satexc/CpclSatExcMngView.jsp:L340 |
| MSG-009 | 확인 | 일괄 승인하시겠습니까? | confirm() → 확인 모달 | cpcl/satexc/CpclSatExcMngView.jsp:L343 |
| MSG-010 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 사후신고 거래 상세보기 (cpw.cl.sat.excPopupTitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 전송중 실패하였습니다. (common.msg.trsm.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 정상적으로 전송되었습니다. (common.msg.trsm.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 부서 (common.dept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 신고자 (cpw.cl.sat.acnutUser) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 수정일 (common.updDt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 검토의견 (cpw.cl.sat.exmntOpn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 검토자 (cpw.cl.sat.exmntUserId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 검토일시 (cpw.cl.sat.exmntDt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 사후신고 거래 현황 (cpw.cl.sat.afterExc.excelFileNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 사후신고 거래 현황 목록 (cpw.cl.sat.afterExc.excelListNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 거래 사후신고 현황 목록 (/cpcl/satexcmng/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CNF_060406_01 |
| 거래 사후신고 현황 검색 (/cpcl/satexcmng/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CNF_060406_02 |
| 거래 사후신고 현황 상세조회 (/cpcl/satexcmng/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CNF_060406_03 |
| 거래 사후신고 현황 엑셀다운 (/cpcl/satexcmng/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CNF_060406_04 |
| 거래 사후신고 현황 ajax목록 (/cpcl/satexcmng/ajaxList.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CNF_060406_05 |
| 거래 사후신고 현황 ajax알림 (/cpcl/satexcmng/ajaxTrsmSend.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CNF_060406_06 |
| 거래 사후신고 팝업 상세보기 (/cpcl/satexcmng/popup/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CNF_060406_07 |
| 거래 사후신고 팝업 상세보기 (/cpcl/satexcmng/popup/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CNF_060406_08 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 41곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planId, aplcntUserId, submitEndde, sttusCdId, reprtSttusCdId, exmntOpn, acnutUserId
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
| CNF_060406_01 | /cpcl/satexcmng/list.do, /cpcl/satexcmng/search.do | /cpcl/satexcmng | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CNF_060406_02 | /cpcl/satexcmng/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CNF_060406_03 | /cpcl/satexcmng/modify.do | /cpcl/satexcmng/new , /cpcl/satexcmng/:sttusCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CNF_060406_04 | /cpcl/satexcmng/view.do | /cpcl/satexcmng/:sttusCdId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CNF_060406_01, CNF_060406_03, CNF_060406_04 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CNF_060406_01, CNF_060406_02, CNF_060406_03, CNF_060406_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CNF_060406_01, CNF_060406_03, CNF_060406_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CNF_060406_01, CNF_060406_02, CNF_060406_03, CNF_060406_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CNF_060406_01, CNF_060406_03, CNF_060406_04 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CNF_060406_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CNF_060406_02, CNF_060406_04 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CNF_060406_02, CNF_060406_03, CNF_060406_04 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CNF_060406_02, CNF_060406_03, CNF_060406_04 |  |
| 업무 | <CpclSatExcMngList /> | cpcl/satexc/CpclSatExcMngList.jsp | CNF_060406_01 | 목록 |
| 업무 | <CpclSatExcMngPopupView /> | cpcl/satexc/CpclSatExcMngPopupView.jsp | CNF_060406_02 | 팝업 |
| 업무 | <CpclSatExcMngRegist /> | cpcl/satexc/CpclSatExcMngRegist.jsp | CNF_060406_03 | 등록·수정 |
| 업무 | <CpclSatExcMngView /> | cpcl/satexc/CpclSatExcMngView.jsp | CNF_060406_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CNF_060406_01, CNF_060406_03, CNF_060406_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CNF_060406_01, CNF_060406_03, CNF_060406_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CNF_060406_02 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CNF_060406_02, CNF_060406_03, CNF_060406_04 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CNF_060406_02, CNF_060406_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CNF_060406_01, CNF_060406_02, CNF_060406_03, CNF_060406_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CNF_060406_01 | REQ-FN-CNF_060406_01-001 — 검색 조건(상태, 결과보고 상태, 검색구분, 검색어)으로 거래 사후신고 현황  목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_01 | REQ-FN-CNF_060406_01-002 — '검색 결과 총 n 건' 목록에 계획제목, 제출일자, 상태, 결과보고 상태 컬럼을 표시해야 한다 (정렬: 계획제목, 제출일자, 상태, 결과보고 상태) · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_01 | REQ-FN-CNF_060406_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satexcmng/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_01 | REQ-FN-CNF_060406_01-004 — 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_01 | REQ-SC-CNF_060406_01-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-001 — '표 #1' 목록에 개설일자, 개설지점, 계좌명, 계좌번호, 본인관계 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-002 — '표 #4' 목록에 계좌명, 거래일, 종목명, 매매유형, 수량, 거래금액, 거래사유 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-003 — 계좌 미보유 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-004 — 신고 대상자, 거래제목, 거래내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-005 — 검토의견, 검토자, 검토일시, 상태 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-006 — [계좌 목록 조회] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-007 — [반려] 기능을 제공해야 한다 — 비동기 수정, 팝업 상세 조회 (/cpcl/satexcmng/ajaxUpdate.do, /cpcl/satexcmng/popup/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-008 — [승인] 기능을 제공해야 한다 — 비동기 수정, 팝업 상세 조회 (/cpcl/satexcmng/ajaxUpdate.do, /cpcl/satexcmng/popup/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-BR-CNF_060406_02-013 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-SC-CNF_060406_02-014 — 버튼유형(COM_020) 권한에 따라 [계좌 목록 조회, 반려, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-015 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_02 | REQ-FN-CNF_060406_02-016 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-001 — 검색 조건(상태, 검색구분, 검색어)으로 거래 사후신고 현황  목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-002 — '검색 결과' 목록에 승인, 알림, 부서, 신고자, 거래제목, 상태, 수정일 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satexcmng/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-004 — [임시저장] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satexcmng/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-005 — [결재요청] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satexcmng/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-006 — [일괄승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-007 — [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-008 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satexcmng/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-009 — [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpcl/satexcmng/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-010 — [승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-011 — [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-BR-CNF_060406_03-015 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-SC-CNF_060406_03-016 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청, 일괄승인, 알림, 엑셀다운, 검색, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-017 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-018 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_03 | REQ-FN-CNF_060406_03-019 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-001 — 검색 조건(상태, 검색구분, 검색어)으로 거래 사후신고 현황  목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-002 — '검색 결과' 목록에 승인, 알림, 부서, 신고자, 거래제목, 상태, 수정일 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-003 — [기간연장] 기능을 제공해야 한다 — 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-004 — [기간연장] 기능을 제공해야 한다 — 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-005 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satexcmng/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-006 — [수행종료] 기능을 제공해야 한다 — 상태 변경 처리 (/cpcl/satexcmng/updateSttus.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-007 — [일괄승인] 기능을 제공해야 한다 — 처리(confmAll), 비동기 목록 조회 (/cpcl/satexcmng/confmAll.do, /cpcl/satexcmng/ajaxList. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-008 — [알림] 기능을 제공해야 한다 — 거래 사후신고 현황 ajax알림 (/cpcl/satexcmng/ajaxTrsmSend.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-009 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satexcmng/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-010 — [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cpcl/satexcmng/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-011 — [승인] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-012 — [알림] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-BR-CNF_060406_04-017 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(3건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-SC-CNF_060406_04-018 — 버튼유형(COM_020) 권한에 따라 [기간연장, 목록, 수행종료, 일괄승인, 알림, 엑셀다운, 검색, 승인] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-019 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-020 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CNF_060406_04 | REQ-FN-CNF_060406_04-021 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
