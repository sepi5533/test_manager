# CpcmRegist 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.14. `CpcmRegistController`(`/cpcm/regist/*`)는 사규 관리 메뉴 4개에서 쓰입니다. 1개 메뉴(CPS_070301)는 이 Controller로 들어오는 진입 화면이고, 나머지 3개 메뉴는 각자의 Controller로 들어온 뒤 **이력 상세 팝업(`/cpcm/regist/popupView.do`)을 호출**하거나 **CpcmRegistService·CpcmRegistMapper를 서비스/Mapper 수준에서 직접 호출**합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_070301 | 준법활동 관리 > 사규 관리 > 사규등록 | 현업 CPS (MENU_TY_CD_ID=COM_005_003 현업부서) | 진입 + 팝업 | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, popupView.do, popup/list.do, popup/search.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcm/regist/CpcmRegistList.jsp:L53, L66, L126, L133 / CpcmRegistView.jsp:L196-199, L216, L233 / CpcmRegistRegist.jsp:L196, L247, L263, L389 / CpcmRegistPopupList.jsp:L22 / CpcmRegistPopupView.jsp:L191 |
| CPM_070302 | 준법활동 관리 > 사규 관리 > 사규검토 | 기타: 경영기획 CPM (MENU_TY_CD_ID=COM_005_003, ROLE_MANAGE·ROLE_MNGMT 등만 접근) | 팝업 호출 + 서비스·Mapper 직접 호출 | /cpcm/regist/popupView.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcm/exmnt/CpcmExmntView.jsp:L213 / 서비스: blueit/cpms/src/main/java/com/tyli/cpms/cpcm/exmnt/CpcmExmntController.java:L41-48, Mapper: blueit/cpms/src/main/java/com/tyli/cpms/cpcm/exmnt/CpcmExmntServiceImpl.java:L35-39 |
| CPM_070303 | 준법활동 관리 > 사규 관리 > 사규현황 | 기타: 경영기획 CPM | 팝업 호출 + 서비스 직접 호출 | /cpcm/regist/popupView.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcm/sttus/CpcmSttusView.jsp:L192 / 서비스: blueit/cpms/src/main/java/com/tyli/cpms/cpcm/sttus/CpcmSttusController.java:L49-56 |
| CPS_070304 | 준법활동 관리 > 사규 관리 > 사규조회 | 현업 CPS | 팝업 호출 + 서비스 직접 호출 | /cpcm/regist/popupView.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcm/inqire/CpcmInqireView.jsp:L191 / 서비스: blueit/cpms/src/main/java/com/tyli/cpms/cpcm/inqire/CpcmInqireController.java:L41-48 |

- **메뉴ID 접두어 의미** (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L3): `CPW_`=준법 관리부서, `CPS_`=준법 현업, `CPM_`=경영 현업. 사규검토·사규현황은 메뉴 트리상 `CPS_070300 사규 관리` 아래에 있지만(INSERT_CPSOL_MENU.sql:L272-276) ID 접두어가 `CPM_`이고, 메뉴-자원 주석도 "사규검토(경영기획)", "사규현황(경영기획)"입니다(INSERT_CPSOL_MENU.sql:L2993, L3001). 권한 데이터에서 `CPM_%` 메뉴는 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_MNGMT에만 부여되고, 모든 직원이 가진 ROLE_STOPRT(현업)에는 부여되지 않습니다(INSERT_CPSOL_MENU.sql:L3112-3127). 기본 데이터에서 ROLE_MNGMT(경영기획)·ROLE_CNFIT은 주석 처리되어 있어(blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L22-27) 실제로는 ROLE_ADMIN·ROLE_MANAGE만 CPM 메뉴를 쓸 수 있습니다(운영 DB 확인 필요).
- **업무 흐름상 공유**: CPS_070301에서 사규를 제정·개정·폐기 등록하고 결재를 올림 → 결재 완료 시 이 프로그램의 `sanctnAfterCall`이 상태를 COM_023_005(승인요청)로 바꾸고 검토상태(EXMNT_STTUS_CD_ID)를 COM_023_001로 초기화 → CPM_070302(CpcmExmnt)에서 경영기획이 검토·승인/반려 → 승인되면 CPS_070304(사규조회)·CPM_070303(사규현황)에 노출. 네 메뉴가 같은 테이블 TB_CPCM_CMNL과 이 프로그램의 상태 코드 체계(COM_023)를 공유합니다. 출처: blueit/cpms/src/main/java/com/tyli/cpms/cpcm/regist/CpcmRegistServiceImpl.java:L150-182, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcm/regist/CpcmRegistMapper.xml:L647-655, blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L201-207
- **결재 연동 등록**: 결재종류 CPW_00112 "사규등록" → STTUS_CLASS_NM=`CpcmRegistServiceImpl`, STTUS_METHOD_NM=`sanctnAfterCall`, 연결 자원 CPS_070301_03(`/cpcm/regist/view.do`). 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L39
- **유사 프로그램**: CpmlRegist(매뉴얼 등록, 3.0 No.52)는 이 프로그램을 복제해 만든 것으로 보입니다. 차이는 CpmlRegist_pgm_request.md의 "CpcmRegist와의 비교" 절 참조.
- **같은 메뉴를 쓰는 다른 프로그램**: CplwLaw(법규 조회 팝업 `/cplw/law/lawAllPopupView.do`, `/cplw/law/findLaw/list.do`)는 CpcmRegistView.jsp:L225, CpcmRegistRegist.jsp:L313, L365에서 호출되며 별도 문서(다른 에이전트 작성)에서 다룹니다. 이 문서는 TB_CPLW_LRG·TB_CPLW_LRG_IF를 읽는 의존만 기록합니다(CpcmRegistMapper.xml:L551-567).

### 메뉴별 동작 분기

같은 URL이라도 호출 메뉴·파라미터·사용자에 따라 동작이 달라지는 지점입니다.

| 분기 조건 | 사용 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|
| 세션 부서(`sdeptId`) | CPS_070301 | 목록·엑셀은 `A.MNGT_DEPT_ID = #{sdeptId}`로 **로그인 사용자 부서가 주관하는 사규만** 조회. 다른 메뉴(사규조회·현황)는 각자 Mapper로 조회 | CpcmRegistMapper.xml:L70 |
| `authAt`(authView 결과 Y/N) | CPS_070301 (popupView 경유 시 CPM_070302·CPM_070303·CPS_070304도 계산) | Y이면 목록의 "제정 등록" 버튼, 상세의 수정·삭제·개정·폐기 버튼 표시. 판정: 준법담당자(TB_CPCA_TARGET_USER, 대상유형 CPW_030_001) 또는 업무담당 CGI_007 또는 ROLE_MANAGE(사용자/부서) | CpcmRegistController.java:L46-48, L64-66 / CpcmRegistMapper.xml:L228-262 / CpcmRegistList.jsp:L63 / CpcmRegistView.jsp:L197-204 |
| `typeCd` (E/R/D) | CPS_070301 | regist.do에서 E → 구분 SE_CD_ID=CPW_112_001(제정). modify.do에서 R → CPW_112_002(개정), D → CPW_112_003(폐기)로 바꾸고 unityId·sanctnId를 비워 **새 이력 등록 화면**으로 사용 | CpcmRegistController.java:L82-96, L99-124 / CpcmRegistList.jsp:L125 / CpcmRegistView.jsp:L232 |
| `srchTyCd` (R/D 또는 1/2) | CPS_070301 | (a) insert.do에서 R/D이면 이전 이력을 닫고 새 이력 INSERT(estbshInsert), 그 외는 신규 제정 INSERT. (b) popup/list.do에서 1이면 규칙·세칙(CPW_111_002/003), 2이면 규정(CPW_111_001) 중 완료(COM_023_007) 건만 조회. **같은 VO 필드를 두 의미로 씀** | CpcmRegistServiceImpl.java:L64-76 / CpcmRegistController.java:L141-145 / CpcmRegistMapper.xml:L146-153 / CpcmRegistRegist.jsp:L222-228, L243-249 |
| `tyCdId` (규정/규칙/세칙) | 4개 메뉴 공통 (popupView, 각 메뉴의 상세) | 규정(CPW_111_001)이면 하위 사규(cmnlList), 규칙·세칙이면 상위 규정(upperCmnlList)을 관련사규로 표시. 저장 시 TB_CPCM_CMNL_MAPNG의 상·하위 방향도 이 값으로 결정 | CpcmRegistController.java:L38-42 / CpcmRegistServiceImpl.java:L103-113 |
| 상태 COM_023_007 + 관리부서=본인부서 | CPS_070301 | 상세 화면에서 개정·폐기 버튼 노출 조건(화면에서만 판정) | CpcmRegistView.jsp:L201 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 표 안에서 반복되면 파일명만 씀 |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcmRegistController (사용 메뉴 4개) / 프로그램: CpcmRegist (CpcmRegistController, CpcmRegistService, CpcmRegistServiceImpl, CpcmRegistMapper, CpcmRegistVO, CpcmRegistMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 5개(List, View, Regist, PopupList, PopupView) + 타 메뉴 상세 JSP 3개의 팝업 호출은 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcmRegistController(194줄), CpcmRegistService(27줄), CpcmRegistServiceImpl(184줄), CpcmRegistMapper(37줄), CpcmRegistVO(463줄), CpcmRegistMapper.xml(656줄, SQL 18개 + selectKey 1개), validator/cpcm/regist/CpcmRegist.xml |
| 제외 범위 | CpcmExmnt(사규검토), CpcmSttus(사규현황), CpcmInqire(사규조회)는 별개 프로그램 — 이 프로그램 서비스·Mapper를 호출하는 의존 관계만 기록. 공통 베이스(GenericController/GenericServiceImpl), 결재(SanctnService), 첨부파일(FileService), 법규(CplwLaw)는 공통·타 문서 소관 |
| 전환 원칙 | 업무 로직(사규 이력 관리, 제정/개정/폐기, 관련사규·법규·문서 매핑, 결재 후 상태 전이)은 유지하고 프레임워크·설정·라이브러리만 전환 / eGov 의존 제거 / 4개 메뉴가 공통으로 쓰는 조회 기능은 하나의 API로 제공 |
| 전제 조건 | DB 스키마(TB_CPCM_CMNL, TB_CPCM_CMNL_MAPNG, TB_CPCM_CMNL_LRG_MAPNG, TB_CPCM_CMNL_DOC_MAPNG) 변경 없음, 상태 코드(COM_023, CPW_111, CPW_112) 유지 |
| 제약 사항 | CpcmExmnt·CpcmSttus·CpcmInqire가 CpcmRegistService/Mapper 메서드를 직접 호출하므로 메서드 시그니처·반환 데이터 형식을 바꾸면 세 프로그램을 함께 수정해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 사규(CMNL) | 회사 규정. 유형 TY_CD_ID: 규정(CPW_111_001)·규칙(CPW_111_002)·세칙(CPW_111_003) |
| 구분(SE_CD_ID) | 제정(CPW_112_001)·개정(CPW_112_002)·폐기(CPW_112_003) |
| 이력(HIST_BGNDT/HIST_ENDDT) | 사규 1건(CMNL_ID)의 버전. 현재 버전은 HIST_ENDDT='99991231235959'. 개정·폐기 시 새 이력 행을 추가 |
| 현황조회여부(STTUS_INQIRE_AT) | 조회 화면에 노출되는 확정 이력 표시. 등록 시 'N', 사규검토(CpcmExmnt) 승인 시 갱신 |
| UNITY_ID / SANCTN_ID | 첨부파일 묶음 ID / 결재 ID |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpcmRegistController.java:L7-8, CpcmRegistServiceImpl.java:L5 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ (mybatis-spring-boot-starter) | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSF (ExcelUtil.excelDownload) | POI 최신 (SXSSF 검토) | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L52-56, L164 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpcmRegistVO.class)`로 VO를 세션에 보관(CpcmRegistController.java:L27). 메인 화면과 관련사규 선택 팝업(popup/list.do), 이력 팝업(popupView.do)이 **같은 세션 속성 `cpcmRegistVO`를 공유** |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcm.regist | 사규 등록 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cpcm/regist/ |
| com.tyli.cpms.cpcm.exmnt / sttus / inqire | 사규검토·현황·조회 (별개 프로그램) | - | 이 패키지의 Service/Mapper/VO를 import |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 대상 |
| sqlmap/mappers/oracle/cpcm/regist | MyBatis XML | 1 | CpcmRegistMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 905줄 | Controller 194, Service 27, ServiceImpl 184, Mapper 37, VO 463 |
| Controller 수 / URL 수 | 1 / 오버라이드 4개(list, regist, modify, exceldown) + 추가 3개(popupView, popup/list, popup/search) + 상속 URL 28개 | 화면 실사용 URL 12개 (7.1 참조) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 18 (select 9, insert 5, update 2, delete 2) + selectKey 1, PL/SQL 익명 블록 3개(estbshInsert, delete, subDelete) | MyBatis |
| Spring 설정 XML 수 | 0 (전용 없음) | 공통 설정 사용 |
| JSP 수 | 5 (cpcm/regist) + 타 메뉴에서 호출 3 | |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 자체 업무 예외 | - | 대체 | CpcmRegistController.java:L22-23, CpcmRegistServiceImpl.java:L14-15 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | org.apache.ibatis.annotations.Mapper, DTO | Boot 관리 | 대체 | CpcmRegistMapper.java:L9-10, CpcmRegistServiceImpl.java:L16 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList | 자체 페이징 또는 PageHelper | 최신 | 대체 | CpcmRegistService.java:L5, CpcmRegistMapper.java:L5 |
| 4 | org.apache.poi (XSSF) | 미확인 | 엑셀 다운로드 (ExcelUtil 경유) | POI 최신 | 최신 GA | 변경 | ExcelUtil.java:L52-56 |
| 5 | commons-validator (springmodules) | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpcm/regist/CpcmRegist.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator (miemiedev) | 미확인 | 유지보수 중단 | 직접 페이징 또는 PageHelper | CpcmRegistMapper.java:L25 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 import하는 비공개 jar 없음 (import 검색 결과) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 사규명·사규내용(CMNL_CN) 입력값에 적용 | React 출력 이스케이프 또는 필터 재등록 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(com.tyli.cpms) | CpcmRegistMapper 스캔, XML 로딩 | mybatis.mapper-locations + @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | CpcmRegistServiceImpl 트랜잭션 (insert/update의 comSave 포함) | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | sqlRolesAndUrl (TB_COSY_RSC + MENU_RSC + AUTH_MENU_RSC) | /cpcm/regist/* URL 권한 | SecurityFilterChain + DB AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-134 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그인 체크·시스템로그 | 제거 / HandlerInterceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L37, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cpcm.histinfo | 사규이력 | popupView 팝업 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L2311 |
| message-common.properties | cpw.cpcm.relateCmnl | 관련사규 | popup/list 팝업 제목, 엑셀 컬럼 | messages.properties | message-common.properties:L2312 |
| message-common.properties | cpw.cpcm.regist | 사규등록 | 엑셀 파일·시트·제목 | messages.properties | message-common.properties:L2320 |
| globals.properties (propertiesService) | sanctnLogicAt | 확인 필요 | 결재 진행/완료 문서 저장·삭제 차단 여부 | application.yml | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L115 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile(prod/dev=JNDI, local=DBCP) | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcmRegistVO, CpcmRegistService> | 상속 | CpcmRegistController.java:L28 | 상속 URL 28개 + list/regist/modify/exceldown/addViewReference 오버라이드 | 상속 제거, 실사용 API만 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpcmRegistServiceImpl.java:L19, GenericServiceImpl.java:L27 | super.insert/update가 첨부파일(fileService.comFile)·결재(sanctnService) 호출 | 조합(composition)으로 파일·결재 서비스 호출 | 중 |
| GenericMapper + egovframework @Mapper | 상속/어노테이션 | CpcmRegistMapper.java:L9, L12-13 | MapperConfigurer 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 반환형·파라미터 | CpcmRegistService.java:L13-21, CpcmRegistServiceImpl.java:L102, L124, L138 / XML resultType EgovMap | 목록·관련목록 결과, 매핑 INSERT 파라미터 | 목록 DTO / 매핑 DTO | 중 (타 프로그램 3개가 같은 반환형을 씀) |
| EgovMessageSource | 주입(부모) | CpcmRegistController.java:L132, L155, L166-180 | 팝업 제목, 엑셀 라벨 | Spring MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpcmRegistController.java:L72-76, L118-122, L149-153 / CpcmRegistServiceImpl.java:L177-181 | 예외 삼킴(Controller), sanctnAfterCall 재포장 | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 사용 | CpcmRegistController.java:L68-69, L146-147 | 페이징 (popup은 DEFAULT_PAGEUNIT) | 페이징 DTO | 하 |
| EgovUserDetailsHelper | 간접 | CommonVO.suserId/sdeptId 초기값 (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L135, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44, L78-85) | 등록자 ID, **목록 부서 필터**, authView 사용자 판정 | SecurityContextHolder 기반 사용자 주입 | 중 |
| EgovIdGnrService | 간접 | 결재 ID(sanctnIdGnrService), 첨부 UNITY_ID | 채번 | 공통 모듈에서 대체 | 중 |
| ComDefaultBeanValidator | 부모에서 호출 | GenericController.java:L997-1012 | insert/update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn (SanctnService, incSanctnLine.do, incSanctn.do) | Y (사내) | 등록·수정 시 결재선(CPW_00112) 저장·상신, 결재 완료 후 sanctnAfterCall 콜백 | 사내 결재 모듈 TO-BE API와 연계 (10장) | CpcmRegistRegist.jsp:L17-21, CpcmRegistView.jsp:L13-14 |
| 첨부파일 | com.tyli.cpms.cocm.file | Y | Regist에 fileUpload.do, View에 fileList.do import | 공통 파일 API | CpcmRegistRegist.jsp:L174-175, CpcmRegistView.jsp:L139-140 |
| 공통코드 | ct:comm 태그 (CPW_111, CPW_112, COM_023 등) | Y | 검색조건·입력값 | 공통코드 API | CpcmRegistList.jsp:L14, L18, L40 |
| 그룹웨어 문서 | TB_COCM_GWDOC (관련문서) | - | 관련문서 목록·저장 | 문서 조회 API (소관 확인 필요) | CpcmRegistMapper.xml:L570-582 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통 결정) | 발주 기관 의무 확인 필요 |
| 공유 조회 기능 배치 | ① CpcmRegist API에 두고 타 메뉴가 호출 ② 사규 공통 조회 서비스(CmnlQueryService)로 분리 | 미결 (②권장) | 4개 메뉴가 histList/cmnlList/upperCmnlList/lrgList/docList를 공통으로 씀 |
| CpcmRegist·CpmlRegist 공통화 | 이력형 문서 등록 공통 컴포넌트로 묶을지 | 미결 | 두 프로그램이 같은 골격(제정/개정/폐기 이력, 결재 콜백) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcm/regist/CpcmRegistMapper.xml | MyBatis | CpcmRegistMapper | 18 (+selectKey 1) | XMLAGG/XMLELEMENT/EXTRACT 문자열 집계, PL/SQL BEGIN..END 블록, NVL, SYSDATE, TO_CHAR/TO_DATE, DUAL, `\|\|`, MAX+1 채번 | namespace 유지, XMLAGG→LISTAGG 검토, PL/SQL 블록을 개별 문장으로 분리, EgovMap→DTO | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcm/regist/CpcmRegistMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (사용 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCM_CMNL A, TB_COSY_PSN_DEPT_HIST, TB_COSY_CODE×4, 서브쿼리 TB_CPCM_CMNL_MAPNG·TB_CPCM_CMNL | list.do/search.do(페이징), exceldown.do(전체) — CPS_070301 | XMLAGG(XMLELEMENT).EXTRACT('//text()'), TO_CHAR(TO_DATE()), `'%'\|\|UPPER()\|\|'%'`, REPLACE | 없음 | 현재 이력(HIST_ENDDT='99991231235959') + **MNGT_DEPT_ID=#{sdeptId}**. RELATE_CMNL은 행마다 상관 서브쿼리 | L11-97 |
| popuplist | select (EgovMap) | TB_CPCM_CMNL 외 코드·부서 | popup/list.do, popup/search.do — CPS_070301 등록 화면 | TO_CHAR, `\|\|` | 없음 | STTUS_INQIRE_AT='Y', srchTyCd 1/2 분기 + 완료(COM_023_007) | L99-173 |
| view | select (CpcmRegistVO) | TB_CPCM_CMNL, 코드·부서·TB_COSY_PSN_USER_HIST | view.do, modify.do, popupView.do — 4개 메뉴 | TO_CHAR | 없음 | 승인정보(CONFM_*) 포함 | L176-225 |
| authView | select (CpcmRegistVO) | DUAL + TB_CPCA_TARGET_USER_MNG/USER/DEPT, TB_COBZ_JOBCHRG(_USER), TB_COSY_PSN_USER_HIST, TB_COSY_AUTH_USER, TB_COSY_AUTH_DEPT, TB_COSY_PSN_USER | list.do, view/modify/popupView(addViewReference) — 4개 메뉴 | FROM DUAL, CASE+COUNT 서브쿼리 | 없음 | 업무 권한 판정 → authAt. **cpca(자율점검) 테이블 의존** | L228-262 |
| insert (selectKey) | selectKey BEFORE | TB_CPCM_CMNL | insert.do (제정) | `'CMN_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(CMNL_ID,5))),0)+1)` | 없음 | 동시 등록 시 PK 중복 위험 | L266-268 |
| insert | insert | TB_CPCM_CMNL | insert.do (제정, super.insert 경유) | SYSDATE, REPLACE | 없음 | STTUS_INQIRE_AT='N' 고정, HIST_ENDDT='99991231235959' | L265-314 |
| estbshInsert | insert (PL/SQL 블록: UPDATE 1 + INSERT 1) | TB_CPCM_CMNL | insert.do (개정·폐기, srchTyCd R/D) | BEGIN..END;, MAX 서브쿼리, SYSDATE | 없음 | 직전 이력 HIST_ENDDT를 새 HIST_BGNDT로 닫고 새 행 INSERT (결재 전에 즉시 닫음) | L317-372 |
| update | update | TB_CPCM_CMNL | update.do | SYSDATE, REPLACE | 없음 | | L375-394 |
| delete | delete (PL/SQL 블록: DELETE 5 + UPDATE 1) | TB_CPCM_CMNL_MAPNG(2회), TB_CPCM_CMNL_LRG_MAPNG, TB_CPCM_CMNL_DOC_MAPNG, TB_CPCM_CMNL | delete.do | BEGIN..END;, MAX 서브쿼리 | 없음 | 해당 이력 삭제 후 **남은 최신 이력을 현재 이력(99991231235959)으로 복원** | L397-427 |
| histList | select (EgovMap) | TB_CPCM_CMNL 외 | addViewReference — 4개 메뉴 (CpcmExmnt/Sttus/Inqire는 서비스 직접 호출) | TO_CHAR | 없음 | 완료(COM_023_007) 이력만 | L430-472 |
| cmnlList | select (EgovMap) | TB_CPCM_CMNL_MAPNG, TB_CPCM_CMNL 외 | addViewReference(규정) — 4개 메뉴 | MAX 상관 서브쿼리 | 없음 | 하위 사규(규칙·세칙)의 현황조회 최신 이력 | L475-510 |
| upperCmnlList | select (EgovMap) | 동일 | addViewReference(규칙·세칙) — 4개 메뉴 | 동일 | 없음 | 상위 규정 | L513-548 |
| lrgList | select (resultMap lawInfo) | TB_CPCM_CMNL_LRG_MAPNG, TB_CPLW_LRG, TB_CPLW_LRG_IF, TB_COSY_CODE | addViewReference — 4개 메뉴 | - | 없음 | resultMap lawInfo가 PROVS_CN(CLOB) 매핑을 선언했지만 SELECT 절에 PROVS_CN 없음 (불필요 선언) | L6-8, L551-567 |
| docList | select (EgovMap) | TB_CPCM_CMNL_DOC_MAPNG, TB_COCM_GWDOC | addViewReference — 4개 메뉴 | - | 없음 | | L570-582 |
| subDelete | delete (PL/SQL 블록: DELETE 4) | TB_CPCM_CMNL_MAPNG(2회), LRG_MAPNG, DOC_MAPNG | comSave (insert/update) | BEGIN..END; | 없음 | **상위 방향 매핑(UPPER_CMNL_ID=자신)까지 삭제** → 7장·15장 참조 | L585-603 |
| cmnlInsert | insert | TB_CPCM_CMNL_MAPNG | comSave | - | 없음 | | L606-618 |
| lrgInsert | insert | TB_CPCM_CMNL_LRG_MAPNG | comSave | - | 없음 | | L621-631 |
| docInsert | insert | TB_CPCM_CMNL_DOC_MAPNG | comSave | - | 없음 | | L634-644 |
| updateSttus | update | TB_CPCM_CMNL | sanctnAfterCall(결재 콜백), CpcmExmntServiceImpl.update(반려, CPM_070302), 상속 updateSttus.do/ajaxUpdateSttus.do | - | 없음 | sttusCdId='COM_023_005'이면 EXMNT_STTUS_CD_ID='COM_023_001'도 갱신 (동적 SQL) | L647-655 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-19). 상속 URL `save.do`, `ajaxSave.do`, `ajaxDuplChk.do`를 호출하면 MyBatis BindingException이 나고 Controller가 삼킨 뒤 실패 메시지를 돌려줌.
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에는 `${}` 사용 없음 (전수 검색 0건). 정렬 파라미터(orderSegment/orderExpr → PageBounds) 경로는 시스템 공통 확인 사항.
- **관련문서 기능은 화면에 없음**: docList를 모델에 담고(CpcmRegistController.java:L44) comSave가 docIdArr를 저장하지만(CpcmRegistServiceImpl.java:L133-145), cpcm 하위 JSP 어디에도 `docList`·`docIdArr` 사용이 없음(전수 검색 0건; 공통 JS의 `goGwdocPopup`(blueit/cpms/WebContent/js/common.js:L1976-1983)도 cpcm에서 호출하지 않음). 결과적으로 수정 저장 때마다 subDelete가 문서 매핑을 지우고 다시 넣지 않음. TO-BE에서 기능 유지 여부를 업무 확인 필요.
- **타 프로그램이 이 Mapper의 SQL을 직접 실행**: CpcmExmntServiceImpl이 `cpcmRegistMapper.updateSttus`를 호출(CpcmExmntServiceImpl.java:L26, L39). updateSttus의 동적 조건(COM_023_005)을 바꾸면 사규검토 반려 처리에 영향.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + 클래스 @Transactional | tx:advice `*` rollback-for=Exception, pointcut *Impl.* / GenericServiceImpl @Transactional | CpcmRegistServiceImpl 전체 (insert/update + comSave, sanctnAfterCall) | 서비스 @Transactional, 조회 readOnly | context-transaction.xml, GenericServiceImpl.java:L26 |
| insert 경계 | 첨부파일 저장 → 결재ID 채번 → insert 또는 estbshInsert → 결재 저장(comSanctn) → subDelete + cmnl/lrg/docInsert 반복 | 한 트랜잭션. 결재 1인 결재 완료 시 sanctnProcsAfter → **같은 트랜잭션 안에서 sanctnAfterCall이 updateSttus 실행** | 동일 경계 유지, 결재 콜백은 이벤트(트랜잭션 내 동기)로 분리 검토 | CpcmRegistServiceImpl.java:L61-80, SanctnServiceImpl.java:L160-202 |
| 파일-DB 불일치 | 첨부파일(디스크) 저장 후 DB 실패 시 파일 잔존 | | 보상 처리 검토 | GenericServiceImpl.java:L110-120 |
| 예외 삼킴 | Controller가 예외를 catch 후 FlashAttribute 메시지 | 서비스 경계에서는 전파 → 롤백 | @RestControllerAdvice | GenericController.java:L320-331 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 사규 ID (CMNL_ID) | selectKey `'CMN_'\|\|MAX(숫자부)+1` | TB_CPCM_CMNL | DB 시퀀스 또는 채번 테이블+락, 'CMN_n' 형식 유지 (CpcmRegistMapper.xml:L266-268) |
| 이력 시작일시 (HIST_BGNDT) | `DateUtil.getNow("yyyyMMddHHmmss")` (애플리케이션 서버 시각, 초 단위) | TB_CPCM_CMNL PK 일부 | 동일 형식 유지. 같은 초에 같은 CMNL_ID로 두 번 등록하면 PK 충돌 가능 (CpcmRegistServiceImpl.java:L63) |
| 결재 ID / UNITY_ID | sanctnIdGnrService / unityIdGnrService (EgovIdGnrService) | context-idgen.xml (확인 필요) | 공통 모듈 결정 따름 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcm/regist/*")` (CpcmRegistController.java:L26). 뷰 이름: `tilessub/cpcm/regist/CpcmRegist{List|View|Regist}`, 팝업 `tilespopup/cpcm/regist/CpcmRegistPopup{View|List}`. 아래 "권한 등록"은 TB_COSY_RSC(RSC_PTTRN) 등록 여부 (INSERT_CPSOL_MENU.sql:L1551-1559).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| 오버라이드 list | /cpcm/regist/list.do | GET/POST | String (뷰) | CpcmRegistList (list, authAt, cpcmRegistVO) | 메뉴 진입, Regist.jsp:L196 (CPS_070301) | CPS_070301_01 | GET /api/cpcm/regulations?scope=myDept&… (응답에 authAt 포함) | 변경 | CpcmRegistController.java:L53-79 |
| 오버라이드 list(search) | /cpcm/regist/search.do | GET/POST | String (뷰) | 동일 (addReference 미호출) | List.jsp:L53, View.jsp:L196 (CPS_070301) | CPS_070301_02 | 위와 동일 | 변경 | 동일 |
| 상속 view | /cpcm/regist/view.do | GET/POST | String (뷰) | CpcmRegistView (histList, cmnlList, lrgList, docList, authAt) | List.jsp:L133, 저장 후 redirect (CPS_070301) | CPS_070301_03 | GET /api/cpcm/regulations/{cmnlId}/histories/{histBgndt} | 변경 | GenericController.java:L203-218 + addViewReference L34-51 |
| 오버라이드 regist | /cpcm/regist/regist.do | GET/POST | String (뷰) | CpcmRegistRegist (typeCd=E → seCdId=CPW_112_001) | List.jsp:L126 (CPS_070301) | CPS_070301_04 | 제거 (React 라우팅) | 제거 | CpcmRegistController.java:L81-96 |
| 오버라이드 modify | /cpcm/regist/modify.do | GET/POST | String (뷰) | CpcmRegistRegist (typeCd R/D → 개정/폐기 초기화) | View.jsp:L198, L233 (CPS_070301) | CPS_070301_05 | GET 상세 재사용 + 프론트에서 개정/폐기 초안 구성 | 제거 | CpcmRegistController.java:L98-124 |
| 상속 insert (ServiceImpl 오버라이드) | /cpcm/regist/insert.do | POST | ModelAndView (RedirectView) | redirect view.do + FlashAttribute | Regist.jsp:L389 (registFlag=insert) (CPS_070301) | CPS_070301_06 | POST /api/cpcm/regulations (제정) / POST /api/cpcm/regulations/{cmnlId}/histories (개정·폐기, type=R/D) | 변경 | GenericController.java:L308-332, CpcmRegistServiceImpl.java:L60-80 |
| 상속 update (ServiceImpl 오버라이드) | /cpcm/regist/update.do | POST | ModelAndView (RedirectView) | redirect view.do | Regist.jsp:L389 (registFlag=update) (CPS_070301) | CPS_070301_07 | PUT /api/cpcm/regulations/{cmnlId}/histories/{histBgndt} | 변경 | GenericController.java:L343-367, CpcmRegistServiceImpl.java:L82-88 |
| 상속 delete | /cpcm/regist/delete.do | POST | ModelAndView (RedirectView) | redirect list.do | View.jsp:L199 (CPS_070301) | CPS_070301_08 | DELETE /api/cpcm/regulations/{cmnlId}/histories/{histBgndt} | 변경 | GenericController.java:L407-424 |
| 오버라이드 exceldown | /cpcm/regist/exceldown.do | GET/POST | void (엑셀 직접 출력) | XLSX (9개 컬럼) | List.jsp:L66 (CPS_070301) | CPS_070301_09 | GET /api/cpcm/regulations/excel | 변경 | CpcmRegistController.java:L159-186 |
| 추가 popupView | /cpcm/regist/popupView.do | GET/POST | String (뷰) | tilespopup/cpcm/regist/CpcmRegistPopupView (이력 상세 + 관련목록 + authAt) | **CPS_070301**(View.jsp:L216, PopupView.jsp:L191) / **CPM_070302**(CpcmExmntView.jsp:L213) / **CPM_070303**(CpcmSttusView.jsp:L192) / **CPS_070304**(CpcmInqireView.jsp:L191) | **미등록** | GET /api/cpcm/regulations/{cmnlId}/histories/{histBgndt} (view와 같은 API, 4개 메뉴 공통) | 변경 | CpcmRegistController.java:L126-134 |
| 추가 popupList | /cpcm/regist/popup/list.do | GET/POST | String (뷰) | tilespopup/cpcm/regist/CpcmRegistPopupList (관련사규 선택) | Regist.jsp:L247, L263 (CPS_070301) | **미등록** | GET /api/cpcm/regulations/selectable?relation=lower\|upper | 변경 | CpcmRegistController.java:L136-157 |
| 추가 popupList(search) | /cpcm/regist/popup/search.do | GET/POST | String (뷰) | 동일 | PopupList.jsp:L22 (CPS_070301) | **미등록** | 위와 동일 | 변경 | 동일 |

- 화면 공통 include: `/sanctn/incSanctnLine.do`(Regist.jsp:L17), `/sanctn/incSanctn.do`(View.jsp:L13), `/file/fileUpload.do`(Regist.jsp:L174), `/file/fileList.do`(View.jsp:L139) — 공통 프로그램 소관.
- 타 프로그램 팝업 호출: `/cplw/law/findLaw/list.do`(Regist.jsp:L313), `/cplw/law/lawAllPopupView.do`(View.jsp:L225, Regist.jsp:L365) — CplwLaw 소관.
- **결함**: 등록·수정 화면의 삭제 버튼이 `goDelete('/cpcm/reqest/delete.do')`로 오타("reqest")가 있어 존재하지 않는 URL을 호출함(404). 출처: CpcmRegistRegist.jsp:L199. 상세 화면 삭제 버튼(View.jsp:L199)은 정상.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음, TB_COSY_RSC 미등록)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do | 전체 목록 | 부모 list 로직 (부서 필터는 SQL에 있음) | 제거 |
| save.do, ajaxSave.do | save | XML에 `save` 없음 → 실패 | 제거 |
| ajaxDuplChk.do | 중복 체크 | XML에 `duplchk` 없음 → 실패 | 제거 |
| updateSttus.do, **ajaxUpdateSttus.do** | 상태 변경 | **동작함.** 요청 파라미터 sttusCdId로 TB_CPCM_CMNL.STTUS_CD_ID를 임의 값(예: COM_023_007 완료)으로 바꿀 수 있고 결재·검토를 우회. 권한 자원 미등록이라 로그인 사용자 누구나 호출 가능으로 판단(8.1) | 제거. **즉시 차단 권장** |
| ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | 동작함 (ajaxView는 authView 포함) | 제거 |
| ajaxInsert.do, ajaxUpdate.do, **ajaxDelete.do** | JSON 저장/삭제 | ajaxInsert/ajaxUpdate는 ServiceImpl 오버라이드(comSave 포함)를 타고, ajaxDelete는 이력 삭제·복원 실행. 권한 자원 미등록 | 제거. **즉시 차단 권장** |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | VO 템플릿명 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcm/regist/{동작}.do | /api/cpcm/regulations/{cmnlId}/histories/{histBgndt} (이력이 복합키) |
| 메뉴 공통 API | 각 메뉴 Controller가 CpcmRegistService를 직접 호출 + popupView 공유 | 사규 이력 상세·관련목록 API 하나를 4개 메뉴가 공통 사용. 메뉴별 데이터 범위(공개여부·부서)는 서버에서 판정 |
| 요청 파라미터 | @ModelAttribute CpcmRegistVO + 배열(cmnlIdArr/histBgndtArr/lrgIdArr/docIdArr) + 결재 파라미터(sanctnVriablNm 등) | JSON DTO: 기본정보 + relatedRegulations[{cmnlId,histBgndt}] + lawIds[] + docIds[] + approval{…} |
| 응답 형식 | Tiles JSP / RedirectView + FlashAttribute | { code, message, data } |
| 페이징 | PageBounds, popup은 DEFAULT_PAGEUNIT | page, size, totalCount |
| 날짜 형식 | OPERTN_DE/ESTBSH_DE를 SQL에서 'YYYY-MM-DD'로 변환, 저장 시 '-' 제거 | 동일 문자열 또는 ISO-8601 (프론트 합의) |
| 기존 URL 호환 | | 타 메뉴 3개가 popupView.do를 호출하므로 병행 기간 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 미인증이면 /login.do forward(그러나 `return true`로 핸들러는 계속 실행됨), selectedMenuId 세션 저장, postHandle 시스템로그 | *.do | Spring Security 인증 + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 금지 필드 없음 → **suserId·sdeptId**까지 요청 파라미터로 바인딩 가능 | 이 Controller | DTO로 바인딩 대상 제한 | CpcmRegistController.java:L188-193, CommonVO.java:L126, L135, L581-614 |
| @SessionAttributes | 세션 | 세션 VO에 이전 요청 값(srchTyCd, typeCd 등)이 남음. 팝업과 메인 창이 같은 세션 속성 공유 | 이 Controller | 제거 (무상태 API) | CpcmRegistController.java:L27 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | list·modify·popupList에서 예외를 로그만 남기고 빈 화면 | 예외 전파 + 공통 처리 (CpcmRegistController.java:L72-76, L118-122, L149-153) |
| popupView는 try/catch 없음 | 예외가 그대로 전파 → 오류 JSP | 공통 처리로 통일 (CpcmRegistController.java:L127-133) |
| 결재 진행·완료 문서 저장 차단 | SanctnServiceImpl.comSanctn이 COM_011_003/005면 EgovBizException | 409 + 메시지 코드 (SanctnServiceImpl.java:L115-123) |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부파일 업로드 | Regist에 `/file/fileUpload.do` import (pfileUnityId), 저장 시 fileService.comFile(request, entity, "S") (제정은 super.insert, 개정·폐기는 ServiceImpl에서 직접) | 공통 파일 모듈 설정 (확인 필요) | 공통 파일 API 선업로드 후 unityId 전달 (CpcmRegistRegist.jsp:L174, CpcmRegistServiceImpl.java:L66-67) |
| 첨부파일 조회 | View에 `/file/fileList.do` import | - | 공통 파일 API (CpcmRegistView.jsp:L139) |
| 첨부파일 삭제 | delete.do → GenericServiceImpl.delete → comFile "D" | - | 공통 파일 삭제 연계 (GenericServiceImpl.java:L143) |
| 개정·폐기 시 첨부 | modify에서 unityId=null로 새 묶음 생성 (이전 이력 첨부와 분리) | - | 동일 규칙 유지 (CpcmRegistController.java:L114) |
| 엑셀 다운로드 | ExcelUtil.excelDownload (POI XSSF), 컬럼 9개(tyCdNm, clCdNm, cmnlNm, seCdNm, opertnDe, estbshDe, mngtDeptNm, sttusCdNm, relateCmnl), 페이징 없이 service.list 전체 | 건수 제한 없음 | POI 최신 + SXSSF 스트리밍, 부서 필터 동일 적용 (CpcmRegistController.java:L159-186) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / CSRF / 인증 전달 | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 개정·폐기 구분(R/D)과 관련사규 선택 조건(1/2)을 별도 파라미터로 분리 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션 + CustomInterceptor 로그인 체크 | Spring Security 7 | context-security.xml:L28-98, CustomInterceptor.java:L189-200 |
| URL 권한 (등록분) | CPS_070301_01~09 (list, search, view, regist, modify, insert, update, delete, exceldown) → 메뉴 CPS_070301 → ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_STOPRT 등 현업 권한 전체 | /api/cpcm/regulations/** 권한을 메뉴 권한에서 로딩 | INSERT_CPSOL_MENU.sql:L1551-1559, L2984-2992, L3112-3127 |
| URL 권한 (미등록분) | **popupView.do, popup/list.do, popup/search.do 및 상속 ajax*·updateSttus.do 등은 TB_COSY_RSC 미등록.** sqlRolesAndUrl이 등록 패턴(`RSC_PTTRN||'.*'`, regex)만 보호하므로 미등록 URL은 권한 검사 없이 로그인만 확인되는 것으로 판단 (운영 DB와 egov-security 동작 확인 필요) | 공유 API는 "4개 메뉴 중 하나의 권한" 보유자에게 허용, 상속 미사용 URL은 만들지 않음 | context-security.xml:L106-134 |
| 업무 권한(authAt) | authView SQL로 Y/N 판정 후 **화면 버튼 숨김에만 사용**. insert.do/update.do/delete.do 서버 처리에서 authAt 재검증 없음 → URL 권한(CPS_070301)만 있으면 현업 누구나 등록·수정·삭제 가능 | 서버에서 authAt 판정 후 403 | CpcmRegistController.java:L46-48, L64-66, CpcmRegistList.jsp:L63, CpcmRegistView.jsp:L197-204 |
| 데이터 권한 | 목록은 sdeptId 부서 필터. **view.do/modify.do/update.do/delete.do/popupView.do는 cmnlId·histBgndt만으로 처리 — 다른 부서 사규나 비공개(OTHBC_AT='N') 사규도 키만 알면 조회·수정·삭제 가능.** 사규조회(CpcmInqire)는 공개여부·부서 조건을 두는데(blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcm/inqire/CpcmInqireMapper.xml:L80-81) popupView는 조건이 없음 | 상세·수정·삭제 API에서 관리부서·공개여부 검증. 개정·폐기는 화면 조건(완료 + 본인 부서, View.jsp:L201)을 서버로 이동 | CpcmRegistMapper.xml:L223-224, L392-393 |
| 세션 사용자 | CommonVO.suserId/sdeptId 초기값을 로그인 정보에서 가져오지만 setter 공개 + DISALLOWED_FIELDS 빈 배열 → 요청 파라미터 `suserId`/`sdeptId`로 덮어쓰기 가능(확인 필요: 바인딩 순서). sdeptId를 바꾸면 **다른 부서 사규 목록·엑셀 조회**, suserId를 바꾸면 **authView 판정과 등록자 ID 위조** 가능 | DTO에 두지 않고 서버에서만 주입 | CommonVO.java:L126, L135, CpcmRegistController.java:L188-193, CpcmRegistMapper.xml:L70, L237-257 |
| 상태 값 결정 | sttusCdId를 화면 hidden(COM_023_003 진행)으로 보냄 → 서버 그대로 저장 | 서버에서 상태 결정 | CpcmRegistRegist.jsp:L11, L198, L373, CpcmRegistMapper.xml:L308 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: CpcmRegistMapper.xml `${}` 0건. 정렬 파라미터 경로는 공통 확인 사항
- [ ] 권한 미등록 상속 URL(ajaxUpdateSttus.do, ajaxDelete.do, ajaxInsert.do, ajaxUpdate.do) 차단 (7.1 B)
- [ ] 업무 권한(authAt) 서버 검증 누락 (8.1)
- [ ] 데이터 권한: 다른 부서·비공개 사규 조회/수정/삭제 (8.1)
- [ ] suserId/sdeptId 요청 바인딩 (8.1)
- [ ] XSS: 입력 HTMLTagFilter, 출력 `<c:out>`. 등록 화면 JS가 `vo.lrgNm`을 문자열 결합으로 DOM에 넣음(CpcmRegistRegist.jsp:L354-355) → React 전환 시 이스케이프 확인
- [ ] CSRF: 상태 변경 URL이 GET/POST 모두 허용 (@RequestMapping 메서드 미지정)
- [ ] 오류 응답 노출: StringUtil.getExceptionMsg가 예외 메시지 일부를 사용자 메시지에 붙임 (GenericController.java:L971-982)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcm/regist 패키지와 TB_COSY_BATCH 기본 데이터에 관련 Job 없음 (@Scheduled·Quartz·BatchController 검색 결과 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcm/regist/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn | 송신·콜백 | 사내 모듈 호출 (리플렉션) | ① 등록·수정: GenericServiceImpl/ServiceImpl이 `sanctnService.getSanctnId(request, entity)` → `sanctnVriablNm` 파라미터 이름으로 VO의 sanctnId getter/setter를 리플렉션 호출해 결재ID 채번 → DB 저장 → `comSanctn(request, entity, "S")`가 sanctnSjNm(=cmnlNm)·sanctnCnncNm·sanctnSttusNm 파라미터로 제목·연결값·상신 여부를 VO에서 읽어 결재선 저장. 1인 결재면 즉시 완료(COM_011_005) 처리 후 콜백 ② 삭제: comSanctn "D"로 결재 정보 삭제 ③ 콜백: 결재종류 CPW_00112의 STTUS_CLASS_NM=CpcmRegistServiceImpl, STTUS_METHOD_NM=sanctnAfterCall을 `context.getBean`으로 호출 → 결재상태 COM_011_00n을 사규상태 COM_023_00n으로 매핑해 updateSttus (완료 시 COM_023_005 승인요청 + 검토상태 초기화) | 이벤트 | 결재 모듈 TO-BE 인터페이스(결재 완료 이벤트 → 업무 상태 전이 핸들러)로 교체. 리플렉션·요청 파라미터 기반 메서드명 지정 제거 | CpcmRegistServiceImpl.java:L61-80, L150-182, SanctnServiceImpl.java:L73-159, L160-202, INSERT_CPSOL_BASIS.sql:L39, CpcmRegistRegist.jsp:L17-21 |
| 법규 (CplwLaw) | TB_CPLW_LRG, TB_CPLW_LRG_IF | 조회 | DB 직접 조인 | lrgList | 실시간 | CplwLaw 문서 결정 따름 | CpcmRegistMapper.xml:L551-567 |
| 그룹웨어 문서 | TB_COCM_GWDOC | 조회 | DB 직접 조인 | docList (DOC_URL) | 실시간 | 문서 데이터 적재 방식 확인 필요 | CpcmRegistMapper.xml:L570-582 |
| 자율점검 담당자·업무담당 | TB_CPCA_TARGET_*, TB_COBZ_JOBCHRG* | 조회 | DB 직접 조인 | authView | 실시간 | 권한 판정 서비스로 분리 | CpcmRegistMapper.xml:L228-262 |

- 메일 발송: 이 프로그램은 없음. 사규검토 반려 메일(TrsmUtil CPW_121)은 CpcmExmnt 소관(CpcmExmntServiceImpl.java:L42-46).

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (CpcmRegistController.java:L73-75 등) | SLF4J + 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor.postHandle SysLog (selectedMenuId 기준 — 타 메뉴에서 popupView를 열면 호출 메뉴ID로 기록) | 감사 로그 AOP, 호출 메뉴ID를 요청 헤더/파라미터로 전달 (CustomInterceptor.java:L131-160) |
| 개인정보 접속기록 | 해당 없음 (사규는 개인정보 아님) | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통 기준선) | 시스템 공통 문서 따름 | 이 프로그램 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 사규 목록 API 응답 시간 (행마다 XMLAGG 상관 서브쿼리) | AS-IS 이하 | API 비교·부하 테스트 |
| NF-002 | 정합성 | 동시 제정 등록 시 CMNL_ID 중복 없음 | 0건 | 동시성 테스트 |
| NF-003 | 호환 | 4개 메뉴의 이력 상세 표시 결과 동일 | AS-IS와 일치 | 메뉴별 화면 비교 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 제정/개정/폐기 insert 분기, comSave(규정↔규칙 방향), delete 후 이력 복원, sanctnAfterCall 상태 매핑 | 분기 100% |
| API 비교 테스트 | list/search(부서 필터)/view/popupView/popup 목록 결과 AS-IS 비교 | 일치 |
| SQL 결과 비교 | 18개 SQL (XMLAGG→LISTAGG 변환 시 구분자·정렬 동일) | 100% 일치 |
| 메뉴 회귀 테스트 | CPM_070302·CPM_070303·CPS_070304 상세 화면의 이력·관련목록 팝업, 사규검토 반려(updateSttus) | 시나리오 통과 |
| 결재 연동 테스트 | 결재 상신→1인결재 완료→COM_023_005, 다인결재 반려→COM_023_004 | 상태 일치 |
| 보안 점검 | 8.2 체크리스트 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpcmRegistController의 GenericController 상속을 제거하고 화면 실사용 기능(목록·상세·제정·개정·폐기·수정·삭제·엑셀·관련사규 선택·이력 팝업)만 명시적 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpcmRegistServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부파일·결재 처리는 공통 서비스 조합으로 호출한다 | 5.1, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 반환(histList/cmnlList/upperCmnlList/lrgList/docList)을 DTO로 바꾸고, 이를 쓰는 CpcmExmnt·CpcmSttus·CpcmInqire를 함께 수정한다 | 5.1, 1.3 | TC-EGV-003 | |
| REQ-EGV-004 | egovMessageSource(cpw.cpcm.*)를 Spring MessageSource로 바꾸고 키를 유지한다 | 4.3 | TC-EGV-004 | |
| REQ-DAT-001 | CpcmRegistMapper.xml SQL 18개를 이관하고 결과가 AS-IS와 같아야 한다 (XMLAGG 문자열 집계 결과 포함) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | PL/SQL 익명 블록(estbshInsert, delete, subDelete)을 트랜잭션 안의 개별 SQL로 분리하고 실행 순서를 유지한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 개정·폐기 등록 시 직전 이력의 HIST_ENDDT를 새 이력 시작일시로 닫고 새 이력을 현재 이력으로 만든다. 이력 삭제 시 남은 최신 이력을 현재 이력으로 복원한다 | 6.2 estbshInsert/delete | TC-DAT-003 | |
| REQ-DAT-004 | CMNL_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'CMN_n' 형식을 유지한다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | 관련사규 저장 시 유형(규정→하위, 규칙·세칙→상위)에 따라 매핑 방향을 정하고, 저장 전 기존 매핑 삭제 범위를 AS-IS와 같게 하되 상위 규정 쪽 매핑 소실 여부를 업무 확인 후 결정한다 | 6.2 subDelete, 15.1 | TC-DAT-005 | |
| REQ-DAT-006 | 결재 완료 콜백은 결재상태(COM_011_001~005)를 사규상태(COM_023_001~005)로 매핑하고, 승인요청(COM_023_005) 시 검토상태를 COM_023_001로 초기화한다 | 6.2 updateSttus, 10 | TC-DAT-006 | |
| REQ-WEB-001 | 사규등록 목록 API는 로그인 사용자 부서(서버 세션 기준) 주관 사규만 반환하고 검색조건(srchTy nm/cn/dpt, 유형·구분·분류·상태·제정일 기간)과 페이징, authAt을 제공한다 | 7.1 list, 메뉴별 분기 | TC-WEB-001 | |
| REQ-WEB-002 | 사규 이력 상세 API 하나를 CPS_070301·CPM_070302·CPM_070303·CPS_070304 4개 메뉴가 공통으로 쓰도록 설계한다 (이력목록·관련사규·관련법규·관련문서 포함) | 공유 현황, 7.1 popupView | TC-WEB-002 | |
| REQ-WEB-003 | 제정 등록, 개정·폐기 이력 등록을 구분된 API로 제공하고 구분코드(CPW_112_001/002/003) 설정을 서버에서 한다 (srchTyCd·typeCd 이중 의미 제거) | 메뉴별 분기, 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 관련사규 선택 목록 API는 규정 선택 시 완료된 규칙·세칙, 규칙·세칙 선택 시 완료된 규정만 반환한다 | 6.2 popuplist | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 다운로드 API는 목록과 같은 조건·부서 필터로 9개 컬럼을 출력한다 | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | commons-validator 규칙(clCdId·tyCdId·seCdId·othbcAt 필수, opertnDe·estbshDe 필수+날짜, cmnlNm 필수+maxByte, cmnlCn maxByte)을 Bean Validation으로 옮긴다 | validator/cpcm/regist/CpcmRegist.xml:L8-43 | TC-WEB-006 | |
| REQ-WEB-007 | 상속 미사용 URL(save, listAll, ajax*, updateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 TO-BE에 만들지 않는다 | 7.1 (B) | TC-WEB-007 | |
| REQ-WEB-008 | 등록 화면 삭제 버튼의 잘못된 URL(/cpcm/reqest/delete.do)을 TO-BE 화면에서 삭제 API로 바로잡는다 | 7.1 결함 | TC-WEB-008 | |
| REQ-SEC-001 | 사규 이력 상세 API 권한은 4개 메뉴 중 하나의 메뉴 권한 보유자에게 허용하고, 메뉴별 권한을 분리해 등록한다 (현재 popupView 미등록) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 등록·수정·삭제·개정·폐기 API는 서버에서 업무권한(authAt)과 관리부서=로그인 부서를 검증한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 상세 API는 공개여부(OTHBC_AT)·관리부서 기준 데이터 권한을 메뉴 특성에 맞게 적용한다 (조회 메뉴는 공개 또는 본인 부서, 경영기획 메뉴는 전체) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | suserId·sdeptId·sttusCdId는 요청 값이 아닌 서버에서 설정한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경 API는 POST/PUT/DELETE로만 허용하고 @SessionAttributes를 쓰지 않는다 | 7.3, 8.2 | TC-SEC-005 | |
| REQ-INT-001 | 결재 연동을 TO-BE 결재 모듈 인터페이스(결재종류 CPW_00112, 완료 콜백)로 바꾸고 1인 결재 즉시 완료 동작을 유지한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 공유 API 호출 시 호출 메뉴ID를 감사 로그에 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 ①** addViewReference(histList·cmnlList·lrgList·docList·authView)는 CPS_070301 상세와 popupView에서 함께 쓰이고, 같은 서비스 메서드를 CpcmExmnt·CpcmSttus·CpcmInqire Controller가 직접 호출함. 사규등록 화면만 보고 메서드 반환 형식이나 조건(예: histList의 COM_023_007 필터)을 바꾸면 사규검토·현황·조회 3개 메뉴의 이력 표시가 바뀜 | 상 | 중 | 조회 기능을 사규 공통 조회 서비스로 분리, 4개 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 ②** updateSttus SQL은 이 프로그램의 결재 콜백과 CpcmExmntServiceImpl(사규검토 반려)이 함께 씀. COM_023_005일 때 EXMNT_STTUS_CD_ID를 초기화하는 동적 조건을 한쪽 요구로 바꾸면 다른 쪽 상태 전이가 깨짐 | 상 | 중 | 상태 전이를 메서드별로 분리(승인요청 전이 / 검토 반려 전이) | |
| RSK-003 | **공유로 인한 변경 영향 ③** popupView는 4개 메뉴에서 호출되지만 권한 자원이 없어 메뉴별 권한 통제가 없음. TO-BE에서 CPS_070301 권한으로만 묶으면 경영기획(CPM_070302/303) 사용자가 팝업을 못 엶 | 상 | 상 | 공유 API에 4개 메뉴 권한을 모두 매핑 | |
| RSK-004 | **공유로 인한 변경 영향 ④** 상태 코드 COM_023(7단계)과 STTUS_INQIRE_AT 의미를 네 메뉴가 공유. 사규등록에서 저장 상태값이나 목록 필터를 바꾸면 사규조회(공개 노출)·현황 집계가 달라짐 | 중 | 중 | 상태 코드 변경 금지 원칙, 변경 시 4개 메뉴 동시 검토 | |
| RSK-005 | 상속 ajaxUpdateSttus.do/ajaxDelete.do가 권한 자원 미등록 상태로 열려 있어 결재·검토 우회 가능 (AS-IS 운영 리스크) | 상 | 중 | TO-BE에서 미생성, AS-IS는 즉시 차단 검토 | |
| RSK-006 | subDelete가 저장 대상 이력을 상위로 둔 매핑(UPPER_CMNL_ID=자신)까지 지움. 규칙을 수정하면 규칙→규정 방향으로 저장되지만, 그 규칙이 다른 사규의 상위로 연결된 매핑이 있었다면 소실될 수 있음 (확인 필요: 규칙이 상위가 되는 경우 존재 여부) | 중 | 하 | 업무 확인 후 삭제 범위 결정 (REQ-DAT-005) | |
| RSK-007 | 개정·폐기 등록 시 결재 전에 직전 이력이 즉시 닫혀 목록에서 이전 버전이 사라짐. 결재 반려 후 삭제하지 않으면 미완료 이력이 현재 이력으로 남음 | 중 | 중 | AS-IS 동작 유지 여부 업무 확인 | |
| RSK-008 | XMLAGG→LISTAGG 변환 시 4000바이트 초과 오류 가능 (관련사규명이 길 때) | 중 | 하 | LISTAGG ON OVERFLOW 또는 애플리케이션 집계 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 미등록 URL(popupView 등)에 대한 egov-security 기본 동작(허용/거부)과 운영 DB의 TB_COSY_RSC 실제 데이터 | 8.1 | 운영팀 | | 미결 | |
| 3 | ROLE_MNGMT(경영기획) 권한 운영 사용 여부 — 기본 데이터는 주석 처리 | 공유 현황 | 운영팀 | | 미결 | |
| 4 | 사규 이력 상세의 메뉴별 데이터 권한(공개여부·부서) 기준 | 8.1 | 업무 담당 | | 미결 | |
| 5 | 결재 콜백 cnncParam 형식(cmnlId, histBgndt 전달 방식) — incSanctnLine.do 기본값 | 10 | 개발팀 | | 미결 | |
| 6 | suserId/sdeptId 요청 바인딩이 실제로 세션 값을 덮어쓰는지 | 8.1 | 개발팀 | | 미결 | |
| 7 | CpcmRegist와 CpmlRegist 공통 컴포넌트화 여부 | 5.3 | 아키텍트 | | 미결 | |
| 8 | 관련문서(TB_CPCM_CMNL_DOC_MAPNG) 기능 유지 여부 — 서버 로직은 있으나 화면 미구현 | 6.2 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpcmRegistController extends GenericController | CpcmRegulationController (@RestController, /api/cpcm/regulations) |
| popupView.do (4개 메뉴 공유) | GET /api/cpcm/regulations/{cmnlId}/histories/{histBgndt} (공통 API) |
| CpcmRegistServiceImpl extends GenericServiceImpl | CpcmRegulationService + CmnlQueryService(공유 조회) |
| CpcmRegistMapper (egov @Mapper) | MyBatis @Mapper |
| PL/SQL 익명 블록 | 개별 SQL + @Transactional |
| XMLAGG(XMLELEMENT).EXTRACT | LISTAGG 또는 애플리케이션 집계 |
| sanctnAfterCall(EgovMap) 리플렉션 콜백 | 결재 완료 이벤트 핸들러 |
| Tiles 뷰, RedirectView + FlashAttribute | React + JSON |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접: 결재·파일)
- [x] PageBounds, EgovMap, EgovBizException, BaseException
- [x] import javax.servlet (Controller L7-8, ServiceImpl L5)
- [x] `${` 검색: 0건
- [x] Oracle 종속: XMLAGG/XMLELEMENT/EXTRACT, PL/SQL BEGIN..END, NVL, DUAL, SYSDATE, TO_CHAR/TO_DATE, `||`
- [x] 뷰 반환: list/view/regist/modify/popupView/popupList
- [x] 배치 키워드 0건 / 결재 연동 있음 / 메일 없음
- [x] 타 프로그램 의존: CpcmExmnt·CpcmSttus·CpcmInqire(서비스·Mapper), CplwLaw(팝업·테이블), cpca 담당자 테이블(authView)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 사규 DTO·Mapper 이관 (PL/SQL 블록 분리, XMLAGG 변환, 채번 변경)
2. 사규 공통 조회 서비스 분리 → CpcmExmnt·CpcmSttus·CpcmInqire가 함께 사용
3. 등록 서비스(제정/개정/폐기, 관련 매핑, 결재 연동) 작성
4. REST Controller 작성 + 4개 메뉴 권한 매핑
5. 4개 메뉴 회귀 테스트, AS-IS 결과 비교
