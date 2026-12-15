# [CpcnCtrtRslt] 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 83 | CPW_070201 | 준법활동 관리(관리부서) > 클린계약정보 관리 > 계약결과 등록 | /cpcn/ctrtrslt/list.do | 첨부파일, 결재(조회 표시만) | 진입: CpcnCtrtRsltController / CpcnCtrtRsltService └ CpcnCtrtRsltServiceImpl / CpcnCtrtRsltMapper (+ CpcnCtrtRsltMapper.xml) · 호출: CpcnCtrtRcept*(Controller/Service/Impl/Mapper) — `/cpcn/ctrtrcept/incCpcnCtrtRceptView.do` include |

- 메뉴 근거: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L138~L139 (CPW_070200 클린계약정보 관리 > CPW_070201 계약결과 등록), 리소스 L1528~L1537, 메뉴-리소스 L2961~L2970
- 분석 대상 소스
  - blueit/cpms/src/main/java/com/tyli/cpms/cpcn/ctrtrslt/CpcnCtrtRsltController.java (104줄)
  - blueit/cpms/src/main/java/com/tyli/cpms/cpcn/ctrtrslt/CpcnCtrtRsltService.java (24줄), CpcnCtrtRsltServiceImpl.java (164줄), CpcnCtrtRsltMapper.java (47줄), CpcnCtrtRsltVO.java (867줄)
  - blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcn/ctrcrslt/CpcnCtrtRsltMapper.xml (456줄, 폴더명 철자 `ctrcrslt`)
  - JSP: blueit/cpms/WebContent/WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltList.jsp, CpcnCtrtRsltView.jsp, CpcnCtrtRsltRegist.jsp
  - 같은 패키지의 CpcnCtrtRsltPopup*(팝업)은 계약결과 보고(CpcnCtrtRsltReprt_pgm_request.md)에서 상세 분석

---

## 0. 템플릿 사용 안내

표기 규칙

| 구분 | 의미 | 관련 장 |
|---|---|---|
| ENV | 실행 환경 (JDK, WAS, OS) | 2, 12 |
| LIB | 의존성·라이브러리 | 3 |
| CFG | 설정 (XML → Java Config / YAML) | 4 |
| EGV | eGov 프레임워크 의존 코드 | 5 |
| DAT | 데이터 접근·트랜잭션 | 6 |
| WEB | 웹 계층·API | 7 |
| SEC | 보안·인증·권한 | 8 |
| BAT | 배치·스케줄러 | 9 |
| INT | 외부 연계 | 10 |
| LOG | 로깅·예외·모니터링 | 11 |
| BLD | 빌드·배포 | 12 |
| NF | 비기능 | 13 |

- 요구사항 ID: REQ-[구분]-[순번]
- 출처: `blueit/cpms/상대경로:L라인`
- 전환 방식: 유지 · 변경 · 대체 · 제거 · 신규 / 우선순위: 상·중·하 / 난이도: 상·중·하
- 소스로 확인되지 않는 내용은 "확인 필요"로 표기

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | CPMS 백엔드 — 화면 메뉴 "클린계약정보 관리 > 계약결과 등록"(CPW_070201), 프로그램 CpcnCtrtRslt (CpcnCtrtRsltController/Service/ServiceImpl/Mapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 (egovframework.rte.* 패키지) / Spring 3.2 XML 스키마, Java 1.8, Tomcat 8.5/9.0 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 LTS (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 화면 3종은 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcnCtrtRsltController(URL), CpcnCtrtRsltService/Impl(입찰결과·OPEN회의·GW문서 저장 로직), CpcnCtrtRsltMapper + XML(SQL 18건), CpcnCtrtRsltVO |
| 제외 범위 | CpcnCtrtRcept*(계약접수, 의존 관계만 기재), CpcnCtrtRsltPopup*(계약결과 보고 문서에서 분석), 공통 FileService·SanctnService·ExcelUtil(3.0 공통프로그램 문서) |
| 전환 원칙 | 업무 로직(입찰결과 일괄 삭제 후 재입력, 검토 상태 변경)은 유지, 프레임워크·설정·라이브러리만 전환, GenericController/GenericServiceImpl 상속 구조 제거 |
| 전제 조건 | DB 스키마 변경 없음 (TB_CPCN_CTRT_RSLT 외 6개 테이블 그대로 사용) |
| 제약 사항 | 기존 권한 리소스(TB_COSY_RSC의 /cpcn/ctrtrslt/*.do) 기반 권한 체계와 호환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 시스템 |
| TO-BE | 전환 후 Spring Boot 기반 시스템 |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 클린계약 | 계약 접수(CpcnCtrtRcept) → 결과 등록(본 프로그램) → 결과 보고(CpcnCtrtRsltReprt, 결재) 흐름의 업무 |
| 접수 검토 | 관리부서가 접수건을 반려(CPW_313_003)/확인(CPW_313_004) 처리 — `updateSttus.do` |
| OPEN회의 / GW문서 | 그룹웨어 회의(TB_COCM_GWMTG)·문서(TB_COCM_GWDOC) 참조 정보 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | 공통 기준선 (.settings facet) |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | 본 프로그램: CpcnCtrtRsltController.java:L6~L7, CpcnCtrtRsltServiceImpl.java:L5 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+ / Gradle | 변경 | |
| 퍼시스턴스 | MyBatis + eGov MapperConfigurer + mybatis-paginator | MyBatis 3.5+ starter | 변경 | |
| 뷰 | JSP + Tiles3 | REST API + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션, session-timeout 60분 (web.xml:L149), 본 Controller는 @SessionAttributes 사용 (CpcnCtrtRsltController.java:L28) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcn.ctrtrslt | 클린계약 결과 등록 (+ 결과 팝업) | 10 (본 프로그램 5: Controller/Service/ServiceImpl/Mapper/VO) | Popup 5개 클래스는 계약결과 보고 문서 |
| com.tyli.cpms.cpcn.ctrtrcept | 클린계약 접수 (호출 대상) | 5 | include 화면 제공 |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 상속 |

### 2.4 소스 규모 (본 프로그램)

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 (1,206줄) | Controller 104 / Service 24 / ServiceImpl 164 / Mapper 47 / VO 867 |
| Controller 수 / URL 수 | 1 / 상속 URL 25개(22 메서드) 중 화면 사용 9개 | 7.1 참조 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 18 (+ resultMap 1, 주석 처리 1) | MyBatis |
| JSP 수 | 3 | List / View / Regist |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (본 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 (WEB-INF/lib 없음) | BaseException, EgovBizException | 자체 업무 예외 클래스 | - | 대체 | CpcnCtrtRsltController.java:L23~L24 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | @org.apache.ibatis.annotations.Mapper, Map/DTO | Boot 관리 | 대체 | CpcnCtrtRsltMapper.java:L9~L10 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList (GenericController 경유) | PageHelper 또는 자체 OFFSET 페이징 | - | 대체 | GenericController.java:L775~L830 |
| 4 | org.apache.poi (XSSF) | 미확인 | 엑셀 다운로드 (ExcelUtil 경유) | POI 최신 (SXSSF) | 최신 | 변경 | ExcelUtil.java:L50~L56, L164 |
| 5 | commons-fileupload (CommonsMultipartResolver) | 미확인 | 첨부파일 업로드 | StandardServletMultipartResolver | Boot 관리 | 대체 | context-common.xml:L70~L74 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator (miemiedev) | 미확인 | 유지보수 중단, MyBatis 3.5+ 호환 확인 필요 | PageHelper / 자체 페이징 | 공통 기준선 |
| Commons FileUpload | 미확인 | Jakarta 미지원 | Spring 표준 Multipart | context-common.xml:L71 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 (본 프로그램 직접 사용 없음) | - | - | - | - | 공통(CAS 라이선스 필터, ClipReport)은 공통 문서 참조 |

## 4. 설정 분석

### 4.1 web.xml 분석 (본 프로그램 관련만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | utf-8, *.do | server.servlet.encoding | WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 — 특이사항(partclrMatter, rm 등 텍스트) 저장값에 영향 | FilterRegistrationBean 또는 출력 이스케이프 정책 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | 기존 URL 호환 여부 결정 | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (본 프로그램 관련만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CpcnCtrtRsltMapper 스캔·XML 로딩 | @MapperScan + mybatis.mapper-locations | 변경 | 공통 기준선 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpcnCtrtRsltServiceImpl 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-common.xml | CommonsMultipartResolver (maxUploadSize 주석, maxInMemorySize 200,000,000) | 입찰별 첨부 업로드 | spring.servlet.multipart.* | 대체 | context-common.xml:L66~L74 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 반환 | 제거 / @RestControllerAdvice | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | 본 프로그램이 직접 읽는 property 없음 (GenericServiceImpl의 propertiesService 주입만 상속) | - | GenericServiceImpl.java:L32~L33 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcnCtrtRsltVO, CpcnCtrtRsltService> (사내 공통, eGov 의존) | 상속 | CpcnCtrtRsltController.java:L29 | 25개 URL 자동 생성, Tiles 뷰명 계산(tilessub/cpcn/ctrtrslt/CpcnCtrtRslt{List,View,Regist}), 리다이렉트 | 상속 제거, 명시적 @RestController 메서드로 재작성 | 중 |
| GenericServiceImpl<CpcnCtrtRsltVO, CpcnCtrtRsltMapper> → EgovAbstractServiceImpl | 상속 | CpcnCtrtRsltServiceImpl.java:L16 / GenericServiceImpl.java:L27 | mapper 주입(ApplicationContextUtils.getBeanByType), fileService·sanctnService 상속 | 상속 제거, 생성자 주입 @Service | 중 |
| GenericMapper<CpcnCtrtRsltVO> | 상속 | CpcnCtrtRsltMapper.java:L13 | list/view/duplchk/save/insert/update/updateSttus/delete 시그니처 | 필요한 메서드만 선언한 @Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | CpcnCtrtRsltMapper.java:L9, L12 | MapperConfigurer 스캔 대상 표시 | @org.apache.ibatis.annotations.Mapper | 하 |
| EgovMap | 반환/파라미터 타입 | CpcnCtrtRsltMapper.java:L17~L45, CpcnCtrtRsltServiceImpl.java:L59~L66, L122~L132, CpcnCtrtRsltVO.java:L8 | 목록·회의·GW문서 결과/입력 맵 | 전용 DTO (record) 또는 Map<String,Object> + camelCase 설정 | 중 |
| BaseException / EgovBizException | throws / catch | CpcnCtrtRsltController.java:L23~L24, L55; 모든 Mapper/Service 메서드 | 업무 예외 | 업무 예외 클래스 + @RestControllerAdvice | 하 |
| EgovMessageSource (com.tyli.com.cmm, egov 공통 래퍼) | 주입(상속) | CpcnCtrtRsltController.java:L49, L54, L74~L90 | 저장 결과·엑셀 헤더 메시지 (cpw.cpcn.*, common.*) | Spring MessageSource | 하 |
| EgovPropertyService | 주입(상속) | GenericController.java:L49~L50 | 본 프로그램 직접 사용 없음 | 제거 | 하 |
| PageBounds/PageList (mybatis-paginator) | 상속 로직 | GenericController.java:L154~L155, L775~L830 (list.do) | 목록 페이징(pageUnit 기본 20) | page/size 파라미터 + COUNT 쿼리 | 중 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO.java:L126~L132 → CommonUtil.java:L37~L62 | VO 생성 시 suserId/suserBgnde 세팅 → SQL `#{suserId}` 등록자 | SecurityContextHolder 기반 현재 사용자 주입 | 중 |
| EgovIdGnrService | 간접 | FileServiceImpl(unityIdService) | 첨부 UNITY_ID 채번 (comFileArr) | 공통 문서에서 처리 | - |
| EgovFileScrty | 간접 | FileServiceImpl.java:L364 | 첨부 ID 암호화 | 공통 문서에서 처리 | - |

> 패키지: egovframework.rte.* (eGovFrame 3.x 이하)

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 위치 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 (사내 FileService) | com.tyli.cpms.cocm.file | Y (사내 개발) | CpcnCtrtRsltServiceImpl.java:L26, L37 `fileService.comFileArr(request, entity, "S")` | 업로드 API 분리, 결과 저장 API는 fileId만 받음 | 입찰 1건당 2개(스캔본·협의서) |
| 결재 (사내 SanctnService) | com.tyli.cpms.cosy.sanctn | Y | 본 프로그램은 저장 시 결재 미사용(insert/update 오버라이드에서 sanctnService 호출 제거). View 화면에서 보고 결재 이력만 include | 결재 조회 API 재사용 | CpcnCtrtRsltView.jsp:L12~L17 |
| 공통코드 태그 | ct:comm | Y | CpcnCtrtRsltList.jsp (COM_030 상태 콤보) | 공통코드 API | |
| 페이징 include | /goPagination.do | Y | CpcnCtrtRsltList.jsp:L87 | 프론트 페이징 컴포넌트 | |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 표준프레임워크 의무 여부 |
| GenericController 상속 | 유지(재작성) / 제거 | 제거 권고 | 상속만으로 SQL 없는 URL(delete.do, save.do, ajaxDuplChk.do 등)이 노출됨 (7.1) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 단일 DataSource |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcn/ctrcrslt/CpcnCtrtRsltMapper.xml | MyBatis | CpcnCtrtRsltMapper | 18 (select 7, insert 5, update 2, delete 4) + resultMap 1, 주석 SQL 1 | SYSDATE, TO_CHAR, NVL, ROWNUM, LISTAGG WITHIN GROUP, DENSE_RANK() OVER, `\|\|` 문자열 결합 | namespace 유지, Oracle 유지 시 그대로, ROWNUM은 FETCH FIRST 권고 | 중 | 전체 |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | Oracle 종속 문법 | 호출 위치 | 비고 | 출처 |
|---|---|---|---|---|---|---|
| (resultMap) rsltBidMap | resultMap | - | - | listBid | `<collection select="listBidEnt">`, `<collection select="listGwdoc">` 중첩 select → 입찰건수만큼 N+1 쿼리 | CpcnCtrtRsltMapper.xml:L5~L11 |
| list | select | TB_CPCN_CTRT_RCEPT A ⟕ TB_CPCN_CTRT_RSLT B, TB_COSY_CODE, TB_COSY_PSN_USER_HIST, TB_COSY_PSN_DEPT_HIST, TB_COSY_PSN_USER, 스칼라 서브쿼리(TB_CPCN_CTRT_RCEPT_DEPT, _BID, TB_CPCN_CTRT_REPRT_DTLS/REPRT) | TO_CHAR(날짜), `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | GenericController.list (list.do/search.do) + PageBounds | 고정조건 A.STTUS_CD_ID IN ('CPW_313_002','CPW_313_004'), srchTy=nm/cn/etc, srchSttusCdId | L13~L79 |
| view | select | TB_CPCN_CTRT_RCEPT ⟕ TB_CPCN_CTRT_RSLT, 결재ID 서브쿼리(TB_CPCN_CTRT_REPRT) | TO_CHAR | view.do / modify.do | C1 조인은 A.STTUS_CD_ID인데 선택은 B.STTUS_CD_ID → STTUS_CD_NM 불일치 가능(확인 필요). SANCTN_ID 서브쿼리 복수행 시 ORA-01427 가능(확인 필요) | L82~L114 |
| insert | insert | TB_CPCN_CTRT_RSLT | SYSDATE | CpcnCtrtRsltServiceImpl.insert | RGS/UPD_USER_ID=#{suserId} | L116~L126 |
| update | update | TB_CPCN_CTRT_RSLT | SYSDATE | CpcnCtrtRsltServiceImpl.update | | L128~L136 |
| updateSttus | update | TB_CPCN_CTRT_RCEPT (접수 테이블!) | SYSDATE | GenericServiceImpl.updateSttus ← Controller.updateSttus | 결과 프로그램이 접수 테이블 상태·검토의견(EXMNT_*)을 직접 갱신 | L139~L147 |
| listBid | select | TB_CPCN_CTRT_RCEPT_BID ⟕ TB_CPCN_CTRT_RSLT_BID | - | addViewReference (bidList) | resultMap rsltBidMap | L150~L164 |
| insertBid | insert | TB_CPCN_CTRT_RSLT_BID | SYSDATE | comSave | | L166~L176 |
| deleteBid | delete | TB_CPCN_CTRT_RSLT_BID | - | comSave | CTRT_ID 단위 전체 삭제 | L178~L181 |
| listBidEnt | select | TB_CPCN_CTRT_RCEPT_BID_ENT ⟕ TB_CPCN_CTRT_RSLT_BID_ENT | NVL(B.ENTEND_AT, A.BID_AT) | rsltBidMap 중첩 | | L184~L204 |
| insertBidEnt | insert | TB_CPCN_CTRT_RSLT_BID_ENT | SYSDATE | comSave | | L206~L216 |
| deleteBidEnt | delete | TB_CPCN_CTRT_RSLT_BID_ENT | - | comSave | | L218~L221 |
| listGwmtg | select | TB_CPCN_CTRT_RSLT ⟕ TB_CPCN_CTRT_RSLT_MTG ⋈ TB_COCM_GWMTG | - | addViewReference (mlist) | MTG_URL 컬럼 중복 선택 | L225~L242 |
| insertGwmtg | insert | TB_CPCN_CTRT_RSLT_MTG | SYSDATE | comSave (EgovMap 파라미터) | EgovMap에 suserId 키가 없음 → RGS_USER_ID NULL 저장 가능(확인 필요) | L244~L250 |
| deleteGwmtg | delete | TB_CPCN_CTRT_RSLT_MTG | - | comSave (String ctrtId) | WHERE CTRT_ID = `#{mtgId}` — 단일 String 파라미터라 동작하나 이름 불일치 | L252~L255 |
| listGwdoc | select | TB_CPCN_CTRT_RCEPT_BID ⟕ TB_CPCN_CTRT_RSLT_BID_GWDOC ⋈ TB_COCM_GWDOC | - | rsltBidMap 중첩 | | L258~L274 |
| insertGwdoc | insert | TB_CPCN_CTRT_RSLT_BID_GWDOC | SYSDATE | comSave (EgovMap) | insertGwmtg와 같은 suserId 누락 가능(확인 필요) | L276~L282 |
| deleteGwdoc | delete | TB_CPCN_CTRT_RSLT_BID_GWDOC | - | comSave | | L284~L287 |
| excelList | select | list 조인 + TB_CPCN_CTRT_RCEPT_BID, TB_CPCN_CTRT_RSLT_MTG, TB_COCM_GWMTG | LISTAGG(ENT_NM, ',') WITHIN GROUP (L327), ROWNUM = 1 (L340), DENSE_RANK() OVER (L349), TO_CHAR | Controller.exceldown | PRIOR_ENT 서브쿼리의 B2 조인에 BID_ENT_ID 조건 없음 → 1순위 업체가 아닌 업체명이 나올 수 있음(확인 필요, L332~L341) | L289~L388 |
| (popupList) | 주석 | - | - | 미사용 | 팝업 Mapper로 이전된 것으로 보임 | L390~L455 |

- GenericMapper에 선언됐으나 XML에 SQL이 없는 id: `duplchk`, `save`, `delete` → 호출 시 MyBatis BindingException(Invalid bound statement) 발생 예상 (확인 필요). 화면 View의 삭제 버튼이 `delete.do`를 호출함 (CpcnCtrtRsltView.jsp:L220).
- `${}` 사용: **없음** (CpcnCtrtRsltMapper.xml 전체 grep 결과 0건). SQL Injection 위험 위치 없음.
- (+) 조인, DECODE, CONNECT BY: 없음.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpcnCtrtRsltServiceImpl 전 메서드 (insert/update/comSave는 private이라 insert/update 트랜잭션에 포함) | 클래스 레벨 @Transactional(rollbackFor=Exception.class), 조회 메서드 readOnly | context-transaction.xml (공통 기준선) |
| 클래스 애노테이션 | @Transactional | GenericServiceImpl 상속 | 위와 통합 | GenericServiceImpl.java:L26 |
| 원자성 요구 | 결과 저장 = RSLT insert/update + MTG·GWDOC·BID·BID_ENT 4개 테이블 삭제 후 재입력 + 첨부 저장 | 한 트랜잭션 | 동일 유지 필수 | CpcnCtrtRsltServiceImpl.java:L23~L137 |
| 예외 삼킴 | Controller에서 EgovBizException/Exception catch 후 메시지만 FlashAttribute로 전달 | 롤백은 Service 경계에서 이미 완료 | @RestControllerAdvice로 오류 응답 | CpcnCtrtRsltController.java:L55~L59 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 결과 키 | 채번 없음 — 접수 CTRT_ID 그대로 사용 | TB_CPCN_CTRT_RSLT.CTRT_ID | 유지 |
| 첨부 UNITY_ID | FileService.comFileArr 내부 EgovIdGnrService + EgovFileScrty 암호화 | TB_COCM_IDGEN (확인 필요) | 공통 파일 서비스 문서에 따름 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

기준: `@RequestMapping("/cpcn/ctrtrslt/*")` (CpcnCtrtRsltController.java:L27) + GenericController 상속 URL. "화면 사용"은 JSP grep 결과.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpcnCtrtRsltController (상속) | /cpcn/ctrtrslt/list.do | GET/POST | String (뷰) | tilessub/cpcn/ctrtrslt/CpcnCtrtRsltList (PageBounds 페이징) | 메뉴 진입, View·Regist "목록" 버튼 | GET /api/cpcn/ctrt-results?page&size&srchTy&srchWrd&srchSttusCdId | 변경 | GenericController.java:L143; CpcnCtrtRsltView.jsp:L217; CpcnCtrtRsltRegist.jsp:L263 |
| (상속) | /cpcn/ctrtrslt/search.do | GET/POST | String (뷰) | 동일 (검색조건 유지) | List 검색 버튼 | 위와 동일 | 변경 | GenericController.java:L143; CpcnCtrtRsltList.jsp:L29 |
| (상속 + addViewReference 오버라이드) | /cpcn/ctrtrslt/view.do | POST | String (뷰) | CpcnCtrtRsltView + model `mlist`(OPEN회의), `bidList`(입찰·업체·GW문서) | List 행 클릭(결과상태 존재 시) | GET /api/cpcn/ctrt-results/{ctrtId} | 변경 | GenericController.java:L203; CpcnCtrtRsltController.java:L35~L41; CpcnCtrtRsltList.jsp:L103 |
| (상속 + addViewReference) | /cpcn/ctrtrslt/modify.do | POST | String (뷰) | CpcnCtrtRsltRegist (registFlag: 결과 상태 없으면 insert) | List 행 클릭(결과 미등록), View "수정" | GET /api/cpcn/ctrt-results/{ctrtId} (등록/수정 폼 데이터 동일) | 변경 | GenericController.java:L246; CpcnCtrtRsltList.jsp:L101; CpcnCtrtRsltView.jsp:L219 |
| (상속, Service.insert 오버라이드) | /cpcn/ctrtrslt/insert.do | POST multipart | ModelAndView (RedirectView → view.do) + Flash(resultCd, message) | redirect | Regist 임시저장(COM_030_001)/확정(COM_030_002) — 신규 | POST /api/cpcn/ctrt-results/{ctrtId} (JSON + fileId) | 변경 | GenericController.java:L308~L331; CpcnCtrtRsltRegist.jsp:L390~L393 |
| (상속, Service.update 오버라이드) | /cpcn/ctrtrslt/update.do | POST multipart | ModelAndView (Redirect → view.do) | redirect | Regist 임시저장/확정 — 수정 | PUT /api/cpcn/ctrt-results/{ctrtId} | 변경 | GenericController.java:L343~L366; CpcnCtrtRsltRegist.jsp:L390~L393 |
| CpcnCtrtRsltController (오버라이드) | /cpcn/ctrtrslt/updateSttus.do | POST | ModelAndView (Redirect: CPW_313_004이면 modify.do, 아니면 list.do) | redirect | Regist 접수검토 "반려(CPW_313_003)"/"확인(CPW_313_004)" | PATCH /api/cpcn/ctrt-receipts/{ctrtId}/review {sttusCdId, exmntOpn} | 변경 | CpcnCtrtRsltController.java:L45~L67; CpcnCtrtRsltRegist.jsp:L458~L470 |
| CpcnCtrtRsltController (오버라이드) | /cpcn/ctrtrslt/exceldown.do | POST | void (Response 직접 출력, POI XSSF) | 엑셀 "클린계약 결과 정보" 9컬럼 | List 엑셀 버튼 | GET /api/cpcn/ctrt-results/excel | 변경 | CpcnCtrtRsltController.java:L69~L96; CpcnCtrtRsltList.jsp:L38 |
| (상속) | /cpcn/ctrtrslt/delete.do | POST | ModelAndView (Redirect → list.do) | redirect | View "삭제" 버튼 (calBtn=true, 즉 확정 전) | DELETE /api/cpcn/ctrt-results/{ctrtId} — **XML에 delete SQL 없음, 동작 확인 필요** | 변경(확인 필요) | GenericController.java:L407~L423; GenericServiceImpl.java:L142~L146; CpcnCtrtRsltView.jsp:L218~L220 |
| (상속, 화면 미사용) | regist.do, listAll.do, searchAll.do, save.do, ajaxDuplChk.do, ajaxList.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldownJxls.do, exceldownJsp.do | - | String / ModelAndView(jsonView) / void | - | JSP에서 호출 없음 (grep) | 제거 (save/duplchk/delete 계열은 SQL 없음) | 제거 | GenericController.java:L174~L754 |
| 호출 대상: CpcnCtrtRceptController | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | GET (c:import) | String (뷰) | /cpcn/ctrtrcept/IncCpcnCtrtRceptView (접수정보 블록) | View·Regist 상단 | GET /api/cpcn/ctrt-receipts/{ctrtId} (계약접수 문서) | 변경 | CpcnCtrtRceptController.java:L161~L177; CpcnCtrtRsltView.jsp:L23; CpcnCtrtRsltRegist.jsp:L14 |
| 호출 대상: 공통 | /sanctn/incSanctn.do, /file/fileList.do, /file/fileUploadArr.do, /goPagination.do, /cosy/gwmtg/list.do(팝업), /cosy/gwdoc/list.do(팝업) | GET | 뷰 include / 팝업 | 결재이력, 첨부목록·업로드, GW회의·문서 선택 팝업 | View·Regist·List | 공통 API | 변경 | CpcnCtrtRsltView.jsp:L14, L193, L205; CpcnCtrtRsltRegist.jsp:L69, L202, L239, L251; js/common.js:L1976~L2018 |

- 권한 리소스에 `updateSttus.do`가 등록되어 있지 않음 (INSERT_CPSOL_MENU.sql:L1528~L1537에 list/search/view/regist/modify/insert/update/delete/exceldown만 존재). 미등록 URL의 접근 통제 방식 확인 필요 (8장).
- 화면 상태 분기 불일치: List의 fn_view는 결과상태(`resultSttusCdId`, COM_030_*)를 COM_021_003/COM_021_005와 비교함 → 결과 미등록일 때만 modify.do, 그 외는 view.do로 감 (CpcnCtrtRsltList.jsp:L97~L104). 의도 확인 필요.

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcn/ctrtrslt/{동작}.do | /api/cpcn/ctrt-results/{ctrtId} |
| 요청 파라미터 | @ModelAttribute VO + 동적 이름 파라미터 `partclrMatter_{bidId}`, `bidEntIdArr_{bidId}`, `entendAt_{bidId}_{bidEntId}` 등 request.getParameter 직접 조회 | JSON @RequestBody: `{ chrgOpinion, sttusCdId, mtgIds[], bids:[{bidId, partclrMatter, scanFileId, cnsulFileId, docIds[], ents:[{bidEntId, entendAt, bidPc, evlScore, priorRank, cnclsAt, rm}]}] }` |
| 응답 형식 | Tiles 뷰 / RedirectView + FlashAttribute(resultCd, message) | 공통 응답 { code, message, data } |
| 오류 응답 | 메시지만 Flash, 상세는 로그 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit=20, sortString) | page, size, total |
| 기존 URL 호환 | - | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor / CustomLocaleInterceptor | Interceptor | 공통 (메뉴·로케일) | 전체 | 공통 문서 | dispatcher-servlet.xml:L40, L56 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | WebDataBinder | 바인딩 금지 필드 없음 → suserId 등 감사 필드도 요청으로 덮어쓰기 가능 | 본 Controller | DTO 분리로 해결 | CpcnCtrtRsltController.java:L98~L103 |
| @SessionAttributes(types=CpcnCtrtRsltVO.class) | 세션 | VO를 세션에 보관 (SessionStatus.setComplete 호출 없음) | 본 Controller | 제거 (Stateless) | CpcnCtrtRsltController.java:L28 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller catch(EgovBizException/Exception) → StringUtil.getExceptionMsg → Flash 메시지 | CpcnCtrtRsltController.java:L55~L59 | @RestControllerAdvice + 업무 예외 코드 |
| 조회 오류 삼킴 (list/view는 로그만 남기고 빈 화면) | GenericController.java:L157~L161, L210~L215 | 오류 응답 반환 |
| SimpleMappingExceptionResolver | dispatcher-servlet.xml:L79 | 제거 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 업로드 (입찰별 2종) | Regist에서 `/file/fileUploadArr.do` include (pfileVriablNm=scanUnityId_{bidId}, cnsulUnityId_{bidId}) → Service.insert/update에서 `fileService.comFileArr(request, entity, "S")` → unityIdArr[i*2]=스캔본, [i*2+1]=협의서 | maxUploadSize 미설정(주석), maxInMemorySize 200,000,000. 확장자 제한은 FileService 확인 필요 | 파일 업로드 API 선행 호출 → fileId를 결과 JSON에 포함. 인덱스 기반 매핑(i*2) 제거 |
| update 시 UNITY_ID | `entity.setUnityId(entity.getUnityIdArr()[0])` — 첫 입찰 스캔본 ID를 결과 대표 UNITY_ID로 저장, insert에는 없음 | - | 업무 의미 확인 필요 (15.2) |
| 첨부 조회 | View에서 `/file/fileList.do` include (pfileDelAt=N) | - | GET /api/files?unityId= |
| 엑셀 다운로드 | ExcelUtil.excelDownload (POI XSSF), 컬럼: rowSn, ctrtJobNm, chrgDeptNm, chrgUserNm, mtgBgndt, mtgPlace, bidMthCdNm, bidEntStr, priorEnt / SQL excelList | 건수 제한 없음 | POI 최신 + SXSSF 스트리밍 |
| 출처 | CpcnCtrtRsltServiceImpl.java:L23~L40, L78~L79; CpcnCtrtRsltRegist.jsp:L239~L254; CpcnCtrtRsltView.jsp:L193~L208; CpcnCtrtRsltController.java:L69~L96; FileServiceImpl.java:L334~L410; context-common.xml:L71~L74 | | |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 프론트 도메인 허용 (공통 정책) |
| 인증 전달 방식 | 세션 쿠키 유지 또는 JWT (공통 8장) |
| CSRF | 상태 변경 API(POST/PUT/PATCH/DELETE)에 CSRF 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security(세션) + LoginVO | Spring Security 7 | context-security.xml:L27~L94 |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN(+'.*' 정규식) × TB_COSY_AUTH_MENU_RSC | AuthorizationManager로 DB 권한 로딩 | context-security.xml:L101~L133; INSERT_CPSOL_MENU.sql:L1528~L1537 |
| 세션 사용자 조회 | CommonVO 필드 초기화 시 `CommonUtil.getUserId()/getUserBgnde()` → `EgovUserDetailsHelper.getAuthenticatedUser()` (LoginVO). SQL에서 `#{suserId}`, `#{suserBgnde}`로 등록자·검토자 저장 | 서비스에서 SecurityContext의 사용자로 명시 세팅 (요청 바인딩 금지) | CommonVO.java:L126~L132; CommonUtil.java:L37~L62; CpcnCtrtRsltMapper.xml:L124, L144~L145 |
| 리다이렉트 메뉴 파라미터 | CommonUtil.getSelectedMenuParam() (LoginVO 보관) | 프론트 라우팅으로 대체 | GenericController.java:L843~L848; CommonUtil.java:L176~L183 |
| 데이터 권한 | 담당부서·담당자 기준 필터 없음 — 목록은 접수상태 조건만 (관리부서 메뉴) | 메뉴 권한으로 충분한지 확인 필요 | CpcnCtrtRsltMapper.xml:L67 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 사용 0건 (CpcnCtrtRsltMapper.xml)
- [ ] 대량 할당(Mass Assignment): DISALLOWED_FIELDS 비어 있어 `suserId`, `suserBgnde`, `sttusCdId` 등을 요청 파라미터로 조작 가능 (CpcnCtrtRsltController.java:L98~L103). TO-BE DTO에서 감사 필드 제외
- [ ] 권한 미등록 URL: `/cpcn/ctrtrslt/updateSttus.do`가 TB_COSY_RSC에 없음 → 접근 통제 확인 필요
- [ ] XSS: JSP onclick에 `${r.mtgUrl}`, `${glist.docUrl}` 미이스케이프 출력 (CpcnCtrtRsltView.jsp:L63, L176; CpcnCtrtRsltRegist.jsp:L93, L220), fn_docAdd에서 vo.docSj를 이스케이프 없이 append (CpcnCtrtRsltRegist.jsp:L450). React 전환 시 출력 이스케이프
- [ ] 파일 업로드 크기 제한 미설정 (context-common.xml:L73 주석)
- [ ] 오류 메시지에 예외 메시지 포함 여부 (StringUtil.getExceptionMsg) 확인

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | ctrtrslt 패키지·XML에서 org.quartz, @Scheduled, JobLauncher 검색 결과 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 그룹웨어 회의/문서 참조 | 그룹웨어(GW) | 조회(간접) | DB 테이블 조회 + 브라우저 URL 팝업 | TB_COCM_GWMTG / TB_COCM_GWDOC를 조인해 MTG_URL/DOC_URL 표시, fn_docViewPopup(url)로 새 창 | 실시간(조회) | 동일 테이블 조회 API, URL 오픈은 프론트 | CpcnCtrtRsltMapper.xml:L238, L269; js/common.js:L2031. GW 테이블 적재 주체(배치·DB Link 등)는 확인 필요 |
| 전자결재 | 사내 결재 모듈(내부 테이블 TB_COSY_SANCTN*) | - | - | 본 프로그램은 결재 이력 조회 include만 | - | 외부 시스템 아님 | CpcnCtrtRsltView.jsp:L12~L17 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg(this.getClass(), e) 패턴 (예외 삼킴) | SLF4J + @RestControllerAdvice 일괄 로깅 |
| 감사 정보 | RGS_USER_ID/UPD_USER_ID/EXMNT_USER_ID 컬럼 | 유지, 서버에서 강제 세팅 |
| 헬스체크·모니터링 | 공통 | 공통 문서 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드 도구 | Eclipse 프로젝트(pom.xml 없음) | Maven/Gradle | 공통 기준선 |
| 패키징 | WAR | JAR 또는 WAR | 공통 |
| 실행 환경 | Java 1.8, Tomcat 8.5/9.0 | Java 21 | 공통 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록·상세 API 응답 시간 | AS-IS 이하 | 부하 테스트 |
| NF-002 | 성능 | 상세 조회 시 입찰 수에 비례한 N+1 쿼리(rsltBidMap) 최소화 | 입찰 n건일 때 쿼리 수 ≤ 3 (권고) | SQL 로그 |
| NF-003 | 정합성 | 결과 저장 시 5개 테이블 일괄 반영 원자성 | 실패 시 전체 롤백 | 장애 주입 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CpcnCtrtRsltService insert/update/comSave, updateSttus (@MybatisTest) | 주요 분기 100% |
| API 비교 테스트 | list/search/view/exceldown AS-IS·TO-BE 응답 비교 | 데이터 일치 |
| SQL 결과 비교 | 18개 SQL 결과 건수·값 비교 | 100% 일치 |
| 통합 테스트 | 접수확인 → 결과 임시저장 → 확정 → 보고 팝업 노출 시나리오 | 통과 |
| 보안 점검 | 8.2 체크리스트 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | CpcnCtrtRslt 클래스의 javax.servlet import를 jakarta.servlet로 전환한다 | 2.1 (Controller L6~L7, ServiceImpl L5) | TC-ENV-001 | |
| REQ-EGV-001 | CpcnCtrtRsltController의 GenericController 상속을 제거하고 화면 사용 URL 9개만 명시적 API로 재정의한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpcnCtrtRsltServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 Mapper·FileService를 생성자 주입한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | CpcnCtrtRsltMapper의 egov @Mapper·GenericMapper·EgovMap 의존을 MyBatis @Mapper·DTO로 대체한다 | 5.1 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외 클래스로, EgovMessageSource를 Spring MessageSource로 대체한다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-DAT-001 | CpcnCtrtRsltMapper.xml SQL 18건을 이관하고 결과가 AS-IS와 같아야 한다 (ROWNUM·LISTAGG·NVL 등 Oracle 문법 유지 또는 표준화) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 결과 저장(insert/update)은 RSLT + MTG·GWDOC·BID·BID_ENT 삭제 후 재입력 + 첨부를 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | list.do의 PageBounds 페이징을 page/size/total 방식으로 대체한다 | 5.1, 7.2 | TC-DAT-003 | |
| REQ-DAT-004 | rsltBidMap 중첩 select(N+1)를 조인 또는 일괄 조회로 개선한다 | 6.2, 13 | TC-DAT-004 | |
| REQ-DAT-005 | insertGwmtg/insertGwdoc의 RGS_USER_ID 누락 가능성과 excelList PRIOR_ENT 조인 조건 누락을 확인·보정한다 | 6.2 | TC-DAT-005 | |
| REQ-WEB-001 | 목록·검색 API(GET /api/cpcn/ctrt-results)를 제공한다 | 7.1 list/search | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API는 결과·OPEN회의(mlist)·입찰/업체/GW문서(bidList)를 함께 반환한다 | 7.1 view/modify | TC-WEB-002 | |
| REQ-WEB-003 | 결과 등록/수정 API는 동적 파라미터명(xxx_{bidId}_{bidEntId}) 대신 구조화된 JSON을 받는다 | 7.1 insert/update, 7.2 | TC-WEB-003 | |
| REQ-WEB-004 | 접수 검토(반려/확인) 상태 변경 API를 제공하며 반려 시 검토의견 필수 검증을 서버에서도 수행한다 | 7.1 updateSttus | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 다운로드 API를 제공한다 (9컬럼, SXSSF) | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | delete.do(SQL 미존재) 처리 방침을 결정한다 (삭제 SQL 신규 작성 또는 기능 제거) | 6.2, 7.1 | TC-WEB-006 | |
| REQ-WEB-007 | 입찰별 첨부(스캔본·협의서) 업로드를 별도 파일 API + fileId 참조 방식으로 바꾼다 | 7.5 | TC-WEB-007 | |
| REQ-SEC-001 | 등록자·검토자(suserId, suserBgnde)는 요청 바인딩이 아닌 인증 정보에서 세팅한다 | 8.1, 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | updateSttus 등 권한 리소스 미등록 URL의 접근 권한을 정의한다 | 7.1, 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | GW 회의·문서 URL 등 출력값 XSS 이스케이프를 적용한다 | 8.2 | TC-SEC-003 | |
| REQ-INT-001 | 그룹웨어 회의·문서 참조 테이블(TB_COCM_GWMTG/GWDOC)의 적재 경로를 확인하고 조회 방식을 유지한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 예외 삼킴(StringUtil.exceptionMsg) 패턴을 공통 예외 처리·로깅으로 대체한다 | 7.4, 11 | TC-LOG-001 | |
| REQ-NF-001 | 결과 저장 원자성과 응답 시간 기준을 만족한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 동적 파라미터명·배열 인덱스(unityIdArr[i*2]) 기반 저장 로직을 JSON 구조로 옮기며 매핑 오류 | 상 | 중 | 입찰·업체 조합 테스트 케이스 작성 | |
| RSK-002 | AS-IS에서 delete.do가 실제로 실패하는지 미확인 → 운영 데이터에 삭제 흔적 여부 불명 | 중 | 중 | 운영 로그 확인 후 기능 범위 결정 | |
| RSK-003 | 결과 프로그램이 접수 테이블(TB_CPCN_CTRT_RCEPT) 상태를 직접 갱신 → 접수 프로그램과 책임 경계 모호 | 중 | 상 | TO-BE에서 접수 도메인 서비스로 이동 검토 | |
| RSK-004 | 화면 상태 분기(fn_view) 코드 불일치로 TO-BE 화면 흐름 재현 오류 | 하 | 중 | 현업 확인 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 계약결과 삭제 기능 필요 여부 (현재 SQL 없음) | 6.2, 7.1 | 현업 | | 미결 | |
| 3 | update 시 UNITY_ID에 첫 입찰 스캔본 ID를 넣는 의도, insert 시 미설정 | 7.5 | 현업/개발 | | 미결 | |
| 4 | View 화면 결재 include가 `cpcnCtrtRsltReprtVO.sanctnId`(모델에 없음)를 참조 → 결재 이력이 표시되지 않는 것으로 보임 | 5.2 | 개발 | | 확인 필요 | CpcnCtrtRsltView.jsp:L15 |
| 5 | view SQL의 SANCTN_ID 서브쿼리 복수 행 가능성 (한 계약이 여러 보고에 포함될 때) | 6.2 | 개발 | | 확인 필요 | |
| 6 | TB_COCM_GWMTG/GWDOC 적재 방식 (그룹웨어 연계 주체) | 10 | 운영팀 | | 확인 필요 | |
| 7 | 라이브러리 실제 버전 (WEB-INF/lib 미보유) | 3 | 운영팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (본 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + .do URL | @RestController + /api/cpcn/ctrt-results |
| GenericServiceImpl(EgovAbstractServiceImpl) | 일반 @Service |
| egov @Mapper + GenericMapper | MyBatis @Mapper |
| EgovMap | DTO / Map |
| PageBounds/PageList | page/size DTO |
| EgovMessageSource | MessageSource |
| EgovUserDetailsHelper (CommonVO 초기화) | SecurityContextHolder 래퍼 |
| RedirectView + FlashAttribute | JSON 응답 |
| Tiles(tilessub) JSP | React |
| CommonsMultipartResolver | StandardServletMultipartResolver |
| javax.servlet | jakarta.servlet |

## 부록 B. 소스 분석 체크리스트 (본 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper — 확인
- [x] EgovIdGnrService — 직접 사용 없음 (FileService 간접)
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), PaginationInfo 대신 PageBounds — 확인
- [x] `${` 검색 — 0건
- [x] ROWNUM(L340), NVL(L190), LISTAGG(L327), DECODE·(+)·CONNECT BY 없음
- [x] HttpServletRequest 직접 사용 — CpcnCtrtRsltServiceImpl.java:L77, L91, L97~L102, L125
- [x] org.quartz/@Scheduled/RestTemplate/HttpURLConnection — 없음
