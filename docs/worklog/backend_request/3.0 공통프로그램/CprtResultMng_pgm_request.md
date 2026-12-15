# CprtResultMng 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.56. `CprtResultMngController`(`/cprt/resultmng/*`)는 메뉴 2개에서 사용됩니다. CPW_020203(이행조치 결과관리)이 진입 메뉴이고, CPW_020205(이행조치 현황)는 결과보고 상세 팝업(`popupView.do`)을 **승인 모드(srchPage=M)로** 엽니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_020203 | 내부통제 관리 > 이행과제관리 > 이행조치 결과관리 | 관리부서 CPW | 진입 | list.do(주 자원), search.do, view.do, exceldown.do(excelTypCd 1·2), ajaxTrsmSend.do, ajaxUpdateSttus.do, popupView.do(srchPage=M) | CprtResultMngList.jsp:L56, L65, L134 / CprtResultMngView.jsp:L122, L164, L266, L303, L333, L363 / CprtResultPopupView.jsp:L121 |
| CPW_020205 | 내부통제 관리 > 이행과제관리 > 이행조치 현황 | 관리부서 CPW | 팝업 | popupView.do (srchPage=M → 승인요청 건이면 [반려]/[승인] 노출 → ajaxUpdateSttus.do) | CprtStatsView.jsp:L237-247 (fn_resultView, L239 srchPage M), 팝업 저장 후 opener.fn_setResultSearch(CprtStatsView.jsp:L220) |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L60, L63, L65
- URL 권한 등록: CPW_020203_01~06 (list, search, view, ajaxUpdateSttus, ajaxTrsmSend, exceldown) → CPW_020203 메뉴 매핑 (L972-977, L2351-2356). **popupView.do 미등록**. CPW_020205 메뉴에는 resultmng 자원 매핑 없음 (L2367-2370)

### 메뉴별 동작 분기

| URL | 분기 조건 | CPW_020203 | CPW_020205 | 서버 검증 | 출처 |
|---|---|---|---|---|---|
| popupView.do | `srchPage=M` + 결과 상태 | 승인요청(COM_023_005)이면 결과조치평가 라디오·승인의견·[반려]/[승인] 노출, 완료(007)면 평가 표시 | **같은 동작 (현황 메뉴에서도 승인·반려 가능)** | 없음 (srchPage는 클라이언트 값, popupView.do 미등록) | CprtResultPopupView.jsp:L56-81, L85-88 |
| ajaxUpdateSttus.do | 호출 출처 | 목록 일괄승인: sttusCdId=007, resultManagtEvlCdId=**CPW_122_001(양호) 고정**, confmOpn "" / 팝업: 선택한 평가·의견 | 팝업만 (승인 시 CPW_020203 자원 권한 필요) | 상태 전이·평가값 검증 없음 | CprtResultMngView.jsp:L339-365, CprtResultPopupView.jsp:L94-121 |
| view.do | 이행단계 `rvo.stageCdId == CPW_007_002`(결과보고) | 알림·일괄승인·결과완료 버튼, 체크박스 활성. **부서추가 버튼은 보고유형 CPW_005_002(즉시보고)일 때만** | (진입 안 함) | 없음 | CprtResultMngView.jsp:L6-7, L165-172, L217, L230 |
| ajaxTrsmSend.do | `srchPage=TS` | 선택 부서 담당자에게 CPW_109 (itemSnArr는 전송되지만 서버에서 사용 안 함) | - | 없음 | CprtResultMngView.jsp:L312-334, CprtResultMngServiceImpl.java:L75-92 |
| exceldown.do | `excelTypCd` 1 / 2 | List=1, View=2 | - | 그 외 값 무응답 | CprtResultMngController.java:L86-139 |

### 이행과제관리(cprt) 4개 공유 프로그램의 메뉴별 조합

각 프로그램 문서: [CprtReportMng_pgm_request.md](CprtReportMng_pgm_request.md), [CprtRcept_pgm_request.md](CprtRcept_pgm_request.md), [CprtRceptDept_pgm_request.md](CprtRceptDept_pgm_request.md)

| 메뉴ID | 메뉴명 | 진입 프로그램 | CprtRcept (/cprt/rcept) | CprtRceptDept (/cprt/rceptdept) | CprtReportMng (/cprt/reportmng) | CprtResultMng (/cprt/resultmng) |
|---|---|---|---|---|---|---|
| CPW_020201 | 접수문서관리 | CprtRcept | **진입** | - | - | - |
| CPW_020202 | 이행조치 계획관리 | CprtReportMng | 호출 updateStage.do (→ CPW_007_002) | 호출 ajaxSave(CPW_008_002), ajaxDelete | **진입** + popupView(srchPage=M) | - |
| CPW_020203 | 이행조치 결과관리 | CprtResultMng | 호출 updateStage.do (→ CPW_007_003, CprtResultMngView.jsp:L292) | 호출 ajaxSave(CPW_008_003, 즉시보고만, L398), ajaxDelete(L375) | 팝업 popupView 읽기 (계획보고 조회, L273) | **진입** + popupView(srchPage=M) |
| CPW_020205 | 이행조치 현황 | CprtStats(/cprt/resultstats, 별개) | - | - | 팝업 popupView (읽기, CprtStatsView.jsp:L228) | **팝업 popupView(srchPage=M) → ajaxUpdateSttus** |
| CPS_020203 | (현업) 이행조치 결과보고 | CprtResult(/cprt/result, 별개) | - | - | 팝업 popupView (읽기) | - (결과보고 작성 데이터를 이 프로그램이 승인) |

서비스 계층 간접 공유: CprtResultMngController는 CprtRceptService(view, docList), CprtRceptDeptService(list), CprtRceptItemService(list), **CprtResultController(view)**를 직접 주입해서 씁니다 (CprtResultMngController.java:L38-48, L56-63, L145). CprtResultMngServiceImpl은 CprtResultMapper(view), CprtRceptDeptService(trsmTargetArr), SanctnUserService, SanctnService(부모)를 씁니다 (CprtResultMngServiceImpl.java:L24-31, L57-61, L83).

### 데이터 흐름 (공유 테이블)

| 단계 | 메뉴 / 프로그램 | 주요 처리 | 쓰는 테이블 | 상태 코드 변화 | 출처 |
|---|---|---|---|---|---|
| 1 접수·결재 완료 | CPW_020201 / CprtRcept | 접수·이행항목·이행부서, 결재 완료 시 단계 설정 (즉시보고요청이면 바로 CPW_007_002) | TB_CPRT_RCEPT, _ITEM, _DEPT | COM_021_005, STAGE | CprtRceptServiceImpl.java:L183-194 |
| 2~3 계획보고·승인 | CPS_020202 CprtReport / CPW_020202 CprtReportMng | 계획보고(적용 여부 APPLC_CD_ID 포함) 승인, 보고완료 시 CPW_007_002 | TB_CPRT_REPORT, TB_CPRT_REPORT_ITEM | COM_023_007, STAGE 001→002 | CprtReportMngServiceImpl.java:L42-70 |
| 4 결과보고 작성·결재 | CPS_020203 / CprtResult(별개) | 항목별 결과보고 (계획보고 유형이면 적용 항목만), 결재(CPW_00103) 완료 시 승인요청 + 이행조치검토담당자 알림 CPW_107 | TB_CPRT_RESULT_ITEM (MERGE), TB_CPRT_RESULT_ITEM_DOC | COM_023_005 | blueit/cpms/src/main/java/com/tyli/cpms/cprt/result/CprtResultServiceImpl.java:L62-100 |
| 5 결과 승인 | CPW_020203 또는 CPW_020205 팝업 / **CprtResultMng** | 부서×항목 승인·반려, 결과조치평가(CPW_122), 독촉 CPW_109, 결과 단계 부서 추가(즉시보고) | TB_CPRT_RESULT_ITEM (STTUS, RESULT_MANAGT_EVL_CD_ID, CONFM_*), TB_CPRT_RCEPT_DEPT | COM_023_007 / 006 | CprtResultMngServiceImpl.java:L41-92 |
| 5-1 결과보고 완료 | CPW_020203 → CprtRcept.updateStage | 이행 완료 (알림 없음) | TB_CPRT_RCEPT.STAGE_CD_ID | CPW_007_002 → 003 | CprtResultMngView.jsp:L282-296 |

공유 테이블 읽기/쓰기 매트릭스:

| 테이블 | CprtRcept | CprtRceptDept | CprtReportMng | CprtResultMng | 별개 프로그램 |
|---|---|---|---|---|---|
| TB_CPRT_RCEPT | C R U D | - | R | **R** (list: 결재완료·계획/즉시·단계 002/003) | CprtResult/Stats R |
| TB_CPRT_RCEPT_DEPT | C D | C R D | R | **R** (INNER JOIN 기준) | |
| TB_CPRT_RCEPT_ITEM | C D | - | R | **R** (INNER JOIN 기준, ilist) | |
| TB_CPRT_REPORT | - | - | U R | **R** (계획 완료 여부 스칼라 서브쿼리, RE_STTUS_CD_ID) | CprtReport C U D |
| TB_CPRT_REPORT_ITEM | - | - | R | **R** (APPLC_CD_ID='CPW_009_001' 적용 항목 필터) | CprtReport C D |
| TB_CPRT_RESULT_ITEM | - | - | - | **U R** | CprtResult C(MERGE) U D, CprtStats R |
| TB_COSY_SANCTN 계열 | 결재 생성·콜백 | - | sanctnReturn | **sanctnReturn** | SanctnService |

### 결재 연동 추적 (이 프로그램 관점)

| 구분 | 내용 | 출처 |
|---|---|---|
| 결재 문서 종류 | CPW_00103 "문서이행실태 결과보고", SANCTN_TY COM_005_003(현업), 콜백 CprtResultServiceImpl.sanctnAfterCall (CNNC_RSC_ID CPS_020203_03) | INSERT_CPSOL_BASIS.sql:L15-16 |
| 결재 단위 | 부서×이행항목 1건당 결재 1건. 연결 매개변수 `rceptId=..&deptId=..&itemSn=..` | CprtResultVO.java:L77-83 |
| 결재 완료 → 승인 대상 | sanctnAfterCall이 TB_CPRT_RESULT_ITEM.STTUS_CD_ID를 결재 상태에 맞춰(COM_011_00n → COM_023_00n) 갱신, 005면 이행조치검토담당자(JobChrgUser CGI_003)에게 CPW_107 → 이 프로그램 현황에서 승인 체크박스 활성 | CprtResultServiceImpl.java:L62-100, CprtResultMngView.jsp:L217 |
| 승인 | ajaxUpdateSttus(007) → TB_CPRT_RESULT_ITEM 상태·평가·승인자 갱신. 결재 모듈 변경 없음 | CprtResultMngMapper.xml:L211-223 |
| 승인반려 | ajaxUpdateSttus(006) → 갱신 후 CprtResultMapper.view(RCEPT_ID, DEPT_ID, ITEM_SN)로 SANCTN_ID 조회 → `sanctnService.sanctnReturn(request, sanctnId, "", false)` (처리코드 COM_010_005 → 결재 상태 COM_011_006, 콜백 미호출) → SanctnUserService.trsmSanctnUserArr로 기안자·결재자 → CPW_108 알림 | CprtResultMngServiceImpl.java:L55-67, SanctnServiceImpl.java:L545-557, L447-483 |
| 반려 의견 | confmOpn은 TB_CPRT_RESULT_ITEM.CONFM_OPN에만 저장, 결재 의견에는 빈 문자열 | CprtResultMngServiceImpl.java:L58 |
| 반려 후 재작성 | 결재 상태 COM_011_006은 comSanctn 저장 차단(003/005) 대상이 아님 → 현업이 같은 SANCTN_ID로 재상신 가능 | SanctnServiceImpl.java:L113-121 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] |
| 출처 | `blueit/cpms/...:L라인`, 반복 인용은 파일명만 |
| 전환 방식 / 우선순위 / 난이도 | 템플릿 기준 |
| 추측 표기 | "확인 필요" |

| 파일명 | 전체 경로 |
|---|---|
| CprtResultMng*.java, CprtResultVO.java, CprtResultController.java, CprtResultServiceImpl.java, CprtStatsController.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/result/ |
| CprtRcept*.java / CprtReport*.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/rcept/, .../cprt/report/ |
| CprtResultMngMapper.xml, CprtResultMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/result/ |
| CprtRceptDeptMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/rcept/ |
| Cprt*.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cprt/{result,report}/ |
| GenericController.java, GenericServiceImpl.java, GenericMapper.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| SanctnServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/ |
| INSERT_CPSOL_MENU.sql, INSERT_CPSOL_BASIS.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CprtResultMngController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (작성 시점 확인 필요) |
| 프론트엔드 연계 | CprtResultMngList/View, CprtResultPopupView JSP와 CprtStatsView의 팝업 호출을 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CprtResultMngController(185줄), CprtResultMngService(19줄), CprtResultMngServiceImpl(95줄), CprtResultMngMapper(17줄), CprtResultMngMapper.xml(224줄, SQL 4개). VO는 CprtResultVO(244줄) 공유 |
| 제외 범위 | CprtResultController/ServiceImpl/Mapper(현업 결과보고 — popupView·반려에서 의존), CprtStats(CPW_020205 진입 프로그램), CprtRcept·CprtRceptDept·CprtReportMng(각 문서), 결재 모듈 |
| 전환 원칙 | 결과보고 승인·반려·평가·독촉·현황 로직 유지. 결과보고 상세 API는 CPW_020203·CPW_020205 공통으로 설계하고 승인 권한은 서버에서 판단 |
| 전제 조건 | DB 스키마 변경 없음 |
| 제약 사항 | 계획보고 승인 결과(TB_CPRT_REPORT, TB_CPRT_REPORT_ITEM.APPLC_CD_ID)에 따라 결과 대상 항목이 정해지므로 CprtReportMng·CprtReport와 같이 전환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 결과보고 항목 | TB_CPRT_RESULT_ITEM (RCEPT_ID, DEPT_ID, ITEM_SN) — 부서×이행항목 단위 |
| 결과 대상 항목 | 보고유형이 계획보고요청(CPW_005_001)이면 계획보고가 완료(COM_023_007)되고 APPLC_CD_ID='CPW_009_001'(적용)인 항목만, 즉시보고요청(CPW_005_002)이면 모든 항목 (CprtResultMngMapper.xml:L43-57) |
| 결과조치평가 CPW_122 | 001 양호, 002 개선필요, 003 진행중, 004 예정 |
| 보고 상태 COM_023 / 제출 상태 COM_012 | CprtReportMng 문서 1.4와 동일 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK / 프레임워크 | Java 1.8 / eGovFrame·Spring 3.2 | Java 21 / Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | CprtResultMngController.java:L6-8, CprtResultMngServiceImpl.java:L5-6 |
| 퍼시스턴스 | MyBatis + paginator | MyBatis 3.5+ | 변경 | |
| 알림 | TrsmUtil(Thread) | 커밋 후 비동기 이벤트 | 변경 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 이 프로그램의 세션 사용 | @SessionAttributes 없음. CommonVO 세션 사용자 기본값 사용 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cprt.result (Mng 계열) | 관리부서 결과보고 승인 | 4 + VO 공유 | CprtResultVO → CprtReportVO → CprtRceptVO → CprtRceptDeptVO → CommonVO |
| com.tyli.cpms.cprt.result (Result/Stats 계열) | 현업 결과보고, 이행조치 현황 | 별개 프로그램 | popupView, 현황 팝업에서 연계 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 4개 / 316줄 (+VO 244줄 공유) | |
| Controller 수 / URL 수 | 1 / 추가 2(popupView, ajaxTrsmSend) + 오버라이드 2(view, exceldown) + 상속 24 | 화면 실사용 7개 |
| SQL Mapper XML / SQL 수 | 1 / 4 (select 3, update 1) | |
| JSP 수 | 3 (CprtResultMngList, CprtResultMngView, CprtResultPopupView) | 팝업 호출 CprtStatsView는 CprtStats 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | 예외, @Mapper, EgovMap | 업무 예외, MyBatis, DTO | Boot 관리 | 대체 | CprtResultMngController.java:L30-32, CprtResultMngMapper.java:L8-10 |
| 2 | mybatis-paginator | 미확인 | list.do 페이징 (GROUP BY 쿼리) | 대체 페이징 | 최신 | 대체 | GenericController.java:L775-828 |
| 3 | Apache POI (ExcelUtil) | 미확인 | exceldown | POI 최신 | 최신 | 변경 | CprtResultMngController.java:L111, L138 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단, GROUP BY 쿼리의 COUNT 래핑 동작 확인 필요 | PageHelper 등 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | | 승인의견 XSS 치환 | React 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | pointcut *Impl.* | updateSttus 루프 트랜잭션 | @Transactional | 변경 | context-transaction.xml:L26-39 |
| context-security.xml | sqlRolesAndUrl | /cprt/resultmng/* 권한 | AuthorizationManager | 변경 | context-security.xml:L101-134 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.rt.result.manage / cpw.rt.result.stats.info / cpw.rt.result.info | 이행조치 결과관리 / 결과현황 / 결과보고 | 엑셀·팝업 제목 | messages.properties | message-common.properties:L1392-1393, L1402 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CprtResultVO, CprtResultMngService> | 상속 | CprtResultMngController.java:L36, L51-53 | 상속 URL 24개, 뷰 tilessub/cprt/result//CprtResultMng{List,View} | 상속 제거 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CprtResultMngServiceImpl.java:L22 | sanctnService 주입, updateSttus 오버라이드 | 상속 제거 | 중 |
| GenericMapper + egov @Mapper | 상속 | CprtResultMngMapper.java:L12-13 | | MyBatis @Mapper | 하 |
| EgovMap | 반환·파라미터 | CprtResultMngService.java:L15, CprtResultMngController.java:L57 | listStats, 이행항목 조회 | DTO | 하 |
| EgovMessageSource / BaseException / EgovBizException | 주입·예외 | CprtResultMngController.java:L72-76, L168-172 | | MessageSource, 업무 예외 | 하 |
| EgovUserDetailsHelper (간접) | CommonVO 기본값 | CommonVO.java:L126, CommonUtil.java:L37-44 | 승인자, 반려 알림 발신자 | SecurityContext | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | SanctnService.sanctnReturn, SanctnUserService.trsmSanctnUserArr | Y | 결과 승인반려 | 결재 모듈 API | CprtResultMngServiceImpl.java:L58, L61 |
| 알림 | TrsmUtil CPW_108(반려), CPW_109(독촉) | Y | | 알림 이벤트 | CprtResultMngServiceImpl.java:L63-65, L85-87, INSERT_CPSOL_BASIS.sql:L159-160 |
| 공통코드 | ct:comm COM_012, CPW_008(param2=2), CPW_122(radio) | Y | 검색·평가 | 공통코드 API | CprtResultMngView.jsp:L129-133, CprtResultPopupView.jsp:L59 |
| 첨부파일 | /file/fileList.do (조회) | Y | 접수 첨부 | 공통 파일 API | CprtResultMngView.jsp:L110-113 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| 결과보고 상세 API 소유 | CprtResult(현업) 재사용 / CprtResultMng 별도 | 미결 | AS-IS popupView가 CprtResultController.view 직접 호출 (CprtResultMngController.java:L145) |
| 현황 메뉴(CPW_020205)의 승인 허용 | 허용 / 조회 전용 | 미결 | AS-IS는 허용 (CprtStatsView.jsp:L239) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cprt/result/CprtResultMngMapper.xml | MyBatis | CprtResultMngMapper | 4 | NVL, CASE, TO_CHAR/TO_DATE, SYSDATE, `\|\|`, **조인 조건 안의 스칼라 서브쿼리** | 서브쿼리를 조인으로 정리 검토, 결과 비교 필수 | 상 | CprtResultMngMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap, GROUP BY) | TB_CPRT_RCEPT, TB_COSY_CODE×5, TB_CPRT_RCEPT_DEPT(INNER), TB_CPRT_RCEPT_ITEM(INNER), TB_CPRT_REPORT_ITEM(LEFT, 조건에 TB_CPRT_REPORT 스칼라 서브쿼리), TB_CPRT_RESULT_ITEM(LEFT) | list/search.do(페이징), exceldown(1) | TO_CHAR(TO_DATE), NVL, CASE, `\|\|` LIKE | 없음 | 고정 조건: 접수 결재완료, 보고유형 001/002, 단계 002/003, 계획보고 유형은 적용 항목만. TOTAL_CNT=부서×항목 수, REQUEST_CNT=005 수, COMPT_CNT=007 수 | CprtResultMngMapper.xml:L5-90 |
| view | select (CprtResultVO) | 동일 조인 (RCEPT_ID 1건) | view.do (super.view) | NVL, CASE | 없음 | TOTAL_CNT, COMPT_CNT → "결과완료" 버튼 판단 | CprtResultMngMapper.xml:L93-116 |
| listStats | select (EgovMap) | TB_CPRT_RCEPT, _DEPT, TB_CPRT_REPORT(LEFT), TB_COSY_PSN_DEPT_HIST, TB_COSY_CODE×5, _ITEM, TB_CPRT_REPORT_ITEM, TB_CPRT_RESULT_ITEM, TB_COSY_PSN_USER_HIST, TB_COSY_PSN_USER | view.do(slist), exceldown(2) | TO_CHAR(TO_DATE), CASE 조인(제출상태 파생) | 없음 | 부서×항목 1행. 필터 submitSttusCdId/addTyCdId/itemSn/deptId. RE_STTUS_CD_ID(계획보고 상태)로 계획보고 조회 버튼 노출 | CprtResultMngMapper.xml:L119-209 |
| updateSttus | update | TB_CPRT_RESULT_ITEM | ajaxUpdateSttus.do, updateSttus.do (오버라이드 service, 항목마다 1회) | SYSDATE | 없음 | 006/007일 때 RESULT_MANAGT_EVL_CD_ID, CONFM_OPN/DT/USER_ID 갱신. **현재 상태 조건 없음** | CprtResultMngMapper.xml:L211-223 |

- 이 프로그램이 다른 Mapper를 직접 호출: CprtResultMapper.view (반려 시 SANCTN_ID, RCEPT_ID·DEPT_ID·ITEM_SN 조건 — CprtResultMapper.xml:L84-158), CprtRceptDeptMapper.trsmTargetList(서비스 경유), CprtRceptMapper.view/docList, CprtRceptDeptMapper.list, CprtRceptItemMapper.list, CprtResultController.view 경유 CprtResultMapper.view/docList.
- GenericMapper 선언 중 XML에 없는 id: `duplchk`, `save`, `insert`, `update`, `delete` → 해당 상속 URL 호출 시 실패.
- **SQL Injection 위험 (`${}`)**: 0건.
- 정합성 주의: list/view/listStats 모두 "계획 완료 여부"를 `(SELECT STTUS_CD_ID FROM TB_CPRT_REPORT WHERE …) = 'COM_023_007'`로 판단 → CprtReportMng의 승인 코드가 바뀌면 결과 대상 항목이 사라짐 (L48, L107, L171).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | `*` rollback-for=Exception | CprtResultMngServiceImpl 전체 | @Transactional | context-transaction.xml:L26-39 |
| updateSttus 루프 | deptIdArr[i]·itemSnArr[i] 쌍으로 항목별 UPDATE (+반려 시 결재 반려·알림) | 한 트랜잭션. **itemSnArr가 없거나 짧으면 NPE/IndexOutOfBounds → 전체 롤백, 이미 시작된 알림 스레드는 발송** | 항목 키 객체 리스트로 받기, 알림 커밋 후 | CprtResultMngServiceImpl.java:L45-68 |
| 알림 | TrsmUtil.start() 트랜잭션 내부 | CPW_108, CPW_109 | AFTER_COMMIT | CprtResultMngServiceImpl.java:L63-65, L85-87 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 상태 UPDATE만, 복합키(RCEPT_ID, DEPT_ID, ITEM_SN) | TB_CPRT_RESULT_ITEM | - |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cprt/resultmng/*")` (CprtResultMngController.java:L35), 생성자 filePath "/cprt/result/", fileSuffix "CprtResultMng" (L52).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cprt/resultmng/list.do | GET/POST | String(뷰) | CprtResultMngList | CPW_020203 진입 | GET /api/cprt/result-reviews?page&size&srch* | 변경 | GenericController.java:L143-172 |
| 상속 search | /cprt/resultmng/search.do | GET/POST | String(뷰) | 동일 | CprtResultMngList.jsp:L56, CprtResultMngView.jsp:L122 | 동일 | 변경 | 동일 |
| **오버라이드** view | /cprt/resultmng/view.do | GET/POST | String(뷰) | CprtResultMngView (slist, cprtResultVO 집계, ilist, dlist, rvo, docList) | CprtResultMngList.jsp:L134, CprtResultMngView.jsp:L266 | GET /api/cprt/result-reviews/{rceptId} + GET /api/cprt/result-reviews/{rceptId}/items?submitSttusCdId&addTyCdId&deptId&itemSn | 변경 | CprtResultMngController.java:L55-78 |
| **오버라이드** exceldown | /cprt/resultmng/exceldown.do | POST | void(엑셀) | 1: 목록 12열, 2: 부서×항목 현황 12열 | CprtResultMngList.jsp:L65, CprtResultMngView.jsp:L164 | GET /api/cprt/result-reviews/excel, /{rceptId}/items/excel | 변경 | CprtResultMngController.java:L80-140 |
| **추가** popupView | /cprt/resultmng/popupView.do | POST(goPopupPost) | String(뷰) | `tilespopup/cprt/result//CprtResultPopupView` — CprtResultController.view 결과 + POPUP_TITLE | CPW_020203(CprtResultMngView.jsp:L303), **CPW_020205(CprtStatsView.jsp:L240)** | GET /api/cprt/result-reports/{rceptId}/depts/{deptId}/items/{itemSn} (메뉴 공통, `approvable` 서버 계산) | 변경 | CprtResultMngController.java:L142-148 |
| **추가** ajaxTrsmSend | /cprt/resultmng/ajaxTrsmSend.do | POST | ModelAndView(jsonView) | resultCd/message | CprtResultMngView.jsp:L333 | POST /api/cprt/result-reviews/{rceptId}/reminders {deptIds} | 변경 | CprtResultMngController.java:L150-176 |
| 상속 ajaxUpdateSttus (서비스 오버라이드) | /cprt/resultmng/ajaxUpdateSttus.do | POST | ModelAndView(jsonView) | resultCd/message | CprtResultMngView.jsp:L363(일괄), CprtResultPopupView.jsp:L121(단건 — CPW_020203·CPW_020205) | POST /api/cprt/result-reviews/{rceptId}/decisions {items:[{deptId,itemSn}], decision, evalCdId, opinion} | 변경 | GenericController.java:L642-668, CprtResultMngServiceImpl.java:L41-71 |

- 함께 호출하는 다른 프로그램 URL: `/cprt/reportmng/popupView.do`(L273, 계획보고 조회), `/cprt/rcept/updateStage.do`(L292), `/cprt/rceptdept/ajaxDelete.do`(L375), `/cprt/rceptdept/ajaxSave.do`(L398), `/file/fileList.do`(L110), `/goPagination.do`(CprtResultMngList.jsp:L123).

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cprt/resultmng/updateSttus.do | 상태 변경 | **오버라이드 service.updateSttus 실행 → 결과 승인·반려가 미등록 URL로 가능 (URL 권한 우회, 확인 필요)** | 제거, 즉시 차단 권장 |
| /cprt/resultmng/listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do, ajaxView.do | 조회 | 동작함 | 제거 |
| /cprt/resultmng/regist.do, modify.do | | Regist JSP 없음 | 제거 |
| /cprt/resultmng/save.do, insert.do, update.do, delete.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do, ajaxDuplChk.do | CRUD | SQL 없음 → 실패 | 제거 |
| /cprt/resultmng/exceldownJxls.do, exceldownJsp.do | | 미구현 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cprt/resultmng/{동작}.do | /api/cprt/result-reviews (승인), /api/cprt/result-reports/... (상세, 메뉴 공통) |
| 요청 | 평행 배열 deptIdArr[] + itemSnArr[] (화면에서 "deptId:\|:itemSn" 문자열을 분해) | 항목 키 객체 리스트 |
| 화면 모드 | srchPage=M / TS | 폐지 (서버가 권한·상태로 판단, 독촉은 전용 API) |
| 응답 | jsonView | 공통 응답 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 모든 필드 바인딩 | 이 Controller | DTO 제한 | CprtResultMngController.java:L178-183 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 바인딩 | 전체 | JSON 리스트 | dispatcher-servlet.xml:L32 |
| CustomInterceptor | Interceptor | 로그인 확인·SysLog | *.do | Security + 감사 로그 | CustomInterceptor.java:L169-216 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view 오버라이드 예외 삼킴 | CprtResultMngController.java:L68-76 | 공통 오류 응답 |
| ajax 실패 메시지 | resultCd F | HTTP 상태 + ProblemDetail |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 1 (목록) | 12열: rceptNo, docSeCdNm, requestTyCdNm, sndngInsttCdNm, reportTyCdNm, rceptDe, reportTmlmtDe, docSj, totalCnt, requestCnt, comptCnt, stageCdNm | 행 제한 없음 | SXSSF (CprtResultMngController.java:L86-111) |
| 엑셀 2 (현황) | 12열: rceptNo, deptNm, itemSn, itemCn, applcCdNm, comptCdNm, comptDe, chrgUserNm, submitSttusCdNm, updUserNm, updDt, resultManagtEvlCdNm | - | 동일 (L113-138) |
| 첨부 | 조회만 | - | 공통 파일 API |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 팝업 | goPopupPost + opener.fn_setResultSearch() 콜백(CprtResultPopupView.jsp:L122-127) — 호출 화면 2곳(CprtResultMngView, CprtStatsView)이 같은 함수명을 가져야 동작 → React에서는 모달 닫힘 이벤트로 대체 |
| CSRF·CORS | 공통 결정 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | CPW_020203_01~06 → CPW_020203. 권한 ROLE_ADMIN/MANAGE/CNFIT | /api/cprt/result-reviews/** = CPW_020203 권한 | INSERT_CPSOL_MENU.sql:L972-977, L2351-2356, L3134-3145 |
| **현황 메뉴에서의 승인** | CPW_020205 팝업이 승인 모드로 열리고 ajaxUpdateSttus.do(CPW_020203 자원)를 호출 → CPW_020203 권한이 없는 CPW_020205 사용자는 버튼은 보이지만 저장 시 거부(현재는 세 역할이 모든 CPW 메뉴를 가져 문제 없음) | 메뉴 공통 상세 API에서 승인 가능 여부를 CPW_020203 권한으로 계산해 버튼 노출과 서버 검증을 일치 | CprtStatsView.jsp:L239, INSERT_CPSOL_MENU.sql:L2367-2370 |
| **popupView.do 미등록** | URL 권한 없음 → 로그인 사용자 누구나 rceptId·deptId·itemSn으로 임의 결과보고 조회 | 관리부서 권한 또는 해당 이행부서 소속 데이터 권한 | context-security.xml:L106-134 |
| **updateSttus.do 우회** | 7.1(B) | 상속 제거 | GenericController.java:L378-406 |
| 세션 사용자 | CONFM_USER_ID는 서비스가 new CprtResultVO()로 만든 VO의 세션 값. 반려 알림 발신자는 entity.getSuserId() → 요청 값으로 변경 가능 | 서버 주입 | CprtResultMngServiceImpl.java:L47-53, L64, CprtResultMngMapper.xml:L218 |
| 상태 전이·평가값 | 서버 검증 없음 (005가 아니어도 승인, 단계 002가 아니어도 승인, 평가코드 임의 값) | 서버 검증 | CprtResultMngMapper.xml:L211-223 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 미등록 updateSttus.do로 승인 권한 우회 (확인 필요)
- [ ] popupView.do 데이터 권한 없음
- [ ] 현황 메뉴(CPW_020205)에서 승인 버튼 노출과 서버 권한 불일치
- [ ] 반려 알림 발신자(suserId) 위조
- [ ] 상태 전이·결과조치평가 값 검증 없음
- [ ] ajaxTrsmSend srchPage≠TS 시 전 부서 발송

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | @Scheduled·Quartz 없음 (검색 0건) | - | - | - | |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn | 호출 | Java | sanctnReturn(request, sanctnId, "", false) (COM_010_005 → COM_011_006), trsmSanctnUserArr(sanctnId) | 이벤트 | 결재 모듈 API | CprtResultMngServiceImpl.java:L57-61 |
| 메일·알림 | TrsmUtil → SMTP | 송신 | 스레드 | CPW_108(결과보고 반려 알림), CPW_109(결과보고 독촉 알림) | 이벤트 | 알림 서비스 + 커밋 후 | INSERT_CPSOL_BASIS.sql:L159-160 |
| 알림 대상 | TB_CPCA_TARGET_USER* | 조회 | CprtRceptDeptService.trsmTargetArr | - | CprtRceptDept 문서 참조 | CprtRceptDeptMapper.xml:L57-79 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 승인 이력 | TB_CPRT_RESULT_ITEM.CONFM_*·평가 덮어쓰기 | 이력 보존 여부 미결 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 | 전용 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 결과관리 목록 API (GROUP BY + 조인 조건 서브쿼리) | AS-IS 이하 | 실행계획·부하 테스트 |
| NF-002 | 정합성 | 일괄 승인 원자성, 실패 시 알림 미발송 | 부분 반영 0건 | 장애 주입 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 승인(평가 포함)·반려(결재 반려·알림)·독촉, 상태 전이 검증 | 분기 100% |
| SQL 결과 비교 | list/view/listStats — 계획보고 유형(적용 항목만)과 즉시보고 유형 각각 | 100% 일치 |
| 흐름 테스트 | 계획 승인 완료 → 결과보고(CPS_020203) → 결과 승인(CPW_020203) → 결과완료 | 통과 |
| 메뉴 공통 테스트 | 결과보고 상세를 CPW_020203·CPW_020205에서 열고, 승인 가능 여부가 CPW_020203 권한 기준으로 일치 | 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면 사용 7개 기능만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 결재 서비스를 명시 주입한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | popupView의 CprtResultController.view 직접 호출을 결과보고 상세 조회 서비스 호출로 바꾼다 | 5.3, 7.1 | TC-EGV-003 | |
| REQ-EGV-004 | EgovMap(listStats, 이행항목 조회)을 DTO로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | CprtResultMngMapper.xml SQL 4개를 이관하고, 결과 대상 항목 규칙(계획보고 유형은 계획 완료·적용 항목만)을 유지해 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | GROUP BY 목록 쿼리의 페이징·총 건수를 TO-BE 페이징으로 옮겨도 같아야 한다 | 3.2, 6.2 list | TC-DAT-002 | |
| REQ-DAT-003 | 항목별 승인·반려는 (deptId, itemSn) 키 리스트로 받아 원자적으로 처리하고 알림은 커밋 후 발송한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 승인·반려 시 결과조치평가(CPW_122)·의견·승인일시·승인자를 기록하고, 일괄 승인 시 평가 기본값 CPW_122_001(양호) 규칙을 유지한다 | 6.2 updateSttus, CprtResultMngView.jsp:L360-361 | TC-DAT-004 | |
| REQ-WEB-001 | 결과관리 목록 API는 문서구분·발송기관·요청유형·보고유형·이행단계·접수일 기간·제목/내용 검색과 페이징, 대상·승인요청·완료 건수를 제공한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 결과관리 상세 API는 접수 요약·이행항목·이행부서·관련문서·집계와 부서×항목 현황(제출상태·추가유형·부서·항목 필터, 계획보고 상태)을 제공한다 | 7.1 view | TC-WEB-002 | |
| REQ-WEB-003 | 엑셀 다운로드 2종(목록 12열, 현황 12열)을 제공한다 | 7.5 | TC-WEB-003 | |
| REQ-WEB-004 | 결과보고 상세 API를 CPW_020203·CPW_020205 공통으로 설계하고 승인 가능 여부를 서버가 계산한다 (srchPage 폐지) | 공유 현황, 7.1 popupView | TC-WEB-004 | |
| REQ-WEB-005 | 독촉 알림 API는 선택 부서 필수, 수신자 수 반환 | 7.1 ajaxTrsmSend | TC-WEB-005 | |
| REQ-WEB-006 | 반려 시 의견 필수를 서버에서 검증한다 | CprtResultPopupView.jsp:L95-101 | TC-WEB-006 | |
| REQ-WEB-007 | 미사용 상속 URL(updateSttus.do 등 17개)은 만들지 않는다 | 7.1(B) | TC-WEB-007 | |
| REQ-SEC-001 | 결과 승인·반려는 CPW_020203 권한에서만 허용하고, CPW_020205(현황)에서의 승인 허용 여부를 업무 결정에 따라 권한으로 명시한다 | 8.1, 5.3 | TC-SEC-001 | |
| REQ-SEC-002 | 결과보고 상세 조회는 관리부서 권한 또는 해당 이행부서 소속만 허용한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 승인·반려는 결과 상태 승인요청(COM_023_005), 이행단계 결과보고(CPW_007_002), 유효한 평가코드일 때만 허용한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | suserId 등 세션 필드는 요청에서 바인딩하지 않는다 | 8.1 | TC-SEC-004 | |
| REQ-INT-001 | 결과 승인반려 시 결재 모듈 승인반려(COM_011_006)를 호출하고 기안자·결재자에게 CPW_108을 발송한다 | 10, 결재 연동 | TC-INT-001 | |
| REQ-INT-002 | 독촉 알림 CPW_109를 선택 부서 대상자에게 발송한다 | 10 | TC-INT-002 | |
| REQ-LOG-001 | 결과 승인·반려·독촉을 감사 로그로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — popupView와 승인 모드**: CPW_020203과 CPW_020205가 같은 팝업을 srchPage=M으로 염. CPW_020203용으로 팝업 응답·버튼 조건을 바꾸면 현황 메뉴의 결과 조회·승인도 바뀜. opener 콜백 함수명(fn_setResultSearch)도 두 화면이 맞춰야 함 | 상 | 중 | 메뉴 공통 상세 API 계약 + 서버 승인 판단 (REQ-WEB-004) | |
| RSK-002 | **공유로 인한 변경 영향 — CprtResultController 의존**: popupView가 현업 결과보고 Controller의 view·addViewReference에 의존 → 현업(CPS_020203) 화면 수정이 관리부서 두 메뉴로 전파 | 상 | 중 | 상세 조회 서비스 분리 (REQ-EGV-003) | |
| RSK-003 | **공유로 인한 변경 영향 — 계획보고 상태 의존**: 결과 대상 항목을 TB_CPRT_REPORT.STTUS_CD_ID='COM_023_007'과 APPLC_CD_ID='CPW_009_001'로 판단 → CprtReportMng(승인 코드)·CprtReport(적용 여부 저장)를 바꾸면 이 프로그램의 목록·집계·결과완료 판단이 틀어짐 | 상 | 중 | 상태 코드 공통 enum, 5개 프로그램 동시 전환 | |
| RSK-004 | **공유로 인한 변경 영향 — updateStage / CprtRceptDept**: 결과완료는 CprtRcept.updateStage(CPW_007_003, 알림 없음), 부서 추가는 CprtRceptDept(CPW_008_003)를 공유. 해당 프로그램을 계획관리용으로 바꾸면 결과관리 버튼이 깨짐 | 중 | 중 | 동작별 API 분리 (CprtRcept REQ-WEB-004, CprtRceptDept REQ-WEB-001) | |
| RSK-005 | 미등록 updateSttus.do로 승인 우회 | 상 | 중 | 상속 제거 | |
| RSK-006 | 평행 배열 불일치로 승인 실패·알림만 발송 | 중 | 하 | 키 객체 리스트, 커밋 후 알림 | |
| RSK-007 | GROUP BY 페이징 결과 차이 | 중 | 중 | 결과 비교 자동화 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 현황 메뉴(CPW_020205)에서 결과보고 승인·반려를 허용할지 (계획보고 팝업은 읽기 전용) | 5.3, 8.1 | 업무 담당 | | 미결 | |
| 2 | egov-security의 미등록 URL(popupView.do, updateSttus.do) 접근 정책 | 8.1 | 개발팀 | | 미결 | |
| 3 | 결과보고 상세 API 소유 프로그램 | 5.3 | 아키텍트 | | 미결 | |
| 4 | 반려 의견의 결재 의견 저장, 승인 이력 보존 | 10, 11 | 업무 담당 | | 미결 | |
| 5 | 독촉 알림을 항목 단위로 보낼지(현재 itemSnArr 무시, 부서 단위) | 공유 현황 분기 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CprtResultMngController extends GenericController | ResultReviewController (/api/cprt/result-reviews) |
| popupView → CprtResultController.view | ResultReportQueryService.getItemDetail — CPW_020203·CPW_020205 공통 |
| updateSttus(deptIdArr, itemSnArr) + sanctnReturn + TrsmUtil | decide(rceptId, items[], decision, evalCdId, opinion) + 결재 모듈 + AFTER_COMMIT 알림 |
| trsmSend(srchPage=TS) | sendReminders(rceptId, deptIds) |
| resultType EgovMap | ResultReviewListItem, ResultReviewItemStatus DTO |
| Tiles / goPopupPost / opener 콜백 | React 화면·모달 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, EgovMessageSource, BaseException/EgovBizException
- [x] javax.servlet import
- [x] `${` 0건
- [x] Oracle 문법: NVL, CASE, TO_CHAR, TO_DATE, SYSDATE, `||`, 조인 조건 스칼라 서브쿼리
- [x] 결재 연동: sanctnReturn, trsmSanctnUserArr, 결재 종류 CPW_00103 콜백
- [x] 알림: CPW_108, CPW_109
- [x] 배치 키워드 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. cprt 공통 상태 코드 enum·접수 요약 DTO 사용 (CprtRcept 문서와 공동)
2. 결과보고 상세 조회 서비스 분리 (CprtResult와 공유)
3. ResultReviewService(승인·반려·평가·독촉) 작성, 결재 모듈·알림 이벤트 연계
4. REST Controller, 메뉴 권한 매핑(CPW_020203 승인, CPW_020205 정책 결정)
5. 계획보고 유형/즉시보고 유형별 SQL 결과 비교, 2개 메뉴 회귀 테스트
