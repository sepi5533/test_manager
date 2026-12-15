# JSP → React 전환 요구사항 정의서 — CPS_060403 사전신고 결과보고

> 근거: `blueit/docs/screen_analize.pdf` 4.16 이해상충방지(현업(집행)부서) No.163 · 메뉴 ID CPS_060403 · 진입 URL `/cpcl/satbeforeresult/list.do`  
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
| 포함 범위 | CPS_060403 메뉴(이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고) 화면 JSP 6본: CpclSatBeforeResultList, CpclSatBeforeResultRegist, CpclSatBeforeResultView, CpclSatBeforeList, CpclSatBeforeRegist, CpclSatBeforeView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 자기매매 거래구분 코드 | 공통코드 CPW_025 — 매수, 매도, 기타 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_060403_01 | 사전신고 결과보고 목록 | 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | /WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultList.jsp | /cpcl/satbeforeresult/list.do, /cpcl/satbeforeresult/search.do | CpclSatBeforeResultController.list(), CpclSatBeforeResultController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_060403_02 | 사전신고 결과보고 등록/수정 | 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | /WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp | /cpcl/satbeforeresult/modify.do, /cpcl/satbeforeresult/save.do | CpclSatBeforeResultController.modify(), CpclSatBeforeResultController.save() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPS_060403_03 | 사전신고 결과보고 상세 | 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | /WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultView.jsp | /cpcl/satbeforeresult/view.do | CpclSatBeforeResultController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |
| CPS_060403_04 | 사전신고 결과보고 목록 | 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | /WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeList.jsp | /cpcl/satbefore/list.do, /cpcl/satbefore/search.do | CpclSatBeforeController.list(), CpclSatBeforeController.list() | 목록 | N | 유지 | 상 | 하 | 엑셀 다운로드 |
| CPS_060403_05 | 사전신고 결과보고 등록/수정 | 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | /WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeRegist.jsp | /cpcl/satbefore/regist.do, /cpcl/satbefore/modify.do | CpclSatBeforeController.regist(), CpclSatBeforeController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |
| CPS_060403_06 | 사전신고 결과보고 상세 | 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | /WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeView.jsp | /cpcl/satbefore/view.do | CpclSatBeforeController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일; 전자결재 |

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
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |

## 3. 화면 상세 분석

### 3.1 [CPS_060403_01] 사전신고 결과보고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060403_01 / 사전신고 결과보고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultList.jsp (131 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcl/satbeforeresult/list.do); CpclSatBeforeResultController.list → /cpcl/satbeforeresult/list.do; CpclSatBeforeResultController.list → /cpcl/satbeforeresult/search.do |
| 호출 파라미터 | beforeTrdeId, aplcntUserId |
| 화면 목적 | 현업(집행)부서 담당자가 사전신고 결과보고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 거래구분, 거래여부, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L9-L59 |
| 목록 영역 — 표 #1 | 그리드(11개 컬럼), 페이징 | 행 클릭: fn_modify('${r.beforeTrdeId}'); | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L60-L116 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L117 |
| 버튼 영역 | 검색, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L38-L56 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 거래구분 | srchTrdeTyCdId | 선택(콤보) | N | 전체 | - | ${cpclSatBeforeResultVO.srchTrdeTyCdId} | 공통코드 CPW_025(자기매매 거래구분 코드) | 검색 조건 · L13 |
| 2 | 거래여부 | srchTrdeAt | 선택(콤보) | N | 전체 | - | ${cpclSatBeforeResultVO.srchTrdeAt} | 고정 옵션 | 검색 조건 · L17 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 종목명 | - | ${cpclSatBeforeResultVO.srchTy} | 고정 옵션 | 검색 조건 · L27 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclSatBeforeResultVO.srchWrd} | - | 검색 조건 · L35 |
| 5 | 거래구분 | bfTrdeTyCdNm | 출력(그리드) | - | - | - | ${list[].bfTrdeTyCdNm} | - | 목록 표 #1 L60 · 정렬키 TRDE_TY_CD_ID |
| 6 | 계좌 | acnutNo | 출력(그리드) | - | - | - | ${list[].acnutNo} | - | 목록 표 #1 L60 · 정렬키 ACNUT_NO, ACNUT_SJ |
| 7 | 종목명 | bfItemNm | 출력(그리드) | - | - | - | ${list[].bfItemNm} | - | 목록 표 #1 L60 · 정렬키 ITEM_NM |
| 8 | 거래일자 | bfTrdeDe | 출력(그리드) | - | - | - | ${list[].bfTrdeDe} | - | 목록 표 #1 L60 · 정렬키 TRDE_DE |
| 9 | 거래수량 | bfDlnt | 출력(그리드) | - | - | - | ${list[].bfDlnt} | - | 목록 표 #1 L60 · 정렬키 DLNT |
| 10 | 거래단가 | bfDcnt | 출력(그리드) | - | - | - | ${list[].bfDcnt} | - | 목록 표 #1 L60 · 정렬키 DCNT |
| 11 | 거래금액 | bfDlamt | 출력(그리드) | - | - | - | ${list[].bfDlamt} | - | 목록 표 #1 L60 · 정렬키 DLAMT |
| 12 | 거래사유 | bfDelngCn | 출력(그리드) | - | - | - | ${list[].bfDelngCn} | - | 목록 표 #1 L60 · 정렬키 DELNG_CN |
| 13 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L60 · 정렬키 UPD_DT |
| 14 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L60 · 정렬키 STTUS_CD_ID |
| 15 | 거래여부 | trdeAt | 출력(그리드) | - | - | - | ${list[].trdeAt} | - | 목록 표 #1 L60 · 정렬키 TRDE_AT |
| 16 | beforeTrdeId | beforeTrdeId | hidden | - | - | - | ${cpclSatBeforeResultVO.beforeTrdeId} | - | 화면 간 전달 값 · L5 |
| 17 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatBeforeResultVO.aplcntUserId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcl/satbeforeresult/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L38 |
| 2 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcl/satbeforeresult/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L56 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 수정 화면 | form submit(POST) | /cpcl/satbeforeresult/modify.do / fn_modify | 페이지 이동(새로고침) | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L60 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.trdeAt == 'Y'}"> | 조건부 표시 — r.trdeAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L110 |
| JSTL <c:if> | <c:if test="${r.trdeAt == 'N'}"> | 조건부 표시 — r.trdeAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L111 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.sttusCdId == 'COM_021_001' \|\| empty r.sttusCdId}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'COM_021_001'(작성) \|\| empty r.sttusCdId | 삼항 연산자/switch 렌더링 | L92 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L90 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpclSatBeforeResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L4 |
| <form:hidden> | hidden 필드 2건 (beforeTrdeId, aplcntUserId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L5 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTrdeTyCdId" queryKey="selectCodeList" paramVal="CPW_025"> | 공통코드 CPW_025(자기매매 거래구분 코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_025" /> + /api/codes/CPW_025 | L13 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L117 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L38 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L117 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L76 |

화면 스크립트 함수: `fn_view()` L123, `fn_modify()` L127

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cpcl/satbeforeresult/exceldown.do) | 호출 | beforeTrdeId, aplcntUserId | 파일 다운로드 | React: Blob 다운로드 |
| CpclSatBeforeResultRegist (/cpcl/satbeforeresult/modify.do) | 이동 | beforeTrdeId, aplcntUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatBeforeResultView (/cpcl/satbeforeresult/view.do) | 이동 | beforeTrdeId, aplcntUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060403_01-001 | FN | 검색 조건(거래구분, 거래여부, 검색구분, 검색어)으로 사전신고 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_060403_01-002 | FN | '표 #1' 목록에 거래구분, 계좌, 종목명, 거래일자, 거래수량, 거래단가, 거래금액, 거래사유, 등록일, 상태, 거래여부 컬럼을 표시해야 한다 (정렬: 거래구분, 계좌, 종목명, 거래일자, 거래수량, 거래단가, 거래금액, 거래사유, 등록일, 상태, 거래여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060403_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbeforeresult/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060403_01-004 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satbeforeresult/exceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060403_01-005 | FN | 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPS_060403_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_060403_01-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpcl/satbeforeresult/list.do, /cpcl/satbeforeresult/search.do, /cpcl/satbeforeresult/exceldown.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060403_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060403_01-009 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_060403_02] 사전신고 결과보고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060403_02 / 사전신고 결과보고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp (233 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileList.do, /file/fileUpload.do |
| 진입 경로 | CpclSatBeforeResultController.modify → /cpcl/satbeforeresult/modify.do; CpclSatBeforeResultController.save → /cpcl/satbeforeresult/save.do |
| 호출 파라미터 | sttusCdId, acnutId, bfItemNm, bfTrdeTyCdId, bfDlamt, bfTrdeDe, bfDcnt, bfDlnt, bfDelngCn |
| 화면 목적 | 현업(집행)부서 담당자가 사전신고 결과보고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 | 항목 9개 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L28-L70 |
| 입력/표시 영역 — 표 #2 | 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 | 항목 10개 · 필수 8개 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L80-L134 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L18 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L64 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L129 |
| 버튼 영역 | 목록, 임시저장, 결재요청 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L138-L140 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계좌 | acnutNo | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutNo} | - | 출력 · 표 #1 L28 |
| 2 | 계좌 | acnutSj | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutSj} | - | 출력 · 표 #1 L28 |
| 3 | 거래일자 | bfTrdeDe | 표시(조회) | - | - | date | ${cpclSatBeforeResultVO.bfTrdeDe} | - | 출력 · 표 #1 L28 |
| 4 | 거래구분코드 | bfTrdeTyCdNm | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfTrdeTyCdNm} | - | 출력 · 표 #1 L28 |
| 5 | 종목명 | bfItemNm | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfItemNm} | - | 출력 · 표 #1 L28 |
| 6 | 거래수량 | bfDlnt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfDlnt} | - | 출력 · 표 #1 L28 |
| 7 | 거래단가 | bfDcnt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfDcnt} | - | 출력 · 표 #1 L28 |
| 8 | 거래금액 | bfDlamt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfDlamt} | - | 출력 · 표 #1 L28 |
| 9 | 거래사유 | bfDelngCn | 장문(textarea)(읽기전용) | N | - | - | ${cpclSatBeforeResultVO.bfDelngCn} | - | 입력 · 표 #1 L28 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L28 |
| 11 | 거래여부 | trdeAt | 선택(콤보) | Y | 거래완료 | - | ${cpclSatBeforeResultVO.trdeAt} | 고정 옵션 | 입력 · 표 #2 L80 |
| 12 | 계좌 | acnutNo | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutNo} | - | 출력 · 표 #2 L80 |
| 13 | 계좌 | acnutSj | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutSj} | - | 출력 · 표 #2 L80 |
| 14 | 거래일자 | trdeDe | 날짜 | Y | - | date | ${cpclSatBeforeResultVO.trdeDe} | - | 입력 · 표 #2 L80 |
| 15 | 거래구분코드 | trdeTyCdId | 선택(콤보) | Y | - | - | ${cpclSatBeforeResultVO.trdeTyCdId} | 공통코드 CPW_025(자기매매 거래구분 코드) | 입력 · 표 #2 L80 |
| 16 | 종목명 | itemNm | 텍스트 | Y | - | 최대 500 byte | ${cpclSatBeforeResultVO.itemNm} | - | 입력 · 표 #2 L80 |
| 17 | 거래수량 | dlnt | 텍스트 | Y | - | - | ${cpclSatBeforeResultVO.dlnt} | - | 입력 · 표 #2 L80 |
| 18 | 거래단가 | dcnt | 텍스트 | Y | - | 최대 100 byte | ${cpclSatBeforeResultVO.dcnt} | - | 입력 · 표 #2 L80 |
| 19 | 거래금액 | dlamt | 텍스트 | Y | - | 최대 100 byte | ${cpclSatBeforeResultVO.dlamt} | - | 입력 · 표 #2 L80 |
| 20 | 거래사유 | delngCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpclSatBeforeResultVO.delngCn} | - | 입력 · 표 #2 L80 |
| 21 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #2 L80 |
| 22 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatBeforeResultVO.sttusCdId} | - | 화면 간 전달 값 · L7 |
| 23 | acnutId | acnutId | hidden | - | - | - | ${cpclSatBeforeResultVO.acnutId} | - | 화면 간 전달 값 · L8 |
| 24 | bfItemNm | bfItemNm | hidden | - | - | - | ${cpclSatBeforeResultVO.bfItemNm} | - | 화면 간 전달 값 · L9 |
| 25 | bfTrdeTyCdId | bfTrdeTyCdId | hidden | - | - | - | ${cpclSatBeforeResultVO.bfTrdeTyCdId} | - | 화면 간 전달 값 · L10 |
| 26 | bfDlamt | bfDlamt | hidden | - | - | - | ${cpclSatBeforeResultVO.bfDlamt} | - | 화면 간 전달 값 · L11 |
| 27 | bfTrdeDe | bfTrdeDe | hidden | - | - | - | ${cpclSatBeforeResultVO.bfTrdeDe} | - | 화면 간 전달 값 · L12 |
| 28 | bfDcnt | bfDcnt | hidden | - | - | - | ${cpclSatBeforeResultVO.bfDcnt} | - | 화면 간 전달 값 · L13 |
| 29 | bfDlnt | bfDlnt | hidden | - | - | - | ${cpclSatBeforeResultVO.bfDlnt} | - | 화면 간 전달 값 · L14 |
| 30 | bfDelngCn | bfDelngCn | hidden | - | - | - | ${cpclSatBeforeResultVO.bfDelngCn} | - | 화면 간 전달 값 · L15 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcl/satbeforeresult/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L138 |
| 2 | 임시저장 | click | 저장 처리 | form submit(POST) | /cpcl/satbeforeresult/save.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L139, cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L210 |
| 3 | 결재요청 | click | 저장 처리 | form submit(POST) | /cpcl/satbeforeresult/save.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L140, cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L210 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty trdeTyCdId}"> | 데이터 존재 여부에 따른 표시 — empty trdeTyCdId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L104 |
| JSTL <c:set> | <c:set var="trdeTyCdId" value="${cpclSatBeforeResultVO.trdeTyCdId  }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L103 |
| JSTL <c:set> | <c:set var="trdeTyCdId" value="${cpclSatBeforeResultVO.bfTrdeTyCdId  }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L105 |
| <spring:message> | 다국어 메시지 키 29건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L26 |
| <form:form> | <form:form commandName="cpclSatBeforeResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 9건 (sttusCdId, acnutId, bfItemNm, bfTrdeTyCdId, bfDlamt, bfTrdeDe, bfDcnt, bfDlnt, bfDelngCn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="trdeTyCdId" queryKey="selectCodeList" paramVal="CPW_025"> | 공통코드 CPW_025(자기매매 거래구분 코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_025" /> + /api/codes/CPW_025 | L108 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L18 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L64 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L129 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclSatBeforeResultVO" staticJavascript="false" xhtml="tru | Commons Validator 클라이언트 검증 스크립트 생성(cpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L138 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L129 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L214 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L224 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L100 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L146 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L114 |

화면 스크립트 함수: `fn_check()` L158, `fn_checkTradeAt()` L180, `fn_save()` L210

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatBeforeResultList (/cpcl/satbeforeresult/list.do) | 이동 | sttusCdId, acnutId, bfItemNm, bfTrdeTyCdId, bfDlamt, bfTrdeDe, bfDcnt, bfDlnt, bfDelngCn | 페이지 이동(form submit) | React: navigate(route, state) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileList /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060403_02-001 | FN | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060403_02-002 | FN | 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다 (필수: 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액). | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_060403_02-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbeforeresult/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060403_02-004 | FN | [임시저장] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satbeforeresult/save.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060403_02-005 | FN | [결재요청] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satbeforeresult/save.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPS_060403_02-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060403_02-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpcl/satbeforeresult/modify.do, /cpcl/satbeforeresult/save.do, /sanctn/incSanctnLine.do, /file/fileList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_060403_02-008 | BR | 필수 항목(거래여부, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_060403_02-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060403_02-010 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_060403_02-011 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPS_060403_03] 사전신고 결과보고 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060403_03 / 사전신고 결과보고 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultView.jsp (128 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpclSatBeforeResultController.view → /cpcl/satbeforeresult/view.do |
| 호출 파라미터 | aplcntUserId, acnutId |
| 화면 목적 | 현업(집행)부서 담당자가 사전신고 결과보고 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 | 항목 9개 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L17-L59 |
| 입력/표시 영역 — 표 #2 | 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래금액, 거래수량, 거래단가, 거래사유, 파일첨부 | 항목 10개 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L65-L113 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L9 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L53 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L108 |
| 버튼 영역 | 목록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L117-L120 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계좌 | acnutNo | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutNo} | - | 출력 · 표 #1 L17 |
| 2 | 계좌 | acnutSj | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutSj} | - | 출력 · 표 #1 L17 |
| 3 | 거래일자 | bfTrdeDe | 표시(조회) | - | - | date | ${cpclSatBeforeResultVO.bfTrdeDe} | - | 출력 · 표 #1 L17 |
| 4 | 거래구분코드 | bfTrdeTyCdNm | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfTrdeTyCdNm} | - | 출력 · 표 #1 L17 |
| 5 | 종목명 | bfItemNm | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfItemNm} | - | 출력 · 표 #1 L17 |
| 6 | 거래수량 | bfDlnt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfDlnt} | - | 출력 · 표 #1 L17 |
| 7 | 거래단가 | bfDcnt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfDcnt} | - | 출력 · 표 #1 L17 |
| 8 | 거래금액 | bfDlamt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.bfDlamt} | - | 출력 · 표 #1 L17 |
| 9 | 거래사유 | bfDelngCn | 장문(textarea) | - | - | - | ${cpclSatBeforeResultVO.bfDelngCn} | - | 출력 · 표 #1 L17 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L17 |
| 11 | 거래여부 | trdeAt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.trdeAt} | - | 출력 · 표 #2 L65 |
| 12 | 계좌 | acnutNo | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutNo} | - | 출력 · 표 #2 L65 |
| 13 | 계좌 | acnutSj | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.acnutSj} | - | 출력 · 표 #2 L65 |
| 14 | 거래일자 | trdeDe | 표시(조회) | - | - | date | ${cpclSatBeforeResultVO.trdeDe} | - | 출력 · 표 #2 L65 |
| 15 | 거래구분코드 | trdeTyCdNm | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.trdeTyCdNm} | - | 출력 · 표 #2 L65 |
| 16 | 종목명 | itemNm | 표시(조회) | - | - | 최대 500 byte | ${cpclSatBeforeResultVO.itemNm} | - | 출력 · 표 #2 L65 |
| 17 | 거래금액 | dlamt | 표시(조회) | - | - | 최대 100 byte | ${cpclSatBeforeResultVO.dlamt} | - | 출력 · 표 #2 L65 |
| 18 | 거래수량 | dlnt | 표시(조회) | - | - | - | ${cpclSatBeforeResultVO.dlnt} | - | 출력 · 표 #2 L65 |
| 19 | 거래단가 | dcnt | 표시(조회) | - | - | 최대 100 byte | ${cpclSatBeforeResultVO.dcnt} | - | 출력 · 표 #2 L65 |
| 20 | 거래사유 | delngCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpclSatBeforeResultVO.delngCn} | - | 출력 · 표 #2 L65 |
| 21 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L65 |
| 22 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatBeforeResultVO.aplcntUserId} | - | 화면 간 전달 값 · L6 |
| 23 | acnutId | acnutId | hidden | - | - | - | ${cpclSatBeforeResultVO.acnutId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcl/satbeforeresult/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L117 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcl/satbeforeresult/modify.do / goAction | 페이지 이동(새로고침) | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L119 |
| 3 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcl/satbeforeresult/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L120 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeResultVO.bfDcnt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeResultVO.bfDcnt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeResultVO.bfDlamt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeResultVO.bfDlamt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L44 |
| JSTL <c:if> | <c:if test="${cpclSatBeforeResultVO.trdeAt == 'Y'}"> | 조건부 표시 — cpclSatBeforeResultVO.trdeAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L75 |
| JSTL <c:if> | <c:if test="${cpclSatBeforeResultVO.trdeAt == 'N'}"> | 조건부 표시 — cpclSatBeforeResultVO.trdeAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L76 |
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeResultVO.dlamt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeResultVO.dlamt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L93 |
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeResultVO.dcnt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeResultVO.dcnt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L99 |
| JSTL <c:if> | <c:if test="${cpclSatBeforeResultVO.calBtn == true}"> | 조건부 표시 — cpclSatBeforeResultVO.calBtn == true | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L118 |
| <spring:message> | 다국어 메시지 키 30건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpclSatBeforeResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (aplcntUserId, acnutId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L9 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L53 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L108 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L117 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L120 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatBeforeResultList (/cpcl/satbeforeresult/list.do) | 이동 | aplcntUserId, acnutId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatBeforeResultRegist (/cpcl/satbeforeresult/modify.do) | 이동 | aplcntUserId, acnutId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcl/satbeforeresult/delete.do) | 처리 | aplcntUserId, acnutId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileVriablNm, pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060403_03-001 | FN | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060403_03-002 | FN | 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래금액, 거래수량, 거래단가, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_060403_03-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbeforeresult/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060403_03-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/satbeforeresult/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060403_03-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satbeforeresult/delete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPS_060403_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060403_03-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpcl/satbeforeresult/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcl/satbeforeresult/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060403_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060403_03-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_060403_03-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPS_060403_04] 사전신고 결과보고 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060403_04 / 사전신고 결과보고 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeList.jsp (124 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpclSatBeforeController.list → /cpcl/satbefore/list.do; CpclSatBeforeController.list → /cpcl/satbefore/search.do |
| 호출 파라미터 | beforeTrdeId, aplcntUserId |
| 화면 목적 | 현업(집행)부서 담당자가 사전신고 결과보고 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 거래일자, ~, 거래구분, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpcl/satbefore/CpclSatBeforeList.jsp:L11-L54 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(10개 컬럼), 페이징 | 행 클릭: fn_view('${r.beforeTrdeId}'); | cpcl/satbefore/CpclSatBeforeList.jsp:L63-L111 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcl/satbefore/CpclSatBeforeList.jsp:L112 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satbefore/CpclSatBeforeList.jsp:L47-L58 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 거래일자 | srchBgnde | 날짜 | N | - | date | ${cpclSatBeforeVO.srchBgnde} | - | 검색 조건 · L16 |
| 2 | ~ | srchEndde | 날짜 | N | - | date | ${cpclSatBeforeVO.srchEndde} | - | 검색 조건 · L20 |
| 3 | 거래구분 | srchTrdeTyCdId | 선택(콤보) | N | 전체 | - | ${cpclSatBeforeVO.srchTrdeTyCdId} | 공통코드 CPW_025(자기매매 거래구분 코드) | 검색 조건 · L28 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 종목명 | - | ${cpclSatBeforeVO.srchTy} | 고정 옵션 | 검색 조건 · L36 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpclSatBeforeVO.srchWrd} | - | 검색 조건 · L44 |
| 6 | 거래구분 | trdeTyCdNm | 출력(그리드) | - | - | - | ${list[].trdeTyCdNm} | - | 목록 표 #1 L63 · 정렬키 TRDE_TY_CD_ID |
| 7 | 계좌 | acnutSj | 출력(그리드) | - | - | - | ${list[].acnutSj} | - | 목록 표 #1 L63 · 정렬키 ACNUT_NO, ACNUT_SJ |
| 8 | 종목명 | itemNm | 출력(그리드) | - | - | - | ${list[].itemNm} | - | 목록 표 #1 L63 · 정렬키 ITEM_NM |
| 9 | 거래일자 | trdeDe | 출력(그리드) | - | - | - | ${list[].trdeDe} | - | 목록 표 #1 L63 · 정렬키 TRDE_DE |
| 10 | 거래수량 | dlnt | 출력(그리드) | - | - | - | ${list[].dlnt} | - | 목록 표 #1 L63 · 정렬키 DLNT |
| 11 | 거래단가 | dcnt | 출력(그리드) | - | - | - | ${list[].dcnt} | - | 목록 표 #1 L63 · 정렬키 DCNT |
| 12 | 거래금액 | dlamt | 출력(그리드) | - | - | - | ${list[].dlamt} | - | 목록 표 #1 L63 · 정렬키 DLAMT |
| 13 | 거래사유 | delngCn | 출력(그리드) | - | - | - | ${list[].delngCn} | - | 목록 표 #1 L63 · 정렬키 DELNG_CN |
| 14 | 등록일 | updDe | 출력(그리드) | - | - | - | ${list[].updDe} | - | 목록 표 #1 L63 · 정렬키 UPD_DT |
| 15 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L63 · 정렬키 STTUS_CD_ID |
| 16 | beforeTrdeId | beforeTrdeId | hidden | - | - | - | ${cpclSatBeforeVO.beforeTrdeId} | - | 화면 간 전달 값 · L7 |
| 17 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatBeforeVO.aplcntUserId} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcl/satbefore/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satbefore/CpclSatBeforeList.jsp:L47 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcl/satbefore/regist.do / goAction | 페이지 이동(새로고침) | cpcl/satbefore/CpclSatBeforeList.jsp:L57 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpcl/satbefore/exceldown.do / goAction | 엑셀 파일 다운로드 | cpcl/satbefore/CpclSatBeforeList.jsp:L58 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcl/satbefore/view.do / fn_view | 페이지 이동(새로고침) | cpcl/satbefore/CpclSatBeforeList.jsp:L63 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${trgetAt == 'Y'}"> | 조건부 표시 — trgetAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L57 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L96 |
| <spring:message> | 다국어 메시지 키 22건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L13 |
| <form:form> | <form:form commandName="cpclSatBeforeVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (beforeTrdeId, aplcntUserId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchTrdeTyCdId" queryKey="selectCodeList" paramVal="CPW_025"> | 공통코드 CPW_025(자기매매 거래구분 코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_025" /> + /api/codes/CPW_025 | L28 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L112 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L47 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L112 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L83 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L16 |

화면 스크립트 함수: `fn_view()` L119

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatBeforeRegist (/cpcl/satbefore/regist.do) | 이동 | beforeTrdeId, aplcntUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cpcl/satbefore/exceldown.do) | 호출 | beforeTrdeId, aplcntUserId | 파일 다운로드 | React: Blob 다운로드 |
| CpclSatBeforeView (/cpcl/satbefore/view.do) | 이동 | beforeTrdeId, aplcntUserId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060403_04-001 | FN | 검색 조건(거래일자, ~, 거래구분, 검색구분, 검색어)으로 사전신고 결과보고 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_060403_04-002 | FN | '검색 결과 총 n 건' 목록에 거래구분, 계좌, 종목명, 거래일자, 거래수량, 거래단가, 거래금액, 거래사유, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 거래구분, 계좌, 종목명, 거래일자, 거래수량, 거래단가, 거래금액, 거래사유, 등록일, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060403_04-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbefore/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060403_04-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satbefore/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060403_04-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satbefore/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060403_04-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060403_04-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_060403_04-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpcl/satbefore/list.do, /cpcl/satbefore/search.do, /cpcl/satbefore/regist.do, /cpcl/satbefore/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060403_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060403_04-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.5 [CPS_060403_05] 사전신고 결과보고 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060403_05 / 사전신고 결과보고 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeRegist.jsp (113 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do |
| 진입 경로 | CpclSatBeforeController.regist → /cpcl/satbefore/regist.do; CpclSatBeforeController.modify → /cpcl/satbefore/modify.do |
| 호출 파라미터 | sttusCdId |
| 화면 목적 | 현업(집행)부서 담당자가 사전신고 결과보고 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 | 항목 9개 · 필수 7개 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L21-L76 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L13 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L71 |
| 버튼 영역 | 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L80-L83 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계좌 | acnutId | 선택(콤보) | Y | 선택 | - | ${cpclSatBeforeVO.acnutId} | 모델 목록(동적 옵션) | 입력 · 표 #1 L21 |
| 2 | 거래일자 | trdeDe | 날짜 | Y | - | date | ${cpclSatBeforeVO.trdeDe} | - | 입력 · 표 #1 L21 |
| 3 | 거래구분코드 | trdeTyCdId | 선택(콤보) | Y | - | - | ${cpclSatBeforeVO.trdeTyCdId} | 공통코드 CPW_025(자기매매 거래구분 코드) | 입력 · 표 #1 L21 |
| 4 | 종목명 | itemNm | 텍스트 | Y | - | 최대 500 byte | ${cpclSatBeforeVO.itemNm} | - | 입력 · 표 #1 L21 |
| 5 | 거래수량 | dlnt | 텍스트 | Y | - | - | ${cpclSatBeforeVO.dlnt} | - | 입력 · 표 #1 L21 |
| 6 | 거래단가 | dcnt | 텍스트 | Y | - | 최대 100 byte | ${cpclSatBeforeVO.dcnt} | - | 입력 · 표 #1 L21 |
| 7 | 거래금액 | dlamt | 텍스트 | Y | - | 최대 100 byte | ${cpclSatBeforeVO.dlamt} | - | 입력 · 표 #1 L21 |
| 8 | 거래사유 | delngCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpclSatBeforeVO.delngCn} | - | 입력 · 표 #1 L21 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L21 |
| 10 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpclSatBeforeVO.sttusCdId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcl/satbefore/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcl/satbefore/CpclSatBeforeRegist.jsp:L80 |
| 2 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcl/satbefore/insert.do, /cpcl/satbefore/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbefore/CpclSatBeforeRegist.jsp:L81, cpcl/satbefore/CpclSatBeforeRegist.jsp:L93 |
| 3 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcl/satbefore/insert.do, /cpcl/satbefore/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbefore/CpclSatBeforeRegist.jsp:L82, cpcl/satbefore/CpclSatBeforeRegist.jsp:L93 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcl/satbefore/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbefore/CpclSatBeforeRegist.jsp:L83 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpclSatBeforeVO.beforeTrdeId}"> | 데이터 존재 여부에 따른 표시 — empty cpclSatBeforeVO.beforeTrdeId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeVO.acnutId}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeVO.acnutId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L83 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:choose>/<c:when> | <c:when test="${!empty acnutList}"> | 데이터 존재 여부에 따른 표시 — !empty acnutList | 삼항 연산자/switch 렌더링 | L33 |
| JSTL <c:forEach> | <c:forEach items="${acnutList }" var="a"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L35 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L29 |
| <form:form> | <form:form commandName="cpclSatBeforeVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (sttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="trdeTyCdId" queryKey="selectCodeList" paramVal="CPW_025"> | 공통코드 CPW_025(자기매매 거래구분 코드) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_025" /> + /api/codes/CPW_025 | L50 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L13 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L71 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpclSatBeforeVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L80 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L71 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L95 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L83 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L46 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L89 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L56 |

화면 스크립트 함수: `fn_save()` L93

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatBeforeList (/cpcl/satbefore/list.do) | 이동 | sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpcl/satbefore/insert.do) | 처리 | sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcl/satbefore/update.do) | 처리 | sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpcl/satbefore/delete.do) | 처리 | sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060403_05-001 | FN | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다 (필수: 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060403_05-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbefore/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060403_05-003 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcl/satbefore/insert.do, /cpcl/satbefore/update.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060403_05-004 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcl/satbefore/insert.do, /cpcl/satbefore/update.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060403_05-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satbefore/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060403_05-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060403_05-007 | DT | 화면에서 사용하는 서버 요청 8건(/cpcl/satbefore/regist.do, /cpcl/satbefore/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_060403_05-008 | BR | 필수 항목(계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_060403_05-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060403_05-010 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPS_060403_05-011 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.6 [CPS_060403_06] 사전신고 결과보고 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_060403_06 / 사전신고 결과보고 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeView.jsp (71 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do |
| 진입 경로 | CpclSatBeforeController.view → /cpcl/satbefore/view.do |
| 호출 파라미터 | aplcntUserId, acnutId |
| 화면 목적 | 현업(집행)부서 담당자가 사전신고 결과보고 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 | 항목 9개 | cpcl/satbefore/CpclSatBeforeView.jsp:L15-L56 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcl/satbefore/CpclSatBeforeView.jsp:L9 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcl/satbefore/CpclSatBeforeView.jsp:L51 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcl/satbefore/CpclSatBeforeView.jsp:L60-L64 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계좌 | acnutNo | 표시(조회) | - | - | - | ${cpclSatBeforeVO.acnutNo} | - | 출력 · 표 #1 L15 |
| 2 | 계좌 | acnutSj | 표시(조회) | - | - | - | ${cpclSatBeforeVO.acnutSj} | - | 출력 · 표 #1 L15 |
| 3 | 거래일자 | trdeDe | 표시(조회) | - | - | date | ${cpclSatBeforeVO.trdeDe} | - | 출력 · 표 #1 L15 |
| 4 | 거래구분코드 | trdeTyCdNm | 표시(조회) | - | - | - | ${cpclSatBeforeVO.trdeTyCdNm} | - | 출력 · 표 #1 L15 |
| 5 | 종목명 | itemNm | 표시(조회) | - | - | 최대 500 byte | ${cpclSatBeforeVO.itemNm} | - | 출력 · 표 #1 L15 |
| 6 | 거래수량 | dlnt | 표시(조회) | - | - | - | ${cpclSatBeforeVO.dlnt} | - | 출력 · 표 #1 L15 |
| 7 | 거래단가 | dcnt | 표시(조회) | - | - | 최대 100 byte | ${cpclSatBeforeVO.dcnt} | - | 출력 · 표 #1 L15 |
| 8 | 거래금액 | dlamt | 표시(조회) | - | - | 최대 100 byte | ${cpclSatBeforeVO.dlamt} | - | 출력 · 표 #1 L15 |
| 9 | 거래사유 | delngCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpclSatBeforeVO.delngCn} | - | 출력 · 표 #1 L15 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L15 |
| 11 | aplcntUserId | aplcntUserId | hidden | - | - | - | ${cpclSatBeforeVO.aplcntUserId} | - | 화면 간 전달 값 · L6 |
| 12 | acnutId | acnutId | hidden | - | - | - | ${cpclSatBeforeVO.acnutId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcl/satbefore/search.do / goSrchList | 화면 내 처리 | cpcl/satbefore/CpclSatBeforeView.jsp:L60 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcl/satbefore/regist.do / goAction | 페이지 이동(새로고침) | cpcl/satbefore/CpclSatBeforeView.jsp:L61 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpcl/satbefore/modify.do / goAction | 페이지 이동(새로고침) | cpcl/satbefore/CpclSatBeforeView.jsp:L63 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcl/satbefore/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcl/satbefore/CpclSatBeforeView.jsp:L64 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeVO.dcnt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeVO.dcnt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${!empty cpclSatBeforeVO.dlamt}"> | 데이터 존재 여부에 따른 표시 — !empty cpclSatBeforeVO.dlamt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| JSTL <c:if> | <c:if test="${cpclSatBeforeVO.calBtn == true}"> | 조건부 표시 — cpclSatBeforeVO.calBtn == true | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L62 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="cpclSatBeforeVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (aplcntUserId, acnutId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L9 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L51 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L61 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L64 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpclSatBeforeList (/cpcl/satbefore/search.do) | 이동 | aplcntUserId, acnutId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatBeforeRegist (/cpcl/satbefore/regist.do) | 이동 | aplcntUserId, acnutId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpclSatBeforeRegist (/cpcl/satbefore/modify.do) | 이동 | aplcntUserId, acnutId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcl/satbefore/delete.do) | 처리 | aplcntUserId, acnutId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_060403_06-001 | FN | 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_060403_06-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbefore/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_060403_06-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satbefore/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_060403_06-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/satbefore/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_060403_06-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satbefore/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPS_060403_06-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_060403_06-007 | DT | 화면에서 사용하는 서버 요청 7건(/cpcl/satbefore/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcl/satbefore/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_060403_06-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_060403_06-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPS_060403_06-010 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_060403_01 | /cpcl/satbeforeresult/list.do | POST | 화면 진입(GET/POST) | srchTrdeTyCdId, srchTrdeAt, srchTy, srchWrd | ModelAndView → CpclSatBeforeResultList | CpclSatBeforeResultController.list (GenericController) | 목록 조회 |
| 2 | CPS_060403_01 | /cpcl/satbeforeresult/search.do | POST | 화면 진입(GET/POST) | srchTrdeTyCdId, srchTrdeAt, srchTy, srchWrd | ModelAndView → CpclSatBeforeResultList | CpclSatBeforeResultController.list (GenericController) | 목록 조회 |
| 3 | CPS_060403_01 | /cpcl/satbeforeresult/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpclSatBeforeResultController.exceldown | 엑셀 다운로드 |
| 4 | CPS_060403_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPS_060403_01 | /cpcl/satbeforeresult/view.do | POST | form submit(POST) | srchTrdeTyCdId, srchTrdeAt, srchTy, srchWrd | ModelAndView → CpclSatBeforeResultView | CpclSatBeforeResultController.view (GenericController) | 상세 조회 |
| 6 | CPS_060403_01 | /cpcl/satbeforeresult/modify.do | POST | form submit(POST) | srchTrdeTyCdId, srchTrdeAt, srchTy, srchWrd | ModelAndView → CpclSatBeforeResultRegist | CpclSatBeforeResultController.modify (GenericController) | 수정 화면 |
| 7 | CPS_060403_02 | /cpcl/satbeforeresult/modify.do | POST | 화면 진입(GET/POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | ModelAndView → CpclSatBeforeResultRegist | CpclSatBeforeResultController.modify (GenericController) | 수정 화면 |
| 8 | CPS_060403_02 | /cpcl/satbeforeresult/save.do | POST | 화면 진입(GET/POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | ModelAndView → CpclSatBeforeResultRegist | CpclSatBeforeResultController.save | 저장 처리 |
| 9 | CPS_060403_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 10 | CPS_060403_02 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 11 | CPS_060403_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 12 | CPS_060403_02 | /cpcl/satbeforeresult/list.do | POST | form submit(POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | ModelAndView → CpclSatBeforeResultList | CpclSatBeforeResultController.list (GenericController) | 목록 조회 |
| 13 | CPS_060403_03 | /cpcl/satbeforeresult/view.do | POST | 화면 진입(GET/POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | ModelAndView → CpclSatBeforeResultView | CpclSatBeforeResultController.view (GenericController) | 상세 조회 |
| 14 | CPS_060403_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 15 | CPS_060403_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 16 | CPS_060403_03 | /cpcl/satbeforeresult/list.do | POST | form submit(POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | ModelAndView → CpclSatBeforeResultList | CpclSatBeforeResultController.list (GenericController) | 목록 조회 |
| 17 | CPS_060403_03 | /cpcl/satbeforeresult/modify.do | POST | form submit(POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | ModelAndView → CpclSatBeforeResultRegist | CpclSatBeforeResultController.modify (GenericController) | 수정 화면 |
| 18 | CPS_060403_03 | /cpcl/satbeforeresult/delete.do | POST | confirm 후 form submit(POST) | acnutNo, acnutSj, bfTrdeDe, bfTrdeTyCdNm, bfItemNm, bfDlnt, bfDcnt, bfDlamt 외 13 | 리다이렉트(PRG) | CpclSatBeforeResultController.delete (GenericController) | 삭제 처리 |
| 19 | CPS_060403_04 | /cpcl/satbefore/list.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchTrdeTyCdId, srchTy, srchWrd | ModelAndView → CpclSatBeforeList | CpclSatBeforeController.list | 목록 조회 |
| 20 | CPS_060403_04 | /cpcl/satbefore/search.do | POST | 화면 진입(GET/POST) | srchBgnde, srchEndde, srchTrdeTyCdId, srchTy, srchWrd | ModelAndView → CpclSatBeforeList | CpclSatBeforeController.list | 목록 조회 |
| 21 | CPS_060403_04 | /cpcl/satbefore/regist.do | POST | form submit(POST) | srchBgnde, srchEndde, srchTrdeTyCdId, srchTy, srchWrd | ModelAndView → CpclSatBeforeRegist | CpclSatBeforeController.regist | 등록 화면 |
| 22 | CPS_060403_04 | /cpcl/satbefore/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpclSatBeforeController.exceldown | 엑셀 다운로드 |
| 23 | CPS_060403_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 24 | CPS_060403_04 | /cpcl/satbefore/view.do | POST | form submit(POST) | srchBgnde, srchEndde, srchTrdeTyCdId, srchTy, srchWrd | ModelAndView → CpclSatBeforeView | CpclSatBeforeController.view (GenericController) | 상세 조회 |
| 25 | CPS_060403_05 | /cpcl/satbefore/regist.do | POST | 화면 진입(GET/POST) | acnutId, trdeDe, trdeTyCdId, itemNm, dlnt, dcnt, dlamt, delngCn 외 1 | ModelAndView → CpclSatBeforeRegist | CpclSatBeforeController.regist | 등록 화면 |
| 26 | CPS_060403_05 | /cpcl/satbefore/modify.do | POST | 화면 진입(GET/POST) | acnutId, trdeDe, trdeTyCdId, itemNm, dlnt, dcnt, dlamt, delngCn 외 1 | ModelAndView → CpclSatBeforeRegist | CpclSatBeforeController.modify | 수정 화면 |
| 27 | CPS_060403_05 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 28 | CPS_060403_05 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 29 | CPS_060403_05 | /cpcl/satbefore/list.do | POST | form submit(POST) | acnutId, trdeDe, trdeTyCdId, itemNm, dlnt, dcnt, dlamt, delngCn 외 1 | ModelAndView → CpclSatBeforeList | CpclSatBeforeController.list | 목록 조회 |
| 30 | CPS_060403_05 | /cpcl/satbefore/delete.do | POST | confirm 후 form submit(POST) | acnutId, trdeDe, trdeTyCdId, itemNm, dlnt, dcnt, dlamt, delngCn 외 1 | 리다이렉트(PRG) | CpclSatBeforeController.delete (GenericController) | 삭제 처리 |
| 31 | CPS_060403_05 | /cpcl/satbefore/insert.do | POST | form submit(POST) | acnutId, trdeDe, trdeTyCdId, itemNm, dlnt, dcnt, dlamt, delngCn 외 1 | 리다이렉트(PRG) | CpclSatBeforeController.insert (GenericController) | 등록 처리 |
| 32 | CPS_060403_05 | /cpcl/satbefore/update.do | POST | form submit(POST) | acnutId, trdeDe, trdeTyCdId, itemNm, dlnt, dcnt, dlamt, delngCn 외 1 | 리다이렉트(PRG) | CpclSatBeforeController.update (GenericController) | 수정 처리 |
| 33 | CPS_060403_06 | /cpcl/satbefore/view.do | POST | 화면 진입(GET/POST) | acnutNo, acnutSj, trdeDe, trdeTyCdNm, itemNm, dlnt, dcnt, dlamt 외 2 | ModelAndView → CpclSatBeforeView | CpclSatBeforeController.view (GenericController) | 상세 조회 |
| 34 | CPS_060403_06 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 35 | CPS_060403_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 36 | CPS_060403_06 | /cpcl/satbefore/search.do | POST | 스크립트 처리 | - | ModelAndView → CpclSatBeforeList | CpclSatBeforeController.list | 목록 조회 |
| 37 | CPS_060403_06 | /cpcl/satbefore/regist.do | POST | form submit(POST) | acnutNo, acnutSj, trdeDe, trdeTyCdNm, itemNm, dlnt, dcnt, dlamt 외 2 | ModelAndView → CpclSatBeforeRegist | CpclSatBeforeController.regist | 등록 화면 |
| 38 | CPS_060403_06 | /cpcl/satbefore/modify.do | POST | form submit(POST) | acnutNo, acnutSj, trdeDe, trdeTyCdNm, itemNm, dlnt, dcnt, dlamt 외 2 | ModelAndView → CpclSatBeforeRegist | CpclSatBeforeController.modify | 수정 화면 |
| 39 | CPS_060403_06 | /cpcl/satbefore/delete.do | POST | confirm 후 form submit(POST) | acnutNo, acnutSj, trdeDe, trdeTyCdNm, itemNm, dlnt, dcnt, dlamt 외 2 | 리다이렉트(PRG) | CpclSatBeforeController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_060403_01 | list | /api/cpcl/satbeforeresult | GET | ?srchTrdeTyCdId&srchTrdeAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [bfTrdeTyCdNm, acnutNo, bfItemNm, bfTrdeDe, bfDlnt, bfDcnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_060403_01 | /cpcl/satbeforeresult/exceldown.do | /api/cpcl/satbeforeresult/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_01 | /cpcl/satbeforeresult/view.do | /api/cpcl/satbeforeresult/{beforeTrdeId} | GET | path: beforeTrdeId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_02 | cpclSatBeforeResultVO | /api/cpcl/satbeforeresult/{sttusCdId} | GET | path: sttusCdId | { cpclSatBeforeResultVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_02 | /cpcl/satbeforeresult/list.do | /api/cpcl/satbeforeresult | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_03 | cpclSatBeforeResultVO | /api/cpcl/satbeforeresult/{aplcntUserId} | GET | path: aplcntUserId | { cpclSatBeforeResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_03 | /cpcl/satbeforeresult/list.do | /api/cpcl/satbeforeresult | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_04 | list | /api/cpcl/satbefore | GET | ?srchBgnde&srchEndde&srchTrdeTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [trdeTyCdNm, acnutSj, itemNm, trdeDe, dlnt, dcnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_060403_04 | /cpcl/satbefore/regist.do | /api/cpcl/satbefore/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_04 | /cpcl/satbefore/exceldown.do | /api/cpcl/satbefore/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_04 | /cpcl/satbefore/view.do | /api/cpcl/satbefore/{beforeTrdeId} | GET | path: beforeTrdeId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_05 | cpclSatBeforeVO | /api/cpcl/satbefore/new | GET | - | { cpclSatBeforeVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_05 | /cpcl/satbefore/list.do | /api/cpcl/satbefore | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_05 | /cpcl/satbefore/delete.do | /api/cpcl/satbefore/{sttusCdId} | DELETE | path: sttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_06 | cpclSatBeforeVO | /api/cpcl/satbefore/{aplcntUserId} | GET | path: aplcntUserId | { cpclSatBeforeVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_06 | /cpcl/satbefore/search.do | /api/cpcl/satbefore | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_060403_06 | /cpcl/satbefore/regist.do | /api/cpcl/satbefore/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_025 | 자기매매 거래구분 코드 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_025 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_060403_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_060403_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_060403_02 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_060403_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_060403_04 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_060403_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_060403_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 6본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPS_060403_01 | CPS_060403_02 | CPS_060403_03 | CPS_060403_04 | CPS_060403_05 | CPS_060403_06 | 비고 |
|---|---|---|---|---|---|---|---|---|
| TB_CPCL_SAT_ACNUT | 자기매매 계좌신고 | R | R | R | R | R | R |  |
| TB_CPCL_SAT_APLCNT | 자기매매 신고 대상자 | R | R | R | R | R | R |  |
| TB_CPCL_SAT_BEFORE_RESULT | 자기매매 사전신고 결과보고 | C, U, D | C, U, D | C, U, D |  |  |  |  |
| TB_CPCL_SAT_BEFORE_TRDE | 자기매매 사전신고 거래 |  |  |  | C, U, D | C, U, D | C, U, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_060403_01 | CpclSatBeforeResultController | CpclSatBeforeResultServiceImpl | CpclSatBeforeResultMapper | cpcl/satbeforeresult/CpclSatBeforeResultMapper.xml |
| CPS_060403_02 | CpclSatBeforeResultController | CpclSatBeforeResultServiceImpl | CpclSatBeforeResultMapper | cpcl/satbeforeresult/CpclSatBeforeResultMapper.xml |
| CPS_060403_03 | CpclSatBeforeResultController | CpclSatBeforeResultServiceImpl | CpclSatBeforeResultMapper | cpcl/satbeforeresult/CpclSatBeforeResultMapper.xml |
| CPS_060403_04 | CpclSatBeforeController | CpclSatBeforeServiceImpl | CpclSatBeforeMapper | cpcl/satbefore/CpclSatBeforeMapper.xml |
| CPS_060403_05 | CpclSatBeforeController | CpclSatBeforeServiceImpl | CpclSatBeforeMapper | cpcl/satbefore/CpclSatBeforeMapper.xml |
| CPS_060403_06 | CpclSatBeforeController | CpclSatBeforeServiceImpl | CpclSatBeforeMapper | cpcl/satbefore/CpclSatBeforeMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcl/satbeforeresult | GET | CpclSatBeforeResultController.list → CpclSatBeforeResultServiceImpl → CpclSatBeforeResultMapper | ?srchTrdeTyCdId&srchTrdeAt&srchTy&srchWrd&pageNo&pageSize&sort | { items: [bfTrdeTyCdNm, acnutNo, bfItemNm, bfTrdeDe, bfDlnt, bfDcnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbeforeresult/excel | GET | CpclSatBeforeResultController.exceldown → CpclSatBeforeResultServiceImpl → CpclSatBeforeResultMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbeforeresult/{beforeTrdeId} | GET | CpclSatBeforeResultController.view → CpclSatBeforeResultServiceImpl → CpclSatBeforeResultMapper | path: beforeTrdeId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbeforeresult/{sttusCdId} | GET | CpclSatBeforeResultController.modify → CpclSatBeforeResultServiceImpl → CpclSatBeforeResultMapper | path: sttusCdId | { cpclSatBeforeResultVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbeforeresult/{aplcntUserId} | GET | CpclSatBeforeResultController.view → CpclSatBeforeResultServiceImpl → CpclSatBeforeResultMapper | path: aplcntUserId | { cpclSatBeforeResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbefore | GET | CpclSatBeforeController.list → CpclSatBeforeServiceImpl → CpclSatBeforeMapper | ?srchBgnde&srchEndde&srchTrdeTyCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [trdeTyCdNm, acnutSj, itemNm, trdeDe, dlnt, dcnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbefore/new | GET | CpclSatBeforeController.regist → CpclSatBeforeServiceImpl → CpclSatBeforeMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbefore/excel | GET | CpclSatBeforeController.exceldown → CpclSatBeforeServiceImpl → CpclSatBeforeMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbefore/{beforeTrdeId} | GET | CpclSatBeforeController.view → CpclSatBeforeServiceImpl → CpclSatBeforeMapper | path: beforeTrdeId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbefore/{sttusCdId} | DELETE | CpclSatBeforeController.delete → CpclSatBeforeServiceImpl → CpclSatBeforeMapper | path: sttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcl/satbefore/{aplcntUserId} | GET | CpclSatBeforeController.view → CpclSatBeforeServiceImpl → CpclSatBeforeMapper | path: aplcntUserId | { cpclSatBeforeVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_060403_03 | 조건부 표시: cpclSatBeforeResultVO.calBtn == true 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L119 |
| BR-002 | CPS_060403_03 | 조건부 표시: cpclSatBeforeResultVO.calBtn == true 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L120 |
| BR-003 | CPS_060403_04 | 조건부 표시: trgetAt == 'Y' 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satbefore/CpclSatBeforeList.jsp:L57 |
| BR-004 | CPS_060403_05 | 데이터 존재 여부에 따른 표시: !empty cpclSatBeforeVO.acnutId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L83 |
| BR-005 | CPS_060403_06 | 조건부 표시: cpclSatBeforeVO.calBtn == true 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satbefore/CpclSatBeforeView.jsp:L63 |
| BR-006 | CPS_060403_06 | 조건부 표시: cpclSatBeforeVO.calBtn == true 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcl/satbefore/CpclSatBeforeView.jsp:L64 |
| BR-007 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclSatBeforeResultServiceImpl.java:L29 |
| BR-008 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpclSatBeforeServiceImpl.java:L30 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 거래여부(trdeAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L88 |
| 거래일자(trdeDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L99 |
| 거래구분코드(trdeTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L107 |
| 종목명(itemNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L109 |
| 거래수량(dlnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L113 |
| 거래단가(dcnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L115 |
| 거래금액(dlamt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L119 |
| 종목명(itemNm) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 거래구분코드(trdeTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 계좌번호(acnutId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 거래금액(dlamt) | 필수, 최대 100 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 거래일자(trdeDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 거래단가(dcnt) | 필수, 최대 100 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 거래수량(dlnt) | 필수, integer | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 거래사유(delngCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclSatBeforeResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbeforeresult/CpclSatBeforeResult.xml |
| 계좌(acnutId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L29 |
| 거래일자(trdeDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L45 |
| 거래구분코드(trdeTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L49 |
| 종목명(itemNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L51 |
| 거래수량(dlnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L55 |
| 거래단가(dcnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L57 |
| 거래금액(dlamt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcl/satbefore/CpclSatBeforeRegist.jsp:L61 |
| 종목명(itemNm) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 거래구분코드(trdeTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 계좌번호(acnutId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 거래금액(dlamt) | 필수, 최대 100 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 거래일자(trdeDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 거래단가(dcnt) | 필수, 최대 100 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 거래수량(dlnt) | 필수, integer | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |
| 거래사유(delngCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpclSatBeforeVO) | Zod 스키마 + 서버 @Valid | validator/cpcl/satbefore/CpclSatBefore.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L224 |
| MSG-002 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp:L120 |
| MSG-003 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 거래구분 (cpw.cl.sat.trdeTy) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 계좌번호 (cpw.cl.sat.acnutNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 계좌명 (cpw.cl.sat.acnutSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 종목명 (cpw.cl.sat.itemNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 거래일자 (cpw.cl.sat.trdeDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 거래수량 (cpw.cl.sat.dlnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 거래단가 (cpw.cl.sat.dcnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 거래금액 (cpw.cl.sat.dlamt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 거래사유 (cpw.cl.sat.delngCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 등록일 (common.rgsDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 거래여부 (cpw.cl.sat.trdeAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 사전신고 거래 결과보고 현황 (cpw.cl.sat.beforeResult.excelFileNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 사전신고 거래 결과보고 목록 (cpw.cl.sat.beforeResult.excelListNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 사전신고 거래 현황 (cpw.cl.sat.beforeTrde.excelFileNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 사전신고 거래 목록 (cpw.cl.sat.beforeTrde.excelListNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사전신고 결과보고 목록 (/cpcl/satbeforeresult/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_060403_01 |
| 사전신고 결과보고 검색 (/cpcl/satbeforeresult/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_060403_02 |
| 사전신고 결과보고 상세조회 (/cpcl/satbeforeresult/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_060403_03 |
| 사전신고 결과보고 수정화면 (/cpcl/satbeforeresult/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_060403_04 |
| 사전신고 결과보고 입력처리 (/cpcl/satbeforeresult/save.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_060403_05 |
| 사전신고 결과보고 삭제처리 (/cpcl/satbeforeresult/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPS_060403_06 |
| 사전신고 결과보고 엑셀다운로드 (/cpcl/satbefore/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_060403_07 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 61곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: beforeTrdeId, aplcntUserId, sttusCdId, acnutId, bfItemNm, bfTrdeTyCdId, bfDlamt, bfTrdeDe, bfDcnt, bfDlnt, bfDelngCn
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
| CPS_060403_01 | /cpcl/satbeforeresult/list.do, /cpcl/satbeforeresult/search.do | /cpcl/satbeforeresult | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060403_02 | /cpcl/satbeforeresult/modify.do, /cpcl/satbeforeresult/save.do | /cpcl/satbeforeresult/new , /cpcl/satbeforeresult/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060403_03 | /cpcl/satbeforeresult/view.do | /cpcl/satbeforeresult/:aplcntUserId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060403_04 | /cpcl/satbefore/list.do, /cpcl/satbefore/search.do | /cpcl/satbefore | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060403_05 | /cpcl/satbefore/regist.do, /cpcl/satbefore/modify.do | /cpcl/satbefore/new , /cpcl/satbefore/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_060403_06 | /cpcl/satbefore/view.do | /cpcl/satbefore/:aplcntUserId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_060403_01, CPS_060403_04 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_060403_01, CPS_060403_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_060403_01, CPS_060403_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_060403_01, CPS_060403_02, CPS_060403_03, CPS_060403_04, CPS_060403_05, CPS_060403_06 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_060403_01, CPS_060403_02, CPS_060403_04, CPS_060403_05 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_060403_02, CPS_060403_03, CPS_060403_05, CPS_060403_06 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_060403_02, CPS_060403_05 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_060403_02, CPS_060403_03, CPS_060403_06 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPS_060403_02, CPS_060403_03, CPS_060403_05, CPS_060403_06 |  |
| 업무 | <CpclSatBeforeResultList /> | cpcl/satbeforeresult/CpclSatBeforeResultList.jsp | CPS_060403_01 | 목록 |
| 업무 | <CpclSatBeforeResultRegist /> | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp | CPS_060403_02 | 등록·수정 |
| 업무 | <CpclSatBeforeResultView /> | cpcl/satbeforeresult/CpclSatBeforeResultView.jsp | CPS_060403_03 | 상세 |
| 업무 | <CpclSatBeforeList /> | cpcl/satbefore/CpclSatBeforeList.jsp | CPS_060403_04 | 목록 |
| 업무 | <CpclSatBeforeRegist /> | cpcl/satbefore/CpclSatBeforeRegist.jsp | CPS_060403_05 | 등록·수정 |
| 업무 | <CpclSatBeforeView /> | cpcl/satbefore/CpclSatBeforeView.jsp | CPS_060403_06 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_060403_01, CPS_060403_04 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_060403_01, CPS_060403_04 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_060403_02, CPS_060403_03, CPS_060403_05, CPS_060403_06 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-004 | CPS_060403_02, CPS_060403_05 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_060403_01, CPS_060403_02, CPS_060403_03, CPS_060403_04, CPS_060403_05, CPS_060403_06 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_060403_01 | REQ-FN-CPS_060403_01-001 — 검색 조건(거래구분, 거래여부, 검색구분, 검색어)으로 사전신고 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_01 | REQ-FN-CPS_060403_01-002 — '표 #1' 목록에 거래구분, 계좌, 종목명, 거래일자, 거래수량, 거래단가, 거래금액, 거래사유, 등록일, 상태, 거래여부 컬럼을 표시해야 한다 (정렬: 거래구분, 계좌, 종목명 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_01 | REQ-FN-CPS_060403_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbeforeresult/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_01 | REQ-FN-CPS_060403_01-004 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satbeforeresult/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_01 | REQ-FN-CPS_060403_01-005 — 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_01 | REQ-SC-CPS_060403_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_01 | REQ-FN-CPS_060403_01-009 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-001 — 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-002 — 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다 (필수: 거래여부, 계좌, 거래일자, 거래구분코드 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbeforeresult/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-004 — [임시저장] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satbeforeresult/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-005 — [결재요청] 기능을 제공해야 한다 — 저장 처리 (/cpcl/satbeforeresult/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-BR-CPS_060403_02-008 — 필수 항목(거래여부, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-SC-CPS_060403_02-009 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-010 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_02 | REQ-FN-CPS_060403_02-011 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-001 — 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-002 — 거래여부, 계좌, 거래일자, 거래구분코드, 종목명, 거래금액, 거래수량, 거래단가, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbeforeresult/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/satbeforeresult/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satbeforeresult/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-SC-CPS_060403_03-008 — 버튼유형(COM_020) 권한에 따라 [목록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_03 | REQ-FN-CPS_060403_03-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-001 — 검색 조건(거래일자, ~, 거래구분, 검색구분, 검색어)으로 사전신고 결과보고 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-002 — '검색 결과 총 n 건' 목록에 거래구분, 계좌, 종목명, 거래일자, 거래수량, 거래단가, 거래금액, 거래사유, 등록일, 상태 컬럼을 표시해야 한다 (정렬: 거래구분, 계좌, 종목 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbefore/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satbefore/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpcl/satbefore/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-SC-CPS_060403_04-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_04 | REQ-FN-CPS_060403_04-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-001 — 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다 (필수: 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbefore/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-003 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcl/satbefore/insert.do, /cpcl/satbefore/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-004 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcl/satbefore/insert.do, /cpcl/satbefore/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satbefore/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-BR-CPS_060403_05-008 — 필수 항목(계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-SC-CPS_060403_05-009 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-010 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_05 | REQ-FN-CPS_060403_05-011 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-001 — 계좌, 거래일자, 거래구분코드, 종목명, 거래수량, 거래단가, 거래금액, 거래사유, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcl/satbefore/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcl/satbefore/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcl/satbefore/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcl/satbefore/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-SC-CPS_060403_06-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_060403_06 | REQ-FN-CPS_060403_06-010 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
