# Sanctn 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

> **이 문서는 사내 결재 엔진(com.tyli.cpms.cosy.sanctn)의 기준 문서입니다.** 업무 화면별 문서(3.0·2.9 폴더)에 흩어져 있는 결재 연동 설명(결재선 include, GenericServiceImpl 자동 호출, sanctnAfterCall 콜백, 알림 발송)은 이 문서의 10장 "결재 엔진 상세"를 기준으로 합니다. 결재 대기함(SanctnWait_pgm_request.md)과 결재선 그룹(SanctnGroup_pgm_request.md)은 별도 문서입니다.

## 공유 현황

### (1) 메뉴 사용처 (화면-프로그램 매핑서 3장 No.18)

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_910101 | 나의 업무(관리부서) > 결재함 > 결재 대기문서 | 관리부서 (MENU_TY COM_005_002) | 호출 (목록 진입은 SanctnWaitController) | /sanctn/view.do, /sanctn/ajaxSanctnProcs.do, (/sanctn/incSanctn.do: 업무 상세 JSP가 include) | {J}/cosy/sanctn/SanctnWaitList.jsp:L95, {J}/cosy/sanctn/IncSanctn.jsp:L321 / 메뉴 등록 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L93, L830-833 |
| COM_910102 | 나의 업무(관리부서) > 결재함 > 결재(진행,참조)현황 | 관리부서 (COM_005_002) | 진입 | /sanctn/list.do, /sanctn/search.do, /sanctn/view.do, /sanctn/ajaxSanctnProcs.do | {J}/cosy/sanctn/SanctnList.jsp:L47, L112 / INSERT_COMSOL_MENU.sql:L94, L836-839 |
| COM_920101 | 나의 업무(현업부서) > 결재함 > 결재 대기문서 | 현업 (COM_005_003) | 호출 (목록 진입은 SanctnWaitController) | COM_910101과 동일 | SanctnWaitList.jsp:L95 / INSERT_COMSOL_MENU.sql:L135, L969-972 |
| COM_920102 | 나의 업무(현업부서) > 결재함 > 결재(진행,참조)현황 | 현업 (COM_005_003) | 진입 | COM_910102와 동일 | SanctnList.jsp:L47, L112 / INSERT_COMSOL_MENU.sql:L136, L975-978 |
| (메인) | 메인 화면 할 일 목록 → 결재 대기/진행 바로가기 | 공통 | 호출 | /sanctn/search.do (진행: sanctnSttusCdId=COM_011_003), /sanctn/wait/list.do | {J}/cocm/layout/IncToDoList.jsp:L123-127 |
| (메인) | 상단 메뉴 결재 건수 배지 | 공통 | Java 호출 | sanctnService.sanctnCntView(null) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/layout/IncMenuController.java:L173 |

URL 자원 등록: COM_000002_01~06(/sanctn/wait/list.do, wait/search.do, list.do, search.do, view.do, ajaxSanctnProcs.do), 모두 SECU_AT='N' (INSERT_COMSOL_MENU.sql:L413-418). /sanctn/incSanctnLine.do, /sanctn/incSanctn.do는 TB_COSY_RSC에 등록 없음(DATABASE 전수 grep 0건).

### (2) 업무 화면 include / Java 호출 사용처 (전수 집계)

| 사용 형태 | 호출 지점 | 건수 | 근거 |
|---|---|---|---|
| include: 결재선 지정 | 업무 등록 JSP의 `<c:import url="/sanctn/incSanctnLine.do">` + `psanctnKndId` | 53 JSP (업무 51 + 위임 1 + 개발샘플 1) | WebContent/WEB-INF/jsp 전수 grep, 아래 (3) 표 |
| include: 결재 수행(결재 정보·버튼) | 업무 상세 JSP의 `<c:import url="/sanctn/incSanctn.do">` + `psanctnId` | 88 JSP (56개 폴더) | 아래 (4) 목록 |
| 자동 호출: 결재 ID 채번·결재 저장 | GenericServiceImpl.save/insert/update → `sanctnService.getSanctnId` → mapper → `sanctnService.comSanctn(…,"S")`, delete → `comSanctn(…,"D")` | GenericServiceImpl을 상속한 모든 ServiceImpl (요청 파라미터 sanctnVriablNm이 있을 때만 동작) | {G}/GenericServiceImpl.java:L95-146 |
| 직접 호출: getSanctnId/comSanctn | 업무 ServiceImpl이 save/insert를 재정의하며 직접 호출 | 12개 클래스 (저장 10: OathPlan, QustnrPlan, CpclSatAcnut, CpclSatExc, CpcmRegist, CpmlRegist, CpocFlmg, CpocPlanRprt, CpocResultRprt, CprtRcept / 삭제만: CpmmDclrDoc, CpmmMoralsMngmt) | 예: blueit/cpms/src/main/java/com/tyli/cpms/cprt/rcept/CprtRceptServiceImpl.java:L45, L53 |
| 직접 호출: 승인반려 sanctnReturn | 관리부서 검토 화면이 업무 상태를 반려로 바꾼 뒤 결재 상태를 COM_011_006으로 변경 | 10개 클래스 (CpauExcMng, CpauTargetUser, CpcaExcMng, CpcaTargetUser, CpcmExmnt, CpjsLglResult, CprsExcMng, CprtReportMng, CprtResultMng, CpstExmnt) | 예: blueit/cpms/src/main/java/com/tyli/cpms/cprt/report/CprtReportMngServiceImpl.java:L57 |
| 직접 호출: deleteSanctnAll | 검토 결재 삭제 | 3개 (CpclBcsAfter, CpclBcsBefore, CpclCnrs) | 예: cpcl/bcsafter/CpclBcsAfterServiceImpl.java:L76 |
| 직접 호출: SanctnUserService.trsmSanctnUserArr | 반려 알림 수신자(완료된 기안·결재자) 조회 | 6개 (CpclBcsAfterExmnt, CpclBcsBeforeExmnt, CpclCnrsExmnt, CpclSatExcMng, CprtReportMng, CprtResultMng) | {S}/SanctnUserServiceImpl.java:L56-67 |
| 콜백 대상: sanctnAfterCall | 결재 처리 후 TB_COSY_SANCTN_KND.STTUS_CLASS_NM·STTUS_METHOD_NM으로 리플렉션 호출 | 56개 ServiceImpl에 구현 (등록 51 + 위임 1 + 미등록 4 + 샘플 1) | {S}/SanctnServiceImpl.java:L667-712, 아래 (3) 표 |
| 화면 이동 | 결재 목록 → `/sanctn/view.do` → `<c:import url="${cnncRscPttrn}">`로 업무 상세 화면 include | 결재종류 51+1개의 연결 리소스(CNNC_RSC_ID) | {J}/cosy/sanctn/SanctnView.jsp:L5 |

### (3) 결재 종류(TB_COSY_SANCTN_KND)별 업무 프로그램 — 등록 데이터 기준

출처: 결재 종류 CPW_* = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql (아래 "L"은 VALUES 행), COM_00001 = blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L125. 결재선 include는 {J}/<경로>.jsp. STTUS_METHOD_NM은 모두 `sanctnAfterCall`. 부서 구분은 SANCTN_TY_CD_ID(COM_005_002 관리부서 / COM_005_003 현업부서, INSERT_COMSOL_CODE.sql:L104-105).

| 결재종류ID | 결재종류명 | 부서 | 1인결재(SANCTN_ONE_AT) | 연결 리소스 | 콜백 클래스 (STTUS_CLASS_NM) | 결재선 include JSP | INSERT |
|---|---|---|---|---|---|---|---|
| CPW_00101 | 이행실태 접수문서 | 관리 | N | CPW_020201_03 | CprtRceptServiceImpl | cprt/rcept/CprtRceptRegist.jsp:L20 | L12 |
| CPW_00102 | 문서이행실태 계획보고 | 현업 | N | CPS_020202_03 | CprtReportServiceImpl | cprt/report/CprtReportRegist.jsp:L12 | L14 |
| CPW_00103 | 문서이행실태 결과보고 | 현업 | N | CPS_020203_03 | CprtResultServiceImpl | cprt/result/CprtResultRegist.jsp:L13 | L16 |
| CPW_00104 | 자문/심사 의뢰 | 현업 | Y | CPS_040201_03 | CpjsLglReqestServiceImpl | cpjs/lglreqest/CpjsLglReqestRegist.jsp:L14 | L19 |
| CPW_00105 | 자문/심사 검토 | 관리 | Y | CPW_040201_03 | CpjsLglResultServiceImpl | cpjs/lglresult/CpjsLglResultRegist.jsp:L15 | L21 |
| CPW_00106 | 기초서류심의 의뢰 | 현업 | N | CPS_020501_03 | CpstReqestServiceImpl | cpst/reqest/CpstReqestRegist.jsp:L14 | L24 |
| CPW_00107 | 기초서류심의 검토 | 관리 | N | CPW_020501_03 | CpstExmntServiceImpl | cpst/exmnt/CpstExmntRegist.jsp:L15 | L26 |
| CPW_00108 | 광고선전물심의 심의요청 | 현업 | N | CPS_020301_03 | CpadRequstServiceImpl | cpad/requst/CpadRequstRegist.jsp:L16 | L29 |
| CPW_00109 | 광고선전물심의 검수 | 현업 | N | CPS_020302_03 | CpadAcptncServiceImpl | cpad/acptnc/CpadAcptncRegist.jsp:L16 | L31 |
| CPW_00110 | 광고선전물심의 준법심의 및 현황 | 관리 | N | CPW_020301_03 | CpadDlbrtsttusServiceImpl | cpad/dlbrtsttus/CpadDlbrtsttusRegist.jsp:L21 | L33 |
| CPW_00111 | 자체심의 요청 | 현업 | N | CPS_020401_03 | CpdlReqestServiceImpl | cpdl/reqest/CpdlReqestRegist.jsp:L14 | L36 |
| CPW_00112 | 사규등록 | 현업 | N | CPS_070301_03 | CpcmRegistServiceImpl | cpcm/regist/CpcmRegistRegist.jsp:L18 | L39 |
| CPW_00113 | 업무매뉴얼등록 | 현업 | N | CPS_070401_03 | CpmlRegistServiceImpl | cpml/regist/CpmlRegistRegist.jsp:L18 | L42 |
| CPW_00114 | 사규검토 | 현업 | N | CPM_070302_03 | CpcmExmntServiceImpl | cpcm/exmnt/CpcmExmntRegist.jsp:L12 | L45 |
| CPW_00115 | 이행조치 완료보고 | 현업 | N | CPW_020204_03 | CprtComptServiceImpl | cprt/compt/CprtComptRegist.jsp:L13 | L48 |
| CPW_00201 | 사무지도 점검계획 보고 | 현업 | N | CPC_010303_03 | CpocPlanRprtServiceImpl | cpoc/planrprt/CpocPlanRprtRegist.jsp:L13 | L52 |
| CPW_00202 | 사무지도 조치결과 보고 | 현업 | N | CPS_010305_03 | CpocFlmgServiceImpl | cpoc/flmg/CpocFlmgRegist.jsp:L13 | L54 |
| CPW_00203 | 사무지도 점검결과 보고 | 현업 | N | CPC_010309_03 | CpocResultRprtServiceImpl | cpoc/resultrprt/CpocResultRprtRegist.jsp:L13 | L56 |
| CPW_00204 | 사무지도 사후관리 보고 | 현업 | N | CPS_010307_03 | CpocFlpmnServiceImpl | cpoc/flpmn/CpocFlpmnRegist.jsp:L16 | L58 |
| CPW_00205 | 자율점검 수행 보고 | 현업 | N | CPS_010201_03 | CpcaExcServiceImpl | cpca/exc/CpcaExcRegist.jsp:L18 | L61 |
| CPW_00206 | 자율점검 결과 보고 | 관리 | N | CPW_010204_03 | CpcaReportServiceImpl | cpca/report/CpcaReportRegist.jsp:L14 | L63 |
| CPW_00207 | 준법담당자 등록 요청 | 현업 | N | CPS_010202_03 | CpcaTargetUserServiceImpl | cpca/targetuser/CpcaTargetUserRegist.jsp:L20 | L65 |
| CPW_00208 | 준법점검 결과 보고 | 관리 | N | CPW_010102_03 | CpccResultServiceImpl | cpcc/result/CpccResultRegist.jsp:L19 | L68 |
| CPW_00209 | 준법점검 지적사항 및 처분 소명 | 현업 | N | CPS_010101_03 | CpccAdmExplnServiceImpl | cpcc/expln/CpccAdmExplnRegist.jsp:L13 | L70 |
| CPW_00210 | 정보보호자율점검 수행 보고 | 현업 | Y | CPS_080103_03 | CpiaExcServiceImpl | cpia/exc/CpiaExcRegist.jsp:L18 | L73 |
| CPW_00211 | 정보보호점검 결과 보고 | 관리 | N | CPI_080202_03 | CpicResultServiceImpl | cpic/result/CpicResultRegist.jsp:L19 | L76 |
| CPW_00212 | 정보보호점검 지적사항 및 처분 소명 | 현업 | N | CPS_080204_03 | CpicAdmExplnServiceImpl | cpic/expln/CpicAdmExplnRegist.jsp:L13 | L78 |
| CPW_00213 | 자점감사 수행 보고 | 현업 | N | CPS_010402_03 | CpauExcServiceImpl | cpau/exc/CpauExcRegist.jsp:L18 | L81 |
| CPW_00214 | 감사담당자 등록 요청 | 현업 | N | CPS_010406_03 | CpauTargetUserServiceImpl | cpau/targetuser/CpauTargetUserRegist.jsp:L20 | L83 |
| CPW_00215 | 내부통제 실태평가 계획 보고 | 관리 | N | CPW_010301_03 | CprsPlanServiceImpl | cprs/plan/CprsPlanRegist.jsp:L14 | L86 |
| CPW_00216 | 내부통제 실태평가 수행 보고 | 현업 | N | CPS_010501_03 | CprsExcServiceImpl | cprs/exc/CprsExcRegist.jsp:L18 | L88 |
| CPW_00217 | 내부통제 실태평가 결과 보고 | 관리 | N | CPW_010303_03 | CprsReportServiceImpl | cprs/report/CprsReportRegist.jsp:L14 | L90 |
| CPW_00301 | 회의록 등록 | 현업 | N | CPS_060101_03 | CpclMtgServiceImpl | cpcl/mtg/CpclMtgRegist.jsp:L14 | L96 |
| CPW_00302 | 회의록 결과보고 | 관리 | N | CPW_060102_03 | CpclMtgReprtServiceImpl | cpcl/mtg/CpclMtgReprtRegist.jsp:L14 | L98 |
| CPW_00303 | 통신내역 등록 | 현업 | N | CPS_060501_03 | CpclCommServiceImpl | cpcl/comm/CpclCommRegist.jsp:L14 | L101 |
| CPW_00304 | 통신내역 결과보고 | 관리 | N | CPW_060502_03 | CpclCommReprtServiceImpl | cpcl/comm/CpclCommReprtRegist.jsp:L14 | L103 |
| CPW_00305 | 거래 사후신고 결과보고 | 현업 | N | CNF_060406_03 | CpclSatExcMngServiceImpl | cpcl/satexc/CpclSatExcMngRegist.jsp:L14 | L107 |
| CPW_00306 | 거래 계좌신고 | 현업 | Y | CPS_060401_03 | CpclSatAcnutServiceImpl | cpcl/satacnut/CpclSatAcnutRegist.jsp:L18 | L109 |
| CPW_00307 | 거래 사전신고 | 현업 | Y | CPS_060402_03 | CpclSatBeforeServiceImpl | cpcl/satbefore/CpclSatBeforeRegist.jsp:L13 | L111 |
| CPW_00308 | 거래 사전신고 결과보고 | 현업 | Y | CPS_060403_03 | CpclSatBeforeResultServiceImpl | cpcl/satbeforeresult/CpclSatBeforeResultRegist.jsp:L18 | L113 |
| CPW_00309 | 거래 사후신고 계획 | 관리 | N | CNF_060405_03 | CpclSatPlanServiceImpl | cpcl/satplan/CpclSatPlanRegist.jsp:L14 | L115 |
| CPW_00310 | 거래 사후신고 | 현업 | Y | CPS_060404_03 | CpclSatExcServiceImpl | cpcl/satexc/CpclSatExcRegist.jsp:L13 | L117 |
| CPW_00311 | 대외활동 사전신고 등록 | 현업 | N | CPS_060201_03 | CpclBcsBeforeServiceImpl | cpcl/bcsbefore/CpclBcsBeforeRegist.jsp:L14 | L120 |
| CPW_00312 | 대외활동 사전신고 검토 | 관리 | N | CPW_060201_03 | CpclBcsBeforeExmntServiceImpl | cpcl/bcsbefore/CpclBcsBeforeExmntRegist.jsp:L12 | L122 |
| CPW_00313 | 대외활동 사후신고 등록 | 현업 | N | CPS_060202_03 | CpclBcsAfterServiceImpl | cpcl/bcsafter/CpclBcsAfterRegist.jsp:L15 | L124 |
| CPW_00314 | 대외활동 사후신고 검토 | 관리 | N | CPW_060202_03 | CpclBcsAfterExmntServiceImpl | cpcl/bcsafter/CpclBcsAfterExmntRegist.jsp:L12 | L126 |
| CPW_00315 | 서약서 계획 | 관리 | N | CPW_070502_03 | OathPlanServiceImpl | cobz/oath/OathPlanRegist.jsp:L13 | L129 |
| CPW_00316 | 설문 계획 상세조회 | 관리 | Y | CPW_070602_03 | QustnrPlanServiceImpl | cobz/qustnr/QustnrPlanRegist.jsp:L14 | L132 |
| CPW_00321 | 정보공유 요청 | 현업 | N | CPS_060301_03 | CpclCnrsServiceImpl | cpcl/cnrs/CpclCnrsRegist.jsp:L14 | L136 |
| CPW_00322 | 정보공유 검토승인 | 현업 | N | CPW_060301_03 | CpclCnrsExmntServiceImpl | cpcl/cnrs/CpclCnrsExmntRegist.jsp:L12 | L138 |
| CPW_00331 | 클린계약 계약결과 보고 | 현업 | N | CPW_070202_03 | CpcnCtrtRsltReprtServiceImpl | cpcn/ctrtrsltreprt/CpcnCtrtRsltReprtRegist.jsp:L14 | L142 |
| COM_00001 | 위임 신청 | 현업 | Y | COM_010402_03 | MndtServiceImpl | cosy/mndt/MndtRegist.jsp:L17 | COMSOL BASIS L125 |
| DEV_00001 | (개발 샘플) | - | - | - | SampleServiceImpl | dev/sample/SampleRegist.jsp:L32 | **미등록** |

- 결재종류 51개(CPW_*)는 모두 결재선 include JSP와 콜백 클래스가 1:1로 대응합니다. 출처의 연결 리소스(CNNC_RSC_ID) 접두어가 CPC/CPI/CPM/CNF인 6건은 메뉴 계층 확인 필요.
- **콜백만 있고 결재 종류에 등록되지 않은 클래스 4개**: CpauPlanServiceImpl(L132), CpcaPlanServiceImpl(L156), CpiaPlanServiceImpl(L156), CpiaTargetUserServiceImpl(L74). 앞의 3개는 getSanctnId/comSanctn 호출이 주석 처리됨(예: cpau/plan/CpauPlanServiceImpl.java:L27-30). 결재 엔진에서 호출될 경로 없음 → TO-BE 이관 대상에서 제외 여부 확인 필요.
- 56개 콜백 모두 결재 상태 COM_011_001~005만 매핑하고 **COM_011_006(승인반려)은 매핑하지 않음** (전수 grep). 엔진은 승인반려 때 콜백을 호출하지 않으므로(10.4) AS-IS에서는 발생 경로가 없음.

### (4) 결재 수행 include(`/sanctn/incSanctn.do`) 사용 JSP — 88개

폴더(개수): cobz/oath(1) cobz/qustnr(1) cosy/mndt(1) cpad/acptnc(2) cpad/asoc(1) cpad/dlbrtsttus(1) cpad/dscndta(1) cpad/requst(3) cpau/exc(2) cpau/targetuser(2) cpca/exc(2) cpca/report(1) cpca/targetuser(2) cpcc/expln(3) cpcc/result(1) cpcl/bcsafter(3) cpcl/bcsbefore(3) cpcl/cnrs(2) cpcl/comm(3) cpcl/mtg(3) cpcl/satacnut(2) cpcl/satbefore(2) cpcl/satbeforeresult(2) cpcl/satexc(3) cpcl/satplan(1) cpcm/exmnt(1) cpcm/inqire(1) cpcm/regist(2) cpcm/sttus(1) cpcn/ctrtrslt(2) cpcn/ctrtrsltreprt(1) cpdl/reqest(1) cpdl/sttus(1) cpia/exc(2) cpic/expln(3) cpic/result(1) cpjs/lglcheck(1) cpjs/lglreqest(1) cpjs/lglresult(1) cpml/regist(2) cpml/sttus(1) cpoc/flmg(1) cpoc/flpmn(1) cpoc/planrprt(1) cpoc/resultrprt(1) cprs/exc(2) cprs/plan(1) cprs/report(1) cprt/compt(1) cprt/rcept(1) cprt/report(2) cprt/result(2) cpst/exmnt(1) cpst/extrnl(1) cpst/reqest(1) dev/sample(1). 대표 예: {J}/cprt/rcept/CprtRceptView.jsp:L7-9 (`psanctnId`만 전달).

### (5) 메뉴·호출 경로별 동작 분기

| 구분 | 같은 URL | 분기 파라미터 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 결재 대기 vs 진행현황 | /sanctn/view.do → 업무 상세 → /sanctn/incSanctn.do | sanctnPageTy = WT(대기 목록) / PG(진행현황 목록) / 없음(업무 화면 직접 조회) | WT·PG면 calPage=true → 승인·전결·반려·회수 버튼 계산 + 공람일자 기록. 없으면 결재 정보만 표시 | SanctnWaitList.jsp:L80-95, SanctnList.jsp:L95-112, {S}/SanctnVO.java:L95-100, {S}/SanctnController.java:L104-108 |
| 진행현황 vs 메인 진행 바로가기 | /sanctn/search.do | sanctnSttusCdId=COM_011_003 (메인 "진행") | 진행 문서만 필터 | IncToDoList.jsp:L123-127, {X}/SanctnMapper.xml:L122-124 |
| 관리부서 vs 현업 메뉴 | 모든 /sanctn/* | 없음 | **메뉴별 분기 없음.** 목록은 세션 사용자(suserId)가 결재자·공람자·위임 대리자·업무담당자로 포함된 문서 전체 | {X}/SanctnMapper.xml:L8-64 |
| 결재 화면 스타일 | incSanctnLine.do / incSanctn.do | Globals.SanctnStyle (L: 리스트형 / 그 외: 기본형) | IncSanctnLine.jsp·IncSanctn.jsp(L) 또는 IncSanctnLineBase.jsp·IncSanctnBase.jsp | {S}/SanctnController.java:L72-73, L99-100, blueit/cpms/src/main/resources/egovProps/globals.properties:L82 |
| 결재 처리 종류 | /sanctn/ajaxSanctnProcs.do | sanctnProcsCdId = COM_010_001 결재 / 002 전결 / 003 반려 / 004 회수 | 10.2 상태 전이 참조 | {S}/SanctnController.java:L206-216 |
| 알림 링크 메뉴 | 알림 양식(TB_COSY_TRSM_FORM) | - | 결재 알림 양식 COM_001~005가 **현업 메뉴(COM_920101/920102)만** 링크 → 관리부서 사용자도 현업 메뉴로 이동 (확인 필요) | blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L143-151 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 줄임: {S}=blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn, {G}=blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic, {X}=blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/sanctn, {J}=blueit/cpms/WebContent/WEB-INF/jsp |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — SanctnController (사용 메뉴 4개) + 사내 결재 엔진(SanctnService 외) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 결재 JSP 8개(SanctnList, SanctnView, IncSanctnLine(Base), IncSanctn(Base), FindSanctnGroup 일부)는 React 공통 결재 컴포넌트로 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | SanctnController(246줄), SanctnService(91)/SanctnServiceImpl(713), SanctnMapper(19)+SanctnMapper.xml(357), SanctnUserService(30)/Impl(70)/Mapper(18)+XML(188), SanctnDsplayService(17)/Impl(40)/Mapper(10)+XML(51), SanctnOpnService(13)/Impl(29)/Mapper(10)+XML(56), SanctnVO(241), ParamSanctnVO(142), SanctnKndService.view(String)(읽기 전용 의존) |
| 제외 범위 | SanctnWaitController(별도 문서), SanctnGroupController(별도 문서), SanctnKndController(`/cosy/sanctnknd/*`, 결재 종류 관리 — 의존만 기술, {S}/SanctnKndController.java:L25), FindController의 `/find/sanctn/*` 결재자 찾기 팝업(blueit/cpms/src/main/java/com/tyli/cpms/cocm/find/FindController.java:L81), 알림 모듈 TrsmUtil·위임 모듈 MndtService 내부 |
| 전환 원칙 | 결재 업무 규칙(결재선·상태 전이·문서번호·위임·업무담당자 결재)은 유지하고, **리플렉션 기반 결합(요청 파라미터로 getter 이름 지정, DB의 클래스명·메서드명으로 콜백)** 은 인터페이스·이벤트 기반으로 대체 |
| 전제 조건 | TB_COSY_SANCTN* 스키마·코드(COM_008~COM_011) 변경 없음, 운영 결재 데이터 그대로 사용 |
| 제약 사항 | 업무 프로그램 56개가 콜백 계약에 묶여 있으므로 엔진 TO-BE API는 업무 전환과 같은 일정에 제공. 진행 중 결재 문서는 전환 시점에 그대로 이어서 처리 가능해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 결재(SANCTN) | 업무 문서 1건에 대한 결재 1건. TB_COSY_SANCTN, PK SANCTN_ID (SI_0000000001) |
| 결재 종류(SANCTN_KND) | 업무 유형별 결재 설정. 문서번호 규칙, 1인결재 허용, 연결 화면, 콜백 클래스·메서드 |
| 결재선 | 결재자 순서. TB_COSY_SANCTN_USER(SORT_SN 1 = 기안자) |
| 공람(DSPLAY) | 참조자. TB_COSY_SANCTN_DSPLAY. 결재 승인 시 COM_007 알림 대상 |
| 전결 | 현 결재자가 이후 결재자를 건너뛰고 완료 처리 (COM_010_002) |
| 회수 | 기안자가 1승인자 처리 전 되돌림 (COM_010_004) |
| 승인반려 | 결재 완료 후 업무(관리부서)가 반려하며 결재 상태를 COM_011_006으로 바꾸는 것 (COM_010_005) |
| 콜백(sanctnAfterCall) | 결재 처리 후 업무 ServiceImpl의 상태 동기화 메서드 |
| 위임 | TB_COSY_MNDT. 결재권한 위임(COM_019_002) 완료(COM_021_005) 기간 중 대리자가 결재 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | {S}/SanctnServiceImpl.java:L9-10 (ServletContext, HttpServletRequest), {S}/SanctnController.java:L9 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3, `<c:import>` include | 제거 (REST + React 공통 컴포넌트) | 제거 | 업무 JSP 141곳이 include |
| DB | Oracle | 동일 | 유지 | MERGE, ROWNUM 등 사용 (6.2) |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | VO 기본값으로 세션 사용자 ID/부서(CommonVO.suserId·sdeptId = CommonUtil.getUserId()/getDeptId(), blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L135). 결재 엔진이 ApplicationContext를 `request.getSession().getServletContext()`로 얻음 ({S}/SanctnServiceImpl.java:L691-692) |
| include 구조 | 업무 JSP가 `<c:import>`로 결재 Controller를 서버 내부 include → 원 요청 파라미터가 결재 Controller에 그대로 전달됨 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cosy.sanctn | 결재 엔진 + 결재함·결재선 그룹·결재 종류 화면 | 27 (이 문서 범위 16) | Controller 4개 중 SanctnController만 이 문서 |
| com.tyli.cpms.cosy.generic | GenericController/GenericServiceImpl (결재 자동 호출 지점) | 3 | 공통 베이스 |
| com.tyli.cpms.cosy.mndt | 위임 (대리자 조회 agentUserIdArr) | 의존 | {S}/SanctnServiceImpl.java:L601-605 |
| com.tyli.cpms.cosy.util.TrsmUtil | 알림(메일·메신저) 발송 Thread | 의존 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 16 (Controller 1, Service 4+Impl 4, Mapper 4, VO 2, 의존 SanctnKndService 1) | |
| Controller 수 / URL 수 | 1 / 자체 3 + 오버라이드 1 + 상속 22 | 화면 사용 6개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 4 / 23 + sql조각 2 (SanctnMapper 8, SanctnUser 8, SanctnDsplay 4, SanctnOpn 3) + SanctnKndMapper.view·selectSanctnLnList 2 | MyBatis |
| JSP 수 | 6 (SanctnList, SanctnView, IncSanctnLine, IncSanctnLineBase, IncSanctn, IncSanctnBase) | 업무 JSP 141곳이 include |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, fdl.idgnr, fdl.property, psl.dataaccess) | 미확인 | BaseException/EgovBizException, EgovIdGnrService(SANCTN_ID), EgovPropertyService, EgovMap | 자체 예외, 채번 컴포넌트, @ConfigurationProperties, DTO | - | 대체 | {S}/SanctnServiceImpl.java:L26-29 |
| 2 | mybatis + mybatis-paginator | 미확인 | Mapper, PageBounds | mybatis-spring-boot-starter + 자체 페이징 | Boot 호환 | 변경 | |
| 3 | Spring Web (WebApplicationContextUtils) | 3.2 | 콜백 Bean 조회 | ApplicationContext 주입 또는 레지스트리 | Boot 관리 | 대체 | {S}/SanctnServiceImpl.java:L14, L692 |
| 4 | JSTL `<c:import>` | 미확인 | 업무 화면 include | 제거 | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| (공통 기준선 참조) | 미확인 | WEB-INF/lib 미보유로 버전 미확인 | 공통 문서 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 결재 엔진은 사내 소스로 구현(외부 결재 시스템 연동 없음) | Y | - | 검색: sanctn 패키지 import에 외부 결재 API 없음 |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Servlet | action | DispatcherServlet | *.do → /sanctn/*.do | REST /api/approvals/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* (REQUEST 디스패치만 — include는 필터 미적용, 확인 필요) | SecurityFilterChain | web.xml:L101 |
| Filter | HTMLTagFilter | 사내 XSS 필터 | 결재 의견(sanctnOpnCn) 치환 | 출력 이스케이프 정책 결정 | web.xml:L51 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-idgen.xml | sanctnIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.SANCTN_ID, blockSize 1) + sanctnStrategy (prefix SI_, 10자리, 0 채움) | SANCTN_ID 채번 | 같은 테이블을 쓰는 자체 채번 컴포넌트(행 잠금) 또는 시퀀스 | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L21-33 |
| context-properties.xml | propertiesService: sanctnStyle, sanctnSignTy, sanctnLogicAt | 결재 화면 형태·서명·저장 차단 | @ConfigurationProperties("app.approval") | 대체 | blueit/cpms/src/main/resources/spring/context-properties.xml:L23-25 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, aop:config (proxy-target-class 미지정 → 인터페이스가 있으면 JDK 동적 프록시) | 결재 처리·콜백·알림 스레드 기동이 한 트랜잭션 | @Transactional + 이벤트 (6.3, 10.5) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L24-39 |
| context-security.xml | sqlRolesAndUrl: SECU_AT='Y'인 자원만 권한 매핑 | /sanctn/* 자원은 SECU_AT='N' → 권한 검사 대상 아님 | 8장 | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-135 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.SanctnStyle | L | 결재 화면 리스트형(L)/기본형 | app.approval.style | L82 |
| globals.properties | Globals.SanctnSignTy | N | 결재란 서명 이미지(I)/이름(N) | app.approval.sign-type | L84 |
| globals.properties | Globals.SanctnLogicAt | **N** | 결재 진행·완료 문서의 업무 저장/삭제 차단 여부. 주석: "개발시만 N으로 셋팅" | **제거 (항상 차단)** — REQ-SEC-006 | L85-86. 운영 파일에 N → 차단 비활성 상태로 배포됨 (globals_dev/local에는 키 없음, 확인 필요) |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | globals*.properties + Spring profile(datasource) | application-{profile}.yml |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 클래스 수 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| EgovAbstractServiceImpl (GenericServiceImpl 경유) | 상속 | 4 (Sanctn/User/Dsplay/Opn ServiceImpl) | 서비스 공통 | 상속 제거, 결재 엔진 전용 서비스 | 중 |
| EgovIdGnrService | 주입 | 1 | SANCTN_ID 채번 ({S}/SanctnServiceImpl.java:L34-35, L89) | 자체 채번 컴포넌트 | 중 |
| EgovPropertyService | 주입 | 2 | sanctnStyle/SignTy/LogicAt ({S}/SanctnController.java:L71-72, {S}/SanctnServiceImpl.java:L116) | @ConfigurationProperties | 하 |
| EgovMessageSource | 주입 | 2 | 결재 메시지(sanctn.apprv 등) | MessageSource | 하 |
| EgovMap | 사용 | 전 클래스 | 결재자·공람자·의견 행, **콜백 인자** ({S}/SanctnServiceImpl.java:L676) | 타입 DTO (ApprovalLineItem, ApprovalResult) | 상 (업무 56개 영향) |
| BaseException / EgovBizException | 사용 | 전 클래스 | 오류 코드 문자열 접두어(GenericCode.ERROR_CD)로 메시지 분기 ({S}/SanctnController.java:L219-233) | 예외 타입 계층(ApprovalStateException 등) | 중 |
| EgovWebUtil.getNewArray | 정적 호출 | 1 | 요청 배열 파라미터 복사 ({S}/SanctnServiceImpl.java:L171, L209-213) | DTO 바인딩 | 하 |
| AnnotationCommandArrayArgumentResolver | 설정 | - | 배열 파라미터 | 제거 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| ID 생성 (EgovTableIdGnrServiceImpl) | egovframework.rte.fdl.idgnr | N (설정만) | SANCTN_ID | 자체 구현 | 6.4 |
| (결재 공통컴포넌트) | - | - | - | - | eGov 표준 결재 컴포넌트가 아닌 사내 자체 구현 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정 따름) | 공통 기준선 |
| 결재 엔진 구조 | ① AS-IS 리플렉션 유지 ② 인터페이스 콜백 ③ 이벤트 | **②+③ 권장** (10.6) | 리플렉션은 컴파일 검증 불가·프록시 방식 의존·요청 파라미터 변조에 취약 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI(운영/개발)·DBCP(로컬) | 공통 기준선 | Hikari | sanctnIdGnrService도 같은 dataSource 사용 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cosy/sanctn/SanctnMapper.xml | MyBatis | SanctnMapper | 8 + sql조각 2 (+주석 처리 1) | MERGE INTO … USING DUAL, ROWNUM=1, NVL, SYSDATE, TO_CHAR/TO_DATE/TO_NUMBER, LPAD, `\|\|`, CASE, UNION | namespace 유지, MERGE는 유지 또는 select→insert/update 분리 | 상 | {X}/SanctnMapper.xml |
| cosy/sanctn/SanctnUserMapper.xml | MyBatis | SanctnUserMapper | 8 (resultMap collection 1) | ROWNUM=1, MAX() OVER(PARTITION BY), NVL, SYSDATE, TO_CHAR | 유지, EgovMap→DTO | 중 | {X}/SanctnUserMapper.xml |
| cosy/sanctn/SanctnDsplayMapper.xml | MyBatis | SanctnDsplayMapper | 4 | SYSDATE, TO_CHAR | 유지 | 하 | {X}/SanctnDsplayMapper.xml |
| cosy/sanctn/SanctnOpnMapper.xml | MyBatis | SanctnOpnMapper | 3 (+주석 처리 insert 1) | SYSDATE, TO_CHAR | 유지 | 하 | {X}/SanctnOpnMapper.xml |
| cosy/sanctn/SanctnKndMapper.xml (의존) | MyBatis | SanctnKndMapper | view, selectSanctnLnList만 사용 | NVL | SanctnKnd 문서 범위 | 하 | {X}/SanctnKndMapper.xml:L51, L144 |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| comSubQuery (sql) | 조각 | TB_COSY_SANCTN_USER, _DSPLAY, TB_COSY_MNDT(_KND), TB_COBZ_JOBCHRG(_USER), TB_COSY_SANCTN | list, sanctnCntView | TO_CHAR(SYSDATE,'YYYYMMDDHH24MISS'), `\|\|`, UNION, CASE 우선순위 매핑 후 MAX | 없음 | 사용자별 결재 대상: 결재자 ∪ 공람자 ∪ 위임 대리자 ∪ 업무담당자. 상태를 우선순위 숫자로 바꿔 MAX → 진행(COM_009_003) 최우선. **#{suserId}를 VO에서 받음** (8.2) | {X}/SanctnMapper.xml:L8-64 |
| list | select EgovMap | TB_COSY_SANCTN, _KND, TB_COSY_RSC, TB_COSY_CODE, TB_COSY_PSN_USER + comSubQuery | list.do/search.do (GenericServiceImpl.list) | TO_CHAR(UPD_DT,'YYYY'), `'%'\|\|UPPER()\|\|'%'` | 없음 | 작성(001)·회수(002) 제외. sanctnPageTy=WT면 진행 결재자만 | {X}/SanctnMapper.xml:L70-130 |
| view | select SanctnVO | TB_COSY_SANCTN, _KND, TB_COSY_RSC, _USER, TB_COSY_MNDT(_KND), TB_COBZ_JOBCHRG(_USER) | incSanctn.do, sanctnProcs, comSanctn, sanctnSave, sanctnProcsAfter, ajaxView.do | ROWNUM=1, TO_CHAR(SYSDATE) | 없음 | 현 결재자(NOW_SANCTN_USER_ID/SN), 위임 대리자, 업무담당자, LAST_SANCTN_SN 계산 → 권한 판정 근거 | {X}/SanctnMapper.xml:L133-200 |
| sanctnDocNo | (주석 처리) | - | - | - | - | 구 문서번호 규칙 | {X}/SanctnMapper.xml:L203-220 |
| sanctnMaxNo | select String | TB_COSY_SANCTN_KND, TB_COSY_SANCTN | sanctnSave(1인결재), sanctnProcs(완료) | NVL(MAX(TO_NUMBER())+1,1), TO_CHAR(date, NVL(SANCTN_DOC_STDR,'YYYY')) | 없음 | **MAX+1 채번** → 동시 완료 시 같은 번호 가능 (6.4) | {X}/SanctnMapper.xml:L223-239 |
| sanctnDocNoQuery (sql) | 조각 | TB_COSY_SANCTN_KND | save, update | LPAD, TO_CHAR(SYSDATE, 포맷 컬럼), `\|\|` | 없음 | 접두어 위치 L/C/R 규칙. 첫 WHEN `NVL(#{sanctnMaxNo},'') = ''`는 Oracle에서 ''=NULL이라 **항상 거짓(죽은 분기)** | {X}/SanctnMapper.xml:L242-257 |
| save | MERGE | TB_COSY_SANCTN | sanctnSave, **상속 save.do/ajaxSave.do** | MERGE … USING DUAL, SYSDATE | 없음 | 완료(005)면 문서번호·완료일시 기록. UPD_USER_ID=#{suserId} | {X}/SanctnMapper.xml:L262-291 |
| update | update | TB_COSY_SANCTN | sanctnProcs, **상속 update.do/ajaxUpdate.do** | SYSDATE | 없음 | 조건 `sanctnDocNo != null`은 VO 기본값 ""로 항상 참. 승인반려(006)면 문서번호 초기화(`= ''` → NULL) | {X}/SanctnMapper.xml:L294-309 |
| delete | delete | TB_COSY_SANCTN | deleteSanctnAll, **상속 delete.do/ajaxDelete.do** | - | 없음 | 물리 삭제 | {X}/SanctnMapper.xml:L312-315 |
| sanctnCntView | select EgovMap | TB_COSY_SANCTN + comSubQuery | IncMenuController (메뉴 배지) | NVL, SUM(CASE) | 없음 | 대기/진행 건수 | {X}/SanctnMapper.xml:L319-335 |
| drafterInfo | select EgovMap | TB_COSY_SANCTN, _KND, _USER, TB_COSY_PSN_USER_HIST | getDrafterInfo (알림 본문) | **TO_DATE(C.SANCTN_DT,'YY-MM-DD')** — SANCTN_DT는 DATE 컬럼 → NLS_DATE_FORMAT에 따라 암묵 변환 후 재파싱 (결함 의심) | 없음 | | {X}/SanctnMapper.xml:L337-357 |
| SanctnUser.list | select (resultMap sanctnLnUser) | TB_COSY_SANCTN_USER, TB_COSY_CODE×3, TB_COSY_PSN_USER_HIST×2, TB_COSY_SANCTN_OPN, TB_COCM_FILE | incSanctnLine/incSanctn, sanctnProcs | MAX() OVER(PARTITION BY), ROWNUM=1(조인 조건 안), `\|\|` | 없음 | 결재자별 최신 의견·서명 이미지 + 업무담당자 목록(collection select) N+1 | {X}/SanctnUserMapper.xml:L4-65 |
| selectSanctnLnUserList | select | TB_COSY_SANCTN_LN, TB_COBZ_JOBCHRG(_USER), TB_COSY_PSN_DEPT, TB_COSY_PSN_USER_HIST | incSanctnLine.do (기본 결재선) | 스칼라 서브쿼리, MIN | 없음 | 결재선 유형 COM_017_001 업무담당자 / 002 부서장 / 003 부서담당자. #{sdeptId}를 ParamSanctnVO에서 받음 | {X}/SanctnUserMapper.xml:L67-104 |
| selectJobChrgUserList | select | TB_COBZ_JOBCHRG, _USER, TB_COSY_PSN_USER_HIST | resultMap collection | - | 없음 | | {X}/SanctnUserMapper.xml:L106-123 |
| SanctnUser.insert | insert | TB_COSY_SANCTN_USER | insertSanctnUser | NVL, SYSDATE | 없음 | 완료(기안자)면 실결재자·결재일시 기록 | {X}/SanctnUserMapper.xml:L125-137 |
| SanctnUser.update | update | TB_COSY_SANCTN_USER | sanctnProcs | NVL, SYSDATE | 없음 | 회수·반려·완료만 결재일시. nowSn 있으면 SORT_SN 조건 | {X}/SanctnUserMapper.xml:L140-155 |
| sanctnUserProcs | update | TB_COSY_SANCTN_USER | 전결(SORT_SN≥nowSn), 회수(≥1) | NVL | 없음 | | {X}/SanctnUserMapper.xml:L158-167 |
| SanctnUser.delete | delete | TB_COSY_SANCTN_USER | deleteSanctnCom | - | 없음 | | {X}/SanctnUserMapper.xml:L169-172 |
| trsmSanctnUserList | select | TB_COSY_SANCTN_USER, TB_COSY_PSN_USER | trsmSanctnUserArr (업무 6개) | - | 없음 | 완료된 기안·결재자 중 재직 내부 사용자 | {X}/SanctnUserMapper.xml:L175-188 |
| SanctnDsplay.list / insert / update / delete | select/insert/update/delete | TB_COSY_SANCTN_DSPLAY (+ PSN_USER_HIST) | incSanctn(공람일자), insertDsplayUser, getSanctnCcUserIdArr | TO_CHAR, SYSDATE | 없음 | PK(SANCTN_ID, DSPLAY_USER_ID) → 공람자 중복 지정 시 PK 위반 | {X}/SanctnDsplayMapper.xml:L5-24, L26-32, L35-45, L47-50 |
| SanctnOpn.list / insert / delete | select/insert/delete | TB_COSY_SANCTN_OPN (+ PSN_USER, SANCTN_USER, CODE) | incSanctn, sanctnProcs, insertSanctnUser | TO_CHAR, SYSDATE | 없음 | 의견 순번 = 결재 순번(nowSn), PK(SANCTN_ID, SANCTN_OPN_SN) | {X}/SanctnOpnMapper.xml:L5-29, L44-50, L52-55 |

- GenericMapper에 선언됐지만 SanctnMapper.xml에 없는 id: `insert`, `duplchk`, `updateSttus` ({G}/GenericMapper.java:L17-25). 상속 insert.do/ajaxInsert.do/ajaxDuplChk.do/updateSttus.do/ajaxUpdateSttus.do는 BindingException(Controller가 삼키고 실패 메시지). 반대로 **save/update/delete는 XML에 있어 상속 URL로 결재 상태를 직접 바꿀 수 있음** (7.1, 8.2).
- **SQL Injection 위험 (`${}`)**: sanctn Mapper XML 6개 전수 검색 0건. 정렬 파라미터(orderSegment 등)는 공통 페이징 이슈로 공통 문서 참조.
- SANCTN_DOC_NO 생성 규칙이 SQL 조각(sanctnDocNoQuery)에만 있어 Java 테스트 불가 → TO-BE에서 Java 규칙 클래스로 옮길지 결정 (REQ-DAT-005).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, execution(* com.tyli.cpms..*Impl.*(..)) | SanctnServiceImpl 전 메서드 + GenericServiceImpl @Transactional | 결재 명령 서비스에 @Transactional, 조회 readOnly | context-transaction.xml:L24-39, {G}/GenericServiceImpl.java:L26 |
| 업무 저장 + 결재 등록 | 업무 ServiceImpl.save/insert/update 트랜잭션 안에서 getSanctnId → 업무 mapper → comSanctn → sanctnSave → (1인결재면) 콜백 | 한 트랜잭션 | 유지 (같은 트랜잭션에서 결재 등록) | {G}/GenericServiceImpl.java:L95-133 |
| 결재 처리 + 콜백 | ajaxSanctnProcs → sanctnProcs → 결재자·결재 UPDATE → 의견 INSERT → **업무 콜백(리플렉션, 업무 트랜잭션에 참여)** → 알림 스레드 start | 한 트랜잭션. 콜백 예외는 BaseException으로 감싸 전체 롤백 | 콜백은 같은 트랜잭션(동기 리스너), 알림은 AFTER_COMMIT | {S}/SanctnServiceImpl.java:L305-528, L707-711 |
| 알림 | TrsmUtil extends Thread → start() 즉시 별도 스레드 | 트랜잭션과 무관. 콜백 이후 예외·커밋 실패 시에도 이미 발송 | @TransactionalEventListener(AFTER_COMMIT) + @Async | {S}/SanctnServiceImpl.java:L265-267, L510-523 |
| 예외 삼킴 | getSanctnUserId/getDrafterInfo/getSanctnAgentUserIdArr/getSanctnCcUserIdArr가 예외를 삼키고 ""/null 반환 | getDrafterInfo가 null이면 이후 `changeMap.put`에서 NPE → 결재 전체 롤백 | 명시적 Optional·검증 | {S}/SanctnServiceImpl.java:L573-593, L260-261, L489-491 |
| 동시성 | 결재 상태 확인(view) → UPDATE 사이에 잠금 없음 | 두 결재자(본인·대리자·업무담당자)가 동시에 승인하면 이중 처리 가능 | 상태 조건부 UPDATE(낙관적 잠금) 또는 SELECT FOR UPDATE | {S}/SanctnServiceImpl.java:L309, L348, {X}/SanctnUserMapper.xml:L150-154 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| SANCTN_ID | EgovTableIdGnrServiceImpl, prefix SI_ + 10자리. 업무 VO의 결재ID getter가 빈 값일 때만 채번 → 업무 VO setter로 주입 | TB_COCM_IDGEN (TABLE_NAME='SANCTN_ID') | 같은 테이블 기반 자체 채번(행 잠금 + 별도 트랜잭션) 또는 DB 시퀀스. 출처 context-idgen.xml:L21-33, {S}/SanctnServiceImpl.java:L73-100 |
| SANCTN_MAX_NO (문서 일련번호) | 결재 완료 시 SELECT MAX+1 (결재 종류별 또는 전체, 연/연월 기준) | TB_COSY_SANCTN | 채번 테이블 + 행 잠금 (동시 완료 중복 방지). 승인반려 후 재완료 시 기존 번호 재사용 ({S}/SanctnServiceImpl.java:L175-181, L454-460) |
| SANCTN_DOC_NO | sanctnDocNoQuery: 접두어(L/C/R 위치)+연(월)+'-'+LPAD(MAX_NO, 자리수) | TB_COSY_SANCTN_KND 설정 | Java 규칙 클래스 + 단위 테스트 |
| SANCTN_USER.SORT_SN | 요청 배열 순서 i+1 | PK(SANCTN_ID, SORT_SN) | 유지 |
| SANCTN_OPN_SN | 기안 의견 1, 결재 의견 = 현 결재 순번(nowSn). selectKey MAX+1 방식은 주석 처리 | PK(SANCTN_ID, SANCTN_OPN_SN) | 유지 (회수 의견이 nowSn=2로 저장되는 점 확인 필요) ({S}/SanctnServiceImpl.java:L250, L476, {X}/SanctnOpnMapper.xml:L31-43) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

SanctnController는 `@RequestMapping("/sanctn/*")`, `GenericController<SanctnVO, SanctnService>` 상속, 뷰 경로 `/cosy/sanctn` + 접두어 `Sanctn` ({S}/SanctnController.java:L27-48). 아래는 URL별 정리입니다.

**(가) 화면에서 쓰는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| SanctnController | /sanctn/incSanctnLine.do | GET (c:import include) | String (뷰, Tiles 없음) | cosy/sanctn/IncSanctnLine.jsp 또는 IncSanctnLineBase.jsp. model: sknd(결재종류+결재선), llist(기본 결재자), slist(기존 결재자), dlist(공람자), addlist(추가 결재) | 업무 등록 JSP 53곳 (공유 현황 (3)) | `GET /api/approvals/templates/{kindId}` (결재선 기본값) + `GET /api/approvals/{sanctnId}/line` | 변경 | {S}/SanctnController.java:L65-82 |
| SanctnController | /sanctn/incSanctn.do | GET (include) | String (뷰) | IncSanctn.jsp 또는 IncSanctnBase.jsp. model: sinfo(결재+버튼 권한), sknd, slist, dlist, olist(의견), addlist. calPage면 공람일자 UPDATE(조회가 쓰기 수행) | 업무 상세 JSP 88곳 | `GET /api/approvals/{sanctnId}` (결재 정보·가능 동작) + `POST /api/approvals/{sanctnId}/read` (공람 확인, 조회와 분리) | 변경 | {S}/SanctnController.java:L92-119 |
| SanctnController | /sanctn/ajaxSanctnProcs.do | POST (ajax) | JsonView (ModelAndView) | resultCd, message | IncSanctn.jsp:L312-321, IncSanctnBase.jsp:L307 | `POST /api/approvals/{sanctnId}/actions` body `{action: APPROVE\|DELEGATE_APPROVE(전결)\|REJECT\|WITHDRAW, opinion}` | 변경 | {S}/SanctnController.java:L196-237 |
| SanctnController (상속) | /sanctn/list.do, /sanctn/search.do | GET/POST | String (Tiles) | tilessub/cosy/sanctn/SanctnList (SanctnList.jsp). list.do는 VO 초기화(addReference) | COM_910102, COM_920102, 메인 할 일 | `GET /api/approvals?box=all&status=&kindId=&year=&q=&page=` (사용자는 서버 세션에서만) | 변경 | {G}/GenericController.java:L143-164, SanctnList.jsp:L47 |
| SanctnController (오버라이드) | /sanctn/view.do | POST | String (Tiles 없음) | cosy/sanctn/SanctnView.jsp — 요청 파라미터 cnncRscPttrn을 `<c:import url>`로 서버 include | SanctnList.jsp:L112, SanctnWaitList.jsp:L95 | 제거 → 목록 API가 업무 화면 라우트 키(결재종류 연결 리소스)를 응답, 프론트가 라우팅 | 제거 | {S}/SanctnController.java:L50-55, {J}/cosy/sanctn/SanctnView.jsp:L5 |

**(나) 상속으로 생기지만 화면에서 쓰지 않는 URL (SanctnServiceImpl은 save/insert/update/delete를 재정의하지 않음 → GenericServiceImpl 동작)**

| URL | 실제 동작 | 결과 | TO-BE | 출처 |
|---|---|---|---|---|
| listAll.do, searchAll.do | service.list(vo) 페이징 없이 | SanctnList.jsp | 미생성 | {G}/GenericController.java:L174-193 |
| regist.do, modify.do | SanctnRegist 뷰 (JSP 없음) | Tiles 오류 | 미생성 | L228, L246 |
| **save.do, ajaxSave.do** | GenericServiceImpl.save → comFile·getSanctnId → **mapper.save(요청 VO)** → MERGE TB_COSY_SANCTN (SANCTN_STTUS_CD_ID, SANCTN_KND_ID, CNNC_PARAM, 완료면 문서번호) | **결재 상태·종류·연결 파라미터 위조 가능** (검증 폼 없음: validator/cosy/sanctn에 Sanctn.xml 없음) | 미생성 (REQ-WEB-002) | L273, L537, {G}/GenericServiceImpl.java:L95-107, {X}/SanctnMapper.xml:L262-291 |
| insert.do, ajaxInsert.do | mapper.insert 없음 | BindingException | 미생성 | L308, L572 |
| **update.do, ajaxUpdate.do** | mapper.update(요청 VO) → `UPDATE TB_COSY_SANCTN SET SANCTN_STTUS_CD_ID=#{…}` | **결재 상태를 임의 값(예: COM_011_005)으로 변경 가능**, 업무 콜백 없음 | 미생성 | L343, L607, {X}/SanctnMapper.xml:L294-309 |
| updateSttus.do, ajaxUpdateSttus.do | mapper.updateSttus 없음 | 실패 | 미생성 | L378, L642 |
| **delete.do, ajaxDelete.do** | comFile("D") → comSanctn("D", sanctnVriablNm 있으면 결재자·공람·의견까지) → mapper.delete → TB_COSY_SANCTN 삭제 | **임의 결재 문서 삭제 가능** | 미생성 | L407, L669, {G}/GenericServiceImpl.java:L142-146 |
| ajaxDuplChk.do | duplchk 없음 | 실패 | 미생성 | L436 |
| ajaxList.do, ajaxListAll.do | service.list(요청 VO) | JSON 목록 (suserId 위조 시 타인 결재함) | 미생성 | L472, L494 |
| ajaxView.do | service.view(요청 VO) → mapper.view | **임의 sanctnId의 결재 정보(CNNC_PARAM 포함) JSON** | 미생성 | L515 |
| exceldown.do / exceldownJxls.do / exceldownJsp.do | 빈 처리 / service.list → Jxls(템플릿명 VO에서) / SanctnExcel JSP(없음) | 목록 유출 가능, 템플릿명 요청 바인딩(확인 필요) | 미생성 | L697, L710, L739 |

**(다) URL별 처리 상세**

1. `/sanctn/incSanctnLine.do` (결재선 지정 include)
   - 입력: ParamSanctnVO(`psvo`) — psanctnKndId(필수), psanctnId(수정 시), psanctnVriablNm(기본 sanctnId), psanctnSjNm(제목 getter명), psanctnSttusNm(기본 sanctnSttusCdId), psanctnCnncNm(기본 cnncParam), psanctnHead/SubTitle, psanctnIdArr/HeadArr(추가 결재 표시, `;` 구분), pSanctnDelAt ({S}/ParamSanctnVO.java:L11-44).
   - 처리: 서명 타입·스타일 → SanctnKndService.view(kindId)(결재선 TB_COSY_SANCTN_LN 포함, 없으면 NPE) → 기본 결재자(selectSanctnLnUserList) → 기존 결재자·공람자 → 추가 결재 목록 → 머리글 메시지 변환(getMsgSource: 메시지 키가 아니면 ISO-8859-1→UTF-8 재해석) ({S}/SanctnController.java:L71-81, L123-154, {S}/SanctnKndServiceImpl.java:L22-28).
   - 출력 JSP가 hidden 필드로 **sanctnKndId, sanctnSjNm, sanctnSttusNm, sanctnCnncNm, sanctnVriablNm**, 결재자 배열(sanctnUserIdArr, sanctnUserBgndeArr, sanctnUserSeCdIdArr, markNmArr, jobChrgCdIdArr), 공람자 배열(dsplayUserIdArr, dsplayUserBgndeArr), 기안 의견(sanctnOpnCn)을 업무 form에 심음 → 업무 저장 요청에 실려 comSanctn이 읽음 ({J}/cosy/sanctn/IncSanctnLine.jsp:L7-11, L54-140).
   - 1인결재 허용(SANCTN_ONE_AT)·결재 인원(SANCTN_NMPR) 검사는 **JSP 스크립트에서만** (IncSanctnLine.jsp:L317-335). 서버 검증 없음.
2. `/sanctn/incSanctn.do` (결재 수행 include)
   - 입력: psanctnId, 원 요청의 sanctnPageTy(WT/PG).
   - 처리: sanctnService.view(sanctnId) → sanctnPageTy 설정 → calPage면 공람일자 UPDATE(세션 사용자가 공람자이고 DSPLAY_DT가 NULL인 행) → 결재종류·결재자·공람자·의견·추가 결재 ({S}/SanctnController.java:L102-117, {X}/SanctnDsplayMapper.xml:L35-45).
   - 버튼 권한은 SanctnVO 계산 getter: 승인 calApprv(결재 페이지 + 진행 + 세션 사용자가 현 결재자/위임 대리자/업무담당자), 전결 calDcrb(승인 가능 + 다음 결재자 있음), 회수 calRtrvl(결재 페이지 + 세션 사용자=UPD_USER_ID(상신자) + 진행 + 현 순번 2) ({S}/SanctnVO.java:L76-130).
   - **결재선에 없는 사용자도 psanctnId만 알면 결재 정보·의견 조회 가능** (조회 권한 검사 없음, 8.2).
3. `/sanctn/ajaxSanctnProcs.do` (결재 처리)
   - 입력: SanctnVO — sanctnId, sanctnKndId, sanctnProcsCdId, sanctnOpnCn, apprvAt/dcrbAt/rtrvlAt(화면이 계산한 값을 그대로 전송) (IncSanctn.jsp:L312-321).
   - 처리: 메시지 인자 결정 → `service.sanctnProcs(request, entity, true)` (메일 발송 true) → 성공/실패 메시지. 예외 메시지가 ERROR_CD로 시작하면 "처리 불가 상태" 메시지 ({S}/SanctnController.java:L200-236).
   - 서버 권한 판정은 sanctnProcs에서 DB 재조회(view, 세션 사용자 기준)로 수행되어 **유효함**. 클라이언트 플래그(apprvAt 등)는 추가 조건일 뿐이며 TO-BE에서 제거 (REQ-SEC-001).
   - 처리 후 화면은 sanctnPageTy에 따라 /sanctn/wait/list.do 또는 /sanctn/list.do로 이동 (IncSanctn.jsp:L262-266).
4. `/sanctn/list.do`, `/sanctn/search.do` (진행·참조 현황)
   - list.do는 addReference로 새 VO(세션 사용자 기본값), search.do는 요청 VO를 그대로 사용 → suserId 등 요청 바인딩 값이 SQL에 들어감 ({G}/GenericController.java:L143-163, {S}/SanctnController.java:L239-244 DISALLOWED_FIELDS 빈 배열).
5. `/sanctn/view.do`
   - SanctnVO.cnncRscPttrn(요청 파라미터)을 검증 없이 모델에 넣고 SanctnView.jsp가 `<c:import url="${cnncRscPttrn}">` 수행 → 업무 상세 화면을 결재 컨텍스트(sanctnId, sanctnPageTy, CNNC_PARAM 키=값)로 서버 include. **값이 `http://…`면 서버가 외부/내부 URL을 요청(SSRF), 컨텍스트 경로면 권한 검사 없이 임의 화면 include 가능** (확인 필요: include 디스패치에 Security 필터 미적용) ({S}/SanctnController.java:L53, {J}/cosy/sanctn/SanctnView.jsp:L5).

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /sanctn/{동작}.do + 업무 JSP include | /api/approvals/** REST |
| 요청 파라미터 | form + 업무 form에 심은 hidden 배열, getter 이름 문자열 | 업무 저장 API body에 `approval: {kindId(서버 고정), submit: bool, line:[{userId, bgnde, seCdId, markNm, jobChrgCdId}], viewers:[…], opinion}` DTO |
| 응답 형식 | JSP / jsonView {resultCd, message} | 공통 응답 {code, message, data}. 결재 정보 응답에 `allowedActions` 포함 |
| 오류 응답 | ERROR_CD 문자열 접두어 판정 | 409(상태 충돌: 이미 처리됨), 403(권한 없음), 422(결재선 규칙 위반) |
| 페이징 | PageBounds | page, size, total |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | - | include URL은 React 전환과 함께 폐기. 병행 기간 동안 결재 처리 API만 유지 여부 결정 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 확인(미인증이면 /login.do forward 후에도 true 반환 → 핸들러 계속 실행, 확인 필요), selectedMenuId 세션 저장, 요청 파라미터 전체 로그 | 전체 | Spring Security 인증 + 로그 마스킹 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS | Binder | 빈 배열 → 모든 필드 바인딩 허용 (suserId, sdeptId, sanctnSttusCdId 등) | /sanctn/* | DTO에 허용 필드만 | {S}/SanctnController.java:L239-244 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller가 예외를 잡고 메시지 코드로 변환 (ajaxSanctnProcs) | {S}/SanctnController.java:L219-233 | @RestControllerAdvice + ApprovalException 계층 |
| addSacntn·getDrafterInfo 등 예외 삼킴 | {S}/SanctnController.java:L179-183, {S}/SanctnServiceImpl.java:L587-591 | 명시적 처리 |
| 콜백 예외 → BaseException 래핑 | {S}/SanctnServiceImpl.java:L707-711 | 업무 예외를 원인 그대로 전달 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 서명 이미지 | 결재자 목록 SQL이 TB_COCM_FILE 경로(SIGN_FILE_IMG) 반환, Globals.SanctnSignTy=I일 때 표시 | - | 파일 API로 이미지 URL 제공 ({X}/SanctnUserMapper.xml:L35, L60-62) |
| 업로드 | 해당 없음 (상속 save/delete가 fileService.comFile 호출하나 화면 미사용) | - | 미생성 |
| 엑셀 | 상속 exceldown* (화면 미사용) | - | 미생성 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 정책 |
| 인증 전달 방식 | 세션 쿠키 유지 (공통 결정). 결재 엔진은 세션 사용자만 신뢰 |
| CSRF | 결재 처리 POST에 CSRF 토큰 필수 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | 세션 + egov-security | 공통 | 공통 기준선 |
| URL 권한 등록 | /sanctn/* 6개 자원 SECU_AT='N' → sqlRolesAndUrl에서 제외 → **로그인만 하면 호출 가능**. incSanctnLine/incSanctn·상속 URL은 자원 등록 자체가 없음 | 결재 API는 인증 필수 + 메서드 보안(결재 권한은 데이터 기준) | INSERT_COMSOL_MENU.sql:L413-418, context-security.xml:L102-135 |
| 결재 처리 권한 | 서버에서 DB 재조회로 판정: 현 결재자 또는 결재권한 위임(COM_019_002) 대리자 또는 업무담당자(TB_COBZ_JOBCHRG LAST_AT='Y') | 유지 (ApprovalPolicy 클래스로 분리, 단위 테스트) | {S}/SanctnServiceImpl.java:L321-336, {S}/SanctnVO.java:L76-110, {X}/SanctnMapper.xml:L158-198 |
| 결재 조회 권한 | 없음 (incSanctn.do, ajaxView.do) | 결재선·공람·위임 대리자·업무담당자·업무 화면 접근 권한자만 | {S}/SanctnController.java:L102 |
| 세션 사용자 | VO 기본값(CommonVO.suserId)이지만 요청 파라미터로 덮어쓰기 가능 | 서버 세션에서만 주입 | CommonVO.java:L126, {S}/SanctnController.java:L239-244 |

### 8.2 보안 취약점 점검

- [ ] **결재 상태 위조/삭제**: 상속 `/sanctn/save.do`, `update.do`, `delete.do`(+ajax*)가 동작하고 권한 등록이 없어 로그인 사용자가 임의 결재 문서의 상태(예: 완료), 결재 종류, CNNC_PARAM을 바꾸거나 삭제 가능. `/sanctn/wait/*`도 같은 SanctnService라 동일 ({G}/GenericController.java:L273, L343, L407, {X}/SanctnMapper.xml:L262-315). → REQ-WEB-002, REQ-SEC-007
- [ ] **1인 결재로 결재 우회**: comSanctn은 요청의 sanctnUserIdArr가 1명이면 즉시 완료(COM_011_005) + 업무 콜백(업무 상태 완료) 수행. SANCTN_ONE_AT='N' 종류도 서버 검사 없음 ({S}/SanctnServiceImpl.java:L170-182, L200-203). → REQ-SEC-004
- [ ] **결재 종류 변조**: sanctnKndId를 요청 파라미터에서 읽음 → 다른 종류로 바꾸면 완료 시 다른 업무 ServiceImpl의 콜백이 이 업무의 CNNC_PARAM으로 호출됨 ({S}/SanctnServiceImpl.java:L140, L695-706). → REQ-SEC-005
- [ ] **리플렉션 대상 변조**: sanctnVriablNm/sanctnSjNm/sanctnCnncNm/sanctnSttusNm(getter 이름)을 요청에서 받음 → 업무 VO의 임의 getter 호출, sanctnVriablNm을 빼면 결재 등록 없이 업무만 저장 ({S}/SanctnServiceImpl.java:L74-82, L108-138). → REQ-WEB-003
- [ ] **결재 진행·완료 문서 수정**: Globals.SanctnLogicAt=N이라 comSanctn의 진행/완료 저장·삭제 차단이 꺼져 있음 → 진행 중 문서를 업무 화면에서 다시 저장하면 결재선이 삭제·재생성(deleteSanctnCom→insert)되어 결재 이력 소실 ({S}/SanctnServiceImpl.java:L115-124, L196-198, globals.properties:L86). → REQ-SEC-006
- [ ] **타인 결재함 조회**: search.do/ajaxList.do에서 suserId를 요청으로 덮어써 다른 사용자의 결재 대상 목록 조회 (comSubQuery #{suserId}) ({X}/SanctnMapper.xml:L26-59). → REQ-SEC-003
- [ ] **결재 정보 IDOR**: incSanctn.do(include지만 직접 호출 가능), ajaxView.do로 임의 sanctnId의 결재선·의견·CNNC_PARAM 조회. → REQ-SEC-002
- [ ] **SSRF/임의 include**: /sanctn/view.do의 cnncRscPttrn → `<c:import>` ({J}/cosy/sanctn/SanctnView.jsp:L5). → REQ-SEC-008
- [ ] **승인반려 상태 검증 없음**: sanctnReturn(COM_010_005)은 현재 상태·처리자 검증 없이 COM_011_006으로 바꾸고 문서번호를 지움. 호출은 업무 서비스에서만 가능(Controller 미노출) ({S}/SanctnServiceImpl.java:L448-452, L531-556). → REQ-SEC-007
- [ ] XSS: 결재 의견은 HTMLTagFilter 치환 + JSP `<c:out>` (공통 정책)
- [ ] 오류 응답: 결재 실패 메시지에 클래스명·getter명 포함 가능 ({S}/SanctnServiceImpl.java:L128, L152) — 로그로만

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | sanctn 패키지에 @Scheduled·Quartz 없음 (grep 0건). 단 sanctnProcsAfter가 HttpServletRequest(세션)를 요구해 **배치에서 결재 처리 불가** ({S}/SanctnServiceImpl.java:L691) → TO-BE에서 request 의존 제거 (REQ-INT-001) |

## 10. 외부 연계 및 결재 엔진 상세

### 10.0 연계 요약

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 업무 콜백 | 업무 ServiceImpl 56개 | 송신(호출) | 리플렉션 | STTUS_CLASS_NM/STTUS_METHOD_NM | 결재 처리 시 | ApprovalCallback 인터페이스 + 이벤트 | 10.4, 10.6 |
| 알림 | TrsmUtil (메일·메신저) | 송신 | Thread | 알림 종류 COM_001~007 | 결재 처리 시 | NotificationService AFTER_COMMIT @Async | 10.5 |
| 위임 | MndtService | 조회 | Java | agentUserIdArr(COM_019_002, COM_021_005) | 알림 시 | 유지 | {S}/SanctnServiceImpl.java:L596-628 |

### 10.1 결재 저장 테이블

| 테이블 | PK | 주요 컬럼 | 쓰기 시점 | 출처 |
|---|---|---|---|---|
| TB_COSY_SANCTN | SANCTN_ID | SANCTN_KND_ID, SANCTN_MAX_NO, SANCTN_DOC_NO, SANCTN_SJ, SANCTN_STTUS_CD_ID(COM_011), SANCTN_COMPT_DT, CNNC_PARAM(1000), RGS/UPD_USER_ID | 저장 MERGE(sanctnSave), 상태 UPDATE(sanctnProcs), 삭제(deleteSanctnAll) | blueit/cpms/DATABASE/COMSOL/10.CREATE_ORACLE/CREATE_TB_COSOL.sql:L1134-1150 |
| TB_COSY_SANCTN_USER | SANCTN_ID, SORT_SN | SANCTN_USER_ID/BGNDE, SANCTN_USER_SE_CD_ID(COM_008 기안/결재/검토/합의), SANCTN_USER_STTUS_CD_ID(COM_009), SANCTN_PROCS_CD_ID(COM_010), MNDT_AT, REAL_SANCTN_USER_ID/BGNDE(실제 처리자), SANCTN_DT, MARK_NM, JOB_CHRG_CD_ID | 저장 시 전체 삭제 후 재입력, 처리 시 UPDATE | CREATE_TB_COSOL.sql:L1167-1184 |
| TB_COSY_SANCTN_DSPLAY | SANCTN_ID, DSPLAY_USER_ID | DSPLAY_USER_BGNDE, SORT_SN, DSPLAY_DT(공람일시) | 저장 시 재입력, incSanctn 조회 시 공람일시 | CREATE_TB_COSOL.sql:L1203-1212 |
| TB_COSY_SANCTN_OPN | SANCTN_ID, SANCTN_OPN_SN | SANCTN_USER_ID, SANCTN_OPN_CN(4000), RGS_DT/USER_ID | 기안 의견(저장), 결재 의견(처리) | CREATE_TB_COSOL.sql:L1224-1234 |
| (읽기) TB_COSY_SANCTN_KND / _LN | SANCTN_KND_ID / +SANCTN_LN_SN | 문서번호 규칙, ONE_AT, NMPR, CNNC_RSC_ID, STTUS_CLASS_NM, STTUS_METHOD_NM / 결재선 유형 | SanctnKnd 화면에서 관리 | CREATE_TB_COSOL.sql:L1075-1104, L1247-1264 |

- 결재 이력 테이블이 따로 없음: 재상신 때 결재자·공람·의견을 **삭제 후 재입력**하므로 이전 결재 회차의 반려 의견·처리자 기록이 사라짐 ({S}/SanctnServiceImpl.java:L196, L298-302). TO-BE에서 이력 보존 여부 결정 (REQ-DAT-008).

### 10.2 결재 상태(COM_011) 전이

코드: COM_011 문서 상태 001 작성 / 002 회수 / 003 진행 / 004 반려 / 005 완료 / 006 승인반려, COM_009 결재자 상태 001 대기 / 002 회수 / 003 진행 / 004 반려 / 005 완료, COM_010 처리 001 결재 / 002 전결 / 003 반려 / 004 회수 / 005 승인반려 (blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L115-137).

| 트리거 | 이전 상태 (검증) | 이후 문서 상태 | 결재자 테이블 변경 | 문서번호 | 콜백 | 알림 | 출처 ({S}/SanctnServiceImpl.java) |
|---|---|---|---|---|---|---|---|
| 업무 저장, 상신 아님(state=false) | 검증 없음 (SanctnLogicAt=Y일 때만 003·005 차단) | 001 작성 | 전체 삭제 후 재입력, 모두 COM_009_001 | - | 없음 | 없음 | L116-124, L166, L193-198 |
| 업무 저장, 상신(state=true), 결재자 2명 이상 | 동일 | 003 진행 | 기안자(1) COM_009_005/COM_010_001(실결재자·일시 기록), 1승인자(2) COM_009_003, 나머지 001 | - | **없음** (업무가 자체 저장으로 상태 변경) | COM_001 → 1승인자(+위임 대리자) | L166, L223-229, L258-269 |
| 업무 저장, 상신, 결재자 1명 | 동일 (SANCTN_ONE_AT 검증 없음) | 005 완료 | 기안자만 | 기존 MAX_NO 재사용 또는 신규 MAX+1, DOC_NO 생성 | 있음 (status 005) | 없음 | L173-181, L200-203 |
| 승인(COM_010_001), 중간 결재자 | 003 + 현 결재자/대리자/업무담당자 + 결재 페이지 | 003 진행 | 현 결재자 COM_009_005, 다음 결재자 COM_009_003 | - | 있음 (status 003) | COM_002 → 다음 결재자, COM_007 → 공람자 | L332-369, L516-524 |
| 승인, 마지막 결재자 | 동일 | 005 완료 | 현 결재자 COM_009_005 | MAX+1 | 있음 (005) | COM_005 → 기안자, COM_007 → 공람자 | L351-355 |
| 전결(COM_010_002) | 승인 조건 + 다음 결재자 있음 | 005 완료 | 현 순번 이후 전원 COM_009_005/COM_010_002, 현 결재자는 COM_010_001 | MAX+1 | 있음 (005) | COM_005 → 기안자 (COM_007 없음) | L372-395 |
| 반려(COM_010_003) | 승인 조건과 동일 | 004 반려 | 현 결재자 COM_009_004 | - | 있음 (004) | COM_004 → 기안자 | L398-418 |
| 회수(COM_010_004) | 003 + 세션 사용자=UPD_USER_ID + 현 순번 2 + 결재 페이지 | 002 회수 | 전원 COM_009_001 후 기안자 COM_009_002 | - | 있음 (002) | COM_003 → 1승인자 | L421-445 |
| 승인반려(COM_010_005, 업무에서 sanctnReturn) | **검증 없음** (완료 문서 포함) | 006 승인반려 | 변경 없음 | **MAX_NO·DOC_NO·완료일시 초기화** | **없음** (L471) | COM_006 → 기안자 (mailAt=false면 없음) | L448-452, L471-484, {X}/SanctnMapper.xml:L303-307 |
| 재상신 (004·002·006 이후 업무 저장) | 차단 없음 | 001 또는 003/005 | 삭제 후 재입력 | 006 이후 완료 시 MAX_NO 새로 채번(초기화됐으므로) | 위와 같음 | 위와 같음 | L176-181 |
| 업무 삭제 | SanctnLogicAt=Y면 003·005 차단 | 행 삭제 | 결재자·공람·의견 삭제 | - | 없음 | 없음 | L144-146, L292-302 |

- 콜백이 받는 상태는 실제로 002·003·004·005뿐이며 001·006은 전달되지 않음. 따라서 다른 문서(CpadAcptnc, CprtRcept)가 지적한 "COM_011_006 매핑 없음 → 업무 상태 공백" 결함은 **AS-IS 엔진 경로로는 발생하지 않음**. 다만 TO-BE에서 모든 상태 변경을 이벤트로 발행하면 바로 발생하므로 매핑 강제가 필요 (REQ-INT-003).
- 중간 승인 때도 상태 003으로 콜백이 호출되어 업무 ServiceImpl이 매 결재마다 업무 상태를 "진행"으로 다시 UPDATE함.

### 10.3 결재 등록 흐름 (업무 저장 시)

| 단계 | 처리 | 계약(업무 쪽 요구사항) | 출처 |
|---|---|---|---|
| 1 | 업무 JSP가 incSanctnLine.do include → hidden 필드를 업무 form에 심음 | psanctnKndId 지정, 필요 시 psanctnSjNm 등 getter명 지정 | IncSanctnLine.jsp:L7-11 |
| 2 | 업무 ServiceImpl.save/insert/update(GenericServiceImpl 또는 재정의) → `sanctnService.getSanctnId(request, vo)` | 업무 VO에 `String get{결재ID변수}()`/`set…(String)` (기본 getSanctnId/setSanctnId) | {S}/SanctnServiceImpl.java:L73-100 |
| 3 | 결재ID가 비어 있으면 SI_ 채번 후 VO에 set → 업무 mapper가 업무 테이블에 SANCTN_ID 저장 | 업무 테이블에 SANCTN_ID 컬럼 | |
| 4 | `comSanctn(request, vo, "S")` → 제목 getter, `String getCnncParam()`(키=값&…), `boolean get{sanctnSttusNm}()`(기본 getSanctnSttusCdId, true=상신) 호출 | 업무 VO가 boolean 반환 getter 제공 (예: CprtRceptVO는 업무 상태가 진행(COM_021_003)이면 true) | {S}/SanctnServiceImpl.java:L130-143, blueit/cpms/src/main/java/com/tyli/cpms/cprt/rcept/CprtRceptVO.java:L105-114 |
| 5 | sanctnSave → MERGE TB_COSY_SANCTN → 결재자·공람·의견 삭제 → 결재자·공람 입력 → (1인결재) 콜백 | 업무 상태(작성/진행)는 업무가 직접 저장 | {S}/SanctnServiceImpl.java:L164-204 |

### 10.4 리플렉션 콜백 계약 (sanctnAfterCall)

| 항목 | AS-IS 계약 | 출처 |
|---|---|---|
| 등록 | TB_COSY_SANCTN_KND.STTUS_CLASS_NM = 업무 ServiceImpl **단순 클래스명**, STTUS_METHOD_NM = 메서드명(기본값 sanctnAfterCall) | {S}/SanctnKndVO.java:L62-65, INSERT_CPSOL_BASIS.sql:L11-142 |
| Bean 조회 | `WebApplicationContextUtils.getWebApplicationContext(request.getSession().getServletContext()).getBean(firstLower(STTUS_CLASS_NM))` → @Service 기본 Bean 이름 규칙에 의존 | {S}/SanctnServiceImpl.java:L691-696 |
| 메서드 조회 | `bean.getClass().getDeclaredMethod(STTUS_METHOD_NM, EgovMap.class)` → bean이 JDK 동적 프록시이므로 **인터페이스에 선언된 메서드만** 찾음. GenericService에 `void sanctnAfterCall(EgovMap) throws BaseException` 선언 → 기본 이름만 안전, 다른 이름은 NoSuchMethodException 가능 (확인 필요: 실제 프록시 방식) | {S}/SanctnServiceImpl.java:L700-706, {G}/GenericService.java:L44, context-transaction.xml:L36-39 |
| 시그니처 | `public void sanctnAfterCall(EgovMap sanctnMap) throws BaseException` | {G}/GenericServiceImpl.java:L154-156 (기본 구현은 로그만) |
| 인자 키 | sanctnId, sanctnDocNo, sanctnSttusCdId(처리 후 문서 상태), sanctnOpnCn(결재 의견) + CNNC_PARAM을 `&`·`=`(최대 2분할)로 나눈 키=값 | {S}/SanctnServiceImpl.java:L676-689 |
| 호출 시점 | 1인결재 완료(L201-203), 승인·전결·반려·회수 처리 후(L483). 의견 저장 뒤, 알림 전 | |
| 트랜잭션 | 결재 처리와 같은 트랜잭션(프록시 경유로 REQUIRED 참여). 콜백 예외 → BaseException → 결재 전체 롤백 | L707-711 |
| 업무 쪽 구현 패턴 (56개 공통) | sanctnSttusCdId COM_011_001~005 → 업무 상태 코드 매핑 → 업무 mapper.updateSttus → 완료(005)면 후속 처리(다음 단계 생성, TrsmUtil 알림) → 예외는 BaseException으로 재던짐 | 예: CprtRceptServiceImpl.java:L156-222 |
| 실패 조건 | CNNC_PARAM이 비었거나 `=` 없는 토큰 → `param[1]` ArrayIndexOutOfBounds → 결재 실패. 연결 리소스(CNNC_RSC_ID) 없으면 noCnncRscPttrn 오류 | L672-674, L683-688 |

### 10.5 알림 발송 시점

| 알림 종류 | 이름 (TB_COSY_TRSM_KND) | 수신자 | 발송 위치 | 트랜잭션 관계 | 출처 |
|---|---|---|---|---|---|
| COM_001 | 결재(요청) | 1승인자 + 결재권한 위임 대리자 | insertSanctnUser 루프 i==1 (결재자 입력 도중) | **커밋 전**, 이후 공람자 입력·콜백 실패해도 이미 발송 | {S}/SanctnServiceImpl.java:L258-269 |
| COM_002 | 결재(완료) | 다음 결재자 + 대리자 | sanctnProcs 마지막 (콜백 후) | 커밋 전 | L358-359, L486-514 |
| COM_003 | 결재(회수) | 1승인자 + 대리자 | 동일 | 커밋 전 | L444-445 |
| COM_004 | 결재(반려) | 기안자 + 대리자 | 동일 | 커밋 전 | L417-418 |
| COM_005 | 결재(최종완료) | 기안자 + 대리자 | 동일 (1인결재 완료는 발송 없음) | 커밋 전 | L353-354, L394-395 |
| COM_006 | 승인요청반려 | 기안자 + 대리자 | 동일, sanctnReturn(…, false)면 생략 | 커밋 전 | L450-451 |
| COM_007 | 결재(최종완료) 참조자 | 공람자 전원 | 승인(COM_010_001) 때마다 — 이름과 달리 **중간 승인에도 발송**, 전결 완료에는 미발송 | 커밋 전 | L516-524, INSERT_COMSOL_BASIS.sql:L138 |

- 발신자는 로그인 사용자(2019.12.24 변경 주석) ({S}/SanctnServiceImpl.java:L499-506).
- 업무 콜백 안에서도 업무 알림(CPW_1xx 등)을 TrsmUtil로 발송 → 엔진 알림과 같은 문제(커밋 전 발송).

### 10.6 TO-BE 결재 엔진 설계 요구사항 (리플렉션 → 인터페이스/이벤트)

| No | 요구사항 | 설계 방향 |
|---|---|---|
| 1 | 콜백 인터페이스 | `interface ApprovalCallback { Set<String> kindIds(); void onStatusChanged(ApprovalResult r); }` — ApprovalResult(sanctnId, kindId, docNo, previousStatus, status(enum), action(enum), opinion, actorUserId, bizKey(Map 또는 타입 키)). 업무 서비스가 구현하고 Spring Bean으로 등록 |
| 2 | 레지스트리·기동 검증 | 기동 시 모든 ApprovalCallback을 kindId로 수집 → TB_COSY_SANCTN_KND의 USE_AT='Y' 종류마다 콜백이 정확히 1개인지 검증, 없거나 중복이면 기동 실패. STTUS_CLASS_NM/METHOD_NM 컬럼은 TO-BE에서 참조하지 않음(데이터는 보존) |
| 3 | 동기 상태 동기화 | 결재 명령 서비스가 상태 변경 후 `ApplicationEventPublisher.publishEvent(new ApprovalStatusChangedEvent(r))` → 업무 상태 동기화 리스너는 `@EventListener`(또는 `@TransactionalEventListener(phase = BEFORE_COMMIT)`)로 같은 트랜잭션에서 실행, 실패 시 결재까지 롤백 (AS-IS 의미 유지) |
| 4 | 커밋 후 부수효과 | 알림(엔진 COM_001~007 + 업무 알림)은 `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async`로만 발송. TrsmUtil.start() 직접 호출 금지 |
| 5 | 상태 enum·전이 표 | ApprovalStatus(DRAFT/WITHDRAWN/IN_PROGRESS/REJECTED/COMPLETED/APPROVAL_RETURNED) ↔ COM_011 매핑, 허용 전이 표(10.2)를 코드로 강제 (예: 승인반려는 COMPLETED에서만) |
| 6 | 업무 상태 매핑 강제 | 각 콜백은 `Map<ApprovalStatus, String> statusMapping()`을 제공하고 레지스트리가 전 상태(6개) 매핑을 검증. 매핑이 의도적으로 없으면 `IGNORE`를 명시 |
| 7 | 업무 키 전달 | CNNC_PARAM 문자열 파싱 대신 결재 등록 시 업무 키를 타입으로 받아 저장(CNNC_PARAM 형식은 호환 유지) — 빈 값·`=` 누락으로 결재 실패하지 않게 |
| 8 | 요청 비의존 | HttpServletRequest·ServletContext 없이 호출 가능 (배치·테스트) |
| 9 | 결재 등록 API | `ApprovalCommandService.register(kindId, bizKey, title, submit, line, viewers, opinion)` — kindId는 업무 서비스가 상수로 지정(요청값 무시), 결재ID 채번 후 반환. 리플렉션 getter 호출 제거 |
| 10 | 편집 가드 | `ApprovalGuard.assertEditable(sanctnId)` — 진행(003)·완료(005) 문서의 업무 데이터 수정·삭제·상태 변경 차단. 업무 서비스의 save/update/delete/updateSttus 진입부에서 필수 호출(공통 AOP 또는 베이스 서비스) |

### 10.7 다른 문서가 지적한 문제를 엔진에서 막는 방법

| 문제 (지적 문서) | 원인 | 엔진 쪽 대책 | 요구사항 |
|---|---|---|---|
| 업무 updateSttus.do/ajaxUpdateSttus.do로 결재 우회 상태 변경 (OathPlan, QustnrPlan, CpadAcptnc, CpclBcsBefore, CpcmRegist, CpmlRegist, CprtRcept 문서) | GenericController 상속 URL + 업무 mapper.updateSttus 존재, 결재 상태 확인 없음 | ① TO-BE에서 상속 URL 미생성 ② 결재 연동 업무의 상태 컬럼 변경은 ApprovalStatusChangedEvent 리스너 경로로만 허용 ③ 그 외 상태 변경 서비스 메서드는 ApprovalGuard로 결재 상태 검증 ④ 결재 엔진 자신의 save/update/delete URL도 미생성 | REQ-SEC-007, REQ-WEB-002 |
| 반려(승인반려 COM_011_006) 상태 매핑 누락 → 업무 상태 공백 (CpadAcptnc, CprtRcept 문서) | 업무 콜백 56개 모두 006 미매핑 | AS-IS 엔진은 006에 콜백 안 함(10.2) → TO-BE 이벤트 설계 시 레지스트리 매핑 검증(10.6-6)으로 기동 단계에서 차단 | REQ-INT-003 |
| 커밋 전 알림 발송 (OathPlan, QustnrPlan, CpcaPlan, CpclBcsAfter, CpadAcptncOpn 문서) | TrsmUtil extends Thread를 트랜잭션 안에서 start | 엔진이 알림 발송 API(NotificationRequested 이벤트)를 제공하고 AFTER_COMMIT에서만 실제 발송. 업무 콜백도 이 API만 사용 | REQ-INT-004 |
| 결재 진행 중 업무 문서 재저장으로 결재선 초기화 | SanctnLogicAt=N | 설정 제거, 항상 검사 | REQ-SEC-006 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (예외 로그 후 삼킴), CustomInterceptor가 요청 파라미터 전체(결재 의견 포함) INFO 로그 | SLF4J 구조화 로그, 의견 등 본문 마스킹 |
| 결재 감사 | TB_COSY_SANCTN_USER의 REAL_SANCTN_USER_ID·SANCTN_DT로 최종 처리자만 남음, 재상신 시 삭제 | 결재 처리 이력 보존 정책 결정 (REQ-LOG-001) |
| 모니터링 | 없음 | 결재 처리 실패율·콜백 실패·알림 실패 메트릭 (Actuator/Micrometer) |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드·패키징·실행 환경 | 공통 기준선 (Eclipse 프로젝트, WAR, Tomcat) | 공통 결정 | |
| 전환 배포 | - | 결재 엔진 API를 업무 화면보다 먼저 또는 동시에 배포. 진행 중 결재 데이터는 스키마 변경 없이 이어서 처리 | REQ-BLD-001 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 같은 결재 문서를 두 사용자(본인·대리자·업무담당자)가 동시에 처리해도 한 건만 성공 | 동시 요청 시 1건 성공, 나머지 409 | 동시성 테스트 |
| NF-002 | 신뢰성 | 알림은 커밋 후에만 발송 | 롤백 시 발송 0건 | 통합 테스트 |
| NF-003 | 성능 | 결재함 목록(comSubQuery 4개 UNION) 응답 | AS-IS 이하 | 부하 테스트, 실행계획 비교 |
| NF-004 | 성능 | 결재자 목록 N+1(업무담당자 collection) | 결재선 20명 기준 AS-IS 이하 | SQL 로그 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 상태 전이 표(10.2) 전 경로, 권한 판정(현 결재자·위임·업무담당자·회수 조건), 문서번호 규칙(L/C/R, 연/연월, 자리수) | 전이 표 100% |
| 계약 테스트 | 결재종류 51+1개마다 콜백 등록·상태 매핑 검증 | 기동 검증 통과 |
| SQL 결과 비교 | comSubQuery·view·sanctnMaxNo AS-IS/TO-BE 결과 비교 | 100% 일치 |
| 통합 테스트 | 업무 대표 시나리오(상신→승인→완료, 반려→재상신, 회수, 전결, 1인결재, 승인반려) × 공유 화면 | 업무 상태·결재 상태 일치 |
| 보안 점검 | 8.2 체크리스트 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet 의존(ServletContext, HttpServletRequest)을 결재 엔진 서비스 계층에서 제거하고 웹 계층만 jakarta로 전환한다 | 2.1, 10.4 | TC-ENV-001 | |
| REQ-LIB-001 | mybatis-paginator PageBounds를 공통 페이징으로 대체한다 | 3.1 | TC-LIB-001 | |
| REQ-CFG-001 | Globals.SanctnStyle/SanctnSignTy를 app.approval.* 설정으로 옮긴다 (React 전환 후 Style은 프론트 설정으로 이동 검토) | 4.3 | TC-CFG-001 | |
| REQ-EGV-001 | SanctnServiceImpl 등 4개 서비스의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거한다 | 5.1 | TC-EGV-001 | |
| REQ-EGV-002 | SANCTN_ID 채번(EgovTableIdGnrService, TB_COCM_IDGEN, SI_+10자리)을 같은 규칙의 자체 채번 컴포넌트로 대체한다 | 6.4 | TC-EGV-002 | |
| REQ-EGV-003 | 콜백 인자 EgovMap을 타입 DTO(ApprovalResult)로 바꾸고 업무 56개 콜백을 전환한다 | 5.1, 10.4 | TC-EGV-003 | |
| REQ-DAT-001 | sanctn Mapper XML 4개(SQL 23개+조각 2개)를 MyBatis 3.5로 이관하고 결과를 AS-IS와 비교한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 문서 일련번호(SANCTN_MAX_NO) MAX+1 채번을 행 잠금 기반 채번으로 바꿔 동시 완료 시 중복을 막는다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 결재 처리는 상태 조건부 UPDATE(기대 상태·현 순번 일치)로 동시 처리를 막는다 | 6.3, NF-001 | TC-DAT-003 | |
| REQ-DAT-004 | drafterInfo의 TO_DATE(DATE 컬럼) 암묵 변환을 TO_CHAR(SANCTN_DT,'YYYY-MM-DD')로 고친다 | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 문서번호 생성 규칙(sanctnDocNoQuery, Oracle ''=NULL 죽은 분기 포함)을 Java 규칙 클래스로 옮기고 단위 테스트한다 | 6.2, 6.4 | TC-DAT-005 | |
| REQ-DAT-006 | 결재 등록·처리와 업무 상태 동기화는 한 트랜잭션, 알림은 커밋 후로 분리한다 | 6.3, 10.5 | TC-DAT-006 | |
| REQ-DAT-007 | CNNC_PARAM 빈 값·`=` 누락 시 결재가 실패하지 않도록 업무 키를 구조화해 전달한다 | 10.4 | TC-DAT-007 | |
| REQ-DAT-008 | 재상신 시 이전 결재 회차(결재자·의견) 이력 보존 여부를 결정하고 반영한다 | 10.1 | TC-DAT-008 | |
| REQ-DAT-009 | 공람자 중복 지정 시 PK 위반 대신 중복 제거 또는 검증 오류를 반환한다 | 6.2 | TC-DAT-009 | |
| REQ-WEB-001 | 결재 URL을 메뉴 공통 REST API로 설계한다: 목록(GET /api/approvals?box=), 결재 정보(GET /api/approvals/{id}), 결재선 기본값(GET /api/approvals/templates/{kindId}), 처리(POST /api/approvals/{id}/actions), 공람 확인(POST …/read) — 관리부서·현업 메뉴 4개와 업무 화면 141곳이 같은 API 사용 | 7.1, 공유 현황 | TC-WEB-001 | |
| REQ-WEB-002 | GenericController 상속 URL(save/insert/update/updateSttus/delete/ajax*/exceldown*/regist/modify/listAll)을 결재 엔진에 만들지 않는다 | 7.1(나), 8.2 | TC-WEB-002 | |
| REQ-WEB-003 | 업무 저장 시 결재 정보는 요청 hidden 필드·getter 이름 리플렉션 대신 approval DTO로 받는다 (sanctnVriablNm/SjNm/CnncNm/SttusNm 폐기) | 7.1(다), 10.3 | TC-WEB-003 | |
| REQ-WEB-004 | /sanctn/view.do의 `<c:import>` 방식 화면 이동을 제거하고 결재종류 연결 리소스 기반 라우트 키를 응답한다 | 7.1, 8.2 | TC-WEB-004 | |
| REQ-WEB-005 | 결재 처리 오류는 ERROR_CD 문자열 접두어 대신 예외 타입·HTTP 상태(403/409/422)로 구분한다 | 7.2, 7.4 | TC-WEB-005 | |
| REQ-WEB-006 | 결재 수행 정보 조회(GET)는 쓰기를 하지 않고 공람일시 기록은 별도 API로 분리한다 | 7.1(다) | TC-WEB-006 | |
| REQ-SEC-001 | 결재 처리 권한은 서버에서 DB 기준(현 결재자·위임 대리자·업무담당자·회수 조건)으로만 판정하고 클라이언트 apprvAt/dcrbAt/rtrvlAt는 받지 않는다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 결재 정보 조회는 결재선·공람·위임 대리자·업무담당자 또는 해당 업무 화면 권한자만 허용한다 | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 결재함 조회 사용자·부서는 서버 세션에서만 결정하고 suserId/sdeptId 요청 바인딩을 차단한다 | 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 결재 종류의 1인결재 허용(SANCTN_ONE_AT)·결재 인원(SANCTN_NMPR)·결재선 필수 유형을 서버에서 검증한다 | 8.2, 10.2 | TC-SEC-004 | |
| REQ-SEC-005 | 결재 종류는 업무 서비스가 서버에서 고정하고 요청 sanctnKndId를 무시한다 | 8.2 | TC-SEC-005 | |
| REQ-SEC-006 | Globals.SanctnLogicAt를 없애고 진행·완료 결재 문서의 업무 수정·삭제 차단을 항상 적용한다 | 4.3, 8.2 | TC-SEC-006 | |
| REQ-SEC-007 | 결재 연동 업무의 상태 변경은 결재 이벤트 리스너 경로로만 허용하고, 그 외 경로는 ApprovalGuard로 결재 상태를 검증한다. 승인반려는 완료 문서에서만, 권한 있는 처리자만 허용한다 | 10.6, 10.7 | TC-SEC-007 | |
| REQ-SEC-008 | 결재 화면 이동에서 서버측 URL include(SSRF·임의 화면 include)를 제거한다 | 8.2 | TC-SEC-008 | |
| REQ-SEC-009 | 결재 API를 권한 정책에 등록한다(인증 필수, 메뉴별 권한 분리가 필요하면 관리부서/현업 메뉴 권한을 API 접근 조건에 반영) | 8.1 | TC-SEC-009 | |
| REQ-INT-001 | 리플렉션 콜백(STTUS_CLASS_NM/METHOD_NM, getDeclaredMethod)을 ApprovalCallback 인터페이스 + 기동 시 레지스트리 검증으로 대체하고 request 의존을 없앤다 | 10.4, 10.6 | TC-INT-001 | |
| REQ-INT-002 | 상태 변경 시 ApprovalStatusChangedEvent를 발행하고 업무 상태 동기화는 같은 트랜잭션 리스너, 부수효과는 AFTER_COMMIT 리스너로 처리한다 | 10.6 | TC-INT-002 | |
| REQ-INT-003 | 각 업무 콜백은 결재 상태 6개 전부의 업무 상태 매핑(또는 명시적 IGNORE)을 제공하고 누락 시 기동을 실패시킨다 | 10.2, 10.7 | TC-INT-003 | |
| REQ-INT-004 | 엔진·업무 알림을 NotificationService(@TransactionalEventListener AFTER_COMMIT + @Async)로 일원화하고 TrsmUtil Thread 직접 사용을 금지한다 | 10.5 | TC-INT-004 | |
| REQ-INT-005 | 참조자 알림(COM_007)을 중간 승인에도 보낼지, 전결 완료에도 보낼지 업무 결정 후 반영한다 | 10.5 | TC-INT-005 | |
| REQ-INT-006 | 결재 알림 수신자에 결재권한 위임 대리자를 포함하는 규칙을 유지한다 | 10.5 | TC-INT-006 | |
| REQ-INT-007 | 결재 알림 양식의 링크 메뉴를 수신자 부서 구분(관리부서/현업)에 맞게 결정한다 | 공유 현황 (5) | TC-INT-007 | |
| REQ-LOG-001 | 결재 처리(처리자·대리 여부·처리코드·의견·시각)를 감사 로그로 남긴다 | 11 | TC-LOG-001 | |
| REQ-BLD-001 | 결재 엔진 API를 업무 화면 전환과 같은 릴리스 단위로 배포하고 진행 중 결재 데이터 연속성을 검증한다 | 12 | TC-BLD-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향**: 엔진의 상태 코드·콜백 인자 키(sanctnSttusCdId, CNNC_PARAM 파싱)·호출 시점을 바꾸면 업무 콜백 56개, 결재선 include 53곳, 결재 수행 include 88곳, 직접 호출 30여 곳이 동시에 영향. 특정 업무를 위해 콜백 시점(예: 상신 시 콜백 추가, 006 전달)을 바꾸면 다른 업무가 상태를 잘못 갱신 | 상 | 상 | 계약 테스트(결재종류별), 엔진 변경은 이벤트 버전 관리, 업무별 리스너 분리 | |
| RSK-002 | **공유로 인한 변경 영향 (메뉴)**: 관리부서·현업 결재함 4개 메뉴가 같은 URL·SQL을 쓰므로 한쪽 요구(예: 부서별 필터)를 SQL에 넣으면 다른 메뉴 결과가 바뀜 | 중 | 중 | 목록 API에 box/부서 조건을 명시 파라미터로, 기본값은 AS-IS 동일 | |
| RSK-003 | 상속 URL로 결재 상태 위조·삭제 (AS-IS 운영 중 위험) | 상 | 중 | TO-BE 미생성, AS-IS는 운영 중 접근 로그 점검 권고 | |
| RSK-004 | 1인결재·결재종류 변조로 결재 우회 | 상 | 중 | REQ-SEC-004/005 | |
| RSK-005 | SanctnLogicAt=N으로 운영 중 진행 문서의 결재선이 재저장으로 초기화된 데이터 존재 가능 | 중 | 중 | 전환 전 데이터 점검(진행 상태인데 결재자 상태가 모두 대기인 문서 등) | |
| RSK-006 | JDK 프록시 → TO-BE CGLIB 기본으로 바뀌면 getDeclaredMethod 기반 리플렉션 동작이 달라질 수 있음 (리플렉션을 잠정 유지할 경우) | 중 | 중 | 리플렉션 제거(REQ-INT-001) | |
| RSK-007 | 동시 승인 시 이중 처리·문서번호 중복 | 중 | 하 | REQ-DAT-002/003 | |
| RSK-008 | 알림 커밋 전 발송으로 롤백된 결재의 알림이 나감 | 중 | 중 | REQ-INT-004 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 운영 환경에서 Globals.SanctnLogicAt=N이 의도된 설정인지 (주석은 개발용) | 4.3 | 운영팀 | | 미결 | |
| 2 | 콜백 미등록 클래스 4개(CpauPlan, CpcaPlan, CpiaPlan, CpiaTargetUser)의 sanctnAfterCall 이관 여부 | 공유 현황 (3) | 업무 담당 | | 미결 | |
| 3 | 결재 이력(회차별 결재선·의견) 보존 필요 여부 | 10.1 | 업무 담당 | | 미결 | |
| 4 | 참조자 알림(COM_007) 발송 시점 | 10.5 | 업무 담당 | | 미결 | |
| 5 | 결재 알림 링크 메뉴(현업 메뉴 고정) 정책 | 공유 현황 (5) | 업무 담당 | | 미결 | |
| 6 | 실제 서비스 프록시 방식(JDK/CGLIB)과 STTUS_METHOD_NM이 sanctnAfterCall이 아닌 데이터 존재 여부 | 10.4 | 개발팀 | | 미결 | 등록 데이터는 전부 sanctnAfterCall |
| 7 | include 디스패치에 Spring Security 필터가 적용되는지 (view.do 임의 include 영향 범위) | 8.2 | 개발팀 | | 미결 | |
| 8 | 연결 리소스 접두어 CPC/CPI/CPM/CNF 결재종류의 메뉴 부서 구분 | 공유 현황 (3) | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| `<c:import url="/sanctn/incSanctnLine.do">` | React 결재선 컴포넌트 + GET /api/approvals/templates/{kindId} |
| `<c:import url="/sanctn/incSanctn.do">` | React 결재 정보 컴포넌트 + GET /api/approvals/{id} |
| /sanctn/ajaxSanctnProcs.do | POST /api/approvals/{id}/actions |
| GenericServiceImpl → getSanctnId/comSanctn (요청 파라미터 리플렉션) | ApprovalCommandService.register(kindId 상수, bizKey, …) |
| TB_COSY_SANCTN_KND.STTUS_CLASS_NM + getDeclaredMethod | ApprovalCallback Bean 레지스트리 |
| sanctnAfterCall(EgovMap) | onStatusChanged(ApprovalResult) / ApprovalStatusChangedEvent 리스너 |
| TrsmUtil.start() (Thread) | @TransactionalEventListener(AFTER_COMMIT) + @Async NotificationService |
| Globals.SanctnLogicAt | 제거 (ApprovalGuard 항상 적용) |
| EgovTableIdGnrService(sanctnIdGnrService) | 자체 채번 컴포넌트 |
| SanctnMapper.sanctnMaxNo (MAX+1) | 채번 테이블 + 행 잠금 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] egovframework.rte 사용: BaseException, EgovBizException, EgovIdGnrService, EgovPropertyService(상속), EgovMap
- [x] javax.servlet: ServletContext, HttpServletRequest (SanctnServiceImpl, SanctnController)
- [x] `${}`: 0건 (sanctn XML 6개)
- [x] Oracle 종속: MERGE USING DUAL, ROWNUM, NVL, TO_CHAR/TO_DATE/TO_NUMBER, LPAD, 분석함수 MAX OVER, ''=NULL 의존
- [x] tx 규칙: *Impl 전체 REQUIRED rollback-for=Exception, noRollback* 메서드 없음
- [x] 뷰 반환: incSanctnLine/incSanctn/view(Tiles 없음), list(Tiles)
- [x] HttpSession 간접 사용: request.getSession().getServletContext()
- [x] 스레드: TrsmUtil extends Thread
- [x] 리플렉션: getMethod("get…")/set… (업무 VO), getDeclaredMethod(콜백)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 결재 상태 전이 표(10.2)·권한 판정·문서번호 규칙을 단위 테스트로 고정 (AS-IS 동작 기준선)
2. ApprovalCommandService/QueryService/ApprovalPolicy/ApprovalGuard 구현, Mapper XML 이관
3. ApprovalCallback 인터페이스·레지스트리·이벤트(동기 + AFTER_COMMIT) 구현, NotificationService 연결
4. 업무 콜백 56개를 인터페이스 구현으로 전환 (업무 문서별 작업과 병행), 결재종류별 계약 테스트
5. REST API·React 공통 결재 컴포넌트 제공, include URL·상속 URL 폐기
6. 진행 중 결재 데이터로 이어서 처리 검증 후 전환
