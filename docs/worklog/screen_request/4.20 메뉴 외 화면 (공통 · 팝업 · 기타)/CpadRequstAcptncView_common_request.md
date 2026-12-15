# JSP → React 전환 요구사항 정의서 — CpadRequstAcptncView (심의 요청 검수 상세)

> 근거: `blueit/docs/screen_analize.pdf` 4.20 메뉴 외 화면 — (2) 메뉴 미연결 업무 화면 No.25 · 구분 상세  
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
| 포함 범위 | 4.20 메뉴 외 화면 (2) 메뉴 미연결 업무 화면 No.25 — `/WEB-INF/jsp/cpad/requst/CpadRequstAcptncView.jsp` 1본 |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) |
| 제외 범위 | 이 화면을 호출하는 업무 메뉴 화면 자체(각 메뉴 `*_screen_request.md`) |
| 전제 조건 | 공통 컴포넌트로 전환 시 사용하는 모든 업무 화면에 동일 적용 (사용처: 확인 필요) |
| 제약 사항 | - |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 광고심의 단계 | 공통코드 CPW_118 — 심의요청, 검수, 준법검토, 최종완료 |
| 광고심의 상태 | 공통코드 CPW_120 — 작성, 회수, 진행, 반려, 검수진행, 검수완료, 승인요청, 승인반려 외 1건 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| ETC025 | 심의 요청 검수 상세 | CPS_020301 광고선전물 심의 > 심의 요청 | /WEB-INF/jsp/cpad/requst/CpadRequstAcptncView.jsp | /cpad/requst/acptncView.do | CpadRequstController.acptncView() | 상세 | N | 유지 | 중 | 상 | 첨부파일; 전자결재 |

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
| /WEB-INF/jsp/cpad/requst/IncCpadRequstView.jsp | 부분화면 | 9 | 하위 컴포넌트 |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | 88 | <SanctnPanel /> |

## 3. 화면 상세 분석

### 3.1 [ETC025] 심의 요청 검수 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | ETC025 / 심의 요청 검수 상세 |
| JSP 경로 | /WEB-INF/jsp/cpad/requst/CpadRequstAcptncView.jsp (298 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpad/requst/IncCpadRequstView.jsp, /file/fileList.do, /sanctn/incSanctn.do |
| 진입 경로 | CpadRequstController.acptncView → /cpad/requst/acptncView.do |
| 호출 파라미터 | advrtsDlbrtId |
| 화면 목적 | 심의 요청 검수 상세 — 메뉴에 직접 등록되지 않고 업무 화면에서 팝업·탭·부분화면·하위 화면으로 호출되는 심의 요청 검수 상세 화면이다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 최종의견 / 준법검토 | page-header 기준 영역 구분 | cpad/requst/CpadRequstAcptncView.jsp |
| 입력/표시 영역 — 표 #1 | 최종의견, 파일첨부 | 항목 2개 | cpad/requst/CpadRequstAcptncView.jsp:L31-L48 |
| 입력/표시 영역 — 표 #2 | 심의필번호, 검토자, 검토일, 검토의견, 준법감시인 요약 점검표 | 항목 5개 | cpad/requst/CpadRequstAcptncView.jsp:L54-L83 |
| 목록 영역 — 표 #3 | 그리드(4개 컬럼) | 데이터: ${clist} | cpad/requst/CpadRequstAcptncView.jsp:L114-L141 |
| 목록 영역 — 표 #4 | 그리드(5개 컬럼) | 행 클릭: fn_opnPopupView('${r.acptncDeptId}','${r.opnSn}') | cpad/requst/CpadRequstAcptncView.jsp:L150-L178 |
| 목록 영역 — 표 #5 | 그리드(4개 컬럼) | 데이터: ${dscndtaList} | cpad/requst/CpadRequstAcptncView.jsp:L184-L216 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpad/requst/CpadRequstAcptncView.jsp:L43 |
| 포함 영역 | /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | cpad/requst/CpadRequstAcptncView.jsp:L18 |
| 버튼 영역 | 프린트, 목록, 최종의견등록, 재등록, 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpad/requst/CpadRequstAcptncView.jsp:L89-L148 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 최종의견 | lastAdvrtsOpn | 장문(textarea) | - | - | - | ${cpadRequstVO.lastAdvrtsOpn} | - | 출력 · 표 #1 L31 |
| 2 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L31 |
| 3 | 심의필번호 | dlbrtNo | 표시(조회) | - | - | - | ${cpadRequstVO.dlbrtNo} | - | 출력 · 표 #2 L54 |
| 4 | 검토자 | exmntUserNm | 표시(조회) | - | - | - | ${cpadRequstVO.exmntUserNm} | - | 출력 · 표 #2 L54 |
| 5 | 검토일 | exmntDe | 표시(조회) | - | - | - | ${cpadRequstVO.exmntDe} | - | 출력 · 표 #2 L54 |
| 6 | 검토의견 | exmntCn | 장문(textarea) | - | - | - | ${cpadRequstVO.exmntCn} | - | 출력 · 표 #2 L54 |
| 7 | 준법감시인 요약 점검표 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #2 L54 |
| 8 | 규정항목 | sehighChkiemCn | 출력(그리드) | - | - | - | ${clist[].sehighChkiemCn} | - | 목록 표 #3 L114 |
| 9 | 구분 | upperChkiemCn | 출력(그리드) | - | - | - | ${clist[].upperChkiemCn} | - | 목록 표 #3 L114 |
| 10 | 항목명 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L114 |
| 11 | 결과 | typeDisabled | 출력(그리드) | - | - | - | ${clist[].typeDisabled} | - | 목록 표 #3 L114 |
| 12 | 구분 | seCdNm | 출력(그리드) | - | - | - | ${opnList[].seCdNm} | - | 목록 표 #4 L150 |
| 13 | 제목 | opnSj | 출력(그리드) | - | - | - | ${opnList[].opnSj} | - | 목록 표 #4 L150 |
| 14 | 부서 | acptncDeptNm | 출력(그리드) | - | - | - | ${opnList[].acptncDeptNm} | - | 목록 표 #4 L150 |
| 15 | 등록일 | updDt | 출력(그리드) | - | - | - | ${opnList[].updDt} | - | 목록 표 #4 L150 |
| 16 | 등록자 | wrterNm | 출력(그리드) | - | - | - | ${opnList[].wrterNm} | - | 목록 표 #4 L150 |
| 17 | 확정자료내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L184 |
| 18 | 파일첨부 | 첨부파일 | 출력(그리드) · 파일 목록(조회) | - | - | - | ${dscndtaList[].첨부파일} | - | 목록 표 #5 L184 |
| 19 | 등록일 | updDt | 출력(그리드) | - | - | - | ${dscndtaList[].updDt} | - | 목록 표 #5 L184 |
| 20 | 등록자 | wrterNm | 출력(그리드) | - | - | - | ${dscndtaList[].wrterNm} | - | 목록 표 #5 L184 |
| 21 | advrtsDlbrtId | advrtsDlbrtId | hidden | - | - | - | ${cpadRequstVO.advrtsDlbrtId} | - | 화면 간 전달 값 · L7 |
| 22 | rergistAt | rergistAt | hidden | - | - | - | ${cpadRequstVO.rergistAt} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 프린트 | click | 프린트 | 스크립트 처리 | goPrint | 화면 내 처리 | cpad/requst/CpadRequstAcptncView.jsp:L89 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /cpad/requst/list.do / goAction | 페이지 새로고침(목록 재조회) | cpad/requst/CpadRequstAcptncView.jsp:L91 |
| 3 | 최종의견등록 | click | 수정 화면 | form submit(POST) | /cpad/requst/acptncModify.do / fn_acptncModify | 페이지 이동(새로고침) | cpad/requst/CpadRequstAcptncView.jsp:L93, cpad/requst/CpadRequstAcptncView.jsp:L285 |
| 4 | 재등록 | click | 수정 화면 | form submit(POST) | /cpad/requst/modify.do / fn_rergist | 페이지 이동(새로고침) | cpad/requst/CpadRequstAcptncView.jsp:L96, cpad/requst/CpadRequstAcptncView.jsp:L294 |
| 5 | 추가 | click | 검수의견및 반영 등록팝업 | 팝업(window.open) | /cpad/acptnc/opn/regist.do / fn_opnPopupRegist | 팝업 표시 → 선택 값 콜백 반영 | cpad/requst/CpadRequstAcptncView.jsp:L148, cpad/requst/CpadRequstAcptncView.jsp:L250 |
| 6 | 목록 행(표 #4) | click | 행 선택 → 상세 조회 | 팝업(window.open) | /cpad/acptnc/opn/view.do / fn_opnPopupView | 팝업 표시 → 선택 값 콜백 반영 | cpad/requst/CpadRequstAcptncView.jsp:L150 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cpadRequstVO.exmntCn}"> | 데이터 존재 여부에 따른 표시 — !empty cpadRequstVO.exmntCn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L51 |
| JSTL <c:if> | <c:if test="${cpadRequstVO.stageCdId eq 'CPW_118_004' and cpadRequstVO.sttusCdId eq 'CPW_1 | 업무 상태(코드)에 따른 표시 분기 — cpadRequstVO.stageCdId eq 'CPW_118_004'(최종완료) and cpadRequst | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L88 |
| JSTL <c:if> | <c:if test="${cpadRequstVO.stageCdId eq 'CPW_118_002'}"> | 조건부 표시 — cpadRequstVO.stageCdId eq 'CPW_118_002'(검수) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L92 |
| JSTL <c:if> | <c:if test="${cpadRequstVO.rergistAt eq 'Y'}"> | 조건부 표시 — cpadRequstVO.rergistAt eq 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L95 |
| JSTL <c:forEach> | <c:forEach items="${dptList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L12 |
| JSTL <c:forEach> | <c:forEach items="${clist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L130 |
| JSTL <c:forEach> | <c:forEach items="${opnList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L168 |
| JSTL <c:forEach> | <c:forEach items="${dscndtaList}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L200 |
| JSTL <c:set> | <c:set var="aDeptNm" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| JSTL <c:set> | <c:set var="aSanctnId" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L11 |
| JSTL <c:set> | <c:set var="aSanctnId" value="${aSanctnId};${r.sanctnId}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L13 |
| JSTL <c:set> | <c:set var="aDeptNm" value="${aDeptNm};[검수]${r.acptncDeptNm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L14 |
| EL 함수 cf:crlfToBr() | ${cf:crlfToBr(...) (외 동일 1건) | 커스텀 EL 함수(BITFunction.tld) | JS 유틸 함수로 대체 | L134 |
| <spring:message> | 다국어 메시지 키 32건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L30 |
| <form:form> | <form:form commandName="cpadRequstVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 2건 (advrtsDlbrtId, rergistAt) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(결재 정보·결재 처리 영역) | <SanctnPanel /> | L18 |
| <c:import> | <c:import url="/file/fileList.do"> (외 동일 2건) | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L43 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpad/requst/IncCpadRequstView.jsp" %> | 정적 include (JSP 조각) | 공통 컴포넌트/모듈 | L27 |
| <validator:javascript> | <validator:javascript formName="cpadRequstVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpadRequstVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L225 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L91 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L266 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L246 |
| 조회 결과 없음 표시 | 인라인 <script> 함수 | Common.jsp callEmptyData() | <EmptyState /> | L281 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L226 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L289 |

화면 스크립트 함수: `ctbRowspan()` L232 — 점검 항목 합치기, `fn_detail()` L238 — 상세보기, `fn_popupView()` L243 — 검수 상세조회 팝업, `fn_opnPopupRegist()` L250 — 검수의견및 반영 등록팝업, `fn_opnPopupView()` L257 — 검수의견및 반영 상세조회팝업, `fn_opnPopupList()` L264 — 검수의견및 반영 목록 조회, `fn_acptncModify()` L285, `fn_rergist()` L294

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpadRequstList (/cpad/requst/list.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadRequstAcptncRegist (/cpad/requst/acptncModify.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadRequstRegist (/cpad/requst/modify.do) | 이동 | advrtsDlbrtId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpadAcptncOpnRegist (/cpad/acptnc/opn/regist.do) | 호출 | advrtsDlbrtId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| CpadAcptncOpnView (/cpad/acptnc/opn/view.do) | 호출 | advrtsDlbrtId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| IncSanctn, IncSanctnBase (/sanctn/incSanctn.do) | 포함 | c:param | 서버 include(c:import) | React: <SanctnPanel /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-ETC025-001 | FN | 최종의견, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 중 | ② 표 #1, ③ |
| REQ-FN-ETC025-002 | FN | 심의필번호, 검토자, 검토일, 검토의견, 준법감시인 요약 점검표 항목을 입력·수정해야 한다. | 유지 | 중 | ② 표 #2, ③ |
| REQ-FN-ETC025-003 | FN | '목록' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 유지 | 중 | ② 표 #3, ③ |
| REQ-FN-ETC025-004 | FN | '목록' 목록에 구분, 제목, 부서, 등록일, 등록자 컬럼을 표시해야 한다. | 유지 | 중 | ② 표 #4, ③ |
| REQ-FN-ETC025-005 | FN | '목록' 목록에 확정자료내용, 파일첨부, 등록일, 등록자 컬럼을 표시해야 한다. | 유지 | 중 | ② 표 #5, ③ |
| REQ-FN-ETC025-006 | FN | [프린트] 기능을 제공해야 한다 — 프린트. | 유지 | 중 | ④-1 |
| REQ-FN-ETC025-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/list.do). | 유지 | 중 | ④-2 |
| REQ-FN-ETC025-008 | FN | [최종의견등록] 기능을 제공해야 한다 — 수정 화면 (/cpad/requst/acptncModify.do). | 유지 | 중 | ④-3 |
| REQ-FN-ETC025-009 | FN | [재등록] 기능을 제공해야 한다 — 수정 화면 (/cpad/requst/modify.do). | 유지 | 중 | ④-4 |
| REQ-FN-ETC025-010 | FN | [추가] 기능을 제공해야 한다 — 검수의견및 반영 등록팝업 (/cpad/acptnc/opn/regist.do). | 유지 | 중 | ④-5 |
| REQ-FN-ETC025-011 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 중 | ④-6 |
| REQ-UI-ETC025-012 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-DT-ETC025-013 | DT | 화면에서 사용하는 서버 요청 8건(/cpad/requst/acptncView.do, /cpad/acptnc/opn/ajaxListAll.do, /cpad/acptnc/opn/regist.do, /cpad/acptnc/opn/view.do 외)을 REST API로 제공한다. | 신규 | 중 | 4.1, 4.2 |
| REQ-BR-ETC025-014 | BR | 업무 상태(코드)에 따른 표시 분기 조건에서만 [프린트] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpadRequstVO.stageCdId eq 'CPW_118_004'(최종완료) and cpadRequstVO.sttusCdId eq 'CPW). | 유지 | 중 | ④-1, ⑤, 6.1 |
| REQ-BR-ETC025-015 | BR | 조건부 표시 조건에서만 [최종의견등록] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpadRequstVO.stageCdId eq 'CPW_118_002'(검수)). | 유지 | 중 | ④-3, ⑤, 6.1 |
| REQ-BR-ETC025-016 | BR | 조건부 표시 조건에서만 [재등록] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpadRequstVO.rergistAt eq 'Y'). | 유지 | 중 | ④-4, ⑤, 6.1 |
| REQ-SC-ETC025-017 | SC | 버튼유형(COM_020) 권한에 따라 [프린트, 목록, 최종의견등록, 재등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 중 | ④, 7.1 |
| REQ-FN-ETC025-018 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 중 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | ETC025 | /cpad/requst/acptncView.do | POST | 화면 진입(GET/POST) | lastAdvrtsOpn, 첨부파일, dlbrtNo, exmntUserNm, exmntDe, exmntCn, 첨부파일 | ModelAndView → CpadRequstAcptncView | CpadRequstController.acptncView | 상세 조회 |
| 2 | ETC025 | /cpad/acptnc/opn/ajaxListAll.do | POST | Ajax POST(동기, JSON) | params 객체 | JSON (VO/ResultVO) | CpadAcptncOpnController.ajaxListAll | 비동기 목록 조회 |
| 3 | ETC025 | /cpad/acptnc/opn/regist.do | POST | 팝업(window.open) | - | ModelAndView → CpadAcptncOpnRegist | CpadAcptncOpnController.regist (GenericController) | 등록 화면 |
| 4 | ETC025 | /cpad/acptnc/opn/view.do | POST | 팝업(window.open) | - | ModelAndView → CpadAcptncOpnView | CpadAcptncOpnController.view (GenericController) | 상세 조회 |
| 5 | ETC025 | /cpad/acptnc/popup/view.do | POST | 팝업(window.open) | - | ModelAndView → CpadAcptncPopupView | CpadAcptncController.popupView | 상세 조회 |
| 6 | ETC025 | /cpad/requst/acptncModify.do | POST | form submit(POST) | lastAdvrtsOpn, 첨부파일, dlbrtNo, exmntUserNm, exmntDe, exmntCn, 첨부파일 | ModelAndView → CpadRequstAcptncRegist | CpadRequstController.acptncModify | 수정 화면 |
| 7 | ETC025 | /cpad/requst/list.do | POST | form submit(POST) | lastAdvrtsOpn, 첨부파일, dlbrtNo, exmntUserNm, exmntDe, exmntCn, 첨부파일 | ModelAndView → CpadRequstList | CpadRequstController.list (GenericController) | 목록 조회 |
| 8 | ETC025 | /cpad/requst/modify.do | POST | form submit(POST) | lastAdvrtsOpn, 첨부파일, dlbrtNo, exmntUserNm, exmntDe, exmntCn, 첨부파일 | ModelAndView → CpadRequstRegist | CpadRequstController.modify (GenericController) | 수정 화면 |
| 9 | ETC025 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 10 | ETC025 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| ETC025 | aDeptNm, aSanctnId, cf, clist, cpadRequstVO, dptList, dscndtaList, opnList, user | /api/cpad/requst/{advrtsDlbrtId} | GET | path: advrtsDlbrtId | { cpadRequstVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| ETC025 | /cpad/acptnc/opn/ajaxListAll.do | /api/cpad/acptnc/opn | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| ETC025 | /cpad/acptnc/opn/view.do | /api/cpad/acptnc/opn/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| ETC025 | /cpad/acptnc/popup/view.do | /api/cpad/acptnc/popup/view | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_118 | 광고심의 단계 | JSP/JS에 코드값 하드코딩(CPW_118_002 등) | /api/codes/CPW_118 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| CPW_120 | 광고심의 상태 | JSP/JS에 코드값 하드코딩(CPW_120_009 등) | /api/codes/CPW_120 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| ETC025 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| ETC025 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | ETC025 | 비고 |
|---|---|---|---|
| TB_CPAD_DLBRT | 광고심의 | C, R, U, D |  |
| TB_CPAD_DLBRT_ACPTNC | 광고심의 요청 검수 | C, R, D |  |
| TB_CPAD_DLBRT_ACPTNC_OPN | 광고심의 요청 검수의견 | C, R, U, D |  |
| TB_CPAD_DLBRT_CHKIEM | 광고심의 요청 점검항목 | C, R, D |  |
| TB_CPAD_DLBRT_CHKIEM_TYPE | 광고심의 요청 점검항목 유형 | C, R, D |  |
| TB_CPAD_DLBRT_DCSNDTA | 광고심의 확정자료 | C, R, U, D |  |
| TB_CPAD_DLBRT_EXC_CHKIEM | 광고심의 요청 점검항목 결과 | C, R, D |  |
| TB_COSY_CODE | 공통 코드 | R |  |
| TB_COSY_PSN_DEPT | 부서 | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R |  |
| TB_CPAD_CHKIEM | 심의 점검항목 | R |  |
| TB_CPAD_CHKIEM_TYPE | 심의 점검항목 유형 | R |  |
| TB_CPAD_DLBRT_EXMNT | 광고심의 검토 | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| ETC025 | CpadRequstController | CpadAcptncOpnServiceImpl | CpadAcptncOpnMapper, CpadRequstMapper | cpad/requst/CpadRequstMapper.xml |
| ETC025 | CpadRequstController | CpadAcptncOpnServiceImpl | CpadAcptncOpnMapper, CpadRequstMapper | cpad/acptnc/CpadAcptncOpnMapper.xml |
| ETC025 | CpadRequstController | CpadDscndtaPopupServiceImpl | CpadDscndtaPopupMapper | cpad/dscndta/CpadDscndtaPopupMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpad/requst/{advrtsDlbrtId} | path: advrtsDlbrtId | CpadRequstController.acptncView → CpadRequstServiceImpl → CpadRequstMapper | { cpadRequstVO } 상세 필드 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/opn | 검색 조건 쿼리 | CpadAcptncOpnController.ajaxListAll → CpadAcptncOpnServiceImpl → CpadAcptncOpnMapper, CpadRequstMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/opn/view | - | CpadAcptncOpnController.view → CpadAcptncOpnServiceImpl → CpadAcptncOpnMapper, CpadRequstMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpad/acptnc/popup/view | - | CpadAcptncController.popupView → CpadAcptncServiceImpl → CpadAcptncMapper, CpadRequstMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | ETC025 | 업무 상태(코드)에 따른 표시 분기: cpadRequstVO.stageCdId eq 'CPW_118_004'(최종완료) and cpadRequstVO.sttusCdId eq 'CPW_120_009'( 일 때 [프린트] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/requst/CpadRequstAcptncView.jsp:L89 |
| BR-002 | ETC025 | 조건부 표시: cpadRequstVO.stageCdId eq 'CPW_118_002'(검수) 일 때 [최종의견등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/requst/CpadRequstAcptncView.jsp:L93 |
| BR-003 | ETC025 | 조건부 표시: cpadRequstVO.rergistAt eq 'Y' 일 때 [재등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpad/requst/CpadRequstAcptncView.jsp:L96 |
| BR-004 | ETC025 | comSaveSub() — 점검항목 저장 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L84 |
| BR-005 | ETC025 | comDeleteSub() — 점검항목 결과 및 검수부서 삭제 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L119 |
| BR-006 | ETC025 | acptncUpdate() — 최종의견 등록 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L126 |
| BR-007 | ETC025 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L146 |
| BR-008 | ETC025 | trsmTargetArr() — 검수 담당자 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadRequstServiceImpl.java:L192 |
| BR-009 | ETC025 | trsmTargetArr() — 검수 담당자 및 의뢰자 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpadAcptncOpnServiceImpl.java:L58 |

### 6.2 입력값 검증

_해당 없음_

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 검수대상부서의 검수가 모두 완료되어야 최종의견을 등록할 수 있습니다. | alert() → Toast | cpad/requst/CpadRequstAcptncView.jsp:L289 |
| MSG-002 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-003 | 서버 | 정상적으로 처리되었습니다. (common.msg.save.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 상태 (common.sttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 검수대상부서(담당자) (cpw.cpad.acptncDeptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 광고명칭 (cpw.cpad.advrtsNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 협회심의여부 (cpw.cpad.asocDlbrtAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 의뢰자 (cpw.cpad.clientId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 심의필번호 (cpw.cpad.dlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 심의신청일 (cpw.cpad.dlbrtRqstdt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 최초사용일 및 사용기간 (cpw.cpad.frstUseDeUsgpd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 종류 (cpw.cpad.kndCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 접수번호 (cpw.cpad.rceptNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 의뢰일자 (cpw.cpad.reqestDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 광고심의요청 (cpw.cpad.requst.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 유사광고의 심의필번호 (cpw.cpad.similrAdvrtsDlbrtNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 단계 (cpw.cpad.stageCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 규격 등 실시방법 (cpw.cpad.stndrdMth) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 대상배포지역 (cpw.cpad.trgetWdtbArea) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 일반 사용자 | 관리자 | 현행 제어 위치 | 출처 |
|---|---|---|---|---|
| [프린트] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 조회 · <c:if> cpadRequstVO.stageCdId eq 'CPW_118_004'(최종완료) and | cpad/requst/CpadRequstAcptncView.jsp:L89 |
| [목록] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 조회 | cpad/requst/CpadRequstAcptncView.jsp:L91 |
| [최종의견등록] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 수정 · <c:if> cpadRequstVO.stageCdId eq 'CPW_118_002'(검수) | cpad/requst/CpadRequstAcptncView.jsp:L93 |
| [재등록] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 수정 · <c:if> cpadRequstVO.rergistAt eq 'Y' | cpad/requst/CpadRequstAcptncView.jsp:L96 |
| [추가] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cpad/requst/CpadRequstAcptncView.jsp:L148 |
| [목록 행(표 #4)] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cpad/requst/CpadRequstAcptncView.jsp:L150 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 15곳, 태그 본문 EL 직접 출력 1곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: advrtsDlbrtId, rergistAt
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
| ETC025 | /cpad/requst/acptncView.do | /cpad/requst/:advrtsDlbrtId | MainLayout | 호출 메뉴 권한 상속 | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | ETC025 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | ETC025 |  |
| 공통 | <SanctnPanel /> | c:import /sanctn/incSanctn.do | ETC025 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | ETC025 |  |
| 업무 | <CpadRequstAcptncView /> | cpad/requst/CpadRequstAcptncView.jsp | ETC025 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | ETC025 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | ETC025 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-003 | ETC025 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-004 | ETC025 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | ETC025 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| ETC025 | REQ-FN-ETC025-001 — 최종의견, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-002 — 심의필번호, 검토자, 검토일, 검토의견, 준법감시인 요약 점검표 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-003 — '목록' 목록에 규정항목, 구분, 항목명, 결과 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-004 — '목록' 목록에 구분, 제목, 부서, 등록일, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-005 — '목록' 목록에 확정자료내용, 파일첨부, 등록일, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-006 — [프린트] 기능을 제공해야 한다 — 프린트. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpad/requst/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-008 — [최종의견등록] 기능을 제공해야 한다 — 수정 화면 (/cpad/requst/acptncModify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-009 — [재등록] 기능을 제공해야 한다 — 수정 화면 (/cpad/requst/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-010 — [추가] 기능을 제공해야 한다 — 검수의견및 반영 등록팝업 (/cpad/acptnc/opn/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-011 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-BR-ETC025-014 — 업무 상태(코드)에 따른 표시 분기 조건에서만 [프린트] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpadRequstVO.stageCdId eq 'C | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-BR-ETC025-015 — 조건부 표시 조건에서만 [최종의견등록] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpadRequstVO.stageCdId eq 'CPW_118_002 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-BR-ETC025-016 — 조건부 표시 조건에서만 [재등록] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpadRequstVO.rergistAt eq 'Y'). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-SC-ETC025-017 — 버튼유형(COM_020) 권한에 따라 [프린트, 목록, 최종의견등록, 재등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC025 | REQ-FN-ETC025-018 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

