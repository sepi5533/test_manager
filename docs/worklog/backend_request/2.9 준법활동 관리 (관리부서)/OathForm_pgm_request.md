# [OathForm] 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 85 | CPW_070501 | 준법활동 관리(관리부서) > 서약서 관리 > 서약서 양식 관리 | /cobz/oathform/list.do | 첨부파일 | 진입: OathFormController / OathFormService └ OathFormServiceImpl / OathFormMapper, OathFormItemMapper + OathFormItemService └ OathFormItemServiceImpl / OathFormItemMapper |
| (외부) | CPW_070502 | 서약서 관리 > 서약서 계획 관리 (등록/상세 화면) | /cobz/oathform/popup/list.do, /cobz/oathform/preview.do | - | OathPlanRegist.jsp, OathPlanView.jsp 에서 본 Controller 호출 (OathPlan_pgm_request.md 참조) |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L143, 외부 호출 blueit/cpms/WebContent/WEB-INF/jsp/cobz/oath/OathPlanRegist.jsp:L257, L311, blueit/cpms/WebContent/WEB-INF/jsp/cobz/oath/OathPlanView.jsp:L176

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (구분: ENV, LIB, CFG, EGV, DAT, WEB, SEC, BAT, INT, LOG, BLD, NF). 본 문서 ID는 프로그램 접두 없이 문서 내 고유 |
| 출처 | `blueit/cpms/상대경로:L라인` 형식. 추측은 "확인 필요"로 표기 |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수) · 중(오픈 전) · 하(오픈 후) |
| 난이도 | 상(설계 변경) · 중(코드 수정 다수) · 하(설정·치환) |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 서약서 관리 > 서약서 양식 관리 (CPW_070501) / 프로그램: OathFormController, OathFormService(Impl), OathFormItemService(Impl), OathFormMapper, OathFormItemMapper |
| AS-IS 프레임워크 | eGovFrame 2.x~3.x 계열 (egovframework.rte.*, Spring 3.2 XML 스키마), Java 1.8, Servlet 3.1 |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 LTS (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(OathFormList/View/Regist/PopupList/Preview.jsp)는 React로 별도 전환. 본 문서는 백엔드 API 기준 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | OathFormController(+GenericController 상속 URL 중 실사용분), OathFormServiceImpl, OathFormItemServiceImpl, OathFormMapper/OathFormItemMapper(Java+XML), OathFormVO/OathFormItemVO, 검증규칙 validator/cobz/oath/OathForm.xml |
| 제외 범위 | 공통 첨부파일(FileService/FileController), 공통 결재(SanctnService), 공통 메시지·보안 설정(별도 공통 문서). 서약서 제출(OathPrstn*)은 별도 프로그램 |
| 전환 원칙 | 업무 로직(양식+항목+이력 관리) 유지, GenericController/GenericServiceImpl 상속 제거, REST API + DTO로 전환 |
| 전제 조건 | DB 스키마 변경 없음 (TB_COBZ_OATH_FORM, _HIST, _ITEM, _ITEM_HIST 그대로 사용) |
| 제약 사항 | 계획(OathPlan)이 양식 이력(FORM_ID+HIST_BGNDT)을 참조하므로 이력 키 생성 규칙(YYYYMMDDHH24MISS) 유지 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 시스템 |
| TO-BE | 전환 후 Spring Boot 기반 시스템 |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 양식(Form) | 서약서 양식 (TB_COBZ_OATH_FORM). 수신/머리말/맺음말/관련근거/첨부여부 |
| 항목(Item) | 양식 내 서약 항목과 확인문구 (TB_COBZ_OATH_FORM_ITEM) |
| 이력(Hist) | 양식·항목 변경 시 HIST_BGNDT~HIST_ENDDT 구간으로 보관하는 이력 테이블. 현재본은 HIST_ENDDT='99991231235959' |

---

## 2. AS-IS 시스템 현황 (공통 기준선 요약)

### 2.1 기술 스택 비교

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 XML | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | 본 프로그램 javax 사용: OathFormController.java:L5-6, OathFormServiceImpl.java:L3-4 |
| WAS | Tomcat 8.5(facet)/9.0(classpath) | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | pom.xml 없음 (Eclipse 동적 웹 프로젝트) | Maven 3.9+ / Gradle 8+ | 변경 | WEB-INF/lib 미보유 → 라이브러리 버전 확인 필요 |
| 퍼시스턴스 | MyBatis + eGov MapperConfigurer + mybatis-paginator(PageBounds) | mybatis-spring-boot-starter, @Mapper | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L6-16 |
| 커넥션 풀 | JNDI(prod/dev) / commons-dbcp(local) | HikariCP | 대체 | context-datasource.xml |
| 보안 | Spring Security 3.2 + egov-security(XML) | Spring Security 7 Java Config | 변경 | context-security.xml:L28-130 |
| 뷰 | JSP + Tiles3 + jsonView | 제거 (REST + React) | 제거 | dispatcher-servlet.xml:L96, L118 |
| DB | Oracle | 동일 | 유지 | mapper 경로 oracle/ |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (cpms) |
| 서버 구성 | 확인 필요 |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + @SessionAttributes(types=OathFormVO.class) 사용 (OathFormController.java:L25), session-timeout 60 (web.xml:L149) |
| 시스템 구성도 | (해당 문서 범위 외) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.oath (OathForm*) | 서약서 양식 관리 | 9 (Controller 1, Service 2, ServiceImpl 2, Mapper 2, VO 2) | 본 문서 대상 |
| com.tyli.cpms.cosy.generic | 공통 베이스 (GenericController/ServiceImpl/Mapper) | 8 | 공통 문서 |

### 2.4 소스 규모 (본 프로그램)

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 9 | OathFormController(111줄), OathFormService(7), OathFormServiceImpl(69), OathFormMapper(14), OathFormItemService(13), OathFormItemServiceImpl(22), OathFormItemMapper(17), OathFormVO(117), OathFormItemVO(128) |
| Controller 수 / URL 수 | 1 / 실사용 12 (상속 포함 노출 26) | 7.1 참조 |
| SQL Mapper XML 파일 / SQL 문 수 | 2 / 11 (+selectKey 2) | OathFormMapper.xml 7, OathFormItemMapper.xml 4 |
| Spring 설정 XML 수 | 0 (공통 사용) | |
| JSP 수 | 5 | OathFormList, OathFormView, OathFormRegist, OathFormPopupList, OathFormPreview |
| 배치 Job 수 | 0 | |
| 검증 규칙 | 1 | blueit/cpms/src/main/resources/validator/cobz/oath/OathForm.xml |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (본 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 확인 필요 | BaseException, EgovBizException, @Mapper, EgovMap | 자체 예외 / org.apache.ibatis.annotations.Mapper / DTO | Boot 관리 | 대체 | OathFormController.java:L20-21, OathFormMapper.java:L5-6 |
| 2 | com.github.miemiedev:mybatis-paginator | 확인 필요 | PageBounds/PageList 페이징 | PageHelper 또는 자체 offset/limit | 최신 | 대체 | GenericController.java:L25-27, L775-828 |
| 3 | org.springmodules validation commons | 확인 필요 | beanValidator(OathForm.xml) | Bean Validation(jakarta.validation) | Boot 관리 | 대체 | GenericController.java:L997-1012 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| springmodules-validation | 확인 필요 | 프로젝트 종료, Jakarta 미지원 | Bean Validation | context-validator.xml:L18-23 |
| commons-fileupload(CommonsMultipartResolver) | 확인 필요 | Spring 6+ 제거 | StandardServletMultipartResolver | context-common.xml:L70-75 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| OffsetLimitInterceptor / OracleDialect (com.tyli.cpms.cosy.util.paginator) | 사내 추정 | 페이징 SQL 생성 | N (src·build 모두 없음) | 확인 필요 | 원본 jar 확보 필요. 출처: blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

---

## 4. 설정 분석 (공통 기준선, 본 프로그램 관련분)

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | utf-8, *.do | server.servlet.encoding | web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환(*.do) | 양식 본문(머리말/맺음말) 저장값 영향 확인 후 대체 | web.xml:L51 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |
| Servlet | DispatcherServlet | - | *.do | REST URL 정책 결정 | web.xml:L81 |
| 기타 | error-page, session-timeout | - | error.jsp, 60분 | @RestControllerAdvice, server.servlet.session.timeout | web.xml:L115-131, L149 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | OathFormServiceImpl 전 메서드 트랜잭션 | @Transactional 명시 | 변경 | context-transaction.xml:L24-27, L37-38 |
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | Mapper 스캔 | @MapperScan + mybatis.* | 변경 | context-mapper.xml:L6-16 |
| sql-mapper-config.xml | mapUnderscoreToCamelCase, EgovMap alias, OffsetLimitInterceptor | 결과 매핑·페이징 | mybatis.configuration.*, 페이징 플러그인 교체 | 변경 | sql-mapper-config.xml:L7, L11, L16-19 |
| context-validator.xml | beanValidator, validator/**/*.xml | OathForm.xml 검증 | Bean Validation | 대체 | context-validator.xml:L11-23 |
| dispatcher-servlet.xml | EgovRequestMappingHandlerAdapter, Tiles, jsonView, SimpleMappingExceptionResolver | MVC | WebMvcConfigurer, @RestControllerAdvice | 변경 | dispatcher-servlet.xml:L25-32, L79, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.DbType | oracle (추정) | mapper 경로 | application.yml | context-mapper.xml:L10 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | Spring profile prod/dev(JNDI)/local(dbcp) | application-{profile}.yml |

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<OathFormVO, OathFormService> (사내 베이스, 내부에서 EgovMessageSource/EgovPropertyService/BaseException 사용) | 상속 | OathFormController.java:L26, 생성자 L31-33 (`super(..., "/cobz/oath/", "OathForm")`) | list/search/view/regist/modify/insert/update/delete/ajaxList 등 26개 URL 자동 제공, Tiles 뷰명 생성(viewMapper) | 상속 제거, `@RestController` + 명시적 엔드포인트로 재작성 | 중 |
| GenericServiceImpl<OathFormVO, OathFormMapper> → extends EgovAbstractServiceImpl | 상속 | OathFormServiceImpl.java:L13, OathFormItemServiceImpl.java:L12 / GenericServiceImpl.java:L27 | list/view/insert/update 공통 처리 + 첨부(fileService.comFile)·결재(sanctnService) 자동 호출 | 상속 제거. 본 프로그램은 결재 미사용, 첨부 미사용(7.5) → 순수 서비스로 작성 | 중 |
| GenericMapper<OathFormVO> | 상속 | OathFormMapper.java:L9, OathFormItemMapper.java:L11 | list/view/insert/update/delete 시그니처 | 필요한 메서드만 선언한 Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.@Mapper | 어노테이션 | OathFormMapper.java:L6,L8 / OathFormItemMapper.java:L8,L10 | MapperConfigurer 스캔 대상 | org.apache.ibatis.annotations.Mapper | 하 |
| BaseException / EgovBizException | throws / catch | OathFormController.java:L20-21, L51, L69, L88 / Service 전 메서드 throws | 예외 후 로그만 남기고 삼킴(StringUtil.exceptionMsg) | 업무 예외 + @RestControllerAdvice, 삼킴 제거 | 중 |
| EgovMessageSource (egovMessageSource) | 상속 필드 사용 | OathFormController.java:L57(`oath.form.info`), L74(`oath.form.formPreview`), GenericController.java:L276~(common.msg.*) | 팝업 제목, 저장/삭제 결과 메시지 | Spring MessageSource, 메시지 키 유지 | 하 |
| EgovMap (resultType) | XML 결과 타입 | OathFormMapper.xml:L41, OathFormItemMapper.xml:L4 | list 결과 맵 | 응답 DTO(record) | 중 |
| PageBounds / PageList (mybatis-paginator) | 사용 | OathFormController.java:L47 (`getPageBounds(entity, GenericCode.DEFAULT_PAGEUNIT)`), GenericController.java:L154-155, L775-828 | 페이징·총건수 | Pageable 또는 page/size DTO + count 쿼리 | 중 |
| ComDefaultBeanValidator (commons-validator) | 상속 필드 사용 | GenericController.java:L46-47, L997-1012 / validator/cobz/oath/OathForm.xml:L8-52 | kndCdId·formSj·useAt 필수, maxByte | Bean Validation(@NotBlank, @Size(바이트 검증은 커스텀)) | 중 |
| EgovIdGnrService | 미사용 | - | FORM_ID는 selectKey MAX+1로 채번 (6.4) | - | - |
| EgovUserDetailsHelper | 간접 사용 | CommonVO.java:L126 `suserId = CommonUtil.getUserId()` → CommonUtil.java:L37-44 | 등록/수정자 ID | SecurityContextHolder 기반 유틸 (8장) | 중 |
| PaginationInfo | 미사용 | - | - | - | - |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y(사내) | insert/update 시 GenericServiceImpl이 comFile 호출(요청에 fileVriablNm 없으면 무동작). Preview에서 /file/fileUpload.do import | 본 양식은 첨부 "여부(ATCH_AT)" 플래그만 관리 → 파일 API 연동 불필요 | GenericServiceImpl.java:L112, L125 / FileServiceImpl.java:L56-62 / OathFormPreview.jsp:L75 |
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | GenericServiceImpl이 getSanctnId/comSanctn 호출(요청에 sanctnVriablNm 없으면 무동작) | 본 프로그램 결재 없음 → 호출 제거 | GenericServiceImpl.java:L113, L117 / SanctnServiceImpl.java:L73-76, L104-109 |
| 공통코드 | TB_COSY_CODE (종류코드 KND_CD_ID) | - | 목록 조인 | 공통코드 API | OathFormMapper.xml:L28-29 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정 따름) | 공통 문서 |
| GenericController 계승 여부 | 공통 추상 REST 컨트롤러 신설 / 프로그램별 명시 구현 | 명시 구현 권장 | 상속만으로 미사용 URL 14개가 노출되고 일부는 런타임 오류(7.1) |

---

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | JNDI(prod/dev) / dbcp(local) | WAS 관리 | Hikari | 공통 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cobz/oath/OathFormMapper.xml | MyBatis | OathFormMapper | 7 (+selectKey 1) | NVL, TO_CHAR, TO_NUMBER/SUBSTR, SYSDATE, `\|\|` 연결 | 유지(Oracle) + 채번 방식 개선 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/OathFormMapper.xml |
| sqlmap/mappers/oracle/cobz/oath/OathFormItemMapper.xml | MyBatis | OathFormItemMapper | 4 (+selectKey 1) | - (selectKey MAX) | 유지 | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/OathFormItemMapper.xml |

SQL id별 상세 (출처 경로 접두: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/)

| Mapper | SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| OathFormMapper | formColumns | sql 조각 | TB_COBZ_OATH_FORM_HIST A, TB_COSY_CODE, TB_COBZ_OATH_FORM_HIST D(자기조인), TB_COSY_PSN_USER, TB_COBZ_OATH_FORM_ITEM | list, view | TO_CHAR L20, NVL L23 | **결함 의심**: `TO_CHAR(A.UPD_DT,'YYYY-MM-MM')` (일자 대신 월 2회). A와 D가 동일 키 자기조인(불필요) | OathFormMapper.xml:L4-39, L20 |
| OathFormMapper | list | select(EgovMap) | 위 + 현재본 조건 | GenericController.list/ajaxList, OathFormController.popupList | `\|\|` LIKE L56-60 | srchPage=planPopup 이면 USE_AT='Y' (L45-47). 검색유형 sj/recptn/prface/cnclsn/relateBasis | OathFormMapper.xml:L41-65 |
| OathFormMapper | view | select(OathFormVO) | 위 | view/modify/preview | - | srchPage='hist'면 HIST_BGNDT 지정 이력본 조회 (L73-75) | OathFormMapper.xml:L67-76 |
| OathFormMapper | insert | insert + selectKey | TB_COBZ_OATH_FORM | OathFormServiceImpl.insert → super.insert | selectKey `'FI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(FORM_ID,4))),0)+1)` L80, NVL·SYSDATE L86 | MAX+1 채번(동시성 위험, 6.4) | OathFormMapper.xml:L78-88 |
| OathFormMapper | update | update | TB_COBZ_OATH_FORM | OathFormServiceImpl.update → super.update | SYSDATE L100 | | OathFormMapper.xml:L90-103 |
| OathFormMapper | delete | delete | TB_COBZ_OATH_FORM | OathFormServiceImpl.delete | - | 이력은 삭제하지 않고 종료 처리 | OathFormMapper.xml:L105-108 |
| OathFormMapper | insertHist | insert-select | TB_COBZ_OATH_FORM_HIST ← TB_COBZ_OATH_FORM | insert, update | TO_CHAR(SYSDATE,'YYYYMMDDHH24MISS') L115 | HIST_BGNDT를 초 단위 문자열로 생성 → PK(FORM_ID,HIST_BGNDT) 같은 초 재저장 시 충돌 가능 | OathFormMapper.xml:L111-118 |
| OathFormMapper | updateHist | update | TB_COBZ_OATH_FORM_HIST | update, delete | TO_CHAR(SYSDATE,...) L122 | 현재본(99991231235959) 종료 | OathFormMapper.xml:L120-124 |
| OathFormItemMapper | list | select(EgovMap) | TB_COBZ_OATH_FORM_ITEM 또는 _ITEM_HIST | OathFormItemServiceImpl.list ← Controller.addViewReference/preview | - | srchPage='hist'면 이력 테이블(L15-19). **Java 시그니처는 List<OathFormVO>지만 XML은 EgovMap 반환**(OathFormItemMapper.java:L13) → 타입 불일치 | OathFormItemMapper.xml:L4-21 |
| OathFormItemMapper | insert | insert | TB_COBZ_OATH_FORM_ITEM | OathFormServiceImpl.insertFormItem | - | 항목 루프 단건 insert | OathFormItemMapper.xml:L23-29 |
| OathFormItemMapper | delete | delete | TB_COBZ_OATH_FORM_ITEM | update, delete | - | FORM_ID 전체 삭제 후 재입력 방식 | OathFormItemMapper.xml:L31-34 |
| OathFormItemMapper | insertHist | insert + selectKey | TB_COBZ_OATH_FORM_ITEM_HIST | insertFormItem | selectKey `MAX(HIST_BGNDT)` from FORM_HIST L38-42 | 직전 insertHist가 같은 트랜잭션에서 수행되어야 올바른 이력키 획득 | OathFormItemMapper.xml:L37-48 |

${} 사용 위치 (SQL Injection 위험)

| 위치 | 내용 | 위험도 |
|---|---|---|
| OathFormMapper.xml, OathFormItemMapper.xml | `${` 사용 없음 (전수 검색 결과 0건) | - |
| 동적 ORDER BY (간접) | GenericServiceImpl.list(T)가 CommonVO.getSortString()(요청 파라미터 orderSegment/orderExpr를 문자열 결합, CommonVO.java:L175-177, L225-240)으로 PageBounds Order 생성 → OffsetLimitInterceptor가 ORDER BY 생성. 인터셉터 소스 미보유로 이스케이프 여부 **확인 필요**. 본 프로그램 경로: OathFormItemServiceImpl은 list 오버라이드로 정렬 미사용(OathFormItemServiceImpl.java:L18-20), Controller.list/ajaxList는 getPageBounds(sortString 포함) 사용(GenericController.java:L792-806) | 중(확인 필요) |

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` + GenericServiceImpl 클래스 @Transactional | OathFormServiceImpl, OathFormItemServiceImpl 전 메서드 | 서비스 클래스에 @Transactional, 조회 메서드 readOnly=true | context-transaction.xml:L24-27, L37-38 / GenericServiceImpl.java:L26 |
| 다중 Mapper 묶음 저장 (insert) | OathFormServiceImpl.insert: OathFormMapper.insert → insertHist → (항목 루프) OathFormItemMapper.insert + insertHist | 한 트랜잭션(REQUIRED) | 단일 @Transactional 유지 필수. 항목은 배치 insert(foreach) 검토 | OathFormServiceImpl.java:L23-30, L55-68 |
| 다중 Mapper 묶음 저장 (update) | super.update → updateHist → insertHist → 항목 전체 delete → 재입력+이력 | 한 트랜잭션 | 동일. updateHist/insertHist 같은 초 충돌 시 전체 롤백됨 | OathFormServiceImpl.java:L32-43 |
| 다중 Mapper 묶음 삭제 | mapper.delete → updateHist → 항목 delete (super.delete 미호출 → 첨부/결재 처리 없음) | 한 트랜잭션 | 동일 | OathFormServiceImpl.java:L45-52 |
| 예외 전파 | Controller가 EgovBizException/Exception을 잡아 메시지만 반환 (GenericController.java:L320-328, L355-363, L412-420). Service 내부 예외는 AOP로 롤백 후 Controller에서 삼킴 | - | @RestControllerAdvice로 실패 응답 표준화 | |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 양식 ID(FORM_ID) | selectKey `'FI_' \|\| (MAX(TO_NUMBER(SUBSTR(FORM_ID,4)))+1)` (TB_COBZ_OATH_FORM_HIST 기준) | TB_COBZ_OATH_FORM_HIST (OathFormMapper.xml:L79-82) | DB 시퀀스 또는 채번 테이블(TB_COCM_IDGEN) 기반 서비스로 교체. 동시 등록 시 PK 중복 위험 해소 |
| 이력 시작일시(HIST_BGNDT) | TO_CHAR(SYSDATE,'YYYYMMDDHH24MISS') | TB_COBZ_OATH_FORM_HIST (L115) | 형식 유지(계획이 참조). 같은 초 충돌 대응(재시도 또는 밀리초 확장 여부 결정) |
| 항목 순번(ITEM_SN) | 화면에서 idx+1 로 세팅 후 전송 | OathFormRegist.jsp:L157-158 | 서버에서 순번 재부여 |

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

공통: `@RequestMapping("/cobz/oathform/*")`, `@SessionAttributes(types=OathFormVO.class)` (OathFormController.java:L23-25). Tiles 뷰 문자열은 `tilessub/cobz/oath//OathForm{List|View|Regist}` (GenericController.java:L836-843, L906-915) → WEB-INF/jsp/cobz/oath/OathForm*.jsp.

(가) 화면에서 실제 호출되는 URL

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| OathFormController(상속) | /cobz/oathform/list.do | GET/POST | String(뷰) | OathFormList.jsp, model: list, oathFormVO(pageTotalCnt) | 메뉴 진입, OathFormRegist.jsp:L120 | GET /api/oath/forms?page&size&kndCdId&srchUseAt&srchTy&srchWrd | 변경 | GenericController.java:L143-164 |
| OathFormController(상속) | /cobz/oathform/search.do | GET/POST | String(뷰) | 동일(검색조건 유지) | OathFormList.jsp:L44, OathFormView.jsp:L80 | (list와 통합) | 변경 | GenericController.java:L143 |
| OathFormController(오버라이드) | /cobz/oathform/view.do | GET/POST | String(뷰) | OathFormView.jsp, model: oathFormVO, ilist(항목) | OathFormList.jsp:L100 | GET /api/oath/forms/{formId} (항목 포함) | 변경 | OathFormController.java:L78-94, L96-102 |
| OathFormController(상속) | /cobz/oathform/regist.do | GET/POST | String(뷰) | OathFormRegist.jsp (빈 VO) | OathFormList.jsp:L51, OathFormView.jsp:L81 | 제거 (React 화면 처리) | 제거 | GenericController.java:L228-236 |
| OathFormController(상속) | /cobz/oathform/modify.do | GET/POST | String(뷰) | OathFormRegist.jsp, model: oathFormVO, ilist | OathFormView.jsp:L83 | GET /api/oath/forms/{formId} 재사용 | 제거 | GenericController.java:L246-261 |
| OathFormController(상속→Service 오버라이드) | /cobz/oathform/insert.do | POST | ModelAndView(RedirectView) | 검증 실패 시 Regist 뷰, 성공/실패 시 /cobz/oathform/view.do 리다이렉트 + FlashAttribute(resultCd, message) | OathFormRegist.jsp:L160 | POST /api/oath/forms (body: 양식+items[]) → 201 + formId | 변경 | GenericController.java:L308-332 / OathFormServiceImpl.java:L23-30 |
| OathFormController(상속→Service 오버라이드) | /cobz/oathform/update.do | POST | ModelAndView(RedirectView) | 동일 | OathFormRegist.jsp:L160 | PUT /api/oath/forms/{formId} | 변경 | GenericController.java:L343-367 / OathFormServiceImpl.java:L32-43 |
| OathFormController(상속→Service 오버라이드) | /cobz/oathform/delete.do | POST | ModelAndView(RedirectView) | /cobz/oathform/list.do 리다이렉트 | OathFormRegist.jsp:L122, OathFormView.jsp:L84 | DELETE /api/oath/forms/{formId} | 변경 | GenericController.java:L407-424 / OathFormServiceImpl.java:L45-52 |
| OathFormController(추가) | /cobz/oathform/preview.do | GET/POST | String(뷰) | tilespopup/cobz/oath/OathFormPreview, model: oathFormVO, itemArr, POPUP_TITLE | OathFormList.jsp:L104, OathFormView.jsp:L91, (외부) OathPlanRegist.jsp:L257, OathPlanView.jsp:L176 | GET /api/oath/forms/{formId}/preview?histBgndt= (이력본 지원) | 변경 | OathFormController.java:L61-76 |
| OathFormController(추가) | /cobz/oathform/popup/list.do | GET/POST | String(뷰) | tilespopup/cobz/oath/OathFormPopupList, srchPage=planPopup(USE_AT='Y'), 10건 페이징 | (외부) OathPlanRegist.jsp:L311 | GET /api/oath/forms/selectable?page&size | 변경 | OathFormController.java:L35-59 |
| OathFormController(추가) | /cobz/oathform/popup/search.do | GET/POST | String(뷰) | 동일 | 팝업 내부 검색 (JSP 직접 호출 없음, ajaxList 사용) — 확인 필요 | (selectable 통합) | 변경 | OathFormController.java:L35 |
| OathFormController(상속) | /cobz/oathform/ajaxList.do | POST | ModelAndView(jsonView) | {list, oathFormVO.pageTotalCnt} | OathFormPopupList.jsp:L314 (srchPage=planPopup hidden L7) | GET /api/oath/forms/selectable (JSON) | 변경 | GenericController.java:L472-484 |

(나) 상속으로 노출되지만 화면에서 사용하지 않는 URL (TO-BE 제거 대상)

| URL | 동작 | 문제 | 출처 |
|---|---|---|---|
| /cobz/oathform/listAll.do, searchAll.do, ajaxListAll.do | 전체 목록 | 미사용 | GenericController.java:L174, L494 |
| /cobz/oathform/save.do, ajaxSave.do | service.save → mapper.save | OathFormMapper.xml에 `save` 없음 → 호출 시 BindingException | GenericController.java:L273, L537 / GenericServiceImpl.java:L101 |
| /cobz/oathform/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | 오버라이드된 Service 경유 저장/삭제 | 미사용이나 실제 데이터 변경 가능 → 권한 미등록 시 위험 | GenericController.java:L572, L607, L669 |
| /cobz/oathform/updateSttus.do, ajaxUpdateSttus.do | mapper.updateSttus | XML에 없음 → 오류 | GenericController.java:L378, L642 |
| /cobz/oathform/ajaxDuplChk.do | mapper.duplchk | XML에 없음 → 오류 | GenericController.java:L436 |
| /cobz/oathform/ajaxView.do | service.view | 미사용 | GenericController.java:L515 |
| /cobz/oathform/exceldown.do, exceldownJxls.do, exceldownJsp.do | 엑셀 | exceldown은 빈 메서드, Jxls는 getExcelTmplatNm 없음 → 예외 로그 | GenericController.java:L697-755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/oathform/{동작}.do | /api/oath/forms[/{formId}] |
| 요청 파라미터 | @ModelAttribute OathFormVO + 병렬 배열(itemArr[], itemSnArr[], cnfirmWordArr[]) (OathFormItemVO.java:L17, L25, L29) | JSON body: `{formSj, kndCdId, useAt, recptn, prface, cnclsn, relateBasis, atchAt, items:[{itemSn,itemNm,cnfirmWord}]}` |
| 응답 형식 | Tiles JSP, RedirectView+FlashAttribute(resultCd/message), jsonView | 공통 응답 포맷 {code, message, data} |
| 오류 응답 | 예외 삼킴 후 실패 메시지(common.msg.save.fail) | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) / 팝업 10건 고정 | page, size, sort(허용 컬럼 화이트리스트) |
| 날짜 형식 | UPD_DE 문자열(결함 포맷) | ISO-8601 |
| 기존 URL 호환 | - | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통(메뉴/로그 등, 공통 문서) | *.do | 공통 문서 따름 | dispatcher-servlet.xml:L40 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 파라미터 바인딩 | *.do | JSON 배열 바인딩으로 불필요 | dispatcher-servlet.xml:L32 |
| @InitBinder(DISALLOWED_FIELDS 빈 배열) | Binder | 바인딩 금지 필드 없음 → suserId 등 전 필드 바인딩 허용 | /cobz/oathform/* | DTO 분리로 해소 (8.2) | OathFormController.java:L104-109 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller try-catch 후 StringUtil.exceptionMsg 로그만 | OathFormController.java:L51-55, L69-73, L88-92 | 조회 실패 시 404/500 응답 |
| EgovBizException(ERROR_CD 접두 메시지 추출) | GenericController.java:L971-982 | 업무 예외 클래스 + 메시지 코드 유지 |
| SimpleMappingExceptionResolver | dispatcher-servlet.xml:L79 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 여부 설정 | 양식에 ATCH_AT(Y/N)만 저장. 제출자가 서약서 제출 시 첨부를 받을지 결정하는 플래그 (OathFormRegist.jsp:L106-112, OathFormMapper.xml:L86, L99) | - | DTO 필드 유지 |
| 업로드 (양식 자체) | 등록 화면에 파일 컴포넌트 없음 → GenericServiceImpl의 comFile은 fileVriablNm 파라미터 부재로 무동작 (FileServiceImpl.java:L61-62) | - | 호출 제거 |
| 미리보기의 업로드 영역 | OathFormPreview.jsp:L67-80 에서 atchAt='Y'면 /file/fileUpload.do import (표시용) | CommonsMultipartResolver, maxUploadSize 주석 처리(무제한) (context-common.xml:L70-75) | React 미리보기 컴포넌트로 대체, 실제 업로드는 서약서 제출 프로그램 범위 |
| 엑셀 | 미사용 (상속 URL만 노출) | - | 제거 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 정책 따름 |
| 인증 전달 방식 | 공통(세션 쿠키 유지 / JWT) 결정 따름 |
| CSRF | 상태 변경 API(POST/PUT/DELETE)에 CSRF 토큰 적용 |
| 세션 속성 | @SessionAttributes(OathFormVO) 제거 (OathFormController.java:L25) → 무상태 API |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | Spring Security 3.2 + egov-security, 세션 LoginVO | 공통 결정 | context-security.xml:L28-98 |
| 권한 관리 (URL) | DB 기반 URL-권한 (TB_COSY_RSC + TB_COSY_MENU_RSC + TB_COSY_AUTH_MENU_RSC), regex 매칭 | DB 권한 로딩 AuthorizationManager | context-security.xml:L102-130 |
| 본 프로그램 등록 리소스 | CPW_070501_01~10: list, search, view, regist, modify, insert, update, delete, preview, ajaxList | 동일 권한 매핑을 TO-BE API에 이관 | INSERT_CPSOL_MENU.sql:L1598-1607, L3028-3037 |
| 미등록 리소스 | /cobz/oathform/popup/list.do, popup/search.do 및 상속 미사용 URL(ajaxInsert/ajaxUpdate/ajaxDelete 등) 미등록 → egov-security 미매칭 URL의 접근 정책 **확인 필요** | 미사용 URL 제거, 팝업 API는 계획관리 권한(CPW_070502)으로 보호 | 동 SQL 검색 결과 |
| 세션 사용자 조회 | VO 생성 시 필드 초기화 `suserId = CommonUtil.getUserId()` → EgovUserDetailsHelper.getAuthenticatedUser() (LoginVO) | 서버에서 SecurityContext로 사용자 주입 (요청 바인딩 금지) | CommonVO.java:L126-141, CommonUtil.java:L37-44 |
| 비밀번호 암호화 | hash="plaintext" (공통) | 공통 문서 | context-security.xml:L94 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: 본 프로그램 XML에 `${}` 없음. 단, 동적 ORDER BY(sortString) 경로는 확인 필요 (6.2)
- [ ] XSS: 미리보기에서 `<c:out value="${cf:crlfToHtml(oathFormVO.cnclsnBr)}" escapeXml="false"/>` 로 양식 본문을 비이스케이프 출력 (OathFormPreview.jsp:L64). HTMLTagFilter(web.xml:L51) 의존 → TO-BE에서 출력 이스케이프를 프론트 책임으로 명시
- [ ] Mass Assignment: DISALLOWED_FIELDS 빈 배열(OathFormController.java:L104-109) + CommonVO.setSuserId 공개(CommonVO.java:L581-582) → 요청 파라미터 `suserId`로 RGS_USER_ID/UPD_USER_ID 위조 가능 (OathFormMapper.xml:L86, L101)
- [ ] CSRF 적용 범위 (insert/update/delete)
- [ ] 미사용 상속 URL을 통한 데이터 변경(ajaxInsert/ajaxUpdate/ajaxDelete) 차단
- [ ] 오류 응답에 스택트레이스·SQL 노출 여부 (error.jsp)

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | 양식 관리는 화면 처리만 존재 | - | - | - | cobz/oath 및 spring/*.xml, config/*.xml 에서 @Scheduled/quartz/oath 검색 결과 없음 |

---

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | OathForm* 소스에 HttpURLConnection/RestTemplate/TrsmUtil/메일 호출 없음 | - | - | 알림은 계획(OathPlan) 결재완료 시 발생 (OathPlan 문서) |

---

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 라이브러리 | 공통(StringUtil.exceptionMsg 경유) | SLF4J + Logback |
| 예외 삼킴 | list/view/preview/popupList 모두 예외를 로그만 남기고 빈 화면 반환 (OathFormController.java:L51-55, L69-73, L88-92) | 예외 전파 + 공통 오류 응답 |
| 감사 로그 | 이력 테이블(FORM_HIST/ITEM_HIST)로 변경 이력 보존 | 유지 |
| 헬스체크·모니터링 | 공통 | Actuator |

---

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드 도구 | Eclipse 동적 웹 프로젝트(pom 없음) | Maven/Gradle | 공통 |
| 패키징 | WAR | JAR 또는 WAR | 공통 미결 |
| 실행 환경 | Java 1.8, Tomcat 8.5/9.0 | Java 21, Boot 내장 Tomcat | 공통 |
| 환경 설정 분리 | Spring profile + globals*.properties | application-{profile}.yml | 공통 |

---

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 양식 목록/상세 API 응답 시간 | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 동시 양식 등록 시 FORM_ID 중복 0건 | 0건 | 동시성 테스트 |
| NF-003 | 보안 | 공개 취약점 없는 의존성 | Critical·High 0건 | OWASP Dependency-Check |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | OathFormService insert/update/delete의 양식·항목·이력 4개 테이블 정합성 (@MybatisTest) | 이력 현재본 1건 유지 |
| API 비교 테스트 | AS-IS .do와 TO-BE API에 같은 입력 → 목록/상세 결과 비교 | 데이터 일치 |
| SQL 결과 비교 | 11개 SQL 결과 건수·값 비교 (UPD_DE 결함 수정분 제외) | 100% 일치 |
| 통합 테스트 | React 양식관리 화면 + 계획관리의 양식선택 팝업/미리보기 | 시나리오 통과 |
| 보안 점검 | 8.2 체크리스트 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet/javax.annotation 사용 코드(OathFormController, OathFormServiceImpl)를 jakarta.*로 전환하고 Java 21에서 컴파일되어야 한다 | 2.1 | TC-ENV-001 | |
| REQ-LIB-001 | mybatis-paginator(PageBounds/PageList)와 미보유 OffsetLimitInterceptor를 대체 페이징으로 교체하고 총건수가 AS-IS와 같아야 한다 | 3.1, 3.3 | TC-LIB-001 | |
| REQ-CFG-001 | *Impl 포인트컷 AOP 트랜잭션을 OathFormServiceImpl/OathFormItemServiceImpl의 @Transactional로 대체하고 Exception 발생 시 롤백되어야 한다 | 4.2, 6.3 | TC-CFG-001 | |
| REQ-EGV-001 | OathFormController의 GenericController 상속을 제거하고 실사용 12개 URL 기능만 REST API로 명시 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | OathFormServiceImpl/OathFormItemServiceImpl의 GenericServiceImpl(EgovAbstractServiceImpl) 상속과 불필요한 첨부·결재 자동 호출을 제거한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | BaseException/EgovBizException을 업무 예외로 대체하고 Controller의 예외 삼킴을 제거한다 | 5.1, 7.4 | TC-EGV-003 | |
| REQ-EGV-004 | egovMessageSource 메시지(oath.form.info, oath.form.formPreview, common.msg.*)를 Spring MessageSource로 이관한다 | 5.1 | TC-EGV-004 | |
| REQ-EGV-005 | EgovMap 결과와 eGov @Mapper를 응답 DTO와 MyBatis @Mapper로 전환하고 OathFormItemMapper.list의 반환 타입 불일치를 해소한다 | 5.1, 6.2 | TC-EGV-005 | |
| REQ-EGV-006 | commons-validator 규칙(OathForm.xml: kndCdId·formSj·useAt 필수, maxByte)을 Bean Validation으로 이관한다 | 5.1 | TC-EGV-006 | |
| REQ-DAT-001 | OathFormMapper(7)·OathFormItemMapper(4) 11개 SQL을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | FORM_ID MAX+1 selectKey 채번을 시퀀스/채번 서비스로 교체해 동시 등록 시 중복이 없어야 한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 양식 등록·수정·삭제 시 양식/양식이력/항목/항목이력 저장이 하나의 트랜잭션으로 처리되어야 한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 이력 HIST_BGNDT(YYYYMMDDHH24MISS) 규칙을 유지하고 같은 초 재저장 시 PK 충돌 대응 방안을 적용한다 | 6.2, 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | formColumns의 UPD_DE 포맷 `'YYYY-MM-MM'` 결함 여부를 업무 확인 후 `'YYYY-MM-DD'`로 정정한다 | 6.2 | TC-DAT-005 | |
| REQ-DAT-006 | 이력본 조회(srchPage=hist, histBgndt)를 양식 상세·항목 조회 API에서 지원해야 한다 (계획에서 사용) | 6.2, 7.1 | TC-DAT-006 | |
| REQ-WEB-001 | 양식 목록 API(GET /api/oath/forms)는 종류·사용여부·검색유형(sj/recptn/prface/cnclsn/relateBasis) 조건과 페이징을 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 양식 상세 API는 양식과 항목 목록(ilist)을 함께 반환한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 양식 등록/수정 API는 병렬 배열 대신 items[] JSON으로 받고 항목 전체 교체 방식으로 저장한다 | 7.1, 7.2 | TC-WEB-003 | |
| REQ-WEB-004 | 양식 삭제 API는 현재 이력 종료 후 양식·항목을 삭제한다(이력 보존) | 7.1, 6.3 | TC-WEB-004 | |
| REQ-WEB-005 | 계획관리용 사용가능 양식 선택 API(USE_AT='Y', 기본 10건)와 미리보기 API를 제공한다 | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | 상속으로 노출된 미사용 URL 14종(save, ajaxSave, ajaxInsert, updateSttus, exceldown 등)은 TO-BE에 만들지 않는다 | 7.1(나) | TC-WEB-006 | |
| REQ-SEC-001 | TB_COSY_RSC 등록 리소스(CPW_070501_01~10) 권한을 TO-BE API에 매핑하고, 미등록 팝업 API는 계획관리 권한으로 보호한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 등록자/수정자 ID는 요청 파라미터가 아닌 인증 정보에서 서버가 주입해야 한다 (suserId 위조 차단) | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | @SessionAttributes 세션 저장을 제거한다 | 7.6 | TC-SEC-003 | |
| REQ-SEC-004 | 양식 본문(머리말/맺음말) 비이스케이프 출력에 대한 XSS 대응 책임(서버 필터/프론트 이스케이프)을 정한다 | 8.2 | TC-SEC-004 | |
| REQ-LOG-001 | 조회·저장 실패를 로그만 남기고 성공처럼 응답하는 패턴을 제거하고 표준 오류 응답을 반환한다 | 11 | TC-LOG-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | FORM_ID MAX+1 채번 → 동시 등록 시 PK 중복 | 중 | 하 | 시퀀스 전환 | |
| RSK-002 | 이력 키가 초 단위라 연속 수정 시 PK 충돌로 저장 실패 | 중 | 하 | 재시도/키 확장 검토 | |
| RSK-003 | 계획(TB_COBZ_OATH_PLAN_FORM)이 양식 이력키를 참조 → 이력 로직 변경 시 계획/제출 화면 영향 | 상 | 중 | 이력 규칙 변경 금지, 통합 테스트 | |
| RSK-004 | 페이징 인터셉터(OffsetLimitInterceptor) 소스 미보유 → ORDER BY 처리 방식 불명 | 중 | 중 | 원본 확보 또는 신규 구현 후 결과 비교 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | UPD_DE `'YYYY-MM-MM'` 포맷이 의도인지 결함인지 | 6.2 | 업무 담당 | | 미결 | |
| 2 | /cobz/oathform/popup/*.do 등 TB_COSY_RSC 미등록 URL의 egov-security 접근 정책 | 8.1 | 보안 담당 | | 미결 | |
| 3 | 팝업 검색 /cobz/oathform/popup/search.do 실제 사용 여부 (JSP는 ajaxList 사용) | 7.1 | 개발 | | 미결 | |
| 4 | OffsetLimitInterceptor/OracleDialect jar 소재 및 sortString 이스케이프 여부 | 3.3, 6.2 | 개발 | | 미결 | |
| 5 | 라이브러리 버전(WEB-INF/lib 미보유) | 3.1 | 운영팀 | | 미결 | |

---

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (본 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + /cobz/oathform/* | @RestController /api/oath/forms |
| GenericServiceImpl(EgovAbstractServiceImpl) 상속 | @Service + @Transactional |
| egovframework @Mapper / GenericMapper | org.apache.ibatis.annotations.@Mapper |
| EgovMap resultType | DTO(record) |
| BaseException/EgovBizException | 업무 예외 + @RestControllerAdvice |
| EgovMessageSource | MessageSource |
| PageBounds/PageList | Pageable / page DTO |
| commons-validator(OathForm.xml) | Bean Validation |
| Tiles 뷰 / RedirectView+FlashAttribute / jsonView | JSON 응답 |
| @SessionAttributes | 제거 |

## 부록 B. 소스 분석 체크리스트 (본 프로그램 결과)

| 점검 항목 | 결과 |
|---|---|
| extends EgovAbstractServiceImpl (간접) | 2건 (OathFormServiceImpl, OathFormItemServiceImpl via GenericServiceImpl) |
| EgovIdGnrService / EgovPropertyService 직접 사용 | 없음 (상속 필드로만 보유) |
| EgovMessageSource | 2키 직접 사용 + 공통 메시지 |
| `${` / `$var$` | 0건 |
| ROWNUM / DECODE / (+) / CONNECT BY | 0건 (페이징 ROWNUM은 인터셉터가 생성 추정 — 확인 필요) |
| NVL / SYSDATE / TO_CHAR | 있음 (6.2) |
| ModelAndView / 뷰 반환 | 있음 (7.1) |
| HttpSession 직접 사용 | 없음 (@SessionAttributes만) |
| @Scheduled / Quartz | 없음 |

## 부록 C. 전환 작업 단계 (본 프로그램)

1. OathForm DTO(요청/응답) 정의, Bean Validation 이관
2. Mapper 인터페이스 정리(필요 메서드만), EgovMap → DTO, 채번 방식 교체
3. OathFormService 재작성(양식+항목+이력 단일 트랜잭션)
4. REST Controller 작성(목록/상세/등록/수정/삭제/선택팝업/미리보기)
5. 권한 매핑 이관, AS-IS 비교 테스트
