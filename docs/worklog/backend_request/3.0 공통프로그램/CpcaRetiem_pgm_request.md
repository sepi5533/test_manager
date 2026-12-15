# CpcaRetiem 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.34)

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010207 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 보고서항목 | 관리부서(CPW) | 진입 (메뉴 메인 RSC `CPW_010207_01` list.do, MAIN_AT=Y) + 자체 팝업 2개(구분관리, 구분선택) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, mngRegist.do, ajaxSaveList.do, popup/list.do, popup/search.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/retiem/CpcaRetiemList.jsp:L28, L37-38, L80, L86 / CpcaRetiemView.jsp:L38-41 / CpcaRetiemRegist.jsp:L55, L57, L65, L92 / CpcaRetiemMngRegist.jsp:L145, L147 / CpcaRetiemPopupList.jsp:L11 |
| CPW_010204 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | 관리부서(CPW) | 팝업(결과보고서 항목 다중 선택) + ajax 재조회 + **Java 직접 호출**(보고서 등록화면 기본 항목) | choise/list.do → ajaxList.do / (Java) CpcaRetiemService.list | blueit/cpms/WebContent/WEB-INF/jsp/cpca/report/CpcaReportRegist.jsp:L67, L130-153 / CpcaRetiemChoiseList.jsp:L145, L247-249 / blueit/cpms/src/main/java/com/tyli/cpms/cpca/report/CpcaReportController.java:L29-30, L42-61 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22, L32, L36, L39.
- URL 권한(MENU_RSC): CPW_010207 → CPW_010207_01~13 (L1845-1857). CPW_010204 → 자기 RSC 01~08 + CPW_010202_11/12(계획 팝업) + **CPW_010207_14(choise/list.do), CPW_010207_15(ajaxList.do)** (L1802-1813). 즉 보고서항목 RSC 14·15는 결과보고 메뉴 권한에만 연결되어 있다.
- **매핑서에 없는 추가 사용처 (소스 확인)**
  - Java 직접 호출: `CpcaReportController`가 `CpcaRetiemService`를 `@Resource`로 주입하고 `regist()` 오버라이드에서 `srchUseAt=Y`로 `list`를 호출해 결과보고 등록화면 기본 항목(slist)을 채운다 (CpcaReportController.java:L29-30, L51-53).
  - 데이터 의존: `CpcaReportMapper.insertRetiem`이 TB_CPCA_RETIEM을 `CONNECT BY PRIOR UPPER_RETIEM_ID = RETIEM_ID`로 거슬러 올라가 선택 항목과 상위 구분을 TB_CPCA_RESULT_RETIEM에 스냅샷 복사 (blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/report/CpcaReportMapper.xml:L139-155, blueit/cpms/src/main/java/com/tyli/cpms/cpca/report/CpcaReportServiceImpl.java:L54). 보고서 조회(listRetiem)는 스냅샷 테이블만 읽음(CpcaReportMapper.xml:L121-136).
  - JSP·JS 전수 검색(`/cpca/retiem/`) 결과 위 2개 메뉴 외 호출 없음. Java 참조도 CpcaReportController 1곳뿐.

### 메뉴별 프로그램 조합 (교차 참조)

| 메뉴ID | CpcaRetiemController | 함께 쓰는 프로그램 | 근거 |
|---|---|---|---|
| CPW_010207 보고서항목 | 진입 (CRUD·엑셀·구분관리·구분선택) | 공통 페이지네이션(/goPagination.do) | CpcaRetiemList.jsp:L69 |
| CPW_010204 결과보고 | choise/list.do + ajaxList.do, Java list | CpcaReportController(진입), CpcaPlanController(계획 팝업, CpcaPlan_pgm_request.md), CpcaTargetDept/Chkiem/Rptiem(간접, CpcaTargetDept_pgm_request.md·CpcaChkiem_pgm_request.md 공유 현황 표) | CpcaReportRegist.jsp:L131, L156 |

### 같은 URL·같은 SQL의 메뉴별 동작 분기

| URL / SQL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| `list` SQL (2레벨 항목) | srchUseAt | CPW_010207 list/search.do | 화면 선택값(전체/Y/N) 그대로 사용 → 미사용 항목도 조회 | CpcaRetiemList.jsp:L11-15, Mapper XML:L46-48 |
| `list` SQL | srchUseAt=Y (서버 강제) | CPW_010204 choise/list.do | 첫 화면은 서버에서 `setSrchUseAt("Y")` 강제 | Controller.java:L112 |
| `list` SQL | srchUseAt=Y (**클라이언트 hidden**) | CPW_010204 ajaxList.do | 검색·페이지 이동은 상속 ajaxList가 처리하며 서버 강제가 없다. hidden 값을 지우면 미사용 항목도 선택 가능 | CpcaRetiemChoiseList.jsp:L7, L145, GenericController.java:L472-484 |
| `list` SQL | srchUseAt=Y (Java 고정), 페이징 없음 | CPW_010204 보고서 regist.do | 사용 중인 2레벨 항목 **전체**를 보고서 기본 항목으로 채움 | CpcaReportController.java:L51-53, GenericServiceImpl.java:L63-77 |
| `list` SQL | srchTy = nm / up | CPW_010207, CPW_010204 | nm=항목내용, up=상위 구분명 LIKE | Mapper XML:L49-54 |
| 페이지 크기 | pageUnit / ajaxPageUnit | CPW_010204 팝업 | 첫 화면은 CommonVO 기본 pageUnit(세션 공통값), ajax 재조회는 ajaxPageUnit=10 → 첫 페이지와 이후 페이지 크기가 다를 수 있음 (확인 필요) | GenericController.java:L775-790, CpcaRetiemChoiseList.jsp:L6, L121 |
| `listSub` SQL (1레벨 구분) | srchUseAt | CPW_010207 mngRegist.do | 조건 없음 → 사용·미사용 구분 전체 + 하위 건수(LOWER_CNT) | Controller.java:L42, Mapper XML:L6-25 |
| `listSub` SQL | srchUseAt=Y (서버 강제), srchTy=nm(hidden) | CPW_010207 popup/list.do, popup/search.do | 사용 중 구분만, 구분명 검색, 페이징 | Controller.java:L90-92, CpcaRetiemPopupList.jsp:L8 |
| exceldown.do | 현재 검색조건 | CPW_010207 | 페이징 없이 현재 조건 전체를 4컬럼으로 출력 | Controller.java:L122-139 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpca/retiem/CpcaRetiemController.java, ServiceImpl = .../cpca/retiem/CpcaRetiemServiceImpl.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/retiem/CpcaRetiemMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpca/retiem/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcaRetiemController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 6개(List, View, Regist, MngRegist 팝업, PopupList 팝업, ChoiseList 팝업)는 React로 별도 전환 (JSP→React 요구사항 정의서 참조). ChoiseList는 결과보고(CPW_010204) 화면의 공통 선택 모달로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcaRetiemController(148줄), CpcaRetiemService(22줄), CpcaRetiemServiceImpl(51줄), CpcaRetiemMapper(19줄), CpcaRetiemVO(75줄), CpcaRetiemMapper.xml(102줄, SQL 6개), validator/cpca/retiem/CpcaRetiem.xml(31줄) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), CpcaReportController/ServiceImpl/Mapper(결과보고 — 의존 관계만 기재), 페이지네이션(/goPagination.do) |
| 전환 원칙 | 2단계(구분=1레벨, 항목=2레벨) 보고서항목 마스터 관리 로직은 유지하고 프레임워크만 전환 / 항목 선택 API는 결과보고 화면과 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPCA_RETIEM, TB_CPCA_RESULT_RETIEM) 변경 없음 |
| 제약 사항 | 결과보고(CPW_010204)의 등록화면 기본 항목·선택 팝업·스냅샷 복사(CONNECT BY)를 동시에 검증해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS / eGovFrame 실행환경 라이브러리 |
| 보고서항목(RETIEM) | 자율점검 결과보고서에 들어가는 항목 마스터. RETIEM_LEVEL 1=구분(상위), 2=항목 |
| 구분관리(mngRegist) | 1레벨 구분을 행 단위로 추가·수정·삭제하는 팝업 (editTy I/U/D) |
| 결과항목 스냅샷 | 결과보고 저장 시 TB_CPCA_RETIEM에서 선택 항목+상위 구분을 TB_CPCA_RESULT_RETIEM으로 복사한 사본 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | Controller.java:L8-9, ServiceImpl.java:L6, CpcaRetiemService.java:L6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpcaRetiemVO.class)` (Controller.java:L31). popup/list.do·choise/list.do가 `addReference`로 새 VO를 만들어 같은 이름(cpcaRetiemVO)으로 모델에 넣으므로, 등록 화면에서 구분 선택 팝업을 열면 세션 VO가 팝업용 VO로 바뀜(15.1 RSK-004) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpca.retiem | 결과보고서 항목 마스터 관리 + 선택 팝업 | 5 | |
| com.tyli.cpms.cpca.report | 자율점검 결과보고 (이 프로그램 Service를 직접 주입) | - | 의존 대상, 범위 외 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 대상 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 315줄 | Controller 148, Service 22, ServiceImpl 51, Mapper 19, VO 75 |
| Controller 수 / URL 수 | 1 / 직접 선언 5개(mngRegist, ajaxSaveList, popup/list, popup/search, choise/list) + 오버라이드 1개(exceldown) + 상속 URL 27개 | 화면 실사용 15개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 6 (select 3, insert 1, update 1, delete 1) | |
| JSP 수 | 6 | List, View, Regist, MngRegist, PopupList, ChoiseList |
| 배치 Job 수 | 0 | 9장 |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | Controller.java:L26-27 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpcaRetiemMapper.java:L10-13 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 | PageHelper 또는 직접 페이징 | 최신 | 대체 | CpcaRetiemService.java:L8, Controller.java:L91, L113 |
| 4 | Apache POI (XSSF) | 미확인 | 엑셀 다운로드(ExcelUtil.excelDownload) | POI 최신 (SXSSF) | 최신 | 변경 | Controller.java:L138 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpca/retiem/CpcaRetiem.xml |
| 6 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 import하는 비공개 jar 없음 (import 검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 항목내용(retiemCn) 4000byte 입력 | 출력 이스케이프(React) | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(com.tyli.cpms) | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | saveList 일괄 처리 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | secured-object-config sqlRolesAndUrl (TB_COSY_RSC.RSC_PTTRN||'.*' 정규식) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-133 |
| context-validator.xml | beanValidator (commons-validator) | insert/update 검증 | Bean Validation | 대체 | blueit/cpms/src/main/resources/spring/context-validator.xml |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, AnnotationCommandArrayArgumentResolver | 뷰·JSON·@CommandArray 바인딩 | @RestController + @RequestBody List<DTO> | 대체 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L32, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ca.retiem.info | "보고서항목" | 엑셀 파일명·제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1580 |
| message-common.properties | cpw.ca.retiem.choise | "보고서항목 선택" | 선택 팝업 제목 | messages.properties | message-common.properties:L1581 |
| message-common.properties | cpw.ca.retiem.upperInfo / upperMng | "구분정보" / "구분관리" | 팝업 제목 | messages.properties | message-common.properties:L1585-1586 |
| message-common.properties | cpw.ca.retiem.msg.before.lower | "하위 정보를 먼저 삭제해 주세요." | 구분 삭제 화면 검증(서버 검증 없음) | messages.properties | message-common.properties:L1584 |
| message-common.properties | cpw.ca.retiem.upperRetiemId, retiemCn, retiemNm, msg.noChoise | 라벨 | **결과보고 화면(CpcaReportRegist/View)도 같은 키 사용** | 키 유지 | CpcaReportRegist.jsp:L80-81, L184, CpcaReportView.jsp:L60-61 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcaRetiemVO, CpcaRetiemService> | 상속 | Controller.java:L32 | 상속 URL 27개 + exceldown 오버라이드 + 추가 URL 5개 | 상속 제거, 실사용 기능만 REST 메서드로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L19, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | list/view/insert/update/delete는 부모 그대로(insert·update·delete 시 fileService.comFile·sanctnService 형식 호출 포함) | 상속 제거, 결재·파일 호출 제거(이 업무는 첨부·결재 없음) | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpcaRetiemMapper.java:L13-14 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 사용 | CpcaRetiemService.java:L17-19, Mapper XML:L6, L28 | 목록 결과 | DTO | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L48, L64, L69, L100, L118, L127-134 | 메시지·엑셀 라벨 | MessageSource | 하 |
| BaseException / EgovBizException | throws / catch | Controller.java:L43-47, L70-74, L94-98 | 예외 삼킴 (choise/list.do는 try/catch 없음 L105-120) | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 사용 | Controller.java:L91-92, L113-114 | 페이징 | 페이징 DTO | 하 |
| @CommandArray (AnnotationCommandArrayArgumentResolver) | 사용 | Controller.java:L62 | 같은 이름 파라미터 배열을 인덱스별 VO 리스트로 변환 (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/AnnotationCommandArrayArgumentResolver.java:L84-101) | JSON 배열 @RequestBody | 중 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO.suserId = CommonUtil.getUserId() (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44) | RGS/UPD_USER_ID | SecurityContextHolder 유틸 | 중 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L313, L348 (insert/update), blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ComDefaultBeanValidator.java:L34 | 폼명 미지정 시 클래스 단축명(cpcaRetiemVO) 규칙 사용 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | SanctnService | Y | GenericServiceImpl.insert/update/delete가 getSanctnId/comSanctn 호출(요청 파라미터 sanctnVriablNm 없으면 동작 안 함) | 호출 제거 | GenericServiceImpl.java:L110-146 |
| 첨부파일 | FileService | Y | 위와 같이 comFile 형식 호출(fileVriablNm 파라미터 없음) | 호출 제거 | GenericServiceImpl.java:L112, L125, L143 |
| 공통코드 | - | - | 사용 안 함 (USE_AT_NM은 SQL CASE 하드코딩 '사용'/'미사용') | 메시지 키 또는 코드 | Mapper XML:L35-38 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통) | 발주 기관 확인 필요 |
| 항목 선택 API 위치 | 이 프로그램에 유지 / 결과보고로 이동 | 미결 — 마스터 소유 프로그램(보고서항목)에 `/api/cpca/report-items/selectable` 유지 권장 | 공유 현황 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpca/retiem/CpcaRetiemMapper.xml | MyBatis | CpcaRetiemMapper | 6 | `\|\|` 문자열 결합, NVL, TO_NUMBER/SUBSTR(채번), TO_CHAR, SYSDATE | Oracle 유지 시 그대로 이관. 채번은 시퀀스로 대체 검토 | 하 | Mapper XML 전체 |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| listSub | select (EgovMap) | TB_CPCA_RETIEM (LEVEL=1) + 하위 건수 상관 서브쿼리 | mngRegist.do(전체), popup/list·search.do(Y 고정·페이징) | `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | srchTy는 nm만 처리. LOWER_CNT는 하위 USE_AT 무관 건수 | Mapper XML:L6-25 |
| list | select (EgovMap) | TB_CPCA_RETIEM A (LEVEL=2) LEFT JOIN 자기자신 AP(상위) | list/search.do, choise/list.do, ajaxList.do, exceldown.do, **CpcaReportController.regist(Java)** | `\|\|`, TO_CHAR(UPD_DT) | 없음 | USE_AT_NM 한글 하드코딩. 고정 ORDER BY(상위 정렬순→상위명→정렬순→내용) | Mapper XML:L28-56 |
| view | select (VO) | 위와 같은 조인 | view.do, modify.do | TO_CHAR | 없음 | | Mapper XML:L58-72 |
| insert | insert + selectKey | TB_CPCA_RETIEM | insert.do, ajaxSaveList.do(editTy=I), ajaxInsert.do(미사용) | `'RGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(RETIEM_ID,5))),0)+1)`, SYSDATE | 없음 | MAX+1 채번 (6.4) | Mapper XML:L74-83 |
| update | update | TB_CPCA_RETIEM | update.do, ajaxSaveList.do(editTy=U), ajaxUpdate.do(미사용) | SYSDATE | 없음 | RETIEM_LEVEL·UPPER_RETIEM_ID도 갱신 → 클라이언트 값으로 레벨·상위 변경 가능 | Mapper XML:L85-95 |
| delete | delete (물리) | TB_CPCA_RETIEM | delete.do, ajaxSaveList.do(editTy=D), ajaxDelete.do(미사용) | - | 없음 | **물리 삭제, 하위 존재 검사 없음** (8.1) | Mapper XML:L97-100 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk`, `updateSttus` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-25). 상속 URL save.do / ajaxSave.do / ajaxDuplChk.do / updateSttus.do / ajaxUpdateSttus.do는 호출 시 MyBatis BindingException → Controller가 삼키고 실패 메시지.
- **SQL Injection 위험 (`${}`)**: Mapper XML `${}` 사용 0건. validator XML의 `${var:maxByte}`는 commons-validator 치환자로 SQL과 무관(CpcaRetiem.xml:L17).
- **잠재 위험 (확인 필요)**: 정렬 문자열(CommonVO.sortString)이 PageBounds `Order.formString`으로 ORDER BY에 들어감 (GenericController.java:L792-806, GenericServiceImpl.java:L72-73). 이 프로그램 JSP에는 정렬 헤더(orderNm)가 없지만 파라미터로 보내면 동작. 인터셉터 소스 부재로 이스케이프 여부 확인 불가.
- **연관 SQL(범위 외, 의존)**: CpcaReportMapper.insertRetiem — TB_CPCA_RETIEM CONNECT BY 계층 복사, `START WITH RETIEM_ID IN (foreach)`; 선택이 없으면 `START WITH RETIEM_ID IS NULL`(0건) (CpcaReportMapper.xml:L139-155).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, *Impl.* | saveList(구분 N건 I/U/D 루프) 1 트랜잭션, insert/update/delete 단건 | @Transactional | 한 행 실패 시 전체 롤백 — 유지 |
| 어노테이션 | GenericServiceImpl @Transactional (중복) | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 예외 삼킴 | Controller가 예외를 잡아 jsonView/Flash 메시지로 전달 | 서비스 경계에서는 전파되어 롤백됨 | @RestControllerAdvice | Controller.java:L66-74 |
| saveList 처리 순서 | 요청 배열 순서대로 I/U/D 실행. 화면은 삭제 행을 배열 **끝**에 붙임 | 같은 트랜잭션 | 순서 의존 없음(삭제는 하위 없는 구분만 화면 허용) | ServiceImpl.java:L33-49, CpcaRetiemMngRegist.jsp:L102-105 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 보고서항목 ID | selectKey `'RGI_' || MAX(숫자부)+1` (BEFORE) | TB_CPCA_RETIEM | 동시 등록 시 중복 키 위험(락 없음). 시퀀스 또는 채번 테이블로 대체, 접두어 'RGI_' 형식 유지. saveList 루프 안에서 여러 건 insert 시 같은 트랜잭션이라 직전 insert가 보이므로 순차 증가함 |
| 구분/항목 레벨 | 화면 hidden 값(retiemLevel=1 구분관리, 2 등록화면) | - | 서버에서 기능별로 레벨 고정 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpca/retiem/*")` (Controller.java:L30). 뷰 규칙: `tilessub/cpca/retiem/CpcaRetiem{List|View|Regist}`, 팝업 `tilespopup/cpca/retiem/CpcaRetiem{MngRegist|PopupList|ChoiseList}` (GenericController.java:L836-854, Controller.java:L49, L101, L119).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpca/retiem/list.do | GET/POST | String(뷰) | CpcaRetiemList (list, cpcaRetiemVO) | 메뉴 진입, Regist 목록 버튼, 구분관리 저장 후 opener (CPW_010207) | GET /api/cpca/report-items?useAt&srchTy(nm\|up)&srchWrd&page&size | 변경 | GenericController.java:L143-164, Regist.jsp:L55, MngRegist.jsp:L147 |
| 상속 search | /cpca/retiem/search.do | GET/POST | String(뷰) | 동일 | List.jsp:L28, View.jsp:L38 | 위와 동일 | 변경 | GenericController.java:L143 |
| 상속 view | /cpca/retiem/view.do | GET/POST | String(뷰) | CpcaRetiemView | List.jsp:L86, insert/update 후 리다이렉트 | GET /api/cpca/report-items/{retiemId} | 변경 | GenericController.java:L203-218 |
| 상속 regist | /cpca/retiem/regist.do | GET/POST | String(뷰) | CpcaRetiemRegist (registFlag=insert, retiemLevel=2) | List.jsp:L37, View.jsp:L39 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-236, Regist.jsp:L7-13 |
| 상속 modify | /cpca/retiem/modify.do | GET/POST | String(뷰) | CpcaRetiemRegist (registFlag=update) | View.jsp:L40 | 상세 API 재사용 | 제거 | GenericController.java:L246-261 |
| 상속 insert | /cpca/retiem/insert.do | POST | ModelAndView(Redirect) | 검증(cpcaRetiemVO) 실패 시 Regist 뷰, 성공·실패 → redirect view.do + Flash | Regist.jsp:L92 | POST /api/cpca/report-items (level=2 고정, upperRetiemId 필수) | 변경 | GenericController.java:L308-332 |
| 상속 update | /cpca/retiem/update.do | POST | ModelAndView(Redirect) | 검증 후 mapper.update → redirect view.do | Regist.jsp:L92 | PUT /api/cpca/report-items/{retiemId} | 변경 | GenericController.java:L343-367 |
| 상속 delete | /cpca/retiem/delete.do | POST | ModelAndView(Redirect) | 물리 삭제 → redirect list.do | Regist.jsp:L57, View.jsp:L41 | DELETE /api/cpca/report-items/{retiemId} | 변경 | GenericController.java:L407-424 |
| **오버라이드** exceldown | /cpca/retiem/exceldown.do | GET/POST | void(엑셀 스트림) | service.list 전체 → POI xlsx 4컬럼(구분, 항목내용, 정렬순서, 사용여부) | List.jsp:L38 | GET /api/cpca/report-items/excel | 변경 | Controller.java:L122-139 |
| **추가** mngRegist | /cpca/retiem/mngRegist.do | GET/POST | String(뷰) | tilespopup CpcaRetiemMngRegist (listSub 전체) | List.jsp:L80 (팝업 800x600) | GET /api/cpca/report-item-groups (사용·미사용 전체 + lowerCnt) | 변경 | Controller.java:L39-50 |
| **추가** ajaxSaveList | /cpca/retiem/ajaxSaveList.do | POST | jsonView | {resultCd, message} | MngRegist.jsp:L145 | PUT /api/cpca/report-item-groups (body: [{retiemId?, retiemCn, sortSn, useAt, op:I\|U\|D}]) | 변경 | Controller.java:L61-78, ServiceImpl.java:L33-49 |
| **추가** popup/list | /cpca/retiem/popup/list.do | GET/POST | String(뷰) | tilespopup CpcaRetiemPopupList (listSub, useAt=Y 고정, 페이징) | Regist.jsp:L65 (구분 선택) | GET /api/cpca/report-item-groups/selectable?srchWrd&page&size | 변경 | Controller.java:L81-102 |
| **추가** popup/search | /cpca/retiem/popup/search.do | GET/POST | String(뷰) | 동일 (addReference 미호출 → 세션 VO에 바인딩) | PopupList.jsp:L11 | 위와 동일 | 변경 | Controller.java:L81, L85 |
| **추가** choise/list | /cpca/retiem/choise/list.do | GET/POST | String(뷰) | tilespopup CpcaRetiemChoiseList (list, useAt=Y 고정) | **CPW_010204** CpcaReportRegist.jsp:L131 (1000x800) | **메뉴 공통** GET /api/cpca/report-items/selectable?srchTy&srchWrd&page&size (useAt=Y 서버 고정) | 변경 | Controller.java:L105-120 |
| 상속 ajaxList | /cpca/retiem/ajaxList.do | POST | jsonView | {list, cpcaRetiemVO.pageTotalCnt} | **CPW_010204** ChoiseList.jsp:L145 | 위 selectable API로 통합 | 변경 | GenericController.java:L472-484 |
| (Java 호출) | CpcaRetiemService.list(srchUseAt=Y) | - | List | 결과보고 등록화면 기본 항목 slist | **CPW_010204** /cpca/report/regist.do | 결과보고 API가 `ReportItemService.findActiveItems()` 호출 | 변경 | CpcaReportController.java:L42-61 |

- 화면 공통 include: `/goPagination.do` (List.jsp:L69, PopupList.jsp:L41, ChoiseList.jsp:L59) — 공통 프로그램 소관.
- 선택 결과 전달: PopupList → `opener.fn_setRetiemPopup({retiemId, retiemNm})` (PopupList.jsp:L48-54, Regist.jsp:L70-73); ChoiseList → `opener.fn_setRetiemChoise([{upperRetiemId, upperRetiemCn, retiemId, retiemCn}])` (ChoiseList.jsp:L231-251, CpcaReportRegist.jsp:L136-152).

**(B) 상속·선언으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxListAll.do, ajaxView.do | 목록/상세 | 동작함. URL 권한 미등록 | 제거 |
| save.do, ajaxSave.do | save | XML `save` id 없음 → 실패 | 제거 |
| ajaxInsert.do, ajaxUpdate.do | 입력/수정 | **동작함, 검증(validator) 없이 저장** | 제거 |
| ajaxDelete.do | 삭제 | **동작함 (물리 삭제)**, URL 권한 미등록 | 제거, 즉시 차단 권장 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | 상태/중복 | XML id 없음 → 실패 | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿명 미설정, 사용 안 함 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpca/retiem/{동작}.do | /api/cpca/report-items (2레벨), /api/cpca/report-item-groups (1레벨), 선택용 /selectable |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes, @CommandArray 병렬 배열 | JSON DTO, 일괄 저장은 객체 배열 |
| 응답 형식 | Tiles JSP, Redirect+Flash, jsonView | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds, 선택 팝업은 첫 화면 pageUnit / ajax 10 혼재 | page, size (선택 기본 10) |
| 날짜 | UPD_DT 'YYYY-MM-DD' 문자열 | 기존 형식 유지 여부 프론트 합의 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴ID 세션 저장, SysLog 저장 | *.do | HandlerInterceptor/AOP | dispatcher-servlet.xml:L40 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 병렬 배열 → List<VO> (최대 길이 기준, 인덱스 매칭) | ajaxSaveList.do | @RequestBody List<DTO> | AnnotationCommandArrayArgumentResolver.java:L84-101 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 → suserId·retiemLevel 등 모든 필드 바인딩 | 이 Controller | DTO로 제한 | Controller.java:L141-146 |
| @SessionAttributes | 세션 | VO 세션 보관 | 이 Controller | 제거 | Controller.java:L31 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | mngRegist·popup 목록 실패 시 빈 목록으로 정상 응답 (Controller.java:L43-47, L94-98) | 예외 전파 + 공통 처리 |
| **choise/list.do 예외 미처리** | try/catch 없음 → 예외 시 공통 오류 JSP가 팝업에 표시 (Controller.java:L105-120) | 공통 처리로 통일 |
| ajaxSaveList 실패 | resultCd=F + 메시지 (예외 문구 일부 포함 가능) | 400/500 + 메시지 키 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | exceldown 오버라이드, ExcelUtil.excelDownload(POI XSSF). 컬럼 4개: upperRetiemCn, retiemCn, sortSn, useAtNm (2레벨만, 1레벨 구분 단독 행 없음) | 현재 조건 전체 (페이징 없음) | POI SXSSF 스트리밍 (Controller.java:L122-139) |
| 첨부파일 | 해당 없음 (fileVriablNm 파라미터를 보내지 않음) | - | - |
| 엑셀 업로드 | 해당 없음 (검색 결과 없음) | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 팝업은 매 요청 독립 조회 |
| 팝업 → 화면 전달 | AS-IS는 opener.fn_setRetiemPopup / fn_setRetiemChoise 콜백. TO-BE는 React 모달(onSelect)로 대체하고 선택 응답 필드(upperRetiemId, upperRetiemCn, retiemId, retiemCn)를 고정 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml:L26-99 |
| URL 권한 등록 (CPW_010207) | TB_COSY_RSC CPW_010207_01~15: list, search, view, regist, modify, insert, update, delete, exceldown, mngRegist, ajaxSaveList, popup/list, popup/search, choise/list, ajaxList. MENU_RSC는 CPW_010207에 01~13만 연결 | REST 경로별 권한 재매핑 | MENU SQL:L470-484, L1845-1857 |
| URL 권한 등록 (CPW_010204) | MENU_RSC CPW_010204 → CPW_010207_14(choise/list), _15(ajaxList) | 결과보고 권한에는 selectable API만 허용 | MENU SQL:L1812-1813 |
| 역할 | ROLE_ADMIN/MANAGE/CNFIT가 COM_005_002(관리부서) 메뉴 전체 보유 → 두 메뉴 모두 접근 | 동일 | MENU SQL:L3112-3115, L3118-3119, L3134-3139, L3143-3145 |
| **미등록 URL** | listAll/searchAll, ajaxView, ajaxListAll, ajaxInsert, ajaxUpdate, **ajaxDelete** 등 상속 URL은 TB_COSY_RSC에 없음. sqlRolesAndUrl은 등록된 RSC_PTTRN만 정규식으로 보호 → 미등록 URL은 권한 검사 대상에서 빠짐 (확인 필요: egov-security 미매칭 URL 기본 정책) | 모든 API에 명시적 권한 규칙, 기본 거부 | context-security.xml:L104-133 |
| 세션 사용자 | VO 생성 시 suserId = CommonUtil.getUserId(). @CommandArray는 행마다 VO를 새로 생성하므로 행별 suserId도 로그인 ID로 초기화 후 요청 파라미터로 덮어쓰기 가능 | 서버에서 인증 정보로 설정 | CommonVO.java:L126, AnnotationCommandArrayArgumentResolver.java:L97-101 |
| **사용자 ID 위조 가능성** | DISALLOWED_FIELDS 빈 배열 + CommonVO.setSuserId public → insert/update/ajaxSaveList에서 `suserId` 파라미터로 RGS/UPD_USER_ID 변조 가능 (확인 필요: 바인딩 순서) | DTO에서 제외 | Controller.java:L141-146, CommonVO.java:L581-583 |
| **화면 제어만 있는 검증 ①** | 하위 항목이 있는 구분은 삭제 버튼을 숨기고(lowerCnt<1일 때만 표시) JS에서 차단 — 서버 saveList·delete는 하위 존재 검사 없이 물리 삭제 → 2레벨 항목이 상위 없는 고아 데이터가 됨 | 서버에서 하위 존재 시 409 | MngRegist.jsp:L46-48, L97-101, ServiceImpl.java:L42-43, Mapper XML:L97-100 |
| **화면 제어만 있는 검증 ②** | 하위가 있는 구분은 사용여부 select를 disabled 처리하지만 저장 직전 disabled를 풀어 원래 값 전송 — 서버는 값 검증 없음 | 서버 규칙(하위 사용 중이면 미사용 불가 여부) 결정 | MngRegist.jsp:L40, L141-143 |
| **화면 제어만 있는 검증 ③** | 구분관리 저장의 구분명·정렬순서 필수는 JS만 검사. ajaxSaveList는 validator를 호출하지 않음 | Bean Validation | MngRegist.jsp:L110-134, Controller.java:L61-78 |
| **화면 제어만 있는 검증 ④** | 선택 팝업의 사용여부 'Y'는 ajaxList에서 클라이언트 hidden 값에 의존 | 서버 고정 | ChoiseList.jsp:L7 |
| 레벨 변조 | retiemLevel·upperRetiemId가 hidden 필드 → update.do로 레벨 1↔2 변경 가능, ajaxSaveList로 2레벨 생성 가능 | 기능별 레벨 서버 고정 | Regist.jsp:L10-16, MngRegist.jsp:L32, L64, Mapper XML:L85-95 |
| 데이터 권한 | 없음 (관리부서 마스터) | 요건 확인 필요 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper XML `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] XSS ①: List.jsp:L63 `<c:out value="${cf:crlfToBr(r.retiemCn)}" escapeXml="false"/>` — StringUtil.crlfToBr는 개행만 `<br />`로 바꾸고 HTML 이스케이프를 하지 않음(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/StringUtil.java:L456-465). 입력 시 HTMLTagFilter 치환에 의존. 같은 패턴이 결과보고 화면(CpcaReportRegist.jsp:L90, CpcaReportView.jsp:L69)에도 있음
- [ ] XSS ②: PopupList.jsp:L34 `fn_choice('${r.retiemId}','<c:out value="${r.retiemCn}" />')` — c:out은 `'`를 `&#039;`로 바꾸지만 onclick 속성에서 다시 `'`로 해석되어 JS 문자열이 깨짐/삽입 가능
- [ ] CSRF: 상태 변경 URL이 GET도 허용(@RequestMapping 메서드 미지정)
- [ ] 미등록 URL(ajaxDelete.do, ajaxInsert.do 등) 권한 우회 (8.1)
- [ ] suserId 바인딩 (8.1)
- [ ] 오류 메시지에 예외 문구 노출 (GenericController.java:L971-982)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cpca/retiem 패키지에 @Scheduled, Quartz, JobLauncher 사용 없음, 배치 등록(TB_COSY_BATCH) bean에서 참조 없음 (검색 결과 0건) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | HttpURLConnection/RestTemplate/메일(TrsmUtil) 사용 없음 (검색 결과 0건). 결재(com.tyli.cpms.cosy.sanctn) 업무 연동 없음 — GenericServiceImpl의 insert/update/delete가 형식상 getSanctnId/comSanctn을 호출하나 sanctnVriablNm 파라미터를 보내는 화면 없음 | - | 호출 제거 | GenericServiceImpl.java:L110-146, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73, L104 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg / getExceptionMsg (Controller.java:L44-46, L71-73, L95-97) | SLF4J, 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor SysLog (URL 접미어 기준 처리코드) | 감사 로그 이관 |
| 변경 이력 | 없음 (UPD_DT/UPD_USER_ID 덮어쓰기, 물리 삭제) | 요건 확인 필요. 결과보고는 스냅샷으로 보존됨 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse, WAR, 수동 (공통 기준선) | 시스템 공통 문서 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 보고서항목 목록·선택 API 응답 시간 | AS-IS 이하 | API 비교 테스트 |
| NF-002 | 정합성 | 결과보고 저장 시 스냅샷(CONNECT BY 계층 복사) 결과가 AS-IS와 같음 | 행 100% 일치 | 결과보고 등록 시나리오 비교 |
| NF-003 | 호환 | 보고서항목 관리(CPW_010207)와 결과보고(CPW_010204) 동시 동작 | 시나리오 통과 | 통합 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 항목 등록·수정·삭제, 구분 일괄 저장(I/U/D 혼합), 하위 있는 구분 삭제 차단 | 주요 분기 100% |
| SQL 결과 비교 | list/listSub 조건 조합(useAt, srchTy) 결과·정렬 비교 | 100% 일치 |
| API 비교 테스트 | 선택 API를 AS-IS choise/list.do·ajaxList.do와 비교 | 데이터 일치 |
| 통합 테스트 (공유) | CPW_010207에서 항목 추가·미사용 처리 → CPW_010204 결과보고 등록화면 기본 항목·선택 팝업·저장 스냅샷 확인 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면 실사용 기능(목록·상세·등록·수정·삭제·엑셀·구분관리·구분선택·항목선택)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 insert/update/delete의 첨부파일·결재 형식 호출을 제거한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | egov @Mapper·EgovMap·BaseException·EgovMessageSource를 MyBatis 표준·DTO·업무 예외·MessageSource로 대체하고 메시지 키(cpw.ca.retiem.*)는 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | @CommandArray 병렬 배열 바인딩을 JSON 객체 배열(@RequestBody)로 대체한다 | 5.1, 7.3 | TC-EGV-004 | |
| REQ-DAT-001 | Mapper XML SQL 6개(listSub, list, view, insert, update, delete)를 이관하고 결과·정렬이 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 항목 ID 채번(RGI_ + MAX+1)을 동시성 안전한 방식으로 바꾸되 ID 형식은 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 구분 일괄 저장(I/U/D)은 단일 트랜잭션으로 처리하고 하나라도 실패하면 전체 롤백한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 사용여부명(USE_AT_NM) 한글 하드코딩을 메시지/코드로 바꾸거나 응답에서 useAt만 내려 프론트가 표시한다 | 6.2 list | TC-DAT-004 | |
| REQ-DAT-005 | 페이징을 TO-BE 방식으로 바꾸고 총 건수·결과가 같아야 한다 | 5.1 | TC-DAT-005 | |
| REQ-WEB-001 | 보고서항목 목록 API는 사용여부(전체/Y/N)·검색유형(nm/up)·검색어·페이징을 지원한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 항목 등록·수정 API는 레벨 2를 서버에서 고정하고 상위 구분·항목내용(4000byte)·정렬순서(정수)·사용여부를 필수 검증한다 | 7.1 insert/update, CpcaRetiem.xml:L9-28 | TC-WEB-002 | |
| REQ-WEB-003 | 구분 관리 API는 사용·미사용 전체 구분과 하위 건수(lowerCnt)를 반환하고, 일괄 저장 시 레벨 1을 서버에서 고정한다 | 7.1 mngRegist/ajaxSaveList | TC-WEB-003 | |
| REQ-WEB-004 | 구분 선택 API는 사용 중 구분만 구분명 검색·페이징으로 반환한다 | 7.1 popup | TC-WEB-004 | |
| REQ-WEB-005 | **항목 선택 API를 결과보고(CPW_010204)와 공통으로 하나만 설계**한다: 사용여부 'Y' 서버 고정, srchTy(nm/up)·검색어·페이지 크기 기본 10, 응답에 upperRetiemId·upperRetiemCn·retiemId·retiemCn 포함 | 공유 현황, 메뉴별 분기 표 | TC-WEB-005 | |
| REQ-WEB-006 | 결과보고 등록화면 기본 항목용 "사용 중 2레벨 항목 전체 조회"를 페이징 없는 서비스 메서드로 제공하고, CpcaReportController의 CpcaRetiemService 직접 주입을 이 메서드 호출로 바꾼다 | 공유 현황, 7.1 Java 호출 | TC-WEB-006 | |
| REQ-WEB-007 | 엑셀 다운로드(4컬럼)를 제공한다 | 7.5 | TC-WEB-007 | |
| REQ-WEB-008 | 상속으로 생긴 미사용 URL(listAll, save, ajaxSave/Insert/Update/Delete/View/ListAll, updateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-008 | |
| REQ-WEB-009 | 선택 팝업 예외를 공통 오류 응답으로 처리한다 (choise/list.do 미처리 해소) | 7.4 | TC-WEB-009 | |
| REQ-SEC-001 | 등록·수정자 ID는 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | **메뉴별 권한 분리**: 관리 API(등록·수정·삭제·구분관리·엑셀)는 CPW_010207 권한, 항목 선택 API는 CPW_010204(및 CPW_010207) 권한으로 매핑하고 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 하위 항목이 있는 구분의 삭제를 서버에서 차단한다 (화면 버튼 숨김에만 의존하지 않음) | 8.1 ① | TC-SEC-003 | |
| REQ-SEC-004 | 항목 내용 출력 시 HTML 이스케이프 후 개행 변환한다 (React 기본 이스케이프 + white-space 처리) | 8.2 XSS | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경 API는 POST/PUT/DELETE로만 허용하고 세션 상태(@SessionAttributes)를 쓰지 않는다 | 7.3, 8.2 | TC-SEC-005 | |
| REQ-LOG-001 | 시스템 접속 로그(SysLog)를 TO-BE API에도 같은 처리코드로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — list SQL**: list는 관리 목록(CPW_010207)·엑셀·선택 팝업·ajax 재조회·결과보고 등록 기본 항목(Java, CPW_010204) 5곳이 공용. 관리 화면 요구로 조건·정렬·페이징을 바꾸면 결과보고 기본 항목 목록과 선택 결과가 함께 바뀜(예: 관리 목록에 DEL/USE 고정 조건 추가 시 결과보고 기본 항목 누락) | 상 | 중 | 용도별 쿼리/메서드 분리(관리 목록 / 선택 목록 / 활성 전체), 각각 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 선택 팝업 계약**: 팝업 반환 필드(upperRetiemId, upperRetiemCn, retiemId, retiemCn)와 opener 콜백(fn_setRetiemChoise)을 결과보고 화면이 소비. 필드명을 바꾸면 결과보고 행 추가가 깨짐 | 상 | 중 | 공통 응답 DTO 고정, 두 메뉴 동시 전환·검증 | |
| RSK-003 | **공유로 인한 변경 영향 — 마스터 구조**: 결과보고 저장(insertRetiem)이 TB_CPCA_RETIEM을 UPPER_RETIEM_ID 기준 CONNECT BY로 복사. 레벨 구조(1·2단계)나 상위 참조 방식을 바꾸거나 구분을 물리 삭제하면 결과보고 스냅샷에 구분 행이 빠짐(보고서 화면은 구분 rowspan 표시) | 상 | 중 | 스키마·레벨 구조 변경 금지, 구분 삭제 서버 차단(REQ-SEC-003) | |
| RSK-004 | **공유로 인한 변경 영향 — 세션 VO**: @SessionAttributes(CpcaRetiemVO) 때문에 같은 세션에서 결과보고 선택 팝업(choise/list.do)을 열면 보고서항목 관리 화면의 검색조건이 초기화되고, 등록 화면에서 구분 팝업을 열면 세션 VO가 바뀐 상태에서 update.do가 바인딩됨 (확인 필요) | 중 | 중 | TO-BE는 무상태 API. 비교 테스트 시 새 세션 사용 | |
| RSK-005 | **공유로 인한 변경 영향 — 메시지 키**: cpw.ca.retiem.* 라벨을 결과보고 화면도 사용 → 키 정리 시 다른 화면 라벨 누락 | 하 | 중 | 키 유지 | |
| RSK-006 | **공유로 인한 변경 영향 — 미사용 처리**: 관리 화면에서 항목을 미사용(N)으로 바꾸면 결과보고 기본 항목·선택 팝업에서 즉시 사라짐. 이미 작성 중인(임시저장) 보고서는 스냅샷이므로 영향 없음 | 중 | 상 | 업무 규칙으로 명시, 테스트 시나리오 포함 | |
| RSK-007 | 하위 있는 구분 물리 삭제로 2레벨 항목 고아 데이터 발생 (서버 검사 없음) | 중 | 하 | REQ-SEC-003, 이관 전 고아 데이터 점검 SQL | |
| RSK-008 | MAX+1 채번 동시 실행 시 PK 중복 | 하 | 하 | REQ-DAT-002 | |
| RSK-009 | 미등록 URL(ajaxDelete.do, ajaxInsert.do 등) 권한 우회 | 중 | 중 | REQ-SEC-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 하위 항목이 사용 중인 구분을 미사용 처리할 수 있는지(현재 화면만 막음) | 8.1 ② | 업무 담당 | | 미결 | |
| 3 | 결과보고 등록 시 "사용 중 항목 전체"를 기본으로 채우는 동작을 TO-BE에서도 유지할지 | 공유 현황 | 업무 담당 | | 미결 | CpcaReportController.java:L51-53 |
| 4 | egov-security에서 TB_COSY_RSC 미등록 URL의 기본 접근 정책 | 8.1 | 개발팀 | | 미결 | |
| 5 | 선택 팝업 첫 화면 페이지 크기(CommonVO 기본 pageUnit)와 ajax 10건 불일치를 TO-BE에서 10으로 통일할지 | 메뉴별 분기 | 업무 담당 | | 미결 | |
| 6 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpcaRetiemController extends GenericController | CpcaReportItemRestController (/api/cpca/report-items, /report-item-groups, /selectable) |
| CpcaRetiemServiceImpl extends GenericServiceImpl | ReportItemService (@Service, @Transactional) + findActiveItems() |
| CpcaRetiemMapper (egov @Mapper) | MyBatis @Mapper |
| CpcaRetiemVO (검색·편집유형·세션사용자 혼재) | 검색 DTO / 항목 요청 DTO / 구분 일괄저장 DTO(op) / 응답 DTO / 선택 응답 DTO |
| @CommandArray ArrayList<CpcaRetiemVO> | @RequestBody List<GroupSaveRequest> |
| Tiles 뷰, 팝업 opener 콜백 | React 화면 + 구분 선택 모달 + 항목 선택 모달(결과보고 공통) |
| validator/cpca/retiem/CpcaRetiem.xml | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovMap, EgovUserDetailsHelper(간접), @CommandArray
- [x] import javax.servlet (Controller L8-9, Service L6, ServiceImpl L6)
- [x] `${` 검색: Mapper XML 0건
- [x] Oracle 종속: `||`, NVL, TO_NUMBER/SUBSTR 채번, TO_CHAR, SYSDATE (연관: CpcaReportMapper CONNECT BY)
- [x] 뷰 반환: list/view/regist(modify)/mngRegist/popupList/choiseList
- [x] 배치: 0건
- [x] 다른 패키지에서의 직접 참조: CpcaReportController (Service, VO)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 보고서항목 DTO·Mapper 이관 (용도별 조회 분리, 채번 방식 결정)
2. ReportItemService 작성 (항목 CRUD, 구분 일괄 저장, 하위 존재 검사, 활성 항목 전체 조회)
3. REST Controller (관리 API + 구분 선택 + 항목 선택 공통 API) 작성
4. 결과보고(CpcaReport) 서비스가 새 서비스 메서드를 쓰도록 변경
5. CPW_010207 관리 화면과 CPW_010204 결과보고(기본 항목·선택 모달·스냅샷 저장) 동시 회귀 테스트
