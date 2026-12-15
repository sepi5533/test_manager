# CpcaTargetDept 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.2)

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010208 | 내부통제 점검 > 내부통제 자율점검 > 대상부서 관리 | 관리부서(CPW) | 진입 (메뉴 메인 RSC `CPW_010208_01` MAIN_AT=Y) | list.do, search.do, view.do, regist.do, modify.do, save.do, update.do, delete.do, exceldown.do, temp/exceldown.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/targetdept/CpcaTargetDeptList.jsp:L43, L52-53, L109 / CpcaTargetDeptView.jsp:L42-46 / CpcaTargetDeptRegist.jsp:L25, L57, L121 / CpcaTargetDeptModify.jsp:L47-49, L97 |
| CPW_010202 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 계획관리 | 관리부서(CPW) | 팝업 (대상부서 다중 선택, viewType=M) | popup/list.do → popup/ajaxList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/plan/CpcaPlanRegist.jsp:L409-420 |
| CPW_010205 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 점검항목 | 관리부서(CPW) | 팝업 (viewType=M) | popup/list.do → popup/ajaxList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/chkiem/CpcaChkiemRegist.jsp:L275-286 |
| CPW_010206 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 보고항목 | 관리부서(CPW) | 팝업 (viewType=M) | popup/list.do → popup/ajaxList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/rptiem/CpcaRptiemRegist.jsp:L278-289 |
| CPS_010202 | 내부통제 점검 > 내부통제 자율점검 > 준법담당자 등록 | 현업(CPS) | 팝업 (대상부서 단건 선택, viewType=S) | popup/list.do, popup/search.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/targetuser/CpcaTargetUserRegist.jsp:L158-162 |
| CPW_010203 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 검토관리 | 관리부서(CPW) | 간접 (데이터 의존만, URL 직접 호출 없음) | 없음 — CpcaExcMngView.jsp는 /cpca/excmng/*, /cpca/plan/*만 호출 | blueit/cpms/WebContent/WEB-INF/jsp/cpca/exc/CpcaExcMngView.jsp:L214, L230, L242 (JSP·JS 전수 검색 결과 /cpca/targetdept/ 호출 0건) |
| CPW_010204 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | 관리부서(CPW) | 간접 (데이터 의존만, URL 직접 호출 없음) | 없음 — CpcaReportRegist/View는 /cpca/plan/popup/*, /cpca/retiem/choise/*만 호출 | blueit/cpms/WebContent/WEB-INF/jsp/cpca/report/CpcaReportRegist.jsp:L131, L156 / CpcaReportView.jsp:L90 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22, L32-40 (CPW), L156, L162-164 (CPS).
- CPW_010203·CPW_010204의 "간접" 판단 근거: 두 메뉴의 화면은 계획(TB_CPCA_PLAN_*)에 복사된 대상부서·점검항목·보고항목 스냅샷을 CpcaPlanController로 보여 준다. 스냅샷 원천이 이 프로그램의 TB_CPCA_TARGET_DEPT이므로(CpcaPlanMapper.copyAllItem, listDept) 데이터 구조를 바꾸면 영향을 받는다. 출처: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/plan/CpcaPlanMapper.xml:L173-191, L207-422, blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanServiceImpl.java:L96. 매핑서(screen_pgm_mapping.pdf 3장)에는 사용 메뉴로 기재되어 있으나 소스상 URL 호출은 확인되지 않음 → 매핑서 기재 근거는 확인 필요.
- **매핑서에 없는 추가 사용처 (소스 확인)**
  - Java 직접 호출: CpcaTargetUserServiceImpl이 `CpcaTargetDeptMapper`를 주입해 `list`(준법담당자 자동지정 대상부서 조회, srchUserAtmcAppnAt=Y)를 호출. 호출 경로: CPW_010209(준법담당자 관리) `/cpca/targetuser/mng/userCreate.do`와 배치 `cpcaPlanBatchController.execute`. 출처: blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetuser/CpcaTargetUserServiceImpl.java:L13-14, L24, L55-61, blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetuser/CpcaTargetUserMngController.java:L93-99, blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanBatchController.java:L38, L102, blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L441
  - 데이터 의존(다른 Mapper가 TB_CPCA_TARGET_DEPT를 직접 조인): CpcaChkiemMapper.xml(listDept, list 배열조건), CpcaRptiemMapper.xml(listDept, list 배열조건), CpcaPlanMapper.xml(listDept, copyAllItem), CpcaTargetUserMapper.xml(targetUserView, insertTargetUserAuto), CpcaTargetDeptSttusMapper.xml(list), CpcmRegistMapper.xml(authView). 출처: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/chkiem/CpcaChkiemMapper.xml:L121-123, L502, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/rptiem/CpcaRptiemMapper.xml:L134, L338, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml:L247-251, L290, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetdeptsttus/CpcaTargetDeptSttusMapper.xml:L24, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcm/regist/CpcmRegistMapper.xml:L233
  - 이름이 비슷한 `cpca/targetdeptsttus`(CpcaTargetDeptSttusController)는 별개 프로그램이며 TB_CPCA_TARGET_DEPT를 조회만 함(위 데이터 의존).

### 메뉴별 프로그램 조합 (CpcaTargetDept · CpcaChkiem · CpcaRptiem 교차 참조)

같은 메뉴군을 공유하는 3개 프로그램(CpcaTargetDept_pgm_request.md, CpcaChkiem_pgm_request.md, CpcaRptiem_pgm_request.md)의 메뉴별 사용 URL입니다.

| 메뉴ID | CpcaTargetDeptController | CpcaChkiemController | CpcaRptiemController | 그 외 함께 쓰는 프로그램 | 근거 |
|---|---|---|---|---|---|
| CPW_010202 계획관리 | popup/list.do(M) + popup/ajaxList.do | ajaxListAll.do (대상유형·대상부서 배열 조건) | ajaxListAll.do (같은 파라미터) | CpcaPlanController(진입) | CpcaPlanRegist.jsp:L325-332, L341, L371, L410 |
| CPW_010203 검토관리 | 간접(데이터) | 간접(데이터) | 간접(데이터) | CpcaExcMngController(진입), CpcaPlanController | CpcaExcMngView.jsp:L214, L230, L242 |
| CPW_010204 결과보고 | 간접(데이터) | 간접(데이터) | 간접(데이터) | CpcaReportController(진입), CpcaPlanController, CpcaRetiemController | CpcaReportRegist.jsp:L131, L156, CpcaReportView.jsp:L90 |
| CPW_010205 점검항목 | popup/list.do(M) + popup/ajaxList.do | 진입 (list·view·regist·modify·insert·update·delete·exceldown·mngRegist·sortRegist·ajax*) | - | - | CpcaChkiemList.jsp, CpcaChkiemRegist.jsp:L276 |
| CPW_010206 보고항목 | popup/list.do(M) + popup/ajaxList.do | - | 진입 (Chkiem과 같은 구성) | - | CpcaRptiemList.jsp, CpcaRptiemRegist.jsp:L279 |
| CPW_010208 대상부서 관리 | 진입 (CRUD·엑셀) | - | - | 공통 부서 팝업, 엑셀 업로드(/excel/upload.do) | CpcaTargetDeptRegist.jsp:L24-26 |
| CPS_010202 준법담당자 등록 | popup/list.do(S), popup/search.do | - | - | CpcaTargetUserController(진입) | CpcaTargetUserRegist.jsp:L159 |
| (참고) CPW_010209 준법담당자 관리 | Mapper 직접 호출(list) | - | - | CpcaTargetUserMngController | CpcaTargetUserServiceImpl.java:L61 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpca/targetdept/popup/list.do | viewType=M | CPW_010202, CPW_010205, CPW_010206 | 체크박스 다중 선택. 첫 화면은 서버 렌더링 후 검색·페이지 이동은 `popup/ajaxList.do`(JSON)로 다시 조회. 선택 결과 `{deptId, deptNm, targetTyCdNm}` 배열을 `opener.fn_setTargetDept(arr)`로 전달 (deptBgnde 없음) | CpcaTargetDeptPopupList.jsp:L26-35, L77-92, L163-182, L227-242, L305-319 |
| /cpca/targetdept/popup/list.do | viewType=S | CPS_010202 | 행 클릭 단건 선택. 검색은 `popup/search.do`(화면 재요청). `{deptId, deptNm, deptBgnde}`를 `opener.fn_setTargetDept(vo)`로 전달 | CpcaTargetDeptPopupList.jsp:L32, L94-99, L218-224 |
| /cpca/targetdept/popup/list.do | targetDeptIdArr (M), targetDeptId (S) | CPW_010202/05/06, CPS_010202 | 호출 화면이 이미 선택된 부서 ID를 넘기지만 서버 SQL(list)에서 사용하지 않음 → 선택 상태 복원은 서버에서 하지 않음 (확인 필요: 화면 측 map 초기화 여부) | CpcaPlanRegist.jsp:L418, CpcaTargetUserRegist.jsp:L160, CpcaTargetDeptMapper.xml:L46-69 |
| /cpca/targetdept/popup/list.do, popup/ajaxList.do | (서버 고정) srchDelAt=COM_001_001, pageUnit=10 | 팝업 사용 메뉴 전체 | 부서 상태 '사용'만, 페이지 크기 10 고정 (화면의 pageSize=5 값은 무시) | blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetdept/CpcaTargetDeptController.java:L154-155, L171-172, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericCode.java:L40, CpcaTargetDeptPopupList.jsp:L307 |
| /cpca/targetdept/list.do, search.do | srchDelAt (화면 선택값) | CPW_010208 | 관리 화면은 부서 상태 전체/선택 조회 (팝업과 달리 고정 안 함) | CpcaTargetDeptList.jsp:L24-27 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetdept/CpcaTargetDeptController.java, ServiceImpl = .../cpca/targetdept/CpcaTargetDeptServiceImpl.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetdept/CpcaTargetDeptMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpca/targetdept/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcaTargetDeptController (사용 메뉴 7개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 5개(List, View, Regist, Modify, PopupList)는 React로 별도 전환 (JSP→React 요구사항 정의서 참조). 팝업은 4개 화면(계획·점검항목·보고항목·준법담당자 등록)이 공통 컴포넌트로 사용 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcaTargetDeptController(190줄), CpcaTargetDeptService(8줄), CpcaTargetDeptServiceImpl(75줄), CpcaTargetDeptMapper(14줄), CpcaTargetDeptVO(237줄), CpcaTargetDeptMapper.xml(214줄, SQL 6개 + sql 조각 1개), validator/cpca/targetdept/CpcaTargetDept.xml(24줄) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 공통 부서 선택 팝업(goFindDeptPopup), 엑셀 업로드(/excel/upload.do, deptUploadService), 공통코드 태그(ct:comm), 페이지네이션(/goPagination.do). cpca/targetdeptsttus는 별개 프로그램(의존 관계만 기재) |
| 전환 원칙 | 업무 로직(대상부서 MERGE·이력 관리, 준법담당자 자동지정 직책 관리, 논리 삭제)은 유지하고 프레임워크만 전환 / 팝업 API는 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPCA_TARGET_DEPT, _HIST, _RSP, _RSHS) 변경 없음 |
| 제약 사항 | 팝업 API를 쓰는 4개 화면(CPW_010202/05/06, CPS_010202)과 Mapper를 직접 쓰는 CpcaTargetUserServiceImpl(CPW_010209·배치)을 동시에 검증해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS / eGovFrame 실행환경 라이브러리 |
| 대상부서(TARGET_DEPT) | 자율점검을 수행하는 부서. 대상유형(TARGET_TY_CD_ID, 코드그룹 CPW_030)으로 분류 |
| 준법담당자 자동지정(USER_ATMC_APPN_AT) | Y이면 지정 직책(RSP_ID) 보유자를 준법담당자로 자동 생성(CpcaTargetUserServiceImpl.userCreate) |
| 이력(HIST/RSHS) | 대상부서·직책의 변경 이력. HIST_ENDDE='99991231'이 현재 행 |
| viewType | 팝업 모드. M=다중 선택, S=단건 선택 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | Controller.java:L8-9, ServiceImpl.java:L3 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | Oracle PL/SQL 익명 블록(BEGIN…END) 사용 |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpcaTargetDeptVO.class)` — VO를 세션에 보관하므로 관리 화면(CPW_010208)의 검색 조건이 같은 세션의 팝업 호출에 남을 수 있음 (확인 필요, 15.1 RSK-003) (Controller.java:L33) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpca.targetdept | 자율점검 대상부서 관리 + 대상부서 선택 팝업 | 5 | |
| com.tyli.cpms.cpca.targetuser | 준법담당자 (이 프로그램 Mapper를 직접 사용) | - | 의존 대상, 범위 외 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 대상 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 524줄 | Controller 190, Service 8, ServiceImpl 75, Mapper 14, VO 237 |
| Controller 수 / URL 수 | 1 / 직접 선언 5개(temp/exceldown, popup/list, popup/search, popup/ajaxList, popup/ajaxSearch) + 오버라이드 3개(save, modify, exceldown) + 상속 URL 28개 | 화면 실사용 15개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 6 (select 2, insert 2, delete 2) + sql 조각 1 | save·delete·saveRsp·deleteRsp는 PL/SQL 익명 블록 |
| JSP 수 | 5 | List, View, Regist, Modify, PopupList |
| 배치 Job 수 | 0 (직접) | 간접: cpcaPlanBatchController가 Mapper.list 사용 (9장) |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | Controller.java:L27-28 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | Controller.java:L29, blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetdept/CpcaTargetDeptMapper.java:L6-8 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 | PageHelper 또는 직접 페이징 | 최신 | 대체 | Controller.java:L155, L172 |
| 4 | Apache POI (XSSF) | 미확인 | 엑셀 다운로드(ExcelUtil.excelDownload) | POI 최신 (SXSSF) | 최신 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L50-56, L164 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpca/targetdept/CpcaTargetDept.xml |
| 6 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |
| jxls 1.x (ExcelUtil import) | 미확인 | 구버전 | 이 프로그램은 excelDownload(POI)만 사용, jxls 미사용 | ExcelUtil.java:L48 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 import하는 비공개 jar 없음 (검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 비고(targetRm) 입력 | 출력 이스케이프(React) | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(com.tyli.cpms) | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | ServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | secured-object-config sqlRolesAndUrl (TB_COSY_RSC 기반 regex) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L93, L102-133 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView | 뷰·JSON | @RestController | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ca.targetDept.info | "준법 대상부서" | 엑셀 파일명·팝업 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1422 |
| message-common.properties | cpw.ca.targetDept.msg.noDept | "대상부서를 지정하세요" | save 서버 검증 메시지 | messages.properties | message-common.properties:L1432 |
| message-common.properties | cpw.ca.targetDept.msg.noRsp | "직책을 선택하세요" | 화면 검증(서버 검증 없음) | messages.properties | message-common.properties:L1434 |
| message-common.properties | dept.uploadTempInfo | "부서 업로드 템플릿" | 템플릿 엑셀 파일명 | messages.properties | message-common.properties:L494 |
| message-common.properties | cpw.ca.targetDept.* (라벨) | - | **계획관리(CpcaPlanRegist/View) 화면도 같은 키 사용** | 키 유지 | CpcaPlanRegist.jsp:L66-67 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcaTargetDeptVO, CpcaTargetDeptService> | 상속 | Controller.java:L34 | 상속 URL 28개 + save/modify/exceldown 오버라이드 | 상속 제거, 실사용 기능만 REST 메서드로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L12, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | save/update 오버라이드, delete는 부모(fileService·sanctnService 호출 포함) | 상속 제거, 결재·파일 호출 제거(대상 아님) | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpcaTargetDeptMapper.java:L8-9 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 사용 | Controller.java:L128-132, Mapper XML:L46 | 템플릿 행, 목록 결과 | DTO | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L50, L60, L99-109, L124-136, L164 | 메시지·엑셀 라벨 | MessageSource | 하 |
| BaseException / EgovBizException | throws / catch | Controller.java:L68-71, L86-89, L158-161, L175-178 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 사용 | Controller.java:L155-156, L172-173 | 페이징 | 페이징 DTO | 하 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO.suserId = CommonUtil.getUserId() (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44) | RGS/UPD_USER_ID | SecurityContextHolder 유틸 | 중 |
| ComDefaultBeanValidator | 부모 호출 | Controller.java:L52 (save), GenericController.java:L348 (update) | 입력 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 공통코드 태그 | ct:comm (CommTag) | Y | 대상유형(CPW_030), 부서상태(COM_001), 직책 목록(CommonMapper.rsp…) | 공통코드 API | CpcaTargetDeptRegist.jsp:L18, L45, CpcaTargetDeptList.jsp:L12, L26 |
| 부서 선택 팝업·엑셀 업로드 | common.js goFindDeptPopup / goDeptExcelUp(/excel/upload.do, deptUploadService) | Y | 등록 화면 대상부서 추가 | 공통 API | blueit/cpms/WebContent/js/common.js:L1163-1176, L1194-1230, L1839 |
| 결재 | SanctnService | Y | GenericServiceImpl.delete가 comSanctn("D") 호출 (요청 파라미터 sanctnVriablNm이 있을 때만 동작) | 호출 제거 | GenericServiceImpl.java:L142-146, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L104-110 |
| 첨부파일 | FileService | Y | GenericServiceImpl.delete가 comFile("D") 호출 (fileVriablNm 파라미터 있을 때만) | 호출 제거 | GenericServiceImpl.java:L143, blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L56-62 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통) | 발주 기관 확인 필요 |
| 팝업 API 위치 | 이 프로그램에 유지 / 공통 모듈로 분리 | 미결 — 4개 화면 공통이므로 `/api/cpca/target-depts/selectable` 단일 API 권장 | 공유 현황 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpca/targetdept/CpcaTargetDeptMapper.xml | MyBatis | CpcaTargetDeptMapper | 6 (+sql 조각 1) | PL/SQL 익명 블록(BEGIN…END), MERGE INTO … USING DUAL, LISTAGG … WITHIN GROUP, TO_CHAR(SYSDATE-1,'YYYYMMDD'), NVL, `\|\|` | Oracle 유지 시 그대로 이관. 블록은 Java 서비스의 개별 SQL로 분해 권장(테스트 용이) | 중 | Mapper XML 전체 |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| (sql) targetDeptColumns | 조각 | TB_CPCA_TARGET_DEPT A, TB_COSY_PSN_DEPT_HIST D/E(HIST_ENDDE='99991231'), TB_COSY_CODE B/C, 서브쿼리 TB_CPCA_TARGET_DEPT_RSP, TB_COSY_PSN_RSP | list, view | LISTAGG(… ) WITHIN GROUP, `'[' \|\| RSP_ID \|\| '] '`, TO_CHAR | 없음 | **DEL_AT 컬럼에 C.CODE_NM(부서 상태명)을 별칭 → VO.delAt에 대상부서 삭제여부가 아닌 부서상태명이 들어감** | Mapper XML:L5-43 (L19) |
| list | select (EgovMap) | 위 조각 | GenericServiceImpl.list ← list.do/search.do, popup/list.do, popup/ajaxList.do, exceldown.do, **CpcaTargetUserServiceImpl.userCreate** | `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | 고정 A.DEL_AT='N'. srchDelAt는 부서상태(D.STTUS_CD_ID) 조건. srchTy dept/upDept/bestDept. 고정 ORDER BY (화면 정렬은 paginator가 감쌈) | Mapper XML:L46-69 |
| view | select (VO) | 위 조각 | view.do, modify.do | 위와 같음 | 없음 | DEL_AT 조건 없음 → 삭제된 부서도 조회됨 | Mapper XML:L72-75 |
| save | insert (PL/SQL 블록 3문) | ① MERGE TB_CPCA_TARGET_DEPT ② UPDATE TB_CPCA_TARGET_DEPT_HIST(이전 현재행 종료) ③ MERGE TB_CPCA_TARGET_DEPT_HIST | save.do(서비스 루프), update.do(서비스 update 오버라이드가 save 호출) | MERGE … USING DUAL, TO_CHAR(SYSDATE-1), NVL, SYSDATE | 없음 | 등록·수정 공용. 같은 날 재저장 시 이력 행 갱신 | Mapper XML:L78-135 |
| delete | delete (PL/SQL 블록 2문) | UPDATE TB_CPCA_TARGET_DEPT/HIST SET DEL_AT='Y' | delete.do, ajaxDelete.do | SYSDATE | 없음 | 논리 삭제. 직책(RSP/RSHS)은 삭제하지 않음 | Mapper XML:L138-155 |
| saveRsp | insert (PL/SQL 블록 2문) | TB_CPCA_TARGET_DEPT_RSP, TB_CPCA_TARGET_DEPT_RSHS | ServiceImpl.save/update (자동지정 Y) | TO_CHAR(SYSDATE,'YYYYMMDD') | 없음 | 직책 1건당 1회 호출 | Mapper XML:L158-183 |
| deleteRsp | delete (PL/SQL 블록 3문) | DELETE RSP, DELETE RSHS(현재행), UPDATE RSHS(직전 이력 종료) | ServiceImpl.save/update (항상) | TO_CHAR(SYSDATE-1), 상관 서브쿼리 MAX(HIST_ENDDE) | 없음 | 현재 이력을 지우고 이전 종료 이력을 어제로 재설정하는 복잡한 이력 처리 — 결과 비교 필수 | Mapper XML:L186-212 |

- GenericMapper에 선언됐지만 XML에 없는 id: `insert`, `update`, `duplchk`, `updateSttus` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java). 상속 URL insert.do / ajaxInsert.do / ajaxDuplChk.do / updateSttus.do / ajaxUpdateSttus.do는 호출 시 MyBatis BindingException → Controller가 삼키고 실패 메시지. update.do·ajaxUpdate.do는 ServiceImpl.update 오버라이드가 `mapper.save`를 쓰므로 정상 동작(ServiceImpl.java:L53-72).
- **SQL Injection 위험 (`${}`)**: Mapper XML `${}` 사용 0건. validator XML의 `${var:maxByte}`는 commons-validator 치환자로 SQL과 무관(CpcaTargetDept.xml:L17).
- **잠재 위험 (확인 필요)**: 목록 정렬 헤더 `orderNm="TARGET_DEPT_ID"` 등 컬럼명이 클라이언트에서 전달되어 CommonVO 정렬값 → PageBounds → OffsetLimitInterceptor가 ORDER BY에 삽입. 인터셉터 소스 부재로 이스케이프 여부 확인 불가 (CpcaTargetDeptList.jsp:L76-83, GenericController.java:L792-806, sql-mapper-config.xml:L16-17).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, *Impl.* | ServiceImpl의 save(부서 N건 × (MERGE 블록 + 직책 삭제 + 직책 M건)), update, delete 전체가 1 트랜잭션 | @Transactional | 일부 부서 저장 실패 시 전체 롤백 — 유지 |
| 어노테이션 | GenericServiceImpl @Transactional (중복) | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 예외 삼킴 | Controller가 예외를 잡아 FlashAttribute 메시지로 전달 | 서비스 경계에서는 전파되어 롤백됨 | @RestControllerAdvice | Controller.java:L64-72 |
| 다른 서비스의 사용 | CpcaTargetUserServiceImpl.userCreate가 같은 Mapper.list를 자신의 트랜잭션 안에서 호출 | 준법담당자 생성 트랜잭션 | Mapper 대신 대상부서 조회 서비스 메서드 제공 | CpcaTargetUserServiceImpl.java:L61 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 대상부서 ID | 채번 없음 — 인사 부서 ID(TB_COSY_PSN_DEPT)를 그대로 PK로 사용, MERGE로 upsert | TB_CPCA_TARGET_DEPT | 유지 |
| 이력 키 | (TARGET_DEPT_ID, HIST_BGNDE=오늘) MERGE | TB_CPCA_TARGET_DEPT_HIST, _RSHS | 유지. 날짜 기준이 DB SYSDATE이므로 서버 타임존과 무관 — 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpca/targetdept/*")` (Controller.java:L32). 뷰 규칙: `tilessub/cpca/targetdept/CpcaTargetDept{List|View|Regist|Modify}`, 팝업 `tilespopup/cpca/targetdept/CpcaTargetDeptPopupList` (GenericController.java:L836-854, Controller.java:L91, L165).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpca/targetdept/list.do | GET/POST | String(뷰) | CpcaTargetDeptList (list, cpcaTargetDeptVO) | 메뉴 진입, Regist/Modify 목록 버튼 (CPW_010208) | GET /api/cpca/target-depts?targetTyCdId&userAtmcAppnAt&deptSttusCdId&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164 |
| 상속 search | /cpca/targetdept/search.do | GET/POST | String(뷰) | 동일 | CpcaTargetDeptList.jsp:L43, CpcaTargetDeptView.jsp:L42 (CPW_010208) | 위와 동일 | 변경 | GenericController.java:L143 |
| 상속 view | /cpca/targetdept/view.do | GET/POST | String(뷰) | CpcaTargetDeptView | CpcaTargetDeptList.jsp:L109, update 후 리다이렉트 (CPW_010208) | GET /api/cpca/target-depts/{deptId} (rspIds, rspNms 포함) | 변경 | GenericController.java:L203-218 |
| 상속 regist | /cpca/targetdept/regist.do | GET/POST | String(뷰) | CpcaTargetDeptRegist | List.jsp:L52, View.jsp:L43 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-236 |
| **오버라이드** modify | /cpca/targetdept/modify.do | GET/POST | String(뷰) | **CpcaTargetDeptModify** (Regist 아님) | View.jsp:L45 | 상세 API 재사용 | 제거 | Controller.java:L78-92 |
| **오버라이드** save | /cpca/targetdept/save.do | POST | ModelAndView(Redirect) | targetDeptIdArr 비면 VALIDATE + Regist 뷰, 성공·실패 → redirect list.do + Flash | Regist.jsp:L121 (CPW_010208) | POST /api/cpca/target-depts (body: deptIds[]·deptBgndes[]·targetTyCdId·userAtmcAppnAt·rspIds[]·targetRm) → 일괄 upsert | 변경 | Controller.java:L47-76, ServiceImpl.java:L18-51 |
| 상속 update | /cpca/targetdept/update.do | POST | ModelAndView(Redirect) | validateCheck 후 service.update(오버라이드: 직책 재등록 + mapper.save) → redirect view.do | Modify.jsp:L97 | PUT /api/cpca/target-depts/{deptId} | 변경 | GenericController.java:L343-367, ServiceImpl.java:L53-72 |
| 상속 delete | /cpca/targetdept/delete.do | POST | ModelAndView(Redirect) | 논리 삭제 → redirect list.do | View.jsp:L46, Modify.jsp:L49 | DELETE /api/cpca/target-depts/{deptId} | 변경 | GenericController.java:L407-424 |
| **오버라이드** exceldown | /cpca/targetdept/exceldown.do | GET/POST | void(엑셀 스트림) | service.list 전체 → POI xlsx 8컬럼 | List.jsp:L53 | GET /api/cpca/target-depts/excel | 변경 | Controller.java:L94-115 |
| **추가** temp/exceldown | /cpca/targetdept/temp/exceldown.do | GET/POST | void(엑셀) | 업로드 템플릿(부서코드·부서명 헤더 1행) | Regist.jsp:L25 | GET /api/cpca/target-depts/excel-template (또는 정적 파일) | 변경 | Controller.java:L117-142 |
| **추가** popup/list | /cpca/targetdept/popup/list.do | GET/POST | String(뷰) | PopupList (srchDelAt 고정, pageUnit 10, POPUP_TITLE, viewType 유지) | CPW_010202 CpcaPlanRegist.jsp:L410 / CPW_010205 CpcaChkiemRegist.jsp:L276 / CPW_010206 CpcaRptiemRegist.jsp:L279 / CPS_010202 CpcaTargetUserRegist.jsp:L159 | **메뉴 공통** GET /api/cpca/target-depts/selectable?targetTyCdId&srchTy&srchWrd&page&size (부서상태 사용 고정, targetDeptBgnde 포함) | 변경 | Controller.java:L144-166 |
| **추가** popup/search | /cpca/targetdept/popup/search.do | GET/POST | String(뷰) | 동일 (addReference 미호출) | PopupList.jsp:L32 (viewType=S일 때) | 위와 동일 | 변경 | Controller.java:L144 |
| **추가** popup/ajaxList | /cpca/targetdept/popup/ajaxList.do | POST | jsonView | {list, cpcaTargetDeptVO.pageTotalCnt} | PopupList.jsp:L174 (viewType=M일 때) | 위와 동일 | 변경 | Controller.java:L168-181 |

- 화면 공통 include: `/goPagination.do` (List.jsp:L101, PopupList.jsp:L106), 부서 선택 팝업·엑셀 업로드(common.js) — 공통 프로그램 소관.

**(B) 상속·선언으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| popup/ajaxSearch.do | 팝업 JSON 검색 | 선언만 있고 호출 없음 (Controller.java:L168) | 제거 |
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do, ajaxView.do | 목록/상세 | 동작함. ajaxList.do는 팝업과 달리 srchDelAt 고정이 없음 | 제거 |
| insert.do, ajaxInsert.do | 입력 | XML `insert` id 없음 → 실패 | 제거 |
| ajaxSave.do | save | service.save는 동작하지만 Controller의 targetDeptIdArr 검증을 거치지 않음 | 제거 |
| ajaxUpdate.do | 수정 | 동작 | 제거 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | 상태/중복 | XML id 없음 → 실패 | 제거 |
| ajaxDelete.do | 삭제 | 동작 (논리 삭제), URL 권한 미등록(8.1) | 제거, 즉시 차단 권장 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿명 미설정, 사용 안 함 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpca/targetdept/{동작}.do | /api/cpca/target-depts REST, 선택용은 /selectable 하위 리소스 |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes | JSON DTO, 조회는 Query Param, 세션 상태 없음 |
| 응답 형식 | Tiles JSP, Redirect+Flash, jsonView | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds, 팝업은 pageUnit 10 고정 | page, size (팝업 기본 10) |
| 날짜 | UPD_DT 'YYYY-MM-DD', HIST_BGNDE 'YYYYMMDD' 문자열 | 기존 형식 유지 여부 프론트 합의 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴ID 세션 저장, SysLog 저장 | *.do | HandlerInterceptor/AOP | dispatcher-servlet.xml:L40 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 → suserId·delAt 등 모든 필드 바인딩 | 이 Controller | DTO로 제한 | Controller.java:L183-188 |
| @SessionAttributes | 세션 | VO 세션 보관 | 이 Controller | 제거 | Controller.java:L33 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | 팝업 목록 실패 시 빈 목록으로 정상 응답 (Controller.java:L158-162, L175-179) | 예외 전파 + 공통 처리 |
| 대상부서 미선택 | VALIDATE + cpw.ca.targetDept.msg.noDept | 400 + 메시지 키 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | exceldown 오버라이드, ExcelUtil.excelDownload(POI XSSF). 컬럼 8개: targetDeptId, targetDeptNm, upperDeptNm, bestUpperDeptNm, targetTyCdNm, userAtmcAppnAt, delAt(실제는 부서상태명), updDt | 전체 건 (페이징 없음) | POI SXSSF 스트리밍. delAt 라벨/값 불일치 정정 여부 결정 (Controller.java:L94-115) |
| 업로드 템플릿 | temp/exceldown — 하드코딩 헤더 1행 엑셀 | - | 정적 템플릿 파일 또는 API (Controller.java:L117-142) |
| 엑셀 업로드 | 공통 /excel/upload.do (serviceNm=deptUploadService) → 화면에 부서 목록만 채움, 저장은 save.do | 공통 모듈 | 공통 업로드 API 연계 (common.js:L1163-1176) |
| 첨부파일 | 해당 없음 (fileVriablNm 파라미터를 보내지 않음) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 팝업은 매 요청 독립 조회 |
| 팝업 → 화면 전달 | AS-IS는 opener.fn_setTargetDept 콜백. TO-BE는 React 공통 모달 컴포넌트(onSelect)로 대체, M/S 모드와 반환 필드(deptId, deptNm, targetTyCdNm, deptBgnde)를 통일 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml:L26-99 |
| URL 권한 등록 (CPW_010208) | TB_COSY_RSC CPW_010208_01~11: list, search, view, regist, modify, save, update, delete, exceldown, popup/list, popup/search. MENU_RSC는 CPW_010208에 01~11 연결 | REST 경로별 권한 재매핑 | MENU SQL:L486-496, L1859-1869 |
| URL 권한 등록 (CPS_010202) | MENU_RSC CPS_010202 → CPW_010208_10, _11 (팝업 목록·검색만) | 현업 권한은 selectable API만 허용 | MENU SQL:L1880-1881 |
| **미등록 URL** | temp/exceldown.do, popup/ajaxList.do, popup/ajaxSearch.do 및 미사용 상속 URL(ajaxDelete.do 등)은 TB_COSY_RSC에 없음. sqlRolesAndUrl은 등록된 RSC_PTTRN만 regex로 보호 → 미등록 URL은 권한 검사 대상에서 빠짐 (확인 필요: egov-security의 미매칭 URL 기본 정책) | 모든 API에 명시적 권한 규칙, 기본 거부 | context-security.xml:L104-133 |
| 메뉴별 권한 의존 | CPW_010202/05/06 메뉴의 MENU_RSC에는 targetdept 팝업이 없음 — 해당 사용자가 CPW_010208 권한(ROLE_ADMIN/MANAGE/CNFIT는 COM_005_002 메뉴 전체 보유)을 가진 덕분에 동작 | TO-BE에서 선택 API를 각 메뉴 권한에 명시 연결 | MENU SQL:L1776-1785, L3112-3119, L3134-3146 |
| 현업 권한 | ROLE_STOPRT/COACH/INFPT/AUDIT/MNGMT는 COM_005_003 메뉴(CPS_010202 포함) → 팝업 목록·검색 허용. 그러나 viewType=M의 popup/ajaxList는 미등록 | 동일 | MENU SQL:L3116-3125, L3147-3158 |
| 세션 사용자 | VO 생성 시 suserId = CommonUtil.getUserId(). ServiceImpl.save는 `new CpcaTargetDeptVO()`로 새 VO를 만들어 저장하므로 저장 시점 로그인 ID 사용, update/delete는 요청 바인딩 VO 사용 | 서버에서 인증 정보로 설정 | ServiceImpl.java:L23, CommonVO.java:L126 |
| **사용자 ID 위조 가능성** | DISALLOWED_FIELDS 빈 배열 + CommonVO.setSuserId public → update.do/delete.do에서 `suserId` 파라미터로 UPD_USER_ID 변조 가능 (확인 필요: 바인딩 순서) | DTO에서 제외 | Controller.java:L183-188, CommonVO.java:L581-583 |
| **화면 제어만 있는 검증** | 준법담당자 자동지정 Y일 때 직책 필수(cpw.ca.targetDept.msg.noRsp)는 JS에서만 검사 — 서버는 rspIdArr 없으면 직책 없이 저장 | 서버 검증 추가 | Regist.jsp:L98-107, Modify.jsp:L81-90, ServiceImpl.java:L32-46 |
| 화면 버튼 제어 | View.jsp는 `delAt != 'Y'`일 때만 수정·삭제 버튼 표시하지만 delAt에는 부서상태명이 들어가 항상 표시됨. 삭제된 부서도 view.do로 조회·수정 가능 | 서버에서 삭제 상태 검사 | View.jsp:L44-47, Mapper XML:L19, L72-75 |
| 데이터 권한 | 없음 | 요건 확인 필요 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper XML `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] XSS: PopupList.jsp:L94 `fn_view('${r.targetDeptId}', '${r.targetDeptBgnde}', '${r.targetDeptNm}')` — JS 문자열에 이스케이프 없이 출력(부서명에 `'` 포함 시 깨짐/스크립트 삽입). TO-BE React에서 해소
- [ ] CSRF: 상태 변경 URL이 GET도 허용(@RequestMapping 메서드 미지정)
- [ ] 미등록 URL(ajaxDelete.do 등) 권한 우회 (8.1)
- [ ] suserId 바인딩 (8.1)
- [ ] 오류 메시지에 예외 문구 노출 (GenericController.java:L971-982)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| (간접) 자율점검 정기 월별 점검계획 생성 | 사내 배치(TB 등록 CPW_00001, bean cpcaPlanBatchController) → CpcaTargetUserService.userCreate → **CpcaTargetDeptMapper.list(srchUserAtmcAppnAt=Y)** | 배치 등록 정보 따름 (확인 필요) | 자동지정 대상부서의 준법담당자 생성 | TB_CPCA_TARGET_DEPT(+_RSP), TB_CPCA_TARGET_USER* | 확인 필요 | 대상부서 조회를 서비스 메서드로 제공하고 배치는 그것을 호출. list SQL의 페이징·정렬 변경이 배치 결과에 영향 없게 별도 메서드 분리 | CpcaPlanBatchController.java:L38, L102, CpcaTargetUserServiceImpl.java:L55-61, INSERT_CPSOL_BASIS.sql:L441 |

이 패키지 자체에는 @Scheduled, Quartz, JobLauncher 사용 없음 (검색 결과 0건).

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | HttpURLConnection/RestTemplate/메일 사용 없음 (검색 결과 0건). 결재(com.tyli.cpms.cosy.sanctn) 업무 연동 없음 — GenericServiceImpl.delete가 형식상 comSanctn을 호출하나 sanctnVriablNm 파라미터를 보내는 화면 없음 | - | 호출 제거 | GenericServiceImpl.java:L144, SanctnServiceImpl.java:L104-110 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (Controller.java:L87-89, L159-161) | SLF4J, 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor SysLog (URL 접미어 기준 처리코드) | 감사 로그 이관 |
| 이력 데이터 | 업무 이력 테이블(_HIST, _RSHS)로 변경 이력 보존 | 유지 (법적·감사 요건 확인 필요) |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse, WAR, 수동 (공통 기준선) | 시스템 공통 문서 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 대상부서 목록·선택 API 응답 시간 (행마다 LISTAGG 서브쿼리 2개) | AS-IS 이하 | API 비교·부하 테스트 |
| NF-002 | 정합성 | 대상부서·직책 이력(_HIST, _RSHS)이 AS-IS와 같은 규칙으로 생성 | 이력 행 100% 일치 | 날짜 시나리오(당일 재저장, 익일 수정) 비교 |
| NF-003 | 호환 | 팝업 API를 쓰는 4개 화면 동시 동작 | 시나리오 통과 | 통합 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 대상부서 일괄 저장(자동지정 Y/N, 직책 N건), 수정, 논리 삭제 | 주요 분기 100% |
| SQL 결과 비교 | save/deleteRsp/saveRsp 블록 결과(4개 테이블)를 날짜 시나리오별 비교 | 100% 일치 |
| API 비교 테스트 | 목록·선택 API를 AS-IS list/popup 결과와 비교 | 데이터 일치 |
| 통합 테스트 (공유) | CPW_010202 계획 등록, CPW_010205/06 항목 등록, CPS_010202 준법담당자 등록에서 대상부서 선택 / CPW_010209 자동생성·배치 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면 실사용 기능(목록·상세·일괄저장·수정·삭제·엑셀·템플릿·선택 목록)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고, delete에서 형식상 호출되던 첨부파일·결재 공통 처리를 제거한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | egov @Mapper·EgovMap·BaseException·EgovMessageSource를 MyBatis 표준·DTO·업무 예외·MessageSource로 대체하고 메시지 키(cpw.ca.targetDept.*)는 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-DAT-001 | Mapper XML SQL 6개(list, view, save, delete, saveRsp, deleteRsp)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 대상부서 저장은 MERGE 기반 upsert와 이력(당일 행 갱신, 이전 현재행 종료일=어제) 규칙을 유지한다 | 6.2 save | TC-DAT-002 | |
| REQ-DAT-003 | 자동지정 직책 저장은 기존 직책·현재 이력 삭제 후 직전 이력 종료일 재설정, 신규 직책·이력 등록 순서를 유지한다 | 6.2 deleteRsp/saveRsp | TC-DAT-003 | |
| REQ-DAT-004 | 여러 부서 일괄 저장은 단일 트랜잭션으로 처리하고 하나라도 실패하면 전체 롤백한다 | 6.3 | TC-DAT-004 | |
| REQ-DAT-005 | 목록·상세의 삭제여부(DEL_AT) 컬럼 별칭 오류(부서상태명 반환)를 정정하거나, 응답에서 deptSttusNm과 delAt을 분리한다 | 6.2 targetDeptColumns, 8.1 | TC-DAT-005 | |
| REQ-DAT-006 | 페이징을 TO-BE 방식으로 바꾸고 총 건수·결과가 같아야 한다 | 5.1 | TC-DAT-006 | |
| REQ-WEB-001 | 대상부서 목록 API는 대상유형·자동지정여부·부서상태·검색유형(dept/upDept/bestDept)·검색어·페이징을 지원한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 대상부서 상세 API는 직책 ID·명 목록을 포함한다 | 7.1 view | TC-WEB-002 | |
| REQ-WEB-003 | 대상부서 일괄 저장 API는 부서 배열이 비면 400과 "대상부서를 지정하세요"를 반환한다 | 7.1 save | TC-WEB-003 | |
| REQ-WEB-004 | 대상부서 수정 API는 자동지정 Y일 때 직책을 재등록하고 N이면 직책을 삭제한다 | 7.1 update | TC-WEB-004 | |
| REQ-WEB-005 | 대상부서 삭제 API는 논리 삭제(DEL_AT='Y', 현재 이력 포함)로 처리한다 | 7.1 delete | TC-WEB-005 | |
| REQ-WEB-006 | 엑셀 다운로드(8컬럼)와 업로드 템플릿 다운로드를 제공한다 | 7.5 | TC-WEB-006 | |
| REQ-WEB-007 | **대상부서 선택 API를 메뉴 공통(CPW_010202/05/06, CPS_010202)으로 하나만 설계**한다: 부서상태 '사용' 고정, 대상유형·검색어 조건, 페이지 크기 기본 10, 응답에 deptId·deptNm·targetTyCdNm·deptBgnde·upperDeptNm 포함 | 공유 현황, 7.1 popup | TC-WEB-007 | |
| REQ-WEB-008 | 선택 API는 다중(M)·단건(S) 모드를 프론트 컴포넌트 속성으로 처리하고 서버 응답은 모드와 무관하게 같게 한다 | 메뉴별 분기 표 | TC-WEB-008 | |
| REQ-WEB-009 | 상속으로 생긴 미사용 URL(insert, ajax*, updateSttus, ajaxDuplChk, exceldownJxls/Jsp, popup/ajaxSearch)은 만들지 않는다 | 7.1 (B) | TC-WEB-009 | |
| REQ-WEB-010 | commons-validator 규칙(targetTyCdId·userAtmcAppnAt 필수, targetRm 1000byte)을 Bean Validation으로 옮기고, 자동지정 Y일 때 직책 필수를 서버에서 검증한다 | 8.1, CpcaTargetDept.xml:L8-21 | TC-WEB-010 | |
| REQ-WEB-011 | 준법담당자 자동생성(CpcaTargetUserService)이 쓰는 "자동지정 Y 대상부서 전체 조회"를 페이징 없는 별도 서비스 메서드로 제공한다 (Mapper 직접 주입 제거) | 공유 현황, 9장 | TC-WEB-011 | |
| REQ-SEC-001 | 등록·수정자 ID는 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | **메뉴별 권한 분리**: 관리 API(등록·수정·삭제·엑셀)는 CPW_010208 권한, 선택 API는 CPW_010202/05/06·CPS_010202 권한으로 각각 매핑하고 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 삭제된 대상부서의 수정·삭제를 서버에서 차단한다 (화면 버튼 제어에만 의존하지 않음) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경 API는 POST/PUT/DELETE로만 허용하고 세션 상태(@SessionAttributes)를 쓰지 않는다 | 7.3, 8.2 | TC-SEC-005 | |
| REQ-LOG-001 | 시스템 접속 로그(SysLog)를 TO-BE API에도 같은 처리코드로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — list SQL**: list는 관리 목록·팝업·엑셀·준법담당자 자동생성(배치 포함) 4곳이 공용. 관리 화면 요구로 조건(예: DEL_AT 고정, 정렬, 컬럼)을 바꾸면 팝업 선택 결과와 준법담당자 자동생성 대상이 함께 바뀜 | 상 | 중 | 용도별 쿼리 분리(관리 목록 / 선택 목록 / 자동지정 대상), 각각 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 팝업 계약**: 팝업 반환 필드(deptId, deptNm, targetTyCdNm, deptBgnde)와 opener 콜백 이름(fn_setTargetDept)을 4개 화면이 각자 다르게 소비(CPS_010202는 deptBgnde 필요, M 모드는 targetTyCdNm 필요). 한 화면에 맞춰 바꾸면 다른 화면 등록이 깨짐 | 상 | 중 | 공통 응답 DTO 고정, 4개 화면 동시 전환·검증 | |
| RSK-003 | **공유로 인한 변경 영향 — 세션 VO**: @SessionAttributes(CpcaTargetDeptVO) 때문에 관리 화면 검색 조건이 같은 세션의 팝업 조회에 섞일 수 있음 (확인 필요) — AS-IS 재현 시 결과 차이 원인 | 중 | 중 | TO-BE는 무상태 API. 비교 테스트 시 새 세션 사용 | |
| RSK-004 | **공유로 인한 변경 영향 — 테이블 구조**: TB_CPCA_TARGET_DEPT를 6개 다른 Mapper(Chkiem, Rptiem, Plan, TargetUser, TargetDeptSttus, CpcmRegist)가 직접 조인. 컬럼·DEL_AT 의미 변경 시 계획 복사(copyAllItem)·검토·결과보고(CPW_010203/04) 화면까지 영향 | 상 | 하 | 스키마 변경 금지 원칙, 변경 시 영향 Mapper 목록 기준 회귀 | |
| RSK-005 | **공유로 인한 변경 영향 — 메시지 키**: cpw.ca.targetDept.* 라벨을 계획관리 화면도 사용 → 키 정리 시 다른 화면 라벨 누락 | 하 | 중 | 키 유지 | |
| RSK-006 | 이력 처리 블록(deleteRsp의 MAX(HIST_ENDDE) 재설정) 로직을 Java로 분해하다 결과가 달라짐 | 상 | 중 | 블록 그대로 이관 우선, 날짜 시나리오 비교 | |
| RSK-007 | save 서비스가 targetDeptBgndeArr를 targetDeptIdArr와 같은 길이로 가정 — 길이가 다르면 ArrayIndexOutOfBounds | 하 | 하 | DTO에서 부서별 객체 배열로 받기 (ServiceImpl.java:L25) | |
| RSK-008 | 미등록 URL(ajaxDelete.do 등) 권한 우회 | 중 | 중 | REQ-SEC-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 매핑서가 CPW_010203/04를 사용 메뉴로 기재한 근거(소스상 URL 호출 없음) | 공유 현황 | 매핑서 작성자 | | 미결 | |
| 3 | DEL_AT 별칭(부서상태명) 오류를 TO-BE에서 정정할지, 화면 표기(삭제여부 열에 부서상태 표시)를 유지할지 | 6.2, 7.5 | 업무 담당 | | 미결 | |
| 4 | egov-security에서 TB_COSY_RSC 미등록 URL의 기본 접근 정책 | 8.1 | 개발팀 | | 미결 | |
| 5 | 팝업에 전달되는 targetDeptIdArr/targetDeptId(선택 상태 복원) 요건 | 메뉴별 분기 | 업무 담당 | | 미결 | |
| 6 | Modify.jsp `<form:hidden path="delAt" value="N"/>`가 실제로 "N"을 전송하는지(세션 VO의 delAt=부서상태명이 나가면 DEL_AT에 상태명 저장) | 6.2, 8.1 | 개발팀 | | 미결 | Modify.jsp:L9, Mapper XML:L90 |
| 7 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpcaTargetDeptController extends GenericController | CpcaTargetDeptRestController (/api/cpca/target-depts, /selectable) |
| CpcaTargetDeptServiceImpl extends GenericServiceImpl | CpcaTargetDeptService (@Service, @Transactional) + findAutoAssignTargets() |
| CpcaTargetDeptMapper (egov @Mapper) | MyBatis @Mapper |
| CpcaTargetDeptVO (검색·배열·세션사용자 혼재) | 검색 DTO / 일괄저장 요청 DTO / 응답 DTO / 선택 응답 DTO |
| EgovMap 결과 | DTO |
| Tiles 뷰, 팝업 opener 콜백 | React 화면 + 공통 대상부서 선택 모달 |
| validator/cpca/targetdept/CpcaTargetDept.xml | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovMap, EgovUserDetailsHelper(간접)
- [x] import javax.servlet (Controller L8-9, ServiceImpl L3)
- [x] `${` 검색: Mapper XML 0건
- [x] Oracle 종속: MERGE USING DUAL, PL/SQL 블록, LISTAGG, NVL, SYSDATE, TO_CHAR, `||`
- [x] 뷰 반환: list/view/regist/modify/popupList
- [x] 배치: 직접 0건, 간접 1건(cpcaPlanBatchController)
- [x] 다른 패키지에서의 직접 참조: CpcaTargetUserServiceImpl (Mapper, VO)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 대상부서 DTO·Mapper 이관 (PL/SQL 블록 유지, 용도별 조회 분리)
2. CpcaTargetDeptService 작성 (일괄 저장·이력·직책, 자동지정 대상 조회 메서드)
3. REST Controller (관리 API + 공통 선택 API) 작성
4. CpcaTargetUserService가 새 서비스 메서드를 쓰도록 변경
5. 4개 화면(계획·점검항목·보고항목·준법담당자 등록) 선택 모달 연동, 배치·자동생성 회귀 테스트
