# Ntice 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.62. `NticeController`(`/cobz/ntice/*`)는 **공지사항**의 등록·수정·삭제(관리)와 조회(현업), 로그인 후 **공지 팝업**을 모두 처리합니다. 관리부서 메뉴(공지사항 관리)는 GenericController 상속 URL(`list/view/regist/modify/insert/update/delete`)을, 현업 메뉴(공지사항)는 이 Controller가 추가로 정의한 `sopr/list|search|view.do`를 씁니다. 두 메뉴는 **같은 JSP 3개(NticeList/NticeView)** 를 쓰며, 모델 속성 `menuTyCdId == 'COM_005_003'`로 화면을 나눕니다. 그 밖에 모든 메뉴 유형의 레이아웃·메인 화면이 공지 팝업 URL(`ajaxNticeList/popupView/insertIqrrsn`)을 부르고, 메인 대시보드 Controller(ComController)가 `NticeService.mainList`를 직접 부릅니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_930401 | 공통업무 > 공지사항 관리 > 공지사항 관리 | 관리부서 CPW (COM_005_002) | 진입(목록) + 상세·등록·수정·삭제 | `/cobz/ntice/list.do`, `search.do`, `view.do`, `regist.do`, `modify.do`, `insert.do`, `update.do`, `delete.do` (+ 팝업 `popupView.do`) | cobz/ntice/NticeList.jsp:L47,L58,L136,L143 / NticeView.jsp:L66,L70~L72 / NticeRegist.jsp:L88,L91,L120~L123 / cocm/main/MainManage.jsp:L109~L113,L216~L219,L251~L255 |
| COM_940401 | 공통업무 > 공지사항 > 공지사항 | 현업 CPS (COM_005_003) | 진입(목록) + 상세 | `/cobz/ntice/sopr/list.do`, `sopr/search.do`, `sopr/view.do` | NticeList.jsp:L41,L133 / NticeView.jsp:L63 / cocm/main/MainStoprt.jsp:L105~L109,L213~L216,L248~L251 |
| (메뉴 무관, 로그인 후 레이아웃) | 공지 팝업 | 관리·현업·시스템관리 공통 | 호출(ajax) + 팝업 | `/cobz/ntice/ajaxNticeList.do` → `popupView.do` → `insertIqrrsn.do` | js/common.js:L2868~L2887 / cocm/layout/IncToDoList.jsp:L97~L100 / cocm/main/MainAdmin.jsp:L47 / NticePopupView.jsp:L49~L55 |

출처: 메뉴 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L119~L120(COM_930401), L161~L162(COM_940401); 자원 L514~L521(COM_930401_01~08), L594~L596(COM_940401_01~03); 메뉴-자원 L920~L927, L1034~L1036; 권한 L1046~L1063. (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

**Service 공유 (Controller 밖 사용처)**

| 사용 Controller | 메뉴 | 호출 위치 | 내용 |
|---|---|---|---|
| ComController(메인 대시보드) | 관리부서 메인(COM_005_002) | cocm/com/ComController.java:L117~L121 | `mainList`(menuTyCdId=COM_005_002, 올해) → `ntList` |
| ComController(메인 대시보드) | 현업 메인(COM_005_003) | cocm/com/ComController.java:L141~L145 | `mainList`(menuTyCdId=COM_005_003, 올해) → `ntList` |
| IncMenuController | - | cocm/layout/IncMenuController.java:L44~L45 | `NticeService` 주입만 있고 호출 없음(파일 내 검색 결과 사용처 없음) |

### 메뉴별 동작 분기

같은 Controller·같은 SQL(`list`, `view`)을 쓰고, **URL(sopr 여부)과 `menuTyCdId` 값**으로 동작이 달라집니다.

| 분기 지점 | COM_930401 (관리, `/cobz/ntice/*`) | COM_940401 (현업, `/cobz/ntice/sopr/*`) | 출처 |
|---|---|---|---|
| 목록 대상 필터 | `menuTyCdId`를 설정하지 않음 → **전체** 공지(삭제 제외) | `vo.setMenuTyCdId("COM_005_003")` → SQL이 `menuTyCdIdArr`(로그인 사용자가 가진 메뉴 유형 코드 목록)로 `TARGET_SE_CDS LIKE '%코드%'` OR 조건 적용 | NticeController.java:L40~L59,L80; NticeMapper.xml:L43~L48; cocm/layout/IncMenuMapper.xml:L30~ |
| 대상구분 검색조건(srchTargetSe) | 화면에 표시 | 화면에서 숨김(서버는 그대로 받음) | NticeList.jsp:L10~L17; XML:L50~L52 |
| 게시기간(NTICE_BGNDE~ENDDE) | 필터 없음 | **필터 없음** (기간이 지난 공지도 현업 목록에 표시) | XML:L41~L66 (기간 조건은 검색값 srchYm/srchDe가 있을 때만) |
| 목록 열 | 대상구분·메인팝업 여부 열 표시 | 숨김 | NticeList.jsp:L69~L107 |
| 상세 조회 | `view.do`(상속) | `sopr/view.do` — 대상구분·기간 검증 **없음**, `nticeId`만 있으면 조회 | NticeController.java:L102~L118; XML:L71~L98 |
| 상세 화면 버튼 | 목록(`search.do`), 등록·수정·삭제 | 목록(`sopr/search.do`). 등록·수정·삭제 링크는 JSP에 그대로 있으나 레이아웃 `IncBtn`이 메뉴 자원에 없는 버튼 유형(COM_020_003~006)을 숨김 | NticeView.jsp:L61~L72; cocm/layout/IncMenuMapper.xml:L5~L27; cocm/layout/IncBtn.jsp:L6 |
| 목록 화면 등록 버튼 | 표시 | JSP에 무조건 출력, IncBtn이 숨김(화면 제어만) | NticeList.jsp:L56~L60 |
| 조회수 기록 | view.do·**modify.do**도 기록(관리자가 수정 화면만 열어도 1회) | sopr/view.do 기록 | NticeServiceImpl.java:L42~L47 |
| 메인 화면 공지 5건 | `mainList(COM_005_002)` | `mainList(COM_005_003)` | ComController.java:L117~L121,L141~L145 |
| 공지 팝업 대상 | 레이아웃 `incMenuTyCdId`(관리=COM_005_002) | 현업=COM_005_003 | common.js:L2868~L2870; XML:L101~L120 |

### 교차 참조

- FAQ(**FaqMng**, No.60, `/cobz/faqmng/*`)와 같은 "관리(COM_93xxxx) / 조회(COM_94xxxx)" 짝 구조입니다. FAQ는 조회용 Controller(FaqUsrController)를 따로 두었지만 공지사항은 같은 Controller 안에 `sopr/*`를 추가했습니다. → [FaqMng_pgm_request.md](FaqMng_pgm_request.md)
- 게시판(**Bbsctt**, No.29)의 메시지 키 `board.bbsctt.ty.n`을 공지 팝업 제목으로 씁니다(NticeController.java:L161). 테이블은 다릅니다(공지 TB_COBZ_NTICE). → [Bbsctt_pgm_request.md](Bbsctt_pgm_request.md)
- 메뉴 유형 목록(`IncMenuService.incSelectMenuTyArr`)은 레이아웃 공통 서비스(cocm/layout)이며 이 문서 범위 밖입니다.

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
| 대상 시스템 | 다수 화면 공유 프로그램 — NticeController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | NticeList/NticeView/NticeRegist/NticePopupView JSP와 메인 화면 공지 영역은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | NticeController(198줄), NticeService(21줄), NticeServiceImpl(45줄), NticeMapper(19줄), NticeVO(201줄), cobz/ntice/NticeMapper.xml(295줄, SQL 9개), 검증 규칙 validator/cobz/ntice/Ntice.xml |
| 제외 범위 | ComController(메인 대시보드, mainList 호출만 언급), IncMenuService(메뉴 유형), GenericController/GenericServiceImpl, 첨부파일 공통(FileController/FileService) |
| 전환 원칙 | 공지 CRUD·대상구분 로직은 유지, 관리 API와 조회 API를 분리하고 권한을 서버에서 강제, 미사용 상속 URL 제거 |
| 전제 조건 | DB 스키마(TB_COBZ_NTICE, TB_COBZ_NTICE_TARGET_SE, TB_COBZ_NTICE_IQRRSN, TB_COBZ_NTICE_POPUP_IQRRSN) 변경 없음 |
| 제약 사항 | 관리·현업 화면, 메인 대시보드, 로그인 팝업이 같은 조회 SQL·응답 필드를 공유하므로 계약을 함께 고정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 대상구분(TARGET_SE) | 공지 노출 대상 메뉴 유형 코드(COM_005: 001 시스템관리, 002 관리부서, 003 현업). 공지 1건에 여러 개 → TB_COBZ_NTICE_TARGET_SE (DATABASE/COMSOL/10.CREATE_ORACLE/CREATE_TB_COSOL.sql:L2178~L2187) |
| sopr | 현업(집행부서) 조회용 URL 접두. `/cobz/ntice/sopr/*` |
| 조회 기록(IQRRSN) | 사용자별 공지 조회 1행(조회수 = 조회한 사용자 수). TB_COBZ_NTICE_IQRRSN (CREATE_TB_COSOL.sql:L2191~L2196) |
| 팝업 조회 기록(POPUP_IQRRSN) | "오늘 하루 보지 않기" 기록. TB_COBZ_NTICE_POPUP_IQRRSN (CREATE_TB_COSOL.sql:L2206~L2211) |
| POPUP_AT | 메인(로그인 후) 팝업 노출 여부 Y/N |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | NticeController.java:L5~L6 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | 목록 PageBounds 페이징 |
| 뷰 | JSP + Tiles3(tilessub, tilespopup) | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | PL/SQL 익명 블록 사용(6.2) |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=NticeVO.class)`로 VO를 세션에 보관하며, 관리 URL과 현업 URL이 **같은 세션 VO**를 공유합니다. 출처: NticeController.java:L29

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.ntice (이 문서 범위) | 공지사항 관리·조회·팝업 | 5 | |
| com.tyli.cpms.cocm.com (사용처) | 메인 대시보드 | ComController | NticeService.mainList 호출 |
| com.tyli.cpms.cocm.layout (의존) | 메뉴 유형 목록, 버튼 숨김 | IncMenuService | NticeController가 주입 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 + 추가 6(sopr/list, sopr/search, sopr/view, ajaxNticeList, popupView, insertIqrrsn) | 화면에서 실제 호출 14 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 9 | select 4(list, view, selectNticeList, mainList), insert 3(insert, save, insertIqrrsn), update 2(update, delete) |
| JSP 수 | 4 (NticeList, NticeView, NticeRegist, NticePopupView) | 메인 JSP 2개, 레이아웃 JSP는 다른 프로그램 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | NticeController.java:L24~L25 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | NticeMapper.java:L7~L8 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | 목록 페이징(PageBounds/PageList), 정렬 문자열 | 자체 페이징 DTO 또는 PageHelper | - | 대체 | GenericController.java:L775~L806 |
| 4 | commons-validator | 미확인 | 서버·클라이언트 검증(Ntice.xml) | Bean Validation | Boot 관리 | 대체 | NticeRegist.jsp:L3 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 라이브러리, `Order.formString(sortString)` 정렬 문자열 처리 방식 확인 필요 | 정렬 컬럼 화이트리스트 | GenericController.java:L805 |
| commons-fileupload(CommonsMultipartResolver) | 미확인 | Jakarta 미지원, `maxUploadSize` 주석 처리로 용량 무제한 | StandardServletMultipartResolver + 용량 제한 | spring/context-common.xml:L70~L74 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | **주석 처리되어 동작하지 않음** (`<!-- <filter> ... -->`) → 공지 제목·내용은 입력 그대로 DB 저장 | 출력 이스케이프(React 기본) + 입력 검증 | WebContent/WEB-INF/web.xml:L42~L58 |
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | Boot 기본 | web.xml:L30~L40 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가(TB_COSY_RSC, regex) | SecurityFilterChain | web.xml:L101 |
| 기타 | defaultHtmlEscape | - | **설정 없음**(web.xml·dispatcher-servlet.xml 검색 결과 없음) | - | 8.2 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | insert/update/delete/view(조회 기록 MERGE) 트랜잭션 | @Transactional (view는 쓰기 포함이라 readOnly 불가) | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | NticeMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | Ntice.xml 규칙 | Bean Validation | 대체 | 공통 기준선 |
| context-common.xml | CommonsMultipartResolver(maxUploadSize 주석) | 첨부 업로드 | spring.servlet.multipart.max-file-size 지정 | 변경 | spring/context-common.xml:L70~L74 |
| context-security.xml | egov-security `requestMatcherType="regex"`, sqlRolesAndUrl | URL 인가 | SecurityFilterChain + DB 권한 로딩 | 변경 | spring/context-security.xml:L93,L106~L134 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| egovProps/globals.properties | Globals.FileCheckTy | B | 첨부 확장자 검사 방식(블랙리스트) | app.file.check-type | src/main/resources/egovProps/globals.properties:L135 |
| egovProps/globals.properties | Globals.FileBlackList | exe, com, bat, dll, cpl, jsp, jspx, jspf, php, asp, dhtml, html, htm, js, sh, xml, xhtml, cgi, java, ini, css | 첨부 제한 확장자 | app.file.black-list | L139 (svg·jar·war 등 미포함) |

메시지 키 `board.bbsctt.ty.n`(팝업 제목)만 사용합니다. 출처: NticeController.java:L161

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(2-인자 생성자) | NticeController.java:L30,L35~L37 | URL 24개 자동 생성, 뷰 `tilessub/cobz/ntice/Ntice{List,View,Regist}` | 상속 제거, 관리 API + 조회 API 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속(view 오버라이드) | NticeServiceImpl.java:L13,L19~L24 | CRUD + 첨부 + 결재(무동작) | @Service 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | NticeMapper.java:L8,L11 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | XML:L5,L252; NticeService.java:L19 | 목록·메인 목록 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | NticeController.java 전체 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | NticeController.java:L161; GenericController 저장·삭제 메시지 | 메시지 | MessageSource | 하 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129 | `suserId`(등록자·조회자) | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | 공지 첨부(UNITY_ID) | 업로드 API | GenericServiceImpl.java:L110~L146; NticeRegist.jsp:L79~L82 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함**(sanctnVriablNm 파라미터 없음) | 결재 호출 제거 | GenericServiceImpl.java:L113,L117,L144 |
| 게시판(eGov cop.bbs) | - | - | 사용 안 함(자체 테이블) | - | |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| API 구성 | 한 Controller 유지 / 관리·조회 분리 | 분리 권고: 관리 `/api/admin/notices`, 조회 `/api/notices`, 팝업 `/api/notices/popups` | 메뉴별 권한 분리(8장) |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cobz/ntice/NticeMapper.xml | MyBatis 3 | NticeMapper (GenericMapper 상속 + 3개 추가) | 9 | XMLAGG/XMLELEMENT/EXTRACT, NVL, TO_CHAR/TO_DATE, SYSDATE, MERGE … USING DUAL, ROWNUM, PL/SQL 익명 블록(BEGIN…END) | 익명 블록 분해, XMLAGG→LISTAGG 검토 | 중 | src/main/resources/sqlmap/mappers/oracle/cobz/ntice/NticeMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COBZ_NTICE ⟕ TB_COSY_PSN_USER ⟕ (IQRRSN 집계) + TARGET_SE 스칼라 서브쿼리 2개 | `DEL_AT='N'`. 현업이면 `menuTyCdIdArr` foreach OR LIKE, 검색 srchTargetSe/srchYm/srchDe/srchTy+srchWrd, `ORDER BY UPD_DT DESC`. 조회수 = IQRRSN 건수 | XMLAGG, NVL, TO_CHAR | list/search.do, sopr/list/search.do (PageBounds), (상속) listAll/ajaxList/ajaxListAll/exceldownJxls | XML:L5~L68 |
| view | select (NticeVO) | TB_COBZ_NTICE ⟕ TB_COSY_PSN_USER | `NTICE_ID = #{nticeId} AND DEL_AT='N'`. 대상구분·기간 조건 없음 | XMLAGG, TO_CHAR | view/modify/sopr/view/popupView.do, (상속) ajaxView | XML:L71~L98 |
| selectNticeList | select | TB_COBZ_NTICE ⟕ TARGET_SE ⟕ POPUP_IQRRSN | `POPUP_AT='Y'`, `TARGET_SE = #{menuTyCdId}`, 오늘이 게시기간 안, 오늘 팝업 조회 기록이 없는 것 | SYSDATE, TO_CHAR | ajaxNticeList.do | XML:L101~L120 |
| insert | insert(익명 블록) | TB_COBZ_NTICE + TB_COBZ_NTICE_TARGET_SE | selectKey `'NTI_'||(MAX(숫자부)+1)`, RGS/UPD_USER_ID=`#{suserId}`, DEL_AT=`#{delAt}`(요청값), 대상구분 foreach INSERT | NVL, SYSDATE, BEGIN…END | insert.do, (상속) ajaxInsert | XML:L123~L170 |
| update | update(익명 블록) | 위 2개 | 본문 UPDATE(DEL_AT=`#{delAt}` 포함) → 대상구분 전체 DELETE 후 재INSERT. 작성자 조건 없음 | SYSDATE, BEGIN…END | update.do, (상속) ajaxUpdate | XML:L173~L203 |
| delete | update(익명 블록) | 위 2개 | `DEL_AT='Y'` 논리 삭제 + 대상구분 **물리 삭제**. 작성자 조건 없음 | BEGIN…END | delete.do, (상속) ajaxDelete | XML:L206~L215 |
| save | insert(MERGE) | TB_COBZ_NTICE_IQRRSN | **조회 기록**: (nticeId, suserId) 없으면 INSERT. GenericMapper의 `save` 이름을 조회 기록에 재사용 | MERGE USING DUAL, SYSDATE | NticeServiceImpl.view(모든 상세 조회), (상속) save.do/ajaxSave.do | XML:L218~L233; NticeServiceImpl.java:L42~L47 |
| insertIqrrsn | insert(MERGE) | TB_COBZ_NTICE_POPUP_IQRRSN | 있으면 INQIRE_DT=SYSDATE, 없으면 INSERT | MERGE, SYSDATE | insertIqrrsn.do | XML:L236~L248 |
| mainList | select (EgovMap) | list와 동일 구조 | `TARGET_SE_CDS LIKE menuTyCdId`, 시작·종료 연도 = srchYy, `ROWNUM <= 5` 뒤에 `ORDER BY NTICE_ENDDE DESC` | ROWNUM, XMLAGG | ComController 메인 | XML:L252~L294 |

**${} 사용 위치 (SQL Injection 위험)**: Mapper XML에는 없음 (전수 검색). 다만 목록은 paginator `Order.formString(sortString)`로 정렬을 붙이며(GenericController.java:L805, 목록 헤더 `orderNm` 정렬 NticeList.jsp:L85~L94), 정렬 문자열이 SQL에 그대로 붙는지 확인 필요(15.2).

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B).

**결함 의심**
- `mainList`: `ROWNUM <= 5`가 `ORDER BY`보다 먼저 적용되어 "종료일 최신 5건"이 아니라 임의 5건을 정렬합니다(XML:L292~L293).
- 현업 목록: `menuTyCdIdArr`가 null이면 foreach가 실패하고 예외를 삼켜 빈 목록이 됩니다. `sopr/search.do`는 addReference를 거치지 않아(L75~L77) 세션 VO에 남은 배열에 의존합니다(7.3).
- `TARGET_SE_CDS LIKE '%코드%'`는 부분 일치라 코드 체계가 바뀌면 오탐 가능(현재 COM_005_00x는 문제 없음).
- 본문 컬럼 TB_COBZ_NTICE.TARGET_SE에는 `#{targetSe}`(화면에서 보내지 않아 빈 값)를 저장합니다. 실제 대상은 TARGET_SE 하위 테이블에만 있습니다(XML:L133,L147; CREATE_TB_COSOL.sql:L2148).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | NticeServiceImpl 전체 | @Transactional | GenericServiceImpl.java:L26 |
| insert/update 처리 단위 | 첨부 저장(comFile "S") → (결재 무동작) → 익명 블록(본문 + 대상구분) | 한 트랜잭션 | 익명 블록을 Mapper 호출 2~3개로 분해 | GenericServiceImpl.java:L110~L133 |
| delete 처리 단위 | 첨부 삭제(comFile "D") → 논리 삭제 블록 | 한 트랜잭션 | 논리 삭제 시 첨부 보존 여부 결정 | GenericServiceImpl.java:L142~L146 |
| 상세 조회 | view 안에서 조회 기록 MERGE(쓰기) | 한 트랜잭션 | 조회와 기록을 분리(기록 실패가 조회를 막지 않게) | NticeServiceImpl.java:L42~L47 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 공지 ID NTICE_ID | selectKey `'NTI_' || TO_CHAR(NVL(MAX(TO_NUMBER(SUBSTR(NTICE_ID,5))),0)+1)` (BEFORE). 동시 등록 시 PK 위반 가능, `NTI_` 형식이 아닌 행이 있으면 TO_NUMBER 오류 | TB_COBZ_NTICE | DB 시퀀스 또는 채번 서비스 (XML:L124~L126) |
| 조회 기록 키 | (NTICE_ID, INQIRE_USER_ID) MERGE | TB_COBZ_NTICE_IQRRSN | 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 2-인자 생성자 → `urlBase=/cobz/ntice`, `filePath=tilessub/cobz/ntice`, `fileSuffix=Ntice`(GenericController.java:L69~L75,L906~L936). `/sopr/list.do` 등은 클래스 패턴 `/cobz/ntice/*`와 결합되어 `/cobz/ntice/sopr/list.do`가 됩니다. 권한 등록 열은 TB_COSY_RSC 등록 여부.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| NticeController(상속, addReference 오버라이드) | /cobz/ntice/list.do, search.do | POST(goMenu/goAction) | String(뷰) | tilessub/cobz/ntice/NticeList (전체 공지, 페이징) | COM_930401 진입·검색, 관리부서 메인 more | COM_930401_01,02 | GET /api/admin/notices?page&size&srch… | 변경 | GenericController.java:L143~L164; NticeController.java:L40~L59; NticeList.jsp:L47; MainManage.jsp:L216~L219 |
| NticeController(상속) | /cobz/ntice/view.do | POST | String(뷰) | NticeView (+조회 기록 MERGE). insert/update 후 redirect 대상 | COM_930401 행 클릭, 관리부서 메인 | COM_930401_03 | GET /api/admin/notices/{nticeId} | 변경 | GenericController.java:L203~L218; NticeList.jsp:L136; MainManage.jsp:L251~L255 |
| NticeController(상속) | /cobz/ntice/regist.do | POST | String(뷰) | NticeRegist (빈 VO) | 목록·상세 "등록" | COM_930401_04 | 화면 전용 → 제거 | 제거 | GenericController.java:L228~L236; NticeList.jsp:L58; NticeView.jsp:L70 |
| NticeController(상속) | /cobz/ntice/modify.do | POST | String(뷰) | NticeRegist (조회값, **조회 기록도 남김**) | 상세 "수정" | COM_930401_05 | 화면 전용 → 상세 API 재사용 | 제거 | GenericController.java:L246~L261; NticeView.jsp:L71 |
| NticeController(상속) | /cobz/ntice/insert.do | POST(multipart) | ModelAndView(RedirectView) | `/cobz/ntice/view.do` redirect + Flash. 검증 실패 시 NticeRegist | 등록 화면 "저장" | COM_930401_06 | POST /api/admin/notices | 변경 | GenericController.java:L308~L332; NticeRegist.jsp:L114~L124 |
| NticeController(상속) | /cobz/ntice/update.do | POST(multipart) | ModelAndView(RedirectView) | `/cobz/ntice/view.do` redirect + Flash | 수정 화면 "저장" | COM_930401_07 | PUT /api/admin/notices/{nticeId} | 변경 | GenericController.java:L343~L367 |
| NticeController(상속) | /cobz/ntice/delete.do | POST(goDelete) | ModelAndView(RedirectView) | `/cobz/ntice/list.do` redirect + Flash | 상세·수정 "삭제" | COM_930401_08 | DELETE /api/admin/notices/{nticeId} | 변경 | GenericController.java:L407~L424; NticeView.jsp:L72; NticeRegist.jsp:L91 |
| NticeController(추가) | /cobz/ntice/sopr/list.do, sopr/search.do | POST | String(뷰) | NticeList (`menuTyCdId=COM_005_003`, 대상 필터) | COM_940401 진입·검색, 현업 메인 more | COM_940401_01,02 | GET /api/notices?page&size&srch… | 변경 | NticeController.java:L69~L92; NticeList.jsp:L41; MainStoprt.jsp:L213~L216 |
| NticeController(추가) | /cobz/ntice/sopr/view.do | POST | String(뷰) | NticeView (+조회 기록) | COM_940401 행 클릭, 현업 메인 | COM_940401_03 | GET /api/notices/{nticeId} (대상·기간 검증) | 변경 | NticeController.java:L102~L118; NticeList.jsp:L133; MainStoprt.jsp:L248~L251 |
| NticeController(추가) | /cobz/ntice/ajaxNticeList.do | POST(goAjax) | ModelAndView(jsonView) | `{list:[{nticeId}]}` | 로그인 후 레이아웃(관리·현업), 시스템관리 메인 | **미등록** | GET /api/notices/popups | 변경 | NticeController.java:L128~L139; common.js:L2868~L2870; IncToDoList.jsp:L100; MainAdmin.jsp:L47 |
| NticeController(추가) | /cobz/ntice/popupView.do | POST(goPopupPost) | String(뷰) | tilespopup/cobz/ntice/NticePopupView (+조회 기록) | 공지 팝업, 관리 목록 `fn_popupView`(호출 버튼 없음) | **미등록** | GET /api/notices/{nticeId} 재사용 | 변경 | NticeController.java:L148~L163; common.js:L2876,L2902; NticeList.jsp:L142~L148 |
| NticeController(추가) | /cobz/ntice/insertIqrrsn.do | POST(goAjax) | ModelAndView(jsonView) | `{resultCd}` | 팝업 "오늘 하루 보지 않기" | **미등록** | POST /api/notices/{nticeId}/popup-dismiss | 변경 | NticeController.java:L174~L190; NticePopupView.jsp:L49~L55 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cobz/ntice/listAll.do, searchAll.do | 동작(전체 목록, 페이징 없음) | 미등록 | 제거 | GenericController.java:L174 |
| /cobz/ntice/ajaxList.do, ajaxListAll.do, ajaxView.do | 동작(JSON, ajaxView는 조회 기록도 남김) | 미등록 | 제거 | L472, L494, L515 |
| /cobz/ntice/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | **동작**(insert/update/delete와 같은 저장·삭제, JSON) | 미등록 | 제거 — 미등록 URL 허용 정책이면 권한 우회 경로(8.1) | L572, L607, L669 |
| /cobz/ntice/save.do, ajaxSave.do | 동작하나 의미가 다름: 첨부 저장 + `save` SQL = **조회 기록 MERGE** | 미등록 | 제거 | L273, L537; XML:L218 |
| /cobz/ntice/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` SQL 없음) | 미등록 | 제거 | L378, L642 |
| /cobz/ntice/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /cobz/ntice/exceldown.do | 빈 응답 | 미등록 | 제거 | L697~L701 |
| /cobz/ntice/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·NticeExcel JSP 없음) | 미등록 | 제거 | L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/ntice/{동작}.do, 현업은 /cobz/ntice/sopr/{동작}.do | 관리 `/api/admin/notices`, 조회 `/api/notices`, 팝업 `/api/notices/popups` |
| 요청 파라미터 | @ModelAttribute VO + multipart, 세션 VO 바인딩 | JSON DTO(nticeSj, nticeCn, targetSe[], popupAt, nticeBgnde, nticeEndde, unityId) |
| 응답 형식 | JSP + Flash | { code, message, data } |
| 오류 응답 | 조회 예외 삼킴(빈 화면) | HTTP 상태 + ProblemDetail |
| 페이징 | paginator PageBounds(pageNo, pageUnit, sortString) | page, size, sort(화이트리스트), total |
| 날짜 형식 | 화면 'YYYY-MM-DD' ↔ 저장 'YYYYMMDD' | ISO-8601 date |
| 조회수 | 사용자별 1회(고유 조회자 수) | 유지, 별도 API에서 기록 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`(RGS/UPD_USER_ID, 조회자), `delAt`, `menuTyCdId`, `menuTyCdIdArr` 모두 요청으로 덮어쓰기 가능 | 이 Controller 전체 | 요청 DTO에서 제외 | NticeController.java:L192~L197 |
| @SessionAttributes(types=NticeVO) | 세션 | 관리·현업 URL이 같은 세션 VO 공유. `sopr/search.do`의 대상 필터 배열은 직전 list.do에서 세션에 넣은 값에 의존. 관리부서 사용자가 두 메뉴를 오가면 검색조건이 섞임 | 이 Controller 전체 | 제거 | NticeController.java:L29,L75~L77 |
| IncBtn(레이아웃) | 화면 | 메뉴 자원에 없는 버튼 유형을 숨김(현업 화면의 등록·수정·삭제) | 레이아웃 | 서버 권한으로 대체 | cocm/layout/IncMenuMapper.xml:L5~L27 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| list/sopr list/view/sopr view/popupView/ajaxNticeList: 예외 로그 후 삼킴 → 빈 화면·빈 목록 | NticeController.java:L85~L89,L112~L116,L133~L137,L156~L160; GenericController.java:L157~L161,L212~L216 | 오류 응답 |
| 삭제된(DEL_AT='Y') 또는 없는 공지 상세: view가 null → 빈 화면 | XML:L96~L97 | 404 |
| insert/update 실패: Flash 메시지 후 view.do redirect(입력값 유실) | GenericController.java:L320~L331 | 422/500 + 입력 유지 |
| insertIqrrsn 실패: resultCd F만 반환, 팝업은 닫히지 않음 | NticeController.java:L176~L189 | 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 공지 첨부 업로드 | 등록·수정 화면 `/file/fileUpload.do` include → insert/update 시 `fileService.comFile("S")` → `FileUtil.getFileInfoList` | **용량 제한 없음**(maxUploadSize 주석, context-common.xml:L70~L74). 확장자: FileCheckTy=B 블랙리스트(globals.properties:L135~L139), `FileUtil.fileLmttCheck`가 서버에서 검사하지만 **차단 파일은 오류 없이 건너뜀**(FileUtil.java:L199~L201) → 사용자는 저장 성공으로 인식. MIME 검사 `mimetypeAllowCheck`는 마지막에 `returnType = true`로 항상 통과(FileUtil.java:L642~L665) | 용량·확장자 화이트리스트를 서버에서 검증하고 거부 시 오류 응답 (NticeRegist.jsp:L79~L82) |
| 첨부 조회·다운로드 | 상세·팝업 `/file/fileList.do` include | 다운로드 권한 검증은 FileController 공통(범위 밖, 확인 필요) | 파일 목록 API (NticeView.jsp:L50~L52; NticePopupView.jsp:L33~L35) |
| 첨부 삭제 | delete.do가 `comFile("D")` 호출. 상세·수정 화면 모두 `fileVriablNm` hidden을 포함(FileList.jsp:L7, FileUpload.jsp:L5)하므로 공지는 **논리 삭제**인데 첨부는 `deleteFile`로 삭제되는 것으로 보임(물리 삭제 여부 확인 필요) | - | 논리 삭제 시 첨부 보존 또는 함께 논리 삭제 (GenericServiceImpl.java:L143; cocm/file/FileServiceImpl.java:L102~L107) |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 로그인 후 공지 팝업 | AS-IS는 레이아웃 로드 때 `nticeMenuTyPopup`이 공지마다 새 창을 엶(common.js:L2868~L2887). React에서는 모달 목록으로 대체, "오늘 하루 보지 않기"는 API 유지 |
| 인증 | 등록자·조회자는 서버 인증 주체에서 결정 |
| CSRF | insert/update/delete/insertIqrrsn에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 인가 방식 | egov-security regex 매처. `TB_COSY_RSC`(SECU_AT='Y')마다 `패턴.*` → `ROLE_`(누구도 갖지 않는 권한) 행과, 메뉴·권한별 허용 행을 만들어 `ORDER BY pttrn, url||authority desc` 순으로 평가 | SecurityFilterChain + DB 권한 로딩 | context-security.xml:L93,L106~L134 |
| 관리 URL 권한 | `list/search/view/regist/modify/insert/update/delete.do` = COM_930401 자원 → 메뉴 유형 COM_005_002라 **ROLE_ADMIN, ROLE_MANAGE**만 부여. 현업 ROLE_STOPRT는 없음 → 서버 URL 수준에서 차단되는 것으로 보임 | 유지(관리 API는 관리부서·시스템관리 권한) | INSERT_COMSOL_MENU.sql:L514~L521,L920~L927,L1046~L1048,L1059~L1063 |
| 현업 URL 권한 | `sopr/list/search/view.do` = COM_940401 자원 → COM_005_003이라 ROLE_ADMIN·ROLE_MANAGE·ROLE_STOPRT 모두 부여. 모든 사용자는 ROLE_STOPRT를 기본 보유 | 유지 | L594~L596,L1034~L1036; context-security.xml:L67~L70 |
| 미등록 URL | `ajaxNticeList.do`, `popupView.do`, `insertIqrrsn.do`와 상속 ajax*·save·listAll 등은 TB_COSY_RSC에 없음. 미등록 URL을 인증 사용자 모두에게 허용하는지 거부하는지는 **확인 필요**(Rsc_pgm_request.md 미작성). 허용이면 현업 사용자가 `ajaxInsert.do`·`ajaxUpdate.do`·`ajaxDelete.do`로 공지를 등록·수정·삭제할 수 있음 | 화면 사용 API만 노출하고 모두 명시 인가 | 7.1(B) |
| 작성자 외 수정·삭제 | update·delete SQL에 작성자·부서 조건 없음, Controller 검증 없음 → **ROLE_MANAGE 사용자는 누구나 다른 사람 공지를 수정·삭제**. 관리 메뉴 공용 게시물로 운영하는 것이 의도인지 확인 필요 | 정책 결정(관리부서 공용 / 작성자 한정) 후 서버 검증 | XML:L173~L215 |
| 현업 상세 조회 대상 검증 | `sopr/view.do`·`popupView.do`는 nticeId만으로 조회. 대상구분(관리부서 전용 공지)·게시기간·POPUP 여부 검증 없음 → 현업 사용자가 관리부서 대상 공지를 ID로 조회 가능. `menuTyCdIdArr`를 요청으로 넣으면 현업 목록에서도 대상 외 공지가 보임 | 조회 API에서 대상구분·게시기간 검증 | NticeController.java:L102~L118,L148~L163; XML:L43~L48 |
| 등록자·조회자 | CommonVO 초기값 `suserId`(세션). DISALLOWED_FIELDS 빈 배열이라 요청으로 위조 가능 → RGS/UPD_USER_ID 위조, **다른 사용자 이름으로 조회 기록·팝업 숨김 기록** 생성 | 서버 주입 | CommonVO.java:L126; NticeController.java:L192~L197; XML:L153~L155,L222,L240 |
| 논리 삭제 우회 | insert·update가 `DEL_AT = #{delAt}`를 요청값으로 저장 → update.do에 `delAt=N`을 보내면 삭제 공지 복구, `delAt=Y`로 등록하면 숨김 공지 생성 | DEL_AT은 서버에서만 변경 | XML:L137,L151,L183 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper XML `${}` 없음. paginator 정렬 문자열(sortString)만 확인 필요(6.2)
- [ ] **XSS — 서버 필터 없음**: HTMLTagFilter가 web.xml에서 주석 처리되어(web.xml:L42~L58) 제목·내용이 입력 그대로 저장됩니다. 에디터는 쓰지 않고 일반 textarea입니다(NticeRegist.jsp:L72).
  - 출력 위치별 이스케이프 현황:

    | 출력 위치 | 값 | 방식 | 판단 | 출처 |
    |---|---|---|---|---|
    | 목록·메인 제목, 대상구분명, 작성자 | nticeSj, targetSeNms, updUserNm | `<c:out>` (title 속성 포함) | 이스케이프됨 | NticeList.jsp:L102~L111; MainManage.jsp:L112; MainStoprt.jsp:L108 |
    | 상세·팝업 제목, 기간 | nticeSj 등 | `<c:out>` | 이스케이프됨 | NticeView.jsp:L20~L40; NticePopupView.jsp:L18~L22 |
    | 상세·팝업 본문 | nticeCn | `<form:textarea disabled>` | textarea 안이라 `</textarea>`가 들어가지 않으면 실행되지 않음. Spring form 태그의 기본 HTML 이스케이프는 `defaultHtmlEscape` 미설정 시 Spring 버전에 따라 다름 → **확인 필요**(Spring jar 버전 미확인) | NticeView.jsp:L44; NticePopupView.jsp:L26 |
    | 수정 화면 본문·제목 | nticeCn, nticeSj | `<form:textarea>`, `<form:input>` | 위와 동일(확인 필요) | NticeRegist.jsp:L27,L72 |
    | 목록 행 onclick | `'${r.nticeId}'` | EL 그대로 | 서버 채번 값이라 위험 낮음. 단 `NTICE_ID`는 사용자 입력이 아님 | NticeList.jsp:L99; MainManage.jsp:L110 |
  - 클라이언트 `clearXSS`(common.js:L2701)는 이 프로그램 JSP에서 쓰지 않음.
  - TO-BE: React 기본 이스케이프로 출력, 서버는 길이·형식 검증. 향후 에디터(HTML 본문) 도입 시 서버 측 HTML Sanitizer 필수.
- [ ] **첨부 업로드**: 용량 무제한, 블랙리스트(svg·html 계열 일부 포함, jar·war·svg 미포함), 차단 시 무응답 건너뜀, MIME 검사 무력화(7.5)
- [ ] **조회수 방식**: 조회수 = TB_COBZ_NTICE_IQRRSN의 사용자 수. 같은 사용자가 반복 조회해도 MERGE로 1회만 집계(XML:L218~L233). 단 관리자의 modify.do, 팝업 popupView.do, (상속) ajaxView.do도 조회로 집계되고, DISALLOWED_FIELDS 문제로 suserId를 바꿔 보내면 조회수 조작 가능
- [ ] **작성자 외 수정·삭제**: 서버 검증 없음(8.1)
- [ ] **권한 우회**: 현업 화면의 등록·수정·삭제 버튼은 IncBtn 화면 숨김. 등록된 관리 URL은 서버에서 막히지만 미등록 ajax* 상속 URL 처리 방식이 확인 필요
- [ ] CSRF: insert/update/delete/insertIqrrsn 토큰 없음
- [ ] 오류 응답: 예외를 삼켜 노출은 없으나 원인 추적 불가

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음. 팝업 조회 기록(POPUP_IQRRSN) 정리 작업도 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음**. GenericServiceImpl이 sanctnService를 부르지만 `sanctnVriablNm` 파라미터가 없어 무동작 | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L146 |
| 알림·메일 | - | - | - | 없음(공지 등록 시 알림 발송 없음) | - | 해당 없음 | 소스 확인 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 접속 로그 | CustomInterceptor 공통 | 공통 문서 |
| 조회 이력 | TB_COBZ_NTICE_IQRRSN(사용자별 최초 조회일시) | 유지 |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 공지 목록(조회수 집계·대상구분 XMLAGG 포함) | 평균 500ms 이내 | API 테스트 |
| NF-002 | 성능 | 로그인 후 팝업 목록 | 평균 200ms 이내 | API 테스트 |
| NF-003 | 동시성 | 공지 동시 등록 시 ID 충돌 없음 | 동시 5건 성공 | 동시성 테스트 |
| NF-004 | 보안 | 첨부 용량·확장자 서버 검증 | 거부 시 오류 응답 | 보안 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정(대상구분 재등록)·논리 삭제, 조회 기록 1회 집계 | 분기 100% |
| SQL 결과 비교 | list(관리/현업)·view·selectNticeList·mainList AS-IS 비교 | 100% 일치(mainList는 정렬 결함 수정 후 기대값 재정의) |
| 메뉴별 통합 | COM_930401: 등록→상세→수정→삭제 / COM_940401: 대상구분별 목록·상세 / 로그인 팝업·오늘 하루 보지 않기 | 시나리오 통과 |
| 보안 | 현업 사용자의 관리 API 호출, 대상 외 공지 상세, suserId·delAt 위조, XSS 입력 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 관리 API(목록·상세·등록·수정·삭제)와 조회 API(목록·상세), 팝업 API(목록·숨김)를 명시 작성한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException·paginator 의존을 제거한다 | 5.1, 3.1 | TC-EGV-002 | |
| REQ-EGV-003 | insert/update/delete 경로의 결재 호출(무동작)을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | NticeMapper.xml SQL 9개를 이관하고 PL/SQL 익명 블록(insert/update/delete)을 Mapper 호출 단위로 분해한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | GenericMapper `save` 이름으로 쓰던 조회 기록 SQL을 의미 있는 이름(insertReadLog)으로 바꾸고 상세 조회와 분리한다 | 6.2, 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | NTICE_ID 채번을 시퀀스 등 동시성 안전 방식으로 바꾼다 | 6.4, NF-003 | TC-DAT-003 | |
| REQ-DAT-004 | mainList의 ROWNUM·ORDER BY 순서 결함을 고쳐 종료일 최신 5건을 반환한다 | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 공지 논리 삭제 시 첨부 처리 정책(보존/함께 논리 삭제)을 정하고 구현한다 | 7.5 | TC-DAT-005 | |
| REQ-WEB-001 | 목록·상세 조회 응답 DTO를 관리·현업·메인 대시보드가 공통으로 쓰도록 하나로 설계한다(관리 전용 필드 targetSe·popupAt는 관리 API에만 포함) | 공유 현황, 메뉴별 분기 | TC-WEB-001 | |
| REQ-WEB-002 | ComController가 쓰는 NticeService.mainList를 공통 조회 서비스로 유지하고 시그니처 변경 시 메인 2곳을 함께 수정한다 | 공유 현황(Service 공유) | TC-WEB-002 | |
| REQ-WEB-003 | 로그인 후 공지 팝업(목록·상세·오늘 하루 보지 않기)을 React 모달 + API로 대체한다 | 7.1, 7.6 | TC-WEB-003 | |
| REQ-WEB-004 | 실패·미사용 상속 URL(save, updateSttus, duplchk, exceldown*, ajax* 등)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-004 | |
| REQ-WEB-005 | @SessionAttributes를 없애고 검색 조건은 요청 파라미터로만 받는다(관리·현업 검색 조건 분리) | 7.3 | TC-WEB-005 | |
| REQ-SEC-001 | 관리 API는 ROLE_ADMIN·ROLE_MANAGE, 조회·팝업 API는 인증 사용자로 서버에서 명시 인가한다(메뉴별 권한 분리) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 미등록 URL(ajaxNticeList, popupView, insertIqrrsn)을 권한 자원에 등록하거나 TO-BE 인가 규칙에 포함한다 | 8.1, Rsc 문서 | TC-SEC-002 | |
| REQ-SEC-003 | 조회 API는 대상구분(사용자 메뉴 유형)·게시기간을 서버에서 검증하고, 대상 배열을 요청으로 받지 않는다 | 8.1, 메뉴별 분기 | TC-SEC-003 | |
| REQ-SEC-004 | 등록자·조회자(suserId)와 DEL_AT은 요청에서 받지 않고 서버에서 설정한다 | 7.3, 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 공지 수정·삭제 주체 정책(관리부서 공용 / 작성자 한정)을 정하고 서버에서 검증한다 | 8.1 | TC-SEC-005 | |
| REQ-SEC-006 | 제목·본문은 출력 시 이스케이프하고(React), 본문 HTML 허용 시 서버 Sanitizer를 적용한다 | 8.2 | TC-SEC-006 | |
| REQ-SEC-007 | 첨부 업로드에 용량 제한과 확장자 화이트리스트를 서버에서 적용하고 거부 시 오류를 반환한다 | 7.5, 8.2 | TC-SEC-007 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 조회수는 사용자별 1회 집계 규칙을 유지하되 관리자 수정 화면 진입은 집계하지 않는다 | 8.2, 메뉴별 분기 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (list SQL)**: 관리 목록·현업 목록이 같은 `list` SQL을 `menuTyCdId` 조건으로 나눠 씀. 현업 요구로 게시기간 필터를 무조건 넣으면 관리자가 지난 공지를 못 보고, 관리 요구로 컬럼·정렬을 바꾸면 현업 목록이 바뀜 | 상 | 중 | 관리·조회 SQL 분리 또는 조건을 명시 파라미터화, 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (view)**: `view`를 관리 상세·수정 화면·현업 상세·팝업이 함께 쓰고, ServiceImpl.view가 조회 기록까지 남김. 현업용으로 대상·기간 검증을 view에 넣으면 관리자의 수정 화면이 막힘 | 상 | 중 | 관리 상세와 조회 상세 API 분리(REQ-SEC-003) | |
| RSK-003 | **공유로 인한 변경 영향 (JSP)**: NticeList/NticeView를 두 메뉴가 `menuTyCdId` 조건으로 공유. 한 메뉴용 열·버튼 수정이 다른 메뉴 화면에 바로 반영 | 중 | 상 | React에서 관리·조회 컴포넌트 분리, 공통 부분만 공유 | |
| RSK-004 | **공유로 인한 변경 영향 (메인·팝업)**: mainList는 ComController(관리·현업 메인), selectNticeList는 모든 레이아웃의 로그인 팝업이 씀. 공지 테이블·대상구분 구조를 바꾸면 메인 화면과 팝업이 함께 영향 | 중 | 중 | REQ-WEB-002, 메인·팝업 회귀 테스트 | |
| RSK-005 | **공유로 인한 변경 영향 (세션 VO)**: 관리·현업 URL이 세션 VO를 공유해 검색 조건·대상 배열이 섞임. 한쪽 검색 로직 수정이 다른 쪽 결과에 영향 | 중 | 중 | REQ-WEB-005 | |
| RSK-006 | 미등록 ajax* 상속 URL이 허용 정책이면 현업 사용자가 공지를 등록·수정·삭제 가능. 그대로 이관하면 취약점도 이관 | 상 | 확인 필요 | REQ-SEC-001·002 | |
| RSK-007 | 서버 XSS 필터 부재 + form 태그 이스케이프 여부 미확인 → 본문에 `</textarea><script>` 입력 시 실행 가능성 | 상 | 확인 필요 | REQ-SEC-006, AS-IS 실측 | |
| RSK-008 | 첨부 용량 무제한 → 대용량 업로드로 디스크·메모리 고갈(maxInMemorySize 200MB) | 중 | 중 | REQ-SEC-007 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | TB_COSY_RSC 미등록 URL 처리 방식(허용/거부) | 8.1 | 개발팀(Rsc_pgm_request.md) | | 미결 | |
| 3 | 공지 수정·삭제 주체 정책(관리부서 공용 / 작성자 한정) | 8.1 | 업무 담당 | | 미결 | |
| 4 | 현업 목록에 게시기간이 지난 공지를 계속 보여 줄지 | 메뉴별 분기 | 업무 담당 | | 미결 | |
| 5 | Spring form 태그 기본 HTML 이스케이프 동작(Spring jar 버전) 실측 | 8.2 | 개발팀 | | 미결 | |
| 6 | 공지 삭제 시 첨부 물리 삭제 여부(FileService "D") 실측 | 7.5 | 개발팀 | | 미결 | |
| 7 | paginator `sortString`이 SQL에 그대로 붙는지(주입 가능성) | 6.2 | 개발팀 | | 미결 | |
| 8 | common.js `nticeMenuTyMore`가 잘못된 메뉴ID(COM_930501=업무 담당자 관리, COM_940501=미존재)로 이동 — 호출처 없음, 제거 여부 | 부록 B | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개) + sopr/팝업 URL 6개 | 관리·조회·팝업 @RestController 명시 API |
| JSP 4개(NticeList/View/Regist/PopupView), `menuTyCdId` 화면 분기, 팝업 새 창 | React 관리·조회 컴포넌트 + 모달 |
| GenericServiceImpl 상속(첨부 + 무의미한 결재 호출), view 오버라이드로 조회 기록 | @Service에서 첨부·조회 기록 명시 호출 |
| @SessionAttributes 세션 VO 바인딩 | 요청 DTO |
| PL/SQL 익명 블록(본문 + 대상구분) | Mapper 호출 분리 + @Transactional |
| `'NTI_'||MAX+1` selectKey | 시퀀스 |
| XMLAGG(XMLELEMENT…).EXTRACT | LISTAGG 또는 별도 조회 |
| commons-validator(Ntice.xml: nticeSj 필수·500byte, nticeCn 필수·4000byte, targetSeArr 필수, popupAt 필수, nticeBgnde/Endde 필수·yyyy-MM-dd) | Bean Validation (+ 종료일 ≥ 시작일 검증 추가) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — NticeController.java:L24~L25, NticeMapper.java:L7~L8
- [x] `${` — Mapper XML 없음
- [x] Oracle 종속 — XMLAGG, MERGE, ROWNUM, 익명 블록, NVL, SYSDATE, TO_CHAR/TO_DATE
- [x] 뷰 반환 — tilessub 3종(List, View, Regist), tilespopup 1종(PopupView)
- [x] 결함성 소스: mainList ROWNUM/ORDER BY 순서(XML:L292~L293)
- [x] 결함성 소스: GenericMapper `save`를 조회 기록으로 재사용 → save.do가 조회 기록 생성(XML:L218)
- [x] 결함성 소스: common.js `nticeMenuTyMore` 잘못된 메뉴ID(L2889~L2897), NticeList.jsp `fn_popupView` 호출 버튼 없음(L142~L148), IncMenuController의 미사용 NticeService 주입(L44~L45)
- [x] 결함성 소스: TB_COBZ_NTICE.TARGET_SE에 빈 값 저장(XML:L133,L147)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 수정·삭제 주체 정책과 현업 게시기간 노출 정책 확정
2. 관리·조회·팝업 API 계약 확정(공통 조회 DTO)
3. Mapper SQL 이관: 익명 블록 분해, 조회 기록 분리, 채번·mainList 결함 수정
4. 권한 매핑 재작성(관리 API ROLE_ADMIN·ROLE_MANAGE, 미등록 URL 정리)
5. 첨부 용량·확장자 서버 검증, 출력 이스케이프 확인
6. COM_930401·COM_940401·메인 대시보드·로그인 팝업 회귀 테스트
