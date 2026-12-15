# CpmlRegist 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.52. `CpmlRegistController`(`/cpml/regist/*`)는 매뉴얼 관리 메뉴 2개에서 쓰입니다. CPS_070401은 이 Controller로 들어오는 진입 화면이고, CPM_070402(매뉴얼 현황)는 CpmlSttusController로 들어온 뒤 **이력 상세 팝업 `/cpml/regist/popupView.do`를 호출**하고, **CpmlRegistService를 서비스 수준에서 직접 호출**하며, **CpmlSttusVO가 CpmlRegistVO를 상속**합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_070401 | 준법활동 관리 > 매뉴얼 관리 > 매뉴얼 등록 및 조회 | 현업 CPS (MENU_TY_CD_ID=COM_005_003) | 진입 + 팝업 | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, popupView.do | blueit/cpms/WebContent/WEB-INF/jsp/cpml/regist/CpmlRegistList.jsp:L46, L56, L108, L115 / CpmlRegistView.jsp:L103-106, L123, L133 / CpmlRegistRegist.jsp:L87, L132 / CpmlRegistPopupView.jsp:L110 |
| CPM_070402 | 준법활동 관리 > 매뉴얼 관리 > 매뉴얼 현황 | 기타: 경영기획 CPM (ROLE_STOPRT 미부여) | 팝업 호출 + 서비스 직접 호출 + VO 상속 | /cpml/regist/popupView.do | blueit/cpms/WebContent/WEB-INF/jsp/cpml/sttus/CpmlSttusView.jsp:L115 / 서비스: blueit/cpms/src/main/java/com/tyli/cpms/cpml/sttus/CpmlSttusController.java:L41, L46-50 / VO: blueit/cpms/src/main/java/com/tyli/cpms/cpml/sttus/CpmlSttusVO.java:L5 |

- **메뉴ID 접두어 의미** (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L3): `CPS_`=준법 현업, `CPM_`=경영 현업. CPM_070402는 메뉴 트리상 `CPS_070400 매뉴얼 관리` 아래(INSERT_CPSOL_MENU.sql:L278-280)이지만 메뉴-자원 주석이 "매뉴얼 현황 (경영기획)"이고(INSERT_CPSOL_MENU.sql:L1590, L3021), 권한 데이터상 `CPM_%`는 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_MNGMT에만 부여됨(INSERT_CPSOL_MENU.sql:L3112-3127). 기본 데이터에서 ROLE_MNGMT·ROLE_CNFIT은 주석 처리(blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L22-27).
- **결재 연동 등록**: 결재종류 CPW_00113 "업무매뉴얼등록" → STTUS_CLASS_NM=`CpmlRegistServiceImpl`, STTUS_METHOD_NM=`sanctnAfterCall`, 연결 자원 CPS_070401_03(`/cpml/regist/view.do`). 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L42
- **업무 흐름상 공유**: CPS_070401에서 매뉴얼 제정·개정·폐기 등록 + 결재 → 결재 완료 시 이 프로그램이 상태를 COM_021_005(완료)로 바꾸고 STTUS_INQIRE_AT을 해당 이력만 'Y'로 갱신 → CPM_070402(매뉴얼 현황)에 노출. 사규(CpcmRegist)와 달리 **경영기획 검토 단계가 없음**. 출처: blueit/cpms/src/main/java/com/tyli/cpms/cpml/regist/CpmlRegistServiceImpl.java:L85-125, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpml/regist/CpmlRegistMapper.xml:L306-317

### 메뉴별 동작 분기

| 분기 조건 | 사용 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|
| `typeCd` (E/R/D) | CPS_070401 | regist.do: E → SE_CD_ID=CPW_112_001(제정). modify.do: R → CPW_112_002(개정), D → CPW_112_003(폐기) + unityId·sanctnId 초기화 (새 이력 화면) | CpmlRegistController.java:L41-56, L58-84 |
| `srchTyCd` (R/D) | CPS_070401 | insert.do에서 R/D이면 estbshInsert(이전 이력 닫고 새 이력), 그 외 신규 제정 | CpmlRegistServiceImpl.java:L38-50, CpmlRegistRegist.jsp:L97-102 |
| 담당부서 | CPS_070401 | 신규 등록 시 로그인 사용자 부서(화면 hidden), 수정 시 기존 담당부서 유지 | CpmlRegistRegist.jsp:L44-51 |
| 상태 COM_021_005 + 담당부서=본인 부서 | CPS_070401 | 상세 화면 개정·폐기 버튼 노출 (화면 판정만) | CpmlRegistView.jsp:L108 |
| 호출 메뉴 | CPS_070401 / CPM_070402 | popupView는 메뉴 구분 없이 같은 결과(이력목록·관련문서). 목록은 **부서 필터 없이 전체 매뉴얼**을 보여줌 (사규등록과 다름) | CpmlRegistController.java:L86-94, CpmlRegistMapper.xml:L36 |

### CpcmRegist와의 비교 (복제 여부와 차이)

CpmlRegist는 CpcmRegist(사규 등록)를 복제해 매뉴얼용으로 줄인 것으로 판단합니다. 근거: Controller의 regist/modify/popupView/exceldown/DISALLOWED_FIELDS 구조와 코드가 줄 단위로 같고(CpmlRegistController.java:L41-94 ↔ CpcmRegistController.java:L81-134), ServiceImpl의 insert(R/D 분기, 주석 "이후 등록인 개정및 폐기일 경우" 포함)·update·comSave·sanctnAfterCall이 같으며(CpmlRegistServiceImpl.java:L35-125 ↔ CpcmRegistServiceImpl.java:L60-182), VO에 사규 전용 주석 "검색팝업조건 1: 규정 2: 세칙, 규칙"과 쓰지 않는 `srchTyCdId`가 그대로 남아 있음(CpmlRegistVO.java:L31, L35). 등록 화면 삭제 버튼 URL 오타(`/cpml/reqest/delete.do`)도 같은 형태로 복제됨(CpmlRegistRegist.jsp:L90 ↔ CpcmRegistRegist.jsp:L199).

| 항목 | CpcmRegist (사규) | CpmlRegist (매뉴얼) | 출처 |
|---|---|---|---|
| 테이블 | TB_CPCM_CMNL + MAPNG(사규-사규) + LRG_MAPNG(법규) + DOC_MAPNG(문서) | TB_CPML_MNL + DOC_MAPNG(문서)만 | CpmlRegistMapper.xml:L28, L278 |
| ID 채번 | 'CMN_'+MAX+1 | 'MNL_'+MAX+1 | CpmlRegistMapper.xml:L96-98 |
| 부서 컬럼 | MNGT_DEPT_ID(주관부서) | CHRG_DEPT_ID(담당부서) | CpmlRegistMapper.xml:L12-14 |
| 분류 속성 | 유형 TY_CD_ID, 분류 CL_CD_ID, 공개여부 OTHBC_AT, 승인정보 CONFM_* | 없음 (구분 SE_CD_ID만) | CpmlRegistVO.java:L9-25 |
| 목록 범위 | 로그인 부서 주관 사규만 (`MNGT_DEPT_ID=#{sdeptId}`) | 전체 매뉴얼 (부서 필터 없음) | CpmlRegistMapper.xml:L36-55 |
| 업무 권한 판정(authAt) | authView SQL로 버튼 표시 제어 | 없음 — 현업 누구나 등록 버튼 표시 | CpmlRegistList.jsp:L55, CpmlRegistView.jsp:L104 |
| 관련사규 선택 팝업 | popup/list.do, popup/search.do | 없음 | - |
| 상태 코드 그룹 | COM_023 (작성·회수·진행·반려·승인요청·승인반려·완료) | COM_021 (작성·회수·진행·반려·완료) | blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L185-189, L201-207 |
| 결재 완료 후 | COM_023_005(승인요청) + EXMNT 초기화 → 경영기획 검토(CpcmExmnt)에서 STTUS_INQIRE_AT 갱신 | COM_021_005(완료) + 이 프로그램이 직접 updateSttusInqireAt | CpmlRegistServiceImpl.java:L113-119 |
| 결재종류 | CPW_00112 | CPW_00113 | INSERT_CPSOL_BASIS.sql:L39, L42 |
| histList 조건 | COM_023_007(완료) | COM_021_005(완료) + 수정자명(UPD_USER_NM) | CpmlRegistMapper.xml:L254-266 |
| 타 프로그램 의존 | CpcmExmnt·CpcmSttus·CpcmInqire(서비스·Mapper) | CpmlSttus(서비스·VO 상속) | - |

TO-BE 판단: 두 프로그램은 "이력형 문서(제정·개정·폐기) + 결재 완료 콜백" 골격이 같으므로 공통 컴포넌트(이력 관리·결재 연동)로 묶고 사규 전용 기능(관련사규·법규·authAt·검토 단계)만 확장하는 설계를 권장합니다(미결 사항).

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 표 안에서 반복되면 파일명만 씀 |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 |
| 난이도 | 상 · 중 · 하 |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpmlRegistController (사용 메뉴 2개) / 프로그램: CpmlRegist (CpmlRegistController, CpmlRegistService, CpmlRegistServiceImpl, CpmlRegistMapper, CpmlRegistVO, CpmlRegistMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(List, View, Regist, PopupView) + CpmlSttusView 팝업 호출은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpmlRegistController(128줄), CpmlRegistService(16줄), CpmlRegistServiceImpl(127줄), CpmlRegistMapper(24줄), CpmlRegistVO(278줄), CpmlRegistMapper.xml(326줄, SQL 12개 + selectKey 1개), validator/cpml/regist/CpmlRegist.xml |
| 제외 범위 | CpmlSttus(매뉴얼 현황)는 별개 프로그램 — 의존 관계만 기록. GenericController/GenericServiceImpl, 결재, 첨부파일은 공통 문서 소관 |
| 전환 원칙 | 매뉴얼 이력 관리·결재 콜백 로직 유지, eGov 의존 제거, 이력 상세 조회는 2개 메뉴 공통 API |
| 전제 조건 | DB 스키마(TB_CPML_MNL, TB_CPML_MNL_DOC_MAPNG)·상태 코드(COM_021, CPW_112) 변경 없음 |
| 제약 사항 | CpmlSttusVO가 CpmlRegistVO를 상속하고 CpmlSttusController가 histList/docList를 호출하므로 VO 필드·서비스 반환 형식 변경 시 함께 수정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 공통 정의와 같음 |
| 매뉴얼(MNL) | 업무 매뉴얼. 구분 SE_CD_ID: 제정(CPW_112_001)·개정(002)·폐기(003) |
| 이력(HIST_BGNDT/HIST_ENDDT) | 매뉴얼 버전. 현재 이력은 HIST_ENDDT='99991231235959' |
| 현황조회여부(STTUS_INQIRE_AT) | 결재 완료된 최신 이력 표시. 결재 완료 시 해당 MNL_ID의 모든 이력 'N' 후 해당 이력만 'Y' |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | CpmlRegistController.java:L6-7, CpmlRegistServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | POI XSSF (ExcelUtil) | POI 최신 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, WAS 세션 60분 (공통 기준선) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpmlRegistVO.class)` (CpmlRegistController.java:L26) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpml.regist | 매뉴얼 등록 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cpml/regist/ |
| com.tyli.cpms.cpml.sttus | 매뉴얼 현황 (별개 프로그램) | - | CpmlRegistService·CpmlRegistVO 의존 |
| sqlmap/mappers/oracle/cpml/regist | MyBatis XML | 1 | CpmlRegistMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 573줄 | Controller 128, Service 16, ServiceImpl 127, Mapper 24, VO 278 |
| Controller 수 / URL 수 | 1 / 오버라이드 3개(regist, modify, exceldown) + 추가 1개(popupView) + 상속 URL 28개 | 화면 실사용 URL 10개 |
| SQL Mapper XML / SQL 문 수 | 1 / 12 (select 4, insert 3, update 3, delete 2) + selectKey 1, PL/SQL 블록 3개(estbshInsert, delete, updateSttusInqireAt) | |
| JSP 수 | 4 + 타 메뉴 호출 1 | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpmlRegistController.java:L21-22 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpmlRegistMapper.java:L8-9 |
| 3 | mybatis-paginator | 미확인 | 페이징 (상속 list) | 자체 페이징 | - | 대체 | GenericController.java:L154 |
| 4 | org.apache.poi | 미확인 | 엑셀 | POI 최신 | 최신 GA | 변경 | ExcelUtil.java:L52-56 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpml/regist/CpmlRegist.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | 직접 페이징 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 직접 import 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | UTF-8, XSS 치환 (매뉴얼명·내용) | Boot 기본 / React 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice, *Impl.* | 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | sqlRolesAndUrl | URL 권한 | SecurityFilterChain | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-134 |
| dispatcher-servlet.xml | Tiles, jsonView, CustomInterceptor | 뷰·인증체크 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cpml.histinfo | 매뉴얼이력 | popupView 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L2347 |
| message-common.properties | cpw.cpml.regist | 매뉴얼등록 | 엑셀 파일·시트·제목 | messages.properties | message-common.properties:L2348 |
| (propertiesService) | sanctnLogicAt | 확인 필요 | 결재 진행/완료 문서 저장 차단 | application.yml | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L115 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpmlRegistVO, CpmlRegistService> | 상속 | CpmlRegistController.java:L27 | 상속 URL 28개 + regist/modify/exceldown/addViewReference 오버라이드 | 상속 제거, 실사용 API만 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpmlRegistServiceImpl.java:L18 | super.insert/update/delete가 첨부·결재 호출 | 조합으로 대체 | 중 |
| GenericMapper + egov @Mapper | 상속 | CpmlRegistMapper.java:L11-12 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 반환·파라미터 | CpmlRegistService.java:L12-14, CpmlRegistServiceImpl.java:L73 | histList/docList, docInsert, sanctnAfterCall 파라미터 | DTO (CpmlSttus 함께 수정) | 중 |
| EgovMessageSource | 주입(부모) | CpmlRegistController.java:L92, L101-114 | 팝업 제목, 엑셀 라벨 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpmlRegistController.java:L78-82, CpmlRegistServiceImpl.java:L120-124 | 예외 삼킴/재포장 | 업무 예외 | 하 |
| EgovUserDetailsHelper | 간접 | CommonVO.suserId (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126) | 등록자 ID | SecurityContextHolder | 중 |
| ComDefaultBeanValidator | 부모 | GenericController.java:L997-1012 | 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y | 결재선(CPW_00113) 저장·상신, 완료 콜백 | 결재 모듈 TO-BE 연계 | CpmlRegistRegist.jsp:L18-21, CpmlRegistView.jsp:L13-14 |
| 첨부파일 | com.tyli.cpms.cocm.file | Y | fileUpload.do / fileList.do import | 공통 파일 API | CpmlRegistRegist.jsp:L77, CpmlRegistView.jsp:L58 |
| 공통코드 | ct:comm | Y | 검색조건 | 공통코드 API | CpmlRegistList.jsp |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ①②③ | 미결 (공통) | |
| CpcmRegist와 공통화 | 이력형 문서 공통 컴포넌트 / 개별 유지 | 미결 | 위 비교표 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/DBCP | 공통 기준선 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpml/regist/CpmlRegistMapper.xml | MyBatis | CpmlRegistMapper | 12 (+selectKey 1) | PL/SQL BEGIN..END, NVL, SYSDATE, TO_CHAR/TO_DATE, `\|\|`, MAX+1 채번 | PL/SQL 블록 분리, EgovMap→DTO | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpml/regist/CpmlRegistMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (사용 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPML_MNL, TB_COSY_CODE×2, TB_COSY_PSN_DEPT_HIST | list.do/search.do, exceldown.do — CPS_070401 | TO_CHAR(TO_DATE()), `'%'\|\|UPPER()\|\|'%'`, REPLACE | 없음 | 현재 이력만, 부서 필터 없음 | L6-57 |
| view | select (CpmlRegistVO) | TB_CPML_MNL 외 | view.do, modify.do, popupView.do — 2개 메뉴 | TO_CHAR | 없음 | | L60-92 |
| insert (selectKey) | selectKey BEFORE | TB_CPML_MNL | insert.do(제정) | `'MNL_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(MNL_ID,5))),0)+1)` | 없음 | 동시성 위험 | L96-98 |
| insert | insert | TB_CPML_MNL | insert.do(제정, super.insert) | SYSDATE, REPLACE | 없음 | STTUS_INQIRE_AT='N' | L95-138 |
| estbshInsert | insert (PL/SQL: UPDATE 1 + INSERT 1) | TB_CPML_MNL | insert.do(개정·폐기) | BEGIN..END;, MAX 서브쿼리 | 없음 | 직전 이력 즉시 닫음 | L141-190 |
| update | update | TB_CPML_MNL | update.do | SYSDATE | 없음 | | L193-209 |
| delete | delete (PL/SQL: DELETE 2 + UPDATE 1) | TB_CPML_MNL_DOC_MAPNG, TB_CPML_MNL | delete.do | BEGIN..END;, MAX 서브쿼리 | 없음 | 남은 최신 이력을 현재 이력으로 복원 | L212-229 |
| histList | select (EgovMap) | TB_CPML_MNL, 코드, 부서, TB_COSY_PSN_USER | addViewReference — 2개 메뉴 (CpmlSttus는 서비스 직접 호출) | TO_CHAR | 없음 | 완료(COM_021_005) 이력만 | L232-268 |
| docList | select (EgovMap) | TB_CPML_MNL_DOC_MAPNG, TB_COCM_GWDOC | addViewReference — 2개 메뉴 | - | 없음 | 화면 미사용(아래) | L271-283 |
| subDelete | delete | TB_CPML_MNL_DOC_MAPNG | comSave | - | 없음 | | L286-290 |
| docInsert | insert | TB_CPML_MNL_DOC_MAPNG | comSave | - | 없음 | | L293-303 |
| updateSttusInqireAt | update (PL/SQL: UPDATE 2) | TB_CPML_MNL | sanctnAfterCall(완료 시) | BEGIN..END; | 없음 | 같은 MNL_ID 전체 'N' → 해당 이력 'Y' | L306-317 |
| updateSttus | update | TB_CPML_MNL | sanctnAfterCall, 상속 updateSttus.do/ajaxUpdateSttus.do | - | 없음 | | L320-325 |

- GenericMapper에 있으나 XML에 없는 id: `save`, `duplchk` → save.do/ajaxSave.do/ajaxDuplChk.do 호출 시 실패.
- **SQL Injection 위험 (`${}`)**: 0건 (전수 검색).
- **관련문서 기능 화면 미구현**: docList를 모델에 담고 comSave가 docIdArr를 저장하지만 cpml 하위 JSP에 `docList`·`docIdArr` 사용이 없음(전수 검색 0건). 수정할 때마다 subDelete만 실행됨. 출처: CpmlRegistController.java:L37, CpmlRegistServiceImpl.java:L65-81

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | tx:advice `*` rollback-for=Exception / GenericServiceImpl @Transactional | insert(파일→결재ID→insert/estbshInsert→결재 저장→comSave), update, delete, sanctnAfterCall | @Transactional | 1인 결재 완료 시 같은 트랜잭션에서 sanctnAfterCall → updateSttus + updateSttusInqireAt (SanctnServiceImpl.java:L198-201) |
| 파일-DB 불일치 | 디스크 파일 잔존 가능 | | 보상 처리 | GenericServiceImpl.java:L110-120 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 매뉴얼 ID (MNL_ID) | selectKey 'MNL_'+MAX+1 | TB_CPML_MNL | 시퀀스 또는 채번 테이블, 형식 유지 (CpmlRegistMapper.xml:L96-98) |
| 이력 시작일시 | DateUtil.getNow("yyyyMMddHHmmss") | TB_CPML_MNL | 형식 유지 (CpmlRegistServiceImpl.java:L37) |
| 결재 ID / UNITY_ID | EgovIdGnrService (결재·파일 모듈) | 확인 필요 | 공통 모듈 결정 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpml/regist/*")` (CpmlRegistController.java:L25). "권한 등록"은 TB_COSY_RSC 등록 여부(INSERT_CPSOL_MENU.sql:L1580-1588).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpml/regist/list.do | GET/POST | String (뷰) | CpmlRegistList | 메뉴 진입, Regist.jsp:L87 (CPS_070401) | CPS_070401_01 | GET /api/cpml/manuals | 변경 | GenericController.java:L143-164 |
| 상속 search | /cpml/regist/search.do | GET/POST | String (뷰) | 동일 | List.jsp:L46, View.jsp:L103 | CPS_070401_02 | 위와 동일 | 변경 | 동일 |
| 상속 view | /cpml/regist/view.do | GET/POST | String (뷰) | CpmlRegistView (histList, docList) | List.jsp:L115, 저장 후 redirect | CPS_070401_03 | GET /api/cpml/manuals/{mnlId}/histories/{histBgndt} | 변경 | GenericController.java:L203-218, CpmlRegistController.java:L33-39 |
| 오버라이드 regist | /cpml/regist/regist.do | GET/POST | String (뷰) | CpmlRegistRegist (typeCd=E) | List.jsp:L108 | CPS_070401_04 | 제거 | 제거 | CpmlRegistController.java:L41-56 |
| 오버라이드 modify | /cpml/regist/modify.do | GET/POST | String (뷰) | CpmlRegistRegist (typeCd R/D) | View.jsp:L105, L133 | CPS_070401_05 | 상세 API 재사용 | 제거 | CpmlRegistController.java:L58-84 |
| 상속 insert (ServiceImpl 오버라이드) | /cpml/regist/insert.do | POST | RedirectView | redirect view.do | Regist.jsp:L132 | CPS_070401_06 | POST /api/cpml/manuals (제정) / POST /api/cpml/manuals/{mnlId}/histories (개정·폐기) | 변경 | CpmlRegistServiceImpl.java:L34-54 |
| 상속 update (ServiceImpl 오버라이드) | /cpml/regist/update.do | POST | RedirectView | redirect view.do | Regist.jsp:L132 | CPS_070401_07 | PUT /api/cpml/manuals/{mnlId}/histories/{histBgndt} | 변경 | CpmlRegistServiceImpl.java:L56-62 |
| 상속 delete | /cpml/regist/delete.do | POST | RedirectView | redirect list.do | View.jsp:L106 | CPS_070401_08 | DELETE /api/cpml/manuals/{mnlId}/histories/{histBgndt} | 변경 | GenericController.java:L407-424 |
| 오버라이드 exceldown | /cpml/regist/exceldown.do | GET/POST | void (엑셀) | XLSX 7개 컬럼 | List.jsp:L56 | CPS_070401_09 | GET /api/cpml/manuals/excel | 변경 | CpmlRegistController.java:L96-120 |
| 추가 popupView | /cpml/regist/popupView.do | GET/POST | String (뷰) | tilespopup/cpml/regist/CpmlRegistPopupView | **CPS_070401**(View.jsp:L123, PopupView.jsp:L110) / **CPM_070402**(CpmlSttusView.jsp:L115) | **미등록** | GET /api/cpml/manuals/{mnlId}/histories/{histBgndt} (2개 메뉴 공통) | 변경 | CpmlRegistController.java:L86-94 |

- **결함**: 등록 화면 삭제 버튼 `goDelete('/cpml/reqest/delete.do')` 오타 → 404 (CpmlRegistRegist.jsp:L90). CpcmRegist와 같은 복제 결함.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (TB_COSY_RSC 미등록)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do | 전체 목록 | | 제거 |
| save.do, ajaxSave.do, ajaxDuplChk.do | save/duplchk | XML id 없음 → 실패 | 제거 |
| updateSttus.do, **ajaxUpdateSttus.do** | 상태 변경 | 동작함. sttusCdId 임의 변경 가능(결재 우회). 단 STTUS_INQIRE_AT은 바뀌지 않아 현황 노출에는 영향 제한(확인 필요) | 제거, 즉시 차단 권장 |
| ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | 동작함 | 제거 |
| ajaxInsert.do, ajaxUpdate.do, **ajaxDelete.do** | JSON 저장/삭제 | 동작함, 권한 미등록 | 제거, 즉시 차단 권장 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpml/regist/{동작}.do | /api/cpml/manuals/{mnlId}/histories/{histBgndt} |
| 메뉴 공통 API | popupView 공유 + CpmlSttus가 서비스 직접 호출 | 이력 상세 API 하나를 2개 메뉴가 공통 사용 |
| 요청 | @ModelAttribute VO + 결재 파라미터 | JSON DTO + approval 블록 |
| 응답 | Tiles / RedirectView | { code, message, data } |
| 기존 URL 호환 | | popupView.do 병행 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크(forward 후에도 return true), 메뉴ID 저장, 시스템로그 | *.do | Spring Security + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | suserId 등 모든 필드 바인딩 | 이 Controller | DTO 제한 | CpmlRegistController.java:L122-127 |
| @SessionAttributes | 세션 | 세션 VO 잔존값 | 이 Controller | 제거 | CpmlRegistController.java:L26 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Controller 예외 삼킴 | modify (CpmlRegistController.java:L78-82) | 예외 전파 |
| popupView try/catch 없음 | 오류 JSP로 이동 | 공통 처리 (CpmlRegistController.java:L87-93) |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist에 fileUpload.do import, 저장 시 fileService.comFile "S" | 공통 설정 (확인 필요) | 공통 파일 API (CpmlRegistRegist.jsp:L77, CpmlRegistServiceImpl.java:L40-41) |
| 첨부 조회 / 삭제 | View에 fileList.do / delete 시 comFile "D" | - | 공통 파일 API (CpmlRegistView.jsp:L58, GenericServiceImpl.java:L143) |
| 개정·폐기 시 첨부 | unityId=null로 새 묶음 | - | 규칙 유지 (CpmlRegistController.java:L74) |
| 엑셀 | ExcelUtil.excelDownload, 컬럼 7개(mnlNm, seCdNm, opertnDe, estbshDe, chrgDeptNm, sttusCdNm, mnlCn), 전체 건수 | 제한 없음 | POI 최신 + SXSSF (CpmlRegistController.java:L96-120) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / CSRF / 인증 | 공통 결정 |
| 세션 상태 | @SessionAttributes 제거, 개정·폐기 구분을 명시 파라미터로 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security + CustomInterceptor | Spring Security 7 | context-security.xml:L28-98 |
| URL 권한 (등록분) | CPS_070401_01~09 → 메뉴 CPS_070401 → 현업 권한 전체(ROLE_STOPRT 포함) | 메뉴 권한 기반 매핑 | INSERT_CPSOL_MENU.sql:L1580-1588, L3012-3020, L3116 |
| URL 권한 (미등록분) | popupView.do와 상속 ajax*·updateSttus.do 미등록 → 로그인만 확인되는 것으로 판단 (확인 필요) | 공유 API는 2개 메뉴 권한 매핑, 미사용 URL 미생성 | context-security.xml:L106-134 |
| 업무 권한 | 없음. 모든 현업 사용자가 제정 등록 가능, 상세 수정·삭제 버튼은 calBtn(항상 true)만 확인 | 담당부서 기준 수정·삭제 권한 서버 검증 (요건 확인 필요) | CpmlRegistList.jsp:L55, CpmlRegistView.jsp:L104 |
| 데이터 권한 | 목록 부서 필터 없음. view/update/delete는 키만으로 처리 — 다른 부서 매뉴얼도 수정·삭제 가능. 개정·폐기 버튼만 화면에서 담당부서=본인부서 판정 | 서버에서 담당부서 검증 | CpmlRegistView.jsp:L108, CpmlRegistMapper.xml:L207-208 |
| 세션 사용자 | suserId 요청 바인딩 가능 (DISALLOWED_FIELDS 빈 배열) | 서버 주입 | CommonVO.java:L126, CpmlRegistController.java:L122-127 |
| 담당부서·상태값 | chrgDeptId·sttusCdId를 화면 hidden으로 보내 서버가 그대로 저장 → 다른 부서로 등록 가능 | 서버에서 결정 | CpmlRegistRegist.jsp:L11, L44-51, L89 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 권한 미등록 상속 URL 차단 (7.1 B)
- [ ] 다른 부서 매뉴얼 수정·삭제 (8.1)
- [ ] suserId·chrgDeptId·sttusCdId 요청 값 신뢰 (8.1)
- [ ] CSRF: GET/POST 모두 상태 변경 허용
- [ ] 오류 메시지에 예외 문구 노출 (GenericController.java:L971-982)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpml/regist에 배치·스케줄러 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpml/regist/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn | 송신·콜백 | 사내 모듈 (리플렉션) | 등록·수정: getSanctnId(sanctnVriablNm로 VO sanctnId 리플렉션 채번) → insert/estbshInsert → comSanctn "S"(제목 mnlNm, 결재종류 CPW_00113). 삭제: comSanctn "D". 콜백: CPW_00113 → CpmlRegistServiceImpl.sanctnAfterCall → COM_011_00n을 COM_021_00n으로 매핑, 완료(COM_021_005)면 updateSttusInqireAt | 이벤트 | 결재 완료 이벤트 핸들러로 교체 | CpmlRegistServiceImpl.java:L35-54, L85-125, SanctnServiceImpl.java:L73-202, INSERT_CPSOL_BASIS.sql:L42 |
| 그룹웨어 문서 | TB_COCM_GWDOC | 조회 | DB 조인 | docList | 실시간 | 기능 유지 여부 확인 | CpmlRegistMapper.xml:L271-283 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog (selectedMenuId 기준) | 감사 로그에 호출 메뉴ID 기록 |
| 개인정보 접속기록 | 해당 없음 | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 동시 등록 시 MNL_ID 중복 없음 | 0건 | 동시성 테스트 |
| NF-002 | 호환 | 2개 메뉴의 이력 팝업 결과 동일 | AS-IS 일치 | 화면 비교 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 제정/개정/폐기 분기, 삭제 후 이력 복원, sanctnAfterCall(완료 시 STTUS_INQIRE_AT) | 분기 100% |
| API 비교 | list/view/popupView AS-IS 비교 | 일치 |
| SQL 결과 비교 | 12개 SQL | 100% 일치 |
| 메뉴 회귀 | CPM_070402 매뉴얼 현황 상세의 이력·팝업 | 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpmlRegistController의 GenericController 상속을 제거하고 실사용 기능(목록·상세·제정·개정·폐기·수정·삭제·엑셀·이력 팝업)만 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpmlRegistServiceImpl의 GenericServiceImpl 상속을 제거하고 첨부·결재는 공통 서비스 조합으로 호출한다 | 5.1, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 반환(histList/docList)을 DTO로 바꾸고 CpmlSttusController·CpmlSttusVO(상속)를 함께 수정한다 | 5.1, 1.3 | TC-EGV-003 | |
| REQ-DAT-001 | CpmlRegistMapper.xml SQL 12개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | PL/SQL 블록(estbshInsert, delete, updateSttusInqireAt)을 트랜잭션 내 개별 SQL로 분리한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 개정·폐기 등록 시 직전 이력을 닫고, 이력 삭제 시 남은 최신 이력을 현재 이력으로 복원한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | MNL_ID 채번을 동시성 보장 방식으로 바꾸고 'MNL_n' 형식을 유지한다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | 결재 완료 콜백은 COM_011_00n→COM_021_00n 매핑 후, 완료 시 같은 매뉴얼의 현황조회여부를 해당 이력만 Y로 갱신한다 | 6.2, 10 | TC-DAT-005 | |
| REQ-WEB-001 | 매뉴얼 목록 API는 검색조건(srchTy nm/cn/dpt, 구분, 상태, 제정일 기간)과 페이징을 제공한다 (부서 필터 없음 유지 여부 확인) | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 매뉴얼 이력 상세 API 하나를 CPS_070401·CPM_070402가 공통으로 쓰도록 설계한다 | 공유 현황, 7.1 popupView | TC-WEB-002 | |
| REQ-WEB-003 | 제정 / 개정·폐기 이력 등록 API를 구분하고 구분코드를 서버에서 설정한다 | 메뉴별 분기 | TC-WEB-003 | |
| REQ-WEB-004 | 엑셀 API는 목록 조건으로 7개 컬럼을 출력한다 | 7.5 | TC-WEB-004 | |
| REQ-WEB-005 | 검증 규칙(seCdId·chrgDeptId 필수, opertnDe·estbshDe 필수+날짜, mnlNm 필수+maxByte, mnlCn maxByte)을 Bean Validation으로 옮긴다 | validator/cpml/regist/CpmlRegist.xml:L8-37 | TC-WEB-005 | |
| REQ-WEB-006 | 상속 미사용 URL은 TO-BE에 만들지 않는다 | 7.1 (B) | TC-WEB-006 | |
| REQ-WEB-007 | 등록 화면 삭제 URL 오타(/cpml/reqest/delete.do)를 바로잡는다 | 7.1 결함 | TC-WEB-007 | |
| REQ-SEC-001 | 이력 상세 API 권한을 CPS_070401·CPM_070402 메뉴 권한별로 분리 매핑한다 (현재 popupView 미등록) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 수정·삭제·개정·폐기 API는 담당부서=로그인 부서를 서버에서 검증한다 (요건 확인) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | suserId·chrgDeptId·sttusCdId는 서버에서 설정한다 | 8.1 | TC-SEC-003 | |
| REQ-INT-001 | 결재 연동을 TO-BE 결재 모듈 인터페이스(CPW_00113, 완료 콜백)로 바꾼다 | 10 | TC-INT-001 | |
| REQ-INT-002 | CpcmRegist와 공통인 이력·결재 처리를 공통 컴포넌트로 설계할지 결정하고, 결정 시 두 프로그램에 같은 컴포넌트를 적용한다 | CpcmRegist와의 비교, 5.3 | TC-INT-002 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 ①** CpmlSttusVO가 CpmlRegistVO를 상속(CpmlSttusVO.java:L5). 매뉴얼 등록용으로 VO 필드·기본값·검증을 바꾸면 매뉴얼 현황(CPM_070402) 검색·바인딩이 같이 바뀜 | 중 | 중 | TO-BE에서 메뉴별 DTO 분리 | |
| RSK-002 | **공유로 인한 변경 영향 ②** histList(완료 COM_021_005 필터)·docList를 CpmlSttusController가 직접 호출(CpmlSttusController.java:L49-50). 등록 화면 요구로 조건을 바꾸면 현황 상세 이력이 바뀜 | 중 | 중 | 공유 조회 메서드는 별도 서비스로 분리, 2개 메뉴 회귀 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 ③** popupView 권한 미등록. TO-BE에서 CPS_070401 권한만 매핑하면 경영기획(CPM_070402) 사용자가 팝업을 못 엶 | 상 | 상 | 2개 메뉴 권한 모두 매핑 | |
| RSK-004 | **공유로 인한 변경 영향 ④** 결재 완료 시 STTUS_INQIRE_AT 갱신이 이 프로그램에만 있음. 매뉴얼 현황 목록은 `STTUS_INQIRE_AT = 'Y'`로 노출 대상을 판단함(blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpml/sttus/CpmlSttusMapper.xml:L42). 콜백 로직 변경 시 현황 노출이 깨짐 | 상 | 중 | 콜백 동작 회귀 테스트 | |
| RSK-005 | CpcmRegist와 복제 코드라 한쪽 결함 수정이 다른 쪽에 반영되지 않음 (예: 삭제 URL 오타 양쪽 존재) | 중 | 상 | 공통 컴포넌트화 또는 동시 수정 체크리스트 | |
| RSK-006 | 상속 ajaxDelete.do 등 권한 미등록 URL로 다른 부서 매뉴얼 삭제 가능 (AS-IS) | 상 | 중 | TO-BE 미생성, AS-IS 차단 검토 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 매뉴얼 등록 목록 부서 필터 없음이 의도인지 (사규는 부서 필터) | 7.1 | 업무 담당 | | 미결 | |
| 3 | 매뉴얼 수정·삭제 권한 기준 (담당부서/업무권한) | 8.1 | 업무 담당 | | 미결 | |
| 4 | 관련문서 기능 유지 여부 (화면 미구현) | 6.2 | 업무 담당 | | 미결 | |
| 5 | 미등록 URL에 대한 egov-security 기본 동작과 운영 DB 자원 데이터 | 8.1 | 운영팀 | | 미결 | |
| 6 | CpcmRegist와 공통 컴포넌트화 | 5.3 | 아키텍트 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpmlRegistController extends GenericController | CpmlManualController (@RestController, /api/cpml/manuals) |
| popupView.do (2개 메뉴 공유) | GET /api/cpml/manuals/{mnlId}/histories/{histBgndt} |
| CpmlRegistServiceImpl extends GenericServiceImpl | CpmlManualService (+ 이력형 문서 공통 컴포넌트 검토) |
| CpmlSttusVO extends CpmlRegistVO | 메뉴별 검색 DTO 분리 |
| PL/SQL 익명 블록 | 개별 SQL + @Transactional |
| sanctnAfterCall 리플렉션 콜백 | 결재 완료 이벤트 핸들러 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] EgovMap, EgovBizException, BaseException
- [x] import javax.servlet
- [x] `${` 0건
- [x] Oracle 종속: PL/SQL 블록, NVL, SYSDATE, TO_CHAR/TO_DATE, `||`
- [x] 배치 0건 / 결재 연동 있음 / 메일 없음
- [x] CpcmRegist 복제 여부 확인 (복제로 판단, 차이 정리)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 매뉴얼 DTO·Mapper 이관 (PL/SQL 분리, 채번 변경)
2. (공통화 결정 시) CpcmRegist와 공통 이력·결재 컴포넌트 작성
3. 등록 서비스·REST Controller 작성, CpmlSttus 의존 수정
4. 2개 메뉴 권한 매핑, 회귀·비교 테스트
