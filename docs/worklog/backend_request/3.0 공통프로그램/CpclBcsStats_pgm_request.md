# CpclBcsStats 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.37)

`CpclBcsStatsController` (`@RequestMapping("/cpcl/bcsstats/*")`)는 대외활동 **신고현황**(사전신고·사후신고를 한 행에 나란히 보여주는 조회 전용) 프로그램이다. 현업 메뉴와 관리부서 메뉴가 **같은 JSP(CpclBcsStatsList.jsp)와 같은 SQL**을 쓰고, `srchDeptTy` 값(N=본인 부서·본인, A=전체 중 승인요청 이후)으로 범위만 바뀐다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_060203 | 현업 > 대외활동 관리 > 대외활동 신고현황 | 현업 CPS | 진입 (메뉴 메인 RSC `CPS_060203_01` = /cpcl/bcsstats/list.do) | list.do(진입), search.do, exceldown.do, 페이지 이동 시 search.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/bcsstats/CpclBcsStatsList.jsp:L44, L53, L121 / blueit/cpms/WebContent/js/common.js:L294-300 |
| CPW_060203 | 관리부서 > 대외활동 관리 > 대외활동 신고현황 | 관리부서 CPW | 진입 (메뉴 메인 RSC `CPW_060203_01` = /cpcl/bcsstats/mng/list.do) | mng/list.do(진입), 페이지 이동 시 mng/search.do, **검색 버튼은 search.do, 엑셀은 exceldown.do (현업용 URL)** | 같은 JSP L44, L53 (URL 하드코딩), common.js:L298 (페이지 이동은 location.pathname의 list→search 치환) |

메뉴 정의: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L107 (CPW_060203), L245 (CPS_060203). 리소스 등록: L1302-1304 (CPS_060203_01~03: list, search, exceldown), L1306-1308 (CPW_060203_01~03: mng/list, mng/search, **mng/exceldown**). 메뉴-리소스 연결: L2737-2739, L2741-2743.

이 화면이 다른 프로그램을 호출하는 팝업: `/cpcl/bcsbefore/popup/view.do` (사전신고 보기), `/cpcl/bcsafter/popup/view.do` (사후신고 보기) — CpclBcsStatsList.jsp:L107, L115, L141-151.

### 메뉴별 동작 분기 (같은 JSP·같은 SQL)

| 구분 | CPS_060203 (현업) | CPW_060203 (관리부서) | 분기 근거 | 출처 |
|---|---|---|---|---|
| 진입 URL | /cpcl/bcsstats/list.do (상속 list) | /cpcl/bcsstats/mng/list.do (추가 mngList) | Controller | GenericController.java:L143-164, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsController.java:L43-64 |
| srchDeptTy | VO 기본값 "N" (addReference가 새 VO 생성) | mngList가 `entity.setSrchDeptTy("A")` | VO 기본값 / Controller | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeVO.java:L30, CpclBcsStatsController.java:L53 |
| 조회 범위 (사전·사후 각각) | `(BCS_DEPT_ID=#{sdeptId} OR BCS_USER_ID=#{suserId})` — 상태 무관 | `STTUS_CD_ID IN ('COM_023_005','COM_023_006','COM_023_007')` — 전 부서, 승인요청·승인반려·완료만 | SQL `<choose>` | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsstats/CpclBcsStatsMapper.xml:L70-73, L139-142 |
| 검색 버튼 | /cpcl/bcsstats/search.do | **/cpcl/bcsstats/search.do** (mng/search.do가 아님). JSP hidden `srchDeptTy`(=A)가 다시 전송돼 A 범위 유지 | JSP 하드코딩 + hidden 필드 | CpclBcsStatsList.jsp:L6, L44 |
| 페이지 이동 | /cpcl/bcsstats/search.do | /cpcl/bcsstats/mng/search.do (mngList, A 재설정) | common.js goActionListToSearch | common.js:L294-300 |
| 엑셀 | /cpcl/bcsstats/exceldown.do (N) | **/cpcl/bcsstats/exceldown.do** (hidden srchDeptTy=A로 A 범위). RSC에 등록된 `/cpcl/bcsstats/mng/exceldown.do`는 Controller에 매핑이 없어 호출 시 404 | JSP + RSC 불일치 | CpclBcsStatsList.jsp:L53, INSERT_CPSOL_MENU.sql:L1308, CpclBcsStatsController.java (mng/exceldown 매핑 없음) |
| 상세 팝업 | 사전/사후 popup/view.do | 같음 | 공유 | CpclBcsStatsList.jsp:L141-151 |

### 사전/사후 프로그램 교차 참조 (메뉴별 프로그램 조합)

| 메뉴 | CpclBcsBefore (No.13) | CpclBcsAfter (No.12) | CpclBcsStats (No.37) |
|---|---|---|---|
| CPS_060201 사전신고 | 진입 (CRUD·엑셀) | 호출: save.do (사후신고 복사 등록) | - |
| CPS_060202 사후신고 | 팝업: popup/list·search.do + ajaxView.do (사전신고 선택) | 진입 (CRUD·엑셀) | - |
| CPS_060203 신고현황(현업) | 팝업: popup/view.do | 팝업: popup/view.do | 진입 (list/search/exceldown) |
| CPW_060203 신고현황(관리) | 팝업: popup/view.do | 팝업: popup/view.do | 진입 (mng/list·mng/search) + 현업용 search/exceldown 재사용 |

| 항목 | 내용 | 출처 |
|---|---|---|
| VO 상속 | `CpclBcsStatsVO extends CpclBcsAfterVO extends CpclBcsBeforeVO extends CommonVO` — 필드 추가 없음(10줄). srchDeptTy·검색 필드·조회 결과 필드 모두 사전신고 VO에서 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsVO.java:L6, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterVO.java:L6 |
| SQL 복제 | 현황 SQL의 TA(사전)·TB(사후) 서브쿼리는 사전신고·사후신고 `list` SQL을 복사한 뒤 컬럼에 BF_ 접두어를 붙이고 범위 조건만 `<choose>`로 바꾼 것. 사전/사후 목록 SQL의 검색 조건을 바꾸면 이 SQL도 손으로 맞춰야 함 | CpclBcsStatsMapper.xml:L8-74, L77-143 vs blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsbefore/CpclBcsBeforeMapper.xml:L5-82, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsafter/CpclBcsAfterMapper.xml:L5-86 |
| 상태 코드 의존 | A 범위의 005/006/007은 사전·사후 결재 콜백(005 설정)과 검토 프로그램(006/007 설정)의 상태 규칙에 의존 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsbefore/CpclBcsBeforeServiceImpl.java:L104-119, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsafter/CpclBcsAfterServiceImpl.java:L113-128 |
| Controller 구조 복제 | exceldown 오버라이드 방식, addReference(srchYy), DISALLOWED_FIELDS 빈 배열이 사전·사후 Controller와 같은 패턴 | CpclBcsStatsController.java:L36-41, L66-148 |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclBcsStatsController (사용 메뉴 2개) / 프로그램: CpclBcsStats (CpclBcsStatsController, CpclBcsStatsService, CpclBcsStatsServiceImpl, CpclBcsStatsMapper, CpclBcsStatsVO, CpclBcsStatsMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 1개(CpclBcsStatsList, 두 메뉴 공유)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclBcsStatsController(149줄), CpclBcsStatsService(8줄), CpclBcsStatsServiceImpl(16줄), CpclBcsStatsMapper(11줄), CpclBcsStatsVO(10줄, 부모 VO는 사전·사후 문서), CpclBcsStatsMapper.xml(167줄, SQL 1개) |
| 제외 범위 | 사전·사후 상세 팝업(CpclBcsBefore/CpclBcsAfter 문서), 공통 베이스, 페이지네이션 |
| 전환 원칙 | 조회 로직(사전·사후 FULL OUTER JOIN, 메뉴별 범위) 유지. 메뉴별 범위는 요청 파라미터가 아닌 서버 권한으로 결정 |
| 전제 조건 | DB 스키마 변경 없음 (조회 전용, 쓰기 없음) |
| 제약 사항 | 두 메뉴가 같은 화면을 공유 → TO-BE API는 1벌로 두고 범위만 권한으로 분기 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 신고현황 | 사전신고(BF_ 접두 컬럼)와 연결된 사후신고를 한 행에 표시. 사후신고만 있는 건(BEFORE_AT='N')도 FULL OUTER JOIN으로 별도 행 |
| srchDeptTy | 조회 범위 구분. CpclBcsBeforeVO 기본값 "N"(본인 부서·본인), 관리 메뉴 "A"(전체, 상태 005~007) |
| 업무상태 COM_023 | 001 작성, 002 회수, 003 진행, 004 반려, 005 승인요청, 006 승인반려, 007 완료 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclBcsStatsController.java:L7-8 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| 엑셀 | POI XSSFWorkbook (ExcelUtil, 2단 헤더) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164, L200, L530 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclBcsStatsVO.class)` (CpclBcsStatsController.java:L29) — mngList에서 A로 설정된 VO가 세션에 남고, 이후 search.do/exceldown.do 요청이 세션 VO + hidden srchDeptTy로 범위를 이어받음 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.bcsstats | 대외활동 신고현황 | 5 | ServiceImpl은 생성자만 있음(상속 list 사용) |
| com.tyli.cpms.cpcl.bcsafter / bcsbefore | VO 부모 | - | 상속 |
| sqlmap/mappers/oracle/cpcl/bcsstats | MyBatis XML | 1 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 194줄 | Controller 149, Service 8, ServiceImpl 16, Mapper 11, VO 10 |
| Controller 수 / URL 수 | 1 / 추가 2개(mng/list, mng/search) + 오버라이드 1개(exceldown) + 상속 URL 27개 | 화면 실사용 URL 5개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 1 (select) | 사전·사후 서브쿼리 FULL OUTER JOIN |
| JSP 수 | 1 | CpclBcsStatsList (두 메뉴 공유) |
| 배치 / 전용 설정 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclBcsStatsController.java:L24-25 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclBcsStatsMapper.java:L7-9, CpclBcsStatsMapper.xml:L5 |
| 3 | mybatis-paginator | 미확인 | PageBounds/PageList | PageHelper/직접 | 최신 | 대체 | CpclBcsStatsController.java:L54-55 |
| 4 | Apache POI | 미확인 | 엑셀(2단 헤더) | POI 최신 | 최신 | 변경 | ExcelUtil.java:L50-56 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단. FULL OUTER JOIN 쿼리 전체를 감싸는 COUNT·페이징 SQL 동작 확인 필요 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 비공개 jar import 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | | UTF-8, XSS 치환 (검색어) | 공통 | blueit/cpms/WebContent/WEB-INF/web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` (readOnly 구분 없음) | 조회도 쓰기 트랜잭션 | @Transactional(readOnly=true) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-security.xml | sqlRolesAndUrl (RSC_PTTRN 정규식) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L106-133 |
| tiles/layout.xml | tilessub/** | 뷰 | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.bcs.sttus.info | 대외활동 신고 현황 | 엑셀 파일명·제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1977 |
| message-common.properties | cpw.cl.bcs.before.info / after.info | 대외활동 사전/사후신고 정보 | 엑셀 1단 헤더, 화면 그룹 헤더 | messages.properties | message-common.properties:L1975-1976, CpclBcsStatsList.jsp:L80-81 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclBcsStatsVO, CpclBcsStatsService> | 상속 | CpclBcsStatsController.java:L30 | list/search 상속 + 쓰기 URL까지 상속(대부분 SQL 없음) | 상속 제거, 조회 API 1개 + 엑셀 1개만 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/CpclBcsStatsServiceImpl.java:L10 | list만 사용 | 단순 조회 서비스 | 하 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclBcsStatsMapper.java:L9-10 | 스캔 | MyBatis @Mapper (list만 선언) | 하 |
| EgovMessageSource | 주입(부모) | CpclBcsStatsController.java:L75-134 | 엑셀 헤더 | MessageSource | 하 |
| BaseException / EgovBizException | catch | CpclBcsStatsController.java:L57-61 | 예외 삼킴 | 업무 예외 | 하 |
| PageBounds / PageList | 사용 | CpclBcsStatsController.java:L54-55 | 페이징 | 페이징 DTO | 하 |
| EgovMap | resultType | CpclBcsStatsMapper.xml:L5 | 결과(BF_ 컬럼 camelCase) | 현황 행 DTO (before/after 중첩 구조) | 하 |
| EgovUserDetailsHelper (간접) | 정적 | CommonVO.suserId/sdeptId → N 범위 조건 (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L135) | 범위 | 서버 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 페이지네이션 | /goPagination.do | Y | 목록 | 프론트 페이징 | CpclBcsStatsList.jsp:L121 |
| 엑셀 | ExcelUtil | Y | 2단 헤더(CELL_LABEL_COUNT=2) | 공통 엑셀 모듈 | CpclBcsStatsController.java:L132-140 |
| 결재·첨부 | - | - | 사용 없음 | - | - |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | |
| 메뉴 분기 방식 | URL 2벌(/stats, /stats/mng) / URL 1벌 + 권한으로 범위 결정 | URL 1벌 + 서버 권한 판단 권장 | AS-IS는 hidden 파라미터로 범위가 정해져 위조 가능(8.1) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 기준선 | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/bcsstats/CpclBcsStatsMapper.xml | MyBatis | CpclBcsStatsMapper | 1 | LISTAGG WITHIN GROUP, NVL, TO_CHAR(TO_DATE()), SUBSTR(…,0,6), REPLACE, `\|\|`, FULL OUTER JOIN | EgovMap→DTO, 범위 조건 서버 결정 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/bcsstats/CpclBcsStatsMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TA: TB_CPCL_BCS_BEFORE, _BEFORE_EXMNT, _BEFORE_ATDRN(서브쿼리), TB_COSY_CODE, USER/DEPT_HIST / TB: TB_CPCL_BCS_AFTER, _AFTER_EXMNT, _AFTER_ATDRN, 동일 코드·이력 테이블 | list/search.do, exceldown.do (CPS_060203), mng/list·mng/search.do, search.do, exceldown.do (CPW_060203) | LISTAGG, NVL, TO_CHAR/TO_DATE, SUBSTR(…,0,6), REPLACE | 없음 | `TA FULL OUTER JOIN TB ON TA.BEFORE_ID = TB.BEFORE_ID`. 범위 `<choose>`: srchDeptTy≠A → 본인 부서·본인, 그 외 → 상태 005/006/007 (TA·TB 각각). 기간 조건은 TA·TB 중 하나라도 맞으면 포함(OR). ORDER BY TA.BEFORE_ID DESC — 문자열 정렬이고, Oracle DESC 기본이 NULLS FIRST라 **사전신고 없는 사후신고 행이 맨 앞**에 옴(의도 확인 필요). 서브쿼리 안 주석 `/** WHERE A.STTUS_CD_ID='COM_023_007' */`(L57, L126) 남아 있음 | CpclBcsStatsMapper.xml:L5-166 |

- **결함 의심 — 컬럼 별칭 오타**: TB 서브쿼리 `C2.CODE_NM ASEXMNT_STTUS_CD_NM` (CpclBcsStatsMapper.xml:L104) — `AS` 뒤 공백 누락으로 별칭이 `ASEXMNT_STTUS_CD_NM`이 됨. 사후신고 검토상태명(exmntSttusCdNm)은 결과에 존재하지 않음. 현재 화면·엑셀에서 쓰지 않아 증상은 없음.
- **결함 의심 — 엑셀 날짜 컬럼**: 엑셀 키 `bfUpdDt`·`updDt`가 SQL에서 문자열 변환 없이 DATE 그대로(`A.UPD_DT AS BF_UPD_DT` L29, `A.UPD_DT` L98) 반환. 사전·사후 엑셀은 같은 키가 'YYYY-MM-DD HH24:MI:SS' 문자열. ExcelUtil이 Date를 어떻게 출력하는지 확인 필요.
- **GenericMapper에 있지만 XML에 없는 id**: `view`, `duplchk`, `save`, `insert`, `update`, `updateSttus`, `delete` (7개). 상속 URL view.do, modify.do, ajaxView.do, save.do, insert.do, update.do, delete.do, updateSttus.do, ajax* 쓰기 URL은 모두 BindingException(Controller가 삼킴). TO-BE에서 만들지 않음.
- **SQL Injection 위험 (`${}`)**: 0건 (전수 검색).
- **정렬 파라미터 (확인 필요)**: 헤더 `orderNm`(BF_BCS_DE, BF_BCS_SJ, …, STTUS_CD_NM)이 orderSegment/orderExpr로 전송되어 페이징 플러그인이 ORDER BY 생성 (CpclBcsStatsList.jsp:L84-94, GenericController.java:L792-806). 플러그인 소스 없음.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + 클래스 @Transactional | tx:advice `*` / GenericServiceImpl @Transactional | CpclBcsStatsServiceImpl.list (조회만) | @Transactional(readOnly=true) | context-transaction.xml:L26-38, GenericServiceImpl.java:L26 |
| 쓰기 작업 | 없음 (화면에서 쓰기 호출 없음, 쓰기 SQL 없음) | - | - | |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 조회 전용 (채번 없음) | - | - |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/bcsstats/*")` (CpclBcsStatsController.java:L28). 뷰 `tilessub/cpcl/bcsstats/CpclBcsStatsList` (두 메뉴 공통).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list (addReference: srchYy=현재연도, srchDeptTy 기본 N) | /cpcl/bcsstats/list.do | GET/POST | String(뷰) | CpclBcsStatsList | 메뉴 진입 (CPS_060203) | GET /api/cpcl/bcs/stats?page&size&srchBgnym&srchEndym&srchTy&srchWrd&srchUdstdprcpColsnAt (범위는 서버가 권한으로 결정) | 변경 | GenericController.java:L143-164, CpclBcsStatsController.java:L36-41 |
| 상속 search | /cpcl/bcsstats/search.do | GET/POST | String(뷰) | 동일 — 범위는 요청의 srchDeptTy(hidden)를 그대로 사용 | 검색 버튼 (**CPS_060203, CPW_060203 둘 다**), CPS 페이지 이동 | 위와 동일 | 변경 | CpclBcsStatsList.jsp:L6, L44 |
| **추가** mngList | /cpcl/bcsstats/mng/list.do | GET/POST | String(뷰) | 같은 List 뷰, srchDeptTy="A" 강제 | 메뉴 진입 (CPW_060203) | 위 API (관리부서 권한이면 전체 범위) | 변경 | CpclBcsStatsController.java:L43-64 |
| **추가** mngList | /cpcl/bcsstats/mng/search.do | GET/POST | String(뷰) | 동일 (addReference 미호출, A 강제) | 페이지 이동 (CPW_060203) | 위와 동일 | 변경 | CpclBcsStatsController.java:L43, common.js:L294-300 |
| **오버라이드** exceldown | /cpcl/bcsstats/exceldown.do | POST | void | xlsx, 26컬럼(사전 13 + 사후 13), 2단 헤더, service.list(entity) 전체 — srchDeptTy를 서버에서 설정하지 않고 요청값 사용 | 엑셀 버튼 (CPS_060203, CPW_060203) | GET /api/cpcl/bcs/stats/excel (범위는 서버 결정) | 변경 | CpclBcsStatsController.java:L66-141, CpclBcsStatsList.jsp:L53 |

- 다른 Controller 팝업: `/cpcl/bcsbefore/popup/view.do`, `/cpcl/bcsafter/popup/view.do` (각 문서 7.1).
- 공통 include: `/goPagination.do` (CpclBcsStatsList.jsp:L121).
- **RSC 등록만 있고 매핑 없는 URL**: `/cpcl/bcsstats/mng/exceldown.do` (CPW_060203_03, INSERT_CPSOL_MENU.sql:L1308) — Controller에 없음. 화면도 호출하지 않음.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do | 목록 | 동작함 (srchDeptTy 요청값으로 범위 결정 — 리소스 미등록이라 메뉴 권한 없이 호출 가능) | 제거 |
| view.do, modify.do, ajaxView.do | 상세 | XML `view` 없음 → 실패. view/regist 뷰 JSP(CpclBcsStatsView/Regist)도 없음 | 제거 |
| regist.do | 등록화면 | CpclBcsStatsRegist.jsp 없음 → 뷰 오류 | 제거 |
| save.do, insert.do, update.do, updateSttus.do, delete.do, ajaxSave/Insert/Update/UpdateSttus/Delete.do, ajaxDuplChk.do | 쓰기 | XML 없음 → 실패 | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 미사용 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/bcsstats/{list,search,exceldown}.do + /mng/{list,search}.do | GET /api/cpcl/bcs/stats, GET /api/cpcl/bcs/stats/excel — 메뉴 공통 1벌 |
| 범위 결정 | 요청 파라미터 srchDeptTy (hidden) | 서버: 관리부서 권한(CPW_060203) 보유 시 전체(005~007), 아니면 본인 부서·본인. 프론트가 범위를 보내지 않음. 관리부서 사용자가 현업 메뉴로 들어올 때의 범위는 미결 사항 |
| 응답 형식 | Tiles JSP(rowspan으로 사전 6컬럼 병합) | 행 DTO `{ before:{…}, after:{…} }` 또는 평면 BF_ 구조 — 프론트와 합의 |
| 페이징 | PageBounds(pageUnit=20) | page, size, totalCount (사전 1건에 사후 N건이면 N행으로 집계됨을 명시) |
| 기존 URL 호환 | | 병행 기간 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 확인, selectedMenuId, 시스템 로그(exceldown.do COM_004_008) | *.do | Interceptor/AOP | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L63, L127-160 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | srchDeptTy, suserId, sdeptId 모두 바인딩 | 이 Controller | 검색조건 DTO에 범위·사용자 필드 없음 | CpclBcsStatsController.java:L143-148 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice |
| mngList try/catch 삼킴 | 실패 시 빈 목록으로 정상 응답 (CpclBcsStatsController.java:L57-61) | 예외 전파 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 업로드·첨부 | 해당 없음 (검색 결과 없음) | - | - |
| 엑셀 다운로드 | 오버라이드 exceldown → ExcelUtil.excelDownload. CELL_MAP_KEY 26개(bfBcsDe…bfSttusCdNm, bcsDe…sttusCdNm), CELL_LABEL_1(그룹: 사전/사후 정보), CELL_LABEL_2(컬럼명), CELL_LABEL_COUNT=2. 페이징 없이 전체 | 건수 제한 없음. A 범위면 전 부서 데이터 | SXSSF 스트리밍, 2단 헤더 유지, 날짜 컬럼 형식 통일(6.2), 범위 서버 결정 (CpclBcsStatsController.java:L66-141, ExcelUtil.java:L530) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 공통 결정 따름 |
| 세션 상태 | @SessionAttributes(CpclBcsStatsVO) 제거 — 범위가 세션·hidden 값으로 이어지는 구조 제거 |
| 팝업 | 사전/사후 상세는 React 모달에서 각 상세 API 호출 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | CPS_060203: list.do, search.do, exceldown.do (SECU_AT=Y) / CPW_060203: mng/list.do, mng/search.do, mng/exceldown.do (SECU_AT=Y) | 신규 API 권한 등록 (조회: CPS_060203 또는 CPW_060203) | INSERT_CPSOL_MENU.sql:L1302-1308, L2737-2743 |
| **메뉴-URL 불일치** | CPW 화면이 검색·엑셀에 CPS용 URL(search.do, exceldown.do)을 호출 → CPW_060203 권한만 있고 CPS_060203 권한이 없는 사용자는 검색·엑셀이 접근거부됨. 초기 데이터에서는 관리 역할(ROLE_ADMIN/MANAGE/CNFIT)이 CPS 메뉴도 가짐 | TO-BE API 1벌, 두 메뉴 권한 모두 허용 | CpclBcsStatsList.jsp:L44, L53, INSERT_CPSOL_MENU.sql:L3112-3125 |
| **데이터 권한 위조 (hidden srchDeptTy)** | CPS 사용자가 /cpcl/bcsstats/search.do 또는 exceldown.do에 `srchDeptTy=A`를 보내면 전 부서의 승인요청·승인반려·완료 사전·사후신고(참석자 실명 포함) 조회·엑셀 다운로드 가능. 서버가 메뉴·권한을 확인하지 않음 | 범위를 서버 권한으로만 결정 | CpclBcsStatsList.jsp:L6, CpclBcsStatsMapper.xml:L70-73, L139-142, CpclBcsStatsController.java:L66-141 |
| 사용자 ID 위조 | suserId/sdeptId 바인딩으로 N 범위의 기준 부서 변경 가능 (확인 필요) | DTO 제한 | CpclBcsStatsController.java:L143-148, CommonVO.java:L577-614 |
| 미등록 상속 URL | listAll.do, ajaxList.do, ajaxListAll.do는 리소스 미등록 → 로그인만으로 호출, srchDeptTy=A 가능 | 만들지 않음 | context-security.xml:L106-133 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] 범위 파라미터(srchDeptTy) 위조로 타 부서 데이터 조회·엑셀 (8.1) — **최우선**
- [ ] 메뉴-URL 불일치(CPW가 CPS URL 사용, mng/exceldown.do 매핑 없음)
- [ ] 미등록 상속 URL(ajaxList.do 등)
- [ ] 개인정보: 참석자 실명·ID 목록(LISTAGG)이 전 부서 범위로 엑셀 다운로드됨 — 다운로드 사유·접속기록 필요 여부 확인
- [ ] XSS: 출력 `<c:out>` (CpclBcsStatsList.jsp:L101-115). TO-BE는 React 이스케이프

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcl/bcsstats에 @Scheduled, Quartz, JobLauncher 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/bcsstats/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | 결재(sanctn)·메일·HTTP 연계 호출 없음 (검색 0건). 결재 상태는 사전·사후 프로그램이 갱신한 STTUS_CD_ID를 읽기만 함 | - | - | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (CpclBcsStatsController.java:L58-60) | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog (list/search/exceldown) | 감사 로그 이관. 관리부서 전체 범위 엑셀은 별도 감사 대상 검토 |
| 개인정보 접속기록 | 참석자 실명 전 부서 조회 — 대상 여부 확인 필요 | |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 현황 목록(전 부서 A 범위) 응답 시간 | AS-IS 이하 (FULL OUTER JOIN + 행당 서브쿼리 4개, 페이징 COUNT가 전체 조인) | 운영 규모 데이터 부하 테스트 |
| NF-002 | 성능 | 엑셀(전체) 메모리 | 스트리밍으로 OOM 없음 | 대량 데이터 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 범위 결정 로직(현업/관리부서), 기간 OR 조건, 사후신고 단독 행 | 분기 100% |
| API 비교 테스트 | CPS_060203(N), CPW_060203(A) 각각 목록·페이지·엑셀 결과를 AS-IS와 비교 | 데이터 일치 |
| SQL 결과 비교 | list 1개, 정렬(NULLS FIRST 포함) | 100% 일치 또는 승인된 차이 |
| 통합 테스트 | 사전/사후 상세 팝업 호출, 두 메뉴 권한별 접근 | 시나리오 통과 |
| 보안 점검 | srchDeptTy 위조 차단 확인 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 조회·엑셀 API만 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속을 제거하고 readOnly 조회 서비스로 만든다 | 5.1, 6.3 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·egov @Mapper·egov 예외·EgovMessageSource를 표준으로 바꾼다 | 5.1 | TC-EGV-003 | |
| REQ-DAT-001 | 현황 SQL(list)을 이관하고 두 범위(N, A)의 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 별칭 오타(ASEXMNT_STTUS_CD_NM)를 수정하고 엑셀 날짜 컬럼(bfUpdDt, updDt) 형식을 사전·사후 엑셀과 같게 맞춘다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 정렬 규칙(BEFORE_ID 문자열/숫자, 사후신고 단독 행 NULLS FIRST 위치)을 업무 확인 후 확정한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 사전·사후 목록 SQL과 공유하는 검색 조건(기간, sj/cn/userNm/deptNm, 이해상충여부)을 공통 조건 조각으로 관리한다 | 공유 현황(SQL 복제) | TC-DAT-004 | |
| REQ-WEB-001 | 현황 조회 API를 메뉴 공통 1벌(GET /api/cpcl/bcs/stats)로 만들고 기간·검색유형·검색어·이해상충여부·페이징을 지원한다 | 7.1, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | 엑셀 API는 26컬럼·2단 헤더·파일명(cpw.cl.bcs.sttus.info)을 유지하고 스트리밍으로 생성한다 | 7.5 | TC-WEB-002 | |
| REQ-WEB-003 | 상속 미사용 URL(view, regist, modify, save, insert, update, delete, updateSttus, ajax*, listAll, exceldownJxls/Jsp)과 매핑 없는 mng/exceldown 리소스는 TO-BE에 만들지 않고 권한 데이터에서도 정리한다 | 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 현황 행에서 사전·사후 상세를 여는 기능은 CpclBcsBefore/CpclBcsAfter의 메뉴 공통 상세 API를 사용한다 | 공유 현황 | TC-WEB-004 | |
| REQ-SEC-001 | 조회 범위는 요청 파라미터가 아니라 서버 권한으로 결정한다 (CPW_060203 권한: 전 부서 상태 005~007 / 그 외: 본인 부서·본인 전 상태) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 조회·엑셀 API 권한은 CPS_060203 또는 CPW_060203 보유 시 허용하고, AS-IS의 메뉴-URL 불일치(CPW가 CPS URL 사용)를 해소한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | suserId/sdeptId는 인증 정보로만 정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-004 | |
| REQ-LOG-001 | 전 부서 범위 엑셀 다운로드는 감사 로그(사용자·메뉴·조건)를 남긴다 | 11 | TC-LOG-001 | |
| REQ-NF-001 | 전 부서 범위 목록·엑셀이 운영 데이터량에서 AS-IS 이하 응답 시간을 낸다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 범위 분기**: 두 메뉴가 같은 SQL·JSP를 쓰고 범위가 hidden srchDeptTy 하나로 갈림. 현업용으로 SQL 조건을 바꾸면(예: 상태 필터 추가) 관리부서 목록이 바뀌고, 관리용 `<otherwise>` 상태 목록을 바꾸면 현업 위조 경로의 노출 범위도 바뀜. JSP에서 hidden 필드를 지우면 CPW 검색·엑셀이 현업 범위(N)로 떨어짐 | 상 | 중 | 서버 권한 기반 범위(REQ-SEC-001)와 메뉴별 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — URL 공유**: CPW 화면이 CPS용 search.do·exceldown.do를 호출. CPS 리소스 권한을 정리하거나 search.do 동작을 현업 전용으로 바꾸면 관리부서 검색·엑셀이 깨짐 | 상 | 중 | REQ-SEC-002 | |
| RSK-003 | **공유로 인한 변경 영향 — 사전·사후 의존**: 사전·사후 목록 SQL 복제, VO 상속(CpclBcsAfterVO→CpclBcsBeforeVO), 상세 팝업 URL, 상태 코드(005~007)에 의존. 사전·사후 프로그램 변경 시 현황이 조용히 틀어짐 | 중 | 중 | REQ-DAT-004, 계약 테스트 | |
| RSK-004 | srchDeptTy 위조로 전 부서 개인정보(참석자 실명) 유출 | 상 | 중 | REQ-SEC-001 즉시 적용 | |
| RSK-005 | 페이징 플러그인이 FULL OUTER JOIN 쿼리를 감싸는 방식 재현 실패로 건수 불일치 | 중 | 중 | SQL 로그 비교 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 관리부서 사용자가 현업 메뉴(CPS_060203)로 들어올 때의 범위 (본인 부서 / 전체) | 7.2 | 업무 담당 | | 미결 | |
| 3 | 관리부서 범위에 승인요청(005)·승인반려(006)를 포함하는 것이 맞는지 (SQL 주석에는 007만 남아 있음) | 6.2 | 업무 담당 | | 미결 | |
| 4 | 운영 권한 데이터에서 CPW_060203 사용자가 CPS_060203 리소스 권한을 갖는지 | 8.1 | 운영팀 | | 미결 | |
| 5 | 사후신고 단독 행 정렬 위치, ID 정렬 방식 | 6.2 | 업무 담당 | | 미결 | |
| 6 | ExcelUtil의 Date 셀 출력 형식 | 6.2 | 개발팀 | | 미결 | |
| 7 | 라이브러리 버전 | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclBcsStatsController extends GenericController (list.do + mng/list.do) | BcsStatsController (@RestController, GET /api/cpcl/bcs/stats, /excel) |
| srchDeptTy hidden 파라미터 + mngList의 setSrchDeptTy("A") | 서버 권한 기반 Scope 결정 (SecurityContext의 메뉴 권한) |
| CpclBcsStatsServiceImpl extends GenericServiceImpl | BcsStatsQueryService (@Transactional(readOnly=true)) |
| CpclBcsStatsVO extends CpclBcsAfterVO (필드 0개) | 검색조건 DTO + 현황 행 DTO |
| resultType EgovMap (BF_ 접두 평면 구조) | 현황 행 DTO |
| Tiles List 뷰 (rowspan 병합) | 제거 (React에서 병합 표시) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접)
- [x] PageBounds, EgovBizException, BaseException, EgovMap
- [x] import javax.servlet
- [x] `${` 검색: 0건
- [x] Oracle 종속: LISTAGG, NVL, TO_CHAR, TO_DATE, SUBSTR(…,0,6), REPLACE
- [x] 뷰 반환: list/mngList (같은 뷰)
- [x] 배치·연계 0건, 결재·첨부 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 현황 행 DTO·검색 DTO, Mapper XML 이관(별칭 오타·날짜 형식 정리)
2. 서버 권한 기반 범위 결정 로직 + readOnly 조회 서비스
3. REST Controller (조회·엑셀, 권한 CPS_060203/CPW_060203)
4. 사전/사후 상세 팝업 연동, 두 메뉴 회귀 테스트
5. AS-IS 비교 테스트 (N/A 범위 각각)
