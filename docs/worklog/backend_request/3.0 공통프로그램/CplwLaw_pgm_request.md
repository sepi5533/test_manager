# CplwLaw 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 6개)

화면-프로그램 매핑서 3장 No.5. 법규 마스터(TB_CPLW_LRG)와 조문·부칙·별표·개정문을 조회하는 Controller(`/cplw/law/*`)를 **법무지원(법규 등록현황·법규조회)** 메뉴는 진입 화면으로, **사규 관리** 메뉴 4개는 팝업(법규 전문보기, 법규 선택)으로 씁니다. 같은 패키지의 CplwLrgController(`/cplw/lrg/*`)와 CplwLrgIfController(`/cplw/lrgif/*`)도 이 프로그램의 Service·VO를 함께 씁니다(별개 프로그램, 의존 관계만 기술).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040302 | 법무지원 > 법령관리 > 법규 등록현황 | 관리부서 CPW (COM_005_002) | 진입 | `/cplw/law/list.do`(진입), search.do, exceldown.do, view.do, modify.do, update.do, lawAllPopupView.do(팝업) | 메뉴 / CplwLawList.jsp:L57, L67, L115-118, L149-158, CplwLawView.jsp:L56-57, CplwLawRegist.jsp:L74, L86 / To-Do 바로가기 IncToDoList.jsp:L193-198 |
| CPS_040302 | 법무지원(현업) > 법령조회 > 법규조회 | 현업 CPS (COM_005_003) | 진입 (조회 전용) | `/cplw/law/list.do`, search.do, exceldown.do, **popup/view.do**(상세 팝업), lawAllPopupView.do | 메뉴 / CplwLawList.jsp:L120-122, L160-164 / IncToDoList.jsp:L199-202 |
| CPS_070301 | 준법활동 관리(현업) > 사규 관리 > 사규등록 | 현업 (COM_005_003) | 팝업 호출 | `/cplw/law/findLaw/list.do`(법규 선택 팝업) → 팝업 내 `/cplw/law/ajaxLawList.do`, `/cplw/law/lawAllPopupView.do` | CpcmRegistRegist.jsp:L311-331, L363-368, CpcmRegistView.jsp:L225, CplwFindLawPopup.jsp:L141 |
| CPM_070302 | 준법활동 관리(현업) > 사규 관리 > 사규검토 | 현업 (COM_005_003, CPM 접두) | 팝업 호출 | `/cplw/law/lawAllPopupView.do` (사규 상세 팝업 /cpcm/regist/popupView.do 안에서도 호출) | CpcmExmntRegist.jsp:L182, CpcmExmntView.jsp:L222, CpcmRegistPopupView.jsp:L200 |
| CPM_070303 | 준법활동 관리(현업) > 사규 관리 > 사규현황 | 현업 (COM_005_003) | 팝업 호출 | `/cplw/law/lawAllPopupView.do` | CpcmSttusView.jsp:L201 |
| CPS_070304 | 준법활동 관리(현업) > 사규 관리 > 사규조회 | 현업 (COM_005_003) | 팝업 호출 | `/cplw/law/lawAllPopupView.do` (+ CpcmRegistPopupView 경유) | CpcmInqireView.jsp:L200, CpcmRegistPopupView.jsp:L200 |

출처(메뉴): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L94(CPW_040302), L231(CPS_040302), L272-276(CPS_070300~CPS_070304). 사규 메뉴의 진입 자원은 `/cpcm/regist|exmnt|sttus|inqire/*`이고 `/cplw/law/*`는 메뉴 자원에 없음 (INSERT_CPSOL_MENU.sql:L1551-1577, L2984-3010). JSP 경로: blueit/cpms/WebContent/WEB-INF/jsp/cpcm/{regist,exmnt,sttus,inqire}/, blueit/cpms/WebContent/WEB-INF/jsp/cocm/layout/IncToDoList.jsp.

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

이 프로그램을 쓰는 6개 메뉴에는 **MENU_PARAM이 없습니다**(INSERT_CPSOL_MENU.sql:L94, L231, L272-276에 MENU_PARAM 컬럼 미지정). 메뉴별 차이는 ① 세션의 메뉴 유형(incMenuTyCdId: 관리부서 COM_005_002 / 현업 COM_005_003), ② 메뉴-자원 매핑, ③ 호출 화면이 넘기는 요청 파라미터로 생깁니다.

| 메뉴ID | 분류 구분값 (메뉴 유형 incMenuTyCdId) | 목록 상세 버튼 동작 | 화면이 넘기는 주요 파라미터 | 서버에서 강제하는 값 | 메뉴-자원 매핑(TB_COSY_MENU_RSC) |
|---|---|---|---|---|---|
| CPW_040302 | COM_005_002 (관리부서) | "마스터" 버튼 → `view.do` (같은 창, 수정 버튼 있음) → modify.do → update.do | 검색: srchBestUpperLrgCtgryId(대분류, 법규분류 레벨1), srchUpperLrgCtgryId(중분류, 레벨2), srchLrgCdId(법규구분 CPW_917), srchReformCdId(제개정구분 CPW_912), srchPrmlgtDtBgnde/Endde(공포일), srchTy(lrgnm/prmlgtNo/up/bup)+srchWrd / 상세: lrgId / 수정: lrgId, srchLrgId, srchLrgCdId, jrsdMiryfcCd/Nm, unityId | 없음 | CPW_040302_01~09 (law list/search/exceldown/view/modify, lrg list/search/exceldown/view) + _10, _11(자원 정의 없음) + COM_000001_11/12(엑셀 업로드) |
| CPS_040302 | COM_005_003 (현업) | "마스터" 버튼 → `popup/view.do` (팝업, 조회 전용) | 검색 파라미터 동일 / 팝업: lrgId | 없음 | CPW_040302_01~07, _09 (**_08 modify.do 제외**) |
| CPS_070301 | COM_005_003 | (진입 화면 아님) 법규 선택 팝업 | findLaw/list.do: `lrgIdArr[]`(이미 선택된 법규), `callback` / 팝업 검색: srchLrgCdId(CPW_917), srchLrgNm, pageNo / 전문보기: lrgId | findLaw: `useAt="Y"` 설정(실효 없음, 아래), pageUnit = DEFAULT_PAGEUNIT | 없음 (`/cplw/law/*` 미등록) |
| CPM_070302 | COM_005_003 | 전문보기 팝업 | lrgId | lawAllPopupView: changeAt(""→"Y"), reformCdId(CPW_913_002 개정이유 / CPW_913_001 개정문)를 서버가 순서대로 설정 | 없음 |
| CPM_070303 | COM_005_003 | 전문보기 팝업 | lrgId | 동일 | 없음 |
| CPS_070304 | COM_005_003 | 전문보기 팝업 | lrgId | 동일 | 없음 |

근거:
- 메뉴 유형 분기: CplwLawList.jsp:L116-123 (`incMenuVO.incMenuTyCdId eq 'COM_005_002'` → fn_lawView, `'COM_005_003'` → fn_lawPopupView), L155-164. incMenuVO는 IncMenuController의 세션 속성(blueit/cpms/src/main/java/com/tyli/cpms/cocm/layout/IncMenuController.java:L32, L102-104).
- 검색 파라미터: CplwLawList.jsp:L13, L19, L26, L30, L34-36, L45-53. SQL 조건: CplwLawMapper.xml:L62-105.
- 서버 강제 값: CplwLawController.java:L176, L192-199 (lawAllPopupView), L210, L216-217 (findLaw). 코드: CPW_913 개정문구분(blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L166, L1171-1173), CPW_917 법규구분(L170, L1194-1196: 001 법령, 002 내규는 주석 처리, 003 행정규칙), CPW_912 제개정구분(L165, L1167-1169).
- 메뉴-자원: INSERT_CPSOL_MENU.sql:L1223-1231(자원 정의), L2633-2645(CPW_040302), L2648-2655(CPS_040302).

**메뉴 분기 관련 확인 사항**

| 항목 | 내용 | 출처 |
|---|---|---|
| 분기가 서버가 아니라 JSP에만 있음 | 관리부서/현업 구분은 목록 화면의 버튼 종류(view.do vs popup/view.do)만 바꿈. view.do·modify.do·update.do 자체에는 메뉴 유형·권한 검사가 없음 | CplwLawController.java:L61-139 |
| 현업 메뉴에도 view.do 자원 매핑 | CPS_040302가 CPW_040302_07(view.do)을 가지므로 현업 사용자가 view.do를 직접 열면 **수정 버튼이 무조건 표시**됨(CplwLawView.jsp:L57). modify.do는 CPS_040302 자원에 없어 권한상 거부될 것으로 보이나 update.do는 어느 메뉴에도 등록되지 않음 (8.1) | INSERT_CPSOL_MENU.sql:L1229-1230, L2648-2655 |
| 공포번호 검색 분기 불일치 | 화면 option value `prmlgtNo`, SQL은 `srchTy == 'prmlgtno'` (대소문자 다름) → **공포번호 검색이 조건 없이 전체 조회** (결함) | CplwLawList.jsp:L47, CplwLawMapper.xml:L100 |
| findLaw의 useAt="Y" | 설정 직후 addReference가 새 VO를 반환해 useAt이 지워지고, list SQL에는 USE_AT 조건이 없음 → 사규 법규 선택 팝업에 **미사용 법규도 표시**(확인 필요: 요건상 사용 법규만이어야 하는지) | CplwLawController.java:L210-217, CplwLawMapper.xml:L62-105, GenericController.java:L115-127 |
| findLaw의 callback | addReference로 초기화되어 호출측 callback 값이 버려지고 팝업은 항상 기본 `fn_lawAdd`를 opener에서 eval로 호출 (현재 호출측 기본값과 같아 동작에는 영향 없음) | CplwFindLawPopup.jsp:L254-260, CpcmRegistRegist.jsp:L327-328 |
| 세션 VO 공유 | CplwLawController와 CplwLrgController가 모두 `@SessionAttributes(types=CplwLawVO.class)` → 같은 세션 키 "cplwLawVO"를 씀. 법규 등록현황 검색조건(srchLrgCdId 등)이 사규 팝업·법규 조문 화면과 서로 섞일 수 있음 (확인 필요) | CplwLawController.java:L32, blueit/cpms/src/main/java/com/tyli/cpms/cplw/law/CplwLrgController.java:L31-33 |
| 법규구분 CPW_917_002(내규) | 수정 화면은 lrgCdId가 CPW_917_002일 때만 소관부서 변경 UI를 보여주지만 코드 데이터에서 002는 주석 처리됨 → 운영 데이터에 따라 소관부서 수정 불가(확인 필요) | CplwLawRegist.jsp:L39-48, INSERT_CPSOL_CODE.sql:L1195 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 아래 약어 파일은 파일명만 적음 |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

출처 약어

| 약어(파일명) | 전체 경로 |
|---|---|
| CplwLawController.java 외 Java (Mapper, Service, ServiceImpl, VO, CplwLrgController) | blueit/cpms/src/main/java/com/tyli/cpms/cplw/law/ |
| CplwLawMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/law/CplwLawMapper.xml |
| CplwLaw*.jsp, CplwFind*Popup.jsp, CplwLrg*.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/law/ |
| Cpcm*.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cpcm/{regist,exmnt,sttus,inqire}/ |
| GenericController.java / GenericServiceImpl.java / GenericMapper.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| CommonVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java |
| INSERT_CPSOL_MENU.sql / INSERT_CPSOL_CODE.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/ |
| context-security.xml | blueit/cpms/src/main/resources/spring/context-security.xml |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLawController (사용 메뉴 6개) / 법규 마스터 조회·전문보기·법규 선택 (CplwLawController, CplwLawService, CplwLawServiceImpl, CplwLawMapper, CplwLawVO, CplwLawMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 7개(CplwLawList, CplwLawView, CplwLawRegist, CplwLawPopupView, CplwLawAllPopupView, CplwFindLawPopup, CplwFindProvsPopup)와 사규 화면의 팝업 호출부를 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLawController(319줄), CplwLawService(75줄), CplwLawServiceImpl(217줄), CplwLawMapper(82줄), CplwLawVO(1284줄), CplwLawMapper.xml(878줄, 활성 SQL 15개), validator/cplw/law/CplwLaw.xml |
| 제외 범위 | CplwLrgController(/cplw/lrg/*, 같은 Service·VO 사용), CplwLrgIfController(/cplw/lrgif/*, 법규 연계·등록), CplwLrgCtgry(법규 분류), 사규(Cpcm*) 프로그램, 공통 파일 — 의존 관계만 기술 |
| 전환 원칙 | 법규 조회 API를 법무지원 메뉴와 사규 메뉴가 함께 쓰도록 1벌로 설계, 메뉴 유형별 차이(수정 가능 여부)는 서버 권한으로 처리 |
| 전제 조건 | 법규 테이블(TB_CPLW_LRG, _IF, _CTGRY, _PROVS, _ADRUE, _ATTLIST, _REFORM) 스키마 변경 없음. 법규 데이터 적재는 CplwLrgIf(외부 법령 연계) 담당 |
| 제약 사항 | CplwLawService를 CplwLrgController·CplwLrgIfController가 함께 쓰므로 Service 계약 변경 시 동시 전환 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 법규(LRG) | TB_CPLW_LRG의 법령·행정규칙 마스터. PK LRG_ID |
| 법규정보(LRG_IF) | TB_CPLW_LRG_IF. 법규 이름·분류(UPPER_LRG_CTGRY_ID)·정렬 기준. LRG_IF_ID에 'CMNL_IS'가 포함되면 사규형 조문 양식 |
| 법규 분류(LRG_CTGRY) | 대분류(BEST_UPPER, 레벨1)·중분류(UPPER, 레벨2) |
| 조문(PROVS) / 부칙(ADRUE) / 별표서식(ATTLIST) / 개정문(REFORM) | 법규 하위 테이블 |
| 법규구분(CPW_917) | 001 법령, 003 행정규칙 (002 내규는 코드 주석 처리) |
| incMenuTyCdId | 세션 메뉴 유형. COM_005_002 관리부서, COM_005_003 현업 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CplwLawController.java:L7-8, CplwLawServiceImpl.java:L5-6 |
| 퍼시스턴스 | MyBatis + mybatis-paginator, CLOB resultMap | MyBatis 3.5+ | 변경 | CplwLawMapper.xml:L5-10 |
| 엑셀 | ExcelUtil.excelDownload (POI, xlsx) | POI 최신 + SXSSF | 변경 | CplwLawController.java:L141-172 |
| 뷰 | JSP + Tiles3 (tilessub, tilespopup) | 제거(REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 |
| 이 프로그램의 세션 사용 | ① `@SessionAttributes(types=CplwLawVO.class)` (CplwLawController.java:L32) — CplwLrgController와 같은 키 공유 ② 세션 IncMenuVO.incMenuTyCdId로 화면 분기 (CplwLawList.jsp:L117, L120) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cplw.law (CplwLaw*) | 법규 마스터 조회·전문보기·선택 팝업 | 5 | 이 문서 대상 |
| com.tyli.cpms.cplw.law.CplwLrgController | 법규 조문 목록·조문 팝업 | 1 | 같은 패키지 별개 Controller, CplwLawService·CplwLawVO 공유 |
| com.tyli.cpms.cplw.lrgif | 법규 연계·등록 | - | CplwLrgIfController.java:L971에서 cplwLawService.selectProvsHistView 사용, CplwLawServiceImpl이 CplwLrgIfMapper 주입(미사용) |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 1,977줄 (VO 1,284줄) | CplwLrgController 120줄 제외 |
| Controller 수 / URL 수 | 1 / 오버라이드 5개(list, view, modify, update, exceldown) + 추가 @RequestMapping 8개(popup/view, lawAllPopupView, findLaw/list·search, ajaxLawList, findProvs/list·search, ajaxProvsList, ajaxLrgInfoList, ajaxLawLawList) + 상속 URL | 화면 실사용 URL 13개 (7.1) |
| SQL Mapper XML / SQL 문 수 | 1 / 활성 15 (select 13, update 2), 주석 처리 6 | MyBatis |
| JSP 수 | 7 (+ 사규 화면 7곳에서 팝업 호출) | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CplwLawController.java:L26-27 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CplwLawController.java:L28, CplwLawMapper.java |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/Order | PageHelper 또는 직접 페이징 | 최신 | 대체 | CplwLawServiceImpl.java:L10-11 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | 엑셀 다운로드 | POI 최신 (SXSSF) | 최신 | 변경 | CplwLawController.java:L171 |
| 5 | commons-validator | 미확인 | CplwLaw.xml (srchLrgId 필수) | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cplw/law/CplwLaw.xml:L8-11 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper / 직접 페이징 | CplwLawServiceImpl.java:L10-11 |
| eGov RTE | 미확인 | javax 기반 | 제거 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import 전수 확인 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 | 출력 이스케이프(React) | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | REST URL 정책 | web.xml:L81 |
| Filter | springSecurityFilterChain | | DB 기반 URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | mapperLocations oracle/**, typeAlias EgovMap | CplwLawMapper.xml 로딩 | mybatis.mapper-locations | 변경 | 공통 기준선 |
| context-transaction.xml | tx:advice `*Impl.*` | 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl (regex) | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L93, L105-133 |
| context-idgen.xml | (해당 없음) | 이 프로그램은 INSERT 없음 → 채번 Bean 없음 | - | - | context-idgen.xml 검색 결과 cplwLaw 0건 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.lrg.* (lrgNm, lrgCdNm, prmlgtDe, prmlgtNo, reformNm, info.list, allDocView, master, law) | 라벨 | 화면·엑셀 헤더·팝업 제목 | messages.properties / React i18n | CplwLawController.java:L93, L146-162, L201, L226, L266 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController (사내, eGov 기반) | 상속 | CplwLawController.java:L33 | 상속 URL 자동 생성 | 상속 제거, 조회 API만 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLawServiceImpl.java:L21 | list/view/update 오버라이드 | 일반 @Service | 하 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 타입 | CplwLawMapper.java, CplwLawServiceImpl.java:L18, CplwLawController.java:L28, L178 | 조회 결과 대부분 EgovMap | DTO (법규 마스터, 조문, 부칙, 별표, 개정문) | 중 |
| BaseException / EgovBizException | throws/catch | CplwLawController.java 전반 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource | 상속 필드 | CplwLawController.java:L93, L146-162 | 라벨 | MessageSource | 하 |
| PageBounds/Order (paginator) | 사용 | CplwLawServiceImpl.java:L30-50, CplwLawController.java:L217, L233, L257, L273 | 페이징·정렬 | 페이징 DTO | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file (FileService.comFile) | Y | 법규 마스터 첨부(UNITY_ID) 수정 | 공통 파일 API | CplwLawServiceImpl.java:L57-64 |
| 엑셀 | com.tyli.cpms.cosy.util.ExcelUtil | Y | 법규 목록 엑셀 | 공통 엑셀 컴포넌트 | CplwLawController.java:L158-171 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | update 오버라이드가 결재 호출을 뺌 → 결재 연동 없음 | 해당 없음 | CplwLawServiceImpl.java:L57-64 |
| 부서 선택 팝업 | goFindDeptPopup (공통 JS) | - | 소관부서 선택 | 공통 조직 API | CplwLawRegist.jsp:L41-42 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | (미결) | 발주 기관 의무 여부 |
| 공유 방식 | ① 메뉴별 API ② 법규 조회 공통 API + 권한 분리 | ② 권장 | 6개 메뉴 모두 같은 SQL·같은 화면을 씀, 차이는 수정 가능 여부와 진입 방식 |
| CplwLrgController와의 관계 | 별도 전환 / 함께 전환 | 함께 전환 권장 | 같은 Service·VO·세션 키 공유 (2.3) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 기준선 | Hikari | CLOB 컬럼(PROVS_CN, REFORM_CN, ATTLIST_CN, ADRUE_CN) 다수 조회 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/law/CplwLawMapper.xml | MyBatis | CplwLawMapper | 활성 15 (주석 6) | TO_DATE/TO_CHAR, NVL, DBMS_LOB.SUBSTR, INSTR/SUBSTR/LTRIM, FROM DUAL, `\|\|`, `(1, col) IN ((1,a),(1,b))` 다중값 IN(1000건 제한 회피), jdbcType CLOB resultMap | namespace 유지, EgovMap→DTO, CLOB 매핑 확인 | 중 | CplwLawMapper.xml:L1-878 |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 메뉴·화면 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPLW_LRG A, TB_COSY_CODE B/D(CPW_910), TB_CPLW_LRG_IF C, TB_CPLW_LRG_CTGRY AP/AQ | list/search.do, exceldown.do (CPW_040302, CPS_040302), findLaw/*.do, ajaxLawList.do (CPS_070301) | srchLrgCdId(**중복 2회**), srchLrgId, lrgIdArr, srchPrmlgtDtBgnde/Endde, srchBestUpperLrgCtgryId, srchUpperLrgCtgryId, srchReformCdId, srchLrgNm, srchTy(lrgnm/up/bup/prmlgtno)+srchWrd | TO_DATE, TO_CHAR, `(1,A.LRG_ID) IN ((1,#{item})...)`, `\|\|` | 없음 | USE_AT 조건 없음, 공포번호 검색 값 불일치 결함 | L13-109 |
| update | update | TB_CPLW_LRG | update.do (CPW_040302) | unityId, jrsdMiryfcCd, jrsdMiryfcNm, lrgId | - | 없음 | UPD_DT/UPD_USER_ID 갱신 없음 → 변경 이력 없음 | L111-113 |
| selectLrgView | select (EgovMap) | TB_CPLW_LRG, TB_COSY_CODE, TB_CPLW_LRG_IF | view.do, popup/view.do, modify.do, lawAllPopupView.do (6개 메뉴 전부) | lrgId | TO_DATE, TO_CHAR | 없음 | | L171-215 |
| selectProvisionList | select (EgovMap) | TB_CPLW_LRG_PROVS, TB_CPLW_LRG_ADRUE, TB_CPLW_LRG_ATTLIST, DUAL | lawAllPopupView.do (LRG_IF_ID에 'CMNL_IS' 없을 때) | lrgId | DBMS_LOB.SUBSTR, NVL, INSTR, UNION ALL + FROM DUAL, 인라인뷰 ORDER BY | 없음 | 조문 목차(편/장/절/관 → T1~T4) | L217-318 |
| selectProvisionCmnlList | select (EgovMap) | 위와 동일 | lawAllPopupView.do ('CMNL_IS' 포함 시) | lrgId | 동일 | 없음 | 사규형 목차 | L320-419 |
| selectLawList | select (lawMap) | TB_CPLW_LRG_PROVS | lawAllPopupView.do (전체 조문 / changeAt='Y' 변경 조문) | lrgId, changeAt | - | 없음 | | L421-436 |
| selectAdrueList | select (lawMap) | TB_CPLW_LRG_ADRUE | lawAllPopupView.do | lrgId | `\|\|` | 없음 | | L438-459 |
| selectAttlistList | select (lawMap) | TB_CPLW_LRG_ATTLIST | lawAllPopupView.do | lrgId | `\|\|` | 없음 | | L461-491 |
| selectReformList | select (lawMap) | TB_CPLW_LRG_REFORM, TB_COSY_CODE | lawAllPopupView.do (CPW_913_002, CPW_913_001 각 1회) | lrgId, reformCdId | - | 없음 | | L493-516 |
| selectProvsList | select (lawMap) | TB_CPLW_LRG_PROVS, TB_CPLW_LRG_IF, TB_COSY_CODE, TB_CPLW_LRG | findProvs/*.do, ajaxProvsList.do (호출 화면 없음), CplwLrgController(/cplw/lrg/list.do 계열) | lrgProvsIdArr, srchLrgId/lrgId, srchArtclJangNo, srchArtclJoNo, srchLrgCdId, srchProvsCn, srchUseAt | `(1, A.LRG_ID\|\|':'\|\|A.PROVS_ID) IN (...)`, TO_CHAR/TO_DATE | 없음 | | L518-612 |
| selectProvsView | select (lawMap) | TB_CPLW_LRG_PROVS 외 | CplwLrgController /cplw/lrg/lrgPopupView.do (이 Controller에서는 미사용) | provsId | TO_DATE | 없음 | 공유 Service 경유 | L717-774, CplwLrgController.java:L58-60 |
| selectProvsHistView | select (lawMap) | TB_CPLW_LRG_PROVS(이력) 외 | CplwLrgIfController (이 Controller 미사용) | provsId, beginDt | TO_CHAR(BEGIN_DT,'YYYY-MM-DD HH24:MI:SS') | 없음 | 공유 Service 경유 | L776-836, blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgif/CplwLrgIfController.java:L971 |
| selectLrgInfoCodeList | select (EgovMap) | TB_CPLW_LRG | ajaxLrgInfoList.do (CplwFindProvsPopup, 호출 화면 없음) | lrgCdId | TO_CHAR/TO_DATE, `\|\|` | 없음 | | L847-859 |
| selectProvsId | select (String) | TB_CPLW_LRG_PROVS | 호출 없음 (CplwLawMapper.selectProvsId(EgovMap) — 서비스 미노출) | artclInfo, lrgId, lrgIfId | - | 없음 | 미사용 | L862-872 |
| updatePenlcls | update | TB_CPLW_LRG_PROVS | 호출 없음 (서비스 주석 처리) | penlclsCn, lrgId, provsId | - | 없음 | 미사용 | L874-876 |

- **Mapper 인터페이스에 있으나 XML에 없는 id (호출 시 BindingException)**: `view`(CplwLawMapper.java:L19 — 상속 `ajaxView.do`가 호출), **`selectLawLawList`**(L61 — `ajaxLawLawList.do`, CplwLrgPopupView.jsp:L197에서 실제 호출 → **조문 팝업의 연관 법령 목록 기능 실패, 예외는 getExceptionMsg로 삼켜 빈 결과**), `selectLawStdMapngList`(L73), `selectStdChckId`(L75), GenericMapper의 `save`/`insert`/`delete`/`duplchk`/`updateSttus`(GenericMapper.java:L17-27).
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 0건 (전수 검색). 다중값 IN도 `#{item}` 바인딩.
- 정렬: list는 `ORDER BY` 고정(분류 정렬순서 → 법규명 → LRG_IF_ID → 공포일)이며, sortString이 있으면 paginator Order가 추가됨(CplwLawServiceImpl.java:L40-41). 정렬 문자열 처리 방식은 라이브러리 소스 부재로 확인 필요.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | `*Impl.*`, GenericServiceImpl 클래스 레벨 | CplwLawServiceImpl 전 메서드 | 조회 readOnly, update만 쓰기 트랜잭션 | GenericServiceImpl.java:L26 |
| update | fileService.comFile("S") 후 mapper.update (결재 호출 없음) | 첨부 저장 + 법규 마스터 UNITY_ID·소관부서 갱신 | 동일 트랜잭션 유지 | CplwLawServiceImpl.java:L57-64 |
| 조회 다건 | lawAllPopupView 한 번에 SELECT 7~8회(마스터, 목차, 조문, 부칙, 별표, 개정이유, 개정문, 변경조문) | 트랜잭션 없이 개별 실행(조회) | 하나의 readOnly 서비스 메서드로 묶기 | CplwLawController.java:L174-203 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| ID 채번 | 해당 없음 (이 프로그램은 INSERT 없음, 법규 등록은 CplwLrgIf 담당) | - | - |
| 법규 키 | `LRG_IF_ID \|\| PRMLGT_DE \|\| PRMLGT_NO` 계산 컬럼(LRG_KEY) | TB_CPLW_LRG | DTO 계산 필드 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cplw/law/*")` (CplwLawController.java:L31). 뷰: `tilessub/cplw/law/CplwLaw{List|View|Regist}`, 팝업은 `tilespopup/cplw/law/...` (GenericCode.TILES_POPUP).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLawController (**오버라이드** list) | /cplw/law/list.do | GET/POST | String(뷰) | CplwLawList (list, cplwLawVO, ivo), addReference로 검색조건 초기화 | 메뉴 진입 (CPW_040302, CPS_040302), IncToDoList.jsp:L197, L201 | GET /api/laws?bestUpperCtgryId=&upperCtgryId=&lrgCdId=&reformCdId=&prmlgtFrom=&prmlgtTo=&srchTy=&srchWrd=&page=&size= | 변경 | CplwLawController.java:L39-59 |
| 위 동일 | /cplw/law/search.do | GET/POST | String(뷰) | 동일, 검색조건 유지 | CplwLawList.jsp:L57, CplwLawView.jsp:L56, CplwLawRegist.jsp:L74, CplwLrgList.jsp:L51 | 위와 동일 | 변경 | 동일 |
| CplwLawController (**오버라이드** exceldown) | /cplw/law/exceldown.do | POST | void (엑셀 스트림) | "법규 정보 목록.xlsx", 7개 컬럼(대분류, 중분류, 법규명, 법규구분, 공포일, 공포번호, 제개정구분), 전체 건(페이징 없음) | CplwLawList.jsp:L67 (CPW_040302, CPS_040302) | GET /api/laws/excel (목록과 같은 조건) | 변경 | CplwLawController.java:L141-172 |
| CplwLawController (**오버라이드** view) | /cplw/law/view.do | GET/POST | String(뷰) | CplwLawView (result=selectLrgView). VO는 DB로 채우지 않음 | CplwLawList.jsp:L155-158 (관리부서 메뉴 유형만), update 후 리다이렉트 | GET /api/laws/{lrgId} | 변경 | CplwLawController.java:L61-76 |
| CplwLawController (**추가**) | /cplw/law/popup/view.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLawPopupView (조회 전용, POPUP_TITLE) | CplwLawList.jsp:L160-164 (현업 메뉴 유형만) | GET /api/laws/{lrgId} (같은 API) | 변경 | CplwLawController.java:L78-95 |
| CplwLawController (**오버라이드** modify) | /cplw/law/modify.do | GET/POST | String(뷰) | CplwLawRegist (result) | CplwLawView.jsp:L57 (수정 버튼, 조건 없음) | GET /api/laws/{lrgId} 재사용 | 제거 | CplwLawController.java:L97-112 |
| CplwLawController (**오버라이드** update) | /cplw/law/update.do | POST (multipart) | ModelAndView(RedirectView) | 검증(srchLrgId 필수) → service.update → redirect view.do | CplwLawRegist.jsp:L86 | PATCH /api/laws/{lrgId} (unityId, jrsdMiryfcCd/Nm) | 변경 | CplwLawController.java:L115-139 |
| CplwLawController (**추가**) | /cplw/law/lawAllPopupView.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLawAllPopupView (mastr, provisionList, regltnList, adrueList, attlistList, reformReasonList, reformDocList, changeArtclList) | CplwLawList.jsp:L148-153 (CPW/CPS_040302), CpcmRegistRegist.jsp:L363-368, CpcmRegistView.jsp:L225 (CPS_070301), CpcmExmntRegist.jsp:L182, CpcmExmntView.jsp:L222 (CPM_070302), CpcmSttusView.jsp:L201 (CPM_070303), CpcmInqireView.jsp:L200 (CPS_070304), CpcmRegistPopupView.jsp:L200 (사규 상세 팝업 경유) | GET /api/laws/{lrgId}/full-text (목차·조문·부칙·별표·개정이유·개정문·변경조문 묶음) | 변경 | CplwLawController.java:L174-203 |
| CplwLawController (**추가**) | /cplw/law/findLaw/list.do, /findLaw/search.do | POST(goPopupPost) | String(뷰) | tilespopup CplwFindLawPopup (selectedList=lrgIdArr 법규, list) | CpcmRegistRegist.jsp:L311-331 (CPS_070301) | GET /api/laws/selectable?ids=&lrgCdId=&lrgNm=&page= | 변경 | CplwLawController.java:L205-228 |
| CplwLawController (**추가**) | /cplw/law/ajaxLawList.do | POST(ajax form) | ModelAndView(jsonView) | {list, cplwLawVO(pageTotalCnt)} | CplwFindLawPopup.jsp:L141 (CPS_070301) | 위 selectable API | 변경 | CplwLawController.java:L230-243 |
| CplwLawController (**추가**) | /cplw/law/ajaxLawLawList.do | POST(ajax) | jsonView | **SQL 없음 → 빈 list** | CplwLrgPopupView.jsp:L197 (CplwLrgController 조문 팝업: CplwLrgList.jsp:L99, CplwLrgIfCmprPopupView.jsp:L73) | 기능 요건 확인 후 신규 또는 제거 | 확인 필요 | CplwLawController.java:L299-310 |

**(B) 추가 매핑이지만 호출 화면이 없는 URL**

| URL | 동작 | 비고 | 출처 |
|---|---|---|---|
| /cplw/law/findProvs/list.do, /findProvs/search.do | 법규 조항 선택 팝업 (CplwFindProvsPopup) | JSP 전체 grep 결과 호출부 없음 | CplwLawController.java:L245-268 |
| /cplw/law/ajaxProvsList.do | 조항 목록 JSON | CplwFindProvsPopup.jsp:L191에서만 호출 | CplwLawController.java:L270-283 |
| /cplw/law/ajaxLrgInfoList.do | 법규정보 코드 목록 JSON | CplwFindProvsPopup.jsp:L373에서만 호출. **CplwFindLawPopup.jsp:L10은 정의되지 않은 fn_selectLrgInfoList를 호출(JS 오류)** | CplwLawController.java:L285-296 |

**(C) 상속만 된 URL (TO-BE 제거, AS-IS 위험)**

| URL | 문제 | 출처 |
|---|---|---|
| listAll/searchAll.do | 사용 안 함 | GenericController.java:L174-193 |
| regist.do | Regist 화면이 신규를 지원하지 않음(result 없음) | GenericController.java:L228-236 |
| save.do, insert.do, ajaxSave/ajaxInsert.do | **XML에 save/insert 없음 → 실패** | GenericController.java:L273-332, L537-596 |
| delete.do, ajaxDelete.do | **XML에 delete 없음 → 실패** (단 fileService.comFile("D")가 먼저 실행되어 첨부만 삭제될 위험, 확인 필요) | GenericServiceImpl.java:L142-146 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | XML 없음 → 실패 | GenericController.java:L378-462 |
| ajaxView.do | mapper.view XML 없음 → 실패 | GenericController.java:L515-526 |
| **ajaxUpdate.do** | update 오버라이드를 거치지 않고 service.update 실행 (검증만 수행) → 법규 첨부·소관부서 변경 가능 | GenericController.java:L607-631 |
| ajaxList/ajaxListAll.do, exceldownJxls/exceldownJsp.do | 미사용 (VO에 엑셀 메서드 없음) | GenericController.java:L472-505, L710-755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cplw/law/{동작}.do + 팝업 전용 URL | /api/laws (6개 메뉴 공통), 팝업용 별도 URL 없이 같은 조회 API 재사용 |
| 메뉴 유형 분기 | JSP가 세션 incMenuTyCdId로 버튼(view.do / popup/view.do) 선택 | API 응답에 권한 플래그(canEdit) 제공, 서버가 메뉴·역할로 판단 |
| 전문보기 | 한 요청에 SELECT 8회 결과를 모델로 전달 | 단일 API 응답(섹션별 배열) 또는 섹션별 API |
| 페이징 | PageBounds (findLaw는 DEFAULT_PAGEUNIT) | page, size |
| 엑셀 | 목록과 같은 조건 전체 다운로드 | 동일 + 스트리밍 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, selectedMenuId 세션 반영, 시스템 로그 | *.do | Security + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L120-216 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | WebDataBinder | 금지 필드 없음 → suserId, unityId, jrsdMiryfcCd 등 모든 필드 바인딩 | /cplw/law/* | DTO 필드 제한 | CplwLawController.java:L312-317 |
| protected 핸들러 메서드 | - | ajaxLawList, ajaxProvsList가 protected (Spring 3.2에서는 매핑됨) | 2개 URL | TO-BE public 메서드로 | CplwLawController.java:L231, L271 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 예외 삼킴 | 조회 실패 시 빈 화면/빈 JSON (CplwLawController.java:L52-56, L70-74, L291-293, L304-308) | @RestControllerAdvice + HTTP 상태 |
| lawAllPopupView NPE | selectLrgView 결과가 null(잘못된 lrgId)이면 `mastr.get("lrgIfId").indexOf` NPE → 오류 페이지 (try/catch 없음) | 404 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | CplwLawRegist에서 `/file/fileUpload.do` include (pfileUnityId=`${cplwLawVO.unityId}`, pfileAllowExtsn="" → 확장자 제한 없음), 저장 시 fileService.comFile | 확장자 무제한 (CplwLawRegist.jsp:L62-66) | 공통 파일 API + 확장자 화이트리스트 |
| 첨부 목록 | View/PopupView에서 `/file/fileList.do` (pfileUnityId=`${cplwLawVO.unityId}`) | - | 공통 파일 API |
| **첨부 unityId 출처 결함 의심** | view/popup/modify가 DB 값을 `result`(EgovMap)에만 담고 VO(cplwLawVO)는 채우지 않음 → 화면은 세션/요청 VO의 unityId로 첨부를 조회·업로드 → 다른 법규의 첨부가 보이거나, 수정 저장 시 UNITY_ID가 빈 값/다른 값으로 덮어써질 수 있음 (확인 필요) | - | 상세 API가 DB의 unityId를 반환하고 그 값으로 첨부 처리 |
| 엑셀 다운로드 | ExcelUtil.excelDownload, xlsx, 셀 키 7개 | 전체 건 메모리 적재 | SXSSF 스트리밍 |

출처: CplwLawView.jsp:L46-47, CplwLawPopupView.jsp:L46-47, CplwLawRegist.jsp:L62-66, CplwLawController.java:L61-112, L141-172, CplwLawMapper.xml:L112.

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 | 공통 정책 |
| 팝업 | 사규 화면의 window.open + POST(goPopupPost) 팝업을 React 모달/새 라우트로 전환, lrgId는 경로 파라미터 |
| opener 콜백 | CplwFindLawPopup의 `eval("opener."+callback)` 방식 제거 → 선택 결과를 이벤트/상태로 반환 (CplwFindLawPopup.jsp:L254-260) |
| @SessionAttributes | 제거 (CplwLrgController와의 세션 키 공유 문제 해소) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 구조 | TB_COSY_RSC + MENU_RSC + AUTH_MENU_RSC, regex. 이 프로그램 메뉴는 MENU_PARAM이 없어 패턴은 URL 그대로 | 메뉴ID 기준 AuthorizationManager | context-security.xml:L93, L105-133 |
| 등록 자원 | list, search, exceldown, view, modify (CPW_040302_01, _02, _06, _07, _08) | 사용 API만 등록 | INSERT_CPSOL_MENU.sql:L1223-1231 |
| **미등록 URL** | **update.do**, popup/view.do, lawAllPopupView.do, findLaw/*.do, ajaxLawList.do, ajaxLawLawList.do 및 모든 상속 URL은 TB_COSY_RSC에 없음 → 권한 속성이 없어 로그인 사용자 누구나 호출 가능한 것으로 보임 (확인 필요). 사규 메뉴 4개가 이 상태에 의존해 팝업을 열고 있음 | 사규 메뉴 권한으로도 조회 API 허용하도록 명시 등록 | DATABASE 전체 grep 결과 0건 |
| 메뉴별 권한 차이 | CPW_040302: modify.do 포함 / CPS_040302: modify.do 제외(_08 미매핑) / 사규 4개 메뉴: 매핑 없음 | REQ-SEC-001 | INSERT_CPSOL_MENU.sql:L2633-2655 |
| 역할 | 관리부서 메뉴: ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT / 현업 메뉴: ROLE_STOPRT(전 직원), ROLE_COACH, ROLE_INFPT, ROLE_AUDIT, ROLE_MNGMT(CPM_ 메뉴 포함) 등 | 이관 | INSERT_CPSOL_MENU.sql:L3112-3150 |
| 수정 서버 검증 | **없음**. update 오버라이드에 권한·메뉴 유형 검사 없음, 화면(View의 수정 버튼)도 무조건 노출. 현업 화면에서는 버튼(view.do 링크) 자체를 숨기는 JSP 분기만 있음 | 수정 API는 관리부서 메뉴 권한(CPW_040302) 보유자만 허용 | CplwLawController.java:L115-139, CplwLawView.jsp:L57, CplwLawList.jsp:L116-123 |
| 파라미터 위조 | DISALLOWED_FIELDS 빈 배열 → update에서 lrgId·unityId·jrsdMiryfcCd/Nm 임의 지정 가능. 소관부서명(jrsdMiryfcNm)도 클라이언트 값 그대로 저장 | 소관부서명은 부서ID로 서버 조회 | CplwLawRegist.jsp:L6-10, CplwLawMapper.xml:L112 |
| 세션 사용자 | update SQL이 UPD_USER_ID를 남기지 않음 → 누가 수정했는지 기록 없음 | 수정자·수정일 기록(감사) | CplwLawMapper.xml:L111-113 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (6.2)
- [ ] 권한 우회: update.do·ajaxUpdate.do 미등록·무검증 (8.1, 7.1 C)
- [ ] **저장형 XSS**: CplwLawView.jsp:L33, CplwLawPopupView.jsp:L33, CplwLawRegist.jsp:L41, L46이 `${result.jrsdMiryfcNm}`을 `<c:out>` 없이 출력. jrsdMiryfcNm은 update 요청 파라미터로 임의 저장 가능 (HTMLTagFilter 치환 효과는 확인 필요)
- [ ] opener eval: CplwFindLawPopup.jsp:L259-260 `eval("opener."+callback+"(arr)")` — callback이 현재는 addReference로 초기화되어 기본값만 쓰이나, 초기화 로직을 고치면 요청 파라미터가 eval로 실행되는 구조 (TO-BE 제거)
- [ ] 첨부 확장자 제한 없음 (pfileAllowExtsn="")
- [ ] CSRF: update.do가 GET도 허용
- [ ] 상속 delete.do 호출 시 첨부만 삭제되고 SQL 실패할 위험 (7.1 C, 확인 필요)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 패키지에서 org.quartz/@Scheduled 0건. 법규 데이터 적재 배치가 있다면 CplwLrgIf 쪽 (별도 문서) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | 내부 | - | - | CplwLawServiceImpl.update가 GenericServiceImpl.update를 재정의하며 sanctnService 호출을 뺌 → **결재 연동 없음** | - | 해당 없음 | CplwLawServiceImpl.java:L57-64 |
| 외부 법령 연계 | (법제처 등, 확인 필요) | 수신 | - | 이 프로그램은 적재된 데이터만 조회. 연계는 CplwLrgIf(CplwLrgIfMapper 주입만 되어 있고 미사용) | - | CplwLrgIf 문서 참조 | CplwLawServiceImpl.java:L15, L23-24 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 접속 로그 | CustomInterceptor 시스템 로그(menuId). 사규 팝업은 selectedMenuId가 사규 메뉴로 기록됨 | 감사 로그 유지 |
| 수정 이력 | update SQL에 UPD_USER_ID/UPD_DT 없음 | 수정자·수정일 기록 추가 여부 결정 |
| 예외 | StringUtil.exceptionMsg / getExceptionMsg 후 삼킴 | 공통 예외 처리 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 | 공통 TO-BE | 이 프로그램 전용 사항 없음 |
| 권한 데이터 | CPW_040302_10, _11이 TB_COSY_MENU_RSC에는 있으나 TB_COSY_RSC 정의 없음 (FK 오류 또는 고아 데이터, 확인 필요) | TO-BE 자원 데이터 재작성 | INSERT_CPSOL_MENU.sql:L2642-2643 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 법규 전문보기(CLOB 조문 다건) 응답 시간 | AS-IS 이하 | 대용량 법규로 부하 테스트 |
| NF-002 | 성능 | 법규 목록 엑셀 다운로드 | 전체 건 OOM 없음 | SXSSF 스트리밍 테스트 |
| NF-003 | 정합성 | 6개 메뉴에서 같은 lrgId 조회 결과 동일 | 100% | 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | Mapper(list 조건별, 전문보기 7종, CMNL_IS 분기) | 주요 분기 |
| 메뉴별 API 비교 | CPW_040302(목록·상세·수정·엑셀), CPS_040302(목록·팝업상세·엑셀), 사규 4개 메뉴(전문보기·법규선택)를 각 역할로 호출 | 공유 현황 표와 일치, 권한 결함 수정분 제외 |
| SQL 결과 비교 | list, selectProvisionList/CmnlList, selectReformList | 일치 (prmlgtno 결함 수정분은 기대값 재정의) |
| 공유 Service 회귀 | CplwLrgController(/cplw/lrg/*), CplwLrgIfController 기능 | 영향 없음 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면에서 쓰는 기능(목록·엑셀·상세·수정·전문보기·법규선택)만 REST 엔드포인트로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속과 미사용 의존(CplwLrgIfMapper 주입, sanctnService)을 제거한다 | 5.1, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 반환을 법규 마스터·목차·조문·부칙·별표·개정문 DTO로 대체하고 CLOB 필드 매핑을 유지한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외로 바꾸고 예외 삼킴을 없앤다 (lawAllPopupView NPE 포함) | 7.4 | TC-EGV-004 | |
| REQ-DAT-001 | CplwLawMapper.xml 활성 SQL 15개 중 사용 SQL을 이관하고 결과가 AS-IS와 같아야 한다. 미사용 SQL(selectProvsId, updatePenlcls)과 주석 SQL은 이관 여부를 결정한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 법규 목록 검색은 대분류·중분류·법규구분·제개정구분·공포일 기간·검색유형(법규명/공포번호/중분류명/대분류명) 조건을 지원하고, 공포번호 검색 값 불일치(prmlgtNo↔prmlgtno)를 고친다 | 메뉴 분기, 6.2 list | TC-DAT-002 | |
| REQ-DAT-003 | 다중값 IN `(1, col) IN ((1,?),...)` 패턴을 TO-BE에서도 1000건 이상 안전하게 처리한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 법규 전문보기는 LRG_IF_ID의 'CMNL_IS' 포함 여부로 목차 SQL을 분기하고, 개정이유(CPW_913_002)·개정문(CPW_913_001)·변경조문(changeAt='Y')을 함께 반환한다 | 7.1 lawAllPopupView | TC-DAT-004 | |
| REQ-DAT-005 | 법규 마스터 수정은 첨부(UNITY_ID)와 소관부서만 변경하며, 수정자·수정일 기록 여부를 결정한다 | 6.2 update, 11 | TC-DAT-005 | |
| REQ-DAT-006 | 법규 선택 팝업에서 사용 여부(USE_AT='Y') 필터 적용 여부를 결정하고 서버 SQL에 반영한다 (AS-IS useAt 설정은 효과 없음) | 메뉴 분기 확인 사항 | TC-DAT-006 | |
| REQ-DAT-007 | XML에 없는 Mapper 메서드(view, selectLawLawList, selectLawStdMapngList, selectStdChckId)는 TO-BE 인터페이스에서 제거하거나 SQL을 신규 작성한다 | 6.2 | TC-DAT-007 | |
| REQ-WEB-001 | 법규 조회 API는 법무지원 2개 메뉴와 사규 4개 메뉴가 함께 쓰는 1벌(/api/laws)로 설계한다 | 공유 현황, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | 관리부서/현업 메뉴 유형에 따른 상세 화면 차이(수정 가능/조회 전용)는 같은 상세 API + 권한 플래그로 처리한다 (view.do·popup/view.do 통합) | 메뉴 분기 표 | TC-WEB-002 | |
| REQ-WEB-003 | 법규 전문보기 API를 사규 화면(사규등록·검토·현황·조회, 사규 상세 팝업)에서 쓸 수 있도록 lrgId 경로 파라미터 방식으로 제공한다 | 7.1 lawAllPopupView | TC-WEB-003 | |
| REQ-WEB-004 | 사규등록 화면의 법규 선택 기능(이미 선택된 lrgIdArr 표시, 법규구분·법규명 검색, 페이징)을 API로 제공하고 opener eval 콜백을 없앤다 | 7.1 findLaw, 7.6 | TC-WEB-004 | |
| REQ-WEB-005 | 법규 목록 엑셀을 목록과 같은 조건·같은 7개 컬럼으로 스트리밍 다운로드한다 | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | 상세 API는 DB의 UNITY_ID를 반환하고 첨부 조회·수정은 그 값을 쓴다 (세션 VO unityId 사용 결함 해소) | 7.5 | TC-WEB-006 | |
| REQ-WEB-007 | 호출 화면이 없는 findProvs/ajaxProvsList/ajaxLrgInfoList와 SQL 없는 ajaxLawLawList의 존치 여부를 결정한다 (ajaxLawLawList는 CplwLrg 조문 팝업이 호출) | 7.1 (A)(B) | TC-WEB-007 | |
| REQ-WEB-008 | 상속으로만 노출된 URL(save/insert/delete/ajax*/updateSttus 등)은 TO-BE에 만들지 않는다 | 7.1 (C) | TC-WEB-008 | |
| REQ-WEB-009 | @SessionAttributes를 제거해 CplwLrgController와 검색조건 세션을 공유하지 않게 한다 | 메뉴 분기 확인 사항, 7.6 | TC-WEB-009 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: 법규 수정은 CPW_040302 권한 보유자만, 목록·상세·엑셀은 CPW_040302·CPS_040302, 전문보기·법규선택은 사규 메뉴 4개(CPS_070301, CPM_070302, CPM_070303, CPS_070304) 권한으로도 허용 | 공유 현황, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 법규 수정 API에 서버 권한 검사를 둔다 (AS-IS는 화면 분기만 존재, update.do 미등록) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 소관부서명은 부서ID로 서버에서 조회해 저장하고, 화면 출력은 이스케이프한다 (저장형 XSS 해소) | 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 첨부 업로드에 확장자 화이트리스트를 적용한다 | 7.5 | TC-SEC-004 | |
| REQ-SEC-005 | 요청 DTO에 수정 가능한 필드만 두고 suserId 등 서버 값 바인딩을 막는다 | 7.3, 8.1 | TC-SEC-005 | |
| REQ-SEC-006 | 상태 변경 API는 PATCH/POST만 허용하고 CSRF 정책을 적용한다 | 8.2 | TC-SEC-006 | |
| REQ-NF-001 | 법규 전문보기·엑셀이 대용량 법규에서도 AS-IS 이하 시간에 동작한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 SQL(list)**: list SQL을 법규 등록현황 요구로 바꾸면(예: USE_AT 조건 추가, 정렬 변경) 현업 법규조회, 사규등록의 법규 선택 팝업(findLaw/ajaxLawList), 엑셀이 모두 바뀜. list는 CplwLrgController도 쓰는 Service 메서드 | 상 | 중 | 메뉴·용도별 조건은 파라미터로 분리, 6개 메뉴 + CplwLrg 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 전문보기**: lawAllPopupView는 법무지원 2개 메뉴와 사규 4개 메뉴(+사규 상세 팝업)가 함께 씀. 응답 구조나 'CMNL_IS' 분기를 바꾸면 사규 화면이 깨짐 | 상 | 중 | 전문보기 API 계약 고정, 사규 화면과 동시 전환 | |
| RSK-003 | **공유로 인한 변경 영향 — Service 공유**: CplwLawService를 CplwLrgController(selectProvsList, selectProvsView), CplwLrgIfController(selectProvsHistView)가 쓰므로 Service 분리·DTO 변경 시 법규 조문·법규 연계 기능이 깨짐 | 상 | 중 | CplwLaw·CplwLrg·CplwLrgIf 동시 전환 일정 | |
| RSK-004 | **공유로 인한 변경 영향 — 권한**: 사규 메뉴 4개는 `/cplw/law/*` 자원이 미등록인 상태(권한 검사 없음)에 의존해 팝업을 엶. TO-BE에서 권한을 엄격히 하면서 사규 메뉴 권한을 빠뜨리면 사규 화면의 법규 전문보기가 모두 막힘 | 상 | 상 | REQ-SEC-001 권한 매트릭스로 등록 | |
| RSK-005 | **공유로 인한 변경 영향 — 세션 VO**: CplwLaw·CplwLrg가 같은 세션 키(cplwLawVO)를 쓰므로 한쪽 검색조건 초기화 로직 수정이 다른 화면 결과를 바꿈 | 중 | 중 | 무상태 API (REQ-WEB-009) | |
| RSK-006 | 첨부 unityId를 세션 VO에서 읽는 결함을 그대로 옮기면 법규 첨부 유실 | 상 | 중 | REQ-WEB-006 | |
| RSK-007 | 수정 권한 무검증·XSS가 AS-IS 운영에 존재 | 중 | 중 | REQ-SEC-002, 003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 권한 속성이 없는 URL(update.do, 팝업 URL)의 AS-IS 실제 허용 여부 (egov-security 설정) | 8.1 | 개발팀 | | 미결 | |
| 3 | 법규 선택 팝업에 미사용 법규(USE_AT='N')를 보여야 하는지 | 6.2, REQ-DAT-006 | 사규 업무 담당 | | 미결 | |
| 4 | ajaxLawLawList(연관 법령 목록) 기능의 원래 SQL·요건 (현재 SQL 없음) | 6.2 | 개발팀/업무 담당 | | 미결 | |
| 5 | findProvs(법규 조항 선택) 팝업 필요 여부 (호출 화면 없음) | 7.1 (B) | 업무 담당 | | 미결 | |
| 6 | CPW_917_002(내규) 코드 사용 여부 → 소관부서 수정 UI 노출 조건 | 메뉴 분기 확인 사항 | 운영팀 | | 미결 | |
| 7 | 상세 화면 첨부가 실제로 세션 VO의 unityId로 동작하는지 운영 확인 | 7.5 | 개발팀 | | 미결 | |
| 8 | CPW_040302_10, _11 자원 정의 누락 | 12 | 운영팀 | | 미결 | |
| 9 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + 오버라이드 5개 + 추가 매핑 8개 | LawController (@RestController) |
| view.do / popup/view.do / modify.do (같은 selectLrgView) | GET /api/laws/{lrgId} 1개 + canEdit 플래그 |
| lawAllPopupView.do (모델 8개) | GET /api/laws/{lrgId}/full-text |
| findLaw/*.do + ajaxLawList.do | GET /api/laws/selectable |
| exceldown.do (ExcelUtil) | GET /api/laws/excel (SXSSF) |
| @SessionAttributes(CplwLawVO) | 요청 DTO |
| 세션 incMenuTyCdId JSP 분기 | 서버 권한 판단 |
| commons-validator(CplwLaw.xml: srchLrgId 필수) | @NotBlank lrgId (경로 변수) |
| EgovMap / lawMap(CLOB) | DTO + MyBatis CLOB 타입 핸들러 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] eGov 상속·사용: GenericController/GenericServiceImpl, @Mapper, EgovMap, PageBounds, BaseException (5.1)
- [x] javax: javax.servlet.http.HttpServletRequest/Response (CplwLawController.java:L7-8), javax.annotation.Resource (CplwLawServiceImpl.java:L5)
- [x] `${}`: 0건
- [x] Oracle 종속: TO_DATE/TO_CHAR, NVL, DBMS_LOB.SUBSTR, DUAL, 다중값 IN (6.2)
- [x] 상속 URL·Mapper 메서드 중 SQL 없는 것: view, save, insert, delete, duplchk, updateSttus, selectLawLawList 외 (6.2, 7.1 C)
- [x] 화면 제어만 있는 것: 관리/현업 상세 버튼 분기, 수정 권한 (8.1)
- [x] DISALLOWED_FIELDS 빈 배열 (7.3)
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 6개 메뉴 × 기능(목록·상세·수정·엑셀·전문보기·법규선택) 권한 매트릭스 확정 (REQ-SEC-001)
2. CplwLaw·CplwLrg·CplwLrgIf가 공유하는 Service 계약(DTO) 확정
3. Mapper XML 이관(결함 수정: prmlgtno, USE_AT 결정), 미존재 SQL 정리
4. 조회 API(목록·상세·전문보기·선택·엑셀)와 수정 API 구현, 첨부 unityId를 DB 기준으로 처리
5. 권한 데이터 재등록 (사규 메뉴 포함)
6. 법무지원 2개 메뉴, 사규 4개 메뉴, CplwLrg 화면 회귀 테스트
