# CplwLrg 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 3개)

화면-프로그램 매핑서 3장 No.22. 법규 1건의 **조문(TB_CPLW_LRG_PROVS) 목록·조문 상세 팝업·조문 엑셀**을 제공하는 Controller(`/cplw/lrg/*`)입니다. 자체 Service·Mapper·VO가 없고 **CplwLaw(No.5)의 CplwLawService·CplwLawMapper(XML)·CplwLawVO를 그대로 쓰며, 세션 키 `cplwLawVO`도 CplwLawController와 공유**합니다(CplwLrgController.java:L31-39). 같은 CplwLawService를 CplwLrgIfController(제·개정 등록)도 주입해 씁니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040302 | 법무지원 > 법령관리 > 법규 등록현황 | 관리부서 CPW (COM_005_002) | 화면 이동(법규 목록 → 조문 목록) + 팝업 | `/cplw/lrg/list.do`(법규명 클릭), `/cplw/lrg/search.do`(검색·페이지 이동), `/cplw/lrg/exceldown.do`, `/cplw/lrg/lrgPopupView.do`(조문 상세 팝업) → 팝업 내부에서 `/cplw/law/ajaxLawLawList.do`(CplwLaw 소유) | CplwLawList.jsp:L110, L141-146 / CplwLrgList.jsp:L51-52, L78, L98-108 / CplwLrgPopupView.jsp:L177-197 / common.js:L294-299(페이지 이동) |
| CPS_040302 | 법무지원(현업) > 법령조회 > 법규조회 | 현업 CPS (COM_005_003) | 위와 동일 (법규명 클릭은 메뉴 유형 분기 없음) | 위와 동일. lrgPopupView.do만 서버에서 `viewChk="N"` 설정 | CplwLawList.jsp:L110(분기 없음), CplwLrgController.java:L62-67 |
| CPW_040301 | 법무지원 > 법령관리 > 제·개정 등록 | 관리부서 CPW (COM_005_002) | 팝업 호출(정의만 있음) + **Service 공유** | ① `/cplw/lrg/lrgPopupView.do` — 비교 팝업 CplwLrgIfCmprPopupView의 `fn_viewLaw()`에 URL이 있으나 **이 함수를 부르는 곳이 JSP 전체에 없음**(사실상 미호출) ② CplwLrgIfController.selectPopupView(`/cplw/lrgif/selectPopupView.do`)가 **CplwLawService.selectProvsHistView**를 직접 호출 | CplwLrgIfCmprPopupView.jsp:L72-77 (grep `fn_viewLaw` 결과 정의 1건뿐), blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgif/CplwLrgIfController.java:L61, L75-76, L952-978 |

출처(메뉴): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L93(CPW_040301), L94(CPW_040302), L231(CPS_040302). 세 메뉴 모두 MENU_PARAM 없음. 자원: L1225-1227, L1231(`/cplw/lrg/list.do`, `search.do`, `exceldown.do`, `view.do` = CPW_040302_03/04/05/09), 메뉴-자원 L2635-2637, L2641(CPW_040302), L2650-2652, L2655(CPS_040302). CPW_040301에는 `/cplw/lrg/*` 자원이 없음(L1204-1221, L2614-2631).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 메뉴ID | 진입 경로 | 화면이 넘기는 주요 파라미터 | 서버 분기 | 세션 VO에서 끌려오는 값(폼에 없는 값) | 메뉴-자원 매핑 |
|---|---|---|---|---|---|
| CPW_040302 | 법규 등록현황 목록에서 법규명 클릭 → `fn_view(lrgId, lrgCdId)` → `goAction('/cplw/lrg/list.do')` (폼 전체 POST) | lrgId, srchLrgCdId(법규구분, 클릭한 법규의 값으로 덮어씀), 법규 목록 검색조건 전부(srchBestUpperLrgCtgryId 등) / 조문 목록: srchArtclJangNo(장), srchArtclJoNo(조), srchProvsCn(내용), lrgId, srchLrgId, provsId, pageNo / 팝업: provsId, srchLrgId, viewChk="Y" | list: 없음 / lrgPopupView: selectedMenuId에 "CPS_"가 없으면 viewChk 유지 | srchLrgId(우선 조건), srchLrgCdId, srchUseAt | CPW_040302_03, _04, _05, _09 (`/cplw/lrg/lrgPopupView.do` 미등록) |
| CPS_040302 | 동일 (CplwLawList.jsp:L110의 법규명 onclick에는 메뉴 유형 분기 없음) | 동일 | lrgPopupView: selectedMenuId에 "CPS_" 포함 → `viewChk="N"` 강제 (CplwLrgController.java:L62-67). **그러나 viewChk를 쓰는 JSP 영역(관련 기준·통제 탭)은 전부 주석 처리**(CplwLrgPopupView.jsp:L68-165) → 화면 차이 없음 | 동일 | CPW_040302_03, _04, _05, _09 (CPW_040302와 같은 자원 공유) |
| CPW_040301 | (미호출) CplwLrgIfCmprPopupView.fn_viewLaw(provsId, lrgId) | provsId, lrgId (viewChk 없음 → 세션 VO 값 또는 기본값 "N", CplwLawVO.java:L326) | selectedMenuId가 CPW_ → viewChk 그대로 | 세션 cplwLawVO 전체 | 자원 없음 |

근거: CplwLawList.jsp:L141-146(`$("#srchLrgCdId").val(lrgCdId)`, `$("#srchLrgId").val("")`), CplwLrgList.jsp:L7-10, L17-25, L98-104, CplwLawMapper.xml:L574-610(selectProvsList 조건), CustomInterceptor.java:L208-211(selectedMenuId는 요청 파라미터 `selectedMenuId`로 사용자 세션 LoginVO에 저장, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java).

### 공유 Service·세션 키 충돌 상세 (소스 확인 결과)

**(1) Service·Mapper·VO 공유 구조**

| 공유 대상 | 사용 프로그램 | 사용 메서드 / SQL id | 출처 |
|---|---|---|---|
| CplwLawService (Bean 1개, CplwLawServiceImpl) | CplwLawController (`/cplw/law/*`, No.5) | list, view, update, selectLrgView, selectProvisionList, selectProvisionCmnlList, selectLawList, selectAdrueList, selectAttlistList, selectReformList, selectProvsList, selectLrgInfoCodeList, selectLawLawList | CplwLawController.java 전반 |
| | **CplwLrgController (이 문서)** | **selectProvsList(entity, PageBounds)**, **selectProvsList(entity)**, **selectProvsView** + GenericController 상속 URL을 통해 list, view, update, save, insert, delete, duplchk, updateSttus | CplwLrgController.java:L33, L46, L60, L95 / GenericController.java:L143-687 |
| | CplwLrgIfController (`/cplw/lrgif/*`) | selectProvsHistView (새 CplwLawVO 생성 후 호출 → 세션 VO와 무관) | CplwLrgIfController.java:L75-76, L967-971 |
| CplwLawServiceImpl → CplwLrgIfMapper | CplwLawServiceImpl이 lrgif 패키지 Mapper를 주입(미사용) → law↔lrgif 양방향 패키지 의존 | - | CplwLawServiceImpl.java:L15, L23-24 |
| CplwLawVO (DTO로 재사용) | lrgif 패키지 전반: CplwLrgIfVO의 baseInfo·provsList 필드 타입, CplwLrgIfMapper의 법규 XML·입력 테이블 INSERT/UPDATE 파라미터(insertLrgXml, insertProvsInput 등), CplwLrgIfServiceImpl 연계 처리, CplwLrgIfController의 법제처 XML 파싱(getNodeList) | CplwLawVO 필드 변경·분리 시 법규 연계 적재 로직까지 영향 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgif/CplwLrgIfVO.java:L7, L127-128, CplwLrgIfMapper.java:L7, L22-40, CplwLrgIfServiceImpl.java:L15, L58-62, CplwLrgIfController.java:L636 |
| CplwLawMapper.xml | 위 3개 Controller | selectProvsList(L518-612), selectProvsView(L717-774), selectProvsHistView(L776-836) 외 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/law/CplwLawMapper.xml |
| JSP 폴더 | CplwLrg 뷰가 `cplw/law/` 아래 있음 (생성자에서 filePath="/cplw/law", fileSuffix="CplwLrg" 지정) | tilessub/cplw/law/CplwLrgList, tilespopup/cplw/law/CplwLrgPopupView | CplwLrgController.java:L39, L55, L70, GenericController.java:L84-91, L836-843 |

**(2) 세션 키 `cplwLawVO` 충돌**

CplwLawController(CplwLawController.java:L32)와 CplwLrgController(CplwLrgController.java:L32)가 모두 `@SessionAttributes(types=CplwLawVO.class)`를 선언합니다. Spring 3.2의 기본 세션 저장소는 모델 속성명을 그대로 세션 키로 쓰므로, 두 Controller가 같은 세션 객체 `cplwLawVO`를 읽고 씁니다(@ModelAttribute 파라미터 이름이 타입명 기본값 cplwLawVO이고 GenericController.command()도 같은 이름으로 모델에 넣음, GenericController.java:L101-113). 또 `setModelEntity(model, entity, "ivo")`로 넣는 `ivo`도 같은 타입이라 세션에 저장되며, `ivo`는 GenericController를 상속한 다른 Controller들과도 같은 세션 키입니다(영향은 낮음, 확인 필요).

| No | 충돌 시나리오 | 결과 | 근거 |
|---|---|---|---|
| S-1 | 법규 등록현황(CPW_040302)에서 법규 A 마스터를 **수정**(CplwLawRegist가 `srchLrgId=A`를 update.do로 POST) → 목록으로 돌아가(search.do, 세션 유지) 법규 B 이름 클릭 | CplwLawList에는 srchLrgId 입력 요소가 없어 `$("#srchLrgId").val("")`이 아무 일도 하지 않음 → 세션의 srchLrgId=A가 남음 → selectProvsList는 **srchLrgId를 lrgId보다 우선**하므로 **B를 눌렀는데 A의 조문이 표시됨** (결함 의심, 메뉴 재진입 list.do 전까지 지속) | CplwLawRegist.jsp:L8, CplwLawList.jsp:L141-146(L144), CplwLawMapper.xml:L583-592, CplwLawController.java:L40-45 |
| S-2 | 조문 목록에서 장·조·내용으로 검색 → "목록" → 다른 법규 클릭 | 법규 목록 폼에는 srchArtclJangNo/JoNo/srchProvsCn이 없어 세션 값이 그대로 → **새 법규의 조문 목록이 이전 검색어로 필터링된 채 표시** | CplwLrgList.jsp:L17-25, CplwLawList.jsp(해당 필드 없음), CplwLrgController.java:L43-55(addReference 초기화 없음) |
| S-3 | 조문 목록 n페이지에서 "목록" 클릭 | `goSrchList('/cplw/law/search.do')`가 **조문 목록의 pageNo**를 그대로 넘김 → 법규 목록이 n페이지로 열림 | CplwLrgList.jsp:L51, common.js:L417-424 |
| S-4 | 다른 탭에서 법규 목록을 법규구분(srchLrgCdId) 조건으로 재검색, 또는 사규등록(CPS_070301)의 법규 선택 팝업(`/cplw/law/findLaw/list.do`)을 연 뒤 조문 목록에서 검색·엑셀 | 조문 목록 폼에는 srchLrgCdId가 없어 세션 값 사용 → 법규의 실제 구분과 다르면 **조문 0건**. findLaw/list.do는 세션 cplwLawVO를 빈 VO로 교체하므로 lrgId 이외 값이 모두 지워짐 | CplwLawMapper.xml:L599-601, CplwLrgList.jsp:L7-10, CplwLawController.java:L206-227(L216, L225) |
| S-5 | 세션에 lrgId가 없는 상태(세션 교체 직후, URL 직접 호출)에서 `/cplw/lrg/exceldown.do` | selectProvsList의 LRG_ID 조건이 선택 조건이라 **전체 법규의 전체 조문(CLOB)을 페이징 없이 메모리에 적재** → 성능·OOM 위험. 결과가 0건이면 `list.get(0)` IndexOutOfBounds → 오류 페이지 | CplwLawMapper.xml:L583-592, CplwLrgController.java:L95-96 |
| S-6 | 조문 상세 팝업(lrgPopupView.do) 열기 | 팝업 요청이 provsId·srchLrgId·viewChk를 **본창과 같은 세션 VO에 바인딩해 저장** → 이후 본창 요청에 섞임(현재 provsId·viewChk만 영향, 실해는 낮음) | CplwLrgController.java:L58-71, CplwLrgList.jsp:L101 |
| S-7 | 조문 팝업의 lrgId | 팝업 요청은 lrgId를 넘기지 않음 → JSP의 `${cplwLawVO.lrgId}`는 세션 값. 연관 법령 조회(ajaxLawLawList)에 쓰이나 SQL이 없어 결과 없음 | CplwLrgPopupView.jsp:L180-183, L197 |

**메뉴 분기 관련 확인 사항**

| 항목 | 내용 | 출처 |
|---|---|---|
| 관리부서/현업 분기가 사실상 없음 | 조문 목록·엑셀은 두 메뉴가 같은 자원을 공유하고 서버 분기 없음. 팝업의 viewChk 분기는 주석 처리된 JSP 영역에서만 쓰임 | CplwLrgController.java:L62-67, CplwLrgPopupView.jsp:L68-165 |
| selectedMenuId 기반 분기의 신뢰성 | 사용자 세션 LoginVO에 "마지막으로 선택한 메뉴"가 저장되고 요청 파라미터 `selectedMenuId`로 바뀔 수 있음 → 다중 탭·조작 시 분기 오판. `getUserInfo()`가 null이거나 selectedMenuId가 null이면 NPE (확인 필요) | CustomInterceptor.java:L208-211, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L225-231 |
| CPW_040301 사용은 코드상 미호출 | 매핑서는 CPW_040301을 사용 메뉴로 보지만 lrgPopupView 호출 함수는 정의만 있음. 실제 공유는 CplwLawService.selectProvsHistView(Service 레벨) | CplwLrgIfCmprPopupView.jsp:L72-77 |
| 조문 상세의 벌칙(penlclsCn) | JSP는 penlclsCn을 조건부 출력하지만 selectProvsView SQL에서 PENLCLS_CN이 주석 처리 → 항상 미표시 | CplwLrgPopupView.jsp:L59-64, CplwLawMapper.xml:L762 |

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
| CplwLrgController.java, CplwLawController.java, CplwLawService.java, CplwLawServiceImpl.java, CplwLawMapper.java, CplwLawVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/law/ |
| CplwLrgIfController.java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lrgif/ |
| CplwLawMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/law/CplwLawMapper.xml |
| CplwLrgList.jsp, CplwLrgPopupView.jsp, CplwLawList.jsp, CplwLawRegist.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/law/ |
| CplwLrgIfCmprPopupView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lrgif/ |
| common.js | blueit/cpms/WebContent/js/common.js |
| GenericController.java / GenericServiceImpl.java / GenericMapper.java / GenericCode.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| ExcelUtil.java / CommonUtil.java / CustomInterceptor.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ |
| INSERT_CPSOL_MENU.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| context-security.xml | blueit/cpms/src/main/resources/spring/context-security.xml |
| message-common.properties | blueit/cpms/src/main/resources/message/message-common.properties |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLrgController (사용 메뉴 3개) / 법규 조문 목록·조문 상세 팝업·조문 엑셀 (CplwLrgController + 공유 CplwLawService·CplwLawMapper·CplwLawVO) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 2개(CplwLrgList, CplwLrgPopupView)와 호출부(CplwLawList 법규명 클릭, CplwLrgIfCmprPopupView)를 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLrgController(120줄), CplwLrgList.jsp(113줄)·CplwLrgPopupView.jsp(218줄)의 서버 계약, 이 Controller가 쓰는 CplwLawService 메서드(selectProvsList 2종, selectProvsView)와 SQL(selectProvsList, selectProvsView), 상속 URL |
| 제외 범위 | CplwLawService·CplwLawMapper·CplwLawVO 자체의 전체 이관(No.5 CplwLaw 문서 담당), CplwLrgIf(제·개정 등록) — 공유·의존 관계만 기술 |
| 전환 원칙 | 조문 조회 API를 법규 등록현황·법규조회 메뉴 공통 1벌로 설계, 세션 VO 의존 제거(무상태 API), CplwLaw·CplwLrgIf와 Service 계약을 함께 확정 |
| 전제 조건 | TB_CPLW_LRG_PROVS 외 법규 테이블 스키마 변경 없음 |
| 제약 사항 | CplwLawService를 3개 Controller가 공유 → **CplwLaw·CplwLrg·CplwLrgIf 동시 전환 필요** (15장) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 조문(PROVS) | TB_CPLW_LRG_PROVS. 법규 1건의 편·장·절·관·조·항·호·목 단위 내용(PROVS_CN, CLOB). PK PROVS_ID |
| 조문 이력(PROVS_HIST) | TB_CPLW_LRG_PROVS_HIST. BEGIN_DT로 이력 구분 (CplwLrgIf가 사용) |
| 조항번호(ARTCL_INFO) | 조문 표시용 번호 문자열 (예: 제1장 제1조) |
| 세션 VO | `@SessionAttributes(types=CplwLawVO.class)`로 HTTP 세션에 저장되는 검색조건 객체. 키 `cplwLawVO` |
| viewChk | 조문 팝업의 편집 가능 여부 플래그(Y/N). 현재 사용 화면 영역은 주석 처리 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CplwLrgController.java:L8-10 (javax.annotation.Resource, javax.servlet.http.*) |
| 퍼시스턴스 | MyBatis + mybatis-paginator, CLOB resultMap(lawMap) | MyBatis 3.5+ | 변경 | CplwLawMapper.xml:L5-10 |
| 엑셀 | ExcelUtil.excelDownload (XSSFWorkbook + Writer 스트리밍 시트) | POI 최신 + SXSSF | 변경 | CplwLrgController.java:L73-111, ExcelUtil.java:L164-201 |
| 뷰 | JSP + Tiles3 (tilessub, tilespopup) | 제거(REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | ① `@SessionAttributes(types=CplwLawVO.class)` — CplwLawController와 **같은 키 cplwLawVO 공유** (공유 현황 (2)) ② 사용자 세션 LoginVO.selectedMenuId로 팝업 분기 (CplwLrgController.java:L62) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cplw.law.CplwLrgController | 조문 목록·팝업·엑셀 | 1 | 이 문서 대상. 자체 Service/Mapper/VO 없음 |
| com.tyli.cpms.cplw.law (CplwLaw*) | 법규 마스터 + 공유 Service/Mapper/VO | 5 | No.5 CplwLaw 문서 |
| com.tyli.cpms.cplw.lrgif | 법규 연계·제·개정 등록 | 7 | CplwLawService 사용 (CplwLrgIfController.java:L61, L76) |
| IncMenuController (cocm.layout) | 메뉴 정보 | - | CplwLrgController.java:L35-36에서 주입하지만 **사용하지 않음** |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 1개 / 120줄 | 공유 Service·VO 제외 |
| Controller 수 / URL 수 | 1 / 오버라이드 2개(list, exceldown) + 추가 @RequestMapping 1개(lrgPopupView) + 상속 URL | 화면 실사용 URL 4개(list, search, exceldown, lrgPopupView) |
| SQL Mapper XML / SQL 문 수 | 공유 1개(CplwLawMapper.xml) 중 이 Controller 직접 사용 2개(selectProvsList, selectProvsView) + 상속 URL 경유(list, update) | MyBatis |
| JSP 수 | 2 (CplwLrgList, CplwLrgPopupView) | `cplw/law/` 폴더 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CplwLrgController.java:L26-27 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | EgovMap | DTO | - | 대체 | CplwLrgController.java:L28, L60, L95 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds(GenericController.getPageBounds) | PageHelper 또는 직접 페이징 | 최신 | 대체 | CplwLrgController.java:L46-47 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | 조문 엑셀 | POI 최신 (SXSSF) | 최신 | 변경 | CplwLrgController.java:L110 |
| 5 | commons-validator | 미확인 | CplwLrgList.jsp의 `validator:javascript formName="cplwLawVO"` (srchLrgId 필수 규칙 JS 생성, 호출 없음) | 제거 | - | 제거 | CplwLrgList.jsp:L3, blueit/cpms/src/main/resources/validator/cplw/law/CplwLaw.xml:L8-11 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper / 직접 페이징 | CplwLawServiceImpl.java:L10-11 |
| eGov RTE | 미확인 | javax 기반 | 제거 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | CplwLrgController import 전수 확인 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do 요청 파라미터 치환(<, >, (, ), ', "script" 제거). **큰따옴표는 치환하지 않음** | 출력 이스케이프(React) | web.xml:L51, blueit/cpms/src/main/java/com/tyli/com/cmm/filter/HTMLTagFilterRequestWrapper.java:L64-69 |
| Servlet | DispatcherServlet | | *.do | REST URL 정책 | web.xml:L81 |
| Filter | springSecurityFilterChain | | DB 기반 URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| dispatcher-servlet.xml | EgovRequestMappingHandlerAdapter (세션 속성 처리), TilesViewResolver | @SessionAttributes, 뷰 | @RestController + 무상태 | 변경 | 공통 기준선 |
| context-mapper.xml | mapperLocations oracle/** | CplwLawMapper.xml 로딩 | mybatis.mapper-locations | 변경 | 공통 기준선 |
| context-transaction.xml | tx:advice `*Impl.*` | CplwLawServiceImpl 트랜잭션 | @Transactional(readOnly) | 변경 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl (regex, RSC_PTTRN||'.*') | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L102-133 |
| context-idgen.xml | 해당 없음 (INSERT 없음) | - | - | - | - |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.lrg (법규), cpw.lrg.artclSearch (규정조항조회), cpw.lrg.artclNo (조항번호), cpw.lrg.lrgCn (법규내용), common.useAt | 라벨 | 팝업 제목, 엑셀 파일명·헤더 | messages.properties / React i18n | message-common.properties:L3001, L3038, L3068, L3070 / CplwLrgController.java:L69, L82-84, L99 |
| message-common.properties | cpw.lrg.info, cpw.lrg.lrgNm **키 중복 정의** | L3002/L3098, L3019/L3104 | 나중 값이 적용됨 | 메시지 정리 | 이 Controller는 미사용, CplwLrgCtgry 문서 참조 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController (사내, eGov 기반) | 상속 + 4인자 생성자(filePath, fileSuffix) | CplwLrgController.java:L33, L38-40 | 상속 URL 22종 자동 생성, 뷰 경로 계산 | 상속 제거, 조문 API만 명시 | 중 |
| @SessionAttributes | 클래스 어노테이션 | CplwLrgController.java:L32 | 검색조건 세션 보관 (CplwLaw와 키 공유) | 제거 → 쿼리 파라미터 | 중 |
| EgovMap | 반환 타입 | CplwLrgController.java:L60, L95-96 | 조문 목록·상세 | 조문 DTO (CLOB provsCn 포함) | 하 |
| BaseException / EgovBizException | throws/catch | CplwLrgController.java:L43-56, L59, L74 | 예외 삼킴(list), 미처리(lrgPopupView, exceldown) | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource | 상속 필드 | CplwLrgController.java:L69, L82-84, L99 | 라벨 | MessageSource | 하 |
| PageBounds (paginator) | 사용 | CplwLrgController.java:L46-47 | 페이징 | 페이징 DTO | 하 |
| CommonUtil.getUserInfo (EgovUserDetailsHelper) | 정적 호출 | CplwLrgController.java:L62 | selectedMenuId 조회 | SecurityContext 기반 + 권한으로 판단 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 엑셀 | com.tyli.cpms.cosy.util.ExcelUtil | Y | 조문 엑셀 | 공통 엑셀 컴포넌트 | CplwLrgController.java:L97-110 |
| 페이지네이션 | /goPagination.do (ComController) | Y | 조문 목록 | React 페이징 | CplwLrgList.jsp:L88, blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/ComController.java:L186 |
| 첨부·결재 | FileService / SanctnService | - | 이 Controller 오버라이드에는 없음. **상속 update/delete/save URL을 통해 호출될 수 있음**(7.1 C) | 상속 URL 제거 | GenericServiceImpl.java:L95-146 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | (미결) | 발주 기관 의무 여부 |
| 공유 방식 | ① 메뉴별 API ② 조문 조회 공통 API + 권한 | ② 권장 | CPW_040302·CPS_040302가 같은 자원·같은 SQL을 씀 |
| Service 분리 | ① CplwLawService 유지(법규 전체) ② 조문 전용 Service(ProvisionService) 분리 | ② 권장, 단 CplwLaw·CplwLrgIf와 동시 결정 | 조문 SQL 3개(selectProvsList/View/HistView)를 3개 Controller가 나눠 씀 |
| CplwLaw와의 관계 | 별도 전환 / 함께 전환 | **함께 전환** | 같은 Service·VO·세션 키·JSP 폴더 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 기준선 | Hikari | PROVS_CN(CLOB)을 목록·엑셀에서 전량 조회 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/law/CplwLawMapper.xml (공유) | MyBatis | CplwLawMapper | 이 Controller 직접 2 / 상속 URL 경유 2(list, update) / 파일 전체 활성 15 | `\|\|` 문자열 결합, TO_CHAR/TO_DATE, `(1, col\|\|':'\|\|col) IN ((1,?),...)` 다중값 IN, UPPER LIKE, jdbcType CLOB resultMap | namespace·resultMap 이관, EgovMap→DTO | 중 | CplwLawMapper.xml:L1-878 |

SQL id별 상세 (이 Controller 관련)

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 메뉴·화면 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| selectProvsList | select (lawMap, CLOB) | TB_CPLW_LRG_PROVS A, TB_CPLW_LRG_IF B, TB_COSY_CODE C, TB_CPLW_LRG D | `/cplw/lrg/list.do`·`search.do`(페이징), `/cplw/lrg/exceldown.do`(전체) — CPW_040302, CPS_040302. 같은 SQL을 CplwLaw `findProvs/*`, `ajaxProvsList.do`도 사용 | lrgProvsIdArr(있으면 다른 조건 무시), srchLrgId → 없으면 lrgId, srchArtclJangNo, srchArtclJoNo, srchLrgCdId, srchProvsCn, srchUseAt | `B.LRG_NM \|\| '(' \|\| ...`, `TO_CHAR(TO_DATE(PRMLGT_DE,'YYYYMMDD'),'YYYY-MM-DD')`, `(1, A.LRG_ID \|\| ':' \|\| A.PROVS_ID) IN ((1,#{item})...)`, `UPPER(PROVS_CN) LIKE '%'\|\|UPPER(#{})\|\|'%'` (CLOB LIKE) | 없음 | LRG_ID 조건이 선택 → lrgId 없으면 전 법규 조회. srchLrgId가 lrgId보다 우선(공유 현황 S-1). 정렬 ORDER BY LRG_ID, ARTCL_SORT_ORDER 고정 | L518-612 |
| selectProvsView | select (lawMap) | TB_CPLW_LRG_PROVS A, TB_CPLW_LRG_IF B, TB_COSY_CODE C/E, TB_CPLW_LRG D | `/cplw/lrg/lrgPopupView.do` (CPW_040302, CPS_040302, CPW_040301 미호출) | provsId | `TO_DATE(PRMLGT_DE,'YYYY-MM-DD')`(YYYYMMDD 값에 하이픈 포맷 적용 — Oracle 관대 변환에 의존), `TO_DATE(PROVS_OPERTN_DE,'YYYY-MM-DD')` | 없음 | `INNER JOIN TB_COSY_CODE C ON C.CODE_ID = A.DETAIL_SE_CD_ID` → 세부구분 코드가 없는 조문은 **조회되지 않음(null → 빈 팝업)**. PENLCLS_CN 주석 처리 | L717-774 |
| selectProvsHistView | select (lawMap) | TB_CPLW_LRG_PROVS_HIST 외 | **이 Controller 미사용**. CplwLrgIfController.selectPopupView(CPW_040301) | provsId, beginDt | TO_CHAR(BEGIN_DT,'YYYY-MM-DD HH24:MI:SS') | 없음 | 공유 Service 경유 의존 | L776-836, CplwLrgIfController.java:L967-971 |
| list | select (EgovMap) | TB_CPLW_LRG 외 | 상속 URL `/cplw/lrg/listAll.do`, `ajaxList.do`, `ajaxListAll.do`, `exceldownJxls.do`, `exceldownJsp.do` (호출 화면 없음) | CplwLaw 목록 조건 | CplwLaw 문서 6.2 | 없음 | **법규 마스터 목록 SQL이 조문 Controller URL로 노출** | L13-109 |
| update | update | TB_CPLW_LRG | 상속 URL `/cplw/lrg/update.do`, `ajaxUpdate.do` (호출 화면 없음) | unityId, jrsdMiryfcCd/Nm, lrgId | - | 없음 | CplwLawServiceImpl.update 오버라이드(첨부 저장 + 마스터 갱신) 실행 → **법규 마스터를 조문 Controller URL로 수정 가능** | L111-113, CplwLawServiceImpl.java:L57-64 |

- **Mapper 인터페이스에 있으나 XML에 없는 id (상속 URL 호출 시 실패)**: `view`(CplwLawMapper.java:L19 → `/cplw/lrg/view.do`·`modify.do`·`ajaxView.do`), GenericMapper의 `save`/`insert`/`delete`/`duplchk`/`updateSttus`(GenericMapper.java:L17-27 → `/cplw/lrg/save.do`·`insert.do`·`delete.do`·`ajax*`·`ajaxDuplChk.do`·`updateSttus.do`). `/cplw/lrg/view.do`는 CPW_040302_09로 **권한 자원에 등록까지 되어 있으나 SQL·JSP(CplwLrgView) 모두 없음**.
- 조문 팝업이 부르는 `/cplw/law/ajaxLawLawList.do`(CplwLaw 소유)의 `selectLawLawList`도 XML에 없음 → 연관 법령 목록 실패, 다만 출력 대상 `#tbodyLaw`가 주석 처리 영역이라 화면 영향 없음 (CplwLrgPopupView.jsp:L161, L192-197, CplwLawController.java:L299-310).
- **SQL Injection 위험 (`${}`)**: CplwLawMapper.xml 전체 `${}` 0건(전수 검색). 다중값 IN도 `#{item}` 바인딩.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | `*Impl.*` + GenericServiceImpl 클래스 레벨 @Transactional | CplwLawServiceImpl 전 메서드(조회 포함 쓰기 트랜잭션) | 조문 조회는 readOnly | GenericServiceImpl.java:L26, 공통 기준선 |
| 조문 조회 | selectProvsList(목록 1회 + paginator COUNT), selectProvsView | 단건 조회 | readOnly | CplwLrgController.java:L46, L60 |
| 상속 delete.do | fileService.comFile("D") → sanctnService.comSanctn("D") → mapper.delete(SQL 없음 → 예외) | 롤백되지만 파일 시스템 삭제는 롤백 안 될 수 있음 (확인 필요) | 상속 URL 제거 | GenericServiceImpl.java:L142-146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| ID 채번 | 해당 없음 (조회 전용, context-idgen.xml에 관련 Bean 없음) | - | - |
| 조문 표시값 | ARTCL_INFO(조항번호 문자열), LRG_INFO(법규명(공포번호,공포일)) 계산 컬럼 | TB_CPLW_LRG_PROVS | DTO 필드 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cplw/lrg/*")` (CplwLrgController.java:L31). 뷰: `tilessub/cplw/law/CplwLrgList`, 팝업 `tilespopup/cplw/law/CplwLrgPopupView`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLrgController (**오버라이드** list) | /cplw/lrg/list.do | POST(goAction) | String(뷰) | CplwLrgList (list, cplwLawVO, ivo). **addReference(검색조건 초기화) 호출 안 함** → 세션 VO 값 유지 | CplwLawList.jsp:L110, L141-146 (CPW_040302, CPS_040302) | GET /api/laws/{lrgId}/provisions?jangNo=&joNo=&content=&page=&size= | 변경 | CplwLrgController.java:L42-56 |
| 위 동일 (상속 매핑 /search.do) | /cplw/lrg/search.do | POST | String(뷰) | 동일 | CplwLrgList.jsp:L106-108(검색), 페이지 이동 common.js:L294-299 | 위와 동일 | 변경 | GenericController.java:L143 |
| CplwLrgController (**오버라이드** exceldown) | /cplw/lrg/exceldown.do | POST(goAction) | void (엑셀 스트림) | 파일명 "법규_{법규명}.xlsx", 시트명·제목=법규명, 3개 컬럼(조항번호 artclInfo / 법규내용 provsCn / 사용여부 useAt, 폭 20·600·5), **페이징 없이 전체** | CplwLrgList.jsp:L52 (CPW_040302, CPS_040302) | GET /api/laws/{lrgId}/provisions/excel (목록과 같은 조건) | 변경 | CplwLrgController.java:L73-111 |
| CplwLrgController (**추가**) | /cplw/lrg/lrgPopupView.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLrgPopupView (result=selectProvsView, POPUP_TITLE=규정조항조회) | CplwLrgList.jsp:L98-104 (CPW_040302, CPS_040302) / CplwLrgIfCmprPopupView.jsp:L72-77 (CPW_040301, 호출부 없음) | GET /api/provisions/{provsId} | 변경 | CplwLrgController.java:L58-71 |
| (CplwLawController 소유) | /cplw/law/ajaxLawLawList.do | POST(ajax) | jsonView | SQL 없음 → 빈 결과 | CplwLrgPopupView.jsp:L197 (이 프로그램 화면에서 호출) | CplwLaw 문서 REQ-WEB-007에서 존치 결정 | 확인 필요 | CplwLawController.java:L299-310 |
| (CplwLawController 소유) | /cplw/law/search.do | POST(goSrchList) | String(뷰) | 법규 목록 복귀 (조문 목록 pageNo 전달, 공유 현황 S-3) | CplwLrgList.jsp:L51 | 프론트 라우팅 | 변경 | CplwLawController.java:L40 |

**(B) 추가 매핑이지만 호출 화면이 없는 URL**: 해당 없음 (lrgPopupView의 CPW_040301 호출 함수는 정의만 있음 — 공유 현황 표 참조).

**(C) 상속만 된 URL (TO-BE 제거, AS-IS 위험)**

| URL | 동작 / 문제 | 권한 등록 | 출처 |
|---|---|---|---|
| view.do, modify.do, ajaxView.do | mapper.view XML 없음 → 실패. view.do는 뷰 CplwLrgView JSP도 없음 | **view.do 등록(CPW_040302_09)** | GenericController.java:L203-261, L515-526 |
| listAll.do, searchAll.do | service.list(**법규 마스터 SQL**) 결과를 CplwLrgList에 출력 → 화면 깨짐 | 미등록 | GenericController.java:L174-193 |
| ajaxList.do, ajaxListAll.do | **법규 마스터 목록 JSON 반환(동작함)** | 미등록 | GenericController.java:L472-505 |
| **update.do, ajaxUpdate.do** | CplwLawServiceImpl.update 실행 → **법규 마스터 첨부(UNITY_ID)·소관부서 수정 가능** (검증: CplwLaw.xml srchLrgId 필수) | 미등록 | GenericController.java:L343-367, L607-631, CplwLawServiceImpl.java:L57-64 |
| save.do, insert.do, ajaxSave.do, ajaxInsert.do | 첨부·결재 처리 후 SQL 없음 → 실패 | 미등록 | GenericController.java:L273-332, L537-596 |
| delete.do, ajaxDelete.do | 첨부 삭제(comFile "D")·결재 삭제 후 SQL 없음 → 실패 (파일 삭제 잔존 여부 확인 필요) | 미등록 | GenericServiceImpl.java:L142-146 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | SQL 없음 → 실패 | 미등록 | GenericController.java:L378-462, L642-659 |
| regist.do | 뷰 CplwLrgRegist 없음 | 미등록 | GenericController.java:L228-236 |
| exceldownJxls.do, exceldownJsp.do | CplwLawVO에 엑셀 메서드 없음 → 실패/빈 출력 | 미등록 | GenericController.java:L710-755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cplw/lrg/{동작}.do, 뷰는 /cplw/law 폴더 | /api/laws/{lrgId}/provisions, /api/provisions/{provsId} (법규 API의 하위 리소스) |
| 요청 파라미터 | 세션 VO + 폼 POST (폼에 없는 값은 세션에서 끌려옴) | lrgId 경로 변수 필수, 검색조건은 쿼리 파라미터로만 (무상태) |
| 메뉴 분기 | selectedMenuId 문자열 검사 (viewChk) | 권한 기반 플래그(canEdit). 현재 편집 기능이 없으므로 플래그 불필요 여부 결정 |
| 응답 형식 | ModelMap → JSP | 공통 응답 포맷 + 조문 DTO(provsCn 포함) |
| 페이징 | PageBounds (pageUnit 기본) | page, size, total |
| 엑셀 | 목록 조건으로 전체 다운로드 | 동일 + lrgId 필수 + 스트리밍 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, selectedMenuId를 사용자 세션에 반영, 시스템 로그 | *.do | Security + 감사 로그 | CustomInterceptor.java:L130-148, L203-211 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | WebDataBinder | 금지 필드 없음 → suserId, lrgId, srchLrgId, unityId, jrsdMiryfcCd 등 VO 전 필드 바인딩. 세션 VO에 그대로 누적 | /cplw/lrg/* | 요청 DTO 필드 제한 | CplwLrgController.java:L113-118 |
| @SessionAttributes | 세션 | cplwLawVO, ivo 세션 저장·복원 | /cplw/lrg/*, /cplw/law/* | 제거 | CplwLrgController.java:L32 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| list 예외 삼킴 | 조회 실패 시 빈 목록 (CplwLrgController.java:L49-53) | @RestControllerAdvice + HTTP 상태 |
| lrgPopupView 무처리 | selectedMenuId·getUserInfo() null 시 NPE, selectProvsView 결과 null이면 빈 팝업 (CplwLrgController.java:L60-67) | 404/401 응답 |
| exceldown 무처리 | 결과 0건이면 `list.get(0)` IndexOutOfBoundsException → 오류 페이지 (CplwLrgController.java:L95-96). 법규명이 시트명 규칙(31자, `:\/?*[]` 금지)을 어기면 `wb.createSheet` 예외 가능(POI 버전 확인 필요, ExcelUtil.java:L166, L201) | 0건 엑셀 허용, 시트명 정제 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 | 이 프로그램 화면에는 없음 (상속 update.do가 CplwLawServiceImpl.update의 fileService.comFile을 실행할 수 있음) | - | 상속 URL 제거 |
| 엑셀 다운로드 | ExcelUtil.excelDownload, xlsx, 셀 키 3개(artclInfo, provsCn, useAt), FILE_NAME "법규_{lrgNm}.xlsx", 셀 라벨 1행 | 전체 조문 CLOB 메모리 적재, 셀 텍스트 32,767자 초과 조문 처리 확인 필요, useAt은 Y/N 원값 | SXSSF 스트리밍, lrgId 필수, 셀 길이 정책 |

출처: CplwLrgController.java:L73-111, ExcelUtil.java:L164-201.

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 | 공통 정책 |
| 화면 흐름 | 법규 목록 → 조문 목록은 React 라우트(`/laws/{lrgId}/provisions`)로, 조문 상세 팝업은 모달로 전환. "목록" 복귀 시 법규 목록의 검색조건·페이지는 프론트 상태(URL 쿼리)로 보존 |
| @SessionAttributes | 제거 (공유 현황 S-1~S-7 해소) |
| 팝업 파라미터 | lrgId·provsId를 경로 변수로 명시 (세션 lrgId 의존 제거) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 구조 | TB_COSY_RSC + MENU_RSC + AUTH_MENU_RSC, regex(`RSC_PTTRN||'.*'`) | 메뉴ID 기준 AuthorizationManager | context-security.xml:L102-133 |
| 등록 자원 | `/cplw/lrg/list.do`(CPW_040302_03), `search.do`(_04), `exceldown.do`(_05), `view.do`(_09) — CPW_040302·CPS_040302 둘 다 매핑 | 사용 API만 등록 | INSERT_CPSOL_MENU.sql:L1225-1227, L1231, L2635-2641, L2650-2655 |
| 역할 | CPW_040302: ROLE_ADMIN·MANAGE·CNFIT / CPS_040302: ROLE_ADMIN·MANAGE·STOPRT(전 직원)·CNFIT·COACH·INFPT·AUDIT·MNGMT → 같은 자원이라 **조문 목록·엑셀은 사실상 전 직원 허용** | 이관 (조회 성격이므로 유지 가능) | INSERT_CPSOL_MENU.sql:L3112-3150 |
| **미등록 URL** | `/cplw/lrg/lrgPopupView.do` 및 상속 URL 전부(특히 **update.do·ajaxUpdate.do**)는 TB_COSY_RSC에 없음 → 권한 속성이 없어 로그인 사용자 누구나 호출 가능한 것으로 보임 (확인 필요) | 조문 상세는 조문 목록과 같은 권한으로 명시 등록, 상속 URL 제거 | DATABASE 전체 grep 결과 0건 |
| 법규 마스터 우회 수정 | 조문 Controller의 상속 update.do로 CplwLaw 마스터 수정 가능, 서버 권한 검사 없음 | 수정 API는 CplwLaw 쪽 1개만, CPW_040302 권한으로 제한 | 7.1 (C) |
| 메뉴 분기 서버 검증 | viewChk 분기는 selectedMenuId 문자열만 검사(조작 가능) | 역할·메뉴 권한으로 판단 | CplwLrgController.java:L62-67 |
| 세션 사용자 | 조회 전용이라 사용자 ID 사용 없음. suserId 바인딩 가능(DISALLOWED_FIELDS 빈 배열) | DTO에서 제외 | CplwLrgController.java:L113-118 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (6.2)
- [ ] 권한 우회: 상속 update.do/ajaxUpdate.do로 법규 마스터 수정 (8.1)
- [ ] **반사형 XSS 의심**: CplwLrgPopupView.jsp:L180-181이 `var provsId="${cplwLawVO.provsId}"; var lrgId="${cplwLawVO.lrgId}";`로 요청·세션 값을 이스케이프 없이 JS 문자열에 출력. HTMLTagFilter는 큰따옴표를 치환하지 않음 (실제 우회 가능 여부 확인 필요)
- [ ] 조문 내용(provsCn) 출력은 `<c:out>` 사용 (CplwLrgList.jsp:L81-82, CplwLrgPopupView.jsp:L53) — 양호
- [ ] 대량 조회 DoS: lrgId 없는 exceldown 호출 시 전체 조문 적재 (공유 현황 S-5)
- [ ] 오류 응답: exceldown·lrgPopupView 예외가 오류 페이지로 노출 (7.4)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | CplwLrgController에 org.quartz/@Scheduled 0건. 법규·조문 적재 배치는 CplwLrgIfBatchController(별도 프로그램) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | 내부 | - | - | 이 Controller 오버라이드는 결재 미사용. 상속 save/insert/update/delete URL은 GenericServiceImpl을 거치면 sanctnService를 호출하지만, update는 CplwLawServiceImpl이 결재 호출을 뺀 오버라이드 | - | 해당 없음 (상속 URL 제거) | GenericServiceImpl.java:L95-146, CplwLawServiceImpl.java:L57-64 |
| 외부 법령 연계 | (법제처 등, 확인 필요) | 수신 | - | 이 프로그램은 적재된 조문만 조회. 연계는 CplwLrgIf | - | CplwLrgIf 문서 참조 | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 접속 로그 | CustomInterceptor 시스템 로그(selectedMenuId 기준) | 감사 로그 유지 |
| 예외 | StringUtil.exceptionMsg 후 삼킴(list), 미처리(popup, exceldown) | 공통 예외 처리 |
| 엑셀 다운로드 이력 | 없음 | 필요 여부 결정 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 | 공통 TO-BE | 이 프로그램 전용 사항 없음 |
| 권한 데이터 | `/cplw/lrg/view.do`(CPW_040302_09)는 기능이 없는데 등록, `lrgPopupView.do`는 미등록 | TO-BE 자원 데이터 재작성 | INSERT_CPSOL_MENU.sql:L1231 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 조문 수가 많은 법규의 조문 목록(CLOB LIKE 검색 포함) 응답 시간 | AS-IS 이하 | 최대 조문 법규로 부하 테스트 |
| NF-002 | 성능 | 조문 엑셀 다운로드 | 최대 법규 1건 전체 조문에서 OOM 없음 | SXSSF 스트리밍 테스트 |
| NF-003 | 정합성 | CPW_040302·CPS_040302에서 같은 lrgId 조회 결과 동일, 이전 화면 상태와 무관 | 100% | 시나리오 테스트(공유 현황 S-1~S-4) |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | selectProvsList 조건(lrgId, 장·조, 내용, lrgProvsIdArr), selectProvsView(세부구분 코드 없는 조문) | 주요 분기 |
| 메뉴별 API 비교 | CPW_040302·CPS_040302 역할로 조문 목록·상세·엑셀 호출 | 공유 현황 표와 일치 |
| 세션 충돌 회귀 | S-1(수정 후 다른 법규), S-2(이전 검색어), S-3(페이지), S-4(다른 탭·사규 팝업) 시나리오에서 TO-BE는 클릭한 법규의 조문이 조건 없이 표시 | AS-IS 결함 재현 안 됨 |
| 공유 Service 회귀 | CplwLaw(법규 등록현황·법규조회·사규 팝업), CplwLrgIf(조문 이력 비교 팝업 selectPopupView) | 영향 없음 |
| SQL 결과 비교 | selectProvsList, selectProvsView | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 조문 목록·조문 상세·조문 엑셀 3개 기능만 REST 엔드포인트로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EgovMap 반환을 조문 목록/상세 DTO로 대체하고 PROVS_CN CLOB 매핑을 유지한다 | 5.1, 6.2 | TC-EGV-002 | |
| REQ-EGV-003 | BaseException/EgovBizException 예외 삼킴과 미처리 예외(lrgPopupView NPE, exceldown IndexOutOfBounds)를 업무 예외 + 공통 오류 응답으로 바꾼다 | 7.4 | TC-EGV-003 | |
| REQ-EGV-004 | 사용하지 않는 IncMenuController 주입을 제거한다 | 2.3 | TC-EGV-004 | |
| REQ-DAT-001 | selectProvsList·selectProvsView를 이관하고 결과가 AS-IS와 같아야 한다 (세부구분 코드 없는 조문 INNER JOIN 누락 여부는 업무 확인 후 결정) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 조문 목록 조회는 lrgId를 필수로 하고, srchLrgId/lrgId 이중 조건을 lrgId 하나로 정리한다 | 공유 현황 S-1, S-5, 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 조문 검색은 장 번호·조 번호·내용(대소문자 무시) 조건을 지원하고, 법규구분(srchLrgCdId) 조건은 lrgId 지정 시 쓰지 않는다 | 6.2, 공유 현황 S-4 | TC-DAT-003 | |
| REQ-DAT-004 | 다중값 IN `(1, LRG_ID||':'||PROVS_ID) IN (...)` 패턴은 CplwLaw 조항 선택 기능 존치 시 TO-BE에서도 1000건 이상 안전하게 처리한다 | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 조문 SQL 3개(selectProvsList/View/HistView)를 CplwLaw·CplwLrg·CplwLrgIf가 함께 쓰는 조문 Service로 분리할지 결정하고 3개 프로그램이 같은 계약을 쓴다 | 공유 현황 (1), 5.3 | TC-DAT-005 | |
| REQ-DAT-006 | 조문 상세의 벌칙(PENLCLS_CN) 표시 여부를 결정한다 (SQL 주석 처리, JSP는 출력 시도) | 메뉴 분기 확인 사항 | TC-DAT-006 | |
| REQ-WEB-001 | 조문 API는 법규 등록현황(CPW_040302)·법규조회(CPS_040302) 공통 1벌로 설계한다 (`GET /api/laws/{lrgId}/provisions`, `GET /api/provisions/{provsId}`) | 공유 현황, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | @SessionAttributes를 제거하고 모든 검색조건을 요청 파라미터로만 받는다. CplwLaw와 세션 키를 공유하지 않는다 | 공유 현황 (2), 7.6 | TC-WEB-002 | |
| REQ-WEB-003 | 조문 엑셀은 lrgId 필수, 목록과 같은 조건·3개 컬럼으로 스트리밍 다운로드하며 0건·긴 법규명(시트명)도 오류 없이 처리한다 | 7.1, 7.4, 7.5 | TC-WEB-003 | |
| REQ-WEB-004 | 상속으로만 노출된 URL(view/modify/update/save/insert/delete/ajax*/listAll/exceldownJxls 등)은 TO-BE에 만들지 않는다 | 7.1 (C) | TC-WEB-004 | |
| REQ-WEB-005 | viewChk(selectedMenuId 문자열 분기)를 제거하고, 조문 상세 편집 기능 부활 시 권한 플래그로 처리한다 | 메뉴 분기 표, 7.2 | TC-WEB-005 | |
| REQ-WEB-006 | 조문 팝업의 연관 법령 조회(ajaxLawLawList) 호출은 CplwLaw 쪽 결정(REQ-WEB-007, CplwLaw 문서)에 맞춰 제거 또는 신규 구현한다 | 7.1 (A) | TC-WEB-006 | |
| REQ-WEB-007 | "목록" 복귀 시 법규 목록의 검색조건·페이지를 프론트 상태로 보존한다 (조문 pageNo 전달 결함 제거) | 공유 현황 S-3 | TC-WEB-007 | |
| REQ-SEC-001 | 메뉴별 권한: 조문 목록·상세·엑셀은 CPW_040302·CPS_040302 권한으로 허용하고, 조문 상세 API를 권한 자원에 명시 등록한다 (AS-IS lrgPopupView 미등록) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 법규 마스터 수정은 CplwLaw 수정 API 하나로만 가능해야 하며 조문 경로로 수정할 수 없어야 한다 | 7.1 (C), 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 화면 출력 값은 이스케이프하고 JS 문자열에 서버 값을 직접 넣지 않는다 (CplwLrgPopupView provsId/lrgId) | 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 요청 DTO에 조회 조건 필드만 두고 suserId 등 서버 값 바인딩을 막는다 | 7.3 | TC-SEC-004 | |
| REQ-NF-001 | 조문 목록·엑셀이 최대 조문 법규에서 AS-IS 이하 시간·메모리로 동작한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — Service 공유**: CplwLawService를 CplwLaw(목록·전문보기·수정·사규 팝업), CplwLrg(조문), CplwLrgIf(조문 이력)가 함께 씀. 한 프로그램만 먼저 전환하며 Service 시그니처·DTO를 바꾸면 나머지 두 프로그램이 컴파일·런타임 오류 | 상 | 상 | **CplwLaw·CplwLrg·CplwLrgIf를 한 전환 단위로 묶어 동시 전환**, 그 전까지 Service 계약 동결 | |
| RSK-002 | **공유로 인한 변경 영향 — selectProvsList**: 같은 SQL을 CplwLrg 목록·엑셀과 CplwLaw findProvs/ajaxProvsList가 씀. 조문 목록 요구로 조건(예: srchLrgId 제거, USE_AT 기본 필터)을 바꾸면 CplwLaw 조항 선택 기능 동작이 바뀜 | 중 | 중 | 용도별 파라미터 분리, 두 기능 회귀 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — 세션 키 cplwLawVO**: CplwLaw의 list.do/findLaw(사규 CPS_070301)/lawAllPopupView(사규 4개 메뉴 포함)가 같은 세션 객체를 초기화·변경함. 한쪽만 무상태로 바꾸고 다른 쪽이 세션에 남으면 과도기 동작이 달라짐(예: 조문 목록이 법규 목록 세션의 srchLrgCdId를 더 이상 못 받음) | 상 | 중 | 두 Controller 동시 무상태화, 과도기 없음 | |
| RSK-004 | **공유로 인한 변경 영향 — 권한 자원 공유**: CPW_040302와 CPS_040302가 같은 RSC_ID(CPW_040302_03~05, _09)를 공유 → 한 메뉴용으로 자원을 고치면 다른 메뉴 권한이 함께 바뀜 | 중 | 중 | TO-BE 권한 매트릭스에서 메뉴별 매핑 명시 | |
| RSK-005 | **공유로 인한 변경 영향 — JSP 폴더·뷰 경로**: CplwLrg 뷰가 cplw/law 폴더에 있고 CplwLawList가 `/cplw/lrg/list.do`를 직접 부름. React 전환 시 법규 목록과 조문 목록 라우트를 함께 설계해야 함 | 중 | 중 | 법규 상세 하위 라우트로 설계 | |
| RSK-006 | AS-IS 세션 충돌 결함(S-1: 다른 법규 조문 표시)을 "AS-IS와 같은 결과" 기준으로 비교 테스트하면 결함을 TO-BE에 옮기거나 불일치로 오판 | 중 | 중 | 비교 테스트 기대값에서 S-1~S-4 제외 명시 | |
| RSK-007 | 상속 update.do 경로로 법규 마스터가 무권한 수정될 수 있는 상태가 운영 중 존재 | 중 | 하 | REQ-SEC-002, AS-IS 긴급 조치 여부 검토 | |
| RSK-008 | lrgId 없는 엑셀 호출로 전체 조문 적재(OOM) | 중 | 하 | REQ-DAT-002, REQ-WEB-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | **CplwLaw·CplwLrg·CplwLrgIf 동시 전환 범위 확정**: ① CplwLawService·CplwLawMapper.xml·CplwLawVO(공유 3종) ② CplwLawController(`/cplw/law/*`, 6개 메뉴) ③ CplwLrgController(`/cplw/lrg/*`, 3개 메뉴) ④ CplwLrgIfController(`/cplw/lrgif/*`, selectProvsHistView 사용 + CplwLawServiceImpl이 CplwLrgIfMapper 주입) 및 CplwLawVO를 DTO로 쓰는 CplwLrgIfVO·CplwLrgIfMapper·CplwLrgIfServiceImpl ⑤ JSP: cplw/law 9개 + cplw/lrgif의 CmprPopupView·LawPopupView ⑥ 권한 자원 CPW_040301_*, CPW_040302_* | 1.3, 5.3, 15.1 | PM/개발팀 | | 미결 | |
| 2 | 조문 Service 분리 여부(REQ-DAT-005)와 소유 프로그램 | 5.3 | 개발팀 | | 미결 | |
| 3 | 권한 속성이 없는 URL(lrgPopupView.do, 상속 update.do)의 AS-IS 실제 허용 여부 (egov-security 미매칭 URL 처리) | 8.1 | 개발팀 | | 미결 | |
| 4 | 세션 충돌 결함 S-1(수정 후 다른 법규 클릭 시 이전 법규 조문 표시)의 운영 재현 여부 | 공유 현황 | 개발팀/운영팀 | | 미결 | |
| 5 | CPW_040301의 lrgPopupView 사용 여부(fn_viewLaw 호출부 없음) — 매핑서에서 사용 메뉴로 유지할지 | 공유 현황 | 업무 담당 | | 미결 | |
| 6 | 조문 상세 팝업의 관련 기준·최적화통제·연관 법령 탭(주석 처리)과 viewChk 기능 부활 여부 | 7.1, REQ-WEB-005 | 업무 담당 | | 미결 | |
| 7 | 세부구분 코드(DETAIL_SE_CD_ID)가 없는 조문 존재 여부 (selectProvsView INNER JOIN) | 6.2 | 운영팀 | | 미결 | |
| 8 | 벌칙(PENLCLS_CN) 표시 요건 | REQ-DAT-006 | 업무 담당 | | 미결 | |
| 9 | 라이브러리 버전 (WEB-INF/lib 없음), POI 시트명 처리 동작 | 3.1, 7.4 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CplwLrgController (GenericController 상속, 오버라이드 2 + 추가 1) | ProvisionController (@RestController) 또는 LawController 하위 엔드포인트 |
| /cplw/lrg/list.do, search.do (세션 VO) | GET /api/laws/{lrgId}/provisions |
| /cplw/lrg/lrgPopupView.do | GET /api/provisions/{provsId} |
| /cplw/lrg/exceldown.do (ExcelUtil) | GET /api/laws/{lrgId}/provisions/excel (SXSSF) |
| @SessionAttributes(CplwLawVO) 공유 | 요청 DTO (ProvisionSearchRequest) |
| selectedMenuId 문자열 분기(viewChk) | 권한 기반 판단 (필요 시) |
| CplwLawService 공유 | 조문 Service(선택) — CplwLaw·CplwLrgIf와 동시 결정 |
| EgovMap / lawMap(CLOB) | ProvisionDto + MyBatis CLOB 매핑 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] eGov 상속·사용: GenericController, @SessionAttributes, EgovMap, PageBounds, BaseException (5.1)
- [x] javax: javax.annotation.Resource, javax.servlet.http.HttpServletRequest/Response (CplwLrgController.java:L8-10)
- [x] `${}`: 0건 (CplwLawMapper.xml)
- [x] Oracle 종속: `||`, TO_CHAR/TO_DATE, 다중값 IN, CLOB LIKE (6.2)
- [x] 상속 URL 중 SQL 없는 것: view, save, insert, delete, duplchk, updateSttus (6.2, 7.1 C). view.do는 권한 등록까지 됨
- [x] 화면 제어만 있는 것: viewChk(주석 영역), 메뉴 유형 분기 없음 (공유 현황)
- [x] DISALLOWED_FIELDS 빈 배열 (7.3)
- [x] 공유 Service·세션 키 충돌: 공유 현황 (1)(2)
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. CplwLaw·CplwLrg·CplwLrgIf 동시 전환 범위와 공유 Service(DTO) 계약 확정 (15.2 No.1, REQ-DAT-005)
2. 조문 SQL 이관(selectProvsList lrgId 필수화, selectProvsView), 결과 비교 기대값에서 세션 결함 시나리오 제외
3. 조문 목록·상세·엑셀 API 구현 (무상태, lrgId 경로 변수)
4. 권한 자원 재등록 (CPW_040302·CPS_040302, 조문 상세 포함), 상속 URL 미구현
5. React: 법규 목록 → 조문 목록 라우트, 조문 상세 모달
6. 법규 등록현황·법규조회·사규 팝업·제·개정 등록 비교 팝업 회귀 테스트
