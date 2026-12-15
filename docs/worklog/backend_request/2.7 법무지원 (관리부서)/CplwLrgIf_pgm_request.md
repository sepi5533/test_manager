# CplwLrgIf 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 58 | CPW_040301 | 법무지원(관리부서) > 법령관리 > 제·개정 등록 | /cplw/lrgif/list.do | - | 진입: CplwLrgIfController / CplwLrgIfService └ CplwLrgIfServiceImpl / CplwLrgIfMapper (CplwLrgIfMapper.xml) (본 문서) · 화면: CplwLrgCtgryController · 화면: CplwLrgSortController · 호출: CplwLrgController |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L93 (CPW_040301 '제·개정 등록')
- 리소스(URL 권한) 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql L1204-L1212 (CPW_040301_01 list.do, _02 search.do, _03 view.do, _04 regist.do, _05 modify.do, _06 insert.do, _07 update.do, _08 delete.do, _09 exceldown.do), 메뉴-리소스 매핑 L2614-L2631
- 이 프로그램의 역할: 메뉴 CPW_040301에서 **진입** (메뉴 진입 URL 처리)
- 같은 메뉴의 다른 프로그램: 화면 [CplwLrgCtgry_pgm_request.md](<../3.0 공통프로그램/CplwLrgCtgry_pgm_request.md>) (공유), 화면 [CplwLrgSort_pgm_request.md](<CplwLrgSort_pgm_request.md>), 호출 [CplwLrg_pgm_request.md](<../3.0 공통프로그램/CplwLrg_pgm_request.md>) (공유) — 자체 상세는 각 문서에서 다룸.
- 소스 파일:
  - blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgif/: CplwLrgIfController.java (988줄), CplwLrgIfService.java (52줄), CplwLrgIfServiceImpl.java (1118줄), CplwLrgIfMapper.java (109줄), CplwLrgIfVO.java (667줄)
  - XML: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgIf/CplwLrgIfMapper.xml (1324줄)
  - JSP: WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfCmprPopupView.jsp (94줄), WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfLawAllPopupView.jsp (260줄), WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfLawPopupView.jsp (72줄), WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfList.jsp (221줄), WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfMasterLawPopupView.jsp (46줄), WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfRegist.jsp (127줄), WebContent/WEB-INF/jsp/cplw/lrgif/CplwLrgIfView.jsp (188줄)

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) — 본 문서 ID는 이 프로그램 범위 안에서만 유일 (문서 접두: CplwLrgIf) |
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
| 대상 시스템 | 법무지원(관리부서) > 법령관리 > 제·개정 등록 (CPW_040301) / 프로그램: CplwLrgIf (CplwLrgIfController·CplwLrgIfService·CplwLrgIfServiceImpl·CplwLrgIfMapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (작성 시점 최신 버전 확인 필요) |
| 프론트엔드 연계 | JSP(CplwLrgIfCmprPopupView.jsp, CplwLrgIfLawAllPopupView.jsp, CplwLrgIfLawPopupView.jsp, CplwLrgIfList.jsp, CplwLrgIfMasterLawPopupView.jsp, CplwLrgIfRegist.jsp, CplwLrgIfView.jsp)는 React로 별도 전환. 본 문서는 백엔드 API만 다룸 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-13 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 | Claude (자동 분석) | 최초 작성 (소스 자동 분석) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLrgIfController(988줄), CplwLrgIfService(52), CplwLrgIfServiceImpl(1118), CplwLrgIfMapper(109), CplwLrgIfMapper.xml(1324줄, SQL 55건), 화면 JSP 7개 · 실사용 URL 14개 |
| 제외 범위 | CplwLawService(타 패키지 서비스 — [CplwLaw_pgm_request.md](<../3.0 공통프로그램/CplwLaw_pgm_request.md>)), GenericController 등 공통 베이스 자체 재설계(공통 문서) |
| 전환 원칙 | 업무 로직·SQL 결과·트랜잭션 경계는 유지, 프레임워크 의존(Generic*·egov RTE·Tiles·SessionAttributes)만 제거 |
| 전제 조건 | DB 스키마(TB_CPLW_LRG_IF, TB_CPLW_LRG_IF_RESULT, TB_CPLW_LRG_INPUT, TB_CPLW_LRG, TB_CPLW_LRG_XML, TB_CPLW_LRG_ADRUE_INPUT) 변경 없음 |
| 제약 사항 | 권한 체계(TB_COSY_RSC URL 패턴) 호환, 엑셀 다운로드 양식 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| TB_CPLW_LRG_IF | 법규코드 (C, R, U) |
| TB_CPLW_LRG_CTGRY | 법규 카테고리 (R) |
| TB_CPLW_LRG_IF_RESULT | 법규 연계 결과 (C, R) |
| TB_COSY_CODE | 공통 코드 (R) |
| TB_CPLW_LRG_INPUT | 법규입력 (C, R) |
| TB_CPLW_LRG | 법규기본 (C, R, D) |
| TB_CPLW_LRG_XML | 법규XML (C, R, U, D) |
| TB_CPLW_LRG_ADRUE_INPUT | 부칙입력 (C, R) |
| COM_021_001 | 업무상태[5단계] > 작성 |
| COM_041_001 | 인터페이스 로그 결과 > 성공 |
| COM_041_002 | 인터페이스 로그 결과 > 실패 |
| COM_041_003 | 코드명 미확인 (코드 SQL에 없음, 확인 필요) |
| CPW_913_001 | 개정문구분코드 > 개정문 |
| CPW_913_002 | 개정문구분코드 > 제개정이유 |
| CPW_914_001 | 세부구분코드 > 장 |
| CPW_914_002 | 세부구분코드 > 절 |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 (blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml) | Java 21 LTS | 변경 |  |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 |  |
| 서블릿 API | javax.servlet 3.1 (CplwLrgIfController.java:L23-L24 import) | jakarta.servlet 6.x | 변경 |  |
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
| com.tyli.cpms.cplw.lrgif | 제·개정 등록 | 5 (Controller 1, Service/Impl 2, Mapper 1, VO 1) | VO CplwLrgIfVO 상속 체인: CplwLrgIfVO → CommonVO |
| com.tyli.cpms.cplw.law | CplwLawService 제공 (주입) | Service/Impl | blueit/cpms/src/main/java/com/tyli/cpms/cplw/law/CplwLawServiceImpl.java |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller 1 / Service 1 / ServiceImpl 1 / Mapper 1 / VO 1 |
| Controller 수 / URL 수 | 1 / 실사용 14 (전체 30개 노출, 상속 포함) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 55 (select 21, update 9, insert 18, delete 7) | MyBatis |
| JSP 수 | 7 | cplw/lrgif/CplwLrgIfCmprPopupView.jsp(94줄), cplw/lrgif/CplwLrgIfLawAllPopupView.jsp(260줄), cplw/lrgif/CplwLrgIfLawPopupView.jsp(72줄), cplw/lrgif/CplwLrgIfList.jsp(221줄), cplw/lrgif/CplwLrgIfMasterLawPopupView.jsp(46줄), cplw/lrgif/CplwLrgIfRegist.jsp(127줄), cplw/lrgif/CplwLrgIfView.jsp(188줄) |
| 배치 Job 수 | 0 |  |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess, fdl.property) | 미확인 (WEB-INF/lib 없음) | BaseException, @Mapper, EgovMap 등 | 제거 (Spring/MyBatis 표준) | - | 대체 | 5장 |
| 2 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList 페이징 | PageHelper 또는 SQL OFFSET/FETCH | Boot 호환 | 대체 | 6.2 |
| 3 | org.apache.poi (XSSF) | 미확인 | 엑셀 다운로드 (ExcelUtil) | POI 최신 SXSSF | 최신 | 변경 | 7.5 |
| 4 | javax.servlet-api | 3.1 | Request/Response | jakarta.servlet | Boot 관리 | 변경 |  |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단(확인 필요), Oracle Dialect 커스텀 클래스 | PageHelper / 수동 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| eGov RTE 2.x~3.x | 미확인 | javax 기반, Jakarta 미지원 | 순수 Spring Boot | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| import | 사용 클래스 | 비고 |
|---|---|---|
| org.w3c.dom.Attr | CplwLrgIfController.java | 소스 미포함 여부 확인 필요 |
| org.w3c.dom.Document | CplwLrgIfController.java | 소스 미포함 여부 확인 필요 |
| org.w3c.dom.NamedNodeMap | CplwLrgIfController.java | 소스 미포함 여부 확인 필요 |
| org.w3c.dom.Node | CplwLrgIfController.java | 소스 미포함 여부 확인 필요 |
| org.w3c.dom.NodeList | CplwLrgIfController.java | 소스 미포함 여부 확인 필요 |
| org.xml.sax.InputSource | CplwLrgIfController.java | 소스 미포함 여부 확인 필요 |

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
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CplwLrgIfMapper 자동 등록 | @MapperScan / mybatis.* | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L13 |
| sql-mapper-config.xml | paginator 플러그인 OracleDialect | PageBounds 페이징 | 페이징 플러그인 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | CplwLrgIfServiceImpl 적용 | @Transactional (쓰기 메서드 명시) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26,L37 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 해석·예외 화면 | 제거 / @RestControllerAdvice | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L79,L118 |
| layout.xml (Tiles) | `tilessub/**`·`tilespopup/**` → /WEB-INF/jsp/{1}.jsp | 화면 JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42,L48 |
| context-idgen.xml | cplwLrgAdrueIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.TB_CPLW_LRG_ADRUE, prefix "ADR_") | ID 채번 | 시퀀스/자체 채번 컴포넌트 (기존 ID 형식 유지) | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L272 |
| context-idgen.xml | cplwLrgAttlistIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.TB_CPLW_LRG_ATTLIST, prefix "ATL_") | ID 채번 | 시퀀스/자체 채번 컴포넌트 (기존 ID 형식 유지) | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L244 |
| context-idgen.xml | cplwLrgInputIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.TB_CPLW_LRG_INPUT, prefix "LIP_") | ID 채번 | 시퀀스/자체 채번 컴포넌트 (기존 ID 형식 유지) | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L230 |
| context-idgen.xml | cplwLrgProvsIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.TB_CPLW_LRG_PROVS, prefix "PRV_") | ID 채번 | 시퀀스/자체 채번 컴포넌트 (기존 ID 형식 유지) | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L286 |
| context-idgen.xml | cplwLrgReformIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.TB_CPLW_LRG_REFORM, prefix "REF_") | ID 채번 | 시퀀스/자체 채번 컴포넌트 (기존 ID 형식 유지) | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L258 |
| context-idgen.xml | cplwLrgXmlIdGnrService (EgovTableIdGnrServiceImpl, TB_COCM_IDGEN.TB_CPLW_LRG_XML, prefix "XML_") | ID 채번 | 시퀀스/자체 채번 컴포넌트 (기존 ID 형식 유지) | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L300 |

### 4.3 Properties·환경별 설정

이 프로그램 고유 키 없음. Globals.DbType(mapper 경로 oracle) 공통 사용 (공통 기준선).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CplwLrgIfVO, CplwLrgIfService> (사내 공통, eGov 의존) | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgif/CplwLrgIfController.java:L71 | list/search/view 등 24개 URL 자동 생성, Tiles 뷰명 계산(filePath "/cplw/lrgif/", suffix "CplwLrgIf", L79) | 상속 제거, 실사용 14개 기능만 가진 @RestController 작성 | 중 |
| GenericServiceImpl<CplwLrgIfVO, CplwLrgIfMapper> → EgovAbstractServiceImpl | 상속 | CplwLrgIfServiceImpl.java:L22 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | list/view/insert/update/delete 위임, mapper를 ApplicationContext에서 조회 | 일반 @Service + 생성자 주입 | 하 |
| GenericMapper<CplwLrgIfVO> | 상속 | CplwLrgIfMapper.java:L14 | GenericMapper 메서드 8개 선언 — XML에 있는 것: list, view, update | 사용 메서드만 선언한 @Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | CplwLrgIfMapper.java:L10,L13 | MapperConfigurer 스캔 대상 표시 | org.apache.ibatis.annotations.Mapper | 하 |
| @SessionAttributes(types=CplwLrgIfVO.class) | 애노테이션 | CplwLrgIfController.java:L70 | 모델 VO를 세션에 저장 | 제거 (Stateless REST) | 하 |
| egovframework.rte.fdl.cmmn.exception.BaseException | throws | CplwLrgIfController.java:L64,L83,L102,L120,L148,L171,…, CplwLrgIfServiceImpl.java:L17,L46,L50,L55,L928,L932,…, CplwLrgIfMapper.java:L9,L16,L18,L20,L22-L25,L27-L30,… | 공통 예외 | 업무 예외 클래스(RuntimeException 계열) | 하 |
| EgovBizException | catch/throw | CplwLrgIfController.java:L65,L92,L110,L161,L278,L281,… | 업무 예외 | @RestControllerAdvice 공통 오류 응답 | 중 |
| egovframework.rte.psl.dataaccess.util.EgovMap | 사용 | CplwLrgIfController.java:L66,L395,L890,L893,L945,L955-L956, CplwLrgIfServiceImpl.java:L19,L46,L107,L109,L504,L508,…, CplwLrgIfMapper.java:L11,L18,L32-L33,L43,L45,L48-L52,… | 조회 결과 Map(camelCase 키) | DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovMessageSource (com.tyli.com.cmm) | 주입 | CplwLrgIfController.java:L124-L130,L136-L138,L277-L278,L280-L281,L913,L938,…, CplwLrgIfServiceImpl.java:L759,L765,L773,L779,L785,L791,… | 다국어 라벨 (getMessage 32회) | Spring MessageSource | 하 |
| EgovIdGnrService (ID Generation) | 주입 | CplwLrgIfServiceImpl.java:L18,L25,L28,L31,L34,L37,… | ID 채번 (TB_COMTECOPSEQ 계열 테이블) | 시퀀스/UUID 또는 자체 채번 컴포넌트 | 중 |
| EgovMessageSource / EgovPropertyService / ComDefaultBeanValidator | 주입(부모 필드) | GenericController.java (부모) | 상속 URL의 메시지·검증에 사용 | Spring MessageSource / Bean Validation | 하 |
| PageBounds/PageList (mybatis-paginator) | 사용(부모) | GenericController.java:L144 | 페이지 번호/크기(pageUnit)·정렬·총건수 | page/size/total DTO | 중 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgIf/CplwLrgIfMapper.xml:L66,L179,L222,L260,L556,L919 | 7개 SQL 결과 (컬럼명 → camelCase 키 자동 변환) | 목록 DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovUserDetailsHelper | 간접(CommonVO 생성 시) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java → cosy/util/CommonUtil.java | suserId 등 세션 사용자 초기화 | SecurityContextHolder 래퍼 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 페이징 렌더링 | ComController `/goPagination.do` | Y(사내) | 제·개정 등록 화면 | 프론트 렌더링 | CplwLrgIfList.jsp:L136 |
| 엑셀 유틸 | com.tyli.cpms.cosy.util.ExcelUtil | Y(사내) | 엑셀 다운로드 | 공통 엑셀 컴포넌트 | CplwLrgIfController.java:L143 |
| 타 업무 서비스 CplwLawService | blueit/cpms/src/main/java/com/tyli/cpms/cplw/law/CplwLawServiceImpl.java | Y(사내) | 데이터 조회/갱신 위임 | 해당 도메인 서비스 의존 유지(인터페이스) | CplwLrgIfController.java |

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
| sqlmap/mappers/oracle/cplw/lrgIf/CplwLrgIfMapper.xml | MyBatis 3 | CplwLrgIfMapper | 55 (select 21, update 9, insert 18, delete 7) | DUAL, INSTR, NVL, SUBSTR, SYSDATE, TO_CHAR, TO_DATE, \|\| 결합, paginator ROWNUM 래핑 | namespace 유지, EgovMap→DTO, 페이징 방식 교체 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgIf/CplwLrgIfMapper.xml:L1-L1324 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블(CRUD) | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| list | SELECT (EgovMap) | CplwLrgIfService.list(GenericServiceImpl 상속) ← callLrgIf.do, exceldown.do, list.do, search.do | TB_CPLW_LRG_IF(R), TB_CPLW_LRG_CTGRY(R), TB_CPLW_LRG_IF_RESULT(R), TB_COSY_CODE(R) | srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchResultSttusCdId, srchReflctAt, srchUseAt, srchWrd | TO_CHAR, \|\| 결합 | 없음 | CplwLrgIfMapper.xml:L66-L135 |
| view | SELECT (CplwLrgIfVO) | CplwLrgIfService.view(GenericServiceImpl 상속) ← modify.do, view.do | TB_CPLW_LRG_IF(R), TB_CPLW_LRG_CTGRY(R), TB_CPLW_LRG_IF_RESULT(R), TB_COSY_CODE(R) | lrgIfId | TO_CHAR | 없음 | CplwLrgIfMapper.xml:L135-L179 |
| selectLrgIfHistList | SELECT (EgovMap) | CplwLrgIfService.selectLrgIfHistList ← view.do | TB_CPLW_LRG_IF_RESULT(R), TB_CPLW_LRG_INPUT(R), TB_COSY_CODE(R) | lrgIfId, srchResultSttusCdId, srchLrgCdId, srchReformCdId | TO_CHAR, TO_DATE | 없음 | CplwLrgIfMapper.xml:L179-L222 |
| selectStoprtlist | SELECT (EgovMap) | 직접 호출처 미확인 (미사용 가능) | TB_CPLW_LRG_INPUT(R), TB_CPLW_LRG(R), TB_COSY_CODE(R) | srchTypeCdId, srchSttusCdId, srchWrd | TO_DATE, \|\| 결합 | 없음 | CplwLrgIfMapper.xml:L222-L259 |
| selectLrgSortList | SELECT (EgovMap) | CplwLrgIfService.selectLrgSortList | TB_CPLW_LRG_IF(R) | useAt, lrgIfId | - | 없음 | CplwLrgIfMapper.xml:L260-L279 |
| update | UPDATE | CplwLrgIfService.update(GenericServiceImpl 상속) ← update.do | TB_CPLW_LRG_IF(U) | upperLrgCtgryId, useAt, sortSn, suserId, lrgIfId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L280-L290 |
| insertLrgXml | INSERT | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_XML(C) | xmlId, lrgIfId, prmlgtDe, prmlgtNo, lrgKey, provsKey, provsAt, provsSj, provsOpertnDe, provsReformCdId … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L290-L315 |
| insertLrgInput | INSERT | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_INPUT(C) | inputId, lrgIfId, prmlgtDe, prmlgtNo, lang, ctgryCdId, lrgCdId, lrgkndCd, lrgkndNm, lrgnmKr … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L316-L333 |
| insertAdrueInput | INSERT | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_ADRUE_INPUT(C) | adrueId, inputId, adruePrmlgtDe, adruePrmlgtNo, lrgIfId, prmlgtDe, prmlgtNo, adrueCn, unityId, kwrd … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L334-L345 |
| insertAttlistInput | INSERT | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_ATTLIST_INPUT(C) | inputId, attlistId, attlistNo, attlistBnNo, attlistSeCd, lrgIfId, prmlgtDe, prmlgtNo, attlistSe, attlistSj … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L346-L360 |
| insertReformInput | INSERT | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_REFORM_INPUT(C) | inputId, reformId, lrgIfId, prmlgtDe, prmlgtNo, reformCdId, reformCn, unityId, kwrd, useAt … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L361-L372 |
| selectLrgXmlList | SELECT (lrgXmlMap) | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_XML(R) | lrgIfId, prmlgtDe, prmlgtNo | - | 없음 | CplwLrgIfMapper.xml:L373-L436 |
| updateLrgXml | UPDATE | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_XML(U) | artclPyNo, artclPyBnNo, artclJaNo, artclJaBnNo, artclJuNo, artclJuBnNo, artclGaNo, artclGaBnNo, artclJoNo, artclJoBnNo … | - | 없음 | CplwLrgIfMapper.xml:L436-L451 |
| selectLrgXmlOrderByList | SELECT (lrgXmlMap) | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_XML(R) | lrgIfId, prmlgtDe, prmlgtNo | - | 없음 | CplwLrgIfMapper.xml:L451-L505 |
| selectCodeId | SELECT (String) | CplwLrgIfService.insertLrgXml; CplwLrgIfService.selectCodeId | TB_COSY_CODE(R) | groupId, codeNm | - | 없음 | CplwLrgIfMapper.xml:L506-L509 |
| selectProvsInputId | SELECT (String) | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_PROVS_INPUT(R) | - | - | 없음 | CplwLrgIfMapper.xml:L509-L513 |
| updateProvsInput | UPDATE | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_PROVS_INPUT(U) | provsCn, provsId | - | 없음 | CplwLrgIfMapper.xml:L514-L518 |
| insertProvsInput | INSERT | CplwLrgIfService.insertLrgXml | TB_CPLW_LRG_PROVS_INPUT(C) | provsId, inputId, lrgIfId, prmlgtDe, prmlgtNo, lrgKey, provsKey, detailSeCdId, provsAt, provsSj … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L518-L553 |
| deleteLrgXml | DELETE | 직접 호출처 미확인 (미사용 가능) | TB_CPLW_LRG_XML(D) | suserId | - | 없음 | CplwLrgIfMapper.xml:L553-L555 |
| deleteLrgXmlforId | DELETE | CplwLrgIfService.deleteLrgXmlforId | TB_CPLW_LRG_XML(D) | lrgIfId | - | 없음 | CplwLrgIfMapper.xml:L555-L556 |
| selectLrgInputView | SELECT (EgovMap) | CplwLrgIfService.insertLrgHist; CplwLrgIfService.selectLrgInputView ← CplwLrgIfCmprView.do, lawAllPopupView.do, masterPopupView.do, selectPopupView.do | TB_CPLW_LRG_INPUT(R), TB_COSY_CODE(R), TB_CPLW_LRG_IF(R) | inputId | TO_DATE | 없음 | CplwLrgIfMapper.xml:L556-L592 |
| selectAdrueInputList | SELECT (lawInputMap) | CplwLrgIfService.insertLrgHist; CplwLrgIfService.selectAdrueInputList ← lawAllPopupView.do | TB_CPLW_LRG_ADRUE_INPUT(R) | inputId | \|\| 결합 | 없음 | CplwLrgIfMapper.xml:L592-L602 |
| selectAttlistInputList | SELECT (lawInputMap) | CplwLrgIfService.insertLrgHist; CplwLrgIfService.selectAttlistInputList ← lawAllPopupView.do | TB_CPLW_LRG_ATTLIST_INPUT(R) | inputId | \|\| 결합 | 없음 | CplwLrgIfMapper.xml:L602-L631 |
| selectReformInputList | SELECT (lawInputMap) | CplwLrgIfService.insertLrgHist; CplwLrgIfService.selectReformInputList ← lawAllPopupView.do | TB_CPLW_LRG_REFORM_INPUT(R), TB_COSY_CODE(R) | inputId, reformCdId | - | 없음 | CplwLrgIfMapper.xml:L631-L659 |
| lrgDulpChck | SELECT (String) | CplwLrgIfService.insertLrgHist; CplwLrgIfService.lrgDulpChck | TB_CPLW_LRG(R) | lrgIfId | - | 없음 | CplwLrgIfMapper.xml:L659-L660 |
| deleteLrg | DELETE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG(D) | lrgId | - | 없음 | CplwLrgIfMapper.xml:L661-L662 |
| updateLrgHist | UPDATE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_HIST(U) | lrgId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L662-L667 |
| insertLrg | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG(C) | lrgId, lrgIfId, prmlgtDe, prmlgtNo, lang, ctgryCdId, lrgCdId, lrgkndCd, lrgkndNm, lrgnmKr … | - | 없음 | CplwLrgIfMapper.xml:L668-L701 |
| insertLrgHist | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_HIST(C) | lrgId, lrgIfId, prmlgtDe, prmlgtNo, lang, ctgryCdId, lrgCdId, lrgkndCd, lrgkndNm, lrgnmKr … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L701-L738 |
| deleteAdrue | DELETE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ADRUE(D) | lrgId | - | 없음 | CplwLrgIfMapper.xml:L738-L740 |
| updateAdrueHist | UPDATE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ADRUE_HIST(U) | lrgId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L740-L745 |
| insertAdrue | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ADRUE(C) | adrueId, lrgId, adruePrmlgtDe, adruePrmlgtNo, lrgIfId, prmlgtDe, prmlgtNo, adrueCn, unityId, kwrd … | - | 없음 | CplwLrgIfMapper.xml:L745-L767 |
| insertAdrueHist | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ADRUE_HIST(C) | adrueId, lrgId, adruePrmlgtDe, adruePrmlgtNo, lrgIfId, prmlgtDe, prmlgtNo, adrueCn, unityId, kwrd … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L767-L776 |
| deleteAttlist | DELETE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ATTLIST(D) | lrgId | - | 없음 | CplwLrgIfMapper.xml:L776-L777 |
| updateAttlistHist | UPDATE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ATTLIST_HIST(U) | lrgId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L777-L782 |
| insertAttlist | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ATTLIST(C) | attlistId, lrgId, attlistNo, attlistBnNo, attlistSeCd, lrgIfId, prmlgtDe, prmlgtNo, attlistSe, attlistSj … | - | 없음 | CplwLrgIfMapper.xml:L782-L795 |
| insertAttlistHist | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_ATTLIST_HIST(C) | attlistId, lrgId, attlistNo, attlistBnNo, attlistSeCd, lrgIfId, prmlgtDe, prmlgtNo, attlistSe, attlistSj … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L795-L821 |
| deleteReform | DELETE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_REFORM(D) | lrgId | - | 없음 | CplwLrgIfMapper.xml:L821-L822 |
| updateReformHist | UPDATE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_REFORM_HIST(U) | lrgId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L822-L825 |
| insertReform | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_REFORM(C) | reformId, lrgId, lrgIfId, prmlgtDe, prmlgtNo, reformCdId, reformCn, unityId, kwrd, useAt … | - | 없음 | CplwLrgIfMapper.xml:L825-L839 |
| insertReformHist | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_REFORM_HIST(C) | reformId, lrgId, lrgIfId, prmlgtDe, prmlgtNo, reformCdId, reformCn, unityId, kwrd, useAt … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L839-L849 |
| deleteProvs | DELETE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS(D) | lrgId | - | 없음 | CplwLrgIfMapper.xml:L849-L850 |
| updateProvsHist | UPDATE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS_HIST(U) | lrgId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L850-L852 |
| insertProvs | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS(C) | provsId, lrgId, lrgIfId, prmlgtDe, prmlgtNo, lrgKey, provsKey, detailSeCdId, provsAt, provsSj … | - | 없음 | CplwLrgIfMapper.xml:L852-L884 |
| insertProvsHist | INSERT | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS_HIST(C) | provsId, lrgId, lrgIfId, prmlgtDe, prmlgtNo, lrgKey, provsKey, detailSeCdId, provsAt, provsSj … | SYSDATE | 없음 | CplwLrgIfMapper.xml:L884-L919 |
| selectProvsId | SELECT (EgovMap) | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS(R), TB_CPLW_LRG_PROVS_INPUT(R) | inputId | - | 없음 | CplwLrgIfMapper.xml:L919-L924 |
| updateProvsId | UPDATE | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS_INPUT(U) | updateProvsId, inputId, provsId | - | 없음 | CplwLrgIfMapper.xml:L924-L926 |
| selectProvsInputList | SELECT (lawInputMap) | CplwLrgIfService.insertLrgHist | TB_CPLW_LRG_PROVS_INPUT(R), TB_CPLW_LRG_IF(R), TB_COSY_CODE(R) | inputId | - | 없음 | CplwLrgIfMapper.xml:L927-L949 |
| insertLrgIfResult | INSERT | CplwLrgIfService.noRollbackInsertLrgIfResult | TB_CPLW_LRG_IF_RESULT(C) | lrgIfId, resultSn, inputId, resultSttusCdId, resultMsg, reflctAt, xmlContents | NVL, TO_CHAR, SYSDATE | 없음 | CplwLrgIfMapper.xml:L949-L962 |
| selectProvisionList | SELECT (EgovMap) | CplwLrgIfService.selectProvisionList ← lawAllPopupView.do | TB_CPLW_LRG_PROVS_INPUT(R), TB_CPLW_LRG_ADRUE_INPUT(R), TB_CPLW_LRG_ATTLIST_INPUT(R) | inputId | NVL, TO_CHAR, \|\| 결합, DUAL, INSTR, SUBSTR | 없음 | CplwLrgIfMapper.xml:L963-L1079 |
| selectLawInputList | SELECT (lawInputMap) | CplwLrgIfService.selectLawInputList ← lawAllPopupView.do | TB_CPLW_LRG_PROVS_INPUT(R) | inputId, changeAt | - | 없음 | CplwLrgIfMapper.xml:L1079-L1090 |
| selectCompareResultList | SELECT (compareResultMap) | CplwLrgIfService.selectCompareResultList ← CplwLrgIfCmprView.do | - | inputId | - | 없음 | CplwLrgIfMapper.xml:L1091-L1187 |
| selectProvsInputView | SELECT (lawInputMap) | CplwLrgIfService.selectProvsInputView ← selectPopupView.do | TB_CPLW_LRG_PROVS_INPUT(R), TB_CPLW_LRG_IF(R), TB_COSY_CODE(R) | provsId, inputId | TO_DATE | 없음 | CplwLrgIfMapper.xml:L1187-L1211 |
| selectBeforeXml | SELECT (CplwLrgIfVO) | CplwLrgIfService.selectBeforeXml | TB_CPLW_LRG_IF(R), TB_CPLW_LRG_IF_RESULT(R) | lrgIfId | TO_CHAR | 없음 | CplwLrgIfMapper.xml:L1211-L1226 |
| insertLrgIfId | INSERT | CplwLrgIfService.insertLrgIfId | TB_CPLW_LRG_IF(C) | lrgIfId, lrgNm, target, suserId | SYSDATE | 없음 | CplwLrgIfMapper.xml:L1226-L1240 |

- CplwLrgIfMapper: GenericMapper에 선언된 duplchk, save, insert, updateSttus, delete는 XML에 없음 → 해당 상속 URL 호출 시 MyBatis BindingException 후 실패 처리. TO-BE에서는 선언 자체를 제거.
- 정렬: CommonVO.sortString이 있으면 PageBounds Order로 ORDER BY 재작성 (GenericServiceImpl.java:L80). 정렬 컬럼이 요청값에서 오므로 화이트리스트 필요 — SQL Injection 점검 대상.
- `${}` 사용: 이 프로그램 Mapper에는 없음 (전수 검색 결과 0건).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CplwLrgIfServiceImpl 전 메서드 (상속 메서드 포함) | 클래스 단위 @Transactional(readOnly = true) + 쓰기 메서드 @Transactional | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 (AOP와 중복) | 하나로 일원화 | GenericServiceImpl.java:L26 |
| 복수 DML 단위 | insertLrgXml | 한 메서드에서 여러 Mapper/Service 쓰기 호출 | 트랜잭션 경계 유지(원자성 테스트) | CplwLrgIfServiceImpl.java |

### 6.4 ID 채번·기타

- cplwLrgAdrueIdGnrService: EgovTableIdGnrServiceImpl (TB_COCM_IDGEN.TB_CPLW_LRG_ADRUE, 접두사 'ADR_') — context-idgen.xml:L272. 사용 위치: CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgI
- cplwLrgAttlistIdGnrService: EgovTableIdGnrServiceImpl (TB_COCM_IDGEN.TB_CPLW_LRG_ATTLIST, 접두사 'ATL_') — context-idgen.xml:L244. 사용 위치: CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgI
- cplwLrgInputIdGnrService: EgovTableIdGnrServiceImpl (TB_COCM_IDGEN.TB_CPLW_LRG_INPUT, 접두사 'LIP_') — context-idgen.xml:L230. 사용 위치: CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgI
- cplwLrgProvsIdGnrService: EgovTableIdGnrServiceImpl (TB_COCM_IDGEN.TB_CPLW_LRG_PROVS, 접두사 'PRV_') — context-idgen.xml:L286. 사용 위치: CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgI
- cplwLrgReformIdGnrService: EgovTableIdGnrServiceImpl (TB_COCM_IDGEN.TB_CPLW_LRG_REFORM, 접두사 'REF_') — context-idgen.xml:L258. 사용 위치: CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgI
- cplwLrgXmlIdGnrService: EgovTableIdGnrServiceImpl (TB_COCM_IDGEN.TB_CPLW_LRG_XML, 접두사 'XML_') — context-idgen.xml:L300. 사용 위치: CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgIfServiceImpl.java:L18,L24-L25,L27-L28,L30-L31,L33-L34,L36-L37,…, CplwLrgI
- selectKey: CplwLrgIfMapper.insertLrgIfResult (CplwLrgIfMapper.xml:L951) — 키 생성 SQL 유지 또는 시퀀스 전환

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lrgif/*")` (CplwLrgIfController.java:L69). GenericController 상속 포함 30개 URL이 생기며, 화면/메뉴에서 실제 쓰는 것은 14개.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLrgIfController (view) | /cplw/lrgif/view.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfView → CplwLrgIfView.jsp. 서비스: CplwLrgIfService.view, CplwLrgIfService.selectLrgIfHistList | CplwLrgIfList.jsp:L155 CplwLrgIfList.jsp:L186 (CPW_040301_03) | GET /api/cplw/lrgif/{lrgIfId} | 변경 | CplwLrgIfController.java:L83 |
| CplwLrgIfController (modify) | /cplw/lrgif/modify.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfRegist → CplwLrgIfRegist.jsp. 서비스: CplwLrgIfService.view | CplwLrgIfView.jsp:L64 (CPW_040301_05) | GET /api/cplw/lrgif/{lrgIfId} | 변경 | CplwLrgIfController.java:L102 |
| CplwLrgIfController (exceldown) | /cplw/lrgif/exceldown.do | GET/POST (메서드 제한 없음) | void (Response 직접 출력) | 파일 스트림. 서비스: CplwLrgIfService.list | CplwLrgIfList.jsp:L77 (CPW_040301_09) | GET /api/cplw/lrgif/excel | 변경 | CplwLrgIfController.java:L120 |
| CplwLrgIfController (callLrgIf) | /cplw/lrgif/callLrgIf.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | 처리 후 이동/메시지. 서비스: CplwLrgIfService.list | CplwLrgIfList.jsp:L192 CplwLrgIfView.jsp:L185 | GET /api/cplw/lrgif/call-lrg-if | 변경 | CplwLrgIfController.java:L148 |
| CplwLrgIfController (CplwLrgIfCmprView) | /cplw/lrgif/CplwLrgIfCmprView.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfCmprPopupView → CplwLrgIfCmprPopupView.jsp. 서비스: CplwLrgIfService.selectCompareResultList, CplwLrgIfService.selectLrgInputView | CplwLrgIfRegist.jsp:L79 CplwLrgIfView.jsp:L159 | GET /api/cplw/lrgif/cplw-lrg-if-cmpr-view | 변경 | CplwLrgIfController.java:L887 |
| CplwLrgIfController (lawAllPopupView) | /cplw/lrgif/lawAllPopupView.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfLawAllPopupView → CplwLrgIfLawAllPopupView.jsp. 서비스: CplwLrgIfService.selectProvisionList, CplwLrgIfService.selectLrgInputView, CplwLrgIfService.selectLawInputList, CplwLrgIfService.selectAdrueInputList | CplwLrgIfRegist.jsp:L94 CplwLrgIfView.jsp:L174 | GET /api/cplw/lrgif/law-all-popup-view | 변경 | CplwLrgIfController.java:L920 |
| CplwLrgIfController (masterPopupView) | /cplw/lrgif/masterPopupView.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfMasterLawPopupView → CplwLrgIfMasterLawPopupView.jsp. 서비스: CplwLrgIfService.selectLrgInputView | CplwLrgIfRegist.jsp:L86 CplwLrgIfView.jsp:L166 | GET /api/cplw/lrgif/master-popup-view | 변경 | CplwLrgIfController.java:L943 |
| CplwLrgIfController (selectPopupView) | /cplw/lrgif/selectPopupView.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfLawPopupView → CplwLrgIfLawPopupView.jsp. 서비스: CplwLrgIfService.selectProvsInputView, CplwLawService.selectProvsHistView, CplwLrgIfService.selectLrgInputView | CplwLrgIfCmprPopupView.jsp:L80 | GET /api/cplw/lrgif/select-popup-view | 변경 | CplwLrgIfController.java:L953 |
| CplwLrgIfController (상속 delete) | /cplw/lrgif/delete.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CplwLrgIfService.delete | (CPW_040301_08) | DELETE /api/cplw/lrgif/{lrgIfId} | 변경 | GenericController.java:L408 |
| CplwLrgIfController (상속 insert) | /cplw/lrgif/insert.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CplwLrgIfService.insert | (CPW_040301_06) | POST /api/cplw/lrgif | 변경 | GenericController.java:L309 |
| CplwLrgIfController (상속 list) | /cplw/lrgif/list.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfList → CplwLrgIfList.jsp. 서비스: CplwLrgIfService.list | 메뉴 진입 CplwLrgCtgryRegistPopup.jsp:L258 CplwLrgIfRegist.jsp:L53 CplwLrgSortRegistPopup.jsp:L201 (CPW_040301_01) | GET /api/cplw/lrgif | 변경 | GenericController.java:L144 |
| CplwLrgIfController (상속 regist) | /cplw/lrgif/regist.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfRegist → CplwLrgIfRegist.jsp | (CPW_040301_04) | 제공하지 않음 (프론트 라우팅, 초기값 필요 시 GET /api/cplw/lrgif/new) | 변경 | GenericController.java:L229 |
| CplwLrgIfController (상속 list) | /cplw/lrgif/search.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgif/CplwLrgIfList → CplwLrgIfList.jsp. 서비스: CplwLrgIfService.list | CplwLrgIfList.jsp:L66 CplwLrgIfView.jsp:L63 (CPW_040301_02) | GET /api/cplw/lrgif | 변경 | GenericController.java:L144 |
| CplwLrgIfController (상속 update) | /cplw/lrgif/update.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CplwLrgIfService.update | CplwLrgIfRegist.jsp:L72 (CPW_040301_07) | PUT /api/cplw/lrgif/{lrgIfId} | 변경 | GenericController.java:L344 |
| CplwLrgIfController (callAllLrgIf) | /cplw/lrgif/callAllLrgIf.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView) | JSP·메뉴 리소스에서 호출 없음 (grep 결과) | 제공하지 않음 (사용처 확인 후) | 제거 검토 | CplwLrgIfController.java:L171 |
| GenericController 상속 (미사용) | ajaxDelete.do, ajaxDuplChk.do, ajaxInsert.do, ajaxList.do, ajaxListAll.do, ajaxSave.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxView.do, exceldownJsp.do, exceldownJxls.do, listAll.do, save.do, searchAll.do, updateSttus.do | - | String/ModelAndView/void | 쓰기 계열은 Mapper SQL 유무에 따라 실패 가능, regist/modify는 JSP 존재 여부에 따름 | JSP·메뉴 리소스에서 호출 없음 (grep 결과) | 제공하지 않음 | 제거 | GenericController.java:L93- |
| (외부) CplwLrgController | /cplw/lrg/lrgPopupView.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CplwLrgIfCmprPopupView.jsp:L73 | 해당 프로그램 API | 변경(타 문서) | CplwLrgController.java:L59 |
| (외부) ComController | /goPagination.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CplwLrgIfList.jsp:L136 | 해당 프로그램 API | 변경(타 문서) | ComController.java:L187 |
| (외부) CplwLrgCtgryController | /cplw/lrgctgry/ajaxSelectLevelList.do | - | JSON(jsonView) | 타 프로그램 기능 | CplwLrgIfList.jsp:L207, CplwLrgIfRegist.jsp:L113 | 해당 프로그램 API | 변경(타 문서) | CplwLrgCtgryController.java:L106 |
| (외부) CplwLrgCtgryController | /cplw/lrgctgry/popup/regist.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CplwLrgIfList.jsp:L173 | 해당 프로그램 API | 변경(타 문서) | CplwLrgCtgryController.java:L58 |
| (외부) CplwLrgSortController | /cplw/lrgsort/popup/regist.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CplwLrgIfList.jsp:L179 | 해당 프로그램 API | 변경(타 문서) | CplwLrgSortController.java:L35 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cplw/lrgif/{동작}.do | /api/cplw/lrgif (리소스) |
| 요청 파라미터 | @ModelAttribute CplwLrgIfVO (CommonVO 전체 필드 바인딩 가능, setDisallowedFields(DISALLOWED_FIELDS) CplwLrgIfController.java:L983) | 요청 DTO (허용 필드만, @Valid) |
| 응답 형식 | ModelMap → JSP | `{ code, message, data }` + DTO |
| 오류 응답 | 예외 로그 후 빈 목록/실패 메시지로 화면 표시 (GenericController try/catch) | HTTP 상태 + 오류 바디 |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) + pageTotalCnt | page, size, total, sort(화이트리스트) |
| 날짜 형식 | SQL에서 문자열 변환(TO_CHAR) | 동일 문자열 유지 또는 LocalDate (프론트 협의) |
| 기존 URL 호환 | .do | 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 처리(메뉴·세션 등, 상세 공통 문서) | *.do | 공통 문서 결정 따름 | dispatcher-servlet.xml:L40 |
| EgovBindingInitializer | WebBindingInitializer | 바인딩 | 전체 | Formatter 등록 | dispatcher-servlet.xml:L27 |
| @InitBinder setDisallowedFields(DISALLOWED_FIELDS) | InitBinder | 금지 필드 없음 | /cplw/lrgif/* | DTO 바인딩으로 대체 | CplwLrgIfController.java:L983 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try/catch EgovBizException·Exception → StringUtil.exceptionMsg 로그 후 삼킴 (상속 메서드) | GenericController.java:L144~ | 조회 실패 시 500/4xx 응답 |
| Controller 자체 try/catch 16곳 | CplwLrgIfController.java:L92,L94,L110,L112,L161,L163,… | @RestControllerAdvice로 일원화 |
| try/catch 없는 메서드(exceldown, CplwLrgIfCmprView, lawAllPopupView, masterPopupView, selectPopupView) → BaseException 전파 → SimpleMappingExceptionResolver 오류 JSP | dispatcher-servlet.xml:L79 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | ExcelUtil/POI (CplwLrgIfController.java:L143) | 건수 제한 없음 (전체 조회) | POI SXSSF 스트리밍, 최대 건수 정책 결정 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정 따름 (세션 쿠키 유지 여부) |
| CSRF | 쓰기 API(POST/PUT/DELETE) CSRF 토큰 필요 |
| 세션 의존 | @SessionAttributes 제거 (CplwLrgIfController.java:L70); 세션 직접 사용: CplwLrgIfController.java:L196 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | 공통 결정 | context-security.xml |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN + TB_COSY_AUTH_MENU_RSC. 이 프로그램 등록 URL 9건 (CPW_040301_01, CPW_040301_02, CPW_040301_03, CPW_040301_04, CPW_040301_05, CPW_040301_06, CPW_040301_07, CPW_040301_08 …) | AuthorizationManager에서 동일 테이블 로딩, TO-BE API 경로로 RSC_PTTRN 재등록 | blueit/cpms/src/main/resources/spring/context-security.xml:L109, INSERT_CPSOL_MENU.sql:L1204-L1212 |
| 세션 사용자 조회 | 이 프로그램은 조회 SQL에서 세션 사용자로 데이터를 필터링하지 않음 (등록자 기록용 suserId만 사용 가능) | SecurityContextHolder 래퍼에서 사용자/부서 주입 (요청값 불신) | CommonVO.java, CommonUtil.java |
| 데이터 범위 권한 | 없음 (메뉴 권한만으로 전체 데이터 접근) | 현행 유지 여부 확인 필요 | CplwLrgIfMapper.xml |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬(sortString) 처리 방식 확인 필요 (GenericServiceImpl.java:L80)
- [ ] XSS: HTMLTagFilter 의존 (web.xml:L51). REST 전환 시 출력 이스케이프 책임 결정
- [ ] 과다 바인딩: setDisallowedFields(DISALLOWED_FIELDS) → CommonVO의 suserId 등 세션 유래 필드를 요청 파라미터로 덮어쓸 위험. TO-BE DTO에서 차단
- [ ] 미사용 URL 16개(쓰기 계열 포함 가능) 노출 — TB_COSY_RSC 미등록 URL의 egov-security 기본 허용 여부 확인 필요
- [ ] 수정/삭제 권한: 쓰기 SQL이 소유자/부서 조건 없이 키만으로 처리되는지 확인 (IDOR)

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cplw/lrgif 패키지에 @Scheduled/Quartz 사용 없음 (검색 결과) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | HttpURLConnection/RestTemplate/메일/Socket 사용 없음 (검색 결과) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | StringUtil.exceptionMsg로 예외만 로그 (GenericController); Controller 로그 3곳 | SLF4J + 공통 예외 처리 |
| 개인정보 접속기록 | 이 프로그램에서 별도 기록 없음 (Controller/ServiceImpl 검색 결과) — 공통 Interceptor 기록 여부 확인 필요 | 대상 아님(개인정보 컬럼 미조회) — 공통 정책 따름 |
| SQL 로그 | 공통 설정 | 공통 |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일 (Eclipse 동적 웹 프로젝트, pom.xml 없음 → Maven/Gradle 신규 구성). 이 프로그램 고유 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 제·개정 등록 목록/조회 응답 | AS-IS 이하 | 동일 조건 비교 측정 |
| NF-002 | 정합성 | 저장/수정/삭제 트랜잭션 원자성 | 부분 반영 0건 | 오류 주입 테스트 |
| NF-003 | 성능 | 엑셀 다운로드(전체 건) 메모리 사용 | 최대 데이터 건수에서 OOM 없음 | 대량 데이터 테스트 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CplwLrgIfMapper SQL (list, view, selectLrgIfHistList, selectStoprtlist, selectLrgSortList, update, insertLrgXml, insertLrgInput, insertAdrueInput, insertAttlistInput, insertReformInput, selectLrgXmlList, updateLrgXml, sel) (@MybatisTest) | 검색조건·분기별 결과 |
| API 비교 테스트 | view.do, modify.do, exceldown.do, callLrgIf.do, CplwLrgIfCmprView.do, lawAllPopupView.do AS-IS 모델/JSON vs TO-BE JSON | 건수·값·정렬 일치 |
| SQL 결과 비교 | 페이징(1·마지막 페이지) 결과·총건수 | 100% 일치 |
| 쓰기 검증 | 저장 후 테이블 값·이력 비교 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CplwLrgIfController의 GenericController 상속을 제거하고 실사용 14개 URL 기능만 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 |  |
| REQ-EGV-002 | CplwLrgIfServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 생성자 주입 @Service로 전환한다 | 5.1 | TC-EGV-002 |  |
| REQ-EGV-003 | CplwLrgIfMapper의 egov @Mapper·GenericMapper 상속을 MyBatis @Mapper(사용 SQL 55개 메서드)로 전환한다 | 5.1, 6.2 | TC-EGV-003 |  |
| REQ-EGV-004 | BaseException/EgovBizException 의존을 공통 업무 예외로 대체한다 | 5.1, 7.4 | TC-EGV-004 |  |
| REQ-EGV-005 | 메시지 키 조회(egovMessageSource 32건: cpw.lrg.bestUpperLrgCtgryId, cpw.lrg.upperLrgCtgryId, cpw.lrg.lrgNm, cpw.lrg.lrgCdNm, cpw.lrg.lastIfDe…)를 Spring MessageSource로 동일 키 조회한다 | 5.1 | TC-EGV-005 |  |
| REQ-EGV-006 | resultType EgovMap을 DTO로 바꾸되 응답 키(camelCase)를 AS-IS와 동일하게 유지한다 | 5.1, 6.2 | TC-EGV-006 |  |
| REQ-EGV-007 | EgovIdGnrService(cplwLrgAdrueIdGnrService, cplwLrgAttlistIdGnrService, cplwLrgInputIdGnrService, cplwLrgProvsIdGnrService, cplwLrgReformIdGnrService, cplwLrgXmlIdGnrService) 채번을 TO-BE 채번 컴포넌트로 대체하고 기존 ID 형식(접두사·자릿수)을 유지한다 | 4.2, 6.4 | TC-EGV-007 |  |
| REQ-DAT-001 | SQL 55건(select 21, update 9, insert 18, delete 7)을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 |  |
| REQ-DAT-002 | mybatis-paginator PageBounds 페이징을 TO-BE 페이징으로 대체하고 결과·총건수가 같아야 한다 | 6.2, 7.2 | TC-DAT-002 |  |
| REQ-DAT-003 | 정렬(sortString)은 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-DAT-003 |  |
| REQ-DAT-004 | 서비스 트랜잭션 경계를 AS-IS와 동일하게 유지하고 AOP·클래스 @Transactional 중복을 일원화한다 | 6.3 | TC-DAT-004 |  |
| REQ-WEB-001 | /cplw/lrgif/view.do, /cplw/lrgif/modify.do(상세 조회 / 수정 화면 데이터 조회) 기능을 `GET /api/cplw/lrgif/{lrgIfId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-001 |  |
| REQ-WEB-002 | /cplw/lrgif/exceldown.do(엑셀 다운로드) 기능을 `GET /api/cplw/lrgif/excel`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-002 |  |
| REQ-WEB-003 | /cplw/lrgif/callLrgIf.do(callLrgIf) 기능을 `GET /api/cplw/lrgif/call-lrg-if`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-003 |  |
| REQ-WEB-004 | /cplw/lrgif/CplwLrgIfCmprView.do(CplwLrgIfCmprView) 기능을 `GET /api/cplw/lrgif/cplw-lrg-if-cmpr-view`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-004 |  |
| REQ-WEB-005 | /cplw/lrgif/lawAllPopupView.do(lawAllPopupView) 기능을 `GET /api/cplw/lrgif/law-all-popup-view`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-005 |  |
| REQ-WEB-006 | /cplw/lrgif/masterPopupView.do(masterPopupView) 기능을 `GET /api/cplw/lrgif/master-popup-view`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-006 |  |
| REQ-WEB-007 | /cplw/lrgif/selectPopupView.do(selectPopupView) 기능을 `GET /api/cplw/lrgif/select-popup-view`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-007 |  |
| REQ-WEB-008 | /cplw/lrgif/delete.do(삭제) 기능을 `DELETE /api/cplw/lrgif/{lrgIfId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-008 |  |
| REQ-WEB-009 | /cplw/lrgif/insert.do(등록) 기능을 `POST /api/cplw/lrgif`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-009 |  |
| REQ-WEB-010 | /cplw/lrgif/list.do, /cplw/lrgif/search.do(목록 조회 / 목록 검색) 기능을 `GET /api/cplw/lrgif`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-010 |  |
| REQ-WEB-011 | /cplw/lrgif/update.do(수정) 기능을 `PUT /api/cplw/lrgif/{lrgIfId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-011 |  |
| REQ-WEB-012 | 사용처가 없는 URL 16개는 TO-BE에서 제공하지 않는다 (명시 메서드 1개는 사용처 재확인 후) | 7.1 | TC-WEB-012 |  |
| REQ-WEB-013 | @SessionAttributes 세션 저장을 제거한다 | 7.6 | TC-WEB-013 |  |
| REQ-WEB-014 | 화면이 호출하는 타 프로그램/공통 URL(/cplw/lrg/lrgPopupView.do, /goPagination.do, /cplw/lrgctgry/ajaxSelectLevelList.do, /cplw/lrgctgry/popup/regist.do)은 해당 문서의 TO-BE API로 연결한다 | 5.2, 7.1 | TC-WEB-014 |  |
| REQ-SEC-001 | URL 권한(CPW_040301_01, CPW_040301_02, CPW_040301_03, CPW_040301_04 등)을 TO-BE API 경로로 재등록하고 권한 없는 사용자는 403을 받는다 | 8.1 | TC-SEC-001 |  |
| REQ-SEC-002 | 요청 바인딩은 DTO 허용 필드로 제한한다 (suserId 등 세션 유래 필드 바인딩 금지) | 8.2 | TC-SEC-002 |  |
| REQ-SEC-003 | 수정·삭제 요청 시 대상 데이터에 대한 사용자 권한(소유자/부서/역할)을 서버에서 검증한다 | 8.2 | TC-SEC-003 |  |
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

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 코드 의미 확인: COM_041_003, CPW_916_003, LCI_006_001 (코드 SQL에 없음) | 1.4, 6.2 | 업무 담당 |  | 미결 |  |
| 2 | TB_COSY_RSC 미등록 URL의 접근 허용 여부(egov-security 동작) | 8.2 | 공통/보안 |  | 미결 |  |
| 3 | 사용처 없는 명시 URL(callAllLrgIf.do) 유지 여부 | 7.1 | 업무/개발 |  | 미결 |  |
| 4 | paginator Order 정렬 처리 안전성 | 6.2 | 개발 |  | 미결 |  |
| 5 | 데이터 범위 권한(부서/사용자별 제한) 필요 여부 | 8.1 | 업무 담당 |  | 미결 |  |
| 6 | 라이브러리 버전(WEB-INF/lib 부재) | 3.1 | 운영팀 |  | 미결 |  |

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
| EgovTableIdGnrServiceImpl | TO-BE 채번 컴포넌트 |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController 1 / GenericServiceImpl 1 / GenericMapper 1
- [x] EgovMessageSource 사용 32건 / EgovPropertyService 미사용 / EgovIdGnrService 사용 (cplwLrgAdrueIdGnrService, cplwLrgAttlistIdGnrService, cplwLrgInputIdGnrService, cplwLrgProvsIdGnrService, cplwLrgReformIdGnrService, cplwLrgXmlIdGnrService)
- [x] `${` 검색: 0건
- [x] DB 종속 문법: SYSDATE, TO_CHAR, || 결합, TO_DATE, NVL, DUAL, INSTR, SUBSTR
- [x] 뷰 반환: view.do, modify.do, callLrgIf.do, CplwLrgIfCmprView.do, lawAllPopupView.do, masterPopupView.do, selectPopupView.do, list.do, regist.do, search.do (Tiles)
- [x] JSON 반환: 없음
- [x] javax.servlet import: CplwLrgIfController.java:L23-L24
- [x] 파일 업로드 없음 · 엑셀 있음 · 결재 연계 없음
- [x] 배치·연계: 배치 없음 / 연계 없음
