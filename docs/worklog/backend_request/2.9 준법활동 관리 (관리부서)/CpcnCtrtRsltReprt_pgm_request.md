# [CpcnCtrtRsltReprt] 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 84 | CPW_070202 | 준법활동 관리(관리부서) > 클린계약정보 관리 > 계약결과 보고 | /cpcn/ctrtrsltreprt/list.do | 첨부파일, 결재 | 진입: CpcnCtrtRsltReprtController / CpcnCtrtRsltReprtService └ CpcnCtrtRsltReprtServiceImpl / CpcnCtrtRsltReprtMapper · 호출: CpcnCtrtRsltPopupController / CpcnCtrtRsltPopupService └ CpcnCtrtRsltPopupServiceImpl / CpcnCtrtRsltPopupMapper (본 문서에서 상세 분석) + CpcnCtrtRsltService └ CpcnCtrtRsltServiceImpl / CpcnCtrtRsltMapper (의존 관계만, 상세는 CpcnCtrtRslt_pgm_request.md) |

- 메뉴 근거: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L140 (CPW_070202 계약결과 보고), 리소스 L1539~L1547, 메뉴-리소스 L2972~L2980
- 결재 종류: TB_COSY_SANCTN_KND `CPW_00331` "클린계약 계약결과 보고", STTUS_CLASS_NM=CpcnCtrtRsltReprtServiceImpl, STTUS_METHOD_NM=sanctnAfterCall, CNNC_RSC_ID=CPW_070202_03 (INSERT_CPSOL_BASIS.sql:L140~L142)
- 분석 대상 소스
  - blueit/cpms/src/main/java/com/tyli/cpms/cpcn/ctrtrsltreprt/: CpcnCtrtRsltReprtController.java (71줄), CpcnCtrtRsltReprtService.java (15줄), CpcnCtrtRsltReprtServiceImpl.java (108줄), CpcnCtrtRsltReprtMapper.java (22줄), CpcnCtrtRsltReprtVO.java (142줄)
  - blueit/cpms/src/main/java/com/tyli/cpms/cpcn/ctrtrslt/: CpcnCtrtRsltPopupController.java (90줄), CpcnCtrtRsltPopupService.java (7줄), CpcnCtrtRsltPopupServiceImpl.java (14줄), CpcnCtrtRsltPopupMapper.java (10줄), CpcnCtrtRsltPopupVO.java (600줄)
  - XML: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcn/ctrcrsltreprt/CpcnCtrtRsltReprtMapper.xml (231줄), .../cpcn/ctrcrslt/CpcnCtrtRsltPopupMapper.xml (96줄) (폴더명 철자 `ctrc`)
  - JSP: WebContent/WEB-INF/jsp/cpcn/ctrtrsltreprt/CpcnCtrtRsltReprt{List,Regist,View}.jsp, WebContent/WEB-INF/jsp/cpcn/ctrtrslt/CpcnCtrtRsltPopup{List,View}.jsp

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

- 요구사항 ID: REQ-[구분]-[순번] / 출처: `blueit/cpms/상대경로:L라인` / 소스로 확인되지 않는 내용은 "확인 필요"
- 전환 방식: 유지 · 변경 · 대체 · 제거 · 신규 / 우선순위: 상·중·하 / 난이도: 상·중·하

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | CPMS 백엔드 — 화면 메뉴 "클린계약정보 관리 > 계약결과 보고"(CPW_070202), 프로그램 CpcnCtrtRsltReprt (+ 클린계약 선택/상세 팝업 CpcnCtrtRsltPopup) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 (egovframework.rte.*) / Spring 3.2 XML 스키마, Java 1.8, Tomcat 8.5/9.0 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 LTS (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 5종(보고 3 + 팝업 2)은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcnCtrtRsltReprt* 5개 클래스 + XML(SQL 10건), CpcnCtrtRsltPopup* 5개 클래스 + XML(SQL 2건), 결재 사후처리(sanctnAfterCall) |
| 제외 범위 | CpcnCtrtRsltService/Mapper(계약결과 등록 문서), CpcnCtrtRcept*(계약접수), 공통 SanctnService·FileService·ExcelUtil·IdGnr 설정(3.0 공통프로그램 문서) |
| 전환 원칙 | 보고 ID 채번 규칙(CPI_ + 10자리), 결재 상태 매핑(COM_011_00x → COM_021_00x) 유지, Generic 상속·리플렉션 결재 콜백 제거 |
| 전제 조건 | DB 스키마 변경 없음 (TB_CPCN_CTRT_REPRT, TB_CPCN_CTRT_REPRT_DTLS, TB_COSY_SANCTN*) |
| 제약 사항 | TB_COSY_SANCTN_KND의 STTUS_CLASS_NM/STTUS_METHOD_NM 데이터와 호환 필요 (결재 모듈 전환 방식에 종속) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 템플릿 정의와 같음 |
| 계약결과 보고 | 확정(COM_030_002)된 클린계약 결과 여러 건을 묶어 월 단위로 결재 상신하는 문서 (TB_CPCN_CTRT_REPRT + DTLS) |
| 보고 상태 COM_021_* | 001 임시저장, 003 결재진행(상신), 005 완료 등 (결재 상태 COM_011_*와 1:1 매핑, CpcnCtrtRsltReprtServiceImpl.java:L83~L92) |
| 결재 사후처리 | 결재 상태 변경 시 결재 모듈이 리플렉션으로 업무 서비스의 sanctnAfterCall(EgovMap)을 호출하는 구조 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet / javax.annotation.Resource | jakarta.* | 변경 | CpcnCtrtRsltReprtController.java:L6~L7, CpcnCtrtRsltReprtServiceImpl.java:L5~L6, CpcnCtrtRsltPopupController.java:L5~L6 |
| 퍼시스턴스 | MyBatis + eGov MapperConfigurer + mybatis-paginator | MyBatis 3.5+ starter | 변경 | |
| ID 채번 | EgovTableIdGnrServiceImpl (TB_COCM_IDGEN) | 자체 채번 서비스 또는 시퀀스 | 대체 | context-idgen.xml:L360~L371 |
| 뷰 | JSP + Tiles3 (tilessub / tilespopup) | REST API + React | 제거 | GenericCode.java:L18, L20 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통) |
| 세션 방식 | WAS 세션 60분 (web.xml:L149), 두 Controller 모두 @SessionAttributes (CpcnCtrtRsltReprtController.java:L22, CpcnCtrtRsltPopupController.java:L24) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcn.ctrtrsltreprt | 계약결과 보고 (결재) | 5 | |
| com.tyli.cpms.cpcn.ctrtrslt (Popup*) | 확정 결과 선택·상세 팝업 | 5 | CpcnCtrtRsltService 주입 |
| com.tyli.cpms.cosy.sanctn | 사내 전자결재 모듈 | 26 | 공통 (TB_COSY_SANCTN*) |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 10 (1,079줄) | Reprt 358 + Popup 721 |
| Controller 수 / URL 수 | 2 / 상속 URL 각 25개 중 화면 사용: Reprt 9, Popup 3 | 7.1 |
| SQL Mapper XML 파일 / SQL 문 수 | 2 / 12 (Reprt 10, Popup 2) | MyBatis |
| JSP 수 | 5 | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (본 프로그램 직접 사용분)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.idgnr) | 미확인 | EgovIdGnrService (보고 ID, 결재 ID) | 자체 채번 컴포넌트 (TB_COCM_IDGEN 호환) / 시퀀스 | - | 대체 | CpcnCtrtRsltReprtServiceImpl.java:L15, L21~L22 |
| 2 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException / EgovBizException | 업무 예외 | - | 대체 | CpcnCtrtRsltReprtServiceImpl.java:L13~L14 |
| 3 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpcnCtrtRsltReprtMapper.java:L9~L10 |
| 4 | mybatis-paginator | 미확인 | PageBounds (목록, 팝업 ajaxList) | PageHelper / 자체 페이징 | - | 대체 | GenericController.java:L472~L483 |
| 5 | org.apache.poi | 미확인 | 엑셀 (ExcelUtil) | POI 최신 | - | 변경 | ExcelUtil.java:L164 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper / 자체 | 공통 기준선 |
| Commons FileUpload | 미확인 | Jakarta 미지원 | Spring 표준 Multipart | context-common.xml:L71 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | 본 프로그램 직접 사용 없음 |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련분)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | *.do, 보고 제목·내용 XSS 치환 | Boot 인코딩 / 출력 이스케이프 정책 | web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | URL 정책 결정 | web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련분)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-idgen.xml | cpcnCtrtReprtIdGnrService (EgovTableIdGnrServiceImpl, table TB_COCM_IDGEN, tableName TB_CPCN_CTRT_REPRT, blockSize 1) + cpcnCtrtReprtStrategy (prefix CPI_, cipers 10, fillChar 0) | 보고 ID 채번 | 자체 IdGenerator Bean (같은 테이블·포맷) | 대체 | context-idgen.xml:L360~L371 |
| context-idgen.xml | sanctnIdGnrService (prefix SI_, cipers 10, tableName SANCTN_ID) | 결재 ID 채번 (공통) | 공통 결재 모듈 | 대체 | context-idgen.xml:L22~L33 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | 두 ServiceImpl 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-properties.xml | propertiesService `sanctnLogicAt` | 결재 진행/완료 문서 저장 차단 여부 | application.yml `app.sanctn.logic-at` | 대체 | SanctnServiceImpl.java:L116~L117 |
| context-mapper.xml | MapperConfigurer, mapperLocations | Mapper 스캔 | @MapperScan | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals/properties (확인 필요) | sanctnLogicAt | 확인 필요 | "N"이 아니면 결재 진행·완료 문서 수정/삭제 차단 | application.yml | SanctnServiceImpl.java:L116 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController 상속 | 상속 | CpcnCtrtRsltReprtController.java:L23; CpcnCtrtRsltPopupController.java:L25 | URL 자동 생성, Tiles 뷰명 계산, Redirect+Flash | 상속 제거, @RestController 명시 메서드 | 중 |
| GenericController 생성자(filePath, fileSuffix) | 상속 | CpcnCtrtRsltPopupController.java:L31 `super(..., "/cpcn/ctrtrslt/", "CpcnCtrtRsltPopup")` + list/view에서 `GenericCode.TILES_POPUP + "/cpcn/ctrtrslt/CpcnCtrtRsltPopup{List,View}"` 하드코딩 | 팝업 Tiles 레이아웃 | 제거 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpcnCtrtRsltReprtServiceImpl.java:L19; CpcnCtrtRsltPopupServiceImpl.java:L8 | mapper 자동 주입, fileService/sanctnService 공통 처리(insert/update/delete 시 comFile, getSanctnId, comSanctn) | 상속 제거, 결재·첨부 처리를 명시 호출 | 상 (결재 연동 포함) |
| GenericServiceImpl.sanctnAfterCall 오버라이드 | 오버라이드 | CpcnCtrtRsltReprtServiceImpl.java:L74~L104 | 결재 상태 → 보고 상태 반영 | 결재 콜백 인터페이스(예: SanctnCallback) 또는 ApplicationEvent | 상 |
| EgovIdGnrService | 주입 @Resource(name="cpcnCtrtReprtIdGnrService") | CpcnCtrtRsltReprtServiceImpl.java:L21~L22, L38 | 보고 ID (CPI_0000000001 형식) 채번 | 자체 채번 컴포넌트(TB_COCM_IDGEN 동일 로직) 또는 DB 시퀀스 + 포맷 | 중 |
| GenericMapper + egov @Mapper | 상속/애노테이션 | CpcnCtrtRsltReprtMapper.java:L12~L13; CpcnCtrtRsltPopupMapper.java:L8~L9 | Mapper 인터페이스 | MyBatis @Mapper | 하 |
| EgovMap | 반환/파라미터 | CpcnCtrtRsltReprtMapper.java:L15~L21; CpcnCtrtRsltReprtServiceImpl.java:L60~L68, L75 | 내역 목록·입력, 결재 콜백 파라미터 | DTO / Map | 중 |
| BaseException / EgovBizException | throws / catch / wrap | CpcnCtrtRsltReprtServiceImpl.java:L99~L103; CpcnCtrtRsltPopupController.java:L48, L75 | 예외 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource | 주입(상속) | CpcnCtrtRsltReprtController.java:L43~L56; CpcnCtrtRsltPopupController.java:L54, L80 | 엑셀 헤더·팝업 제목 | MessageSource | 하 |
| PageBounds | 상속 로직 | GenericController.java:L154, L475 / CpcnCtrtRsltPopupController.java:L45 | 목록·팝업 페이징 | page/size | 중 |
| EgovUserDetailsHelper | 간접(CommonVO) | CommonVO.java:L126~L132 → CommonUtil.java:L37~L62 | 등록자 suserId | SecurityContext | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 위치 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 전자결재 (사내 SanctnService) | com.tyli.cpms.cosy.sanctn | Y (사내) | GenericServiceImpl.java:L99~L104, L113~L118, L126~L131, L144 (insert/update/delete 경유), 결재선 include CpcnCtrtRsltReprtRegist.jsp:L14~L18, 결재 이력 include CpcnCtrtRsltReprtView.jsp:L7~L8 | 결재 공통 API + 콜백 인터페이스 | 10장·5.1 참조 |
| 첨부파일 (사내 FileService) | com.tyli.cpms.cocm.file | Y | GenericServiceImpl.java:L112, L125, L143 (`comFile`), 업로드 include CpcnCtrtRsltReprtRegist.jsp:L87, 조회 CpcnCtrtRsltReprtView.jsp:L69 | 파일 API + fileId 참조 | 보고당 UNITY_ID 1개 |
| 페이징 include | /goPagination.do | Y | CpcnCtrtRsltReprtList.jsp:L88, CpcnCtrtRsltPopupList.jsp:L107 | 프론트 컴포넌트 | |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 | 발주 기관 기준 |
| 결재 콜백 방식 | ① 리플렉션 유지(Bean명·메서드명 DB 관리) ② 인터페이스 기반 등록 ③ 이벤트 | 미결 (② 권고) | 리플렉션은 Bean 이름 규칙·프록시 타입에 종속 (SanctnServiceImpl.java:L694~L702) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP (공통) | 공통 기준선 | Hikari | IdGnr도 동일 dataSource 사용 (context-idgen.xml:L361) |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcn/ctrcrsltreprt/CpcnCtrtRsltReprtMapper.xml | MyBatis | CpcnCtrtRsltReprtMapper | 10 (select 4, insert 2, update 2, delete 2) | SYSDATE, TO_CHAR, TO_DATE, REPLACE, ROW_NUMBER() OVER, `\|\|` | 유지 (Oracle) | 하 | 전체 |
| sqlmap/mappers/oracle/cpcn/ctrcrslt/CpcnCtrtRsltPopupMapper.xml | MyBatis | CpcnCtrtRsltPopupMapper | 2 (select 2) | TO_CHAR, REPLACE, `\|\|`, NOT IN 서브쿼리 | 유지 + 검색조건 수정 | 하 | 전체 |

SQL id별 상세 — CpcnCtrtRsltReprtMapper.xml

| SQL id | 종류 | 대상 테이블 | Oracle 종속 문법 | 호출 위치 | 비고 | 출처 |
|---|---|---|---|---|---|---|
| list | select | TB_CPCN_CTRT_REPRT ⟕ TB_COSY_CODE, TB_COSY_PSN_USER, 내역 건수 서브쿼리 | TO_CHAR(TO_DATE(CTRT_REPRT_YM,'YYYY-MM'),'YYYY-MM') — YYYYMM 저장값을 'YYYY-MM' 마스크로 변환(Oracle 관대 파싱에 의존), REPLACE | GenericController.list (list/search.do) | srchTy=sj/cn, srchSttusCdId, srchBgnym/srchEndym | L5~L47 |
| view | select | 동일 | TO_CHAR/TO_DATE | view.do / modify.do | | L49~L70 |
| insert | insert | TB_CPCN_CTRT_REPRT | SYSDATE, REPLACE(#{ctrtReprtYm},'-','') | GenericServiceImpl.insert ← Reprt insert | SANCTN_ID 포함 | L72~L82 |
| update | update | TB_CPCN_CTRT_REPRT | SYSDATE | GenericServiceImpl.update | | L84~L95 |
| updateSttus | update | TB_CPCN_CTRT_REPRT | - | sanctnAfterCall | 결재 상태 반영 | L98~L102 |
| delete | delete | TB_CPCN_CTRT_REPRT | - | GenericServiceImpl.delete | | L104~L107 |
| listCtrtDtls | select | TB_CPCN_CTRT_REPRT ⋈ TB_CPCN_CTRT_REPRT_DTLS ⟕ TB_CPCN_CTRT_RCEPT, TB_CPCN_CTRT_RSLT, 코드·인사이력 | TO_CHAR, CASE+COUNT 서브쿼리 | addViewReference (dlist) | CTRT_REPRT_STTUS_AT 계산 | L110~L160 |
| insertCtrtDtls | insert | TB_CPCN_CTRT_REPRT_DTLS | SYSDATE | comSave (EgovMap) | EgovMap에 suserId 키 없음 → RGS_USER_ID NULL 가능(확인 필요) | L162~L168 |
| deleteCtrtDtls | delete | TB_CPCN_CTRT_REPRT_DTLS | - | update / delete | | L170~L173 |
| listExcel | select | REPRT ⟕ DTLS ⟕ RCEPT ⟕ 코드·인사 | ROW_NUMBER() OVER (PARTITION BY ...) (L179), TO_CHAR/TO_DATE | Controller.exceldown | 내역 단위 행 확장 | L176~L230 |

SQL id별 상세 — CpcnCtrtRsltPopupMapper.xml

| SQL id | 종류 | 대상 테이블 | Oracle 종속 문법 | 호출 위치 | 비고 | 출처 |
|---|---|---|---|---|---|---|
| list | select | TB_CPCN_CTRT_RCEPT ⟕ TB_CPCN_CTRT_RSLT, 코드·인사이력, NOT IN (REPRT_DTLS⟕REPRT) | TO_CHAR(A.UPD_DT,'YYYYMMDD') >= REPLACE(#{srchBgnde},'-',''), `\|\|` LIKE | PopupController.list (search.do), GenericController.ajaxList (ajaxList.do) | 고정조건: 결과 확정 B.STTUS_CD_ID='COM_030_002' AND 결재진행/완료(COM_021_003/005) 보고에 이미 포함된 계약 제외. **화면은 srchBgnym/srchEndym을 보내는데 SQL은 srchBgnde/srchEndde로 필터 → 보고월 조건이 적용되지 않음(확인 필요)** | L5~L68 |
| view | select | TB_CPCN_CTRT_RCEPT ⟕ TB_CPCN_CTRT_RSLT, SANCTN_ID 서브쿼리 | TO_CHAR | PopupController.view | SANCTN_ID 서브쿼리 복수행 시 ORA-01427 가능(확인 필요) | L71~L94 |

- GenericMapper에 있으나 SQL이 없는 id: Reprt `duplchk`, `save` / Popup `duplchk`, `save`, `insert`, `update`, `updateSttus`, `delete` → 해당 상속 URL 호출 시 BindingException 예상. 화면에서 호출하지 않음(7.1).
- `${}` 사용: **없음** (두 XML grep 결과 0건). SQL Injection 위험 위치 없음.
- ROWNUM, NVL, DECODE, (+), CONNECT BY: 없음.
- 의존 SQL (CpcnCtrtRsltMapper.listGwmtg, listBid + 중첩 listBidEnt/listGwdoc): PopupController.view에서 호출, 상세는 CpcnCtrtRslt_pgm_request.md 6.2.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `..*Impl.*(..)` + GenericServiceImpl @Transactional | CpcnCtrtRsltReprtServiceImpl, CpcnCtrtRsltPopupServiceImpl | @Transactional(rollbackFor=Exception.class) | GenericServiceImpl.java:L26 |
| insert 원자성 | 보고ID 채번 → 첨부 저장 → 결재ID 채번 → REPRT insert → 결재 저장(1인 결재면 즉시 완료 + sanctnAfterCall) → DTLS insert | 한 트랜잭션 | 동일. 채번(TB_COCM_IDGEN)이 같은 트랜잭션인지 확인 필요 (EgovTableIdGnrServiceImpl 동작) | CpcnCtrtRsltReprtServiceImpl.java:L37~L42 |
| update 순서 | DTLS 전체 삭제 → DTLS 재입력 → super.update(첨부, 결재ID, REPRT update, 결재 저장) | 한 트랜잭션. 결재 진행/완료면 comSanctn에서 예외 → 전체 롤백 | 결재 상태 검증을 맨 앞으로 이동 권고 | CpcnCtrtRsltReprtServiceImpl.java:L44~L49; SanctnServiceImpl.java:L116~L124 |
| delete | DTLS 삭제 → 첨부 삭제(D) → 결재 전체 삭제(deleteSanctnAll) → REPRT 삭제 | 한 트랜잭션 | 동일 | CpcnCtrtRsltReprtServiceImpl.java:L51~L55; GenericServiceImpl.java:L142~L146 |
| 결재 콜백 | 결재 모듈 트랜잭션 내에서 리플렉션으로 sanctnAfterCall 호출 → updateSttus | 결재 처리와 같은 트랜잭션 (확인 필요: 프록시 경유 여부) | 콜백 인터페이스 직접 호출, 같은 트랜잭션 | SanctnServiceImpl.java:L667~L711 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 보고 ID (CTRT_REPRT_ID) | cpcnCtrtReprtIdGnrService.getNextStringId() → "CPI_" + 10자리 0채움 | TB_COCM_IDGEN (TABLE_NAME='TB_CPCN_CTRT_REPRT') | 동일 테이블 기반 자체 채번 또는 시퀀스 + 포맷 (기존 최대값 이관) |
| 결재 ID (SANCTN_ID) | SanctnService.getSanctnId → sanctnIdGnrService "SI_" + 10자리 (sanctnVriablNm=sanctnId 파라미터가 있을 때만) | TB_COCM_IDGEN (SANCTN_ID) | 공통 결재 모듈 |
| 결재 문서번호 | 1인 결재 완료 시 mapper.sanctnMaxNo(sanctnKndId) | TB_COSY_SANCTN | 공통 결재 모듈 |
| 출처 | CpcnCtrtRsltReprtServiceImpl.java:L38; context-idgen.xml:L22~L33, L360~L371; SanctnServiceImpl.java:L73~L99, L164~L203 | | |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

기준: `@RequestMapping("/cpcn/ctrtrsltreprt/*")` (CpcnCtrtRsltReprtController.java:L21), `@RequestMapping("/cpcn/ctrtrslt/popup/*")` (CpcnCtrtRsltPopupController.java:L23)

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpcnCtrtRsltReprtController (상속) | /cpcn/ctrtrsltreprt/list.do | GET/POST | String (뷰) | tilessub/cpcn/ctrtrsltreprt/CpcnCtrtRsltReprtList | 메뉴 진입, View·Regist 목록 버튼 | GET /api/cpcn/ctrt-result-reports?page&size&srchTy&srchWrd&srchSttusCdId&srchBgnym&srchEndym | 변경 | GenericController.java:L143; CpcnCtrtRsltReprtView.jsp:L78; CpcnCtrtRsltReprtRegist.jsp:L95 |
| (상속) | /cpcn/ctrtrsltreprt/search.do | GET/POST | String (뷰) | 동일 | List 검색 | 위와 동일 | 변경 | CpcnCtrtRsltReprtList.jsp:L34 |
| (상속 + addViewReference) | /cpcn/ctrtrsltreprt/view.do | POST | String (뷰) | CpcnCtrtRsltReprtView + `dlist`(보고 내역) | List 행 클릭 | GET /api/cpcn/ctrt-result-reports/{ctrtReprtId} | 변경 | GenericController.java:L203; CpcnCtrtRsltReprtController.java:L29~L35; CpcnCtrtRsltReprtList.jsp:L99~L101 |
| (상속) | /cpcn/ctrtrsltreprt/regist.do | POST | String (뷰) | CpcnCtrtRsltReprtRegist (신규, registFlag=insert) | List·View 등록 버튼 | (프론트 라우트, API 불필요) | 제거 | GenericController.java:L228; CpcnCtrtRsltReprtList.jsp:L45; CpcnCtrtRsltReprtView.jsp:L79 |
| (상속 + addViewReference) | /cpcn/ctrtrsltreprt/modify.do | POST | String (뷰) | CpcnCtrtRsltReprtRegist (수정) | View 수정 (calBtn: 결재진행·완료가 아닐 때) | GET 상세 API 재사용 | 변경 | GenericController.java:L246; CpcnCtrtRsltReprtView.jsp:L80~L81; CpcnCtrtRsltReprtVO.java:L41~L47 |
| (상속, Service.insert 오버라이드) | /cpcn/ctrtrsltreprt/insert.do | POST multipart | ModelAndView (Redirect → view.do) + Flash | redirect | Regist 임시저장(COM_021_001) / 결재상신(COM_021_003) | POST /api/cpcn/ctrt-result-reports (본문: 보고 + ctrtIds[] + 결재선 + fileId) | 변경 | GenericController.java:L308~L331; CpcnCtrtRsltReprtServiceImpl.java:L36~L42; CpcnCtrtRsltReprtRegist.jsp:L96~L97, L211, L214 |
| (상속, Service.update 오버라이드) | /cpcn/ctrtrsltreprt/update.do | POST multipart | ModelAndView (Redirect → view.do) | redirect | Regist 임시저장/결재상신 (수정) | PUT /api/cpcn/ctrt-result-reports/{ctrtReprtId} | 변경 | GenericController.java:L343~L366; CpcnCtrtRsltReprtServiceImpl.java:L44~L49 |
| (상속, Service.delete 오버라이드) | /cpcn/ctrtrsltreprt/delete.do | POST | ModelAndView (Redirect → list.do) | redirect | View 삭제 (calBtn) | DELETE /api/cpcn/ctrt-result-reports/{ctrtReprtId} | 변경 | GenericController.java:L407~L423; CpcnCtrtRsltReprtServiceImpl.java:L51~L55; CpcnCtrtRsltReprtView.jsp:L82 |
| CpcnCtrtRsltReprtController (오버라이드) | /cpcn/ctrtrsltreprt/exceldown.do | POST | void (POI 직접 출력) | 엑셀 "계약결과 보고 정보" 6컬럼, DATA_MERGE_AT=false | List 엑셀 | GET /api/cpcn/ctrt-result-reports/excel | 변경 | CpcnCtrtRsltReprtController.java:L38~L63; CpcnCtrtRsltReprtList.jsp:L46 |
| (상속, 화면 미사용) | listAll.do, searchAll.do, save.do, updateSttus.do, ajaxDuplChk.do, ajaxList.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldownJxls.do, exceldownJsp.do | - | - | - | 없음 (grep) | 제거. 특히 updateSttus.do는 결재 없이 상태를 바꿀 수 있는 경로이므로 반드시 제거 | 제거 | GenericController.java:L174~L754 |
| CpcnCtrtRsltPopupController (오버라이드) | /cpcn/ctrtrslt/popup/search.do (→ list 메서드) | POST (팝업) | String (뷰) | tilespopup/cpcn/ctrtrslt/CpcnCtrtRsltPopupList + POPUP_TITLE | Regist "행추가" fn_findCtrtDtlsPopup (srchBgnym/srchEndym=보고월, srchPage=POPUP) | GET /api/cpcn/ctrt-results/reportable?page&size&... | 변경 | CpcnCtrtRsltPopupController.java:L34~L56; CpcnCtrtRsltReprtRegist.jsp:L150~L162 |
| (상속) | /cpcn/ctrtrslt/popup/ajaxList.do | POST (Ajax) | ModelAndView (jsonView) | { list, cpcnCtrtRsltPopupVO.pageTotalCnt } | 팝업 내 검색·페이징 fn_ajaxSearch | 위와 동일 (JSON) | 변경 | GenericController.java:L472~L483; CpcnCtrtRsltPopupList.jsp:L364~L376 |
| CpcnCtrtRsltPopupController (오버라이드) | /cpcn/ctrtrslt/popup/view.do | POST (팝업) | String (뷰) | tilespopup/.../CpcnCtrtRsltPopupView + `mlist`, `bidList` (CpcnCtrtRsltService 호출) | Regist·View 내역 행 클릭 fn_popupView | GET /api/cpcn/ctrt-results/{ctrtId} (계약결과 등록 문서 API 재사용) | 변경 | CpcnCtrtRsltPopupController.java:L60~L82; CpcnCtrtRsltReprtRegist.jsp:L120~L124; CpcnCtrtRsltReprtView.jsp:L89~L92 |
| CpcnCtrtRsltPopupController (상속, 미사용) | /cpcn/ctrtrslt/popup/ 이하 나머지 21개 메서드 URL | - | - | - | 없음 | 제거 (대부분 SQL 없음) | 제거 | GenericController.java |
| 호출: 공통 결재 | /sanctn/incSanctnLine.do (psanctnKndId=CPW_00331, psanctnSjNm=ctrtReprtSj), /sanctn/incSanctn.do | GET include | 뷰 | 결재선 지정 / 결재 이력 | Regist / View, PopupView | 결재 공통 API | 변경 | SanctnController.java:L65, L92; CpcnCtrtRsltReprtRegist.jsp:L14~L18; CpcnCtrtRsltReprtView.jsp:L7~L8 |
| 호출: 공통 첨부·접수 | /file/fileUpload.do, /file/fileList.do, /cpcn/ctrtrcept/incCpcnCtrtRceptView.do, /goPagination.do | GET include | 뷰 | 첨부 / 접수정보(팝업 상세) | Regist·View·PopupView·List | 공통/접수 API | 변경 | CpcnCtrtRsltReprtRegist.jsp:L87; CpcnCtrtRsltReprtView.jsp:L69; CpcnCtrtRsltPopupView.jsp:L23; CpcnCtrtRceptController.java:L161 |

- 권한 리소스: Reprt는 list/search/view/regist/modify/insert/update/delete/exceldown 등록 (INSERT_CPSOL_MENU.sql:L1539~L1547). `/cpcn/ctrtrslt/popup/*` 3개 URL은 TB_COSY_RSC 미등록 → 접근 통제 방식 확인 필요.
- 팝업 선택값 전달: fn_choice가 ctrtReprtSttusAt를 넘기지 않음(CpcnCtrtRsltPopupList.jsp:L197~L219) → Regist의 "N" 검사(CpcnCtrtRsltReprtRegist.jsp:L193~L203)는 신규 추가 행에 대해 동작하지 않음. 팝업 SQL이 이미 제외하므로 영향은 작으나 TO-BE에서 서버 검증 필요.

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcn/ctrtrsltreprt/{동작}.do, /cpcn/ctrtrslt/popup/{동작}.do | /api/cpcn/ctrt-result-reports, /api/cpcn/ctrt-results/reportable |
| 요청 파라미터 | @ModelAttribute VO + ctrtIdArr[] + 결재 hidden(sanctnVriablNm, sanctnSjNm, sanctnSttusNm, sanctnCnncNm, sanctnKndId, sanctnUserIdArr...) | JSON DTO: `{ ctrtReprtYm, ctrtReprtSj, ctrtReprtCn, sttusCdId, ctrtIds[], fileId, sanctnLine:{ users[], displayUsers[] } }` — 결재 메타(변수명 리플렉션)는 서버 고정값으로 |
| 응답 형식 | Tiles 뷰 / Redirect + Flash / jsonView | { code, message, data } |
| 오류 응답 | Flash 메시지 | ProblemDetail |
| 페이징 | PageBounds | page, size, total |
| 기존 URL 호환 | - | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS 빈 배열 | WebDataBinder | 바인딩 제한 없음 (sttusCdId, sanctnId, suserId 조작 가능) | 두 Controller | DTO 분리 | CpcnCtrtRsltReprtController.java:L65~L70; CpcnCtrtRsltPopupController.java:L84~L89 |
| @SessionAttributes(types=VO) | 세션 | VO 세션 보관, setComplete 없음 | 두 Controller | 제거 | CpcnCtrtRsltReprtController.java:L22; CpcnCtrtRsltPopupController.java:L24 |
| CustomInterceptor 등 | Interceptor | 공통 | 전체 | 공통 문서 | dispatcher-servlet.xml:L40 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| sanctnAfterCall: EgovBizException/Exception → BaseException 재포장 | CpcnCtrtRsltReprtServiceImpl.java:L99~L103 | 업무 예외 그대로 전파 |
| 결재 진행/완료 문서 저장 시 EgovBizException("sanctn.msg.sttus.progrs/compt") | SanctnServiceImpl.java:L118~L123 | 409 Conflict + 메시지 코드 |
| 팝업 list/view 예외 삼킴 | CpcnCtrtRsltPopupController.java:L48~L52, L75~L79 | 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 업로드 | Regist `/file/fileUpload.do` include (pfileUnityId=unityId) → GenericServiceImpl.insert/update의 `fileService.comFile(request, entity, "S")` | maxUploadSize 미설정 (context-common.xml:L73 주석) | 파일 API 선행 업로드 + fileId |
| 삭제 | GenericServiceImpl.delete `fileService.comFile(request, entity, "D")` | - | 보고 삭제 시 파일 처리 정책 유지 |
| 조회 | View `/file/fileList.do` include | - | GET /api/files?unityId= |
| 엑셀 | ExcelUtil.excelDownload, 컬럼 ctrtReprtYm, ctrtReprtSj, ctrtDtlsCnt, updDe, updUserNm, sttusCdNm / SQL listExcel | 건수 제한 없음 | POI 최신 SXSSF |
| 출처 | GenericServiceImpl.java:L112, L125, L143; CpcnCtrtRsltReprtRegist.jsp:L87~L89; CpcnCtrtRsltReprtView.jsp:L69~L71; CpcnCtrtRsltReprtController.java:L38~L63 | | |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 정책 |
| 인증 전달 방식 | 공통 8장 |
| CSRF | 상태 변경 API에 적용 |
| 팝업 | window.opener 콜백(eval) 방식 → React 모달 + 상태 전달로 대체 (CpcnCtrtRsltPopupList.jsp:L215~L216) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | Spring Security 7 | context-security.xml:L27~L94 |
| 권한 관리 | TB_COSY_RSC.RSC_PTTRN + '.*' 정규식, 메뉴·권한 매핑 | DB 권한 AuthorizationManager | context-security.xml:L101~L133 |
| 세션 사용자 조회 | CommonVO 초기화 시 EgovUserDetailsHelper → suserId/suserBgnde → SQL `#{suserId}` (RGS/UPD_USER_ID) | 서비스에서 인증 사용자 강제 세팅 | CommonVO.java:L126~L132; CommonUtil.java:L37~L62; CpcnCtrtRsltReprtMapper.xml:L80, L93 |
| 결재자 정보 | 결재선(sanctnUserIdArr, sanctnUserBgndeArr)을 요청 파라미터로 받음 | 결재선 서버 검증(결재 그룹·권한) | SanctnServiceImpl.java:L170, L207~L210 |
| 수정·삭제 통제 | 화면 버튼만 calBtn으로 숨김 (COM_021_003/005) + 서버는 comSanctn에서 결재 상태(sanctnLogicAt≠N일 때) 검사 | 서버에서 보고 상태 검증 추가 | CpcnCtrtRsltReprtVO.java:L41~L47; SanctnServiceImpl.java:L116~L124 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (두 XML)
- [ ] 대량 할당: DISALLOWED_FIELDS 비어 있음 → sttusCdId(COM_021_005 등), sanctnId, suserId 조작 가능. 특히 상속된 `/cpcn/ctrtrsltreprt/updateSttus.do`가 권한 리소스엔 없지만 매핑은 살아 있어 결재 없이 상태 변경 가능성 (GenericController.java:L378; CpcnCtrtRsltReprtMapper.xml:L98~L102) — 접근 통제 확인 필요
- [ ] 결재 메타 파라미터(sanctnVriablNm 등)로 서버가 리플렉션 getter 호출 → 임의 getter 호출 가능성 (SanctnServiceImpl.java:L74~L83, L127~L136). TO-BE 서버 고정값
- [ ] 팝업 URL 권한 리소스 미등록
- [ ] 팝업 window.opener + eval 사용 (CpcnCtrtRsltPopupList.jsp:L215~L216)
- [ ] 업로드 크기 제한 미설정

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | ctrtrsltreprt·ctrtrslt(Popup) 패키지와 XML에서 org.quartz, @Scheduled, JobLauncher 검색 결과 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 전자결재 | 사내 결재 모듈 (외부 시스템 아님, 동일 DB TB_COSY_SANCTN, _USER, _DSPLAY, _OPN, _KND, _LN) | 송신/콜백 | Java 호출 + 리플렉션 콜백 | 저장 시 GenericServiceImpl → SanctnService.getSanctnId/comSanctn → sanctnSave. 결재 상태 변경 시 SanctnServiceImpl.sanctnProcsAfter가 TB_COSY_SANCTN_KND.STTUS_CLASS_NM('CpcnCtrtRsltReprtServiceImpl' → Bean 'cpcnCtrtRsltReprtServiceImpl')의 sanctnAfterCall(EgovMap{ctrtReprtId, sanctnSttusCdId...})을 getDeclaredMethod/invoke | 이벤트(저장·결재 처리 시) | 결재 공통 API + 업무별 콜백 인터페이스 등록 | SanctnServiceImpl.java:L73~L160, L667~L711; INSERT_CPSOL_BASIS.sql:L142; CpcnCtrtRsltReprtVO.java:L30~L39 (cnncParam="ctrtReprtId=...", sanctnSttusCdId boolean) |
| 결재 알림 메일 | SMTP (공통) | 송신 | 결재 모듈 sanctnProcs(mailAt) | 결재 진행 시 | 공통 결재 문서 | 본 프로그램 직접 호출 없음, 확인 필요 (SanctnServiceImpl.java:L305, L487) |
| 그룹웨어 회의·문서 | GW | 조회(간접) | PopupView에서 CpcnCtrtRsltService.listGwmtg/listBid → TB_COCM_GWMTG/GWDOC | 실시간 | CpcnCtrtRslt 문서 10장 | CpcnCtrtRsltPopupController.java:L72~L73 |

결재 상태 매핑 (sanctnAfterCall, CpcnCtrtRsltReprtServiceImpl.java:L83~L98)

| 결재 상태 (TB_COSY_SANCTN) | 보고 상태 (TB_CPCN_CTRT_REPRT.STTUS_CD_ID) |
|---|---|
| COM_011_001 | COM_021_001 |
| COM_011_002 | COM_021_002 |
| COM_011_003 (진행) | COM_021_003 |
| COM_011_004 | COM_021_004 |
| COM_011_005 (완료) | COM_021_005 |
| 그 외 | "" (빈 값으로 갱신됨 — 확인 필요) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 예외 삼킴 (팝업 list/view, Generic 경유) | SLF4J + 공통 예외 처리 |
| 결재 감사 | TB_COSY_SANCTN* 이력 | 유지 |
| 모니터링 | 공통 | 공통 문서 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드 도구 | Eclipse 프로젝트 | Maven/Gradle | 공통 기준선 |
| 패키징 | WAR | JAR/WAR | 공통 |
| 실행 환경 | Java 1.8, Tomcat | Java 21 | 공통 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록·팝업 조회 응답 시간 | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 보고 저장·결재 저장·내역 저장 원자성 | 실패 시 전체 롤백 | 장애 주입 |
| NF-003 | 정합성 | 보고 ID 채번 중복 없음 (다중 서버) | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | Reprt insert/update/delete/comSave/sanctnAfterCall, Popup list (@MybatisTest) | 분기 100% |
| API 비교 테스트 | list/view/exceldown, 팝업 ajaxList | 데이터 일치 |
| SQL 결과 비교 | 12개 SQL | 100% 일치 |
| 통합 테스트 | 결과 확정 → 팝업 선택 → 임시저장 → 상신 → 결재 승인/반려 → 보고 상태·팝업 노출 변화 | 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | Reprt·Popup 클래스의 javax.servlet/javax.annotation을 jakarta로 전환한다 | 2.1 | TC-ENV-001 | |
| REQ-CFG-001 | cpcnCtrtReprtIdGnrService(CPI_, 10자리, TB_COCM_IDGEN) 설정을 Java Config 채번 컴포넌트로 전환하고 기존 채번값을 이어 쓴다 | 4.2, 6.4 | TC-CFG-001 | |
| REQ-CFG-002 | sanctnLogicAt 설정을 application.yml로 이관한다 | 4.2, 4.3 | TC-CFG-002 | |
| REQ-EGV-001 | Reprt·Popup Controller의 GenericController 상속을 제거하고 화면 사용 URL(Reprt 9, Popup 3)만 명시 API로 재정의한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | Reprt·Popup ServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부·결재 처리를 명시 호출로 바꾼다 | 5.1, 6.3 | TC-EGV-002 | |
| REQ-EGV-003 | EgovIdGnrService 주입을 자체 채번 컴포넌트로 대체한다 | 5.1, 6.4 | TC-EGV-003 | |
| REQ-EGV-004 | egov @Mapper·GenericMapper·EgovMap·BaseException·EgovMessageSource를 MyBatis @Mapper·DTO·업무 예외·MessageSource로 대체한다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | CpcnCtrtRsltReprtMapper.xml SQL 10건, CpcnCtrtRsltPopupMapper.xml SQL 2건을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 보고 insert/update/delete는 첨부·결재·내역 처리를 한 트랜잭션으로 처리하고, 결재 진행/완료 검증을 변경 작업보다 먼저 수행한다 | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 팝업 목록의 보고월 필터 파라미터 불일치(srchBgnym ↔ srchBgnde)를 확인·보정한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | insertCtrtDtls의 RGS_USER_ID 누락 가능성을 확인하고 등록자를 저장한다 | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 목록·팝업 페이징을 PageBounds에서 page/size/total로 바꾼다 | 5.1, 7.2 | TC-DAT-005 | |
| REQ-WEB-001 | 보고 목록·검색·상세(내역 dlist 포함) API를 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 보고 등록·수정 API는 ctrtIds[]·결재선·fileId를 JSON으로 받고 임시저장(COM_021_001)/상신(COM_021_003)을 구분한다 | 7.1, 7.2 | TC-WEB-002 | |
| REQ-WEB-003 | 보고 삭제 API는 내역·첨부·결재를 함께 삭제한다 | 7.1, 6.3 | TC-WEB-003 | |
| REQ-WEB-004 | 보고 대상 클린계약(확정 결과, 진행·완료 보고 미포함) 조회 API를 제공한다 (팝업 search/ajaxList 대체) | 7.1 | TC-WEB-004 | |
| REQ-WEB-005 | 보고 내역 클린계약 상세는 계약결과 상세 API(CpcnCtrtRslt)를 재사용한다 (popup/view 대체) | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | 보고 엑셀 다운로드 API를 제공한다 (6컬럼) | 7.5 | TC-WEB-006 | |
| REQ-WEB-007 | 첨부 업로드를 파일 API + fileId 참조로 바꾼다 | 7.5 | TC-WEB-007 | |
| REQ-SEC-001 | 상속으로 노출된 updateSttus.do 등 미사용 URL을 제거하고 보고 상태는 결재 콜백으로만 바뀌게 한다 | 7.1, 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 등록자(suserId)·상태(sttusCdId)·결재ID는 요청 바인딩이 아닌 서버에서 세팅·검증한다 | 8.1, 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 결재 메타(변수명) 파라미터 기반 리플렉션 호출을 제거한다 | 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 팝업 URL(/cpcn/ctrtrslt/popup/*)의 접근 권한을 정의한다 | 7.1, 8.2 | TC-SEC-004 | |
| REQ-INT-001 | 결재 사후처리(sanctnAfterCall)를 리플렉션 대신 콜백 인터페이스/이벤트로 연동하고 COM_011→COM_021 상태 매핑을 유지한다 | 10 | TC-INT-001 | |
| REQ-INT-002 | TB_COSY_SANCTN_KND(CPW_00331)의 STTUS_CLASS_NM/METHOD_NM 데이터와 TO-BE 콜백 식별 방식의 호환 방안을 정한다 | 10, 1.3 | TC-INT-002 | |
| REQ-LOG-001 | 예외 삼킴 패턴을 공통 예외 처리·로깅으로 대체한다 | 7.4, 11 | TC-LOG-001 | |
| REQ-NF-001 | 보고 ID 채번은 다중 서버에서 중복이 없어야 한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 결재 모듈 전환 방식이 확정되지 않으면 sanctnAfterCall 연동을 구현할 수 없음 | 상 | 중 | 결재 공통 문서와 콜백 인터페이스 선합의 | |
| RSK-002 | 리플렉션 콜백이 Bean 이름 규칙(클래스명 첫 글자 소문자)·프록시 타입에 종속 → TO-BE에서 Bean 이름 변경 시 결재 완료 후 상태 미반영 | 상 | 중 | 인터페이스 기반 등록으로 변경, 통합 테스트 | |
| RSK-003 | 채번 테이블 TB_COCM_IDGEN 로직 변경 시 기존 ID와 충돌 | 중 | 하 | 기존 NEXT_ID 이관 검증 | |
| RSK-004 | 팝업 보고월 필터 미적용이 AS-IS 운영 동작으로 굳어져 있어 수정 시 현업 체감 변화 | 하 | 중 | 현업 확인 후 결정 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 결재 콜백 방식 (리플렉션 유지/인터페이스/이벤트) | 5.3, 10 | 아키텍트 | | 미결 | |
| 3 | 팝업 보고월 필터 의도 (srchBgnym/srchEndym 사용 여부) | 6.2 | 현업 | | 확인 필요 | CpcnCtrtRsltPopupMapper.xml:L54~L59; CpcnCtrtRsltPopupList.jsp:L15~L17 |
| 4 | PopupView의 결재 include가 `cpcnCtrtRsltReprtVO.sanctnId`(팝업 모델에 없음)를 참조 → 결재 이력 미표시로 보임 | 7.1 | 개발 | | 확인 필요 | CpcnCtrtRsltPopupView.jsp:L11~L17 |
| 5 | sanctnAfterCall에서 매핑 외 결재 상태가 오면 STTUS_CD_ID가 빈 값으로 갱신되는 동작이 의도인지 (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조) | 10 | 개발 | | 확인 필요 | CpcnCtrtRsltReprtServiceImpl.java:L82~L98 |
| 6 | /cpcn/ctrtrsltreprt/updateSttus.do 및 /cpcn/ctrtrslt/popup/* 의 실제 접근 가능 여부 (권한 리소스 미등록 URL 처리 방식) | 8 | 보안 담당 | | 확인 필요 | |
| 7 | sanctnLogicAt 운영 설정값 | 4.3 | 운영팀 | | 확인 필요 | |
| 8 | 라이브러리 실제 버전 (WEB-INF/lib 미보유) | 3 | 운영팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (본 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + .do URL (보고·팝업) | @RestController + /api/cpcn/ctrt-result-reports, /api/cpcn/ctrt-results/reportable |
| GenericServiceImpl(EgovAbstractServiceImpl) + 자동 첨부·결재 처리 | @Service + 명시적 FileService·SanctnService 호출 |
| sanctnAfterCall 리플렉션 콜백 | 결재 콜백 인터페이스 / ApplicationEvent |
| EgovIdGnrService (EgovTableIdGnrServiceImpl) | 자체 채번 컴포넌트 / 시퀀스 |
| egov @Mapper + GenericMapper, EgovMap | MyBatis @Mapper, DTO |
| PageBounds | page/size DTO |
| Tiles(tilessub, tilespopup) + window.opener 팝업 | React 화면·모달 |
| javax.* | jakarta.* |

## 부록 B. 소스 분석 체크리스트 (본 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper — Reprt·Popup 모두 확인
- [x] EgovIdGnrService — CpcnCtrtRsltReprtServiceImpl.java:L21~L22 (cpcnCtrtReprtIdGnrService)
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), PageBounds — 확인
- [x] `${` 검색 — 0건 (2개 XML)
- [x] ROWNUM·NVL·DECODE·(+)·CONNECT BY — 없음 / ROW_NUMBER() OVER(L179), TO_DATE, SYSDATE 사용
- [x] 결재 연동 — 사내 SanctnService (TB_COSY_SANCTN*), 결재종류 CPW_00331, 콜백 sanctnAfterCall
- [x] org.quartz/@Scheduled/RestTemplate/HttpURLConnection — 없음
