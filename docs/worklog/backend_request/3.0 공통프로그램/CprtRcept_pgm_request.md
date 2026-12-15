# CprtRcept 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.25. `CprtRceptController`(`/cprt/rcept/*`)는 메뉴 3개에서 사용됩니다. CPW_020201(접수문서관리)이 진입 메뉴이고, CPW_020202·CPW_020203은 "보고완료/결과완료" 버튼에서 이행단계 수정(`updateStage.do`)만 호출합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_020201 | 내부통제 관리 > 이행과제관리 > 접수문서관리 | 관리부서 CPW | 진입 | list.do(주 자원), search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do | CprtRceptList.jsp:L46, L56, L57, L124 / CprtRceptRegist.jsp:L191, L194, L328 / CprtRceptView.jsp:L124-128 / 메인 할일 목록 IncToDoList.jsp:L161(list.do, menuId CPW_020201) |
| CPW_020202 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | 관리부서 CPW | 호출(ajax) | updateStage.do (stageCdId=CPW_007_002) | CprtReportMngView.jsp:L237-251 |
| CPW_020203 | 내부통제 관리 > 이행과제관리 > 이행조치 결과관리 | 관리부서 CPW | 호출(ajax) | updateStage.do (stageCdId=CPW_007_003) | CprtResultMngView.jsp:L282-296 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L60-63
- URL 권한 등록: CPW_020201_01~11 (L950-960). 메뉴 매핑은 CPW_020201 ← 01~08, 11 / **updateStage(CPW_020201_09)는 CPW_020202 메뉴에만 매핑** (L2331-2339, L2347). CPW_020203 메뉴에는 매핑 없음.

### 메뉴별 동작 분기

| URL | 분기 조건 | CPW_020201 | CPW_020202 | CPW_020203 | 서버 검증 | 출처 |
|---|---|---|---|---|---|---|
| updateStage.do | `stageCdId` | (호출 안 함) | CPW_007_002(결과보고) → 이행부서 담당자 전원에게 알림 CPW_105 발송 후 단계 변경 | CPW_007_003(완료) → 알림 없이 단계 변경 | stageCdId 값·현재 단계·전 부서 완료 여부 검증 없음 (화면에서 totalCnt==comptCnt만 확인) | CprtRceptServiceImpl.java:L130-151, CprtReportMngView.jsp:L238-241, CprtResultMngView.jsp:L283-286 |
| view.do | 접수 상태 `calBtn` (진행 COM_021_003 / 완료 COM_021_005이면 false) | 수정·삭제 버튼 숨김 | - | - | delete.do는 서버에서 상태 확인 없음 (6.3) | CprtRceptVO.java:L116-122, CprtRceptView.jsp:L126-129 |
| insert.do / update.do | `sttusCdId` (화면 fn_save 인자: 작성 COM_021_001 / 진행 COM_021_003=결재상신) | 결재상신 시 이행요청사항·이행부서·결재선 필수(화면 검사) | - | - | 서버는 validator 규칙만 (이행항목·부서 필수 검사 없음) | CprtRceptRegist.jsp:L259-328, blueit/cpms/src/main/resources/validator/cprt/rcept/CprtRcept.xml:L8-80 |
| list.do (Mapper `list`) | `srchPage == "SRCH"` | 미사용 (전체 접수문서) | - | - | 현업 CPS_020201(`/cprt/rceptsrch`, CprtRceptSrchController)이 같은 SQL을 SRCH로 호출 → 결재완료 + (공개 또는 sdeptId 소속 이행부서) | CprtRceptMapper.xml:L60-67, CprtRceptSrchController.java:L62 |

### 이행과제관리(cprt) 4개 공유 프로그램의 메뉴별 조합

No.15 CprtReportMng, No.25 CprtRcept, No.55 CprtRceptDept, No.56 CprtResultMng는 같은 메뉴를 나눠 씁니다. 각 프로그램 문서: [CprtReportMng_pgm_request.md](CprtReportMng_pgm_request.md), [CprtRceptDept_pgm_request.md](CprtRceptDept_pgm_request.md), [CprtResultMng_pgm_request.md](CprtResultMng_pgm_request.md)

| 메뉴ID | 메뉴명 | 진입 프로그램 | CprtRcept (/cprt/rcept) | CprtRceptDept (/cprt/rceptdept) | CprtReportMng (/cprt/reportmng) | CprtResultMng (/cprt/resultmng) |
|---|---|---|---|---|---|---|
| CPW_020201 | 접수문서관리 | CprtRcept | **진입** | - (이행부서는 CprtRcept가 deptIdArr로 직접 저장) | - | - |
| CPW_020202 | 이행조치 계획관리 | CprtReportMng | 호출 updateStage.do (→ CPW_007_002) | 호출 ajaxSave.do(CPW_008_002), ajaxDelete.do | **진입** + popupView(srchPage=M) | - |
| CPW_020203 | 이행조치 결과관리 | CprtResultMng | 호출 updateStage.do (→ CPW_007_003) | 호출 ajaxSave.do(CPW_008_003), ajaxDelete.do | 팝업 popupView (읽기) | **진입** + popupView(srchPage=M) |
| CPW_020205 | 이행조치 현황 | CprtStats(별개) | - | - | 팝업 popupView (읽기) | 팝업 popupView(srchPage=M) |
| CPS_020203 | (현업) 이행조치 결과보고 | CprtResult(별개) | - | - | 팝업 popupView (읽기) | - |

**서비스 계층 간접 공유** — 이 프로그램의 Service/Mapper는 화면 URL보다 훨씬 넓게 쓰입니다 (변경 영향 범위 판단에 중요):

| CprtRcept 구성요소 | 호출하는 다른 프로그램 (메뉴) | 사용 메서드 | 출처 |
|---|---|---|---|
| CprtRceptService | CprtReportMngController (CPW_020202), CprtResultMngController (CPW_020203), CprtReportController (CPS_020202), CprtResultController (CPS_020203), CprtStatsController (CPW_020205), CprtRceptSrchController (CPS_020201) | view, docList, list(SRCH) | CprtReportMngController.java:L60-61, CprtResultMngController.java:L61-62, CprtReportController.java:L49-50, CprtResultController.java:L39-42, CprtStatsController.java:L58, CprtRceptSrchController.java:L33, L62 |
| CprtRceptServiceImpl.sanctnAfterCall | 결재 모듈 SanctnServiceImpl.sanctnProcsAfter (결재 종류 CPW_00101) | 리플렉션 호출 | SanctnServiceImpl.java:L667-711, INSERT_CPSOL_BASIS.sql:L11-12 |
| CprtRceptItemService / CprtRceptItemMapper (rcept 패키지, 이 프로그램이 저장) | CprtReportMng, CprtResultMng (ilist) | list | CprtReportMngController.java:L58, CprtResultMngController.java:L59 |

### 데이터 흐름 (공유 테이블)

| 단계 | 메뉴 / 프로그램 | 주요 처리 | 쓰는 테이블 | 상태 코드 변화 | 출처 |
|---|---|---|---|---|---|
| 1 접수 | CPW_020201 / **CprtRcept** | 접수문서·이행요청사항·이행부서·관련문서 저장, 결재 상신(CPW_00101) | TB_CPRT_RCEPT, TB_CPRT_RCEPT_ITEM, TB_CPRT_RCEPT_DEPT(ADD_TY CPW_008_001), TB_CPRT_RCEPT_DOC | STTUS COM_021_001(작성) / 003(진행) | CprtRceptServiceImpl.java:L40-66 |
| 1-1 접수 결재 완료 | 결재 콜백 / **CprtRcept.sanctnAfterCall** | 접수번호(이행YYYYMM-NNN) 채번, 이행단계 설정, 이행부서 알림 | TB_CPRT_RCEPT | COM_021_005, STAGE 계획요청→CPW_007_001 / 즉시요청→CPW_007_002 / 안내→CPW_007_003 | CprtRceptServiceImpl.java:L155-224, CprtRceptMapper.xml:L248-257 |
| 2 계획보고 작성·결재 | CPS_020202 / CprtReport(별개) | 부서별 계획보고 → 결재 완료 시 승인요청 | TB_CPRT_REPORT, TB_CPRT_REPORT_ITEM | COM_023_005 | CprtReportServiceImpl.java:L30-117 |
| 3 계획 승인·부서 조정 | CPW_020202 / CprtReportMng, CprtRceptDept | 승인·반려, 독촉, 계획 단계 부서 추가·삭제 | TB_CPRT_REPORT, TB_CPRT_RCEPT_DEPT | COM_023_007 / 006 | CprtReportMngServiceImpl.java:L42-89 |
| 3-1 계획보고 완료 | CPW_020202 → **CprtRcept.updateStage** | 결과보고 단계로, 알림 CPW_105 | TB_CPRT_RCEPT.STAGE_CD_ID | CPW_007_001 → 002 | CprtRceptServiceImpl.java:L130-151 |
| 4 결과보고 작성·결재 | CPS_020203 / CprtResult(별개) | 항목별 결과보고 → 승인요청 | TB_CPRT_RESULT_ITEM | COM_023_005 | CprtResultServiceImpl.java |
| 5 결과 승인·부서 조정 | CPW_020203 / CprtResultMng, CprtRceptDept | 항목별 승인·반려, 독촉, 결과 단계 부서 추가(즉시보고) | TB_CPRT_RESULT_ITEM, TB_CPRT_RCEPT_DEPT | COM_023_007 / 006 | CprtResultMngServiceImpl.java:L41-92 |
| 5-1 결과보고 완료 | CPW_020203 → **CprtRcept.updateStage** | 이행 완료 (알림 없음) | TB_CPRT_RCEPT.STAGE_CD_ID | CPW_007_002 → 003 | CprtRceptServiceImpl.java:L134 |

공유 테이블 읽기/쓰기 매트릭스:

| 테이블 | CprtRcept | CprtRceptDept | CprtReportMng | CprtResultMng | 별개 프로그램 |
|---|---|---|---|---|---|
| TB_CPRT_RCEPT | **C R U D** (STTUS, STAGE, RCEPT_NO) | - | R | R | CprtReport/Result/Stats/RceptSrch R |
| TB_CPRT_RCEPT_DEPT | **C D** (수정 시 deleteAll 후 재입력) | C(MERGE) R D | R | R | Report/Result/Stats R |
| TB_CPRT_RCEPT_ITEM | **C D** | - | R | R | ReportItem/Result/Stats R |
| TB_CPRT_RCEPT_DOC (+TB_COCM_GWDOC) | **C R D** | - | R | R | - |
| TB_CPRT_REPORT / _ITEM | - (**접수 삭제 시 삭제 안 함**) | - | U R | R | CprtReport C U D |
| TB_CPRT_RESULT_ITEM | - (**접수 삭제 시 삭제 안 함**) | - | - | U R | CprtResult C U D |
| TB_COSY_SANCTN 계열 | 결재 생성(comSanctn S), 완료 콜백 | - | sanctnReturn | sanctnReturn | SanctnService |

### 결재 연동 추적 (이 프로그램 관점)

| 구분 | 내용 | 출처 |
|---|---|---|
| 결재 문서 종류 | CPW_00101 "이행실태 접수문서", SANCTN_TY COM_005_002(관리부서), 1인결재 N, CNNC_RSC_ID CPW_020201_03(view.do), 콜백 CprtRceptServiceImpl.sanctnAfterCall | INSERT_CPSOL_BASIS.sql:L11-12 |
| 결재선 화면 | Regist에 `/sanctn/incSanctnLine.do` import (psanctnKndId=CPW_00101, psanctnId, psanctnSjNm=docSj) → hidden sanctnVriablNm=sanctnId, sanctnSjNm, sanctnSttusNm=sanctnSttusCdId, sanctnCnncNm=cnncParam 전송. View에 `/sanctn/incSanctn.do` (결재 현황) | CprtRceptRegist.jsp:L20-24, CprtRceptView.jsp:L7-9, blueit/cpms/WebContent/WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp:L8-12, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/ParamSanctnVO.java:L17, L29, L32 |
| 결재 ID 생성 | insert/update에서 sanctnService.getSanctnId → sanctnVriablNm(sanctnId) getter가 비어 있으면 sanctnIdGnrService(TB_COCM_IDGEN, prefix SI_)로 채번 후 setter 호출 | CprtRceptServiceImpl.java:L45, GenericServiceImpl.java:L126, SanctnServiceImpl.java:L73-100, context-idgen.xml:L22-30 |
| 결재 등록 | 저장 후 comSanctn(request, entity, "S"): 결재 진행(COM_011_003)/완료(005)면 저장 차단(sanctnLogicAt≠N일 때), 제목=getDocSj(), 연결 매개변수=getCnncParam()=`rceptId=..&reportTyCdId=..`, 상태=getSanctnSttusCdId()=(sttusCdId==COM_021_003) → sanctnSave | CprtRceptServiceImpl.java:L52-54, SanctnServiceImpl.java:L104-147, CprtRceptVO.java:L104-113 |
| 결재 중 상태 | 콜백이 결재 상태를 접수 상태로 1:1 매핑: COM_011_001→COM_021_001, 002→002, 003→003, 004→004, 005→005 (COM_011_006 승인반려는 매핑 없음 → 빈 값으로 UPDATE될 수 있으나 접수문서는 승인반려 경로가 없음 (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조)) | CprtRceptServiceImpl.java:L164-180 |
| 결재 완료 후처리 | updateSttus(COM_021_005 → RCEPT_NO 채번) → updateStage(보고유형별) → 계획/즉시 보고면 이행부서 담당자(trsmTargetArr)에게 CPW_101/CPW_102 알림 | CprtRceptServiceImpl.java:L182-218 |
| 콜백 호출 방식 | SanctnServiceImpl.sanctnProcsAfter가 TB_COSY_SANCTN_KND.STTUS_CLASS_NM("CprtRceptServiceImpl")의 첫 글자를 소문자로 바꿔 `context.getBean("cprtRceptServiceImpl")` → `getDeclaredMethod("sanctnAfterCall", EgovMap.class).invoke` | SanctnServiceImpl.java:L693-707 |
| 삭제 시 결재 | **CprtRceptServiceImpl.delete가 super.delete(Object)를 호출해 comSanctn "D"(결재 진행·완료 시 삭제 차단 + 결재 데이터 삭제)를 거치지 않음** | CprtRceptServiceImpl.java:L68-72, GenericServiceImpl.java:L142-151 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 반복 인용은 파일명만 (아래 경로표) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 |
| 난이도 | 상 · 중 · 하 |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

| 파일명 | 전체 경로 |
|---|---|
| CprtRcept*.java (Controller, Service, ServiceImpl, Mapper, VO, Item*, Dept*, SrchController) | blueit/cpms/src/main/java/com/tyli/cpms/cprt/rcept/ |
| CprtReport*.java / CprtResult*.java / CprtStats*.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/report/, .../cprt/result/ |
| CprtRceptMapper.xml, CprtRceptItemMapper.xml, CprtRceptDeptMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/rcept/ |
| Cprt*.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cprt/{rcept,report,result}/ |
| IncToDoList.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cocm/layout/ |
| GenericController.java, GenericServiceImpl.java, GenericService.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| SanctnServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/ |
| INSERT_CPSOL_MENU.sql, INSERT_CPSOL_BASIS.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CprtRceptController (사용 메뉴 3개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | CprtRceptList/Regist/View JSP는 React로 별도 전환. 계획관리·결과관리 화면은 updateStage API를 호출 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CprtRceptController(123줄), CprtRceptService(23줄), CprtRceptServiceImpl(232줄), CprtRceptMapper(23줄), CprtRceptVO(386줄), CprtRceptMapper.xml(281줄, SQL 11개 + selectKey 1). 이 ServiceImpl이 직접 쓰는 CprtRceptItemMapper(12줄)/XML(31줄, SQL 4개) 포함 |
| 제외 범위 | CprtRceptDept(No.55 별도 문서 — 단 insertRceptDept/deleteAll로 이 프로그램이 TB_CPRT_RCEPT_DEPT를 직접 씀), CprtRceptSrchController(CPS_020201, 별개 — 이 Service 공유), 결재 모듈, 공통 베이스 |
| 전환 원칙 | 업무 로직(접수 CRUD, 결재 연동, 접수번호 채번, 단계 전환·알림) 유지. CprtRceptService는 cprt 업무 전체의 접수 조회 서비스이므로 공통 계약(DTO)으로 정의 |
| 전제 조건 | DB 스키마 변경 없음, 결재 종류 CPW_00101 데이터 유지 |
| 제약 사항 | updateStage는 CPW_020202/CPW_020203이, sanctnAfterCall은 결재 모듈이 호출하므로 호출 계약을 함께 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 접수문서(RCEPT) | TB_CPRT_RCEPT. RCEPT_ID('RGI_n'), RCEPT_NO('이행YYYYMM-NNN', 결재 완료 시 채번) |
| 이행요청사항(ITEM) | TB_CPRT_RCEPT_ITEM (RCEPT_ID, ITEM_SN 1부터) |
| 이행부서(DEPT) | TB_CPRT_RCEPT_DEPT (RCEPT_ID, DEPT_ID, DEPT_BGNDE, ADD_TY_CD_ID) |
| 관련문서(DOC) | TB_CPRT_RCEPT_DOC ↔ TB_COCM_GWDOC(그룹웨어 문서) |
| 접수 상태 COM_021 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 |
| 이행단계 CPW_007 | 001 계획보고, 002 결과보고, 003 완료 |
| 보고유형 CPW_005 | 001 계획보고요청, 002 즉시보고요청, 003 안내 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | CprtRceptController.java:L6-8, CprtRceptServiceImpl.java:L7-8 |
| 퍼시스턴스 | MyBatis + paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | PL/SQL 익명 블록 사용(delete) |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=CprtRceptVO.class) — SessionStatus.setComplete 호출 없음 (CprtRceptController.java:L29) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cprt.rcept (Rcept 계열) | 접수문서 관리 | 5 | VO 상속: CprtRceptVO → CprtRceptDeptVO → CommonVO. CprtReportVO·CprtResultVO가 다시 CprtRceptVO를 상속 |
| com.tyli.cpms.cprt.rcept (Item 계열) | 이행요청사항 | Service/Impl/Mapper (EgovMap 타입) | Controller 없음 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 787줄 (+Item 3개 52줄) | |
| Controller 수 / URL 수 | 1 / 추가 2개(updateStage, ajaxRceptStatsList) + 오버라이드 1개(exceldown) + 상속 24개 | 화면 실사용 10개 |
| SQL Mapper XML / SQL 수 | 2 / 15 (Rcept 11 + selectKey 1, Item 4) | |
| JSP 수 | 3 (CprtRceptList, CprtRceptRegist, CprtRceptView) | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | 예외, @Mapper, EgovMap | 업무 예외, MyBatis @Mapper, DTO | Boot 관리 | 대체 | CprtRceptServiceImpl.java:L16-18 |
| 2 | egovframework.rte (fdl.idgnr) 간접 | 미확인 | 결재 ID 채번 | 결재 모듈 결정 | - | 대체 | context-idgen.xml:L22 |
| 3 | commons-validator | 미확인 | CprtRcept.xml 검증 | Bean Validation | Boot 관리 | 대체 | validator/cprt/rcept/CprtRcept.xml |
| 4 | Apache POI (ExcelUtil) | 미확인 | exceldown | POI 최신 | 최신 | 변경 | CprtRceptController.java:L113 |
| 5 | mybatis-paginator / Tiles | 미확인 | 페이징 / 뷰 | 대체 / 제거 | - | 대체/제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator, commons-validator(springmodules) | 미확인 | 유지보수 중단 | PageHelper, Bean Validation | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 직접 사용 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | 문서제목·내용·이행요청사항 입력 XSS 치환 | React 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do, multipart(등록 화면 enctype=multipart/form-data) | /api/**, multipart 설정 | web.xml:L81, CprtRceptRegist.jsp:L6 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + pointcut *Impl.* (JDK 동적 프록시) | 접수 저장·결재 콜백 트랜잭션 | @Transactional. 프록시 방식(CGLIB 기본) 변경 시 결재 콜백 리플렉션 호출 영향 확인 | 변경 | context-transaction.xml:L26-39 |
| context-idgen.xml | sanctnIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN SANCTN_ID, SI_) | 결재 ID | 결재 모듈 대체 구현 | 대체 | context-idgen.xml:L22-30 |
| context-security.xml | sqlRolesAndUrl | /cprt/rcept/* 권한 | AuthorizationManager | 변경 | context-security.xml:L101-134 |
| validator 설정 | validator/cprt/rcept/CprtRcept.xml (form cprtRceptVO) | 필수·길이·날짜 검증 | Bean Validation | 대체 | CprtRcept.xml:L8-80 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.rt.rcept.manage 외 cpw.rt.rcept.* | 접수문서관리 등 | 엑셀 제목·헤더 | messages.properties | message-common.properties:L1359 |
| globals.properties | sanctnLogicAt | 확인 필요 | 결재 진행·완료 시 저장 차단 | application.yml | SanctnServiceImpl.java:L113 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CprtRceptVO, CprtRceptService> | 상속 | CprtRceptController.java:L30, L38-40 | 상속 URL 24개, 뷰 tilessub/cprt/rcept/CprtRcept{List,View,Regist} | 상속 제거 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CprtRceptServiceImpl.java:L21 | insert/update/delete/sanctnAfterCall 오버라이드, fileService·sanctnService 주입 | 상속 제거, 파일·결재 서비스 조합 | 중 |
| GenericService.sanctnAfterCall(EgovMap) | 인터페이스 계약 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericService.java:L44 | 결재 모듈이 리플렉션으로 호출 | SanctnCallback 인터페이스(타입 안전 DTO) | 중 |
| EgovMap | 파라미터·결과 | CprtRceptServiceImpl.java:L86-90, L120-123, L156; CprtRceptItemMapper.java:L10 (GenericMapper<EgovMap>) | 이행항목·관련문서 입력, 결재 콜백 인자 | DTO | 하 |
| EgovMessageSource / BaseException / EgovBizException | 주입·예외 | CprtRceptController.java:L48-58, CprtRceptServiceImpl.java:L219-223 | 메시지, 예외 래핑 | MessageSource, 업무 예외 | 하 |
| EgovUserDetailsHelper (간접) | CommonVO 기본값 | CommonVO.java:L126-141, CommonUtil.java:L37-44 | RGS/UPD_USER_ID, SRCH 조건 sdeptId | SecurityContext 유틸 | 중 |
| ComDefaultBeanValidator | 부모에서 호출 | GenericController.java:L997-1012 | insert/update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y | 접수문서 결재(CPW_00101) 생성·콜백 | 결재 모듈 API + 콜백 인터페이스 | 결재 연동 추적 표 |
| 첨부파일 | com.tyli.cpms.cocm.file (fileService.comFile) | Y | 등록 화면 /file/fileUpload.do, 상세 /file/fileList.do, 저장 시 comFile "S" | 공통 파일 API | CprtRceptRegist.jsp:L182-184, CprtRceptView.jsp:L115-117, CprtRceptServiceImpl.java:L44 |
| 알림 | TrsmUtil (CPW_101, CPW_102, CPW_105) | Y | 결재 완료·단계 전환 알림 | 알림 이벤트 | CprtRceptServiceImpl.java:L145-147, L209-215 |
| 그룹웨어 관련문서 | TB_COCM_GWDOC | Y | 관련문서 연결 | 이관 | CprtRceptMapper.xml:L219-229 |
| 부서 선택 팝업 | goFindDeptPopup (공통 JS) | Y | 접수부서·이행부서 선택 | 공통 조직 조회 API | CprtRceptRegist.jsp:L164, L216-256, L315 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | |
| 결재 콜백 방식 | 리플렉션(빈 이름+메서드명 DB 저장) 유지 / 인터페이스 기반 | 미결 (결재 모듈 문서와 공동 결정) | SanctnServiceImpl.java:L693-707 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cprt/rcept/CprtRceptMapper.xml | MyBatis | CprtRceptMapper | 11 (+selectKey 1) | NVL, SUBSTR/TO_NUMBER 채번, LPAD, TO_CHAR/TO_DATE, SYSDATE, `\|\|`, **PL/SQL BEGIN…END 블록** | 블록 분리, 채번 변경 | 중 | CprtRceptMapper.xml |
| sqlmap/mappers/oracle/cprt/rcept/CprtRceptItemMapper.xml | MyBatis | CprtRceptItemMapper | 4 | - | 유지 | 하 | CprtRceptItemMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPRT_RCEPT, TB_COSY_PSN_DEPT_HIST, TB_COSY_CODE×7, TB_COSY_PSN_USER, (SRCH) 서브쿼리 TB_CPRT_RCEPT_DEPT | list/search.do(페이징), exceldown(전체), **CprtRceptSrchController(CPS_020201, srchPage=SRCH)** | TO_CHAR(TO_DATE), CASE, REPLACE, `\|\|` LIKE | 없음 | SRCH: 결재완료 AND (공개 OR #{sdeptId} 소속 이행부서). srchTy sj/cn/sd/dn | CprtRceptMapper.xml:L5-99 |
| view | select (CprtRceptVO) | TB_CPRT_RCEPT 외 코드·부서이력 조인 | view/modify.do, **CprtReportMng·CprtResultMng·CprtReport·CprtResult·CprtStats·CprtRceptSrch 상세(rvo)**, updateStage, sanctnAfterCall | TO_CHAR | 없음 | | CprtRceptMapper.xml:L101-158 |
| insert (selectKey) | selectKey BEFORE | TB_CPRT_RCEPT | insert.do | `'RGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(RCEPT_ID,5))),0)+1)` | 없음 | MAX+1 → 동시 등록 시 PK 충돌 위험 | CprtRceptMapper.xml:L161-163 |
| insert | insert | TB_CPRT_RCEPT | insert.do | REPLACE(날짜 '-'), SYSDATE | 없음 | RGS/UPD_USER_ID=#{suserId} | CprtRceptMapper.xml:L160-177 |
| update | update | TB_CPRT_RCEPT | update.do (super.update) | REPLACE, SYSDATE | 없음 | 전 컬럼 덮어쓰기(SANCTN_ID·STTUS·STAGE 포함 — 요청 값) | CprtRceptMapper.xml:L179-206 |
| delete | delete (PL/SQL 블록) | TB_CPRT_RCEPT_DOC, TB_CPRT_RCEPT | delete.do (super.delete(Object)) | `BEGIN DELETE..; DELETE..; END;` | 없음 | MyBatis에서 익명 블록 실행 → TO-BE에서 문 2개로 분리 권장 | CprtRceptMapper.xml:L208-216 |
| docList | select | TB_CPRT_RCEPT_DOC, TB_COCM_GWDOC | addViewReference, **CprtReportMng·CprtResultMng·CprtReport·CprtResult 상세** | - | 없음 | | CprtRceptMapper.xml:L219-229 |
| docDelete / docInsert | delete / insert | TB_CPRT_RCEPT_DOC | insertDoc (insert·update 시 전체 삭제 후 재입력) | - | 없음 | | CprtRceptMapper.xml:L232-246 |
| updateSttus | update | TB_CPRT_RCEPT | sanctnAfterCall, **상속 updateSttus.do/ajaxUpdateSttus.do** | 접수번호 채번 `'이행'\|\|TO_CHAR(SYSDATE,'YYYYMM')\|\|'-'\|\|LPAD(NVL(MAX(TO_NUMBER(SUBSTR(RCEPT_NO,10))),0)+1,3,'0')` (STTUS=COM_021_005일 때) | 없음 | 월별 MAX+1 → 동시 결재 완료 시 번호 중복 가능. SUBSTR(RCEPT_NO,3,6)은 '이행' 2글자 문자 단위 전제 | CprtRceptMapper.xml:L248-257 |
| updateStage | update | TB_CPRT_RCEPT | updateStage.do (CPW_020202/020203), sanctnAfterCall | - | 없음 | | CprtRceptMapper.xml:L260-264 |
| rceptStatsList | select | TB_COSY_CODE(CPW_006), TB_CPRT_RCEPT | ajaxRceptStatsList.do | SUBSTR(RCEPT_DE,0,4), TO_CHAR(SYSDATE) | 없음 | 올해 요청유형별 전체·완료·진행 건수. **화면 호출처 없음** | CprtRceptMapper.xml:L267-281 |
| (Item) list / insert / delete / deleteAll | select / insert / delete | TB_CPRT_RCEPT_ITEM | addViewReference(ilist), insertRceptItem, deleteRceptCom | - | 없음 | list는 CprtReportMng·CprtResultMng도 사용 | CprtRceptItemMapper.xml:L5-30 |

- 이 ServiceImpl이 다른 프로그램의 Mapper를 직접 씀: CprtRceptDeptMapper.insert / deleteAll (CprtRceptServiceImpl.java:L27, L77, L106), CprtRceptDeptService.trsmTargetArr (L142, L206).
- GenericMapper 선언 중 XML에 없는 id: `duplchk`, `save` → save.do, ajaxSave.do, ajaxDuplChk.do 호출 시 실패.
- **SQL Injection 위험 (`${}`)**: 0건. 정렬 파라미터 경로는 공통 페이징 플러그인 확인 필요.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | `*` rollback-for=Exception | CprtRceptServiceImpl 전체 | @Transactional | context-transaction.xml:L26-39 |
| insert 순서 | 파일 저장 → 결재ID → TB_CPRT_RCEPT → ITEM → DEPT → DOC → 결재 등록 | 한 트랜잭션 (파일은 디스크라 롤백 불가) | 보상 처리 | CprtRceptServiceImpl.java:L40-56 |
| update 순서 | DEPT·ITEM 전부 삭제 → 재입력 → DOC 재입력 → super.update(파일·결재ID·UPDATE·comSanctn) | comSanctn이 결재 진행·완료면 예외 → 전체 롤백 | 상태 확인을 맨 앞으로 이동 | CprtRceptServiceImpl.java:L58-66 |
| **delete** | DEPT·ITEM 삭제 → super.delete(Object) = mapper.delete만 | 첨부파일 삭제·결재 삭제·결재 상태 확인을 건너뜀. TB_CPRT_REPORT/_ITEM, TB_CPRT_RESULT_ITEM은 남음 | 상태 검증 + 하위 데이터 처리 정책 결정 | CprtRceptServiceImpl.java:L68-72 |
| 결재 콜백 | sanctnAfterCall은 결재 처리 트랜잭션 안에서 호출, 내부 예외를 BaseException으로 재throw → 결재 처리도 롤백 | 결재 모듈과 한 트랜잭션 | 유지 | CprtRceptServiceImpl.java:L219-223 |
| 알림 | TrsmUtil.start()가 트랜잭션 안에서 실행 → 롤백돼도 발송 | updateStage, sanctnAfterCall | AFTER_COMMIT 이벤트 | CprtRceptServiceImpl.java:L145-147, L209-215 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 접수 ID (RCEPT_ID) | selectKey `'RGI_'\|\|MAX+1` | TB_CPRT_RCEPT | 시퀀스 등 동시성 보장, 'RGI_n' 형식 유지 (CprtRceptMapper.xml:L161-163) |
| 접수번호 (RCEPT_NO) | 결재 완료 시 `'이행'+YYYYMM+'-'+3자리 월별 MAX+1` | TB_CPRT_RCEPT | 월별 채번 테이블 + 락 또는 시퀀스, 형식 유지 (L252-254) |
| 이행항목 순번 (ITEM_SN) | 화면 배열 인덱스+1 (빈 값은 건너뛰어 번호 공백 발생) | TB_CPRT_RCEPT_ITEM | 유지 여부 결정 — 보고·결과 항목이 ITEM_SN으로 조인하므로 접수 수정 시 번호가 바뀌면 하위 데이터 불일치 (CprtRceptServiceImpl.java:L83-92) |
| 결재 ID (SANCTN_ID) | sanctnIdGnrService | TB_COCM_IDGEN (SI_) | 결재 모듈 결정 |
| 첨부 묶음 ID (UNITY_ID) | fileService | 공통 | 공통 파일 모듈 결정 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cprt/rcept/*")` + `@SessionAttributes(types=CprtRceptVO.class)` (CprtRceptController.java:L28-29). 뷰 `tilessub/cprt/rcept/CprtRcept{List|View|Regist}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cprt/rcept/list.do | GET/POST | String(뷰) | CprtRceptList | CPW_020201 진입, 메인 할일(IncToDoList.jsp:L161), Regist 목록 버튼(L191) | GET /api/cprt/receipts?page&size&srch* | 변경 | GenericController.java:L143-164 |
| 상속 search | /cprt/rcept/search.do | GET/POST | String(뷰) | 동일 | CprtRceptList.jsp:L46, CprtRceptView.jsp:L124 | 동일 | 변경 | 동일 |
| 상속 view (addViewReference 오버라이드) | /cprt/rcept/view.do | GET/POST | String(뷰) | CprtRceptView (cprtRceptVO, ilist, dlist, docList) | CprtRceptList.jsp:L124, 저장 후 redirect, 결재함 연결(CNNC_RSC_ID CPW_020201_03) | GET /api/cprt/receipts/{rceptId} (항목·부서·관련문서 포함) | 변경 | CprtRceptController.java:L72-80 |
| 상속 regist | /cprt/rcept/regist.do | GET/POST | String(뷰) | CprtRceptRegist (빈 VO) | CprtRceptList.jsp:L56, CprtRceptView.jsp:L125 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-236 |
| 상속 modify | /cprt/rcept/modify.do | GET/POST | String(뷰) | CprtRceptRegist (view + addViewReference) | CprtRceptView.jsp:L127 | GET /api/cprt/receipts/{id} 재사용 | 제거 | GenericController.java:L246-261 |
| 상속 insert (서비스 오버라이드) | /cprt/rcept/insert.do | POST (multipart) | ModelAndView(Redirect) | redirect view.do + Flash | CprtRceptRegist.jsp:L328 (registFlag=insert) | POST /api/cprt/receipts (임시저장 / 결재상신 구분, 결재선 포함) | 변경 | CprtRceptServiceImpl.java:L40-56 |
| 상속 update (서비스 오버라이드) | /cprt/rcept/update.do | POST (multipart) | ModelAndView(Redirect) | redirect view.do | CprtRceptRegist.jsp:L328 (registFlag=update) | PUT /api/cprt/receipts/{id} | 변경 | CprtRceptServiceImpl.java:L58-66 |
| 상속 delete (서비스 오버라이드) | /cprt/rcept/delete.do | POST | ModelAndView(Redirect) | redirect list.do | CprtRceptRegist.jsp:L194, CprtRceptView.jsp:L128 | DELETE /api/cprt/receipts/{id} (작성·회수·반려 상태만) | 변경 | CprtRceptServiceImpl.java:L68-72 |
| **오버라이드** exceldown | /cprt/rcept/exceldown.do | POST | void(엑셀) | 17열 | CprtRceptList.jsp:L57 | GET /api/cprt/receipts/excel | 변경 | CprtRceptController.java:L82-114 |
| **추가** updateStage | /cprt/rcept/updateStage.do | POST(ajax) | ModelAndView(jsonView) | resultCd/message | **CPW_020202**(CprtReportMngView.jsp:L247), **CPW_020203**(CprtResultMngView.jsp:L292) | PATCH /api/cprt/receipts/{rceptId}/stage {stageCdId} — 또는 업무 동작별 API: POST /api/cprt/plan-reviews/{id}/complete, POST /api/cprt/result-reviews/{id}/complete | 변경 | CprtRceptController.java:L42-63 |

- 화면 include: `/sanctn/incSanctnLine.do`(Regist L20), `/sanctn/incSanctn.do`(View L7), `/file/fileUpload.do`(Regist L182), `/file/fileList.do`(View L115), `/goPagination.do`(List L110).

**(B) 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cprt/rcept/ajaxRceptStatsList.do (추가) | 올해 요청유형별 통계 | TB_COSY_RSC 등록(CPW_020201_10, SECU_AT=N)되어 있으나 JSP·JS 호출처 없음 (확인 필요: 다른 저장소의 대시보드) | 사용처 확인 후 제거 또는 통계 API |
| /cprt/rcept/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | **SQL `updateSttus` 존재 → 결재 없이 접수 상태를 임의 값으로 변경 가능, COM_021_005를 보내면 접수번호까지 채번. URL 미등록** | 제거, 즉시 차단 권장 |
| /cprt/rcept/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON CRUD | 오버라이드된 서비스가 실행됨 → 등록된 insert/update/delete.do와 같은 효과를 **미등록 URL**로 수행 | 제거 |
| /cprt/rcept/listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do, ajaxView.do | 조회 | 동작함 | 제거 |
| /cprt/rcept/save.do, ajaxSave.do, ajaxDuplChk.do | | SQL 없음 → 실패 | 제거 |
| /cprt/rcept/exceldownJxls.do, exceldownJsp.do | | 템플릿·JSP 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cprt/rcept/{동작}.do | /api/cprt/receipts |
| 요청 | multipart form + 배열(itemCnArr, deptIdArr, deptBgndeArr, docIdArr) + 결재 hidden 파라미터 | JSON DTO(items[], depts[], docIds[], sanctnLine) + 파일은 선업로드 ID |
| 응답 | Tiles / Redirect + Flash / jsonView | 공통 응답 |
| 단계 변경 | 범용 updateStage(stageCdId 자유값) | 업무 동작 API로 분리하고 서버에서 전이 규칙 검증 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 확인, 메뉴ID, SysLog | *.do | Security + 감사 로그 | CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 모든 필드 바인딩 (sttusCdId, stageCdId, sanctnId, rceptNo, suserId, sdeptId 등) | 이 Controller | 요청 DTO에서 서버 관리 필드 제외 | CprtRceptController.java:L116-121 |
| @SessionAttributes | Session | CprtRceptVO 세션 보관 | 이 Controller | 제거 | CprtRceptController.java:L29 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Generic 저장·삭제 | 예외 메시지 Flash 후 view/list redirect | 공통 오류 응답 |
| updateStage | try/catch → jsonView 실패 메시지 | 업무 예외(409 등) |
| sanctnAfterCall | BaseException 재throw → 결재 처리 롤백 | 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | /file/fileUpload.do import + insert/update 시 fileService.comFile "S" (fileVriablNm 리플렉션) | 공통 파일 설정 (확인 필요) | 공통 업로드 API (CprtRceptRegist.jsp:L182-184, GenericServiceImpl.java:L111-112) |
| 첨부 삭제 | **delete 시 호출 안 됨** (super.delete(Object)) | - | 접수 삭제 시 파일 처리 정책 명시 (CprtRceptServiceImpl.java:L71) |
| 엑셀 | ExcelUtil.excelDownload, 17열(rceptNo…sttusCdNm), service.list 전체 | 행 제한 없음 | SXSSF 스트리밍 (CprtRceptController.java:L82-114) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 상태 | @SessionAttributes 제거 |
| 결재선 | incSanctnLine.do(서버 렌더 include) → 결재선 조회·지정 API + 컴포넌트 |
| CSRF·CORS | 공통 결정 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | CPW_020201_01~11 (list, search, view, regist, modify, insert, update, delete, updateStage, ajaxRceptStatsList(SECU_AT=N), exceldown). 권한 ROLE_ADMIN/ROLE_MANAGE/ROLE_CNFIT | 메뉴별 권한 매핑 이관 | INSERT_CPSOL_MENU.sql:L950-960, L3134-3145 |
| **메뉴-자원 매핑 불일치** | updateStage.do는 CPW_020202에만 매핑, CPW_020203(결과완료에서 호출)에는 없음. 현재는 세 역할이 모든 CPW 메뉴를 가져 문제 없지만, 메뉴별로 권한을 나누면 결과관리 화면의 "결과완료"가 403 | updateStage를 동작별 API로 나눠 각 메뉴 권한에 매핑 | INSERT_CPSOL_MENU.sql:L2347, L2351-2356 |
| **미등록 상속 URL** | updateSttus/ajaxUpdateSttus/ajaxInsert/ajaxUpdate/ajaxDelete.do가 TB_COSY_RSC에 없음 → URL 권한 검사 없이 상태 강제 변경·CRUD 가능 (확인 필요: egov-security 미매칭 URL 정책) | 상속 URL 제거 | context-security.xml:L106-134 |
| 서버 관리 필드 바인딩 | update SQL이 STTUS_CD_ID, STAGE_CD_ID, SANCTN_ID를 요청 값으로 덮어씀 + DISALLOWED_FIELDS 빈 배열 → 수정 요청으로 이행단계·상태 조작 가능 (comSanctn 차단은 기존 결재가 진행·완료일 때만) | 상태·단계는 서버만 변경 | CprtRceptMapper.xml:L199-204, CprtRceptController.java:L116-121 |
| 세션 사용자 | RGS/UPD_USER_ID=#{suserId}, SRCH 조건 #{sdeptId} — 둘 다 요청 파라미터로 덮어쓸 수 있음. **CPS_020201 현업 사용자가 sdeptId를 바꾸면 다른 부서의 비공개 접수문서 조회 가능** (CprtRceptSrchController 경유, 공유 SQL) | 서버 주입 | CprtRceptMapper.xml:L62-67, L175, L204, CommonVO.java:L581-583, L613-615 |
| 상태 기반 제어 | 수정·삭제 버튼은 calBtn으로 숨김만, delete는 서버 검증 없음 | 서버 검증 | CprtRceptVO.java:L116-122 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 미등록 상속 URL로 결재 우회(updateSttus) 및 CRUD 권한 우회
- [ ] update 요청으로 STTUS/STAGE/SANCTN_ID 조작
- [ ] 완료된 접수문서 삭제 가능 (결재 상태 확인 우회) + 하위 보고 데이터 고아화
- [ ] sdeptId 조작으로 비공개 접수문서 열람 (CPS_020201 공유 SQL)
- [ ] updateStage 임의 단계 지정 (예: 계획 미완료 상태에서 CPW_007_003)
- [ ] XSS: HTMLTagFilter 치환 / React 이스케이프

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cprt/rcept 패키지에 @Scheduled·Quartz 없음 (검색 0건) | - | - | 보고기한(REPORT_TMLMT_DE) 경과 알림 등은 요건 확인 | |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn | 양방향 | Java 호출 / 리플렉션 콜백 | getSanctnId, comSanctn("S"), 결재 처리 시 sanctnAfterCall(EgovMap: sanctnId, sanctnDocNo, sanctnSttusCdId, sanctnOpnCn, rceptId, reportTyCdId) | 이벤트 | 결재 모듈 API + 콜백 인터페이스(타입 DTO) | 결재 연동 추적 표 |
| 메일·알림 | TrsmUtil → SMTP | 송신 | 스레드 | CPW_101(이행부서 지정·계획), CPW_102(이행부서 지정·결과), CPW_105(계획보고 승인→결과보고 요청) | 이벤트 | 알림 서비스 | INSERT_CPSOL_BASIS.sql:L152-153, L156 |
| 그룹웨어 문서 | TB_COCM_GWDOC | 조회 | DB 조인 | docList | - | 이관 | CprtRceptMapper.xml:L226 |
| 알림 대상 | TB_CPCA_TARGET_USER_MNG/USER | 조회 | CprtRceptDeptService.trsmTargetArr | | - | CprtRceptDept 문서 참조 | CprtRceptDeptMapper.xml:L57-79 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.getExceptionMsg (CprtRceptController.java:L55-58) | SLF4J |
| 접속 로그 | CustomInterceptor SysLog | 감사 로그 |
| 상태 이력 | 접수 상태·단계 변경 이력 테이블 없음 | 요건 확인 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 | 전용 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 동시 등록·동시 결재 완료 시 RCEPT_ID·RCEPT_NO 중복 없음 | 0건 | 동시성 테스트 |
| NF-002 | 성능 | 접수 목록 API | AS-IS 이하 | 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정·삭제, 결재 콜백(상태 매핑, 채번, 단계, 알림), updateStage 분기 | 분기 100% |
| SQL 결과 비교 | 15개 SQL | 일치 |
| 흐름 테스트 | 접수 → 결재 완료(보고유형 3종) → 계획관리 보고완료 → 결과관리 결과완료 | 통과 |
| 공유 회귀 | CprtRceptService.view/docList/list(SRCH) 변경 후 CPW_020202/020203/020205, CPS_020201/020202/020203 상세 화면 확인 | 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면에서 쓰는 기능(목록·상세·등록·수정·삭제·엑셀·단계변경)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 파일·결재 서비스를 조합으로 호출한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | 결재 콜백 sanctnAfterCall(EgovMap) 리플렉션 호출을 결재 모듈과 합의한 콜백 인터페이스(타입 DTO)로 바꾸고, 프록시 방식 변경 후에도 호출되는지 검증한다 | 5.1, 5.3, 결재 연동 | TC-EGV-003 | |
| REQ-EGV-004 | 이행항목 Mapper의 EgovMap 타입(GenericMapper<EgovMap>)을 DTO로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | CprtRceptMapper.xml(11개)·CprtRceptItemMapper.xml(4개) SQL을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | delete의 PL/SQL 익명 블록을 문 단위로 분리한다 | 6.2 delete | TC-DAT-002 | |
| REQ-DAT-003 | RCEPT_ID('RGI_n')와 RCEPT_NO('이행YYYYMM-NNN') 채번을 동시성이 보장되는 방식으로 바꾸고 형식을 유지한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 접수 수정은 결재 상태 확인을 먼저 하고, 이행항목·이행부서·관련문서 재입력과 본문 수정을 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-004 | |
| REQ-DAT-005 | 접수 삭제는 작성·회수·반려 상태에서만 허용하고 첨부파일·결재 데이터를 함께 정리한다. 하위 보고·결과 데이터가 있으면 삭제를 막는다 | 6.3 delete, 8.2 | TC-DAT-005 | |
| REQ-DAT-006 | 이행항목 순번(ITEM_SN) 재부여 규칙을 정하고, 보고·결과 항목(TB_CPRT_REPORT_ITEM, TB_CPRT_RESULT_ITEM)과의 정합성을 보장한다 | 6.4 | TC-DAT-006 | |
| REQ-WEB-001 | 접수 목록 API는 문서구분·발송기관·요청유형·보고유형·상태·접수일 기간·제목/내용/발송부서/발송문서번호 검색과 페이징을 제공한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 접수 상세 API는 접수 정보·이행요청사항·이행부서·관련문서를 반환하며, cprt 업무 6개 화면이 쓰는 공통 접수 요약 DTO로 설계한다 | 7.1 view, 공유 현황 | TC-WEB-002 | |
| REQ-WEB-003 | 접수 등록·수정 API는 임시저장(COM_021_001)과 결재상신(COM_021_003)을 구분하고, 상신 시 이행요청사항·이행부서(보고유형이 안내가 아니면)·결재선 필수를 서버에서 검증한다 | 7.1 insert/update, CprtRceptRegist.jsp:L259-327 | TC-WEB-003 | |
| REQ-WEB-004 | 이행단계 변경은 메뉴 공통 범용 API 대신 "계획보고 완료"(CPW_020202)와 "결과보고 완료"(CPW_020203) 동작으로 나누고, 전 부서 완료 여부와 현재 단계를 서버에서 검증한다 | 공유 현황 분기, 7.1 updateStage | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 다운로드(17열)를 제공한다 | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | 미사용 상속 URL(updateSttus, ajax CRUD, save, listAll 등)과 호출처 없는 ajaxRceptStatsList는 사용처 확인 후 만들지 않는다 | 7.1(B) | TC-WEB-006 | |
| REQ-WEB-007 | commons-validator 규칙(CprtRcept.xml 15개 필드)을 Bean Validation으로 옮긴다 | 4.2 | TC-WEB-007 | |
| REQ-SEC-001 | STTUS_CD_ID·STAGE_CD_ID·SANCTN_ID·RCEPT_NO·suserId·sdeptId는 요청에서 받지 않고 서버에서만 설정한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 계획보고 완료는 CPW_020202 권한, 결과보고 완료는 CPW_020203 권한으로 각각 매핑한다 (AS-IS 메뉴-자원 매핑 불일치 해소) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 접수 조회 SQL의 SRCH(현업) 분기는 로그인 사용자 부서로만 필터한다 | 8.1 | TC-SEC-003 | |
| REQ-INT-001 | 접수 결재 완료 시 상태 COM_021_005, 접수번호 채번, 보고유형별 이행단계(CPW_007_001/002/003) 설정, 계획·즉시 보고면 이행부서 알림(CPW_101/102)을 수행한다 | 10, 결재 연동 | TC-INT-001 | |
| REQ-INT-002 | 결과보고 단계 전환 시 이행부서 알림(CPW_105)을 커밋 후 발송한다 (완료 전환은 알림 없음) | 6.3, 10 | TC-INT-002 | |
| REQ-LOG-001 | 접수 등록·수정·삭제·단계 변경을 감사 로그로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — updateStage**: 하나의 URL을 CPW_020202(→002, 알림 발송)와 CPW_020203(→003, 알림 없음)이 stageCdId 값으로 나눠 씀. 한쪽을 위해 알림 조건(`!CPW_007_003`)이나 검증을 바꾸면 다른 메뉴 동작이 바뀜 | 상 | 중 | 동작별 API 분리 (REQ-WEB-004) | |
| RSK-002 | **공유로 인한 변경 영향 — CprtRceptService.view/docList**: 6개 Controller(CPW_020202/020203/020205, CPS_020201/020202/020203)의 상세 화면이 rvo·docList로 사용. CPW_020201 상세 요구로 SQL 컬럼·형식(날짜 'YYYY-MM-DD')을 바꾸면 모두 영향 | 상 | 중 | 공통 접수 요약 DTO 계약 고정, 공유 회귀 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — list SQL의 SRCH 분기**: CPW_020201과 CPS_020201(CprtRceptSrchController)이 같은 SQL을 씀. 관리부서 검색조건 추가 시 현업 공개범위 조건이 깨질 수 있음 | 중 | 중 | 관리부서/현업 조회 SQL 분리 | |
| RSK-004 | **공유로 인한 변경 영향 — 이행부서 저장**: CprtRcept 수정이 TB_CPRT_RCEPT_DEPT를 deleteAll 후 재입력 → CprtRceptDept(계획·결과 단계 추가 부서 CPW_008_002/003)와 같은 테이블을 씀. 결재 전이라 현재는 충돌이 없지만, 수정 가능 상태를 넓히면 추가 부서가 지워짐 | 중 | 하 | 수정 가능 상태 고정, 부서 저장 로직 단일화 | |
| RSK-005 | **공유로 인한 변경 영향 — 상태 코드**: COM_021_005(완료)·CPW_007_*를 CprtReportMng·CprtResultMng 목록 SQL이 고정 조건으로 사용 (CprtReportMngMapper.xml:L40-41, CprtResultMngMapper.xml:L53-55) | 상 | 하 | 코드 enum 공통화 | |
| RSK-006 | 미등록 상속 URL로 결재 우회·CRUD 권한 우회 | 상 | 중 | 상속 제거, AS-IS 즉시 차단 검토 | |
| RSK-007 | 결재 콜백 리플렉션이 TO-BE 프록시(CGLIB) 구조에서 실패 | 상 | 중 | 콜백 인터페이스 (REQ-EGV-003) | |
| RSK-008 | MAX+1 채번 중복 | 중 | 하 | REQ-DAT-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | egov-security의 TB_COSY_RSC 미등록 URL 접근 정책 | 8.1 | 개발팀 | | 미결 | |
| 2 | ajaxRceptStatsList.do 사용처 (메인 대시보드 등 다른 저장소) | 7.1(B) | 개발팀 | | 미결 | |
| 3 | 접수 삭제 시 하위 보고·결과 데이터 처리 정책 | 6.3 | 업무 담당 | | 미결 | |
| 4 | 결재 콜백 방식(리플렉션 유지/인터페이스) | 5.3 | 아키텍트·결재 모듈 담당 | | 미결 | |
| 5 | 결재 승인반려(COM_011_006)가 접수문서에도 발생할 수 있는지 (콜백 매핑 없음) (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조) | 결재 연동 | 업무 담당 | | 미결 | |
| 6 | sanctnLogicAt 운영값 | 4.3 | 운영팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CprtRceptController extends GenericController (@SessionAttributes) | ReceiptController (@RestController, /api/cprt/receipts) |
| updateStage(stageCdId) | completePlanStage / completeResultStage (동작별) |
| CprtRceptServiceImpl extends GenericServiceImpl | ReceiptService (@Service, @Transactional) + ReceiptQueryService(공통 접수 요약) |
| sanctnAfterCall(EgovMap) 리플렉션 | SanctnCallback 구현체 (결재 종류 CPW_00101) |
| selectKey MAX+1 / RCEPT_NO MAX+1 | 시퀀스·채번 서비스 |
| PL/SQL 블록 delete | 문 단위 delete |
| itemCnArr/deptIdArr/docIdArr 배열 파라미터 | JSON 하위 리스트 |
| TrsmUtil.start() | AFTER_COMMIT 알림 이벤트 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, EgovMessageSource, BaseException/EgovBizException, @SessionAttributes
- [x] javax.servlet import
- [x] `${` 0건
- [x] Oracle 문법: NVL, SUBSTR, TO_NUMBER, LPAD, TO_CHAR, TO_DATE, SYSDATE, `||`, PL/SQL 블록
- [x] 결재 연동: getSanctnId, comSanctn, sanctnAfterCall, 결재 종류 CPW_00101
- [x] 알림: CPW_101, CPW_102, CPW_105
- [x] 배치 키워드 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. cprt 공통: 상태 코드 enum, 접수 요약 DTO(ReceiptSummary) 정의 — 6개 화면 공유
2. Mapper 이관(채번 변경, PL/SQL 블록 분리, SRCH 분기 분리)
3. ReceiptService(등록·수정·삭제 + 결재·파일 조합), 결재 콜백 구현
4. 단계 전환 API 분리(계획 완료, 결과 완료) — CprtReportMng·CprtResultMng 문서와 함께
5. 공유 회귀 테스트(6개 화면), AS-IS 비교
