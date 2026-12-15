# CpcnCtrtRcept 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.42. `CpcnCtrtRceptController`(`/cpcn/ctrtrcept/*`)는 **클린계약 접수**(계약정보·관련부서·관련 GW문서·입찰정보·입찰 지명업체) 프로그램입니다. 현업 메뉴 "계약정보 등록"에서는 진입 프로그램으로 목록·등록·수정·삭제·엑셀 전체를 쓰고, 관리부서 메뉴 "계약결과 등록"에서는 결과 화면 상단에 **접수정보 블록을 include**(`incCpcnCtrtRceptView.do`)하는 용도로만 씁니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_070201 | 준법활동 관리 > 클린계약정보 관리 > 계약정보 등록 (MNGR_USE_AT='Y') | 현업 CPS (COM_005_003) | 진입(목록·상세·등록·수정) + 조각 화면 load(입찰·업체 행 추가) + 엑셀 | `/cpcn/ctrtrcept/list.do`, `search.do`, `view.do`, `regist.do`, `modify.do`, `insert.do`, `update.do`, `delete.do`, `exceldown.do`, `incCpcnCtrtRceptBidRegist.do`, `incCpcnCtrtRceptBidEntRegist.do` | cpcn/ctrtrcept/CpcnCtrtRceptList.jsp:L33,L43,L45,L107 / CpcnCtrtRceptView.jsp:L287~L294 / CpcnCtrtRceptRegist.jsp:L320,L374,L390,L706,L709 |
| CPW_070201 | 준법활동 관리 > 클린계약정보 관리 > 계약결과 등록 | 관리부서 CPW (COM_005_002) | include(`<c:import>`) — 읽기 전용 접수정보 블록 | `/cpcn/ctrtrcept/incCpcnCtrtRceptView.do?pCtrtId=` | cpcn/ctrtrslt/CpcnCtrtRsltRegist.jsp:L14 / CpcnCtrtRsltView.jsp:L23 |
| (매핑서 미기재) CPW_070202 | 준법활동 관리 > 클린계약정보 관리 > 계약결과 보고 | 관리부서 CPW | include — 결과 보고 화면이 여는 결과 상세 팝업(`/cpcn/ctrtrslt/popup/view.do`) 안에서 | `/cpcn/ctrtrcept/incCpcnCtrtRceptView.do?pCtrtId=` | cpcn/ctrtrslt/CpcnCtrtRsltPopupView.jsp:L23 ← cpcn/ctrtrsltreprt/CpcnCtrtRsltReprtRegist.jsp:L121, CpcnCtrtRsltReprtView.jsp:L90 |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L139(CPW_070201),L140(CPW_070202),L270(CPS_070201). (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략. Mapper XML 폴더 철자는 `cpcn/ctrcrcept/`)

### 메뉴별 동작 분기

같은 Controller를 쓰지만 동작은 `menuMngrAt`(선택 메뉴의 메뉴관리자 여부)과 접수 상태 `sttusCdId`로 갈립니다. `menuMngrAt`는 CustomInterceptor가 `selectedMenuId` 파라미터로 선택 메뉴를 바꿀 때 `TB_COSY_AUTH_MENU.MANAGE_AT`에서 읽어 로그인 정보에 보관한 값입니다(cosy/util/CommonUtil.java:L149~L173,L194~L201; cosy/util/CustomInterceptor.java:L208~L211).

| 분기 지점 | CPS_070201 메뉴관리자 (MANAGE_AT=Y, 의도: ROLE_CLEAN) | CPS_070201 일반 사용자 (ROLE_STOPRT 등) | CPW_070201 / CPW_070202 (include) | 출처 |
|---|---|---|---|---|
| 목록 범위 | 전체 접수 건 | `A.CHRG_DEPT_ID = #{sdeptId}` (본인 부서가 담당부서인 건만) | 해당 없음(목록 미사용) | CpcnCtrtRceptController.java:L60; ctrcrcept/CpcnCtrtRceptMapper.xml:L55~L57 |
| 등록 버튼(목록·상세) | 노출 | 숨김 | - | CpcnCtrtRceptList.jsp:L42~L44; CpcnCtrtRceptView.jsp:L288~L289 |
| 수정·삭제 버튼 | `calBtn`이 참일 때(상태가 작성 CPW_313_001 또는 검토반려 CPW_313_003) | 숨김 | - | CpcnCtrtRceptView.jsp:L290~L293; CpcnCtrtRceptVO.java:L170~L176 |
| 임시저장·검토요청 버튼(등록 화면) | 노출 → `sttusCdId`를 CPW_313_001/002로 설정해 insert/update | 숨김 | - | CpcnCtrtRceptRegist.jsp:L321~L324,L449~L452 |
| 검토 반려 의견 | 상태 CPW_313_003이면 상세에 반려 의견·검토일시·검토자 표시 | 동일 | include 블록에는 없음(결과 화면이 자체 표시) | CpcnCtrtRceptView.jsp:L258~L283 |
| 접수정보 조회 | view.do (전체 화면, Tiles 서브 레이아웃) | 동일 (담당부서 검증 없음) | incCpcnCtrtRceptView.do (레이아웃 없는 JSP 조각, `pCtrtId`로 조회) | CpcnCtrtRceptController.java:L161~L177 |

**서버 검증은 없습니다.** `menuMngrAt`·`calBtn`은 화면 버튼 노출에만 쓰이고, insert/update/delete/modify는 사용자·상태·담당부서를 확인하지 않습니다(8장).

참고: 메뉴관리자 권한을 줄 `ROLE_CLEAN`은 메뉴 스크립트에서 CPS_070201의 MANAGE_AT='Y'로 지정되지만(INSERT_CPSOL_MENU.sql:L3129~L3130,L3160~L3162,L3183), 권한 자체(TB_COSY_AUTH)와 권한 부서(총무파트 37342, 준법감시팀 11608) INSERT는 주석 처리되어 있습니다(DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L27,L54~L55,L64~L65). 운영 DB에 ROLE_CLEAN이 있는지 확인 필요.

### 접수 → 결과 데이터 흐름

계약결과 등록(CpcnCtrtRslt, CPW_070201)은 이 프로그램이 만든 접수 건을 이어받아 처리합니다. 상태 코드는 CPW_313(클린계약 등록 상태: 001 작성, 002 검토요청, 003 검토반려, 004 완료)이며 **상태 변경 책임이 두 프로그램에 나뉘어 있습니다**. 출처: DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L160,L1137~L1140

| 단계 | 주체(메뉴) | 프로그램·URL | 데이터 변화 | 출처 |
|---|---|---|---|---|
| ① 접수 작성 | CPS_070201 메뉴관리자 | CpcnCtrtRcept `insert.do`/`update.do` (임시저장) | TB_CPCN_CTRT_RCEPT(STTUS=001) + _DEPT/_GWDOC/_BID/_BID_ENT 전체 삭제 후 재입력, 첨부 | CpcnCtrtRceptServiceImpl.java:L28~L176 |
| ② 검토요청 | CPS_070201 메뉴관리자 | 같은 `insert.do`/`update.do` (sttusCdId=002) | STTUS=002. 이후 수정·삭제 버튼 숨김 | CpcnCtrtRceptRegist.jsp:L702~L710; CpcnCtrtRceptVO.java:L172 |
| ③ 결과 화면 목록 노출 | CPW_070201 | CpcnCtrtRslt `list.do` | 접수 테이블에서 STTUS IN (002, 004)만 조회 | ctrcrslt/CpcnCtrtRsltMapper.xml:L67 |
| ④ 접수 검토 | CPW_070201 | CpcnCtrtRslt `updateSttus.do` (반려 003 / 확인 004) + 화면 상단에 이 프로그램의 `incCpcnCtrtRceptView.do` include | **결과 프로그램이 접수 테이블을 직접 UPDATE**: STTUS_CD_ID, EXMNT_OPN, EXMNT_DT, EXMNT_USER_ID/BGNDE | ctrcrslt/CpcnCtrtRsltMapper.xml:L139~L147; cpcn/ctrtrslt/CpcnCtrtRsltController.java:L45~L67; CpcnCtrtRsltRegist.jsp:L14,L47~L48,L458~L470 |
| ⑤a 반려 후 재작성 | CPS_070201 | CpcnCtrtRcept `view.do`(반려 의견 표시) → `modify.do` → `update.do`(002 재요청) | STTUS 003 → 002, 자식 테이블 삭제·재입력 | CpcnCtrtRceptView.jsp:L258~L283 |
| ⑤b 확인 후 결과 등록 | CPW_070201 | CpcnCtrtRslt insert/update | TB_CPCN_CTRT_RSLT(키 = 접수 CTRT_ID), _RSLT_BID/_RSLT_BID_ENT(키 = **접수의 BID_ID·BID_ENT_ID**), _RSLT_BID_GWDOC, _RSLT_MTG | 2.9 CpcnCtrtRslt 문서 6.2·6.4; ctrcrslt/CpcnCtrtRsltMapper.xml:L150~L223 |
| ⑥ 결과 보고 | CPW_070202 | CpcnCtrtRsltReprt (결재) + 결과 상세 팝업에서 접수정보 include | 접수·결과 테이블 읽기 | ctrcrsltreprt/CpcnCtrtRsltReprtMapper.xml:L110~L145,L176~L200; CpcnCtrtRsltPopupView.jsp:L23 |
| (역방향) 접수 목록의 결과 상태 | CPS_070201 | CpcnCtrtRcept `list.do`·`exceldown.do` | 접수 목록이 TB_CPCN_CTRT_RSLT.STTUS_CD_ID를 "결과 상태"로 함께 표시·검색 | ctrcrcept/CpcnCtrtRceptMapper.xml:L30~L31,L40~L45,L68~L70 |

### 공유 테이블

| 테이블 | 이 프로그램(접수) | CpcnCtrtRslt(결과) / RsltPopup | CpcnCtrtRsltReprt(결과 보고) | 비고 |
|---|---|---|---|---|
| TB_CPCN_CTRT_RCEPT | C·R·U·D (list/view/insert/update/delete, 상속 updateSttus는 STTUS만) | R(list/view/excel/popupList) + **U(updateSttus: 상태·검토 의견)** | R(listCtrtDtls, listExcel) | 상태 컬럼을 두 프로그램이 갱신 |
| TB_CPCN_CTRT_RCEPT_BID | 저장 때마다 전체 DELETE 후 INSERT | R(listBid ⟕ RSLT_BID, listGwdoc, excelList, 건수) | R(건수) | BID_ID가 결과 테이블의 키 |
| TB_CPCN_CTRT_RCEPT_BID_ENT | 전체 DELETE 후 INSERT | R(listBidEnt ⟕ RSLT_BID_ENT, excelList) | - | BID_ENT_ID가 결과 테이블의 키 |
| TB_CPCN_CTRT_RCEPT_DEPT | 전체 DELETE 후 INSERT | R(건수) | R(건수) | |
| TB_CPCN_CTRT_RCEPT_GWDOC | 전체 DELETE 후 INSERT | - | - | |
| TB_CPCN_CTRT_RSLT | R(list: 결과 상태) | C·R·U | R | |
| TB_COCM_GWDOC | R(listGwdoc) | R | - | GW 연계 문서 마스터 |

출처: ctrcrcept/CpcnCtrtRceptMapper.xml 전체; ctrcrslt/CpcnCtrtRsltMapper.xml:L34~L35,L49,L105,L139~L147,L158,L196,L265,L310~L353,L411~L420; ctrcrslt/CpcnCtrtRsltPopupMapper.xml:L25~L34,L88; ctrcrsltreprt/CpcnCtrtRsltReprtMapper.xml:L132~L144,L198~L200. DDL: DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L7588~L7894

교차 참조: [2.9 CpcnCtrtRslt_pgm_request.md](../2.9%20준법활동%20관리%20(관리부서)/CpcnCtrtRslt_pgm_request.md) — 같은 흐름을 결과 쪽에서 정리했습니다(RSK-003 "결과 프로그램이 접수 테이블 상태를 직접 갱신", REQ-WEB-004 접수 검토 API). 이 문서의 TO-BE API 이름(`/api/cpcn/ctrt-receipts`)은 그 문서와 맞췄습니다.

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcnCtrtRceptController (사용 메뉴 2개, 매핑서 미기재 1개 별도) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 6개(List/View/Regist + Inc 조각 3개)와 결과 화면 include 3곳은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcnCtrtRceptController(215줄), CpcnCtrtRceptService(21줄), CpcnCtrtRceptServiceImpl(196줄), CpcnCtrtRceptMapper(41줄), CpcnCtrtRceptVO(688줄), cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml(322줄, SQL 18개 + resultMap 1), 검증 규칙 validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml, ID 채번 설정 3종(context-idgen.xml:L315~L357) |
| 제외 범위 | CpcnCtrtRslt·CpcnCtrtRsltPopup·CpcnCtrtRsltReprt(별도 문서, 의존 관계만 기재), FileService·ExcelUtil·GW 문서 팝업 공통, GenericController/GenericServiceImpl |
| 전환 원칙 | 접수 데이터 구조·상태 흐름은 유지. 화면 버튼으로만 하던 권한·상태 통제를 서버로 옮김. 결과 화면이 쓰는 접수 조회는 공통 API로 분리 |
| 전제 조건 | DB 스키마(TB_CPCN_CTRT_RCEPT*) 변경 없음, TB_COCM_IDGEN 채번 키 유지 |
| 제약 사항 | 결과 등록·결과 보고 화면이 접수 조회 결과(rlist/glist/bidList 구조)를 그대로 쓰므로 조회 계약을 공통으로 고정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 클린계약 접수 | 계약 건의 담당부서·담당자, 계약업무명·내용, 접수방법, 제안/가격 평가기준, 관련부서, 관련 GW문서, 입찰정보(입찰방법 CPW_310, 선정방식 CPW_311, 공고기간·매체, 접수마감)와 입찰 지명업체(입찰여부, 접수/거절 일시, 접수서류, 비고, 첨부) |
| CPW_313 | 클린계약 등록 상태: 001 작성, 002 검토요청, 003 검토반려, 004 완료 |
| menuMngrAt | 선택 메뉴에 대한 메뉴관리자 여부(Y/N). TB_COSY_AUTH_MENU.MANAGE_AT |
| calBtn | 수정·삭제 버튼 노출 여부. 상태 002·004이면 false (CpcnCtrtRceptVO.java:L170~L176) |
| include 조각 | `incCpcnCtrtRceptView.do`가 반환하는 레이아웃 없는 JSP(`/cpcn/ctrtrcept/IncCpcnCtrtRceptView`). 결과 화면이 `<c:import>`로 끼워 넣음 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1, javax.annotation.Resource | jakarta.* | 변경 | CpcnCtrtRceptController.java:L7~L9; CpcnCtrtRceptServiceImpl.java:L5~L6 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ + 자체 페이징 | 변경 | CpcnCtrtRceptController.java:L61~L62 |
| ID 채번 | EgovTableIdGnrServiceImpl (TB_COCM_IDGEN) 3종 | 자체 채번 컴포넌트 또는 시퀀스 | 대체 | 6.4 |
| 엑셀 | ExcelUtil.excelDownload (POI 계열, 버전 미확인) | POI 최신 | 변경 | CpcnCtrtRceptController.java:L205 |
| 뷰 | JSP + Tiles3(tilessub) + JSP 조각 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=CpcnCtrtRceptVO.class)`로 VO를 세션에 보관합니다. include 호출(`incCpcnCtrtRceptView.do`)도 같은 Controller이므로 결과 화면을 여는 순간 세션의 `cpcnCtrtRceptVO`가 결과 화면의 접수 건으로 바뀝니다(확인 필요, 7.3). 출처: CpcnCtrtRceptController.java:L32

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcn.ctrtrcept (이 문서 범위) | 클린계약 접수 | 5 | |
| com.tyli.cpms.cpcn.ctrtrslt (호출측) | 계약결과 등록, 결과 상세 팝업 | CpcnCtrtRslt*, CpcnCtrtRsltPopup* | include 호출, 접수 테이블 읽기·상태 갱신 |
| com.tyli.cpms.cpcn.ctrtrsltreprt (간접 호출측) | 계약결과 보고 | CpcnCtrtRsltReprt* | 결과 팝업 경유 include |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 (오버라이드 5: list, regist, insert, exceldown + addViewReference) + 추가 3 (incCpcnCtrtRceptBidRegist, incCpcnCtrtRceptBidEntRegist, incCpcnCtrtRceptView) | 화면에서 실제 호출 13 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 18 | select 6, insert 5, update 2, delete 5 (+ resultMap bidMap 중첩 select) |
| JSP 수 | 6 | List, View, Regist, IncCpcnCtrtRceptView, IncCpcnCtrtRceptBidRegist, IncCpcnCtrtRceptBidEntRegist |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpcnCtrtRceptController.java:L26~L27 |
| 2 | egovframework.rte:egovframework.rte.fdl.idgnr | 미확인 | EgovIdGnrService(접수·입찰·업체 ID) | 자체 채번 | - | 대체 | CpcnCtrtRceptController.java:L28,L36~L40; CpcnCtrtRceptServiceImpl.java:L14,L20~L21 |
| 3 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpcnCtrtRceptMapper.java:L9~L10 |
| 4 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징(list) | 자체 페이징 / PageHelper | - | 대체 | GenericController.java:L775~L828 |
| 5 | Apache POI (ExcelUtil 내부) | 미확인 | 엑셀 다운로드 | POI 최신(SXSSF) | Boot 호환 | 변경 | CpcnCtrtRceptController.java:L179~L206 |
| 6 | commons-validator | 미확인 | 서버·클라이언트 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 라이브러리(확인 필요) | 자체 페이징 | 공통 기준선 |
| POI (ExcelUtil) | 미확인 | 구버전이면 CVE 가능(확인 필요) | 최신 POI | 공통 문서 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | 입력 치환 (*.do) | 출력 이스케이프 + 입력 검증 | web.xml:L51 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | `/*`, dispatcher 미지정(REQUEST만) → **`<c:import>` include 요청은 보안 필터를 거치지 않음** | include 제거(API 호출로 대체) | web.xml:L100~L107 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-idgen.xml | cpcnCtrtRceptIdGnrService(CRI_ + 10자리, tableName TB_CPCN_CTRC_RCEPT), cpcnCtrtRceptBidIdGnrService(BDI_, TB_CPCN_CTRC_RCEPT_BID), cpcnCtrtRceptBidEntIdGnrService(BEI_, TB_CPCN_CTRC_RCEPT_BID_ENT), blockSize 1, table TB_COCM_IDGEN | ID 채번 | 같은 TB_COCM_IDGEN 키를 쓰는 자체 채번 서비스(키 문자열 `CTRC` 철자 그대로 유지) | 대체 | src/main/resources/spring/context-idgen.xml:L315~L357 |
| context-transaction.xml | tx:advice + `*Impl.*` | insert/update(마스터+자식 4종 재입력) 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer, mapperLocations `oracle/**` | Mapper 등록(폴더명 ctrcrcept와 무관하게 namespace로 연결) | @MapperScan + mybatis.mapper-locations | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | CpcnCtrtRcept.xml | Bean Validation | 대체 | 공통 기준선 |
| dispatcher-servlet.xml | TilesViewResolver / UrlBasedViewResolver | `tilessub/...` 뷰는 Tiles, `/cpcn/ctrtrcept/Inc...` 뷰는 JSP 직접 | 제거 | 제거 | WebContent/WEB-INF/config/dispatcher-servlet.xml:L96,L113 |

### 4.3 Properties·환경별 설정

전용 키 없음. 엑셀 파일·시트명은 메시지 키 `cpw.cpcn.ctrt.info`. 출처: CpcnCtrtRceptController.java:L198~L200

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(2-인자 생성자 → 뷰 경로를 URL에서 계산) | CpcnCtrtRceptController.java:L33,L42~L44 | URL 24개 + 뷰 경로 `tilessub/cpcn/ctrtrcept/CpcnCtrtRcept*` | 상속 제거, REST API 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 (insert/update 오버라이드, delete는 상속 그대로) | CpcnCtrtRceptServiceImpl.java:L18,L28~L50 | 저장·삭제 | @Service 명시 구현, delete 재작성 | 중 |
| EgovIdGnrService | @Resource 주입 3개 | Controller L36~L40, ServiceImpl L20~L21 | ID 채번 (입찰·업체 ID는 **Controller에서 화면 행 추가 시** 미리 발급) | 서버 저장 시점 채번 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper / EgovMap | 애너테이션·결과 | CpcnCtrtRceptMapper.java:L12~L40; ServiceImpl L77~L86 | Mapper, 목록, GW문서 insert 파라미터 | @Mapper + DTO | 하 |
| BaseException / EgovBizException | throws·catch | Controller 전반 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | CpcnCtrtRceptController.java:L104,L116,L184~L200 | 메시지·엑셀 라벨 | MessageSource | 하 |
| EgovUserDetailsHelper(간접) | CommonUtil.getMenuMngrAt, CommonVO 초기값(suserId, suserBgnde, sdeptId) | Controller L60,L70,L82,L94; CommonVO.java:L126,L129,L135 | 메뉴관리자 여부, 작성자, 본인 부서 | SecurityContext 기반 인증 주체 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일(배열형) | com.tyli.cpms.cocm.file.FileService.comFileArr | Y | 마스터 첨부 1개 + 업체별 첨부 N개를 `unityIdArr` 배열로 저장 | 업로드 API, 업체 첨부는 업체 키로 연결 | CpcnCtrtRceptServiceImpl.java:L31~L34,L43~L46,L147; cocm/file/FileServiceImpl.java:L334~L372 |
| 첨부파일(삭제) | FileService.comFile("D") | Y | delete.do 시 마스터 첨부 | 자식·업체 첨부까지 삭제 | GenericServiceImpl.java:L143 |
| GW 연계 문서 | TB_COCM_GWDOC + goGwdocPopup | Y | 관련 문서 선택(docIdArr) | GW 문서 조회 API(공통) | CpcnCtrtRceptRegist.jsp:L90,L715~L740; XML:L293~L320 |
| 사용자·부서 찾기 팝업 | goFindUserPopup / goFindDeptPopup | Y | 담당자·관련부서 선택 | 공통 조직 API | CpcnCtrtRceptRegist.jsp:L29,L52 |
| 공통코드 태그 | ct:comm (CPW_313, CPW_310, CPW_311, 시·분) | Y | 상태 검색, 입찰방법, 선정방식 | 코드 API | CpcnCtrtRceptList.jsp:L12; IncCpcnCtrtRceptBidRegist.jsp:L30,L90~L91 |
| 엑셀 | com.tyli.cpms.cosy.util.ExcelUtil | Y | 목록 엑셀 | 엑셀 API | 7.5 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함**. insert/update 오버라이드에서 sanctnService 호출 제거됨. delete는 상속 경로로 comSanctn("D") 호출되나 `sanctnVriablNm` 없어 무동작 | 결재 호출 제거 | CpcnCtrtRceptServiceImpl.java:L28~L50; GenericServiceImpl.java:L144; SanctnServiceImpl.java:L104~L110 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| 접수 상태 변경 책임 | 현행(접수=001/002, 결과=003/004 직접 UPDATE) / 접수 도메인 서비스로 일원화 | 접수 도메인 서비스로 일원화 권고, 결과 화면은 `PATCH /api/cpcn/ctrt-receipts/{ctrtId}/review` 호출 | 2.9 CpcnCtrtRslt 문서 RSK-003 |
| include 조각 | 유지 불가(JSP 제거) | 접수 상세 조회 API(`GET /api/cpcn/ctrt-receipts/{ctrtId}`)를 결과 화면 3곳이 공통 호출 + React 공통 컴포넌트 | 공유 현황 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 테이블스페이스 BID_ENC(DDL)는 암호화 테이블스페이스로 보이며 전환과 무관(확인 필요). 출처: CREATE_TB_CPSOL.sql:L7610

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml (폴더 철자 `ctrc`) | MyBatis 3 | CpcnCtrtRceptMapper (GenericMapper + 12개 추가) | 18 | TO_CHAR, TO_DATE, SYSDATE, `\|\|` 문자열 연결, UPPER LIKE | 문법 유지, 자식 저장 방식·정렬 보완 | 중 | src/main/resources/sqlmap/mappers/oracle/cpcn/ctrcrcept/CpcnCtrtRceptMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPCN_CTRT_RCEPT A ⟕ **TB_CPCN_CTRT_RSLT B**(결과 상태), TB_COSY_CODE ×2, TB_COSY_PSN_USER_HIST, TB_COSY_PSN_USER, TB_COSY_PSN_DEPT_HIST + 스칼라 서브쿼리(관련부서 수, 업체 수) | `menuMngrAt != "Y"`이면 `A.CHRG_DEPT_ID = #{sdeptId}`, srchTy=nm/cn/etc LIKE, srchSttusCdId, srchResultSttusCdId(B.STTUS_CD_ID), `ORDER BY CTRT_ID DESC` | TO_CHAR, `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | list.do/search.do(PageBounds), exceldown.do(전체), (상속) listAll/ajaxList/ajaxListAll | XML:L13~L73 |
| view | select (CpcnCtrtRceptVO) | TB_CPCN_CTRT_RCEPT ⟕ 코드·사용자이력 ×2(담당·검토자)·사용자·부서이력 | `CTRT_ID = #{ctrtId}`만 (담당부서 조건 없음). 검토 의견·일시·검토자 포함 | TO_CHAR | view.do, modify.do, incCpcnCtrtRceptView.do | XML:L75~L118 |
| insert | insert | TB_CPCN_CTRT_RCEPT | ctrtId는 Service에서 채번, STTUS_CD_ID는 요청값(001/002), RGS/UPD_USER_ID=`#{suserId}` | SYSDATE | insert.do, (상속) ajaxInsert | XML:L120~L134 |
| update | update | TB_CPCN_CTRT_RCEPT | 마스터 전 컬럼 + STTUS_CD_ID 요청값으로 변경 (상태 전이 검증 없음) | SYSDATE | update.do, (상속) ajaxUpdate | XML:L136~L153 |
| updateSttus | update | TB_CPCN_CTRT_RCEPT | `STTUS_CD_ID = #{sttusCdId}`만 변경 | - | **(상속) updateSttus.do·ajaxUpdateSttus.do — 화면 미사용, 권한 미등록인데 동작함** | XML:L156~L160 |
| delete | delete | TB_CPCN_CTRT_RCEPT | 마스터만 삭제. **자식 4종·결과 테이블은 지우지 않음** | - | delete.do, (상속) ajaxDelete | XML:L162~L165 |
| listBid | select (resultMap bidMap) | TB_CPCN_CTRT_RCEPT_BID ⟕ 코드 ×2 | `CTRT_ID = #{ctrtId}`, 행마다 `listBidEnt`를 중첩 select(N+1) | TO_CHAR(TO_DATE(8자리,'YYYY-MM-DD')) — 'YYYYMMDD' 문자열을 하이픈 포맷으로 파싱(Oracle 관대 파싱에 의존) | addViewReference(bidList) | XML:L5~L10,L168~L193 |
| insertBid | insert | TB_CPCN_CTRT_RCEPT_BID | 날짜 `REPLACE(#{x},'-','')`, RGS_USER_ID=`#{suserId}`(새 VO의 CommonVO 초기값) | SYSDATE | comSave | XML:L195~L209 |
| deleteBid | delete | TB_CPCN_CTRT_RCEPT_BID | CTRT_ID 전체 | - | comSave | XML:L211~L214 |
| listBidEnt | select (EgovMap) | TB_CPCN_CTRT_RCEPT_BID_ENT | ctrtId + bidId, **`ORDER BY A.BID_ID`**(같은 입찰 안 업체 순서 미정 — BID_ENT_ID 정렬이어야 할 것으로 보임) | TO_CHAR, TO_DATE | bidMap 중첩, (Service) listBidEnt | XML:L217~L238 |
| insertBidEnt | insert | TB_CPCN_CTRT_RCEPT_BID_ENT | bidAt=Y면 접수일시, N이면 거절일시만 저장 | SYSDATE | comSave | XML:L240~L256 |
| deleteBidEnt | delete | TB_CPCN_CTRT_RCEPT_BID_ENT | CTRT_ID 전체 | - | comSave | XML:L258~L261 |
| listRelateDept | select | TB_CPCN_CTRT_RCEPT_DEPT ⋈ TB_COSY_PSN_DEPT_HIST | INNER JOIN — 부서 이력이 없으면 행이 사라짐 | - | addViewReference(rlist) | XML:L265~L277 |
| insertRelateDept | insert | TB_CPCN_CTRT_RCEPT_DEPT | PK(CTRT_ID, RELATE_DEPT_ID) — 같은 부서 2번 선택 시 PK 위반 | SYSDATE | comSave | XML:L279~L285 |
| deleteRelateDept | delete | TB_CPCN_CTRT_RCEPT_DEPT | CTRT_ID 전체 | - | comSave | XML:L287~L290 |
| listGwdoc | select | TB_CPCN_CTRT_RCEPT ⟕ _GWDOC ⋈ TB_COCM_GWDOC | LEFT JOIN 뒤 INNER JOIN이라 사실상 내부 조인 | - | addViewReference(glist) | XML:L293~L307 |
| insertGwdoc | insert | TB_CPCN_CTRT_RCEPT_GWDOC | EgovMap 파라미터, RGS 컬럼 없음 | - | comSave | XML:L309~L315 |
| deleteGwdoc | delete | TB_CPCN_CTRT_RCEPT_GWDOC | CTRT_ID 전체 | - | comSave | XML:L317~L320 |

**${} 사용 위치 (SQL Injection 위험)**: 없음 (전수 검색). 목록 정렬은 PageBounds `Order.formString(sortString)`(GenericController.java:L805)과 JSP의 `orderNm` 컬럼명(CpcnCtrtRceptList.jsp:L68)으로 처리되며, paginator가 정렬 문자열을 SQL에 덧붙이는 방식이라 **정렬 컬럼명 검증 여부는 확인 필요**.

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save` → 해당 상속 URL은 호출 시 실패(7.1 B). `updateSttus`는 SQL이 **있어서** 상속 URL이 실제로 동작합니다.

DDL·검증 불일치(확인 필요): `ctrtJobNm` 검증은 500byte인데 컬럼 CTRT_JOB_NM은 VARCHAR2(200) → 200byte 초과 시 DB 오류. CHRG_USER_ID VARCHAR2(8)·CHRG_USER_BGNDE VARCHAR2(30)으로 다른 테이블(USER_ID 30, BGNDE 8)과 길이가 뒤바뀐 것으로 보임. 출처: validator/cpcn/ctrtrcept/CpcnCtrtRcept.xml:L9~L16; CREATE_TB_CPSOL.sql:L7590~L7595

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | CpcnCtrtRceptServiceImpl.insert/update/delete | @Transactional | GenericServiceImpl.java:L26 |
| insert 처리 단위 | ctrtId 채번 → 첨부 배열 저장 → 마스터 INSERT → comSave(관련부서·GW문서·입찰·업체 **전체 DELETE 후 INSERT**) | 한 트랜잭션 | 유지하되 자식은 차분 반영(merge) 검토 | CpcnCtrtRceptServiceImpl.java:L28~L38,L53~L176 |
| update 처리 단위 | 첨부 배열 저장 → 마스터 UPDATE → comSave(동일) | 한 트랜잭션 | 동일 | L41~L50 |
| delete 처리 단위 | (상속) 마스터 첨부 삭제 → 결재 무동작 → 마스터 DELETE | 한 트랜잭션 | 자식 4종·업체 첨부 삭제 추가, 결과 존재 시 삭제 금지 | GenericServiceImpl.java:L142~L146 |
| 트랜잭션 밖 채번 | 입찰·업체 ID는 화면에서 행을 추가할 때 Controller가 미리 발급(저장 안 하면 결번) | incCpcnCtrtRceptBid(Ent)Regist.do | 저장 시점 채번 | CpcnCtrtRceptController.java:L129~L159 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 접수 ID CTRT_ID | cpcnCtrtRceptIdGnrService.getNextStringId() → `CRI_0000000001` | TB_COCM_IDGEN (TABLE_NAME='TB_CPCN_CTRC_RCEPT') | 같은 키로 자체 채번 (결과·결과보고가 같은 CTRT_ID 사용) |
| 입찰 ID BID_ID | cpcnCtrtRceptBidIdGnrService → `BDI_...`. **Controller가 행 추가 시 발급해 hidden으로 내려보내고, 저장 때 요청값을 그대로 사용** | TB_COCM_IDGEN ('TB_CPCN_CTRC_RCEPT_BID') | 서버가 저장 시 발급, 기존 행은 ID 유지 |
| 업체 ID BID_ENT_ID | cpcnCtrtRceptBidEntIdGnrService → `BEI_...` (동일 방식) | TB_COCM_IDGEN ('TB_CPCN_CTRC_RCEPT_BID_ENT') | 동일 |
| 키 유지 필요성 | update 때 자식을 지우고 같은 BID_ID·BID_ENT_ID로 재입력 → 결과 테이블(TB_CPCN_CTRT_RSLT_BID/_BID_ENT)과 키로 연결 | - | ID를 바꾸는 수정은 결과 존재 시 금지 |
| 출처 | context-idgen.xml:L315~L357; CpcnCtrtRceptController.java:L134~L135,L151; CpcnCtrtRceptServiceImpl.java:L30,L93,L135 | | |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 2-인자 생성자 → `urlBase=/cpcn/ctrtrcept`, `filePath=tilessub/cpcn/ctrtrcept`, `fileSuffix=CpcnCtrtRcept`(VO명에서 VO 제거) (GenericController.java:L69~L75,L906~L936). redirect는 `urlBase + /view.do|list.do + selectedMenuParam`(L846~L848). 권한 등록 열은 TB_COSY_RSC(INSERT_CPSOL_MENU.sql:L1517~L1526, 메뉴 연결 L2950~L2959).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| CpcnCtrtRceptController(오버라이드) | /cpcn/ctrtrcept/list.do, search.do | GET/POST | String(뷰) | tilessub/cpcn/ctrtrcept/CpcnCtrtRceptList, model: list, menuMngrAt. list.do만 검색조건 초기화 | CPS_070201 메뉴 진입·검색·목록 버튼 | CPS_070201_01, _02 | GET /api/cpcn/ctrt-receipts?page&size&srchTy&srchWrd&srchSttusCdId&srchResultSttusCdId (부서 범위는 서버가 권한으로 결정) | 변경 | CpcnCtrtRceptController.java:L48~L72; CpcnCtrtRceptList.jsp:L33 |
| CpcnCtrtRceptController(상속 + addViewReference 오버라이드) | /cpcn/ctrtrcept/view.do | POST | String(뷰) | tilessub/.../CpcnCtrtRceptView, model: rlist(관련부서), glist(GW문서), bidList(입찰+업체 중첩), menuMngrAt | 목록 행 클릭, insert/update 후 redirect | CPS_070201_03 | GET /api/cpcn/ctrt-receipts/{ctrtId} (관련부서·문서·입찰·업체 포함) | 변경 | GenericController.java:L203~L218; CpcnCtrtRceptController.java:L76~L84; CpcnCtrtRceptList.jsp:L104~L108 |
| CpcnCtrtRceptController(오버라이드) | /cpcn/ctrtrcept/regist.do | POST | String(뷰) | tilessub/.../CpcnCtrtRceptRegist (빈 VO) | 목록·상세 "등록"(메뉴관리자만 노출) | CPS_070201_04 | 화면 전용 → 프론트 폼 | 제거 | CpcnCtrtRceptController.java:L87~L96 |
| CpcnCtrtRceptController(상속) | /cpcn/ctrtrcept/modify.do | POST | String(뷰) | 조회 후 Regist 뷰 (addViewReference로 자식 목록 포함) | 상세 "수정"(메뉴관리자 + calBtn) | CPS_070201_05 | 화면 전용 → 상세 API 재사용 | 제거 | GenericController.java:L246~L261 |
| CpcnCtrtRceptController(오버라이드) | /cpcn/ctrtrcept/insert.do | POST(multipart) | ModelAndView(RedirectView) | `/cpcn/ctrtrcept/view.do` redirect + Flash. 검증 실패 시 Regist 뷰 | 등록 화면 "임시저장"(001)·"검토요청"(002) | CPS_070201_06 | POST /api/cpcn/ctrt-receipts (중첩 JSON: relateDepts, docIds, bids[ents]), 상태는 별도 동작(`/submit`)으로 분리 권고 | 변경 | CpcnCtrtRceptController.java:L100~L125; CpcnCtrtRceptServiceImpl.java:L28~L38; CpcnCtrtRceptRegist.jsp:L449~L711 |
| CpcnCtrtRceptController(상속) | /cpcn/ctrtrcept/update.do | POST(multipart) | ModelAndView(RedirectView) | view.do redirect + Flash | 수정 화면 저장 | CPS_070201_07 | PUT /api/cpcn/ctrt-receipts/{ctrtId} (+ POST .../{ctrtId}/submit) | 변경 | GenericController.java:L343~L367; CpcnCtrtRceptServiceImpl.java:L41~L50 |
| CpcnCtrtRceptController(상속) | /cpcn/ctrtrcept/delete.do | POST(goDelete) | ModelAndView(RedirectView) | 마스터 삭제 후 list.do redirect | 상세 "삭제"(메뉴관리자 + calBtn) | CPS_070201_08 | DELETE /api/cpcn/ctrt-receipts/{ctrtId} (자식 포함, 결과 있으면 409) | 변경 | GenericController.java:L407~L425; GenericServiceImpl.java:L142~L146; CpcnCtrtRceptView.jsp:L292 |
| CpcnCtrtRceptController(오버라이드) | /cpcn/ctrtrcept/exceldown.do | POST | void (ExcelUtil이 응답 직접 출력) | 엑셀 9열(계약업무명, 담당부서, 담당자, 관련부서 수, 업체 수, 접수상태, 결과상태, 수정자, 수정일) | 목록 "엑셀" | CPS_070201_09, _10 (같은 URL 중복 등록) | GET /api/cpcn/ctrt-receipts/excel?검색조건 | 변경 | CpcnCtrtRceptController.java:L179~L206; CpcnCtrtRceptList.jsp:L45 |
| CpcnCtrtRceptController(추가) | /cpcn/ctrtrcept/incCpcnCtrtRceptBidRegist.do | GET (jQuery `.load`) | String(뷰) | JSP 조각 IncCpcnCtrtRceptBidRegist (새 bidId·bidEntId 발급) | 등록·수정 화면 "입찰 추가" | **미등록** | 제거(프론트에서 행 추가, 서버는 저장 시 채번) | 제거 | CpcnCtrtRceptController.java:L129~L143; CpcnCtrtRceptRegist.jsp:L371~L375 |
| CpcnCtrtRceptController(추가) | /cpcn/ctrtrcept/incCpcnCtrtRceptBidEntRegist.do | POST (jQuery `.load`, bidId 전달) | String(뷰) | JSP 조각 IncCpcnCtrtRceptBidEntRegist (새 bidEntId 발급) | "업체 추가" | **미등록** | 제거 | 제거 | CpcnCtrtRceptController.java:L145~L159; CpcnCtrtRceptRegist.jsp:L385~L391 |
| CpcnCtrtRceptController(추가) | /cpcn/ctrtrcept/incCpcnCtrtRceptView.do | GET (`<c:import>`, pCtrtId) | String(뷰) | JSP 조각 IncCpcnCtrtRceptView (view + addViewReference와 같은 모델) | **CPW_070201 결과 등록·상세, CPW_070202 결과 상세 팝업** | **미등록** (include는 보안 필터 미경유) | GET /api/cpcn/ctrt-receipts/{ctrtId} 공통 사용 | 대체 | CpcnCtrtRceptController.java:L161~L177; CpcnCtrtRsltRegist.jsp:L14; CpcnCtrtRsltView.jsp:L23; CpcnCtrtRsltPopupView.jsp:L23 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cpcn/ctrtrcept/listAll.do, searchAll.do | 동작(페이징 없이 List 뷰). **menuMngrAt을 서버에서 설정하지 않아** 요청값/세션값 사용 | 미등록 | 제거 | GenericController.java:L174~L193 |
| /cpcn/ctrtrcept/updateSttus.do, ajaxUpdateSttus.do | **동작**: 접수 상태를 임의 값으로 변경(예: 002 → 004 완료로 검토 우회). 결과 프로그램의 검토 의견·검토자 기록 없이 변경 | 미등록 | 제거(상태 변경은 정식 API로만) | L378, L642; XML:L156~L160 |
| /cpcn/ctrtrcept/ajaxList.do, ajaxListAll.do | 동작(JSON). menuMngrAt 서버 설정 없음 → 요청에 `menuMngrAt=Y`를 넣으면 전 부서 목록 | 미등록 | 제거 | L472, L494; XML:L55 |
| /cpcn/ctrtrcept/ajaxView.do | 동작(JSON 상세, 담당부서 검증 없음) | 미등록 | 제거 | L515 |
| /cpcn/ctrtrcept/ajaxInsert.do, ajaxUpdate.do | 동작(insert/update와 같은 저장) | 미등록 | 제거 | L572, L607 |
| /cpcn/ctrtrcept/ajaxDelete.do | 동작(마스터 삭제) | 미등록 | 제거 | L669 |
| /cpcn/ctrtrcept/save.do, ajaxSave.do | 실패(`save` SQL 없음) | 미등록 | 제거 | L273, L537 |
| /cpcn/ctrtrcept/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /cpcn/ctrtrcept/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·JSP 없음) | 미등록 | 제거 | L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcn/ctrtrcept/{동작}.do | /api/cpcn/ctrt-receipts[/{ctrtId}[/submit\|/review]] |
| 요청 파라미터 | @ModelAttribute VO + 동적 이름 파라미터(`ctrtNm_{bidId}`, `entNm_{bidId}_{bidEntId}`, `bidEntIdArr_{bidId}`)를 `request.getParameter`로 직접 읽음 | 중첩 JSON DTO (bids[].ents[]) + @Valid |
| 응답 형식 | Tiles JSP / JSP 조각 / Flash | { code, message, data } |
| 상세 응답 | 모델 키 rlist/glist/bidList(typeList 중첩) | 하나의 상세 DTO — 결과 화면 3곳과 공통 계약 |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) | page, size, sort(허용 컬럼 화이트리스트) |
| 날짜 형식 | 화면 'YYYY-MM-DD', DB 'YYYYMMDD' + 시·분 별도 컬럼 | ISO-8601 (date, time) |
| 오류 응답 | 예외 삼킴(list·include), Flash | ProblemDetail |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`(작성자), **`sdeptId`(목록 부서 필터)**, `menuMngrAt`(listAll/ajaxList/exceldown), `sttusCdId` 모두 요청으로 조작 가능 | 이 Controller 전체 | 요청 DTO에서 제외, 서버 주입 | CpcnCtrtRceptController.java:L209~L214; XML:L55~L57 |
| @SessionAttributes(types=CpcnCtrtRceptVO) | 세션 | 같은 세션에서 결과 화면을 열면 include 호출이 세션 VO를 결과 화면의 접수 건으로 바꿈. 접수 수정 폼은 hidden ctrtId가 있어 대상은 유지되나, 폼에 없는 필드는 세션 값이 섞일 수 있음(확인 필요) | 이 Controller 전체 + include | 제거 | CpcnCtrtRceptController.java:L32,L161~L177; CpcnCtrtRceptRegist.jsp:L10 |
| CustomInterceptor | Interceptor | selectedMenuId로 선택 메뉴·menuMngrAt 갱신, 시스템 로그 | 전체 | 인증 주체 + 권한으로 대체 | cosy/util/CustomInterceptor.java:L130~L150,L200~L211 |
| springSecurityFilterChain (REQUEST만) | Filter | include(`c:import`) 요청은 URL 인가를 거치지 않음 | incCpcnCtrtRceptView.do | API 인가로 통일 | web.xml:L100~L107 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| list·view·include·incBid*: 예외 로그 후 삼킴 → 빈 목록·빈 블록 | CpcnCtrtRceptController.java:L64~L68,L136~L140,L152~L156,L170~L174 | 오류 응답 |
| insert/update: 예외 메시지 Flash 후 view.do redirect (insert 실패 시 ctrtId가 세션 VO에 채번만 된 상태로 view 조회 → 빈 상세, 확인 필요) | CpcnCtrtRceptController.java:L113~L124; CpcnCtrtRceptServiceImpl.java:L30 | 422/500 + 입력 유지 |
| comSave: `request.getParameter`를 null 검사 없이 사용(insert/update 앞부분은 `request != null` 검사) → request 없이 호출하면 NPE | CpcnCtrtRceptServiceImpl.java:L31,L43 vs L94~L146 | DTO 기반으로 재작성 |
| 같은 관련부서 중복 선택 시 PK 위반 → 저장 실패 메시지 | XML:L279~L285; DDL PK(CTRT_ID, RELATE_DEPT_ID) | 중복 제거·검증 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드(배열) | `/file/fileUploadArr.do` include가 마스터용(`unityId`) 1개와 업체마다(`entUnityId_{bidId}_{bidEntId}`) 1개씩 생성 → comFileArr가 `fileVriablNmArr` 순서대로 `unityIdArr` 배열 생성 → 마스터는 `unityIdArr[0]`, 업체는 **`unityIdArr[i+j+1]`**(i=입찰 순번, j=업체 순번) | 공통 기본값(확인 필요) | 업체별 첨부를 업체 키로 직접 연결 |
| **결함: 업체 첨부 인덱스** | `i+j+1`은 입찰이 2개 이상이고 앞 입찰에 업체가 2개 이상이면 겹침(예: 입찰0 업체0·1 → 1·2, 입찰1 업체0 → 2). 뒤 입찰 업체가 앞 입찰 업체의 첨부 ID를 받고, 자기 첨부는 연결이 끊김. 화면 DOM 순서가 배열 순서와 같다는 전제(확인 필요) | - | 누적 인덱스 또는 이름 기반 매핑으로 수정 (CpcnCtrtRceptServiceImpl.java:L147) |
| 첨부 조회 | 상세·include `/file/fileList.do` | - | 파일 목록 API (CpcnCtrtRceptView.jsp:L103~L107; IncCpcnCtrtRceptView.jsp:L109~L113,L251~L255) |
| 첨부 삭제 | delete.do는 마스터 첨부만 comFile("D") 대상, 업체 첨부는 남음 | - | 자식 첨부까지 삭제 |
| 엑셀 다운로드 | ExcelUtil.excelDownload(FILE_NAME/SHEET_NAME/ROW_LIST/CELL_MAP_KEY/CELL_LABEL_1/TEXT_ALIGN). ROW_LIST = `service.list(entity)` 전체(페이징 없음). menuMngrAt은 세션 VO 또는 요청값(서버 재설정 없음). 라벨은 "등록자·등록일"인데 값은 수정자(updUserNm)·수정일(updDe) | 건수 제한 없음 | 서버가 부서 범위 결정, SXSSF 스트리밍, 라벨 정정 (CpcnCtrtRceptController.java:L182~L205) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| include 대체 | 결과 등록·상세(CPW_070201)와 결과 상세 팝업(CPW_070202)은 React 공통 "접수정보" 컴포넌트가 `GET /api/cpcn/ctrt-receipts/{ctrtId}`를 호출 |
| 동적 행 추가 | 입찰·업체 행 추가는 프론트 상태로 처리(서버 왕복·ID 선발급 제거) |
| CSRF | insert/update/delete/submit/review에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | CPS_070201 메뉴에 list/search/view/regist/modify/insert/update/delete/exceldown(×2) 10개. include·조각 URL 3개 미등록 | 화면 사용 API 기준 재작성 | INSERT_CPSOL_MENU.sql:L1517~L1526, L2950~L2959 |
| 권한 부여 범위 | CPS_* 현업 메뉴 자원은 ROLE_ADMIN·ROLE_MANAGE·ROLE_STOPRT(집행부서)·ROLE_CNFIT·ROLE_COACH·ROLE_INFPT·ROLE_AUDIT·ROLE_MNGMT·ROLE_CLEAN에 일괄 부여 → **insert/update/delete도 일반 현업 사용자에게 열려 있음** | 쓰기 API는 메뉴관리자(클린계약 담당) 권한으로 제한 | INSERT_CPSOL_MENU.sql:L3112~L3130,L3135~L3162; DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L21 |
| 메뉴관리자 통제 | menuMngrAt은 **화면 버튼만** 제어. 서버 insert/update/delete/modify는 검사 없음 | 서버에서 메뉴관리자 권한 검사 | 공유 현황 분기 표 |
| 데이터 범위(부서) | 목록만 `CHRG_DEPT_ID = sdeptId`로 제한. view/modify/update/delete/include는 ctrtId만 알면 어떤 건이든 처리. 또 sdeptId 자체를 요청으로 바꿀 수 있음 | 상세·수정·삭제에도 같은 범위 검사, sdeptId는 인증 주체에서 | XML:L55~L57,L117; CpcnCtrtRceptController.java:L209~L214 |
| 상태 통제 | 수정·삭제 금지 상태(002·004)는 calBtn으로 버튼만 숨김. update.do로 004 건 수정, delete.do로 결과가 있는 건 삭제, updateSttus.do로 임의 상태 지정 가능 | 상태 전이 규칙을 서버에서 검사 | CpcnCtrtRceptVO.java:L170~L176; XML:L136~L165 |
| 결과 화면 include | CPW_070201·CPW_070202 화면에서 include로 호출. include는 보안 필터 미경유. 직접 요청 시 미등록 URL의 인가 동작은 확인 필요 | 접수 상세 API를 결과 화면 권한(관리부서)으로도 허용하도록 명시 | web.xml:L100~L107; context-security.xml:L106~L134 |
| 메뉴관리자 권한 존재 | ROLE_CLEAN 권한 INSERT가 주석 처리됨 → 운영에서 누가 메뉴관리자인지 확인 필요 | 권한 체계 확정 | INSERT_COMSOL_BASIS.sql:L27 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음 (정렬 문자열 처리 방식은 확인 필요)
- [ ] XSS: 접수 상세·include는 `c:out` 사용(확인된 범위). GW 문서 행은 JS 문자열 결합으로 생성(`vo.docSj` 직접 append) → 이스케이프 확인 필요 (CpcnCtrtRceptRegist.jsp:L733~L734)
- [ ] CSRF: 저장·삭제 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → `suserId` 위조, **`sdeptId` 변경으로 타 부서 접수 목록 조회**, `menuMngrAt=Y`로 listAll/ajaxList/exceldown 전 부서 조회
- [ ] **쓰기 권한 우회**: 메뉴관리자가 아닌 현업 사용자도 insert/update/delete 직접 호출 가능(권한 일괄 부여)
- [ ] **상태 우회**: updateSttus.do(미등록·동작)로 검토 없이 완료(004) 처리 가능 여부 — 미등록 URL 인가 동작 확인 필요
- [ ] 임의 조회: view.do·incCpcnCtrtRceptView.do에 담당부서 검증 없음
- [ ] 클라이언트가 보낸 bidId·bidEntId를 그대로 키로 저장 → 다른 접수 건의 결과 키와 같은 ID를 넣는 조작 가능성(PK에 CTRT_ID 포함이라 충돌은 없으나 무결성 검증 없음)
- [ ] 첨부 확장자·용량 제한 미지정

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| GW 연계 문서 | 그룹웨어(문서 마스터 TB_COCM_GWDOC) | 수신(조회) | DB 테이블 조회 + 문서 URL 팝업(`fn_docViewPopup(docUrl)`) | 관련 문서 docId만 저장 | 화면 조작 시 | GW 문서 공통 API | XML:L293~L320; CpcnCtrtRceptRegist.jsp:L90~L112. TB_COCM_GWDOC 적재 방식은 공통 문서(확인 필요) |
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음** (insert/update 오버라이드에서 제외, delete 경로 호출은 무동작). 결재는 결과 보고(CpcnCtrtRsltReprt)에서 수행 | - | 결재 호출 제거 | 5.2 |
| 알림·메일 | - | - | - | 없음 (검토요청 시 관리부서 알림 없음) | - | 필요 시 신규 요구 | 소스 확인 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 접속 로그 | CustomInterceptor 공통 시스템 로그 | 공통 문서 |
| 상태 변경 이력 | 없음 (최종 상태·검토자만 마스터에 덮어씀) | 상태 이력 테이블 도입 검토(15.2) |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목: Mapper XML 폴더명 `ctrcrcept`(패키지 `ctrtrcept`와 철자 다름) — mapper-locations 와일드카드로 로딩되므로 이관 시 폴더명 정리 여부만 결정.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 접수 상세(입찰 N건 × 업체 중첩 조회) 응답 | 입찰 10건·업체 50건 기준 500ms 이내 (N+1 제거) | API 테스트 |
| NF-002 | 성능 | 목록 조회(스칼라 서브쿼리 2개 + 결과 조인) | 평균 500ms 이내 | 부하 테스트 |
| NF-003 | 무결성 | 접수 수정 후 결과 테이블과 BID_ID·BID_ENT_ID 연결 유지 | 불일치 0건 | 데이터 비교 |
| NF-004 | 성능 | 엑셀 다운로드 전체 건 | 메모리 급증 없음(SXSSF) | 부하 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 저장(입찰·업체 다건, 업체 첨부 매핑), 상태 전이, 삭제(자식·첨부) | 분기 100% |
| SQL 결과 비교 | list/view/listBid(중첩)/listRelateDept/listGwdoc AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | CPS_070201 메뉴관리자: 작성 → 검토요청 → (CPW_070201) 반려 → 재작성 → 검토요청 → 확인 → 결과 등록 → (CPW_070202) 결과 보고 팝업의 접수정보 표시 | 시나리오 통과 |
| 권한 | 일반 현업 사용자의 쓰기 차단, 타 부서 조회 차단, 상태 우회 차단 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet/javax.annotation을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-LIB-001 | mybatis-paginator를 자체 페이징으로, ExcelUtil의 POI를 최신으로 교체한다 | 3.1 | TC-LIB-001 | |
| REQ-CFG-001 | EgovTableIdGnr 3종을 자체 채번으로 바꾸되 TB_COCM_IDGEN 키(`TB_CPCN_CTRC_RCEPT*`)와 접두어(CRI_/BDI_/BEI_)를 유지한다 | 4.2, 6.4 | TC-CFG-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 목록·상세·등록·수정·삭제·엑셀·검토요청 API를 명시 작성한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·EgovIdGnrService·BaseException 의존을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-DAT-001 | CpcnCtrtRceptMapper.xml SQL 18개를 이관하고 조회 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 업체 첨부 연결 인덱스(`unityIdArr[i+j+1]`) 결함을 고쳐 입찰·업체가 여러 건이어도 첨부가 올바른 업체에 연결되게 하고, AS-IS 데이터의 오연결 건을 점검한다 | 7.5 | TC-DAT-002 | |
| REQ-DAT-003 | 접수 삭제 시 자식 4종과 업체 첨부를 함께 삭제하고, 결과(TB_CPCN_CTRT_RSLT)가 있으면 삭제를 거부한다 | 6.2 delete, 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 자식 테이블 전체 삭제·재입력 시 BID_ID·BID_ENT_ID를 유지해 결과 테이블 연결을 보존한다(결과 존재 시 입찰·업체 삭제 금지) | 6.4, NF-003 | TC-DAT-004 | |
| REQ-DAT-005 | 입찰·업체 ID는 화면 행 추가 시가 아니라 저장 시 서버가 발급한다 | 6.3, 6.4 | TC-DAT-005 | |
| REQ-DAT-006 | listBidEnt 정렬을 업체 순서(BID_ENT_ID)로 고정하고 listBid의 N+1 중첩 조회를 일괄 조회로 바꾼다 | 6.2, NF-001 | TC-DAT-006 | |
| REQ-DAT-007 | ctrtJobNm 검증 길이(500byte)와 컬럼 길이(200)를 일치시키고 CHRG_USER_ID/BGNDE 컬럼 길이 이상 여부를 확인한다 | 6.2 | TC-DAT-007 | |
| REQ-DAT-008 | 접수 상태(CPW_313) 변경을 접수 도메인 서비스 하나로 모으고, 결과 화면의 반려·확인은 접수 검토 API(`PATCH /api/cpcn/ctrt-receipts/{ctrtId}/review`)를 호출하게 한다 | 접수→결과 흐름, 5.3 | TC-DAT-008 | |
| REQ-WEB-001 | 접수 상세 조회 API를 메뉴 공통으로 설계해 CPS_070201 상세·수정, CPW_070201 결과 등록·상세, CPW_070202 결과 상세 팝업이 같은 응답 계약으로 호출하게 한다 (include 조각 대체) | 공유 현황, 7.1 incCpcnCtrtRceptView | TC-WEB-001 | |
| REQ-WEB-002 | 저장 요청을 동적 이름 파라미터(`ctrtNm_{bidId}` 등) 대신 중첩 JSON DTO로 받는다 | 7.2 | TC-WEB-002 | |
| REQ-WEB-003 | 입찰·업체 행 추가 조각 URL 2개를 없애고 프론트 상태로 처리한다 | 7.1(A), 7.6 | TC-WEB-003 | |
| REQ-WEB-004 | 상속 URL 중 미사용·실패 URL(특히 동작하는 updateSttus.do, ajaxList.do, ajaxInsert 등)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 다운로드는 목록과 같은 부서 범위를 서버에서 적용하고 라벨(수정자·수정일)을 값과 맞춘다 | 7.5 | TC-WEB-005 | |
| REQ-SEC-001 | 작성자·본인 부서(suserId, suserBgnde, sdeptId)와 menuMngrAt은 요청에서 받지 않고 인증 주체로 결정한다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 등록·수정·삭제·검토요청 API는 CPS_070201 메뉴관리자 권한에만 허용한다(현행은 현업 전체에 열림) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 상세·수정·삭제 API에도 목록과 같은 데이터 범위(메뉴관리자=전체, 그 외=담당부서)를 적용하고, 결과 화면(관리부서 CPW_070201/070202) 사용자의 상세 조회 허용을 별도 규칙으로 정의한다 | 8.1, 공유 현황 | TC-SEC-003 | |
| REQ-SEC-004 | 상태 전이 규칙(001/003에서만 수정·삭제, 001/003→002 검토요청, 002→003/004는 검토 API만)을 서버에서 검사한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 메뉴관리자 권한(ROLE_CLEAN) 존재·부여 부서를 확정하고 권한 매핑에 반영한다 | 8.1 | TC-SEC-005 | |
| REQ-SEC-006 | @SessionAttributes를 제거해 include·다중 탭 사이 세션 VO 덮어쓰기를 없앤다 | 7.3 | TC-SEC-006 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 접수 상세 응답은 입찰 10건·업체 50건 기준 500ms 이내 | NF-001 | TC-NF-001 | |
| REQ-NF-002 | 첨부 용량·확장자 제한을 명시한다 | 7.5 | TC-NF-002 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (include 조회 계약)**: 결과 등록·결과 상세(CPW_070201)와 결과 상세 팝업(CPW_070202)이 `incCpcnCtrtRceptView.do`와 그 모델 키(rlist·glist·bidList·typeList)에 의존. 접수 메뉴 요구로 addViewReference·view SQL·IncCpcnCtrtRceptView.jsp를 바꾸면 결과 화면 3곳이 함께 깨짐 | 상 | 중 | 접수 상세 DTO를 공통 계약으로 고정(REQ-WEB-001), 결과 화면 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (데이터 범위)**: 접수 메뉴 기준으로 상세 조회에 "담당부서만" 검사를 넣으면, 담당부서가 아닌 관리부서가 쓰는 결과 화면의 접수정보 블록이 비게 됨 | 상 | 상 | 메뉴별 조회 규칙 분리(REQ-SEC-003) | |
| RSK-003 | **공유로 인한 변경 영향 (테이블·키)**: 접수 수정은 자식을 전부 지우고 다시 넣음. 결과 테이블이 접수의 BID_ID·BID_ENT_ID를 키로 쓰므로, 접수 쪽에서 ID 재발급·입찰 삭제를 허용하면 결과 데이터가 고아가 됨. 서버 상태 검사가 없어 004 이후에도 update.do 호출로 발생 가능 | 상 | 중 | REQ-DAT-004, REQ-SEC-004 | |
| RSK-004 | **공유로 인한 변경 영향 (상태 코드)**: CPW_313 상태를 접수(001/002)와 결과(003/004, 직접 UPDATE)가 나눠 바꿈. 한쪽에서 상태 코드·전이 규칙을 바꾸면 다른 쪽 목록 조건(결과 목록 `IN (002,004)`, 접수 calBtn)이 어긋남 | 상 | 중 | 상태 전이를 접수 도메인 서비스로 일원화(REQ-DAT-008) | |
| RSK-005 | **공유로 인한 변경 영향 (역방향 조인)**: 접수 목록·엑셀이 TB_CPCN_CTRT_RSLT.STTUS_CD_ID를 "결과 상태"로 표시·검색. 결과 프로그램이 결과 상태 의미를 바꾸면 접수 목록이 영향 | 중 | 하 | 결과 상태 조회를 결과 도메인 API로 분리 검토 | |
| RSK-006 | 업체 첨부 인덱스 결함(i+j+1)으로 AS-IS 운영 데이터에 이미 첨부 오연결이 있을 수 있음 → 이관 시 그대로 옮겨짐 | 중 | 중 | 이관 전 데이터 점검(REQ-DAT-002) | |
| RSK-007 | 권한 일괄 부여로 일반 현업 사용자의 쓰기·타 부서 조회가 가능한 상태를 그대로 이관 | 상 | 중 | REQ-SEC-001~003 | |
| RSK-008 | 동작하는 미등록 상속 URL(updateSttus.do 등)을 통한 상태 우회 | 상 | 하 | REQ-WEB-004, 미등록 URL 기본 거부 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 운영 DB의 ROLE_CLEAN 존재 여부와 메뉴관리자(MANAGE_AT='Y') 부여 현황 | 8.1 | 운영팀 | | 미결 | |
| 3 | 미등록 URL(include·조각·updateSttus.do 등) 직접 요청 시 AS-IS 인가 동작(인증만 필요한지) | 8.1, 8.2 | 운영팀 | | 미결 | |
| 4 | 접수 상태 변경 책임을 접수 도메인으로 옮길지(결과 프로그램 updateSttus 이전) | 5.3, REQ-DAT-008 | 업무·분석 PM | | 미결 | |
| 5 | 매핑서 미기재 사용처 CPW_070202(결과 보고 → 결과 상세 팝업 include)를 공유 메뉴에 추가할지 | 공유 현황 | 분석 PM | | 미결 | |
| 6 | 업체 첨부 오연결 데이터 실측(입찰 2건 이상 접수 건) | 7.5, RSK-006 | 개발팀 | | 미결 | |
| 7 | 상태 변경 이력(누가 언제 검토요청·반려·완료) 보관 요구 여부 | 11 | 업무 담당 | | 미결 | |
| 8 | CHRG_USER_ID VARCHAR2(8)/CHRG_USER_BGNDE VARCHAR2(30) 컬럼 길이 의도 | 6.2 | DBA | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개) + 추가 3개, 2-인자 생성자로 Tiles 경로 계산 | @RestController 명시 API |
| `<c:import>` include 조각(IncCpcnCtrtRceptView) | 접수 상세 API + React 공통 컴포넌트 |
| jQuery `.load` 조각(입찰·업체 행) + Controller ID 선발급 | 프론트 행 추가 + 저장 시 서버 채번 |
| `request.getParameter("x_" + bidId + "_" + bidEntId)` 동적 파라미터 | 중첩 JSON DTO + @Valid |
| comFileArr `unityIdArr[i+j+1]` | 업체 키 기반 첨부 연결 |
| EgovTableIdGnrServiceImpl ×3 (TB_COCM_IDGEN) | 자체 채번(같은 키) |
| PageBounds / mybatis-paginator | page·size 페이징 |
| ExcelUtil.excelDownload | POI SXSSF 엑셀 API |
| menuMngrAt·calBtn 화면 제어 | 서버 권한·상태 검사 |
| @SessionAttributes | 무상태 API |
| commons-validator(ctrtJobNm 필수·500byte, chrgUserId 필수, ctrtCn·etcMatter·propseEvlStdr·pcEvlStdr 4000byte, rceptMth 200byte) | Bean Validation (컬럼 길이 기준으로 조정) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — CpcnCtrtRceptController.java:L26~L28, CpcnCtrtRceptServiceImpl.java:L13~L15, CpcnCtrtRceptMapper.java:L8~L10
- [x] EgovIdGnrService — Controller L36~L40, ServiceImpl L20~L21
- [x] `${` — 없음
- [x] Oracle 종속 — TO_CHAR, TO_DATE, SYSDATE, `||`
- [x] 뷰 반환 — tilessub 3종 + JSP 조각 3종
- [x] javax.annotation.Resource — Controller L7, ServiceImpl L5
- [x] 결함성 소스: `unityIdArr[i+j+1]`(ServiceImpl L147), listBidEnt `ORDER BY A.BID_ID`(XML L237), delete 마스터만(XML L162~L165), 엑셀 라벨·값 불일치(Controller L182,L191~L192), exceldown 권한 중복 등록(INSERT_CPSOL_MENU.sql:L1525~L1526), 검증 500byte vs 컬럼 200(validator L9~L16)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 상태 전이·권한 정책 확정(메뉴관리자, 데이터 범위, 결과 화면 조회 허용) — CpcnCtrtRslt 문서와 함께
2. 접수 상세 DTO(관련부서·문서·입찰·업체·첨부) 계약 확정 → 결과 화면 3곳 공통 사용
3. 채번 서비스 교체(TB_COCM_IDGEN 키 유지), 저장 시점 채번으로 변경
4. 저장 로직 재작성(중첩 DTO, 업체 첨부 연결 결함 수정, 결과 존재 시 키 보존), 삭제 로직 보완
5. Mapper SQL 이관(정렬·N+1 개선), 엑셀 API
6. AS-IS 업체 첨부 오연결 데이터 점검·보정
7. 접수→검토→결과→보고 전체 시나리오 회귀 테스트
