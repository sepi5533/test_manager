# JSP → React 전환 요구사항 정의서 — CPW_070602 설문 계획

> 근거: `blueit/docs/screen_analize.pdf` 4.9 준법활동 관리(관리부서) No.89 · 메뉴 ID CPW_070602 · 진입 URL `/cobz/qustnrplan/list.do`  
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
| 포함 범위 | CPW_070602 메뉴(준법활동 관리 > 설문 관리 > 설문 계획) 화면 JSP 3본: QustnrPlanList, QustnrPlanRegist, QustnrPlanView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[6단계] | 공통코드 COM_024 — 작성, 회수, 진행, 반려, 제출중, 완료 |
| 질문종류 | 공통코드 COM_905 — 공통, 교육, 평가, 복지 |
| 대상 구분 | 공통코드 COM_908 — 전사, 대상부서, 대상자, 직급, 업무담당자 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_070602_01 | 설문 계획 목록 | 준법활동 관리 > 설문 관리 > 설문 계획 | /WEB-INF/jsp/cobz/qustnr/QustnrPlanList.jsp | /cobz/qustnrplan/list.do, /cobz/qustnrplan/search.do | QustnrPlanController.list(), QustnrPlanController.search() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_070602_02 | 설문 계획 등록/수정 | 준법활동 관리 > 설문 관리 > 설문 계획 | /WEB-INF/jsp/cobz/qustnr/QustnrPlanRegist.jsp | /cobz/qustnrplan/regist.do, /cobz/qustnrplan/modify.do | QustnrPlanController.regist(), QustnrPlanController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPW_070602_03 | 설문 계획 상세 | 준법활동 관리 > 설문 관리 > 설문 계획 | /WEB-INF/jsp/cobz/qustnr/QustnrPlanView.jsp | /cobz/qustnrplan/view.do | QustnrPlanController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |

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
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctnLine.do | 결재선 지정 영역 | 53 | <SanctnLine /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | 88 | <SanctnPanel /> |

## 3. 화면 상세 분석

### 3.1 [CPW_070602_01] 설문 계획 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070602_01 / 설문 계획 목록 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrPlanList.jsp (97 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cobz/qustnrplan/list.do); QustnrPlanController.list → /cobz/qustnrplan/list.do; QustnrPlanController.search → /cobz/qustnrplan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 설문 계획 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 상태, 조회 버튼 | 검색 조건 3개 · 조회 시 goAction/ajax 호출 | cobz/qustnr/QustnrPlanList.jsp:L8-L35 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(5개 컬럼), 페이징 | 행 클릭: fn_view('${fn:escapeXml(r.planId)}'); | cobz/qustnr/QustnrPlanList.jsp:L42-L85 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cobz/qustnr/QustnrPlanList.jsp:L86 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrPlanList.jsp:L30-L37 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${qustnrPlanVO.srchSttusCdId} | 공통코드 COM_024(업무상태[6단계]) | 검색 조건 · L14 |
| 2 | 상태 | srchTy | 선택(콤보) | N | 제목 | - | ${qustnrPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L17 |
| 3 | 상태 | srchWrd | 텍스트 | N | - | - | ${qustnrPlanVO.srchWrd} | - | 검색 조건 · L27 |
| 4 | 설문종류 | qustnrKndCdNm | 출력(그리드) | - | - | - | ${list[].qustnrKndCdNm} | - | 목록 표 #1 L42 · 정렬키 QUSTNR_KND_CD_ID |
| 5 | 대상 구분 | targetSeNm | 출력(그리드) | - | - | - | ${list[].targetSeNm} | - | 목록 표 #1 L42 · 정렬키 TARGET_SE |
| 6 | 제목 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L42 · 정렬키 PLAN_SJ |
| 7 | 제출 기간 | submitBgnde | 출력(그리드) | - | - | - | ${list[].submitBgnde} | - | 목록 표 #1 L42 · 정렬키 SUBMIT_BGNDE,SUBMIT_ENDDE |
| 8 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L42 · 정렬키 STTUS_CD_ID |
| 9 | planId | planId | hidden | - | - | - | ${qustnrPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cobz/qustnrplan/search.do / goAction | 페이지 새로고침(목록 재조회) | cobz/qustnr/QustnrPlanList.jsp:L30 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/qustnrplan/regist.do / goAction | 페이지 이동(새로고침) | cobz/qustnr/QustnrPlanList.jsp:L37 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cobz/qustnrplan/view.do / fn_view | 페이지 이동(새로고침) | cobz/qustnr/QustnrPlanList.jsp:L42 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L64 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 1건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L14 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="qustnrPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_024"> | 공통코드 COM_024(업무상태[6단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_024" /> + /api/codes/COM_024 | L14 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L30 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L86 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L56 |

화면 스크립트 함수: `fn_view()` L92

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| QustnrPlanList (/cobz/qustnrplan/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrPlanRegist (/cobz/qustnrplan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrPlanView (/cobz/qustnrplan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070602_01-001 | FN | 검색 조건(상태)으로 설문 계획 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_070602_01-002 | FN | '검색 결과 총 n 건' 목록에 설문종류, 대상 구분, 제목, 제출 기간, 상태 컬럼을 표시해야 한다 (정렬: 설문종류, 대상 구분, 제목, 제출 기간, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070602_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrplan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070602_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrplan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070602_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_070602_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_070602_01-007 | DT | 화면에서 사용하는 서버 요청 4건(/cobz/qustnrplan/list.do, /cobz/qustnrplan/search.do, /cobz/qustnrplan/regist.do, /cobz/qustnrplan/view.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_070602_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_070602_02] 설문 계획 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070602_02 / 설문 계획 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrPlanRegist.jsp (504 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do, /sanctn/incSanctnLine.do |
| 진입 경로 | QustnrPlanController.regist → /cobz/qustnrplan/regist.do; QustnrPlanController.modify → /cobz/qustnrplan/modify.do |
| 호출 파라미터 | planId, sttusCdId |
| 화면 목적 | 관리부서 담당자가 설문 계획 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 설문 계획 정보 / 설문지 질문 목록 / 설문 계획 대상부서 정보 / 설문 계획 대상자 정보 | page-header 기준 영역 구분 | cobz/qustnr/QustnrPlanRegist.jsp |
| 입력/표시 영역 — 표 #1 | 설문종류, 제목, 대상 구분, 제출 기간, 직급, 업무담당자, 내용, 파일첨부 | 항목 8개 · 필수 6개 | cobz/qustnr/QustnrPlanRegist.jsp:L25-L83 |
| 목록 영역 — 표 #2 | 그리드(5개 컬럼) | 데이터: ${qlist} | cobz/qustnr/QustnrPlanRegist.jsp:L98-L126 |
| 목록 영역 — 표 #3 | 그리드(1개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/qustnr/QustnrPlanRegist.jsp:L142-L158 |
| 목록 영역 — 표 #4 | 그리드(3개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/qustnr/QustnrPlanRegist.jsp:L173-L188 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cobz/qustnr/QustnrPlanRegist.jsp:L77 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 지정 영역 | cobz/qustnr/QustnrPlanRegist.jsp:L14 |
| 버튼 영역 | 미리보기, 추가, 삭제, 엑셀업로드, 목록, 저장, 결재요청 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrPlanRegist.jsp:L94-L195 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 설문종류 | qustnrKndCdId | 선택(콤보) | Y | - | - | ${qustnrPlanVO.qustnrKndCdId} | 공통코드 COM_905(질문종류) | 입력 · 표 #1 L25 |
| 2 | 제목 | planSj | 텍스트 | Y | - | 최대 500 byte | ${qustnrPlanVO.planSj} | - | 입력 · 표 #1 L25 |
| 3 | 대상 구분 | targetSe | 라디오 | Y | - | - | ${qustnrPlanVO.targetSe} | 공통코드 COM_908(대상 구분) | 입력 · 표 #1 L25 |
| 4 | 제출 기간 | submitBgnde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${qustnrPlanVO.submitBgnde} | - | 입력 · 표 #1 L25 |
| 5 | 제출 기간 | submitEndde | 날짜(달력) | Y | - | YYYY-MM-DD, date | ${qustnrPlanVO.submitEndde} | - | 입력 · 표 #1 L25 |
| 6 | 직급 | clsfIdArr | 다중선택 | Y | - | - | ${qustnrPlanVO.clsfIdArr} | 코드조회: clsfList | 입력 · 표 #1 L25 |
| 7 | 업무담당자 | targetSeJobChrgCdIdArr | 다중선택 | Y | - | - | ${qustnrPlanVO.targetSeJobChrgCdIdArr} | 코드조회: chrgCodeList | 입력 · 표 #1 L25 |
| 8 | 내용 | planCn | 장문(textarea) | N | - | 최대 4000 byte | ${qustnrPlanVO.planCn} | - | 입력 · 표 #1 L25 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L25 |
| 10 | 번호 | qestnSnArr | 출력(그리드) · 텍스트 | - | - | - | ${qlist[].qestnSnArr} | - | 목록 표 #2 L98 |
| 11 | 질문종류 | qestnKndCdNm | 출력(그리드) | - | - | - | ${qlist[].qestnKndCdNm} | - | 목록 표 #2 L98 |
| 12 | 질문명 | qestnNm | 출력(그리드) | - | - | - | ${qlist[].qestnNm} | - | 목록 표 #2 L98 |
| 13 | 답변타입 | answerTyCdNm | 출력(그리드) | - | - | - | ${qlist[].answerTyCdNm} | - | 목록 표 #2 L98 |
| 14 | 삭제 | qestnId | 출력(그리드) | - | - | - | ${qlist[].qestnId} | - | 목록 표 #2 L98 |
| 15 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L142 |
| 16 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L173 |
| 17 | 인원 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L173 |
| 18 | 대상자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L173 |
| 19 | planId | planId | hidden | - | - | - | ${qustnrPlanVO.planId} | - | 화면 간 전달 값 · L10 |
| 20 | sttusCdId | sttusCdId | hidden | - | - | - | ${qustnrPlanVO.sttusCdId} | - | 화면 간 전달 값 · L11 |
| 21 | qestnIdArr | qestnIdArr | hidden | - | - | - | ${qustnrPlanVO.qestnIdArr} | - | 화면 간 전달 값 · L117 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 미리보기 | click | 미리보기 | 팝업(window.open) | /cobz/qustnrqestn/preview.do / fn_preview | 팝업 표시 → 선택 값 콜백 반영 | cobz/qustnr/QustnrPlanRegist.jsp:L94, cobz/qustnr/QustnrPlanRegist.jsp:L487 |
| 2 | 추가 | click | 질문 멀티 선택 팝업 | 팝업(window.open) | /cobz/qustnrqestn/popup/list.do / fn_goFindQestnPopup | 팝업 표시 → 선택 값 콜백 반영 | cobz/qustnr/QustnrPlanRegist.jsp:L95, cobz/qustnr/QustnrPlanRegist.jsp:L325 |
| 3 | 삭제 | click | 삭제 | 스크립트 처리 | fn_delRow | 화면 내 처리 | cobz/qustnr/QustnrPlanRegist.jsp:L122, cobz/qustnr/QustnrPlanRegist.jsp:L370 |
| 4 | 추가 | click | 추가 | 팝업(window.open) | goFindDeptPopup | 팝업 표시 → 선택 값 콜백 반영 | cobz/qustnr/QustnrPlanRegist.jsp:L138 |
| 5 | 엑셀업로드 | click | 엑셀업로드 | 스크립트 처리 | goDeptExcelUp | 화면 내 처리 | cobz/qustnr/QustnrPlanRegist.jsp:L139 |
| 6 | 추가 | click | 추가 | 팝업(window.open) | goFindUserPopup | 팝업 표시 → 선택 값 콜백 반영 | cobz/qustnr/QustnrPlanRegist.jsp:L169 |
| 7 | 엑셀업로드 | click | 엑셀업로드 | 스크립트 처리 | goUserExcelUp | 화면 내 처리 | cobz/qustnr/QustnrPlanRegist.jsp:L170 |
| 8 | 목록 | click | 목록 조회 | form submit(POST) | /cobz/qustnrplan/list.do / goAction | 페이지 새로고침(목록 재조회) | cobz/qustnr/QustnrPlanRegist.jsp:L192 |
| 9 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cobz/qustnrplan/insert.do, /cobz/qustnrplan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrPlanRegist.jsp:L193, cobz/qustnr/QustnrPlanRegist.jsp:L258 |
| 10 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /cobz/qustnrplan/insert.do, /cobz/qustnrplan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrPlanRegist.jsp:L194, cobz/qustnr/QustnrPlanRegist.jsp:L258 |
| 11 | 삭제 | click | 삭제 처리 | form submit(POST) | /cobz/qustnrplan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrPlanRegist.jsp:L195 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty qustnrPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty qustnrPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${!empty qustnrPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — !empty qustnrPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L195 |
| JSTL <c:forEach> | <c:forEach items="${qlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L115 |
| JSTL <c:forEach> | <c:forEach items="${qlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L421 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L438 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L463 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| EL 함수 fn:escapeXml() | ${fn:escapeXml(...) (외 동일 6건) | EL 함수로 문자열/값 가공 | JS 유틸 함수로 대체 | L35 |
| <spring:message> | 다국어 메시지 키 46건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="qustnrPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 3건 (planId, sttusCdId, qestnIdArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="qustnrKndCdId" queryKey="selectCodeList" paramVal="COM_905"> | 공통코드 COM_905(질문종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_905" /> + /api/codes/COM_905 | L35 |
| 커스텀 태그 <ct:comm> | <ct:comm id="targetSe" queryKey="selectCodeList" paramVal="COM_908"> | 공통코드 COM_908(대상 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_908" /> + /api/codes/COM_908 | L45 |
| 커스텀 태그 <ct:comm> | <ct:comm id="clsfIdArr" queryKey="com.tyli.cpms.cocm.com.CommonMapper.clsfList" paramVal=" | 코드 조회 콤보 | <CodeSelect query="clsfList" /> + 코드성 조회 API | L58 |
| 커스텀 태그 <ct:comm> | <ct:comm id="targetSeJobChrgCdIdArr" queryKey="com.tyli.cpms.cobz.jobchrg.JobChrgMapper.ch | 코드 조회 콤보 | <CodeSelect query="chrgCodeList" /> + 코드성 조회 API | L66 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 지정 영역) | <SanctnLine /> | L14 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L77 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="qustnrPlanVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(qustnrPlanVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L226 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | Zebra Datepicker(zebra_datepicker.js) | 공통 <DatePicker /> 컴포넌트 | L50 |
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L192 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> | L138 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L328 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L77 |
| 조회 결과 없음 표시 | 인라인 <script> 함수 | Common.jsp callEmptyData() | <EmptyState /> | L376 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L263 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L227 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L268 |

화면 스크립트 함수: `fn_save()` L258, `fn_goFindQestnPopup()` L325 — 질문 멀티 선택 팝업, `fn_setQestnInfo()` L332 — 질문 선택, `fn_delRow()` L370 — 삭제, `fn_changeTarget()` L380, `fn_setQestnInfoArray()` L418 — 질문 정보 Array fn_setQestnInfo에 전달, `fn_setDeptInfoArray()` L435 — 대상부서 정보 Array fn_setDeptInfo에 전달, `fn_setDeptInfo()` L452 — 부서 멀티 선택, `fn_setUserInfoArray()` L460 — 대상자 정보 Array fn_setUserInfo에 전달, `fn_setUserInfo()` L479 — 사용자 정보 추가, `fn_preview()` L487 — 미리보기

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| QustnrQestnPreview (/cobz/qustnrqestn/preview.do) | 호출 | planId, sttusCdId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| QustnrQestnPopupList (/cobz/qustnrqestn/popup/list.do) | 호출 | planId, sttusCdId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| goFindDeptPopup | 호출 | 'M', 'fn_setDeptInfo', 'temp' | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| goFindUserPopup | 호출 | 'M', 'fn_setUserInfo', 'temp' | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| QustnrPlanList (/cobz/qustnrplan/list.do) | 이동 | planId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cobz/qustnrplan/insert.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cobz/qustnrplan/update.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cobz/qustnrplan/delete.do) | 처리 | planId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /file/fileUpload.do (/file/fileUpload.do) | 포함 | c:param | 서버 include(c:import) | React: <FileUpload /> |
| IncSanctnLine, IncSanctnLineBase (/sanctn/incSanctnLine.do) | 포함 | c:param | 서버 include(c:import) | React: <SanctnLine /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070602_02-001 | FN | 설문종류, 제목, 대상 구분, 제출 기간, 직급, 업무담당자, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 설문종류, 제목, 대상 구분, 제출 기간, 직급, 업무담당자). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070602_02-002 | FN | '목록' 목록에 번호, 질문종류, 질문명, 답변타입, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070602_02-003 | FN | '목록' 목록에 부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070602_02-004 | FN | '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070602_02-005 | FN | [미리보기] 기능을 제공해야 한다 — 미리보기 (/cobz/qustnrqestn/preview.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070602_02-006 | FN | [추가] 기능을 제공해야 한다 — 질문 멀티 선택 팝업 (/cobz/qustnrqestn/popup/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070602_02-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제. | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070602_02-008 | FN | [추가] 기능을 제공해야 한다 — 추가. | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070602_02-009 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 유지 | 상 | ④-5 |
| REQ-FN-CPW_070602_02-010 | FN | [추가] 기능을 제공해야 한다 — 추가. | 유지 | 상 | ④-6 |
| REQ-FN-CPW_070602_02-011 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 유지 | 상 | ④-7 |
| REQ-FN-CPW_070602_02-012 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrplan/list.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPW_070602_02-013 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/qustnrplan/insert.do, /cobz/qustnrplan/update.do). | 유지 | 상 | ④-9 |
| REQ-FN-CPW_070602_02-014 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/qustnrplan/insert.do, /cobz/qustnrplan/update.do). | 유지 | 상 | ④-10 |
| REQ-FN-CPW_070602_02-015 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/qustnrplan/delete.do). | 유지 | 상 | ④-11 |
| REQ-UI-CPW_070602_02-016 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070602_02-017 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070602_02-018 | DT | 화면에서 사용하는 서버 요청 8건(/cobz/qustnrplan/regist.do, /cobz/qustnrplan/modify.do, /cobz/qustnrplan/delete.do, /cobz/qustnrplan/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070602_02-019 | BR | 데이터 존재 여부에 따른 표시 조건에서만 [삭제] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (!empty qustnrPlanVO.planId). | 유지 | 상 | ④-11, ⑤, 6.1 |
| REQ-BR-CPW_070602_02-020 | BR | 필수 항목(설문종류, 제목, 대상 구분, 제출 기간, 직급, 업무담당자) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_070602_02-021 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_070602_02-022 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [CPW_070602_03] 설문 계획 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_070602_03 / 설문 계획 상세 |
| JSP 경로 | /WEB-INF/jsp/cobz/qustnr/QustnrPlanView.jsp (242 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do, /sanctn/incSanctn.do |
| 진입 경로 | QustnrPlanController.view → /cobz/qustnrplan/view.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 설문 계획 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) | 설문지 질문 목록 / 설문 계획 대상부서 정보 (총 n 건) / 설문 계획 대상자 정보 (총 n 건) | page-header 기준 영역 구분 | cobz/qustnr/QustnrPlanView.jsp |
| 입력/표시 영역 — 표 #1 | 설문종류, 제목, 대상 구분, 제출 기간, 상태, 직급, 업무담당자, 내용, 파일첨부 | 항목 9개 · 필수 2개 | cobz/qustnr/QustnrPlanView.jsp:L13-L70 |
| 목록 영역 — 표 #2 | 그리드(4개 컬럼) | 데이터: ${qlist} | cobz/qustnr/QustnrPlanView.jsp:L80-L107 |
| 목록 영역 — 표 #3 | 그리드(1개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/qustnr/QustnrPlanView.jsp:L115-L131 |
| 목록 영역 — 표 #4 | 그리드(3개 컬럼) | 데이터: 스크립트(jQuery)로 동적 행 생성 | cobz/qustnr/QustnrPlanView.jsp:L140-L156 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cobz/qustnr/QustnrPlanView.jsp:L64 |
| 포함 영역 | /sanctn/incSanctn.do | 결재 정보·결재 처리 영역 | cobz/qustnr/QustnrPlanView.jsp:L8 |
| 버튼 영역 | 미리보기, 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cobz/qustnr/QustnrPlanView.jsp:L77-L164 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 설문종류 | qustnrKndCdNm | 표시(조회) | - | - | - | ${qustnrPlanVO.qustnrKndCdNm} | - | 출력 · 표 #1 L13 |
| 2 | 제목 | planSj | 표시(조회) | - | - | 최대 500 byte | ${qustnrPlanVO.planSj} | - | 출력 · 표 #1 L13 |
| 3 | 대상 구분 | targetSeNm | 표시(조회) | - | - | - | ${qustnrPlanVO.targetSeNm} | - | 출력 · 표 #1 L13 |
| 4 | 제출 기간 | submitBgnde | 표시(조회) | - | - | date | ${qustnrPlanVO.submitBgnde} | - | 출력 · 표 #1 L13 |
| 5 | 제출 기간 | submitEndde | 표시(조회) | - | - | date | ${qustnrPlanVO.submitEndde} | - | 출력 · 표 #1 L13 |
| 6 | 상태 | sttusCdNm | 표시(조회) | - | - | - | ${qustnrPlanVO.sttusCdNm} | - | 출력 · 표 #1 L13 |
| 7 | 직급 | clsfNmStr | 표시(조회) | - | - | - | ${qustnrPlanVO.clsfNmStr} | - | 출력 · 표 #1 L13 |
| 8 | 업무담당자 | targetSeJobChrgCdNmStr | 표시(조회) | - | - | - | ${qustnrPlanVO.targetSeJobChrgCdNmStr} | - | 출력 · 표 #1 L13 |
| 9 | 내용 | planCn | 장문(textarea) | - | - | 최대 4000 byte | ${qustnrPlanVO.planCn} | - | 출력 · 표 #1 L13 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L13 |
| 11 | 번호 | qestnSn | 출력(그리드) | - | - | - | ${qlist[].qestnSn} | - | 목록 표 #2 L80 |
| 12 | 질문종류 | qestnKndCdNm | 출력(그리드) | - | - | - | ${qlist[].qestnKndCdNm} | - | 목록 표 #2 L80 |
| 13 | 질문명 | qestnNm | 출력(그리드) | - | - | - | ${qlist[].qestnNm} | - | 목록 표 #2 L80 |
| 14 | 답변타입 | answerTyCdNm | 출력(그리드) | - | - | - | ${qlist[].answerTyCdNm} | - | 목록 표 #2 L80 |
| 15 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L115 |
| 16 | 부서 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L140 |
| 17 | 인원 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L140 |
| 18 | 대상자 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L140 |
| 19 | planId | planId | hidden | - | - | - | ${qustnrPlanVO.planId} | - | 화면 간 전달 값 · L6 |
| 20 | qestnIdArr | qestnIdArr | hidden | - | - | - | ${qustnrPlanVO.qestnIdArr} | - | 화면 간 전달 값 · L98 |
| 21 | qestnSnArr_${r.qestnId} | qestnSnArr_${r.qestnId} | hidden | - | - | - | ${qustnrPlanVO.qestnSnArr_${r.qestnId}} | - | 화면 간 전달 값 · L99 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 미리보기 | click | 미리보기 | 팝업(window.open) | /cobz/qustnrqestn/preview.do / fn_preview | 팝업 표시 → 선택 값 콜백 반영 | cobz/qustnr/QustnrPlanView.jsp:L77, cobz/qustnr/QustnrPlanView.jsp:L235 |
| 2 | 목록 | click | 목록 조회 | 스크립트 처리 | /cobz/qustnrplan/search.do / goSrchList | 화면 내 처리 | cobz/qustnr/QustnrPlanView.jsp:L160 |
| 3 | 신규등록 | click | 등록 화면 | form submit(POST) | /cobz/qustnrplan/regist.do / goAction | 페이지 이동(새로고침) | cobz/qustnr/QustnrPlanView.jsp:L161 |
| 4 | 수정 | click | 수정 화면 | form submit(POST) | /cobz/qustnrplan/modify.do / goAction | 페이지 이동(새로고침) | cobz/qustnr/QustnrPlanView.jsp:L163 |
| 5 | 삭제 | click | 삭제 처리 | form submit(POST) | /cobz/qustnrplan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cobz/qustnr/QustnrPlanView.jsp:L164 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${qustnrPlanVO.calBtn == true}"> | 조건부 표시 — qustnrPlanVO.calBtn == true | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L162 |
| JSTL <c:forEach> | <c:forEach items="${qlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L96 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L196 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L212 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="qustnrPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 3건 (planId, qestnIdArr, qestnSnArr_${r.qestnId}) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(결재 정보·결재 처리 영역) | <SanctnPanel /> | L8 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L64 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L185 |
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L161 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L239 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L188 |

화면 스크립트 함수: `fn_preview()` L235 — 미리보기

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| QustnrQestnPreview (/cobz/qustnrqestn/preview.do) | 호출 | planId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| QustnrPlanList (/cobz/qustnrplan/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrPlanRegist (/cobz/qustnrplan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| QustnrPlanRegist (/cobz/qustnrplan/modify.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cobz/qustnrplan/delete.do) | 처리 | planId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /file/fileList.do (/file/fileList.do) | 포함 | c:param | 서버 include(c:import) | React: <FileList /> |
| IncSanctn, IncSanctnBase (/sanctn/incSanctn.do) | 포함 | c:param | 서버 include(c:import) | React: <SanctnPanel /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_070602_03-001 | FN | 설문종류, 제목, 대상 구분, 제출 기간, 상태, 직급, 업무담당자, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 직급, 업무담당자). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_070602_03-002 | FN | '목록' 목록에 번호, 질문종류, 질문명, 답변타입 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPW_070602_03-003 | FN | '목록' 목록에 부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPW_070602_03-004 | FN | '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPW_070602_03-005 | FN | [미리보기] 기능을 제공해야 한다 — 미리보기 (/cobz/qustnrqestn/preview.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_070602_03-006 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrplan/search.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_070602_03-007 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrplan/regist.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_070602_03-008 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/qustnrplan/modify.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_070602_03-009 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/qustnrplan/delete.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_070602_03-010 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-UI-CPW_070602_03-011 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_070602_03-012 | DT | 화면에서 사용하는 서버 요청 6건(/cobz/qustnrplan/view.do, /cobz/qustnrplan/delete.do, /cobz/qustnrplan/modify.do, /cobz/qustnrplan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_070602_03-013 | BR | 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (qustnrPlanVO.calBtn == true). | 유지 | 상 | ④-4, ⑤, 6.1 |
| REQ-SC-CPW_070602_03-014 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_070602_01 | /cobz/qustnrplan/list.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → QustnrPlanList | QustnrPlanController.list (GenericController) | 목록 조회 |
| 2 | CPW_070602_01 | /cobz/qustnrplan/search.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → QustnrPlanList | QustnrPlanController.search (GenericController) | 목록 조회 |
| 3 | CPW_070602_01 | /cobz/qustnrplan/regist.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → QustnrPlanRegist | QustnrPlanController.regist (GenericController) | 등록 화면 |
| 4 | CPW_070602_01 | /cobz/qustnrplan/view.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd | ModelAndView → QustnrPlanView | QustnrPlanController.view (GenericController) | 상세 조회 |
| 5 | CPW_070602_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPW_070602_02 | /cobz/qustnrplan/regist.do | POST | 화면 진입(GET/POST) | qustnrKndCdId, planSj, targetSe, submitBgnde, submitEndde, clsfIdArr, targetSeJobChrgCdIdArr, planCn 외 1 | ModelAndView → QustnrPlanRegist | QustnrPlanController.regist (GenericController) | 등록 화면 |
| 7 | CPW_070602_02 | /cobz/qustnrplan/modify.do | POST | 화면 진입(GET/POST) | qustnrKndCdId, planSj, targetSe, submitBgnde, submitEndde, clsfIdArr, targetSeJobChrgCdIdArr, planCn 외 1 | ModelAndView → QustnrPlanRegist | QustnrPlanController.modify (GenericController) | 수정 화면 |
| 8 | CPW_070602_02 | /cobz/qustnrplan/delete.do | POST | form submit(POST) | qustnrKndCdId, planSj, targetSe, submitBgnde, submitEndde, clsfIdArr, targetSeJobChrgCdIdArr, planCn 외 1 | redirect / ModelAndView | QustnrPlanController.delete (GenericController) | 삭제 처리 |
| 9 | CPW_070602_02 | /cobz/qustnrplan/insert.do | POST | form submit(POST) | qustnrKndCdId, planSj, targetSe, submitBgnde, submitEndde, clsfIdArr, targetSeJobChrgCdIdArr, planCn 외 1 | redirect / ModelAndView | QustnrPlanController.insert (GenericController) | 등록 처리 |
| 10 | CPW_070602_02 | /cobz/qustnrplan/list.do | POST | form submit(POST) | qustnrKndCdId, planSj, targetSe, submitBgnde, submitEndde, clsfIdArr, targetSeJobChrgCdIdArr, planCn 외 1 | ModelAndView → QustnrPlanList | QustnrPlanController.list (GenericController) | 목록 조회 |
| 11 | CPW_070602_02 | /cobz/qustnrplan/update.do | POST | form submit(POST) | qustnrKndCdId, planSj, targetSe, submitBgnde, submitEndde, clsfIdArr, targetSeJobChrgCdIdArr, planCn 외 1 | redirect / ModelAndView | QustnrPlanController.update (GenericController) | 수정 처리 |
| 12 | CPW_070602_02 | /cobz/qustnrqestn/popup/list.do | POST | 팝업(window.open) | - | ModelAndView → QustnrQestnPopupList | QustnrQestnController.popupList | 목록 조회 |
| 13 | CPW_070602_02 | /cobz/qustnrqestn/preview.do | POST | 팝업(window.open) | - | ModelAndView → QustnrQestnPreview | QustnrQestnController.preview | 상세 조회 |
| 14 | CPW_070602_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 업로드 |
| 15 | CPW_070602_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 16 | CPW_070602_03 | /cobz/qustnrplan/view.do | POST | 화면 진입(GET/POST) | qustnrKndCdNm, planSj, targetSeNm, submitBgnde, submitEndde, sttusCdNm, clsfNmStr, targetSeJobChrgCdNmStr 외 2 | ModelAndView → QustnrPlanView | QustnrPlanController.view (GenericController) | 상세 조회 |
| 17 | CPW_070602_03 | /cobz/qustnrplan/delete.do | POST | form submit(POST) | qustnrKndCdNm, planSj, targetSeNm, submitBgnde, submitEndde, sttusCdNm, clsfNmStr, targetSeJobChrgCdNmStr 외 2 | redirect / ModelAndView | QustnrPlanController.delete (GenericController) | 삭제 처리 |
| 18 | CPW_070602_03 | /cobz/qustnrplan/modify.do | POST | form submit(POST) | qustnrKndCdNm, planSj, targetSeNm, submitBgnde, submitEndde, sttusCdNm, clsfNmStr, targetSeJobChrgCdNmStr 외 2 | ModelAndView → QustnrPlanRegist | QustnrPlanController.modify (GenericController) | 수정 화면 |
| 19 | CPW_070602_03 | /cobz/qustnrplan/regist.do | POST | form submit(POST) | qustnrKndCdNm, planSj, targetSeNm, submitBgnde, submitEndde, sttusCdNm, clsfNmStr, targetSeJobChrgCdNmStr 외 2 | ModelAndView → QustnrPlanRegist | QustnrPlanController.regist (GenericController) | 등록 화면 |
| 20 | CPW_070602_03 | /cobz/qustnrplan/search.do | POST | 스크립트 처리 | - | ModelAndView → QustnrPlanList | QustnrPlanController.search (GenericController) | 목록 조회 |
| 21 | CPW_070602_03 | /cobz/qustnrqestn/preview.do | POST | 팝업(window.open) | - | ModelAndView → QustnrQestnPreview | QustnrQestnController.preview | 상세 조회 |
| 22 | CPW_070602_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController | 목록 조회 |
| 23 | CPW_070602_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_070602_01 | list | /api/cobz/qustnrplan | GET | ?srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [qustnrKndCdNm, targetSeNm, planSj, submitBgnde, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_070602_02 | dlist, qlist, qustnrPlanVO, registFlag, ulist, vo | /api/cobz/qustnrplan/{planId} | GET | path: planId | { qustnrPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_02 | /cobz/qustnrplan/delete.do | /api/cobz/qustnrplan/{planId} | DELETE | path: planId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_02 | /cobz/qustnrplan/insert.do | /api/cobz/qustnrplan | POST | QustnrPlanRegistReq(JSON) | { planId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_02 | /cobz/qustnrplan/update.do | /api/cobz/qustnrplan/{planId} | PUT | QustnrPlanRegistReq(JSON) | { planId } | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_02 | /cobz/qustnrqestn/popup/list.do | /api/cobz/qustnrqestn/popup | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| CPW_070602_02 | /cobz/qustnrqestn/preview.do | /api/cobz/qustnrqestn/preview | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_03 | dlist, qlist, qustnrPlanVO, ulist, vo | /api/cobz/qustnrplan/{planId} | GET | path: planId | { qustnrPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_03 | /cobz/qustnrplan/delete.do | /api/cobz/qustnrplan/{planId} | DELETE | path: planId | 204 No Content | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_03 | /cobz/qustnrplan/search.do | /api/cobz/qustnrplan/search | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_070602_03 | /cobz/qustnrqestn/preview.do | /api/cobz/qustnrqestn/preview | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_024 | 업무상태[6단계] | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_024 | TanStack Query, 세션 동안 유지(제안) |
| COM_905 | 질문종류 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_905 | TanStack Query, 세션 동안 유지(제안) |
| COM_908 | 대상 구분 | <ct:comm> 커스텀 태그가 JSP 렌더링 시 조회(selectCodeList) | /api/codes/COM_908 | TanStack Query, 세션 동안 유지(제안) |
| com.tyli.cpms.cocm.com.CommonMapper.clsfList | 코드성 목록 조회(clsfList) | <ct:comm queryKey> 커스텀 태그 조회 | /api/codes/query/clsfList | TanStack Query, 세션 동안 유지(제안) |
| com.tyli.cpms.cobz.jobchrg.JobChrgMapper.chrgCodeList | 코드성 목록 조회(chrgCodeList) | <ct:comm queryKey> 커스텀 태그 조회 | /api/codes/query/chrgCodeList | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_070602_02 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |
| CPW_070602_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 3본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | CPW_070602_01 | CPW_070602_02 | CPW_070602_03 | 비고 |
|---|---|---|---|---|---|
| TB_COBZ_QUSTNR_EXTY | 설문 답변 보기유형 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_QUSTNR_PLAN | 설문 계획 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_QUSTNR_PLAN_CLSF | 설문 계획 대상직급 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_QUSTNR_PLAN_DEPT | 설문 계획 대상자 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_QUSTNR_PLAN_EXTY | 설문 답변 보기유형 | C, R, U, D | C, R, U, D | C, R, U, D |  |
| TB_COBZ_QUSTNR_PLAN_JOB_CHRG | 설문 계획 대상 업무담당자 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_QUSTNR_PLAN_QESTN | 설문 계획_질문 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_QUSTNR_PLAN_USER | 설문 계획 대상자 | C, R, D | C, R, D | C, R, D |  |
| TB_COBZ_JOBCHRG | 업무담당자관리 | R | R | R |  |
| TB_COBZ_JOBCHRG_CODE | 업무담당자구분관리 | R | R | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R | R | R |  |
| TB_COBZ_QUSTNR_PRSTN_USER | 서약서 계획 대상자 | R | R | R |  |
| TB_COBZ_QUSTNR_QESTN | 설문 질문 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_CLSF | 직급 | R | R | R |  |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R | R | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | R | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_070602_01 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanQestnServiceImpl | QustnrPlanQestnMapper | cobz/qustnr/QustnrPlanQestnMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanAllUserServiceImpl | QustnrPlanAllUserMapper | cobz/qustnr/QustnrPlanAllUserMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanDeptServiceImpl | QustnrPlanDeptMapper | cobz/qustnr/QustnrPlanDeptMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanUserServiceImpl | QustnrPlanUserMapper | cobz/qustnr/QustnrPlanUserMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanClsfMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanJobChrgMapper.xml |
| CPW_070602_01 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanQestnServiceImpl | QustnrPlanQestnMapper | cobz/qustnr/QustnrPlanQestnMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanAllUserServiceImpl | QustnrPlanAllUserMapper | cobz/qustnr/QustnrPlanAllUserMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanDeptServiceImpl | QustnrPlanDeptMapper | cobz/qustnr/QustnrPlanDeptMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanUserServiceImpl | QustnrPlanUserMapper | cobz/qustnr/QustnrPlanUserMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanClsfMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanJobChrgMapper.xml |
| CPW_070602_02 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanQestnServiceImpl | QustnrPlanQestnMapper | cobz/qustnr/QustnrPlanQestnMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanAllUserServiceImpl | QustnrPlanAllUserMapper | cobz/qustnr/QustnrPlanAllUserMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanDeptServiceImpl | QustnrPlanDeptMapper | cobz/qustnr/QustnrPlanDeptMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanUserServiceImpl | QustnrPlanUserMapper | cobz/qustnr/QustnrPlanUserMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanClsfMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrPlanJobChrgMapper.xml |
| CPW_070602_03 | QustnrPlanController | QustnrPlanServiceImpl | QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | cobz/qustnr/QustnrExtyMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cobz/qustnrplan | ?srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | QustnrPlanController.list → QustnrPlanServiceImpl → QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | { items: [qustnrKndCdNm, targetSeNm, planSj, submitBgnde, sttusCdNm], total } | offset(pageNo) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrplan/{planId} | path: planId | QustnrPlanController.delete → QustnrPlanServiceImpl → QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | 204 No Content | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrplan | QustnrPlanRegistReq(JSON) | QustnrPlanController.insert → QustnrPlanServiceImpl → QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | { planId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrplan/{planId} | QustnrPlanRegistReq(JSON) | QustnrPlanController.update → QustnrPlanServiceImpl → QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | { planId } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/popup | 검색 조건 쿼리 | QustnrQestnController.popupList → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrqestn/preview | - | QustnrQestnController.preview → QustnrQestnServiceImpl → QustnrQestnMapper, QustnrExtyMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/qustnrplan/search | - | QustnrPlanController.search → QustnrPlanServiceImpl → QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_070602_02 | 데이터 존재 여부에 따른 표시: !empty qustnrPlanVO.planId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L195 |
| BR-002 | CPW_070602_03 | 조건부 표시: qustnrPlanVO.calBtn == true 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cobz/qustnr/QustnrPlanView.jsp:L163 |
| BR-003 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L58 |
| BR-004 | 전 화면 | insertPlanQestn() — 설문지 질문 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L178 |
| BR-005 | 전 화면 | insertPlanDept() — 대상구분:전사(COM_908_001) 입력 public void insertPlanAllUser(QustnrPlanVO entity) throws BaseException { Qu | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L223 |
| BR-006 | 전 화면 | insertPlanUser() — 대상구분:대상자(COM_908_003) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L236 |
| BR-007 | 전 화면 | insertPlanClsf() — 대상구분:직급(COM_908_004) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L249 |
| BR-008 | 전 화면 | insertPlanJobChrg() — 대상구분:업무담당자(COM_908_005) 입력 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L261 |
| BR-009 | 전 화면 | deletePlanCom() — 삭제 : 질문, 대상구분 해당자 | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanServiceImpl.java:L274 |
| BR-010 | 전 화면 | trsmTargetArr() — 알림 대상자 IdArr | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanDeptServiceImpl.java:L21 |
| BR-011 | 전 화면 | trsmTargetArr() — 알림 대상자 IdArr | 서버(ServiceImpl) | 백엔드 서비스 유지 | QustnrPlanUserServiceImpl.java:L21 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 설문종류(qustnrKndCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L25 |
| 제목(planSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L25 |
| 대상 구분(targetSe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L25 |
| 제출 기간(submitBgnde,submitEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L25 |
| 직급(clsfIdArr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L25 |
| 업무담당자(targetSeJobChrgCdIdArr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L25 |
| sttusCheck && $("input[name='qestnIdArr']").get(0) == null | 스크립트 검증 | 질문을 선택은 필수입니다. | JS | Zod refine / 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L267 |
| sttusCheck && targetSe == "COM_908_002" && $("#deptList #liN | 스크립트 검증 | 대상부서를 선택은 필수입니다. | JS | Zod refine / 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L272 |
| sttusCheck && targetSe == "COM_908_003" && $("#tbodyUser #ro | 스크립트 검증 | 대상자를 선택은 필수입니다. | JS | Zod refine / 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L277 |
| sttusCheck && targetSe == "COM_908_004" && $("#clsfIdArr").v | 스크립트 검증 | 직급을 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L282 |
| sttusCheck && targetSe == "COM_908_005" && $("#targetSeJobCh | 스크립트 검증 | 업무담당자를 선택해주세요 | JS | Zod refine / 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L287 |
| !flag && sttusCheck | 스크립트 검증 | 질문 번호 입력은 필수입니다. | JS | Zod refine / 서버 검증 | cobz/qustnr/QustnrPlanRegist.jsp:L301 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 질문을 선택은 필수입니다. | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L268 |
| MSG-002 | 알림 | 대상부서를 선택은 필수입니다. | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L273 |
| MSG-003 | 알림 | 대상자를 선택은 필수입니다. | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L278 |
| MSG-004 | 알림 | 직급을 선택해주세요 | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L283 |
| MSG-005 | 알림 | 업무담당자를 선택해주세요 | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L288 |
| MSG-006 | 알림 | 질문 번호 입력은 필수입니다. | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L302 |
| MSG-007 | 확인 | 결재요청 하시겠습니까? | confirm() → 확인 모달 | cobz/qustnr/QustnrPlanRegist.jsp:L310 |
| MSG-008 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cobz/qustnr/QustnrPlanRegist.jsp:L315 |
| MSG-009 | 알림 | 질문을 추가해주세요. | alert() → Toast | cobz/qustnr/QustnrPlanRegist.jsp:L499 |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 설문계획 목록 (/cobz/qustnrplan/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070602_01 |
| 설문계획 검색 (/cobz/qustnrplan/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_070602_02 |
| 설문계획 상세조회 (/cobz/qustnrplan/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_070602_03 |
| 설문계획 등록화면 (/cobz/qustnrplan/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_070602_04 |
| 설문계획 수정화면 (/cobz/qustnrplan/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_070602_05 |
| 설문계획 등록화면 (/cobz/qustnrplan/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070602_06 |
| 설문계획 수정화면 (/cobz/qustnrplan/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_070602_07 |
| 설문계획 삭제처리 (/cobz/qustnrplan/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_070602_08 |
| [삭제] 버튼 (CPW_070602_02) | X | 조건부 | 조건부 | JSP <c:if> !empty qustnrPlanVO.planId | cobz/qustnr/QustnrPlanRegist.jsp:L195 |
| [수정] 버튼 (CPW_070602_03) | X | 조건부 | 조건부 | JSP <c:if> qustnrPlanVO.calBtn == true | cobz/qustnr/QustnrPlanView.jsp:L163 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 27곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planId, qestnIdArr, qestnSnArr_${r.qestnId}, sttusCdId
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
| CPW_070602_01 | /cobz/qustnrplan/list.do, /cobz/qustnrplan/search.do | /cobz/qustnrplan | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070602_02 | /cobz/qustnrplan/regist.do, /cobz/qustnrplan/modify.do | /cobz/qustnrplan/new , /cobz/qustnrplan/:planId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_070602_03 | /cobz/qustnrplan/view.do | /cobz/qustnrplan/:planId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_070602_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_070602_01, CPW_070602_02, CPW_070602_03 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_070602_01 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | CPW_070602_01, CPW_070602_02 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_070602_01, CPW_070602_02, CPW_070602_03 |  |
| 공통 | <ConfirmModal /> | confirm() | CPW_070602_02 |  |
| 공통 | <DatePicker /> | Zebra Datepicker | CPW_070602_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_070602_02 |  |
| 공통 | <SanctnLine /> | c:import /sanctn/incSanctnLine.do | CPW_070602_02 |  |
| 공통 | <UserFindModal /> | goFindUserPopup (FindUserPopup.jsp) | CPW_070602_02 |  |
| 공통 | <DeptFindModal /> | goFindDeptPopup (FindDeptPopup.jsp) | CPW_070602_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_070602_03 |  |
| 공통 | <SanctnPanel /> | c:import /sanctn/incSanctn.do | CPW_070602_03 |  |
| 업무 | <QustnrPlanList /> | cobz/qustnr/QustnrPlanList.jsp | CPW_070602_01 | 목록 |
| 업무 | <QustnrPlanRegist /> | cobz/qustnr/QustnrPlanRegist.jsp | CPW_070602_02 | 등록·수정 |
| 업무 | <QustnrPlanView /> | cobz/qustnr/QustnrPlanView.jsp | CPW_070602_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_070602_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_070602_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_070602_02 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-004 | CPW_070602_02 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-005 | CPW_070602_02 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-006 | CPW_070602_02 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-007 | CPW_070602_03 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-008 | CPW_070602_03 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-009 | CPW_070602_03 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| RSK-005 | 전자결재 연계(결재선·결재 처리·sanctnAfterCall 상태 갱신) 전환 누락 | 상 | 중 | 공통 결재 컴포넌트·API 선행 개발, 상태 흐름 회귀 테스트 |  |
| RSK-006 | 첨부파일 업로드/다운로드 호환(기존 파일 경로·권한) | 중 | 중 | 파일 API 공통화, 기존 첨부 데이터 다운로드 검증 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_070602_01, CPW_070602_02, CPW_070602_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_070602_01 | REQ-FN-CPW_070602_01-001 — 검색 조건(상태)으로 설문 계획 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_01 | REQ-FN-CPW_070602_01-002 — '검색 결과 총 n 건' 목록에 설문종류, 대상 구분, 제목, 제출 기간, 상태 컬럼을 표시해야 한다 (정렬: 설문종류, 대상 구분, 제목, 제출 기간, 상태) | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_01 | REQ-FN-CPW_070602_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrplan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_01 | REQ-FN-CPW_070602_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrplan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_01 | REQ-FN-CPW_070602_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_01 | REQ-SC-CPW_070602_01-008 — 버튼유형(COM_020) 권한에 따라 [신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-001 — 설문종류, 제목, 대상 구분, 제출 기간, 직급, 업무담당자, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 설문종류, 제목, 대상 구분, 제출 기간, 직급 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-002 — '목록' 목록에 번호, 질문종류, 질문명, 답변타입, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-003 — '목록' 목록에 부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-004 — '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-005 — [미리보기] 기능을 제공해야 한다 — 미리보기 (/cobz/qustnrqestn/preview.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-006 — [추가] 기능을 제공해야 한다 — 질문 멀티 선택 팝업 (/cobz/qustnrqestn/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-007 — [삭제] 기능을 제공해야 한다 — 삭제. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-008 — [추가] 기능을 제공해야 한다 — 추가. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-009 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-010 — [추가] 기능을 제공해야 한다 — 추가. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-011 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-012 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrplan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-013 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/qustnrplan/insert.do, /cobz/qustnrplan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-014 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cobz/qustnrplan/insert.do, /cobz/qustnrplan/update.do) | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-015 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/qustnrplan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-BR-CPW_070602_02-019 — 데이터 존재 여부에 따른 표시 조건에서만 [삭제] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (!empty qustnrPlanVO.planId). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-BR-CPW_070602_02-020 — 필수 항목(설문종류, 제목, 대상 구분, 제출 기간, 직급, 업무담당자) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-SC-CPW_070602_02-021 — 버튼유형(COM_020) 권한에 따라 [목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_02 | REQ-FN-CPW_070602_02-022 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-001 — 설문종류, 제목, 대상 구분, 제출 기간, 상태, 직급, 업무담당자, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 직급, 업무담당자). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-002 — '목록' 목록에 번호, 질문종류, 질문명, 답변타입 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-003 — '목록' 목록에 부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-004 — '목록' 목록에 부서, 인원, 대상자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-005 — [미리보기] 기능을 제공해야 한다 — 미리보기 (/cobz/qustnrqestn/preview.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-006 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cobz/qustnrplan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-007 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cobz/qustnrplan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-008 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cobz/qustnrplan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-FN-CPW_070602_03-009 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cobz/qustnrplan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-BR-CPW_070602_03-013 — 조건부 표시 조건에서만 [수정] 버튼을 노출하고, 동일 조건을 API에서도 검증한다 (qustnrPlanVO.calBtn == true). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_070602_03 | REQ-SC-CPW_070602_03-014 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

