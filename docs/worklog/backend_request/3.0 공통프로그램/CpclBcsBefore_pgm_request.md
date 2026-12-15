# CpclBcsBefore 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.13)

`CpclBcsBeforeController` (`@RequestMapping("/cpcl/bcsbefore/*")`)는 대외활동 **사전신고** 프로그램이다. 사용 메뉴는 4개이고, 진입 메뉴는 현업 사전신고(CPS_060201) 하나이며 나머지 3개 메뉴는 팝업으로 호출한다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_060201 | 현업 > 대외활동 관리 > 사전신고 | 현업 CPS | 진입 (메뉴 메인 RSC `CPS_060201_01` = /cpcl/bcsbefore/list.do) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsbefore/CpclBcsBeforeList.jsp:L47, L58, L59, L123 / CpclBcsBeforeView.jsp:L121-125 / CpclBcsBeforeRegist.jsp:L153, L245, L249 |
| CPS_060202 | 현업 > 대외활동 관리 > 사후신고 | 현업 CPS | 팝업 (사후신고 등록 화면에서 "사전신고 선택") + 호출(ajax) | /cpcl/bcsbefore/popup/list.do, /cpcl/bcsbefore/popup/search.do, /cpcl/bcsbefore/ajaxView.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsafter/CpclBcsAfterRegist.jsp:L232-235 → CpclBcsBeforePopupList.jsp:L39, L93-101 |
| CPS_060203 | 현업 > 대외활동 관리 > 대외활동 신고현황 | 현업 CPS | 팝업 (현황 목록의 사전신고 "보기") | /cpcl/bcsbefore/popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsstats/CpclBcsStatsList.jsp:L107, L141-145 |
| CPW_060203 | 관리부서 > 대외활동 관리 > 대외활동 신고현황 | 관리부서 CPW | 팝업 (같은 CpclBcsStatsList.jsp를 공유) | /cpcl/bcsbefore/popup/view.do | 위와 같음 (CpclBcsStatsController.mngList가 같은 List 뷰를 반환: blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsController.java:L43-64) |

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L104-107 (CPW_0602xx), L242-245 (CPS_0602xx). URL 리소스 등록: 같은 파일 L1263-1275 (CPS_060201_01~13), 메뉴-리소스 연결 L2698-2710.

### 메뉴별 동작 분기 (같은 URL·같은 SQL을 다른 조건으로 사용)

| 구분 | 진입 메뉴 | 분기 지점 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 목록 SQL `list` 공유 | CPS_060201 목록 / CPS_060202 사전신고 선택 팝업 | popupList가 `srchSttusCdId="COM_023_007"`(완료) 강제, 페이지 크기 10 고정 | 일반 목록은 모든 상태, 팝업은 완료 건만. 두 경우 모두 SQL이 **본인 부서 또는 본인 등록 건**만 조회 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeController.java:L82-101 (L89), blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsbefore/CpclBcsBeforeMapper.xml:L56, L78-80 |
| 상세 SQL `view` 공유 | CPS_060201 상세·수정 / CPS_060203·CPW_060203 팝업 상세 / CPS_060202 ajaxView | 화면별로 뷰만 다름(tilessub 상세, tilespopup 팝업, jsonView) | `view` SQL에 부서·사용자 조건이 없음 → 관리부서(CPW)도 타 부서 건 조회 가능. 반대로 현업도 ID만 알면 타 부서 건 조회 가능 | CpclBcsBeforeMapper.xml:L84-132 (L131), CpclBcsBeforeController.java:L103-118, GenericController.java:L203-218, L515-526 |
| 상세 화면 버튼 | CPS_060201 | `calBtn`(상태 003/005/007이면 false), `sttusCdId eq 'COM_023_007'`이면 "사후신고 등록" 버튼 → **/cpcl/bcsafter/save.do**(다른 Controller) | 버튼 숨김만 있고 서버 검증 없음 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeVO.java:L66-72, CpclBcsBeforeView.jsp:L123-129 |
| 팝업 상세 표시 항목 | CPS_060203 / CPW_060203 | 상태 006/007일 때 검토의견, 006일 때 검토자 표시 | JSP 조건부 표시만 | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsbefore/CpclBcsBeforePopupView.jsp:L105-118 |

### 사전/사후 프로그램 교차 참조 (No.12 CpclBcsAfter, No.37 CpclBcsStats와 함께 읽을 것)

| 항목 | 내용 | 출처 |
|---|---|---|
| 코드 복제 | CpclBcsAfterServiceImpl은 이 ServiceImpl을 `Before→After`, `beforeId→afterId`로 치환한 복제본. diff 결과 차이는 (1) After에만 `save()` 오버라이드 추가, (2) 알림 종류 `CPW_307`↔`CPW_309` 두 가지뿐. Controller도 addReference/addViewReference/exceldown/popup/view가 같은 구조이며 Before에만 popup/list, After에만 save 오버라이드가 있음. Mapper XML의 list/view/update/delete/updateSttus/listAtdrn/insertAtdrn/deleteAtdrn도 테이블명만 다른 복제 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeServiceImpl.java:L1-137 vs blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterServiceImpl.java:L1-146 |
| VO 상속 | `CpclBcsBeforeVO`(366줄) ← `CpclBcsAfterVO` ← `CpclBcsStatsVO`, `CpclBcsAfterExmntVO` / `CpclBcsBeforeVO` ← `CpclBcsBeforeExmntVO`. 이 VO를 고치면 5개 프로그램(사전·사후·현황·사전검토·사후검토)이 함께 영향받음 | CpclBcsBeforeVO.java:L6, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterVO.java:L6, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsVO.java:L6, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeExmntVO.java:L3 |
| 데이터 의존 | `list`/`view`가 TB_CPCL_BCS_AFTER를 COUNT(AFTER_CNT). 사후신고 `save`(복사 등록)가 TB_CPCL_BCS_BEFORE / _ATDRN을 SELECT-INSERT로 복사. 현황 `list`가 TB_CPCL_BCS_BEFORE를 FULL OUTER JOIN | CpclBcsBeforeMapper.xml:L23, L102 / blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsafter/CpclBcsAfterMapper.xml:L141-165 / blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsstats/CpclBcsStatsMapper.xml:L41, L76-145 |
| 이 프로그램을 쓰는 다른 프로그램(범위 밖, 의존만) | CpclBcsBeforeExmntController(CPW_060201 사전신고 검토관리)가 `CpclBcsBeforeService.listAtdrn` 호출. CpclBcsBeforeExmntServiceImpl이 `CpclBcsBeforeMapper.updateSttus`, `view` 호출. 이 ServiceImpl은 반대로 `CpclBcsBeforeExmntMapper.delete` 호출 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeExmntController.java:L31, L47-48, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeExmntServiceImpl.java:L21, L40, L44, L82, CpclBcsBeforeServiceImpl.java:L22-23, L64 |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclBcsBeforeController (사용 메뉴 4개) / 프로그램: CpclBcsBefore (CpclBcsBeforeController, CpclBcsBeforeService, CpclBcsBeforeServiceImpl, CpclBcsBeforeMapper, CpclBcsBeforeVO, CpclBcsBeforeMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 5개(List, View, Regist, PopupList, PopupView)는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclBcsBeforeController(126줄), CpclBcsBeforeService(14줄), CpclBcsBeforeServiceImpl(137줄), CpclBcsBeforeMapper(21줄), CpclBcsBeforeVO(366줄), CpclBcsBeforeMapper.xml(218줄, SQL 9개 + selectKey 1개), validator/cpcl/bcsbefore/CpclBcsBefore.xml(44줄) |
| 제외 범위 | CpclBcsBeforeExmnt*(사전신고 검토관리, CPW_060201 — 별도 프로그램, 의존만 기술), 공통 베이스(GenericController/GenericServiceImpl), 결재 공통(com.tyli.cpms.cosy.sanctn), 첨부파일 공통(FileService), 알림 발송(TrsmUtil) |
| 전환 원칙 | 업무 로직(사전신고 작성→결재→승인요청→관리부서 검토, 참석자 내부/외부 관리, 수정 시 검토정보 초기화)은 유지하고 프레임워크만 전환. 사후신고·현황·검토 프로그램과 공유하는 조회 API는 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPCL_BCS_BEFORE, TB_CPCL_BCS_BEFORE_ATDRN, TB_CPCL_BCS_BEFORE_EXMNT) 변경 없음 |
| 제약 사항 | 사후신고 등록(CPS_060202)의 사전신고 선택 팝업, 신고현황(CPS_060203·CPW_060203)의 상세 팝업이 이 프로그램에 의존 → 같은 일정으로 전환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| BCS (대외활동) | 외부 인사와의 접촉 활동. 사전신고(BEFORE) → 사후신고(AFTER) |
| ATDRN (참석자) | ATDRN_TY: I=내부(사용자 ID 보유), E=외부(이름만) |
| EXMNT (검토) | 관리부서(CPW_060201)의 검토 의견·결재. TB_CPCL_BCS_BEFORE_EXMNT |
| 업무상태 COM_023 | 001 작성, 002 회수, 003 진행, 004 반려, 005 승인요청, 006 승인반려, 007 완료 (blueit/cpms/DATABASE 공통코드 INSERT, TB_COSY_CODE COM_023_001~007) |
| 결재상태 COM_011 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료, 006 승인반려 |
| UDSTDPRCP_COLSN_AT | 이해상충여부 (Y/N) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclBcsBeforeController.java:L7-8, CpclBcsBeforeServiceImpl.java:L5-6 (javax.annotation.Resource, javax.servlet) |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 (tilessub, tilespopup) | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSFWorkbook (ExcelUtil) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164, L200 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclBcsBeforeVO.class)` — 목록·상세·수정 사이에 VO를 세션 보관 (CpclBcsBeforeController.java:L27). 선택 메뉴 ID도 LoginVO(세션)에 보관 (CustomInterceptor) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.bcsbefore (대상) | 사전신고 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | 같은 패키지에 Exmnt 5개 클래스(범위 밖) 공존 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 |
| com.tyli.cpms.cosy.sanctn | 결재 | SanctnService | GenericServiceImpl이 호출, 결재 후 sanctnAfterCall 리플렉션 호출 |
| com.tyli.cpms.cobz.jobchrg / cosy.util.TrsmUtil | 담당자 조회 / 메일 알림 | 2 | 승인요청 시 이해상충방지 담당자(CGI_001)에게 알림 |
| sqlmap/mappers/oracle/cpcl/bcsbefore | MyBatis XML | 1 (대상) | CpclBcsBeforeMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 564줄 | Controller 126, Service 14, ServiceImpl 137, Mapper 21, VO 366 |
| Controller 수 / URL 수 | 1 / 추가 3개(popup/list, popup/search, popup/view) + 상속 URL 28개(exceldown 오버라이드 포함) | 화면 실사용 URL 13개 (7.1 참조) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 9 (select 3, insert 2, update 2, delete 2) + selectKey 1 | MyBatis |
| Spring 설정 XML 수 | 0 (전용 없음) | |
| JSP 수 | 5 | CpclBcsBeforeList/View/Regist/PopupList/PopupView |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclBcsBeforeController.java:L22-23, CpclBcsBeforeServiceImpl.java:L15-16 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclBcsBeforeMapper.java:L9-11, CpclBcsBeforeServiceImpl.java:L17 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | CpclBcsBeforeController.java:L90-91 (popupList) |
| 4 | Apache POI | 미확인 | 엑셀 다운로드(ExcelUtil) | POI 최신(SXSSF) | 최신 | 변경 | ExcelUtil.java:L50-56 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 6 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpcl/bcsbefore/CpclBcsBefore.xml |
| 7 | commons-email / javax.mail (간접) | 미확인 | 승인요청 알림 메일 (TrsmUtil) | spring-boot-starter-mail | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L14-17 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |
| javax.mail / commons-email | 미확인 | Jakarta 미지원 | jakarta.mail (spring-boot-starter-mail) | TrsmUtil.java:L14-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import에 비공개 jar 없음 (검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 제목/내용/장소/참석자 비고 입력에 적용 | React 출력 이스케이프 또는 필터 재등록 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | ServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-security.xml | secured-object-config sqlRolesAndUrl | TB_COSY_RSC 기반 URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L106-133 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |
| tiles/layout.xml | tilessub/**, tilespopup/** | 뷰 이름 → JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L48-50 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.bcs.before.info | 대외활동 사전신고 정보 | 팝업 제목·엑셀 파일명 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1975 |
| message-common.properties | cpw.cl.bcs.bcsDe, bcsPlace, bcsSj, udstdprcpColsnAt, afterCnt, atdrnCnt, exmntOpn, bcsDeptId, bcsUserId | (엑셀 헤더) | 엑셀 컬럼명 | messages.properties | CpclBcsBeforeController.java:L55-69 |
| globals 등 | sanctnLogicAt | 확인 필요 | 결재 진행/완료 시 저장·삭제 차단 여부 | application.yml | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L116 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclBcsBeforeVO, CpclBcsBeforeService> (사내 공통, eGov 의존) | 상속 | CpclBcsBeforeController.java:L28 | 상속만으로 28개 URL 생성 (GenericController.java:L143-L755) | 상속 제거, 실사용 기능만 @RestController로 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpclBcsBeforeServiceImpl.java:L20, GenericServiceImpl.java:L27 | CRUD + 첨부파일(comFile) + 결재(getSanctnId/comSanctn) 공통 처리 | 상속 제거, 파일·결재 서비스를 조합으로 호출 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclBcsBeforeMapper.java:L13-14 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource | 주입(부모) | CpclBcsBeforeController.java:L55-77, L99, L116 | 메시지 | Spring MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpclBcsBeforeController.java:L93-97, L111-115, CpclBcsBeforeServiceImpl.java:L130-134 | 예외 삼킴/래핑 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMap | 파라미터/resultType | CpclBcsBeforeServiceImpl.java:L33-36, L80-89, CpclBcsBeforeMapper.xml:L5, L183 | 참석자 파라미터·목록 결과 | DTO / map-underscore-to-camel-case | 하 |
| PageBounds / PageList | 사용 | CpclBcsBeforeController.java:L90-91 | 페이징 | 페이징 DTO | 하 |
| EgovUserDetailsHelper (간접) | 정적 | CommonVO.suserId/sdeptId 기본값 = CommonUtil.getUserId()/getDeptId() (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L135, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44) | 등록자·부서, 목록 데이터 범위 | SecurityContextHolder 래퍼, 서버 주입 | 중 |
| EgovIdGnrService (간접) | 결재 ID·첨부 UNITY_ID 채번 | SanctnServiceImpl.java:L34-35, L89 (sanctnIdGnrService) | 결재 ID | 공통 결재·파일 모듈 결정 따름 | 중 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L46-47, L997-1012 | insert/update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y (사내) | 등록화면 결재선 include(sanctnKndId=CPW_00311), 상세화면 결재이력 include, 결재 완료 시 sanctnAfterCall 리플렉션 호출 | 10장 참조 | CpclBcsBeforeRegist.jsp:L15-17, CpclBcsBeforeView.jsp:L8-10 |
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 시 fileUpload.do, 상세 시 fileList.do, 검토 첨부(EXMNT_UNITY_ID) 삭제 | 공통 파일 API | CpclBcsBeforeView.jsp:L100-102, CpclBcsBeforeServiceImpl.java:L70-72 |
| 사용자 찾기 팝업 | cocm/find | Y | 내부 참석자 선택(goFindUserPopup) | 공통 사용자 검색 API | CpclBcsBeforeRegist.jsp (fn_save 내부) |
| 알림 발송 | cosy.trsm + TrsmUtil | Y | 승인요청 시 메일 | 10장 | CpclBcsBeforeServiceImpl.java:L121-128 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정) | 발주 기관 기준 확인 필요 |
| 사전/사후 복제 코드 | 각각 이관 / 공통 추상화(BcsReportService<T>) | 미결 | 두 ServiceImpl이 거의 동일(공유 현황 표). 추상화하면 한쪽만 바꾸는 요구에 취약하므로 업무 담당과 결정 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/bcsbefore/CpclBcsBeforeMapper.xml | MyBatis | CpclBcsBeforeMapper | 9 (+selectKey 1) | LISTAGG ... WITHIN GROUP, NVL, TO_CHAR/TO_DATE, SUBSTR(…,0,6), SYSDATE, `\|\|`, MAX+1 채번 | namespace 유지, EgovMap→DTO, 채번 변경 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsbefore/CpclBcsBeforeMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCL_BCS_BEFORE A, _EXMNT B, TB_COSY_CODE C1/C2, TB_COSY_PSN_USER_HIST U1/U2, TB_COSY_PSN_DEPT_HIST D1, 서브쿼리 TB_CPCL_BCS_AFTER, _ATDRN | list/search.do, exceldown.do (CPS_060201), popup/list·search.do (CPS_060202) | LISTAGG, NVL, TO_CHAR(TO_DATE()), SUBSTR(A.BCS_DE,0,6), `'%'\|\|UPPER(#{srchWrd})\|\|'%'` | 없음 | `WHERE (A.BCS_DEPT_ID=#{sdeptId} OR A.BCS_USER_ID=#{suserId})` 고정 — 데이터 범위 = 본인 부서 또는 본인. 조건 srchBgnym/srchEndym/srchTy(sj,cn,userNm,deptNm)/srchUdstdprcpColsnAt/srchSttusCdId. 행마다 COUNT 서브쿼리 2개 + LISTAGG 1개. `ORDER BY A.BEFORE_ID DESC`는 문자열 정렬이라 'BGI_9'가 'BGI_10'보다 앞에 옴(정렬 결함 의심) | CpclBcsBeforeMapper.xml:L5-82 |
| view | select (CpclBcsBeforeVO) | list와 같음 | view/modify.do (CPS_060201), popup/view.do (CPS_060203, CPW_060203), ajaxView.do (CPS_060202), CpclBcsBeforeExmntServiceImpl | NVL, TO_CHAR | 없음 | `WHERE A.BEFORE_ID=#{beforeId}`만 — 부서·사용자 조건 없음 | CpclBcsBeforeMapper.xml:L84-132 |
| insert (selectKey) | selectKey BEFORE | TB_CPCL_BCS_BEFORE | insert.do | `'BGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(BEFORE_ID,5))),0)+1)` | 없음 | MAX+1 → 동시 등록 시 PK 중복 위험 | CpclBcsBeforeMapper.xml:L135-137 |
| insert | insert | TB_CPCL_BCS_BEFORE | insert.do | REPLACE, SYSDATE | 없음 | BCS_USER_ID/DEPT_ID = 세션(#{suserId}, #{sdeptId}), **STTUS_CD_ID = #{sttusCdId}(클라이언트 hidden 값)** | CpclBcsBeforeMapper.xml:L134-149 |
| update | update | TB_CPCL_BCS_BEFORE | update.do | REPLACE, SYSDATE | 없음 | **BCS_USER_ID/BCS_DEPT_ID를 수정자 세션 값으로 덮어씀** → 같은 부서 다른 사람이 수정하면 등록자가 바뀜. STTUS_CD_ID도 요청값 | CpclBcsBeforeMapper.xml:L151-168 |
| delete | delete | TB_CPCL_BCS_BEFORE | delete.do | - | 없음 | 물리 삭제. 이미 연결된 사후신고(TB_CPCL_BCS_AFTER.BEFORE_ID) 존재 여부 검사 없음 | CpclBcsBeforeMapper.xml:L170-173 |
| updateSttus | update | TB_CPCL_BCS_BEFORE | sanctnAfterCall(결재 후), CpclBcsBeforeExmntServiceImpl(검토) | - | 없음 | 상속 URL updateSttus.do / ajaxUpdateSttus.do로도 호출 가능(화면 호출 없음) | CpclBcsBeforeMapper.xml:L176-180 |
| listAtdrn | select (EgovMap) | TB_CPCL_BCS_BEFORE_ATDRN, TB_COSY_PSN_USER_HIST | addViewReference(view/modify/popup/view/ajaxView), CpclBcsBeforeExmntController | NVL | 없음 | atdrnTy I/E로 2회 호출 | CpclBcsBeforeMapper.xml:L183-204 |
| insertAtdrn | insert | TB_CPCL_BCS_BEFORE_ATDRN | comSave (insert/update) | - | 없음 | 배열 순서대로 ATDRN_SN=i+1 | CpclBcsBeforeMapper.xml:L206-212 |
| deleteAtdrn | delete | TB_CPCL_BCS_BEFORE_ATDRN | update/delete | - | 없음 | 파라미터가 String 단일값 | CpclBcsBeforeMapper.xml:L214-217 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-19). 상속 URL `save.do`, `ajaxSave.do`, `ajaxDuplChk.do`는 호출 시 MyBatis BindingException → Controller가 삼키고 실패 메시지. TO-BE에서 만들지 않음.
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 사용 없음 (전수 검색 0건).
- **정렬 파라미터 (확인 필요)**: 목록 정렬은 CommonVO의 orderSegment/orderExpr → getSortString() → PageBounds(Order.formString)로 페이징 플러그인이 ORDER BY를 생성. 플러그인(OffsetLimitInterceptor) 소스가 저장소에 없어 이스케이프 여부 확인 불가 (GenericController.java:L792-806, sql-mapper-config.xml:L16-17).
- 데이터 범위 조건이 `list`에만 있고 `view`에는 없음 → 8.1 데이터 권한 참조.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpclBcsBeforeServiceImpl 전 메서드 | @Transactional, 조회 readOnly | context-transaction.xml:L26-38 |
| 어노테이션 중복 | GenericServiceImpl 클래스 @Transactional | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| insert 경계 | super.insert(첨부 comFile "S" → 결재ID 채번 → mapper.insert → 결재 저장 comSanctn "S") → comSave(참석자 N건 insert) | 하나의 트랜잭션 | 동일 순서 유지 | CpclBcsBeforeServiceImpl.java:L39-44, GenericServiceImpl.java:L110-120 |
| update 경계 | deleteAtdrn → exmntDelete(검토 delete + 검토결재 deleteSanctnAll + 검토첨부 deleteFile) → comSave → super.update | 하나의 트랜잭션. 디스크 파일 삭제는 롤백 안 됨 | 파일 삭제는 커밋 후 처리(이벤트) 검토 | CpclBcsBeforeServiceImpl.java:L46-52, L62-73 |
| delete 경계 | deleteAtdrn → exmntDelete → super.delete(첨부 "D", 결재 "D", mapper.delete) | 동일 | 동일 | CpclBcsBeforeServiceImpl.java:L54-59, GenericServiceImpl.java:L142-146 |
| 결재 사후 처리 | sanctnAfterCall: 상태 매핑 후 updateSttus, 005이면 `new Thread(trsmUtil).start()`로 메일 | 결재 서비스 트랜잭션 안에서 호출. **메일 스레드가 커밋 전에 시작** → 롤백돼도 메일 발송 가능 | @TransactionalEventListener(AFTER_COMMIT) + 비동기 발송 | CpclBcsBeforeServiceImpl.java:L95-135 |
| 예외 삼킴 | Controller try/catch 후 FlashAttribute 메시지 | 서비스 경계에서 예외 전파되어 롤백은 됨 | @RestControllerAdvice | GenericController.java:L320-331 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 사전신고 ID (BEFORE_ID) | selectKey `'BGI_'\|\|MAX(숫자부)+1` | TB_CPCL_BCS_BEFORE | DB 시퀀스 또는 채번 테이블+락, 'BGI_n' 형식 유지 (CpclBcsBeforeMapper.xml:L135-137) |
| 참석자 순번 (ATDRN_SN) | 화면 배열 인덱스+1 | TB_CPCL_BCS_BEFORE_ATDRN | 유지 (전체 삭제 후 재삽입 방식) |
| 결재 ID (SANCTN_ID) | SanctnService.getSanctnId → sanctnIdGnrService.getNextStringId() | 확인 필요 (context-idgen.xml) | 공통 결재 모듈 결정 따름 (SanctnServiceImpl.java:L73-100) |
| 첨부 묶음 ID (UNITY_ID) | FileService.comFile | 확인 필요 | 공통 파일 모듈 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/bcsbefore/*")` (CpclBcsBeforeController.java:L26). 뷰 이름 `tilessub/cpcl/bcsbefore/CpclBcsBefore{List|View|Regist}` (GenericController.java:L836-854, L906-915), 팝업 `tilespopup/cpcl/bcsbefore/CpclBcsBeforePopup{List|View}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list (addReference 오버라이드: srchYy=현재연도) | /cpcl/bcsbefore/list.do | GET/POST | String(뷰) | CpclBcsBeforeList (list, cpclBcsBeforeVO, ivo) | 메뉴 진입, Regist 목록 버튼 (CPS_060201) | GET /api/cpcl/bcs/before-reports?page&size&srch… | 변경 | GenericController.java:L143-164, CpclBcsBeforeController.java:L34-39, CpclBcsBeforeRegist.jsp:L153 |
| 상속 search | /cpcl/bcsbefore/search.do | GET/POST | String(뷰) | 동일 | List L47, View L121 (CPS_060201) | 위와 동일 | 변경 | CpclBcsBeforeList.jsp:L47, CpclBcsBeforeView.jsp:L121 |
| 상속 view (addViewReference: ilist/elist) | /cpcl/bcsbefore/view.do | GET/POST | String(뷰) | CpclBcsBeforeView (+결재이력 include, 첨부 include) | List L123, 저장 후 리다이렉트 (CPS_060201) | GET /api/cpcl/bcs/before-reports/{beforeId} (참석자 internal/external 포함) | 변경 | GenericController.java:L203-218, CpclBcsBeforeController.java:L41-48 |
| 상속 regist | /cpcl/bcsbefore/regist.do | GET/POST | String(뷰) | CpclBcsBeforeRegist (빈 VO) | List L58, View L122 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-236 |
| 상속 modify | /cpcl/bcsbefore/modify.do | GET/POST | String(뷰) | CpclBcsBeforeRegist (조회 VO + 참석자) | View L124 (calBtn일 때만 노출) | 상세 API 재사용 | 제거 | GenericController.java:L246-261 |
| 상속 insert | /cpcl/bcsbefore/insert.do | POST | ModelAndView(Redirect) | 검증 실패 → Regist 뷰 / 그 외 → redirect view.do + FlashAttribute | Regist L245, L249 (임시저장 COM_023_001, 결재상신 COM_023_003) | POST /api/cpcl/bcs/before-reports (action=TEMP\|SUBMIT) | 변경 | GenericController.java:L308-332, CpclBcsBeforeServiceImpl.java:L39-44 |
| 상속 update | /cpcl/bcsbefore/update.do | POST | ModelAndView(Redirect) | 동일 | Regist L245, L249 | PUT /api/cpcl/bcs/before-reports/{id} | 변경 | GenericController.java:L343-367, CpclBcsBeforeServiceImpl.java:L46-52 |
| 상속 delete | /cpcl/bcsbefore/delete.do | POST | ModelAndView(Redirect) | redirect list.do | View L125 (calBtn) | DELETE /api/cpcl/bcs/before-reports/{id} | 변경 | GenericController.java:L407-424, CpclBcsBeforeServiceImpl.java:L54-59 |
| **오버라이드** exceldown | /cpcl/bcsbefore/exceldown.do | POST | void (응답 직접 출력) | xlsx (14컬럼, 파일명 cpw.cl.bcs.before.info), service.list(entity) — 페이징 없이 전체 | List L59 | GET /api/cpcl/bcs/before-reports/excel | 변경 | CpclBcsBeforeController.java:L51-79 |
| **추가** popupList | /cpcl/bcsbefore/popup/list.do | POST | String(뷰) | CpclBcsBeforePopupList (srchSttusCdId=COM_023_007 강제, pageUnit 10, POPUP_TITLE) | 사후신고 등록 화면 "사전신고 선택" (CPS_060202) | GET /api/cpcl/bcs/before-reports/selectable?page&size (상태=완료, 본인 범위) | 변경 | CpclBcsBeforeController.java:L82-101, CpclBcsAfterRegist.jsp:L232-235 |
| **추가** popupList | /cpcl/bcsbefore/popup/search.do | POST | String(뷰) | 동일 (addReference 미호출) | PopupList L39 (CPS_060202) | 위와 동일 | 변경 | CpclBcsBeforePopupList.jsp:L39 |
| 상속 ajaxView | /cpcl/bcsbefore/ajaxView.do | POST | ModelAndView(jsonView) | {vo, ilist, elist} → opener.fn_setBefore로 사후신고 폼에 복사 | PopupList L96 (CPS_060202) | 상세 API 재사용 (GET /api/cpcl/bcs/before-reports/{id}) | 변경 | GenericController.java:L515-526, CpclBcsBeforePopupList.jsp:L93-101, CpclBcsAfterRegist.jsp:L238-286 |
| **추가** popubView | /cpcl/bcsbefore/popup/view.do | POST | String(뷰) | CpclBcsBeforePopupView (ivo, VO, ilist/elist, POPUP_TITLE) | 신고현황 목록 사전신고 "보기" (CPS_060203, CPW_060203) | 상세 API 재사용 | 변경 | CpclBcsBeforeController.java:L103-118, CpclBcsStatsList.jsp:L141-145 |

- 화면 공통 include: `/goPagination.do`, `/sanctn/incSanctnLine.do`(Regist), `/sanctn/incSanctn.do`(View·PopupView), `/file/fileUpload.do`, `/file/fileList.do` — 공통 프로그램 소관.
- 이 Controller 밖에서 이 화면이 호출하는 URL: CpclBcsBeforeView.jsp:L127-129의 `/cpcl/bcsafter/save.do`(사후신고 복사 등록 — CpclBcsAfterController 문서 참조).

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do | 전체 목록 | 동작함 | 제거 |
| save.do, ajaxSave.do | save | XML에 `save` 없음 → 실패 | 제거 |
| updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML `updateSttus` 있음 → **요청 파라미터 sttusCdId로 상태를 임의 변경 가능**(결재 우회). TB_COSY_RSC 미등록이라 로그인만 하면 호출 가능 | 제거. 즉시 차단 권장 |
| ajaxDuplChk.do | 중복 체크 | XML `duplchk` 없음 | 제거 |
| ajaxList.do, ajaxListAll.do | JSON 목록 | 동작함 (list SQL 범위 조건 적용) | 제거 |
| ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | 동작함. 리소스 미등록 → 메뉴 권한 없이 호출 가능 | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | VO에 템플릿명 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/bcsbefore/{동작}.do | /api/cpcl/bcs/before-reports REST — 사후신고·현황 화면이 쓰는 조회 API(selectable, 상세)를 **메뉴 공통**으로 1벌만 제공 |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes, 배열 파라미터(atdrnTyArr 등 5개) | JSON DTO, 참석자는 `attendees:[{type,userId,userBgnde,name,remark}]` |
| 응답 형식 | Tiles JSP / RedirectView+Flash / jsonView | { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit=20, 팝업 10) | page, size, totalCount |
| 날짜 형식 | BCS_DE 'YYYYMMDD' 저장, 화면 'YYYY-MM-DD' (REPLACE로 변환) | 'YYYY-MM-DD' 입출력, 서버에서 변환 |
| 상태 전이 | 클라이언트가 sttusCdId hidden 값 전송 | 서버가 action(임시저장/상신)으로 상태 결정 |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 미인증 시 /login.do forward, selectedMenuId 세션 저장, postHandle 시스템 로그(list/view/insert/exceldown 등 처리코드) | *.do | HandlerInterceptor 또는 AOP 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L94-160, L169-215 |
| EgovBindingInitializer / AnnotationCommandMapArgumentResolver | Binder/Resolver | 바인딩 | 전체 | @InitBinder, Formatter | dispatcher-servlet.xml:L25-32 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 금지 필드 없음 → suserId, sdeptId, sttusCdId, exmntSanctnId, exmntUnityId 등 모든 필드 바인딩 | 이 Controller | DTO로 바인딩 대상 제한 | CpclBcsBeforeController.java:L120-125 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | popupList/popubView에서 예외 로그 후 빈 화면 (CpclBcsBeforeController.java:L93-97, L111-115) | 예외 전파 + 공통 처리 |
| sanctnAfterCall 예외 래핑 | EgovBizException/Exception → BaseException (CpclBcsBeforeServiceImpl.java:L130-134) | 업무 예외 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist `/file/fileUpload.do` include, insert/update 시 fileService.comFile(request, entity, "S") | 공통 파일 모듈 설정 (확인 필요) | 공통 업로드 API 선업로드 후 unityId 전달 |
| 첨부 조회 | View/PopupView `/file/fileList.do` include (CpclBcsBeforeView.jsp:L100-102) | - | GET /api/files?unityId= |
| 검토 첨부 삭제 | update/delete 시 `fileService.deleteFile(entity.getExmntUnityId(), "", true, false)` — **exmntUnityId 값은 요청 바인딩 가능** | - | 서버가 DB에서 조회한 검토 첨부 ID로만 삭제 (CpclBcsBeforeServiceImpl.java:L70-72) |
| 엑셀 다운로드 | 오버라이드 exceldown → ExcelUtil.excelDownload (XSSFWorkbook, 메모리 생성), 컬럼 14개(bcsDe, bcsPlace, bcsSj, udstdprcpColsnAt, afterCnt, atdrnCnt, atdrnStr, exmntOpn, updDt, bcsDeptId, bcsDeptNm, bcsUserId, bcsUserNm, sttusCdNm) | 건수 제한 없음 (list 범위 = 본인 부서·본인) | SXSSF 스트리밍, 같은 컬럼·헤더 메시지 유지 (CpclBcsBeforeController.java:L51-79, ExcelUtil.java:L164-200) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes(CpclBcsBeforeVO) 제거. 수정·삭제 시 검토 결재 ID·첨부 ID는 세션 VO가 아니라 DB에서 재조회 |
| 팝업 → opener 콜백 | AS-IS는 window.opener.fn_setBefore(result) (CpclBcsBeforePopupList.jsp:L100-101). TO-BE는 React 모달 컴포넌트에서 선택 결과 전달 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션, LoginVO | 공통 결정 | context-security.xml |
| URL 권한 등록 | TB_COSY_RSC에 13개 등록: CPS_060201_01~09(list, search, view, regist, modify, insert, update, delete, exceldown: SECU_AT=Y), _10 ajaxView(N), _11 popup/list(N), _12 popup/search(N), _13 popup/view(Y). 모두 메뉴 **CPS_060201**에만 연결 | /api/cpcl/bcs/before-reports/** 권한 데이터 신규 등록 | INSERT_CPSOL_MENU.sql:L1263-1275, L2698-2710 |
| 메뉴별 권한 문제 | popup/view.do(SECU_AT=Y)는 CPS_060201 권한 보유자만 접근. CPW_060203(관리부서) 사용자가 CPS_060201 권한이 없으면 현황 팝업이 접근거부됨. 초기 데이터에서는 ROLE_ADMIN/MANAGE/CNFIT가 CPW·CPS 메뉴를 모두 가짐(L3112-3125) — 운영 권한 데이터 확인 필요 | TO-BE에서 조회 API 권한을 "CPS_060201 또는 CPS_060202 또는 CPS_060203 또는 CPW_060203"으로 메뉴 공통 부여 | INSERT_CPSOL_MENU.sql:L1275, L3112-3125 |
| 미등록 URL | regex 매칭 대상이 아닌 URL(updateSttus.do, ajaxInsert/Update/Delete.do, listAll.do 등)은 로그인만으로 호출 가능 | 명시하지 않은 API는 만들지 않음(deny by default) | context-security.xml:L106-133 |
| 세션 사용자 | CommonVO.suserId/sdeptId 기본값 = 세션. SQL에서 BCS_USER_ID/DEPT_ID, RGS/UPD_USER_ID, 목록 범위 조건에 사용 | 서버에서 인증 정보로 주입 | CommonVO.java:L126, L135 |
| **사용자 ID 위조** | DISALLOWED_FIELDS 빈 배열 + setSuserId/setSdeptId public → 요청 파라미터 `suserId`/`sdeptId`로 등록자 위조, **목록 범위(sdeptId) 변경으로 타 부서 사전신고 조회** 가능 (확인 필요: 바인딩 순서) | DTO에 해당 필드 없음 | CpclBcsBeforeController.java:L120-125, CommonVO.java:L577-614 |
| **데이터 권한(IDOR)** | view/modify/update/delete/popup/view/ajaxView는 beforeId만으로 처리, 소유자·부서 검사 없음. 화면 버튼 숨김(calBtn)만 있음 | 조회: 본인 부서·본인 또는 관리부서 권한. 수정·삭제: 등록 부서 + 상태(001/002/004/006) 서버 검증 | CpclBcsBeforeMapper.xml:L131, L167, L172, CpclBcsBeforeVO.java:L66-72 |
| **상태 위조** | insert/update가 hidden `sttusCdId`를 그대로 저장 → COM_023_007(완료)로 직접 저장해 결재·검토를 건너뛰고 사후신고 복사 대상이 될 수 있음 | 서버가 상태 결정 | CpclBcsBeforeMapper.xml:L146, L164, CpclBcsBeforeRegist.jsp:L154-155 |
| **검토 결재·첨부 삭제 위조** | update/delete가 요청 바인딩 값 exmntSanctnId/exmntUnityId로 deleteSanctnAll/deleteFile 호출 → 임의 결재·첨부 삭제 가능성 | DB 재조회 값 사용 | CpclBcsBeforeServiceImpl.java:L62-73 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] 데이터 권한(IDOR): view/update/delete에 소유 검사 없음 (8.1)
- [ ] 상태 위조(sttusCdId), 등록자·부서 위조(suserId/sdeptId), 검토 결재·첨부 ID 위조 (8.1)
- [ ] 미등록 상속 URL(updateSttus.do 등) 노출 (7.1 B)
- [ ] XSS: 입력 HTMLTagFilter, 출력 `<c:out>`, 팝업 선택 시 clearXSS (CpclBcsAfterRegist.jsp:L240-242). TO-BE는 React 이스케이프
- [ ] CSRF: 상태 변경 URL이 GET/POST 모두 허용(@RequestMapping 메서드 미지정)
- [ ] 개인정보: 참석자 이름·사용자 ID가 LISTAGG로 목록·엑셀에 노출 — 개인정보 접속기록 대상인지 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcl/bcsbefore에 @Scheduled, Quartz, JobLauncher 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 연동 (사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 양방향(내부) | 공통 서비스 + 리플렉션 콜백 | 저장 시 GenericServiceImpl이 `sanctnService.getSanctnId`(요청 파라미터 sanctnVriablNm으로 VO의 결재ID getter/setter 리플렉션) → `comSanctn("S")`(sanctnSjNm/sanctnCnncNm/sanctnSttusNm 파라미터로 제목·연결파라미터 `beforeId=…`(getCnncParam)·상태(getSanctnSttusCdId: 003이면 true) 조회 후 sanctnSave). 결재 처리 시 결재종류 `CPW_00311`(STTUS_CLASS_NM=CpclBcsBeforeServiceImpl, 메서드 sanctnAfterCall)를 `context.getBean("cpclBcsBeforeServiceImpl")` + `getDeclaredMethod("sanctnAfterCall", EgovMap)`로 호출. 결재상태 COM_011_00n → 업무상태 COM_023_00n 매핑(005 완료 → 005 승인요청) | 이벤트 | 결재 모듈을 인터페이스(SanctnCallback) + 결재종류별 Bean 등록으로 바꾸고 리플렉션 제거. 결재 ID 변수명 등 요청 파라미터 의존 제거 | SanctnServiceImpl.java:L73-158, L670-712, CpclBcsBeforeVO.java:L55-63, CpclBcsBeforeServiceImpl.java:L95-135, blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L120 |
| 승인요청 알림 메일 | 이해상충방지 담당자(업무담당 CGI_001) | 송신 | SMTP (TrsmUtil → TrsmEmail, commons-email) | 상태 005가 되면 `jobChrgService.trsmChrgUserArr("CGI_001")` 수신자 조회 → `TrsmUtil.setTrsm("CPW_307", …)` → `new Thread(trsmUtil).start()` | 이벤트 | 커밋 후 비동기 메일(@Async/@TransactionalEventListener), spring-boot-starter-mail. 알림종류 CPW_307 템플릿 유지 | CpclBcsBeforeServiceImpl.java:L121-128, TrsmUtil.java:L43-59, INSERT_CPSOL_BASIS.sql:L235, L395, L419 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (CpclBcsBeforeController.java:L94-96) | SLF4J |
| 접속·감사 로그 | CustomInterceptor.postHandle SysLog (exceldown.do는 COM_004_008 처리코드) | 감사 로그 이관 (CustomInterceptor.java:L63, L127-160) |
| 개인정보 접속기록 | 참석자 실명 노출 화면 — 법적 대상 여부 확인 필요 | 대상이면 조회 이력 기록 |
| 알림 실패 | 별도 스레드 예외는 호출자에게 전달되지 않음 | 발송 로그(TrsmLogService) 유지·모니터링 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통 기준선) | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 사전신고 목록·엑셀 응답 시간 | AS-IS 이하 (행마다 COUNT 2 + LISTAGG 1 서브쿼리) | 부하 테스트 |
| NF-002 | 정합성 | 동시 등록 시 BEFORE_ID 중복 없음 | 0건 | 동시성 테스트 |
| NF-003 | 신뢰성 | 트랜잭션 롤백 시 알림 메일 미발송 | 0건 | 장애 주입 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록(참석자 N건), 수정(검토정보 초기화), 삭제, 결재 콜백 상태 매핑 5가지, 승인요청 알림 | 분기 100% |
| API 비교 테스트 | 목록/상세/선택목록/엑셀을 메뉴별(CPS_060201, CPS_060202, CPS_060203, CPW_060203) 시나리오로 AS-IS와 비교 | 데이터 일치 |
| SQL 결과 비교 | 9개 SQL 결과 비교 (정렬은 ID 숫자 기준으로 바꿀 경우 차이 승인 필요) | 100% 일치 |
| 통합 테스트 | 사전신고 작성→결재→승인요청→검토완료→사후신고 복사(CpclBcsAfter)→현황(CpclBcsStats) 팝업 | 시나리오 통과 |
| 보안 점검 | 8.2 체크리스트 (IDOR, 상태 위조) | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 실사용 기능(목록·상세·등록·수정·삭제·엑셀·선택목록)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부·결재 공통 서비스를 조합으로 호출한다 | 5.1, 6.3 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·egov @Mapper·BaseException/EgovBizException·EgovMessageSource를 표준 MyBatis/DTO/업무예외/MessageSource로 바꾼다 | 5.1 | TC-EGV-003 | |
| REQ-EGV-004 | 사전/사후 복제 코드의 공통화 여부를 결정하고, 공통화하지 않으면 양쪽 동일 수정 체크리스트를 둔다 | 5.3, 공유 현황 | TC-EGV-004 | |
| REQ-DAT-001 | SQL 9개(list, view, insert, update, delete, updateSttus, listAtdrn, insertAtdrn, deleteAtdrn)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | BEFORE_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'BGI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 수정 시 참석자 전체 재등록과 검토정보(검토·검토결재·검토첨부) 삭제를 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 목록 정렬을 BEFORE_ID 숫자 기준으로 할지 결정한다 (AS-IS는 문자열 정렬) | 6.2 list | TC-DAT-004 | |
| REQ-DAT-005 | 수정 시 BCS_USER_ID/BCS_DEPT_ID를 수정자로 덮어쓰는 AS-IS 동작을 유지할지 업무 확인 후 반영한다 | 6.2 update | TC-DAT-005 | |
| REQ-DAT-006 | 사후신고가 연결된 사전신고 삭제 시 처리 규칙(차단 또는 허용)을 정한다 | 6.2 delete | TC-DAT-006 | |
| REQ-WEB-001 | 사전신고 목록 API는 기간(년월)·검색유형(sj/cn/userNm/deptNm)·이해상충여부·상태 조건과 페이징을 지원하고, 기본 범위는 본인 부서 또는 본인 등록 건이다 | 7.1, 6.2 list | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API는 메뉴 공통 1벌로 설계해 CPS_060201 상세·수정, CPS_060202 선택 결과 채우기, CPS_060203/CPW_060203 팝업이 함께 사용한다 (내부·외부 참석자, 검토의견, 사후신고 건수 포함) | 공유 현황, 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 사후신고 등록용 선택목록 API(완료 상태만, 본인 범위, 기본 10건)를 제공한다 | 7.1 popup/list | TC-WEB-003 | |
| REQ-WEB-004 | 등록·수정 API는 참석자 배열을 받아 저장하고 임시저장/결재상신 action에 따라 서버가 상태를 정한다 | 7.1 insert/update, 8.1 | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 API는 AS-IS 14개 컬럼·헤더·파일명을 유지하고 스트리밍으로 생성한다 | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | commons-validator 규칙(bcsSj 필수·maxByte, bcsDe 필수·date, bcsPlace 필수·maxByte, udstdprcpColsnAt 필수, bcsCn maxByte)을 Bean Validation으로 옮긴다 | validator/cpcl/bcsbefore/CpclBcsBefore.xml:L9-35 | TC-WEB-006 | |
| REQ-WEB-007 | 미사용 상속 URL(save, listAll, ajax*, updateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-007 | |
| REQ-SEC-001 | 조회 API 권한은 사용 메뉴 4개(CPS_060201, CPS_060202, CPS_060203, CPW_060203) 중 하나의 권한이 있으면 허용하고, 등록·수정·삭제·엑셀은 CPS_060201 권한으로 분리한다 | 8.1, 공유 현황 | TC-SEC-001 | |
| REQ-SEC-002 | 상세 조회는 본인 부서·본인 건 또는 관리부서 권한일 때만, 수정·삭제는 등록 부서이고 수정 가능 상태일 때만 허용한다 (서버 검증) | 8.1 IDOR | TC-SEC-002 | |
| REQ-SEC-003 | 등록자·부서·상태·검토결재ID·검토첨부ID는 요청 값이 아닌 인증 정보·DB 값으로만 정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-004 | |
| REQ-INT-001 | 결재 콜백(sanctnAfterCall)의 리플렉션 호출을 결재 모듈 콜백 인터페이스로 바꾸고 상태 매핑(COM_011→COM_023)을 유지한다 | 10 | TC-INT-001 | |
| REQ-INT-002 | 승인요청(005) 알림 메일(CPW_307, 수신자 CGI_001 담당자)은 커밋 후 비동기로 보낸다 | 10, 6.3 | TC-INT-002 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 같은 처리코드·메뉴ID로 남긴다 | 7.3, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 SQL**: `list`를 CPS_060201 목록과 CPS_060202 선택 팝업이 함께 씀. 목록 범위·조건을 한 메뉴용으로 바꾸면(예: 관리자 전체 조회 추가) 사후신고 선택 팝업에 타 부서 사전신고가 나타남 | 상 | 중 | 선택목록 API를 별도 쿼리 조건(상태=완료 + 본인 범위)으로 명시 | |
| RSK-002 | **공유로 인한 변경 영향 — 상세 SQL·참석자**: `view`/`listAtdrn`을 상세, 사후신고 등록 시 값 복사(ajaxView→fn_setBefore), 현황 팝업(CPS/CPW), 사전신고 검토(CpclBcsBeforeExmnt)가 공유. 응답 필드명·형식 변경 시 4개 화면과 검토 프로그램이 함께 깨짐 | 상 | 중 | 상세 DTO 계약 고정, 계약 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — VO 상속**: CpclBcsBeforeVO 필드·getCalBtn·getCnncParam 변경이 CpclBcsAfterVO/StatsVO/두 ExmntVO에 상속됨 (AfterVO는 일부 오버라이드) | 중 | 중 | TO-BE에서 DTO를 프로그램별로 분리 | |
| RSK-004 | **공유로 인한 변경 영향 — 상태 코드**: 사후신고 "복사 등록" 버튼은 상태 COM_023_007에서만 노출, 현황 관리 목록은 005/006/007만 표시, 검토 프로그램은 updateSttus로 006/007 설정. 상태 매핑을 이 프로그램만 바꾸면 사후신고·현황·검토가 깨짐 | 상 | 하 | 상태 전이 규칙을 공통 문서로 고정 | |
| RSK-005 | **공유로 인한 변경 영향 — 권한**: popup/view 리소스가 CPS_060201에만 연결되어 CPW_060203 전용 권한 사용자는 접근거부. TO-BE에서 권한을 메뉴별로 엄격히 나누면 현황 팝업이 깨짐 | 중 | 중 | REQ-SEC-001 | |
| RSK-006 | 사전/사후 복제 코드 — 한쪽만 수정되어 동작 불일치 | 중 | 상 | REQ-EGV-004 | |
| RSK-007 | IDOR·상태 위조로 결재 없이 완료 처리 | 상 | 중 | REQ-SEC-002, 003 | |
| RSK-008 | MAX+1 채번 PK 충돌 | 중 | 하 | REQ-DAT-002 | |
| RSK-009 | 결재 콜백이 리플렉션(getDeclaredMethod)이라 Bean 이름·프록시 구조 변경 시 런타임 실패 | 상 | 중 | REQ-INT-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 운영 DB의 TB_COSY_AUTH_MENU_RSC — CPW_060203 사용자가 CPS_060201 popup/view 권한을 갖는지 | 8.1 | 운영팀 | | 미결 | |
| 3 | 관리부서가 현황 외에 사전신고 상세를 볼 수 있는 범위(전체/승인요청 이후만) | 8.1 | 업무 담당 | | 미결 | |
| 4 | 수정 시 등록자 덮어쓰기, 사후신고 연결 건 삭제 허용 여부 | 6.2 | 업무 담당 | | 미결 | |
| 5 | suserId/sdeptId 요청 바인딩이 세션 값을 실제로 덮어쓰는지 | 8.1 | 개발팀 | | 미결 | |
| 6 | OffsetLimitInterceptor 소스·ORDER BY 처리 | 6.2 | 개발팀 | | 미결 | |
| 7 | sanctnLogicAt 운영 값 | 4.3 | 운영팀 | | 미결 | |
| 8 | 라이브러리 버전(WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclBcsBeforeController extends GenericController | BcsBeforeReportController (@RestController, /api/cpcl/bcs/before-reports) |
| CpclBcsBeforeServiceImpl extends GenericServiceImpl | BcsBeforeReportService (@Service, @Transactional) + SanctnCallback 구현 |
| CpclBcsBeforeMapper (egov @Mapper) | MyBatis @Mapper |
| CpclBcsBeforeVO (366줄, 검색·페이징·세션·검토·참석자 배열 혼재, 4개 VO가 상속) | 검색조건 DTO / 등록·수정 요청 DTO / 상세 응답 DTO / 목록 항목 DTO / 참석자 DTO |
| atdrnTyArr 등 병렬 배열 5개 | attendees 객체 배열 |
| resultType EgovMap | 목록 DTO |
| Tiles 뷰 5개 | 제거 (React) |
| sanctnAfterCall 리플렉션 | 결재 콜백 인터페이스 |
| new Thread(TrsmUtil) | @TransactionalEventListener + @Async 메일 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접, 결재)
- [x] PageBounds, EgovBizException, BaseException, EgovMap
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 검색: 0건
- [x] Oracle 종속: LISTAGG WITHIN GROUP, NVL, TO_CHAR, TO_DATE, SUBSTR, REPLACE, SYSDATE, `||`
- [x] 뷰 반환: list/view/regist/modify/popupList/popubView
- [x] 배치 0건 / 연계: 결재 모듈, 메일(TrsmUtil)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO 분리(검색·요청·상세·목록·참석자), Mapper XML 이관(EgovMap 제거, 채번 변경)
2. 서비스 작성: 등록/수정/삭제(참석자·검토정보 처리), 상태 서버 결정, 결재 콜백 인터페이스 구현, 커밋 후 알림
3. REST Controller: 목록·상세·등록·수정·삭제·엑셀·선택목록 (권한: 메뉴 4개 공통 조회 / CPS_060201 변경)
4. CpclBcsAfter(사후신고)·CpclBcsStats(현황)·CpclBcsBeforeExmnt(검토)와 연동 테스트
5. AS-IS 결과 비교 테스트
