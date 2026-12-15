# CprtRceptDept 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.55. `CprtRceptDeptController`(`/cprt/rceptdept/*`)는 메뉴 2개에서 사용됩니다. 자체 화면(JSP)은 없고, 계획관리·결과관리 상세 화면이 "부서 추가"와 "추가 부서 삭제" 버튼에서 ajax로 호출합니다. 이 프로그램의 Service(list, trsmTargetArr)는 cprt 업무 8개 Controller/Service가 내부에서 씁니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_020202 | 내부통제 관리 > 이행과제관리 > 이행조치 계획관리 | 관리부서 CPW | 호출(ajax) | ajaxSave.do (addTyCdId=CPW_008_002 계획 추가), ajaxDelete.do | CprtReportMngView.jsp:L320, L343 (fn_deptDdelete L317-326, fn_setFindDeptArr L328-349) |
| CPW_020203 | 내부통제 관리 > 이행과제관리 > 이행조치 결과관리 | 관리부서 CPW | 호출(ajax) | ajaxSave.do (addTyCdId=CPW_008_003 결과 추가), ajaxDelete.do | CprtResultMngView.jsp:L375, L398 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L60, L62-63
- URL 권한 등록: CPW_020201_21 ajaxSave.do, CPW_020201_22 ajaxDelete.do (자원 ID는 접수문서 번호대지만) **CPW_020202 메뉴에만 매핑**. CPW_020203 메뉴에는 매핑 없음 (INSERT_CPSOL_MENU.sql:L962-963, L2348-2349, L2351-2356)

### 메뉴별 동작 분기

| URL | 분기 조건 | CPW_020202 (계획관리) | CPW_020203 (결과관리) | 서버 검증 | 출처 |
|---|---|---|---|---|---|
| ajaxSave.do | 요청 `addTyCdId` | CPW_008_002(계획 단계 추가 부서) | CPW_008_003(결과 단계 추가 부서) | addTyCdId 값 검증 없음. 이미 있는 부서면 MERGE가 DEPT_BGNDE만 갱신하고 ADD_TY_CD_ID는 유지 | CprtReportMngView.jsp:L339, CprtResultMngView.jsp:L394, CprtRceptDeptMapper.xml:L31-44 |
| ajaxSave.do (버튼 노출) | 이행단계·보고유형 | 단계 CPW_007_001(계획보고)일 때 | 단계 CPW_007_002(결과보고) **그리고 보고유형 CPW_005_002(즉시보고)**일 때만 | 단계·보고유형 검증 없음 | CprtReportMngView.jsp:L150-152, CprtResultMngView.jsp:L165-169 |
| ajaxDelete.do (버튼 노출) | 해당 부서 보고 미작성(sttusCdId 비어 있음) + 추가유형 일치 | addTyCdId == CPW_008_002 인 행만 | addTyCdId == CPW_008_003 인 행만 | **검증 없음** — 원래 접수 부서(CPW_008_001)나 보고가 있는 부서도 삭제 가능 | CprtReportMngView.jsp:L221, CprtResultMngView.jsp:L253, CprtRceptDeptMapper.xml:L46-49 |

### 이행과제관리(cprt) 4개 공유 프로그램의 메뉴별 조합

각 프로그램 문서: [CprtReportMng_pgm_request.md](CprtReportMng_pgm_request.md), [CprtRcept_pgm_request.md](CprtRcept_pgm_request.md), [CprtResultMng_pgm_request.md](CprtResultMng_pgm_request.md)

| 메뉴ID | 메뉴명 | 진입 프로그램 | CprtRcept (/cprt/rcept) | CprtRceptDept (/cprt/rceptdept) | CprtReportMng (/cprt/reportmng) | CprtResultMng (/cprt/resultmng) |
|---|---|---|---|---|---|---|
| CPW_020201 | 접수문서관리 | CprtRcept | **진입** | - (접수 등록 시 이행부서는 CprtRcept가 CprtRceptDeptMapper.insert로 직접 저장, ADD_TY CPW_008_001) | - | - |
| CPW_020202 | 이행조치 계획관리 | CprtReportMng | 호출 updateStage.do | **호출 ajaxSave(CPW_008_002), ajaxDelete** | **진입** + popupView | - |
| CPW_020203 | 이행조치 결과관리 | CprtResultMng | 호출 updateStage.do | **호출 ajaxSave(CPW_008_003), ajaxDelete** | 팝업 popupView (읽기) | **진입** + popupView |
| CPW_020205 | 이행조치 현황 | CprtStats(별개) | - | - | 팝업 (읽기) | 팝업 (승인 가능) |
| CPS_020203 | (현업) 이행조치 결과보고 | CprtResult(별개) | - | - | 팝업 (읽기) | - |

**서비스 계층 간접 공유** (화면 URL보다 넓음):

| CprtRceptDept 구성요소 | 호출하는 프로그램 (메뉴) | 용도 | 출처 |
|---|---|---|---|
| CprtRceptDeptService.list (Mapper `list`) | CprtRceptController(CPW_020201), CprtReportMngController(CPW_020202), CprtResultMngController(CPW_020203), CprtStatsController(CPW_020205), CprtRceptSrchController(CPS_020201), CprtReportController(CPS_020202), CprtResultController(CPS_020203) | 상세 화면 이행부서 목록(dlist), 부서 검색 콤보 | CprtRceptController.java:L77, CprtReportMngController.java:L59, CprtResultMngController.java:L60, CprtStatsController.java:L57, CprtRceptSrchController.java:L50, CprtReportController.java:L48, CprtResultController.java:L40 |
| CprtRceptDeptService.trsmTargetArr (Mapper `trsmTargetList`) | CprtRceptServiceImpl.updateStage / sanctnAfterCall, CprtReportMngServiceImpl.trsmSend, CprtResultMngServiceImpl.trsmSend | 알림 수신자(이행부서 담당자) 산출 | CprtRceptServiceImpl.java:L142, L206, CprtReportMngServiceImpl.java:L80, CprtResultMngServiceImpl.java:L83 |
| CprtRceptDeptMapper.insert / deleteAll (Service 우회 직접 호출) | CprtRceptServiceImpl.insertRceptDept / deleteRceptCom | 접수 등록·수정·삭제 시 이행부서 일괄 처리 | CprtRceptServiceImpl.java:L27, L77, L97-109 |

### 데이터 흐름 (공유 테이블)

| 단계 | 메뉴 / 프로그램 | 이 프로그램 관련 처리 | 쓰는 테이블 | 출처 |
|---|---|---|---|---|
| 1 접수 | CPW_020201 / CprtRcept | 이행부서 최초 배정 (ADD_TY_CD_ID 기본 CPW_008_001 — `NVL(#{addTyCdId}, 'CPW_008_001')`) | TB_CPRT_RCEPT_DEPT (insert / 수정 시 deleteAll 후 재입력) | CprtRceptServiceImpl.java:L97-109, CprtRceptDeptMapper.xml:L23-29, L51-54 |
| 1-1 접수 결재 완료 | CprtRcept.sanctnAfterCall | 배정된 부서의 담당자에게 알림 (trsmTargetList) | TB_CPRT_RCEPT_DEPT, TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER (R) | CprtRceptServiceImpl.java:L204-216 |
| 2 계획 단계 부서 조정 | CPW_020202 / **CprtRceptDept** | 부서 추가(CPW_008_002), 미작성 추가 부서 삭제 | TB_CPRT_RCEPT_DEPT (MERGE, DELETE) | CprtRceptDeptServiceImpl.java:L46-60 |
| 3 계획 승인·독촉 | CPW_020202 / CprtReportMng | 부서별 현황은 TB_CPRT_RCEPT_DEPT를 기준 행으로 조회, 독촉 수신자는 trsmTargetList(TS 필터) | TB_CPRT_RCEPT_DEPT (R) | CprtReportMngMapper.xml:L105, CprtReportMngServiceImpl.java:L76-80 |
| 4 결과 단계 부서 조정 | CPW_020203 / **CprtRceptDept** | 즉시보고 건에 부서 추가(CPW_008_003), 삭제 | TB_CPRT_RCEPT_DEPT | CprtResultMngView.jsp:L383-404 |
| 5 결과 승인·독촉 | CPW_020203 / CprtResultMng | 부서×항목 현황 기준 행, 독촉 수신자 | TB_CPRT_RCEPT_DEPT (R) | CprtResultMngMapper.xml:L39-40, L154-155 |

공유 테이블 읽기/쓰기 매트릭스:

| 테이블 | CprtRcept | CprtRceptDept | CprtReportMng | CprtResultMng | 별개 프로그램 |
|---|---|---|---|---|---|
| TB_CPRT_RCEPT_DEPT | C D (Mapper 직접 호출) | **C(MERGE) R D** | R (TOTAL_CNT, listStats 기준) | R (조인 기준) | CprtReport/Result/Stats/ReportItem R |
| TB_COSY_PSN_DEPT_HIST | - | R (부서명, INNER JOIN) | R (LEFT JOIN) | R (LEFT JOIN) | |
| TB_CPCA_TARGET_USER_MNG / TB_CPCA_TARGET_USER | - | **R (알림 대상)** | 간접 R | 간접 R | cpca(자율점검 대상) 업무 소유 |
| TB_CPRT_REPORT / TB_CPRT_REPORT_ITEM / TB_CPRT_RESULT_ITEM | - | - (**부서 삭제 시 남음**) | U R | U R | CprtReport/CprtResult C U D |

### 결재 연동 추적

| 구분 | 내용 | 출처 |
|---|---|---|
| 직접 결재 | 없음. 결재 종류에 이 프로그램 콜백 없음 | INSERT_CPSOL_BASIS.sql:L10-16 |
| 공통 베이스를 통한 간접 호출 | ajaxDelete → GenericServiceImpl.delete(entity, request) → fileService.comFile(…, "D"), sanctnService.comSanctn(…, "D") 호출. 요청에 fileVriablNm/sanctnVriablNm이 없으므로 아무 동작도 하지 않음 (no-op) | GenericServiceImpl.java:L142-146, SanctnServiceImpl.java:L104-110, blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L56-62 |
| ajaxSave | CprtRceptDeptServiceImpl.save가 오버라이드되어 결재·파일 처리를 하지 않음 | CprtRceptDeptServiceImpl.java:L46-60 |
| 결재 흐름과의 관계 | 이 프로그램이 지정한 부서가 계획보고(CPW_00102)·결과보고(CPW_00103) 결재의 대상 부서가 됨 (CprtReportVO.getCnncParam의 deptId) | CprtReportVO.java:L61-65, CprtResultVO.java:L77-83 |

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
| CprtRceptDept*.java, CprtRcept*.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/rcept/ |
| CprtReport*.java / CprtResult*.java / CprtStats*.java | blueit/cpms/src/main/java/com/tyli/cpms/cprt/report/, .../cprt/result/ |
| CprtRceptDeptMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/rcept/ |
| CprtReportMngMapper.xml, CprtResultMngMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprt/report/, .../cprt/result/ |
| Cprt*.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cprt/{report,result}/ |
| GenericController.java, GenericServiceImpl.java, GenericMapper.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| INSERT_CPSOL_MENU.sql, INSERT_CPSOL_BASIS.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CprtRceptDeptController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (작성 시점 확인 필요) |
| 프론트엔드 연계 | 자체 JSP 없음. 계획관리·결과관리 React 화면에서 이행부서 API 호출 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CprtRceptDeptController(27줄), CprtRceptDeptService(19줄), CprtRceptDeptServiceImpl(62줄), CprtRceptDeptMapper(19줄), CprtRceptDeptVO(102줄), CprtRceptDeptMapper.xml(80줄, SQL 6개) |
| 제외 범위 | CprtRcept(접수 시 부서 일괄 저장 — No.25 문서), 알림 대상자 원천 데이터(TB_CPCA_TARGET_USER*, cpca 업무), 공통 베이스 |
| 전환 원칙 | 이행부서 추가·삭제·조회와 알림 대상 산출 로직 유지. 이행부서 저장 경로(CprtRcept 직접 Mapper 호출 / 이 프로그램)를 하나의 서비스로 통합 |
| 전제 조건 | DB 스키마 변경 없음 |
| 제약 사항 | CprtRceptDeptVO는 CprtRceptVO·CprtReportVO·CprtResultVO의 최상위 부모 — VO 구조 변경 시 cprt 전체에 영향 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 이행부서 | TB_CPRT_RCEPT_DEPT (RCEPT_ID, DEPT_ID, DEPT_BGNDE, ADD_TY_CD_ID) |
| DEPT_BGNDE | 부서 이력 시작일 (TB_COSY_PSN_DEPT_HIST.HIST_BGNDE와 조인 — 부서 개편 이력 대응) |
| 추가유형 CPW_008 | 001 접수(최초 배정), 002 계획(계획 단계 추가), 003 결과(결과 단계 추가) |
| 알림 대상자 | 이행부서를 대상부서로 하는 TB_CPCA_TARGET_USER_MNG의 TB_CPCA_TARGET_USER |
| TS | srchPage="TS" — 독촉 알림. 선택 부서(deptIdArr)로 수신자를 제한 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK / 프레임워크 | Java 1.8 / eGovFrame·Spring 3.2 | Java 21 / Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | CprtRceptDeptServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ | 변경 | |
| DB | Oracle | 동일 | 유지 | MERGE, 다중열 IN |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 이 프로그램의 세션 사용 | @SessionAttributes(types=CprtRceptDeptVO.class) (CprtRceptDeptController.java:L13) — ajax 호출만 하므로 실질 효과 없음 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cprt.rcept (Dept 계열) | 이행부서 | 5 | VO 상속 계층의 루트: CprtRceptDeptVO → CprtRceptVO → CprtReportVO → CprtResultVO |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 229줄 | |
| Controller 수 / URL 수 | 1 / 직접 선언 0 + 상속 24개 | 화면 실사용 2개(ajaxSave, ajaxDelete) |
| SQL Mapper XML / SQL 수 | 1 / 6 (select 2, insert 1, merge 1, delete 2) | |
| JSP 수 | 0 | 뷰 경로 tilessub/cprt/rcept//CprtRceptDept* 에 해당하는 JSP 없음 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | BaseException, @Mapper, EgovMap | 업무 예외, MyBatis @Mapper, DTO | Boot 관리 | 대체 | CprtRceptDeptMapper.java:L8-10, CprtRceptDeptServiceImpl.java:L14-15 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| 해당 없음 (전용) | - | 공통 기준선 항목만 해당 | - | - |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | pointcut *Impl.* | save(부서 루프) 트랜잭션 | @Transactional | 변경 | context-transaction.xml:L26-39 |
| context-security.xml | sqlRolesAndUrl | ajaxSave/ajaxDelete 권한 | AuthorizationManager | 변경 | context-security.xml:L101-134 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | common.msg.save.*, common.msg.delete.* | | ajax 결과 메시지 | messages.properties | GenericController.java:L540, L672 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CprtRceptDeptVO, CprtRceptDeptService> | 상속 (메서드 0개) | CprtRceptDeptController.java:L14-18 | 상속 URL 24개가 이 Controller의 전부 | 이행부서 하위 리소스 API로 재작성 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CprtRceptDeptServiceImpl.java:L18 | list/insert/delete 기본 구현, save 오버라이드 | 상속 제거 | 하 |
| GenericMapper + egov @Mapper | 상속 | CprtRceptDeptMapper.java:L12-13 | | MyBatis @Mapper | 하 |
| EgovMap | 반환 타입 | CprtRceptDeptService.java:L13, CprtRceptDeptServiceImpl.java:L30-35 | 알림 대상 목록 | List<String> userIds | 하 |
| CommonVO (부모) | 상속 | CprtRceptDeptVO.java:L5 | 검색·페이징·세션 사용자 필드 | 요청/응답 DTO 분리 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재·첨부파일 (간접, no-op) | GenericServiceImpl.delete | Y | ajaxDelete 시 호출되나 파라미터가 없어 동작 없음 | 호출 제거 | GenericServiceImpl.java:L142-146 |
| 부서 선택 팝업 | goFindDeptPopup('M', '', 'targetDeptArr', …) | Y | 추가 부서 선택 | 공통 조직 조회 API | CprtReportMngView.jsp:L152, CprtResultMngView.jsp:L168 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| 리소스 위치 | 독립 /cprt/rceptdept / 접수 하위 /receipts/{id}/depts | 미결 (접수 하위 권장) | 모든 SQL이 RCEPT_ID 조건 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cprt/rcept/CprtRceptDeptMapper.xml | MyBatis | CprtRceptDeptMapper | 6 | MERGE INTO … USING DUAL, NVL, 다중열 IN `(1, DEPT_ID) IN ((1,?),…)` | 유지 (Oracle 고정) | 하 | CprtRceptDeptMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPRT_RCEPT_DEPT, TB_COSY_PSN_DEPT_HIST(**INNER JOIN**), TB_COSY_CODE | GenericServiceImpl.list ← **7개 Controller의 dlist** (공유 현황 표), 상속 ajaxList/ajaxListAll | - | 없음 | 부서 이력이 없으면 행이 사라짐 (다른 SQL은 LEFT JOIN) | CprtRceptDeptMapper.xml:L5-21 |
| insert | insert | TB_CPRT_RCEPT_DEPT | **CprtRceptServiceImpl.insertRceptDept (Mapper 직접)**, 상속 insert.do/ajaxInsert.do | NVL(#{addTyCdId}, 'CPW_008_001') | 없음 | | CprtRceptDeptMapper.xml:L23-29 |
| save | MERGE | TB_CPRT_RCEPT_DEPT | ajaxSave.do (CprtRceptDeptServiceImpl.save 부서 루프) | MERGE … USING DUAL | 없음 | 있으면 DEPT_BGNDE만 갱신 | CprtRceptDeptMapper.xml:L31-44 |
| delete | delete | TB_CPRT_RCEPT_DEPT | ajaxDelete.do, 상속 delete.do | - | 없음 | RCEPT_ID+DEPT_ID 1건. 하위 보고 데이터 미확인 | CprtRceptDeptMapper.xml:L46-49 |
| deleteAll | delete | TB_CPRT_RCEPT_DEPT | **CprtRceptServiceImpl.deleteRceptCom (Mapper 직접)** | - | 없음 | 접수 수정·삭제 시 전체 삭제 (CPW_008_002/003 추가 부서 포함) | CprtRceptDeptMapper.xml:L51-54 |
| trsmTargetList | select (DISTINCT) | TB_CPRT_RCEPT_DEPT, TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER | trsmTargetArr ← CprtRcept(updateStage, sanctnAfterCall), CprtReportMng.trsmSend, CprtResultMng.trsmSend | `AND (1, T.DEPT_ID) IN ((1,#{item}),…)` — IN 목록 1000개 제한 회피용 다중열 IN | 없음 (foreach #{item}) | srchPage=="TS" and deptIdArr != null 일 때만 부서 필터 | CprtRceptDeptMapper.xml:L57-79 |

- GenericMapper 선언 중 XML에 없는 id: `view`, `duplchk`, `update`, `updateSttus` → view.do, modify.do, ajaxView.do, update.do, ajaxUpdate.do, updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do 호출 시 BindingException (Controller에서 삼킴).
- **SQL Injection 위험 (`${}`)**: 0건.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | `*` rollback-for=Exception | CprtRceptDeptServiceImpl.save — 부서 루프 MERGE가 한 트랜잭션 | @Transactional | context-transaction.xml:L26-39 |
| 배열 길이 불일치 | save에서 deptIdArr[i]와 deptBgndeArr[i]를 같은 인덱스로 사용 → 길이가 다르면 ArrayIndexOutOfBounds/NPE → 전체 롤백 | | DTO 리스트(deptId, deptBgnde 쌍)로 받기 | CprtRceptDeptServiceImpl.java:L49-57 |
| 하위 데이터 정합성 | 부서 삭제 시 TB_CPRT_REPORT·TB_CPRT_REPORT_ITEM·TB_CPRT_RESULT_ITEM의 해당 부서 데이터를 확인·삭제하지 않음 | | 보고가 있으면 삭제 차단 | CprtRceptDeptMapper.xml:L46-49 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 복합키 (RCEPT_ID, DEPT_ID) — 채번 없음 | TB_CPRT_RCEPT_DEPT | 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cprt/rceptdept/*")` + `@SessionAttributes(types=CprtRceptDeptVO.class)`, 생성자 filePath "/cprt/rcept/", fileSuffix "CprtRceptDept" (CprtRceptDeptController.java:L12-18). 직접 선언한 메서드 없음.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 ajaxSave (서비스 save 오버라이드) | /cprt/rceptdept/ajaxSave.do | POST(goAjax) | ModelAndView(jsonView) | resultCd/message (validateCheck 실패 시 VALIDATE) | CPW_020202 CprtReportMngView.jsp:L343 (rceptId, addTyCdId=CPW_008_002, deptIdArr[], deptBgndeArr[]) / CPW_020203 CprtResultMngView.jsp:L398 (addTyCdId=CPW_008_003) | POST /api/cprt/receipts/{rceptId}/depts {stage: PLAN\|RESULT, depts:[{deptId, deptBgnde}]} — addTyCdId는 stage로 서버가 결정 | 변경 | GenericController.java:L537-561, CprtRceptDeptServiceImpl.java:L46-60 |
| 상속 ajaxDelete | /cprt/rceptdept/ajaxDelete.do | POST(goAjax) | ModelAndView(jsonView) | resultCd/message | CPW_020202 CprtReportMngView.jsp:L320, CPW_020203 CprtResultMngView.jsp:L375 (rceptId, deptId) | DELETE /api/cprt/receipts/{rceptId}/depts/{deptId} (추가 부서·보고 미작성일 때만) | 변경 | GenericController.java:L669-687, GenericServiceImpl.java:L142-146 |

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cprt/rceptdept/save.do, insert.do, ajaxInsert.do, delete.do | 저장·입력·삭제 | **SQL이 있어 동작함 → 등록된 ajax URL과 같은 데이터 변경을 미등록 URL로 수행** (뷰·리다이렉트는 실패할 수 있으나 DB 변경은 완료) | 제거, 즉시 차단 권장 |
| /cprt/rceptdept/ajaxList.do, ajaxListAll.do | JSON 부서 목록 | 동작함. 미등록 → rceptId만으로 임의 접수문서의 부서 조회 | 제거 (GET /receipts/{id}/depts로 대체) |
| /cprt/rceptdept/list.do, search.do, listAll.do, searchAll.do | 목록 화면 | SQL은 실행되나 CprtRceptDeptList.jsp 없음 → 뷰 오류 | 제거 |
| /cprt/rceptdept/view.do, modify.do, ajaxView.do, regist.do | 상세·등록 화면 | view SQL·JSP 없음 | 제거 |
| /cprt/rceptdept/update.do, ajaxUpdate.do, updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | | SQL 없음 → 실패 | 제거 |
| /cprt/rceptdept/exceldown.do, exceldownJxls.do, exceldownJsp.do | | 구현 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cprt/rceptdept/ajax*.do | /api/cprt/receipts/{rceptId}/depts (하위 리소스) |
| 요청 | 평행 배열 deptIdArr[] + deptBgndeArr[], addTyCdId 클라이언트 지정 | 객체 리스트, 추가유형은 서버가 단계로 결정 |
| 응답 | jsonView(resultCd, message) | 공통 응답 + 변경된 부서 목록 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | deptIdArr/deptBgndeArr 배열 바인딩 | 전체 | JSON 리스트 | dispatcher-servlet.xml:L32 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 모든 필드 바인딩 | 이 Controller | DTO 제한 | CprtRceptDeptController.java:L20-25 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| ajax 예외 삼킴 | FAILURE + 메시지 (GenericController.java:L553-557, L679-683) | 공통 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 첨부·엑셀 없음 (delete의 comFile 호출은 no-op) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 | @SessionAttributes 제거 |
| 화면 갱신 | 성공 시 opener 화면 재조회(fn_setReportSearch/fn_setResultSearch) → API 응답으로 목록 갱신 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | ajaxSave.do(CPW_020201_21), ajaxDelete.do(CPW_020201_22) — CPW_020202 메뉴에만 매핑. 권한 ROLE_ADMIN/MANAGE/CNFIT | 계획 단계 부서 조정 = CPW_020202 권한, 결과 단계 부서 조정 = CPW_020203 권한 | INSERT_CPSOL_MENU.sql:L962-963, L2348-2349 |
| **메뉴-자원 매핑 누락** | CPW_020203(결과관리)에서 호출하지만 CPW_020203 메뉴에는 매핑 없음 → 메뉴별 권한 분리 시 결과관리 부서 추가·삭제 실패 | 메뉴별 매핑 | INSERT_CPSOL_MENU.sql:L2351-2356 |
| **미등록 상속 URL** | save.do/insert.do/ajaxInsert.do/delete.do/ajaxList(All).do는 URL 권한 검사 대상 아님 (확인 필요: egov-security 미매칭 URL 정책) | 상속 제거 | context-security.xml:L106-134 |
| 상태·유형 검증 | 삭제 가능 조건(보고 미작성, 추가 부서)과 추가 가능 조건(단계, 즉시보고)이 화면 버튼에만 있음 | 서버 검증 | CprtReportMngView.jsp:L150-152, L221, CprtResultMngView.jsp:L165-169, L253 |
| 세션 사용자 | 이 테이블에 등록자 컬럼 없음 → 누가 부서를 추가·삭제했는지 남지 않음 | 감사 로그 | CprtRceptDeptMapper.xml:L24-28 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (foreach는 #{item})
- [ ] 미등록 상속 URL로 부서 추가·삭제 (권한 우회)
- [ ] 원래 접수 부서(CPW_008_001) 또는 보고 작성 부서 삭제 가능 → 보고 데이터 고아화
- [ ] ajaxList.do로 임의 접수문서의 이행부서 조회
- [ ] 알림 대상 조회의 srchPage 분기(TS 아니면 전체 부서) — 호출 프로그램이 클라이언트 값을 그대로 넘김 (CprtReportMngServiceImpl.java:L78, CprtResultMngServiceImpl.java:L80)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | @Scheduled·Quartz 없음 (검색 0건) | - | - | - | |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 알림 대상자 데이터 | cpca(자율점검) 대상자 관리 TB_CPCA_TARGET_USER_MNG / TB_CPCA_TARGET_USER | 조회 | DB 조인 | trsmTargetList: 이행부서 = TARGET_DEPT_ID 인 관리 건의 대상 사용자 | 호출 시 | 이행부서 담당자 조회 서비스로 분리 (cpca 데이터 변경 시 cprt 알림 수신자가 바뀜) | CprtRceptDeptMapper.xml:L61-68 |
| 결재·메일 | 해당 없음 (직접 호출 없음) | - | - | - | - | - | 알림 발송은 호출 프로그램이 수행 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | GenericController 공통 | SLF4J |
| 감사 | 부서 추가·삭제 이력 없음 | 감사 로그 신규 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 | 전용 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 부서 일괄 추가 중 일부 실패 시 전체 롤백 | 부분 반영 0건 | 장애 주입 |
| NF-002 | 성능 | 알림 대상 조회 (부서 1000개 초과 대응 다중열 IN 유지) | AS-IS 이하 | 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 부서 추가(신규·기존), 삭제 차단 조건, 알림 대상(전체/TS) | 분기 100% |
| SQL 결과 비교 | 6개 SQL | 일치 |
| 공유 회귀 | list 변경 후 7개 상세 화면의 이행부서 표시, trsmTargetArr 변경 후 4개 알림 경로 수신자 비교 | 일치 |
| 메뉴 테스트 | CPW_020202(계획 추가), CPW_020203(즉시보고 결과 추가)에서 각각 추가·삭제 | 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속(24개 URL)을 제거하고 이행부서 조회·추가·삭제 API만 접수 하위 리소스로 만든다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속을 제거하고, 삭제 시 불필요한 첨부·결재 공통 호출(no-op)을 없앤다 | 5.2, 결재 연동 | TC-EGV-002 | |
| REQ-EGV-003 | 알림 대상 조회 결과(EgovMap)를 사용자 ID 리스트로 바꾼다 | 5.1 | TC-EGV-003 | |
| REQ-DAT-001 | CprtRceptDeptMapper.xml의 SQL 6개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 이행부서 저장 경로(CprtRcept의 Mapper 직접 호출 insert/deleteAll, 이 프로그램의 MERGE)를 하나의 이행부서 서비스로 통합한다 | 6.2, 공유 현황 | TC-DAT-002 | |
| REQ-DAT-003 | 부서 추가는 기존 부서면 부서 이력일만 갱신하고 추가유형은 유지하는 AS-IS MERGE 규칙을 지킨다 | 6.2 save | TC-DAT-003 | |
| REQ-DAT-004 | 부서와 부서 이력일을 쌍으로 받아 배열 길이 불일치 오류를 없앤다 | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | 이행부서 추가 API를 메뉴 공통으로 설계하되 단계(PLAN/RESULT)로 추가유형(CPW_008_002/003)을 서버가 결정한다 | 공유 현황 분기, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 이행부서 삭제 API를 제공한다 | 7.1 ajaxDelete | TC-WEB-002 | |
| REQ-WEB-003 | 이행부서 목록 조회를 cprt 7개 상세 화면이 쓰는 공통 계약(deptId, deptBgnde, deptCd, deptNm, addTyCdId, addTyCdNm)으로 제공한다 | 6.2 list, 공유 현황 | TC-WEB-003 | |
| REQ-WEB-004 | 미사용 상속 URL은 만들지 않는다 | 7.1(B) | TC-WEB-004 | |
| REQ-SEC-001 | 부서 추가는 계획 단계(CPW_007_001)이면 CPW_020202 권한, 결과 단계(CPW_007_002)이면서 즉시보고(CPW_005_002)이면 CPW_020203 권한에서만 허용한다 | 8.1, 공유 현황 분기 | TC-SEC-001 | |
| REQ-SEC-002 | 부서 삭제는 해당 단계에서 추가된 부서(CPW_008_002/003)이고 보고·결과가 없을 때만 서버에서 허용한다 | 8.1, 6.3 | TC-SEC-002 | |
| REQ-SEC-003 | 결과관리(CPW_020203) 메뉴에도 부서 조정 권한을 매핑해 AS-IS 매핑 누락을 해소한다 | 8.1 | TC-SEC-003 | |
| REQ-INT-001 | 알림 대상자 산출(이행부서 → TB_CPCA_TARGET_USER)을 서비스로 분리하고, 독촉 알림은 선택 부서로만 제한한다 | 10, 6.2 trsmTargetList | TC-INT-001 | |
| REQ-LOG-001 | 이행부서 추가·삭제를 수행자와 함께 감사 로그로 남긴다 | 8.1, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — addTyCdId 분기**: 같은 ajaxSave를 CPW_020202(CPW_008_002)와 CPW_020203(CPW_008_003)이 요청 값으로 구분. 한 메뉴용으로 기본값·검증을 바꾸면(예: NVL 기본값, 단계 검증) 다른 메뉴의 추가유형이 잘못 저장되고, 결과관리 SQL(CPW_008 param2 필터)·계획관리 필터(param1)에서 부서가 사라짐 | 상 | 중 | 단계 기반 서버 결정 (REQ-WEB-001) | |
| RSK-002 | **공유로 인한 변경 영향 — list**: 7개 상세 화면이 dlist로 사용. INNER JOIN 등 조회 조건을 바꾸면 접수·계획·결과·현황·현업 화면 모두 영향 | 상 | 중 | 공통 계약 고정 (REQ-WEB-003), 공유 회귀 | |
| RSK-003 | **공유로 인한 변경 영향 — trsmTargetList**: CprtRcept(결재 완료·결과 단계 알림), CprtReportMng(독촉), CprtResultMng(독촉)의 수신자가 모두 이 SQL로 결정. TS 분기나 조인을 바꾸면 결재 완료 알림 수신자까지 바뀜 | 상 | 중 | 알림 대상 서비스 분리 + 4개 경로 수신자 비교 테스트 | |
| RSK-004 | **공유로 인한 변경 영향 — VO 상속 루트**: CprtRceptDeptVO 필드(rceptId, deptId, deptIdArr, deptBgndeArr, addTyCdId)는 CprtRceptVO·CprtReportVO·CprtResultVO가 상속. 필드명 변경은 cprt 전 화면 바인딩에 영향 | 중 | 중 | TO-BE DTO 분리 시 필드명 유지 | |
| RSK-005 | **공유로 인한 변경 영향 — 메뉴 권한**: 자원이 CPW_020202에만 매핑되어 있어 권한을 메뉴별로 정리하면 CPW_020203 기능이 깨짐 | 중 | 중 | REQ-SEC-003 | |
| RSK-006 | 서버 검증 없는 부서 삭제로 보고 데이터 고아화 | 중 | 중 | REQ-SEC-002 | |
| RSK-007 | 미등록 상속 URL로 권한 우회 | 상 | 중 | 상속 제거 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | egov-security의 TB_COSY_RSC 미등록 URL 접근 정책 | 8.1 | 개발팀 | | 미결 | |
| 2 | 결과 단계 부서 추가를 즉시보고에만 허용하는 것이 업무 규칙인지 | 공유 현황 분기 | 업무 담당 | | 미결 | |
| 3 | 알림 대상자를 cpca 대상자 관리 데이터에서 가져오는 규칙 유지 여부 | 10 | 업무 담당 | | 미결 | |
| 4 | 부서 삭제 시 하위 보고 데이터 정책(차단/연쇄 삭제) | 6.3 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CprtRceptDeptController extends GenericController (메서드 0개) | ReceiptDeptController (/api/cprt/receipts/{rceptId}/depts) |
| ajaxSave(addTyCdId, deptIdArr, deptBgndeArr) | addDepts(rceptId, stage, depts[]) |
| ajaxDelete(rceptId, deptId) | removeDept(rceptId, deptId) + 상태 검증 |
| CprtRceptDeptServiceImpl.trsmTargetArr | ReceiptDeptQueryService.findNotifyUserIds(rceptId, deptIds?) |
| CprtRceptServiceImpl의 Mapper 직접 호출 | ReceiptDeptService.replaceAll(rceptId, depts) |
| CprtRceptDeptVO extends CommonVO | ReceiptDeptDto / 요청 DTO |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, BaseException, @SessionAttributes
- [x] javax.servlet import (ServiceImpl L5)
- [x] `${` 0건
- [x] Oracle 문법: MERGE USING DUAL, NVL, 다중열 IN
- [x] 결재·첨부: 간접 호출만(no-op)
- [x] 배치 키워드 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 이행부서 DTO·Mapper 이관
2. 이행부서 서비스 통합(CprtRcept 일괄 저장 + 단계별 추가·삭제 + 알림 대상 조회)
3. 접수 하위 리소스 API 작성, 메뉴별 권한 매핑(CPW_020202, CPW_020203)
4. 7개 상세 화면·4개 알림 경로 공유 회귀 테스트
