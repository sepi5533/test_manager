# JSP → React 전환 요구사항 정의서 — CPS_010310 사무점검 현황

> 근거: `blueit/docs/screen_analize.pdf` 4.12 내부통제 점검(현업(집행)부서) No.116 · 메뉴 ID CPS_010310 · 진입 URL `/cpoc/sttus/list.do`  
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
| 포함 범위 | CPS_010310 메뉴(내부통제 점검 > 사무지도점검 > 사무점검 현황) 화면 JSP 13본: CpocSttusList, CpocSttusRegist, CpocSttusView, CpocResultChkDeptListPopup, CpocResultChkRegistPopup, CpocResultChkViewPopup, CpocResultEdcRegistPopup, CpocResultEdcViewPopup, CpocResultList, CpocResultPopupList, CpocResultPopupView, CpocResultRegist, CpocResultView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사무지도점검 상태 | 공통코드 CPW_212 — 작성, 회수, 결재진행, 결재반려, 승인요청, 승인반려, 이행조치, 완료 |
| 점검부서결과 | 공통코드 CPW_213 — 양호, 미흡, 불량, 미점검 |
| 교육부서결과 | 공통코드 CPW_214 — 실시, 미실시 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPS_010310_01 | 사무점검 현황 목록 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/sttus/CpocSttusList.jsp | /cpoc/sttus/list.do, /cpoc/sttus/search.do | CpocSttusController.list(), CpocSttusController.list() | 목록 | N | 유지 | 상 | 중 | 엑셀 다운로드 |
| CPS_010310_02 | 사무점검 현황 등록/수정 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/sttus/CpocSttusRegist.jsp | /cpoc/sttus/modify.do | CpocSttusController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPS_010310_03 | 사무점검 현황 상세 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/sttus/CpocSttusView.jsp | /cpoc/sttus/view.do | CpocSttusController.view() | 상세 | N | 유지 | 상 | 상 | 첨부파일 |
| CPS_010310_04 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultChkDeptListPopup.jsp | /cpoc/result/popup/chkResultDeptList.do, /cpoc/result/popup/chkResultDeptSearch.do | CpocResultController.chkResultDeptList(), CpocResultController.chkResultDeptList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPS_010310_05 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultChkRegistPopup.jsp | /cpoc/result/popup/chkModify.do, /cpoc/result/popup/chkUpdate.do | CpocResultController.chkModify(), CpocResultController.chkUpdate() | 팝업 | N | 개선(모달) | 상 | 중 | 첨부파일 |
| CPS_010310_06 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultChkViewPopup.jsp | /cpoc/result/popup/chkView.do | CpocResultController.chkView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPS_010310_07 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultEdcRegistPopup.jsp | /cpoc/result/popup/edcModify.do, /cpoc/result/popup/edcUpdate.do | CpocResultController.edcModify(), CpocResultController.edcUpdate() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPS_010310_08 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultEdcViewPopup.jsp | /cpoc/result/popup/edcView.do | CpocResultController.edcView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPS_010310_09 | 사무점검 현황 목록 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultList.jsp | /cpoc/result/list.do, /cpoc/result/search.do | CpocResultController.list(), CpocResultController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPS_010310_10 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultPopupList.jsp | /cpoc/result/popup/list.do | CpocResultController.popupList() | 팝업 | N | 개선(모달) | 상 | 상 |  |
| CPS_010310_11 | 사무점검 현황 팝업 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultPopupView.jsp | /cpoc/result/popup/view.do | CpocResultController.popupView() | 팝업 | N | 개선(모달) | 상 | 상 | 첨부파일 |
| CPS_010310_12 | 사무점검 현황 등록/수정 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultRegist.jsp | /cpoc/result/regist.do, /cpoc/result/modify.do | CpocResultController.regist(), CpocResultController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일 |
| CPS_010310_13 | 사무점검 현황 상세 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 | /WEB-INF/jsp/cpoc/result/CpocResultView.jsp | /cpoc/result/view.do | CpocResultController.view() | 상세 | N | 유지 | 상 | 상 | 첨부파일 |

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
| /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp | 업무 공통 조각 화면(IncCpocPlanView) | 17 | <IncCpocPlanView /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |
| /WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp | 업무 공통 조각 화면(IncCpocResultView) | 10 | <IncCpocResultView /> |
| /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | 11 | <FileUpload multiple /> |

## 3. 화면 상세 분석

### 3.1 [CPS_010310_01] 사무점검 현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_01 / 사무점검 현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cpoc/sttus/CpocSttusList.jsp (170 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpoc/sttus/list.do); CpocSttusController.list → /cpoc/sttus/list.do; CpocSttusController.list → /cpoc/sttus/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 점검기간, ~, 사후관리여부, 결과상태, 근무지원여부, 사용경비여부, 이행조치여부, 조회기준, 검색구분, 검색어, 조회 버튼 | 검색 조건 11개 · 조회 시 goAction/ajax 호출 | cpoc/sttus/CpocSttusList.jsp:L8-L92 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(14개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cpoc/sttus/CpocSttusList.jsp:L101-L158 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/sttus/CpocSttusList.jsp:L159 |
| 버튼 영역 | 검색, 상세엑셀다운, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/sttus/CpocSttusList.jsp:L86-L96 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchChkYm | 텍스트 | N | - | - | ${cpocSttusVO.srchChkYm} | - | 검색 조건 · L12 |
| 2 | 점검기간 | srchChkBgnde | 날짜 | N | - | date | ${cpocSttusVO.srchChkBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchChkEndde | 날짜 | N | - | date | ${cpocSttusVO.srchChkEndde} | - | 검색 조건 · L19 |
| 4 | 사후관리여부 | srchFlpmnAt | 선택(콤보) | N | 전체 | - | ${cpocSttusVO.srchFlpmnAt} | 고정 옵션 | 검색 조건 · L24 |
| 5 | 결과상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpocSttusVO.srchSttusCdId} | 공통코드 CPW_212(사무지도점검 상태) | 검색 조건 · L34 |
| 6 | 근무지원여부 | srchWorktAt | 선택(콤보) | N | 전체 | - | ${cpocSttusVO.srchWorktAt} | 고정 옵션 | 검색 조건 · L39 |
| 7 | 사용경비여부 | srchExpnAt | 선택(콤보) | N | 전체 | - | ${cpocSttusVO.srchExpnAt} | 고정 옵션 | 검색 조건 · L48 |
| 8 | 이행조치여부 | srchRprtAt | 선택(콤보) | N | 전체 | - | ${cpocSttusVO.srchRprtAt} | 고정 옵션 | 검색 조건 · L57 |
| 9 | 조회기준 | srchViewType | 라디오 | N | - | - | ${cpocSttusVO.srchViewType} | - | 검색 조건 · L68 |
| 10 | 검색구분 | srchTy | 선택(콤보) | N | 부서명 | - | ${cpocSttusVO.srchTy} | 고정 옵션 | 검색 조건 · L75 |
| 11 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocSttusVO.srchWrd} | - | 검색 조건 · L82 |
| 12 | 점검년월 | chkYm | 출력(그리드) | - | - | - | ${list[].chkYm} | - | 목록 표 #1 L101 · 정렬키 CHK_YM |
| 13 | 센터명 | reprtDeptNm | 출력(그리드) | - | - | - | ${list[].reprtDeptNm} | - | 목록 표 #1 L101 · 정렬키 REPRT_DEPT_NM |
| 14 | 점검기간 | chkBgnde | 출력(그리드) | - | - | - | ${list[].chkBgnde} | - | 목록 표 #1 L101 · 정렬키 CHK_BGNDE, CHK_ENDDE |
| 15 | 점검대상부서 | chkDeptCnt | 출력(그리드) | - | - | - | ${list[].chkDeptCnt} | - | 목록 표 #1 L101 · 정렬키 CHK_DEPT_CNT |
| 16 | 결과상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L101 · 정렬키 STTUS_CD_ID |
| 17 | 최종보고상태 | rprtSttusCdNm | 출력(그리드) | - | - | - | ${list[].rprtSttusCdNm} | - | 목록 표 #1 L101 · 정렬키 RPRT_STTUS_CD_ID |
| 18 | 근무지원(건) | workCnt | 출력(그리드) | - | - | - | ${list[].workCnt} | - | 목록 표 #1 L101 · 정렬키 WORK_CNT |
| 19 | 사용경비(건) | expnsCnt | 출력(그리드) | - | - | - | ${list[].expnsCnt} | - | 목록 표 #1 L101 · 정렬키 EXPNS_CNT |
| 20 | 조치요구 | flmgComptCnt | 출력(그리드) | - | - | - | ${list[].flmgComptCnt} | - | 목록 표 #1 L101 |
| 21 | 사후관리 | flmgAllCnt | 출력(그리드) | - | - | - | ${list[].flmgAllCnt} | - | 목록 표 #1 L101 |
| 22 | 완료 | flpmnComptCnt | 출력(그리드) | - | - | - | ${list[].flpmnComptCnt} | - | 목록 표 #1 L101 · 정렬키 FLMG_COMPT_CNT |
| 23 | 전체 | flpmnAllCnt | 출력(그리드) | - | - | - | ${list[].flpmnAllCnt} | - | 목록 표 #1 L101 · 정렬키 FLMG_ALL_CNT |
| 24 | 완료 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L101 · 정렬키 FLPMN_COMPT_CNT |
| 25 | 전체 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L101 · 정렬키 FLPMN_ALL_CNT |
| 26 | planId | planId | hidden | - | - | - | ${cpocSttusVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpoc/sttus/search.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/sttus/CpocSttusList.jsp:L86 |
| 2 | 상세엑셀다운 | click | 사무점검 현황 등록 상세 엑셀다운 | form submit(POST) | /cpoc/sttus/dtlexceldown.do / goAction | 엑셀 파일 다운로드 | cpoc/sttus/CpocSttusList.jsp:L95 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cpoc/sttus/exceldown.do / goAction | 엑셀 파일 다운로드 | cpoc/sttus/CpocSttusList.jsp:L96 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpoc/sttus/view.do / fn_view | 페이지 이동(새로고침) | cpoc/sttus/CpocSttusList.jsp:L101 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L141 |
| <spring:message> | 다국어 메시지 키 44건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocSttusVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_212"> | 공통코드 CPW_212(사무지도점검 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_212" /> + /api/codes/CPW_212 | L34 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L159 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L86 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L159 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L122 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |

화면 스크립트 함수: `fn_view()` L165

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 엑셀 다운로드 (/cpoc/sttus/dtlexceldown.do) | 호출 | planId | 파일 다운로드 | React: Blob 다운로드 |
| 엑셀 다운로드 (/cpoc/sttus/exceldown.do) | 호출 | planId | 파일 다운로드 | React: Blob 다운로드 |
| CpocSttusView (/cpoc/sttus/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_01-001 | FN | 검색 조건(점검년월, 점검기간, ~, 사후관리여부, 결과상태, 근무지원여부, 사용경비여부, 이행조치여부, 조회기준, 검색구분, 검색어)으로 사무점검 현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_010310_01-002 | FN | '검색 결과 총 n 건' 목록에 점검년월, 센터명, 점검기간, 점검대상부서, 결과상태, 최종보고상태, 근무지원(건), 사용경비(건), 조치요구, 사후관리, 완료, 전체, 완료, 전체 컬럼을 표시해야 한다 (정렬: 점검년월, 센터명, 점검기간, 점검대상부서, 결과상태, 최종보고상태, 근무지원(건), 사용경비(건), 완료, 전체, 완료, 전체) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/sttus/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010310_01-004 | FN | [상세엑셀다운] 기능을 제공해야 한다 — 사무점검 현황 등록 상세 엑셀다운 (/cpoc/sttus/dtlexceldown.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010310_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpoc/sttus/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010310_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_010310_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_010310_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cpoc/sttus/list.do, /cpoc/sttus/search.do, /cpoc/sttus/dtlexceldown.do, /cpoc/sttus/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 상세엑셀다운, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPS_010310_02] 사무점검 현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_02 / 사무점검 현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpoc/sttus/CpocSttusRegist.jsp (1022 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /file/fileUpload.do, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocSttusController.modify → /cpoc/sttus/modify.do |
| 호출 파라미터 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(7개 컬럼) | - | cpoc/sttus/CpocSttusRegist.jsp:L28-L114 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cpoc/sttus/CpocSttusRegist.jsp:L124-L173 |
| 목록 영역 — 표 #3 | 그리드(11개 컬럼) | - | cpoc/sttus/CpocSttusRegist.jsp:L193-L273 |
| 목록 영역 — 표 #4 | 그리드(9개 컬럼) | - | cpoc/sttus/CpocSttusRegist.jsp:L281-L346 |
| 목록 영역 — 표 #5 | 그리드(7개 컬럼) | - | cpoc/sttus/CpocSttusRegist.jsp:L357-L411 |
| 목록 영역 — 표 #6 | 그리드(8개 컬럼) | - | cpoc/sttus/CpocSttusRegist.jsp:L422-L477 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpoc/sttus/CpocSttusRegist.jsp:L179 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/sttus/CpocSttusRegist.jsp:L236 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/sttus/CpocSttusRegist.jsp:L253 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/sttus/CpocSttusRegist.jsp:L323 |
| 버튼 영역 | 접기/펼치기, 추가, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/sttus/CpocSttusRegist.jsp:L17-L564 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획부서 | planChkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planChkDeptNm} | - | 목록 표 #1 L28 |
| 2 | 점검자 | planInsctrNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planInsctrNm} | - | 목록 표 #1 L28 |
| 3 | 결과부서 | chkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptNm} | - | 목록 표 #1 L28 |
| 4 | 점검자 | insctrId | 출력(그리드) | - | - | - | ${resultChkdlist[].insctrId} | - | 목록 표 #1 L28 |
| 5 | 점검결과 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 6 | 상세정보 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 7 | 완료여부 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 8 | 계획부서 | planEdcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].planEdcDeptNm} | - | 목록 표 #2 L124 |
| 9 | 결과부서 | edcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptNm} | - | 목록 표 #2 L124 |
| 10 | 교육자 | tcherId | 출력(그리드) | - | - | - | ${resultEdcdlist[].tcherId} | - | 목록 표 #2 L124 |
| 11 | 교육결과 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L124 |
| 12 | 상세정보 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L124 |
| 13 | 삭제 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L124 |
| 14 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flmgdlist[].flmgDeptNm} | - | 목록 표 #3 L193 |
| 15 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flmgdlist[].flmgSeqNo} | - | 목록 표 #3 L193 |
| 16 | 보완조치 요구내용 | requstCn | 출력(그리드) | - | - | - | ${flmgdlist[].requstCn} | - | 목록 표 #3 L193 |
| 17 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgUnityId} | - | 목록 표 #3 L193 |
| 18 | 조치결과 | resultCdNm | 출력(그리드) | - | - | - | ${flmgdlist[].resultCdNm} | - | 목록 표 #3 L193 |
| 19 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flmgdlist[].managtDe} | - | 목록 표 #3 L193 |
| 20 | 조치결과내용 | managtResultCn | 출력(그리드) | - | - | - | ${flmgdlist[].managtResultCn} | - | 목록 표 #3 L193 |
| 21 | 증적파일 | resultUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].resultUnityId} | - | 목록 표 #3 L193 |
| 22 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flmgdlist[].exmntCn} | - | 목록 표 #3 L193 |
| 23 | 검토결과 | flmgSttusCdId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgSttusCdId} | - | 목록 표 #3 L193 |
| 24 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flmgdlist[].exmntDt} | - | 목록 표 #3 L193 |
| 25 | 점검대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnDeptNm} | - | 목록 표 #4 L281 |
| 26 | 번호 | flpmnSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSeqNo} | - | 목록 표 #4 L281 |
| 27 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flpmndlist[].managtDe} | - | 목록 표 #4 L281 |
| 28 | 사후조치결과 | managtCn | 출력(그리드) | - | - | - | ${flpmndlist[].managtCn} | - | 목록 표 #4 L281 |
| 29 | 증적파일 | unityId | 출력(그리드) | - | - | - | ${flpmndlist[].unityId} | - | 목록 표 #4 L281 |
| 30 | 조치상태 | flpmnSttusCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdNm} | - | 목록 표 #4 L281 |
| 31 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flpmndlist[].exmntCn} | - | 목록 표 #4 L281 |
| 32 | 검토결과 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #4 L281 |
| 33 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flpmndlist[].exmntDt} | - | 목록 표 #4 L281 |
| 34 | 부서 | workDeptNm | 출력(그리드) | - | - | - | ${workdlist[].workDeptNm} | - | 목록 표 #5 L357 |
| 35 | 파견일자 | dsptcDe | 출력(그리드) | - | - | - | ${workdlist[].dsptcDe} | - | 목록 표 #5 L357 |
| 36 | 파견근무자 | workDeptId | 출력(그리드) | - | - | - | ${workdlist[].workDeptId} | - | 목록 표 #5 L357 |
| 37 | 지원일수 | workspCnt | 출력(그리드) | - | - | - | ${workdlist[].workspCnt} | - | 목록 표 #5 L357 |
| 38 | 사유 | workspCn | 출력(그리드) | - | - | - | ${workdlist[].workspCn} | - | 목록 표 #5 L357 |
| 39 | 비고 | workspRm | 출력(그리드) | - | - | - | ${workdlist[].workspRm} | - | 목록 표 #5 L357 |
| 40 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L357 |
| 41 | 부서 | expnDeptNm | 출력(그리드) | - | - | - | ${expndlist[].expnDeptNm} | - | 목록 표 #6 L422 |
| 42 | 식비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #6 L422 |
| 43 | 교통비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #6 L422 |
| 44 | 숙박비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #6 L422 |
| 45 | 기타 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #6 L422 |
| 46 | 합계 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #6 L422 |
| 47 | 비고 | expnsRm | 출력(그리드) | - | - | - | ${expndlist[].expnsRm} | - | 목록 표 #6 L422 |
| 48 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #6 L422 |
| 49 | planId | planId | hidden | - | - | - | ${cpocSttusVO.planId} | - | 화면 간 전달 값 · L8 |
| 50 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpocSttusVO.sttusCdId} | - | 화면 간 전달 값 · L9 |
| 51 | chkDeptIdArr | chkDeptIdArr | hidden | - | - | - | ${cpocSttusVO.chkDeptIdArr} | - | 화면 간 전달 값 · L91 |
| 52 | chkDeptBgndeArr | chkDeptBgndeArr | hidden | - | - | - | ${cpocSttusVO.chkDeptBgndeArr} | - | 화면 간 전달 값 · L92 |
| 53 | chkDeptNmArr | chkDeptNmArr | hidden | - | - | - | ${cpocSttusVO.chkDeptNmArr} | - | 화면 간 전달 값 · L93 |
| 54 | insctrId | insctrId | hidden | - | - | - | ${cpocSttusVO.insctrId} | - | 화면 간 전달 값 · L96 |
| 55 | edcDeptIdArr | edcDeptIdArr | hidden | - | - | - | ${cpocSttusVO.edcDeptIdArr} | - | 화면 간 전달 값 · L151 |
| 56 | edcDeptBgndeArr | edcDeptBgndeArr | hidden | - | - | - | ${cpocSttusVO.edcDeptBgndeArr} | - | 화면 간 전달 값 · L152 |
| 57 | edcDeptNmArr | edcDeptNmArr | hidden | - | - | - | ${cpocSttusVO.edcDeptNmArr} | - | 화면 간 전달 값 · L153 |
| 58 | tcherId | tcherId | hidden | - | - | - | ${cpocSttusVO.tcherId} | - | 화면 간 전달 값 · L156 |
| 59 | workDeptIdArr | workDeptIdArr | hidden | - | - | - | ${cpocSttusVO.workDeptIdArr} | - | 화면 간 전달 값 · L383 |
| 60 | workDeptBgndeArr | workDeptBgndeArr | hidden | - | - | - | ${cpocSttusVO.workDeptBgndeArr} | - | 화면 간 전달 값 · L384 |
| 61 | workSeqNoArr | workSeqNoArr | hidden | - | - | - | ${cpocSttusVO.workSeqNoArr} | - | 화면 간 전달 값 · L385 |
| 62 | dsptcerIdArr | dsptcerIdArr | hidden | - | - | - | ${cpocSttusVO.dsptcerIdArr} | - | 화면 간 전달 값 · L393 |
| 63 | dsptcerBgndeArr | dsptcerBgndeArr | hidden | - | - | - | ${cpocSttusVO.dsptcerBgndeArr} | - | 화면 간 전달 값 · L394 |
| 64 | expnDeptIdArr | expnDeptIdArr | hidden | - | - | - | ${cpocSttusVO.expnDeptIdArr} | - | 화면 간 전달 값 · L450 |
| 65 | expnDeptBgndeArr | expnDeptBgndeArr | hidden | - | - | - | ${cpocSttusVO.expnDeptBgndeArr} | - | 화면 간 전달 값 · L451 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/sttus/CpocSttusRegist.jsp:L17 |
| 2 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/sttus/CpocSttusRegist.jsp:L122 |
| 3 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/sttus/CpocSttusRegist.jsp:L353 |
| 4 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/sttus/CpocSttusRegist.jsp:L418 |
| 5 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/sttus/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/sttus/CpocSttusRegist.jsp:L481 |
| 6 | 저장 | click | 수정 처리 | form submit(POST) | /cpoc/sttus/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/sttus/CpocSttusRegist.jsp:L482, cpoc/sttus/CpocSttusRegist.jsp:L738 |
| 7 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/sttus/CpocSttusRegist.jsp:L532 |
| 8 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/sttus/CpocSttusRegist.jsp:L564 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.comptAt == 'Y'}"> | 조건부 표시 — r.comptAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L107 |
| JSTL <c:if> | <c:if test="${r.comptAt == 'N'}"> | 조건부 표시 — r.comptAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L108 |
| JSTL <c:if> | <c:if test="${empty r.planEdcDeptId}"> | 데이터 존재 여부에 따른 표시 — empty r.planEdcDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L166 |
| JSTL <c:if> | <c:if test="${r.flmgSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flmgSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L263 |
| JSTL <c:if> | <c:if test="${r.flmgSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flmgSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L264 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L336 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L337 |
| JSTL <c:forEach> | <c:forEach items="${resultChkdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L81 |
| JSTL <c:forEach> | <c:forEach items="${resultEdcdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L144 |
| JSTL <c:forEach> | <c:forEach items="${flmgdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L223 |
| JSTL <c:forEach> | <c:forEach items="${flpmndlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L307 |
| <spring:message> | 다국어 메시지 키 104건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L14 |
| <form:form> | <form:form commandName="cpocSttusVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 17건 (planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| 커스텀 태그 <ct:comm> | <ct:comm id="chkResultCdIdArr_${r.chkDeptId}" queryKey="selectCodeList" paramVal="CPW_213"> | 공통코드 CPW_213(점검부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_213" /> + /api/codes/CPW_213 | L100 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcResultCdIdArr_${r.edcDeptId}" queryKey="selectCodeList" paramVal="CPW_214"> | 공통코드 CPW_214(교육부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_214" /> + /api/codes/CPW_214 | L160 |
| 커스텀 태그 <ct:comm> | <ct:comm id="" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L625 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L179 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L236 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L253 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L323 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L20 |
| <validator:javascript> | <validator:javascript formName="cpocSttusVO" staticJavascript="false" xhtml="true" cdata=" | Commons Validator 클라이언트 검증 스크립트 생성(cpocSttusVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L481 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L640 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L179 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L741 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L764 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L584 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L122 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L39 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L575 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L406 |
| 입력 마스킹 | 인라인 <script> 함수 | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L397 |

화면 스크립트 함수: `fn_chkResultRegPopup()` L581, `fn_setChkResultDept()` L588, `fn_edcResultRegPopup()` L595, `fn_setEdcResultDept()` L602, `fn_setEdcDept()` L609, `fn_getRemoveEdcDept()` L646, `fn_setWorkDept()` L662, `fn_setDsptcerUserInfo()` L690, `fn_setExpnDept()` L698, `fn_sumAmCal()` L714, `fn_save()` L738

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpocSttusList (/cpoc/sttus/list.do) | 이동 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cpoc/sttus/update.do) | 처리 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 처리(ajaxEdcDeptInsert) (/cpoc/result/ajaxEdcDeptInsert.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxEdcDeptDelete) (/cpoc/result/ajaxEdcDeptDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FindUserPopup (/find/user/list.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_02-001 | FN | '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_02-002 | FN | '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_02-003 | FN | '표 #3' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010310_02-004 | FN | '표 #4' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPS_010310_02-005 | FN | '표 #5' 목록에 부서, 파견일자, 파견근무자, 지원일수, 사유, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPS_010310_02-006 | FN | '표 #6' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #6, ③ |
| REQ-FN-CPS_010310_02-007 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010310_02-008 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010310_02-009 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010310_02-010 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_010310_02-011 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/sttus/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_010310_02-012 | FN | [저장] 기능을 제공해야 한다 — 수정 처리 (/cpoc/sttus/update.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPS_010310_02-013 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-7 |
| REQ-FN-CPS_010310_02-014 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-8 |
| REQ-UI-CPS_010310_02-015 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPS_010310_02-016 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_010310_02-017 | DT | 화면에서 사용하는 서버 요청 9건(/cpoc/sttus/modify.do, /file/fileUpload.do, /file/fileList.do, /cpoc/sttus/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010310_02-018 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_010310_02-019 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 추가, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_02-020 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.3 [CPS_010310_03] 사무점검 현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_03 / 사무점검 현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cpoc/sttus/CpocSttusView.jsp (367 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocSttusController.view → /cpoc/sttus/view.do |
| 호출 파라미터 | planId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(11개 컬럼) | - | cpoc/sttus/CpocSttusView.jsp:L33-L113 |
| 목록 영역 — 표 #2 | 그리드(9개 컬럼) | - | cpoc/sttus/CpocSttusView.jsp:L121-L186 |
| 목록 영역 — 표 #3 | 그리드(7개 컬럼) | - | cpoc/sttus/CpocSttusView.jsp:L194-L243 |
| 목록 영역 — 표 #4 | 그리드(7개 컬럼) | - | cpoc/sttus/CpocSttusView.jsp:L251-L337 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/sttus/CpocSttusView.jsp:L76 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/sttus/CpocSttusView.jsp:L93 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/sttus/CpocSttusView.jsp:L163 |
| 버튼 영역 | 접기/펼치기, 목록, 수정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/sttus/CpocSttusView.jsp:L14-L343 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flmgdlist[].flmgDeptNm} | - | 목록 표 #1 L33 |
| 2 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flmgdlist[].flmgSeqNo} | - | 목록 표 #1 L33 |
| 3 | 보완조치 요구내용 | requstCn | 출력(그리드) | - | - | - | ${flmgdlist[].requstCn} | - | 목록 표 #1 L33 |
| 4 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgUnityId} | - | 목록 표 #1 L33 |
| 5 | 조치결과 | resultCdNm | 출력(그리드) | - | - | - | ${flmgdlist[].resultCdNm} | - | 목록 표 #1 L33 |
| 6 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flmgdlist[].managtDe} | - | 목록 표 #1 L33 |
| 7 | 조치결과내용 | managtResultCn | 출력(그리드) | - | - | - | ${flmgdlist[].managtResultCn} | - | 목록 표 #1 L33 |
| 8 | 증적파일 | resultUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].resultUnityId} | - | 목록 표 #1 L33 |
| 9 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flmgdlist[].exmntCn} | - | 목록 표 #1 L33 |
| 10 | 검토결과 | flmgSttusCdId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgSttusCdId} | - | 목록 표 #1 L33 |
| 11 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flmgdlist[].exmntDt} | - | 목록 표 #1 L33 |
| 12 | 점검대상부서 | flpmnDeptNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnDeptNm} | - | 목록 표 #2 L121 |
| 13 | 번호 | flpmnSeqNo | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSeqNo} | - | 목록 표 #2 L121 |
| 14 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flpmndlist[].managtDe} | - | 목록 표 #2 L121 |
| 15 | 사후조치결과 | managtCn | 출력(그리드) | - | - | - | ${flpmndlist[].managtCn} | - | 목록 표 #2 L121 |
| 16 | 증적파일 | unityId | 출력(그리드) | - | - | - | ${flpmndlist[].unityId} | - | 목록 표 #2 L121 |
| 17 | 조치상태 | flpmnSttusCdNm | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdNm} | - | 목록 표 #2 L121 |
| 18 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flpmndlist[].exmntCn} | - | 목록 표 #2 L121 |
| 19 | 검토결과 | flpmnSttusCdId | 출력(그리드) | - | - | - | ${flpmndlist[].flpmnSttusCdId} | - | 목록 표 #2 L121 |
| 20 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flpmndlist[].exmntDt} | - | 목록 표 #2 L121 |
| 21 | 부서 | workDeptNm | 출력(그리드) | - | - | - | ${workdlist[].workDeptNm} | - | 목록 표 #3 L194 |
| 22 | 번호 | workSeqNo | 출력(그리드) | - | - | - | ${workdlist[].workSeqNo} | - | 목록 표 #3 L194 |
| 23 | 파견일자 | dsptcDe | 출력(그리드) | - | - | - | ${workdlist[].dsptcDe} | - | 목록 표 #3 L194 |
| 24 | 파견근무자 | dsptcerNm | 출력(그리드) | - | - | - | ${workdlist[].dsptcerNm} | - | 목록 표 #3 L194 |
| 25 | 지원일수 | workspCnt | 출력(그리드) | - | - | - | ${workdlist[].workspCnt} | - | 목록 표 #3 L194 |
| 26 | 사유 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L194 |
| 27 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L194 |
| 28 | 부서 | expnDeptNm | 출력(그리드) | - | - | - | ${expndlist[].expnDeptNm} | - | 목록 표 #4 L251 |
| 29 | 식비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L251 |
| 30 | 교통비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L251 |
| 31 | 숙박비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L251 |
| 32 | 기타 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L251 |
| 33 | 합계 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L251 |
| 34 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L251 |
| 35 | planId | planId | hidden | - | - | - | ${cpocSttusVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/sttus/CpocSttusView.jsp:L14 |
| 2 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/sttus/CpocSttusView.jsp:L23 |
| 3 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpoc/sttus/search.do / goSrchList | 화면 내 처리 | cpoc/sttus/CpocSttusView.jsp:L341 |
| 4 | 수정 | click | 수정 화면 | form submit(POST) | /cpoc/sttus/modify.do / goAction | 페이지 이동(새로고침) | cpoc/sttus/CpocSttusView.jsp:L343 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.flmgSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flmgSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L103 |
| JSTL <c:if> | <c:if test="${r.flmgSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flmgSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L104 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L176 |
| JSTL <c:if> | <c:if test="${r.flpmnSttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.flpmnSttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L177 |
| JSTL <c:if> | <c:if test="${fn:length(expndlist) > 0}"> | 조건부 표시 — fn:length(expndlist) > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L310 |
| JSTL <c:if> | <c:if test="${cpocSttusVO.calBtn}"> | 조건부 표시 — cpocSttusVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L342 |
| JSTL <c:set> | <c:set var="sumCgffdAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L273 |
| JSTL <c:set> | <c:set var="sumTrnsportAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L274 |
| JSTL <c:set> | <c:set var="sumStayngAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L275 |
| JSTL <c:set> | <c:set var="sumEtcAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L276 |
| JSTL <c:set> | <c:set var="totalSumAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L277 |
| JSTL <c:set> | <c:set var="sumCgffdAm" value="${sumCgffdAm+r.cgffdAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L280 |
| JSTL <c:set> | <c:set var="sumTrnsportAm" value="${sumTrnsportAm+r.trnsportAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L281 |
| JSTL <c:set> | <c:set var="sumStayngAm" value="${sumStayngAm+r.stayngAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L282 |
| JSTL <c:forEach> | <c:forEach items="${flmgdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L63 |
| JSTL <c:forEach> | <c:forEach items="${flpmndlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L147 |
| JSTL <c:forEach> | <c:forEach items="${workdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L216 |
| JSTL <c:forEach> | <c:forEach items="${expndlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L279 |
| <spring:message> | 다국어 메시지 키 49건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpocSttusVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L76 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L93 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L163 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L17 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocResultView)) | <IncCpocResultView /> | L26 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L343 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L356 |

화면 스크립트 함수: `fn_chkResultViewPopup()` L353, `fn_edcResultViewPopup()` L360

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocSttusList (/cpoc/sttus/search.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocSttusRegist (/cpoc/sttus/modify.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_03-001 | FN | '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_03-002 | FN | '표 #2' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_03-003 | FN | '표 #3' 목록에 부서, 번호, 파견일자, 파견근무자, 지원일수, 사유, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010310_03-004 | FN | '표 #4' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPS_010310_03-005 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010310_03-006 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010310_03-007 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/sttus/search.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010310_03-008 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/sttus/modify.do). | 유지 | 상 | ④-4 |
| REQ-DT-CPS_010310_03-009 | DT | 화면에서 사용하는 서버 요청 6건(/cpoc/sttus/view.do, /file/fileList.do, /cpoc/sttus/search.do, /cpoc/sttus/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010310_03-010 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_010310_03-011 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_03-012 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.4 [CPS_010310_04] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_04 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultChkDeptListPopup.jsp (262 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpocResultController.chkResultDeptList → /cpoc/result/popup/chkResultDeptList.do; CpocResultController.chkResultDeptList → /cpoc/result/popup/chkResultDeptSearch.do |
| 호출 파라미터 | flmgDeptId, flmgDeptBgnde, flmgDeptNm |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 검색 결과 총 n 건 | 그리드(4개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cpoc/result/CpocResultChkDeptListPopup.jsp:L13-L56 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cpoc/result/CpocResultChkDeptListPopup.jsp:L61-L74 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/result/CpocResultChkDeptListPopup.jsp:L57 |
| 버튼 영역 | 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultChkDeptListPopup.jsp:L9-L105 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 선택(체크박스) | flmgDeptId | 출력(그리드) | - | - | - | ${list[].flmgDeptId} | - | 목록 표 #1 L13 |
| 2 | 점검년월 | chkYm | 출력(그리드) | - | - | - | ${list[].chkYm} | - | 목록 표 #1 L13 |
| 3 | 점검기간 | chkBgnde | 출력(그리드) | - | - | - | ${list[].chkBgnde} | - | 목록 표 #1 L13 |
| 4 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${list[].flmgDeptNm} | - | 목록 표 #1 L13 |
| 5 | 선택된 리스트 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L61 |
| 6 | flmgDeptId | flmgDeptId | hidden | - | - | - | ${cpocResultVO.flmgDeptId} | - | 화면 간 전달 값 · L47 |
| 7 | flmgDeptBgnde | flmgDeptBgnde | hidden | - | - | - | ${cpocResultVO.flmgDeptBgnde} | - | 화면 간 전달 값 · L48 |
| 8 | flmgDeptNm | flmgDeptNm | hidden | - | - | - | ${cpocResultVO.flmgDeptNm} | - | 화면 간 전달 값 · L49 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cpoc/result/CpocResultChkDeptListPopup.jsp:L9, cpoc/result/CpocResultChkDeptListPopup.jsp:L178 |
| 2 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cpoc/result/CpocResultChkDeptListPopup.jsp:L105, cpoc/result/CpocResultChkDeptListPopup.jsp:L220 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cpoc/result/CpocResultChkDeptListPopup.jsp:L13 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L37 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpocResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (flmgDeptId, flmgDeptBgnde, flmgDeptNm) | 화면 간 키·상태 전달 | state / URL 파라미터 | L47 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L57 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L133 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L57 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L189 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L113 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L152 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L27 |

화면 스크립트 함수: `fn_search()` L126, `fn_selected()` L131, `fn_setData()` L147, `fn_selectedCheck()` L168, `fn_choice()` L178, `fn_selectedInfo()` L196, `fn_removeRow()` L220, `fn_mapCheck()` L226, `fn_checkbox()` L234, `fn_checkRow()` L244, `fn_selectedReset()` L251

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 처리(ajaxChkResultDeptList) (/cpoc/result/popup/ajaxChkResultDeptList.do) | 호출 | flmgDeptId, flmgDeptBgnde, flmgDeptNm | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setFlmgDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_04-001 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 점검년월, 점검기간, 점검대상부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_04-002 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_04-003 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010310_04-004 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010310_04-005 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPS_010310_04-006 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPS_010310_04-007 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_010310_04-008 | DT | 화면에서 사용하는 서버 요청 4건(/cpoc/result/popup/chkResultDeptList.do, /cpoc/result/popup/chkResultDeptSearch.do, /goPagination.do, /cpoc/result/popup/ajaxChkResultDeptList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_04-009 | SC | 버튼유형(COM_020) 권한에 따라 [선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPS_010310_05] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_05 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultChkRegistPopup.jsp (208 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpocResultController.chkModify → /cpoc/result/popup/chkModify.do; CpocResultController.chkUpdate → /cpoc/result/popup/chkUpdate.do |
| 호출 파라미터 | planId, chkDeptId, insctrId, insctrBgnde, chargerIdArr, chargerBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpoc/result/CpocResultChkRegistPopup.jsp:L12-L77 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpoc/result/CpocResultChkRegistPopup.jsp:L107 |
| 버튼 영역 | 검색, 추가, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultChkRegistPopup.jsp:L33-L132 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | chargerNm | 출력(그리드) | - | - | - | ${chrglist[].chargerNm} | - | 목록 표 #1 L12 |
| 2 | 부서 | chargerDeptNm | 출력(그리드) | - | - | - | ${chrglist[].chargerDeptNm} | - | 목록 표 #1 L12 |
| 3 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L12 |
| 4 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L8 |
| 5 | chkDeptId | chkDeptId | hidden | - | - | - | ${cpocResultVO.chkDeptId} | - | 화면 간 전달 값 · L9 |
| 6 | insctrId | insctrId | hidden | - | - | - | ${cpocResultVO.insctrId} | - | 화면 간 전달 값 · L35 |
| 7 | insctrBgnde | insctrBgnde | hidden | - | - | - | ${cpocResultVO.insctrBgnde} | - | 화면 간 전달 값 · L36 |
| 8 | chargerIdArr | chargerIdArr | hidden | - | - | - | ${cpocResultVO.chargerIdArr} | - | 화면 간 전달 값 · L67 |
| 9 | chargerBgndeArr | chargerBgndeArr | hidden | - | - | - | ${cpocResultVO.chargerBgndeArr} | - | 화면 간 전달 값 · L68 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultChkRegistPopup.jsp:L33 |
| 2 | 추가 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultChkRegistPopup.jsp:L48 |
| 3 | 저장 | click | 사무점검 결과보고 점검결과 수정처리 | form submit(POST) | /cpoc/result/popup/chkUpdate.do / fn_save | 페이지 이동(새로고침) | cpoc/result/CpocResultChkRegistPopup.jsp:L117, cpoc/result/CpocResultChkRegistPopup.jsp:L181 |
| 4 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/result/CpocResultChkRegistPopup.jsp:L132 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${chrglist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L63 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpocResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 6건 (planId, chkDeptId, insctrId, insctrBgnde, chargerIdArr, chargerBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L107 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="chkDeptResultVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(chkDeptResultVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L151 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L107 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L182 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L196 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L33 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L146 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L26 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L139 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L72 |

화면 스크립트 함수: `fn_setInsctrUserInfo()` L157, `fn_setChargerInfo()` L164, `fn_save()` L181

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | planId, chkDeptId, insctrId, insctrBgnde, chargerIdArr, chargerBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setChkResultDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_05-001 | FN | '표 #1' 목록에 이름, 부서, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_05-002 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010310_05-003 | FN | [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010310_05-004 | FN | [저장] 기능을 제공해야 한다 — 사무점검 결과보고 점검결과 수정처리 (/cpoc/result/popup/chkUpdate.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010310_05-005 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-UI-CPS_010310_05-006 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPS_010310_05-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_010310_05-008 | DT | 화면에서 사용하는 서버 요청 3건(/cpoc/result/popup/chkModify.do, /cpoc/result/popup/chkUpdate.do, /file/fileUpload.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_05-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 추가, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_05-010 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.6 [CPS_010310_06] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_06 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultChkViewPopup.jsp (102 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpocResultController.chkView → /cpoc/result/popup/chkView.do |
| 호출 파라미터 | planId, chkDeptId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(2개 컬럼) | - | cpoc/result/CpocResultChkViewPopup.jsp:L10-L56 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultChkViewPopup.jsp:L86 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | chargerNm | 출력(그리드) | - | - | - | ${chrglist[].chargerNm} | - | 목록 표 #1 L10 |
| 2 | 부서 | chargerDeptNm | 출력(그리드) | - | - | - | ${chrglist[].chargerDeptNm} | - | 목록 표 #1 L10 |
| 3 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L6 |
| 4 | chkDeptId | chkDeptId | hidden | - | - | - | ${cpocResultVO.chkDeptId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${chrglist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L49 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cpocResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (planId, chkDeptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L86 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_06-001 | FN | '표 #1' 목록에 이름, 부서 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPS_010310_06-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_010310_06-003 | DT | 화면에서 사용하는 서버 요청 2건(/cpoc/result/popup/chkView.do, /file/fileList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-FN-CPS_010310_06-004 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.7 [CPS_010310_07] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_07 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultEdcRegistPopup.jsp (125 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpocResultController.edcModify → /cpoc/result/popup/edcModify.do; CpocResultController.edcUpdate → /cpoc/result/popup/edcUpdate.do |
| 호출 파라미터 | planId, edcDeptId, tcherId, tcherBgnde, chargerIdArr, chargerBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 교육대상부서, 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용, 파일첨부 | 항목 8개 · 필수 6개 | cpoc/result/CpocResultEdcRegistPopup.jsp:L12-L62 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpoc/result/CpocResultEdcRegistPopup.jsp:L56 |
| 버튼 영역 | 검색, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultEdcRegistPopup.jsp:L33-L81 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 교육대상부서 | edcDeptNm | 표시(조회) | - | - | - | ${edcDeptResultVO.edcDeptNm} | - | 출력 · 표 #1 L12 |
| 2 | 교육일시 | edcDe | 날짜 | Y | - | date | ${cpocResultVO.edcDe} | - | 입력 · 표 #1 L12 |
| 3 | 교육일시 | edcHour | 선택(콤보) | Y | - | - | ${cpocResultVO.edcHour} | - | 입력 · 표 #1 L12 |
| 4 | 교육일시 | edcMin | 선택(콤보) | Y | - | - | ${cpocResultVO.edcMin} | - | 입력 · 표 #1 L12 |
| 5 | 교육자 | tcherNm | 표시(조회) | - | - | - | ${edcDeptResultVO.tcherNm} | - | 출력 · 표 #1 L12 |
| 6 | 교육자 | tcherId | 표시(조회) | - | - | - | ${edcDeptResultVO.tcherId} | - | 출력 · 표 #1 L12 |
| 7 | 교육자 | tcherBgnde | 표시(조회) | - | - | date | ${edcDeptResultVO.tcherBgnde} | - | 출력 · 표 #1 L12 |
| 8 | 교육대상자 | edcTrgter | 텍스트 | Y | - | - | ${cpocResultVO.edcTrgter} | - | 입력 · 표 #1 L12 |
| 9 | 교육지역/장소 | edcPlace | 텍스트 | Y | - | - | ${cpocResultVO.edcPlace} | - | 입력 · 표 #1 L12 |
| 10 | 참석인원 | atndncerCnt | 텍스트 | Y | - | - | ${cpocResultVO.atndncerCnt} | - | 입력 · 표 #1 L12 |
| 11 | 교육내용 | edcCn | 장문(textarea) | Y | - | - | ${cpocResultVO.edcCn} | - | 입력 · 표 #1 L12 |
| 12 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 13 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L8 |
| 14 | edcDeptId | edcDeptId | hidden | - | - | - | ${cpocResultVO.edcDeptId} | - | 화면 간 전달 값 · L9 |
| 15 | tcherId | tcherId | hidden | - | - | - | ${cpocResultVO.tcherId} | - | 화면 간 전달 값 · L35 |
| 16 | tcherBgnde | tcherBgnde | hidden | - | - | - | ${cpocResultVO.tcherBgnde} | - | 화면 간 전달 값 · L36 |
| 17 | chargerIdArr | chargerIdArr | hidden | - | - | - | ${cpocResultVO.chargerIdArr} | - | 화면 간 전달 값 · L76 |
| 18 | chargerBgndeArr | chargerBgndeArr | hidden | - | - | - | ${cpocResultVO.chargerBgndeArr} | - | 화면 간 전달 값 · L77 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultEdcRegistPopup.jsp:L33 |
| 2 | 저장 | click | 사무점검 결과보고 교육결과 수정처리 | form submit(POST) | /cpoc/result/popup/edcUpdate.do / fn_save | 페이지 이동(새로고침) | cpoc/result/CpocResultEdcRegistPopup.jsp:L66, cpoc/result/CpocResultEdcRegistPopup.jsp:L112 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_delRow() | 화면 내 처리 | cpoc/result/CpocResultEdcRegistPopup.jsp:L81 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpocResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 6건 (planId, edcDeptId, tcherId, tcherBgnde, chargerIdArr, chargerBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcHour" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L26 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcMin" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L27 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L56 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="edcDeptResultVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(edcDeptResultVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L100 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L56 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L113 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L117 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L33 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L95 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L25 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L88 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L45 |

화면 스크립트 함수: `fn_setTcherUserInfo()` L105, `fn_save()` L112

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | planId, edcDeptId, tcherId, tcherBgnde, chargerIdArr, chargerBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setEdcResultDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_07-001 | FN | 교육대상부서, 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_07-002 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010310_07-003 | FN | [저장] 기능을 제공해야 한다 — 사무점검 결과보고 교육결과 수정처리 (/cpoc/result/popup/edcUpdate.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010310_07-004 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-UI-CPS_010310_07-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPS_010310_07-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPS_010310_07-007 | DT | 화면에서 사용하는 서버 요청 3건(/cpoc/result/popup/edcModify.do, /cpoc/result/popup/edcUpdate.do, /file/fileUpload.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010310_07-008 | BR | 필수 항목(교육일시, 교육대상자, 교육지역/장소, 참석인원, 교육내용) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPS_010310_07-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_07-010 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.8 [CPS_010310_08] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_08 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultEdcViewPopup.jsp (66 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpocResultController.edcView → /cpoc/result/popup/edcView.do |
| 호출 파라미터 | planId, edcDeptId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 교육대상부서, 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용, 파일첨부 | 항목 8개 | cpoc/result/CpocResultEdcViewPopup.jsp:L10-L56 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultEdcViewPopup.jsp:L49 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 교육대상부서 | edcDeptNm | 표시(조회) | - | - | - | ${edcDeptResultVO.edcDeptNm} | - | 출력 · 표 #1 L10 |
| 2 | 교육일시 | edcDe | 표시(조회) | - | - | date | ${edcDeptResultVO.edcDe} | - | 출력 · 표 #1 L10 |
| 3 | 교육일시 | edcHour | 표시(조회) | - | - | - | ${edcDeptResultVO.edcHour} | - | 출력 · 표 #1 L10 |
| 4 | 교육일시 | edcMin | 표시(조회) | - | - | - | ${edcDeptResultVO.edcMin} | - | 출력 · 표 #1 L10 |
| 5 | 교육자 | tcherNm | 표시(조회) | - | - | - | ${edcDeptResultVO.tcherNm} | - | 출력 · 표 #1 L10 |
| 6 | 교육대상자 | edcTrgter | 표시(조회) | - | - | - | ${edcDeptResultVO.edcTrgter} | - | 출력 · 표 #1 L10 |
| 7 | 교육지역/장소 | edcPlace | 표시(조회) | - | - | - | ${edcDeptResultVO.edcPlace} | - | 출력 · 표 #1 L10 |
| 8 | 참석인원 | atndncerCnt | 표시(조회) | - | - | - | ${edcDeptResultVO.atndncerCnt} | - | 출력 · 표 #1 L10 |
| 9 | 교육내용 | edcCn | 장문(textarea) | - | - | - | ${cpocResultVO.edcCn} | - | 출력 · 표 #1 L10 |
| 10 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L10 |
| 11 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L6 |
| 12 | edcDeptId | edcDeptId | hidden | - | - | - | ${cpocResultVO.edcDeptId} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty edcDeptResultVO.edcDe}"> | 데이터 존재 여부에 따른 표시 — !empty edcDeptResultVO.edcDe | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L23 |
| <spring:message> | 다국어 메시지 키 11건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cpocResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (planId, edcDeptId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L49 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

_해당 없음_

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_08-001 | FN | 교육대상부서, 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPS_010310_08-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_010310_08-003 | DT | 화면에서 사용하는 서버 요청 2건(/cpoc/result/popup/edcView.do, /file/fileList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-FN-CPS_010310_08-004 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.9 [CPS_010310_09] 사무점검 현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_09 / 사무점검 현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultList.jsp (101 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpocResultController.list → /cpoc/result/list.do; CpocResultController.list → /cpoc/result/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 점검기간, ~, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 6개 · 조회 시 goAction/ajax 호출 | cpoc/result/CpocResultList.jsp:L8-L47 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}','${r.sttusCdId}'); | cpoc/result/CpocResultList.jsp:L48-L83 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/result/CpocResultList.jsp:L84 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultList.jsp:L40 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchChkYm | 텍스트 | N | - | - | ${cpocResultVO.srchChkYm} | - | 검색 조건 · L12 |
| 2 | 점검기간 | srchChkBgnde | 날짜 | N | - | date | ${cpocResultVO.srchChkBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchChkEndde | 날짜 | N | - | date | ${cpocResultVO.srchChkEndde} | - | 검색 조건 · L19 |
| 4 | 상태 | srchSttusCdId | 선택(콤보) | N | 전체 | - | ${cpocResultVO.srchSttusCdId} | 공통코드 CPW_212(사무지도점검 상태) | 검색 조건 · L24 |
| 5 | 검색구분 | srchTy | 선택(콤보) | N | 점검결과제목 | - | ${cpocResultVO.srchTy} | 고정 옵션 | 검색 조건 · L30 |
| 6 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocResultVO.srchWrd} | - | 검색 조건 · L36 |
| 7 | 점검년월 | chkYm | 출력(그리드) | - | - | - | ${list[].chkYm} | - | 목록 표 #1 L48 · 정렬키 CHK_YM |
| 8 | 점검결과제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L48 · 정렬키 RESULT_SJ |
| 9 | 점검기간 | chkBgnde | 출력(그리드) | - | - | - | ${list[].chkBgnde} | - | 목록 표 #1 L48 · 정렬키 CHK_BGNDE, CHK_ENDDE |
| 10 | 점검대상부서 | chkDeptNm | 출력(그리드) | - | - | - | ${list[].chkDeptNm} | - | 목록 표 #1 L48 · 정렬키 CHK_DEPT_NM_SUM |
| 11 | 교육대상부서 | edcDeptNm | 출력(그리드) | - | - | - | ${list[].edcDeptNm} | - | 목록 표 #1 L48 · 정렬키 EDC_DEPT_NM_SUM |
| 12 | 상태 | sttusCdNm | 출력(그리드) | - | - | - | ${list[].sttusCdNm} | - | 목록 표 #1 L48 · 정렬키 STTUS_CD_ID |
| 13 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpoc/result/search.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/result/CpocResultList.jsp:L40 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 수정 화면 | form submit(POST) | /cpoc/result/modify.do / fn_view | 페이지 이동(새로고침) | cpoc/result/CpocResultList.jsp:L48 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.chkDeptCnt - 1 > 0}"> | 조건부 표시 — r.chkDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L77 |
| JSTL <c:if> | <c:if test="${r.edcDeptCnt - 1 > 0}"> | 조건부 표시 — r.edcDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L78 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L72 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchSttusCdId" queryKey="selectCodeList" paramVal="CPW_212"> | 공통코드 CPW_212(사무지도점검 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_212" /> + /api/codes/CPW_212 | L24 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L84 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L40 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L84 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L63 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |

화면 스크립트 함수: `fn_view()` L90

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocResultRegist (/cpoc/result/modify.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocResultView (/cpoc/result/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_09-001 | FN | 검색 조건(점검년월, 점검기간, ~, 상태, 검색구분, 검색어)으로 사무점검 현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_010310_09-002 | FN | '검색 결과 총 n 건' 목록에 점검년월, 점검결과제목, 점검기간, 점검대상부서, 교육대상부서, 상태 컬럼을 표시해야 한다 (정렬: 점검년월, 점검결과제목, 점검기간, 점검대상부서, 교육대상부서, 상태) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_09-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/result/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010310_09-004 | FN | 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPS_010310_09-005 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPS_010310_09-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpoc/result/list.do, /cpoc/result/search.do, /goPagination.do, /cpoc/result/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_09-007 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.10 [CPS_010310_10] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_10 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultPopupList.jsp (381 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpocResultController.popupList → /cpoc/result/popup/list.do |
| 호출 파라미터 | planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 점검년월, 점검기간, ~, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpoc/result/CpocResultPopupList.jsp:L8-L46 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 체크박스, 페이징 | 행 클릭: fn_checkRow(this); | cpoc/result/CpocResultPopupList.jsp:L47-L108 |
| 목록 영역 — 표 #2 | 그리드(1개 컬럼), 페이징 | - | cpoc/result/CpocResultPopupList.jsp:L113-L126 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpoc/result/CpocResultPopupList.jsp:L109 |
| 버튼 영역 | 검색, 선택, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultPopupList.jsp:L35-L178 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 점검년월 | srchChkYm | 텍스트 | N | - | - | ${cpocResultVO.srchChkYm} | - | 검색 조건 · L12 |
| 2 | 점검기간 | srchChkBgnde | 날짜 | N | - | date | ${cpocResultVO.srchChkBgnde} | - | 검색 조건 · L17 |
| 3 | ~ | srchChkEndde | 날짜 | N | - | date | ${cpocResultVO.srchChkEndde} | - | 검색 조건 · L19 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 점검결과제목 | - | ${cpocResultVO.srchTy} | 고정 옵션 | 검색 조건 · L25 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpocResultVO.srchWrd} | - | 검색 조건 · L32 |
| 6 | 선택(체크박스) | planId | 출력(그리드) | - | - | - | ${list[].planId} | - | 목록 표 #1 L47 |
| 7 | 보고부서 | reprtDeptNm | 출력(그리드) | - | - | - | ${list[].reprtDeptNm} | - | 목록 표 #1 L47 |
| 8 | 점검년월 | chkYm | 출력(그리드) | - | - | - | ${list[].chkYm} | - | 목록 표 #1 L47 |
| 9 | 점검결과제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L47 |
| 10 | 점검기간 | chkBgnde | 출력(그리드) | - | - | - | ${list[].chkBgnde} | - | 목록 표 #1 L47 |
| 11 | 점검대상부서 | chkDeptNm | 출력(그리드) | - | - | - | ${list[].chkDeptNm} | - | 목록 표 #1 L47 |
| 12 | 교육대상부서 | edcDeptNm | 출력(그리드) | - | - | - | ${list[].edcDeptNm} | - | 목록 표 #1 L47 |
| 13 | 선택된 리스트 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L113 |
| 14 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L87 |
| 15 | reprtDeptNm | reprtDeptNm | hidden | - | - | - | ${cpocResultVO.reprtDeptNm} | - | 화면 간 전달 값 · L88 |
| 16 | chkYm | chkYm | hidden | - | - | - | ${cpocResultVO.chkYm} | - | 화면 간 전달 값 · L89 |
| 17 | resultSj | resultSj | hidden | - | - | - | ${cpocResultVO.resultSj} | - | 화면 간 전달 값 · L90 |
| 18 | chkBgnde | chkBgnde | hidden | - | - | - | ${cpocResultVO.chkBgnde} | - | 화면 간 전달 값 · L91 |
| 19 | chkEndde | chkEndde | hidden | - | - | - | ${cpocResultVO.chkEndde} | - | 화면 간 전달 값 · L92 |
| 20 | chkDeptNm | chkDeptNm | hidden | - | - | - | ${cpocResultVO.chkDeptNm} | - | 화면 간 전달 값 · L93 |
| 21 | chkDeptCnt | chkDeptCnt | hidden | - | - | - | ${cpocResultVO.chkDeptCnt} | - | 화면 간 전달 값 · L94 |
| 22 | chkDeptNmSum | chkDeptNmSum | hidden | - | - | - | ${cpocResultVO.chkDeptNmSum} | - | 화면 간 전달 값 · L95 |
| 23 | edcDeptNm | edcDeptNm | hidden | - | - | - | ${cpocResultVO.edcDeptNm} | - | 화면 간 전달 값 · L96 |
| 24 | edcDeptCnt | edcDeptCnt | hidden | - | - | - | ${cpocResultVO.edcDeptCnt} | - | 화면 간 전달 값 · L97 |
| 25 | edcDeptNmSum | edcDeptNmSum | hidden | - | - | - | ${cpocResultVO.edcDeptNmSum} | - | 화면 간 전달 값 · L98 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 비동기 목록 조회 | Ajax form submit(동기, JSON) | /cpoc/result/popup/ajaxList.do / fn_selected | 부모창 콜백 후 닫기 | cpoc/result/CpocResultPopupList.jsp:L35, cpoc/result/CpocResultPopupList.jsp:L192 |
| 2 | 선택 | click | 창 닫기 | 창 닫기 | fn_choice() | 창 닫기 | cpoc/result/CpocResultPopupList.jsp:L43, cpoc/result/CpocResultPopupList.jsp:L261 |
| 3 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_removeRow() | 화면 내 처리 | cpoc/result/CpocResultPopupList.jsp:L178, cpoc/result/CpocResultPopupList.jsp:L329 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_checkRow(this); | 화면 내 처리 | cpoc/result/CpocResultPopupList.jsp:L47 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.chkDeptCnt - 1 > 0}"> | 조건부 표시 — r.chkDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L103 |
| JSTL <c:if> | <c:if test="${r.edcDeptCnt - 1 > 0}"> | 조건부 표시 — r.edcDeptCnt - 1 > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L104 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L77 |
| <spring:message> | 다국어 메시지 키 21건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cpocResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 12건 (planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum) | 화면 간 키·상태 전달 | state / URL 파라미터 | L87 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L109 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L194 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L109 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L281 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L12 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L365 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L213 |
| 체크박스 일괄 선택 | 마크업 속성/클래스(onclick·class) | common.js getCheckBoxAll/getCheckboxParam | DataGrid 행 선택 상태 | L64 |

화면 스크립트 함수: `fn_search()` L187, `fn_selected()` L192, `fn_setData()` L208, `fn_selectedCheck()` L251, `fn_choice()` L261, `fn_selectedInfo()` L288, `fn_removeRow()` L329, `fn_mapCheck()` L335, `fn_checkbox()` L343, `fn_checkRow()` L353, `fn_selectedReset()` L360

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 팝업 비동기 목록 조회 (/cpoc/result/popup/ajaxList.do) | 호출 | planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkEndde, chkDeptNm, chkDeptCnt, chkDeptNmSum, edcDeptNm, edcDeptCnt, edcDeptNmSum | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setChkDept | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_10-001 | FN | 검색 조건(점검년월, 점검기간, ~, 검색구분, 검색어)으로 사무점검 현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPS_010310_10-002 | FN | '검색 결과 총 n 건' 목록에 선택(체크박스), 보고부서, 점검년월, 점검결과제목, 점검기간, 점검대상부서, 교육대상부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_10-003 | FN | '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_10-004 | FN | [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpoc/result/popup/ajaxList.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPS_010310_10-005 | FN | [선택] 기능을 제공해야 한다 — 창 닫기. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010310_10-006 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-3 |
| REQ-FN-CPS_010310_10-007 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPS_010310_10-008 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPS_010310_10-009 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_010310_10-010 | DT | 화면에서 사용하는 서버 요청 3건(/cpoc/result/popup/list.do, /goPagination.do, /cpoc/result/popup/ajaxList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_10-011 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.11 [CPS_010310_11] 사무점검 현황 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_11 / 사무점검 현황 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultPopupView.jsp (421 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /file/fileList.do, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocResultController.popupView → /cpoc/result/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultPopupView.jsp:L26-L102 |
| 목록 영역 — 표 #2 | 그리드(5개 컬럼) | - | cpoc/result/CpocResultPopupView.jsp:L109-L147 |
| 목록 영역 — 표 #3 | 그리드(11개 컬럼) | - | cpoc/result/CpocResultPopupView.jsp:L168-L248 |
| 목록 영역 — 표 #4 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultPopupView.jsp:L256-L305 |
| 목록 영역 — 표 #5 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultPopupView.jsp:L313-L399 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultPopupView.jsp:L153 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultPopupView.jsp:L211 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultPopupView.jsp:L228 |
| 버튼 영역 | 접기/펼치기 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultPopupView.jsp:L12-L21 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획부서 | planChkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planChkDeptNm} | - | 목록 표 #1 L26 |
| 2 | 점검자 | planInsctrNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planInsctrNm} | - | 목록 표 #1 L26 |
| 3 | 결과부서 | chkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptNm} | - | 목록 표 #1 L26 |
| 4 | 점검자 | insctrNm | 출력(그리드) | - | - | - | ${resultChkdlist[].insctrNm} | - | 목록 표 #1 L26 |
| 5 | 점검결과 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L26 |
| 6 | 상세정보 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L26 |
| 7 | 완료여부 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L26 |
| 8 | 계획부서 | planEdcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].planEdcDeptNm} | - | 목록 표 #2 L109 |
| 9 | 결과부서 | edcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptNm} | - | 목록 표 #2 L109 |
| 10 | 교육자 | tcherNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].tcherNm} | - | 목록 표 #2 L109 |
| 11 | 교육결과 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L109 |
| 12 | 상세정보 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L109 |
| 13 | 점검대상부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flmgdlist[].flmgDeptNm} | - | 목록 표 #3 L168 |
| 14 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flmgdlist[].flmgSeqNo} | - | 목록 표 #3 L168 |
| 15 | 보완조치 요구내용 | requstCn | 출력(그리드) | - | - | - | ${flmgdlist[].requstCn} | - | 목록 표 #3 L168 |
| 16 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgUnityId} | - | 목록 표 #3 L168 |
| 17 | 조치결과 | resultCdNm | 출력(그리드) | - | - | - | ${flmgdlist[].resultCdNm} | - | 목록 표 #3 L168 |
| 18 | 조치일자 | managtDe | 출력(그리드) | - | - | - | ${flmgdlist[].managtDe} | - | 목록 표 #3 L168 |
| 19 | 조치결과내용 | managtResultCn | 출력(그리드) | - | - | - | ${flmgdlist[].managtResultCn} | - | 목록 표 #3 L168 |
| 20 | 증적파일 | resultUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].resultUnityId} | - | 목록 표 #3 L168 |
| 21 | 검토의견 | exmntCn | 출력(그리드) | - | - | - | ${flmgdlist[].exmntCn} | - | 목록 표 #3 L168 |
| 22 | 검토결과 | sttusCdId | 출력(그리드) | - | - | - | ${flmgdlist[].sttusCdId} | - | 목록 표 #3 L168 |
| 23 | 검토일자 | exmntDt | 출력(그리드) | - | - | - | ${flmgdlist[].exmntDt} | - | 목록 표 #3 L168 |
| 24 | 부서 | workDeptNm | 출력(그리드) | - | - | - | ${workdlist[].workDeptNm} | - | 목록 표 #4 L256 |
| 25 | 번호 | workSeqNo | 출력(그리드) | - | - | - | ${workdlist[].workSeqNo} | - | 목록 표 #4 L256 |
| 26 | 파견일자 | dsptcDe | 출력(그리드) | - | - | - | ${workdlist[].dsptcDe} | - | 목록 표 #4 L256 |
| 27 | 파견근무자 | dsptcerNm | 출력(그리드) | - | - | - | ${workdlist[].dsptcerNm} | - | 목록 표 #4 L256 |
| 28 | 지원일수 | workspCnt | 출력(그리드) | - | - | - | ${workdlist[].workspCnt} | - | 목록 표 #4 L256 |
| 29 | 사유 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L256 |
| 30 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L256 |
| 31 | 부서 | expnDeptNm | 출력(그리드) | - | - | - | ${expndlist[].expnDeptNm} | - | 목록 표 #5 L313 |
| 32 | 식비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L313 |
| 33 | 교통비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L313 |
| 34 | 숙박비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L313 |
| 35 | 기타 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L313 |
| 36 | 합계 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L313 |
| 37 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L313 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/result/CpocResultPopupView.jsp:L12 |
| 2 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/result/CpocResultPopupView.jsp:L21 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.comptAt == 'Y'}"> | 조건부 표시 — r.comptAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L95 |
| JSTL <c:if> | <c:if test="${r.comptAt == 'N'}"> | 조건부 표시 — r.comptAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L96 |
| JSTL <c:if> | <c:if test="${r.sttusCdId == 'CPW_212_006'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'CPW_212_006'(승인반려) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L238 |
| JSTL <c:if> | <c:if test="${r.sttusCdId == 'CPW_212_008'}"> | 업무 상태(코드)에 따른 표시 분기 — r.sttusCdId == 'CPW_212_008'(완료) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L239 |
| JSTL <c:if> | <c:if test="${fn:length(expndlist) > 0}"> | 조건부 표시 — fn:length(expndlist) > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L372 |
| JSTL <c:set> | <c:set var="sumCgffdAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L335 |
| JSTL <c:set> | <c:set var="sumTrnsportAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L336 |
| JSTL <c:set> | <c:set var="sumStayngAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L337 |
| JSTL <c:set> | <c:set var="sumEtcAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L338 |
| JSTL <c:set> | <c:set var="totalSumAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L339 |
| JSTL <c:set> | <c:set var="sumCgffdAm" value="${sumCgffdAm+r.cgffdAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L342 |
| JSTL <c:set> | <c:set var="sumTrnsportAm" value="${sumTrnsportAm+r.trnsportAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L343 |
| JSTL <c:set> | <c:set var="sumStayngAm" value="${sumStayngAm+r.stayngAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L344 |
| JSTL <c:forEach> | <c:forEach items="${resultChkdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L73 |
| JSTL <c:forEach> | <c:forEach items="${resultEdcdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L127 |
| JSTL <c:forEach> | <c:forEach items="${flmgdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L198 |
| JSTL <c:forEach> | <c:forEach items="${workdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L278 |
| <spring:message> | 다국어 메시지 키 56건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="chkResultCdIdArr_${r.chkDeptId}" queryKey="selectCodeList" paramVal="CPW_213"> | 공통코드 CPW_213(점검부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_213" /> + /api/codes/CPW_213 | L88 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcResultCdIdArr_${r.edcDeptId}" queryKey="selectCodeList" paramVal="CPW_214"> | 공통코드 CPW_214(교육부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_214" /> + /api/codes/CPW_214 | L139 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L153 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L211 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L228 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L15 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L410 |

화면 스크립트 함수: `fn_chkResultViewPopup()` L407, `fn_edcResultViewPopup()` L414

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_11-001 | FN | '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_11-002 | FN | '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_11-003 | FN | '표 #3' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010310_11-004 | FN | '표 #4' 목록에 부서, 번호, 파견일자, 파견근무자, 지원일수, 사유, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPS_010310_11-005 | FN | '표 #5' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPS_010310_11-006 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010310_11-007 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-UI-CPS_010310_11-008 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPS_010310_11-009 | DT | 화면에서 사용하는 서버 요청 4건(/cpoc/result/popup/view.do, /file/fileList.do, /cpoc/result/popup/chkView.do, /cpoc/result/popup/edcView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPS_010310_11-010 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPS_010310_11-011 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_11-012 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.12 [CPS_010310_12] 사무점검 현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_12 / 사무점검 현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultRegist.jsp (1099 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /file/fileUpload.do, /file/fileUploadArr.do |
| 진입 경로 | CpocResultController.regist → /cpoc/result/regist.do; CpocResultController.modify → /cpoc/result/modify.do |
| 호출 파라미터 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(8개 컬럼) | - | cpoc/result/CpocResultRegist.jsp:L28-L126 |
| 목록 영역 — 표 #2 | 그리드(6개 컬럼) | - | cpoc/result/CpocResultRegist.jsp:L136-L185 |
| 목록 영역 — 표 #3 | 그리드(4개 컬럼) | - | cpoc/result/CpocResultRegist.jsp:L208-L247 |
| 목록 영역 — 표 #4 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultRegist.jsp:L258-L312 |
| 목록 영역 — 표 #5 | 그리드(8개 컬럼) | - | cpoc/result/CpocResultRegist.jsp:L323-L378 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpoc/result/CpocResultRegist.jsp:L191 |
| 포함 영역 | /file/fileUploadArr.do | 첨부파일 다중 업로드 영역 | cpoc/result/CpocResultRegist.jsp:L235 |
| 버튼 영역 | 접기/펼치기, 추가, 목록, 임시저장, 확정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultRegist.jsp:L17-L503 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획부서 | planChkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planChkDeptNm} | - | 목록 표 #1 L28 |
| 2 | 점검자 | planInsctrNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planInsctrNm} | - | 목록 표 #1 L28 |
| 3 | 결과부서 | chkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptNm} | - | 목록 표 #1 L28 |
| 4 | 점검자 | insctrId | 출력(그리드) | - | - | - | ${resultChkdlist[].insctrId} | - | 목록 표 #1 L28 |
| 5 | 점검결과 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 6 | 상세정보 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 7 | 완료여부 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 8 | 삭제 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 9 | 계획부서 | planEdcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].planEdcDeptNm} | - | 목록 표 #2 L136 |
| 10 | 결과부서 | edcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptNm} | - | 목록 표 #2 L136 |
| 11 | 교육자 | tcherId | 출력(그리드) | - | - | - | ${resultEdcdlist[].tcherId} | - | 목록 표 #2 L136 |
| 12 | 교육결과 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L136 |
| 13 | 상세정보 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L136 |
| 14 | 삭제 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L136 |
| 15 | 부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flmgdlist[].flmgDeptNm} | - | 목록 표 #3 L208 |
| 16 | 보완조치 요구내용 | requstCn | 출력(그리드) | - | - | - | ${flmgdlist[].requstCn} | - | 목록 표 #3 L208 |
| 17 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgUnityId} | - | 목록 표 #3 L208 |
| 18 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L208 |
| 19 | 부서 | workDeptNm | 출력(그리드) | - | - | - | ${workdlist[].workDeptNm} | - | 목록 표 #4 L258 |
| 20 | 파견일자 | dsptcDe | 출력(그리드) | - | - | - | ${workdlist[].dsptcDe} | - | 목록 표 #4 L258 |
| 21 | 파견근무자 | workDeptId | 출력(그리드) | - | - | - | ${workdlist[].workDeptId} | - | 목록 표 #4 L258 |
| 22 | 지원일수 | workspCnt | 출력(그리드) | - | - | - | ${workdlist[].workspCnt} | - | 목록 표 #4 L258 |
| 23 | 사유 | workspCn | 출력(그리드) | - | - | - | ${workdlist[].workspCn} | - | 목록 표 #4 L258 |
| 24 | 비고 | workspRm | 출력(그리드) | - | - | - | ${workdlist[].workspRm} | - | 목록 표 #4 L258 |
| 25 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L258 |
| 26 | 부서 | expnDeptNm | 출력(그리드) | - | - | - | ${expndlist[].expnDeptNm} | - | 목록 표 #5 L323 |
| 27 | 식비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L323 |
| 28 | 교통비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L323 |
| 29 | 숙박비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L323 |
| 30 | 기타 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L323 |
| 31 | 합계 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L323 |
| 32 | 비고 | expnsRm | 출력(그리드) | - | - | - | ${expndlist[].expnsRm} | - | 목록 표 #5 L323 |
| 33 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L323 |
| 34 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L8 |
| 35 | sttusCdId | sttusCdId | hidden | - | - | - | ${cpocResultVO.sttusCdId} | - | 화면 간 전달 값 · L9 |
| 36 | chkDeptIdArr | chkDeptIdArr | hidden | - | - | - | ${cpocResultVO.chkDeptIdArr} | - | 화면 간 전달 값 · L98 |
| 37 | chkDeptBgndeArr | chkDeptBgndeArr | hidden | - | - | - | ${cpocResultVO.chkDeptBgndeArr} | - | 화면 간 전달 값 · L99 |
| 38 | chkDeptNmArr | chkDeptNmArr | hidden | - | - | - | ${cpocResultVO.chkDeptNmArr} | - | 화면 간 전달 값 · L100 |
| 39 | insctrId | insctrId | hidden | - | - | - | ${cpocResultVO.insctrId} | - | 화면 간 전달 값 · L103 |
| 40 | edcDeptIdArr | edcDeptIdArr | hidden | - | - | - | ${cpocResultVO.edcDeptIdArr} | - | 화면 간 전달 값 · L163 |
| 41 | edcDeptBgndeArr | edcDeptBgndeArr | hidden | - | - | - | ${cpocResultVO.edcDeptBgndeArr} | - | 화면 간 전달 값 · L164 |
| 42 | edcDeptNmArr | edcDeptNmArr | hidden | - | - | - | ${cpocResultVO.edcDeptNmArr} | - | 화면 간 전달 값 · L165 |
| 43 | tcherId | tcherId | hidden | - | - | - | ${cpocResultVO.tcherId} | - | 화면 간 전달 값 · L168 |
| 44 | flmgDeptIdArr | flmgDeptIdArr | hidden | - | - | - | ${cpocResultVO.flmgDeptIdArr} | - | 화면 간 전달 값 · L228 |
| 45 | flmgDeptBgndeArr | flmgDeptBgndeArr | hidden | - | - | - | ${cpocResultVO.flmgDeptBgndeArr} | - | 화면 간 전달 값 · L229 |
| 46 | workDeptIdArr | workDeptIdArr | hidden | - | - | - | ${cpocResultVO.workDeptIdArr} | - | 화면 간 전달 값 · L284 |
| 47 | workDeptBgndeArr | workDeptBgndeArr | hidden | - | - | - | ${cpocResultVO.workDeptBgndeArr} | - | 화면 간 전달 값 · L285 |
| 48 | workSeqNoArr | workSeqNoArr | hidden | - | - | - | ${cpocResultVO.workSeqNoArr} | - | 화면 간 전달 값 · L286 |
| 49 | dsptcerIdArr | dsptcerIdArr | hidden | - | - | - | ${cpocResultVO.dsptcerIdArr} | - | 화면 간 전달 값 · L294 |
| 50 | dsptcerBgndeArr | dsptcerBgndeArr | hidden | - | - | - | ${cpocResultVO.dsptcerBgndeArr} | - | 화면 간 전달 값 · L295 |
| 51 | expnDeptIdArr | expnDeptIdArr | hidden | - | - | - | ${cpocResultVO.expnDeptIdArr} | - | 화면 간 전달 값 · L351 |
| 52 | expnDeptBgndeArr | expnDeptBgndeArr | hidden | - | - | - | ${cpocResultVO.expnDeptBgndeArr} | - | 화면 간 전달 값 · L352 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/result/CpocResultRegist.jsp:L17 |
| 2 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultRegist.jsp:L62 |
| 3 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultRegist.jsp:L134 |
| 4 | 추가 | click | 사무점검 결과보고 부서선택 팝업 목록 | 스크립트 처리(URL 참조) | /cpoc/result/popup/chkResultDeptList.do / fn_findChkResultDeptPopup | 화면 내 처리 | cpoc/result/CpocResultRegist.jsp:L204, cpoc/result/CpocResultRegist.jsp:L667 |
| 5 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultRegist.jsp:L254 |
| 6 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpoc/result/CpocResultRegist.jsp:L319 |
| 7 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/result/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/result/CpocResultRegist.jsp:L382 |
| 8 | 임시저장 | click | 수정 처리 | form submit(POST) | /cpoc/result/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/result/CpocResultRegist.jsp:L383, cpoc/result/CpocResultRegist.jsp:L780 |
| 9 | 확정 | click | 수정 처리 | form submit(POST) | /cpoc/result/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpoc/result/CpocResultRegist.jsp:L384, cpoc/result/CpocResultRegist.jsp:L780 |
| 10 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/result/CpocResultRegist.jsp:L440 |
| 11 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/result/CpocResultRegist.jsp:L471 |
| 12 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpoc/result/CpocResultRegist.jsp:L503 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${r.comptAt == 'Y'}"> | 조건부 표시 — r.comptAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L114 |
| JSTL <c:if> | <c:if test="${r.comptAt == 'N'}"> | 조건부 표시 — r.comptAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L115 |
| JSTL <c:if> | <c:if test="${empty r.planChkDeptId}"> | 데이터 존재 여부에 따른 표시 — empty r.planChkDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L119 |
| JSTL <c:if> | <c:if test="${empty r.planEdcDeptId}"> | 데이터 존재 여부에 따른 표시 — empty r.planEdcDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L178 |
| JSTL <c:set> | <c:set var="chkYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L39 |
| JSTL <c:set> | <c:set var="chkYmTemp" value="${ cpocResultVO.chkYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L40 |
| JSTL <c:forEach> | <c:forEach items="${resultChkdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L88 |
| JSTL <c:forEach> | <c:forEach items="${resultEdcdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L156 |
| JSTL <c:forEach> | <c:forEach items="${flmgdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L224 |
| JSTL <c:forEach> | <c:forEach items="${workdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L280 |
| <spring:message> | 다국어 메시지 키 94건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L14 |
| <form:form> | <form:form commandName="cpocResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 19건 (planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr 외) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| 커스텀 태그 <ct:comm> | <ct:comm id="chkResultCdIdArr_${r.chkDeptId}" queryKey="selectCodeList" paramVal="CPW_213"> | 공통코드 CPW_213(점검부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_213" /> + /api/codes/CPW_213 | L107 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcResultCdIdArr_${r.edcDeptId}" queryKey="selectCodeList" paramVal="CPW_214"> | 공통코드 CPW_214(교육부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_214" /> + /api/codes/CPW_214 | L172 |
| 커스텀 태그 <ct:comm> | <ct:comm id="" queryKey=""> | 공통 조회() 결과 콤보 렌더링(서버 조회) | <CodeSelect source="" /> + 참조 데이터 API | L564 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L191 |
| <c:import> | <c:import url="/file/fileUploadArr.do"> | 서버 측 부분화면 포함(첨부파일 다중 업로드 영역) | <FileUpload multiple /> | L235 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L20 |
| <validator:javascript> | <validator:javascript formName="cpocResultVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpocResultVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L382 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L585 |
| 첨부파일 업로드 | 인라인 <script> 함수 | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L191 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L784 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L808 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L523 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L62 |
| 날짜 선택 | 인라인 <script> 함수 | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L41 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L514 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L242 |
| 입력 마스킹 | 인라인 <script> 함수 | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L298 |

화면 스크립트 함수: `fn_chkResultRegPopup()` L520, `fn_setChkResultDept()` L527, `fn_edcResultRegPopup()` L534, `fn_setEdcResultDept()` L541, `fn_setChkDept()` L548, `fn_getRemoveChkDept()` L591, `fn_setEdcDept()` L614, `fn_getRemoveEdcDept()` L651, `fn_findChkResultDeptPopup()` L667, `fn_setFlmgDept()` L675, `fn_setWorkDept()` L704, `fn_setDsptcerUserInfo()` L732, `fn_setExpnDept()` L740, `fn_sumAmCal()` L756, `fn_save()` L780

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpocResultChkDeptListPopup (/cpoc/result/popup/chkResultDeptList.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpocResultList (/cpoc/result/list.do) | 이동 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 수정 처리 (/cpoc/result/update.do) | 처리 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 비동기 처리(ajaxChkDeptInsert) (/cpoc/result/ajaxChkDeptInsert.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxChkDeptDelete) (/cpoc/result/ajaxChkDeptDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxEdcDeptInsert) (/cpoc/result/ajaxEdcDeptInsert.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 비동기 처리(ajaxEdcDeptDelete) (/cpoc/result/ajaxEdcDeptDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| 처리(fileUploadArr) (/file/fileUploadArr.do) | 호출 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FindUserPopup (/find/user/list.do) | 팝업 | planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, flmgDeptIdArr, flmgDeptBgndeArr, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_12-001 | FN | '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_12-002 | FN | '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_12-003 | FN | '표 #3' 목록에 부서, 보완조치 요구내용, 파일첨부, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010310_12-004 | FN | '표 #4' 목록에 부서, 파견일자, 파견근무자, 지원일수, 사유, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPS_010310_12-005 | FN | '표 #5' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPS_010310_12-006 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010310_12-007 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPS_010310_12-008 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010310_12-009 | FN | [추가] 기능을 제공해야 한다 — 사무점검 결과보고 부서선택 팝업 목록 (/cpoc/result/popup/chkResultDeptList.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPS_010310_12-010 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPS_010310_12-011 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-6 |
| REQ-FN-CPS_010310_12-012 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/result/list.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPS_010310_12-013 | FN | [임시저장] 기능을 제공해야 한다 — 수정 처리 (/cpoc/result/update.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPS_010310_12-014 | FN | [확정] 기능을 제공해야 한다 — 수정 처리 (/cpoc/result/update.do). | 유지 | 상 | ④-9 |
| REQ-FN-CPS_010310_12-015 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-10 |
| REQ-FN-CPS_010310_12-016 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-11 |
| REQ-FN-CPS_010310_12-017 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-12 |
| REQ-UI-CPS_010310_12-018 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPS_010310_12-019 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPS_010310_12-020 | DT | 화면에서 사용하는 서버 요청 13건(/cpoc/result/regist.do, /cpoc/result/modify.do, /file/fileUpload.do, /file/fileUploadArr.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_12-021 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 추가, 목록, 임시저장, 확정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_12-022 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.13 [CPS_010310_13] 사무점검 현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPS_010310_13 / 사무점검 현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cpoc/result/CpocResultView.jsp (385 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp, /file/fileList.do, /file/fileList.do |
| 진입 경로 | CpocResultController.view → /cpoc/result/view.do |
| 호출 파라미터 | planId |
| 화면 목적 | 현업(집행)부서 담당자가 사무점검 현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultView.jsp:L28-L104 |
| 목록 영역 — 표 #2 | 그리드(5개 컬럼) | - | cpoc/result/CpocResultView.jsp:L111-L149 |
| 목록 영역 — 표 #3 | 그리드(4개 컬럼) | - | cpoc/result/CpocResultView.jsp:L170-L206 |
| 목록 영역 — 표 #4 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultView.jsp:L214-L262 |
| 목록 영역 — 표 #5 | 그리드(7개 컬럼) | - | cpoc/result/CpocResultView.jsp:L270-L355 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultView.jsp:L155 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpoc/result/CpocResultView.jsp:L198 |
| 버튼 영역 | 접기/펼치기, 목록, 수정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpoc/result/CpocResultView.jsp:L14-L361 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획부서 | planChkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planChkDeptNm} | - | 목록 표 #1 L28 |
| 2 | 점검자 | planInsctrNm | 출력(그리드) | - | - | - | ${resultChkdlist[].planInsctrNm} | - | 목록 표 #1 L28 |
| 3 | 결과부서 | chkDeptNm | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptNm} | - | 목록 표 #1 L28 |
| 4 | 점검자 | insctrNm | 출력(그리드) | - | - | - | ${resultChkdlist[].insctrNm} | - | 목록 표 #1 L28 |
| 5 | 점검결과 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 6 | 상세정보 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 7 | 완료여부 | chkDeptId | 출력(그리드) | - | - | - | ${resultChkdlist[].chkDeptId} | - | 목록 표 #1 L28 |
| 8 | 계획부서 | planEdcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].planEdcDeptNm} | - | 목록 표 #2 L111 |
| 9 | 결과부서 | edcDeptNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptNm} | - | 목록 표 #2 L111 |
| 10 | 교육자 | tcherNm | 출력(그리드) | - | - | - | ${resultEdcdlist[].tcherNm} | - | 목록 표 #2 L111 |
| 11 | 교육결과 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L111 |
| 12 | 상세정보 | edcDeptId | 출력(그리드) | - | - | - | ${resultEdcdlist[].edcDeptId} | - | 목록 표 #2 L111 |
| 13 | 부서 | flmgDeptNm | 출력(그리드) | - | - | - | ${flmgdlist[].flmgDeptNm} | - | 목록 표 #3 L170 |
| 14 | 번호 | flmgSeqNo | 출력(그리드) | - | - | - | ${flmgdlist[].flmgSeqNo} | - | 목록 표 #3 L170 |
| 15 | 보완조치 요구내용 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #3 L170 |
| 16 | 파일첨부 | flmgUnityId | 출력(그리드) | - | - | - | ${flmgdlist[].flmgUnityId} | - | 목록 표 #3 L170 |
| 17 | 부서 | workDeptNm | 출력(그리드) | - | - | - | ${workdlist[].workDeptNm} | - | 목록 표 #4 L214 |
| 18 | 번호 | workSeqNo | 출력(그리드) | - | - | - | ${workdlist[].workSeqNo} | - | 목록 표 #4 L214 |
| 19 | 파견일자 | dsptcDe | 출력(그리드) | - | - | - | ${workdlist[].dsptcDe} | - | 목록 표 #4 L214 |
| 20 | 파견근무자 | dsptcerNm | 출력(그리드) | - | - | - | ${workdlist[].dsptcerNm} | - | 목록 표 #4 L214 |
| 21 | 지원일수 | workspCnt | 출력(그리드) | - | - | - | ${workdlist[].workspCnt} | - | 목록 표 #4 L214 |
| 22 | 사유 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L214 |
| 23 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #4 L214 |
| 24 | 부서 | expnDeptNm | 출력(그리드) | - | - | - | ${expndlist[].expnDeptNm} | - | 목록 표 #5 L270 |
| 25 | 식비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L270 |
| 26 | 교통비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L270 |
| 27 | 숙박비 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L270 |
| 28 | 기타 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L270 |
| 29 | 합계 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L270 |
| 30 | 비고 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #5 L270 |
| 31 | planId | planId | hidden | - | - | - | ${cpocResultVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/result/CpocResultView.jsp:L14 |
| 2 | 접기/펼치기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpoc/result/CpocResultView.jsp:L23 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cpoc/result/list.do / goAction | 페이지 새로고침(목록 재조회) | cpoc/result/CpocResultView.jsp:L359 |
| 4 | 수정 | click | 수정 화면 | form submit(POST) | /cpoc/result/modify.do / goAction | 페이지 이동(새로고침) | cpoc/result/CpocResultView.jsp:L361 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${r.comptAt == 'Y'}"> | 조건부 표시 — r.comptAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L97 |
| JSTL <c:if> | <c:if test="${r.comptAt == 'N'}"> | 조건부 표시 — r.comptAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L98 |
| JSTL <c:if> | <c:if test="${fn:length(expndlist) > 0}"> | 조건부 표시 — fn:length(expndlist) > 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L329 |
| JSTL <c:if> | <c:if test="${cpocResultVO.calBtn}"> | 조건부 표시 — cpocResultVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L360 |
| JSTL <c:set> | <c:set var="sumCgffdAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L292 |
| JSTL <c:set> | <c:set var="sumTrnsportAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L293 |
| JSTL <c:set> | <c:set var="sumStayngAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L294 |
| JSTL <c:set> | <c:set var="sumEtcAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L295 |
| JSTL <c:set> | <c:set var="totalSumAm" value="0"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L296 |
| JSTL <c:set> | <c:set var="sumCgffdAm" value="${sumCgffdAm+r.cgffdAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L299 |
| JSTL <c:set> | <c:set var="sumTrnsportAm" value="${sumTrnsportAm+r.trnsportAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L300 |
| JSTL <c:set> | <c:set var="sumStayngAm" value="${sumStayngAm+r.stayngAm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L301 |
| JSTL <c:forEach> | <c:forEach items="${resultChkdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L75 |
| JSTL <c:forEach> | <c:forEach items="${resultEdcdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L129 |
| JSTL <c:forEach> | <c:forEach items="${flmgdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L186 |
| JSTL <c:forEach> | <c:forEach items="${workdlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L236 |
| <spring:message> | 다국어 메시지 키 49건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L11 |
| <form:form> | <form:form commandName="cpocResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="chkResultCdIdArr_${r.chkDeptId}" queryKey="selectCodeList" paramVal="CPW_213"> | 공통코드 CPW_213(점검부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_213" /> + /api/codes/CPW_213 | L90 |
| 커스텀 태그 <ct:comm> | <ct:comm id="edcResultCdIdArr_${r.edcDeptId}" queryKey="selectCodeList" paramVal="CPW_214"> | 공통코드 CPW_214(교육부서결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_214" /> + /api/codes/CPW_214 | L141 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L155 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L198 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp" %> | 정적 include (업무 공통 조각 화면(IncCpocPlanView)) | <IncCpocPlanView /> | L17 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L359 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L374 |

화면 스크립트 함수: `fn_chkResultViewPopup()` L371, `fn_edcResultViewPopup()` L378

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpocResultList (/cpoc/result/list.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpocResultRegist (/cpoc/result/modify.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPS_010310_13-001 | FN | '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPS_010310_13-002 | FN | '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #2, ③ |
| REQ-FN-CPS_010310_13-003 | FN | '표 #3' 목록에 부서, 번호, 보완조치 요구내용, 파일첨부 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #3, ③ |
| REQ-FN-CPS_010310_13-004 | FN | '표 #4' 목록에 부서, 번호, 파견일자, 파견근무자, 지원일수, 사유, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #4, ③ |
| REQ-FN-CPS_010310_13-005 | FN | '표 #5' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #5, ③ |
| REQ-FN-CPS_010310_13-006 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPS_010310_13-007 | FN | [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPS_010310_13-008 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/result/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPS_010310_13-009 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/result/modify.do). | 유지 | 상 | ④-4 |
| REQ-DT-CPS_010310_13-010 | DT | 화면에서 사용하는 서버 요청 6건(/cpoc/result/view.do, /file/fileList.do, /cpoc/result/list.do, /cpoc/result/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPS_010310_13-011 | SC | 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPS_010310_13-012 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPS_010310_01 | /cpoc/sttus/list.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnAt, srchSttusCdId, srchWorktAt, srchExpnAt, srchRprtAt 외 3 | ModelAndView → CpocSttusList | CpocSttusController.list | 목록 조회 |
| 2 | CPS_010310_01 | /cpoc/sttus/search.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnAt, srchSttusCdId, srchWorktAt, srchExpnAt, srchRprtAt 외 3 | ModelAndView → CpocSttusList | CpocSttusController.list | 목록 조회 |
| 3 | CPS_010310_01 | /cpoc/sttus/dtlexceldown.do | POST | form submit(POST) | 검색 조건 form | 파일(xlsx) | CpocSttusController.dtlexceldown | 사무점검 현황 등록 상세 엑셀다운 |
| 4 | CPS_010310_01 | /cpoc/sttus/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CpocSttusController.exceldown | 엑셀 다운로드 |
| 5 | CPS_010310_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPS_010310_01 | /cpoc/sttus/view.do | POST | form submit(POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchFlpmnAt, srchSttusCdId, srchWorktAt, srchExpnAt, srchRprtAt 외 3 | ModelAndView → CpocSttusView | CpocSttusController.view (GenericController) | 상세 조회 |
| 7 | CPS_010310_02 | /cpoc/sttus/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocSttusRegist | CpocSttusController.modify (GenericController) | 수정 화면 |
| 8 | CPS_010310_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 9 | CPS_010310_02 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 10 | CPS_010310_02 | /cpoc/sttus/list.do | POST | form submit(POST) | - | ModelAndView → CpocSttusList | CpocSttusController.list | 목록 조회 |
| 11 | CPS_010310_02 | /cpoc/result/popup/chkModify.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkRegistPopup | CpocResultController.chkModify | 사무점검 결과보고 점검결과 수정화면 |
| 12 | CPS_010310_02 | /cpoc/result/popup/edcModify.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcRegistPopup | CpocResultController.edcModify | 사무점검 결과보고 교육결과 수정화면 |
| 13 | CPS_010310_02 | /cpoc/result/ajaxEdcDeptInsert.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocResultController.ajaxEdcDeptInsert | 비동기 처리(ajaxEdcDeptInsert) |
| 14 | CPS_010310_02 | /cpoc/result/ajaxEdcDeptDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocResultController.ajaxEdcDeptDelete | 비동기 처리(ajaxEdcDeptDelete) |
| 15 | CPS_010310_02 | /cpoc/sttus/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocSttusController.update (GenericController) | 수정 처리 |
| 16 | CPS_010310_03 | /cpoc/sttus/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocSttusView | CpocSttusController.view (GenericController) | 상세 조회 |
| 17 | CPS_010310_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 18 | CPS_010310_03 | /cpoc/sttus/search.do | POST | 스크립트 처리 | - | ModelAndView → CpocSttusList | CpocSttusController.list | 목록 조회 |
| 19 | CPS_010310_03 | /cpoc/sttus/modify.do | POST | form submit(POST) | - | ModelAndView → CpocSttusRegist | CpocSttusController.modify (GenericController) | 수정 화면 |
| 20 | CPS_010310_03 | /cpoc/result/popup/chkView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 21 | CPS_010310_03 | /cpoc/result/popup/edcView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |
| 22 | CPS_010310_04 | /cpoc/result/popup/chkResultDeptList.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultChkDeptListPopup | CpocResultController.chkResultDeptList | 사무점검 결과보고 부서선택 팝업 목록 |
| 23 | CPS_010310_04 | /cpoc/result/popup/chkResultDeptSearch.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultChkDeptListPopup | CpocResultController.chkResultDeptList | 사무점검 결과보고 부서선택 팝업 검색 |
| 24 | CPS_010310_04 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 25 | CPS_010310_04 | /cpoc/result/popup/ajaxChkResultDeptList.do | POST | Ajax form submit(동기, JSON) | - | JSON {resultCd, message, ...} | CpocResultController.ajaxChkResultDeptList | 비동기 처리(ajaxChkResultDeptList) |
| 26 | CPS_010310_05 | /cpoc/result/popup/chkModify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultChkRegistPopup | CpocResultController.chkModify | 사무점검 결과보고 점검결과 수정화면 |
| 27 | CPS_010310_05 | /cpoc/result/popup/chkUpdate.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultChkRegistPopup | CpocResultController.chkUpdate | 사무점검 결과보고 점검결과 수정처리 |
| 28 | CPS_010310_05 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 29 | CPS_010310_06 | /cpoc/result/popup/chkView.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 30 | CPS_010310_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 31 | CPS_010310_07 | /cpoc/result/popup/edcModify.do | POST | 화면 진입(GET/POST) | edcDeptNm, edcDe, edcHour, edcMin, tcherNm, tcherId, tcherBgnde, edcTrgter 외 4 | ModelAndView → CpocResultEdcRegistPopup | CpocResultController.edcModify | 사무점검 결과보고 교육결과 수정화면 |
| 32 | CPS_010310_07 | /cpoc/result/popup/edcUpdate.do | POST | 화면 진입(GET/POST) | edcDeptNm, edcDe, edcHour, edcMin, tcherNm, tcherId, tcherBgnde, edcTrgter 외 4 | ModelAndView → CpocResultEdcRegistPopup | CpocResultController.edcUpdate | 사무점검 결과보고 교육결과 수정처리 |
| 33 | CPS_010310_07 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 34 | CPS_010310_08 | /cpoc/result/popup/edcView.do | POST | 화면 진입(GET/POST) | edcDeptNm, edcDe, edcHour, edcMin, tcherNm, edcTrgter, edcPlace, atndncerCnt 외 2 | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |
| 35 | CPS_010310_08 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 36 | CPS_010310_09 | /cpoc/result/list.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocResultList | CpocResultController.list (GenericController) | 목록 조회 |
| 37 | CPS_010310_09 | /cpoc/result/search.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocResultList | CpocResultController.list (GenericController) | 목록 조회 |
| 38 | CPS_010310_09 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 39 | CPS_010310_09 | /cpoc/result/modify.do | POST | form submit(POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocResultRegist | CpocResultController.modify (GenericController) | 수정 화면 |
| 40 | CPS_010310_09 | /cpoc/result/view.do | POST | form submit(POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchSttusCdId, srchTy, srchWrd | ModelAndView → CpocResultView | CpocResultController.view (GenericController) | 상세 조회 |
| 41 | CPS_010310_10 | /cpoc/result/popup/list.do | POST | 화면 진입(GET/POST) | srchChkYm, srchChkBgnde, srchChkEndde, srchTy, srchWrd | ModelAndView → CpocResultPopupList | CpocResultController.popupList | 팝업 목록 조회 |
| 42 | CPS_010310_10 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 43 | CPS_010310_10 | /cpoc/result/popup/ajaxList.do | POST | Ajax form submit(동기, JSON) | srchChkYm, srchChkBgnde, srchChkEndde, srchTy, srchWrd | JSON {resultCd, message, ...} | CpocResultController.ajaxList | 팝업 비동기 목록 조회 |
| 44 | CPS_010310_11 | /cpoc/result/popup/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultPopupView | CpocResultController.popupView | 팝업 상세 조회 |
| 45 | CPS_010310_11 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 46 | CPS_010310_11 | /cpoc/result/popup/chkView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 47 | CPS_010310_11 | /cpoc/result/popup/edcView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |
| 48 | CPS_010310_12 | /cpoc/result/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultRegist | CpocResultController.regist (GenericController) | 등록 화면 |
| 49 | CPS_010310_12 | /cpoc/result/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultRegist | CpocResultController.modify (GenericController) | 수정 화면 |
| 50 | CPS_010310_12 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 51 | CPS_010310_12 | /file/fileUploadArr.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUploadArr | 처리(fileUploadArr) |
| 52 | CPS_010310_12 | /cpoc/result/list.do | POST | form submit(POST) | - | ModelAndView → CpocResultList | CpocResultController.list (GenericController) | 목록 조회 |
| 53 | CPS_010310_12 | /cpoc/result/popup/chkModify.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkRegistPopup | CpocResultController.chkModify | 사무점검 결과보고 점검결과 수정화면 |
| 54 | CPS_010310_12 | /cpoc/result/popup/edcModify.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcRegistPopup | CpocResultController.edcModify | 사무점검 결과보고 교육결과 수정화면 |
| 55 | CPS_010310_12 | /cpoc/result/ajaxChkDeptInsert.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocResultController.ajaxChkDeptInsert | 비동기 처리(ajaxChkDeptInsert) |
| 56 | CPS_010310_12 | /cpoc/result/ajaxChkDeptDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocResultController.ajaxChkDeptDelete | 비동기 처리(ajaxChkDeptDelete) |
| 57 | CPS_010310_12 | /cpoc/result/ajaxEdcDeptInsert.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocResultController.ajaxEdcDeptInsert | 비동기 처리(ajaxEdcDeptInsert) |
| 58 | CPS_010310_12 | /cpoc/result/ajaxEdcDeptDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpocResultController.ajaxEdcDeptDelete | 비동기 처리(ajaxEdcDeptDelete) |
| 59 | CPS_010310_12 | /cpoc/result/popup/chkResultDeptList.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkDeptListPopup | CpocResultController.chkResultDeptList | 사무점검 결과보고 부서선택 팝업 목록 |
| 60 | CPS_010310_12 | /cpoc/result/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpocResultController.update (GenericController) | 수정 처리 |
| 61 | CPS_010310_13 | /cpoc/result/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpocResultView | CpocResultController.view (GenericController) | 상세 조회 |
| 62 | CPS_010310_13 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 63 | CPS_010310_13 | /cpoc/result/list.do | POST | form submit(POST) | - | ModelAndView → CpocResultList | CpocResultController.list (GenericController) | 목록 조회 |
| 64 | CPS_010310_13 | /cpoc/result/modify.do | POST | form submit(POST) | - | ModelAndView → CpocResultRegist | CpocResultController.modify (GenericController) | 수정 화면 |
| 65 | CPS_010310_13 | /cpoc/result/popup/chkView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultChkViewPopup | CpocResultController.chkView | 사무점검 결과보고 점검결과 상세조회 |
| 66 | CPS_010310_13 | /cpoc/result/popup/edcView.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpocResultEdcViewPopup | CpocResultController.edcView | 사무점검 결과보고 교육결과 상세조회 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPS_010310_01 | list | /api/cpoc/sttus | GET | ?srchChkYm&srchChkBgnde&srchChkEndde&srchFlpmnAt&srchSttusCdId&srchWorktAt&srchExpnAt&srchRprtAt&srchViewType&srchTy&srchWrd&pageNo&pageSize&sort | { items: [chkYm, reprtDeptNm, chkBgnde, chkDeptCnt, sttusCdNm, rprtSttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_010310_01 | /cpoc/sttus/dtlexceldown.do | /api/cpoc/sttus/dtlexceldown | POST | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_01 | /cpoc/sttus/exceldown.do | /api/cpoc/sttus/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_01 | /cpoc/sttus/view.do | /api/cpoc/sttus/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_02 | cpocSttusVO | /api/cpoc/sttus/{sttusCdId} | GET | path: sttusCdId | { cpocSttusVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_02 | /cpoc/sttus/list.do | /api/cpoc/sttus | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_02 | /cpoc/result/popup/chkModify.do | /api/cpoc/result/popup/chkModify | POST | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_02 | /cpoc/result/popup/edcModify.do | /api/cpoc/result/popup/edcModify | POST | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_02 | /cpoc/result/ajaxEdcDeptInsert.do | /api/cpoc/result/edcDeptInsert | POST | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_02 | /cpoc/result/ajaxEdcDeptDelete.do | /api/cpoc/result/edcDeptDelete | POST | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_03 | cpocSttusVO | /api/cpoc/sttus/{planId} | GET | path: planId | { cpocSttusVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_03 | /cpoc/sttus/search.do | /api/cpoc/sttus | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_03 | /cpoc/result/popup/chkView.do | /api/cpoc/result/popup/chkView | POST | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_03 | /cpoc/result/popup/edcView.do | /api/cpoc/result/popup/edcView | POST | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_04 | cpocResultVO | /api/cpoc/result/popup/chkResultDeptList | GET | - | { cpocResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_05 | cpocResultVO | /api/cpoc/result/popup/chkModify | GET | - | { cpocResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_06 | cpocResultVO | /api/cpoc/result/popup/chkView | GET | - | { cpocResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_07 | cpocResultVO | /api/cpoc/result/popup/edcModify | GET | - | { cpocResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_08 | cpocResultVO | /api/cpoc/result/popup/edcView | GET | - | { cpocResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_09 | list | /api/cpoc/result | GET | ?srchChkYm&srchChkBgnde&srchChkEndde&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [chkYm, resultSj, chkBgnde, chkDeptNm, edcDeptNm, sttusCdNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_010310_09 | /cpoc/result/modify.do | /api/cpoc/result/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_10 | list | /api/cpoc/result/popup | GET | ?srchChkYm&srchChkBgnde&srchChkEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkDeptNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPS_010310_11 | /cpoc/result/popup/view.do | /api/cpoc/result/popup/{id} | GET | path: id | { vo } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_11 | /cpoc/result/popup/chkView.do | /api/cpoc/result/popup/chkView | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_11 | /cpoc/result/popup/edcView.do | /api/cpoc/result/popup/edcView | POST | body: FormReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | cpocResultVO | /api/cpoc/result/new | GET | - | { cpocResultVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/list.do | /api/cpoc/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/popup/chkModify.do | /api/cpoc/result/popup/chkModify | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/popup/edcModify.do | /api/cpoc/result/popup/edcModify | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/ajaxChkDeptInsert.do | /api/cpoc/result/chkDeptInsert | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/ajaxChkDeptDelete.do | /api/cpoc/result/chkDeptDelete | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/ajaxEdcDeptInsert.do | /api/cpoc/result/edcDeptInsert | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/ajaxEdcDeptDelete.do | /api/cpoc/result/edcDeptDelete | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/popup/chkResultDeptList.do | /api/cpoc/result/popup/chkResultDeptList | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_12 | /cpoc/result/update.do | /api/cpoc/result/{sttusCdId} | PUT | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_13 | cpocResultVO | /api/cpoc/result/{planId} | GET | path: planId | { cpocResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_13 | /cpoc/result/list.do | /api/cpoc/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_13 | /cpoc/result/popup/chkView.do | /api/cpoc/result/popup/chkView | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPS_010310_13 | /cpoc/result/popup/edcView.do | /api/cpoc/result/popup/edcView | POST | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_212 | 사무지도점검 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_212 | React Query, 세션 동안 유지 |
| CPW_213 | 점검부서결과 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_213 | React Query, 세션 동안 유지 |
| CPW_214 | 교육부서결과 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_214 | React Query, 세션 동안 유지 |
|  | 공통 조회 참조 데이터 | ct:comm 커스텀 태그(queryKey=) | /api/ref/ | React Query, 화면 진입 시 조회 |
| CPW_212 | 사무지도점검 상태 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_212 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPS_010310_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPS_010310_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_010310_02 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010310_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010310_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_010310_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010310_07 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_010310_08 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010310_11 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPS_010310_12 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPS_010310_13 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 13본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

화면 수가 많아 화면별 열 대신 전체 CRUD와 사용 화면 번호(화면 ID 끝 2자리)로 표기한다.

| 테이블 | 설명 | CRUD(전체) | 사용 화면 |
|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_COSY_PSN_DEPT | 부서 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_COSY_PSN_USER | 사용자 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_PLAN | 사무지도 점검계획 | C, R, U, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_PLAN_CHKDEPT | 사무지도 점검계획 점검대상부서 | C, R, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_PLAN_EDUDEPT | 사무지도 점검계획 교육대상부서 | C, R, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_PLAN_RPRT_CHKDEPT | 사무지도 점검계획 보고 점검대상부서 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT | 사무지도 점검결과 | R, U | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_CHKDEPT | 사무지도 점검결과 점검대상부서 | C, R, U, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_CHKDEPT_CHRG | 사무지도 점검결과 점검대상부서 담당자 | C, R, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_EDUDEPT | 사무지도 점검결과 교육대상부서 | C, R, U, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_EXPNS | 사무지도 점검결과 사용경비 | C, R, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_FLMG | 사무지도 점검결과 조치요구사항 | C, R, U, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_FLMGDTL | 사무지도 점검결과 조치요구사항 상세 | C, R, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_FLPMN | 사무지도 점검결과 사후관리 | C, R, U | 01, 02, 03 |
| TB_CPOC_RESULT_RPRT | 사무지도 점검결과 보고 | R | 01, 02, 03 |
| TB_CPOC_RESULT_RPRT_CHKDEPT | 사무지도 점검결과 보고 점검대상부서 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |
| TB_CPOC_RESULT_WORKSP | 사무지도 점검결과 근무지원현황 | C, R, D | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13 |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPS_010310_01 | CpocSttusController | CpocSttusServiceImpl | CpocSttusMapper | cpoc/sttus/CpocSttusMapper.xml |
| CPS_010310_01 | CpocSttusController | CpocSttusServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_02 | CpocSttusController | CpocSttusServiceImpl | CpocSttusMapper | cpoc/sttus/CpocSttusMapper.xml |
| CPS_010310_02 | CpocSttusController | CpocSttusServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_03 | CpocSttusController | CpocSttusServiceImpl | CpocSttusMapper | cpoc/sttus/CpocSttusMapper.xml |
| CPS_010310_03 | CpocSttusController | CpocSttusServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_04 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_05 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_06 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_07 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_08 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_09 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_10 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_11 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_12 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |
| CPS_010310_13 | CpocResultController | CpocResultServiceImpl | CpocResultMapper | cpoc/result/CpocResultMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpoc/sttus | GET | CpocSttusController.list → CpocSttusServiceImpl → CpocSttusMapper | ?srchChkYm&srchChkBgnde&srchChkEndde&srchFlpmnAt&srchSttusCdId&srchWorktAt&srchExpnAt&srchRprtAt&srchViewType&srchTy&srchWrd&pageNo&pageSize&sort | { items: [chkYm, reprtDeptNm, chkBgnde, chkDeptCnt, sttusCdNm, rprtSttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/sttus/dtlexceldown | POST | CpocSttusController.dtlexceldown → CpocSttusServiceImpl → CpocSttusMapper | 검색 조건 쿼리 | Blob(xlsx) | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/sttus/excel | GET | CpocSttusController.exceldown → CpocSttusServiceImpl → CpocSttusMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/sttus/{planId} | GET | CpocSttusController.view → CpocSttusServiceImpl → CpocSttusMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/sttus/{sttusCdId} | GET | CpocSttusController.modify → CpocSttusServiceImpl → CpocSttusMapper | path: sttusCdId | { cpocSttusVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkModify | POST | CpocResultController.chkModify → CpocResultServiceImpl → CpocResultMapper | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/edcModify | POST | CpocResultController.edcModify → CpocResultServiceImpl → CpocResultMapper | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/edcDeptInsert | POST | CpocResultController.ajaxEdcDeptInsert → CpocResultServiceImpl → CpocResultMapper | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/edcDeptDelete | POST | CpocResultController.ajaxEdcDeptDelete → CpocResultServiceImpl → CpocResultMapper | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkView | POST | CpocResultController.chkView → CpocResultServiceImpl → CpocResultMapper | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/edcView | POST | CpocResultController.edcView → CpocResultServiceImpl → CpocResultMapper | body: CpocSttusVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkResultDeptList | GET | CpocResultController.chkResultDeptList → CpocResultServiceImpl → CpocResultMapper | - | { cpocResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkModify | GET | CpocResultController.chkModify → CpocResultServiceImpl → CpocResultMapper | - | { cpocResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkView | GET | CpocResultController.chkView → CpocResultServiceImpl → CpocResultMapper | - | { cpocResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/edcModify | GET | CpocResultController.edcModify → CpocResultServiceImpl → CpocResultMapper | - | { cpocResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/edcView | GET | CpocResultController.edcView → CpocResultServiceImpl → CpocResultMapper | - | { cpocResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result | GET | CpocResultController.list → CpocResultServiceImpl → CpocResultMapper | ?srchChkYm&srchChkBgnde&srchChkEndde&srchSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [chkYm, resultSj, chkBgnde, chkDeptNm, edcDeptNm, sttusCdNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/{planId} | GET | CpocResultController.modify → CpocResultServiceImpl → CpocResultMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup | GET | CpocResultController.popupList → CpocResultServiceImpl → CpocResultMapper | ?srchChkYm&srchChkBgnde&srchChkEndde&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planId, reprtDeptNm, chkYm, resultSj, chkBgnde, chkDeptNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/{id} | GET | CpocResultController.popupView → CpocResultServiceImpl → CpocResultMapper | path: id | { vo } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/new | GET | CpocResultController.regist → CpocResultServiceImpl → CpocResultMapper | - | { cpocResultVO } 초기값·참조 데이터 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/chkDeptInsert | POST | CpocResultController.ajaxChkDeptInsert → CpocResultServiceImpl → CpocResultMapper | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/chkDeptDelete | POST | CpocResultController.ajaxChkDeptDelete → CpocResultServiceImpl → CpocResultMapper | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/popup/chkResultDeptList | POST | CpocResultController.chkResultDeptList → CpocResultServiceImpl → CpocResultMapper | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpoc/result/{sttusCdId} | PUT | CpocResultController.update → CpocResultServiceImpl → CpocResultMapper | body: CpocResultVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPS_010310_03 | 조건부 표시: cpocSttusVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/sttus/CpocSttusView.jsp:L343 |
| BR-002 | CPS_010310_13 | 조건부 표시: cpocResultVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpoc/result/CpocResultView.jsp:L361 |
| BR-003 | 전 화면 | listFlmgDept() — 조치요구사항 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlmgExmntServiceImpl.java:L30 |
| BR-004 | 전 화면 | listFlmgDtlDept() — 조치요구사항 부서별 상세 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlmgExmntServiceImpl.java:L36 |
| BR-005 | 전 화면 | listFlmgDtlDeptAll() — 조치요구사항 전체 상세 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlmgExmntServiceImpl.java:L42 |
| BR-006 | 전 화면 | selectFmlgCompCnt() — 미처리건 수 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlmgExmntServiceImpl.java:L88 |
| BR-007 | 전 화면 | trsmSend() — 메일발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlmgExmntServiceImpl.java:L94 |
| BR-008 | 전 화면 | trsmTargetArr() — 메일발송 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlmgExmntServiceImpl.java:L108 |
| BR-009 | 전 화면 | listFlpmnDept() — 조치요구사항 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L31 |
| BR-010 | 전 화면 | listFlpmnSelect() — 사후보고대상부서 선택 리스트(팝업) | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L37 |
| BR-011 | 전 화면 | selectFlpmnCompCnt() — 미처리건 수 조회 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L72 |
| BR-012 | 전 화면 | trsmSend() — 메일발송 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L78 |
| BR-013 | 전 화면 | trsmTargetArr() — 메일발송 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocFlpmnExmntServiceImpl.java:L92 |
| BR-014 | 전 화면 | listChkDept() — 점검대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L116 |
| BR-015 | 전 화면 | listEdcDept() — 교육대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L121 |
| BR-016 | 전 화면 | listPlanSelect() — 계획보고부서 선택 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocPlanServiceImpl.java:L126 |
| BR-017 | 전 화면 | listChkDept() — 점검대상부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpocResultServiceImpl.java:L184 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 점검년월(chkYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocSttusVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/sttus/CpocSttus.xml |
| 점검시작일자(chkBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocSttusVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/sttus/CpocSttus.xml |
| 점검종료일자(chkEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocSttusVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/sttus/CpocSttus.xml |
| 점검결과제목(resultSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocSttusVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/sttus/CpocSttus.xml |
| 점검결과내용(resultCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpocSttusVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/sttus/CpocSttus.xml |
| 점검일자(chkDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 전점검일자(beforeDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검자(insctrId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검대상시작년월(chkResultBgnym) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검대상종료년월(chkResultEndym) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 주요지적사항(mainCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 조치내용(managtCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 보완확인사항(splemntCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 고객창구환경 및 건의사항(sugestCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateChkDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| chargerIdArr.length == 0 && chargerIdArr.get(0) == null | 스크립트 검증 | 담당자를 추가해 주세요. | JS | Zod refine / 서버 검증 | cpoc/result/CpocResultChkRegistPopup.jsp:L195 |
| 교육일시(edcDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L23 |
| 교육일시(edcHour) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L23 |
| 교육일시(edcMin) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L23 |
| 교육대상자(edcTrgter) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L38 |
| 교육지역/장소(edcPlace) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L42 |
| 참석인원(atndncerCnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L44 |
| 교육내용(edcCn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpoc/result/CpocResultEdcRegistPopup.jsp:L48 |
| 교육일자(edcDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 교육시각(edcHour) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 교육분(edcMin) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 교육자(tcherId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 교육대상자(edcTrgter) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 교육지역/장소(edcPlace) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 참석인원(atndncerCnt) | 필수, integer | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 교육내용(edcCn) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateEdcDeptResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검년월(chkYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검시작일자(chkBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검종료일자(chkEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검결과제목(resultSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpocResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |
| 점검결과내용(resultCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpocResultVO) | Zod 스키마 + 서버 @Valid | validator/cpoc/result/CpocResult.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 점검대상부서 점검결과를 선택해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L764 |
| MSG-002 | 알림 | 점검대상부서 완료여부를 선택해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L773 |
| MSG-003 | 알림 | 미점검이 아닌 경우 점검결과를 등록해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L796 |
| MSG-004 | 알림 | 교육대상부서 교육결과를 선택해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L818 |
| MSG-005 | 알림 | 미실시가 아닌 경우 교육결과를 등록해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L841 |
| MSG-006 | 알림 | 파견일자를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L868 |
| MSG-007 | 알림 | 파견근무자를 선택해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L881 |
| MSG-008 | 알림 | 지원일수를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L889 |
| MSG-009 | 알림 | 근무지원 사유를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L903 |
| MSG-010 | 알림 | 식비를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L945 |
| MSG-011 | 알림 | 교통비를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L959 |
| MSG-012 | 알림 | 숙박비를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L973 |
| MSG-013 | 알림 | 기타비를 입력해 주세요. | alert() → Toast | cpoc/sttus/CpocSttusRegist.jsp:L987 |
| MSG-014 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpoc/sttus/CpocSttusRegist.jsp:L1013 |
| MSG-015 | 알림 | 담당자를 추가해 주세요. | alert() → Toast | cpoc/result/CpocResultChkRegistPopup.jsp:L196 |
| MSG-016 | 알림 | 보완조치 요구내용을 입력해 주세요. | alert() → Toast | cpoc/result/CpocResultRegist.jsp:L808 |
| MSG-017 | 확인 | 확정하시겠습니까? | confirm() → 확인 모달 | cpoc/result/CpocResultRegist.jsp:L1089 |
| MSG-018 | 서버 | 점검년월 (cpw.cpoc.chkYm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 센터명 (cpw.cpoc.centerDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 점검시작일자 (cpw.cpoc.chkBgnde) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 점검종료일자 (cpw.cpoc.chkEndde) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 점검결과제목 (cpw.cpoc.resultSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 점검결과내용 (cpw.cpoc.resultCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 점검대상부서 (cpw.cpoc.chkDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 교육대상부서 (cpw.cpoc.edcDept) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 결과상태 (cpw.cpoc.resultSttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 최종보고상태 (cpw.cpoc.rprtSttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 근무지원(건) (cpw.cpoc.workCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 사용경비(건) (cpw.cpoc.expnsCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-030 | 서버 | 조치요구 (cpw.cpoc.flmgCnt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-031 | 서버 | 사후관리 (cpw.cpoc.flpmnInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-032 | 서버 | 완료 (common.compt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-033 | 서버 | 전체 (common.all) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-034 | 서버 | 사무점검 점검현황 (cpw.cpoc.sttusInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-035 | 서버 | 식별번호 (cpw.cpoc.planNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-036 | 서버 | 계획년월 (cpw.cpoc.planYm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-037 | 서버 | 점검시작일자 (cpw.cpoc.planBgnde) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-038 | 서버 | 점검종료일자 (cpw.cpoc.planEndde) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-039 | 서버 | 점검명 (cpw.cpoc.planSj) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-040 | 서버 | 점검내용 (cpw.cpoc.planCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-041 | 서버 | 보고부서 (cpw.cpoc.reprtDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-042 | 서버 | 상태 (cpw.cpoc.sttusCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-043 | 서버 | 점검계획 (cpw.cpoc.planInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-044 | 서버 | 이행조치여부 (cpw.cpoc.rprtAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-045 | 서버 | 이행조치완료여부 (cpw.cpoc.rprtComptAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-046 | 서버 | 사후관리여부 (cpw.cpoc.flpmnAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-047 | 서버 | 사후관리완료여부 (cpw.cpoc.flpmnComptAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-048 | 서버 | 점검결과 (cpw.cpoc.resultInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-049 | 서버 | 점검자 (cpw.cpoc.insctrId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-050 | 서버 | 완료여부 (cpw.cpoc.comptAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-051 | 서버 | 담당자 (cpw.cpoc.chargerId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-052 | 서버 | 점검일자 (cpw.cpoc.chkDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-053 | 서버 | 전점검일자 (cpw.cpoc.beforeDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-054 | 서버 | 점검대상시작월 (cpw.cpoc.chkTargetBgnym) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-055 | 서버 | 점검대상종료월 (cpw.cpoc.chkTargetEndym) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-056 | 서버 | 주요지적사항 (cpw.cpoc.mainCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-057 | 서버 | 조치내용 (cpw.cpoc.managtCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-058 | 서버 | 보완확인사항 (cpw.cpoc.splemntCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-059 | 서버 | 고객창구환경 및 건의사항 (cpw.cpoc.sugestCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-060 | 서버 | 교육결과 (cpw.cpoc.edcResultCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 사무점검 현황 등록 목록 (/cpoc/sttus/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010310_01 |
| 사무점검 현황 등록 검색 (/cpoc/sttus/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPS_010310_02 |
| 사무점검 현황 등록 상세조회 (/cpoc/sttus/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_010310_03 |
| 사무점검 현황 등록 엑셀다운 (/cpoc/sttus/exceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_010310_04 |
| 사무점검 현황 등록 상세 엑셀다운 (/cpoc/sttus/dtlexceldown.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPS_010310_05 |
| 사무점검 현황 결과 수정화면 (/cpoc/sttus/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPC_010310_06 |
| 사무점검 현황 결과 수정처리 (/cpoc/sttus/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPC_010310_07 |
| 사무점검 결과보고 점검결과 수정화면 (/cpoc/result/popup/chkModify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_010304_10 |
| 사무점검 결과보고 점검결과 수정처리 (/cpoc/result/popup/chkUpdate.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_010304_11 |
| 사무점검 결과보고 점검결과 상세조회 (/cpoc/result/popup/chkView.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_010304_12 |
| 사무점검 결과보고 교육결과 수정화면 (/cpoc/result/popup/edcModify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPS_010304_13 |
| 사무점검 결과보고 교육결과 수정처리 (/cpoc/result/popup/edcUpdate.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPS_010304_14 |
| 사무점검 결과보고 교육결과 상세조회 (/cpoc/result/popup/edcView.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPS_010304_15 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 378곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: planId, sttusCdId, chkDeptIdArr, chkDeptBgndeArr, chkDeptNmArr, insctrId, edcDeptIdArr, edcDeptBgndeArr, edcDeptNmArr, tcherId, workDeptIdArr, workDeptBgndeArr, workSeqNoArr, dsptcerIdArr, dsptcerBgndeArr, expnDeptIdArr, expnDeptBgndeArr, flmgDeptId, flmgDeptBgnde, flmgDeptNm 외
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
| CPS_010310_01 | /cpoc/sttus/list.do, /cpoc/sttus/search.do | /cpoc/sttus | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010310_02 | /cpoc/sttus/modify.do | /cpoc/sttus/new , /cpoc/sttus/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010310_03 | /cpoc/sttus/view.do | /cpoc/sttus/:planId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010310_04 | /cpoc/result/popup/chkResultDeptList.do, /cpoc/result/popup/chkResultDeptSearch.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_05 | /cpoc/result/popup/chkModify.do, /cpoc/result/popup/chkUpdate.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_06 | /cpoc/result/popup/chkView.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_07 | /cpoc/result/popup/edcModify.do, /cpoc/result/popup/edcUpdate.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_08 | /cpoc/result/popup/edcView.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_09 | /cpoc/result/list.do, /cpoc/result/search.do | /cpoc/result | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010310_10 | /cpoc/result/popup/list.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_11 | /cpoc/result/popup/view.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPS_010310_12 | /cpoc/result/regist.do, /cpoc/result/modify.do | /cpoc/result/new , /cpoc/result/:sttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPS_010310_13 | /cpoc/result/view.do | /cpoc/result/:planId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPS_010310_01, CPS_010310_09, CPS_010310_10 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPS_010310_01, CPS_010310_02, CPS_010310_03, CPS_010310_04, CPS_010310_05, CPS_010310_06, CPS_010310_09, CPS_010310_10, CPS_010310_11, CPS_010310_12, CPS_010310_13 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPS_010310_01, CPS_010310_04, CPS_010310_09, CPS_010310_10 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPS_010310_01, CPS_010310_02, CPS_010310_03, CPS_010310_04, CPS_010310_05, CPS_010310_07, CPS_010310_09, CPS_010310_10, CPS_010310_11, CPS_010310_12, CPS_010310_13 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPS_010310_01, CPS_010310_02, CPS_010310_07, CPS_010310_09, CPS_010310_11, CPS_010310_12, CPS_010310_13 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPS_010310_04, CPS_010310_05, CPS_010310_06, CPS_010310_07, CPS_010310_08, CPS_010310_10, CPS_010310_11 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPS_010310_02, CPS_010310_05, CPS_010310_07, CPS_010310_12 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPS_010310_02, CPS_010310_05, CPS_010310_07, CPS_010310_12 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPS_010310_02, CPS_010310_05, CPS_010310_07, CPS_010310_12 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPS_010310_02, CPS_010310_03, CPS_010310_06, CPS_010310_08, CPS_010310_11, CPS_010310_13 |  |
| 업무 | <CpocSttusList /> | cpoc/sttus/CpocSttusList.jsp | CPS_010310_01 | 목록 |
| 업무 | <CpocSttusRegist /> | cpoc/sttus/CpocSttusRegist.jsp | CPS_010310_02 | 등록·수정 |
| 업무 | <CpocSttusView /> | cpoc/sttus/CpocSttusView.jsp | CPS_010310_03 | 상세 |
| 업무 | <CpocResultChkDeptListPopup /> | cpoc/result/CpocResultChkDeptListPopup.jsp | CPS_010310_04 | 팝업 |
| 업무 | <CpocResultChkRegistPopup /> | cpoc/result/CpocResultChkRegistPopup.jsp | CPS_010310_05 | 팝업 |
| 업무 | <CpocResultChkViewPopup /> | cpoc/result/CpocResultChkViewPopup.jsp | CPS_010310_06 | 팝업 |
| 업무 | <CpocResultEdcRegistPopup /> | cpoc/result/CpocResultEdcRegistPopup.jsp | CPS_010310_07 | 팝업 |
| 업무 | <CpocResultEdcViewPopup /> | cpoc/result/CpocResultEdcViewPopup.jsp | CPS_010310_08 | 팝업 |
| 업무 | <CpocResultList /> | cpoc/result/CpocResultList.jsp | CPS_010310_09 | 목록 |
| 업무 | <CpocResultPopupList /> | cpoc/result/CpocResultPopupList.jsp | CPS_010310_10 | 팝업 |
| 업무 | <CpocResultPopupView /> | cpoc/result/CpocResultPopupView.jsp | CPS_010310_11 | 팝업 |
| 업무 | <CpocResultRegist /> | cpoc/result/CpocResultRegist.jsp | CPS_010310_12 | 등록·수정 |
| 업무 | <CpocResultView /> | cpoc/result/CpocResultView.jsp | CPS_010310_13 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPS_010310_01, CPS_010310_02, CPS_010310_03, CPS_010310_09, CPS_010310_12, CPS_010310_13 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPS_010310_01, CPS_010310_02, CPS_010310_03, CPS_010310_09, CPS_010310_12, CPS_010310_13 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPS_010310_04, CPS_010310_05, CPS_010310_06, CPS_010310_07, CPS_010310_08, CPS_010310_10, CPS_010310_11 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPS_010310_02, CPS_010310_04, CPS_010310_10, CPS_010310_12 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPS_010310_02, CPS_010310_05, CPS_010310_07, CPS_010310_12 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPS_010310_07 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-006 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPS_010310_01, CPS_010310_02, CPS_010310_03, CPS_010310_04, CPS_010310_05, CPS_010310_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPS_010310_01 | REQ-FN-CPS_010310_01-001 — 검색 조건(점검년월, 점검기간, ~, 사후관리여부, 결과상태, 근무지원여부, 사용경비여부, 이행조치여부, 조회기준, 검색구분, 검색어)으로 사무점검 현황 목록 대상을 조회할 수 있 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-FN-CPS_010310_01-002 — '검색 결과 총 n 건' 목록에 점검년월, 센터명, 점검기간, 점검대상부서, 결과상태, 최종보고상태, 근무지원(건), 사용경비(건), 조치요구, 사후관리, 완료, 전체, 완료, 전 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-FN-CPS_010310_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/sttus/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-FN-CPS_010310_01-004 — [상세엑셀다운] 기능을 제공해야 한다 — 사무점검 현황 등록 상세 엑셀다운 (/cpoc/sttus/dtlexceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-FN-CPS_010310_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cpoc/sttus/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-FN-CPS_010310_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-SC-CPS_010310_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 상세엑셀다운, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_01 | REQ-FN-CPS_010310_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-001 — '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-002 — '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-003 — '표 #3' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-004 — '표 #4' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-005 — '표 #5' 목록에 부서, 파견일자, 파견근무자, 지원일수, 사유, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-006 — '표 #6' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-007 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-008 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-009 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-010 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-011 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/sttus/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-012 — [저장] 기능을 제공해야 한다 — 수정 처리 (/cpoc/sttus/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-013 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-014 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-BR-CPS_010310_02-018 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-SC-CPS_010310_02-019 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 추가, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_02 | REQ-FN-CPS_010310_02-020 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-001 — '표 #1' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-002 — '표 #2' 목록에 점검대상부서, 번호, 조치일자, 사후조치결과, 증적파일, 조치상태, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-003 — '표 #3' 목록에 부서, 번호, 파견일자, 파견근무자, 지원일수, 사유, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-004 — '표 #4' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-005 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-006 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-007 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/sttus/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-008 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/sttus/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-BR-CPS_010310_03-010 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(4건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-SC-CPS_010310_03-011 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_03 | REQ-FN-CPS_010310_03-012 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_04 | REQ-FN-CPS_010310_04-001 — '검색 결과 총 n 건' 목록에 선택(체크박스), 점검년월, 점검기간, 점검대상부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_04 | REQ-FN-CPS_010310_04-002 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_04 | REQ-FN-CPS_010310_04-003 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_04 | REQ-FN-CPS_010310_04-004 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_04 | REQ-FN-CPS_010310_04-005 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_04 | REQ-SC-CPS_010310_04-009 — 버튼유형(COM_020) 권한에 따라 [선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-FN-CPS_010310_05-001 — '표 #1' 목록에 이름, 부서, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-FN-CPS_010310_05-002 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-FN-CPS_010310_05-003 — [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-FN-CPS_010310_05-004 — [저장] 기능을 제공해야 한다 — 사무점검 결과보고 점검결과 수정처리 (/cpoc/result/popup/chkUpdate.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-FN-CPS_010310_05-005 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-SC-CPS_010310_05-009 — 버튼유형(COM_020) 권한에 따라 [검색, 추가, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_05 | REQ-FN-CPS_010310_05-010 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_06 | REQ-FN-CPS_010310_06-001 — '표 #1' 목록에 이름, 부서 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_06 | REQ-FN-CPS_010310_06-004 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-FN-CPS_010310_07-001 — 교육대상부서, 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 교육일시, 교육자, 교육대상자, 교육지역/장소, 참 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-FN-CPS_010310_07-002 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-FN-CPS_010310_07-003 — [저장] 기능을 제공해야 한다 — 사무점검 결과보고 교육결과 수정처리 (/cpoc/result/popup/edcUpdate.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-FN-CPS_010310_07-004 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-BR-CPS_010310_07-008 — 필수 항목(교육일시, 교육대상자, 교육지역/장소, 참석인원, 교육내용) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-SC-CPS_010310_07-009 — 버튼유형(COM_020) 권한에 따라 [검색, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_07 | REQ-FN-CPS_010310_07-010 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_08 | REQ-FN-CPS_010310_08-001 — 교육대상부서, 교육일시, 교육자, 교육대상자, 교육지역/장소, 참석인원, 교육내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_08 | REQ-FN-CPS_010310_08-004 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_09 | REQ-FN-CPS_010310_09-001 — 검색 조건(점검년월, 점검기간, ~, 상태, 검색구분, 검색어)으로 사무점검 현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_09 | REQ-FN-CPS_010310_09-002 — '검색 결과 총 n 건' 목록에 점검년월, 점검결과제목, 점검기간, 점검대상부서, 교육대상부서, 상태 컬럼을 표시해야 한다 (정렬: 점검년월, 점검결과제목, 점검기간, 점검대상부서 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_09 | REQ-FN-CPS_010310_09-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpoc/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_09 | REQ-FN-CPS_010310_09-004 — 목록 행 선택 시 '수정 화면' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_09 | REQ-SC-CPS_010310_09-007 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-001 — 검색 조건(점검년월, 점검기간, ~, 검색구분, 검색어)으로 사무점검 현황 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-002 — '검색 결과 총 n 건' 목록에 선택(체크박스), 보고부서, 점검년월, 점검결과제목, 점검기간, 점검대상부서, 교육대상부서 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-003 — '표 #2' 목록에 선택된 리스트 컬럼을 표시해야 한다 · 서버 페이징 지원. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-004 — [검색] 기능을 제공해야 한다 — 팝업 비동기 목록 조회 (/cpoc/result/popup/ajaxList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-005 — [선택] 기능을 제공해야 한다 — 창 닫기. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-006 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-FN-CPS_010310_10-007 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_10 | REQ-SC-CPS_010310_10-011 — 버튼유형(COM_020) 권한에 따라 [검색, 선택, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-001 — '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-002 — '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-003 — '표 #3' 목록에 점검대상부서, 번호, 보완조치 요구내용, 파일첨부, 조치결과, 조치일자, 조치결과내용, 증적파일, 검토의견, 검토결과, 검토일자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-004 — '표 #4' 목록에 부서, 번호, 파견일자, 파견근무자, 지원일수, 사유, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-005 — '표 #5' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-006 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-007 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-BR-CPS_010310_11-010 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-SC-CPS_010310_11-011 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_11 | REQ-FN-CPS_010310_11-012 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-001 — '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-002 — '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-003 — '표 #3' 목록에 부서, 보완조치 요구내용, 파일첨부, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-004 — '표 #4' 목록에 부서, 파견일자, 파견근무자, 지원일수, 사유, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-005 — '표 #5' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-006 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-007 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-008 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-009 — [추가] 기능을 제공해야 한다 — 사무점검 결과보고 부서선택 팝업 목록 (/cpoc/result/popup/chkResultDeptList.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-010 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-011 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-012 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/result/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-013 — [임시저장] 기능을 제공해야 한다 — 수정 처리 (/cpoc/result/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-014 — [확정] 기능을 제공해야 한다 — 수정 처리 (/cpoc/result/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-015 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-016 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-017 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-SC-CPS_010310_12-021 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 추가, 목록, 임시저장, 확정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_12 | REQ-FN-CPS_010310_12-022 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-001 — '표 #1' 목록에 계획부서, 점검자, 결과부서, 점검자, 점검결과, 상세정보, 완료여부 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-002 — '표 #2' 목록에 계획부서, 결과부서, 교육자, 교육결과, 상세정보 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-003 — '표 #3' 목록에 부서, 번호, 보완조치 요구내용, 파일첨부 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-004 — '표 #4' 목록에 부서, 번호, 파견일자, 파견근무자, 지원일수, 사유, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-005 — '표 #5' 목록에 부서, 식비, 교통비, 숙박비, 기타, 합계, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-006 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-007 — [접기/펼치기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-008 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpoc/result/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-009 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpoc/result/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-SC-CPS_010310_13-011 — 버튼유형(COM_020) 권한에 따라 [접기/펼치기, 목록, 수정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPS_010310_13 | REQ-FN-CPS_010310_13-012 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
