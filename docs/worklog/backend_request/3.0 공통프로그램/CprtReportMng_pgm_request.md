# CprtReportMng 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.15. `CprtReportMngController`(`/cprt/reportmng/*`)는 메뉴 4개에서 사용됩니다. 진입 메뉴는 CPW_020202 하나이고, 나머지 3개 메뉴는 계획보고 상세 팝업(`popupView.do`)만 호출합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_020202 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | 관리부서 CPW | 진입 | list.do(메뉴 주 자원), search.do, view.do, exceldown.do(excelTypCd 1·2), ajaxTrsmSend.do, ajaxUpdateSttus.do, popupView.do(srchPage=M, 팝업) | CprtReportMngList.jsp:L51, L60, L127 / CprtReportMngView.jsp:L111, L149, L233, L258, L284, L308 / CprtReportPopupView.jsp:L132 |
| CPW_020203 | 내부통제 관리 > 이행과제관리 > 이행조치 결과관리 | 관리부서 CPW | 팝업 | popupView.do (srchPage 없음 → 읽기 전용) | CprtResultMngView.jsp:L273 |
| CPW_020205 | 내부통제 관리 > 이행과제관리 > 이행조치 현황 | 관리부서 CPW | 팝업 | popupView.do (srchPage 없음 → 읽기 전용) | CprtStatsView.jsp:L228 |
| CPS_020203 | (현업) 이행과제관리 > 이행조치 결과보고 | 현업 CPS | 팝업 | popupView.do (srchPage 없음 → 읽기 전용) | CprtResultRegist.jsp:L203, CprtResultView.jsp:L195 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L53, L60, L62-65, L197, L200
- 메뉴-자원 등록: CPW_020202에만 reportmng 자원 6개(CPW_020202_01~06)가 등록됨. `popupView.do`는 TB_COSY_RSC에 등록되지 않음 (INSERT_CPSOL_MENU.sql:L965-970, L2341-2349)

### 메뉴별 동작 분기 (같은 URL, 파라미터·화면 조건으로 달라지는 부분)

| URL | 분기 조건 | CPW_020202 | CPW_020203 / CPW_020205 / CPS_020203 | 서버 검증 | 출처 |
|---|---|---|---|---|---|
| popupView.do | `srchPage=M` 그리고 보고 상태 `COM_023_005`(승인요청) | 승인의견 입력란, [반려]/[승인] 버튼 노출 → ajaxUpdateSttus.do 호출 | srchPage를 보내지 않음 → 조회만 | 없음. srchPage는 클라이언트 값이고 popupView.do는 URL 권한 미등록 | CprtReportPopupView.jsp:L40, L62-65 / CprtReportMngView.jsp:L257 / CprtResultMngView.jsp:L272-273 |
| view.do | 이행단계 `rvo.stageCdId == CPW_007_001`(계획보고) | 알림·부서추가·일괄승인·보고완료 버튼, 승인/알림 체크박스 활성 | (진입 안 함) | 없음 (버튼 숨김만) | CprtReportMngView.jsp:L6-7, L150-155, L191, L204 |
| ajaxTrsmSend.do | `srchPage=TS`이면 선택 부서만, 아니면 접수문서의 모든 이행부서 담당자에게 발송 | 화면은 항상 TS 전송 | - | 없음 | CprtReportMngView.jsp:L281 / CprtRceptDeptMapper.xml:L70-78 |
| ajaxUpdateSttus.do | `sttusCdId` = COM_023_007(승인) / COM_023_006(반려: 결재 반려 + 메일) | 목록 일괄승인(007, confmOpn ""), 팝업 승인·반려 | - | 현재 상태 확인 없음 | CprtReportMngServiceImpl.java:L42-70 |
| exceldown.do | `excelTypCd` = 1(목록) / 2(부서별 현황) | List 화면 1, View 화면 2 | - | 그 외 값이면 아무 응답 없음 | CprtReportMngController.java:L80-131 / CprtReportMngList.jsp:L7, CprtReportMngView.jsp:L10 |

### 이행과제관리(cprt) 4개 공유 프로그램의 메뉴별 조합

No.15 CprtReportMng, No.25 CprtRcept, No.55 CprtRceptDept, No.56 CprtResultMng는 접수 → 부서 배정 → 계획보고 승인 → 결과보고 승인 흐름에서 같은 메뉴를 나눠 씁니다. 각 프로그램 문서: [CprtRcept_pgm_request.md](CprtRcept_pgm_request.md), [CprtRceptDept_pgm_request.md](CprtRceptDept_pgm_request.md), [CprtResultMng_pgm_request.md](CprtResultMng_pgm_request.md)

| 메뉴ID | 메뉴명 | 진입 프로그램 | CprtRcept (/cprt/rcept) | CprtRceptDept (/cprt/rceptdept) | CprtReportMng (/cprt/reportmng) | CprtResultMng (/cprt/resultmng) |
|---|---|---|---|---|---|---|
| CPW_020201 | 접수문서관리 | CprtRcept | **진입** (list, search, view, regist, modify, insert, update, delete, exceldown) | - (등록 화면은 deptIdArr로 CprtRcept가 직접 저장) | - | - |
| CPW_020202 | 이행조치 계획관리 | CprtReportMng | 호출 updateStage.do (계획보고 완료 → CPW_007_002) | 호출 ajaxSave.do(addTyCdId=CPW_008_002), ajaxDelete.do | **진입** + 팝업 popupView.do(srchPage=M) | - |
| CPW_020203 | 이행조치 결과관리 | CprtResultMng | 호출 updateStage.do (결과보고 완료 → CPW_007_003) | 호출 ajaxSave.do(addTyCdId=CPW_008_003, 즉시보고만), ajaxDelete.do | 팝업 popupView.do (읽기) | **진입** + 팝업 popupView.do(srchPage=M) |
| CPW_020205 | 이행조치 현황 | CprtStats(/cprt/resultstats, 별개) | - | - | 팝업 popupView.do (읽기) | 팝업 popupView.do(srchPage=M → 승인·반려 가능) |
| CPS_020203 | (현업) 이행조치 결과보고 | CprtResult(/cprt/result, 별개) | - | - | 팝업 popupView.do (읽기) | - |

출처: 위 공유 현황 표의 JSP 라인, CprtReportMngView.jsp:L247, L320, L343, CprtResultMngView.jsp:L292, L303, L375, L398, CprtStatsView.jsp:L240

서비스 계층 간접 공유(화면 URL이 아닌 Java 호출): CprtReportMngController는 CprtRceptService(view, docList), CprtRceptDeptService(list), CprtRceptItemService(list), **CprtReportController(view)**를 직접 주입해서 씁니다 (CprtReportMngController.java:L38-48, L55-62, L136). CprtReportMngServiceImpl은 CprtReportMapper(view), CprtRceptDeptService(trsmTargetArr), SanctnUserService, SanctnService(부모)를 씁니다 (CprtReportMngServiceImpl.java:L24-31, L56-63, L80).

### 데이터 흐름 (공유 테이블)

| 단계 | 메뉴 / 프로그램 | 주요 처리 | 쓰는 테이블 | 상태 코드 변화 | 출처 |
|---|---|---|---|---|---|
| 1 접수 | CPW_020201 / CprtRcept | 접수문서·이행요청사항·이행부서·관련문서 저장, 결재 상신(CPW_00101) | TB_CPRT_RCEPT, TB_CPRT_RCEPT_ITEM, TB_CPRT_RCEPT_DEPT(ADD_TY CPW_008_001), TB_CPRT_RCEPT_DOC | STTUS_CD_ID COM_021_001(작성)/003(진행) | CprtRceptServiceImpl.java:L40-66 |
| 1-1 접수 결재 완료 | 결재 콜백 / CprtRcept.sanctnAfterCall | 접수번호 채번, 이행단계 설정, 이행부서 알림(CPW_101/102) | TB_CPRT_RCEPT | COM_021_005, STAGE 계획요청→CPW_007_001 / 즉시요청→CPW_007_002 / 안내→CPW_007_003 | CprtRceptServiceImpl.java:L155-224 |
| 2 계획보고 작성 | CPS_020202 / CprtReport(별개) | 부서별 계획보고·항목 저장, 결재(CPW_00102) | TB_CPRT_REPORT(MERGE), TB_CPRT_REPORT_ITEM | COM_023_001→003 | CprtReportServiceImpl.java:L30-74 |
| 2-1 계획보고 결재 완료 | 결재 콜백 / CprtReport.sanctnAfterCall | 승인요청 상태로 변경, 이행조치검토담당자 알림(CPW_103) | TB_CPRT_REPORT | COM_023_005(승인요청) | CprtReportServiceImpl.java:L76-117 |
| 3 계획 승인 | CPW_020202 / **CprtReportMng** | 부서별 승인·반려, 미제출 부서 독촉 알림(CPW_106), 부서 추가·삭제(CprtRceptDept) | TB_CPRT_REPORT(STTUS, CONFM_*), TB_CPRT_RCEPT_DEPT | COM_023_007(완료) / COM_023_006(승인반려) | CprtReportMngServiceImpl.java:L42-89 |
| 3-1 계획보고 완료 | CPW_020202 → CprtRcept.updateStage | 전 부서 완료 시 이행단계를 결과보고로, 이행부서 알림(CPW_105) | TB_CPRT_RCEPT.STAGE_CD_ID | CPW_007_001 → CPW_007_002 | CprtReportMngView.jsp:L237-251, CprtRceptServiceImpl.java:L130-151 |
| 4 결과보고 작성 | CPS_020203 / CprtResult(별개) | 항목별 결과보고, 결재(CPW_00103) → 승인요청(CPW_107) | TB_CPRT_RESULT_ITEM, TB_CPRT_RESULT_ITEM_DOC | COM_023_005 | CprtResultServiceImpl.java (sanctnAfterCall) |
| 5 결과 승인 | CPW_020203(또는 CPW_020205 팝업) / CprtResultMng | 항목별 승인·반려, 결과조치평가, 독촉 알림(CPW_109), 부서 추가·삭제 | TB_CPRT_RESULT_ITEM, TB_CPRT_RCEPT_DEPT | COM_023_007 / 006 | CprtResultMngServiceImpl.java:L41-92 |
| 5-1 결과보고 완료 | CPW_020203 → CprtRcept.updateStage | 이행단계 완료 (메일 없음) | TB_CPRT_RCEPT.STAGE_CD_ID | CPW_007_002 → CPW_007_003 | CprtResultMngView.jsp:L282-296 |

공유 테이블 읽기/쓰기 매트릭스 (C 입력, R 조회, U 수정, D 삭제):

| 테이블 | CprtRcept | CprtRceptDept | CprtReportMng | CprtResultMng | 별개 프로그램 |
|---|---|---|---|---|---|
| TB_CPRT_RCEPT | C R U D (STTUS, STAGE, RCEPT_NO) | - | R (list: 결재완료·계획보고 유형만, view 집계) | R | CprtReport/CprtResult/CprtStats R |
| TB_CPRT_RCEPT_DEPT | C D (수정 시 전부 삭제 후 재입력) | C(MERGE) R D, 알림 대상 조회 | R (TOTAL_CNT, listStats 기준 행) | R (조인) | CprtReport/Result/Stats R |
| TB_CPRT_RCEPT_ITEM | C D (CprtRceptItemMapper) | - | R (ilist) | R (조인, ilist) | CprtReportItem/Result/Stats R |
| TB_CPRT_RCEPT_DOC (+TB_COCM_GWDOC) | C R D | - | R (docList) | R (docList) | - |
| TB_CPRT_REPORT | - | - | **U (STTUS_CD_ID, CONFM_OPN/DT/USER_ID)**, R | R (계획 완료 여부 서브쿼리) | CprtReport C(MERGE) U D |
| TB_CPRT_REPORT_ITEM | - | - | R (APPLC_CNT) | R (적용 항목 필터) | CprtReport C D |
| TB_CPRT_RESULT_ITEM | - | - | - | U R | CprtResult C(MERGE) U D |
| TB_COSY_SANCTN 계열 | 결재 생성(comSanctn)·완료 콜백 | - | 승인반려(sanctnReturn) | 승인반려(sanctnReturn) | SanctnService |
| TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER | - | R (trsmTargetList) | 간접 R (알림 대상) | 간접 R | cpca 업무(별개) |

### 결재 연동 추적 (이 프로그램 관점)

| 구분 | 내용 | 출처 |
|---|---|---|
| 결재 문서 종류 | CPW_00102 "문서이행실태 계획보고", 콜백 CprtReportServiceImpl.sanctnAfterCall (CNNC_RSC_ID CPS_020202_03) | INSERT_CPSOL_BASIS.sql:L13-14 |
| 결재 생성 | 이 프로그램은 결재를 만들지 않음. 현업 CprtReport 저장 시 GenericServiceImpl.save → sanctnService.getSanctnId/comSanctn이 결재를 생성하고 연결 매개변수 `rceptId=..&deptId=..`를 저장 | GenericServiceImpl.java:L95-107, CprtReportVO.java:L56-65 |
| 결재 완료 → 이 프로그램 대상 생성 | 결재 완료 시 SanctnServiceImpl.sanctnProcsAfter가 결재 종류의 STTUS_CLASS_NM 빈을 `context.getBean`으로 찾아 sanctnAfterCall(EgovMap) 리플렉션 호출 → TB_CPRT_REPORT.STTUS_CD_ID=COM_023_005 → 이 프로그램 목록에서 승인 대상이 됨 | SanctnServiceImpl.java:L667-711, CprtReportServiceImpl.java:L76-111 |
| 승인 | ajaxUpdateSttus(COM_023_007) → TB_CPRT_REPORT 상태·승인자만 수정. 결재 모듈은 건드리지 않음 (결재는 이미 COM_011_005 완료) | CprtReportMngMapper.xml:L139-149 |
| 승인반려 | ajaxUpdateSttus(COM_023_006) → TB_CPRT_REPORT 갱신 후 CprtReportMapper.view로 SANCTN_ID 조회 → `sanctnService.sanctnReturn(request, sanctnId, "", false)` → 결재 처리코드 COM_010_005 → 결재 상태 COM_011_006(승인반려)로 변경. 이 경로는 sanctnAfterCall을 호출하지 않음. 이어서 SanctnUserService.trsmSanctnUserArr로 기안자·결재자를 구해 TrsmUtil 알림 CPW_104 발송 | CprtReportMngServiceImpl.java:L55-66, SanctnServiceImpl.java:L545-557, L447-483 |
| 반려 후 재작성 | 결재 상태가 진행(003)/완료(005)가 아니므로 comSanctn 저장 차단에 걸리지 않음 → 현업이 같은 SANCTN_ID로 다시 저장·상신 가능 (CprtReport MERGE가 CONFM_* 초기화) | SanctnServiceImpl.java:L113-121, CprtReportMapper.xml:L120-142 |
| 반려 의견 | 반려 의견(confmOpn)은 TB_CPRT_REPORT.CONFM_OPN에만 저장되고 sanctnReturn에는 빈 문자열이 전달됨 → 결재 의견 이력에는 남지 않음 | CprtReportMngServiceImpl.java:L57 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일을 반복 인용할 때는 파일명만 씀 (아래 경로표 참조) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

| 파일명 | 전체 경로 |
|---|---|
| CprtReportMng*.java, CprtReportVO.java, CprtReportController.java, CprtReportServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/report/ |
| CprtRcept*.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/rcept/ |
| CprtResult*.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/result/ |
| CprtReportMngMapper.xml, CprtReportMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/report/ |
| CprtRceptDeptMapper.xml, CprtRceptItemMapper.xml, CprtRceptMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/rcept/ |
| Cprt*.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cprt/{report,result,rcept}/ |
| GenericController.java, GenericServiceImpl.java, GenericMapper.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| SanctnServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/ |
| INSERT_CPSOL_MENU.sql, INSERT_CPSOL_BASIS.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CprtReportMngController (사용 메뉴 4개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(CprtReportMngList, CprtReportMngView, CprtReportPopupView, 그리고 팝업을 여는 3개 메뉴의 JSP)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CprtReportMngController(177줄), CprtReportMngService(20줄), CprtReportMngServiceImpl(90줄), CprtReportMngMapper(17줄), CprtReportMngMapper.xml(150줄, SQL 4개). VO는 CprtReportVO(224줄, 별도 Mng VO 없음) |
| 제외 범위 | CprtReportController/CprtReportServiceImpl/CprtReportMapper(현업 계획보고, 별개 프로그램 — popupView와 반려 처리에서 의존), CprtRcept·CprtRceptDept·CprtResultMng(각 문서), 결재 모듈(SanctnController 문서), 공통 베이스(Generic*) |
| 전환 원칙 | 업무 로직(계획보고 승인·반려·독촉·현황 집계)은 유지, 프레임워크·설정만 전환. 팝업 상세 API는 4개 메뉴 공통으로 설계하되 승인 기능은 서버에서 권한 분리 |
| 전제 조건 | DB 스키마(TB_CPRT_*) 변경 없음, 결재 모듈(TB_COSY_SANCTN*) 동작 유지 |
| 제약 사항 | CprtReport(현업), CprtRcept, CprtRceptDept, CprtResultMng와 같은 상태 코드(COM_023, CPW_007)를 공유하므로 5개 프로그램을 같은 릴리스에서 전환해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 접수문서(RCEPT) | 감독기관 등에서 받은 문서. TB_CPRT_RCEPT. 이행요청사항(ITEM)과 이행부서(DEPT)를 가짐 |
| 이행조치 계획보고(REPORT) | 이행부서별 계획 보고. TB_CPRT_REPORT(부서당 1건) + TB_CPRT_REPORT_ITEM(요청사항별) |
| 보고 상태 COM_023 | 001 작성, 002 회수, 003 진행, 004 반려, 005 승인요청, 006 승인반려, 007 완료 |
| 제출 상태 COM_012 | 화면 표시용 파생 코드: 001 미제출, 002 승인요청(=COM_023_005), 003 승인반려(=006), 004 완료(=007) (CprtReportMngMapper.xml:L120-125) |
| 이행단계 CPW_007 | 001 계획보고, 002 결과보고, 003 완료 |
| 보고유형 CPW_005 | 001 계획보고요청, 002 즉시보고요청, 003 안내 |
| 부서 추가유형 CPW_008 | 001 접수, 002 계획(계획 단계 추가), 003 결과(결과 단계 추가) |
| 적용여부 CPW_009 | 001 적용, 002 해당없음 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CprtReportMngController.java:L6-8, CprtReportMngServiceImpl.java:L5-6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 알림 | TrsmUtil(Thread 상속, 메일·로그) | 비동기 이벤트(@TransactionalEventListener + @Async) | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | @SessionAttributes 없음. VO 생성 시 CommonVO가 세션 사용자(suserId 등)를 기본값으로 채움 (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126-141) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cprt.report (Mng 계열) | 관리부서 계획보고 승인 | 4 (Controller, Service, ServiceImpl, Mapper) + VO 공유 | VO는 CprtReportVO (CprtRceptVO → CprtRceptDeptVO → CommonVO 상속) |
| com.tyli.cpms.cprt.report (CprtReport 계열) | 현업 계획보고 | 별개 프로그램 | popupView·반려에서 의존 |
| com.tyli.cpms.cprt.rcept | 접수·이행부서·이행항목 서비스 | 주입 사용 | CprtRceptService, CprtRceptDeptService, CprtRceptItemService |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 4개 / 304줄 (+ VO 224줄 공유) | |
| Controller 수 / URL 수 | 1 / 추가 2개(popupView, ajaxTrsmSend) + 오버라이드 2개(view, exceldown) + 상속 URL 24개 | 화면 실사용 7개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 4 (select 3, update 1) | MyBatis |
| JSP 수 | 3 (CprtReportMngList, CprtReportMngView, CprtReportPopupView) | 팝업 호출 JSP 4개는 다른 프로그램 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CprtReportMngController.java:L30-31 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CprtReportMngMapper.java:L9-10 |
| 3 | mybatis-paginator | 미확인 | list.do 페이징 | PageHelper 또는 직접 페이징 | 최신 | 대체 | GenericController.java:L775-828 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | exceldown | POI 최신(SXSSF) | 최신 | 변경 | CprtReportMngController.java:L106, L129 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 쓰는 비공개 jar 없음 (import 검색 결과) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 (승인의견 confmOpn 입력에 적용) | React 출력 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | MapperConfigurer(basePackage com.tyli.cpms) | CprtReportMngMapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `com.tyli.cpms..*Impl.*` | CprtReportMngServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-security.xml | secured-object-config sqlRolesAndUrl (TB_COSY_RSC regex) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L101-134 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView | 뷰 | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.rt.report.manage / cpw.rt.report.stats.info / cpw.rt.report.info | 이행조치 계획관리 / 이행조치 보고 현황 / 이행조치 계획보고 | 엑셀 파일명, 팝업 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1364, L1376, L1388 |
| message-common.properties | common.msg.trsm.success/fail/noUser | | 알림 결과 메시지 | messages.properties | CprtReportMngController.java:L147-157 |
| globals.properties | sanctnLogicAt | 확인 필요 | 결재 진행·완료 시 저장 차단 여부 (반려 후 재작성 흐름에 영향) | application.yml | SanctnServiceImpl.java:L113 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CprtReportVO, CprtReportMngService> | 상속 | CprtReportMngController.java:L36, L50-52 | 상속 URL 24개 생성, 뷰 경로 `tilessub/cprt/report//CprtReportMng{List,View}` | 상속 제거, 사용 기능만 @RestController로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CprtReportMngServiceImpl.java:L22 | list/view 기본 구현, sanctnService 주입 | 상속 제거, 결재 서비스는 명시 주입 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CprtReportMngMapper.java:L12-13 | | MyBatis @Mapper | 하 |
| EgovMap | 반환 타입 | CprtReportMngService.java:L15, CprtReportMngController.java:L56 | listStats 결과, 이행항목 조회 파라미터 | 응답 DTO, 조회 파라미터 객체 | 하 |
| EgovMessageSource | 주입(부모) | CprtReportMngController.java:L85-128, L137, L147-157 | 엑셀 헤더·메시지 | MessageSource | 하 |
| BaseException/EgovBizException | throws/catch | CprtReportMngController.java:L71-74, L159-163 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovUserDetailsHelper (간접) | CommonVO 기본값 | CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44 | 승인자 CONFM_USER_ID, 반려 메일 발신자 | SecurityContextHolder 유틸 | 중 |
| EgovIdGnrService (간접) | 결재 ID | blueit/cpms/src/main/resources/spring/context-idgen.xml:L22-30 (sanctnIdGnrService, TB_COCM_IDGEN, prefix SI_) | 이 프로그램은 생성하지 않고 조회만 | 결재 모듈 결정 따름 | - |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn (SanctnService.sanctnReturn, SanctnUserService.trsmSanctnUserArr) | Y (사내) | 승인반려 시 결재 반려 처리, 반려 알림 수신자 조회 | 결재 모듈 API 호출로 유지 | CprtReportMngServiceImpl.java:L57, L60 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (CPW_104 반려, CPW_106 독촉) | Y | 반려 알림, 미제출 독촉 | 알림 서비스 이벤트 발행 | CprtReportMngServiceImpl.java:L62-64, L82-84, INSERT_CPSOL_BASIS.sql:L155, L157 |
| 첨부파일 | /file/fileList.do (조회만) | Y | 접수문서 첨부 조회 | 공통 파일 API | CprtReportMngView.jsp:L99-102 |
| 공통코드 | ct:comm (COM_012, CPW_008 param1=1) | Y | 제출상태·추가유형 검색 | 공통코드 API | CprtReportMngView.jsp(검색영역) |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통) | |
| 계획보고 상세 API 소유 | CprtReport(현업)에 두고 관리부서가 재사용 / CprtReportMng에 별도 | 미결 | AS-IS는 popupView가 CprtReportController.view를 직접 호출 (CprtReportMngController.java:L136) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cprt/report/CprtReportMngMapper.xml | MyBatis | CprtReportMngMapper | 4 | TO_CHAR/TO_DATE, SYSDATE, `\|\|` LIKE, 스칼라 서브쿼리, CASE 조인 | namespace 유지, EgovMap→DTO | 중 | CprtReportMngMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPRT_RCEPT, TB_COSY_CODE×5, 서브쿼리 TB_CPRT_RCEPT_DEPT, TB_CPRT_REPORT×2 | list.do/search.do(페이징), exceldown(excelTypCd=1, 전체) | TO_CHAR(TO_DATE(..,'YYYYMMDD')), REPLACE, `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | 고정 조건: STTUS_CD_ID='COM_021_005'(접수 결재완료) AND REPORT_TY_CD_ID='CPW_005_001'(계획보고). 행마다 부서 수·승인요청 수·완료 수 서브쿼리 3개 | CprtReportMngMapper.xml:L5-70 |
| view | select (CprtReportVO) | TB_CPRT_RCEPT, 서브쿼리 TB_CPRT_RCEPT_DEPT, TB_CPRT_REPORT | view.do (GenericController.view → service.view) | - | 없음 | TOTAL_CNT/REQUEST_CNT/COMPT_CNT만 반환 → 화면 "보고완료" 버튼 활성 판단 | CprtReportMngMapper.xml:L73-80 |
| listStats | select (EgovMap) | TB_CPRT_RCEPT_DEPT A, TB_CPRT_RCEPT, TB_COSY_PSN_DEPT_HIST, TB_COSY_CODE×3, TB_CPRT_REPORT B, TB_COSY_PSN_USER, 서브쿼리 TB_CPRT_REPORT_ITEM | view.do(slist), exceldown(excelTypCd=2) | TO_CHAR, CASE 식을 조인 조건으로 사용(제출상태 파생) | 없음 | 부서별 1행. 필터 submitSttusCdId/addTyCdId/deptId. APPLC_CNT = 적용(CPW_009_001) 항목 수 | CprtReportMngMapper.xml:L83-137 |
| updateSttus | update | TB_CPRT_REPORT | ajaxUpdateSttus.do, updateSttus.do (오버라이드된 service.updateSttus에서 부서마다 1회) | SYSDATE | 없음 | 006/007일 때만 CONFM_OPN/CONFM_DT/CONFM_USER_ID 갱신. **현재 상태 조건 없음** | CprtReportMngMapper.xml:L139-149 |

- 이 프로그램이 다른 Mapper를 직접 호출: CprtReportMapper.view (반려 시 SANCTN_ID 조회, CprtReportMapper.xml:L89-118 — RCEPT_ID·DEPT_ID 조건), CprtRceptDeptMapper.trsmTargetList (CprtRceptDeptService 경유), CprtRceptMapper.view/docList, CprtRceptDeptMapper.list, CprtRceptItemMapper.list (Controller의 addViewReference 경유).
- GenericMapper에 선언됐지만 XML에 없는 id: `duplchk`, `save`, `insert`, `update`, `delete` (GenericMapper.java). 상속 URL save.do/insert.do/update.do/delete.do/ajaxSave.do/ajaxInsert.do/ajaxUpdate.do/ajaxDelete.do/ajaxDuplChk.do를 호출하면 MyBatis BindingException → 실패 메시지(예외는 Controller에서 삼킴).
- **SQL Injection 위험 (`${}`)**: CprtReportMngMapper.xml `${}` 0건 (cprt 디렉터리 전체 검색 결과 0건). 정렬 파라미터(orderSegment/orderExpr → PageBounds) 경로는 공통 페이징 플러그인 소스 부재로 확인 필요 (GenericController.java:L792-806).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + 클래스 @Transactional | `*` rollback-for=Exception / GenericServiceImpl @Transactional | CprtReportMngServiceImpl 전체 | @Transactional, 조회는 readOnly | context-transaction.xml:L26-38, GenericServiceImpl.java:L26 |
| updateSttus 일괄 처리 | deptIdArr 루프 안에서 부서별 UPDATE + (반려 시) 결재 반려 + 알림 스레드 시작 | 한 트랜잭션 | 루프 전체 원자성 유지. 알림은 커밋 후 발송 | CprtReportMngServiceImpl.java:L46-67 |
| **알림과 트랜잭션 분리 안 됨** | TrsmUtil이 Thread를 상속하고 트랜잭션 안에서 start() → 이후 부서 처리 중 예외로 롤백돼도 이미 시작된 알림은 발송됨 | 반려(CPW_104), 독촉(CPW_106) | @TransactionalEventListener(AFTER_COMMIT) | CprtReportMngServiceImpl.java:L62-64, L82-84, TrsmUtil.java:L43, L68 |
| 예외 삼킴 | Controller가 EgovBizException/Exception을 catch하고 jsonView로 실패 메시지 | 서비스 경계 밖이므로 롤백은 됨 | 공통 예외 처리 | CprtReportMngController.java:L159-163 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 (이 프로그램은 신규 행을 만들지 않음) | 상태 UPDATE만 | TB_CPRT_REPORT | - |
| 참고: 결재 ID | sanctnIdGnrService(EgovTableIdGnrServiceImpl, TB_COCM_IDGEN, SI_) — 현업 CprtReport 저장 시 생성 | TB_COCM_IDGEN | 결재 모듈 문서 따름 (context-idgen.xml:L22-30) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cprt/reportmng/*")` (CprtReportMngController.java:L35). 생성자에서 filePath "/cprt/report/", fileSuffix "CprtReportMng" 지정 → 뷰 `tilessub/cprt/report//CprtReportMng{List|View}` (CprtReportMngController.java:L51, GenericController.java:L836-842, L906-915).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cprt/reportmng/list.do | GET/POST | String(뷰) | CprtReportMngList (list, cprtReportVO, ivo) | CPW_020202 메뉴 진입(주 자원) | GET /api/cprt/plan-reviews?page&size&srch* | 변경 | GenericController.java:L143-164 |
| 상속 search | /cprt/reportmng/search.do | GET/POST | String(뷰) | 동일 | CprtReportMngList.jsp:L51, CprtReportMngView.jsp:L111 | 위와 동일 | 변경 | GenericController.java:L143-164 |
| **오버라이드** view | /cprt/reportmng/view.do | GET/POST | String(뷰) | CprtReportMngView (slist=listStats, cprtReportVO=집계, ilist, dlist, rvo, docList) | CprtReportMngList.jsp:L127, CprtReportMngView.jsp:L233(부서 현황 검색) | GET /api/cprt/plan-reviews/{rceptId} (접수 요약·집계·이행항목·이행부서·관련문서) + GET /api/cprt/plan-reviews/{rceptId}/depts?submitSttusCdId&addTyCdId&deptId | 변경 | CprtReportMngController.java:L54-77 |
| **오버라이드** exceldown | /cprt/reportmng/exceldown.do | POST | void(엑셀 스트림) | excelTypCd=1 목록(12열), 2 부서별 현황(8열) | CprtReportMngList.jsp:L60, CprtReportMngView.jsp:L149 | GET /api/cprt/plan-reviews/excel, GET /api/cprt/plan-reviews/{rceptId}/depts/excel | 변경 | CprtReportMngController.java:L79-131 |
| **추가** popupView | /cprt/reportmng/popupView.do | POST(goPopupPost) | String(뷰) | `tilespopup/cprt/report//CprtReportPopupView` — CprtReportController.view 결과(cprtReportVO, rplist, dlist, rvo, docList) + POPUP_TITLE | CPW_020202(CprtReportMngView.jsp:L258), CPW_020203(CprtResultMngView.jsp:L273), CPW_020205(CprtStatsView.jsp:L228), CPS_020203(CprtResultRegist.jsp:L203, CprtResultView.jsp:L195) | GET /api/cprt/plan-reports/{rceptId}/depts/{deptId} (4개 메뉴 공통, 응답에 `approvable` 플래그는 서버가 권한·상태로 계산) | 변경 | CprtReportMngController.java:L133-139 |
| **추가** ajaxTrsmSend | /cprt/reportmng/ajaxTrsmSend.do | POST | ModelAndView(jsonView) | resultCd/message (수신자 0명이면 FAILURE + noUser) | CprtReportMngView.jsp:L284 (srchPage=TS, deptIdArr) | POST /api/cprt/plan-reviews/{rceptId}/reminders {deptIds} | 변경 | CprtReportMngController.java:L141-167 |
| 상속 ajaxUpdateSttus (서비스 오버라이드) | /cprt/reportmng/ajaxUpdateSttus.do | POST | ModelAndView(jsonView) | resultCd/message | CprtReportMngView.jsp:L308 (일괄 승인), CprtReportPopupView.jsp:L132 (단건 승인·반려) | POST /api/cprt/plan-reviews/{rceptId}/decisions {deptIds, decision: APPROVE\|REJECT, opinion} | 변경 | GenericController.java:L642-659, CprtReportMngServiceImpl.java:L42-70 |

- 이 화면에서 함께 호출하는 다른 프로그램 URL: `/cprt/rcept/updateStage.do`(CprtReportMngView.jsp:L247, 보고완료), `/cprt/rceptdept/ajaxSave.do`(L343, 부서 추가), `/cprt/rceptdept/ajaxDelete.do`(L320, 추가 부서 삭제), `/file/fileList.do`(L99), `/goPagination.do`(CprtReportMngList.jsp:L115).

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cprt/reportmng/updateSttus.do | 상태 변경(RedirectView) | **오버라이드된 service.updateSttus가 그대로 실행되어 승인·반려가 됨. TB_COSY_RSC 미등록이라 URL 권한(CPW_020202_04는 ajaxUpdateSttus.do만 등록) 검사를 우회** (확인 필요: egov-security 미매칭 URL 정책) | 제거. 즉시 차단 권장 |
| /cprt/reportmng/listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do, ajaxView.do | 목록·상세 | 동작은 함 | 제거 |
| /cprt/reportmng/regist.do, modify.do | 등록 화면 | CprtReportMngRegist.jsp 없음 → 뷰 오류 | 제거 |
| /cprt/reportmng/save.do, insert.do, update.do, delete.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do, ajaxDuplChk.do | CRUD | XML에 SQL id 없음 → BindingException | 제거 |
| /cprt/reportmng/exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿·JSP 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cprt/reportmng/{동작}.do | /api/cprt/plan-reviews (관리부서 승인), /api/cprt/plan-reports/{rceptId}/depts/{deptId} (보고 상세, 메뉴 공통) |
| 요청 파라미터 | @ModelAttribute CprtReportVO (deptIdArr 배열, srchPage) | JSON DTO. srchPage 같은 화면 모드 파라미터는 받지 않음 |
| 응답 형식 | Tiles JSP / jsonView(resultCd, message) | { code, message, data } |
| 페이징 | PageBounds + pageTotalCnt | page, size, totalCount |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 확인(미인증이면 /login.do forward 하지만 preHandle은 true 반환), 메뉴ID 세션 저장, 시스템 로그 | *.do | Spring Security + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | suserId·sdeptId·adminAt 등 모든 필드 바인딩 허용 | 이 Controller | DTO로 제한 | CprtReportMngController.java:L170-175 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | deptIdArr 등 배열 바인딩 | 전체 | 표준 JSON 배열 | dispatcher-servlet.xml:L32 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view 오버라이드 try/catch 삼킴 | listStats 예외 시 slist 없이 화면 표시 (CprtReportMngController.java:L67-75) | 예외 전파 + 공통 오류 응답 |
| ajax 결과 코드 | resultCd S/F + message, 수신자 없음은 FAILURE | HTTP 200 + 결과 건수 / 422 등 의미 있는 상태 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 1 (목록) | ExcelUtil.excelDownload(FILE_NAME=cpw.rt.report.manage, 12열: rceptNo~stageCdNm), service.list(entity) 전체 | 행 수 제한 없음 | POI SXSSF 스트리밍, 검색조건 동일 적용 (CprtReportMngController.java:L81-106) |
| 엑셀 2 (부서별 현황) | 8열: rceptNo, deptNm, reportSj, applcCnt, submitSttusCdNm, updUserNm, updDt, addTyCdNm, service.listStats | - | 동일 (L108-130) |
| 첨부 조회 | 접수문서 첨부 /file/fileList.do import | - | 공통 파일 API (CprtReportMngView.jsp:L99-102) |
| 업로드 | 해당 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 팝업 | goPopupPost(window.open + POST) 방식 → React 모달/라우트로 대체, opener.fn_setReportSearch() 콜백(CprtReportPopupView.jsp:L133-138)은 이벤트/상태 갱신으로 대체 |
| CSRF·CORS | 시스템 공통 결정 따름 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | CPW_020202_01~06: list, search, view, ajaxUpdateSttus, ajaxTrsmSend, exceldown (SECU_AT=Y) → CPW_020202 메뉴에 매핑. 권한: ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT (CPW 메뉴 COM_005_002 대상) | /api/cprt/plan-reviews/** = CPW_020202 권한 | INSERT_CPSOL_MENU.sql:L965-970, L2341-2346, L3112-3119, L3134-3145 |
| **popupView.do 미등록** | TB_COSY_RSC에 없음 → URL 권한 검사 대상 아님. 4개 메뉴(현업 CPS_020203 포함)가 쓰므로 등록하지 않은 것으로 보이나, 결과적으로 로그인한 누구나 rceptId·deptId만으로 임의 부서의 계획보고를 조회 가능 | 보고 상세 API는 "관리부서 권한 또는 해당 이행부서 소속" 데이터 권한 검사 | context-security.xml:L106-134 |
| **화면 모드 파라미터 의존** | 승인·반려 버튼은 `srchPage=M`일 때만 노출 (클라이언트 값). 서버의 승인 API는 URL 권한만 확인 | 승인 가능 여부를 서버가 판단해 응답 | CprtReportPopupView.jsp:L40, L62 |
| **updateSttus.do 우회** | 7.1(B) 참조 — 등록된 ajaxUpdateSttus.do와 같은 로직이 미등록 URL로 열려 있음 | 상속 URL 제거 | GenericController.java:L378-395 |
| 세션 사용자 | CONFM_USER_ID = #{suserId}. 서비스가 `new CprtReportVO()`로 VO를 새로 만들므로 요청 suserId가 아닌 세션 값이 들어감. 반려 알림 발신자는 entity.getSuserId() → **요청 파라미터로 바꿀 수 있음** | 서버에서만 사용자 주입 | CprtReportMngServiceImpl.java:L48-52, L63, CprtReportMngMapper.xml:L145, CommonVO.java:L581-583 |
| 데이터 권한 | 없음 (접수문서 전체) | 관리부서 전용이므로 동일, 요건 확인 | |
| 상태 전이 검증 | 없음. 승인요청(005)이 아닌 보고도 승인·반려 가능, 이행단계가 계획보고(CPW_007_001)가 아니어도 가능 (화면 버튼만 숨김) | 서버에서 `STTUS_CD_ID='COM_023_005'` 및 STAGE 조건 검증 | CprtReportMngMapper.xml:L139-149, CprtReportMngView.jsp:L150, L191 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 미등록 상속 URL(updateSttus.do)로 승인·반려 권한 우회 (확인 필요: egov-security가 미매칭 URL을 인증 사용자에게 허용하는지)
- [ ] popupView.do 데이터 권한 없음 (IDOR)
- [ ] 반려 알림 발신자 ID(suserId) 위조
- [ ] 상태 전이 서버 검증 없음
- [ ] ajaxTrsmSend의 srchPage를 TS가 아닌 값으로 보내면 접수문서 전체 이행부서에 독촉 메일 발송 (대량 발송 악용)
- [ ] XSS: confmOpn은 HTMLTagFilter 치환, 출력 `<form:textarea>` — TO-BE는 React 이스케이프

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cprt/report 패키지에 @Scheduled·Quartz 없음 (검색 결과 0건). 독촉 알림은 수동(ajaxTrsmSend) | - | - | 자동 독촉 필요 여부는 미결 | |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn | 호출 | Java 호출 | sanctnService.sanctnReturn(request, sanctnId, "", false) — 승인반려(COM_010_005 → COM_011_006), SanctnUserService.trsmSanctnUserArr(sanctnId) — 반려 알림 수신자 | 이벤트 | 결재 모듈 서비스 인터페이스로 유지. 의견 전달 여부 결정 | CprtReportMngServiceImpl.java:L56-61, SanctnServiceImpl.java:L545-557 |
| 메일·알림 | TrsmUtil → TrsmEmail(SMTP), TrsmLogService | 송신 | 별도 스레드 | CPW_104(계획보고 반려 알림), CPW_106(계획보고 독촉 알림) | 이벤트 | 알림 서비스 + 커밋 후 비동기 | TrsmUtil.java:L57-64, L92-110, INSERT_CPSOL_BASIS.sql:L155, L157 |
| 알림 대상자 | TB_CPCA_TARGET_USER_MNG / TB_CPCA_TARGET_USER (자율점검 대상자 관리 데이터) | 조회 | SQL | CprtRceptDeptMapper.trsmTargetList | - | 이행부서 담당자 결정 규칙을 서비스로 분리 | CprtRceptDeptMapper.xml:L57-79 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg / getExceptionMsg (CprtReportMngController.java:L72-74, L160-162) | SLF4J |
| 접속 로그 | CustomInterceptor SysLog | 감사 로그 이관 |
| 승인 이력 | TB_CPRT_REPORT.CONFM_* 덮어쓰기 (이력 없음). 반려 후 재작성 시 CprtReport MERGE가 CONFM_*를 비움 | 승인·반려 이력 보존 필요 여부 미결 (CprtReportMapper.xml:L131-133) |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 시스템 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 계획관리 목록 API | AS-IS 이하 (행마다 서브쿼리 3개) | 비교·부하 테스트 |
| NF-002 | 정합성 | 일괄 승인 중 일부 실패 시 전체 롤백, 알림 미발송 | 부분 반영 0건 | 장애 주입 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 승인·반려(결재 반려 호출, 알림 이벤트), 독촉(TS 필터), 상태 전이 검증 | 분기 100% |
| API 비교 | list/view/listStats/popup 결과를 AS-IS와 비교 | 일치 |
| 흐름 테스트 | 접수(CPW_020201) → 계획보고(CPS_020202) → 승인(CPW_020202) → 보고완료 → 결과관리(CPW_020203) 팝업 조회 | 시나리오 통과 |
| 메뉴 공통 테스트 | popupView 대체 API를 4개 메뉴(CPW_020202/020203/020205, CPS_020203)에서 호출, 승인 가능 여부가 CPW_020202 권한에서만 true | 통과 |
| 보안 점검 | 8.2 | 조치 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면에서 쓰는 7개 기능(목록·상세·부서현황·엑셀2종·보고상세·독촉·승인반려)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 결재 서비스(SanctnService, SanctnUserService)를 명시적으로 주입한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap(listStats 결과, 이행항목 조회 파라미터)을 DTO로 바꾼다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | popupView의 CprtReportController.view 직접 호출(Controller→Controller)을 서비스 호출로 바꾼다 | 5.3, 7.1 | TC-EGV-004 | |
| REQ-DAT-001 | CprtReportMngMapper.xml의 SQL 4개를 이관하고 결과가 AS-IS와 같아야 한다 (list 고정조건: 접수 결재완료·계획보고요청) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 제출상태(COM_012)는 보고 상태(COM_023)에서 파생하는 규칙(005→002, 006→003, 007→004, 그 외→001)을 유지한다 | 6.2 listStats | TC-DAT-002 | |
| REQ-DAT-003 | 부서별 승인·반려는 한 요청 안에서 원자적으로 처리하고, 알림은 커밋 후 발송한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 승인·반려 시 CONFM_OPN·CONFM_DT·CONFM_USER_ID를 기록하고 승인자는 인증 사용자로 설정한다 | 6.2 updateSttus, 8.1 | TC-DAT-004 | |
| REQ-WEB-001 | 계획관리 목록 API는 문서구분·발송기관·요청유형·이행단계·보고유형·접수일 기간·제목/내용 검색과 페이징, 부서수·승인요청수·완료수를 제공한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 계획관리 상세 API는 접수 요약·이행항목·이행부서·관련문서·집계(TOTAL/REQUEST/COMPT)와 부서별 현황(제출상태·추가유형·부서 필터)을 제공한다 | 7.1 view | TC-WEB-002 | |
| REQ-WEB-003 | 엑셀 다운로드 2종(목록 12열, 부서별 현황 8열)을 제공한다 | 7.5 | TC-WEB-003 | |
| REQ-WEB-004 | 계획보고 상세 API를 메뉴 공통(CPW_020202, CPW_020203, CPW_020205, CPS_020203)으로 하나만 설계하고, 승인 가능 여부는 서버가 권한·상태로 계산해 응답한다 (srchPage 파라미터 폐지) | 공유 현황, 7.1 popupView | TC-WEB-004 | |
| REQ-WEB-005 | 독촉 알림 API는 선택 부서(deptIds) 필수로 받고 수신자 수를 반환한다 (TS 분기 폐지) | 7.1 ajaxTrsmSend, 8.2 | TC-WEB-005 | |
| REQ-WEB-006 | 승인·반려 API는 반려 시 의견을 필수로 받는다 (AS-IS는 화면에서만 검사) | 7.1, CprtReportPopupView.jsp:L111-116 | TC-WEB-006 | |
| REQ-WEB-007 | 상속으로 생긴 미사용 URL 17개(updateSttus.do, regist/modify, CRUD·ajax CRUD, exceldownJxls/Jsp 등)는 만들지 않는다 | 7.1(B) | TC-WEB-007 | |
| REQ-SEC-001 | 승인·반려는 CPW_020202 메뉴 권한에서만 허용하고, CPW_020205(현황)·CPS_020203(현업)에서 여는 상세 화면은 조회만 허용한다 | 공유 현황, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 계획보고 상세 조회는 관리부서 권한 또는 해당 이행부서 소속 사용자만 허용한다 (popupView 미등록 문제 해소) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 승인·반려는 보고 상태가 승인요청(COM_023_005)이고 이행단계가 계획보고(CPW_007_001)일 때만 서버에서 허용한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | suserId 등 세션 필드는 요청에서 바인딩하지 않는다 (반려 알림 발신자 포함) | 8.1 | TC-SEC-004 | |
| REQ-INT-001 | 승인반려 시 결재 모듈의 승인반려(COM_010_005 → COM_011_006)를 호출하고, 반려 의견을 결재 의견에도 남길지 결정해 반영한다 | 10, 결재 연동 추적 | TC-INT-001 | |
| REQ-INT-002 | 반려 알림(CPW_104)은 기안자·결재자에게, 독촉 알림(CPW_106)은 선택 부서의 대상자(TB_CPCA_TARGET_USER)에게 발송한다 | 10 | TC-INT-002 | |
| REQ-LOG-001 | 승인·반려·독촉 처리를 감사 로그로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — popupView**: 응답 모델(cprtReportVO, rplist, dlist, rvo, docList)과 `srchPage=M` 분기를 CPW_020202용으로 바꾸면 CPW_020203·CPW_020205·CPS_020203의 계획보고 조회 팝업이 같이 바뀜. 현업(CPS_020203)에 승인 버튼이 노출되거나 조회가 깨질 수 있음 | 상 | 중 | 상세 API를 메뉴 공통 계약으로 고정하고 4개 메뉴 회귀 테스트 (REQ-WEB-004) | |
| RSK-002 | **공유로 인한 변경 영향 — CprtReportController 의존**: popupView는 현업 프로그램 CprtReportController.view와 그 addViewReference에 의존 → 현업 계획보고 화면 수정이 관리부서 4개 메뉴 팝업에 전파됨 | 상 | 중 | 상세 조회를 서비스로 분리해 두 Controller가 공유 (REQ-EGV-004) | |
| RSK-003 | **공유로 인한 변경 영향 — 상태 코드**: COM_023(보고 상태)·CPW_007(이행단계)을 CprtReport(현업)·CprtResultMng·CprtRcept와 공유. 승인 값(007)이나 단계 값을 바꾸면 CprtResultMng 목록(계획 완료 서브쿼리, CprtResultMngMapper.xml:L48)과 CprtRcept.updateStage 흐름이 깨짐 | 상 | 중 | 상태 코드 enum을 공통 모듈로 두고 5개 프로그램 동시 전환 | |
| RSK-004 | **공유로 인한 변경 영향 — CprtRcept·CprtRceptDept 서비스**: addViewReference가 CprtRceptService.view/docList, CprtRceptDeptService.list, CprtRceptItemService.list를 그대로 씀 → CPW_020201용으로 해당 서비스 반환값을 바꾸면 이 화면 상세가 깨짐 | 중 | 중 | 접수 요약 조회 DTO를 공통 계약으로 | |
| RSK-005 | 미등록 상속 URL(updateSttus.do)로 승인 권한 우회 | 상 | 중 | 상속 제거, AS-IS 운영 중이면 즉시 차단 검토 | |
| RSK-006 | 트랜잭션 안에서 알림 스레드가 시작되어 롤백 후에도 메일 발송 | 중 | 하 | 커밋 후 이벤트 | |
| RSK-007 | 서버 상태 전이 검증이 없어 TO-BE에서 그대로 옮기면 잘못된 승인 데이터 생성 | 중 | 중 | REQ-SEC-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | egov-security에서 TB_COSY_RSC에 없는 URL(popupView.do, updateSttus.do)의 접근 정책 (인증만으로 허용되는지) | 8.1 | 개발팀 | | 미결 | |
| 2 | 계획보고 상세 API의 소유 프로그램(CprtReport 또는 CprtReportMng) | 5.3 | 아키텍트 | | 미결 | |
| 3 | 반려 의견을 결재 의견 이력에도 저장할지 | 10 | 업무 담당 | | 미결 | |
| 4 | 승인·반려 이력 보존(현재 덮어쓰기) | 11 | 업무 담당 | | 미결 | |
| 5 | CPW_020205(현황)에서 여는 계획보고 팝업은 읽기 전용이 맞는지 (결과보고 팝업은 승인 가능 — CprtResultMng 문서 참조) | 공유 현황 | 업무 담당 | | 미결 | |
| 6 | sanctnLogicAt 운영값 | 4.3 | 운영팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CprtReportMngController extends GenericController | PlanReviewController (@RestController, /api/cprt/plan-reviews) |
| popupView → CprtReportController.view | PlanReportQueryService.getDetail(rceptId, deptId) — 4개 메뉴 공통 |
| CprtReportMngServiceImpl extends GenericServiceImpl | PlanReviewService (@Service, @Transactional) |
| updateSttus(deptIdArr 루프) + sanctnReturn + TrsmUtil | decide(rceptId, deptIds, decision, opinion) + 결재 모듈 호출 + AFTER_COMMIT 알림 이벤트 |
| trsmSend(srchPage=TS) | sendReminders(rceptId, deptIds) |
| resultType EgovMap | PlanReviewListItem, PlanReviewDeptStatus DTO |
| ExcelUtil.excelDownload | POI SXSSF 다운로드 |
| Tiles 뷰 / goPopupPost | React 화면·모달 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper
- [x] EgovMap, EgovMessageSource, BaseException/EgovBizException
- [x] javax.servlet import (Controller L6-8, ServiceImpl L5-6)
- [x] `${` 검색: 0건
- [x] Oracle 문법: TO_CHAR, TO_DATE, SYSDATE, REPLACE, `||`, 스칼라 서브쿼리
- [x] 결재 연동: sanctnReturn, trsmSanctnUserArr, 결재 종류 CPW_00102 콜백
- [x] 알림: TrsmUtil CPW_104, CPW_106
- [x] 배치 키워드: 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 상태 코드 enum·접수 요약 DTO를 cprt 공통 모듈로 정의 (CprtRcept·CprtResultMng 문서와 공동)
2. 계획보고 상세 조회 서비스 분리 (CprtReport와 공유)
3. PlanReviewService(승인·반려·독촉) 작성, 결재 모듈·알림 이벤트 연계
4. REST Controller 작성, 메뉴별 권한 매핑(CPW_020202 승인, 4개 메뉴 조회)
5. 4개 메뉴 회귀 테스트, AS-IS 결과 비교
