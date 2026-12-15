# Bbsctt 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.29. `BbscttController`(`/bbs/*`)는 **범용 게시판의 게시물(BBSCTT)** 을 목록·조회·등록·수정·삭제·답글 처리하는 프로그램입니다. 메뉴는 `MENU_KND='BBS'`이고, 메뉴마다 `MENU_PARAM`(`?boardId=...`)으로 **게시판 마스터 ID(boardId)** 를 넘겨 같은 URL 묶음으로 서로 다른 게시판을 보여 줍니다. 현재 이 Controller를 쓰는 메뉴는 개발가이드(DEV_) 아래 2개뿐입니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| DEV_010300 | 개발가이드 > 게시판 (`?boardId=COM_00001`, MNGR_USE_AT=Y) | 기타 (개발가이드, MENU_TY_CD_ID `COM_005_001` = 시스템관리) | 진입(좌측/상단 메뉴 `goMenu`) + 화면 이동(form POST) | `/bbs/list.do`, `search.do`, `view.do`, `regist.do`, `modify.do`, `insert.do`, `update.do`, `delete.do`, `reply.do` | cosy/bbs/BbscttList.jsp:L40,L47,L108 / BbscttView.jsp:L95~L111,L122 / BbscttRegist.jsp:L97~L100,L163 / BbscttReply.jsp:L51,L63 |
| DEV_010400 | 개발가이드 > 이미지자료실 (`?boardId=COM_00002`, MNGR_USE_AT=N) | 기타 (개발가이드, `COM_005_001`) | 위와 동일 | 위와 동일 (같은 JSP 4개) | 위와 동일 |

출처: 메뉴 blueit/cpms/DATABASE/ETC/10.INSERT/00.INSERT_DEV_MENU.sql:L27~L28, 자원 COM_000005_01~08 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L439~L446, 메뉴-자원 00.INSERT_DEV_MENU.sql:L66~L82, 권한 L86~L96. (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

- 진입 방식: 메뉴 클릭 시 `goMenu(rscPttrn, menuId, menuParam)`이 `?boardId=COM_00001`을 hidden 필드(`boardId`)로 바꿔 `/bbs/list.do`에 **POST** 합니다(`selectedMenuParam`은 비움). 이후 화면에는 `boardId` hidden이 없고 `@SessionAttributes(types=BbscttVO.class)`로 세션에 보관된 VO의 boardId가 계속 쓰입니다. 출처: blueit/cpms/WebContent/js/common.js:L365~L382, L448~L485; cosy/bbs/BbscttController.java:L28; BbscttList.jsp:L5~L6
- 두 메뉴 모두 MENU_TY_CD_ID `COM_005_001`이라 권한은 **ROLE_ADMIN에만** 부여됩니다(ROLE_MANAGE는 `COM_005_002/003`, ROLE_STOPRT는 `COM_005_003`만). 즉 현재 운영 메뉴 체계에서는 시스템관리자 전용 샘플 게시판입니다. 출처: 00.INSERT_DEV_MENU.sql:L86~L96

### 메뉴별 동작 분기 (게시판 마스터 boardId 기준)

서버는 메뉴ID가 아니라 **boardId로 조회한 게시판 마스터(TB_COSY_BBS_BOARD) 설정**과 **메뉴 관리자 여부(menuMngrAt)** 로 분기합니다. `getBoardInfo()`가 BoardService.view 결과를 VO에 복사하고(BbscttController.java:L95~L115), 목록·등록·상세 진입 시 `CommonUtil.getMenuMngrAt()`을 넣습니다(L39~L53).

| 분기 지점 | 설정 값 / 조건 | DEV_010300 (게시판, COM_00001) | DEV_010400 (이미지자료실, COM_00002) | 출처 |
|---|---|---|---|---|
| 메뉴 관리자 여부 `menuMngrAt` | `TB_COSY_AUTH_MENU.MANAGE_AT` (메뉴 `MNGR_USE_AT='Y'`일 때만 의미) | MNGR_USE_AT=Y → MANAGE_AT 값에 따름. 초기 데이터는 MANAGE_AT='N'이라 기본 N | MNGR_USE_AT=N → **항상 N** | 00.INSERT_DEV_MENU.sql:L27~L28,L86; cosy/auth/AuthMenuMapper.xml:L114~L120; cosy/util/CommonUtil.java:L149~L173,L194~L201 |
| 게시판 유형 `boardTyCdId` / 확장 유형 `extsnTy` | 코드 COM_007: 001 일반('') / 002 이미지('I') / 003 질의응답('') / 004 개인('P'), `extsnTy = 코드.PARAM1` | 게시판 마스터 데이터 확인 필요 (메뉴명상 일반 추정) | 메뉴명상 이미지(`I`) 추정, 확인 필요 | BoardMapper.xml:L51~L53,L72~L73; DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L16,L110~L113 (**전부 주석 처리** → 코드 미등록 시 extsnTy NULL) |
| 목록 범위 | `extsnTy='P'`(개인) → 본인 글만 / `menuMngrAt != 'Y'` → 공개 글 + 스레드 내 본인 글 + 게시판 담당자 | 관리자 설정 시 비공개 글 포함 전체 | 항상 공개 글·본인 스레드·담당자만 | BbscttMapper.xml:L57~L68 |
| 첨부 표시·업로드 | `fileAtchAt='Y'`일 때 첨부 행. `extsnTy='I'`면 `/file/imageFileList.do`(썸네일), 아니면 `/file/fileList.do`. 업로드에 `pfileMaxNum=fileCnt`, `pfileMaxSize=fileSize`, `pfileExtsnTy=extsnTy` 전달 | 일반 첨부 목록 | 이미지 목록, 업로드 허용 확장자 = `Globals.FileImgExtsn`(jpg,jpeg,gif,png,bmp, 화면 제한) | BbscttView.jsp:L71~L90; BbscttRegist.jsp:L79~L91; cocm/file/FileController.java:L60~L64 |
| 분류(카테고리) | `ctgryAt='Y'` → 검색·등록에 분류 select, 등록 시 분류 필수(화면) | 마스터 설정에 따름 | 마스터 설정에 따름 | BbscttList.jsp:L9~L16; BbscttRegist.jsp:L60~L65,L151~L158 |
| 공개여부 | `othbcAt='Y'` → 공개/비공개 라디오 | 마스터 설정에 따름 | 마스터 설정에 따름 | BbscttRegist.jsp:L49~L57; BbscttView.jsp:L36~L46 |
| 공지 등록 | `(menuMngrAt='Y' or boardChrgAt='Y') and extsnTy != 'P'`일 때만 공지 라디오 노출 (**화면 제어만**) | 관리자·담당자 | 담당자만(관리자 불가) | BbscttRegist.jsp:L23~L46 |
| 답글(reply.do) | `replyAt='Y'` 이고 공지 아님. 질의응답(COM_007_003)은 관리자·담당자만, 그 외는 공개 글이거나 관리자·담당자 | 설정에 따름 | 설정에 따름 | BbscttController.java:L117~L152; BbscttView.jsp:L97~L106 |
| 담당자 알림 | 원글 등록 시 `chrgNtcnCnt > 0`이면 담당자에게 TrsmUtil 발송, 답글 등록 시 `ntcnReplyAt='Y'`이면 원글 작성자에게 발송 | 설정에 따름 | 설정에 따름 | BbscttServiceImpl.java:L88~L121 |
| 삭제 버튼 | 작성자 또는 관리자 또는 **게시판 담당자** 화면 노출 / 서버는 작성자 또는 관리자만 허용 | 담당자는 버튼이 보이나 서버에서 거부 | 동일 | BbscttView.jsp:L110; BbscttController.java:L79 |

### 교차 참조

- **BoardController**(`/cosy/board/*`, 게시판 마스터 관리, 별개 프로그램)와 `BoardService`·`BoardVO`를 공유합니다. `BbscttVO extends BoardVO`이고 BbscttController·BbscttServiceImpl이 `BoardService.view`·`trsmTargetArr`를 직접 호출합니다. 마스터 관리 화면에서 설정(첨부·답글·분류·공개·담당자)을 바꾸면 이 프로그램의 동작이 바로 바뀝니다. 게시판 삭제 시 게시물이나 메뉴 연결이 있으면 논리삭제(BoardServiceImpl.java:L46~L56). 출처: cosy/bbs/BoardController.java:L23~L31; BbscttVO.java:L2
- `IqrrsnMapper`(조회 이력)는 같은 패키지의 보조 Mapper로 이 문서 범위에 포함합니다.
- 리소스 권한 미등록 URL(`reply.do` 등) 처리 방식은 Rsc_pgm_request.md에 정리 예정 → 현재 문서 없음, **확인 필요**.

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
| 대상 시스템 | 다수 화면 공유 프로그램 — BbscttController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 게시물 JSP 4개(BbscttList/View/Regist/Reply)는 React 공통 게시판 컴포넌트로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | BbscttController(161줄), BbscttService(12줄), BbscttServiceImpl(110줄), BbscttMapper(18줄), BbscttVO(99줄), IqrrsnMapper(10줄), cosy/bbs/BbscttMapper.xml(175줄, SQL 7개), cosy/bbs/IqrrsnMapper.xml(26줄, SQL 2개), 검증 규칙 validator/cosy/bbs/Bbsctt.xml |
| 제외 범위 | BoardController·BoardService·BoardMapper·BoardCtgry*(게시판 마스터 관리, 의존 관계만 기술), GenericController/GenericServiceImpl, 첨부파일 공통(cocm/file), TrsmUtil(알림 공통) |
| 전환 원칙 | boardId 기반 범용 게시판 구조 유지, 권한·작성자 검증을 서버(인증 주체 기준)로 이동, 상속으로 생긴 미사용 URL 제거 |
| 전제 조건 | DB 스키마(TB_COSY_BBS_BBSCTT, TB_COSY_BBS_BBSCTT_IQRRSN) 변경 없음 |
| 제약 사항 | 같은 API를 boardId만 바꿔 여러 메뉴가 쓰므로 계약을 게시판 공통으로 고정. 신규 BBS 메뉴 추가 시 코드 변경 없이 동작해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 게시판 마스터(BOARD) | TB_COSY_BBS_BOARD. boardId별 유형·첨부(FILE_ATCH_AT/CNT/SIZE)·답글·분류·공개·알림 설정 |
| 게시물(BBSCTT) | TB_COSY_BBS_BBSCTT. PK(BOARD_ID, BBSCTT_ID). 답글은 UPPER_BBSCTT_ID·FRST_BBSCTT_ID·BBSCTT_DEPTH로 계층 |
| 조회 이력(IQRRSN) | TB_COSY_BBS_BBSCTT_IQRRSN. 사용자별 1회 기록, 조회수 = 이력 건수 |
| BBSCTT_TY | 'N' 공지 / 'C' 일반. 공지 기간(NOTICE_TY 'T' + NOTICE_DE)이 지나면 목록에서 'C'로 취급 |
| menuMngrAt | 현재 선택 메뉴의 관리자 여부(로그인 세션 LoginVO). MNGR_USE_AT='Y' 메뉴에서 MANAGE_AT='Y'면 Y |
| boardChrgAt | 로그인 사용자가 해당 게시판 담당자(TB_COSY_BBS_CHRG)인지 여부 (BoardMapper.xml:L67) |

테이블 DDL·게시판 마스터 초기 데이터(COM_00001, COM_00002)는 저장소 DATABASE에 없음(테이블명만 DATABASE/테이블_등록목록.sql:L8,L282~L285) → 컬럼 타입·제약 **확인 필요**.

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | BbscttController.java:L3~L4, BbscttServiceImpl.java:L6 |
| 퍼시스턴스 | MyBatis (+ mybatis-paginator) | MyBatis 3.5+ | 변경 | CONNECT BY 계층 쿼리 유지 |
| 뷰 | JSP + Tiles3(tilessub) | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=BbscttVO.class)`로 VO(boardId, bbscttId, updUserId, menuMngrAt 등)를 세션에 보관하며, 이후 요청이 세션 VO에 바인딩됩니다. 출처: BbscttController.java:L28

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cosy.bbs (이 문서 범위) | 게시물·조회이력 | 6 (Bbsctt* 5 + IqrrsnMapper) | |
| com.tyli.cpms.cosy.bbs (의존) | 게시판 마스터 | BoardService/BoardServiceImpl/BoardMapper/BoardVO | BoardController(/cosy/board/*)는 별개 프로그램 |
| com.tyli.cpms.cocm.file (의존) | 첨부 | FileService | |
| com.tyli.cpms.cosy.util.TrsmUtil (의존) | 알림 발송(Thread) | 1 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 6 | Controller / Service / ServiceImpl / Mapper / VO / IqrrsnMapper |
| Controller 수 / URL 수 | 1 / 상속 22종(URL 24개) + 추가 1(reply.do) | 오버라이드: modify, update, delete, addReference, addViewReference. 화면 실제 호출 9 |
| SQL Mapper XML 파일 / SQL 문 수 | 2 / 9 | BbscttMapper 7(select 3, insert 1, update 2, delete 1), IqrrsnMapper 2(merge 1, delete 1) |
| JSP 수 | 4 | BbscttList, BbscttView, BbscttRegist, BbscttReply |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | BbscttController.java:L23~L24 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap(list resultType) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | BbscttMapper.java:L7,L9; BbscttMapper.xml:L5 |
| 3 | org.springframework.security (AccessDeniedException) | 미확인(3.2 계열) | modify/reply 권한 거부 | Spring Security 7 | Boot 관리 | 변경 | BbscttController.java:L6,L59,L149 |
| 4 | com.github.miemiedev:mybatis-paginator | 미확인 | list.do 페이징(PageBounds) | 자체 페이징 / PageHelper | - | 대체 | GenericController.java:L154 |
| 5 | commons-validator | 미확인 | 제목·내용 필수 검증 | Bean Validation | Boot 관리 | 대체 | validator/cosy/bbs/Bbsctt.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| Commons FileUpload (CommonsMultipartResolver) | 미확인 | Jakarta 미지원, maxUploadSize 미설정(주석) | StandardServletMultipartResolver + spring.servlet.multipart.max-file-size | blueit/cpms/src/main/resources/spring/context-common.xml:L70~L74 |
| mybatis-paginator | 미확인 | 유지보수 중단 | 자체 페이징 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | **주석 처리되어 비활성**. 공통 기준선의 "L51 HTMLTagFilter (*.do)"는 주석 블록 안의 내용임 → 게시물 제목·내용은 치환 없이 저장 | 출력 이스케이프(React 기본) + 입력 검증 | blueit/cpms/WebContent/WEB-INF/web.xml:L43~L48(설명 주석), L49~L58(필터 정의 주석) |
| Filter | encodingFilter | CharacterEncodingFilter | utf-8 | server.servlet.encoding | web.xml:L30~L41 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가(TB_COSY_RSC, regex) | SecurityFilterChain | 공통 기준선 |
| Servlet | DispatcherServlet | - | *.do | /api/... | 공통 기준선 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | view(조회이력 MERGE + 조회), insert(첨부+SQL+알림), delete(답글·이력·첨부 연쇄) 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | BbscttMapper, IqrrsnMapper | @MapperScan | 변경 | 공통 기준선 |
| context-common.xml | CommonsMultipartResolver (maxUploadSize 주석, maxInMemorySize 200000000) | 첨부 업로드 | spring.servlet.multipart.* | 대체 | context-common.xml:L70~L74 |
| context-security.xml | egov-security, requestMatcherType=regex, sqlRolesAndUrl | `/bbs/*.do` + `\?boardId=...` 패턴 인가 | SecurityFilterChain + DB 권한 로딩 | 변경 | context-security.xml:L93,L106~L134 |
| context-properties.xml | fileCheckTy/fileWhiteList/fileBlackList/fileImgExtsn | 첨부 확장자 정책 | @ConfigurationProperties | 대체 | context-properties.xml:L48~L51 |
| layout.xml (Tiles) | `tilessub/**` | 게시판 레이아웃 | 제거 | 제거 | WebContent/WEB-INF/config/tiles/layout.xml |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.FileCheckTy | B (블랙리스트) | 첨부 확장자 검사 방식 | app.file.check-type | blueit/cpms/src/main/resources/egovProps/globals.properties:L135 |
| globals.properties | Globals.FileBlackList | exe, com, bat, dll, cpl, jsp, jspx, jspf, php, asp, dhtml, html, htm, js, sh, xml, xhtml, cgi, java, ini, css | 금지 확장자 | app.file.black-list | L139. **svg, war, jar, ps1, vbs 등 미포함** |
| globals.properties | Globals.FileImgExtsn | jpg, jpeg, gif, png, bmp | 이미지 게시판 허용(화면) | app.file.image-ext | L141 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(4-인자 생성자 `"/cosy/bbs","Bbsctt"`) | BbscttController.java:L29,L35 | URL 24개 자동 생성, JSP 경로 `tilessub/cosy/bbs/Bbsctt*` | 상속 제거, 게시물 API 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속(insert/view/delete 오버라이드) | BbscttServiceImpl.java:L18 | 첨부·결재(무동작) 공통 처리 | @Service 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | BbscttMapper.java:L9, IqrrsnMapper.java:L7 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | BbscttMapper.xml:L5 | 목록 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | BbscttController.java:L109~L113 | 마스터 조회 실패 삼킴 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | BbscttController.java:L59,L71,L90,L149 | 권한 없음 메시지 | MessageSource | 하 |
| EgovUserDetailsHelper(간접) | CommonUtil.getMenuMngrAt / CommonVO 초기화 | CommonUtil.java:L194~L201; cocm/com/CommonVO.java:L126,L129 | 메뉴 관리자 여부, 작성자 ID(suserId) | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 게시판 | com.tyli.cpms.cosy.bbs (egovframework.com.cop.bbs 계열을 자체 구현) | Y | 개발가이드 게시판 2종 | 이관(공통 게시판 API) | |
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | 게시물 첨부(UNITY_ID), 답글 삭제 시 첨부 삭제 | 업로드 API | GenericServiceImpl.java:L111~L113,L143; BbscttServiceImpl.java:L76 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) | Y | 담당자·답글 알림 | 비동기 이벤트(@Async/메시지) | BbscttServiceImpl.java:L94~L97,L109~L112 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함**(sanctnVriablNm 미전달 → 무동작) | 호출 제거 | GenericServiceImpl.java:L110~L146 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| API 형태 | 메뉴별 Controller / boardId 경로 변수 공통 API | 공통 API 권고 (`/api/boards/{boardId}/posts`) | 신규 BBS 메뉴를 코드 변경 없이 추가하는 현행 구조 유지 |
| 운영 필요성 | 개발가이드(DEV_) 메뉴 이관 / 공통 게시판으로만 유지 | 미결 | 두 메뉴 모두 ROLE_ADMIN 전용 샘플 메뉴 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cosy/bbs/BbscttMapper.xml | MyBatis 3 | BbscttMapper (GenericMapper + bbscttReplyList, updateDel) | 7 | CONNECT BY/START WITH/PRIOR, ROWNUM, NVL, SYSDATE, TO_CHAR, TO_DATE, LPAD, SUBSTR, `\|\|` | 계층 쿼리 유지(Oracle) 또는 재귀 CTE, 채번 개선 | 중 | src/main/resources/sqlmap/mappers/oracle/cosy/bbs/BbscttMapper.xml |
| cosy/bbs/IqrrsnMapper.xml | MyBatis 3 | IqrrsnMapper (GenericMapper) | 2 | MERGE ... USING DUAL, SYSDATE | 유지 (PK 확인) | 하 | .../cosy/bbs/IqrrsnMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | BBSCTT ⟕ PSN_USER(작성자명) ⟕ BBS_CTGRY ⟕ (IQRRSN 집계 = 조회수) | `BOARD_ID = #{boardId}`, `DEL_AT='N'`, 분류·제목/내용·작성자명 LIKE, 개인 게시판(`extsnTy='P'`)은 `UPD_USER_ID = #{suserId}`, 비관리자는 공개/본인 스레드/담당자 서브쿼리. CONNECT BY 계층 정렬, 기간 지난 공지는 'C' 취급. 목록에 BBSCTT_CN(내용) 전체 포함 | CONNECT BY, PRIOR, ROWNUM, NVL, TO_CHAR, SYSDATE | list.do/search.do(paginator), (상속) listAll/ajaxList/ajaxListAll | XML:L5~L73 |
| view | select (BbscttVO) | BBSCTT ⟕ PSN_USER ⟕ BBS_CTGRY | boardId + bbscttId. 조회수(IQRRSN COUNT), 미삭제 답글 수. **공개여부·작성자 조건 없음** | TO_CHAR, TO_DATE | view.do, modify.do, (상속) ajaxView, chrgNtcnSend(원글 작성자 조회) | XML:L75~L106; BbscttServiceImpl.java:L106 |
| insert | insert (selectKey BEFORE) | BBSCTT | BBSCTT_ID = `YYYYMMDD_` + `LPAD(MAX(SUBSTR(...,10))+1,5,'0')` (게시판·일자 단위). BBSCTT_TY 기본 'N'(**NVL 기본값이 공지**), 공개 기본 'Y', 답글이면 DEPTH+1, FRST_BBSCTT_ID 기본 자기 ID. RGS/UPD_USER_ID = `#{suserId}` | NVL, SYSDATE, TO_CHAR, LPAD, SUBSTR, TO_NUMBER | insert.do(원글·답글), (상속) ajaxInsert, save 없음 | XML:L108~L126 |
| update | update | BBSCTT | 분류·유형·공지·공개·제목·내용 + **BBSCTT_DEPTH, FRST_BBSCTT_ID, UPPER_BBSCTT_ID, UNITY_ID, DEL_AT까지 요청/세션 값으로 덮어씀**. UPD_USER_ID = `#{suserId}` | SYSDATE | update.do, (상속) ajaxUpdate | XML:L128~L146 |
| delete | delete | BBSCTT | PK 조건만 | - | delete.do(원글 + 답글 반복), (상속) ajaxDelete | XML:L148~L152; BbscttServiceImpl.java:L67~L80 |
| bbscttReplyList | select | BBSCTT | 대상 글 하위 전체 답글(자기 제외) CONNECT BY | CONNECT BY, PRIOR | BbscttServiceImpl.delete | XML:L155~L167 |
| updateDel | update | BBSCTT | DEL_AT='Y' 논리삭제 | - | **호출처 없음**(BbscttService.updateDel 정의만, Controller 미사용) | XML:L169~L174; BbscttServiceImpl.java:L62~L64 |
| (Iqrrsn) save | merge | BBSCTT_IQRRSN | (boardId, bbscttId, suserId) 없으면 INSERT → 사용자당 1회 | MERGE USING DUAL, SYSDATE | BbscttServiceImpl.view (view.do·modify.do·ajaxView 모두) | IqrrsnMapper.xml:L5~L19; BbscttServiceImpl.java:L57~L60 |
| (Iqrrsn) delete | delete | BBSCTT_IQRRSN | boardId + bbscttId | - | 답글 삭제 시만(원글 이력은 미삭제) | IqrrsnMapper.xml:L21~L25; BbscttServiceImpl.java:L75 |

**${} 사용 위치 (SQL Injection 위험)**: 없음 (두 XML 전수 검색). 단 list.do/search.do는 paginator `Order.formString(sortString)`으로 요청의 정렬 문자열을 ORDER BY에 붙이는 경로가 있으므로(GenericController.java:L792~L806) paginator의 정렬 문자열 검증 방식은 **확인 필요**. 또한 list SQL이 이미 `ORDER BY ... ROWNUM`으로 끝나 paginator 정렬이 덧붙을 때 계층 순서가 깨질 수 있음(확인 필요).

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B). IqrrsnMapper도 GenericMapper를 상속하지만 `save`·`delete`만 있습니다.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | BbscttServiceImpl 전체 | @Transactional | GenericServiceImpl.java:L26 |
| view | 조회 이력 MERGE(쓰기) 후 조회 → 조회 화면도 쓰기 트랜잭션 | view/modify/ajaxView | 조회수 기록을 별도 메서드로 분리, 조회는 readOnly | BbscttServiceImpl.java:L57~L60 |
| insert | 첨부 저장(comFile "S") → 결재(무동작) → SQL → 결재(무동작) → **알림 Thread 시작(트랜잭션 커밋 전)** | 한 트랜잭션 + 비동기 Thread | 커밋 후 이벤트(@TransactionalEventListener)로 알림 | BbscttServiceImpl.java:L43~L47,L88~L121; GenericServiceImpl.java:L110~L120 |
| delete | 답글별 (SQL 삭제 → 이력 삭제 → 첨부 물리삭제) 반복 → 원글 첨부(comFile "D") → SQL 삭제 | 한 트랜잭션. 첨부 물리파일 삭제는 롤백 불가 | 파일 삭제를 커밋 후로 | BbscttServiceImpl.java:L67~L80 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 게시물 ID BBSCTT_ID | selectKey `YYYYMMDD_NNNNN` = 같은 게시판·같은 날 MAX+1 (일 99,999건 한도). 동시 등록 시 같은 값 → PK 위반 가능 | TB_COSY_BBS_BBSCTT | 시퀀스 기반 또는 PK 위반 재시도 (XML:L109~L114) |
| 첨부 통합 ID UNITY_ID | FileService.comFile에서 unityIdService 채번 + 암호화 | 공통 | 첨부 공통 문서 |
| 조회수 | 별도 카운터 컬럼 없음. IQRRSN 행 수(사용자당 1행) → **고유 조회자 수**. 목록은 게시판 단위 GROUP BY 서브쿼리 | TB_COSY_BBS_BBSCTT_IQRRSN | 현행 의미(고유 조회자) 유지 여부 결정, 목록 집계 성능 확인 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: `super(BbscttVO, BbscttService, "/cosy/bbs", "Bbsctt")` → `filePath=tilessub/cosy/bbs`, `fileSuffix=Bbsctt`, `urlBase=/bbs` (GenericController.java:L84~L91,L889~L915). redirect URL에는 `CommonUtil.getSelectedMenuParam()`이 붙음(L846~L850). 권한 등록 열: TB_COSY_RSC 등록 여부(INSERT_COMSOL_MENU.sql:L439~L446, 메뉴 연결 00.INSERT_DEV_MENU.sql:L66~L82).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| BbscttController(상속, addReference 오버라이드) | /bbs/list.do | POST(goMenu/goAction) | String(뷰) | tilessub/cosy/bbs/BbscttList. 새 VO + boardId 유지 + 마스터 설정 + menuMngrAt | DEV_010300·DEV_010400 메뉴 진입, 목록 버튼 | COM_000005_01 | GET /api/boards/{boardId}/posts?page,size,ctgryId,srchTy,srchWrd | 변경 | GenericController.java:L143~L164; BbscttController.java:L38~L46; BbscttList.jsp; BbscttView.jsp:L95 |
| BbscttController(상속) | /bbs/search.do | POST | String(뷰) | 동일 JSP. **addReference를 호출하지 않아** 세션 VO의 menuMngrAt·extsnTy를 그대로(또는 요청값으로) 사용 | 검색 버튼, 페이지 이동 | COM_000005_02 | 위 목록 API에 통합 | 변경 | GenericController.java:L149~L151; BbscttList.jsp:L40 |
| BbscttController(상속, addViewReference 오버라이드) | /bbs/view.do | POST | String(뷰) | tilessub/cosy/bbs/BbscttView. 조회 이력 MERGE 후 조회 | 목록 행 클릭, insert/update 후 redirect | COM_000005_03 | GET /api/boards/{boardId}/posts/{bbscttId} (+ 조회 기록) | 변경 | GenericController.java:L203~L218; BbscttServiceImpl.java:L57~L60; BbscttList.jsp:L106~L109 |
| BbscttController(상속) | /bbs/regist.do | POST | String(뷰) | tilessub/cosy/bbs/BbscttRegist (addReference) | 목록·상세 "등록" | COM_000005_04 | 화면 전용 → 게시판 설정 API 재사용 (GET /api/boards/{boardId}) | 제거 | GenericController.java:L228~L236; BbscttList.jsp:L47; BbscttView.jsp:L96 |
| BbscttController(오버라이드) | /bbs/modify.do | POST | String(뷰) | `updUserId != suserId`면 AccessDeniedException, 아니면 조회 후 BbscttRegist | 상세 "수정"(작성자만 노출) | COM_000005_05 | 화면 전용 → 상세 API 재사용 | 제거 | BbscttController.java:L55~L62; BbscttView.jsp:L107~L109 |
| BbscttController(상속) | /bbs/insert.do | POST(multipart) | ModelAndView(RedirectView) | 성공·실패 모두 `/bbs/view.do` redirect + Flash. 검증 실패 시 BbscttRegist | 등록 "저장", **답글 저장** | COM_000005_06 | POST /api/boards/{boardId}/posts (답글은 parentId 포함 또는 POST .../posts/{id}/replies) | 변경 | GenericController.java:L308~L332; BbscttRegist.jsp:L163; BbscttReply.jsp:L63 |
| BbscttController(오버라이드) | /bbs/update.do | POST(multipart) | ModelAndView(RedirectView) | `updUserId == suserId`면 저장 후 view.do, 아니면 modify.do redirect + 권한 없음 | 수정 "저장" | COM_000005_07 | PUT /api/boards/{boardId}/posts/{bbscttId} | 변경 | BbscttController.java:L64~L74; BbscttRegist.jsp:L163 |
| BbscttController(오버라이드) | /bbs/delete.do | POST(goDelete) | ModelAndView(RedirectView) | 작성자 또는 menuMngrAt=Y면 답글 연쇄 삭제 후 list.do, 아니면 Referer 기준 view/modify redirect | 상세·수정 "삭제" | COM_000005_08 | DELETE /api/boards/{boardId}/posts/{bbscttId} | 변경 | BbscttController.java:L76~L93; BbscttView.jsp:L117~L123; BbscttRegist.jsp:L100 |
| BbscttController(추가) | /bbs/reply.do | POST | String(뷰) | 답글 권한 판단 후 tilessub/cosy/bbs/BbscttReply (원글 제목·내용 인용, 깊이·상위 ID 세팅), 권한 없으면 AccessDeniedException | 상세 "답변" | **미등록** (TB_COSY_RSC에 `/bbs/reply.do` 없음) → 처리 방식 확인 필요(Rsc 문서) | 화면 전용 → 답글 등록 API에 권한 검증 이동 | 제거 | BbscttController.java:L117~L152; BbscttView.jsp:L100,L103 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /bbs/listAll.do, searchAll.do | 동작(전체 목록, BbscttList 뷰) | 미등록 | 제거 | GenericController.java:L174 |
| /bbs/save.do, ajaxSave.do | 실패(`save` SQL 없음) | 미등록 | 제거 | L273, L537 |
| /bbs/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` SQL 없음) | 미등록 | 제거 | L378, L642 |
| /bbs/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /bbs/ajaxList.do, ajaxListAll.do, ajaxView.do | 동작(JSON). ajaxView도 조회 이력 기록 | 미등록 | 제거 | L472, L494, L515 |
| /bbs/ajaxInsert.do | 동작(insert와 같은 저장 + 알림, **작성자 검증 없음**) | 미등록 | 제거 | L572 |
| /bbs/ajaxUpdate.do | 동작. **update.do의 작성자 검사 오버라이드를 거치지 않는 우회 경로** | 미등록 | 제거 | L607; BbscttController.java:L64 (update만 오버라이드) |
| /bbs/ajaxDelete.do | 동작. **delete.do의 작성자·관리자 검사를 거치지 않는 우회 경로**(답글 연쇄 삭제 포함) | 미등록 | 제거 | L669; BbscttController.java:L76 (delete만 오버라이드) |
| /bbs/exceldown.do | 빈 응답 | 미등록 | 제거 | L697~L701 |
| /bbs/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·JSP 없음) | 미등록 | 제거 | L710, L739 |

미등록 URL의 실제 차단 여부는 egov-security의 미등록 자원 처리에 달려 있어 **확인 필요**(Rsc_pgm_request.md 미작성).

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /bbs/{동작}.do + 세션 VO의 boardId | /api/boards/{boardId}/posts[/{bbscttId}] (boardId 경로 변수, 세션 의존 제거) |
| 요청 파라미터 | @ModelAttribute VO(BoardVO 상속 필드 전부 바인딩) + multipart | JSON DTO (ctgryId, bbscttTy, noticeTy, noticeDe, bbscttOthbcAt, bbscttSj, bbscttCn, unityId, parentId) |
| 응답 형식 | JSP + Flash(resultCd) | { code, message, data } |
| 오류 응답 | AccessDeniedException → accessDenied 페이지, 그 외 삼킴 | 403/404/422 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit) + 계층 정렬 | page, size, total (계층 정렬 유지) |
| 날짜 형식 | NOTICE_DE 'YYYY-MM-DD' ↔ 저장 시 '-' 제거 | ISO-8601 date |
| 게시판 설정 | 매 요청마다 BoardService.view로 VO에 복사 | GET /api/boards/{boardId} 설정 API 분리 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`, `updUserId`, `menuMngrAt`, `boardChrgAt`, `extsnTy`, `replyAt`, `boardTyCdId`, `delAt`, `frstBbscttId`, `upperBbscttId`, `bbscttDepth` 등이 요청값으로 덮어써짐 | 이 Controller 전체 | 요청 DTO에서 제외, 서버 계산 | BbscttController.java:L154~L159 |
| @SessionAttributes(types=BbscttVO) | 세션 | 목록·상세에서 세션에 둔 VO를 다음 요청이 이어 받음. boardId·bbscttId·updUserId·FRST/UPPER ID가 hidden 없이도 유지됨. 탭 2개(서로 다른 게시판)를 열면 값이 섞임 | 이 Controller 전체 | 제거 | BbscttController.java:L28; BbscttList.jsp:L5~L6; BbscttRegist.jsp:L7 |
| CustomInterceptor / IncMenuVO | Interceptor | selectedMenuId 설정 시 menuMngrAt 계산(LoginVO) | 전체 | 인증 주체 + 메뉴 권한 서비스 | cocm/layout/IncMenuVO.java:L59~L72; CommonUtil.java:L149~L173 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| modify·reply 권한 없음: AccessDeniedException → Security accessDenied 페이지 | BbscttController.java:L58~L60,L148~L150 | 403 응답 |
| update·delete 권한 없음: Flash 메시지 + redirect | L69~L72, L81~L91 | 403 응답 |
| delete 거부 시 `request.getHeader("referer")`가 null이면 NPE(500) | BbscttController.java:L84~L85 | Referer 의존 제거 |
| reply: `Integer.parseInt(bbscttDepth)` 빈 값이면 NumberFormatException | BbscttController.java:L136 | DTO 검증 |
| 게시판 마스터 조회 실패 삼킴 → 설정값 기본값으로 화면 표시 | BbscttController.java:L109~L113 | 404(없는 게시판) |
| view/list 예외 삼킴 | GenericController.java:L157~L161,L212~L216 | 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 게시물 첨부 업로드 | `fileAtchAt='Y'`일 때 `/file/fileUpload.do` include → insert/update에서 GenericServiceImpl이 comFile("S") → FileUtil.getFileInfoList | **용량**: multipartResolver maxUploadSize 주석 → 무제한(context-common.xml:L73). 게시판 FILE_SIZE를 `pfileMaxSize`로 넘기지만 FileUpload.jsp에서 사용하지 않음(grep 결과 없음) → 미적용. **개수**: `pfileMaxNum=fileCnt`는 화면 MultiSelector에서만 제한(FileUpload.jsp:L50), 서버 검증 없음. **확장자**: FileCheckTy=B → FileUtil.fileLmttCheck 블랙리스트 서버 검사(FileUtil.java:L585~L595,L676~L700). 금지 파일은 오류 없이 **조용히 건너뜀**(L199~L201). mimetypeAllowCheck는 마지막에 `returnType = true`로 항상 통과(FileUtil.java:L671 부근). 이미지 게시판(extsnTy=I)의 이미지 확장자 제한은 화면 전용(FileController.java:L60~L64) | 업로드 API에서 용량·개수·확장자(화이트리스트, 게시판별)를 서버 검증, 거부 시 오류 반환 |
| 첨부 조회 | 상세 `/file/fileList.do`(일반) / `/file/imageFileList.do`(이미지) | - | 파일 목록 API (BbscttView.jsp:L71~L90) |
| 첨부 삭제 | 원글: comFile("D") — 상세 FileList.jsp가 `fileVriablNm` hidden을 넣어 동작(cocm/file/FileList.jsp:L7~L8). 답글: deleteFile(unityId,"",true,false) 반복 | - | 삭제 API에서 함께 삭제 (BbscttServiceImpl.java:L76) |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 게시판 식별 | 세션 VO가 아닌 URL 경로의 boardId로 식별. 메뉴→boardId 매핑은 메뉴 API(MENU_PARAM)에서 제공 |
| 인증 | 작성자·관리자·담당자 여부는 서버 인증 주체와 DB로 판단 |
| CSRF | insert/update/delete에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | 자원 COM_000005_01~08(list, search, view, regist, modify, insert, update, delete)을 DEV_010300·DEV_010400 두 메뉴에 연결. `/bbs/reply.do`는 미등록 | 게시판 공통 API 권한 + 게시판별 권한 | INSERT_COMSOL_MENU.sql:L439~L446; 00.INSERT_DEV_MENU.sql:L66~L82 |
| 메뉴별(boardId별) URL 구분 | sqlRolesAndUrl이 메뉴 자원 URL에 `'\'||MENU_PARAM`을 붙여 `/bbs/list.do\?boardId=COM_00001` 형태의 regex를 만들고, 모든 보안 자원에 `RSC_PTTRN||'.*'` + 권한 `ROLE_`(부여 대상 없음) 행을 추가. 그러나 화면은 boardId를 **POST 본문(hidden)** 으로 보내고 이후 요청에는 boardId가 아예 없음(세션 VO). regex가 쿼리스트링 없는 `/bbs/list.do`와 어떻게 매칭되는지, 다른 파라미터가 붙을 때 통과하는지 **확인 필요**(Rsc 문서 예정) | boardId를 경로 변수로 받고 게시판별 권한을 서버에서 검사 | context-security.xml:L93,L106~L134; common.js:L365~L382 |
| 역할 | 두 메뉴 모두 `COM_005_001` → ROLE_ADMIN만 메뉴·자원 권한 보유 | 운영 메뉴로 쓸 경우 권한 재설계 | 00.INSERT_DEV_MENU.sql:L86~L96 |
| 다른 게시판 접근 | boardId가 바인딩 가능한 VO 필드 → `/bbs/*` 접근 권한이 있으면 요청에 boardId를 바꿔 다른 게시판 글 목록·조회·작성 가능(서버의 boardId별 권한 검사 없음) | 게시판별 권한 검사 | BbscttController.java:L154~L159; BbscttMapper.xml:L42 |
| 메뉴 관리자 menuMngrAt | 로그인 세션(LoginVO)에서 계산하지만 list.do·regist.do·view.do에서 **VO 필드**에 복사해 사용. search.do는 addReference를 거치지 않아 요청 `menuMngrAt=Y`가 그대로 SQL 조건에 쓰임 → **비공개 글 열람 우회**. delete.do도 VO의 menuMngrAt로 판단 → `menuMngrAt=Y`로 **타인 글 삭제 우회** | 서버에서 매번 인증 주체로 계산, 요청값 무시 | BbscttController.java:L44,L51,L79; GenericController.java:L149~L151; BbscttMapper.xml:L63~L68 |
| 작성자 | INSERT/UPDATE의 RGS/UPD_USER_ID = `#{suserId}`(CommonVO 초기값 = 세션 사용자). DISALLOWED_FIELDS 빈 배열이라 요청 `suserId`로 작성자 위조 가능 | 서버 주입 | CommonVO.java:L126,L129; BbscttMapper.xml:L124,L143 |

#### 8.1.1 작성자 외 수정·삭제 서버 검증 (상세)

| 동작 | 서버 검증 | 우회 가능 여부 | 출처 |
|---|---|---|---|
| modify.do | `entity.getUpdUserId().equals(entity.getSuserId())` — 둘 다 **VO 필드**(세션 VO 또는 요청값). DB의 실제 작성자를 다시 조회하지 않음 | 요청에 `updUserId`와 `suserId`를 같은 값으로 보내면 통과(상세 조회 전에 비교하므로 DB 값으로 덮이기 전) | BbscttController.java:L55~L62 |
| update.do | 위와 같은 VO 비교. UPDATE WHERE는 boardId+bbscttId뿐 | `bbscttId=타인글`, `updUserId=suserId=임의값`으로 **타인 글 수정 가능**. 동시에 suserId 값이 UPD_USER_ID로 기록되어 수정자도 위조. 또한 DEL_AT·FRST/UPPER_BBSCTT_ID·DEPTH도 요청값으로 변경 가능(글을 다른 스레드로 이동, 숨김) | BbscttController.java:L64~L74; BbscttMapper.xml:L128~L146 |
| delete.do | VO 비교 또는 VO의 `menuMngrAt='Y'` | `menuMngrAt=Y` 하나로 타인 글 삭제. 원글 삭제 시 **타인이 쓴 답글 전체도 연쇄 물리삭제** | BbscttController.java:L76~L93; BbscttServiceImpl.java:L67~L80 |
| ajaxUpdate.do / ajaxDelete.do / ajaxInsert.do | **검증 없음**(오버라이드 안 됨) | 권한 등록 처리 방식에 따라 직접 호출로 수정·삭제 가능(확인 필요) | GenericController.java:L572~L687 |
| reply.do | replyAt·boardTyCdId·menuMngrAt·boardChrgAt·bbscttOthbcAt를 **VO 필드**로 판단 | 요청값으로 모두 조작 가능. 실제 저장은 insert.do라 답글 권한은 서버에서 전혀 강제되지 않음(질의응답 게시판에서 일반 사용자도 답변 등록 가능) | BbscttController.java:L117~L150 |
| 공지 등록 | 화면에서 관리자·담당자에게만 공지 라디오 노출. 서버 검증 없음. insert SQL은 `NVL(#{bbscttTy},'N')`이라 bbscttTy가 비면 공지로 저장, VO 기본값은 'C' | 일반 사용자가 `bbscttTy=N`으로 공지 고정 가능 | BbscttRegist.jsp:L23; BbscttMapper.xml:L121; BbscttVO.java:L5 |
| 비공개 글 상세 | view SQL에 공개여부·작성자 조건 없음 | bbscttId만 알면 비공개 글 열람(ID가 `YYYYMMDD_NNNNN`으로 추측 쉬움) | BbscttMapper.xml:L104~L105 |
| 화면-서버 불일치 | 상세 화면은 게시판 담당자(boardChrgAt)에게 삭제 버튼을 보여주나 서버는 담당자를 허용하지 않음 → 담당자 삭제 실패 | 정책 결정 필요 | BbscttView.jsp:L110; BbscttController.java:L79 |

#### 8.1.2 XSS (상세)

| 항목 | AS-IS | 평가 | 출처 |
|---|---|---|---|
| 서버 입력 필터 | HTMLTagFilter **비활성**(web.xml 주석) → 제목·내용·기타 필드가 원문 그대로 DB 저장. 활성이었더라도 multipart 요청(등록·수정)에는 적용되지 않는다고 web.xml 주석 자체가 명시 | 서버 필터 없음 | web.xml:L43~L58 |
| 에디터 | **HTML 에디터 없음**. 내용은 일반 `<form:textarea>` 입력, 상세에서도 disabled textarea로 표시 → 사용자 HTML이 렌더링되지 않음 | 내용 필드의 저장형 XSS 위험 낮음 | BbscttRegist.jsp:L75; BbscttView.jsp:L69 |
| 목록·상세 출력 | 제목·분류명·작성자명·조회수·일자 모두 `<c:out>`. textarea는 Spring form 태그(기본 HTML 이스케이프, defaultHtmlEscape 설정 없음) | 안전 | BbscttList.jsp:L83,L89~L94; BbscttView.jsp:L52~L65 |
| 답글 화면 | 원글 내용은 `<c:out>`으로 textarea에 인용. 제목은 `form:input`의 `value="${bbscttSjRe} ${bbscttVO.bbscttSj}"` 동적 속성(이스케이프 여부 확인 필요) | 확인 필요 | BbscttReply.jsp:L19,L26~L30 |
| JS 문맥 raw EL | 등록·수정 화면 스크립트에 `"${bbscttVO.bbscttTy}"`, `"${bbscttVO.noticeTy}"`를 **이스케이프 없이** 출력. 두 값은 요청으로 바인딩·저장 가능(서버 값 검증 없음) → `"`·`</script>`를 넣어 저장하면 수정 화면을 여는 사용자에게 저장형 XSS | **위험** | BbscttRegist.jsp:L167,L169 |
| 기타 raw EL | `fn_view('${r.bbscttId}')`(서버 채번 값, 낮음), `goAction("/bbs/${registFlag}.do")`(서버 계산, 낮음) | 낮음 | BbscttList.jsp:L74; BbscttRegist.jsp:L163 |
| 클라이언트 함수 | common.js `clearXSS`(이 프로그램 JSP에서는 미사용) | - | blueit/cpms/WebContent/js/common.js:L2701 |
| TO-BE | React 기본 이스케이프로 출력, HTML 에디터 도입 시 서버 측 HTML sanitizer(허용 태그 화이트리스트) 필수. bbscttTy·noticeTy 등 코드 값은 서버에서 enum 검증 | REQ-SEC-005 | |

#### 8.1.3 조회수 증가 방식

view.do(그리고 modify.do, ajaxView.do)가 `BbscttServiceImpl.view`를 부를 때마다 `IqrrsnMapper.save`(MERGE)로 (게시판, 게시물, 사용자) 이력이 없을 때만 1행 INSERT → 조회수는 **고유 조회자 수**이며 새로고침으로 늘지 않음. 작성자 본인 조회와 수정 화면 진입도 집계됨. 동시 조회 시 MERGE 경합으로 중복 행 또는 PK 위반 가능성은 테이블 PK 확인 필요. 원글 삭제 시 원글의 이력 행은 지우지 않아(답글 이력만 삭제) 고아 행 발생. 출처: BbscttServiceImpl.java:L57~L60,L75; IqrrsnMapper.xml:L5~L25; BbscttMapper.xml:L34~L41,L86

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음 (paginator sortString은 확인 필요)
- [ ] XSS: 서버 필터 비활성. 제목·내용 출력은 이스케이프됨. **BbscttRegist.jsp:L167,L169 JS 문맥 raw EL** 조치 필요
- [ ] CSRF: insert/update/delete 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → suserId·updUserId·menuMngrAt·delAt 등 조작으로 작성자 위조, 타인 글 수정·삭제, 비공개 글 열람 (8.1.1)
- [ ] **상속 우회 URL**: ajaxUpdate/ajaxDelete/ajaxInsert는 오버라이드한 권한 검사를 거치지 않음
- [ ] **게시판 간 접근**: boardId 요청 변경으로 다른 게시판 접근
- [ ] 첨부: 용량 무제한, 개수 서버 미검증, 블랙리스트 방식(svg 등 누락), 금지 파일 무응답 스킵, MIME 검사 무력화
- [ ] 오류 응답: Referer 없을 때 NPE 500

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 담당자 알림 | 사내 메일/메시지(TrsmUtil, TB_COSY_TRSM_KND) | 송신 | `new TrsmUtil().setTrsm("COM_007", 발신자, 수신자[], VO맵); start()` (Thread) | 원글 등록 시 `chrgNtcnCnt > 0` → 담당자(BoardService.trsmTargetArr) | 이벤트 | 커밋 후 비동기 이벤트 | BbscttServiceImpl.java:L88~L98. **발송 종류 COM_007은 기초 데이터상 '결재(최종완료) 참조자'**(INSERT_COMSOL_BASIS.sql:L138) → 템플릿 불일치 확인 필요 |
| 답글 알림 | 동일 | 송신 | `setTrsm("COM_008", ...)` | 답글 등록 시 `ntcnReplyAt='Y'` → 원글 작성자 | 이벤트 | 동일 | BbscttServiceImpl.java:L101~L113. **COM_008 발송 종류는 기초 데이터에 없음** → 확인 필요 |
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음**(sanctnVriablNm 미전달로 무동작) | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L146 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 접속 로그 | CustomInterceptor 공통 시스템 로그 | 공통 문서 |
| 알림 Thread 실패 | Thread 내부 처리(호출 측에서 결과 모름) | 이벤트 처리 실패 로그·재시도 |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 동시성 | 같은 게시판에 같은 날 동시 등록 시 BBSCTT_ID PK 위반 없이 모두 저장 | 동시 10건 성공 | 동시성 테스트 |
| NF-002 | 성능 | 게시물 목록(계층 정렬 + 조회수 집계) 조회 | 1만 건 게시판에서 평균 500ms 이내 | API 부하 테스트 |
| NF-003 | 보안 | 첨부 용량·개수·확장자 서버 검증 | 게시판 설정값 초과 시 100% 거부 | 보안 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 작성자/관리자/담당자별 수정·삭제·답글 권한, 답글 연쇄 삭제, 조회 이력 1회 기록 | 분기 100% |
| SQL 결과 비교 | list(관리자/비관리자/개인 게시판), view AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | DEV_010300(boardId=COM_00001): 목록→등록→상세→수정→답글→삭제 / DEV_010400(COM_00002): 이미지 첨부 등록·조회 | 시나리오 통과 |
| 보안 | suserId·updUserId·menuMngrAt 위조, boardId 변경, ajaxUpdate/ajaxDelete 직접 호출, bbscttTy 스크립트 주입 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 게시물 목록·상세·등록·수정·삭제·답글 API를 명시 작성한다(regist/modify/reply 화면 이동은 프론트로 이전) | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException 의존과 무의미한 결재 호출을 제거한다 | 5.1, 5.2, 10 | TC-EGV-002 | |
| REQ-DAT-001 | BbscttMapper.xml SQL 7개·IqrrsnMapper.xml SQL 2개를 이관하고 list·view 결과(계층 정렬, 기간 지난 공지 처리, 조회수)가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | BBSCTT_ID 채번을 동시 등록에 안전한 방식으로 바꾼다 | 6.4, NF-001 | TC-DAT-002 | |
| REQ-DAT-003 | update SQL에서 계층 컬럼(FRST/UPPER_BBSCTT_ID, BBSCTT_DEPTH)과 DEL_AT을 수정 대상에서 제외한다 | 6.2, 8.1.1 | TC-DAT-003 | |
| REQ-DAT-004 | 삭제 정책(물리 연쇄삭제 / updateDel 논리삭제)을 결정하고, 원글 조회 이력도 함께 삭제한다 | 6.2, 8.1.3 | TC-DAT-004 | |
| REQ-DAT-005 | 조회수를 고유 조회자 수로 유지할지 결정하고, 조회 기록을 조회 트랜잭션과 분리한다(수정 화면 진입은 집계 제외) | 6.3, 8.1.3 | TC-DAT-005 | |
| REQ-DAT-006 | insert의 `NVL(bbscttTy,'N')` 기본값(공지)을 일반('C')으로 바로잡는다 | 6.2, 8.1.1 | TC-DAT-006 | |
| REQ-WEB-001 | 게시물 API를 boardId 경로 변수 기반 게시판 공통 API로 설계해 DEV_010300·DEV_010400 및 향후 BBS 메뉴가 같은 계약으로 호출하게 한다 | 공유 현황, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | 게시판 마스터 설정(첨부·답글·분류·공개·유형) 조회를 별도 API로 분리하고, 설정에 따른 분기(메뉴별 분기 표)를 서버·프론트에서 동일하게 적용한다 | 메뉴별 동작 분기, 7.2 | TC-WEB-002 | |
| REQ-WEB-003 | @SessionAttributes 세션 VO 의존을 없애 boardId·bbscttId를 요청 경로로 받는다 | 7.3 | TC-WEB-003 | |
| REQ-WEB-004 | 상속 URL(ajaxInsert/ajaxUpdate/ajaxDelete 우회 경로, 실패 URL)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-004 | |
| REQ-WEB-005 | 권한 거부·없는 게시물·Referer 부재를 403/404로 응답하고 NPE를 없앤다 | 7.4 | TC-WEB-005 | |
| REQ-SEC-001 | 작성자(suserId)·수정 권한 판단 값(updUserId, menuMngrAt, boardChrgAt)은 요청에서 받지 않고 인증 주체와 DB 조회로 결정한다 | 7.3, 8.1, 8.1.1 | TC-SEC-001 | |
| REQ-SEC-002 | 수정은 DB상 작성자만, 삭제는 작성자·메뉴 관리자(·게시판 담당자 여부 결정)만 서버에서 허용한다 | 8.1.1 | TC-SEC-002 | |
| REQ-SEC-003 | 답글 등록 권한(질의응답 게시판은 관리자·담당자만)과 공지 등록 권한을 등록 API에서 검증한다 | 8.1.1 | TC-SEC-003 | |
| REQ-SEC-004 | 게시판별(boardId) 접근 권한을 서버에서 검사하고, 비공개 글 상세 조회에 공개여부·작성자·담당자 조건을 적용한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 출력은 React 기본 이스케이프로 하고, 코드 값(bbscttTy, noticeTy)은 enum 검증한다. HTML 에디터 도입 시 서버 sanitizer를 적용한다 | 8.1.2 | TC-SEC-005 | |
| REQ-SEC-006 | 메뉴 MENU_PARAM(boardId) 기반 URL 권한 매칭을 경로 변수 기반 권한으로 재설계하고, 미등록 `/bbs/reply.do` 처리 결과를 Rsc 문서 기준으로 확인한다 | 8.1 | TC-SEC-006 | |
| REQ-SEC-007 | insert/update/delete에 CSRF 토큰을 적용한다 | 8.2 | TC-SEC-007 | |
| REQ-INT-001 | 담당자·답글 알림을 커밋 후 비동기 이벤트로 바꾸고, 발송 종류 코드(COM_007/COM_008)를 게시판 전용으로 정정한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 조회·마스터 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4, 11 | TC-LOG-001 | |
| REQ-NF-001 | 첨부 용량(게시판 FILE_SIZE)·개수(FILE_CNT)·확장자(화이트리스트, 이미지 게시판은 이미지 전용)를 서버에서 검증하고 거부 시 오류를 반환한다 | 7.5, NF-003 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (boardId 공통 URL)**: 두 메뉴(및 향후 모든 BBS 메뉴)가 같은 Controller·SQL·JSP를 boardId만 바꿔 씀. 예를 들어 이미지자료실용으로 첨부 처리나 목록 컬럼을 바꾸면 일반 게시판도 함께 바뀜. 게시판 유형별 요구는 마스터 설정(extsnTy, fileAtchAt 등) 분기로만 넣어야 함 | 상 | 중 | 게시판 공통 API 계약 고정, 유형별 차이는 설정 기반 분기, 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (게시판 마스터·BoardService)**: BbscttVO가 BoardVO를 상속하고 BoardService.view·trsmTargetArr를 직접 호출. 마스터 관리(BoardController) 쪽에서 BoardVO 필드·view SQL(BOARD_CHRG_AT 등)을 바꾸면 게시물 화면 권한·첨부 표시가 깨짐 | 중 | 중 | 게시판 설정 DTO를 별도 정의(REQ-WEB-002) | |
| RSK-003 | **공유로 인한 변경 영향 (메뉴 관리자 menuMngrAt)**: DEV_010300은 MNGR_USE_AT=Y, DEV_010400은 N이라 같은 서버 로직에서 관리자 기능(비공개 글 열람, 공지, 삭제)이 메뉴에 따라 달라짐. 관리자 판단을 서버로 옮길 때 메뉴→게시판 매핑을 잘못 잡으면 한 메뉴의 관리자가 사라지거나 다른 메뉴에 생김 | 중 | 중 | 게시판별 관리자 권한을 명시 데이터로 정의 | |
| RSK-004 | **공유로 인한 변경 영향 (세션 VO)**: @SessionAttributes로 boardId를 세션에 두어, 두 게시판을 다른 탭에서 동시에 쓰면 한쪽 탭 저장이 다른 게시판에 들어갈 수 있음 | 중 | 중 | REQ-WEB-003 | |
| RSK-005 | 바인딩 위조로 타인 글 수정·삭제·비공개 글 열람이 가능. 그대로 이관하면 취약점 이관 | 상 | 상 | REQ-SEC-001~004 | |
| RSK-006 | 게시판 마스터·코드(COM_007) 초기 데이터와 테이블 DDL이 저장소에 없어 이관 대상 설정값을 알 수 없음 | 중 | 상 | 운영 DB에서 TB_COSY_BBS_BOARD·TB_COSY_CODE(COM_007) 추출 | |
| RSK-007 | 첨부 용량 무제한·금지 파일 무응답 스킵 | 중 | 중 | REQ-NF-001 | |
| RSK-008 | BBSCTT_ID MAX+1 채번 동시성 PK 위반 | 하 | 하 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 개발가이드(DEV_) 게시판 메뉴의 TO-BE 이관 여부(ROLE_ADMIN 전용 샘플) | 5.3 | 업무 담당 | | 미결 | |
| 3 | 게시판 마스터 COM_00001·COM_00002의 실제 설정값(유형, 첨부, 답글, 분류, 공개, 담당자) | 메뉴별 분기 | 운영팀 | | 미결 | |
| 4 | egov regex 매처에서 `\?boardId=` 패턴과 POST 본문 boardId, 미등록 URL(`reply.do`, ajax*)의 처리 결과 | 8.1 | 개발팀(Rsc 문서) | | 미결 | |
| 5 | 게시판 담당자의 삭제 권한 허용 여부(화면은 허용, 서버는 거부) | 8.1.1 | 업무 담당 | | 미결 | |
| 6 | 삭제 방식(물리 연쇄삭제 vs 논리삭제 updateDel) | 6.2, REQ-DAT-004 | 업무 담당 | | 미결 | |
| 7 | 알림 발송 종류 COM_007(결재 참조자 템플릿)·COM_008(미등록) 사용이 의도된 것인지 | 10 | 개발팀 | | 미결 | |
| 8 | paginator `sortString` 정렬 문자열 검증 방식(주입 가능성)과 계층 ORDER BY와의 충돌 | 6.2 | 개발팀 | | 미결 | |
| 9 | TB_COSY_BBS_BBSCTT_IQRRSN PK 여부(MERGE 경합 시 중복 가능성) | 8.1.3 | DBA | | 미결 | |
| 10 | BbscttReply.jsp `form:input`의 동적 `value` 속성 출력 시 이스케이프 여부 | 8.1.2 | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개) + reply.do, 4-인자 생성자로 JSP 경로 지정 | @RestController `/api/boards/{boardId}/posts` 명시 API |
| 메뉴 MENU_PARAM `?boardId=` → goMenu hidden → 세션 VO | 경로 변수 boardId |
| @SessionAttributes 세션 VO 바인딩, DISALLOWED_FIELDS 빈 배열 | 요청 DTO + 인증 주체 |
| BbscttVO extends BoardVO (설정 필드 복사) | 게시물 DTO / 게시판 설정 DTO 분리 |
| VO 필드 기반 작성자·관리자 비교 | DB 작성자 조회 + 메서드 보안 |
| GenericServiceImpl 상속(첨부 + 무의미한 결재 호출) | @Service에서 첨부만 명시 호출 |
| IqrrsnMapper MERGE(조회 트랜잭션 내) | 조회 기록 서비스 분리 |
| TrsmUtil Thread 즉시 시작 | @TransactionalEventListener + @Async |
| selectKey MAX+1 채번 | 시퀀스 또는 재시도 |
| EgovMap(목록) | DTO |
| commons-validator(Bbsctt.xml: bbscttSj·bbscttCn 필수) | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — BbscttController.java:L23~L24, BbscttMapper.java:L7~L9, IqrrsnMapper.java:L5
- [x] `${` — Mapper XML 없음 / JSP raw EL: BbscttRegist.jsp:L163,L167,L169, BbscttList.jsp:L74
- [x] Oracle 종속 — CONNECT BY, PRIOR, ROWNUM, MERGE USING DUAL, NVL, SYSDATE, TO_CHAR, TO_DATE, LPAD
- [x] 뷰 반환 — tilessub 4종(List, View, Regist, Reply)
- [x] 결함성 소스: updateDel 미사용(BbscttServiceImpl.java:L62~L64), 원글 조회 이력 미삭제(L67~L80), delete Referer NPE(BbscttController.java:L84~L85), insert 기본 공지(XML:L121), update 주석 처리된 알림(BbscttServiceImpl.java:L49~L54), 코드 COM_007 주석(INSERT_COMSOL_CODE.sql:L110~L113)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 운영 DB에서 게시판 마스터·코드·테이블 DDL 확보, DEV_ 메뉴 이관 여부 결정
2. 게시판 공통 API 계약(boardId 경로 변수) 및 게시판 설정 API 확정
3. 서버 권한 정책(작성자·관리자·담당자·공지·답글·비공개) 구현
4. Mapper SQL 9개 이관, 채번·update 대상 컬럼·삭제 정책 정리
5. 첨부 서버 검증(용량·개수·확장자), 알림 이벤트화
6. DEV_010300·DEV_010400 회귀 및 보안(위조·우회 URL) 테스트
