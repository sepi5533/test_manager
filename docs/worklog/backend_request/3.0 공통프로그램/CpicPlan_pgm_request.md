# CpicPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.45)

`CpicPlanController`(`/cpic/plan/*`)는 정보보호 **수시점검 계획**(계획년월·점검종류·점검기간·인원·제목·내용·첨부, 상태 작성/완료)을 관리한다. CPI_080201이 진입 메뉴(CRUD)이고, CPI_080202(정보점검 결과)는 결과 등록 시 **완료된 계획을 고르는 팝업**과 결과 상세의 **계획 조회 팝업**으로 이 Controller를 쓴다. 결과 VO(`CpicResultVO`)가 `CpicPlanVO`를 상속하고 결과 SQL이 TB_CPIC_PLAN을 조인하므로 계획 데이터·필드 변경이 결과 쪽에 그대로 전파된다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPI_080201 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 계획 | 기타 (정보보호 담당 CPI_ 메뉴, COM_005_003) | 진입 (메인 RSC `CPI_080201_01` MAIN_AT=Y) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do (+ /file/fileUpload.do, /file/fileList.do include) | blueit/cpms/WebContent/WEB-INF/jsp/cpic/plan/CpicPlanList.jsp:L36, L44, L95 / CpicPlanView.jsp:L41, L50-54 / CpicPlanRegist.jsp:L57, L69, L136 |
| CPI_080202 | 정보보호점검 관리 > 정보보호 수시점검 > 정보점검 결과 | 기타 (정보보호 담당) | 팝업 (계획 선택: popup/list.do → popup/search.do, 행 선택 시 Ajax ajaxView.do 후 opener.fn_setPlanInfo) + 팝업 (계획 조회: popup/view.do) + VO 상속 | popup/list.do, popup/search.do, ajaxView.do, popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpic/result/CpicResultRegist.jsp:L48, L254-257, L260-281 / blueit/cpms/WebContent/WEB-INF/jsp/cpic/plan/CpicPlanPopupList.jsp:L26, L79-91 / blueit/cpms/WebContent/WEB-INF/jsp/cpic/result/CpicResultView.jsp:L166-169 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L289, L303-305. 부서 구분: COM_005_003 CPI_ 메뉴는 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_INFPT에 부여(INSERT_CPSOL_MENU.sql:L3112-3123, L3135-3152).
- **매핑서에 없는 추가 사용처 (소스 확인)**
  - 결과 조각 `IncCpicResultView.jsp`가 계획 조회 팝업(`/cpic/plan/popup/view.do`)을 열고(IncCpicResultView.jsp:L112-115), 이 조각을 **CPI_080203 조치요구 관리**(CpicAdmExplnMngRegist.jsp:L21, CpicAdmExplnMngView.jsp:L21)와 **CPI_080205 정보점검 사후관리**(CpicFlpmnAdmModify.jsp:L17, CpicFlpmnAdmView.jsp:L17, CpicFlpmnHrModify.jsp:L17, CpicFlpmnHrView.jsp:L23 — 모두 blueit/cpms/WebContent/WEB-INF/jsp/cpic/expln·flpmn/)가 include → popup/view.do는 실제로 **4개 메뉴**에서 호출된다.
  - VO 상속: `CpicResultVO extends CpicPlanVO` (blueit/cpms/src/main/java/com/tyli/cpms/cpic/result/CpicResultVO.java:L5).
  - 결과 SQL이 TB_CPIC_PLAN을 LEFT JOIN해 계획 제목(PLAN_SJ)을 표시 (blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpic/result/CpicResultMapper.xml:L10, L39-40, L84, L101-102).
  - 구조 쌍둥이: `cpcc/plan`(준법점검 계획, CPW_010101)이 Java·XML·JSP 모두 이 프로그램과 사실상 동일(5.3).

### 메뉴별 프로그램 조합 (교차 참조)

| 메뉴ID | CpicPlanController | CpicResultController | 그 외 | 근거 |
|---|---|---|---|---|
| CPI_080201 계획 | 진입(CRUD) | 간접(결과 건수 RESULT_CNT로 수정·삭제 버튼 제어) | 첨부(/file/*) | CpicPlanView.jsp:L52, Mapper XML:L22, L83 |
| CPI_080202 결과 | popup/list·search, ajaxView, popup/view | 진입 | - | CpicResultRegist.jsp:L255, CpicResultView.jsp:L168 |
| (참고) CPI_080203 조치요구 관리 | popup/view (IncCpicResultView 경유) | 간접 | CpicAdmExplnMngController | CpicAdmExplnMngView.jsp:L21 |
| (참고) CPI_080205 사후관리 | popup/view (IncCpicResultView 경유) | 간접 | CpicFlpmnController | CpicFlpmnAdmView.jsp:L17 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpic/plan/list.do vs popup/list.do | URL 경로 | CPI_080201 / CPI_080202 | 둘 다 같은 list SQL. list.do는 srchYy=올해만 초기화, popup/list는 srchYy=올해 + **srchPlanSttusCdId='CPW_015_002'(완료) 고정**(popup/search에도 매번 덮어씀), 페이지 크기 10 고정. 팝업은 이미 결과가 있는 계획도 표시(REPORT_AT=Y 열로만 구분) | Controller.java:L39-62, L64-85, Mapper XML:L23-26, CpicPlanPopupList.jsp:L52, L63 |
| /cpic/plan/view.do vs popup/view.do | URL 경로 | CPI_080201 / CPI_080202·080203·080205 | 같은 view SQL + docList. view.do는 tilessub 화면(수정·삭제 버튼), popup/view는 tilespopup 읽기 전용(첨부 삭제 불가 pfileDelAt=N) | GenericController.java:L203-218, Controller.java:L87-104, CpicPlanPopupView.jsp:L41-44 |
| /cpic/plan/insert.do, update.do | planSttusCdId = CPW_015_001(작성=임시저장) / CPW_015_002(완료=확정) | CPI_080201 | 서버 동작은 같음(값만 저장). **완료 상태가 되어야 결과 메뉴 팝업에 노출** → 이 값이 CPI_080202의 선택 가능 목록을 통제 | CpicPlanRegist.jsp:L70-71, L112-136, Controller.java:L72 |
| /cpic/plan/view.do | planSttusCdId, resultCnt | CPI_080201 | 완료(CPW_015_002)이거나 결과가 1건 이상이면 수정·삭제 버튼 숨김 — **화면 제어만**, 서버 검사 없음 | CpicPlanView.jsp:L52-55 |
| /cpic/plan/ajaxView.do | planId | CPI_080202 | JSON {vo, docList}. 결과 등록 화면이 planNmpr·planKndCdId·planYm·기간을 결과 기본값으로 복사 | GenericController.java:L515-526, CpicResultRegist.jsp:L260-281 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpic/plan/CpicPlanController.java, ServiceImpl = .../cpic/plan/CpicPlanServiceImpl.java, VO = .../cpic/plan/CpicPlanVO.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpic/plan/CpicPlanMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpic/plan/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql, DDL = blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql, GenericController/GenericServiceImpl = blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/*.java |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상 · 중 · 하 (템플릿 정의) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpicPlanController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 5개(List, View, Regist, PopupList, PopupView) React 전환. 계획 선택·계획 조회 팝업은 결과·조치요구·사후관리 화면 공통 컴포넌트 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpicPlanController(112줄), CpicPlanService(14줄), CpicPlanServiceImpl(71줄), CpicPlanMapper(19줄), CpicPlanVO(296줄), CpicPlanMapper.xml(185줄, SQL 8개), validator/cpic/plan/CpicPlan.xml(42줄) |
| 제외 범위 | 결과(cpic/result), 조치요구(cpic/expln), 사후관리(cpic/flpmn) — 의존 관계만. 첨부(FileService), 결재(SanctnService) 공통 |
| 전환 원칙 | 업무 로직(단순 CRUD + 관련문서 매핑) 유지 / cpcc/plan과 공통화 검토 |
| 전제 조건 | DB 스키마(TB_CPIC_PLAN, TB_CPIC_PLAN_DOC_MAPNG) 변경 없음 |
| 제약 사항 | 결과·조치요구·사후관리 화면이 계획 조회 팝업·VO 상속을 쓰므로 동시 검증 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 계획 상태(PLAN_STTUS_CD_ID, CPW_015) | CPW_015_001 작성, CPW_015_002 완료 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L242-243). 화면 버튼명은 임시저장/확정 |
| 점검종류(PLAN_KND_CD_ID, CPW_014) | 정기/수시/기타 (INSERT_CPSOL_CODE.sql:L238-240) |
| 관련문서 매핑 | TB_CPIC_PLAN_DOC_MAPNG(PLAN_ID, DOC_ID) — 그룹웨어 문서(TB_COCM_GWDOC) 연결 |
| RESULT_CNT / REPORT_AT | 계획별 TB_CPIC_RESULT 건수 / 존재 여부(Y/N) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | Controller.java:L5, ServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | selectKey MAX+1, TO_CHAR/TO_DATE |
| 검증 | commons-validator (CpicPlan.xml) | Bean Validation | 대체 | |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, 세션 60분 (공통 기준선) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpicPlanVO.class)` (Controller.java:L25) |
| 비동기·알림 | 없음 (TrsmUtil 등 알림 호출 없음 — ServiceImpl 전체 확인) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpic.plan | 정보보호 수시점검 계획 | 5 | |
| com.tyli.cpms.cpic.result | 수시점검 결과 (VO 상속, 팝업 호출) | - | 의존 대상 |
| com.tyli.cpms.cpcc.plan | 준법점검 계획 — 구조 동일 | 5 | 5.3 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 512줄 | Controller 112, Service 14, ServiceImpl 71, Mapper 19, VO 296 |
| Controller 수 / URL 수 | 1 / 직접 선언 3개(popup/list·search, popup/view) + 재선언 1(list/search) + 상속 URL 24개 | 화면 실사용 12개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 8 (select 3, insert 2, update 1, delete 2) | |
| JSP 수 | 5 | List, View, Regist, PopupList, PopupView |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | 예외, @Mapper, EgovMap | 업무 예외, @Mapper, DTO | Boot 관리 | 대체 | Controller.java:L20-21, Mapper.java:L7-9, ServiceImpl.java:L12-13 |
| 2 | mybatis-paginator | 미확인 | 목록 페이징 | PageHelper/직접 | 최신 | 대체 | Controller.java:L51, L73 |
| 3 | commons-validator | 미확인 | 서버 검증(planYm yyyy-MM, 기간 yyyy-MM-dd, 종류 필수, 제목 500byte) | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpic/plan/CpicPlan.xml:L9-40 |
| 4 | Apache Tiles 3 | 미확인 | 뷰(tilessub, tilespopup) | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper | 공통 기준선 |
| commons-validator 1.x 계열 | 미확인 | Jakarta 미지원 가능 | Bean Validation | CpicPlan.xml DTD 1.1 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 소스에서 비공개 라이브러리 import 검색 결과 없음 | - | - | - |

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
| context-mapper.xml | typeAliasesPackage(resultType="CpicPlanVO"), MapperConfigurer | Mapper | @MapperScan | 변경 | context-mapper.xml |
| context-transaction.xml | tx:advice *Impl.* rollback-for=Exception | insert/update/delete(관련문서 포함) | @Transactional | 변경 | context-transaction.xml |
| context-validator.xml | beanValidator (validateCheck formName=cpicPlanVO) | 서버 검증 | Bean Validation | 대체 | GenericController.java:L997-1011 |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-133 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ic.plan.stitle('정보점검 계획'), cpw.ic.plan.popup.info('정보점검 계획선택'), cpw.ic.plan.*, cpw.ic.chck* | 라벨·팝업 제목·확인 메시지 | 화면 | 프론트 i18n | blueit/cpms/src/main/resources/message/message-common.properties:L2750-2751, Controller.java:L83, L102 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpicPlanVO, CpicPlanService> | 상속 | Controller.java:L26 | 상속 URL 24개 + list 재선언 + 팝업 3개 + addViewReference(docList) | 상속 제거 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L16 | insert·update·delete 오버라이드 후 super 호출 → 부모가 FileService.comFile + SanctnService.getSanctnId/comSanctn 호출 | 상속 제거, 첨부 연계만 명시 호출 | 하 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | Mapper.java:L11-12 | + docList, subDelete, docInsert | MyBatis @Mapper | 하 |
| EgovMap | 사용 | Mapper.java:L14, L18, ServiceImpl.java:L62-65 | 관련문서 목록·insert 파라미터 | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller.java:L54-58, L76-80, L96-100 | 예외 삼킴 | 업무 예외 | 하 |
| sanctnAfterCall | **오버라이드 없음** (부모 기본 구현은 로그만) | GenericServiceImpl.java:L154-156 | - | 제거 | 하 |
| EgovUserDetailsHelper(간접) | CommonVO.suserId | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 | RGS/UPD_USER_ID | SecurityContext | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | FileService.comFile + /file/fileUpload.do, /file/fileList.do | Y | 계획 첨부(UNITY_ID). insert·update는 "S", delete는 "D"(View 화면 FileList가 fileVriablNm을 보낼 때 삭제) | 파일 API 연계 | GenericServiceImpl.java:L110-146, CpicPlanRegist.jsp:L57-60(파일 include), CpicPlanView.jsp:L41-43 |
| 결재 | SanctnService | Y | 부모가 호출하지만 화면이 sanctnVriablNm을 보내지 않아 no-op. TB_CPIC_PLAN에 SANCTN_ID 컬럼도 없음 | 제거 | GenericServiceImpl.java:L113-117, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73-74, L104-109, DDL:L2156-2172 |
| 공통코드 태그 | ct:comm | Y | 점검종류(CPW_014), 상태(CPW_015) | 공통코드 API | CpicPlanList.jsp:L16, L21, CpicPlanRegist.jsp:L32 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (시스템 공통) | |
| **cpcc/plan과 공통화** | ① 각각 ② 공통 "단순 점검계획" 서비스 + 도메인 설정(테이블 접두어, 메시지 키, 수정권한 규칙) ③ 공통 추상 + 도메인별 Mapper | **② 또는 ③ 권장 (미결)** — 코드가 사실상 동일해 공통화 이득이 큼. 테이블은 분리 유지(TB_CPIC_PLAN / TB_CPCC_PLAN) | 아래 diff |
| cpia/plan·cpca/plan(자율점검 계획)과 공통화 | 같은 "계획" 이름이지만 구조가 다름 | **공통화 대상 아님** | 대상부서·스냅샷·수행부서·확정 알림·배치가 이 프로그램에는 없음 (15장 패턴 비교표) |

**cpcc/plan ↔ cpic/plan 소스 diff 결과** (방법: `diff -w --strip-trailing-cr <(sed 's/Cpcc/Cpic/g;s/cpcc/cpic/g;s/CPCC/CPIC/g' cpcc/...) cpic/...`, JSP는 `cpw.cc.`→`cpw.ic.` 치환 추가)

| 파일 | 차이 | cpcc 쪽 위치 | 공통화 시 처리 |
|---|---|---|---|
| Controller | 팝업 제목 메시지 키 2곳(cpw.cc.plan.* ↔ cpw.ic.plan.*)만 다름 | blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/CpccPlanController.java:L83, L102 | 도메인 메시지 키 |
| Service / ServiceImpl / Mapper.java | 동일 | CpccPlanServiceImpl.java | 공통 서비스 |
| VO | serialVersionUID만 다름 | CpccPlanVO.java:L7 | 공통 DTO |
| Mapper XML | 테이블 접두어 외 **동일** — 채번 접두어도 cpcc가 'CPI_'를 그대로 사용(복제 흔적) | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcc/plan/CpccPlanMapper.xml:L96 | SQL은 테이블명만 도메인 파라미터(또는 도메인별 XML) |
| View JSP | cpcc는 수정·삭제 버튼 조건에 `updUserId == user.userId`(작성자 본인만) 추가. cpic는 작성자 조건 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpcc/plan/CpccPlanView.jsp:L52 | **업무 규칙 차이 → 도메인 설정(작성자 제한 여부)**. 둘 다 화면 제어뿐이므로 TO-BE에서 서버 검증으로 |
| Regist / List / PopupList / PopupView JSP | 공백 외 동일 | | 공통 React 컴포넌트 |

- 결론: cpic/plan과 cpcc/plan은 같은 소스의 복제다(XML 채번 접두어 'CPI_'가 cpcc에도 있어 cpic → cpcc 방향 복제로 보임, 확인 필요). 결함(15.1 RSK-001~003)도 양쪽이 같으므로 공통화 여부와 별개로 수정은 동시에 적용해야 한다. 공통화 시 두 테이블의 PLAN_ID가 모두 'CPI_n'이라 **도메인 간 ID 중복**(CPI_1이 양쪽에 존재)이 생기므로 공통 테이블로 합치지 말고 테이블 분리를 유지하거나 접두어를 재정의해야 한다.

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 기준선 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpic/plan/CpicPlanMapper.xml | MyBatis | CpicPlanMapper | 8 | selectKey `'CPI_'||NVL(MAX(TO_NUMBER(SUBSTR())),0)+1`, TO_CHAR/TO_DATE, SUBSTR(…, 0, 4), NVL, SYSDATE, `||` | 유지 + 채번 개선 | 하 | Mapper XML |

| SQL id | 종류 | 호출 경로 | 테이블 | Oracle 종속 문법 | ${} | 출처 |
|---|---|---|---|---|---|---|
| list | select | list/search(CPI_080201), **popup/list·search(CPI_080202, 완료 고정)** | TB_CPIC_PLAN, TB_COSY_CODE×2, TB_COSY_PSN_USER, TB_CPIC_RESULT(건수·존재 서브쿼리), TB_CPIC_PLAN_DOC_MAPNG·TB_COCM_GWDOC(srchTy=doc) | TO_CHAR/TO_DATE, SUBSTR(PLAN_YM, 0, 4) | 없음 | Mapper XML:L5-64 |
| view | select | view/modify(CPI_080201), **ajaxView·popup/view(CPI_080202·080203·080205)** | TB_CPIC_PLAN, TB_COSY_CODE×2, TB_COSY_PSN_USER, TB_CPIC_RESULT(건수) | TO_CHAR/TO_DATE | 없음 | Mapper XML:L66-92 |
| insert | insert (selectKey) | insert.do, ajaxInsert.do | TB_CPIC_PLAN | `'CPI_'||MAX+1`, REPLACE, SYSDATE | 없음 | Mapper XML:L94-131 |
| update | update | update.do, ajaxUpdate.do | TB_CPIC_PLAN | REPLACE, NVL, SYSDATE | 없음 | Mapper XML:L133-148 |
| delete | delete | delete.do, ajaxDelete.do | TB_CPIC_PLAN | - | 없음 | Mapper XML:L150-153 |
| docList | select | addViewReference(view/modify/ajaxView/popup/view) | TB_CPIC_PLAN_DOC_MAPNG, TB_COCM_GWDOC | - | 없음 | Mapper XML:L156-166 |
| subDelete | delete | comSaveDoc(insert·update), delete | TB_CPIC_PLAN_DOC_MAPNG | - | 없음 | Mapper XML:L169-172 |
| docInsert | insert | comSaveDoc | TB_CPIC_PLAN_DOC_MAPNG | - | 없음 | Mapper XML:L175-183 |

- **${}**: 0건.
- **존재하지 않는 컬럼 참조**: 없음 — 모든 컬럼을 DDL(TB_CPIC_PLAN L2156-2172, TB_CPIC_PLAN_DOC_MAPNG L2195-2203, TB_CPIC_RESULT L2209-2228)과 대조함.
- GenericMapper id 중 duplchk, save, updateSttus 없음 → ajaxDuplChk.do, save.do, ajaxSave.do, updateSttus.do, ajaxUpdateSttus.do 실패.
- **결함 의심 — 관련문서 매핑 자동 삭제**: comSaveDoc는 저장 때마다 `subDelete`(계획의 매핑 전부 삭제) 후 `docIdArr`로 다시 넣는데, 등록 화면에 docIdArr 입력이 없다(cpic JSP 전체 grep 0건) → insert는 영향 없지만 **update 때마다 기존 관련문서 매핑이 모두 지워진다**. 현재 UI로 매핑을 넣는 경로가 없어 데이터가 있는지 확인 필요(ServiceImpl.java:L37-43, L53-69). 목록의 srchTy='doc'(문서번호 검색) 조건도 화면 선택지에 없음(CpicPlanList.jsp:L26-29, Mapper XML:L49-59).
- `SUBSTR(A.PLAN_YM, 0, 4)`: Oracle은 시작 위치 0을 1로 처리 — 다른 DB나 의미 명확화를 위해 1로 수정 권장(Mapper XML:L37).
- update의 `NVL(#{planDaycnt}, 0)`: VO 필드가 int라 null이 오지 않음(무의미). planDaycnt는 화면 JS가 계산해 disabled 해제 후 전송 → 서버 재계산 없음(CpicPlanRegist.jsp:L40, L100-109, L134).
- FK 없음: CREATE_TB_CPSOL.sql에 FOREIGN KEY/REFERENCES 0건 → TB_CPIC_RESULT.PLAN_ID가 삭제된 계획을 가리켜도 DB가 막지 않음(15.1 RSK-001).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + GenericServiceImpl 클래스 @Transactional | insert(첨부→본체 selectKey→매핑 삭제·재등록), update(매핑 삭제·재등록→첨부→본체), delete(매핑 삭제→첨부 "D"→본체) 각 1 트랜잭션 | @Transactional | ServiceImpl.java:L27-51, GenericServiceImpl.java:L26, L110-146 |
| 알림 타이밍 | 해당 없음 — 알림 발송 없음 | - | - | CpiaPlan의 "커밋 전 알림" 패턴 없음 |
| 파일 시스템 | comFile이 트랜잭션 안에서 실제 파일 저장·삭제(확인 필요: FileServiceImpl 동작) → 롤백돼도 파일은 남거나 지워질 수 있음 | 첨부 | 커밋 후 파일 정리 | GenericServiceImpl.java:L112, L143 |
| 예외 삼킴 | 저장 실패는 Flash 메시지 + view.do 리다이렉트, 조회 실패는 빈 화면 | | @RestControllerAdvice | GenericController.java:L320-331 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID | selectKey `'CPI_'||(NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1)` — 동시 등록 시 같은 ID → PK 위반. 숫자 아닌 접미어가 있으면 TO_NUMBER 오류 | TB_CPIC_PLAN | 시퀀스 기반, 'CPI_n' 형식 유지 (Mapper XML:L95-97). cpcc/plan도 'CPI_'(5.3) |
| 첨부 통합 ID(UNITY_ID) | FileService.comFile이 설정 | 파일 공통 테이블 | 파일 API |
| 결재 ID | 해당 없음(컬럼 없음) | - | - |
| 날짜 저장 형식 | 화면 'YYYY-MM(-DD)' → REPLACE로 'YYYYMM(DD)' 저장, 조회 시 TO_CHAR 복원 | | YearMonth / LocalDate |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpic/plan/*")` (Controller.java:L24). 뷰: `tilessub/cpic/plan/CpicPlan{List|View|Regist}`(GenericController.java:L836-854), 팝업은 `tilespopup/cpic/plan/CpicPlanPopup{List|View}`(Controller.java:L84, L103).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 재선언 list | /cpic/plan/list.do | GET/POST | String(뷰) | CpicPlanList (srchYy=올해) | 메뉴 진입, Regist 목록 버튼 (CPI_080201) | GET /api/cpic/plans?year&kind&status&srchTy&srchWrd&page&size — **결과 팝업과 공통**(status 파라미터로 구분) | 변경 | Controller.java:L39-62, CpicPlanRegist.jsp:L69 |
| 재선언 search | /cpic/plan/search.do | GET/POST | String(뷰) | 동일 | CpicPlanList.jsp:L36, CpicPlanView.jsp:L50 | 위와 동일 | 변경 | |
| 상속 view | /cpic/plan/view.do | GET/POST | String(뷰) | CpicPlanView (+docList) | CpicPlanList.jsp:L95, 저장 후 리다이렉트 | GET /api/cpic/plans/{planId} (resultCnt, docs[] 포함) — **4개 메뉴 공통** | 변경 | GenericController.java:L203-218, Controller.java:L32-37 |
| 상속 regist | /cpic/plan/regist.do | GET/POST | String(뷰) | CpicPlanRegist | CpicPlanList.jsp:L44, CpicPlanView.jsp:L51 | 제거 | 제거 | |
| 상속 modify | /cpic/plan/modify.do | GET/POST | String(뷰) | CpicPlanRegist (+docList) | CpicPlanView.jsp:L53 (작성 상태·결과 0건만 버튼) | 상세 API 재사용 | 제거 | |
| 상속 insert | /cpic/plan/insert.do | POST(multipart) | Redirect | validateCheck(cpicPlanVO) → insert(첨부·본체·매핑) → view.do | CpicPlanRegist.jsp:L136 | POST /api/cpic/plans (status: DRAFT/COMPLETED) | 변경 | GenericController.java:L308-332, ServiceImpl.java:L27-35 |
| 상속 update | /cpic/plan/update.do | POST(multipart) | Redirect | validateCheck → update(매핑 삭제·재등록, 첨부, 본체) → view.do | CpicPlanRegist.jsp:L136 | PUT /api/cpic/plans/{planId} — **작성 상태·결과 0건에서만 허용(서버 검증)** | 변경 | GenericController.java:L343-367, ServiceImpl.java:L37-43 |
| 상속 delete | /cpic/plan/delete.do | POST | Redirect | 매핑 삭제 + 첨부 "D" + 본체 삭제 → list.do | CpicPlanView.jsp:L54 | DELETE /api/cpic/plans/{planId} — 작성 상태·결과 0건만 | 변경 | GenericController.java:L407-424, ServiceImpl.java:L45-51 |
| **추가** popupList | /cpic/plan/popup/list.do | GET/POST | String(팝업 뷰) | CpicPlanPopupList (완료 고정, 10건) | **CPI_080202** CpicResultRegist.jsp:L255 | GET /api/cpic/plans?status=COMPLETED (React 공통 "계획 선택" 모달) | 변경 | Controller.java:L64-85 |
| **추가** popupList | /cpic/plan/popup/search.do | GET/POST | String(팝업 뷰) | 동일 | CpicPlanPopupList.jsp:L26 | 위와 동일 | 변경 | |
| 상속 ajaxView | /cpic/plan/ajaxView.do | POST | jsonView | {vo, docList} | **CPI_080202** CpicPlanPopupList.jsp:L82 | GET /api/cpic/plans/{planId} | 변경 | GenericController.java:L515-526 |
| **추가** popupView | /cpic/plan/popup/view.do | GET/POST | String(팝업 뷰) | CpicPlanPopupView (읽기 전용) | **CPI_080202** CpicResultView.jsp:L168, **CPI_080203·080205** IncCpicResultView.jsp:L114 | GET /api/cpic/plans/{planId} (React 공통 "계획 조회" 모달) | 변경 | Controller.java:L87-104 |

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do | 목록 | 동작 | 제거 |
| ajaxInsert.do, ajaxUpdate.do | 입력/수정 | 동작(검증 포함, 상태·결과 건수 무관하게 수정 가능) | 제거 |
| ajaxDelete.do | 삭제 | 동작 — **결과가 있는 계획도 삭제**, 권한 미등록 | 제거, 즉시 차단 권장 |
| updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML id 없음 → 실패 | 제거 |
| save.do, ajaxSave.do, ajaxDuplChk.do | - | XML id 없음 → 실패 | 제거 |
| exceldown.do, exceldownJxls.do, exceldownJsp.do | 엑셀 | 오버라이드·템플릿·버튼 없음(exceldown은 빈 응답) | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpic/plan/{동작}.do, 팝업은 /popup/* 별도 뷰 | /api/cpic/plans 하나로 통합(팝업은 프론트 모달) |
| 요청 파라미터 | VO form(multipart) + 세션 | JSON DTO + 파일 API 선업로드 |
| 상태 | 화면이 planSttusCdId를 hidden으로 보냄 | 서버가 상태 전이(작성→완료, 완료 후 수정 금지) 검증 |
| 페이징 | PageBounds(팝업 10건 고정) | page, size |
| 날짜 | 문자열 + REPLACE | ISO 날짜, 일수는 서버 계산 |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로깅·메뉴ID·SysLog | *.do | AOP | dispatcher-servlet.xml:L40 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 모든 필드 바인딩 — planSttusCdId·unityId·planDaycnt·suserId 포함 | 이 Controller | DTO 제한 | Controller.java:L106-111, CommonVO.java:L581-583 |
| @SessionAttributes | 세션 | VO 보관 — 팝업(popup/list)과 메인 목록이 같은 세션 VO를 공유해 검색 조건이 섞일 수 있음(확인 필요) | 이 Controller | 제거 | Controller.java:L25 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Generic try/catch | 저장·삭제 실패 시 Flash 메시지, 조회 실패 시 빈 화면 | ProblemDetail |
| 팝업 | 조회 실패 시 빈 팝업(ajaxView는 vo=null → opener에 null 전달 → 결과 화면이 계획 정보 초기화) | 404 응답 + 프론트 오류 표시 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist form enctype=multipart, /file/fileUpload.do include → FileService.comFile(request, entity, "S") | 공통 파일 정책(확인 필요) | 파일 API 선업로드 + unityId 전달 |
| 첨부 조회 | /file/fileList.do (View, PopupView는 pfileDelAt=N) | | 파일 API |
| 첨부 삭제 | delete 시 comFile "D" | | 계획 삭제 시 파일 정리(커밋 후) |
| 엑셀 | 해당 없음 (버튼·오버라이드 없음) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 |
| 세션 상태 | @SessionAttributes 제거 |
| 공통 컴포넌트 | "계획 선택" 모달(결과 등록), "계획 조회" 모달(결과·조치요구·사후관리) — opener 함수 호출(fn_setPlanInfo) 대신 콜백 props |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 | context-security.xml |
| URL 권한 등록 (CPI_080201) | TB_COSY_RSC CPI_080201_01~08(list, search, view, regist, modify, insert, update, delete, SECU_AT=Y). MENU_RSC CPI_080201 → 01~08 | REST 권한 재매핑 | MENU SQL:L737-744, L2116-2123 |
| URL 권한 등록 (CPI_080202) | RSC CPI_080201_09 popup/list, _10 popup/search, _11 ajaxView — **SECU_AT='N'** 이고 MENU_RSC는 CPI_080202에 연결. sqlRolesAndUrl은 SECU_AT='Y'만 읽으므로 **세 URL 모두 권한 검사 대상 밖** | 결과 메뉴 권한으로 명시 보호 | MENU SQL:L745-747, L2133-2135, context-security.xml:L106-133 |
| **미등록 URL** | **popup/view.do는 RSC 미등록**(CPI_080202·080203·080205에서 호출). ajaxDelete.do, ajaxInsert.do, ajaxUpdate.do, listAll.do 등도 미등록 → 미매칭 URL 정책에 따라 인증 사용자 누구나 호출 가능성(확인 필요) | 기본 거부 + 사용 메뉴 4개 권한에 popup/view 해당 API 명시 | MENU SQL 검색 결과 0건 |
| **화면 제어만 있는 검증** | ① 완료(CPW_015_002) 또는 결과 1건 이상인 계획의 수정·삭제 차단이 View.jsp 버튼 숨김뿐 — update.do/delete.do/ajaxDelete.do 직접 호출 시 **결과가 붙은 계획 삭제·변경 가능**(15.1 RSK-001) ② 종료일≥시작일은 JS(checkDateFromToValid)만, 서버 validator는 형식만 ③ planDaycnt는 JS 계산값을 그대로 저장 ④ 상태값은 hidden으로 임의 값 전송 가능 | 서버 상태·결과 건수 검증, 기간 검증, 일수 서버 계산 | CpicPlanView.jsp:L52-55, CpicPlanRegist.jsp:L11, L121-125, L134, CpicPlan.xml:L19-32 |
| 작성자 제한 | 없음(cpcc/plan은 화면에서 작성자 본인만 수정·삭제) | 업무 규칙 확인 후 서버 적용 | CpccPlanView.jsp:L52 |
| 세션 사용자 | suserId → RGS/UPD_USER_ID. 목록·화면의 "등록자/등록일"은 실제로 UPD_USER/UPD_DT(최종 수정자) | 감사 필드 의미 정리 | Mapper XML:L19-21, CpicPlanList.jsp:L69-70 |
| 사용자 ID 위조 | DISALLOWED_FIELDS 빈 배열 → suserId 바인딩 가능(확인 필요: CommonVO 기본값과 바인딩 순서) | DTO 제외 | Controller.java:L106-111 |
| 데이터 권한 | 없음 | 요건 확인 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: ${} 0건
- [ ] 정렬(orderNm → PageBounds Order) 컬럼 화이트리스트 확인
- [ ] XSS: planSj/planCn HTMLTagFilter 의존, 결과 화면은 clearXSS 후 html() 삽입(CpicResultRegist.jsp:L262-267)
- [ ] CSRF: GET 허용
- [ ] 상태·결과 건수 서버 검증 부재 (8.1)
- [ ] SECU_AT='N'·미등록 URL 권한 우회 (8.1)
- [ ] 첨부 업로드 확장자·경로 검증 — 공통 FileService 소관(확인 필요)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cpic/plan 패키지에 배치 클래스 없음, TB_COSY_BATCH 등록 검색 결과 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 알림 메일 | - | - | - | **해당 없음** — TrsmUtil 등 알림 호출 없음 | - | - | CpiaPlan/CpcaPlan의 확정 알림·커밋 전 발송 패턴 없음 |
| 결재(사내 결재 모듈 com.tyli.cpms.cosy.sanctn) | 사내 | - | - | **미사용**: 부모 insert/update/delete가 getSanctnId·comSanctn을 호출하지만 화면이 sanctnVriablNm을 보내지 않아 no-op(cpic/plan JSP grep 0건). sanctnAfterCall 오버라이드 없음(부모는 로그만). 누군가 sanctnVriablNm을 보내면 VO에 결재 ID getter가 없어 EgovBizException으로 저장 실패 | - | 결재 호출 제거 | GenericServiceImpl.java:L113-117, L154-156, SanctnServiceImpl.java:L73-98 |
| 그룹웨어 문서 | 그룹웨어(TB_COCM_GWDOC 적재분) | 조회 | DB 조인 | docList, srchTy=doc | - | 유지 | 관련문서 매핑 입력 UI 없음(6.2) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 감사 | UPD_USER_ID/UPD_DT만(이력 없음) | 상태 변경 이력 검토 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 시스템 공통 | 이 프로그램 고유 사항 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 데이터 보존 | 결과가 연결된 계획은 수정·삭제로 결과 화면의 계획 정보가 사라지거나 바뀌지 않아야 함 | 고아 결과 0건 | 15.1 RSK-001 시나리오 |
| NF-002 | 동시성 | 동시 등록 시 PLAN_ID 중복 없음 | PK 위반 0건 | 병렬 등록 테스트 |
| NF-003 | 성능 | 목록(행별 결과 건수 서브쿼리 2개) 응답 시간 | AS-IS 이하 | 측정 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | insert/update/delete, comSaveDoc(매핑 유지 여부), 채번 | 기대 동작 |
| SQL 결과 비교 | list(일반·팝업 완료 고정·doc 검색), view | 100% 일치 |
| 공유 회귀 | 계획 작성 → 완료 → 결과 등록 팝업에 노출·선택 시 기본값 복사 → 결과 상세·조치요구·사후관리에서 계획 조회 팝업 → 결과가 있는 계획 수정·삭제 거부 | 시나리오 통과 |
| 권한 | CPI_080201 권한 없는 사용자의 CRUD, CPI_080202 권한 없는 사용자의 계획 선택·조회 | 거부 |
| cpcc 동시 | 같은 시나리오를 cpcc/plan에도(공통화 시) | 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | 상속을 제거하고 실사용 URL 12개를 REST API 5개(목록, 상세, 등록, 수정, 삭제)로 통합한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | 결재 호출(getSanctnId/comSanctn)과 sanctnAfterCall 상속을 제거한다 | 5.2, 10 | TC-EGV-002 | |
| REQ-EGV-003 | cpcc/plan과 공통 점검계획 서비스(도메인: 테이블, 메시지 키, 작성자 제한 여부)로 통합을 검토하고, 통합하지 않더라도 결함 수정은 양쪽 동시 적용한다 | 5.3 | TC-EGV-003 | |
| REQ-DAT-001 | SQL 8개를 MyBatis 3.5로 이관하고 결과를 AS-IS와 비교한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 'CPI_n' 형식을 유지한 동시성 안전 채번(시퀀스)으로 바꾼다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 수정 시 관련문서 매핑을 전부 지우지 않도록, 요청에 문서 목록이 없으면 매핑을 유지(또는 매핑 기능 존폐 결정)한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 계획 삭제 시 결과(TB_CPIC_RESULT) 존재 여부를 서버에서 검사해 고아 결과를 만들지 않는다 | 6.2, 8.1 | TC-DAT-004 | |
| REQ-DAT-005 | 첨부 파일 정리는 트랜잭션 커밋 후 수행한다 | 6.3 | TC-DAT-005 | |
| REQ-WEB-001 | 목록 API를 계획 메뉴(CPI_080201)와 결과 메뉴 계획 선택 팝업(CPI_080202, status=COMPLETED)의 **메뉴 공통**으로 설계한다 | 공유 현황 분기표, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API를 계획·결과·조치요구·사후관리 4개 메뉴의 계획 조회에 **공통**으로 제공하고 응답 필드(planNmpr, planKndCdId, planYm, 기간)를 결과 화면 계약으로 고정한다 | 7.1, 공유 현황 | TC-WEB-002 | |
| REQ-WEB-003 | 실패·미사용 URL(updateSttus, save, duplchk, exceldown*, ajax 쓰기)을 제거한다 | 7.1(B) | TC-WEB-003 | |
| REQ-WEB-004 | 계획 선택·계획 조회 팝업을 React 공통 모달 컴포넌트로 전환한다 | 7.6 | TC-WEB-004 | |
| REQ-WEB-005 | 점검일수는 서버에서 시작·종료일로 계산한다 | 6.2, 8.1 | TC-WEB-005 | |
| REQ-SEC-001 | 메뉴별 권한 분리: CRUD는 CPI_080201, 목록(완료)·상세 조회는 CPI_080201·080202·080203·080205 권한으로 명시 매핑하고 SECU_AT='N'·미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 완료 상태 또는 결과가 있는 계획의 수정·삭제 금지, 종료일≥시작일, 상태값 허용 목록을 서버에서 검증한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록·수정자는 인증 정보로만 기록하고 요청 바인딩에서 제외한다 | 8.1, 7.3 | TC-SEC-003 | |
| REQ-NF-001 | 결과가 연결된 계획의 데이터 보존(고아 결과 0건) | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향(결과 연결 계획의 삭제·변경)** — 계획 화면은 결과가 있으면 버튼만 숨긴다. delete.do/ajaxDelete.do 직접 호출이나 "결과 후에도 수정 허용" 같은 계획 메뉴 요구 반영 시 TB_CPIC_RESULT.PLAN_ID가 사라진 계획을 가리키게 되고(FK 없음), 결과·조치요구·사후관리 화면의 계획명이 비고 계획 조회 팝업이 빈 화면이 된다. 수정 시에는 결과 쪽 계획 표시값이 소급 변경된다 | 상 | 중 | REQ-DAT-004, REQ-SEC-002 | |
| RSK-002 | **공유로 인한 변경 영향(VO 상속)** — CpicResultVO extends CpicPlanVO. 계획 VO 필드·검증명·기본값을 계획 화면 기준으로 바꾸면 결과 프로그램 바인딩·SQL 파라미터가 함께 바뀜 | 중 | 중 | TO-BE에서 상속 분리(별도 DTO), 결과 회귀 테스트 | |
| RSK-003 | **공유로 인한 변경 영향(팝업 계약)** — 결과 등록은 팝업 ajaxView 응답의 planNmpr·planKndCdId·planYm·planBgnde·planEndde를 결과 기본값으로 복사하고, 결과 메뉴 선택 목록은 상태 CPW_015_002만 보인다. 상태 코드나 응답 필드명을 계획 메뉴 기준으로 바꾸면 결과 등록이 깨진다 | 중 | 중 | REQ-WEB-001, REQ-WEB-002 | |
| RSK-004 | **공유로 인한 변경 영향(권한)** — 팝업 URL이 SECU_AT='N'·미등록이라 현재는 누구나 호출 가능해 보이는 상태로 동작. TO-BE에서 기본 거부로 바꾸면서 4개 메뉴 권한을 빠뜨리면 결과·조치요구·사후관리 화면의 계획 조회가 막힘 | 중 | 중 | REQ-SEC-001 | |
| RSK-005 | 수정 때마다 관련문서 매핑 삭제(현재 입력 UI 없음) — 다른 경로로 넣은 매핑이 있다면 유실 | 중 | 하 | REQ-DAT-003, 15.2-3 | |
| RSK-006 | 채번 MAX+1 동시성 | 하 | 하 | REQ-DAT-002 | |
| RSK-007 | cpcc/plan과 복제 관계 — 한쪽만 수정 | 중 | 상 | REQ-EGV-003 | |

**CpiaPlan·CpcaPlan에서 확인된 결함 패턴 대조 (요청 사항)**

| 패턴 (CpiaPlan/CpcaPlan 문서 기준) | CpicPlan 해당 여부 | 근거 |
|---|---|---|
| 계획 수정·삭제 시 현업 수행 결과까지 삭제 | **해당 없음(형태가 다름)** — update/delete는 TB_CPIC_PLAN, TB_CPIC_PLAN_DOC_MAPNG(+첨부)만 지우고 TB_CPIC_RESULT는 건드리지 않는다. 대신 **결과를 남긴 채 계획만 지워 고아 결과를 만드는 반대 방향 결함**(RSK-001)과 수정 시 관련문서 매핑 전체 삭제(RSK-005)가 있다 | ServiceImpl.java:L37-69, Mapper XML:L150-153, L169-172 |
| 존재하지 않는 컬럼으로 거르는 SQL | **해당 없음** — 8개 SQL의 컬럼을 DDL과 전부 대조 | 6.2, DDL:L2156-2228 |
| 결재 미사용인데 sanctnAfterCall 오버라이드 | **오버라이드는 없음.** 다만 부모 insert/update/delete를 통해 결재 서비스 호출이 남아 있고(no-op), 테이블에 결재 컬럼도 없음 → 제거 대상은 동일 | 5.2, 10 |
| 커밋 전 알림 발송 | **해당 없음** — 알림 발송 자체가 없음 | 2.2, 10 |
| (참고) 화면 제어만 있는 상태 검증 | **해당** — CpiaPlan과 같은 형태(View 버튼 숨김만) | 8.1 |

**공통화 판단 근거**

| 비교 대상 | 구조 유사도 | 판단 | 근거 |
|---|---|---|---|
| cpcc/plan (준법점검 계획, CPW_010101) | Java·XML 동일(메시지 키 2개·serialVersionUID 제외), JSP는 작성자 제한 조건 1곳 차이 | **공통화 권장** — 공통 서비스 + 도메인 설정(테이블명, 메시지 키, 작성자 제한 여부). 테이블은 분리 유지(두 도메인 모두 'CPI_n' 채번이라 합치면 ID 충돌) | 5.3 diff, CpccPlanMapper.xml:L96, CpccPlanView.jsp:L52, MENU SQL:L26, L317 |
| cpia/plan, cpca/plan (자율점검 계획) | 낮음 — 이쪽은 대상유형·대상부서·점검/보고항목 스냅샷(PL/SQL 블록)·수행부서 생성·확정 알림·월별 배치·상태 3단계(CPW_202). CpicPlan은 단일 테이블 CRUD + 관련문서 매핑, 상태 2단계(CPW_015) | **공통화 대상 아님.** 공유할 것은 상위 규칙(상태 전이 서버 검증, 화면 제어 → 서버 검증, 결재 호출 제거, 채번 방식)뿐 | CpiaPlan_pgm_request.md 5.3·6.2 대비, 이 문서 6.2 |
| 같은 패턴의 다른 계획 프로그램(cped/plan, cpoc/plan, cprs/plan 등 popupList 보유) | 미확인 | 이 문서 범위 밖 — 공통 "계획 선택 팝업" 패턴으로 묶을지 각 문서에서 판단 | Controller grep 결과(popupList 보유: cpca, cpcc, cped, cpic, cpoc, cprs) |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | cpcc/plan과 공통화 방식, 작성자 제한 규칙 통일 여부 | 5.3, 8.1 | 아키텍트·업무 담당 | | 미결 | |
| 2 | 결과가 연결된 계획의 수정·삭제 허용 여부(완료 후 수정 금지 확정) | 8.1, 15.1 | 업무 담당 | | 미결 | |
| 3 | 관련문서 매핑(TB_CPIC_PLAN_DOC_MAPNG) 기능 존폐 — 운영 데이터 존재 여부 | 6.2 | 업무 담당·DBA | | 미결 | |
| 4 | 미매칭 URL·SECU_AT='N' URL의 접근 정책 | 8.1 | 보안 담당 | | 미결 | |
| 5 | 결과 팝업에서 이미 결과가 있는 계획(REPORT_AT=Y)도 선택 허용할지 | 공유 현황 분기표 | 업무 담당 | | 미결 | |
| 6 | 화면의 "등록자/등록일"을 RGS_* 또는 UPD_* 중 무엇으로 표시할지 | 8.1 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController + @SessionAttributes | @RestController |
| /popup/list, /popup/view (tilespopup JSP) | 같은 목록·상세 API + React 모달 |
| GenericServiceImpl(파일·결재 경유) | @Service + @Transactional, 파일만 명시 연계 |
| CpicResultVO extends CpicPlanVO | 결과 DTO 분리 |
| selectKey MAX+1 | DB 시퀀스 |
| commons-validator(CpicPlan.xml) | Bean Validation (YearMonth, LocalDate, @Size(500 byte 확인)) + 기간·상태 검증 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] 상속(GenericController/GenericServiceImpl), 오버라이드(addViewReference, list, insert/update/delete) — 5.1
- [x] ${} 0건, DDL 컬럼 대조 — 6.2
- [x] 채번 MAX+1 — 6.4
- [x] 결재·알림·배치 — 미사용/해당 없음(9, 10)
- [x] @SessionAttributes, DISALLOWED_FIELDS 빈 배열 — 7.3
- [x] RSC 등록(SECU_AT='N', popup/view 미등록) — 8.1
- [x] cpcc/plan diff, CpiaPlan·CpcaPlan 패턴 대조 — 5.3, 15.1

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 공통화(cpcc)·완료 후 수정 금지·관련문서 매핑 존폐 결정(15.2-1~3)
2. DTO(계획, 목록 조건) — CpicResultVO 상속 분리
3. Mapper 이관 + 시퀀스 채번
4. REST API + 4개 메뉴 권한 매핑, 팝업 → React 모달
5. CPI_080201 → CPI_080202 → CPI_080203·080205 전체 흐름 회귀 테스트
