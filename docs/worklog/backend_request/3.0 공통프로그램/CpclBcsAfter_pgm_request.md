# CpclBcsAfter 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.12)

`CpclBcsAfterController` (`@RequestMapping("/cpcl/bcsafter/*")`)는 대외활동 **사후신고** 프로그램이다. 사용 메뉴 4개 중 진입 메뉴는 현업 사후신고(CPS_060202)이고, 사전신고(CPS_060201) 상세 화면이 이 Controller의 복사 등록 URL을 호출하며, 신고현황(CPS_060203·CPW_060203)이 상세 팝업을 호출한다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_060202 | 현업 > 대외활동 관리 > 사후신고 | 현업 CPS | 진입 (메뉴 메인 RSC `CPS_060202_01` = /cpcl/bcsafter/list.do) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsafter/CpclBcsAfterList.jsp:L45, L54, L56, L116 / CpclBcsAfterView.jsp:L130-134 / CpclBcsAfterRegist.jsp:L182, L348, L353 |
| CPS_060201 | 현업 > 대외활동 관리 > 사전신고 | 현업 CPS | 호출 (사전신고 상세의 "사후신고 등록" 버튼 → 사전신고 내용을 복사해 사후신고 생성 후 사후신고 수정화면으로 이동) | /cpcl/bcsafter/save.do → redirect /cpcl/bcsafter/modify.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsbefore/CpclBcsBeforeView.jsp:L127-129 |
| CPS_060203 | 현업 > 대외활동 관리 > 대외활동 신고현황 | 현업 CPS | 팝업 (현황 목록의 사후신고 "보기") | /cpcl/bcsafter/popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsstats/CpclBcsStatsList.jsp:L115, L147-151 |
| CPW_060203 | 관리부서 > 대외활동 관리 > 대외활동 신고현황 | 관리부서 CPW | 팝업 (같은 CpclBcsStatsList.jsp 공유) | /cpcl/bcsafter/popup/view.do | 위와 같음 (blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsController.java:L43-64) |

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L104-107, L242-245. URL 리소스 등록: 같은 파일 L1284-1293 (CPS_060202_01~10), 메뉴-리소스 연결 L2719-2728.

참고: 사후신고 등록 화면은 반대로 사전신고 프로그램(CpclBcsBeforeController)의 `/cpcl/bcsbefore/popup/list.do`, `/cpcl/bcsbefore/ajaxView.do`를 호출한다 (CpclBcsAfterRegist.jsp:L232-235, blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsbefore/CpclBcsBeforePopupList.jsp:L93-101).

### 메뉴별 동작 분기

| 구분 | 진입 메뉴 | 분기 지점 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 저장 방식 | CPS_060202 등록화면 | `beforeAt`(사전신고 여부) Y/N, Y면 사전신고 선택 필수(화면 검증만) | insert.do: 화면 입력값 저장, BEFORE_AT=NVL(beforeAt,'N') | CpclBcsAfterRegist.jsp:L36-62, L315-318, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsafter/CpclBcsAfterMapper.xml:L176 |
| 저장 방식 | CPS_060201 사전신고 상세 | 사전신고 상태 COM_023_007(완료)일 때만 버튼 노출 | save.do(오버라이드): beforeId로 TB_CPCL_BCS_BEFORE + _ATDRN을 PL/SQL 블록으로 복사, BEFORE_AT='Y', 상태 COM_023_001(작성). 검증(validateCheck) 생략, 첨부·결재 처리 없음. 성공 후 `CommonUtil.setSelectedMenuId("CPS_060202")`로 **선택 메뉴를 사후신고로 강제 전환**하고 modify.do로 리다이렉트 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterController.java:L53-73 (L62), blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterServiceImpl.java:L42-46, CpclBcsAfterMapper.xml:L141-165 |
| 목록 SQL 범위 | CPS_060202 | 고정 | 본인 부서 또는 본인 등록 건만 | CpclBcsAfterMapper.xml:L60 |
| 상세 SQL | CPS_060202 상세·수정 / CPS_060203·CPW_060203 팝업 | 뷰만 다름 | `view` SQL에 부서·사용자 조건 없음 → 관리부서도 조회 가능, 현업도 ID만 알면 타 부서 건 조회 가능 | CpclBcsAfterMapper.xml:L88-139 (L138), CpclBcsAfterController.java:L105-120 |
| 버튼 노출 | CPS_060202 상세 | `calBtn`(상태 003/005/007이면 false) | 수정·삭제 버튼 숨김만, 서버 검증 없음 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterVO.java:L28-34, CpclBcsAfterView.jsp:L132-135 |

### 사전/사후 프로그램 교차 참조

| 항목 | 내용 | 출처 |
|---|---|---|
| 코드 복제 | CpclBcsAfterServiceImpl = CpclBcsBeforeServiceImpl의 `Before→After` 치환 복제. 차이는 `save()` 오버라이드(L42-46)와 알림 종류 `CPW_309`(사전은 `CPW_307`)뿐. Controller는 addReference/addViewReference/exceldown(컬럼에서 afterCnt만 빠짐)/popup/view가 같은 구조. Mapper XML도 테이블·키만 다르고, After `list`/`view`는 TB_CPCL_BCS_BEFORE를 LEFT JOIN해 BEFORE_SJ를 추가로 가져옴 | CpclBcsAfterServiceImpl.java:L1-146 vs blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeServiceImpl.java:L1-137 |
| VO 상속 | `CpclBcsAfterVO extends CpclBcsBeforeVO` (afterId, beforeAt, beforeSj 3개 필드 추가, getCnncParam/getSanctnSttusCdId/getCalBtn 오버라이드). `CpclBcsStatsVO`, `CpclBcsAfterExmntVO`가 다시 이 VO를 상속 | CpclBcsAfterVO.java:L6-34, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsVO.java:L6, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterExmntVO.java:L3 |
| 데이터 의존 | TB_CPCL_BCS_BEFORE(BEFORE_SJ 조인, save 복사 원본), TB_CPCL_BCS_BEFORE_ATDRN(복사 원본). 사전신고 `list`/`view`가 이 테이블을 COUNT(AFTER_CNT). 현황 `list`가 FULL OUTER JOIN | CpclBcsAfterMapper.xml:L43-44, L121-122, L141-165, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsbefore/CpclBcsBeforeMapper.xml:L23, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsstats/CpclBcsStatsMapper.xml:L110 |
| 이 프로그램을 쓰는 다른 프로그램(범위 밖) | CpclBcsAfterExmntController(CPW_060202 사후신고 검토관리)가 `CpclBcsAfterService.listAtdrn` 호출, CpclBcsAfterExmntServiceImpl이 `CpclBcsAfterMapper.updateSttus`·`view` 호출. 이 ServiceImpl은 `CpclBcsAfterExmntMapper.delete` 호출 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterExmntController.java:L31, L47-48, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterExmntServiceImpl.java:L21, L39, L43, L81, CpclBcsAfterServiceImpl.java:L22-23, L73 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclBcsAfterController (사용 메뉴 4개) / 프로그램: CpclBcsAfter (CpclBcsAfterController, CpclBcsAfterService, CpclBcsAfterServiceImpl, CpclBcsAfterMapper, CpclBcsAfterVO, CpclBcsAfterMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 4개(List, View, Regist, PopupView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclBcsAfterController(129줄), CpclBcsAfterService(14줄), CpclBcsAfterServiceImpl(146줄), CpclBcsAfterMapper(21줄), CpclBcsAfterVO(54줄, 부모 CpclBcsBeforeVO 366줄은 사전신고 문서), CpclBcsAfterMapper.xml(253줄, SQL 10개 + selectKey 2개), validator/cpcl/bcsafter/CpclBcsAfter.xml(44줄) |
| 제외 범위 | CpclBcsAfterExmnt*(사후신고 검토관리, CPW_060202), 공통 베이스, 결재·첨부·알림 공통 |
| 전환 원칙 | 업무 로직(사후신고 작성·결재·승인요청, 사전신고 복사 등록, 참석자 관리, 수정 시 검토정보 초기화) 유지 |
| 전제 조건 | DB 스키마(TB_CPCL_BCS_AFTER, _ATDRN, _EXMNT) 변경 없음 |
| 제약 사항 | 사전신고 상세(CPS_060201)의 복사 등록, 현황(CPS_060203·CPW_060203)의 팝업이 이 프로그램에 의존 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 사후신고(AFTER) | 대외활동 후 신고. 사전신고 연결(BEFORE_AT='Y', BEFORE_ID) 또는 단독(BEFORE_AT='N') |
| 복사 등록 | 완료된 사전신고를 사후신고로 복사(save.do) |
| ATDRN / EXMNT | 참석자(I 내부, E 외부) / 관리부서 검토 |
| 업무상태 COM_023 | 001 작성, 002 회수, 003 진행, 004 반려, 005 승인요청, 006 승인반려, 007 완료 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclBcsAfterController.java:L6-7, CpclBcsAfterServiceImpl.java:L5-6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 | Maven/Gradle | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | PL/SQL 익명 블록(BEGIN…END) 사용 SQL 있음 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| 엑셀 | POI XSSFWorkbook (ExcelUtil) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164, L200 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclBcsAfterVO.class)` (CpclBcsAfterController.java:L30). save.do 후 modify.do 리다이렉트는 세션 VO(selectKey로 afterId가 채워진 상태)에 의존. 선택 메뉴 ID를 LoginVO 세션에 직접 기록(L62, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L149-) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.bcsafter (대상) | 사후신고 | 5 | 같은 패키지에 Exmnt 5개(범위 밖) |
| com.tyli.cpms.cpcl.bcsbefore | 사전신고 | VO 부모 | CpclBcsBeforeVO 상속 |
| com.tyli.cpms.cosy.generic / sanctn / cobz.jobchrg / cosy.util.TrsmUtil | 공통 베이스 / 결재 / 담당자 / 메일 | - | |
| sqlmap/mappers/oracle/cpcl/bcsafter | MyBatis XML | 1 (대상) | CpclBcsAfterMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 364줄 | Controller 129, Service 14, ServiceImpl 146, Mapper 21, VO 54 (+부모 VO 366) |
| Controller 수 / URL 수 | 1 / 추가 1개(popup/view) + 오버라이드 2개(save, exceldown) + 상속 URL 26개 | 화면 실사용 URL 11개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 10 (select 3, insert 3, update 2, delete 2) + selectKey 2 | `save`는 INSERT 2문을 묶은 PL/SQL 블록 |
| JSP 수 | 4 | CpclBcsAfterList/View/Regist/PopupView |
| 배치 Job 수 / 전용 설정 XML | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclBcsAfterController.java:L25-26 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclBcsAfterMapper.java:L9-11 |
| 3 | mybatis-paginator | 미확인 | 페이징(상속 list) | PageHelper/직접 | 최신 | 대체 | GenericController.java:L775-806 |
| 4 | Apache POI | 미확인 | 엑셀 | POI 최신 | 최신 | 변경 | ExcelUtil.java:L50-56 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 6 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpcl/bcsafter/CpclBcsAfter.xml |
| 7 | commons-email / javax.mail (간접) | 미확인 | 승인요청 알림 | spring-boot-starter-mail | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L14-17 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |
| javax.mail / commons-email | 미확인 | Jakarta 미지원 | jakarta.mail | TrsmUtil.java:L14-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 비공개 jar import 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | UTF-8, XSS 치환 (*.do) | server.servlet.encoding / React 출력 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*`, pointcut *Impl.* | 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L106-133 |
| dispatcher-servlet.xml | TilesViewResolver, CustomInterceptor | 뷰·로그 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96 |
| tiles/layout.xml | tilessub/**, tilespopup/** | 뷰 이름 | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L48-50 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.bcs.after.info | 대외활동 사후신고 정보 | 팝업 제목·엑셀 파일명 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1976 |
| message-common.properties | cpw.cl.bcs.afterRegist | 사후신고 등록 | 사전신고 상세의 복사 버튼명 | messages.properties | message-common.properties:L1968 |
| message-common.properties | cpw.cl.bcs.msg.noBeforeId | 사전신고가 존재하는 경우 사전신고 선택은 필수입니다. | 화면 검증 메시지 | messages.properties (서버 검증 메시지로도 사용) | message-common.properties:L1979 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclBcsAfterVO, CpclBcsAfterService> | 상속 | CpclBcsAfterController.java:L31 | 상속 URL + save/exceldown 오버라이드 | 상속 제거, REST 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpclBcsAfterServiceImpl.java:L20 | CRUD + 첨부 + 결재 | 상속 제거, 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclBcsAfterMapper.java:L13-14 | 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource | 주입(부모) | CpclBcsAfterController.java:L58, L64, L81-98, L118 | 메시지 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpclBcsAfterController.java:L65-69, L113-117, CpclBcsAfterServiceImpl.java:L139-143 | 예외 | 업무 예외 | 하 |
| EgovMap | 파라미터/resultType | CpclBcsAfterServiceImpl.java:L34-37, L86-98, CpclBcsAfterMapper.xml:L5, L218 | 참석자·목록 | DTO | 하 |
| EgovUserDetailsHelper (간접) | 정적 | CommonVO.suserId/sdeptId (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L135), CommonUtil.setSelectedMenuId → SecurityContextHolder/LoginVO 직접 수정 (CommonUtil.java:L149-154) | 세션 사용자, 메뉴 전환 | SecurityContextHolder 래퍼, 메뉴 상태는 프론트 라우팅으로 | 중 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L997-1012 (insert/update만, save 오버라이드는 미호출) | 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y | 결재선 include(sanctnKndId=CPW_00313), 결재 후 sanctnAfterCall | 10장 | CpclBcsAfterRegist.jsp:L15-19 |
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 fileUpload.do, 상세 fileList.do, 검토 첨부 삭제 | 공통 파일 API | CpclBcsAfterRegist.jsp:L174-176, CpclBcsAfterServiceImpl.java:L79-81 |
| 사용자 찾기 팝업 | cocm/find | Y | 내부 참석자 선택 | 공통 API | CpclBcsAfterRegist.jsp:L326 |
| 알림 발송 | TrsmUtil | Y | 승인요청 메일(CPW_309) | 10장 | CpclBcsAfterServiceImpl.java:L130-137 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | |
| 사전/사후 복제 코드 | 각각 이관 / 공통 추상화 | 미결 (사전신고 문서와 같은 결정 사용) | 공유 현황 표 |
| 복사 등록 위치 | 사후신고 API(POST /after-reports/from-before/{beforeId}) / 사전신고 API | 사후신고 API 권장 | AS-IS도 사후 Controller·Mapper가 처리 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 기준선 | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/bcsafter/CpclBcsAfterMapper.xml | MyBatis | CpclBcsAfterMapper | 10 (+selectKey 2) | **PL/SQL 익명 블록(BEGIN…END;)**, LISTAGG WITHIN GROUP, NVL, TO_CHAR/TO_DATE, SUBSTR(…,0,6), SYSDATE, `\|\|`, MAX+1 | save는 서비스에서 INSERT 2개로 분리, EgovMap→DTO | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsafter/CpclBcsAfterMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCL_BCS_AFTER A, TB_CPCL_BCS_BEFORE BB, _AFTER_EXMNT B, TB_COSY_CODE, USER/DEPT_HIST, 서브쿼리 _AFTER_ATDRN | list/search.do, exceldown.do (CPS_060202) | LISTAGG, NVL, TO_CHAR(TO_DATE()), SUBSTR(A.BCS_DE,0,6), LIKE 결합 | 없음 | 범위 `(A.BCS_DEPT_ID=#{sdeptId} OR A.BCS_USER_ID=#{suserId})` 고정. ORDER BY A.AFTER_ID DESC는 문자열 정렬(결함 의심) | CpclBcsAfterMapper.xml:L5-86 |
| view | select (CpclBcsAfterVO) | list와 같음 | view/modify.do (CPS_060202), popup/view.do (CPS_060203, CPW_060203), CpclBcsAfterExmntServiceImpl | NVL, TO_CHAR | 없음 | `WHERE A.AFTER_ID=#{afterId}`만. `C1.CODE_NM AS STTUS_CD_NM`이 L102·L103에 **중복 선택**(무해하지만 정리 대상) | CpclBcsAfterMapper.xml:L88-139 |
| save (selectKey) | selectKey BEFORE | TB_CPCL_BCS_AFTER | save.do | `'AGI_'\|\|MAX+1` | 없음 | | CpclBcsAfterMapper.xml:L142-144 |
| save | insert (PL/SQL 블록) | TB_CPCL_BCS_AFTER ← TB_CPCL_BCS_BEFORE, TB_CPCL_BCS_AFTER_ATDRN ← TB_CPCL_BCS_BEFORE_ATDRN | save.do (CPS_060201 사전신고 상세) | BEGIN … END; INSERT…SELECT 2문 | 없음 | 사전신고 상태·소유·중복 사후신고 검사 없음. BCS_USER_ID/DEPT_ID는 **사전신고 등록자 값을 복사**(insert와 달리 세션 사용자 아님), RGS_USER_ID만 세션. UNITY_ID/SANCTN_ID 미복사 | CpclBcsAfterMapper.xml:L141-165 |
| insert (selectKey) | selectKey BEFORE | TB_CPCL_BCS_AFTER | insert.do | `'AGI_'\|\|MAX+1` | 없음 | save와 같은 채번 SQL 중복 | CpclBcsAfterMapper.xml:L168-170 |
| insert | insert | TB_CPCL_BCS_AFTER | insert.do | NVL, REPLACE, SYSDATE | 없음 | BEFORE_AT=NVL(#{beforeAt},'N'), BEFORE_ID 요청값(존재·소유 검증 없음), **STTUS_CD_ID=#{sttusCdId}(hidden)** | CpclBcsAfterMapper.xml:L167-182 |
| update | update | TB_CPCL_BCS_AFTER | update.do | NVL, REPLACE, SYSDATE | 없음 | BCS_USER_ID/DEPT_ID를 수정자 세션 값으로 덮어씀, STTUS_CD_ID 요청값 | CpclBcsAfterMapper.xml:L184-203 |
| delete | delete | TB_CPCL_BCS_AFTER | delete.do | - | 없음 | 물리 삭제 | CpclBcsAfterMapper.xml:L205-208 |
| updateSttus | update | TB_CPCL_BCS_AFTER | sanctnAfterCall, CpclBcsAfterExmntServiceImpl | - | 없음 | 상속 URL updateSttus.do로도 호출 가능 | CpclBcsAfterMapper.xml:L211-215 |
| listAtdrn / insertAtdrn / deleteAtdrn | select / insert / delete | TB_CPCL_BCS_AFTER_ATDRN (+USER_HIST) | addViewReference, comSave, update/delete, CpclBcsAfterExmntController | NVL | 없음 | 사전신고와 동일 구조 | CpclBcsAfterMapper.xml:L218-239, L241-247, L249-252 |

- GenericMapper에 있지만 XML에 없는 id: `duplchk` → `ajaxDuplChk.do` 실패. (`save`는 있으나 의미가 "사전신고 복사"로 다름 → 상속 `ajaxSave.do`도 복사 동작을 함, 검증 포함)
- **SQL Injection 위험 (`${}`)**: 0건 (전수 검색).
- 정렬 파라미터는 사전신고 문서 6.2와 같은 확인 필요 사항 (GenericController.java:L792-806).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + 클래스 @Transactional | tx:advice `*` rollback-for=Exception / GenericServiceImpl @Transactional | CpclBcsAfterServiceImpl 전 메서드 | @Transactional 하나로 | context-transaction.xml:L26-38, GenericServiceImpl.java:L26 |
| save(복사) | mapper.save 1회 = PL/SQL 블록 안에서 INSERT 2문 | DB 블록 단위 원자성 + Spring 트랜잭션 | 서비스 메서드에서 INSERT 2개(본문, 참석자) 호출 | CpclBcsAfterServiceImpl.java:L42-46 |
| insert | super.insert(첨부 → 결재ID → insert → 결재 저장) → comSave(참석자) | 단일 트랜잭션 | 유지 | CpclBcsAfterServiceImpl.java:L48-53 |
| update | deleteAtdrn → exmntDelete(검토 delete, 검토결재 deleteSanctnAll, 검토첨부 deleteFile) → comSave → super.update | 단일 트랜잭션, 파일 삭제는 롤백 불가 | 파일 삭제 커밋 후 처리 | CpclBcsAfterServiceImpl.java:L55-61, L71-82 |
| delete | deleteAtdrn → exmntDelete → super.delete | 동일 | 동일 | CpclBcsAfterServiceImpl.java:L63-68 |
| 결재 사후 처리 | 상태 매핑 → updateSttus → 005면 메일 스레드 시작(커밋 전) | 결재 트랜잭션 내부 | 커밋 후 비동기 | CpclBcsAfterServiceImpl.java:L104-144 |
| Controller 예외 삼킴 | save 실패해도 modify.do로 리다이렉트(실패 메시지 Flash) — 세션 VO의 afterId가 비어 있으면 빈 수정화면이 열릴 수 있음 (확인 필요) | | 오류 응답 반환 | CpclBcsAfterController.java:L60-72 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 사후신고 ID (AFTER_ID) | selectKey `'AGI_'\|\|MAX(숫자부)+1` (save·insert 두 곳에 같은 SQL) | TB_CPCL_BCS_AFTER | 시퀀스 등 단일 채번 컴포넌트, 'AGI_n' 유지 (CpclBcsAfterMapper.xml:L142-144, L168-170) |
| 참석자 순번 | 화면 배열 인덱스+1 / 복사 시 원본 ATDRN_SN 그대로 | TB_CPCL_BCS_AFTER_ATDRN | 유지 |
| 결재 ID / UNITY_ID | 결재·파일 공통 | 확인 필요 | 공통 모듈 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/bcsafter/*")` (CpclBcsAfterController.java:L29). 뷰 `tilessub/cpcl/bcsafter/CpclBcsAfter{List|View|Regist}`, 팝업 `tilespopup/cpcl/bcsafter/CpclBcsAfterPopupView`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list (addReference: srchYy=현재연도) | /cpcl/bcsafter/list.do | GET/POST | String(뷰) | CpclBcsAfterList | 메뉴 진입, Regist 목록 버튼 (CPS_060202) | GET /api/cpcl/bcs/after-reports?page&size&srch… | 변경 | GenericController.java:L143-164, CpclBcsAfterController.java:L37-42, CpclBcsAfterRegist.jsp:L182 |
| 상속 search | /cpcl/bcsafter/search.do | GET/POST | String(뷰) | 동일 | List L45, View L130 | 위와 동일 | 변경 | CpclBcsAfterList.jsp:L45 |
| 상속 view (addViewReference: ilist/elist) | /cpcl/bcsafter/view.do | GET/POST | String(뷰) | CpclBcsAfterView | List L116, insert/update 후 리다이렉트 | GET /api/cpcl/bcs/after-reports/{afterId} | 변경 | GenericController.java:L203-218, CpclBcsAfterController.java:L44-51 |
| 상속 regist | /cpcl/bcsafter/regist.do | GET/POST | String(뷰) | CpclBcsAfterRegist | List L54, View L131 | 제거 | 제거 | |
| 상속 modify | /cpcl/bcsafter/modify.do | GET/POST | String(뷰) | CpclBcsAfterRegist | View L133, **save.do 성공 후 리다이렉트(CPS_060201 → CPS_060202 전환)** | 상세 API 재사용 | 제거 | GenericController.java:L246-261, L850 |
| 상속 insert | /cpcl/bcsafter/insert.do | POST | ModelAndView(Redirect) | redirect view.do | Regist L348, L353 (임시저장 001 / 상신 003) | POST /api/cpcl/bcs/after-reports | 변경 | GenericController.java:L308-332 |
| 상속 update | /cpcl/bcsafter/update.do | POST | ModelAndView(Redirect) | redirect view.do | Regist L348, L353 | PUT /api/cpcl/bcs/after-reports/{id} | 변경 | GenericController.java:L343-367 |
| 상속 delete | /cpcl/bcsafter/delete.do | POST | ModelAndView(Redirect) | redirect list.do | View L134 | DELETE /api/cpcl/bcs/after-reports/{id} | 변경 | GenericController.java:L407-424 |
| **오버라이드** save | /cpcl/bcsafter/save.do | POST | ModelAndView(Redirect) | 사전신고 복사 → setSelectedMenuId("CPS_060202") → redirect /cpcl/bcsafter/modify.do + Flash. 부모와 달리 validateCheck 없음 | 사전신고 상세 "사후신고 등록" (CPS_060201) | POST /api/cpcl/bcs/after-reports/from-before/{beforeId} → 201 + afterId (프론트가 사후신고 수정화면으로 라우팅) | 변경 | CpclBcsAfterController.java:L53-73, CpclBcsBeforeView.jsp:L127-129 |
| **오버라이드** exceldown | /cpcl/bcsafter/exceldown.do | POST | void | xlsx 13컬럼(bcsDe, bcsPlace, bcsSj, udstdprcpColsnAt, atdrnCnt, atdrnStr, exmntOpn, updDt, bcsDeptId, bcsDeptNm, bcsUserId, bcsUserNm, sttusCdNm), service.list 전체 | List L56 | GET /api/cpcl/bcs/after-reports/excel | 변경 | CpclBcsAfterController.java:L76-103 |
| **추가** popubView | /cpcl/bcsafter/popup/view.do | POST | String(뷰) | CpclBcsAfterPopupView (POPUP_TITLE) | 현황 목록 사후신고 "보기" (CPS_060203, CPW_060203) | 상세 API 재사용 | 변경 | CpclBcsAfterController.java:L105-120, CpclBcsStatsList.jsp:L147-151 |

- 공통 include: `/goPagination.do`, `/sanctn/incSanctnLine.do`, `/sanctn/incSanctn.do`, `/file/fileUpload.do`, `/file/fileList.do`.
- 등록 화면이 호출하는 다른 Controller URL: `/cpcl/bcsbefore/popup/list.do`, `/cpcl/bcsbefore/ajaxView.do` (CpclBcsBefore 문서 7.1).

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do, ajaxView.do | 목록/상세 | 동작함 | 제거 |
| ajaxSave.do | save | 부모 ajaxSave → service.save(오버라이드) → **사전신고 복사**가 실행됨(검증 후) | 제거 |
| updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | 요청 sttusCdId로 임의 상태 변경 가능, 리소스 미등록 | 제거, 즉시 차단 권장 |
| ajaxDuplChk.do | 중복 체크 | XML 없음 → 실패 | 제거 |
| ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON CUD | 동작함, 리소스 미등록 | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 미사용 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/bcsafter/{동작}.do | /api/cpcl/bcs/after-reports REST. 현황 팝업용 상세는 메뉴 공통 |
| 메뉴 전환 | 서버가 LoginVO.selectedMenuId를 "CPS_060202"로 변경 | 서버는 메뉴 상태를 바꾸지 않음. 프론트가 생성된 afterId로 사후신고 화면 이동 |
| 요청 파라미터 | VO + 세션, 참석자 병렬 배열 | JSON DTO, attendees 배열 |
| 응답 / 오류 | JSP·Redirect·Flash / 예외 삼킴 | { code, message, data } / ProblemDetail |
| 상태 전이 | hidden sttusCdId | 서버 결정 (action) |
| 사전신고 연결 검증 | 화면에서만 (beforeAt=Y이면 beforeId 필수) | 서버에서 beforeAt=Y ↔ beforeId 필수, 해당 사전신고가 본인 범위·완료 상태인지 검증 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 확인, selectedMenuId 세션 저장, 시스템 로그 | *.do | Interceptor/AOP | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L94-160, L169-215 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | suserId, sdeptId, sttusCdId, beforeId, exmntSanctnId, exmntUnityId 모두 바인딩 | 이 Controller | DTO 제한 | CpclBcsAfterController.java:L122-127 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice |
| save/popup/view try/catch 삼킴 | CpclBcsAfterController.java:L65-69, L113-117 | 예외 전파 |
| sanctnAfterCall 래핑 | CpclBcsAfterServiceImpl.java:L139-143 | 업무 예외 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist `/file/fileUpload.do` include (pfileUnityId=${cpclBcsAfterVO.unityId}), insert/update 시 comFile "S" | 공통 설정 (확인 필요) | 공통 업로드 API (CpclBcsAfterRegist.jsp:L174-176) |
| 첨부 조회 | View/PopupView `/file/fileList.do` | - | 공통 API |
| 복사 등록 시 첨부 | 사전신고 첨부(UNITY_ID)는 복사하지 않음 | - | AS-IS와 같게 복사 안 함 (업무 확인 필요) |
| 검토 첨부 삭제 | update/delete 시 요청 바인딩 exmntUnityId로 deleteFile | - | DB 재조회 값 사용 (CpclBcsAfterServiceImpl.java:L79-81) |
| 엑셀 | 오버라이드 exceldown, ExcelUtil(XSSF) 13컬럼. 헤더에 같은 메시지 키(cpw.cl.bcs.atdrnCnt, bcsDeptId, bcsUserId)를 두 컬럼씩 사용 | 건수 제한 없음 | SXSSF, 헤더 구분 표기 개선 여부 확인 (CpclBcsAfterController.java:L79-102) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. save 후 modify가 세션 VO에 의존하는 흐름을 "생성 응답의 afterId로 재조회"로 바꿈 |
| 메뉴 컨텍스트 | 서버의 setSelectedMenuId 제거, 시스템 로그 메뉴ID는 요청 헤더/파라미터로 전달 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | TB_COSY_RSC 10개: CPS_060202_01~09(list, search, view, regist, modify, insert, update, delete, exceldown), _10 popup/view — 모두 SECU_AT=Y, 메뉴 **CPS_060202**에만 연결 | 신규 API 권한 데이터 등록 | INSERT_CPSOL_MENU.sql:L1284-1293, L2719-2728 |
| **save.do 미등록** | 사전신고 화면이 호출하는 `/cpcl/bcsafter/save.do`는 TB_COSY_RSC에 없음 → 메뉴 권한 검사 없이 로그인 사용자 누구나 호출 가능 | 복사 등록 API는 CPS_060201 또는 CPS_060202 권한 + 사전신고 소유 검증 | INSERT_CPSOL_MENU.sql:L1284-1293 (save.do 없음), context-security.xml:L106-133 |
| 메뉴별 권한 문제 | popup/view.do는 CPS_060202 권한 필요 → CPW_060203 전용 사용자 접근거부 가능. 초기 데이터에서 ROLE_ADMIN/MANAGE/CNFIT는 CPW·CPS 모두 보유 | 조회 API를 사용 메뉴 4개 공통 권한으로 | INSERT_CPSOL_MENU.sql:L1293, L3112-3125 |
| 세션 사용자 | CommonVO.suserId/sdeptId | 서버 주입 | CommonVO.java:L126, L135 |
| 사용자 ID 위조 | DISALLOWED_FIELDS 빈 배열 → suserId/sdeptId 바인딩으로 등록자 위조·목록 범위 변경 (확인 필요) | DTO 제한 | CpclBcsAfterController.java:L122-127 |
| **데이터 권한(IDOR)** | view/modify/update/delete/popup/view는 afterId만으로 처리. save.do는 임의 beforeId(타 부서·미완료 포함)를 복사 가능, insert의 beforeId도 검증 없음 | 서버 소유·상태 검증 | CpclBcsAfterMapper.xml:L138, L151-156, L176, L202, L207 |
| **상태 위조** | insert/update가 hidden sttusCdId 저장 → 007(완료) 직접 저장 가능 | 서버 결정 | CpclBcsAfterMapper.xml:L178, L199, CpclBcsAfterRegist.jsp:L12, L311 |
| **검토 결재·첨부 삭제 위조** | 요청 바인딩 exmntSanctnId/exmntUnityId로 삭제 호출 | DB 값 사용 | CpclBcsAfterServiceImpl.java:L71-82 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] save.do 리소스 미등록 + 사전신고 소유·상태 미검증 (8.1)
- [ ] IDOR, 상태 위조, suserId/sdeptId 위조, 검토 결재·첨부 ID 위조 (8.1)
- [ ] 미등록 상속 URL(updateSttus.do, ajaxSave.do, ajaxInsert/Update/Delete.do) (7.1 B)
- [ ] CSRF: 상태 변경 URL GET/POST 허용
- [ ] XSS: 입력 HTMLTagFilter, 출력 `<c:out>`, 선택 팝업 결과 clearXSS (CpclBcsAfterRegist.jsp:L240-242, L265, L293)
- [ ] 참석자 실명 노출 — 개인정보 접속기록 대상 여부 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcl/bcsafter에 @Scheduled, Quartz, JobLauncher 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 연동 (사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 양방향(내부) | 공통 서비스 + 리플렉션 콜백 | 결재종류 `CPW_00313`(대외활동 사후신고 등록, STTUS_CLASS_NM=CpclBcsAfterServiceImpl, sanctnAfterCall). 저장 시 GenericServiceImpl이 getSanctnId/comSanctn("S") 호출 — 연결 파라미터 `afterId=…`(CpclBcsAfterVO.getCnncParam), 상태 플래그 getSanctnSttusCdId(003이면 true). 결재 처리 후 SanctnServiceImpl이 `context.getBean("cpclBcsAfterServiceImpl")` + `getDeclaredMethod("sanctnAfterCall")` 호출 → COM_011_00n → COM_023_00n 매핑 후 updateSttus. 복사 등록(save.do)은 결재를 만들지 않고 이후 수정·상신 시 결재 생성 | 이벤트 | 결재 콜백 인터페이스로 교체, 리플렉션·요청 파라미터 의존 제거 | CpclBcsAfterVO.java:L15-25, CpclBcsAfterServiceImpl.java:L104-128, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73-158, L670-712, blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L124 |
| 승인요청 알림 메일 | 이해상충방지 담당자(CGI_001) | 송신 | SMTP (TrsmUtil) | 상태 005 → trsmChrgUserArr("CGI_001") → setTrsm("CPW_309") → new Thread().start() (커밋 전) | 이벤트 | 커밋 후 비동기 메일, 알림종류 CPW_309 유지 | CpclBcsAfterServiceImpl.java:L130-137, INSERT_CPSOL_BASIS.sql:L237, L399, L419 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg/getExceptionMsg (CpclBcsAfterController.java:L66-68, L114-116) | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog — save.do 처리 중 setSelectedMenuId("CPS_060202")로 바꾼 뒤 postHandle이 세션 메뉴ID를 기록하므로, CPS_060201 화면에서 실행한 복사 등록이 CPS_060202 메뉴로 기록될 수 있음 (확인 필요) | 메뉴ID를 요청 값으로 명시 기록 (CustomInterceptor.java:L127-160) |
| 개인정보 접속기록 | 참석자 실명 — 대상 여부 확인 필요 | |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 사후신고 목록·엑셀 응답 시간 | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 동시 등록·복사 시 AFTER_ID 중복 없음 | 0건 | 동시성 테스트 |
| NF-003 | 정합성 | 복사 등록 시 본문·참석자가 함께 저장되거나 함께 실패 | 부분 저장 0건 | 장애 주입 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록(사전신고 연결 Y/N), 복사 등록, 수정(검토정보 초기화), 삭제, 결재 콜백, 알림 | 분기 100% |
| API 비교 테스트 | 메뉴별 시나리오(CPS_060202 CRUD, CPS_060201 복사, CPS_060203·CPW_060203 팝업) | 데이터 일치 |
| SQL 결과 비교 | 10개 SQL (save는 분리 후 결과 비교) | 100% 일치 |
| 통합 테스트 | 사전신고 완료 → 복사 → 수정·상신 → 결재 → 승인요청 → 검토 → 현황 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 실사용 기능(목록·상세·등록·수정·삭제·엑셀·복사 등록)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부·결재 서비스를 조합으로 호출한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·egov @Mapper·egov 예외·EgovMessageSource를 표준으로 바꾼다 | 5.1 | TC-EGV-003 | |
| REQ-EGV-004 | 사전/사후 복제 코드 처리 방침을 CpclBcsBefore와 같게 정한다 | 5.3 | TC-EGV-004 | |
| REQ-DAT-001 | SQL 10개(list, view, save, insert, update, delete, updateSttus, listAtdrn, insertAtdrn, deleteAtdrn)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | save의 PL/SQL 익명 블록을 서비스 트랜잭션 안의 INSERT 2개(본문 복사, 참석자 복사)로 바꾼다 | 6.2 save, 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | AFTER_ID 채번을 단일 컴포넌트로 통합(save·insert 공용)하고 동시성을 보장하며 'AGI_n' 형식을 유지한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 복사 등록 시 등록자·부서는 사전신고 값, RGS_USER_ID는 실행자, 상태 001, 첨부·결재 미복사인 AS-IS 규칙을 유지한다 (업무 확인 후) | 6.2 save | TC-DAT-004 | |
| REQ-DAT-005 | view SQL의 중복 컬럼(STTUS_CD_NM)을 정리하고 목록 정렬 기준(문자열/숫자)을 정한다 | 6.2 | TC-DAT-005 | |
| REQ-WEB-001 | 사후신고 목록 API(기간·검색유형·이해상충여부·상태, 본인 부서·본인 범위, 페이징)를 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API는 메뉴 공통 1벌로 CPS_060202 상세·수정, CPS_060203·CPW_060203 팝업, 사후신고 검토 프로그램이 함께 사용한다 (사전신고 제목 beforeSj, 참석자, 검토정보 포함) | 공유 현황, 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 복사 등록 API(POST /after-reports/from-before/{beforeId})는 생성된 afterId를 반환하고, 서버의 메뉴 전환(setSelectedMenuId)은 제거한다 | 7.1 save, 7.2 | TC-WEB-003 | |
| REQ-WEB-004 | 등록·수정 API는 beforeAt=Y이면 beforeId 필수를 서버에서 검증하고, 참석자 배열을 저장하며, 상태는 action으로 서버가 정한다 | 7.2, 8.1 | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 API는 AS-IS 13개 컬럼·헤더·파일명을 유지하고 스트리밍으로 생성한다 | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | validator 규칙(bcsSj, bcsDe, bcsPlace, udstdprcpColsnAt 필수, maxByte, date)을 Bean Validation으로 옮기고 복사 등록에는 적용하지 않는 AS-IS 차이를 명시한다 | validator/cpcl/bcsafter/CpclBcsAfter.xml:L9-35, 7.1 save | TC-WEB-006 | |
| REQ-WEB-007 | 미사용 상속 URL(listAll, ajax*, ajaxSave, updateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-007 | |
| REQ-SEC-001 | 조회 API는 사용 메뉴 4개(CPS_060202, CPS_060201, CPS_060203, CPW_060203) 공통 권한, 변경 API는 CPS_060202, 복사 등록은 CPS_060201 또는 CPS_060202 권한으로 분리하고 모든 API를 권한 데이터에 등록한다 (AS-IS save.do 미등록 해소) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 복사 등록은 사전신고가 본인 부서·본인 건이고 상태가 완료(COM_023_007)일 때만 허용한다 | 8.1 IDOR | TC-SEC-002 | |
| REQ-SEC-003 | 상세·수정·삭제에 소유(부서)·상태 서버 검증을 둔다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 등록자·부서·상태·검토결재ID·검토첨부ID는 인증 정보·DB 값으로만 정한다 | 8.1 | TC-SEC-004 | |
| REQ-INT-001 | 결재 콜백을 인터페이스로 바꾸고 결재종류 CPW_00313 상태 매핑을 유지한다 | 10 | TC-INT-001 | |
| REQ-INT-002 | 승인요청 알림(CPW_309)을 커밋 후 비동기로 보낸다 | 10 | TC-INT-002 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 남기고, 메뉴ID는 실제 호출 화면 기준으로 기록한다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 복사 등록**: save.do는 CPS_060201(사전신고) 화면이 호출하지만 CPS_060202 메뉴로 강제 전환한다. 사후신고 측에서 save 시그니처·리다이렉트·메뉴ID를 바꾸면 사전신고 상세의 "사후신고 등록" 버튼이 깨지고, 사전신고 측에서 상태 코드·버튼 조건을 바꾸면 복사 대상이 달라짐 | 상 | 중 | 복사 등록 API 계약을 두 화면 공통으로 고정, 통합 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 상세 SQL**: view/listAtdrn을 사후신고 상세, 현황 팝업(CPS/CPW), 사후신고 검토(CpclBcsAfterExmnt)가 공유. 필드 변경 시 동시 영향 | 상 | 중 | 상세 DTO 계약 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — VO**: CpclBcsAfterVO를 CpclBcsStatsVO·CpclBcsAfterExmntVO가 상속하고, 자신은 CpclBcsBeforeVO를 상속. 부모(사전신고) VO 변경이 그대로 전파 | 중 | 중 | 프로그램별 DTO 분리 | |
| RSK-004 | **공유로 인한 변경 영향 — 권한**: popup/view가 CPS_060202에만 연결, save.do는 미등록. TO-BE에서 메뉴별 권한을 엄격히 하면 현황(CPW) 팝업과 사전신고 복사가 동작하지 않음 | 중 | 중 | REQ-SEC-001 | |
| RSK-005 | 사전/사후 복제 코드 한쪽만 수정 | 중 | 상 | REQ-EGV-004 | |
| RSK-006 | save.do 미등록·검증 부재로 타 부서·미완료 사전신고 복사 | 상 | 중 | REQ-SEC-002 | |
| RSK-007 | PL/SQL 블록 분리 시 부분 저장 | 중 | 하 | REQ-DAT-002 + NF-003 | |
| RSK-008 | 결재 콜백 리플렉션 런타임 실패 | 상 | 중 | REQ-INT-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 하나의 사전신고에 사후신고 여러 건 허용 여부 (AS-IS는 제한 없음, AFTER_CNT로 건수만 표시) | 6.2 save | 업무 담당 | | 미결 | |
| 3 | 복사 등록 시 등록자를 사전신고 등록자로 둘지 실행자로 둘지 | 6.2 save | 업무 담당 | | 미결 | |
| 4 | 운영 DB 권한 — CPW_060203 사용자의 CPS_060202 popup/view 권한 | 8.1 | 운영팀 | | 미결 | |
| 5 | save 실패 시 modify.do 리다이렉트 화면 동작 | 6.3 | 개발팀 | | 미결 | |
| 6 | suserId/sdeptId 바인딩이 세션 값을 덮어쓰는지 | 8.1 | 개발팀 | | 미결 | |
| 7 | 라이브러리 버전 | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclBcsAfterController extends GenericController | BcsAfterReportController (@RestController, /api/cpcl/bcs/after-reports) |
| save.do 오버라이드 + setSelectedMenuId + redirect modify.do | POST /after-reports/from-before/{beforeId} → 201 {afterId} |
| CpclBcsAfterServiceImpl extends GenericServiceImpl | BcsAfterReportService + SanctnCallback |
| `<insert id="save">` BEGIN…END | Mapper 메서드 2개 (copyFromBefore, copyAttendeesFromBefore) |
| CpclBcsAfterVO extends CpclBcsBeforeVO | 요청/응답/검색 DTO 분리 (beforeAt, beforeId, beforeSj 포함) |
| Tiles 뷰 4개 | 제거 |
| new Thread(TrsmUtil) | 커밋 후 비동기 메일 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접, setSelectedMenuId)
- [x] EgovBizException, BaseException, EgovMap
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 검색: 0건
- [x] Oracle 종속: PL/SQL 블록, LISTAGG, NVL, TO_CHAR, TO_DATE, SUBSTR, REPLACE, SYSDATE
- [x] 뷰 반환: list/view/regist/modify/popubView, Redirect: save/insert/update/delete
- [x] 배치 0건 / 연계: 결재 모듈, 메일

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO 분리, Mapper XML 이관(save 분리, 채번 통합)
2. 서비스: 등록/수정/삭제/복사 등록(검증 포함), 결재 콜백, 커밋 후 알림
3. REST Controller (권한: 조회 메뉴 4개 공통 / 변경 CPS_060202 / 복사 CPS_060201·CPS_060202)
4. CpclBcsBefore(선택·복사)·CpclBcsStats(팝업)·CpclBcsAfterExmnt(검토) 연동 테스트
5. AS-IS 비교 테스트
