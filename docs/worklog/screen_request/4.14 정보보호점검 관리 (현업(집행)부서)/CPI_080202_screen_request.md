# JSP → React 전환 요구사항 정의서 — CPI_080202 정보점검 결과

> 근거: `blueit/docs/screen_analize.pdf` 4.14 정보보호점검 관리(현업(집행)부서) No.144 · 메뉴 ID CPI_080202 · 진입 URL `/cpic/result/list.do`  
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
| 포함 범위 | CPI_080202 메뉴(정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과) 화면 JSP 17본: CpicResultList, CpicResultRegist, CpicResultView, CpicPnttList, CpicPnttRegist, CpicPnttView, CpicHrDspsList, CpicHrDspsRegist, CpicHrDspsView, CpicAdmDspsList, CpicAdmDspsRegist, CpicAdmDspsView, CpicPlanList, CpicPlanPopupList, CpicPlanPopupView, CpicPlanRegist, CpicPlanView |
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
| CPI_080202_01 | 정보점검 결과 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicResultList.jsp | /cpic/result/list.do, /cpic/result/search.do | CpicResultController.list(), CpicResultController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPI_080202_02 | 정보점검 결과 등록/수정 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicResultRegist.jsp | /cpic/result/regist.do, /cpic/result/modify.do | CpicResultController.regist(), CpicResultController.modify() | 등록·수정 | N | 유지 | 상 | 상 | 첨부파일; 전자결재 |
| CPI_080202_03 | 정보점검 결과 상세 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicResultView.jsp | /cpic/result/view.do | CpicResultController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일; 전자결재 |
| CPI_080202_04 | 정보점검 결과 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicPnttList.jsp | /cpic/result/pntt/list.do | CpicPnttController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPI_080202_05 | 정보점검 결과 등록/수정 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicPnttRegist.jsp | /cpic/result/pntt/regist.do, /cpic/result/pntt/modify.do | CpicPnttController.regist(), CpicPnttController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPI_080202_06 | 정보점검 결과 상세 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicPnttView.jsp | /cpic/result/pntt/view.do | CpicPnttController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPI_080202_07 | 정보점검 결과 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicHrDspsList.jsp | /cpic/result/hrdsps/list.do | CpicHrDspsController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPI_080202_08 | 정보점검 결과 등록/수정 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicHrDspsRegist.jsp | /cpic/result/hrdsps/regist.do, /cpic/result/hrdsps/modify.do | CpicHrDspsController.regist(), CpicHrDspsController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPI_080202_09 | 정보점검 결과 상세 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicHrDspsView.jsp | /cpic/result/hrdsps/view.do | CpicHrDspsController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPI_080202_10 | 정보점검 결과 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicAdmDspsList.jsp | /cpic/result/admdsps/list.do | CpicAdmDspsController.list() | 목록 | N | 유지 | 상 | 중 |  |
| CPI_080202_11 | 정보점검 결과 등록/수정 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicAdmDspsRegist.jsp | /cpic/result/admdsps/regist.do, /cpic/result/admdsps/modify.do | CpicAdmDspsController.regist(), CpicAdmDspsController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPI_080202_12 | 정보점검 결과 상세 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/result/CpicAdmDspsView.jsp | /cpic/result/admdsps/view.do | CpicAdmDspsController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPI_080202_13 | 정보점검 결과 목록 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/plan/CpicPlanList.jsp | /cpic/plan/list.do, /cpic/plan/search.do | CpicPlanController.list(), CpicPlanController.list() | 목록 | N | 유지 | 상 | 하 |  |
| CPI_080202_14 | 정보점검 결과 팝업 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/plan/CpicPlanPopupList.jsp | /cpic/plan/popup/list.do, /cpic/plan/popup/search.do | CpicPlanController.popupList(), CpicPlanController.popupList() | 팝업 | N | 개선(모달) | 상 | 중 |  |
| CPI_080202_15 | 정보점검 결과 팝업 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/plan/CpicPlanPopupView.jsp | /cpic/plan/popup/view.do | CpicPlanController.popupView() | 팝업 | N | 개선(모달) | 상 | 하 | 첨부파일 |
| CPI_080202_16 | 정보점검 결과 등록/수정 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/plan/CpicPlanRegist.jsp | /cpic/plan/regist.do, /cpic/plan/modify.do | CpicPlanController.regist(), CpicPlanController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPI_080202_17 | 정보점검 결과 상세 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | /WEB-INF/jsp/cpic/plan/CpicPlanView.jsp | /cpic/plan/view.do | CpicPlanController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |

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
| /cpic/result/admdsps/list.do | 부분 화면 포함(list) | 2 | <List /> |
| /cpic/result/hrdsps/list.do | 부분 화면 포함(list) | 2 | <List /> |
| /cpic/result/pntt/list.do | 부분 화면 포함(list) | 2 | <List /> |
| /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | 88 | <SanctnPanel /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPI_080202_01] 정보점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_01 / 정보점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicResultList.jsp (105 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cpic/result/list.do); CpicResultController.list → /cpic/result/list.do; CpicResultController.list → /cpic/result/search.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 결과년도, 점검종류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpic/result/CpicResultList.jsp:L8-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(10개 컬럼), 페이징 | 행 클릭: fn_view('${r.resultId}'); | cpic/result/CpicResultList.jsp:L48-L94 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpic/result/CpicResultList.jsp:L95 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicResultList.jsp:L36-L44 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 결과년도 | srchYy | 텍스트 | N | - | - | ${cpicResultVO.srchYy} | - | 검색 조건 · L11 |
| 2 | 점검종류 | srchResultKndCdId | 선택(콤보) | N | 전체 | - | ${cpicResultVO.srchResultKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L16 |
| 3 | 상태 | srchResultSttusCdId | 선택(콤보) | N | 전체 | - | ${cpicResultVO.srchResultSttusCdId} | 공통코드 COM_021(업무상태[5단계]) | 검색 조건 · L21 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 제목 | - | ${cpicResultVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpicResultVO.srchWrd} | - | 검색 조건 · L32 |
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
| 16 | resultId | resultId | hidden | - | - | - | ${cpicResultVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpic/result/search.do / goAction | 페이지 새로고침(목록 재조회) | cpic/result/CpicResultList.jsp:L36 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/result/regist.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicResultList.jsp:L44 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpic/result/view.do / fn_view | 페이지 이동(새로고침) | cpic/result/CpicResultList.jsp:L48 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L79 |
| <spring:message> | 다국어 메시지 키 20건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpicResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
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
| CpicResultRegist (/cpic/result/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicResultView (/cpic/result/view.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_01-001 | FN | 검색 조건(결과년도, 점검종류, 상태, 검색구분, 검색어)으로 정보점검 결과 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPI_080202_01-002 | FN | '검색 결과 총 n 건' 목록에 결과년월, 점검종류, 점검기간, 제목, 지적사항및처분수, 인사처분수, 기타수, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 결과년월, 점검종류, 점검기간, 제목, 지적사항및처분수, 인사처분수, 기타수, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpic/result/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_01-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_01-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPI_080202_01-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/list.do, /cpic/result/search.do, /cpic/result/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_01-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.2 [CPI_080202_02] 정보점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_02 / 정보점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicResultRegist.jsp (410 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctnLine.do, /file/fileUpload.do, /cpic/result/admdsps/list.do, /cpic/result/hrdsps/list.do, /cpic/result/pntt/list.do |
| 진입 경로 | CpicResultController.regist → /cpic/result/regist.do; CpicResultController.modify → /cpic/result/modify.do |
| 호출 파라미터 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | - | cpic/result/CpicResultRegist.jsp:L27-L113 |
| 포함 영역 | /sanctn/incSanctnLine.do | 결재선 영역 | cpic/result/CpicResultRegist.jsp:L19 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpic/result/CpicResultRegist.jsp:L131 |
| 포함 영역 | /cpic/result/admdsps/list.do | 부분 화면 포함(list) | cpic/result/CpicResultRegist.jsp:L161 |
| 포함 영역 | /cpic/result/hrdsps/list.do | 부분 화면 포함(list) | cpic/result/CpicResultRegist.jsp:L169 |
| 포함 영역 | /cpic/result/pntt/list.do | 부분 화면 포함(list) | cpic/result/CpicResultRegist.jsp:L177 |
| 버튼 영역 | 검색, 취소, 추가, 전체삭제, 목록, 임시저장, 결재요청, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicResultRegist.jsp:L48-L200 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | chckUserId | 출력(그리드) | - | - | - | ${ulist[].chckUserId} | - | 목록 표 #1 L27 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${ulist[].deptNm} | - | 목록 표 #1 L27 |
| 3 | 비고 | chckUserRm | 출력(그리드) | - | - | - | ${ulist[].chckUserRm} | - | 목록 표 #1 L27 |
| 4 | 삭제 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L27 |
| 5 | resultSttusCdId | resultSttusCdId | hidden | - | - | - | ${cpicResultVO.resultSttusCdId} | - | 화면 간 전달 값 · L14 |
| 6 | planId | planId | hidden | - | - | - | ${cpicResultVO.planId} | - | 화면 간 전달 값 · L15 |
| 7 | resultNmpr | resultNmpr | hidden | - | - | - | ${cpicResultVO.resultNmpr} | - | 화면 간 전달 값 · L16 |
| 8 | chckUserIdArr | chckUserIdArr | hidden | - | - | - | ${cpicResultVO.chckUserIdArr} | - | 화면 간 전달 값 · L103 |
| 9 | chckUserBgndeArr | chckUserBgndeArr | hidden | - | - | - | ${cpicResultVO.chckUserBgndeArr} | - | 화면 간 전달 값 · L104 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | 스크립트 처리(URL 참조) | /cpic/plan/popup/list.do / fn_getPlanPopup | 화면 내 처리 | cpic/result/CpicResultRegist.jsp:L48, cpic/result/CpicResultRegist.jsp:L254 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setPlanInfo() | 화면 내 처리 | cpic/result/CpicResultRegist.jsp:L49, cpic/result/CpicResultRegist.jsp:L260 |
| 3 | 추가 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicResultRegist.jsp:L81 |
| 4 | 전체삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveAllRow() | 화면 내 처리 | cpic/result/CpicResultRegist.jsp:L82 |
| 5 | 추가 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicResultRegist.jsp:L120 |
| 6 | 전체삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | goDelDeptAll() | 화면 내 처리 | cpic/result/CpicResultRegist.jsp:L121 |
| 7 | 목록 | click | 목록 조회 | form submit(POST) | /cpic/result/list.do / goAction | 페이지 새로고침(목록 재조회) | cpic/result/CpicResultRegist.jsp:L140 |
| 8 | 임시저장 | click | 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /find/dept/list.do, /cpic/result/insert.do, /cpic/result/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicResultRegist.jsp:L141, cpic/result/CpicResultRegist.jsp:L332 |
| 9 | 결재요청 | click | 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 | 팝업(window.open) | /find/user/list.do, /find/dept/list.do, /cpic/result/insert.do, /cpic/result/update.do / fn_save | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicResultRegist.jsp:L143, cpic/result/CpicResultRegist.jsp:L332 |
| 10 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpic/result/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/result/CpicResultRegist.jsp:L144 |
| 11 | 삭제 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getRemoveRow() | 화면 내 처리 | cpic/result/CpicResultRegist.jsp:L200 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpicResultVO.resultId}"> | 데이터 존재 여부에 따른 표시 — empty cpicResultVO.resultId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${cpicResultVO.planAt == 'N'}"> | 조건부 표시 — cpicResultVO.planAt == 'N' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L45 |
| JSTL <c:if> | <c:if test="${!empty cpicResultVO.planId}"> | 데이터 존재 여부에 따른 표시 — !empty cpicResultVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L57 |
| JSTL <c:if> | <c:if test="${registFlag == 'update'}"> | 조건부 표시 — registFlag == 'update' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L142 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="btnFlag" value="${true}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L11 |
| JSTL <c:set> | <c:set var="btnFlag" value="${false}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L12 |
| JSTL <c:set> | <c:set var="resultYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L56 |
| JSTL <c:set> | <c:set var="resultYmTemp" value="${ cpicResultVO.resultYm }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L57 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L100 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="vo"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L318 |
| <spring:message> | 다국어 메시지 키 41건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L35 |
| <form:form> | <form:form commandName="cpicResultVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 5건 (resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L14 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L43 |
| <c:import> | <c:import url="/sanctn/incSanctnLine.do"> | 서버 측 부분화면 포함(결재선 영역) | <SanctnLine /> | L19 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L131 |
| <c:import> | <c:import url="/cpic/result/admdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L161 |
| <c:import> | <c:import url="/cpic/result/hrdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L169 |
| <c:import> | <c:import url="/cpic/result/pntt/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L177 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpicResultVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpicResultVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L140 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L131 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L346 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L144 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L256 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L81 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L58 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L207 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L82 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L152 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L65 |

화면 스크립트 함수: `calDaycnt()` L230, `fn_changePlanAt()` L242, `fn_getPlanPopup()` L254, `fn_setPlanInfo()` L260, `fn_setUserInfo()` L285, `fn_setFindDeptArr()` L307, `fn_setDeptArray()` L315, `fn_save()` L332

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpicPlanPopupList (/cpic/plan/popup/list.do) | 팝업 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindUserPopup (/find/user/list.do) | 팝업 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindDeptPopup (/find/dept/list.do) | 팝업 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpicResultList (/cpic/result/list.do) | 이동 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpic/result/insert.do) | 처리 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpic/result/update.do) | 처리 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cpic/result/delete.do) | 처리 | resultSttusCdId, planId, resultNmpr, chckUserIdArr, chckUserBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctnLine.do (/sanctn/incSanctnLine.do) | 포함 | psanctnKndId, psanctnId, psanctnSjNm | 서버 include(c:import) | React: <SanctnLine /> |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |
| CpicAdmDspsList (/cpic/result/admdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpicHrDspsList (/cpic/result/hrdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpicPnttList (/cpic/result/pntt/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_02-001 | FN | '표 #1' 목록에 이름, 부서, 비고, 삭제 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_02-002 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpic/plan/popup/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_02-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPI_080202_02-004 | FN | [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPI_080202_02-005 | FN | [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CPI_080202_02-006 | FN | [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPI_080202_02-007 | FN | [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-6 |
| REQ-FN-CPI_080202_02-008 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/result/list.do). | 유지 | 상 | ④-7 |
| REQ-FN-CPI_080202_02-009 | FN | [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpic/result/insert.do, /cpic/result/update.do). | 유지 | 상 | ④-8 |
| REQ-FN-CPI_080202_02-010 | FN | [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpic/result/insert.do, /cpic/result/update.do). | 유지 | 상 | ④-9 |
| REQ-FN-CPI_080202_02-011 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpic/result/delete.do). | 유지 | 상 | ④-10 |
| REQ-FN-CPI_080202_02-012 | FN | [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-11 |
| REQ-UI-CPI_080202_02-013 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_02-014 | DT | 화면에서 사용하는 서버 요청 12건(/cpic/result/regist.do, /cpic/result/modify.do, /sanctn/incSanctnLine.do, /file/fileUpload.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_02-015 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 추가, 전체삭제, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_02-016 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |
| REQ-FN-CPI_080202_02-017 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.3 [CPI_080202_03] 정보점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_03 / 정보점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicResultView.jsp (173 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /sanctn/incSanctn.do, /file/fileList.do, /cpic/result/admdsps/list.do, /cpic/result/hrdsps/list.do, /cpic/result/pntt/list.do |
| 진입 경로 | CpicResultController.view → /cpic/result/view.do |
| 호출 파라미터 | chckDeptIdArr, chckDeptBgndeArr |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | - | cpic/result/CpicResultView.jsp:L14-L82 |
| 포함 영역 | /sanctn/incSanctn.do | 전자결재 정보/결재선 영역 | cpic/result/CpicResultView.jsp:L8 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/result/CpicResultView.jsp:L103 |
| 포함 영역 | /cpic/result/admdsps/list.do | 부분 화면 포함(list) | cpic/result/CpicResultView.jsp:L135 |
| 포함 영역 | /cpic/result/hrdsps/list.do | 부분 화면 포함(list) | cpic/result/CpicResultView.jsp:L143 |
| 포함 영역 | /cpic/result/pntt/list.do | 부분 화면 포함(list) | cpic/result/CpicResultView.jsp:L151 |
| 버튼 영역 | 계획보기, 상세보기/접기, 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicResultView.jsp:L25-L119 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 이름 | userNm | 출력(그리드) | - | - | - | ${ulist[].userNm} | - | 목록 표 #1 L14 |
| 2 | 부서 | deptNm | 출력(그리드) | - | - | - | ${ulist[].deptNm} | - | 목록 표 #1 L14 |
| 3 | 비고 | chckUserRm | 출력(그리드) | - | - | - | ${ulist[].chckUserRm} | - | 목록 표 #1 L14 |
| 4 | chckDeptIdArr | chckDeptIdArr | hidden | - | - | - | ${cpicResultVO.chckDeptIdArr} | - | 화면 간 전달 값 · L91 |
| 5 | chckDeptBgndeArr | chckDeptBgndeArr | hidden | - | - | - | ${cpicResultVO.chckDeptBgndeArr} | - | 화면 간 전달 값 · L92 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 계획보기 | click | 팝업 상세 조회 | 스크립트 처리(URL 참조) | /cpic/plan/popup/view.do / fn_planViewPopup | 화면 내 처리 | cpic/result/CpicResultView.jsp:L25, cpic/result/CpicResultView.jsp:L166 |
| 2 | 상세보기/접기 | click | 화면 내 스크립트 처리 | 스크립트 처리 | getShowHide() | 화면 내 처리 | cpic/result/CpicResultView.jsp:L114 |
| 3 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpic/result/search.do / goSrchList | 화면 내 처리 | cpic/result/CpicResultView.jsp:L115 |
| 4 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/result/regist.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicResultView.jsp:L116 |
| 5 | 수정 | click | 수정 화면 | form submit(POST) | /cpic/result/modify.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicResultView.jsp:L118 |
| 6 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpic/result/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/result/CpicResultView.jsp:L119 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicResultVO.planAt == 'Y'}"> | 조건부 표시 — cpicResultVO.planAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L33 |
| JSTL <c:if> | <c:if test="${fn:length(dlist) == 0}"> | 조건부 표시 — fn:length(dlist) == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L96 |
| JSTL <c:if> | <c:if test="${cpicResultVO.calBtn}"> | 조건부 표시 — cpicResultVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L117 |
| JSTL <c:choose>/<c:when> | <c:when test="${cpicResultVO.planAt == 'Y'}"> | 조건부 표시 — cpicResultVO.planAt == 'Y' | 삼항 연산자/switch 렌더링 | L25 |
| JSTL <c:forEach> | <c:forEach items="${ulist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L74 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L89 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="cpicResultVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (chckDeptIdArr, chckDeptBgndeArr) | 화면 간 키·상태 전달 | state / URL 파라미터 | L91 |
| <c:import> | <c:import url="/sanctn/incSanctn.do"> | 서버 측 부분화면 포함(전자결재 정보/결재선 영역) | <SanctnPanel /> | L8 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L103 |
| <c:import> | <c:import url="/cpic/result/admdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L135 |
| <c:import> | <c:import url="/cpic/result/hrdsps/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L143 |
| <c:import> | <c:import url="/cpic/result/pntt/list.do"> | 서버 측 부분화면 포함(부분 화면 포함(list)) | <List /> | L151 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L116 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L119 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L169 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L126 |

화면 스크립트 함수: `fn_planViewPopup()` L166

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpicPlanPopupView (/cpic/plan/popup/view.do) | 팝업 | chckDeptIdArr, chckDeptBgndeArr | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CpicResultList (/cpic/result/search.do) | 이동 | chckDeptIdArr, chckDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicResultRegist (/cpic/result/regist.do) | 이동 | chckDeptIdArr, chckDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicResultRegist (/cpic/result/modify.do) | 이동 | chckDeptIdArr, chckDeptBgndeArr | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpic/result/delete.do) | 처리 | chckDeptIdArr, chckDeptBgndeArr | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| /sanctn/incSanctn.do (/sanctn/incSanctn.do) | 포함 | psanctnId | 서버 include(c:import) | React: <SanctnPanel /> |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |
| CpicAdmDspsList (/cpic/result/admdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpicHrDspsList (/cpic/result/hrdsps/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |
| CpicPnttList (/cpic/result/pntt/list.do) | 포함 | presultId, pbtnFlag | 서버 include(c:import) | React: <List /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_03-001 | FN | '표 #1' 목록에 이름, 부서, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_03-002 | FN | [계획보기] 기능을 제공해야 한다 — 팝업 상세 조회 (/cpic/plan/popup/view.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_03-003 | FN | [상세보기/접기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPI_080202_03-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/result/search.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPI_080202_03-005 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/regist.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPI_080202_03-006 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/modify.do). | 유지 | 상 | ④-5 |
| REQ-FN-CPI_080202_03-007 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpic/result/delete.do). | 유지 | 상 | ④-6 |
| REQ-UI-CPI_080202_03-008 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_03-009 | DT | 화면에서 사용하는 서버 요청 11건(/cpic/result/view.do, /sanctn/incSanctn.do, /file/fileList.do, /cpic/result/search.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_03-010 | SC | 버튼유형(COM_020) 권한에 따라 [계획보기, 상세보기/접기, 목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_03-011 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |
| REQ-FN-CPI_080202_03-012 | FN | 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 유지 | 상 | ⑦, 4.1 |

### 3.4 [CPI_080202_04] 정보점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_04 / 정보점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicPnttList.jsp (73 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpicPnttController.list → /cpic/result/pntt/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(4개 컬럼) | 행 클릭: fn_PnttView('${r.resultId}','${r.pnttSn}'); | cpic/result/CpicPnttList.jsp:L11-L36 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicPnttList.jsp:L7 |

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
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpic/result/pntt/regist.do / fn_PnttRegist | 화면 내 처리 | cpic/result/CpicPnttList.jsp:L7, cpic/result/CpicPnttList.jsp:L40 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpic/result/pntt/view.do / fn_PnttView | 화면 내 처리 | cpic/result/CpicPnttList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicPnttVO.pbtnFlag}"> | 조건부 표시 — cpicPnttVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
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
| CpicPnttRegist (/cpic/result/pntt/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicPnttView (/cpic/result/pntt/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpic/result/pntt/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_04-001 | FN | '표 #1' 목록에 번호, 업무구분, 제목, 등록자 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_04-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/pntt/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_04-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPI_080202_04-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_04-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpic/result/pntt/list.do, /cpic/result/pntt/regist.do, /cpic/result/pntt/view.do, /cpic/result/pntt/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_04-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPI_080202_05] 정보점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_05 / 정보점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicPnttRegist.jsp (60 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpicPnttController.regist → /cpic/result/pntt/regist.do; CpicPnttController.modify → /cpic/result/pntt/modify.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 업무구분, 제목, 내용, 파일첨부 | 항목 4개 · 필수 2개 | cpic/result/CpicPnttRegist.jsp:L13-L38 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpic/result/CpicPnttRegist.jsp:L33 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicPnttRegist.jsp:L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 업무구분 | jobSeCdId | 선택(콤보) | Y | - | - | ${cpicPnttVO.jobSeCdId} | 공통코드 CPW_016(준법점검 지적사항 업무구분) | 입력 · 표 #1 L13 |
| 2 | 제목 | pnttSj | 텍스트 | Y | - | 최대 500 byte | ${cpicPnttVO.pnttSj} | - | 입력 · 표 #1 L13 |
| 3 | 내용 | pnttCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpicPnttVO.pnttCn} | - | 입력 · 표 #1 L13 |
| 4 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 5 | resultId | resultId | hidden | - | - | - | ${cpicPnttVO.resultId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpic/result/pntt/insert.do, /cpic/result/pntt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/result/CpicPnttRegist.jsp:L41, cpic/result/CpicPnttRegist.jsp:L51 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpicPnttVO.pnttSn}"> | 데이터 존재 여부에 따른 표시 — empty cpicPnttVO.pnttSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 6건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cpicPnttVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="jobSeCdId" queryKey="selectCodeList" paramVal="CPW_016"> | 공통코드 CPW_016(준법점검 지적사항 업무구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_016" /> + /api/codes/CPW_016 | L20 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L33 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpicPnttVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpicPnttVO) | Zod 스키마 + 서버 @Valid | L3 |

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
| 등록 처리 (/cpic/result/pntt/insert.do) | 처리 | resultId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpic/result/pntt/update.do) | 처리 | resultId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_05-001 | FN | 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 업무구분, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_05-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/result/pntt/insert.do, /cpic/result/pntt/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPI_080202_05-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_05-004 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/pntt/regist.do, /cpic/result/pntt/modify.do, /file/fileUpload.do, /cpic/result/pntt/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_05-005 | BR | 필수 항목(업무구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPI_080202_05-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_05-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.6 [CPI_080202_06] 정보점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_06 / 정보점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicPnttView.jsp (73 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpicPnttController.view → /cpic/result/pntt/view.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 업무구분, 제목, 내용, 파일첨부 | 항목 4개 | cpic/result/CpicPnttView.jsp:L9-L35 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/result/CpicPnttView.jsp:L29 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicPnttView.jsp:L40-L43 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 업무구분 | jobSeCdNm | 표시(조회) | - | - | - | ${cpicPnttVO.jobSeCdNm} | - | 출력 · 표 #1 L9 |
| 2 | 제목 | pnttSj | 표시(조회) | - | - | 최대 500 byte | ${cpicPnttVO.pnttSj} | - | 출력 · 표 #1 L9 |
| 3 | 내용 | pnttCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpicPnttVO.pnttCn} | - | 출력 · 표 #1 L9 |
| 4 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 5 | resultId | resultId | hidden | - | - | - | ${cpicPnttVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/result/pntt/regist.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicPnttView.jsp:L40 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpic/result/pntt/modify.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicPnttView.jsp:L41 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpic/result/pntt/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpic/result/CpicPnttView.jsp:L43, cpic/result/CpicPnttView.jsp:L59 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${!empty cpicPnttVO.pnttSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpicPnttVO.pnttSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L42 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L15 |
| <form:form> | <form:form commandName="cpicPnttVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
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
| CpicPnttRegist (/cpic/result/pntt/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicPnttRegist (/cpic/result/pntt/modify.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpic/result/pntt/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_06-001 | FN | 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_06-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/pntt/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_06-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/pntt/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_06-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/result/pntt/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_06-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPI_080202_06-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_06-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/pntt/view.do, /file/fileList.do, /cpic/result/pntt/regist.do, /cpic/result/pntt/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_06-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_06-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.7 [CPI_080202_07] 정보점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_07 / 정보점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicHrDspsList.jsp (82 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpicHrDspsController.list → /cpic/result/hrdsps/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_HrDspsView('${r.resultId}','${r.hrDspsSn}'); | cpic/result/CpicHrDspsList.jsp:L11-L42 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicHrDspsList.jsp:L7 |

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
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpic/result/hrdsps/regist.do / fn_HrDspsRegist | 화면 내 처리 | cpic/result/CpicHrDspsList.jsp:L7, cpic/result/CpicHrDspsList.jsp:L46 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpic/result/hrdsps/view.do / fn_HrDspsView | 화면 내 처리 | cpic/result/CpicHrDspsList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicHrDspsVO.pbtnFlag}"> | 조건부 표시 — cpicHrDspsVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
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
| CpicHrDspsRegist (/cpic/result/hrdsps/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicHrDspsView (/cpic/result/hrdsps/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpic/result/hrdsps/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_07-001 | FN | '표 #1' 목록에 번호, 징계일자, 사고자, 담당부서, 징계구분, 제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_07-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/hrdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_07-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPI_080202_07-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_07-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpic/result/hrdsps/list.do, /cpic/result/hrdsps/regist.do, /cpic/result/hrdsps/view.do, /cpic/result/hrdsps/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_07-006 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPI_080202_07-007 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.8 [CPI_080202_08] 정보점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_08 / 정보점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicHrDspsRegist.jsp (145 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpicHrDspsController.regist → /cpic/result/hrdsps/regist.do; CpicHrDspsController.modify → /cpic/result/hrdsps/modify.do |
| 호출 파라미터 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 | 항목 13개 · 필수 5개 | cpic/result/CpicHrDspsRegist.jsp:L13-L94 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpic/result/CpicHrDspsRegist.jsp:L89 |
| 버튼 영역 | 검색, 취소, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicHrDspsRegist.jsp:L25-L97 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사고자 | hrUserNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrUserNm} | - | 출력 · 표 #1 L13 |
| 2 | 사고자 | hrUserCd | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrUserCd} | - | 출력 · 표 #1 L13 |
| 3 | 담당부서 | hrDeptNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrDeptNm} | - | 출력 · 표 #1 L13 |
| 4 | 담당부서 | hrDeptCd | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrDeptCd} | - | 출력 · 표 #1 L13 |
| 5 | 징계일자 | dscplDe | 날짜 | Y | - | date | ${cpicHrDspsVO.dscplDe} | - | 입력 · 표 #1 L13 |
| 6 | 확정일자 | dcsnDe | 날짜 | N | - | date | ${cpicHrDspsVO.dcsnDe} | - | 입력 · 표 #1 L13 |
| 7 | 징계금액 | dscplAmount | 텍스트 | N | - | 최대 15 byte | ${cpicHrDspsVO.dscplAmount} | - | 입력 · 표 #1 L13 |
| 8 | 확정금액 | dcsnAmount | 텍스트 | N | - | 최대 15 byte | ${cpicHrDspsVO.dcsnAmount} | - | 입력 · 표 #1 L13 |
| 9 | 징계구분 | dscplCdId | 선택(콤보) | Y | - | - | ${cpicHrDspsVO.dscplCdId} | 공통코드 CPW_018(준법점검 인사처분 징계구분) | 입력 · 표 #1 L13 |
| 10 | 징계구분 | dscplSubCdId | 선택(콤보) | Y | - | - | ${cpicHrDspsVO.dscplSubCdId} | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) | 입력 · 표 #1 L13 |
| 11 | 확정구분 | dcsnCdId | 선택(콤보) | N | - | - | ${cpicHrDspsVO.dcsnCdId} | 공통코드 CPW_018(준법점검 인사처분 징계구분) | 입력 · 표 #1 L13 |
| 12 | 확정구분 | dcsnSubCdId | 선택(콤보) | N | - | - | ${cpicHrDspsVO.dcsnSubCdId} | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) | 입력 · 표 #1 L13 |
| 13 | 징계내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L13 |
| 14 | 확정내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L13 |
| 15 | 제목 | hrDspsSj | 텍스트 | Y | - | 최대 500 byte | ${cpicHrDspsVO.hrDspsSj} | - | 입력 · 표 #1 L13 |
| 16 | 내용 | hrDspsCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpicHrDspsVO.hrDspsCn} | - | 입력 · 표 #1 L13 |
| 17 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 18 | resultId | resultId | hidden | - | - | - | ${cpicHrDspsVO.resultId} | - | 화면 간 전달 값 · L10 |
| 19 | hrUserId | hrUserId | hidden | - | - | - | ${cpicHrDspsVO.hrUserId} | - | 화면 간 전달 값 · L23 |
| 20 | hrUserBgnde | hrUserBgnde | hidden | - | - | - | ${cpicHrDspsVO.hrUserBgnde} | - | 화면 간 전달 값 · L24 |
| 21 | hrDeptId | hrDeptId | hidden | - | - | - | ${cpicHrDspsVO.hrDeptId} | - | 화면 간 전달 값 · L31 |
| 22 | hrDeptBgnde | hrDeptBgnde | hidden | - | - | - | ${cpicHrDspsVO.hrDeptBgnde} | - | 화면 간 전달 값 · L32 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicHrDspsRegist.jsp:L25 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setFindUser() | 화면 내 처리 | cpic/result/CpicHrDspsRegist.jsp:L26, cpic/result/CpicHrDspsRegist.jsp:L105 |
| 3 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicHrDspsRegist.jsp:L33 |
| 4 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setFindDept() | 화면 내 처리 | cpic/result/CpicHrDspsRegist.jsp:L34, cpic/result/CpicHrDspsRegist.jsp:L124 |
| 5 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpic/result/hrdsps/insert.do, /cpic/result/hrdsps/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/result/CpicHrDspsRegist.jsp:L97, cpic/result/CpicHrDspsRegist.jsp:L136 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpicHrDspsVO.hrDspsSn}"> | 데이터 존재 여부에 따른 표시 — empty cpicHrDspsVO.hrDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpicHrDspsVO.hrDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpicHrDspsVO.hrDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpicHrDspsVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dscplCdId" queryKey="selectCodeList" paramVal="CPW_018"> | 공통코드 CPW_018(준법점검 인사처분 징계구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_018" /> + /api/codes/CPW_018 | L61 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dscplSubCdId" queryKey="selectCodeList" paramVal="CPW_019"> | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_019" /> + /api/codes/CPW_019 | L62 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dcsnCdId" queryKey="selectCodeList" paramVal="CPW_018"> | 공통코드 CPW_018(준법점검 인사처분 징계구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_018" /> + /api/codes/CPW_018 | L66 |
| 커스텀 태그 <ct:comm> | <ct:comm id="dcsnSubCdId" queryKey="selectCodeList" paramVal="CPW_019"> | 공통코드 CPW_019(준법점검 인사처분 징계상세구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_019" /> + /api/codes/CPW_019 | L67 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L89 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpicHrDspsVO" staticJavascript="false" xhtml="true" cdata= | Commons Validator 클라이언트 검증 스크립트 생성(cpicHrDspsVO) | Zod 스키마 + 서버 @Valid | L3 |
| <fmt:formatNumber> | <fmt:formatNumber var="dscplAmountTemp" value="${cpicHrDspsVO.dscplAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L49 |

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
| 등록 처리 (/cpic/result/hrdsps/insert.do) | 처리 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpic/result/hrdsps/update.do) | 처리 | resultId, hrUserId, hrUserBgnde, hrDeptId, hrDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_08-001 | FN | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 사고자, 담당부서, 징계일자, 징계구분, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_08-002 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_08-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPI_080202_08-004 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPI_080202_08-005 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-4 |
| REQ-FN-CPI_080202_08-006 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/result/hrdsps/insert.do, /cpic/result/hrdsps/update.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPI_080202_08-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_08-008 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/hrdsps/regist.do, /cpic/result/hrdsps/modify.do, /file/fileUpload.do, /cpic/result/hrdsps/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_08-009 | BR | 필수 항목(징계일자, 징계구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPI_080202_08-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_08-011 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.9 [CPI_080202_09] 정보점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_09 / 정보점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicHrDspsView.jsp (103 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpicHrDspsController.view → /cpic/result/hrdsps/view.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 | 항목 13개 | cpic/result/CpicHrDspsView.jsp:L9-L65 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/result/CpicHrDspsView.jsp:L59 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicHrDspsView.jsp:L70-L73 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사고자 | hrUserNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrUserNm} | - | 출력 · 표 #1 L9 |
| 2 | 사고자 | hrUserCd | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrUserCd} | - | 출력 · 표 #1 L9 |
| 3 | 담당부서 | hrDeptNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrDeptNm} | - | 출력 · 표 #1 L9 |
| 4 | 담당부서 | hrDeptCd | 표시(조회) | - | - | - | ${cpicHrDspsVO.hrDeptCd} | - | 출력 · 표 #1 L9 |
| 5 | 징계일자 | dscplDe | 표시(조회) | - | - | date | ${cpicHrDspsVO.dscplDe} | - | 출력 · 표 #1 L9 |
| 6 | 확정일자 | dcsnDe | 표시(조회) | - | - | date | ${cpicHrDspsVO.dcsnDe} | - | 출력 · 표 #1 L9 |
| 7 | 징계금액 | dscplAmount | 표시(조회) | - | - | 최대 15 byte | ${cpicHrDspsVO.dscplAmount} | - | 출력 · 표 #1 L9 |
| 8 | 확정금액 | dcsnAmount | 표시(조회) | - | - | 최대 15 byte | ${cpicHrDspsVO.dcsnAmount} | - | 출력 · 표 #1 L9 |
| 9 | 징계구분 | dscplCdNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.dscplCdNm} | - | 출력 · 표 #1 L9 |
| 10 | 징계구분 | dscplSubCdId | 표시(조회) | - | - | - | ${cpicHrDspsVO.dscplSubCdId} | - | 출력 · 표 #1 L9 |
| 11 | 징계구분 | dscplSubCdNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.dscplSubCdNm} | - | 출력 · 표 #1 L9 |
| 12 | 확정구분 | dcsnCdNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.dcsnCdNm} | - | 출력 · 표 #1 L9 |
| 13 | 확정구분 | dcsnCdId | 표시(조회) | - | - | - | ${cpicHrDspsVO.dcsnCdId} | - | 출력 · 표 #1 L9 |
| 14 | 확정구분 | dcsnSubCdNm | 표시(조회) | - | - | - | ${cpicHrDspsVO.dcsnSubCdNm} | - | 출력 · 표 #1 L9 |
| 15 | 징계내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L9 |
| 16 | 확정내용 | - | 표시(정적/스크립트) | - | - | - | - | - | 출력 · 표 #1 L9 |
| 17 | 제목 | hrDspsSj | 표시(조회) | - | - | 최대 500 byte | ${cpicHrDspsVO.hrDspsSj} | - | 출력 · 표 #1 L9 |
| 18 | 내용 | hrDspsCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpicHrDspsVO.hrDspsCn} | - | 출력 · 표 #1 L9 |
| 19 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 20 | resultId | resultId | hidden | - | - | - | ${cpicHrDspsVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/result/hrdsps/regist.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicHrDspsView.jsp:L70 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpic/result/hrdsps/modify.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicHrDspsView.jsp:L71 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpic/result/hrdsps/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpic/result/CpicHrDspsView.jsp:L73, cpic/result/CpicHrDspsView.jsp:L89 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicHrDspsVO.dscplSubCdId != 'CPW_019_000'}"> | 업무 상태(코드)에 따른 표시 분기 — cpicHrDspsVO.dscplSubCdId != 'CPW_019_000'(해당없음) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${cpicHrDspsVO.dcsnCdId != '' && cpicHrDspsVO.dcsnSubCdId != 'CPW_019_000'}"> | 업무 상태(코드)에 따른 표시 분기 — cpicHrDspsVO.dcsnCdId != '' && cpicHrDspsVO.dcsnSubCdId != 'CPW_019_000'(해당없음) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L68 |
| JSTL <c:if> | <c:if test="${!empty cpicHrDspsVO.hrDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpicHrDspsVO.hrDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L72 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cpicHrDspsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L59 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpicHrDspsVO.dscplAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L30 |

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
| CpicHrDspsRegist (/cpic/result/hrdsps/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicHrDspsRegist (/cpic/result/hrdsps/modify.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpic/result/hrdsps/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_09-001 | FN | 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_09-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/hrdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_09-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/hrdsps/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_09-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/result/hrdsps/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_09-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPI_080202_09-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_09-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/hrdsps/view.do, /file/fileList.do, /cpic/result/hrdsps/regist.do, /cpic/result/hrdsps/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_09-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPI_080202_09-009 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_09-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.10 [CPI_080202_10] 정보점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_10 / 정보점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicAdmDspsList.jsp (81 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CpicAdmDspsController.list → /cpic/result/admdsps/list.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_AdmDspsView('${r.resultId}','${r.admDspsSn}'); | cpic/result/CpicAdmDspsList.jsp:L11-L42 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicAdmDspsList.jsp:L7 |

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
| 1 | 추가 | click | 등록 화면 | 스크립트 처리(URL 참조) | /cpic/result/admdsps/regist.do / fn_AdmDspsRegist | 화면 내 처리 | cpic/result/CpicAdmDspsList.jsp:L7, cpic/result/CpicAdmDspsList.jsp:L46 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | 스크립트 처리(URL 참조) | /cpic/result/admdsps/view.do / fn_AdmDspsView | 화면 내 처리 | cpic/result/CpicAdmDspsList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicAdmDspsVO.pbtnFlag}"> | 조건부 표시 — cpicAdmDspsVO.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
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
| CpicAdmDspsRegist (/cpic/result/admdsps/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicAdmDspsView (/cpic/result/admdsps/view.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 목록 조회 (/cpic/result/admdsps/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_10-001 | FN | '표 #1' 목록에 번호, 처분부서, 지적사항, 재정처분, 처리기한, 제목 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_10-002 | FN | [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/admdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_10-003 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPI_080202_10-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_10-005 | DT | 화면에서 사용하는 서버 요청 4건(/cpic/result/admdsps/list.do, /cpic/result/admdsps/regist.do, /cpic/result/admdsps/view.do, /cpic/result/admdsps/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_10-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.11 [CPI_080202_11] 정보점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_11 / 정보점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicAdmDspsRegist.jsp (95 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpicAdmDspsController.regist → /cpic/result/admdsps/regist.do; CpicAdmDspsController.modify → /cpic/result/admdsps/modify.do |
| 호출 파라미터 | resultId, admDeptId, admDeptBgnde |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 | 항목 8개 · 필수 5개 | cpic/result/CpicAdmDspsRegist.jsp:L13-L63 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpic/result/CpicAdmDspsRegist.jsp:L58 |
| 버튼 영역 | 검색, 취소, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicAdmDspsRegist.jsp:L25-L66 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 처분부서 | admDeptNm | 표시(조회) | - | - | - | ${cpicAdmDspsVO.admDeptNm} | - | 출력 · 표 #1 L13 |
| 2 | 처분부서 | admDeptCd | 표시(조회) | - | - | - | ${cpicAdmDspsVO.admDeptCd} | - | 출력 · 표 #1 L13 |
| 3 | 지적사항 | admTyCdId | 선택(콤보) | Y | - | - | ${cpicAdmDspsVO.admTyCdId} | 공통코드 CPW_020(준법점검 행정처분 행정처분) | 입력 · 표 #1 L13 |
| 4 | 재정처분 | admFnancCdId | 선택(콤보) | Y | - | - | ${cpicAdmDspsVO.admFnancCdId} | 공통코드 CPW_021(준법점검 행정처분 재정처분) | 입력 · 표 #1 L13 |
| 5 | 처리기한 | admDe | 날짜 | Y | - | date | ${cpicAdmDspsVO.admDe} | - | 입력 · 표 #1 L13 |
| 6 | 처분금액 | admAmount | 텍스트 | N | - | 최대 15 byte | ${cpicAdmDspsVO.admAmount} | - | 입력 · 표 #1 L13 |
| 7 | 제목 | admDspsSj | 텍스트 | Y | - | 최대 500 byte | ${cpicAdmDspsVO.admDspsSj} | - | 입력 · 표 #1 L13 |
| 8 | 내용 | admDspsCn | 장문(textarea) | N | - | 최대 4000 byte | ${cpicAdmDspsVO.admDspsCn} | - | 입력 · 표 #1 L13 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 10 | resultId | resultId | hidden | - | - | - | ${cpicAdmDspsVO.resultId} | - | 화면 간 전달 값 · L10 |
| 11 | admDeptId | admDeptId | hidden | - | - | - | ${cpicAdmDspsVO.admDeptId} | - | 화면 간 전달 값 · L23 |
| 12 | admDeptBgnde | admDeptBgnde | hidden | - | - | - | ${cpicAdmDspsVO.admDeptBgnde} | - | 화면 간 전달 값 · L24 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cpic/result/CpicAdmDspsRegist.jsp:L25 |
| 2 | 취소 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_setFindDept() | 화면 내 처리 | cpic/result/CpicAdmDspsRegist.jsp:L26, cpic/result/CpicAdmDspsRegist.jsp:L74 |
| 3 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpic/result/admdsps/insert.do, /cpic/result/admdsps/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/result/CpicAdmDspsRegist.jsp:L66, cpic/result/CpicAdmDspsRegist.jsp:L86 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpicAdmDspsVO.admDspsSn}"> | 데이터 존재 여부에 따른 표시 — empty cpicAdmDspsVO.admDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${!empty cpicAdmDspsVO.admDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpicAdmDspsVO.admDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cpicAdmDspsVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 3건 (resultId, admDeptId, admDeptBgnde) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="admTyCdId" queryKey="selectCodeList" paramVal="CPW_020"> | 공통코드 CPW_020(준법점검 행정처분 행정처분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_020" /> + /api/codes/CPW_020 | L32 |
| 커스텀 태그 <ct:comm> | <ct:comm id="admFnancCdId" queryKey="selectCodeList" paramVal="CPW_021"> | 공통코드 CPW_021(준법점검 행정처분 재정처분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_021" /> + /api/codes/CPW_021 | L34 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L58 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpicAdmDspsVO" staticJavascript="false" xhtml="true" cdata | Commons Validator 클라이언트 검증 스크립트 생성(cpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | L3 |
| <fmt:formatNumber> | <fmt:formatNumber var="admAmountTemp" value="${cpicAdmDspsVO.admAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L43 |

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
| 등록 처리 (/cpic/result/admdsps/insert.do) | 처리 | resultId, admDeptId, admDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpic/result/admdsps/update.do) | 처리 | resultId, admDeptId, admDeptBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_11-001 | FN | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 처분부서, 지적사항, 재정처분, 처리기한, 제목). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_11-002 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_11-003 | FN | [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-2 |
| REQ-FN-CPI_080202_11-004 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/result/admdsps/insert.do, /cpic/result/admdsps/update.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_11-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_11-006 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/admdsps/regist.do, /cpic/result/admdsps/modify.do, /file/fileUpload.do, /cpic/result/admdsps/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_11-007 | BR | 필수 항목(지적사항, 재정처분, 처리기한, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPI_080202_11-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_11-009 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.12 [CPI_080202_12] 정보점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_12 / 정보점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpic/result/CpicAdmDspsView.jsp (87 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpicAdmDspsController.view → /cpic/result/admdsps/view.do |
| 호출 파라미터 | resultId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 | 항목 8개 | cpic/result/CpicAdmDspsView.jsp:L9-L49 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/result/CpicAdmDspsView.jsp:L43 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/result/CpicAdmDspsView.jsp:L54-L57 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 처분부서 | admDeptNm | 표시(조회) | - | - | - | ${cpicAdmDspsVO.admDeptNm} | - | 출력 · 표 #1 L9 |
| 2 | 처분부서 | admDeptCd | 표시(조회) | - | - | - | ${cpicAdmDspsVO.admDeptCd} | - | 출력 · 표 #1 L9 |
| 3 | 지적사항 | admTyCdNm | 표시(조회) | - | - | - | ${cpicAdmDspsVO.admTyCdNm} | - | 출력 · 표 #1 L9 |
| 4 | 재정처분 | admFnancCdNm | 표시(조회) | - | - | - | ${cpicAdmDspsVO.admFnancCdNm} | - | 출력 · 표 #1 L9 |
| 5 | 처리기한 | admDe | 표시(조회) | - | - | date | ${cpicAdmDspsVO.admDe} | - | 출력 · 표 #1 L9 |
| 6 | 처분금액 | admAmount | 표시(조회) | - | - | 최대 15 byte | ${cpicAdmDspsVO.admAmount} | - | 출력 · 표 #1 L9 |
| 7 | 제목 | admDspsSj | 표시(조회) | - | - | 최대 500 byte | ${cpicAdmDspsVO.admDspsSj} | - | 출력 · 표 #1 L9 |
| 8 | 내용 | admDspsCn | 장문(textarea) | - | - | 최대 4000 byte | ${cpicAdmDspsVO.admDspsCn} | - | 출력 · 표 #1 L9 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 10 | resultId | resultId | hidden | - | - | - | ${cpicAdmDspsVO.resultId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/result/admdsps/regist.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicAdmDspsView.jsp:L54 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cpic/result/admdsps/modify.do / goAction | 페이지 이동(새로고침) | cpic/result/CpicAdmDspsView.jsp:L55 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cpic/result/admdsps/ajaxDelete.do / fn_delete | 응답(JSON) 처리 후 화면 갱신 | cpic/result/CpicAdmDspsView.jsp:L57, cpic/result/CpicAdmDspsView.jsp:L73 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${ivo.pbtnFlag}"> | 조건부 표시 — ivo.pbtnFlag | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:if> | <c:if test="${!empty cpicAdmDspsVO.admDspsSn}"> | 데이터 존재 여부에 따른 표시 — !empty cpicAdmDspsVO.admDspsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L56 |
| <spring:message> | 다국어 메시지 키 12건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cpicAdmDspsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (resultId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L43 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <fmt:formatNumber> | <fmt:formatNumber value="${cpicAdmDspsVO.admAmount}" /> | 숫자/날짜 표시 형식 | Intl.NumberFormat / dayjs 포맷 유틸 | L30 |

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
| CpicAdmDspsRegist (/cpic/result/admdsps/regist.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicAdmDspsRegist (/cpic/result/admdsps/modify.do) | 이동 | resultId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cpic/result/admdsps/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId, pfileDelAt | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_12-001 | FN | 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_12-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/admdsps/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_12-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/admdsps/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_12-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/result/admdsps/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_12-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPI_080202_12-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_12-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/result/admdsps/view.do, /file/fileList.do, /cpic/result/admdsps/regist.do, /cpic/result/admdsps/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_12-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_12-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.13 [CPI_080202_13] 정보점검 결과 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_13 / 정보점검 결과 목록 |
| JSP 경로 | /WEB-INF/jsp/cpic/plan/CpicPlanList.jsp (98 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpicPlanController.list → /cpic/plan/list.do; CpicPlanController.list → /cpic/plan/search.do |
| 호출 파라미터 | planId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년도, 점검종류, 상태, 검색구분, 검색어, 조회 버튼 | 검색 조건 5개 · 조회 시 goAction/ajax 호출 | cpic/plan/CpicPlanList.jsp:L8-L41 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(7개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cpic/plan/CpicPlanList.jsp:L49-L86 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpic/plan/CpicPlanList.jsp:L87 |
| 버튼 영역 | 검색, 신규등록 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/plan/CpicPlanList.jsp:L36-L44 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년도 | srchYy | 텍스트 | N | - | - | ${cpicPlanVO.srchYy} | - | 검색 조건 · L11 |
| 2 | 점검종류 | srchPlanKndCdId | 선택(콤보) | N | 전체 | - | ${cpicPlanVO.srchPlanKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L16 |
| 3 | 상태 | srchPlanSttusCdId | 선택(콤보) | N | 전체 | - | ${cpicPlanVO.srchPlanSttusCdId} | 공통코드 CPW_015(준법점검 계획 상태) | 검색 조건 · L21 |
| 4 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cpicPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L26 |
| 5 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpicPlanVO.srchWrd} | - | 검색 조건 · L32 |
| 6 | 계획년월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L49 · 정렬키 PLAN_YM |
| 7 | 점검종류 | planKndCdNm | 출력(그리드) | - | - | - | ${list[].planKndCdNm} | - | 목록 표 #1 L49 · 정렬키 PLAN_KND_CD_NM |
| 8 | 점검기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L49 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 9 | 계획명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L49 · 정렬키 PLAN_SJ |
| 10 | 상태 | planSttusCdNm | 출력(그리드) | - | - | - | ${list[].planSttusCdNm} | - | 목록 표 #1 L49 · 정렬키 PLAN_STTUS_CD_ID |
| 11 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L49 · 정렬키 UPD_USER_NM |
| 12 | 등록일 | updDt | 출력(그리드) | - | - | - | ${list[].updDt} | - | 목록 표 #1 L49 · 정렬키 UPD_DT |
| 13 | planId | planId | hidden | - | - | - | ${cpicPlanVO.planId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cpic/plan/search.do / goAction | 페이지 새로고침(목록 재조회) | cpic/plan/CpicPlanList.jsp:L36 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/plan/regist.do / goAction | 페이지 이동(새로고침) | cpic/plan/CpicPlanList.jsp:L44 |
| 3 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cpic/plan/view.do / fn_view | 페이지 이동(새로고침) | cpic/plan/CpicPlanList.jsp:L49 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L74 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <form:form> | <form:form commandName="cpicPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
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
| CpicPlanRegist (/cpic/plan/regist.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicPlanView (/cpic/plan/view.do) | 이동 | planId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_13-001 | FN | 검색 조건(계획년도, 점검종류, 상태, 검색구분, 검색어)으로 정보점검 결과 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPI_080202_13-002 | FN | '검색 결과 총 n 건' 목록에 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록자, 등록일) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_13-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cpic/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_13-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_13-005 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_13-006 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPI_080202_13-007 | DT | 화면에서 사용하는 서버 요청 5건(/cpic/plan/list.do, /cpic/plan/search.do, /cpic/plan/regist.do, /goPagination.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_13-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.14 [CPI_080202_14] 정보점검 결과 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_14 / 정보점검 결과 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpic/plan/CpicPlanPopupList.jsp (93 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | CpicPlanController.popupList → /cpic/plan/popup/list.do; CpicPlanController.popupList → /cpic/plan/popup/search.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 계획년도, 점검종류, 검색구분, 검색어, 조회 버튼 | 검색 조건 4개 · 조회 시 goAction/ajax 호출 | cpic/plan/CpicPlanPopupList.jsp:L7-L32 |
| 목록 영역 — 검색 결과 총 n 건 | 그리드(6개 컬럼), 페이징 | 행 클릭: fn_view('${r.planId}'); | cpic/plan/CpicPlanPopupList.jsp:L33-L67 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cpic/plan/CpicPlanPopupList.jsp:L68 |
| 버튼 영역 | 검색 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/plan/CpicPlanPopupList.jsp:L26 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년도 | srchYy | 텍스트 | N | - | - | ${cpicPlanVO.srchYy} | - | 검색 조건 · L9 |
| 2 | 점검종류 | srchPlanKndCdId | 선택(콤보) | N | 전체 | - | ${cpicPlanVO.srchPlanKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 검색 조건 · L13 |
| 3 | 검색구분 | srchTy | 선택(콤보) | N | 계획명 | - | ${cpicPlanVO.srchTy} | 고정 옵션 | 검색 조건 · L18 |
| 4 | 검색어 | srchWrd | 텍스트 | N | - | - | ${cpicPlanVO.srchWrd} | - | 검색 조건 · L23 |
| 5 | 년.월 | planYm | 출력(그리드) | - | - | - | ${list[].planYm} | - | 목록 표 #1 L33 · 정렬키 PLAN_YM |
| 6 | 점검종류 | planKndCdNm | 출력(그리드) | - | - | - | ${list[].planKndCdNm} | - | 목록 표 #1 L33 · 정렬키 PLAN_KND_CD_NM |
| 7 | 점검기간 | planBgnde | 출력(그리드) | - | - | - | ${list[].planBgnde} | - | 목록 표 #1 L33 · 정렬키 PLAN_BGNDE, PLAN_ENDDE |
| 8 | 계획명 | planSj | 출력(그리드) | - | - | - | ${list[].planSj} | - | 목록 표 #1 L33 · 정렬키 PLAN_SJ |
| 9 | 등록자 | updUserNm | 출력(그리드) | - | - | - | ${list[].updUserNm} | - | 목록 표 #1 L33 · 정렬키 UPD_USER_NM |
| 10 | 결과보고여부 | reportAt | 출력(그리드) | - | - | - | ${list[].reportAt} | - | 목록 표 #1 L33 · 정렬키 REPORT_AT |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 팝업 목록 조회 | form submit(POST) | /cpic/plan/popup/search.do / goAction | 페이지 새로고침(목록 재조회) | cpic/plan/CpicPlanPopupList.jsp:L26 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 비동기 상세 조회 | Ajax POST(동기, JSON) | /cpic/plan/ajaxView.do / fn_view | 부모창 콜백 후 닫기 | cpic/plan/CpicPlanPopupList.jsp:L33 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L56 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |
| <form:form> | <form:form commandName="cpicPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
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
| 비동기 상세 조회 (/cpic/plan/ajaxView.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |
| 부모 화면(opener) | 콜백 | 선택 데이터 | opener.fn_setPlanInfo | React: onSelect 콜백 prop |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_14-001 | FN | 검색 조건(계획년도, 점검종류, 검색구분, 검색어)으로 정보점검 결과 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPI_080202_14-002 | FN | '검색 결과 총 n 건' 목록에 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고여부 컬럼을 표시해야 한다 (정렬: 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고여부) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_14-003 | FN | [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpic/plan/popup/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_14-004 | FN | 목록 행 선택 시 '비동기 상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPI_080202_14-005 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-UI-CPI_080202_14-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPI_080202_14-007 | DT | 화면에서 사용하는 서버 요청 4건(/cpic/plan/popup/list.do, /cpic/plan/popup/search.do, /goPagination.do, /cpic/plan/ajaxView.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPI_080202_14-008 | SC | 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.15 [CPI_080202_15] 정보점검 결과 팝업

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_15 / 정보점검 결과 팝업 |
| JSP 경로 | /WEB-INF/jsp/cpic/plan/CpicPlanPopupView.jsp (52 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpicPlanController.popupView → /cpic/plan/popup/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 팝업 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 | 항목 7개 | cpic/plan/CpicPlanPopupView.jsp:L8-L47 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/plan/CpicPlanPopupView.jsp:L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | planYm | 표시(조회) | - | - | - | ${cpicPlanVO.planYm} | - | 출력 · 표 #1 L8 |
| 2 | 점검종류 | planKndCdNm | 표시(조회) | - | - | - | ${cpicPlanVO.planKndCdNm} | - | 출력 · 표 #1 L8 |
| 3 | 점검기간 / 일수 | planBgnde | 표시(조회) | - | - | date | ${cpicPlanVO.planBgnde} | - | 출력 · 표 #1 L8 |
| 4 | 점검기간 / 일수 | planEndde | 표시(조회) | - | - | date | ${cpicPlanVO.planEndde} | - | 출력 · 표 #1 L8 |
| 5 | 점검기간 / 일수 | planDaycnt | 표시(조회) | - | - | - | ${cpicPlanVO.planDaycnt} | - | 출력 · 표 #1 L8 |
| 6 | 점검인원 | planNmpr | 표시(조회) | - | - | - | ${cpicPlanVO.planNmpr} | - | 출력 · 표 #1 L8 |
| 7 | 계획명 | planSj | 표시(조회) | - | - | 최대 500 byte | ${cpicPlanVO.planSj} | - | 출력 · 표 #1 L8 |
| 8 | 내용 | planCn | 장문(textarea) | - | - | - | ${cpicPlanVO.planCn} | - | 출력 · 표 #1 L8 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

_해당 없음_ — 버튼·이벤트 없음(조회 전용 조각 또는 정적 화면)

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cpicPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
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
| REQ-FN-CPI_080202_15-001 | FN | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-UI-CPI_080202_15-002 | UI | 팝업(window.open)을 모달 컴포넌트로 전환하고, 선택·저장 결과는 콜백 prop으로 부모 화면에 전달한다. | 개선 | 상 | ①, ⑦ |
| REQ-DT-CPI_080202_15-003 | DT | 화면에서 사용하는 서버 요청 2건(/cpic/plan/popup/view.do, /file/fileList.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-FN-CPI_080202_15-004 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.16 [CPI_080202_16] 정보점검 결과 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_16 / 정보점검 결과 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cpic/plan/CpicPlanRegist.jsp (140 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CpicPlanController.regist → /cpic/plan/regist.do; CpicPlanController.modify → /cpic/plan/modify.do |
| 호출 파라미터 | planSttusCdId |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 | 항목 7개 · 필수 4개 | cpic/plan/CpicPlanRegist.jsp:L14-L63 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cpic/plan/CpicPlanRegist.jsp:L57 |
| 버튼 영역 | 목록, 임시저장, 확정 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/plan/CpicPlanRegist.jsp:L69-L71 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | planYm | 텍스트 | Y | - | - | ${cpicPlanVO.planYm} | - | 입력 · 표 #1 L14 |
| 2 | 점검종류 | planKndCdId | 선택(콤보) | Y | - | - | ${cpicPlanVO.planKndCdId} | 공통코드 CPW_014(준법점검 점검 종류) | 입력 · 표 #1 L14 |
| 3 | 점검기간 / 일수 | planBgnde | 날짜 | Y | - | date | ${cpicPlanVO.planBgnde} | - | 입력 · 표 #1 L14 |
| 4 | 점검기간 / 일수 | planEndde | 날짜 | Y | - | date | ${cpicPlanVO.planEndde} | - | 입력 · 표 #1 L14 |
| 5 | 점검기간 / 일수 | planDaycnt | 텍스트 | Y | - | - | ${cpicPlanVO.planDaycnt} | - | 입력 · 표 #1 L14 |
| 6 | 점검인원 | planNmpr | 텍스트 | N | - | - | ${cpicPlanVO.planNmpr} | - | 입력 · 표 #1 L14 |
| 7 | 계획명 | planSj | 텍스트 | Y | - | 최대 500 byte | ${cpicPlanVO.planSj} | - | 입력 · 표 #1 L14 |
| 8 | 내용 | planCn | 장문(textarea) | N | - | - | ${cpicPlanVO.planCn} | - | 입력 · 표 #1 L14 |
| 9 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L14 |
| 10 | planSttusCdId | planSttusCdId | hidden | - | - | - | ${cpicPlanVO.planSttusCdId} | - | 화면 간 전달 값 · L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cpic/plan/list.do / goAction | 페이지 새로고침(목록 재조회) | cpic/plan/CpicPlanRegist.jsp:L69 |
| 2 | 임시저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpic/plan/insert.do, /cpic/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/plan/CpicPlanRegist.jsp:L70, cpic/plan/CpicPlanRegist.jsp:L112 |
| 3 | 확정 | click | 등록 처리, 수정 처리 | form submit(POST) | /cpic/plan/insert.do, /cpic/plan/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/plan/CpicPlanRegist.jsp:L71, cpic/plan/CpicPlanRegist.jsp:L112 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cpicPlanVO.planId}"> | 데이터 존재 여부에 따른 표시 — empty cpicPlanVO.planId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L9 |
| JSTL <c:if> | <c:if test="${registFlag != 'insert'}"> | 조건부 표시 — registFlag != 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L26 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L9 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${ sdate.substring(0,7) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L25 |
| JSTL <c:set> | <c:set var="planYmTemp" value="${cpicPlanVO.planYm}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L27 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L23 |
| <form:form> | <form:form commandName="cpicPlanVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L7 |
| <form:hidden> | hidden 필드 1건 (planSttusCdId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L11 |
| 커스텀 태그 <ct:comm> | <ct:comm id="planKndCdId" queryKey="selectCodeList" paramVal="CPW_014"> | 공통코드 CPW_014(준법점검 점검 종류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_014" /> + /api/codes/CPW_014 | L32 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L57 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cpicPlanVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cpicPlanVO) | Zod 스키마 + 서버 @Valid | L4 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L69 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L57 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L116 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L128 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L29 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L78 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L40 |

화면 스크립트 함수: `calDaycnt()` L100, `fn_save()` L112

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CpicPlanList (/cpic/plan/list.do) | 이동 | planSttusCdId | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cpic/plan/insert.do) | 처리 | planSttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cpic/plan/update.do) | 처리 | planSttusCdId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_16-001 | FN | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획년월, 점검종류, 점검기간 / 일수, 계획명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_16-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/plan/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_16-003 | FN | [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/plan/insert.do, /cpic/plan/update.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_16-004 | FN | [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/plan/insert.do, /cpic/plan/update.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPI_080202_16-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_16-006 | DT | 화면에서 사용하는 서버 요청 6건(/cpic/plan/regist.do, /cpic/plan/modify.do, /file/fileUpload.do, /cpic/plan/list.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_16-007 | BR | 필수 항목(계획년월, 점검종류, 점검기간 / 일수, 계획명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPI_080202_16-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_16-009 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.17 [CPI_080202_17] 정보점검 결과 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPI_080202_17 / 정보점검 결과 상세 |
| JSP 경로 | /WEB-INF/jsp/cpic/plan/CpicPlanView.jsp (59 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CpicPlanController.view → /cpic/plan/view.do |
| 호출 파라미터 | - |
| 화면 목적 | 현업(집행)부서 담당자가 정보점검 결과 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 | 항목 7개 | cpic/plan/CpicPlanView.jsp:L8-L46 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cpic/plan/CpicPlanView.jsp:L41 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cpic/plan/CpicPlanView.jsp:L50-L54 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 계획년월 | planYm | 표시(조회) | - | - | - | ${cpicPlanVO.planYm} | - | 출력 · 표 #1 L8 |
| 2 | 점검종류 | planKndCdNm | 표시(조회) | - | - | - | ${cpicPlanVO.planKndCdNm} | - | 출력 · 표 #1 L8 |
| 3 | 점검기간 / 일수 | planBgnde | 표시(조회) | - | - | date | ${cpicPlanVO.planBgnde} | - | 출력 · 표 #1 L8 |
| 4 | 점검기간 / 일수 | planEndde | 표시(조회) | - | - | date | ${cpicPlanVO.planEndde} | - | 출력 · 표 #1 L8 |
| 5 | 점검기간 / 일수 | planDaycnt | 표시(조회) | - | - | - | ${cpicPlanVO.planDaycnt} | - | 출력 · 표 #1 L8 |
| 6 | 점검인원 | planNmpr | 표시(조회) | - | - | - | ${cpicPlanVO.planNmpr} | - | 출력 · 표 #1 L8 |
| 7 | 계획명 | planSj | 표시(조회) | - | - | 최대 500 byte | ${cpicPlanVO.planSj} | - | 출력 · 표 #1 L8 |
| 8 | 내용 | planCn | 장문(textarea) | - | - | - | ${cpicPlanVO.planCn} | - | 출력 · 표 #1 L8 |
| 9 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cpic/plan/search.do / goSrchList | 화면 내 처리 | cpic/plan/CpicPlanView.jsp:L50 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cpic/plan/regist.do / goAction | 페이지 이동(새로고침) | cpic/plan/CpicPlanView.jsp:L51 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cpic/plan/modify.do / goAction | 페이지 이동(새로고침) | cpic/plan/CpicPlanView.jsp:L53 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cpic/plan/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cpic/plan/CpicPlanView.jsp:L54 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cpicPlanVO.planSttusCdId != 'CPW_015_002' && cpicPlanVO.resultCnt == 0}"> | 업무 상태(코드)에 따른 표시 분기 — cpicPlanVO.planSttusCdId != 'CPW_015_002'(완료) && cpicPlanVO.resultCnt == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| <spring:message> | 다국어 메시지 키 13건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L16 |
| <form:form> | <form:form commandName="cpicPlanVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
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
| CpicPlanList (/cpic/plan/search.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicPlanRegist (/cpic/plan/regist.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| CpicPlanRegist (/cpic/plan/modify.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cpic/plan/delete.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPI_080202_17-001 | FN | 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPI_080202_17-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/plan/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPI_080202_17-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/plan/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPI_080202_17-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/plan/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPI_080202_17-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpic/plan/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPI_080202_17-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPI_080202_17-007 | DT | 화면에서 사용하는 서버 요청 6건(/cpic/plan/view.do, /file/fileList.do, /cpic/plan/search.do, /cpic/plan/regist.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPI_080202_17-008 | BR | 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 유지 | 상 | ⑤, 6.1 |
| REQ-SC-CPI_080202_17-009 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPI_080202_17-010 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPI_080202_01 | /cpic/result/list.do | POST | 화면 진입(GET/POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpicResultList | CpicResultController.list | 목록 조회 |
| 2 | CPI_080202_01 | /cpic/result/search.do | POST | 화면 진입(GET/POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpicResultList | CpicResultController.list | 목록 조회 |
| 3 | CPI_080202_01 | /cpic/result/regist.do | POST | form submit(POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpicResultRegist | CpicResultController.regist (GenericController) | 등록 화면 |
| 4 | CPI_080202_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 5 | CPI_080202_01 | /cpic/result/view.do | POST | form submit(POST) | srchYy, srchResultKndCdId, srchResultSttusCdId, srchTy, srchWrd | ModelAndView → CpicResultView | CpicResultController.view (GenericController) | 상세 조회 |
| 6 | CPI_080202_02 | /cpic/result/regist.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicResultRegist | CpicResultController.regist (GenericController) | 등록 화면 |
| 7 | CPI_080202_02 | /cpic/result/modify.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicResultRegist | CpicResultController.modify (GenericController) | 수정 화면 |
| 8 | CPI_080202_02 | /sanctn/incSanctnLine.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 9 | CPI_080202_02 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 10 | CPI_080202_02 | /cpic/result/list.do | POST | form submit(POST) | - | ModelAndView → CpicResultList | CpicResultController.list | 목록 조회 |
| 11 | CPI_080202_02 | /cpic/result/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpicResultController.delete (GenericController) | 삭제 처리 |
| 12 | CPI_080202_02 | /cpic/result/admdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpicAdmDspsController.list | 목록 조회 |
| 13 | CPI_080202_02 | /cpic/result/hrdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpicHrDspsController.list | 목록 조회 |
| 14 | CPI_080202_02 | /cpic/result/pntt/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpicPnttController.list | 목록 조회 |
| 15 | CPI_080202_02 | /cpic/plan/popup/list.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicPlanPopupList | CpicPlanController.popupList | 팝업 목록 조회 |
| 16 | CPI_080202_02 | /cpic/result/insert.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpicResultController.insert (GenericController) | 등록 처리 |
| 17 | CPI_080202_02 | /cpic/result/update.do | POST | form submit(POST) | - | 리다이렉트(PRG) | CpicResultController.update (GenericController) | 수정 처리 |
| 18 | CPI_080202_03 | /cpic/result/view.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicResultView | CpicResultController.view (GenericController) | 상세 조회 |
| 19 | CPI_080202_03 | /sanctn/incSanctn.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | SanctnController.incSanctn | 처리(incSanctn) |
| 20 | CPI_080202_03 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 21 | CPI_080202_03 | /cpic/result/search.do | POST | 스크립트 처리 | - | ModelAndView → CpicResultList | CpicResultController.list | 목록 조회 |
| 22 | CPI_080202_03 | /cpic/result/regist.do | POST | form submit(POST) | - | ModelAndView → CpicResultRegist | CpicResultController.regist (GenericController) | 등록 화면 |
| 23 | CPI_080202_03 | /cpic/result/modify.do | POST | form submit(POST) | - | ModelAndView → CpicResultRegist | CpicResultController.modify (GenericController) | 수정 화면 |
| 24 | CPI_080202_03 | /cpic/result/delete.do | POST | confirm 후 form submit(POST) | - | 리다이렉트(PRG) | CpicResultController.delete (GenericController) | 삭제 처리 |
| 25 | CPI_080202_03 | /cpic/result/admdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpicAdmDspsController.list | 목록 조회 |
| 26 | CPI_080202_03 | /cpic/result/hrdsps/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpicHrDspsController.list | 목록 조회 |
| 27 | CPI_080202_03 | /cpic/result/pntt/list.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CpicPnttController.list | 목록 조회 |
| 28 | CPI_080202_03 | /cpic/plan/popup/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicPlanPopupView | CpicPlanController.popupView | 팝업 상세 조회 |
| 29 | CPI_080202_04 | /cpic/result/pntt/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicPnttList | CpicPnttController.list | 목록 조회 |
| 30 | CPI_080202_04 | /cpic/result/pntt/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicPnttRegist | CpicPnttController.regist | 등록 화면 |
| 31 | CPI_080202_04 | /cpic/result/pntt/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicPnttView | CpicPnttController.view | 상세 조회 |
| 32 | CPI_080202_04 | /cpic/result/pntt/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicPnttController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 33 | CPI_080202_05 | /cpic/result/pntt/regist.do | POST | 화면 진입(GET/POST) | jobSeCdId, pnttSj, pnttCn, unityId | ModelAndView → CpicPnttRegist | CpicPnttController.regist | 등록 화면 |
| 34 | CPI_080202_05 | /cpic/result/pntt/modify.do | POST | 화면 진입(GET/POST) | jobSeCdId, pnttSj, pnttCn, unityId | ModelAndView → CpicPnttRegist | CpicPnttController.modify | 수정 화면 |
| 35 | CPI_080202_05 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 36 | CPI_080202_05 | /cpic/result/pntt/insert.do | POST | form submit(POST) | jobSeCdId, pnttSj, pnttCn, unityId | 리다이렉트(PRG) | CpicPnttController.insert (GenericController) | 등록 처리 |
| 37 | CPI_080202_05 | /cpic/result/pntt/update.do | POST | form submit(POST) | jobSeCdId, pnttSj, pnttCn, unityId | 리다이렉트(PRG) | CpicPnttController.update (GenericController) | 수정 처리 |
| 38 | CPI_080202_06 | /cpic/result/pntt/view.do | POST | 화면 진입(GET/POST) | jobSeCdNm, pnttSj, pnttCn, unityId | ModelAndView → CpicPnttView | CpicPnttController.view | 상세 조회 |
| 39 | CPI_080202_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 40 | CPI_080202_06 | /cpic/result/pntt/regist.do | POST | form submit(POST) | jobSeCdNm, pnttSj, pnttCn, unityId | ModelAndView → CpicPnttRegist | CpicPnttController.regist | 등록 화면 |
| 41 | CPI_080202_06 | /cpic/result/pntt/modify.do | POST | form submit(POST) | jobSeCdNm, pnttSj, pnttCn, unityId | ModelAndView → CpicPnttRegist | CpicPnttController.modify | 수정 화면 |
| 42 | CPI_080202_06 | /cpic/result/pntt/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicPnttController.ajaxDelete (GenericController) | 비동기 삭제 |
| 43 | CPI_080202_07 | /cpic/result/hrdsps/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicHrDspsList | CpicHrDspsController.list | 목록 조회 |
| 44 | CPI_080202_07 | /cpic/result/hrdsps/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicHrDspsRegist | CpicHrDspsController.regist | 등록 화면 |
| 45 | CPI_080202_07 | /cpic/result/hrdsps/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicHrDspsView | CpicHrDspsController.view | 상세 조회 |
| 46 | CPI_080202_07 | /cpic/result/hrdsps/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicHrDspsController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 47 | CPI_080202_08 | /cpic/result/hrdsps/regist.do | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | ModelAndView → CpicHrDspsRegist | CpicHrDspsController.regist | 등록 화면 |
| 48 | CPI_080202_08 | /cpic/result/hrdsps/modify.do | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | ModelAndView → CpicHrDspsRegist | CpicHrDspsController.modify | 수정 화면 |
| 49 | CPI_080202_08 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 50 | CPI_080202_08 | /cpic/result/hrdsps/insert.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | 리다이렉트(PRG) | CpicHrDspsController.insert (GenericController) | 등록 처리 |
| 51 | CPI_080202_08 | /cpic/result/hrdsps/update.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 7 | 리다이렉트(PRG) | CpicHrDspsController.update (GenericController) | 수정 처리 |
| 52 | CPI_080202_09 | /cpic/result/hrdsps/view.do | POST | 화면 진입(GET/POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpicHrDspsView | CpicHrDspsController.view | 상세 조회 |
| 53 | CPI_080202_09 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 54 | CPI_080202_09 | /cpic/result/hrdsps/regist.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpicHrDspsRegist | CpicHrDspsController.regist | 등록 화면 |
| 55 | CPI_080202_09 | /cpic/result/hrdsps/modify.do | POST | form submit(POST) | hrUserNm, hrUserCd, hrDeptNm, hrDeptCd, dscplDe, dcsnDe, dscplAmount, dcsnAmount 외 9 | ModelAndView → CpicHrDspsRegist | CpicHrDspsController.modify | 수정 화면 |
| 56 | CPI_080202_09 | /cpic/result/hrdsps/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicHrDspsController.ajaxDelete (GenericController) | 비동기 삭제 |
| 57 | CPI_080202_10 | /cpic/result/admdsps/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CpicAdmDspsList | CpicAdmDspsController.list | 목록 조회 |
| 58 | CPI_080202_10 | /cpic/result/admdsps/regist.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicAdmDspsRegist | CpicAdmDspsController.regist | 등록 화면 |
| 59 | CPI_080202_10 | /cpic/result/admdsps/view.do | POST | 스크립트 처리(URL 참조) | - | ModelAndView → CpicAdmDspsView | CpicAdmDspsController.view | 상세 조회 |
| 60 | CPI_080202_10 | /cpic/result/admdsps/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicAdmDspsController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 61 | CPI_080202_11 | /cpic/result/admdsps/regist.do | POST | 화면 진입(GET/POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpicAdmDspsRegist | CpicAdmDspsController.regist | 등록 화면 |
| 62 | CPI_080202_11 | /cpic/result/admdsps/modify.do | POST | 화면 진입(GET/POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpicAdmDspsRegist | CpicAdmDspsController.modify | 수정 화면 |
| 63 | CPI_080202_11 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 64 | CPI_080202_11 | /cpic/result/admdsps/insert.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | 리다이렉트(PRG) | CpicAdmDspsController.insert (GenericController) | 등록 처리 |
| 65 | CPI_080202_11 | /cpic/result/admdsps/update.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdId, admFnancCdId, admDe, admAmount, admDspsSj, admDspsCn 외 1 | 리다이렉트(PRG) | CpicAdmDspsController.update (GenericController) | 수정 처리 |
| 66 | CPI_080202_12 | /cpic/result/admdsps/view.do | POST | 화면 진입(GET/POST) | admDeptNm, admDeptCd, admTyCdNm, admFnancCdNm, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpicAdmDspsView | CpicAdmDspsController.view | 상세 조회 |
| 67 | CPI_080202_12 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 68 | CPI_080202_12 | /cpic/result/admdsps/regist.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdNm, admFnancCdNm, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpicAdmDspsRegist | CpicAdmDspsController.regist | 등록 화면 |
| 69 | CPI_080202_12 | /cpic/result/admdsps/modify.do | POST | form submit(POST) | admDeptNm, admDeptCd, admTyCdNm, admFnancCdNm, admDe, admAmount, admDspsSj, admDspsCn 외 1 | ModelAndView → CpicAdmDspsRegist | CpicAdmDspsController.modify | 수정 화면 |
| 70 | CPI_080202_12 | /cpic/result/admdsps/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicAdmDspsController.ajaxDelete (GenericController) | 비동기 삭제 |
| 71 | CPI_080202_13 | /cpic/plan/list.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpicPlanList | CpicPlanController.list | 목록 조회 |
| 72 | CPI_080202_13 | /cpic/plan/search.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpicPlanList | CpicPlanController.list | 목록 조회 |
| 73 | CPI_080202_13 | /cpic/plan/regist.do | POST | form submit(POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpicPlanRegist | CpicPlanController.regist (GenericController) | 등록 화면 |
| 74 | CPI_080202_13 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 75 | CPI_080202_13 | /cpic/plan/view.do | POST | form submit(POST) | srchYy, srchPlanKndCdId, srchPlanSttusCdId, srchTy, srchWrd | ModelAndView → CpicPlanView | CpicPlanController.view (GenericController) | 상세 조회 |
| 76 | CPI_080202_14 | /cpic/plan/popup/list.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchTy, srchWrd | ModelAndView → CpicPlanPopupList | CpicPlanController.popupList | 팝업 목록 조회 |
| 77 | CPI_080202_14 | /cpic/plan/popup/search.do | POST | 화면 진입(GET/POST) | srchYy, srchPlanKndCdId, srchTy, srchWrd | ModelAndView → CpicPlanPopupList | CpicPlanController.popupList | 팝업 목록 조회 |
| 78 | CPI_080202_14 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 79 | CPI_080202_14 | /cpic/plan/ajaxView.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CpicPlanController.ajaxView (GenericController) | 비동기 상세 조회 |
| 80 | CPI_080202_15 | /cpic/plan/popup/view.do | POST | 화면 진입(GET/POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanPopupView | CpicPlanController.popupView | 팝업 상세 조회 |
| 81 | CPI_080202_15 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 82 | CPI_080202_16 | /cpic/plan/regist.do | POST | 화면 진입(GET/POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanRegist | CpicPlanController.regist (GenericController) | 등록 화면 |
| 83 | CPI_080202_16 | /cpic/plan/modify.do | POST | 화면 진입(GET/POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanRegist | CpicPlanController.modify (GenericController) | 수정 화면 |
| 84 | CPI_080202_16 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 85 | CPI_080202_16 | /cpic/plan/list.do | POST | form submit(POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanList | CpicPlanController.list | 목록 조회 |
| 86 | CPI_080202_16 | /cpic/plan/insert.do | POST | form submit(POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | 리다이렉트(PRG) | CpicPlanController.insert (GenericController) | 등록 처리 |
| 87 | CPI_080202_16 | /cpic/plan/update.do | POST | form submit(POST) | planYm, planKndCdId, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | 리다이렉트(PRG) | CpicPlanController.update (GenericController) | 수정 처리 |
| 88 | CPI_080202_17 | /cpic/plan/view.do | POST | 화면 진입(GET/POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanView | CpicPlanController.view (GenericController) | 상세 조회 |
| 89 | CPI_080202_17 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 90 | CPI_080202_17 | /cpic/plan/search.do | POST | 스크립트 처리 | - | ModelAndView → CpicPlanList | CpicPlanController.list | 목록 조회 |
| 91 | CPI_080202_17 | /cpic/plan/regist.do | POST | form submit(POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanRegist | CpicPlanController.regist (GenericController) | 등록 화면 |
| 92 | CPI_080202_17 | /cpic/plan/modify.do | POST | form submit(POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | ModelAndView → CpicPlanRegist | CpicPlanController.modify (GenericController) | 수정 화면 |
| 93 | CPI_080202_17 | /cpic/plan/delete.do | POST | confirm 후 form submit(POST) | planYm, planKndCdNm, planBgnde, planEndde, planDaycnt, planNmpr, planSj, planCn 외 1 | 리다이렉트(PRG) | CpicPlanController.delete (GenericController) | 삭제 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPI_080202_01 | list | /api/cpic/result | GET | ?srchYy&srchResultKndCdId&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [resultYm, resultKndCdNm, resultBgnde, resultSj, resultDspsCnt, resultHrCnt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPI_080202_01 | /cpic/result/regist.do | /api/cpic/result/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_01 | /cpic/result/view.do | /api/cpic/result/{resultId} | GET | path: resultId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_02 | cpicResultVO | /api/cpic/result/new | GET | - | { cpicResultVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_02 | /cpic/result/list.do | /api/cpic/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_02 | /cpic/result/delete.do | /api/cpic/result/{resultSttusCdId} | DELETE | path: resultSttusCdId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_02 | /cpic/plan/popup/list.do | /api/cpic/plan/popup | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_03 | cpicResultVO | /api/cpic/result/{chckDeptIdArr} | GET | path: chckDeptIdArr | { cpicResultVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_03 | /cpic/result/search.do | /api/cpic/result | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_03 | /cpic/result/regist.do | /api/cpic/result/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_03 | /cpic/plan/popup/view.do | /api/cpic/plan/popup/{chckDeptIdArr} | GET | path: chckDeptIdArr | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_04 | plist | /api/cpic/result/pntt | GET | - | { items: [jobSeCdNm, pnttSj, updUserNm], total } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_04 | /cpic/result/pntt/regist.do | /api/cpic/result/pntt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_04 | /cpic/result/pntt/view.do | /api/cpic/result/pntt/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_05 | cpicPnttVO | /api/cpic/result/pntt/new | GET | - | { cpicPnttVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_05 | /cpic/result/pntt/insert.do | /api/cpic/result/pntt | POST | body: CpicPnttVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_05 | /cpic/result/pntt/update.do | /api/cpic/result/pntt/{resultId} | PUT | body: CpicPnttVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_06 | cpicPnttVO | /api/cpic/result/pntt/{resultId} | GET | path: resultId | { cpicPnttVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_06 | /cpic/result/pntt/regist.do | /api/cpic/result/pntt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_07 | plist | /api/cpic/result/hrdsps | GET | - | { items: [dscplDe, hrUserNm, hrDeptNm, dscplCdNm, hrDspsSj], total } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_07 | /cpic/result/hrdsps/regist.do | /api/cpic/result/hrdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_07 | /cpic/result/hrdsps/view.do | /api/cpic/result/hrdsps/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_08 | cpicHrDspsVO | /api/cpic/result/hrdsps/new | GET | - | { cpicHrDspsVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_08 | /cpic/result/hrdsps/insert.do | /api/cpic/result/hrdsps | POST | body: CpicHrDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_08 | /cpic/result/hrdsps/update.do | /api/cpic/result/hrdsps/{resultId} | PUT | body: CpicHrDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_09 | cpicHrDspsVO | /api/cpic/result/hrdsps/{resultId} | GET | path: resultId | { cpicHrDspsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_09 | /cpic/result/hrdsps/regist.do | /api/cpic/result/hrdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_10 | plist | /api/cpic/result/admdsps | GET | - | { items: [admDeptNm, admTyCdNm, admFnancCdNm, admDe, admDspsSj], total } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_10 | /cpic/result/admdsps/regist.do | /api/cpic/result/admdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_10 | /cpic/result/admdsps/view.do | /api/cpic/result/admdsps/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_11 | cpicAdmDspsVO | /api/cpic/result/admdsps/new | GET | - | { cpicAdmDspsVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_11 | /cpic/result/admdsps/insert.do | /api/cpic/result/admdsps | POST | body: CpicAdmDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_11 | /cpic/result/admdsps/update.do | /api/cpic/result/admdsps/{resultId} | PUT | body: CpicAdmDspsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_12 | cpicAdmDspsVO | /api/cpic/result/admdsps/{resultId} | GET | path: resultId | { cpicAdmDspsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_12 | /cpic/result/admdsps/regist.do | /api/cpic/result/admdsps/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_13 | list | /api/cpic/plan | GET | ?srchYy&srchPlanKndCdId&srchPlanSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planKndCdNm, planBgnde, planSj, planSttusCdNm, updUserNm], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPI_080202_13 | /cpic/plan/regist.do | /api/cpic/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_13 | /cpic/plan/view.do | /api/cpic/plan/{planId} | GET | path: planId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_14 | list | /api/cpic/plan/popup | GET | ?srchYy&srchPlanKndCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planKndCdNm, planBgnde, planSj, updUserNm, reportAt], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPI_080202_14 | /cpic/plan/ajaxView.do | /api/cpic/plan/{id} | GET | path: id | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_15 | cpicPlanVO | /api/cpic/plan/popup/{id} | GET | path: id | { cpicPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_16 | cpicPlanVO | /api/cpic/plan/new | GET | - | { cpicPlanVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_16 | /cpic/plan/list.do | /api/cpic/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_16 | /cpic/plan/update.do | /api/cpic/plan/{planSttusCdId} | PUT | body: CpicPlanVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_17 | cpicPlanVO | /api/cpic/plan/{id} | GET | path: id | { cpicPlanVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_17 | /cpic/plan/search.do | /api/cpic/plan | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPI_080202_17 | /cpic/plan/regist.do | /api/cpic/plan/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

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
| CPI_080202_02 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPI_080202_03 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPI_080202_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPI_080202_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPI_080202_08 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPI_080202_09 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPI_080202_11 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPI_080202_12 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPI_080202_15 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPI_080202_16 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPI_080202_17 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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
| TB_CPIC_PLAN | 정보보호 수시점검 계획 | C, R, U, D | 01, 02, 03, 13, 14, 15, 16, 17 |
| TB_CPIC_PLAN_DOC_MAPNG | 정보보호 수시점검 계획 관련문서 매핑 | C, R, D | 13, 14, 15, 16, 17 |
| TB_CPIC_RESULT | 정보보호 수시점검 결과 | C, R, U, D | 01, 02, 03, 13, 14, 15, 16, 17 |
| TB_CPIC_RESULT_ADM_DSPS | 정보보호 수시점검 결과 행정처분 | C, R, U, D | 01, 02, 03, 10, 11, 12 |
| TB_CPIC_RESULT_DEPT | 정보보호 수시점검 결과 점검부서 | C, R, D | 01, 02, 03 |
| TB_CPIC_RESULT_DOC_MAPNG | 정보보호 수시점검 결과 관련문서 매핑 | C, R, D | 01, 02, 03 |
| TB_CPIC_RESULT_HR_DSPS | 정보보호 수시점검 결과 인사처분 | C, R, U, D | 01, 02, 03, 07, 08, 09 |
| TB_CPIC_RESULT_PNTT | 정보보호 수시점검 결과 지적사항 | C, R, U, D | 01, 02, 03, 04, 05, 06 |
| TB_CPIC_RESULT_USER | 정보보호 수시점검 결과 점검인 | C, R, D | 01, 02, 03 |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPI_080202_01 | CpicResultController | CpicResultServiceImpl | CpicResultMapper | cpic/result/CpicResultMapper.xml |
| CPI_080202_01 | CpicResultController | CpicResultServiceImpl | CpicHrDspsMapper | cpic/result/CpicHrDspsMapper.xml |
| CPI_080202_01 | CpicResultController | CpicResultServiceImpl | CpicAdmDspsMapper | cpic/result/CpicAdmDspsMapper.xml |
| CPI_080202_02 | CpicResultController | CpicResultServiceImpl | CpicResultMapper | cpic/result/CpicResultMapper.xml |
| CPI_080202_02 | CpicResultController | CpicResultServiceImpl | CpicHrDspsMapper | cpic/result/CpicHrDspsMapper.xml |
| CPI_080202_02 | CpicResultController | CpicResultServiceImpl | CpicAdmDspsMapper | cpic/result/CpicAdmDspsMapper.xml |
| CPI_080202_03 | CpicResultController | CpicResultServiceImpl | CpicResultMapper | cpic/result/CpicResultMapper.xml |
| CPI_080202_03 | CpicResultController | CpicResultServiceImpl | CpicHrDspsMapper | cpic/result/CpicHrDspsMapper.xml |
| CPI_080202_03 | CpicResultController | CpicResultServiceImpl | CpicAdmDspsMapper | cpic/result/CpicAdmDspsMapper.xml |
| CPI_080202_04 | CpicPnttController | CpicPnttServiceImpl | CpicPnttMapper | cpic/result/CpicPnttMapper.xml |
| CPI_080202_05 | CpicPnttController | CpicPnttServiceImpl | CpicPnttMapper | cpic/result/CpicPnttMapper.xml |
| CPI_080202_06 | CpicPnttController | CpicPnttServiceImpl | CpicPnttMapper | cpic/result/CpicPnttMapper.xml |
| CPI_080202_07 | CpicHrDspsController | CpicHrDspsServiceImpl | CpicHrDspsMapper | cpic/result/CpicHrDspsMapper.xml |
| CPI_080202_08 | CpicHrDspsController | CpicHrDspsServiceImpl | CpicHrDspsMapper | cpic/result/CpicHrDspsMapper.xml |
| CPI_080202_09 | CpicHrDspsController | CpicHrDspsServiceImpl | CpicHrDspsMapper | cpic/result/CpicHrDspsMapper.xml |
| CPI_080202_10 | CpicAdmDspsController | CpicAdmDspsServiceImpl | CpicAdmDspsMapper | cpic/result/CpicAdmDspsMapper.xml |
| CPI_080202_11 | CpicAdmDspsController | CpicAdmDspsServiceImpl | CpicAdmDspsMapper | cpic/result/CpicAdmDspsMapper.xml |
| CPI_080202_12 | CpicAdmDspsController | CpicAdmDspsServiceImpl | CpicAdmDspsMapper | cpic/result/CpicAdmDspsMapper.xml |
| CPI_080202_13 | CpicPlanController | CpicPlanServiceImpl | CpicPlanMapper | cpic/plan/CpicPlanMapper.xml |
| CPI_080202_14 | CpicPlanController | CpicPlanServiceImpl | CpicPlanMapper | cpic/plan/CpicPlanMapper.xml |
| CPI_080202_15 | CpicPlanController | CpicPlanServiceImpl | CpicPlanMapper | cpic/plan/CpicPlanMapper.xml |
| CPI_080202_16 | CpicPlanController | CpicPlanServiceImpl | CpicPlanMapper | cpic/plan/CpicPlanMapper.xml |
| CPI_080202_17 | CpicPlanController | CpicPlanServiceImpl | CpicPlanMapper | cpic/plan/CpicPlanMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cpic/result | GET | CpicResultController.list → CpicResultServiceImpl → CpicResultMapper | ?srchYy&srchResultKndCdId&srchResultSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [resultYm, resultKndCdNm, resultBgnde, resultSj, resultDspsCnt, resultHrCnt], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/new | GET | CpicResultController.regist → CpicResultServiceImpl → CpicResultMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/{resultId} | GET | CpicResultController.view → CpicResultServiceImpl → CpicResultMapper | path: resultId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/{resultSttusCdId} | DELETE | CpicResultController.delete → CpicResultServiceImpl → CpicResultMapper | path: resultSttusCdId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/popup | GET | CpicPlanController.popupList → CpicPlanServiceImpl → CpicPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/{chckDeptIdArr} | GET | CpicResultController.view → CpicResultServiceImpl → CpicResultMapper | path: chckDeptIdArr | { cpicResultVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/popup/{chckDeptIdArr} | GET | CpicPlanController.popupView → CpicPlanServiceImpl → CpicPlanMapper | path: chckDeptIdArr | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/pntt | GET | CpicPnttController.list → CpicPnttServiceImpl → CpicPnttMapper | - | { items: [jobSeCdNm, pnttSj, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/pntt/new | GET | CpicPnttController.regist → CpicPnttServiceImpl → CpicPnttMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/pntt/{id} | GET | CpicPnttController.view → CpicPnttServiceImpl → CpicPnttMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/pntt | POST | CpicPnttController.insert → CpicPnttServiceImpl → CpicPnttMapper | body: CpicPnttVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/pntt/{resultId} | PUT | CpicPnttController.update → CpicPnttServiceImpl → CpicPnttMapper | body: CpicPnttVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/pntt/{resultId} | GET | CpicPnttController.view → CpicPnttServiceImpl → CpicPnttMapper | path: resultId | { cpicPnttVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/hrdsps | GET | CpicHrDspsController.list → CpicHrDspsServiceImpl → CpicHrDspsMapper | - | { items: [dscplDe, hrUserNm, hrDeptNm, dscplCdNm, hrDspsSj], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/hrdsps/new | GET | CpicHrDspsController.regist → CpicHrDspsServiceImpl → CpicHrDspsMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/hrdsps/{id} | GET | CpicHrDspsController.view → CpicHrDspsServiceImpl → CpicHrDspsMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/hrdsps | POST | CpicHrDspsController.insert → CpicHrDspsServiceImpl → CpicHrDspsMapper | body: CpicHrDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/hrdsps/{resultId} | PUT | CpicHrDspsController.update → CpicHrDspsServiceImpl → CpicHrDspsMapper | body: CpicHrDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/hrdsps/{resultId} | GET | CpicHrDspsController.view → CpicHrDspsServiceImpl → CpicHrDspsMapper | path: resultId | { cpicHrDspsVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/admdsps | GET | CpicAdmDspsController.list → CpicAdmDspsServiceImpl → CpicAdmDspsMapper | - | { items: [admDeptNm, admTyCdNm, admFnancCdNm, admDe, admDspsSj], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/admdsps/new | GET | CpicAdmDspsController.regist → CpicAdmDspsServiceImpl → CpicAdmDspsMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/admdsps/{id} | GET | CpicAdmDspsController.view → CpicAdmDspsServiceImpl → CpicAdmDspsMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/admdsps | POST | CpicAdmDspsController.insert → CpicAdmDspsServiceImpl → CpicAdmDspsMapper | body: CpicAdmDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/admdsps/{resultId} | PUT | CpicAdmDspsController.update → CpicAdmDspsServiceImpl → CpicAdmDspsMapper | body: CpicAdmDspsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/result/admdsps/{resultId} | GET | CpicAdmDspsController.view → CpicAdmDspsServiceImpl → CpicAdmDspsMapper | path: resultId | { cpicAdmDspsVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan | GET | CpicPlanController.list → CpicPlanServiceImpl → CpicPlanMapper | ?srchYy&srchPlanKndCdId&srchPlanSttusCdId&srchTy&srchWrd&pageNo&pageSize&sort | { items: [planYm, planKndCdNm, planBgnde, planSj, planSttusCdNm, updUserNm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/new | GET | CpicPlanController.regist → CpicPlanServiceImpl → CpicPlanMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/{planId} | GET | CpicPlanController.view → CpicPlanServiceImpl → CpicPlanMapper | path: planId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/{id} | GET | CpicPlanController.ajaxView → CpicPlanServiceImpl → CpicPlanMapper | path: id | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/popup/{id} | GET | CpicPlanController.popupView → CpicPlanServiceImpl → CpicPlanMapper | path: id | { cpicPlanVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cpic/plan/{planSttusCdId} | PUT | CpicPlanController.update → CpicPlanServiceImpl → CpicPlanMapper | body: CpicPlanVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPI_080202_02 | 조건부 표시: registFlag == 'update' 일 때 [결재요청] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicResultRegist.jsp:L143 |
| BR-002 | CPI_080202_02 | 조건부 표시: registFlag == 'update' 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicResultRegist.jsp:L144 |
| BR-003 | CPI_080202_03 | 조건부 표시: cpicResultVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicResultView.jsp:L118 |
| BR-004 | CPI_080202_03 | 조건부 표시: cpicResultVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicResultView.jsp:L119 |
| BR-005 | CPI_080202_04 | 조건부 표시: cpicPnttVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicPnttList.jsp:L7 |
| BR-006 | CPI_080202_06 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicPnttView.jsp:L40 |
| BR-007 | CPI_080202_06 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicPnttView.jsp:L41 |
| BR-008 | CPI_080202_06 | 데이터 존재 여부에 따른 표시: !empty cpicPnttVO.pnttSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicPnttView.jsp:L43 |
| BR-009 | CPI_080202_07 | 조건부 표시: cpicHrDspsVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicHrDspsList.jsp:L7 |
| BR-010 | CPI_080202_09 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicHrDspsView.jsp:L70 |
| BR-011 | CPI_080202_09 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicHrDspsView.jsp:L71 |
| BR-012 | CPI_080202_09 | 데이터 존재 여부에 따른 표시: !empty cpicHrDspsVO.hrDspsSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicHrDspsView.jsp:L73 |
| BR-013 | CPI_080202_10 | 조건부 표시: cpicAdmDspsVO.pbtnFlag 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicAdmDspsList.jsp:L7 |
| BR-014 | CPI_080202_12 | 조건부 표시: ivo.pbtnFlag 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicAdmDspsView.jsp:L54 |
| BR-015 | CPI_080202_12 | 조건부 표시: ivo.pbtnFlag 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicAdmDspsView.jsp:L55 |
| BR-016 | CPI_080202_12 | 데이터 존재 여부에 따른 표시: !empty cpicAdmDspsVO.admDspsSn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/result/CpicAdmDspsView.jsp:L57 |
| BR-017 | CPI_080202_17 | 업무 상태(코드)에 따른 표시 분기: cpicPlanVO.planSttusCdId != 'CPW_015_002'(완료) && cpicPlanVO.resultCnt == 0 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/plan/CpicPlanView.jsp:L53 |
| BR-018 | CPI_080202_17 | 업무 상태(코드)에 따른 표시 분기: cpicPlanVO.planSttusCdId != 'CPW_015_002'(완료) && cpicPlanVO.resultCnt == 0 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cpic/plan/CpicPlanView.jsp:L54 |
| BR-019 | 전 화면 | listUser() — 점검인 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L44 |
| BR-020 | 전 화면 | listDept() — 점검부서 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L50 |
| BR-021 | 전 화면 | docList() — 관련문서(그룹웨어) 리스트 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L56 |
| BR-022 | 전 화면 | comSaveDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L128 |
| BR-023 | 전 화면 | sanctnAfterCall() — 결재 사후 처리 [코드: COM_011_001(작성), COM_011_002(회수), COM_011_003(진행), COM_011_004(반려), COM_011_005(완료), COM_021_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicResultServiceImpl.java:L147 |
| BR-024 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicPnttServiceImpl.java:L25 |
| BR-025 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicHrDspsServiceImpl.java:L25 |
| BR-026 | 전 화면 | updateDscn() — 인사처분 확정 내용 변경 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicHrDspsServiceImpl.java:L36 |
| BR-027 | 전 화면 | deleteAll() — 첨부파일 포함 삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicAdmDspsServiceImpl.java:L28 |
| BR-028 | 전 화면 | listTrsmTarget() — 행정처분 소명 알림 대상자 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicAdmDspsServiceImpl.java:L39 |
| BR-029 | 전 화면 | comSaveDoc() — 관련문서 등록/삭제 | 서버(ServiceImpl) | 백엔드 서비스 유지 | CpicPlanServiceImpl.java:L54 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 계획여부(planAt) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicResultVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicResult.xml |
| 결과년월(resultYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicResultVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicResult.xml |
| 점검종류(resultKndCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicResultVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicResult.xml |
| 점검 시작일(resultBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicResultVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicResult.xml |
| 점검 종료일(resultEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicResultVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicResult.xml |
| 제목(resultSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicResultVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicResult.xml |
| chckUserIdArr.length == 0 | 스크립트 검증 | 점검인을 선택하세요. | JS | Zod refine / 서버 검증 | cpic/result/CpicResultRegist.jsp:L388 |
| chckDeptIdArr.length == 0 | 스크립트 검증 | 점검부서를 선택하세요. | JS | Zod refine / 서버 검증 | cpic/result/CpicResultRegist.jsp:L395 |
| 업무구분(jobSeCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicPnttRegist.jsp:L19 |
| 제목(pnttSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicPnttRegist.jsp:L23 |
| 업무구분(jobSeCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPnttVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicPntt.xml |
| 제목(pnttSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPnttVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicPntt.xml |
| 내용(pnttCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicPnttVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicPntt.xml |
| 징계일자(dscplDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicHrDspsRegist.jsp:L39 |
| 징계구분(dscplCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicHrDspsRegist.jsp:L59 |
| 징계구분(dscplSubCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicHrDspsRegist.jsp:L59 |
| 제목(hrDspsSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicHrDspsRegist.jsp:L79 |
| 사고자(hrUserId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 담당부서(hrDeptId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 징계일자(dscplDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 확정일자(dcsnDe) | date | Commons Validator 기본 메시지(errors.date) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 징계금액(dscplAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 확정금액(dcsnAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 징계구분(dscplCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 징계내용(dscplCn) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 확정내용(dcsnCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 제목(hrDspsSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 내용(hrDspsCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicHrDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicHrDsps.xml |
| 지적사항(admTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicAdmDspsRegist.jsp:L31 |
| 재정처분(admFnancCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicAdmDspsRegist.jsp:L33 |
| 처리기한(admDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicAdmDspsRegist.jsp:L37 |
| 제목(admDspsSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/result/CpicAdmDspsRegist.jsp:L48 |
| 처분부서(admDeptId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 지적사항(admTyCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 재정처분(admFnancCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 처리기한(admDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 처분금액(admAmount) | 최대 15 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 제목(admDspsSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 내용(admDspsCn) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCpicAdmDspsVO) | Zod 스키마 + 서버 @Valid | validator/cpic/result/CpicAdmDsps.xml |
| 계획년월(planYm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/plan/CpicPlanRegist.jsp:L23 |
| 점검종류(planKndCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/plan/CpicPlanRegist.jsp:L31 |
| 점검기간 / 일수(planBgnde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/plan/CpicPlanRegist.jsp:L35 |
| 점검기간 / 일수(planEndde) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/plan/CpicPlanRegist.jsp:L35 |
| 점검기간 / 일수(planDaycnt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/plan/CpicPlanRegist.jsp:L35 |
| 계획명(planSj) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cpic/plan/CpicPlanRegist.jsp:L47 |
| 계획년월(planYm) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpic/plan/CpicPlan.xml |
| 점검종류(planKndCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpic/plan/CpicPlan.xml |
| 점검 시작일(planBgnde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpic/plan/CpicPlan.xml |
| 점검 종료일(planEndde) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpic/plan/CpicPlan.xml |
| 계획명(planSj) | 필수, 최대 500 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCpicPlanVO) | Zod 스키마 + 서버 @Valid | validator/cpic/plan/CpicPlan.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | {0}은(는) 필수 입력값입니다. | alert() → Toast | cpic/result/CpicResultRegist.jsp:L341 |
| MSG-002 | 알림 | 점검인을 선택하세요. | alert() → Toast | cpic/result/CpicResultRegist.jsp:L389 |
| MSG-003 | 알림 | 점검부서를 선택하세요. | alert() → Toast | cpic/result/CpicResultRegist.jsp:L396 |
| MSG-004 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cpic/result/CpicResultRegist.jsp:L144 |
| MSG-005 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cpic/result/CpicPnttRegist.jsp:L55 |
| MSG-006 | 확인 | 확정하시겠습니까? 확정하셔야 '정보점검 계획'이 완료됩니다. | confirm() → 확인 모달 | cpic/plan/CpicPlanRegist.jsp:L128 |
| MSG-007 | 서버 | 기타 (cpw.ic.pntt.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 인사처분 (cpw.ic.hrdsps.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 지적사항 및 처분 (cpw.ic.admdsps.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 정보점검 계획선택 (cpw.ic.plan.popup.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 정보점검 계획 (cpw.ic.plan.stitle) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(현업(집행)부서 메뉴 / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 정보보호 수시점검 결과 목록 (/cpic/result/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_01 |
| 정보보호 수시점검 결과 검색 (/cpic/result/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_02 |
| 정보보호 수시점검 결과 상세조회 (/cpic/result/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080202_03 |
| 정보보호 수시점검 결과 등록화면 (/cpic/result/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPI_080202_04 |
| 정보보호 수시점검 결과 수정화면 (/cpic/result/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPI_080202_05 |
| 정보보호 수시점검 결과 입력처리 (/cpic/result/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_06 |
| 정보보호 수시점검 결과 수정처리 (/cpic/result/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_07 |
| 정보보호 수시점검 결과 삭제처리 (/cpic/result/delete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPI_080202_08 |
| 정보보호 수시점검 계획 팝업 목록 (/cpic/plan/popup/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080201_09 |
| 정보보호 수시점검 계획 팝업 검색 (/cpic/plan/popup/search.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080201_10 |
| 정보보호 수시점검 계획 ajax 상세조회 (/cpic/plan/ajaxView.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080201_11 |
| 정보보호 수시점검 결과 지적사항 목록 (/cpic/result/pntt/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_11 |
| 정보보호 수시점검 결과 지적사항 ajax검색 (/cpic/result/pntt/ajaxListAll.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_12 |
| 정보보호 수시점검 결과 지적사항 상세조회 (/cpic/result/pntt/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080202_13 |
| 정보보호 수시점검 결과 지적사항 등록화면 (/cpic/result/pntt/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPI_080202_14 |
| 정보보호 수시점검 결과 지적사항 수정화면 (/cpic/result/pntt/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPI_080202_15 |
| 정보보호 수시점검 결과 지적사항 입력처리 (/cpic/result/pntt/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_16 |
| 정보보호 수시점검 결과 지적사항 수정처리 (/cpic/result/pntt/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_17 |
| 정보보호 수시점검 결과 지적사항 ajax삭제처리 (/cpic/result/pntt/ajaxDelete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPI_080202_18 |
| 정보보호 수시점검 결과 인사처분 목록 (/cpic/result/hrdsps/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_21 |
| 정보보호 수시점검 결과 인사처분 ajax검색 (/cpic/result/hrdsps/ajaxListAll.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_22 |
| 정보보호 수시점검 결과 인사처분 상세조회 (/cpic/result/hrdsps/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080202_23 |
| 정보보호 수시점검 결과 인사처분 등록화면 (/cpic/result/hrdsps/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPI_080202_24 |
| 정보보호 수시점검 결과 인사처분 수정화면 (/cpic/result/hrdsps/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPI_080202_25 |
| 정보보호 수시점검 결과 인사처분 입력처리 (/cpic/result/hrdsps/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_26 |
| 정보보호 수시점검 결과 인사처분 수정처리 (/cpic/result/hrdsps/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_27 |
| 정보보호 수시점검 결과 인사처분 ajax삭제처리 (/cpic/result/hrdsps/ajaxDelete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPI_080202_28 |
| 정보보호 수시점검 결과 행정처분 목록 (/cpic/result/admdsps/list.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_31 |
| 정보보호 수시점검 결과 행정처분 ajax검색 (/cpic/result/admdsps/ajaxListAll.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPI_080202_32 |
| 정보보호 수시점검 결과 행정처분 상세조회 (/cpic/result/admdsps/view.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPI_080202_33 |
| 정보보호 수시점검 결과 행정처분 등록화면 (/cpic/result/admdsps/regist.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPI_080202_34 |
| 정보보호 수시점검 결과 행정처분 수정화면 (/cpic/result/admdsps/modify.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPI_080202_35 |
| 정보보호 수시점검 결과 행정처분 입력처리 (/cpic/result/admdsps/insert.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_36 |
| 정보보호 수시점검 결과 행정처분 수정처리 (/cpic/result/admdsps/update.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPI_080202_37 |
| 정보보호 수시점검 결과 행정처분 ajax삭제처리 (/cpic/result/admdsps/ajaxDelete.do) | O | X | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPI_080202_38 |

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
| CPI_080202_01 | /cpic/result/list.do, /cpic/result/search.do | /cpic/result | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_02 | /cpic/result/regist.do, /cpic/result/modify.do | /cpic/result/new , /cpic/result/:resultSttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_03 | /cpic/result/view.do | /cpic/result/:chckDeptIdArr | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_04 | /cpic/result/pntt/list.do | /cpic/result/pntt | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_05 | /cpic/result/pntt/regist.do, /cpic/result/pntt/modify.do | /cpic/result/pntt/new , /cpic/result/pntt/:resultId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_06 | /cpic/result/pntt/view.do | /cpic/result/pntt/:resultId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_07 | /cpic/result/hrdsps/list.do | /cpic/result/hrdsps | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_08 | /cpic/result/hrdsps/regist.do, /cpic/result/hrdsps/modify.do | /cpic/result/hrdsps/new , /cpic/result/hrdsps/:resultId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_09 | /cpic/result/hrdsps/view.do | /cpic/result/hrdsps/:resultId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_10 | /cpic/result/admdsps/list.do | /cpic/result/admdsps | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_11 | /cpic/result/admdsps/regist.do, /cpic/result/admdsps/modify.do | /cpic/result/admdsps/new , /cpic/result/admdsps/:resultId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_12 | /cpic/result/admdsps/view.do | /cpic/result/admdsps/:resultId | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_13 | /cpic/plan/list.do, /cpic/plan/search.do | /cpic/plan | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_14 | /cpic/plan/popup/list.do, /cpic/plan/popup/search.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPI_080202_15 | /cpic/plan/popup/view.do | 모달(라우트 없음) | Modal | 집행부서(ROLE_STOPRT)·ROLE_ADMIN |  |
| CPI_080202_16 | /cpic/plan/regist.do, /cpic/plan/modify.do | /cpic/plan/new , /cpic/plan/:planSttusCdId/edit | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |
| CPI_080202_17 | /cpic/plan/view.do | /cpic/plan/:id | MainLayout | 집행부서(ROLE_STOPRT)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPI_080202_01, CPI_080202_13, CPI_080202_14 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPI_080202_01, CPI_080202_02, CPI_080202_03, CPI_080202_04, CPI_080202_07, CPI_080202_10, CPI_080202_13, CPI_080202_14 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPI_080202_01, CPI_080202_13, CPI_080202_14 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPI_080202_01, CPI_080202_02, CPI_080202_03, CPI_080202_04, CPI_080202_05, CPI_080202_06, CPI_080202_07, CPI_080202_08, CPI_080202_09, CPI_080202_10, CPI_080202_11, CPI_080202_12, CPI_080202_13, CPI_080202_14, CPI_080202_16, CPI_080202_17 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPI_080202_01, CPI_080202_02, CPI_080202_05, CPI_080202_08, CPI_080202_11, CPI_080202_13, CPI_080202_14, CPI_080202_16 |  |
| 공통 | <Modal /> | window.open 팝업(tilespopup) | CPI_080202_14, CPI_080202_15 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPI_080202_02, CPI_080202_03, CPI_080202_05, CPI_080202_06, CPI_080202_08, CPI_080202_09, CPI_080202_11, CPI_080202_12, CPI_080202_16, CPI_080202_17 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPI_080202_02, CPI_080202_08, CPI_080202_11 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPI_080202_02, CPI_080202_05, CPI_080202_08, CPI_080202_11, CPI_080202_16 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPI_080202_03, CPI_080202_06, CPI_080202_09, CPI_080202_12, CPI_080202_15, CPI_080202_17 |  |
| 공통 | <SanctnPanel /> | 전자결재 include(IncSanctn*) | CPI_080202_02, CPI_080202_03 |  |
| 업무 | <CpicResultList /> | cpic/result/CpicResultList.jsp | CPI_080202_01 | 목록 |
| 업무 | <CpicResultRegist /> | cpic/result/CpicResultRegist.jsp | CPI_080202_02 | 등록·수정 |
| 업무 | <CpicResultView /> | cpic/result/CpicResultView.jsp | CPI_080202_03 | 상세 |
| 업무 | <CpicPnttList /> | cpic/result/CpicPnttList.jsp | CPI_080202_04 | 목록 |
| 업무 | <CpicPnttRegist /> | cpic/result/CpicPnttRegist.jsp | CPI_080202_05 | 등록·수정 |
| 업무 | <CpicPnttView /> | cpic/result/CpicPnttView.jsp | CPI_080202_06 | 상세 |
| 업무 | <CpicHrDspsList /> | cpic/result/CpicHrDspsList.jsp | CPI_080202_07 | 목록 |
| 업무 | <CpicHrDspsRegist /> | cpic/result/CpicHrDspsRegist.jsp | CPI_080202_08 | 등록·수정 |
| 업무 | <CpicHrDspsView /> | cpic/result/CpicHrDspsView.jsp | CPI_080202_09 | 상세 |
| 업무 | <CpicAdmDspsList /> | cpic/result/CpicAdmDspsList.jsp | CPI_080202_10 | 목록 |
| 업무 | <CpicAdmDspsRegist /> | cpic/result/CpicAdmDspsRegist.jsp | CPI_080202_11 | 등록·수정 |
| 업무 | <CpicAdmDspsView /> | cpic/result/CpicAdmDspsView.jsp | CPI_080202_12 | 상세 |
| 업무 | <CpicPlanList /> | cpic/plan/CpicPlanList.jsp | CPI_080202_13 | 목록 |
| 업무 | <CpicPlanPopupList /> | cpic/plan/CpicPlanPopupList.jsp | CPI_080202_14 | 팝업 |
| 업무 | <CpicPlanPopupView /> | cpic/plan/CpicPlanPopupView.jsp | CPI_080202_15 | 팝업 |
| 업무 | <CpicPlanRegist /> | cpic/plan/CpicPlanRegist.jsp | CPI_080202_16 | 등록·수정 |
| 업무 | <CpicPlanView /> | cpic/plan/CpicPlanView.jsp | CPI_080202_17 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPI_080202_01, CPI_080202_02, CPI_080202_03, CPI_080202_04, CPI_080202_07, CPI_080202_10, CPI_080202_13 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPI_080202_01, CPI_080202_02, CPI_080202_03, CPI_080202_04, CPI_080202_07, CPI_080202_10, CPI_080202_13 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPI_080202_14, CPI_080202_15 | 새 창 팝업(window.open)과 opener 콜백 의존 | 모달 또는 사이드 패널 + 콜백 prop | 팝업 차단 문제 제거, 상태 공유 단순화 | 상 |
| UX-004 | CPI_080202_04, CPI_080202_06, CPI_080202_07, CPI_080202_09, CPI_080202_10, CPI_080202_12, CPI_080202_14 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-005 | CPI_080202_02, CPI_080202_03, CPI_080202_05, CPI_080202_06, CPI_080202_08, CPI_080202_09, CPI_080202_11, CPI_080202_12, CPI_080202_16, CPI_080202_17 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-006 | CPI_080202_05, CPI_080202_08, CPI_080202_11, CPI_080202_16 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPI_080202_01, CPI_080202_02, CPI_080202_03, CPI_080202_04, CPI_080202_05, CPI_080202_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPI_080202_01 | REQ-FN-CPI_080202_01-001 — 검색 조건(결과년도, 점검종류, 상태, 검색구분, 검색어)으로 정보점검 결과 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_01 | REQ-FN-CPI_080202_01-002 — '검색 결과 총 n 건' 목록에 결과년월, 점검종류, 점검기간, 제목, 지적사항및처분수, 인사처분수, 기타수, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 결과년월, 점검 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_01 | REQ-FN-CPI_080202_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpic/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_01 | REQ-FN-CPI_080202_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_01 | REQ-FN-CPI_080202_01-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_01 | REQ-SC-CPI_080202_01-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-001 — '표 #1' 목록에 이름, 부서, 비고, 삭제 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-002 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpic/plan/popup/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-004 — [추가] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-005 — [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-006 — [추가] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-007 — [전체삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-008 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/result/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-009 — [임시저장] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpi | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-010 — [결재요청] 기능을 제공해야 한다 — 사용자 찾기 팝업, 부서 찾기 팝업, 등록 처리, 수정 처리 (/find/user/list.do, /find/dept/list.do, /cpi | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-011 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpic/result/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-012 — [삭제] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-SC-CPI_080202_02-015 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 추가, 전체삭제, 목록, 임시저장, 결재요청, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-016 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_02 | REQ-FN-CPI_080202_02-017 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-001 — '표 #1' 목록에 이름, 부서, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-002 — [계획보기] 기능을 제공해야 한다 — 팝업 상세 조회 (/cpic/plan/popup/view.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-003 — [상세보기/접기] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/result/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-005 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-006 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-007 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpic/result/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-SC-CPI_080202_03-010 — 버튼유형(COM_020) 권한에 따라 [계획보기, 상세보기/접기, 목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-011 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_03 | REQ-FN-CPI_080202_03-012 — 전자결재(결재선 지정·상신·결재 이력 표시)를 공통 결재 컴포넌트와 결재 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_04 | REQ-FN-CPI_080202_04-001 — '표 #1' 목록에 번호, 업무구분, 제목, 등록자 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_04 | REQ-FN-CPI_080202_04-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/pntt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_04 | REQ-FN-CPI_080202_04-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_04 | REQ-SC-CPI_080202_04-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_05 | REQ-FN-CPI_080202_05-001 — 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 업무구분, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_05 | REQ-FN-CPI_080202_05-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/result/pntt/insert.do, /cpic/result/pntt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_05 | REQ-BR-CPI_080202_05-005 — 필수 항목(업무구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_05 | REQ-SC-CPI_080202_05-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_05 | REQ-FN-CPI_080202_05-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_06 | REQ-FN-CPI_080202_06-001 — 업무구분, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_06 | REQ-FN-CPI_080202_06-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/pntt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_06 | REQ-FN-CPI_080202_06-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/pntt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_06 | REQ-FN-CPI_080202_06-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/result/pntt/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_06 | REQ-SC-CPI_080202_06-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_06 | REQ-FN-CPI_080202_06-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_07 | REQ-FN-CPI_080202_07-001 — '표 #1' 목록에 번호, 징계일자, 사고자, 담당부서, 징계구분, 제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_07 | REQ-FN-CPI_080202_07-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/hrdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_07 | REQ-FN-CPI_080202_07-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_07 | REQ-BR-CPI_080202_07-006 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_07 | REQ-SC-CPI_080202_07-007 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-001 — 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 사고자, 담당부 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-002 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-004 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-005 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-006 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/result/hrdsps/insert.do, /cpic/result/hrdsps/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-BR-CPI_080202_08-009 — 필수 항목(징계일자, 징계구분, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-SC-CPI_080202_08-010 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_08 | REQ-FN-CPI_080202_08-011 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-FN-CPI_080202_09-001 — 사고자, 담당부서, 징계일자, 확정일자, 징계금액, 확정금액, 징계구분, 확정구분, 징계내용, 확정내용, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-FN-CPI_080202_09-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/hrdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-FN-CPI_080202_09-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/hrdsps/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-FN-CPI_080202_09-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/result/hrdsps/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-BR-CPI_080202_09-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(2건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-SC-CPI_080202_09-009 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_09 | REQ-FN-CPI_080202_09-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_10 | REQ-FN-CPI_080202_10-001 — '표 #1' 목록에 번호, 처분부서, 지적사항, 재정처분, 처리기한, 제목 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_10 | REQ-FN-CPI_080202_10-002 — [추가] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/admdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_10 | REQ-FN-CPI_080202_10-003 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_10 | REQ-SC-CPI_080202_10-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-FN-CPI_080202_11-001 — 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 처분부서, 지적사항, 재정처분, 처리기한, 제목). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-FN-CPI_080202_11-002 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-FN-CPI_080202_11-003 — [취소] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-FN-CPI_080202_11-004 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/result/admdsps/insert.do, /cpic/result/admdsps/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-BR-CPI_080202_11-007 — 필수 항목(지적사항, 재정처분, 처리기한, 제목) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-SC-CPI_080202_11-008 — 버튼유형(COM_020) 권한에 따라 [검색, 취소, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_11 | REQ-FN-CPI_080202_11-009 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_12 | REQ-FN-CPI_080202_12-001 — 처분부서, 지적사항, 재정처분, 처리기한, 처분금액, 제목, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_12 | REQ-FN-CPI_080202_12-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/result/admdsps/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_12 | REQ-FN-CPI_080202_12-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/result/admdsps/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_12 | REQ-FN-CPI_080202_12-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cpic/result/admdsps/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_12 | REQ-SC-CPI_080202_12-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_12 | REQ-FN-CPI_080202_12-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_13 | REQ-FN-CPI_080202_13-001 — 검색 조건(계획년도, 점검종류, 상태, 검색구분, 검색어)으로 정보점검 결과 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_13 | REQ-FN-CPI_080202_13-002 — '검색 결과 총 n 건' 목록에 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록자, 등록일 컬럼을 표시해야 한다 (정렬: 계획년월, 점검종류, 점검기간, 계획명, 상태, 등록 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_13 | REQ-FN-CPI_080202_13-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cpic/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_13 | REQ-FN-CPI_080202_13-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_13 | REQ-FN-CPI_080202_13-005 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_13 | REQ-SC-CPI_080202_13-008 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_14 | REQ-FN-CPI_080202_14-001 — 검색 조건(계획년도, 점검종류, 검색구분, 검색어)으로 정보점검 결과 목록 대상을 조회할 수 있어야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_14 | REQ-FN-CPI_080202_14-002 — '검색 결과 총 n 건' 목록에 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고여부 컬럼을 표시해야 한다 (정렬: 년.월, 점검종류, 점검기간, 계획명, 등록자, 결과보고 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_14 | REQ-FN-CPI_080202_14-003 — [검색] 기능을 제공해야 한다 — 팝업 목록 조회 (/cpic/plan/popup/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_14 | REQ-FN-CPI_080202_14-004 — 목록 행 선택 시 '비동기 상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_14 | REQ-SC-CPI_080202_14-008 — 버튼유형(COM_020) 권한에 따라 [검색] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_15 | REQ-FN-CPI_080202_15-001 — 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_15 | REQ-FN-CPI_080202_15-004 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-FN-CPI_080202_16-001 — 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다 (필수: 계획년월, 점검종류, 점검기간 / 일수, 계획명). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-FN-CPI_080202_16-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/plan/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-FN-CPI_080202_16-003 — [임시저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/plan/insert.do, /cpic/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-FN-CPI_080202_16-004 — [확정] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cpic/plan/insert.do, /cpic/plan/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-BR-CPI_080202_16-007 — 필수 항목(계획년월, 점검종류, 점검기간 / 일수, 계획명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-SC-CPI_080202_16-008 — 버튼유형(COM_020) 권한에 따라 [목록, 임시저장, 확정] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_16 | REQ-FN-CPI_080202_16-009 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-FN-CPI_080202_17-001 — 계획년월, 점검종류, 점검기간 / 일수, 점검인원, 계획명, 내용, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-FN-CPI_080202_17-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cpic/plan/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-FN-CPI_080202_17-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cpic/plan/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-FN-CPI_080202_17-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cpic/plan/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-FN-CPI_080202_17-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cpic/plan/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-BR-CPI_080202_17-008 — 업무 상태(코드)에 따른 버튼·영역 노출 규칙(1건)을 프론트 조건부 렌더링과 서버 검증에 동일하게 적용한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-SC-CPI_080202_17-009 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPI_080202_17 | REQ-FN-CPI_080202_17-010 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
