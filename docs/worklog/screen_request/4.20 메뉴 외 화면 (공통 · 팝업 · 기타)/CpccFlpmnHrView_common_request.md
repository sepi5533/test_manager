# JSP → React 전환 요구사항 정의서 — CpccFlpmnHrView (준법점검 사후관리 인사처분 상세)

> 근거: `blueit/docs/screen_analize.pdf` 4.20 메뉴 외 화면 — (2) 메뉴 미연결 업무 화면 No.34 · 구분 상세  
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
| 포함 범위 | 4.20 메뉴 외 화면 (2) 메뉴 미연결 업무 화면 No.34 — `/WEB-INF/jsp/cpcc/flpmn/CpccFlpmnHrView.jsp` 1본 |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) |
| 제외 범위 | 이 화면을 호출하는 업무 메뉴 화면 자체(각 메뉴 `*_screen_request.md`) |
| 전제 조건 | 공통 컴포넌트로 전환 시 사용하는 모든 업무 화면에 동일 적용 (사용처: 확인 필요) |
| 제약 사항 | - |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 준법점검 인사처분 징계상세구분 | 공통코드 CPW_019 — 해당없음, 기타, 5일, 10일, 15일, 20일, 25일, 1개월 외 5건 |
| 준법점검 사후관리 구분 | 공통코드 CPW_022 — 지적사항 및 처분, 인사처분 |
| 준법점검 사후관리 상태 | 공통코드 CPW_023 — 진행, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| ETC034 | 준법점검 사후관리 인사처분 상세 | CPW_010104 준법업무 점검 > 준법점검 사후관리 | /WEB-INF/jsp/cpcc/flpmn/CpccFlpmnHrView.jsp | /cpcc/flpmn/* | CpccFlpmnController.addViewReference() | 상세 | N | 유지 | 중 | 중 | 첨부파일 |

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
| /WEB-INF/jsp/cpcc/result/IncCpccResultView.jsp | 부분화면 | 6 | 하위 컴포넌트 |
| /cpcc/flpmn/dtls/list.do | 부분화면 | 2 | 하위 컴포넌트 |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [ETC034] 준법점검 사후관리 인사처분 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | ETC034 / 준법점검 사후관리 인사처분 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcc/flpmn/CpccFlpmnHrView.jsp (118 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpcc/result/IncCpccResultView.jsp, /cpcc/flpmn/dtls/list.do, /file/fileList.do |
| 진입 경로 | CpccFlpmnController.addViewReference → /cpcc/flpmn/* |
| 호출 파라미터 | flpmnId, resultId, flpmnTyCdId, dspsSn, flpmnSttusCdId, dcsnCdId, dcsnSubCdId |
| 화면 목적 | 준법점검 사후관리 인사처분 상세 — 메뉴에 직접 등록되지 않고 업무 화면에서 팝업·탭·부분화면·하위 화면으로 호출되는 준법점검 사후관리 인사처분 상세 화면이다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 준법점검 결과 / 인사처분 | page-header 기준 영역 구분 | cpcc/flpmn/CpccFlpmnHrView.jsp |
| 입력/표시 영역 — 표 #1 | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 제목, 내용, 파일첨부 | 항목 11개 | cpcc/flpmn/CpccFlpmnHrView.jsp:L30-L86 |
| 포함 영역 | /cpcc/flpmn/dtls/list.do | 서버 include 부분화면 | cpcc/flpmn/CpccFlpmnHrView.jsp:L98 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/flpmn/CpccFlpmnHrView.jsp:L80 |
| 버튼 영역 | 목록, 수정, 완료 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/flpmn/CpccFlpmnHrView.jsp:L90-L93 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사고자 | hrUserNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrUserNm} | - | 출력 · 표 #1 L30 |
| 2 | 사고자 | hrUserCd | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrUserCd} | - | 출력 · 표 #1 L30 |
| 3 | 담당부서 | hrDeptNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrDeptNm} | - | 출력 · 표 #1 L30 |
| 4 | 담당부서 | hrDeptCd | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrDeptCd} | - | 출력 · 표 #1 L30 |
| 5 | 징계일자 | dscplDe | 표시(조회) | - | - | date | ${cpccHrDspsVO.dscplDe} | - | 출력 · 표 #1 L30 |
| 6 | 확정일자 | dcsnDe | 표시(조회) | - | - | date | ${cpccHrDspsVO.dcsnDe} | - | 출력 · 표 #1 L30 |
| 7 | 징계금액 | dscplAmount | 표시(조회) | - | - | 최대 15 byte | ${cpccHrDspsVO.dscplAmount} | - | 출력 · 표 #1 L30 |
| 8 | 확정금액 | dcsnAmount | 표시(조회) | - | - | 최대 15 byte | ${cpccHrDspsVO.dcsnAmount} | - | 출력 · 표 #1 L30 |
| 9 | 징계구분 | dscplCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dscplCdNm} | - | 출력 · 표 #1 L30 |
| 10 | 징계구분 | dscplSubCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dscplSubCdNm} | - | 출력 · 표 #1 L30 |
| 11 | 확정구분 | dcsnCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dcsnCdNm} | - | 출력 · 표 #1 L30 |
| 12 | 확정구분 | dcsnSubCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dcsnSubCdNm} | - | 출력 · 표 #1 L30 |
| 13 | 징계내용 | dscplCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccHrDspsVO.dscplCn} | - | 출력 · 표 #1 L30 |
| 14 | 확정내용 | dcsnCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccHrDspsVO.dcsnCn} | - | 출력 · 표 #1 L30 |
| 15 | 제목 | hrDspsSj | 표시(조회) | - | - | 최대 500 byte | ${cpccHrDspsVO.hrDspsSj} | - | 출력 · 표 #1 L30 |
| 16 | 내용 | hrDspsCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccHrDspsVO.hrDspsCn} | - | 출력 · 표 #1 L30 |
| 17 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L30 |
| 18 | flpmnId | flpmnId | hidden | - | - | - | ${cpccHrDspsVO.flpmnId} | - | 화면 간 전달 값 · L6 |
| 19 | resultId | resultId | hidden | - | - | - | ${cpccHrDspsVO.resultId} | - | 화면 간 전달 값 · L7 |
| 20 | flpmnTyCdId | flpmnTyCdId | hidden | - | - | - | ${cpccHrDspsVO.flpmnTyCdId} | - | 화면 간 전달 값 · L9 |
| 21 | dspsSn | dspsSn | hidden | - | - | - | ${cpccHrDspsVO.dspsSn} | - | 화면 간 전달 값 · L10 |
| 22 | flpmnSttusCdId | flpmnSttusCdId | hidden | - | - | - | ${cpccHrDspsVO.flpmnSttusCdId} | - | 화면 간 전달 값 · L11 |
| 23 | dcsnDe | dcsnDe | hidden | - | - | - | ${cpccHrDspsVO.dcsnDe} | - | 화면 간 전달 값 · L13 |
| 24 | dcsnAmount | dcsnAmount | hidden | - | - | - | ${cpccHrDspsVO.dcsnAmount} | - | 화면 간 전달 값 · L14 |
| 25 | dcsnCdId | dcsnCdId | hidden | - | - | - | ${cpccHrDspsVO.dcsnCdId} | - | 화면 간 전달 값 · L15 |
| 26 | dcsnSubCdId | dcsnSubCdId | hidden | - | - | - | ${cpccHrDspsVO.dcsnSubCdId} | - | 화면 간 전달 값 · L16 |
| 27 | dcsnCn | dcsnCn | hidden | - | - | - | ${cpccHrDspsVO.dcsnCn} | - | 화면 간 전달 값 · L17 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcc/flpmn/search.do / goSrchList | 화면 내 처리 | cpcc/flpmn/CpccFlpmnHrView.jsp:L90 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcc/flpmn/modify.do / goAction | 페이지 이동(새로고침) | cpcc/flpmn/CpccFlpmnHrView.jsp:L92 |
| 3 | 완료 | click | 완료 | form submit(POST) | /cpcc/flpmn/save.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/flpmn/CpccFlpmnHrView.jsp:L93, cpcc/flpmn/CpccFlpmnHrView.jsp:L109 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccHrDspsVO.dscplSubCdId != 'CPW_019_000'}"> | 조건부 표시 — cpccHrDspsVO.dscplSubCdId != 'CPW_019_000'(해당없음) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L57 |
| JSTL <c:if> | <c:if test="${cpccHrDspsVO.dcsnCdId != '' && cpccHrDspsVO.dcsnSubCdId != 'CPW_019_000'}"> | 조건부 표시 — cpccHrDspsVO.dcsnCdId != '' && cpccHrDspsVO.dcsnSubCdId != ' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L59 |
| JSTL <c:if> | <c:if test="${cpccFlpmnVO.calBtn}"> | 조건부 표시 — cpccFlpmnVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L91 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpccHrDspsVO.dscplAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L51 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpccHrDspsVO.dcsnAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L53 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpccHrDspsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 10건 (flpmnId, resultId, flpmnTyCdId, dspsSn, flpmnSttusCdId, dcsnDe 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L80 |
| <c:import> | <c:import url="/cpcc/flpmn/dtls/list.do"> | 서버 측 부분화면 포함(부분화면) | 하위 컴포넌트 | L98 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpcc/result/IncCpccResultView.jsp" %> | 정적 include (JSP 조각) | 공통 컴포넌트/모듈 | L23 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L92 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L113 |

화면 스크립트 함수: `fn_save()` L109 — 완료

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccFlpmnList (/cpcc/flpmn/search.do) | 이동 | flpmnId, resultId, flpmnTyCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 화면 (/cpcc/flpmn/modify.do) | 이동 | flpmnId, resultId, flpmnTyCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 저장 처리 (/cpcc/flpmn/save.do) | 처리 | flpmnId, resultId, flpmnTyCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CpccFlpmnDtlsList (/cpcc/flpmn/dtls/list.do) | 포함 | c:param | 서버 include(c:import) | React: 하위 컴포넌트 |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-ETC034-001 | FN | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 중 | ② 표 #1, ③ |
| REQ-FN-ETC034-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/flpmn/search.do). | 유지 | 중 | ④-1 |
| REQ-FN-ETC034-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/flpmn/modify.do). | 유지 | 중 | ④-2 |
| REQ-FN-ETC034-004 | FN | [완료] 기능을 제공해야 한다 — 완료 (/cpcc/flpmn/save.do). | 유지 | 중 | ④-3 |
| REQ-UI-ETC034-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-ETC034-006 | DT | 화면에서 사용하는 서버 요청 4건(/cpcc/flpmn/*, /cpcc/flpmn/modify.do, /cpcc/flpmn/save.do, /cpcc/flpmn/search.do)을 REST API로 제공한다. | 신규 | 중 | 4.1, 4.2 |
| REQ-BR-ETC034-007 | BR | 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpccFlpmnVO.calBtn). | 유지 | 중 | ④-2, ⑤, 6.1 |
| REQ-SC-ETC034-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 수정, 완료] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 중 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | ETC034 | /cpcc/flpmn/* | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpccFlpmnAdmView, CpccFlpmnHrView | CpccFlpmnController | 처리(*) |
| 2 | ETC034 | /cpcc/flpmn/dtls/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccFlpmnDtlsController.list (GenericController) | 목록 조회 |
| 3 | ETC034 | /cpcc/flpmn/modify.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView | CpccFlpmnController.modify (GenericController) | 수정 화면 |
| 4 | ETC034 | /cpcc/flpmn/save.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | redirect / ModelAndView | CpccFlpmnController.save (GenericController) | 저장 처리 |
| 5 | ETC034 | /cpcc/flpmn/search.do | POST | 스크립트 처리 | - | ModelAndView → CpccFlpmnList | CpccFlpmnController.search (GenericController) | 목록 조회 |
| 6 | ETC034 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| ETC034 | cpccFlpmnVO, cpccHrDspsVO | /api/cpcc/flpmn/{flpmnId} | GET | path: flpmnId | { cpccHrDspsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| ETC034 | /cpcc/flpmn/save.do | /api/cpcc/flpmn/{flpmnId} | PUT | CpccFlpmnHrViewReq(JSON) | { flpmnId } | - | 백엔드팀(미정) | 미개발 |
| ETC034 | /cpcc/flpmn/search.do | /api/cpcc/flpmn/search | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_019 | 준법점검 인사처분 징계상세구분 | JSP/JS에 코드값 하드코딩(CPW_019_000 등) | /api/codes/CPW_019 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| CPW_022 | 준법점검 사후관리 구분 | JSP/JS에 코드값 하드코딩(CPW_022_002 등) | /api/codes/CPW_022 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| CPW_023 | 준법점검 사후관리 상태 | JSP/JS에 코드값 하드코딩(CPW_023_002 등) | /api/codes/CPW_023 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| ETC034 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

| 테이블 | 설명 | ETC034 | 비고 |
|---|---|---|---|
| TB_CPCC_RESULT | 준법점검 결과 | C, R, U, D |  |
| TB_CPCC_RESULT_ADM_DSPS | 준법점검 결과 행정처분 | C, R, U, D |  |
| TB_CPCC_RESULT_ADM_EXPLN | 준법점검 결과 행정처분 소명 | C, R, U |  |
| TB_CPCC_RESULT_DEPT | 준법점검 결과 점검부서 | C, R, D |  |
| TB_CPCC_RESULT_DOC_MAPNG | 준법점검 결과 관련문서 매핑 | C, R, D |  |
| TB_CPCC_RESULT_FLPMN | 준법점검 결과 사후관리 | C, R, U |  |
| TB_CPCC_RESULT_HR_DSPS | 준법점검 결과 인사처분 | C, R, U, D |  |
| TB_CPCC_RESULT_USER | 준법점검 결과 점검인 | C, R, D |  |
| TB_COCM_GWDOC | 그룹웨어 문서 | R |  |
| TB_COSY_CODE | 공통 코드 | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R |  |
| TB_COSY_PSN_USER | 사용자 | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R |  |
| TB_CPCC_PLAN | 준법점검 계획 | R |  |
| TB_CPCC_RESULT_FLPMN_DTLS | 준법점검 결과 사후관리 상세 | R |  |
| TB_CPCC_RESULT_PNTT | 준법점검 결과 지적사항 | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| ETC034 | CpccFlpmnController | CpccFlpmnServiceImpl | CpccFlpmnMapper | cpcc/flpmn/CpccFlpmnMapper.xml |
| ETC034 | CpccFlpmnController | CpccAdmExplnServiceImpl | CpccAdmExplnMapper, CpccAdmDspsMapper, CpccResultMapper | cpcc/expln/CpccAdmExplnMapper.xml |
| ETC034 | CpccFlpmnController | CpccResultServiceImpl | CpccResultMapper, CpccHrDspsMapper, CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| ETC034 | CpccFlpmnController | CpccResultServiceImpl | CpccResultMapper, CpccHrDspsMapper, CpccAdmDspsMapper | cpcc/result/CpccResultMapper.xml |
| ETC034 | CpccFlpmnController | CpccResultServiceImpl | CpccResultMapper, CpccHrDspsMapper, CpccAdmDspsMapper | cpcc/result/CpccHrDspsMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcc/flpmn/{flpmnId} | path: flpmnId | CpccFlpmnController.addViewReference → CpccFlpmnServiceImpl → CpccFlpmnMapper | { cpccHrDspsVO } 상세 필드 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/flpmn/{flpmnId} | CpccFlpmnHrViewReq(JSON) | CpccFlpmnController.save → CpccFlpmnServiceImpl → CpccFlpmnMapper | { flpmnId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/flpmn/search | - | CpccFlpmnController.search → CpccFlpmnServiceImpl → CpccFlpmnMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | ETC034 | 조건부 표시: cpccFlpmnVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/flpmn/CpccFlpmnHrView.jsp:L92 |
| BR-002 | ETC034 | updateConfm() — 승인정보 수정 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccAdmExplnServiceImpl.java:L43 |
| BR-003 | ETC034 | trsmSend() — 알림 전송 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccAdmExplnServiceImpl.java:L57 |
| BR-004 | ETC034 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccAdmExplnServiceImpl.java:L90 |
| BR-005 | ETC034 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccHrDspsServiceImpl.java:L27 |
| BR-006 | ETC034 | updateDscn() — 인사처분 확정 내용 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccHrDspsServiceImpl.java:L38 |
| BR-007 | ETC034 | listUser() — 점검인 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L44 |
| BR-008 | ETC034 | listDept() — 점검부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L50 |
| BR-009 | ETC034 | docList() — 관련문서(그룹웨어) 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L56 |
| BR-010 | ETC034 | mainList() — 메인화면 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L62 |
| BR-011 | ETC034 | comSave() — comSave [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L104 |
| BR-012 | ETC034 | comSaveDoc() — 관련문서 등록/삭제 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L134 |
| BR-013 | ETC034 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L153 |

### 6.2 입력값 검증

_해당 없음_

### 6.3 메시지 목록

_해당 없음_

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 일반 사용자 | 관리자 | 현행 제어 위치 | 출처 |
|---|---|---|---|---|
| [목록] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 조회 | cpcc/flpmn/CpccFlpmnHrView.jsp:L90 |
| [수정] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 수정 · <c:if> cpccFlpmnVO.calBtn | cpcc/flpmn/CpccFlpmnHrView.jsp:L92 |
| [완료] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 저장 | cpcc/flpmn/CpccFlpmnHrView.jsp:L93 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 11곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: dcsnAmount, dcsnCdId, dcsnCn, dcsnDe, dcsnSubCdId, dspsSn, flpmnId, flpmnSttusCdId, flpmnTyCdId, resultId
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
| ETC034 | /cpcc/flpmn/* | /cpcc/flpmn/:flpmnId | MainLayout | 호출 메뉴 권한 상속 | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <ConfirmModal /> | confirm() | ETC034 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | ETC034 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | ETC034 |  |
| 업무 | <CpccFlpmnHrView /> | cpcc/flpmn/CpccFlpmnHrView.jsp | ETC034 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | ETC034 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | ETC034 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | ETC034 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| ETC034 | REQ-FN-ETC034-001 — 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC034 | REQ-FN-ETC034-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/flpmn/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC034 | REQ-FN-ETC034-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/flpmn/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC034 | REQ-FN-ETC034-004 — [완료] 기능을 제공해야 한다 — 완료 (/cpcc/flpmn/save.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC034 | REQ-BR-ETC034-007 — 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (cpccFlpmnVO.calBtn). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC034 | REQ-SC-ETC034-008 — 버튼유형(COM_020) 권한에 따라 [목록, 수정, 완료] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

