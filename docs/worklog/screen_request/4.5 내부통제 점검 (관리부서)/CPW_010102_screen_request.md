# JSP → React 전환 요구사항 정의서 — CPW_010102 준법점검 결과

> 근거: `blueit/docs/screen_analize.pdf` 4.5 내부통제 점검(관리부서) No.26 · 메뉴 ID CPW_010102 · 진입 URL `/cpcc/result/list.do`  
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
| 포함 범위 | CPW_010102 메뉴(내부통제 점검 > 준법업무 점검 > 준법점검 결과) 화면 JSP 17본: CpccResultList, CpccResultRegist, CpccResultView, CpccPnttList, CpccPnttRegist, CpccPnttView, CpccHrDspsList, CpccHrDspsRegist, CpccHrDspsView, CpccAdmDspsList, CpccAdmDspsRegist, CpccAdmDspsView, CpccPlanList, CpccPlanPopupList, CpccPlanPopupView, CpccPlanRegist, CpccPlanView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 준법점검 점검 종류 | 공통코드 CPW_014 — 정기, 수시, 기타 |
| 업무상태[5단계] | 공통코드 COM_021 — 작성, 회수, 진행, 반려, 완료 |
| 준법점검 지적사항 업무구분 | 공통코드 CPW_016 — 공통, 기타 |
| 준법점검 인사처분 징계상세구분 | 공통코드 CPW_019 — 해당없음, 기타, 5일, 10일, 15일, 20일, 25일, 1개월, 2개월, 3개월, 4개월, 5개월, 6개월 |
| 준법점검 인사처분 징계구분 | 공통코드 CPW_018 — 해고, 정직, 감봉, 견책, 위탁해지, 영업/업무정지, 문책경고(중), 문책경고(경), 경고, 주의 |
| 준법점검 행정처분 행정처분 | 공통코드 CPW_020 — 해당없음, 시정, 개선, 통보, 주의 |
| 준법점검 행정처분 재정처분 | 공통코드 CPW_021 — 해당없음, 변상, 회수, 환급, 기타 |
| 준법점검 계획 상태 | 공통코드 CPW_015 — 작성, 완료 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_010102_01 | 준법점검 결과 목록 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccResultList.jsp | /cpcc/result/list.do, /cpcc/result/search.do | CpccResultController.list(), CpccResultController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_010102_02 | 준법점검 결과 등록/수정 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccResultRegist.jsp | /cpcc/result/regist.do, /cpcc/result/modify.do | CpccResultController.regist(), CpccResultController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPW_010102_03 | 준법점검 결과 상세 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccResultView.jsp | /cpcc/result/view.do | CpccResultController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPW_010102_04 | 준법점검 결과 목록 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccPnttList.jsp | /cpcc/result/pntt/list.do | CpccPnttController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPW_010102_05 | 준법점검 결과 등록/수정 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccPnttRegist.jsp | /cpcc/result/pntt/regist.do, /cpcc/result/pntt/modify.do | CpccPnttController.regist(), CpccPnttController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_010102_06 | 준법점검 결과 상세 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccPnttView.jsp | /cpcc/result/pntt/view.do | CpccPnttController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_010102_07 | 준법점검 결과 목록 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccHrDspsList.jsp | /cpcc/result/hrdsps/list.do | CpccHrDspsController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPW_010102_08 | 준법점검 결과 등록/수정 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccHrDspsRegist.jsp | /cpcc/result/hrdsps/regist.do, /cpcc/result/hrdsps/modify.do | CpccHrDspsController.regist(), CpccHrDspsController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_010102_09 | 준법점검 결과 상세 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccHrDspsView.jsp | /cpcc/result/hrdsps/view.do | CpccHrDspsController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_010102_10 | 준법점검 결과 목록 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccAdmDspsList.jsp | /cpcc/result/admdsps/list.do | CpccAdmDspsController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPW_010102_11 | 준법점검 결과 등록/수정 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccAdmDspsRegist.jsp | /cpcc/result/admdsps/regist.do, /cpcc/result/admdsps/modify.do | CpccAdmDspsController.regist(), CpccAdmDspsController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_010102_12 | 준법점검 결과 상세 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/result/CpccAdmDspsView.jsp | /cpcc/result/admdsps/view.do | CpccAdmDspsController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_010102_13 | 준법점검 결과 목록 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/plan/CpccPlanList.jsp | /cpcc/plan/list.do, /cpcc/plan/search.do | CpccPlanController.list(), CpccPlanController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_010102_14 | 준법점검 결과 팝업 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/plan/CpccPlanPopupList.jsp | /cpcc/plan/popup/list.do, /cpcc/plan/popup/search.do | CpccPlanController.popupList(), CpccPlanController.popupList() | 팝업 | N | 개선(모달) | 상 | 중 |  |
| CPW_010102_15 | 준법점검 결과 팝업 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/plan/CpccPlanPopupView.jsp | /cpcc/plan/popup/view.do | CpccPlanController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPW_010102_16 | 준법점검 결과 등록/수정 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/plan/CpccPlanRegist.jsp | /cpcc/plan/regist.do, /cpcc/plan/modify.do | CpccPlanController.regist(), CpccPlanController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_010102_17 | 준법점검 결과 상세 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 | /WEB-INF/jsp/cpcc/plan/CpccPlanView.jsp | /cpcc/plan/view.do | CpccPlanController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |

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
| /sanctn/incSanctnLine.do | 결재선 영역 | 53 | <SanctnLine /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /cpcc/result/admdsps/list.do | 부분 화면 포함(list) | 2 | <List /> |
| /cpcc/result/hrdsps/list.do | 부분 화면 포함(list) | 2 | <List /> |
| /cpcc/result/pntt/list.do | 부분 화면 포함(list) | 2 | <List /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPW_010102_01] 준법점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_01 / 준법점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccResultList.jsp (105 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpcc/result/list.do); CpccResultController.list → /cpcc/result/list.do; CpccResultController.list → /cpcc/result/search.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 결과년도, 점검종류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpcc/result/CpccResultList.jsp:L8-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(10개 컬럼), 페이징 | 행 클릭: fn_view('${r.resultId}'); | cpcc/result/CpccResultList.jsp:L48-L94 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcc/result/CpccResultList.jsp:L95 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccResultList.jsp:L36-L44 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 결과년도 | srchYy | 텍스트 | N | - | - | ${cpccResultVO.srchYy} | - | 검색 조건 · L11 |
| 2 | 점검종류 | srchResultKndCdId | 선택(콤보) | N | 전체 | - | ${cpccResultVO.srchResultKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L16 |
| 3 | 상태 | srchResultSttusCdId | 선택(콤보) | N | 전체 | - | ${cpccResultVO.srchResultSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L21 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cpccResultVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpccResultVO.srchWrd} | - | 검색 조건 · L32 |
| 6 | 결과년월 | resultYm | 출력(그리드) | - | - | - | ${list[].resultYm} | - | 목록 표 #1 L48 · 정렬키 RESULT_YM |
| 7 | 점검종류 | resultKndCdNm | 출력(그리드) | - | - | - | ${list[].resultKndCdNm} | - | 목록 표 #1 L48 · 정렬키 RESULT_KND_CD_NM |
| 8 | 점검기간 | resultBgnde | 출력(그리드) | - | - | - | ${list[].resultBgnde} | - | 목록 표 #1 L48 · 정렬키 RESULT_BGNDE, RESULT_ENDDE |
| 9 | 제목 | resultSj | 출력(그리드) | - | - | - | ${list[].resultSj} | - | 목록 표 #1 L48 · 정렬키 RESULT_SJ |
| 10 | 지적사항및처분수 | resultDspsCnt | 출력(그리드) | - | - | - | ${list[].resultDspsCnt} | - | 목록 표 #1 L48 · 정렬키 RESULT_DSPS_CNT |
| 11 | 인사처분수 | resultHrCnt | 출력(그리드) | - | - | - | ${list[].resultHrCnt} | - | 목록 표 #1 L48 · 정렬키 RESULT_HR_CNT |
| 12 | 기타수 | resultPnttCnt | 출력(그리드) | - | - | - | ${list[].resultPnttCnt} | - | 목록 표 #1 L48 · 정렬키 RESULT_PNTT_CNT |
| 13 | 상태 | resultSttusCdNm | 출력(그리드) | - | - | - | ${list[].resultSttusCdNm} | - | 목록 표 #1 L48 · 정렬키 RESULT_STTUS_CD_ID |
| 14 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L48 · 정렬키 UPD_USER_NM |
| 15 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L48 · 정렬키 UPD_DT |
| 16 | resultId | resultId | hidden | - | - | - | ${cpccResultVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcc/result/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcc/result/CpccResultList.jsp:L36 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/result/regist.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccResultList.jsp:L44 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcc/result/view.do / fn_view | 페이지 이동(새로고침) | cpcc/result/CpccResultList.jsp:L48 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L79 |
| <spring:message> | 다국어 메시지 키 20건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpccResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L16 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultSttusCdId" queryKey="selectCodeList" paramVal="COM_021"> | 공통코드 COM_021(업무상태[5단계]) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_021" /> + /api/codes/COM_021 | L21 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L95 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L36 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L95 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L66 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L11 |

화면 스크립트 함수: `fn_view()` L101

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccResultRegist (/cpcc/result/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccResultView (/cpcc/result/view.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_01-001 | FN | 검색 조건(결과년도, 점검종류, 상태, 검색구분, 검색어)으로 준법점검 결과 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010102_01-002 | FN | '검색 결과 총 n 건' 목록에 결과년월, 점검종류, 점검기간, 제목, 지적사항및처분수, 인사처분수, 기타수, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 결과년월, 점검종류, 점검기간, 제목, 지적사항및처분수, 인사처분수, 기타수, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcc/result/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010102_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/list.do, /cpcc/result/search.do, /cpcc/result/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPW_010102_02] 준법점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_02 / 준법점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccResultRegist.jsp (412 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do, /cpcc/result/admdsps/list.do, /cpcc/result/hrdsps/list.do, /cpcc/result/pntt/list.do |
| 진입 경로 | CpccResultController.regist → /cpcc/result/regist.do; CpccResultController.modify → /cpcc/result/modify.do |
| 호출 파라미터 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cpcc/result/CpccResultRegist.jsp:L27-L115 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpcc/result/CpccResultRegist.jsp:L19 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcc/result/CpccResultRegist.jsp:L133 |
| 포함 영역 | /cpcc/result/admdsps/list.do | 부분 화면 포함(list) | cpcc/result/CpccResultRegist.jsp:L163 |
| 포함 영역 | /cpcc/result/hrdsps/list.do | 부분 화면 포함(list) | cpcc/result/CpccResultRegist.jsp:L171 |
| 포함 영역 | /cpcc/result/pntt/list.do | 부분 화면 포함(list) | cpcc/result/CpccResultRegist.jsp:L179 |
| 버튼 영역 | 검색, 취소, 추가, 전체삭제, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccResultRegist.jsp:L48-L202 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | chckUserId | 출력(그리드) | - | - | - | ${ulist[].chckUserId} | - | 목록 표 #1 L27 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${ulist[].deptNm} | - | 목록 표 #1 L27 |
| 3 | 비고 | chckUserRm | 출력(그리드) | - | - | - | ${ulist[].chckUserRm} | - | 목록 표 #1 L27 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L27 |
| 5 | resultSttusCdId | resultSttusCdId | hidden | - | - | - | ${cpccResultVO.resultSttusCdId} | - | 화면 간 전달 값 · L14 |
| 6 | planId | planId | hidden | - | - | - | ${cpccResultVO.planId} | - | 화면 간 전달 값 · L15 |
| 7 | resultNmpr | resultNmpr | hidden | - | - | - | ${cpccResultVO.resultNmpr} | - | 화면 간 전달 값 · L16 |
| 8 | chckUserIdArr | chckUserIdArr | hidden | - | - | - | ${cpccResultVO.chckUserIdArr} | - | 화면 간 전달 값 · L105 |
| 9 | chckUserBgndeArr | chckUserBgndeArr | hidden | - | - | - | ${cpccResultVO.chckUserBgndeArr} | - | 화면 간 전달 값 · L106 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpcc/plan/popup/list.do / fn_getPlanPopup | 화면 내 처리 | cpcc/result/CpccResultRegist.jsp:L48, cpcc/result/CpccResultRegist.jsp:L256 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setPlanInfo() | 화면 내 처리 | cpcc/result/CpccResultRegist.jsp:L49, cpcc/result/CpccResultRegist.jsp:L262 |
| 3 | 추가 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccResultRegist.jsp:L83 |
| 4 | 전체삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveAllRow() | 화면 내 처리 | cpcc/result/CpccResultRegist.jsp:L84 |
| 5 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccResultRegist.jsp:L122 |
| 6 | 전체삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goDelDeptAll() | 화면 내 처리 | cpcc/result/CpccResultRegist.jsp:L123 |
| 7 | 목록 | click | 목록 조회 | form submit(POST) | /cpcc/result/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcc/result/CpccResultRegist.jsp:L142 |
| 8 | 임시저장 | click | 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /find/dept/list.do, /cpcc/result/insert.do, /cpcc/result/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccResultRegist.jsp:L143, cpcc/result/CpccResultRegist.jsp:L334 |
| 9 | 결재요청 | click | 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /find/dept/list.do, /cpcc/result/insert.do, /cpcc/result/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccResultRegist.jsp:L145, cpcc/result/CpccResultRegist.jsp:L334 |
| 10 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcc/result/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/result/CpccResultRegist.jsp:L146 |
| 11 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpcc/result/CpccResultRegist.jsp:L202 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpccResultVO.resultId}"> | 데이터 존재 여부에 따른 표시 — empty cpccResultVO.resultId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${cpccResultVO.planAt == 'N'}"> | 조건부 표시 — cpccResultVO.planAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L45 |
| JSTL <c:if> | <c:if test="${!empty cpccResultVO.planId}"> | 데이터 존재 여부에 따른 표시 — !empty cpccResultVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L57 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L144 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="btnFlag" value="${true}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L11 |
| JSTL <c:set> | <c:set var="btnFlag" value="${false}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:set> | <c:set var="resultYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L56 |
| JSTL <c:set> | <c:set var="resultYmTemp" value="${ cpccResultVO.resultYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L57 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L102 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L320 |
| <spring:message> | 다국어 메시지 키 41건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L35 |
| <form:form> | <form:form commandName="cpccResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 5건 (resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L14 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L43 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L19 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L133 |
| <c:import> | <c:import url="/cpcc/result/admdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L163 |
| <c:import> | <c:import url="/cpcc/result/hrdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L171 |
| <c:import> | <c:import url="/cpcc/result/pntt/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L179 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpccResultVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpccResultVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L142 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L133 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L348 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L146 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L258 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L83 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L58 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L209 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L84 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L154 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L65 |

화면 스크립트 함수: `calDaycnt()` L232, `fn_changePlanAt()` L244, `fn_getPlanPopup()` L256, `fn_setPlanInfo()` L262, `fn_setUserInfo()` L287, `fn_setFindDeptArr()` L309, `fn_setDeptArray()` L317, `fn_save()` L334

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPlanPopupList (/cpcc/plan/popup/list.do) | 팝업 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindUserPopup (/find/user/list.do) | 팝업 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindDeptPopup (/find/dept/list.do) | 팝업 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpccResultList (/cpcc/result/list.do) | 이동 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpcc/result/insert.do) | 처리 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcc/result/update.do) | 처리 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpcc/result/delete.do) | 처리 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |
| CpccAdmDspsList (/cpcc/result/admdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpccHrDspsList (/cpcc/result/hrdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpccPnttList (/cpcc/result/pntt/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_02-001 | FN | '표 #1' 목록에 이름, 부서, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_02-002 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcc/plan/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_02-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_010102_02-004 | FN | [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010102_02-005 | FN | [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CPW_010102_02-006 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_010102_02-007 | FN | [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-FN-CPW_010102_02-008 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/result/list.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPW_010102_02-009 | FN | [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpcc/result/insert.do, /cpcc/result/update.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPW_010102_02-010 | FN | [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpcc/result/insert.do, /cpcc/result/update.do). | 유지 | 상 | ④-9 |
| REQ-FN-CPW_010102_02-011 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcc/result/delete.do). | 유지 | 상 | ④-10 |
| REQ-FN-CPW_010102_02-012 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-11 |
| REQ-UI-CPW_010102_02-013 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_02-014 | DT | 화면에서 사용하는 서버 요청 12건(/cpcc/result/regist.do, /cpcc/result/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_02-015 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 추가, 전체삭제, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_02-016 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPW_010102_02-017 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPW_010102_03] 준법점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_03 / 준법점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccResultView.jsp (171 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do, /cpcc/result/admdsps/list.do, /cpcc/result/hrdsps/list.do, /cpcc/result/pntt/list.do |
| 진입 경로 | CpccResultController.view → /cpcc/result/view.do |
| 호출 파라미터 | chckDeptIdArr, chckDeptBgndeArr |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpcc/result/CpccResultView.jsp:L13-L81 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpcc/result/CpccResultView.jsp:L7 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/result/CpccResultView.jsp:L102 |
| 포함 영역 | /cpcc/result/admdsps/list.do | 부분 화면 포함(list) | cpcc/result/CpccResultView.jsp:L134 |
| 포함 영역 | /cpcc/result/hrdsps/list.do | 부분 화면 포함(list) | cpcc/result/CpccResultView.jsp:L142 |
| 포함 영역 | /cpcc/result/pntt/list.do | 부분 화면 포함(list) | cpcc/result/CpccResultView.jsp:L150 |
| 버튼 영역 | 계획보기, 상세보기/접기, 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccResultView.jsp:L24-L118 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | userNm | 출력(그리드) | - | - | - | ${ulist[].userNm} | - | 목록 표 #1 L13 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${ulist[].deptNm} | - | 목록 표 #1 L13 |
| 3 | 비고 | chckUserRm | 출력(그리드) | - | - | - | ${ulist[].chckUserRm} | - | 목록 표 #1 L13 |
| 4 | chckDeptIdArr | chckDeptIdArr | hidden | - | - | - | ${cpccResultVO.chckDeptIdArr} | - | 화면 간 전달 값 · L90 |
| 5 | chckDeptBgndeArr | chckDeptBgndeArr | hidden | - | - | - | ${cpccResultVO.chckDeptBgndeArr} | - | 화면 간 전달 값 · L91 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 계획보기 | click | 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cpcc/plan/popup/view.do / fn_planViewPopup | 화면 내 처리 | cpcc/result/CpccResultView.jsp:L24, cpcc/result/CpccResultView.jsp:L165 |
| 2 | 상세보기/접기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpcc/result/CpccResultView.jsp:L113 |
| 3 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcc/result/search.do / goSrchList | 화면 내 처리 | cpcc/result/CpccResultView.jsp:L114 |
| 4 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/result/regist.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccResultView.jsp:L115 |
| 5 | 수정 | click | 수정 화면 | form submit(POST) | /cpcc/result/modify.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccResultView.jsp:L117 |
| 6 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcc/result/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/result/CpccResultView.jsp:L118 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccResultVO.planAt == 'Y'}"> | 조건부 표시 — cpccResultVO.planAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${fn:length(dlist) == 0}"> | 조건부 표시 — fn:length(dlist) == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L95 |
| JSTL <c:if> | <c:if test="${cpccResultVO.calBtn}"> | 조건부 표시 — cpccResultVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L116 |
| JSTL <c:choose>/<c:when> | <c:when test="${cpccResultVO.planAt == 'Y'}"> | 조건부 표시 — cpccResultVO.planAt == 'Y' | 삼항 연산자/switch 렌더링 | L24 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L73 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L88 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpccResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (chckDeptIdArr, chckDeptBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L90 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L7 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L102 |
| <c:import> | <c:import url="/cpcc/result/admdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L134 |
| <c:import> | <c:import url="/cpcc/result/hrdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L142 |
| <c:import> | <c:import url="/cpcc/result/pntt/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L150 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L115 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L118 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L168 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L125 |

화면 스크립트 함수: `fn_planViewPopup()` L165

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPlanPopupView (/cpcc/plan/popup/view.do) | 팝업 | chckDeptIdArr, chckDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpccResultList (/cpcc/result/search.do) | 이동 | chckDeptIdArr, chckDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccResultRegist (/cpcc/result/regist.do) | 이동 | chckDeptIdArr, chckDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccResultRegist (/cpcc/result/modify.do) | 이동 | chckDeptIdArr, chckDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcc/result/delete.do) | 처리 | chckDeptIdArr, chckDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |
| CpccAdmDspsList (/cpcc/result/admdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpccHrDspsList (/cpcc/result/hrdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpccPnttList (/cpcc/result/pntt/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_03-001 | FN | '표 #1' 목록에 이름, 부서, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_03-002 | FN | [계획보기] 기능을 제공해야 한다 — 팝업 상세 조회 (/cpcc/plan/popup/view.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_03-003 | FN | [상세보기/접기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_010102_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/result/search.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010102_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/regist.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_010102_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/modify.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPW_010102_03-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcc/result/delete.do). | 유지 | 상 | ④-6 |
| REQ-UI-CPW_010102_03-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_03-009 | DT | 화면에서 사용하는 서버 요청 11건(/cpcc/result/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpcc/result/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [계획보기, 상세보기/접기, 목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_03-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPW_010102_03-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPW_010102_04] 준법점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_04 / 준법점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccPnttList.jsp (73 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpccPnttController.list → /cpcc/result/pntt/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | 행 클릭: fn_PnttView('${r.resultId}','${r.pnttSn}'); | cpcc/result/CpccPnttList.jsp:L11-L36 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccPnttList.jsp:L7 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L11 |
| 2 | 업무구분 | jobSeCdNm | 출력(그리드) | - | - | - | ${plist[].jobSeCdNm} | - | 목록 표 #1 L11 |
| 3 | 제목 | pnttSj | 출력(그리드) | - | - | - | ${plist[].pnttSj} | - | 목록 표 #1 L11 |
| 4 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${plist[].updUserNm} | - | 목록 표 #1 L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpcc/result/pntt/regist.do / fn_PnttRegist | 화면 내 처리 | cpcc/result/CpccPnttList.jsp:L7, cpcc/result/CpccPnttList.jsp:L40 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpcc/result/pntt/view.do / fn_PnttView | 화면 내 처리 | cpcc/result/CpccPnttList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccPnttVO.pbtnFlag}"> | 조건부 표시 — cpccPnttVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
| JSTL <c:forEach> | <c:forEach items="${plist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L27 |
| <spring:message> | 다국어 메시지 키 5건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L53 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L43 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L63 |

화면 스크립트 함수: `fn_PnttRegist()` L40, `fn_PnttView()` L46, `fn_PnttSearch()` L52

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPnttRegist (/cpcc/result/pntt/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccPnttView (/cpcc/result/pntt/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpcc/result/pntt/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_04-001 | FN | '표 #1' 목록에 번호, 업무구분, 제목, 등록자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_04-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/pntt/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_04-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010102_04-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_04-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpcc/result/pntt/list.do, /cpcc/result/pntt/regist.do, /cpcc/result/pntt/view.do, /cpcc/result/pntt/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_04-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPW_010102_05] 준법점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_05 / 준법점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccPnttRegist.jsp (60 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpccPnttController.regist → /cpcc/result/pntt/regist.do; CpccPnttController.modify → /cpcc/result/pntt/modify.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 업무구분, 제목, 내용, 파일첨부 | 항목 4개 · 필수 2개 | cpcc/result/CpccPnttRegist.jsp:L13-L38 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcc/result/CpccPnttRegist.jsp:L33 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccPnttRegist.jsp:L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 업무구분 | jobSeCdId | 선택(콤보) | Y | - | - | ${cpccPnttVO.jobSeCdId} | 공통코드 CPW_016(준법점검 지적사항 업무구분) | 입력 · 표 #1 L13 |
| 2 | 제목 | pnttSj | 텍스트 | Y | - | 최대 500 byte | ${cpccPnttVO.pnttSj} | - | 입력 · 표 #1 L13 |
| 3 | 내용 | pnttCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpccPnttVO.pnttCn} | - | 입력 · 표 #1 L13 |
| 4 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 5 | resultId | resultId | hidden | - | - | - | ${cpccPnttVO.resultId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcc/result/pntt/insert.do, /cpcc/result/pntt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/result/CpccPnttRegist.jsp:L41, cpcc/result/CpccPnttRegist.jsp:L51 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpccPnttVO.pnttSn}"> | 데이터 존재 여부에 따른 표시 — empty cpccPnttVO.pnttSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 6건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cpccPnttVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobSeCdId" queryKey="selectCodeList" paramVal="CPW_016"> | 공통코드 CPW_016(준법점검 지적사항 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_016" /> + /api/codes/CPW_016 | L20 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L33 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpccPnttVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpccPnttVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L56 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L33 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L52 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L55 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L47 |

화면 스크립트 함수: `fn_save()` L51

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cpcc/result/pntt/insert.do) | 처리 | resultId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcc/result/pntt/update.do) | 처리 | resultId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_05-001 | FN | 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 업무구분, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_05-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/result/pntt/insert.do, /cpcc/result/pntt/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_010102_05-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_05-004 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/pntt/regist.do, /cpcc/result/pntt/modify.do, /file/fileUpload.do, /cpcc/result/pntt/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_05-005 | BR | 필수 항목(업무구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010102_05-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_05-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.6 [CPW_010102_06] 준법점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_06 / 준법점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccPnttView.jsp (73 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpccPnttController.view → /cpcc/result/pntt/view.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 업무구분, 제목, 내용, 파일첨부 | 항목 4개 | cpcc/result/CpccPnttView.jsp:L9-L35 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/result/CpccPnttView.jsp:L29 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccPnttView.jsp:L40-L43 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 업무구분 | jobSeCdNm | 표시(조회) | - | - | - | ${cpccPnttVO.jobSeCdNm} | - | 출력 · 표 #1 L9 |
| 2 | 제목 | pnttSj | 표시(조회) | - | - | 최대 500 byte | ${cpccPnttVO.pnttSj} | - | 출력 · 표 #1 L9 |
| 3 | 내용 | pnttCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccPnttVO.pnttCn} | - | 출력 · 표 #1 L9 |
| 4 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 5 | resultId | resultId | hidden | - | - | - | ${cpccPnttVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/result/pntt/regist.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccPnttView.jsp:L40 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcc/result/pntt/modify.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccPnttView.jsp:L41 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpcc/result/pntt/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpcc/result/CpccPnttView.jsp:L43, cpcc/result/CpccPnttView.jsp:L59 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${!empty cpccPnttVO.pnttSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpccPnttVO.pnttSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpccPnttVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L29 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L40 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L61 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L60 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L70 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L50 |

화면 스크립트 함수: `fn_delete()` L59, `openerReload()` L68

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPnttRegist (/cpcc/result/pntt/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccPnttRegist (/cpcc/result/pntt/modify.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpcc/result/pntt/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_06-001 | FN | 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_06-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/pntt/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_06-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/pntt/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_06-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpcc/result/pntt/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_06-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010102_06-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_06-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/pntt/view.do, /file/fileList.do, /cpcc/result/pntt/regist.do, /cpcc/result/pntt/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_06-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_06-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.7 [CPW_010102_07] 준법점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_07 / 준법점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccHrDspsList.jsp (82 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpccHrDspsController.list → /cpcc/result/hrdsps/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_HrDspsView('${r.resultId}','${r.hrDspsSn}'); | cpcc/result/CpccHrDspsList.jsp:L11-L42 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccHrDspsList.jsp:L7 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L11 |
| 2 | 징계일자 | dscplDe | 출력(그리드) | - | - | - | ${plist[].dscplDe} | - | 목록 표 #1 L11 |
| 3 | 사고자 | hrUserNm | 출력(그리드) | - | - | - | ${plist[].hrUserNm} | - | 목록 표 #1 L11 |
| 4 | 담당부서 | hrDeptNm | 출력(그리드) | - | - | - | ${plist[].hrDeptNm} | - | 목록 표 #1 L11 |
| 5 | 징계구분 | dscplCdNm | 출력(그리드) | - | - | - | ${plist[].dscplCdNm} | - | 목록 표 #1 L11 |
| 6 | 제목 | hrDspsSj | 출력(그리드) | - | - | - | ${plist[].hrDspsSj} | - | 목록 표 #1 L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpcc/result/hrdsps/regist.do / fn_HrDspsRegist | 화면 내 처리 | cpcc/result/CpccHrDspsList.jsp:L7, cpcc/result/CpccHrDspsList.jsp:L46 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpcc/result/hrdsps/view.do / fn_HrDspsView | 화면 내 처리 | cpcc/result/CpccHrDspsList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccHrDspsVO.pbtnFlag}"> | 조건부 표시 — cpccHrDspsVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
| JSTL <c:if> | <c:if test="${r.dscplSubCdId != 'CPW_019_000'}"> | 업무 상태(코드)에 따른 표시 분기 — r.dscplSubCdId != 'CPW_019_000'(해당없음) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:forEach> | <c:forEach items="${plist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L31 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L59 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L49 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L73 |

화면 스크립트 함수: `fn_HrDspsRegist()` L46, `fn_HrDspsView()` L52, `fn_HrDspsSearch()` L58

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccHrDspsRegist (/cpcc/result/hrdsps/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccHrDspsView (/cpcc/result/hrdsps/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpcc/result/hrdsps/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_07-001 | FN | '표 #1' 목록에 번호, 징계일자, 사고자, 담당부서, 징계구분, 제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_07-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/hrdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_07-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010102_07-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_07-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpcc/result/hrdsps/list.do, /cpcc/result/hrdsps/regist.do, /cpcc/result/hrdsps/view.do, /cpcc/result/hrdsps/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_07-006 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_010102_07-007 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.8 [CPW_010102_08] 준법점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_08 / 준법점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccHrDspsRegist.jsp (145 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpccHrDspsController.regist → /cpcc/result/hrdsps/regist.do; CpccHrDspsController.modify → /cpcc/result/hrdsps/modify.do |
| 호출 파라미터 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 | 항목 13개 · 필수 5개 | cpcc/result/CpccHrDspsRegist.jsp:L13-L94 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcc/result/CpccHrDspsRegist.jsp:L89 |
| 버튼 영역 | 검색, 취소, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccHrDspsRegist.jsp:L25-L97 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사고자 | hrUserNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrUserNm} | - | 출력 · 표 #1 L13 |
| 2 | 사고자 | hrUserCd | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrUserCd} | - | 출력 · 표 #1 L13 |
| 3 | 담당부서 | hrDeptNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrDeptNm} | - | 출력 · 표 #1 L13 |
| 4 | 담당부서 | hrDeptCd | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrDeptCd} | - | 출력 · 표 #1 L13 |
| 5 | 징계일자 | dscplDe | 날짜 | Y | - | date | ${cpccHrDspsVO.dscplDe} | - | 입력 · 표 #1 L13 |
| 6 | 확정일자 | dcsnDe | 날짜 | N | - | date | ${cpccHrDspsVO.dcsnDe} | - | 입력 · 표 #1 L13 |
| 7 | 징계금액 | dscplAmount | 텍스트 | N | - | 최대 15 byte | ${cpccHrDspsVO.dscplAmount} | - | 입력 · 표 #1 L13 |
| 8 | 확정금액 | dcsnAmount | 텍스트 | N | - | 최대 15 byte | ${cpccHrDspsVO.dcsnAmount} | - | 입력 · 표 #1 L13 |
| 9 | 징계구분 | dscplCdId | 선택(콤보) | Y | - | - | ${cpccHrDspsVO.dscplCdId} | 공통코드 CPW_018(준법점검 인사처분 징계구분) | 입력 · 표 #1 L13 |
| 10 | 징계구분 | dscplSubCdId | 선택(콤보) | Y | - | - | ${cpccHrDspsVO.dscplSubCdId} | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) | 입력 · 표 #1 L13 |
| 11 | 확정구분 | dcsnCdId | 선택(콤보) | N | - | - | ${cpccHrDspsVO.dcsnCdId} | 공통코드 CPW_018(준법점검 인사처분 징계구분) | 입력 · 표 #1 L13 |
| 12 | 확정구분 | dcsnSubCdId | 선택(콤보) | N | - | - | ${cpccHrDspsVO.dcsnSubCdId} | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) | 입력 · 표 #1 L13 |
| 13 | 징계내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L13 |
| 14 | 확정내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L13 |
| 15 | 제목 | hrDspsSj | 텍스트 | Y | - | 최대 500 byte | ${cpccHrDspsVO.hrDspsSj} | - | 입력 · 표 #1 L13 |
| 16 | 내용 | hrDspsCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpccHrDspsVO.hrDspsCn} | - | 입력 · 표 #1 L13 |
| 17 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 18 | resultId | resultId | hidden | - | - | - | ${cpccHrDspsVO.resultId} | - | 화면 간 전달 값 · L10 |
| 19 | hrUserId | hrUserId | hidden | - | - | - | ${cpccHrDspsVO.hrUserId} | - | 화면 간 전달 값 · L23 |
| 20 | hrUserBgnde | hrUserBgnde | hidden | - | - | - | ${cpccHrDspsVO.hrUserBgnde} | - | 화면 간 전달 값 · L24 |
| 21 | hrDeptId | hrDeptId | hidden | - | - | - | ${cpccHrDspsVO.hrDeptId} | - | 화면 간 전달 값 · L31 |
| 22 | hrDeptBgnde | hrDeptBgnde | hidden | - | - | - | ${cpccHrDspsVO.hrDeptBgnde} | - | 화면 간 전달 값 · L32 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccHrDspsRegist.jsp:L25 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setFindUser() | 화면 내 처리 | cpcc/result/CpccHrDspsRegist.jsp:L26, cpcc/result/CpccHrDspsRegist.jsp:L105 |
| 3 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccHrDspsRegist.jsp:L33 |
| 4 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setFindDept() | 화면 내 처리 | cpcc/result/CpccHrDspsRegist.jsp:L34, cpcc/result/CpccHrDspsRegist.jsp:L124 |
| 5 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcc/result/hrdsps/insert.do, /cpcc/result/hrdsps/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/result/CpccHrDspsRegist.jsp:L97, cpcc/result/CpccHrDspsRegist.jsp:L136 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpccHrDspsVO.hrDspsSn}"> | 데이터 존재 여부에 따른 표시 — empty cpccHrDspsVO.hrDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpccHrDspsVO.hrDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpccHrDspsVO.hrDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpccHrDspsVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dscplCdId" queryKey="selectCodeList" paramVal="CPW_018"> | 공통코드 CPW_018(준법점검 인사처분 징계구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_018" /> + /api/codes/CPW_018 | L61 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dscplSubCdId" queryKey="selectCodeList" paramVal="CPW_019"> | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_019" /> + /api/codes/CPW_019 | L62 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dcsnCdId" queryKey="selectCodeList" paramVal="CPW_018"> | 공통코드 CPW_018(준법점검 인사처분 징계구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_018" /> + /api/codes/CPW_018 | L66 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dcsnSubCdId" queryKey="selectCodeList" paramVal="CPW_019"> | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_019" /> + /api/codes/CPW_019 | L67 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L89 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpccHrDspsVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpccHrDspsVO) | Zod 스키마 + 서버 @Valid | L3 |
| <fmt:formatNumber> | <fmt:formatNumber var="dscplAmountTemp" value="${cpccHrDspsVO.dscplAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L49 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L141 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L89 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L137 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L140 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L25 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L41 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L50 |

화면 스크립트 함수: `fn_setFindUser()` L105, `fn_setFindDept()` L124, `fn_save()` L136

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindUserPopup (/find/user/list.do) | 팝업 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindDeptPopup (/find/dept/list.do) | 팝업 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 등록 처리 (/cpcc/result/hrdsps/insert.do) | 처리 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcc/result/hrdsps/update.do) | 처리 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_08-001 | FN | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 사고자, 담당부서, 징계일자, 징계구분, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_08-002 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_08-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_010102_08-004 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010102_08-005 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CPW_010102_08-006 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/result/hrdsps/insert.do, /cpcc/result/hrdsps/update.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_010102_08-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_08-008 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/hrdsps/regist.do, /cpcc/result/hrdsps/modify.do, /file/fileUpload.do, /cpcc/result/hrdsps/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_08-009 | BR | 필수 항목(징계일자, 징계구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010102_08-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_08-011 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.9 [CPW_010102_09] 준법점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_09 / 준법점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccHrDspsView.jsp (103 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpccHrDspsController.view → /cpcc/result/hrdsps/view.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 | 항목 13개 | cpcc/result/CpccHrDspsView.jsp:L9-L65 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/result/CpccHrDspsView.jsp:L59 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccHrDspsView.jsp:L70-L73 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사고자 | hrUserNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrUserNm} | - | 출력 · 표 #1 L9 |
| 2 | 사고자 | hrUserCd | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrUserCd} | - | 출력 · 표 #1 L9 |
| 3 | 담당부서 | hrDeptNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrDeptNm} | - | 출력 · 표 #1 L9 |
| 4 | 담당부서 | hrDeptCd | 표시(조회) | - | - | - | ${cpccHrDspsVO.hrDeptCd} | - | 출력 · 표 #1 L9 |
| 5 | 징계일자 | dscplDe | 표시(조회) | - | - | date | ${cpccHrDspsVO.dscplDe} | - | 출력 · 표 #1 L9 |
| 6 | 확정일자 | dcsnDe | 표시(조회) | - | - | date | ${cpccHrDspsVO.dcsnDe} | - | 출력 · 표 #1 L9 |
| 7 | 징계금액 | dscplAmount | 표시(조회) | - | - | 최대 15 byte | ${cpccHrDspsVO.dscplAmount} | - | 출력 · 표 #1 L9 |
| 8 | 확정금액 | dcsnAmount | 표시(조회) | - | - | 최대 15 byte | ${cpccHrDspsVO.dcsnAmount} | - | 출력 · 표 #1 L9 |
| 9 | 징계구분 | dscplCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dscplCdNm} | - | 출력 · 표 #1 L9 |
| 10 | 징계구분 | dscplSubCdId | 표시(조회) | - | - | - | ${cpccHrDspsVO.dscplSubCdId} | - | 출력 · 표 #1 L9 |
| 11 | 징계구분 | dscplSubCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dscplSubCdNm} | - | 출력 · 표 #1 L9 |
| 12 | 확정구분 | dcsnCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dcsnCdNm} | - | 출력 · 표 #1 L9 |
| 13 | 확정구분 | dcsnCdId | 표시(조회) | - | - | - | ${cpccHrDspsVO.dcsnCdId} | - | 출력 · 표 #1 L9 |
| 14 | 확정구분 | dcsnSubCdNm | 표시(조회) | - | - | - | ${cpccHrDspsVO.dcsnSubCdNm} | - | 출력 · 표 #1 L9 |
| 15 | 징계내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L9 |
| 16 | 확정내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L9 |
| 17 | 제목 | hrDspsSj | 표시(조회) | - | - | 최대 500 byte | ${cpccHrDspsVO.hrDspsSj} | - | 출력 · 표 #1 L9 |
| 18 | 내용 | hrDspsCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccHrDspsVO.hrDspsCn} | - | 출력 · 표 #1 L9 |
| 19 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 20 | resultId | resultId | hidden | - | - | - | ${cpccHrDspsVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/result/hrdsps/regist.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccHrDspsView.jsp:L70 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcc/result/hrdsps/modify.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccHrDspsView.jsp:L71 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpcc/result/hrdsps/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpcc/result/CpccHrDspsView.jsp:L73, cpcc/result/CpccHrDspsView.jsp:L89 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccHrDspsVO.dscplSubCdId != 'CPW_019_000'}"> | 업무 상태(코드)에 따른 표시 분기 — cpccHrDspsVO.dscplSubCdId != 'CPW_019_000'(해당없음) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${cpccHrDspsVO.dcsnCdId != '' && cpccHrDspsVO.dcsnSubCdId != 'CPW_019_000'}"> | 업무 상태(코드)에 따른 표시 분기 — cpccHrDspsVO.dcsnCdId != '' && cpccHrDspsVO.dcsnSubCdId != 'CPW_019_000'(해당없음) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L68 |
| JSTL <c:if> | <c:if test="${!empty cpccHrDspsVO.hrDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpccHrDspsVO.hrDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L72 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cpccHrDspsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L59 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpccHrDspsVO.dscplAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L30 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L70 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L91 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L90 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L100 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L80 |

화면 스크립트 함수: `fn_delete()` L89, `openerReload()` L98

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccHrDspsRegist (/cpcc/result/hrdsps/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccHrDspsRegist (/cpcc/result/hrdsps/modify.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpcc/result/hrdsps/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_09-001 | FN | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_09-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/hrdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_09-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/hrdsps/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_09-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpcc/result/hrdsps/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_09-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010102_09-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_09-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/hrdsps/view.do, /file/fileList.do, /cpcc/result/hrdsps/regist.do, /cpcc/result/hrdsps/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_09-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_010102_09-009 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_09-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.10 [CPW_010102_10] 준법점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_10 / 준법점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccAdmDspsList.jsp (81 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpccAdmDspsController.list → /cpcc/result/admdsps/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_AdmDspsView('${r.resultId}','${r.admDspsSn}'); | cpcc/result/CpccAdmDspsList.jsp:L11-L42 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccAdmDspsList.jsp:L7 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 번호 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L11 |
| 2 | 처분부서 | admDeptNm | 출력(그리드) | - | - | - | ${plist[].admDeptNm} | - | 목록 표 #1 L11 |
| 3 | 지적사항 | admTyCdNm | 출력(그리드) | - | - | - | ${plist[].admTyCdNm} | - | 목록 표 #1 L11 |
| 4 | 재정처분 | admFnancCdNm | 출력(그리드) | - | - | - | ${plist[].admFnancCdNm} | - | 목록 표 #1 L11 |
| 5 | 처리기한 | admDe | 출력(그리드) | - | - | - | ${plist[].admDe} | - | 목록 표 #1 L11 |
| 6 | 제목 | admDspsSj | 출력(그리드) | - | - | - | ${plist[].admDspsSj} | - | 목록 표 #1 L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpcc/result/admdsps/regist.do / fn_AdmDspsRegist | 화면 내 처리 | cpcc/result/CpccAdmDspsList.jsp:L7, cpcc/result/CpccAdmDspsList.jsp:L46 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpcc/result/admdsps/view.do / fn_AdmDspsView | 화면 내 처리 | cpcc/result/CpccAdmDspsList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccAdmDspsVO.pbtnFlag}"> | 조건부 표시 — cpccAdmDspsVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
| JSTL <c:forEach> | <c:forEach items="${plist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L31 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L7 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L59 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L49 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L71 |

화면 스크립트 함수: `fn_AdmDspsRegist()` L46, `fn_AdmDspsView()` L52, `fn_AdmDspsSearch()` L58

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccAdmDspsRegist (/cpcc/result/admdsps/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccAdmDspsView (/cpcc/result/admdsps/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpcc/result/admdsps/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_10-001 | FN | '표 #1' 목록에 번호, 처분부서, 지적사항, 재정처분, 처리기한, 제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_10-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/admdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_10-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010102_10-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_10-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpcc/result/admdsps/list.do, /cpcc/result/admdsps/regist.do, /cpcc/result/admdsps/view.do, /cpcc/result/admdsps/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_10-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.11 [CPW_010102_11] 준법점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_11 / 준법점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccAdmDspsRegist.jsp (95 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpccAdmDspsController.regist → /cpcc/result/admdsps/regist.do; CpccAdmDspsController.modify → /cpcc/result/admdsps/modify.do |
| 호출 파라미터 | resultId, admDeptId, admDeptBgnde |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 | 항목 8개 · 필수 5개 | cpcc/result/CpccAdmDspsRegist.jsp:L13-L63 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcc/result/CpccAdmDspsRegist.jsp:L58 |
| 버튼 영역 | 검색, 취소, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccAdmDspsRegist.jsp:L25-L66 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 처분부서 | admDeptNm | 표시(조회) | - | - | - | ${cpccAdmDspsVO.admDeptNm} | - | 출력 · 표 #1 L13 |
| 2 | 처분부서 | admDeptCd | 표시(조회) | - | - | - | ${cpccAdmDspsVO.admDeptCd} | - | 출력 · 표 #1 L13 |
| 3 | 지적사항 | admTyCdId | 선택(콤보) | Y | - | - | ${cpccAdmDspsVO.admTyCdId} | 공통코드 CPW_020(준법점검 행정처분 행정처분) | 입력 · 표 #1 L13 |
| 4 | 재정처분 | admFnancCdId | 선택(콤보) | Y | - | - | ${cpccAdmDspsVO.admFnancCdId} | 공통코드 CPW_021(준법점검 행정처분 재정처분) | 입력 · 표 #1 L13 |
| 5 | 처리기한 | admDe | 날짜 | Y | - | date | ${cpccAdmDspsVO.admDe} | - | 입력 · 표 #1 L13 |
| 6 | 처분금액 | admAmount | 텍스트 | N | - | 최대 15 byte | ${cpccAdmDspsVO.admAmount} | - | 입력 · 표 #1 L13 |
| 7 | 제목 | admDspsSj | 텍스트 | Y | - | 최대 500 byte | ${cpccAdmDspsVO.admDspsSj} | - | 입력 · 표 #1 L13 |
| 8 | 내용 | admDspsCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpccAdmDspsVO.admDspsCn} | - | 입력 · 표 #1 L13 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 10 | resultId | resultId | hidden | - | - | - | ${cpccAdmDspsVO.resultId} | - | 화면 간 전달 값 · L10 |
| 11 | admDeptId | admDeptId | hidden | - | - | - | ${cpccAdmDspsVO.admDeptId} | - | 화면 간 전달 값 · L23 |
| 12 | admDeptBgnde | admDeptBgnde | hidden | - | - | - | ${cpccAdmDspsVO.admDeptBgnde} | - | 화면 간 전달 값 · L24 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpcc/result/CpccAdmDspsRegist.jsp:L25 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setFindDept() | 화면 내 처리 | cpcc/result/CpccAdmDspsRegist.jsp:L26, cpcc/result/CpccAdmDspsRegist.jsp:L74 |
| 3 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcc/result/admdsps/insert.do, /cpcc/result/admdsps/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/result/CpccAdmDspsRegist.jsp:L66, cpcc/result/CpccAdmDspsRegist.jsp:L86 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpccAdmDspsVO.admDspsSn}"> | 데이터 존재 여부에 따른 표시 — empty cpccAdmDspsVO.admDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpccAdmDspsVO.admDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpccAdmDspsVO.admDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpccAdmDspsVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (resultId, admDeptId, admDeptBgnde) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="admTyCdId" queryKey="selectCodeList" paramVal="CPW_020"> | 공통코드 CPW_020(준법점검 행정처분 행정처분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_020" /> + /api/codes/CPW_020 | L32 |
| 커스텀 태그 <ct:comm> | <ct:comm id="admFnancCdId" queryKey="selectCodeList" paramVal="CPW_021"> | 공통코드 CPW_021(준법점검 행정처분 재정처분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_021" /> + /api/codes/CPW_021 | L34 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L58 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpccAdmDspsVO" staticJavascript="false" xhtml="true" cdata | Commons Validator 클라이언트 검증 스크립트 생성(cpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | L3 |
| <fmt:formatNumber> | <fmt:formatNumber var="admAmountTemp" value="${cpccAdmDspsVO.admAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L43 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L91 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L58 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L87 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L90 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L25 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L39 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L44 |

화면 스크립트 함수: `fn_setFindDept()` L74, `fn_save()` L86

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | resultId, admDeptId, admDeptBgnde | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| 등록 처리 (/cpcc/result/admdsps/insert.do) | 처리 | resultId, admDeptId, admDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcc/result/admdsps/update.do) | 처리 | resultId, admDeptId, admDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_11-001 | FN | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 처분부서, 지적사항, 재정처분, 처리기한, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_11-002 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_11-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPW_010102_11-004 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/result/admdsps/insert.do, /cpcc/result/admdsps/update.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_11-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_11-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/admdsps/regist.do, /cpcc/result/admdsps/modify.do, /file/fileUpload.do, /cpcc/result/admdsps/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_11-007 | BR | 필수 항목(지적사항, 재정처분, 처리기한, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010102_11-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_11-009 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.12 [CPW_010102_12] 준법점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_12 / 준법점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcc/result/CpccAdmDspsView.jsp (87 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpccAdmDspsController.view → /cpcc/result/admdsps/view.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 | 항목 8개 | cpcc/result/CpccAdmDspsView.jsp:L9-L49 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/result/CpccAdmDspsView.jsp:L43 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/result/CpccAdmDspsView.jsp:L54-L57 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 처분부서 | admDeptNm | 표시(조회) | - | - | - | ${cpccAdmDspsVO.admDeptNm} | - | 출력 · 표 #1 L9 |
| 2 | 처분부서 | admDeptCd | 표시(조회) | - | - | - | ${cpccAdmDspsVO.admDeptCd} | - | 출력 · 표 #1 L9 |
| 3 | 지적사항 | admTyCdNm | 표시(조회) | - | - | - | ${cpccAdmDspsVO.admTyCdNm} | - | 출력 · 표 #1 L9 |
| 4 | 재정처분 | admFnancCdNm | 표시(조회) | - | - | - | ${cpccAdmDspsVO.admFnancCdNm} | - | 출력 · 표 #1 L9 |
| 5 | 처리기한 | admDe | 표시(조회) | - | - | date | ${cpccAdmDspsVO.admDe} | - | 출력 · 표 #1 L9 |
| 6 | 처분금액 | admAmount | 표시(조회) | - | - | 최대 15 byte | ${cpccAdmDspsVO.admAmount} | - | 출력 · 표 #1 L9 |
| 7 | 제목 | admDspsSj | 표시(조회) | - | - | 최대 500 byte | ${cpccAdmDspsVO.admDspsSj} | - | 출력 · 표 #1 L9 |
| 8 | 내용 | admDspsCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccAdmDspsVO.admDspsCn} | - | 출력 · 표 #1 L9 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 10 | resultId | resultId | hidden | - | - | - | ${cpccAdmDspsVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/result/admdsps/regist.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccAdmDspsView.jsp:L54 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpcc/result/admdsps/modify.do / goAction | 페이지 이동(새로고침) | cpcc/result/CpccAdmDspsView.jsp:L55 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpcc/result/admdsps/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpcc/result/CpccAdmDspsView.jsp:L57, cpcc/result/CpccAdmDspsView.jsp:L73 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:if> | <c:if test="${!empty cpccAdmDspsVO.admDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpccAdmDspsVO.admDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L56 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cpccAdmDspsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L43 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpccAdmDspsVO.admAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L30 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L54 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L75 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L74 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L84 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L64 |

화면 스크립트 함수: `fn_delete()` L73, `openerReload()` L82

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccAdmDspsRegist (/cpcc/result/admdsps/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccAdmDspsRegist (/cpcc/result/admdsps/modify.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpcc/result/admdsps/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_12-001 | FN | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_12-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/admdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_12-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/admdsps/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_12-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpcc/result/admdsps/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_12-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_010102_12-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_12-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/result/admdsps/view.do, /file/fileList.do, /cpcc/result/admdsps/regist.do, /cpcc/result/admdsps/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_12-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_12-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.13 [CPW_010102_13] 준법점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_13 / 준법점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpcc/plan/CpccPlanList.jsp (98 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpccPlanController.list → /cpcc/plan/list.do; CpccPlanController.list → /cpcc/plan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년도, 점검종류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpcc/plan/CpccPlanList.jsp:L8-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cpcc/plan/CpccPlanList.jsp:L49-L86 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcc/plan/CpccPlanList.jsp:L87 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/plan/CpccPlanList.jsp:L36-L44 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년도 | srchYy | 텍스트 | N | - | - | ${cpccPlanVO.srchYy} | - | 검색 조건 · L11 |
| 2 | 점검종류 | srchPlanKndCdId | 선택(콤보) | N | 전체 | - | ${cpccPlanVO.srchPlanKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L16 |
| 3 | 상태 | srchPlanSttusCdId | 선택(콤보) | N | 전체 | - | ${cpccPlanVO.srchPlanSttusCdId} | 공통코드 CPW_015(준법점검 계획 상태) | 검색 조건 · L21 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cpccPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpccPlanVO.srchWrd} | - | 검색 조건 · L32 |
| 6 | 계획년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L49 · 정렬키 PLAN_YM |
| 7 | 점검종류 | planKndCdNm | 출력(그리드) | - | - | - | ${list[].planKndCdNm} | - | 목록 표 #1 L49 · 정렬키 PLAN_KND_CD_NM |
| 8 | 점검기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L49 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 9 | 계획명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L49 · 정렬키 PLAN_SJ |
| 10 | 상태 | planSttusCdNm | 출력(그리드) | - | - | - | ${list[].planSttusCdNm} | - | 목록 표 #1 L49 · 정렬키 PLAN_STTUS_CD_ID |
| 11 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L49 · 정렬키 UPD_USER_NM |
| 12 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L49 · 정렬키 UPD_DT |
| 13 | planId | planId | hidden | - | - | - | ${cpccPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpcc/plan/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcc/plan/CpccPlanList.jsp:L36 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/plan/regist.do / goAction | 페이지 이동(새로고침) | cpcc/plan/CpccPlanList.jsp:L44 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpcc/plan/view.do / fn_view | 페이지 이동(새로고침) | cpcc/plan/CpccPlanList.jsp:L49 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L74 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpccPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (planId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchPlanKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L16 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchPlanSttusCdId" queryKey="selectCodeList" paramVal="CPW_015"> | 공통코드 CPW_015(준법점검 계획 상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_015" /> + /api/codes/CPW_015 | L21 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L87 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L36 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L87 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L64 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L11 |

화면 스크립트 함수: `fn_view()` L93

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPlanRegist (/cpcc/plan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccPlanView (/cpcc/plan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_13-001 | FN | 검색 조건(계획년도, 점검종류, 상태, 검색구분, 검색어)으로 준법점검 결과 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010102_13-002 | FN | '검색 결과 총 n 건' 목록에 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_13-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcc/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_13-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_13-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_13-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_010102_13-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpcc/plan/list.do, /cpcc/plan/search.do, /cpcc/plan/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_13-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.14 [CPW_010102_14] 준법점검 결과 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_14 / 준법점검 결과 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpcc/plan/CpccPlanPopupList.jsp (93 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpccPlanController.popupList → /cpcc/plan/popup/list.do; CpccPlanController.popupList → /cpcc/plan/popup/search.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년도, 점검종류, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cpcc/plan/CpccPlanPopupList.jsp:L7-L32 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cpcc/plan/CpccPlanPopupList.jsp:L33-L67 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpcc/plan/CpccPlanPopupList.jsp:L68 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/plan/CpccPlanPopupList.jsp:L26 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년도 | srchYy | 텍스트 | N | - | - | ${cpccPlanVO.srchYy} | - | 검색 조건 · L9 |
| 2 | 점검종류 | srchPlanKndCdId | 선택(콤보) | N | 전체 | - | ${cpccPlanVO.srchPlanKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L13 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cpccPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L18 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpccPlanVO.srchWrd} | - | 검색 조건 · L23 |
| 5 | 년.월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L33 · 정렬키 PLAN_YM |
| 6 | 점검종류 | planKndCdNm | 출력(그리드) | - | - | - | ${list[].planKndCdNm} | - | 목록 표 #1 L33 · 정렬키 PLAN_KND_CD_NM |
| 7 | 점검기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L33 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 8 | 계획명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L33 · 정렬키 PLAN_SJ |
| 9 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L33 · 정렬키 UPD_USER_NM |
| 10 | 결과보고여부 | reportAt | 출력(그리드) | - | - | - | ${list[].reportAt} | - | 목록 표 #1 L33 · 정렬키 REPORT_AT |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cpcc/plan/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cpcc/plan/CpccPlanPopupList.jsp:L26 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 비동기 상세 조회 | Ajax POST(동기, JSON) | /cpcc/plan/ajaxView.do / fn_view | 부모창 콜백 후 닫기 | cpcc/plan/CpccPlanPopupList.jsp:L33 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L56 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cpccPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchPlanKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L13 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L68 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L26 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L82 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L68 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L47 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L87 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L9 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L74 |

화면 스크립트 함수: `fn_view()` L79

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 상세 조회 (/cpcc/plan/ajaxView.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setPlanInfo | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_14-001 | FN | 검색 조건(계획년도, 점검종류, 검색구분, 검색어)으로 준법점검 결과 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_010102_14-002 | FN | '검색 결과 총 n 건' 목록에 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고여부 컬럼을 표시해야 한다 (정렬: 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_14-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcc/plan/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_14-004 | FN | 목록 행 선택 시 '비동기 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_010102_14-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPW_010102_14-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_010102_14-007 | DT | 화면에서 사용하는 서버 요청 4건(/cpcc/plan/popup/list.do, /cpcc/plan/popup/search.do, /goPagination.do, /cpcc/plan/ajaxView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_010102_14-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.15 [CPW_010102_15] 준법점검 결과 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_15 / 준법점검 결과 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpcc/plan/CpccPlanPopupView.jsp (52 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpccPlanController.popupView → /cpcc/plan/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 | 항목 7개 | cpcc/plan/CpccPlanPopupView.jsp:L8-L47 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/plan/CpccPlanPopupView.jsp:L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | planYm | 표시(조회) | - | - | - | ${cpccPlanVO.planYm} | - | 출력 · 표 #1 L8 |
| 2 | 점검종류 | planKndCdNm | 표시(조회) | - | - | - | ${cpccPlanVO.planKndCdNm} | - | 출력 · 표 #1 L8 |
| 3 | 점검기간 / 일수 | planBgnde | 표시(조회) | - | - | date | ${cpccPlanVO.planBgnde} | - | 출력 · 표 #1 L8 |
| 4 | 점검기간 / 일수 | planEndde | 표시(조회) | - | - | date | ${cpccPlanVO.planEndde} | - | 출력 · 표 #1 L8 |
| 5 | 점검기간 / 일수 | planDaycnt | 표시(조회) | - | - | - | ${cpccPlanVO.planDaycnt} | - | 출력 · 표 #1 L8 |
| 6 | 점검인원 | planNmpr | 표시(조회) | - | - | - | ${cpccPlanVO.planNmpr} | - | 출력 · 표 #1 L8 |
| 7 | 계획명 | planSj | 표시(조회) | - | - | 최대 500 byte | ${cpccPlanVO.planSj} | - | 출력 · 표 #1 L8 |
| 8 | 내용 | planCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccPlanVO.planCn} | - | 출력 · 표 #1 L8 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cpccPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L41 |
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
| REQ-FN-CPW_010102_15-001 | FN | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPW_010102_15-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPW_010102_15-003 | DT | 화면에서 사용하는 서버 요청 2건(/cpcc/plan/popup/view.do, /file/fileList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-FN-CPW_010102_15-004 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.16 [CPW_010102_16] 준법점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_16 / 준법점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpcc/plan/CpccPlanRegist.jsp (142 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpccPlanController.regist → /cpcc/plan/regist.do; CpccPlanController.modify → /cpcc/plan/modify.do |
| 호출 파라미터 | planSttusCdId |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 | 항목 7개 · 필수 4개 | cpcc/plan/CpccPlanRegist.jsp:L14-L65 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpcc/plan/CpccPlanRegist.jsp:L59 |
| 버튼 영역 | 목록, 임시저장, 확정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/plan/CpccPlanRegist.jsp:L71-L73 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | planYm | 텍스트 | Y | - | - | ${cpccPlanVO.planYm} | - | 입력 · 표 #1 L14 |
| 2 | 점검종류 | planKndCdId | 선택(콤보) | Y | - | - | ${cpccPlanVO.planKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 입력 · 표 #1 L14 |
| 3 | 점검기간 / 일수 | planBgnde | 날짜 | Y | - | date | ${cpccPlanVO.planBgnde} | - | 입력 · 표 #1 L14 |
| 4 | 점검기간 / 일수 | planEndde | 날짜 | Y | - | date | ${cpccPlanVO.planEndde} | - | 입력 · 표 #1 L14 |
| 5 | 점검기간 / 일수 | planDaycnt | 텍스트 | Y | - | - | ${cpccPlanVO.planDaycnt} | - | 입력 · 표 #1 L14 |
| 6 | 점검인원 | planNmpr | 텍스트 | N | - | - | ${cpccPlanVO.planNmpr} | - | 입력 · 표 #1 L14 |
| 7 | 계획명 | planSj | 텍스트 | Y | - | 최대 500 byte | ${cpccPlanVO.planSj} | - | 입력 · 표 #1 L14 |
| 8 | 내용 | planCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpccPlanVO.planCn} | - | 입력 · 표 #1 L14 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L14 |
| 10 | planSttusCdId | planSttusCdId | hidden | - | - | - | ${cpccPlanVO.planSttusCdId} | - | 화면 간 전달 값 · L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpcc/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cpcc/plan/CpccPlanRegist.jsp:L71 |
| 2 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcc/plan/insert.do, /cpcc/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/plan/CpccPlanRegist.jsp:L72, cpcc/plan/CpccPlanRegist.jsp:L114 |
| 3 | 확정 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpcc/plan/insert.do, /cpcc/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/plan/CpccPlanRegist.jsp:L73, cpcc/plan/CpccPlanRegist.jsp:L114 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpccPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty cpccPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L26 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L25 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${cpccPlanVO.planYm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L27 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="cpccPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 1건 (planSttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="planKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L32 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L59 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpccPlanVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpccPlanVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L71 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L59 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L118 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L130 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L29 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L80 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L40 |

화면 스크립트 함수: `calDaycnt()` L102, `fn_save()` L114

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPlanList (/cpcc/plan/list.do) | 이동 | planSttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpcc/plan/insert.do) | 처리 | planSttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpcc/plan/update.do) | 처리 | planSttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_16-001 | FN | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획년월, 점검종류, 점검기간 / 일수, 계획명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_16-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/plan/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_16-003 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/plan/insert.do, /cpcc/plan/update.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_16-004 | FN | [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/plan/insert.do, /cpcc/plan/update.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_010102_16-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_16-006 | DT | 화면에서 사용하는 서버 요청 6건(/cpcc/plan/regist.do, /cpcc/plan/modify.do, /file/fileUpload.do, /cpcc/plan/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_16-007 | BR | 필수 항목(계획년월, 점검종류, 점검기간 / 일수, 계획명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_010102_16-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_16-009 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.17 [CPW_010102_17] 준법점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_010102_17 / 준법점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpcc/plan/CpccPlanView.jsp (59 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpccPlanController.view → /cpcc/plan/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 준법점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 | 항목 7개 | cpcc/plan/CpccPlanView.jsp:L8-L46 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpcc/plan/CpccPlanView.jsp:L41 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpcc/plan/CpccPlanView.jsp:L50-L54 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | planYm | 표시(조회) | - | - | - | ${cpccPlanVO.planYm} | - | 출력 · 표 #1 L8 |
| 2 | 점검종류 | planKndCdNm | 표시(조회) | - | - | - | ${cpccPlanVO.planKndCdNm} | - | 출력 · 표 #1 L8 |
| 3 | 점검기간 / 일수 | planBgnde | 표시(조회) | - | - | date | ${cpccPlanVO.planBgnde} | - | 출력 · 표 #1 L8 |
| 4 | 점검기간 / 일수 | planEndde | 표시(조회) | - | - | date | ${cpccPlanVO.planEndde} | - | 출력 · 표 #1 L8 |
| 5 | 점검기간 / 일수 | planDaycnt | 표시(조회) | - | - | - | ${cpccPlanVO.planDaycnt} | - | 출력 · 표 #1 L8 |
| 6 | 점검인원 | planNmpr | 표시(조회) | - | - | - | ${cpccPlanVO.planNmpr} | - | 출력 · 표 #1 L8 |
| 7 | 계획명 | planSj | 표시(조회) | - | - | 최대 500 byte | ${cpccPlanVO.planSj} | - | 출력 · 표 #1 L8 |
| 8 | 내용 | planCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpccPlanVO.planCn} | - | 출력 · 표 #1 L8 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpcc/plan/search.do / goSrchList | 화면 내 처리 | cpcc/plan/CpccPlanView.jsp:L50 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpcc/plan/regist.do / goAction | 페이지 이동(새로고침) | cpcc/plan/CpccPlanView.jsp:L51 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpcc/plan/modify.do / goAction | 페이지 이동(새로고침) | cpcc/plan/CpccPlanView.jsp:L53 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpcc/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpcc/plan/CpccPlanView.jsp:L54 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpccPlanVO.planSttusCdId != 'CPW_015_002' && cpccPlanVO.resultCnt == 0 && cpccPlanVO.updUserId == user.userId}"> | 업무 상태(코드)에 따른 표시 분기 — cpccPlanVO.planSttusCdId != 'CPW_015_002'(완료) && cpccPlanVO.resultCnt == 0 && cpccPlanVO.updUserId == user.userId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cpccPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L41 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L51 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L54 |

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpccPlanList (/cpcc/plan/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccPlanRegist (/cpcc/plan/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpccPlanRegist (/cpcc/plan/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpcc/plan/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_010102_17-001 | FN | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_010102_17-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_010102_17-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_010102_17-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/plan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_010102_17-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcc/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_010102_17-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_010102_17-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpcc/plan/view.do, /file/fileList.do, /cpcc/plan/search.do, /cpcc/plan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_010102_17-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPW_010102_17-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_010102_17-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_010102_01 | /cpcc/result/list.do | POST | 화면 진입(GET/POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpccResultList | CpccResultController.list | 목록 조회 |
| 2 | CPW_010102_01 | /cpcc/result/search.do | POST | 화면 진입(GET/POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpccResultList | CpccResultController.list | 목록 조회 |
| 3 | CPW_010102_01 | /cpcc/result/regist.do | POST | form submit(POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpccResultRegist | CpccResultController.regist (GenericController) | 등록 화면 |
| 4 | CPW_010102_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPW_010102_01 | /cpcc/result/view.do | POST | form submit(POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpccResultView | CpccResultController.view (GenericController) | 상세 조회 |
| 6 | CPW_010102_02 | /cpcc/result/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpccResultRegist | CpccResultController.regist (GenericController) | 등록 화면 |
| 7 | CPW_010102_02 | /cpcc/result/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpccResultRegist | CpccResultController.modify (GenericController) | 수정 화면 |
| 8 | CPW_010102_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPW_010102_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 10 | CPW_010102_02 | /cpcc/result/list.do | POST | form submit(POST) | - | ModelAndView → CpccResultList | CpccResultController.list | 목록 조회 |
| 11 | CPW_010102_02 | /cpcc/result/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpccResultController.delete (GenericController) | 삭제 처리 |
| 12 | CPW_010102_02 | /cpcc/result/admdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccAdmDspsController.list | 목록 조회 |
| 13 | CPW_010102_02 | /cpcc/result/hrdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccHrDspsController.list | 목록 조회 |
| 14 | CPW_010102_02 | /cpcc/result/pntt/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccPnttController.list | 목록 조회 |
| 15 | CPW_010102_02 | /cpcc/plan/popup/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccPlanPopupList | CpccPlanController.popupList | 팝업 목록 조회 |
| 16 | CPW_010102_02 | /cpcc/result/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpccResultController.insert (GenericController) | 등록 처리 |
| 17 | CPW_010102_02 | /cpcc/result/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpccResultController.update (GenericController) | 수정 처리 |
| 18 | CPW_010102_03 | /cpcc/result/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpccResultView | CpccResultController.view (GenericController) | 상세 조회 |
| 19 | CPW_010102_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 20 | CPW_010102_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 21 | CPW_010102_03 | /cpcc/result/search.do | POST | 스크립트 처리 | - | ModelAndView → CpccResultList | CpccResultController.list | 목록 조회 |
| 22 | CPW_010102_03 | /cpcc/result/regist.do | POST | form submit(POST) | - | ModelAndView → CpccResultRegist | CpccResultController.regist (GenericController) | 등록 화면 |
| 23 | CPW_010102_03 | /cpcc/result/modify.do | POST | form submit(POST) | - | ModelAndView → CpccResultRegist | CpccResultController.modify (GenericController) | 수정 화면 |
| 24 | CPW_010102_03 | /cpcc/result/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpccResultController.delete (GenericController) | 삭제 처리 |
| 25 | CPW_010102_03 | /cpcc/result/admdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccAdmDspsController.list | 목록 조회 |
| 26 | CPW_010102_03 | /cpcc/result/hrdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccHrDspsController.list | 목록 조회 |
| 27 | CPW_010102_03 | /cpcc/result/pntt/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpccPnttController.list | 목록 조회 |
| 28 | CPW_010102_03 | /cpcc/plan/popup/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccPlanPopupView | CpccPlanController.popupView | 팝업 상세 조회 |
| 29 | CPW_010102_04 | /cpcc/result/pntt/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpccPnttList | CpccPnttController.list | 목록 조회 |
| 30 | CPW_010102_04 | /cpcc/result/pntt/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccPnttRegist | CpccPnttController.regist | 등록 화면 |
| 31 | CPW_010102_04 | /cpcc/result/pntt/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccPnttView | CpccPnttController.view | 상세 조회 |
| 32 | CPW_010102_04 | /cpcc/result/pntt/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccPnttController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 33 | CPW_010102_05 | /cpcc/result/pntt/regist.do | POST | 화면 진입(GET/POST) | jobSeCdId, pnttSj, pnttCn, unityId | ModelAndView → CpccPnttRegist | CpccPnttController.regist | 등록 화면 |
| 34 | CPW_010102_05 | /cpcc/result/pntt/modify.do | POST | 화면 진입(GET/POST) | jobSeCdId, pnttSj, pnttCn, unityId | ModelAndView → CpccPnttRegist | CpccPnttController.modify | 수정 화면 |
| 35 | CPW_010102_05 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 36 | CPW_010102_05 | /cpcc/result/pntt/insert.do | POST | form submit(POST) | jobSeCdId, pnttSj, pnttCn, unityId | 리다이렉트(PRG) | CpccPnttController.insert (GenericController) | 등록 처리 |
| 37 | CPW_010102_05 | /cpcc/result/pntt/update.do | POST | form submit(POST) | jobSeCdId, pnttSj, pnttCn, unityId | 리다이렉트(PRG) | CpccPnttController.update (GenericController) | 수정 처리 |
| 38 | CPW_010102_06 | /cpcc/result/pntt/view.do | POST | 화면 진입(GET/POST) | jobSeCdNm, pnttSj, pnttCn, unityId | ModelAndView → CpccPnttView | CpccPnttController.view | 상세 조회 |
| 39 | CPW_010102_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 40 | CPW_010102_06 | /cpcc/result/pntt/regist.do | POST | form submit(POST) | jobSeCdNm, pnttSj, pnttCn, unityId | ModelAndView → CpccPnttRegist | CpccPnttController.regist | 등록 화면 |
| 41 | CPW_010102_06 | /cpcc/result/pntt/modify.do | POST | form submit(POST) | jobSeCdNm, pnttSj, pnttCn, unityId | ModelAndView → CpccPnttRegist | CpccPnttController.modify | 수정 화면 |
| 42 | CPW_010102_06 | /cpcc/result/pntt/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccPnttController.ajaxDelete (GenericController) | 비동기 삭제 |
| 43 | CPW_010102_07 | /cpcc/result/hrdsps/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpccHrDspsList | CpccHrDspsController.list | 목록 조회 |
| 44 | CPW_010102_07 | /cpcc/result/hrdsps/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccHrDspsRegist | CpccHrDspsController.regist | 등록 화면 |
| 45 | CPW_010102_07 | /cpcc/result/hrdsps/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccHrDspsView | CpccHrDspsController.view | 상세 조회 |
| 46 | CPW_010102_07 | /cpcc/result/hrdsps/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccHrDspsController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 47 | CPW_010102_08 | /cpcc/result/hrdsps/regist.do | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | ModelAndView → CpccHrDspsRegist | CpccHrDspsController.regist | 등록 화면 |
| 48 | CPW_010102_08 | /cpcc/result/hrdsps/modify.do | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | ModelAndView → CpccHrDspsRegist | CpccHrDspsController.modify | 수정 화면 |
| 49 | CPW_010102_08 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 50 | CPW_010102_08 | /cpcc/result/hrdsps/insert.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | 리다이렉트(PRG) | CpccHrDspsController.insert (GenericController) | 등록 처리 |
| 51 | CPW_010102_08 | /cpcc/result/hrdsps/update.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | 리다이렉트(PRG) | CpccHrDspsController.update (GenericController) | 수정 처리 |
| 52 | CPW_010102_09 | /cpcc/result/hrdsps/view.do | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpccHrDspsView | CpccHrDspsController.view | 상세 조회 |
| 53 | CPW_010102_09 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 54 | CPW_010102_09 | /cpcc/result/hrdsps/regist.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpccHrDspsRegist | CpccHrDspsController.regist | 등록 화면 |
| 55 | CPW_010102_09 | /cpcc/result/hrdsps/modify.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpccHrDspsRegist | CpccHrDspsController.modify | 수정 화면 |
| 56 | CPW_010102_09 | /cpcc/result/hrdsps/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccHrDspsController.ajaxDelete (GenericController) | 비동기 삭제 |
| 57 | CPW_010102_10 | /cpcc/result/admdsps/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpccAdmDspsList | CpccAdmDspsController.list | 목록 조회 |
| 58 | CPW_010102_10 | /cpcc/result/admdsps/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccAdmDspsRegist | CpccAdmDspsController.regist | 등록 화면 |
| 59 | CPW_010102_10 | /cpcc/result/admdsps/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpccAdmDspsView | CpccAdmDspsController.view | 상세 조회 |
| 60 | CPW_010102_10 | /cpcc/result/admdsps/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccAdmDspsController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 61 | CPW_010102_11 | /cpcc/result/admdsps/regist.do | POST | 화면 진입(GET/POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpccAdmDspsRegist | CpccAdmDspsController.regist | 등록 화면 |
| 62 | CPW_010102_11 | /cpcc/result/admdsps/modify.do | POST | 화면 진입(GET/POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpccAdmDspsRegist | CpccAdmDspsController.modify | 수정 화면 |
| 63 | CPW_010102_11 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 64 | CPW_010102_11 | /cpcc/result/admdsps/insert.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | 리다이렉트(PRG) | CpccAdmDspsController.insert (GenericController) | 등록 처리 |
| 65 | CPW_010102_11 | /cpcc/result/admdsps/update.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | 리다이렉트(PRG) | CpccAdmDspsController.update (GenericController) | 수정 처리 |
| 66 | CPW_010102_12 | /cpcc/result/admdsps/view.do | POST | 화면 진입(GET/POST) | admDeptNm, admDeptCd, admTyCdNm, admFnancCdNm, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpccAdmDspsView | CpccAdmDspsController.view | 상세 조회 |
| 67 | CPW_010102_12 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 68 | CPW_010102_12 | /cpcc/result/admdsps/regist.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdNm, admFnancCdNm, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpccAdmDspsRegist | CpccAdmDspsController.regist | 등록 화면 |
| 69 | CPW_010102_12 | /cpcc/result/admdsps/modify.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdNm, admFnancCdNm, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpccAdmDspsRegist | CpccAdmDspsController.modify | 수정 화면 |
| 70 | CPW_010102_12 | /cpcc/result/admdsps/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccAdmDspsController.ajaxDelete (GenericController) | 비동기 삭제 |
| 71 | CPW_010102_13 | /cpcc/plan/list.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpccPlanList | CpccPlanController.list | 목록 조회 |
| 72 | CPW_010102_13 | /cpcc/plan/search.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpccPlanList | CpccPlanController.list | 목록 조회 |
| 73 | CPW_010102_13 | /cpcc/plan/regist.do | POST | form submit(POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpccPlanRegist | CpccPlanController.regist (GenericController) | 등록 화면 |
| 74 | CPW_010102_13 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 75 | CPW_010102_13 | /cpcc/plan/view.do | POST | form submit(POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpccPlanView | CpccPlanController.view (GenericController) | 상세 조회 |
| 76 | CPW_010102_14 | /cpcc/plan/popup/list.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchTy, srchWrd | ModelAndView → CpccPlanPopupList | CpccPlanController.popupList | 팝업 목록 조회 |
| 77 | CPW_010102_14 | /cpcc/plan/popup/search.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchTy, srchWrd | ModelAndView → CpccPlanPopupList | CpccPlanController.popupList | 팝업 목록 조회 |
| 78 | CPW_010102_14 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 79 | CPW_010102_14 | /cpcc/plan/ajaxView.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpccPlanController.ajaxView (GenericController) | 비동기 상세 조회 |
| 80 | CPW_010102_15 | /cpcc/plan/popup/view.do | POST | 화면 진입(GET/POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanPopupView | CpccPlanController.popupView | 팝업 상세 조회 |
| 81 | CPW_010102_15 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 82 | CPW_010102_16 | /cpcc/plan/regist.do | POST | 화면 진입(GET/POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanRegist | CpccPlanController.regist (GenericController) | 등록 화면 |
| 83 | CPW_010102_16 | /cpcc/plan/modify.do | POST | 화면 진입(GET/POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanRegist | CpccPlanController.modify (GenericController) | 수정 화면 |
| 84 | CPW_010102_16 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 85 | CPW_010102_16 | /cpcc/plan/list.do | POST | form submit(POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanList | CpccPlanController.list | 목록 조회 |
| 86 | CPW_010102_16 | /cpcc/plan/insert.do | POST | form submit(POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | 리다이렉트(PRG) | CpccPlanController.insert (GenericController) | 등록 처리 |
| 87 | CPW_010102_16 | /cpcc/plan/update.do | POST | form submit(POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | 리다이렉트(PRG) | CpccPlanController.update (GenericController) | 수정 처리 |
| 88 | CPW_010102_17 | /cpcc/plan/view.do | POST | 화면 진입(GET/POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanView | CpccPlanController.view (GenericController) | 상세 조회 |
| 89 | CPW_010102_17 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 90 | CPW_010102_17 | /cpcc/plan/search.do | POST | 스크립트 처리 | - | ModelAndView → CpccPlanList | CpccPlanController.list | 목록 조회 |
| 91 | CPW_010102_17 | /cpcc/plan/regist.do | POST | form submit(POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanRegist | CpccPlanController.regist (GenericController) | 등록 화면 |
| 92 | CPW_010102_17 | /cpcc/plan/modify.do | POST | form submit(POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpccPlanRegist | CpccPlanController.modify (GenericController) | 수정 화면 |
| 93 | CPW_010102_17 | /cpcc/plan/delete.do | POST | confirm 후 form submit(POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | 리다이렉트(PRG) | CpccPlanController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_010102_01 | list | /api/cpcc/result | GET | ?srchYy&srchResultKndCdId&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [resultYm, resultKndCdNm, resultBgnde, resultSj, resultDspsCnt, resultHrCnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010102_01 | /cpcc/result/regist.do | /api/cpcc/result/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_01 | /cpcc/result/view.do | /api/cpcc/result/{resultId} | GET | path: resultId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_02 | cpccResultVO | /api/cpcc/result/new | GET | - | { cpccResultVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_02 | /cpcc/result/list.do | /api/cpcc/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_02 | /cpcc/result/delete.do | /api/cpcc/result/{resultSttusCdId} | DELETE | path: resultSttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_02 | /cpcc/plan/popup/list.do | /api/cpcc/plan/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_03 | cpccResultVO | /api/cpcc/result/{chckDeptIdArr} | GET | path: chckDeptIdArr | { cpccResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_03 | /cpcc/result/search.do | /api/cpcc/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_03 | /cpcc/result/regist.do | /api/cpcc/result/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_03 | /cpcc/plan/popup/view.do | /api/cpcc/plan/popup/{chckDeptIdArr} | GET | path: chckDeptIdArr | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_04 | plist | /api/cpcc/result/pntt | GET | - | { items: [jobSeCdNm, pnttSj, updUserNm], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_04 | /cpcc/result/pntt/regist.do | /api/cpcc/result/pntt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_04 | /cpcc/result/pntt/view.do | /api/cpcc/result/pntt/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_05 | cpccPnttVO | /api/cpcc/result/pntt/new | GET | - | { cpccPnttVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_05 | /cpcc/result/pntt/insert.do | /api/cpcc/result/pntt | POST | body: CpccPnttVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_05 | /cpcc/result/pntt/update.do | /api/cpcc/result/pntt/{resultId} | PUT | body: CpccPnttVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_06 | cpccPnttVO | /api/cpcc/result/pntt/{resultId} | GET | path: resultId | { cpccPnttVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_06 | /cpcc/result/pntt/regist.do | /api/cpcc/result/pntt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_07 | plist | /api/cpcc/result/hrdsps | GET | - | { items: [dscplDe, hrUserNm, hrDeptNm, dscplCdNm, hrDspsSj], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_07 | /cpcc/result/hrdsps/regist.do | /api/cpcc/result/hrdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_07 | /cpcc/result/hrdsps/view.do | /api/cpcc/result/hrdsps/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_08 | cpccHrDspsVO | /api/cpcc/result/hrdsps/new | GET | - | { cpccHrDspsVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_08 | /cpcc/result/hrdsps/insert.do | /api/cpcc/result/hrdsps | POST | body: CpccHrDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_08 | /cpcc/result/hrdsps/update.do | /api/cpcc/result/hrdsps/{resultId} | PUT | body: CpccHrDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_09 | cpccHrDspsVO | /api/cpcc/result/hrdsps/{resultId} | GET | path: resultId | { cpccHrDspsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_09 | /cpcc/result/hrdsps/regist.do | /api/cpcc/result/hrdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_10 | plist | /api/cpcc/result/admdsps | GET | - | { items: [admDeptNm, admTyCdNm, admFnancCdNm, admDe, admDspsSj], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_10 | /cpcc/result/admdsps/regist.do | /api/cpcc/result/admdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_10 | /cpcc/result/admdsps/view.do | /api/cpcc/result/admdsps/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_11 | cpccAdmDspsVO | /api/cpcc/result/admdsps/new | GET | - | { cpccAdmDspsVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_11 | /cpcc/result/admdsps/insert.do | /api/cpcc/result/admdsps | POST | body: CpccAdmDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_11 | /cpcc/result/admdsps/update.do | /api/cpcc/result/admdsps/{resultId} | PUT | body: CpccAdmDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_12 | cpccAdmDspsVO | /api/cpcc/result/admdsps/{resultId} | GET | path: resultId | { cpccAdmDspsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_12 | /cpcc/result/admdsps/regist.do | /api/cpcc/result/admdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_13 | list | /api/cpcc/plan | GET | ?srchYy&srchPlanKndCdId&srchPlanSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planKndCdNm, planBgnde, planSj, planSttusCdNm, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010102_13 | /cpcc/plan/regist.do | /api/cpcc/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_13 | /cpcc/plan/view.do | /api/cpcc/plan/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_14 | list | /api/cpcc/plan/popup | GET | ?srchYy&srchPlanKndCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planKndCdNm, planBgnde, planSj, updUserNm, reportAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_010102_14 | /cpcc/plan/ajaxView.do | /api/cpcc/plan/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_15 | cpccPlanVO | /api/cpcc/plan/popup/{id} | GET | path: id | { cpccPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_16 | cpccPlanVO | /api/cpcc/plan/new | GET | - | { cpccPlanVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_16 | /cpcc/plan/list.do | /api/cpcc/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_16 | /cpcc/plan/update.do | /api/cpcc/plan/{planSttusCdId} | PUT | body: CpccPlanVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_17 | cpccPlanVO | /api/cpcc/plan/{id} | GET | path: id | { cpccPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_17 | /cpcc/plan/search.do | /api/cpcc/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_010102_17 | /cpcc/plan/regist.do | /api/cpcc/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_014 | 준법점검 점검 종류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_014 | React Query, 세션 동안 유지 |
| COM_021 | 업무상태[5단계] | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/COM_021 | React Query, 세션 동안 유지 |
| CPW_016 | 준법점검 지적사항 업무구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_016 | React Query, 세션 동안 유지 |
| CPW_019 | 준법점검 인사처분 징계상세구분 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_019 (상태 판단은 API 응답 플래그 권장) | React Query |
| CPW_018 | 준법점검 인사처분 징계구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_018 | React Query, 세션 동안 유지 |
| CPW_019 | 준법점검 인사처분 징계상세구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_019 | React Query, 세션 동안 유지 |
| CPW_020 | 준법점검 행정처분 행정처분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_020 | React Query, 세션 동안 유지 |
| CPW_021 | 준법점검 행정처분 재정처분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_021 | React Query, 세션 동안 유지 |
| CPW_015 | 준법점검 계획 상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_015 | React Query, 세션 동안 유지 |
| CPW_015 | 준법점검 계획 상태 | JSP 조건식에 코드값 하드코딩 비교 | /api/codes/CPW_015 (상태 판단은 API 응답 플래그 권장) | React Query |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_010102_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010102_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010102_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010102_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010102_08 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010102_09 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010102_11 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010102_12 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010102_15 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_010102_16 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_010102_17 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 17본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

화면 수가 많아 화면별 열 대신 전체 CRUD와 사용 화면 번호(화면 ID 끝 2자리)로 표기한다.

| 테이블 | 설명 | CRUD(전체) | 사용 화면 |
|---|---|---|---|
| TB_COCM_GWDOC | 그룹웨어 문서 | R | 01, 02, 03, 13, 14, 15, 16, 17 |
| TB_COSY_CODE | 공통 코드 | R | 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16, 17 |
| TB_COSY_PSN_DEPT_HIST | 부서이력 | R | 01, 02, 03, 07, 08, 09, 10, 11, 12 |
| TB_COSY_PSN_USER | 사용자 | R | 01, 02, 03, 04, 05, 06, 10, 11, 12, 13, 14, 15, 16, 17 |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R | 01, 02, 03, 07, 08, 09 |
| TB_CPCC_PLAN | 준법점검 계획 | C, R, U, D | 01, 02, 03, 13, 14, 15, 16, 17 |
| TB_CPCC_PLAN_DOC_MAPNG | 준법점검 계획 관련문서 매핑 | C, R, D | 13, 14, 15, 16, 17 |
| TB_CPCC_RESULT | 준법점검 결과 | C, R, U, D | 01, 02, 03, 13, 14, 15, 16, 17 |
| TB_CPCC_RESULT_ADM_DSPS | 준법점검 결과 행정처분 | C, R, U, D | 01, 02, 03, 10, 11, 12 |
| TB_CPCC_RESULT_DEPT | 준법점검 결과 점검부서 | C, R, D | 01, 02, 03 |
| TB_CPCC_RESULT_DOC_MAPNG | 준법점검 결과 관련문서 매핑 | C, R, D | 01, 02, 03 |
| TB_CPCC_RESULT_HR_DSPS | 준법점검 결과 인사처분 | C, R, U, D | 01, 02, 03, 07, 08, 09 |
| TB_CPCC_RESULT_PNTT | 준법점검 결과 지적사항 | C, R, U, D | 01, 02, 03, 04, 05, 06 |
| TB_CPCC_RESULT_USER | 준법점검 결과 점검인 | C, R, D | 01, 02, 03 |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_010102_01 | CpccResultController | CpccResultServiceImpl | CpccResultMapper | cpcc/result/CpccResultMapper.xml |
| CPW_010102_01 | CpccResultController | CpccResultServiceImpl | CpccHrDspsMapper | cpcc/result/CpccHrDspsMapper.xml |
| CPW_010102_01 | CpccResultController | CpccResultServiceImpl | CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| CPW_010102_02 | CpccResultController | CpccResultServiceImpl | CpccResultMapper | cpcc/result/CpccResultMapper.xml |
| CPW_010102_02 | CpccResultController | CpccResultServiceImpl | CpccHrDspsMapper | cpcc/result/CpccHrDspsMapper.xml |
| CPW_010102_02 | CpccResultController | CpccResultServiceImpl | CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| CPW_010102_03 | CpccResultController | CpccResultServiceImpl | CpccResultMapper | cpcc/result/CpccResultMapper.xml |
| CPW_010102_03 | CpccResultController | CpccResultServiceImpl | CpccHrDspsMapper | cpcc/result/CpccHrDspsMapper.xml |
| CPW_010102_03 | CpccResultController | CpccResultServiceImpl | CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| CPW_010102_04 | CpccPnttController | CpccPnttServiceImpl | CpccPnttMapper | cpcc/result/CpccPnttMapper.xml |
| CPW_010102_05 | CpccPnttController | CpccPnttServiceImpl | CpccPnttMapper | cpcc/result/CpccPnttMapper.xml |
| CPW_010102_06 | CpccPnttController | CpccPnttServiceImpl | CpccPnttMapper | cpcc/result/CpccPnttMapper.xml |
| CPW_010102_07 | CpccHrDspsController | CpccHrDspsServiceImpl | CpccHrDspsMapper | cpcc/result/CpccHrDspsMapper.xml |
| CPW_010102_08 | CpccHrDspsController | CpccHrDspsServiceImpl | CpccHrDspsMapper | cpcc/result/CpccHrDspsMapper.xml |
| CPW_010102_09 | CpccHrDspsController | CpccHrDspsServiceImpl | CpccHrDspsMapper | cpcc/result/CpccHrDspsMapper.xml |
| CPW_010102_10 | CpccAdmDspsController | CpccAdmDspsServiceImpl | CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| CPW_010102_11 | CpccAdmDspsController | CpccAdmDspsServiceImpl | CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| CPW_010102_12 | CpccAdmDspsController | CpccAdmDspsServiceImpl | CpccAdmDspsMapper | cpcc/result/CpccAdmDspsMapper.xml |
| CPW_010102_13 | CpccPlanController | CpccPlanServiceImpl | CpccPlanMapper | cpcc/plan/CpccPlanMapper.xml |
| CPW_010102_14 | CpccPlanController | CpccPlanServiceImpl | CpccPlanMapper | cpcc/plan/CpccPlanMapper.xml |
| CPW_010102_15 | CpccPlanController | CpccPlanServiceImpl | CpccPlanMapper | cpcc/plan/CpccPlanMapper.xml |
| CPW_010102_16 | CpccPlanController | CpccPlanServiceImpl | CpccPlanMapper | cpcc/plan/CpccPlanMapper.xml |
| CPW_010102_17 | CpccPlanController | CpccPlanServiceImpl | CpccPlanMapper | cpcc/plan/CpccPlanMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpcc/result | GET | CpccResultController.list → CpccResultServiceImpl → CpccResultMapper | ?srchYy&srchResultKndCdId&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [resultYm, resultKndCdNm, resultBgnde, resultSj, resultDspsCnt, resultHrCnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/new | GET | CpccResultController.regist → CpccResultServiceImpl → CpccResultMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/{resultId} | GET | CpccResultController.view → CpccResultServiceImpl → CpccResultMapper | path: resultId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/{resultSttusCdId} | DELETE | CpccResultController.delete → CpccResultServiceImpl → CpccResultMapper | path: resultSttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/popup | GET | CpccPlanController.popupList → CpccPlanServiceImpl → CpccPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/{chckDeptIdArr} | GET | CpccResultController.view → CpccResultServiceImpl → CpccResultMapper | path: chckDeptIdArr | { cpccResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/popup/{chckDeptIdArr} | GET | CpccPlanController.popupView → CpccPlanServiceImpl → CpccPlanMapper | path: chckDeptIdArr | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/pntt | GET | CpccPnttController.list → CpccPnttServiceImpl → CpccPnttMapper | - | { items: [jobSeCdNm, pnttSj, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/pntt/new | GET | CpccPnttController.regist → CpccPnttServiceImpl → CpccPnttMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/pntt/{id} | GET | CpccPnttController.view → CpccPnttServiceImpl → CpccPnttMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/pntt | POST | CpccPnttController.insert → CpccPnttServiceImpl → CpccPnttMapper | body: CpccPnttVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/pntt/{resultId} | PUT | CpccPnttController.update → CpccPnttServiceImpl → CpccPnttMapper | body: CpccPnttVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/pntt/{resultId} | GET | CpccPnttController.view → CpccPnttServiceImpl → CpccPnttMapper | path: resultId | { cpccPnttVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/hrdsps | GET | CpccHrDspsController.list → CpccHrDspsServiceImpl → CpccHrDspsMapper | - | { items: [dscplDe, hrUserNm, hrDeptNm, dscplCdNm, hrDspsSj], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/hrdsps/new | GET | CpccHrDspsController.regist → CpccHrDspsServiceImpl → CpccHrDspsMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/hrdsps/{id} | GET | CpccHrDspsController.view → CpccHrDspsServiceImpl → CpccHrDspsMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/hrdsps | POST | CpccHrDspsController.insert → CpccHrDspsServiceImpl → CpccHrDspsMapper | body: CpccHrDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/hrdsps/{resultId} | PUT | CpccHrDspsController.update → CpccHrDspsServiceImpl → CpccHrDspsMapper | body: CpccHrDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/hrdsps/{resultId} | GET | CpccHrDspsController.view → CpccHrDspsServiceImpl → CpccHrDspsMapper | path: resultId | { cpccHrDspsVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/admdsps | GET | CpccAdmDspsController.list → CpccAdmDspsServiceImpl → CpccAdmDspsMapper | - | { items: [admDeptNm, admTyCdNm, admFnancCdNm, admDe, admDspsSj], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/admdsps/new | GET | CpccAdmDspsController.regist → CpccAdmDspsServiceImpl → CpccAdmDspsMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/admdsps/{id} | GET | CpccAdmDspsController.view → CpccAdmDspsServiceImpl → CpccAdmDspsMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/admdsps | POST | CpccAdmDspsController.insert → CpccAdmDspsServiceImpl → CpccAdmDspsMapper | body: CpccAdmDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/admdsps/{resultId} | PUT | CpccAdmDspsController.update → CpccAdmDspsServiceImpl → CpccAdmDspsMapper | body: CpccAdmDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/result/admdsps/{resultId} | GET | CpccAdmDspsController.view → CpccAdmDspsServiceImpl → CpccAdmDspsMapper | path: resultId | { cpccAdmDspsVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan | GET | CpccPlanController.list → CpccPlanServiceImpl → CpccPlanMapper | ?srchYy&srchPlanKndCdId&srchPlanSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planKndCdNm, planBgnde, planSj, planSttusCdNm, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/new | GET | CpccPlanController.regist → CpccPlanServiceImpl → CpccPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/{planId} | GET | CpccPlanController.view → CpccPlanServiceImpl → CpccPlanMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/{id} | GET | CpccPlanController.ajaxView → CpccPlanServiceImpl → CpccPlanMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/popup/{id} | GET | CpccPlanController.popupView → CpccPlanServiceImpl → CpccPlanMapper | path: id | { cpccPlanVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpcc/plan/{planSttusCdId} | PUT | CpccPlanController.update → CpccPlanServiceImpl → CpccPlanMapper | body: CpccPlanVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_010102_02 | 조건부 표시: registFlag == 'update' 일 때 [결재요청] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccResultRegist.jsp:L145 |
| BR-002 | CPW_010102_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccResultRegist.jsp:L146 |
| BR-003 | CPW_010102_03 | 조건부 표시: cpccResultVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccResultView.jsp:L117 |
| BR-004 | CPW_010102_03 | 조건부 표시: cpccResultVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccResultView.jsp:L118 |
| BR-005 | CPW_010102_04 | 조건부 표시: cpccPnttVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccPnttList.jsp:L7 |
| BR-006 | CPW_010102_06 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccPnttView.jsp:L40 |
| BR-007 | CPW_010102_06 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccPnttView.jsp:L41 |
| BR-008 | CPW_010102_06 | 데이터 존재 여부에 따른 표시: !empty cpccPnttVO.pnttSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccPnttView.jsp:L43 |
| BR-009 | CPW_010102_07 | 조건부 표시: cpccHrDspsVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccHrDspsList.jsp:L7 |
| BR-010 | CPW_010102_09 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccHrDspsView.jsp:L70 |
| BR-011 | CPW_010102_09 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccHrDspsView.jsp:L71 |
| BR-012 | CPW_010102_09 | 데이터 존재 여부에 따른 표시: !empty cpccHrDspsVO.hrDspsSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccHrDspsView.jsp:L73 |
| BR-013 | CPW_010102_10 | 조건부 표시: cpccAdmDspsVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccAdmDspsList.jsp:L7 |
| BR-014 | CPW_010102_12 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccAdmDspsView.jsp:L54 |
| BR-015 | CPW_010102_12 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccAdmDspsView.jsp:L55 |
| BR-016 | CPW_010102_12 | 데이터 존재 여부에 따른 표시: !empty cpccAdmDspsVO.admDspsSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/result/CpccAdmDspsView.jsp:L57 |
| BR-017 | CPW_010102_17 | 업무 상태(코드)에 따른 표시 분기: cpccPlanVO.planSttusCdId != 'CPW_015_002'(완료) && cpccPlanVO.resultCnt == 0 && cpccPlanVO.updUserId == user.userId 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/plan/CpccPlanView.jsp:L53 |
| BR-018 | CPW_010102_17 | 업무 상태(코드)에 따른 표시 분기: cpccPlanVO.planSttusCdId != 'CPW_015_002'(완료) && cpccPlanVO.resultCnt == 0 && cpccPlanVO.updUserId == user.userId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpcc/plan/CpccPlanView.jsp:L54 |
| BR-019 | 전 화면 | listUser() — 점검인 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L44 |
| BR-020 | 전 화면 | listDept() — 점검부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L50 |
| BR-021 | 전 화면 | docList() — 관련문서(그룹웨어) 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L56 |
| BR-022 | 전 화면 | mainList() — 메인화면 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L62 |
| BR-023 | 전 화면 | comSaveDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L134 |
| BR-024 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccResultServiceImpl.java:L153 |
| BR-025 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccPnttServiceImpl.java:L27 |
| BR-026 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccHrDspsServiceImpl.java:L27 |
| BR-027 | 전 화면 | updateDscn() — 인사처분 확정 내용 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccHrDspsServiceImpl.java:L38 |
| BR-028 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccAdmDspsServiceImpl.java:L30 |
| BR-029 | 전 화면 | listTrsmTarget() — 행정처분 소명 알림 대상자 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccAdmDspsServiceImpl.java:L41 |
| BR-030 | 전 화면 | comSaveDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpccPlanServiceImpl.java:L54 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 계획여부(planAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| 결과년월(resultYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| 점검종류(resultKndCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| 점검 시작일(resultBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| 점검 종료일(resultEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| 제목(resultSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| 내용(resultCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccResultVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccResult.xml |
| chckUserIdArr.length == 0 | 스크립트 검증 | 점검인을 선택하세요. | JS | Zod refine / 서버 검증 | cpcc/result/CpccResultRegist.jsp:L390 |
| chckDeptIdArr.length == 0 | 스크립트 검증 | 점검부서를 선택하세요. | JS | Zod refine / 서버 검증 | cpcc/result/CpccResultRegist.jsp:L397 |
| 업무구분(jobSeCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccPnttRegist.jsp:L19 |
| 제목(pnttSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccPnttRegist.jsp:L23 |
| 업무구분(jobSeCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPnttVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccPntt.xml |
| 제목(pnttSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPnttVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccPntt.xml |
| 내용(pnttCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccPnttVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccPntt.xml |
| 징계일자(dscplDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccHrDspsRegist.jsp:L39 |
| 징계구분(dscplCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccHrDspsRegist.jsp:L59 |
| 징계구분(dscplSubCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccHrDspsRegist.jsp:L59 |
| 제목(hrDspsSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccHrDspsRegist.jsp:L79 |
| 사고자(hrUserId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 담당부서(hrDeptId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 징계일자(dscplDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 확정일자(dcsnDe) | date | Commons Validator 기본 메시지(errors.date) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 징계금액(dscplAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 확정금액(dcsnAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 징계구분(dscplCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 징계내용(dscplCn) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 확정내용(dcsnCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 제목(hrDspsSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 내용(hrDspsCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccHrDsps.xml |
| 지적사항(admTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccAdmDspsRegist.jsp:L31 |
| 재정처분(admFnancCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccAdmDspsRegist.jsp:L33 |
| 처리기한(admDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccAdmDspsRegist.jsp:L37 |
| 제목(admDspsSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/result/CpccAdmDspsRegist.jsp:L48 |
| 처분부서(admDeptId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 지적사항(admTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 재정처분(admFnancCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 처리기한(admDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 처분금액(admAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 제목(admDspsSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 내용(admDspsCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/result/CpccAdmDsps.xml |
| 계획년월(planYm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/plan/CpccPlanRegist.jsp:L23 |
| 점검종류(planKndCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/plan/CpccPlanRegist.jsp:L31 |
| 점검기간 / 일수(planBgnde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/plan/CpccPlanRegist.jsp:L35 |
| 점검기간 / 일수(planEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/plan/CpccPlanRegist.jsp:L35 |
| 점검기간 / 일수(planDaycnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/plan/CpccPlanRegist.jsp:L35 |
| 계획명(planSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpcc/plan/CpccPlanRegist.jsp:L47 |
| 계획년월(planYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/plan/CpccPlan.xml |
| 점검종류(planKndCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/plan/CpccPlan.xml |
| 점검 시작일(planBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/plan/CpccPlan.xml |
| 점검 종료일(planEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/plan/CpccPlan.xml |
| 계획명(planSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpccPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/plan/CpccPlan.xml |
| 내용(planCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpccPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpcc/plan/CpccPlan.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpcc/result/CpccResultRegist.jsp:L343 |
| MSG-002 | 알림 | 점검인을 선택하세요. | alert() → Toast | cpcc/result/CpccResultRegist.jsp:L391 |
| MSG-003 | 알림 | 점검부서를 선택하세요. | alert() → Toast | cpcc/result/CpccResultRegist.jsp:L398 |
| MSG-004 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpcc/result/CpccResultRegist.jsp:L146 |
| MSG-005 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpcc/result/CpccPnttRegist.jsp:L55 |
| MSG-006 | 확인 | 확정하시겠습니까? 확정하셔야 '준법점검 계획'이 완료됩니다. | confirm() → 확인 모달 | cpcc/plan/CpccPlanRegist.jsp:L130 |
| MSG-007 | 서버 | 기타 (cpw.cc.pntt.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 인사처분 (cpw.cc.hrdsps.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 지적사항 및 처분 (cpw.cc.admdsps.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 준법점검 계획선택 (cpw.cc.plan.popup.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 준법점검 계획 (cpw.cc.plan.stitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 준법점검 결과 목록 (/cpcc/result/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_01 |
| 준법점검 결과 검색 (/cpcc/result/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_02 |
| 준법점검 결과 상세조회 (/cpcc/result/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010102_03 |
| 준법점검 결과 등록화면 (/cpcc/result/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_010102_04 |
| 준법점검 결과 수정화면 (/cpcc/result/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010102_05 |
| 준법점검 결과 입력처리 (/cpcc/result/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_06 |
| 준법점검 결과 수정처리 (/cpcc/result/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_07 |
| 준법점검 결과 삭제처리 (/cpcc/result/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_010102_08 |
| 준법점검 계획 팝업 목록 (/cpcc/plan/popup/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010101_09 |
| 준법점검 계획 팝업 검색 (/cpcc/plan/popup/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010101_10 |
| 준법점검 계획 ajax 상세조회 (/cpcc/plan/ajaxView.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010101_11 |
| 준법점검 결과 지적사항 목록 (/cpcc/result/pntt/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_11 |
| 준법점검 결과 지적사항 ajax검색 (/cpcc/result/pntt/ajaxListAll.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_12 |
| 준법점검 결과 지적사항 상세조회 (/cpcc/result/pntt/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010102_13 |
| 준법점검 결과 지적사항 등록화면 (/cpcc/result/pntt/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_010102_14 |
| 준법점검 결과 지적사항 수정화면 (/cpcc/result/pntt/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010102_15 |
| 준법점검 결과 지적사항 입력처리 (/cpcc/result/pntt/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_16 |
| 준법점검 결과 지적사항 수정처리 (/cpcc/result/pntt/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_17 |
| 준법점검 결과 지적사항 ajax삭제처리 (/cpcc/result/pntt/ajaxDelete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_010102_18 |
| 준법점검 결과 인사처분 목록 (/cpcc/result/hrdsps/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_21 |
| 준법점검 결과 인사처분 ajax검색 (/cpcc/result/hrdsps/ajaxListAll.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_22 |
| 준법점검 결과 인사처분 상세조회 (/cpcc/result/hrdsps/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010102_23 |
| 준법점검 결과 인사처분 등록화면 (/cpcc/result/hrdsps/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_010102_24 |
| 준법점검 결과 인사처분 수정화면 (/cpcc/result/hrdsps/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010102_25 |
| 준법점검 결과 인사처분 입력처리 (/cpcc/result/hrdsps/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_26 |
| 준법점검 결과 인사처분 수정처리 (/cpcc/result/hrdsps/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_27 |
| 준법점검 결과 인사처분 ajax삭제처리 (/cpcc/result/hrdsps/ajaxDelete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_010102_28 |
| 준법점검 결과 행정처분 목록 (/cpcc/result/admdsps/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_31 |
| 준법점검 결과 행정처분 ajax검색 (/cpcc/result/admdsps/ajaxListAll.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_010102_32 |
| 준법점검 결과 행정처분 상세조회 (/cpcc/result/admdsps/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_010102_33 |
| 준법점검 결과 행정처분 등록화면 (/cpcc/result/admdsps/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_010102_34 |
| 준법점검 결과 행정처분 수정화면 (/cpcc/result/admdsps/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_010102_35 |
| 준법점검 결과 행정처분 입력처리 (/cpcc/result/admdsps/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_36 |
| 준법점검 결과 행정처분 수정처리 (/cpcc/result/admdsps/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_010102_37 |
| 준법점검 결과 행정처분 ajax삭제처리 (/cpcc/result/admdsps/ajaxDelete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_010102_38 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 121곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: resultId, resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr, chckDeptIdArr, chckDeptBgndeArr, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde, admDeptId, admDeptBgnde, planSttusCdId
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
| CPW_010102_01 | /cpcc/result/list.do, /cpcc/result/search.do | /cpcc/result | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_02 | /cpcc/result/regist.do, /cpcc/result/modify.do | /cpcc/result/new , /cpcc/result/:resultSttusCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_03 | /cpcc/result/view.do | /cpcc/result/:chckDeptIdArr | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_04 | /cpcc/result/pntt/list.do | /cpcc/result/pntt | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_05 | /cpcc/result/pntt/regist.do, /cpcc/result/pntt/modify.do | /cpcc/result/pntt/new , /cpcc/result/pntt/:resultId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_06 | /cpcc/result/pntt/view.do | /cpcc/result/pntt/:resultId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_07 | /cpcc/result/hrdsps/list.do | /cpcc/result/hrdsps | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_08 | /cpcc/result/hrdsps/regist.do, /cpcc/result/hrdsps/modify.do | /cpcc/result/hrdsps/new , /cpcc/result/hrdsps/:resultId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_09 | /cpcc/result/hrdsps/view.do | /cpcc/result/hrdsps/:resultId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_10 | /cpcc/result/admdsps/list.do | /cpcc/result/admdsps | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_11 | /cpcc/result/admdsps/regist.do, /cpcc/result/admdsps/modify.do | /cpcc/result/admdsps/new , /cpcc/result/admdsps/:resultId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_12 | /cpcc/result/admdsps/view.do | /cpcc/result/admdsps/:resultId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_13 | /cpcc/plan/list.do, /cpcc/plan/search.do | /cpcc/plan | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_14 | /cpcc/plan/popup/list.do, /cpcc/plan/popup/search.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010102_15 | /cpcc/plan/popup/view.do | 모달(라우트 없음) | Modal | 관리부서(ROLE_MANAGE)·ROLE_ADMIN |  |
| CPW_010102_16 | /cpcc/plan/regist.do, /cpcc/plan/modify.do | /cpcc/plan/new , /cpcc/plan/:planSttusCdId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_010102_17 | /cpcc/plan/view.do | /cpcc/plan/:id | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_010102_01, CPW_010102_13, CPW_010102_14 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_010102_01, CPW_010102_02, CPW_010102_03, CPW_010102_04, CPW_010102_07, CPW_010102_10, CPW_010102_13, CPW_010102_14 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_010102_01, CPW_010102_13, CPW_010102_14 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_010102_01, CPW_010102_02, CPW_010102_03, CPW_010102_04, CPW_010102_05, CPW_010102_06, CPW_010102_07, CPW_010102_08, CPW_010102_09, CPW_010102_10, CPW_010102_11, CPW_010102_12, CPW_010102_13, CPW_010102_14, CPW_010102_16, CPW_010102_17 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_010102_01, CPW_010102_02, CPW_010102_05, CPW_010102_08, CPW_010102_11, CPW_010102_13, CPW_010102_14, CPW_010102_16 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPW_010102_14, CPW_010102_15 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_010102_02, CPW_010102_03, CPW_010102_05, CPW_010102_06, CPW_010102_08, CPW_010102_09, CPW_010102_11, CPW_010102_12, CPW_010102_16, CPW_010102_17 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPW_010102_02, CPW_010102_08, CPW_010102_11 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_010102_02, CPW_010102_05, CPW_010102_08, CPW_010102_11, CPW_010102_16 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_010102_03, CPW_010102_06, CPW_010102_09, CPW_010102_12, CPW_010102_15, CPW_010102_17 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPW_010102_02, CPW_010102_03 |  |
| 업무 | <CpccResultList /> | cpcc/result/CpccResultList.jsp | CPW_010102_01 | 목록 |
| 업무 | <CpccResultRegist /> | cpcc/result/CpccResultRegist.jsp | CPW_010102_02 | 등록·수정 |
| 업무 | <CpccResultView /> | cpcc/result/CpccResultView.jsp | CPW_010102_03 | 상세 |
| 업무 | <CpccPnttList /> | cpcc/result/CpccPnttList.jsp | CPW_010102_04 | 목록 |
| 업무 | <CpccPnttRegist /> | cpcc/result/CpccPnttRegist.jsp | CPW_010102_05 | 등록·수정 |
| 업무 | <CpccPnttView /> | cpcc/result/CpccPnttView.jsp | CPW_010102_06 | 상세 |
| 업무 | <CpccHrDspsList /> | cpcc/result/CpccHrDspsList.jsp | CPW_010102_07 | 목록 |
| 업무 | <CpccHrDspsRegist /> | cpcc/result/CpccHrDspsRegist.jsp | CPW_010102_08 | 등록·수정 |
| 업무 | <CpccHrDspsView /> | cpcc/result/CpccHrDspsView.jsp | CPW_010102_09 | 상세 |
| 업무 | <CpccAdmDspsList /> | cpcc/result/CpccAdmDspsList.jsp | CPW_010102_10 | 목록 |
| 업무 | <CpccAdmDspsRegist /> | cpcc/result/CpccAdmDspsRegist.jsp | CPW_010102_11 | 등록·수정 |
| 업무 | <CpccAdmDspsView /> | cpcc/result/CpccAdmDspsView.jsp | CPW_010102_12 | 상세 |
| 업무 | <CpccPlanList /> | cpcc/plan/CpccPlanList.jsp | CPW_010102_13 | 목록 |
| 업무 | <CpccPlanPopupList /> | cpcc/plan/CpccPlanPopupList.jsp | CPW_010102_14 | 팝업 |
| 업무 | <CpccPlanPopupView /> | cpcc/plan/CpccPlanPopupView.jsp | CPW_010102_15 | 팝업 |
| 업무 | <CpccPlanRegist /> | cpcc/plan/CpccPlanRegist.jsp | CPW_010102_16 | 등록·수정 |
| 업무 | <CpccPlanView /> | cpcc/plan/CpccPlanView.jsp | CPW_010102_17 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_010102_01, CPW_010102_02, CPW_010102_03, CPW_010102_04, CPW_010102_07, CPW_010102_10, CPW_010102_13 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_010102_01, CPW_010102_02, CPW_010102_03, CPW_010102_04, CPW_010102_07, CPW_010102_10, CPW_010102_13 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_010102_14, CPW_010102_15 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPW_010102_04, CPW_010102_06, CPW_010102_07, CPW_010102_09, CPW_010102_10, CPW_010102_12, CPW_010102_14 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPW_010102_02, CPW_010102_03, CPW_010102_05, CPW_010102_06, CPW_010102_08, CPW_010102_09, CPW_010102_11, CPW_010102_12, CPW_010102_16, CPW_010102_17 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPW_010102_05, CPW_010102_08, CPW_010102_11, CPW_010102_16 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-007 | 팝업 → 모달 전환 시 opener 콜백 의존 로직 누락 | 중 | 중 | ⑦ 화면 간 연계의 콜백 목록 기준으로 props 설계 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_010102_01, CPW_010102_02, CPW_010102_03, CPW_010102_04, CPW_010102_05, CPW_010102_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_010102_01 | REQ-FN-CPW_010102_01-001 — 검색 조건(결과년도, 점검종류, 상태, 검색구분, 검색어)으로 준법점검 결과 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_01 | REQ-FN-CPW_010102_01-002 — '검색 결과 총 n 건' 목록에 결과년월, 점검종류, 점검기간, 제목, 지적사항및처분수, 인사처분수, 기타수, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 결과년월, 점검 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_01 | REQ-FN-CPW_010102_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcc/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_01 | REQ-FN-CPW_010102_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_01 | REQ-FN-CPW_010102_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_01 | REQ-SC-CPW_010102_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-001 — '표 #1' 목록에 이름, 부서, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-002 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcc/plan/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-004 — [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-005 — [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-006 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-007 — [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-008 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/result/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-009 — [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpc | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-010 — [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpc | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-011 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcc/result/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-012 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-SC-CPW_010102_02-015 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 추가, 전체삭제, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-016 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_02 | REQ-FN-CPW_010102_02-017 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-001 — '표 #1' 목록에 이름, 부서, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-002 — [계획보기] 기능을 제공해야 한다 — 팝업 상세 조회 (/cpcc/plan/popup/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-003 — [상세보기/접기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcc/result/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-SC-CPW_010102_03-010 — 버튼유형(COM_020) 권한에 따라 [계획보기, 상세보기/접기, 목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_03 | REQ-FN-CPW_010102_03-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_04 | REQ-FN-CPW_010102_04-001 — '표 #1' 목록에 번호, 업무구분, 제목, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_04 | REQ-FN-CPW_010102_04-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/pntt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_04 | REQ-FN-CPW_010102_04-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_04 | REQ-SC-CPW_010102_04-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_05 | REQ-FN-CPW_010102_05-001 — 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 업무구분, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_05 | REQ-FN-CPW_010102_05-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/result/pntt/insert.do, /cpcc/result/pntt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_05 | REQ-BR-CPW_010102_05-005 — 필수 항목(업무구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_05 | REQ-SC-CPW_010102_05-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_05 | REQ-FN-CPW_010102_05-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_06 | REQ-FN-CPW_010102_06-001 — 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_06 | REQ-FN-CPW_010102_06-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/pntt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_06 | REQ-FN-CPW_010102_06-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/pntt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_06 | REQ-FN-CPW_010102_06-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpcc/result/pntt/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_06 | REQ-SC-CPW_010102_06-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_06 | REQ-FN-CPW_010102_06-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_07 | REQ-FN-CPW_010102_07-001 — '표 #1' 목록에 번호, 징계일자, 사고자, 담당부서, 징계구분, 제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_07 | REQ-FN-CPW_010102_07-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/hrdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_07 | REQ-FN-CPW_010102_07-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_07 | REQ-BR-CPW_010102_07-006 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_07 | REQ-SC-CPW_010102_07-007 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-001 — 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 사고자, 담당부 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-002 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-004 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-005 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-006 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/result/hrdsps/insert.do, /cpcc/result/hrdsps/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-BR-CPW_010102_08-009 — 필수 항목(징계일자, 징계구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-SC-CPW_010102_08-010 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_08 | REQ-FN-CPW_010102_08-011 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-FN-CPW_010102_09-001 — 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-FN-CPW_010102_09-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/hrdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-FN-CPW_010102_09-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/hrdsps/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-FN-CPW_010102_09-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpcc/result/hrdsps/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-BR-CPW_010102_09-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-SC-CPW_010102_09-009 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_09 | REQ-FN-CPW_010102_09-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_10 | REQ-FN-CPW_010102_10-001 — '표 #1' 목록에 번호, 처분부서, 지적사항, 재정처분, 처리기한, 제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_10 | REQ-FN-CPW_010102_10-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/admdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_10 | REQ-FN-CPW_010102_10-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_10 | REQ-SC-CPW_010102_10-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-FN-CPW_010102_11-001 — 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 처분부서, 지적사항, 재정처분, 처리기한, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-FN-CPW_010102_11-002 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-FN-CPW_010102_11-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-FN-CPW_010102_11-004 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/result/admdsps/insert.do, /cpcc/result/admdsps/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-BR-CPW_010102_11-007 — 필수 항목(지적사항, 재정처분, 처리기한, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-SC-CPW_010102_11-008 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_11 | REQ-FN-CPW_010102_11-009 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_12 | REQ-FN-CPW_010102_12-001 — 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_12 | REQ-FN-CPW_010102_12-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/result/admdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_12 | REQ-FN-CPW_010102_12-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/result/admdsps/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_12 | REQ-FN-CPW_010102_12-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpcc/result/admdsps/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_12 | REQ-SC-CPW_010102_12-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_12 | REQ-FN-CPW_010102_12-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_13 | REQ-FN-CPW_010102_13-001 — 검색 조건(계획년도, 점검종류, 상태, 검색구분, 검색어)으로 준법점검 결과 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_13 | REQ-FN-CPW_010102_13-002 — '검색 결과 총 n 건' 목록에 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_13 | REQ-FN-CPW_010102_13-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpcc/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_13 | REQ-FN-CPW_010102_13-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_13 | REQ-FN-CPW_010102_13-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_13 | REQ-SC-CPW_010102_13-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_14 | REQ-FN-CPW_010102_14-001 — 검색 조건(계획년도, 점검종류, 검색구분, 검색어)으로 준법점검 결과 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_14 | REQ-FN-CPW_010102_14-002 — '검색 결과 총 n 건' 목록에 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고여부 컬럼을 표시해야 한다 (정렬: 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_14 | REQ-FN-CPW_010102_14-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpcc/plan/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_14 | REQ-FN-CPW_010102_14-004 — 목록 행 선택 시 '비동기 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_14 | REQ-SC-CPW_010102_14-008 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_15 | REQ-FN-CPW_010102_15-001 — 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_15 | REQ-FN-CPW_010102_15-004 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-FN-CPW_010102_16-001 — 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획년월, 점검종류, 점검기간 / 일수, 계획명). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-FN-CPW_010102_16-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-FN-CPW_010102_16-003 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/plan/insert.do, /cpcc/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-FN-CPW_010102_16-004 — [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpcc/plan/insert.do, /cpcc/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-BR-CPW_010102_16-007 — 필수 항목(계획년월, 점검종류, 점검기간 / 일수, 계획명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-SC-CPW_010102_16-008 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_16 | REQ-FN-CPW_010102_16-009 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-FN-CPW_010102_17-001 — 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-FN-CPW_010102_17-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpcc/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-FN-CPW_010102_17-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpcc/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-FN-CPW_010102_17-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpcc/plan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-FN-CPW_010102_17-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpcc/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-BR-CPW_010102_17-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-SC-CPW_010102_17-009 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_010102_17 | REQ-FN-CPW_010102_17-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
