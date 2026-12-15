# CpcoJobDta 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 8개)

화면-프로그램 매핑서 3장 No.1. 하나의 Controller(`/cpco/jobdta/*`)와 하나의 테이블(TB_CPCO_JOB_DTA)을 법무지원(관리부서·현업)과 공통업무(관리부서·현업)의 자료실 메뉴 8개가 함께 씁니다. 메뉴마다 다른 것은 **메뉴 파라미터(MENU_PARAM)로 넘기는 업무 구분 코드(srchJobSeCdId)** 와 **메뉴 관리자 여부(menuMngrAt)** 두 가지뿐입니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040102 | 법무지원 > 소송관리 > 소송 자료실 | 관리부서 CPW (COM_005_002) | 진입 (메뉴 관리자 기능 사용 MNGR_USE_AT='Y') | 진입 `/cpco/jobdta/search.do` + POST `srchJobSeCdId=CPW_301_003` / 이후 view·regist·modify·insert·update·delete.do | 메뉴: IncLeftMenu.jsp:L34 → common.js:L365-382 goMenu / 화면: CpcoJobDtaList.jsp, CpcoJobDtaView.jsp, CpcoJobDtaRegist.jsp |
| CPW_040202 | 법무지원 > 법률 자문/심사 > 법률자문 자료실 | 관리부서 CPW | 진입 (MNGR_USE_AT='Y') | `/cpco/jobdta/search.do` + `srchJobSeCdId=CPW_301_001` / 이후 동일 | 동일 |
| CPW_040303 | 법무지원 > 법령관리 > 법령 자료실 | 관리부서 CPW | 진입 (MNGR_USE_AT='Y') | `/cpco/jobdta/search.do` + `srchJobSeCdId=CPW_301_002` / 이후 동일 | 동일 |
| COM_930101 | 공통업무(관리부서) > 업무자료실 > 자료관리 | 관리부서 (COM 공통, COM_005_002) | 진입 (MNGR_USE_AT='Y') | `/cpco/jobdta/list.do` (파라미터 없음 → 전체 업무 구분) / 이후 동일 | 동일 |
| CPS_040102 | 법무지원(현업) > 소송관리 > 소송 자료실 | 현업 CPS (COM_005_003) | 진입 (조회 전용) | `/cpco/jobdta/search.do` + `srchJobSeCdId=CPW_301_003` / view.do | 동일 (등록·수정·삭제 버튼 숨김) |
| CPS_040203 | 법무지원(현업) > 법률 자문/심사 > 법률자문 자료실 | 현업 CPS | 진입 (조회 전용) | `/cpco/jobdta/search.do` + `srchJobSeCdId=CPW_301_001` / view.do | 동일 |
| CPS_040303 | 법무지원(현업) > 법령조회 > 법령 자료실 | 현업 CPS | 진입 (조회 전용) | `/cpco/jobdta/search.do` + `srchJobSeCdId=CPW_301_002` / view.do | 동일 |
| COM_940101 | 공통업무(현업) > 업무자료실 > 자료조회 | 현업 (COM 공통, COM_005_003) | 진입(조회 전용) + 현업 메인화면 바로가기 호출 | `/cpco/jobdta/list.do`, `/cpco/jobdta/view.do?jobDtaId=` (메인), 메인 목록은 ComController가 Service 직접 호출(mainList) | 메뉴 / MainStoprt.jsp:L208-211, L242-245 / ComController.java:L137-139 |

출처(메뉴): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L86, L90, L95, L223, L228, L232 (MENU_PARAM), blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L102-106, L144-148. 출처(메뉴-자원): INSERT_CPSOL_MENU.sql:L2570-2579, L2602-2611, L2657-2666, INSERT_COMSOL_MENU.sql:L460-467, L564-566, L866-873, L1005-1007.

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 메뉴ID | MENU_PARAM (업무 구분) | 업무 구분 코드명 (CPW_301) | 메뉴 관리자 MANAGE_AT | menuMngrAt / calBtn | 등록·수정·삭제 버튼 | 메뉴에 매핑된 자원(TB_COSY_MENU_RSC) | 진입(MAIN_AT='Y') 자원 |
|---|---|---|---|---|---|---|---|
| CPW_040102 | `?srchJobSeCdId=CPW_301_003` | 소송 | ROLE_ADMIN, ROLE_MANAGE = 'Y' | 'Y'(관리자) / true | 표시 | COM_930101_02~08 (search, view, regist, modify, insert, update, delete) | COM_930101_02 search.do |
| CPW_040202 | `?srchJobSeCdId=CPW_301_001` | 법률자문 | ROLE_ADMIN, ROLE_MANAGE = 'Y' | 'Y' / true | 표시 | COM_930101_02~08 | search.do |
| CPW_040303 | `?srchJobSeCdId=CPW_301_002` | 법령 | ROLE_ADMIN, ROLE_MANAGE = 'Y' | 'Y' / true | 표시 | COM_930101_02~08 | search.do |
| COM_930101 | 없음 | 전체(CPW_301_001~009) | ROLE_ADMIN, ROLE_MANAGE = 'Y' | 'Y' / true | 표시 | COM_930101_01~08 (list 포함) | COM_930101_01 list.do |
| CPS_040102 | `?srchJobSeCdId=CPW_301_003` | 소송 | 없음 (MNGR_USE_AT 미설정) | 'N' / false | 숨김 (View의 "등록" 버튼만 노출 — 결함 의심) | COM_930101_02, _03 (search, view) | search.do |
| CPS_040203 | `?srchJobSeCdId=CPW_301_001` | 법률자문 | 없음 | 'N' / false | 숨김 (동일) | COM_930101_02, _03 | search.do |
| CPS_040303 | `?srchJobSeCdId=CPW_301_002` | 법령 | 없음 | 'N' / false | 숨김 (동일) | COM_930101_02, _03 | search.do |
| COM_940101 | 없음 | 전체 | 없음 | 'N' / false | 숨김 (동일) | COM_940101_01~03 (list, search, view) | COM_940101_01 list.do |

근거:
- MENU_PARAM 값: INSERT_CPSOL_MENU.sql:L86, L90, L95, L223, L228, L232. 업무 구분 코드(CPW_301 "업무 자료실 구분": 001 법률자문, 002 법령, 003 소송, 004 사규, 005 내부통제, 006 자금세탁방지(AML), 007 윤리경영, 008 내부신고제도, 009 공정거래): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L145, L1091-1099.
- 메뉴 관리자: INSERT_CPSOL_MENU.sql:L3168-3184 (ROLE_ADMIN/ROLE_MANAGE × COM_930101, CPW_040102, CPW_040202, CPW_040303 MANAGE_AT='Y'), INSERT_COMSOL_MENU.sql:L1050-1055. 판단 SQL: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/auth/AuthMenuMapper.xml:L114-132 (`B.MNGR_USE_AT='Y'` 인 메뉴에 한해 MANAGE_AT 최댓값).
- menuMngrAt 세션 저장: blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L149-174 (setSelectedMenuId 시 authMenuService.getMenuMngrAt 호출), L194-200. calBtn: blueit/cpms/src/main/java/com/tyli/cpms/cpco/jobdta/CpcoJobDtaVO.java:L26-32.
- 버튼 제어: CpcoJobDtaList.jsp:L54-56, CpcoJobDtaView.jsp:L56(등록 버튼, 조건 없음), L57-60(수정·삭제), CpcoJobDtaRegist.jsp:L53-56.

**업무 구분 파라미터가 전달·유지되는 흐름 (소스 확인 결과)**

| 단계 | 동작 | 영향 | 출처 |
|---|---|---|---|
| 1. 메뉴 클릭 | 메뉴 트리가 `goMenu(rscPttrn, menuId, menuParam)` 호출. menuParam에 `?`가 있으면 `srchJobSeCdId=CPW_301_00x`를 **hidden 필드(POST body)** 로 만들고 `selectedMenuParam`은 빈 값으로 보냄 | URL 쿼리스트링이 아니라 폼 값으로 전달됨 → 세션의 selectedMenuParam = "" | blueit/cpms/WebContent/js/common.js:L365-382, blueit/cpms/WebContent/WEB-INF/jsp/cocm/layout/IncLeftMenu.jsp:L34 |
| 1'. 외부 진입(PageMove) | PageMove.jsp는 `rscPttrn + menuParam`을 action URL에 그대로 붙임 → **쿼리스트링**으로 전달 | 진입 경로에 따라 같은 값이 쿼리/바디로 달라짐 (권한 regex 매칭 결과가 다를 수 있음, 8.1) | blueit/cpms/WebContent/WEB-INF/jsp/cocm/com/PageMove.jsp:L20, L30-40 |
| 2. search.do | GenericController.list 오버라이드(CpcoJobDtaController.list)는 URL에 "list"가 없으면 addReference를 호출하지 않으므로 바인딩된 srchJobSeCdId가 유지됨 → 목록 SQL `A.JOB_SE_CD_ID = #{srchJobSeCdId}` | 메뉴별로 해당 업무 구분 자료만 보임 | CpcoJobDtaController.java:L58-79, CpcoJobDtaMapper.xml:L37-39 |
| 3. 세션 유지 | `@SessionAttributes(types=CpcoJobDtaVO.class)` → 검색조건이 세션 VO("cpcoJobDtaVO")에 남음 | 상세→목록 복귀(goSrchList)에서 조건 유지. 단, **세션 키가 메뉴와 무관하게 하나**라 다른 자료실 메뉴로 옮겨도 이전 조건이 섞일 수 있음(확인 필요) | CpcoJobDtaController.java:L31 |
| 4. 검색 화면 | 업무 구분 select(`ct:comm groupId=CPW_301`, defaultText=all)가 세션 값으로 선택된 채 표시되며 **사용자가 다른 구분이나 "전체"로 바꿀 수 있음** | 메뉴 구분은 초기 필터일 뿐 서버 강제 아님 → 현업 "소송 자료실"에서 사규·내부통제 자료도 조회 가능 | CpcoJobDtaList.jsp:L15 |
| 5. list.do 호출 시 | Regist 화면 "목록" 버튼(`list.do`), 삭제 후 리다이렉트(`list.do`+selectedMenuParam("")), COM_930101/COM_940101 진입은 list.do → addReference가 **새 VO를 반환**(super.addReference)하여 srchJobSeCdId가 지워짐 | 법무 자료실에서 등록 화면의 목록 버튼·삭제 후에는 **전체 업무 구분 목록**으로 바뀜 (결함 의심) | CpcoJobDtaController.java:L44-48, GenericController.java:L115-127, L407-424, L846, CpcoJobDtaRegist.jsp:L52 |
| 6. 등록 | 등록 화면의 업무 구분 select는 `selectedVal=${cpcoJobDtaVO.jobSeCdId}`(신규 VO라 빈 값) → 메뉴의 구분이 자동 선택되지 않음, 사용자가 선택(필수) | "소송 자료실"에서 "법령"으로 등록하면 해당 메뉴 목록에 안 보임 | CpcoJobDtaRegist.jsp:L23, blueit/cpms/src/main/resources/validator/cpco/jobdta/CpcoJopDta.xml:L10-12 |
| 7. 자료 구분(dtaSeCdId) | VO·INSERT·UPDATE에 DTA_SE_CD_ID/srchDtaSeCdId가 있지만 화면 입력 필드가 없고 목록 SQL에 srchDtaSeCdId 조건도 없음 | 항상 빈 값 저장, 메뉴 구분에 쓰이지 않음 (미사용 컬럼) | CpcoJobDtaVO.java:L13-14, L24, CpcoJobDtaMapper.xml:L90-115 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 아래 약어 파일은 파일명만 적음 |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

출처 약어

| 약어(파일명) | 전체 경로 |
|---|---|
| CpcoJobDtaController.java 외 Java 5개 | blueit/cpms/src/main/java/com/tyli/cpms/cpco/jobdta/ |
| CpcoJobDtaMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpco/jobdta/CpcoJobDtaMapper.xml |
| CpcoJobDta{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cpco/jobdta/ |
| GenericController.java / GenericServiceImpl.java / GenericMapper.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| CommonUtil.java / CustomInterceptor.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ |
| CommonVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java |
| INSERT_CPSOL_MENU.sql / INSERT_COMSOL_MENU.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/, blueit/cpms/DATABASE/COMSOL/20.INSERT/ |
| context-security.xml / context-idgen.xml | blueit/cpms/src/main/resources/spring/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcoJobDtaController (사용 메뉴 8개) / 업무 자료실 (CpcoJobDtaController, CpcoJobDtaService, CpcoJobDtaServiceImpl, CpcoJobDtaMapper, CpcoJobDtaVO, CpcoJobDtaMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 3개(List/View/Regist)와 현업 메인화면 자료조회 위젯(MainStoprt.jsp)은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcoJobDtaController(144줄), CpcoJobDtaService(15줄), CpcoJobDtaServiceImpl(25줄), CpcoJobDtaMapper(17줄), CpcoJobDtaVO(137줄), CpcoJobDtaMapper.xml(164줄, SQL 7개), validator/cpco/jobdta/CpcoJopDta.xml, ID 채번 Bean cpcoJobDtaIdGnrService |
| 제외 범위 | GenericController/GenericServiceImpl(공통 베이스), 첨부파일 공통(/file/fileList.do, /file/fileUpload.do, FileService), 메뉴·권한 공통(IncMenu, AuthMenu), ComController(현업 메인)는 각 공통 문서에서 다룸. 이 문서는 의존 관계만 기술 |
| 전환 원칙 | 8개 메뉴가 같은 API를 쓰도록 메뉴 공통 API 1벌로 설계하고, 메뉴 차이(업무 구분 기본값, 관리자 권한)는 파라미터·권한으로 분리 |
| 전제 조건 | DB 스키마(TB_CPCO_JOB_DTA, TB_COCM_IDGEN) 변경 없음, 메뉴·권한 데이터(TB_COSY_MENU.MENU_PARAM 등) 재사용 |
| 제약 사항 | 현업 메인화면(ComController.mainList) 위젯이 같은 Service를 직접 호출하므로 Service 계약을 함께 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot CPMS / egovframework.rte.* 실행환경 |
| 업무 자료(JOB_DTA) | 자료실 게시물. PK JOB_DTA_ID('JDI_' + 10자리) |
| 업무 구분(JOB_SE_CD_ID) | 공통코드 CPW_301. 메뉴별 자료실을 나누는 실질적 구분값 |
| MENU_PARAM | TB_COSY_MENU의 메뉴 진입 파라미터. 이 프로그램에서는 `?srchJobSeCdId=CPW_301_00x` |
| 메뉴 관리자(menuMngrAt) | 메뉴별 관리자 기능 사용 여부. TB_COSY_MENU.MNGR_USE_AT='Y' 이고 TB_COSY_AUTH_MENU.MANAGE_AT='Y'인 권한 보유 시 'Y' |
| calBtn | VO의 계산 속성. 세션의 menuMngrAt이 'Y'면 등록·수정·삭제 버튼 표시 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpcoJobDtaController.java:L5-6 (javax.annotation.Resource, javax.servlet.http.HttpServletRequest) |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트(pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ (mybatis-spring-boot-starter) | 변경 | |
| ID 채번 | EgovTableIdGnrServiceImpl (TB_COCM_IDGEN) | DB 시퀀스 또는 자체 채번 컴포넌트 | 대체 | context-idgen.xml:L82-93 |
| 뷰 | JSP + Tiles3 | 제거(REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | ① `@SessionAttributes(types=CpcoJobDtaVO.class)` 검색조건·상세 VO 세션 보관(CpcoJobDtaController.java:L31) ② 세션 LoginVO의 selectedMenuId / selectedMenuParam / menuMngrAt (CommonUtil.java:L140-200) ③ 세션 IncMenuVO.incMenuTyCdId(관리/현업 메뉴 구분, blueit/cpms/src/main/java/com/tyli/cpms/cocm/layout/IncMenuController.java:L32, L102-104) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpco.jobdta | 업무 자료실 | 5 | Controller, Service, ServiceImpl, Mapper, VO |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 대상 |
| com.tyli.cpms.cocm.com.ComController | 현업 메인 | (외부) | CpcoJobDtaService.mainList 직접 호출 (ComController.java:L38-39, L65, L137-139) |
| sqlmap/mappers/oracle/cpco/jobdta | MyBatis XML | 1 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 338줄 | |
| Controller 수 / URL 수 | 1 / 오버라이드 5개(list, insert, view, update, delete) + 상속 URL 25개, 추가 @RequestMapping 0개 | 화면 실사용 URL 8개 (7.1) |
| SQL Mapper XML / SQL 문 수 | 1 / 7 (select 3, insert 1, update 2, delete 1) | MyBatis |
| Spring 설정 | context-idgen.xml Bean 2개(cpcoJobDtaIdGnrService, cpcoJobDtaStrategy) | |
| JSP 수 | 3 (+ 메인 위젯 MainStoprt.jsp 일부) | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 자체 업무 예외 | - | 대체 | CpcoJobDtaController.java:L25-26 |
| 2 | egovframework.rte (fdl.idgnr) | 미확인 | EgovIdGnrService 채번 | DB 시퀀스 / 자체 채번 | - | 대체 | CpcoJobDtaController.java:L27, L35-36 |
| 3 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpcoJobDtaMapper.java:L8-9 |
| 4 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | GenericController.java:L25-27 |
| 5 | commons-validator (egov beanValidator) | 미확인 | CpcoJopDta.xml 검증 | Bean Validation | Boot 관리 | 대체 | GenericController.java:L997-1012 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper / 직접 페이징 | GenericController.java:L25-27 |
| eGov RTE (2.x~3.x) | 미확인 | javax 기반, Boot 4 비호환 | 제거 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 쓰는 비공개 jar 없음 (import 전수 확인) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 → 제목·내용(sj, cn) 저장 값에 영향 | 입력 치환 대신 출력 이스케이프(React), 필요 시 FilterRegistrationBean | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | REST URL 정책 결정 | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | DB 기반 URL 권한 (8장) | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-idgen.xml | cpcoJobDtaIdGnrService (EgovTableIdGnrServiceImpl, table TB_COCM_IDGEN, tableName TB_CPCO_JOB_DTA, blockSize 1) + cpcoJobDtaStrategy (prefix 'JDI_', cipers 10, fillChar '0') | JOB_DTA_ID 채번 | 자체 채번 서비스(동일 테이블 행 잠금) 또는 시퀀스 + 포맷터 | 대체 | context-idgen.xml:L82-93 |
| context-transaction.xml | tx:advice, pointcut `*Impl.*` | 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl (RSC_PTTRN + MENU_PARAM regex) | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L93, L105-133 |
| dispatcher-servlet.xml | CustomInterceptor (selectedMenuId 세션 반영, 시스템 로그) | 메뉴 컨텍스트 | HandlerInterceptor 또는 요청 헤더로 메뉴ID 전달 | 변경 | CustomInterceptor.java:L127-216 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| (메시지) message-common.properties | cpw.cpco.jobDtaId, cpw.cpco.jobSeCdId 등 | 업무 자료/업무 구분 | 화면 라벨 | messages.properties 또는 React i18n | blueit/cpms/src/main/resources/message/message-common.properties:L2398-2399 |
| (메시지) | common.msg.noAuth | 권한 없음 메시지 | 수정·삭제 거부 | 동일 키 유지 | CpcoJobDtaController.java:L113, L133 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController (사내, eGov 기반) | 상속 | CpcoJobDtaController.java:L32 | 상속 URL 25개 자동 생성 | 상속 제거, 화면 사용 기능만 REST 엔드포인트로 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpcoJobDtaServiceImpl.java:L13; GenericServiceImpl.java:L27 | CRUD + 첨부(fileService) + 결재(sanctnService) 호출 | 일반 @Service, 첨부만 명시 호출 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 어노테이션 | CpcoJobDtaMapper.java:L9, L11 | 매퍼 스캔 | org.apache.ibatis.annotations.Mapper | 하 |
| EgovMap | 반환 타입 | CpcoJobDtaService.java:L6-9, CpcoJobDtaMapper.xml:L6, L129 | 목록·메인 목록 | DTO(record) | 하 |
| EgovIdGnrService | 주입 | CpcoJobDtaController.java:L35-36, L90 | JOB_DTA_ID 채번 (Controller에서 채번) | 서비스 계층 채번 컴포넌트 | 중 |
| BaseException / EgovBizException | throws/catch | CpcoJobDtaController.java:L45-136 | 예외 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource | 상속 필드 | CpcoJobDtaController.java:L113, L133 | 메시지 | MessageSource | 하 |
| EgovUserDetailsHelper (간접) | CommonUtil 경유 | CpcoJobDtaVO.java:L27 (CommonUtil.getMenuMngrAt), CommonVO.java:L126 (suserId) | 세션 사용자·메뉴 관리자 | SecurityContextHolder 기반 유틸 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file (FileService.comFile) | Y(사내) | 등록·수정·삭제 시 UNITY_ID 처리 | 공통 파일 API | GenericServiceImpl.java:L98, L112, L125, L143 |
| 결재 | com.tyli.cpms.cosy.sanctn | Y(사내) | 호출되지만 요청에 sanctnVriablNm이 없으면 아무 일도 안 함 | 이 프로그램에서는 호출 제거 | 10장 |
| 메뉴 권한 | com.tyli.cpms.cosy.auth (AuthMenuService.getMenuMngrAt) | Y | 메뉴 관리자 판단 | 권한 서비스 API | CommonUtil.java:L157-169 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | (미결) | 발주 기관 표준프레임워크 의무 여부 |
| 메뉴 공유 방식 | ① 메뉴별 API 분리 ② 공통 API + 메뉴 컨텍스트 파라미터 | ② 권장 | 8개 메뉴가 동일 테이블·동일 로직, 차이는 업무 구분 기본값과 관리자 여부뿐 (공유 현황 표) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 (JNDI/DBCP) | 공통 기준선 | Hikari | 채번 Bean도 같은 dataSource 사용 (context-idgen.xml:L83) |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpco/jobdta/CpcoJobDtaMapper.xml | MyBatis | CpcoJobDtaMapper | 7 | TO_CHAR, SYSDATE, `\|\|` 결합, ROWNUM, `<![CDATA[]]>` | namespace 유지, EgovMap→DTO, mainList ROWNUM 수정 | 하 | CpcoJobDtaMapper.xml:L1-164 |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 호출 위치(URL) | 메뉴 파라미터 사용 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCO_JOB_DTA A, TB_COSY_CODE C1/C2, TB_COSY_PSN_USER_HIST UR/UU(HIST_ENDDE='99991231') | list.do, search.do (+상속 ajaxList/ajaxListAll/exceldownJxls/exceldownJsp) | **srchJobSeCdId** (메뉴 MENU_PARAM 값) | TO_CHAR(UPD_DT,'YYYYMMDD'), REPLACE, `'%'\|\|UPPER()\|\|'%'` | 없음 | 등록일 검색은 UPD_DT 기준(화면 라벨은 "등록일"), srchDtaSeCdId 조건 없음 | L6-53 |
| view | select (CpcoJobDtaVO) | 동일 | view.do, modify.do (+ajaxView) | - | TO_CHAR | 없음 | UPD_USER_DEPT_NM은 조회하지 않음 → View의 부서명 항상 빈 값 (CpcoJobDtaView.jsp:L20) | L56-87 |
| insert | insert | TB_CPCO_JOB_DTA | insert.do | jobSeCdId(사용자 선택) | SYSDATE | 없음 | INQIRE_CNT=0, RGS/UPD_USER_ID=#{suserId} | L90-102 |
| update | update | TB_CPCO_JOB_DTA | update.do | jobSeCdId | SYSDATE | 없음 | 업무 구분 변경 가능 → 다른 메뉴로 자료 이동 효과 | L105-115 |
| updateSttus | update | TB_CPCO_JOB_DTA | view.do 오버라이드에서 매번 호출 (조회수+1) | - | - | 없음 | 저장 후 view 리다이렉트에서도 증가 | L117-121, CpcoJobDtaController.java:L101 |
| delete | delete | TB_CPCO_JOB_DTA | delete.do (+ajaxDelete) | - | - | 없음 | 물리 삭제 | L123-126 |
| mainList | select (EgovMap) | 동일 | ComController 현업 메인(/goMain.do 계열) | 없음(전체 구분) | **ROWNUM <= 5 가 ORDER BY보다 먼저 적용** | 없음 | 최신 5건이 아니라 임의 5건을 뽑은 뒤 정렬하는 결함 의심 | L129-162, ComController.java:L137-139 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk` (GenericMapper.java:L17-19). 상속 URL `save.do`, `ajaxSave.do`, `ajaxDuplChk.do` 호출 시 MyBatis BindingException (Controller가 예외를 삼키고 실패 메시지만 반환, GenericController.java:L285-293, L441-458).
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 0건 (전수 검색). validator XML의 `${var:maxByte}`는 commons-validator 변수이며 SQL과 무관.
- 정렬: 목록 헤더 `orderNm`(JOB_SE_CD_ID, SJ, INQIRE_CNT, UPD_DT, UPD_USER_NM)으로 정렬 문자열이 PageBounds(Order.formString)로 들어감 (CpcoJobDtaList.jsp:L71-75, GenericController.java:L792-806). paginator가 ORDER BY에 그대로 붙이는지(인젝션 가능성)는 라이브러리 소스 부재로 확인 필요.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + 클래스 @Transactional | tx:advice `*` rollback-for=Exception / GenericServiceImpl @Transactional | CpcoJobDtaServiceImpl 전 메서드 | @Transactional(조회는 readOnly) | GenericServiceImpl.java:L26 |
| **채번이 트랜잭션 밖** | Controller.insert에서 `cpcoJobDtaIdGnrService.getNextStringId()` 호출 후 super.insert → service.insert | 채번(TB_COCM_IDGEN 갱신)과 INSERT가 다른 트랜잭션. 검증 실패·INSERT 실패 시 번호만 소모 | 채번을 서비스 트랜잭션 안으로 이동 | CpcoJobDtaController.java:L82-93 |
| **조회수 증가가 별도 트랜잭션** | view 오버라이드가 `service.updateSttus` 후 `super.view` → `service.view` (각각 트랜잭션) | 조회 GET에서 UPDATE 발생 | TO-BE: 상세 조회 API에서 조회수 증가를 같은 트랜잭션으로, 또는 별도 POST /views | CpcoJobDtaController.java:L95-103 |
| 첨부 + DB | insert/update/delete 시 fileService.comFile 후 mapper 호출 | 디스크 파일은 롤백 안 됨 | 공통 파일 정책 | GenericServiceImpl.java:L110-146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| JOB_DTA_ID | EgovTableIdGnrServiceImpl, prefix 'JDI_' + 10자리 0채움 (예: JDI_0000000001), blockSize 1 | TB_COCM_IDGEN (TABLE_NAME='TB_CPCO_JOB_DTA') | 동일 테이블 기반 자체 채번(SELECT FOR UPDATE) 또는 시퀀스 + 'JDI_' 포맷. 기존 최대값 이어받기 (context-idgen.xml:L82-93) |
| 조회수 INQIRE_CNT | `INQIRE_CNT + 1` 원자적 UPDATE | TB_CPCO_JOB_DTA | 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpco/jobdta/*")` (CpcoJobDtaController.java:L30). 뷰 이름: `tilessub/cpco/jobdta/CpcoJobDta{List|View|Regist}` (GenericController.java:L836-854, L906-936). 리다이렉트 URL에는 `CommonUtil.getSelectedMenuParam()`이 붙지만 goMenu 경로에서는 빈 값 (공유 현황 흐름 1, 5).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpcoJobDtaController (**오버라이드** list) | /cpco/jobdta/list.do | GET/POST | String(뷰) | CpcoJobDtaList (list, cpcoJobDtaVO, ivo). addReference로 VO 초기화 → **업무 구분 필터 제거** | COM_930101·COM_940101 진입, MainStoprt.jsp:L210 (COM_940101), Regist "목록" 버튼(L52), 삭제 후 리다이렉트 | GET /api/job-data?jobSeCdId=&srchTy=&srchWrd=&from=&to=&page=&size=&sort= | 변경 | CpcoJobDtaController.java:L58-79 |
| 위 동일 | /cpco/jobdta/search.do | GET/POST | String(뷰) | 동일, 검색조건 유지 | 법무 자료실 6개 메뉴 진입(+srchJobSeCdId), List 검색 버튼(L44), View 목록 버튼(L55) | 위와 동일 | 변경 | 동일 |
| CpcoJobDtaController (**오버라이드** view) | /cpco/jobdta/view.do | GET/POST | String(뷰) | 조회수+1 후 CpcoJobDtaView. addViewReference가 menuMngrAt 설정 | List 행 클릭(L103), MainStoprt.jsp:L244 (COM_940101), 저장 후 리다이렉트 | GET /api/job-data/{jobDtaId} (+조회수 증가 정책 결정) | 변경 | CpcoJobDtaController.java:L95-103, L51-55 |
| GenericController (상속 regist) | /cpco/jobdta/regist.do | GET/POST | String(뷰) | CpcoJobDtaRegist(빈 VO) | List 등록 버튼(L55, calBtn), **View 등록 버튼(L56, 조건 없음)** | 제거(React 라우팅) | 제거 | GenericController.java:L228-236 |
| GenericController (상속 modify) | /cpco/jobdta/modify.do | GET/POST | String(뷰) | CpcoJobDtaRegist(조회 VO + menuMngrAt) | View 수정 버튼(L58, calBtn) | GET /api/job-data/{id} 재사용 | 제거 | GenericController.java:L246-261 |
| CpcoJobDtaController (**오버라이드** insert) | /cpco/jobdta/insert.do | POST (multipart) | ModelAndView(RedirectView) | 채번 → 검증 → service.insert → redirect view.do | Regist 저장(L76, registFlag=insert) | POST /api/job-data (multipart 또는 파일ID) → 201 | 변경 | CpcoJobDtaController.java:L82-93, GenericController.java:L308-332 |
| CpcoJobDtaController (**오버라이드** update) | /cpco/jobdta/update.do | POST (multipart) | ModelAndView(RedirectView) | `updUserId == suserId` 또는 menuMngrAt='Y'면 super.update, 아니면 noAuth + redirect modify.do | Regist 저장(L76, registFlag=update) | PUT /api/job-data/{id} | 변경 | CpcoJobDtaController.java:L105-116 |
| CpcoJobDtaController (**오버라이드** delete) | /cpco/jobdta/delete.do | POST | ModelAndView(RedirectView) | 같은 권한 체크 → super.delete(redirect list.do) / 거부 시 referer로 view 또는 modify 리다이렉트 | View 삭제(L59), Regist 삭제(L55) | DELETE /api/job-data/{id} | 변경 | CpcoJobDtaController.java:L118-136 |
| (Service 직접) ComController | /goMain.do 계열 (현업 메인) | - | 메인 뷰 model `jbList` | 최근 5건(결함 의심) | COM_940101 메인 위젯 | GET /api/job-data/recent?size=5 | 신규 | ComController.java:L137-139 |

**(B) 상속만 되어 있고 화면에서 쓰지 않는 URL (TO-BE 제거 대상, AS-IS 노출 위험)**

| URL | 동작 | 문제 | 출처 |
|---|---|---|---|
| listAll.do / searchAll.do | 전체 목록 | 사용 안 함 | GenericController.java:L174-193 |
| save.do, ajaxSave.do | service.save → mapper.save | **XML에 save 없음 → 실패** | GenericController.java:L273-297, L537-561 |
| ajaxDuplChk.do | mapper.duplchk | **XML에 duplchk 없음 → 실패** | GenericController.java:L436-462 |
| updateSttus.do, ajaxUpdateSttus.do | 조회수 +1 | 임의 호출로 조회수 조작 가능 | GenericController.java:L378-395, L642-659 |
| ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | 메뉴 권한 미등록 URL (8.1) | GenericController.java:L472-526 |
| **ajaxInsert.do** | 채번 없이 insert | JOB_DTA_ID가 빈 값 → PK 위반 또는 '' 저장(확인 필요) | GenericController.java:L572-596 |
| **ajaxUpdate.do / ajaxDelete.do** | 권한 체크 없는 수정·삭제 | update/delete 오버라이드의 **등록자·관리자 체크를 우회** | GenericController.java:L607-631, L669-687 |
| exceldown.do | 빈 메서드 | 응답 없음 | GenericController.java:L697-701 |
| exceldownJxls.do / exceldownJsp.do | VO에 getExcelTmplatNm/getExcelFileNm 없음 | 리플렉션 실패, 템플릿 없음 | GenericController.java:L710-755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpco/jobdta/{동작}.do | /api/job-data (메뉴 8개 공통 1벌) |
| 메뉴 컨텍스트 | 세션 selectedMenuId·menuMngrAt, 요청 srchJobSeCdId | 요청 헤더/파라미터 `menuId` → 서버가 메뉴 권한·관리자 여부·기본 업무 구분을 판단 |
| 업무 구분 | 메뉴 MENU_PARAM이 초기 필터로만 쓰임, 사용자가 변경 가능 | 결정 필요: ① AS-IS처럼 기본값만 ② 법무 자료실 메뉴는 업무 구분 고정(서버 강제) (15.2) |
| 요청/응답 | form + ModelMap/FlashAttribute | JSON DTO, 공통 응답 {code, message, data} |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) | page, size, sort (정렬 컬럼 화이트리스트) |
| 기존 URL 호환 | .do | 병행 기간 유지 여부 결정 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor.preHandle | Interceptor | 미인증 시 /login.do 포워드, 요청 selectedMenuId를 세션에 반영(→menuMngrAt 재계산) | *.do | 인증은 Security, 메뉴 컨텍스트는 요청 파라미터로 무상태 처리 | CustomInterceptor.java:L188-211 |
| CustomInterceptor.postHandle | Interceptor | 시스템 로그(menuId, menuParam, unityId) DB 저장 | *.do | AOP/Filter 감사 로그 | CustomInterceptor.java:L127-158 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | WebDataBinder | 금지 필드 없음 → suserId, menuMngrAt, updUserId 바인딩 가능 | /cpco/jobdta/* | DTO에서 제외 | CpcoJobDtaController.java:L138-143 |
| AnnotationCommandMapArgumentResolver | ArgumentResolver | 공통 | 전체 | 제거 | dispatcher-servlet.xml:L31 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller에서 예외 삼킴 | list/view 실패 시 빈 화면, 저장 실패 시 FlashAttribute 메시지 (GenericController.java:L157-161, L320-328) | @RestControllerAdvice + HTTP 상태 |
| delete 거부 분기 referer NPE | `request.getHeader("referer")`가 null이면 NullPointerException (CpcoJobDtaController.java:L127-128) | referer 의존 제거 |
| update/delete 권한 체크 NPE 가능성 | entity.getUpdUserId()는 기본 ""라 NPE 없음 (CommonVO.java:L104) | - |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist 폼 multipart + `/file/fileUpload.do` include(pfileUnityId), 저장 시 fileService.comFile(request, entity, "S") | 공통 파일 모듈 설정 (확인 필요) | 공통 파일 API, unityId 참조 |
| 첨부 목록·다운로드 | View에서 `/file/fileList.do` include (pfileDelAt=N) | - | 공통 파일 API |
| 첨부 삭제 | delete 시 comFile(...,"D") | - | 자료 삭제와 함께 처리 |
| 엑셀 | 화면에서 사용 안 함 (상속 exceldown*.do만 존재, 7.1 B) | - | 제공 안 함 (요건 확인) |

출처: CpcoJobDtaRegist.jsp:L6, L41-45, CpcoJobDtaView.jsp:L43-46, GenericServiceImpl.java:L110-146.

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 정책 |
| 인증 전달 | 공통 정책 (세션 쿠키/JWT) |
| 메뉴 컨텍스트 | 세션 의존(selectedMenuId) 대신 각 API 요청에 menuId 전달 |
| @SessionAttributes | 제거. 검색조건은 React 상태/URL 쿼리로 유지 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 구조 | TB_COSY_RSC(RSC_PTTRN) ← TB_COSY_MENU_RSC ← TB_COSY_AUTH_MENU_RSC. 권한 URL = `RSC_PTTRN \|\| '\' \|\| MENU_PARAM` (regex). 법무 자료실 6개 메뉴는 `/cpco/jobdta/search.do\?srchJobSeCdId=CPW_301_003` 같은 **쿼리 포함 패턴**, COM_930101/COM_940101은 쿼리 없는 패턴 | AuthorizationManager로 메뉴-자원 권한 로딩 | context-security.xml:L93, L105-133 |
| **메뉴 파라미터 패턴의 실효성 (확인 필요)** | goMenu는 srchJobSeCdId를 POST 바디로 보내므로 요청 URL에 쿼리가 없음 → 쿼리 포함 패턴은 매칭되지 않고, COM_930101/COM_940101의 쿼리 없는 패턴이 실제 권한을 결정하는 것으로 보임. 즉 **법무 자료실 메뉴 권한을 줘도 공통업무 자료실 권한이 없으면 접근 거부, 반대로 공통업무 권한만 있어도 법무 자료 전체 접근 가능** | TO-BE에서는 메뉴ID 기준 권한 + 업무 구분 데이터 권한으로 재설계 | common.js:L365-382, PageMove.jsp:L30-40 |
| 등록 자원 | /cpco/jobdta/ list, search, view, regist, modify, insert, update, delete (COM_930101_01~08, COM_940101_01~03 재등록) | 사용 URL만 등록 | INSERT_COMSOL_MENU.sql:L460-467, L564-566 |
| **미등록 상속 URL** | ajaxList/ajaxView/ajaxInsert/ajaxUpdate/ajaxDelete/updateSttus/save 등은 TB_COSY_RSC에 없음 → 권한 속성 없는 URL은 로그인 사용자 누구나 호출 가능한 것으로 보임(Spring Security 기본, 확인 필요) | TO-BE에서 미사용 URL 제거 | 7.1 (B) |
| 역할 | 관리부서 메뉴(COM_005_002): ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT 등 / 현업 메뉴(COM_005_003): ROLE_STOPRT(전 직원), ROLE_COACH, ROLE_INFPT, ROLE_AUDIT, ROLE_MNGMT 등 | 동일 역할 체계 이관 | INSERT_CPSOL_MENU.sql:L3112-3150, INSERT_COMSOL_MENU.sql:L1045-1048 |
| 메뉴 관리자 | ROLE_ADMIN·ROLE_MANAGE × (COM_930101, CPW_040102, CPW_040202, CPW_040303) MANAGE_AT='Y' | 메뉴별 관리자 권한 API | INSERT_CPSOL_MENU.sql:L3168-3184 |
| 수정·삭제 서버 검증 | update/delete 오버라이드: `entity.getUpdUserId().equals(entity.getSuserId()) \|\| "Y".equals(entity.getMenuMngrAt())` | 서버에서 DB 재조회한 RGS_USER_ID와 SecurityContext 사용자, 서버 계산 관리자 여부로 판단 | CpcoJobDtaController.java:L108-115, L121-135 |
| **검증 결함 1 — 위조 가능** | suserId(CommonVO.setSuserId public), menuMngrAt, updUserId 모두 요청 파라미터로 바인딩 가능(DISALLOWED_FIELDS 빈 배열). `menuMngrAt=Y` 하나로 권한 체크 통과 | 클라이언트 값 사용 금지 | CpcoJobDtaController.java:L138-143, CommonVO.java:L126, L577-583, CpcoJobDtaVO.java:L117-119 |
| **검증 결함 2 — 비교 대상** | 주석은 "등록자"인데 비교는 UPD_USER_ID(최종 수정자). 관리자가 한 번 수정하면 원 등록자는 수정·삭제 불가 | RGS_USER_ID 기준 (요건 확인) | CpcoJobDtaController.java:L108-109, CpcoJobDtaMapper.xml:L112 |
| **검증 결함 3 — 우회 URL** | ajaxUpdate.do / ajaxDelete.do는 오버라이드되지 않아 체크 없음 | 제거 | GenericController.java:L607-687 |
| 화면 제어만 있는 부분 | 등록 버튼(calBtn)·수정·삭제 버튼은 JSP에서만 숨김. insert.do 자체에는 menuMngrAt 체크 없음 → 권한 URL에 접근 가능한 사용자는 등록 가능 | 등록 API에도 메뉴 관리자 검사 | CpcoJobDtaController.java:L82-93, CpcoJobDtaList.jsp:L54 |
| 세션 사용자 | VO 생성 시 suserId = CommonUtil.getUserId(); SQL #{suserId}로 RGS/UPD_USER_ID | 서비스 계층에서 주입 | CommonVO.java:L126, CpcoJobDtaMapper.xml:L99, L112 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬(orderNm→PageBounds) 경로 확인 필요 (6.2)
- [ ] 권한 우회: menuMngrAt/suserId 파라미터 위조, ajaxUpdate/ajaxDelete 우회 (8.1)
- [ ] 데이터 분리: 메뉴 업무 구분은 화면 기본값일 뿐 → 현업이 select를 "전체"로 바꿔 전 업무 구분 자료 조회 가능. 자료실 간 열람 제한이 요건인지 확인 (15.2)
- [ ] XSS: HTMLTagFilter 입력 치환 + `<c:out>` 출력. View의 내용은 textarea(disabled)로 출력
- [ ] CSRF: 상태 변경 URL이 GET도 허용(@RequestMapping 메서드 미지정)
- [ ] 조회수 조작: updateSttus.do 임의 호출
- [ ] 오류 메시지에 예외 문구 노출 (StringUtil.getExceptionMsg)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | org.quartz/@Scheduled/JobLauncher 검색 결과 이 패키지 0건 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 (com.tyli.cpms.cosy.sanctn) | 내부 | - | 메서드 호출 | GenericServiceImpl이 insert/update 시 getSanctnId·comSanctn, delete 시 comSanctn 호출. 요청 파라미터 `sanctnVriablNm`이 없으면 아무 처리 없음 (SanctnServiceImpl.java:L73-76, L104-110) | - | 이 프로그램은 결재 대상 아님 → 호출 제거 | 결재 연동 없음. 단, 클라이언트가 sanctnVriablNm을 보내면 getter 없음으로 EgovBizException 발생(확인 필요) |
| 외부 시스템 | - | - | - | HttpURLConnection/RestTemplate 등 검색 0건 | - | 해당 없음 | |

출처: blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73-118, GenericServiceImpl.java:L110-146.

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 접속·감사 로그 | CustomInterceptor.postHandle이 URL별 시스템 로그(menuId, menuParam, unityId) 저장 → 어느 메뉴에서 자료를 봤는지 기록 | 감사 로그에 menuId 유지 (CustomInterceptor.java:L127-158) |
| 예외 로그 | StringUtil.exceptionMsg 후 삼킴 | 공통 예외 처리 + 로그 |
| 개인정보 | 해당 없음(자료실 게시물) | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 (Eclipse WAR, Tomcat) | 공통 TO-BE (Boot JAR/WAR) | 이 프로그램 전용 사항 없음 |
| 메뉴·권한 데이터 | INSERT_*_MENU.sql로 메뉴·자원·권한 적재 | TO-BE API URL로 자원 데이터 재작성 (8개 메뉴 공통) | |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 자료실 목록 API 응답 시간 | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 메뉴 8개에서 같은 조건 조회 시 AS-IS와 건수·순서 일치 | 100% | 비교 테스트 |
| NF-003 | 보안 | 권한 없는 사용자의 수정·삭제·등록 차단 | 위조 요청 100% 거부 | 보안 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | Service·Mapper (list 업무구분 조건, 채번, 조회수) | 주요 분기 커버 |
| 메뉴별 API 비교 | 8개 메뉴 컨텍스트 각각으로 목록/상세/등록/수정/삭제 호출 → AS-IS 결과·권한과 비교 | 공유 현황 표와 일치 |
| SQL 결과 비교 | list(업무 구분별), mainList | 일치 (mainList는 결함 수정 후 기대값 재정의) |
| 보안 점검 | menuMngrAt/suserId 위조, 미사용 URL 제거 확인 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면에서 쓰는 기능(목록·상세·등록·수정·삭제·메인 최근목록)만 REST 엔드포인트로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부 처리만 명시 호출, 결재 호출은 제거한다 | 5.1, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovIdGnrService 채번을 자체 채번(TB_COCM_IDGEN 연속) 또는 시퀀스로 바꾸고 'JDI_'+10자리 형식을 유지한다 | 6.4 | TC-EGV-003 | |
| REQ-EGV-004 | egov @Mapper·EgovMap을 MyBatis @Mapper·DTO로, BaseException/EgovBizException을 업무 예외로 대체한다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | CpcoJobDtaMapper.xml SQL 7개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 목록 조회는 업무 구분(jobSeCdId) 조건으로 메뉴별 자료를 구분하며 CPW_301_001(법률자문)·002(법령)·003(소송)·전체 4가지 경우가 AS-IS와 같아야 한다 | 공유 현황, 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 채번을 등록 트랜잭션 안에서 수행해 실패 시 번호 소모·불일치가 없게 한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 메인 최근 자료 5건은 UPD_DT 내림차순 정렬 후 5건을 가져오도록 고친다 (AS-IS ROWNUM 선적용 결함) | 6.2 mainList | TC-DAT-004 | |
| REQ-DAT-005 | 상세 조회 시 조회수 증가 정책(매 조회/세션당 1회/저장 후 리다이렉트 제외)을 정하고 같은 트랜잭션에서 처리한다 | 6.3 | TC-DAT-005 | |
| REQ-DAT-006 | 미사용 컬럼 DTA_SE_CD_ID와 srchDtaSeCdId, 조회되지 않는 updUserDeptNm의 처리(유지·제거·조회 추가)를 결정한다 | 공유 현황 흐름 7, 6.2 view | TC-DAT-006 | |
| REQ-DAT-007 | 페이징(PageBounds)과 정렬을 TO-BE 방식으로 바꾸고 정렬 컬럼은 화이트리스트로 제한한다 | 6.2 | TC-DAT-007 | |
| REQ-WEB-001 | 자료실 API는 메뉴 8개가 함께 쓰는 1벌(/api/job-data)로 설계하고 메뉴 차이는 menuId·jobSeCdId 파라미터로 처리한다 | 공유 현황, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | 메뉴의 MENU_PARAM(srchJobSeCdId)을 목록 기본 필터로 적용하며, list.do 경로처럼 목록 복귀·삭제 후에 필터가 사라지지 않게 한다 | 공유 현황 흐름 5 | TC-WEB-002 | |
| REQ-WEB-003 | 등록 시 메뉴의 업무 구분을 기본 선택값으로 제공한다 (법무 자료실 메뉴) | 공유 현황 흐름 6 | TC-WEB-003 | |
| REQ-WEB-004 | 목록 API는 검색유형(sj/cn)·검색어·수정일 기간·업무 구분·페이징·정렬을 지원한다 | 6.2 list | TC-WEB-004 | |
| REQ-WEB-005 | 상세 API는 업무 구분명·조회수·등록/수정자·첨부 unityId를 반환한다 | 7.1 view | TC-WEB-005 | |
| REQ-WEB-006 | 현업 메인 위젯용 최근 자료 API를 제공하고 상세 이동 시 COM_940101 메뉴 컨텍스트를 사용한다 | 7.1, MainStoprt.jsp:L208-245 | TC-WEB-006 | |
| REQ-WEB-007 | 상속으로만 노출된 URL(save, ajax*, updateSttus, exceldown* 등)은 TO-BE에 만들지 않는다 | 7.1 (B) | TC-WEB-007 | |
| REQ-WEB-008 | 첨부 업로드·목록·삭제는 공통 파일 API와 연계하고 자료 삭제 시 첨부도 삭제한다 | 7.5 | TC-WEB-008 | |
| REQ-WEB-009 | @SessionAttributes 검색조건 보관을 없애고 메뉴 간 검색조건이 섞이지 않게 한다 | 공유 현황 흐름 3, 7.6 | TC-WEB-009 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: 관리부서 메뉴 4개(CPW_040102/040202/040303, COM_930101)는 메뉴 관리자에게 등록·수정·삭제 허용, 현업 메뉴 4개(CPS_040102/040203/040303, COM_940101)는 조회만 허용 | 공유 현황 분기 표, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 메뉴 관리자 여부는 서버가 menuId와 사용자 권한(TB_COSY_AUTH_MENU.MANAGE_AT, MNGR_USE_AT)으로 계산하고 요청 값(menuMngrAt)을 신뢰하지 않는다 | 8.1 결함 1 | TC-SEC-002 | |
| REQ-SEC-003 | 수정·삭제 권한은 DB에서 다시 읽은 등록자(또는 합의된 기준)와 로그인 사용자를 비교하고, 등록 API에도 메뉴 관리자 검사를 둔다 | 8.1 결함 2, 화면 제어 | TC-SEC-003 | |
| REQ-SEC-004 | 등록자·수정자 ID(suserId)는 서버에서만 설정하고 요청 바인딩을 막는다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | URL 권한을 메뉴ID 기준으로 재설계해 MENU_PARAM 쿼리 패턴 의존(매칭 안 되는 문제)을 없앤다 | 8.1 실효성 | TC-SEC-005 | |
| REQ-SEC-006 | 업무 구분별 열람 제한 필요 여부를 결정하고, 필요하면 메뉴의 업무 구분 외 자료 조회를 서버에서 차단한다 | 8.2 데이터 분리 | TC-SEC-006 | |
| REQ-SEC-007 | 상태 변경 API는 POST/PUT/DELETE만 허용하고 CSRF 정책을 적용한다 | 8.2 | TC-SEC-007 | |
| REQ-LOG-001 | 자료 조회·변경 감사 로그에 메뉴ID를 남긴다 (AS-IS 시스템 로그 동등) | 11 | TC-LOG-001 | |
| REQ-NF-001 | 8개 메뉴 각각의 조회 결과·권한 동작이 AS-IS와 같아야 한다 (보안 결함 수정분 제외) | 13 NF-002 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 조건**: 한 메뉴 요구로 list SQL 조건(예: 업무 구분 강제, 기간 기준 RGS_DT 변경)을 바꾸면 8개 메뉴 결과가 모두 바뀜. 특히 COM_930101/COM_940101은 업무 구분 없이 전체를 보여주는 것이 정상 동작 | 상 | 중 | 조건 변경은 메뉴 컨텍스트별 분기로만 반영, 8개 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 권한**: 수정·삭제 권한 기준(menuMngrAt, 등록자 비교)을 한 메뉴에 맞추면 관리자 메뉴 4개·현업 메뉴 4개 동작이 함께 바뀜. 메뉴 관리자 데이터가 메뉴별(MANAGE_AT)이므로 메뉴ID 전달이 빠지면 전 메뉴에서 관리자 기능이 사라짐 | 상 | 중 | menuId 필수 파라미터화, 메뉴별 권한 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — 메인 위젯**: ComController가 같은 Service(mainList)를 쓰므로 Service 시그니처·DTO 변경 시 현업 메인화면이 깨짐 | 중 | 중 | 메인 API 계약 분리 | |
| RSK-004 | **공유로 인한 변경 영향 — 화면 3개 공유**: JSP 3개를 8개 메뉴가 공유하므로 React 화면도 1벌. 버튼 노출 조건(calBtn)이 메뉴 관리자 여부에만 의존 → 현업 메뉴에 등록 버튼(View L56)이 노출되는 등 메뉴별 차이를 화면 하나에서 처리해야 함 | 중 | 상 | 권한 정보를 API 응답에 포함(canCreate/canEdit) | |
| RSK-005 | **공유로 인한 변경 영향 — 업무 구분 코드**: CPW_301 코드 추가·변경 시 메뉴 MENU_PARAM과 코드값을 함께 바꿔야 함 (사규·내부통제 등 004~009는 현재 전용 메뉴 없이 공통업무 자료실에서만 보임) | 중 | 하 | 코드-메뉴 매핑 문서화 | |
| RSK-006 | 위조 파라미터(menuMngrAt=Y)로 타인 자료 수정·삭제 가능 — 전환 전까지 AS-IS 운영 위험 | 상 | 중 | REQ-SEC-002~004 | |
| RSK-007 | 메뉴 파라미터 권한 패턴이 실제로 매칭되지 않을 가능성 → TO-BE에서 그대로 옮기면 권한 오판 | 중 | 중 | REQ-SEC-005, AS-IS 운영 DB로 매칭 검증 | |
| RSK-008 | 채번 Bean(TB_COCM_IDGEN) 대체 시 기존 번호와 충돌 | 중 | 하 | 이관 시 NEXT_ID 이어받기 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 법무 자료실 메뉴에서 업무 구분을 고정(서버 강제)할지, AS-IS처럼 기본값만 줄지 | 7.2, 8.2 | 법무 업무 담당 | | 미결 | |
| 3 | 수정·삭제 권한 기준: 등록자(RGS_USER_ID)인지 최종 수정자(UPD_USER_ID)인지 | 8.1 | 업무 담당 | | 미결 | |
| 4 | 현업 메뉴 View 화면의 "등록" 버튼 노출이 의도인지 (현업 권한에 regist.do 미등록) | 8.1, 7.1 | 업무 담당 | | 미결 | |
| 5 | egov-security의 regex 매칭이 쿼리스트링을 포함하는지, POST 바디 파라미터 메뉴에서 실제 권한 판정 결과 (운영 DB로 검증) | 8.1 | 개발팀 | | 미결 | |
| 6 | 권한 속성이 없는 URL(미등록 상속 URL)의 허용 여부 (rejectPublicInvocations 설정) | 8.1 | 개발팀 | | 미결 | |
| 7 | 상위 메뉴 CPS_040100(현업 소송관리) USE_AT='N' → CPS_040102 소송 자료실 메뉴가 실제 노출되는지 | 공유 현황 | 운영팀 | | 미결 | INSERT_CPSOL_MENU.sql:L221 |
| 8 | 조회수 증가 정책 (저장 후 리다이렉트·메인 바로가기 포함 여부) | 6.3 | 업무 담당 | | 미결 | |
| 9 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + 오버라이드 5개 | JobDataController (@RestController, 엔드포인트 6개) |
| @SessionAttributes(CpcoJobDtaVO) | 무상태 요청 DTO |
| 세션 selectedMenuId / menuMngrAt | 요청 menuId + 서버 권한 계산 |
| MENU_PARAM `?srchJobSeCdId=` | 메뉴 설정의 기본 업무 구분 (API 파라미터 jobSeCdId) |
| EgovIdGnrService(cpcoJobDtaIdGnrService) | 채번 컴포넌트 / 시퀀스 |
| EgovMap | JobDataListItem / JobDataDetail DTO |
| commons-validator(CpcoJopDta.xml: jobSeCdId 필수, sj 필수·500byte, cn 4000byte) | Bean Validation (@NotBlank, 바이트 길이 커스텀 검증) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] eGov 상속·주입: GenericController/GenericServiceImpl, EgovIdGnrService, @Mapper, EgovMap, BaseException (5.1)
- [x] javax: javax.annotation.Resource, javax.servlet.http.HttpServletRequest (CpcoJobDtaController.java:L5-6)
- [x] `${}`: 0건
- [x] Oracle 종속: TO_CHAR, SYSDATE, ROWNUM, `||` (6.2)
- [x] 세션: @SessionAttributes, LoginVO 메뉴 정보 (2.2)
- [x] 상속 URL 중 SQL 없는 것: save, duplchk (6.2)
- [x] 화면 제어만 있는 것: 등록 버튼(insert.do 서버 체크 없음), View 등록 버튼 무조건 노출 (8.1)
- [x] DISALLOWED_FIELDS 빈 배열 → suserId/menuMngrAt/updUserId 바인딩 (8.1)
- [x] 배치·외부 연계: 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 메뉴 8개의 메뉴 컨텍스트(menuId → 기본 jobSeCdId, 관리자 메뉴 여부) 정의표 확정 (15.2 #2, #3 결정 반영)
2. Mapper XML 이관(mainList 수정 포함) 및 DTO 정의, 채번 컴포넌트 구현
3. JobDataService(목록·상세+조회수·등록·수정·삭제·최근목록) 구현, 권한 검사를 서비스 계층에 배치
4. REST Controller 구현, 상속 URL 미구현 확인
5. 권한 데이터(TB_COSY_RSC 등)를 TO-BE URL로 재등록
6. 8개 메뉴 × 역할 조합 비교 테스트, ComController 메인 위젯 연동 확인
