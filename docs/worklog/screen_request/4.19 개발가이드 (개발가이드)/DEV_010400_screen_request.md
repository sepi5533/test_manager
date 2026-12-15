# JSP → React 전환 요구사항 정의서 — DEV_010400 이미지자료실

> 근거: `blueit/docs/screen_analize.pdf` 4.19 개발가이드(개발가이드) No.185 · 메뉴 ID DEV_010400 · 진입 URL `/bbs/list.do`  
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
| 포함 범위 | DEV_010400 메뉴(이미지자료실) 화면 JSP 4본: BbscttList, BbscttRegist, BbscttReply, BbscttView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

_용어 없음_

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| DEV_010400_01 | 이미지자료실 목록 | 이미지자료실 | /WEB-INF/jsp/cosy/bbs/BbscttList.jsp | /bbs/list.do, /bbs/search.do | BbscttController.list(), BbscttController.list() | 목록 | N | 유지 | 상 | 하 |  |
| DEV_010400_02 | 이미지자료실 등록/수정 | 이미지자료실 | /WEB-INF/jsp/cosy/bbs/BbscttRegist.jsp | /bbs/regist.do, /bbs/modify.do | BbscttController.regist(), BbscttController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일 |
| DEV_010400_03 | 이미지자료실 BbscttReply | 이미지자료실 | /WEB-INF/jsp/cosy/bbs/BbscttReply.jsp | /bbs/reply.do | BbscttController.reply() | 기타 | N | 유지 | 상 | 하 | 첨부파일 |
| DEV_010400_04 | 이미지자료실 상세 | 이미지자료실 | /WEB-INF/jsp/cosy/bbs/BbscttView.jsp | /bbs/view.do | BbscttController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |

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
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /file/imageFileList.do | 이미지 첨부 목록 | 14 | <ImageFileList /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [DEV_010400_01] 이미지자료실 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010400_01 / 이미지자료실 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/bbs/BbscttList.jsp (111 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/bbs/list.do); BbscttController.list → /bbs/list.do; BbscttController.list → /bbs/search.do |
| 호출 파라미터 | bbscttId |
| 화면 목적 | 시스템 관리자가 이미지자료실 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 분류, 검색구분, 검색어, 등록자, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cosy/bbs/BbscttList.jsp:L8-L44 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.bbscttId}'); | cosy/bbs/BbscttList.jsp:L51-L98 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/bbs/BbscttList.jsp:L99 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/bbs/BbscttList.jsp:L40-L47 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 분류 | ctgryId | 선택(콤보) | N | - | - | ${bbscttVO.ctgryId} | 공통코드 ${bbscttVO.boardId}(코드) | 검색 조건 · L14 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${bbscttVO.srchTy} | 고정 옵션 | 검색 조건 · L21 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${bbscttVO.srchWrd} | - | 검색 조건 · L27 |
| 4 | 등록자 | updUserNm | 텍스트 | N | - | - | ${bbscttVO.updUserNm} | - | 검색 조건 · L35 |
| 5 | 번호 | bbscttTy | 출력(그리드) | - | - | - | ${list[].bbscttTy} | - | 목록 표 #1 L51 |
| 6 | 분류 | ctgryNm | 출력(그리드) | - | - | - | ${list[].ctgryNm} | - | 목록 표 #1 L51 |
| 7 | 제목 | bbscttDepth | 출력(그리드) | - | - | - | ${list[].bbscttDepth} | - | 목록 표 #1 L51 |
| 8 | 조회수 | bbscttHit | 출력(그리드) | - | - | - | ${list[].bbscttHit} | - | 목록 표 #1 L51 |
| 9 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L51 |
| 10 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L51 |
| 11 | bbscttId | bbscttId | hidden | - | - | - | ${bbscttVO.bbscttId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /bbs/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/bbs/BbscttList.jsp:L40 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /bbs/regist.do / goAction | 페이지 이동(새로고침) | cosy/bbs/BbscttList.jsp:L47 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /bbs/view.do / fn_view | 페이지 이동(새로고침) | cosy/bbs/BbscttList.jsp:L51 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${bbscttVO.ctgryAt == 'Y'}"> | 조건부 표시 — bbscttVO.ctgryAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${bbscttVO.extsnTy == 'P'}"> | 조건부 표시 — bbscttVO.extsnTy == 'P' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L30 |
| JSTL <c:if> | <c:if test="${bbscttVO.ctgryAt == 'Y' && r.bbscttTy != 'N'}"> | 조건부 표시 — bbscttVO.ctgryAt == 'Y' && r.bbscttTy != 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L82 |
| JSTL <c:if> | <c:if test="${bbscttVO.ctgryAt == 'Y' && r.bbscttTy == 'N'}"> | 조건부 표시 — bbscttVO.ctgryAt == 'Y' && r.bbscttTy == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L86 |
| JSTL <c:if> | <c:if test="${r.bbscttDepth > 0}"> | 조건부 표시 — r.bbscttDepth > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L88 |
| JSTL <c:if> | <c:if test="${r.bbscttTy == 'N'}"> | 조건부 표시 — r.bbscttTy == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L89 |
| JSTL <c:choose>/<c:when> | <c:when test="${r.bbscttTy == 'N'}"> | 조건부 표시 — r.bbscttTy == 'N' | 삼항 연산자/switch 렌더링 | L77 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L73 |
| JSTL <c:forEach> | <c:forEach items="${var="cnt" begin="1" end="${r.bbscttDepth}" step="1"}" var="cnt"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L87 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="bbscttVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (bbscttId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="ctgryId" queryKey="selectCategoryList" paramVal="${bbscttVO.boardId}"> | 공통 조회(selectCategoryList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="selectCategoryList" /> + 참조 데이터 API | L14 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L99 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L40 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L99 |

화면 스크립트 함수: `fn_view()` L106

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BbscttRegist (/bbs/regist.do) | 이동 | bbscttId | 페이지 이동(form submit) | React: navigate(route, state) |
| BbscttView (/bbs/view.do) | 이동 | bbscttId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010400_01-001 | FN | 검색 조건(분류, 검색구분, 검색어, 등록자)으로 이미지자료실 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-DEV_010400_01-002 | FN | '검색 결과 총 n 건' 목록에 번호, 분류, 제목, 조회수, 등록일, 등록자 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010400_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/bbs/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010400_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/bbs/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010400_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-DEV_010400_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-DEV_010400_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/bbs/list.do, /bbs/search.do, /bbs/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010400_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [DEV_010400_02] 이미지자료실 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010400_02 / 이미지자료실 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/bbs/BbscttRegist.jsp (175 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | BbscttController.regist → /bbs/regist.do; BbscttController.modify → /bbs/modify.do |
| 호출 파라미터 | bbscttId |
| 화면 목적 | 시스템 관리자가 이미지자료실 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 게시물종류, 공지기간, 공개여부, 분류, 제목, 내용, 파일첨부 | 항목 7개 · 필수 6개 | cosy/bbs/BbscttRegist.jsp:L14-L93 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cosy/bbs/BbscttRegist.jsp:L83 |
| 버튼 영역 | 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/bbs/BbscttRegist.jsp:L97-L100 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 게시물종류 | bbscttTy | 라디오 | Y | - | - | ${bbscttVO.bbscttTy} | - | 입력 · 표 #1 L14 |
| 2 | 공지기간 | noticeTy | 라디오 | Y | - | - | ${bbscttVO.noticeTy} | - | 입력 · 표 #1 L14 |
| 3 | 공지기간 | noticeDe | 날짜 | Y | - | date | ${bbscttVO.noticeDe} | - | 입력 · 표 #1 L14 |
| 4 | 공개여부 | bbscttOthbcAt | 라디오 | Y | - | - | ${bbscttVO.bbscttOthbcAt} | - | 입력 · 표 #1 L14 |
| 5 | 분류 | ctgryId | 선택(콤보) | Y | - | - | ${bbscttVO.ctgryId} | 공통코드 ${bbscttVO.boardId}(코드) | 입력 · 표 #1 L14 |
| 6 | 제목 | bbscttSj | 텍스트 | Y | - | - | ${bbscttVO.bbscttSj} | - | 입력 · 표 #1 L14 |
| 7 | 내용 | bbscttCn | 장문(textarea) | Y | - | - | ${bbscttVO.bbscttCn} | - | 입력 · 표 #1 L14 |
| 8 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L14 |
| 9 | bbscttId | bbscttId | hidden | - | - | - | ${bbscttVO.bbscttId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /bbs/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/bbs/BbscttRegist.jsp:L97 |
| 2 | 저장 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_save() | 화면 내 처리 | cosy/bbs/BbscttRegist.jsp:L98, cosy/bbs/BbscttRegist.jsp:L140 |
| 3 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /bbs/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/bbs/BbscttRegist.jsp:L100 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${bbscttVO.bbscttDepth == 0 && bbscttVO.bbscttReplyCnt == 0}"> | 조건부 표시 — bbscttVO.bbscttDepth == 0 && bbscttVO.bbscttReplyCnt == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L21 |
| JSTL <c:if> | <c:if test="${(bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y') && bbscttVO.extsnTy != 'P'}"> | 조건부 표시 — (bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y') && bbscttVO.extsnTy != 'P' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L23 |
| JSTL <c:if> | <c:if test="${bbscttVO.othbcAt == 'Y' && bbscttVO.bbscttTy != 'N'}"> | 조건부 표시 — bbscttVO.othbcAt == 'Y' && bbscttVO.bbscttTy != 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L49 |
| JSTL <c:if> | <c:if test="${bbscttVO.ctgryAt == 'Y' && bbscttVO.bbscttTy != 'N'}"> | 조건부 표시 — bbscttVO.ctgryAt == 'Y' && bbscttVO.bbscttTy != 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L60 |
| JSTL <c:if> | <c:if test="${bbscttVO.fileAtchAt == 'Y'}"> | 조건부 표시 — bbscttVO.fileAtchAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L79 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L99 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty bbscttVO.bbscttId}"> | 데이터 존재 여부에 따른 표시 — empty bbscttVO.bbscttId | 삼항 연산자/switch 렌더링 | L9 |
| <spring:message> | 다국어 메시지 키 20건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L25 |
| <form:form> | <form:form commandName="bbscttVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (bbscttId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="ctgryId" queryKey="selectCategoryList" paramVal="${bbscttVO.boardId}"> | 공통 조회(selectCategoryList) 결과 콤보 렌더링(서버 조회) | <CodeSelect source="selectCategoryList" /> + 참조 데이터 API | L63 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L83 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="bbscttVO" staticJavascript="false" xhtml="true" cdata="fal | Commons Validator 클라이언트 검증 스크립트 생성(bbscttVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L97 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L83 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L160 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L100 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L41 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L166 |

화면 스크립트 함수: `fn_changeTy()` L108, `fn_save()` L140

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BbscttList (/bbs/list.do) | 이동 | bbscttId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/bbs/delete.do) | 처리 | bbscttId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxNum, pfileMaxSize, pfileExtsnTy | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010400_02-001 | FN | 게시물종류, 공지기간, 공개여부, 분류, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 게시물종류, 공지기간, 공개여부, 분류, 제목, 내용). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010400_02-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/bbs/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010400_02-003 | FN | [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-DEV_010400_02-004 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/bbs/delete.do). | 유지 | 상 | ④-3 |
| REQ-UI-DEV_010400_02-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-DEV_010400_02-006 | DT | 화면에서 사용하는 서버 요청 5건(/bbs/regist.do, /bbs/modify.do, /file/fileUpload.do, /bbs/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-DEV_010400_02-007 | BR | 필수 항목(게시물종류, 공지기간, 공개여부, 분류, 제목, 내용) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-DEV_010400_02-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-DEV_010400_02-009 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [DEV_010400_03] 이미지자료실 BbscttReply

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010400_03 / 이미지자료실 BbscttReply |
| JSP 경로 | /WEB-INF/jsp/cosy/bbs/BbscttReply.jsp (66 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | BbscttController.reply → /bbs/reply.do |
| 호출 파라미터 | bbscttId |
| 화면 목적 | 시스템 관리자가 이미지자료실 업무의 부가 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 제목, 내용, 파일첨부 | 항목 3개 · 필수 2개 | cosy/bbs/BbscttReply.jsp:L9-L48 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cosy/bbs/BbscttReply.jsp:L38 |
| 버튼 영역 | 목록, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/bbs/BbscttReply.jsp:L51-L52 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 제목 | bbscttSj | 텍스트 | Y | - | - | ${bbscttVO.bbscttSj} | - | 입력 · 표 #1 L9 |
| 2 | 내용 | bbscttCn | 장문(textarea) | Y | - | - | ${bbscttVO.bbscttCn} | - | 입력 · 표 #1 L9 |
| 3 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L9 |
| 4 | bbscttId | bbscttId | hidden | - | - | - | ${bbscttVO.bbscttId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /bbs/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/bbs/BbscttReply.jsp:L51 |
| 2 | 저장 | click | 등록 처리 | form submit(POST) | /bbs/insert.do / fn_save | 처리 후 리다이렉트(PRG) | cosy/bbs/BbscttReply.jsp:L52, cosy/bbs/BbscttReply.jsp:L59 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${bbscttVO.fileAtchAt == 'Y'}"> | 조건부 표시 — bbscttVO.fileAtchAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L34 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="bbscttVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (bbscttId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L38 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="bbscttVO" staticJavascript="false" xhtml="true" cdata="fal | Commons Validator 클라이언트 검증 스크립트 생성(bbscttVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L51 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L38 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L60 |

화면 스크립트 함수: `fn_save()` L59

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BbscttList (/bbs/list.do) | 이동 | bbscttId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/bbs/insert.do) | 처리 | bbscttId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxNum, pfileMaxSize, pfileExtsnTy | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010400_03-001 | FN | 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 제목, 내용). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010400_03-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/bbs/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010400_03-003 | FN | [저장] 기능을 제공해야 한다 — 등록 처리 (/bbs/insert.do). | 유지 | 상 | ④-2 |
| REQ-DT-DEV_010400_03-004 | DT | 화면에서 사용하는 서버 요청 4건(/bbs/reply.do, /file/fileUpload.do, /bbs/list.do, /bbs/insert.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-DEV_010400_03-005 | BR | 필수 항목(제목, 내용) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-DEV_010400_03-006 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-DEV_010400_03-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.4 [DEV_010400_04] 이미지자료실 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010400_04 / 이미지자료실 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/bbs/BbscttView.jsp (124 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/imageFileList.do, /file/fileList.do |
| 진입 경로 | BbscttController.view → /bbs/view.do |
| 호출 파라미터 | bbscttReplyCnt |
| 화면 목적 | 시스템 관리자가 이미지자료실 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 게시물종류, 공지기간, 공개여부, 분류, 등록자, 등록일, 제목, 내용, 파일첨부 | 항목 9개 | cosy/bbs/BbscttView.jsp:L9-L91 |
| 포함 영역 | /file/imageFileList.do | 이미지 첨부 목록 | cosy/bbs/BbscttView.jsp:L77 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cosy/bbs/BbscttView.jsp:L82 |
| 버튼 영역 | 목록, 신규등록, 답변등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/bbs/BbscttView.jsp:L95-L111 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 게시물종류 | bbscttTy | 표시(조회) | - | - | - | ${bbscttVO.bbscttTy} | - | 출력 · 표 #1 L9 |
| 2 | 공지기간 | noticeTy | 표시(조회) | - | - | - | ${bbscttVO.noticeTy} | - | 출력 · 표 #1 L9 |
| 3 | 공지기간 | noticeDe | 표시(조회) | - | - | date | ${bbscttVO.noticeDe} | - | 출력 · 표 #1 L9 |
| 4 | 공개여부 | bbscttOthbcAt | 표시(조회) | - | - | - | ${bbscttVO.bbscttOthbcAt} | - | 출력 · 표 #1 L9 |
| 5 | 분류 | ctgryNm | 표시(조회) | - | - | - | ${bbscttVO.ctgryNm} | - | 출력 · 표 #1 L9 |
| 6 | 등록자 | updUserNm | 표시(조회) | - | - | - | ${bbscttVO.updUserNm} | - | 출력 · 표 #1 L9 |
| 7 | 등록일 | updDt | 표시(조회) | - | - | date | ${bbscttVO.updDt} | - | 출력 · 표 #1 L9 |
| 8 | 제목 | bbscttSj | 표시(조회) | - | - | - | ${bbscttVO.bbscttSj} | - | 출력 · 표 #1 L9 |
| 9 | 내용 | bbscttCn | 장문(textarea) | - | - | - | ${bbscttVO.bbscttCn} | - | 출력 · 표 #1 L9 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 11 | bbscttReplyCnt | bbscttReplyCnt | hidden | - | - | - | ${bbscttVO.bbscttReplyCnt} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /bbs/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/bbs/BbscttView.jsp:L95 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /bbs/regist.do / goAction | 페이지 이동(새로고침) | cosy/bbs/BbscttView.jsp:L96 |
| 3 | 답변등록 | click | 처리(reply) | form submit(POST) | /bbs/reply.do / goAction | 페이지 이동(새로고침) | cosy/bbs/BbscttView.jsp:L100 |
| 4 | 답변등록 | click | 처리(reply) | form submit(POST) | /bbs/reply.do / goAction | 페이지 이동(새로고침) | cosy/bbs/BbscttView.jsp:L103 |
| 5 | 수정 | click | 수정 화면 | form submit(POST) | /bbs/modify.do / goAction | 페이지 이동(새로고침) | cosy/bbs/BbscttView.jsp:L108 |
| 6 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /bbs/delete.do / fn_delete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/bbs/BbscttView.jsp:L111, cosy/bbs/BbscttView.jsp:L117 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${bbscttVO.bbscttDepth == 0}"> | 조건부 표시 — bbscttVO.bbscttDepth == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L16 |
| JSTL <c:if> | <c:if test="${bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y' \|\| bbscttVO.updUserId == user.userId}"> | 권한·사용자에 따른 표시 — bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y' \|\| bbscttVO.updUserId == user.userId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L17 |
| JSTL <c:if> | <c:if test="${(bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y' )&& bbscttVO.extsnTy != 'P'}"> | 조건부 표시 — (bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y' )&& bbscttVO.extsnTy != 'P' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L18 |
| JSTL <c:if> | <c:if test="${empty bbscttVO.noticeTy}"> | 데이터 존재 여부에 따른 표시 — empty bbscttVO.noticeTy | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L21 |
| JSTL <c:if> | <c:if test="${!empty bbscttVO.noticeTy}"> | 데이터 존재 여부에 따른 표시 — !empty bbscttVO.noticeTy | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:if> | <c:if test="${bbscttVO.noticeTy == 'E'}"> | 조건부 표시 — bbscttVO.noticeTy == 'E' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L30 |
| JSTL <c:if> | <c:if test="${bbscttVO.othbcAt == 'Y'}"> | 조건부 표시 — bbscttVO.othbcAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${bbscttVO.ctgryAt == 'Y' && bbscttVO.bbscttTy != 'N'}"> | 조건부 표시 — bbscttVO.ctgryAt == 'Y' && bbscttVO.bbscttTy != 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L49 |
| JSTL <c:if> | <c:if test="${bbscttVO.fileAtchAt == 'Y'}"> | 조건부 표시 — bbscttVO.fileAtchAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L71 |
| JSTL <c:if> | <c:if test="${bbscttVO.replyAt eq 'Y' && bbscttVO.bbscttTy ne 'N'}"> | 조건부 표시 — bbscttVO.replyAt eq 'Y' && bbscttVO.bbscttTy ne 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L97 |
| JSTL <c:if> | <c:if test="${user.userId == bbscttVO.updUserId}"> | 권한·사용자에 따른 표시 — user.userId == bbscttVO.updUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L107 |
| JSTL <c:if> | <c:if test="${user.userId == bbscttVO.updUserId \|\| bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y'}"> | 권한·사용자에 따른 표시 — user.userId == bbscttVO.updUserId \|\| bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L110 |
| JSTL <c:choose>/<c:when> | <c:when test="${bbscttVO.bbscttTy == 'N'}"> | 조건부 표시 — bbscttVO.bbscttTy == 'N' | 삼항 연산자/switch 렌더링 | L23 |
| JSTL <c:choose>/<c:when> | <c:when test="${bbscttVO.bbscttTy == 'C'}"> | 조건부 표시 — bbscttVO.bbscttTy == 'C' | 삼항 연산자/switch 렌더링 | L24 |
| JSTL <c:choose>/<c:when> | <c:when test="${bbscttVO.bbscttOthbcAt == 'Y'}"> | 조건부 표시 — bbscttVO.bbscttOthbcAt == 'Y' | 삼항 연산자/switch 렌더링 | L41 |
| JSTL <c:choose>/<c:when> | <c:when test="${bbscttVO.extsnTy == 'I'}"> | 조건부 표시 — bbscttVO.extsnTy == 'I' | 삼항 연산자/switch 렌더링 | L76 |
| JSTL <c:choose>/<c:when> | <c:when test="${bbscttVO.boardTyCdId eq 'COM_007_003' && bbscttVO.bbscttDepth < 1 && (bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y')}"> | 업무 상태(코드)에 따른 표시 분기 — bbscttVO.boardTyCdId eq 'COM_007_003' && bbscttVO.bbscttDepth < 1 && (bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y') | 삼항 연산자/switch 렌더링 | L99 |
| JSTL <c:choose>/<c:when> | <c:when test="${bbscttVO.boardTyCdId ne 'COM_007_003' && (bbscttVO.bbscttOthbcAt == 'Y' \|\| bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y')}"> | 업무 상태(코드)에 따른 표시 분기 — bbscttVO.boardTyCdId ne 'COM_007_003' && (bbscttVO.bbscttOthbcAt == 'Y' \|\| bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y') | 삼항 연산자/switch 렌더링 | L102 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="bbscttVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (bbscttReplyCnt) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/imageFileList.do"> | 서버 측 부분화면 포함(이미지 첨부 목록) | <ImageFileList /> | L77 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L82 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L95 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L122 |

화면 스크립트 함수: `fn_delete()` L117

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| BbscttList (/bbs/list.do) | 이동 | bbscttReplyCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| BbscttRegist (/bbs/regist.do) | 이동 | bbscttReplyCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| BbscttReply (/bbs/reply.do) | 이동 | bbscttReplyCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| BbscttRegist (/bbs/modify.do) | 이동 | bbscttReplyCnt | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/bbs/delete.do) | 처리 | bbscttReplyCnt | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| ImageFileList (/file/imageFileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <ImageFileList /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010400_04-001 | FN | 게시물종류, 공지기간, 공개여부, 분류, 등록자, 등록일, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010400_04-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/bbs/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010400_04-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/bbs/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010400_04-004 | FN | [답변등록] 기능을 제공해야 한다 — 처리(reply) (/bbs/reply.do). | 유지 | 상 | ④-3 |
| REQ-FN-DEV_010400_04-005 | FN | [답변등록] 기능을 제공해야 한다 — 처리(reply) (/bbs/reply.do). | 유지 | 상 | ④-4 |
| REQ-FN-DEV_010400_04-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/bbs/modify.do). | 유지 | 상 | ④-5 |
| REQ-FN-DEV_010400_04-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/bbs/delete.do). | 유지 | 상 | ④-6 |
| REQ-UI-DEV_010400_04-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-DEV_010400_04-009 | DT | 화면에서 사용하는 서버 요청 8건(/bbs/view.do, /file/imageFileList.do, /file/fileList.do, /bbs/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010400_04-010 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 답변등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-DEV_010400_04-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | DEV_010400_01 | /bbs/list.do | POST | 화면 진입(GET/POST) | ctgryId, srchTy, srchWrd, updUserNm | ModelAndView → BbscttList | BbscttController.list (GenericController) | 목록 조회 |
| 2 | DEV_010400_01 | /bbs/search.do | POST | 화면 진입(GET/POST) | ctgryId, srchTy, srchWrd, updUserNm | ModelAndView → BbscttList | BbscttController.list (GenericController) | 목록 조회 |
| 3 | DEV_010400_01 | /bbs/regist.do | POST | form submit(POST) | ctgryId, srchTy, srchWrd, updUserNm | ModelAndView → BbscttRegist | BbscttController.regist (GenericController) | 등록 화면 |
| 4 | DEV_010400_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | DEV_010400_01 | /bbs/view.do | POST | form submit(POST) | ctgryId, srchTy, srchWrd, updUserNm | ModelAndView → BbscttView | BbscttController.view (GenericController) | 상세 조회 |
| 6 | DEV_010400_02 | /bbs/regist.do | POST | 화면 진입(GET/POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryId, bbscttSj, bbscttCn, unityId 외 3 | ModelAndView → BbscttRegist | BbscttController.regist (GenericController) | 등록 화면 |
| 7 | DEV_010400_02 | /bbs/modify.do | POST | 화면 진입(GET/POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryId, bbscttSj, bbscttCn, unityId 외 3 | ModelAndView → BbscttRegist | BbscttController.modify | 수정 화면 |
| 8 | DEV_010400_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 9 | DEV_010400_02 | /bbs/list.do | POST | form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryId, bbscttSj, bbscttCn, unityId 외 3 | ModelAndView → BbscttList | BbscttController.list (GenericController) | 목록 조회 |
| 10 | DEV_010400_02 | /bbs/delete.do | POST | confirm 후 form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryId, bbscttSj, bbscttCn, unityId 외 3 | 리다이렉트(PRG) | BbscttController.delete | 삭제 처리 |
| 11 | DEV_010400_03 | /bbs/reply.do | POST | 화면 진입(GET/POST) | bbscttSj, bbscttCn, unityId, fileCnt, fileSize, extsnTy | ModelAndView → BbscttReply | BbscttController.reply | 처리(reply) |
| 12 | DEV_010400_03 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 13 | DEV_010400_03 | /bbs/list.do | POST | form submit(POST) | bbscttSj, bbscttCn, unityId, fileCnt, fileSize, extsnTy | ModelAndView → BbscttList | BbscttController.list (GenericController) | 목록 조회 |
| 14 | DEV_010400_03 | /bbs/insert.do | POST | form submit(POST) | bbscttSj, bbscttCn, unityId, fileCnt, fileSize, extsnTy | 리다이렉트(PRG) | BbscttController.insert (GenericController) | 등록 처리 |
| 15 | DEV_010400_04 | /bbs/view.do | POST | 화면 진입(GET/POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryNm, updUserNm, updDt, bbscttSj 외 3 | ModelAndView → BbscttView | BbscttController.view (GenericController) | 상세 조회 |
| 16 | DEV_010400_04 | /file/imageFileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.imageFileList | 파일 ajax 목록 |
| 17 | DEV_010400_04 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 18 | DEV_010400_04 | /bbs/list.do | POST | form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryNm, updUserNm, updDt, bbscttSj 외 3 | ModelAndView → BbscttList | BbscttController.list (GenericController) | 목록 조회 |
| 19 | DEV_010400_04 | /bbs/regist.do | POST | form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryNm, updUserNm, updDt, bbscttSj 외 3 | ModelAndView → BbscttRegist | BbscttController.regist (GenericController) | 등록 화면 |
| 20 | DEV_010400_04 | /bbs/reply.do | POST | form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryNm, updUserNm, updDt, bbscttSj 외 3 | ModelAndView → BbscttReply | BbscttController.reply | 처리(reply) |
| 21 | DEV_010400_04 | /bbs/modify.do | POST | form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryNm, updUserNm, updDt, bbscttSj 외 3 | ModelAndView → BbscttRegist | BbscttController.modify | 수정 화면 |
| 22 | DEV_010400_04 | /bbs/delete.do | POST | confirm 후 form submit(POST) | bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, ctgryNm, updUserNm, updDt, bbscttSj 외 3 | 리다이렉트(PRG) | BbscttController.delete | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| DEV_010400_01 | list | /api/bbs | GET | ?ctgryId&srchTy&srchWrd&updUserNm&pageNo&pageSize&sort | { items: [bbscttTy, ctgryNm, bbscttDepth, bbscttHit, updDt, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| DEV_010400_01 | /bbs/regist.do | /api/bbs/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_01 | /bbs/view.do | /api/bbs/{bbscttId} | GET | path: bbscttId | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_02 | bbscttVO | /api/bbs/new | GET | - | { bbscttVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_02 | /bbs/list.do | /api/bbs | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_02 | /bbs/delete.do | /api/bbs/{bbscttId} | DELETE | path: bbscttId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_03 | bbscttVO | /api/bbs/reply | GET | - | { bbscttVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_03 | /bbs/list.do | /api/bbs | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_04 | bbscttVO | /api/bbs/{bbscttReplyCnt} | GET | path: bbscttReplyCnt | { bbscttVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_04 | /bbs/list.do | /api/bbs | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_04 | /bbs/regist.do | /api/bbs/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010400_04 | /bbs/reply.do | /api/bbs/reply | POST | body: BbscttVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| selectCategoryList / ${bbscttVO.boardId} | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=selectCategoryList) | /api/ref/selectCategoryList | React Query, 화면 진입 시 조회 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| DEV_010400_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| DEV_010400_03 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| DEV_010400_04 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | DEV_010400_01 | DEV_010400_02 | DEV_010400_03 | DEV_010400_04 | 비고 |
|---|---|---|---|---|---|---|
| TB_COSY_BBS_BBSCTT | - | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_BBS_BBSCTT_IQRRSN | - | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_BBS_BOARD | - | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_BBS_CHRG | - | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_COSY_BBS_CTGRY | - | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_CODE | 공통 코드 | R | R | R | R |  |
| TB_COSY_MENU | 메뉴 | R | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| DEV_010400_01 | BbscttController | BbscttServiceImpl | BbscttMapper | cosy/bbs/BbscttMapper.xml |
| DEV_010400_01 | BbscttController | BbscttServiceImpl | IqrrsnMapper | cosy/bbs/IqrrsnMapper.xml |
| DEV_010400_02 | BbscttController | BbscttServiceImpl | BbscttMapper | cosy/bbs/BbscttMapper.xml |
| DEV_010400_02 | BbscttController | BbscttServiceImpl | IqrrsnMapper | cosy/bbs/IqrrsnMapper.xml |
| DEV_010400_03 | BbscttController | BbscttServiceImpl | BbscttMapper | cosy/bbs/BbscttMapper.xml |
| DEV_010400_03 | BbscttController | BbscttServiceImpl | IqrrsnMapper | cosy/bbs/IqrrsnMapper.xml |
| DEV_010400_04 | BbscttController | BbscttServiceImpl | BbscttMapper | cosy/bbs/BbscttMapper.xml |
| DEV_010400_04 | BbscttController | BbscttServiceImpl | IqrrsnMapper | cosy/bbs/IqrrsnMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/bbs | GET | BbscttController.list → BbscttServiceImpl → BbscttMapper | ?ctgryId&srchTy&srchWrd&updUserNm&pageNo&pageSize&sort | { items: [bbscttTy, ctgryNm, bbscttDepth, bbscttHit, updDt, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/bbs/new | GET | BbscttController.regist → BbscttServiceImpl → BbscttMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/bbs/{bbscttId} | GET | BbscttController.view → BbscttServiceImpl → BbscttMapper | path: bbscttId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/bbs/{bbscttId} | DELETE | BbscttController.delete → BbscttServiceImpl → BbscttMapper | path: bbscttId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/bbs/reply | GET | BbscttController.reply → BbscttServiceImpl → BbscttMapper | - | { bbscttVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/bbs/{bbscttReplyCnt} | GET | BbscttController.view → BbscttServiceImpl → BbscttMapper | path: bbscttReplyCnt | { bbscttVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/bbs/reply | POST | BbscttController.reply → BbscttServiceImpl → BbscttMapper | body: BbscttVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | DEV_010400_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L100 |
| BR-002 | DEV_010400_04 | 조건부 표시: bbscttVO.replyAt eq 'Y' && bbscttVO.bbscttTy ne 'N' 일 때 [답변등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/bbs/BbscttView.jsp:L100 |
| BR-003 | DEV_010400_04 | 조건부 표시: bbscttVO.replyAt eq 'Y' && bbscttVO.bbscttTy ne 'N' 일 때 [답변등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/bbs/BbscttView.jsp:L103 |
| BR-004 | DEV_010400_04 | 권한·사용자에 따른 표시: user.userId == bbscttVO.updUserId 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/bbs/BbscttView.jsp:L108 |
| BR-005 | DEV_010400_04 | 권한·사용자에 따른 표시: user.userId == bbscttVO.updUserId \|\| bbscttVO.menuMngrAt == 'Y' \|\| bbscttVO.boardChrgAt == 'Y' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/bbs/BbscttView.jsp:L111 |
| BR-006 | 전 화면 | chrgNtcnSend() — 담당자 알림 전송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | BbscttServiceImpl.java:L77 |
| BR-007 | 전 화면 | listChrg() — 게시판 담당자 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | BoardServiceImpl.java:L102 |
| BR-008 | 전 화면 | trsmTargetArr() — 게시판 담당자 알림 대상 사번 | 서버(ServiceImpl) | 백엔드 서비스 유지 | BoardServiceImpl.java:L107 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 게시물종류(bbscttTy) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L25 |
| 공지기간(noticeTy) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L34 |
| 공지기간(noticeDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L34 |
| 공개여부(bbscttOthbcAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L51 |
| 분류(ctgryId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L62 |
| 제목(bbscttSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L68 |
| 내용(bbscttCn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttRegist.jsp:L74 |
| 제목(bbscttSj) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBbscttVO) | Zod 스키마 + 서버 @Valid | validator/cosy/bbs/Bbsctt.xml |
| 내용(bbscttCn) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateBbscttVO) | Zod 스키마 + 서버 @Valid | validator/cosy/bbs/Bbsctt.xml |
| 제목(bbscttSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttReply.jsp:L16 |
| 내용(bbscttCn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/bbs/BbscttReply.jsp:L23 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cosy/bbs/BbscttRegist.jsp:L146 |
| MSG-002 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cosy/bbs/BbscttRegist.jsp:L100 |
| MSG-003 | 서버 | 권한이 없습니다. (common.msg.noAuth) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

_메뉴 자원(TB_COSY_MENU_RSC) 미등록 — 확인 필요_

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 13곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: bbscttId, bbscttReplyCnt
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
| DEV_010400_01 | /bbs/list.do, /bbs/search.do | /bbs | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010400_02 | /bbs/regist.do, /bbs/modify.do | /bbs/new , /bbs/:bbscttId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010400_03 | /bbs/reply.do | /bbs | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010400_04 | /bbs/view.do | /bbs/:bbscttReplyCnt | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | DEV_010400_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | DEV_010400_01 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | DEV_010400_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | DEV_010400_01, DEV_010400_02, DEV_010400_03, DEV_010400_04 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | DEV_010400_01, DEV_010400_02 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | DEV_010400_02, DEV_010400_04 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | DEV_010400_02, DEV_010400_03 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | DEV_010400_04 |  |
| 업무 | <BbscttList /> | cosy/bbs/BbscttList.jsp | DEV_010400_01 | 목록 |
| 업무 | <BbscttRegist /> | cosy/bbs/BbscttRegist.jsp | DEV_010400_02 | 등록·수정 |
| 업무 | <BbscttReply /> | cosy/bbs/BbscttReply.jsp | DEV_010400_03 | 기타 |
| 업무 | <BbscttView /> | cosy/bbs/BbscttView.jsp | DEV_010400_04 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | DEV_010400_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | DEV_010400_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | DEV_010400_02, DEV_010400_04 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-004 | DEV_010400_02, DEV_010400_03 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | DEV_010400_01, DEV_010400_02, DEV_010400_03, DEV_010400_04 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| DEV_010400_01 | REQ-FN-DEV_010400_01-001 — 검색 조건(분류, 검색구분, 검색어, 등록자)으로 이미지자료실 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_01 | REQ-FN-DEV_010400_01-002 — '검색 결과 총 n 건' 목록에 번호, 분류, 제목, 조회수, 등록일, 등록자 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_01 | REQ-FN-DEV_010400_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/bbs/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_01 | REQ-FN-DEV_010400_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/bbs/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_01 | REQ-FN-DEV_010400_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_01 | REQ-SC-DEV_010400_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-FN-DEV_010400_02-001 — 게시물종류, 공지기간, 공개여부, 분류, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 게시물종류, 공지기간, 공개여부, 분류, 제목, 내용). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-FN-DEV_010400_02-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/bbs/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-FN-DEV_010400_02-003 — [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-FN-DEV_010400_02-004 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/bbs/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-BR-DEV_010400_02-007 — 필수 항목(게시물종류, 공지기간, 공개여부, 분류, 제목, 내용) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-SC-DEV_010400_02-008 — 버튼유형(COM_020) 권한에 따라 [목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_02 | REQ-FN-DEV_010400_02-009 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_03 | REQ-FN-DEV_010400_03-001 — 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 제목, 내용). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_03 | REQ-FN-DEV_010400_03-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/bbs/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_03 | REQ-FN-DEV_010400_03-003 — [저장] 기능을 제공해야 한다 — 등록 처리 (/bbs/insert.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_03 | REQ-BR-DEV_010400_03-005 — 필수 항목(제목, 내용) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_03 | REQ-SC-DEV_010400_03-006 — 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_03 | REQ-FN-DEV_010400_03-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-001 — 게시물종류, 공지기간, 공개여부, 분류, 등록자, 등록일, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/bbs/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/bbs/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-004 — [답변등록] 기능을 제공해야 한다 — 처리(reply) (/bbs/reply.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-005 — [답변등록] 기능을 제공해야 한다 — 처리(reply) (/bbs/reply.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/bbs/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/bbs/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-SC-DEV_010400_04-010 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 답변등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010400_04 | REQ-FN-DEV_010400_04-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
