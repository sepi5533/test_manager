# CpcaTargetUser 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 106 | CPS_010202 | 내부통제 점검(현업(집행)부서) > 내부통제 자율점검 > 준법담당자 등록 | /cpca/targetuser/list.do | 첨부파일, 결재 | 진입: CpcaTargetUserController / CpcaTargetUserService └ CpcaTargetUserServiceImpl / CpcaTargetUserMapper (CpcaTargetUserMapper.xml) (본 문서) · 화면: CpcaTargetDeptController |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L164 (CPS_010202 '준법담당자 등록')
- 리소스(URL 권한) 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql L498-L506 (CPS_010202_01 list.do, _02 search.do, _03 view.do, _04 regist.do, _05 modify.do, _06 insert.do, _07 update.do, _08 delete.do, _09 modifyReg.do), 메뉴-리소스 매핑 L1871-L1881
- 이 프로그램의 역할: 메뉴 CPS_010202에서 **진입** (메뉴 진입 URL 처리)
- 같은 메뉴의 다른 프로그램: 화면 [CpcaTargetDept_pgm_request.md](<../3.0 공통프로그램/CpcaTargetDept_pgm_request.md>) (공유) — 자체 상세는 각 문서에서 다룸.
- 소스 파일:
  - blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetuser/: CpcaTargetUserController.java (73줄), CpcaTargetUserService.java (23줄), CpcaTargetUserServiceImpl.java (263줄), CpcaTargetUserMapper.java (41줄), CpcaTargetUserVO.java (356줄)
  - XML: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml (310줄)
  - JSP: WebContent/WEB-INF/jsp/cpca/targetuser/CpcaTargetUserList.jsp (99줄), WebContent/WEB-INF/jsp/cpca/targetuser/CpcaTargetUserRegist.jsp (280줄), WebContent/WEB-INF/jsp/cpca/targetuser/CpcaTargetUserView.jsp (127줄)

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) — 본 문서 ID는 이 프로그램 범위 안에서만 유일 (문서 접두: CpcaTargetUser) |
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
| 대상 시스템 | 내부통제 점검(현업(집행)부서) > 내부통제 자율점검 > 준법담당자 등록 (CPS_010202) / 프로그램: CpcaTargetUser (CpcaTargetUserController·CpcaTargetUserService·CpcaTargetUserServiceImpl·CpcaTargetUserMapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (작성 시점 최신 버전 확인 필요) |
| 프론트엔드 연계 | JSP(CpcaTargetUserList.jsp, CpcaTargetUserRegist.jsp, CpcaTargetUserView.jsp)는 React로 별도 전환. 본 문서는 백엔드 API만 다룸 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-13 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 | Claude (자동 분석) | 최초 작성 (소스 자동 분석) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcaTargetUserController(73줄), CpcaTargetUserService(23), CpcaTargetUserServiceImpl(263), CpcaTargetUserMapper(41), CpcaTargetUserMapper.xml(310줄, SQL 16건), 화면 JSP 3개 · 실사용 URL 9개 |
| 제외 범위 | 첨부파일 공통(FileController — 3.0 공통 문서), 결재 공통(SanctnController — 3.0 공통 문서), GenericController 등 공통 베이스 자체 재설계(공통 문서) |
| 전환 원칙 | 업무 로직·SQL 결과·트랜잭션 경계는 유지, 프레임워크 의존(Generic*·egov RTE·Tiles·SessionAttributes)만 제거 |
| 전제 조건 | DB 스키마(TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER, TB_CPCA_TARGET_DEPT, TB_CPCA_TARGET_DEPT_RSP, TB_CPCA_TARGET_DEPT_HIST, TB_CPCA_TARGET_DEPT_RSHS) 변경 없음 |
| 제약 사항 | 권한 체계(TB_COSY_RSC URL 패턴) 호환, 결재 연계(sanctnAfterCall) 동작 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| TB_CPCA_TARGET_USER_MNG | 내부통제 자율점검 담당자 관리 (C, R, U, D) |
| TB_COSY_PSN_DEPT_HIST | 부서이력 (R) |
| TB_COSY_PSN_USER | 사용자 (R) |
| TB_COSY_CODE | 공통 코드 (R) |
| TB_CPCA_TARGET_USER | 내부통제 자율점검 담당자 (C, R, D) |
| TB_COSY_PSN_USER_HIST | 사용자이력 (R) |
| TB_CPCA_TARGET_DEPT | 준법 대상부서 (C, R, U, D) |
| TB_CPCA_TARGET_DEPT_RSP | 준법 대상부서 직책 (C, R, D) |
| COM_003_001 | 사용자 상태 > 재직 |
| COM_011_001 | 결재문서 상태 > 작성 |
| COM_011_002 | 결재문서 상태 > 회수 |
| COM_011_003 | 결재문서 상태 > 진행 |
| COM_011_004 | 결재문서 상태 > 반려 |
| COM_011_005 | 결재문서 상태 > 완료 |
| COM_023_001 | 업무상태[7단계] > 작성 |
| COM_023_002 | 업무상태[7단계] > 회수 |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 (blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml) | Java 21 LTS | 변경 |  |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 |  |
| 서블릿 API | javax.servlet 3.1 (CpcaTargetUserController.java:L3 import) | jakarta.servlet 6.x | 변경 |  |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 |  |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ starter + 페이징 대체 | 변경 | 6.2 |
| 뷰 | JSP + Tiles3 (tilessub/**, tilespopup/**) | REST API + React | 제거 |  |
| 엑셀 | 이 프로그램 미사용 | - | - |  |
| DB | Oracle | 동일 | 유지 |  |

### 2.2 시스템 구성
공통 기준선과 동일 (WAR 1개, 컨텍스트 경로·세션 클러스터링 확인 필요). 이 프로그램 고유 사항 없음.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpca.targetuser | 준법담당자 등록 | 5 (Controller 1, Service/Impl 2, Mapper 1, VO 1) | VO CpcaTargetUserVO 상속 체인: CpcaTargetUserVO → CpcaTargetDeptVO → CommonVO |
| com.tyli.cpms.cpca.targetdept | CpcaTargetDeptMapper (타 패키지 Mapper 주입) | Mapper | blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetdept/CpcaTargetDeptMapper.java |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller 1 / Service 1 / ServiceImpl 1 / Mapper 1 / VO 1 |
| Controller 수 / URL 수 | 1 / 실사용 9 (전체 25개 노출, 상속 포함) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 16 (select 6, insert 4, update 4, delete 2) | MyBatis |
| JSP 수 | 3 | cpca/targetuser/CpcaTargetUserList.jsp(99줄), cpca/targetuser/CpcaTargetUserRegist.jsp(280줄), cpca/targetuser/CpcaTargetUserView.jsp(127줄) |
| 배치 Job 수 | 0 |  |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess, fdl.property) | 미확인 (WEB-INF/lib 없음) | BaseException, @Mapper, EgovMap 등 | 제거 (Spring/MyBatis 표준) | - | 대체 | 5장 |
| 2 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList 페이징 | PageHelper 또는 SQL OFFSET/FETCH | Boot 호환 | 대체 | 6.2 |
| 3 | javax.servlet-api | 3.1 | Request/Response | jakarta.servlet | Boot 관리 | 변경 |  |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단(확인 필요), Oracle Dialect 커스텀 클래스 | PageHelper / 수동 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| eGov RTE 2.x~3.x | 미확인 | javax 기반, Jakarta 미지원 | 순수 Spring Boot | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 — 이 프로그램 소스에서 비공개 jar 직접 호출 없음 (CpcaTargetUser 소스 import 검색 결과).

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
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CpcaTargetUserMapper 자동 등록 | @MapperScan / mybatis.* | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L13 |
| sql-mapper-config.xml | paginator 플러그인 OracleDialect | PageBounds 페이징 | 페이징 플러그인 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | CpcaTargetUserServiceImpl 적용 | @Transactional (쓰기 메서드 명시) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26,L37 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 해석·예외 화면 | 제거 / @RestControllerAdvice | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L79,L118 |
| layout.xml (Tiles) | `tilessub/**`·`tilespopup/**` → /WEB-INF/jsp/{1}.jsp | 화면 JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42,L48 |

### 4.3 Properties·환경별 설정

이 프로그램 고유 키 없음. Globals.DbType(mapper 경로 oracle) 공통 사용 (공통 기준선).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcaTargetUserVO, CpcaTargetUserService> (사내 공통, eGov 의존) | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetuser/CpcaTargetUserController.java:L23 | list/search/view 등 24개 URL 자동 생성, Tiles 뷰명 계산(filePath "/cpca/targetuser/", suffix "CpcaTargetUser", L26) | 상속 제거, 실사용 9개 기능만 가진 @RestController 작성 | 중 |
| GenericServiceImpl<CpcaTargetUserVO, CpcaTargetUserMapper> → EgovAbstractServiceImpl | 상속 | CpcaTargetUserServiceImpl.java:L21 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | list/view/insert/update/delete 위임, mapper를 ApplicationContext에서 조회 | 일반 @Service + 생성자 주입 | 하 |
| GenericMapper<CpcaTargetUserVO> | 상속 | CpcaTargetUserMapper.java:L13 | GenericMapper 메서드 8개 선언 — XML에 있는 것: list, view, insert, update, delete, updateSttus | 사용 메서드만 선언한 @Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | CpcaTargetUserMapper.java:L9,L12 | MapperConfigurer 스캔 대상 표시 | org.apache.ibatis.annotations.Mapper | 하 |
| @SessionAttributes(types=CpcaTargetUserVO.class) | 애노테이션 | CpcaTargetUserController.java:L22 | 모델 VO를 세션에 저장 | 제거 (Stateless REST) | 하 |
| egovframework.rte.fdl.cmmn.exception.BaseException | throws | CpcaTargetUserController.java:L17,L30,L44, CpcaTargetUserServiceImpl.java:L16,L31,L38,L47,L55,L147,…, CpcaTargetUserMapper.java:L8,L15,L17,L19,L21,L24,… | 공통 예외 | 업무 예외 클래스(RuntimeException 계열) | 하 |
| EgovBizException | catch/throw | CpcaTargetUserController.java:L18,L58, CpcaTargetUserServiceImpl.java:L17,L174 | 업무 예외 | @RestControllerAdvice 공통 오류 응답 | 중 |
| egovframework.rte.psl.dataaccess.util.EgovMap | 사용 | CpcaTargetUserServiceImpl.java:L18,L70,L147,L182,L188,L191,…, CpcaTargetUserMapper.java:L10,L15,L17,L21,L39 | 조회 결과 Map(camelCase 키) | DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovMessageSource / EgovPropertyService / ComDefaultBeanValidator | 주입(부모 필드) | GenericController.java (부모) | 상속 URL의 메시지·검증에 사용 | Spring MessageSource / Bean Validation | 하 |
| PageBounds/PageList (mybatis-paginator) | 사용(부모) | GenericController.java:L144 | 페이지 번호/크기(pageUnit)·정렬·총건수 | page/size/total DTO | 중 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml:L5,L177 | 2개 SQL 결과 (컬럼명 → camelCase 키 자동 변환) | 목록 DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovUserDetailsHelper | 간접(CommonVO 생성 시) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java → cosy/util/CommonUtil.java | suserId 등 세션 사용자 초기화 | SecurityContextHolder 래퍼 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 페이징 렌더링 | ComController `/goPagination.do` | Y(사내) | 준법담당자 등록 화면 | 프론트 렌더링 | CpcaTargetUserList.jsp:L88 |
| 첨부파일 | FileController `/file/fileUpload.do` | Y(사내) | 준법담당자 등록 화면 | 공통 API | CpcaTargetUserRegist.jsp:L50 |
| 전자결재 | SanctnController `/sanctn/incSanctnLine.do` | Y(사내) | 준법담당자 등록 화면 | 공통 API | CpcaTargetUserRegist.jsp:L20 |
| 첨부파일 | FileController `/file/fileList.do` | Y(사내) | 준법담당자 등록 화면 | 공통 API | CpcaTargetUserView.jsp:L41 |
| 전자결재 | SanctnController `/sanctn/incSanctn.do` | Y(사내) | 준법담당자 등록 화면 | 공통 API | CpcaTargetUserView.jsp:L11 |
| 전자결재 후처리 | sanctnAfterCall (GenericService 계약) | Y(사내) | 결재 완료/반려 시 업무 상태 갱신 | 결재 도메인 이벤트/콜백 인터페이스 | CpcaTargetUserServiceImpl.java |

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
| sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml | MyBatis 3 | CpcaTargetUserMapper | 16 (select 6, insert 4, update 4, delete 2) | NVL, ROWNUM, SUBSTR, SYSDATE, TO_CHAR, TO_DATE, \|\| 결합, paginator ROWNUM 래핑 | namespace 유지, EgovMap→DTO, 페이징 방식 교체 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml:L1-L310 |
| sqlmap/mappers/oracle/cpca/targetdept/CpcaTargetDeptMapper.xml (타 패키지) | MyBatis 3 | CpcaTargetDeptMapper | 6 (select 2, insert 2, delete 2) | LISTAGG, MERGE, NVL, SYSDATE, TO_CHAR, \|\| 결합 | namespace 유지, EgovMap→DTO | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetdept/CpcaTargetDeptMapper.xml:L1-L214 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블(CRUD) | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| list | SELECT (EgovMap) | CpcaTargetUserService.userCreate | TB_CPCA_TARGET_USER_MNG(R), TB_COSY_PSN_DEPT_HIST(R), TB_COSY_PSN_USER(R), TB_COSY_CODE(R), TB_CPCA_TARGET_USER(R) | sdeptId, suserId, srchAppnAt, srchSttusCdId, srchWrd | TO_CHAR, \|\| 결합, SUBSTR | 없음 | CpcaTargetUserMapper.xml:L5-L74 |
| view | SELECT (CpcaTargetUserVO) | CpcaTargetUserService.view(GenericServiceImpl 상속) ← modify.do, modifyReg.do, view.do | TB_CPCA_TARGET_USER(R), TB_COSY_PSN_USER(R), TB_CPCA_TARGET_USER_MNG(R), TB_COSY_PSN_DEPT_HIST(R), TB_COSY_CODE(R) | suserId, targetMngId | TO_CHAR, SUBSTR | 없음 | CpcaTargetUserMapper.xml:L76-L120 |
| insert | INSERT | CpcaTargetUserService.insert ← insert.do | TB_CPCA_TARGET_USER_MNG(C) | targetMngId, targetDeptId, targetDeptBgnde, appnAt, targetMngSj, targetMngCn, sanctnId, unityId, sttusCdId, suserId | NVL, SYSDATE, \|\| 결합, SUBSTR | 없음 | CpcaTargetUserMapper.xml:L122-L132 |
| update | UPDATE | CpcaTargetUserService.update ← update.do | TB_CPCA_TARGET_USER_MNG(U) | targetDeptId, targetDeptBgnde, appnAt, targetMngSj, targetMngCn, sanctnId, unityId, sttusCdId, suserId, targetMngId | NVL, SYSDATE | 없음 | CpcaTargetUserMapper.xml:L134-L150 |
| delete | DELETE | CpcaTargetUserService.delete ← delete.do | TB_CPCA_TARGET_USER_MNG(D) | targetMngId | - | 없음 | CpcaTargetUserMapper.xml:L152-L155 |
| updateSttus | UPDATE | CpcaTargetUserService.sanctnAfterCall; CpcaTargetUserService.updateSttus; CpcaTargetUserService.confmAll | TB_CPCA_TARGET_USER_MNG(U) | sttusCdId, confmOpn, suserId, appnAt, targetMngId | NVL, SYSDATE | 없음 | CpcaTargetUserMapper.xml:L157-L167 |
| updateBeforeAppnAt | UPDATE | CpcaTargetUserService.updateBeforeAppnAt | TB_CPCA_TARGET_USER_MNG(U) | targetDeptId, targetMngId | SYSDATE | 없음 | CpcaTargetUserMapper.xml:L168-L177 |
| listTargetUser | SELECT (EgovMap) | CpcaTargetUserService.listTargetUser | TB_CPCA_TARGET_USER(R), TB_COSY_CODE(R), TB_COSY_PSN_USER_HIST(R) | targetMngId | TO_CHAR, TO_DATE | 없음 | CpcaTargetUserMapper.xml:L177-L201 |
| insertTargetUser | INSERT | CpcaTargetUserService.insertTargetUser | TB_CPCA_TARGET_USER(C) | targetMngId, targetUserId, targetUserBgnde, targetSeCdId, appnDe, ofcrkAt, targetUserRm, sortSn | NVL | 없음 | CpcaTargetUserMapper.xml:L201-L209 |
| deleteTargetUser | DELETE | CpcaTargetUserService.update ← update.do; CpcaTargetUserService.delete ← delete.do | TB_CPCA_TARGET_USER(D) | targetMngId | - | 없음 | CpcaTargetUserMapper.xml:L209-L215 |
| currentUserView | SELECT (CpcaTargetUserVO) | CpcaTargetUserService.userCreate | TB_CPCA_TARGET_USER_MNG(R), TB_CPCA_TARGET_USER(R), TB_COSY_PSN_USER(R) | targetDeptId | SUBSTR | 없음 | CpcaTargetUserMapper.xml:L215-L239 |
| targetUserView | SELECT (CpcaTargetUserVO) | CpcaTargetUserService.userCreate | TB_CPCA_TARGET_DEPT(R), TB_CPCA_TARGET_DEPT_RSP(R), TB_COSY_PSN_USER_HIST(R) | targetDeptId | SUBSTR | 없음 | CpcaTargetUserMapper.xml:L239-L259 |
| targetUserMngKeyView | SELECT (CpcaTargetUserVO) | CpcaTargetUserService.userCreate | TB_CPCA_TARGET_USER_MNG(R) | - | NVL, \|\| 결합, SUBSTR | 없음 | CpcaTargetUserMapper.xml:L259-L265 |
| insertMngAuto | INSERT | CpcaTargetUserService.userCreate | TB_CPCA_TARGET_USER_MNG(C) | targetMngId, targetDeptId, targetDeptBgnde, appnAt, targetMngSj, targetMngCn, sanctnId, unityId, sttusCdId, suserId | NVL, SYSDATE | 없음 | CpcaTargetUserMapper.xml:L265-L274 |
| insertTargetUserAuto | INSERT | CpcaTargetUserService.userCreate | TB_CPCA_TARGET_USER(C), TB_CPCA_TARGET_DEPT_RSP(R), TB_COSY_PSN_USER_HIST(R) | targetMngId, targetDeptId | TO_CHAR, SYSDATE, ROWNUM | 없음 | CpcaTargetUserMapper.xml:L274-L294 |
| updateBeforeAppnAtAuto | UPDATE | CpcaTargetUserService.updateBeforeAppnAtAuto | TB_CPCA_TARGET_USER_MNG(U) | targetDeptId, targetMngId | SYSDATE | 없음 | CpcaTargetUserMapper.xml:L295-L303 |

- CpcaTargetUserMapper: GenericMapper에 선언된 duplchk, save는 XML에 없음 → 해당 상속 URL 호출 시 MyBatis BindingException 후 실패 처리. TO-BE에서는 선언 자체를 제거.
- 정렬: CommonVO.sortString이 있으면 PageBounds Order로 ORDER BY 재작성 (GenericServiceImpl.java:L80). 정렬 컬럼이 요청값에서 오므로 화이트리스트 필요 — SQL Injection 점검 대상.
- `${}` 사용: 이 프로그램 Mapper에는 없음 (전수 검색 결과 0건).
- 타 패키지 Mapper 직접 주입: CpcaTargetDeptMapper — 도메인 경계 위반 여부 검토(해당 도메인 서비스 경유로 변경 권장).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpcaTargetUserServiceImpl 전 메서드 (상속 메서드 포함) | 클래스 단위 @Transactional(readOnly = true) + 쓰기 메서드 @Transactional | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 (AOP와 중복) | 하나로 일원화 | GenericServiceImpl.java:L26 |

### 6.4 ID 채번·기타

- selectKey: CpcaTargetUserMapper.insert (CpcaTargetUserMapper.xml:L123) — 키 생성 SQL 유지 또는 시퀀스 전환
- MAX+1 채번: CpcaTargetUserMapper.insert (CpcaTargetUserMapper.xml:L122) — 동시성 충돌 위험, 시퀀스/락 검토
- MAX+1 채번: CpcaTargetUserMapper.targetUserMngKeyView (CpcaTargetUserMapper.xml:L259) — 동시성 충돌 위험, 시퀀스/락 검토

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cpca/targetuser/*")` (CpcaTargetUserController.java:L21). GenericController 상속 포함 25개 URL이 생기며, 화면/메뉴에서 실제 쓰는 것은 9개.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpcaTargetUserController (modifyReg) | /cpca/targetuser/modifyReg.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpca/targetuser/CpcaTargetUserRegist → CpcaTargetUserRegist.jsp — 변경등록화면. 서비스: CpcaTargetUserService.view | CpcaTargetUserView.jsp:L71 (CPS_010202_09) | GET /api/cpca/targetuser/modify-reg | 변경 | CpcaTargetUserController.java:L44 |
| CpcaTargetUserController (상속 delete) | /cpca/targetuser/delete.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CpcaTargetUserService.delete | CpcaTargetUserRegist.jsp:L62 CpcaTargetUserView.jsp:L81 (CPS_010202_08) | DELETE /api/cpca/targetuser/{targetMngId} | 변경 | GenericController.java:L408 |
| CpcaTargetUserController (상속 insert) | /cpca/targetuser/insert.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CpcaTargetUserService.insert | CpcaTargetUserRegist.jsp:L277 (CPS_010202_06) | POST /api/cpca/targetuser | 변경 | GenericController.java:L309 |
| CpcaTargetUserController (상속 list) | /cpca/targetuser/list.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpca/targetuser/CpcaTargetUserList → CpcaTargetUserList.jsp. 서비스: CpcaTargetUserService.list | 메뉴 진입 CpcaTargetUserRegist.jsp:L59 (CPS_010202_01) | GET /api/cpca/targetuser | 변경 | GenericController.java:L144 |
| CpcaTargetUserController (상속 modify) | /cpca/targetuser/modify.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpca/targetuser/CpcaTargetUserRegist → CpcaTargetUserRegist.jsp. 서비스: CpcaTargetUserService.view | CpcaTargetUserView.jsp:L80 (CPS_010202_05) | GET /api/cpca/targetuser/{targetMngId} | 변경 | GenericController.java:L247 |
| CpcaTargetUserController (상속 regist) | /cpca/targetuser/regist.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpca/targetuser/CpcaTargetUserRegist → CpcaTargetUserRegist.jsp | CpcaTargetUserList.jsp:L42 CpcaTargetUserView.jsp:L63 (CPS_010202_04) | 제공하지 않음 (프론트 라우팅, 초기값 필요 시 GET /api/cpca/targetuser/new) | 변경 | GenericController.java:L229 |
| CpcaTargetUserController (상속 list) | /cpca/targetuser/search.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpca/targetuser/CpcaTargetUserList → CpcaTargetUserList.jsp. 서비스: CpcaTargetUserService.list | CpcaTargetUserList.jsp:L33 CpcaTargetUserView.jsp:L62 (CPS_010202_02) | GET /api/cpca/targetuser | 변경 | GenericController.java:L144 |
| CpcaTargetUserController (상속 update) | /cpca/targetuser/update.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CpcaTargetUserService.update | CpcaTargetUserRegist.jsp:L277 (CPS_010202_07) | PUT /api/cpca/targetuser/{targetMngId} | 변경 | GenericController.java:L344 |
| CpcaTargetUserController (상속 view) | /cpca/targetuser/view.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cpca/targetuser/CpcaTargetUserView → CpcaTargetUserView.jsp. 서비스: CpcaTargetUserService.view | CpcaTargetUserList.jsp:L97 (CPS_010202_03) | GET /api/cpca/targetuser/{targetMngId} | 변경 | GenericController.java:L204 |
| GenericController 상속 (미사용) | ajaxDelete.do, ajaxDuplChk.do, ajaxInsert.do, ajaxList.do, ajaxListAll.do, ajaxSave.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxView.do, exceldown.do, exceldownJsp.do, exceldownJxls.do, listAll.do, save.do, searchAll.do, updateSttus.do | - | String/ModelAndView/void | 쓰기 계열은 Mapper SQL 유무에 따라 실패 가능, regist/modify는 JSP 존재 여부에 따름 | JSP·메뉴 리소스에서 호출 없음 (grep 결과) | 제공하지 않음 | 제거 | GenericController.java:L93- |
| (외부) ComController | /goPagination.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpcaTargetUserList.jsp:L88 | 해당 프로그램 API | 변경(타 문서) | ComController.java:L187 |
| (외부) FileController | /file/fileUpload.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpcaTargetUserRegist.jsp:L50 | 해당 프로그램 API | 변경(타 문서) | FileController.java:L44 |
| (외부) SanctnController | /sanctn/incSanctnLine.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpcaTargetUserRegist.jsp:L20 | 해당 프로그램 API | 변경(타 문서) | SanctnController.java:L66 |
| (외부) CpcaTargetDeptController | /cpca/targetdept/popup/list.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpcaTargetUserRegist.jsp:L159 | 해당 프로그램 API | 변경(타 문서) | CpcaTargetDeptController.java:L145 |
| (외부) FileController | /file/fileList.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpcaTargetUserView.jsp:L41 | 해당 프로그램 API | 변경(타 문서) | FileController.java:L81 |
| (외부) SanctnController | /sanctn/incSanctn.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CpcaTargetUserView.jsp:L11 | 해당 프로그램 API | 변경(타 문서) | SanctnController.java:L93 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpca/targetuser/{동작}.do | /api/cpca/targetuser (리소스) |
| 요청 파라미터 | @ModelAttribute CpcaTargetUserVO (CommonVO 전체 필드 바인딩 가능, setDisallowedFields(DISALLOWED_FIELDS) CpcaTargetUserController.java:L68) | 요청 DTO (허용 필드만, @Valid) |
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
| @InitBinder setDisallowedFields(DISALLOWED_FIELDS) | InitBinder | 금지 필드 없음 | /cpca/targetuser/* | DTO 바인딩으로 대체 | CpcaTargetUserController.java:L68 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try/catch EgovBizException·Exception → StringUtil.exceptionMsg 로그 후 삼킴 (상속 메서드) | GenericController.java:L144~ | 조회 실패 시 500/4xx 응답 |
| Controller 자체 try/catch 2곳 | CpcaTargetUserController.java:L58,L60 | @RestControllerAdvice로 일원화 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부파일 조회 | /file/fileList.do 등 공통 FileController | 공통 | 공통 파일 API |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정 따름 (세션 쿠키 유지 여부) |
| CSRF | 쓰기 API(POST/PUT/DELETE) CSRF 토큰 필요 |
| 세션 의존 | @SessionAttributes 제거 (CpcaTargetUserController.java:L22) |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | 공통 결정 | context-security.xml |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN + TB_COSY_AUTH_MENU_RSC. 이 프로그램 등록 URL 9건 (CPS_010202_01, CPS_010202_02, CPS_010202_03, CPS_010202_04, CPS_010202_05, CPS_010202_06, CPS_010202_07, CPS_010202_08 …) | AuthorizationManager에서 동일 테이블 로딩, TO-BE API 경로로 RSC_PTTRN 재등록 | blueit/cpms/src/main/resources/spring/context-security.xml:L109, INSERT_CPSOL_MENU.sql:L498-L506 |
| 세션 사용자 조회 | SQL WHERE에 세션 사용자/부서(#{suserId}/#{sdeptId}) 사용: CpcaTargetUserMapper.list, CpcaTargetUserMapper.view | SecurityContextHolder 래퍼에서 사용자/부서 주입 (요청값 불신) | CommonVO.java, CommonUtil.java |
| 데이터 범위 권한 | 세션 사용자/부서 기준 필터 있음 | 서버 측 강제 유지 | CpcaTargetUserMapper.xml |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬(sortString) 처리 방식 확인 필요 (GenericServiceImpl.java:L80)
- [ ] XSS: HTMLTagFilter 의존 (web.xml:L51). REST 전환 시 출력 이스케이프 책임 결정
- [ ] 과다 바인딩: setDisallowedFields(DISALLOWED_FIELDS) → CommonVO의 suserId 등 세션 유래 필드를 요청 파라미터로 덮어쓸 위험. TO-BE DTO에서 차단
- [ ] 개인정보: 성명 조회 — 개인정보 접속기록/다운로드 사유 기록 대상 여부 확인 필요
- [ ] 미사용 URL 16개(쓰기 계열 포함 가능) 노출 — TB_COSY_RSC 미등록 URL의 egov-security 기본 허용 여부 확인 필요

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cpca/targetuser 패키지에 @Scheduled/Quartz 사용 없음 (검색 결과) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 알림전송(사내 TRSM) | 확인 필요 | 송신 | 알림전송(사내 TRSM) | CpcaTargetUserServiceImpl.java:L12,L214 | 이벤트 | 연계 어댑터로 분리 |  |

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
| NF-001 | 성능 | 준법담당자 등록 목록/조회 응답 | AS-IS 이하 | 동일 조건 비교 측정 |
| NF-002 | 정합성 | 저장/수정/삭제 트랜잭션 원자성 | 부분 반영 0건 | 오류 주입 테스트 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CpcaTargetUserMapper SQL (list, view, insert, update, delete, updateSttus, updateBeforeAppnAt, listTargetUser, insertTargetUser, deleteTargetUser, currentUserView, targetUserView, targetUserMngKeyView, insertMngAuto, insertTar) (@MybatisTest) | 검색조건·분기별 결과 |
| API 비교 테스트 | modifyReg.do, delete.do, insert.do, list.do, modify.do, regist.do AS-IS 모델/JSON vs TO-BE JSON | 건수·값·정렬 일치 |
| SQL 결과 비교 | 페이징(1·마지막 페이지) 결과·총건수 | 100% 일치 |
| 쓰기 검증 | 저장 후 테이블 값·이력 비교 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpcaTargetUserController의 GenericController 상속을 제거하고 실사용 9개 URL 기능만 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 |  |
| REQ-EGV-002 | CpcaTargetUserServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 생성자 주입 @Service로 전환한다 | 5.1 | TC-EGV-002 |  |
| REQ-EGV-003 | CpcaTargetUserMapper의 egov @Mapper·GenericMapper 상속을 MyBatis @Mapper(사용 SQL 16개 메서드)로 전환한다 | 5.1, 6.2 | TC-EGV-003 |  |
| REQ-EGV-004 | BaseException/EgovBizException 의존을 공통 업무 예외로 대체한다 | 5.1, 7.4 | TC-EGV-004 |  |
| REQ-EGV-005 | resultType EgovMap을 DTO로 바꾸되 응답 키(camelCase)를 AS-IS와 동일하게 유지한다 | 5.1, 6.2 | TC-EGV-005 |  |
| REQ-DAT-001 | SQL 16건(select 6, insert 4, update 4, delete 2)을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 |  |
| REQ-DAT-002 | mybatis-paginator PageBounds 페이징을 TO-BE 페이징으로 대체하고 결과·총건수가 같아야 한다 | 6.2, 7.2 | TC-DAT-002 |  |
| REQ-DAT-003 | 정렬(sortString)은 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-DAT-003 |  |
| REQ-DAT-004 | 서비스 트랜잭션 경계를 AS-IS와 동일하게 유지하고 AOP·클래스 @Transactional 중복을 일원화한다 | 6.3 | TC-DAT-004 |  |
| REQ-DAT-005 | MAX+1 채번 SQL의 동시성 충돌을 방지한다 (시퀀스 또는 락) | 6.4 | TC-DAT-005 |  |
| REQ-WEB-001 | /cpca/targetuser/modifyReg.do(변경등록화면) 기능을 `GET /api/cpca/targetuser/modify-reg`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-001 |  |
| REQ-WEB-002 | /cpca/targetuser/delete.do(삭제) 기능을 `DELETE /api/cpca/targetuser/{targetMngId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-002 |  |
| REQ-WEB-003 | /cpca/targetuser/insert.do(등록) 기능을 `POST /api/cpca/targetuser`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-003 |  |
| REQ-WEB-004 | /cpca/targetuser/list.do, /cpca/targetuser/search.do(목록 조회 / 목록 검색) 기능을 `GET /api/cpca/targetuser`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-004 |  |
| REQ-WEB-005 | /cpca/targetuser/modify.do, /cpca/targetuser/view.do(수정 화면 데이터 조회 / 상세 조회) 기능을 `GET /api/cpca/targetuser/{targetMngId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-005 |  |
| REQ-WEB-006 | /cpca/targetuser/update.do(수정) 기능을 `PUT /api/cpca/targetuser/{targetMngId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-006 |  |
| REQ-WEB-007 | 사용처가 없는 URL 16개는 TO-BE에서 제공하지 않는다 (명시 메서드 0개는 사용처 재확인 후) | 7.1 | TC-WEB-007 |  |
| REQ-WEB-008 | @SessionAttributes 세션 저장을 제거한다 | 7.6 | TC-WEB-008 |  |
| REQ-WEB-009 | 화면이 호출하는 타 프로그램/공통 URL(/goPagination.do, /file/fileUpload.do, /sanctn/incSanctnLine.do, /cpca/targetdept/popup/list.do)은 해당 문서의 TO-BE API로 연결한다 | 5.2, 7.1 | TC-WEB-009 |  |
| REQ-SEC-001 | URL 권한(CPS_010202_01, CPS_010202_02, CPS_010202_03, CPS_010202_04 등)을 TO-BE API 경로로 재등록하고 권한 없는 사용자는 403을 받는다 | 8.1 | TC-SEC-001 |  |
| REQ-SEC-002 | 요청 바인딩은 DTO 허용 필드로 제한한다 (suserId 등 세션 유래 필드 바인딩 금지) | 8.2 | TC-SEC-002 |  |
| REQ-SEC-003 | 개인정보(성명) 조회의 접속기록 대상 여부를 결정하고 대상이면 기록한다 | 8.2, 11 | TC-SEC-003 |  |
| REQ-INT-001 | 알림전송(사내 TRSM) 연계(CpcaTargetUserServiceImpl.java:L12,L214)를 연계 어댑터로 분리하고 실패 처리·재시도를 정의한다 | 10 | TC-INT-001 |  |
| REQ-INT-002 | 전자결재 후처리(sanctnAfterCall) 계약을 TO-BE 결재 콜백으로 유지한다 | 5.2 | TC-INT-002 |  |
| REQ-LOG-001 | 예외를 로그 후 삼키는 패턴을 제거하고 오류 응답을 반환한다 | 7.4, 11 | TC-LOG-001 |  |
| REQ-NF-001 | 목록·조회 응답 성능이 AS-IS 이하이어야 한다 | 13 | TC-NF-001 |  |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | EgovMap→DTO 전환 시 응답 키(camelCase) 변경으로 프론트 불일치 | 중 | 중 | 키 매핑 비교 테스트 |  |
| RSK-002 | 페이징 플러그인 교체로 총건수·정렬 차이 | 중 | 중 | SQL 결과 비교 자동화 |  |
| RSK-003 | Generic 상속 제거 시 등록/수정 공통 처리(등록자·일시 세팅 등) 누락 | 상 | 중 | GenericServiceImpl insert/update 동작 목록화 후 이식 |  |
| RSK-004 | 타 도메인 서비스/Mapper 의존으로 전환 순서 제약 | 중 | 중 | 의존 프로그램과 동시 전환 또는 인터페이스 선분리 |  |
| RSK-005 | 결재 후처리 콜백 누락 시 업무 상태 미갱신 | 상 | 중 | 결재 시나리오 통합 테스트 |  |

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

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController 1 / GenericServiceImpl 1 / GenericMapper 1
- [x] EgovMessageSource 사용 0건 / EgovPropertyService 미사용 / EgovIdGnrService 미사용
- [x] `${` 검색: 0건
- [x] DB 종속 문법: SYSDATE, SUBSTR, NVL, TO_CHAR, || 결합, TO_DATE, ROWNUM
- [x] 뷰 반환: modifyReg.do, list.do, modify.do, regist.do, search.do, view.do (Tiles)
- [x] JSON 반환: 없음
- [x] javax.servlet import: CpcaTargetUserController.java:L3
- [x] 파일 업로드 없음 · 엑셀 없음 · 결재 연계 있음
- [x] 배치·연계: 배치 없음 / 연계 알림전송(사내 TRSM)
