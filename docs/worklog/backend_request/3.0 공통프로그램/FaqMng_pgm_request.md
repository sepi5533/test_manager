# FaqMng 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.60. `FaqMngController`(`/cobz/faqmng/*`)는 FAQ(TB_COBZ_FAQ)를 등록·조회·수정·삭제(논리 삭제)하는 관리 프로그램입니다. 관리부서 공통업무 메뉴 **FAQ 관리(COM_930402)** 가 진입·CRUD 전체를 쓰고, 현업 공통업무 메뉴 **FAQ(COM_940402)** 는 자체 Controller(`FaqUsrController`, `/cobz/faqusr/*`)로 목록을 보여 주면서 **메뉴-자원 매핑에서 이 프로그램의 상세조회 자원(`COM_930402_03` = `/cobz/faqmng/view.do`)을 함께 연결**합니다. 그래서 매핑서에서 2개 메뉴 공유로 분류됩니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_930402 | 공통업무 > 공지사항 관리 > FAQ 관리 | 관리부서 CPW (COM_005_002) | 진입(목록) + 상세·등록·수정·삭제 화면 | `/cobz/faqmng/list.do`(메뉴 진입), `search.do`, `view.do`, `regist.do`, `modify.do`, `insert.do`, `update.do`, `delete.do` | cobz/faq/FaqMngList.jsp:L29,L35,L85 / FaqMngView.jsp:L56~L59 / FaqMngRegist.jsp:L53,L55,L69~L72 |
| COM_940402 | 공통업무 > FAQ > FAQ | 현업 CPS (COM_005_003) | 권한 자원 공유(호출 화면 없음). 현업 화면은 `/cobz/faqusr/*`가 같은 Service·Mapper·VO로 처리 | 화면에서 `/cobz/faqmng/*` 호출 **없음**. 메뉴 진입은 `/cobz/faqusr/list.do`, 검색 `/cobz/faqusr/search.do` | cobz/faq/FaqUsrList.jsp:L28 (faqmng URL 미사용 — `grep "/cobz/faqmng"` 결과는 FaqMng*.jsp 3개뿐) |

출처: 메뉴 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L102,L119,L121(COM_930402),L144,L161,L163(COM_940402). 자원 L524~L531(COM_930402_01~08), L599~L601(COM_940402_01~03). 메뉴-자원 L930~L937, **L1039~L1041(COM_940402에 COM_940402_01·02와 `COM_930402_03` 연결)**. (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

**공유 지점 상세 (메뉴-자원 매핑 L1041)**

| 항목 | 내용 | 출처 |
|---|---|---|
| 등록된 현업 FAQ 자원 | COM_940402_01 `/cobz/faqusr/list.do`(조회), _02 `/cobz/faqusr/search.do`(조회), _03 `/cobz/faqusr/view.do`(상세조회) | INSERT_COMSOL_MENU.sql:L599~L601 |
| COM_940402 메뉴에 실제 연결된 자원 | _01, _02, **COM_930402_03(`/cobz/faqmng/view.do`)**. 자기 자원 COM_940402_03(`/cobz/faqusr/view.do`)은 어느 메뉴에도 연결되지 않음 | L1039~L1041 |
| 결과 1: URL 권한 | ROLE_STOPRT(현업, 전 사용자 기본 권한)·ROLE_MANAGE가 COM_940402 메뉴를 통해 `/cobz/faqmng/view.do` 접근 권한을 얻음 | L1046~L1048, L1059~L1063; spring/context-security.xml:L64~L67,L113~L132 |
| 결과 2: 화면 버튼 유지 | 버튼 제거 로직(IncBtn)은 "선택 메뉴에 부여된 버튼 유형(BTN_TY_CD_ID)"에 없는 클래스를 지움. COM_930402_03의 유형이 COM_020_002(상세조회 = `btn_view`)이므로 COM_940402 화면 목록 행(`<tr class="btn_view">`)의 클릭(내용 펼치기)이 살아 있음. 이 연결을 지우면 현업 FAQ 목록의 행 클릭이 제거됨 | cocm/layout/IncMenuMapper.xml:L5~L28; cocm/layout/IncBtn.jsp:L6~L12; INSERT_COMSOL_CODE.sql:L176; FaqUsrList.jsp:L52 |
| 판단 | 매핑 의도는 COM_940402_03(`/cobz/faqusr/view.do`)이었을 가능성이 큼(오기 의심, 확인 필요). 어느 쪽이든 버튼 유형은 같아서 화면 동작은 같고, URL 권한 범위만 다름 | — |

**Service·Mapper·VO 공유 (Controller 밖 사용처)** — `FaqUsrController`가 같은 `FaqMngService`·`FaqMngVO`·`FaqMngMapper.xml`을 씁니다. 다른 패키지에서 FaqMng*·TB_COBZ_FAQ를 참조하는 곳은 없습니다(전수 grep).

| 사용 Controller | 메뉴 | 사용 메서드 | 출처 |
|---|---|---|---|
| FaqUsrController(상속) list/search | COM_940402 | FaqMngService.list(vo, PageBounds) → SQL `list` | cobz/faq/FaqUsrController.java:L21~L24; GenericController.java:L143~L164 |
| FaqUsrController.popupView | (호출 화면 없음) | FaqMngService.view → SQL `view` | FaqUsrController.java:L36~L50; FaqUsrList.jsp:L105~L109 (`fn_popupView` 정의만 있고 호출 없음) |

### 메뉴별 동작 분기

서버(Controller·Service·SQL)에는 메뉴·부서에 따른 분기가 **없습니다**. 두 메뉴의 차이는 Controller(URL 기본경로)와 JSP, 그리고 메뉴-자원 매핑(버튼 제거)에서 생깁니다.

| 분기 지점 | COM_930402 (FAQ 관리, 관리부서) | COM_940402 (FAQ, 현업) | 출처 |
|---|---|---|---|
| 진입 URL | `/cobz/faqmng/list.do` | `/cobz/faqusr/list.do` | INSERT_COMSOL_MENU.sql:L524,L599 (MAIN_AT=Y: L930,L1039) |
| 목록 SQL | `list` (PageBounds 페이징) | 같은 `list` | FaqMngMapper.xml:L5~L37 |
| 상세 | `view.do` 별도 화면(FaqMngView) | 목록 행 클릭 시 숨겨 둔 행을 펼침(서버 호출 없음). 내용은 목록 SQL의 FAQ_CN, 첨부는 행마다 `/file/fileList.do` import | FaqMngList.jsp:L83~L86 / FaqUsrList.jsp:L63~L78,L92~L102 |
| 등록·수정·삭제 버튼 | 있음(권한 있는 버튼만 IncBtn이 남김) | 없음(JSP에 버튼 자체가 없음) | FaqMngView.jsp:L57~L59 / FaqUsrList.jsp 전체 |
| 행 클릭 유지 조건 | COM_930402_03(상세조회 유형) 부여 | **COM_930402_03 공유 연결**로 상세조회 유형 부여 | IncMenuMapper.xml:L5~L28; L1041 |
| 검색 조건 | 유형(COM_060), 제목/내용 | 동일 | FaqMngList.jsp:L14~L27 / FaqUsrList.jsp:L13~L26 |

### 교차 참조

- 같은 공통업무 공지사항 묶음의 **Ntice**(No.62, `/cobz/ntice/*`, COM_930401·COM_940401)와 구조가 비슷합니다(관리=정식 Controller, 현업=별도 URL). → [Ntice_pgm_request.md](Ntice_pgm_request.md)
- 리소스 권한 미등록 URL 처리 방식: Rsc_pgm_request.md(No.67)가 아직 없어 **확인 필요**로 둡니다. → Rsc_pgm_request.md(작성 예정)
- `/cobz/faqusr/*`(FaqUsrController)는 매핑서상 별도 프로그램이 아니라 이 문서에서 의존 관계로만 다룹니다. TO-BE에서는 같은 FAQ 조회 API로 합치는 것을 권고합니다(7.1).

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
| 대상 시스템 | 다수 화면 공유 프로그램 — FaqMngController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | FaqMng JSP 3개(List/View/Regist)와 FaqUsr JSP 2개(List/PopupView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | FaqMngController(26줄), FaqMngService(6줄), FaqMngServiceImpl(14줄), FaqMngMapper(8줄), FaqMngVO(100줄), cobz/faq/FaqMngMapper.xml(89줄, SQL 5개), 검증 규칙 validator/cobz/faq/FaqMng.xml(30줄) |
| 제외 범위 | FaqUsrController(57줄, 의존 관계만 기술), GenericController/GenericServiceImpl, 첨부파일 공통(FileController/FileService), 메뉴·권한 공통(Rsc 문서) |
| 전환 원칙 | FAQ CRUD 로직 유지, 상속으로 생긴 미사용 URL 제거, 관리(쓰기)와 조회(현업 공통)를 API 권한으로 분리 |
| 전제 조건 | DB 스키마(TB_COBZ_FAQ) 변경 없음 |
| 제약 사항 | 조회 API는 관리·현업 두 메뉴가 같은 계약으로 사용 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| TB_COBZ_FAQ | FAQ 테이블. PK FAQ_ID(VARCHAR2(30)), FAQ_SJ(500), FAQ_CN(4000), FAQ_TY_CD_ID, UNITY_ID(첨부), DEL_AT(논리 삭제) (DATABASE/COMSOL/10.CREATE_ORACLE/CREATE_TB_COSOL.sql:L2222~L2247) |
| COM_060 | FAQ 유형 공통코드 그룹 (FaqMngRegist.jsp:L31) |
| COM_005_002 / COM_005_003 | 메뉴 유형: 관리부서 / 현업(집행부서) 메뉴 (INSERT_COMSOL_MENU.sql:L102,L144) |
| IncBtn | 레이아웃이 선택 메뉴의 권한 없는 버튼 클래스(btn_regist 등)를 화면에서 지우는 공통 include (layout.xml:L9; IncBtn.jsp) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | GenericController 경유(이 Controller는 javax import 없음), FaqUsrController.java:L3 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3(tilessub, tilespopup) | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=FaqMngVO.class)`를 FaqMngController와 FaqUsrController가 **둘 다** 선언합니다(같은 세션 속성명 `faqMngVO`). 출처: FaqMngController.java:L13; FaqUsrController.java:L22

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.faq (이 문서 범위) | FAQ 관리 | 5 (FaqMng*) | |
| com.tyli.cpms.cobz.faq.FaqUsrController (의존) | 현업 FAQ 조회 | 1 | FaqMngService 공유 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 (오버라이드 0) | 화면 호출 8 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 5 | select 2, insert 1(selectKey), update 2(update, delete=논리 삭제) |
| JSP 수 | 3 (FaqMng) + 2 (FaqUsr, 의존) | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap(list resultType) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | FaqMngMapper.java:L5,L7; XML:L5 |
| 2 | egovframework.rte.fdl.cmmn | 미확인 | GenericServiceImpl → EgovAbstractServiceImpl | 일반 @Service | - | 대체 | GenericServiceImpl.java:L21,L27 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | 목록 페이징·정렬(PageBounds, Order.formString) | MyBatis 페이징 직접 구현 또는 PageHelper | - | 대체 | GenericController.java:L775~L806 |
| 4 | commons-validator | 미확인 | 서버·클라이언트 검증(FaqMng.xml) | Bean Validation | Boot 관리 | 대체 | validator/cobz/faq/FaqMng.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 라이브러리, 정렬 문자열을 SQL에 붙임(6.2) | 자체 페이징 DTO + 정렬 화이트리스트 | GenericController.java:L805 |
| commons-fileupload(CommonsMultipartResolver) | 미확인 | Jakarta 미지원, 업로드 크기 제한 미설정 | StandardServletMultipartResolver | spring/context-common.xml:L70~L74 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | **주석 처리되어 동작하지 않음**(`<!-- <filter> ... -->`). 공통 기준선의 "L51 HTMLTagFilter"는 주석 안의 선언 | 출력 이스케이프(React 기본) + 입력 검증 | WebContent/WEB-INF/web.xml:L42~L58 |
| Filter | encodingFilter | CharacterEncodingFilter | utf-8, *.do | server.servlet.encoding | web.xml:L30~L40 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가(TB_COSY_RSC, regex) | SecurityFilterChain | web.xml:L101; context-security.xml:L93 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | insert/update/delete(첨부 + SQL) 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | FaqMngMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | FaqMng.xml 규칙 | Bean Validation | 대체 | 공통 기준선 |
| context-common.xml | CommonsMultipartResolver (`maxUploadSize` 주석 처리) | 첨부 업로드 | spring.servlet.multipart.max-file-size 지정 | 변경 | context-common.xml:L70~L74 |
| context-security.xml | secured-object-config sqlRolesAndUrl, requestMatcherType=regex | 자원-권한 매핑 | DB 기반 AuthorizationManager | 변경 | context-security.xml:L93,L106~L134 |
| layout.xml (Tiles) | `tilessub/**`, incBtn | 화면 레이아웃·버튼 제거 | 제거 (프론트 권한 표시는 API로 제공) | 제거 | WebContent/WEB-INF/config/tiles/layout.xml:L9 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| egovProps/globals.properties | Globals.FileCheckTy | B | 첨부 확장자 검사 방식(블랙리스트) | app.file.check-type | src/main/resources/egovProps/globals.properties:L135 |
| egovProps/globals.properties | Globals.FileBlackList | exe, com, bat, dll, cpl, jsp, jspx, jspf, php, asp, dhtml, html, htm, js, sh, xml, xhtml, cgi, java, ini, css | 첨부 제한 확장자 | app.file.deny-extensions (화이트리스트 전환 권고) | L139 |
| egovProps/globals.properties | Globals.FileWhiteList | txt, jpg, gif, mp3, hwp, doc, pdf, zip | (B 모드에서는 미사용) | - | L137 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(4-인자 생성자, 오버라이드 없음) | FaqMngController.java:L14,L16 | URL 24개 자동 생성, 뷰 `tilessub/cobz/faq/FaqMng{List,View,Regist}` | 상속 제거, FAQ API 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속(오버라이드 없음) | FaqMngServiceImpl.java:L8,L11 | list/view/insert/update/delete 공통 처리(첨부·결재 호출 포함) | @Service 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | FaqMngMapper.java:L5,L7 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | XML:L5 (list resultType) | 목록 | DTO | 하 |
| EgovMessageSource | 상속 주입 | GenericController 저장·삭제 메시지 | 결과 메시지 | MessageSource 또는 프론트 i18n | 하 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129 | 등록·수정자 ID(suserId) | 인증 주체 주입 | 중 |
| beanValidator(commons-validator) | 상속 사용 | GenericController.java:L997~L1012 | insert/update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | FAQ 첨부(UNITY_ID), 개수·크기 제한 없음(`pfileMaxNum=0`, `pfileMaxSize=""`) | 업로드 API | FaqMngRegist.jsp:L40~L45; GenericServiceImpl.java:L111~L113,L124~L126,L143 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함** (`sanctnVriablNm` 파라미터 없음 → getSanctnId·comSanctn 무동작, 확인 필요) | 결재 호출 제거 | GenericServiceImpl.java:L113,L117,L126,L130,L144 |
| 버튼 권한 표시(IncBtn) | com.tyli.cpms.cocm.layout | Y | 선택 메뉴의 권한 없는 버튼 제거 | 권한 정보 API + 프론트 표시 | IncMenuController.java:L55; IncMenuMapper.xml:L5~L28 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| Controller 구성 | FaqMng·FaqUsr 2개 유지 / FAQ 리소스 1개로 통합 | 통합 권고: 조회 API(GET)는 메뉴 공통, 쓰기 API(POST/PUT/DELETE)는 관리 권한 | 두 Controller가 같은 Service·SQL 사용 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cobz/faq/FaqMngMapper.xml | MyBatis 3 | FaqMngMapper (GenericMapper 상속, 추가 메서드 없음) | 5 | NVL, SYSDATE, TO_CHAR, TO_NUMBER, `||` 연결 LIKE | 채번 개선 후 유지 | 하 | src/main/resources/sqlmap/mappers/oracle/cobz/faq/FaqMngMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COBZ_FAQ ⟕ TB_COSY_PSN_USER(수정자명) ⟕ TB_COSY_CODE(유형명) | `DEL_AT='N'`, srchTy `sj`/`cn` → `UPPER(..) LIKE '%'||UPPER(#{srchWrd})||'%'`, 유형 조건, `ORDER BY RGS_DT DESC, FAQ_ID ASC`. 첨부 존재 여부 스칼라 서브쿼리(FILE_YN). FAQ_CN(4000) 전체를 목록에 포함 | `||` | list/search.do(관리), faqusr list/search.do(현업), (상속) listAll/ajaxList/ajaxListAll/exceldownJsp | XML:L5~L37 |
| view | select (FaqMngVO) | 위와 동일 | `FAQ_ID = #{faqId}`. **DEL_AT 조건 없음** → 삭제된 FAQ도 조회 | - | view.do, modify.do, faqusr popupView.do, (상속) ajaxView | XML:L39~L59 |
| insert | insert | TB_COBZ_FAQ | selectKey `TO_CHAR(NVL(MAX(TO_NUMBER(FAQ_ID)),0)+1)` 채번, DEL_AT=`#{delAt}`(VO 기본값 'N'), RGS/UPD_USER_ID=`#{suserId}` | NVL, TO_NUMBER, TO_CHAR, SYSDATE | insert.do, (상속) ajaxInsert | XML:L61~L70 |
| update | update | TB_COBZ_FAQ | 제목·유형·내용·UNITY_ID + **`DEL_AT = #{delAt}`** + UPD_USER_ID=`#{suserId}`. 요청에 delAt을 넣으면 삭제·복구 가능, 미전송 시 기본값 'N'으로 덮어써 삭제된 글이 복구됨 | SYSDATE | update.do, (상속) ajaxUpdate | XML:L72~L82 |
| delete | update(논리 삭제) | TB_COBZ_FAQ | `DEL_AT='Y'`, 작성자 조건 없음, UPD_DT·UPD_USER_ID 미갱신(삭제자 기록 없음) | - | delete.do, (상속) ajaxDelete | XML:L84~L88 |

**${} 사용 위치 (SQL Injection 위험)**: Mapper XML에는 **없음** (전수 검색). 다만 목록 정렬은 paginator `Order.formString(sortString)`으로 만들어지며(GenericController.java:L805), 화면 헤더의 `orderNm`(FAQ_TY_CD_ID, FAQ_SJ, UPD_DT_STR, UPD_USER_NM) 값이 요청 파라미터로 전달됩니다(FaqMngList.jsp:L52~L55; js/common.js:L62~L76). paginator가 정렬 문자열을 SQL에 그대로 붙이는지와 검증 여부는 **확인 필요**(동적 SQL 주입 가능 지점).

**결함 의심**: 헤더 `orderNm="UPD_DT_STR"` 컬럼이 `list` SELECT에 없습니다(UPD_DT만 있음). 등록일 헤더로 정렬하면 ORA-00904가 나고, 예외를 삼켜 빈 목록이 표시될 것으로 보입니다(확인 필요). 관리·현업 두 목록 모두 해당(FaqMngList.jsp:L54, FaqUsrList.jsp:L46; GenericController.java:L157~L161).

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | FaqMngServiceImpl(상속 메서드 전체) | @Transactional | GenericServiceImpl.java:L26 |
| insert/update 처리 단위 | 첨부 저장(comFile "S") → 결재 ID(무동작) → SQL → 결재(무동작) | 한 트랜잭션. 파일 시스템 저장은 롤백되지 않음 | 첨부 저장 + SQL, 실패 시 파일 정리 | GenericServiceImpl.java:L110~L133 |
| delete 처리 단위 | 첨부 삭제(comFile "D") → 결재(무동작) → 논리 삭제 SQL | 한 트랜잭션 | 아래 7.5 참고 | GenericServiceImpl.java:L142~L146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| FAQ_ID | selectKey BEFORE `MAX(TO_NUMBER(FAQ_ID))+1` (테이블 전체). 동시 등록 시 PK 위반. FAQ_ID에 숫자가 아닌 값이 있으면 TO_NUMBER 오류 | TB_COBZ_FAQ | DB 시퀀스 또는 채번 서비스, 생성 키 반환 (XML:L62~L64) |
| 첨부 UNITY_ID | comFile에서 unityIdService.getNextStringId() 암호화 값 | 첨부 공통 | 첨부 공통 문서 기준 (cocm/file/FileServiceImpl.java:L80~L82) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 4-인자 생성자 `super(FaqMngVO.class, FaqMngService.class, "/cobz/faq", "FaqMng")` → `filePath=tilessub/cobz/faq`, `fileSuffix=FaqMng`, `urlBase=/cobz/faqmng` (FaqMngController.java:L16; GenericController.java:L84~L91,L836~L854,L889~L915). 권한 등록 열은 TB_COSY_RSC 자원 ID(INSERT_COMSOL_MENU.sql:L524~L531, 메뉴 연결 L930~L937, L1041).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| FaqMngController(상속) | /cobz/faqmng/list.do | GET(메뉴)/POST | String(뷰) | tilessub/cobz/faq/FaqMngList (검색조건 초기화 후 페이징 목록) | COM_930402 진입, 등록·수정 화면 "목록" | COM_930402_01 | GET /api/faqs?type=&srchTy=&srchWrd=&page= (메뉴 공통) | 변경 | GenericController.java:L143~L164; FaqMngRegist.jsp:L53 |
| FaqMngController(상속) | /cobz/faqmng/search.do | POST(goAction) | String(뷰) | 같은 목록(검색조건 유지) | COM_930402 검색, 상세 "목록"(goSrchList) | COM_930402_02 | 위와 동일 | 변경 | FaqMngList.jsp:L29; FaqMngView.jsp:L56 |
| FaqMngController(상속) | /cobz/faqmng/view.do | POST(goAction)/redirect | String(뷰) | tilessub/cobz/faq/FaqMngView | COM_930402 행 클릭, insert/update 후 redirect | COM_930402_03 (**COM_940402에도 연결**) | GET /api/faqs/{faqId} (메뉴 공통) | 변경 | FaqMngList.jsp:L83~L86; GenericController.java:L203~L218 |
| FaqMngController(상속) | /cobz/faqmng/regist.do | POST(goAction) | String(뷰) | tilessub/cobz/faq/FaqMngRegist (빈 VO) | 목록·상세 "등록" | COM_930402_04 | 화면 전용 → API 불필요 | 제거 | FaqMngList.jsp:L35; FaqMngView.jsp:L57 |
| FaqMngController(상속) | /cobz/faqmng/modify.do | POST(goAction) | String(뷰) | 조회 후 FaqMngRegist | 상세 "수정" | COM_930402_05 | 화면 전용 → 상세 API 재사용 | 제거 | FaqMngView.jsp:L58; GenericController.java:L246~L261 |
| FaqMngController(상속) | /cobz/faqmng/insert.do | POST(multipart) | ModelAndView(RedirectView) | `/cobz/faqmng/view.do`+선택메뉴 파라미터 redirect + Flash(resultCd, message). 검증 실패 시 Regist 뷰 | 등록 "저장" | COM_930402_06 | POST /api/admin/faqs (multipart 또는 첨부 ID) → 생성 faqId 반환 | 변경 | FaqMngRegist.jsp:L63~L73; GenericController.java:L308~L332 |
| FaqMngController(상속) | /cobz/faqmng/update.do | POST(multipart) | ModelAndView(RedirectView) | view.do redirect + Flash | 수정 "저장" | COM_930402_07 | PUT /api/admin/faqs/{faqId} | 변경 | FaqMngRegist.jsp:L70; GenericController.java:L343~L367 |
| FaqMngController(상속) | /cobz/faqmng/delete.do | POST(goDelete: confirm 후 goAction) | ModelAndView(RedirectView) | `/cobz/faqmng/list.do` redirect + Flash | 상세·수정 "삭제" | COM_930402_08 | DELETE /api/admin/faqs/{faqId} (논리 삭제) | 변경 | FaqMngView.jsp:L59; FaqMngRegist.jsp:L55; Common.jsp:L81~L85; GenericController.java:L407~L424 |

참고(의존 Controller, 이 문서 범위 밖): FaqUsrController `/cobz/faqusr/list.do`·`search.do`(COM_940402_01·02, 화면 사용), `/cobz/faqusr/view.do`(COM_940402_03, 메뉴 미연결·화면 미사용), `/cobz/faqusr/popupView.do`(자원 미등록·화면 미사용). TO-BE에서는 `GET /api/faqs`, `GET /api/faqs/{faqId}`로 통합합니다.

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cobz/faqmng/listAll.do, searchAll.do | 동작(전체 목록, 같은 List 뷰) | 미등록 | 제거 | GenericController.java:L174 |
| /cobz/faqmng/save.do, ajaxSave.do | 실패(`save` SQL 없음). 첨부는 먼저 저장될 수 있음 | 미등록 | 제거 | L273, L537 |
| /cobz/faqmng/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` SQL 없음) | 미등록 | 제거 | L378, L642 |
| /cobz/faqmng/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /cobz/faqmng/ajaxList.do, ajaxListAll.do, ajaxView.do | 동작(JSON, 삭제 글도 ajaxView로 조회) | 미등록 | 조회 API로 통합 | L472, L494, L515 |
| /cobz/faqmng/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | **동작**(insert/update/delete와 같은 쓰기, JSON) | **미등록** — 미등록 URL 접근 허용 여부에 따라 권한 우회 가능(8장, 확인 필요) | 제거 | L572, L607, L669 |
| /cobz/faqmng/exceldown.do | 빈 응답 | 미등록 | 제거 | L697~L701 |
| /cobz/faqmng/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·`cobz/faq/FaqMngExcel` JSP 없음) | 미등록 | 제거 | L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/faqmng/{동작}.do, /cobz/faqusr/{동작}.do | 조회 `/api/faqs[/{faqId}]`(공통), 쓰기 `/api/admin/faqs[/{faqId}]`(관리) |
| 요청 파라미터 | @ModelAttribute VO + multipart | JSON DTO (faqSj, faqTyCdId, faqCn, unityId). delAt·suserId는 받지 않음 |
| 응답 형식 | JSP + Flash, `alert("${message}")` | { code, message, data } |
| 오류 응답 | 목록·상세 예외 삼킴(빈 화면) | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit 기본 20) | page, size, total |
| 정렬 | 화면 orderNm 문자열 그대로 | 허용 컬럼 화이트리스트 |
| 날짜 형식 | UPD_DT를 'yyyy-MM-dd'로 parse/format | ISO-8601 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`(RGS/UPD_USER_ID), `delAt`(DEL_AT), `unityId`가 요청값으로 바인딩 | 이 Controller 전체(FaqUsr도 동일) | 요청 DTO에서 제외 | FaqMngController.java:L19~L24 |
| @SessionAttributes(types=FaqMngVO) | 세션 | modify.do가 세션에 VO 저장 → update.do가 세션 VO에 바인딩. FaqUsrController도 같은 이름(`faqMngVO`)을 세션 속성으로 써서 두 화면의 검색조건·VO가 섞일 수 있음(확인 필요) | 두 Controller | 제거, 키는 경로 변수 | FaqMngController.java:L13; FaqUsrController.java:L22 |
| CustomInterceptor / IncBtn | Interceptor / 레이아웃 | 선택 메뉴 기록, 권한 없는 버튼 클래스 제거(화면 제어) | 전체 | 서버 권한 + 프론트 표시 | dispatcher-servlet.xml:L40; IncBtn.jsp |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| list/view/modify: 예외 로그 후 삼킴 → 빈 목록·빈 화면 | GenericController.java:L157~L161,L212~L216,L255~L259 | 오류 응답 |
| insert/update/delete: 예외 메시지를 Flash로 → 상세·목록에서 `alert("${message}")` (메시지 이스케이프 없음) | GenericController.java:L320~L331; cocm/com/Common.jsp:L91~L94 | 오류 바디, 프론트 이스케이프 |
| 검증 실패: Regist 뷰 반환 + `<br/>` 연결 메시지 | GenericController.java:L313~L318,L944~L962 | 422 + 필드 오류 목록 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| FAQ 첨부 업로드 | 등록·수정 화면 `/file/fileUpload.do` import(`pfileMaxNum=0`, `pfileMaxSize=""`, `pfileAllowExtsn=""`) → insert/update 시 comFile("S") → FileUtil.getFileInfoList | **용량 제한 없음**(multipart `maxUploadSize` 주석, 화면 파라미터도 빈 값). 확장자: FileCheckTy=B 블랙리스트를 서버 FileUtil.fileLmttCheck가 검사하지만 **차단된 파일은 오류 없이 건너뜀**(`continue`), MIME 검사(`mimetypeAllowCheck`)는 항상 true | 크기·개수·확장자 화이트리스트를 서버에서 검증하고 거부 시 오류 반환 (FaqMngRegist.jsp:L40~L45; context-common.xml:L70~L74; globals.properties:L135~L141; cosy/util/FileUtil.java:L199~L201,L585~L700) |
| 첨부 조회 | 상세 `/file/fileList.do` import(관리), 현업 목록 행마다 import | - | 파일 목록 API (FaqMngView.jsp:L44~L47; FaqUsrList.jsp:L67~L69) |
| 첨부 삭제(FAQ 삭제 시) | 상세·수정 화면 form1 안의 fileList/fileUpload include가 hidden `fileVriablNm=unityId`를 출력 → delete.do에서 comFile("D")가 첨부 삭제 실행. FAQ 본문은 **논리 삭제(DEL_AT='Y')인데 첨부는 삭제** 처리(물리 삭제 여부는 `fileNoDelAt` 미전송 시 deleteFile 동작에 따름, 확인 필요) | - | 논리 삭제 정책에 맞춰 첨부 보존 또는 함께 논리 삭제 (cocm/file/FileList.jsp:L7~L8; FileUpload.jsp:L5; FileServiceImpl.java:L104~L109) |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 조회 API 공용 | 관리·현업 React 화면이 같은 `GET /api/faqs` 계약 사용 |
| 인증 | 등록·수정자는 서버 인증 주체에서 결정 |
| CSRF | 쓰기 API에 토큰 적용 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | 세션 + egov-security, 모든 재직 사용자에게 ROLE_STOPRT(현업) 기본 부여 | Spring Security | context-security.xml:L64~L67 |
| URL 권한 등록(관리) | COM_930402에 list/search/view/regist/modify/insert/update/delete 8개 등록. 메뉴 유형 COM_005_002라 **ROLE_ADMIN·ROLE_MANAGE만** 부여 | 쓰기 API는 관리 권한 | INSERT_COMSOL_MENU.sql:L524~L531,L930~L937,L1046~L1047,L1059~L1061 |
| URL 권한 등록(현업) | COM_940402(COM_005_003)는 ROLE_ADMIN·ROLE_MANAGE·ROLE_STOPRT 모두 부여. 연결 자원: faqusr list/search + **faqmng view.do** | 조회 API는 인증 사용자 공통 | L1039~L1041,L1046~L1048,L1059~L1063 |
| 현업 사용자의 faqmng 쓰기 URL 접근 | regist/modify/insert/update/delete.do는 COM_930402 자원이라 ROLE_STOPRT에 매핑 없음 → 등록 URL 기준으로는 차단될 것으로 보임. 단 regex 매처(`RSC_PTTRN||'.*'` 행에 `'ROLE_'` 권한을 붙인 1번째 UNION)와 쿼리스트링 포함 URL 매칭 결과는 Rsc 문서에서 확정 필요(**확인 필요**) | 서버 권한 명시 | context-security.xml:L93,L106~L134 |
| 미등록 상속 URL | ajaxInsert/ajaxUpdate/ajaxDelete/ajaxView/ajaxList/listAll 등은 TB_COSY_RSC에 없음. 미등록 URL을 허용하는지 거부하는지는 Rsc_pgm_request.md 미작성으로 **확인 필요**. 허용이면 **현업 사용자가 ajaxInsert.do·ajaxUpdate.do·ajaxDelete.do로 FAQ를 쓰기·삭제 가능** | 미사용 URL 제거, 기본 거부 | 7.1(B) |
| 화면 버튼 제어 | IncBtn이 선택 메뉴에 없는 버튼 유형 클래스(btn_regist/btn_modify/btn_delete/btn_save)를 화면에서 제거. 서버 검증 아님 | 서버 권한으로 대체 | IncBtn.jsp:L6~L12; IncMenuMapper.xml:L5~L28; INSERT_COMSOL_CODE.sql:L175~L183 |
| 작성자 외 수정·삭제 | update/delete SQL에 작성자·부서 조건 없음. Controller·Service에도 검증 없음. 관리 권한이 있으면 누구 글이든 수정·삭제(관리 메뉴 성격상 의도일 수 있음) | 정책 확정(관리부서 공동 관리 / 작성자) | XML:L72~L88 |
| 작성자 위조 | DISALLOWED_FIELDS 빈 배열 → `suserId`를 요청에 넣으면 RGS_USER_ID·UPD_USER_ID 위조 | 서버 주입 | FaqMngController.java:L19~L24; XML:L68,L80 |
| 삭제 상태 조작 | update.do에 `delAt` 바인딩 → 삭제·복구를 update로 수행 가능. 수정 폼에 delAt hidden이 없어 기본값 'N'이 들어가므로 정상 수정도 DEL_AT을 'N'으로 덮어씀 | DTO에서 제외 | XML:L78; FaqMngVO.java:L22 |
| 삭제 글 조회 | view SQL에 DEL_AT 조건 없음 → faqId만 알면 삭제된 FAQ 상세 조회(현업은 COM_940402 경유 권한으로 faqmng/view.do 접근 가능) | 조회 시 DEL_AT='N' 조건 | XML:L58 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper XML `${}` 없음. **정렬 문자열(paginator Order.formString) 주입 가능성 확인 필요**(6.2)
- [ ] **XSS — 서버 필터 없음**: HTMLTagFilter가 web.xml에서 주석 처리(web.xml:L42~L58)되어 입력값이 그대로 DB에 저장됩니다. FAQ 내용은 에디터가 아닌 **일반 textarea**(HTML 저장 의도 없음)입니다(FaqMngRegist.jsp:L35).
- [x] XSS — 출력 이스케이프(현행 JSP): 제목·유형명·수정자명은 `<c:out>`(FaqMngList.jsp:L62~L68, FaqMngView.jsp:L25~L33, FaqUsrList.jsp:L53~L60, FaqUsrPopupView.jsp:L18~L22), 내용은 `<form:textarea>`(기본 HTML 이스케이프)·`<textarea><c:out/></textarea>`(FaqMngView.jsp:L37, FaqUsrList.jsp:L76, FaqUsrPopupView.jsp:L26), 검색 유형은 `fn:escapeXml`. 현재 화면 출력 경로는 이스케이프됨
- [ ] XSS — 잔여 위험: ① Flash 메시지 `alert("${message}")`가 이스케이프 없이 JS 문자열에 들어감(예외 메시지 포함 가능, cocm/com/Common.jsp:L91~L94) ② 행 onclick의 `fn_view('${fn:escapeXml(r.faqId)}')`는 HTML 이스케이프만 적용(FAQ_ID가 서버 채번 숫자라 실위험 낮음, FaqMngList.jsp:L60) ③ ajaxList/ajaxView JSON은 원문 그대로 반환 → TO-BE React에서 `dangerouslySetInnerHTML` 사용 금지, 텍스트 렌더링 원칙
- [ ] 첨부: 용량 무제한, 블랙리스트 방식(html/htm/js는 차단, svg·hta 등은 미차단), 차단 파일을 조용히 건너뛰어 사용자에게 알리지 않음, MIME 검사 무효
- [ ] 조회수: FAQ 테이블에 조회수 컬럼·증가 SQL 없음 → 해당 없음 (CREATE_TB_COSOL.sql:L2222~L2233)
- [ ] 바인딩 위조: suserId·delAt·unityId (8.1)
- [ ] CSRF: insert/update/delete 토큰 없음
- [ ] 권한 우회: 미등록 ajax 쓰기 URL(7.1 B), 버튼 제거만으로 기능 제한

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음**. GenericServiceImpl이 sanctnService를 부르지만 화면에 결재선 include·`sanctnVriablNm`이 없어 무동작(확인 필요) | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L146 |
| 알림·메일 | - | - | - | 없음 | - | 해당 없음 | 소스 확인 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 감사 로그 | 삭제 SQL이 UPD_USER_ID·UPD_DT를 갱신하지 않아 누가 삭제했는지 남지 않음 (XML:L84~L88) | 삭제자·삭제일 기록 |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 동시성 | FAQ 동시 등록 시 PK 위반 없이 저장 | 동시 5건 성공 | 동시성 테스트 |
| NF-002 | 성능 | FAQ 목록 조회(FAQ_CN 4000byte 포함, 20건) | 평균 300ms 이내 | API 테스트 |
| NF-003 | 보안 | 첨부 최대 크기·허용 확장자 서버 검증 | 정책값 초과 시 거부 | 업로드 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정·논리 삭제, 첨부 저장, 채번 | 분기 100% |
| SQL 결과 비교 | list(검색 조합)/view AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | COM_930402: 목록→상세→수정→삭제 / COM_940402: 목록 검색→행 펼침(내용·첨부) | 시나리오 통과 |
| 보안 | 현업 계정으로 쓰기 API 호출, suserId·delAt 위조, 정렬 파라미터 주입, 첨부 확장자·용량 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 FAQ 목록·상세(공통), 등록·수정·삭제(관리) API를 명시 작성한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·commons-validator 의존을 제거한다(Bean Validation: 제목 필수·500byte, 유형 필수, 내용 필수·4000byte) | 5.1, 3.1 | TC-EGV-002 | |
| REQ-EGV-003 | 불필요한 결재 호출(getSanctnId/comSanctn)을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | FaqMngMapper.xml SQL 5개를 이관하고 list·view 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | FAQ_ID 채번을 시퀀스 등 동시성 안전 방식으로 바꾸고 생성 키를 반환한다 | 6.4, NF-001 | TC-DAT-002 | |
| REQ-DAT-003 | update SQL에서 DEL_AT 갱신을 제거하고, 삭제 시 UPD_USER_ID·UPD_DT(삭제자)를 기록한다 | 6.2, 11 | TC-DAT-003 | |
| REQ-DAT-004 | 상세 조회는 DEL_AT='N'인 건만 반환한다 | 6.2 view, 8.1 | TC-DAT-004 | |
| REQ-DAT-005 | 목록 정렬은 허용 컬럼 화이트리스트로만 받고, 없는 컬럼(UPD_DT_STR) 정렬 결함을 해소한다 | 6.2 | TC-DAT-005 | |
| REQ-DAT-006 | FAQ 논리 삭제 시 첨부 처리 정책(보존/함께 논리 삭제)을 정하고 일관되게 구현한다 | 7.5 | TC-DAT-006 | |
| REQ-WEB-001 | FAQ 조회 API(`GET /api/faqs`, `GET /api/faqs/{faqId}`)를 메뉴 공통으로 설계해 COM_930402·COM_940402 화면이 같은 계약으로 호출하게 한다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | FaqUsrController(`/cobz/faqusr/*`)의 목록·팝업 조회를 위 공통 조회 API로 통합하고 미사용 popupView는 만들지 않는다 | 공유 현황(Service 공유), 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 상속으로 생긴 미사용·실패 URL(save, updateSttus, ajaxDuplChk, ajax*, exceldown*)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-003 | |
| REQ-WEB-004 | 목록·상세 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-WEB-004 | |
| REQ-SEC-001 | 등록·수정자(suserId)와 삭제 여부(delAt)는 요청에서 받지 않는다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 쓰기 API는 관리 권한(ROLE_MANAGE·ROLE_ADMIN)만, 조회 API는 인증 사용자 공통으로 서버에서 권한을 적용한다(화면 버튼 제거에 의존하지 않음) | 메뉴별 동작 분기, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 메뉴-자원 매핑 L1041(COM_940402↔COM_930402_03)의 의도를 확정하고 TO-BE 권한 매핑을 메뉴별로 재작성한다 | 공유 지점 상세, 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 첨부 업로드에 최대 크기·개수와 허용 확장자(화이트리스트)를 서버에서 검증하고, 거부 시 사용자에게 오류를 반환한다 | 7.5, 8.2, NF-003 | TC-SEC-004 | |
| REQ-SEC-005 | XSS: 입력 HTML을 저장 시 필터링하지 않는 현행을 전제로 TO-BE 프론트는 텍스트 렌더링만 사용하고, 서버 오류 메시지를 스크립트에 직접 넣지 않는다 | 8.2 | TC-SEC-005 | |
| REQ-SEC-006 | @SessionAttributes 세션 바인딩을 없애고 수정·삭제 대상 키는 경로 변수로 받는다(FaqMng·FaqUsr 세션 속성 충돌 제거) | 7.3 | TC-SEC-006 | |
| REQ-SEC-007 | 쓰기 API에 CSRF 보호를 적용한다 | 8.2 | TC-SEC-007 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (Service·SQL)**: FaqMngService.list와 SQL `list`·`view`를 관리(FaqMng)·현업(FaqUsr) 화면이 함께 씀. 관리 요구로 목록 컬럼·조건(예: 삭제 글 포함, FAQ_CN 제외)을 바꾸면 현업 FAQ 목록(행 펼침이 목록의 FAQ_CN을 그대로 씀)이 깨짐 | 상 | 중 | 조회 API 계약 고정(REQ-WEB-001), 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (메뉴-자원 매핑)**: COM_940402가 COM_930402_03을 공유. 관리 메뉴 정리 중 COM_930402_03을 지우거나 유형을 바꾸면 현업 FAQ 목록의 행 클릭(btn_view)이 IncBtn에 의해 제거되고, 반대로 이 자원에 쓰기 성격을 붙이면 현업 사용자에게 권한이 열림 | 중 | 중 | REQ-SEC-003, 권한 매핑을 메뉴별로 분리 | |
| RSK-003 | **공유로 인한 변경 영향 (세션 VO)**: 두 Controller가 같은 세션 속성 `faqMngVO`를 써서 한쪽 화면 수정이 다른 쪽 바인딩(검색조건, faqId)에 섞일 수 있음 | 하 | 중 | REQ-SEC-006 | |
| RSK-004 | **공유로 인한 변경 영향 (검증 규칙)**: FaqMng.xml(form `faqMngVO`)이 VO 단위로 걸려 있어 관리 화면 검증을 바꾸면 같은 VO를 쓰는 다른 경로(ajaxInsert 등)도 영향 | 하 | 하 | Bean Validation을 쓰기 DTO에만 적용 | |
| RSK-005 | 미등록 상속 URL(ajaxInsert/ajaxUpdate/ajaxDelete)이 허용될 경우 현업 사용자가 FAQ를 변경·삭제 가능. 그대로 이관하면 취약점도 이관 | 상 | 확인 필요 | REQ-WEB-003, REQ-SEC-002 | |
| RSK-006 | 첨부 용량 무제한·블랙리스트 방식으로 대용량·위험 파일 업로드 | 중 | 중 | REQ-SEC-004 | |
| RSK-007 | 수정 저장 시 DEL_AT이 'N'으로 덮어써짐 → 세션에 남은 삭제 글을 수정하면 복구됨 | 중 | 하 | REQ-DAT-003 | |
| RSK-008 | FAQ_ID MAX+1 채번 동시성 PK 위반 | 하 | 하 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | INSERT_COMSOL_MENU.sql:L1041 `COM_930402_03` 매핑이 의도(관리 상세 공유)인지 오기(COM_940402_03)인지 | 공유 현황 | 업무·권한 담당 | | 미결 | |
| 3 | 미등록 URL(ajax 쓰기 등)과 쿼리스트링 포함 URL의 regex 매칭 결과(허용/거부) — Rsc_pgm_request.md 작성 후 확정 | 8.1 | 개발팀 | | 미결 | |
| 4 | paginator `sortString`이 SQL에 그대로 붙는지(주입 가능성)와 UPD_DT_STR 정렬 오류 실측 | 6.2 | 개발팀 | | 미결 | |
| 5 | FAQ 삭제 시 첨부 물리 삭제 여부(comFile "D", fileNoDelAt 미전송) 실측 및 정책 | 7.5 | 개발팀·업무 담당 | | 미결 | |
| 6 | FAQ 수정·삭제 주체 정책(관리부서 공동 / 작성자) | 8.1 | 업무 담당 | | 미결 | |
| 7 | 첨부 최대 크기·허용 확장자 정책값 | 7.5 | 보안 담당 | | 미결 | |
| 8 | 결재 무동작 여부(sanctnVriablNm 미전송 시 SanctnService 동작) 실측 | 10 | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개), FaqUsrController 별도 URL | @RestController: 조회 2개(공통) + 쓰기 3개(관리) |
| JSP 3개(FaqMng) + 2개(FaqUsr), IncBtn 버튼 제거 | React 화면 + 서버 권한, 권한 정보 API |
| GenericServiceImpl 상속(첨부 + 무의미한 결재 호출) | @Service에서 첨부만 명시 호출 |
| @SessionAttributes 세션 VO 바인딩 | 경로 변수 + 요청 DTO |
| EgovMap(목록), PageBounds | DTO, 페이징 DTO |
| selectKey `MAX(TO_NUMBER(FAQ_ID))+1` | 시퀀스/채번 서비스 |
| commons-validator(FaqMng.xml) | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — FaqMngMapper.java:L5 (Controller·ServiceImpl은 Generic 경유)
- [x] `${` — Mapper XML 없음 (validator XML의 `${var:maxByte}`는 메시지 인자로 SQL 아님)
- [x] Oracle 종속 — NVL, SYSDATE, TO_CHAR, TO_NUMBER, `||`
- [x] 뷰 반환 — tilessub 3종(List, View, Regist)
- [x] 결함성 소스: update SQL의 DEL_AT 갱신(XML:L78), view의 DEL_AT 조건 누락(XML:L58), 정렬 컬럼 UPD_DT_STR 부재(FaqMngList.jsp:L54), FaqUsrList.jsp `fn_popupView` 미사용(L105~L109), 목록 "등록일/등록자"가 실제로는 UPD_DT/UPD_USER_NM(수정일/수정자) 표시(FaqMngList.jsp:L54~L55,L65~L68)
- [x] HTMLTagFilter 주석 처리 — web.xml:L42~L58

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 메뉴-자원 매핑(L1041) 의도 확정, 조회(공통)·쓰기(관리) 권한 정책 확정
2. FAQ 조회·쓰기 API 계약 확정(FaqUsr 통합)
3. Mapper SQL 5개 이관(DEL_AT 처리·정렬 화이트리스트·채번 개선)
4. 첨부 업로드 제한(크기·확장자) 서버 검증 적용
5. 권한 매핑 재작성, 미사용 상속 URL 미생성 확인
6. COM_930402·COM_940402 화면 회귀 테스트
