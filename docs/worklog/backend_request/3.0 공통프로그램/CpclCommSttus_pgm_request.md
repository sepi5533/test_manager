# CpclCommSttus 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.38)

`CpclCommSttusController` (`@RequestMapping("/cpcl/commsttus/*")`)는 이해상충방지 **통신내역 현황(관리부서 조회 전용)** 프로그램이다. 통신내역 원본은 현업 등록 프로그램 `CpclCommController`(/cpcl/comm, CPS_0605xx)가 만들고, 이 프로그램은 같은 테이블(TB_CPCL_COMM)을 **완료(COM_021_005) 건만** 조회한다. 사용 메뉴 2개 중 진입 메뉴는 CPW_060501, CPW_060502(통신내역 결과보고)는 팝업으로 호출한다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_060501 | 관리부서 > 이해상충방지 > 통신내역 관리 > 통신내역 현황 | 관리부서 CPW | 진입 (메뉴 메인 RSC `CPW_060501_01` = /cpcl/commsttus/list.do) | list.do, search.do, view.do, exceldown.do (regist.do 버튼은 JSP에 있으나 버튼 권한으로 제거됨) | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/comm/CpclCommSttusList.jsp:L42, L51-52, L117 / CpclCommSttusView.jsp:L177 |
| CPW_060502 | 관리부서 > 이해상충방지 > 통신내역 관리 > 통신내역 결과보고 | 관리부서 CPW | 팝업 2종: (1) 결과보고 등록 화면의 "통신내역 선택" 멀티선택 팝업, (2) 결과보고 등록·상세 화면의 통신내역 "상세보기" 팝업 | (1) /cpcl/commsttus/popup/search.do → 팝업 안에서 /cpcl/commsttus/ajaxList.do 반복 호출, (2) /cpcl/commsttus/popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/comm/CpclCommReprtRegist.jsp:L127-131, L158-171 / CpclCommReprtView.jsp:L98-102 → CpclCommSttusPopupList.jsp:L6-8, L231-258, L450-462 / CpclCommSttusPopupView.jsp:L3-5 |

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L120-122. URL 리소스 등록: 같은 파일 L1420-1423(CPW_060501_01~04: list, search, view, exceldown), 메뉴-리소스 연결 L2856-2859. CPW_060502(결과보고, /cpcl/commreprt/*)의 리소스는 L1425-1433, L2861-2869이며 **/cpcl/commsttus/popup/*, ajaxList.do는 어느 메뉴에도 등록되어 있지 않다**.

### 메뉴별 동작 분기 (같은 SQL을 다른 조건으로 사용)

| 구분 | 진입 메뉴 | 분기 지점 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 목록 SQL `list` 공유 | CPW_060501 목록·엑셀 / CPW_060502 선택 팝업(popup/search.do, ajaxList.do) | 요청 파라미터 `srchPage=POPUP` (팝업 JSP의 hidden 필드, 오프너가 POST로 전달) | POPUP이면 결과보고가 진행(COM_021_003)·완료(COM_021_005)인 통신내역을 **제외**(중복 보고 방지). 일반 목록은 제외 없음. 두 경우 모두 기본 조건은 `STTUS_CD_ID='COM_021_005'`이며 **부서·사용자 범위 조건이 없음**(전사 완료 건 전체) | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/comm/CpclCommSttusMapper.xml:L76-84, CpclCommSttusPopupList.jsp:L7, CpclCommReprtRegist.jsp:L161-169 |
| 팝업 초기 조회 | CPW_060502 | popupList가 srchTy/srchWrd/srchSttusCdId/srchUdstdprcpColsnAt을 ""로 강제, commId·srchBgnym·srchEndym(=결과보고 연월)만 유지, 페이지 크기 10(DEFAULT_PAGEUNIT) | 팝업 첫 화면은 결과보고 연월 기준. 이후 검색은 상속 ajaxList.do(ajaxPageUnit=10)로 조회해 조건이 모두 적용됨 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/comm/CpclCommSttusController.java:L105-146, CpclCommSttusPopupList.jsp:L8, L450-462 |
| popup/list.do vs popup/search.do | (화면은 search.do만 사용) | `retrieveUrlSub(request).indexOf("list")` → list.do면 addReference로 VO 초기화 | popup/list.do로 들어오면 srchPage가 사라져 POPUP 제외 조건이 빠짐 | CpclCommSttusController.java:L118-120, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L115-127 |
| 상세 SQL `view` 공유 | CPW_060501 상세 / CPW_060502 상세 팝업 | 뷰만 다름 (tilessub View / tilespopup PopupView → 같은 View.jsp를 `popupAt=Y`로 include) | 팝업은 목록 버튼 숨김. 둘 다 결과보고 결재(REPRT_SANCTN_ID)와 통신내역 결재(SANCTN_ID) 이력을 함께 표시 | CpclCommSttusMapper.xml:L111-155, CpclCommSttusView.jsp:L8-13, L175-177, CpclCommSttusPopupView.jsp:L3-5 |
| 선택 결과 반환 | CPW_060502 | 팝업 hidden 필드 12개(commId, commDe, commSj, trnsmitStr … commReprtSttusAt)를 `opener.fn_setCommDtlsInfo(arr)`로 전달 | 오프너 결과보고 화면은 commIdArr만 서버로 전송(결과보고 프로그램 소관) | CpclCommSttusPopupList.jsp:L231-258, CpclCommReprtRegist.jsp:L135-155 |

### 관련 프로그램 교차 참조 (범위 밖, 의존만)

| 항목 | 내용 | 출처 |
|---|---|---|
| VO 상속 | `CpclCommSttusVO extends CpclCommVO`(424줄, 현업 등록 프로그램 VO). 추가 필드는 `reprtSanctnId` 1개. CpclCommVO의 필드·getCalBtn·getCnncParam 변경이 이 프로그램에 그대로 상속됨 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/comm/CpclCommSttusVO.java:L3-16, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/comm/CpclCommVO.java:L6, L56-74 |
| 데이터 원천 | TB_CPCL_COMM / _TRNSMIT / _TRNSMIT_EXTRL / _RECPTN / _RECPTN_EXTRL은 CpclCommController(CPS_0605xx)가 등록·결재. 상태 COM_021_005는 결재 콜백(결재종류 CPW_00303, CpclCommServiceImpl.sanctnAfterCall)이 설정 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L101 |
| 결과보고 의존 | 목록·상세 SQL이 TB_CPCL_COMM_REPRT / _REPRT_DTLS(CpclCommReprtController, CPW_060502 소유)를 서브쿼리로 읽음 (REPRT_DE, COMM_REPRT_STTUS_AT, REPRT_SANCTN_ID) | CpclCommSttusMapper.xml:L29-35, L58-64, L78-83, L130-136 |
| 코드 복제 | CpclMtgSttus(No.39)와 구조가 같음(회의록 ↔ 통신내역, 참석자 2종 ↔ 송·수신자 4종). 단 POPUP 제외 조건이 다름(Comm: 결과보고 상태 003/005만 제외, Mtg: 상태 무관 전부 제외) | CpclCommSttusMapper.xml:L77-84 vs blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/mtg/CpclMtgSttusMapper.xml:L64-70 |
| 다른 Java 참조 | CpclCommSttus* 클래스를 import하는 다른 Java/XML 없음 (전수 grep 0건) | - |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclCommSttusController (사용 메뉴 2개) / 프로그램: CpclCommSttus (Controller, Service, ServiceImpl, Mapper, VO, CpclCommSttusMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 4개(List, View, PopupList, PopupView)는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclCommSttusController(154줄), CpclCommSttusService(16줄), CpclCommSttusServiceImpl(38줄), CpclCommSttusMapper(27줄), CpclCommSttusVO(19줄), CpclCommSttusMapper.xml(226줄, select 6개) |
| 제외 범위 | CpclComm*(현업 통신내역 등록, CPS_0605xx), CpclCommReprt*(통신내역 결과보고, CPW_060502 본 프로그램) — 별도 프로그램, 의존만 기술. 공통 베이스(GenericController/GenericServiceImpl), 결재 이력 include(/sanctn/incSanctn.do), 첨부 목록 include(/file/fileList.do) |
| 전환 원칙 | 조회 전용 프로그램. 업무 규칙(완료 건만 조회, 결과보고 선택 시 이미 보고된 건 제외)을 유지하고 프레임워크만 전환. 결과보고 화면이 쓰는 선택목록·상세 API는 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPCL_COMM 및 송·수신자 4개 테이블, TB_CPCL_COMM_REPRT/_DTLS) 변경 없음 |
| 제약 사항 | 통신내역 결과보고(CPW_060502) 등록·상세 화면이 이 프로그램 팝업에 의존 → 같은 일정으로 전환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| COMM (통신내역) | 외부·내부와의 통신(전화·메일 등) 기록. 송신자(TRNSMIT)·수신자(RECPTN) 각각 대내(사용자 ID)/대외(이름·회사) |
| COMM_MTH_CD_ID | 통신수단 코드 |
| REPRT (결과보고) | 관리부서가 월 단위로 완료 통신내역을 묶어 보고(TB_CPCL_COMM_REPRT, 상세 TB_CPCL_COMM_REPRT_DTLS) |
| 업무상태 COM_021 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 (blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L185-189) |
| UDSTDPRCP_COLSN_AT | 이해상충여부 (Y/N) |
| srchPage=POPUP | 팝업 조회 표시. SQL에서 이미 보고된 통신내역을 제외하는 스위치 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclCommSttusController.java:L7-8 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 (tilessub, tilespopup) | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSFWorkbook (ExcelUtil) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclCommSttusVO.class)` — 세션 속성명 `cpclCommSttusVO`로 목록·상세 사이 VO 보관 (CpclCommSttusController.java:L27). 등록 프로그램 CpclCommController의 `cpclCommVO`와 이름이 달라 충돌 없음 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.comm (대상: CpclCommSttus*) | 통신내역 현황 조회 | 5 | 같은 패키지에 CpclComm*(5), CpclCommReprt*(5) 공존 — 범위 밖 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 |
| sqlmap/mappers/oracle/cpcl/comm | MyBatis XML | 1 (대상) | CpclCommSttusMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 254줄 | Controller 154, Service 16, ServiceImpl 38, Mapper 27, VO 19 |
| Controller 수 / URL 수 | 1 / 추가 3개(popup/view, popup/list, popup/search) + 상속 URL 22개 매핑(28개 경로, exceldown 오버라이드 포함) | 화면 실사용 URL 7개 (7.1 참조) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 6 (모두 select) | MyBatis |
| Spring 설정 XML 수 | 0 (전용 없음) | |
| JSP 수 | 4 | CpclCommSttusList/View/PopupList/PopupView (Regist JSP 없음) |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclCommSttusController.java:L22-23 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclCommSttusMapper.java:L9-12 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | CpclCommSttusController.java:L134 |
| 4 | Apache POI | 미확인 | 엑셀 다운로드(ExcelUtil) | POI 최신(SXSSF) | 최신 | 변경 | ExcelUtil.java:L164 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import에 비공개 jar 없음 (검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 검색어(srchWrd)에 적용 | React 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | ServiceImpl 트랜잭션(조회만 있음) | @Transactional(readOnly=true) | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-security.xml | secured-object-config sqlRolesAndUrl | TB_COSY_RSC 기반 URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L101-133 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |
| tiles/layout.xml | tilessub/**, tilespopup/** → /WEB-INF/jsp/{1}.jsp, incBtn | 뷰 이름 → JSP, 버튼 권한 include | 제거 | 제거 | blueit/cpms/WebContent/WEB-INF/config/tiles/layout.xml:L9, L42-50 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.comm.info | 통신내역 정보 | 엑셀 파일·시트·제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1743 |
| message-common.properties | cpw.cl.comm.popup.view.info / popup.select.info | 통신내역 상세 조회 / 통신내역 선택 팝업 | 팝업 제목 | messages.properties | message-common.properties:L1777-1778 |
| message-common.properties | cpw.cl.comm.commDe, commTimeHh, commTimeMi, commMthCdId, udstdprcpColsnAt, trnsmit, recptn, inner, extrl, commSj, commCn, commUserId, commDeptId, common.rgsDe | (엑셀 헤더) | 엑셀 컬럼명 | messages.properties | CpclCommSttusController.java:L52-69 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclCommSttusVO, CpclCommSttusService> (사내 공통, eGov 의존) | 상속 | CpclCommSttusController.java:L28-32 | 상속만으로 등록·수정·삭제 URL까지 생성. 4인자 생성자로 뷰 경로 `tilessub/cpcl/comm/CpclCommSttus*` 지정 | 상속 제거, 조회 API만 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpclCommSttusServiceImpl.java:L13, GenericServiceImpl.java:L27 | list/view 사용. insert/update/delete/updateSttus도 상속되어 있음(XML id 없음 → 실패) | 조회 전용 서비스로 단순화 | 하 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclCommSttusMapper.java:L12-13 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource | 주입(부모) | CpclCommSttusController.java:L53-79, L100, L144 | 엑셀 헤더·팝업 제목 | Spring MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpclCommSttusController.java:L94-98, L138-142 | 예외 로그 후 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMap | resultType/반환형 | CpclCommSttusMapper.java:L16-25, CpclCommSttusMapper.xml:L5, L159, L179, L194, L214 | 목록·송수신자 결과 | DTO / map-underscore-to-camel-case | 하 |
| PageBounds / PageList | 사용 | CpclCommSttusController.java:L134-135 | 페이징 | 페이징 DTO | 하 |
| EgovUserDetailsHelper (간접) | 정적 | CommonVO.suserId/sdeptId 기본값 (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L135) | 이 프로그램 SQL은 세션 사용자 미사용 | SecurityContextHolder 래퍼 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 이력 표시 | com.tyli.cpms.cosy.sanctn | Y (사내) | 상세 화면에서 결과보고 결재(psanctnId=reprtSanctnId)와 통신내역 결재(psanctnIdArr=sanctnId) 이력 include. 결재 처리(저장·콜백)는 없음 | 결재 이력 조회 API 재사용 | CpclCommSttusView.jsp:L8-13 |
| 첨부파일 목록 | com.tyli.cpms.cocm.file | Y | 상세 화면 `/file/fileList.do` include (등록 프로그램이 올린 UNITY_ID) | GET /api/files?unityId= | CpclCommSttusView.jsp:L167-169 |
| 버튼 권한 | /layout/incBtn.do | Y | 메뉴-리소스의 버튼유형(COM_020)이 없는 버튼 클래스를 JS로 제거 | 프론트 권한 메타 API | blueit/cpms/WebContent/WEB-INF/jsp/cocm/layout/IncBtn.jsp:L5-13, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cocm/layout/IncMenuMapper.xml:L5-28 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정) | 발주 기관 기준 확인 필요 |
| Comm/Mtg 현황 복제 코드 | 각각 이관 / 공통 추상화 | 미결 | CpclMtgSttus와 Controller 구조 동일, SQL 제외 조건만 다름 (공유 현황 표) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/comm/CpclCommSttusMapper.xml | MyBatis | CpclCommSttusMapper | 6 (select 6) | LISTAGG … WITHIN GROUP, TO_CHAR/TO_DATE, SUBSTR(…,0,6), REPLACE, `\|\|` | namespace 유지, EgovMap→DTO | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/comm/CpclCommSttusMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCL_COMM A, TB_COSY_CODE C1/C2, TB_COSY_PSN_USER_HIST U1, TB_COSY_PSN_DEPT_HIST D1, 서브쿼리 TB_CPCL_COMM_REPRT(_DTLS), _TRNSMIT, _TRNSMIT_EXTRL, _RECPTN, _RECPTN_EXTRL | list/search.do, exceldown.do (CPW_060501) / popup/list·search.do, ajaxList.do (CPW_060502) | LISTAGG 4개, TO_CHAR(TO_DATE()), SUBSTR(A.COMM_DE,0,6), `'%'\|\|UPPER(#{srchWrd})\|\|'%'` | 없음 | 고정 조건 `STTUS_CD_ID='COM_021_005'`. **부서·사용자 범위 조건 없음**. `srchPage=="POPUP"`이면 결과보고 003/005에 포함된 건 제외. 검색 srchTy(sj, cn, deptNm)·srchSttusCdId·srchUdstdprcpColsnAt·srchBgnym/srchEndym. 행마다 서브쿼리 10개(COUNT 4, LISTAGG 4, REPRT_DE 1, CASE COUNT 1). **REPRT_DE 스칼라 서브쿼리는 완료된 결과보고가 2건 이상이면 ORA-01427**(단일행 서브쿼리 다중행) | CpclCommSttusMapper.xml:L5-109 (L29-35, L76-84) |
| view | select (CpclCommSttusVO) | list와 같음 | view.do (CPW_060501), popup/view.do (CPW_060502), 상속 modify.do/ajaxView.do | TO_CHAR | 없음 | `WHERE A.COMM_ID=#{commId}`만. **STTUS 조건이 없어 미완료(작성·진행·반려) 통신내역도 ID로 조회 가능**. REPRT_SANCTN_ID 스칼라 서브쿼리도 진행·완료 결과보고가 2건 이상이면 ORA-01427 | CpclCommSttusMapper.xml:L111-155 (L130-136, L154) |
| listTrnsmit | select (EgovMap) | TB_CPCL_COMM_TRNSMIT, TB_COSY_PSN_USER_HIST | addViewReference (view, popup/view, modify, ajaxView) | - | 없음 | 대내 송신자: USER_CD, USER_NM, DEPT_NM | CpclCommSttusMapper.xml:L159-175 |
| listTrnsmitExtrl | select (EgovMap) | TB_CPCL_COMM_TRNSMIT_EXTRL | 동일 | - | 없음 | 대외 송신자 이름·회사명·비고 | CpclCommSttusMapper.xml:L179-190 |
| listRecptn | select (EgovMap) | TB_CPCL_COMM_RECPTN, TB_COSY_PSN_USER_HIST | 동일 | - | 없음 | 대내 수신자 | CpclCommSttusMapper.xml:L194-210 |
| listRecptnExtrl | select (EgovMap) | TB_CPCL_COMM_RECPTN_EXTRL | 동일 | - | 없음 | 대외 수신자 | CpclCommSttusMapper.xml:L214-225 |

- **GenericMapper에 선언됐지만 XML에 없는 id**: `duplchk`, `save`, `insert`, `update`, `updateSttus`, `delete` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-27). 상속 URL insert.do/update.do/save.do/delete.do/updateSttus.do/ajaxInsert/Update/Save/Delete/UpdateSttus.do/ajaxDuplChk.do는 호출 시 MyBatis BindingException → Controller가 삼키고 실패 메시지. 단 delete.do는 `fileService.comFile(request, entity, "D")`와 `sanctnService.comSanctn(request, entity, "D")`가 mapper.delete보다 **먼저** 실행된다(GenericServiceImpl.java:L142-146). 트랜잭션 롤백으로 DB는 복구되나 디스크 파일 삭제 여부는 확인 필요.
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 사용 없음 (전수 검색 0건).
- **정렬 파라미터 (확인 필요)**: 목록 헤더 `orderNm`(COMM_DE, COMM_MTH_CD_ID, COMM_SJ, UDSTDPRCP_COLSN_AT, TRNSMIT_STR, RECPTN_STR, COMM_DEPT_ID, UPD_DE, REPRT_DE) → CommonVO.orderSegment/orderExpr → getSortString() → PageBounds(Order.formString)로 페이징 플러그인이 ORDER BY 생성. 플러그인 소스가 저장소에 없어 이스케이프 여부 확인 불가 (CpclCommSttusList.jsp:L75-83, CommonVO.java:L225-240, GenericController.java:L792-806).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception (readOnly 지정 없음), pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpclCommSttusServiceImpl 전 메서드(조회 4개 + 상속 list/view) | @Transactional(readOnly=true) | context-transaction.xml:L26-38 |
| 어노테이션 중복 | GenericServiceImpl 클래스 @Transactional | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 쓰기 트랜잭션 | 없음 (이 프로그램 고유 쓰기 SQL 없음) | - | 쓰기 API를 만들지 않음 | 6.2 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 이 프로그램은 채번하지 않음 (COMM_ID는 등록 프로그램 CpclComm이 채번) | - | - |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/commsttus/*")` (CpclCommSttusController.java:L26). 뷰 이름 `tilessub/cpcl/comm/CpclCommSttus{List|View|Regist}` (생성자 4인자: CpclCommSttusController.java:L31, GenericController.java:L84-91, L836-854, L906-915), 팝업 `tilespopup/cpcl/comm/CpclCommSttusPopup{List|View}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpcl/commsttus/list.do | GET/POST | String(뷰) | CpclCommSttusList (list, cpclCommSttusVO, ivo) | 메뉴 진입 (CPW_060501) | GET /api/cpcl/comm/status?page&size&srch… | 변경 | GenericController.java:L143-164 |
| 상속 search | /cpcl/commsttus/search.do | GET/POST | String(뷰) | 동일 | List L42, View L177 (CPW_060501) | 위와 동일 | 변경 | CpclCommSttusList.jsp:L42, CpclCommSttusView.jsp:L177 |
| 상속 view (addViewReference: tlist/telist/rlist/relist) | /cpcl/commsttus/view.do | GET/POST | String(뷰) | CpclCommSttusView (+결재이력, 첨부 include) | List 행 클릭 (CPW_060501) | GET /api/cpcl/comm/status/{commId} (송·수신자 4종 포함) | 변경 | GenericController.java:L203-218, CpclCommSttusController.java:L34-43, CpclCommSttusList.jsp:L115-118 |
| **오버라이드** exceldown | /cpcl/commsttus/exceldown.do | POST | void (응답 직접 출력) | xlsx 16컬럼, 파일명 cpw.cl.comm.info, service.list(entity) — 페이징 없이 전체 | List L52 (CPW_060501) | GET /api/cpcl/comm/status/excel | 변경 | CpclCommSttusController.java:L45-85 |
| **추가** popupView | /cpcl/commsttus/popup/view.do | POST | String(뷰) | CpclCommSttusPopupView (= View.jsp popupAt=Y), POPUP_TITLE | 결과보고 등록·상세의 통신내역 행 클릭 (CPW_060502) | 상세 API 재사용 | 변경 | CpclCommSttusController.java:L88-102, CpclCommReprtRegist.jsp:L127-131, CpclCommReprtView.jsp:L98-102 |
| **추가** popupList | /cpcl/commsttus/popup/search.do | POST | String(뷰) | CpclCommSttusPopupList (pageUnit 10, 검색조건 일부 초기화) | 결과보고 등록 "통신내역 선택" (CPW_060502) | GET /api/cpcl/comm/status/selectable?reportYm&page&size (완료 + 미보고 건) | 변경 | CpclCommSttusController.java:L105-146, CpclCommReprtRegist.jsp:L158-171 |
| 상속 ajaxList | /cpcl/commsttus/ajaxList.do | POST | ModelAndView(jsonView) | {list, cpclCommSttusVO(pageTotalCnt) …모델 전체} | PopupList 검색·페이징 (CPW_060502) | 위 selectable API | 변경 | GenericController.java:L472-484, CpclCommSttusPopupList.jsp:L450-462 |

- 화면 공통 include: `/goPagination.do`, `/sanctn/incSanctn.do`, `/file/fileList.do`, `/layout/incBtn.do` — 공통 프로그램 소관.
- List JSP의 **regist.do 버튼**(CpclCommSttusList.jsp:L51): CPW_060501 메뉴 리소스에 버튼유형 COM_020_003(btn_regist)이 없어 IncBtn이 버튼을 제거한다(INSERT_CPSOL_MENU.sql:L1420-1423, INSERT_COMSOL_CODE.sql:L177). URL을 직접 호출하면 리소스 미등록이라 권한 검사 없이 `tilessub/cpcl/comm/CpclCommSttusRegist` 뷰를 찾는데 **해당 JSP가 없어 오류 페이지**가 난다.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxListAll.do | 전체 목록 | 동작함 (list SQL, 전사 완료 건) | 제거 |
| popup/list.do | 팝업 목록 | 동작함. srchPage가 초기화되어 POPUP 제외가 빠짐 | 제거 |
| modify.do, regist.do | 수정/등록 화면 | Regist JSP 없음 → 오류 | 제거 |
| ajaxView.do | JSON 상세 | 동작함. view SQL에 상태 조건 없음 | 제거 |
| insert/update/save/delete/updateSttus.do 및 ajax* 쓰기 | 쓰기 | XML id 없음 → 실패. delete.do는 첨부·결재 삭제가 먼저 실행(롤백됨) | 제거. 즉시 차단 권장 |
| ajaxDuplChk.do, exceldownJxls.do, exceldownJsp.do | 중복체크/엑셀 | 실패 또는 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/commsttus/{동작}.do | /api/cpcl/comm/status REST — 결과보고(CPW_060502)가 쓰는 selectable·상세 API를 **메뉴 공통**으로 1벌만 제공 |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes, hidden `srchPage=POPUP` | 쿼리 파라미터 DTO. 선택목록은 별도 엔드포인트로 분리해 "미보고 건만" 규칙을 서버가 고정 |
| 응답 형식 | Tiles JSP / jsonView(모델 전체 직렬화) | { code, message, data } — 필요한 필드만 |
| 오류 응답 | 예외 삼킴(빈 목록) | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit=20, 팝업 10) | page, size, totalCount |
| 날짜 형식 | COMM_DE 'YYYYMMDD' 저장, 화면 'YYYY-MM-DD', 검색 'YYYY-MM' | 'YYYY-MM-DD'/'YYYY-MM' 입출력 |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 미인증 시 로그인 이동, selectedMenuId 세션 저장, postHandle 시스템 로그(URL 끝이 list.do/search.do/ajaxList.do→COM_004_001, view.do→COM_004_002, exceldown.do→COM_004_008). popup/view.do·popup/search.do도 접미사 일치로 기록 | *.do | HandlerInterceptor 또는 AOP 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L42-77, L120-165 |
| EgovBindingInitializer / AnnotationCommandMapArgumentResolver | Binder/Resolver | 바인딩 | 전체 | @InitBinder, Formatter | dispatcher-servlet.xml:L25-32 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 금지 필드 없음 → srchPage, suserId, sdeptId 등 모든 필드 바인딩 | 이 Controller | DTO로 바인딩 대상 제한 | CpclCommSttusController.java:L148-153 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | popupView/popupList에서 예외 로그 후 빈 화면 (CpclCommSttusController.java:L94-98, L138-142). ORA-01427이 나도 사용자에게는 빈 목록/빈 상세로 보임 | 예외 전파 + 공통 처리 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | 해당 없음 (조회 전용) | - | - |
| 첨부 조회 | View `/file/fileList.do` include (pfileUnityId=unityId) | - | GET /api/files?unityId= (권한: 통신내역 조회 권한 연동) |
| 엑셀 다운로드 | 오버라이드 exceldown → ExcelUtil.excelDownload (XSSFWorkbook, 메모리 생성). 컬럼 16개(commDe, commTimeHh, commTimeMi, commMthCdNm, udstdprcpColsnAt, trnsmitStr, trnsmitExtrlStr, recptnStr, recptnExtrlStr, commSj, commCn, updDt, commUserNm, commUserId, commDeptNm, commDeptId) | 건수 제한 없음, 범위 = 전사 완료 건 | SXSSF 스트리밍, 같은 컬럼·헤더 유지 (CpclCommSttusController.java:L45-85) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes(CpclCommSttusVO) 제거, 검색조건은 쿼리 파라미터로 |
| 팝업 → opener 콜백 | AS-IS는 `eval("opener."+callback+"(arr)")` (CpclCommSttusPopupList.jsp:L253-256). TO-BE는 React 모달 컴포넌트에서 선택 결과 전달 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션, LoginVO | 공통 결정 | context-security.xml |
| URL 권한 등록 | TB_COSY_RSC 4개: CPW_060501_01 list(Y), _02 search(Y), _03 view(Y), _04 exceldown(Y), 모두 메뉴 CPW_060501에 연결. **popup/view.do, popup/search.do, ajaxList.do는 미등록** | /api/cpcl/comm/status/** 권한 데이터 신규 등록 | INSERT_CPSOL_MENU.sql:L1420-1423, L2856-2859 |
| 미등록 URL의 의미 | sqlRolesAndUrl은 SECU_AT='Y'인 RSC_PTTRN만 보호 대상으로 로딩 → 미등록 URL은 로그인만 하면 호출 가능 | 명시하지 않은 API는 만들지 않음(deny by default) | context-security.xml:L101-133 |
| **메뉴 권한 우회 (공유로 생긴 구멍)** | CPW_060502 팝업이 쓰는 popup/search.do·ajaxList.do·popup/view.do가 미등록이라, 현업 사용자(CPS 메뉴만 보유)도 직접 호출하면 **전사 모든 부서의 완료 통신내역 목록과 송·수신자 실명·회사명·통신내용**을 조회할 수 있다. 목록 SQL에 부서·사용자 조건이 없다 | 조회 API 권한을 "CPW_060501 또는 CPW_060502"로 한정 | CpclCommSttusMapper.xml:L76, CpclCommSttusController.java:L88-146 |
| 데이터 범위 | 관리부서 메뉴라 전사 범위 조회가 의도된 것으로 보임(확인 필요). 세션 사용자·부서 조건 없음 → suserId/sdeptId 위조는 이 프로그램 범위에 영향 없음 | 관리부서 권한 보유자만 전사 범위 | CpclCommSttusMapper.xml:L76-107 |
| **조회 조건 위조(hidden)** | `srchPage=POPUP`(hidden)이 "이미 보고된 건 제외"를 결정. 값을 빼고 ajaxList.do를 호출하면 진행·완료 결과보고에 이미 포함된 통신내역도 선택 가능 → 중복 보고 → 이후 view·list의 스칼라 서브쿼리가 ORA-01427로 실패할 수 있음. 결과보고 저장 시 서버 중복 검사 여부는 CpclCommReprt 소관(확인 필요) | 선택목록 API에서 제외 조건을 서버 고정, 결과보고 저장 시 중복 검증 | CpclCommSttusMapper.xml:L77-84, L29-35, L130-136 |
| 상태 범위 | list는 완료(005)만이지만 view/ajaxView는 상태 조건 없음 → commId만 알면 작성·반려 중인 통신내역도 조회 | 상세도 완료 건 또는 결과보고에 포함된 건으로 제한 | CpclCommSttusMapper.xml:L154 |
| 상태값 요청 그대로 저장 | 해당 없음 (쓰기 SQL 없음) | - | 6.2 |
| 화면 제어만 있는 항목 | regist 버튼 제거(IncBtn)만 있고 서버 차단 없음 (JSP 부재로 실패) | API 미제공 | 7.1 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] 미등록 팝업·ajax URL을 통한 메뉴 권한 우회 (8.1)
- [ ] hidden `srchPage`로 제외 조건 무력화 (8.1)
- [ ] 미등록 상속 URL(delete.do 등) 노출 — 쓰기는 실패하지만 delete.do는 첨부·결재 삭제 호출이 선행 (6.2)
- [ ] XSS: 입력 HTMLTagFilter, 출력 `<c:out>`, ajax 그리기 clearXSS (CpclCommSttusPopupList.jsp:L405-414). TO-BE는 React 이스케이프
- [ ] CSRF: 조회 전용이나 @RequestMapping 메서드 미지정(GET/POST 모두)
- [ ] 개인정보: 송·수신자 실명(대내 USER_NM·USER_CD·DEPT_NM, 대외 이름·회사명), 통신내용(COMM_CN)이 목록·상세·엑셀에 노출 — 접속기록 대상 여부 확인 필요 (11장)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | CpclCommSttus*에 @Scheduled, Quartz, JobLauncher 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/comm/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 연동 (사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 수신(조회만) | JSP include | 상세 화면에서 `/sanctn/incSanctn.do`로 결과보고 결재(reprtSanctnId)·통신내역 결재(sanctnId) 이력만 표시. 결재 저장(getSanctnId/comSanctn)·콜백(sanctnAfterCall)은 이 프로그램에 없음 (GenericServiceImpl 기본 sanctnAfterCall은 로그만) | 실시간 | 결재 이력 조회 API 재사용 | CpclCommSttusView.jsp:L8-13, GenericServiceImpl.java:L154-156 |
| 메일·알림 | - | - | - | 해당 없음 (Trsm/Thread 사용 0건). 결재 콜백 후 커밋 전 메일 발송 패턴 없음 | - | - | grep 결과 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (CpclCommSttusController.java:L95-97, L139-141) | SLF4J |
| 접속·감사 로그 | CustomInterceptor.postHandle SysLog: 처리코드·메뉴ID·URL·IP만 저장하고 `sysLogCn=""`(요청 파라미터 미기록) → 어떤 통신내역(commId)을 봤는지 남지 않음 | 감사 로그 이관 + 조회 대상 ID 기록 (CustomInterceptor.java:L146, L162) |
| 개인정보 접속기록 | 송·수신자 실명·회사명 노출 화면 — 법적 대상 여부 확인 필요 | 대상이면 조회자·대상ID·일시 기록 |
| 오류 감시 | ORA-01427 등이 삼켜져 빈 화면으로만 보임 | 예외 전파·알림 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통 기준선) | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 통신내역 현황 목록·엑셀 응답 시간 (행마다 서브쿼리 10개) | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 결과보고 중복 포함 시에도 목록·상세 조회 실패 없음 | 오류 0건 | 데이터 시나리오 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 목록(일반/선택목록), 상세(송·수신자 4종), 엑셀 | 분기 100% |
| API 비교 테스트 | CPW_060501 목록·상세·엑셀, CPW_060502 선택목록(결과보고 연월)·상세 팝업을 AS-IS와 비교 | 데이터 일치 |
| SQL 결과 비교 | 6개 SQL 결과 비교 | 100% 일치 |
| 통합 테스트 | 현업 통신내역 등록(CpclComm)→결재 완료→현황 조회→결과보고 선택·등록(CpclCommReprt)→선택목록에서 제외 확인 | 시나리오 통과 |
| 보안 점검 | 현업 계정으로 선택목록·상세 API 호출 시 거부 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 조회 기능(목록·상세·엑셀·선택목록)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 조회 전용 서비스로 만든다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·egov @Mapper·BaseException/EgovBizException·EgovMessageSource를 표준 MyBatis/DTO/업무예외/MessageSource로 바꾼다 | 5.1 | TC-EGV-003 | |
| REQ-EGV-004 | CpclMtgSttus와의 복제 구조를 공통화할지 결정하고, 하지 않으면 양쪽 동일 수정 체크리스트를 둔다 | 5.3 | TC-EGV-004 | |
| REQ-DAT-001 | SQL 6개(list, view, listTrnsmit, listTrnsmitExtrl, listRecptn, listRecptnExtrl)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | REPRT_DE·REPRT_SANCTN_ID 스칼라 서브쿼리가 다중행이 되어도 실패하지 않도록(최신 1건 등) 규칙을 정해 반영한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 조회 서비스는 readOnly 트랜잭션으로 둔다 | 6.3 | TC-DAT-003 | |
| REQ-WEB-001 | 통신내역 현황 목록 API는 완료 건만 대상으로 기간(년월)·검색유형(sj/cn/deptNm)·이해상충여부 조건과 페이징을 지원한다 | 7.1, 6.2 list | TC-WEB-001 | |
| REQ-WEB-002 | 결과보고용 선택목록 API를 메뉴 공통으로 제공하며 "결과보고 진행·완료에 포함된 건 제외"를 서버가 고정 적용한다 (요청 파라미터로 끌 수 없음) | 공유 현황, 8.1 | TC-WEB-002 | |
| REQ-WEB-003 | 상세 API는 메뉴 공통 1벌로 설계해 CPW_060501 상세와 CPW_060502 상세 팝업이 함께 사용한다 (송·수신자 대내/대외, 결과보고 결재ID 포함) | 공유 현황, 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 엑셀 API는 AS-IS 16개 컬럼·헤더·파일명을 유지하고 스트리밍으로 생성한다 | 7.5 | TC-WEB-004 | |
| REQ-WEB-005 | 미사용 상속 URL(regist, modify, insert, update, save, delete, updateSttus, listAll, ajax*, popup/list, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-005 | |
| REQ-SEC-001 | 조회 API 권한은 사용 메뉴 2개(CPW_060501, CPW_060502) 중 하나의 권한이 있을 때만 허용하고, 엑셀은 CPW_060501 권한으로 한정한다 | 8.1, 공유 현황 | TC-SEC-001 | |
| REQ-SEC-002 | 상세 조회는 완료 건 또는 결과보고에 포함된 건으로 제한한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-003 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 같은 처리코드·메뉴ID로 남기고, 상세 조회 시 대상 commId를 기록한다 | 7.3, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 SQL**: `list`를 CPW_060501 현황 목록·엑셀과 CPW_060502 선택 팝업이 함께 씀. 현황 화면 요구로 기본 조건(완료만)·검색조건을 바꾸면 결과보고 선택 팝업에 미완료 통신내역이 섞이거나 제외 규칙이 깨짐. 반대로 팝업용 제외 조건을 기본화하면 현황에서 보고된 건이 사라짐 | 상 | 중 | 현황 목록과 선택목록을 별도 쿼리·별도 API로 분리 | |
| RSK-002 | **공유로 인한 변경 영향 — 팝업 hidden 필드 계약**: 선택 팝업이 12개 hidden 값을 opener `fn_setCommDtlsInfo`로 넘기고 결과보고 화면이 td 순서대로 그림. 목록 필드명(trnsmitStr 등)을 바꾸면 결과보고 등록 화면이 깨짐 | 중 | 중 | 선택목록 응답 DTO 계약 고정 | |
| RSK-003 | **공유로 인한 변경 영향 — 상세 화면**: 같은 View.jsp를 popupAt 파라미터로 두 메뉴가 공유. 현황 화면용 버튼·항목 추가가 결과보고 팝업에도 노출됨 | 하 | 중 | React 컴포넌트에 표시 모드 명시 | |
| RSK-004 | **공유로 인한 변경 영향 — 권한**: 팝업 URL이 미등록이라 AS-IS에서는 권한 없이도 동작. TO-BE에서 메뉴별 권한을 엄격히 적용하면서 CPW_060502 권한을 빠뜨리면 결과보고 팝업이 깨짐 | 중 | 중 | REQ-SEC-001 | |
| RSK-005 | **공유로 인한 변경 영향 — VO 상속**: CpclCommSttusVO가 등록 프로그램 CpclCommVO를 상속. 등록 프로그램 VO 변경이 현황 프로그램에 전파 | 중 | 중 | TO-BE에서 DTO 분리 | |
| RSK-006 | 현업 사용자가 미등록 URL로 전사 통신내역 조회 | 상 | 중 | REQ-SEC-001 | |
| RSK-007 | 결과보고 중복 포함 시 ORA-01427로 현황 목록·상세 전체가 빈 화면 | 중 | 하 | REQ-DAT-002, REQ-WEB-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 관리부서 현황의 데이터 범위가 전사 전체인 것이 의도인지 | 8.1 | 업무 담당 | | 미결 | |
| 3 | CpclCommReprt 저장 시 통신내역 중복 포함을 서버가 막는지 | 8.1 | 개발팀 | | 미결 | |
| 4 | 운영 DB에 popup/ajaxList URL이 TB_COSY_RSC로 추가 등록되어 있는지 | 8.1 | 운영팀 | | 미결 | |
| 5 | OffsetLimitInterceptor 소스·ORDER BY 처리 | 6.2 | 개발팀 | | 미결 | |
| 6 | 라이브러리 버전(WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclCommSttusController extends GenericController | CommStatusController (@RestController, /api/cpcl/comm/status) |
| CpclCommSttusServiceImpl extends GenericServiceImpl | CommStatusQueryService (@Service, @Transactional(readOnly=true)) |
| CpclCommSttusMapper (egov @Mapper) | MyBatis @Mapper |
| CpclCommSttusVO extends CpclCommVO | 검색조건 DTO / 목록 항목 DTO / 상세 응답 DTO / 송·수신자 DTO |
| resultType EgovMap | 목록·송수신자 DTO |
| srchPage=POPUP hidden | 선택목록 전용 엔드포인트 |
| Tiles 뷰 4개 | 제거 (React) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접)
- [x] PageBounds, EgovBizException, BaseException, EgovMap
- [x] import javax.servlet
- [x] `${` 검색: 0건
- [x] Oracle 종속: LISTAGG WITHIN GROUP, TO_CHAR, TO_DATE, SUBSTR, REPLACE, `||`
- [x] 뷰 반환: list/search/view/popupView/popupList (regist/modify는 JSP 없음)
- [x] 배치 0건 / 연계: 결재 이력 include만, 메일 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO 분리(검색·목록·상세·송수신자), Mapper XML 이관(EgovMap 제거, 스칼라 서브쿼리 다중행 대응)
2. 조회 서비스 작성(readOnly), 현황 목록과 선택목록 쿼리 분리
3. REST Controller: 현황 목록·상세·엑셀·선택목록 (권한: CPW_060501/CPW_060502)
4. CpclComm(등록)·CpclCommReprt(결과보고)와 연동 테스트
5. AS-IS 결과 비교 테스트
