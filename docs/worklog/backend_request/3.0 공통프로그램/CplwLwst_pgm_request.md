# CplwLwst 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.47. 소송 마스터(TB_CPLW_LWST)를 목록·상세·등록·수정·삭제·엑셀로 다루는 Controller(`/cplw/lwst/*`)를 **법무지원 > 소송관리 > 소송 관리현황(관리부서, CPW_040101)** 과 **법무지원(현업) > 소송관리 > 소송 현황(현업, CPS_040101)** 두 메뉴가 같은 URL·같은 JSP로 씁니다. 상세 화면(CplwLwstView.jsp)은 하위 탭 5개 프로그램을 `c:import`로 끼워 넣고 팝업으로 엽니다. 하위 5개는 같은 두 메뉴에서만 쓰이며 코드가 서로 복제된 구조입니다(부록 D).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040101 | 법무지원 > 소송관리 > 소송 관리현황 | 관리부서 CPW (COM_005_002), MNGR_USE_AT='Y' | 진입 (등록·수정·삭제 가능, 메뉴관리자만 버튼 노출) | `/cplw/lwst/list.do`(진입), search.do, exceldown.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do | 메뉴 / CplwLwstList.jsp:L98, L114, L116, L195 / CplwLwstView.jsp:L78-82 / CplwLwstRegist.jsp:L95, L98, L124 / To-Do 바로가기 IncToDoList.jsp:L182-186 |
| CPS_040101 | 법무지원(현업) > 소송관리 > 소송 현황 | 현업 CPS (COM_005_003), MNGR_USE_AT 미지정 | 진입 (조회 전용 의도) | `/cplw/lwst/list.do`, search.do, view.do (+ exceldown.do 버튼 노출되나 권한 미등록) | 메뉴 / CplwLwstList.jsp:L98, L116, L195 / CplwLwstView.jsp:L78 / IncToDoList.jsp:L187-191 |
| (두 메뉴 공통, include) | 상세 화면 하위 탭 | - | include(`c:import`) + 팝업 | `/cplw/lwstdscs/listAll.do`, `/cplw/lwstcost/listAll.do`, `/cplw/lwststrwt/listAll.do`, `/cplw/lwstincdnt/listAll.do`, `/cplw/lwstatchfile/listAll.do` (plwstId 전달), 팝업 `/cplw/lwst{탭}/view.do`, `regist.do` | CplwLwstView.jsp:L99-138, L146-168 |

출처(메뉴): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L82-85(CPW_040000 법무지원 > CPW_040100 소송관리 > CPW_040101), L218-222(CPS_040000 > CPS_040100 **USE_AT='N'** > CPS_040101). JSP 경로: blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/, blueit/cpms/WebContent/WEB-INF/jsp/cocm/layout/IncToDoList.jsp.

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

두 메뉴 모두 **MENU_PARAM이 없고** 같은 JSP를 씁니다(INSERT_CPSOL_MENU.sql:L85, L222). 메뉴별 차이는 ① 세션 사용자(LoginVO)의 `menuMngrAt`(현재 선택 메뉴의 메뉴관리자 여부), ② 메뉴-자원 매핑(TB_COSY_MENU_RSC)으로만 생깁니다. **조회 범위(부서·담당자)를 메뉴별로 다르게 하는 분기는 서버·화면 어디에도 없습니다.**

| 항목 | CPW_040101 (관리부서) | CPS_040101 (현업) | 근거 |
|---|---|---|---|
| 메뉴 유형 | COM_005_002 | COM_005_003 | INSERT_CPSOL_MENU.sql:L85, L222 |
| 메뉴관리자 기능 사용(MNGR_USE_AT) | 'Y' | 미지정(NULL) → getMenuMngrAt SQL의 `B.MNGR_USE_AT='Y'` 조건에 걸려 **항상 'N'** | INSERT_CPSOL_MENU.sql:L85, L222, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/auth/AuthMenuMapper.xml:L114-131 |
| 메뉴관리자(MANAGE_AT='Y') 역할 | ROLE_ADMIN, ROLE_MANAGE | 없음 | INSERT_CPSOL_MENU.sql:L3168-3184 |
| 등록·수정·삭제 버튼(`calBtn`) | menuMngrAt='Y'인 사용자만 표시 | 항상 숨김 | CplwLwstVO.java:L96-102, CplwLwstList.jsp:L113-115, CplwLwstView.jsp:L79-83, CplwLwstRegist.jsp:L96-99 |
| 엑셀 버튼 | 표시 | **표시**(조건 없음) — 그러나 exceldown.do 자원(CPW_040101_09)이 CPS_040101에 매핑되지 않음 → 현업은 클릭 시 권한 거부 예상(확인 필요) | CplwLwstList.jsp:L116, INSERT_CPSOL_MENU.sql:L2519, L2556-2568 |
| 메뉴-자원 매핑(마스터) | _01 list, _02 search, _03 view, _04 regist, _05 modify, _06 insert, _07 update, _08 delete, _09 exceldown | _01, _02, _03 (조회 3개) | INSERT_CPSOL_MENU.sql:L2511-2519, L2556-2558 |
| 메뉴-자원 매핑(하위 탭) | 탭별 list/view/regist/modify/insert/update/delete (_11~_58) | 탭별 list·view만 (_11,_13,_21,_23,_31,_33,_41,_43,_51,_53) | INSERT_CPSOL_MENU.sql:L2520-2554, L2559-2568 |
| 역할(메뉴 접근) | ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT | ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT, ROLE_STOPRT(집행부서), ROLE_COACH, ROLE_INFPT, ROLE_AUDIT, ROLE_MNGMT | INSERT_CPSOL_MENU.sql:L3112-3157 |
| 조회 범위(list SQL) | 전체 소송 | **전체 소송 (동일)** — 의뢰부서·담당자 필터 없음 | CplwLwstMapper.xml:L69-140 |
| 화면이 넘기는 파라미터 | 검색: srchLwstClCdId(CPW_052), srchInstCdId(CPW_053), srchProgrsCdId(CPW_054), srchResultCdId(CPW_055), srchIncdntTyCd(CPW_051), srchIncdntYear, srchIncdntCdId(CPW_057), srchIncdntNo, srchCourtCdId(CPW_056), srchDocmntBgnde/Endde, srchRceptBgnde/Endde, srchAcusrNm, srchAcusrAgent, srchPrsnerNm, srchPrsnerAgent, srchFirUserNm, srchRequestDeptNm / 상세: lwstId / selectedMenuId(메뉴 진입 시) | 동일 | CplwLwstList.jsp:L10-96, L193-196 |
| 서버에서 강제하는 값 | addReference/addViewReference가 VO.menuMngrAt 설정(화면·SQL 어디서도 미사용) | 동일 | CplwLwstController.java:L30-40 |

**메뉴 분기 관련 확인 사항**

| 항목 | 내용 | 출처 |
|---|---|---|
| 수정 권한은 "현재 선택 메뉴"로 결정 | `CommonUtil.getMenuMngrAt()`은 LoginVO.menuMngrAt을 읽고, 이 값은 요청 파라미터 `selectedMenuId`가 올 때마다 CustomInterceptor가 `setSelectedMenuId`로 다시 계산함. 같은 ROLE_MANAGE 사용자도 CPS_040101로 들어오면 'N', CPW_040101로 들어오면 'Y' | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L208-211, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L149-174, L194-201 |
| 화면 제어만 있고 서버 검증 없음 | insert/update/delete 처리 메서드에 menuMngrAt·역할 검사가 없음. URL 권한(TB_COSY_RSC)만이 서버 통제. ROLE_CNFIT는 CPW_040101의 insert/update/delete 자원 권한을 받지만 MANAGE_AT='N'이어서 버튼만 숨겨짐 → **직접 요청하면 저장·삭제 가능** | GenericController.java:L308-424, INSERT_CPSOL_MENU.sql:L3118-3119, L3143-3145, L3168-3184 |
| 상속 ajax URL 미등록 | `/cplw/lwst/ajaxListAll.do`, `ajaxList.do`, `ajaxView.do`, `ajaxInsert.do`, `ajaxUpdate.do`, `ajaxDelete.do`, `listAll.do` 등은 TB_COSY_RSC에 없음 → 권한 속성 없는 URL로 **로그인 사용자 누구나 호출 가능한 것으로 보임**(확인 필요). 특히 ajaxDelete.do는 하위 5개 테이블까지 연쇄 삭제 | INSERT_CPSOL_MENU.sql:L1134-1181 (DATABASE 전체 grep 결과 해당 패턴 0건), CplwLwstServiceImpl.java:L44-54 |
| 현업 상위 메뉴 미사용 | CPS_040100(소송관리) USE_AT='N' → 현업 메뉴 트리에 노출되지 않을 수 있음. 메인 To-Do 바로가기(type05)는 현업 사용자를 CPS_040101로 보냄 | INSERT_CPSOL_MENU.sql:L221, IncToDoList.jsp:L182-191 |
| 하위 탭이 마스터 세션 VO에 의존 | 하위 탭 JSP의 버튼 조건 `${cplwLwstVO.calBtn}`과 등록 팝업의 lwstId hidden 값 `${cplwLwstVO.lwstId}`가 **세션 속성 cplwLwstVO**(이 Controller의 @SessionAttributes)를 읽음. 브라우저 탭 두 개로 다른 소송을 열면 하위 항목이 엉뚱한 소송에 저장될 수 있음 (부록 D.4) | CplwLwstController.java:L23, blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsRegist.jsp:L9 외 5개 Regist.jsp |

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
| CplwLwstController.java, CplwLwstService.java, CplwLwstServiceImpl.java, CplwLwstMapper.java, CplwLwstVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwst/ |
| CplwLwstMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lwst/CplwLwstMapper.xml |
| CplwLwst.xml (validator) | blueit/cpms/src/main/resources/validator/cplw/lwst/CplwLwst.xml |
| CplwLwstList.jsp, CplwLwstView.jsp, CplwLwstRegist.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/ |
| 하위 탭 소스 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/{lwstatchfile,lwstcost,lwstdscs,lwstincdnt,lwststrwt}/, 같은 이름의 sqlmap·validator·jsp 폴더 |
| GenericController.java / GenericServiceImpl.java / GenericMapper.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |
| CommonVO.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java |
| FileServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java |
| INSERT_CPSOL_MENU.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| CREATE_TB_CPSOL.sql | blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql |
| context-security.xml | blueit/cpms/src/main/resources/spring/context-security.xml |
| common.js | blueit/cpms/WebContent/js/common.js |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLwstController (사용 메뉴 2개) / 소송 마스터 관리 (CplwLwstController, CplwLwstService, CplwLwstServiceImpl, CplwLwstMapper, CplwLwstVO, CplwLwstMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 3개(CplwLwstList, CplwLwstView, CplwLwstRegist) + 상세 화면 하위 탭 5개 프로그램의 JSP 15개를 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLwstController(100줄), CplwLwstService(8줄), CplwLwstServiceImpl(57줄), CplwLwstMapper(11줄), CplwLwstVO(446줄), CplwLwstMapper.xml(204줄, SQL 5개), validator CplwLwst.xml(70줄), JSP 3개(494줄) |
| 제외 범위 | 하위 탭 5개 프로그램(CplwLwstAtchFile/Cost/Dscs/Incdnt/Strwt) — 각자 문서. 단 마스터 삭제가 하위 Mapper 5개의 deleteAll을 직접 호출하므로 의존 관계와 공통 구조(부록 D)는 이 문서에서 기술. 공통 파일(/file/*), 부서·사용자 선택 팝업 |
| 전환 원칙 | 소송 API를 관리부서·현업 메뉴가 함께 쓰는 1벌로 설계하고, 메뉴별 차이(수정 가능 여부, 조회 범위)는 서버 권한으로 처리 |
| 전제 조건 | 소송 테이블 6개(TB_CPLW_LWST, _DSCS, _COST, _STRWT, _INCDNT, _ATCH_FILE) 스키마 변경 없음 |
| 제약 사항 | 소송 정보(원고·피고명, 소가, 당사주장, 판결문)는 민감 정보 → 서버 접근 통제 필수 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 소송(LWST) | TB_CPLW_LWST. PK LWST_ID ('LWI_' + 일련번호) |
| 원고(ACUSR) / 피고(PRSNER) | 소송 당사자명과 대리인, 소가(STRWT, 문자열) |
| 심급(INST, CPW_053) | 1심·2심·3심 구분 코드 |
| 하위 탭 | 변론기일(DSCS), 소송비용(COST), 승소율·당사분담금액(STRWT), 사건일반내역(INCDNT), 판결문(ATCH_FILE) |
| menuMngrAt | 현재 선택 메뉴에 대한 메뉴관리자 여부(LoginVO). TB_COSY_AUTH_MENU.MANAGE_AT |
| calBtn | CplwLwstVO.getCalBtn() — 등록·수정·삭제 버튼 노출 여부 (menuMngrAt='Y') |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CplwLwstController.java:L6-7, CplwLwstServiceImpl.java:L4-5 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | CplwLwstMapper.xml |
| 엑셀 | ExcelUtil.excelDownload (POI) | POI 최신 + SXSSF | 변경 | CplwLwstController.java:L42-91 |
| 뷰 | JSP + Tiles3 (tilessub, 하위 탭은 tilespopup·JSP include) | 제거(REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | 소송 테이블은 TABLESPACE BID_ENC (CREATE_TB_CPSOL.sql:L3085) |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 |
| 이 프로그램의 세션 사용 | ① `@SessionAttributes(types=CplwLwstVO.class)` → 세션 키 "cplwLwstVO" (CplwLwstController.java:L23). 하위 탭 JSP 5종이 이 세션 속성을 직접 읽음(부록 D.4) ② 세션 LoginVO.menuMngrAt으로 버튼 분기 (CplwLwstVO.java:L96-102) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cplw.lwst | 소송 마스터 | 5 | 이 문서 대상 |
| com.tyli.cpms.cplw.lwstdscs / lwstcost / lwststrwt / lwstincdnt / lwstatchfile | 하위 탭 5개 | 각 5 | CplwLwstServiceImpl이 5개 Mapper를 @Resource로 주입 (CplwLwstServiceImpl.java:L10-14, L22-36) |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 622줄 (VO 446줄) | |
| Controller 수 / URL 수 | 1 / 오버라이드 3개(addReference, addViewReference, exceldown) + 상속 URL 22개 | 화면 실사용 URL 9개 (7.1) |
| SQL Mapper XML / SQL 문 수 | 1 / 5 (select 2, insert 1(selectKey 포함), update 1, delete 1) + sql 조각 1 | MyBatis |
| JSP 수 | 3 (+ 하위 탭 include 5개) | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException | 업무 예외 | - | 대체 | CplwLwstController.java:L19, CplwLwstServiceImpl.java:L16 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap(list 결과) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CplwLwstMapper.java:L6, CplwLwstMapper.xml:L69 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/Order (상속 list) | PageHelper 또는 직접 페이징 | 최신 | 대체 | GenericController.java:L154, L775-806 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | 엑셀 다운로드 | POI 최신 (SXSSF) | 최신 | 변경 | CplwLwstController.java:L90 |
| 5 | commons-validator | 미확인 | CplwLwst.xml (필수·길이 검증 9필드) | Bean Validation | Boot 관리 | 대체 | CplwLwst.xml:L8-69 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단, 정렬 문자열(sortString)을 ORDER BY에 반영 | PageHelper / 화이트리스트 정렬 | GenericController.java:L792-806 |
| eGov RTE | 미확인 | javax 기반 | 제거 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import 전수 확인 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do XSS 치환 (원고·피고명, 대리인 입력값) | 출력 이스케이프(React) | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | REST URL 정책 | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | DB 기반 URL 권한. `c:import` 내부 include 요청에는 적용되지 않음(기본 dispatcher REQUEST, 확인 필요) | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | mapperLocations oracle/**, typeAlias(EgovMap, CplwLwstVO) | Mapper XML 로딩 | mybatis.mapper-locations | 변경 | 공통 기준선 |
| context-transaction.xml | tx:advice `*Impl.*` rollback-for=Exception | 마스터+하위 5개 연쇄 삭제를 한 트랜잭션으로 묶음 | @Transactional | 변경 | 공통 기준선, 6.3 |
| context-security.xml | sqlRolesAndUrl (regex) | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L101-133 |
| context-idgen.xml | (해당 없음) | LWST_ID는 selectKey MAX+1 → 채번 Bean 없음 | 시퀀스 | 대체 | context-idgen.xml 검색 결과 lwst 0건 |
| context-validator.xml | beanValidator (ComDefaultBeanValidator) | form명 cplwLwstVO 검증 | Bean Validation | 대체 | GenericController.java:L997-1012 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.lw.lwst.* (info=소송현황, lwstClCdId=사건분류, instCdId=심급, progrsCdId=진행상태, resultCdId=소송결과, acusrNm=원고, prsnerNm=피고, acusrStrwt=원고 소가 등) | 라벨 | 화면·엑셀 헤더·파일명 | messages.properties / React i18n | blueit/cpms/src/main/resources/message/message-common.properties:L1983-2011 |
| (라벨 불일치) | cpw.lw.lwst.incdntTyCd = "사건명", lwstClCdId = "사건분류" | 코드그룹은 CPW_051 사건유형, CPW_052 소송분류 | 라벨과 코드그룹명이 다름(확인 필요) | 라벨 정리 | message-common.properties:L1986-1987, blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L44-50 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController (사내, eGov 기반) | 상속 | CplwLwstController.java:L24 | 상속 URL 22개 자동 생성, 오버라이드 3개 | 상속 제거, 사용 API만 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLwstServiceImpl.java:L19 | delete 오버라이드(연쇄 삭제) | 일반 @Service | 하 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 타입 | CplwLwstMapper.java:L6-8, CplwLwstMapper.xml:L69 | list 결과 EgovMap | 소송 목록 DTO | 하 |
| BaseException | throws | CplwLwstController.java:L31, L37, L43 | 예외 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource | 상속 필드 | CplwLwstController.java:L53-85 | 엑셀 라벨 19개 | MessageSource | 하 |
| EgovUserDetailsHelper (CommonUtil 경유) | 정적 호출 | CplwLwstController.java:L32, L38, CplwLwstVO.java:L97, CommonVO.java:L126 | menuMngrAt, suserId | SecurityContextHolder 래퍼 | 중 |
| PageBounds/Order (paginator) | 사용 | GenericController.java:L154, L775-806 | 페이징·정렬 | 페이징 DTO | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file (FileService.comFile) | Y | 마스터 삭제 시 comFile("D") 호출 — 마스터 화면에는 fileVriablNm이 없어 **실효 없음**, 하위 탭 첨부(UNITY_ID)는 지워지지 않음 | 공통 파일 API, 연쇄 삭제 시 하위 첨부 정리 | CplwLwstServiceImpl.java:L47, FileServiceImpl.java:L56-112 |
| 엑셀 | com.tyli.cpms.cosy.util.ExcelUtil | Y | 소송 목록 엑셀 | 공통 엑셀 컴포넌트 | CplwLwstController.java:L82-90 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | insert/update는 상속 GenericServiceImpl이 sanctnService를 호출하지만 화면에 `sanctnVriablNm`이 없어 무동작, delete 오버라이드는 결재 호출을 뺌 → **결재 연동 없음** | 해당 없음 | GenericServiceImpl.java:L110-133, CplwLwstServiceImpl.java:L44-54, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73-76, L104-110 |
| 부서·사용자 선택 팝업 | goFindDeptPopup / goFindUserPopup (공통 JS) | - | 의뢰부서·소송담당자 선택 | 공통 조직 API | CplwLwstRegist.jsp:L79, L85, L106-117 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | (미결) | 발주 기관 의무 여부 |
| 공유 방식 | ① 메뉴별 API ② 소송 공통 API + 권한·조회범위 분리 | ② 권장 | 두 메뉴가 같은 SQL·같은 화면을 씀. 차이는 쓰기 권한(메뉴관리자)과 (요건 확인 후) 조회 범위 |
| 하위 탭 5개와의 관계 | 개별 Controller 유지 / 소송 하위 리소스로 통합 | 통합 권장 (`/api/lawsuits/{lwstId}/...`) | 5개가 복제 구조이고 마스터 삭제가 하위 Mapper를 직접 호출 (부록 D) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 기준선 | Hikari | 단일 DataSource |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lwst/CplwLwstMapper.xml | MyBatis | CplwLwstMapper | 5 (+sql 조각 1) | TO_CHAR(TO_DATE()), NVL, SUBSTR, TO_NUMBER, `\|\|`, SYSDATE, REPLACE, UPPER LIKE '%'\|\|#{}\|\|'%' | namespace 유지, EgovMap→DTO, 채번을 시퀀스로 | 중 | CplwLwstMapper.xml:L1-204 |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 메뉴·화면 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| lwstColumns | sql 조각 | TB_CPLW_LWST A, TB_COSY_CODE ×8(AA~AH), TB_COSY_PSN_USER_HIST BA(담당자 이력), TB_COSY_PSN_DEPT_HIST C(의뢰부서 이력) | list, view | - | TO_CHAR(TO_DATE(…,'YYYYMMDD'),'YYYY-MM-DD') | 없음 | 코드명 8개를 개별 LEFT JOIN | L4-67 |
| list | select (EgovMap) | 위 조각 | list/search.do (CPW_040101, CPS_040101), exceldown.do (CPW_040101), 상속 listAll/ajaxList/ajaxListAll | 검색 20개 (메뉴 분기 표). **메뉴·부서·사용자 조건 없음** | UPPER/REPLACE/LIKE `\|\|` | 없음 | `ORDER BY A.RESULT_CD_ID DESC`(종결결과 코드 역순) 고정. **srchSttusCdId가 LWST_CL_CD_ID와 비교(결함, 화면 미사용)**. 원고·피고명 검색은 검색어 공백만 제거하고 컬럼은 그대로 비교 | L69-140 |
| view | select (CplwLwstVO) | 위 조각 | view.do (두 메뉴), modify.do (CPW), 상속 ajaxView.do | lwstId | TO_CHAR/TO_DATE | 없음 | 소송ID만으로 조회(부서 검사 없음) | L142-147 |
| insert | insert (+selectKey BEFORE) | TB_CPLW_LWST | insert.do (CPW_040101), 상속 ajaxInsert.do, save 계열은 SQL 없음 | 마스터 전 필드, suserId | `'LWI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(LWST_ID,5))),0)+1)`, SYSDATE, REPLACE(공백·'-') | 없음 | **MAX+1 채번 → 동시 등록 시 PK 중복 위험**. 원고·피고명·대리인의 공백을 모두 제거해 저장 | L149-169 |
| update | update | TB_CPLW_LWST | update.do (CPW_040101), 상속 ajaxUpdate.do | 마스터 전 필드, suserId, lwstId | REPLACE('-'), SYSDATE | 없음 | 등록과 달리 **이름 공백 제거 없음**(등록·수정 정규화 불일치). STTUS_CD_ID는 화면에 입력 필드가 없어 매 수정마다 빈 값으로 덮어씀 | L171-198 |
| delete | delete | TB_CPLW_LWST | delete.do (CPW_040101), 상속 ajaxDelete.do (미등록) | lwstId | - | 없음 | ServiceImpl이 하위 5개 deleteAll 후 호출 | L200-203 |

- **Mapper 인터페이스(GenericMapper)에 있으나 XML에 없는 id (호출 시 BindingException)**: `save`, `duplchk`, `updateSttus`(GenericMapper.java:L17-25) → 상속 URL `save.do`, `ajaxSave.do`, `ajaxDuplChk.do`, `updateSttus.do`, `ajaxUpdateSttus.do` 호출 시 실패. save 계열은 실패 전에 fileService.comFile("S")·sanctnService가 먼저 실행됨(GenericServiceImpl.java:L95-107).
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 0건 (전수 검색). 단 목록 정렬은 mybatis-paginator가 `sortString`(화면 `<th orderNm>` 컬럼명, CplwLwstList.jsp:L144-160)을 ORDER BY에 붙이므로 정렬 값 검증 여부 확인 필요(GenericController.java:L792-806).
- 날짜 컬럼은 VARCHAR2(8) 'YYYYMMDD'로 저장·REPLACE('-')로 변환(CREATE_TB_CPSOL.sql:L3071, L3076). 소가(ACUSR_STRWT, PRSNER_STRWT)는 VARCHAR2(30) 문자열이며 화면이 쉼표를 넣은 채 저장(CplwLwstRegist.jsp:L40-42) → 금액 정렬·합계 불가.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | `*Impl.*`, GenericServiceImpl 클래스 레벨 | CplwLwstServiceImpl 전 메서드 | 조회 readOnly, 쓰기 메서드만 쓰기 트랜잭션 | GenericServiceImpl.java:L26 |
| 연쇄 삭제 | comFile("D") → DSCS → COST → STRWT → INCDNT → ATCH_FILE deleteAll → 마스터 delete (6개 테이블, 한 트랜잭션) | 마스터 삭제 | 동일 트랜잭션 유지, 하위 첨부파일(TB_COCM_FILE·물리 파일) 정리 추가, DB FK 없음(CREATE_TB_CPSOL.sql에 FK 정의 0건) | CplwLwstServiceImpl.java:L44-54 |
| 예외 처리 | Controller가 예외를 잡아 메시지로 변환 → 서비스 경계에서 이미 롤백됨 | delete.do, insert.do, update.do | 동일 의미 유지 | GenericController.java:L320-331, L412-423 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 소송ID(LWST_ID) | selectKey `'LWI_' \|\| MAX(TO_NUMBER(SUBSTR(LWST_ID,5)))+1` | TB_CPLW_LWST | DB 시퀀스 또는 채번 테이블 (기존 'LWI_n' 형식 유지). 동시성 보장 |
| 하위 순번(*_SN) | 각 하위 XML의 selectKey MAX+1 (lwstId별) | 하위 5개 테이블 | 부록 D.3 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cplw/lwst/*")` (CplwLwstController.java:L22). 뷰: `tilessub/cplw/lwst/CplwLwst{List|View|Regist}` (GenericController.java:L836-843). 저장·삭제 후 `RedirectView` + FlashAttribute(resultCd, message).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLwstController (상속 list + **오버라이드** addReference) | /cplw/lwst/list.do | GET/POST | String(뷰) | CplwLwstList (list, cplwLwstVO, ivo), 검색조건 초기화 + menuMngrAt 설정, 페이징 | 메뉴 진입 (CPW_040101, CPS_040101), IncToDoList.jsp:L185, L189, Regist 목록 버튼 CplwLwstRegist.jsp:L95 | GET /api/lawsuits?lwstClCdId=&instCdId=&progrsCdId=&resultCdId=&incdntTyCd=&incdntYear=&incdntCdId=&incdntNo=&courtCdId=&docmntFrom=&docmntTo=&rceptFrom=&rceptTo=&acusrNm=&acusrAgent=&prsnerNm=&prsnerAgent=&firUserNm=&requestDeptNm=&page=&size= | 변경 | GenericController.java:L143-164, CplwLwstController.java:L30-34 |
| 위 동일 | /cplw/lwst/search.do | GET/POST | String(뷰) | 동일, 검색조건 유지(세션 VO) | CplwLwstList.jsp:L98, CplwLwstView.jsp:L78 | 위와 동일 | 변경 | 동일 |
| CplwLwstController (**오버라이드** exceldown) | /cplw/lwst/exceldown.do | POST(form) | void (엑셀 스트림) | 파일·시트명 "소송현황", 19개 컬럼(사건분류·심급·진행상태·소송결과·사건명·사건년도·사건구분코드·사건번호·관할법원·서면제출일자·소장접수일·원고·원고대리인·원고소가·피고·피고대리인·피고소가·소송담당자·소송의뢰부서), 전체 건(페이징 없음) | CplwLwstList.jsp:L116 (CPW_040101; CPS_040101은 버튼만 보이고 자원 미매핑) | GET /api/lawsuits/excel (목록과 같은 조건) | 변경 | CplwLwstController.java:L42-91 |
| CplwLwstController (상속 view + **오버라이드** addViewReference) | /cplw/lwst/view.do | GET/POST | String(뷰) | CplwLwstView (상세 + 하위 탭 5개 include) | CplwLwstList.jsp:L165, L193-196 (두 메뉴), 저장 후 리다이렉트 | GET /api/lawsuits/{lwstId} (+ canEdit 플래그) | 변경 | GenericController.java:L203-218, CplwLwstController.java:L36-40 |
| CplwLwstController (상속 regist) | /cplw/lwst/regist.do | GET/POST | String(뷰) | CplwLwstRegist (빈 VO) | CplwLwstList.jsp:L114, CplwLwstView.jsp:L80 (calBtn) | (React 화면) | 제거 | GenericController.java:L228-236 |
| CplwLwstController (상속 modify) | /cplw/lwst/modify.do | GET/POST | String(뷰) | CplwLwstRegist (view 결과) | CplwLwstView.jsp:L81 (calBtn) | GET /api/lawsuits/{lwstId} 재사용 | 제거 | GenericController.java:L246-261 |
| CplwLwstController (상속 insert) | /cplw/lwst/insert.do | POST | ModelAndView(RedirectView) | 검증(CplwLwst.xml) → service.insert → redirect view.do | CplwLwstRegist.jsp:L124 (registFlag=insert) | POST /api/lawsuits | 변경 | GenericController.java:L308-332 |
| CplwLwstController (상속 update) | /cplw/lwst/update.do | POST | ModelAndView(RedirectView) | 검증 → service.update → redirect view.do | CplwLwstRegist.jsp:L124 (registFlag=update) | PUT /api/lawsuits/{lwstId} | 변경 | GenericController.java:L343-367 |
| CplwLwstController (상속 delete, ServiceImpl **오버라이드**) | /cplw/lwst/delete.do | POST (goDelete → form submit) | ModelAndView(RedirectView) | 하위 5개 deleteAll + 마스터 delete → redirect list.do | CplwLwstView.jsp:L82, CplwLwstRegist.jsp:L98 (calBtn) | DELETE /api/lawsuits/{lwstId} | 변경 | GenericController.java:L407-424, CplwLwstServiceImpl.java:L44-54 |

**(B) 추가 매핑이지만 호출 화면이 없는 URL**: 없음 (추가 @RequestMapping 0개).

**(C) 상속만 된 URL (TO-BE 제거, AS-IS 위험)**

| URL | 문제 | 출처 |
|---|---|---|
| listAll.do, searchAll.do | 페이징 없이 전체 소송 반환(뷰). **TB_COSY_RSC 미등록** | GenericController.java:L174-193 |
| ajaxList.do, ajaxListAll.do | 전체 소송 목록 JSON. **미등록 → 로그인 사용자 누구나 전체 소송 정보 조회 가능한 것으로 보임(확인 필요)** | GenericController.java:L472-505 |
| ajaxView.do | 임의 lwstId 상세 JSON. 미등록 | GenericController.java:L515-526 |
| ajaxInsert.do, ajaxUpdate.do | 검증 후 저장. 미등록 → 현업 사용자도 소송 등록·수정 가능한 것으로 보임(확인 필요) | GenericController.java:L572-631 |
| **ajaxDelete.do** | 미등록 + 연쇄 삭제(하위 5개 테이블) | GenericController.java:L669-687, CplwLwstServiceImpl.java:L44-54 |
| save.do, ajaxSave.do | XML에 save 없음 → 실패 | GenericMapper.java:L19 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | XML 없음 → 실패 | GenericMapper.java:L17, L25 |
| exceldownJxls.do, exceldownJsp.do | VO에 getExcelTmplatNm 없음 → 템플릿명 빈 값, 미사용 | GenericController.java:L710-755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cplw/lwst/{동작}.do | /api/lawsuits (두 메뉴 공통), 하위 탭은 /api/lawsuits/{lwstId}/{hearings\|costs\|claim-amounts\|events\|judgments} |
| 메뉴 분기 | JSP가 세션 menuMngrAt(calBtn)으로 버튼만 숨김 | 서버가 메뉴·역할로 쓰기 권한 판단, 상세 응답에 canEdit 제공 |
| 조회 범위 | 전 직원 동일(필터 없음) | 요건 확정 후 현업은 의뢰부서·담당자 범위로 제한(미결 2) |
| 상세 + 하위 탭 | 한 화면에서 c:import 5회(서버 include) | 상세 API + 하위 탭별 목록 API(지연 로딩) 또는 묶음 응답 |
| 페이징 | PageBounds (pageUnit 기본) | page, size |
| 엑셀 | 목록과 같은 조건 전체 다운로드 | 동일 + 스트리밍 |
| 날짜·금액 | 날짜 'YYYYMMDD' 문자열 ↔ 'YYYY-MM-DD', 금액 쉼표 포함 문자열 | API는 ISO 날짜, 금액은 숫자(저장 형식 결정 필요, 미결 4) |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, `selectedMenuId` 파라미터로 LoginVO.selectedMenuId·menuMngrAt 재계산, 시스템 로그(list/view/insert/update/delete/exceldown) | *.do | Security + 감사 로그. 메뉴관리자 판단을 요청 파라미터가 아닌 서버 권한으로 | CustomInterceptor.java:L120-216 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | WebDataBinder | 금지 필드 없음 → **suserId**(등록자·수정자 ID), firUserId, requestDeptId, sttusCdId, menuMngrAt 등 모든 필드 바인딩 | /cplw/lwst/* | 요청 DTO 필드 제한, 등록자는 서버 세션 값 | CplwLwstController.java:L93-98, CommonVO.java:L126 |
| @SessionAttributes(CplwLwstVO) | 세션 | 검색조건·상세 VO를 세션에 보관 → 하위 탭 JSP가 읽음 | /cplw/lwst/* | 제거(무상태) | CplwLwstController.java:L23 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 예외 삼킴 | list/view 조회 실패 시 빈 화면 (GenericController.java:L157-161, L212-216) | @RestControllerAdvice + HTTP 상태 |
| 저장 실패 메시지 | getExceptionMsg로 메시지만 Flash 전달 후 view.do로 리다이렉트 (insert 실패 시 lwstId 없음 → 빈 상세) | 400/500 오류 응답 |
| 검증 실패 | bindingResult 오류 시 Regist 뷰 재표시 | 400 + 필드 오류 목록 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | 마스터 화면에는 없음. 하위 탭 5개가 `/file/fileUpload.do` include (부록 D.5) | - | 공통 파일 API |
| 마스터 삭제 시 첨부 | comFile("D")는 요청의 `fileVriablNm`이 있을 때만 동작. 마스터 View/Regist에는 없음 → **하위 탭 첨부(TB_COCM_FILE·물리 파일) 고아화** | - | 하위 UNITY_ID를 모아 첨부 삭제 |
| 엑셀 다운로드 | ExcelUtil.excelDownload, 셀 키 19개, 모두 center 정렬, service.list 전체 건 | 전체 건 메모리 적재 | SXSSF 스트리밍, 다운로드 권한 메뉴별 정의 |

출처: CplwLwstController.java:L42-91, CplwLwstServiceImpl.java:L47, FileServiceImpl.java:L56-112.

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 | 공통 정책 |
| 하위 탭 팝업 | `goPopupPost` 팝업 + `eval("opener."+callback+"()")` 갱신 방식을 React 모달·상태 갱신으로 전환 (부록 D.6) |
| @SessionAttributes | 제거. lwstId는 경로 파라미터로만 전달 (부록 D.4 결함 해소) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 구조 | TB_COSY_RSC + MENU_RSC + AUTH_MENU + AUTH_MENU_RSC, regex. MENU_PARAM 없음 → 패턴은 URL 그대로 | 메뉴ID 기준 AuthorizationManager | context-security.xml:L101-133 |
| 등록 자원(마스터) | CPW_040101_01~09: list, search, view, regist, modify, insert, update, delete, exceldown. CPS_040101_11~13(list/search/view)은 TB_COSY_RSC에 정의만 있고 어느 메뉴에도 매핑되지 않음(고아 정의) | 사용 API만 등록 | INSERT_CPSOL_MENU.sql:L1134-1142, L1179-1181 |
| 메뉴별 권한 차이 | CPW_040101: 9개 전부 / CPS_040101: _01~_03(조회) | REQ-SEC-001 | INSERT_CPSOL_MENU.sql:L2511-2519, L2556-2558 |
| 역할 | CPW_040101: ROLE_ADMIN, ROLE_MANAGE, ROLE_CNFIT / CPS_040101: 위 + ROLE_STOPRT(집행부서), ROLE_COACH, ROLE_INFPT, ROLE_AUDIT, ROLE_MNGMT. ROLE_CNFIT~ROLE_CLEAN은 기본 TB_COSY_AUTH insert가 주석 처리됨(운영 존재 여부 확인 필요) | 이관 | INSERT_CPSOL_MENU.sql:L3112-3157, blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L19-27 |
| 쓰기 서버 검증 | **URL 권한뿐.** Controller·Service에 메뉴관리자·역할·소유 부서 검사 없음. 메뉴관리자(MANAGE_AT='Y')는 ROLE_ADMIN·ROLE_MANAGE뿐이나 ROLE_CNFIT도 insert/update/delete URL 권한이 있어 직접 요청 시 쓰기 가능 | 쓰기 API는 CPW_040101 메뉴관리자만 허용 | GenericController.java:L308-424, INSERT_CPSOL_MENU.sql:L3143-3145, L3168-3184 |
| **미등록 URL** | listAll/searchAll/ajaxList/ajaxListAll/ajaxView/ajaxInsert/ajaxUpdate/ajaxDelete 등 상속 URL 전부 TB_COSY_RSC에 없음 → 권한 속성이 없어 로그인 사용자 누구나 호출 가능한 것으로 보임(확인 필요). 하위 탭의 listAll/ajaxListAll/ajaxDelete도 같음(부록 D.7) | 상속 URL 제거, 모든 API에 권한 명시 | DATABASE 전체 grep 결과 0건 |
| **조회 범위(민감 정보)** | list·view·exceldown SQL에 **의뢰부서(REQUEST_DEPT_ID)·담당자(FIR_USER_ID)·사용자 조건이 전혀 없음**. 현업 메뉴 권한(집행부서 등)을 가진 사용자는 전사 모든 소송의 원고·피고명, 대리인, 소가, 사건번호, 하위 탭의 당사주장·상대방주장·재판부입장·비용·판결문 목록을 열람 가능 | 현업 조회 범위 정책 확정 후 서버 SQL 조건으로 강제(미결 2) | CplwLwstMapper.xml:L69-147 |
| 파라미터 위조 | DISALLOWED_FIELDS 빈 배열 → insert/update에서 `suserId`를 보내면 RGS_USER_ID/UPD_USER_ID가 임의 값으로 기록됨, lwstId 임의 지정으로 다른 소송 수정 | 서버 세션 사용자 사용, 경로 ID + 권한 검사 | CplwLwstController.java:L93-98, CommonVO.java:L126, L581-583, CplwLwstMapper.xml:L167, L196 |
| 세션 사용자 | 등록자·수정자는 VO 생성 시점의 CommonUtil.getUserId() | SecurityContext | CommonVO.java:L126 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (6.2). 정렬 sortString 검증 여부는 확인 필요
- [ ] **접근 통제(민감 정보)**: 조회 범위 필터 없음, 상속 ajax URL 미등록 (8.1)
- [ ] 권한 우회: 쓰기 버튼 숨김만 있고 서버 메뉴관리자 검사 없음, ajaxInsert/ajaxUpdate/ajaxDelete 미등록 (7.1 C)
- [ ] 감사 위조: suserId 바인딩 (7.3)
- [ ] CSRF: 상속 URL이 GET도 허용(@RequestMapping 메서드 미지정)
- [ ] XSS: 목록·상세는 `<c:out>` 사용(CplwLwstList.jsp:L166-182, CplwLwstView.jsp:L18-73). 등록 화면 의뢰부서명·담당자명은 JS `.html()`로 팝업 결과를 넣음(CplwLwstRegist.jsp:L109, L116) — 출처는 조직 데이터
- [ ] 오류 응답: 예외 메시지를 Flash로 화면에 노출(getExceptionMsg) — SQL 오류 문구 노출 여부 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cplw/lwst* 패키지에서 org.quartz/@Scheduled 0건 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 (com.tyli.cpms.cosy.sanctn) | 내부 | - | - | insert/update에서 상속 로직이 sanctnService.getSanctnId/comSanctn을 부르지만 `sanctnVriablNm` 파라미터가 없어 즉시 반환. delete 오버라이드는 comSanctn("D") 호출을 뺌 → **결재 연동 없음** | - | 해당 없음 (sanctnService 의존 제거) | GenericServiceImpl.java:L110-133, CplwLwstServiceImpl.java:L44-54, SanctnServiceImpl.java:L73-76 |
| 외부 시스템 | - | - | - | 검색 결과 없음 (HttpURLConnection/RestTemplate 0건) | - | 해당 없음 | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 접속 로그 | CustomInterceptor 시스템 로그(list/search/view/insert/update/delete/exceldown, menuId 포함) (CustomInterceptor.java:L45-63, L136-163) | 민감 정보 열람 감사 로그로 유지·강화(상세 조회·엑셀 다운로드 사용자·건수) |
| 수정 이력 | RGS_USER_ID/UPD_USER_ID/UPD_DT만 (위조 가능) | 서버 사용자 기록 |
| 예외 | StringUtil.exceptionMsg / getExceptionMsg 후 삼킴 | 공통 예외 처리 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 | 공통 TO-BE | 이 프로그램 전용 사항 없음 |
| 권한 데이터 | CPS_040101_11~13 자원 정의는 미사용(메뉴 매핑은 CPW_040101_* ID 재사용). CPS_040100 USE_AT='N' | TO-BE 권한 데이터 재작성 | INSERT_CPSOL_MENU.sql:L221, L1179-1181, L2556-2568 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 소송 목록(코드 8개 + 이력 2개 LEFT JOIN) 조회 시간 | AS-IS 이하 | 부하 테스트 |
| NF-002 | 성능 | 엑셀 전체 다운로드 | OOM 없음 | SXSSF 스트리밍 테스트 |
| NF-003 | 보안 | 소송 정보 열람·다운로드 감사 로그 | 100% 기록 | 로그 점검 |
| NF-004 | 정합성 | 두 메뉴에서 같은 lwstId 상세 결과 동일(권한 플래그 제외) | 100% | 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | Mapper(list 조건 20개, view, insert 채번, update, delete) | 주요 분기 |
| 메뉴별 API 비교 | CPW_040101(ROLE_MANAGE 메뉴관리자: 목록·상세·등록·수정·삭제·엑셀 / ROLE_CNFIT: 조회만 허용되는지), CPS_040101(ROLE_STOPRT 등: 목록·상세만, 쓰기·엑셀·ajax 거부) | 공유 현황 표 + TO-BE 권한 매트릭스 |
| SQL 결과 비교 | list(검색조건별), view | 일치 (srchSttusCdId 결함 수정분은 기대값 재정의) |
| 연쇄 삭제 | 마스터 삭제 시 하위 5개 테이블·첨부 파일 삭제 | 잔여 0건 |
| 보안 점검 | 8.2, 미등록 URL 직접 호출 | 전부 거부 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면에서 쓰는 기능(목록·엑셀·상세·등록·수정·삭제)만 REST 엔드포인트로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속과 미사용 의존(sanctnService, save/duplchk/updateSttus)을 제거한다 | 5.1, 10 | TC-EGV-002 | |
| REQ-EGV-003 | list의 EgovMap 결과를 소송 목록 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | 세션 사용자 조회(CommonUtil/EgovUserDetailsHelper)를 SecurityContext 기반으로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | CplwLwstMapper.xml SQL 5개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 소송ID 채번을 MAX+1에서 시퀀스(또는 채번 테이블)로 바꾸고 'LWI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 마스터 삭제는 하위 5개 테이블과 그 첨부파일(UNITY_ID)을 한 트랜잭션에서 정리한다 | 6.3, 7.5 | TC-DAT-003 | |
| REQ-DAT-004 | 검색조건 srchSttusCdId가 LWST_CL_CD_ID를 비교하는 결함을 고치거나 미사용 조건을 제거한다 | 6.2 list | TC-DAT-004 | |
| REQ-DAT-005 | 원고·피고명·대리인 공백 정규화를 등록·수정·검색에서 같은 규칙으로 처리한다 | 6.2 insert/update/list | TC-DAT-005 | |
| REQ-DAT-006 | STTUS_CD_ID를 수정 시 빈 값으로 덮어쓰지 않는다(사용 여부 결정) | 6.2 update | TC-DAT-006 | |
| REQ-DAT-007 | 소가(원고·피고) 저장 형식(쉼표 문자열/숫자)을 결정하고 API는 숫자로 주고받는다 | 6.2, 7.2 | TC-DAT-007 | |
| REQ-WEB-001 | 소송 API는 관리부서(CPW_040101)·현업(CPS_040101) 메뉴가 함께 쓰는 1벌(/api/lawsuits)로 설계한다 | 공유 현황, 7.2 | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API는 메뉴·권한에 따른 canEdit 플래그를 내려 등록·수정·삭제 버튼 표시를 결정한다 (AS-IS calBtn 대체) | 메뉴 분기 표 | TC-WEB-002 | |
| REQ-WEB-003 | 소송 목록 검색은 20개 조건(메뉴 분기 표)과 페이징을 지원하고 정렬은 허용 컬럼만 받는다 | 7.1, 6.2 | TC-WEB-003 | |
| REQ-WEB-004 | 엑셀은 목록과 같은 조건·같은 19개 컬럼으로 스트리밍 다운로드하고, 메뉴별 허용 여부를 정한다(현업 버튼 노출·권한 불일치 해소) | 7.1, 7.5 | TC-WEB-004 | |
| REQ-WEB-005 | 수정 화면에서 서면제출일자·소장접수일이 오늘 날짜로 덮어써지는 결함을 고친다 (CplwLwstRegist.jsp:L73, L75가 `${sdate}` 고정) | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | 상속으로만 노출된 URL(listAll/ajax*/save/updateSttus/exceldownJxls 등)은 TO-BE에 만들지 않는다 | 7.1 (C) | TC-WEB-006 | |
| REQ-WEB-007 | @SessionAttributes를 없애고 lwstId를 경로 파라미터로 전달해 하위 탭이 세션 VO에 의존하지 않게 한다 | 7.3, 부록 D.4 | TC-WEB-007 | |
| REQ-WEB-008 | 하위 탭 5개를 /api/lawsuits/{lwstId} 하위 리소스로 통합 설계한다 | 5.3, 부록 D | TC-WEB-008 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: 소송 등록·수정·삭제는 CPW_040101 메뉴관리자만, 목록·상세는 CPW_040101·CPS_040101, 엑셀은 정책 결정 | 공유 현황, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 쓰기 API에 서버 권한 검사를 둔다 (AS-IS는 버튼 숨김만, ROLE_CNFIT 직접 요청 가능) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 현업 메뉴의 소송 조회 범위(전사/의뢰부서/담당자)를 확정하고 목록·상세·엑셀·하위 탭 API에 서버 SQL 조건으로 강제한다 | 8.1 조회 범위 | TC-SEC-003 | |
| REQ-SEC-004 | 모든 소송 API(하위 탭 포함)를 권한 매트릭스에 등록하고 미등록 URL을 허용하지 않는다 | 8.1 미등록 URL | TC-SEC-004 | |
| REQ-SEC-005 | 요청 DTO에 입력 가능한 필드만 두고 suserId·menuMngrAt 등 서버 값 바인딩을 막는다 | 7.3, 8.1 | TC-SEC-005 | |
| REQ-SEC-006 | 상태 변경 API는 POST/PUT/DELETE만 허용하고 CSRF 정책을 적용한다 | 8.2 | TC-SEC-006 | |
| REQ-LOG-001 | 소송 상세 조회·엑셀 다운로드를 감사 로그로 남긴다 | 11 | TC-LOG-001 | |
| REQ-NF-001 | 소송 목록·엑셀이 AS-IS 이하 시간에 동작한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 SQL(list)**: 현업 메뉴용으로 조회 범위 조건(의뢰부서·담당자)을 SQL에 넣으면 관리부서 메뉴·엑셀도 같이 제한됨. 반대로 관리부서 요구로 검색조건·정렬을 바꾸면 현업 화면이 바뀜 | 상 | 상 | 메뉴(역할)를 서버에서 판단해 조건을 파라미터로 분리, 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 버튼·권한 판단(calBtn)**: 버튼 노출이 "현재 선택 메뉴"의 menuMngrAt에 의존. 메뉴 진입 방식(selectedMenuId 전달)이나 메뉴관리자 설정을 한쪽 메뉴 기준으로 바꾸면 다른 메뉴의 버튼·하위 탭 버튼이 같이 바뀜 | 중 | 중 | REQ-WEB-002 canEdit 서버 계산 | |
| RSK-003 | **공유로 인한 변경 영향 — 하위 탭 연동**: 상세 화면이 하위 5개 프로그램을 include하고, 하위 JSP가 마스터 세션 VO(cplwLwstVO)를 읽으며, 마스터 삭제가 하위 Mapper 5개를 직접 호출. 마스터 VO 이름·세션 키·deleteAll 시그니처를 바꾸면 두 메뉴의 하위 탭이 모두 깨짐 | 상 | 중 | 마스터와 하위 5개 동시 전환 (부록 D) | |
| RSK-004 | **공유로 인한 변경 영향 — 권한 데이터**: CPS_040101이 CPW_040101_* 자원 ID를 재사용. 관리부서 자원을 정리·삭제하면 현업 메뉴 권한도 사라짐 | 중 | 중 | 메뉴별 자원 분리 등록 | |
| RSK-005 | 소송 민감 정보가 현업 전원에게 노출된 AS-IS 상태를 그대로 옮김 | 상 | 상 | REQ-SEC-003, 004 | |
| RSK-006 | MAX+1 채번 동시성으로 PK 중복 | 중 | 하 | REQ-DAT-002 | |
| RSK-007 | 연쇄 삭제 후 하위 첨부 고아 파일 누적 | 중 | 상 | REQ-DAT-003, 데이터 정리 스크립트 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 현업 메뉴(CPS_040101)의 소송 조회 범위: 전사 공개 / 의뢰부서 한정 / 담당자 한정 | 8.1, REQ-SEC-003 | 법무 업무 담당·정보보호 | | 미결 | |
| 3 | 권한 속성이 없는 URL(상속 ajax·listAll)의 AS-IS 실제 허용 여부(egov-security 설정) | 8.1 | 개발팀 | | 미결 | |
| 4 | 소가·비용 금액 저장 형식(쉼표 문자열 유지 여부) | 6.2, REQ-DAT-007 | 업무 담당 | | 미결 | |
| 5 | 현업 메뉴에 엑셀 다운로드 허용 여부 (버튼은 보이나 권한 미매핑) | 메뉴 분기 표 | 업무 담당 | | 미결 | |
| 6 | ROLE_CNFIT의 소송 쓰기 권한(자원 권한은 있으나 메뉴관리자 아님) 의도 여부 | 8.1 | 운영팀 | | 미결 | |
| 7 | CPS_040100 USE_AT='N'일 때 현업 소송 현황 메뉴 노출 여부 | 공유 현황 | 운영팀 | | 미결 | |
| 8 | STTUS_CD_ID(상태 코드) 사용 여부 | 6.2 | 업무 담당 | | 미결 | |
| 9 | 라이브러리 버전 (WEB-INF/lib 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + 오버라이드 3개 | LawsuitController (@RestController) |
| list.do / search.do | GET /api/lawsuits |
| view.do / modify.do (같은 view SQL) | GET /api/lawsuits/{lwstId} + canEdit |
| insert.do / update.do / delete.do | POST / PUT / DELETE /api/lawsuits[/{lwstId}] |
| exceldown.do (ExcelUtil) | GET /api/lawsuits/excel (SXSSF) |
| ServiceImpl.delete (하위 5개 deleteAll) | LawsuitService.delete (하위 + 첨부 정리, 한 트랜잭션) |
| @SessionAttributes(CplwLwstVO) | 요청 DTO + 경로 변수 |
| 세션 menuMngrAt(calBtn) JSP 분기 | 서버 권한 판단 + canEdit |
| commons-validator(CplwLwst.xml) | @NotBlank(lwstClCdId, instCdId, acusrNm, prsnerNm, progrsCdId, incdntTyCd), @Size(byte 200: 이름·대리인, 30: 소가) |
| selectKey MAX+1 | 시퀀스 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] eGov 상속·사용: GenericController/GenericServiceImpl, @Mapper, EgovMap, PageBounds, BaseException (5.1)
- [x] javax: javax.servlet.http.HttpServletRequest/Response (CplwLwstController.java:L6-7, CplwLwstServiceImpl.java:L5), javax.annotation.Resource (CplwLwstServiceImpl.java:L4)
- [x] `${}`: 0건
- [x] Oracle 종속: TO_CHAR/TO_DATE, NVL, SUBSTR/TO_NUMBER 채번, SYSDATE, `||` (6.2)
- [x] 상속 URL·Mapper 메서드 중 SQL 없는 것: save, duplchk, updateSttus (6.2, 7.1 C)
- [x] 화면 제어만 있는 것: 등록·수정·삭제 버튼(calBtn), 하위 탭 추가·수정·삭제 버튼 (8.1, 부록 D.7)
- [x] DISALLOWED_FIELDS 빈 배열 → suserId 바인딩 (7.3)
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 두 메뉴 × 기능(목록·상세·등록·수정·삭제·엑셀·하위 탭) 권한 매트릭스와 현업 조회 범위 확정 (REQ-SEC-001, 003)
2. 마스터·하위 5개 DTO와 /api/lawsuits 리소스 구조 확정 (REQ-WEB-008)
3. Mapper XML 이관(채번 시퀀스화, srchSttusCdId·공백 정규화 결함 수정)
4. 조회·쓰기 API 구현, 연쇄 삭제 시 첨부 정리
5. 권한 데이터 재등록(메뉴별 자원 분리), 감사 로그
6. 관리부서·현업 메뉴 회귀 테스트, 미등록 URL 직접 호출 거부 확인

## 부록 D. 하위 탭 5개 프로그램 공통 구조

하위 탭 5개 문서(CplwLwstAtchFile, CplwLwstCost, CplwLwstDscs, CplwLwstIncdnt, CplwLwstStrwt)는 이 부록을 공통 구조로 참조합니다.

### D.1 복제 구조 확인 (diff 결과)

이름(AtchFile/Cost/Dscs/Incdnt/Strwt)을 치환해 Controller를 diff한 결과, 아래 차이를 빼면 **줄 단위로 동일**합니다.

| 프로그램 | 화면 탭명(메시지) | Controller 고유 차이 | Mapper 고유 차이 | 출처 |
|---|---|---|---|---|
| CplwLwstAtchFile | 판결문 | 기준본 | deleteAll | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwstatchfile/CplwLwstAtchFileController.java:L1-114 |
| CplwLwstCost | 소송비용 | 공백 차이만 | deleteAll | .../lwstcost/CplwLwstCostController.java:L1-114 |
| CplwLwstDscs | 변론기일 | listAll이 목록을 `dlist`로 담음(나머지는 `list`), regist·view 메서드 순서만 다름 | deleteAll | .../lwstdscs/CplwLwstDscsController.java:L49 |
| CplwLwstIncdnt | 사건일반내역 | view에 빈 문장 `;` 1개 | deleteAll | .../lwstincdnt/CplwLwstIncdntController.java:L67 |
| CplwLwstStrwt | 승소율(당사분담금액) | regist에서 `strwtAllAmt = service.calcStrwt(entity)` 모델 추가 | deleteAll + **calcStrwt** | .../lwststrwt/CplwLwstStrwtController.java:L83, CplwLwstStrwtMapper.java:L12 |

Service는 5개 모두 `GenericService` 상속만(Strwt만 calcStrwt 추가), ServiceImpl은 생성자만 있음(Strwt만 calcStrwt 위임). 메시지 키: message-common.properties:L2013-2078 (lwstCstmr "고객정보" 메시지도 있으나 프로그램·탭 없음, 상세 화면 tab_div_5 누락과 대응되는 흔적으로 보임 — 확인 필요).

### D.2 공통 Controller 구조 (`@RequestMapping("/cplw/lwst{탭}/*")`, `@SessionAttributes(types=탭VO)`)

| 메서드 | 동작 | 뷰 | 공통 출처(AtchFile 기준 라인) |
|---|---|---|---|
| listAll (**오버라이드**) | `plwstId`(c:import 파라미터)가 있으면 lwstId에 복사 → service.list(전체) → `list`(Dscs는 `dlist`) | `/cplw/lwst{탭}/CplwLwst{탭}List` (Tiles 없이 JSP 조각, 상세 화면에 include) | L32-57 |
| view (**오버라이드**) | service.view → POPUP_TITLE | `tilespopup/cplw/lwst{탭}/...View` (팝업) | L59-76 |
| regist (**오버라이드**) | 빈 VO → POPUP_TITLE | tilespopup ...Regist | L78-88 |
| modify (**오버라이드**) | service.view → POPUP_TITLE | tilespopup ...Regist | L90-105 |
| insert/update/delete (상속) | 검증 → service → redirect `/cplw/lwst{탭}/view.do`. 팝업 View가 resultCd='S'면 opener 목록 갱신 후 닫기 | RedirectView | GenericController.java:L308-424 |
| ajaxListAll / ajaxDelete (상속) | 팝업이 `goAjax(url)`로 호출 — **요청 파라미터 없이** 전송(common.js:L546-555, data=undefined) → 세션 VO 값으로 동작 | jsonView | GenericController.java:L494-505, L669-687 |
| @InitBinder | DISALLOWED_FIELDS 빈 배열 | - | L107-112 |

### D.3 공통 SQL 구조 (각 하위 XML)

| SQL id | 내용 | Oracle 종속 | 비고 |
|---|---|---|---|
| list | `WHERE A.LWST_ID = #{lwstId}` `ORDER BY A.RGS_DT DESC` | - | 코드명 LEFT JOIN 0~1개 |
| view | `LWST_ID = #{lwstId} AND {SN} = #{sn}` | TO_CHAR/TO_DATE(날짜 탭) | resultType 탭VO |
| insert | selectKey `SELECT NVL(MAX(TO_NUMBER(SUBSTR({SN}, 0))),0)+1 FROM {테이블} WHERE LWST_ID=#{lwstId}` | NVL, SUBSTR(NUMBER 컬럼에 문자열 함수 → 암시적 변환), SYSDATE | MAX+1 동시성 위험. SN 컬럼은 NUMBER(10) |
| update | `SET LWST_ID=#{lwstId}, {SN}=#{sn}, …` (Dscs는 PK 갱신 없음) `WHERE LWST_ID=#{lwstId} AND {SN}=#{sn}` | SYSDATE | PK 컬럼을 같은 값으로 SET(무의미). **UPD_USER_ID에 #{updUserId}를 쓰는 탭(AtchFile·Dscs·Incdnt)은 직전 수정자 값이 그대로 남음**(Cost·Strwt는 #{suserId}) |
| delete | 1건 삭제 | - | |
| deleteAll | `DELETE … WHERE LWST_ID=#{lwstId}` | - | **CplwLwstServiceImpl.delete만 호출** (CplwLwstServiceImpl.java:L48-52) |

`${}` 사용: 5개 XML 모두 0건. DB FK 없음(CREATE_TB_CPSOL.sql:L3120-3285, PK만 정의). 모든 하위 테이블에 UNITY_ID(첨부문서ID) 컬럼.

### D.4 세션 의존 구조 (결함 의심)

| 지점 | 내용 | 출처 |
|---|---|---|
| 등록·수정 팝업의 lwstId | `<form:hidden path="lwstId" value="${cplwLwstVO.lwstId}"/>` — 요청으로 받은 lwstId가 아니라 **마스터 Controller의 세션 속성 cplwLwstVO**의 값을 씀. 다른 브라우저 탭에서 다른 소송 상세를 열었다면 하위 항목이 그 소송으로 저장됨 | 각 탭 Regist.jsp:L9 또는 L10 |
| 수정 시 WHERE 조건 | update의 WHERE `LWST_ID=#{lwstId}`도 위 hidden 값 → 같은 SN을 가진 **다른 소송의 행을 수정**할 수 있음(확인 필요) | D.3 update |
| 버튼 조건 | 하위 List/View/Regist의 `${cplwLwstVO.calBtn}`은 세션 속성 cplwLwstVO가 있어야 평가됨. 세션에 없으면(직접 URL 접근) 버튼 숨김 — calBtn 자체는 매번 CommonUtil.getMenuMngrAt()을 읽음 | 각 탭 List.jsp:L6-11, View.jsp, Regist.jsp |
| ajaxListAll / ajaxDelete | 파라미터 없이 호출 → `@SessionAttributes` 탭VO(마지막으로 본 행)의 lwstId·SN으로 목록 조회·삭제 | common.js:L546-555, 각 탭 View.jsp fn_del |

### D.5 공통 첨부 처리

- 등록 팝업: `/file/fileUpload.do` include(pfileUnityId=`${탭VO.unityId}`) → 저장 시 GenericServiceImpl.insert/update가 fileService.comFile("S")로 UNITY_ID 채번·파일 저장 (GenericServiceImpl.java:L110-133). 확장자 제한 파라미터 없음.
- 상세 팝업: `/file/fileList.do` include.
- 삭제: 팝업 fn_del은 파라미터 없는 goAjax → `fileVriablNm`이 전송되지 않아 comFile("D") 무동작 → **하위 행 삭제 시 첨부 고아화**. 마스터 삭제(deleteAll)도 첨부 미삭제.

### D.6 공통 화면 흐름

상세(CplwLwstView.jsp) → 탭 c:import `listAll.do?plwstId=` → 행 클릭 `fn_view(탭, lwstId, sn)` → 팝업 `view.do` → (calBtn) regist/modify → insert/update → redirect view.do(resultCd) → `eval("opener.fn_ajax{탭}List()")` → opener가 `ajaxListAll.do` 재조회 → 팝업 닫기. 추가 버튼은 `fn_addItem('/cplw/lwst{탭}/regist.do')`(lwstId 파라미터) (CplwLwstView.jsp:L146-168).

### D.7 공통 권한 매트릭스 (AS-IS)

| URL | TB_COSY_RSC | CPW_040101 | CPS_040101 | 화면 사용 |
|---|---|---|---|---|
| list.do | 등록(_11/_21/_31/_41/_51) | O | O | 미사용(listAll 사용) |
| view.do | 등록(_13/_23/_33/_43/_53) | O | O | 팝업 상세 |
| regist.do, modify.do, insert.do, update.do, delete.do | 등록(_14~_18 등) | O | X | 팝업(calBtn) — delete.do는 화면 미사용 |
| **listAll.do** | 미등록 | - | - | c:import(서버 include)로 사용 |
| **ajaxListAll.do** | 미등록 | - | - | opener 갱신 |
| **ajaxDelete.do** | **미등록** | - | - | 팝업 삭제 버튼 — 등록된 delete.do가 아닌 미등록 URL을 써서 **현업 사용자도 직접 호출로 삭제 가능한 것으로 보임(확인 필요)** |
| ajaxInsert/ajaxUpdate/ajaxView/ajaxList, save/updateSttus/duplchk 계열 | 미등록 | - | - | 미사용 (save/duplchk/updateSttus는 SQL 없음 → 실패) |

출처: INSERT_CPSOL_MENU.sql:L1143-1177, L2520-2554, L2559-2568.
