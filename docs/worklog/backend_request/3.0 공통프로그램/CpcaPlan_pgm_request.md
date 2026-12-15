# CpcaPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.19. `CpcaPlanController`(`/cpca/plan/*`)는 내부통제 점검 > 내부통제 자율점검의 관리부서 메뉴 3개에서 쓰입니다. CPW_010202는 이 Controller로 들어오는 진입 화면, CPW_010203(검토관리)은 계획의 **제출기간 연장·보고완료 상태 변경 AJAX**를 호출하고 계획정보 JSP를 include, CPW_010204(결과보고)는 **계획 선택 팝업·계획 상세 팝업**을 호출합니다. 매핑서 목록에는 없지만 현업 메뉴 CPS_010201(자율점검 수행)도 CpcaPlanService를 서비스 수준에서 호출하고 같은 include JSP를 씁니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010202 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 계획관리 | 관리부서 CPW (MENU_TY_CD_ID=COM_005_002) | 진입 | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/plan/CpcaPlanList.jsp:L45, L54, L112 / CpcaPlanView.jsp:L76-80 / CpcaPlanRegist.jsp:L109-112, L500 |
| CPW_010203 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 검토관리 | 관리부서 CPW | 호출(AJAX) + include | /cpca/plan/ajaxUpdatePeriod.do, /cpca/plan/ajaxUpdateSttus.do (+ IncCpcaPlanView.jsp include) | blueit/cpms/WebContent/WEB-INF/jsp/cpca/exc/CpcaExcMngView.jsp:L12, L214, L230 / 서비스: blueit/cpms/src/main/java/com/tyli/cpms/cpca/exc/CpcaExcMngController.java:L39, L51, blueit/cpms/src/main/java/com/tyli/cpms/cpca/exc/CpcaExcMngServiceImpl.java:L29, L67 |
| CPW_010204 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | 관리부서 CPW | 팝업 | /cpca/plan/popup/list.do, /cpca/plan/popup/search.do, /cpca/plan/popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/report/CpcaReportRegist.jsp:L156 / CpcaReportView.jsp:L90 / cpca/plan/CpcaPlanPopupList.jsp:L34, L87-88 / CpcaPlanPopupView.jsp:L8 |
| (참고) CPS_010201 | 내부통제 점검 > 자율점검 수행 (현업) | 현업 CPS | include + 서비스 직접 호출 (URL 호출 없음) | - | blueit/cpms/WebContent/WEB-INF/jsp/cpca/exc/CpcaExcRegist.jsp:L69, CpcaExcView.jsp:L78 / 서비스: blueit/cpms/src/main/java/com/tyli/cpms/cpca/exc/CpcaExcController.java:L29, L43-44 |

- **메뉴 정의**: CPW_010000 내부통제 점검 > CPW_010200 내부통제 자율점검 > CPW_010202 계획관리 / CPW_010203 검토관리 / CPW_010204 결과보고 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22, L32, L34-36). 세 메뉴 모두 관리부서(COM_005_002)이므로 권한 데이터상 ROLE_ADMIN·ROLE_MANAGE(·ROLE_CNFIT)만 접근(INSERT_CPSOL_MENU.sql:L3112-3115).
- **권한 자원 공유**: 이 Controller URL 자원(CPW_010202_01~12, INSERT_CPSOL_MENU.sql:L404-415) 중 `_10`(ajaxUpdatePeriod)은 CPW_010203 메뉴에도, `_11`·`_12`(popup/list, popup/search)는 CPW_010204 메뉴에도 매핑됨(INSERT_CPSOL_MENU.sql:L1800, L1810-1811). `_09`(ajaxUpdateSttus)는 **CPW_010202에만** 매핑되어 있는데 실제 호출은 CPW_010203 화면에서 함(INSERT_CPSOL_MENU.sql:L1784, CpcaExcMngView.jsp:L230). `popup/view.do`는 자원 미등록.
- **VO 상속 공유**: CpcaExcVO(수행)·CpcaExcMngVO(검토, CpcaExcVO 상속)·CpcaReportVO(결과보고)가 모두 CpcaPlanVO를 상속(blueit/cpms/src/main/java/com/tyli/cpms/cpca/exc/CpcaExcVO.java:L5, CpcaExcMngVO.java:L3, blueit/cpms/src/main/java/com/tyli/cpms/cpca/report/CpcaReportVO.java:L5).
- **배치 공유**: 같은 패키지의 CpcaPlanBatchController(월별 정기 계획 자동 생성)가 CpcaPlanService.batchInsert를 호출. TB_COSY_BATCH 기본 데이터 CPW_00001, USE_AT='N'(blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L441). 9장 참조.
- **이름이 비슷한 별개 프로그램**: cpca/planstdr(정기계획 기준, CPW_010201), cpca/targetdept·targetuser·chkiem·rptiem·exc·report는 별개 프로그램이며 의존 관계만 기록.

### 메뉴별 동작 분기

| 분기 조건 | 사용 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|
| URL 경로 popup/* | CPW_010204 | popupList는 `srchSttusCdId`를 **CPW_202_003(완료)로 강제**한 뒤 같은 list SQL 실행 → 보고완료된 계획만 선택 가능. 진입 목록(CPW_010202)은 사용자가 고른 상태로 조회 | CpcaPlanController.java:L63-84 |
| ajaxUpdateSttus의 sttusCdId | CPW_010203 | 검토관리 "보고완료"에서 sttusCdId=CPW_202_003을 보내 계획 상태를 완료로 변경 → 이 값이 CPW_010204 팝업의 노출 조건이 됨 (메뉴 간 상태값으로 연결) | CpcaExcMngView.jsp:L229-230, GenericController.java:L642-659 |
| 저장 버튼 sttusCdId | CPW_010202 | 임시저장 CPW_202_001 / 확정 CPW_202_002(제출중). 확정이면 준법담당자에게 알림(CPW_213) 발송 | CpcaPlanRegist.jsp:L110-111, L451-453 / CpcaPlanServiceImpl.java:L32-36, L47-51 |
| 뷰 모델 이름 | CPW_010202 view.do / CPW_010204 popup/view.do / CPW_010203·CPS_010201 include | view.do는 `cpcaPlanVO`, popup/view.do와 include JSP는 `pvo`·`dlist`를 씀. include JSP(IncCpcaPlanView.jsp)는 `pvo`·`dlist`를 요구하므로 CpcaExcMngController·CpcaExcController가 CpcaPlanService.view/listDept로 직접 채움 | CpcaPlanController.java:L86-103 / IncCpcaPlanView.jsp:L14-66 / CpcaExcController.java:L43-44 / CpcaExcMngController.java:L51, L59 |
| jobTypeCdId (업무유형 CPW_201) | CPW_010202 (+ 배치) | 항목 복사(copyAllItem)·점검/보고항목 조회가 업무유형별로 필터. 배치는 CPW_201_001(자율점검) 고정 | CpcaPlanMapper.xml:L223, L483, L537 / CpcaPlanBatchController.java:L62 |
| srchPage="TS" + deptIdArr | CPW_010203 (독촉 알림) | trsmTargetList가 지정 부서 담당자만 반환 | CpcaPlanMapper.xml:L557-563, CpcaExcMngServiceImpl.java:L64-71 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 표 안에서 반복되면 파일명만 씀 |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 |
| 난이도 | 상 · 중 · 하 |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcaPlanController (사용 메뉴 3개) / 프로그램: CpcaPlan (CpcaPlanController, CpcaPlanService, CpcaPlanServiceImpl, CpcaPlanMapper, CpcaPlanVO, CpcaPlanMapper.xml; 같은 패키지 CpcaPlanBatchController 포함) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 6개(List, View, Regist, PopupList, PopupView, IncCpcaPlanView) + 타 메뉴 JSP 5개(CpcaExcMngView, CpcaExcRegist, CpcaExcView, CpcaReportRegist, CpcaReportView)의 호출·include는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcaPlanController(112줄), CpcaPlanBatchController(115줄), CpcaPlanService(29줄), CpcaPlanServiceImpl(203줄), CpcaPlanMapper(36줄), CpcaPlanVO(407줄), CpcaPlanMapper.xml(565줄, SQL 17개 + selectKey 1개), validator/cpca/plan/CpcaPlan.xml |
| 제외 범위 | CpcaExc·CpcaExcMng·CpcaReport·CpcaPlanStdr·CpcaTargetDept·CpcaTargetUser·CpcaChkiem·CpcaRptiem은 별개 프로그램(의존만 기록). 공통 베이스, 첨부파일, 알림(TrsmUtil), 배치 실행기(BatchServiceImpl)는 공통 문서 소관 |
| 전환 원칙 | 계획 등록 시 대상유형·대상부서 기준으로 점검항목·보고항목·수행부서를 계획에 스냅샷 복사하는 업무 로직 유지 / eGov 의존 제거 / 타 메뉴용 기능(기간 연장, 상태 변경, 선택 팝업, 상세)은 메뉴 공통 API로 |
| 전제 조건 | DB 스키마(TB_CPCA_PLAN 외 PLAN_* 9개, TB_CPCA_EXC 외 EXC_* 3개)·상태 코드(CPW_202) 변경 없음 |
| 제약 사항 | 계획 상태값(CPW_202_003)과 VO 필드를 검토관리·결과보고·수행 프로그램이 공유 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 공통 정의 |
| 자율점검 계획(PLAN) | 월(PLAN_YM) 단위 점검 계획. 업무유형 JOB_TYPE_CD_ID(CPW_201, 예: CPW_201_001 자율점검) |
| 계획 상태(CPW_202) | 작성(001)·제출중(002)·완료(003) (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L1050-1052) |
| 대상유형(TARGET_TY_CD_ID, CPW_030) | 점검 대상 부서 유형. TB_CPCA_TARGET_DEPT에 부서별 지정 |
| 항목 스냅샷 | 계획 등록 시 기준 점검항목(TB_CPCA_CHKIEM)·보고항목(TB_CPCA_RPTIEM)을 TB_CPCA_PLAN_CHKIEM/RPTIEM 등에 복사 |
| 수행부서(TB_CPCA_EXC) | 계획별로 점검을 수행할 부서. 현업이 여기에 점검 결과를 제출(CpcaExc) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | CpcaPlanController.java:L5, CpcaPlanServiceImpl.java:L5, CpcaPlanBatchController.java:L7(javax.annotation.Resource) |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 배치 | TB_COSY_BATCH + Quartz 기반 사내 배치(BatchServiceImpl, 리플렉션) | @Scheduled 또는 Spring Batch / Quartz Starter | 변경 | 9장 |
| 알림 | TrsmUtil extends Thread (요청 스레드에서 새 스레드 시작) | @Async / 메시지 큐 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | CONNECT BY 등 Oracle 전용 문법 다수 |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, WAS 세션 60분 (공통 기준선) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpcaPlanVO.class)` (CpcaPlanController.java:L26). popupList가 세션 VO의 srchSttusCdId를 CPW_202_003으로 바꿔 둠 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpca.plan | 자율점검 계획 + 월별 자동생성 배치 | 6 (Controller, BatchController, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/ |
| com.tyli.cpms.cpca.exc / report | 수행·검토·결과보고 (별개) | - | CpcaPlanService·CpcaPlanVO 의존 |
| com.tyli.cpms.cpca.planstdr / targetuser | 정기계획 기준·준법담당자 (별개) | - | 배치가 호출 |
| sqlmap/mappers/oracle/cpca/plan | MyBatis XML | 1 | CpcaPlanMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 6개 / 902줄 | Controller 112, BatchController 115, Service 29, ServiceImpl 203, Mapper 36, VO 407 |
| Controller 수 / URL 수 | 1(+배치 Bean 1) / 추가 4개(ajaxUpdatePeriod, popup/list, popup/search, popup/view) + addViewReference 오버라이드 + 상속 URL 28개 | 화면 실사용 URL 13개 |
| SQL Mapper XML / SQL 문 수 | 1 / 17 (select 6, insert 4, update 3, delete 4) + selectKey 1. PL/SQL 블록 2개(copyAllItem: INSERT…SELECT 9문, deleteAllItem: DELETE 12문) | |
| JSP 수 | 6 + 타 메뉴 5 | |
| 배치 Job 수 | 1 (CPW_00001, 기본 USE_AT='N') | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpcaPlanController.java:L21-22 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpcaPlanMapper.java:L9-10 |
| 3 | mybatis-paginator | 미확인 | 페이징 | 자체 페이징 | - | 대체 | CpcaPlanController.java:L73-74 |
| 4 | org.slf4j | 미확인 | 배치 로그 | Boot 기본 SLF4J | Boot 관리 | 유지 | CpcaPlanBatchController.java:L9-10, L27 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpca/plan/CpcaPlan.xml |
| 6 | Quartz (배치 실행기 경유) | 미확인 | 배치 스케줄 | Spring 스케줄러/Quartz Starter | Boot 관리 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/batch/BatchServiceImpl.java:L143-147 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | 직접 페이징 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 직접 import 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | | UTF-8 / XSS 치환(계획 제목·내용) | Boot 기본 / React 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, *Impl.* | insert/update/delete/batchInsert의 다중 DML | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | sqlRolesAndUrl | URL 권한 | SecurityFilterChain | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-134 |
| dispatcher-servlet.xml | Tiles, jsonView, CustomInterceptor | 뷰·AJAX 응답 | 제거 / JSON | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L96, L118 |
| (배치) TB_COSY_BATCH 데이터 | BATCH_ID=CPW_00001, JOB_METHOD_CD_ID=COM_052_003(BeanName), JOB_EXECUT=cpcaPlanBatchController | 월별 자동 계획 생성 | application.yml 스케줄 또는 배치 메타 이관 | 변경 | INSERT_CPSOL_BASIS.sql:L439-441 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ca.plan.stitle | 자율점검 계획 | popup/view 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1532 |
| message-common.properties | cpw.ca.plan.popup.info | 자율점검 계획선택 | popup/list 제목 | messages.properties | message-common.properties:L1533 |
| TB_COSY_TRSM_KND / 템플릿 | CPW_213 | "[알림]준법 자율점검 계획 등록" → 연결 메뉴 CPS_010201 | 확정 시 알림 | 알림 템플릿 데이터 유지 | INSERT_CPSOL_BASIS.sql:L197, L334 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcaPlanVO, CpcaPlanService> | 상속 | CpcaPlanController.java:L27 | 상속 URL 28개(화면 사용: list/search/view/regist/modify/insert/update/delete/ajaxUpdateSttus) + addViewReference 오버라이드 | 상속 제거, 실사용 API 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpcaPlanServiceImpl.java:L18 | super.update/delete가 첨부·결재(comSanctn) 호출 | 조합으로 대체 | 중 |
| GenericMapper + egov @Mapper | 상속 | CpcaPlanMapper.java:L12-13 | 스캔. deleteTarget/deleteDept/deleteAllItem은 String planId를 Object로 전달 | MyBatis @Mapper, 파라미터 타입 명시 | 하 |
| EgovMap | 반환·파라미터 | CpcaPlanService.java:L13-19, CpcaPlanServiceImpl.java:L80-92, L123-129 / CpcaPlanBatchController.java:L58, L83 | 목록·항목·알림대상, insertTarget/insertDept 파라미터, 배치 기준정보 | DTO | 중 |
| EgovMessageSource | 주입(부모) | CpcaPlanController.java:L46, L50, L82, L101 | 메시지·팝업 제목 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpcaPlanController.java:L51-55, L76-80, L95-99 / CpcaPlanServiceImpl.java:L196-200 | 삼킴/재포장 | 업무 예외 | 하 |
| PageBounds/PageList | 사용 | CpcaPlanController.java:L73-74 | 팝업 페이징 | 페이징 DTO | 하 |
| EgovUserDetailsHelper | 간접 | CommonVO.suserId (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126) | RGS/UPD_USER_ID. **배치 실행 시 인증 정보 없음 → 빈 값 저장으로 보임(확인 필요)** | 서버 주입, 배치는 시스템 사용자 ID | 중 |
| ComDefaultBeanValidator | 부모 | GenericController.java:L997-1012 | insert/update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 fileUpload.do, 상세 fileList.do, insert에서 comFile "S" 직접 호출 | 공통 파일 API | CpcaPlanRegist.jsp:L99-100, CpcaPlanView.jsp:L67-68, CpcaPlanServiceImpl.java:L26 |
| 결재 | com.tyli.cpms.cosy.sanctn | Y | insert에서는 주석 처리(L27, L30). update/delete는 부모를 통해 호출되나 화면에 결재선 include가 없어 sanctnVriablNm 미전달 → 실제 동작 없음 | 결재 연동 제거 (사용 안 함) | CpcaPlanServiceImpl.java:L27-30, SanctnServiceImpl.java:L74-76 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil | Y | 확정 시 CPW_213 | 공통 알림 서비스 | CpcaPlanServiceImpl.java:L140-152 |
| 배치 | com.tyli.cpms.cosy.batch | Y | CpcaPlanBatchController.execute | 9장 | BatchServiceImpl.java:L143-147 |
| 공통코드 | ct:comm (CPW_201, CPW_030, CPW_202) | Y | 업무유형·대상유형·상태 | 공통코드 API | CpcaPlanRegist.jsp:L25, L49, CpcaPlanList.jsp:L24 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ①②③ | 미결 (공통) | |
| 타 메뉴 기능 배치 | ① 계획 API에 두고 권한을 메뉴별 매핑 ② 검토관리·결과보고 API로 이동 | 미결 (①권장: 계획 리소스 변경이므로) | 상태·기간은 TB_CPCA_PLAN 컬럼 |
| 배치 실행 방식 | 사내 배치 메타(TB_COSY_BATCH) 유지 / @Scheduled | 미결 | 시스템 공통 배치 결정 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/DBCP | 공통 기준선 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpca/plan/CpcaPlanMapper.xml | MyBatis | CpcaPlanMapper | 17 (+selectKey 1) | CONNECT BY PRIOR … START WITH, XMLAGG/XMLELEMENT/EXTRACT, ROWNUM=1, PL/SQL BEGIN..END, 다중 컬럼 IN `(1, col) IN ((1,?),…)`, NVL, SYSDATE, TO_CHAR/TO_DATE, MAX+1 채번 | 계층 쿼리는 Oracle 유지 또는 WITH RECURSIVE, PL/SQL 블록 분리, LISTAGG 검토 | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/plan/CpcaPlanMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (사용 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCA_PLAN, TB_COSY_CODE×2, TB_COSY_PSN_USER, 서브쿼리 PLAN_TARGET·PLAN_DEPT·TB_COSY_PSN_DEPT·TB_CPCA_RESULT_REPORT | list/search.do(CPW_010202), popup/list·search.do(CPW_010204, 완료 강제) | ROWNUM=1, XMLAGG, TO_CHAR(TO_DATE()), `<trim prefix="WHERE">` | 없음 | 행마다 상관 서브쿼리 7개. REPORT_AT(결과보고 존재)은 JSP에서 쓰지 않음 | L5-72 |
| view | select (CpcaPlanVO) | TB_CPCA_PLAN, 코드, 인라인뷰(PLAN_TARGET XMLAGG) | view/modify.do(CPW_010202), popup/view.do(CPW_010204), CpcaExcController·CpcaExcMngServiceImpl 경유(CPS_010201, CPW_010203) | XMLAGG | 없음 | targetTyCdIdSum은 ';' 구분 → 등록화면 체크박스 선택값 | L74-109 |
| insert (selectKey) | selectKey BEFORE | TB_CPCA_PLAN | insert.do, batchInsert | `'PGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1)` | 없음 | 동시성 위험 (화면 + 배치 동시 실행 시) | L112-114 |
| insert | insert | TB_CPCA_PLAN | insert.do, batchInsert | SYSDATE, REPLACE | 없음 | UNITY_ID·SANCTN_ID 포함 | L111-120 |
| update | update | TB_CPCA_PLAN | update.do | SYSDATE | 없음 | | L122-136 |
| delete | delete | TB_CPCA_PLAN | delete.do (comDeletePlan 후) | - | 없음 | | L138-141 |
| updateSttus | update | TB_CPCA_PLAN | 상속 ajaxUpdateSttus.do(CPW_010203 보고완료), sanctnAfterCall(미사용) | - | 없음 | | L144-148 |
| updatePeriod | update | TB_CPCA_PLAN | ajaxUpdatePeriod.do(CPW_010203) | REPLACE | 없음 | 상태 확인 없음 | L151-156 |
| insertTarget / deleteTarget | insert / delete | TB_CPCA_PLAN_TARGET | comSavePlan / comDeletePlan | - | 없음 | | L159-170 |
| listDept | select (EgovMap) | TB_CPCA_PLAN, PLAN_DEPT, TB_COSY_PSN_DEPT, TB_CPCA_TARGET_DEPT, TB_COSY_CODE | addViewReference(CPW_010202 view/modify, CPW_010204 popup/view), CpcaExcController(CPS_010201), CpcaExcMngController(CPW_010203) | - | 없음 | **4개 메뉴가 사용**. TARGET_DEPT INNER JOIN이라 대상부서 관리에서 빠진 부서는 표시되지 않음 | L173-191 |
| insertDept / deleteDept | insert / delete | TB_CPCA_PLAN_DEPT | comSavePlan / comDeletePlan | - | 없음 | | L193-204 |
| copyAllItem | insert (PL/SQL: INSERT…SELECT 9문) | TB_CPCA_PLAN_CHKIEM(_TYPE/_TARGET/_DEPT), TB_CPCA_PLAN_RPTIEM(_DETAIL/_TARGET/_DEPT), TB_CPCA_EXC ← 기준 테이블 TB_CPCA_CHKIEM*, TB_CPCA_RPTIEM*, TB_CPCA_TARGET_DEPT, TB_COSY_PSN_DEPT_HIST | comSavePlan (insert, update, batchInsert) | CONNECT BY PRIOR UPPER_*_ID = *_ID START WITH (UNION 4개), BEGIN..END; | 없음 | 점검·보고항목 상위 계층까지 복사 + 수행부서(최신 부서 이력, 사용 중 부서) 생성 | L207-420 |
| deleteAllItem | delete (PL/SQL: DELETE 12문) | PLAN_CHKIEM*·PLAN_RPTIEM* 8개 + **TB_CPCA_EXC, TB_CPCA_EXC_CHKIEM, TB_CPCA_EXC_RPTIEM, TB_CPCA_EXC_RPTIEM_DETAIL** | comDeletePlan (update, delete) | BEGIN..END; | 없음 | **수정할 때마다 현업 제출 결과(EXC_*)까지 삭제** (15.1) | L423-444 |
| listChkiem | select (EgovMap) | TB_CPCA_PLAN_CHKIEM(3단 자기조인), PLAN_CHKIEM_TARGET/DEPT, 코드 | addViewReference | ROWNUM=1, XMLAGG | 없음 | 3레벨 항목만 | L447-488 |
| listRptiem | select (EgovMap) | TB_CPCA_PLAN_RPTIEM(3단), PLAN_RPTIEM_DETAIL, 코드 | addViewReference | ROWNUM=1, XMLAGG | 없음 | **결함**: targetTyCdId 조건 서브쿼리가 `TB_CPCA_RPTIEM_TARGET WHERE PLAN_ID = A.PLAN_ID`인데 이 테이블에는 PLAN_ID 컬럼이 없음(blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L638-641). 바깥 쿼리의 PLAN_ID로 해석되거나 모호성 오류(ORA-00918) 발생 가능. 의도는 TB_CPCA_PLAN_RPTIEM_TARGET으로 보임(listChkiem L485와 비교). targetTyCdId가 비어 있으면 실행되지 않음 | L491-542, 결함 L538-540 |
| trsmTargetList | select (EgovMap) | TB_CPCA_EXC, TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER, TB_COSY_PSN_USER | trsmTargetArr ← sendTrsm(확정 알림), CpcaExcMngServiceImpl.trsmSend(CPW_010203 독촉 알림) | 다중 컬럼 IN `(1, TM.TARGET_DEPT_ID) IN ((1,?),…)` foreach | 없음 | IN 1000개 제한 회피 기법 | L545-564 |

- GenericMapper에 있으나 XML에 없는 id: `save`, `duplchk` → 상속 save.do/ajaxSave.do/ajaxDuplChk.do 실패.
- **SQL Injection 위험 (`${}`)**: 0건 (전수 검색).
- **타 프로그램 영향 SQL**: listDept·view·trsmTargetList는 CpcaExc·CpcaExcMng가 서비스를 통해 직접 실행.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | tx:advice `*` rollback-for=Exception / GenericServiceImpl @Transactional | insert / update / delete / batchInsert / updatePeriod | @Transactional | context-transaction.xml, GenericServiceImpl.java:L26 |
| insert 경계 | comFile "S" → mapper.insert → comSavePlan(insertTarget×n, insertDept×n, copyAllItem 9문) → (확정 시) sendTrsm | 한 트랜잭션 | 동일 | CpcaPlanServiceImpl.java:L25-39 |
| update 경계 | comDeletePlan(deleteTarget, deleteDept, deleteAllItem 12문) → comSavePlan → super.update(comFile, 결재 무동작, mapper.update) → 알림 | 한 트랜잭션. **수행 결과 삭제 포함** | 상태별로 항목 재생성 허용 여부를 나눔 | CpcaPlanServiceImpl.java:L41-54 |
| delete 경계 | comDeletePlan → super.delete(comFile "D", comSanctn "D", mapper.delete) | 한 트랜잭션 | 결과보고(TB_CPCA_RESULT_REPORT)·수행 결과 존재 시 차단 검토 | CpcaPlanServiceImpl.java:L56-60 |
| 알림 스레드 | TrsmUtil.start()가 트랜잭션 **커밋 전에** 별도 스레드로 발송 → 이후 롤백돼도 알림은 나감 | 확정 저장 | 커밋 후 이벤트(@TransactionalEventListener AFTER_COMMIT) | CpcaPlanServiceImpl.java:L146-151 |
| 배치 | BatchServiceImpl이 리플렉션으로 execute 호출 → batchInsert(트랜잭션) 후 cpcaTargetUserService.userCreate(별도 트랜잭션) | 두 서비스 호출이 하나로 묶이지 않음 (execute는 Controller라 AOP 대상 아님) | 배치 Step 단위 트랜잭션 설계 | CpcaPlanBatchController.java:L99-102 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID (PLAN_ID) | selectKey 'PGI_'+MAX+1 | TB_CPCA_PLAN | 시퀀스 또는 채번 테이블, 형식 유지 (CpcaPlanMapper.xml:L112-114) |
| UNITY_ID | unityIdGnrService (첨부 모듈) | 확인 필요 | 공통 모듈 |
| 배치 계획 제목·기간 | `yyyy년 MM월 + 기준제목`, 시작 sdate+"01", 종료 DateUtil.getEndDayMonth | - | 동일 규칙 유지 (CpcaPlanBatchController.java:L63-67) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpca/plan/*")` (CpcaPlanController.java:L25). 뷰: `tilessub/cpca/plan/CpcaPlan{List|View|Regist}`, 팝업 `tilespopup/cpca/plan/CpcaPlanPopup{List|View}`. "권한 자원"은 TB_COSY_RSC ID와 매핑 메뉴(INSERT_CPSOL_MENU.sql:L404-415, L1776-1813).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | 권한 자원 (매핑 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpca/plan/list.do | GET/POST | String (뷰) | CpcaPlanList | 메뉴 진입, Regist.jsp:L109 (CPW_010202) | CPW_010202_01 (010202) | GET /api/cpca/plans | 변경 | GenericController.java:L143-164 |
| 상속 search | /cpca/plan/search.do | GET/POST | String (뷰) | 동일 | List.jsp:L45, View.jsp:L76 | CPW_010202_02 (010202) | 위와 동일 | 변경 | 동일 |
| 상속 view (+addViewReference) | /cpca/plan/view.do | GET/POST | String (뷰) | CpcaPlanView (cpcaPlanVO, dlist, clist, rlist) | List.jsp:L112, 저장 후 redirect | CPW_010202_03 (010202) | GET /api/cpca/plans/{planId} (부서·점검항목·보고항목 포함) | 변경 | GenericController.java:L203-218, CpcaPlanController.java:L33-39 |
| 상속 regist | /cpca/plan/regist.do | GET/POST | String (뷰) | CpcaPlanRegist | List.jsp:L54, View.jsp:L77 | CPW_010202_04 (010202) | 제거 | 제거 | GenericController.java:L228-236 |
| 상속 modify | /cpca/plan/modify.do | GET/POST | String (뷰) | CpcaPlanRegist | View.jsp:L79 | CPW_010202_05 (010202) | 상세 API 재사용 | 제거 | GenericController.java:L246-261 |
| 상속 insert (ServiceImpl 오버라이드) | /cpca/plan/insert.do | POST | RedirectView | redirect view.do | Regist.jsp:L500 | CPW_010202_06 (010202) | POST /api/cpca/plans | 변경 | CpcaPlanServiceImpl.java:L24-39 |
| 상속 update (ServiceImpl 오버라이드) | /cpca/plan/update.do | POST | RedirectView | redirect view.do | Regist.jsp:L500 | CPW_010202_07 (010202) | PUT /api/cpca/plans/{planId} | 변경 | CpcaPlanServiceImpl.java:L41-54 |
| 상속 delete (ServiceImpl 오버라이드) | /cpca/plan/delete.do | POST | RedirectView | redirect list.do | View.jsp:L80, Regist.jsp:L112 | CPW_010202_08 (010202) | DELETE /api/cpca/plans/{planId} | 변경 | CpcaPlanServiceImpl.java:L56-60 |
| 상속 ajaxUpdateSttus | /cpca/plan/ajaxUpdateSttus.do | POST(AJAX) | ModelAndView(jsonView) | {resultCd, message} | **CpcaExcMngView.jsp:L230 (CPW_010203 보고완료)** | CPW_010202_09 (**010202에만 매핑**) | PATCH /api/cpca/plans/{planId}/status (body: COMPLETED) — 검토관리 메뉴 권한 매핑 | 변경 | GenericController.java:L642-659 |
| 추가 ajaxUpdatePeriod | /cpca/plan/ajaxUpdatePeriod.do | POST(AJAX) | ModelAndView(jsonView) | {resultCd, message} | **CpcaExcMngView.jsp:L214 (CPW_010203 제출기간 연장)** | CPW_010202_10 (010202, 010203) | PATCH /api/cpca/plans/{planId}/period | 변경 | CpcaPlanController.java:L41-59 |
| 추가 popupList | /cpca/plan/popup/list.do | GET/POST | String (뷰) | CpcaPlanPopupList (완료 계획만, POPUP_TITLE) | **CpcaReportRegist.jsp:L156 (CPW_010204)** | CPW_010202_11 (010204) | GET /api/cpca/plans?status=COMPLETED (선택용) | 변경 | CpcaPlanController.java:L62-84 |
| 추가 popupList(search) | /cpca/plan/popup/search.do | GET/POST | String (뷰) | 동일 | CpcaPlanPopupList.jsp:L34 (CPW_010204) | CPW_010202_12 (010204) | 위와 동일 | 변경 | 동일 |
| 추가 popupView | /cpca/plan/popup/view.do | GET/POST | String (뷰) | CpcaPlanPopupView → IncCpcaPlanView (ivo, pvo, dlist, clist, rlist) | **CpcaReportView.jsp:L90 (CPW_010204)** | **미등록** | GET /api/cpca/plans/{planId} (view와 공통) | 변경 | CpcaPlanController.java:L86-103 |

- 등록 화면이 호출하는 타 프로그램: `/cpca/chkiem/ajaxListAll.do`(Regist.jsp:L341), `/cpca/rptiem/ajaxListAll.do`(L371), `/cpca/targetdept/popup/list.do`(L410) — 각 프로그램 소관.
- include: IncCpcaPlanView.jsp는 URL 호출 없이 CpcaExcMngView(L12)·CpcaExcRegist(L69)·CpcaExcView(L78)·CpcaPlanPopupView(L8)에서 포함됨. 모델 `pvo`·`dlist`는 포함하는 쪽 Controller 책임.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (TB_COSY_RSC 미등록)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do | 전체 목록 | | 제거 |
| save.do, ajaxSave.do, ajaxDuplChk.do | save/duplchk | XML id 없음 → 실패 | 제거 |
| updateSttus.do | 상태 변경 | 동작함 | 제거 |
| ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | 동작함 | 제거 |
| ajaxInsert.do, ajaxUpdate.do, **ajaxDelete.do** | JSON 저장/삭제 | ajaxUpdate·ajaxDelete는 ServiceImpl 오버라이드를 타서 **수행 결과(EXC_*)까지 삭제**. 권한 미등록 | 제거, 즉시 차단 권장 |
| exceldown.do, exceldownJxls.do, exceldownJsp.do | 엑셀 | exceldown은 부모 빈 구현, 화면 호출 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpca/plan/{동작}.do | /api/cpca/plans/{planId} |
| 메뉴 공통 API | 계획관리 CRUD + 검토관리용 AJAX 2개 + 결과보고용 팝업 2개를 한 Controller에 둠 | 계획 리소스 API를 메뉴 공통으로 설계하고, 하위 동작(status, period)·조회 범위(status=COMPLETED)를 파라미터/하위 경로로 표현. 권한은 동작별로 메뉴 매핑 |
| 요청 | @ModelAttribute VO + 배열(targetTyCdIdArr, deptIdArr) | JSON DTO: 기본정보 + targetTypes[] + deptIds[] |
| 응답 | Tiles / RedirectView / jsonView | { code, message, data } |
| 페이징 | PageBounds | page, size, totalCount |
| 날짜 | PLAN_YM 'YYYY-MM', 일자 'YYYY-MM-DD' 문자열(SQL 변환) | 문자열 유지 또는 ISO-8601 |
| 기존 URL 호환 | | 타 메뉴 3개 화면이 호출하므로 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크(forward 후 return true), 메뉴ID, 시스템로그 | *.do | Spring Security + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | suserId 등 모든 필드 바인딩 | 이 Controller (BatchController에도 선언되었으나 요청 매핑이 없어 의미 없음) | DTO 제한 | CpcaPlanController.java:L105-110, CpcaPlanBatchController.java:L108-113 |
| @SessionAttributes | 세션 | popupList가 srchSttusCdId를 바꾼 세션 VO 잔존 | 이 Controller | 제거 | CpcaPlanController.java:L26, L72 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Controller 예외 삼킴 | ajaxUpdatePeriod·popupList·popupView | 예외 전파 (CpcaPlanController.java:L51-55, L76-80, L95-99) |
| 배치 오류 | 기준정보·대상유형 미등록 시 LOG.error 후 return(실패로 기록되지 않음), 그 외 예외는 BatchServiceImpl이 COM_057_002로 기록 | 배치 결과 상태 명확화 (CpcaPlanBatchController.java:L54-56, L76-78, BatchServiceImpl.java:L153-165) |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist에 fileUpload.do import, insert에서 comFile "S" 직접, update는 super.update 경유 | 공통 설정 (확인 필요) | 공통 파일 API (CpcaPlanRegist.jsp:L99, CpcaPlanServiceImpl.java:L26) |
| 첨부 조회 | View·IncCpcaPlanView에 fileList.do import (pvo.unityId) | - | 공통 파일 API (CpcaPlanView.jsp:L67, IncCpcaPlanView.jsp:L66) |
| 첨부 삭제 | delete → comFile "D" | - | 공통 파일 API |
| 엑셀 | 해당 없음 (exceldown 부모 빈 구현, 화면 호출 없음) | - | 제공 안 함 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / CSRF / 인증 | 공통 결정 |
| 세션 상태 | @SessionAttributes 제거, 선택 팝업의 상태 조건은 서버 고정 파라미터로 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security + CustomInterceptor | Spring Security 7 | context-security.xml:L28-98 |
| URL 권한 (메뉴별 분리 현황) | CPW_010202: _01~_10 / CPW_010203: _10(기간)만 / CPW_010204: _11, _12(선택 팝업). 권한 보유: ROLE_ADMIN·ROLE_MANAGE(·ROLE_CNFIT) | 동작별 권한을 메뉴별로 명시 매핑 | INSERT_CPSOL_MENU.sql:L1776-1813, L3112-3115 |
| **권한 매핑 불일치** | ajaxUpdateSttus(_09)는 CPW_010202 메뉴에만 매핑되어 있는데 호출은 CPW_010203 화면. 기본 데이터는 같은 역할(ROLE_MANAGE)이 두 메뉴를 모두 가지므로 문제가 드러나지 않지만, 운영에서 메뉴 권한을 나누면 검토관리 "보고완료"가 거부됨 (확인 필요) | 상태 변경 API를 CPW_010203 권한으로도 매핑 | INSERT_CPSOL_MENU.sql:L1784, CpcaExcMngView.jsp:L230 |
| URL 권한 (미등록분) | popup/view.do, 상속 ajax*·updateSttus.do 미등록 → 로그인만 확인되는 것으로 판단 (확인 필요). 현업 사용자도 계획 삭제(ajaxDelete) 호출 가능 | 미사용 URL 미생성, 상세 API는 3개 메뉴 + CPS_010201 권한 | context-security.xml:L106-134 |
| 업무 권한 | 수정·삭제 버튼은 calBtn(항상 true)만 확인 → 제출중·완료 계획도 수정·삭제 가능. 서버 상태 검증 없음 | 상태(작성/제출중/완료)·수행 결과 존재 여부에 따른 수정·삭제 제한 | CpcaPlanView.jsp:L78-81 |
| 상태 변경 값 | ajaxUpdateSttus는 요청 sttusCdId를 그대로 저장 (임의 값 가능), ajaxUpdatePeriod는 기간만 바꾸고 상태 검증 없음 | 허용 전이만 서버에서 처리 | GenericController.java:L642-659, CpcaPlanMapper.xml:L144-156 |
| 세션 사용자 | suserId 요청 바인딩 가능 | 서버 주입 | CommonVO.java:L126, CpcaPlanController.java:L105-110 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. trsmTargetList의 foreach는 `#{item}` 바인딩
- [ ] 권한 미등록 상속 URL(ajaxDelete/ajaxUpdate/updateSttus) 차단 (7.1 B)
- [ ] ajaxUpdateSttus 권한 매핑 불일치 (8.1)
- [ ] 상태값 임의 변경, 제출중·완료 계획 수정·삭제 (8.1)
- [ ] suserId 바인딩
- [ ] CSRF: GET/POST 모두 상태 변경 허용
- [ ] XSS: 계획 제목은 팝업에서 clearXSS 후 opener에 설정(CpcaReportRegist.jsp:L161), React에서 이스케이프 유지

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 자율점검 정기 월별 점검계획 생성 (CPW_00001) | TB_COSY_BATCH 메타 + BatchServiceImpl이 `context.getBean("cpcaPlanBatchController")` 후 리플렉션으로 `execute(Map)` 호출 (JOB_METHOD_CD_ID=COM_052_003 BeanName) | JOB_CYCLE_CD_ID=COM_055_005 (코드 의미 확인 필요), 기본 USE_AT='N' | ① sdate(없으면 오늘, 있으면 앞 6자리=년월)로 CpcaPlanStdr 기준정보 조회(useAt=Y) ② 기준 대상유형 조회 ③ 계획 VO 구성(업무유형 CPW_201_001, 상태 CPW_202_002 제출중, 기간=해당 월 1일~말일) ④ cpcaPlanService.batchInsert(insert + comSavePlan + 확정 알림 CPW_213) ⑤ cpcaTargetUserService.userCreate()로 준법담당자 자동 지정 | TB_CPCA_PLAN 및 PLAN_* , TB_CPCA_EXC, (userCreate 대상은 CpcaTargetUser 소관) | 기준정보 없으면 로그만 남기고 정상 종료. 같은 월 중복 생성 방지 로직 없음(재실행 시 계획 중복 생성) | @Scheduled(cron) 또는 Spring Batch Job. 같은 년월·업무유형 중복 체크 추가. 다중 서버 중복 실행 방지(ShedLock). 실행 사용자 ID(RGS_USER_ID) 설정 | CpcaPlanBatchController.java:L38-106, BatchServiceImpl.java:L143-147, INSERT_CPSOL_BASIS.sql:L441, CpcaPlanServiceImpl.java:L62-74 |

- 배치에서 sdate가 'yyyyMMdd'(8자리)로 들어오면 앞 6자리만 쓰지만, sdate가 비어 오늘 날짜를 쓰는 경우에는 `getNow("yyyyMMdd")` 8자리를 그대로 planYm으로 사용 → PLAN_YM이 8자리로 저장되고 계획 제목·기간 계산도 어긋날 수 있음(CpcaPlanBatchController.java:L42-46, L63-66). BatchServiceImpl은 항상 sdate=jobDate를 넣으므로(BatchServiceImpl.java:L130) 실제로는 앞 분기를 탈 가능성이 높음 — 확인 필요.

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 알림(메일 등) | 사내 알림(TrsmUtil, TB_COSY_TRSM_KND CPW_213) | 송신 | 스레드 + 사내 알림 모듈 | 확정(CPW_202_002) 저장 시 trsmTargetList(수행부서의 지정 준법담당자)에게 CPW_213 발송. 검토관리 독촉(CPW_215)은 CpcaExcMng가 이 프로그램의 trsmTargetArr를 호출 | 이벤트 | 공통 알림 서비스 + 커밋 후 비동기 발송 | CpcaPlanServiceImpl.java:L121-152, CpcaExcMngServiceImpl.java:L64-71, INSERT_CPSOL_BASIS.sql:L197, L334 |
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn | - | - | **사용 안 함.** insert의 결재 호출은 주석 처리(CpcaPlanServiceImpl.java:L27, L30), 등록 화면에 결재선 include 없음 → sanctnVriablNm 미전달로 update/delete의 부모 결재 호출도 무동작(SanctnServiceImpl.java:L74-76, L108-110). sanctnAfterCall은 COM_024(작성~제출중) 코드로 매핑하지만 계획 상태는 CPW_202 체계이고 TB_COSY_SANCTN_KND에 CpcaPlanServiceImpl 등록이 없음(INSERT_CPSOL_BASIS.sql 검색 0건) → **죽은 코드** | - | 결재 연동 제거, sanctnAfterCall 미이관 | CpcaPlanServiceImpl.java:L154-201 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg(Controller), SLF4J LOG(배치) | SLF4J 통일 |
| 접속·감사 로그 | CustomInterceptor SysLog (selectedMenuId — 검토관리·결과보고 화면에서 호출하면 그 메뉴ID로 기록) | 감사 로그에 호출 메뉴ID |
| 배치 이력 | TB_COSY_BATCH 결과(COM_057_*) | 배치 실행 이력 테이블 또는 Spring Batch 메타 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 따름 | 배치를 별도 프로세스로 뺄지 여부는 시스템 공통 결정 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 계획 목록 응답 (행마다 상관 서브쿼리 7개) | AS-IS 이하 | 부하 테스트 |
| NF-002 | 성능 | 계획 저장(copyAllItem 계층 복사) 응답 시간 | AS-IS 이하 | 대상부서·항목 최대치로 측정 |
| NF-003 | 정합성 | 동시 등록·배치 실행 시 PLAN_ID 중복 없음, 같은 월 정기계획 중복 없음 | 0건 | 동시성·재실행 테스트 |
| NF-004 | 운영 | 다중 서버에서 월별 배치 1회만 실행 | 1회 | 이중화 환경 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | comSavePlan(대상유형·부서별 항목 복사 건수), comDeletePlan, 확정 시 알림 대상, 배치 기준정보 분기 | 분기 100% |
| SQL 결과 비교 | copyAllItem 복사 결과(9개 테이블 건수·값), list/view/listDept/listChkiem/listRptiem | 100% 일치 |
| 메뉴 회귀 | CPW_010203 기간 연장·보고완료, CPW_010204 계획 선택·상세 팝업, CPS_010201 수행 화면 계획정보 | 시나리오 통과 |
| 배치 테스트 | 기준정보 있음/없음, 재실행, 다중 서버 | 기대 결과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpcaPlanController의 GenericController 상속을 제거하고 실사용 기능(목록·상세·등록·수정·삭제·상태변경·기간변경·선택목록·상세팝업)만 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpcaPlanServiceImpl의 GenericServiceImpl 상속을 제거하고 첨부는 공통 파일 서비스로, 결재 호출은 제거한다 | 5.2, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap(listDept/listChkiem/listRptiem/trsmTargetList, 배치 기준정보)을 DTO로 바꾸고 CpcaExc·CpcaExcMng를 함께 수정한다 | 5.1 | TC-EGV-003 | |
| REQ-EGV-004 | CpcaPlanVO 상속 구조(CpcaExcVO·CpcaExcMngVO·CpcaReportVO)를 메뉴별 DTO로 분리한다 | 공유 현황 | TC-EGV-004 | |
| REQ-DAT-001 | CpcaPlanMapper.xml SQL 17개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 계획 저장 시 대상유형·대상부서 기준 점검항목·보고항목(상위 계층 포함)과 수행부서 스냅샷 복사를 AS-IS와 같은 규칙(UNION 4개 조건, CONNECT BY 상위 포함, 최신 부서 이력·사용 부서)으로 수행한다 | 6.2 copyAllItem | TC-DAT-002 | |
| REQ-DAT-003 | PL/SQL 블록(copyAllItem, deleteAllItem)을 트랜잭션 내 개별 SQL로 분리하고 순서를 유지한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 계획 수정 시 수행 결과(TB_CPCA_EXC*)가 있으면 삭제·재생성하지 않도록 상태별 규칙을 업무 확인 후 적용한다 | 6.2 deleteAllItem, 15.1 | TC-DAT-004 | |
| REQ-DAT-005 | PLAN_ID 채번을 동시성 보장 방식으로 바꾸고 'PGI_n' 형식을 유지한다 | 6.4 | TC-DAT-005 | |
| REQ-DAT-006 | listRptiem의 대상유형 조건을 TB_CPCA_PLAN_RPTIEM_TARGET 기준으로 바로잡는다 (업무 확인 후) | 6.2 결함 | TC-DAT-006 | |
| REQ-WEB-001 | 계획 목록 API는 업무유형·년월(단일/기간)·상태·대상유형·제목/내용 검색과 페이징을 제공한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 계획 상세 API 하나를 계획관리(CPW_010202)·결과보고 상세 팝업(CPW_010204)·검토관리(CPW_010203)·자율점검 수행(CPS_010201)이 공통으로 쓰도록 설계한다 (부서·점검항목·보고항목 포함 옵션) | 공유 현황, 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 결과보고용 계획 선택 API는 완료(CPW_202_003) 계획만 반환하도록 서버에서 고정한다 | 메뉴별 분기 | TC-WEB-003 | |
| REQ-WEB-004 | 제출기간 변경 API와 보고완료 상태 변경 API를 계획 하위 동작으로 제공하고 허용 상태 전이만 처리한다 | 7.1, 8.1 | TC-WEB-004 | |
| REQ-WEB-005 | 확정(CPW_202_002) 저장 시 수행부서 준법담당자에게 CPW_213 알림을 커밋 후 발송한다 | 6.3, 10 | TC-WEB-005 | |
| REQ-WEB-006 | 검증 규칙(jobTypeCdId 필수, planYm·planBgnde·planEndde 필수+날짜, planSj 필수+maxByte, planCn maxByte)과 화면 검증(대상유형 또는 대상부서 1개 이상)을 Bean Validation으로 옮긴다 | validator/cpca/plan/CpcaPlan.xml:L8-41, CpcaPlanRegist.jsp:L469-474 | TC-WEB-006 | |
| REQ-WEB-007 | 상속 미사용 URL과 죽은 코드(sanctnAfterCall)는 TO-BE에 만들지 않는다 | 7.1 (B), 10 | TC-WEB-007 | |
| REQ-SEC-001 | 계획 API 동작별 권한을 메뉴별로 분리 매핑한다: CRUD=CPW_010202, 기간·상태 변경=CPW_010202·CPW_010203, 선택 목록·상세=CPW_010204(상세는 CPS_010201 포함) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 제출중·완료 계획의 수정·삭제를 서버에서 제한한다 (규칙은 업무 확인) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | suserId·sttusCdId는 서버에서 설정한다 | 8.1 | TC-SEC-003 | |
| REQ-BAT-001 | 월별 정기계획 생성 배치를 TO-BE 스케줄러로 이관하고, 같은 년월·업무유형 중복 생성 방지와 다중 서버 단일 실행을 보장한다 | 9 | TC-BAT-001 | |
| REQ-BAT-002 | 배치 실행 시 등록자 ID를 시스템 사용자로 설정하고, 기준정보 미등록을 실패 상태로 기록한다 | 9, 7.4 | TC-BAT-002 | |
| REQ-INT-001 | 알림 발송을 공통 알림 서비스(비동기, 커밋 후)로 바꾸고 검토관리 독촉 알림(CPW_215)의 대상 조회도 같은 서비스로 제공한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 공유 API 호출 시 호출 메뉴ID를 감사 로그에 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 ①** 계획 상태값 CPW_202_003이 메뉴 간 연결고리: 검토관리(CPW_010203)가 ajaxUpdateSttus로 완료 처리 → 결과보고(CPW_010204) 선택 팝업이 완료만 조회. 계획관리 기준으로 상태 코드·전이를 바꾸면 결과보고에서 계획을 선택할 수 없게 됨 | 상 | 중 | 상태 전이를 API에 명시, 3개 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 ②** CpcaPlanVO를 CpcaExcVO·CpcaExcMngVO·CpcaReportVO가 상속. 계획관리용으로 필드명·기본값·검증 규칙을 바꾸면 수행·검토·결과보고 화면 바인딩이 깨짐 | 상 | 중 | TO-BE에서 DTO 분리 (REQ-EGV-004) | |
| RSK-003 | **공유로 인한 변경 영향 ③** IncCpcaPlanView.jsp를 4개 화면이 include하고 모델 이름(pvo, dlist)을 각 Controller가 맞춰 채움. 계획 상세 응답 구조를 바꾸면 수행(CPS_010201)·검토(CPW_010203)·결과보고 팝업 표시가 함께 바뀜 | 중 | 중 | 공통 상세 API 응답 구조 고정 | |
| RSK-004 | **공유로 인한 변경 영향 ④** listDept·view·trsmTargetArr를 CpcaExc·CpcaExcMng가 서비스 직접 호출. 계획관리 요구로 조건(예: listDept의 TARGET_DEPT INNER JOIN)이나 알림 대상 조건(srchPage TS)을 바꾸면 검토관리 독촉 알림 대상이 바뀜 | 중 | 중 | 공유 메서드 별도 서비스화, 회귀 테스트 | |
| RSK-005 | **공유로 인한 변경 영향 ⑤** ajaxUpdateSttus 권한 자원이 CPW_010202 메뉴에만 매핑. TO-BE에서 메뉴별 권한을 엄격히 분리하면 검토관리 보고완료 기능이 막힘 | 중 | 상 | REQ-SEC-001 | |
| RSK-006 | 계획 수정 시 deleteAllItem이 현업 제출 결과(EXC_CHKIEM/RPTIEM/DETAIL)까지 삭제 후 재생성 → 제출중 계획을 수정하면 제출된 점검 결과 소실. 수정 버튼 노출 제한 없음 | 상 | 중 | 상태별 수정 제한 (REQ-DAT-004, REQ-SEC-002) | |
| RSK-007 | 알림이 트랜잭션 커밋 전 별도 스레드로 발송 → 저장 실패 시에도 알림 발송 | 중 | 하 | 커밋 후 발송 (REQ-WEB-005) | |
| RSK-008 | 배치 재실행 시 같은 월 계획 중복 생성, 다중 서버 중복 실행 | 중 | 중 | REQ-BAT-001 | |
| RSK-009 | CONNECT BY·다중 컬럼 IN 등 Oracle 전용 문법 다수 → DB 이식성 낮음 (DB 유지 전제라 영향 제한) | 하 | 하 | Oracle 유지 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 제출중·완료 계획 수정·삭제 허용 규칙과 수행 결과 보존 방식 | 6.2, 8.1 | 업무 담당 | | 미결 | |
| 3 | 운영 DB에서 CPW_010202_09가 CPW_010203에 매핑되어 있는지, 메뉴 권한 분리 운영 여부 | 8.1 | 운영팀 | | 미결 | |
| 4 | 미등록 URL(popup/view.do 등)에 대한 egov-security 기본 동작 | 8.1 | 운영팀 | | 미결 | |
| 5 | 월별 배치 운영 사용 여부(기본 USE_AT='N'), 주기 코드 COM_055_005 의미, sdate 형식 | 9 | 운영팀 | | 미결 | |
| 6 | listRptiem 대상유형 조건 결함의 의도 테이블 | 6.2 | 개발팀 | | 미결 | |
| 7 | 배치 등록자 ID(빈 값 저장 여부) | 5.1, 9 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpcaPlanController extends GenericController | CpcaPlanController (@RestController, /api/cpca/plans) |
| ajaxUpdatePeriod.do / ajaxUpdateSttus.do (검토관리용) | PATCH /api/cpca/plans/{id}/period, /status |
| popup/list.do, popup/view.do (결과보고용) | GET /api/cpca/plans?status=COMPLETED, GET /api/cpca/plans/{id} |
| CpcaPlanServiceImpl extends GenericServiceImpl | CpcaPlanService (@Service, @Transactional) |
| CpcaPlanBatchController.execute (리플렉션 호출) | @Scheduled 또는 Spring Batch Job |
| TrsmUtil extends Thread | 공통 알림 서비스 (@Async, AFTER_COMMIT) |
| PL/SQL 익명 블록 | 개별 SQL + @Transactional |
| CpcaPlanVO 상속 체인 | 메뉴별 DTO |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접)
- [x] PageBounds, EgovMap, EgovBizException, BaseException
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 0건
- [x] Oracle 종속: CONNECT BY, XMLAGG, ROWNUM, PL/SQL 블록, 다중 컬럼 IN, NVL, SYSDATE
- [x] 배치 1건(BeanName 리플렉션) / 알림(TrsmUtil 스레드) / 결재 미사용(죽은 코드)
- [x] 타 메뉴 호출·include·서비스 직접 호출·VO 상속 확인

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 계획 DTO·Mapper 이관 (PL/SQL 분리, 채번 변경, listRptiem 결함 확인)
2. 계획 서비스(스냅샷 복사, 상태별 수정 제한, 커밋 후 알림) 작성
3. 계획 공통 API + 메뉴별 권한 매핑, CpcaExc·CpcaExcMng·CpcaReport 의존 수정
4. 월별 배치 이관
5. 3개 메뉴(+CPS_010201) 회귀·비교 테스트
