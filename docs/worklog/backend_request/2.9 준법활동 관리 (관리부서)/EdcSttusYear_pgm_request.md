# EdcSttusYear 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 81 | CPW_070107 | 준법활동 관리(관리부서) > 교육관리 > 년도별 교육현황 | /cped/sttusyear/list.do | 첨부파일(팝업 상세 내 조회), 엑셀 다운로드 | 진입: EdcSttusYearController / EdcSttusYearService └ EdcSttusYearServiceImpl / EdcSttusYearMapper (EdcSttusYearMapper.xml), VO: EdcSttusVO(cped.sttusmonth 공유) · 화면 팝업: EdcPlanController(/cped/plan/popup/view.do), EdcResultController(/cped/result/popup/view.do) · 호출: EdcCrse*, EdcInst*(팝업 상세 내부 의존) |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L135
- 리소스 등록: L1495~L1497 (CPW_070107_01 list.do, _02 search.do, _03 exceldown.do), 메뉴-리소스 매핑 L2926~L2930 (팝업 상세 CPW_070103_13, CPW_070104_11 포함)

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] — 본 문서(EdcSttusYear) 범위 내 유일 |
| 출처 | `blueit/cpms/상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상·중·하 |
| 확인 필요 | 소스만으로 확정 불가 → 15.2 |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 년도별 교육현황 (CPW_070107) / 프로그램: EdcSttusYear |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (버전 확인 필요) |
| 프론트엔드 연계 | EdcSttusYearList.jsp(주차 간트형 표), EdcSttusYearExcel.jsp(JSP 엑셀)는 React/엑셀 API로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcSttusYearController(156줄), Service(15), ServiceImpl(24), Mapper(17), EdcSttusYearMapper.xml(107줄, SQL 2건), 화면 호출 URL, 엑셀 2종 |
| 제외 범위 | EdcSttusVO 정의(EdcSttusMonth 문서), 계획/결과 팝업 상세(EdcPlan/EdcResult 문서), 첨부파일 공통 |
| 전환 원칙 | 연간 주차 계산·주차별 교육 표시 결과 유지 |
| 전제 조건 | DB 스키마 변경 없음, DB 세션 NLS 설정 동일 유지(주차 계산 의존 — 6.2) |
| 제약 사항 | 엑셀 2단 헤더(월/주차) 양식 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| EDC_TY | 'P' 교육계획 / 'R' 교육결과 |
| 주차(weekYear) | TO_CHAR(WEEK_START,'YYYYWW') — Oracle WW(1월 1일 기준 7일 단위) |
| WEEK_START | TRUNC(날짜,'D') — NLS_TERRITORY 기준 주 시작일 |
| CAL_YEAR_START/END | 조회년도 범위로 자른 교육 시작/종료 주차 |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet (EdcSttusYearController.java:L7-L8) | jakarta.servlet | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ + 페이징 대체 | 변경 | |
| 엑셀 | POI XSSF(ExcelUtil) + JSP HTML 엑셀(application/vnd.ms-excel) | POI SXSSF | 변경/제거 | 7.5 |
| 뷰 | JSP + Tiles | REST + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.sttusyear | 년도별 교육현황 | 4 (Controller, Service, ServiceImpl, Mapper) | VO는 com.tyli.cpms.cped.sttusmonth.EdcSttusVO 사용 (EdcSttusYearController.java:L22) |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 4 | |
| Controller 수 / URL 수 | 1 / 실사용 3 (list.do, search.do, exceldown.do) + 오버라이드했으나 화면 미사용 1 (exceldownJsp.do) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 2 (select 2) | |
| JSP 수 | 2 | blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusyear/EdcSttusYearList.jsp(146줄), EdcSttusYearExcel.jsp(81줄) |
| 배치 Job 수 | 0 | |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | BaseException, EgovBizException, @Mapper, EgovMap | 제거 | - | 대체 | EdcSttusYearController.java:L24-L26 |
| 2 | mybatis-paginator | 미확인 | 화면 목록 페이징 | 페이징 대체 | | 대체 | EdcSttusYearController.java:L53-L54 |
| 3 | Apache POI XSSF | 미확인 | 엑셀(2단 헤더, 셀 폭) | POI SXSSF | 최신 | 변경 | ExcelUtil.java:L50-L56 |

### 3.2 지원 종료·보안 취약 라이브러리
공통 기준선 참조 (mybatis-paginator, eGov RTE).

### 3.3 사내·외부 비공개 라이브러리
해당 없음 (import 검색 결과).

---

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | HTMLTagFilter | | XSS 치환 | 공통 결정 | web.xml:L51 |
| Filter | springSecurityFilterChain | | URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| sql-mapper-config.xml | paginator OracleDialect | 화면 목록 페이징 | 대체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L17 |
| dispatcher-servlet.xml | TilesViewResolver / UrlBasedViewResolver(JSP) | List(Tiles), Excel JSP(viewMapper EXCEL_JSP = pathBase + "/EdcSttusYearExcel") | 제거 | 제거 | dispatcher-servlet.xml:L96,L113, GenericController.java:L843 |
| context-transaction.xml | *Impl 포인트컷 | ServiceImpl | readOnly | 변경 | context-transaction.xml:L26,L37 |

### 4.3 Properties·환경별 설정
고유 키 없음. 단, DB 세션 NLS_TERRITORY(주 시작 요일) 설정이 결과에 영향 — JDBC 드라이버/JVM 로케일 변경 시 확인 필요 (6.2).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcSttusVO, EdcSttusYearService> | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/sttusyear/EdcSttusYearController.java:L31, 생성자 L33-L35 | URL 자동 생성, Tiles 뷰명, getPageBounds/getPageTotalCnt | @RestController | 중 |
| GenericController.list 오버라이드 | 오버라이드 | EdcSttusYearController.java:L37-L63 | list.do 시 VO 초기화 + srchSttusCdId='002' 고정, srchYy 미입력 시 현재년도, 주차 목록(wlist) + 페이징 목록(list) 동시 조회 | 주차 API + 목록 API(또는 단일 응답) | 중 |
| GenericController.exceldown 오버라이드 | 오버라이드 | EdcSttusYearController.java:L66-L128 | 주차 수만큼 동적 컬럼·2단 헤더 엑셀 | 엑셀 API | 중 |
| GenericController.exceldownJsp 오버라이드 | 오버라이드 | EdcSttusYearController.java:L130-L148 | JSP HTML 엑셀 (화면에서 주석 처리, EdcSttusYearList.jsp:L119) | 제거 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | EdcSttusYearServiceImpl.java:L14 / GenericServiceImpl.java:L27 | list + listYearWeek 추가 (L20-L22) | @Service | 하 |
| GenericMapper<EdcSttusVO> + 추가 메서드 | 상속 | EdcSttusYearMapper.java:L14-L16 (listYearWeek) | | @Mapper(list, listYearWeek) | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | EdcSttusYearMapper.java:L10,L13 | | MyBatis @Mapper | 하 |
| BaseException / EgovBizException | throws / catch | EdcSttusYearController.java:L56-L60, L123-L127, L139-L143 | 예외 로그 후 삼킴 (엑셀 실패 시 빈 응답) | 공통 예외 + 오류 응답 | 중 |
| EgovMessageSource | 주입(부모) | EdcSttusYearController.java:L89-L90, L99, L113-L114, L146 | 엑셀 헤더('edcresult.resultSj', 'common.month'), 파일명('edc.edcsttusYear') | MessageSource | 하 |
| EgovMap | resultType / List<EgovMap> | EdcSttusYearMapper.xml:L6,L43, EdcSttusYearMapper.java:L16, Controller L78,L97-L101 (wMap.get("weekYear") 등 camelCase 키 직접 접근) | 주차·목록 행 | DTO (주차 DTO, 목록 DTO + 주차별 Map) | 중 |
| PageBounds/PageList | 사용 | EdcSttusYearController.java:L53-L54, GenericController.java:L775-L828 | 화면 목록 페이징(기본 20) | page/size/total | 중 |
| @SessionAttributes(types=EdcSttusVO.class) | 애노테이션 | EdcSttusYearController.java:L30 | | 제거 | 하 |
| DateUtil.getNowYear | 사내 유틸 | EdcSttusYearController.java:L50,L75,L135 | 기본 연도 | java.time.Year.now() | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 엑셀 유틸 | com.tyli.cpms.cosy.util.ExcelUtil | Y | CELL_LABEL_2/COUNT=2, CELL_WIDTH 사용 | 공통 엑셀 컴포넌트 | ExcelUtil.java:L164 |
| JSP 엑셀 | FileUtil.setDisposition | Y | EdcSttusYearExcel.jsp:L20-L21 | 제거 | |
| 첨부파일 | /file/fileList.do | Y | 팝업 상세(EdcPlan/EdcResult)에서 조회 | 공통 파일 API | 해당 팝업 JSP |
| 페이징 렌더링 | /goPagination.do | Y | EdcSttusYearList.jsp:L110 | 프론트 | |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| 주차 계산 위치 | DB(CONNECT BY, 현행) / Java(java.time) | 확인 필요 | Java 이전 시 WW·TRUNC 'D' 규칙을 정확히 재현해야 함 |
| JSP 엑셀(exceldownJsp) | 유지 / 제거 | 제거 권장 | 화면에서 호출 주석 처리, 리소스 미등록 |

---

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 dataSource 사용.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/sttusyear/EdcSttusYearMapper.xml | MyBatis 3 | EdcSttusYearMapper | 2 (select 2) | CONNECT BY LEVEL, DUAL, TRUNC(d,'D'), TO_CHAR 'WW'/'W'/'YYYYWW', DECODE, SUBSTR(x,0,n), COUNT(*) OVER(PARTITION BY), `\|\|`, paginator ROWNUM | Oracle 유지 시 그대로, 이식 시 재작성. `${}` 1곳 제거 | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/sttusyear/EdcSttusYearMapper.xml:L1-L107 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블 | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| listYearWeek | SELECT (EgovMap) | list/search.do, exceldown.do, exceldownJsp.do → service.listYearWeek | DUAL (계층 쿼리로 날짜 생성) | srchYy | `CONNECT BY LEVEL <= END_DE - START_DE` L31, `FROM DUAL` L29, `TRUNC(START_DE + LEVEL, 'D')` L23-L24 (NLS_TERRITORY 의존 주 시작일), TO_CHAR 'WW','W','YYYYWW','MM.DD' L9-L20, `COUNT(*) OVER(PARTITION BY ...)` L15, `\|\|` L19,L27-L28 | 없음 | EdcSttusYearMapper.xml:L6-L36 |
| list | SELECT, UNION ALL 인라인 뷰 (EgovMap) | list/search.do → service.list(entity, PageBounds) (페이징), exceldown → service.list(entity) + weekList 세팅(동적 컬럼), exceldownJsp → service.list(entity) | TB_CPED_PLAN(P), TB_CPED_RESULT(R) | srchYy, srchSttusCdId, srchEdcTy, weekList[].weekYear | DECODE L69,L93, SUBSTR(x,0,4) L72,L96, TO_CHAR(TO_DATE(...),'WW'/'YYYYWW') L58-L61,L82-L85, CASE + TO_DATE(#{srchYy}\|\|'0101') L63-L64,L87-L88, paginator ROWNUM 래핑(화면) | **있음 (L48)** | EdcSttusYearMapper.xml:L43-L106 |

`${}` 사용 위치 (SQL Injection 위험 — 별도 표시)

| 위치 | 구문 | 입력 출처 | 현재 방어 | 위험도 | TO-BE 조치 |
|---|---|---|---|---|---|
| EdcSttusYearMapper.xml:L48 | `AS WEEK_OF_CHK_${@com.tyli.cpms.cosy.util.StringUtil@sqlFilter(item.weekYear)}` (동적 컬럼 별칭) | weekList — Controller가 listYearWeek 결과(DB 생성 값)로 세팅 (EdcSttusYearController.java:L109). 단 VO에 setWeekList가 공개되어 있고 DISALLOWED_FIELDS가 비어 있어 요청 파라미터 weekList[n].weekYear 바인딩 가능성 있음 — exceldown은 L109에서 덮어쓰므로 영향 없음, list.do/search.do 경로에서 바인딩 시 L46 조건으로 동적 컬럼 생성 가능 (확인 필요) | StringUtil.sqlFilter: 특수문자 `'"-#()@;=*/+` 및 UNION/SELECT/FROM/WHERE/DROP/UPDATE/DELETE/JOIN, SUBSTR 등 블랙리스트 제거 (blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/StringUtil.java:L597-L612) | 중 (블랙리스트 방식, 공백·쉼표는 허용) | 동적 별칭 대신 고정 컬럼 + 애플리케이션에서 주차 셀 계산(화면은 이미 calYearStart/calWeekCnt로 계산, EdcSttusYearList.jsp:L94-L103). 불가피하면 `^\d{6}$` 화이트리스트 검증 |

- SQL 주석: "동적 컬럼 remapResults="true" 필요 확인" (L40) — iBatis 시절 주석 잔존. MyBatis에서 결과 Map 동적 컬럼은 문제 없음.
- 의심 결함(확인 필요): 결과(R) 연도 조건이 `BETWEEN SUBSTR(A.RESULT_BGNDE,0,4) AND SUBSTR(A.RESULT_BGNDE,0,4)` (L96)로 시작일만 비교. 계획(P)은 BGNDE~ENDDE(L72).
- 검색어 미적용(확인 필요): 화면에 srchTy(sj/cn)·srchWrd 입력란이 있으나(EdcSttusYearList.jsp:L26-L36) list SQL에 srchWrd 조건 없음 → 검색어가 무시됨.
- 주차 계산 이식성: TRUNC(d,'D')는 세션 NLS_TERRITORY에 따라 일/월요일 시작이 달라지고, 'WW'는 ISO 주차가 아님. TO-BE에서 JDBC 드라이버·로케일 변경 시 결과가 달라질 수 있음.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut *Impl | EdcSttusYearServiceImpl.list / listYearWeek | @Transactional(readOnly = true) | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 | 일원화 | GenericServiceImpl.java:L26 |

### 6.4 ID 채번·기타
해당 없음 (조회 전용).

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cped/sttusyear/*")` (EdcSttusYearController.java:L29).

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcSttusYearController (list 오버라이드) | /cped/sttusyear/list.do | GET/POST | String(Tiles 뷰) | tilessub/cped/sttusyear/EdcSttusYearList, 모델 wlist(주차), list(페이징), edcSttusVO. VO 초기화 + srchSttusCdId='002' | 메뉴 진입 (CPW_070107_01) | GET /api/edc/status/yearly?year=&type=&page=&size= → `{ weeks:[...], items:[...], total }` (year 기본 현재년도, status 기본 002) | 변경 | EdcSttusYearController.java:L37-L63 |
| EdcSttusYearController (list 오버라이드) | /cped/sttusyear/search.do | POST(goAction) | String(Tiles 뷰) | 위와 동일 (VO 유지) | EdcSttusYearList.jsp:L123-L131 (srchYy 필수 체크) | 위 API로 통합 | 변경 | EdcSttusYearController.java:L42 |
| EdcSttusYearController (exceldown 오버라이드) | /cped/sttusyear/exceldown.do | POST | void (xlsx 직접 출력) | 1열 제목 + 주차 수만큼 열(키 weekOfChk{YYYYWW}), 2단 헤더(월 / 주차번호), 폭 30/3 | EdcSttusYearList.jsp:L117-L121 (CPW_070107_03) | GET /api/edc/status/yearly/excel?year=&type= | 변경 | EdcSttusYearController.java:L66-L128 |
| EdcSttusYearController (exceldownJsp 오버라이드) | /cped/sttusyear/exceldownJsp.do | POST | String(JSP 뷰, application/vnd.ms-excel) | /cped/sttusyear//EdcSttusYearExcel (pathBase "/cped/sttusyear/" + "/" 이중 슬래시, 해석 확인 필요) → EdcSttusYearExcel.jsp | 호출 주석 처리 (EdcSttusYearList.jsp:L119), 리소스 미등록 | 제공하지 않음 | 제거 | EdcSttusYearController.java:L130-L148, GenericController.java:L843 |
| GenericController 상속 (미사용) | listAll.do, searchAll.do, view.do, regist.do, modify.do, save.do, insert.do, update.do, updateSttus.do, delete.do, ajaxDuplChk.do, ajaxList.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldownJxls.do | - | - | view/쓰기 계열 SQL 없음 | 호출 없음 | 제공하지 않음 | 제거 | GenericController.java:L174-L729 |
| (팝업) EdcPlanController | /cped/plan/popup/view.do | POST(goPopupPost) | String(tilespopup) | 교육계획 팝업 상세 | EdcSttusYearList.jsp:L134-L139 (edcPlanId) | EdcPlan 문서 | 변경(타 문서) | EdcPlanController.java:L70-L84 |
| (팝업) EdcResultController | /cped/result/popup/view.do | POST | String(tilespopup) | 교육결과 팝업 상세 (강사 listInst 등 — EdcInst 의존) | EdcSttusYearList.jsp:L140-L143 (edcResultId) | EdcResult 문서 | 변경(타 문서) | EdcResultController.java:L43-L68 |

- EdcCrse*/EdcInst*: 이 프로그램 소스에서 직접 호출 없음, 팝업 상세 경유 의존으로 판단 (확인 필요).

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/sttusyear/{동작}.do | /api/edc/status/yearly |
| 요청 파라미터 | @ModelAttribute EdcSttusVO (CommonVO 전체 + weekList 바인딩 가능) | year, type, page, size 전용 DTO |
| 응답 형식 | ModelMap(wlist, list) → JSP | `{ weeks, items, total }` |
| 오류 응답 | 예외 삼킴 → 빈 화면 / 빈 엑셀 | HTTP 오류 |
| 페이징 | PageBounds(기본 20) | page/size/total |
| 날짜 형식 | 'YYYY-MM-DD', 주차 'YYYYWW' 문자열 | 동일 유지 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 | *.do | 공통 결정 | dispatcher-servlet.xml:L40 |
| @InitBinder DISALLOWED_FIELDS {} | InitBinder | 금지 필드 없음 (weekList 등 바인딩 허용) | /cped/sttusyear/* | DTO 화이트리스트 | EdcSttusYearController.java:L150-L155 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| list/exceldown/exceldownJsp 모두 EgovBizException·Exception catch 후 StringUtil.exceptionMsg 로그만 | EdcSttusYearController.java:L56-L60, L123-L127, L139-L143 | @RestControllerAdvice, 엑셀 실패 시 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 (POI) | listYearWeek로 주차 목록(약 53주) 조회 → cellMapKey[0]="edcSj", [i]="weekOfChk"+weekYear, CELL_LABEL_1=월, CELL_LABEL_2=주차번호(weekOfMonth), CELL_LABEL_COUNT=2, CELL_WIDTH 30/3 → entity.setWeekList(wlist)로 SQL 동적 컬럼(`${}`) 생성 → service.list(entity) 전체 → ExcelUtil.excelDownload, 파일명 'edc.edcsttusYear' | 건수 제한 없음 | 주차 셀 값(P/R)을 애플리케이션에서 계산(EDC_WEEK_YEAR_START~END 범위)하여 `${}` 제거, POI SXSSF |
| JSP 엑셀 | EdcSttusYearExcel.jsp (contentType application/vnd.ms-excel, .xls 확장자 HTML 표, FileUtil.setDisposition) | - | 제거 (화면 주석 "xlsx 미지원으로 오픈시 경고 메시지" EdcSttusYearList.jsp:L118) |
| 첨부파일 | 팝업 상세(EdcPlan/EdcResult)에서 /file/fileList.do 조회 | - | 공통 파일 API (해당 문서) |
| 업로드 | 해당 없음 | - | - |

출처: EdcSttusYearController.java:L66-L148, blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusyear/EdcSttusYearExcel.jsp:L1-L21, ExcelUtil.java:L164-L169

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 의존 | @SessionAttributes(EdcSttusVO) 제거 |
| 엑셀 | GET 다운로드 + Content-Disposition, CSRF 불필요 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 권한 관리 | TB_COSY_RSC: list.do/search.do/exceldown.do + 팝업 상세 2건 → CPW_070107 | TO-BE API 경로 재등록 | INSERT_CPSOL_MENU.sql:L1495-L1497, L2926-L2930 |
| exceldownJsp.do | 리소스 미등록 | 제거 | 같은 파일 검색 결과 없음 |
| 세션 사용자 조회 | 사용자 기준 필터 없음 | - | EdcSttusYearMapper.xml |

### 8.2 보안 취약점 점검

- [ ] **SQL Injection: `${}` 1곳 (EdcSttusYearMapper.xml:L48)** — sqlFilter 블랙리스트 방어. TO-BE에서 제거 필수
- [ ] 과다 바인딩: weekList(List<EgovMap>) 요청 바인딩 가능 여부 확인 → DTO에서 차단
- [ ] 미사용 상속 URL·exceldownJsp 노출 제거
- [ ] 오류 시 빈 엑셀 응답 (정보 노출은 없음)

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cped/sttusyear 패키지 검색 결과 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 외부 호출 코드 없음 (검색 결과) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | 예외만 로그 | SLF4J + 공통 예외 |
| 개인정보 접속기록 | 해당 없음 (개인정보 미조회) | - |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일. 단 DB 접속 세션 NLS_TERRITORY/NLS_LANG 설정을 AS-IS와 동일하게 유지해야 함 (6.2 주차 계산).

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 연간 주차 계산(CONNECT BY 365행) + 목록 조회 응답 | AS-IS 이하 | 비교 측정 |
| NF-002 | 정확성 | 주차 경계(연초·연말, 주 시작 요일) 결과 AS-IS와 동일 | 100% | 연도별(윤년 포함) 비교 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | listYearWeek (평년/윤년, 1월 1일 요일별), list (type P/R/전체, 연도 걸침 교육) | AS-IS 결과 일치 |
| API 비교 테스트 | search.do 모델(wlist, list, pageTotalCnt) vs TO-BE | 일치 |
| 엑셀 비교 | 헤더 2단·주차 열 수·셀 값(P/R) | 일치 |
| 보안 점검 | `${}` 제거 확인, weekList 바인딩 차단 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcSttusYearController의 GenericController 상속을 제거하고 연간 현황 조회·엑셀 API를 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcSttusYearServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거한다 (list, listYearWeek 유지) | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | EdcSttusYearMapper를 MyBatis @Mapper(list, listYearWeek)로 전환한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | EgovMap 결과(주차·목록)를 DTO로 전환하고 키(weekYear, weekMonth, weekOfMonth, weekMonthCnt, calYearStart, calWeekCnt 등)를 유지한다 | 5.1 | TC-EGV-004 | |
| REQ-EGV-005 | 엑셀 헤더·파일명 메시지를 Spring MessageSource로 동일 키 조회한다 | 5.1, 7.5 | TC-EGV-005 | |
| REQ-DAT-001 | listYearWeek 주차 계산 결과(시작·종료일, 월별 주 수, YYYYWW)가 AS-IS와 같아야 하며 DB 세션 NLS 설정을 고정한다 | 6.2, 12 | TC-DAT-001 | |
| REQ-DAT-002 | list SQL을 이관하고 연도·교육구분·상태 조합 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | list SQL의 `${}` 동적 컬럼(L48)을 제거하고 주차별 표시값을 애플리케이션에서 계산한다 | 6.2, 8.2 | TC-DAT-003 | |
| REQ-DAT-004 | 화면 목록 페이징(PageBounds 기본 20건, 총건수)을 TO-BE 페이징으로 대체한다 | 6.2, 7.2 | TC-DAT-004 | |
| REQ-DAT-005 | 교육결과 연도 조건(RESULT_BGNDE만 비교) 결함 여부를 확인 후 유지 또는 수정한다 | 6.2, 15.2 | TC-DAT-005 | |
| REQ-DAT-006 | 서비스 트랜잭션을 readOnly로 일원화한다 | 6.3 | TC-DAT-006 | |
| REQ-WEB-001 | 연간 현황 API는 연도 미입력 시 현재년도, 상태 기본 '002'를 적용하고 주차 목록과 교육 목록을 함께 반환한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 엑셀 API는 1열 제목 + 주차별 열, 2단 헤더(월/주차), 열 폭(30/3) 양식을 유지한다 | 7.5 | TC-WEB-002 | |
| REQ-WEB-003 | JSP 엑셀(exceldownJsp.do)과 EdcSttusYearExcel.jsp는 제거한다 | 7.1, 7.5 | TC-WEB-003 | |
| REQ-WEB-004 | 미사용 상속 URL 20개를 제공하지 않는다 | 7.1 | TC-WEB-004 | |
| REQ-WEB-005 | 화면 검색어(srchTy/srchWrd) 처리 여부를 결정하여 API 파라미터에 반영한다 (AS-IS SQL 미적용) | 6.2, 15.2 | TC-WEB-005 | |
| REQ-WEB-006 | 계획/결과 팝업 상세 API 연동 파라미터(edcPlanId, edcResultId)를 유지한다 | 7.1 | TC-WEB-006 | |
| REQ-WEB-007 | @SessionAttributes(EdcSttusVO)를 제거한다 | 7.6 | TC-WEB-007 | |
| REQ-SEC-001 | URL 권한(CPW_070107_01~03, 팝업 상세 2건)을 TO-BE API로 재등록한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 요청 바인딩을 DTO 허용 필드로 제한한다 (weekList·suserId 바인딩 금지) | 6.2, 8.2 | TC-SEC-002 | |
| REQ-LOG-001 | 목록·엑셀 예외를 삼키지 않고 오류 응답을 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 주차 경계(연초·연말·윤년) 결과가 AS-IS와 100% 같아야 한다 | 13 | TC-NF-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | NLS_TERRITORY 차이로 TRUNC(d,'D') 주 시작일이 바뀌어 주차 표시가 달라짐 | 상 | 중 | 세션 NLS 고정(ALTER SESSION 또는 'IW' 등 명시적 함수로 재작성 후 비교) | |
| RSK-002 | `${}` 제거 시 엑셀 셀 값 계산 로직 차이 | 중 | 중 | 엑셀 비교 테스트 | |
| RSK-003 | 결과(R) 연도 조건·검색어 미적용 수정 시 AS-IS와 결과 상이 | 중 | 중 | 업무 확인 후 결정 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | EdcSttusYearMapper.xml:L96 결과 연도 조건(시작일만 비교) 의도 여부 | 6.2 | 업무 담당 | | 미결 | |
| 2 | 화면 검색어(srchTy/srchWrd)가 SQL에 미적용 — 기능 누락인지 | 6.2 | 업무 담당 | | 미결 | |
| 3 | weekList 요청 바인딩 가능 여부(List<EgovMap> 바인딩 동작) | 6.2 | 개발 | | 미결 | |
| 4 | 운영 DB 세션 NLS_TERRITORY 값 | 6.2, 12 | DBA | | 미결 | |
| 5 | exceldownJsp 뷰명 이중 슬래시 해석 여부(제거 시 불필요) | 7.1 | 개발 | | 미결 | |
| 6 | EdcCrse*/EdcInst* 호출 경로 | 7.1 | 분석팀 | | 미결 | |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController list/exceldown/exceldownJsp 오버라이드 | @RestController (조회, 엑셀) |
| CONNECT BY 주차 생성 | 유지(Oracle) 또는 java.time 재구현 |
| `${}` 동적 컬럼 | 애플리케이션 계산 |
| JSP 엑셀 | 제거 |
| PageBounds | page/size/total |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController / GenericServiceImpl / GenericMapper — 각 1
- [x] EgovBizException catch 3곳, EgovMessageSource 사용
- [x] `${` 검색: 1건 (EdcSttusYearMapper.xml:L48)
- [x] DB 종속 문법: CONNECT BY, DUAL, TRUNC 'D', TO_CHAR 'WW', DECODE, SUBSTR(0), 분석함수
- [x] 엑셀: POI + JSP
- [x] 배치·연계: 없음
