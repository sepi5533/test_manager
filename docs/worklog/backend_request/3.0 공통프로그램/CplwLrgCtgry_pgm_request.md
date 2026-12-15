# CplwLrgCtgry 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 3개)

화면-프로그램 매핑서 3장 No.23. **법규 분류(TB_CPLW_LRG_CTGRY, 대분류=레벨1 / 중분류=레벨2)** 의 목록 조회와 일괄 저장(등록·수정·삭제)을 맡는 Controller(`/cplw/lrgctgry/*`)입니다. 관리 기능(분류관리 팝업)은 제·개정 등록(CPW_040301)에서만 쓰고, **분류 목록 조회(ajaxSelectLevelList.do)는 법령관리 3개 메뉴의 검색·입력 콤보에서 공통으로** 씁니다. 또 공통 커스텀 태그 `<ct:comm>`이 Controller를 거치지 않고 **CplwLrgCtgryMapper.selectLevelList SQL id를 직접 실행**합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040301 | 법무지원 > 법령관리 > 제·개정 등록 | 관리부서 CPW (COM_005_002) | 팝업(분류관리) + 호출(콤보) + include(태그) | ① `/cplw/lrgctgry/popup/regist.do`(분류관리 팝업) → 팝업 내 `/cplw/lrgctgry/ajaxSelectLevelList.do`, `/cplw/lrgctgry/ajaxSaveList.do` ② 제·개정 목록 대분류 변경 시 ajaxSelectLevelList.do ③ 제·개정 등록화면 로드·대분류 변경 시 ajaxSelectLevelList.do ④ 법규 정렬 관리 팝업(`/cplw/lrgsort/popup/regist.do`) 안에서 ajaxSelectLevelList.do ⑤ `<ct:comm queryKey="...CplwLrgCtgryMapper.selectLevelList">` 직접 SQL 실행 | ① CplwLrgIfList.jsp:L75, L172-175, CplwLrgCtgryRegistPopup.jsp:L108-133, L149-151, L256 ② CplwLrgIfList.jsp:L205-207 ③ CplwLrgIfRegist.jsp:L62, L111-113 ④ CplwLrgIfList.jsp:L76, L178-180, CplwLrgSortRegistPopup.jsp:L97-100 ⑤ CplwLrgIfList.jsp:L13, L19, CplwLrgIfRegist.jsp:L26 |
| CPW_040302 | 법무지원 > 법령관리 > 법규 등록현황 | 관리부서 CPW (COM_005_002) | 호출(콤보) + include(태그) | `/cplw/lrgctgry/ajaxSelectLevelList.do` (대분류 선택 시 중분류 목록) + `<ct:comm>` 대분류·중분류 직접 SQL | CplwLawList.jsp:L13, L19, L177-191 |
| CPS_040302 | 법무지원(현업) > 법령조회 > 법규조회 | 현업 CPS (COM_005_003) | 위와 동일 (같은 CplwLawList.jsp) | 위와 동일 | CplwLawList.jsp:L13, L19, L177-191 |

출처(메뉴): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L93(CPW_040301), L94(CPW_040302), L231(CPS_040302), 세 메뉴 모두 MENU_PARAM 없음. 자원: L1213-1218(CPW_040301_10~15, `/cplw/lrgctgry/popup/list.do`, `popup/search.do`, `insert.do`, `update.do`, `delete.do`, `ajaxListAll.do`), 메뉴-자원 L2623-2628. **CPW_040302·CPS_040302에는 `/cplw/lrgctgry/*` 자원이 없음**(L1223-1231, L2633-2655). 태그 구현: blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/customtag/CommTag.java:L55, L95 → blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonMapper.java:L26 (`commonMapper.list(queryKey, map)`로 SQL id 직접 실행).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

Controller에는 메뉴·권한 분기가 **전혀 없습니다**. 동작 차이는 호출 화면이 넘기는 `srchUseAt`(사용 분류만 / 전체)과 레벨 파라미터로만 생깁니다.

| 메뉴ID | 호출 지점 | srchLrgCtgryLevel | srchUpperLrgCtgryId | srchUseAt | 결과 용도 | 출처 |
|---|---|---|---|---|---|---|
| CPW_040301 | 분류관리 팝업 최초 표시(popup/regist.do) | 서버가 "1" 강제 | 서버가 "" 강제 | **설정 안 함 → 세션 VO 값 사용**(아래 S-1) | 관리 그리드 | CplwLrgCtgryController.java:L57-72 |
| CPW_040301 | 분류관리 팝업 레벨 라디오/대분류 변경 → 그리드 | 1 또는 2 | 선택한 대분류 | "" (미사용 포함 전체) | 관리 그리드 | CplwLrgCtgryRegistPopup.jsp:L149-151 |
| CPW_040301 | 분류관리 팝업 중분류 모드의 대분류 콤보 | 1 | "" | "Y" | 콤보 | CplwLrgCtgryRegistPopup.jsp:L114-115 |
| CPW_040301 | 제·개정 목록 대분류 변경 | 2 | 선택값 | "Y" | 중분류 검색 콤보 | CplwLrgIfList.jsp:L205-207 |
| CPW_040301 | 제·개정 등록화면 | 2 | 선택값 | "Y" | 중분류 입력 콤보 | CplwLrgIfRegist.jsp:L62, L111-113 |
| CPW_040301 | 법규 정렬 관리 팝업 | 1/2 | 선택값 | "Y" | 분류 콤보 | CplwLrgSortRegistPopup.jsp:L97-100 |
| CPW_040302, CPS_040302 | 법규 목록 대분류 변경 | 2 | 선택값 | "Y" | 중분류 검색 콤보 | CplwLawList.jsp:L177-179 |
| 3개 메뉴 공통 | `<ct:comm>` 태그(서버 렌더링 시 SQL 직접) | 1 / 2 | 2일 때 선택 대분류(없으면 "X") | CplwLrgIfRegist만 "Y", CplwLawList·CplwLrgIfList는 **미지정 → 미사용 대분류도 검색 콤보에 표시**(반면 중분류 ajax는 "Y"로 필터 → 불일치) | 콤보 초기값 | CplwLawList.jsp:L13-19, CplwLrgIfList.jsp:L13-19, CplwLrgIfRegist.jsp:L26 |

### 세션 VO 공유로 인한 메뉴 간 간섭 (소스 확인 결과)

`@SessionAttributes(types=CplwLrgCtgryVO.class)`(CplwLrgCtgryController.java:L29)로 세션 키 `cplwLrgCtgryVO`를 씁니다. 이 키를 쓰는 Controller는 이것 하나지만, **3개 메뉴의 5개 화면이 같은 세션 객체를 ajax로 갱신**합니다. ajaxSelectLevelList의 `@ModelAttribute` entity는 세션 객체에 요청 파라미터를 덮어쓴 것이고, 응답 모델에 그대로 남아 요청 종료 시 세션에 다시 저장됩니다.

| No | 시나리오 | 결과 | 근거 |
|---|---|---|---|
| S-1 | 법규 등록현황/법규조회(CPW·CPS_040302) 또는 제·개정 목록·등록에서 대분류를 고른 뒤(srchUseAt="Y"가 세션에 저장) 제·개정 등록(CPW_040301)의 "분류관리" 팝업을 엶 | popup/regist.do는 레벨·상위만 초기화하고 srchUseAt은 그대로 → **최초 대분류 그리드에 미사용(USE_AT='N') 대분류가 빠짐** → 관리자가 미사용 분류를 다시 사용으로 바꿀 수 없음(레벨 라디오를 바꿔야 전체가 보임). 다른 메뉴의 조회 동작이 관리 화면 결과를 바꾸는 공유 결함 (결함 의심) | CplwLrgCtgryController.java:L57-64, CplwLrgCtgryMapper.xml:L19-21, CplwLawList.jsp:L178, CplwLrgIfRegist.jsp:L112 |
| S-2 | ajaxSelectLevelList / ajaxSaveList 응답 | jsonView가 모델 전체를 직렬화 → `list` 외에 **세션 VO `cplwLrgCtgryVO`(suserId 등 CommonVO 필드 포함)가 JSON에 노출** | CplwLrgCtgryController.java:L97-99, L113-120, 공통 기준선(jsonView MappingJackson2JsonView) |
| S-3 | ajaxSaveList 요청 | 같은 요청의 배열 파라미터(lrgCtgryNm 등)가 세션 VO의 String 필드에도 바인딩되어(콤마 결합) 세션에 남음 → 이후 화면 영향은 낮음(확인 필요) | CplwLrgCtgryController.java:L84 |

**메뉴 분기·공유 관련 확인 사항**

| 항목 | 내용 | 출처 |
|---|---|---|
| 조회 URL이 어느 메뉴에도 권한 등록 안 됨 | 실제 쓰는 3개 URL(popup/regist.do, ajaxSaveList.do, ajaxSelectLevelList.do)은 TB_COSY_RSC에 없음. 등록된 6개(popup/list.do, popup/search.do, insert.do, update.do, delete.do, ajaxListAll.do)는 화면이 쓰지 않음(popup/list·search는 매핑 자체가 없음) → **분류 일괄 저장(ajaxSaveList)이 권한 검사 없이 로그인 사용자 누구나 호출 가능한 것으로 보임** (확인 필요) | INSERT_CPSOL_MENU.sql:L1213-1218, context-security.xml:L102-133 |
| 하위 존재 시 삭제·미사용 금지가 화면에만 있음 | lowerCnt>0이면 삭제 버튼 숨김·사용여부 select disabled. 저장 직전 disabled를 풀어 값은 전송되며 서버는 lowerCnt를 검사하지 않음 → 요청 조작으로 하위 분류·법규가 있는 분류 삭제/미사용 가능 → TB_CPLW_LRG_IF.UPPER_LRG_CTGRY_ID 고아 데이터 | CplwLrgCtgryRegistPopup.jsp:L54, L60-62, L169-174, L208-212, L252-254, CplwLrgCtgryServiceImpl.java:L32-49 |
| 저장 후 opener 이동 고정 | 저장 성공 시 `opener.goAction('/cplw/lrgif/list.do')` → 팝업을 연 화면이 제·개정 목록일 때만 정상 | CplwLrgCtgryRegistPopup.jsp:L257-259 |
| 태그의 SQL 직접 실행 | `<ct:comm>`이 Mapper namespace·id 문자열(`com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList`)을 직접 참조 → Mapper 이름·SQL id·파라미터명(srchLrgCtgryLevel, srchUpperLrgCtgryId, srchUseAt) 변경 시 3개 JSP(5곳)가 깨짐 | CplwLawList.jsp:L13, L19, CplwLrgIfList.jsp:L13, L19, CplwLrgIfRegist.jsp:L26 |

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
| CplwLrgCtgryController.java, CplwLrgCtgryService.java, CplwLrgCtgryServiceImpl.java, CplwLrgCtgryMapper.java, CplwLrgCtgryVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgctgry/ |
| CplwLrgCtgryMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lrgctgry/CplwLrgCtgryMapper.xml |
| CplwLrgCtgryRegistPopup.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lrgctgry/ |
| CplwLrgIfList.jsp, CplwLrgIfRegist.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lrgif/ |
| CplwLrgSortRegistPopup.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lrgsort/ |
| CplwLawList.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/law/ |
| GenericController.java / GenericServiceImpl.java / GenericMapper.java / AnnotationCommandArrayArgumentResolver.java / GenericCode.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| CommonVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java |
| context-idgen.xml / context-security.xml | blueit/cpms/src/main/resources/spring/ |
| INSERT_CPSOL_MENU.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| CREATE_TB_CPSOL.sql | blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql |
| message-common.properties | blueit/cpms/src/main/resources/message/message-common.properties |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLrgCtgryController (사용 메뉴 3개) / 법규 분류(대·중분류) 조회·일괄 관리 (CplwLrgCtgryController, CplwLrgCtgryService, CplwLrgCtgryServiceImpl, CplwLrgCtgryMapper, CplwLrgCtgryVO, CplwLrgCtgryMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 1개(CplwLrgCtgryRegistPopup)와 분류 콤보를 쓰는 화면 4개(CplwLawList, CplwLrgIfList, CplwLrgIfRegist, CplwLrgSortRegistPopup)를 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLrgCtgryController(130줄), CplwLrgCtgryService(19줄), CplwLrgCtgryServiceImpl(51줄), CplwLrgCtgryMapper(18줄), CplwLrgCtgryVO(127줄), CplwLrgCtgryMapper.xml(52줄, SQL 4개), CplwLrgCtgryRegistPopup.jsp(262줄)의 서버 계약, ID 채번 Bean(cplwLrgCtgryIdGnrService) |
| 제외 범위 | 분류를 쓰는 CplwLaw(법규 목록), CplwLrgIf(제·개정 등록), CplwLrgSort(정렬 관리) 프로그램과 공통 태그(CommTag) — 의존 관계만 기술 |
| 전환 원칙 | 분류 조회 API 1벌을 법령관리 3개 메뉴·5개 화면이 공유, 관리(저장) API는 CPW_040301 권한으로 제한, 하위 존재 검사 서버화 |
| 전제 조건 | TB_CPLW_LRG_CTGRY 스키마 변경 없음 (CREATE_TB_CPSOL.sql:L5376-5401) |
| 제약 사항 | `<ct:comm>` 태그가 SQL id를 직접 참조 → SQL id·파라미터명 변경 시 화면 동시 수정 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 법규 분류(LRG_CTGRY) | TB_CPLW_LRG_CTGRY. LRG_CTGRY_LEVEL 1=대분류, 2=중분류. 중분류는 UPPER_LRG_CTGRY_ID로 대분류를 가리킴 |
| 법규정보(LRG_IF) | TB_CPLW_LRG_IF. UPPER_LRG_CTGRY_ID로 중분류를 가리킴 (CREATE_TB_CPSOL.sql:L5405-5409) |
| lowerCnt | 하위 건수. 대분류는 하위 중분류 수, 중분류는 소속 법규정보 수 (CplwLrgCtgryMapper.xml:L13-16) |
| editTy | 일괄 저장 행 구분. I 입력, U 수정, D 삭제 (CplwLrgCtgryVO.java:L19-20) |
| @CommandArray | 같은 이름의 요청 파라미터 배열을 인덱스별 VO 리스트로 만드는 사내 ArgumentResolver |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CplwLrgCtgryController.java:L7-8, CplwLrgCtgryServiceImpl.java:L6-7 |
| 퍼시스턴스 | MyBatis (EgovMap resultType) | MyBatis 3.5+ | 변경 | CplwLrgCtgryMapper.xml:L6 |
| ID 채번 | EgovTableIdGnrServiceImpl (TB_COCM_IDGEN) | DB 시퀀스 또는 자체 채번 컴포넌트 | 대체 | context-idgen.xml:L215-226 |
| 배열 바인딩 | AnnotationCommandArrayArgumentResolver(@CommandArray) | @RequestBody List<DTO> (JSON) | 대체 | CplwLrgCtgryController.java:L84 |
| 뷰 | JSP + Tiles3 (tilespopup) | 제거(REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CplwLrgCtgryVO.class)` — 5개 화면이 같은 세션 VO를 ajax로 갱신 (공유 현황 S-1). VO 주석에도 "sessionAttributes때문에 별도로 선언" 검색 필드가 있음(CplwLrgCtgryVO.java:L22-25) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cplw.lrgctgry | 법규 분류 조회·관리 | 5 | 이 문서 대상 |
| com.tyli.cpms.cosy.util.customtag.CommTag | 공통 콤보 태그 | - | selectLevelList SQL을 직접 실행 (의존) |
| com.tyli.cpms.cplw.law / lrgif / lrgsort | 분류를 검색·입력 콤보로 사용 | - | URL 호출 의존 (공유 현황) |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 345줄 | |
| Controller 수 / URL 수 | 1 / 오버라이드 1개(exceldown) + 추가 @RequestMapping 3개(popup/regist, ajaxSaveList, ajaxSelectLevelList) + 상속 URL | 화면 실사용 URL 3개 |
| SQL Mapper XML / SQL 문 수 | 1 / 4 (select 1, insert 1, update 1, delete 1) | `list`·`view`·`saveList` 등 없음 (6.2) |
| JSP 수 | 1 (+ 호출 화면 4개) | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CplwLrgCtgryController.java:L24-25 |
| 2 | egovframework.rte (fdl.idgnr) | 미확인 | EgovIdGnrService (분류 ID 채번) | DB 시퀀스 / 자체 채번 | - | 대체 | CplwLrgCtgryServiceImpl.java:L14, L20-21 |
| 3 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CplwLrgCtgryMapper.java:L9-10 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | 분류 엑셀(동작 안 함, 7.1 C) | 제거 또는 POI 최신 | - | 제거 | CplwLrgCtgryController.java:L37-54 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| eGov RTE idgnr | 미확인 | javax·eGov 의존, TB_COCM_IDGEN 테이블 락 기반 | DB 시퀀스 | context-idgen.xml:L215-226 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import 전수 확인 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do 파라미터 치환 → 분류명에 `(`, `)`, `'`가 있으면 `&#40;` 등으로 바뀌어 저장됨 (확인 필요) | 입력 원문 저장 + 출력 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L51, blueit/cpms/src/main/java/com/tyli/com/cmm/filter/HTMLTagFilterRequestWrapper.java:L64-69 |
| Servlet | DispatcherServlet | | *.do | REST URL 정책 | web.xml:L81 |
| Filter | springSecurityFilterChain | | DB 기반 URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| dispatcher-servlet.xml | AnnotationCommandArrayArgumentResolver | @CommandArray 배열 바인딩 | JSON @RequestBody | 대체 | 공통 기준선(L32) |
| context-mapper.xml | mapperLocations oracle/** | CplwLrgCtgryMapper.xml 로딩 | mybatis.mapper-locations | 변경 | 공통 기준선 |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `*Impl.*` | saveList 일괄 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-idgen.xml | cplwLrgCtgryIdGnrService (EgovTableIdGnrServiceImpl, table=TB_COCM_IDGEN, tableName=TB_CPLW_LRG_CTGRY, blockSize=1), cplwLrgCtgryStrategy (prefix `LCC_`, 10자리, 0 채움) | 분류 ID 채번 | DB 시퀀스 + 접두어 포맷 | 대체 | context-idgen.xml:L213-226 (주석의 예시 "LIP_"는 오기) |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L102-133 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.lrg.upperMng (분류관리) | 라벨 | 팝업 제목 | messages.properties / React i18n | message-common.properties:L3108, CplwLrgCtgryController.java:L70 |
| message-common.properties | **cpw.lrg.info 중복**: L3002 "법규 현황", L3098 "법규 연계 목록" / **cpw.lrg.lrgNm 중복**: L3019 "규정명", L3104 "법규명" | 나중 값 적용 | 분류 엑셀 제목·헤더 | 키 정리 | CplwLrgCtgryController.java:L45, L49 |
| message-common.properties | cpw.ca.planstdr.jobType(대상업무), cpw.lrg.bestUpperLrgCtgryId(대분류), cpw.lrg.upperLrgCtgryId(중분류), common.useAt | 라벨 | 분류 엑셀 헤더 | - | message-common.properties:L1522, L3109, L3111 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController (사내, eGov 기반) | 상속 (기본 생성자) | CplwLrgCtgryController.java:L30-34 | 상속 URL 22종 자동 생성 | 상속 제거, 분류 조회·일괄 저장 API만 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLrgCtgryServiceImpl.java:L18 | 공통 CRUD (상속 URL에서 사용) | 일반 @Service | 하 |
| EgovIdGnrService | 주입 | CplwLrgCtgryServiceImpl.java:L20-21, L38 | 분류 ID(LCC_0000000001) | DB 시퀀스 | 중 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 | CplwLrgCtgryMapper.java:L12, L17 | 분류 목록 | DTO | 하 |
| @CommandArray (사내 ArgumentResolver) | 파라미터 | CplwLrgCtgryController.java:L84 | 행 배열 → VO 리스트 | JSON 배열 DTO | 중 |
| BaseException / EgovBizException | throws/catch | CplwLrgCtgryController.java 전반 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| @SessionAttributes | 클래스 | CplwLrgCtgryController.java:L29 | 검색조건 세션 | 제거 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 공통 콤보 태그 | com.tyli.cpms.cosy.util.customtag.CommTag + CommonMapper | Y | 3개 JSP 5곳에서 selectLevelList 직접 실행 | 분류 조회 API 호출로 대체 | CommTag.java:L55, L95 |
| 엑셀 | ExcelUtil | Y | 분류 엑셀(SQL 없음으로 동작 불가) | 요건 확인 후 제거/신규 | CplwLrgCtgryController.java:L37-54 |
| 첨부·결재 | FileService / SanctnService | - | 오버라이드 없음 → 상속 insert/update/delete URL이 GenericServiceImpl을 거치면 comFile·getSanctnId·comSanctn 호출 | 상속 URL 제거 | GenericServiceImpl.java:L110-146 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | (미결) | 발주 기관 의무 여부 |
| 공유 방식 | ① 메뉴별 API ② 분류 조회 공통 API + 관리 API 권한 분리 | ② 권장 | 조회는 3개 메뉴 5개 화면 공통, 관리는 CPW_040301 전용 |
| ID 채번 | ① TB_COCM_IDGEN 유지 ② DB 시퀀스 | (미결) | 기존 데이터 ID가 `LCI_001` 형식(초기 데이터)과 `LCC_`+10자리(채번) 혼재 → 포맷 유지 필요 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 기준선 | Hikari | 채번 Bean도 같은 dataSource 사용 (context-idgen.xml:L216) |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lrgctgry/CplwLrgCtgryMapper.xml | MyBatis | CplwLrgCtgryMapper | 4 (select 1, insert 1, update 1, delete 1) | SYSDATE, 스칼라 서브쿼리 COUNT | namespace 유지(태그 의존), EgovMap→DTO | 하 | CplwLrgCtgryMapper.xml:L1-52 |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 메뉴·화면 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| selectLevelList | select (EgovMap) | TB_CPLW_LRG_CTGRY A, (서브쿼리) TB_CPLW_LRG_CTGRY, TB_CPLW_LRG_IF | ajaxSelectLevelList.do (3개 메뉴 5개 화면), popup/regist.do (CPW_040301), **`<ct:comm>` 태그 직접 실행 (3개 메뉴)** | srchLrgCtgryLevel(필수, 없으면 0건), srchUseAt, srchUpperLrgCtgryId | - (CASE + 스칼라 서브쿼리, 표준 SQL에 가까움) | 없음 | LOWER_CNT로 하위 건수 제공. ORDER BY SORT_SN | L6-26 |
| insert | insert | TB_CPLW_LRG_CTGRY | ajaxSaveList.do(editTy=I, ID 채번 후) / 상속 insert.do·ajaxInsert.do(채번 없음 → PK NULL 오류) | lrgCtgryId, lrgCtgryNm, lrgCtgryLevel, upperLrgCtgryId, useAt, sortSn, **suserId** | SYSDATE | 없음 | RGS/UPD_USER_ID = 요청 바인딩 값(8.1) | L28-34 |
| update | update | TB_CPLW_LRG_CTGRY | ajaxSaveList.do(editTy=U) / 상속 update.do·ajaxUpdate.do | lrgCtgryNm, lrgCtgryLevel, upperLrgCtgryId, useAt, sortSn, suserId, lrgCtgryId | SYSDATE | 없음 | 레벨·상위 분류까지 변경 가능 → 계층 깨짐 가능 | L36-46 |
| delete | delete | TB_CPLW_LRG_CTGRY | ajaxSaveList.do(editTy=D) / 상속 delete.do·ajaxDelete.do | lrgCtgryId | - | 없음 | **하위 존재 검사 없음** (화면에서만 차단) | L48-51 |

- **Mapper 인터페이스에 있으나 XML에 없는 id**: `saveList`(CplwLrgCtgryMapper.java:L15 — 서비스는 행별 insert/update/delete로 처리하므로 호출 없음, 미사용 선언), GenericMapper의 `list`·`view`·`duplchk`·`save`·`updateSttus`(GenericMapper.java:L11-25) → 상속 list.do·search.do·listAll.do·view.do·modify.do·ajaxList.do·ajaxListAll.do·ajaxView.do·ajaxDuplChk.do·save.do·updateSttus.do·exceldown.do(오버라이드)·exceldownJxls.do·exceldownJsp.do 모두 실패.
- **엑셀 오버라이드 결함**: exceldown이 service.list(entity)를 부르지만 `list` SQL이 없어 BindingException, try/catch 없음 → 오류 페이지. 셀 키(jobTypeCdNm, bestUpperLrgCtgryNm, upperLrgCtgryNm, lrgCtgryNm, useAtNm) 중 jobTypeCdNm·useAtNm은 어떤 SQL·VO에도 없음 → 다른 프로그램 코드를 복사한 흔적으로 보임. 호출 화면 없음 (CplwLrgCtgryController.java:L37-54).
- **SQL Injection 위험 (`${}`)**: 0건 (전수 검색).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | `*Impl.*` rollback-for=Exception + GenericServiceImpl 클래스 레벨 @Transactional(@Inherited) | CplwLrgCtgryServiceImpl.saveList 전체가 1 트랜잭션 → 한 행 실패 시 전체 롤백 | 동일 (`@Transactional` 일괄 저장) | GenericServiceImpl.java:L26, 공통 기준선 |
| 컨트롤러 예외 처리 | 서비스 예외를 Controller가 잡아 실패 메시지로 응답 (롤백은 서비스 경계에서 이미 수행) | ajaxSaveList | 동일 의미 유지 + HTTP 상태 | CplwLrgCtgryController.java:L88-96 |
| ID 채번 트랜잭션 | EgovTableIdGnrServiceImpl이 TB_COCM_IDGEN을 갱신. 업무 트랜잭션 롤백 시 채번 값도 롤백되는지(같은 트랜잭션 참여 여부)는 eGov 버전 소스 부재로 확인 필요 | I 행마다 getNextStringId 1회 | DB 시퀀스(롤백 무관, 간극 허용) | CplwLrgCtgryServiceImpl.java:L37-39 |
| 행 처리 순서 | 요청 배열 순서대로 I/U/D 처리 (삭제 행은 폼 끝 `#delItemList`에 붙어 마지막에 처리) | - | 순서 의존 없음 확인 | CplwLrgCtgryServiceImpl.java:L32-49, CplwLrgCtgryRegistPopup.jsp:L69, L213-216 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 분류 ID(LRG_CTGRY_ID) | EgovTableIdGnrService `cplwLrgCtgryIdGnrService.getNextStringId()` → `LCC_` + 10자리 0 채움 (예: LCC_0000000011) | TB_COCM_IDGEN (TABLE_NAME='TB_CPLW_LRG_CTGRY'). **해당 TB_COCM_IDGEN 초기 INSERT는 주석 처리**(blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L84) → 운영 DB 행 존재 여부 확인 필요(없으면 분류 등록 실패) | DB 시퀀스 또는 자체 채번 컴포넌트, 기존 최대값 이후부터 시작 |
| 초기 데이터 ID 형식 | `LCI_001` 형식으로 직접 적재 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS_LRG.sql:L3-6 | 두 형식 공존을 전제로 VARCHAR2(30) 유지 |
| 상속 insert.do | 채번 없이 mapper.insert → LRG_CTGRY_ID='' (Oracle NULL) → PK 위반 | - | 상속 URL 제거 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cplw/lrgctgry/*")` (CplwLrgCtgryController.java:L28). 기본 생성자 → 뷰 경로 `tilessub/cplw/lrgctgry/CplwLrgCtgry{List|View|Regist}`(해당 JSP 없음), 팝업은 `tilespopup/cplw/lrgctgry/CplwLrgCtgryRegistPopup`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLrgCtgryController (**추가**) | /cplw/lrgctgry/ajaxSelectLevelList.do | POST(goAjax) | ModelAndView(jsonView) | {list:[{lrgCtgryId, lrgCtgryNm, upperLrgCtgryId, lrgCtgryLevel, sortSn, useAt, lowerCnt}], cplwLrgCtgryVO} | CplwLawList.jsp:L179 (CPW_040302, CPS_040302), CplwLrgIfList.jsp:L207, CplwLrgIfRegist.jsp:L113, CplwLrgSortRegistPopup.jsp:L100, CplwLrgCtgryRegistPopup.jsp:L115, L151 (CPW_040301) | GET /api/law-categories?level=1\|2&upperId=&useAt= | 변경 | CplwLrgCtgryController.java:L105-121 |
| CplwLrgCtgryController (**추가**) | /cplw/lrgctgry/popup/regist.do | POST(goPopupPost, 파라미터 없음) | String(뷰) | tilespopup CplwLrgCtgryRegistPopup (list=대분류 목록, POPUP_TITLE=분류관리) | CplwLrgIfList.jsp:L75, L172-175 (CPW_040301) | React 모달 + 위 조회 API(level=1, useAt 미지정) | 변경 | CplwLrgCtgryController.java:L56-72 |
| CplwLrgCtgryController (**추가**) | /cplw/lrgctgry/ajaxSaveList.do | POST(goAjaxSubmit, form1 전체) | ModelAndView(jsonView) | {resultCd S/F, message} | CplwLrgCtgryRegistPopup.jsp:L256 (CPW_040301) | PUT /api/law-categories (JSON 배열 [{editTy, lrgCtgryId, lrgCtgryNm, lrgCtgryLevel, upperLrgCtgryId, useAt, sortSn}]) 또는 POST /api/law-categories/batch | 변경 | CplwLrgCtgryController.java:L83-100 |
| (Controller 미경유) `<ct:comm>` | 서버 렌더링 시 SQL `CplwLrgCtgryMapper.selectLevelList` 직접 | - | - | 콤보 옵션 | CplwLawList.jsp:L13, L19, CplwLrgIfList.jsp:L13, L19, CplwLrgIfRegist.jsp:L26 | 위 조회 API로 통합 (React 콤보 컴포넌트) | 대체 | CommTag.java:L95 |

**(B) 추가 매핑이지만 호출 화면이 없는 URL**: 해당 없음.

**(C) 상속만 된 URL (TO-BE 제거, AS-IS 위험)**

| URL | 동작 / 문제 | 권한 등록 | 출처 |
|---|---|---|---|
| list.do, search.do, listAll.do, searchAll.do, view.do, modify.do, regist.do | `list`·`view` SQL 없음 + 뷰 JSP(CplwLrgCtgryList/View/Regist) 없음 → 실패 | 미등록 | GenericController.java:L143-261 |
| ajaxList.do, **ajaxListAll.do**, ajaxView.do, ajaxDuplChk.do | SQL 없음 → 예외 삼킴, 빈 JSON | **ajaxListAll.do 등록(CPW_040301_15)** | GenericController.java:L436-526 |
| **insert.do**, ajaxInsert.do | fileService.comFile·sanctnService.getSanctnId 실행 후 채번 없이 insert → PK NULL 오류 | **insert.do 등록(CPW_040301_12)** | GenericController.java:L308-332, L572-596, GenericServiceImpl.java:L110-120 |
| **update.do**, **ajaxUpdate.do** | 단건 수정 **동작함**(첨부·결재 공통 처리 포함). update.do는 이후 view.do 리다이렉트에서 실패 | **update.do 등록(CPW_040301_13)**, ajaxUpdate 미등록 | GenericController.java:L343-367, L607-631 |
| **delete.do**, **ajaxDelete.do** | comFile("D")·comSanctn("D") 후 **분류 삭제 동작함, 하위 존재 검사 없음**. delete.do는 이후 list.do 리다이렉트에서 실패 | **delete.do 등록(CPW_040301_14)**, ajaxDelete 미등록 | GenericController.java:L407-424, L669-687, GenericServiceImpl.java:L142-146 |
| save.do, ajaxSave.do, updateSttus.do, ajaxUpdateSttus.do | SQL 없음 → 실패 | 미등록 | GenericController.java:L273-297, L378-395, L537-561, L642-659 |
| exceldown.do (오버라이드) | `list` SQL 없음 → 오류 페이지 (6.2) | 미등록 | CplwLrgCtgryController.java:L37-54 |
| exceldownJxls.do, exceldownJsp.do | VO에 엑셀 메서드·SQL 없음 → 실패 | 미등록 | GenericController.java:L710-755 |
| (등록만 된 자원) popup/list.do, popup/search.do | Controller 매핑 없음 → 404 | 등록(CPW_040301_10, _11) | INSERT_CPSOL_MENU.sql:L1213-1214 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cplw/lrgctgry/{동작}.do + 팝업 전용 URL + 태그 직접 SQL | /api/law-categories (조회 GET 1개, 일괄 저장 PUT 1개) |
| 조회 파라미터 | srchLrgCtgryLevel·srchUpperLrgCtgryId·srchUseAt (세션 VO에 누적) | level, upperId, useAt 쿼리 파라미터(무상태). useAt 미지정 = 전체 |
| 일괄 저장 | form 배열 파라미터 + @CommandArray, 인덱스 정렬에 의존 | JSON 배열 DTO, 행마다 editTy 명시, 서버 검증(필수값·정렬번호 숫자·하위 존재) |
| 응답 형식 | jsonView(모델 전체 직렬화, 세션 VO 포함) | 공통 응답 포맷, 필요한 필드만 |
| 오류 응답 | resultCd=F + message (HTTP 200) | HTTP 상태 + 오류 바디 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, 시스템 로그 | *.do | Security + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L130-148 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | VO의 **모든 setter 이름**에 대해 request.getParameterValues로 인덱스별 VO 생성 → WebDataBinder를 거치지 않아 @InitBinder 제한이 적용되지 않음. `suserId` 파라미터를 보내면 RGS/UPD_USER_ID 위조 가능 | ajaxSaveList.do | JSON DTO에 suserId 없음, 서버에서 인증 사용자 주입 | AnnotationCommandArrayArgumentResolver.java:L122-155, L199-210 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | WebDataBinder | 금지 필드 없음 → entity(세션 VO)에 suserId 등 전 필드 바인딩 | /cplw/lrgctgry/* | DTO 필드 제한 | CplwLrgCtgryController.java:L123-128 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 예외 삼킴 | popup/regist·ajaxSelectLevelList 실패 시 빈 목록 (CplwLrgCtgryController.java:L65-69, L114-118). 화면 JS는 `result.list.length`를 바로 읽어 JS 오류 (CplwLrgCtgryRegistPopup.jsp:L116, CplwLawList.jsp:L185) | @RestControllerAdvice + HTTP 상태, 프론트 오류 처리 |
| 저장 실패 메시지 | EgovBizException은 메시지 갱신 없이 기본 실패 메시지, 그 외 예외는 getExceptionMsg (CplwLrgCtgryController.java:L92-96) | 업무 예외 메시지 코드 체계 |
| exceldown 무처리 | BindingException → 오류 페이지 | 제거 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 | 해당 없음 (상속 insert/update/delete URL이 공통 comFile을 부를 수 있으나 분류에는 첨부 키 없음) | - | 상속 URL 제거 |
| 엑셀 다운로드 | 오버라이드 존재하나 SQL 없음·호출 화면 없음 → 기능 없음 | - | 요건 확인 후 제거(REQ-WEB-004) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 | 공통 정책 |
| 분류관리 팝업 | window.open + POST 팝업을 React 모달로 전환. 저장 후 `opener.goAction('/cplw/lrgif/list.do')` 대신 호출 화면에 이벤트로 알리고 각 화면이 분류 콤보를 다시 조회 |
| 분류 콤보 | `<ct:comm>` 서버 렌더링 + ajax 조회를 공통 React 콤보 컴포넌트(대분류→중분류 연동) 하나로 통합, useAt 기본값 정책 통일 |
| @SessionAttributes | 제거 (공유 현황 S-1~S-3 해소) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 구조 | TB_COSY_RSC + MENU_RSC + AUTH_MENU_RSC, regex | 메뉴ID 기준 AuthorizationManager | context-security.xml:L102-133 |
| 등록 자원 (CPW_040301) | popup/list.do, popup/search.do(매핑 없음), insert.do, update.do, delete.do, ajaxListAll.do — **화면이 쓰는 URL과 하나도 일치하지 않음** | 실제 API 기준 재등록 | INSERT_CPSOL_MENU.sql:L1213-1218, L2623-2628 |
| **미등록 URL** | popup/regist.do, **ajaxSaveList.do**, ajaxSelectLevelList.do, ajaxUpdate.do, ajaxDelete.do 등 → 권한 속성이 없어 로그인 사용자 누구나 호출 가능한 것으로 보임 (확인 필요). 특히 분류 일괄 등록·수정·삭제가 무권한 | 일괄 저장은 CPW_040301 권한 보유자(관리부서 ROLE_ADMIN·MANAGE·CNFIT)만, 조회는 CPW_040301·CPW_040302·CPS_040302 권한 보유자 | DATABASE 전체 grep 결과 0건 |
| 메뉴별 권한 차이 | CPW_040301: 관리부서 역할. CPW_040302: 관리부서 역할. CPS_040302: 현업 역할(ROLE_STOPRT 등 전 직원) — 현업도 분류 조회는 필요 | REQ-SEC-001 | INSERT_CPSOL_MENU.sql:L3112-3150 |
| 관리 서버 검증 | **없음**. 하위 존재 시 삭제·미사용 금지, 필수값(분류명·정렬번호), 정렬번호 숫자 검사가 모두 JS에만 있음. 레벨·상위 분류 변경도 무제한 | 서버 검증 | CplwLrgCtgryRegistPopup.jsp:L54, L60-62, L209-212, L222-245, CplwLrgCtgryServiceImpl.java:L32-49 |
| 세션 사용자 | RGS_USER_ID/UPD_USER_ID에 VO의 suserId 사용. 기본값은 VO 생성 시 CommonUtil.getUserId()지만 @CommandArray가 요청 파라미터 `suserId`로 덮어쓸 수 있음 | 인증 사용자 서버 주입 | CommonVO.java:L126, CplwLrgCtgryMapper.xml:L32, L44, AnnotationCommandArrayArgumentResolver.java:L143-151 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (6.2)
- [ ] 권한 우회: ajaxSaveList·ajaxUpdate·ajaxDelete 미등록·무검증 (8.1)
- [ ] 감사 필드 위조: suserId 파라미터로 등록자·수정자 위조 (7.3, 8.1)
- [ ] **저장형 XSS 의심**: 분류명을 JS 문자열 결합으로 옵션 HTML에 삽입 (`"<option value='"+vo.lrgCtgryId+"' ...>"+vo.lrgCtgryNm+"</option>"`, CplwLawList.jsp:L189, CplwLrgIfRegist.jsp:L123). HTMLTagFilter가 저장 시 `<`, `>`를 치환하므로 실제 위험은 낮으나 필터 제거 시 노출 (확인 필요)
- [ ] 응답 정보 노출: jsonView가 세션 VO 전체(suserId 등) 반환 (공유 현황 S-2)
- [ ] 데이터 무결성: 하위 존재 분류 삭제 가능 (6.2 delete)
- [ ] CSRF: 상태 변경 URL이 GET도 허용(@RequestMapping 메서드 미지정)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cplw/lrgctgry 패키지에서 org.quartz/@Scheduled 0건 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | 내부 (com.tyli.cpms.cosy.sanctn) | - | - | 화면 기능(ajaxSaveList)은 결재 미사용. 상속 insert/update/delete URL은 GenericServiceImpl을 통해 sanctnService.getSanctnId/comSanctn을 호출하지만 분류에는 결재 키가 없어 실효 없음(확인 필요) | - | 해당 없음 (상속 URL 제거) | GenericServiceImpl.java:L110-146 |
| 외부 시스템 | - | - | - | 없음 | - | 해당 없음 | 검색 결과 HttpURLConnection 등 0건 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 접속 로그 | CustomInterceptor 시스템 로그 | 감사 로그 유지 |
| 변경 이력 | RGS/UPD_USER_ID·DT만 (삭제는 이력 없음, 물리 삭제) | 삭제 이력 필요 여부 결정 |
| 예외 | StringUtil.exceptionMsg 후 삼킴 | 공통 예외 처리 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 | 공통 TO-BE | |
| 채번 데이터 | TB_COCM_IDGEN 'TB_CPLW_LRG_CTGRY' 행 초기 INSERT 주석 처리 | TO-BE 시퀀스 시작값 = 기존 LCC_ 최대 번호 + 1 | INSERT_COMSOL_BASIS.sql:L84 |
| 권한 데이터 | 실제 URL과 불일치하는 CPW_040301_10~15 | TO-BE 자원 재작성 | INSERT_CPSOL_MENU.sql:L1213-1218 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 분류 조회(LOWER_CNT 스칼라 서브쿼리 포함) 응답 시간 | AS-IS 이하 | 화면 5곳 동시 호출 테스트 |
| NF-002 | 정합성 | 일괄 저장 중 1행 실패 시 전체 롤백 | 100% | 실패 주입 테스트 |
| NF-003 | 정합성 | 같은 조건으로 3개 메뉴에서 조회한 분류 목록 동일, 이전 화면 상태와 무관 | 100% | 시나리오 테스트(S-1) |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | selectLevelList(레벨·상위·사용여부 조합, LOWER_CNT), saveList(I/U/D 혼합, 채번) | 주요 분기 |
| 메뉴별 API 비교 | CPW_040301(관리 팝업·제·개정 목록/등록·정렬 팝업), CPW_040302·CPS_040302(법규 목록 콤보)를 각 역할로 호출 | 공유 현황 표와 일치, 권한 결함 수정분 제외 |
| 콤보 회귀 | `<ct:comm>` 대체 후 CplwLawList, CplwLrgIfList, CplwLrgIfRegist 초기 콤보 값 동일 | 일치(useAt 정책 변경분 제외) |
| 세션 간섭 회귀 | 법규 목록에서 대분류 선택 후 분류관리 팝업 → 미사용 대분류 표시 | TO-BE는 항상 전체 표시 |
| 무결성 | 하위 존재 분류 삭제·미사용 요청 → 서버 거부 | 거부 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController·GenericServiceImpl 상속을 제거하고 분류 조회·일괄 저장 2개 기능만 REST 엔드포인트로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EgovIdGnrService(TB_COCM_IDGEN, LCC_ 10자리) 채번을 DB 시퀀스 또는 자체 채번 컴포넌트로 바꾸고 기존 ID 형식(LCI_/LCC_)과 충돌하지 않게 한다 | 6.4 | TC-EGV-002 | |
| REQ-EGV-003 | @CommandArray 배열 바인딩을 JSON 배열 DTO로 대체한다 | 5.1, 7.3 | TC-EGV-003 | |
| REQ-EGV-004 | EgovMap 반환을 분류 DTO(id, name, level, upperId, sortSn, useAt, lowerCnt)로 대체한다 | 6.2 | TC-EGV-004 | |
| REQ-EGV-005 | 예외 삼킴을 없애고 조회 실패 시 HTTP 오류를 반환한다 | 7.4 | TC-EGV-005 | |
| REQ-DAT-001 | CplwLrgCtgryMapper.xml SQL 4개를 이관하고 결과가 AS-IS와 같아야 한다. 미사용 Mapper 메서드(saveList)는 제거한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 일괄 저장은 한 트랜잭션으로 처리하고 1행 실패 시 전체 롤백한다 | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 하위 중분류(레벨1) 또는 소속 법규정보(레벨2)가 있는 분류는 서버에서 삭제·미사용 변경을 거부한다 | 공유 현황 확인 사항, 8.1 | TC-DAT-003 | |
| REQ-DAT-004 | 수정 시 레벨·상위 분류 변경 허용 여부를 정하고, 허용하지 않으면 서버에서 무시·거부한다 | 6.2 update | TC-DAT-004 | |
| REQ-DAT-005 | `<ct:comm>`이 직접 쓰는 SQL id `com.tyli.cpms.cplw.lrgctgry.CplwLrgCtgryMapper.selectLevelList`와 파라미터명을 전환 완료(콤보 React화) 전까지 유지하거나 3개 JSP와 동시 변경한다 | 공유 현황 확인 사항, 5.2 | TC-DAT-005 | |
| REQ-WEB-001 | 분류 조회 API(`GET /api/law-categories`)는 제·개정 등록·법규 등록현황·법규조회 3개 메뉴, 5개 화면(분류관리, 제·개정 목록/등록, 정렬 관리, 법규 목록)이 함께 쓰는 1벌로 설계한다 | 공유 현황, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | 분류 조회의 사용여부 필터는 요청 파라미터로만 정하고 기본값 정책(검색 콤보=사용만, 관리=전체)을 화면 전체에 통일한다 (AS-IS 태그/ajax 불일치 해소) | 메뉴 분기 표 | TC-WEB-002 | |
| REQ-WEB-003 | 분류 일괄 저장 API는 행별 editTy(I/U/D)와 필드를 JSON으로 받고 필수값(분류명, 정렬번호 숫자)을 서버에서 검증한다 | 7.1, 8.1 | TC-WEB-003 | |
| REQ-WEB-004 | 상속으로만 노출된 URL(list/view/insert/update/delete/ajax*/exceldown 등)과 동작하지 않는 엑셀 오버라이드는 TO-BE에 만들지 않는다 | 7.1 (C), 6.2 | TC-WEB-004 | |
| REQ-WEB-005 | @SessionAttributes를 제거해 화면 간 분류 검색조건이 섞이지 않게 한다 (분류관리 팝업 최초 목록에서 미사용 분류 누락 결함 해소) | 공유 현황 S-1, 7.6 | TC-WEB-005 | |
| REQ-WEB-006 | 분류관리 저장 후 호출 화면 갱신을 opener 고정 이동 대신 이벤트 방식으로 처리한다 | 7.6 | TC-WEB-006 | |
| REQ-WEB-007 | 응답에는 요청한 데이터만 담고 세션 VO·사용자 정보를 노출하지 않는다 | 공유 현황 S-2 | TC-WEB-007 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: 분류 일괄 저장은 CPW_040301 권한 보유자만, 분류 조회는 CPW_040301·CPW_040302·CPS_040302 권한 보유자 허용. 실제 API 기준으로 권한 자원을 다시 등록한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 등록자·수정자 ID는 인증 사용자로 서버에서 채우고 요청 값(suserId)을 받지 않는다 | 7.3, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 분류명은 원문 저장·출력 이스케이프로 처리한다 (HTMLTagFilter 치환 저장 여부 확인 후 데이터 정리) | 4.1, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 상태 변경 API는 PUT/POST만 허용하고 CSRF 정책을 적용한다 | 8.2 | TC-SEC-004 | |
| REQ-NF-001 | 분류 조회가 5개 화면 동시 사용에서 AS-IS 이하 응답 시간을 유지한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 조회 SQL/API**: selectLevelList(또는 ajaxSelectLevelList 응답 구조)를 분류관리 요구로 바꾸면(예: useAt 기본값, 정렬, 필드명) 법규 등록현황·법규조회의 검색 콤보, 제·개정 목록·등록 콤보, 정렬 관리 팝업이 함께 바뀌거나 깨짐 | 상 | 중 | 조회 API 계약 고정, 5개 화면 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 태그 직접 SQL**: `<ct:comm>`이 SQL id 문자열로 직접 실행하므로 Mapper를 TO-BE 패키지·이름으로 옮기는 순간 3개 JSP(5곳)가 런타임 오류(컴파일 시 발견 불가) | 상 | 상 | 콤보를 API 기반 컴포넌트로 먼저 교체하거나 SQL id 별칭 유지 (REQ-DAT-005) | |
| RSK-003 | **공유로 인한 변경 영향 — 권한**: 조회 URL이 어느 메뉴에도 등록되지 않은 상태에 3개 메뉴가 의존. TO-BE에서 권한을 엄격히 하며 CPS_040302(현업) 조회 권한을 빠뜨리면 법규조회 화면 중분류 콤보가 막힘 | 중 | 상 | REQ-SEC-001 권한 매트릭스 | |
| RSK-004 | **공유로 인한 변경 영향 — 세션 VO**: 한 화면의 조회 파라미터(srchUseAt)가 다른 메뉴의 관리 팝업 결과를 바꾸는 AS-IS 동작을 비교 테스트 기준으로 쓰면 오판 | 중 | 중 | 무상태 API, 비교 기대값 재정의 | |
| RSK-005 | **공유로 인한 변경 영향 — 분류 데이터 변경**: 분류 삭제·레벨 변경은 CplwLaw 목록(대·중분류 표시·검색), CplwLrgIf(법규정보 소속), CplwLrgSort(정렬)에 즉시 영향. AS-IS는 서버 검증이 없어 고아 데이터가 이미 있을 수 있음 | 상 | 중 | 이관 전 고아 데이터 점검 SQL, REQ-DAT-003·004 | |
| RSK-006 | TB_COCM_IDGEN 채번 행이 운영 DB에 없거나 TO-BE 시퀀스 시작값이 기존 최대값보다 작아 PK 충돌 | 중 | 중 | 전환 시 최대 ID 조회 후 시작값 설정 | |
| RSK-007 | 분류 일괄 저장 무권한 호출·등록자 위조가 AS-IS 운영에 존재 | 중 | 중 | REQ-SEC-001, 002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 분류를 쓰는 프로그램(CplwLaw·CplwLrgIf·CplwLrgSort)과의 전환 순서: 콤보(`<ct:comm>`) 교체를 이 프로그램과 함께 할지 | 15.1 RSK-002 | PM/개발팀 | | 미결 | |
| 3 | 권한 속성이 없는 URL(ajaxSaveList 등)의 AS-IS 실제 허용 여부 (egov-security 미매칭 URL 처리) | 8.1 | 개발팀 | | 미결 | |
| 4 | 운영 DB의 TB_COCM_IDGEN('TB_CPLW_LRG_CTGRY') 존재 여부와 현재 NEXT_ID, 기존 ID 형식 분포(LCI_/LCC_) | 6.4 | 운영팀 | | 미결 | |
| 5 | 검색 콤보에서 미사용 대분류 표시 여부(태그는 표시, ajax 중분류는 미표시) | REQ-WEB-002 | 업무 담당 | | 미결 | |
| 6 | 분류 레벨·상위 분류 변경 허용 여부 | REQ-DAT-004 | 업무 담당 | | 미결 | |
| 7 | 분류 엑셀 다운로드 필요 여부 (현재 SQL 없음·호출 화면 없음) | 6.2, 7.5 | 업무 담당 | | 미결 | |
| 8 | 기존 분류명에 HTMLTagFilter 치환 문자(&#40; 등)가 저장되어 있는지 | 4.1 | 운영팀 | | 미결 | |
| 9 | 메시지 키 중복(cpw.lrg.info, cpw.lrg.lrgNm) 정리 | 4.3 | 개발팀 | | 미결 | |
| 10 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CplwLrgCtgryController (GenericController 상속, 추가 매핑 3 + 엑셀 오버라이드) | LawCategoryController (@RestController) |
| /cplw/lrgctgry/ajaxSelectLevelList.do + `<ct:comm>` 직접 SQL | GET /api/law-categories?level=&upperId=&useAt= |
| /cplw/lrgctgry/popup/regist.do (Tiles 팝업) | React 모달 (조회 API 재사용) |
| /cplw/lrgctgry/ajaxSaveList.do (@CommandArray) | PUT /api/law-categories (JSON 배열) |
| EgovTableIdGnrService (LCC_ 10자리) | DB 시퀀스 + 포맷터 |
| @SessionAttributes(CplwLrgCtgryVO) | 요청 파라미터 / DTO |
| JS의 하위 존재·필수값 검사 | 서버 검증 (Bean Validation + 업무 검증) |
| EgovMap | LawCategoryDto |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] eGov 상속·사용: GenericController/GenericServiceImpl, EgovIdGnrService, @Mapper, EgovMap, BaseException (5.1)
- [x] javax: javax.servlet.http.HttpServletRequest/Response (CplwLrgCtgryController.java:L7-8), javax.annotation.Resource (CplwLrgCtgryServiceImpl.java:L6)
- [x] `${}`: 0건
- [x] Oracle 종속: SYSDATE, 스칼라 서브쿼리 (6.2)
- [x] 상속 URL·Mapper 메서드 중 SQL 없는 것: list, view, duplchk, save, updateSttus, saveList (6.2, 7.1 C). insert/update/delete는 상속 URL로도 동작
- [x] 화면 제어만 있는 것: 하위 존재 시 삭제·미사용 금지, 필수값 검사 (8.1)
- [x] DISALLOWED_FIELDS 빈 배열 + @CommandArray의 suserId 바인딩 (7.3)
- [x] 공유 의존: 태그 직접 SQL, 5개 화면 ajax 공유, 세션 VO 간섭 (공유 현황)
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 3개 메뉴 × 기능(분류 조회·일괄 저장) 권한 매트릭스 확정 (REQ-SEC-001)
2. 채번 방식 결정과 운영 데이터 점검(TB_COCM_IDGEN, 기존 ID 형식, 고아 분류)
3. 분류 조회 API 구현 → 공통 React 분류 콤보 컴포넌트로 5개 화면·`<ct:comm>` 3곳 교체
4. 일괄 저장 API 구현 (서버 검증: 필수값, 하위 존재, 레벨 변경 정책, 사용자 주입)
5. 권한 자원 재등록, 상속 URL 미구현
6. 제·개정 등록·법규 등록현황·법규조회·정렬 관리 회귀 테스트
