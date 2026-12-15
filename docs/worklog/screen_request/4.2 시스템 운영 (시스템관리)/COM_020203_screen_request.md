# JSP → React 전환 요구사항 정의서 — COM_020203 메뉴관리

> 근거: `blueit/docs/screen_analize.pdf` 4.2 시스템 운영(시스템관리) No.7 · 메뉴 ID COM_020203 · 진입 URL `/cosy/menu/listAll.do`  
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
| 포함 범위 | COM_020203 메뉴(시스템 운영 > 메뉴권한 > 메뉴관리) 화면 JSP 6본: MenuList, MenuPopup, RscList, RscPopup, RscRegist, RscView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 메뉴 타입 | 공통코드 COM_005 — 시스템관리, 관리부서, 현업부서 |
| 권한 종류 | 공통코드 COM_020 — 조회, 상세조회, 신규등록, 수정, 저장, 삭제, 엑셀다운로드, 엑셀업로드, 프린트 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| COM_020203_01 | 메뉴관리 목록 | 시스템 운영 > 메뉴권한 > 메뉴관리 | /WEB-INF/jsp/cosy/menu/MenuList.jsp | /cosy/menu/listAll.do | MenuController.listAll() | 목록 | N | 유지 | 상 | 상 |  |
| COM_020203_02 | 메뉴관리 팝업 | 시스템 운영 > 메뉴권한 > 메뉴관리 | /WEB-INF/jsp/cosy/menu/MenuPopup.jsp | /cosy/menu/popup/list.do, /cosy/menu/popup/search.do | MenuController.popupList(), MenuController.popupList() | 팝업 | N | 개선(모달) | 상 | 하 |  |
| COM_020203_03 | 메뉴관리 목록 | 시스템 운영 > 메뉴권한 > 메뉴관리 | /WEB-INF/jsp/cosy/rsc/RscList.jsp | /cosy/rsc/list.do, /cosy/rsc/search.do | RscController.list(), RscController.list() | 목록 | N | 유지 | 상 | 하 |  |
| COM_020203_04 | 메뉴관리 팝업 | 시스템 운영 > 메뉴권한 > 메뉴관리 | /WEB-INF/jsp/cosy/rsc/RscPopup.jsp | /cosy/rsc/popup/list.do, /cosy/rsc/popup/search.do | RscController.popupList(), RscController.popupList() | 팝업 | N | 개선(모달) | 상 | 중 |  |
| COM_020203_05 | 메뉴관리 등록/수정 | 시스템 운영 > 메뉴권한 > 메뉴관리 | /WEB-INF/jsp/cosy/rsc/RscRegist.jsp | /cosy/rsc/regist.do, /cosy/rsc/modify.do | RscController.regist(), RscController.modify() | 등록·수정 | N | 유지 | 상 | 하 |  |
| COM_020203_06 | 메뉴관리 상세 | 시스템 운영 > 메뉴권한 > 메뉴관리 | /WEB-INF/jsp/cosy/rsc/RscView.jsp | /cosy/rsc/view.do | RscController.view() | 상세 | N | 유지 | 상 | 하 |  |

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
| /WEB-INF/jsp/cosy/menu/IncMenuTree.jsp | 업무 공통 조각 화면(IncMenuTree) | 2 | <IncMenuTree /> |
| /goPagination.do | 페이징 네비게이션 | 210 | <Pagination /> |

## 3. 화면 상세 분석

### 3.1 [COM_020203_01] 메뉴관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020203_01 / 메뉴관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/menu/MenuList.jsp (384 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cosy/menu/IncMenuTree.jsp |
| 진입 경로 | 메뉴 클릭 (/cosy/menu/listAll.do); MenuController.listAll → /cosy/menu/listAll.do |
| 호출 파라미터 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr |
| 화면 목적 | 시스템 관리자가 메뉴관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | - | cosy/menu/MenuList.jsp:L134-L159 |
| 입력/표시 영역 — 표 #1 | 종류, 인자값, 메뉴명, 메뉴타입, 관리자 여부, 상위메뉴, 메뉴레벨, 정렬, 사용여부 | 항목 9개 · 필수 6개 | cosy/menu/MenuList.jsp:L28-L120 |
| 버튼 영역 | 저장, 삭제, 검색, 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/menu/MenuList.jsp:L21-L129 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 리소스명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L134 |
| 2 | 리소스패턴 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L134 |
| 3 | 메인여부 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L134 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L134 |
| 5 | 종류 | menuKnd | 선택(콤보) | Y | 일반 | - | ${menuVO.menuKnd} | 고정 옵션 | 입력 · 표 #1 L28 |
| 6 | 인자값 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L28 |
| 7 | 메뉴명 | menuNm | 텍스트 | Y | - | - | ${menuVO.menuNm} | - | 입력 · 표 #1 L28 |
| 8 | 메뉴타입 | menuTyCdId | 선택(콤보) | Y | - | - | ${menuVO.menuTyCdId} | 공통코드 COM_005(메뉴 타입) | 입력 · 표 #1 L28 |
| 9 | 관리자 여부 | mngrUseAt | 선택(콤보) | Y | 사용 | - | ${menuVO.mngrUseAt} | 고정 옵션 | 입력 · 표 #1 L28 |
| 10 | 상위메뉴 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L28 |
| 11 | 메뉴레벨 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L28 |
| 12 | 정렬 | sortSn | 텍스트 | N | - | - | ${menuVO.sortSn} | - | 입력 · 표 #1 L28 |
| 13 | 사용여부 | useAt | 선택(콤보) | Y | 사용 | - | ${menuVO.useAt} | 고정 옵션 | 입력 · 표 #1 L28 |
| 14 | menuId | menuId | hidden | - | - | - | ${menuVO.menuId} | - | 화면 간 전달 값 · L7 |
| 15 | priMenuParam | priMenuParam | hidden | - | - | - | ${menuVO.priMenuParam} | - | 화면 간 전달 값 · L8 |
| 16 | menuParam | menuParam | hidden | - | - | - | ${menuVO.menuParam} | - | 화면 간 전달 값 · L9 |
| 17 | upperMenuId | upperMenuId | hidden | - | - | - | ${menuVO.upperMenuId} | - | 화면 간 전달 값 · L10 |
| 18 | menuLevel | menuLevel | hidden | - | - | - | ${menuVO.menuLevel} | - | 화면 간 전달 값 · L11 |
| 19 | rscId | rscId | hidden | - | - | - | ${menuVO.rscId} | - | 화면 간 전달 값 · L169 |
| 20 | rscNm | rscNm | hidden | - | - | - | ${menuVO.rscNm} | - | 화면 간 전달 값 · L170 |
| 21 | rscPttrn | rscPttrn | hidden | - | - | - | ${menuVO.rscPttrn} | - | 화면 간 전달 값 · L171 |
| 22 | rscIdArr | rscIdArr | hidden | - | - | - | ${menuVO.rscIdArr} | - | 화면 간 전달 값 · L172 |
| 23 | mainAtArr | mainAtArr | hidden | - | - | - | ${menuVO.mainAtArr} | - | 화면 간 전달 값 · L173 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 비동기 등록, 비동기 수정, 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cosy/menu/ajaxInsert.do, /cosy/menu/ajaxUpdate.do, /cosy/menursc/ajaxListAll.do / fn_save | 응답(JSON) 처리 후 화면 갱신 | cosy/menu/MenuList.jsp:L21, cosy/menu/MenuList.jsp:L335 |
| 2 | 삭제 | click | 비동기 삭제 | Ajax form submit(동기, JSON) | /cosy/menu/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cosy/menu/MenuList.jsp:L23, cosy/menu/MenuList.jsp:L367 |
| 3 | 검색 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cosy/board/popup/list.do, /monsol/mon/scenarioarea/popup/list.do / fn_menuParam | 화면 내 처리 | cosy/menu/MenuList.jsp:L52, cosy/menu/MenuList.jsp:L261 |
| 4 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addPopup() | 화면 내 처리 | cosy/menu/MenuList.jsp:L129, cosy/menu/MenuList.jsp:L287 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:set> | <c:set var="addAt" value="Y"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L15 |
| <spring:message> | 다국어 메시지 키 27건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="menuVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 10건 (menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="menuTyCdId" queryKey="selectCodeList" paramVal="COM_005"> | 공통코드 COM_005(메뉴 타입) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_005" /> + /api/codes/COM_005 | L72 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cosy/menu/IncMenuTree.jsp" %> | 정적 include (업무 공통 조각 화면(IncMenuTree)) | <IncMenuTree /> | L16 |
| <validator:javascript> | <validator:javascript formName="menuVO" staticJavascript="false" xhtml="true" cdata="false | Commons Validator 클라이언트 검증 스크립트 생성(menuVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L240 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L336 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L350 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L265 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L182 |

화면 스크립트 함수: `fn_selected()` L192, `fn_menuKndCheck()` L250, `fn_menuParam()` L261, `fn_setBoardPopup()` L273, `fn_setScenarioAreaPopup()` L280, `fn_addPopup()` L287, `fn_setRscPopup()` L306, `fn_addRsc()` L314, `fn_save()` L335, `fn_delete()` L367

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 등록 (/cosy/menu/ajaxInsert.do) | 호출 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 수정 (/cosy/menu/ajaxUpdate.do) | 호출 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 목록 조회 (/cosy/menursc/ajaxListAll.do) | 호출 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 삭제 (/cosy/menu/ajaxDelete.do) | 호출 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| BoardPopup (/cosy/board/popup/list.do) | 팝업 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 팝업 목록 조회 (/monsol/mon/scenarioarea/popup/list.do) | 팝업 | menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020203_01-001 | FN | '표 #2' 목록에 리소스명, 리소스패턴, 메인여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_020203_01-002 | FN | 종류, 인자값, 메뉴명, 메뉴타입, 관리자 여부, 상위메뉴, 메뉴레벨, 정렬, 사용여부 항목을 입력·수정해야 한다 (필수: 종류, 메뉴명, 메뉴타입, 관리자 여부, 메뉴레벨, 사용여부). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020203_01-003 | FN | [저장] 기능을 제공해야 한다 — 비동기 등록, 비동기 수정, 비동기 목록 조회 (/cosy/menu/ajaxInsert.do, /cosy/menu/ajaxUpdate.do, /cosy/menursc/ajaxListAll.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020203_01-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cosy/menu/ajaxDelete.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020203_01-005 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cosy/board/popup/list.do, /monsol/mon/scenarioarea/popup/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_020203_01-006 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-UI-COM_020203_01-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-COM_020203_01-008 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-COM_020203_01-009 | DT | 화면에서 사용하는 서버 요청 7건(/cosy/menu/listAll.do, /cosy/menursc/ajaxListAll.do, /cosy/board/popup/list.do, /monsol/mon/scenarioarea/popup/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_020203_01-010 | BR | 필수 항목(종류, 메뉴명, 메뉴타입, 관리자 여부, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_020203_01-011 | SC | 버튼유형(COM_020) 권한에 따라 [저장, 삭제, 검색, 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [COM_020203_02] 메뉴관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020203_02 / 메뉴관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cosy/menu/MenuPopup.jsp (32 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cosy/menu/IncMenuTree.jsp |
| 진입 경로 | MenuController.popupList → /cosy/menu/popup/list.do; MenuController.popupList → /cosy/menu/popup/search.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 메뉴관리 업무의 팝업 기능을 수행한다. |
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
| <form:form> | <form:form commandName="menuVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cosy/menu/IncMenuTree.jsp" %> | 정적 include (업무 공통 조각 화면(IncMenuTree)) | <IncMenuTree /> | L9 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L24 |

화면 스크립트 함수: `fn_selected()` L21

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setMenuPopup | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-UI-COM_020203_02-001 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-COM_020203_02-002 | DT | 화면에서 사용하는 서버 요청 2건(/cosy/menu/popup/list.do, /cosy/menu/popup/search.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |

### 3.3 [COM_020203_03] 메뉴관리 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020203_03 / 메뉴관리 목록 |
| JSP 경로 | /WEB-INF/jsp/cosy/rsc/RscList.jsp (81 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | RscController.list → /cosy/rsc/list.do; RscController.list → /cosy/rsc/search.do |
| 호출 파라미터 | rscId |
| 화면 목적 | 시스템 관리자가 메뉴관리 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cosy/rsc/RscList.jsp:L8-L26 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.rscId}'); | cosy/rsc/RscList.jsp:L33-L68 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/rsc/RscList.jsp:L69 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/rsc/RscList.jsp:L23-L29 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 리소스명 | - | ${rscVO.srchTy} | 고정 옵션 | 검색 조건 · L13 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${rscVO.srchWrd} | - | 검색 조건 · L20 |
| 3 | 리소스ID | rscId | 출력(그리드) | - | - | - | ${list[].rscId} | - | 목록 표 #1 L33 · 정렬키 RSC_ID |
| 4 | 리소스명 | rscNm | 출력(그리드) | - | - | - | ${list[].rscNm} | - | 목록 표 #1 L33 · 정렬키 RSC_NM |
| 5 | 리소스패턴 | rscPttrn | 출력(그리드) | - | - | - | ${list[].rscPttrn} | - | 목록 표 #1 L33 · 정렬키 RSC_PTTRN |
| 6 | 버튼유형명 | btnTyCdNm | 출력(그리드) | - | - | - | ${list[].btnTyCdNm} | - | 목록 표 #1 L33 · 정렬키 BTN_TY_CD_NM |
| 7 | 버튼유형코드 | btnTyCd | 출력(그리드) | - | - | - | ${list[].btnTyCd} | - | 목록 표 #1 L33 · 정렬키 BTN_TY_CD |
| 8 | 보호여부 | secuAt | 출력(그리드) | - | - | - | ${list[].secuAt} | - | 목록 표 #1 L33 · 정렬키 SECU_AT |
| 9 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L33 · 정렬키 USE_AT |
| 10 | rscId | rscId | hidden | - | - | - | ${rscVO.rscId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cosy/rsc/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/rsc/RscList.jsp:L23 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/rsc/regist.do / goAction | 페이지 이동(새로고침) | cosy/rsc/RscList.jsp:L29 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cosy/rsc/view.do / fn_view | 페이지 이동(새로고침) | cosy/rsc/RscList.jsp:L33 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L56 |
| <spring:message> | 다국어 메시지 키 15건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="rscVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (rscId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L69 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L23 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L69 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L46 |

화면 스크립트 함수: `fn_view()` L76

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| RscRegist (/cosy/rsc/regist.do) | 이동 | rscId | 페이지 이동(form submit) | React: navigate(route, state) |
| RscView (/cosy/rsc/view.do) | 이동 | rscId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020203_03-001 | FN | 검색 조건(검색구분, 검색어)으로 메뉴관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_020203_03-002 | FN | '검색 결과 총 n 건' 목록에 리소스ID, 리소스명, 리소스패턴, 버튼유형명, 버튼유형코드, 보호여부, 사용여부 컬럼을 표시해야 한다 (정렬: 리소스ID, 리소스명, 리소스패턴, 버튼유형명, 버튼유형코드, 보호여부, 사용여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020203_03-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/rsc/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020203_03-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/rsc/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020203_03-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-COM_020203_03-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-COM_020203_03-007 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/rsc/list.do, /cosy/rsc/search.do, /cosy/rsc/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020203_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.4 [COM_020203_04] 메뉴관리 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020203_04 / 메뉴관리 팝업 |
| JSP 경로 | /WEB-INF/jsp/cosy/rsc/RscPopup.jsp (255 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | RscController.popupList → /cosy/rsc/popup/list.do; RscController.popupList → /cosy/rsc/popup/search.do |
| 호출 파라미터 | incOpenTy, rscId, rscNm, rscPttrn |
| 화면 목적 | 시스템 관리자가 메뉴관리 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 검색구분, 검색어, 조회 버튼 | 검색 조건 2개 · 조회 시 goAction/ajax 호출 | cosy/rsc/RscPopup.jsp:L8-L36 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(8개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cosy/rsc/RscPopup.jsp:L43-L128 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | 행 클릭: fn_removeRow(this); | cosy/rsc/RscPopup.jsp:L133-L164 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cosy/rsc/RscPopup.jsp:L129 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/rsc/RscPopup.jsp:L31-L174 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 검색구분 | srchTy | 선택(콤보) | N | 리소스명 | - | ${rscVO.srchTy} | 고정 옵션 | 검색 조건 · L15 |
| 2 | 검색어 | srchWrd | 텍스트 | N | - | - | ${rscVO.srchWrd} | - | 검색 조건 · L28 |
| 3 | 선택(체크박스) | rscId | 출력(그리드) | - | - | - | ${list[].rscId} | - | 목록 표 #1 L43 |
| 4 | 리소스ID | rscId | 출력(그리드) | - | - | - | ${list[].rscId} | - | 목록 표 #1 L43 · 정렬키 RSC_ID |
| 5 | 리소스명 | rscNm | 출력(그리드) | - | - | - | ${list[].rscNm} | - | 목록 표 #1 L43 · 정렬키 RSC_NM |
| 6 | 리소스패턴 | rscPttrn | 출력(그리드) | - | - | - | ${list[].rscPttrn} | - | 목록 표 #1 L43 · 정렬키 RSC_PTTRN |
| 7 | 버튼유형명 | btnTyCdNm | 출력(그리드) | - | - | - | ${list[].btnTyCdNm} | - | 목록 표 #1 L43 · 정렬키 BTN_TY_CD_NM |
| 8 | 버튼유형코드 | btnTyCd | 출력(그리드) | - | - | - | ${list[].btnTyCd} | - | 목록 표 #1 L43 · 정렬키 BTN_TY_CD |
| 9 | 리소스설명 | rscDc | 출력(그리드) | - | - | - | ${list[].rscDc} | - | 목록 표 #1 L43 · 정렬키 RSC_DC |
| 10 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L43 · 정렬키 USE_AT |
| 11 | 선택된 리스트 | rscId | 출력(그리드) | - | - | - | ${selectedList[].rscId} | - | 목록 표 #2 L133 |
| 12 | incOpenTy | incOpenTy | hidden | - | - | - | ${rscVO.incOpenTy} | - | 화면 간 전달 값 · L6 |
| 13 | rscId | rscId | hidden | - | - | - | ${rscVO.rscId} | - | 화면 간 전달 값 · L103 |
| 14 | rscNm | rscNm | hidden | - | - | - | ${rscVO.rscNm} | - | 화면 간 전달 값 · L104 |
| 15 | rscPttrn | rscPttrn | hidden | - | - | - | ${rscVO.rscPttrn} | - | 화면 간 전달 값 · L105 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cosy/rsc/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cosy/rsc/RscPopup.jsp:L31 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cosy/rsc/RscPopup.jsp:L38, cosy/rsc/RscPopup.jsp:L179 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cosy/rsc/RscPopup.jsp:L174, cosy/rsc/RscPopup.jsp:L231 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cosy/rsc/RscPopup.jsp:L43 |
| 5 | 목록 행(표 #2) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_removeRow(this); | 화면 내 처리 | cosy/rsc/RscPopup.jsp:L133 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${incOpenTy == 'M'}"> | 조건부 표시 — incOpenTy == 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${!empty r.rscId}"> | 데이터 존재 여부에 따른 표시 — !empty r.rscId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L146 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L92 |
| JSTL <c:forEach> | <c:forEach items="${selectedList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L145 |
| <spring:message> | 다국어 메시지 키 16건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="rscVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 4건 (incOpenTy, rscId, rscNm, rscPttrn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L129 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L31 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L129 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L68 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L198 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L216 |

화면 스크립트 함수: `fn_choice()` L179, `fn_selectedInfo()` L205, `fn_selectedAll()` L222, `fn_removeRow()` L231, `fn_checkbox()` L237, `fn_checkRow()` L246

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setRscPopup | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020203_04-001 | FN | 검색 조건(검색구분, 검색어)으로 메뉴관리 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-COM_020203_04-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 리소스ID, 리소스명, 리소스패턴, 버튼유형명, 버튼유형코드, 리소스설명, 사용여부 컬럼을 표시해야 한다 (정렬: 리소스ID, 리소스명, 리소스패턴, 버튼유형명, 버튼유형코드, 리소스설명, 사용여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020203_04-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-COM_020203_04-004 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cosy/rsc/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020203_04-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-COM_020203_04-006 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-COM_020203_04-007 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-FN-COM_020203_04-008 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-5 |
| REQ-UI-COM_020203_04-009 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-COM_020203_04-010 | DT | 화면에서 사용하는 서버 요청 3건(/cosy/rsc/popup/list.do, /cosy/rsc/popup/search.do, /goPagination.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020203_04-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [COM_020203_05] 메뉴관리 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020203_05 / 메뉴관리 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/rsc/RscRegist.jsp (110 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | RscController.regist → /cosy/rsc/regist.do; RscController.modify → /cosy/rsc/modify.do |
| 호출 파라미터 | msgTy, rscId |
| 화면 목적 | 시스템 관리자가 메뉴관리 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 리소스ID, 버튼유형, 보호여부, 사용여부, 리소스명, 리소스패턴, 리소스설명 | 항목 7개 · 필수 5개 | cosy/rsc/RscRegist.jsp:L14-L72 |
| 버튼 영역 | 중복체크, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/rsc/RscRegist.jsp:L35-L79 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 리소스ID | rscId | 텍스트 | Y | - | - | ${rscVO.rscId} | - | 입력 · 표 #1 L14 |
| 2 | 버튼유형 | btnTyCdId | 선택(콤보) | N | - | - | ${rscVO.btnTyCdId} | 공통코드 COM_020(권한 종류) | 입력 · 표 #1 L14 |
| 3 | 보호여부 | secuAt | 선택(콤보) | Y | Y | - | ${rscVO.secuAt} | 고정 옵션 | 입력 · 표 #1 L14 |
| 4 | 사용여부 | useAt | 선택(콤보) | Y | Y | - | ${rscVO.useAt} | 고정 옵션 | 입력 · 표 #1 L14 |
| 5 | 리소스명 | rscNm | 텍스트 | Y | - | - | ${rscVO.rscNm} | - | 입력 · 표 #1 L14 |
| 6 | 리소스패턴 | rscPttrn | 텍스트 | Y | - | - | ${rscVO.rscPttrn} | - | 입력 · 표 #1 L14 |
| 7 | 리소스설명 | rscDc | 장문(textarea) | N | - | - | ${rscVO.rscDc} | - | 입력 · 표 #1 L14 |
| 8 | msgTy | msgTy | hidden | - | - | - | ${rscVO.msgTy} | - | 화면 간 전달 값 · L11 |
| 9 | rscId | rscId | hidden | - | - | - | ${rscVO.rscId} | - | 화면 간 전달 값 · L26 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 중복체크 | click | 중복 확인 | 스크립트 처리(URL 참조) | /cosy/rsc/ajaxDuplChk.do / fn_duplchk | 화면 내 처리 | cosy/rsc/RscRegist.jsp:L35, cosy/rsc/RscRegist.jsp:L105 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/rsc/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/rsc/RscRegist.jsp:L76 |
| 3 | 저장 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_save() | 화면 내 처리 | cosy/rsc/RscRegist.jsp:L77, cosy/rsc/RscRegist.jsp:L87 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/rsc/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/rsc/RscRegist.jsp:L79 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L25 |
| JSTL <c:if> | <c:if test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty rscVO.rscId}"> | 데이터 존재 여부에 따른 표시 — empty rscVO.rscId | 삼항 연산자/switch 렌더링 | L8 |
| <spring:message> | 다국어 메시지 키 11건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="rscVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 2건 (msgTy, rscId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="btnTyCdId" queryKey="selectCodeList" paramVal="COM_020"> | 공통코드 COM_020(권한 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_020" /> + /api/codes/COM_020 | L41 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="rscVO" staticJavascript="false" xhtml="true" cdata="false" | Commons Validator 클라이언트 검증 스크립트 생성(rscVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L76 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L88 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L79 |

화면 스크립트 함수: `fn_save()` L87, `fn_duplchk()` L105

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 중복 확인 (/cosy/rsc/ajaxDuplChk.do) | 호출 | msgTy, rscId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| RscList (/cosy/rsc/list.do) | 이동 | msgTy, rscId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cosy/rsc/delete.do) | 처리 | msgTy, rscId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020203_05-001 | FN | 리소스ID, 버튼유형, 보호여부, 사용여부, 리소스명, 리소스패턴, 리소스설명 항목을 입력·수정해야 한다 (필수: 리소스ID, 보호여부, 사용여부, 리소스명, 리소스패턴). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020203_05-002 | FN | [중복체크] 기능을 제공해야 한다 — 중복 확인 (/cosy/rsc/ajaxDuplChk.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020203_05-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/rsc/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020203_05-004 | FN | [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-COM_020203_05-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/rsc/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_020203_05-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_020203_05-007 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/rsc/regist.do, /cosy/rsc/modify.do, /cosy/rsc/list.do, /cosy/rsc/delete.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-COM_020203_05-008 | BR | 필수 항목(리소스ID, 보호여부, 사용여부, 리소스명, 리소스패턴) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-COM_020203_05-009 | SC | 버튼유형(COM_020) 권한에 따라 [중복체크, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.6 [COM_020203_06] 메뉴관리 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | COM_020203_06 / 메뉴관리 상세 |
| JSP 경로 | /WEB-INF/jsp/cosy/rsc/RscView.jsp (50 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | RscController.view → /cosy/rsc/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 메뉴관리 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 리소스ID, 버튼유형명, 보호여부, 사용여부, 리소스명, 리소스패턴, 리소스설명 | 항목 7개 | cosy/rsc/RscView.jsp:L8-L39 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/rsc/RscView.jsp:L43-L46 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 리소스ID | rscId | 표시(조회) | - | - | - | ${rscVO.rscId} | - | 출력 · 표 #1 L8 |
| 2 | 버튼유형명 | btnTyCdNm | 표시(조회) | - | - | - | ${rscVO.btnTyCdNm} | - | 출력 · 표 #1 L8 |
| 3 | 버튼유형명 | btnTyCd | 표시(조회) | - | - | - | ${rscVO.btnTyCd} | - | 출력 · 표 #1 L8 |
| 4 | 보호여부 | secuAt | 표시(조회) | - | - | - | ${rscVO.secuAt} | - | 출력 · 표 #1 L8 |
| 5 | 사용여부 | useAt | 표시(조회) | - | - | - | ${rscVO.useAt} | - | 출력 · 표 #1 L8 |
| 6 | 리소스명 | rscNm | 표시(조회) | - | - | - | ${rscVO.rscNm} | - | 출력 · 표 #1 L8 |
| 7 | 리소스패턴 | rscPttrn | 표시(조회) | - | - | - | ${rscVO.rscPttrn} | - | 출력 · 표 #1 L8 |
| 8 | 리소스설명 | rscDc | 장문(textarea) | - | - | - | ${rscVO.rscDc} | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cosy/rsc/search.do / goSrchList | 화면 내 처리 | cosy/rsc/RscView.jsp:L43 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cosy/rsc/regist.do / goAction | 페이지 이동(새로고침) | cosy/rsc/RscView.jsp:L44 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cosy/rsc/modify.do / goAction | 페이지 이동(새로고침) | cosy/rsc/RscView.jsp:L45 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cosy/rsc/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/rsc/RscView.jsp:L46 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 11건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="rscVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L44 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L46 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| RscList (/cosy/rsc/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| RscRegist (/cosy/rsc/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| RscRegist (/cosy/rsc/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cosy/rsc/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-COM_020203_06-001 | FN | 리소스ID, 버튼유형명, 보호여부, 사용여부, 리소스명, 리소스패턴, 리소스설명 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-COM_020203_06-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/rsc/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-COM_020203_06-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/rsc/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-COM_020203_06-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/rsc/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-COM_020203_06-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/rsc/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-COM_020203_06-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-COM_020203_06-007 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/rsc/view.do, /cosy/rsc/search.do, /cosy/rsc/regist.do, /cosy/rsc/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-COM_020203_06-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | COM_020203_01 | /cosy/menu/listAll.do | POST | 화면 진입(GET/POST) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | ModelAndView → MenuList | MenuController.listAll (GenericController) | 목록 조회 |
| 2 | COM_020203_01 | /cosy/menursc/ajaxListAll.do | POST | Ajax form submit(동기, JSON) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | JSON {resultCd, message, ...} | MenuRscController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 3 | COM_020203_01 | /cosy/board/popup/list.do | POST | 스크립트 처리(URL 참조) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | ModelAndView → BoardPopup | BoardController.popupList | 팝업 목록 조회 |
| 4 | COM_020203_01 | /monsol/mon/scenarioarea/popup/list.do | POST | 스크립트 처리(URL 참조) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | 확인 필요 | 확인 필요(매핑 미검출) | 팝업 목록 조회 |
| 5 | COM_020203_01 | /cosy/menu/ajaxInsert.do | POST | Ajax form submit(동기, JSON) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | JSON {resultCd, message, ...} | MenuController.ajaxInsert | 비동기 등록 |
| 6 | COM_020203_01 | /cosy/menu/ajaxUpdate.do | POST | Ajax form submit(동기, JSON) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | JSON {resultCd, message, ...} | MenuController.ajaxUpdate | 비동기 수정 |
| 7 | COM_020203_01 | /cosy/menu/ajaxDelete.do | POST | Ajax form submit(동기, JSON) | menuKnd, menuNm, menuTyCdId, mngrUseAt, sortSn, useAt | JSON {resultCd, message, ...} | MenuController.ajaxDelete | 비동기 삭제 |
| 8 | COM_020203_02 | /cosy/menu/popup/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → MenuPopup | MenuController.popupList | 팝업 목록 조회 |
| 9 | COM_020203_02 | /cosy/menu/popup/search.do | POST | 화면 진입(GET/POST) | - | ModelAndView → MenuPopup | MenuController.popupList | 팝업 목록 조회 |
| 10 | COM_020203_03 | /cosy/rsc/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → RscList | RscController.list (GenericController) | 목록 조회 |
| 11 | COM_020203_03 | /cosy/rsc/search.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → RscList | RscController.list (GenericController) | 목록 조회 |
| 12 | COM_020203_03 | /cosy/rsc/regist.do | POST | form submit(POST) | srchTy, srchWrd | ModelAndView → RscRegist | RscController.regist (GenericController) | 등록 화면 |
| 13 | COM_020203_03 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 14 | COM_020203_03 | /cosy/rsc/view.do | POST | form submit(POST) | srchTy, srchWrd | ModelAndView → RscView | RscController.view (GenericController) | 상세 조회 |
| 15 | COM_020203_04 | /cosy/rsc/popup/list.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → RscPopup | RscController.popupList | 팝업 목록 조회 |
| 16 | COM_020203_04 | /cosy/rsc/popup/search.do | POST | 화면 진입(GET/POST) | srchTy, srchWrd | ModelAndView → RscPopup | RscController.popupList | 팝업 목록 조회 |
| 17 | COM_020203_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 18 | COM_020203_05 | /cosy/rsc/regist.do | POST | 화면 진입(GET/POST) | rscId, btnTyCdId, secuAt, useAt, rscNm, rscPttrn, rscDc | ModelAndView → RscRegist | RscController.regist (GenericController) | 등록 화면 |
| 19 | COM_020203_05 | /cosy/rsc/modify.do | POST | 화면 진입(GET/POST) | rscId, btnTyCdId, secuAt, useAt, rscNm, rscPttrn, rscDc | ModelAndView → RscRegist | RscController.modify (GenericController) | 수정 화면 |
| 20 | COM_020203_05 | /cosy/rsc/list.do | POST | form submit(POST) | rscId, btnTyCdId, secuAt, useAt, rscNm, rscPttrn, rscDc | ModelAndView → RscList | RscController.list (GenericController) | 목록 조회 |
| 21 | COM_020203_05 | /cosy/rsc/delete.do | POST | confirm 후 form submit(POST) | rscId, btnTyCdId, secuAt, useAt, rscNm, rscPttrn, rscDc | 리다이렉트(PRG) | RscController.delete | 삭제 처리 |
| 22 | COM_020203_05 | /cosy/rsc/ajaxDuplChk.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | RscController.ajaxDuplChk (GenericController) | 중복 확인 |
| 23 | COM_020203_06 | /cosy/rsc/view.do | POST | 화면 진입(GET/POST) | rscId, btnTyCdNm, btnTyCd, secuAt, useAt, rscNm, rscPttrn, rscDc | ModelAndView → RscView | RscController.view (GenericController) | 상세 조회 |
| 24 | COM_020203_06 | /cosy/rsc/search.do | POST | 스크립트 처리 | - | ModelAndView → RscList | RscController.list (GenericController) | 목록 조회 |
| 25 | COM_020203_06 | /cosy/rsc/regist.do | POST | form submit(POST) | rscId, btnTyCdNm, btnTyCd, secuAt, useAt, rscNm, rscPttrn, rscDc | ModelAndView → RscRegist | RscController.regist (GenericController) | 등록 화면 |
| 26 | COM_020203_06 | /cosy/rsc/modify.do | POST | form submit(POST) | rscId, btnTyCdNm, btnTyCd, secuAt, useAt, rscNm, rscPttrn, rscDc | ModelAndView → RscRegist | RscController.modify (GenericController) | 수정 화면 |
| 27 | COM_020203_06 | /cosy/rsc/delete.do | POST | confirm 후 form submit(POST) | rscId, btnTyCdNm, btnTyCd, secuAt, useAt, rscNm, rscPttrn, rscDc | 리다이렉트(PRG) | RscController.delete | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| COM_020203_01 | list | /api/cosy/menu | GET | - | { items: [], total } | - | 백엔드팀(미정) | 미개발 |
| COM_020203_01 | /cosy/menursc/ajaxListAll.do | /api/cosy/menursc | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_01 | /cosy/board/popup/list.do | /api/cosy/board/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_01 | /monsol/mon/scenarioarea/popup/list.do | /api/monsol/mon/scenarioarea/popup/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_01 | /cosy/menu/ajaxUpdate.do | /api/cosy/menu/{menuId} | PUT | body: MenuVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_020203_02 | menuVO | /api/cosy/menu/popup | GET | - | { menuVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_020203_03 | list | /api/cosy/rsc | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [rscId, rscNm, rscPttrn, btnTyCdNm, btnTyCd, secuAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_020203_03 | /cosy/rsc/regist.do | /api/cosy/rsc/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_03 | /cosy/rsc/view.do | /api/cosy/rsc/{rscId} | GET | path: rscId | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_04 | list | /api/cosy/rsc/popup | GET | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [rscId, rscId, rscNm, rscPttrn, btnTyCdNm, btnTyCd], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| COM_020203_05 | rscVO | /api/cosy/rsc/new | GET | - | { rscVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| COM_020203_05 | /cosy/rsc/list.do | /api/cosy/rsc | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_05 | /cosy/rsc/delete.do | /api/cosy/rsc/{rscId} | DELETE | path: rscId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| COM_020203_05 | /cosy/rsc/ajaxDuplChk.do | /api/cosy/rsc/duplChk | POST | body: RscVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| COM_020203_06 | rscVO | /api/cosy/rsc/{id} | GET | path: id | { rscVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| COM_020203_06 | /cosy/rsc/search.do | /api/cosy/rsc | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| COM_020203_06 | /cosy/rsc/regist.do | /api/cosy/rsc/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_005 | 메뉴 타입 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_005 | React Query, 세션 동안 유지 |
| COM_020 | 권한 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_020 | React Query, 세션 동안 유지 |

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

해당 없음 — 대상 JSP 6본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | COM_020203_01 | COM_020203_02 | COM_020203_03 | COM_020203_04 | COM_020203_05 | COM_020203_06 | 비고 |
|---|---|---|---|---|---|---|---|---|
| TB_COSY_AUTH_MENU | 권한메뉴 | C, R, U, D | C, R, U, D |  |  |  |  |  |
| TB_COSY_AUTH_MENU_RSC | 권한메뉴자원 | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COSY_CODE | 공통 코드 |  |  | R | R | R | R |  |
| TB_COSY_MENU | 메뉴 | C, R, U, D | C, R, U, D |  |  |  |  |  |
| TB_COSY_MENU_RSC | 메뉴자원 | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D | C, R, D |  |
| TB_COSY_RSC | 자원 | R | R | C, R, U, D | C, R, U, D | C, R, U, D | C, R, U, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| COM_020203_01 | MenuController | MenuServiceImpl | MenuMapper | cosy/menu/MenuMapper.xml |
| COM_020203_01 | MenuController | MenuServiceImpl | AuthMenuMapper | cosy/auth/AuthMenuMapper.xml |
| COM_020203_01 | MenuController | MenuServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020203_01 | MenuController | MenuServiceImpl | MenuRscMapper | cosy/menu/MenuRscMapper.xml |
| COM_020203_02 | MenuController | MenuServiceImpl | MenuMapper | cosy/menu/MenuMapper.xml |
| COM_020203_02 | MenuController | MenuServiceImpl | AuthMenuMapper | cosy/auth/AuthMenuMapper.xml |
| COM_020203_02 | MenuController | MenuServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020203_02 | MenuController | MenuServiceImpl | MenuRscMapper | cosy/menu/MenuRscMapper.xml |
| COM_020203_03 | RscController | RscServiceImpl | RscMapper | cosy/rsc/RscMapper.xml |
| COM_020203_03 | RscController | RscServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020203_03 | RscController | RscServiceImpl | MenuRscMapper | cosy/menu/MenuRscMapper.xml |
| COM_020203_04 | RscController | RscServiceImpl | RscMapper | cosy/rsc/RscMapper.xml |
| COM_020203_04 | RscController | RscServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020203_04 | RscController | RscServiceImpl | MenuRscMapper | cosy/menu/MenuRscMapper.xml |
| COM_020203_05 | RscController | RscServiceImpl | RscMapper | cosy/rsc/RscMapper.xml |
| COM_020203_05 | RscController | RscServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020203_05 | RscController | RscServiceImpl | MenuRscMapper | cosy/menu/MenuRscMapper.xml |
| COM_020203_06 | RscController | RscServiceImpl | RscMapper | cosy/rsc/RscMapper.xml |
| COM_020203_06 | RscController | RscServiceImpl | AuthMenuRscMapper | cosy/auth/AuthMenuRscMapper.xml |
| COM_020203_06 | RscController | RscServiceImpl | MenuRscMapper | cosy/menu/MenuRscMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/menu | GET | MenuController.listAll → MenuServiceImpl → MenuMapper | - | { items: [], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/menursc | GET | MenuRscController.ajaxListAll → MenuRscServiceImpl → MenuRscMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/board/popup | GET | BoardController.popupList → BoardServiceImpl → BoardMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/monsol/mon/scenarioarea/popup/popup | GET | 확인 필요 | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/menu/{menuId} | PUT | MenuController.ajaxUpdate → MenuServiceImpl → MenuMapper | body: MenuVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/menu/popup | GET | MenuController.popupList → MenuServiceImpl → MenuMapper | - | { menuVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc | GET | RscController.list → RscServiceImpl → RscMapper | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [rscId, rscNm, rscPttrn, btnTyCdNm, btnTyCd, secuAt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc/new | GET | RscController.regist → RscServiceImpl → RscMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc/{rscId} | GET | RscController.view → RscServiceImpl → RscMapper | path: rscId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc/popup | GET | RscController.popupList → RscServiceImpl → RscMapper | ?srchTy&srchWrd&pageNo&pageSize&sort | { items: [rscId, rscId, rscNm, rscPttrn, btnTyCdNm, btnTyCd], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc/{rscId} | DELETE | RscController.delete → RscServiceImpl → RscMapper | path: rscId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc/duplChk | POST | RscController.ajaxDuplChk → RscServiceImpl → RscMapper | body: RscVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/rsc/{id} | GET | RscController.view → RscServiceImpl → RscMapper | path: id | { rscVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | COM_020203_04 | 조건부 표시: incOpenTy == 'M' 일 때 [선택] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/rsc/RscPopup.jsp:L38 |
| BR-002 | COM_020203_05 | 조건부 표시: registFlag == 'insert' 일 때 [중복체크] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/rsc/RscRegist.jsp:L35 |
| BR-003 | COM_020203_05 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cosy/rsc/RscRegist.jsp:L79 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 종류(menuKnd) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/menu/MenuList.jsp:L37 |
| 메뉴명(menuNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/menu/MenuList.jsp:L62 |
| 메뉴타입(menuTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/menu/MenuList.jsp:L68 |
| 관리자 여부(mngrUseAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/menu/MenuList.jsp:L74 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/menu/MenuList.jsp:L105 |
| 종류(menuKnd) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMenuVO) | Zod 스키마 + 서버 @Valid | validator/cosy/menu/Menu.xml |
| 메뉴명(menuNm) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMenuVO) | Zod 스키마 + 서버 @Valid | validator/cosy/menu/Menu.xml |
| 메뉴타입(menuTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMenuVO) | Zod 스키마 + 서버 @Valid | validator/cosy/menu/Menu.xml |
| 메뉴레벨(menuLevel) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMenuVO) | Zod 스키마 + 서버 @Valid | validator/cosy/menu/Menu.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateMenuVO) | Zod 스키마 + 서버 @Valid | validator/cosy/menu/Menu.xml |
| boo | 스크립트 검증 | 메인여부를 선택하세요. | JS | Zod refine / 서버 검증 | cosy/menu/MenuList.jsp:L349 |
| !keyRequired(["menuId"])) { return; } if (selected_background.next().is("ul") | 스크립트 검증 | 하위메뉴를 삭제해야 상위메뉴를 삭제할 수 있습니다. | JS | Zod refine / 서버 검증 | cosy/menu/MenuList.jsp:L368 |
| 리소스ID(rscId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/rsc/RscRegist.jsp:L23 |
| 보호여부(secuAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/rsc/RscRegist.jsp:L44 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/rsc/RscRegist.jsp:L51 |
| 리소스명(rscNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/rsc/RscRegist.jsp:L60 |
| 리소스패턴(rscPttrn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/rsc/RscRegist.jsp:L64 |
| 리소스ID(rscId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateRscVO) | Zod 스키마 + 서버 @Valid | validator/cosy/rsc/Rsc.xml |
| 리소스명(rscNm) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateRscVO) | Zod 스키마 + 서버 @Valid | validator/cosy/rsc/Rsc.xml |
| 리소스패턴(rscPttrn) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateRscVO) | Zod 스키마 + 서버 @Valid | validator/cosy/rsc/Rsc.xml |
| 보호여부(secuAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateRscVO) | Zod 스키마 + 서버 @Valid | validator/cosy/rsc/Rsc.xml |
| 사용여부(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateRscVO) | Zod 스키마 + 서버 @Valid | validator/cosy/rsc/Rsc.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 메인여부를 선택하세요. | alert() → Toast | cosy/menu/MenuList.jsp:L350 |
| MSG-002 | 알림 | 하위메뉴를 삭제해야 상위메뉴를 삭제할 수 있습니다. | alert() → Toast | cosy/menu/MenuList.jsp:L373 |
| MSG-003 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cosy/menu/MenuList.jsp:L375 |
| MSG-004 | 서버 | 메뉴정보 (menu.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 리소스정보 (rsc.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(시스템관리 메뉴 COM / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 메뉴관리 목록 (/cosy/menu/listAll.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020203_01 |
| 메뉴관리 검색 (/cosy/menu/ajaxListAll.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020203_02 |
| 메뉴관리 등록 (/cosy/menu/ajaxInsert.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020203_03 |
| 메뉴관리 수정 (/cosy/menu/ajaxUpdate.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020203_04 |
| 메뉴관리 삭제 (/cosy/menu/ajaxDelete.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC COM_020203_05 |
| 메뉴관리 리소스 목록 (/cosy/menursc/ajaxListAll.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC COM_020203_06 |
| 메뉴관리 리소스 팝업 (/cosy/rsc/popup/list.do) | X | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC COM_020203_07 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 35곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: menuId, priMenuParam, menuParam, upperMenuId, menuLevel, rscId, rscNm, rscPttrn, rscIdArr, mainAtArr, incOpenTy, msgTy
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
| COM_020203_01 | /cosy/menu/listAll.do | /cosy/menu | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_020203_02 | /cosy/menu/popup/list.do, /cosy/menu/popup/search.do | 모달(라우트 없음) | Modal | 시스템관리자(ROLE_ADMIN) |  |
| COM_020203_03 | /cosy/rsc/list.do, /cosy/rsc/search.do | /cosy/rsc | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_020203_04 | /cosy/rsc/popup/list.do, /cosy/rsc/popup/search.do | 모달(라우트 없음) | Modal | 시스템관리자(ROLE_ADMIN) |  |
| COM_020203_05 | /cosy/rsc/regist.do, /cosy/rsc/modify.do | /cosy/rsc/new , /cosy/rsc/:rscId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| COM_020203_06 | /cosy/rsc/view.do | /cosy/rsc/:id | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | COM_020203_03, COM_020203_04 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | COM_020203_01, COM_020203_03, COM_020203_04 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | COM_020203_03, COM_020203_04 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | COM_020203_01, COM_020203_03, COM_020203_04, COM_020203_05, COM_020203_06 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | COM_020203_01, COM_020203_05 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | COM_020203_02, COM_020203_04 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | COM_020203_01, COM_020203_05, COM_020203_06 |  |
| 업무 | <MenuList /> | cosy/menu/MenuList.jsp | COM_020203_01 | 목록 |
| 업무 | <MenuPopup /> | cosy/menu/MenuPopup.jsp | COM_020203_02 | 팝업 |
| 업무 | <RscList /> | cosy/rsc/RscList.jsp | COM_020203_03 | 목록 |
| 업무 | <RscPopup /> | cosy/rsc/RscPopup.jsp | COM_020203_04 | 팝업 |
| 업무 | <RscRegist /> | cosy/rsc/RscRegist.jsp | COM_020203_05 | 등록·수정 |
| 업무 | <RscView /> | cosy/rsc/RscView.jsp | COM_020203_06 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | COM_020203_01, COM_020203_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | COM_020203_01, COM_020203_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | COM_020203_02, COM_020203_04 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | COM_020203_01 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | COM_020203_01, COM_020203_05, COM_020203_06 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | COM_020203_01, COM_020203_05 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | COM_020203_01, COM_020203_02, COM_020203_03, COM_020203_04, COM_020203_05, COM_020203_06 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| COM_020203_01 | REQ-FN-COM_020203_01-001 — '표 #2' 목록에 리소스명, 리소스패턴, 메인여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-FN-COM_020203_01-002 — 종류, 인자값, 메뉴명, 메뉴타입, 관리자 여부, 상위메뉴, 메뉴레벨, 정렬, 사용여부 항목을 입력·수정해야 한다 (필수: 종류, 메뉴명, 메뉴타입, 관리자 여부, 메뉴레벨, 사용 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-FN-COM_020203_01-003 — [저장] 기능을 제공해야 한다 — 비동기 등록, 비동기 수정, 비동기 목록 조회 (/cosy/menu/ajaxInsert.do, /cosy/menu/ajaxUpdate.do, /c | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-FN-COM_020203_01-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cosy/menu/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-FN-COM_020203_01-005 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cosy/board/popup/list.do, /monsol/mon/scenarioarea/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-FN-COM_020203_01-006 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-BR-COM_020203_01-010 — 필수 항목(종류, 메뉴명, 메뉴타입, 관리자 여부, 사용여부) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_01 | REQ-SC-COM_020203_01-011 — 버튼유형(COM_020) 권한에 따라 [저장, 삭제, 검색, 추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_03 | REQ-FN-COM_020203_03-001 — 검색 조건(검색구분, 검색어)으로 메뉴관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_03 | REQ-FN-COM_020203_03-002 — '검색 결과 총 n 건' 목록에 리소스ID, 리소스명, 리소스패턴, 버튼유형명, 버튼유형코드, 보호여부, 사용여부 컬럼을 표시해야 한다 (정렬: 리소스ID, 리소스명, 리소스패턴, | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_03 | REQ-FN-COM_020203_03-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cosy/rsc/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_03 | REQ-FN-COM_020203_03-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/rsc/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_03 | REQ-FN-COM_020203_03-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_03 | REQ-SC-COM_020203_03-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-001 — 검색 조건(검색구분, 검색어)으로 메뉴관리 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 리소스ID, 리소스명, 리소스패턴, 버튼유형명, 버튼유형코드, 리소스설명, 사용여부 컬럼을 표시해야 한다 (정렬: 리소스ID, 리 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-004 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cosy/rsc/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-006 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-007 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-FN-COM_020203_04-008 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_04 | REQ-SC-COM_020203_04-011 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-FN-COM_020203_05-001 — 리소스ID, 버튼유형, 보호여부, 사용여부, 리소스명, 리소스패턴, 리소스설명 항목을 입력·수정해야 한다 (필수: 리소스ID, 보호여부, 사용여부, 리소스명, 리소스패턴). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-FN-COM_020203_05-002 — [중복체크] 기능을 제공해야 한다 — 중복 확인 (/cosy/rsc/ajaxDuplChk.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-FN-COM_020203_05-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/rsc/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-FN-COM_020203_05-004 — [저장] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-FN-COM_020203_05-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/rsc/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-BR-COM_020203_05-008 — 필수 항목(리소스ID, 보호여부, 사용여부, 리소스명, 리소스패턴) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_05 | REQ-SC-COM_020203_05-009 — 버튼유형(COM_020) 권한에 따라 [중복체크, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_06 | REQ-FN-COM_020203_06-001 — 리소스ID, 버튼유형명, 보호여부, 사용여부, 리소스명, 리소스패턴, 리소스설명 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_06 | REQ-FN-COM_020203_06-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/rsc/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_06 | REQ-FN-COM_020203_06-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cosy/rsc/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_06 | REQ-FN-COM_020203_06-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cosy/rsc/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_06 | REQ-FN-COM_020203_06-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cosy/rsc/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| COM_020203_06 | REQ-SC-COM_020203_06-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
