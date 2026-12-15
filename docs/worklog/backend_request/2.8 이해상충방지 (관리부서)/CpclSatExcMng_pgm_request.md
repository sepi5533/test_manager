# CpclSatExcMng 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 74 | CNF_060406 | 이해상충방지(관리부서) > 투자상품거래관리 > 거래 사후신고 현황 | /cpcl/satexcmng/list.do | 첨부파일, 결재 | 진입: CpclSatExcMngController / CpclSatExcMngService └ CpclSatExcMngServiceImpl / CpclSatExcMngMapper (CpclSatExcMngMapper.xml) (본 문서) |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L118 (CNF_060406 '거래 사후신고 현황 ')
- 리소스(URL 권한) 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql L1364-L1371 (CNF_060406_01 list.do, _02 search.do, _03 view.do, _04 exceldown.do, _05 ajaxList.do, _06 ajaxTrsmSend.do, _07 view.do, _08 view.do), 메뉴-리소스 매핑 L2800-L2807
- 이 프로그램의 역할: 메뉴 CNF_060406에서 **진입** (메뉴 진입 URL 처리)
- 소스 파일:
  - blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satexc/: CpclSatExcMngController.java (200줄), CpclSatExcMngService.java (24줄), CpclSatExcMngServiceImpl.java (139줄), CpclSatExcMngMapper.java (26줄), CpclSatExcMngVO.java (361줄)
  - XML: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satexc/CpclSatExcMngMapper.xml (251줄)
  - JSP: WebContent/WEB-INF/jsp/cpcl/satexc/CpclSatExcMngList.jsp (99줄), WebContent/WEB-INF/jsp/cpcl/satexc/CpclSatExcMngPopupView.jsp (281줄), WebContent/WEB-INF/jsp/cpcl/satexc/CpclSatExcMngRegist.jsp (269줄), WebContent/WEB-INF/jsp/cpcl/satexc/CpclSatExcMngView.jsp (361줄)

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) — 본 문서 ID는 이 프로그램 범위 안에서만 유일 (문서 접두: CpclSatExcMng) |
| 출처 | `blueit/cpms/상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수) · 중(오픈 전) · 하(오픈 후) |
| 난이도 | 상(설계 변경) · 중(코드 수정 다수) · 하(설정·치환) |
| 확인 필요 | 소스만으로 확정할 수 없는 사항. 15.2 미결 사항으로 관리 |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 이해상충방지(관리부서) > 투자상품거래관리 > 거래 사후신고 현황  (CNF_060406) / 프로그램: CpclSatExcMng (CpclSatExcMngController·CpclSatExcMngService·CpclSatExcMngServiceImpl·CpclSatExcMngMapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (작성 시점 최신 버전 확인 필요) |
| 프론트엔드 연계 | JSP(CpclSatExcMngList.jsp, CpclSatExcMngPopupView.jsp, CpclSatExcMngRegist.jsp, CpclSatExcMngView.jsp)는 React로 별도 전환. 본 문서는 백엔드 API만 다룸 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-13 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 | Claude (자동 분석) | 최초 작성 (소스 자동 분석) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclSatExcMngController(200줄), CpclSatExcMngService(24), CpclSatExcMngServiceImpl(139), CpclSatExcMngMapper(26), CpclSatExcMngMapper.xml(251줄, SQL 9건), 화면 JSP 4개 · 실사용 URL 12개 |
| 제외 범위 | CpclSatExcService(타 패키지 서비스 — [CpclSatExc_pgm_request.md](<../2.16 이해상충방지 (현업(집행)부서)/CpclSatExc_pgm_request.md>)), 첨부파일 공통(FileController — 3.0 공통 문서), 결재 공통(SanctnController — 3.0 공통 문서), GenericController 등 공통 베이스 자체 재설계(공통 문서) |
| 전환 원칙 | 업무 로직·SQL 결과·트랜잭션 경계는 유지, 프레임워크 의존(Generic*·egov RTE·Tiles·SessionAttributes)만 제거 |
| 전제 조건 | DB 스키마(TB_CPCL_SAT_AFTER_PLAN, TB_CPCL_SAT_AFTER_REPRT, TB_CPCL_SAT_AFTER_EXC, TB_CPCL_SAT_ACNUT_ITEM, TB_CPCL_SAT_AFTER_ITEM, TB_CPCL_SAT_ACNUT_ITEM_HIST) 변경 없음 |
| 제약 사항 | 권한 체계(TB_COSY_RSC URL 패턴) 호환, 엑셀 다운로드 양식 유지, 결재 연계(sanctnAfterCall) 동작 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| TB_CPCL_SAT_AFTER_PLAN | 자기매매 사후신고 계획 (R, U) |
| TB_CPCL_SAT_AFTER_REPRT | 자기매매 사후신고 결과보고   (C, R, U) |
| TB_COSY_CODE | 공통 코드 (R) |
| TB_CPCL_SAT_AFTER_EXC | 자기매매 사후신고 수행 (C, R, U, D) |
| TB_CPCL_SAT_APLCNT_HIST | 자기매매 신고 대상자 이력 (R) |
| TB_COSY_PSN_USER_HIST | 사용자이력 (R) |
| TB_CPCL_SAT_ACNUT_ITEM | 자기매매 계좌신고_종목 (C) |
| TB_CPCL_SAT_ACNUT | 자기매매 계좌신고 (R) |
| COM_011_001 | 결재문서 상태 > 작성 |
| COM_011_002 | 결재문서 상태 > 회수 |
| COM_011_003 | 결재문서 상태 > 진행 |
| COM_011_004 | 결재문서 상태 > 반려 |
| COM_011_005 | 결재문서 상태 > 완료 |
| COM_021_001 | 업무상태[5단계] > 작성 |
| COM_021_002 | 업무상태[5단계] > 회수 |
| COM_021_003 | 업무상태[5단계] > 진행 |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 (blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml) | Java 21 LTS | 변경 |  |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 |  |
| 서블릿 API | javax.servlet 3.1 (CpclSatExcMngController.java:L8-L9 import) | jakarta.servlet 6.x | 변경 |  |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 |  |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ starter + 페이징 대체 | 변경 | 6.2 |
| 뷰 | JSP + Tiles3 (tilessub/**, tilespopup/**) | REST API + React | 제거 |  |
| 엑셀 | Apache POI (ExcelUtil) | POI 최신(SXSSF) | 변경 | 7.5 |
| DB | Oracle | 동일 | 유지 |  |

### 2.2 시스템 구성
공통 기준선과 동일 (WAR 1개, 컨텍스트 경로·세션 클러스터링 확인 필요). 이 프로그램 고유 사항 없음.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.satexc | 거래 사후신고 현황 | 5 (Controller 1, Service/Impl 2, Mapper 1, VO 1) | VO CpclSatExcMngVO 상속 체인: CpclSatExcMngVO → CpclSatPlanVO → CommonVO |
| com.tyli.cpms.cpcl.satexc | CpclSatExcService 제공 (주입) | Service/Impl | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satexc/CpclSatExcServiceImpl.java |
| com.tyli.cpms.cpcl.satexc | CpclSatExcMapper (타 패키지 Mapper 주입) | Mapper | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satexc/CpclSatExcMapper.java |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller 1 / Service 1 / ServiceImpl 1 / Mapper 1 / VO 1 |
| Controller 수 / URL 수 | 1 / 실사용 12 (전체 27개 노출, 상속 포함) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 9 (select 4, update 4, insert 1) | MyBatis |
| JSP 수 | 4 | cpcl/satexc/CpclSatExcMngList.jsp(99줄), cpcl/satexc/CpclSatExcMngPopupView.jsp(281줄), cpcl/satexc/CpclSatExcMngRegist.jsp(269줄), cpcl/satexc/CpclSatExcMngView.jsp(361줄) |
| 배치 Job 수 | 0 |  |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess, fdl.property) | 미확인 (WEB-INF/lib 없음) | BaseException, @Mapper, EgovMap 등 | 제거 (Spring/MyBatis 표준) | - | 대체 | 5장 |
| 2 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList 페이징 | PageHelper 또는 SQL OFFSET/FETCH | Boot 호환 | 대체 | 6.2 |
| 3 | org.apache.poi (XSSF) | 미확인 | 엑셀 다운로드 (ExcelUtil) | POI 최신 SXSSF | 최신 | 변경 | 7.5 |
| 4 | com.fasterxml.jackson (MappingJackson2JsonView) | 미확인 | jsonView 응답 | Boot Jackson (HttpMessageConverter) | Boot 관리 | 변경 | 7.2 |
| 5 | javax.servlet-api | 3.1 | Request/Response | jakarta.servlet | Boot 관리 | 변경 |  |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단(확인 필요), Oracle Dialect 커스텀 클래스 | PageHelper / 수동 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| eGov RTE 2.x~3.x | 미확인 | javax 기반, Jakarta 미지원 | 순수 Spring Boot | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 — 이 프로그램 소스에서 비공개 jar 직접 호출 없음 (CpclSatExcMng 소스 import 검색 결과).

---

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 → 요청 파라미터 전체 치환 대상 | FilterRegistrationBean 또는 출력 이스케이프 정책 | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet |  | *.do 매핑 | Boot DispatcherServlet, /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 Bean)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CpclSatExcMngMapper 자동 등록 | @MapperScan / mybatis.* | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L13 |
| sql-mapper-config.xml | paginator 플러그인 OracleDialect | PageBounds 페이징 | 페이징 플러그인 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | CpclSatExcMngServiceImpl 적용 | @Transactional (쓰기 메서드 명시) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26,L37 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 해석·예외 화면 | 제거 / @RestControllerAdvice | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L79,L118 |
| layout.xml (Tiles) | `tilessub/**`·`tilespopup/**` → /WEB-INF/jsp/{1}.jsp | 화면 JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42,L48 |

### 4.3 Properties·환경별 설정

이 프로그램 고유 키 없음. Globals.DbType(mapper 경로 oracle) 공통 사용 (공통 기준선).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclSatExcMngVO, CpclSatExcMngService> (사내 공통, eGov 의존) | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satexc/CpclSatExcMngController.java:L34 | list/search/view 등 24개 URL 자동 생성, Tiles 뷰명 계산(filePath "/cpcl/satexc/", suffix "CpclSatExcMng", L40) | 상속 제거, 실사용 12개 기능만 가진 @RestController 작성 | 중 |
| GenericServiceImpl<CpclSatExcMngVO, CpclSatExcMngMapper> → EgovAbstractServiceImpl | 상속 | CpclSatExcMngServiceImpl.java:L22 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | list/view/insert/update/delete 위임, mapper를 ApplicationContext에서 조회 | 일반 @Service + 생성자 주입 | 하 |
| GenericMapper<CpclSatExcMngVO> | 상속 | CpclSatExcMngMapper.java:L13 | GenericMapper 메서드 8개 선언 — XML에 있는 것: list, view, update, updateSttus, save | 사용 메서드만 선언한 @Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | CpclSatExcMngMapper.java:L10,L12 | MapperConfigurer 스캔 대상 표시 | org.apache.ibatis.annotations.Mapper | 하 |
| @SessionAttributes(types=CpclSatExcMngVO.class) | 애노테이션 | CpclSatExcMngController.java:L33 | 모델 VO를 세션에 저장 | 제거 (Stateless REST) | 하 |
| egovframework.rte.fdl.cmmn.exception.BaseException | throws | CpclSatExcMngController.java:L28,L45,L56,L82,L96,L119,…, CpclSatExcMngServiceImpl.java:L17,L34,L38,L43,L69,L74,…, CpclSatExcMngMapper.java:L9,L15,L17,L19,L21,L23,… | 공통 예외 | 업무 예외 클래스(RuntimeException 계열) | 하 |
| EgovBizException | catch/throw | CpclSatExcMngController.java:L29,L64,L87,L107,L132,L154, CpclSatExcMngServiceImpl.java:L18,L88,L133 | 업무 예외 | @RestControllerAdvice 공통 오류 응답 | 중 |
| EgovMessageSource (com.tyli.com.cmm) | 주입 | CpclSatExcMngController.java:L58,L63,L112,L122,L130,L148,… | 다국어 라벨 (getMessage 16회) | Spring MessageSource | 하 |
| egovframework.rte.psl.dataaccess.util.EgovMap | 사용 | CpclSatExcMngServiceImpl.java:L19,L102 | 조회 결과 Map(camelCase 키) | DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovMessageSource / EgovPropertyService / ComDefaultBeanValidator | 주입(부모 필드) | GenericController.java (부모) | 상속 URL의 메시지·검증에 사용 | Spring MessageSource / Bean Validation | 하 |
| PageBounds/PageList (mybatis-paginator) | 사용(부모) | GenericController.java:L144 | 페이지 번호/크기(pageUnit)·정렬·총건수 | page/size/total DTO | 중 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satexc/CpclSatExcMngMapper.xml:L4,L127 | 2개 SQL 결과 (컬럼명 → camelCase 키 자동 변환) | 목록 DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovUserDetailsHelper | 간접(CommonVO 생성 시) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java → cosy/util/CommonUtil.java | suserId 등 세션 사용자 초기화 | SecurityContextHolder 래퍼 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 페이징 렌더링 | ComController `/goPagination.do` | Y(사내) | 거래 사후신고 현황  화면 | 프론트 렌더링 | CpclSatExcMngList.jsp:L67, CpclSatExcMngRegist.jsp:L155, CpclSatExcMngView.jsp:L170 |
| 첨부파일 | FileController `/file/fileList.do` | Y(사내) | 거래 사후신고 현황  화면 | 공통 API | CpclSatExcMngPopupView.jsp:L194, CpclSatExcMngRegist.jsp:L58, CpclSatExcMngView.jsp:L69 |
| 전자결재 | SanctnController `/sanctn/incSanctn.do` | Y(사내) | 거래 사후신고 현황  화면 | 공통 API | CpclSatExcMngPopupView.jsp:L13, CpclSatExcMngView.jsp:L12 |
| 전자결재 | SanctnController `/sanctn/incSanctnLine.do` | Y(사내) | 거래 사후신고 현황  화면 | 공통 API | CpclSatExcMngRegist.jsp:L14 |
| 엑셀 유틸 | com.tyli.cpms.cosy.util.ExcelUtil | Y(사내) | 엑셀 다운로드 | 공통 엑셀 컴포넌트 | CpclSatExcMngController.java:L190 |
| 전자결재 후처리 | sanctnAfterCall (GenericService 계약) | Y(사내) | 결재 완료/반려 시 업무 상태 갱신 | 결재 도메인 이벤트/콜백 인터페이스 | CpclSatExcMngServiceImpl.java |
| 타 업무 서비스 CpclSatExcService | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satexc/CpclSatExcServiceImpl.java | Y(사내) | 데이터 조회/갱신 위임 | 해당 도메인 서비스 의존 유지(인터페이스) | CpclSatExcMngController.java |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | 공통 결정 따름 (미결) | 공통 15.2 |
| Generic 베이스 | 유지(재작성) / 제거 | 확인 필요 | 다수 프로그램이 공유 — 공통 문서에서 결정 |

---

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 dataSource(JNDI/DBCP) 단일 사용. 이 프로그램 전용 DataSource 없음 (공통 기준선 context-datasource.xml).

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/satexc/CpclSatExcMngMapper.xml | MyBatis 3 | CpclSatExcMngMapper | 9 (select 4, update 4, insert 1) | DECODE, MERGE, NVL, SYSDATE, TO_CHAR, TO_DATE, \|\| 결합, paginator ROWNUM 래핑 | namespace 유지, EgovMap→DTO, 페이징 방식 교체 | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satexc/CpclSatExcMngMapper.xml:L1-L251 |
| sqlmap/mappers/oracle/cpcl/satexc/CpclSatExcMapper.xml (타 패키지) | MyBatis 3 | CpclSatExcMapper | 12 (select 5, insert 3, delete 3, update 1) | MERGE, NVL, REGEXP_*, ROW_NUMBER() OVER, SUBSTR, SYSDATE, TO_CHAR, TO_DATE, \|\| 결합 | namespace 유지, EgovMap→DTO | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satexc/CpclSatExcMapper.xml:L1-L279 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블(CRUD) | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| list | SELECT (EgovMap) | CpclSatExcMngService.list(GenericServiceImpl 상속) ← list.do, search.do | TB_CPCL_SAT_AFTER_PLAN(R), TB_CPCL_SAT_AFTER_REPRT(R), TB_COSY_CODE(R) | srchSttusCdId, srchReprtSttusCdId, srchBgnde, srchEndde, srchWrd | TO_CHAR, TO_DATE, \|\| 결합 | 없음 | CpclSatExcMngMapper.xml:L4-L43 |
| view | SELECT (CpclSatExcMngVO) | CpclSatExcMngService.update ← ajaxUpdate.do | TB_CPCL_SAT_AFTER_PLAN(R), TB_CPCL_SAT_AFTER_REPRT(R), TB_COSY_CODE(R) | planId | TO_CHAR, TO_DATE | 없음 | CpclSatExcMngMapper.xml:L45-L69 |
| update | UPDATE | CpclSatExcMngService.update ← ajaxUpdate.do; CpclSatExcMngService.confmAll ← confmAll.do | TB_CPCL_SAT_AFTER_EXC(U) | exmntOpn, suserId, suserBgnde, sttusCdId, planId, aplcntUserId | SYSDATE | 없음 | CpclSatExcMngMapper.xml:L71-L80 |
| updateSttus | UPDATE | CpclSatExcMngService.updateSttus(GenericServiceImpl 상속) ← updateSttus.do | TB_CPCL_SAT_AFTER_PLAN(U) | submitEndde, planId | - | 없음 | CpclSatExcMngMapper.xml:L81-L92 |
| save | UPDATE | CpclSatExcMngService.save(GenericServiceImpl 상속) ← save.do | TB_CPCL_SAT_AFTER_REPRT(C, U) | planId, reprtSj, reprtCn, reprtSanctnId, reprtSttusCdId, suserId | SYSDATE, MERGE | 없음 | CpclSatExcMngMapper.xml:L92-L116 |
| updateReprtSttus | UPDATE | CpclSatExcMngService.sanctnAfterCall | TB_CPCL_SAT_AFTER_REPRT(U), TB_CPCL_SAT_AFTER_PLAN(U) | reprtSttusCdId, planId, sttusCdId | - | 없음 | CpclSatExcMngMapper.xml:L116-L127 |
| userList | SELECT (EgovMap) | CpclSatExcMngService.userList ← ajaxList.do, exceldown.do; CpclSatExcMngService.userList ← ajaxList.do, exceldown.do | TB_CPCL_SAT_APLCNT_HIST(R), TB_CPCL_SAT_AFTER_EXC(R), TB_CPCL_SAT_AFTER_PLAN(R), TB_COSY_CODE(R), TB_COSY_PSN_USER_HIST(R) | planId, srchSttusCdId, srchWrd | TO_CHAR, \|\| 결합 | 없음 | CpclSatExcMngMapper.xml:L127-L168 |
| selectExcDetail | SELECT (CpclSatExcMngVO) | CpclSatExcMngService.selectExcDetail ← view.do | TB_CPCL_SAT_AFTER_PLAN(R), TB_CPCL_SAT_AFTER_EXC(R), TB_COSY_CODE(R), TB_COSY_PSN_USER_HIST(R) | aplcntUserId, planId | TO_CHAR, TO_DATE | 없음 | CpclSatExcMngMapper.xml:L169-L213 |
| insertItemHist | INSERT | CpclSatExcMngService.update ← ajaxUpdate.do; CpclSatExcMngService.confmAll ← confmAll.do | TB_CPCL_SAT_ACNUT_ITEM(C), TB_CPCL_SAT_ACNUT(R), TB_CPCL_SAT_AFTER_ITEM(R), TB_CPCL_SAT_ACNUT_ITEM_HIST(C) | aplcntUserId, planId, histBgndt | NVL, DECODE | 없음 | CpclSatExcMngMapper.xml:L213-L246 |

- CpclSatExcMngMapper: GenericMapper에 선언된 duplchk, insert, delete는 XML에 없음 → 해당 상속 URL 호출 시 MyBatis BindingException 후 실패 처리. TO-BE에서는 선언 자체를 제거.
- 정렬: CommonVO.sortString이 있으면 PageBounds Order로 ORDER BY 재작성 (GenericServiceImpl.java:L80). 정렬 컬럼이 요청값에서 오므로 화이트리스트 필요 — SQL Injection 점검 대상.
- `${}` 사용: 이 프로그램 Mapper에는 없음 (전수 검색 결과 0건).
- 타 패키지 Mapper 직접 주입: CpclSatExcMapper — 도메인 경계 위반 여부 검토(해당 도메인 서비스 경유로 변경 권장).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpclSatExcMngServiceImpl 전 메서드 (상속 메서드 포함) | 클래스 단위 @Transactional(readOnly = true) + 쓰기 메서드 @Transactional | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 (AOP와 중복) | 하나로 일원화 | GenericServiceImpl.java:L26 |
| 복수 DML 단위 | update | 한 메서드에서 여러 Mapper/Service 쓰기 호출 | 트랜잭션 경계 유지(원자성 테스트) | CpclSatExcMngServiceImpl.java |

### 6.4 ID 채번·기타

insert SQL의 키는 호출 측(VO)에서 전달 — 키 생성 위치 확인 필요 (selectKey·IdGnr·시퀀스 미사용).

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cpcl/satexcmng/*")` (CpclSatExcMngController.java:L32). GenericController 상속 포함 27개 URL이 생기며, 화면/메뉴에서 실제 쓰는 것은 12개.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpclSatExcMngController (updateSttus) | /cpcl/satexcmng/updateSttus.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CpclSatExcMngService.updateSttus | CpclSatExcMngView.jsp:L214 CpclSatExcMngView.jsp:L232 | PATCH /api/cpcl/satexcmng/{planId}/status | 변경 | CpclSatExcMngController.java:L55 |
| CpclSatExcMngController (ajaxList) | /cpcl/satexcmng/ajaxList.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView). 서비스: CpclSatExcMngService.userList | CpclSatExcMngRegist.jsp:L195 CpclSatExcMngView.jsp:L260 (CNF_060406_05) | GET /api/cpcl/satexcmng | 변경 | CpclSatExcMngController.java:L81 |
| CpclSatExcMngController (popupView) | /cpcl/satexcmng/popup/view.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpcl/satexc/CpclSatExcMngPopupView → CpclSatExcMngPopupView.jsp. 서비스: CpclSatExcMngService.selectExcDetail, CpclSatExcService.delngList | CpclSatExcMngPopupView.jsp:L277 CpclSatExcMngRegist.jsp:L261 CpclSatExcMngView.jsp:L329 (CNF_060406_07, CNF_060406_08) | GET /api/cpcl/satexcmng/popup/{planId} | 변경 | CpclSatExcMngController.java:L96 |
| CpclSatExcMngController (ajaxTrsmSend) | /cpcl/satexcmng/ajaxTrsmSend.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView) — 알림 | CpclSatExcMngView.jsp:L252 (CNF_060406_06) | POST /api/cpcl/satexcmng/trsm-send | 변경 | CpclSatExcMngController.java:L118 |
| CpclSatExcMngController (confmAll) | /cpcl/satexcmng/confmAll.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView). 서비스: CpclSatExcMngService.confmAll | CpclSatExcMngView.jsp:L354 | POST /api/cpcl/satexcmng/confm-all | 변경 | CpclSatExcMngController.java:L143 |
| CpclSatExcMngController (exceldown) | /cpcl/satexcmng/exceldown.do | GET/POST (메서드 제한 없음) | void (Response 직접 출력) | 파일 스트림. 서비스: CpclSatExcMngService.userList | CpclSatExcMngRegist.jsp:L104 CpclSatExcMngView.jsp:L117 (CNF_060406_04) | GET /api/cpcl/satexcmng/excel | 변경 | CpclSatExcMngController.java:L166 |
| CpclSatExcMngController (상속 ajaxUpdate) | /cpcl/satexcmng/ajaxUpdate.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView). 서비스: CpclSatExcMngService.update | CpclSatExcMngPopupView.jsp:L275 | PUT /api/cpcl/satexcmng/{planId} | 변경 | GenericController.java:L608 |
| CpclSatExcMngController (상속 list) | /cpcl/satexcmng/list.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpcl/satexc/CpclSatExcMngList → CpclSatExcMngList.jsp. 서비스: CpclSatExcMngService.list | 메뉴 진입 CpclSatExcMngRegist.jsp:L89 (CNF_060406_01) | GET /api/cpcl/satexcmng | 변경 | GenericController.java:L144 |
| CpclSatExcMngController (상속 modify) | /cpcl/satexcmng/modify.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpcl/satexc/CpclSatExcMngRegist → CpclSatExcMngRegist.jsp. 서비스: CpclSatExcMngService.view | CpclSatExcMngList.jsp:L94 | GET /api/cpcl/satexcmng/{planId} | 변경 | GenericController.java:L247 |
| CpclSatExcMngController (상속 save) | /cpcl/satexcmng/save.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CpclSatExcMngService.save | CpclSatExcMngRegist.jsp:L189 | PUT /api/cpcl/satexcmng (upsert) | 변경 | GenericController.java:L274 |
| CpclSatExcMngController (상속 list) | /cpcl/satexcmng/search.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpcl/satexc/CpclSatExcMngList → CpclSatExcMngList.jsp. 서비스: CpclSatExcMngService.list | CpclSatExcMngList.jsp:L30 CpclSatExcMngView.jsp:L103 (CNF_060406_02) | GET /api/cpcl/satexcmng | 변경 | GenericController.java:L144 |
| CpclSatExcMngController (상속 view) | /cpcl/satexcmng/view.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpcl/satexc/CpclSatExcMngView → CpclSatExcMngView.jsp. 서비스: CpclSatExcMngService.view | CpclSatExcMngList.jsp:L96 (CNF_060406_03) | GET /api/cpcl/satexcmng/{planId} | 변경 | GenericController.java:L204 |
| GenericController 상속 (미사용) | ajaxDelete.do, ajaxDuplChk.do, ajaxInsert.do, ajaxListAll.do, ajaxSave.do, ajaxUpdateSttus.do, ajaxView.do, delete.do, exceldownJsp.do, exceldownJxls.do, insert.do, listAll.do, regist.do, searchAll.do, update.do | - | String/ModelAndView/void | 쓰기 계열은 Mapper SQL 유무에 따라 실패 가능, regist/modify는 JSP 존재 여부에 따름 | JSP·메뉴 리소스에서 호출 없음 (grep 결과) | 제공하지 않음 | 제거 | GenericController.java:L93- |
| (외부) ComController | /goPagination.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpclSatExcMngList.jsp:L67, CpclSatExcMngRegist.jsp:L155 | 해당 프로그램 API | 변경(타 문서) | ComController.java:L187 |
| (외부) FileController | /file/fileList.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpclSatExcMngPopupView.jsp:L194, CpclSatExcMngRegist.jsp:L58 | 해당 프로그램 API | 변경(타 문서) | FileController.java:L81 |
| (외부) SanctnController | /sanctn/incSanctn.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpclSatExcMngPopupView.jsp:L13, CpclSatExcMngView.jsp:L12 | 해당 프로그램 API | 변경(타 문서) | SanctnController.java:L93 |
| (외부) SanctnController | /sanctn/incSanctnLine.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpclSatExcMngRegist.jsp:L14 | 해당 프로그램 API | 변경(타 문서) | SanctnController.java:L66 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/satexcmng/{동작}.do | /api/cpcl/satexcmng (리소스) |
| 요청 파라미터 | @ModelAttribute CpclSatExcMngVO (CommonVO 전체 필드 바인딩 가능, setDisallowedFields(DISALLOWED_FIELDS) CpclSatExcMngController.java:L195) | 요청 DTO (허용 필드만, @Valid) |
| 응답 형식 | ModelMap → JSP / jsonView(Map) | `{ code, message, data }` + DTO |
| 오류 응답 | 예외 로그 후 빈 목록/실패 메시지로 화면 표시 (GenericController try/catch) | HTTP 상태 + 오류 바디 |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) + pageTotalCnt | page, size, total, sort(화이트리스트) |
| 날짜 형식 | SQL에서 문자열 변환(TO_CHAR) | 동일 문자열 유지 또는 LocalDate (프론트 협의) |
| 기존 URL 호환 | .do | 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 처리(메뉴·세션 등, 상세 공통 문서) | *.do | 공통 문서 결정 따름 | dispatcher-servlet.xml:L40 |
| EgovBindingInitializer | WebBindingInitializer | 바인딩 | 전체 | Formatter 등록 | dispatcher-servlet.xml:L27 |
| @InitBinder setDisallowedFields(DISALLOWED_FIELDS) | InitBinder | 금지 필드 없음 | /cpcl/satexcmng/* | DTO 바인딩으로 대체 | CpclSatExcMngController.java:L195 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try/catch EgovBizException·Exception → StringUtil.exceptionMsg 로그 후 삼킴 (상속 메서드) | GenericController.java:L144~ | 조회 실패 시 500/4xx 응답 |
| Controller 자체 try/catch 10곳 | CpclSatExcMngController.java:L64,L66,L87,L89,L107,L109,… | @RestControllerAdvice로 일원화 |
| try/catch 없는 메서드(exceldown) → BaseException 전파 → SimpleMappingExceptionResolver 오류 JSP | dispatcher-servlet.xml:L79 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | ExcelUtil/POI (CpclSatExcMngController.java:L190) | 건수 제한 없음 (전체 조회) | POI SXSSF 스트리밍, 최대 건수 정책 결정 |
| 첨부파일 조회 | /file/fileList.do 등 공통 FileController | 공통 | 공통 파일 API |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정 따름 (세션 쿠키 유지 여부) |
| CSRF | 쓰기 API(POST/PUT/DELETE) CSRF 토큰 필요 |
| 세션 의존 | @SessionAttributes 제거 (CpclSatExcMngController.java:L33) |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | 공통 결정 | context-security.xml |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN + TB_COSY_AUTH_MENU_RSC. 이 프로그램 등록 URL 8건 (CNF_060406_01, CNF_060406_02, CNF_060406_03, CNF_060406_04, CNF_060406_05, CNF_060406_06, CNF_060406_07, CNF_060406_08) | AuthorizationManager에서 동일 테이블 로딩, TO-BE API 경로로 RSC_PTTRN 재등록 | blueit/cpms/src/main/resources/spring/context-security.xml:L109, INSERT_CPSOL_MENU.sql:L1364-L1371 |
| 세션 사용자 조회 | SQL WHERE에 세션 사용자/부서(#{suserId}/#{sdeptId}) 사용: CpclSatExcMapper.list | SecurityContextHolder 래퍼에서 사용자/부서 주입 (요청값 불신) | CommonVO.java, CommonUtil.java |
| 데이터 범위 권한 | 세션 사용자/부서 기준 필터 있음 | 서버 측 강제 유지 | CpclSatExcMngMapper.xml |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬(sortString) 처리 방식 확인 필요 (GenericServiceImpl.java:L80)
- [ ] XSS: HTMLTagFilter 의존 (web.xml:L51). REST 전환 시 출력 이스케이프 책임 결정
- [ ] 과다 바인딩: setDisallowedFields(DISALLOWED_FIELDS) → CommonVO의 suserId 등 세션 유래 필드를 요청 파라미터로 덮어쓸 위험. TO-BE DTO에서 차단
- [ ] 개인정보: 계좌번호·성명 조회 및 엑셀 다운로드 — 개인정보 접속기록/다운로드 사유 기록 대상 여부 확인 필요
- [ ] 미사용 URL 15개(쓰기 계열 포함 가능) 노출 — TB_COSY_RSC 미등록 URL의 egov-security 기본 허용 여부 확인 필요

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cpcl/satexc 패키지에 @Scheduled/Quartz 사용 없음 (검색 결과) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 알림전송(사내 TRSM) | 확인 필요 | 송신 | 알림전송(사내 TRSM) | CpclSatExcMngController.java:L26,L126 | 이벤트 | 연계 어댑터로 분리 |  |
| 알림전송(사내 TRSM) | 확인 필요 | 송신 | 알림전송(사내 TRSM) | CpclSatExcMngServiceImpl.java:L15,L56 | 이벤트 | 연계 어댑터로 분리 |  |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | StringUtil.exceptionMsg로 예외만 로그 (GenericController) | SLF4J + 공통 예외 처리 |
| 개인정보 접속기록 | 이 프로그램에서 별도 기록 없음 (Controller/ServiceImpl 검색 결과) — 공통 Interceptor 기록 여부 확인 필요 | 법적 요건 검토 후 AOP 기록 |
| SQL 로그 | 공통 설정 | 공통 |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일 (Eclipse 동적 웹 프로젝트, pom.xml 없음 → Maven/Gradle 신규 구성). 이 프로그램 고유 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 거래 사후신고 현황  목록/조회 응답 | AS-IS 이하 | 동일 조건 비교 측정 |
| NF-002 | 정합성 | 저장/수정/삭제 트랜잭션 원자성 | 부분 반영 0건 | 오류 주입 테스트 |
| NF-003 | 성능 | 엑셀 다운로드(전체 건) 메모리 사용 | 최대 데이터 건수에서 OOM 없음 | 대량 데이터 테스트 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CpclSatExcMngMapper SQL (list, view, update, updateSttus, save, updateReprtSttus, userList, selectExcDetail, insertItemHist) (@MybatisTest) | 검색조건·분기별 결과 |
| API 비교 테스트 | updateSttus.do, ajaxList.do, view.do, ajaxTrsmSend.do, confmAll.do, exceldown.do AS-IS 모델/JSON vs TO-BE JSON | 건수·값·정렬 일치 |
| SQL 결과 비교 | 페이징(1·마지막 페이지) 결과·총건수 | 100% 일치 |
| 쓰기 검증 | 저장 후 테이블 값·이력 비교 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpclSatExcMngController의 GenericController 상속을 제거하고 실사용 12개 URL 기능만 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 |  |
| REQ-EGV-002 | CpclSatExcMngServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 생성자 주입 @Service로 전환한다 | 5.1 | TC-EGV-002 |  |
| REQ-EGV-003 | CpclSatExcMngMapper의 egov @Mapper·GenericMapper 상속을 MyBatis @Mapper(사용 SQL 9개 메서드)로 전환한다 | 5.1, 6.2 | TC-EGV-003 |  |
| REQ-EGV-004 | BaseException/EgovBizException 의존을 공통 업무 예외로 대체한다 | 5.1, 7.4 | TC-EGV-004 |  |
| REQ-EGV-005 | 메시지 키 조회(egovMessageSource 16건: common.msg.save.fail, common.msg.save.success, cpw.cl.sat.excPopupTitle, common.msg.trsm.fail, common.msg.trsm.success…)를 Spring MessageSource로 동일 키 조회한다 | 5.1 | TC-EGV-005 |  |
| REQ-EGV-006 | resultType EgovMap을 DTO로 바꾸되 응답 키(camelCase)를 AS-IS와 동일하게 유지한다 | 5.1, 6.2 | TC-EGV-006 |  |
| REQ-DAT-001 | SQL 9건(select 4, update 4, insert 1)을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 |  |
| REQ-DAT-002 | mybatis-paginator PageBounds 페이징을 TO-BE 페이징으로 대체하고 결과·총건수가 같아야 한다 | 6.2, 7.2 | TC-DAT-002 |  |
| REQ-DAT-003 | 정렬(sortString)은 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-DAT-003 |  |
| REQ-DAT-004 | 서비스 트랜잭션 경계를 AS-IS와 동일하게 유지하고 AOP·클래스 @Transactional 중복을 일원화한다 | 6.3 | TC-DAT-004 |  |
| REQ-WEB-001 | /cpcl/satexcmng/updateSttus.do(상태 변경) 기능을 `PATCH /api/cpcl/satexcmng/{planId}/status`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-001 |  |
| REQ-WEB-002 | /cpcl/satexcmng/ajaxList.do, /cpcl/satexcmng/list.do, /cpcl/satexcmng/search.do(목록(Ajax) / 목록 조회 / 목록 검색) 기능을 `GET /api/cpcl/satexcmng`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-002 |  |
| REQ-WEB-003 | /cpcl/satexcmng/popup/view.do(상세 조회) 기능을 `GET /api/cpcl/satexcmng/popup/{planId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-003 |  |
| REQ-WEB-004 | /cpcl/satexcmng/ajaxTrsmSend.do(알림) 기능을 `POST /api/cpcl/satexcmng/trsm-send`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-004 |  |
| REQ-WEB-005 | /cpcl/satexcmng/confmAll.do(confmAll) 기능을 `POST /api/cpcl/satexcmng/confm-all`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-005 |  |
| REQ-WEB-006 | /cpcl/satexcmng/exceldown.do(엑셀 다운로드) 기능을 `GET /api/cpcl/satexcmng/excel`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-006 |  |
| REQ-WEB-007 | /cpcl/satexcmng/ajaxUpdate.do(수정(Ajax)) 기능을 `PUT /api/cpcl/satexcmng/{planId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-007 |  |
| REQ-WEB-008 | /cpcl/satexcmng/modify.do, /cpcl/satexcmng/view.do(수정 화면 데이터 조회 / 상세 조회) 기능을 `GET /api/cpcl/satexcmng/{planId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-008 |  |
| REQ-WEB-009 | /cpcl/satexcmng/save.do(저장) 기능을 `PUT /api/cpcl/satexcmng (upsert)`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-009 |  |
| REQ-WEB-010 | 사용처가 없는 URL 15개는 TO-BE에서 제공하지 않는다 (명시 메서드 0개는 사용처 재확인 후) | 7.1 | TC-WEB-010 |  |
| REQ-WEB-011 | @SessionAttributes 세션 저장을 제거한다 | 7.6 | TC-WEB-011 |  |
| REQ-WEB-012 | 화면이 호출하는 타 프로그램/공통 URL(/goPagination.do, /file/fileList.do, /sanctn/incSanctn.do, /sanctn/incSanctnLine.do)은 해당 문서의 TO-BE API로 연결한다 | 5.2, 7.1 | TC-WEB-012 |  |
| REQ-SEC-001 | URL 권한(CNF_060406_01, CNF_060406_02, CNF_060406_03, CNF_060406_04 등)을 TO-BE API 경로로 재등록하고 권한 없는 사용자는 403을 받는다 | 8.1 | TC-SEC-001 |  |
| REQ-SEC-002 | 요청 바인딩은 DTO 허용 필드로 제한한다 (suserId 등 세션 유래 필드 바인딩 금지) | 8.2 | TC-SEC-002 |  |
| REQ-SEC-003 | 개인정보(계좌번호·성명) 조회·엑셀 다운로드의 접속기록 대상 여부를 결정하고 대상이면 기록한다 | 8.2, 11 | TC-SEC-003 |  |
| REQ-INT-001 | 알림전송(사내 TRSM) 연계(CpclSatExcMngController.java:L26,L126)를 연계 어댑터로 분리하고 실패 처리·재시도를 정의한다 | 10 | TC-INT-001 |  |
| REQ-INT-002 | 알림전송(사내 TRSM) 연계(CpclSatExcMngServiceImpl.java:L15,L56)를 연계 어댑터로 분리하고 실패 처리·재시도를 정의한다 | 10 | TC-INT-002 |  |
| REQ-INT-003 | 전자결재 후처리(sanctnAfterCall) 계약을 TO-BE 결재 콜백으로 유지한다 | 5.2 | TC-INT-003 |  |
| REQ-LOG-001 | 예외를 로그 후 삼키는 패턴을 제거하고 오류 응답을 반환한다 | 7.4, 11 | TC-LOG-001 |  |
| REQ-NF-001 | 목록·조회 응답 성능이 AS-IS 이하이고 엑셀은 스트리밍으로 생성한다 | 13 | TC-NF-001 |  |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | EgovMap→DTO 전환 시 응답 키(camelCase) 변경으로 프론트 불일치 | 중 | 중 | 키 매핑 비교 테스트 |  |
| RSK-002 | 페이징 플러그인 교체로 총건수·정렬 차이 | 중 | 중 | SQL 결과 비교 자동화 |  |
| RSK-003 | Generic 상속 제거 시 등록/수정 공통 처리(등록자·일시 세팅 등) 누락 | 상 | 중 | GenericServiceImpl insert/update 동작 목록화 후 이식 |  |
| RSK-004 | 엑셀 전체건 메모리 적재 (XSSF) | 중 | 하 | SXSSF |  |
| RSK-005 | 타 도메인 서비스/Mapper 의존으로 전환 순서 제약 | 중 | 중 | 의존 프로그램과 동시 전환 또는 인터페이스 선분리 |  |
| RSK-006 | 결재 후처리 콜백 누락 시 업무 상태 미갱신 | 상 | 중 | 결재 시나리오 통합 테스트 |  |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | TB_COSY_RSC 미등록 URL의 접근 허용 여부(egov-security 동작) | 8.2 | 공통/보안 |  | 미결 |  |
| 2 | 개인정보 접속기록 대상 여부 | 8.2 | 개인정보보호 담당 |  | 미결 |  |
| 3 | paginator Order 정렬 처리 안전성 | 6.2 | 개발 |  | 미결 |  |
| 4 | 라이브러리 버전(WEB-INF/lib 부재) | 3.1 | 운영팀 |  | 미결 |  |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + Tiles 뷰 | @RestController + DTO |
| GenericServiceImpl/EgovAbstractServiceImpl | @Service |
| egovframework.rte.psl.dataaccess.mapper.Mapper | org.apache.ibatis.annotations.Mapper |
| EgovMap | 응답 DTO |
| PageBounds/PageList | page/size/total DTO |
| EgovMessageSource | MessageSource |
| @SessionAttributes | 제거 |
| ExcelUtil(XSSF) | POI SXSSF 공통 엑셀 |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController 1 / GenericServiceImpl 1 / GenericMapper 1
- [x] EgovMessageSource 사용 16건 / EgovPropertyService 미사용 / EgovIdGnrService 미사용
- [x] `${` 검색: 0건
- [x] DB 종속 문법: TO_CHAR, TO_DATE, || 결합, SYSDATE, MERGE, NVL, DECODE
- [x] 뷰 반환: view.do, list.do, modify.do, search.do, view.do (Tiles)
- [x] JSON 반환: ajaxList.do, ajaxTrsmSend.do, confmAll.do, ajaxUpdate.do
- [x] javax.servlet import: CpclSatExcMngController.java:L8-L9
- [x] 파일 업로드 없음 · 엑셀 있음 · 결재 연계 있음
- [x] 배치·연계: 배치 없음 / 연계 알림전송(사내 TRSM)
