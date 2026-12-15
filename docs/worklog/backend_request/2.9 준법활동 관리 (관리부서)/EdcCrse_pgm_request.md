# EdcCrse 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 75 | CPW_070101 | 준법활동 관리(관리부서) > 교육관리 > 교육과정 관리 | /cped/crse/list.do | 첨부파일 | 진입: EdcCrseController / EdcCrseService └ EdcCrseServiceImpl / EdcCrseMapper (호출 프로그램 없음) |

- 이 프로그램을 **호출하는** 다른 프로그램: EdcPlan(교육계획 등록 화면에서 교육과정 선택 팝업 `/cped/crse/popup/list.do`), EdcResult(교육결과 등록 화면에서 같은 팝업). 출처: blueit/cpms/WebContent/WEB-INF/jsp/cped/plan/EdcPlanRegist.jsp:L94, blueit/cpms/WebContent/WEB-INF/jsp/cped/result/EdcResultRegist.jsp:L289
- 데이터 의존: TB_CPED_PLAN, TB_CPED_RESULT를 읽어서 차수(MAX_PLAN_ODR/MAX_RESULT_ODR)와 사용 건수를 계산함. 출처: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/crse/EdcCrseMapper.xml:L17-18, L53-54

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
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 교육과정 관리 (CPW_070101) / 프로그램: EdcCrse (EdcCrseController, EdcCrseService, EdcCrseServiceImpl, EdcCrseMapper, EdcCrseVO, EdcCrseMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 화면 4개는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcCrseController(75줄), EdcCrseService(7줄), EdcCrseServiceImpl(14줄), EdcCrseMapper(10줄), EdcCrseVO(82줄), EdcCrseMapper.xml(90줄, SQL 5개 + selectKey 1개), Bean Validation 대상 규칙(validator/cped/crse/EdcCrse.xml) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 첨부파일 공통(FileController/FileService), 공통코드 태그(ct:comm), 페이지네이션(/goPagination.do)은 공통 프로그램 문서에서 다룸 |
| 전환 원칙 | 업무 로직(교육과정 CRUD, 사용 중 삭제 금지, 차수 계산)은 유지하고 프레임워크·설정·라이브러리만 전환 / eGov 의존 제거 |
| 전제 조건 | DB 스키마(TB_CPED_CRSE 등) 변경 없음, 운영 Oracle DB 그대로 사용 |
| 제약 사항 | 교육계획·교육결과 화면이 이 프로그램의 팝업 목록을 호출하므로 해당 API를 함께 제공해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 교육과정(CRSE) | 교육의 기준정보. 교육계획(TB_CPED_PLAN)·교육결과(TB_CPED_RESULT)가 EDC_CRSE_ID로 참조 |
| UNITY_ID | 첨부파일 묶음 ID (FileService가 채번·저장) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | EdcCrseController가 javax.servlet.http.HttpServletRequest import (blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/EdcCrseController.java:L5) |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ (mybatis-spring-boot-starter) | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + Spring Security(egov-security), session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=EdcCrseVO.class)로 VO를 세션에 보관 (blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/EdcCrseController.java:L26) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.crse | 교육과정 관리 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 대상 |
| sqlmap/mappers/oracle/cped/crse | MyBatis XML | 1 | EdcCrseMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 188줄 | Controller 1, Service 1, ServiceImpl 1, Mapper 1, VO 1 |
| Controller 수 / URL 수 | 1 / 직접 선언 3개(popup/list, popup/search, delete 오버라이드) + 상속 URL 28개 | 화면 실사용 URL 9개 (7.1 참조) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 5 (select 2, insert 1, update 1, delete 1) + selectKey 1 | MyBatis |
| Spring 설정 XML 수 | 0 (프로그램 전용 없음) | 공통 설정 사용 |
| JSP 수 | 4 | EdcCrseList, EdcCrseView, EdcCrseRegist, EdcCrsePopupList |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (프로그램 전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 자체 업무 예외 | - | 대체 | EdcCrseController.java:L21-22 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper(egovframework.rte.psl.dataaccess.mapper.Mapper), EgovMap | org.apache.ibatis.annotations.Mapper, DTO/Map | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/EdcCrseMapper.java:L6-8 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList 페이징 | PageHelper 또는 OFFSET/FETCH 직접 작성 | 최신 | 대체 | GenericController.java:L25-27 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 레이아웃 | - | - | 제거 | |
| 5 | commons-validator (springmodules) | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cped/crse/EdcCrse.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator (miemiedev) | 미확인 | 유지보수 중단 프로젝트, 정렬 파라미터 처리 방식 확인 필요 | PageHelper 또는 직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 쓰는 비공개 jar 없음 (import 검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 (*.do) — 교육과정명/내용 입력값에 적용 | 출력 이스케이프(React) 또는 필터 재등록 | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | | *.do 매핑 | /api/** REST | blueit/cpms/WebContent/WEB-INF/web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | blueit/cpms/WebContent/WEB-INF/web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | EdcCrseMapper 스캔·XML 로딩 | mybatis.mapper-locations + @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L6-17 |
| sql-mapper-config.xml | typeAlias EgovMap, OffsetLimitInterceptor(OracleDialect) | list 결과 타입, 페이징 | DTO 매핑, 페이징 플러그인 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L11, L16-17 |
| context-transaction.xml | tx:advice(*, rollback-for=Exception), pointcut *Impl.* | EdcCrseServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그 | 제거 / HandlerInterceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |
| tiles/layout.xml | tilessub/**, tilespopup/** | 뷰 이름 → JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42-50 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 (민감정보는 마스킹) | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | edccrse.msg.crseUse | "사용중인 교육과정입니다." | 삭제 차단 메시지 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L984 |
| message-common.properties | edccrse.info | (팝업 제목) | 팝업 제목 | messages.properties | EdcCrseController.java:L65 |
| globals.properties | Globals.DbType | oracle (mapper 경로) | DB 종류 | application.yml | 공통 기준선 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile(prod/dev=JNDI, local=DBCP) | Spring Profile (application-{profile}.yml) |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcCrseVO, EdcCrseService> (사내 공통, eGov 의존) | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/EdcCrseController.java:L27 | 상속만으로 list/view/regist/modify/insert/update/delete 등 28개 URL 생성 (GenericController.java:L143-L739) | 상속 제거. 실제 사용하는 기능만 명시적 @RestController 메서드로 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/EdcCrseServiceImpl.java:L8, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | 공통 CRUD + 첨부파일(fileService.comFile) + 결재(sanctnService) 호출 | EgovAbstractServiceImpl 상속 제거, 공통 서비스 로직은 조합(composition)으로 | 중 |
| GenericMapper<EdcCrseVO> + egovframework.rte.psl.dataaccess.mapper.@Mapper | 상속/어노테이션 | blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/EdcCrseMapper.java:L6-9 | MapperConfigurer 스캔 대상 | org.apache.ibatis.annotations.@Mapper + @MapperScan | 하 |
| EgovMessageSource (com.tyli.com.cmm, ReloadableResourceBundleMessageSource 상속) | 주입(부모 @Resource) | EdcCrseController.java:L38, L65 / GenericController.java:L43-44 / blueit/cpms/src/main/java/com/tyli/com/cmm/EgovMessageSource.java:L26 | 메시지 조회 | Spring MessageSource (spring.messages.basename) | 하 |
| BaseException / EgovBizException | throws / catch | EdcCrseController.java:L21-22, L34, L46, L59-63 | 예외 선언·삼킴 | 업무 예외(BusinessException) + @RestControllerAdvice | 하 |
| EgovPropertyService (propertiesService) | 주입(부모) | GenericController.java:L49-50 | 이 프로그램에서 직접 사용 없음 | @ConfigurationProperties | 하 |
| PageBounds / PageList (mybatis-paginator) | 사용 | EdcCrseController.java:L56-57 (getPageBounds, getPageTotalCnt), GenericController.java:L775-828 | 페이징 계산 | 페이징 DTO(page,size,total) | 하 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/crse/EdcCrseMapper.xml:L5 | 목록 결과 (컬럼명 camelCase 변환) | 목록 DTO(EdcCrseListItem) 또는 map-underscore-to-camel-case | 하 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO.suserId 기본값 = CommonUtil.getUserId() (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44) | 등록자/수정자 ID | SecurityContextHolder 기반 유틸, 서버에서 주입 | 중 |
| EgovIdGnrService (unityIdGnrService) | 간접(첨부파일) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L32-33, L82 | 첨부파일 UNITY_ID 채번 | 공통 파일 모듈에서 대체 | 중 |
| ComDefaultBeanValidator (commons-validator) | 부모에서 호출 | GenericController.java:L46-47, L997-1012 | insert/update 입력 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file (FileService/FileController) | Y (사내 구현) | 등록·수정 시 fileUpload.do import, 상세 시 fileList.do import | 공통 파일 업로드/조회 API로 이관 | blueit/cpms/WebContent/WEB-INF/jsp/cped/crse/EdcCrseRegist.jsp:L43, EdcCrseView.jsp:L33 |
| 공통코드 | ct:comm 태그(queryKey=selectCodeList, groupId COM_025) | Y | 과정구분 선택 | 공통코드 조회 API | blueit/cpms/WebContent/WEB-INF/jsp/cped/crse/EdcCrseRegist.jsp:L27, EdcCrseList.jsp:L23 |
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | GenericServiceImpl.insert/update/delete에서 무조건 호출 | 교육과정은 결재 대상 아님으로 보임 — 호출 필요 여부 확인 필요 | GenericServiceImpl.java:L113-117, L144 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통 결정 따름) | 발주 기관 표준프레임워크 적용 의무 확인 필요 |
| Generic 베이스 | 유지(재작성) / 제거 | 미결 | 모든 화면 Controller가 상속 — 공통 결정 필요 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local commons-dbcp | 공통 기준선 참조 | Hikari (spring.datasource.*) | 이 프로그램 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/crse/EdcCrseMapper.xml | MyBatis | EdcCrseMapper | 5 (+selectKey 1) | NVL, SYSDATE, TO_CHAR, `\|\|` 문자열 결합, TO_NUMBER/SUBSTR 채번 | namespace 유지, EgovMap→DTO, 채번 방식 변경 | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/crse/EdcCrseMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (resultType EgovMap) | TB_CPED_CRSE A, TB_COSY_CODE B, TB_COSY_PSN_USER C, 서브쿼리 TB_CPED_PLAN, TB_CPED_RESULT | GenericServiceImpl.list(entity, PageBounds) ← list.do/search.do/popup/*.do | TO_CHAR(UPD_DT,'YYYY-MM-DD'), NVL(MAX(PLAN_ODR),0)+1, NVL(#{srchYy}, TO_CHAR(SYSDATE,'YYYY')), `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | 동적 조건 srchTy(nm/cn), srchUseAt, srchCrseSeCdId. MAX_PLAN_ODR/MAX_RESULT_ODR는 선택 팝업에서 다음 차수로 사용. 페이징 SQL은 OffsetLimitInterceptor(OracleDialect)가 감싸서 생성 | EdcCrseMapper.xml:L5-39 |
| view | select (resultType EdcCrseVO) | TB_CPED_CRSE, TB_COSY_CODE, TB_COSY_PSN_USER, COUNT 서브쿼리(TB_CPED_PLAN, TB_CPED_RESULT) | view.do, modify.do | TO_CHAR | 없음 | EDC_PLAN_CNT/EDC_RESULT_CNT로 삭제 가능 여부 판단 | EdcCrseMapper.xml:L41-61 |
| insert (selectKey) | selectKey BEFORE | TB_CPED_CRSE | insert.do | `'CGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(EDC_CRSE_ID,5))),0)+1)` | 없음 | MAX+1 채번 → 동시 등록 시 PK 중복 위험 (6.4) | EdcCrseMapper.xml:L64-66 |
| insert | insert | TB_CPED_CRSE | insert.do | SYSDATE | 없음 | RGS_USER_ID/UPD_USER_ID = #{suserId} | EdcCrseMapper.xml:L63-72 |
| update | update | TB_CPED_CRSE | update.do | SYSDATE | 없음 | | EdcCrseMapper.xml:L74-84 |
| delete | delete | TB_CPED_CRSE | delete.do | - | 없음 | 물리 삭제 | EdcCrseMapper.xml:L86-89 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk`, `updateSttus` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java). 상속 URL save.do / ajaxSave.do / ajaxDuplChk.do / updateSttus.do / ajaxUpdateSttus.do를 호출하면 MyBatis BindingException이 발생함(Controller에서 삼킨 뒤 실패 메시지). TO-BE에서는 이 URL을 만들지 않음.
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에는 `${}` 사용 없음 (전수 검색 결과 0건).
- **잠재 위험 (확인 필요)**: 목록 화면 컬럼 헤더가 `orderNm="컬럼명"`으로 정렬 컬럼명을 클라이언트에서 그대로 보냄(EdcCrseList.jsp:L59-63, EdcCrsePopupList.jsp:L42-43, blueit/cpms/WebContent/js/common.js:L54-90). 정렬 파라미터 `orderSegment`/`orderExpr`(CommonVO, 요청 바인딩 가능)가 `getSortString()`→`Order.formString()`→PageBounds로 넘어가 페이징 플러그인이 ORDER BY 절에 넣음. 플러그인 클래스(com.tyli.cpms.cosy.util.paginator.OffsetLimitInterceptor)의 소스가 저장소에 없어 이스케이프 여부를 확인할 수 없음. 출처: blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L175-177, L225-241, GenericController.java:L792-806, blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut execution(* com.tyli.cpms..*Impl.*(..)) | EdcCrseServiceImpl의 모든 public 메서드(상속 메서드 포함: list, view, insert, update, delete) | 서비스 클래스에 @Transactional, 조회 메서드는 readOnly=true | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| 어노테이션 | GenericServiceImpl 클래스 레벨 @Transactional | 동일 범위 (AOP와 중복) | 하나로 통일 | GenericServiceImpl.java:L26 |
| 트랜잭션 경계 내 작업 | insert: 첨부파일 저장(fileService.comFile "S") + 결재 ID → mapper.insert → 결재 등록 / delete: 첨부파일 삭제("D") + 결재 삭제 → mapper.delete | 파일 저장(디스크)과 DB가 한 트랜잭션 → 롤백 시 디스크 파일은 남음 | 파일 저장 후 DB 실패 시 파일 정리 로직(보상) 검토 | GenericServiceImpl.java:L110-146 |
| 예외 삼킴 | Controller에서 EgovBizException/Exception catch 후 메시지만 FlashAttribute로 전달 | 서비스 경계에서는 예외가 전파되므로 롤백은 됨 | @RestControllerAdvice로 오류 응답 | GenericController.java:L320-331, L412-420 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 교육과정 ID (EDC_CRSE_ID) | selectKey `'CGI_' \|\| MAX(숫자부)+1` | TB_CPED_CRSE | DB 시퀀스(예: SEQ_CPED_CRSE) 또는 채번 테이블 + 락. 기존 'CGI_n' 형식 유지 (EdcCrseMapper.xml:L64-66) |
| 첨부파일 묶음 ID (UNITY_ID) | unityIdGnrService(EgovIdGnrService) + EgovFileScrty.getEncryptFile | 확인 필요 (context-idgen.xml) | 공통 파일 모듈 결정 따름 (FileServiceImpl.java:L82) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cped/crse/*")` (EdcCrseController.java:L25). 뷰 이름 규칙: `tilessub/cped/crse/EdcCrse{List|View|Regist}` (GenericController.java:L836-854, L906-915), 팝업은 `tilespopup/cped/crse/EdcCrsePopupList`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcCrseController (상속 list) | /cped/crse/list.do | GET/POST | String (뷰) | tilessub/cped/crse/EdcCrseList (model: list, edcCrseVO, ivo) | 메뉴 진입, EdcCrseRegist.jsp:L52(목록 버튼) | GET /api/cped/courses?page&size&srchTy&srchWrd&srchUseAt&srchCrseSeCdId | 변경 | GenericController.java:L143-164 |
| EdcCrseController (상속 search) | /cped/crse/search.do | GET/POST | String (뷰) | 동일 (검색조건 유지, addReference 미호출) | EdcCrseList.jsp:L38, EdcCrseView.jsp:L43 | 위와 동일 | 변경 | GenericController.java:L143-164 |
| EdcCrseController (상속 view) | /cped/crse/view.do | GET/POST | String (뷰) | tilessub/cped/crse/EdcCrseView (model: edcCrseVO, ivo) | EdcCrseList.jsp:L87, 저장 후 리다이렉트 | GET /api/cped/courses/{edcCrseId} (응답에 edcPlanCnt, edcResultCnt 포함) | 변경 | GenericController.java:L203-218 |
| EdcCrseController (상속 regist) | /cped/crse/regist.do | GET/POST | String (뷰) | tilessub/cped/crse/EdcCrseRegist (빈 VO) | EdcCrseList.jsp:L44, EdcCrseView.jsp:L44 | 제거 (React 화면 라우팅) | 제거 | GenericController.java:L228-236 |
| EdcCrseController (상속 modify) | /cped/crse/modify.do | GET/POST | String (뷰) | tilessub/cped/crse/EdcCrseRegist (조회된 VO) | EdcCrseView.jsp:L45 | GET /api/cped/courses/{id} 재사용 | 제거 | GenericController.java:L246-261 |
| EdcCrseController (상속 insert) | /cped/crse/insert.do | POST | ModelAndView (RedirectView) | 성공/실패 → redirect /cped/crse/view.do + FlashAttribute(resultCd, message), 검증 실패 → Regist 뷰 | EdcCrseRegist.jsp:L65 (registFlag=insert, L7-8) | POST /api/cped/courses (multipart 또는 파일 ID 참조) → 201 + id | 변경 | GenericController.java:L308-332 |
| EdcCrseController (상속 update) | /cped/crse/update.do | POST | ModelAndView (RedirectView) | redirect /cped/crse/view.do | EdcCrseRegist.jsp:L65 (registFlag=update) | PUT /api/cped/courses/{id} | 변경 | GenericController.java:L343-367 |
| EdcCrseController (**오버라이드** delete) | /cped/crse/delete.do | POST | ModelAndView (RedirectView) | 사용 중(edcPlanCnt>0 또는 edcResultCnt>0)이면 실패 메시지 + redirect view.do, 아니면 super.delete → redirect list.do | EdcCrseView.jsp:L59 (fn_delete, L49-58에서 화면 측 사전 체크) | DELETE /api/cped/courses/{id} → 사용 중이면 409 CONFLICT | 변경 | EdcCrseController.java:L33-42 |
| EdcCrseController (**추가**) | /cped/crse/popup/list.do | GET/POST | String (뷰) | tilespopup/cped/crse/EdcCrsePopupList (srchUseAt="Y" 강제, srchYy 유지, pageUnit 10, POPUP_TITLE) | EdcPlanRegist.jsp:L94, EdcResultRegist.jsp:L289 (goPopupPost) | GET /api/cped/courses/selectable?yy=&page&size (useAt=Y 고정, maxPlanOdr/maxResultOdr 포함) | 변경 | EdcCrseController.java:L45-67 |
| EdcCrseController (**추가**) | /cped/crse/popup/search.do | GET/POST | String (뷰) | 동일 (addReference 미호출) | EdcCrsePopupList.jsp:L29 | 위와 동일 | 변경 | EdcCrseController.java:L45 |

- 화면 공통 include: `/goPagination.do` (EdcCrseList.jsp:L78, EdcCrsePopupList.jsp:L55), `/file/fileUpload.do` (EdcCrseRegist.jsp:L43), `/file/fileList.do` (EdcCrseView.jsp:L33) — 공통 프로그램 소관.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cped/crse/listAll.do, searchAll.do | 전체 목록(페이징 없음) | | 제거 |
| /cped/crse/save.do, ajaxSave.do | save | XML에 `save` id 없음 → 호출 시 오류 | 제거 |
| /cped/crse/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML에 `updateSttus` id 없음 | 제거 |
| /cped/crse/ajaxDuplChk.do | 중복 체크 | XML에 `duplchk` id 없음 | 제거 |
| /cped/crse/ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 목록/상세 | 동작은 함(jsonView) | 제거 (A의 API로 대체) |
| /cped/crse/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | ajaxDelete는 delete 오버라이드의 사용중 체크를 우회함(부모 ajaxDelete가 service.delete 직접 호출) | 제거. **보안상 즉시 차단 권장** |
| /cped/crse/exceldown.do | 엑셀 | 부모 구현이 비어 있음(GenericController.java:L697-701) | 제거 |
| /cped/crse/exceldownJxls.do, exceldownJsp.do | 엑셀 | VO에 템플릿명 없음, 사용 안 함 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/crse/{동작}.do | /api/cped/courses REST |
| 요청 파라미터 | @ModelAttribute EdcCrseVO (form), @SessionAttributes | JSON @RequestBody DTO (EdcCrseCreateRequest/UpdateRequest), 조회는 Query Param |
| 응답 형식 | Tiles JSP, RedirectView + FlashAttribute(resultCd/message) | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 후 실패 메시지 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit) + pageTotalCnt | page, size, totalCount |
| 날짜·숫자 형식 | UPD_DT 'YYYY-MM-DD' 문자열 (SQL에서 변환) | ISO-8601 또는 기존 문자열 유지 — 프론트와 합의 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 요청 URI 로깅, 메뉴ID 세션 저장, postHandle에서 시스템 로그(SysLogVO) 저장·공통 모델(syear, user 등) 추가, 캐시 헤더 | *.do 전체 | HandlerInterceptor 유지 또는 AOP 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L94-160, L169-215 |
| EgovBindingInitializer / AnnotationCommandMapArgumentResolver | WebBindingInitializer / ArgumentResolver | 바인딩 | 전체 | @InitBinder, Formatter | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L25-32 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 바인딩 금지 필드 없음 → suserId 등 모든 필드 바인딩 허용 | 이 Controller | DTO로 바인딩 대상 제한 | EdcCrseController.java:L69-74 |
| @ModelAttribute command() | Model | 매 요청 빈 VO 생성 | 전체 | 제거 | GenericController.java:L101-113 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP (/WEB-INF/jsp/cocm/error/error.jsp) | @RestControllerAdvice + 공통 오류 응답 (dispatcher-servlet.xml:L79, web.xml:L115-131) |
| Controller 내 try/catch 삼킴 | EgovBizException/Exception → StringUtil.exceptionMsg 로그 후 계속 (목록이 빈 채로 정상 응답) | 예외를 전파하고 공통 처리, 로그는 SLF4J (EdcCrseController.java:L59-63) |
| 사용 중 삭제 차단 | FlashAttribute FAILURE + edccrse.msg.crseUse | 업무 예외(409) + 메시지 코드 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부파일 업로드 | Regist 화면에 `/file/fileUpload.do` import (pfileUnityId=${edcCrseVO.unityId}), 저장 시 GenericServiceImpl.insert/update → fileService.comFile(request, entity, "S")가 fileVriablNm 파라미터로 VO의 unityId getter/setter를 리플렉션 호출 | 공통 파일 모듈 설정 따름 (확인 필요) | 공통 파일 업로드 API로 선업로드 후 unityId만 전달, 또는 multipart 수신 (EdcCrseRegist.jsp:L43, FileServiceImpl.java:L56-128) |
| 첨부파일 조회 | View 화면에 `/file/fileList.do` import | - | GET /api/files?unityId= (공통) (EdcCrseView.jsp:L33) |
| 첨부파일 삭제 | delete 시 fileService.comFile(..., "D") | fileNoDelAt 파라미터로 물리삭제 여부 | 공통 파일 삭제 API 연계 (GenericServiceImpl.java:L143) |
| 엑셀 다운로드 | 해당 없음 — exceldown.do 상속되지만 구현 비어 있음, 화면 호출 없음 | - | 제공하지 않음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 시스템 공통 결정 따름 |
| 인증 전달 방식 | 세션 쿠키 유지 또는 JWT (8장 공통) |
| CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes(EdcCrseVO) 제거 — 삭제 시 세션 VO의 edcPlanCnt/edcResultCnt 대신 DB 재조회 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security(Spring Security) 세션, LoginVO | Spring Security 7 세션 또는 JWT (공통) | blueit/cpms/src/main/resources/spring/context-security.xml:L28-99 |
| URL 권한 | DB 기반: TB_COSY_RSC(RSC_PTTRN) + TB_COSY_MENU/AUTH_MENU/AUTH_MENU_RSC, regex 매칭. /cped/crse/* 리소스 등록 여부와 권한(관리부서) 데이터는 DB 확인 필요 | AuthorizationManager로 DB 권한 로딩, /api/cped/courses/** 매핑 데이터 신규 등록 | context-security.xml:L93, L102-136 |
| 세션 사용자 조회 | VO 생성 시 CommonVO.suserId = CommonUtil.getUserId() → EgovUserDetailsHelper.getAuthenticatedUser()의 LoginVO.userId. SQL에서 #{suserId}로 RGS_USER_ID/UPD_USER_ID 저장 | 서버에서 SecurityContextHolder의 사용자 ID를 서비스 계층에서 설정 | CommonVO.java:L126, CommonUtil.java:L37-44, EdcCrseMapper.xml:L70, L82 |
| **사용자 ID 위조 가능성** | CommonVO.setSuserId가 public이고 @InitBinder 금지 필드가 비어 있음 → 요청 파라미터 `suserId`로 등록자/수정자 ID를 바꿀 수 있음 (확인 필요: AnnotationCommandMapArgumentResolver 바인딩 순서) | DTO에 suserId 필드를 두지 않고 서버에서만 주입 | CommonVO.java:L581-583, EdcCrseController.java:L69-74 |
| 데이터 권한 | 없음 (권한 있는 사용자는 모든 교육과정 조회·수정·삭제) | 동일 (요건 확인 필요) | EdcCrseMapper.xml 전체 |
| 비밀번호 | hash="plaintext" (시스템 공통 이슈) | 공통 문서 참조 | context-security.xml:L94 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: EdcCrseMapper.xml `${}` 0건. 정렬 파라미터(orderSegment/orderExpr) 경로는 확인 필요 (6.2)
- [ ] XSS: 입력은 HTMLTagFilter 치환, 출력은 JSP `<c:out>`. TO-BE에서는 React 출력 이스케이프로 책임 이동
- [ ] CSRF: 현재 GET/POST 모두 상태 변경 URL 허용(@RequestMapping 메서드 미지정) → TO-BE에서 HTTP 메서드 제한
- [ ] 사용 중 삭제 우회: ajaxDelete.do가 delete 오버라이드를 거치지 않음 (7.1 B) → TO-BE 삭제 API에서 DB 재조회 체크
- [ ] 등록자 ID 위조(suserId 바인딩) (8.1)
- [ ] 파일 업로드 경로·확장자 검증은 공통 파일 모듈에서 확인
- [ ] 오류 응답에 스택트레이스 노출 여부 (StringUtil.getExceptionMsg가 메시지에 예외 문구 일부를 붙임, GenericController.java:L971-982)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cped/crse 패키지에 @Scheduled, Quartz, JobLauncher 사용 없음 (검색 결과 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cped/crse/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | HttpURLConnection/RestTemplate/메일 등 사용 없음 (검색 결과 0건) | - | - | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg(this.getClass(), e) (EdcCrseController.java:L60, L62) | SLF4J Logger, 공통 예외 처리에서 로깅 |
| 접속·감사 로그 | CustomInterceptor.postHandle이 URL 접미어(list/view/insert 등)별 처리코드로 SysLogVO 저장 | 감사 로그 AOP 또는 Interceptor 이관 (CustomInterceptor.java:L127-160) |
| 개인정보 접속기록 | 해당 없음 (교육과정은 개인정보 아님) | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR, 수동 배포 (공통 기준선) | 시스템 공통 문서 따름 | 이 프로그램 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 교육과정 목록 API 응답 시간 | AS-IS 이하 (목록 SQL에 행마다 서브쿼리 2개 — 데이터량 확인 필요) | API 비교·부하 테스트 |
| NF-002 | 정합성 | 동시 등록 시 EDC_CRSE_ID 중복 없음 | 중복 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcCrseService (등록·수정·삭제, 사용중 삭제 차단), Mapper(@MybatisTest) | 주요 분기 100% |
| API 비교 테스트 | list/search/view/popup 목록 결과를 AS-IS와 비교 (MAX_PLAN_ODR/MAX_RESULT_ODR 포함) | 데이터 일치 |
| SQL 결과 비교 | 5개 SQL 결과 건수·값 비교 | 100% 일치 |
| 통합 테스트 | React 교육과정 화면 + 교육계획/결과의 과정 선택 팝업 | 시나리오 통과 |
| 보안 점검 | 8.2 체크리스트 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcCrseController의 GenericController 상속을 제거하고, 화면에서 쓰는 기능(목록·상세·등록·수정·삭제·선택 팝업 목록)만 명시적 REST 엔드포인트로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcCrseServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고, 첨부파일 처리는 공통 파일 서비스 조합으로 호출한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | egovMessageSource 사용(edccrse.msg.crseUse, edccrse.info)을 Spring MessageSource로 바꾸고 메시지 키를 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외로 대체하고 Controller의 예외 삼킴(try/catch 후 빈 목록 반환)을 없앤다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | egovframework @Mapper·EgovMap 의존을 MyBatis 표준 @Mapper와 목록 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-005 | |
| REQ-DAT-001 | EdcCrseMapper.xml의 SQL 5개(list, view, insert, update, delete)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 교육과정 목록은 조회 연도(srchYy, 없으면 현재 연도) 기준 다음 계획 차수·결과 차수(MAX+1)를 함께 반환한다 | 6.2 (list L17-18) | TC-DAT-002 | |
| REQ-DAT-003 | EDC_CRSE_ID 채번을 MAX+1 selectKey에서 동시성이 보장되는 방식(시퀀스 등)으로 바꾸고 'CGI_n' 형식을 유지한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | mybatis-paginator(PageBounds, OracleDialect) 페이징을 TO-BE 페이징 방식으로 바꾸고 총 건수·페이지 결과가 같아야 한다 | 5.1, 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 등록·수정·삭제는 첨부파일 처리와 함께 하나의 트랜잭션으로 처리하고, 예외 시 DB를 롤백한다 | 6.3 | TC-DAT-005 | |
| REQ-WEB-001 | 교육과정 목록 API(GET /api/cped/courses)는 검색유형(nm/cn)·검색어·사용여부·과정구분 조건과 페이징을 지원한다 | 7.1 list/search | TC-WEB-001 | |
| REQ-WEB-002 | 교육과정 상세 API는 과정 정보와 사용 건수(edcPlanCnt, edcResultCnt)를 반환한다 | 7.1 view | TC-WEB-002 | |
| REQ-WEB-003 | 교육과정 등록 API는 저장 후 생성된 ID를 반환하고 RGS/UPD 사용자·일시를 서버에서 설정한다 | 7.1 insert | TC-WEB-003 | |
| REQ-WEB-004 | 교육과정 수정 API를 제공한다 | 7.1 update | TC-WEB-004 | |
| REQ-WEB-005 | 교육과정 삭제 API는 교육계획 또는 교육결과에서 사용 중이면 DB를 다시 조회해 409와 "사용중인 교육과정입니다." 메시지를 반환한다 | 7.1 delete 오버라이드 | TC-WEB-005 | |
| REQ-WEB-006 | 교육계획·교육결과 화면용 교육과정 선택 목록 API를 제공한다 (사용여부 Y 고정, 연도 파라미터, 페이지 크기 10 기본) | 7.1 popup/list, popup/search | TC-WEB-006 | |
| REQ-WEB-007 | 상속으로 생긴 미사용 URL(save, listAll, ajax*, updateSttus, ajaxDuplChk, exceldown*)은 TO-BE에 만들지 않는다 | 7.1 (B) | TC-WEB-007 | |
| REQ-WEB-008 | commons-validator 규칙(crseNm 필수·maxByte, crseSeCdId 필수, useAt 필수, crseCn maxByte)을 Bean Validation으로 옮긴다 | 5.1, validator/cped/crse/EdcCrse.xml:L8-23 | TC-WEB-008 | |
| REQ-WEB-009 | 첨부파일(UNITY_ID) 업로드·조회·삭제를 공통 파일 API와 연계한다 | 7.5 | TC-WEB-009 | |
| REQ-SEC-001 | 등록자/수정자 ID는 요청 값이 아닌 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | /api/cped/courses/** 권한을 기존 메뉴(CPW_070101) 권한과 같게 매핑한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 상태 변경 API는 POST/PUT/DELETE로만 허용하고 @SessionAttributes 세션 상태를 쓰지 않는다 | 7.6, 8.2 | TC-SEC-004 | |
| REQ-LOG-001 | 시스템 접속 로그(CustomInterceptor의 SysLog)를 TO-BE API 호출에도 같은 처리코드로 남긴다 | 7.3, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | MAX+1 채번으로 동시 등록 시 PK 충돌 | 중 | 하 | 시퀀스 전환 (REQ-DAT-003) | |
| RSK-002 | 교육계획·교육결과 화면이 과정 선택 팝업에 의존 → API 미제공 시 두 화면 등록 불가 | 상 | 중 | 3개 프로그램 동시 전환 일정 | |
| RSK-003 | 세션 VO 기반 사용중 체크를 그대로 옮기면 삭제 검증 누락 | 중 | 중 | DB 재조회 (REQ-WEB-005) | |
| RSK-004 | 페이징 플러그인 소스 부재로 정렬·페이징 SQL 동작 재현이 어려움 | 중 | 중 | AS-IS SQL 로그로 비교 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | GenericServiceImpl이 호출하는 결재(sanctnService) 로직이 교육과정에 필요한지 | 5.2 | 업무 담당 | | 미결 | |
| 3 | /cped/crse/* 리소스·권한 DB 데이터(TB_COSY_RSC, TB_COSY_AUTH_MENU_RSC) | 8.1 | 운영팀 | | 미결 | |
| 4 | OffsetLimitInterceptor/OracleDialect 소스(jar) 위치와 ORDER BY 처리 방식 | 6.2 | 개발팀 | | 미결 | |
| 5 | suserId 요청 바인딩이 실제로 세션 값을 덮어쓰는지 (AnnotationCommandMapArgumentResolver 동작) | 8.1 | 개발팀 | | 미결 | |
| 6 | 라이브러리 버전(WEB-INF/lib 저장소 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| EdcCrseController extends GenericController | EdcCrseRestController (@RestController, /api/cped/courses) |
| EdcCrseServiceImpl extends GenericServiceImpl(EgovAbstractServiceImpl) | EdcCrseService (@Service, @Transactional) |
| EdcCrseMapper (egov @Mapper, GenericMapper) | EdcCrseMapper (@org.apache.ibatis.annotations.Mapper) |
| EdcCrseVO extends CommonVO (검색·페이징·세션사용자 혼재) | 요청 DTO / 응답 DTO / 검색조건 DTO 분리 |
| resultType EgovMap | 목록 DTO |
| PageBounds/PageList | 페이징 DTO |
| Tiles 뷰 (tilessub/cped/crse/*, tilespopup/cped/crse/EdcCrsePopupList) | 제거 (React) |
| RedirectView + FlashAttribute | JSON 응답 |
| validator/cped/crse/EdcCrse.xml | Bean Validation 어노테이션 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper 확인
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접, 파일) 확인
- [x] PageBounds, EgovBizException, BaseException 확인
- [x] import javax.servlet (Controller L5)
- [x] `${` 검색: EdcCrseMapper.xml 0건
- [x] Oracle 종속 함수: NVL, SYSDATE, TO_CHAR, TO_NUMBER, SUBSTR, `||`
- [x] 뷰 반환 Controller: list/view/regist/modify/popupList
- [x] 배치·연계 키워드: 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 교육과정 DTO·Mapper(XML 이관, EgovMap 제거, 채번 변경) 작성
2. EdcCrseService 작성 (첨부파일 공통 서비스 연계, 사용중 삭제 체크)
3. REST Controller 작성 (목록·상세·등록·수정·삭제·선택목록)
4. 교육계획·교육결과 화면 팝업과 연동 테스트
5. AS-IS 결과 비교 테스트
