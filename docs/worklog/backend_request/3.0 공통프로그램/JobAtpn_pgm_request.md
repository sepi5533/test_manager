# JobAtpn 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.61. `JobAtpnController`(`/cobz/jobatpn/*`)는 **업무 표준 문안·문구(주의사항)** 를 업무코드(JOB_ATPN_CD_ID)별로 이력 관리(일자 단위 버전)하고, 다른 업무 화면이 최신 문구를 **JSP import(`incView.do`) · 팝업(`popupView.do`) · ajax(`ajaxString.do`)** 로 가져다 쓰도록 만든 공통 프로그램입니다. 매핑서는 사용 메뉴를 2개로 잡았지만, 소스 기준으로 **실제 런타임 호출은 관리 메뉴(COM_930502) 화면뿐**이고 개발가이드(DEV_010100)는 사용법을 텍스트로 안내할 뿐입니다(아래 "실제 호출처 전수").

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_930502 | 공통업무 > 업무 관리 > 주의사항 관리 | 관리부서 (COM_005_002, 공통업무 메뉴) | 진입(목록·상세·등록·수정·삭제) + 팝업(미리보기, 코드관리) + ajax(코드 저장) | `list.do`, `search.do`, `view.do`, `regist.do`, `modify.do`, `save.do`, `delete.do`, `popupView.do`, `code/regist.do`, `code/ajaxSave.do` | cobz/jobatpn/JobAtpnList.jsp:L38,L45,L95,L98 / JobAtpnView.jsp:L62~L67,L78 / JobAtpnRegist.jsp:L49~L51,L70 / JobAtpnCodeRegist.jsp:L142,L144 |
| DEV_010100 | 개발가이드 > 가이드 | 기타 (COM_005_001, 개발가이드 — ROLE_ADMIN 전용) | **사용법 안내 텍스트만**(실행 호출 없음). `incView.do` import 예시, `goJobAtpn()` 팝업 예시, `ajaxString.do` 예시를 `&lt;`·`<xmp>`로 출력 | (없음) — 문서상 `incView.do`, `popupView.do`, `ajaxString.do` | dev/guide/GuideList.jsp:L404~L421 |

출처: 메뉴 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L123~L125(COM_930500/COM_930502), blueit/cpms/DATABASE/ETC/10.INSERT/00.INSERT_DEV_MENU.sql:L24(DEV_010100). (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

### 실제 호출처 전수 (grep `/cobz/jobatpn`, `goJobAtpn`, `ajaxString`, `fncw_setStdAtpn` — WebContent JSP·JS, src Java·XML)

| 호출처 | 호출 방식 | 실행 여부 | 출처 |
|---|---|---|---|
| cobz/jobatpn/*.jsp (관리 화면 4개) | goAction/goPopupPost/goAjaxSubmit | 실행 | 위 표 |
| WebContent/js/common.js `goJobAtpn(jobAtpnCdId)` | `goPopupPost("/cobz/jobatpn/popupView.do", {jobAtpnCdId}, 750, 350)` | **호출하는 JSP 없음** (공통 함수만 정의) | WebContent/js/common.js:L1308~L1318 |
| dev/guide/GuideList.jsp | `c:import incView.do`(텍스트), `goJobAtpn('CTW_001')`(`<xmp>` 텍스트), `goAjax("/cobz/jobatpn/ajaxString.do")`(텍스트) | 미실행(예시 문서) | dev/guide/GuideList.jsp:L408~L418 |
| dev/guide/GuideList.jsp 샘플 버튼 | `fncw_setStdAtpn('CTW_003','atpnCn')` 실제 `<a>` 버튼 | **함수 정의 없음** → 클릭 시 JS 오류. 가이드 문구에도 "cwsol에서만 사용 가능"이라 적혀 있음 | dev/guide/GuideList.jsp:L417~L420 (repo 전체에서 `fncw_setStdAtpn` 정의 미발견) |
| cobz/jobatpn/JobAtpnView.jsp 미리보기 import | `c:import incView.do` | **주석 처리** | JobAtpnView.jsp:L48~L57 |
| CommTag(`ct:comm queryKey="atpnCodeList"`) | 공통 커스텀 태그가 이 Mapper XML의 `atpnCodeList` SQL을 짧은 id로 실행 | 실행 (목록 검색조건 콤보) | JobAtpnList.jsp:L26; cosy/util/customtag/CommTag.java:L95; cocm/com/CommonMapper.java:L26~L28 |

결론: 공통 import·팝업·ajax API(`incView`/`popupView`/`ajaxString`)는 "다른 업무 화면에서 쓰도록 만든 공용 API"이지만 **현재 CPMS 소스에는 업무 화면 사용처가 없습니다.** 다른 솔루션(가이드가 언급한 cwsol 등) 공용 소스에서 쓰는지는 확인 필요.

### 메뉴별 동작 분기

서버(Controller·Service·SQL)에는 메뉴·부서 구분에 따른 분기가 **없습니다.** 파라미터에 따른 분기는 아래 하나뿐입니다.

| 분기 지점 | 조건 | 동작 | 출처 |
|---|---|---|---|
| incView.do 뷰 선택 | `srchPage == "str"` 또는 `srchTy == "str"` | `cobz/jobatpn/JobAtpnIncStrView`(문구를 `<span>`에 **이스케이프 없이** 출력) | JobAtpnController.java:L89~L90; cobz/jobatpn/JobAtpnIncStrView.jsp:L2 |
| | 그 외 | `cobz/jobatpn/JobAtpnIncView`(disabled textarea + 첨부 목록) | JobAtpnController.java:L91~L92; JobAtpnIncView.jsp:L4~L12 |
| 상세 화면 수정·삭제 버튼 | `calBtn && lastAt == 'Y'` | 최신본만 수정·삭제 버튼 노출 (화면 제어만) | JobAtpnView.jsp:L65~L68 |
| 등록/수정 화면 업무코드 select | `jobAtpnId` 비어 있으면 활성, 있으면 disabled | 수정 시 코드는 세션 VO 값 사용 | JobAtpnRegist.jsp:L19~L26 |

### 교차 참조

- 같은 패턴의 공통 문안 프로그램: 업무양식(`/cobz/jobform/*`, common.js `goJobForm`), 업무소개(`goJobIntrcn`). 가이드 화면에 나란히 안내됨(GuideList.jsp:L425~L450). 별도 문서 범위.
- 같은 관리 메뉴 그룹: COM_930501 업무 담당자 관리(`/cobz/jobchrg`, 별개 프로그램).
- 리소스 권한 미등록 URL 처리 방식: Rsc_pgm_request.md(작성 중, 현재 미존재) → 이 문서에서는 "확인 필요"로 둡니다.

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` (Java·JSP·Mapper 공통 접두 경로는 생략) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — JobAtpnController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 관리 JSP 4개(List/View/Regist/CodeRegist) + 공용 조각 3개(IncView/IncStrView/PopupView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | JobAtpnController(192줄), JobAtpnService(20줄), JobAtpnServiceImpl(49줄), JobAtpnMapper(22줄), JobAtpnVO(83줄), cobz/jobatpn/JobAtpnMapper.xml(215줄, SQL 9개), validator/cobz/jobatpn/JobAtpn.xml |
| 제외 범위 | GenericController/GenericServiceImpl, 첨부파일 공통(cocm/file), CommTag 커스텀 태그, 개발가이드 화면(/dev/guide, 별개 프로그램), 업무양식·업무소개 프로그램 |
| 전환 원칙 | 일자 단위 이력(LAST_AT, BGNDE/ENDDE) 규칙 유지, 공용 조회 API(코드 → 최신 문구)는 메뉴 공통 계약으로 고정, 실패하는 상속 URL 제거 |
| 전제 조건 | DB 스키마(TB_COBZ_JOBATPN, TB_COBZ_JOBATPN_CODE) 변경 없음 |
| 제약 사항 | 공용 API는 외부(다른 솔루션) 사용 가능성이 있어 URL 호환 여부를 먼저 확인 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 주의사항(JOBATPN) | 업무 표준 문안·문구. TB_COBZ_JOBATPN, PK JOB_ATPN_ID (DATABASE/COMSOL/10.CREATE_ORACLE/CREATE_TB_COSOL.sql:L1812~L1831) |
| 주의사항 코드 | 문구 분류. TB_COBZ_JOBATPN_CODE, PK JOB_ATPN_CD_ID(`AGI_nnn`) (CREATE_TB_COSOL.sql:L1795~L1805) |
| LAST_AT / 이력 | 코드별 최신본 여부. 다른 날 저장하면 기존 최신본을 어제 날짜로 종료하고 새 행을 만들며, 같은 날 저장하면 그 날 행을 덮어씀 (JobAtpnMapper.xml:L84~L117) |
| incView / popupView / ajaxString | 업무 화면용 공용 조회(코드 → 최신 문구): JSP import 조각 / 팝업 / 문자열 JSON |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | JobAtpnController.java:L5, JobAtpnService.java:L6 |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ | 변경 | PL/SQL 익명 블록 포함 |
| 뷰 | JSP + Tiles3(tilessub/tilespopup) + 일반 JSP 조각 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=JobAtpnVO.class)`로 VO를 세션에 보관합니다(수정 시 disabled select 값 보존에 의존). 출처: JobAtpnController.java:L29

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.jobatpn | 주의사항 관리 + 공용 조회 | 5 | |
| com.tyli.cpms.cosy.util.customtag (사용처) | CommTag가 `atpnCodeList` SQL 사용 | - | SQL 의존만 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 22(+오버라이드 2: regist, save) + 추가 5(incView, popupView, ajaxString, code/regist, code/ajaxSave) | 화면 실제 호출 10 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 9 | select 5(list, view, incView, listCode, atpnCodeList), insert 2(save=PL/SQL 블록, insertCode), update 1, delete 2 |
| JSP 수 | 7 | List, View, Regist, CodeRegist, PopupView, IncView, IncStrView |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | JobAtpnController.java:L24~L25 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | JobAtpnMapper.java:L8,L10; XML:L4,L152,L196 |
| 3 | mybatis-paginator (com.github.miemiedev) | 미확인 | list.do 페이징(PageBounds), 정렬(sortString) | 자체 페이징 DTO | - | 대체 | GenericController.java:L154,L805 |
| 4 | commons-validator | 미확인 | JobAtpn.xml 검증 | Bean Validation | Boot 관리 | 대체 | validator/cobz/jobatpn/JobAtpn.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| commons-fileupload (CommonsMultipartResolver) | 미확인 | Jakarta 미지원, maxUploadSize 미설정 | StandardServletMultipartResolver + 용량 제한 | src/main/resources/spring/context-common.xml:L70~L74 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | **주석 처리되어 동작하지 않음** (공통 기준선의 "L51 HTMLTagFilter"는 주석 안의 정의임). 주의사항 제목·내용은 입력값 그대로 저장 | 출력 이스케이프(React 기본) + 입력 검증 | WebContent/WEB-INF/web.xml:L42~L58 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가(TB_COSY_RSC, regex) | SecurityFilterChain | web.xml:L101 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | save(첨부 + PL/SQL), code 일괄 저장 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | JobAtpnMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | JobAtpn.xml 규칙 | Bean Validation | 대체 | 공통 기준선 |
| context-common.xml | CommonsMultipartResolver (maxUploadSize 주석) | 첨부 업로드 | spring.servlet.multipart.max-file-size 등 | 대체 | context-common.xml:L70~L74 |
| context-security.xml | requestMatcherType="regex", sqlRolesAndUrl | URL 인가 | AuthorizationManager | 변경 | context-security.xml:L93,L106~L134 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| egovProps/globals.properties | Globals.FileCheckTy / FileBlackList / FileWhiteList / FileImgExtsn | B / exe, com, bat, dll, … / … | 첨부 확장자 검사 모드(B=블랙리스트) | app.file.* | src/main/resources/egovProps/globals.properties:L135~L141 |
| message-common.properties | job.mngCode, job.atpn | 코드관리, 주의사항 | 팝업 제목 | 프론트 i18n | src/main/resources/message/message-common.properties:L919,L936 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(2-인자 생성자) | JobAtpnController.java:L30,L33 | URL 22개 자동 생성, 뷰 경로 `tilessub/cobz/jobatpn/JobAtpn*` | 상속 제거, 필요한 API만 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | JobAtpnServiceImpl.java:L13 | list/view/save/delete 공통 처리(첨부 포함) | @Service 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | JobAtpnMapper.java:L10,L12 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | XML:L4(list), L152(listCode), L196(atpnCodeList) | 목록 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | JobAtpnController.java 전체 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | JobAtpnController.java:L55,L67,L153,L169,L174 | 메시지 | MessageSource / 프론트 i18n | 하 |
| @CommandArray + AnnotationCommandArrayArgumentResolver | 사용자 정의 ArgumentResolver | JobAtpnController.java:L167 | 코드 행 배열 바인딩 | JSON 배열 @RequestBody | 중 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129 | suserId(작성·수정자) | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 주의사항 첨부(UNITY_ID) 업로드·목록 | 업로드 API | JobAtpnRegist.jsp:L40~L42; GenericServiceImpl.java:L95~L101,L143 |
| 공통 커스텀 태그(ct:comm) | com.tyli.cpms.cosy.util.customtag | Y | 목록 검색조건 코드 콤보(`atpnCodeList`) | 코드 조회 API | JobAtpnList.jsp:L26 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함** (save 경로에서 getSanctnId·comSanctn 호출되나 결재 파라미터 없음 → 무동작으로 보임, 확인 필요) | 호출 제거 | GenericServiceImpl.java:L95~L106 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| 공용 조회 API | incView/popupView/ajaxString 3종 유지 / 단일 JSON API로 통합 | 단일 API 권고 (`GET /api/cobz/job-atpns/current?cdId=`) | 세 URL 모두 같은 `incView` SQL을 씀 (JobAtpnController.java:L95,L116,L133) |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cobz/jobatpn/JobAtpnMapper.xml | MyBatis 3 | JobAtpnMapper (GenericMapper 상속 + incView, listCode, insertCode, updateCode, deleteCode) | 9 | PL/SQL 익명 블록(BEGIN…END), MERGE INTO … USING DUAL, NVL, SYSDATE, TO_CHAR, TO_NUMBER, SUBSTR, LPAD, `(1, col) IN ((1,…))` 다중컬럼 IN | 저장 로직을 Service 단 2개 문(이력 종료 UPDATE + MERGE)으로 분리 검토 | 중 | src/main/resources/sqlmap/mappers/oracle/cobz/jobatpn/JobAtpnMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COBZ_JOBATPN ⟕ JOBATPN_CODE ⟕ PSN_USER_HIST(HIST_ENDDE='99991231') | lastAt, jobAtpnCdId, srchTy(sj/cn)+srchWrd LIKE, `ORDER BY RGS_DT DESC` | TO_CHAR, `||` | list/search(페이징), listAll, ajaxList, ajaxListAll | XML:L4~L40 |
| view | select (JobAtpnVO) | 위 + PSN_USER(이력 아님) | jobAtpnId | TO_CHAR | view, modify, ajaxView | XML:L42~L64 |
| save | insert (PL/SQL 블록) | TB_COBZ_JOBATPN | selectKey(BEFORE): 오늘 최신본이 있으면 그 ID, 없으면 `'JAI_'||MAX+1`. ① 같은 코드의 최신본 중 오늘 시작이 아닌 행을 LAST_AT='N', ENDDE=어제로 종료 ② MERGE(코드+LAST_AT='Y'+BGNDE=오늘)로 같은 날이면 UPDATE, 아니면 INSERT(BGNDE=오늘, ENDDE='99991231'). RGS/UPD_USER_ID=`#{suserId}` | BEGIN/END, MERGE, SYSDATE, TO_CHAR, NVL, TO_NUMBER, SUBSTR | save.do, ajaxSave.do | XML:L66~L118 |
| delete | delete | TB_COBZ_JOBATPN | jobAtpnId 단건. 이전 이력 행 복원(LAST_AT='Y') 없음 | - | delete.do, ajaxDelete.do | XML:L120~L123 |
| incView | select (JobAtpnVO) | 위 ⟕ PSN_USER_HIST(**HIST_ENDDE 조건 없음**) | jobAtpnCdId + LAST_AT='Y' + ENDDE='99991231' | - | incView, popupView, ajaxString | XML:L125~L149 |
| listCode | select (EgovMap) | TB_COBZ_JOBATPN_CODE | 하위 건수(LOWER_CNT) 스칼라 서브쿼리. **WHERE 없이 `AND`로 시작**하는 동적 조건 → srchUseAt 또는 srchTy='nm'+srchWrd가 들어오면 SQL 문법 오류 | `||` | addViewReference(view/modify/regist/incView/popupView/ajaxString/ajaxView), code/regist | XML:L152~L169 |
| insertCode | insert | TB_COBZ_JOBATPN_CODE | selectKey `'AGI_'||LPAD(MAX+1,3,'0')` | NVL, LPAD, SUBSTR | code/ajaxSave(editTy=I) | XML:L172~L182 |
| updateCode | update | TB_COBZ_JOBATPN_CODE | 코드명·정렬·사용여부 | - | code/ajaxSave(editTy=U) | XML:L183~L189 |
| deleteCode | delete | TB_COBZ_JOBATPN_CODE | 코드 ID. 하위 주의사항 존재 검사는 **화면에서만**(LOWER_CNT>0이면 삭제 버튼 숨김) | - | code/ajaxSave(editTy=D) | XML:L190~L193; JobAtpnCodeRegist.jsp:L51~L52,L99~L105 |
| atpnCodeList | select (EgovMap) | TB_COBZ_JOBATPN_CODE | CommTag 전용. listCode와 같은 `AND` 시작 결함(useAt/filterTy 전달 시 오류). 현재 호출은 paramKey 기본값(groupId)만 넘겨 조건 없이 실행 | `(1,col) IN` | ct:comm(목록 콤보) | XML:L196~L215; CommTag.java:L57~L95 |

**${} 사용 위치 (SQL Injection 위험)**: Mapper XML에 `${}` 없음(전수 검색). 단, `list.do`/`search.do`는 paginator `Order.formString(sortString)`으로 목록 헤더 `orderNm`(JOB_ATPN_CD_NM, JOB_ATPN_SJ, LAST_AT, UPD_DT, UPD_USER_NM) 정렬을 붙입니다(JobAtpnList.jsp:L61~L65, GenericController.java:L805). 요청 `sortString`이 정렬절에 그대로 들어가는지(주입 가능성)는 paginator 동작 확인 필요.

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `insert`, `update`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | JobAtpnServiceImpl 전체 | @Transactional | GenericServiceImpl.java:L26 |
| save 처리 단위 | 첨부 저장(comFile "S") → 결재 ID(무동작) → PL/SQL 블록(이력 종료 + MERGE) → 결재(무동작) | 한 트랜잭션 | 첨부 + 이력 종료 + MERGE | GenericServiceImpl.java:L95~L107 |
| 코드 일괄 저장 | editTy(I/U/D)별 반복 실행, 하나라도 실패 시 전체 롤백 | saveCodeList | 유지 | JobAtpnServiceImpl.java:L22~L38 |
| delete | 첨부 삭제(comFile "D") → 결재 삭제(무동작) → 행 삭제 | 한 트랜잭션 | 이력 복원 정책 결정 후 구현 | GenericServiceImpl.java:L142~L146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 주의사항 ID `JAI_n` | selectKey `NVL(MAX(TO_NUMBER(SUBSTR(JOB_ATPN_ID,5))),0)+1` 전체 테이블 기준. 동시 저장 시 PK 위반 가능. 같은 날 같은 코드 재저장은 기존 ID 재사용 | TB_COBZ_JOBATPN | 시퀀스 또는 재시도 (XML:L67~L82) |
| 주의사항 코드 `AGI_nnn` | selectKey `LPAD(MAX+1,3,'0')` | TB_COBZ_JOBATPN_CODE | 시퀀스 또는 재시도 (XML:L173~L176) |
| 이력 규칙 | 날짜(SYSDATE) 기준 버전. 같은 날 여러 번 저장하면 마지막 내용만 남음 | - | 규칙 유지, 테스트로 고정 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 2-인자 생성자 → `urlBase=/cobz/jobatpn`, `filePath=tilessub/cobz/jobatpn`, `fileSuffix=JobAtpn` (GenericController.java:L69~L75,L889~L893,L906~L935). 추가 메서드의 `/code/regist.do` 등은 클래스 패턴 `/cobz/jobatpn/*`와 결합되어 `/cobz/jobatpn/code/regist.do`가 됩니다. 권한 등록 열은 TB_COSY_RSC 등록 여부(INSERT_COMSOL_MENU.sql:L549~L557, 메뉴 연결 L954~L962).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| (상속) | /cobz/jobatpn/list.do, search.do | POST(goAction)/메뉴 | String(뷰) | tilessub/cobz/jobatpn/JobAtpnList (PageBounds 페이징) | COM_930502 진입·검색, 코드관리 저장 후 opener 이동 | COM_930502_01, _02 | GET /api/cobz/job-atpns?cdId&lastAt&srchTy&srchWrd&page | 변경 | GenericController.java:L143~L164; JobAtpnList.jsp:L38; JobAtpnCodeRegist.jsp:L144 |
| (상속) | /cobz/jobatpn/view.do | POST | String(뷰) | tilessub/.../JobAtpnView + `list`(listCode) | 목록 행 클릭, save 후 redirect | COM_930502_03 | GET /api/cobz/job-atpns/{jobAtpnId} | 변경 | GenericController.java:L203~L218; JobAtpnController.java:L36~L41; JobAtpnList.jsp:L92~L96 |
| (오버라이드) | /cobz/jobatpn/regist.do | POST | String(뷰) | tilessub/.../JobAtpnRegist + 코드 목록 | 목록·상세 "등록" | COM_930502_04 | 화면 전용(코드 목록 API 재사용) | 제거 | JobAtpnController.java:L43~L50; JobAtpnList.jsp:L45; JobAtpnView.jsp:L64 |
| (상속) | /cobz/jobatpn/modify.do | POST | String(뷰) | 조회 후 JobAtpnRegist | 상세 "수정"(최신본만 노출) | COM_930502_05 | 화면 전용 | 제거 | GenericController.java:L246~L261; JobAtpnView.jsp:L66 |
| (오버라이드) | /cobz/jobatpn/save.do | POST(multipart) | ModelAndView(RedirectView) | `/cobz/jobatpn/view.do` redirect + Flash. 검증 실패 시 JobAtpnRegist | 등록·수정 "저장" | COM_930502_06 | PUT /api/cobz/job-atpns/current/{cdId} (오늘 버전 생성·갱신) | 변경 | JobAtpnController.java:L52~L76; JobAtpnRegist.jsp:L65~L72 |
| (상속) | /cobz/jobatpn/delete.do | POST(goDelete) | ModelAndView(RedirectView) | 삭제 후 `/cobz/jobatpn/list.do` redirect | 상세·수정 화면 "삭제" | COM_930502_07 | DELETE /api/cobz/job-atpns/{jobAtpnId} | 변경 | GenericController.java:L407~L424; JobAtpnView.jsp:L67; JobAtpnRegist.jsp:L51 |
| 추가 | /cobz/jobatpn/popupView.do | POST(goPopupPost) | String(뷰) | tilespopup/cobz/jobatpn/JobAtpnPopupView, POPUP_TITLE=제목 | 상세 "미리보기"(fn_popupView), (common.js goJobAtpn — 호출처 없음) | COM_930502_09 | GET /api/cobz/job-atpns/current?cdId= (공용) | 변경 | JobAtpnController.java:L113~L126; JobAtpnView.jsp:L63,L77~L83; common.js:L1312~L1318 |
| 추가 | /cobz/jobatpn/code/regist.do | POST(goPopupPost) | String(뷰) | tilespopup/cobz/jobatpn/JobAtpnCodeRegist | 목록 "코드관리" | **미등록** | GET /api/cobz/job-atpn-codes | 변경 | JobAtpnController.java:L143~L155; JobAtpnList.jsp:L97~L100 |
| 추가 | /cobz/jobatpn/code/ajaxSave.do | POST(goAjaxSubmit) | ModelAndView(jsonView) | `{resultCd, message}` | 코드관리 팝업 "저장" | **미등록** | PUT /api/cobz/job-atpn-codes (배열) | 변경 | JobAtpnController.java:L157~L183; JobAtpnCodeRegist.jsp:L142 |

**(A-2) 공용 API (현재 CPMS 화면 호출처 없음, 가이드 문서에만 안내)**

| URL | 반환 유형 | 뷰/응답 | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|---|
| /cobz/jobatpn/incView.do | String(일반 JSP, Tiles 아님) | `srchPage/srchTy=str` → JobAtpnIncStrView(원문 출력), 그 외 JobAtpnIncView | COM_930502_08 (COM_930502 메뉴에만 연결) | 공용 JSON API로 통합 | JobAtpnController.java:L85~L104; GuideList.jsp:L408~L411 |
| /cobz/jobatpn/ajaxString.do | ModelAndView(jsonView) | `{str: JOB_ATPN_CN, list: 코드목록}` (addViewReference가 불필요한 코드 목록도 실음) | **미등록** | 공용 JSON API로 통합 | JobAtpnController.java:L129~L141; GuideList.jsp:L415~L416 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cobz/jobatpn/listAll.do, searchAll.do | 동작(JobAtpnList 뷰, 페이징 없음) | 미등록 | 제거 | GenericController.java:L174 |
| /cobz/jobatpn/insert.do, update.do, ajaxInsert.do, ajaxUpdate.do | 실패(`insert`/`update` SQL 없음) | 미등록 | 제거 | L308, L343, L572, L607 |
| /cobz/jobatpn/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` SQL 없음) | 미등록 | 제거 | L378, L642 |
| /cobz/jobatpn/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /cobz/jobatpn/ajaxList.do, ajaxListAll.do, ajaxView.do | 동작(JSON) | 미등록 | 제거 | L472, L494, L515 |
| /cobz/jobatpn/ajaxSave.do | 동작(save와 같은 저장, JSON) | 미등록 | 제거 | L537 |
| /cobz/jobatpn/ajaxDelete.do | 동작(삭제, JSON) | 미등록 | 제거 | L669 |
| /cobz/jobatpn/exceldown.do | 빈 응답 | 미등록 | 제거 | L697~L701 |
| /cobz/jobatpn/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·JSP 없음) | 미등록 | 제거 | L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/jobatpn/{동작}.do | /api/cobz/job-atpns, /api/cobz/job-atpn-codes |
| 요청 파라미터 | @ModelAttribute VO + multipart, @CommandArray 배열 | JSON DTO (cdId, sj, cn, unityId), 코드는 JSON 배열(editTy 대신 id 유무·삭제 목록) |
| 응답 형식 | JSP, Flash, jsonView | { code, message, data } |
| 공용 조회 | JSP import 조각 / 팝업 / 문자열 JSON 3종 | 단일 JSON API(최신본 제목·내용·첨부 목록), 화면 표시는 React 공통 컴포넌트 |
| 페이징 | PageBounds(pageNo, pageUnit=20) | page, size, total |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`가 요청값으로 덮어써져 RGS_USER_ID·UPD_USER_ID 위조 가능. `jobAtpnId`·`lastAt`도 자유 바인딩 | 전체 | 요청 DTO에서 제외 | JobAtpnController.java:L185~L190; XML:L105,L115 |
| @SessionAttributes(types=JobAtpnVO) | 세션 | 수정 시 업무코드 select가 disabled라 전송되지 않으므로 세션 VO의 jobAtpnCdId에 의존. 탭 2개 동시 편집 시 값 섞임 가능 | 전체 | 제거, 코드는 경로 변수 | JobAtpnController.java:L29; JobAtpnRegist.jsp:L19~L21 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | `@CommandArray ArrayList<JobAtpnVO>` 행 배열 바인딩 | code/ajaxSave.do | @RequestBody List<DTO> | JobAtpnController.java:L167; dispatcher-servlet.xml:L32 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| incView/ajaxString/code/regist: 예외 로그 후 삼킴 → 빈 조각·빈 JSON | JobAtpnController.java:L98~L102,L135~L139,L148~L152 | 오류 응답 |
| popupView: 최신본이 없으면 `service.incView`가 null → L124 `entity.getJobAtpnSj()` NPE(try 밖) → 오류 페이지 | JobAtpnController.java:L116,L124 | 404 응답 |
| incView SQL이 PSN_USER_HIST를 이력 조건 없이 조인 → 수정자에게 이력 행이 2개 이상이면 다건 반환(TooManyResultsException) → incView/ajaxString은 삼킴, popupView는 요청 VO 그대로 빈 팝업 | XML:L144~L145 | 조인에 `HIST_ENDDE='99991231'` 추가 |
| save 실패: Flash 메시지 후 view.do redirect | JobAtpnController.java:L64~L75 | 422/500 + 메시지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | 등록 화면 `/file/fileUpload.do` include → save 시 GenericServiceImpl.save가 fileService.comFile("S") | 용량: **제한 없음**(maxUploadSize 주석, context-common.xml:L70~L74). 확장자: FileCheckTy=B 블랙리스트(globals.properties:L135~L139), 서버 FileUtil.fileLmttCheck에서 검사하나 위반 파일은 **오류 없이 건너뜀**(FileUtil.java:L199~L201), mimetypeAllowCheck는 항상 true(FileUtil.java:L654~L677). 블랙리스트에 svg, jspx 외 확장 변형(phtml 등) 미포함 | 업로드 API, 용량 제한, 화이트리스트, 거부 시 오류 응답 |
| 첨부 조회 | 상세·팝업·IncView에서 `/file/fileList.do` import(pfileDelAt=N) | - | 파일 목록 API (JobAtpnView.jsp:L42~L45; JobAtpnPopupView.jsp:L25~L28) |
| 첨부 삭제 | delete.do가 comFile("D") 호출. 요청에 첨부 파라미터가 없으면 실제 삭제되지 않을 수 있음(확인 필요) | - | 삭제 시 첨부 함께 처리 |
| 이력 행 첨부 | 다른 날 저장 시 새 행에 같은 UNITY_ID를 넣을 수 있어(폼의 unityId 유지) 이력 행끼리 첨부를 공유. 한 행 삭제 시 다른 이력의 첨부도 지워질 가능성(확인 필요) | - | 이력별 첨부 복사 또는 공유 정책 결정 |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 공용 조회 컴포넌트 | incView(JSP import)·popupView(팝업)를 React 공통 컴포넌트(인라인/모달) 1개로 대체 |
| 인증 | 작성·수정자는 서버 인증 주체에서 결정 |
| CSRF | save/delete/code 저장에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 작성자 | CommonVO 초기값 `suserId`(세션) → RGS/UPD_USER_ID. DISALLOWED_FIELDS 빈 배열이라 요청으로 덮어쓰기 가능 | 서버 주입 | CommonVO.java:L126; JobAtpnController.java:L185~L190 |
| URL 권한 등록 | COM_930502 메뉴에 list/search/view/regist/modify/save/delete/incView/popupView 9개 등록(_01~_09). `code/regist.do`, `code/ajaxSave.do`, `ajaxString.do`는 **미등록** | 화면 사용 API 기준 재작성 | INSERT_COMSOL_MENU.sql:L549~L557,L954~L962 |
| 메뉴 권한 | COM_930502(COM_005_002)는 ROLE_ADMIN·ROLE_MANAGE에 부여. ROLE_STOPRT(현업) 미부여 | 유지 | INSERT_COMSOL_MENU.sql:L1046~L1048,L1059~L1063 |
| 개발가이드 메뉴 | DEV_010100(COM_005_001)은 ROLE_ADMIN만. jobatpn 자원은 DEV 메뉴에 연결되지 않음 | 가이드 화면은 운영 전환 대상인지 결정 | 00.INSERT_DEV_MENU.sql:L51,L86~L96 |
| 공용 API의 업무 사용자 접근 | incView/popupView 자원은 **COM_930502 메뉴에만** 연결 → ROLE_STOPRT(현업) 사용자는 이 자원 권한이 없음. 업무 화면(현업 메뉴)에서 공용 팝업을 열면 URL 인가에서 거부될 가능성이 있으나, regex 매처의 `RSC_PTTRN||'.*'` + `'ROLE_'` 기본 행(context-security.xml:L109~L111) 처리 결과는 확인 필요. 현재는 업무 화면 호출처가 없어 드러나지 않음 | 공용 조회 API는 인증 사용자 전체 허용으로 별도 정의 | context-security.xml:L93,L106~L134 |
| 미등록 URL(code/*, ajaxString, 상속 ajax*) | 리소스 미등록 URL의 허용/거부 처리 방식은 Rsc_pgm_request.md에 정리 예정(현재 문서 없음) → **확인 필요**. 허용이라면 로그인 사용자 누구나 코드 추가·삭제(code/ajaxSave), 주의사항 저장(ajaxSave), 삭제(ajaxDelete) 가능 | 모든 변경 API를 관리 권한으로 명시 | - |
| 수정·삭제 대상 검증 | 작성자·최신본 여부 검증 없음. 상세 화면은 `lastAt=='Y'`일 때만 수정·삭제 버튼을 보이지만(화면 제어), Regist 화면 삭제 버튼과 delete.do 직접 호출로 이력 행도 삭제 가능 | 관리 권한 + 최신본 규칙 서버 검증 | JobAtpnView.jsp:L65~L68; JobAtpnRegist.jsp:L51; XML:L120~L123 |
| 코드 삭제 무결성 | 하위 주의사항이 있는 코드의 삭제·사용여부 변경 금지는 화면에서만(LOWER_CNT) | 서버 검증 | JobAtpnCodeRegist.jsp:L45,L51,L99~L105; XML:L190~L193 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper `${}` 없음. paginator `sortString` 정렬 주입 가능성은 확인 필요(6.2)
- [ ] **XSS (저장형)**: HTMLTagFilter가 web.xml에서 주석 처리(web.xml:L42~L58)되어 제목·내용이 원문 그대로 DB에 저장됨. 출력 측
  - 목록·상세·팝업 제목: `<c:out>` 사용 → 이스케이프 (JobAtpnList.jsp:L72~L73, JobAtpnView.jsp:L32, JobAtpnPopupView.jsp:L15)
  - 내용: `form:textarea`(disabled)로 출력 (JobAtpnView.jsp:L36, JobAtpnPopupView.jsp:L19, JobAtpnIncView.jsp:L6). Spring form 태그의 HTML 이스케이프는 defaultHtmlEscape 설정에 좌우되는데 web.xml·설정에 `defaultHtmlEscape` 지정이 없음(grep 결과 없음) → 이스케이프 적용 여부 확인 필요
  - **JobAtpnIncStrView.jsp:L2 `${jobAtpnVO.jobAtpnCn}` 무이스케이프 출력** → `srchPage=str`로 incView를 부르는 화면에 스크립트 실행 가능. 현재 호출처는 없으나 가이드가 이 방식을 안내함(GuideList.jsp:L408~L411)
  - ajaxString.do는 원문 문자열을 JSON으로 반환 → 소비하는 화면이 `.html()`로 넣으면 XSS. 공용 JS `clearXSS`(common.js:L2701)는 호출 측 선택 사항
  - 에디터(HTML 입력) 사용 없음: 내용은 일반 textarea(JobAtpnRegist.jsp:L35)
- [ ] CSRF: save/delete/code/ajaxSave 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → `suserId` 위조(JobAtpnController.java:L185~L190)
- [ ] 첨부: 용량 무제한, 블랙리스트 방식, 위반 파일 무시(오류 없음) — 7.5
- [ ] 오류 노출: popupView NPE가 공통 오류 페이지로 감(스택 노출 여부는 error.jsp 확인 필요)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음 (이력 종료는 저장 시점 SQL로 처리) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음**. GenericServiceImpl.save/delete가 sanctnService를 부르지만 화면에 결재 파라미터가 없어 무동작으로 보임(확인 필요) | - | 결재 호출 제거 | GenericServiceImpl.java:L95~L106,L142~L146 |
| 타 솔루션 공용 사용 | cwsol 등(가이드 언급) | 수신(조회 제공) | JSP import / 팝업 / ajax | 가이드에 `fncw_setStdAtpn`(cwsol 전용) 안내. CPMS 소스에는 정의 없음 | 실시간 | 공용 API 계약 확정 | GuideList.jsp:L417~L420 |
| 알림·메일 | - | - | - | 없음 | - | 해당 없음 | 소스 확인 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 접속 로그 | CustomInterceptor 공통 시스템 로그 | 공통 문서 |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 동시성 | 서로 다른 코드의 주의사항을 동시에 저장해도 JAI_ ID 충돌 없이 저장 | 동시 5건 성공 | 동시성 테스트 |
| NF-002 | 성능 | 공용 최신 문구 조회 API | 평균 200ms 이내 | API 테스트 |
| NF-003 | 보안 | 저장형 XSS 페이로드가 어떤 출력 경로에서도 실행되지 않음 | 0건 | 보안 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 저장 이력 규칙(같은 날 덮어쓰기 / 다른 날 새 버전 + 이전 버전 종료), 삭제, 코드 I/U/D | 분기 100% |
| SQL 결과 비교 | list/view/incView/listCode AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | COM_930502: 목록 → 등록 → 상세 → 미리보기 → 수정 → 삭제, 코드관리 / 공용 API: 최신본 조회 | 시나리오 통과 |
| 보안 | 작성자 위조, 현업 사용자의 변경 API 직접 호출, XSS 페이로드 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 관리 API(목록·상세·저장·삭제, 코드 목록·저장)와 공용 조회 API만 명시 작성한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException·@CommandArray 의존을 제거한다 | 5.1, 7.3 | TC-EGV-002 | |
| REQ-EGV-003 | save/delete 경로의 불필요한 결재 호출을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | JobAtpnMapper.xml SQL 9개를 이관하고 조회 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | save PL/SQL 블록(이력 종료 + MERGE)의 일자 단위 이력 규칙을 그대로 유지한다(같은 날 덮어쓰기, 다른 날 새 버전) | 6.2 save, 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | JAI_/AGI_ MAX+1 채번을 동시성에 안전한 방식으로 바꾼다 | 6.4, NF-001 | TC-DAT-003 | |
| REQ-DAT-004 | incView SQL의 사용자 이력 조인에 `HIST_ENDDE='99991231'` 조건을 넣어 다건 오류를 없앤다 | 6.2 incView, 7.4 | TC-DAT-004 | |
| REQ-DAT-005 | listCode·atpnCodeList의 `WHERE` 없이 `AND`로 시작하는 동적 조건을 `<where>`로 고친다 | 6.2 | TC-DAT-005 | |
| REQ-DAT-006 | 최신본 삭제 시 이전 이력 복원 여부를 정하고(복원 또는 최신본 삭제 금지) 서버에서 적용한다 | 6.2 delete, 8.1 | TC-DAT-006 | |
| REQ-DAT-007 | 하위 주의사항이 있는 코드의 삭제·미사용 전환을 서버에서 막는다 | 6.2 deleteCode, 8.1 | TC-DAT-007 | |
| REQ-WEB-001 | 공용 조회(incView·popupView·ajaxString)를 메뉴 공통 단일 API(코드 → 최신 제목·내용·첨부)로 설계하고, 관리 메뉴의 미리보기도 같은 API를 쓴다 | 공유 현황, 5.3, 7.1(A-2) | TC-WEB-001 | |
| REQ-WEB-002 | 공용 API의 외부(타 솔루션·가이드 안내) 사용처를 확인하고, 사용처가 있으면 기존 URL 호환 기간을 둔다 | 공유 현황, 10 | TC-WEB-002 | |
| REQ-WEB-003 | 실패·미사용 상속 URL(insert/update/updateSttus/ajaxDuplChk/excel* 등)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-003 | |
| REQ-WEB-004 | 최신본이 없을 때 공용 조회는 404(또는 빈 데이터)를 반환하고 NPE가 나지 않는다 | 7.4 | TC-WEB-004 | |
| REQ-WEB-005 | 수정 대상 코드는 세션이 아닌 경로 변수로 받는다(@SessionAttributes 제거) | 7.3 | TC-WEB-005 | |
| REQ-SEC-001 | 작성·수정자(suserId)는 요청에서 받지 않고 인증 주체로 설정한다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 변경 API(저장·삭제·코드 저장)는 관리 권한(COM_930502)으로 서버에서 제한하고, 미등록이던 code/*·ajaxString도 권한을 명시 등록한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 공용 조회 API는 업무 메뉴(현업 포함) 사용자도 호출할 수 있도록 메뉴 권한과 분리한 권한 정책으로 등록한다 | 8.1 공용 API 접근 | TC-SEC-003 | |
| REQ-SEC-004 | 주의사항 제목·내용은 모든 출력 경로에서 이스케이프한다(IncStrView 원문 출력 제거, ajax 문자열은 프론트에서 텍스트로 렌더링) | 8.2 XSS | TC-SEC-004 | |
| REQ-SEC-005 | 최신본만 수정·삭제 가능한 규칙을 화면이 아닌 서버에서 검증한다 | 8.1 | TC-SEC-005 | |
| REQ-NF-001 | 첨부 용량 제한과 화이트리스트 확장자 검사를 서버에서 적용하고 위반 시 오류를 반환한다 | 7.5 | TC-NF-001 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (공용 조회 계약)**: incView/popupView/ajaxString은 "업무 화면 공용"으로 설계되어 CPMS 밖(타 솔루션, 가이드를 따른 개발분)에서 쓰일 수 있음. 관리 메뉴 요구로 incView SQL·응답(예: 최신본 판정, `str` 출력 형식)을 바꾸면 보이지 않는 사용처가 깨짐 | 중 | 중 | 사용처 조사(REQ-WEB-002), 공용 API 계약 고정 | |
| RSK-002 | **공유로 인한 변경 영향 (addViewReference)**: `addViewReference`가 view·modify·regist·incView·popupView·ajaxString·ajaxView 모두에서 listCode를 실행해 `list`를 모델에 넣음. 관리 화면용으로 코드 목록을 바꾸면(조건 추가 등) 공용 조회 응답(`ajaxString`의 `list`)과 성능에 함께 영향. listCode의 `AND` 결함은 세션 VO에 srchUseAt이 남는 순간 모든 경로를 깨뜨림 | 중 | 하 | 공용 조회에서 코드 목록 제거, `<where>` 수정(REQ-DAT-005) | |
| RSK-003 | **공유로 인한 변경 영향 (SQL id 공유)**: `atpnCodeList`를 CommTag가 짧은 id로 호출. 다른 Mapper에 같은 id가 생기거나 이 id를 바꾸면 목록 콤보가 깨짐 | 하 | 하 | 코드 조회 API로 대체 | |
| RSK-004 | **공유로 인한 변경 영향 (권한)**: 공용 자원이 COM_930502 메뉴에만 등록되어 있어, 업무 화면에서 공용 팝업을 쓰기 시작하면 현업 사용자에게 거부될 수 있음. 반대로 권한을 넓히려 COM_930502 자원을 현업에 부여하면 관리 기능까지 열림 | 중 | 중 | 공용 조회 권한 분리(REQ-SEC-003) | |
| RSK-005 | 저장형 XSS: 필터 미적용 + IncStrView 원문 출력 + form 태그 이스케이프 불확실 | 상 | 중 | REQ-SEC-004 | |
| RSK-006 | 최신본 삭제 시 코드의 유효 문구가 사라져 공용 조회가 빈 값/NPE | 중 | 중 | REQ-DAT-006, REQ-WEB-004 | |
| RSK-007 | PL/SQL 익명 블록 + MERGE의 MyBatis·드라이버 호환(Boot 전환 후 실행 확인) | 중 | 하 | 통합 테스트, 필요 시 Service에서 2개 문으로 분리 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 공용 조회 API의 실제 사용처(타 솔루션 cwsol 등) 존재 여부와 URL 호환 필요성 | 공유 현황, 10 | 업무·타 솔루션 담당 | | 미결 | |
| 3 | 리소스 미등록 URL(code/*, ajaxString, 상속 ajax*) 인가 처리 방식 | 8.1 | 개발팀 (Rsc_pgm_request.md) | | 미결 | |
| 4 | Spring form 태그 defaultHtmlEscape 동작(내용 textarea 이스케이프 여부) 실측 | 8.2 | 개발팀 | | 미결 | |
| 5 | 최신본 삭제 정책(이전 버전 복원 / 삭제 금지) | 6.2, REQ-DAT-006 | 업무 담당 | | 미결 | |
| 6 | 이력 행 간 첨부(UNITY_ID) 공유 시 삭제 영향 실측 | 7.5 | 개발팀 | | 미결 | |
| 7 | paginator `sortString` 정렬 문자열 주입 가능성 | 6.2 | 개발팀 | | 미결 | |
| 8 | 개발가이드(DEV_010100) 화면을 TO-BE에 유지할지, `fncw_setStdAtpn` 깨진 샘플 버튼 처리 | 공유 현황 | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 22개) + 추가 URL 5개 | @RestController 관리 API + 공용 조회 API 1개 |
| JSP import 조각(IncView/IncStrView), 팝업(PopupView), ajaxString | React 공통 컴포넌트 + 단일 JSON API |
| @SessionAttributes 세션 VO | 경로 변수 + 요청 DTO |
| @CommandArray ArrayList<VO> | @RequestBody List<DTO> |
| PL/SQL 익명 블록(이력 종료 + MERGE) | 유지 또는 Service 2단계 처리 |
| `MAX+1` selectKey | 시퀀스/재시도 |
| commons-validator(JobAtpn.xml: jobAtpnCdId 필수, jobAtpnSj 필수·500byte, jobAtpnCn 4000byte) | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — JobAtpnController.java:L24~L25, JobAtpnMapper.java:L10
- [x] `${` — Mapper XML 없음
- [x] Oracle 종속 — PL/SQL BEGIN/END, MERGE, NVL, SYSDATE, TO_CHAR, TO_NUMBER, LPAD, 다중컬럼 IN
- [x] 뷰 반환 — tilessub 3종(List/View/Regist), tilespopup 2종(PopupView/CodeRegist), 일반 JSP 2종(IncView/IncStrView)
- [x] 결함성 소스: listCode·atpnCodeList `AND` 시작 동적 조건(XML:L160~L167,L203~L213)
- [x] 결함성 소스: incView 사용자 이력 조인 조건 누락(XML:L144~L145)
- [x] 결함성 소스: popupView 최신본 없음 시 NPE(JobAtpnController.java:L124)
- [x] 결함성 소스: GuideList.jsp 샘플 버튼이 정의 없는 `fncw_setStdAtpn` 호출(L419)
- [x] 결함성 소스: common.js `goJobAtpn` 호출처 없음(L1312)
- [x] 권한 등록 부자연: incView.do·popupView.do가 버튼유형 COM_020_006(삭제)로 등록(INSERT_COMSOL_MENU.sql:L556~L557)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 공용 조회 API 사용처 조사(타 솔루션 포함) 및 계약 확정
2. 이력 규칙·삭제 정책 확정, Mapper SQL 이관(결함 3건 수정)
3. 관리 API·코드 API 구현, 권한 등록(관리 권한 / 공용 조회 권한 분리)
4. XSS 출력 경로 정리, 첨부 제한 적용
5. COM_930502 화면 회귀 + 공용 컴포넌트 테스트
