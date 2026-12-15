# EdcSrch 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 79 | CPW_070105 | 준법활동 관리(관리부서) > 교육관리 > 교육결과조회 | /cped/srch/list.do | 첨부파일(조회) | 진입: EdcSrchController / EdcSrchService └ EdcSrchServiceImpl / EdcSrchMapper (EdcSrchMapper.xml) · 공통: FileController(/file/fileList.do), GenericController/GenericServiceImpl/GenericMapper · VO: EdcResultVO(cped.result 패키지 공유) |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L133 (CPW_070105 '교육결과조회')
- 리소스(URL 권한) 등록: 같은 파일 L1486~L1489 (CPW_070105_01 list.do, _02 search.do, _03 view.do, _04 exceldown.do), 메뉴-리소스 매핑 L2915~L2918

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) — 본 문서 ID는 이 프로그램 범위 안에서만 유일 (문서 접두: EdcSrch) |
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
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 교육결과조회 (CPW_070105) / 프로그램: EdcSrch (EdcSrchController·EdcSrchService·EdcSrchServiceImpl·EdcSrchMapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (작성 시점 최신 버전 확인 필요) |
| 프론트엔드 연계 | JSP(EdcSrchList.jsp, EdcSrchView.jsp)는 React로 별도 전환. 본 문서는 백엔드 API만 다룸 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcSrchController(77줄), EdcSrchService(8), EdcSrchServiceImpl(15), EdcSrchMapper(11), EdcSrchMapper.xml(123줄, SQL 2건), 화면 JSP 2개가 호출하는 URL 4개 |
| 제외 범위 | EdcResultVO 자체 정의(교육결과관리 EdcResult 문서), 첨부파일 공통(FileController/FileService — 3.0 공통프로그램 문서), GenericController 등 공통 베이스 자체 재설계(공통 문서) |
| 전환 원칙 | 조회 로직·SQL 결과는 유지, 프레임워크 의존(Generic*·egov RTE·Tiles·SessionAttributes)만 제거 |
| 전제 조건 | DB 스키마(TB_CPED_RESULT, TB_CPED_RESULT_TARGET 등) 변경 없음 |
| 제약 사항 | 권한 체계(TB_COSY_RSC URL 패턴) 호환, 엑셀 다운로드 양식(컬럼 12개) 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 교육결과 대상자 | TB_CPED_RESULT_TARGET — 교육결과(TB_CPED_RESULT) 1건에 매핑된 수강자(사용자 이력 기준) |
| 완료 결과 | RESULT_STTUS_CD_ID = 'COM_027_002' (교육결과 상태 '완료'로 추정, 코드명 확인 필요) |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 (blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml) | Java 21 LTS | 변경 | |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 (EdcSrchController.java:L6-L7 import) | jakarta.servlet 6.x | 변경 | |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ starter + 페이징 대체 | 변경 | 6.2 |
| 뷰 | JSP + Tiles3 (tilessub/**) | REST API + React | 제거 | |
| 엑셀 | Apache POI XSSF (ExcelUtil) | POI 최신(SXSSF) | 변경 | 7.5 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일 (WAR 1개, 컨텍스트 경로·세션 클러스터링 확인 필요). 이 프로그램 고유 사항 없음.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.srch | 교육결과조회 | 4 (Controller, Service, ServiceImpl, Mapper) | 자체 VO 없음 → com.tyli.cpms.cped.result.EdcResultVO 사용 (EdcSrchController.java:L18) |
| com.tyli.cpms.cped.result | EdcResultVO 제공 | VO 1 | EdcResultVO → EdcPlanVO → EdcCrseVO → CommonVO 상속 체인 (blueit/cpms/src/main/java/com/tyli/cpms/cped/result/EdcResultVO.java:L5, plan/EdcPlanVO.java:L5, crse/EdcCrseVO.java:L5) |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 4 | Controller 1 / Service 1 / ServiceImpl 1 / Mapper 1 (VO 0, 외부 VO 사용) |
| Controller 수 / URL 수 | 1 / 실사용 4 (상속 URL 총 27개 노출) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 2 (select 2) | MyBatis |
| JSP 수 | 2 | blueit/cpms/WebContent/WEB-INF/jsp/cped/srch/EdcSrchList.jsp(124줄), EdcSrchView.jsp(93줄) |
| 배치 Job 수 | 0 | |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess, fdl.property) | 미확인 (WEB-INF/lib 없음) | BaseException, @Mapper, EgovMap, EgovPropertyService | 제거 (Spring/MyBatis 표준) | - | 대체 | 5장 |
| 2 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList 페이징 | PageHelper 또는 SQL OFFSET/FETCH | Boot 호환 | 대체 | 6.2 |
| 3 | org.apache.poi (XSSF) | 미확인 | 엑셀 다운로드 (ExcelUtil) | POI 최신 SXSSF | 최신 | 변경 | 7.5 |
| 4 | javax.servlet-api | 3.1 | Request/Response | jakarta.servlet | Boot 관리 | 변경 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단(최종 릴리스 오래됨, 확인 필요), Oracle Dialect 커스텀 클래스 | PageHelper / 수동 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| eGov RTE 2.x~3.x | 미확인 | javax 기반, Jakarta 미지원 | 순수 Spring Boot | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리
해당 없음 — 이 프로그램 소스에서 비공개 jar 직접 호출 없음 (EdcSrch* 4개 파일 import 검색 결과).

---

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 → 검색어(srchWrd) 치환 대상 | FilterRegistrationBean 또는 출력 이스케이프 정책 | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | | *.do 매핑 | Boot DispatcherServlet, /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 Bean)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | EdcSrchMapper 자동 등록 | @MapperScan / mybatis.* | 변경 | 공통 기준선 |
| sql-mapper-config.xml | paginator 플러그인 OracleDialect | PageBounds 페이징 | 페이징 플러그인 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | EdcSrchServiceImpl 적용 | @Transactional(readOnly=true) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26,L37 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 해석 | 제거 / @RestControllerAdvice | 제거 | 공통 기준선 |
| layout.xml (Tiles) | `tilessub/**` → /WEB-INF/jsp/{1}.jsp | List/View 화면 | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42-L45 |

### 4.3 Properties·환경별 설정
이 프로그램 고유 키 없음. Globals.DbType(mapper 경로 oracle) 공통 사용 (공통 기준선).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcResultVO, EdcSrchService> (사내 공통, eGov 의존) | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/srch/EdcSrchController.java:L25 | list/search/view 등 27개 URL 자동 생성, Tiles 뷰명 계산(filePath "/cped/srch/", suffix "EdcSrch", L28) | 상속 제거, 필요한 3개 API만 가진 @RestController 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | EdcSrchServiceImpl.java:L9 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | list/view 위임, mapper를 ApplicationContext에서 조회(L56-L60) | 일반 @Service + 생성자 주입 | 하 |
| GenericMapper<EdcResultVO> | 상속 | EdcSrchMapper.java:L10 | list(entity), list(entity, PageBounds), view 등 9개 메서드 선언 (GenericMapper.java:L169-L185) — XML에는 list/view만 존재 | 사용 메서드만 선언한 @Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | EdcSrchMapper.java:L7,L9 | MapperConfigurer 스캔 대상 표시 | org.apache.ibatis.annotations.Mapper | 하 |
| egovframework.rte.fdl.cmmn.exception.BaseException | throws | EdcSrchController.java:L20,L32,L42 | 공통 예외 | 업무 예외 클래스(RuntimeException 계열) | 하 |
| EgovBizException | catch (상속 메서드) | GenericController.java:L157,L212 | 예외 로그 후 삼킴 | @RestControllerAdvice 공통 오류 응답 | 중 |
| EgovMessageSource (com.tyli.com.cmm) | 주입(부모 필드) | EdcSrchController.java:L47-L63 (엑셀 헤더·파일명 13회) / GenericController.java:L43-L44 | 다국어 라벨 | Spring MessageSource | 하 |
| EgovPropertyService | 주입(부모 필드) | GenericController.java:L49-L50 | 이 프로그램에서는 미사용 | 제거 | 하 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/srch/EdcSrchMapper.xml:L5 | 목록 행 (컬럼명 → camelCase 키 자동 변환) | 목록 DTO(EdcResultRowDto) 또는 Map + camelCase 변환 유지 | 중 |
| PageBounds/PageList (mybatis-paginator) | 사용 | GenericController.java:L154-L155, L775-L828 | 페이지 번호/크기(기본 20, pageUnit)·정렬·총건수 | page/size/total DTO | 중 |
| @SessionAttributes(types=EdcResultVO.class) | 애노테이션 | EdcSrchController.java:L24 | 모델 VO를 세션에 저장 | 제거 (Stateless REST) | 하 |
| ComDefaultBeanValidator (commons-validator) | 주입(부모) | GenericController.java:L46-L47 | 이 프로그램 조회 URL에서는 미사용 | 제거 | 하 |
| EgovUserDetailsHelper | 간접(CommonVO 생성 시) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 → cosy/util/CommonUtil.java:L37-L44 | suserId 초기화 | SecurityContextHolder 래퍼 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 목록 | com.tyli.cpms.cocm.file.FileController `/file/fileList.do` | Y(사내) | 상세 화면에서 교육결과 첨부(unityId) 조회 | 공통 파일 API (GET /api/files?unityId=) | blueit/cpms/WebContent/WEB-INF/jsp/cped/srch/EdcSrchView.jsp:L77-L78, FileController.java:L80 |
| 엑셀 유틸 | com.tyli.cpms.cosy.util.ExcelUtil | Y(사내) | 목록 엑셀 | 공통 엑셀 컴포넌트 | ExcelUtil.java:L164 |
| 페이징 렌더링 | /goPagination.do (JSP import) | Y | 목록 페이지 네비 | 프론트 렌더링 | EdcSrchList.jsp:L112 |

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
| sqlmap/mappers/oracle/cped/srch/EdcSrchMapper.xml | MyBatis 3 | EdcSrchMapper | 2 (select 2) | TO_CHAR/TO_DATE, `\|\|` 문자열 결합, paginator가 감싸는 ROWNUM 페이징(OracleDialect) | namespace 유지, EgovMap→DTO, 페이징 방식 교체 | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/srch/EdcSrchMapper.xml:L1-L123 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블 | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| list | SELECT (resultType EgovMap) | GenericController.list/search.do → service.list(vo, PageBounds) (페이징), exceldown → service.list(entity) (전체) | TB_CPED_RESULT A, TB_CPED_RESULT_TARGET RA(INNER), TB_COSY_PSN_USER_HIST RB(INNER, 사용자 이력: USER_ID+HIST_BGNDE), TB_CPED_PLAN EP, TB_CPED_CRSE B, TB_COSY_CODE C/C2 (LEFT OUTER, ANSI 조인) | srchTy(sj/cn/userid/usernm/deptnm)+srchWrd, srchEdcResultYy, srchAtndncAt, srchComplAt | TO_CHAR(TO_DATE(x,'YYYYMMDD'),'YYYY-MM-DD') L16-L17, `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` L54-L58, 상태 코드 하드코딩 `'COM_027_002'` L51, paginator ROWNUM/COUNT 래핑 | 없음 | EdcSrchMapper.xml:L5-L72 |
| view | SELECT (resultType EdcResultVO) | GenericController.view.do → service.view | list와 동일 조인 | edcResultId, edcUserId | TO_CHAR/TO_DATE L85-L86 | 없음 | EdcSrchMapper.xml:L74-L122 |

- GenericMapper에 선언된 duplchk/save/insert/update/updateSttus/delete는 XML에 없음 → 상속 URL(insert.do 등) 호출 시 MyBatis BindingException 발생 후 실패 메시지 반환 (GenericMapper.java:L175-L185, GenericController.java:L320-L328). TO-BE에서는 선언 자체를 제거.
- 정렬: CommonVO.sortString이 있으면 PageBounds Order로 ORDER BY 재작성 (GenericServiceImpl.java:L63-L76, GenericController.java:L805). 정렬 컬럼이 요청값에서 오므로 paginator의 Order 처리 방식(SQL 문자열 결합 여부) 확인 필요 — SQL Injection 관점 점검 대상.
- `${}` 사용: 이 Mapper에는 없음 (전수 검색 결과 0건).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | EdcSrchServiceImpl 전 메서드 (상속 list/view 포함) | 클래스 단위 @Transactional(readOnly = true) | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 (AOP와 중복) | 하나로 일원화 | GenericServiceImpl.java:L26 |

### 6.4 ID 채번·기타
해당 없음 — 조회 전용 프로그램, insert SQL 없음 (EdcSrchMapper.xml 검색 결과).

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cped/srch/*")` (EdcSrchController.java:L23). GenericController 상속으로 27개 URL이 생기며, 화면/메뉴에서 실제 쓰는 것은 4개.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcSrchController (상속 list, addReference 오버라이드) | /cped/srch/list.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | tilessub/cped/srch/EdcSrchList → EdcSrchList.jsp, 모델 list·edcResultVO·ivo. list.do일 때 VO 초기화 후 srchEdcResultYy=현재년도 | 메뉴 진입(CPW_070105_01) | GET /api/edc/results?year=&srchTy=&srchWrd=&atndncAt=&complAt=&page=&size= (year 미입력 시 현재년도) | 변경 | GenericController.java:L143-L164, EdcSrchController.java:L31-L36 |
| EdcSrchController (상속) | /cped/srch/search.do | POST(goAction) | String(Tiles 뷰) | 위와 동일 (VO 초기화 없음, 검색조건 유지) | EdcSrchList.jsp:L53, EdcSrchView.jsp:L86(목록 복귀) | 위 API로 통합 | 변경 | GenericController.java:L143 |
| EdcSrchController (상속) | /cped/srch/view.do | POST | String(Tiles 뷰) | tilessub/cped/srch/EdcSrchView, 모델 edcResultVO | EdcSrchList.jsp:L96,L118-L121 (edcResultId, edcUserId) | GET /api/edc/results/{edcResultId}/targets/{edcUserId} | 변경 | GenericController.java:L203-L218 |
| EdcSrchController (exceldown 오버라이드) | /cped/srch/exceldown.do | POST | void (Response 직접 출력, xlsx) | 파일명 'edcresult.info' 메시지, 12컬럼 | EdcSrchList.jsp:L60 (CPW_070105_04) | GET /api/edc/results/excel (동일 검색조건) | 변경 | EdcSrchController.java:L38-L69 |
| GenericController 상속 (미사용) | listAll.do, searchAll.do, regist.do, modify.do, save.do, insert.do, update.do, updateSttus.do, delete.do, ajaxDuplChk.do, ajaxList.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldownJxls.do, exceldownJsp.do | - | String/ModelAndView/void | regist/modify는 존재하지 않는 EdcSrchRegist JSP, 쓰기 계열은 Mapper SQL 없음 → 실패 | JSP·메뉴 리소스에서 호출 없음 (grep 결과) | 제공하지 않음 | 제거 | GenericController.java:L174-L755 |
| (공통) FileController | /file/fileList.do (c:import) | GET | String(뷰) | 첨부 목록 조각 화면 | EdcSrchView.jsp:L77 | 공통 파일 API | 변경(공통) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileController.java:L80 |
| (공통) | /goPagination.do (c:import) | GET | 뷰 | 페이지 네비 | EdcSrchList.jsp:L112 | 제거(프론트) | 제거 | |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/srch/{동작}.do | /api/edc/results (리소스) |
| 요청 파라미터 | @ModelAttribute EdcResultVO (CommonVO 전체 필드 바인딩 가능, DISALLOWED_FIELDS 빈 배열 EdcSrchController.java:L71-L76) | 검색 조건 전용 Query DTO (허용 필드만) |
| 응답 형식 | ModelMap → JSP | `{ code, message, data }` + 목록 DTO |
| 오류 응답 | 예외 로그 후 빈 목록으로 화면 표시 (GenericController.java:L157-L161) | HTTP 상태 + 오류 바디 |
| 페이징 | PageBounds(pageNo, pageUnit 기본 20, sortString) + pageTotalCnt | page, size, total, sort(화이트리스트) |
| 날짜 형식 | SQL에서 'YYYY-MM-DD' 문자열 변환 | 동일 문자열 유지 또는 LocalDate (프론트 협의) |
| 기존 URL 호환 | .do | 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 처리(메뉴·세션 등, 상세 공통 문서) | *.do | 공통 문서 결정 따름 | dispatcher-servlet.xml:L40 |
| EgovBindingInitializer | WebBindingInitializer | 바인딩 | 전체 | Formatter 등록 | dispatcher-servlet.xml:L27 |
| @InitBinder setDisallowedFields({}) | InitBinder | 금지 필드 없음 | /cped/srch/* | DTO 바인딩으로 대체 | EdcSrchController.java:L71-L76 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try/catch EgovBizException·Exception → StringUtil.exceptionMsg 로그 후 삼킴 | GenericController.java:L157-L161, L212-L216 | 조회 실패 시 500/4xx 응답 |
| exceldown 오버라이드는 try/catch 없음 → BaseException 전파 → SimpleMappingExceptionResolver 오류 JSP | EdcSrchController.java:L38-L69, dispatcher-servlet.xml:L79 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | excelMap(FILE_NAME/LIST_TITLE=메시지 'edcresult.info', ROW_LIST=service.list(entity) 전체건, CELL_MAP_KEY 12개 edcResultYy~edcScore, CELL_LABEL_1, TEXT_ALIGN) → ExcelUtil.excelDownload (POI XSSFWorkbook, 기본 파일명 Book.xlsx) | 건수 제한 없음 (전체 조회) | POI SXSSF 스트리밍, 최대 건수 정책 결정. 헤더 라벨 'edc.edcPd'가 시작/종료일 두 컬럼에 중복 사용됨 (L51-L52) — 라벨 분리 여부 확인 필요 | 
| 첨부파일 조회 | 상세 화면에서 /file/fileList.do?pfileUnityId={unityId} | 조회만 (업로드 없음) | 공통 파일 API |
| 업로드 | 해당 없음 (이 프로그램은 업로드 없음 — JSP/Controller 검색 결과) | - | - |

출처: EdcSrchController.java:L38-L69, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L50-L56,L164-L165, EdcSrchView.jsp:L75-L80

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정 따름 (세션 쿠키 유지 여부) |
| CSRF | 조회 전용이나 엑셀 POST 사용 시 CSRF 토큰 필요 — GET 전환 권장 |
| 세션 의존 | @SessionAttributes(EdcResultVO) 제거 (EdcSrchController.java:L24) |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | 공통 결정 | context-security.xml |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN||'.*' 정규식 + TB_COSY_AUTH_MENU_RSC. 이 메뉴 등록 URL: list/search/view/exceldown 4건 | AuthorizationManager에서 동일 테이블 로딩, TO-BE API 경로로 RSC_PTTRN 재등록 | blueit/cpms/src/main/resources/spring/context-security.xml:L101-L134, INSERT_CPSOL_MENU.sql:L1486-L1489 |
| 세션 사용자 조회 | 이 프로그램은 사용자 ID로 데이터 필터링 안 함 (전 부서·전 사용자 결과 조회). CommonVO 생성 시 CommonUtil.getUserId()→EgovUserDetailsHelper로 suserId 세팅만 됨 | SecurityContextHolder 래퍼 | CommonVO.java:L126, CommonUtil.java:L37-L44 |
| 데이터 범위 권한 | 없음 (관리부서 메뉴 권한만으로 전 직원 교육결과·점수 조회) | 현행 유지 여부 확인 필요 | EdcSrchMapper.xml:L51-L70 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 단 sortString(Order.formString) 정렬 처리 방식 확인 필요 (GenericController.java:L805)
- [ ] XSS: HTMLTagFilter 의존 (web.xml:L51). REST 전환 시 출력 이스케이프 책임 결정
- [ ] 과다 바인딩: DISALLOWED_FIELDS 빈 배열 → CommonVO의 suserId 등 세션 유래 필드도 요청 파라미터로 덮어쓸 수 있음 (CommonVO.java:L126,L581). 조회 전용이라 영향은 낮으나 TO-BE DTO에서 차단
- [ ] 개인정보: 성명(USER_NM)·부서·사번(USER_CD)·교육점수(EDC_SCORE) 조회 및 엑셀 다운로드 — 개인정보 접속기록/다운로드 사유 기록 대상 여부 확인 필요
- [ ] 미사용 상속 URL(쓰기 계열 포함) 노출 — TB_COSY_RSC에 미등록된 URL의 egov-security 기본 허용 여부 확인 필요

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cped/srch 패키지에 @Scheduled/Quartz 사용 없음 (검색 결과) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | HttpURLConnection/RestTemplate/메일 사용 없음 (검색 결과) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | StringUtil.exceptionMsg로 예외만 로그 (GenericController.java:L158,L160) | SLF4J + 공통 예외 처리 |
| 개인정보 접속기록 | 이 프로그램에서 별도 기록 없음 (Controller/ServiceImpl 검색 결과) — 공통 Interceptor 기록 여부 확인 필요 | 법적 요건 검토 후 AOP 기록 |
| SQL 로그 | 공통 설정 | 공통 |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일 (Eclipse 동적 웹 프로젝트, pom.xml 없음 → Maven/Gradle 신규 구성). 이 프로그램 고유 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 교육결과 목록(대상자 단위, 사용자 이력 조인) 조회 응답 | AS-IS 이하 | 동일 조건 비교 측정 |
| NF-002 | 성능 | 엑셀 다운로드(전체 건) 메모리 사용 | 연간 전체 대상자 건수에서 OOM 없음 | 대량 데이터 테스트 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcSrchMapper list/view (@MybatisTest) | 검색조건 5종 × 연도/참석/이수 조합 |
| API 비교 테스트 | /cped/srch/search.do 모델 list vs TO-BE JSON | 건수·값·정렬 일치 |
| SQL 결과 비교 | 페이징(1·마지막 페이지) 결과·총건수 | 100% 일치 |
| 엑셀 비교 | 컬럼 12개·순서·값 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcSrchController의 GenericController 상속을 제거하고 실사용 3개 기능(목록·상세·엑셀)만 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcSrchServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 생성자 주입 @Service로 전환한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | EdcSrchMapper의 egov @Mapper·GenericMapper 상속을 MyBatis @Mapper(list, view 2개 메서드)로 전환한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException 의존을 공통 업무 예외로 대체한다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | 엑셀 헤더·파일명 메시지(egovMessageSource 13건)를 Spring MessageSource로 동일 키 조회한다 | 5.1, 7.5 | TC-EGV-005 | |
| REQ-EGV-006 | list의 resultType EgovMap을 DTO로 바꾸되 응답 키(camelCase)를 AS-IS와 동일하게 유지한다 | 5.1, 6.2 | TC-EGV-006 | |
| REQ-DAT-001 | SQL list/view 2건을 이관하고 검색조건(srchTy 5종, 연도, 참석, 이수) 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | mybatis-paginator PageBounds 페이징(기본 20건, 총건수)을 TO-BE 페이징으로 대체하고 결과·총건수가 같아야 한다 | 6.2, 7.2 | TC-DAT-002 | |
| REQ-DAT-003 | 정렬(sortString)은 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-DAT-003 | |
| REQ-DAT-004 | 서비스 트랜잭션은 readOnly로 일원화한다 (AOP + 클래스 @Transactional 중복 제거) | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | 목록 API(GET /api/edc/results)는 연도 미입력 시 현재년도를 기본값으로 적용한다 (AS-IS addReference 동작) | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API는 edcResultId + edcUserId 복합키로 조회한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 엑셀 다운로드 API는 목록과 같은 검색조건으로 전체 건을 12개 컬럼 순서대로 출력한다 | 7.5 | TC-WEB-003 | |
| REQ-WEB-004 | GenericController 상속으로 노출되던 미사용 URL 23개는 TO-BE에서 제공하지 않는다 | 7.1 | TC-WEB-004 | |
| REQ-WEB-005 | @SessionAttributes(EdcResultVO) 세션 저장을 제거한다 | 7.6 | TC-WEB-005 | |
| REQ-WEB-006 | 상세 화면 첨부파일은 공통 파일 API(unityId)로 조회한다 | 5.2, 7.5 | TC-WEB-006 | |
| REQ-SEC-001 | URL 권한(CPW_070105_01~04)을 TO-BE API 경로로 재등록하고 권한 없는 사용자는 403을 받는다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 요청 바인딩은 검색 DTO 허용 필드로 제한한다 (suserId 등 세션 유래 필드 바인딩 금지) | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 개인정보(성명·사번·부서·점수) 조회·엑셀 다운로드의 접속기록 대상 여부를 결정하고 대상이면 기록한다 | 8.2, 11 | TC-SEC-003 | |
| REQ-LOG-001 | 예외를 로그 후 삼키는 패턴을 제거하고 오류 응답을 반환한다 | 7.4, 11 | TC-LOG-001 | |
| REQ-NF-001 | 목록·엑셀 응답 성능이 AS-IS 이하이고 엑셀은 스트리밍으로 생성한다 | 13 | TC-NF-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | EgovMap→DTO 전환 시 응답 키(camelCase) 변경으로 프론트 불일치 | 중 | 중 | 키 매핑 비교 테스트 | |
| RSK-002 | 페이징 플러그인 교체로 총건수·정렬 차이 | 중 | 중 | SQL 결과 비교 자동화 | |
| RSK-003 | 엑셀 전체건 메모리 적재 (XSSF) | 중 | 하 | SXSSF | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 'COM_027_002' 코드 의미(교육결과 '완료') 확인 | 6.2 | 업무 담당 | | 미결 | |
| 2 | TB_COSY_RSC 미등록 URL의 접근 허용 여부(egov-security 동작) | 8.2 | 공통/보안 | | 미결 | |
| 3 | 개인정보 접속기록 대상 여부 | 8.2 | 개인정보보호 담당 | | 미결 | |
| 4 | 엑셀 헤더 '교육기간' 중복 라벨 분리 여부 | 7.5 | 업무 담당 | | 미결 | |
| 5 | paginator Order.formString 정렬 처리 안전성 | 6.2 | 개발 | | 미결 | |
| 6 | 라이브러리 버전(WEB-INF/lib 부재) | 3.1 | 운영팀 | | 미결 | |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + Tiles 뷰 | @RestController + DTO |
| GenericServiceImpl/EgovAbstractServiceImpl | @Service |
| egovframework.rte.psl.dataaccess.mapper.Mapper | org.apache.ibatis.annotations.Mapper |
| EgovMap | 목록 DTO |
| PageBounds/PageList | page/size/total DTO |
| EgovMessageSource | MessageSource |
| @SessionAttributes | 제거 |
| ExcelUtil(XSSF) | POI SXSSF 공통 엑셀 |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper — 각 1
- [x] EgovMessageSource 사용 (엑셀) / EgovPropertyService 미사용
- [x] `${` 검색: 0건
- [x] DB 종속 문법: TO_CHAR/TO_DATE, `||`, paginator ROWNUM
- [x] 뷰 반환: list/search/view (Tiles)
- [x] javax.servlet import: EdcSrchController.java:L6-L7
- [x] 배치·연계: 없음
