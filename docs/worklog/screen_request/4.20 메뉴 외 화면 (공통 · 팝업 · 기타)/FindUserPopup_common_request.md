# JSP → React 전환 요구사항 정의서 — FindUserPopup (사용자 찾기 팝업)

> 근거: `blueit/docs/screen_analize.pdf` 4.20 메뉴 외 화면 — (1) 공통 화면 No.25 · 구분 find  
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
| 포함 범위 | 4.20 메뉴 외 화면 (1) 공통 화면 No.25 — `/WEB-INF/jsp/cocm/find/FindUserPopup.jsp` 1본 |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) |
| 제외 범위 | 이 화면을 호출하는 업무 메뉴 화면 자체(각 메뉴 `*_screen_request.md`) |
| 전제 조건 | 공통 컴포넌트로 전환 시 사용하는 모든 업무 화면에 동일 적용 (사용처: 확인 필요) |
| 제약 사항 | - |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사용자 상태 | 공통코드 COM_003 — 재직, 퇴직, 휴직 |
| 결재자 구분 | 공통코드 COM_008 — 기안, 결재, 검토, 합의 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CMN025 | 사용자 찾기 팝업 | COM_020201 메뉴권한 > 권한그룹관리 | /WEB-INF/jsp/cocm/find/FindUserPopup.jsp | /find/user/list.do, /find/user/search.do | FindController.userList(), FindController.userList() | 팝업 | N | 개선(모달) | 중 | 상 |  |

### 2.1 공통 레이아웃·Include 목록

| 파일 | 역할 | 사용 화면 수 | React 대응 |
|---|---|---|---|
| /WEB-INF/jsp/cocm/layout/popupLayout.jsp | Tiles 팝업 레이아웃(tilespopup) | 전 화면(Tiles) | <Modal /> · <PopupLayout /> |
| /layout/incHead.do (IncHead.jsp) | 공통 CSS/JS 로딩 | 전 화면(Tiles) | index.html · 전역 스타일 |
| /layout/incBtn.do (IncBtn.jsp) | 권한(버튼유형)별 버튼 제어 | 전 화면(Tiles) | useAuth() · <AuthButton /> |
| /WEB-INF/jsp/cocm/com/Common.jsp | 공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등) | 606 | 공통 유틸(utils) · <EmptyState /> |
| /find/incDeptTree.do | 부서 트리 | 2 | <DeptTree /> |
| /goPagination.do | 페이징 네비게이션 | 210 | <Pagination /> |

## 3. 화면 상세 분석

### 3.1 [CMN025] 사용자 찾기 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CMN025 / 사용자 찾기 팝업 |
| JSP 경로 | /WEB-INF/jsp/cocm/find/FindUserPopup.jsp (684 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /find/incDeptTree.do, /goPagination.do |
| 진입 경로 | FindController.userList → /find/user/list.do; FindController.userList → /find/user/search.do; FindController.sanctnList → /find/sanctn/list.do; FindController.sanctnList → /find/sanctn/search.do |
| 호출 파라미터 | incOpenTy, selectedDeptId, findSttusCdId, userId, deptId, sanctnUserSeCdId |
| 화면 목적 | 사용자 찾기 팝업 — 업무 화면에서 사용자·부서를 검색·선택하기 위한 공통 찾기 화면이다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 결재자 리스트 | page-header 기준 영역 구분 | cocm/find/FindUserPopup.jsp |
| 검색 영역 | 사용자 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cocm/find/FindUserPopup.jsp:L16-L48 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cocm/find/FindUserPopup.jsp:L60-L120 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | 데이터: ${selectedList} | cocm/find/FindUserPopup.jsp:L128-L160 |
| 목록 영역 — 표 #3 | 그리드(5개 컬럼), 페이징 | 데이터: ${selectedList} | cocm/find/FindUserPopup.jsp:L172-L244 |
| 포함 영역 | /find/incDeptTree.do | 부서 트리 | cocm/find/FindUserPopup.jsp:L15 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cocm/find/FindUserPopup.jsp:L121 |
| 버튼 영역 | 검색, 선택 | 권한(버튼유형)·상태 조건에 따라 노출 | cocm/find/FindUserPopup.jsp:L45-L52 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사용자 상태 | findSttusCdId | 선택(콤보) | N | COM_003_001 | - | ${findVO.findSttusCdId} | 공통코드 COM_003(사용자 상태) | 검색 조건 · L29 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 이름 | - | ${findVO.srchTy} | 고정 옵션 | 검색 조건 · L39 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${findVO.srchWrd} | - | 검색 조건 · L45 |
| 4 | 선택(체크박스) | checkbox | 출력(그리드) · 체크박스 | - | - | - | ${userList[].checkbox} | - | 목록 표 #1 L60 |
| 5 | 이름 | userId | 출력(그리드) | - | - | - | ${userList[].userId} | - | 목록 표 #1 L60 |
| 6 | 사번 | userCd | 출력(그리드) | - | - | - | ${userList[].userCd} | - | 목록 표 #1 L60 |
| 7 | 직급 | clsfNm | 출력(그리드) | - | - | - | ${userList[].clsfNm} | - | 목록 표 #1 L60 |
| 8 | 직책 | rspNm | 출력(그리드) | - | - | - | ${userList[].rspNm} | - | 목록 표 #1 L60 |
| 9 | 부서 | deptNm | 출력(그리드) | - | - | - | ${userList[].deptNm} | - | 목록 표 #1 L60 |
| 10 | 선택된 리스트 | userId | 출력(그리드) | - | - | - | ${selectedList[].userId} | - | 목록 표 #2 L128 |
| 11 | 결재구분 | userId | 출력(그리드) | - | - | - | ${selectedList[].userId} | - | 목록 표 #3 L172 |
| 12 | 이름 | userNm | 출력(그리드) | - | - | - | ${selectedList[].userNm} | - | 목록 표 #3 L172 |
| 13 | 사번 | userCd | 출력(그리드) | - | - | - | ${selectedList[].userCd} | - | 목록 표 #3 L172 |
| 14 | 부서 | deptNm | 출력(그리드) | - | - | - | ${selectedList[].deptNm} | - | 목록 표 #3 L172 |
| 15 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L172 |
| 16 | sanctnUserSeCdId | sanctnUserSeCdId | 선택(콤보) | N | - | - | ${findVO.sanctnUserSeCdId} | 공통코드 COM_008(결재자 구분) | 입력 · 표 #5 L297 |
| 17 | incOpenTy | incOpenTy | hidden | - | - | - | ${findVO.incOpenTy} | - | 화면 간 전달 값 · L10 |
| 18 | selectedDeptId | selectedDeptId | hidden | - | - | - | ${findVO.selectedDeptId} | - | 화면 간 전달 값 · L11 |
| 19 | findSttusCdId | findSttusCdId | hidden | - | - | - | ${findVO.findSttusCdId} | - | 화면 간 전달 값 · L29 |
| 20 | userId | userId | hidden | - | - | - | ${findVO.userId} | - | 화면 간 전달 값 · L101 |
| 21 | userCd | userCd | hidden | - | - | - | ${findVO.userCd} | - | 화면 간 전달 값 · L102 |
| 22 | userNm | userNm | hidden | - | - | - | ${findVO.userNm} | - | 화면 간 전달 값 · L103 |
| 23 | userBgnde | userBgnde | hidden | - | - | - | ${findVO.userBgnde} | - | 화면 간 전달 값 · L104 |
| 24 | deptId | deptId | hidden | - | - | - | ${findVO.deptId} | - | 화면 간 전달 값 · L105 |
| 25 | deptCd | deptCd | hidden | - | - | - | ${findVO.deptCd} | - | 화면 간 전달 값 · L106 |
| 26 | deptNm | deptNm | hidden | - | - | - | ${findVO.deptNm} | - | 화면 간 전달 값 · L107 |
| 27 | deptBgnde | deptBgnde | hidden | - | - | - | ${findVO.deptBgnde} | - | 화면 간 전달 값 · L108 |
| 28 | clsfNm | clsfNm | hidden | - | - | - | ${findVO.clsfNm} | - | 화면 간 전달 값 · L109 |
| 29 | rspNm | rspNm | hidden | - | - | - | ${findVO.rspNm} | - | 화면 간 전달 값 · L110 |
| 30 | sanctnUserSeCdId | sanctnUserSeCdId | hidden | - | - | - | ${findVO.sanctnUserSeCdId} | - | 화면 간 전달 값 · L205 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 비동기 목록 조회 | Ajax POST(form 직렬화, 동기) | /find/ajaxUserList.do / fn_userSearch | DOM 갱신 | cocm/find/FindUserPopup.jsp:L45, cocm/find/FindUserPopup.jsp:L355 |
| 2 | 선택 | click | 선택 | 창 닫기 | fn_choice | 팝업 창 닫기 | cocm/find/FindUserPopup.jsp:L52, cocm/find/FindUserPopup.jsp:L548 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 선택 처리 | 창 닫기 | / fn_checkRow | 팝업 창 닫기 | cocm/find/FindUserPopup.jsp:L60 |
| 4 | input checkboxAll | click | fn_selectedAll(this) | 스크립트 처리 | fn_selectedAll | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L74 |
| 5 | input ${r.userId} | click | event.cancelBubble=true;fn_checkbox(this) | 스크립트 처리 | event.cancelBubble=true;fn_checkbox | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L92 |
| 6 | a | click | fn_sanctnRemoveRow(this) | 스크립트 처리 | fn_sanctnRemoveRow | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L234 |
| 7 | input checkbox | click | fn_checkbox(this) | 스크립트 처리 | fn_checkbox | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L254 |
| 8 | a | click | fn_sanctnRemoveRow(this) | 스크립트 처리 | fn_sanctnRemoveRow | 화면 내 처리 | cocm/find/FindUserPopup.jsp:L313 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${findVO.incOpenTy == 'L'}"> (외 동일 1건) | 팝업 호출 유형별 표시 분기 — findVO.incOpenTy == 'L' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L4 |
| JSTL <c:if> | <c:if test="${findVO.incOpenTy != 'S'}"> | 팝업 호출 유형별 표시 분기 — findVO.incOpenTy != 'S' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:if> | <c:if test="${findVO.incOpenTy == 'M'}"> (외 동일 4건) | 팝업 호출 유형별 표시 분기 — findVO.incOpenTy == 'M' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L65 |
| JSTL <c:if> | <c:if test="${!empty r.userId}"> (외 동일 1건) | 데이터 존재 여부에 따른 표시 — !empty r.userId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L139 |
| JSTL <c:if> | <c:if test="${s.index == 0}"> | 반복 순번에 따른 표시 — s.index == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L191 |
| JSTL <c:if> | <c:if test="${s.index != 0}"> | 반복 순번에 따른 표시 — s.index != 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L217 |
| JSTL <c:choose>/<c:when> | <c:when test="${findVO.incOpenTy == 'L'}"> | 팝업 호출 유형별 표시 분기 — findVO.incOpenTy == 'L' | 삼항 연산자/switch 렌더링 | L28 |
| JSTL <c:forEach> | <c:forEach items="${userList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L90 |
| JSTL <c:forEach> | <c:forEach items="${selectedList}" var="r"> (외 동일 3건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L138 |
| <spring:message> | 다국어 메시지 키 23건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="findVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L9 |
| <form:hidden> | hidden 필드 14건 (incOpenTy, selectedDeptId, findSttusCdId, userId, userCd, userNm 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="findSttusCdId" queryKey="selectCodeList" paramVal="COM_003"> | 공통코드 COM_003(사용자 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_003" /> + /api/codes/COM_003 | L33 |
| 커스텀 태그 <ct:comm> | <ct:comm id="sanctnUserSeCdId" queryKey="selectCodeList" paramVal="COM_008"> (외 동일 1건) | 공통코드 COM_008(결재자 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_008" /> + /api/codes/COM_008 | L230 |
| <c:import> | <c:import url="/find/incDeptTree.do"> | 서버 측 부분화면 포함(부서 트리) | <DeptTree /> | L15 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L647 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L341 |
| 부모창 연동 | 인라인 <script> 함수 | window.opener 직접 접근 | onSelect/onClose 콜백 prop | L641 |
| 페이징 | 인라인 <script> 함수 | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L121 |
| 조회 결과 없음 표시 | 인라인 <script> 함수 | Common.jsp callEmptyData() | <EmptyState /> | L381 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L399 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L574 |
| 전역 변수 | <script> 최상위 var 선언 | var page_unit, map | 컴포넌트 state / 전역 store | L326 |

화면 스크립트 함수: `fn_selected()` L329, `fn_userSearch()` L355, `fn_selectedCheck()` L360, `fn_setData()` L378, `fn_selectedAll()` L410, `fn_selectedInfo()` L419, `fn_checkbox()` L490, `fn_checkRow()` L507, `fn_removeSpan()` L520, `fn_mapCheck()` L526, `fn_sanctnRemoveRow()` L534, `fn_choice()` L548

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/find/ajaxUserList.do) | 호출 | selectedDeptId, findSttusCdId, userId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| IncDeptTree (/find/incDeptTree.do) | 포함 | c:param | 서버 include(c:import) | React: <DeptTree /> |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CMN025-001 | FN | 검색 조건(사용자 상태, 검색구분, 검색어)으로 사용자 찾기 팝업 대상을 조회할 수 있어야 한다. | 유지 | 중 | ②, ③, ④ |
| REQ-FN-CMN025-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 이름, 사번, 직급, 직책, 부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 중 | ② 표 #1, ③ |
| REQ-FN-CMN025-003 | FN | '목록' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 중 | ② 표 #2, ③ |
| REQ-FN-CMN025-004 | FN | '목록' 목록에 결재구분, 이름, 사번, 부서, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 중 | ② 표 #3, ③ |
| REQ-FN-CMN025-005 | FN | [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/find/ajaxUserList.do). | 유지 | 중 | ④-1 |
| REQ-FN-CMN025-006 | FN | [선택] 기능을 제공해야 한다 — 선택. | 유지 | 중 | ④-2 |
| REQ-FN-CMN025-007 | FN | 목록 행 선택 시 '선택 처리' 기능을 수행해야 한다. | 유지 | 중 | ④-3 |
| REQ-UI-CMN025-008 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CMN025-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 중 | ④, ⑥ |
| REQ-DT-CMN025-010 | DT | 화면에서 사용하는 서버 요청 5건(/find/user/list.do, /find/user/search.do, /find/sanctn/list.do, /find/sanctn/search.do 외)을 REST API로 제공한다. | 신규 | 중 | 4.1, 4.2 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CMN025 | /find/user/list.do | POST | 화면 진입(GET/POST) | findSttusCdId, srchTy, srchWrd, sanctnUserSeCdId | ModelAndView → FindUserPopup | FindController.userList | 목록 조회 |
| 2 | CMN025 | /find/user/search.do | POST | 화면 진입(GET/POST) | findSttusCdId, srchTy, srchWrd, sanctnUserSeCdId | ModelAndView → FindUserPopup | FindController.userList | 목록 조회 |
| 3 | CMN025 | /find/sanctn/list.do | POST | 화면 진입(GET/POST) | findSttusCdId, srchTy, srchWrd, sanctnUserSeCdId | ModelAndView → FindUserPopup | FindController.sanctnList | 목록 조회 |
| 4 | CMN025 | /find/sanctn/search.do | POST | 화면 진입(GET/POST) | findSttusCdId, srchTy, srchWrd, sanctnUserSeCdId | ModelAndView → FindUserPopup | FindController.sanctnList | 목록 조회 |
| 5 | CMN025 | /find/ajaxUserList.do | POST | Ajax POST(form 직렬화, 동기) | form 전체 직렬화 | JSON (VO/ResultVO) | FindController | 비동기 목록 조회 |
| 6 | CMN025 | /find/incDeptTree.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FindController.incDeptTree | 처리(incDeptTree) |
| 7 | CMN025 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CMN025 | findVO, selectedList, userList | /api/find/user | GET | ?findSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [checkbox, userId, userCd, clsfNm, rspNm, deptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CMN025 | /find/ajaxUserList.do | /api/find | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_003 | 사용자 상태 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_003 | TanStack Query, 세션 동안 유지(제안) |
| COM_008 | 결재자 구분 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_008 | TanStack Query, 세션 동안 유지(제안) |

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

| 테이블 | 설명 | CMN025 | 비고 |
|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R |  |
| TB_COSY_PSN_DEPT | 부서 | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R |  |
| TB_COSY_PSN_RSP | 직책 | R |  |
| TB_COSY_PSN_USER | 사용자 | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CMN025 | FindController | FindServiceImpl | FindMapper | cocm/find/FindMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/find/user | ?findSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | FindController.userList → FindServiceImpl → FindMapper | { items: [checkbox, userId, userCd, clsfNm, rspNm, deptNm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/find | 검색 조건 쿼리 | FindController.? → FindServiceImpl → FindMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| dragLen > 0 && lastSeCdId != "COM_008_002" | 스크립트 검증 | 최종 결재권자는 결재만 선택 가능합니다. | JS | Zod refine / 서버 검증 | cocm/find/FindUserPopup.jsp:L573 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 최종 결재권자는 결재만 선택 가능합니다. | alert() → Toast | cocm/find/FindUserPopup.jsp:L574 |
| MSG-002 | 서버 | 부서정보 (find.dept.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-003 | 서버 | 결재자정보 (find.sanctn.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 사용자정보 (find.user.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 일반 사용자 | 관리자 | 현행 제어 위치 | 출처 |
|---|---|---|---|---|
| [검색] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L45 |
| [선택] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L52 |
| [목록 행(표 #1)] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L60 |
| [input checkboxAll] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L74 |
| [input ${r.userId}] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L92 |
| [a ] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L234 |
| [input checkbox] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L254 |
| [a ] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cocm/find/FindUserPopup.jsp:L313 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 58곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: clsfNm, deptBgnde, deptCd, deptId, deptNm, findSttusCdId, incOpenTy, rspNm, sanctnUserSeCdId, selectedDeptId, userBgnde, userCd, userId, userNm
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
| CMN025 | /find/user/list.do, /find/user/search.do, /find/sanctn/list.do | 모달(라우트 없음) | Modal | 로그인 사용자(공통) |  |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CMN025 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CMN025 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CMN025 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CMN025 |  |
| 공통 | <DeptTree /> | c:import /find/incDeptTree.do | CMN025 |  |
| 업무 | <FindUserPopup /> | cocm/find/FindUserPopup.jsp | CMN025 | 팝업 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CMN025 | 동기 Ajax(async:false)로 처리 중 화면 멈춤 | 비동기 호출 + 로딩 표시 + 버튼 중복 클릭 방지 | 응답성·안정성 개선 | 상 |
| UX-002 | CMN025 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-003 | CMN025 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-004 | CMN025 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CMN025 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CMN025 | REQ-FN-CMN025-001 — 검색 조건(사용자 상태, 검색구분, 검색어)으로 사용자 찾기 팝업 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN025 | REQ-FN-CMN025-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 이름, 사번, 직급, 직책, 부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN025 | REQ-FN-CMN025-003 — '목록' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN025 | REQ-FN-CMN025-004 — '목록' 목록에 결재구분, 이름, 사번, 부서, 삭제 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN025 | REQ-FN-CMN025-005 — [검색] 기능을 제공해야 한다 — 비동기 목록 조회 (/find/ajaxUserList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN025 | REQ-FN-CMN025-006 — [선택] 기능을 제공해야 한다 — 선택. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CMN025 | REQ-FN-CMN025-007 — 목록 행 선택 시 '선택 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

