# CpecDetail 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.43)

`CpecDetailController`(`/cpec/detail/*`)는 일상업무 사전검토(일상감시) 대상 그룹웨어 결재문서(TB_COCM_GWDOC, EDAY_AUDIT_AT='1')의 **세부 목록 조회·엑셀 다운로드 전용** 프로그램이다. 쓰기 기능은 없다. CPW_020102가 진입 메뉴이고, CPW_020101(검토현황, `CpecSttusController`)은 부문별 건수 집계 행을 클릭하면 이 Controller의 search.do로 **드릴다운**한다(메뉴 ID를 CPW_020102로 바꿔 이동).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_020101 | 내부통제 관리 > 일상업무 사전검토 > 일상감시 검토현황 | 관리부서 CPW (MENU_TY_CD_ID=COM_005_002) | 호출 (드릴다운: `goMenu("/cpec/detail/search.do", "CPW_020102")`, 파라미터 srchSectDeptId·srchYy·srchSanctnBgnde·srchSanctnEndde 전달) | /cpec/detail/search.do | blueit/cpms/WebContent/WEB-INF/jsp/cpec/sttus/CpecSttusList.jsp:L76-80 |
| CPW_020102 | 내부통제 관리 > 일상업무 사전검토 > 일상감시 세부내역 | 관리부서 CPW (COM_005_002) | 진입 (메인 RSC `CPW_020102_01` MAIN_AT=Y) | list.do, search.do, exceldown.do (+ 부문 선택 `ct:comm` → CpecSttusMapper.sectList, 행 클릭 → common.js fn_docViewPopup(그룹웨어 문서 URL)) | blueit/cpms/WebContent/WEB-INF/jsp/cpec/detail/CpecDetailList.jsp:L33, L47, L56, L85 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L53, L55-57. 부서 구분: COM_005_002 메뉴는 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT에만 부여(INSERT_CPSOL_MENU.sql:L3112-3119, L3135-3142).
- **매핑서에 없는 추가 의존 (소스 확인)**
  - 화면 JSP가 다른 패키지의 SQL을 직접 사용: 부문 콤보 `queryKey="com.tyli.cpms.cpec.sttus.CpecSttusMapper.sectList"` (CpecDetailList.jsp:L33, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpec/sttus/CpecSttusMapper.xml:L49-60).
  - 데이터 원천: TB_COCM_GWDOC는 그룹웨어 결재문서 목록 배치(`cocmGwdocListImport`, MERGE)로 적재(blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cocm/gwdoc/CocmGwdocMapper.xml:L22, blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L105 — 등록문 주석 처리 상태).

### 메뉴별 프로그램 조합 (교차 참조)

| 메뉴ID | CpecDetailController | CpecSttusController | 그 외 | 근거 |
|---|---|---|---|---|
| CPW_020101 검토현황 | search.do (드릴다운) | 진입(list/search/view, 엑셀) | - | CpecSttusList.jsp:L76-80 |
| CPW_020102 세부내역 | 진입(list/search/exceldown) | sectList SQL만 사용(콤보) | common.js fn_docViewPopup | CpecDetailList.jsp:L33, L85, blueit/cpms/WebContent/js/common.js:L2031 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpec/detail/list.do | URL 경로에 "list" 포함 | CPW_020102 진입 | addReference가 결재일 조건을 **이번 달 1일~오늘로 초기화**(전달된 값 무시) | Controller.java:L35-42, L49-51 |
| /cpec/detail/search.do | srchSectDeptId(+srchSanctnBgnde/Endde) | CPW_020101 드릴다운 | 초기화 없이 전달 조건으로 조회. srchSectDeptId가 있으면 해당 부문 하위 전체 부서(CONNECT BY)로 필터 — 검토현황 건수 SQL과 **같은 조건**이어야 건수가 일치 | CpecSttusList.jsp:L77-79, Mapper XML:L64-70, CpecSttusMapper.xml:L9-21 |
| /cpec/detail/search.do | srchYy | CPW_020101 드릴다운 | 화면이 보내지만 SQL에서 사용 안 함(무시) | CpecSttusList.jsp:L77, Mapper XML:L52-76 |
| /cpec/detail/search.do | srchTy=no/sj + srchWrd | CPW_020102 | 문서번호/문서제목 LIKE | Mapper XML:L71-76 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpec/detail/CpecDetailController.java, ServiceImpl = .../cpec/detail/CpecDetailServiceImpl.java, VO = .../cpec/detail/CpecDetailVO.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpec/detail/CpecDetailMapper.xml, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql, GenericController = blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상 · 중 · 하 (템플릿 정의) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpecDetailController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 1개(CpecDetailList) React 전환. 검토현황 화면의 드릴다운 링크도 React 라우팅으로 연결 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpecDetailController(104줄), CpecDetailService(7줄), CpecDetailServiceImpl(14줄), CpecDetailMapper(9줄), CpecDetailVO(153줄), CpecDetailMapper.xml(79줄, SQL 1개) |
| 제외 범위 | 검토현황(cpec/sttus — 의존 관계만), 그룹웨어 문서 적재 배치(cocm/gwdoc), 엑셀 공통(ExcelUtil), 공통 베이스 |
| 전환 원칙 | 조회 조건·부문 계층 로직(CONNECT BY) 유지, 검토현황 건수와 세부 목록 건수 일치 보장 |
| 전제 조건 | DB 스키마(TB_COCM_GWDOC, TB_COSY_PSN_DEPT) 변경 없음 |
| 제약 사항 | 검토현황(CPW_020101)의 드릴다운 파라미터 계약(srchSectDeptId, 기간) 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 일상감시(일상감사) 문서 | TB_COCM_GWDOC.EDAY_AUDIT_AT='1'인 그룹웨어 결재문서 |
| 부문(SECT) | 최상위(UPPER_DEPT_ID='00000') 바로 아래이면서 하위 부서가 있는 활성 부서. 검토현황 집계 단위 |
| 드릴다운 | 검토현황 행 클릭 → 세부내역 search.do로 조건 전달 이동 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | Controller.java:L7-8 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | CONNECT BY, 스칼라 서브쿼리 |
| 엑셀 | Apache POI XSSFWorkbook (ExcelUtil.excelDownload) | POI 최신 SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164, L200 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, 세션 60분 (공통 기준선) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpecDetailVO.class)` (Controller.java:L28) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpec.detail | 일상감시 세부내역 조회·엑셀 | 5 | |
| com.tyli.cpms.cpec.sttus | 일상감시 검토현황(부문별 집계) | - | 드릴다운 호출자, sectList 제공 |
| com.tyli.cpms.cocm.gwdoc | 그룹웨어 문서 적재 | - | 데이터 원천 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 287줄 | Controller 104, Service 7, ServiceImpl 14, Mapper 9, VO 153 |
| Controller 수 / URL 수 | 1 / 직접 선언 0 + 오버라이드 2(list, exceldown) + 상속 URL 24개 | 화면 실사용 3개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 1 (select 1) | |
| JSP 수 | 1 | CpecDetailList |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | 예외, @Mapper | 업무 예외, @Mapper | Boot 관리 | 대체 | Controller.java:L23-24, Mapper.java:L5 |
| 2 | mybatis-paginator | 미확인 | 목록 페이징(부모 getPageBounds) | PageHelper/직접 | 최신 | 대체 | Controller.java:L54-55 |
| 3 | Apache POI | 미확인 | 엑셀 다운로드 | POI 최신(SXSSF) | 최신 | 변경 | ExcelUtil.java:L164-200 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper | 공통 기준선 |
| Apache POI | 미확인 (WEB-INF/lib 미보유) | 버전 미확인 → CVE 여부 확인 필요 | 최신 POI | ExcelUtil.java |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 소스에서 비공개 라이브러리 import 검색 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | | UTF-8, XSS 치환(검색어) | Boot 기본 / 출력 이스케이프 | web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | MapperConfigurer, typeAliases(EgovMap) | Mapper | @MapperScan | 변경 | context-mapper.xml |
| context-transaction.xml | tx:advice *Impl.* | list 조회도 쓰기 트랜잭션으로 감쌈 | @Transactional(readOnly=true) | 변경 | context-transaction.xml |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-133 |
| context-excel*.xml | 엑셀 View/유틸 | 엑셀 | 엑셀 서비스 Bean | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cpec.detailInfo('일상감시 세부내역'), cpw.cocm.docNo 등 13개 라벨, cpw.cpec.upperDept/sehighDept/topDept | 라벨 | 엑셀 파일명·시트명·헤더 | messages.properties 또는 프론트 i18n | blueit/cpms/src/main/resources/message/message-common.properties:L2440, Controller.java:L71-90 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpecDetailVO, CpecDetailService> | 상속 | Controller.java:L29 | 상속 URL 24개, list(부모와 사실상 동일)·exceldown 오버라이드, addReference(기간 초기화) | 상속 제거, 조회 2개 API만 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L8 | 자체 메서드 없음 | 상속 제거 | 하 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | Mapper.java:L7-8 | list만 XML 존재 | MyBatis @Mapper(list만) | 하 |
| EgovMap | 결과 타입 | Mapper XML:L6 | 목록 행 | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller.java:L36, L44, L57-61 | 예외 삼킴(StringUtil.exceptionMsg) | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L72-90 | 엑셀 라벨 | MessageSource | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 엑셀 | com.tyli.cpms.cosy.util.ExcelUtil | Y | 세부내역 엑셀 | 공통 엑셀 서비스 | Controller.java:L87-95 |
| 공통코드 태그 | ct:comm (queryKey 직접 지정) | Y | 부문 콤보 — **CpecSttusMapper.sectList를 JSP에서 직접 호출** | 부문 목록 API | CpecDetailList.jsp:L33 |
| 페이징 | /goPagination.do | Y | 목록 | page/size 응답 | CpecDetailList.jsp:L97 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (시스템 공통) | |
| cpec/sttus와 통합 | ① 각각 ② 일상감시 조회 서비스 1개(현황 집계 + 세부 목록) | ② 권장 (미결) | 두 프로그램이 같은 테이블·같은 부문 계층 조건(CONNECT BY PRIOR DEPT_ID = UPPER_DEPT_ID START WITH 부문)을 각각 구현 → 조건 단일화가 건수 일치 보장의 핵심 (Mapper XML:L64-70, CpecSttusMapper.xml:L12-21) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 기준선 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpec/detail/CpecDetailMapper.xml | MyBatis | CpecDetailMapper | 1 | CONNECT BY PRIOR/START WITH(2곳), TO_CHAR/TO_DATE, `||` 연결, REPLACE, UPPER LIKE | 유지(Oracle 고정) + 스칼라 서브쿼리 결함 수정 | 중 | Mapper XML |

| SQL id | 종류 | 호출 경로 | 테이블 | Oracle 종속 문법 | ${} | 출처 |
|---|---|---|---|---|---|---|
| list | select | list.do/search.do(페이징, CPW_020102·CPW_020101 드릴다운), exceldown.do(전체) | TB_COCM_GWDOC, TB_COSY_PSN_DEPT(×5: AB·AP·AU·AT 4단 상위 조인 + 부문명 스칼라 서브쿼리) | CONNECT BY ×2, TO_DATE/TO_CHAR | 없음 | Mapper XML:L6-78 |

- **${}**: 0건 (모든 조건 `#{}` 바인딩).
- **결함 의심 — 부문명(SECT_DEPT_NM) 스칼라 서브쿼리의 별칭 충돌 (존재하지 않는 컬럼 참조)**: 서브쿼리가 내부 테이블에 바깥과 같은 별칭 `A`를 쓴다(`FROM TB_COSY_PSN_DEPT A`). 가장 안쪽 `START WITH DEPT_ID = A.DRFT_DEPT_CD`의 `A`는 바깥 TB_COCM_GWDOC가 아니라 **가까운 TB_COSY_PSN_DEPT A**로 해석되는데, TB_COSY_PSN_DEPT에는 DRFT_DEPT_CD 컬럼이 없다(blueit/cpms/DATABASE/COMSOL/10.CREATE_ORACLE/CREATE_TB_COSOL.sql:L311-328). DDL 기준이면 ORA-00904로 **목록 SQL 전체가 실패**하고, Controller가 예외를 삼켜 빈 목록이 표시되며, 엑셀은 예외가 잡히지 않아 오류 페이지가 된다(Controller.java:L53-61, L91). 출처: Mapper XML:L12-24. 운영 DB 실제 컬럼과 실행 결과 확인 필요. TO-BE: 바깥 별칭을 명시적으로 다르게(예: 내부 `D`) 수정하고, 이 값이 검토현황 부문(CPW_124_001 제외 조건 포함)과 같은 규칙인지 맞춘다 — 세부 SQL에는 `DEPT_ID != CPW_124_001` 제외 조건이 없음(CpecSttusMapper.xml:L42 대비).
- 4단 상위 부서 조인(AP·AU·AT)은 부서 계층 깊이를 고정 가정. 엑셀 전용 컬럼(UPPER_DEPT/SEHIGH_DEPT/TOP_DEPT)이며 화면에는 표시 안 함(CpecDetailList.jsp:L74-80).
- 정렬: JSP 헤더 `orderNm`(DOC_NO, SECT_DEPT_NM 등)으로 PageBounds Order를 생성 — 컬럼명이 요청 파라미터에서 오므로 paginator의 정렬 문자열 처리 방식에 따라 주입 위험 여부 확인 필요(CpecDetailList.jsp:L74-80, GenericController.java:L775-790). 화면 헤더 '기안자'가 `orderNm="DRFT_DEPT_NM"`으로 잘못 지정(L79).
- GenericMapper id 중 view, duplchk, save, insert, update, updateSttus, delete는 XML에 없음 → 해당 상속 URL 호출 시 실패(7.1(B)).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + GenericServiceImpl 클래스 @Transactional | list(조회)만 | @Transactional(readOnly=true) | GenericServiceImpl.java:L26 |
| 쓰기 | 해당 없음 (화면 쓰기 기능 없음. 상속 쓰기 URL은 XML id 부재로 실패) | | 쓰기 API 미제공 | |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 채번 | 해당 없음 (조회 전용) | - | - |
| 날짜 저장 형식 | LAST_SANCTN_DE 'YYYYMMDD' 문자열. 조건은 REPLACE(화면값,'-',''), 조회는 TO_CHAR(TO_DATE()) | TB_COCM_GWDOC | DTO LocalDate 변환 (Mapper XML:L32, L58-63) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpec/detail/*")` (Controller.java:L27). 뷰: `tilessub/cpec/detail/CpecDetailList` (GenericController.java:L836-854). `list()` 오버라이드에는 @RequestMapping이 없지만 부모 메서드의 `{"/list.do","/search.do"}` 매핑을 그대로 사용(Spring의 상위 메서드 어노테이션 탐색, Controller.java:L44, GenericController.java:L143).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 오버라이드 list | /cpec/detail/list.do | GET/POST | String(뷰) | CpecDetailList (기간=이번 달 초기화) | 메뉴 진입 (CPW_020102) | GET /api/cpec/daily-audit-docs?from&to&sectDeptId&drftDeptNm&drafterNm&srchTy&srchWrd&page&size&sort — **검토현황 드릴다운과 공통** | 변경 | Controller.java:L35-64 |
| 오버라이드 list | /cpec/detail/search.do | GET/POST | String(뷰) | 동일(초기화 없음) | CpecDetailList.jsp:L47 (CPW_020102), **CpecSttusList.jsp:L79 (CPW_020101 드릴다운)** | 위와 동일 (기본 기간은 프론트에서 결정) | 변경 | |
| 오버라이드 exceldown | /cpec/detail/exceldown.do | POST | void (Response 직접 출력) | XLSX '일상감시 세부내역' 13컬럼, 페이징 없이 전체 | CpecDetailList.jsp:L56 | GET /api/cpec/daily-audit-docs/excel (같은 조건, 최대 건수 제한) | 변경 | Controller.java:L66-96 |

- 행 클릭은 서버 URL이 아니라 그룹웨어 문서 URL(DOC_URL) 팝업(common.js:L2031) → React에서 외부 링크 열기.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| view.do | 상세 | **RSC CPW_020102_03에 등록**되어 있으나 XML `view` id 없음 → 예외 삼킨 뒤 존재하지 않는 CpecDetailView 뷰 반환 → 오류 | 제거, RSC 정리 |
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do | 목록 | 동작(list SQL 결함 시 동일 실패) | 제거 |
| ajaxView.do, regist.do, modify.do | 상세/등록화면 | view id·JSP 없음 → 실패 | 제거 |
| save, insert, update, updateSttus, delete, ajaxSave, ajaxInsert, ajaxUpdate, ajaxUpdateSttus, ajaxDelete, ajaxDuplChk | 쓰기 | XML id 없음 → 실패(쓰기 위험은 없음) | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿·JSP 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpec/detail/{동작}.do | /api/cpec/daily-audit-docs |
| 요청 파라미터 | VO form + @SessionAttributes | Query DTO(GET) |
| 기본 기간 | list.do에서 서버가 이번 달로 강제 | 프론트 기본값, 서버는 받은 값만 사용 (드릴다운 파라미터 보존) |
| 페이징·정렬 | PageBounds + orderNm(컬럼명) | page, size, sort(허용 컬럼 화이트리스트) |
| 날짜 | 'YYYY-MM-DD' 문자열 | ISO 날짜 |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로깅·메뉴ID(selectedMenuId)·SysLog | *.do | AOP | dispatcher-servlet.xml:L40 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 모든 필드 바인딩(suserId 포함). 조회 전용이라 영향은 작으나 패턴 정리 대상 | 이 Controller | Query DTO | Controller.java:L98-103 |
| @SessionAttributes | 세션 | VO 보관(검색 조건 잔존) | 이 Controller | 제거 | Controller.java:L28 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| list try/catch | 예외를 로그만 남기고 빈 목록 표시 → SQL 실패(6.2 결함)가 사용자에게 드러나지 않음 | @RestControllerAdvice + 오류 응답 |
| exceldown | try/catch 없음 → SimpleMappingExceptionResolver 오류 JSP | 동일 공통 처리 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 업로드 | 해당 없음 | - | - |
| 엑셀 다운로드 | ExcelUtil.excelDownload(XSSFWorkbook), ROW_LIST=service.list(vo) 전체(페이징 없음), 컬럼 13개(docNo~topDept) | 건수 제한 없음 — 기간 조건을 비우면 일상감시 문서 전체 → 메모리 사용 증가 | SXSSF 스트리밍 + 최대 건수/기간 필수 (Controller.java:L69-95, ExcelUtil.java:L164-200) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 |
| 세션 상태 | @SessionAttributes 제거, 검색 조건은 URL 쿼리로 유지(드릴다운 링크 공유 가능) |
| 드릴다운 | 검토현황 React 화면 → 세부내역 라우트로 sectDeptId·기간 전달 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 | context-security.xml |
| URL 권한 등록 (CPW_020102) | TB_COSY_RSC CPW_020102_01 list.do, _02 search.do, _03 view.do(실패 URL), **_04 '/cprs/detail/exceldown.do'(경로 오기)**. MENU_RSC CPW_020102 → 01~04 | 엑셀 RSC 경로를 /cpec/detail/exceldown.do로 정정(또는 TO-BE 권한 재매핑) | MENU SQL:L942-945, L2324-2327 |
| **실제 엑셀 URL 미등록** | /cpec/detail/exceldown.do는 RSC에 없음 → 권한 검사 대상 밖(미매칭 URL 정책 확인 필요). 같은 오기가 검토현황 CPW_020101_04('/cprs/sttus/exceldown.do')에도 있음 | 기본 거부 + 명시 등록 | MENU SQL:L940, L945, context-security.xml:L106-133 |
| URL 권한 (CPW_020101 드릴다운) | 드릴다운은 search.do(CPW_020102_02)로 이동하므로 **CPW_020102 권한이 필요**. 현재 두 메뉴 모두 ROLE_ADMIN·MANAGE·CNFIT에 부여되어 문제 없음. 검토현황만 가진 역할이 생기면 드릴다운 실패 | 메뉴별 권한 분리 시 드릴다운 API 권한을 두 메뉴에 모두 부여 | MENU SQL:L3112-3119, L3135-3142 |
| 화면 제어만 있는 검증 | 해당 없음(쓰기 없음) | - | - |
| 데이터 권한 | 없음 — 권한자는 전 부문 문서 조회. 대외비 여부(EXTRNL_NON_DOC_AT)를 조회만 하고 필터·마스킹하지 않음 | 대외비 문서 노출 정책 확인 필요 | Mapper XML:L36 |
| 세션 사용자 | 사용 안 함 | - | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: ${} 0건
- [ ] 정렬 컬럼(orderNm → PageBounds Order) 화이트리스트 여부 확인 (6.2)
- [ ] XSS: 목록은 `<c:out>` 사용. DOC_URL을 그대로 팝업으로 엶 → URL 스킴 검증 필요(javascript: 등)
- [ ] 엑셀 RSC 경로 오기로 인한 권한 우회 (8.1)
- [ ] 대외비 문서 노출 정책

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 (이 프로그램) | - | - | - | - | - | - | 패키지 내 배치 클래스 없음 |
| (참고) 그룹웨어 결재문서목록 적재 | cocmGwdocListImport (TB_COSY_BATCH COM_00003, 등록문 주석) | COM_055_003 | TB_COCM_GWDOC MERGE | TB_COCM_GWDOC | 확인 필요 | cocm/gwdoc 문서에서 다룸 | INSERT_COMSOL_BASIS.sql:L105, CocmGwdocMapper.xml:L22 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 그룹웨어 문서 열람 | 그룹웨어 | 화면 링크 | DOC_URL 새 창 | common.js fn_docViewPopup | 사용자 클릭 | 프론트 링크 유지 | 서버 연계 아님 |
| 결재(사내 결재 모듈 com.tyli.cpms.cosy.sanctn) | - | - | - | 해당 없음 (조회 전용, 쓰기 경로 없음) | - | - | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg로 예외 로그 후 삼킴 | SLF4J + 오류 응답 |
| SQL 실패 가시성 | 목록 SQL 실패 시 빈 화면만 표시 | 오류 노출·모니터링 알림 |
| 엑셀 다운로드 이력 | 없음(CustomInterceptor SysLog만, 확인 필요) | 개인정보(기안자 사번·이름) 포함 엑셀이므로 다운로드 이력 기록 검토 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 시스템 공통 | 이 프로그램 고유 사항 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록 조회(행마다 CONNECT BY 스칼라 서브쿼리 + 4단 조인) 응답 시간 | AS-IS 이하 | 1개월·1년 기간 측정 |
| NF-002 | 정합성 | 검토현황 부문 건수 = 드릴다운 세부 목록 건수 | 100% 일치 | 부문·기간 조합 비교 |
| NF-003 | 자원 | 엑셀 다운로드 메모리 | 최대 건수 제한 내 OOM 없음 | 대용량 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| SQL 검증 | AS-IS list SQL을 운영 DB에서 실행(별칭 충돌 결함 여부 확인) → 수정 SQL과 결과 비교 | 결함 확인·결과 일치 |
| API 비교 | 조건 조합(기간, 부문, 기안부서명, 기안자, 문서번호/제목) | 건수·정렬 일치 |
| 공유 회귀 | CPW_020101 부문 클릭 → 세부 목록 건수가 집계와 같은지 | 일치 |
| 엑셀 | 컬럼 13개·라벨·정렬 | AS-IS 동일 |
| 권한 | CPW_020102 권한 없는 사용자의 목록·엑셀 접근 | 거부 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController/ServiceImpl 상속을 제거하고 목록·엑셀 2개 API만 제공한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-DAT-001 | list SQL을 MyBatis 3.5로 이관하고 CONNECT BY 등 Oracle 문법은 유지한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | SECT_DEPT_NM 스칼라 서브쿼리의 별칭 충돌(A.DRFT_DEPT_CD → TB_COSY_PSN_DEPT)을 수정하고 운영 DB 실행 결과로 검증한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 부문 필터·부문명 규칙을 검토현황(cpec/sttus)과 단일 구현으로 맞춰 건수를 일치시킨다(CPW_124_001 제외 규칙 포함) | 6.2, 5.3 | TC-DAT-003 | |
| REQ-DAT-004 | 조회 서비스는 readOnly 트랜잭션으로 둔다 | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | 목록 API를 CPW_020102 진입과 CPW_020101 드릴다운 **메뉴 공통**으로 설계하고 드릴다운 파라미터(sectDeptId, from, to)를 계약으로 고정한다 | 공유 현황 분기표, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 서버의 기본 기간 강제(list.do)를 제거하고 기본값은 프론트에서 정한다 | 7.1, 7.2 | TC-WEB-002 | |
| REQ-WEB-003 | 엑셀은 SXSSF 스트리밍·최대 건수 제한으로 제공한다 | 7.5 | TC-WEB-003 | |
| REQ-WEB-004 | 실패 URL(view.do 등)과 RSC CPW_020102_03을 정리한다 | 7.1(B), 8.1 | TC-WEB-004 | |
| REQ-WEB-005 | 정렬 파라미터는 허용 컬럼 화이트리스트로 받고 '기안자' 정렬 키 오류를 수정한다 | 6.2, 7.2 | TC-WEB-005 | |
| REQ-SEC-001 | 엑셀 RSC 경로 오기(/cprs/detail/exceldown.do)를 바로잡아 목록·엑셀 모두 CPW_020102 권한으로 보호하고 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 메뉴별 권한 분리 시 드릴다운 조회는 CPW_020101·CPW_020102 권한 모두 허용으로 명시한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 대외비 문서(EXTRNL_NON_DOC_AT) 노출 정책을 확정해 반영한다 | 8.1 | TC-SEC-003 | |
| REQ-NF-001 | 검토현황 건수와 세부 목록 건수 100% 일치 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향(드릴다운 계약)** — CPW_020101 검토현황은 search.do에 srchSectDeptId·srchSanctnBgnde/Endde 이름으로 조건을 넘긴다. 세부내역 화면 요구로 파라미터명·기본 기간 처리(list.do 초기화)를 바꾸면 드릴다운이 조건 없이 열리거나 이번 달로 덮여 집계와 다른 목록이 나옴 | 중 | 중 | REQ-WEB-001, REQ-WEB-002 | |
| RSK-002 | **공유로 인한 변경 영향(집계 규칙 이중 구현)** — 부문 하위 부서 조건이 CpecSttusMapper(건수)와 CpecDetailMapper(목록)에 따로 있음. 한쪽만 고치면 건수와 목록이 불일치 | 중 | 중 | REQ-DAT-003, 5.3 통합 | |
| RSK-003 | **공유로 인한 변경 영향(역방향 의존)** — 세부 화면이 CpecSttusMapper.sectList를 JSP에서 직접 호출. 검토현황 쪽에서 sectList를 바꾸거나 지우면 세부 화면 콤보가 깨짐 | 하 | 중 | 부문 목록 API 공통화 | |
| RSK-004 | 부문명 서브쿼리 별칭 충돌로 AS-IS 목록·엑셀이 이미 실패 중일 가능성 — 비교 테스트 기준선이 없음 | 상 | 중(DDL 기준 상) | REQ-DAT-002, 운영 DB 확인 | |
| RSK-005 | 엑셀 전체 추출로 메모리 부족 | 중 | 하 | REQ-WEB-003 | |
| RSK-006 | 엑셀 URL 미등록으로 권한 우회 | 중 | 중 | REQ-SEC-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 운영 DB에서 list SQL 실행 결과(ORA-00904 여부)와 TB_COSY_PSN_DEPT 실제 컬럼 | 6.2 | DBA·개발 | | 미결 | |
| 2 | 세부 목록의 부문 규칙에 CPW_124_001(제외 부서) 적용 여부 | 6.2 | 업무 담당 | | 미결 | |
| 3 | cpec/sttus와 단일 조회 서비스로 통합할지 | 5.3 | 아키텍트 | | 미결 | |
| 4 | 미매칭 URL(RSC 미등록) 접근 정책 — 기본 허용인지 | 8.1 | 보안 담당 | | 미결 | |
| 5 | 대외비 문서 조회·엑셀 허용 범위 | 8.1 | 업무·보안 담당 | | 미결 | |
| 6 | 엑셀 최대 건수·기간 필수 여부 | 7.5 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController + @SessionAttributes | @RestController (GET 목록·엑셀) |
| GenericServiceImpl | @Service @Transactional(readOnly=true) |
| EgovMap 결과 | 목록 DTO |
| PageBounds + orderNm | page/size/sort(화이트리스트) |
| ExcelUtil(XSSFWorkbook) | SXSSF 스트리밍 엑셀 서비스 |
| ct:comm queryKey=CpecSttusMapper.sectList | 부문 목록 API |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] 상속(GenericController/GenericServiceImpl), 오버라이드(list, exceldown, addReference) — 5.1, 7.1
- [x] ${} 0건, CONNECT BY 2곳 — 6.2
- [x] 존재하지 않는 컬럼 참조(별칭 충돌) — 6.2
- [x] RSC 등록·경로 오기 — 8.1
- [x] @SessionAttributes, DISALLOWED_FIELDS 빈 배열 — 7.3
- [x] 배치·메일·결재 — 해당 없음(9, 10)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 운영 DB에서 AS-IS SQL 실행 확인(15.2-1), 부문 규칙 결정(15.2-2)
2. 검토현황과 공통 조건 SQL/서비스 설계(5.3)
3. 목록 DTO·Mapper 이관, 엑셀 스트리밍
4. REST API + CPW_020101/020102 권한 매핑, RSC 정리
5. 검토현황 → 세부내역 드릴다운 건수 일치 회귀 테스트
