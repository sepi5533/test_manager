# CpiaPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.44)

`CpiaPlanController`(`/cpia/plan/*`)는 정보보호 자율점검의 **월별 점검계획**(대상유형·대상부서 지정, 점검항목·보고항목·수행부서 스냅샷 생성, 확정 시 점검담당자 알림)을 관리한다. CPI_080102가 진입 메뉴이고, CPI_080104(현황)는 계획의 제출기간·상태를 이 Controller URL로 직접 바꾸며 계획 상세를 include한다. 같은 패키지의 `CpiaPlanBatchController`(월별 계획 자동 생성 배치)와 `CpiaPlanService`를 Java로 직접 쓰는 cpia/exc 프로그램까지 영향 범위에 포함된다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPI_080102 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 계획관리 | 기타 (정보보호 담당 CPI_ 메뉴, ROLE_INFPT 등) | 진입 (메인 RSC `CPI_080102_01` MAIN_AT=Y) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do (+ 등록 화면에서 /cpia/chkiem/ajaxListAll.do, /cpia/rptiem/ajaxListAll.do, /cpia/targetdept/popup/list.do, /file/fileUpload.do) | blueit/cpms/WebContent/WEB-INF/jsp/cpia/plan/CpiaPlanList.jsp:L40, L49, L104 / CpiaPlanView.jsp:L72-76 / CpiaPlanRegist.jsp:L93, L103, L106, L325, L354, L391-401, L478 |
| CPI_080104 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 현황 | 기타 (정보보호 담당) | 호출 (Ajax: 제출기간 연장, 보고완료 상태 변경) + include(계획 상세 조각) + Java 직접 호출(CpiaExcMngController·ServiceImpl → CpiaPlanService) | ajaxUpdatePeriod.do, ajaxUpdateSttus.do | blueit/cpms/WebContent/WEB-INF/jsp/cpia/exc/CpiaExcMngView.jsp:L12(IncCpiaPlanView.jsp include), L186, L202 / blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcMngController.java:L36, L48 / CpiaExcMngServiceImpl.java:L26, L46 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L293, L295. 부서 구분: CPI_ 메뉴는 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_INFPT에만 부여(INSERT_CPSOL_MENU.sql:L3112-3123, L3135-3152).
- **매핑서에 없는 추가 사용처 (소스 확인)**
  - CPS_080103 정보자율점검 수행(현업 CPS 메뉴, INSERT_CPSOL_MENU.sql:L294): `CpiaExcController`가 `cpiaPlanService.view`, `listDept`를 직접 호출하고 CpiaExcRegist.jsp·CpiaExcView.jsp가 `IncCpiaPlanView.jsp`를 include. 수행 목록은 계획 상태(CPW_202_002/003)와 제출기간(PLAN_BGNDE~ENDDE)으로 제출 가능 여부를 계산 → 이 프로그램의 상태·기간 값이 현업 제출을 직접 통제. 출처: blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcController.java:L25, L39-40, blueit/cpms/WebContent/WEB-INF/jsp/cpia/exc/CpiaExcRegist.jsp:L70, CpiaExcView.jsp:L64, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/exc/CpiaExcMapper.xml:L33, L45, L107.
  - VO 상속: `CpiaExcVO extends CpiaPlanVO`, `CpiaExcMngVO extends CpiaExcVO` — CpiaPlanVO 필드 변경 시 수행·현황 프로그램 바인딩 영향(blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcVO.java:L5, CpiaExcMngVO.java:L3).
  - 배치: `cpiaPlanBatchController`(TB_COSY_BATCH CPW_00002 '정보보호점검 정기 월별 점검계획 생성', USE_AT='N') → `CpiaPlanService.batchInsert` (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L443, blueit/cpms/src/main/java/com/tyli/cpms/cpia/plan/CpiaPlanBatchController.java:L95).
  - 알림 대상: trsmTargetList가 점검담당자(TB_CPIA_TARGET_USER_MNG/USER, CPI_080108 점검담당자 관리 데이터)를 조회.

### 메뉴별 프로그램 조합 (교차 참조)

| 메뉴ID | CpiaPlanController | CpiaChkiemController | CpiaRptiemController | CpiaTargetDeptController | 그 외 | 근거 |
|---|---|---|---|---|---|---|
| CPI_080102 계획관리 | 진입 (CRUD) | ajaxListAll.do | ajaxListAll.do | popup/list.do(M) + popup/ajaxList.do | 첨부(/file/fileUpload.do, fileList.do) | CpiaPlanRegist.jsp:L93, L325, L354, L391-401, CpiaPlanView.jsp:L63 |
| CPI_080104 현황 | ajaxUpdatePeriod.do, ajaxUpdateSttus.do, include, Service 직접 호출 | 간접(스냅샷) | 간접(스냅샷) | 간접 | CpiaExcMngController(진입) | CpiaExcMngView.jsp:L12, L186, L202 |
| (참고) CPS_080103 수행 | Service 직접 호출(view, listDept), include | 간접(VO 상속) | 간접 | - | CpiaExcController | CpiaExcController.java:L39-40 |
| (참고) 배치 CPW_00002 | Service 직접 호출(batchInsert) | 간접 | 간접 | 간접 | CpiaPlanStdrService | CpiaPlanBatchController.java:L45-95 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpia/plan/insert.do, update.do | sttusCdId = CPW_202_001(임시저장) / CPW_202_002(확정) | CPI_080102 | 002이면 저장 후 점검담당자에게 알림(TRSM CPW_217) 발송. update는 **매번** 대상·스냅샷·수행부서(TB_CPIA_EXC*)를 삭제 후 재생성 | CpiaPlanRegist.jsp:L104-105, L433-435, blueit/cpms/src/main/java/com/tyli/cpms/cpia/plan/CpiaPlanServiceImpl.java:L24-54 |
| /cpia/plan/ajaxUpdateSttus.do | sttusCdId=CPW_202_003(보고완료) | CPI_080104 | 상속 Generic 경로 → mapper.updateSttus 단순 UPDATE(검증·알림 없음). 계획관리 화면은 이 URL을 쓰지 않음 | CpiaExcMngView.jsp:L201-202, GenericController.java:L642-659, GenericServiceImpl.java:L136-138 |
| /cpia/plan/ajaxUpdatePeriod.do | planId, planBgnde, planEndde | CPI_080104 | 제출기간만 변경(상태 무관, 서버 검증 없음) → 현업 수행 제출 가능 여부가 즉시 바뀜 | CpiaExcMngView.jsp:L185-186, Controller.java:L39-57, CpiaExcMapper.xml:L33, L107 |
| /cpia/plan/view.do | sttusCdId (VO.getCalBtn) | CPI_080102 | 확정(002)·보고완료(003)이면 수정·삭제 버튼 숨김 — **화면 제어만**, 서버 검사 없음 | CpiaPlanView.jsp:L74-77, blueit/cpms/src/main/java/com/tyli/cpms/cpia/plan/CpiaPlanVO.java:L64-69 |
| CpiaPlanService.listDept / view (Java) | planId | CPI_080102(view·modify), CPI_080104(CpiaExcMngController.view), CPS_080103(CpiaExcController) | 같은 메서드를 세 화면이 사용 | Controller.java:L33, CpiaExcMngController.java:L48, CpiaExcController.java:L39-40 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpia/plan/CpiaPlanController.java, ServiceImpl = .../cpia/plan/CpiaPlanServiceImpl.java, BatchController = .../cpia/plan/CpiaPlanBatchController.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/plan/CpiaPlanMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpia/plan/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상 · 중 · 하 (템플릿 정의) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpiaPlanController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(List, View, Regist, IncCpiaPlanView 조각) React 전환. IncCpiaPlanView는 현황·수행 화면 공통 컴포넌트 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpiaPlanController(66줄), CpiaPlanBatchController(108줄), CpiaPlanService(29줄), CpiaPlanServiceImpl(188줄), CpiaPlanMapper(35줄), CpiaPlanVO(407줄), CpiaPlanMapper.xml(525줄, SQL 17개, PL/SQL 익명 블록 2개), validator/cpia/plan/CpiaPlan.xml(48줄) |
| 제외 범위 | 공통 베이스, 계획기준(cpia/planstdr — 배치가 조회만), 수행·현황(cpia/exc), 점검담당자(cpia/targetuser), 알림(TrsmUtil), 첨부(FileService) |
| 전환 원칙 | 업무 로직(대상 선정 4조건 UNION, CONNECT BY 상위 포함 스냅샷, 수행부서 생성, 확정 알림) 유지 / 내부통제(cpca/plan)와 공통화 검토 |
| 전제 조건 | DB 스키마(TB_CPIA_PLAN, _TARGET, _DEPT, _CHKIEM*, _RPTIEM*, TB_CPIA_EXC*) 변경 없음 |
| 제약 사항 | 현황(CPI_080104)·수행(CPS_080103)·배치가 같은 Service를 쓰므로 동시 검증 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 계획 상태(STTUS_CD_ID) | CPW_202_001 임시저장, CPW_202_002 확정(제출중), CPW_202_003 보고완료 (CpiaPlanRegist.jsp:L104-105, CpiaExcMngView.jsp:L201, BatchController.java:L64) |
| 스냅샷 | 계획 저장 시 기준정보(점검항목·보고항목·대상부서)를 계획 테이블로 복사한 것(copyAllItem) |
| 수행부서(TB_CPIA_EXC) | 계획별로 점검을 수행할 부서. 대상유형 또는 지정 부서에서 생성 |
| 알림(TRSM) | TrsmUtil 스레드가 TRSM_KND CPW_217 양식으로 메일 발송 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | Controller.java:L3, ServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | PL/SQL 익명 블록 BEGIN…END, CONNECT BY |
| 메일 | javax.mail + commons-email (TrsmUtil) | jakarta.mail / spring-boot-starter-mail | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L14-17 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, 세션 60분 (공통 기준선) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpiaPlanVO.class)` (Controller.java:L24) |
| 비동기 | TrsmUtil extends Thread — 요청 스레드에서 new Thread().start()로 메일 발송 (ServiceImpl.java:L147-150, TrsmUtil.java:L43) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpia.plan | 정보보호 자율점검 계획 + 월별 생성 배치 | 6 | |
| com.tyli.cpms.cpca.plan | 내부통제 자율점검 계획 (복제 원본) | 6 | 5.3 |
| com.tyli.cpms.cpia.exc | 수행·현황 (Service 직접 호출, VO 상속) | - | 의존 대상 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 6개 / 833줄 | Controller 66, BatchController 108, Service 29, ServiceImpl 188, Mapper 35, VO 407 |
| Controller 수 / URL 수 | 1(+배치 Bean 1) / 직접 선언 1개(ajaxUpdatePeriod) + 오버라이드 0 + 상속 URL 27개 | 화면 실사용 10개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 17 (select 6, insert 4, update 3, delete 4) | copyAllItem(INSERT 9문), deleteAllItem(DELETE 12문)은 PL/SQL 블록 |
| JSP 수 | 4 | List, View, Regist, IncCpiaPlanView |
| 배치 Job 수 | 1 | cpiaPlanBatchController (9장) |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | 예외, @Mapper, EgovMap | 업무 예외, @Mapper, DTO | Boot 관리 | 대체 | Controller.java:L19-20, ServiceImpl.java:L13-15 |
| 2 | mybatis-paginator | 미확인 | 목록 페이징(부모) | PageHelper/직접 | 최신 | 대체 | |
| 3 | javax.mail / commons-email | 미확인 | 알림 메일(TrsmUtil 경유) | spring-boot-starter-mail | Boot 관리 | 대체 | TrsmUtil.java:L14-17 |
| 4 | org.slf4j | 미확인 | 배치 로그 | Boot 기본 | Boot 관리 | 유지 | BatchController.java:L9-10 |
| 5 | commons-validator | 미확인 | 서버 검증(planYm yyyy-MM, 기간 yyyy-MM-dd, 제목 500byte) | Bean Validation | Boot 관리 | 대체 | validator/cpia/plan/CpiaPlan.xml |
| 6 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| javax.mail / commons-email 1.x | 미확인 | Jakarta 미지원 | jakarta.mail | TrsmUtil.java:L14-17 |
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 검색 결과 없음 (사내 배치 실행기는 cosy 패키지 소관, 확인 필요) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | | UTF-8, XSS 치환(planSj, planCn) | Boot 기본 / 출력 이스케이프 | web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | typeAliasesPackage(resultType="CpiaPlanVO"), MapperConfigurer | Mapper | @MapperScan | 변경 | context-mapper.xml |
| context-transaction.xml | tx:advice *Impl.* rollback-for=Exception | insert/update/delete/batchInsert/sanctnAfterCall | @Transactional | 변경 | context-transaction.xml |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L102-133 |
| context-mail.xml | trsmEmail Bean (TrsmUtil이 getBean) | 메일 | spring.mail.* + 설정 클래스 | 변경 | TrsmUtil.java:L64 |
| (DB) TB_COSY_BATCH | cpiaPlanBatchController Bean명으로 실행 | 배치 | @Scheduled/Spring Batch | 대체 | INSERT_CPSOL_BASIS.sql:L443 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ia.plan.* | 라벨·확인 메시지 | 화면·IncCpiaPlanView | messages.properties | **IncCpiaPlanView.jsp(현황·수행 공통 조각)도 사용** |
| (DB) TB_COSY_TRSM_KND / 양식 | CPW_217, CPW_217_001 | '정보보호 자율점검 계획 등록 알림' | 확정 알림 양식 | 유지 | INSERT_CPSOL_BASIS.sql:L202, L342 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpiaPlanVO, CpiaPlanService> | 상속 | Controller.java:L25 | 상속 URL 27개 + addViewReference | 상속 제거 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L18 | insert는 부모 미호출(파일만, 결재 주석), update·delete는 super 호출(파일·결재 경유) | 상속 제거, 파일 연계만 명시 호출 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | Mapper.java:L11-12 | | MyBatis @Mapper | 하 |
| EgovMap | 사용 | ServiceImpl.java:L80-93, L123-128, L155-186, BatchController.java:L48-72 | 파라미터·결과·배치 기준정보 | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller.java:L49-53, ServiceImpl.java:L181-185 | | 업무 예외 | 하 |
| SanctnService.sanctnAfterCall 오버라이드 | 결재 콜백 | ServiceImpl.java:L155-186 | 결재 상태(COM_011_*)→COM_024_* 매핑 후 updateSttus | **사용처 없음**(결재 종류 등록 없음, 계획 상태는 CPW_202_* 체계) → 제거 | 하 |
| SpringApplicationContext.getBean (TrsmUtil) | 서비스 로케이터 | TrsmUtil.java:L57-64 | 스레드에서 Bean 조회 | 비동기 메일 서비스(@Async) 주입 | 중 |
| EgovUserDetailsHelper(간접) | CommonVO.suserId | CommonVO.java:L126 | 등록·수정자. **배치는 로그인 사용자 없음** → RGS_USER_ID 값 확인 필요 | SecurityContext / 배치 시스템 사용자 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | FileService.comFile + /file/fileUpload.do, fileList.do | Y | 계획 첨부(UNITY_ID). insert는 직접 comFile, update·delete는 부모 경유 | 파일 API 연계 | ServiceImpl.java:L26, GenericServiceImpl.java:L125, L143, CpiaPlanRegist.jsp:L93-94 |
| 결재 | SanctnService | Y | insert는 주석 처리, update·delete는 부모가 호출하지만 화면이 sanctnVriablNm을 보내지 않아 동작 안 함 | 제거 | ServiceImpl.java:L27, L30, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73-74, L104-109 |
| 알림 | TrsmUtil(TrsmFormService, TrsmLogService, TrsmEmail) | Y | 확정 시 점검담당자 메일 | 알림 서비스 | ServiceImpl.java:L140-152 |
| 공통코드 태그 | ct:comm | Y | 상태(CPW_202), 대상유형(CPW_030) | 공통코드 API | CpiaPlanList.jsp:L19, L24, CpiaPlanRegist.jsp:L43 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (시스템 공통) | |
| **cpca/plan과 공통화** | ① 각각 ② 공통 계획 서비스 + 도메인 설정 ③ 공통 추상 + 도메인별 Mapper | **③ 권장 (미결)** — 차이가 업무구분 외에 기능(결과보고 선택 팝업, 담당자 자동지정 배치)까지 있어 완전 동일 코드는 아님 | 아래 diff |
| 알림 발송 | TrsmUtil 스레드 유지 / @Async + 트랜잭션 커밋 후 발송 | @TransactionalEventListener(AFTER_COMMIT) 권장 | 6.3 |
| 배치 실행 | 사내 배치 테이블 유지 / @Scheduled + ShedLock / Spring Batch | 미결 | 9장 |

**cpca/plan ↔ cpia/plan 소스 diff 결과** (방법: `diff -w --strip-trailing-cr <(sed 's/Cpca/Cpia/g;s/cpca/cpia/g;s/CPCA/CPIA/g' cpca/...) cpia/...`)

| 파일 | 차이 | cpca 쪽 위치 | 공통화 시 처리 |
|---|---|---|---|
| Controller | cpca에만 `popup/list.do`·`popup/search.do`·`popup/view.do`(결과보고에서 보고완료 계획 선택, srchSttusCdId=CPW_202_003 고정). cpia는 이 메서드 없음 — 그런데 **RSC CPI_080102_11·12(/cpia/plan/popup/list.do, search.do)는 등록**되어 있어 호출 시 404 | blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanController.java:L61-104 | 도메인 기능 플래그(결과보고 사용 여부) |
| ServiceImpl | 알림 종류 CPW_213(cpca) ↔ CPW_217(cpia), 주석 문구(준법 담당자 ↔ 점검 담당자), cpca에 주석 처리된 결재완료 알림 블록 | CpcaPlanServiceImpl.java:L149, L181-195 | 도메인 설정값 |
| BatchController | cpca는 계획 생성 후 `cpcaTargetUserService.userCreate()`(준법담당자 자동지정) 추가 호출. cpia는 없음 | CpcaPlanBatchController.java:L35-37, L100-102 | 도메인별 후처리 훅 |
| Mapper XML | cpca: JOB_TYPE_CD_ID 컬럼(계획·스냅샷 insert, list/view 조회·조건·정렬), copyAllItem 대상 선정에 `AND A.JOB_TYPE_CD_ID = #{jobTypeCdId}` 8곳, list에 REPORT_AT(결과보고 존재 여부). 채번 접두어 'PGI_'(cpca) ↔ 'PTI_'(cpia). 테이블 접두어 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/plan/CpcaPlanMapper.xml:L7-8, L34-37, L46-48, L113, L116-118, L223-390, L483, L537 | SQL은 도메인별 유지 |
| VO / Service / Mapper.java | 동일(serialVersionUID 외). cpia VO에도 jobTypeCdId 필드가 남아 있으나 SQL에서 쓰지 않음(배치가 'CPW_201_001'을 설정해도 저장 안 됨) | BatchController.java:L58, L86 / Mapper XML:L100-103 | 공통 DTO |

- 결론: cpia/plan은 cpca/plan의 복제본에서 업무구분·결과보고 팝업·담당자 자동지정을 뺀 것이다. 같은 결함도 공유한다: 예) listRptiem의 `TB_CPIA_RPTIEM_TARGET WHERE PLAN_ID = …`(6.2, cpca도 동일 위치), 배치 sdate 길이 결함(9장, cpca 동일), update 시 수행 결과 삭제(15.1). 공통화 여부와 별개로 결함 수정은 양쪽에 동시 적용해야 한다.

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 기준선 | Hikari | PL/SQL 블록 실행 권한 필요 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpia/plan/CpiaPlanMapper.xml | MyBatis | CpiaPlanMapper | 17 | PL/SQL 익명 블록(BEGIN…END;), CONNECT BY PRIOR/START WITH, XMLAGG, ROWNUM, TO_DATE/TO_CHAR, REPLACE, NVL, SYSDATE, 다중 컬럼 IN `(1, col) IN ((1,?),…)` | 블록 SQL은 Java 서비스에서 개별 문장 호출로 분해 검토(드라이버·MyBatis 버전별 블록 실행 확인) | 상 | Mapper XML |

| SQL id | 종류 | 호출 경로 | 테이블 | Oracle 종속 문법 | ${} | 출처 |
|---|---|---|---|---|---|---|
| list | select | list/search (CPI_080102) | TB_CPIA_PLAN, _TARGET, _DEPT, TB_COSY_CODE, TB_COSY_PSN_USER | XMLAGG, ROWNUM, TO_DATE/TO_CHAR | 없음 | Mapper XML:L5-61 |
| view | select | view/modify, **CpiaExcController·CpiaExcMngController(간접: exc는 자체 view)** | TB_CPIA_PLAN, _TARGET | XMLAGG | 없음 | Mapper XML:L63-94 |
| insert | insert (selectKey) | insert.do, batchInsert | TB_CPIA_PLAN | `'PTI_'||MAX+1`, REPLACE, SYSDATE | 없음 | Mapper XML:L96-105 |
| update | update | update.do | TB_CPIA_PLAN | REPLACE, SYSDATE | 없음 | Mapper XML:L107-120 |
| delete | delete | delete.do | TB_CPIA_PLAN | - | 없음 | Mapper XML:L122-125 |
| updateSttus | update | ajaxUpdateSttus(CPI_080104), sanctnAfterCall(미사용) | TB_CPIA_PLAN | - (UPD_DT 미갱신) | 없음 | Mapper XML:L128-132 |
| updatePeriod | update | ajaxUpdatePeriod(CPI_080104) | TB_CPIA_PLAN | REPLACE (UPD_DT 미갱신) | 없음 | Mapper XML:L135-140 |
| insertTarget / deleteTarget | insert/delete | comSavePlan / comDeletePlan | TB_CPIA_PLAN_TARGET | - | 없음 | Mapper XML:L143-154 |
| listDept | select | addViewReference, **CpiaExcMngController.view, CpiaExcController** | TB_CPIA_PLAN_DEPT, TB_COSY_PSN_DEPT, TB_CPIA_TARGET_DEPT(DEL_AT 조건 없음) | - | 없음 | Mapper XML:L157-175 |
| insertDept / deleteDept | insert/delete | comSavePlan / comDeletePlan | TB_CPIA_PLAN_DEPT | - | 없음 | Mapper XML:L177-188 |
| copyAllItem | insert (PL/SQL 블록, INSERT 9문) | comSavePlan (insert·update·batchInsert) | TB_CPIA_PLAN_CHKIEM(_TYPE,_TARGET,_DEPT), TB_CPIA_PLAN_RPTIEM(_DETAIL,_TARGET,_DEPT), TB_CPIA_EXC ← TB_CPIA_CHKIEM*, TB_CPIA_RPTIEM*, TB_CPIA_TARGET_DEPT, TB_COSY_PSN_DEPT_HIST | BEGIN…END, CONNECT BY, UNION 4조건 | 없음 | Mapper XML:L191-390 |
| deleteAllItem | delete (PL/SQL 블록, DELETE 12문) | comDeletePlan (update·delete) | 스냅샷 8개 + **TB_CPIA_EXC, _EXC_CHKIEM, _EXC_RPTIEM, _EXC_RPTIEM_DETAIL(수행 결과)** | BEGIN…END | 없음 | Mapper XML:L393-414 |
| listChkiem | select | addViewReference | TB_CPIA_PLAN_CHKIEM(자기조인), _TARGET, _DEPT | XMLAGG, ROWNUM | 없음 | Mapper XML:L417-453 |
| listRptiem | select | addViewReference | TB_CPIA_PLAN_RPTIEM(자기조인), _DETAIL, _TARGET, _DEPT | XMLAGG, ROWNUM | 없음 | Mapper XML:L456-502 |
| trsmTargetList | select | trsmTargetArr ← sendTrsm, **CpiaExcMngServiceImpl(독촉 알림, srchPage=TS)** | TB_CPIA_EXC, TB_CPIA_TARGET_USER_MNG, TB_CPIA_TARGET_USER, TB_COSY_PSN_USER | 다중 컬럼 IN | 없음 | Mapper XML:L505-524 |

- **${}**: 0건.
- **결함 의심 — listRptiem 대상유형 조건**: `AND A.RPTIEM_ID IN (SELECT DISTINCT RPTIEM_ID FROM TB_CPIA_RPTIEM_TARGET WHERE PLAN_ID = A.PLAN_ID AND TARGET_TY_CD_ID = #{targetTyCdId})` — TB_CPIA_RPTIEM_TARGET에는 PLAN_ID 컬럼이 없음(insertTarget은 RPTIEM_ID, TARGET_TY_CD_ID만 사용, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/rptiem/CpiaRptiemMapper.xml:L285-291). TB_CPIA_PLAN_RPTIEM_TARGET이어야 함. 또 listChkiem은 srchTargetTyCdId, listRptiem은 targetTyCdId로 파라미터명도 다름. view 결과 VO에는 targetTyCdId가 채워지지 않아(view SQL이 SUM 컬럼만 조회) 현재는 조건이 실행되지 않는 잠복 결함 (Mapper XML:L449-451, L498-500). cpca 동일 위치도 같음.
- GenericMapper id 중 duplchk, save 없음 → ajaxDuplChk.do, save.do, ajaxSave.do 실패.
- 삭제 순서: deleteAllItem은 부모(TB_CPIA_PLAN_CHKIEM)를 자식(_TYPE 등)보다 먼저 지움 — FK가 없어서 동작하는 것으로 보임(확인 필요: FK 존재 여부).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception | insert(본체→대상유형→부서→copyAllItem→알림), update(deleteAllItem→재생성→본체→알림), delete, batchInsert 각 1 트랜잭션 | @Transactional | ServiceImpl.java:L24-74 |
| 알림 타이밍 | trsmTargetArr(DB 조회)는 트랜잭션 안, 메일은 Thread.start()로 비동기 → 커밋 전에 발송 시작. 이후 예외로 롤백되면 "등록 안 된 계획" 알림이 나갈 수 있음 | 확정 저장 | 커밋 후 이벤트로 발송 | ServiceImpl.java:L33-36, L47-50, L140-152 |
| 배치 트랜잭션 | BatchController는 Controller 빈이라 AOP 대상 아님. batchInsert(ServiceImpl)만 트랜잭션 | 월 1건 | 배치 Job 트랜잭션 경계 명시 | BatchController.java:L95 |
| 예외 삼킴 | ajaxUpdatePeriod는 메시지로 응답 | | @RestControllerAdvice | Controller.java:L45-53 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID | selectKey `'PTI_'||MAX(숫자부)+1` | TB_CPIA_PLAN | 동시성 안전 채번(배치와 화면 동시 등록 가능), 형식 유지 (Mapper XML:L97-99) |
| 첨부 통합 ID(UNITY_ID) | FileService.comFile이 fileVriablNm 기준 설정 | 파일 공통 테이블 | 파일 API |
| 결재 ID(SANCTN_ID) | 컬럼만 저장, 채번 안 됨(결재 미사용) | TB_CPIA_PLAN | 컬럼 유지, 값 null |
| 날짜 저장 형식 | 화면 'YYYY-MM(-DD)' → REPLACE로 'YYYYMM(DD)' 저장, 조회 시 TO_CHAR로 복원 | | DTO에서 LocalDate/YearMonth 변환 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpia/plan/*")` (Controller.java:L23). 뷰: `tilessub/cpia/plan/CpiaPlan{List|View|Regist}` (GenericController.java:L836-854).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpia/plan/list.do | GET/POST | String(뷰) | CpiaPlanList | 메뉴 진입, Regist 목록 버튼 (CPI_080102) | GET /api/cpia/plans?planYm&from&to&status&targetType&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164, Regist.jsp:L103 |
| 상속 search | /cpia/plan/search.do | GET/POST | String(뷰) | 동일 | List.jsp:L40, View.jsp:L72 | 위와 동일 | 변경 | |
| 상속 view | /cpia/plan/view.do | GET/POST | String(뷰) | CpiaPlanView (+dlist, clist, rlist) | List.jsp:L104, 저장 후 리다이렉트 | GET /api/cpia/plans/{planId} (depts[], checkItems[], reportItems[]) — **현황·수행 화면도 같은 API 사용** | 변경 | GenericController.java:L203-218, Controller.java:L31-37 |
| 상속 regist | /cpia/plan/regist.do | GET/POST | String(뷰) | CpiaPlanRegist | List.jsp:L49, View.jsp:L73 | 제거 | 제거 | |
| 상속 modify | /cpia/plan/modify.do | GET/POST | String(뷰) | CpiaPlanRegist (+dlist, clist, rlist) | View.jsp:L75 (임시저장 상태만 버튼 표시) | 상세 API 재사용 | 제거 | |
| 상속 insert | /cpia/plan/insert.do | POST | Redirect | validateCheck(cpiaPlanVO) → insert(파일·본체·대상·스냅샷, 002면 알림) → view.do | Regist.jsp:L478 | POST /api/cpia/plans (status: DRAFT/CONFIRMED) | 변경 | GenericController.java:L308-332, ServiceImpl.java:L24-39 |
| 상속 update | /cpia/plan/update.do | POST | Redirect | validateCheck → update(전부 삭제·재생성, 002면 알림) → view.do | Regist.jsp:L478 | PUT /api/cpia/plans/{planId} — **임시저장 상태에서만 허용** | 변경 | GenericController.java:L343-367, ServiceImpl.java:L41-54 |
| 상속 delete | /cpia/plan/delete.do | POST | Redirect | comDeletePlan + 부모 delete(파일·결재 경유) → list.do | View.jsp:L76, Regist.jsp:L106 | DELETE /api/cpia/plans/{planId} — 임시저장 상태만 | 변경 | GenericController.java:L407-424, ServiceImpl.java:L56-60 |
| **추가** ajaxUpdatePeriod | /cpia/plan/ajaxUpdatePeriod.do | POST | jsonView | {resultCd, message} | **CPI_080104** CpiaExcMngView.jsp:L186 | PATCH /api/cpia/plans/{planId}/period | 변경 | Controller.java:L39-57 |
| 상속 ajaxUpdateSttus | /cpia/plan/ajaxUpdateSttus.do | POST | jsonView | {resultCd, message} | **CPI_080104** CpiaExcMngView.jsp:L202 (보고완료 CPW_202_003) | POST /api/cpia/plans/{planId}/complete (상태 전이 규칙 서버 검증) | 변경 | GenericController.java:L642-659 |

- include 조각: IncCpiaPlanView.jsp(pvo, dlist 사용)는 Controller URL이 아니라 CpiaExcMngView.jsp:L12, CpiaExcRegist.jsp:L70, CpiaExcView.jsp:L64에서 정적 include → React 공통 "계획 요약" 컴포넌트로 전환.

**(B) 상속·선언으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do, ajaxView.do | 목록/상세 | 동작함 | 제거 |
| ajaxInsert.do, ajaxUpdate.do | 입력/수정 | 동작(스냅샷·알림 포함, 화면 확인 절차 없이) | 제거 |
| updateSttus.do | 상태 변경(Redirect) | 동작, 권한 미등록 | 제거 |
| ajaxDelete.do | 삭제 | 동작(수행 결과 포함 삭제), 권한 미등록 | 제거, 즉시 차단 권장 |
| save.do, ajaxSave.do, ajaxDuplChk.do | - | XML id 없음 → 실패 | 제거 |
| exceldown.do, exceldownJxls.do, exceldownJsp.do | 엑셀 | 오버라이드 없음, 화면 버튼 없음 | 제거 |
| popup/list.do, popup/search.do | (RSC만 등록) | CPI_080102_11·12 등록, Controller 매핑 없음(cpca에만 존재) → 404 | 권한 데이터 정리 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpia/plan/{동작}.do | /api/cpia/plans (상태 전이는 하위 리소스 /period, /complete) |
| 요청 파라미터 | VO + 세션, 체크박스·hidden 배열(targetTyCdIdArr, deptIdArr) | JSON DTO |
| 상태 전이 | 화면이 sttusCdId 값을 직접 보냄 | 서버가 전이 규칙(임시→확정→보고완료) 검증 |
| 페이징 | PageBounds | page, size |
| 날짜 | 문자열 + REPLACE | ISO 날짜 |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로깅·메뉴ID·SysLog | *.do | AOP | dispatcher-servlet.xml:L40 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 모든 필드 바인딩(sttusCdId, unityId, sanctnId, suserId 포함) | 이 Controller (BatchController에도 무의미하게 선언) | DTO 제한 | Controller.java:L59-64, BatchController.java:L101-106 |
| @SessionAttributes | 세션 | VO 보관 | 이 Controller | 제거 | Controller.java:L24 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Generic try/catch | 저장 실패 시 Flash 메시지 + view.do 리다이렉트 | ProblemDetail |
| ajaxUpdatePeriod | BindingResult를 받지만 검증 호출 없음 | Bean Validation(@Valid) |
| 배치 | 기준정보 없으면 LOG.error 후 return(실패로 기록 안 됨) | Job 실패 상태 기록 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | /file/fileUpload.do include(fileVriablNm=unityId) → FileService.comFile(request, entity, "S") | 공통 파일 정책(확인 필요) | 파일 API 선업로드 + unityId 전달 |
| 첨부 조회 | /file/fileList.do (View, IncCpiaPlanView) | | 파일 API |
| 엑셀 | 해당 없음 (exceldown 오버라이드·버튼 없음) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 |
| 세션 상태 | @SessionAttributes 제거 |
| 공통 컴포넌트 | 계획 요약(IncCpiaPlanView)을 현황·수행 화면과 공유하는 React 컴포넌트로 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 | context-security.xml |
| URL 권한 등록 (CPI_080102) | TB_COSY_RSC CPI_080102_01~12: list, search, view, regist, modify, insert, update, delete, ajaxUpdateSttus, ajaxUpdatePeriod, popup/list, popup/search. MENU_RSC CPI_080102 → 01~10 (11·12는 메뉴 미연결) | REST 권한 재매핑 | MENU SQL:L643-654, L2024-2033 |
| URL 권한 등록 (CPI_080104) | MENU_RSC CPI_080104 → **CPI_080102_10(ajaxUpdatePeriod)만** 연결. ajaxUpdateSttus(CPI_080102_09)는 미연결 → CPI_080104만 가진 역할이 있다면 보고완료 실패. 현재 CPI_ 역할(ADMIN·MANAGE·CNFIT·INFPT)은 두 메뉴를 다 가져 동작 | TO-BE에서 현황 메뉴 권한에 /complete, /period 명시 | MENU SQL:L2043-2050, L3112-3123 |
| **미등록 URL** | ajaxDelete.do, ajaxUpdate.do, ajaxInsert.do, updateSttus.do, ajaxListAll.do 등 → 권한 검사 대상 밖(확인 필요: 미매칭 URL 정책) | 기본 거부 | context-security.xml:L106-133 |
| **화면 제어만 있는 검증** | ① 확정·보고완료 계획의 수정·삭제 차단이 View.jsp 버튼 숨김(calBtn)뿐 — update.do/delete.do 직접 호출 시 **수행 결과(TB_CPIA_EXC*)까지 삭제** ② 대상유형·대상부서 최소 1개 선택은 JS만 검사(서버는 둘 다 없으면 스냅샷 0건 계획 생성) ③ ajaxUpdateSttus는 어떤 상태값이든 저장 ④ ajaxUpdatePeriod 기간 역전 검사는 JS만 | 서버 상태 전이·필수 검증 | CpiaPlanView.jsp:L74-77, CpiaPlanVO.java:L64-69, CpiaPlanRegist.jsp:L452-456, CpiaExcMngView.jsp:L176-178, Mapper XML:L407-411 |
| 세션 사용자 | suserId → RGS/UPD_USER_ID. updateSttus·updatePeriod는 UPD_USER_ID 미갱신 → 누가 기간·상태를 바꿨는지 남지 않음 | 감사 필드 갱신 | Mapper XML:L128-140 |
| 사용자 ID 위조 | DISALLOWED_FIELDS 빈 배열 → suserId·sttusCdId·unityId 바인딩 가능(확인 필요: 바인딩 순서) | DTO 제외 | Controller.java:L59-64, CommonVO.java:L581-583 |
| 데이터 권한 | 없음 | 요건 확인 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: ${} 0건
- [ ] XSS: planSj/planCn HTMLTagFilter 의존, 알림 메일 본문에 제목 포함 여부 확인 필요(changeMap은 현재 null)
- [ ] CSRF: GET 허용
- [ ] 상태 전이 서버 검증 부재 (8.1)
- [ ] 미등록 URL 권한 우회
- [ ] 첨부 업로드 확장자·경로 검증 — 공통 FileService 소관(확인 필요)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 정보보호점검 정기 월별 점검계획 생성 (CPW_00002) | 사내 배치 테이블 TB_COSY_BATCH → Bean `cpiaPlanBatchController.execute(Map imap)` | JOB_CYCLE_CD_ID=COM_055_005 (주기 의미 확인 필요), USE_AT='N'(현재 미사용) | ① 계획기준(cpia/planstdr) 조회(기준년월 포함, USE_AT=Y) ② 대상유형 조회 ③ 상태 CPW_202_002(확정)로 계획 insert → 스냅샷·수행부서 생성 → 점검담당자 알림 | TB_CPIA_PLAN_STDR(조회), TB_CPIA_PLAN*, TB_CPIA_EXC | 기준정보·대상유형 없으면 LOG.error 후 정상 종료. 중복 실행 방지 없음(같은 월 계획 중복 생성 가능) | @Scheduled + ShedLock 또는 Spring Batch, 월별 중복 체크 | INSERT_CPSOL_BASIS.sql:L443, BatchController.java:L34-98 |

- **결함 의심 — 기준년월 길이**: imap의 sdate가 비면 `DateUtil.getNow("yyyyMMdd")`(8자리)를 쓰고 6자리로 자르지 않는다(값이 있으면 substring(0,6)). 배치 등록의 JOB_PARAM이 NULL이므로 정기 실행 시 8자리 → ① 계획기준 조회 `REPLACE(#{srchPlanStdrYm}) BETWEEN PLAN_STDR_BGNYM AND PLAN_STDR_ENDYM` 비교가 문자열 길이 차이로 종료월에 실패 ② planYm 8자리·planBgnde 10자리('yyyyMMdd'+'01') 저장 시도. 출처: BatchController.java:L36-42, L59-61, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/planstdr/CpiaPlanStdrMapper.xml:L39-41. 사내 배치 실행기가 sdate를 넣어 주는지 확인 필요. cpca 배치도 동일(CpcaPlanBatchController.java:L42-46).
- 배치는 로그인 세션이 없어 RGS_USER_ID(suserId) 값이 비거나 기본값 — 확인 필요.
- 배치가 설정하는 jobTypeCdId('CPW_201_001')는 cpia SQL에 컬럼이 없어 무시됨(BatchController.java:L58, L86).

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 계획 확정 알림 메일 | 사내 메일(SMTP) | 송신 | javax.mail/commons-email (TrsmUtil → TrsmEmail) | 확정(CPW_202_002) insert·update·batchInsert 시 TRSM_KND CPW_217, 수신자=수행부서 지정 점검담당자(trsmTargetList) | 이벤트 | spring-boot-starter-mail + @Async, 커밋 후 발송, 발송 로그(TrsmLogService) 유지 | ServiceImpl.java:L140-152, TrsmUtil.java:L43, L68, L103, INSERT_CPSOL_BASIS.sql:L202, L342 |
| 결재(사내 결재 모듈 com.tyli.cpms.cosy.sanctn) | 사내 | - | - | **미사용**: insert의 getSanctnId·comSanctn은 주석, update·delete는 부모가 호출하지만 sanctnVriablNm 파라미터를 보내는 화면이 없어 no-op. sanctnAfterCall 오버라이드는 결재 종류 등록이 없어 호출되지 않음(DATABASE 검색 결과 0건) | - | 결재 호출·콜백 제거. 향후 결재 도입 시 상태 코드 체계(CPW_202 vs COM_024) 재설계 | ServiceImpl.java:L27, L30, L155-186, SanctnServiceImpl.java:L73-74, L104-109 |
| 독촉 알림(간접) | 사내 메일 | 송신 | 동일 | CpiaExcMngServiceImpl이 trsmTargetArr(srchPage=TS, deptIdArr)로 미제출 부서 담당자 조회 | 수동 | 같은 수신자 조회 서비스 공유 | CpiaExcMngServiceImpl.java:L46, Mapper XML:L517-523 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | SLF4J(배치 시작·종료·오류), StringUtil.exceptionMsg | SLF4J 유지 |
| 배치 모니터링 | 로그만 | Job 실행 이력·실패 알림 |
| 알림 이력 | TrsmLogService(DB) | 유지 |
| 감사 | 상태·기간 변경 시 UPD 정보 미기록 | 변경 이력 기록 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 시스템 공통 | |
| 다중 서버 배치 | 사내 배치 실행기(확인 필요) | ShedLock 등 중복 실행 방지 | 9장 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | copyAllItem(CONNECT BY + UNION 4조건 ×2 + 수행부서) 저장 시간 | AS-IS 이하 | 운영 규모 데이터로 측정 |
| NF-002 | 신뢰성 | 확정 알림은 저장 성공 시에만 1회 발송 | 중복·유령 발송 0건 | 롤백 시나리오 테스트 |
| NF-003 | 데이터 보존 | 수행 결과가 있는 계획은 수정·삭제로 결과가 지워지지 않아야 함 | 0건 유실 | 15.1 RSK-001 시나리오 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | insert/update/delete/batchInsert, copyAllItem·deleteAllItem 분해 후 각 문장 | 스냅샷 건수·값 AS-IS 일치 |
| SQL 결과 비교 | 같은 기준정보로 AS-IS·TO-BE 계획 생성 후 TB_CPIA_PLAN_* / TB_CPIA_EXC 비교 | 100% 일치 |
| 공유 회귀 | 계획 확정 → CPS_080103 수행 목록 노출·제출 → CPI_080104 기간 연장·보고완료 → 수행 화면 제출 불가 확인 | 시나리오 통과 |
| 배치 | sdate 유무 두 경우, 기준정보 없음, 같은 월 재실행 | 기대 동작 |
| 알림 | 확정 저장, 롤백, 수신자 0명 | 1회/0회 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | 상속을 제거하고 실사용 URL 10개만 REST로 제공한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | 결재 호출·sanctnAfterCall(미사용)을 제거한다 | 5.1, 10 | TC-EGV-002 | |
| REQ-EGV-003 | cpca/plan과 공통 계획 서비스 + 도메인 설정(알림 종류, 결과보고 팝업, 담당자 자동지정 훅, 업무구분)으로 통합을 검토한다 | 5.3 | TC-EGV-003 | |
| REQ-DAT-001 | SQL 17개 이관, PL/SQL 블록 2개는 문장 단위로 분해하거나 실행 가능 여부를 검증한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 'PTI_n' 형식 유지한 동시성 안전 채번 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | listRptiem 대상유형 조건의 테이블(TB_CPIA_PLAN_RPTIEM_TARGET)·파라미터명(srchTargetTyCdId) 결함을 수정한다 (cpca 동시) | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 확정 알림은 트랜잭션 커밋 후 발송한다 | 6.3, 10 | TC-DAT-004 | |
| REQ-DAT-005 | 계획 수정 시 수행 결과(TB_CPIA_EXC*)를 삭제하지 않도록 상태 조건을 서버에 둔다 | 6.2, 8.1 | TC-DAT-005 | |
| REQ-WEB-001 | 계획 상세 API(계획·대상부서·점검항목·보고항목)를 계획관리·현황·수행 **메뉴 공통**으로 설계한다 | 공유 현황 분기표, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 현황 메뉴용 상태 변경을 범용 updateSttus 대신 전이 규칙이 있는 /complete, /period API로 제공한다 | 7.1, 8.1 | TC-WEB-002 | |
| REQ-WEB-003 | 실패·미사용 URL과 매핑 없는 RSC(popup/list, popup/search)를 정리한다 | 7.1(B) | TC-WEB-003 | |
| REQ-WEB-004 | IncCpiaPlanView 조각을 React 공통 계획 요약 컴포넌트로 전환한다 | 7.1, 7.6 | TC-WEB-004 | |
| REQ-SEC-001 | 메뉴별 권한 분리: 계획 CRUD는 CPI_080102, 기간·보고완료는 CPI_080104 권한으로 명시 매핑하고 미등록 URL은 기본 거부 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 확정·보고완료 계획 수정·삭제 금지, 대상 최소 1개, 기간 역전 금지를 서버에서 검증한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록·수정자와 상태·기간 변경자를 인증 정보로 기록한다 | 8.1 | TC-SEC-003 | |
| REQ-BAT-001 | 월별 계획 생성 배치를 TO-BE 스케줄러로 이관하고 sdate 길이 결함·같은 월 중복 생성을 방지한다 | 9 | TC-BAT-001 | |
| REQ-INT-001 | 알림 메일을 jakarta.mail 기반 공통 알림 서비스로 전환하고 TRSM_KND CPW_217 양식·발송 로그를 유지한다 | 10 | TC-INT-001 | |
| REQ-NF-001 | 계획 저장 성능 AS-IS 이하 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향(수행 결과 유실)** — 계획관리 update는 deleteAllItem으로 TB_CPIA_EXC*(현업 수행 결과)까지 지운 뒤 다시 만든다. 계획관리 화면 요구로 "확정 후 수정 허용"을 넣거나 update.do를 직접 호출하면 수행(CPS_080103)·현황(CPI_080104) 데이터가 사라짐 | 상 | 중 | REQ-DAT-005, REQ-SEC-002 | |
| RSK-002 | **공유로 인한 변경 영향(Service·VO 공유)** — listDept/view/trsmTargetArr를 계획관리 화면 기준으로 바꾸면 CpiaExcMngController(현황)·CpiaExcController(수행)·CpiaExcMngServiceImpl(독촉 알림)이 함께 바뀜. CpiaPlanVO 필드 변경은 CpiaExcVO·CpiaExcMngVO 상속으로 전파 | 상 | 중 | 공용 메서드 목록 고정, exc 쪽 회귀 테스트 필수 | |
| RSK-003 | **공유로 인한 변경 영향(상태·기간)** — 현황 메뉴가 상태·기간을 범용 URL로 바꾸고, 수행 목록이 그 값으로 제출 가능 여부를 계산. 상태 코드·기간 형식 변경 시 세 메뉴 동시 영향 | 중 | 중 | 상태 전이 서비스 단일화 | |
| RSK-004 | **공유로 인한 변경 영향(미리보기 vs 스냅샷)** — 계획 화면 미리보기는 CpiaChkiem/CpiaRptiem list SQL, 실제 저장은 copyAllItem SQL로 조건이 이중 구현. 한쪽만 바꾸면 화면과 저장 결과 불일치 | 중 | 중 | 조건 단일화 (CpiaChkiem RSK-001과 동일) | |
| RSK-005 | 알림 스레드가 커밋 전 발송 → 롤백 시 잘못된 알림 | 중 | 하 | REQ-DAT-004 | |
| RSK-006 | 배치 sdate 결함·중복 실행으로 잘못된 계획 생성(현재 USE_AT='N'이나 활성화 시) | 중 | 중 | REQ-BAT-001 | |
| RSK-007 | PL/SQL 익명 블록이 TO-BE 드라이버·MyBatis 설정에서 동작하지 않거나 부분 실패 원인 파악 어려움 | 중 | 하 | 문장 분해 | |
| RSK-008 | cpca/plan과 복제 관계 — 한쪽 결함 수정 누락 | 중 | 상 | 5.3 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | cpca/plan과 공통화 방식 | 5.3 | 아키텍트·업무 담당 | | 미결 | |
| 2 | 확정 후 계획 수정 허용 여부와 수행 결과 보존 규칙 | 8.1, 15.1 | 업무 담당 | | 미결 | |
| 3 | 배치 활성화 여부, 사내 배치 실행기의 sdate 전달 방식, 실행 주기 코드(COM_055_005) 의미 | 9 | 운영 담당 | | 미결 | |
| 4 | RSC CPI_080102_11·12(/cpia/plan/popup/*)의 의도 — 정보보호 결과보고 기능이 계획되었는지 | 7.1(B) | 업무 담당 | | 미결 | |
| 5 | TB_CPIA_PLAN_* 테이블 FK 존재 여부(삭제 순서) | 6.2 | DBA | | 미결 | |
| 6 | 배치 실행 시 RGS_USER_ID 기록 값 | 9 | 개발 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController + @SessionAttributes | @RestController |
| GenericServiceImpl(파일·결재 경유) | @Service + @Transactional, 파일만 명시 연계 |
| PL/SQL 익명 블록(copyAllItem, deleteAllItem) | 서비스에서 개별 Mapper 문장 순차 호출 |
| TrsmUtil extends Thread + getBean | 알림 서비스 @Async + @TransactionalEventListener |
| javax.mail / commons-email | jakarta.mail (spring-boot-starter-mail) |
| TB_COSY_BATCH + Bean명 실행 | @Scheduled + ShedLock 또는 Spring Batch |
| 범용 ajaxUpdateSttus | 상태 전이 API |
| commons-validator(CpiaPlan.xml) | Bean Validation (YearMonth, LocalDate, @Size) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] 상속(GenericController/GenericServiceImpl), sanctnAfterCall 오버라이드 — 5.1
- [x] ${} 0건, CONNECT BY·PL/SQL 블록·XMLAGG — 6.2
- [x] 채번 MAX+1 — 6.4
- [x] 메일(javax.mail) — 10
- [x] 배치 Bean(cpiaPlanBatchController) — 9
- [x] @SessionAttributes, DISALLOWED_FIELDS 빈 배열 — 7.3
- [x] cpca/plan diff — 5.3

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 공통화·상태 전이 규칙·수행 결과 보존 규칙 결정(15.2-1, 2)
2. DTO(계획, 계획 상세 묶음, 기간 변경, 보고완료) — CpiaExcVO 상속 분리
3. Mapper 이관, PL/SQL 블록 분해 + 결과 비교
4. 알림 서비스·배치 이관
5. REST API + 메뉴별 권한 매핑
6. CPI_080102 → CPS_080103 → CPI_080104 전체 흐름 회귀 테스트
