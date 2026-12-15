# CpclMtgSttus 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.39)

`CpclMtgSttusController` (`@RequestMapping("/cpcl/mtgsttus/*")`)는 이해상충방지 **회의록 현황(관리부서 조회 전용)** 프로그램이다. 회의록 원본은 현업 등록 프로그램 `CpclMtgController`(/cpcl/mtg, CPS_0601xx)가 만들고, 이 프로그램은 같은 테이블(TB_CPCL_MTG)을 **완료(COM_021_005) 건만** 조회한다. 사용 메뉴 2개 중 진입 메뉴는 CPW_060101, CPW_060102(회의록 결과보고)는 팝업으로 호출한다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_060101 | 관리부서 > 이해상충방지 > 회의록 > 회의록 현황 | 관리부서 CPW | 진입 (메뉴 메인 RSC `CPW_060101_01` = /cpcl/mtgsttus/list.do) | list.do, search.do, view.do, exceldown.do (regist.do 버튼은 JSP에 있으나 버튼 권한으로 제거됨) | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/mtg/CpclMtgSttusList.jsp:L42, L53-54, L117 / CpclMtgSttusView.jsp:L128 |
| CPW_060102 | 관리부서 > 이해상충방지 > 회의록 > 회의록 결과보고 | 관리부서 CPW | 팝업 2종: (1) 결과보고 등록 화면의 "회의록 선택" 멀티선택 팝업, (2) 결과보고 등록·상세 화면의 회의록 "상세보기" 팝업 | (1) /cpcl/mtgsttus/popup/search.do → 팝업 안에서 /cpcl/mtgsttus/ajaxList.do 반복 호출, (2) /cpcl/mtgsttus/popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/mtg/CpclMtgReprtRegist.jsp:L120-124, L149-160 / CpclMtgReprtView.jsp:L92-96 → CpclMtgSttusPopupList.jsp:L6-8, L210-233, L389 / CpclMtgSttusPopupView.jsp:L3-5 |

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L100-102. URL 리소스 등록: 같은 파일 L1245-1248(CPW_060101_01~04: list, search, view, exceldown), 메뉴-리소스 연결 L2681-2684. CPW_060102(결과보고, /cpcl/mtgreprt/*) 리소스는 L1250-1258, L2686-2694이며 **/cpcl/mtgsttus/popup/*, ajaxList.do는 어느 메뉴에도 등록되어 있지 않다**.

### 메뉴별 동작 분기 (같은 SQL을 다른 조건으로 사용)

| 구분 | 진입 메뉴 | 분기 지점 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 목록 SQL `list` 공유 | CPW_060101 목록·엑셀 / CPW_060102 선택 팝업(popup/search.do, ajaxList.do) | 요청 파라미터 `srchPage=POPUP` (팝업 hidden 필드, 오프너가 POST로 전달) | POPUP이면 **결과보고 상세(TB_CPCL_MTG_REPRT_DTLS)에 한 번이라도 들어간 회의록을 상태와 무관하게 제외**(작성·반려된 결과보고에 포함된 건도 제외됨 — 통신내역(No.38)은 003/005만 제외하는 것과 다름). 두 경우 모두 기본 조건 `STTUS_CD_ID IN ('COM_021_005')`, **부서·사용자 범위 조건 없음** | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/mtg/CpclMtgSttusMapper.xml:L62-70, CpclMtgSttusPopupList.jsp:L7, CpclMtgReprtRegist.jsp:L149-160 |
| 팝업 초기 조회 | CPW_060102 | popupList가 srchTy/srchWrd/srchSttusCdId/srchUdstdprcpColsnAt을 ""로 강제, mtgId·srchBgnym·srchEndym(=결과보고 연월)만 유지, 페이지 크기 10 | 첫 화면은 결과보고 연월 기준, 이후 검색은 상속 ajaxList.do(ajaxPageUnit=10) | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/mtg/CpclMtgSttusController.java:L98-136, CpclMtgSttusPopupList.jsp:L8, L389 |
| popup/list.do vs popup/search.do | (화면은 search.do만 사용) | list.do면 addReference로 VO 초기화 | popup/list.do는 srchPage가 사라져 POPUP 제외 조건이 빠짐 | CpclMtgSttusController.java:L111-113, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L115-127 |
| 상세 SQL `view` 공유 | CPW_060101 상세 / CPW_060102 상세 팝업 | 같은 View.jsp를 `popupAt=Y`로 include | 팝업은 목록 버튼 숨김. 결과보고 결재(REPRT_SANCTN_ID)·회의록 결재(SANCTN_ID) 이력 표시 | CpclMtgSttusMapper.xml:L98-139, CpclMtgSttusView.jsp:L8-12, L126-128, CpclMtgSttusPopupView.jsp:L3-5 |
| 선택 결과 반환 | CPW_060102 | 팝업 hidden 값을 `opener.fn_setMtgDtlsInfo(arr)`로 전달 | 오프너는 mtgIdArr, mtgReprtSttusAtArr를 그리며, 참석자 수 칸에 `vo.atdrnCnt+" / "+vo.atdrnCnt`로 **대외 참석자 수 대신 대내 수를 두 번 표시**(결과보고 화면 결함, 범위 밖) | CpclMtgSttusPopupList.jsp:L210-233, CpclMtgReprtRegist.jsp:L127-147 (L142) |

### 관련 프로그램 교차 참조 (범위 밖, 의존만)

| 항목 | 내용 | 출처 |
|---|---|---|
| VO 상속 | `CpclMtgSttusVO extends CpclMtgVO`(345줄, 현업 등록 프로그램 VO). 추가 필드 `reprtSanctnId` 1개 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/mtg/CpclMtgSttusVO.java:L3-15, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/mtg/CpclMtgVO.java:L6, L51-68 |
| 데이터 원천 | TB_CPCL_MTG / _ATDRN / _ATDRN_EXTRL은 CpclMtgController(CPS_0601xx)가 등록·결재. 상태 COM_021_005는 결재 콜백(결재종류 CPW_00301, CpclMtgServiceImpl.sanctnAfterCall)이 설정 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L96 |
| 결과보고 의존 | 목록·상세 SQL이 TB_CPCL_MTG_REPRT / _REPRT_DTLS(CpclMtgReprtController, CPW_060102 소유, 결재종류 CPW_00302)를 서브쿼리로 읽음 | CpclMtgSttusMapper.xml:L28-41, L65-69, L116-122, INSERT_CPSOL_BASIS.sql:L98 |
| 코드 복제 | CpclCommSttus(No.38)와 Controller 구조 동일. 차이: 참석자 2종(대내/대외) vs 송·수신자 4종, POPUP 제외 조건, 엑셀 컬럼 | CpclMtgSttusController.java 전체 vs blueit/cpms/src/main/java/com/tyli/cpms/cpcl/comm/CpclCommSttusController.java |
| 다른 Java 참조 | CpclMtgSttus* 클래스를 import하는 다른 Java/XML 없음 (전수 grep 0건). 오프너가 보내는 mtgReprtSttusAtArr를 서버에서 쓰는 곳도 없음 | - |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclMtgSttusController (사용 메뉴 2개) / 프로그램: CpclMtgSttus (Controller, Service, ServiceImpl, Mapper, VO, CpclMtgSttusMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 4개(List, View, PopupList, PopupView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclMtgSttusController(145줄), CpclMtgSttusService(14줄), CpclMtgSttusServiceImpl(29줄), CpclMtgSttusMapper(19줄), CpclMtgSttusVO(16줄), CpclMtgSttusMapper.xml(173줄, select 4개) |
| 제외 범위 | CpclMtg*(현업 회의록 등록, CPS_0601xx), CpclMtgReprt*(회의록 결과보고, CPW_060102 본 프로그램) — 의존만 기술. 공통 베이스, 결재 이력·첨부 목록 include |
| 전환 원칙 | 조회 전용. 업무 규칙(완료 건만, 결과보고 선택 시 이미 포함된 건 제외)을 유지. 결과보고 화면이 쓰는 선택목록·상세 API는 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPCL_MTG, _ATDRN, _ATDRN_EXTRL, TB_CPCL_MTG_REPRT/_DTLS) 변경 없음 |
| 제약 사항 | 회의록 결과보고(CPW_060102) 등록·상세 화면이 이 프로그램 팝업에 의존 → 같은 일정으로 전환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| MTG (회의록) | 이해상충 관련 회의 기록. OPTM_DE(회의일), REQRE_TIME(소요시간), MTG_PLACE, MTG_PURPS |
| ATDRN / ATDRN_EXTRL | 대내 참석자(사용자 ID) / 대외 참석자(이름·회사명) |
| REPRT (결과보고) | 관리부서 월 단위 회의록 결과보고 (TB_CPCL_MTG_REPRT, 상세 TB_CPCL_MTG_REPRT_DTLS) |
| 업무상태 COM_021 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 (blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L185-189) |
| srchPage=POPUP | 팝업 조회 표시. SQL에서 결과보고에 포함된 회의록을 제외하는 스위치 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclMtgSttusController.java:L7-8 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSFWorkbook (ExcelUtil) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclMtgSttusVO.class)` — 세션 속성명 `cpclMtgSttusVO` (CpclMtgSttusController.java:L26) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.mtg (대상: CpclMtgSttus*) | 회의록 현황 조회 | 5 | 같은 패키지에 CpclMtg*(5), CpclMtgReprt*(5) 공존 — 범위 밖 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 |
| sqlmap/mappers/oracle/cpcl/mtg | MyBatis XML | 1 (대상) | CpclMtgSttusMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 223줄 | Controller 145, Service 14, ServiceImpl 29, Mapper 19, VO 16 |
| Controller 수 / URL 수 | 1 / 추가 3개(popup/view, popup/list, popup/search) + 상속 URL | 화면 실사용 URL 7개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 4 (모두 select) | MyBatis |
| JSP 수 | 4 | CpclMtgSttusList/View/PopupList/PopupView (Regist JSP 없음) |
| 배치 Job 수 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclMtgSttusController.java:L21-22 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclMtgSttusMapper.java:L9-12 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | CpclMtgSttusController.java:L124 |
| 4 | Apache POI | 미확인 | 엑셀 다운로드 | POI 최신(SXSSF) | 최신 | 변경 | ExcelUtil.java:L164 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 비공개 jar import 없음 (검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 (검색어) | React 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception | 조회만 있는 ServiceImpl에도 쓰기 트랜잭션 | @Transactional(readOnly=true) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-security.xml | sqlRolesAndUrl | TB_COSY_RSC 기반 URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L101-133 |
| tiles/layout.xml | tilessub/**, tilespopup/**, incBtn | 뷰·버튼 권한 | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L9, L42-50 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.mtg.info | 회의 정보 | 엑셀 파일·시트·제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1695 |
| message-common.properties | cpw.cl.mtg.popup.view.info / popup.select.info | 회의록 상세 조회 / 회의록 선택 팝업 | 팝업 제목 | messages.properties | message-common.properties:L1724-1725 |
| message-common.properties | cpw.cl.mtg.optmDe, reqreTime, mtgPlace, mtgPurps, udstdprcpColsnAt, atdrn, inner, extrl, mtgSj, mtgCn, mtgReprtDe, mtgUserId, mtgDeptId | (엑셀 헤더) | 엑셀 컬럼명 | messages.properties | CpclMtgSttusController.java:L47-63 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclMtgSttusVO, CpclMtgSttusService> | 상속 | CpclMtgSttusController.java:L27-31 | 상속 URL 생성, 4인자 생성자로 뷰 경로 `tilessub/cpcl/mtg/CpclMtgSttus*` | 상속 제거, 조회 API만 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpclMtgSttusServiceImpl.java:L13, GenericServiceImpl.java:L27 | list/view만 실사용 | 조회 전용 서비스 | 하 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclMtgSttusMapper.java:L12-13 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource | 주입(부모) | CpclMtgSttusController.java:L47-73, L93, L134 | 엑셀 헤더·팝업 제목 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpclMtgSttusController.java:L87-91, L128-132 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMap | resultType | CpclMtgSttusMapper.java:L15-18, CpclMtgSttusMapper.xml:L5, L142, L161 | 목록·참석자 | DTO | 하 |
| PageBounds / PageList | 사용 | CpclMtgSttusController.java:L124-125 | 페이징 | 페이징 DTO | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 이력 표시 | com.tyli.cpms.cosy.sanctn | Y | 상세 화면에서 결과보고 결재(reprtSanctnId)·회의록 결재(sanctnId) 이력 include. 결재 저장·콜백 없음 | 결재 이력 조회 API | CpclMtgSttusView.jsp:L8-12 |
| 첨부파일 목록 | com.tyli.cpms.cocm.file | Y | 상세 화면 `/file/fileList.do` include | GET /api/files?unityId= | CpclMtgSttusView.jsp:L118-119 |
| 버튼 권한 | /layout/incBtn.do | Y | 메뉴-리소스 버튼유형 없는 버튼 제거 | 프론트 권한 메타 API | blueit/cpms/WebContent/WEB-INF/jsp/cocm/layout/IncBtn.jsp:L5-13 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정) | 발주 기관 기준 |
| Comm/Mtg 현황 복제 코드 | 각각 이관 / 공통화 | 미결 | 구조 동일, 제외 규칙이 달라 업무 확인 필요 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/mtg/CpclMtgSttusMapper.xml | MyBatis | CpclMtgSttusMapper | 4 (select 4) | LISTAGG … WITHIN GROUP, TO_CHAR/TO_DATE, SUBSTR(…,0,6), REPLACE, `\|\|` | namespace 유지, EgovMap→DTO | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/mtg/CpclMtgSttusMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCL_MTG A, TB_COSY_CODE C1, TB_COSY_PSN_USER_HIST U1, TB_COSY_PSN_DEPT_HIST D1, 서브쿼리 TB_CPCL_MTG_REPRT(_DTLS), _ATDRN, _ATDRN_EXTRL | list/search.do, exceldown.do (CPW_060101) / popup/list·search.do, ajaxList.do (CPW_060102) | LISTAGG 2개, TO_CHAR(TO_DATE()), SUBSTR(A.OPTM_DE,0,6), LIKE `\|\|` | 없음 | `<trim prefix="WHERE">` + `STTUS_CD_ID IN ('COM_021_005')`. **부서·사용자 범위 없음**. POPUP이면 결과보고 상세에 포함된 회의록 전부 제외(결과보고 상태 무관). 검색 srchTy(sj, cn, deptNm)·srchSttusCdId·srchUdstdprcpColsnAt·srchBgnym/srchEndym. 행마다 서브쿼리 6개. **REPRT_DE 스칼라 서브쿼리는 완료 결과보고 2건 이상이면 ORA-01427** | CpclMtgSttusMapper.xml:L5-96 (L28-34, L62-70) |
| view | select (CpclMtgSttusVO) | list와 같음 | view.do (CPW_060101), popup/view.do (CPW_060102), 상속 modify/ajaxView | TO_CHAR | 없음 | `WHERE A.MTG_ID=#{mtgId}`만 — **상태 조건 없음**(미완료 회의록도 조회). REPRT_SANCTN_ID 스칼라 서브쿼리 다중행 시 ORA-01427 | CpclMtgSttusMapper.xml:L98-139 (L116-122, L138) |
| listAtdrn | select (EgovMap) | TB_CPCL_MTG_ATDRN, TB_COSY_PSN_USER_HIST | addViewReference (view, popup/view, modify, ajaxView) | - | 없음 | 대내 참석자 USER_CD/USER_NM/DEPT_NM/비고 | CpclMtgSttusMapper.xml:L142-158 |
| listAtdrnExtrl | select (EgovMap) | TB_CPCL_MTG_ATDRN_EXTRL | 동일 | - | 없음 | 대외 참석자 이름·회사명·비고 | CpclMtgSttusMapper.xml:L161-172 |

- **GenericMapper에 선언됐지만 XML에 없는 id**: `duplchk`, `save`, `insert`, `update`, `updateSttus`, `delete` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-27). 상속 쓰기 URL은 BindingException으로 실패. delete.do는 첨부·결재 삭제 호출이 mapper.delete보다 먼저 실행(GenericServiceImpl.java:L142-146) — 트랜잭션 롤백으로 DB는 복구, 디스크 파일은 확인 필요.
- **SQL Injection 위험 (`${}`)**: 0건 (전수 검색).
- **정렬 파라미터 (확인 필요)**: 헤더 orderNm(OPTM_DE, MTG_SJ, UDSTDPRCP_COLSN_AT, `ATDRN_CNT,ATDRN_EXTRL_CNT`, MTG_USER_ID, MTG_DEPT_ID, UPD_DT, REPRT_DE) → getSortString() → PageBounds 정렬. 플러그인 이스케이프 여부 확인 불가 (CpclMtgSttusList.jsp:L77-84, blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L225-240).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception (readOnly 없음), pointcut *Impl.* | CpclMtgSttusServiceImpl 전 메서드 | @Transactional(readOnly=true) | context-transaction.xml:L26-38 |
| 어노테이션 중복 | GenericServiceImpl 클래스 @Transactional | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 쓰기 트랜잭션 | 없음 | - | 쓰기 API 미제공 | |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 채번 없음 (MTG_ID는 CpclMtg가 채번) | - | - |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/mtgsttus/*")` (CpclMtgSttusController.java:L25). 뷰 이름 `tilessub/cpcl/mtg/CpclMtgSttus{List|View|Regist}` (CpclMtgSttusController.java:L30, GenericController.java:L84-91, L836-854), 팝업 `tilespopup/cpcl/mtg/CpclMtgSttusPopup{List|View}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpcl/mtgsttus/list.do | GET/POST | String(뷰) | CpclMtgSttusList | 메뉴 진입 (CPW_060101) | GET /api/cpcl/mtg/status?page&size&srch… | 변경 | GenericController.java:L143-164 |
| 상속 search | /cpcl/mtgsttus/search.do | GET/POST | String(뷰) | 동일 | List L42, View L128 | 위와 동일 | 변경 | CpclMtgSttusList.jsp:L42, CpclMtgSttusView.jsp:L128 |
| 상속 view (addViewReference: alist/aelist) | /cpcl/mtgsttus/view.do | GET/POST | String(뷰) | CpclMtgSttusView (+결재이력, 첨부) | List 행 클릭 (CPW_060101) | GET /api/cpcl/mtg/status/{mtgId} (참석자 대내/대외 포함) | 변경 | GenericController.java:L203-218, CpclMtgSttusController.java:L34-41, CpclMtgSttusList.jsp:L117 |
| **오버라이드** exceldown | /cpcl/mtgsttus/exceldown.do | POST | void | xlsx 15컬럼, 파일명 cpw.cl.mtg.info, 페이징 없이 전체 | List L54 (CPW_060101) | GET /api/cpcl/mtg/status/excel | 변경 | CpclMtgSttusController.java:L43-79 |
| **추가** popupView | /cpcl/mtgsttus/popup/view.do | POST | String(뷰) | CpclMtgSttusPopupView (View.jsp popupAt=Y) | 결과보고 등록·상세의 회의록 행 클릭 (CPW_060102) | 상세 API 재사용 | 변경 | CpclMtgSttusController.java:L81-95, CpclMtgReprtRegist.jsp:L120-124, CpclMtgReprtView.jsp:L92-96 |
| **추가** popupList | /cpcl/mtgsttus/popup/search.do | POST | String(뷰) | CpclMtgSttusPopupList (pageUnit 10) | 결과보고 등록 "회의록 선택" (CPW_060102) | GET /api/cpcl/mtg/status/selectable?reportYm&page&size | 변경 | CpclMtgSttusController.java:L98-136, CpclMtgReprtRegist.jsp:L149-160 |
| 상속 ajaxList | /cpcl/mtgsttus/ajaxList.do | POST | ModelAndView(jsonView) | {list, cpclMtgSttusVO …} | PopupList 검색·페이징 (CPW_060102) | 위 selectable API | 변경 | GenericController.java:L472-484, CpclMtgSttusPopupList.jsp:L389 |

- List JSP의 **regist.do 버튼**(CpclMtgSttusList.jsp:L53)은 CPW_060101 리소스에 COM_020_003이 없어 IncBtn이 제거. 직접 호출 시 권한 검사 없이 `CpclMtgSttusRegist` 뷰를 찾고 **JSP가 없어 오류**.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxListAll.do | 전체 목록 | 동작함 (전사 완료 건) | 제거 |
| popup/list.do | 팝업 목록 | 동작함, POPUP 제외가 빠짐 | 제거 |
| regist.do, modify.do | 화면 | JSP 없음 | 제거 |
| ajaxView.do | JSON 상세 | 동작함, 상태 조건 없음 | 제거 |
| insert/update/save/delete/updateSttus.do 및 ajax* 쓰기, ajaxDuplChk.do | 쓰기 | XML id 없음 → 실패 (delete.do는 첨부·결재 삭제 선행 후 롤백) | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/mtgsttus/{동작}.do | /api/cpcl/mtg/status REST — selectable·상세 API를 메뉴 공통 1벌 |
| 요청 파라미터 | @ModelAttribute VO + 세션, hidden srchPage | 쿼리 DTO, 선택목록 전용 엔드포인트 |
| 응답 형식 | Tiles JSP / jsonView(모델 전체) | { code, message, data } |
| 오류 응답 | 예외 삼킴 | ProblemDetail |
| 페이징 | PageBounds(20, 팝업 10) | page, size, totalCount |
| 날짜 형식 | OPTM_DE 'YYYYMMDD', 화면 'YYYY-MM-DD', 검색 'YYYY-MM' | 동일 포맷 유지 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, selectedMenuId, 시스템 로그(list/search/ajaxList→COM_004_001, view.do·popup/view.do→COM_004_002, exceldown→COM_004_008) | *.do | 감사 로그 AOP | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L42-77, L120-165 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | srchPage 등 모든 필드 바인딩 | 이 Controller | DTO로 제한 | CpclMtgSttusController.java:L138-143 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice |
| Controller try/catch 삼킴 | popupView/popupList (CpclMtgSttusController.java:L87-91, L128-132) | 예외 전파 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | 해당 없음 | - | - |
| 첨부 조회 | View `/file/fileList.do` include | - | GET /api/files?unityId= |
| 엑셀 다운로드 | ExcelUtil.excelDownload, 15컬럼(optmDe, reqreTime, mtgPlace, mtgPurps, udstdprcpColsnAt, atdrnStr, atdrnExtrlStr, mtgSj, mtgCn, updDe, reprtDe, mtgUserNm, mtgUserId, mtgDeptNm, mtgDeptId) | 건수 제한 없음, 전사 완료 건 | SXSSF, 같은 컬럼 (CpclMtgSttusController.java:L43-79) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거 |
| 팝업 → opener 콜백 | AS-IS `eval("opener."+callback+"(arr)")` (CpclMtgSttusPopupList.jsp:L230-231) → React 모달 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션 | 공통 결정 | context-security.xml |
| URL 권한 등록 | TB_COSY_RSC 4개(CPW_060101_01~04: list, search, view, exceldown, SECU_AT=Y), 메뉴 CPW_060101에만 연결. **popup/view.do, popup/search.do, ajaxList.do 미등록** | /api/cpcl/mtg/status/** 권한 신규 등록 | INSERT_CPSOL_MENU.sql:L1245-1248, L2681-2684 |
| **메뉴 권한 우회 (공유로 생긴 구멍)** | 미등록 팝업·ajax URL은 로그인만으로 호출 가능 → 현업 사용자도 **전사 완료 회의록 목록, 대내·대외 참석자 실명·회사명, 회의 내용**을 조회 | 조회 API 권한을 CPW_060101/CPW_060102로 한정 | context-security.xml:L101-133, CpclMtgSttusMapper.xml:L62-63 |
| 데이터 범위 | 세션 사용자·부서 조건 없음(관리부서 전사 조회로 보임, 확인 필요). suserId/sdeptId 위조는 범위에 영향 없음 | 관리부서 권한자만 | CpclMtgSttusMapper.xml:L62-94 |
| **조회 조건 위조(hidden)** | `srchPage=POPUP` hidden이 결과보고 포함 건 제외를 결정. 값을 빼면 이미 보고된 회의록도 선택 가능 → 중복 보고 시 list/view 스칼라 서브쿼리 ORA-01427 | 선택목록 제외 조건 서버 고정, 결과보고 저장 시 중복 검증(CpclMtgReprt 소관, 확인 필요) | CpclMtgSttusMapper.xml:L64-70, L28-34, L116-122 |
| 상태 범위 | view/ajaxView에 상태 조건 없음 → mtgId만 알면 작성·반려 중 회의록도 조회 | 상세도 완료/보고 포함 건으로 제한 | CpclMtgSttusMapper.xml:L138 |
| 상태값 요청 그대로 저장 | 해당 없음 (쓰기 SQL 없음) | - | 6.2 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 경로 확인 필요
- [ ] 미등록 팝업·ajax URL을 통한 메뉴 권한 우회
- [ ] hidden `srchPage`로 제외 조건 무력화
- [ ] 미등록 상속 URL 노출 (쓰기는 실패, delete.do 선행 호출 있음)
- [ ] XSS: HTMLTagFilter, `<c:out>`, clearXSS (CpclMtgSttusPopupList.jsp:L274-279)
- [ ] 개인정보: 참석자 실명·소속, 대외 참석자 이름·회사명이 목록·상세·엑셀에 노출 — 접속기록 대상 여부 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | CpclMtgSttus*에 @Scheduled/Quartz 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/mtg/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 연동 (사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 수신(조회만) | JSP include | `/sanctn/incSanctn.do`로 결과보고·회의록 결재 이력 표시. 결재 저장·콜백 없음(GenericServiceImpl 기본 sanctnAfterCall은 로그만) | 실시간 | 결재 이력 조회 API | CpclMtgSttusView.jsp:L8-12, GenericServiceImpl.java:L154-156 |
| 메일·알림 | - | - | - | 해당 없음 (Trsm/Thread 0건). 결재 콜백 후 커밋 전 메일 패턴 없음 | - | - | grep 결과 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 접속·감사 로그 | SysLog에 처리코드·URL·IP만, sysLogCn="" → 조회 대상 mtgId 미기록 (CustomInterceptor.java:L146, L162) | 대상 ID 기록 |
| 개인정보 접속기록 | 참석자 실명 노출 — 대상 여부 확인 필요 | 대상이면 조회 이력 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 회의록 현황 목록·엑셀 응답 시간 (행마다 서브쿼리 6개) | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 결과보고 중복 포함 시에도 조회 실패 없음 | 오류 0건 | 시나리오 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 목록(일반/선택목록), 상세(참석자 2종), 엑셀 | 분기 100% |
| API 비교 테스트 | CPW_060101 목록·상세·엑셀, CPW_060102 선택목록·상세 팝업 | 데이터 일치 |
| SQL 결과 비교 | 4개 SQL | 100% 일치 |
| 통합 테스트 | 회의록 등록(CpclMtg)→결재 완료→현황→결과보고 선택·등록(CpclMtgReprt)→선택목록 제외 확인 | 시나리오 통과 |
| 보안 점검 | 현업 계정으로 선택목록·상세 API 거부 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 조회 기능(목록·상세·엑셀·선택목록)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속을 제거하고 조회 전용 서비스로 만든다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·egov @Mapper·egov 예외·EgovMessageSource를 표준으로 바꾼다 | 5.1 | TC-EGV-003 | |
| REQ-DAT-001 | SQL 4개(list, view, listAtdrn, listAtdrnExtrl)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | REPRT_DE·REPRT_SANCTN_ID 스칼라 서브쿼리 다중행 대응 규칙을 정해 반영한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 선택목록 제외 규칙(결과보고 상태 무관 전부 제외)을 통신내역(003/005만 제외)과 맞출지 업무 확인 후 반영한다 | 공유 현황, 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 조회 서비스는 readOnly 트랜잭션으로 둔다 | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | 회의록 현황 목록 API는 완료 건만 대상으로 기간(년월)·검색유형(sj/cn/deptNm)·이해상충여부 조건과 페이징을 지원한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 결과보고용 선택목록 API를 메뉴 공통으로 제공하고 제외 조건을 서버가 고정 적용한다 | 공유 현황, 8.1 | TC-WEB-002 | |
| REQ-WEB-003 | 상세 API는 메뉴 공통 1벌로 CPW_060101 상세와 CPW_060102 팝업이 함께 쓴다 (참석자 대내/대외, 참석자 수 2종 포함) | 공유 현황, 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 엑셀 API는 AS-IS 15개 컬럼·헤더·파일명을 유지하고 스트리밍으로 생성한다 | 7.5 | TC-WEB-004 | |
| REQ-WEB-005 | 미사용 상속 URL은 만들지 않는다 | 7.1 (B) | TC-WEB-005 | |
| REQ-SEC-001 | 조회 API 권한은 CPW_060101 또는 CPW_060102 권한 보유자만 허용하고, 엑셀은 CPW_060101로 한정한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 상세 조회는 완료 건 또는 결과보고 포함 건으로 제한한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-003 | |
| REQ-LOG-001 | 시스템 접속 로그를 같은 처리코드·메뉴ID로 남기고 상세 조회 대상 mtgId를 기록한다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 SQL**: `list`를 CPW_060101 현황·엑셀과 CPW_060102 선택 팝업이 공유. 현황용으로 기본 조건(완료만)을 바꾸면 결과보고에 미완료 회의록이 선택되고, 팝업 제외 조건을 손대면 현황 목록이 달라짐 | 상 | 중 | 현황/선택목록 쿼리·API 분리 | |
| RSK-002 | **공유로 인한 변경 영향 — 팝업 데이터 계약**: 선택 팝업이 hidden 값(optmDe, mtgSj, atdrnCnt, atdrnExtrlCnt, mtgDeptNm, mtgReprtSttusAt 등)을 opener로 넘기고 결과보고 화면이 그 필드명으로 그림. 필드명 변경 시 결과보고 등록 화면이 깨짐 | 중 | 중 | 선택목록 DTO 계약 고정 | |
| RSK-003 | **공유로 인한 변경 영향 — 상세 화면**: 같은 View.jsp를 popupAt으로 공유 | 하 | 중 | 표시 모드 명시 | |
| RSK-004 | **공유로 인한 변경 영향 — 권한**: 팝업 URL 미등록 상태로 동작해 왔으므로 TO-BE에서 CPW_060102 권한 누락 시 결과보고 팝업이 깨짐 | 중 | 중 | REQ-SEC-001 | |
| RSK-005 | **공유로 인한 변경 영향 — VO 상속**: CpclMtgVO(등록 프로그램) 변경이 전파 | 중 | 중 | DTO 분리 | |
| RSK-006 | 현업 사용자가 미등록 URL로 전사 회의록·참석자 조회 | 상 | 중 | REQ-SEC-001 | |
| RSK-007 | Comm/Mtg 복제 코드 중 한쪽만 수정되어 규칙 불일치(이미 POPUP 제외 규칙이 다름) | 중 | 상 | REQ-DAT-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 선택목록 제외 규칙(상태 무관 vs 003/005만) 중 정답 | 6.2 | 업무 담당 | | 미결 | |
| 3 | 관리부서 현황의 데이터 범위(전사 전체) 의도 여부 | 8.1 | 업무 담당 | | 미결 | |
| 4 | 운영 DB에 팝업 URL이 RSC로 추가 등록되어 있는지 | 8.1 | 운영팀 | | 미결 | |
| 5 | OffsetLimitInterceptor ORDER BY 처리 | 6.2 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclMtgSttusController extends GenericController | MtgStatusController (@RestController, /api/cpcl/mtg/status) |
| CpclMtgSttusServiceImpl extends GenericServiceImpl | MtgStatusQueryService (@Transactional(readOnly=true)) |
| CpclMtgSttusMapper (egov @Mapper) | MyBatis @Mapper |
| CpclMtgSttusVO extends CpclMtgVO | 검색조건 / 목록 / 상세 / 참석자 DTO |
| srchPage=POPUP hidden | 선택목록 전용 엔드포인트 |
| Tiles 뷰 4개 | 제거 (React) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, PageBounds, EgovBizException, BaseException, EgovMap
- [x] import javax.servlet
- [x] `${` 검색: 0건
- [x] Oracle 종속: LISTAGG WITHIN GROUP, TO_CHAR, TO_DATE, SUBSTR, REPLACE, `||`
- [x] 배치 0건 / 연계: 결재 이력 include만, 메일 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO 분리, Mapper XML 이관(EgovMap 제거, 스칼라 서브쿼리 다중행 대응)
2. 조회 서비스(readOnly), 현황/선택목록 쿼리 분리, 제외 규칙 업무 확정
3. REST Controller: 현황 목록·상세·엑셀·선택목록 (권한 CPW_060101/CPW_060102)
4. CpclMtg·CpclMtgReprt 연동 테스트
5. AS-IS 결과 비교
