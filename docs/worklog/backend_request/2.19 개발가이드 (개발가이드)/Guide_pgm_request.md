# Guide 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 182 | DEV_010100 | 가이드 /dev/guide/list.do | /dev/guide/list.do | - | 진입: GuideController /  └  / - (본 문서) · 호출: JobAtpnController · 호출: CodeController |

- 메뉴 등록: blueit/cpms/DATABASE/ETC/10.INSERT/00.INSERT_DEV_MENU.sql:L24 (DEV_010100 '')
- 리소스(URL 권한) 등록: blueit/cpms/DATABASE/ETC/10.INSERT/00.INSERT_DEV_MENU.sql L34 (DEV_010100_01 list.do), 메뉴-리소스 매핑 L51
- 이 프로그램의 역할: 메뉴 DEV_010100에서 **진입** (메뉴 진입 URL 처리)
- 같은 메뉴의 다른 프로그램: 호출 [JobAtpn_pgm_request.md](<../3.0 공통프로그램/JobAtpn_pgm_request.md>) (공유), 호출 [Code_pgm_request.md](<../3.0 공통프로그램/Code_pgm_request.md>) (공유) — 자체 상세는 각 문서에서 다룸.
- 소스 파일:
  - blueit/cpms/src/main/java/com/tyli/cpms/dev/guide/web/: GuideController.java (52줄)
  - JSP: WebContent/WEB-INF/jsp/dev/guide/ChartList.jsp (242줄), WebContent/WEB-INF/jsp/dev/guide/EChartList.jsp (1536줄), WebContent/WEB-INF/jsp/dev/guide/GuideList.jsp (669줄)

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) — 본 문서 ID는 이 프로그램 범위 안에서만 유일 (문서 접두: Guide) |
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
| 대상 시스템 | 가이드 /dev/guide/list.do (DEV_010100) / 프로그램: Guide (GuideController) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (작성 시점 최신 버전 확인 필요) |
| 프론트엔드 연계 | JSP(ChartList.jsp, EChartList.jsp, GuideList.jsp)는 React로 별도 전환. 본 문서는 백엔드 API만 다룸 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-13 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 | Claude (자동 분석) | 최초 작성 (소스 자동 분석) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | GuideController(52줄), 화면 JSP 3개 · 실사용 URL 3개 |
| 제외 범위 | GenericController 등 공통 베이스 자체 재설계(공통 문서) |
| 전환 원칙 | 조회 로직·SQL 결과는 유지, 프레임워크 의존(Generic*·egov RTE·Tiles·SessionAttributes)만 제거 |
| 전제 조건 | DB 스키마(해당 없음) 변경 없음 |
| 제약 사항 | 권한 체계(TB_COSY_RSC URL 패턴) 호환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 (blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml) | Java 21 LTS | 변경 |  |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 |  |
| 서블릿 API | javax.servlet 3.1 (GuideController.java:L4 import) | jakarta.servlet 6.x | 변경 |  |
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
| com.tyli.cpms.dev.guide.web | 가이드 /dev/guide/list.do | 1 (Controller 1, Service/Impl 0, Mapper 0, VO 0) | Generic 미상속 |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 이 Controller는 미상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 1 | Controller 1 / Service 0 / ServiceImpl 0 / Mapper 0 / VO 0 |
| Controller 수 / URL 수 | 1 / 실사용 3 (전체 3개 노출) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 0 / 0 (-) | MyBatis |
| JSP 수 | 3 | dev/guide/ChartList.jsp(242줄), dev/guide/EChartList.jsp(1536줄), dev/guide/GuideList.jsp(669줄) |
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

해당 없음 — 이 프로그램 소스에서 비공개 jar 직접 호출 없음 (Guide 소스 import 검색 결과).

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
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | Mapper 자동 등록 | @MapperScan / mybatis.* | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L13 |
| sql-mapper-config.xml | paginator 플러그인 OracleDialect | PageBounds 페이징 | 페이징 플러그인 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | - 적용 | @Transactional(readOnly=true) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26,L37 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 해석·예외 화면 | 제거 / @RestControllerAdvice | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L79,L118 |
| layout.xml (Tiles) | `tilessub/**`·`tilespopup/**` → /WEB-INF/jsp/{1}.jsp | 화면 JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42,L48 |

### 4.3 Properties·환경별 설정

이 프로그램 고유 키 없음. Globals.DbType(mapper 경로 oracle) 공통 사용 (공통 기준선).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| @Controller (GenericController 미상속, 부모: 없음) | 애노테이션 | blueit/cpms/src/main/java/com/tyli/cpms/dev/guide/web/GuideController.java:L18 | 개별 @RequestMapping 메서드 | @RestController + DTO | 중 |
| egovframework.rte.fdl.cmmn.exception.BaseException | throws | GuideController.java:L14,L27,L34,L41 | 공통 예외 | 업무 예외 클래스(RuntimeException 계열) | 하 |
| EgovUserDetailsHelper | 간접(CommonVO 생성 시) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java → cosy/util/CommonUtil.java | suserId 등 세션 사용자 초기화 | SecurityContextHolder 래퍼 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

해당 없음 — 공통 컴포넌트 직접 호출 없음 (JSP·Controller 검색 결과).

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

해당 없음 — 이 프로그램은 Mapper를 직접 사용하지 않음.

SQL id별 상세

해당 없음.

- 정렬: CommonVO.sortString이 있으면 PageBounds Order로 ORDER BY 재작성 (GenericServiceImpl.java:L80). 정렬 컬럼이 요청값에서 오므로 화이트리스트 필요 — SQL Injection 점검 대상.
- `${}` 사용: 이 프로그램 Mapper에는 없음 (전수 검색 결과 0건).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | - 전 메서드 (상속 메서드 포함) | 클래스 단위 @Transactional(readOnly = true) | context-transaction.xml:L26,L37 |

### 6.4 ID 채번·기타

해당 없음 — 조회 전용 프로그램, insert SQL 없음.

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/dev/guide/*")` (GuideController.java:L17). 명시적 URL 3개 중 화면/메뉴에서 실제 쓰는 것은 3개.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| GuideController (guideList) | /dev/guide/list.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | dev/guide/GuideList → GuideList.jsp — 개발가이드 | 메뉴 진입 ChartList.jsp:L10 EChartList.jsp:L9 GuideList.jsp:L54 (DEV_010100_01) | GET /api/dev/guide | 변경 | GuideController.java:L27 |
| GuideController (chartList) | /dev/guide/chart.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | dev/guide/ChartList → ChartList.jsp — 차트 | ChartList.jsp:L11 EChartList.jsp:L10 GuideList.jsp:L55 | GET /api/dev/guide/chart | 변경 | GuideController.java:L34 |
| GuideController (eChartList) | /dev/guide/eChart.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | dev/guide/EChartList → EChartList.jsp — E차트 | ChartList.jsp:L12 EChartList.jsp:L11 GuideList.jsp:L56 | GET /api/dev/guide/e-chart | 변경 | GuideController.java:L41 |
| (외부) - | /cosy/log/ajaxDailyLogStatsList2.do | - | - | 타 프로그램 기능 | EChartList.jsp:L976 | 제거(프론트) | 제거 |  |
| (외부) - | /cosy/log/ajaxStatsList1.do | - | - | 타 프로그램 기능 | EChartList.jsp:L608 | 제거(프론트) | 제거 |  |
| (외부) JobAtpnController | /cobz/jobatpn/incView.do | - | String(Tiles 뷰) | 타 프로그램 기능 | GuideList.jsp:L408 | 해당 프로그램 API | 변경(타 문서) | JobAtpnController.java:L86 |
| (외부) CodeController | /cosy/code/ajaxListAll.do | - | JSON(jsonView) | 타 프로그램 기능 | GuideList.jsp:L522, GuideList.jsp:L555 | 해당 프로그램 API | 변경(타 문서) | CodeController.java (상속 ajaxListAll) |
| (외부) JobAtpnController | /cobz/jobatpn/ajaxString.do | - | JSON(jsonView) | 타 프로그램 기능 | GuideList.jsp:L416 | 해당 프로그램 API | 변경(타 문서) | JobAtpnController.java:L130 |
| (외부) - | /cobz/jobform/incView.do | - | - | 타 프로그램 기능 | GuideList.jsp:L428 | 제거(프론트) | 제거 |  |
| (외부) - | /cobz/jobintrcn/incView.do | - | - | 타 프로그램 기능 | GuideList.jsp:L453, GuideList.jsp:L538 | 제거(프론트) | 제거 |  |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /dev/guide/{동작}.do | /api/dev/guide (리소스) |
| 요청 파라미터 | @ModelAttribute VO (CommonVO 전체 필드 바인딩 가능, setDisallowedFields(DISALLOWED_FIELDS) GuideController.java:L47) | 요청 DTO (허용 필드만, @Valid) |
| 응답 형식 | ModelMap → JSP | `{ code, message, data }` + DTO |
| 오류 응답 | 예외 로그 후 빈 목록/실패 메시지로 화면 표시 (GenericController try/catch) | HTTP 상태 + 오류 바디 |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) + pageTotalCnt | page, size, total, sort(화이트리스트) |
| 날짜 형식 | VO 문자열 필드 | 동일 문자열 유지 또는 LocalDate (프론트 협의) |
| 기존 URL 호환 | .do | 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 처리(메뉴·세션 등, 상세 공통 문서) | *.do | 공통 문서 결정 따름 | dispatcher-servlet.xml:L40 |
| EgovBindingInitializer | WebBindingInitializer | 바인딩 | 전체 | Formatter 등록 | dispatcher-servlet.xml:L27 |
| @InitBinder setDisallowedFields(DISALLOWED_FIELDS) | InitBinder | 금지 필드 없음 | /dev/guide/* | DTO 바인딩으로 대체 | GuideController.java:L47 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try/catch 없는 메서드(guideList, chartList, eChartList) → BaseException 전파 → SimpleMappingExceptionResolver 오류 JSP | dispatcher-servlet.xml:L79 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 이 프로그램은 업로드·엑셀 없음 (Controller/ServiceImpl/JSP 검색 결과) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정 따름 (세션 쿠키 유지 여부) |
| CSRF | 조회 전용 — GET 전환 시 CSRF 영향 없음 |
| 세션 의존 | @SessionAttributes 없음 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | 공통 결정 | context-security.xml |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN + TB_COSY_AUTH_MENU_RSC. 이 프로그램 등록 URL 1건 (DEV_010100_01) | AuthorizationManager에서 동일 테이블 로딩, TO-BE API 경로로 RSC_PTTRN 재등록 | blueit/cpms/src/main/resources/spring/context-security.xml:L109, 00.INSERT_DEV_MENU.sql:L34 |
| 세션 사용자 조회 | 이 프로그램은 조회 SQL에서 세션 사용자로 데이터를 필터링하지 않음 (등록자 기록용 suserId만 사용 가능) | SecurityContextHolder 래퍼에서 사용자/부서 주입 (요청값 불신) | CommonVO.java, CommonUtil.java |
| 데이터 범위 권한 | 없음 (메뉴 권한만으로 전체 데이터 접근) | 현행 유지 여부 확인 필요 |  |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬(sortString) 처리 방식 확인 필요 (GenericServiceImpl.java:L80)
- [ ] XSS: HTMLTagFilter 의존 (web.xml:L51). REST 전환 시 출력 이스케이프 책임 결정
- [ ] 과다 바인딩: setDisallowedFields(DISALLOWED_FIELDS) → CommonVO의 suserId 등 세션 유래 필드를 요청 파라미터로 덮어쓸 위험. TO-BE DTO에서 차단

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | dev/guide/web 패키지에 @Scheduled/Quartz 사용 없음 (검색 결과) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | HttpURLConnection/RestTemplate/메일/Socket 사용 없음 (검색 결과) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | StringUtil.exceptionMsg로 예외만 로그 (GenericController) | SLF4J + 공통 예외 처리 |
| 개인정보 접속기록 | 이 프로그램에서 별도 기록 없음 (Controller/ServiceImpl 검색 결과) — 공통 Interceptor 기록 여부 확인 필요 | 대상 아님(개인정보 컬럼 미조회) — 공통 정책 따름 |
| SQL 로그 | 공통 설정 | 공통 |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일 (Eclipse 동적 웹 프로젝트, pom.xml 없음 → Maven/Gradle 신규 구성). 이 프로그램 고유 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 가이드 /dev/guide/list.do 목록/조회 응답 | AS-IS 이하 | 동일 조건 비교 측정 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | Service SQL (-) (@MybatisTest) | 검색조건·분기별 결과 |
| API 비교 테스트 | list.do, chart.do, eChart.do AS-IS 모델/JSON vs TO-BE JSON | 건수·값·정렬 일치 |
| SQL 결과 비교 | 페이징(1·마지막 페이지) 결과·총건수 | 100% 일치 |
| 권한 검증 | RSC 권한별 접근 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GuideController(@Controller)를 @RestController + 요청/응답 DTO로 전환한다 | 5.1, 7.1 | TC-EGV-001 |  |
| REQ-EGV-002 | BaseException/EgovBizException 의존을 공통 업무 예외로 대체한다 | 5.1, 7.4 | TC-EGV-002 |  |
| REQ-DAT-001 | SQL 0건(-)을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 |  |
| REQ-DAT-002 | mybatis-paginator PageBounds 페이징을 TO-BE 페이징으로 대체하고 결과·총건수가 같아야 한다 | 6.2, 7.2 | TC-DAT-002 |  |
| REQ-DAT-003 | 정렬(sortString)은 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-DAT-003 |  |
| REQ-DAT-004 | 서비스 트랜잭션은 readOnly로 일원화한다 (AOP + 클래스 @Transactional 중복 제거) | 6.3 | TC-DAT-004 |  |
| REQ-WEB-001 | /dev/guide/list.do(개발가이드) 기능을 `GET /api/dev/guide`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-001 |  |
| REQ-WEB-002 | /dev/guide/chart.do(차트) 기능을 `GET /api/dev/guide/chart`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-002 |  |
| REQ-WEB-003 | /dev/guide/eChart.do(E차트) 기능을 `GET /api/dev/guide/e-chart`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-003 |  |
| REQ-WEB-004 | 화면이 호출하는 타 프로그램/공통 URL(/cosy/log/ajaxDailyLogStatsList2.do, /cosy/log/ajaxStatsList1.do, /cobz/jobatpn/incView.do, /cosy/code/ajaxListAll.do)은 해당 문서의 TO-BE API로 연결한다 | 5.2, 7.1 | TC-WEB-004 |  |
| REQ-SEC-001 | URL 권한(DEV_010100_01)을 TO-BE API 경로로 재등록하고 권한 없는 사용자는 403을 받는다 | 8.1 | TC-SEC-001 |  |
| REQ-SEC-002 | 요청 바인딩은 DTO 허용 필드로 제한한다 (suserId 등 세션 유래 필드 바인딩 금지) | 8.2 | TC-SEC-002 |  |
| REQ-LOG-001 | 예외를 로그 후 삼키는 패턴을 제거하고 오류 응답을 반환한다 | 7.4, 11 | TC-LOG-001 |  |
| REQ-NF-001 | 목록·조회 응답 성능이 AS-IS 이하이어야 한다 | 13 | TC-NF-001 |  |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 페이징 플러그인 교체로 총건수·정렬 차이 | 중 | 중 | SQL 결과 비교 자동화 |  |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | TB_COSY_RSC 미등록 URL의 접근 허용 여부(egov-security 동작) | 8.2 | 공통/보안 |  | 미결 |  |
| 2 | paginator Order 정렬 처리 안전성 | 6.2 | 개발 |  | 미결 |  |
| 3 | 데이터 범위 권한(부서/사용자별 제한) 필요 여부 | 8.1 | 업무 담당 |  | 미결 |  |
| 4 | 라이브러리 버전(WEB-INF/lib 부재) | 3.1 | 운영팀 |  | 미결 |  |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| @Controller + Tiles/jsonView | @RestController + DTO |
| GenericServiceImpl/EgovAbstractServiceImpl | @Service |
| egovframework.rte.psl.dataaccess.mapper.Mapper | org.apache.ibatis.annotations.Mapper |
| PageBounds/PageList | page/size/total DTO |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController 0 / GenericServiceImpl 0 / GenericMapper 0
- [x] EgovMessageSource 사용 0건 / EgovPropertyService 미사용 / EgovIdGnrService 미사용
- [x] `${` 검색: 0건
- [x] DB 종속 문법: 없음
- [x] 뷰 반환: list.do, chart.do, eChart.do (Tiles)
- [x] JSON 반환: 없음
- [x] javax.servlet import: GuideController.java:L4
- [x] 파일 업로드 없음 · 엑셀 없음 · 결재 연계 없음
- [x] 배치·연계: 배치 없음 / 연계 없음
