# JSP → React 전환 요구사항 정의서 — COM_020101 코드관리

> 근거: `blueit/docs/screen_analize.pdf` 4.2 시스템 운영(시스템관리) No.4 · 메뉴 ID COM_020101 · 진입 URL `/cosy/codegroup/listAll.do`  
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
| 포함 범위 | COM_020101 메뉴(시스템 운영 > 공통코드 > 코드관리) 화면 JSP 1본: CodeList |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 코드그룹 종류 | 공통코드 COM_006 — 공통, 준법 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_020101_01 | 코드관리 목록 | 시스템 운영 > 공통코드 > 코드관리 | /WEB-INF/jsp/cosy/code/CodeList.jsp | /cosy/codegroup/listAll.do | CodeGroupController.listAll() | 목록 | N | 유지 | 상 | 상 |  |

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

## 3. 화면 상세 분석

### 3.1 [COM_020101_01] 코드관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020101_01 / 코드관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/code/CodeList.jsp (610 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | 메뉴 클릭 (/cosy/codegroup/listAll.do); CodeGroupController.listAll → /cosy/codegroup/listAll.do |
| 호출 파라미터 | msgTy, groupId, codeId, codeIdArr, editTyArr |
| 화면 목적 | 시스템 관리자가 코드관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cosy/code/CodeList.jsp:L13-L42 |
| 목록 영역 — 표 #3 | 그리드(7개 컬럼) | - | cosy/code/CodeList.jsp:L130-L153 |
| 입력/표시 영역 — 표 #1 | 종류, 그룹코드, 그룹명, 그룹설명 | 항목 4개 · 필수 3개 | cosy/code/CodeList.jsp:L43-L81 |
| 입력/표시 영역 — 표 #2 | 코드, 코드명, 정렬번호, 사용여부, 파람1, 파람2 | 항목 6개 | cosy/code/CodeList.jsp:L83-L120 |
| 버튼 영역 | 검색, 추가, 저장, 삭제, 중복체크, 자동생성 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/code/CodeList.jsp:L25-L126 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색 | findGroupKndCdId | 선택(콤보) | N | - | - | ${codeVO.findGroupKndCdId} | 공통코드 COM_006(코드그룹 종류) | 검색 조건 · L18 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${codeVO.srchWrd} | - | 검색 조건 · L22 |
| 3 | 코드 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 4 | 코드명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 5 | 정렬번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 6 | 사용여부 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 7 | 파람1 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 8 | 파람2 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 9 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L130 |
| 10 | 종류 | groupKndCdId | 선택(콤보) | Y | - | - | ${codeVO.groupKndCdId} | 공통코드 COM_006(코드그룹 종류) | 입력 · 표 #1 L43 |
| 11 | 그룹코드 | groupCd | 텍스트 | Y | - | - | ${codeVO.groupCd} | - | 입력 · 표 #1 L43 |
| 12 | 그룹명 | groupNm | 텍스트 | Y | - | - | ${codeVO.groupNm} | - | 입력 · 표 #1 L43 |
| 13 | 그룹설명 | groupDc | 장문(textarea) | N | - | - | ${codeVO.groupDc} | - | 입력 · 표 #1 L43 |
| 14 | 코드 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L83 |
| 15 | 코드명 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L83 |
| 16 | 정렬번호 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L83 |
| 17 | 사용여부 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L83 |
| 18 | 파람1 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L83 |
| 19 | 파람2 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #2 L83 |
| 20 | msgTy | msgTy | hidden | - | - | - | ${codeVO.msgTy} | - | 화면 간 전달 값 · L7 |
| 21 | groupId | groupId | hidden | - | - | - | ${codeVO.groupId} | - | 화면 간 전달 값 · L8 |
| 22 | codeId | codeId | hidden | - | - | - | ${codeVO.codeId} | - | 화면 간 전달 값 · L9 |
| 23 | codeIdArr | codeIdArr | hidden | - | - | - | ${codeVO.codeIdArr} | - | 화면 간 전달 값 · L162 |
| 24 | editTyArr | editTyArr | hidden | - | - | - | ${codeVO.editTyArr} | - | 화면 간 전달 값 · L163 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cosy/codegroup/ajaxListAll.do, /cosy/code/ajaxListAll.do / fn_search | 응답(JSON) 처리 후 화면 갱신 | cosy/code/CodeList.jsp:L25, cosy/code/CodeList.jsp:L389 |
| 2 | 추가 | click | 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cosy/code/ajaxListAll.do / fn_selected | 응답(JSON) 처리 후 화면 갱신 | cosy/code/CodeList.jsp:L26, cosy/code/CodeList.jsp:L295 |
| 3 | 저장 | click | 비동기 등록, 비동기 수정, 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cosy/codegroup/ajaxInsert.do, /cosy/codegroup/ajaxUpdate.do, /cosy/code/ajaxListAll.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cosy/code/CodeList.jsp:L38, cosy/code/CodeList.jsp:L512 |
| 4 | 삭제 | click | 비동기 삭제, 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cosy/codegroup/ajaxDelete.do, /cosy/codegroup/ajaxListAll.do, /cosy/code/ajaxListAll.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cosy/code/CodeList.jsp:L39, cosy/code/CodeList.jsp:L582 |
| 5 | 중복체크 | click | 중복 확인 | 스크립트 처리(URL 참조) | /cosy/codegroup/ajaxDuplChk.do / fn_duplchk | 화면 내 처리 | cosy/code/CodeList.jsp:L61, cosy/code/CodeList.jsp:L508 |
| 6 | 자동생성 | click | 코드관리 코드자동생성 | Ajax form submit(동기, JSON) | /cosy/codegroup/ajaxGetId.do / fn_getId | 응답(JSON) 처리 후 화면 갱신 | cosy/code/CodeList.jsp:L62, cosy/code/CodeList.jsp:L501 |
| 7 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addRow() | 화면 내 처리 | cosy/code/CodeList.jsp:L126, cosy/code/CodeList.jsp:L478 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L199 |
| <spring:message> | 다국어 메시지 키 35건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="codeVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (msgTy, groupId, codeId, codeIdArr, editTyArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="findGroupKndCdId" queryKey="selectCodeList" paramVal="COM_006"> | 공통코드 COM_006(코드그룹 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_006" /> + /api/codes/COM_006 | L18 |
| 커스텀 태그 <ct:comm> | <ct:comm id="groupKndCdId" queryKey="selectCodeList" paramVal="COM_006"> | 공통코드 COM_006(코드그룹 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_006" /> + /api/codes/COM_006 | L52 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="codeVO" staticJavascript="false" xhtml="true" cdata="false | Commons Validator 클라이언트 검증 스크립트 생성(codeVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L360 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L518 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L495 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L596 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L245 |

화면 스크립트 함수: `fn_drawTree()` L197, `fn_treeAppend()` L224, `fn_treeEnd()` L264, `fn_openTree()` L284, `fn_selected()` L295, `fn_search()` L389, `getObject()` L416, `fn_add()` L434, `fn_addCode()` L453, `fn_addRow()` L478, `fn_hideRow()` L493, `fn_getId()` L501, `fn_duplchk()` L508, `fn_save()` L512, `fn_delete()` L582

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cosy/codegroup/ajaxListAll.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 목록 조회 (/cosy/code/ajaxListAll.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 등록 (/cosy/codegroup/ajaxInsert.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 수정 (/cosy/codegroup/ajaxUpdate.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 삭제 (/cosy/codegroup/ajaxDelete.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 중복 확인 (/cosy/codegroup/ajaxDuplChk.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 코드관리 코드자동생성 (/cosy/codegroup/ajaxGetId.do) | 호출 | msgTy, groupId, codeId, codeIdArr, editTyArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020101_01-001 | FN | 검색 조건(검색, 검색어)으로 코드관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_020101_01-002 | FN | '표 #3' 목록에 코드, 코드명, 정렬번호, 사용여부, 파람1, 파람2, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-COM_020101_01-003 | FN | 종류, 그룹코드, 그룹명, 그룹설명 항목을 입력·수정해야 한다 (필수: 종류, 그룹코드, 그룹명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020101_01-004 | FN | 코드, 코드명, 정렬번호, 사용여부, 파람1, 파람2 항목을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_020101_01-005 | FN | [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cosy/codegroup/ajaxListAll.do, /cosy/code/ajaxListAll.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020101_01-006 | FN | [추가] 기능을 제공해야 한다 — 비동기 목록 조회 (/cosy/code/ajaxListAll.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020101_01-007 | FN | [저장] 기능을 제공해야 한다 — 비동기 등록, 비동기 수정, 비동기 목록 조회 (/cosy/codegroup/ajaxInsert.do, /cosy/codegroup/ajaxUpdate.do, /cosy/code/ajaxListAll.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_020101_01-008 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제, 비동기 목록 조회 (/cosy/codegroup/ajaxDelete.do, /cosy/codegroup/ajaxListAll.do, /cosy/code/ajaxListAll.do). | 유지 | 상 | ④-4 |
| REQ-FN-COM_020101_01-009 | FN | [중복체크] 기능을 제공해야 한다 — 중복 확인 (/cosy/codegroup/ajaxDuplChk.do). | 유지 | 상 | ④-5 |
| REQ-FN-COM_020101_01-010 | FN | [자동생성] 기능을 제공해야 한다 — 코드관리 코드자동생성 (/cosy/codegroup/ajaxGetId.do). | 유지 | 상 | ④-6 |
| REQ-FN-COM_020101_01-011 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-7 |
| REQ-UI-COM_020101_01-012 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-COM_020101_01-013 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_020101_01-014 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_020101_01-015 | DT | 화면에서 사용하는 서버 요청 8건(/cosy/codegroup/listAll.do, /cosy/code/ajaxListAll.do, /cosy/codegroup/ajaxListAll.do, /cosy/codegroup/ajaxGetId.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_020101_01-016 | BR | 필수 항목(종류, 그룹코드, 그룹명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_020101_01-017 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 추가, 저장, 삭제, 중복체크, 자동생성] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_020101_01 | /cosy/codegroup/listAll.do | POST | 화면 진입(GET/POST) | findGroupKndCdId, srchWrd | ModelAndView → CodeList | CodeGroupController.listAll (GenericController) | 목록 조회 |
| 2 | COM_020101_01 | /cosy/code/ajaxListAll.do | POST | Ajax form submit(동기, JSON) | findGroupKndCdId, srchWrd | JSON {resultCd, message, ...} | CodeController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 3 | COM_020101_01 | /cosy/codegroup/ajaxListAll.do | POST | Ajax form submit(동기, JSON) | findGroupKndCdId, srchWrd | JSON {resultCd, message, ...} | CodeGroupController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 4 | COM_020101_01 | /cosy/codegroup/ajaxGetId.do | POST | Ajax form submit(동기, JSON) | findGroupKndCdId, srchWrd | JSON {resultCd, message, ...} | CodeGroupController.ajaxGetId | 코드관리 코드자동생성 |
| 5 | COM_020101_01 | /cosy/codegroup/ajaxDuplChk.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CodeGroupController.ajaxDuplChk (GenericController) | 중복 확인 |
| 6 | COM_020101_01 | /cosy/codegroup/ajaxInsert.do | POST | Ajax form submit(동기, JSON) | findGroupKndCdId, srchWrd | JSON {resultCd, message, ...} | CodeGroupController.ajaxInsert (GenericController) | 비동기 등록 |
| 7 | COM_020101_01 | /cosy/codegroup/ajaxUpdate.do | POST | Ajax form submit(동기, JSON) | findGroupKndCdId, srchWrd | JSON {resultCd, message, ...} | CodeGroupController.ajaxUpdate | 비동기 수정 |
| 8 | COM_020101_01 | /cosy/codegroup/ajaxDelete.do | POST | Ajax form submit(동기, JSON) | findGroupKndCdId, srchWrd | JSON {resultCd, message, ...} | CodeGroupController.ajaxDelete | 비동기 삭제 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_020101_01 | list | /api/cosy/codegroup | GET | ?findGroupKndCdId&srchWrd&sort | { items: [], total } | - | 백엔드팀(미정) | 미개발 |
| COM_020101_01 | /cosy/code/ajaxListAll.do | /api/cosy/code | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020101_01 | /cosy/codegroup/ajaxGetId.do | /api/cosy/codegroup/getId | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020101_01 | /cosy/codegroup/ajaxDuplChk.do | /api/cosy/codegroup/duplChk | POST | body: CodeVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_020101_01 | /cosy/codegroup/ajaxUpdate.do | /api/cosy/codegroup/{groupId} | PUT | body: CodeVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_006 | 코드그룹 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_006 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

_해당 없음_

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

해당 없음 — 대상 JSP 1본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | COM_020101_01 | 비고 |
|---|---|---|---|
| TB_COCM_EXCEL_TEMP | 엑셀 업로드 TEMP | C, D |  |
| TB_COSY_AUTH | 권한 | R |  |
| TB_COSY_BBS_CTGRY | - | R |  |
| TB_COSY_CODE | 공통 코드 | C, R, U |  |
| TB_COSY_CODE_GROUP | 공통 코드 그룹 | C, R, U, D |  |
| TB_COSY_PSN_CLSF | 직급 | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R |  |
| TB_COSY_PSN_OFCPS | 직위 | R |  |
| TB_COSY_PSN_RSP | 직책 | R |  |
| TB_COSY_PSN_USER | 사용자 | R |  |
| TB_COSY_SANCTN | 결재 정보 | R |  |
| TB_COSY_SANCTN_KND | 결재 종류 | R |  |
| TB_COSY_TRSM_KND | 전송 종류 | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_020101_01 | CodeGroupController | CodeGroupServiceImpl | CodeGroupMapper | cosy/code/CodeGroupMapper.xml |
| COM_020101_01 | CodeGroupController | CodeGroupServiceImpl | CodeMapper | cosy/code/CodeMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/codegroup | GET | CodeGroupController.listAll → CodeGroupServiceImpl → CodeGroupMapper | ?findGroupKndCdId&srchWrd&sort | { items: [], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/code | GET | CodeController.ajaxListAll → CodeServiceImpl → CodeMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/codegroup/getId | GET | CodeGroupController.ajaxGetId → CodeGroupServiceImpl → CodeGroupMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/codegroup/duplChk | POST | CodeGroupController.ajaxDuplChk → CodeGroupServiceImpl → CodeGroupMapper | body: CodeVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/codegroup/{groupId} | PUT | CodeGroupController.ajaxUpdate → CodeGroupServiceImpl → CodeGroupMapper | body: CodeVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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

_해당 없음_

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 종류(groupKndCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/code/CodeList.jsp:L50 |
| 그룹코드(groupCd) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/code/CodeList.jsp:L56 |
| 그룹명(groupNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/code/CodeList.jsp:L69 |
| 종류(groupKndCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCodeVO) | Zod 스키마 + 서버 @Valid | validator/cosy/code/Code.xml |
| 그룹코드(groupCd) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCodeVO) | Zod 스키마 + 서버 @Valid | validator/cosy/code/Code.xml |
| 그룹명(groupNm) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCodeVO) | Zod 스키마 + 서버 @Valid | validator/cosy/code/Code.xml |
| $("#a_"+$(obj).parents("tr:first").find("#codeIdArr").val()).prev().is("a") | 스크립트 검증 | 하위코드를 먼저 삭제해 주세요. | JS | Zod refine / 서버 검증 | cosy/code/CodeList.jsp:L494 |
| $codeCd.val() == "" | 스크립트 검증 | 코드를 입력해주세요. | JS | Zod refine / 서버 검증 | cosy/code/CodeList.jsp:L532 |
| $codeNm.val() == "" | 스크립트 검증 | 코드명을 입력해주세요. | JS | Zod refine / 서버 검증 | cosy/code/CodeList.jsp:L549 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 하위코드를 먼저 삭제해 주세요. | alert() → Toast | cosy/code/CodeList.jsp:L495 |
| MSG-002 | 알림 | 코드를 입력해주세요. | alert() → Toast | cosy/code/CodeList.jsp:L533 |
| MSG-003 | 알림 | 중복된 코드가 있습니다. | alert() → Toast | cosy/code/CodeList.jsp:L542 |
| MSG-004 | 알림 | 코드명을 입력해주세요. | alert() → Toast | cosy/code/CodeList.jsp:L550 |
| MSG-005 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cosy/code/CodeList.jsp:L588 |
| MSG-006 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 코드정보를 먼저 삭제해 주세요. (code.msg.before.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 코드관리 목록 (/cosy/codegroup/listAll.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020101_01 |
| 코드관리 검색 (/cosy/codegroup/ajaxListAll.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020101_02 |
| 코드관리 등록 (/cosy/codegroup/ajaxInsert.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020101_03 |
| 코드관리 수정 (/cosy/codegroup/ajaxUpdate.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020101_04 |
| 코드관리 삭제 (/cosy/codegroup/ajaxDelete.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020101_05 |
| 코드관리 코드 목록 (/cosy/code/ajaxListAll.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020101_06 |
| 코드관리 중복체크 (/cosy/codegroup/ajaxDuplChk.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020101_07 |
| 코드관리 코드자동생성 (/cosy/codegroup/ajaxGetId.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020101_08 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 5곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: msgTy, groupId, codeId, codeIdArr, editTyArr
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
| COM_020101_01 | /cosy/codegroup/listAll.do | /cosy/codegroup | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_020101_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_020101_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_020101_01 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_020101_01 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_020101_01 |  |
| 업무 | <CodeList /> | cosy/code/CodeList.jsp | COM_020101_01 | 목록 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_020101_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_020101_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_020101_01 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | COM_020101_01 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-005 | COM_020101_01 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_020101_01 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_020101_01 | REQ-FN-COM_020101_01-001 — 검색 조건(검색, 검색어)으로 코드관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-002 — '표 #3' 목록에 코드, 코드명, 정렬번호, 사용여부, 파람1, 파람2, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-003 — 종류, 그룹코드, 그룹명, 그룹설명 항목을 입력·수정해야 한다 (필수: 종류, 그룹코드, 그룹명). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-004 — 코드, 코드명, 정렬번호, 사용여부, 파람1, 파람2 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-005 — [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/cosy/codegroup/ajaxListAll.do, /cosy/code/ajaxListAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-006 — [추가] 기능을 제공해야 한다 — 비동기 목록 조회 (/cosy/code/ajaxListAll.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-007 — [저장] 기능을 제공해야 한다 — 비동기 등록, 비동기 수정, 비동기 목록 조회 (/cosy/codegroup/ajaxInsert.do, /cosy/codegroup/ajaxUpd | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-008 — [삭제] 기능을 제공해야 한다 — 비동기 삭제, 비동기 목록 조회 (/cosy/codegroup/ajaxDelete.do, /cosy/codegroup/ajaxListAll.do, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-009 — [중복체크] 기능을 제공해야 한다 — 중복 확인 (/cosy/codegroup/ajaxDuplChk.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-010 — [자동생성] 기능을 제공해야 한다 — 코드관리 코드자동생성 (/cosy/codegroup/ajaxGetId.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-FN-COM_020101_01-011 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-BR-COM_020101_01-016 — 필수 항목(종류, 그룹코드, 그룹명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020101_01 | REQ-SC-COM_020101_01-017 — 버튼유형(COM_020) 권한에 따라 [검색, 추가, 저장, 삭제, 중복체크, 자동생성] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
