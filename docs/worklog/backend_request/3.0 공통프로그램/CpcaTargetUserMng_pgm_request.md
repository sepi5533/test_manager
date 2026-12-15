# CpcaTargetUserMng 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.35)

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010209 | 내부통제 점검 > 내부통제 자율점검 > 준법담당자 관리 | 관리부서(CPW, 내부통제) | 진입 (메뉴 메인 RSC `CPW_010209_01` list.do, MAIN_AT=Y) | list.do, search.do, view.do, ajaxConfmAll.do, userCreate.do, updateSttus.do, exceldown.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/targetuser/CpcaTargetUserMngList.jsp:L33, L43, L115, L135, L137, L146 / CpcaTargetUserMngView.jsp:L74, L133 |
| CPI_080108 | 정보보호점검 관리 > 정보보호 자율점검 > 점검담당자 관리 | 기타(CPI, 정보보호 — 메뉴유형 COM_005_003) | **권한 등록만 있음 (소스상 호출 없음)** — RSC `CPI_080108_09` 하나의 RSC_PTTRN이 `/cpca/targetuser/mng/modifyReg.do` | /cpca/targetuser/mng/modifyReg.do (**이 Controller에 해당 핸들러 없음**) | 호출 JSP 없음. 정보보호 화면(CpiaTargetUserMngView.jsp:L50)은 `/cpia/targetuser/mng/modifyReg.do`를 호출 → 별개 프로그램 CpiaTargetUserMngController(blueit/cpms/src/main/java/com/tyli/cpms/cpia/targetuser/CpiaTargetUserMngController.java:L26, L68-89) |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22, L32, L41 (CPW), L289, L291, L299 (CPI).
- URL 권한(MENU_RSC): CPW_010209 → CPW_010209_01~07 (RSC L508-514, MENU_RSC L1883-1889). CPI_080108 → CPI_080108_01~10 (RSC L718-727, MENU_RSC L2098-2107) 중 **_09만** `/cpca/targetuser/mng/modifyReg.do`, 나머지 9개는 `/cpia/targetuser/mng/*`.
- **매핑서가 CPI_080108을 사용 메뉴로 잡은 근거는 이 RSC 1건으로 판단됨.** 그러나 (1) CpcaTargetUserMngController에는 modifyReg.do 매핑이 없고(Controller.java 전체, `modifyReg`는 CpcaTargetUserController.java:L43과 CpiaTargetUserMngController.java:L68에만 존재), (2) JSP·JS 전수 검색 결과 `/cpca/targetuser/mng/modifyReg.do` 호출 0건, (3) RSC 순번·이름("점검담당자 관리 변경등록화면")이 CPI 세트에 속하므로 `/cpia/...`의 **오기(誤記)로 추정** (확인 필요, 15.2 No.2).
- **매핑서에 없는 추가 사용처 (소스 확인)**
  - 같은 Service/Mapper/VO를 쓰는 다른 Controller: `CpcaTargetUserController`(`/cpca/targetuser/*`, CPS_010202 현업 "준법담당자 등록", RSC CPS_010202_01~09 MENU SQL:L498-506). 이름이 비슷하지만 **별개 프로그램**이며 Service·Mapper·VO·Mapper XML·세션 속성명(cpcaTargetUserVO)을 공유한다 (blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetuser/CpcaTargetUserController.java:L20-27).
  - 배치: `cpcaPlanBatchController.execute`가 `CpcaTargetUserService.userCreate()`를 호출 (배치 CPW_00001 "자율점검 정기 월별 점검계획 생성") (blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanBatchController.java:L36, L102, blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L441, L450).
  - 결재 콜백: 결재종류 `CPW_00207`("준법담당자 등록 요청")의 사후처리 Bean이 `CpcaTargetUserServiceImpl.sanctnAfterCall` (INSERT_CPSOL_BASIS.sql:L65). CPS_010202 상신과 CPW_010209 반려 양쪽에서 호출된다(10장).
  - 다른 프로그램 Mapper 직접 주입: ServiceImpl이 `CpcaTargetDeptMapper.list`(srchUserAtmcAppnAt=Y)를 호출 — CpcaTargetDept_pgm_request.md 공유 현황 "매핑서에 없는 추가 사용처"와 같은 사실 (ServiceImpl.java:L23-24, L58-61).
  - 데이터 의존: TB_CPCA_TARGET_USER(_MNG)를 CpcaExcMapper, CpcaPlanMapper, CpcaTargetDeptSttusMapper, CpcmRegistMapper, CprsPlanMapper, CprtRceptDeptMapper가 직접 조회 (각 blueit/cpms/src/main/resources/sqlmap/mappers/oracle/{cpca/exc, cpca/plan, cpca/targetdeptsttus, cpcm/regist, cprs/plan, cprt/rcept}/*.xml — `TB_CPCA_TARGET_USER` 검색 결과).

### 업무 구분(내부통제 CPW / 정보보호 CPI)에 따른 동작 분기

요청 사항(업무 구분 파라미터별 동작)을 소스로 확인한 결과, **이 프로그램에는 업무 구분 파라미터가 없다.** 두 업무는 파라미터 분기가 아니라 패키지·URL·테이블을 통째로 복제해 분리되어 있다.

| 구분 | 내부통제 CPW_010209 | 정보보호 CPI_080108 | 출처 |
|---|---|---|---|
| Controller / URL | **CpcaTargetUserMngController** `/cpca/targetuser/mng/*` (이 문서) | CpiaTargetUserMngController `/cpia/targetuser/mng/*` (별개 프로그램) | Controller.java:L32, CpiaTargetUserMngController.java:L26 |
| Service / Mapper / VO | CpcaTargetUserService(Impl) / CpcaTargetUserMapper / CpcaTargetUserVO | CpiaTargetUserService / CpiaTargetUserMapper / CpiaTargetUserVO (cpca 패키지 import 없음) | blueit/cpms/src/main/java/com/tyli/cpms/cpia/targetuser/ 전체 (`cpca.` 검색 0건) |
| 테이블 | TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER | TB_CPIA_TARGET_USER_MNG, TB_CPIA_TARGET_USER | Mapper XML:L29, L44, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/targetuser/CpiaTargetUserMapper.xml:L29, L44 |
| 관리자 기능 | 승인·반려(updateSttus), 일괄승인(ajaxConfmAll), 자동지정(userCreate), 엑셀 | 등록·수정·삭제·변경등록(modifyReg)·엑셀 (승인·자동지정 RSC 없음) | MENU SQL:L508-514, L718-727 |
| 결재 연동 | 반려 시 sanctnReturn + 반려 알림(CPW_216) | 확인 필요 (CpiaTargetUser 문서 범위) | ServiceImpl.java:L205-227 |
| 업무 구분 파라미터 | 없음 | 없음 | Controller·ServiceImpl·Mapper XML 전수 확인 |
| 이 프로그램과의 접점 | 전부 | RSC CPI_080108_09의 RSC_PTTRN(`/cpca/targetuser/mng/modifyReg.do`) 1건뿐 — 호출 시 핸들러 없음(404 계열, 확인 필요) | MENU SQL:L726, L2106 |
| 권한 역할 | COM_005_002 메뉴 → ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT | COM_005_003 메뉴 → ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT, **ROLE_INFPT** | MENU SQL:L3112-3123, L3134-3152 |

**결과적 영향**: ROLE_INFPT(정보보호 담당 역할로 추정, 확인 필요)는 CPI_080108을 통해 `/cpca/targetuser/mng/modifyReg.do` 접근 권한만 받는다. 이 URL은 존재하지 않으므로 내부통제 데이터 노출은 없다. 반대로 정보보호 화면이 실제로 호출하는 `/cpia/targetuser/mng/modifyReg.do`는 TB_COSY_RSC에 없어 권한 검사 대상에서 빠진다(8.1).

### 실제로 존재하는 동작 분기 (같은 Service/Mapper/SQL을 쓰는 화면 간)

| URL / SQL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| `list` SQL | **srchPage = "mng"** (Controller가 서버에서 강제) | CPW_010209 list/search.do, exceldown.do | 상태가 COM_023_005·006·007인 건만, **전 부서** 조회 | Controller.java:L53, L115, Mapper XML:L52-54 |
| `list` SQL | srchPage ≠ "mng" (기본 "") | CPS_010202 `/cpca/targetuser/list.do` (CpcaTargetUserController, 상속 list) | 로그인 사용자 부서(sdeptId)·등록자·수정자·담당자 문자열에 suserId 포함인 건만 (전 상태) | Mapper XML:L55-57, CpcaTargetUserController.java(list 오버라이드 없음) |
| `list` SQL | srchPage 요청 파라미터 | CPS_010202 | **srchPage는 CommonVO의 바인딩 가능 필드** → 현업 사용자가 `srchPage=mng`를 보내면 관리자 조회 범위(전 부서 005~007)로 바뀜 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L38, L377-379 |
| `list` SQL | 세션 VO의 srchPage | CPW_010209 → CPS_010202 (같은 세션) | 두 Controller가 같은 세션 속성명 `cpcaTargetUserVO`를 쓰므로, 관리 화면에서 srchPage=mng가 들어간 VO가 세션에 남은 상태로 현업 화면 search.do(addReference 미호출)를 호출하면 관리자 범위가 그대로 적용될 수 있음 (확인 필요) | Controller.java:L33, CpcaTargetUserController.java:L22, GenericController.java:L143-151 |
| `list` SQL | srchSttusCdId 선택지 | CPW_010209 | 화면 콤보를 COM_023_005/006/007로 필터 | CpcaTargetUserMngList.jsp:L19 |
| `updateSttus` (서비스) | sttusCdId = COM_023_006 (반려) | CPW_010209 view → updateSttus.do | 결재 반려(sanctnReturn) → 기안자(UPD_USER_ID)에게 CPW_216 알림 → 상태·승인의견·승인자 저장 | ServiceImpl.java:L207-217, L226 |
| `updateSttus` (서비스) | sttusCdId = COM_023_007 (승인) | CPW_010209 | 같은 부서의 기존 지정자(APPN_AT='Y') 종료(END_DT) → 이 건 APPN_AT='Y' → 상태 저장. 결재 모듈 호출 없음 | ServiceImpl.java:L220-226, Mapper XML:L171-178 |
| `updateSttus` (서비스) | 그 외 값 | (화면 없음) | 분기 없이 상태만 변경. 서버가 허용 값 검증 안 함 | ServiceImpl.java:L226 |
| `updateSttus` SQL | sttusCdId ∈ {006, 007} | 위 두 경우 + sanctnAfterCall | 006/007일 때만 CONFM_OPN·CONFM_DT·CONFM_USER_ID 기록, APPN_AT은 항상 NVL(appnAt,'N')로 덮어씀 | Mapper XML:L158-168 |
| ajaxConfmAll.do | sttusCdId (화면은 007 고정) | CPW_010209 | appnAt = (007 ? Y : N) 로 각 건 상태 변경 후 **sttusCdId와 무관하게** 같은 부서 기존 지정자 종료 | CpcaTargetUserMngList.jsp:L41, L134, ServiceImpl.java:L230-246 |
| userCreate | 호출 경로(화면/배치) | CPW_010209 userCreate.do, 배치 CPW_00001 | 로직 동일. 화면은 로그인 ID가 RGS_USER_ID로, 배치는 로그인 정보가 없어 suserId=""(NULL) 저장 | Controller.java:L93-111, CpcaPlanBatchController.java:L102, CommonUtil.java:L37-44 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetuser/CpcaTargetUserMngController.java, ServiceImpl = .../cpca/targetuser/CpcaTargetUserServiceImpl.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpca/targetuser/CpcaTargetUserMng*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcaTargetUserMngController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 2개(CpcaTargetUserMngList, CpcaTargetUserMngView)는 React로 별도 전환 (JSP→React 요구사항 정의서 참조). View는 공통 결재 include(/sanctn/incSanctn.do)와 첨부 목록(/file/fileList.do) 포함 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcaTargetUserMngController(142줄), 그리고 이 Controller가 직접 쓰는 CpcaTargetUserService(23줄), CpcaTargetUserServiceImpl(263줄), CpcaTargetUserMapper(41줄), CpcaTargetUserVO(356줄, CpcaTargetDeptVO 상속), CpcaTargetUserMapper.xml(310줄, SQL 16개), validator/cpca/targetuser/CpcaTargetUserMng.xml(19줄), JSP 2개 |
| 제외 범위 | CpcaTargetUserController(CPS_010202 — Service 공유, 별개 프로그램), CpiaTargetUserMngController(CPI_080108 실제 화면 — 별개 프로그램), 공통 결재(com.tyli.cpms.cosy.sanctn)·첨부·알림(TrsmUtil), CpcaTargetDept(의존) |
| 전환 원칙 | 승인·반려·일괄승인·자동지정 업무 로직은 유지하고 프레임워크만 전환. Service는 CPS_010202·배치와 공용이므로 관리자 기능과 현업 기능의 조회 범위를 서버에서 분리 |
| 전제 조건 | DB 스키마(TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER) 변경 없음 |
| 제약 사항 | CPW_010209 관리, CPS_010202 등록·상신(결재 콜백), 배치 CPW_00001 자동지정을 동시에 검증해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS / eGovFrame 실행환경 라이브러리 |
| 담당자 관리(TARGET_USER_MNG) | 대상부서별 준법담당자 지정 요청 1건(MUI_ 채번). 하위에 담당자(TARGET_USER) N명 |
| 지정여부(APPN_AT) | Y이면 현재 유효한 지정. 승인 시 같은 부서의 이전 Y 건은 N + END_DT 기록 |
| 상태(STTUS_CD_ID, COM_023) | 003 상신, 005 승인요청(관리부서 승인 대기), 006 반려, 007 승인/완료 (명칭은 화면 버튼·소스 주석 기준, 코드 테이블 원본 미확인 — 확인 필요) |
| 자동지정(userCreate) | 대상부서의 자동지정 직책(TB_CPCA_TARGET_DEPT_RSP) 보유자를 준법담당자로 자동 생성 |
| srchPage | CommonVO 검색 필드. "mng"이면 관리자 조회 범위 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1, javax.annotation.Resource | jakarta.* | 변경 | Controller.java:L7-8, ServiceImpl.java:L5-6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | XMLAGG/XMLELEMENT 사용 |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpcaTargetUserVO.class)` (Controller.java:L33). **CpcaTargetUserController도 같은 타입·같은 이름으로 선언** → 세션 VO 공유(위 분기 표). 상세 화면에서 읽은 sanctnId·updUserId가 form에 없는데도 updateSttus에서 쓰이는 것은 세션 VO 덕분(ServiceImpl.java:L210, L212, CpcaTargetUserMngView.jsp:L9-12) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpca.targetuser | 준법담당자 관리(Mng, 관리부서) + 준법담당자 등록(현업) | 6 | Mng Controller만 이 문서 범위, Service 등은 공유 |
| com.tyli.cpms.cpia.targetuser | 정보보호 점검담당자 (복제 구조) | - | 별개 프로그램 |
| com.tyli.cpms.cpca.targetdept | 대상부서 (Mapper 직접 주입) | - | 의존 대상 |
| com.tyli.cpms.cosy.generic / cosy.sanctn / cosy.util.TrsmUtil | 공통 CRUD 베이스 / 결재 / 알림 | - | 사용 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 825줄 (범위 내) | Mng Controller 142, Service 23, ServiceImpl 263, Mapper 41, VO 356 |
| Controller 수 / URL 수 | 1 / 직접 선언 2개(ajaxConfmAll, userCreate) + 오버라이드 2개(list/search, exceldown) + 상속 URL 25개 | 화면 실사용 7개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 16 (select 6, insert 4, update 4, delete 2) | 이 Controller 경로에서 쓰는 것 11개 (6.2) |
| JSP 수 | 2 | MngList, MngView |
| 배치 Job 수 | 0 (직접) / 1 (간접: CPW_00001이 userCreate 호출) | 9장 |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | Controller.java:L28-29, ServiceImpl.java:L16-17 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpcaTargetUserMapper.java:L8-9 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 | PageHelper 또는 직접 페이징 | 최신 | 대체 | Controller.java:L54 |
| 4 | Apache POI (XSSF) | 미확인 | 엑셀 다운로드(ExcelUtil.excelDownload) | POI 최신 (SXSSF) | 최신 | 변경 | Controller.java:L132 |
| 5 | commons-validator | 미확인 | 반려 의견 검증(화면만 사용) | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpca/targetuser/CpcaTargetUserMng.xml |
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
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 승인의견(confmOpn) 입력 | 출력 이스케이프(React) | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(com.tyli.cpms) | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | updateSttus·confmAll·userCreate 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | secured-object-config sqlRolesAndUrl (TB_COSY_RSC 기반 regex) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-133 |
| context-properties.xml | propertiesService `sanctnLogicAt` | 결재 진행·완료 문서 저장 차단 여부 | application.yml | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L116 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView | 뷰·JSON | @RestController | 제거 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ca.targetUser.info | "준법 담당자" | 엑셀 파일명·제목, 담당자 목록 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1436 |
| message-common.properties | cpw.ca.targetUser.msg.noCheckTarget | "승인 대상을 선택하세요." | 일괄승인 화면 검증 | messages.properties | message-common.properties:L1450 |
| message-common.properties | cpw.ca.targetUser.msg.noSttus | "일괄 승인할 수 없는 상태입니다." | 정의만 있고 서버 사용 없음 | messages.properties | message-common.properties:L1452 |
| message-common.properties | cpw.ca.targetUser.msg.confirmUserAtmcCreate | 자동지정 확인 문구 | 화면 confirm | messages.properties | message-common.properties:L1453 |
| message-common.properties | cpw.ca.targetUser.* (라벨) | - | **CPS_010202 화면(CpcaTargetUserList/View/Regist)도 같은 키 사용** | 키 유지 | CpcaTargetUserList.jsp, CpcaTargetUserRegist.jsp |
| INSERT_CPSOL_BASIS.sql | TRSM_KND CPW_216 | "준법담당자 등록 반려 알림" | 반려 알림 양식 | DB 유지 | INSERT_CPSOL_BASIS.sql:L199, L338 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcaTargetUserVO, CpcaTargetUserService> | 상속 (filePath "/cpca/targetuser/", 접두어 "CpcaTargetUserMng") | Controller.java:L34-38 | 상속 URL + list/exceldown/addViewReference 오버라이드 | 상속 제거, 실사용 기능만 REST | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L21, GenericServiceImpl.java:L27 | insert/update/delete/updateSttus 오버라이드, sanctnAfterCall 구현 | 상속 제거, 결재 연동은 명시적 호출로 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpcaTargetUserMapper.java:L12-13 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 사용 | ServiceImpl.java:L70, L147, L188-200, L250-261 | 목록·파라미터 맵 | DTO | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L69, L74, L96, L101, L118-128 | 메시지·엑셀 라벨 | MessageSource | 하 |
| BaseException / EgovBizException | throws / catch | Controller.java:L57-61, L75-79, L102-106, ServiceImpl.java:L174-178 | 예외 삼킴(Controller), 재포장(sanctnAfterCall) | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 사용 | Controller.java:L54-55 | 페이징 | 페이징 DTO | 하 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO.suserId = CommonUtil.getUserId() (CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44) | CONFM_USER_ID, RGS/UPD_USER_ID | SecurityContextHolder 유틸 (배치용 시스템 사용자 정의) | 중 |
| 다른 업무 Mapper 직접 주입 | @Resource | ServiceImpl.java:L23-24 (CpcaTargetDeptMapper) | 자동지정 대상부서 조회 | 대상부서 서비스 메서드 호출 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | 반려 시 sanctnReturn, 결재 진행 콜백 sanctnAfterCall, View의 결재선 표시 include | 결재 모듈 API 명시 호출 (10장) | ServiceImpl.java:L146-179, L210, CpcaTargetUserMngView.jsp:L15-17 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) | Y | 반려 알림 CPW_216 비동기 발송 | @Async 또는 이벤트 | ServiceImpl.java:L212-216, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43, L67-77, L92 |
| 첨부파일 | FileService, /file/fileList.do | Y | View에서 첨부 목록 표시(조회만) | 공통 첨부 API | CpcaTargetUserMngView.jsp:L45-47 |
| 공통코드 태그 | ct:comm | Y | 상태 콤보(COM_023, 005/006/007 필터) | 공통코드 API | CpcaTargetUserMngList.jsp:L19 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통) | 발주 기관 확인 필요 |
| CPW/CPI 통합 여부 | 업무 구분 파라미터로 통합 / 현행처럼 분리 | 미결 — 현재 소스는 완전 분리(파라미터 없음). 통합 시 테이블(TB_CPCA_*/TB_CPIA_*)이 달라 업무 구분 → 테이블 라우팅 설계 필요 | 업무 구분 분기 표 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpca/targetuser/CpcaTargetUserMapper.xml | MyBatis | CpcaTargetUserMapper | 16 | XMLAGG(XMLELEMENT(..)).EXTRACT('//text()'), SUBSTR, `\|\|`, NVL, TO_CHAR/TO_DATE, SYSDATE, ROWNUM, INSERT … SELECT | Oracle 유지 시 그대로 이관. XMLAGG는 LISTAGG(… ON OVERFLOW) 대체 검토(문자열 길이 4000 초과 시 차이 확인) | 중 | Mapper XML 전체 |

SQL id별 상세 (이 Controller 경로 사용 여부 표시):

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCA_TARGET_USER_MNG A + TB_COSY_PSN_DEPT_HIST(현재행) + PSN_USER×2 + CODE + 담당자 집계 인라인뷰 | **Mng** list/search/exceldown (srchPage=mng), CPS_010202 list/search | XMLAGG, `\|\|` LIKE | 없음 | srchPage 분기(위 표). 현업 분기의 `TARGET_USER_ID_STR LIKE '%'\|\|suserId\|\|'%'`는 부분 문자열 일치(ID 'A1'이 'A12'에 매칭) | Mapper XML:L5-74 |
| view | select (VO) | 위 + 담당자 수·명 상관 서브쿼리, TARGET_USER_AT(#{suserId}) | **Mng** view.do, CPS_010202 view/modify/modifyReg | XMLAGG | 없음 | | Mapper XML:L76-120 |
| insert | insert + selectKey | TB_CPCA_TARGET_USER_MNG | CPS_010202 insert (Mng 상속 insert.do는 화면 미사용) | `'MUI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(..,5))),0)+1)` | 없음 | | Mapper XML:L122-132 |
| update | update | TB_CPCA_TARGET_USER_MNG | CPS_010202 update | SYSDATE | 없음 | 승인 정보 NULL 초기화 | Mapper XML:L134-150 |
| delete | delete (물리) | TB_CPCA_TARGET_USER_MNG | CPS_010202 delete (Mng 상속 delete.do는 화면 미사용, 권한 미등록) | - | 없음 | | Mapper XML:L152-155 |
| updateSttus | update | TB_CPCA_TARGET_USER_MNG | **Mng** updateSttus.do, ajaxConfmAll.do, sanctnAfterCall(결재 콜백) | SYSDATE | 없음 | 006/007일 때만 승인정보 기록, APPN_AT 항상 덮어씀 | Mapper XML:L158-168 |
| updateBeforeAppnAt | update | TB_CPCA_TARGET_USER_MNG | **Mng** 승인·일괄승인 | SYSDATE | 없음 | 같은 부서의 다른 지정 건 종료 | Mapper XML:L171-178 |
| listTargetUser | select (EgovMap) | TB_CPCA_TARGET_USER + CODE + PSN_USER_HIST(현재행) | **Mng** view.do(addViewReference), CPS_010202 | TO_CHAR(TO_DATE(APPN_DE)) | 없음 | | Mapper XML:L181-203 |
| insertTargetUser | insert | TB_CPCA_TARGET_USER | CPS_010202 insert/update | REPLACE, NVL | 없음 | 배열 길이 일치 가정(ServiceImpl.java:L189-200) | Mapper XML:L205-211 |
| deleteTargetUser | delete | TB_CPCA_TARGET_USER | CPS_010202 update/delete | - | 없음 | | Mapper XML:L213-216 |
| currentUserView | select (VO) | TB_CPCA_TARGET_USER_MNG + 담당자 ID 집계 | **Mng** userCreate | XMLAGG ORDER BY, **MAX(TARGET_MNG_ID) 문자열 비교** | 없음 | 'MUI_9' > 'MUI_10'으로 판정 → APPN_AT='Y'가 2건 이상이면 최신 건을 못 고름 (결함 의심) | Mapper XML:L220-241 |
| targetUserView | select (VO) | TB_CPCA_TARGET_DEPT + _RSP + PSN_USER_HIST(재직 COM_003_001, 현재행) | **Mng** userCreate | XMLAGG ORDER BY | 없음 | 자동지정 기준 담당자 ID 문자열 | Mapper XML:L244-261 |
| targetUserMngKeyView | select (VO) | TB_CPCA_TARGET_USER_MNG | **Mng** userCreate | MAX(TO_NUMBER(SUBSTR)) | 없음 | 채번(6.4) | Mapper XML:L264-267 |
| insertMngAuto | insert | TB_CPCA_TARGET_USER_MNG | **Mng** userCreate | SYSDATE | 없음 | 상태 COM_023_007·APPN_AT Y·CONFM_DT=SYSDATE 즉시 완료 | Mapper XML:L270-276 |
| insertTargetUserAuto | insert … select | TB_CPCA_TARGET_USER ← TARGET_DEPT_RSP × PSN_USER_HIST | **Mng** userCreate | **ROWNUM + ORDER BY** | 없음 | ROWNUM은 ORDER BY 전에 부여 → SORT_SN이 USER_ID 순서와 다를 수 있음. 구분코드 'CPW_203_002'(부) 하드코딩 | Mapper XML:L279-298 |
| updateBeforeAppnAtAuto | update | TB_CPCA_TARGET_USER_MNG | **Mng** userCreate | SYSDATE | 없음 | 해당 관리ID만 종료 | Mapper XML:L301-308 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-19). 상속 URL save.do / ajaxSave.do / ajaxDuplChk.do는 호출 시 BindingException → Controller가 삼키고 실패 메시지.
- **SQL Injection 위험 (`${}`)**: Mapper XML `${}` 사용 0건. validator XML의 `${var:maxByte}`는 commons-validator 치환자로 SQL과 무관(CpcaTargetUserMng.xml:L11).
- **잠재 위험 (확인 필요)**: 목록 정렬 헤더 `orderNm="TARGET_DEPT_NM"` 등이 CommonVO 정렬값 → PageBounds → ORDER BY에 삽입. 인터셉터 소스 부재로 이스케이프 여부 확인 불가 (CpcaTargetUserMngList.jsp:L70-76, GenericController.java:L792-806).
- 연관(범위 외): CpcaTargetDeptMapper.list (CpcaTargetDept_pgm_request.md 6.2 list) — 자동지정 대상부서 조회에 사용.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, *Impl.* | updateSttus(결재 반려 + 상태변경), confmAll(N건 × 2문), userCreate(대상부서 전체 루프) 각각 1 트랜잭션 | @Transactional | userCreate 중 한 부서 실패 시 전체 롤백 — 유지 여부 결정 |
| 어노테이션 | GenericServiceImpl @Transactional (중복) | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 결재 콜백 | sanctnReturn → sanctnProcs → 리플렉션으로 sanctnAfterCall → mapper.updateSttus, 이어서 Mng의 mapper.updateSttus | 같은 트랜잭션 내 같은 행 2회 갱신 (최종값은 Mng의 006) | 결재 모듈 이벤트로 명시화하고 최종 상태 일치 검증 | ServiceImpl.java:L210, L226, SanctnServiceImpl.java:L536-541, L692-705 |
| 알림 | TrsmUtil.start() 별도 스레드 | 트랜잭션 밖. 롤백돼도 알림은 발송될 수 있음 | 커밋 후 이벤트(@TransactionalEventListener AFTER_COMMIT) | ServiceImpl.java:L214-216 |
| 배치 | CpcaPlanBatchController(비 Impl)에서 batchInsert와 userCreate를 각각 호출 | 서로 다른 트랜잭션 | 유지, 실패 처리 정의 | CpcaPlanBatchController.java:L99-102 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 담당자 관리 ID | selectKey(insert) / targetUserMngKeyView(자동지정) — `'MUI_' || MAX(숫자부)+1` | TB_CPCA_TARGET_USER_MNG | 화면 자동지정과 배치가 동시에 돌면 PK 중복 가능(락 없음). 시퀀스 또는 채번 테이블, 'MUI_' 형식 유지 |
| 담당자 정렬순서 | 수동: 배열 인덱스+1, 자동: ROWNUM | TB_CPCA_TARGET_USER | 자동은 ORDER BY 후 번호 부여(ROW_NUMBER)로 정정 여부 결정 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpca/targetuser/mng/*")` (Controller.java:L32). 뷰 규칙: `tilessub` + filePath `/cpca/targetuser/` + `CpcaTargetUserMng{List|View|Regist}` (Controller.java:L37, GenericController.java:L84-91, L836-843). **CpcaTargetUserMngRegist.jsp는 존재하지 않음** (jsp/cpca/targetuser 목록 확인).

**(A) 화면에서 실제 호출하는 URL (CPW_010209)**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** list | /cpca/targetuser/mng/list.do | GET/POST | String(뷰) | CpcaTargetUserMngList (srchPage=mng 강제) | 메뉴 진입, userCreate 후 리다이렉트 | GET /api/cpca/target-user-assignments/manage?appnAt&sttusCdId(005\|006\|007)&srchTy(sj\|cn\|dm)&srchWrd&page&size | 변경 | Controller.java:L46-64 |
| **오버라이드** search | /cpca/targetuser/mng/search.do | GET/POST | String(뷰) | 동일 | MngList.jsp:L33, L137, MngView.jsp:L74 | 위와 동일 | 변경 | Controller.java:L46 (부모 매핑 상속, GenericController.java:L143) |
| 상속 view (+addViewReference) | /cpca/targetuser/mng/view.do | GET/POST | String(뷰) | CpcaTargetUserMngView (vo + ulist 담당자 목록) | MngList.jsp:L115, updateSttus 후 리다이렉트 | GET /api/cpca/target-user-assignments/{targetMngId} (담당자 목록·결재선·첨부 포함) | 변경 | GenericController.java:L203-218, Controller.java:L40-44 |
| 상속 updateSttus (+서비스 오버라이드) | /cpca/targetuser/mng/updateSttus.do | POST | ModelAndView(Redirect) | 반려(006)/승인(007) 처리 → redirect view.do + Flash. **서버 검증 없음** | MngView.jsp:L76-78, L126-134 | POST /api/cpca/target-user-assignments/{id}/approve, /reject (body: confmOpn — 반려 시 필수 1000byte) | 변경 | GenericController.java:L378-395, ServiceImpl.java:L205-227 |
| **추가** ajaxConfmAll | /cpca/targetuser/mng/ajaxConfmAll.do | POST | jsonView | {resultCd, message} | MngList.jsp:L119-140 | POST /api/cpca/target-user-assignments/approve-bulk (body: [{targetMngId, targetDeptId}]) — 서버에서 상태 005만 허용 | 변경 | Controller.java:L66-83, ServiceImpl.java:L230-246 |
| **추가** userCreate | /cpca/targetuser/mng/userCreate.do | GET/POST | ModelAndView(Redirect) | 자동지정 실행 → redirect list.do + Flash | MngList.jsp:L144-148 | POST /api/cpca/target-user-assignments/auto-assign (배치와 같은 서비스 메서드) | 변경 | Controller.java:L93-111, ServiceImpl.java:L55-143 |
| **오버라이드** exceldown | /cpca/targetuser/mng/exceldown.do | GET/POST | void(엑셀) | srchPage=mng, 7컬럼 | MngList.jsp:L43 | GET /api/cpca/target-user-assignments/manage/excel | 변경 | Controller.java:L113-133 |

- 화면 공통 include: `/sanctn/incSanctn.do`(결재선), `/file/fileList.do`(첨부), `/goPagination.do` (MngView.jsp:L15-17, L45-47, MngList.jsp:L106) — 공통 프로그램 소관(Sanctn_pgm_request.md 등).

**(B) CPI_080108 권한 등록 URL**

| URL | 상태 | 비고 | TO-BE |
|---|---|---|---|
| /cpca/targetuser/mng/modifyReg.do | **핸들러 없음** (Controller에 매핑 없음, 클래스 패턴 `/mng/*`만 일치) | RSC CPI_080108_09. `/cpia/...` 오기 추정. 정보보호 변경등록은 CpiaTargetUserMngController가 처리 | 만들지 않음. 권한 데이터 정정(CPI_080108_09 → /cpia/targetuser/mng/modifyReg.do) |

**(C) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| regist.do, modify.do | 등록/수정 화면 | 뷰 CpcaTargetUserMngRegist.jsp 없음 → 오류 | 제거 |
| insert.do, update.do | 입력/수정 | **동작함** — 서비스 오버라이드로 담당자 저장, 결재 공통 처리(sanctnVriablNm 있으면) 수행. 검증 폼은 cpcaTargetUserVO(CPS용) | 제거 |
| delete.do, ajaxDelete.do | 삭제 | **동작함 (담당자+관리 물리 삭제)**, URL 권한 미등록 | 제거, 즉시 차단 권장 |
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do | 목록 | 동작하지만 srchPage 강제 없음 → 요청자 기준 현업 범위 또는 파라미터로 관리자 범위 | 제거 |
| ajaxView.do | 상세 | 동작 | 제거 |
| ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do | 입력/수정/상태 | 동작 (ajaxUpdateSttus는 승인 분기 포함 서비스 실행), 권한 미등록 | 제거 |
| save.do, ajaxSave.do, ajaxDuplChk.do | 저장/중복 | XML id 없음 → 실패 | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 미설정 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpca/targetuser/mng/{동작}.do | /api/cpca/target-user-assignments/manage(관리자) + 동작 하위 리소스(approve, reject, approve-bulk, auto-assign) |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes (상세 값이 세션에서 넘어옴) | JSON DTO, 경로 변수 id. 서버가 DB에서 sanctnId·기안자를 다시 조회 |
| 응답 형식 | Tiles JSP, Redirect+Flash, jsonView | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds | page, size |
| 업무 구분 | 없음(패키지 분리) | 통합 시 `/api/{biz}/target-user-assignments` 또는 쿼리 파라미터 bizSe(CPW/CPI) — 5.3 미결 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴ID 세션 저장, SysLog 저장 | *.do | HandlerInterceptor/AOP | dispatcher-servlet.xml:L40 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 → suserId·sdeptId·srchPage·appnAt·sanctnId 등 모든 필드 바인딩 | 이 Controller | DTO로 제한 | Controller.java:L135-140 |
| @SessionAttributes | 세션 | VO 세션 보관, CpcaTargetUserController와 이름 공유 | 이 Controller | 제거 | Controller.java:L33 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | 목록 실패 시 빈 목록, 처리 실패 시 resultCd=F/Flash 메시지 (Controller.java:L57-61, L75-79, L102-106) | 예외 전파 + 공통 처리 |
| 결재 예외 | sanctnProcs 실패 시 EgovBizException(ERROR_CD 메시지) → 화면 Flash로 노출 | 업무 예외 코드화 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | exceldown 오버라이드, srchPage=mng, ExcelUtil.excelDownload(POI XSSF). 컬럼 7개: targetDeptNm, targetMngSj, targetUserNmStr, appnAt, confmDt, endDt, sttusCdNm | 현재 조건 전체 (페이징 없음) | POI SXSSF 스트리밍 (Controller.java:L113-133) |
| 첨부파일 | 조회만 (View include /file/fileList.do, unityId) — 업로드는 CPS_010202 | - | 공통 첨부 API |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 승인·반려 시 서버가 id로 현재 상태·sanctnId·기안자를 조회 |
| 화면 상태 제어 | 체크박스(005만 활성), 승인·반려 버튼(005만 표시)은 화면 제어 — TO-BE는 서버 상태 검증 + 응답에 가능 동작(actions) 제공 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml:L26-99 |
| URL 권한 등록 (CPW_010209) | TB_COSY_RSC CPW_010209_01~07: list, search, view, ajaxConfmAll, updateSttus, exceldown, userCreate. MENU_RSC 01~07 연결 | REST 경로별 권한 재매핑 | MENU SQL:L508-514, L1883-1889 |
| URL 권한 등록 (CPI_080108) | CPI_080108_09만 이 Controller 경로(`/cpca/targetuser/mng/modifyReg.do`) — 핸들러 없음 | 권한 데이터 정정, 이 프로그램에 CPI 권한 부여 안 함 | MENU SQL:L726, L2106 |
| 역할 | CPW_010209(COM_005_002): ROLE_ADMIN·MANAGE·CNFIT / CPI_080108(COM_005_003): 위 + ROLE_INFPT | 동일 | MENU SQL:L3112-3123, L3134-3152 |
| **미등록 URL** | delete.do, ajaxDelete.do, insert.do, update.do, ajaxUpdateSttus.do, ajaxList.do 등 상속 URL은 TB_COSY_RSC에 없음 → sqlRolesAndUrl 보호 대상에서 빠짐 (확인 필요: 미매칭 URL 기본 정책). 특히 delete.do는 담당자 지정 이력을 물리 삭제 | 모든 API 명시 권한, 기본 거부 | context-security.xml:L104-133 |
| **CPI 측 반대 결함** | 정보보호 화면이 호출하는 `/cpia/targetuser/mng/modifyReg.do`는 RSC에 없음(오기로 `/cpca/...`가 등록) → CPI 변경등록 URL이 권한 검사 밖 | 권한 데이터 정정 (CpiaTargetUserMng 문서와 함께) | CpiaTargetUserMngView.jsp:L50, MENU SQL:L726 |
| 세션 사용자 | CONFM_USER_ID·RGS_USER_ID = VO 생성 시 CommonUtil.getUserId(). 배치에서는 "" | 서버 인증 정보, 배치는 시스템 사용자 ID | CommonVO.java:L126, CommonUtil.java:L37-44 |
| **사용자 ID 위조 가능성** | DISALLOWED_FIELDS 빈 배열 + CommonVO.setSuserId public → updateSttus/ajaxConfmAll에서 `suserId` 파라미터로 승인자(CONFM_USER_ID) 변조 가능 (확인 필요: 바인딩 순서) | DTO에서 제외 | Controller.java:L135-140, CommonVO.java:L581-583, Mapper XML:L164 |
| **조회 범위 우회** | srchPage가 바인딩 가능 → CPS_010202 현업 사용자가 `srchPage=mng`로 관리자 범위(전 부서) 조회. 세션 VO 공유로도 범위가 섞일 수 있음 | 조회 범위는 서버가 권한으로 결정, 관리자/현업 API 분리 | 분기 표, CommonVO.java:L38 |
| **화면 제어만 있는 검증 ①** | 일괄승인은 상태 005 행만 체크박스 활성 — 서버는 상태 확인 없이 승인 처리, 반려·완료 건도 재승인 가능 | 서버에서 현재 상태=005 검증 | MngList.jsp:L84-91, ServiceImpl.java:L230-246 |
| **화면 제어만 있는 검증 ②** | 승인·반려 버튼은 상태 005일 때만 표시 — 서버 updateSttus는 상태 전이 검증 없음 | 상태 전이 규칙 서버 구현 | MngView.jsp:L76-79 |
| **화면 제어만 있는 검증 ③** | 반려 의견 필수(1000byte)는 JS validator만 — 상속 updateSttus는 validateCheck를 호출하지 않음 | Bean Validation | MngView.jsp:L3, L7, L129, CpcaTargetUserMng.xml:L9-16, GenericController.java:L378-395 |
| 데이터 권한 | 관리자 범위는 전 부서 | 요건 확인 필요 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper XML `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] XSS: MngList.jsp:L81 `fn_view('${r.targetMngId}')` — 이스케이프 없이 JS 문자열 출력(ID는 MUI_ 채번값이라 위험 낮음). MngView.jsp:L109 `${r.targetUserIdArr}`는 listTargetUser 결과에 없는 키(빈 값) — 표시용 id 결함
- [ ] CSRF: 상태 변경 URL(userCreate, updateSttus)이 GET도 허용(@RequestMapping 메서드 미지정)
- [ ] 미등록 URL(delete.do 등) 권한 우회 (8.1)
- [ ] suserId·srchPage 바인딩 (8.1)
- [ ] 오류 메시지에 예외 문구 노출 (GenericController.java:L971-982)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| (간접) 자율점검 정기 월별 점검계획 생성 CPW_00001 | 사내 배치 등록(bean cpcaPlanBatchController.execute) → cpcaPlanService.batchInsert 후 **CpcaTargetUserService.userCreate()** | 배치 스케줄 행(L450: '01','03','00') — 의미 확인 필요 | 자동지정 Y 대상부서 전체에 대해 현재 지정자와 직책 기준 담당자를 비교, 다르면 기존 지정 종료 후 새 지정(상태 007, 즉시 완료) 생성 | TB_CPCA_TARGET_DEPT(_RSP), TB_COSY_PSN_USER_HIST, TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER | 예외 시 userCreate 트랜잭션 전체 롤백, 재시작 정의 없음 (확인 필요) | userCreate를 화면·배치 공용 서비스로 유지. 배치 실행자 ID 정의, 화면 수동 실행과 동시 실행 방지(락/ShedLock) | CpcaPlanBatchController.java:L38-102, INSERT_CPSOL_BASIS.sql:L441, L450 |

이 패키지 자체에는 @Scheduled, Quartz, JobLauncher 사용 없음 (검색 결과 0건).

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 (반려) | com.tyli.cpms.cosy.sanctn | 호출 | Java 서비스 | 반려(006) 시 `sanctnService.sanctnReturn(request, sanctnId, "")` → sanctnProcs(처리코드 COM_010_005, 알림 true) → 결재종류 CPW_00207의 사후처리 Bean `CpcaTargetUserServiceImpl.sanctnAfterCall`을 리플렉션 호출. sanctnId는 세션 VO에서 옴 | 이벤트 | 결재 모듈 API를 명시 호출, sanctnId는 DB에서 조회. 반려 의견을 결재 의견(sanctnOpnCn)에도 넘길지 결정(현재 "") | ServiceImpl.java:L207-210, SanctnServiceImpl.java:L531-541, L692-705, INSERT_CPSOL_BASIS.sql:L65 |
| 사내 결재 모듈 (사후 콜백) | com.tyli.cpms.cosy.sanctn | 수신(콜백) | 리플렉션 | sanctnAfterCall: 결재상태 COM_011_001~005 → 업무상태 COM_023_001~005 매핑 후 mapper.updateSttus (appnAt 미설정 → APPN_AT='N'). CPS_010202 상신 결재 진행 시와 CPW_010209 반려 시 모두 실행 | 이벤트 | 결재 상태 변경 이벤트 리스너로 전환, 매핑표 유지 | ServiceImpl.java:L146-179 |
| 사내 결재 모듈 (승인) | - | - | - | **승인(007)·일괄승인은 결재 모듈을 호출하지 않음** — 결재 문서 상태와 업무 상태가 독립 | - | 업무 규칙 확인 후 유지/연동 결정 | ServiceImpl.java:L220-224, L230-246 |
| 반려 알림 | 사내 알림(TrsmUtil, 양식 CPW_216) | 송신 | 별도 스레드 | 수신자 = entity.getUpdUserId()(세션 VO의 최종 수정자), 발신자 = suserId | 이벤트 | 커밋 후 비동기 이벤트 | ServiceImpl.java:L211-216, INSERT_CPSOL_BASIS.sql:L199, L338 |
| HTTP·외부 시스템 | - | - | - | 해당 없음 (HttpURLConnection/RestTemplate 사용 없음, 검색 결과 0건) | - | - | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg / getExceptionMsg (Controller.java:L58-60, L76-78, L103-105) | SLF4J, 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor SysLog | 감사 로그 이관 |
| 지정 이력 | 담당자 지정 건은 APPN_AT·END_DT로 이력 보존(물리 삭제는 CPS_010202 delete) | 유지 (감사 요건 확인 필요) |
| 배치 로그 | CpcaPlanBatchController LOG.info 시작·종료 | 자동지정 처리 건수 로그 추가 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse, WAR, 수동 (공통 기준선) | 시스템 공통 문서 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 관리자 목록(행마다 담당자 XMLAGG 집계) 응답 시간 | AS-IS 이하 | API 비교·부하 테스트 |
| NF-002 | 정합성 | 자동지정 결과(종료 건, 신규 건, 담당자 행)가 AS-IS와 같음 | 100% 일치 | 직책 변경·퇴직·신규 시나리오 비교 |
| NF-003 | 호환 | CPW_010209 관리, CPS_010202 등록·상신, 배치 자동지정 동시 동작 | 시나리오 통과 | 통합 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 승인(이전 지정 종료), 반려(결재 반려·알림), 일괄승인, 자동지정 4분기(동일/종료만/신규만/교체) | 주요 분기 100% |
| SQL 결과 비교 | list(srchPage 분기), currentUserView/targetUserView, insertTargetUserAuto 결과 비교 | 100% 일치 |
| API 비교 테스트 | 관리자 목록·상세·엑셀을 AS-IS와 비교 | 데이터 일치 |
| 통합 테스트 (공유) | CPS_010202 등록→상신→결재완료(005)→CPW_010209 승인/반려→CPS_010202 조회, 배치 CPW_00001 자동지정, CPI_080108 화면이 이 API에 의존하지 않음 확인 | 시나리오 통과 |
| 보안 점검 | 8.2, srchPage·suserId 변조, 상태 전이 우회 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 실사용 기능(관리자 목록·상세·승인·반려·일괄승인·자동지정·엑셀)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하되 CPS_010202가 쓰는 insert/update/delete 오버라이드와 결재 콜백(sanctnAfterCall)은 기능을 유지한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | egov @Mapper·EgovMap·BaseException·EgovMessageSource를 표준으로 대체하고 메시지 키(cpw.ca.targetUser.*)는 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | CpcaTargetDeptMapper 직접 주입을 대상부서 서비스의 "자동지정 대상 조회" 메서드 호출로 바꾼다 | 5.1, CpcaTargetDept REQ-WEB-011 | TC-EGV-004 | |
| REQ-DAT-001 | 이 Controller 경로의 SQL 11개(list, view, updateSttus, updateBeforeAppnAt, listTargetUser, currentUserView, targetUserView, targetUserMngKeyView, insertMngAuto, insertTargetUserAuto, updateBeforeAppnAtAuto)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 승인 시 같은 부서의 기존 지정 건(APPN_AT='Y')을 N·END_DT로 종료하고 승인 건을 Y로 하는 순서를 한 트랜잭션에서 유지한다 | 6.2, 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 자동지정은 현재 지정자 ID 목록과 직책 기준 ID 목록(정렬 문자열)을 비교해 동일/종료/신규/교체 4분기를 AS-IS와 같이 처리한다 | 9, ServiceImpl.java:L55-143 | TC-DAT-003 | |
| REQ-DAT-004 | currentUserView의 MAX(TARGET_MNG_ID) 문자열 비교 결함을 숫자 비교로 정정하거나 영향 없음을 데이터로 확인한다 | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 담당자 관리 ID(MUI_) 채번을 동시성 안전하게 바꾸고 화면·배치 자동지정 동시 실행을 막는다 | 6.4, 9 | TC-DAT-005 | |
| REQ-DAT-006 | XMLAGG 문자열 집계를 유지하거나 LISTAGG로 바꿀 때 결과(구분자 ', ' / ',')가 같아야 한다 | 6.2 | TC-DAT-006 | |
| REQ-WEB-001 | 관리자 목록 API는 상태 005·006·007만, 전 부서 대상으로 지정여부·상태·검색유형(sj/cn/dm)·검색어·페이징을 지원하며 범위는 클라이언트 파라미터로 바꿀 수 없다 | 분기 표, 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API는 담당자 목록(구분·부서·성명·직책·지정일·겸직·비고)과 결재선·첨부 식별자를 포함한다 | 7.1 view | TC-WEB-002 | |
| REQ-WEB-003 | 반려 API는 반려 의견 필수(1000byte)를 서버에서 검증하고, 결재 반려 → 상태 006 저장 → 기안자 알림(CPW_216, 커밋 후) 순으로 처리한다 | 7.1 updateSttus, 10 | TC-WEB-003 | |
| REQ-WEB-004 | 승인·일괄승인 API는 현재 상태가 005인 건만 처리하고, 그 외 상태는 오류(cpw.ca.targetUser.msg.noSttus)를 반환한다 | 8.1 ①②, 4.3 | TC-WEB-004 | |
| REQ-WEB-005 | 자동지정 API와 배치는 같은 서비스 메서드를 호출하고, 배치 실행자 ID를 정의해 RGS_USER_ID가 비지 않게 한다 | 9 | TC-WEB-005 | |
| REQ-WEB-006 | 관리자 엑셀(7컬럼)을 관리자 범위로 제공한다 | 7.5 | TC-WEB-006 | |
| REQ-WEB-007 | 상속으로 생긴 미사용 URL(regist/modify/insert/update/delete, ajax*, listAll, save, exceldownJxls/Jsp)과 존재하지 않는 modifyReg.do는 만들지 않는다 | 7.1 (B)(C) | TC-WEB-007 | |
| REQ-WEB-008 | **TO-BE API를 업무 공통으로 설계할지 결정**한다: 통합 시 업무 구분(CPW/CPI)을 명시 파라미터로 받아 테이블(TB_CPCA_*/TB_CPIA_*)과 기능(승인·자동지정은 CPW만)을 분기하고, 분리 시 CPI는 CpiaTargetUserMng API로 유지한다 | 업무 구분 분기 표, 5.3 | TC-WEB-008 | |
| REQ-WEB-009 | 관리자 API(CPW_010209)와 현업 API(CPS_010202)를 분리하되 같은 서비스·도메인 규칙(상태 코드, 지정여부)을 공유한다 | 분기 표 | TC-WEB-009 | |
| REQ-SEC-001 | 승인자·등록자 ID는 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | **메뉴별 권한 분리**: 관리자 API는 CPW_010209 권한으로만 허용하고, CPI_080108 권한에는 이 API를 연결하지 않는다. RSC CPI_080108_09를 `/cpia/targetuser/mng/modifyReg.do`로 정정하고 미등록 URL은 기본 거부한다 | 8.1, 공유 현황 | TC-SEC-002 | |
| REQ-SEC-003 | 조회 범위(srchPage)는 서버가 호출 API·권한으로 결정하고 요청·세션 값으로 바꿀 수 없게 한다 | 8.1 조회 범위 우회 | TC-SEC-003 | |
| REQ-SEC-004 | 상태 전이(005→006/007)를 서버에서 검증한다 (화면 버튼·체크박스 제어에 의존하지 않음) | 8.1 ①② | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경 API는 POST로만 허용하고 세션 상태(@SessionAttributes)를 쓰지 않는다. sanctnId·기안자는 DB에서 조회한다 | 7.3, 8.2, 10 | TC-SEC-005 | |
| REQ-INT-001 | 결재 반려 연동과 결재 사후 콜백(결재상태 COM_011_001~005 → 업무상태 COM_023_001~005)을 TO-BE 결재 모듈 인터페이스로 이관하고 최종 상태가 AS-IS와 같아야 한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 시스템 접속 로그(SysLog)와 자동지정 처리 건수를 TO-BE에서도 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — Service/Mapper/VO 공용**: CpcaTargetUserServiceImpl·Mapper·VO를 CPW_010209(관리), CPS_010202(현업 등록·상신), 배치 CPW_00001, 결재 콜백(CPW_00207)이 함께 사용. 관리 화면 요구로 updateSttus·list를 바꾸면 현업 목록 범위, 결재 콜백 상태 매핑, 배치 자동지정이 함께 바뀜 | 상 | 중 | 기능별 서비스 메서드 분리(관리자 조회/현업 조회/상태 전이/자동지정), 4개 경로 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — updateSttus SQL**: 같은 SQL을 승인·반려·일괄승인·결재 콜백이 공유하고 APPN_AT을 항상 덮어씀(NVL(appnAt,'N')). 한쪽에서 appnAt 설정을 빠뜨리면 기존 지정이 해제됨 | 상 | 중 | 상태 전이별 전용 SQL 또는 명시 파라미터 | |
| RSK-003 | **공유로 인한 변경 영향 — 세션 속성명 공유**: 두 Controller가 cpcaTargetUserVO 세션 키를 공유 → 관리 화면의 srchPage=mng가 현업 search.do에 남아 범위가 섞일 수 있음(확인 필요). AS-IS 재현 테스트 결과 차이 원인 | 중 | 중 | TO-BE 무상태 API, 비교 테스트 시 새 세션 | |
| RSK-004 | **공유로 인한 변경 영향 — CPI 권한 데이터**: 매핑서·권한 데이터가 CPI_080108을 이 프로그램과 묶고 있으나 실제 CPI 기능은 별개 프로그램. 권한 이관 시 CPI_080108_09를 그대로 옮기면 CPI 변경등록이 계속 권한 밖에 남거나, 반대로 이 API에 CPI 역할(ROLE_INFPT)이 잘못 부여됨 | 중 | 상 | RSC 정정 후 이관(REQ-SEC-002), CpiaTargetUserMng 문서와 함께 검증 | |
| RSK-005 | **공유로 인한 변경 영향 — 대상부서·직책 데이터**: 자동지정은 TB_CPCA_TARGET_DEPT(_RSP)와 CpcaTargetDeptMapper.list에 의존. 대상부서 프로그램(CPW_010208)에서 list 조건·직책 저장 방식을 바꾸면 자동지정 결과가 바뀜 (CpcaTargetDept_pgm_request.md RSK-001) | 상 | 중 | 자동지정 대상 조회 전용 메서드, 교차 회귀 테스트 | |
| RSK-006 | **공유로 인한 변경 영향 — 메시지 키**: cpw.ca.targetUser.* 라벨을 CPS_010202 화면도 사용 | 하 | 중 | 키 유지 | |
| RSK-007 | 결재 반려 시 같은 행을 sanctnAfterCall과 Mng가 연속 갱신 — TO-BE에서 순서가 바뀌면 최종 상태가 006이 아닌 결재 매핑값이 될 수 있음 | 중 | 중 | REQ-INT-001, 최종 상태 비교 테스트 | |
| RSK-008 | 일괄승인이 상태와 무관하게 이전 지정자를 종료(서버 검증 없음) → 파라미터 조작 시 유효 지정이 해제됨 | 중 | 하 | REQ-WEB-004 | |
| RSK-009 | 미등록 URL(delete.do 등)로 지정 이력 물리 삭제 | 중 | 중 | REQ-SEC-002 | |
| RSK-010 | 화면 자동지정과 배치 동시 실행 시 MUI_ PK 중복·이중 지정 | 중 | 하 | REQ-DAT-005 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | RSC CPI_080108_09 RSC_PTTRN `/cpca/targetuser/mng/modifyReg.do`가 `/cpia/...` 오기인지, 매핑서의 CPI_080108 사용 메뉴 기재를 정정할지 | 공유 현황, 8.1 | 매핑서 작성자·권한 담당 | | 미결 | MENU SQL:L726 |
| 3 | 내부통제·정보보호 담당자 관리를 TO-BE에서 하나의 API(업무 구분 파라미터)로 통합할지, 현행처럼 분리할지 | 5.3, REQ-WEB-008 | 업무 담당·아키텍트 | | 미결 | |
| 4 | COM_023 상태 코드 정식 명칭(001~007)과 결재상태 매핑 규칙 | 1.4, 10 | 업무 담당 | | 미결 | 코드 INSERT 스크립트에 없음 |
| 5 | 승인(007)·일괄승인 시 결재 모듈 연동이 필요한지 (현재 없음) | 10 | 업무 담당 | | 미결 | |
| 6 | 배치 CPW_00001 실행 주기와 실패 시 재처리 정책, 배치 실행자 ID | 9 | 운영팀 | | 미결 | INSERT_CPSOL_BASIS.sql:L450 |
| 7 | egov-security에서 TB_COSY_RSC 미등록 URL의 기본 접근 정책 | 8.1 | 개발팀 | | 미결 | |
| 8 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpcaTargetUserMngController extends GenericController | TargetUserAssignmentManageRestController (/api/cpca/target-user-assignments/manage, approve, reject, approve-bulk, auto-assign) |
| CpcaTargetUserServiceImpl extends GenericServiceImpl (관리·현업·배치·결재 콜백 혼재) | TargetUserAssignmentService (@Service, @Transactional): searchForManager / searchForUser / approve / reject / approveBulk / autoAssign / onSanctnStatusChanged |
| CpcaTargetUserMapper (egov @Mapper) | MyBatis @Mapper (상태 전이별 SQL 분리) |
| CpcaTargetUserVO extends CpcaTargetDeptVO (검색·배열·세션사용자·결재 혼재) | 관리자 검색 DTO / 승인·반려 요청 DTO / 일괄승인 DTO / 상세 응답 DTO |
| sanctnService.sanctnReturn + 리플렉션 sanctnAfterCall | 결재 모듈 인터페이스 호출 + 결재 상태 이벤트 리스너 |
| TrsmUtil Thread | 커밋 후 비동기 알림 이벤트 |
| Tiles 뷰 | React 화면 |
| validator/cpca/targetuser/CpcaTargetUserMng.xml | Bean Validation (반려 의견) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovMap, EgovUserDetailsHelper(간접)
- [x] import javax.servlet, javax.annotation.Resource (Controller L7-8, ServiceImpl L5-6)
- [x] `${` 검색: Mapper XML 0건
- [x] Oracle 종속: XMLAGG/XMLELEMENT/EXTRACT, ROWNUM, NVL, SYSDATE, TO_CHAR/TO_DATE, `||`, INSERT…SELECT
- [x] 뷰 반환: list/view (regist 뷰 JSP 없음)
- [x] 배치: 직접 0건, 간접 1건(cpcaPlanBatchController → userCreate)
- [x] 결재: sanctnReturn, sanctnAfterCall(CPW_00207)
- [x] 업무 구분 파라미터: 없음 (CPI는 cpia 패키지로 분리)
- [x] 다른 Controller와 Service 공유: CpcaTargetUserController(CPS_010202)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 권한 데이터(RSC CPI_080108_09) 정정 여부 확정, CPW/CPI 통합·분리 결정
2. TargetUserAssignment DTO·Mapper 이관 (상태 전이별 SQL 분리, 채번 방식 결정)
3. TargetUserAssignmentService 작성 (관리자/현업 조회 분리, 승인·반려·일괄승인 상태 검증, 자동지정, 결재 콜백)
4. 관리자 REST Controller 작성, 대상부서 서비스 메서드 연동, 배치가 같은 자동지정 메서드 호출
5. CPS_010202 등록·상신·결재 → CPW_010209 승인/반려 → 배치 자동지정 통합 회귀 테스트, CPI_080108 화면 비의존 확인
