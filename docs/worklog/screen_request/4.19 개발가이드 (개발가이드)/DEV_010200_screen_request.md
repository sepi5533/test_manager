# JSP → React 전환 요구사항 정의서 — DEV_010200 샘플게시판

> 근거: `blueit/docs/screen_analize.pdf` 4.19 개발가이드(개발가이드) No.183 · 메뉴 ID DEV_010200 · 진입 URL `/dev/sample/list.do`  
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
| 포함 범위 | DEV_010200 메뉴(샘플게시판) 화면 JSP 3본: SampleList, SampleRegist, SampleView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| DEV_010200_01 | 샘플게시판 목록 | 샘플게시판 | /WEB-INF/jsp/dev/sample/SampleList.jsp | /dev/sample/list.do, /dev/sample/search.do | SampleController.list(), SampleController.list() | 목록 | N | 유지 | 상 | 중 | 엑셀 다운로드; 엑셀 업로드 |
| DEV_010200_02 | 샘플게시판 등록/수정 | 샘플게시판 | /WEB-INF/jsp/dev/sample/SampleRegist.jsp | /dev/sample/regist.do, /dev/sample/modify.do | SampleController.regist(), SampleController.modify() | 등록·수정 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| DEV_010200_03 | 샘플게시판 상세 | 샘플게시판 | /WEB-INF/jsp/dev/sample/SampleView.jsp | /dev/sample/view.do | SampleController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재; 출력 |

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
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/imageFileList.do | 이미지 첨부 목록 | 14 | <ImageFileList /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [DEV_010200_01] 샘플게시판 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010200_01 / 샘플게시판 목록 |
| JSP 경로 | /WEB-INF/jsp/dev/sample/SampleList.jsp (294 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/dev/sample/list.do); SampleController.list → /dev/sample/list.do; SampleController.list → /dev/sample/search.do |
| 호출 파라미터 | sampleId, excelTmplatNm, srchUserId, srchDeptId |
| 화면 목적 | 시스템 관리자가 샘플게시판 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 상태, 검색구분, 검색어, 등록자, 부서, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | dev/sample/SampleList.jsp:L14-L94 |
| 목록 영역 — 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.sampleId}'); | dev/sample/SampleList.jsp:L107-L142 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | dev/sample/SampleList.jsp:L144 |
| 버튼 영역 | 검색, 엑셀다운, 엑셀다운 다중 시트, JXLS 엑셀다운, 신규등록, 엑셀업로드, 엑셀업로드 파일저장 | 권한(버튼유형)·상태 조건에 따라 노출 | dev/sample/SampleList.jsp:L43-L102 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${sampleVO.srchSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L20 |
| 2 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${sampleVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 3 | 검색어 | srchWrd | 텍스트 | N | - | - | ${sampleVO.srchWrd} | - | 검색 조건 · L32 |
| 4 | 등록자 | srchUserNm | 텍스트 | N | - | - | ${sampleVO.srchUserNm} | - | 검색 조건 · L40 |
| 5 | 부서 | srchDeptNm | 텍스트 | N | - | - | ${sampleVO.srchDeptNm} | - | 검색 조건 · L52 |
| 6 | 순차 | pageSnAsc | 출력(그리드) | - | - | - | ${list[].pageSnAsc} | - | 목록 표 #1 L107 |
| 7 | 역순 | pageSnDesc | 출력(그리드) | - | - | - | ${list[].pageSnDesc} | - | 목록 표 #1 L107 |
| 8 | 제목 | sampleSj | 출력(그리드) | - | - | - | ${list[].sampleSj} | - | 목록 표 #1 L107 · 정렬키 SAMPLE_SJ |
| 9 | 사용여부 | useAt | 출력(그리드) | - | - | - | ${list[].useAt} | - | 목록 표 #1 L107 · 정렬키 USE_AT |
| 10 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L107 · 정렬키 UPD_DT_STR |
| 11 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L107 · 정렬키 UPD_USER_NM |
| 12 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L107 · 정렬키 STTUS_CD_NM |
| 13 | sampleId | sampleId | hidden | - | - | - | ${sampleVO.sampleId} | - | 화면 간 전달 값 · L7 |
| 14 | excelTmplatNm | excelTmplatNm | hidden | - | - | - | ${sampleVO.excelTmplatNm} | - | 화면 간 전달 값 · L8 |
| 15 | srchUserId | srchUserId | hidden | - | - | - | ${sampleVO.srchUserId} | - | 화면 간 전달 값 · L44 |
| 16 | srchDeptId | srchDeptId | hidden | - | - | - | ${sampleVO.srchDeptId} | - | 화면 간 전달 값 · L56 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L43 |
| 2 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L55 |
| 3 | 검색 | click | 목록 조회 | form submit(POST) | /dev/sample/search.do / goAction | 페이지 새로고침(목록 재조회) | dev/sample/SampleList.jsp:L59 |
| 4 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /dev/sample/exceldown.do / goAction | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L71 |
| 5 | 엑셀다운 다중 시트 | click | 처리(exceldown2) | form submit(파일 다운로드) | /dev/sample/exceldown2.do / goAction | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L72 |
| 6 | JXLS 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /dev/sample/exceldownJxls.do / exceldownJxls | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L73, dev/sample/SampleList.jsp:L268 |
| 7 | 신규등록 | click | 등록 화면 | form submit(POST) | /dev/sample/regist.do / goAction | 페이지 이동(새로고침) | dev/sample/SampleList.jsp:L74 |
| 8 | 엑셀업로드 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelup | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L75, dev/sample/SampleList.jsp:L274 |
| 9 | 엑셀업로드 파일저장 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelupSave | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L76, dev/sample/SampleList.jsp:L279 |
| 10 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /dev/sample/exceldown.do / goAction | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L84 |
| 11 | 엑셀다운 다중 시트 | click | 처리(exceldown2) | form submit(파일 다운로드) | /dev/sample/exceldown2.do / goAction | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L85 |
| 12 | JXLS 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /dev/sample/exceldownJxls.do / exceldownJxls | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L86, dev/sample/SampleList.jsp:L268 |
| 13 | 신규등록 | click | 등록 화면 | form submit(POST) | /dev/sample/regist.do / goAction | 페이지 이동(새로고침) | dev/sample/SampleList.jsp:L87 |
| 14 | 엑셀업로드 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelup | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L88, dev/sample/SampleList.jsp:L274 |
| 15 | 엑셀업로드 파일저장 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelupSave | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L89, dev/sample/SampleList.jsp:L279 |
| 16 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /dev/sample/exceldown.do / goAction | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L97 |
| 17 | 엑셀다운 다중 시트 | click | 처리(exceldown2) | form submit(파일 다운로드) | /dev/sample/exceldown2.do / goAction | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L98 |
| 18 | JXLS 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /dev/sample/exceldownJxls.do / exceldownJxls | 엑셀 파일 다운로드 | dev/sample/SampleList.jsp:L99, dev/sample/SampleList.jsp:L268 |
| 19 | 신규등록 | click | 등록 화면 | form submit(POST) | /dev/sample/regist.do / goAction | 페이지 이동(새로고침) | dev/sample/SampleList.jsp:L100 |
| 20 | 엑셀업로드 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelup | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L101, dev/sample/SampleList.jsp:L274 |
| 21 | 엑셀업로드 파일저장 | click | 엑셀업로드 화면 | 팝업(엑셀 업로드) | /excel/upload.do / fn_excelupSave | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleList.jsp:L102, dev/sample/SampleList.jsp:L279 |
| 22 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /dev/sample/view.do / fn_view | 페이지 이동(새로고침) | dev/sample/SampleList.jsp:L107 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L130 |
| <spring:message> | 다국어 메시지 키 33건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="sampleVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 4건 (sampleId, excelTmplatNm, srchUserId, srchDeptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L7 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L20 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L144 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatDate> | <fmt:formatDate value="${r.updDt}" pattern="yyyy-MM-dd"/> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L136 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L59 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L144 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L122 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L286 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L43 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L150 |
| 엑셀 업로드 | 인라인 <script> 함수 | common.js goExcelUpload (/excel/upload.do 팝업) | <ExcelUploadModal /> + 업로드 API | L276 |

화면 스크립트 함수: `fn_setUserInfo()` L170, `fn_setDeptInfo()` L215, `fn_view()` L262, `exceldownJxls()` L268, `fn_excelup()` L274, `fn_excelupSave()` L279, `fn_redirect()` L285

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindDeptPopup (/find/dept/list.do) | 팝업 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 엑셀 다운로드 (/dev/sample/exceldown.do) | 호출 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 파일 다운로드 | React: Blob 다운로드 |
| 엑셀 다운로드 (/dev/sample/exceldown2.do) | 호출 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 파일 다운로드 | React: Blob 다운로드 |
| 엑셀 다운로드 (/dev/sample/exceldownJxls.do) | 호출 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 파일 다운로드 | React: Blob 다운로드 |
| SampleRegist (/dev/sample/regist.do) | 이동 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 페이지 이동(form submit) | React: navigate(route, state) |
| ExcelUpload (/excel/upload.do) | 팝업 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| SampleView (/dev/sample/view.do) | 이동 | sampleId, excelTmplatNm, srchUserId, srchDeptId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010200_01-001 | FN | 검색 조건(상태, 검색구분, 검색어, 등록자, 부서)으로 샘플게시판 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-DEV_010200_01-002 | FN | '총 n 건' 목록에 순차, 역순, 제목, 사용여부, 등록일, 등록자, 상태 컬럼을 표시해야 한다 (정렬: 제목, 사용여부, 등록일, 등록자, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010200_01-003 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010200_01-004 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010200_01-005 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/search.do). | 유지 | 상 | ④-3 |
| REQ-FN-DEV_010200_01-006 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldown.do). | 유지 | 상 | ④-4 |
| REQ-FN-DEV_010200_01-007 | FN | [엑셀다운 다중 시트] 기능을 제공해야 한다 — 처리(exceldown2) (/dev/sample/exceldown2.do). | 유지 | 상 | ④-5 |
| REQ-FN-DEV_010200_01-008 | FN | [JXLS 엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldownJxls.do). | 유지 | 상 | ④-6 |
| REQ-FN-DEV_010200_01-009 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 유지 | 상 | ④-7 |
| REQ-FN-DEV_010200_01-010 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-8 |
| REQ-FN-DEV_010200_01-011 | FN | [엑셀업로드 파일저장] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-9 |
| REQ-FN-DEV_010200_01-012 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldown.do). | 유지 | 상 | ④-10 |
| REQ-FN-DEV_010200_01-013 | FN | [엑셀다운 다중 시트] 기능을 제공해야 한다 — 처리(exceldown2) (/dev/sample/exceldown2.do). | 유지 | 상 | ④-11 |
| REQ-FN-DEV_010200_01-014 | FN | [JXLS 엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldownJxls.do). | 유지 | 상 | ④-12 |
| REQ-FN-DEV_010200_01-015 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 유지 | 상 | ④-13 |
| REQ-FN-DEV_010200_01-016 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-14 |
| REQ-FN-DEV_010200_01-017 | FN | [엑셀업로드 파일저장] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-15 |
| REQ-FN-DEV_010200_01-018 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldown.do). | 유지 | 상 | ④-16 |
| REQ-FN-DEV_010200_01-019 | FN | [엑셀다운 다중 시트] 기능을 제공해야 한다 — 처리(exceldown2) (/dev/sample/exceldown2.do). | 유지 | 상 | ④-17 |
| REQ-FN-DEV_010200_01-020 | FN | [JXLS 엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldownJxls.do). | 유지 | 상 | ④-18 |
| REQ-FN-DEV_010200_01-021 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 유지 | 상 | ④-19 |
| REQ-FN-DEV_010200_01-022 | FN | [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-20 |
| REQ-FN-DEV_010200_01-023 | FN | [엑셀업로드 파일저장] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 유지 | 상 | ④-21 |
| REQ-FN-DEV_010200_01-024 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-22 |
| REQ-UI-DEV_010200_01-025 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-UI-DEV_010200_01-026 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-DEV_010200_01-027 | DT | 화면에서 사용하는 서버 요청 8건(/dev/sample/list.do, /dev/sample/search.do, /dev/sample/exceldown.do, /dev/sample/exceldown2.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010200_01-028 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운, 엑셀다운 다중 시트, JXLS 엑셀다운, 신규등록, 엑셀업로드, 엑셀업로드 파일저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-DEV_010200_01-029 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |
| REQ-FN-DEV_010200_01-030 | FN | 엑셀 업로드(양식 다운로드·검증·일괄 등록)를 공통 엑셀 업로드 모달과 업로드 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.2 [DEV_010200_02] 샘플게시판 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010200_02 / 샘플게시판 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/dev/sample/SampleRegist.jsp (184 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do, /file/fileUpload.do |
| 진입 경로 | SampleController.regist → /dev/sample/regist.do; SampleController.modify → /dev/sample/modify.do |
| 호출 파라미터 | sampleId, sttusCdId |
| 화면 목적 | 시스템 관리자가 샘플게시판 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 제목, 내용, 사용여부, 정렬번호, image, 파일첨부 | 항목 6개 · 필수 4개 | dev/sample/SampleRegist.jsp:L50-L111 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | dev/sample/SampleRegist.jsp:L32 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | dev/sample/SampleRegist.jsp:L91 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | dev/sample/SampleRegist.jsp:L103 |
| 버튼 영역 | 페이지 목록, 목록, 초기화, 저장, 결재요청, 삭제, AJAX 저장, AJAX 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | dev/sample/SampleRegist.jsp:L117-L128 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 제목 | sampleSj | 텍스트 | Y | - | 최대 500 byte | ${sampleVO.sampleSj} | - | 입력 · 표 #1 L50 |
| 2 | 내용 | sampleCn | 장문(textarea) | Y | - | 최대 2000자 | ${sampleVO.sampleCn} | - | 입력 · 표 #1 L50 |
| 3 | 사용여부 | useAt | 선택(콤보) | Y | 사용 | - | ${sampleVO.useAt} | 고정 옵션 | 입력 · 표 #1 L50 |
| 4 | 정렬번호 | sortSn | 텍스트 | Y | - | - | ${sampleVO.sortSn} | - | 입력 · 표 #1 L50 |
| 5 | image | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L50 |
| 6 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L50 |
| 7 | sampleId | sampleId | hidden | - | - | - | ${sampleVO.sampleId} | - | 화면 간 전달 값 · L13 |
| 8 | sttusCdId | sttusCdId | hidden | - | - | - | ${sampleVO.sttusCdId} | - | 화면 간 전달 값 · L14 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 페이지 목록 | click | 목록 조회 | 스크립트 처리 | /dev/sample/search.do / goSrchList | 화면 내 처리 | dev/sample/SampleRegist.jsp:L117 |
| 2 | 목록 | click | 목록 조회 | form submit(POST) | /dev/sample/list.do / goAction | 페이지 새로고침(목록 재조회) | dev/sample/SampleRegist.jsp:L119 |
| 3 | 초기화 | click | 화면 내 스크립트 처리 | 스크립트 처리 | callReset() | 화면 내 처리 | dev/sample/SampleRegist.jsp:L120 |
| 4 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /dev/sample/insert.do, /dev/sample/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | dev/sample/SampleRegist.jsp:L122, dev/sample/SampleRegist.jsp:L136 |
| 5 | 결재요청 | click | 등록 처리, 수정 처리 | form submit(POST) | /dev/sample/insert.do, /dev/sample/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | dev/sample/SampleRegist.jsp:L123, dev/sample/SampleRegist.jsp:L136 |
| 6 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /dev/sample/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | dev/sample/SampleRegist.jsp:L125 |
| 7 | AJAX 저장 | click | 비동기 저장, 상세 조회 | Ajax form submit(동기, JSON) | /dev/sample/ajaxSave.do, /dev/sample/view.do / fn_ajaxSave | 응답(JSON) 처리 후 화면 갱신 | dev/sample/SampleRegist.jsp:L127, dev/sample/SampleRegist.jsp:L159 |
| 8 | AJAX 삭제 | click | 비동기 삭제, 목록 조회 | Ajax POST(동기, JSON) | /dev/sample/ajaxDelete.do, /dev/sample/list.do / fn_ajaxDelete | 응답(JSON) 처리 후 화면 갱신 | dev/sample/SampleRegist.jsp:L128, dev/sample/SampleRegist.jsp:L174 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty sampleVO.sampleId}"> | 데이터 존재 여부에 따른 표시 — empty sampleVO.sampleId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L11 |
| JSTL <c:if> | <c:if test="${!empty sampleVO.sampleId}"> | 데이터 존재 여부에 따른 표시 — !empty sampleVO.sampleId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L125 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L10 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L11 |
| <spring:message> | 다국어 메시지 키 18건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L57 |
| <form:form> | <form:form commandName="sampleVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 2건 (sampleId, sttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L13 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L32 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L91 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L103 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="sampleVO" staticJavascript="false" xhtml="true" cdata="fal | Commons Validator 클라이언트 검증 스크립트 생성(sampleVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L119 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L165 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L91 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L138 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L125 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L75 |

화면 스크립트 함수: `fn_save()` L136, `fn_ajaxSave()` L159, `fn_ajaxDelete()` L174

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| SampleList (/dev/sample/search.do) | 이동 | sampleId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| SampleList (/dev/sample/list.do) | 이동 | sampleId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/dev/sample/insert.do) | 처리 | sampleId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/dev/sample/update.do) | 처리 | sampleId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/dev/sample/delete.do) | 처리 | sampleId, sttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 저장 (/dev/sample/ajaxSave.do) | 호출 | sampleId, sttusCdId | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| SampleView (/dev/sample/view.do) | 이동 | sampleId, sttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/dev/sample/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId, pfileMaxNum, pfileMaxSize, pfileAllowExtsn, pfileExtsnTy | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010200_02-001 | FN | 제목, 내용, 사용여부, 정렬번호, image, 파일첨부 항목을 입력·수정해야 한다 (필수: 제목, 내용, 사용여부, 정렬번호). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010200_02-002 | FN | [페이지 목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010200_02-003 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-DEV_010200_02-004 | FN | [초기화] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-DEV_010200_02-005 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/dev/sample/insert.do, /dev/sample/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-DEV_010200_02-006 | FN | [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/dev/sample/insert.do, /dev/sample/update.do). | 유지 | 상 | ④-5 |
| REQ-FN-DEV_010200_02-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/dev/sample/delete.do). | 유지 | 상 | ④-6 |
| REQ-FN-DEV_010200_02-008 | FN | [AJAX 저장] 기능을 제공해야 한다 — 비동기 저장, 상세 조회 (/dev/sample/ajaxSave.do, /dev/sample/view.do). | 유지 | 상 | ④-7 |
| REQ-FN-DEV_010200_02-009 | FN | [AJAX 삭제] 기능을 제공해야 한다 — 비동기 삭제, 목록 조회 (/dev/sample/ajaxDelete.do, /dev/sample/list.do). | 유지 | 상 | ④-8 |
| REQ-UI-DEV_010200_02-010 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-DEV_010200_02-011 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-DEV_010200_02-012 | DT | 화면에서 사용하는 서버 요청 12건(/dev/sample/regist.do, /dev/sample/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-DEV_010200_02-013 | BR | 필수 항목(제목, 내용, 사용여부, 정렬번호) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-DEV_010200_02-014 | SC | 버튼유형(COM_020) 권한에 따라 [페이지 목록, 목록, 초기화, 저장, 결재요청, 삭제, AJAX 저장, AJAX 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-DEV_010200_02-015 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-DEV_010200_02-016 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [DEV_010200_03] 샘플게시판 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | DEV_010200_03 / 샘플게시판 상세 |
| JSP 경로 | /WEB-INF/jsp/dev/sample/SampleView.jsp (140 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/imageFileList.do, /file/fileList.do |
| 진입 경로 | SampleController.view → /dev/sample/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 시스템 관리자가 샘플게시판 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 제목, 내용, 사용여부, 정렬번호, image, 파일첨부 | 항목 6개 | dev/sample/SampleView.jsp:L32-L86 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | dev/sample/SampleView.jsp:L18 |
| 포함 영역 | /file/imageFileList.do | 이미지 첨부 목록 | dev/sample/SampleView.jsp:L69 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | dev/sample/SampleView.jsp:L79 |
| 버튼 영역 | 페이지 목록, 뒤로가기, 목록, 프린트, 신규등록, 수정, 삭제, AJAX 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | dev/sample/SampleView.jsp:L91-L101 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 제목 | sampleSj | 표시(조회) | - | - | 최대 500 byte | ${sampleVO.sampleSj} | - | 출력 · 표 #1 L32 |
| 2 | 내용 | sampleCn | 장문(textarea) | - | - | 최대 2000자 | ${sampleVO.sampleCn} | - | 출력 · 표 #1 L32 |
| 3 | 사용여부 | useAt | 표시(조회) | - | - | - | ${sampleVO.useAt} | - | 출력 · 표 #1 L32 |
| 4 | 정렬번호 | sortSn | 표시(조회) | - | - | - | ${sampleVO.sortSn} | - | 출력 · 표 #1 L32 |
| 5 | image | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L32 |
| 6 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L32 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 페이지 목록 | click | 목록 조회 | 스크립트 처리 | /dev/sample/search.do / goSrchList | 화면 내 처리 | dev/sample/SampleView.jsp:L91 |
| 2 | 뒤로가기 | click | 창 닫기 | 창 닫기 | goHistoryBack() | 창 닫기 | dev/sample/SampleView.jsp:L93 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /dev/sample/list.do / goAction | 페이지 새로고침(목록 재조회) | dev/sample/SampleView.jsp:L94 |
| 4 | 프린트 | click | 처리(print) | 팝업(출력) | /print.do / fn_print | 팝업 창 열기(선택 결과 콜백) | dev/sample/SampleView.jsp:L95, dev/sample/SampleView.jsp:L111 |
| 5 | 신규등록 | click | 등록 화면 | form submit(POST) | /dev/sample/regist.do / goAction | 페이지 이동(새로고침) | dev/sample/SampleView.jsp:L96 |
| 6 | 수정 | click | 수정 화면 | form submit(POST) | /dev/sample/modify.do / goAction | 페이지 이동(새로고침) | dev/sample/SampleView.jsp:L99 |
| 7 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /dev/sample/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | dev/sample/SampleView.jsp:L100 |
| 8 | AJAX 삭제 | click | 비동기 삭제, 목록 조회 | Ajax POST(동기, JSON) | /dev/sample/ajaxDelete.do, /dev/sample/list.do / fn_ajaxDelete | 응답(JSON) 처리 후 화면 갱신 | dev/sample/SampleView.jsp:L101, dev/sample/SampleView.jsp:L128 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${sampleVO.calBtn}"> | 조건부 표시 — sampleVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L98 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L39 |
| <form:form> | <form:form commandName="sampleVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L18 |
| <c:import> | <c:import url="/file/imageFileList.do"> | 서버 측 부분화면 포함(이미지 첨부 목록) | <ImageFileList /> | L69 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L79 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L94 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L133 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L100 |
| 출력 | 인라인 <script> 함수 | common.js goPrint (/print.do) | 인쇄 전용 CSS + window.print | L119 |

화면 스크립트 함수: `fn_print()` L111, `fn_printAfter()` L123, `fn_ajaxDelete()` L128

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| SampleList (/dev/sample/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| SampleList (/dev/sample/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 처리(print) (/print.do) | 팝업 | form 값 | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| SampleRegist (/dev/sample/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| SampleRegist (/dev/sample/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/dev/sample/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 삭제 (/dev/sample/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId, pSanctnDelAt | 서버 include(c:import) | React: <SanctnPanel /> |
| ImageFileList (/file/imageFileList.do) | 포함 | pfileUnityId, pfileDwldAt, pfileDelAt | 서버 include(c:import) | React: <ImageFileList /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileVriablNm | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-DEV_010200_03-001 | FN | 제목, 내용, 사용여부, 정렬번호, image, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-DEV_010200_03-002 | FN | [페이지 목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-DEV_010200_03-003 | FN | [뒤로가기] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-DEV_010200_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-DEV_010200_03-005 | FN | [프린트] 기능을 제공해야 한다 — 처리(print) (/print.do). | 유지 | 상 | ④-4 |
| REQ-FN-DEV_010200_03-006 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 유지 | 상 | ④-5 |
| REQ-FN-DEV_010200_03-007 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/dev/sample/modify.do). | 유지 | 상 | ④-6 |
| REQ-FN-DEV_010200_03-008 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/dev/sample/delete.do). | 유지 | 상 | ④-7 |
| REQ-FN-DEV_010200_03-009 | FN | [AJAX 삭제] 기능을 제공해야 한다 — 비동기 삭제, 목록 조회 (/dev/sample/ajaxDelete.do, /dev/sample/list.do). | 유지 | 상 | ④-8 |
| REQ-UI-DEV_010200_03-010 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-DEV_010200_03-011 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-DEV_010200_03-012 | DT | 화면에서 사용하는 서버 요청 10건(/dev/sample/view.do, /sanctn/incSanctn.do, /file/fileList.do, /file/imageFileList.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-DEV_010200_03-013 | SC | 버튼유형(COM_020) 권한에 따라 [페이지 목록, 뒤로가기, 목록, 프린트, 신규등록, 수정, 삭제, AJAX 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-DEV_010200_03-014 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-DEV_010200_03-015 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |
| REQ-FN-DEV_010200_03-016 | FN | 화면 출력(인쇄) 기능을 인쇄 전용 레이아웃으로 제공한다. | 개선 | 중 | ④ |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | DEV_010200_01 | /dev/sample/list.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd, srchUserNm, srchDeptNm | ModelAndView → SampleList | SampleController.list (GenericController) | 목록 조회 |
| 2 | DEV_010200_01 | /dev/sample/search.do | POST | 화면 진입(GET/POST) | srchSttusCdId, srchTy, srchWrd, srchUserNm, srchDeptNm | ModelAndView → SampleList | SampleController.list (GenericController) | 목록 조회 |
| 3 | DEV_010200_01 | /dev/sample/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | SampleController.exceldown | 엑셀 다운로드 |
| 4 | DEV_010200_01 | /dev/sample/exceldown2.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | SampleController.exceldown2 | 처리(exceldown2) |
| 5 | DEV_010200_01 | /dev/sample/regist.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd, srchUserNm, srchDeptNm | ModelAndView → SampleRegist | SampleController.regist (GenericController) | 등록 화면 |
| 6 | DEV_010200_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 7 | DEV_010200_01 | /dev/sample/view.do | POST | form submit(POST) | srchSttusCdId, srchTy, srchWrd, srchUserNm, srchDeptNm | ModelAndView → SampleView | SampleController.view (GenericController) | 상세 조회 |
| 8 | DEV_010200_01 | /dev/sample/exceldownJxls.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | SampleController.exceldownJxls (GenericController) | 엑셀 다운로드 |
| 9 | DEV_010200_02 | /dev/sample/regist.do | POST | 화면 진입(GET/POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleRegist | SampleController.regist (GenericController) | 등록 화면 |
| 10 | DEV_010200_02 | /dev/sample/modify.do | POST | 화면 진입(GET/POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleRegist | SampleController.modify (GenericController) | 수정 화면 |
| 11 | DEV_010200_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 12 | DEV_010200_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 13 | DEV_010200_02 | /dev/sample/search.do | POST | 스크립트 처리 | - | ModelAndView → SampleList | SampleController.list (GenericController) | 목록 조회 |
| 14 | DEV_010200_02 | /dev/sample/list.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleList | SampleController.list (GenericController) | 목록 조회 |
| 15 | DEV_010200_02 | /dev/sample/delete.do | POST | confirm 후 form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | 리다이렉트(PRG) | SampleController.delete (GenericController) | 삭제 처리 |
| 16 | DEV_010200_02 | /dev/sample/insert.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | 리다이렉트(PRG) | SampleController.insert (GenericController) | 등록 처리 |
| 17 | DEV_010200_02 | /dev/sample/update.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | 리다이렉트(PRG) | SampleController.update (GenericController) | 수정 처리 |
| 18 | DEV_010200_02 | /dev/sample/ajaxSave.do | POST | Ajax form submit(동기, JSON) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | JSON {resultCd, message, ...} | SampleController.ajaxSave (GenericController) | 비동기 저장 |
| 19 | DEV_010200_02 | /dev/sample/view.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleView | SampleController.view (GenericController) | 상세 조회 |
| 20 | DEV_010200_02 | /dev/sample/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | SampleController.ajaxDelete (GenericController) | 비동기 삭제 |
| 21 | DEV_010200_03 | /dev/sample/view.do | POST | 화면 진입(GET/POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleView | SampleController.view (GenericController) | 상세 조회 |
| 22 | DEV_010200_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 23 | DEV_010200_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 24 | DEV_010200_03 | /file/imageFileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.imageFileList | 파일 ajax 목록 |
| 25 | DEV_010200_03 | /dev/sample/search.do | POST | 스크립트 처리 | - | ModelAndView → SampleList | SampleController.list (GenericController) | 목록 조회 |
| 26 | DEV_010200_03 | /dev/sample/list.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleList | SampleController.list (GenericController) | 목록 조회 |
| 27 | DEV_010200_03 | /dev/sample/regist.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleRegist | SampleController.regist (GenericController) | 등록 화면 |
| 28 | DEV_010200_03 | /dev/sample/modify.do | POST | form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | ModelAndView → SampleRegist | SampleController.modify (GenericController) | 수정 화면 |
| 29 | DEV_010200_03 | /dev/sample/delete.do | POST | confirm 후 form submit(POST) | sampleSj, sampleCn, useAt, sortSn, unityId, atchFileId | 리다이렉트(PRG) | SampleController.delete (GenericController) | 삭제 처리 |
| 30 | DEV_010200_03 | /dev/sample/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | SampleController.ajaxDelete (GenericController) | 비동기 삭제 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| DEV_010200_01 | list | /api/dev/sample | GET | ?srchSttusCdId&srchTy&srchWrd&srchUserNm&srchDeptNm&pageNo&pageSize&sort | { items: [pageSnAsc, pageSnDesc, sampleSj, useAt, updDt, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| DEV_010200_01 | /dev/sample/exceldown.do | /api/dev/sample/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_01 | /dev/sample/regist.do | /api/dev/sample/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_01 | /dev/sample/view.do | /api/dev/sample/{sampleId} | GET | path: sampleId | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_02 | sampleVO | /api/dev/sample/new | GET | - | { sampleVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_02 | /dev/sample/search.do | /api/dev/sample | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_02 | /dev/sample/delete.do | /api/dev/sample/{sampleId} | DELETE | path: sampleId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_03 | sampleVO | /api/dev/sample/{id} | GET | path: id | { sampleVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_03 | /dev/sample/search.do | /api/dev/sample | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| DEV_010200_03 | /dev/sample/regist.do | /api/dev/sample/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| DEV_010200_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| DEV_010200_01 | 엑셀 업로드 | goExcelUpload → /excel/upload.do 팝업(ExcelUpload.jsp) | xls/xlsx, 양식 고정 | 업로드 API + 검증 결과 응답 |
| DEV_010200_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| DEV_010200_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| DEV_010200_03 | 화면 출력 | goPrint → /print.do 팝업 | - | 인쇄 전용 CSS + window.print |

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

| 테이블 | 설명 | DEV_010200_01 | DEV_010200_02 | DEV_010200_03 | 비고 |
|---|---|---|---|---|---|
| TB_COCM_FILE | 첨부파일 | R | R | R |  |
| TB_COSY_CODE | 공통 코드 | R | R | R |  |
| TB_COSY_PSN_CLSF | 직급 | R | R | R |  |
| TB_COSY_PSN_DEPT | 부서 | R | R | R |  |
| TB_COSY_PSN_OFCPS | 직위 | R | R | R |  |
| TB_COSY_PSN_RSP | 직책 | R | R | R |  |
| TB_COSY_PSN_USER | 사용자 | R, U | R, U | R, U |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | U | U | U |  |
| TB_DEV_SAMPLE | 샘플용 게시판 | C, R, U, D | C, R, U, D | C, R, U, D |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| DEV_010200_01 | SampleController | SampleServiceImpl | SampleMapper | dev/sample/SampleMapper.xml |
| DEV_010200_02 | SampleController | SampleServiceImpl | SampleMapper | dev/sample/SampleMapper.xml |
| DEV_010200_03 | SampleController | SampleServiceImpl | SampleMapper | dev/sample/SampleMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/dev/sample | GET | SampleController.list → SampleServiceImpl → SampleMapper | ?srchSttusCdId&srchTy&srchWrd&srchUserNm&srchDeptNm&pageNo&pageSize&sort | { items: [pageSnAsc, pageSnDesc, sampleSj, useAt, updDt, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/sample/excel | GET | SampleController.exceldown → SampleServiceImpl → SampleMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/sample/new | GET | SampleController.regist → SampleServiceImpl → SampleMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/sample/{sampleId} | GET | SampleController.view → SampleServiceImpl → SampleMapper | path: sampleId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/sample/{sampleId} | DELETE | SampleController.delete → SampleServiceImpl → SampleMapper | path: sampleId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/dev/sample/{id} | GET | SampleController.view → SampleServiceImpl → SampleMapper | path: id | { sampleVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | DEV_010200_02 | 데이터 존재 여부에 따른 표시: !empty sampleVO.sampleId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | dev/sample/SampleRegist.jsp:L125 |
| BR-002 | DEV_010200_02 | 데이터 존재 여부에 따른 표시: !empty sampleVO.sampleId 일 때 [AJAX 삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | dev/sample/SampleRegist.jsp:L128 |
| BR-003 | DEV_010200_03 | 조건부 표시: sampleVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | dev/sample/SampleView.jsp:L99 |
| BR-004 | DEV_010200_03 | 조건부 표시: sampleVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | dev/sample/SampleView.jsp:L100 |
| BR-005 | DEV_010200_03 | 조건부 표시: sampleVO.calBtn 일 때 [AJAX 삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | dev/sample/SampleView.jsp:L101 |
| BR-006 | 전 화면 | sanctnAfterCall() — 전자결재 결과(완료/반려) 수신 시 업무 상태를 갱신한다 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SampleServiceImpl.java:L24 |
| BR-007 | 전 화면 | updateUserPw() — 사용자 비빌번호 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | UserServiceImpl.java:L40 |
| BR-008 | 전 화면 | userPwInitList() — 사용자 비빌번호 초기화 | 서버(ServiceImpl) | 백엔드 서비스 유지 | UserServiceImpl.java:L44 |
| BR-009 | 전 화면 | userSignUpdate() — 사용자 서명 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | UserServiceImpl.java:L60 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 제목(sampleSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | dev/sample/SampleRegist.jsp:L57 |
| 내용(sampleCn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | dev/sample/SampleRegist.jsp:L61 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | dev/sample/SampleRegist.jsp:L65 |
| 정렬번호(sortSn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | dev/sample/SampleRegist.jsp:L74 |
| 제목(sampleSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateSampleVO) | Zod 스키마 + 서버 @Valid | validator/dev/sample/Sample.xml |
| 내용(sampleCn) | 필수, 최대 2000자 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateSampleVO) | Zod 스키마 + 서버 @Valid | validator/dev/sample/Sample.xml |
| dev.guide.useAt(useAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateSampleVO) | Zod 스키마 + 서버 @Valid | validator/dev/sample/Sample.xml |
| 정렬번호(sortSn) | 필수, integer | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateSampleVO) | Zod 스키마 + 서버 @Valid | validator/dev/sample/Sample.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | resultCnt :   / serviceNm :   / groupId :   / message :   / unityId : | alert() → Toast | dev/sample/SampleList.jsp:L286 |
| MSG-002 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | dev/sample/SampleRegist.jsp:L163 |
| MSG-003 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | dev/sample/SampleRegist.jsp:L175 |
| MSG-004 | 알림 | 프린트 완료후 호출 평션 입니다. | alert() → Toast | dev/sample/SampleView.jsp:L124 |
| MSG-005 | 서버 | 사번 (user.userCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 이름 (user.userNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 부서 (user.deptNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 직위 (user.ofcpsNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 재직여부 (user.sttusCdNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 재작자 정보 (user.hffc.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |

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
- [ ] XSS: `<c:out>` 12곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: sampleId, excelTmplatNm, srchUserId, srchDeptId, sttusCdId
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
| DEV_010200_01 | /dev/sample/list.do, /dev/sample/search.do | /dev/sample | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010200_02 | /dev/sample/regist.do, /dev/sample/modify.do | /dev/sample/new , /dev/sample/:sampleId/edit | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |
| DEV_010200_03 | /dev/sample/view.do | /dev/sample/:id | MainLayout | 시스템관리자(ROLE_ADMIN) | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | DEV_010200_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | DEV_010200_01 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | DEV_010200_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | DEV_010200_01, DEV_010200_02, DEV_010200_03 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | DEV_010200_01 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | DEV_010200_01, DEV_010200_02, DEV_010200_03 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | DEV_010200_01 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | DEV_010200_02 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | DEV_010200_03 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | DEV_010200_02, DEV_010200_03 |  |
| 공통 | <ExcelUploadModal /> | goExcelUpload | DEV_010200_01 |  |
| 업무 | <SampleList /> | dev/sample/SampleList.jsp | DEV_010200_01 | 목록 |
| 업무 | <SampleRegist /> | dev/sample/SampleRegist.jsp | DEV_010200_02 | 등록·수정 |
| 업무 | <SampleView /> | dev/sample/SampleView.jsp | DEV_010200_03 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | DEV_010200_01 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | DEV_010200_01 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | DEV_010200_02, DEV_010200_03 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | DEV_010200_01, DEV_010200_02, DEV_010200_03 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-005 | DEV_010200_02 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-007 | 엑셀 업로드 양식·검증 규칙 차이 | 중 | 중 | 현행 양식/검증 규칙 문서화 후 동일 적용 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | DEV_010200_01, DEV_010200_02, DEV_010200_03 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| DEV_010200_01 | REQ-FN-DEV_010200_01-001 — 검색 조건(상태, 검색구분, 검색어, 등록자, 부서)으로 샘플게시판 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-002 — '총 n 건' 목록에 순차, 역순, 제목, 사용여부, 등록일, 등록자, 상태 컬럼을 표시해야 한다 (정렬: 제목, 사용여부, 등록일, 등록자, 상태) · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-003 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-004 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-005 — [검색] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-006 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-007 — [엑셀다운 다중 시트] 기능을 제공해야 한다 — 처리(exceldown2) (/dev/sample/exceldown2.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-008 — [JXLS 엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldownJxls.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-009 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-010 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-011 — [엑셀업로드 파일저장] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-012 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-013 — [엑셀다운 다중 시트] 기능을 제공해야 한다 — 처리(exceldown2) (/dev/sample/exceldown2.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-014 — [JXLS 엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldownJxls.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-015 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-016 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-017 — [엑셀업로드 파일저장] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-018 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-019 — [엑셀다운 다중 시트] 기능을 제공해야 한다 — 처리(exceldown2) (/dev/sample/exceldown2.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-020 — [JXLS 엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/dev/sample/exceldownJxls.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-021 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-022 — [엑셀업로드] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-023 — [엑셀업로드 파일저장] 기능을 제공해야 한다 — 엑셀업로드 화면 (/excel/upload.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-024 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-SC-DEV_010200_01-028 — 버튼유형(COM_020) 권한에 따라 [검색, 엑셀다운, 엑셀다운 다중 시트, JXLS 엑셀다운, 신규등록, 엑셀업로드, 엑셀업로드 파일저장] 버튼 노출을 제어하고(useAuth) | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-029 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_01 | REQ-FN-DEV_010200_01-030 — 엑셀 업로드(양식 다운로드·검증·일괄 등록)를 공통 엑셀 업로드 모달과 업로드 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-001 — 제목, 내용, 사용여부, 정렬번호, image, 파일첨부 항목을 입력·수정해야 한다 (필수: 제목, 내용, 사용여부, 정렬번호). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-002 — [페이지 목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-003 — [목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-004 — [초기화] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-005 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/dev/sample/insert.do, /dev/sample/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-006 — [결재요청] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/dev/sample/insert.do, /dev/sample/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/dev/sample/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-008 — [AJAX 저장] 기능을 제공해야 한다 — 비동기 저장, 상세 조회 (/dev/sample/ajaxSave.do, /dev/sample/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-009 — [AJAX 삭제] 기능을 제공해야 한다 — 비동기 삭제, 목록 조회 (/dev/sample/ajaxDelete.do, /dev/sample/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-BR-DEV_010200_02-013 — 필수 항목(제목, 내용, 사용여부, 정렬번호) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-SC-DEV_010200_02-014 — 버튼유형(COM_020) 권한에 따라 [페이지 목록, 목록, 초기화, 저장, 결재요청, 삭제, AJAX 저장, AJAX 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-015 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_02 | REQ-FN-DEV_010200_02-016 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-001 — 제목, 내용, 사용여부, 정렬번호, image, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-002 — [페이지 목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-003 — [뒤로가기] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/dev/sample/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-005 — [프린트] 기능을 제공해야 한다 — 처리(print) (/print.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-006 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/dev/sample/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-007 — [수정] 기능을 제공해야 한다 — 수정 화면 (/dev/sample/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-008 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/dev/sample/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-009 — [AJAX 삭제] 기능을 제공해야 한다 — 비동기 삭제, 목록 조회 (/dev/sample/ajaxDelete.do, /dev/sample/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-SC-DEV_010200_03-013 — 버튼유형(COM_020) 권한에 따라 [페이지 목록, 뒤로가기, 목록, 프린트, 신규등록, 수정, 삭제, AJAX 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-014 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-015 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| DEV_010200_03 | REQ-FN-DEV_010200_03-016 — 화면 출력(인쇄) 기능을 인쇄 전용 레이아웃으로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
