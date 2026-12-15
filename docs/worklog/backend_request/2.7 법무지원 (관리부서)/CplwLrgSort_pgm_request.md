# CplwLrgSort 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 58 | CPW_040301 | 법무지원(관리부서) > 법령관리 > 제·개정 등록 | /cplw/lrgif/list.do | - | 진입: CplwLrgIfController · 화면: CplwLrgCtgryController · 화면: CplwLrgSortController / CplwLrgSortService └ CplwLrgSortServiceImpl / CplwLrgSortMapper (CplwLrgSortMapper.xml) (본 문서) · 호출: CplwLrgController |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L93 (CPW_040301 '제·개정 등록')
- 리소스(URL 권한) 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql L1219-L1221 (CPW_040301_16 list.do, _17 search.do, _18 update.do), 메뉴-리소스 매핑 L2614-L2631
- 이 프로그램의 역할: 메뉴 CPW_040301에서 **화면** (메뉴 JSP 반환(탭·팝업·부속 화면))
- 같은 메뉴의 다른 프로그램: 진입 [CplwLrgIf_pgm_request.md](<CplwLrgIf_pgm_request.md>), 화면 [CplwLrgCtgry_pgm_request.md](<../3.0 공통프로그램/CplwLrgCtgry_pgm_request.md>) (공유), 호출 [CplwLrg_pgm_request.md](<../3.0 공통프로그램/CplwLrg_pgm_request.md>) (공유) — 자체 상세는 각 문서에서 다룸.
- 소스 파일:
  - blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgsort/: CplwLrgSortController.java (99줄), CplwLrgSortService.java (19줄), CplwLrgSortServiceImpl.java (38줄), CplwLrgSortMapper.java (17줄), CplwLrgSortVO.java (136줄)
  - XML: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgsort/CplwLrgSortMapper.xml (94줄)
  - JSP: WebContent/WEB-INF/jsp/cplw/lrgsort/CplwLrgSortRegistPopup.jsp (205줄)

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) — 본 문서 ID는 이 프로그램 범위 안에서만 유일 (문서 접두: CplwLrgSort) |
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
| 대상 시스템 | 법무지원(관리부서) > 법령관리 > 제·개정 등록 (CPW_040301) / 프로그램: CplwLrgSort (CplwLrgSortController·CplwLrgSortService·CplwLrgSortServiceImpl·CplwLrgSortMapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (작성 시점 최신 버전 확인 필요) |
| 프론트엔드 연계 | JSP(CplwLrgSortRegistPopup.jsp)는 React로 별도 전환. 본 문서는 백엔드 API만 다룸 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-13 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 | Claude (자동 분석) | 최초 작성 (소스 자동 분석) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLrgSortController(99줄), CplwLrgSortService(19), CplwLrgSortServiceImpl(38), CplwLrgSortMapper(17), CplwLrgSortMapper.xml(94줄, SQL 4건), 화면 JSP 1개 · 실사용 URL 4개 |
| 제외 범위 | GenericController 등 공통 베이스 자체 재설계(공통 문서) |
| 전환 원칙 | 업무 로직·SQL 결과·트랜잭션 경계는 유지, 프레임워크 의존(Generic*·egov RTE·Tiles·SessionAttributes)만 제거 |
| 전제 조건 | DB 스키마(TB_CPLW_LRG_IF) 변경 없음 |
| 제약 사항 | 권한 체계(TB_COSY_RSC URL 패턴) 호환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| TB_CPLW_LRG_IF | 법규코드 (R, U) |
| TB_CPLW_LRG_CTGRY | 법규 카테고리 (R) |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 (blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml) | Java 21 LTS | 변경 |  |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 |  |
| 서블릿 API | javax.servlet 3.1 (CplwLrgSortController.java:L5 import) | jakarta.servlet 6.x | 변경 |  |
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
| com.tyli.cpms.cplw.lrgsort | 제·개정 등록 | 5 (Controller 1, Service/Impl 2, Mapper 1, VO 1) | VO CplwLrgSortVO 상속 체인: CplwLrgSortVO → CommonVO |
| com.tyli.cpms.cosy.generic | 공통 베이스 | GenericController/ServiceImpl/Mapper | 상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller 1 / Service 1 / ServiceImpl 1 / Mapper 1 / VO 1 |
| Controller 수 / URL 수 | 1 / 실사용 4 (전체 27개 노출, 상속 포함) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 4 (select 3, update 1) | MyBatis |
| JSP 수 | 1 | cplw/lrgsort/CplwLrgSortRegistPopup.jsp(205줄) |
| 배치 Job 수 | 0 |  |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 사용하는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess, fdl.property) | 미확인 (WEB-INF/lib 없음) | BaseException, @Mapper, EgovMap 등 | 제거 (Spring/MyBatis 표준) | - | 대체 | 5장 |
| 2 | com.fasterxml.jackson (MappingJackson2JsonView) | 미확인 | jsonView 응답 | Boot Jackson (HttpMessageConverter) | Boot 관리 | 변경 | 7.2 |
| 3 | javax.servlet-api | 3.1 | Request/Response | jakarta.servlet | Boot 관리 | 변경 |  |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| eGov RTE 2.x~3.x | 미확인 | javax 기반, Jakarta 미지원 | 순수 Spring Boot | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 — 이 프로그램 소스에서 비공개 jar 직접 호출 없음 (CplwLrgSort 소스 import 검색 결과).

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
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CplwLrgSortMapper 자동 등록 | @MapperScan / mybatis.* | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L13 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | CplwLrgSortServiceImpl 적용 | @Transactional (쓰기 메서드 명시) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26,L37 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, SimpleMappingExceptionResolver | 뷰 해석·예외 화면 | 제거 / @RestControllerAdvice | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L79,L118 |
| layout.xml (Tiles) | `tilessub/**`·`tilespopup/**` → /WEB-INF/jsp/{1}.jsp | 화면 JSP | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L42,L48 |

### 4.3 Properties·환경별 설정

이 프로그램 고유 키 없음. Globals.DbType(mapper 경로 oracle) 공통 사용 (공통 기준선).

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CplwLrgSortVO, CplwLrgSortService> (사내 공통, eGov 의존) | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgsort/CplwLrgSortController.java:L27 | list/search/view 등 24개 URL 자동 생성, Tiles 뷰명 계산(filePath "/cplw/lrgsort/", suffix "CplwLrgSort", L30) | 상속 제거, 실사용 4개 기능만 가진 @RestController 작성 | 중 |
| GenericServiceImpl<CplwLrgSortVO, CplwLrgSortMapper> → EgovAbstractServiceImpl | 상속 | CplwLrgSortServiceImpl.java:L16 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | list/view/insert/update/delete 위임, mapper를 ApplicationContext에서 조회 | 일반 @Service + 생성자 주입 | 하 |
| GenericMapper<CplwLrgSortVO> | 상속 | CplwLrgSortMapper.java:L12 | GenericMapper 메서드 8개 선언 — XML에 있는 것: list, view | 사용 메서드만 선언한 @Mapper 인터페이스 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | CplwLrgSortMapper.java:L8,L11 | MapperConfigurer 스캔 대상 표시 | org.apache.ibatis.annotations.Mapper | 하 |
| @SessionAttributes(types=CplwLrgSortVO.class) | 애노테이션 | CplwLrgSortController.java:L26 | 모델 VO를 세션에 저장 | 제거 (Stateless REST) | 하 |
| egovframework.rte.fdl.cmmn.exception.BaseException | throws | CplwLrgSortController.java:L21,L35,L53,L75, CplwLrgSortServiceImpl.java:L12,L22,L27, CplwLrgSortMapper.java:L7,L14,L16 | 공통 예외 | 업무 예외 클래스(RuntimeException 계열) | 하 |
| EgovBizException | catch/throw | CplwLrgSortController.java:L22,L61,L83 | 업무 예외 | @RestControllerAdvice 공통 오류 응답 | 중 |
| EgovMessageSource (com.tyli.com.cmm) | 주입 | CplwLrgSortController.java:L39,L55,L60 | 다국어 라벨 (getMessage 3회) | Spring MessageSource | 하 |
| egovframework.rte.psl.dataaccess.util.EgovMap | 사용 | CplwLrgSortServiceImpl.java:L13,L22, CplwLrgSortMapper.java:L9,L14 | 조회 결과 Map(camelCase 키) | DTO 또는 Map + camelCase 변환 유지 | 중 |
| EgovMessageSource / EgovPropertyService / ComDefaultBeanValidator | 주입(부모 필드) | GenericController.java (부모) | 상속 URL의 메시지·검증에 사용 | Spring MessageSource / Bean Validation | 하 |
| PageBounds/PageList (mybatis-paginator) | 사용(부모) | GenericController.java:L144 | 페이지 번호/크기(pageUnit)·정렬·총건수 | page/size/total DTO | 중 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgsort/CplwLrgSortMapper.xml:L5,L28 | 2개 SQL 결과 (컬럼명 → camelCase 키 자동 변환) | 목록 DTO 또는 Map + camelCase 변환 유지 | 중 |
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

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lrgsort/CplwLrgSortMapper.xml | MyBatis 3 | CplwLrgSortMapper | 4 (select 3, update 1) | TO_CHAR, \|\| 결합 | namespace 유지, EgovMap→DTO | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgsort/CplwLrgSortMapper.xml:L1-L94 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블(CRUD) | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| selectLevelList | SELECT (EgovMap) | CplwLrgSortService.selectLevelList ← ajaxSelectLevelList.do | TB_CPLW_LRG_IF(R), TB_CPLW_LRG_CTGRY(R) | srchUseAt, srchUpperLrgCtgryId | - | 없음 | CplwLrgSortMapper.xml:L5-L26 |
| list | SELECT (EgovMap) | CplwLrgSortService.list(GenericServiceImpl 상속) | TB_CPLW_LRG_IF(R) | srchUseAt, srchWrd | \|\| 결합 | 없음 | CplwLrgSortMapper.xml:L28-L61 |
| view | SELECT (CplwLrgSortVO) | CplwLrgSortService.view(GenericServiceImpl 상속) | TB_CPLW_LRG_IF(R), TB_CPLW_LRG_CTGRY(R) | lrgCtgryId | TO_CHAR | 없음 | CplwLrgSortMapper.xml:L61-L84 |
| sortUpdate | UPDATE | CplwLrgSortService.saveSortList ← ajaxSortSaveList.do | TB_CPLW_LRG_IF(U) | sortSn, lrgIfId | - | 없음 | CplwLrgSortMapper.xml:L84-L91 |

- CplwLrgSortMapper: GenericMapper에 선언된 duplchk, save, insert, update, updateSttus, delete는 XML에 없음 → 해당 상속 URL 호출 시 MyBatis BindingException 후 실패 처리. TO-BE에서는 선언 자체를 제거.
- `${}` 사용: 이 프로그램 Mapper에는 없음 (전수 검색 결과 0건).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CplwLrgSortServiceImpl 전 메서드 (상속 메서드 포함) | 클래스 단위 @Transactional(readOnly = true) + 쓰기 메서드 @Transactional | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 (AOP와 중복) | 하나로 일원화 | GenericServiceImpl.java:L26 |

### 6.4 ID 채번·기타

해당 없음 — 조회 전용 프로그램, insert SQL 없음.

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lrgsort/*")` (CplwLrgSortController.java:L25). GenericController 상속 포함 27개 URL이 생기며, 화면/메뉴에서 실제 쓰는 것은 4개.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLrgSortController (sortRegist) | /cplw/lrgsort/popup/regist.do | GET/POST (메서드 제한 없음) | String(Tiles 뷰) | cplw/lrgsort/CplwLrgSortRegistPopup → CplwLrgSortRegistPopup.jsp — 정렬번호 수정 관리화면 | CplwLrgIfList.jsp:L179 | 제공하지 않음 (프론트 라우팅, 초기값 필요 시 GET /api/cplw/lrgsort/popup/new) | 변경 | CplwLrgSortController.java:L35 |
| CplwLrgSortController (ajaxSortSaveList) | /cplw/lrgsort/ajaxSortSaveList.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView) — ajax 점검항목 정렬 관리처리. 서비스: CplwLrgSortService.saveSortList | CplwLrgSortRegistPopup.jsp:L199 | POST /api/cplw/lrgsort/sort-save-list | 변경 | CplwLrgSortController.java:L53 |
| CplwLrgSortController (ajaxSelectLevelList) | /cplw/lrgsort/ajaxSelectLevelList.do | GET/POST (메서드 제한 없음) | JSON(jsonView) | JSON (jsonView) — 법규 목록 조회. 서비스: CplwLrgSortService.selectLevelList | CplwLrgSortRegistPopup.jsp:L138 | GET /api/cplw/lrgsort/select-level-list | 변경 | CplwLrgSortController.java:L75 |
| CplwLrgSortController (상속 update) | /cplw/lrgsort/update.do | GET/POST (메서드 제한 없음) | redirect / 메시지 | 처리 후 이동/메시지. 서비스: CplwLrgSortService.update | (CPW_040301_18) | PUT /api/cplw/lrgsort/{lrgCtgryId} | 변경 | GenericController.java:L344 |
| GenericController 상속 (미사용) | ajaxDelete.do, ajaxDuplChk.do, ajaxInsert.do, ajaxList.do, ajaxListAll.do, ajaxSave.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxView.do, delete.do, exceldown.do, exceldownJsp.do, exceldownJxls.do, insert.do, list.do, listAll.do, modify.do, regist.do, save.do, search.do, searchAll.do, updateSttus.do, view.do | - | String/ModelAndView/void | 쓰기 계열은 Mapper SQL 유무에 따라 실패 가능, regist/modify는 JSP 존재 여부에 따름 | JSP·메뉴 리소스에서 호출 없음 (grep 결과) | 제공하지 않음 | 제거 | GenericController.java:L93- |
| (외부) CplwLrgCtgryController | /cplw/lrgctgry/ajaxSelectLevelList.do | - | JSON(jsonView) | 타 프로그램 기능 | CplwLrgSortRegistPopup.jsp:L100 | 해당 프로그램 API | 변경(타 문서) | CplwLrgCtgryController.java:L106 |
| (외부) CplwLrgIfController | /cplw/lrgif/list.do | - | String(Tiles 뷰) | 타 프로그램 기능 | CplwLrgSortRegistPopup.jsp:L201 | 해당 프로그램 API | 변경(타 문서) | CplwLrgIfController.java (상속 list) |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cplw/lrgsort/{동작}.do | /api/cplw/lrgsort (리소스) |
| 요청 파라미터 | @ModelAttribute CplwLrgSortVO (CommonVO 전체 필드 바인딩 가능, setDisallowedFields(DISALLOWED_FIELDS) CplwLrgSortController.java:L94) | 요청 DTO (허용 필드만, @Valid) |
| 응답 형식 | ModelMap → JSP / jsonView(Map) | `{ code, message, data }` + DTO |
| 오류 응답 | 예외 로그 후 빈 목록/실패 메시지로 화면 표시 (GenericController try/catch) | HTTP 상태 + 오류 바디 |
| 페이징 | 해당 없음(전체 조회) | - |
| 날짜 형식 | SQL에서 문자열 변환(TO_CHAR) | 동일 문자열 유지 또는 LocalDate (프론트 협의) |
| 기존 URL 호환 | .do | 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 처리(메뉴·세션 등, 상세 공통 문서) | *.do | 공통 문서 결정 따름 | dispatcher-servlet.xml:L40 |
| EgovBindingInitializer | WebBindingInitializer | 바인딩 | 전체 | Formatter 등록 | dispatcher-servlet.xml:L27 |
| @InitBinder setDisallowedFields(DISALLOWED_FIELDS) | InitBinder | 금지 필드 없음 | /cplw/lrgsort/* | DTO 바인딩으로 대체 | CplwLrgSortController.java:L94 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try/catch EgovBizException·Exception → StringUtil.exceptionMsg 로그 후 삼킴 (상속 메서드) | GenericController.java:L144~ | 조회 실패 시 500/4xx 응답 |
| Controller 자체 try/catch 4곳 | CplwLrgSortController.java:L61,L63,L83,L85 | @RestControllerAdvice로 일원화 |
| try/catch 없는 메서드(sortRegist) → BaseException 전파 → SimpleMappingExceptionResolver 오류 JSP | dispatcher-servlet.xml:L79 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 이 프로그램은 업로드·엑셀 없음 (Controller/ServiceImpl/JSP 검색 결과) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정 따름 (세션 쿠키 유지 여부) |
| CSRF | 쓰기 API(POST/PUT/DELETE) CSRF 토큰 필요 |
| 세션 의존 | @SessionAttributes 제거 (CplwLrgSortController.java:L26) |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO | 공통 결정 | context-security.xml |
| 권한 관리 | DB URL-권한 매핑: TB_COSY_RSC.RSC_PTTRN + TB_COSY_AUTH_MENU_RSC. 이 프로그램 등록 URL 1건 (CPW_040301_18) | AuthorizationManager에서 동일 테이블 로딩, TO-BE API 경로로 RSC_PTTRN 재등록 | blueit/cpms/src/main/resources/spring/context-security.xml:L109, INSERT_CPSOL_MENU.sql:L1221 |
| 세션 사용자 조회 | 이 프로그램은 조회 SQL에서 세션 사용자로 데이터를 필터링하지 않음 (등록자 기록용 suserId만 사용 가능) | SecurityContextHolder 래퍼에서 사용자/부서 주입 (요청값 불신) | CommonVO.java, CommonUtil.java |
| 데이터 범위 권한 | 없음 (메뉴 권한만으로 전체 데이터 접근) | 현행 유지 여부 확인 필요 | CplwLrgSortMapper.xml |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] XSS: HTMLTagFilter 의존 (web.xml:L51). REST 전환 시 출력 이스케이프 책임 결정
- [ ] 과다 바인딩: setDisallowedFields(DISALLOWED_FIELDS) → CommonVO의 suserId 등 세션 유래 필드를 요청 파라미터로 덮어쓸 위험. TO-BE DTO에서 차단
- [ ] 미사용 URL 23개(쓰기 계열 포함 가능) 노출 — TB_COSY_RSC 미등록 URL의 egov-security 기본 허용 여부 확인 필요
- [ ] 수정/삭제 권한: 쓰기 SQL이 소유자/부서 조건 없이 키만으로 처리되는지 확인 (IDOR)

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cplw/lrgsort 패키지에 @Scheduled/Quartz 사용 없음 (검색 결과) |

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
| NF-001 | 성능 | 제·개정 등록 목록/조회 응답 | AS-IS 이하 | 동일 조건 비교 측정 |
| NF-002 | 정합성 | 저장/수정/삭제 트랜잭션 원자성 | 부분 반영 0건 | 오류 주입 테스트 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CplwLrgSortMapper SQL (selectLevelList, list, view, sortUpdate) (@MybatisTest) | 검색조건·분기별 결과 |
| API 비교 테스트 | regist.do, ajaxSortSaveList.do, ajaxSelectLevelList.do, update.do AS-IS 모델/JSON vs TO-BE JSON | 건수·값·정렬 일치 |
| SQL 결과 비교 | 조회 결과 전체 | 100% 일치 |
| 쓰기 검증 | 저장 후 테이블 값·이력 비교 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CplwLrgSortController의 GenericController 상속을 제거하고 실사용 4개 URL 기능만 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 |  |
| REQ-EGV-002 | CplwLrgSortServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 생성자 주입 @Service로 전환한다 | 5.1 | TC-EGV-002 |  |
| REQ-EGV-003 | CplwLrgSortMapper의 egov @Mapper·GenericMapper 상속을 MyBatis @Mapper(사용 SQL 4개 메서드)로 전환한다 | 5.1, 6.2 | TC-EGV-003 |  |
| REQ-EGV-004 | BaseException/EgovBizException 의존을 공통 업무 예외로 대체한다 | 5.1, 7.4 | TC-EGV-004 |  |
| REQ-EGV-005 | 메시지 키 조회(egovMessageSource 3건: common.sortSn, common.msg.save.fail, common.msg.save.success…)를 Spring MessageSource로 동일 키 조회한다 | 5.1 | TC-EGV-005 |  |
| REQ-EGV-006 | resultType EgovMap을 DTO로 바꾸되 응답 키(camelCase)를 AS-IS와 동일하게 유지한다 | 5.1, 6.2 | TC-EGV-006 |  |
| REQ-DAT-001 | SQL 4건(select 3, update 1)을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 |  |
| REQ-DAT-002 | 서비스 트랜잭션 경계를 AS-IS와 동일하게 유지하고 AOP·클래스 @Transactional 중복을 일원화한다 | 6.3 | TC-DAT-002 |  |
| REQ-WEB-001 | /cplw/lrgsort/ajaxSortSaveList.do(ajax 점검항목 정렬 관리처리) 기능을 `POST /api/cplw/lrgsort/sort-save-list`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-001 |  |
| REQ-WEB-002 | /cplw/lrgsort/ajaxSelectLevelList.do(법규 목록 조회) 기능을 `GET /api/cplw/lrgsort/select-level-list`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-002 |  |
| REQ-WEB-003 | /cplw/lrgsort/update.do(수정) 기능을 `PUT /api/cplw/lrgsort/{lrgCtgryId}`로 제공하고 AS-IS와 같은 결과를 반환한다 | 7.1 | TC-WEB-003 |  |
| REQ-WEB-004 | 사용처가 없는 URL 23개는 TO-BE에서 제공하지 않는다 (명시 메서드 0개는 사용처 재확인 후) | 7.1 | TC-WEB-004 |  |
| REQ-WEB-005 | @SessionAttributes 세션 저장을 제거한다 | 7.6 | TC-WEB-005 |  |
| REQ-WEB-006 | 화면이 호출하는 타 프로그램/공통 URL(/cplw/lrgctgry/ajaxSelectLevelList.do, /cplw/lrgif/list.do)은 해당 문서의 TO-BE API로 연결한다 | 5.2, 7.1 | TC-WEB-006 |  |
| REQ-SEC-001 | URL 권한(CPW_040301_18)을 TO-BE API 경로로 재등록하고 권한 없는 사용자는 403을 받는다 | 8.1 | TC-SEC-001 |  |
| REQ-SEC-002 | 요청 바인딩은 DTO 허용 필드로 제한한다 (suserId 등 세션 유래 필드 바인딩 금지) | 8.2 | TC-SEC-002 |  |
| REQ-SEC-003 | 수정·삭제 요청 시 대상 데이터에 대한 사용자 권한(소유자/부서/역할)을 서버에서 검증한다 | 8.2 | TC-SEC-003 |  |
| REQ-LOG-001 | 예외를 로그 후 삼키는 패턴을 제거하고 오류 응답을 반환한다 | 7.4, 11 | TC-LOG-001 |  |
| REQ-NF-001 | 목록·조회 응답 성능이 AS-IS 이하이어야 한다 | 13 | TC-NF-001 |  |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | EgovMap→DTO 전환 시 응답 키(camelCase) 변경으로 프론트 불일치 | 중 | 중 | 키 매핑 비교 테스트 |  |
| RSK-002 | Generic 상속 제거 시 등록/수정 공통 처리(등록자·일시 세팅 등) 누락 | 상 | 중 | GenericServiceImpl insert/update 동작 목록화 후 이식 |  |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | TB_COSY_RSC 미등록 URL의 접근 허용 여부(egov-security 동작) | 8.2 | 공통/보안 |  | 미결 |  |
| 2 | 데이터 범위 권한(부서/사용자별 제한) 필요 여부 | 8.1 | 업무 담당 |  | 미결 |  |
| 3 | 라이브러리 버전(WEB-INF/lib 부재) | 3.1 | 운영팀 |  | 미결 |  |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + Tiles 뷰 | @RestController + DTO |
| GenericServiceImpl/EgovAbstractServiceImpl | @Service |
| egovframework.rte.psl.dataaccess.mapper.Mapper | org.apache.ibatis.annotations.Mapper |
| EgovMap | 응답 DTO |
| EgovMessageSource | MessageSource |
| @SessionAttributes | 제거 |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController 1 / GenericServiceImpl 1 / GenericMapper 1
- [x] EgovMessageSource 사용 3건 / EgovPropertyService 미사용 / EgovIdGnrService 미사용
- [x] `${` 검색: 0건
- [x] DB 종속 문법: || 결합, TO_CHAR
- [x] 뷰 반환: regist.do (Tiles)
- [x] JSON 반환: ajaxSortSaveList.do, ajaxSelectLevelList.do
- [x] javax.servlet import: CplwLrgSortController.java:L5
- [x] 파일 업로드 없음 · 엑셀 없음 · 결재 연계 없음
- [x] 배치·연계: 배치 없음 / 연계 없음
